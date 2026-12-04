package com.example.data.repository

import android.content.Context
import com.example.data.db.FollowedArtistEntity
import com.example.data.db.ListenEventEntity
import com.example.data.db.OffbeatDao
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistTrackCrossRef
import com.example.data.db.TrackEntity
import com.example.data.demo.DemoCatalogProvider
import com.example.data.model.AlbumSummary
import com.example.data.model.ArtistProfileInfo
import com.example.data.model.ArtistSummary
import com.example.data.model.DailyMix
import com.example.data.model.GenreCategory
import com.example.data.model.LibraryAggregator
import com.example.data.model.PlaylistWithMeta
import com.example.data.preferences.AccountVaultSnapshot
import com.example.data.preferences.OffbeatPreferences
import com.example.data.preferences.VaultFollowedArtist
import com.example.data.preferences.VaultListenEvent
import com.example.data.preferences.VaultPlaylist
import com.example.data.preferences.VaultPreferences
import com.example.data.remote.OnlineMusicClient
import com.example.data.remote.OnlineSearchResult
import com.example.data.scanner.LocalAudioScanner
import com.example.data.scanner.LyricsLoader
import com.example.data.scanner.LyricsResult
import com.example.ui.theme.CategoryColors
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class OffbeatRepository(
    private val context: Context,
    private val dao: OffbeatDao,
    val preferences: OffbeatPreferences,
    val scanner: LocalAudioScanner,
    private val lyricsLoader: LyricsLoader,
) {
    val allTracks: Flow<List<TrackEntity>> = dao.observeAllTracks()
    val likedTracks: Flow<List<TrackEntity>> = dao.observeLikedTracks()
    val allListenEvents: Flow<List<ListenEventEntity>> = dao.observeAllListenEvents()
    val followedArtists: Flow<List<FollowedArtistEntity>> = dao.observeFollowedArtists()

    val playlistsWithMeta: Flow<List<PlaylistWithMeta>> = combine(
        dao.observeAllPlaylists(),
        dao.observeAllPlaylistTrackRefs(),
        dao.observeAllTracks(),
    ) { playlists, refs, tracks ->
        val tracksById = tracks.associateBy { it.id }
        val refsByPlaylist = refs.groupBy { it.playlistId }
        playlists.map { playlist ->
            val orderedTracks = refsByPlaylist[playlist.id]
                .orEmpty()
                .sortedBy { it.position }
                .mapNotNull { tracksById[it.trackId] }
            PlaylistWithMeta(playlist = playlist, tracks = orderedTracks)
        }
    }

    val albums: Flow<List<AlbumSummary>> = allTracks.map { tracks ->
        tracks.groupBy { Pair(it.album, it.artist) }
            .map { (key, albumTracks) ->
                val sorted = albumTracks.sortedWith(compareBy<TrackEntity> {
                    if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE
                }.thenBy { it.title.lowercase() })
                AlbumSummary(
                    name = key.first,
                    artist = key.second,
                    artworkPath = sorted.firstOrNull { !it.artworkPath.isNullOrBlank() }?.artworkPath,
                    tracks = sorted,
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    val artists: Flow<List<ArtistSummary>> = allTracks.map { tracks ->
        tracks.groupBy { it.artist }
            .map { (artistName, artistTracks) ->
                ArtistSummary(
                    name = artistName,
                    artworkPath = artistTracks.firstOrNull { !it.artworkPath.isNullOrBlank() }?.artworkPath,
                    tracks = artistTracks.sortedBy { it.title.lowercase() },
                    albumCount = artistTracks.map { it.album }.distinct().size,
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    val genres: Flow<List<GenreCategory>> = allTracks.map { tracks ->
        tracks.groupBy { it.genre.ifBlank { "Uncategorized" } }
            .entries
            .sortedByDescending { it.value.size }
            .mapIndexed { index, entry ->
                GenreCategory(
                    genre = entry.key,
                    tracks = entry.value.sortedBy { it.title.lowercase() },
                    color = CategoryColors[index % CategoryColors.size],
                    sampleArtworkPath = entry.value.firstOrNull { !it.artworkPath.isNullOrBlank() }?.artworkPath,
                )
            }
    }

    val dailyMixes: Flow<List<DailyMix>> = combine(allTracks, allListenEvents) { tracks, events ->
        LibraryAggregator.buildDailyMixes(tracks, events)
    }

    val smartMixes: Flow<List<DailyMix>> = combine(allTracks, allListenEvents) { tracks, events ->
        LibraryAggregator.buildSmartMixes(tracks, events)
    }

    fun observePlaylistTracks(playlistId: Long): Flow<List<TrackEntity>> =
        dao.observeTracksForPlaylist(playlistId)

    fun observePlaylist(playlistId: Long): Flow<PlaylistEntity?> =
        dao.observePlaylist(playlistId)

    suspend fun rescanLocalLibrary(): Int {
        val safUris = preferences.safFolderUris.first()
        val scanned = scanner.scanAllLocalAudio(safUris)
        dao.replaceScannedTracks(scanned)
        preferences.setLastScanTimestamp(System.currentTimeMillis())

        val demoPref = preferences.demoModeEnabled.first()
        if (scanned.isEmpty() && demoPref == null) {
            enableDemoMode()
        } else if (scanned.isNotEmpty() && demoPref == true && dao.countDemoTracks() == 0) {
            enableDemoMode()
        }
        return scanned.size
    }

    suspend fun ensureDemoSeededIfEmptyOnStartup() {
        val demoPref = preferences.demoModeEnabled.first()
        val localCount = dao.countLocalTracks()
        if (localCount == 0 && demoPref == null) {
            enableDemoMode()
        } else if (demoPref == true && dao.countDemoTracks() == 0) {
            enableDemoMode()
        }
    }

    suspend fun enableDemoMode(): Int {
        val demoTracks = DemoCatalogProvider.prepareDemoTracks(context)
        val existingById = dao.getAllTracksOnce().associateBy { it.id }
        val mergedDemo = demoTracks.map { fresh ->
            val old = existingById[fresh.id]
            if (old != null) fresh.copy(isLiked = old.isLiked, likedAt = old.likedAt) else fresh
        }
        dao.upsertTracks(mergedDemo)

        val existingDemoPlaylistIds = preferences.demoPlaylistIds.first()
        if (existingDemoPlaylistIds.isEmpty()) {
            val now = System.currentTimeMillis()
            val p1Id = dao.insertPlaylist(
                PlaylistEntity(name = "Late Night Synth", createdAt = now, updatedAt = now)
            )
            val p2Id = dao.insertPlaylist(
                PlaylistEntity(name = "Off-Grid Focus", createdAt = now - 5000L, updatedAt = now - 5000L)
            )
            listOf("demo_1", "demo_3", "demo_6").forEach { dao.addTrackToPlaylist(p1Id, it) }
            listOf("demo_2", "demo_4", "demo_5").forEach { dao.addTrackToPlaylist(p2Id, it) }
            preferences.setDemoPlaylistIds(setOf(p1Id, p2Id))
        }

        if (dao.countDemoListenEvents() == 0) {
            dao.insertListenEvents(DemoCatalogProvider.buildSampleListenEvents(mergedDemo))
        }

        preferences.setDemoModeEnabled(true)
        return mergedDemo.size
    }

    suspend fun disableDemoMode() {
        dao.deleteDemoTracks()
        dao.deleteDemoListenEvents()
        val demoPlIds = preferences.demoPlaylistIds.first()
        for (plId in demoPlIds) {
            dao.deletePlaylistAndRefs(plId)
        }
        preferences.setDemoPlaylistIds(emptySet())
        preferences.setDemoModeEnabled(false)
    }

    suspend fun toggleLike(trackId: String, onlineTrackCandidate: TrackEntity? = null) {
        var current = dao.getTrackById(trackId)
        if (current == null && onlineTrackCandidate != null && onlineTrackCandidate.id == trackId) {
            dao.upsertTrack(onlineTrackCandidate.copy(isLiked = true, likedAt = System.currentTimeMillis()))
            return
        }
        current ?: return
        val nextLiked = !current.isLiked
        dao.setTrackLiked(
            trackId = trackId,
            isLiked = nextLiked,
            likedAt = if (nextLiked) System.currentTimeMillis() else 0L,
        )
    }

    suspend fun ensureTrackPersisted(track: TrackEntity) {
        if (dao.getTrackById(track.id) == null) {
            dao.upsertTrack(track)
        }
    }

    suspend fun createPlaylist(
        name: String,
        customCoverPath: String? = null,
        coverGradientId: String? = null,
        coverBadge: String? = null,
    ): Long {
        val cleanName = name.trim().ifBlank { "My Playlist" }
        val now = System.currentTimeMillis()
        return dao.insertPlaylist(
            PlaylistEntity(
                name = cleanName,
                createdAt = now,
                updatedAt = now,
                customCoverPath = customCoverPath,
                coverGradientId = coverGradientId,
                coverBadge = coverBadge,
            )
        )
    }

    suspend fun renamePlaylist(playlistId: Long, newName: String) {
        val cleanName = newName.trim()
        if (cleanName.isNotEmpty()) {
            dao.renamePlaylist(playlistId, cleanName)
        }
    }

    suspend fun updatePlaylistAppearance(
        playlistId: Long,
        name: String,
        customCoverPath: String?,
        coverGradientId: String?,
        coverBadge: String?,
    ) {
        val cleanName = name.trim().ifBlank { return }
        dao.updatePlaylistAppearance(
            playlistId = playlistId,
            name = cleanName,
            customCoverPath = customCoverPath,
            coverGradientId = coverGradientId,
            coverBadge = coverBadge,
        )
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.deletePlaylistAndRefs(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, track: TrackEntity): Boolean {
        ensureTrackPersisted(track)
        return dao.addTrackToPlaylist(playlistId, track.id)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, trackId: String): Boolean {
        return dao.addTrackToPlaylist(playlistId, trackId)
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        dao.removeTrackFromPlaylist(playlistId, trackId)
    }

    suspend fun moveTrackInPlaylist(playlistId: Long, fromIndex: Int, toIndex: Int) {
        val refs = dao.getRefsForPlaylistOnce(playlistId).toMutableList()
        if (fromIndex !in refs.indices || toIndex !in refs.indices || fromIndex == toIndex) return
        val item = refs.removeAt(fromIndex)
        refs.add(toIndex, item)
        dao.updatePlaylistTrackOrder(playlistId, refs.map { it.trackId })
    }

    suspend fun recordListenEvent(
        track: TrackEntity,
        secondsListened: Int,
        isQualifiedPlay: Boolean,
    ) {
        if (secondsListened <= 0) return
        dao.insertListenEvent(
            ListenEventEntity(
                songId = track.id,
                title = track.title,
                artist = track.artist,
                album = track.album,
                genre = track.genre,
                secondsListened = secondsListened,
                isQualifiedPlay = isQualifiedPlay,
                dateTimestamp = System.currentTimeMillis(),
            )
        )
    }

    suspend fun loadLyrics(track: TrackEntity, forceRefresh: Boolean = false): LyricsResult {
        val safUris = preferences.safFolderUris.first()
        return lyricsLoader.loadLyrics(track, safUris, forceRefreshNetwork = forceRefresh)
    }

    suspend fun searchOnlineTracks(query: String): OnlineSearchResult =
        OnlineMusicClient.searchOnlineTracks(query)

    suspend fun saveRemoteTrackOffline(track: TrackEntity): TrackEntity? {
        val cached = OnlineMusicClient.downloadAndCacheTrack(context, track) ?: return null
        dao.upsertTrack(cached)
        return cached
    }

    suspend fun fetchArtistProfile(artistName: String): ArtistProfileInfo {
        val localTracks = dao.getAllTracksOnce()
        val followed = dao.getFollowedArtistsOnce().any { it.artistName.equals(artistName, ignoreCase = true) }
        return OnlineMusicClient.fetchArtistProfile(context, artistName, localTracks, followed)
    }

    suspend fun toggleFollowArtist(artistName: String, imageUrl: String?): Boolean {
        val existing = dao.getFollowedArtistsOnce().firstOrNull { it.artistName.equals(artistName, ignoreCase = true) }
        return if (existing != null) {
            dao.unfollowArtist(existing.artistName)
            false
        } else {
            dao.upsertFollowedArtist(
                FollowedArtistEntity(
                    artistName = artistName,
                    imageUrl = imageUrl,
                    followedAt = System.currentTimeMillis(),
                )
            )
            true
        }
    }

    suspend fun exportCurrentVault(): AccountVaultSnapshot {
        val tracks = dao.getAllTracksOnce()
        val likedMap = tracks
            .filter { it.isLiked }
            .associate { it.id to it.likedAt }

        val playlists = dao.getAllPlaylistsOnce()
        val allRefs = dao.getAllPlaylistTrackRefsOnce().groupBy { it.playlistId }
        val demoPlaylistIds = preferences.demoPlaylistIds.first()
        val vaultPlaylists = playlists.map { pl ->
            val trackIds = allRefs[pl.id]
                .orEmpty()
                .sortedBy { it.position }
                .map { it.trackId }
            VaultPlaylist(
                name = pl.name,
                createdAt = pl.createdAt,
                updatedAt = pl.updatedAt,
                trackIds = trackIds,
                isDemoPlaylist = pl.id in demoPlaylistIds,
                customCoverPath = pl.customCoverPath,
                coverGradientId = pl.coverGradientId,
                coverBadge = pl.coverBadge,
            )
        }

        val events = dao.getAllListenEventsOnce().map { ev ->
            VaultListenEvent(
                songId = ev.songId,
                title = ev.title,
                artist = ev.artist,
                album = ev.album,
                genre = ev.genre,
                secondsListened = ev.secondsListened,
                isQualifiedPlay = ev.isQualifiedPlay,
                dateTimestamp = ev.dateTimestamp,
            )
        }

        val followed = dao.getFollowedArtistsOnce().map { fa ->
            VaultFollowedArtist(
                artistName = fa.artistName,
                imageUrl = fa.imageUrl,
                followedAt = fa.followedAt,
            )
        }

        val vaultPrefs = VaultPreferences(
            demoModeEnabled = preferences.demoModeEnabled.first(),
            lowEndModeOverride = preferences.lowEndModeOverride.first(),
            startupSoundEnabled = preferences.startupSoundEnabled.first(),
            glowConfig = preferences.glowConfig.first(),
            audioEffectsConfig = preferences.audioEffectsConfig.first(),
        )

        return AccountVaultSnapshot(
            likedTrackTimestamps = likedMap,
            playlists = vaultPlaylists,
            listenEvents = events,
            followedArtists = followed,
            preferences = vaultPrefs,
        )
    }

    suspend fun applyVaultSnapshot(snapshot: AccountVaultSnapshot) {
        dao.clearUserWorkspaceData()

        preferences.setDemoModeEnabled(snapshot.preferences.demoModeEnabled)
        preferences.setLowEndModeOverride(snapshot.preferences.lowEndModeOverride)
        preferences.setStartupSoundEnabled(snapshot.preferences.startupSoundEnabled)
        preferences.setGlowConfig(snapshot.preferences.glowConfig)
        preferences.setAudioEffectsConfig(snapshot.preferences.audioEffectsConfig)

        val hasDemoRefs = snapshot.playlists.any { it.isDemoPlaylist || it.trackIds.any(DemoCatalogProvider::isDemoTrackId) } ||
            snapshot.likedTrackTimestamps.keys.any(DemoCatalogProvider::isDemoTrackId)
        val localCount = dao.countLocalTracks()
        if (snapshot.preferences.demoModeEnabled == true ||
            hasDemoRefs ||
            (localCount == 0 && snapshot.preferences.demoModeEnabled == null)
        ) {
            val demoTracks = DemoCatalogProvider.prepareDemoTracks(context)
            dao.upsertTracks(demoTracks)
        } else if (snapshot.preferences.demoModeEnabled == false) {
            dao.deleteDemoTracks()
        }

        snapshot.likedTrackTimestamps.forEach { (trackId, likedAt) ->
            dao.setTrackLiked(trackId = trackId, isLiked = true, likedAt = likedAt)
        }

        val restoredDemoPlaylistIds = mutableSetOf<Long>()
        for (pl in snapshot.playlists) {
            val newId = dao.insertPlaylist(
                PlaylistEntity(
                    name = pl.name,
                    createdAt = pl.createdAt,
                    updatedAt = pl.updatedAt,
                    customCoverPath = pl.customCoverPath,
                    coverGradientId = pl.coverGradientId,
                    coverBadge = pl.coverBadge,
                )
            )
            if (pl.isDemoPlaylist) {
                restoredDemoPlaylistIds.add(newId)
            }
            val refs = pl.trackIds.mapIndexed { idx, trackId ->
                PlaylistTrackCrossRef(
                    playlistId = newId,
                    trackId = trackId,
                    position = idx,
                    addedAt = pl.updatedAt,
                )
            }
            if (refs.isNotEmpty()) {
                dao.insertPlaylistTrackRefs(refs)
            }
        }
        preferences.setDemoPlaylistIds(restoredDemoPlaylistIds)

        snapshot.followedArtists.forEach { fa ->
            dao.upsertFollowedArtist(
                FollowedArtistEntity(
                    artistName = fa.artistName,
                    imageUrl = fa.imageUrl,
                    followedAt = fa.followedAt,
                )
            )
        }

        if (snapshot.listenEvents.isNotEmpty()) {
            dao.insertListenEvents(
                snapshot.listenEvents.map { ev ->
                    ListenEventEntity(
                        songId = ev.songId,
                        title = ev.title,
                        artist = ev.artist,
                        album = ev.album,
                        genre = ev.genre,
                        secondsListened = ev.secondsListened,
                        isQualifiedPlay = ev.isQualifiedPlay,
                        dateTimestamp = ev.dateTimestamp,
                    )
                }
            )
        }

        ensureDemoSeededIfEmptyOnStartup()
    }

    suspend fun resetToCleanGuestWorkspace() {
        dao.clearUserWorkspaceData()
        preferences.setDemoPlaylistIds(emptySet())
        preferences.setDemoModeEnabled(null)
        ensureDemoSeededIfEmptyOnStartup()
    }

    suspend fun addSafFolder(uriString: String) {
        preferences.addSafFolderUri(uriString)
    }

    suspend fun removeSafFolder(uriString: String) {
        preferences.removeSafFolderUri(uriString)
    }

    suspend fun completeOnboarding() {
        preferences.setOnboardingCompleted(true)
    }
}
