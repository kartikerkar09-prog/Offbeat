package com.example.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Visualizer
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import com.example.data.model.AudioEffectsConfig
import com.example.data.model.AudioEffectsUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin

data class EqPresetSpec(
    val name: String,
    val levelsMb: List<Int>,
    val recommendedBass: Int,
)

@OptIn(UnstableApi::class)
object OffbeatAudioEngine {

    val EQ_PRESETS: List<EqPresetSpec> = listOf(
        EqPresetSpec("Flat", listOf(0, 0, 0, 0, 0), 0),
        EqPresetSpec("Bass Boost", listOf(650, 420, 80, 120, 260), 650),
        EqPresetSpec("Pop", listOf(-150, 250, 460, 320, -120), 220),
        EqPresetSpec("Rock", listOf(480, 240, -140, 360, 520), 340),
        EqPresetSpec("Electronic", listOf(580, 360, 40, 380, 540), 560),
        EqPresetSpec("Vocal", listOf(-240, -80, 460, 420, 180), 80),
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _effectsUiState = MutableStateFlow(AudioEffectsUiState())
    val effectsUiState: StateFlow<AudioEffectsUiState> = _effectsUiState.asStateFlow()

    private var appContext: Context? = null
    private var mediaSession: MediaSession? = null
    private var activePlayer: ExoPlayer? = null

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var hardwareVisualizer: Visualizer? = null
    private var currentAttachedSessionId: Int = C.AUDIO_SESSION_ID_UNSET

    private var currentConfig: AudioEffectsConfig = AudioEffectsConfig()
    private var isLowEndMode: Boolean = false

    private var crossfadeMonitorJob: Job? = null
    private var isCrossfading: Boolean = false
    private var sleepTimerJob: Job? = null
    private var visualizerFallbackJob: Job? = null

    @Volatile
    private var latestFftMagnitudeBars: List<Float>? = null

    private val playerListener = object : Player.Listener {
        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            attachAudioEffects(audioSessionId)
            syncVisualizerAttachment()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncVisualizerAttachment()
            if (isPlaying && !isLowEndMode) {
                startVisualizerLoop()
            } else {
                stopVisualizerLoop()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (_effectsUiState.value.sleepTimerEndOfTrack &&
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO
            ) {
                // Handled just before end or immediately on transition
                activePlayer?.pause()
                activePlayer?.volume = 1f
                clearSleepTimer()
            }
        }
    }

    fun attachSession(context: Context, session: MediaSession, player: ExoPlayer) {
        appContext = context.applicationContext
        mediaSession = session
        attachPlayer(player)
        startCrossfadeMonitor()
        applyConfig(currentConfig)
    }

    fun detachSession() {
        crossfadeMonitorJob?.cancel()
        sleepTimerJob?.cancel()
        visualizerFallbackJob?.cancel()
        activePlayer?.removeListener(playerListener)
        releaseAudioEffects()
        releaseHardwareVisualizer()
        activePlayer = null
        mediaSession = null
    }

    private fun attachPlayer(player: ExoPlayer) {
        activePlayer?.removeListener(playerListener)
        activePlayer = player
        player.addListener(playerListener)
        attachAudioEffects(player.audioSessionId)
        applyPlaybackParameters(player)
        syncVisualizerAttachment()
        if (player.isPlaying && !isLowEndMode) {
            startVisualizerLoop()
        }
    }

    fun setLowEndMode(lowEnd: Boolean) {
        isLowEndMode = lowEnd
        if (lowEnd) {
            releaseHardwareVisualizer()
            stopVisualizerLoop()
        } else {
            syncVisualizerAttachment()
            if (activePlayer?.isPlaying == true) {
                startVisualizerLoop()
            }
        }
    }

    fun applyConfig(config: AudioEffectsConfig) {
        currentConfig = config
        _effectsUiState.update { state ->
            state.copy(
                effectsEnabled = config.effectsEnabled,
                selectedPresetIndex = config.selectedPresetIndex,
                bandLevelsMb = config.bandLevelsMb,
                bassBoostStrength = config.bassBoostStrength,
                playbackSpeed = config.playbackSpeed,
                playbackPitch = config.playbackPitch,
                crossfadeSeconds = config.crossfadeSeconds,
            )
        }
        applyEffectsToHardware()
        activePlayer?.let { applyPlaybackParameters(it) }
    }

    fun currentConfigSnapshot(): AudioEffectsConfig = currentConfig

    fun startSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            clearSleepTimer()
            return
        }
        val totalSeconds = minutes * 60
        _effectsUiState.update {
            it.copy(
                sleepTimerLabel = "${minutes}m",
                sleepTimerRemainingSec = totalSeconds,
                sleepTimerEndOfTrack = false,
            )
        }
        sleepTimerJob = scope.launch {
            var remaining = totalSeconds
            while (remaining > 0 && isActive) {
                if (remaining <= 5) {
                    val vol = (remaining / 5f).coerceIn(0.05f, 1f)
                    activePlayer?.volume = vol
                }
                _effectsUiState.update {
                    it.copy(
                        sleepTimerLabel = formatSleepCountdown(remaining),
                        sleepTimerRemainingSec = remaining,
                        sleepTimerEndOfTrack = false,
                    )
                }
                delay(1000L)
                remaining--
            }
            if (isActive) {
                activePlayer?.pause()
                activePlayer?.volume = 1f
                clearSleepTimer()
            }
        }
    }

    fun startSleepTimerEndOfTrack() {
        sleepTimerJob?.cancel()
        _effectsUiState.update {
            it.copy(
                sleepTimerLabel = "End of Track",
                sleepTimerRemainingSec = 0,
                sleepTimerEndOfTrack = true,
            )
        }
        sleepTimerJob = scope.launch {
            while (isActive) {
                val player = activePlayer
                if (player != null && player.isPlaying) {
                    val dur = player.duration
                    val pos = player.currentPosition
                    if (dur > 0 && pos >= 0) {
                        val remMs = (dur - pos).coerceAtLeast(0L)
                        val remSec = (remMs / 1000L).toInt()
                        _effectsUiState.update { it.copy(sleepTimerRemainingSec = remSec) }
                        if (remMs in 1L..5_000L) {
                            player.volume = (remMs / 5_000f).coerceIn(0.05f, 1f)
                        }
                        if (remMs <= 350L) {
                            player.pause()
                            player.volume = 1f
                            clearSleepTimer()
                            break
                        }
                    }
                }
                delay(250L)
            }
        }
    }

    fun clearSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        activePlayer?.volume = 1f
        _effectsUiState.update {
            it.copy(
                sleepTimerLabel = "Off",
                sleepTimerRemainingSec = 0,
                sleepTimerEndOfTrack = false,
            )
        }
    }

    fun hasRecordAudioPermission(): Boolean {
        val ctx = appContext ?: return false
        return ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun refreshVisualizerPermissionState() {
        syncVisualizerAttachment()
    }

    private fun attachAudioEffects(sessionId: Int) {
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId <= 0) return
        if (sessionId == currentAttachedSessionId && equalizer != null) {
            applyEffectsToHardware()
            return
        }
        releaseAudioEffects()
        currentAttachedSessionId = sessionId

        val eq = runCatching { Equalizer(0, sessionId) }.getOrNull()
        val bass = runCatching { BassBoost(0, sessionId) }.getOrNull()
        equalizer = eq
        bassBoost = bass

        if (eq != null) {
            val bandCount = eq.numberOfBands.toInt().coerceIn(1, 5)
            val range = eq.bandLevelRange
            val minMb = range.getOrElse(0) { -1500 }.toInt()
            val maxMb = range.getOrElse(1) { 1500 }.toInt()
            val freqs = (0 until bandCount).map { idx ->
                (eq.getCenterFreq(idx.toShort()) / 1000).coerceAtLeast(30)
            }
            _effectsUiState.update {
                it.copy(
                    equalizerSupported = true,
                    bandCenterFreqsHz = freqs,
                    minBandLevelMb = minMb,
                    maxBandLevelMb = maxMb,
                )
            }
        } else {
            _effectsUiState.update { it.copy(equalizerSupported = false) }
        }
        applyEffectsToHardware()
    }

    private fun applyEffectsToHardware() {
        val eq = equalizer
        val bass = bassBoost
        val enabled = currentConfig.effectsEnabled

        if (eq != null) {
            runCatching {
                eq.enabled = enabled
                val bands = eq.numberOfBands.toInt().coerceAtLeast(0)
                val range = eq.bandLevelRange
                val minMb = range.getOrElse(0) { -1500 }.toInt()
                val maxMb = range.getOrElse(1) { 1500 }.toInt()
                for (i in 0 until minOf(bands, currentConfig.bandLevelsMb.size)) {
                    val lvl = currentConfig.bandLevelsMb[i].coerceIn(minMb, maxMb).toShort()
                    eq.setBandLevel(i.toShort(), lvl)
                }
            }
        }

        if (bass != null) {
            runCatching {
                bass.enabled = enabled && currentConfig.bassBoostStrength > 0
                if (bass.strengthSupported) {
                    bass.setStrength(currentConfig.bassBoostStrength.coerceIn(0, 1000).toShort())
                }
            }
        }
    }

    private fun applyPlaybackParameters(player: ExoPlayer) {
        val speed = currentConfig.playbackSpeed.coerceIn(0.75f, 1.50f)
        val pitch = currentConfig.playbackPitch.coerceIn(0.75f, 1.50f)
        runCatching {
            player.playbackParameters = PlaybackParameters(speed, pitch)
        }
    }

    private fun releaseAudioEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
        currentAttachedSessionId = C.AUDIO_SESSION_ID_UNSET
    }

    private fun syncVisualizerAttachment() {
        if (isLowEndMode || activePlayer?.isPlaying != true) {
            releaseHardwareVisualizer()
            return
        }
        val sessionId = activePlayer?.audioSessionId ?: C.AUDIO_SESSION_ID_UNSET
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId <= 0 || !hasRecordAudioPermission()) {
            releaseHardwareVisualizer()
            return
        }
        if (hardwareVisualizer != null) return

        val created = runCatching {
            Visualizer(sessionId).apply {
                captureSize = Visualizer.getCaptureSizeRange()[1].coerceAtMost(256)
                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            visualizer: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int,
                        ) = Unit

                        override fun onFftDataCapture(
                            visualizer: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int,
                        ) {
                            if (fft == null || fft.size < 4) return
                            latestFftMagnitudeBars = computeFftBands(fft, 24)
                        }
                    },
                    Visualizer.getMaxCaptureRate().coerceAtMost(20_000),
                    false,
                    true,
                )
                enabled = true
            }
        }.getOrNull()

        hardwareVisualizer = created
        _effectsUiState.update { it.copy(hasHardwareVisualizer = created != null) }
    }

    private fun releaseHardwareVisualizer() {
        runCatching {
            hardwareVisualizer?.enabled = false
            hardwareVisualizer?.release()
        }
        hardwareVisualizer = null
        latestFftMagnitudeBars = null
        _effectsUiState.update { it.copy(hasHardwareVisualizer = false) }
    }

    private fun startVisualizerLoop() {
        if (visualizerFallbackJob?.isActive == true) return
        visualizerFallbackJob = scope.launch {
            var tick = 0f
            while (isActive) {
                val player = activePlayer
                if (isLowEndMode || player == null || !player.isPlaying) {
                    _effectsUiState.update {
                        it.copy(
                            visualizerBands = List(24) { 0.06f },
                            visualizerPeak = 0.06f,
                        )
                    }
                    break
                }

                val hwBars = latestFftMagnitudeBars
                val bars = if (hwBars != null && hardwareVisualizer != null) {
                    hwBars
                } else {
                    val posSec = player.currentPosition / 1000f
                    tick += 0.22f
                    buildBeatSyncedBands(posSec, tick, currentConfig.bassBoostStrength / 1000f)
                }
                val peak = bars.maxOrNull()?.coerceIn(0f, 1f) ?: 0.1f
                _effectsUiState.update {
                    it.copy(visualizerBands = bars, visualizerPeak = peak)
                }
                delay(55L)
            }
        }
    }

    private fun stopVisualizerLoop() {
        visualizerFallbackJob?.cancel()
        visualizerFallbackJob = null
        _effectsUiState.update {
            it.copy(
                visualizerBands = List(24) { 0.06f },
                visualizerPeak = 0.06f,
            )
        }
    }

    private fun startCrossfadeMonitor() {
        crossfadeMonitorJob?.cancel()
        crossfadeMonitorJob = scope.launch {
            while (isActive) {
                val cfSec = currentConfig.crossfadeSeconds
                val player = activePlayer
                if (cfSec > 0 && !isCrossfading && player != null && player.isPlaying &&
                    !_effectsUiState.value.sleepTimerEndOfTrack && player.hasNextMediaItem()
                ) {
                    val dur = player.duration
                    val pos = player.currentPosition
                    val crossfadeMs = cfSec * 1000L
                    if (dur > crossfadeMs + 1_500L && pos >= 0L) {
                        val remaining = dur - pos
                        if (remaining in 350L..crossfadeMs) {
                            performCrossfadeTransition(player, cfSec)
                        }
                    }
                }
                delay(180L)
            }
        }
    }

    private suspend fun performCrossfadeTransition(outgoing: ExoPlayer, crossfadeSec: Int) {
        val ctx = appContext ?: return
        val session = mediaSession ?: return
        val nextIndex = outgoing.nextMediaItemIndex
        if (nextIndex == C.INDEX_UNSET || nextIndex !in 0 until outgoing.mediaItemCount) return

        isCrossfading = true
        try {
            val allItems = List(outgoing.mediaItemCount) { idx -> outgoing.getMediaItemAt(idx) }
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()

            val incoming = ExoPlayer.Builder(ctx)
                .setAudioAttributes(audioAttributes, false)
                .setHandleAudioBecomingNoisy(true)
                .build()

            incoming.setMediaItems(allItems, nextIndex, 0L)
            incoming.repeatMode = outgoing.repeatMode
            incoming.shuffleModeEnabled = outgoing.shuffleModeEnabled
            incoming.playbackParameters = PlaybackParameters(
                currentConfig.playbackSpeed.coerceIn(0.75f, 1.50f),
                currentConfig.playbackPitch.coerceIn(0.75f, 1.50f),
            )
            incoming.volume = 0f
            incoming.prepare()
            incoming.play()

            val steps = (crossfadeSec * 10).coerceIn(6, 80)
            for (step in 1..steps) {
                if (activePlayer !== outgoing) break
                val t = step.toFloat() / steps.toFloat()
                outgoing.volume = (1f - t).coerceIn(0f, 1f)
                incoming.volume = t.coerceIn(0f, 1f)
                delay(100L)
            }

            incoming.volume = 1f
            session.player = incoming
            attachPlayer(incoming)
            runCatching {
                outgoing.stop()
                outgoing.release()
            }
        } finally {
            isCrossfading = false
        }
    }

    private fun computeFftBands(fft: ByteArray, bandCount: Int): List<Float> {
        val bins = fft.size / 2
        val out = ArrayList<Float>(bandCount)
        for (b in 0 until bandCount) {
            val start = ((b * bins) / bandCount).coerceIn(1, bins - 1)
            val end = (((b + 1) * bins) / bandCount).coerceIn(start + 1, bins)
            var sum = 0f
            for (k in start until end) {
                val r = fft.getOrElse(k * 2) { 0 }.toFloat()
                val im = fft.getOrElse(k * 2 + 1) { 0 }.toFloat()
                sum += hypot(r, im)
            }
            val avg = sum / (end - start).coerceAtLeast(1)
            val norm = (avg / 48f).coerceIn(0.06f, 1f)
            out.add(norm)
        }
        return out
    }

    private fun buildBeatSyncedBands(posSec: Float, tick: Float, bassBoostRatio: Float): List<Float> {
        val pulse = ((sin(posSec * 2.0 * PI * 1.85) + 1.0) * 0.5).toFloat()
        return List(24) { idx ->
            val ratio = idx / 23f
            val bassWeight = if (idx < 6) 0.25f * bassBoostRatio else 0f
            val harmonic = abs(sin(tick * 1.15f + idx * 0.42f + posSec * 1.9f))
            val shape = (1f - ratio * 0.45f) * (0.28f + 0.52f * pulse + 0.22f * harmonic) + bassWeight
            shape.coerceIn(0.08f, 1f)
        }
    }

    private fun formatSleepCountdown(seconds: Int): String {
        val mins = seconds / 60
        val secs = seconds % 60
        return if (mins > 0) "${mins}m ${secs}s" else "${secs}s"
    }
}
