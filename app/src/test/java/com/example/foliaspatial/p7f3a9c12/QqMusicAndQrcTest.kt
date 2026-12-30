package com.example.foliaspatial.p7f3a9c12

import com.example.foliaspatial.p7f3a9c12.lyrics.QrcDecryptor
import com.example.foliaspatial.p7f3a9c12.sources.qq.QqMusicStandaloneClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.Deflater

class QqMusicAndQrcTest {

    @Test
    fun ptqrtoken_isDeterministicAndNonNegative31Bit() {
        val qrsig = "test_qrsig_sample_123456"
        val t1 = QqMusicStandaloneClient.ptqrtoken(qrsig)
        val t2 = QqMusicStandaloneClient.ptqrtoken(qrsig)
        assertEquals(t1, t2)
        assertTrue("Token must be >= 0 and fit in 31 bits", t1 >= 0 && t1 <= 0x7fffffff)

        // Manual reference calculation for short input "abc"
        var expected = 0
        for (ch in "abc") {
            expected += (expected shl 5) + ch.code
        }
        expected = expected and 0x7fffffff
        assertEquals(expected, QqMusicStandaloneClient.ptqrtoken("abc"))

        // Empty string returns 0
        assertEquals(0, QqMusicStandaloneClient.ptqrtoken(""))
    }

    @Test
    fun extractQrcLyricContent_unescapesXmlEntities() {
        val wrapped = """
            <?xml version="1.0" encoding="utf-8"?>
            <QrcInfos>
                <QrcHeadInfo SaveTime="123" Version="100"/>
                <LyricInfo LyricCount="1">
                    <Lyric_1 LyricType="1" LyricContent="[0,1000]Hello(0,500) &quot;World&quot;(500,500) &amp; &apos;Friends&apos; &lt;3&gt;&#10;[1000,1000]Line&#x20;Two(1000,1000)"/>
                </LyricInfo>
            </QrcInfos>
        """.trimIndent()

        val extracted = QrcDecryptor.extractQrcLyricContent(wrapped)
        assertEquals(
            "[0,1000]Hello(0,500) \"World\"(500,500) & 'Friends' <3>\n[1000,1000]Line Two(1000,1000)",
            extracted,
        )

        // Non-XML input passes through untouched
        val plain = "[0,2000]你(0,500)好(500,500)"
        assertEquals(plain, QrcDecryptor.extractQrcLyricContent(plain))
    }

    @Test
    fun parseQrcToLyricLines_parsesWordTimingsAndMergesTranslations() {
        val qrc = """
            [ti:星河]
            [ar:测试歌手]
            [1000,2200]星(1000,500)河(1500,600)入(2100,400)梦(2500,700)
            [4000,2000]晚(4000,500)风(4500,500)轻(5000,500)拂(5500,500)
        """.trimIndent()
        val transLrc = """
            [00:01.35]Starry river drifts into dreams
            [00:04.20]Evening breeze brushes softly
        """.trimIndent()
        val romaQrc = """
            [1000,2200]xing(1000,500) he(1500,600) ru(2100,400) meng(2500,700)
            [4100,1900]wan(4100,500) feng(4600,500) qing(5100,500) fu(5600,400)
        """.trimIndent()

        assertTrue(QrcDecryptor.hasWordByWordTimings(qrc))
        val lines = QrcDecryptor.parseQrcToLyricLines(qrc, transLrc, romaQrc, durationMs = 180_000L)
        assertEquals(2, lines.size)

        val l0 = lines[0]
        assertEquals("星河入梦", l0.text)
        assertEquals(1000L, l0.startMs)
        assertEquals(3200L, l0.endMs)
        assertEquals(4, l0.syllables.size)
        assertEquals("河", l0.syllables[1].text)
        assertEquals(1500L, l0.syllables[1].startMs)
        assertEquals(2100L, l0.syllables[1].endMs)
        assertEquals("Starry river drifts into dreams", l0.translation)
        assertEquals("xing he ru meng", l0.phonetic)

        val l1 = lines[1]
        assertEquals("晚风轻拂", l1.text)
        assertEquals("Evening breeze brushes softly", l1.translation)
        assertEquals("wan feng qing fu", l1.phonetic)
    }

    @Test
    fun parseQrcToLyricLines_fallsBackToPlainLrc() {
        val lrc = """
            [00:05.00]第一行歌词
            [00:09.50]第二行歌词
        """.trimIndent()
        val trans = "[00:05.10]First line\n[00:09.40]Second line"

        assertFalse(QrcDecryptor.hasWordByWordTimings(lrc))
        val lines = QrcDecryptor.parseQrcToLyricLines(lrc, transLrc = trans, durationMs = 60_000L)
        assertEquals(2, lines.size)
        assertEquals("第一行歌词", lines[0].text)
        assertEquals(5000L, lines[0].startMs)
        assertEquals("First line", lines[0].translation)
        assertEquals("第二行歌词", lines[1].text)
        assertEquals("Second line", lines[1].translation)
    }

    @Test
    fun decryptQrcHex_roundTripsZlibAndRawDeflateWith3DesSchedule() {
        val sampleXml = """<QrcInfos><LyricInfo><Lyric_1 LyricType="1" LyricContent="[0,2000]测(0,500)试(500,500)逐(1000,500)字(1500,500)"/></LyricInfo></QrcInfos>"""

        // Standard zlib header (nowrap = false)
        val zlibHex = encryptQrcPayload(sampleXml, nowrap = false)
        val decryptedZlib = QrcDecryptor.decryptQrcHex(zlibHex)
        assertEquals(sampleXml, decryptedZlib)

        // Raw deflate fallback (nowrap = true)
        val rawHex = encryptQrcPayload(sampleXml, nowrap = true)
        val decryptedRaw = QrcDecryptor.decryptQrcHex(rawHex)
        assertEquals(sampleXml, decryptedRaw)

        // Extracted + parsed end-to-end
        val parsed = QrcDecryptor.parseQrcToLyricLines(decryptedZlib)
        assertEquals(1, parsed.size)
        assertEquals("测试逐字", parsed[0].text)
        assertEquals(4, parsed[0].syllables.size)
    }

    @Test(expected = IllegalArgumentException::class)
    fun decryptQrcHex_rejectsEmptyInput() {
        QrcDecryptor.decryptQrcHex("   ")
    }

    private fun encryptQrcPayload(plainText: String, nowrap: Boolean): String {
        val deflater = Deflater(Deflater.DEFAULT_COMPRESSION, nowrap)
        val compressed = try {
            deflater.setInput(plainText.toByteArray(Charsets.UTF_8))
            deflater.finish()
            val out = ByteArrayOutputStream()
            val buf = ByteArray(1024)
            while (!deflater.finished()) {
                val n = deflater.deflate(buf)
                if (n > 0) out.write(buf, 0, n)
            }
            out.toByteArray()
        } finally {
            deflater.end()
        }

        // Pad to 8-byte boundary for ECB block cipher
        val paddedLen = ((compressed.size + 7) / 8) * 8
        val padded = compressed.copyOf(paddedLen)
        val encSchedule = QrcDecryptor.tripleDesKeySetup(QrcDecryptor.QRC_KEY_BYTES, 1)
        val encrypted = ByteArray(paddedLen)
        var offset = 0
        while (offset < paddedLen) {
            val block = padded.copyOfRange(offset, offset + 8)
            val encBlock = QrcDecryptor.tripleDesCrypt(block, encSchedule)
            System.arraycopy(encBlock, 0, encrypted, offset, 8)
            offset += 8
        }
        return encrypted.joinToString("") { "%02X".format(it) }
    }
}
