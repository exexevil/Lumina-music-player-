package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.app.ActivityCompat
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.model.Song
import com.example.theme.NavBarPosition
import com.example.theme.NavBarStyle
import com.example.ui.components.AmbientDynamicBackground
import com.example.ui.components.FloatingGlassBottomBar
import com.example.ui.components.LuminaNavigationRail
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.SongActionSheet
import com.example.ui.components.SongDetailsDialog
import com.example.ui.components.TopTab
import com.example.ui.theme.LocalLuminaTheme
import com.example.ui.navigation.AlbumDetailRoute
import com.example.ui.navigation.ArtistDetailRoute
import com.example.ui.navigation.FilesRoute
import com.example.ui.navigation.FolderDetailRoute
import com.example.ui.navigation.GenreDetailRoute
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.LibraryRoute
import com.example.ui.navigation.NowPlayingRoute
import com.example.ui.navigation.PlaylistDetailRoute
import com.example.ui.navigation.SearchRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.ThemeStudioRoute
import com.example.ui.navigation.VisualizerRoute
import com.example.ui.screens.FileManagerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SongCollectionDetailScreen
import com.example.ui.screens.ThemeStudioScreen
import com.example.ui.screens.VisualizerScreen
import com.example.ui.theme.LuminaTheme
import com.example.viewmodel.MusicPlayerViewModel
import java.io.File
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: MusicPlayerViewModel by viewModels()

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingAudioIntent(intent)

        setContent {
            val windowSize = calculateWindowSizeClass(this)
            val useRail = windowSize.widthSizeClass >= WindowWidthSizeClass.Medium
            LuminaRootApp(viewModel = viewModel, useNavigationRail = useRail)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingAudioIntent(intent)
    }

    private fun handleIncomingAudioIntent(intent: Intent?) {
        val data: Uri = intent?.data ?: return
        if (intent.action == Intent.ACTION_VIEW) {
            when (data.scheme?.lowercase()) {
                "content" -> viewModel.playContentUri(data)
                "file", null -> {
                    val path = data.path
                    if (!path.isNullOrBlank() && File(path).exists()) {
                        viewModel.playFilePath(path)
                    }
                }
                else -> viewModel.playContentUri(data)
            }
        }
    }
}

@Composable
fun LuminaRootApp(
    viewModel: MusicPlayerViewModel,
    useNavigationRail: Boolean
) {
    val context = LocalContext.current
    val navController = rememberNavController()

    val themeConfig by viewModel.themeConfig.collectAsStateWithLifecycle()
    val navigationConfig by viewModel.navigationConfig.collectAsStateWithLifecycle()
    val profileName by viewModel.profileName.collectAsStateWithLifecycle()
    val profileAvatarUri by viewModel.profileAvatarUri.collectAsStateWithLifecycle()
    val homeSections by viewModel.homeSections.collectAsStateWithLifecycle()
    val library by viewModel.libraryState.collectAsStateWithLifecycle()
    val playerSnapshot by viewModel.playerSnapshot.collectAsStateWithLifecycle()
    val visualizerFrame by viewModel.visualizerFrame.collectAsStateWithLifecycle()
    val visualizerSettings by viewModel.visualizerSettings.collectAsStateWithLifecycle()
    val audioSettings by viewModel.audioSettings.collectAsStateWithLifecycle()
    val librarySettings by viewModel.librarySettings.collectAsStateWithLifecycle()
    val widgetSettings by viewModel.widgetSettings.collectAsStateWithLifecycle()
    val miniPlayerSettings by viewModel.miniPlayerSettings.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val favorites by viewModel.favoriteSongs.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayedSongs.collectAsStateWithLifecycle()
    val recentlyAdded by viewModel.recentlyAddedSongs.collectAsStateWithLifecycle()
    val mostPlayed by viewModel.mostPlayedSongs.collectAsStateWithLifecycle()
    val playlists by viewModel.playlistsWithSongs.collectAsStateWithLifecycle()
    val sortOrder by viewModel.songSortOrder.collectAsStateWithLifecycle()
    val sortAscending by viewModel.songSortAscending.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val currentLyrics by viewModel.currentLyrics.collectAsStateWithLifecycle()
    val fileManagerState by viewModel.fileManagerState.collectAsStateWithLifecycle()
    val toastMsg by viewModel.toastMessage.collectAsStateWithLifecycle()

    var selectedSongForSheet by remember { mutableStateOf<Song?>(null) }
    var detailsSong by remember { mutableStateOf<Song?>(null) }
    var detailsBitrate by remember { mutableIntStateOf(0) }
    var detailsSampleRate by remember { mutableIntStateOf(0) }

    LaunchedEffect(toastMsg) {
        if (!toastMsg.isNullOrBlank()) {
            Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
            viewModel.consumeToast()
        }
    }

    LaunchedEffect(detailsSong) {
        val s = detailsSong
        if (s != null) {
            val (br, sr) = viewModel.metadataExtractor.enrichTechnicalDetails(s)
            detailsBitrate = br
            detailsSampleRate = sr
        }
    }

    // Re-check dynamic permissions when returning from Android Settings (All Files Access)
    val activity = context as? Activity
    var permanentlyDeniedPerms by remember { mutableStateOf<Set<String>>(emptySet()) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPermissionsAndScanIfAllowed()
    }

    val audioPermName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted && activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(activity, audioPermName)) {
            permanentlyDeniedPerms = permanentlyDeniedPerms + audioPermName
            Toast.makeText(context, "Tap Allow again to enable audio permission in App Settings", Toast.LENGTH_LONG).show()
        } else if (granted) {
            permanentlyDeniedPerms = permanentlyDeniedPerms - audioPermName
        }
        viewModel.refreshPermissionsAndScanIfAllowed()
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val perm = Manifest.permission.POST_NOTIFICATIONS
            if (!granted && activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(activity, perm)) {
                permanentlyDeniedPerms = permanentlyDeniedPerms + perm
                Toast.makeText(context, "Tap Allow again to enable notifications in App Settings", Toast.LENGTH_LONG).show()
            } else if (granted) {
                permanentlyDeniedPerms = permanentlyDeniedPerms - perm
            }
        }
        viewModel.refreshPermissionsAndScanIfAllowed()
    }

    val visualizerPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val perm = Manifest.permission.RECORD_AUDIO
        if (!granted && activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(activity, perm)) {
            permanentlyDeniedPerms = permanentlyDeniedPerms + perm
            Toast.makeText(context, "Tap Allow again to enable microphone/visualizer permission in App Settings", Toast.LENGTH_LONG).show()
        } else if (granted) {
            permanentlyDeniedPerms = permanentlyDeniedPerms - perm
        }
        viewModel.refreshPermissionsAndScanIfAllowed()
    }

    val openAppSettings: () -> Unit = {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
            )
        }
    }

    val requestAudioRead: () -> Unit = {
        if (audioPermName in permanentlyDeniedPerms) {
            openAppSettings()
        } else {
            audioPermLauncher.launch(audioPermName)
        }
    }

    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val perm = Manifest.permission.POST_NOTIFICATIONS
            if (perm in permanentlyDeniedPerms) {
                openAppSettings()
            } else {
                notifPermLauncher.launch(perm)
            }
        }
    }

    val requestVisualizerPerm: () -> Unit = {
        val perm = Manifest.permission.RECORD_AUDIO
        if (perm in permanentlyDeniedPerms) {
            openAppSettings()
        } else {
            visualizerPermLauncher.launch(perm)
        }
    }

    val openAllFilesSettings: () -> Unit = {
        runCatching {
            context.startActivity(viewModel.storageManager.createAllFilesAccessIntent())
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRouteName = backStackEntry?.destination?.route ?: ""

    // A stable graphics-layer state keeps pointer updates off the full player composition path.
    val scope = rememberCoroutineScope()
    val screenHeightPx = with(LocalDensity.current) {
        LocalConfiguration.current.screenHeightDp.dp.toPx()
    }
    val playerOffset = remember { Animatable(0f) }
    var playerDragOffset by remember { mutableFloatStateOf(0f) }
    var playerGestureActive by remember { mutableStateOf(false) }
    var miniPullStarted by remember { mutableStateOf(false) }
    var fullPullStarted by remember { mutableStateOf(false) }
    val playerTranslationY = remember {
        derivedStateOf { if (playerGestureActive) playerDragOffset else playerOffset.value }
    }
    val gestureSlopPx = with(LocalDensity.current) { 12.dp.toPx() }

    val openPlayer: () -> Unit = {
        if (!currentRouteName.contains("NowPlayingRoute")) {
            scope.launch {
                playerOffset.snapTo(screenHeightPx)
                navController.navigate(NowPlayingRoute)
                playerOffset.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
    }

    val closePlayer: () -> Unit = {
        scope.launch {
            playerGestureActive = false
            playerOffset.animateTo(
                targetValue = screenHeightPx,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            navController.popBackStack()
            playerOffset.snapTo(0f)
            miniPullStarted = false
            fullPullStarted = false
        }
    }

    val onMiniPlayerPullUpDrag: (Float, Float, Boolean, Boolean) -> Unit = { dragY, velocityY, finished, cancelled ->
        if (!miniPullStarted && dragY < -gestureSlopPx) {
            miniPullStarted = true
            playerGestureActive = true
            playerDragOffset = (screenHeightPx + dragY).coerceIn(0f, screenHeightPx)
            navController.navigate(NowPlayingRoute)
        }
        if (miniPullStarted && !finished) {
            playerDragOffset = (screenHeightPx + dragY).coerceIn(0f, screenHeightPx)
        }
        if (miniPullStarted && finished) {
            val shouldOpen = !cancelled &&
                (-dragY >= screenHeightPx * 0.22f || velocityY <= -900f)
            scope.launch {
                playerOffset.snapTo(playerDragOffset)
                playerGestureActive = false
                if (shouldOpen) {
                    playerOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        initialVelocity = velocityY
                    )
                } else {
                    playerOffset.animateTo(
                        targetValue = screenHeightPx,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    navController.popBackStack()
                    playerOffset.snapTo(0f)
                }
                miniPullStarted = false
            }
        }
    }

    val onFullPlayerPullDownDrag: (Float, Float, Boolean, Boolean) -> Unit = { dragY, velocityY, finished, cancelled ->
        if (!fullPullStarted && dragY > gestureSlopPx) {
            fullPullStarted = true
            playerGestureActive = true
            playerDragOffset = dragY.coerceIn(0f, screenHeightPx)
        }
        if (fullPullStarted && !finished) {
            playerDragOffset = dragY.coerceIn(0f, screenHeightPx)
        }
        if (fullPullStarted && finished) {
            val shouldClose = !cancelled &&
                (dragY >= screenHeightPx * 0.22f || velocityY >= 900f)
            scope.launch {
                playerOffset.snapTo(playerDragOffset)
                playerGestureActive = false
                if (shouldClose) {
                    playerOffset.animateTo(
                        targetValue = screenHeightPx,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        initialVelocity = velocityY
                    )
                    navController.popBackStack()
                    playerOffset.snapTo(0f)
                } else {
                    playerOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
                fullPullStarted = false
            }
        }
    }

    BackHandler(enabled = currentRouteName.contains("NowPlayingRoute")) {
        closePlayer()
    }

    val showChrome = !currentRouteName.contains("NowPlayingRoute") &&
        !currentRouteName.contains("VisualizerRoute") &&
        !currentRouteName.contains("ThemeStudioRoute")

    val currentTab = when {
        currentRouteName.contains("LibraryRoute") -> TopTab.LIBRARY
        currentRouteName.contains("FilesRoute") -> TopTab.FILES
        currentRouteName.contains("SettingsRoute") -> TopTab.SETTINGS
        else -> TopTab.HOME
    }

    var miniPlayerDismissed by remember { mutableStateOf(false) }
    LaunchedEffect(playerSnapshot.currentSong?.id) { miniPlayerDismissed = false }
    val hasMiniPlayer = playerSnapshot.currentSong != null && !miniPlayerDismissed
    val barVisible = showChrome && !useNavigationRail && navigationConfig.isVisible
    val barIsTop = barVisible && navigationConfig.position == NavBarPosition.TOP
    val barIsBottom = barVisible && navigationConfig.position == NavBarPosition.BOTTOM
    val barHeightTotal = navigationConfig.heightDp +
        if (navigationConfig.style == NavBarStyle.FLOATING) 18f else 4f
    val topNavContentInset = if (barIsTop) barHeightTotal.dp else 0.dp

    val listBottomPadding = when {
        !showChrome -> 28.dp
        useNavigationRail && hasMiniPlayer -> 96.dp
        useNavigationRail -> 28.dp
        barIsBottom && hasMiniPlayer -> (barHeightTotal + 104f).dp
        barIsBottom -> (barHeightTotal + 28f).dp
        hasMiniPlayer -> 112.dp
        else -> 32.dp
    }

    val navigateToTopTab: (TopTab) -> Unit = { tab ->
        val target: Any = when (tab) {
            TopTab.HOME -> HomeRoute
            TopTab.LIBRARY -> LibraryRoute
            TopTab.FILES -> FilesRoute
            TopTab.SETTINGS -> SettingsRoute
        }
        navController.navigate(target) {
            popUpTo(HomeRoute) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val reducedAnim = themeConfig.reducedAnimations || themeConfig.animationIntensity < 0.05f

    LuminaTheme(themeConfig = themeConfig) {
        AmbientDynamicBackground(artworkUri = playerSnapshot.currentSong?.artworkUri) {
            Row(modifier = Modifier.fillMaxSize()) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = useNavigationRail && showChrome,
                    enter = if (reducedAnim) EnterTransition.None else slideInHorizontally { -it } + fadeIn(tween(200)),
                    exit = if (reducedAnim) ExitTransition.None else slideOutHorizontally { -it } + fadeOut(tween(180))
                ) {
                    LuminaNavigationRail(
                        selectedTab = currentTab,
                        onSelectTab = { tab ->
                            val target: Any = when (tab) {
                                TopTab.HOME -> HomeRoute
                                TopTab.LIBRARY -> LibraryRoute
                                TopTab.FILES -> FilesRoute
                                TopTab.SETTINGS -> SettingsRoute
                            }
                            navController.navigate(target) {
                                popUpTo(HomeRoute) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        modifier = Modifier.fillMaxHeight()
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute,
                        // Keep transition durations close to 45 FPS frame intervals (~22 ms).
                        // These are animation timings, not a hard device refresh-rate cap.
                        enterTransition = {
                            if (reducedAnim) EnterTransition.None
                            else {
                                val dest = targetState.destination.route ?: ""
                                when {
                                    dest.contains("NowPlayingRoute") -> EnterTransition.None
                                    dest.contains("VisualizerRoute") ->
                                        slideInVertically(
                                            animationSpec = tween(220, easing = FastOutSlowInEasing)
                                        ) { it / 5 } + fadeIn(tween(198, easing = FastOutSlowInEasing))
                                    dest.contains("HomeRoute") || dest.contains("LibraryRoute") ||
                                        dest.contains("FilesRoute") || dest.contains("SettingsRoute") ->
                                        fadeIn(tween(176, easing = FastOutSlowInEasing))
                                    else ->
                                        slideInHorizontally(
                                            animationSpec = tween(198, easing = FastOutSlowInEasing)
                                        ) { it / 8 } + fadeIn(tween(176, easing = FastOutSlowInEasing))
                                }
                            }
                        },
                        exitTransition = {
                            if (reducedAnim) ExitTransition.None
                            else {
                                val dest = targetState.destination.route ?: ""
                                if (dest.contains("NowPlayingRoute")) ExitTransition.None
                                else fadeOut(tween(132, easing = FastOutSlowInEasing))
                            }
                        },
                        popEnterTransition = {
                            if (reducedAnim) EnterTransition.None
                            else {
                                val source = initialState.destination.route ?: ""
                                if (source.contains("NowPlayingRoute")) EnterTransition.None
                                else fadeIn(tween(176, easing = FastOutSlowInEasing))
                            }
                        },
                        popExitTransition = {
                            if (reducedAnim) ExitTransition.None
                            else {
                                val src = initialState.destination.route ?: ""
                                when {
                                    src.contains("NowPlayingRoute") -> ExitTransition.None
                                    src.contains("VisualizerRoute") ->
                                        slideOutVertically(
                                            animationSpec = tween(220, easing = FastOutSlowInEasing)
                                        ) { it / 5 } + fadeOut(tween(176, easing = FastOutSlowInEasing))
                                    else ->
                                        slideOutHorizontally(
                                            animationSpec = tween(198, easing = FastOutSlowInEasing)
                                        ) { it / 8 } + fadeOut(tween(176, easing = FastOutSlowInEasing))
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = topNavContentInset)
                    ) {
                        composable<HomeRoute> {
                            HomeScreen(
                                profileName = profileName,
                                profileAvatarUri = profileAvatarUri,
                                library = library,
                                permissions = permissions,
                                homeSections = homeSections,
                                recentlyPlayed = recentlyPlayed,
                                recentlyAdded = recentlyAdded,
                                mostPlayed = mostPlayed,
                                favorites = favorites,
                                playlists = playlists,
                                currentPlayingId = playerSnapshot.currentSong?.id,
                                favoriteIds = favoriteIds,
                                onRequestAudioPermission = requestAudioRead,
                                onRescanLibrary = viewModel::triggerManualRescan,
                                onOpenSearch = { navController.navigate(SearchRoute) },
                                onOpenVisualizer = { navController.navigate(VisualizerRoute) },
                                onPlaySongs = viewModel::playSongs,
                                onOpenAlbum = { id -> navController.navigate(AlbumDetailRoute(id)) },
                                onOpenArtist = { name -> navController.navigate(ArtistDetailRoute(name)) },
                                onOpenPlaylist = { id -> navController.navigate(PlaylistDetailRoute(id)) },
                                onOpenGenre = { g -> navController.navigate(GenreDetailRoute(g)) },
                                onSongMore = { s -> selectedSongForSheet = s },
                                onUpdateHomeSections = viewModel::updateHomeSections,
                                onUpdateProfile = viewModel::updateProfile,
                                bottomContentPadding = listBottomPadding
                            )
                        }

                        composable<LibraryRoute> {
                            LibraryScreen(
                                library = library,
                                playlists = playlists,
                                favoriteIds = favoriteIds,
                                currentPlayingId = playerSnapshot.currentSong?.id,
                                sortOrder = sortOrder,
                                sortAscending = sortAscending,
                                searchQuery = searchQuery,
                                onSearchQueryChange = viewModel::setSearchQuery,
                                onSelectSortOrder = viewModel::setSongSort,
                                onRescan = viewModel::triggerManualRescan,
                                onPlaySongs = viewModel::playSongs,
                                onSongMore = { s -> selectedSongForSheet = s },
                                onOpenAlbum = { id -> navController.navigate(AlbumDetailRoute(id)) },
                                onOpenArtist = { name -> navController.navigate(ArtistDetailRoute(name)) },
                                onOpenGenre = { g -> navController.navigate(GenreDetailRoute(g)) },
                                onOpenFolder = { path, name -> navController.navigate(FolderDetailRoute(path, name)) },
                                onOpenPlaylist = { id -> navController.navigate(PlaylistDetailRoute(id)) },
                                onCreatePlaylist = { name -> viewModel.createPlaylist(name) },
                                onRenamePlaylist = viewModel::renamePlaylist,
                                onDeletePlaylist = viewModel::deletePlaylist,
                                getSortedSongs = viewModel::getSortedSongs,
                                bottomContentPadding = listBottomPadding
                            )
                        }

                        composable<FilesRoute> {
                            FileManagerScreen(
                                state = fileManagerState,
                                permissions = permissions,
                                onRequestAllFilesAccess = openAllFilesSettings,
                                onSelectRoot = viewModel::loadDirectory,
                                onNavigateToDir = viewModel::loadDirectory,
                                onNavigateUp = viewModel::navigateUpDirectory,
                                onPlayAudioFile = { path ->
                                    viewModel.playFilePath(path)
                                    navController.navigate(NowPlayingRoute)
                                },
                                onSearchQueryChange = viewModel::searchFilesInCurrentRoot,
                                onSelectSortOrder = viewModel::updateFileSort,
                                onToggleAudioOnly = viewModel::toggleFileAudioOnly,
                                onToggleSelect = viewModel::toggleFileSelection,
                                onClearSelection = viewModel::clearFileSelection,
                                onCreateFolder = viewModel::createNewFolder,
                                onRenameEntry = viewModel::renameFileEntry,
                                onDeletePaths = viewModel::deleteSelectedFiles,
                                onStageClipboard = viewModel::stageClipboard,
                                onPasteClipboard = viewModel::pasteClipboardHere,
                                bottomContentPadding = listBottomPadding
                            )
                        }

                        composable<SettingsRoute> {
                            SettingsScreen(
                                themeConfig = themeConfig,
                                navigationConfig = navigationConfig,
                                audioSettings = audioSettings,
                                visualizerSettings = visualizerSettings,
                                librarySettings = librarySettings,
                                widgetSettings = widgetSettings,
                                miniPlayerSettings = miniPlayerSettings,
                                permissions = permissions,
                                songCount = library.songs.size,
                                isPlaybackActive = playerSnapshot.isPlaying,
                                onOpenThemeStudio = { navController.navigate(ThemeStudioRoute) },
                                onOpenVisualizer = { navController.navigate(VisualizerRoute) },
                                onOpenFiles = { navController.navigate(FilesRoute) },
                                onUpdateThemeConfig = viewModel::updateThemeConfig,
                                onUpdateNavigationConfig = viewModel::updateNavigationConfig,
                                onResetNavigationConfig = viewModel::resetNavigationConfig,
                                onUpdateAudioSettings = viewModel::updateAudioSettings,
                                onUpdateVisualizerSettings = viewModel::updateVisualizerSettings,
                                onUpdateLibrarySettings = viewModel::updateLibrarySettings,
                                onUpdateWidgetSettings = viewModel::updateWidgetSettings,
                                onUpdateMiniPlayerSettings = viewModel::updateMiniPlayerSettings,
                                onResetMiniPlayerSettings = viewModel::resetMiniPlayerSettings,
                                onRequestAudioPermission = requestAudioRead,
                                onRequestAllFilesAccess = openAllFilesSettings,
                                onRequestNotificationPermission = requestNotifications,
                                onRequestVisualizerPermission = requestVisualizerPerm,
                                onRescanLibrary = viewModel::triggerManualRescan,
                                onExportBackup = viewModel::exportBackupToUri,
                                onImportBackup = viewModel::importBackupFromUri,
                                bottomContentPadding = listBottomPadding
                            )
                        }

                        composable<ThemeStudioRoute> {
                            ThemeStudioScreen(
                                themeConfig = themeConfig,
                                navigationConfig = navigationConfig,
                                onUpdateConfig = viewModel::updateThemeConfig,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable<NowPlayingRoute> {
                            val currentId = playerSnapshot.currentSong?.id
                            NowPlayingScreen(
                                snapshot = playerSnapshot,
                                isFavorite = currentId != null && currentId in favoriteIds,
                                lyrics = currentLyrics,
                                visualizerFrame = visualizerFrame,
                                visualizerSettings = visualizerSettings,
                                hasVisualizerPermission = permissions.hasVisualizerAudio,
                                audioSettings = audioSettings,
                                onBack = closePlayer,
                                onTogglePlayPause = viewModel.playbackController::togglePlayPause,
                                onNext = viewModel.playbackController::skipNext,
                                onPrevious = viewModel.playbackController::skipPrevious,
                                onSeekTo = viewModel.playbackController::seekTo,
                                onToggleShuffle = viewModel.playbackController::toggleShuffle,
                                onCycleRepeat = viewModel.playbackController::cycleRepeatMode,
                                onToggleFavorite = {
                                    playerSnapshot.currentSong?.let { viewModel.toggleFavorite(it) }
                                },
                                onSetSpeed = { spd ->
                                    viewModel.updateAudioSettings(audioSettings.copy(playbackSpeed = spd))
                                },
                                onSetSleepTimer = viewModel.playbackController::setSleepTimer,
                                onUpdateAudioSettings = viewModel::updateAudioSettings,
                                onSelectVisualizerStyle = { style ->
                                    viewModel.updateVisualizerSettings(visualizerSettings.copy(style = style))
                                },
                                onRequestVisualizerPermission = requestVisualizerPerm,
                                onAttachLrcUri = viewModel::attachLrcUriToCurrentSong,
                                onJumpToQueueIndex = viewModel.playbackController::jumpToQueueIndex,
                                onMoveQueueItem = viewModel.playbackController::moveQueueItem,
                                onRemoveQueueItem = viewModel.playbackController::removeQueueItem,
                                onVisualizerVisibilityChanged = viewModel::setVisualizerScreenVisible,
                                playerTranslationY = playerTranslationY,
                                onPullDownDrag = onFullPlayerPullDownDrag
                            )
                        }

                        composable<VisualizerRoute> {
                            VisualizerScreen(
                                snapshot = playerSnapshot,
                                frame = visualizerFrame,
                                settings = visualizerSettings,
                                hasPermission = permissions.hasVisualizerAudio,
                                onBack = { navController.popBackStack() },
                                onRequestPermission = requestVisualizerPerm,
                                onUpdateSettings = viewModel::updateVisualizerSettings,
                                onTogglePlayPause = viewModel.playbackController::togglePlayPause,
                                onNext = viewModel.playbackController::skipNext,
                                onPrevious = viewModel.playbackController::skipPrevious,
                                onVisibilityChanged = viewModel::setVisualizerScreenVisible
                            )
                        }

                        composable<SearchRoute> {
                            SearchScreen(
                                library = library,
                                currentPlayingId = playerSnapshot.currentSong?.id,
                                favoriteIds = favoriteIds,
                                onBack = { navController.popBackStack() },
                                onPlaySongs = viewModel::playSongs,
                                onOpenAlbum = { id -> navController.navigate(AlbumDetailRoute(id)) },
                                onOpenArtist = { name -> navController.navigate(ArtistDetailRoute(name)) },
                                onSongMore = { s -> selectedSongForSheet = s },
                                bottomContentPadding = listBottomPadding
                            )
                        }

                        composable<AlbumDetailRoute> { entry ->
                            val route = entry.toRoute<AlbumDetailRoute>()
                            val album = library.albums.firstOrNull { it.id == route.albumId }
                            val songs = library.songs.filter { it.albumId == route.albumId }.sortedBy { it.trackNumber }
                            SongCollectionDetailScreen(
                                title = album?.name ?: "Album",
                                subtitle = "${album?.artist ?: "Artist"} • ${songs.size} tracks",
                                artworkUri = album?.artworkUri,
                                songs = songs,
                                currentPlayingId = playerSnapshot.currentSong?.id,
                                favoriteIds = favoriteIds,
                                onBack = { navController.popBackStack() },
                                onPlaySongs = viewModel::playSongs,
                                onSongMore = { s -> selectedSongForSheet = s },
                                bottomContentPadding = listBottomPadding
                            )
                        }

                        composable<ArtistDetailRoute> { entry ->
                            val route = entry.toRoute<ArtistDetailRoute>()
                            val songs = library.songs.filter { it.artist == route.artistName }
                            SongCollectionDetailScreen(
                                title = route.artistName,
                                subtitle = "${songs.size} tracks",
                                artworkUri = songs.firstNotNullOfOrNull { it.artworkUri },
                                songs = songs,
                                currentPlayingId = playerSnapshot.currentSong?.id,
                                favoriteIds = favoriteIds,
                                onBack = { navController.popBackStack() },
                                onPlaySongs = viewModel::playSongs,
                                onSongMore = { s -> selectedSongForSheet = s },
                                bottomContentPadding = listBottomPadding
                            )
                        }

                        composable<GenreDetailRoute> { entry ->
                            val route = entry.toRoute<GenreDetailRoute>()
                            val songs = library.songs.filter { it.genre == route.genreName }
                            SongCollectionDetailScreen(
                                title = route.genreName,
                                subtitle = "${songs.size} tracks",
                                artworkUri = songs.firstNotNullOfOrNull { it.artworkUri },
                                songs = songs,
                                currentPlayingId = playerSnapshot.currentSong?.id,
                                favoriteIds = favoriteIds,
                                onBack = { navController.popBackStack() },
                                onPlaySongs = viewModel::playSongs,
                                onSongMore = { s -> selectedSongForSheet = s },
                                bottomContentPadding = listBottomPadding
                            )
                        }

                        composable<FolderDetailRoute> { entry ->
                            val route = entry.toRoute<FolderDetailRoute>()
                            val songs = library.songs.filter { it.folderPath == route.folderPath }
                            SongCollectionDetailScreen(
                                title = route.folderName,
                                subtitle = route.folderPath,
                                artworkUri = songs.firstNotNullOfOrNull { it.artworkUri },
                                songs = songs,
                                currentPlayingId = playerSnapshot.currentSong?.id,
                                favoriteIds = favoriteIds,
                                onBack = { navController.popBackStack() },
                                onPlaySongs = viewModel::playSongs,
                                onSongMore = { s -> selectedSongForSheet = s },
                                bottomContentPadding = listBottomPadding
                            )
                        }

                        composable<PlaylistDetailRoute> { entry ->
                            val route = entry.toRoute<PlaylistDetailRoute>()
                            val pl = playlists.firstOrNull { it.playlist.id == route.playlistId }
                            PlaylistDetailScreen(
                                playlist = pl,
                                currentPlayingId = playerSnapshot.currentSong?.id,
                                favoriteIds = favoriteIds,
                                onBack = { navController.popBackStack() },
                                onPlaySongs = viewModel::playSongs,
                                onMoveSong = viewModel::movePlaylistSong,
                                onRemoveSong = viewModel::removeSongFromPlaylist,
                                onSongMore = { s -> selectedSongForSheet = s },
                                bottomContentPadding = listBottomPadding
                            )
                        }
                    }

                    // Top Liquid Glass Navigation Bar (when positioned at Top)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = barIsTop,
                        enter = if (reducedAnim) EnterTransition.None else slideInVertically(tween(240)) { -it / 2 } + fadeIn(tween(200)),
                        exit = if (reducedAnim) ExitTransition.None else slideOutVertically(tween(200)) { -it / 2 } + fadeOut(tween(160)),
                        modifier = Modifier.align(Alignment.TopCenter)
                    ) {
                        FloatingGlassBottomBar(
                            selectedTab = currentTab,
                            onSelectTab = navigateToTopTab,
                            navConfig = navigationConfig
                        )
                    }

                    // Quick-Nav Switcher Pill when Navigation Bar is hidden
                    if (showChrome && !useNavigationRail && !navigationConfig.isVisible) {
                        val tokens = LocalLuminaTheme.current
                        var quickMenuOpen by remember { mutableStateOf(false) }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .navigationBarsPadding()
                                .padding(
                                    end = 16.dp,
                                    bottom = if (hasMiniPlayer) 96.dp else 16.dp
                                )
                        ) {
                            SmallFloatingActionButton(
                                onClick = { quickMenuOpen = true },
                                shape = RoundedCornerShape(18.dp),
                                containerColor = tokens.glassCardColor,
                                contentColor = tokens.accent
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Apps,
                                    contentDescription = "Open navigation menu",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = quickMenuOpen,
                                onDismissRequest = { quickMenuOpen = false }
                            ) {
                                TopTab.entries.forEach { tab ->
                                    DropdownMenuItem(
                                        text = { Text(tab.label) },
                                        leadingIcon = { Icon(tab.activeIcon, contentDescription = null) },
                                        onClick = {
                                            quickMenuOpen = false
                                            navigateToTopTab(tab)
                                        }
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Show Navigation Bar") },
                                    leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null) },
                                    onClick = {
                                        quickMenuOpen = false
                                        viewModel.updateNavigationConfig(navigationConfig.copy(isVisible = true))
                                    }
                                )
                            }
                        }
                    }

                    // Floating Mini-Player & Bottom Liquid Glass Navigation
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showChrome,
                        enter = if (reducedAnim) EnterTransition.None else slideInVertically(tween(240)) { it / 2 } + fadeIn(tween(200)),
                        exit = if (reducedAnim) ExitTransition.None else slideOutVertically(tween(200)) { it / 2 } + fadeOut(tween(160)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(
                                bottom = when {
                                    useNavigationRail -> 12.dp
                                    !barIsBottom -> 12.dp
                                    else -> 0.dp
                                }
                            )
                    ) {
                        Column(
                            modifier = if (!barIsBottom && !useNavigationRail) {
                                Modifier.navigationBarsPadding()
                            } else Modifier
                        ) {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = hasMiniPlayer,
                                enter = if (reducedAnim) EnterTransition.None else slideInVertically(tween(220)) { it / 2 } + fadeIn(tween(200)),
                                exit = if (reducedAnim) ExitTransition.None else slideOutVertically(tween(180)) { it / 2 } + fadeOut(tween(150))
                            ) {
                                Column {
                                    val currentId = playerSnapshot.currentSong?.id
                                    MiniPlayerBar(
                                        snapshot = playerSnapshot,
                                        isFavorite = currentId != null && currentId in favoriteIds,
                                        onOpenNowPlaying = openPlayer,
                                        onTogglePlayPause = viewModel.playbackController::togglePlayPause,
                                        onNext = viewModel.playbackController::skipNext,
                                        onPrevious = viewModel.playbackController::skipPrevious,
                                        onToggleFavorite = {
                                            playerSnapshot.currentSong?.let { viewModel.toggleFavorite(it) }
                                        },
                                        onDismiss = { miniPlayerDismissed = true },
                                        settings = miniPlayerSettings,
                                        onPullUpDrag = onMiniPlayerPullUpDrag
                                    )
                                    if (barIsBottom) {
                                        Spacer(Modifier.height(2.dp))
                                    }
                                }
                            }
                            if (barIsBottom) {
                                FloatingGlassBottomBar(
                                    selectedTab = currentTab,
                                    onSelectTab = navigateToTopTab,
                                    navConfig = navigationConfig
                                )
                            }
                        }
                    }
                }
            }

            selectedSongForSheet?.let { song ->
                SongActionSheet(
                    song = song,
                    isFavorite = song.id in favoriteIds,
                    playlists = playlists,
                    onDismiss = { selectedSongForSheet = null },
                    onPlayNow = { viewModel.playSong(song) },
                    onPlayNext = { viewModel.playbackController.playNextInQueue(song) },
                    onAddToQueue = { viewModel.playbackController.addToQueue(song) },
                    onToggleFavorite = { viewModel.toggleFavorite(song) },
                    onAddToPlaylist = { plId -> viewModel.addSongToPlaylist(plId, song) },
                    onCreatePlaylistWithSong = { name -> viewModel.createPlaylist(name, song) },
                    onShowDetails = { detailsSong = song }
                )
            }

            detailsSong?.let { song ->
                SongDetailsDialog(
                    song = song,
                    bitrateKbps = detailsBitrate,
                    sampleRateHz = detailsSampleRate,
                    onDismiss = { detailsSong = null }
                )
            }
        }
    }
}
