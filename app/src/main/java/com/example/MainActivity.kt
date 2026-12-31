package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.CinemaTitle
import com.example.data.model.MediaType
import com.example.ui.components.CinemaBottomBar
import com.example.ui.components.CinemaNavItems
import com.example.ui.components.CinemaNavigationRail
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.DetailsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MoviesScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SeriesScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.CinemaBrightGold
import com.example.ui.theme.CinemaCharcoal
import com.example.ui.theme.CinemaObsidian
import com.example.ui.theme.SecretCinemaTheme
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.UiLoadState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.parseColor("#080808")),
            navigationBarStyle = SystemBarStyle.dark(Color.parseColor("#141414"))
        )
        val container = (application as SecretCinemaApp).container
        setContent {
            SecretCinemaTheme {
                SecretCinemaRoot(container = container)
            }
        }
    }
}

@Composable
private fun SecretCinemaRoot(container: AppContainer) {
    val vm: MainViewModel = viewModel(factory = MainViewModel.Factory(container))
    val state by vm.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val topLevelRoutes = remember {
        CinemaNavItems.bottomTabs.map { it.route }.toSet()
    }
    val showChrome = currentRoute in topLevelRoutes

    LaunchedEffect(Unit) {
        vm.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val navigateToTab: (String) -> Unit = { route ->
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo(CinemaNavItems.ROUTE_HOME) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val openTitle: (CinemaTitle) -> Unit = { item ->
        vm.cacheTitle(item)
        navController.navigate(CinemaNavItems.detailsRoute(item.mediaType.wireValue, item.id))
    }

    val openPlayer: (CinemaTitle) -> Unit = { item ->
        vm.cacheTitle(item)
        navController.navigate(CinemaNavItems.playerRoute(item.id))
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CinemaObsidian)
    ) {
        val useRail = maxWidth >= 600.dp && showChrome

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                CinemaNavigationRail(
                    currentRoute = currentRoute,
                    onNavigate = navigateToTab
                )
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = CinemaObsidian,
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = CinemaCharcoal,
                            contentColor = CinemaBrightGold
                        )
                    }
                },
                bottomBar = {
                    if (showChrome && !useRail) {
                        CinemaBottomBar(
                            currentRoute = currentRoute,
                            onNavigate = navigateToTab
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            bottom = if (showChrome && !useRail) innerPadding.calculateBottomPadding() else 0.dp
                        )
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = CinemaNavItems.ROUTE_SPLASH
                    ) {
                        composable(CinemaNavItems.ROUTE_SPLASH) {
                            SplashScreen(
                                onFinished = {
                                    val dest = if (state.settings.onboardingCompleted || state.isSignedIn) {
                                        CinemaNavItems.ROUTE_HOME
                                    } else {
                                        CinemaNavItems.ROUTE_ONBOARDING
                                    }
                                    navController.navigate(dest) {
                                        popUpTo(CinemaNavItems.ROUTE_SPLASH) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(CinemaNavItems.ROUTE_ONBOARDING) {
                            OnboardingScreen(
                                onContinueAsGuest = {
                                    vm.completeOnboarding()
                                    navController.navigate(CinemaNavItems.ROUTE_HOME) {
                                        popUpTo(CinemaNavItems.ROUTE_ONBOARDING) { inclusive = true }
                                    }
                                },
                                onSignInWithGoogle = {
                                    vm.completeOnboarding()
                                    vm.signInWithGoogle(context)
                                    navController.navigate(CinemaNavItems.ROUTE_HOME) {
                                        popUpTo(CinemaNavItems.ROUTE_ONBOARDING) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(CinemaNavItems.ROUTE_HOME) {
                            HomeScreen(
                                state = state,
                                onTitleClick = openTitle,
                                onWatchClick = openPlayer,
                                onSearchClick = { navigateToTab(CinemaNavItems.ROUTE_SEARCH) },
                                onProfileClick = { navigateToTab(CinemaNavItems.ROUTE_PROFILE) },
                                onSeeAllMovies = { navigateToTab(CinemaNavItems.ROUTE_MOVIES) },
                                onSeeAllSeries = { navigateToTab(CinemaNavItems.ROUTE_SERIES) },
                                onRetry = { vm.loadHomeFeed(forceRefresh = true) }
                            )
                        }

                        composable(CinemaNavItems.ROUTE_MOVIES) {
                            MoviesScreen(
                                tabState = state.moviesTab,
                                onSelectCategory = vm::selectMovieCategory,
                                onLoadMore = vm::loadMoreMovies,
                                onTitleClick = openTitle
                            )
                        }

                        composable(CinemaNavItems.ROUTE_SERIES) {
                            SeriesScreen(
                                tabState = state.seriesTab,
                                onSelectCategory = vm::selectSeriesCategory,
                                onLoadMore = vm::loadMoreSeries,
                                onTitleClick = openTitle
                            )
                        }

                        composable(CinemaNavItems.ROUTE_SEARCH) {
                            SearchScreen(
                                searchState = state.searchState,
                                searchHistory = state.settings.searchHistory,
                                onQueryChange = vm::updateSearchQuery,
                                onSubmitQuery = vm::submitSearchQuery,
                                onFiltersChange = vm::updateSearchFilters,
                                onClearHistory = vm::clearSearchHistory,
                                onTitleClick = openTitle
                            )
                        }

                        composable(CinemaNavItems.ROUTE_PROFILE) {
                            ProfileScreen(
                                state = state,
                                onSignInClick = { vm.signInWithGoogle(context) },
                                onSignOutClick = { vm.signOut(context) },
                                onOpenAdmin = {
                                    vm.refreshAdminUsers()
                                    navController.navigate(CinemaNavItems.ROUTE_ADMIN)
                                },
                                onTitleClick = openTitle,
                                onQualityChange = vm::updatePreferredQuality,
                                onLanguageChange = vm::updatePreferredLanguage,
                                onSubtitlesToggle = vm::updateSubtitlesEnabled,
                                onAutoplayToggle = vm::updateAutoplayTrailers
                            )
                        }

                        composable(CinemaNavItems.ROUTE_ADMIN) {
                            AdminScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onSaveMovie = vm::saveAdminMovie,
                                onDeleteMovie = vm::deleteAdminMovie,
                                onSaveCategory = vm::saveAdminCategory,
                                onDeleteCategory = vm::deleteAdminCategory,
                                onSaveFeatured = vm::saveAdminFeatured,
                                onDeleteFeatured = vm::deleteAdminFeatured,
                                onRefreshUsers = vm::refreshAdminUsers,
                                onToggleUserRole = vm::toggleUserAdminRole
                            )
                        }

                        composable(
                            route = CinemaNavItems.ROUTE_DETAILS,
                            arguments = listOf(
                                navArgument("mediaType") { type = NavType.StringType },
                                navArgument("titleId") { type = NavType.StringType }
                            )
                        ) { entry ->
                            val mediaType = MediaType.fromWire(entry.arguments?.getString("mediaType"))
                            val titleId = entry.arguments?.getString("titleId").orEmpty()
                            LaunchedEffect(titleId, mediaType) {
                                vm.loadTitleDetails(titleId, mediaType)
                            }
                            DetailsScreen(
                                titleState = state.selectedTitle,
                                isInWatchlist = vm.isInWatchlist(titleId),
                                isInFavorites = vm.isInFavorites(titleId),
                                onBack = { navController.popBackStack() },
                                onWatchNow = openPlayer,
                                onToggleWatchlist = vm::toggleWatchlist,
                                onToggleFavorite = vm::toggleFavorite,
                                onSimilarClick = openTitle,
                                onRetry = { vm.loadTitleDetails(titleId, mediaType) }
                            )
                        }

                        composable(
                            route = CinemaNavItems.ROUTE_PLAYER,
                            arguments = listOf(
                                navArgument("titleId") { type = NavType.StringType }
                            )
                        ) { entry ->
                            val titleId = entry.arguments?.getString("titleId").orEmpty()
                            val title = vm.findCachedTitle(titleId)
                                ?: (state.selectedTitle as? UiLoadState.Success)?.data?.takeIf { it.id == titleId }
                            PlayerScreen(
                                title = title,
                                initialQuality = state.settings.preferredQuality,
                                initialSubtitlesEnabled = state.settings.subtitlesEnabled,
                                loadResumePositionMs = vm::getResumePositionMs,
                                onSaveProgress = vm::savePlaybackProgress,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
