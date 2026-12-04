package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface OffbeatRoute {
    @Serializable
    data object Home : OffbeatRoute

    @Serializable
    data object Search : OffbeatRoute

    @Serializable
    data object Library : OffbeatRoute

    @Serializable
    data object Wrapped : OffbeatRoute

    @Serializable
    data object LikedSongsDetail : OffbeatRoute

    @Serializable
    data class AlbumDetail(val albumName: String, val artistName: String) : OffbeatRoute

    @Serializable
    data class ArtistDetail(val artistName: String) : OffbeatRoute

    @Serializable
    data class GenreDetail(val genreName: String) : OffbeatRoute

    @Serializable
    data class DailyMixDetail(val mixId: String) : OffbeatRoute

    @Serializable
    data class PlaylistDetail(val playlistId: Long) : OffbeatRoute

    @Serializable
    data object About : OffbeatRoute
}
