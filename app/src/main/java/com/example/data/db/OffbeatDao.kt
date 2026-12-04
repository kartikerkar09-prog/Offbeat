package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface OffbeatDao {

    @Query("SELECT * FROM tracks ORDER BY title COLLATE NOCASE ASC")
    fun observeAllTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks")
    suspend fun getAllTracksOnce(): List<TrackEntity>

    @Query("SELECT * FROM tracks WHERE is_liked = 1 ORDER BY liked_at DESC")
    fun observeLikedTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE id = :trackId LIMIT 1")
    suspend fun getTrackById(trackId: String): TrackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTracks(tracks: List<TrackEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrack(track: TrackEntity)

    @Query("DELETE FROM tracks WHERE (id LIKE 'ms_%' OR id LIKE 'saf_%') AND id NOT IN (:validIds)")
    suspend fun deleteLocalTracksNotIn(validIds: List<String>)

    @Query("DELETE FROM tracks WHERE (id LIKE 'ms_%' OR id LIKE 'saf_%')")
    suspend fun deleteAllLocalTracks()

    @Query("DELETE FROM tracks WHERE id LIKE 'demo_%'")
    suspend fun deleteDemoTracks()

    @Query("SELECT COUNT(*) FROM tracks WHERE id NOT LIKE 'demo_%'")
    suspend fun countLocalTracks(): Int

    @Query("SELECT COUNT(*) FROM tracks WHERE id LIKE 'demo_%'")
    suspend fun countDemoTracks(): Int

    @Query("UPDATE tracks SET is_liked = :isLiked, liked_at = :likedAt WHERE id = :trackId")
    suspend fun setTrackLiked(trackId: String, isLiked: Boolean, likedAt: Long)

    @Transaction
    suspend fun replaceScannedTracks(scannedTracks: List<TrackEntity>) {
        val existing = getAllTracksOnce().associateBy { it.id }
        val merged = scannedTracks.map { fresh ->
            val old = existing[fresh.id]
            if (old != null) {
                fresh.copy(isLiked = old.isLiked, likedAt = old.likedAt)
            } else {
                fresh
            }
        }
        if (merged.isEmpty()) {
            deleteAllLocalTracks()
        } else {
            upsertTracks(merged)
            deleteLocalTracksNotIn(merged.map { it.id })
        }
    }

    // Playlists
    @Query("SELECT * FROM playlists ORDER BY updated_at DESC")
    fun observeAllPlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE id = :playlistId LIMIT 1")
    fun observePlaylist(playlistId: Long): Flow<PlaylistEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name, updated_at = :updatedAt WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: Long, name: String, updatedAt: Long = System.currentTimeMillis())

    @Query(
        """
        UPDATE playlists
        SET name = :name,
            custom_cover_path = :customCoverPath,
            cover_gradient_id = :coverGradientId,
            cover_badge = :coverBadge,
            updated_at = :updatedAt
        WHERE id = :playlistId
        """
    )
    suspend fun updatePlaylistAppearance(
        playlistId: Long,
        name: String,
        customCoverPath: String?,
        coverGradientId: String?,
        coverBadge: String?,
        updatedAt: Long = System.currentTimeMillis(),
    )

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlist_id = :playlistId")
    suspend fun deletePlaylistTrackRefs(playlistId: Long)

    @Transaction
    suspend fun deletePlaylistAndRefs(playlistId: Long) {
        deletePlaylistTrackRefs(playlistId)
        deletePlaylist(playlistId)
    }

    @Query("SELECT * FROM playlist_tracks ORDER BY playlist_id ASC, position ASC")
    fun observeAllPlaylistTrackRefs(): Flow<List<PlaylistTrackCrossRef>>

    @Query(
        """
        SELECT t.* FROM tracks t
        INNER JOIN playlist_tracks pt ON t.id = pt.track_id
        WHERE pt.playlist_id = :playlistId
        ORDER BY pt.position ASC
        """
    )
    fun observeTracksForPlaylist(playlistId: Long): Flow<List<TrackEntity>>

    @Query("SELECT * FROM playlist_tracks WHERE playlist_id = :playlistId ORDER BY position ASC")
    suspend fun getRefsForPlaylistOnce(playlistId: Long): List<PlaylistTrackCrossRef>

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_tracks WHERE playlist_id = :playlistId")
    suspend fun getMaxPositionForPlaylist(playlistId: Long): Int

    @Query("SELECT COUNT(*) FROM playlist_tracks WHERE playlist_id = :playlistId AND track_id = :trackId")
    suspend fun isTrackInPlaylist(playlistId: Long, trackId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistTrackRef(ref: PlaylistTrackCrossRef)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistTrackRefs(refs: List<PlaylistTrackCrossRef>)

    @Query("DELETE FROM playlist_tracks WHERE playlist_id = :playlistId AND track_id = :trackId")
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String)

    @Query("UPDATE playlists SET updated_at = :updatedAt WHERE id = :playlistId")
    suspend fun touchPlaylist(playlistId: Long, updatedAt: Long = System.currentTimeMillis())

    @Transaction
    suspend fun addTrackToPlaylist(playlistId: Long, trackId: String): Boolean {
        if (isTrackInPlaylist(playlistId, trackId) > 0) return false
        val nextPos = getMaxPositionForPlaylist(playlistId) + 1
        insertPlaylistTrackRef(
            PlaylistTrackCrossRef(
                playlistId = playlistId,
                trackId = trackId,
                position = nextPos,
            )
        )
        touchPlaylist(playlistId)
        return true
    }

    @Transaction
    suspend fun updatePlaylistTrackOrder(playlistId: Long, orderedTrackIds: List<String>) {
        deletePlaylistTrackRefs(playlistId)
        val now = System.currentTimeMillis()
        val refs = orderedTrackIds.mapIndexed { index, trackId ->
            PlaylistTrackCrossRef(
                playlistId = playlistId,
                trackId = trackId,
                position = index,
                addedAt = now,
            )
        }
        if (refs.isNotEmpty()) {
            insertPlaylistTrackRefs(refs)
        }
        touchPlaylist(playlistId, now)
    }

    // Listen events for OffBeat Wrapped & Home stats
    @Insert
    suspend fun insertListenEvent(event: ListenEventEntity): Long

    @Insert
    suspend fun insertListenEvents(events: List<ListenEventEntity>)

    @Query("SELECT COUNT(*) FROM listen_events WHERE song_id LIKE 'demo_%'")
    suspend fun countDemoListenEvents(): Int

    @Query("DELETE FROM listen_events WHERE song_id LIKE 'demo_%'")
    suspend fun deleteDemoListenEvents()

    @Query("SELECT * FROM listen_events ORDER BY date_timestamp DESC")
    fun observeAllListenEvents(): Flow<List<ListenEventEntity>>

    @Query("SELECT * FROM listen_events ORDER BY date_timestamp DESC")
    suspend fun getAllListenEventsOnce(): List<ListenEventEntity>

    @Query("SELECT * FROM listen_events WHERE date_timestamp >= :sinceTimestamp ORDER BY date_timestamp DESC")
    fun observeListenEventsSince(sinceTimestamp: Long): Flow<List<ListenEventEntity>>

    @Query("SELECT * FROM playlists ORDER BY updated_at DESC")
    suspend fun getAllPlaylistsOnce(): List<PlaylistEntity>

    @Query("SELECT * FROM playlist_tracks ORDER BY playlist_id ASC, position ASC")
    suspend fun getAllPlaylistTrackRefsOnce(): List<PlaylistTrackCrossRef>

    @Query("UPDATE tracks SET is_liked = 0, liked_at = 0 WHERE is_liked = 1")
    suspend fun clearAllTrackLikes()

    @Query("DELETE FROM playlist_tracks")
    suspend fun clearAllPlaylistTrackRefs()

    @Query("DELETE FROM playlists")
    suspend fun clearAllPlaylists()

    @Query("DELETE FROM listen_events")
    suspend fun clearAllListenEvents()

    @Query("SELECT * FROM followed_artists ORDER BY followed_at DESC")
    fun observeFollowedArtists(): Flow<List<FollowedArtistEntity>>

    @Query("SELECT * FROM followed_artists ORDER BY followed_at DESC")
    suspend fun getFollowedArtistsOnce(): List<FollowedArtistEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFollowedArtist(artist: FollowedArtistEntity)

    @Query("DELETE FROM followed_artists WHERE artist_name = :artistName")
    suspend fun unfollowArtist(artistName: String)

    @Query("DELETE FROM followed_artists")
    suspend fun clearAllFollowedArtists()

    @Transaction
    suspend fun clearUserWorkspaceData() {
        clearAllTrackLikes()
        clearAllPlaylistTrackRefs()
        clearAllPlaylists()
        clearAllListenEvents()
        clearAllFollowedArtists()
    }
}
