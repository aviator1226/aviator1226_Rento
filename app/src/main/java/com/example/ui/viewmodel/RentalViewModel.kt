package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.RentalDatabase
import com.example.data.local.UserProfileStore
import com.example.data.location.CountryInfo
import com.example.data.location.LiveLocationHelper
import com.example.data.location.LocationSource
import com.example.data.location.WorldLocationRepository
import com.example.data.model.PostComment
import com.example.data.model.PropertyPost
import com.example.data.model.PropertyType
import com.example.data.model.UserProfile
import com.example.data.repository.RentalRepository
import com.example.util.ImageStorageHelper
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SortOrder(val label: String) {
    RELEVANCE_NEWEST("Nearby & Relevant"),
    PRICE_LOW_HIGH("Price: Low to High"),
    PRICE_HIGH_LOW("Price: High to Low")
}

@Immutable
data class DeviceLocality(
    val countryName: String = "",
    val countryIso: String = "",
    val countryFlag: String = "🌍",
    val city: String = "",
    val area: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val sourceLabel: String = "Detecting…",
    val isReady: Boolean = false
)

@Immutable
data class FilterState(
    val searchQuery: String = "",
    val propertyType: PropertyType? = null,
    val countryName: String? = null,
    val city: String? = null,
    val sortOrder: SortOrder = SortOrder.RELEVANCE_NEWEST
)

@Immutable
data class PostFormState(
    val editingPostId: Long? = null,
    val title: String = "",
    val propertyType: PropertyType = PropertyType.MKAN,
    val countryName: String = "Pakistan",
    val countryIso2: String = "PK",
    val countryFlag: String = "🇵🇰",
    val dialCode: String = "+92",
    val currencyCode: String = "PKR",
    val currencySymbol: String = "₨",
    val city: String = "Lahore",
    val area: String = "",
    val price: String = "",
    val description: String = "",
    val phoneNumber: String = "+92",
    val whatsappNumber: String = "",
    val sameAsPhoneForWhatsapp: Boolean = true,
    val imagePaths: List<String> = emptyList(),
    val latitude: Double? = null,
    val longitude: Double? = null,
    val isDetectingLocation: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
)

class RentalViewModel(
    private val repository: RentalRepository,
    private val profileStore: UserProfileStore,
    private val locationRepository: WorldLocationRepository,
    private val liveLocationHelper: LiveLocationHelper
) : ViewModel() {

    private val _countries = MutableStateFlow<List<CountryInfo>>(emptyList())
    val countries: StateFlow<List<CountryInfo>> = _countries.asStateFlow()

    private val _filterState = MutableStateFlow(FilterState())
    val filterState: StateFlow<FilterState> = _filterState.asStateFlow()

    private val _postFormState = MutableStateFlow(PostFormState())
    val postFormState: StateFlow<PostFormState> = _postFormState.asStateFlow()

    private val _uiMessage = MutableStateFlow<String?>(null)
    val uiMessage: StateFlow<String?> = _uiMessage.asStateFlow()

    private val _detectedLocality = MutableStateFlow(DeviceLocality())
    val detectedLocality: StateFlow<DeviceLocality> = _detectedLocality.asStateFlow()

    val profile: StateFlow<UserProfile> = profileStore.profileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserProfile())

    val myPosts: StateFlow<List<PropertyPost>> = repository.myPosts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private var refreshLocalityJob: Job? = null
    private var homeLiveLocationJob: Job? = null
    private var formLiveLocationJob: Job? = null

    private val _activeDetailPostId = MutableStateFlow<Long?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeDetailPost: StateFlow<PropertyPost?> = _activeDetailPostId
        .flatMapLatest { postId ->
            if (postId == null) flowOf(null) else repository.observePostById(postId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val activePostComments: StateFlow<List<PostComment>> = _activeDetailPostId
        .flatMapLatest { postId ->
            if (postId == null) flowOf(emptyList()) else repository.observeCommentsForPost(postId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val filteredPosts: StateFlow<List<PropertyPost>> = combine(
        repository.allPosts,
        _filterState,
        _detectedLocality
    ) { posts, filter, locality ->
        rankAndFilterPosts(posts, filter, locality)
    }
        .conflate()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            val loadedCountries = locationRepository.getCountries()
            _countries.value = loadedCountries
            seedSamplePostsIfEmpty()
            detectAndApplyDeviceLocality(loadedCountries)
        }
    }

    fun refreshDeviceLocality() {
        refreshLocalityJob?.cancel()
        refreshLocalityJob = viewModelScope.launch {
            val list = _countries.value.ifEmpty { locationRepository.getCountries() }
            detectAndApplyDeviceLocality(list)
        }
    }

    private suspend fun detectAndApplyDeviceLocality(loadedCountries: List<CountryInfo>) {
        val currentProfile = profileStore.profileFlow.first()
        val detected = liveLocationHelper.detectBestDeviceLocality(
            countries = loadedCountries,
            fallbackCountry = currentProfile.country,
            fallbackCity = currentProfile.city
        )

        val matchedCountry = locationRepository.findCountry(loadedCountries, detected.countryIso)
            ?: locationRepository.findCountry(loadedCountries, detected.countryName)
            ?: findCountryFromLocale(loadedCountries)

        val resolvedCity = detected.city.ifBlank {
            currentProfile.city.ifBlank { matchedCountry?.cities?.firstOrNull().orEmpty() }
        }

        val resolvedLocality = DeviceLocality(
            countryName = matchedCountry?.name ?: detected.countryName,
            countryIso = matchedCountry?.iso2 ?: detected.countryIso,
            countryFlag = matchedCountry?.flag ?: "🌍",
            city = resolvedCity,
            area = detected.area,
            latitude = detected.latitude,
            longitude = detected.longitude,
            sourceLabel = detected.source.label,
            isReady = true
        )
        _detectedLocality.value = resolvedLocality

        if (matchedCountry != null) {
            _postFormState.update { s ->
                if (s.editingPostId == null && s.title.isBlank()) {
                    s.copy(
                        countryName = matchedCountry.name,
                        countryIso2 = matchedCountry.iso2,
                        countryFlag = matchedCountry.flag,
                        dialCode = matchedCountry.dialCode,
                        currencyCode = matchedCountry.currencyCode,
                        currencySymbol = matchedCountry.currencySymbol,
                        city = resolvedCity.ifBlank { matchedCountry.cities.firstOrNull().orEmpty() },
                        area = detected.area.ifBlank { s.area },
                        phoneNumber = currentProfile.phone.ifBlank { matchedCountry.dialCode },
                        latitude = detected.latitude ?: s.latitude,
                        longitude = detected.longitude ?: s.longitude
                    )
                } else s
            }
        }
    }

    private suspend fun seedSamplePostsIfEmpty() {
        val existing = repository.allPosts.first()
        if (existing.isNotEmpty()) return
        val now = System.currentTimeMillis()
        repository.insertDemoPosts(
            listOf(
                PropertyPost(
                    title = "Luxury 4-Bedroom Family Mkan with Lawn",
                    propertyType = PropertyType.MKAN.name,
                    country = "Pakistan",
                    countryFlag = "🇵🇰",
                    city = "Lahore",
                    area = "DHA Phase 6",
                    currencyCode = "PKR",
                    currencySymbol = "₨",
                    price = 145000.0,
                    description = "Brand new 1-Kanal corner house with solar backup, car porch, and modern kitchen near park.",
                    phoneNumber = "+923001234567",
                    whatsappNumber = "+923001234567",
                    imageUris = "drawable:img_house_sample",
                    ownerName = "Hassan Raza",
                    isMine = false,
                    createdAt = now - 300_000,
                    updatedAt = now - 300_000
                ),
                PropertyPost(
                    title = "Skyline 2-Bed Furnished Apartment",
                    propertyType = PropertyType.APARTMENT.name,
                    country = "United Arab Emirates",
                    countryFlag = "🇦🇪",
                    city = "Dubai",
                    area = "Business Bay",
                    currencyCode = "AED",
                    currencySymbol = "د.إ",
                    price = 9500.0,
                    description = "Bright high-floor apartment with balcony canal view, gym, pool, and 24/7 security.",
                    phoneNumber = "+971501234567",
                    whatsappNumber = "+971501234567",
                    imageUris = "drawable:img_apartment_sample",
                    ownerName = "Al Noor Properties",
                    isMine = false,
                    createdAt = now - 200_000,
                    updatedAt = now - 200_000
                ),
                PropertyPost(
                    title = "Main Road Corner Commercial Dukan",
                    propertyType = PropertyType.DUKAN.name,
                    country = "Pakistan",
                    countryFlag = "🇵🇰",
                    city = "Karachi",
                    area = "Gulshan-e-Iqbal Block 13D",
                    currencyCode = "PKR",
                    currencySymbol = "₨",
                    price = 65000.0,
                    description = "High footfall ground-floor shop ideal for pharmacy, mart, mobile store, or boutique.",
                    phoneNumber = "+923211234567",
                    whatsappNumber = "+923211234567",
                    imageUris = "drawable:img_shop_sample",
                    ownerName = "Bilal Traders",
                    isMine = false,
                    createdAt = now - 100_000,
                    updatedAt = now - 100_000
                )
            )
        )
    }

    private fun findCountryFromLocale(list: List<CountryInfo>): CountryInfo? {
        val iso = Locale.getDefault().country
        return locationRepository.findCountry(list, iso)
            ?: locationRepository.findCountry(list, "PK")
            ?: list.firstOrNull()
    }

    private fun locationRelevanceScore(post: PropertyPost, query: String): Int {
        var score = 0
        if (post.city.equals(query, ignoreCase = true)) score += 100
        else if (post.city.startsWith(query, ignoreCase = true)) score += 80
        else if (post.city.contains(query, ignoreCase = true)) score += 60

        if (post.area.equals(query, ignoreCase = true)) score += 95
        else if (post.area.startsWith(query, ignoreCase = true)) score += 75
        else if (post.area.contains(query, ignoreCase = true)) score += 55

        if (post.title.contains(query, ignoreCase = true)) score += 20
        if (post.country.contains(query, ignoreCase = true)) score += 15
        return score
    }

    // --- Home Filters ---

    fun updateSearchQuery(query: String) = _filterState.update { it.copy(searchQuery = query) }

    fun setPropertyTypeFilter(type: PropertyType?) = _filterState.update { it.copy(propertyType = type) }

    fun setCountryFilter(country: CountryInfo?) {
        _filterState.update { it.copy(countryName = country?.name, city = null) }
    }

    fun setCityFilter(city: String?) {
        _filterState.update { it.copy(city = city?.takeIf { c -> c.isNotBlank() }) }
    }

    fun setSortOrder(order: SortOrder) = _filterState.update { it.copy(sortOrder = order) }

    fun clearAllFilters() {
        _filterState.value = FilterState()
    }

    fun quickSearchCityOrArea(term: String) {
        _filterState.update { it.copy(searchQuery = term, countryName = null, city = null) }
    }

    fun detectLiveLocationForHomeFilter() {
        homeLiveLocationJob?.cancel()
        homeLiveLocationJob = viewModelScope.launch {
            val result = liveLocationHelper.detectCurrentLocation()
            val list = _countries.value
            if (result.isSuccess) {
                val loc = result.getOrThrow()
                val matched = locationRepository.findCountry(list, loc.countryIso)
                    ?: locationRepository.findCountry(list, loc.countryName)
                val city = loc.city.ifBlank { loc.area }
                _detectedLocality.value = DeviceLocality(
                    countryName = matched?.name ?: loc.countryName,
                    countryIso = matched?.iso2 ?: loc.countryIso,
                    countryFlag = matched?.flag ?: "🌍",
                    city = city,
                    area = loc.area,
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    sourceLabel = LocationSource.GPS.label,
                    isReady = true
                )
                _filterState.update {
                    it.copy(
                        countryName = matched?.name ?: loc.countryName.takeIf { n -> n.isNotBlank() },
                        city = loc.city.takeIf { c -> c.isNotBlank() },
                        searchQuery = ""
                    )
                }
                val label = listOf(loc.city, matched?.name ?: loc.countryName)
                    .filter { it.isNotBlank() }
                    .joinToString(", ")
                _uiMessage.value = "Showing properties in $label"
            } else {
                // Fall back seamlessly to network/device locality even if GPS failed
                detectAndApplyDeviceLocality(list)
                val auto = _detectedLocality.value
                _filterState.update {
                    it.copy(
                        countryName = null,
                        city = auto.city.takeIf { c -> c.isNotBlank() },
                        searchQuery = ""
                    )
                }
                _uiMessage.value = if (auto.city.isNotBlank()) {
                    "Auto-detected ${auto.city} (${auto.sourceLabel})"
                } else {
                    result.exceptionOrNull()?.message ?: "Using device region priority."
                }
            }
        }
    }

    // --- Post Form Management ---

    fun resetPostFormForNew() {
        val currentProfile = profile.value
        val list = _countries.value
        val country = locationRepository.findCountry(list, currentProfile.country)
            ?: findCountryFromLocale(list)
        val fallbackCurrency = if (country == null) {
            locationRepository.detectCurrencyFallback(Locale.getDefault().country)
        } else {
            country.currencyCode to country.currencySymbol
        }
        _postFormState.value = PostFormState(
            countryName = country?.name ?: currentProfile.country,
            countryIso2 = country?.iso2 ?: "PK",
            countryFlag = country?.flag ?: "🇵🇰",
            dialCode = country?.dialCode ?: "+92",
            currencyCode = fallbackCurrency.first,
            currencySymbol = fallbackCurrency.second,
            city = currentProfile.city.ifBlank { country?.cities?.firstOrNull().orEmpty() },
            phoneNumber = currentProfile.phone.ifBlank { country?.dialCode ?: "+92" },
            whatsappNumber = currentProfile.whatsapp
        )
    }

    fun startEditingPost(post: PropertyPost) {
        val list = _countries.value
        val matched = locationRepository.findCountry(list, post.country)
        _postFormState.value = PostFormState(
            editingPostId = post.id,
            title = post.title,
            propertyType = post.typeEnum(),
            countryName = post.country,
            countryIso2 = matched?.iso2 ?: "PK",
            countryFlag = post.countryFlag.ifBlank { matched?.flag ?: "🌍" },
            dialCode = matched?.dialCode ?: "+1",
            currencyCode = post.currencyCode,
            currencySymbol = post.currencySymbol,
            city = post.city,
            area = post.area,
            price = post.price.toLong().toString(),
            description = post.description,
            phoneNumber = post.phoneNumber,
            whatsappNumber = post.whatsappNumber,
            sameAsPhoneForWhatsapp = post.whatsappNumber.isBlank() || post.whatsappNumber == post.phoneNumber,
            imagePaths = post.imageList(),
            latitude = post.latitude,
            longitude = post.longitude
        )
    }

    fun onFormTitleChange(value: String) = _postFormState.update { it.copy(title = value, errorMessage = null) }
    fun onFormTypeChange(type: PropertyType) = _postFormState.update { it.copy(propertyType = type) }

    fun onFormCountrySelected(country: CountryInfo) {
        _postFormState.update { current ->
            val updatedCity = if (country.cities.any { it.equals(current.city, ignoreCase = true) }) {
                current.city
            } else {
                country.cities.firstOrNull().orEmpty()
            }
            val updatedPhone = if (current.phoneNumber.isBlank() || current.phoneNumber.length <= 5) {
                country.dialCode
            } else {
                current.phoneNumber
            }
            current.copy(
                countryName = country.name,
                countryIso2 = country.iso2,
                countryFlag = country.flag,
                dialCode = country.dialCode,
                currencyCode = country.currencyCode,
                currencySymbol = country.currencySymbol,
                city = updatedCity,
                phoneNumber = updatedPhone,
                errorMessage = null
            )
        }
    }

    fun onFormCityChange(city: String) = _postFormState.update { it.copy(city = city, errorMessage = null) }
    fun onFormAreaChange(area: String) = _postFormState.update { it.copy(area = area, errorMessage = null) }
    fun onFormPriceChange(price: String) = _postFormState.update {
        it.copy(price = price.filter { ch -> ch.isDigit() }, errorMessage = null)
    }
    fun onFormDescriptionChange(desc: String) = _postFormState.update { it.copy(description = desc, errorMessage = null) }
    fun onFormPhoneChange(phone: String) = _postFormState.update { it.copy(phoneNumber = phone, errorMessage = null) }
    fun onFormWhatsappToggle(same: Boolean) = _postFormState.update { it.copy(sameAsPhoneForWhatsapp = same) }
    fun onFormWhatsappChange(wa: String) = _postFormState.update { it.copy(whatsappNumber = wa) }

    fun addPickedImages(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val savedPaths = uris.mapNotNull { uri ->
                ImageStorageHelper.copyImageToAppStorage(context, uri, "property_images")
            }
            _postFormState.update { state ->
                val merged = (state.imagePaths + savedPaths).distinct().take(6)
                state.copy(imagePaths = merged)
            }
        }
    }

    fun removeFormImage(path: String) {
        _postFormState.update { it.copy(imagePaths = it.imagePaths - path) }
    }

    fun detectLiveLocationForForm() {
        formLiveLocationJob?.cancel()
        formLiveLocationJob = viewModelScope.launch {
            _postFormState.update { it.copy(isDetectingLocation = true, errorMessage = null) }
            val result = liveLocationHelper.detectCurrentLocation()
            result.onSuccess { loc ->
                val list = _countries.value
                val matched = locationRepository.findCountry(list, loc.countryIso)
                    ?: locationRepository.findCountry(list, loc.countryName)
                val fallbackCurrency = if (matched != null) {
                    matched.currencyCode to matched.currencySymbol
                } else {
                    locationRepository.detectCurrencyFallback(loc.countryIso)
                }

                _postFormState.update { current ->
                    current.copy(
                        countryName = matched?.name ?: loc.countryName.ifBlank { current.countryName },
                        countryIso2 = matched?.iso2 ?: loc.countryIso.ifBlank { current.countryIso2 },
                        countryFlag = matched?.flag ?: current.countryFlag,
                        dialCode = matched?.dialCode ?: current.dialCode,
                        currencyCode = fallbackCurrency.first,
                        currencySymbol = fallbackCurrency.second,
                        city = loc.city.ifBlank { matched?.cities?.firstOrNull() ?: current.city },
                        area = loc.area.ifBlank { current.area },
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        isDetectingLocation = false
                    )
                }
                _uiMessage.value = "Detected ${loc.city.ifBlank { loc.countryName }} (${fallbackCurrency.first})"
            }.onFailure { err ->
                _postFormState.update {
                    it.copy(
                        isDetectingLocation = false,
                        errorMessage = err.message ?: "Unable to detect live GPS location."
                    )
                }
            }
        }
    }

    fun submitPostForm(onSaved: () -> Unit) {
        val s = _postFormState.value
        if (s.isSaving) return
        val title = s.title.trim()
        val city = s.city.trim()
        val area = s.area.trim()
        val priceVal = s.price.toDoubleOrNull() ?: 0.0
        val phone = s.phoneNumber.trim()
        val whatsapp = if (s.sameAsPhoneForWhatsapp) phone else s.whatsappNumber.trim()

        val error = when {
            title.length < 3 -> "Please enter a property title (at least 3 characters)."
            city.isBlank() -> "Please select or enter a city."
            area.isBlank() -> "Please enter the area / sector / street."
            priceVal <= 0.0 -> "Please enter a valid rental price."
            phone.length < 6 -> "Please enter a valid contact phone number."
            else -> null
        }

        if (error != null) {
            _postFormState.update { it.copy(errorMessage = error) }
            return
        }

        viewModelScope.launch {
            _postFormState.update { it.copy(isSaving = true) }
            val existing = s.editingPostId?.let { repository.getPostById(it) }
            val finalImages = if (s.imagePaths.isNotEmpty()) {
                s.imagePaths
            } else {
                listOf(
                    when (s.propertyType) {
                        PropertyType.MKAN -> "drawable:img_house_sample"
                        PropertyType.APARTMENT -> "drawable:img_apartment_sample"
                        PropertyType.DUKAN -> "drawable:img_shop_sample"
                    }
                )
            }

            val post = PropertyPost(
                id = existing?.id ?: 0L,
                title = title,
                propertyType = s.propertyType.name,
                country = s.countryName,
                countryFlag = s.countryFlag,
                city = city,
                area = area,
                currencyCode = s.currencyCode,
                currencySymbol = s.currencySymbol,
                price = priceVal,
                description = s.description.trim().ifBlank { "Available for rent in $area, $city." },
                phoneNumber = phone,
                whatsappNumber = whatsapp,
                imageUris = finalImages.joinToString("|"),
                ownerName = profile.value.fullName,
                latitude = s.latitude,
                longitude = s.longitude,
                isMine = true,
                viewsCount = existing?.viewsCount ?: 0,
                likesCount = existing?.likesCount ?: 0,
                isLiked = existing?.isLiked ?: false,
                commentsCount = existing?.commentsCount ?: 0,
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            repository.savePost(post)
            _postFormState.update { it.copy(isSaving = false) }
            resetPostFormForNew()
            _uiMessage.value = if (existing != null) "Property post updated!" else "Property post saved & live on Home!"
            onSaved()
        }
    }

    fun openPostDetail(postId: Long) {
        _activeDetailPostId.value = postId
        viewModelScope.launch {
            repository.incrementViews(postId)
        }
    }

    fun closePostDetail() {
        _activeDetailPostId.value = null
    }

    fun toggleLike(post: PropertyPost) {
        viewModelScope.launch {
            repository.toggleLike(post.id, post.isLiked)
        }
    }

    fun addComment(postId: Long, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val insertedId = repository.addComment(
                postId = postId,
                authorName = profile.value.fullName,
                text = trimmed
            )
            if (insertedId != null) {
                _uiMessage.value = "Comment posted!"
            }
        }
    }

    fun deletePost(postId: Long) {
        viewModelScope.launch {
            repository.deletePost(postId)
            if (_activeDetailPostId.value == postId) {
                _activeDetailPostId.value = null
            }
            _uiMessage.value = "Post deleted."
        }
    }

    fun updateProfilePhoto(context: Context, uri: Uri) {
        viewModelScope.launch {
            val savedPath = ImageStorageHelper.copyProfileAvatar(context, uri)
            if (savedPath != null) {
                profileStore.updateAvatarPath(savedPath)
                _uiMessage.value = "Profile photo updated!"
            }
        }
    }

    fun saveProfileDetails(newProfile: UserProfile) {
        viewModelScope.launch {
            profileStore.updateProfile(newProfile)
            _uiMessage.value = "Profile saved!"
        }
    }

    fun showMessage(message: String) {
        _uiMessage.value = message
    }

    fun consumeMessage() {
        _uiMessage.value = null
    }

    companion object {
        fun formatPrice(amount: Double, currencyCode: String, currencySymbol: String): String {
            val formatted = NumberFormat.getNumberInstance(Locale.US).format(amount.toLong())
            return "$currencyCode $currencySymbol$formatted"
        }

        fun formatCompactCount(count: Int): String {
            return when {
                count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000.0).replace(".0M", "M")
                count >= 1_000 -> String.format(Locale.US, "%.1fK", count / 1_000.0).replace(".0K", "K")
                else -> count.toString()
            }
        }

        private data class RankedPost(
            val post: PropertyPost,
            val queryScore: Int,
            val localityScore: Int
        )

        fun rankAndFilterPosts(
            posts: List<PropertyPost>,
            filter: FilterState,
            locality: DeviceLocality
        ): List<PropertyPost> {
            val q = filter.searchQuery.trim()
            val hasQuery = q.isNotEmpty()
            val filterCountry = filter.countryName?.takeIf { it.isNotBlank() }
            val filterCity = filter.city?.takeIf { it.isNotBlank() }
            val useLocalityRanking = filter.sortOrder == SortOrder.RELEVANCE_NEWEST

            // Single O(N) pass for filtering + score precomputation so sorting never recalculates Haversine/strings
            val candidates = ArrayList<RankedPost>(posts.size)
            for (post in posts) {
                if (filter.propertyType != null && post.typeEnum() != filter.propertyType) continue
                if (filterCountry != null && !post.country.equals(filterCountry, ignoreCase = true)) continue
                if (filterCity != null && !post.city.equals(filterCity, ignoreCase = true)) continue

                val qScore = if (hasQuery) {
                    val s = queryRelevanceScore(post, q)
                    if (s == 0 && !post.description.contains(q, ignoreCase = true) && !post.propertyType.contains(q, ignoreCase = true)) {
                        continue
                    }
                    s
                } else {
                    0
                }

                val lScore = if (useLocalityRanking) deviceLocalityScore(post, locality) else 0
                candidates.add(RankedPost(post, qScore, lScore))
            }

            candidates.sortWith { a, b ->
                if (hasQuery && a.queryScore != b.queryScore) {
                    return@sortWith b.queryScore.compareTo(a.queryScore)
                }
                when (filter.sortOrder) {
                    SortOrder.RELEVANCE_NEWEST -> {
                        if (a.localityScore != b.localityScore) {
                            b.localityScore.compareTo(a.localityScore)
                        } else {
                            b.post.updatedAt.compareTo(a.post.updatedAt)
                        }
                    }
                    SortOrder.PRICE_LOW_HIGH -> a.post.price.compareTo(b.post.price)
                    SortOrder.PRICE_HIGH_LOW -> b.post.price.compareTo(a.post.price)
                }
            }

            return candidates.map { it.post }
        }

        private fun queryRelevanceScore(post: PropertyPost, query: String): Int {
            var score = 0
            if (post.city.equals(query, ignoreCase = true)) score += 100
            else if (post.city.startsWith(query, ignoreCase = true)) score += 80
            else if (post.city.contains(query, ignoreCase = true)) score += 60

            if (post.area.equals(query, ignoreCase = true)) score += 95
            else if (post.area.startsWith(query, ignoreCase = true)) score += 75
            else if (post.area.contains(query, ignoreCase = true)) score += 55

            if (post.title.contains(query, ignoreCase = true)) score += 20
            if (post.country.contains(query, ignoreCase = true)) score += 15
            return score
        }

        fun deviceLocalityScore(post: PropertyPost, locality: DeviceLocality): Int {
            var score = 0
            val userCity = locality.city.trim()
            val userArea = locality.area.trim()
            val userCountry = locality.countryName.trim()

            if (userCity.isNotEmpty()) {
                when {
                    post.city.equals(userCity, ignoreCase = true) -> score += 500
                    post.city.contains(userCity, ignoreCase = true) ||
                        userCity.contains(post.city, ignoreCase = true) -> score += 320
                }
            }

            if (userArea.isNotEmpty()) {
                when {
                    post.area.equals(userArea, ignoreCase = true) -> score += 250
                    post.area.contains(userArea, ignoreCase = true) ||
                        userArea.contains(post.area, ignoreCase = true) -> score += 150
                }
            }

            val dLat = locality.latitude
            val dLon = locality.longitude
            val pLat = post.latitude
            val pLon = post.longitude
            if (dLat != null && dLon != null && pLat != null && pLon != null) {
                val distKm = LiveLocationHelper.haversineKm(dLat, dLon, pLat, pLon)
                score += when {
                    distKm <= 5.0 -> 220
                    distKm <= 20.0 -> 160
                    distKm <= 60.0 -> 100
                    distKm <= 150.0 -> 40
                    else -> 0
                }
            }

            if (userCountry.isNotEmpty() && post.country.equals(userCountry, ignoreCase = true)) {
                score += 120
            }
            return score
        }

        fun factory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val appContext = context.applicationContext
                val db = RentalDatabase.getInstance(appContext)
                return RentalViewModel(
                    repository = RentalRepository(db.rentalDao()),
                    profileStore = UserProfileStore(appContext),
                    locationRepository = WorldLocationRepository(appContext),
                    liveLocationHelper = LiveLocationHelper(appContext)
                ) as T
            }
        }
    }
}
