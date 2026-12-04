package com.example.data.scanner

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.example.data.db.TrackEntity
import com.example.data.demo.DemoCatalogProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.Charset
import java.security.MessageDigest

data class LyricLine(
    val timeMs: Long?,
    val text: String,
)

sealed interface LyricsResult {
    data class Unavailable(
        val isInstrumental: Boolean = false,
        val networkFailed: Boolean = false,
    ) : LyricsResult

    data class Loaded(
        val lines: List<LyricLine>,
        val isSynced: Boolean,
        val sourceLabel: String,
        val isCachedOffline: Boolean = false,
    ) : LyricsResult
}

@Serializable
data class LrclibTrackDto(
    val id: Long? = null,
    val trackName: String? = null,
    val artistName: String? = null,
    val albumName: String? = null,
    val duration: Double? = null,
    val instrumental: Boolean? = null,
    val plainLyrics: String? = null,
    val syncedLyrics: String? = null,
)

@Serializable
data class CachedLyricsEntry(
    val syncedLyrics: String? = null,
    val plainLyrics: String? = null,
    val instrumental: Boolean = false,
    val sourceLabel: String = "LRCLIB",
    val cachedAtMs: Long = 0L,
)

class LyricsLoader(private val context: Context) {

    private val cacheDir: File by lazy {
        File(context.filesDir, "lyrics_cache").apply { mkdirs() }
    }

    suspend fun loadLyrics(
        track: TrackEntity,
        safFolderUris: Set<String>,
        forceRefreshNetwork: Boolean = false,
    ): LyricsResult = withContext(Dispatchers.IO) {
        // 0. Built-in instant Demo Mode synced LRC lyrics
        if (DemoCatalogProvider.isDemoTrackId(track.id)) {
            DemoCatalogProvider.getDemoLrcForTrack(track.id)?.let { demoLrc ->
                return@withContext parseLyricsText(demoLrc, "Demo Synced Lyrics", isCachedOffline = true)
            }
        }

        // 1. Check matching .lrc file on filesystem if filePath is available
        track.filePath?.let { path ->
            val audioFile = File(path)
            val baseName = audioFile.nameWithoutExtension
            val parent = audioFile.parentFile
            if (parent != null) {
                val lrcFile = File(parent, "$baseName.lrc")
                if (lrcFile.exists() && lrcFile.canRead()) {
                    val raw = runCatching { lrcFile.readText() }.getOrNull()
                    if (!raw.isNullOrBlank()) {
                        return@withContext parseLyricsText(raw, "Local .lrc file", isCachedOffline = true)
                    }
                }
            }
        }

        // 2. Check matching .lrc inside any persisted SAF tree matching the track title/filename
        for (folderUri in safFolderUris) {
            val lrcText = findLrcInSafTree(Uri.parse(folderUri), track.title)
            if (!lrcText.isNullOrBlank()) {
                return@withContext parseLyricsText(lrcText, "Local .lrc file", isCachedOffline = true)
            }
        }

        // 3. Check embedded ID3v2 USLT lyrics in MP3 audio stream
        val embedded = extractEmbeddedId3Lyrics(Uri.parse(track.uriString))
        if (!embedded.isNullOrBlank()) {
            return@withContext parseLyricsText(embedded, "Embedded audio lyrics", isCachedOffline = true)
        }

        // 4. Check local persistent LRCLIB cache so previously viewed songs load offline
        val cacheFile = cacheFileFor(track)
        if (!forceRefreshNetwork && cacheFile.exists()) {
            val cached = runCatching {
                json.decodeFromString<CachedLyricsEntry>(cacheFile.readText())
            }.getOrNull()
            if (cached != null) {
                return@withContext entryToResult(cached, isCachedOffline = true)
            }
        }

        // 5. Fetch from free open LRCLIB API (/api/get then /api/search fallback)
        when (val fetch = fetchFromLrclib(track)) {
            is LrclibFetchOutcome.Found -> {
                runCatching {
                    cacheFile.writeText(json.encodeToString(fetch.entry))
                }
                entryToResult(fetch.entry, isCachedOffline = false)
            }
            LrclibFetchOutcome.NotFound -> {
                LyricsResult.Unavailable(isInstrumental = false, networkFailed = false)
            }
            LrclibFetchOutcome.NetworkError -> {
                LyricsResult.Unavailable(isInstrumental = false, networkFailed = true)
            }
        }
    }

    private sealed interface LrclibFetchOutcome {
        data class Found(val entry: CachedLyricsEntry) : LrclibFetchOutcome
        data object NotFound : LrclibFetchOutcome
        data object NetworkError : LrclibFetchOutcome
    }

    private fun fetchFromLrclib(track: TrackEntity): LrclibFetchOutcome {
        val cleanTitle = track.title.trim()
        val cleanArtist = track.artist.trim().takeUnless {
            it.equals("Unknown Artist", ignoreCase = true) || it.equals("<unknown>", ignoreCase = true)
        }.orEmpty()
        val cleanAlbum = track.album.trim().takeUnless {
            it.equals("Unknown Album", ignoreCase = true) || it.equals("<unknown>", ignoreCase = true)
        }.orEmpty()
        val durationSec = (track.durationMs / 1000L).coerceAtLeast(0L)

        if (cleanTitle.isBlank()) return LrclibFetchOutcome.NotFound

        var sawNetworkFailure = false

        // Step A: Exact lookup via /api/get
        if (cleanArtist.isNotEmpty()) {
            val params = buildList {
                add("track_name=${enc(cleanTitle)}")
                add("artist_name=${enc(cleanArtist)}")
                if (cleanAlbum.isNotEmpty()) add("album_name=${enc(cleanAlbum)}")
                if (durationSec > 0L) add("duration=$durationSec")
            }.joinToString("&")
            when (val resp = httpGet("https://lrclib.net/api/get?$params")) {
                is HttpOutcome.Success -> {
                    val dto = parseLrclibSingleResponse(resp.body)
                    dto?.toCachedEntryOrNull("LRCLIB")?.let { entry ->
                        return LrclibFetchOutcome.Found(entry)
                    }
                }
                HttpOutcome.NotFound -> Unit
                HttpOutcome.NetworkFailure -> sawNetworkFailure = true
            }
        }

        // Step B: Search fallback via /api/search
        val searchParams = buildList {
            add("track_name=${enc(cleanTitle)}")
            if (cleanArtist.isNotEmpty()) {
                add("artist_name=${enc(cleanArtist)}")
            }
        }.joinToString("&")

        when (val searchResp = httpGet("https://lrclib.net/api/search?$searchParams")) {
            is HttpOutcome.Success -> {
                val results = parseLrclibSearchResponse(searchResp.body)
                val best = pickBestLrclibMatch(results, durationSec)
                best?.toCachedEntryOrNull("LRCLIB Search")?.let { entry ->
                    return LrclibFetchOutcome.Found(entry)
                }
                return LrclibFetchOutcome.NotFound
            }
            HttpOutcome.NotFound -> {
                return if (sawNetworkFailure) LrclibFetchOutcome.NetworkError else LrclibFetchOutcome.NotFound
            }
            HttpOutcome.NetworkFailure -> {
                return LrclibFetchOutcome.NetworkError
            }
        }
    }

    private sealed interface HttpOutcome {
        data class Success(val body: String) : HttpOutcome
        data object NotFound : HttpOutcome
        data object NetworkFailure : HttpOutcome
    }

    private fun httpGet(urlString: String): HttpOutcome {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 8000
                setRequestProperty("User-Agent", LRCLIB_USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            val code = connection.responseCode
            if (code in 200..299) {
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                HttpOutcome.Success(body)
            } else if (code == 404) {
                HttpOutcome.NotFound
            } else {
                HttpOutcome.NetworkFailure
            }
        } catch (_: Exception) {
            HttpOutcome.NetworkFailure
        } finally {
            connection?.disconnect()
        }
    }

    private fun entryToResult(entry: CachedLyricsEntry, isCachedOffline: Boolean): LyricsResult {
        if (!entry.syncedLyrics.isNullOrBlank()) {
            val parsed = parseLyricsText(
                raw = entry.syncedLyrics,
                sourceLabel = "${entry.sourceLabel} • Synced",
                isCachedOffline = isCachedOffline,
            )
            if (parsed is LyricsResult.Loaded) return parsed
        }
        if (!entry.plainLyrics.isNullOrBlank()) {
            val parsed = parseLyricsText(
                raw = entry.plainLyrics,
                sourceLabel = "Synced lyrics unavailable — showing plain lyrics",
                isCachedOffline = isCachedOffline,
            )
            if (parsed is LyricsResult.Loaded) return parsed
        }
        return LyricsResult.Unavailable(
            isInstrumental = entry.instrumental,
            networkFailed = false,
        )
    }

    private fun cacheFileFor(track: TrackEntity): File {
        val key = "${track.title.lowercase()}|${track.artist.lowercase()}|${track.album.lowercase()}|${track.durationMs / 1000L}"
        val hash = sha1(key).take(24)
        return File(cacheDir, "$hash.json")
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun findLrcInSafTree(treeUri: Uri, trackTitle: String): String? {
        val root = DocumentFile.fromTreeUri(context, treeUri) ?: return null
        val targetName = "${trackTitle.lowercase()}.lrc"
        val queue = ArrayDeque<DocumentFile>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < 200) {
            val current = queue.removeFirst()
            visited++
            val children = runCatching { current.listFiles() }.getOrNull() ?: continue
            for (child in children) {
                if (child.isDirectory) {
                    queue.add(child)
                } else {
                    val name = child.name?.lowercase() ?: continue
                    if (name == targetName) {
                        return runCatching {
                            context.contentResolver.openInputStream(child.uri)?.bufferedReader()?.use { it.readText() }
                        }.getOrNull()
                    }
                }
            }
        }
        return null
    }

    private fun extractEmbeddedId3Lyrics(uri: Uri): String? {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val header = ByteArray(10)
                if (stream.read(header) < 10) return@use null
                if (header[0] != 'I'.code.toByte() || header[1] != 'D'.code.toByte() || header[2] != '3'.code.toByte()) {
                    return@use null
                }
                val versionMajor = header[3].toInt() and 0xFF
                val tagSize = ((header[6].toInt() and 0x7F) shl 21) or
                    ((header[7].toInt() and 0x7F) shl 14) or
                    ((header[8].toInt() and 0x7F) shl 7) or
                    (header[9].toInt() and 0x7F)

                val maxRead = minOf(tagSize, 512 * 1024)
                val tagBytes = ByteArray(maxRead)
                var totalRead = 0
                while (totalRead < maxRead) {
                    val read = stream.read(tagBytes, totalRead, maxRead - totalRead)
                    if (read <= 0) break
                    totalRead += read
                }

                var pos = 0
                while (pos + 10 <= totalRead) {
                    val frameId = String(tagBytes, pos, 4, Charsets.ISO_8859_1)
                    if (frameId.all { it == '\u0000' }) break
                    val frameSize = if (versionMajor == 4) {
                        ((tagBytes[pos + 4].toInt() and 0x7F) shl 21) or
                            ((tagBytes[pos + 5].toInt() and 0x7F) shl 14) or
                            ((tagBytes[pos + 6].toInt() and 0x7F) shl 7) or
                            (tagBytes[pos + 7].toInt() and 0x7F)
                    } else {
                        ((tagBytes[pos + 4].toInt() and 0xFF) shl 24) or
                            ((tagBytes[pos + 5].toInt() and 0xFF) shl 16) or
                            ((tagBytes[pos + 6].toInt() and 0xFF) shl 8) or
                            (tagBytes[pos + 7].toInt() and 0xFF)
                    }
                    pos += 10
                    if (frameSize <= 0 || pos + frameSize > totalRead) break
                    if (frameId == "USLT" && frameSize > 4) {
                        val encodingByte = tagBytes[pos].toInt() and 0xFF
                        val charset: Charset = when (encodingByte) {
                            1, 2 -> Charsets.UTF_16
                            3 -> Charsets.UTF_8
                            else -> Charsets.ISO_8859_1
                        }
                        var textStart = pos + 4
                        if (encodingByte == 1 || encodingByte == 2) {
                            while (textStart + 1 < pos + frameSize) {
                                if (tagBytes[textStart] == 0.toByte() && tagBytes[textStart + 1] == 0.toByte()) {
                                    textStart += 2
                                    break
                                }
                                textStart += 2
                            }
                        } else {
                            while (textStart < pos + frameSize && tagBytes[textStart] != 0.toByte()) {
                                textStart++
                            }
                            if (textStart < pos + frameSize) textStart++
                        }
                        if (textStart < pos + frameSize) {
                            return@use String(tagBytes, textStart, pos + frameSize - textStart, charset).trim()
                        }
                    }
                    pos += frameSize
                }
                null
            }
        }.getOrNull()
    }

    private fun sha1(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val LRCLIB_USER_AGENT = "Offbeat/1.0 (https://github.com/offbeat-music)"
        private val lrcRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
        private val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        fun parseLyricsText(
            raw: String,
            sourceLabel: String,
            isCachedOffline: Boolean = false,
        ): LyricsResult {
            val parsedLines = mutableListOf<LyricLine>()
            var hasTimestamps = false

            raw.lines().forEach { line ->
                val trimmed = line.trim()
                if (trimmed.isEmpty()) return@forEach

                val matches = lrcRegex.findAll(trimmed).toList()
                if (matches.isNotEmpty()) {
                    val lyricBody = lrcRegex.replace(trimmed, "").trim()
                    if (lyricBody.isNotEmpty()) {
                        hasTimestamps = true
                        for (m in matches) {
                            val min = m.groupValues[1].toLongOrNull() ?: 0L
                            val sec = m.groupValues[2].toLongOrNull() ?: 0L
                            val fracStr = m.groupValues[3]
                            val fracMs = when (fracStr.length) {
                                1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                                2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                                3 -> fracStr.toLongOrNull() ?: 0L
                                else -> 0L
                            }
                            val timeMs = (min * 60_000L) + (sec * 1_000L) + fracMs
                            parsedLines.add(LyricLine(timeMs = timeMs, text = lyricBody))
                        }
                    }
                } else if (!trimmed.startsWith("[")) {
                    parsedLines.add(LyricLine(timeMs = null, text = trimmed))
                }
            }

            if (parsedLines.isEmpty()) {
                return LyricsResult.Unavailable(isInstrumental = false, networkFailed = false)
            }
            val sorted = if (hasTimestamps) parsedLines.sortedBy { it.timeMs ?: Long.MAX_VALUE } else parsedLines
            return LyricsResult.Loaded(
                lines = sorted,
                isSynced = hasTimestamps,
                sourceLabel = sourceLabel,
                isCachedOffline = isCachedOffline,
            )
        }

        fun parseLrclibSingleResponse(jsonBody: String): LrclibTrackDto? {
            return runCatching {
                json.decodeFromString<LrclibTrackDto>(jsonBody)
            }.getOrNull()
        }

        fun parseLrclibSearchResponse(jsonBody: String): List<LrclibTrackDto> {
            return runCatching {
                json.decodeFromString<List<LrclibTrackDto>>(jsonBody)
            }.getOrDefault(emptyList())
        }

        fun pickBestLrclibMatch(candidates: List<LrclibTrackDto>, targetDurationSec: Long): LrclibTrackDto? {
            if (candidates.isEmpty()) return null
            return candidates
                .filter { !it.syncedLyrics.isNullOrBlank() || !it.plainLyrics.isNullOrBlank() || it.instrumental == true }
                .minByOrNull { dto ->
                    val syncPenalty = if (!dto.syncedLyrics.isNullOrBlank()) 0 else if (!dto.plainLyrics.isNullOrBlank()) 1000 else 2000
                    val durPenalty = if (targetDurationSec > 0L && dto.duration != null) {
                        kotlin.math.abs(dto.duration - targetDurationSec).toInt()
                    } else 0
                    syncPenalty + durPenalty
                }
        }

        private fun LrclibTrackDto.toCachedEntryOrNull(source: String): CachedLyricsEntry? {
            val hasSync = !syncedLyrics.isNullOrBlank()
            val hasPlain = !plainLyrics.isNullOrBlank()
            val isInst = instrumental == true
            if (!hasSync && !hasPlain && !isInst) return null
            return CachedLyricsEntry(
                syncedLyrics = syncedLyrics?.takeIf { it.isNotBlank() },
                plainLyrics = plainLyrics?.takeIf { it.isNotBlank() },
                instrumental = isInst,
                sourceLabel = source,
                cachedAtMs = System.currentTimeMillis(),
            )
        }
    }
}
