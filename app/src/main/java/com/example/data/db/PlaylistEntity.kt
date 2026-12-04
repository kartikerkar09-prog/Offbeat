package com.example.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "custom_cover_path") val customCoverPath: String? = null,
    @ColumnInfo(name = "cover_gradient_id") val coverGradientId: String? = null,
    @ColumnInfo(name = "cover_badge") val coverBadge: String? = null,
)
