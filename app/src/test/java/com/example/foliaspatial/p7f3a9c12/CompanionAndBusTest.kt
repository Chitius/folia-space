package com.example.foliaspatial.p7f3a9c12

import com.example.foliaspatial.p7f3a9c12.model.PlayerUiState
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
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
}
