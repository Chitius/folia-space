package com.example.foliaspatial.p7f3a9c12

import com.example.foliaspatial.p7f3a9c12.lyrics.LyricParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricParserTest {

    @Test
    fun parsesTtmlWithBackingAndTranslation() {
        val ttml = """
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata">
              <body><div>
                <p begin="00:01.000" end="00:05.000">
                  <span begin="00:01.000" end="00:02.500">光</span><span begin="00:02.500" end="00:05.000">芒</span>
                  <span ttm:role="x-bg">(soft echo)</span>
                  <span ttm:role="x-translation">Radiance in space</span>
                  <span ttm:role="x-roman">guang mang</span>
                </p>
              </div></body>
            </tt>
        """.trimIndent()

        val lines = LyricParser.parse(ttml)
        assertEquals(1, lines.size)
        val line = lines.first()
        assertEquals("光芒", line.text)
        assertEquals(2, line.syllables.size)
        assertEquals("soft echo", line.backingText)
        assertEquals("Radiance in space", line.translation)
        assertEquals("guang mang", line.phonetic)

        val state = LyricParser.resolveActiveState(lines, 1750L)
        assertEquals(0, state.activeLineIndex)
        assertEquals(0, state.activeSyllableIndex)
        assertEquals(0.5f, state.syllableProgress, 0.05f)
    }

    @Test
    fun parsesEnhancedLrcWithTranslationAndBacking() {
        val lrc = """
            [00:02.00]<00:02.00>星<00:03.00>辰<00:04.00>升起(oh rise)
            [00:02.00]Stardust rises
        """.trimIndent()

        val lines = LyricParser.parse(lrc)
        assertEquals(1, lines.size)
        assertEquals("星辰升起", lines[0].text)
        assertEquals("oh rise", lines[0].backingText)
        assertEquals("Stardust rises", lines[0].translation)
        assertTrue(lines[0].syllables.size >= 2)
    }

    @Test
    fun parsesYrcWordTimings() {
        val yrc = "[1000,4000](1000,1000,0)夜(2000,1000,0)风(3000,2000,0)吹"
        val lines = LyricParser.parse(yrc)
        assertEquals(1, lines.size)
        assertEquals("夜风吹", lines[0].text)
        assertEquals(3, lines[0].syllables.size)
        assertEquals(2000L, lines[0].syllables[1].startMs)
        assertNotNull(lines[0].syllables[2])
    }

    @Test
    fun synthesizesSyllablesForStandardLrc() {
        val lrc = """
            [00:00.00]Hello Spatial World
            [00:04.00]Second Line
        """.trimIndent()
        val lines = LyricParser.parse(lrc, durationMs = 8000L)
        assertEquals(2, lines.size)
        assertTrue(lines[0].syllables.size >= 3)
        assertEquals(4000L, lines[0].endMs)
    }
}
