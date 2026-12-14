package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PostFormScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.RentalHomeTheme
import com.example.ui.viewmodel.RentalViewModel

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
                            onQuickSearchLocation = { term ->
                                viewModel.quickSearchCityOrArea(term)
                                currentDestination = RentalDestination.HOME
                            }
                        )
                    }
                }
            }
        }
    }
}
