package com.example.foliaspatial.p7f3a9c12

import androidx.compose.ui.graphics.Color
import com.example.foliaspatial.p7f3a9c12.audio.RealAudioFftAnalyzer
import com.example.foliaspatial.p7f3a9c12.model.AudioFftSnapshot
import com.example.foliaspatial.p7f3a9c12.model.FoliaBackgroundMode
import com.example.foliaspatial.p7f3a9c12.model.FoliaVisualizerMode
import com.example.foliaspatial.p7f3a9c12.model.LatentDisplayMode
import com.example.foliaspatial.p7f3a9c12.model.MonetPortraitStyle
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.NomandEffectMode
import com.example.foliaspatial.p7f3a9c12.model.PlaybackTelemetry
import com.example.foliaspatial.p7f3a9c12.model.PlayerUiState
import com.example.foliaspatial.p7f3a9c12.model.SpatialVisualConfig
import com.example.foliaspatial.p7f3a9c12.model.ThemePaletteId
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.ui.spatial.CoverFluidPalette
import com.example.foliaspatial.p7f3a9c12.ui.spatial.ICE_SKATE_CELL_PITCH_DP
import com.example.foliaspatial.p7f3a9c12.ui.spatial.extractCoverFluidPaletteFromArgbPixels
import com.example.foliaspatial.p7f3a9c12.ui.spatial.renderFluidBackdropFrameArgb
import com.example.foliaspatial.p7f3a9c12.ui.web.FoliaWebPayloadBuilder
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class RealAudioFftAndFluidConfigTest {

    private fun sinePcm(freqHz: Double, sampleRate: Int = 44100, amplitude: Double = 0.7): DoubleArray =
        DoubleArray(RealAudioFftAnalyzer.FFT_SIZE) { i ->
            amplitude * sin(2.0 * PI * freqHz * i / sampleRate)
        }

    @Test
    fun radix2FftIsolatesBassAndVocalFrequencies() {
        val bassBins = RealAudioFftAnalyzer.pcmSamplesToDbBins255(sinePcm(86.0))
        val bassSnap = RealAudioFftAnalyzer.magnitudesToFoliaSnapshot(bassBins, 44100, "test")
        assertTrue("Expected bass255 > 80 for 86Hz sine, got ${bassSnap.bass255}", bassSnap.bass255 > 80f)
        assertTrue("Expected treble255 < 15 for 86Hz sine, got ${bassSnap.treble255}", bassSnap.treble255 < 15f)

        val vocalBins = RealAudioFftAnalyzer.pcmSamplesToDbBins255(sinePcm(2000.0))
        val vocalSnap = RealAudioFftAnalyzer.magnitudesToFoliaSnapshot(vocalBins, 44100, "test")
        assertTrue("Expected vocal255 > 60 for 2000Hz sine, got ${vocalSnap.vocal255}", vocalSnap.vocal255 > 60f)
        assertTrue("Expected bass255 < 15 for 2000Hz sine, got ${vocalSnap.bass255}", vocalSnap.bass255 < 15f)
    }

    @Test
    fun webBridgeSendsDesktop255AudioScaleAndFluidLatentMeshConfig() {
        val fftSnap = AudioFftSnapshot(
            audioPower255 = 165f,
            bass255 = 198f,
            lowMid255 = 140f,
            mid255 = 120f,
            vocal255 = 152f,
            treble255 = 92f,
            spectrum64 = List(64) { 100 + (it % 50) },
            sourceLabel = "实时 PCM 2048-FFT",
        )
        val state = PlayerUiState(
            currentTrack = TrackItem(
                id = "demo_aurora",
                title = "极光浮世",
                artist = "Folia",
                album = "Spatial",
                durationMs = 48_000L,
                sourceType = MusicSourceType.DEMO_SHOWCASE,
                coverUrl = "https://appassets.androidplatform.net/covers/demo_aurora_v3.png",
            ),
            audioFft = fftSnap,
        )
        val telemetry = PlaybackTelemetry(audioFft = fftSnap)

        val cfg = JSONObject(FoliaWebPayloadBuilder.buildConfigJson(state, transparent = false))
        val bg = cfg.getJSONObject("background")
        assertEquals("latent", bg.getString("mode"))
        val latentTuning = bg.getJSONObject("latent").getJSONObject("tuning")
        assertEquals("both", latentTuning.getString("displayMode"))
        assertEquals("cover-theme", latentTuning.getString("colorSource"))
        assertEquals(0.68, latentTuning.getDouble("ditheringOpacity"), 0.001)
        assertEquals(
            "https://appassets.androidplatform.net/covers/demo_aurora_v3.png",
            FoliaWebPayloadBuilder.toWebSameOriginCoverUrl("https://appassets.androidplatform.net/covers/demo_aurora_v3.png"),
        )
        val proxied = FoliaWebPayloadBuilder.toWebSameOriginCoverUrl("https://p1.music.126.net/cover.jpg")
        assertTrue("Expected same-origin proxy-cover URL, got $proxied", proxied.startsWith("https://appassets.androidplatform.net/proxy-cover?u="))
        assertTrue(FoliaWebPayloadBuilder.toWebSameOriginCoverUrl("data:image/png;base64,abc").startsWith("data:image/png"))
        assertEquals("隐现", FoliaBackgroundMode.LATENT.displayName)
        assertEquals("莫奈", FoliaBackgroundMode.MONET.displayName)
        assertEquals("漫游", FoliaBackgroundMode.NOMAND.displayName)
        assertEquals("空", FoliaBackgroundMode.SORA.displayName)
        assertEquals("通用", FoliaBackgroundMode.COMMON.displayName)
        val lumDarkField = cfg.getJSONObject("visualizerTunings").getJSONObject("lumiere").getDouble("darkField")
        assertEquals(0.75, lumDarkField, 0.001)

        val aud = JSONObject(FoliaWebPayloadBuilder.buildAudioJson(state, telemetry))
        assertEquals(165.0, aud.getDouble("audioPower"), 0.5)
        assertEquals(198.0, aud.getJSONObject("bands").getDouble("bass"), 0.5)
        assertEquals(152.0, aud.getJSONObject("bands").getDouble("vocal"), 0.5)
        assertEquals(64, aud.getJSONArray("spectrum").length())
    }

    @Test
    fun configEmitsDedicatedTuningsForPortedFoliaVisualizers() {
        assertEquals(18, FoliaVisualizerMode.entries.size)
        val state = PlayerUiState()
        val cfg = JSONObject(FoliaWebPayloadBuilder.buildConfigJson(state, transparent = false))
        val tunings = cfg.getJSONObject("visualizerTunings")
        val expected = listOf(
            "lumiere", "fume", "hanabi", "monet", "machi",
            "sonnet", "tempera", "pendolo", "claddagh", "partita",
            "cadenza", "tilt", "metaphor", "classic", "cappella",
        )
        for (id in expected) {
            assertTrue("Missing visualizerTunings[$id]", tunings.has(id))
        }
        assertEquals("off", tunings.getJSONObject("machi").getJSONObject("quality").getString("shadows"))
        assertTrue(tunings.getJSONObject("machi").getJSONObject("views").has("konbini"))
        assertEquals(0, tunings.getJSONObject("tempera").getJSONArray("layerImages").length())
        assertEquals(false, tunings.getJSONObject("tempera").getBoolean("postProcessTextureCompression"))
        assertTrue(tunings.getJSONObject("cadenza").getDouble("fontScale") > 0.5)
        assertEquals("cover", tunings.getJSONObject("monet").getString("portraitSource"))
        val tCfg = JSONObject(FoliaWebPayloadBuilder.buildConfigJson(state, transparent = true, spatialSplitDecor = false))
        assertEquals("cover", tCfg.getJSONObject("visualizerTunings").getJSONObject("monet").getString("portraitSource"))
        assertFalse(tCfg.getJSONObject("visualizerTunings").getJSONObject("sonnet").getBoolean("showOnlyText"))
        assertTrue(tCfg.getJSONObject("visualizerTunings").getJSONObject("sonnet").getBoolean("showGiantDecorativeText"))
        val cCfg = JSONObject(FoliaWebPayloadBuilder.buildConfigJson(state, transparent = true, isCompanion = true))
        assertEquals("cover", cCfg.getJSONObject("visualizerTunings").getJSONObject("monet").getString("portraitSource"))
        val cHiddenPortrait = state.copy(visualConfig = state.visualConfig.copy(monetShowPortrait = false))
        val cCfgHidden = JSONObject(FoliaWebPayloadBuilder.buildConfigJson(cHiddenPortrait, transparent = true, isCompanion = true))
        assertEquals("none", cCfgHidden.getJSONObject("visualizerTunings").getJSONObject("monet").getString("portraitSource"))
        assertFalse(cCfg.getJSONObject("visualizerTunings").getJSONObject("sonnet").getBoolean("showOnlyText"))
        assertTrue(cCfg.getJSONObject("visualizerTunings").getJSONObject("sonnet").getBoolean("showBackgroundMg"))
    }

    @Test
    fun spatialLayerSplitFlagsAndConfigOverridesBehaveCorrectly() {
        // Full-bleed border-reaching visualizers (and Tempera) stay unified at z = 0dp.
        assertFalse(FoliaVisualizerMode.NEBBIA.supportsSpatialLayerSplit)
        assertFalse(FoliaVisualizerMode.MACHI.supportsSpatialLayerSplit)
        assertFalse(FoliaVisualizerMode.TEMPERA.supportsSpatialLayerSplit)
        assertTrue(FoliaVisualizerMode.CADENZA.supportsSpatialLayerSplit)
        assertFalse(FoliaVisualizerMode.METAPHOR.supportsSpatialLayerSplit)
        assertFalse(FoliaVisualizerMode.TUNE.supportsSpatialLayerSplit)

        // LUMIERE & HANABI stay unified 2D (supportsSpatialLayerSplit = false) while the 10 framed/extruded
        // modes enable true 3-plane XR stereo lyric elevation.
        assertFalse(FoliaVisualizerMode.LUMIERE.supportsSpatialLayerSplit)
        assertTrue(FoliaVisualizerMode.TILT.supportsSpatialLayerSplit)
        assertFalse(FoliaVisualizerMode.HANABI.supportsSpatialLayerSplit)
        assertFalse(SpatialVisualConfig(visualizerMode = FoliaVisualizerMode.HANABI).isSpatialSplitEffective())
        assertTrue(FoliaVisualizerMode.MONET.supportsSpatialLayerSplit)
        assertTrue(FoliaVisualizerMode.PENDOLO.supportsSpatialLayerSplit)
        assertTrue(FoliaVisualizerMode.FUME.supportsSpatialLayerSplit)
        assertTrue(FoliaVisualizerMode.SONNET.supportsSpatialLayerSplit)
        assertTrue(FoliaVisualizerMode.CAPPELLA.supportsSpatialLayerSplit)
        assertTrue(FoliaVisualizerMode.CLADDAGH.supportsSpatialLayerSplit)
        assertTrue(FoliaVisualizerMode.PARTITA.supportsSpatialLayerSplit)
        assertTrue(FoliaVisualizerMode.STILL.supportsSpatialLayerSplit)
        assertTrue(FoliaVisualizerMode.CLASSIC.supportsSpatialLayerSplit)

        val defaultCfg = SpatialVisualConfig()
        assertTrue(defaultCfg.spatialLayeredStage)
        assertEquals(24f, defaultCfg.zDepthDp, 0.01f)
        // Default visualizer is LUMIERE -> stereo split is disabled specifically for LUMIERE,
        // while MONET / PENDOLO / etc. activate 3-plane stereo split by default.
        assertFalse(defaultCfg.isSpatialSplitEffective())
        assertTrue(defaultCfg.copy(visualizerMode = FoliaVisualizerMode.MONET).isSpatialSplitEffective())
        assertTrue(defaultCfg.copy(visualizerMode = FoliaVisualizerMode.PENDOLO).isSpatialSplitEffective())
        assertFalse(defaultCfg.copy(visualizerMode = FoliaVisualizerMode.TEMPERA).isSpatialSplitEffective())
        assertFalse(FoliaVisualizerMode.TEMPERA.supportsSpatialLayerSplit)
        assertFalse(defaultCfg.copy(visualizerMode = FoliaVisualizerMode.MACHI).isSpatialSplitEffective())
        assertFalse(defaultCfg.copy(visualizerMode = FoliaVisualizerMode.MONET, spatialLayeredStage = false).isSpatialSplitEffective())

        val splitCfg = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(),
                transparent = true,
                spatialSplitDecor = true,
            ),
        )
        assertTrue(splitCfg.getBoolean("transparentBackground"))

        val tunings = splitCfg.getJSONObject("visualizerTunings")
        val lumiere = tunings.getJSONObject("lumiere")
        assertEquals(0.96, lumiere.getDouble("fogDensity"), 0.001)
        assertEquals(0.0, lumiere.getDouble("darkField"), 0.001)
        assertFalse(lumiere.getBoolean("textOnly"))
        assertEquals(1.0, lumiere.getDouble("echo"), 0.001)
        assertTrue(lumiere.getBoolean("lineArt"))
        assertFalse(lumiere.getBoolean("overlayFrame"))
        assertTrue(lumiere.getBoolean("themeIcons"))

        val opaqueSplitLumiere = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(),
                transparent = false,
                spatialSplitDecor = true,
            ),
        ).getJSONObject("visualizerTunings").getJSONObject("lumiere")
        assertEquals(0.96, opaqueSplitLumiere.getDouble("fogDensity"), 0.001)
        assertFalse(opaqueSplitLumiere.getBoolean("textOnly"))
        assertFalse(opaqueSplitLumiere.getBoolean("overlayFrame"))
        assertTrue(opaqueSplitLumiere.getBoolean("lineArt"))
        assertTrue(opaqueSplitLumiere.getBoolean("themeIcons"))

        val sonnet = tunings.getJSONObject("sonnet")
        assertEquals(1.35, sonnet.getDouble("textureResolution"), 0.001)
        assertTrue(sonnet.getBoolean("showBackgroundMg"))
        assertTrue(sonnet.getBoolean("showGiantDecorativeText"))
        assertFalse(sonnet.getBoolean("showOnlyText"))
        assertEquals("none", sonnet.getString("outerFrameMode"))
        assertEquals("auto", sonnet.getJSONObject("render").getString("antialias"))

        val bufferingState = PlayerUiState(isPlaying = true, isAudioBuffering = true)
        val bufferingClock = JSONObject(
            FoliaWebPayloadBuilder.buildClockJson(bufferingState, PlaybackTelemetry(positionMs = 0L, durationMs = 60_000L)),
        )
        assertEquals("PAUSED", bufferingClock.getString("playerState"))

        val fume = tunings.getJSONObject("fume")
        assertTrue(fume.getBoolean("hidePrintSymbols"))
        assertFalse(fume.getBoolean("disableGeometricBackground"))

        val hanabi = tunings.getJSONObject("hanabi")
        assertEquals(0.0, hanabi.getDouble("sky"), 0.001)
        assertEquals(1.0, hanabi.getDouble("collage"), 0.001)
        assertEquals(1.0, hanabi.getDouble("blockOpacity"), 0.001)
        assertTrue(hanabi.getBoolean("launches"))
        assertFalse(hanabi.getBoolean("overlayFrame"))

        val tempera = tunings.getJSONObject("tempera")
        assertEquals("duo", tempera.getString("colorMode"))
        assertTrue(tempera.getBoolean("textInversion"))
        assertTrue(tempera.getBoolean("showBlocks"))
        assertTrue(tempera.getBoolean("showDecor"))
        assertFalse(tempera.getBoolean("showCornerMarks"))

        val monet = tunings.getJSONObject("monet")
        assertEquals("none", monet.getString("portraitSource"))
        assertEquals("rectangular", monet.getString("portraitStyle"))
        assertFalse(monet.getBoolean("showAudioVisualization"))
        assertTrue(monet.getBoolean("showDescription"))

        val squareMonetCfg = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(visualConfig = SpatialVisualConfig(monetPortraitStyle = MonetPortraitStyle.SQUARE)),
                transparent = false,
                spatialSplitDecor = false,
            ),
        )
        assertEquals(
            "square",
            squareMonetCfg.getJSONObject("visualizerTunings").getJSONObject("monet").getString("portraitStyle"),
        )

        val pendolo = tunings.getJSONObject("pendolo")
        assertEquals("none", pendolo.getString("showGearDecor"))
        assertEquals(0.295, pendolo.getDouble("arcRadius"), 0.001)
        assertTrue(pendolo.getDouble("wheelCenterX") > 0.10)
        assertFalse(pendolo.getBoolean("showCoverOnWatchFace"))
        assertFalse(pendolo.getBoolean("showCenterGradient"))
        assertEquals(24f, SpatialVisualConfig().zDepthDp, 0.001f)

        val claddagh = tunings.getJSONObject("claddagh")
        assertFalse(claddagh.getBoolean("showAxisLine"))
        assertEquals(20, claddagh.getInt("ellipseTiltDeg"))
        assertEquals(1.24, claddagh.getDouble("radiusScale"), 0.001)

        val flatCladdagh = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(visualConfig = SpatialVisualConfig(visualizerMode = FoliaVisualizerMode.CLADDAGH)),
                transparent = false,
                spatialSplitDecor = false,
            ),
        ).getJSONObject("visualizerTunings").getJSONObject("claddagh")
        assertTrue(flatCladdagh.getBoolean("showAxisLine"))
        assertEquals(45, flatCladdagh.getInt("ellipseTiltDeg"))
        assertEquals(0.82, flatCladdagh.getDouble("radiusScale"), 0.001)
        assertEquals(0.65, flatCladdagh.getDouble("focusScaleRatio"), 0.001)
        assertEquals(0.0, flatCladdagh.getDouble("letterSpacingOffset"), 0.001)

        val partita = tunings.getJSONObject("partita")
        assertTrue(partita.getBoolean("showGuideLines"))

        val companionPartita = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(visualConfig = SpatialVisualConfig(visualizerMode = FoliaVisualizerMode.PARTITA)),
                transparent = true,
                spatialSplitDecor = false,
                isCompanion = true,
            ),
        ).getJSONObject("visualizerTunings").getJSONObject("partita")
        assertTrue(companionPartita.getBoolean("showGuideLines"))

        assertEquals(55.8f, ICE_SKATE_CELL_PITCH_DP, 0.001f)
        val expectedOfficialNames = mapOf(
            FoliaVisualizerMode.LUMIERE to "绘光",
            FoliaVisualizerMode.FUME to "浮名",
            FoliaVisualizerMode.HANABI to "花火",
            FoliaVisualizerMode.MONET to "莫奈",
            FoliaVisualizerMode.NEBBIA to "雾笺",
            FoliaVisualizerMode.MACHI to "町景",
            FoliaVisualizerMode.PENDOLO to "时计",
            FoliaVisualizerMode.SONNET to "商籁",
            FoliaVisualizerMode.TEMPERA to "凝彩",
            FoliaVisualizerMode.CAPPELLA to "群唱",
            FoliaVisualizerMode.CLADDAGH to "回环",
            FoliaVisualizerMode.PARTITA to "云阶",
            FoliaVisualizerMode.CADENZA to "心象",
            FoliaVisualizerMode.TILT to "倾诉",
            FoliaVisualizerMode.METAPHOR to "隐喻",
            FoliaVisualizerMode.STILL to "静止",
            FoliaVisualizerMode.TUNE to "调谐",
            FoliaVisualizerMode.CLASSIC to "流光",
        )
        assertEquals(FoliaVisualizerMode.entries.size, expectedOfficialNames.size)
        for ((mode, officialName) in expectedOfficialNames) {
            assertEquals("Mismatch for $mode", officialName, mode.displayName)
        }

        // Inline secondary lyrics follow showTranslation/showPhonetic while bottom <VisualizerSubtitleOverlay> stays suppressed (opacity = 0.0).
        assertEquals(0.0, splitCfg.getDouble("subtitleOverlayOpacity"), 0.001)
        assertFalse(splitCfg.getBoolean("hideTranslationSubtitle"))
        assertTrue(splitCfg.getBoolean("showSubtitleTranslation"))
        assertEquals("both", splitCfg.getString("subtitleContentMode"))
        assertFalse(splitCfg.getBoolean("subtitleUpcomingLyricsBlur"))
        val nebbia = tunings.getJSONObject("nebbia")
        assertTrue(nebbia.has("appear") && nebbia.getJSONArray("appear").length() > 0)
        assertTrue(nebbia.has("fade") && nebbia.getJSONArray("fade").length() > 0)
        assertTrue(nebbia.has("layouts") && nebbia.getJSONArray("layouts").length() > 0)
        assertTrue(nebbia.has("scenery") && nebbia.getJSONArray("scenery").length() > 0)
        assertTrue(tunings.has("tune"))
        assertEquals("folia", tunings.getJSONObject("tune").getString("character"))

        // Plain-text bottom second lyric overlay (<VisualizerSubtitleOverlay>) is always suppressed even when translations exist.
        val translatedCfg = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(
                    parsedLyrics = listOf(
                        com.example.foliaspatial.p7f3a9c12.model.LyricLine(
                            index = 0,
                            startMs = 0L,
                            endMs = 4000L,
                            text = "First love",
                            syllables = emptyList(),
                            translation = "初恋",
                        ),
                    ),
                ),
                transparent = true,
                spatialSplitDecor = true,
            ),
        )
        assertEquals(0.0, translatedCfg.getDouble("subtitleOverlayOpacity"), 0.001)
        assertFalse(translatedCfg.getBoolean("hideTranslationSubtitle"))
        assertTrue(translatedCfg.getBoolean("showSubtitleTranslation"))
        assertFalse(translatedCfg.getBoolean("subtitleUpcomingLyricsBlur"))
        assertEquals("both", translatedCfg.getString("subtitleContentMode"))
        assertEquals("translation|only", translatedCfg.getString("subtitleOverlayLayout"))

        // Verify 2-option plain ChromeThemeMode & 18-mode background ownership helper
        assertEquals(2, com.example.foliaspatial.p7f3a9c12.model.ChromeThemeMode.entries.size)
        assertEquals("浅色", com.example.foliaspatial.p7f3a9c12.model.ChromeThemeMode.LIGHT_PEARL.displayName)
        assertEquals("深色", com.example.foliaspatial.p7f3a9c12.model.ChromeThemeMode.OBSIDIAN_DARK.displayName)
        assertEquals(
            com.example.foliaspatial.p7f3a9c12.model.ChromeThemeMode.LIGHT_PEARL,
            com.example.foliaspatial.p7f3a9c12.model.ChromeThemeMode.fromId("auto_stage"),
        )
        assertTrue(FoliaVisualizerMode.LUMIERE.usesNativeFluidBackdrop())
        assertFalse(FoliaVisualizerMode.HANABI.usesNativeFluidBackdrop())
        assertFalse(FoliaVisualizerMode.STILL.usesNativeFluidBackdrop())
        assertFalse(FoliaVisualizerMode.METAPHOR.usesNativeFluidBackdrop())
        assertFalse(FoliaVisualizerMode.MACHI.usesNativeFluidBackdrop())
        assertFalse(FoliaVisualizerMode.TUNE.usesNativeFluidBackdrop())
        assertFalse(FoliaVisualizerMode.NEBBIA.usesNativeFluidBackdrop(com.example.foliaspatial.p7f3a9c12.model.NebbiaScenePreset.NIGHT))
        assertTrue(FoliaVisualizerMode.NEBBIA.usesNativeFluidBackdrop(com.example.foliaspatial.p7f3a9c12.model.NebbiaScenePreset.BACKDROP))
        assertTrue(FoliaVisualizerMode.HANABI.usesDedicatedStagePlane0Backdrop())
        assertTrue(FoliaVisualizerMode.STILL.usesDedicatedStagePlane0Backdrop())
        assertFalse(FoliaVisualizerMode.LUMIERE.usesDedicatedStagePlane0Backdrop())

        val hwTrack = com.example.foliaspatial.p7f3a9c12.model.TrackItem(
            id = "t1",
            title = "星海",
            artist = "Folia",
            album = "Space",
            durationMs = 180_000L,
            sourceType = com.example.foliaspatial.p7f3a9c12.model.MusicSourceType.DEMO_SHOWCASE,
        )
        val hwState = PlayerUiState(
            currentTrack = hwTrack,
            visualConfig = SpatialVisualConfig(
                handwritingEnabled = true,
                machiScene = com.example.foliaspatial.p7f3a9c12.model.MachiScenePreset.KOWLOON,
                nebbiaScene = com.example.foliaspatial.p7f3a9c12.model.NebbiaScenePreset.AQUARIUM,
                tuneCharacter = com.example.foliaspatial.p7f3a9c12.model.TuneCharacterPreset.GEMINI,
            ),
        )
        val stageHwJson = JSONObject(FoliaWebPayloadBuilder.buildConfigJson(hwState, transparent = false, isCompanion = false))
        val hwTunings = stageHwJson.getJSONObject("visualizerTunings")
        assertTrue(hwTunings.getJSONObject("classic").getBoolean("handwriting"))
        assertTrue(hwTunings.getJSONObject("fume").getBoolean("handwriting"))
        assertTrue(hwTunings.getJSONObject("partita").getBoolean("handwriting"))
        assertTrue(hwTunings.getJSONObject("cadenza").getBoolean("handwriting"))
        assertEquals("kowloon", hwTunings.getJSONObject("machi").getString("scene"))
        assertEquals("aquarium", hwTunings.getJSONObject("nebbia").getString("behind"))
        assertEquals("dew", hwTunings.getJSONObject("nebbia").getString("glass"))
        assertEquals("gemini", hwTunings.getJSONObject("tune").getString("character"))
        assertFalse(stageHwJson.isNull("nowPlayingCard"))

        val compHwJson = JSONObject(FoliaWebPayloadBuilder.buildConfigJson(hwState, transparent = true, isCompanion = true))
        assertTrue(compHwJson.isNull("nowPlayingCard"))
    }

    @Test
    fun backgroundBlocksMatchUpstreamSchemaAndNomandEffectsSerializeCleanly() {
        val baseState = PlayerUiState()
        val cfg = JSONObject(FoliaWebPayloadBuilder.buildConfigJson(baseState, transparent = false))
        val bg = cfg.getJSONObject("background")

        for (block in listOf("common", "latent", "monet", "nomand", "sora")) {
            assertTrue("Missing background.$block", bg.has(block))
        }

        val monet = bg.getJSONObject("monet").getJSONObject("tuning")
        assertEquals("cover-derived", monet.getString("backgroundSource"))
        assertEquals(8, monet.getInt("backgroundBlurPx"))
        assertEquals(0.30, monet.getDouble("backgroundWash"), 0.001)
        assertTrue(monet.getBoolean("backgroundDriftEnabled"))
        assertTrue(monet.getBoolean("backgroundStreaksEnabled"))

        val nomand = bg.getJSONObject("nomand").getJSONObject("tuning")
        assertEquals("cover-derived", nomand.getString("imageSource"))
        assertEquals(baseState.visualConfig.nomandEffectMode.id, nomand.getString("effect"))
        assertEquals("8x8", nomand.getString("ditheringType"))
        assertEquals(3, nomand.getInt("size"))
        assertEquals(4, nomand.getInt("colorSteps"))
        assertEquals(0.5, nomand.getDouble("flutedGlassSize"), 0.001)
        assertEquals(0.5, nomand.getDouble("flutedGlassDistortion"), 0.001)
        assertEquals(0.08, nomand.getDouble("flutedGlassBlur"), 0.001)
        assertEquals(0.36, nomand.getDouble("paperTextureContrast"), 0.001)
        assertEquals(0.45, nomand.getDouble("paperTextureRoughness"), 0.001)
        assertEquals(0.35, nomand.getDouble("paperTextureFiber"), 0.001)
        assertEquals(0.5, nomand.getDouble("halftoneDotsSize"), 0.001)
        assertEquals(1.25, nomand.getDouble("halftoneDotsRadius"), 0.001)
        assertEquals(0.42, nomand.getDouble("halftoneDotsContrast"), 0.001)
        assertEquals(0.45, nomand.getDouble("lensDistortionSpread"), 0.001)
        assertEquals(0.30, nomand.getDouble("lensDistortionBulge"), 0.001)
        assertEquals(0.65, nomand.getDouble("lensDistortionDispersion"), 0.001)
        assertEquals(baseState.visualConfig.backgroundOverlayEnabled, nomand.getBoolean("overlayEnabled"))
        assertEquals(baseState.visualConfig.backgroundOverlayOpacity.toDouble(), nomand.getDouble("overlayOpacity"), 0.001)

        val sora = bg.getJSONObject("sora").getJSONObject("tuning")
        assertFalse(sora.getBoolean("blank"))

        for (effect in NomandEffectMode.entries) {
            val effectState = baseState.copy(
                visualConfig = baseState.visualConfig.copy(nomandEffectMode = effect),
            )
            val effectJson = JSONObject(FoliaWebPayloadBuilder.buildConfigJson(effectState, transparent = false))
            val serializedEffect = effectJson
                .getJSONObject("background")
                .getJSONObject("nomand")
                .getJSONObject("tuning")
                .getString("effect")
            assertEquals("Expected nomand.tuning.effect to match ${effect.name}", effect.id, serializedEffect)
        }

        // Verify Main Stage keeps full heroScale even with transparent=true (Plane 0 fluid), while Companion scales down
        val mainTransparentCfg = JSONObject(FoliaWebPayloadBuilder.buildConfigJson(baseState, transparent = true, isCompanion = false))
        assertEquals(1.0, mainTransparentCfg.getJSONObject("visualizerTunings").getJSONObject("fume").getDouble("heroScale"), 0.001)
        val companionCfg = JSONObject(FoliaWebPayloadBuilder.buildConfigJson(baseState, transparent = true, isCompanion = true))
        assertEquals(0.86, companionCfg.getJSONObject("visualizerTunings").getJSONObject("fume").getDouble("heroScale"), 0.001)
        assertEquals("balanced", cfg.getJSONObject("visualizerTunings").getJSONObject("hanabi").getString("renderQuality"))
        assertTrue(cfg.getJSONObject("visualizerTunings").getJSONObject("hanabi").has("render"))
    }

    @Test
    fun nativeFluidBackdropProducesDistinctVividFramesAcrossAll5Engines() {
        val w = 32
        val h = 18
        val pal = CoverFluidPalette(
            deepBase = Color(0xFF0A0F14),
            primary = Color(0xFFE86A33),
            secondary = Color(0xFF2AA198),
            accent = Color(0xFFF5B841),
        )
        val cover = IntArray(64 * 36) { idx ->
            val x = idx % 64
            if (x < 32) 0xFFE86A33.toInt() else 0xFF2AA198.toInt()
        }
        val signatures = mutableMapOf<FoliaBackgroundMode, Double>()
        for (mode in FoliaBackgroundMode.entries) {
            val out = IntArray(w * h)
            renderFluidBackdropFrameArgb(
                outPixels = out,
                width = w,
                height = h,
                mode = mode,
                palette = pal,
                blurredCover64x36 = cover,
                timeSec = 2.5f,
                energy = 0.6f,
                vibrancy = 0.85f,
            )
            var sumR = 0.0
            var sumG = 0.0
            var sumB = 0.0
            for (argb in out) {
                sumR += (argb ushr 16) and 0xFF
                sumG += (argb ushr 8) and 0xFF
                sumB += argb and 0xFF
            }
            val avgR = sumR / out.size
            val avgG = sumG / out.size
            val avgB = sumB / out.size
            assertTrue("Expected vivid non-black output for $mode (R=$avgR,G=$avgG,B=$avgB)", (avgR + avgG + avgB) > 120.0)
            signatures[mode] = avgR * 100.0 + avgG * 10.0 + avgB
        }
        assertEquals("Expected distinct pixel signatures for all 5 fluid engines", 5, signatures.values.map { it.toInt() / 5 }.toSet().size)

        // Verify 隐现 (latent) pixel dithering vs fluid mesh vs combined produce distinct textures
        val ditherOut = IntArray(w * h)
        val meshOut = IntArray(w * h)
        val bothOut = IntArray(w * h)
        renderFluidBackdropFrameArgb(ditherOut, w, h, FoliaBackgroundMode.LATENT, pal, cover, 2.5f, 0.5f, 0.85f, LatentDisplayMode.DITHERING)
        renderFluidBackdropFrameArgb(meshOut, w, h, FoliaBackgroundMode.LATENT, pal, cover, 2.5f, 0.5f, 0.85f, LatentDisplayMode.MESH)
        renderFluidBackdropFrameArgb(bothOut, w, h, FoliaBackgroundMode.LATENT, pal, cover, 2.5f, 0.5f, 0.85f, LatentDisplayMode.BOTH)
        assertTrue("Expected dithering and mesh frames to differ", !ditherOut.contentEquals(meshOut))
        assertTrue("Expected both and mesh frames to differ", !bothOut.contentEquals(meshOut))
        assertTrue("Expected both and dithering frames to differ", !bothOut.contentEquals(ditherOut))
    }

    @Test
    fun coverFluidPaletteExtractorHandlesWarmCoolAndEmptyPixels() {
        val empty = extractCoverFluidPaletteFromArgbPixels(intArrayOf(), ThemePaletteId.AURORA)
        assertEquals(Color(ThemePaletteId.AURORA.deepBgHex), empty.deepBase)

        val pixels = IntArray(64) { i ->
            if (i < 32) 0xFFE86A33.toInt() else 0xFF2B6CB0.toInt()
        }
        val pal = extractCoverFluidPaletteFromArgbPixels(pixels, ThemePaletteId.FOLIA_NOIR)
        assertTrue("deepBase should remain dark for lyric readability", pal.deepBase.red < 0.25f && pal.deepBase.green < 0.25f)
        assertTrue("primary should lean warm", pal.primary.red > pal.primary.blue)
        assertTrue("secondary should lean cool", pal.secondary.blue > pal.secondary.red)
    }

    @Test
    fun monetSpatialFixesCssAppliesPerspectiveCompensatedGalleryMargins() {
        val stereoCss = com.example.foliaspatial.p7f3a9c12.ui.web.buildSpatialFixesCss(
            transparent = true,
            isCompanion = false,
            chromeVisible = true,
            modeId = "monet",
            spatialSplitDecor = true,
            zDepthDp = 78f,
            stageWidthDp = 1272f,
            stageHeightDp = 634f,
        )
        // Generous balanced gallery margins (104px outer left, 52px top / 48px bottom) + capped lyric rail height
        assertTrue("Expected generous outer left gallery margin (104px) in Monet stereo split, got: $stereoCss", stereoCss.contains("padding-left: 104px !important;"))
        assertTrue("Expected bottom plain-text subtitle overlay hidden, got: $stereoCss", stereoCss.contains("display: none !important; opacity: 0 !important;"))
        assertTrue("Expected right portrait clearance in Monet stereo split, got: $stereoCss", stereoCss.contains("padding-right: 398px !important;"))
        assertTrue("Expected balanced vertical padding in Monet stereo split, got: $stereoCss", stereoCss.contains("padding-top: 52px !important; padding-bottom: 48px !important;"))
        assertTrue("Expected Monet lyric rail height capped to stage height, got: $stereoCss", stereoCss.contains("height: clamp(210px, 304px, 304px) !important;"))
        assertTrue("Expected mirrored Monet rule to swap left/right insets", stereoCss.contains("[data-monet-mirrored]"))
        assertTrue("Expected description pill detached from flex mt-auto", stereoCss.contains("group/monet-description"))

        val flatCss = com.example.foliaspatial.p7f3a9c12.ui.web.buildSpatialFixesCss(
            transparent = false,
            isCompanion = false,
            chromeVisible = true,
            modeId = "monet",
            spatialSplitDecor = false,
            zDepthDp = 0f,
            stageWidthDp = 1272f,
            stageHeightDp = 634f,
        )
        assertTrue("Expected generous 104px outer gallery margin in flat Monet, got: $flatCss", flatCss.contains("padding-left: 104px !important;"))

        val nonMonetCss = com.example.foliaspatial.p7f3a9c12.ui.web.buildSpatialFixesCss(
            transparent = true,
            isCompanion = false,
            chromeVisible = true,
            modeId = "lumiere",
            spatialSplitDecor = true,
            zDepthDp = 78f,
            stageWidthDp = 1272f,
        )
        assertFalse("Monet rules must never leak into other visualizers", nonMonetCss.contains("2xl:px-20"))

        val insetCss = com.example.foliaspatial.p7f3a9c12.ui.web.buildSpatialFixesCss(
            transparent = true,
            isCompanion = false,
            chromeVisible = true,
            modeId = "lumiere",
            spatialSplitDecor = true,
            zDepthDp = 24f,
            stageWidthDp = 1272f,
            windowWidthDp = 1380f,
            windowHeightDp = 790f,
            stageStartDp = 54f,
            stageTopDp = 72f,
            stageEndDp = 54f,
            stageBottomDp = 84f,
            stageRevealAlpha = 1f,
            frustumScale = 0.978f,
        )
        assertTrue("Expected root-anchored #root fixed CSS framing, got: $insetCss", insetCss.contains("#root { position: fixed !important; left:"))
        assertTrue(
            "Expected #root CSS custom-property frustum scale transform, got: $insetCss",
            insetCss.contains("var(--folia-frustum-scale"),
        )
    }

    @Test
    fun partitaConfigAndSpatialFixesCssPreventLongLineHorizontalOverflow() {
        val partitaState = PlayerUiState(
            visualConfig = SpatialVisualConfig(
                visualizerMode = FoliaVisualizerMode.PARTITA,
                lyricsFontScale = 1.0f,
                partitaShowGuideLines = true,
            ),
        )
        val stageCfg = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = partitaState,
                transparent = true,
                spatialSplitDecor = true,
                isCompanion = false,
            ),
        )
        val stagePartita = stageCfg.getJSONObject("visualizerTunings").getJSONObject("partita")
        assertTrue(stagePartita.getBoolean("avoidOverlap"))
        assertTrue(stagePartita.getBoolean("showGuideLines"))
        assertEquals(18, stagePartita.getInt("staggerMin"))
        assertEquals(56, stagePartita.getInt("staggerMax"))
        assertEquals(0.84, stageCfg.getDouble("lyricsFontScale"), 0.01)

        val compCfg = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = partitaState,
                transparent = true,
                fontScaleBoost = 0.68f,
                isCompanion = true,
            ),
        )
        val compPartita = compCfg.getJSONObject("visualizerTunings").getJSONObject("partita")
        assertEquals(14, compPartita.getInt("staggerMin"))
        assertEquals(44, compPartita.getInt("staggerMax"))
        assertEquals(0.68 * 0.90, compCfg.getDouble("lyricsFontScale"), 0.01)

        val stageCss = com.example.foliaspatial.p7f3a9c12.ui.web.buildSpatialFixesCss(
            transparent = true,
            isCompanion = false,
            chromeVisible = true,
            modeId = "partita",
            spatialSplitDecor = true,
        )
        assertTrue("Expected symmetric 13% safe horizontal inset for Partita useOverlapFit", stageCss.contains("padding-left: 13% !important; padding-right: 13% !important;"))
        assertTrue("Expected Partita line box-sizing rule", stageCss.contains("#root [data-overlap-fit-line]"))
        assertTrue("Expected Partita row inline padding for guide-line alignment", stageCss.contains("#root [data-overlap-fit-row]"))

        val compCss = com.example.foliaspatial.p7f3a9c12.ui.web.buildSpatialFixesCss(
            transparent = true,
            isCompanion = true,
            chromeVisible = false,
            modeId = "partita",
        )
        assertTrue("Expected 11% safe horizontal inset for Companion Partita", compCss.contains("padding-left: 11% !important; padding-right: 11% !important;"))

        // Verify line-synced LRC is split into semantic-ready tokens sharing exact line [startTime, endTime]
        // ONLY for Partita (preserving stairs & guide-line width without faking karaoke timing).
        val lrcLines = listOf(
            com.example.foliaspatial.p7f3a9c12.model.LyricLine(
                index = 0,
                startMs = 29_000L,
                endMs = 34_000L,
                text = "这风褛我给你磨到有襟花",
                syllables = emptyList(),
                isSyntheticSyllables = true,
            ),
            com.example.foliaspatial.p7f3a9c12.model.LyricLine(
                index = 1,
                startMs = 35_000L,
                endMs = 39_500L,
                text = "Never gonna give you up!",
                syllables = emptyList(),
                isSyntheticSyllables = true,
            ),
        )
        val partitaLrcJson = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = partitaState.copy(parsedLyrics = lrcLines),
                transparent = true,
                spatialSplitDecor = true,
            ),
        )
        val lyricsObj = partitaLrcJson.getJSONObject("lyrics")
        assertFalse("Line-synced LRC must keep isWordByWord = false", lyricsObj.getBoolean("isWordByWord"))
        val cnWords = lyricsObj.getJSONArray("lines").getJSONObject(0).getJSONArray("words")
        assertEquals(11, cnWords.length())
        for (i in 0 until cnWords.length()) {
            val w = cnWords.getJSONObject(i)
            assertEquals(29.0, w.getDouble("startTime"), 1e-4)
            assertEquals(34.0, w.getDouble("endTime"), 1e-4)
        }
        val enWords = lyricsObj.getJSONArray("lines").getJSONObject(1).getJSONArray("words")
        assertEquals(6, enWords.length()) // "Never ", "gonna ", "give ", "you ", "up", "!"
        assertEquals("Never ", enWords.getJSONObject(0).getString("text"))
        assertEquals("!", enWords.getJSONObject(5).getString("text"))

        // Other modes keep a single whole-line word for line-synced LRC.
        val lumiereLrcJson = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(
                    parsedLyrics = lrcLines,
                    visualConfig = SpatialVisualConfig(visualizerMode = FoliaVisualizerMode.LUMIERE),
                ),
                transparent = true,
            ),
        )
        assertEquals(1, lumiereLrcJson.getJSONObject("lyrics").getJSONArray("lines").getJSONObject(0).getJSONArray("words").length())
    }
}
