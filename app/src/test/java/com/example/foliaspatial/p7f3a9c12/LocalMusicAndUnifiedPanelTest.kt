package com.example.foliaspatial.p7f3a9c12

import com.example.foliaspatial.p7f3a9c12.lyrics.KrcDecryptor
import com.example.foliaspatial.p7f3a9c12.model.FoliaVisualizerMode
import com.example.foliaspatial.p7f3a9c12.sources.LocalDeviceMusicScanner
import com.example.foliaspatial.p7f3a9c12.ui.spatial.hasInlineQuickControls
import java.nio.charset.Charset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalMusicAndUnifiedPanelTest {

    @Test
    fun parseFilenameArtistTitleHandlesStandardAndTrackNumberedNames() {
        assertEquals("宇多田光" to "First Love", LocalDeviceMusicScanner.parseFilenameArtistTitle("宇多田光 - First Love"))
        assertEquals("周杰伦" to "晴天", LocalDeviceMusicScanner.parseFilenameArtistTitle("01. 周杰伦 - 晴天"))
        assertEquals("陈奕迅" to "富士山下", LocalDeviceMusicScanner.parseFilenameArtistTitle("02 - 陈奕迅 — 富士山下"))
        assertEquals("" to "OnlyTitle Demo", LocalDeviceMusicScanner.parseFilenameArtistTitle("OnlyTitle_Demo"))
    }

    @Test
    fun decodeLyricBytesSupportsUtf8Utf16Gb18030AndBinaryKrc() {
        val sampleLrc = "[00:01.00]晴天朗照着风吹过的声音"

        // UTF-8 with BOM
        val utf8Bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + sampleLrc.toByteArray(Charsets.UTF_8)
        assertEquals(sampleLrc, LocalDeviceMusicScanner.decodeLyricBytes(utf8Bom, "lrc"))

        // UTF-16LE with BOM
        val utf16Le = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) + sampleLrc.toByteArray(Charsets.UTF_16LE)
        assertEquals(sampleLrc, LocalDeviceMusicScanner.decodeLyricBytes(utf16Le, "lrc"))

        // GB18030 / GBK Chinese LRC (no garbled replacement chars)
        val gbBytes = sampleLrc.toByteArray(Charset.forName("GB18030"))
        val decodedGb = LocalDeviceMusicScanner.decodeLyricBytes(gbBytes, "lrc")
        assertNotNull(decodedGb)
        assertEquals(sampleLrc, decodedGb)
        assertFalse(decodedGb!!.contains('\uFFFD'))

        // Binary krc1 decryption
        val plainKrc = "[1000,2000]<0,500,0>晴<500,500,0>天"
        val encodedKrc = KrcDecryptor.encodeKrcBytesForTest(plainKrc)
        assertEquals(plainKrc, LocalDeviceMusicScanner.decodeLyricBytes(encodedKrc, "krc"))

        // Plain KRC text fallback
        assertEquals(plainKrc, LocalDeviceMusicScanner.decodeLyricBytes(plainKrc.toByteArray(Charsets.UTF_8), "krc"))
    }

    @Test
    fun inlineQuickControlsMatchStageAndCompanionCapabilities() {
        assertFalse(hasInlineQuickControls(FoliaVisualizerMode.STILL, isCompanion = false))
        assertFalse(hasInlineQuickControls(FoliaVisualizerMode.STILL, isCompanion = true))

        // Stage-only inline exclusions inside Companion window
        assertTrue(hasInlineQuickControls(FoliaVisualizerMode.SONNET, isCompanion = false))
        assertFalse(hasInlineQuickControls(FoliaVisualizerMode.SONNET, isCompanion = true))
        assertTrue(hasInlineQuickControls(FoliaVisualizerMode.CLADDAGH, isCompanion = false))
        assertFalse(hasInlineQuickControls(FoliaVisualizerMode.CLADDAGH, isCompanion = true))
        assertTrue(hasInlineQuickControls(FoliaVisualizerMode.MACHI, isCompanion = false))
        assertFalse(hasInlineQuickControls(FoliaVisualizerMode.MACHI, isCompanion = true))
        assertTrue(hasInlineQuickControls(FoliaVisualizerMode.NEBBIA, isCompanion = false))
        assertFalse(hasInlineQuickControls(FoliaVisualizerMode.NEBBIA, isCompanion = true))

        // Styles with shared controls stay active on both Stage and Companion
        for (mode in listOf(
            FoliaVisualizerMode.TUNE,
            FoliaVisualizerMode.MONET,
            FoliaVisualizerMode.LUMIERE,
            FoliaVisualizerMode.HANABI,
            FoliaVisualizerMode.TEMPERA,
            FoliaVisualizerMode.CLASSIC,
            FoliaVisualizerMode.FUME,
            FoliaVisualizerMode.PENDOLO,
            FoliaVisualizerMode.CAPPELLA,
        )) {
            assertTrue("Expected inline controls on Stage for $mode", hasInlineQuickControls(mode, isCompanion = false))
            assertTrue("Expected inline controls on Companion for $mode", hasInlineQuickControls(mode, isCompanion = true))
        }
    }
}
