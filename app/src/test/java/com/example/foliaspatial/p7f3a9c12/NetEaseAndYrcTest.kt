package com.example.foliaspatial.p7f3a9c12

import com.example.foliaspatial.p7f3a9c12.lyrics.YrcParser
import com.example.foliaspatial.p7f3a9c12.sources.netease.NetEaseStandaloneClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NetEaseAndYrcTest {

    @Test
    fun parseYrc_skipsJsonMetaAndAlignsTranslationAndRomanization() {
        val yrc = """
            {"t":0,"c":[{"tx":"作词: "},{"tx":"测试"}]}
            [12000,3200](12000,400,0)夜(12400,500,0)空(12900,800,0)最(13700,700,0)亮
            [16000,2800](16000,600,0)的(16600,900,0)星(17500,1300,0)辰
        """.trimIndent()

        val tlyric = """
            [00:12.35]The brightest in the night sky
            [00:16.70]The stars above
            [00:40.00]Unmatched far line
        """.trimIndent()

        val romalrc = """
            [00:12:120]ye kong zui liang
            [00:15.950]de xing chen
        """.trimIndent()

        val (lines, isWordByWord) = YrcParser.parseNetEaseLyrics(
            yrc = yrc,
            lrc = null,
            tlyric = tlyric,
            romalrc = romalrc,
            durationMs = 200_000L,
        )

        assertTrue(isWordByWord)
        assertEquals(2, lines.size)

        val first = lines[0]
        assertEquals(12_000L, first.startMs)
        assertEquals(15_200L, first.endMs)
        assertEquals("夜空最亮", first.text)
        assertEquals(4, first.syllables.size)
        assertEquals("夜", first.syllables[0].text)
        assertEquals(12_000L, first.syllables[0].startMs)
        assertEquals(12_400L, first.syllables[0].endMs)
        assertEquals("The brightest in the night sky", first.translation)
        assertEquals("ye kong zui liang", first.phonetic)

        val second = lines[1]
        assertEquals(16_000L, second.startMs)
        assertEquals(18_800L, second.endMs)
        assertEquals("的星辰", second.text)
        assertEquals(3, second.syllables.size)
        assertEquals("The stars above", second.translation)
        assertEquals("de xing chen", second.phonetic)
    }

    @Test
    fun parseNetEaseLyrics_respectsAlignmentTolerance() {
        val yrc = "[10000,2000](10000,1000,0)你(11000,1000,0)好"
        val tlyric = "[00:10.90]Too far translation"
        val romalrc = "[00:10.85]Within tolerance"

        val (lines, isWordByWord) = YrcParser.parseNetEaseLyrics(
            yrc = yrc,
            lrc = null,
            tlyric = tlyric,
            romalrc = romalrc,
        )

        assertTrue(isWordByWord)
        assertEquals(1, lines.size)
        assertNull(lines[0].translation)
        assertEquals("Within tolerance", lines[0].phonetic)
    }

    @Test
    fun parseNetEaseLyrics_fallsBackToLrcWhenYrcBlank() {
        val lrc = """
            [00:05.00]第一行歌词
            [00:10.50]第二行歌词
        """.trimIndent()
        val tlyric = """
            [00:05.10]First line
            [00:10.60]Second line
        """.trimIndent()

        val (lines, isWordByWord) = YrcParser.parseNetEaseLyrics(
            yrc = "   ",
            lrc = lrc,
            tlyric = tlyric,
            durationMs = 60_000L,
        )

        assertEquals(2, lines.size)
        assertEquals("第一行歌词", lines[0].text)
        assertEquals("First line", lines[0].translation)
        assertEquals("第二行歌词", lines[1].text)
        assertEquals("Second line", lines[1].translation)
        assertFalse(isWordByWord)
    }

    @Test
    fun parseLrcTimeMap_supportsDotAndColonFractions() {
        val parsed = YrcParser.parseLrcTimeMap(
            """
            {"meta":"ignore"}
            [ti:Sample]
            [01:02.34]Dot centiseconds
            [01:05:678]Colon milliseconds
            """.trimIndent()
        )
        assertEquals(2, parsed.size)
        assertEquals(62_340L to "Dot centiseconds", parsed[0])
        assertEquals(65_678L to "Colon milliseconds", parsed[1])
    }

    @Test
    fun encryptEapiParams_producesDeterministicUppercaseAesBlockHex() {
        val apiPath = "/api/song/lyric/v1"
        val json = """{"id":186016,"lv":0,"tv":0,"yv":0,"rv":0}"""

        val encrypted1 = NetEaseStandaloneClient.encryptEapiParams(apiPath, json)
        val encrypted2 = NetEaseStandaloneClient.encryptEapiParams(apiPath, json)

        assertNotNull(encrypted1)
        assertTrue(encrypted1.isNotEmpty())
        assertEquals(encrypted1, encrypted2)
        assertEquals(0, encrypted1.length % 32)
        assertTrue(encrypted1.matches(Regex("^[0-9A-F]+$")))
    }
}
