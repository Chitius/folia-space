package com.example.foliaspatial.p7f3a9c12

import com.example.foliaspatial.p7f3a9c12.model.FoliaVisualizerMode
import com.example.foliaspatial.p7f3a9c12.model.FoliumModManifest
import com.example.foliaspatial.p7f3a9c12.model.FoliumPicoSpatialMeta
import com.example.foliaspatial.p7f3a9c12.model.FoliumRegisteredVisualizer
import com.example.foliaspatial.p7f3a9c12.model.FoliumSpatialMode
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.PlayerUiState
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.model.VisualizerStageSurface
import com.example.foliaspatial.p7f3a9c12.model.resolveVisualizerForSurface
import com.example.foliaspatial.p7f3a9c12.platform.LaunchModeBus
import com.example.foliaspatial.p7f3a9c12.ui.web.FoliaWebPayloadBuilder
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompanionAndBusTest {

    @Test
    fun transparentConfigIncludesZeroDarkFieldAndFumeOverrides() {
        val state = PlayerUiState(
            currentTrack = TrackItem(
                id = "t1",
                title = "Demo",
                artist = "Folia",
                album = "Spatial",
                durationMs = 120_000L,
                sourceType = MusicSourceType.DEMO_SHOWCASE,
                sourceRef = "t1",
            ),
        )
        val raw = FoliaWebPayloadBuilder.buildConfigJson(
            state = state,
            transparent = true,
            overrideModeId = "lumiere",
        )
        val json = JSONObject(raw)
        assertTrue(json.getBoolean("transparentBackground"))
        assertTrue(json.getJSONObject("background").getBoolean("transparent"))
        assertEquals("lumiere", json.getString("visualizerMode"))

        val tunings = json.getJSONObject("visualizerTunings")
        val lumiere = tunings.getJSONObject("lumiere")
        assertEquals(0.0, lumiere.getDouble("darkField"), 0.0001)
        assertFalse(lumiere.getBoolean("textOnly"))
        assertEquals(1.0, lumiere.getDouble("echo"), 0.0001)
        assertTrue(lumiere.getBoolean("lineArt"))
        assertTrue(lumiere.getBoolean("overlayFrame"))

        val compJson = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = state,
                transparent = true,
                isCompanion = true,
                overrideModeId = "lumiere",
            ),
        )
        val compLumiere = compJson.getJSONObject("visualizerTunings").getJSONObject("lumiere")
        assertFalse(compLumiere.getBoolean("overlayFrame"))
        assertTrue(compLumiere.getBoolean("lineArt"))
        val compFume = compJson.getJSONObject("visualizerTunings").getJSONObject("fume")
        assertFalse(compFume.getBoolean("disableGeometricBackground"))
        assertEquals(0.34, compFume.getDouble("backgroundObjectOpacity"), 0.0001)
    }

    @Test
    fun launchModeBusMountHandoffAndChromeFlagsWork() {
        try {
            LaunchModeBus.setMainStudioMounted(true)
            assertTrue(LaunchModeBus.isMainStudioMounted.value)
            LaunchModeBus.setCompanionMounted(true)
            assertTrue(LaunchModeBus.isCompanionMounted.value)
            LaunchModeBus.setMainStudioMounted(false)
            assertFalse(LaunchModeBus.isMainStudioMounted.value)
            LaunchModeBus.setCompanionMounted(false)
            assertFalse(LaunchModeBus.isCompanionMounted.value)

            LaunchModeBus.setChromeForceHidden(true)
            assertEquals(true, LaunchModeBus.chromeForceHidden.value)
            LaunchModeBus.clearChromeOverrideOnTouch()
            assertNull(LaunchModeBus.chromeForceHidden.value)

            LaunchModeBus.setCompanionMode("fume")
            assertEquals("fume", LaunchModeBus.companionModeId.value)
            listOf(
                "hanabi",
                "pendolo",
                "claddagh",
                "partita",
                "tilt",
                "monet",
                "still",
                "cadenza",
                "lumiere",
                "cappella",
                "classic",
            ).forEach { mode ->
                LaunchModeBus.setCompanionMode(mode)
                assertEquals(mode, LaunchModeBus.companionModeId.value)
            }
            LaunchModeBus.setCompanionMode("invalid_mode")
            assertEquals("classic", LaunchModeBus.companionModeId.value)
            LaunchModeBus.setCompanionMode("diorama")
            assertEquals("classic", LaunchModeBus.companionModeId.value)
        } finally {
            LaunchModeBus.setMainStudioMounted(false)
            LaunchModeBus.setCompanionMounted(false)
        }
    }

    @Test
    fun claddaghConfigPositionsLyricsAboveRingGapInMainStageAndCompanion() {
        val state = PlayerUiState()
        val mainStereo = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = state,
                transparent = true,
                overrideModeId = "claddagh",
                spatialSplitDecor = true,
                isCompanion = false,
            ),
        ).getJSONObject("visualizerTunings").getJSONObject("claddagh")
        assertEquals(20, mainStereo.getInt("ellipseTiltDeg"))
        assertEquals(1.24, mainStereo.getDouble("radiusScale"), 1e-4)
        assertEquals(-1.15, mainStereo.getDouble("positionX"), 1e-4)
        assertEquals(-5.6, mainStereo.getDouble("positionY"), 1e-4)
        assertFalse(mainStereo.getBoolean("showAxisLine"))

        val companion = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = state,
                transparent = true,
                overrideModeId = "claddagh",
                spatialSplitDecor = true,
                isCompanion = true,
            ),
        ).getJSONObject("visualizerTunings").getJSONObject("claddagh")
        assertEquals(0, companion.getInt("ellipseTiltDeg"))
        assertEquals(0.84, companion.getDouble("radiusScale"), 1e-4)
        assertEquals(0.0, companion.getDouble("positionX"), 1e-4)
        assertEquals(-5.2, companion.getDouble("positionY"), 1e-4)
        assertFalse(companion.getBoolean("showAxisLine"))
    }

    @Test
    fun visualizerSurfaceSyncPreservesCompatibleStylesAndEmitsFallbackNoticeOnIncompatible() {
        // 1. Compatible built-in preserved 1:1 from Main Stage -> Companion
        val preserveCladdagh = resolveVisualizerForSurface(
            targetSurface = VisualizerStageSurface.COMPANION,
            currentBuiltInMode = FoliaVisualizerMode.CLADDAGH,
            visualModsEnabled = false,
            activeModVisualizerId = null,
            registeredVisualizers = emptyList(),
            installedVisualMods = emptyList(),
            surfaceOverrides = emptyMap(),
            lastCompanionCompatibleMode = FoliaVisualizerMode.LUMIERE,
        )
        assertEquals(FoliaVisualizerMode.CLADDAGH, preserveCladdagh.targetBuiltInMode)
        assertNull(preserveCladdagh.targetModVisualizerId)
        assertNull(preserveCladdagh.fallbackNotice)

        // 2. Incompatible built-in (MACHI) falls back with exact toast notice
        val fallbackMachi = resolveVisualizerForSurface(
            targetSurface = VisualizerStageSurface.COMPANION,
            currentBuiltInMode = FoliaVisualizerMode.MACHI,
            visualModsEnabled = false,
            activeModVisualizerId = null,
            registeredVisualizers = emptyList(),
            installedVisualMods = emptyList(),
            surfaceOverrides = emptyMap(),
            lastCompanionCompatibleMode = FoliaVisualizerMode.CLADDAGH,
        )
        assertEquals(FoliaVisualizerMode.CLADDAGH, fallbackMachi.targetBuiltInMode)
        assertEquals("町景 样式不兼容当前舞台，已切换为 回环", fallbackMachi.fallbackNotice)

        // 3. Opaque community mod falls back cleanly with notice, while transparent mod is preserved
        val opaqueModId = "mod:opaque-3d:stage"
        val opaqueViz = FoliumRegisteredVisualizer(
            fullId = opaqueModId,
            modId = "opaque-3d",
            localId = "stage",
            label = "幻境舞台",
            hostBackground = false,
        )
        val opaqueManifest = FoliumModManifest(
            id = "opaque-3d",
            name = "幻境舞台",
            version = "1.0.0",
            author = "Community",
            description = "",
            clientEntry = "client.mjs",
            foliaSpace = FoliumPicoSpatialMeta(picoOptimized = true, spatialMode = FoliumSpatialMode.OPAQUE_STAGE),
        )
        val fallbackOpaqueMod = resolveVisualizerForSurface(
            targetSurface = VisualizerStageSurface.COMPANION,
            currentBuiltInMode = FoliaVisualizerMode.LUMIERE,
            visualModsEnabled = true,
            activeModVisualizerId = opaqueModId,
            registeredVisualizers = listOf(opaqueViz),
            installedVisualMods = listOf(opaqueManifest),
            surfaceOverrides = emptyMap(),
        )
        assertNull(fallbackOpaqueMod.targetModVisualizerId)
        assertEquals(FoliaVisualizerMode.LUMIERE, fallbackOpaqueMod.targetBuiltInMode)
        assertEquals("幻境舞台 样式不兼容当前舞台，已切换为 绘光", fallbackOpaqueMod.fallbackNotice)

        val transModId = "mod:aurora:text"
        val transViz = FoliumRegisteredVisualizer(
            fullId = transModId,
            modId = "aurora",
            localId = "text",
            label = "虹光",
            hostBackground = true,
        )
        val keepTransMod = resolveVisualizerForSurface(
            targetSurface = VisualizerStageSurface.COMPANION,
            currentBuiltInMode = FoliaVisualizerMode.LUMIERE,
            visualModsEnabled = true,
            activeModVisualizerId = transModId,
            registeredVisualizers = listOf(transViz),
            installedVisualMods = emptyList(),
            surfaceOverrides = emptyMap(),
        )
        assertEquals(transModId, keepTransMod.targetModVisualizerId)
        assertNull(keepTransMod.fallbackNotice)

        // 4. Companion -> Main Stage preserves exact active built-in or mod
        val backToMain = resolveVisualizerForSurface(
            targetSurface = VisualizerStageSurface.MAIN_STAGE,
            currentBuiltInMode = FoliaVisualizerMode.PARTITA,
            visualModsEnabled = true,
            activeModVisualizerId = transModId,
            registeredVisualizers = listOf(transViz),
            installedVisualMods = emptyList(),
            surfaceOverrides = emptyMap(),
        )
        assertEquals(FoliaVisualizerMode.PARTITA, backToMain.targetBuiltInMode)
        assertEquals(transModId, backToMain.targetModVisualizerId)
        assertNull(backToMain.fallbackNotice)
    }
}
