package com.example.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "listen_events")
data class ListenEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "song_id") val songId: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    @ColumnInfo(name = "seconds_listened") val secondsListened: Int,
    @ColumnInfo(name = "is_qualified_play") val isQualifiedPlay: Boolean,
    @ColumnInfo(name = "date_timestamp") val dateTimestamp: Long = System.currentTimeMillis(),
)
