package com.example.foliaspatial.p7f3a9c12

import com.example.foliaspatial.p7f3a9c12.lyrics.KrcDecryptor
import com.example.foliaspatial.p7f3a9c12.lyrics.LyricParser
import com.example.foliaspatial.p7f3a9c12.lyrics.LyricSanitizer
import com.example.foliaspatial.p7f3a9c12.model.LyricLine
import com.example.foliaspatial.p7f3a9c12.model.LyricSyllable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricParityV12Test {

    @Test
    fun parsesNestedAmllTtmlDuetAgentsAndWordByWordBackingSpansWithoutLeadLeakage() {
        val ttml = """
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata">
              <head>
                <metadata>
                  <ttm:agent type="person" xml:id="v1"/>
                  <ttm:agent type="person" xml:id="v2"/>
                </metadata>
              </head>
              <body>
                <div>
                  <p begin="00:10.000" end="00:15.000" ttm:agent="v1">
                    <span begin="00:10.000" end="00:11.000">主</span><span begin="00:11.000" end="00:12.000">唱</span>
                    <span ttm:role="x-bg"><span begin="00:12.200" end="00:13.000">(和</span><span begin="00:13.000" end="00:14.200">声)</span><span ttm:role="x-translation">和声翻译不应污染</span><span ttm:role="x-roman">he sheng</span></span>
                    <span ttm:role="x-translation">第一句翻译</span>
                    <span ttm:role="x-roman">zhu chang</span>
                  </p>
                  <p begin="00:13.500" end="00:18.000" ttm:agent="v2">
                    <span begin="00:13.500" end="00:14.500">对</span><span begin="00:14.500" end="00:15.600">唱</span>
                    <span ttm:role="x-bg">(<span begin="00:15.800" end="00:16.400">soft</span> <span begin="00:16.400" end="00:17.500">echo</span>)</span>
                    <span ttm:role="x-translation">第二句对唱翻译</span>
                  </p>
                  <p begin="00:19.000" end="00:23.000" agent="v1">
                    <span begin="00:19.000" end="00:20.500">回望</span>
                    <span ttm:role="x-bg" begin="00:20.800" end="00:22.400">（远方）</span>
                  </p>
                </div>
              </body>
            </tt>
        """.trimIndent()

        val lines = LyricParser.parse(ttml, durationMs = 30_000L)
        assertEquals(3, lines.size)

        // Line 0: v1 with nested multi-span x-bg + nested bg translation/roman ignored
        val line0 = lines[0]
        assertEquals("v1", line0.agentId)
        assertEquals(10_000L, line0.startMs)
        assertEquals(15_000L, line0.endMs)
        assertEquals("主唱", line0.text)
        assertEquals(
            listOf(
                LyricSyllable("主", 10_000L, 11_000L),
                LyricSyllable("唱", 11_000L, 12_000L),
            ),
            line0.syllables,
        )
        assertEquals("和声", line0.backingText)
        assertEquals(
            listOf(
                LyricSyllable("和", 12_200L, 13_000L),
                LyricSyllable("声", 13_000L, 14_200L),
            ),
            line0.backingSyllables,
        )
        assertEquals("第一句翻译", line0.translation)
        assertEquals("zhu chang", line0.phonetic)

        // Line 1: v2 overlapping duet line with outer parens + inline space between English bg spans
        val line1 = lines[1]
        assertEquals("v2", line1.agentId)
        assertEquals(13_500L, line1.startMs)
        assertEquals(18_000L, line1.endMs)
        assertEquals("对唱", line1.text)
        assertEquals(
            listOf(
                LyricSyllable("对", 13_500L, 14_500L),
                LyricSyllable("唱", 14_500L, 15_600L),
            ),
            line1.syllables,
        )
        assertEquals("soft echo", line1.backingText)
        assertEquals(
            listOf(
                LyricSyllable("soft ", 15_800L, 16_400L),
                LyricSyllable("echo", 16_400L, 17_500L),
            ),
            line1.backingSyllables,
        )
        assertEquals("第二句对唱翻译", line1.translation)

        // Line 2: x-bg with its own begin/end timestamps and no inner <span> tags synthesizes backingSyllables
        val line2 = lines[2]
        assertEquals("v1", line2.agentId)
        assertEquals("回望", line2.text)
        assertEquals("远方", line2.backingText)
        assertEquals(2, line2.backingSyllables.size)
        assertEquals("远", line2.backingSyllables[0].text)
        assertEquals(20_800L, line2.backingSyllables[0].startMs)
        assertEquals("方", line2.backingSyllables[1].text)
        assertEquals(22_400L, line2.backingSyllables[1].endMs)
    }

    @Test
    fun splitsTrailingParenthesizedBackingSyllablesAcrossYrcQrcElrcAndKrc() {
        // 1. YRC with trailing parenthesized word-by-word backing vocals
        val yrc = "[1000,4000](1000,500,0)夜(1500,500,0)风(2000,600,0)吹 (2800,500,0)(吹(3300,700,0)过)"
        val yrcLines = LyricParser.parse(yrc)
        assertEquals(1, yrcLines.size)
        assertEquals("夜风吹", yrcLines[0].text)
        assertEquals("吹过", yrcLines[0].backingText)
        assertEquals(
            listOf(
                LyricSyllable("夜", 1_000L, 1_500L),
                LyricSyllable("风", 1_500L, 2_000L),
                LyricSyllable("吹", 2_000L, 2_600L),
            ),
            yrcLines[0].syllables,
        )
        assertEquals(
            listOf(
                LyricSyllable("吹", 2_800L, 3_300L),
                LyricSyllable("过", 3_300L, 4_000L),
            ),
            yrcLines[0].backingSyllables,
        )

        // 2. QRC with trailing parenthesized word-by-word backing vocals (note `唱)(2800,700)` must auto-detect as QRC!)
        val qrc = "[1000,4000]主(1000,500)唱(1500,600) (伴(2300,500)唱)(2800,700)"
        assertEquals("QRC", LyricParser.detectFormat(qrc))
        val qrcLines = LyricParser.parse(qrc)
        assertEquals(1, qrcLines.size)
        assertEquals("主唱", qrcLines[0].text)
        assertEquals("伴唱", qrcLines[0].backingText)
        assertEquals(
            listOf(
                LyricSyllable("主", 1_000L, 1_500L),
                LyricSyllable("唱", 1_500L, 2_100L),
            ),
            qrcLines[0].syllables,
        )
        assertEquals(
            listOf(
                LyricSyllable("伴", 2_300L, 2_800L),
                LyricSyllable("唱", 2_800L, 3_500L),
            ),
            qrcLines[0].backingSyllables,
        )

        // 3. ELRC with trailing full-width parenthesized backing vocals
        val elrc = "[00:02.00]<00:02.00>星<00:02.60>海 <00:03.40>（回<00:04.00>响）"
        val elrcLines = LyricParser.parse(elrc)
        assertEquals(1, elrcLines.size)
        assertEquals("星海", elrcLines[0].text)
        assertEquals("回响", elrcLines[0].backingText)
        assertEquals(2, elrcLines[0].syllables.size)
        assertEquals(LyricSyllable("星", 2_000L, 2_600L), elrcLines[0].syllables[0])
        assertEquals(LyricSyllable("海", 2_600L, 3_400L), elrcLines[0].syllables[1])
        assertEquals(2, elrcLines[0].backingSyllables.size)
        assertEquals("回", elrcLines[0].backingSyllables[0].text)
        assertEquals(3_400L, elrcLines[0].backingSyllables[0].startMs)
        assertEquals(4_000L, elrcLines[0].backingSyllables[0].endMs)
        assertEquals("响", elrcLines[0].backingSyllables[1].text)
        assertEquals(4_000L, elrcLines[0].backingSyllables[1].startMs)

        // 4. KRC with trailing parenthesized backing vocals via KrcDecryptor
        val krc = "[1000,3200]<0,500,0>星<500,600,0>海 <1300,800,0>(回<2100,1100,0>响)"
        val krcLines = KrcDecryptor.parseKrcText(krc, durationMs = 10_000L)
        assertEquals(1, krcLines.size)
        assertEquals("星海", krcLines[0].text)
        assertEquals("回响", krcLines[0].backingText)
        assertEquals(
            listOf(
                LyricSyllable("星", 1_000L, 1_500L),
                LyricSyllable("海", 1_500L, 2_100L),
            ),
            krcLines[0].syllables,
        )
        assertEquals(
            listOf(
                LyricSyllable("回", 2_300L, 3_100L),
                LyricSyllable("响", 3_100L, 4_200L),
            ),
            krcLines[0].backingSyllables,
        )
    }

    @Test
    fun serializeLinesToTtmlLosslesslyRoundTripsAgentIdBackingSyllablesTranslationAndPhonetic() {
        val original = listOf(
            LyricLine(
                index = 0,
                startMs = 2_000L,
                endMs = 6_800L,
                text = "One Last",
                syllables = listOf(
                    LyricSyllable("One ", 2_000L, 2_900L),
                    LyricSyllable("Last", 2_900L, 4_100L),
                ),
                backingText = "oh kiss",
                translation = "最后的吻 & 记忆",
                phonetic = "wan rasuto",
                backingSyllables = listOf(
                    LyricSyllable("oh ", 4_300L, 5_100L),
                    LyricSyllable("kiss", 5_100L, 6_500L),
                ),
                agentId = "v1",
            ),
            LyricLine(
                index = 1,
                startMs = 5_200L,
                endMs = 9_400L,
                text = "星河回响",
                syllables = listOf(
                    LyricSyllable("星", 5_200L, 6_000L),
                    LyricSyllable("河", 6_000L, 6_800L),
                    LyricSyllable("回", 6_800L, 7_600L),
                    LyricSyllable("响", 7_600L, 8_400L),
                ),
                backingText = "漫游",
                translation = "星辰大海的回音",
                phonetic = "xing he hui xiang",
                backingSyllables = listOf(
                    LyricSyllable("漫", 8_500L, 8_950L),
                    LyricSyllable("游", 8_950L, 9_400L),
                ),
                agentId = "v2",
            ),
            LyricLine(
                index = 2,
                startMs = 10_000L,
                endMs = 13_000L,
                text = "静谧尾声",
                syllables = listOf(
                    LyricSyllable("静谧", 10_000L, 11_400L),
                    LyricSyllable("尾声", 11_400L, 13_000L),
                ),
                backingText = "无逐字伴唱",
                translation = "Quiet outro",
                phonetic = "jing mi wei sheng",
                backingSyllables = emptyList(),
                agentId = null,
            ),
        )

        val serialized = LyricSanitizer.serializeLinesToTtml(original)
        assertTrue(serialized.contains("""ttm:agent="v1""""))
        assertTrue(serialized.contains("""ttm:agent="v2""""))
        assertTrue(serialized.contains("""<span ttm:role="x-bg"><span begin="4300ms" end="5100ms">oh </span><span begin="5100ms" end="6500ms">kiss</span></span>"""))

        val roundTripped = LyricParser.parse(serialized, durationMs = 20_000L)
        assertEquals(original.size, roundTripped.size)

        for (i in original.indices) {
            val exp = original[i]
            val act = roundTripped[i]
            assertEquals(exp.index, act.index)
            assertEquals(exp.startMs, act.startMs)
            assertEquals(exp.endMs, act.endMs)
            assertEquals(exp.text, act.text)
            assertEquals(exp.agentId, act.agentId)
            assertEquals(exp.syllables, act.syllables)
            assertEquals(exp.backingText, act.backingText)
            assertEquals(exp.backingSyllables, act.backingSyllables)
            assertEquals(exp.translation, act.translation)
            assertEquals(exp.phonetic, act.phonetic)
        }
        assertNull(roundTripped[2].agentId)
    }

    @Test
    fun pureMusicDetectionRecognizesPureMusicNoticesAndRejectsNormalVocalSongs() {
        // 1. "纯音乐，请欣赏" (untimed raw, timed LRC, and parsed LyricLine list)
        val rawNotice1 = "纯音乐，请欣赏"
        val timedNotice1 = "[00:00.00]纯音乐，请欣赏"
        val parsedNotice1 = LyricParser.parse(timedNotice1)
        assertTrue(LyricSanitizer.isPureMusicLines(parsedNotice1))
        assertTrue(LyricSanitizer.isPureMusic(rawNotice1, emptyList()))
        assertTrue(LyricSanitizer.isPureMusic(timedNotice1, parsedNotice1))

        // 2. "此歌曲为没有填词的纯音乐，请您欣赏"
        val rawNotice2 = "此歌曲为没有填词的纯音乐，请您欣赏"
        val timedNotice2 = "[00:00.00]此歌曲为没有填词的纯音乐，请您欣赏"
        val parsedNotice2 = LyricParser.parse(timedNotice2)
        assertTrue(LyricSanitizer.isPureMusicLines(parsedNotice2))
        assertTrue(LyricSanitizer.isPureMusic(rawNotice2, emptyList()))
        assertTrue(LyricSanitizer.isPureMusic(timedNotice2, parsedNotice2))

        // 3. "作曲 : 久石让\n纯音乐 请欣赏" (composer credit + pure music marker)
        val rawNotice3 = "作曲 : 久石让\n纯音乐 请欣赏"
        val timedNotice3 = "[00:00.00]作曲 : 久石让\n[00:05.00]纯音乐 请欣赏"
        val parsedNotice3 = LyricParser.parse(timedNotice3)
        assertTrue(LyricSanitizer.isPureMusicLines(parsedNotice3))
        assertTrue(LyricSanitizer.isPureMusic(rawNotice3, emptyList()))
        assertTrue(LyricSanitizer.isPureMusic(timedNotice3, parsedNotice3))

        // 4. NetEase JSON "pureMusic": true payload
        val netEasePureJson = """{"sgc":false,"sfy":false,"qfy":false,"pureMusic": true,"lrc":{"version":1,"lyric":""},"code":200}"""
        assertTrue(LyricSanitizer.isPureMusic(netEasePureJson, emptyList()))

        // 5. Normal vocal songs (even with credits or mentioning "纯音乐" in a sentence) MUST return false
        val normalVocalLrc = """
            [00:00.00]晴天 - 周杰伦
            [00:01.00]作词 : 周杰伦
            [00:02.00]作曲 : 周杰伦
            [00:05.00]故事的小黄花 从出生那年就飘着
            [00:10.00]童年的荡秋千 随记忆一直晃到现在
            [00:15.00]耳机里听着那首纯音乐入眠
        """.trimIndent()
        val parsedVocal = LyricParser.parse(normalVocalLrc)
        assertFalse(LyricSanitizer.isPureMusicLines(parsedVocal))
        assertFalse(LyricSanitizer.isPureMusic(normalVocalLrc, parsedVocal))
        assertFalse(LyricSanitizer.isPureMusic("故事的小黄花\n从出生那年就飘着", emptyList()))
        assertFalse(LyricSanitizer.isPureMusic("", emptyList()))
        assertFalse(LyricSanitizer.isPureMusic(null, emptyList()))
    }
}
