package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddHomeWork
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.location.CountryInfo
import com.example.data.model.PropertyPost
import com.example.data.model.PropertyType
import com.example.ui.components.CityPickerModalSheet
import com.example.ui.components.CountryPickerModalSheet
import com.example.ui.components.PropertyDetailBottomSheet
import com.example.ui.components.PropertyPostCard
import com.example.ui.theme.AreaBlack
import com.example.ui.theme.CityGreen
import com.example.ui.theme.DukanAccent
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.viewmodel.DeviceLocality
import com.example.ui.viewmodel.FilterState
import com.example.ui.viewmodel.SortOrder
import com.example.util.ContactIntentHelper
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    posts: List<PropertyPost>,
    countries: List<CountryInfo>,
    filterState: FilterState,
    detectedLocality: DeviceLocality,
    onSearchQueryChange: (String) -> Unit,
    onPropertyTypeFilterChange: (PropertyType?) -> Unit,
    onCountryFilterChange: (CountryInfo?) -> Unit,
    onCityFilterChange: (String?) -> Unit,
    onSortOrderChange: (SortOrder) -> Unit,
    onClearFilters: () -> Unit,
    onQuickSearchLocation: (String) -> Unit,
    onDetectLiveLocation: () -> Unit,
    onRefreshAutoLocality: () -> Unit,
    onOpenPostForm: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var showCountrySheet by remember { mutableStateOf(false) }
    var showCitySheet by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var selectedPostForDetail by remember { mutableStateOf<PropertyPost?>(null) }

    val heroImageRequest = remember(context) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_hero_rental)
            .size(800, 360)
            .crossfade(false)
            .allowHardware(true)
            .build()
    }

    val selectedCountry = remember(countries, filterState.countryName) {
        val name = filterState.countryName
        if (name.isNullOrBlank()) null
        else countries.firstOrNull { it.name.equals(name, ignoreCase = true) }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onDetectLiveLocation()
        } else {
            onRefreshAutoLocality()
            onShowMessage("GPS off hai — auto device location se qareebi shehar ki posts upar dikhayi ja rahi hain.")
        }
    }

    val triggerNearMe: () -> Unit = {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            onDetectLiveLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val hasActiveFilters = filterState.searchQuery.isNotBlank() ||
        filterState.propertyType != null ||
        !filterState.countryName.isNullOrBlank() ||
        !filterState.city.isNullOrBlank() ||
        filterState.sortOrder != SortOrder.RELEVANCE_NEWEST

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "hero_banner") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(188.dp)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    AsyncImage(
                        model = heroImageRequest,
                        contentDescription = "Rento banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xE6042615),
                                        Color(0xAD0D6E3E),
                                        Color(0x40000000)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(color = Color.White)) {
                                            append("RENT")
                                        }
                                        withStyle(SpanStyle(color = Color(0xFFFBBF24))) {
                                            append("O")
                                        }
                                    },
                                    style = TextStyle(
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 46.sp,
                                        lineHeight = 50.sp,
                                        letterSpacing = 3.sp,
                                        shadow = Shadow(
                                            color = Color(0x88000000),
                                            offset = Offset(0f, 4f),
                                            blurRadius = 10f
                                        )
                                    )
                                )
                                Surface(
                                    color = Color(0x33FBBF24),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, Color(0x99FBBF24))
                                ) {
                                    Text(
                                        text = "RENTAL HUB",
                                        color = Color(0xFFFEF3C7),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .padding(top = 4.dp, bottom = 6.dp)
                                    .width(72.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFFFBBF24), Color(0xFF4ADE80))
                                        )
                                    )
                            )
                            Text(
                                text = "Find Mkan, Apartments & Dukan in ${countries.size.coerceAtLeast(300)}+ Countries",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.94f),
                                maxLines = 2
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .clickable(onClick = triggerNearMe)
                                    .testTag("btn_home_near_me")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.MyLocation,
                                        contentDescription = "Detect nearby properties",
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Near Me GPS",
                                        color = EmeraldPrimary,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Surface(
                                color = DukanAccent,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .clickable(onClick = onOpenPostForm)
                                    .testTag("btn_hero_post")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.AddHomeWork,
                                        contentDescription = "Post property",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Post Free",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "search_bar") {
                OutlinedTextField(
                    value = filterState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_input"),
                    placeholder = {
                        Text(
                            "Type even 1 letter of City or Area (e.g. L, D, K)…",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = CityGreen
                        )
                    },
                    trailingIcon = {
                        if (filterState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.testTag("btn_clear_search")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = CityGreen,
                        unfocusedBorderColor = Color(0xFFCBD5E1)
                    )
                )
            }

            item(key = "filters_strip") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = filterState.propertyType == null,
                            onClick = { onPropertyTypeFilterChange(null) },
                            label = { Text("All Types") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldPrimary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("filter_type_all")
                        )
                        PropertyType.entries.forEach { type ->
                            val icon = when (type) {
                                PropertyType.MKAN -> Icons.Rounded.Home
                                PropertyType.APARTMENT -> Icons.Rounded.Apartment
                                PropertyType.DUKAN -> Icons.Rounded.Storefront
                            }
                            FilterChip(
                                selected = filterState.propertyType == type,
                                onClick = {
                                    onPropertyTypeFilterChange(
                                        if (filterState.propertyType == type) null else type
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                },
                                label = { Text(type.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldPrimary,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = Color.White
                                ),
                                modifier = Modifier.testTag("filter_type_${type.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = selectedCountry != null,
                            onClick = { showCountrySheet = true },
                            leadingIcon = {
                                Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(17.dp))
                            },
                            label = {
                                Text(
                                    selectedCountry?.let { "${it.flag} ${it.name}" }
                                        ?: "Country (${countries.size.coerceAtLeast(300)}+)"
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldPrimary
                            ),
                            modifier = Modifier.testTag("filter_country_chip")
                        )

                        if (selectedCountry != null) {
                            FilterChip(
                                selected = !filterState.city.isNullOrBlank(),
                                onClick = { showCitySheet = true },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.LocationCity,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                },
                                label = {
                                    Text(filterState.city ?: "All Cities")
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldContainer,
                                    selectedLabelColor = CityGreen
                                ),
                                modifier = Modifier.testTag("filter_city_chip")
                            )
                        }

                        Box {
                            FilterChip(
                                selected = filterState.sortOrder != SortOrder.RELEVANCE_NEWEST,
                                onClick = { showSortMenu = true },
                                leadingIcon = {
                                    Icon(Icons.Rounded.SwapVert, contentDescription = null, modifier = Modifier.size(17.dp))
                                },
                                label = { Text(filterState.sortOrder.label) },
                                modifier = Modifier.testTag("filter_sort_chip")
                            )
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                SortOrder.entries.forEach { order ->
                                    DropdownMenuItem(
                                        text = { Text(order.label) },
                                        onClick = {
                                            onSortOrderChange(order)
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        if (hasActiveFilters) {
                            TextButton(
                                onClick = onClearFilters,
                                modifier = Modifier.testTag("btn_clear_filters")
                            ) {
                                Icon(Icons.Rounded.ClearAll, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reset")
                            }
                        }
                    }
                }
            }

            if (detectedLocality.isReady && detectedLocality.city.isNotBlank()) {
                item(key = "auto_locality_pill") {
                    Surface(
                        color = EmeraldContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CityGreen.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onRefreshAutoLocality() }
                            .testTag("auto_locality_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Rounded.MyLocation,
                                    contentDescription = null,
                                    tint = CityGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = "${detectedLocality.countryFlag} ${detectedLocality.city}, ${detectedLocality.countryName} • Top Priority (${detectedLocality.sourceLabel})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CityGreen,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            item(key = "results_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (filterState.searchQuery.isNotBlank()) {
                            "Top matches for \"${filterState.searchQuery.trim()}\" (${posts.size})"
                        } else {
                            "Available Rentals (${posts.size})"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = AreaBlack,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "City • Area",
                        style = MaterialTheme.typography.labelMedium,
                        color = CityGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (posts.isEmpty()) {
                item(key = "empty_state") {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, Color(0xFFD2DDD5)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Rounded.SearchOff,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(52.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "No matching properties found",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Try clearing filters or post a new rental listing right away.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (hasActiveFilters) {
                                    Button(
                                        onClick = onClearFilters,
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                                    ) {
                                        Text("Reset Filters")
                                    }
                                }
                                Button(
                                    onClick = onOpenPostForm,
                                    colors = ButtonDefaults.buttonColors(containerColor = DukanAccent)
                                ) {
                                    Text("Post Rental")
                                }
                            }
                        }
                    }
                }
            } else {
                items(
                    items = posts,
                    key = { it.id },
                    contentType = { "property_card" }
                ) { post ->
                    val isInDetectedCity = remember(post.city, detectedLocality.city) {
                        detectedLocality.city.isNotBlank() &&
                            post.city.equals(detectedLocality.city, ignoreCase = true)
                    }
                    val onCardClick = remember(post.id) { { selectedPostForDetail = post } }
                    val onSearchClick = remember(post.id, post.city) {
                        {
                            onQuickSearchLocation(post.city)
                            coroutineScope.launch { listState.scrollToItem(1) }
                            Unit
                        }
                    }
                    val onCallClick = remember(post.id, post.phoneNumber) {
                        { ContactIntentHelper.dialPhone(context, post.phoneNumber) }
                    }
                    val onWhatsAppClick = remember(post.id, post.whatsappNumber, post.title, post.city, post.area) {
                        {
                            ContactIntentHelper.openWhatsApp(
                                context = context,
                                rawWhatsApp = post.whatsappNumber,
                                propertyTitle = post.title,
                                city = post.city,
                                area = post.area
                            )
                        }
                    }
                    PropertyPostCard(
                        post = post,
                        onCardClick = onCardClick,
                        onSearchLocationClick = onSearchClick,
                        onCallClick = onCallClick,
                        onWhatsAppClick = onWhatsAppClick,
                        isLocalCity = isInDetectedCity,
                        showOwnerControls = false
                    )
                }
            }

            item(key = "bottom_spacer") { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showCountrySheet) {
        CountryPickerModalSheet(
            countries = countries,
            selectedCountryIsoOrName = filterState.countryName,
            allowAllOption = true,
            onSelectCountry = { onCountryFilterChange(it) },
            onDismiss = { showCountrySheet = false }
        )
    }

    if (showCitySheet && selectedCountry != null) {
        CityPickerModalSheet(
            country = selectedCountry,
            selectedCity = filterState.city,
            allowCustomCity = false,
            allowAllOption = true,
            onSelectCity = { onCityFilterChange(it) },
            onDismiss = { showCitySheet = false }
        )
    }

    selectedPostForDetail?.let { detailPost ->
        PropertyDetailBottomSheet(
            post = detailPost,
            onCallClick = { ContactIntentHelper.dialPhone(context, detailPost.phoneNumber) },
            onWhatsAppClick = {
                ContactIntentHelper.openWhatsApp(
                    context = context,
                    rawWhatsApp = detailPost.whatsappNumber,
                    propertyTitle = detailPost.title,
                    city = detailPost.city,
                    area = detailPost.area
                )
            },
            onDismiss = { selectedPostForDetail = null }
        )
    }
}
