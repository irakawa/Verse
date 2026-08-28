package com.verse.music.presentation.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.activity.compose.LocalActivity
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import android.net.Uri
import androidx.compose.runtime.LaunchedEffect
import com.verse.music.R
import com.verse.music.core.util.LaunchActions
import com.verse.music.domain.model.SmartListType
import com.verse.music.presentation.blacklist.BlacklistScreen
import com.verse.music.presentation.library.FolderScreen
import com.verse.music.presentation.library.GenreScreen
import com.verse.music.presentation.smart.SmartListScreen
import com.verse.music.presentation.stats.StatsScreen
import com.verse.music.presentation.components.LocalBottomChromeInset
import com.verse.music.presentation.components.MediaPermissionGate
import com.verse.music.presentation.components.MiniPlayer
import com.verse.music.presentation.favorites.FavoritesScreen
import com.verse.music.presentation.library.AlbumScreen
import com.verse.music.presentation.library.ArtistScreen
import com.verse.music.presentation.library.LibraryScreen
import com.verse.music.presentation.player.EqualizerScreen
import com.verse.music.presentation.player.PlayerScreen
import com.verse.music.presentation.playlist.PlaylistScreen
import com.verse.music.presentation.search.SearchScreen
import com.verse.music.presentation.settings.SettingsScreen
import com.verse.music.presentation.theme.VerseColors
import com.verse.music.presentation.theme.VerseMotion

object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val PLAYER = "player"
    const val EQUALIZER = "equalizer"
    const val SETTINGS = "settings"
    const val BLACKLIST = "blacklist"
    const val FAVORITES = "favorites"
    const val ALBUM = "album/{albumId}"
    const val ARTIST = "artist/{artistId}"
    const val PLAYLIST = "playlist/{playlistId}"
    const val SMART = "smart/{type}"
    const val FOLDER = "folder/{path}"
    const val GENRE = "genre/{name}"
    const val STATS = "stats"

    fun album(id: Long) = "album/$id"
    fun artist(id: Long) = "artist/$id"
    fun playlist(id: Long) = "playlist/$id"
    fun smart(type: SmartListType) = "smart/${type.name}"
    fun folder(path: String) = "folder/${Uri.encode(path)}"
    fun genre(name: String) = "genre/${Uri.encode(name)}"
}


@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun VerseApp(shellViewModel: ShellViewModel = hiltViewModel()) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val chromeVisible = currentRoute != Routes.PLAYER && currentRoute != Routes.EQUALIZER



    val activity = checkNotNull(LocalActivity.current)
    val windowSize = calculateWindowSizeClass(activity)
    val useRail = windowSize.widthSizeClass != WindowWidthSizeClass.Compact

    val currentSong by shellViewModel.currentSong.collectAsStateWithLifecycle()
    val isPlaying by shellViewModel.isPlaying.collectAsStateWithLifecycle()


    val launchAction by shellViewModel.launchAction.collectAsStateWithLifecycle()
    LaunchedEffect(launchAction) {
        when (launchAction) {
            LaunchActions.ACTION_SHUFFLE_ALL -> {
                shellViewModel.shuffleAllNow()
                shellViewModel.clearLaunchAction()
            }
            LaunchActions.ACTION_FAVORITES -> {
                navController.navigate(Routes.FAVORITES) { launchSingleTop = true }
                shellViewModel.clearLaunchAction()
            }
        }
    }

    MediaPermissionGate(onGranted = shellViewModel::onPermissionGranted) {
        VerseScaffold(navController, currentRoute, chromeVisible, useRail, currentSong, isPlaying, shellViewModel)
    }
}







@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
private fun VerseScaffold(
    navController: NavHostController,
    currentRoute: String?,
    chromeVisible: Boolean,
    useRail: Boolean,
    currentSong: com.verse.music.domain.model.Song?,
    isPlaying: Boolean,
    shellViewModel: ShellViewModel,
) {
    val hazeState = remember { HazeState() }
    val density = LocalDensity.current
    var chromeHeight by remember { mutableStateOf(0.dp) }

    Box(
        Modifier
            .fillMaxSize()
            .background(VerseColors.Ink),
    ) {
        Row(Modifier.fillMaxSize()) {

            if (useRail && chromeVisible) {
                VerseNavigationRail(navController, currentRoute)
            }
            Box(Modifier.weight(1f)) {
                CompositionLocalProvider(
                    LocalBottomChromeInset provides if (chromeVisible) chromeHeight else 0.dp,
                ) {
                    VerseNavGraph(
                        navController = navController,
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(hazeState),
                    )
                }
            }
        }

        if (chromeVisible) {
            val durationMs by shellViewModel.durationMs.collectAsStateWithLifecycle()
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .onSizeChanged { chromeHeight = with(density) { it.height.toDp() } },
            ) {

                AnimatedVisibility(
                    visible = currentSong != null,
                    enter = slideInVertically(VerseMotion.springSoft()) { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                ) {
                    currentSong?.let { song ->
                        MiniPlayer(
                            song = song,
                            isPlaying = isPlaying,
                            onPlayPause = shellViewModel::playPause,
                            onOpen = { navController.navigate(Routes.PLAYER) { launchSingleTop = true } },
                            containerColor = Color.Transparent,
                            positionMs = shellViewModel.positionMs,
                            durationMs = durationMs,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .clip(MaterialTheme.shapes.large)
                                .hazeEffect(
                                    state = hazeState,
                                    style = HazeMaterials.thin(VerseColors.SurfaceHigh),
                                ),
                        )
                    }
                }
                if (!useRail) {
                    Box(
                        Modifier.hazeEffect(
                            state = hazeState,
                            style = HazeMaterials.ultraThin(VerseColors.Surface),
                        ),
                    ) {
                        VerseNavigationBar(navController, currentRoute)
                    }
                }
            }
        }
    }
}


@Composable
private fun VerseNavigationRail(navController: NavHostController, currentRoute: String?) {
    NavigationRail(containerColor = VerseColors.Surface) {
        NavigationRailItem(
            selected = currentRoute == Routes.HOME,
            onClick = { navController.navigateTab(Routes.HOME) },
            icon = {
                Icon(
                    imageVector = if (currentRoute == Routes.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                    contentDescription = null,
                )
            },
            label = { Text(stringResource(R.string.nav_home), style = MaterialTheme.typography.labelMedium) },
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = VerseColors.Brass,
                selectedTextColor = VerseColors.Brass,
                unselectedIconColor = VerseColors.TextSecondary,
                unselectedTextColor = VerseColors.TextSecondary,
                indicatorColor = VerseColors.SurfaceHigh,
            ),
        )
        NavigationRailItem(
            selected = currentRoute == Routes.SEARCH,
            onClick = { navController.navigateTab(Routes.SEARCH) },
            icon = {
                Icon(
                    imageVector = if (currentRoute == Routes.SEARCH) Icons.Rounded.Search else Icons.Outlined.Search,
                    contentDescription = null,
                )
            },
            label = { Text(stringResource(R.string.nav_search), style = MaterialTheme.typography.labelMedium) },
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = VerseColors.Brass,
                selectedTextColor = VerseColors.Brass,
                unselectedIconColor = VerseColors.TextSecondary,
                unselectedTextColor = VerseColors.TextSecondary,
                indicatorColor = VerseColors.SurfaceHigh,
            ),
        )
    }
}

@Composable
private fun VerseNavigationBar(navController: NavHostController, currentRoute: String?) {
    NavigationBar(

        containerColor = Color.Transparent,
        windowInsets = NavigationBarDefaults.windowInsets,
    ) {

        Tab(
            selected = currentRoute == Routes.HOME,
            label = stringResource(R.string.nav_home),
            selectedIcon = Icons.Rounded.Home,
            unselectedIcon = Icons.Outlined.Home,
        ) { navController.navigateTab(Routes.HOME) }
        Tab(
            selected = currentRoute == Routes.SEARCH,
            label = stringResource(R.string.nav_search),
            selectedIcon = Icons.Rounded.Search,
            unselectedIcon = Icons.Outlined.Search,
        ) { navController.navigateTab(Routes.SEARCH) }
    }
}

@Composable
private fun RowScope.Tab(
    selected: Boolean,
    label: String,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    onClick: () -> Unit,
) {

    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1f,
        animationSpec = VerseMotion.springSnappy(),
        label = "tabScale",
    )
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = {
            Icon(
                imageVector = if (selected) selectedIcon else unselectedIcon,
                contentDescription = null,
                modifier = Modifier.graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                },
            )
        },
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = VerseColors.Brass,
            selectedTextColor = VerseColors.Brass,
            unselectedIconColor = VerseColors.TextSecondary,
            unselectedTextColor = VerseColors.TextSecondary,
            indicatorColor = VerseColors.SurfaceHigh,
        ),
    )
}

private fun NavHostController.navigateTab(route: String) {
    navigate(route) {
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun VerseNavGraph(navController: NavHostController, modifier: Modifier = Modifier) {
    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        modifier = modifier,
    ) {
        composable(Routes.HOME) {

            LibraryScreen(
                onGotoAlbum = { navController.navigate(Routes.album(it)) },
                onGotoArtist = { navController.navigate(Routes.artist(it)) },
                onGotoPlaylist = { navController.navigate(Routes.playlist(it)) },
                onGotoFavorites = { navController.navigate(Routes.FAVORITES) { launchSingleTop = true } },
                onGotoSmart = { navController.navigate(Routes.smart(it)) { launchSingleTop = true } },
                onGotoFolder = { navController.navigate(Routes.folder(it)) { launchSingleTop = true } },
                onGotoGenre = { navController.navigate(Routes.genre(it)) { launchSingleTop = true } },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenBlacklist = { navController.navigate(Routes.BLACKLIST) { launchSingleTop = true } },
                onOpenStats = { navController.navigate(Routes.STATS) { launchSingleTop = true } },
            )
        }
        composable(Routes.SEARCH) {
            SearchScreen(
                onGotoAlbum = { navController.navigate(Routes.album(it)) },
                onGotoArtist = { navController.navigate(Routes.artist(it)) },
                onGotoPlaylist = { navController.navigate(Routes.playlist(it)) },
            )
        }
        composable(Routes.FAVORITES) {
            FavoritesScreen(
                onBack = { navController.popBackStack() },
                onGotoAlbum = { navController.navigate(Routes.album(it)) },
                onGotoArtist = { navController.navigate(Routes.artist(it)) },
            )
        }
        composable(
            route = Routes.SMART,
            arguments = listOf(navArgument("type") { type = NavType.StringType }),
        ) {
            SmartListScreen(
                onBack = { navController.popBackStack() },
                onGotoAlbum = { navController.navigate(Routes.album(it)) },
                onGotoArtist = { navController.navigate(Routes.artist(it)) },
            )
        }
        composable(
            route = Routes.FOLDER,
            arguments = listOf(navArgument("path") { type = NavType.StringType }),
        ) {
            FolderScreen(
                onBack = { navController.popBackStack() },
                onGotoAlbum = { navController.navigate(Routes.album(it)) },
                onGotoArtist = { navController.navigate(Routes.artist(it)) },
            )
        }
        composable(
            route = Routes.GENRE,
            arguments = listOf(navArgument("name") { type = NavType.StringType }),
        ) {
            GenreScreen(
                onBack = { navController.popBackStack() },
                onGotoAlbum = { navController.navigate(Routes.album(it)) },
                onGotoArtist = { navController.navigate(Routes.artist(it)) },
            )
        }
        composable(Routes.STATS) {
            StatsScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.BLACKLIST) {
            BlacklistScreen(onBack = { navController.popBackStack() })
        }
        composable(
            route = Routes.ALBUM,
            arguments = listOf(navArgument("albumId") { type = NavType.LongType }),
        ) {
            AlbumScreen(
                onBack = { navController.popBackStack() },
                onGotoArtist = { navController.navigate(Routes.artist(it)) },
            )
        }
        composable(
            route = Routes.ARTIST,
            arguments = listOf(navArgument("artistId") { type = NavType.LongType }),
        ) {
            ArtistScreen(
                onBack = { navController.popBackStack() },
                onGotoAlbum = { navController.navigate(Routes.album(it)) },
            )
        }
        composable(
            route = Routes.PLAYLIST,
            arguments = listOf(navArgument("playlistId") { type = NavType.LongType }),
        ) {
            PlaylistScreen(onBack = { navController.popBackStack() })
        }
        composable(
            route = Routes.PLAYER,
            enterTransition = {
                slideInVertically(
                    tween(VerseMotion.EmphasizedDurationMs, easing = VerseMotion.EmphasizedEase),
                ) { it } + fadeIn(tween(VerseMotion.StandardDurationMs))
            },
            exitTransition = { fadeOut(tween(VerseMotion.StandardDurationMs)) },
            popExitTransition = {
                slideOutVertically(
                    tween(VerseMotion.EmphasizedDurationMs, easing = VerseMotion.EmphasizedEase),
                ) { it } + fadeOut(tween(VerseMotion.StandardDurationMs))
            },
        ) {
            PlayerScreen(
                onBack = { navController.popBackStack() },
                onOpenEqualizer = { navController.navigate(Routes.EQUALIZER) { launchSingleTop = true } },
                onGotoAlbum = { navController.navigate(Routes.album(it)) },
                onGotoArtist = { navController.navigate(Routes.artist(it)) },
            )
        }
        composable(Routes.EQUALIZER) {
            EqualizerScreen(onBack = { navController.popBackStack() })
        }
    }
}
