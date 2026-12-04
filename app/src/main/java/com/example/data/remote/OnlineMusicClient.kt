package com.example.data.remote

import android.content.Context
import android.net.Uri
import com.example.data.db.TrackEntity
import com.example.data.model.ArtistProfileInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

data class OnlineSearchResult(
    val tracks: List<TrackEntity>,
    val errorMessage: String? = null,
)

object OnlineMusicClient {

    private const val CONNECT_TIMEOUT_MS = 6_500
    private const val READ_TIMEOUT_MS = 8_500
    private const val MAX_OFFLINE_AUDIO_BYTES = 60L * 1024L * 1024L

    private val jsonCodec = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun upgradeToHttps(rawUrl: String?): String? {
        val trimmed = rawUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) -> "https://" + trimmed.substring(7)
            else -> null
        }
    }

    suspend fun searchOnlineTracks(query: String): OnlineSearchResult = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            return@withContext OnlineSearchResult(emptyList())
        }

        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        coroutineScope {
            val audiusDeferred = async {
                runCatching {
                    val url = "https://api.audius.co/v1/tracks/search?query=$encoded&app_name=Offbeat"
                    val body = fetchString(url) ?: return@runCatching emptyList()
                    parseAudiusSearchResponse(body)
                }.getOrDefault(emptyList())
            }
            val itunesDeferred = async {
                runCatching {
                    val url = "https://itunes.apple.com/search?term=$encoded&media=music&entity=song&limit=25"
                    val body = fetchString(url) ?: return@runCatching emptyList()
                    parseItunesSearchResponse(body)
                }.getOrDefault(emptyList())
            }

            val audius = audiusDeferred.await()
            val itunes = itunesDeferred.await()
            val merged = deduplicateTracks(audius + itunes)
            val err = if (merged.isEmpty()) "No online tracks matched or network unavailable." else null
            OnlineSearchResult(tracks = merged, errorMessage = err)
        }
    }

    suspend fun downloadAndCacheTrack(context: Context, track: TrackEntity): TrackEntity? = withContext(Dispatchers.IO) {
        val remoteUrl = upgradeToHttps(track.streamUrl ?: track.uriString) ?: return@withContext null
        runCatching {
            val cacheDir = File(context.filesDir, "offline_cache").apply { mkdirs() }
            val baseCanonical = cacheDir.canonicalPath + File.separator
            val safeKey = sha1(track.id + "|" + remoteUrl).take(24)
            val ext = if (track.sourceType == TrackEntity.SOURCE_ITUNES_PREVIEW) "m4a" else "mp3"
            val targetFile = File(cacheDir, "offbeat_$safeKey.$ext")
            if (!targetFile.canonicalPath.startsWith(baseCanonical)) return@runCatching null

            if (!targetFile.exists() || targetFile.length() < 1024L) {
                val conn = (URL(remoteUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "OffbeatMusicPlayer/1.0")
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) return@runCatching null
                    val tempFile = File(cacheDir, "offbeat_$safeKey.tmp")
                    if (!tempFile.canonicalPath.startsWith(baseCanonical)) return@runCatching null
                    var total = 0L
                    conn.inputStream.use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buf = ByteArray(16_384)
                            while (true) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                total += read
                                if (total > MAX_OFFLINE_AUDIO_BYTES) {
                                    tempFile.delete()
                                    return@runCatching null
                                }
                                output.write(buf, 0, read)
                            }
                        }
                    }
                    if (tempFile.length() < 1024L) {
                        tempFile.delete()
                        return@runCatching null
                    }
                    tempFile.renameTo(targetFile)
                } finally {
                    conn.disconnect()
                }
            }

            val cachedId = "cached_${sha1(track.id).take(16)}"
            track.copy(
                id = cachedId,
                uriString = Uri.fromFile(targetFile).toString(),
                filePath = targetFile.absolutePath,
                sourceType = TrackEntity.SOURCE_LOCAL_CACHED,
                streamUrl = remoteUrl,
                fileSizeBytes = targetFile.length(),
                dateAddedSec = System.currentTimeMillis() / 1000L,
            )
        }.getOrNull()
    }

    suspend fun fetchArtistProfile(
        context: Context,
        artistName: String,
        localTracks: List<TrackEntity>,
        isFollowed: Boolean,
    ): ArtistProfileInfo = withContext(Dispatchers.IO) {
        val cleanName = artistName.trim().ifBlank { "Unknown Artist" }
        val cacheDir = File(context.filesDir, "artist_cache").apply { mkdirs() }
        val baseCanonical = cacheDir.canonicalPath + File.separator
        val cacheFile = File(cacheDir, "${sha1(cleanName.lowercase()).take(20)}.json")

        val localSample = buildLocalFallbackArtistProfile(cleanName, localTracks, isFollowed)

        if (cacheFile.canonicalPath.startsWith(baseCanonical) && cacheFile.exists()) {
            val cached = runCatching {
                jsonCodec.decodeFromString<ArtistProfileInfo>(cacheFile.readText())
            }.getOrNull()
            if (cached != null) {
                return@withContext cached.copy(
                    isFollowed = isFollowed,
                    imageUrl = cached.imageUrl ?: localSample.imageUrl,
                )
            }
        }

        val encoded = URLEncoder.encode(cleanName, "UTF-8")
        val enriched = coroutineScope {
            val audiusDef = async {
                runCatching {
                    val body = fetchString("https://api.audius.co/v1/users/search?query=$encoded&app_name=Offbeat")
                    body?.let { parseAudiusUserJson(it, cleanName) }
                }.getOrNull()
            }
            val mbDef = async {
                runCatching {
                    val body = fetchString("https://musicbrainz.org/ws/2/artist/?query=artist:$encoded&fmt=json&limit=1")
                    body?.let { parseMusicBrainzArtistJson(it) }
                }.getOrNull()
            }
            val wikiDef = async {
                runCatching {
                    val slug = URLEncoder.encode(cleanName.replace(' ', '_'), "UTF-8")
                    val body = fetchString("https://en.wikipedia.org/api/rest_v1/page/summary/$slug")
                    body?.let { parseWikipediaSummaryJson(it) }
                }.getOrNull()
            }

            val audius = audiusDef.await()
            val mb = mbDef.await()
            val wiki = wikiDef.await()

            val mergedBio = audius?.bio?.takeIf { it.isNotBlank() }
                ?: wiki?.extract?.takeIf { it.isNotBlank() }
                ?: localSample.bio

            val mergedImage = upgradeToHttps(audius?.profilePictureUrl)
                ?: upgradeToHttps(wiki?.thumbnailUrl)
                ?: localSample.imageUrl

            val mergedGenre = mb?.genre?.takeIf { it.isNotBlank() } ?: localSample.genre
            val mergedOrigin = mb?.origin?.takeIf { it.isNotBlank() } ?: localSample.origin
            val mergedYears = mb?.activeYears?.takeIf { it.isNotBlank() } ?: localSample.activeYears
            val mergedFollowers = (audius?.followerCount ?: 0).coerceAtLeast(localSample.followersCount)
            val sourceLabel = when {
                audius != null && wiki != null -> "Audius + Wikipedia"
                audius != null -> "Audius Artist Profile"
                wiki != null -> "Wikipedia Artist Bio"
                mb != null -> "MusicBrainz"
                else -> "Offbeat Local Archive"
            }

            ArtistProfileInfo(
                name = cleanName,
                bio = mergedBio,
                imageUrl = mergedImage,
                genre = mergedGenre,
                origin = mergedOrigin,
                activeYears = mergedYears,
                followersCount = mergedFollowers,
                sourceLabel = sourceLabel,
                isFollowed = isFollowed,
            )
        }

        if (cacheFile.canonicalPath.startsWith(baseCanonical) && enriched.sourceLabel != "Offbeat Local Archive") {
            runCatching { cacheFile.writeText(jsonCodec.encodeToString(enriched)) }
        }
        enriched
    }

    fun buildLocalFallbackArtistProfile(
        artistName: String,
        localTracks: List<TrackEntity>,
        isFollowed: Boolean,
    ): ArtistProfileInfo {
        val matching = localTracks.filter { it.artist.equals(artistName, ignoreCase = true) }
        val genres = matching.map { it.genre }.filter { it.isNotBlank() && it != "Uncategorized" }.distinct()
        val albumCount = matching.map { it.album }.distinct().size
        val years = matching.mapNotNull { it.releaseYear }.sorted()
        val yearSpan = when {
            years.isEmpty() -> "Active"
            years.first() == years.last() -> "${years.first()}–Present"
            else -> "${years.first()}–${years.last()}"
        }
        val genreText = genres.take(2).joinToString(" • ").ifBlank { "Independent" }
        val trackWord = if (matching.size == 1) "track" else "tracks"
        val albumWord = if (albumCount == 1) "release" else "releases"
        val bio = if (matching.isNotEmpty()) {
            "$artistName is featured in your Offbeat collection with ${matching.size} $trackWord across $albumCount $albumWord, blending $genreText textures."
        } else {
            "$artistName — featured artist in the Offbeat sound universe."
        }
        return ArtistProfileInfo(
            name = artistName,
            bio = bio,
            imageUrl = matching.firstOrNull { !it.artworkPath.isNullOrBlank() }?.artworkPath,
            genre = genreText,
            origin = "Off-Grid Archive",
            activeYears = yearSpan,
            followersCount = (matching.size * 1_420 + 850),
            sourceLabel = "Offbeat Local Archive",
            isFollowed = isFollowed,
        )
    }

    private fun fetchString(urlString: String): String? {
        val safeUrl = upgradeToHttps(urlString) ?: return null
        val conn = (URL(safeUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "OffbeatMusicPlayer/1.0 (https://offbeat.local)")
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun deduplicateTracks(list: List<TrackEntity>): List<TrackEntity> {
        val seen = HashSet<String>()
        val out = ArrayList<TrackEntity>(list.size)
        for (item in list) {
            val key = "${item.title.lowercase().trim()}|${item.artist.lowercase().trim()}"
            if (seen.add(key)) {
                out.add(item)
            }
        }
        return out
    }

    private fun sha1(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    data class AudiusArtistParsed(
        val bio: String?,
        val profilePictureUrl: String?,
        val followerCount: Int,
    )

    data class MusicBrainzArtistParsed(
        val origin: String?,
        val genre: String?,
        val activeYears: String?,
    )

    data class WikipediaSummaryParsed(
        val extract: String?,
        val thumbnailUrl: String?,
    )

    private fun JsonObject.str(key: String): String? =
        (this[key])?.let { runCatching { it.jsonPrimitive.contentOrNull }.getOrNull() }?.trim()

    fun parseAudiusSearchResponse(rawJson: String): List<TrackEntity> {
        return runCatching {
            val root = jsonCodec.parseToJsonElement(rawJson).jsonObject
            val data = root["data"] as? JsonArray ?: return emptyList()
            val out = mutableListOf<TrackEntity>()
            for (elem in data) {
                val item = elem as? JsonObject ?: continue
                val id = item.str("id")?.takeIf { it.isNotEmpty() } ?: continue
                val title = item.str("title")?.takeIf { it.isNotEmpty() } ?: continue
                val user = item["user"] as? JsonObject
                val artist = user?.str("name")?.takeIf { it.isNotEmpty() } ?: "Independent Artist"
                val genre = item.str("genre")?.takeIf { it.isNotEmpty() } ?: "Electronic"
                val durationSec = item["duration"]?.let { runCatching { it.jsonPrimitive.intOrNull }.getOrNull() } ?: 0
                val artworkObj = item["artwork"] as? JsonObject
                val artwork = upgradeToHttps(
                    artworkObj?.str("480x480")?.takeIf { it.isNotBlank() }
                        ?: artworkObj?.str("150x150")?.takeIf { it.isNotBlank() }
                )
                val releaseDate = item.str("release_date")?.take(4)?.toIntOrNull()
                val streamUrl = "https://api.audius.co/v1/tracks/$id/stream?app_name=Offbeat"
                out.add(
                    TrackEntity(
                        id = "audius_$id",
                        uriString = streamUrl,
                        filePath = null,
                        title = title,
                        artist = artist,
                        album = "Audius Stream",
                        genre = genre,
                        trackNumber = 0,
                        durationMs = (durationSec.coerceAtLeast(1) * 1000L),
                        artworkPath = artwork,
                        dateAddedSec = System.currentTimeMillis() / 1000L,
                        mimeType = "audio/mpeg",
                        releaseYear = releaseDate,
                        sourceType = TrackEntity.SOURCE_AUDIUS,
                        streamUrl = streamUrl,
                    )
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    fun parseItunesSearchResponse(rawJson: String): List<TrackEntity> {
        return runCatching {
            val root = jsonCodec.parseToJsonElement(rawJson).jsonObject
            val results = root["results"] as? JsonArray ?: return emptyList()
            val out = mutableListOf<TrackEntity>()
            for (elem in results) {
                val item = elem as? JsonObject ?: continue
                val trackId = item["trackId"]?.let { runCatching { it.jsonPrimitive.longOrNull }.getOrNull() } ?: 0L
                if (trackId <= 0L) continue
                val previewUrl = upgradeToHttps(item.str("previewUrl")) ?: continue
                val title = item.str("trackName")?.takeIf { it.isNotEmpty() } ?: continue
                val artist = item.str("artistName")?.takeIf { it.isNotEmpty() } ?: "Unknown Artist"
                val album = item.str("collectionName")?.takeIf { it.isNotEmpty() } ?: "Single"
                val genre = item.str("primaryGenreName")?.takeIf { it.isNotEmpty() } ?: "Pop"
                val rawArt = upgradeToHttps(item.str("artworkUrl100"))
                val highResArt = rawArt?.replace("100x100bb", "600x600bb")
                val year = item.str("releaseDate")?.take(4)?.toIntOrNull()
                val durationMs = (item["trackTimeMillis"]?.let { runCatching { it.jsonPrimitive.longOrNull }.getOrNull() } ?: 30_000L)
                    .coerceAtLeast(15_000L)
                val trackNumber = item["trackNumber"]?.let { runCatching { it.jsonPrimitive.intOrNull }.getOrNull() } ?: 0
                out.add(
                    TrackEntity(
                        id = "itunes_$trackId",
                        uriString = previewUrl,
                        filePath = null,
                        title = title,
                        artist = artist,
                        album = album,
                        genre = genre,
                        trackNumber = trackNumber,
                        durationMs = durationMs.coerceAtMost(30_000L),
                        artworkPath = highResArt,
                        dateAddedSec = System.currentTimeMillis() / 1000L,
                        mimeType = "audio/mp4",
                        releaseYear = year,
                        sourceType = TrackEntity.SOURCE_ITUNES_PREVIEW,
                        streamUrl = previewUrl,
                    )
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    fun parseAudiusUserJson(rawJson: String, targetName: String): AudiusArtistParsed? {
        return runCatching {
            val data = jsonCodec.parseToJsonElement(rawJson).jsonObject["data"] as? JsonArray ?: return null
            if (data.isEmpty()) return null
            var chosen = data[0] as? JsonObject ?: return null
            for (elem in data) {
                val cand = elem as? JsonObject ?: continue
                if (cand.str("name").equals(targetName, ignoreCase = true)) {
                    chosen = cand
                    break
                }
            }
            val picObj = chosen["profile_picture"] as? JsonObject
            val picUrl = upgradeToHttps(
                picObj?.str("480x480")?.takeIf { it.isNotBlank() }
                    ?: picObj?.str("150x150")?.takeIf { it.isNotBlank() }
            )
            val followers = chosen["follower_count"]?.let { runCatching { it.jsonPrimitive.intOrNull }.getOrNull() } ?: 0
            AudiusArtistParsed(
                bio = chosen.str("bio")?.takeIf { it.isNotBlank() },
                profilePictureUrl = picUrl,
                followerCount = followers,
            )
        }.getOrNull()
    }

    fun parseMusicBrainzArtistJson(rawJson: String): MusicBrainzArtistParsed? {
        return runCatching {
            val artists = jsonCodec.parseToJsonElement(rawJson).jsonObject["artists"] as? JsonArray ?: return null
            if (artists.isEmpty()) return null
            val first = artists[0] as? JsonObject ?: return null
            val area = (first["area"] as? JsonObject)?.str("name")?.takeIf { it.isNotBlank() }
            val country = first.str("country")?.takeIf { it.isNotBlank() }
            val origin = area ?: country
            val tags = (first["tags"] as? JsonArray).orEmpty()
            val topTag = tags
                .mapNotNull { (it as? JsonObject)?.str("name")?.takeIf { n -> n.isNotBlank() } }
                .firstOrNull()
                ?.replaceFirstChar { it.uppercase() }
            val lifeSpan = first["life-span"] as? JsonObject
            val begin = lifeSpan?.str("begin")?.take(4)?.takeIf { it.isNotBlank() }
            val end = lifeSpan?.str("end")?.take(4)?.takeIf { it.isNotBlank() }
            val years = when {
                begin != null && end != null -> "$begin–$end"
                begin != null -> "$begin–Present"
                else -> null
            }
            MusicBrainzArtistParsed(
                origin = origin,
                genre = topTag,
                activeYears = years,
            )
        }.getOrNull()
    }

    fun parseWikipediaSummaryJson(rawJson: String): WikipediaSummaryParsed? {
        return runCatching {
            val obj = jsonCodec.parseToJsonElement(rawJson).jsonObject
            if (obj.str("type") == "disambiguation") return null
            val extract = obj.str("extract")?.takeIf { it.isNotBlank() }
            val thumb = (obj["thumbnail"] as? JsonObject)?.str("source")?.takeIf { it.isNotBlank() }
            if (extract == null && thumb == null) return null
            WikipediaSummaryParsed(extract = extract, thumbnailUrl = upgradeToHttps(thumb))
        }.getOrNull()
    }
}
