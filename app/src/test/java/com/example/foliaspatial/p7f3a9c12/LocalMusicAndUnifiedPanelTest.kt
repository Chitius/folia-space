package com.example.foliaspatial.p7f3a9c12

import com.example.foliaspatial.p7f3a9c12.lyrics.KrcDecryptor
import com.example.foliaspatial.p7f3a9c12.model.FoliaBackgroundMode
import com.example.foliaspatial.p7f3a9c12.model.FoliaStageSceneMode
import com.example.foliaspatial.p7f3a9c12.model.FoliaVisualizerMode
import com.example.foliaspatial.p7f3a9c12.model.LatentDisplayMode
import com.example.foliaspatial.p7f3a9c12.model.LyricAnimationIntensity
import com.example.foliaspatial.p7f3a9c12.model.NomandEffectMode
import com.example.foliaspatial.p7f3a9c12.sources.LocalDeviceMusicScanner
import com.example.foliaspatial.p7f3a9c12.ui.spatial.StageSceneGeometry
import com.example.foliaspatial.p7f3a9c12.ui.spatial.cycleAnimationIntensity
import com.example.foliaspatial.p7f3a9c12.ui.spatial.cycleLatentDisplayMode
import com.example.foliaspatial.p7f3a9c12.ui.spatial.cycleNomandEffectMode
import com.example.foliaspatial.p7f3a9c12.ui.spatial.hasInlineQuickControls
import com.example.foliaspatial.p7f3a9c12.ui.spatial.resolveEffectsThemeSegment
import com.example.foliaspatial.p7f3a9c12.ui.spatial.stepBackgroundMode
import com.example.foliaspatial.p7f3a9c12.ui.spatial.stepStageSceneMode
import com.example.foliaspatial.p7f3a9c12.ui.spatial.stepVisualizerMode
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

    @Test
    fun compactEffectsPanelSteppersAndThemeSegmentWorkCorrectly() {
        // Stage visualizer stepper wraps around all 18 built-in modes
        val allViz = FoliaVisualizerMode.entries
        assertEquals(allViz.last(), stepVisualizerMode(allViz.first(), delta = -1, isCompanion = false))
        assertEquals(allViz.first(), stepVisualizerMode(allViz.last(), delta = +1, isCompanion = false))

        // Companion visualizer stepper skips Stage-only MACHI and NEBBIA
        val companionVisited = buildSet {
            var cur = FoliaVisualizerMode.LUMIERE
            repeat(allViz.size) {
                cur = stepVisualizerMode(cur, delta = +1, isCompanion = true)
                add(cur)
            }
        }
        assertFalse(companionVisited.contains(FoliaVisualizerMode.MACHI))
        assertFalse(companionVisited.contains(FoliaVisualizerMode.NEBBIA))
        assertEquals(allViz.size - 2, companionVisited.size)

        // Background stepper wraps cleanly across all 5 modes
        val allBg = FoliaBackgroundMode.entries
        assertEquals(allBg.last(), stepBackgroundMode(allBg.first(), delta = -1))
        assertEquals(allBg.first(), stepBackgroundMode(allBg.last(), delta = +1))

        // Quick cyclers loop back to start after full cycle
        var anim = LyricAnimationIntensity.entries.first()
        repeat(LyricAnimationIntensity.entries.size) { anim = cycleAnimationIntensity(anim) }
        assertEquals(LyricAnimationIntensity.entries.first(), anim)

        var latent = LatentDisplayMode.entries.first()
        repeat(LatentDisplayMode.entries.size) { latent = cycleLatentDisplayMode(latent) }
        assertEquals(LatentDisplayMode.entries.first(), latent)

        var nomand = NomandEffectMode.entries.first()
        repeat(NomandEffectMode.entries.size) { nomand = cycleNomandEffectMode(nomand) }
        assertEquals(NomandEffectMode.entries.first(), nomand)

        // 3-segment theme resolver: 0 = 封面, 1 = AI主题, 2 = 预设
        assertEquals(1, resolveEffectsThemeSegment(useCoverThemeColors = true, aiThemeActive = true, hasAiTheme = true))
        assertEquals(0, resolveEffectsThemeSegment(useCoverThemeColors = true, aiThemeActive = true, hasAiTheme = false))
        assertEquals(0, resolveEffectsThemeSegment(useCoverThemeColors = true, aiThemeActive = false, hasAiTheme = true))
        assertEquals(2, resolveEffectsThemeSegment(useCoverThemeColors = false, aiThemeActive = false, hasAiTheme = true))
        assertEquals(2, resolveEffectsThemeSegment(useCoverThemeColors = false, aiThemeActive = true, hasAiTheme = false))
    }

    @Test
    fun stageSceneGeometryStepCssClipPathAndBeatPulseAreDeterministic() {
        // Scene stepper wraps cleanly across the 3 core Stage Scene modes (矩形 / 心形 / 圆形)
        val allScenes = FoliaStageSceneMode.entries
        assertEquals(3, allScenes.size)
        assertEquals("矩形", FoliaStageSceneMode.NONE.displayName)
        assertEquals("心形", FoliaStageSceneMode.HEART_PULSE.displayName)
        assertEquals("圆形", FoliaStageSceneMode.VINYL_OCULAR.displayName)
        // Legacy persisted experimental IDs safely fall back to NONE (`矩形`)
        assertEquals(FoliaStageSceneMode.NONE, FoliaStageSceneMode.fromId("origami"))
        assertEquals(FoliaStageSceneMode.NONE, FoliaStageSceneMode.fromId("sphere"))
        assertEquals(allScenes.last(), stepStageSceneMode(allScenes.first(), -1))
        assertEquals(allScenes.first(), stepStageSceneMode(allScenes.last(), +1))

        // Heart polygon preserves bounded centered coordinates even on wide 16:9 stages
        val heartPts = StageSceneGeometry.sampleNormalizedHeartPolygon(steps = 64, stageWidth = 1280f, stageHeight = 680f)
        assertEquals(64, heartPts.size)
        assertTrue(heartPts.all { (u, v) -> u in 0.01f..0.99f && v in 0.01f..0.99f })
        val minU = heartPts.minOf { it.first }
        val maxU = heartPts.maxOf { it.first }
        assertTrue("Wide stage heart must stay centered (not stretched full width)", minU > 0.15f && maxU < 0.85f)

        // CSS clip-path generation matches every shaped scene
        assertEquals(null, StageSceneGeometry.buildStageSceneCssClipPath(FoliaStageSceneMode.NONE, 1200f, 680f))
        assertTrue(
            StageSceneGeometry.buildStageSceneCssClipPath(FoliaStageSceneMode.HEART_PULSE, 1200f, 680f)
                ?.startsWith("polygon(") == true,
        )
        assertTrue(
            StageSceneGeometry.buildStageSceneCssClipPath(FoliaStageSceneMode.VINYL_OCULAR, 1200f, 680f)
                ?.startsWith("circle(") == true,
        )

        // Default rectangular stage (NONE) supports subtle beat pulse when beatReactive=true, stays 1f when OFF
        assertEquals(
            1f,
            StageSceneGeometry.computeBeatScale(FoliaStageSceneMode.NONE, 1f, 255f, 1f, false, true, 0.5f),
            0.0001f,
        )
        val rectKick = StageSceneGeometry.computeBeatScale(
            FoliaStageSceneMode.NONE,
            beatEnergy = 0.9f,
            bass255 = 230f,
            pulseIntensity = 1f,
            beatReactive = true,
            isPlaying = true,
            idleBreath01 = 0f,
        )
        assertTrue("Default rectangular canvas should pulse tastefully (~1.015..1.03x), got $rectKick", rectKick in 1.014f..1.030f)
        val heartKick = StageSceneGeometry.computeBeatScale(
            FoliaStageSceneMode.HEART_PULSE,
            beatEnergy = 0.9f,
            bass255 = 230f,
            pulseIntensity = 1f,
            beatReactive = true,
            isPlaying = true,
            idleBreath01 = 0f,
        )
        assertTrue("Heart beat kick should pulse noticeably above 1.04x, got $heartKick", heartKick > 1.04f && heartKick <= 1.08f)
    }
}
