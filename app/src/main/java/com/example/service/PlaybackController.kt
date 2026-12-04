package com.example.service

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.db.TrackEntity
import com.example.data.repository.OffbeatRepository
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

enum class RepeatMode {
    OFF, ALL, ONE
}

data class PlaybackUiState(
    val currentTrack: TrackEntity? = null,
    val sourceLabel: String = "Local Library",
    val queue: List<TrackEntity> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
)

class PlaybackController(
    private val context: Context,
    private val repository: OffbeatRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(PlaybackUiState())
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null

    private var activeQueueTracks: MutableList<TrackEntity> = mutableListOf()
    private var trackLookupById: MutableMap<String, TrackEntity> = mutableMapOf()

    // Listen tracking state
    private var trackedSongId: String? = null
    private var trackedSongEntity: TrackEntity? = null
    private var sessionAccumulatedSeconds: Int = 0
    private var sessionUnflushedSeconds: Int = 0
    private var sessionQualifiedPlayRecorded: Boolean = false
    private var subSecondAccumulatorMs: Long = 0L
    private var lastTickRealtimeMs: Long = 0L

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (!isPlaying) {
                flushListenProgress()
            } else {
                lastTickRealtimeMs = System.currentTimeMillis()
            }
            syncFromPlayer()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            flushListenProgress()
            resetSessionTrackingForNewTrack(resolveCurrentTrack())
            syncFromPlayer()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                flushListenProgress()
            }
            syncFromPlayer()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            syncFromPlayer()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            syncFromPlayer()
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(context, ComponentName(context, OffbeatPlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(playerListener)
                    syncFromPlayer()
                    startProgressLoop()
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    fun release() {
        flushListenProgress()
        progressJob?.cancel()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }

    fun updateCatalog(tracks: List<TrackEntity>) {
        trackLookupById = tracks.associateBy { it.id }.toMutableMap()
        val currentId = _uiState.value.currentTrack?.id
        if (currentId != null) {
            val updated = trackLookupById[currentId]
            if (updated != null && updated != _uiState.value.currentTrack) {
                _uiState.update { it.copy(currentTrack = updated) }
            }
        }
    }

    fun playTracks(
        tracks: List<TrackEntity>,
        startIndex: Int = 0,
        sourceLabel: String = "Local Library",
        shuffle: Boolean = false,
    ) {
        if (tracks.isEmpty()) return
        val controller = mediaController ?: run {
            connect()
            return
        }

        flushListenProgress()
        tracks.forEach { trackLookupById[it.id] = it }

        val targetIndex = if (shuffle) tracks.indices.random() else startIndex.coerceIn(0, tracks.lastIndex)
        activeQueueTracks = tracks.toMutableList()

        val mediaItems = activeQueueTracks.map { it.toMediaItem() }
        controller.setMediaItems(mediaItems, targetIndex, 0L)
        controller.shuffleModeEnabled = shuffle
        controller.prepare()
        controller.play()

        _uiState.update { state ->
            state.copy(
                sourceLabel = sourceLabel,
                queue = activeQueueTracks.toList(),
                currentIndex = targetIndex,
                currentTrack = activeQueueTracks.getOrNull(targetIndex),
                shuffleEnabled = shuffle,
            )
        }
        resetSessionTrackingForNewTrack(activeQueueTracks.getOrNull(targetIndex))
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_IDLE && controller.mediaItemCount > 0) {
                controller.prepare()
            }
            controller.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        controller.seekTo(positionMs.coerceAtLeast(0L))
        _uiState.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun skipToNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        } else if (controller.mediaItemCount > 0) {
            controller.seekTo(0, 0L)
        }
    }

    fun skipToPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 3500L) {
            controller.seekTo(0L)
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
        } else {
            controller.seekTo(0L)
        }
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
        syncFromPlayer()
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        val next = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        controller.repeatMode = next
        syncFromPlayer()
    }

    fun playNextInQueue(track: TrackEntity) {
        val controller = mediaController ?: return
        trackLookupById[track.id] = track
        if (controller.mediaItemCount == 0) {
            playTracks(listOf(track), 0, sourceLabel = "Up Next")
            return
        }
        val insertIndex = (controller.currentMediaItemIndex + 1).coerceAtMost(activeQueueTracks.size)
        activeQueueTracks.add(insertIndex, track)
        controller.addMediaItem(insertIndex, track.toMediaItem())
        _uiState.update { it.copy(queue = activeQueueTracks.toList()) }
    }

    fun addToQueue(track: TrackEntity) {
        val controller = mediaController ?: return
        trackLookupById[track.id] = track
        if (controller.mediaItemCount == 0) {
            playTracks(listOf(track), 0, sourceLabel = "Queue")
            return
        }
        activeQueueTracks.add(track)
        controller.addMediaItem(track.toMediaItem())
        _uiState.update { it.copy(queue = activeQueueTracks.toList()) }
    }

    fun jumpToQueueIndex(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount) {
            controller.seekTo(index, 0L)
            controller.play()
        }
    }

    fun removeQueueItem(index: Int) {
        val controller = mediaController ?: return
        if (index !in activeQueueTracks.indices || index == controller.currentMediaItemIndex) return
        activeQueueTracks.removeAt(index)
        controller.removeMediaItem(index)
        _uiState.update {
            it.copy(
                queue = activeQueueTracks.toList(),
                currentIndex = controller.currentMediaItemIndex,
            )
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val controller = mediaController ?: return
        if (fromIndex !in activeQueueTracks.indices || toIndex !in activeQueueTracks.indices || fromIndex == toIndex) return
        val item = activeQueueTracks.removeAt(fromIndex)
        activeQueueTracks.add(toIndex, item)
        controller.moveMediaItem(fromIndex, toIndex)
        _uiState.update {
            it.copy(
                queue = activeQueueTracks.toList(),
                currentIndex = controller.currentMediaItemIndex,
            )
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            lastTickRealtimeMs = System.currentTimeMillis()
            while (true) {
                val isCurrentlyPlaying = mediaController?.isPlaying == true
                delay(if (isCurrentlyPlaying) 250L else 650L)
                val controller = mediaController
                val now = System.currentTimeMillis()
                val elapsed = (now - lastTickRealtimeMs).coerceIn(0L, 2000L)
                lastTickRealtimeMs = now

                if (controller != null) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.takeIf { it > 0 }
                        ?: _uiState.value.currentTrack?.durationMs
                        ?: 0L
                    val playing = controller.isPlaying
                    val prev = _uiState.value

                    if (prev.positionMs != pos || prev.durationMs != dur || prev.isPlaying != playing) {
                        _uiState.update { state ->
                            state.copy(
                                positionMs = pos,
                                durationMs = dur,
                                isPlaying = playing,
                            )
                        }
                    }

                    if (playing) {
                        accumulateListenTime(elapsed)
                    }
                }
            }
        }
    }

    private fun accumulateListenTime(elapsedMs: Long) {
        val track = trackedSongEntity ?: resolveCurrentTrack() ?: return
        if (trackedSongId != track.id) {
            resetSessionTrackingForNewTrack(track)
        }

        subSecondAccumulatorMs += elapsedMs
        if (subSecondAccumulatorMs >= 1000L) {
            val wholeSeconds = (subSecondAccumulatorMs / 1000L).toInt()
            subSecondAccumulatorMs %= 1000L
            sessionAccumulatedSeconds += wholeSeconds
            sessionUnflushedSeconds += wholeSeconds

            val durationSec = (track.durationMs / 1000L).toInt().coerceAtLeast(10)
            val qualificationThresholdSec = minOf(30, maxOf(5, (durationSec * 0.5).toInt()))

            if (!sessionQualifiedPlayRecorded && sessionAccumulatedSeconds >= qualificationThresholdSec) {
                sessionQualifiedPlayRecorded = true
                val toFlush = sessionUnflushedSeconds
                sessionUnflushedSeconds = 0
                scope.launch(Dispatchers.IO) {
                    repository.recordListenEvent(track, toFlush, isQualifiedPlay = true)
                }
            } else if (sessionUnflushedSeconds >= 30) {
                val toFlush = sessionUnflushedSeconds
                sessionUnflushedSeconds = 0
                scope.launch(Dispatchers.IO) {
                    repository.recordListenEvent(track, toFlush, isQualifiedPlay = false)
                }
            }
        }
    }

    private fun flushListenProgress() {
        val track = trackedSongEntity ?: return
        val remaining = sessionUnflushedSeconds
        if (remaining > 0) {
            sessionUnflushedSeconds = 0
            scope.launch(Dispatchers.IO) {
                repository.recordListenEvent(track, remaining, isQualifiedPlay = false)
            }
        }
    }

    private fun resetSessionTrackingForNewTrack(track: TrackEntity?) {
        trackedSongId = track?.id
        trackedSongEntity = track
        sessionAccumulatedSeconds = 0
        sessionUnflushedSeconds = 0
        sessionQualifiedPlayRecorded = false
        subSecondAccumulatorMs = 0L
        lastTickRealtimeMs = System.currentTimeMillis()
    }

    private fun resolveCurrentTrack(): TrackEntity? {
        val controller = mediaController ?: return null
        val index = controller.currentMediaItemIndex
        val mediaId = controller.currentMediaItem?.mediaId
        if (mediaId != null) {
            trackLookupById[mediaId]?.let { return it }
        }
        return activeQueueTracks.getOrNull(index)
    }

    private fun syncFromPlayer() {
        val controller = mediaController ?: return
        val index = controller.currentMediaItemIndex
        val current = resolveCurrentTrack()
        if (trackedSongId == null && current != null) {
            resetSessionTrackingForNewTrack(current)
        }
        val repeat = when (controller.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatMode.ALL
            Player.REPEAT_MODE_ONE -> RepeatMode.ONE
            else -> RepeatMode.OFF
        }
        val dur = controller.duration.takeIf { it > 0 } ?: current?.durationMs ?: 0L

        _uiState.update { state ->
            state.copy(
                currentTrack = current ?: state.currentTrack,
                currentIndex = index,
                isPlaying = controller.isPlaying,
                positionMs = controller.currentPosition.coerceAtLeast(0L),
                durationMs = dur,
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = repeat,
                queue = if (activeQueueTracks.isNotEmpty()) activeQueueTracks.toList() else state.queue,
            )
        }
    }

    private fun TrackEntity.toMediaItem(): MediaItem {
        val artUri = artworkPath?.let { path ->
            when {
                path.startsWith("https://", ignoreCase = true) ||
                    path.startsWith("content://", ignoreCase = true) ||
                    path.startsWith("file://", ignoreCase = true) -> Uri.parse(path)
                path.startsWith("http://", ignoreCase = true) -> Uri.parse("https://" + path.substring(7))
                else -> Uri.fromFile(File(path))
            }
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setGenre(genre)
            .apply {
                if (artUri != null) setArtworkUri(artUri)
            }
            .build()

        val playbackUri = streamUrl?.takeIf { it.isNotBlank() } ?: uriString
        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(Uri.parse(playbackUri))
            .setMediaMetadata(metadata)
            .build()
    }
}
