package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.ui.components.PropertyDetailBottomSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PostFormScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.RentalHomeTheme
import com.example.ui.viewmodel.RentalViewModel
import com.example.util.ContactIntentHelper
import kotlinx.coroutines.delay

enum class RentalDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    POST("Post Form", Icons.Rounded.AddBox, Icons.Outlined.AddBox, "nav_post"),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Coil.setImageLoader(
            ImageLoader.Builder(applicationContext)
                .memoryCache {
                    MemoryCache.Builder(applicationContext)
                        .maxSizePercent(0.25)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(applicationContext.cacheDir.resolve("rento_image_cache"))
                        .maxSizeBytes(120L * 1024L * 1024L)
                        .build()
                }
                .allowRgb565(true)
                .crossfade(false)
                .respectCacheHeaders(false)
                .build()
        )
        enableEdgeToEdge()
        setContent {
            RentalHomeTheme {
                RentalHomeApp()
            }
        }
    }
}

@Composable
fun RentalHomeApp() {
    val context = LocalContext.current
    val viewModel: RentalViewModel = viewModel(factory = RentalViewModel.factory(context))

    val countries by viewModel.countries.collectAsStateWithLifecycle()
    val posts by viewModel.filteredPosts.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val detectedLocality by viewModel.detectedLocality.collectAsStateWithLifecycle()
    val postFormState by viewModel.postFormState.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val myPosts by viewModel.myPosts.collectAsStateWithLifecycle()
    val activeDetailPost by viewModel.activeDetailPost.collectAsStateWithLifecycle()
    val activePostComments by viewModel.activePostComments.collectAsStateWithLifecycle()
    val uiMessage by viewModel.uiMessage.collectAsStateWithLifecycle()

    var currentDestination by rememberSaveable { mutableStateOf(RentalDestination.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiMessage) {
        uiMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeMessage()
        }
    }

    if (currentDestination != RentalDestination.HOME) {
        BackHandler {
            currentDestination = RentalDestination.HOME
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        RentalDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (dest == RentalDestination.POST && postFormState.editingPostId == null) {
                                        viewModel.resetPostFormForNew()
                                    }
                                    currentDestination = dest
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = EmeraldPrimary,
                                    selectedTextColor = EmeraldPrimary,
                                    indicatorColor = EmeraldContainer
                                ),
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.statusBarsPadding()
                    ) {
                        RentalDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (dest == RentalDestination.POST && postFormState.editingPostId == null) {
                                        viewModel.resetPostFormForNew()
                                    }
                                    currentDestination = dest
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = EmeraldPrimary,
                                    selectedTextColor = EmeraldPrimary,
                                    indicatorColor = EmeraldContainer
                                ),
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentDestination) {
                        RentalDestination.HOME -> HomeScreen(
                            posts = posts,
                            countries = countries,
                            filterState = filterState,
                            detectedLocality = detectedLocality,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onPropertyTypeFilterChange = viewModel::setPropertyTypeFilter,
                            onCountryFilterChange = viewModel::setCountryFilter,
                            onCityFilterChange = viewModel::setCityFilter,
                            onSortOrderChange = viewModel::setSortOrder,
                            onClearFilters = viewModel::clearAllFilters,
                            onQuickSearchLocation = viewModel::quickSearchCityOrArea,
                            onDetectLiveLocation = viewModel::detectLiveLocationForHomeFilter,
                            onRefreshAutoLocality = viewModel::refreshDeviceLocality,
                            onOpenPostForm = {
                                viewModel.resetPostFormForNew()
                                currentDestination = RentalDestination.POST
                            },
                            onOpenPostDetail = viewModel::openPostDetail,
                            onToggleLike = viewModel::toggleLike,
                            onShowMessage = viewModel::showMessage
                        )

                        RentalDestination.POST -> PostFormScreen(
                            state = postFormState,
                            countries = countries,
                            onTitleChange = viewModel::onFormTitleChange,
                            onTypeChange = viewModel::onFormTypeChange,
                            onCountrySelected = viewModel::onFormCountrySelected,
                            onCityChange = viewModel::onFormCityChange,
                            onAreaChange = viewModel::onFormAreaChange,
                            onPriceChange = viewModel::onFormPriceChange,
                            onDescriptionChange = viewModel::onFormDescriptionChange,
                            onPhoneChange = viewModel::onFormPhoneChange,
                            onWhatsappToggle = viewModel::onFormWhatsappToggle,
                            onWhatsappChange = viewModel::onFormWhatsappChange,
                            onImagesPicked = { uris -> viewModel.addPickedImages(context, uris) },
                            onRemoveImage = viewModel::removeFormImage,
                            onDetectLiveLocation = viewModel::detectLiveLocationForForm,
                            onCancelEdit = {
                                viewModel.resetPostFormForNew()
                                currentDestination = RentalDestination.PROFILE
                            },
                            onSubmit = {
                                viewModel.submitPostForm {
                                    currentDestination = RentalDestination.HOME
                                }
                            },
                            onShowMessage = viewModel::showMessage
                        )

                        RentalDestination.PROFILE -> ProfileScreen(
                            profile = profile,
                            countries = countries,
                            myPosts = myPosts,
                            onUpdateProfilePhoto = { uri -> viewModel.updateProfilePhoto(context, uri) },
                            onSaveProfileDetails = viewModel::saveProfileDetails,
                            onEditPost = { post ->
                                viewModel.startEditingPost(post)
                                currentDestination = RentalDestination.POST
                            },
                            onDeletePost = viewModel::deletePost,
                            onOpenPostDetail = viewModel::openPostDetail,
                            onToggleLike = viewModel::toggleLike,
                            onQuickSearchLocation = { term ->
                                viewModel.quickSearchCityOrArea(term)
                                currentDestination = RentalDestination.HOME
                            }
                        )
                    }
                }
            }
        }

        activeDetailPost?.let { detailPost ->
            PropertyDetailBottomSheet(
                post = detailPost,
                comments = activePostComments,
                onLikeClick = { viewModel.toggleLike(detailPost) },
                onAddComment = { commentText -> viewModel.addComment(detailPost.id, commentText) },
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
                onDismiss = viewModel::closePostDetail
            )
        }

        var showSplash by rememberSaveable { mutableStateOf(true) }
        LaunchedEffect(Unit) {
            if (showSplash) {
                delay(850L)
                showSplash = false
            }
        }

        AnimatedVisibility(
            visible = showSplash,
            exit = fadeOut(animationSpec = tween(durationMillis = 320)),
            modifier = Modifier.fillMaxSize()
        ) {
            RentoSplashOverlay()
        }
    }
}

@Composable
private fun RentoSplashOverlay() {
    val logoScale = remember { Animatable(0.84f) }
    val barWidthProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        logoScale.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing)
        )
        barWidthProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF031E11),
                        Color(0xFF084225),
                        Color(0xFF0D6E3E)
                    )
                )
            )
            .testTag("rento_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        // Subtle radial glow halo behind emblem
        Box(
            modifier = Modifier
                .size(280.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color(0x33FBBF24),
                            Color(0x224ADE80),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .scale(logoScale.value)
                .padding(horizontal = 24.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF062E1A),
                border = BorderStroke(3.dp, Color(0xFFFBBF24)),
                shadowElevation = 16.dp,
                modifier = Modifier.size(108.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_rental_logo),
                    contentDescription = "Rento emblem",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }

            Spacer(Modifier.height(20.dp))

            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = Color.White)) { append("RENT") }
                    withStyle(SpanStyle(color = Color(0xFFFBBF24))) { append("O") }
                },
                style = TextStyle(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 54.sp,
                    letterSpacing = 5.sp,
                    shadow = Shadow(
                        color = Color(0x99000000),
                        offset = Offset(0f, 6f),
                        blurRadius = 14f
                    )
                )
            )

            Spacer(Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .width((120f * barWidthProgress.value.coerceAtLeast(0.25f)).dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFFFBBF24), Color(0xFF4ADE80))
                        )
                    )
            )

            Spacer(Modifier.height(14.dp))

            Surface(
                color = Color(0x2EFBBF24),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, Color(0x99FBBF24))
            ) {
                Text(
                    text = "RENTAL HUB • ZERO COMMISSION",
                    color = Color(0xFFFEF3C7),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.4.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = "Mkan • Apartments • Dukan",
                color = Color.White.copy(alpha = 0.88f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
