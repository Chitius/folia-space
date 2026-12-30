package com.example.foliaspatial.p7f3a9c12

import com.example.foliaspatial.p7f3a9c12.model.BravaisDisplayMode
import com.example.foliaspatial.p7f3a9c12.model.FoliaBackgroundMode
import com.example.foliaspatial.p7f3a9c12.model.FoliaVisualizerMode
import com.example.foliaspatial.p7f3a9c12.model.LatentDisplayMode
import com.example.foliaspatial.p7f3a9c12.model.NomandEffectMode
import com.example.foliaspatial.p7f3a9c12.model.PlayerUiState
import com.example.foliaspatial.p7f3a9c12.model.SpatialVisualConfig
import com.example.foliaspatial.p7f3a9c12.ui.spatial.lerpBravaisChromeZ
import com.example.foliaspatial.p7f3a9c12.ui.web.FoliaWebPayloadBuilder
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UiDefaultsAndPendoloCompanionTest {

    @Test
    fun playerUiStateDefaultsToFadeAndDepthOff() {
        val state = PlayerUiState()
        assertEquals(BravaisDisplayMode.CLASSIC_RECT, state.bravaisDisplayMode)
        assertTrue(state.bravaisPosterTintEnabled)
        assertEquals(0.58f, state.bravaisBackdropOpacity, 0.001f)
        assertTrue(FoliaVisualizerMode.TILT.supportsSpatialLayerSplit)
    }

    @Test
    fun stageChromeZFlattensWhenStereoIsOff() {
        assertEquals(3.5f, lerpBravaisChromeZ(3.5f, 46f, 0f), 0.001f)
        assertEquals(46f, lerpBravaisChromeZ(3.5f, 46f, 1f), 0.001f)
    }

    @Test
    fun bravaisChromeZFlattensToMicroClearanceWhenDepthIsOff() {
        val flatBarZ = lerpBravaisChromeZ(6.5f, 94f, 0f)
        val domeBarZ = lerpBravaisChromeZ(6.5f, 94f, 1f)
        assertEquals(6.5f, flatBarZ, 0.001f)
        assertEquals(94f, domeBarZ, 0.001f)
        assertTrue(flatBarZ > 4.5f)
        assertTrue(flatBarZ < 10f)
        assertEquals(6.5f, lerpBravaisChromeZ(6.5f, 94f, -0.5f), 0.001f)
        assertEquals(94f, lerpBravaisChromeZ(6.5f, 94f, 1.5f), 0.001f)
    }

    @Test
    fun companionPendoloStereoConfigCentersFullGearInsideWindow() {
        val state = PlayerUiState()
        val stageW = 1180f
        val stageH = 520f
        val cfg = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = state,
                transparent = true,
                overrideModeId = "pendolo",
                spatialSplitDecor = true,
                isCompanion = true,
                stageWidthDp = stageW,
                stageHeightDp = stageH,
            ),
        )
        val pendolo = cfg.getJSONObject("visualizerTunings").getJSONObject("pendolo")
        assertEquals("none", pendolo.getString("showGearDecor"))
        val expectedBaseR = minOf(stageW, stageH) * 0.295
        val expectedWheelX = ((expectedBaseR * 1.25) / stageW).coerceIn(0.10, 0.42)
        assertEquals(expectedWheelX, pendolo.getDouble("wheelCenterX"), 0.001)
    }

    @Test
    fun styleAndBackgroundOrderMatchesUpstreamDesktopRegistry() {
        assertEquals(
            listOf(
                "tune", "sonnet", "tempera", "lumiere", "hanabi", "machi",
                "nebbia", "metaphor", "classic", "cadenza", "partita", "fume",
                "tilt", "claddagh", "monet", "pendolo", "cappella", "still",
            ),
            FoliaVisualizerMode.entries.map { it.id },
        )
        assertEquals(
            listOf("common", "monet", "nomand", "latent", "sora"),
            FoliaBackgroundMode.entries.map { it.id },
        )
        assertEquals(
            listOf("dithering", "mesh", "both"),
            LatentDisplayMode.entries.map { it.id },
        )

        val defaults = SpatialVisualConfig()
        assertEquals(FoliaVisualizerMode.LUMIERE, defaults.visualizerMode)
        assertEquals(FoliaBackgroundMode.LATENT, defaults.backgroundMode)
        assertEquals(LatentDisplayMode.BOTH, defaults.latentDisplayMode)
        assertEquals(NomandEffectMode.DITHERING, defaults.nomandEffectMode)
    }

    @Test
    fun classicAndTiltStageConfigAppliesSlightlySmallerFontScale() {
        val lumiereCfg = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(visualConfig = SpatialVisualConfig(visualizerMode = FoliaVisualizerMode.LUMIERE)),
                transparent = true,
                isCompanion = false,
            ),
        )
        val classicCfg = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(visualConfig = SpatialVisualConfig(visualizerMode = FoliaVisualizerMode.CLASSIC)),
                transparent = true,
                isCompanion = false,
            ),
        )
        val tiltCfg = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(visualConfig = SpatialVisualConfig(visualizerMode = FoliaVisualizerMode.TILT)),
                transparent = true,
                isCompanion = false,
            ),
        )
        assertEquals(1.0, lumiereCfg.getDouble("lyricsFontScale"), 0.001)
        assertEquals(0.90, classicCfg.getDouble("lyricsFontScale"), 0.001)
        assertEquals(0.90, tiltCfg.getDouble("lyricsFontScale"), 0.001)
    }
}
