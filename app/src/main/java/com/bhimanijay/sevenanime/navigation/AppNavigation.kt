package com.bhimanijay.sevenanime.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bhimanijay.sevenanime.data.local.SessionStore
import com.bhimanijay.sevenanime.data.model.Anime
import com.bhimanijay.sevenanime.data.model.WatchStatus
import com.bhimanijay.sevenanime.ui.auth.AuthDialog
import com.bhimanijay.sevenanime.ui.browse.BrowseScreen
import com.bhimanijay.sevenanime.ui.components.BottomNavDestination
import com.bhimanijay.sevenanime.ui.components.FloatingBottomNav
import com.bhimanijay.sevenanime.ui.components.LocalOpenWatchlistPicker
import com.bhimanijay.sevenanime.ui.components.TopSiteBar
import com.bhimanijay.sevenanime.ui.components.TvNavigationRail
import com.bhimanijay.sevenanime.ui.components.WatchlistStatusPickerDialog
import com.bhimanijay.sevenanime.ui.components.rememberIsTvDevice
import kotlinx.coroutines.launch
import com.bhimanijay.sevenanime.ui.details.AnimeDetailsScreen
import com.bhimanijay.sevenanime.ui.home.HomeScreen
import com.bhimanijay.sevenanime.ui.library.LibraryScreen
import com.bhimanijay.sevenanime.ui.player.PlayerScreen
import com.bhimanijay.sevenanime.ui.profile.ProfileScreen
import com.bhimanijay.sevenanime.ui.schedule.ScheduleScreen
import com.bhimanijay.sevenanime.ui.search.SearchScreen
import com.bhimanijay.sevenanime.ui.theme.SevenAnimeBackground

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Browse : Screen("browse")
    data object Schedule : Screen("schedule")
    data object Search : Screen("search")
    data object Library : Screen("library")
    data object Profile : Screen("profile")
    data object Details : Screen("details/{anilistId}") {
        fun createRoute(anilistId: Int) = "details/$anilistId"
    }
    data object Player : Screen("player/{anilistId}/{episodeNumber}") {
        fun createRoute(anilistId: Int, episodeNumber: Int = 1) = "player/$anilistId/$episodeNumber"
    }
}

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController()
) {
    var showAuthDialog by remember { mutableStateOf(false) }
    var watchlistTargetAnime by remember { mutableStateOf<Anime?>(null) }
    var watchlistAnchorBounds by remember { mutableStateOf<Rect?>(null) }
    val currentUser by SessionStore.currentUser.collectAsState()
    val notifications by SessionStore.notifications.collectAsState()
    val hasUnreadNotifications by SessionStore.hasUnreadNotifications.collectAsState()
    val watchlist by SessionStore.watchlist.collectAsState()
    val isTv = rememberIsTvDevice()
    val navScope = rememberCoroutineScope()

    val openWatchlistPickerWithAnchor: (Anime, Rect?) -> Unit = { anime, bounds ->
        if (SessionStore.currentUser.value == null) {
            showAuthDialog = true
        } else {
            watchlistAnchorBounds = if (isTv) null else bounds
            watchlistTargetAnime = anime
        }
    }
    val openWatchlistPicker: (Anime) -> Unit = { anime ->
        openWatchlistPickerWithAnchor(anime, null)
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Screen.Home.route

    val showChrome = currentRoute in setOf(
        Screen.Home.route,
        Screen.Browse.route,
        Screen.Schedule.route,
        Screen.Search.route,
        Screen.Library.route
    )

    val selectedNavDest = when (currentRoute) {
        Screen.Home.route -> BottomNavDestination.HOME
        Screen.Browse.route -> BottomNavDestination.BROWSE
        Screen.Schedule.route -> BottomNavDestination.SCHEDULE
        Screen.Search.route -> BottomNavDestination.SEARCH
        Screen.Library.route -> BottomNavDestination.LIBRARY
        else -> null
    }

    if (showAuthDialog) {
        AuthDialog(
            onDismiss = { showAuthDialog = false },
            onSuccess = { showAuthDialog = false }
        )
    }

    watchlistTargetAnime?.let { target ->
        val savedEntry = watchlist.find { it.animeId == target.anilistId }
        val currentStatus = WatchStatus.fromApi(savedEntry?.status)
        WatchlistStatusPickerDialog(
            anime = target,
            currentStatus = if (savedEntry != null) currentStatus else null,
            anchorBounds = watchlistAnchorBounds,
            onSelectStatus = { nextStatus ->
                navScope.launch {
                    SessionStore.upsertWatchlistStatus(target, nextStatus)
                }
            },
            onCommitStatus = { nextStatus ->
                SessionStore.upsertWatchlistStatus(target, nextStatus)
            },
            onRemove = {
                navScope.launch {
                    SessionStore.removeFromWatchlist(target.anilistId)
                }
            },
            onDismiss = {
                watchlistTargetAnime = null
                watchlistAnchorBounds = null
            },
        )
    }

    val navHostContent: @Composable (Modifier) -> Unit = { hostModifier ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = hostModifier
        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    onAnimeClick = { anime ->
                        navController.navigate(Screen.Details.createRoute(anime.anilistId))
                    },
                    onPlayAnimeClick = { anilistId, epNum ->
                        navController.navigate(Screen.Player.createRoute(anilistId, epNum))
                    },
                    onOpenWatchlistPicker = openWatchlistPicker,
                    onOpenAuth = { showAuthDialog = true },
                    onViewAllBrowse = { navigateToRoute(navController, Screen.Browse.route) },
                    onViewAllLatest = { navigateToRoute(navController, Screen.Schedule.route) }
                )
            }

            composable(Screen.Browse.route) {
                BrowseScreen(
                    onAnimeClick = { anime ->
                        navController.navigate(Screen.Details.createRoute(anime.anilistId))
                    },
                    onOpenWatchlistPicker = openWatchlistPicker,
                )
            }

            composable(Screen.Search.route) {
                SearchScreen(
                    onAnimeClick = { anime ->
                        navController.navigate(Screen.Details.createRoute(anime.anilistId))
                    },
                    onOpenWatchlistPicker = openWatchlistPicker,
                )
            }

            composable(Screen.Library.route) {
                LibraryScreen(
                    onAnimeClick = { anime ->
                        navController.navigate(Screen.Details.createRoute(anime.anilistId))
                    },
                    onPlayClick = { anilistId, epNum ->
                        navController.navigate(Screen.Player.createRoute(anilistId, epNum))
                    },
                    onOpenWatchlistPicker = openWatchlistPicker,
                    onOpenAuth = { showAuthDialog = true }
                )
            }

            composable(Screen.Schedule.route) {
                ScheduleScreen(
                    onAnimeClick = { anime ->
                        navController.navigate(Screen.Details.createRoute(anime.anilistId))
                    }
                )
            }

            composable(Screen.Profile.route) {
                ProfileScreen(
                    onOpenAuth = { showAuthDialog = true },
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable(
                route = Screen.Details.route,
                arguments = listOf(navArgument("anilistId") { type = NavType.IntType })
            ) { backStackEntry ->
                val anilistId = backStackEntry.arguments?.getInt("anilistId") ?: return@composable
                AnimeDetailsScreen(
                    anilistId = anilistId,
                    onBackClick = { navController.popBackStack() },
                    onEpisodeClick = { id, epNum ->
                        navController.navigate(Screen.Player.createRoute(id, epNum))
                    },
                    onOpenAuth = { showAuthDialog = true }
                )
            }

            composable(
                route = Screen.Player.route,
                arguments = listOf(
                    navArgument("anilistId") { type = NavType.IntType },
                    navArgument("episodeNumber") { type = NavType.IntType }
                )
            ) { backStackEntry ->
                val anilistId = backStackEntry.arguments?.getInt("anilistId") ?: return@composable
                val episodeNumber = backStackEntry.arguments?.getInt("episodeNumber") ?: 1
                PlayerScreen(
                    anilistId = anilistId,
                    episodeNumber = episodeNumber,
                    onBackClick = { navController.popBackStack() }
                )
            }
        }
    }

    CompositionLocalProvider(LocalOpenWatchlistPicker provides openWatchlistPickerWithAnchor) {
        if (isTv && showChrome) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(SevenAnimeBackground)
        ) {
            TvNavigationRail(
                selectedDestination = selectedNavDest,
                isProfileSelected = currentRoute == Screen.Profile.route,
                currentUser = currentUser,
                onDestinationSelected = { dest -> navigateToDestination(navController, dest) },
                onOpenProfileOrAuth = {
                    if (currentUser != null) navigateToRoute(navController, Screen.Profile.route)
                    else showAuthDialog = true
                }
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .background(SevenAnimeBackground)
            ) {
                navHostContent(Modifier.fillMaxSize())
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SevenAnimeBackground)
        ) {
            val contentModifier = if (showChrome && currentRoute != Screen.Home.route) {
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(top = 55.dp)
            } else {
                Modifier.fillMaxSize()
            }
            navHostContent(contentModifier)

            if (showChrome) {
                TopSiteBar(
                    currentUser = currentUser,
                    notifications = notifications,
                    hasUnreadNotifications = hasUnreadNotifications,
                    watchlistCount = watchlist.size,
                    onLogoClick = { navigateToRoute(navController, Screen.Home.route) },
                    onNotificationsOpened = { SessionStore.markNotificationsSeen() },
                    onNotificationAnimeClick = { anilistId, epNum ->
                        navController.navigate(Screen.Player.createRoute(anilistId, epNum))
                    },
                    onBrowseClick = { navigateToRoute(navController, Screen.Browse.route) },
                    onScheduleClick = { navigateToRoute(navController, Screen.Schedule.route) },
                    onLibraryClick = { navigateToRoute(navController, Screen.Library.route) },
                    onRollRandomClick = {
                        val pickedId = RANDOM_ANILIST_IDS.random()
                        navController.navigate(Screen.Details.createRoute(pickedId))
                    },
                    onOpenProfileOrPreferences = {
                        navigateToRoute(navController, Screen.Profile.route)
                    },
                    onAvatarOrSignInClick = {
                        if (currentUser != null) navigateToRoute(navController, Screen.Profile.route)
                        else showAuthDialog = true
                    },
                    onSignOutClick = {
                        navScope.launch { SessionStore.signOut() }
                    },
                    modifier = Modifier.align(Alignment.TopCenter)
                )

                FloatingBottomNav(
                    selectedDestination = selectedNavDest ?: BottomNavDestination.HOME,
                    onDestinationSelected = { dest -> navigateToDestination(navController, dest) },
                    savedCount = watchlist.size,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
    }
}

private val RANDOM_ANILIST_IDS = intArrayOf(
    21, 16498, 11061, 1535, 99147, 5114, 101922, 20605, 113415, 140960,
    20, 1735, 269, 145132, 154587, 142838, 108465, 11757, 101347, 30
)

private fun navigateToDestination(navController: NavHostController, destination: BottomNavDestination) {
    val route = when (destination) {
        BottomNavDestination.HOME -> Screen.Home.route
        BottomNavDestination.BROWSE -> Screen.Browse.route
        BottomNavDestination.SCHEDULE -> Screen.Schedule.route
        BottomNavDestination.SEARCH -> Screen.Search.route
        BottomNavDestination.LIBRARY -> Screen.Library.route
    }
    navigateToRoute(navController, route)
}

private fun navigateToRoute(navController: NavHostController, route: String) {
    if (navController.currentDestination?.route != route) {
        navController.navigate(route) {
            popUpTo(Screen.Home.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
}
