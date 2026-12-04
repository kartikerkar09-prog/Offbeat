package com.example

import com.example.data.db.TrackEntity
import com.example.data.remote.OnlineMusicClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnlineMusicClientRobolectricTest {

    @Test
    fun parseAudiusSearchResponse_parsesFullStreamsAndUpgradesHttpArtwork() {
        val json = """
            {
              "data": [
                {
                  "id": "track99",
                  "title": "Neon Velocity",
                  "genre": "Synthwave",
                  "duration": 215,
                  "release_date": "2024-05-12T00:00:00Z",
                  "user": { "name": "Astral Rider" },
                  "artwork": { "480x480": "http://node.audius.co/art480.jpg" }
                }
              ]
            }
        """.trimIndent()

        val tracks = OnlineMusicClient.parseAudiusSearchResponse(json)
        assertEquals(1, tracks.size)
        val t = tracks.single()
        assertEquals("audius_track99", t.id)
        assertEquals("Neon Velocity", t.title)
        assertEquals("Astral Rider", t.artist)
        assertEquals("Synthwave", t.genre)
        assertEquals(215_000L, t.durationMs)
        assertEquals(2024, t.releaseYear)
        assertEquals(TrackEntity.SOURCE_AUDIUS, t.sourceType)
        assertEquals("https://node.audius.co/art480.jpg", t.artworkPath)
        assertTrue(t.streamUrl!!.startsWith("https://api.audius.co/v1/tracks/track99/stream"))
    }

    @Test
    fun parseItunesSearchResponse_upgradesArtworkResolutionAndHttps() {
        val json = """
            {
              "results": [
                {
                  "trackId": 123456,
                  "trackName": "Midnight Echo",
                  "artistName": "Pulse Runner",
                  "collectionName": "Starlight LP",
                  "primaryGenreName": "Electronic",
                  "previewUrl": "http://audio-ssl.itunes.apple.com/preview.m4a",
                  "artworkUrl100": "http://is1-ssl.mzstatic.com/image/100x100bb.jpg",
                  "releaseDate": "2023-10-01T07:00:00Z",
                  "trackTimeMillis": 195000,
                  "trackNumber": 4
                }
              ]
            }
        """.trimIndent()

        val tracks = OnlineMusicClient.parseItunesSearchResponse(json)
        assertEquals(1, tracks.size)
        val t = tracks.single()
        assertEquals("itunes_123456", t.id)
        assertEquals("Midnight Echo", t.title)
        assertEquals(TrackEntity.SOURCE_ITUNES_PREVIEW, t.sourceType)
        assertEquals(30_000L, t.durationMs)
        assertEquals("https://audio-ssl.itunes.apple.com/preview.m4a", t.streamUrl)
        assertEquals("https://is1-ssl.mzstatic.com/image/600x600bb.jpg", t.artworkPath)
        assertEquals(2023, t.releaseYear)
    }

    @Test
    fun parseArtistMetadata_parsesAudiusMusicBrainzAndWikipediaResponses() {
        val audiusUserJson = """
            {
              "data": [
                { "name": "Other Act", "bio": "Wrong match", "follower_count": 10 },
                {
                  "name": "Kavinsky",
                  "bio": "French synthwave producer.",
                  "follower_count": 48200,
                  "profile_picture": { "480x480": "http://cdn.audius.co/kavinsky.jpg" }
                }
              ]
            }
        """.trimIndent()
        val audiusParsed = OnlineMusicClient.parseAudiusUserJson(audiusUserJson, "kavinsky")
        assertNotNull(audiusParsed)
        assertEquals("French synthwave producer.", audiusParsed?.bio)
        assertEquals(48200, audiusParsed?.followerCount)
        assertEquals("https://cdn.audius.co/kavinsky.jpg", audiusParsed?.profilePictureUrl)

        val mbJson = """
            {
              "artists": [
                {
                  "name": "Kavinsky",
                  "country": "FR",
                  "area": { "name": "Paris" },
                  "life-span": { "begin": "2005-01-01" },
                  "tags": [ { "name": "synthwave" } ]
                }
              ]
            }
        """.trimIndent()
        val mbParsed = OnlineMusicClient.parseMusicBrainzArtistJson(mbJson)
        assertNotNull(mbParsed)
        assertEquals("Paris", mbParsed?.origin)
        assertEquals("Synthwave", mbParsed?.genre)
        assertEquals("2005–Present", mbParsed?.activeYears)

        val wikiJson = """
            {
              "type": "standard",
              "extract": "Vincent Belorgey, known professionally as Kavinsky, is a French musician.",
              "thumbnail": { "source": "http://upload.wikimedia.org/kavinsky.jpg" }
            }
        """.trimIndent()
        val wikiParsed = OnlineMusicClient.parseWikipediaSummaryJson(wikiJson)
        assertNotNull(wikiParsed)
        assertTrue(wikiParsed!!.extract!!.contains("Kavinsky"))
        assertEquals("https://upload.wikimedia.org/kavinsky.jpg", wikiParsed.thumbnailUrl)

        val disambigJson = """{"type":"disambiguation","extract":"May refer to"}"""
        assertNull(OnlineMusicClient.parseWikipediaSummaryJson(disambigJson))
    }
}
