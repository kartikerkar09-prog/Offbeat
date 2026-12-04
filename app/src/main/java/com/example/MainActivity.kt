package com.example

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.db.TrackEntity
import com.example.data.model.PlaylistWithMeta
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.ArtistDetailModalSheet
import com.example.ui.components.AudioEffectsSheet
import com.example.ui.components.CropShape
import com.example.ui.components.FlowActionConfirmationBanner
import com.example.ui.components.GlowPickerSheet
import com.example.ui.components.ImageCropperDialog
import com.example.ui.components.MainNavTab
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.OffbeatBottomNavBar
import com.example.ui.components.OffbeatLoadingScreen
import com.example.ui.components.OffbeatSpring
import com.example.ui.components.PlaylistEditorSheet
import com.example.ui.components.ProfileAccountSheet
import com.example.ui.components.ProvideFloatingEnvironment
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.components.SongInfoDialog
import com.example.ui.components.TrackOptionsBottomSheet
import com.example.ui.navigation.OffbeatRoute
import com.example.ui.screens.AboutOffbeatScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CollectionDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.WrappedScreen
import com.example.ui.theme.OffbeatBlack
import com.example.ui.theme.OffbeatTheme
import com.example.ui.viewmodel.OffbeatViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OffbeatTheme {
                OffbeatAppRoot()
            }
        }
    }
}

@Composable
fun OffbeatAppRoot(
    viewModel: OffbeatViewModel = viewModel(),
) {
    val context = LocalContext.current
    val safFolders by viewModel.safFolderUris.collectAsStateWithLifecycle()
    val permissionPromptedOnce by viewModel.permissionPromptedOnce.collectAsStateWithLifecycle()
    val isLowEndMode by viewModel.isLowEndPerformanceMode.collectAsStateWithLifecycle()
    val glowConfig by viewModel.glowConfig.collectAsStateWithLifecycle()
    val coverPalette by viewModel.coverPaletteColors.collectAsStateWithLifecycle()
    val authInitialized by viewModel.authInitialized.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val savedProfiles by viewModel.savedProfiles.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val showSonicPassAuth by viewModel.showSonicPassAuth.collectAsStateWithLifecycle()

    // Track Power Save Mode changes dynamically so Low-End Performance Mode responds immediately
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                viewModel.refreshSystemPowerState()
            }
        }
        val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { },
    )

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            viewModel.markPermissionPrompted()
            if (granted) {
                viewModel.completeOnboardingAndScan()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            } else {
                viewModel.showMessage("Demo tracks ready — tap Scan Local Music anytime.")
            }
        },
    )

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
        onResult = { treeUri: Uri? ->
            if (treeUri != null) {
                viewModel.addSafFolderAndScan(treeUri)
            }
        },
    )

    var showFlowIntro by rememberSaveable { mutableStateOf(true) }
    val introReady = !showFlowIntro
    val isSignedIn = authInitialized && activeProfile != null

    // Delay permission popups until AFTER the startup Loading Screen finishes (with Guest mode ready)
    LaunchedEffect(introReady, isSignedIn, showSonicPassAuth, permissionPromptedOnce, safFolders) {
        if (introReady && isSignedIn && !showSonicPassAuth && !permissionPromptedOnce && !viewModel.hasMediaPermission() && safFolders.isEmpty()) {
            delay(480L)
            viewModel.markPermissionPrompted()
            audioPermissionLauncher.launch(audioPermission)
        }
    }

    val requestAudioOrScan: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(context, audioPermission) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.completeOnboardingAndScan()
        } else {
            viewModel.markPermissionPrompted()
            audioPermissionLauncher.launch(audioPermission)
        }
    }

    ProvideFloatingEnvironment(
        isLowEndMode = isLowEndMode,
        glowConfig = glowConfig,
        coverPrimaryColor = coverPalette.primary,
        coverSecondaryColor = coverPalette.secondary,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(OffbeatBlack),
        ) {
            if (isSignedIn) {
                MainOffbeatScaffold(
                    viewModel = viewModel,
                    introReady = introReady,
                    onPickMusicFolder = { folderPickerLauncher.launch(null) },
                    onRequestAudioPermission = requestAudioOrScan,
                )
            }

            AnimatedVisibility(
                visible = showSonicPassAuth,
                enter = slideInVertically(OffbeatSpring.BouncyIntOffset) { it } + fadeIn(tween(520)),
                exit = slideOutVertically(OffbeatSpring.BouncyIntOffset) { it } + fadeOut(tween(420)),
            ) {
                AuthScreen(
                    isCurrentlyGuest = activeProfile?.isGuest != false,
                    guestAvatarPath = activeProfile?.takeIf { it.isGuest }?.avatarPath,
                    savedProfiles = savedProfiles,
                    authError = authError,
                    onClearError = viewModel::clearAuthError,
                    onCreateSonicPass = viewModel::createSonicPass,
                    onSignInSonicPass = viewModel::signInSonicPass,
                    onBackToApp = viewModel::closeSonicPassAuth,
                )
            }

            if (showFlowIntro) {
                OffbeatLoadingScreen(
                    shouldPlaySound = viewModel::isStartupSoundEnabledSuspend,
                    onFinished = { showFlowIntro = false },
                )
            }
        }
    }
}

@Composable
private fun MainOffbeatScaffold(
    viewModel: OffbeatViewModel,
    introReady: Boolean,
    onPickMusicFolder: () -> Unit,
    onRequestAudioPermission: () -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination

    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val isDemoModeActive by viewModel.isDemoCatalogActive.collectAsStateWithLifecycle()
    val isLowEndMode by viewModel.isLowEndPerformanceMode.collectAsStateWithLifecycle()
    val isSystemLowEnd by viewModel.isSystemLowEndDevice.collectAsStateWithLifecycle()
    val isStartupSoundEnabled by viewModel.startupSoundEnabled.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val savedProfiles by viewModel.savedProfiles.collectAsStateWithLifecycle()
    val likedTracks by viewModel.likedTracks.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val genres by viewModel.genres.collectAsStateWithLifecycle()
    val dailyMixes by viewModel.dailyMixes.collectAsStateWithLifecycle()
    val smartMixes by viewModel.smartMixes.collectAsStateWithLifecycle()
    val glowConfig by viewModel.glowConfig.collectAsStateWithLifecycle()
    val coverPaletteColors by viewModel.coverPaletteColors.collectAsStateWithLifecycle()
    val audioEffectsState by viewModel.audioEffectsState.collectAsStateWithLifecycle()
    val onlineSearchResults by viewModel.onlineSearchResults.collectAsStateWithLifecycle()
    val isSearchingOnline by viewModel.isSearchingOnline.collectAsStateWithLifecycle()
    val onlineSearchError by viewModel.onlineSearchError.collectAsStateWithLifecycle()
    val offlineSavedIds by viewModel.offlineSavedIds.collectAsStateWithLifecycle()
    val activeArtistProfile by viewModel.activeArtistProfile.collectAsStateWithLifecycle()
    val isLoadingArtistProfile by viewModel.isLoadingArtistProfile.collectAsStateWithLifecycle()
    val quickAccessItems by viewModel.quickAccessItems.collectAsStateWithLifecycle()
    val recentlyPlayedAlbums by viewModel.recentlyPlayedAlbums.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val lyricsState by viewModel.lyricsState.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val safFolders by viewModel.safFolderUris.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchFilter by viewModel.searchFilter.collectAsStateWithLifecycle()
    val libraryFilter by viewModel.libraryFilter.collectAsStateWithLifecycle()
    val wrappedTimeRange by viewModel.wrappedTimeRange.collectAsStateWithLifecycle()
    val wrappedStats by viewModel.wrappedStats.collectAsStateWithLifecycle()

    var pendingAvatarCropUri by remember { mutableStateOf<Uri?>(null) }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                pendingAvatarCropUri = uri
            }
        },
    )

    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
        onResult = { uri ->
            if (uri != null) {
                viewModel.exportSonicPassBackup(uri)
            }
        },
    )

    val backupImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.importSonicPassBackup(uri)
            }
        },
    )

    var showNowPlaying by rememberSaveable { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var showGlowPickerSheet by remember { mutableStateOf(false) }
    var showAudioEffectsSheet by remember { mutableStateOf(false) }
    var artistSheetTarget by remember { mutableStateOf<String?>(null) }
    var selectedTrackForMenu by remember { mutableStateOf<TrackEntity?>(null) }
    var selectedPlaylistContextId by remember { mutableStateOf<Long?>(null) }
    var trackToAddToPlaylist by remember { mutableStateOf<TrackEntity?>(null) }
    var trackForInfoDialog by remember { mutableStateOf<TrackEntity?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var playlistToEdit by remember { mutableStateOf<PlaylistWithMeta?>(null) }
    var skipDirection by remember { mutableIntStateOf(1) }

    var activeFlowMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            activeFlowMessage = msg
        }
    }
    LaunchedEffect(activeFlowMessage) {
        if (activeFlowMessage != null) {
            delay(2900L)
            activeFlowMessage = null
        }
    }

    val selectedTab = when {
        destination?.hasRoute<OffbeatRoute.Search>() == true -> MainNavTab.SEARCH
        destination?.hasRoute<OffbeatRoute.Library>() == true -> MainNavTab.LIBRARY
        destination?.hasRoute<OffbeatRoute.Wrapped>() == true -> MainNavTab.WRAPPED
        else -> MainNavTab.HOME
    }

    val navigateToTopTab: (MainNavTab) -> Unit = { tab ->
        val route: OffbeatRoute = when (tab) {
            MainNavTab.HOME -> OffbeatRoute.Home
            MainNavTab.SEARCH -> OffbeatRoute.Search
            MainNavTab.LIBRARY -> OffbeatRoute.Library
            MainNavTab.WRAPPED -> OffbeatRoute.Wrapped
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val bottomContentPadding = PaddingValues(
        bottom = if (playbackState.currentTrack != null) 136.dp else 72.dp,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OffbeatBlack),
    ) {
        Scaffold(
            containerColor = OffbeatBlack,
            bottomBar = {
                Column {
                    AnimatedVisibility(
                        visible = playbackState.currentTrack != null && !showNowPlaying,
                        enter = slideInVertically(OffbeatSpring.BouncyIntOffset) { it } + fadeIn(tween(650)),
                        exit = slideOutVertically(OffbeatSpring.BouncyIntOffset) { it } + fadeOut(tween(500)),
                    ) {
                        MiniPlayerBar(
                            playbackState = playbackState,
                            skipDirection = skipDirection,
                            onTogglePlayPause = { viewModel.playbackController.togglePlayPause() },
                            onToggleLike = { viewModel.toggleLike(it) },
                            onSkipNext = {
                                skipDirection = 1
                                viewModel.playbackController.skipToNext()
                            },
                            onSkipPrevious = {
                                skipDirection = -1
                                viewModel.playbackController.skipToPrevious()
                            },
                            onOpenNowPlaying = { showNowPlaying = true },
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                    OffbeatBottomNavBar(
                        selectedTab = selectedTab,
                        onSelectTab = navigateToTopTab,
                    )
                }
            },
        ) { _ ->
            NavHost(
                navController = navController,
                startDestination = OffbeatRoute.Home,
                enterTransition = { fadeIn(tween(420)) + slideInHorizontally(tween(420)) { it / 14 } },
                exitTransition = { fadeOut(tween(340)) },
                popEnterTransition = { fadeIn(tween(420)) + slideInHorizontally(tween(420)) { -it / 14 } },
                popExitTransition = { fadeOut(tween(340)) + slideOutHorizontally(tween(340)) { it / 12 } },
                modifier = Modifier.fillMaxSize(),
            ) {
                composable<OffbeatRoute.Home> {
                    HomeScreen(
                        introReady = introReady,
                        activeProfile = activeProfile,
                        quickAccessItems = quickAccessItems,
                        recentlyPlayedAlbums = recentlyPlayedAlbums,
                        dailyMixes = dailyMixes,
                        smartMixes = smartMixes,
                        totalTracksCount = allTracks.size,
                        isScanning = isScanning,
                        hasMediaPermission = viewModel.hasMediaPermission(),
                        isDemoModeActive = isDemoModeActive,
                        bottomPadding = bottomContentPadding,
                        onOpenProfile = { showProfileSheet = true },
                        onOpenSonicPassAuth = { viewModel.openSonicPassAuth() },
                        onOpenSettings = { showSettingsSheet = true },
                        onQuickAccessClick = { item ->
                            when (item) {
                                is com.example.data.model.QuickAccessItem.LikedSongs ->
                                    navController.navigate(OffbeatRoute.LikedSongsDetail)
                                is com.example.data.model.QuickAccessItem.AlbumShortcut ->
                                    navController.navigate(
                                        OffbeatRoute.AlbumDetail(item.album.name, item.album.artist)
                                    )
                                is com.example.data.model.QuickAccessItem.PlaylistShortcut ->
                                    navController.navigate(
                                        OffbeatRoute.PlaylistDetail(item.playlistWithMeta.playlist.id)
                                    )
                            }
                        },
                        onAlbumClick = { album ->
                            navController.navigate(OffbeatRoute.AlbumDetail(album.name, album.artist))
                        },
                        onDailyMixClick = { mix ->
                            navController.navigate(OffbeatRoute.DailyMixDetail(mix.id))
                        },
                        onPickMusicFolder = onPickMusicFolder,
                        onRescanClick = { viewModel.rescanLibrary(silent = false) },
                        onRequestAudioPermission = onRequestAudioPermission,
                        onTryDemoModeClick = { viewModel.setDemoModeEnabled(true) },
                    )
                }

                composable<OffbeatRoute.Search> {
                    SearchScreen(
                        query = searchQuery,
                        selectedFilter = searchFilter,
                        allTracks = allTracks,
                        onlineTracks = onlineSearchResults,
                        isSearchingOnline = isSearchingOnline,
                        onlineSearchError = onlineSearchError,
                        offlineSavedIds = offlineSavedIds,
                        artists = artists,
                        albums = albums,
                        playlists = playlists,
                        genres = genres,
                        currentTrackId = playbackState.currentTrack?.id,
                        bottomPadding = bottomContentPadding,
                        onQueryChange = viewModel::setSearchQuery,
                        onFilterChange = viewModel::setSearchFilter,
                        onTrackClick = { track, list ->
                            val idx = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                            val label = if (track.sourceType == TrackEntity.SOURCE_AUDIUS ||
                                track.sourceType == TrackEntity.SOURCE_ITUNES_PREVIEW
                            ) "Online Stream" else "Search"
                            viewModel.playTracks(list, idx, sourceLabel = label)
                        },
                        onSaveOfflineClick = viewModel::saveOnlineTrackOffline,
                        onTrackMoreClick = { track ->
                            selectedPlaylistContextId = null
                            selectedTrackForMenu = track
                        },
                        onTrackSwipeAddToQueue = viewModel::addToQueue,
                        onTrackSwipeToggleLike = viewModel::toggleLike,
                        onArtistClick = { artist ->
                            navController.navigate(OffbeatRoute.ArtistDetail(artist.name))
                        },
                        onAlbumClick = { album ->
                            navController.navigate(OffbeatRoute.AlbumDetail(album.name, album.artist))
                        },
                        onPlaylistClick = { pl ->
                            navController.navigate(OffbeatRoute.PlaylistDetail(pl.playlist.id))
                        },
                        onGenreClick = { genre ->
                            navController.navigate(OffbeatRoute.GenreDetail(genre.genre))
                        },
                    )
                }

                composable<OffbeatRoute.Library> {
                    LibraryScreen(
                        selectedFilter = libraryFilter,
                        likedCount = likedTracks.size,
                        playlists = playlists,
                        artists = artists,
                        albums = albums,
                        allTracks = allTracks,
                        currentTrackId = playbackState.currentTrack?.id,
                        bottomPadding = bottomContentPadding,
                        onFilterChange = viewModel::setLibraryFilter,
                        onCreatePlaylistClick = { showCreatePlaylistDialog = true },
                        onLikedSongsClick = { navController.navigate(OffbeatRoute.LikedSongsDetail) },
                        onPlaylistClick = { pl ->
                            navController.navigate(OffbeatRoute.PlaylistDetail(pl.playlist.id))
                        },
                        onRenamePlaylist = { pl -> playlistToEdit = pl },
                        onDeletePlaylist = { pl -> viewModel.deletePlaylist(pl.playlist.id) },
                        onArtistClick = { artist ->
                            navController.navigate(OffbeatRoute.ArtistDetail(artist.name))
                        },
                        onAlbumClick = { album ->
                            navController.navigate(OffbeatRoute.AlbumDetail(album.name, album.artist))
                        },
                        onTrackClick = { track, list ->
                            val idx = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                            viewModel.playTracks(list, idx, sourceLabel = "Downloaded Songs")
                        },
                        onTrackMoreClick = { track ->
                            selectedPlaylistContextId = null
                            selectedTrackForMenu = track
                        },
                        onTrackSwipeAddToQueue = viewModel::addToQueue,
                        onTrackSwipeToggleLike = viewModel::toggleLike,
                    )
                }

                composable<OffbeatRoute.Wrapped> {
                    WrappedScreen(
                        stats = wrappedStats,
                        selectedTimeRange = wrappedTimeRange,
                        profileHandle = activeProfile?.username ?: "guest",
                        bottomPadding = bottomContentPadding,
                        onTimeRangeChange = viewModel::setWrappedTimeRange,
                        onPlayPreviewSong = viewModel::playWrappedSongById,
                        onShowMessage = viewModel::showMessage,
                    )
                }

                composable<OffbeatRoute.LikedSongsDetail> {
                    CollectionDetailScreen(
                        title = "Liked Songs",
                        subtitle = "${likedTracks.size} ${if (likedTracks.size == 1) "song" else "songs"}",
                        artworkPath = null,
                        isLikedCollection = true,
                        tracks = likedTracks,
                        currentTrackId = playbackState.currentTrack?.id,
                        bottomPadding = bottomContentPadding,
                        onBack = { navController.popBackStack() },
                        onPlayAll = { shuffle ->
                            viewModel.playTracks(likedTracks, 0, "Liked Songs", shuffle)
                        },
                        onTrackClick = { _, index ->
                            viewModel.playTracks(likedTracks, index, "Liked Songs")
                        },
                        onTrackMoreClick = { track ->
                            selectedPlaylistContextId = null
                            selectedTrackForMenu = track
                        },
                        onTrackSwipeAddToQueue = viewModel::addToQueue,
                        onTrackSwipeToggleLike = viewModel::toggleLike,
                    )
                }

                composable<OffbeatRoute.AlbumDetail> { entry ->
                    val route = entry.toRoute<OffbeatRoute.AlbumDetail>()
                    val album = albums.find { it.name == route.albumName && it.artist == route.artistName }
                    val tracks = album?.tracks.orEmpty()
                    CollectionDetailScreen(
                        title = route.albumName,
                        subtitle = "Album • ${route.artistName} • ${tracks.size} songs",
                        artworkPath = album?.artworkPath,
                        tracks = tracks,
                        currentTrackId = playbackState.currentTrack?.id,
                        bottomPadding = bottomContentPadding,
                        onBack = { navController.popBackStack() },
                        onPlayAll = { shuffle ->
                            viewModel.playTracks(tracks, 0, route.albumName, shuffle)
                        },
                        onTrackClick = { _, index ->
                            viewModel.playTracks(tracks, index, route.albumName)
                        },
                        onTrackMoreClick = { track ->
                            selectedPlaylistContextId = null
                            selectedTrackForMenu = track
                        },
                        onTrackSwipeAddToQueue = viewModel::addToQueue,
                        onTrackSwipeToggleLike = viewModel::toggleLike,
                    )
                }

                composable<OffbeatRoute.ArtistDetail> { entry ->
                    val route = entry.toRoute<OffbeatRoute.ArtistDetail>()
                    val artist = artists.find { it.name == route.artistName }
                    val tracks = artist?.tracks.orEmpty()
                    LaunchedEffect(route.artistName) {
                        viewModel.loadArtistProfile(route.artistName)
                    }
                    val matchedProfile = activeArtistProfile?.takeIf {
                        it.name.equals(route.artistName, ignoreCase = true)
                    }
                    CollectionDetailScreen(
                        title = route.artistName,
                        subtitle = "Artist • ${tracks.size} local songs",
                        artworkPath = matchedProfile?.imageUrl ?: artist?.artworkPath,
                        tracks = tracks,
                        currentTrackId = playbackState.currentTrack?.id,
                        showAboutArtistCard = true,
                        artistProfile = matchedProfile,
                        isLoadingArtistProfile = isLoadingArtistProfile,
                        onToggleFollowArtist = {
                            viewModel.toggleFollowArtist(
                                artistName = route.artistName,
                                imageUrl = matchedProfile?.imageUrl ?: artist?.artworkPath,
                            )
                        },
                        bottomPadding = bottomContentPadding,
                        onBack = { navController.popBackStack() },
                        onPlayAll = { shuffle ->
                            viewModel.playTracks(tracks, 0, route.artistName, shuffle)
                        },
                        onTrackClick = { _, index ->
                            viewModel.playTracks(tracks, index, route.artistName)
                        },
                        onTrackMoreClick = { track ->
                            selectedPlaylistContextId = null
                            selectedTrackForMenu = track
                        },
                        onTrackSwipeAddToQueue = viewModel::addToQueue,
                        onTrackSwipeToggleLike = viewModel::toggleLike,
                    )
                }

                composable<OffbeatRoute.GenreDetail> { entry ->
                    val route = entry.toRoute<OffbeatRoute.GenreDetail>()
                    val category = genres.find { it.genre == route.genreName }
                    val tracks = category?.tracks.orEmpty()
                    CollectionDetailScreen(
                        title = route.genreName,
                        subtitle = "Genre • ${tracks.size} songs",
                        artworkPath = category?.sampleArtworkPath,
                        accentOverride = category?.color,
                        tracks = tracks,
                        currentTrackId = playbackState.currentTrack?.id,
                        bottomPadding = bottomContentPadding,
                        onBack = { navController.popBackStack() },
                        onPlayAll = { shuffle ->
                            viewModel.playTracks(tracks, 0, route.genreName, shuffle)
                        },
                        onTrackClick = { _, index ->
                            viewModel.playTracks(tracks, index, route.genreName)
                        },
                        onTrackMoreClick = { track ->
                            selectedPlaylistContextId = null
                            selectedTrackForMenu = track
                        },
                        onTrackSwipeAddToQueue = viewModel::addToQueue,
                        onTrackSwipeToggleLike = viewModel::toggleLike,
                    )
                }

                composable<OffbeatRoute.DailyMixDetail> { entry ->
                    val route = entry.toRoute<OffbeatRoute.DailyMixDetail>()
                    val mix = (dailyMixes + smartMixes).find { it.id == route.mixId }
                    val tracks = mix?.tracks.orEmpty()
                    CollectionDetailScreen(
                        title = mix?.title ?: "Daily Mix",
                        subtitle = mix?.subtitle ?: "${tracks.size} songs",
                        artworkPath = mix?.coverArtworkPath,
                        accentOverride = mix?.accentColor,
                        tracks = tracks,
                        currentTrackId = playbackState.currentTrack?.id,
                        bottomPadding = bottomContentPadding,
                        onBack = { navController.popBackStack() },
                        onPlayAll = { shuffle ->
                            viewModel.playTracks(tracks, 0, mix?.title ?: "Daily Mix", shuffle)
                        },
                        onTrackClick = { _, index ->
                            viewModel.playTracks(tracks, index, mix?.title ?: "Daily Mix")
                        },
                        onTrackMoreClick = { track ->
                            selectedPlaylistContextId = null
                            selectedTrackForMenu = track
                        },
                        onTrackSwipeAddToQueue = viewModel::addToQueue,
                        onTrackSwipeToggleLike = viewModel::toggleLike,
                    )
                }

                composable<OffbeatRoute.PlaylistDetail> { entry ->
                    val route = entry.toRoute<OffbeatRoute.PlaylistDetail>()
                    val pl = playlists.find { it.playlist.id == route.playlistId }
                    val tracks = pl?.tracks.orEmpty()
                    CollectionDetailScreen(
                        title = pl?.playlist?.name ?: "Playlist",
                        subtitle = "Playlist • ${tracks.size} songs",
                        artworkPath = pl?.coverArtworkPath,
                        customCoverPath = pl?.playlist?.customCoverPath,
                        coverGradientId = pl?.playlist?.coverGradientId,
                        coverBadge = pl?.playlist?.coverBadge,
                        isPlaylistEditable = pl != null,
                        tracks = tracks,
                        currentTrackId = playbackState.currentTrack?.id,
                        bottomPadding = bottomContentPadding,
                        onBack = { navController.popBackStack() },
                        onPlayAll = { shuffle ->
                            viewModel.playTracks(tracks, 0, pl?.playlist?.name ?: "Playlist", shuffle)
                        },
                        onTrackClick = { _, index ->
                            viewModel.playTracks(tracks, index, pl?.playlist?.name ?: "Playlist")
                        },
                        onTrackMoreClick = { track ->
                            selectedPlaylistContextId = route.playlistId
                            selectedTrackForMenu = track
                        },
                        onTrackSwipeAddToQueue = viewModel::addToQueue,
                        onTrackSwipeToggleLike = viewModel::toggleLike,
                        onRenamePlaylist = { pl?.let { playlistToEdit = it } },
                        onDeletePlaylist = {
                            pl?.let {
                                viewModel.deletePlaylist(it.playlist.id)
                                navController.popBackStack()
                            }
                        },
                        onMoveTrack = { from, to ->
                            viewModel.moveTrackInPlaylist(route.playlistId, from, to)
                        },
                    )
                }

                composable<OffbeatRoute.About> {
                    AboutOffbeatScreen(
                        isLowEndMode = isLowEndMode,
                        isSystemLowEnd = isSystemLowEnd,
                        bottomPadding = bottomContentPadding,
                        onBack = { navController.popBackStack() },
                        onShowMessage = viewModel::showMessage,
                    )
                }
            }
        }

        // Prefetch artist info while Now Playing is visible
        LaunchedEffect(showNowPlaying, playbackState.currentTrack?.artist) {
            val artist = playbackState.currentTrack?.artist
            if (showNowPlaying && !artist.isNullOrBlank()) {
                viewModel.loadArtistProfile(artist)
            }
        }

        // Slide-up full-screen Now Playing Player with spring shared-bounds-style expansion
        AnimatedVisibility(
            visible = showNowPlaying && playbackState.currentTrack != null,
            enter = slideInVertically(OffbeatSpring.BouncyIntOffset) { it } +
                scaleIn(OffbeatSpring.BouncyFloat, initialScale = 0.92f) +
                fadeIn(tween(650)),
            exit = slideOutVertically(OffbeatSpring.BouncyIntOffset) { it } +
                scaleOut(OffbeatSpring.BouncyFloat, targetScale = 0.92f) +
                fadeOut(tween(520)),
        ) {
            val activeTrackArtist = playbackState.currentTrack?.artist
            val matchedArtistProfile = activeArtistProfile?.takeIf {
                activeTrackArtist != null && it.name.equals(activeTrackArtist, ignoreCase = true)
            }
            NowPlayingScreen(
                playbackState = playbackState,
                lyricsState = lyricsState,
                audioEffectsState = audioEffectsState,
                artistProfile = matchedArtistProfile,
                isLoadingArtistProfile = isLoadingArtistProfile,
                skipDirection = skipDirection,
                onCollapse = { showNowPlaying = false },
                onTogglePlayPause = { viewModel.playbackController.togglePlayPause() },
                onSeekTo = { viewModel.playbackController.seekTo(it) },
                onSkipNext = {
                    skipDirection = 1
                    viewModel.playbackController.skipToNext()
                },
                onSkipPrevious = {
                    skipDirection = -1
                    viewModel.playbackController.skipToPrevious()
                },
                onToggleShuffle = { viewModel.playbackController.toggleShuffle() },
                onCycleRepeat = { viewModel.playbackController.cycleRepeatMode() },
                onToggleLike = { viewModel.toggleLike(it) },
                onOpenMenu = { track ->
                    selectedPlaylistContextId = null
                    selectedTrackForMenu = track
                },
                onOpenAudioEffects = { showAudioEffectsSheet = true },
                onToggleFollowArtist = {
                    val targetArtist = activeTrackArtist ?: matchedArtistProfile?.name
                    if (!targetArtist.isNullOrBlank()) {
                        viewModel.toggleFollowArtist(
                            targetArtist,
                            matchedArtistProfile?.imageUrl ?: playbackState.currentTrack?.artworkPath,
                        )
                    }
                },
                onOpenArtistDetail = { artistName ->
                    viewModel.loadArtistProfile(artistName)
                    artistSheetTarget = artistName
                },
                onJumpToQueueIndex = { viewModel.playbackController.jumpToQueueIndex(it) },
                onMoveQueueItem = { from, to -> viewModel.playbackController.moveQueueItem(from, to) },
                onRemoveQueueItem = { viewModel.playbackController.removeQueueItem(it) },
                onRefreshLyrics = { track -> viewModel.refreshLyrics(track) },
            )
        }

        FlowActionConfirmationBanner(
            message = activeFlowMessage,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    horizontal = 20.dp,
                    vertical = bottomContentPadding.calculateBottomPadding() + 18.dp,
                ),
        )
    }

    // Track 3-dot Options Sheet
    selectedTrackForMenu?.let { track ->
        val playlistIdCtx = selectedPlaylistContextId
        TrackOptionsBottomSheet(
            track = track,
            onDismiss = { selectedTrackForMenu = null },
            onToggleLike = { viewModel.toggleLike(track) },
            onAddToPlaylist = { trackToAddToPlaylist = track },
            onPlayNext = { viewModel.playNextInQueue(track) },
            onAddToQueue = { viewModel.addToQueue(track) },
            onGoToAlbum = {
                showNowPlaying = false
                navController.navigate(OffbeatRoute.AlbumDetail(track.album, track.artist))
            },
            onGoToArtist = {
                showNowPlaying = false
                navController.navigate(OffbeatRoute.ArtistDetail(track.artist))
            },
            onShowSongInfo = { trackForInfoDialog = track },
            extraRemoveFromPlaylist = if (playlistIdCtx != null) {
                { viewModel.removeTrackFromPlaylist(playlistIdCtx, track.id) }
            } else null,
        )
    }

    // Add to Playlist Sheet
    trackToAddToPlaylist?.let { track ->
        AddToPlaylistSheet(
            playlists = playlists,
            onDismiss = { trackToAddToPlaylist = null },
            onSelectPlaylist = { pl ->
                viewModel.addTrackToPlaylist(pl.playlist.id, pl.playlist.name, track)
            },
            onCreateNewPlaylist = {
                trackToAddToPlaylist = null
                showCreatePlaylistDialog = true
            },
        )
    }

    // Create Playlist Sheet (Custom Cover Photo / Gradient + Badge)
    if (showCreatePlaylistDialog) {
        PlaylistEditorSheet(
            titleText = "Create Playlist",
            initialName = "",
            initialCustomCoverPath = null,
            initialGradientId = null,
            initialBadge = null,
            fallbackTrackArtPath = null,
            confirmButtonLabel = "Create",
            onDismiss = { showCreatePlaylistDialog = false },
            onConfirm = { name, customCoverPath, coverGradientId, coverBadge ->
                viewModel.createPlaylistWithCover(name, customCoverPath, coverGradientId, coverBadge)
            },
        )
    }

    // Edit Playlist Cover & Name Sheet
    playlistToEdit?.let { pl ->
        PlaylistEditorSheet(
            titleText = "Edit Playlist",
            initialName = pl.playlist.name,
            initialCustomCoverPath = pl.playlist.customCoverPath,
            initialGradientId = pl.playlist.coverGradientId,
            initialBadge = pl.playlist.coverBadge,
            fallbackTrackArtPath = pl.coverArtworkPath,
            confirmButtonLabel = "Save",
            onDismiss = { playlistToEdit = null },
            onConfirm = { name, customCoverPath, coverGradientId, coverBadge ->
                viewModel.updatePlaylistAppearance(
                    playlistId = pl.playlist.id,
                    name = name,
                    customCoverPath = customCoverPath,
                    coverGradientId = coverGradientId,
                    coverBadge = coverBadge,
                )
            },
        )
    }

    // Song Info Dialog
    trackForInfoDialog?.let { track ->
        SongInfoDialog(
            track = track,
            onDismiss = { trackForInfoDialog = null },
        )
    }

    // Custom Glow & Lighting Sheet
    if (showGlowPickerSheet) {
        GlowPickerSheet(
            glowConfig = glowConfig,
            coverPrimaryColor = coverPaletteColors.primary,
            coverSecondaryColor = coverPaletteColors.secondary,
            onGlowConfigChanged = viewModel::updateGlowConfig,
            onDismiss = { showGlowPickerSheet = false },
        )
    }

    // Sound, 5-Band EQ, Bass Boost, Speed & Sleep Timer Sheet
    if (showAudioEffectsSheet) {
        AudioEffectsSheet(
            uiState = audioEffectsState,
            onConfigChanged = viewModel::updateAudioEffectsConfig,
            onSelectSleepMinutes = viewModel::startSleepTimerMinutes,
            onSelectSleepEndOfTrack = viewModel::startSleepTimerEndOfTrack,
            onCancelSleepTimer = viewModel::clearSleepTimer,
            onVisualizerPermissionGranted = viewModel::onVisualizerPermissionGranted,
            onDismiss = { showAudioEffectsSheet = false },
        )
    }

    // Artist Bio & Info Modal Sheet
    artistSheetTarget?.let { targetName ->
        val matched = activeArtistProfile?.takeIf { it.name.equals(targetName, ignoreCase = true) }
        val hasLocalDiscography = artists.any { it.name.equals(targetName, ignoreCase = true) }
        ArtistDetailModalSheet(
            artistName = targetName,
            profile = matched,
            isLoading = isLoadingArtistProfile,
            onToggleFollow = {
                viewModel.toggleFollowArtist(targetName, matched?.imageUrl)
            },
            onOpenArtistDiscography = if (hasLocalDiscography) {
                {
                    artistSheetTarget = null
                    showNowPlaying = false
                    navController.navigate(OffbeatRoute.ArtistDetail(targetName))
                }
            } else null,
            onDismiss = { artistSheetTarget = null },
        )
    }

    // Avatar Cropper Dialog
    pendingAvatarCropUri?.let { uri ->
        ImageCropperDialog(
            sourceUri = uri,
            cropShape = CropShape.CIRCLE,
            outputDirName = "avatars",
            title = "Crop Profile Photo",
            onDismiss = { pendingAvatarCropUri = null },
            onCroppedFileSaved = { path ->
                pendingAvatarCropUri = null
                viewModel.applyCroppedAvatar(path)
            },
        )
    }

    // Settings Bottom Sheet
    if (showSettingsSheet) {
        SettingsBottomSheet(
            totalTracks = allTracks.size,
            safFolders = safFolders,
            isScanning = isScanning,
            isDemoModeActive = isDemoModeActive,
            isLowEndMode = isLowEndMode,
            isSystemLowEnd = isSystemLowEnd,
            isStartupSoundEnabled = isStartupSoundEnabled,
            glowModeLabel = glowConfig.mode.label,
            sleepTimerLabel = audioEffectsState.sleepTimerLabel,
            onDismiss = { showSettingsSheet = false },
            onRescanClick = { viewModel.rescanLibrary(silent = false) },
            onPickFolderClick = {
                showSettingsSheet = false
                onPickMusicFolder()
            },
            onToggleDemoMode = { enabled -> viewModel.setDemoModeEnabled(enabled) },
            onToggleLowEndMode = { enabled -> viewModel.setLowEndModeEnabled(enabled) },
            onToggleStartupSound = { enabled -> viewModel.setStartupSoundEnabled(enabled) },
            onReplayStartupSound = { viewModel.replayStartupSound() },
            onOpenGlowSettings = { showGlowPickerSheet = true },
            onOpenAudioEffects = { showAudioEffectsSheet = true },
            onExportBackup = {
                val safeHandle = (activeProfile?.username ?: "guest").replace(Regex("[^a-zA-Z0-9_-]"), "_")
                backupExportLauncher.launch("offbeat_${safeHandle}_backup.json")
            },
            onImportBackup = {
                backupImportLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onOpenAboutClick = { navController.navigate(OffbeatRoute.About) },
        )
    }

    // Profile & Account Hub Sheet
    val profile = activeProfile
    if (showProfileSheet && profile != null) {
        ProfileAccountSheet(
            profile = profile,
            savedProfiles = savedProfiles,
            totalSongsCount = allTracks.size,
            playlistsCount = playlists.size,
            likedCount = likedTracks.size,
            isLowEndMode = isLowEndMode,
            isStartupSoundEnabled = isStartupSoundEnabled,
            glowModeLabel = glowConfig.mode.label,
            onDismiss = { showProfileSheet = false },
            onPickAvatar = {
                avatarPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onRemoveAvatar = { viewModel.removeProfileAvatar() },
            onUpdateProfileInfo = { name, bio -> viewModel.updateProfileInfo(name, bio) },
            onOpenWrapped = { navigateToTopTab(MainNavTab.WRAPPED) },
            onOpenAbout = { navController.navigate(OffbeatRoute.About) },
            onOpenGlowSettings = { showGlowPickerSheet = true },
            onExportBackup = {
                val safeHandle = profile.username.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                backupExportLauncher.launch("offbeat_${safeHandle}_backup.json")
            },
            onImportBackup = {
                backupImportLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onOpenSonicPassAuth = { viewModel.openSonicPassAuth() },
            onToggleLowEndMode = { enabled -> viewModel.setLowEndModeEnabled(enabled) },
            onToggleStartupSound = { enabled -> viewModel.setStartupSoundEnabled(enabled) },
            onReplayStartupSound = { viewModel.replayStartupSound() },
            onSwitchAccount = { target, pwd -> viewModel.switchAccount(target, pwd) },
            onLogoutToGuest = { resetGuestData -> viewModel.logoutToGuest(resetGuestData) },
        )
    }
}
