package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.data.db.PlaylistEntity
import com.example.data.db.TrackEntity

data class AlbumSummary(
    val name: String,
    val artist: String,
    val artworkPath: String?,
    val tracks: List<TrackEntity>,
) {
    val totalDurationMs: Long get() = tracks.sumOf { it.durationMs }
}

data class ArtistSummary(
    val name: String,
    val artworkPath: String?,
    val tracks: List<TrackEntity>,
    val albumCount: Int,
)

data class GenreCategory(
    val genre: String,
    val tracks: List<TrackEntity>,
    val color: Color,
    val sampleArtworkPath: String?,
)

data class DailyMix(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentColor: Color,
    val tracks: List<TrackEntity>,
    val coverArtworkPath: String?,
    val isSmartMix: Boolean = false,
)

data class PlaylistWithMeta(
    val playlist: PlaylistEntity,
    val tracks: List<TrackEntity>,
) {
    val coverArtworkPath: String?
        get() = playlist.customCoverPath?.takeIf { it.isNotBlank() }
            ?: tracks.firstOrNull { !it.artworkPath.isNullOrBlank() }?.artworkPath
}

sealed class QuickAccessItem {
    abstract val id: String
    abstract val title: String

    data class LikedSongs(val count: Int) : QuickAccessItem() {
        override val id: String = "liked_songs"
        override val title: String = "Liked Songs"
    }

    data class AlbumShortcut(
        val album: AlbumSummary,
    ) : QuickAccessItem() {
        override val id: String = "album_${album.name}_${album.artist}"
        override val title: String = album.name
    }

    data class PlaylistShortcut(
        val playlistWithMeta: PlaylistWithMeta,
    ) : QuickAccessItem() {
        override val id: String = "playlist_${playlistWithMeta.playlist.id}"
        override val title: String = playlistWithMeta.playlist.name
    }
}

enum class WrappedTimeRange(val label: String) {
    LAST_30_DAYS("Last 30 Days"),
    THIS_YEAR("This Year"),
    ALL_TIME("All Time"),
}

data class TopSongStat(
    val songId: String,
    val title: String,
    val artist: String,
    val album: String,
    val artworkPath: String?,
    val playCount: Int,
    val totalSeconds: Int,
)

data class TopArtistStat(
    val artist: String,
    val totalMinutes: Int,
    val totalSeconds: Int,
    val playCount: Int,
    val artworkPath: String?,
)

data class GenreShareStat(
    val genre: String,
    val percent: Int,
    val totalSeconds: Int,
)

data class WrappedStats(
    val timeRange: WrappedTimeRange,
    val totalMinutes: Int,
    val totalSeconds: Int,
    val totalPlays: Int,
    val topSongs: List<TopSongStat>,
    val topArtists: List<TopArtistStat>,
    val topGenre: String,
    val peakTimeOfDay: String,
    val longestStreakDays: Int,
    val uniqueSongsCount: Int,
    val uniqueArtistsCount: Int,
    val soundStatusVibe: String = "Off-Grid Explorer",
    val listeningAge: Int = 24,
    val listeningAgeReason: String = "Balanced modern & classic cuts",
    val genreBreakdown: List<GenreShareStat> = emptyList(),
    val topArtistTopTrackTitle: String? = null,
    val topArtistFanTier: String = "Top 1% Listener",
) {
    val hasData: Boolean get() = totalSeconds > 0
}
