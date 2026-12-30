package com.example.foliaspatial.p7f3a9c12

import com.example.foliaspatial.p7f3a9c12.sources.FoliaStageBridgeClient
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StageAndLyricBridgeTest {

    @Test
    fun parseDesktopLyricApiJson_convertsSecondsWordsAndTranslation() {
        val sample = """
            {
              "offset": 0,
              "clipStartMs": 0,
              "wordByWord": true,
              "lines": [
                {
                  "text": "風の名前",
                  "startTime": 0.0,
                  "endTime": 8.702,
                  "words": [
                    {"text": "風", "startTime": 0.0, "endTime": 0.621},
                    {"text": "の", "startTime": 0.622, "endTime": 0.932},
                    {"text": "名", "startTime": 0.932, "endTime": 1.242}
                  ],
                  "translation": "风的名字",
                  "romanization": "kaze no namae",
                  "backgroundVocals": [
                    {"text": "(ah)", "startTime": 1.0, "endTime": 2.0}
                  ]
                }
              ]
            }
        """.trimIndent()

        val lines = FoliaStageBridgeClient.parseDesktopLyricApiJson(sample)
        assertEquals(1, lines.size)
        val line = lines[0]
        assertEquals("風の名前", line.text)
        assertEquals(0L, line.startMs)
        assertEquals(8702L, line.endMs)
        assertEquals(3, line.syllables.size)
        assertEquals(622L, line.syllables[1].startMs)
        assertEquals(932L, line.syllables[1].endMs)
        assertEquals("风的名字", line.translation)
        assertEquals("kaze no namae", line.phonetic)
        assertEquals("(ah)", line.backingText)
    }

    @Test
    fun parseDesktopLyricApiJson_handlesNullPayload() {
        assertTrue(FoliaStageBridgeClient.parseDesktopLyricApiJson("null").isEmpty())
        assertTrue(FoliaStageBridgeClient.parseDesktopLyricApiJson("").isEmpty())
    }

    @Test
    fun parseSnapshot_handlesPartialPlaybackUpdatedEvent() {
        val json = JSONObject(
            """
            {
              "event": "PLAYBACK_UPDATED",
              "playerState": "PAUSED",
              "positionMs": 42500,
              "durationMs": 215000
            }
            """.trimIndent(),
        )
        val snap = FoliaStageBridgeClient.parseSnapshot(json, "PLAYBACK_UPDATED")
        assertNull(snap.track)
        assertFalse(snap.hasTrackField)
        assertEquals(false, snap.isPlaying)
        assertEquals(42500L, snap.positionMs)
        assertEquals(215000L, snap.durationMs)
    }

    @Test
    fun parseSnapshot_handlesTrackChangedWithoutPosition() {
        val json = JSONObject(
            """
            {
              "event": "TRACK_CHANGED",
              "playerState": "PLAYING",
              "current": {
                "id": "12345",
                "source": "netease",
                "title": "風の名前",
                "artist": "MIMI",
                "album": "Single",
                "durationMs": 190000,
                "coverUrl": "https://example.com/c.jpg"
              }
            }
            """.trimIndent(),
        )
        val snap = FoliaStageBridgeClient.parseSnapshot(json, "TRACK_CHANGED")
        assertNotNull(snap.track)
        assertTrue(snap.hasTrackField)
        assertEquals("netease:12345", snap.track?.id)
        assertEquals("FOLIA · NETEASE", snap.track?.providerLabel)
        assertEquals(true, snap.isPlaying)
        assertEquals(0L, snap.positionMs)
        assertEquals(190000L, snap.durationMs)
    }

    @Test
    fun resolveLyricApiCandidates_mapsPortsCorrectly() {
        val direct = FoliaStageBridgeClient.resolveLyricApiCandidates("http://127.0.0.1:32107")
        assertEquals(listOf("http://127.0.0.1:32109/v1/lyric"), direct)

        val relay = FoliaStageBridgeClient.resolveLyricApiCandidates("http://192.168.1.100:32117")
        assertEquals(
            listOf("http://192.168.1.100:32117/v1/lyric", "http://192.168.1.100:32109/v1/lyric"),
            relay,
        )
    }
}
