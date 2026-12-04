package com.example

import com.example.data.db.ListenEventEntity
import com.example.data.db.TrackEntity
import com.example.data.model.GlowColorHelpers
import com.example.data.model.LibraryAggregator
import com.example.data.model.WrappedCalculator
import com.example.data.model.WrappedTimeRange
import com.example.data.preferences.AccountDataVault
import com.example.data.preferences.AccountVaultSnapshot
import com.example.data.preferences.BackupImportResult
import com.example.data.preferences.LocalAccountManager
import com.example.data.preferences.LocalAccountManager.Companion.toHex
import com.example.data.preferences.SonicPassBackupManager
import com.example.data.preferences.VaultListenEvent
import com.example.data.preferences.VaultPlaylist
import com.example.data.preferences.VaultPreferences
import com.example.data.remote.OnlineMusicClient
import com.example.data.scanner.LyricsLoader
import com.example.data.scanner.LyricsResult
import com.example.service.StartupSoundPlayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.math.abs

class OffbeatWrappedAndLyricsTest {

    private fun track(
        id: String,
        title: String,
        artist: String,
        album: String,
        genre: String = "Electronic",
    ) = TrackEntity(
        id = id,
        uriString = "content://media/external/audio/media/$id",
        title = title,
        artist = artist,
        album = album,
        genre = genre,
        durationMs = 180_000L,
    )

    @Test
    fun wrappedCalculator_computesTopSongsArtistsStreakAndPeakTime() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 20, 21, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val day1Night = cal.timeInMillis
        val day2Night = day1Night + TimeUnit.DAYS.toMillis(1)
        val day3Night = day1Night + TimeUnit.DAYS.toMillis(2)
        val day5Morning = day1Night + TimeUnit.DAYS.toMillis(4) - TimeUnit.HOURS.toMillis(12)

        val tracks = listOf(
            track("1", "Night Drive", "Kavinsky", "OutRun", "Synthwave"),
            track("2", "Midnight City", "M83", "Hurry Up", "Electronic"),
            track("3", "Resonance", "HOME", "Odyssey", "Synthwave"),
        ).associateBy { it.id }

        val events = listOf(
            ListenEventEntity(songId = "1", title = "Night Drive", artist = "Kavinsky", album = "OutRun", genre = "Synthwave", secondsListened = 120, isQualifiedPlay = true, dateTimestamp = day1Night),
            ListenEventEntity(songId = "1", title = "Night Drive", artist = "Kavinsky", album = "OutRun", genre = "Synthwave", secondsListened = 90, isQualifiedPlay = true, dateTimestamp = day2Night),
            ListenEventEntity(songId = "2", title = "Midnight City", artist = "M83", album = "Hurry Up", genre = "Electronic", secondsListened = 150, isQualifiedPlay = true, dateTimestamp = day3Night),
            ListenEventEntity(songId = "3", title = "Resonance", artist = "HOME", album = "Odyssey", genre = "Synthwave", secondsListened = 20, isQualifiedPlay = false, dateTimestamp = day5Morning),
        )

        val stats = WrappedCalculator.compute(
            events = events,
            tracksById = tracks,
            range = WrappedTimeRange.ALL_TIME,
            nowMs = day5Morning + 10_000L,
        )

        assertTrue(stats.hasData)
        assertEquals(3, stats.totalPlays)
        assertEquals(6, stats.totalMinutes) // 380 / 60 = 6
        assertEquals("Night Drive", stats.topSongs.first().title)
        assertEquals(2, stats.topSongs.first().playCount)
        assertEquals("Kavinsky", stats.topArtists.first().artist)
        assertEquals("Synthwave", stats.topGenre)
        assertEquals("Night", stats.peakTimeOfDay)
        assertEquals(3, stats.longestStreakDays)
    }

    @Test
    fun wrappedCalculator_filtersLast30DaysCorrectly() {
        val now = 1_800_000_000_000L
        val oldTimestamp = now - TimeUnit.DAYS.toMillis(45)
        val recentTimestamp = now - TimeUnit.DAYS.toMillis(5)

        val events = listOf(
            ListenEventEntity(songId = "1", title = "Old Track", artist = "Artist A", album = "Album A", genre = "Rock", secondsListened = 300, isQualifiedPlay = true, dateTimestamp = oldTimestamp),
            ListenEventEntity(songId = "2", title = "Recent Track", artist = "Artist B", album = "Album B", genre = "Pop", secondsListened = 120, isQualifiedPlay = true, dateTimestamp = recentTimestamp),
        )

        val recentStats = WrappedCalculator.compute(
            events = events,
            tracksById = emptyMap(),
            range = WrappedTimeRange.LAST_30_DAYS,
            nowMs = now,
        )

        assertEquals(1, recentStats.totalPlays)
        assertEquals("Recent Track", recentStats.topSongs.single().title)
        assertEquals("Pop", recentStats.topGenre)
    }

    @Test
    fun libraryAggregator_buildsDailyMixesFromLocalTracks() {
        val tracks = listOf(
            track("1", "Track 1", "Artist A", "Album 1", "Phonk"),
            track("2", "Track 2", "Artist A", "Album 1", "Phonk"),
            track("3", "Track 3", "Artist B", "Album 2", "Rock"),
            track("4", "Track 4", "Artist C", "Album 3", "Jazz"),
        )
        val mixes = LibraryAggregator.buildDailyMixes(tracks, emptyList())
        assertTrue(mixes.isNotEmpty())
        assertEquals("Daily Mix 1", mixes.first().title)
        assertTrue(mixes.first().tracks.isNotEmpty())
    }

    @Test
    fun lyricsLoader_parsesMultiTimestampLrcAndSortsChronologically() {
        val raw = """
            [ar:Test Artist]
            [ti:Test Song]
            [00:12.50][00:45.2]Chorus line
            [00:05.100]First line
            [00:20.00]Second line
        """.trimIndent()

        val result = LyricsLoader.parseLyricsText(raw, "Local .lrc file", isCachedOffline = true)
        assertTrue(result is LyricsResult.Loaded)
        val loaded = result as LyricsResult.Loaded
        assertTrue(loaded.isSynced)
        assertTrue(loaded.isCachedOffline)
        assertEquals("Local .lrc file", loaded.sourceLabel)
        assertEquals(4, loaded.lines.size)
        assertEquals(5_100L, loaded.lines[0].timeMs)
        assertEquals("First line", loaded.lines[0].text)
        assertEquals(12_500L, loaded.lines[1].timeMs)
        assertEquals("Chorus line", loaded.lines[1].text)
        assertEquals(20_000L, loaded.lines[2].timeMs)
        assertEquals(45_200L, loaded.lines[3].timeMs)
    }

    @Test
    fun lyricsLoader_parsesPlainLyricsAsUnsynced() {
        val raw = """
            Line one without timestamps
            Line two without timestamps
        """.trimIndent()

        val result = LyricsLoader.parseLyricsText(raw, "Synced lyrics unavailable — showing plain lyrics")
        assertTrue(result is LyricsResult.Loaded)
        val loaded = result as LyricsResult.Loaded
        assertFalse(loaded.isSynced)
        assertEquals(2, loaded.lines.size)
        assertNull(loaded.lines[0].timeMs)
        assertEquals("Line one without timestamps", loaded.lines[0].text)
    }

    @Test
    fun lyricsLoader_returnsUnavailableForHeaderOnlyOrEmptyLrc() {
        val raw = """
            [ar:Artist Only]
            [ti:Title Only]
            [00:10.00]
        """.trimIndent()

        val result = LyricsLoader.parseLyricsText(raw, "Local .lrc file")
        assertTrue(result is LyricsResult.Unavailable)
        val unavailable = result as LyricsResult.Unavailable
        assertFalse(unavailable.isInstrumental)
        assertFalse(unavailable.networkFailed)
    }

    @Test
    fun lyricsLoader_parsesLrclibResponsesAndPicksBestSyncedMatch() {
        val singleJson = """
            {
              "id": 42,
              "trackName": "Midnight Drift",
              "artistName": "Neon Pulse",
              "duration": 182.0,
              "instrumental": false,
              "plainLyrics": "Plain version",
              "syncedLyrics": "[00:01.00]Synced version"
            }
        """.trimIndent()

        val single = LyricsLoader.parseLrclibSingleResponse(singleJson)
        assertNotNull(single)
        assertEquals(42L, single?.id)
        assertEquals("[00:01.00]Synced version", single?.syncedLyrics)

        val searchJson = """
            [
              {
                "id": 1,
                "trackName": "Midnight Drift",
                "duration": 180.0,
                "instrumental": false,
                "plainLyrics": "Plain match",
                "syncedLyrics": null
              },
              {
                "id": 2,
                "trackName": "Midnight Drift",
                "duration": 210.0,
                "instrumental": false,
                "plainLyrics": null,
                "syncedLyrics": "[00:02.00]Farther duration synced"
              },
              {
                "id": 3,
                "trackName": "Midnight Drift",
                "duration": 181.0,
                "instrumental": false,
                "plainLyrics": null,
                "syncedLyrics": "[00:02.00]Closest duration synced"
              }
            ]
        """.trimIndent()

        val candidates = LyricsLoader.parseLrclibSearchResponse(searchJson)
        assertEquals(3, candidates.size)
        val best = LyricsLoader.pickBestLrclibMatch(candidates, targetDurationSec = 180L)
        assertNotNull(best)
        assertEquals(3L, best?.id)
    }

    @Test
    fun startupSoundPlayer_synthesizesPadAndSyncedChimeWithoutClipping() {
        val pcm = StartupSoundPlayer.generateStartupPcm()
        assertTrue(pcm.size > 50_000)

        // Pad portion (~0.5s..1.3s) should be soft ambient sound, chime portion (~1.5s..2.0s) stronger
        val padPeak = pcm.slice(12_000 until 28_000).maxOf { abs(it.toInt()) }
        val chimePeak = pcm.slice(32_000 until 45_000).maxOf { abs(it.toInt()) }
        val tailSample = abs(pcm.last().toInt())

        assertTrue("Expected audible pad swell", padPeak > 2_000)
        assertTrue("Expected stronger chime peak on icon lock", chimePeak > padPeak)
        assertTrue("Expected clean fade to near zero at tail", tailSample < 200)
    }

    @Test
    fun localAccountManager_hashesAndVerifiesPasswordsWithSaltedPbkdf2() {
        val saltA = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16)
        val saltB = byteArrayOf(16, 15, 14, 13, 12, 11, 10, 9, 8, 7, 6, 5, 4, 3, 2, 1)

        val hashA = LocalAccountManager.pbkdf2HmacSha256("offbeat123", saltA).toHex()
        val hashB = LocalAccountManager.pbkdf2HmacSha256("offbeat123", saltB).toHex()

        assertFalse(hashA == hashB)
        assertTrue(LocalAccountManager.verifyPassword("offbeat123", saltA.toHex(), hashA))
        assertFalse(LocalAccountManager.verifyPassword("wrongpass", saltA.toHex(), hashA))
        assertEquals("user@example.com", LocalAccountManager.normalizeUsername("  User@Example.COM "))
        assertEquals("sky_cool_guy", LocalAccountManager.normalizeUsername(" @Sky_Cool_Guy "))
    }

    @Test
    fun accountDataVault_mergesGuestDataIntoSonicPassWithoutDuplicates() {
        val guestVault = AccountVaultSnapshot(
            likedTrackTimestamps = mapOf("track_a" to 2_000L, "track_b" to 3_000L),
            playlists = listOf(
                VaultPlaylist(
                    name = "Late Night Drive",
                    createdAt = 1_000L,
                    updatedAt = 2_500L,
                    trackIds = listOf("track_b", "track_c"),
                ),
                VaultPlaylist(
                    name = "Guest Chill",
                    createdAt = 1_200L,
                    updatedAt = 1_200L,
                    trackIds = listOf("track_a"),
                ),
            ),
            listenEvents = listOf(
                VaultListenEvent("track_a", "Song A", "Artist 1", "Alb", "Synthwave", 120, true, 5_000L),
                VaultListenEvent("track_b", "Song B", "Artist 2", "Alb", "Electronic", 95, true, 6_000L),
            ),
            preferences = VaultPreferences(demoModeEnabled = true, lowEndModeOverride = true, startupSoundEnabled = false),
        )

        val targetVault = AccountVaultSnapshot(
            likedTrackTimestamps = mapOf("track_a" to 1_500L, "track_d" to 1_800L),
            playlists = listOf(
                VaultPlaylist(
                    name = "late night drive",
                    createdAt = 900L,
                    updatedAt = 1_100L,
                    trackIds = listOf("track_d", "track_b"),
                )
            ),
            listenEvents = listOf(
                VaultListenEvent("track_a", "Song A", "Artist 1", "Alb", "Synthwave", 120, true, 5_000L),
            ),
            preferences = VaultPreferences(demoModeEnabled = null, lowEndModeOverride = false, startupSoundEnabled = true),
        )

        val merged = AccountDataVault.mergeGuestIntoTarget(guestVault, targetVault)

        assertEquals(3, merged.likedTrackTimestamps.size)
        assertEquals(2_000L, merged.likedTrackTimestamps["track_a"])
        assertEquals(3_000L, merged.likedTrackTimestamps["track_b"])
        assertEquals(1_800L, merged.likedTrackTimestamps["track_d"])

        assertEquals(2, merged.playlists.size)
        val drivePl = merged.playlists.first { it.name.equals("Late Night Drive", ignoreCase = true) }
        assertEquals(listOf("track_d", "track_b", "track_c"), drivePl.trackIds)
        assertEquals(2_500L, drivePl.updatedAt)

        assertEquals(2, merged.listenEvents.size)
        assertEquals(true, merged.preferences.demoModeEnabled)
        assertEquals(false, merged.preferences.lowEndModeOverride)
        assertFalse(merged.preferences.startupSoundEnabled)
    }

    @Test
    fun glowColorHelpers_parsesAndFormatsHexRgbAccurately() {
        val parsed = GlowColorHelpers.parseHexRgb("#1DB954")
        assertNotNull(parsed)
        assertEquals(0xFF1DB954.toInt(), parsed)
        assertEquals("#1DB954", GlowColorHelpers.formatHexRgb(parsed!!))

        val parsedNoHash = GlowColorHelpers.parseHexRgb(" 00f0ff ")
        assertEquals(0xFF00F0FF.toInt(), parsedNoHash)
        assertEquals("#00F0FF", GlowColorHelpers.formatHexRgb(parsedNoHash!!))

        assertNull(GlowColorHelpers.parseHexRgb("#123"))
        assertNull(GlowColorHelpers.parseHexRgb("ZZZZZZ"))
    }

    @Test
    fun libraryAggregator_buildsSmartMixesWithExpectedCategories() {
        val tracks = listOf(
            track("1", "Midnight Chill", "Kavinsky", "OutRun", "Synthwave").copy(isLiked = true, dateAddedSec = 500L),
            track("2", "Lo-Fi Sunset", "Nujabes", "Modal Soul", "Lo-Fi Beats").copy(dateAddedSec = 900L),
            track("3", "Neon Bass", "M83", "Hurry Up", "Electronic").copy(dateAddedSec = 700L),
        )
        val events = listOf(
            ListenEventEntity(songId = "3", title = "Neon Bass", artist = "M83", album = "Hurry Up", genre = "Electronic", secondsListened = 240, isQualifiedPlay = true, dateTimestamp = 10_000L),
            ListenEventEntity(songId = "1", title = "Midnight Chill", artist = "Kavinsky", album = "OutRun", genre = "Synthwave", secondsListened = 90, isQualifiedPlay = true, dateTimestamp = 5_000L),
        )

        val smart = LibraryAggregator.buildSmartMixes(tracks, events)
        assertEquals(4, smart.size)
        assertTrue(smart.all { it.isSmartMix })
        val titles = smart.map { it.title }
        assertTrue("On Repeat" in titles)
        assertTrue("Recently Added" in titles)
        assertTrue("Forgotten Favorites" in titles)
        assertTrue("Late Night Chill" in titles)
        assertEquals("3", smart.first { it.title == "On Repeat" }.tracks.first().id)
        assertEquals("2", smart.first { it.title == "Recently Added" }.tracks.first().id)
    }

    @Test
    fun wrappedCalculator_computesVibeListeningAgeGenreBreakdownAndFanTier() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 20, 23, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val ts = cal.timeInMillis
        val tracks = listOf(
            track("1", "Nightcall", "Kavinsky", "OutRun", "Synthwave").copy(releaseYear = 2010),
            track("2", "Turbo", "Kavinsky", "OutRun", "Synthwave").copy(releaseYear = 2010),
            track("3", "Ambient Rain", "Biosphere", "Substrata", "Ambient").copy(releaseYear = 1997),
        ).associateBy { it.id }

        val events = listOf(
            ListenEventEntity(songId = "1", title = "Nightcall", artist = "Kavinsky", album = "OutRun", genre = "Synthwave", secondsListened = 220, isQualifiedPlay = true, dateTimestamp = ts),
            ListenEventEntity(songId = "2", title = "Turbo", artist = "Kavinsky", album = "OutRun", genre = "Synthwave", secondsListened = 120, isQualifiedPlay = true, dateTimestamp = ts + 60_000L),
            ListenEventEntity(songId = "3", title = "Ambient Rain", artist = "Biosphere", album = "Substrata", genre = "Ambient", secondsListened = 60, isQualifiedPlay = true, dateTimestamp = ts + 120_000L),
        )

        val stats = WrappedCalculator.compute(events, tracks, WrappedTimeRange.ALL_TIME, nowMs = ts + 200_000L)
        assertEquals("Late Night", stats.peakTimeOfDay)
        assertEquals("Midnight Analog Dreamer", stats.soundStatusVibe)
        assertTrue(stats.listeningAge in 20..45)
        assertTrue(stats.listeningAgeReason.isNotBlank())
        assertEquals(2, stats.genreBreakdown.size)
        assertEquals("Synthwave", stats.genreBreakdown.first().genre)
        assertEquals("Nightcall", stats.topArtistTopTrackTitle)
        assertEquals("Top 0.5% Superfan", stats.topArtistFanTier)
    }

    @Test
    fun sonicPassBackupManager_roundTripsValidJsonAndRejectsCorruptInput() {
        val vault = AccountVaultSnapshot(
            likedTrackTimestamps = mapOf("demo_1" to 1_700_000_000L),
            playlists = listOf(
                VaultPlaylist(
                    name = "Night Grid",
                    createdAt = 100L,
                    updatedAt = 200L,
                    trackIds = listOf("demo_1", "demo_2"),
                    coverGradientId = "emerald",
                    coverBadge = "⚡",
                )
            ),
        )

        val encoded = SonicPassBackupManager.encodeBackupJson("Sky Listener", "sky_cool_guy", vault)
        val parsed = SonicPassBackupManager.parseAndValidateBackup(encoded)
        assertTrue(parsed is BackupImportResult.Success)
        val envelope = (parsed as BackupImportResult.Success).envelope
        assertEquals("Sky Listener", envelope.displayName)
        assertEquals("sky_cool_guy", envelope.username)
        assertEquals(1_700_000_000L, envelope.vault.likedTrackTimestamps["demo_1"])
        assertEquals("emerald", envelope.vault.playlists.single().coverGradientId)
        assertEquals("⚡", envelope.vault.playlists.single().coverBadge)

        assertTrue(SonicPassBackupManager.parseAndValidateBackup("") is BackupImportResult.Error)
        assertTrue(SonicPassBackupManager.parseAndValidateBackup("{not valid json") is BackupImportResult.Error)
        assertTrue(
            SonicPassBackupManager.parseAndValidateBackup("""{"schemaVersion":99,"username":"test"}""")
                is BackupImportResult.Error
        )
    }
}
