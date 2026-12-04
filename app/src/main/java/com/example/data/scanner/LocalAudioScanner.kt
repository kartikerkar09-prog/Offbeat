package com.example.data.scanner

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import com.example.data.db.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

class LocalAudioScanner(private val context: Context) {

    companion object {
        val SUPPORTED_EXTENSIONS = setOf("mp3", "flac", "m4a", "aac", "wav")
        private val SUPPORTED_MIME_PREFIXES = setOf(
            "audio/mpeg",
            "audio/mp3",
            "audio/flac",
            "audio/x-flac",
            "audio/mp4",
            "audio/aac",
            "audio/x-aac",
            "audio/wav",
            "audio/x-wav",
            "audio/vnd.wave",
        )
    }

    private val artCacheDir: File by lazy {
        File(context.cacheDir, "album_art").apply { mkdirs() }
    }

    fun hasMediaPermission(): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun scanAllLocalAudio(safFolderUris: Set<String>): List<TrackEntity> = withContext(Dispatchers.IO) {
        val results = LinkedHashMap<String, TrackEntity>()
        val seenPathsOrUris = HashSet<String>()

        if (hasMediaPermission()) {
            scanMediaStore(results, seenPathsOrUris)
        }

        for (uriStr in safFolderUris) {
            runCatching {
                val treeUri = Uri.parse(uriStr)
                val rootDoc = DocumentFile.fromTreeUri(context, treeUri)
                if (rootDoc != null && rootDoc.exists()) {
                    scanDocumentTree(rootDoc, results, seenPathsOrUris)
                }
            }
        }

        results.values.sortedBy { it.title.lowercase() }
    }

    private fun scanMediaStore(
        results: MutableMap<String, TrackEntity>,
        seenKeys: MutableSet<String>,
    ) {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            @Suppress("DEPRECATION")
            add(MediaStore.Audio.Media.DATA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.GENRE)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.DURATION} > 1000"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
            val durationCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
            val trackCol = cursor.getColumnIndex(MediaStore.Audio.Media.TRACK)
            val dateCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
            val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
            val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
            val nameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
            @Suppress("DEPRECATION")
            val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
            } else -1

            while (cursor.moveToNext()) {
                val mediaId = cursor.getLong(idCol)
                val displayName = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                val filePath = if (dataCol >= 0) cursor.getString(dataCol) else null
                val mimeType = if (mimeCol >= 0) cursor.getString(mimeCol) else null

                if (!isSupportedAudio(displayName, filePath, mimeType)) continue

                val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, mediaId)
                val dedupKey = filePath ?: contentUri.toString()
                if (!seenKeys.add(dedupKey)) continue

                val msTitle = if (titleCol >= 0) cursor.getString(titleCol) else null
                val msArtist = if (artistCol >= 0) cursor.getString(artistCol) else null
                val msAlbum = if (albumCol >= 0) cursor.getString(albumCol) else null
                val msAlbumId = if (albumIdCol >= 0) cursor.getLong(albumIdCol) else -1L
                val msDuration = if (durationCol >= 0) cursor.getLong(durationCol) else 0L
                val msTrack = if (trackCol >= 0) cursor.getInt(trackCol) else 0
                val msDateAdded = if (dateCol >= 0) cursor.getLong(dateCol) else 0L
                val msSize = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
                val msGenre = if (genreCol >= 0) cursor.getString(genreCol) else null

                val fallbackTitle = displayName.substringBeforeLast('.').ifBlank { "Unknown Track" }
                val extracted = extractMetadata(
                    uri = contentUri,
                    fallbackTitle = msTitle?.takeIf { it.isNotBlank() } ?: fallbackTitle,
                    fallbackArtist = cleanArtist(msArtist),
                    fallbackAlbum = cleanAlbum(msAlbum),
                    fallbackGenre = cleanGenre(msGenre),
                    fallbackDurationMs = msDuration,
                    fallbackTrackNo = normalizeTrackNumber(msTrack),
                    mediaStoreAlbumId = msAlbumId,
                )

                val trackId = "ms_$mediaId"
                results[trackId] = TrackEntity(
                    id = trackId,
                    uriString = contentUri.toString(),
                    filePath = filePath,
                    title = extracted.title,
                    artist = extracted.artist,
                    album = extracted.album,
                    genre = extracted.genre,
                    trackNumber = extracted.trackNumber,
                    durationMs = extracted.durationMs,
                    artworkPath = extracted.artworkPath,
                    dateAddedSec = msDateAdded,
                    mimeType = mimeType,
                    bitrateKbps = extracted.bitrateKbps,
                    fileSizeBytes = msSize,
                    releaseYear = extracted.releaseYear,
                )
            }
        }
    }

    private fun scanDocumentTree(
        dir: DocumentFile,
        results: MutableMap<String, TrackEntity>,
        seenKeys: MutableSet<String>,
    ) {
        val children = runCatching { dir.listFiles() }.getOrNull() ?: return
        for (child in children) {
            if (child.isDirectory) {
                scanDocumentTree(child, results, seenKeys)
            } else if (child.isFile) {
                val name = child.name.orEmpty()
                val mime = child.type
                if (!isSupportedAudio(name, null, mime)) continue
                val uri = child.uri
                if (!seenKeys.add(uri.toString())) continue

                val fallbackTitle = name.substringBeforeLast('.').ifBlank { "Unknown Track" }
                val extracted = extractMetadata(
                    uri = uri,
                    fallbackTitle = fallbackTitle,
                    fallbackArtist = "Unknown Artist",
                    fallbackAlbum = dir.name ?: "Local Folder",
                    fallbackGenre = "Uncategorized",
                    fallbackDurationMs = 0L,
                    fallbackTrackNo = 0,
                    mediaStoreAlbumId = -1L,
                )
                if (extracted.durationMs <= 1000L) continue

                val trackId = "saf_${sha1(uri.toString()).take(16)}"
                results[trackId] = TrackEntity(
                    id = trackId,
                    uriString = uri.toString(),
                    filePath = null,
                    title = extracted.title,
                    artist = extracted.artist,
                    album = extracted.album,
                    genre = extracted.genre,
                    trackNumber = extracted.trackNumber,
                    durationMs = extracted.durationMs,
                    artworkPath = extracted.artworkPath,
                    dateAddedSec = (child.lastModified() / 1000L),
                    mimeType = mime,
                    bitrateKbps = extracted.bitrateKbps,
                    fileSizeBytes = child.length(),
                    releaseYear = extracted.releaseYear,
                )
            }
        }
    }

    private data class ExtractedMetadata(
        val title: String,
        val artist: String,
        val album: String,
        val genre: String,
        val trackNumber: Int,
        val durationMs: Long,
        val artworkPath: String?,
        val bitrateKbps: Int,
        val releaseYear: Int?,
    )

    private fun extractMetadata(
        uri: Uri,
        fallbackTitle: String,
        fallbackArtist: String,
        fallbackAlbum: String,
        fallbackGenre: String,
        fallbackDurationMs: Long,
        fallbackTrackNo: Int,
        mediaStoreAlbumId: Long,
    ): ExtractedMetadata {
        val retriever = MediaMetadataRetriever()
        var title = fallbackTitle
        var artist = fallbackArtist
        var album = fallbackAlbum
        var genre = fallbackGenre
        var trackNo = fallbackTrackNo
        var durationMs = fallbackDurationMs
        var bitrateKbps = 0
        var releaseYear: Int? = null
        var embeddedArt: ByteArray? = null

        try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.trim()?.takeIf { it.isNotEmpty() }?.let { title = it }

            val rawArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)
            rawArtist?.trim()?.takeIf { it.isNotEmpty() }?.let { artist = cleanArtist(it) }

            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.trim()?.takeIf { it.isNotEmpty() }?.let { album = cleanAlbum(it) }

            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                ?.trim()?.takeIf { it.isNotEmpty() }?.let { genre = cleanGenre(it) }

            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                ?.let { raw ->
                    val parsed = raw.substringBefore('/').trim().toIntOrNull()
                    if (parsed != null && parsed > 0) trackNo = parsed
                }

            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.takeIf { it > 0 }?.let { durationMs = it }

            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                ?.toIntOrNull()?.takeIf { it > 0 }?.let { bitrateKbps = it / 1000 }

            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)
                ?.trim()?.take(4)?.toIntOrNull()?.takeIf { it in 1920..2100 }?.let { releaseYear = it }

            embeddedArt = retriever.embeddedPicture
        } catch (_: Exception) {
            // Fall back to MediaStore columns if retriever fails on a specific codec/file
        } finally {
            runCatching { retriever.release() }
        }

        val artworkPath = cacheAlbumArt(
            albumKey = "${album.lowercase()}|${artist.lowercase()}",
            embeddedBytes = embeddedArt,
            mediaStoreAlbumId = mediaStoreAlbumId,
        )

        return ExtractedMetadata(
            title = title,
            artist = artist,
            album = album,
            genre = genre,
            trackNumber = trackNo,
            durationMs = durationMs,
            artworkPath = artworkPath,
            bitrateKbps = bitrateKbps,
            releaseYear = releaseYear,
        )
    }

    private fun cacheAlbumArt(
        albumKey: String,
        embeddedBytes: ByteArray?,
        mediaStoreAlbumId: Long,
    ): String? {
        val hash = sha1(albumKey).take(20)
        val targetFile = File(artCacheDir, "$hash.jpg")
        if (targetFile.exists() && targetFile.length() > 0L) {
            return targetFile.absolutePath
        }

        if (embeddedBytes != null && embeddedBytes.isNotEmpty()) {
            val saved = saveScaledJpeg(embeddedBytes, targetFile)
            if (saved != null) return saved
        }

        if (mediaStoreAlbumId > 0L) {
            val albumArtUri = ContentUris.withAppendedId(
                Uri.parse("content://media/external/audio/albumart"),
                mediaStoreAlbumId,
            )
            val streamBytes = runCatching {
                context.contentResolver.openInputStream(albumArtUri)?.use { it.readBytes() }
            }.getOrNull()
            if (streamBytes != null && streamBytes.isNotEmpty()) {
                val saved = saveScaledJpeg(streamBytes, targetFile)
                if (saved != null) return saved
            }
        }
        return null
    }

    private fun saveScaledJpeg(bytes: ByteArray, dest: File): String? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sampleSize = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxDim / sampleSize > 600) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null
            FileOutputStream(dest).use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            bmp.recycle()
            dest.absolutePath
        }.getOrNull()
    }

    private fun isSupportedAudio(name: String, filePath: String?, mimeType: String?): Boolean {
        val ext = (filePath ?: name).substringAfterLast('.', "").lowercase()
        if (ext in SUPPORTED_EXTENSIONS) return true
        val normalizedMime = mimeType?.lowercase().orEmpty()
        return normalizedMime in SUPPORTED_MIME_PREFIXES
    }

    private fun cleanArtist(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        return if (trimmed.isEmpty() || trimmed.equals("<unknown>", ignoreCase = true)) {
            "Unknown Artist"
        } else trimmed
    }

    private fun cleanAlbum(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        return if (trimmed.isEmpty() || trimmed.equals("<unknown>", ignoreCase = true)) {
            "Unknown Album"
        } else trimmed
    }

    private fun cleanGenre(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
            .removePrefix("(")
            .substringAfter(")")
            .trim()
        return if (trimmed.isEmpty() || trimmed.equals("<unknown>", ignoreCase = true) || trimmed.all { it.isDigit() }) {
            "Uncategorized"
        } else trimmed
    }

    private fun normalizeTrackNumber(raw: Int): Int {
        if (raw <= 0) return 0
        return if (raw >= 1000) raw % 1000 else raw
    }

    private fun sha1(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
