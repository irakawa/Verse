package com.verse.music.presentation.navigation

import androidx.compose.animation.AnimatedVisibility
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import com.verse.music.presentation.components.Atmosphere
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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

    Box(Modifier.fillMaxSize()) {
        Atmosphere(
            modifier = Modifier.fillMaxSize(),
            active = currentRoute != Routes.PLAYER,
        )
        Row(
            Modifier
                .fillMaxSize()
                .then(
                    if (currentRoute == Routes.PLAYER) {
                        Modifier
                    } else {
                        Modifier.windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
                        )
                    },
                ),
        ) {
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
                if (chromeVisible && (!useRail || currentSong != null)) {
                    val durationMs by shellViewModel.durationMs.collectAsStateWithLifecycle()
                    val glass = if (Build.VERSION.SDK_INT >= 31) {
                        Modifier.hazeEffect(
                            state = hazeState,
                            style = HazeMaterials.thin(VerseColors.SurfaceHigh),
                        )
                    } else {
                        Modifier.background(VerseColors.SurfaceHigh)
                    }
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .wrapContentWidth(unbounded = true)
                            .requiredWidth(with(density) { LocalWindowInfo.current.containerSize.width.toDp() } * 2)
                            .height(chromeHeight)
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.5f to VerseColors.SkyBottom.copy(alpha = 0.92f),
                                    1f to VerseColors.SkyBottom,
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .onSizeChanged { chromeHeight = with(density) { it.height.toDp() } }
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .widthIn(max = 560.dp)
                            .clip(DockShape)
                            .then(glass)
                            .border(
                                width = 1.dp,
                                brush = if (VerseColors.isDark) {
                                    Brush.verticalGradient(
                                        0f to VerseColors.TextPrimary.copy(alpha = 0.14f),
                                        0.5f to VerseColors.TextPrimary.copy(alpha = 0.04f),
                                    )
                                } else {
                                    SolidColor(VerseColors.Border)
                                },
                                shape = DockShape,
                            ),
                    ) {
                        AnimatedVisibility(
                            visible = currentSong != null,
                            enter = expandVertically(VerseMotion.springSoft()) + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            currentSong?.let { song ->
                                MiniPlayer(
                                    song = song,
                                    isPlaying = isPlaying,
                                    onPlayPause = shellViewModel::playPause,
                                    onOpen = { navController.navigate(Routes.PLAYER) { launchSingleTop = true } },
                                    positionMs = shellViewModel.positionMs,
                                    durationMs = durationMs,
                                )
                            }
                        }
                        if (!useRail) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(6.dp),
                            ) {
                                DockTab(
                                    selected = currentRoute == Routes.HOME,
                                    label = stringResource(R.string.nav_home),
                                    selectedIcon = Icons.Rounded.Home,
                                    unselectedIcon = Icons.Outlined.Home,
                                    modifier = Modifier.weight(1f),
                                ) { navController.navigateTab(Routes.HOME) }
                                DockTab(
                                    selected = currentRoute == Routes.SEARCH,
                                    label = stringResource(R.string.nav_search),
                                    selectedIcon = Icons.Rounded.Search,
                                    unselectedIcon = Icons.Outlined.Search,
                                    modifier = Modifier.weight(1f),
                                ) { navController.navigateTab(Routes.SEARCH) }
                            }
                        }
                    }
                }
            }
        }

    }
}

private val DockShape = RoundedCornerShape(24.dp)

@Composable
private fun DockTab(
    selected: Boolean,
    label: String,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tint by animateColorAsState(
        targetValue = if (selected) VerseColors.Brass else VerseColors.TextSecondary,
        animationSpec = tween(VerseMotion.StandardDurationMs),
        label = "dockTint",
    )
    val wash by animateColorAsState(
        targetValue = if (selected) VerseColors.Brass.copy(alpha = 0.14f) else Color.Transparent,
        animationSpec = tween(VerseMotion.StandardDurationMs),
        label = "dockWash",
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(wash)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = tint)
    }
}

@Composable
private fun VerseNavigationRail(navController: NavHostController, currentRoute: String?) {
    NavigationRail(containerColor = Color.Transparent) {
        RailTab(
            selected = currentRoute == Routes.HOME,
            label = stringResource(R.string.nav_home),
            selectedIcon = Icons.Rounded.Home,
            unselectedIcon = Icons.Outlined.Home,
        ) { navController.navigateTab(Routes.HOME) }
        RailTab(
            selected = currentRoute == Routes.SEARCH,
            label = stringResource(R.string.nav_search),
            selectedIcon = Icons.Rounded.Search,
            unselectedIcon = Icons.Outlined.Search,
        ) { navController.navigateTab(Routes.SEARCH) }
    }
}

@Composable
private fun RailTab(
    selected: Boolean,
    label: String,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    onClick: () -> Unit,
) {
    NavigationRailItem(
        selected = selected,
        onClick = onClick,
        icon = {
            Icon(
                imageVector = if (selected) selectedIcon else unselectedIcon,
                contentDescription = null,
            )
        },
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        colors = NavigationRailItemDefaults.colors(
            selectedIconColor = VerseColors.Brass,
            selectedTextColor = VerseColors.Brass,
            unselectedIconColor = VerseColors.TextSecondary,
            unselectedTextColor = VerseColors.TextSecondary,
            indicatorColor = VerseColors.Brass.copy(alpha = 0.14f),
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
        enterTransition = {
            fadeIn(tween(VerseMotion.StandardDurationMs)) +
                slideInVertically(
                    tween(VerseMotion.StandardDurationMs + 80, easing = VerseMotion.EmphasizedEase),
                ) { it / 28 }
        },
        exitTransition = { fadeOut(tween(VerseMotion.FastDurationMs)) },
        popEnterTransition = { fadeIn(tween(VerseMotion.StandardDurationMs)) },
        popExitTransition = {
            fadeOut(tween(VerseMotion.FastDurationMs)) +
                slideOutVertically(tween(VerseMotion.StandardDurationMs)) { it / 28 }
        },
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
