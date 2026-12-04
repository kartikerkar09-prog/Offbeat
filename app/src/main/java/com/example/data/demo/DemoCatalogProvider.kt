package com.example.data.demo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import com.example.data.db.ListenEventEntity
import com.example.data.db.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

data class DemoTrackSpec(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val trackNumber: Int,
    val durationSec: Int,
    val isLiked: Boolean,
    val rootFreqHz: Double,
    val chordSemitones: List<Int>,
    val tempoBpm: Int,
    val paletteColors: IntArray,
    val lrcLyrics: String,
    val releaseYear: Int,
)

object DemoCatalogProvider {

    const val DEMO_ID_PREFIX = "demo_"

    private val specs = listOf(
        DemoTrackSpec(
            id = "demo_1",
            title = "Midnight Frequency",
            artist = "Nova Pulse",
            album = "Neon Horizons",
            genre = "Synthwave",
            trackNumber = 1,
            durationSec = 34,
            isLiked = true,
            rootFreqHz = 220.0, // A3 minor synthwave
            chordSemitones = listOf(0, 3, 7, 10, 12),
            tempoBpm = 104,
            paletteColors = intArrayOf(0xFF0A2E20.toInt(), 0xFF1DB954.toInt(), 0xFF00E5FF.toInt()),
            lrcLyrics = """
                [00:00.00]Tuning in after the city lights fade
                [00:03.60]Static clears on a midnight frequency
                [00:07.20]Emerald dials glowing under the glass
                [00:10.80]Spinning vinyl through the quiet dark
                [00:14.40]No cloud signal, just magnetic tape
                [00:18.00]Every chord floating out of gravity
                [00:21.60]Hold the rhythm till the horizon breaks
                [00:25.20]Analog echoes carry us home
                [00:29.00]Midnight frequency, completely off-grid
            """.trimIndent(),
            releaseYear = 1986,
        ),
        DemoTrackSpec(
            id = "demo_2",
            title = "Off-Grid Drift",
            artist = "Kairo & The Echoes",
            album = "Signal Lost",
            genre = "Lo-Fi Chill",
            trackNumber = 1,
            durationSec = 34,
            isLiked = true,
            rootFreqHz = 196.0, // G3 warm lo-fi
            chordSemitones = listOf(0, 4, 7, 11, 14),
            tempoBpm = 84,
            paletteColors = intArrayOf(0xFF1E1338.toInt(), 0xFFD500F9.toInt(), 0xFF2979FF.toInt()),
            lrcLyrics = """
                [00:00.00]Rain taps slow on the studio window
                [00:03.80]Warm dust settles on the turntable needle
                [00:07.60]Leave the noise of the feed behind tonight
                [00:11.40]We are drifting softly out of range
                [00:15.20]Paper sleeves stacked beside the wall
                [00:19.00]Every bar breathes at its own gentle pace
                [00:22.80]Neon reflections on the wet pavement
                [00:26.60]Off-grid drift until morning arrives
                [00:30.20]Just the groove and a quiet room
            """.trimIndent(),
            releaseYear = 2019,
        ),
        DemoTrackSpec(
            id = "demo_3",
            title = "Emerald Static",
            artist = "Vesper Lane",
            album = "Darkroom Sessions",
            genre = "Electronic",
            trackNumber = 2,
            durationSec = 34,
            isLiked = false,
            rootFreqHz = 246.94, // B3
            chordSemitones = listOf(0, 3, 7, 12, 15),
            tempoBpm = 118,
            paletteColors = intArrayOf(0xFF0E2926.toInt(), 0xFF00E5FF.toInt(), 0xFF1DB954.toInt()),
            lrcLyrics = """
                [00:00.00]Sub-bass humming through the floorboard
                [00:03.50]Emerald static sparks across the mixer
                [00:07.00]Breathe in deep as the filter opens wide
                [00:10.50]Shadows bend inside the strobe light
                [00:14.00]Hold the pulse, let the waveform rise
                [00:17.50]Spectrum arcs dancing in midair
                [00:21.00]Nothing tethered, nothing left behind
                [00:24.80]Pure voltage in a midnight frame
                [00:28.80]Emerald static fading into dawn
            """.trimIndent(),
            releaseYear = 2021,
        ),
        DemoTrackSpec(
            id = "demo_4",
            title = "Velvet Horizon",
            artist = "Sora Lin",
            album = "Nightfall FM",
            genre = "Ambient Pop",
            trackNumber = 1,
            durationSec = 34,
            isLiked = true,
            rootFreqHz = 261.63, // C4
            chordSemitones = listOf(0, 4, 7, 9, 12),
            tempoBpm = 92,
            paletteColors = intArrayOf(0xFF3A1025.toInt(), 0xFFFF3D57.toInt(), 0xFFFFB300.toInt()),
            lrcLyrics = """
                [00:00.00]Amber sky melting into violet dusk
                [00:03.70]Your silhouette painted on the glass
                [00:07.40]Velvet horizon calling out our names
                [00:11.10]Slow motion waves rolling to the shore
                [00:14.80]Every heartbeat syncs to the downbeat
                [00:18.50]Golden ribbons drifting through the dark
                [00:22.20]Stay right here between the silence and sound
                [00:26.00]Velvet horizon never fades away
                [00:29.80]Echoes linger long after the song ends
            """.trimIndent(),
            releaseYear = 2016,
        ),
        DemoTrackSpec(
            id = "demo_5",
            title = "Zero Gravity",
            artist = "Miro Atlas",
            album = "Orbital",
            genre = "Deep House",
            trackNumber = 1,
            durationSec = 34,
            isLiked = false,
            rootFreqHz = 174.61, // F3
            chordSemitones = listOf(0, 3, 7, 10, 14),
            tempoBpm = 122,
            paletteColors = intArrayOf(0xFF0A1B3D.toInt(), 0xFF2979FF.toInt(), 0xFFD500F9.toInt()),
            lrcLyrics = """
                [00:00.00]Weightless chords rising off the floor
                [00:03.40]Touch the air and feel the bassline bend
                [00:06.80]Zero gravity around the spinning disc
                [00:10.40]Color rings circling in slow orbit
                [00:14.00]Deep house kick steady as a star
                [00:17.60]Float above the noise of every mile
                [00:21.20]Gravity lets go when the groove locks in
                [00:25.00]Drifting effortlessly through the blue
                [00:29.00]Orbit complete, let the loop begin again
            """.trimIndent(),
            releaseYear = 2023,
        ),
        DemoTrackSpec(
            id = "demo_6",
            title = "Dawn Analog",
            artist = "Nova Pulse",
            album = "Neon Horizons",
            genre = "Synthwave",
            trackNumber = 2,
            durationSec = 34,
            isLiked = false,
            rootFreqHz = 293.66, // D4
            chordSemitones = listOf(0, 4, 7, 11, 16),
            tempoBpm = 98,
            paletteColors = intArrayOf(0xFF2A1D09.toInt(), 0xFFFFB300.toInt(), 0xFF1DB954.toInt()),
            lrcLyrics = """
                [00:00.00]First gold ray touches the console keys
                [00:03.60]Cool morning air across the sleeping street
                [00:07.20]Dawn analog warming up the tubes
                [00:10.80]Rewind the cassette back to track one
                [00:14.50]Soft arpeggios climb into the light
                [00:18.20]Nothing rushed, every note takes its time
                [00:22.00]Green horizon shining through the mist
                [00:25.80]Dawn analog plays the morning in
                [00:29.40]Ready for another day off the grid
            """.trimIndent(),
            releaseYear = 1994,
        ),
    )

    fun isDemoTrackId(trackId: String): Boolean = trackId.startsWith(DEMO_ID_PREFIX)

    fun getDemoLrcForTrack(trackId: String): String? = specs.firstOrNull { it.id == trackId }?.lrcLyrics

    suspend fun prepareDemoTracks(context: Context): List<TrackEntity> = withContext(Dispatchers.IO) {
        val audioDir = File(context.filesDir, "demo_audio").apply { mkdirs() }
        val artDir = File(context.filesDir, "demo_art").apply { mkdirs() }
        val nowSec = System.currentTimeMillis() / 1000L

        specs.mapIndexed { idx, spec ->
            val wavFile = File(audioDir, "${spec.id}.wav")
            if (!wavFile.exists() || wavFile.length() < 1024L) {
                writeSynthesizedWav(wavFile, spec)
            }

            val artFile = File(artDir, "${spec.id}.png")
            if (!artFile.exists() || artFile.length() < 512L) {
                writeCoverArtPng(artFile, spec, idx)
            }

            TrackEntity(
                id = spec.id,
                uriString = Uri.fromFile(wavFile).toString(),
                filePath = wavFile.absolutePath,
                title = spec.title,
                artist = spec.artist,
                album = spec.album,
                genre = spec.genre,
                trackNumber = spec.trackNumber,
                durationMs = spec.durationSec * 1000L,
                artworkPath = artFile.absolutePath,
                dateAddedSec = nowSec - (idx * 3600L),
                isLiked = spec.isLiked,
                likedAt = if (spec.isLiked) System.currentTimeMillis() - idx * 60_000L else 0L,
                mimeType = "audio/wav",
                bitrateKbps = 256,
                fileSizeBytes = wavFile.length(),
                releaseYear = spec.releaseYear,
                sourceType = TrackEntity.SOURCE_LOCAL,
            )
        }
    }

    fun buildSampleListenEvents(tracks: List<TrackEntity>, nowMs: Long = System.currentTimeMillis()): List<ListenEventEntity> {
        if (tracks.isEmpty()) return emptyList()
        val events = mutableListOf<ListenEventEntity>()
        val dayMs = TimeUnit.DAYS.toMillis(1)
        val countsPerTrack = listOf(7, 5, 4, 3, 2, 2)
        tracks.forEachIndexed { idx, track ->
            val plays = countsPerTrack.getOrElse(idx) { 1 }
            for (p in 0 until plays) {
                val daysAgo = (idx + p) % 5
                val ts = nowMs - (daysAgo * dayMs) - ((p * 25L + idx * 11L) * 60_000L)
                events.add(
                    ListenEventEntity(
                        songId = track.id,
                        title = track.title,
                        artist = track.artist,
                        album = track.album,
                        genre = track.genre,
                        secondsListened = 140 + (idx * 25) + (p * 15),
                        isQualifiedPlay = true,
                        dateTimestamp = ts,
                    )
                )
            }
        }
        return events
    }

    private fun writeCoverArtPng(dest: File, spec: DemoTrackSpec, variant: Int) {
        val size = 400
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                spec.paletteColors,
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

        // Glowing ambient orb
        val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                size * (0.35f + (variant % 3) * 0.15f),
                size * 0.35f,
                size * 0.55f,
                intArrayOf(
                    Color.argb(170, 255, 255, 255),
                    spec.paletteColors[1],
                    Color.TRANSPARENT,
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(size * 0.5f, size * 0.45f, size * 0.45f, orbPaint)

        // Vinyl / waveform rings
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.argb(120, 255, 255, 255)
            strokeWidth = 4f
        }
        val cx = size * 0.5f
        val cy = size * 0.5f
        for (r in 1..4) {
            canvas.drawCircle(cx, cy, 42f + r * 30f, ringPaint)
        }

        // Bold center disc accent
        val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(220, 18, 18, 18)
        }
        canvas.drawCircle(cx, cy, 44f, centerPaint)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.paletteColors[1]
        }
        canvas.drawCircle(cx, cy, 16f, dotPaint)

        FileOutputStream(dest).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 92, out)
        }
        bmp.recycle()
    }

    /**
     * Synthesizes a smooth, warm ambient/synth PCM 16-bit mono WAV file completely offline.
     */
    private fun writeSynthesizedWav(dest: File, spec: DemoTrackSpec) {
        val sampleRate = 16_000
        val totalSamples = sampleRate * spec.durationSec
        val pcmBytes = ByteArray(totalSamples * 2)

        val beatDurationSec = 60.0 / spec.tempoBpm.toDouble()
        val barDurationSec = beatDurationSec * 4.0
        val notes = spec.chordSemitones.map { semitone ->
            spec.rootFreqHz * Math.pow(2.0, semitone / 12.0)
        }

        val twoPi = 2.0 * PI
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate.toDouble()

            // Fade in/out envelope for smooth looping & scrubbing
            val fadeIn = (t / 0.8).coerceIn(0.0, 1.0)
            val fadeOut = ((spec.durationSec - t) / 1.2).coerceIn(0.0, 1.0)
            val masterEnv = fadeIn * fadeOut

            // Warm pad chord (root + fifth + octave shimmer)
            val pad = (
                sin(twoPi * notes[0] * t) * 0.34 +
                    sin(twoPi * notes[1] * t) * 0.22 +
                    sin(twoPi * notes[2] * t) * 0.20 +
                    sin(twoPi * (notes[0] * 0.5) * t) * 0.24
                )

            // Gentle arpeggiated melody note switching every beat
            val beatIdx = (t / beatDurationSec).toInt()
            val beatPhase = (t % beatDurationSec) / beatDurationSec
            val arpNote = notes[(beatIdx + (beatIdx / 4)) % notes.size] * if (beatIdx % 4 == 3) 2.0 else 1.0
            val arpEnv = exp(-beatPhase * 4.2)
            val arp = sin(twoPi * arpNote * t) * 0.24 * arpEnv

            // Soft kick thump on beats 1 & 3
            val barBeat = beatIdx % 4
            val thump = if (barBeat == 0 || barBeat == 2) {
                val kickPhase = t % beatDurationSec
                if (kickPhase < 0.16) {
                    val fKick = 95.0 * exp(-kickPhase * 18.0) + 42.0
                    sin(twoPi * fKick * kickPhase) * exp(-kickPhase * 14.0) * 0.28
                } else 0.0
            } else 0.0

            val mixed = (pad * 0.52 + arp + thump) * masterEnv * 0.55
            val sampleInt = (mixed.coerceIn(-0.95, 0.95) * 32767.0).toInt()
            val byteIdx = i * 2
            pcmBytes[byteIdx] = (sampleInt and 0xFF).toByte()
            pcmBytes[byteIdx + 1] = ((sampleInt shr 8) and 0xFF).toByte()
        }

        val header = ByteArrayOutputStream(44).apply {
            write("RIFF".toByteArray())
            writeIntLE(36 + pcmBytes.size)
            write("WAVE".toByteArray())
            write("fmt ".toByteArray())
            writeIntLE(16) // PCM chunk size
            writeShortLE(1) // PCM format
            writeShortLE(1) // Mono
            writeIntLE(sampleRate)
            writeIntLE(sampleRate * 2)
            writeShortLE(2)
            writeShortLE(16)
            write("data".toByteArray())
            writeIntLE(pcmBytes.size)
        }.toByteArray()

        FileOutputStream(dest).use { out ->
            out.write(header)
            out.write(pcmBytes)
        }
    }

    private fun ByteArrayOutputStream.writeIntLE(value: Int) {
        write(value and 0xFF)
        write((value shr 8) and 0xFF)
        write((value shr 16) and 0xFF)
        write((value shr 24) and 0xFF)
    }

    private fun ByteArrayOutputStream.writeShortLE(value: Int) {
        write(value and 0xFF)
        write((value shr 8) and 0xFF)
    }
}
