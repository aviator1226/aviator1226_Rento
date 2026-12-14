package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.location.CountryInfo
import com.example.data.model.PropertyPost
import com.example.data.model.UserProfile
import com.example.ui.components.CountryPickerModalSheet
import com.example.ui.components.PropertyDetailBottomSheet
import com.example.ui.components.PropertyPostCard
import com.example.ui.theme.AreaBlack
import com.example.ui.theme.CityGreen
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.util.ContactIntentHelper
import com.example.util.ImageStorageHelper

@Composable
fun ProfileScreen(
    profile: UserProfile,
    countries: List<CountryInfo>,
    myPosts: List<PropertyPost>,
    onUpdateProfilePhoto: (Uri) -> Unit,
    onSaveProfileDetails: (UserProfile) -> Unit,
    onEditPost: (PropertyPost) -> Unit,
    onDeletePost: (Long) -> Unit,
    onQuickSearchLocation: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isEditingProfile by remember { mutableStateOf(false) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var postPendingDelete by remember { mutableStateOf<PropertyPost?>(null) }
    var detailPost by remember { mutableStateOf<PropertyPost?>(null) }

    var fullName by remember(profile.fullName) { mutableStateOf(profile.fullName) }
    var phone by remember(profile.phone) { mutableStateOf(profile.phone) }
    var whatsapp by remember(profile.whatsapp) { mutableStateOf(profile.whatsapp) }
    var countryName by remember(profile.country) { mutableStateOf(profile.country) }
    var city by remember(profile.city) { mutableStateOf(profile.city) }
    var bio by remember(profile.bio) { mutableStateOf(profile.bio) }

    LaunchedEffect(profile) {
        fullName = profile.fullName
        phone = profile.phone
        whatsapp = profile.whatsapp
        countryName = profile.country
        city = profile.city
        bio = profile.bio
    }

    val matchedCountry = remember(countries, countryName) {
        countries.firstOrNull { it.name.equals(countryName, ignoreCase = true) }
    }

    val profilePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUpdateProfilePhoto(uri)
        }
    }

    val avatarRequest = remember(profile.avatarPath, context) {
        ImageStorageHelper.resolveImageModel(profile.avatarPath)?.let { model ->
            ImageRequest.Builder(context)
                .data(model)
                .size(240, 240)
                .crossfade(false)
                .build()
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "profile_header") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, Color(0xFFD2DDD5)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(104.dp)
                                .clickable {
                                    profilePhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("btn_upload_profile_pic")
                        ) {
                            if (avatarRequest != null) {
                                AsyncImage(
                                    model = avatarRequest,
                                    contentDescription = "Profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(EmeraldContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Person,
                                        contentDescription = "Default profile avatar",
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(52.dp)
                                    )
                                }
                            }

                            Surface(
                                color = EmeraldPrimary,
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.AddAPhoto,
                                        contentDescription = "Upload profile photo",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Text(
                            text = profile.fullName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = AreaBlack,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = buildString {
                                append(matchedCountry?.flag ?: "🌍")
                                append(" ")
                                append(profile.country)
                                if (profile.city.isNotBlank()) append(" • ${profile.city}")
                                matchedCountry?.let { append(" • ${it.currencyCode} (${it.currencySymbol})") }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = CityGreen,
                            fontWeight = FontWeight.Bold
                        )
                        if (profile.phone.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = profile.phone,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    profilePhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Upload Pic")
                            }

                            Button(
                                onClick = { isEditingProfile = !isEditingProfile },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("btn_toggle_edit_profile")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isEditingProfile) "Close Edit" else "Edit Profile")
                            }
                        }
                    }
                }
            }

            if (isEditingProfile) {
                item(key = "profile_editor") {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Account & Default Location",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                label = { Text("Full Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = bio,
                                onValueChange = { bio = it },
                                label = { Text("Bio / Agency Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("Phone Number") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = whatsapp,
                                onValueChange = { whatsapp = it },
                                label = { Text("WhatsApp Number") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showCountryPicker = true }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Public, contentDescription = null, tint = EmeraldPrimary)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "${matchedCountry?.flag ?: "🌍"} $countryName" +
                                                (matchedCountry?.let { " (${it.currencyCode})" } ?: ""),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null)
                                }
                            }

                            OutlinedTextField(
                                value = city,
                                onValueChange = { city = it },
                                label = { Text("Default City") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = {
                                    onSaveProfileDetails(
                                        profile.copy(
                                            fullName = fullName.ifBlank { "Rento User" },
                                            bio = bio,
                                            phone = phone,
                                            whatsapp = whatsapp.ifBlank { phone },
                                            country = countryName,
                                            city = city
                                        )
                                    )
                                    isEditingProfile = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Save Profile", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item(key = "stats_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = EmeraldContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "${myPosts.size}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "My Saved Posts",
                                style = MaterialTheme.typography.labelLarge,
                                color = AreaBlack
                            )
                        }
                    }
                    Surface(
                        color = Color(0xFFEFF6FF),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = matchedCountry?.currencyCode ?: "PKR",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color(0xFF1D4ED8),
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Active Currency",
                                style = MaterialTheme.typography.labelLarge,
                                color = AreaBlack
                            )
                        }
                    }
                }
            }

            item(key = "my_posts_header") {
                Text(
                    text = "My Saved Rental Posts (${myPosts.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = AreaBlack,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            if (myPosts.isEmpty()) {
                item(key = "my_posts_empty") {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color(0xFFD2DDD5)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "You haven't saved any rental posts yet. Tap Post Form to add a Dukan, Mkan, or Apartment.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(
                    items = myPosts,
                    key = { "my_post_${it.id}" },
                    contentType = { "my_post_card" }
                ) { post ->
                    val onCardClick = remember(post.id) { { detailPost = post } }
                    val onSearchClick = remember(post.id, post.city) { { onQuickSearchLocation(post.city) } }
                    val onCallClick = remember(post.id, post.phoneNumber) {
                        { ContactIntentHelper.dialPhone(context, post.phoneNumber) }
                    }
                    val onWhatsAppClick = remember(post.id, post.whatsappNumber, post.title, post.city, post.area) {
                        {
                            ContactIntentHelper.openWhatsApp(
                                context,
                                post.whatsappNumber,
                                post.title,
                                post.city,
                                post.area
                            )
                        }
                    }
                    val onEdit = remember(post.id) { { onEditPost(post) } }
                    val onDelete = remember(post.id) { { postPendingDelete = post } }
                    PropertyPostCard(
                        post = post,
                        onCardClick = onCardClick,
                        onSearchLocationClick = onSearchClick,
                        onCallClick = onCallClick,
                        onWhatsAppClick = onWhatsAppClick,
                        showOwnerControls = true,
                        onEditClick = onEdit,
                        onDeleteClick = onDelete
                    )
                }
            }

            item(key = "profile_bottom_spacer") { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showCountryPicker) {
        CountryPickerModalSheet(
            countries = countries,
            selectedCountryIsoOrName = countryName,
            allowAllOption = false,
            onSelectCountry = { country ->
                if (country != null) {
                    countryName = country.name
                    if (city.isBlank()) {
                        city = country.cities.firstOrNull().orEmpty()
                    }
                }
            },
            onDismiss = { showCountryPicker = false }
        )
    }

    postPendingDelete?.let { post ->
        AlertDialog(
            onDismissRequest = { postPendingDelete = null },
            title = { Text("Delete Rental Post?") },
            text = {
                Text("Do you want to delete \"${post.title}\" in ${post.city}, ${post.area}?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePost(post.id)
                        postPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                    modifier = Modifier.testTag("btn_confirm_delete_post")
                ) {
                    Text("Yes", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { postPendingDelete = null },
                    modifier = Modifier.testTag("btn_cancel_delete_post")
                ) {
                    Text("No", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    detailPost?.let { post ->
        PropertyDetailBottomSheet(
            post = post,
            onCallClick = { ContactIntentHelper.dialPhone(context, post.phoneNumber) },
            onWhatsAppClick = {
                ContactIntentHelper.openWhatsApp(
                    context,
                    post.whatsappNumber,
                    post.title,
                    post.city,
                    post.area
                )
            },
            onDismiss = { detailPost = null }
        )
    }
}
