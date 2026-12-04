package com.example.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Low-CPU, 100% offline synthesized startup soundscape matching OffbeatLoadingScreen's 2.85s timeline:
 * - 0.00s..1.45s: Soft ambient warm pad swell (110 Hz + 165 Hz fifth) as curved icon arcs drift inward.
 * - 1.45s..2.50s: Warm harmonic two-note #1DB954 synth chime (D5 -> A5) when pieces lock into the emblem.
 * - Uses MODE_STATIC (~120 KB) without grabbing AudioFocus so music playback is never interrupted.
 */
object StartupSoundPlayer {

    private const val SAMPLE_RATE = 22_050
    private const val DURATION_SEC = 2.65
    private const val TWO_PI = 2.0 * PI

    /**
     * Pure deterministic PCM synthesis function (also testable in JVM unit tests).
     * Generates a 16-bit mono PCM waveform synced to Offbeat's icon assembly timeline.
     */
    fun generateStartupPcm(): ShortArray {
        val sampleCount = (SAMPLE_RATE * DURATION_SEC).toInt()
        val buffer = ShortArray(sampleCount)

        for (i in 0 until sampleCount) {
            val t = i.toDouble() / SAMPLE_RATE

            // Stage 1 (0.00s -> 1.50s): Soft low ambient hum/pad swell as icon pieces drift inward
            val padAttack = (t / 0.68).coerceIn(0.0, 1.0)
            val padDecay = if (t < 1.50) {
                1.0
            } else {
                exp(-(t - 1.50) * 2.2)
            }
            val padEnv = smoothStep(padAttack) * padDecay
            val padFundamental = sin(TWO_PI * 110.0 * t) * 0.17 // A2 warm sub
            val padFifth = sin(TWO_PI * 164.81 * t) * 0.09       // E3 soft fifth
            val padOctave = sin(TWO_PI * 220.0 * t) * 0.05       // A3 warmth
            val padSample = (padFundamental + padFifth + padOctave) * padEnv

            // Stage 2 (1.45s): First warm chime note (D5 = 587.33 Hz) as emblem locks
            var note1Sample = 0.0
            if (t >= 1.45) {
                val nt = t - 1.45
                val atk = smoothStep((nt / 0.018).coerceIn(0.0, 1.0))
                val dec = exp(-nt * 3.1)
                val env = atk * dec
                note1Sample = (
                    sin(TWO_PI * 587.33 * nt) * 0.28 +
                        sin(TWO_PI * 1174.66 * nt) * 0.08 +
                        sin(TWO_PI * 293.66 * nt) * 0.09
                    ) * env
            }

            // Stage 3 (1.70s): Second harmonic resolve chime note (A5 = 880.0 Hz) on glow bloom
            var note2Sample = 0.0
            if (t >= 1.70) {
                val nt = t - 1.70
                val atk = smoothStep((nt / 0.020).coerceIn(0.0, 1.0))
                val dec = exp(-nt * 2.65)
                val env = atk * dec
                note2Sample = (
                    sin(TWO_PI * 880.0 * nt) * 0.27 +
                        sin(TWO_PI * 1760.0 * nt) * 0.07 +
                        sin(TWO_PI * 440.0 * nt) * 0.10
                    ) * env
            }

            // Gentle master tail fade over the final 220ms to guarantee zero click
            val masterTail = if (t > DURATION_SEC - 0.22) {
                ((DURATION_SEC - t) / 0.22).coerceIn(0.0, 1.0)
            } else {
                1.0
            }

            val mixed = ((padSample + note1Sample + note2Sample) * masterTail * 0.85)
                .coerceIn(-0.98, 0.98)
            buffer[i] = (mixed * Short.MAX_VALUE).roundToInt().toShort()
        }
        return buffer
    }

    private fun smoothStep(x: Double): Double {
        val c = x.coerceIn(0.0, 1.0)
        return c * c * (3.0 - 2.0 * c)
    }

    fun isDeviceAudible(context: Context): Boolean {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return true
        return am.ringerMode == AudioManager.RINGER_MODE_NORMAL
    }

    /**
     * Builds and starts a MODE_STATIC AudioTrack on a background thread.
     * Caller owns stopping/releasing via the returned AudioTrack (or let handle auto-cleanup).
     */
    suspend fun playStartupChime(context: Context): AudioTrack? = withContext(Dispatchers.Default) {
        if (!isDeviceAudible(context)) return@withContext null

        val pcm = generateStartupPcm()
        val byteSize = pcm.size * 2

        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        runCatching {
            val track = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(byteSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) {
                track.release()
                return@runCatching null
            }

            val written = track.write(pcm, 0, pcm.size)
            if (written <= 0) {
                track.release()
                return@runCatching null
            }

            track.setVolume(0.75f)
            track.play()
            track
        }.getOrNull()
    }

    fun releaseQuietly(track: AudioTrack?) {
        if (track == null) return
        runCatching {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                track.stop()
            }
        }
        runCatching { track.release() }
    }
}
