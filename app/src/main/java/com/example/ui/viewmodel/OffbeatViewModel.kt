package com.example.ui.viewmodel

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.OffBeatApplication
import com.example.data.db.TrackEntity
import com.example.data.demo.DemoCatalogProvider
import com.example.data.model.AlbumSummary
import com.example.data.model.ArtistSummary
import com.example.data.model.DailyMix
import com.example.data.model.GenreCategory
import com.example.data.model.LibraryAggregator
import com.example.data.model.PlaylistWithMeta
import com.example.data.model.QuickAccessItem
import com.example.data.model.WrappedCalculator
import com.example.data.model.WrappedStats
import com.example.data.model.WrappedTimeRange
import com.example.data.preferences.AccountDataVault
import com.example.data.preferences.AccountVaultSnapshot
import com.example.data.preferences.AuthResult
import com.example.data.preferences.LocalAccountManager
import com.example.data.preferences.UserProfile
import com.example.data.scanner.LyricsResult
import com.example.service.PlaybackController
import com.example.service.PlaybackUiState
import com.example.service.StartupSoundPlayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SearchFilter(val label: String) {
    ALL("All"),
    SONGS("Songs"),
    ARTISTS("Artists"),
    ALBUMS("Albums"),
    PLAYLISTS("Playlists"),
}

enum class LibraryFilter(val label: String) {
    PLAYLISTS("Playlists"),
    ARTISTS("Artists"),
    ALBUMS("Albums"),
    DOWNLOADED_SONGS("Downloaded Songs"),
}

sealed interface LyricsUiState {
    data object Idle : LyricsUiState
    data object Loading : LyricsUiState
    data class Loaded(val result: LyricsResult) : LyricsUiState
}

class OffbeatViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as OffBeatApplication
    private val repository = app.repository
    private val accountManager = app.accountManager
    private val accountVault = AccountDataVault(app)
    val playbackController = PlaybackController(application, repository)

    private var replayAudioTrack: android.media.AudioTrack? = null

    val allTracks: StateFlow<List<TrackEntity>> = repository.allTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isDemoCatalogActive: StateFlow<Boolean> = allTracks
        .map { tracks -> tracks.any { DemoCatalogProvider.isDemoTrackId(it.id) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val hasLocalTracks: StateFlow<Boolean> = allTracks
        .map { tracks -> tracks.any { !DemoCatalogProvider.isDemoTrackId(it.id) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val likedTracks: StateFlow<List<TrackEntity>> = repository.likedTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<PlaylistWithMeta>> = repository.playlistsWithMeta
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albums: StateFlow<List<AlbumSummary>> = repository.albums
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artists: StateFlow<List<ArtistSummary>> = repository.artists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val genres: StateFlow<List<GenreCategory>> = repository.genres
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyMixes: StateFlow<List<DailyMix>> = repository.dailyMixes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val safFolderUris: StateFlow<Set<String>> = repository.preferences.safFolderUris
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val onboardingCompleted: StateFlow<Boolean?> = repository.preferences.onboardingCompleted
        .map<Boolean, Boolean?> { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val permissionPromptedOnce: StateFlow<Boolean> = repository.preferences.permissionPromptedOnce
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val demoModeEnabled: StateFlow<Boolean?> = repository.preferences.demoModeEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val lowEndModeOverride: StateFlow<Boolean?> = repository.preferences.lowEndModeOverride
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val startupSoundEnabled: StateFlow<Boolean> = repository.preferences.startupSoundEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    /** Distinct initial marker so UI waits until DataStore emits the saved session before deciding Auth vs Home. */
    private val _authInitialized = MutableStateFlow(false)
    val authInitialized: StateFlow<Boolean> = _authInitialized.asStateFlow()

    val activeProfile: StateFlow<UserProfile?> = accountManager.activeProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val savedProfiles: StateFlow<List<UserProfile>> = accountManager.savedProfiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _showSonicPassAuth = MutableStateFlow(false)
    val showSonicPassAuth: StateFlow<Boolean> = _showSonicPassAuth.asStateFlow()

    private val _systemLowEndDevice = MutableStateFlow(detectSystemLowEnd())
    val isSystemLowEndDevice: StateFlow<Boolean> = _systemLowEndDevice.asStateFlow()

    val isLowEndPerformanceMode: StateFlow<Boolean> = combine(
        lowEndModeOverride,
        _systemLowEndDevice,
    ) { override, systemLow ->
        override ?: systemLow
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), detectSystemLowEnd())

    val quickAccessItems: StateFlow<List<QuickAccessItem>> = combine(
        likedTracks,
        albums,
        playlists,
        repository.allListenEvents,
    ) { liked, albumList, playlistList, events ->
        LibraryAggregator.buildQuickAccess(
            likedCount = liked.size,
            albums = albumList,
            playlists = playlistList,
            events = events,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyPlayedAlbums: StateFlow<List<AlbumSummary>> = combine(
        albums,
        repository.allListenEvents,
    ) { albumList, events ->
        if (events.isEmpty()) {
            albumList.sortedByDescending { al -> al.tracks.maxOfOrNull { it.dateAddedSec } ?: 0L }.take(10)
        } else {
            val recentAlbumNames = events.map { it.album }.distinct()
            val byName = albumList.associateBy { it.name }
            val recent = recentAlbumNames.mapNotNull { byName[it] }
            val remaining = albumList.filter { it !in recent }
            (recent + remaining).take(10)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playbackState: StateFlow<PlaybackUiState> = playbackController.uiState

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchFilter = MutableStateFlow(SearchFilter.ALL)
    val searchFilter: StateFlow<SearchFilter> = _searchFilter.asStateFlow()

    private val _libraryFilter = MutableStateFlow(LibraryFilter.PLAYLISTS)
    val libraryFilter: StateFlow<LibraryFilter> = _libraryFilter.asStateFlow()

    private val _wrappedTimeRange = MutableStateFlow(WrappedTimeRange.ALL_TIME)
    val wrappedTimeRange: StateFlow<WrappedTimeRange> = _wrappedTimeRange.asStateFlow()

    val wrappedStats: StateFlow<WrappedStats> = combine(
        repository.allListenEvents,
        allTracks,
        _wrappedTimeRange,
    ) { events, tracks, range ->
        WrappedCalculator.compute(
            events = events,
            tracksById = tracks.associateBy { it.id },
            range = range,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        WrappedCalculator.compute(emptyList(), emptyMap(), WrappedTimeRange.ALL_TIME),
    )

    private val _lyricsState = MutableStateFlow<LyricsUiState>(LyricsUiState.Idle)
    val lyricsState: StateFlow<LyricsUiState> = _lyricsState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        playbackController.connect()

        // Keep PlaybackController's catalog updated when likes/tracks change
        viewModelScope.launch {
            allTracks.collect { tracks ->
                playbackController.updateCatalog(tracks)
            }
        }

        // Auto-load lyrics when current track changes
        viewModelScope.launch {
            playbackState
                .map { it.currentTrack }
                .distinctUntilChanged { old, new -> old?.id == new?.id }
                .collect { track ->
                    if (track == null) {
                        _lyricsState.value = LyricsUiState.Idle
                    } else {
                        _lyricsState.value = LyricsUiState.Loading
                        val result = repository.loadLyrics(track)
                        _lyricsState.value = LyricsUiState.Loaded(result)
                    }
                }
        }

        // Ensure an active profile exists (starts directly in Guest mode so launch never blocks on login)
        viewModelScope.launch {
            accountManager.ensureActiveSessionOrGuest()
            _authInitialized.value = true
        }

        // Startup: scan if permissions or SAF folders exist, otherwise seed Demo Mode if empty
        viewModelScope.launch {
            val folders = repository.preferences.safFolderUris.first()
            if (repository.scanner.hasMediaPermission() || folders.isNotEmpty()) {
                rescanLibrary(silent = true)
            } else {
                repository.ensureDemoSeededIfEmptyOnStartup()
            }
        }
    }

    override fun onCleared() {
        StartupSoundPlayer.releaseQuietly(replayAudioTrack)
        replayAudioTrack = null
        playbackController.release()
        super.onCleared()
    }

    suspend fun isStartupSoundEnabledSuspend(): Boolean {
        return runCatching { repository.preferences.startupSoundEnabled.first() }.getOrDefault(true)
    }

    fun setStartupSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setStartupSoundEnabled(enabled)
            _messages.tryEmit(if (enabled) "Startup sound enabled" else "Startup sound muted")
        }
    }

    fun replayStartupSound() {
        viewModelScope.launch {
            if (!StartupSoundPlayer.isDeviceAudible(app)) {
                _messages.tryEmit("Device is on silent or vibrate")
                return@launch
            }
            StartupSoundPlayer.releaseQuietly(replayAudioTrack)
            val track = StartupSoundPlayer.playStartupChime(app)
            replayAudioTrack = track
            if (track != null) {
                delay(2800L)
                if (replayAudioTrack === track) {
                    StartupSoundPlayer.releaseQuietly(track)
                    replayAudioTrack = null
                }
            }
        }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun openSonicPassAuth() {
        _authError.value = null
        _showSonicPassAuth.value = true
    }

    fun closeSonicPassAuth() {
        _authError.value = null
        _showSonicPassAuth.value = false
    }

    fun createSonicPass(
        displayName: String,
        handle: String,
        password: String,
        pendingAvatarUri: Uri?,
        transferGuestData: Boolean,
    ) {
        viewModelScope.launch {
            _authError.value = null
            val outgoing = accountManager.activeProfile.first()
            val outgoingVault = repository.exportCurrentVault()
            if (outgoing != null) {
                accountVault.saveVault(outgoing.id, outgoingVault)
            }
            val shouldTransfer = outgoing?.isGuest == true && transferGuestData
            val carryAvatar = if (shouldTransfer) outgoing?.avatarPath else null

            when (
                val res = accountManager.registerAccount(
                    displayName = displayName,
                    usernameOrEmail = handle,
                    password = password,
                    pendingAvatarUri = pendingAvatarUri,
                    carryGuestAvatarPath = carryAvatar,
                )
            ) {
                is AuthResult.Success -> {
                    val targetSnapshot = if (shouldTransfer) {
                        AccountDataVault.mergeGuestIntoTarget(outgoingVault, AccountVaultSnapshot())
                    } else {
                        AccountVaultSnapshot()
                    }
                    accountVault.saveVault(res.profile.id, targetSnapshot)
                    repository.applyVaultSnapshot(targetSnapshot)
                    _showSonicPassAuth.value = false
                    _messages.tryEmit(
                        if (shouldTransfer) {
                            "Sonic Pass ready — Guest data transferred!"
                        } else {
                            "Welcome to Sonic Pass, ${res.profile.displayName}!"
                        }
                    )
                }
                is AuthResult.Error -> {
                    _authError.value = res.message
                }
            }
        }
    }

    fun signInSonicPass(
        handle: String,
        password: String,
        transferGuestData: Boolean,
    ) {
        viewModelScope.launch {
            _authError.value = null
            val outgoing = accountManager.activeProfile.first()
            val outgoingVault = repository.exportCurrentVault()
            if (outgoing != null) {
                accountVault.saveVault(outgoing.id, outgoingVault)
            }
            val shouldTransfer = outgoing?.isGuest == true && transferGuestData
            val carryAvatar = if (shouldTransfer) outgoing?.avatarPath else null

            when (
                val res = accountManager.signIn(
                    usernameOrEmail = handle,
                    password = password,
                    carryGuestAvatarPath = carryAvatar,
                )
            ) {
                is AuthResult.Success -> {
                    val targetSaved = accountVault.loadVault(res.profile.id) ?: AccountVaultSnapshot()
                    val finalSnapshot = if (shouldTransfer && outgoing?.id != res.profile.id) {
                        AccountDataVault.mergeGuestIntoTarget(outgoingVault, targetSaved)
                    } else {
                        targetSaved
                    }
                    accountVault.saveVault(res.profile.id, finalSnapshot)
                    repository.applyVaultSnapshot(finalSnapshot)
                    _showSonicPassAuth.value = false
                    _messages.tryEmit(
                        if (shouldTransfer) {
                            "Signed in to Sonic Pass • @${res.profile.username} (Guest data transferred)"
                        } else {
                            "Signed in as ${res.profile.displayName}"
                        }
                    )
                }
                is AuthResult.Error -> {
                    _authError.value = res.message
                }
            }
        }
    }

    fun switchAccount(targetProfile: UserProfile, password: String?) {
        viewModelScope.launch {
            val outgoing = accountManager.activeProfile.first()
            val outgoingVault = repository.exportCurrentVault()
            if (outgoing != null) {
                accountVault.saveVault(outgoing.id, outgoingVault)
            }

            when (val res = accountManager.switchToAccount(targetProfile.id, password)) {
                is AuthResult.Success -> {
                    if (outgoing?.id != res.profile.id) {
                        val targetSnapshot = accountVault.loadVault(res.profile.id) ?: AccountVaultSnapshot()
                        repository.applyVaultSnapshot(targetSnapshot)
                    }
                    _messages.tryEmit("Switched to ${res.profile.displayName}")
                }
                is AuthResult.Error -> {
                    _messages.tryEmit(res.message)
                }
            }
        }
    }

    fun logoutToGuest(resetGuestData: Boolean = false) {
        viewModelScope.launch {
            _authError.value = null
            val outgoing = accountManager.activeProfile.first()
            if (outgoing != null && !outgoing.isGuest) {
                accountVault.saveVault(outgoing.id, repository.exportCurrentVault())
            }
            accountManager.logoutToGuest(resetGuestProfile = resetGuestData)
            if (resetGuestData) {
                accountVault.deleteVault(LocalAccountManager.GUEST_ID)
                repository.resetToCleanGuestWorkspace()
            } else {
                val guestVault = accountVault.loadVault(LocalAccountManager.GUEST_ID) ?: AccountVaultSnapshot()
                repository.applyVaultSnapshot(guestVault)
            }
            _messages.tryEmit("Signed out — listening in Guest Mode")
        }
    }

    fun updateProfileInfo(displayName: String, bio: String) {
        viewModelScope.launch {
            when (val res = accountManager.updateActiveProfileInfo(displayName, bio)) {
                is AuthResult.Success -> _messages.tryEmit("Profile updated")
                is AuthResult.Error -> _messages.tryEmit(res.message)
            }
        }
    }

    fun updateProfileAvatar(uri: Uri) {
        viewModelScope.launch {
            val path = accountManager.updateActiveAvatar(uri)
            if (path != null) {
                _messages.tryEmit("Profile picture updated")
            } else {
                _messages.tryEmit("Couldn't load selected image")
            }
        }
    }

    fun removeProfileAvatar() {
        viewModelScope.launch {
            accountManager.removeActiveAvatar()
            _messages.tryEmit("Profile picture removed")
        }
    }

    private fun detectSystemLowEnd(): Boolean {
        val am = app.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val pm = app.getSystemService(Context.POWER_SERVICE) as? PowerManager
        return (am?.isLowRamDevice == true) || (pm?.isPowerSaveMode == true)
    }

    fun refreshSystemPowerState() {
        _systemLowEndDevice.value = detectSystemLowEnd()
    }

    fun hasMediaPermission(): Boolean = repository.scanner.hasMediaPermission()

    fun markPermissionPrompted() {
        viewModelScope.launch {
            repository.preferences.setPermissionPromptedOnce(true)
        }
    }

    fun completeOnboardingAndScan() {
        viewModelScope.launch {
            repository.completeOnboarding()
            rescanLibrary(silent = false)
        }
    }

    fun addSafFolderAndScan(treeUri: Uri) {
        viewModelScope.launch {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                app.contentResolver.takePersistableUriPermission(treeUri, flags)
            }
            repository.addSafFolder(treeUri.toString())
            repository.completeOnboarding()
            rescanLibrary(silent = false)
        }
    }

    fun removeSafFolder(uriString: String) {
        viewModelScope.launch {
            repository.removeSafFolder(uriString)
            rescanLibrary(silent = true)
        }
    }

    fun rescanLibrary(silent: Boolean = false) {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            val count = runCatching { repository.rescanLocalLibrary() }.getOrDefault(0)
            _isScanning.value = false
            if (!silent) {
                _messages.tryEmit("Scanned $count local audio ${if (count == 1) "file" else "files"}")
            }
        }
    }

    fun setDemoModeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) {
                val count = repository.enableDemoMode()
                _messages.tryEmit("Demo Mode active — $count sample tracks ready")
            } else {
                repository.disableDemoMode()
                _messages.tryEmit("Demo Mode turned off")
            }
        }
    }

    fun setLowEndModeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setLowEndModeOverride(enabled)
            _messages.tryEmit(
                if (enabled) "Low-End Performance Mode enabled" else "Full visual effects enabled"
            )
        }
    }

    fun refreshLyrics(track: TrackEntity) {
        viewModelScope.launch {
            _lyricsState.value = LyricsUiState.Loading
            val result = repository.loadLyrics(track, forceRefresh = true)
            _lyricsState.value = LyricsUiState.Loaded(result)
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSearchFilter(filter: SearchFilter) {
        _searchFilter.value = filter
    }

    fun setLibraryFilter(filter: LibraryFilter) {
        _libraryFilter.value = filter
    }

    fun setWrappedTimeRange(range: WrappedTimeRange) {
        _wrappedTimeRange.value = range
    }

    fun toggleLike(track: TrackEntity) {
        viewModelScope.launch {
            repository.toggleLike(track.id)
            val msg = if (track.isLiked) "Removed from Liked Songs" else "Added to Liked Songs"
            _messages.tryEmit(msg)
        }
    }

    fun playTracks(
        tracks: List<TrackEntity>,
        startIndex: Int = 0,
        sourceLabel: String = "Local Library",
        shuffle: Boolean = false,
    ) {
        playbackController.playTracks(tracks, startIndex, sourceLabel, shuffle)
    }

    fun playNextInQueue(track: TrackEntity) {
        playbackController.playNextInQueue(track)
        _messages.tryEmit("Playing next: ${track.title}")
    }

    fun addToQueue(track: TrackEntity) {
        playbackController.addToQueue(track)
        _messages.tryEmit("Added to queue")
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch {
            val id = repository.createPlaylist(name)
            if (id > 0) _messages.tryEmit("Created playlist \"$name\"")
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        viewModelScope.launch {
            repository.renamePlaylist(playlistId, newName)
            _messages.tryEmit("Renamed playlist")
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            _messages.tryEmit("Playlist deleted")
        }
    }

    fun addTrackToPlaylist(playlistId: Long, playlistName: String, track: TrackEntity) {
        viewModelScope.launch {
            val added = repository.addTrackToPlaylist(playlistId, track.id)
            _messages.tryEmit(
                if (added) "Added to $playlistName" else "Already in $playlistName"
            )
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
            _messages.tryEmit("Removed from playlist")
        }
    }

    fun moveTrackInPlaylist(playlistId: Long, fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            repository.moveTrackInPlaylist(playlistId, fromIndex, toIndex)
        }
    }

    fun showMessage(message: String) {
        _messages.tryEmit(message)
    }
}
