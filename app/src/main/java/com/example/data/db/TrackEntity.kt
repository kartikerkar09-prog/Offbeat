package com.example.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "uri_string") val uriString: String,
    @ColumnInfo(name = "file_path") val filePath: String? = null,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    @ColumnInfo(name = "track_number") val trackNumber: Int = 0,
    @ColumnInfo(name = "duration_ms") val durationMs: Long = 0L,
    @ColumnInfo(name = "artwork_path") val artworkPath: String? = null,
    @ColumnInfo(name = "date_added_sec") val dateAddedSec: Long = 0L,
    @ColumnInfo(name = "is_liked") val isLiked: Boolean = false,
    @ColumnInfo(name = "liked_at") val likedAt: Long = 0L,
    @ColumnInfo(name = "mime_type") val mimeType: String? = null,
    @ColumnInfo(name = "bitrate_kbps") val bitrateKbps: Int = 0,
    @ColumnInfo(name = "file_size_bytes") val fileSizeBytes: Long = 0L,
)
