package com.example.data.model

import com.example.data.db.ListenEventEntity
import com.example.data.db.TrackEntity
import com.example.ui.theme.CategoryColors
import java.util.Calendar
import java.util.concurrent.TimeUnit

object WrappedCalculator {

    fun startTimestampFor(range: WrappedTimeRange, nowMs: Long = System.currentTimeMillis()): Long {
        return when (range) {
            WrappedTimeRange.LAST_30_DAYS -> nowMs - TimeUnit.DAYS.toMillis(30)
            WrappedTimeRange.THIS_YEAR -> {
                Calendar.getInstance().apply {
                    timeInMillis = nowMs
                    set(Calendar.MONTH, Calendar.JANUARY)
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            }
            WrappedTimeRange.ALL_TIME -> 0L
        }
    }

    fun compute(
        events: List<ListenEventEntity>,
        tracksById: Map<String, TrackEntity>,
        range: WrappedTimeRange,
        nowMs: Long = System.currentTimeMillis(),
    ): WrappedStats {
        val cutoff = startTimestampFor(range, nowMs)
        val filtered = events.filter { it.dateTimestamp >= cutoff && it.secondsListened > 0 }

        if (filtered.isEmpty()) {
            return WrappedStats(
                timeRange = range,
                totalMinutes = 0,
                totalSeconds = 0,
                totalPlays = 0,
                topSongs = emptyList(),
                topArtists = emptyList(),
                topGenre = "—",
                peakTimeOfDay = "—",
                longestStreakDays = 0,
                uniqueSongsCount = 0,
                uniqueArtistsCount = 0,
            )
        }

        val totalSeconds = filtered.sumOf { it.secondsListened }
        val totalMinutes = (totalSeconds / 60.0).toInt().coerceAtLeast(if (totalSeconds > 0) 1 else 0)
        val totalPlays = filtered.count { it.isQualifiedPlay }

        val topSongs = filtered
            .groupBy { it.songId }
            .map { (songId, songEvents) ->
                val sample = songEvents.first()
                val track = tracksById[songId]
                val plays = songEvents.count { it.isQualifiedPlay }
                val secs = songEvents.sumOf { it.secondsListened }
                TopSongStat(
                    songId = songId,
                    title = track?.title ?: sample.title,
                    artist = track?.artist ?: sample.artist,
                    album = track?.album ?: sample.album,
                    artworkPath = track?.artworkPath,
                    playCount = plays.coerceAtLeast(if (secs > 0) 1 else 0),
                    totalSeconds = secs,
                )
            }
            .sortedWith(compareByDescending<TopSongStat> { it.playCount }.thenByDescending { it.totalSeconds })
            .take(5)

        val artistArtworkMap = tracksById.values
            .filter { !it.artworkPath.isNullOrBlank() }
            .associate { it.artist to it.artworkPath }

        val topArtists = filtered
            .groupBy { it.artist }
            .map { (artist, artistEvents) ->
                val secs = artistEvents.sumOf { it.secondsListened }
                val plays = artistEvents.count { it.isQualifiedPlay }
                TopArtistStat(
                    artist = artist,
                    totalMinutes = (secs / 60).coerceAtLeast(if (secs > 0) 1 else 0),
                    totalSeconds = secs,
                    playCount = plays,
                    artworkPath = artistArtworkMap[artist],
                )
            }
            .sortedWith(compareByDescending<TopArtistStat> { it.totalSeconds }.thenByDescending { it.playCount })
            .take(5)

        val genreTotals = filtered
            .groupBy { it.genre.ifBlank { "Uncategorized" } }
            .mapValues { (_, list) -> list.sumOf { it.secondsListened } }

        val topGenre = genreTotals.entries
            .filter { it.key != "Uncategorized" }
            .maxByOrNull { it.value }?.key
            ?: genreTotals.maxByOrNull { it.value }?.key
            ?: "Uncategorized"

        val peakTime = computePeakTimeOfDay(filtered)
        val streak = computeLongestStreakDays(filtered)

        return WrappedStats(
            timeRange = range,
            totalMinutes = totalMinutes,
            totalSeconds = totalSeconds,
            totalPlays = totalPlays,
            topSongs = topSongs,
            topArtists = topArtists,
            topGenre = topGenre,
            peakTimeOfDay = peakTime,
            longestStreakDays = streak,
            uniqueSongsCount = filtered.map { it.songId }.distinct().size,
            uniqueArtistsCount = filtered.map { it.artist }.distinct().size,
        )
    }

    private fun computePeakTimeOfDay(events: List<ListenEventEntity>): String {
        val buckets = mutableMapOf(
            "Morning" to 0,
            "Afternoon" to 0,
            "Night" to 0,
            "Late Night" to 0,
        )
        val cal = Calendar.getInstance()
        for (event in events) {
            cal.timeInMillis = event.dateTimestamp
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            val bucket = when (hour) {
                in 5..11 -> "Morning"
                in 12..16 -> "Afternoon"
                in 17..22 -> "Night"
                else -> "Late Night"
            }
            buckets[bucket] = (buckets[bucket] ?: 0) + event.secondsListened
        }
        return buckets.maxByOrNull { it.value }?.key ?: "Night"
    }

    private fun computeLongestStreakDays(events: List<ListenEventEntity>): Int {
        if (events.isEmpty()) return 0
        val cal = Calendar.getInstance()
        val uniqueDays = events.map { event ->
            cal.timeInMillis = event.dateTimestamp
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            TimeUnit.MILLISECONDS.toDays(cal.timeInMillis)
        }.distinct().sorted()

        if (uniqueDays.isEmpty()) return 0
        var best = 1
        var current = 1
        for (i in 1 until uniqueDays.size) {
            if (uniqueDays[i] == uniqueDays[i - 1] + 1L) {
                current++
                if (current > best) best = current
            } else {
                current = 1
            }
        }
        return best
    }
}

object LibraryAggregator {

    fun buildDailyMixes(
        tracks: List<TrackEntity>,
        events: List<ListenEventEntity>,
    ): List<DailyMix> {
        if (tracks.isEmpty()) return emptyList()

        val artistPlayWeights = events.groupBy { it.artist }
            .mapValues { (_, list) -> list.sumOf { it.secondsListened } }

        val byArtist = tracks.groupBy { it.artist }
            .entries
            .sortedWith(
                compareByDescending<Map.Entry<String, List<TrackEntity>>> { artistPlayWeights[it.key] ?: 0 }
                    .thenByDescending { it.value.size }
            )

        val mixes = mutableListOf<DailyMix>()
        val usedTrackIds = HashSet<String>()

        // Mixes centered on top artists/genres
        val chunkedArtists = byArtist.chunked(2).take(4)
        chunkedArtists.forEachIndexed { index, group ->
            val primaryTracks = group.flatMap { it.value }.distinctBy { it.id }
            val genrePool = primaryTracks.map { it.genre }.distinct()
            val extraTracks = tracks.filter {
                it.id !in primaryTracks.map { p -> p.id } &&
                    (it.genre in genrePool || primaryTracks.size < 8)
            }.take(12)

            val mixTracks = (primaryTracks + extraTracks).distinctBy { it.id }.take(25)
            if (mixTracks.isNotEmpty()) {
                usedTrackIds.addAll(mixTracks.map { it.id })
                val artistNames = group.map { it.key }.distinct().joinToString(", ")
                val cover = mixTracks.firstOrNull { !it.artworkPath.isNullOrBlank() }?.artworkPath
                mixes.add(
                    DailyMix(
                        id = "daily_mix_${index + 1}",
                        title = "Daily Mix ${index + 1}",
                        subtitle = if (mixTracks.size > primaryTracks.size) "$artistNames and more" else artistNames,
                        accentColor = CategoryColors[index % CategoryColors.size],
                        tracks = mixTracks,
                        coverArtworkPath = cover,
                    )
                )
            }
        }

        // If library has genres not covered yet, add a Discovery / Genre mix
        val remaining = tracks.filter { it.id !in usedTrackIds }
        if (remaining.isNotEmpty() && mixes.size < 5) {
            val topGenre = remaining.groupBy { it.genre }.maxByOrNull { it.value.size }?.key ?: "Local"
            mixes.add(
                DailyMix(
                    id = "daily_mix_${mixes.size + 1}",
                    title = "Daily Mix ${mixes.size + 1}",
                    subtitle = "$topGenre deep cuts from your device",
                    accentColor = CategoryColors[mixes.size % CategoryColors.size],
                    tracks = remaining.take(25),
                    coverArtworkPath = remaining.firstOrNull { !it.artworkPath.isNullOrBlank() }?.artworkPath,
                )
            )
        }

        return mixes
    }

    fun buildQuickAccess(
        likedCount: Int,
        albums: List<AlbumSummary>,
        playlists: List<PlaylistWithMeta>,
        events: List<ListenEventEntity>,
    ): List<QuickAccessItem> {
        val result = mutableListOf<QuickAccessItem>()
        result.add(QuickAccessItem.LikedSongs(likedCount))

        val albumScores = events.groupBy { it.album }
            .mapValues { (_, list) -> list.sumOf { it.secondsListened } }

        val rankedAlbums = albums
            .sortedWith(
                compareByDescending<AlbumSummary> { albumScores[it.name] ?: 0 }
                    .thenByDescending { it.tracks.size }
            )
            .map { QuickAccessItem.AlbumShortcut(it) }

        val playlistShortcuts = playlists
            .filter { it.tracks.isNotEmpty() }
            .map { QuickAccessItem.PlaylistShortcut(it) }

        // Interleave top playlists and top albums up to 5 extra shortcuts (6 total)
        val combined = (playlistShortcuts.take(2) + rankedAlbums).distinctBy { it.id }
        for (item in combined) {
            if (result.size >= 6) break
            result.add(item)
        }

        // Fill remaining if playlists were empty
        for (item in rankedAlbums) {
            if (result.size >= 6) break
            if (result.none { it.id == item.id }) result.add(item)
        }
        return result
    }
}
