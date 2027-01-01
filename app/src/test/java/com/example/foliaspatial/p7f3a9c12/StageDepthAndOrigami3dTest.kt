package com.example.foliaspatial.p7f3a9c12

import androidx.compose.ui.graphics.Color
import com.example.foliaspatial.p7f3a9c12.model.AiDualTheme
import com.example.foliaspatial.p7f3a9c12.model.AiSongThemeVariant
import com.example.foliaspatial.p7f3a9c12.model.FoliaStageSceneMode
import com.example.foliaspatial.p7f3a9c12.model.FoliaVisualizerMode
import com.example.foliaspatial.p7f3a9c12.model.MonetPortraitStyle
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.PlayerUiState
import com.example.foliaspatial.p7f3a9c12.model.SpatialVisualConfig
import com.example.foliaspatial.p7f3a9c12.model.ThemePaletteId
import com.example.foliaspatial.p7f3a9c12.ui.spatial.BravaisWallTransitionController
import com.example.foliaspatial.p7f3a9c12.ui.spatial.BravaisWallTransitionKind
import com.example.foliaspatial.p7f3a9c12.ui.spatial.COLD_LAUNCH_LIFT_DP
import com.example.foliaspatial.p7f3a9c12.ui.spatial.COLD_LAUNCH_TOTAL_MS
import com.example.foliaspatial.p7f3a9c12.ui.spatial.CoverFluidPalette
import com.example.foliaspatial.p7f3a9c12.ui.spatial.ICE_SKATE_REST_HOVER_TRIGGER_Z_DP
import com.example.foliaspatial.p7f3a9c12.ui.spatial.ICE_SKATE_WALL_Z_DP
import com.example.foliaspatial.p7f3a9c12.ui.spatial.IceSkateTemplates
import com.example.foliaspatial.p7f3a9c12.ui.spatial.ObsidianDarkChromePalette
import com.example.foliaspatial.p7f3a9c12.ui.spatial.StageSceneGeometry
import com.example.foliaspatial.p7f3a9c12.ui.spatial.VerticalTitleSegment
import com.example.foliaspatial.p7f3a9c12.ui.spatial.WALL_WAVE_LIFT_DP
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeClippedMagneticCardVerticalSlice
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeRestHoverTileZDp
import com.example.foliaspatial.p7f3a9c12.ui.spatial.extractCoverFluidPaletteFromArgbPixels
import com.example.foliaspatial.p7f3a9c12.ui.spatial.filterTopBarVisibleSources
import com.example.foliaspatial.p7f3a9c12.ui.spatial.WALL_HALO_DARK_GREY
import com.example.foliaspatial.p7f3a9c12.ui.spatial.WALL_HALO_LIGHT_GREY
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeClippedQuickActionsRect
import com.example.foliaspatial.p7f3a9c12.ui.spatial.resolveWallThemeHaloColor
import com.example.foliaspatial.p7f3a9c12.ui.spatial.sampleCladdaghOrbitPoint
import com.example.foliaspatial.p7f3a9c12.ui.spatial.selectIceSkateTemplateIndex
import com.example.foliaspatial.p7f3a9c12.ui.spatial.wrapVerticalEditorialTitleColumns
import com.example.foliaspatial.p7f3a9c12.ui.web.FoliaWebPayloadBuilder
import com.example.foliaspatial.p7f3a9c12.ui.web.buildSpatialFixesCss
import com.example.foliaspatial.p7f3a9c12.ui.web.visualizerClipsToShapedCanvasInStereo
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StageDepthAndOrigami3dTest {

    @Test
    fun stageDepthPlan_staysNonNegativeForPlanarWindowAndChromeAlwaysBeatsWebView() {
        val depths = floatArrayOf(12f, 24f, 38f)

        for (depth in depths) {
            for (splitOn in booleanArrayOf(true, false)) {
                val plan = StageSceneGeometry.computeStageDepthPlan(
                    isExploreWall = false,
                    isSpatialSplitEffective = splitOn,
                    requestedZDepthDp = depth,
                    minZDepthDp = 12f,
                    maxZDepthDp = 38f,
                    midDepthFraction = 0.46f,
                )
                val chromeZ = StageSceneGeometry.computeSafeChromeStereoZDp(plan.plane2WebZDp)
                val popoverZ = StageSceneGeometry.computeSafeStagePopoverZDp(plan.plane2WebZDp)
                assertTrue(plan.plane0BaseZDp >= 0f)
                assertTrue(plan.plane1WorldZDp >= 0f)
                assertTrue(plan.plane2WebZDp >= plan.plane0BaseZDp)
                assertTrue(
                    "Chrome Z ($chromeZ) must stay strictly >=16dp IN FRONT of WebView Z (${plan.plane2WebZDp})",
                    chromeZ >= plan.plane2WebZDp + StageSceneGeometry.CHROME_AHEAD_OF_WEB_MARGIN_DP &&
                        chromeZ >= StageSceneGeometry.STAGE_CHROME_STEREO_Z_DP,
                )
                assertTrue("Popover Z ($popoverZ) must sit strictly ahead of Chrome Z ($chromeZ)", popoverZ > chromeZ)
            }
        }
    }

    @Test
    fun stageDepthPlan_preservesExactStereoSeparationAcrossSliderRange() {
        for (req in floatArrayOf(12f, 24f, 38f)) {
            val plan = StageSceneGeometry.computeStageDepthPlan(
                isExploreWall = false,
                isSpatialSplitEffective = true,
                requestedZDepthDp = req,
                minZDepthDp = 12f,
                maxZDepthDp = 38f,
                midDepthFraction = 0.46f,
            )
            assertEquals(0f, plan.plane0BaseZDp, 0.01f)
            assertEquals(req, plan.plane2WebZDp, 0.01f)
            assertEquals(req, plan.totalSeparationDp, 0.01f)
            assertEquals(req * 0.46f, plan.plane1SeparationDp, 0.01f)
        }
    }

    @Test
    fun webCss_clipsFullFieldStylesToExactUnscaledHeartAndCircleWithZeroBlackExterior() {
        val fullFieldModes = listOf("lumiere", "fume", "hanabi", "sonnet", "metaphor", "nebbia", "tempera", "tune", "machi")
        for (mode in fullFieldModes) {
            assertTrue("Expected $mode to clip to shaped canvas even in stereo", visualizerClipsToShapedCanvasInStereo(mode))
            val isOpaqueWeb = mode in setOf("metaphor", "nebbia", "tempera", "tune", "machi")
            for (scene in listOf(FoliaStageSceneMode.HEART_PULSE, FoliaStageSceneMode.VINYL_OCULAR)) {
                for (stereo in booleanArrayOf(true, false)) {
                    val css = buildSpatialFixesCss(
                        transparent = !isOpaqueWeb,
                        isCompanion = false,
                        chromeVisible = true,
                        modeId = mode,
                        spatialSplitDecor = stereo,
                        stageWidthDp = 1272f,
                        stageHeightDp = 676f,
                        windowWidthDp = 1380f,
                        windowHeightDp = 790f,
                        stageStartDp = 54f,
                        stageTopDp = 30f,
                        stageEndDp = 54f,
                        stageBottomDp = 84f,
                        stageSceneMode = scene,
                    )
                    val rootLine = css.lines().first { it.startsWith("#root {") }
                    val wrapperLine = css.lines().first { it.startsWith("#root > div.overflow-hidden {") }
                    val vizLine = css.lines().first { it.startsWith("#root > div.overflow-hidden > :not([data-now-playing-card]) {") }

                    assertTrue("$mode/$scene: #root must stay transparent (no pure-black exterior!)", rootLine.contains("background: transparent !important"))
                    assertTrue("$mode/$scene: #root transform must multiply --folia-beat-scale for beat sync", rootLine.contains("var(--folia-beat-scale, 1)"))
                    assertTrue("$mode/$scene: wrapper must stay transparent & unclipped for NowPlaying card", wrapperLine.contains("background: transparent !important") && wrapperLine.contains("clip-path: none !important"))
                    val isSoftOverflowStereo = stereo && !isOpaqueWeb && (mode == "lumiere" || mode == "fume")
                    if (isSoftOverflowStereo) {
                        assertTrue(
                            "$mode/$scene (stereo=true): must use feathered overflow mask-image instead of hard clip-path",
                            vizLine.contains("mask-image: ") && vizLine.contains("clip-path: none !important") && vizLine.contains("left: -24px !important"),
                        )
                    } else {
                        assertTrue(
                            "$mode/$scene (stereo=$stereo): visualizer child must clip at exact 100% scale (transform: none!)",
                            vizLine.contains("clip-path: ") && !vizLine.contains("clip-path: none") && vizLine.contains("transform: none !important"),
                        )
                    }
                    assertTrue("Community mod hosts must respect $scene clip-path", css.contains("#root > [data-folium-host] { clip-path: "))
                    assertTrue(
                        "NowPlaying card stays anchored cleanly inside shaped full-field canvas",
                        css.contains("#root [data-now-playing-card]") && css.contains("left: 50% !important"),
                    )
                }
            }
        }
    }

    @Test
    fun webCss_allowsDiscreteStereoBreakoutAndAlignsFlat2dClipWithoutShrinkingHeart() {
        for (mode in listOf("cappella", "monet", "partita", "classic", "claddagh", "pendolo")) {
            assertFalse("Expected $mode to break out in stereo", visualizerClipsToShapedCanvasInStereo(mode))
        }
        for (scene in listOf(FoliaStageSceneMode.HEART_PULSE, FoliaStageSceneMode.VINYL_OCULAR)) {
            val stereoCss = buildSpatialFixesCss(
                transparent = true,
                isCompanion = false,
                chromeVisible = true,
                modeId = "cappella",
                spatialSplitDecor = true,
                stageWidthDp = 1272f,
                stageHeightDp = 676f,
                windowWidthDp = 1380f,
                windowHeightDp = 790f,
                stageStartDp = 54f,
                stageTopDp = 30f,
                stageEndDp = 54f,
                stageBottomDp = 84f,
                stageSceneMode = scene,
            )
            val stereoVizLine = stereoCss.lines().first { it.startsWith("#root > div.overflow-hidden > :not([data-now-playing-card]) {") }
            assertTrue("Stereo breakout on $scene must disable clip-path & keep overflow: visible", stereoVizLine.contains("clip-path: none !important") && stereoVizLine.contains("overflow: visible !important"))

            val flatCss = buildSpatialFixesCss(
                transparent = true,
                isCompanion = false,
                chromeVisible = true,
                modeId = "cappella",
                spatialSplitDecor = false,
                stageWidthDp = 1272f,
                stageHeightDp = 676f,
                windowWidthDp = 1380f,
                windowHeightDp = 790f,
                stageStartDp = 54f,
                stageTopDp = 30f,
                stageEndDp = 54f,
                stageBottomDp = 84f,
                stageSceneMode = scene,
            )
            val flatVizLine = flatCss.lines().first { it.startsWith("#root > div.overflow-hidden > :not([data-now-playing-card]) {") }
            assertTrue(
                "Flat 2D mode on $scene must clip visualizer at exact 100% scale (transform: none!)",
                flatVizLine.contains("clip-path: ") && !flatVizLine.contains("clip-path: none") && flatVizLine.contains("transform: none !important"),
            )
        }
    }

    @Test
    fun stageFixes_sonnetVignetteCappellaSpacingModClipAndColdLaunchBehaveCorrectly() {
        // 1) Sonnet disables Web postProcessVignette on transparent stages (rendered natively on Plane 0 instead)
        val sonnetTransparent = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(visualConfig = SpatialVisualConfig(visualizerMode = FoliaVisualizerMode.SONNET, filmPostProcessEnabled = true)),
                transparent = true,
                spatialSplitDecor = true,
            ),
        ).getJSONObject("visualizerTunings").getJSONObject("sonnet")
        assertEquals(0.0, sonnetTransparent.getDouble("postProcessVignette"), 1e-4)
        assertTrue(sonnetTransparent.getBoolean("postProcessEnabled"))

        // 2) Cappella narrows conversation column on Rect and narrows further on Heart/Circle
        val capRect = buildSpatialFixesCss(
            transparent = true, isCompanion = false, chromeVisible = true, modeId = "cappella",
            spatialSplitDecor = true, stageStartDp = 54f, stageTopDp = 30f, stageEndDp = 54f, stageBottomDp = 84f,
            stageSceneMode = FoliaStageSceneMode.NONE,
        )
        val capHeart = buildSpatialFixesCss(
            transparent = true, isCompanion = false, chromeVisible = true, modeId = "cappella",
            spatialSplitDecor = true, stageStartDp = 54f, stageTopDp = 30f, stageEndDp = 54f, stageBottomDp = 84f,
            stageSceneMode = FoliaStageSceneMode.HEART_PULSE,
        )
        val capCircle = buildSpatialFixesCss(
            transparent = true, isCompanion = false, chromeVisible = true, modeId = "cappella",
            spatialSplitDecor = true, stageStartDp = 54f, stageTopDp = 30f, stageEndDp = 54f, stageBottomDp = 84f,
            stageSceneMode = FoliaStageSceneMode.VINYL_OCULAR,
        )
        assertTrue(capRect.contains("max-width: min(680px, 74%) !important;"))
        assertTrue(capRect.contains("div.relative.shrink-0:has(> div.rounded-3xl) { width: fit-content !important;"))
        assertTrue(capHeart.contains("max-width: min(510px, 60%) !important;"))
        assertTrue(capCircle.contains("max-width: min(480px, 56%) !important;"))
        assertTrue(capRect.contains("#root > [data-folium-host] { border-radius: 26px !important;"))

        val capCompanion = buildSpatialFixesCss(
            transparent = true, isCompanion = true, chromeVisible = true, modeId = "cappella",
            spatialSplitDecor = false, stageSceneMode = FoliaStageSceneMode.NONE,
        )
        assertTrue(capCompanion.contains("div.relative.shrink-0:has(> div.rounded-3xl) { width: fit-content !important;"))

        val claddaghStereoCfg = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(visualConfig = SpatialVisualConfig(visualizerMode = FoliaVisualizerMode.CLADDAGH)),
                transparent = true,
                spatialSplitDecor = true,
            ),
        ).getJSONObject("visualizerTunings").getJSONObject("claddagh")
        assertEquals(-1.15, claddaghStereoCfg.getDouble("positionX"), 1e-4)
        assertEquals(-5.6, claddaghStereoCfg.getDouble("positionY"), 1e-4)

        // 3) Feathered SVG/radial mask helper produces valid masks across all 3 scenes
        val rectMask = StageSceneGeometry.buildStageSceneFeatheredMaskCss(FoliaStageSceneMode.NONE, 1272f, 676f, 24f, 20f, 24f, 22f)
        val circleMask = StageSceneGeometry.buildStageSceneFeatheredMaskCss(FoliaStageSceneMode.VINYL_OCULAR, 1272f, 676f, 24f, 20f, 24f, 22f)
        val heartMask = StageSceneGeometry.buildStageSceneFeatheredMaskCss(FoliaStageSceneMode.HEART_PULSE, 1272f, 676f, 24f, 20f, 24f, 22f)
        assertTrue(rectMask.startsWith("url(\"data:image/svg+xml,") && rectMask.contains("feGaussianBlur"))
        assertTrue(circleMask.startsWith("radial-gradient(circle at "))
        assertTrue(heartMask.startsWith("url(\"data:image/svg+xml,") && heartMask.contains("polygon"))

        // 4) Cold launch diagonal lift-in matches source-switch lift parameters & hold behavior
        assertEquals(WALL_WAVE_LIFT_DP, COLD_LAUNCH_LIFT_DP, 0.01f)
        assertEquals(760f, COLD_LAUNCH_TOTAL_MS, 0.01f)
        val ctrl = BravaisWallTransitionController()
        ctrl.beginColdLaunchHold()
        assertTrue(ctrl.isActiveState.value)
        assertEquals(BravaisWallTransitionKind.COLD_LAUNCH_LIFT_IN, ctrl.kind)
        assertEquals(0f, ctrl.elapsedMsState.floatValue, 0.01f)
        ctrl.launchColdLaunchWave()
        assertTrue(ctrl.isActiveState.value)
        assertEquals(BravaisWallTransitionKind.COLD_LAUNCH_LIFT_IN, ctrl.kind)

        // 5) Fresh-install defaults: 节拍律动 & 轮廓流光 default OFF
        val freshCfg = SpatialVisualConfig()
        assertFalse(freshCfg.sceneBeatReactive)
        assertFalse(freshCfg.sceneBorderGlow)

        // 6) Top bar shows ONLY logged-in/ready sources + LOCAL_DEVICE
        val loggedInOnly = filterTopBarVisibleSources(
            enabledSources = listOf(MusicSourceType.QQ_MUSIC, MusicSourceType.KUGOU_MUSIC, MusicSourceType.NETEASE_CLOUD, MusicSourceType.LOCAL_DEVICE),
            qqLoggedIn = false,
            kugouLoggedIn = true,
            neteaseLoggedIn = false,
            subsonicReady = false,
            bridgeConnected = false,
        )
        assertEquals(listOf(MusicSourceType.KUGOU_MUSIC, MusicSourceType.LOCAL_DEVICE), loggedInOnly)
        val noneLoggedIn = filterTopBarVisibleSources(
            enabledSources = listOf(MusicSourceType.QQ_MUSIC, MusicSourceType.KUGOU_MUSIC, MusicSourceType.LOCAL_DEVICE),
            qqLoggedIn = false,
            kugouLoggedIn = false,
            neteaseLoggedIn = false,
            subsonicReady = false,
            bridgeConnected = false,
        )
        assertEquals(listOf(MusicSourceType.LOCAL_DEVICE), noneLoggedIn)

        // 7) Long collection spine titles wrap cleanly across multiple vertical-rl columns without truncation
        val wrapped = wrapVerticalEditorialTitleColumns("今天从《インスタントブルー》听起|私人雷达", maxUnitsPerColumn = 14, maxColumns = 3)
        assertEquals(2, wrapped.size)
        val flatText = wrapped.flatten().joinToString("") { seg ->
            when (seg) {
                is VerticalTitleSegment.UprightChar -> seg.ch
                is VerticalTitleSegment.RotatedRun -> seg.text
            }
        }
        assertEquals("今天从《インスタントブルー》听起|私人雷达", flatText)

        // 8) Claddagh Plane-1 orbit uses exact pinhole-perspective projection of a 3D circle,
        //    algebraically guaranteeing a smooth convex ellipse ((x-cx)/a)^2 + ((y-cy)/b)^2 == 1
        //    with zero far-arc inward pinch while preserving perspective velocity.
        val r = 500f
        val cx = 640f
        val cy = 360f
        val a = r * 0.72f
        val b = r * 0.115f
        val frontApex = sampleCladdaghOrbitPoint(0f, cx, cy, r)
        val backApex = sampleCladdaghOrbitPoint(Math.PI.toFloat(), cx, cy, r)
        val frontShoulder = sampleCladdaghOrbitPoint((Math.PI * 0.35).toFloat(), cx, cy, r)
        val backShoulder = sampleCladdaghOrbitPoint((Math.PI * 0.65).toFloat(), cx, cy, r)
        assertEquals(cx, frontApex.x, 0.02f)
        assertEquals(cy + b, frontApex.y, 0.02f)
        assertEquals(cx, backApex.x, 0.02f)
        assertEquals(cy - b, backApex.y, 0.02f)
        for (i in 0 until 72) {
            val theta = (i.toDouble() / 72.0 * Math.PI * 2.0).toFloat()
            val pt = sampleCladdaghOrbitPoint(theta, cx, cy, r)
            val dx = (pt.x - cx) / a
            val dy = (pt.y - cy) / b
            val conicValue = dx * dx + dy * dy
            assertEquals("Point at theta=$theta must lie strictly on exact convex ellipse", 1.0f, conicValue, 1e-4f)
        }
        assertTrue("Perspective velocity makes near shoulder travel farther than far shoulder", frontShoulder.x > backShoulder.x)
    }

    @Test
    fun readabilityOverlay_defaultsOn35AndEmitsLatentAndNomandTuning() {
        val fresh = SpatialVisualConfig()
        assertTrue("可读性叠色 defaults ON to match Desktop Folia", fresh.backgroundOverlayEnabled)
        assertEquals(0.35f, fresh.backgroundOverlayOpacity, 1e-4f)

        val defaultJson = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(visualConfig = fresh),
                transparent = false,
            ),
        )
        val defaultBg = defaultJson.getJSONObject("background")
        val defaultLatent = defaultBg.getJSONObject("latent").getJSONObject("tuning")
        val defaultNomand = defaultBg.getJSONObject("nomand").getJSONObject("tuning")
        assertTrue(defaultLatent.getBoolean("overlayEnabled"))
        assertEquals(0.35, defaultLatent.getDouble("overlayOpacity"), 1e-4)
        assertTrue(defaultNomand.getBoolean("overlayEnabled"))
        assertEquals(0.35, defaultNomand.getDouble("overlayOpacity"), 1e-4)

        val custom = fresh.copy(backgroundOverlayEnabled = false, backgroundOverlayOpacity = 0.60f)
        val customJson = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(visualConfig = custom),
                transparent = false,
            ),
        )
        val customBg = customJson.getJSONObject("background")
        val customLatent = customBg.getJSONObject("latent").getJSONObject("tuning")
        val customNomand = customBg.getJSONObject("nomand").getJSONObject("tuning")
        assertFalse(customLatent.getBoolean("overlayEnabled"))
        assertEquals(0.60, customLatent.getDouble("overlayOpacity"), 1e-4)
        assertFalse(customNomand.getBoolean("overlayEnabled"))
        assertEquals(0.60, customNomand.getDouble("overlayOpacity"), 1e-4)
    }

    @Test
    fun wallThemeHaloAndDarkChromeBorders_honorAllThemeModesAndRestrainedStrokes() {
        val fakeCoverPalette = CoverFluidPalette(
            deepBase = Color(0xFF102030),
            primary = Color(0xFF204060),
            secondary = Color(0xFF306090),
            accent = Color(0xFF22DD88),
            isDaylight = false,
            inkPrimary = Color.White,
            inkSecondary = Color.LightGray,
            inkAccent = Color(0xFF22DD88),
        )
        val fakeAiTheme = AiDualTheme(
            dark = AiSongThemeVariant(
                name = "石榴夜色",
                description = "test",
                backgroundColor = "#14090d",
                primaryColor = "#f7edf0",
                secondaryColor = "#b58b97",
                accentColor = "#e11d48",
            ),
            light = AiSongThemeVariant(
                name = "石榴晨光",
                description = "test",
                backgroundColor = "#fdf4f6",
                primaryColor = "#2a1219",
                secondaryColor = "#7c5360",
                accentColor = "#be123c",
            ),
        )

        // 1) Dark theme always emits calm neutral deep grey regardless of AI theme, cover color, or palette preset
        val darkAi = resolveWallThemeHaloColor(
            palette = ThemePaletteId.AURORA,
            useCoverThemeColors = true,
            activeAiTheme = fakeAiTheme,
            coverPalette = fakeCoverPalette,
            isDaylight = false,
        )
        val darkCover = resolveWallThemeHaloColor(
            palette = ThemePaletteId.TWILIGHT,
            useCoverThemeColors = true,
            activeAiTheme = null,
            coverPalette = fakeCoverPalette,
            isDaylight = false,
        )
        val darkFixed = resolveWallThemeHaloColor(
            palette = ThemePaletteId.SAKURA,
            useCoverThemeColors = false,
            activeAiTheme = null,
            coverPalette = fakeCoverPalette,
            isDaylight = false,
        )
        assertEquals(WALL_HALO_DARK_GREY, darkAi)
        assertEquals(WALL_HALO_DARK_GREY, darkCover)
        assertEquals(WALL_HALO_DARK_GREY, darkFixed)

        // 2) Light theme always emits clean neutral light grey regardless of AI theme, cover color, or palette preset
        val lightAi = resolveWallThemeHaloColor(
            palette = ThemePaletteId.AURORA,
            useCoverThemeColors = true,
            activeAiTheme = fakeAiTheme,
            coverPalette = fakeCoverPalette,
            isDaylight = true,
        )
        val lightFixed = resolveWallThemeHaloColor(
            palette = ThemePaletteId.TWILIGHT,
            useCoverThemeColors = false,
            activeAiTheme = null,
            coverPalette = fakeCoverPalette,
            isDaylight = true,
        )
        assertEquals(WALL_HALO_LIGHT_GREY, lightAi)
        assertEquals(WALL_HALO_LIGHT_GREY, lightFixed)

        // 3) Verify neutrality (low RGB chroma spread) and dark < light luminance ordering
        val darkSpread = maxOf(darkAi.red, darkAi.green, darkAi.blue) - minOf(darkAi.red, darkAi.green, darkAi.blue)
        val lightSpread = maxOf(lightAi.red, lightAi.green, lightAi.blue) - minOf(lightAi.red, lightAi.green, lightAi.blue)
        assertTrue("Dark halo must be neutral grey (spread=$darkSpread)", darkSpread <= 0.06f)
        assertTrue("Light halo must be neutral grey (spread=$lightSpread)", lightSpread <= 0.06f)
        assertTrue("Light halo must be distinctly brighter than dark halo", lightAi.green > darkAi.green + 0.25f)

        // 4) Obsidian Dark outer & card borders stay ultra-subtle (no loud wireframe glow)
        assertTrue(
            "Dark modal outer border alpha (${ObsidianDarkChromePalette.modalCardBorder.alpha}) must stay <= 0.10",
            ObsidianDarkChromePalette.modalCardBorder.alpha <= 0.10f,
        )
        assertTrue(
            "Dark card border alpha (${ObsidianDarkChromePalette.cardBorder.alpha}) must stay <= 0.07",
            ObsidianDarkChromePalette.cardBorder.alpha <= 0.07f,
        )
        assertTrue(
            "Dark chip border alpha (${ObsidianDarkChromePalette.chipBorder.alpha}) must stay <= 0.10",
            ObsidianDarkChromePalette.chipBorder.alpha <= 0.10f,
        )
    }

    @Test
    fun expandedCardQuickActions_clipStrictlyToPosterWallSafeBoundsOnAllFourEdges() {
        // Wall safe rectangle: X in [38, 1722], Y in [76, 930]
        val fullyInside = computeClippedQuickActionsRect(
            originLeftPx = 600f,
            originTopPx = 220f,
            widthPx = 80f,
            heightPx = 36f,
            edgeLeftPx = 38f,
            edgeRightPx = 1722f,
            edgeTopPx = 76f,
            edgeBottomPx = 930f,
            pivotXPx = 880f,
            pivotYPx = 510f,
            tiltDeg = 0f,
        )
        assertTrue(fullyInside.isVisible)
        assertFalse(fullyInside.isTrimmed)
        assertEquals(80f, fullyInside.visWidthPx, 0.01f)
        assertEquals(36f, fullyInside.visHeightPx, 0.01f)

        // Crossing right wall edge: only left 30px remain inside [38, 1722]
        val crossingRight = computeClippedQuickActionsRect(
            originLeftPx = 1692f,
            originTopPx = 200f,
            widthPx = 80f,
            heightPx = 36f,
            edgeLeftPx = 38f,
            edgeRightPx = 1722f,
            edgeTopPx = 76f,
            edgeBottomPx = 930f,
            pivotXPx = 880f,
            pivotYPx = 510f,
            tiltDeg = 0f,
        )
        assertTrue(crossingRight.isVisible)
        assertTrue(crossingRight.isTrimmed)
        assertEquals(1692f, crossingRight.visLeftPx, 0.01f)
        assertEquals(30f, crossingRight.visWidthPx, 0.01f)

        // Crossing top wall edge: top 16px trimmed off, child shifts by -16px
        val crossingTop = computeClippedQuickActionsRect(
            originLeftPx = 600f,
            originTopPx = 60f,
            widthPx = 80f,
            heightPx = 36f,
            edgeLeftPx = 38f,
            edgeRightPx = 1722f,
            edgeTopPx = 76f,
            edgeBottomPx = 930f,
            pivotXPx = 880f,
            pivotYPx = 510f,
            tiltDeg = 0f,
        )
        assertTrue(crossingTop.isVisible)
        assertTrue(crossingTop.isTrimmed)
        assertEquals(76f, crossingTop.visTopPx, 0.01f)
        assertEquals(20f, crossingTop.visHeightPx, 0.01f)
        assertEquals(-16f, crossingTop.childOffsetYPx, 0.01f)

        // Completely outside right wall safe edge (even while still inside 0..1760 window!): must vanish immediately
        val outsideRightWallEdge = computeClippedQuickActionsRect(
            originLeftPx = 1724f,
            originTopPx = 200f,
            widthPx = 80f,
            heightPx = 36f,
            edgeLeftPx = 38f,
            edgeRightPx = 1722f,
            edgeTopPx = 76f,
            edgeBottomPx = 930f,
            pivotXPx = 880f,
            pivotYPx = 510f,
            tiltDeg = 0f,
        )
        assertFalse("Bubbles past safeRight=1722 must be completely clipped even inside 1760 window", outsideRightWallEdge.isVisible)
    }

    @Test
    fun companionMonet_usesBackToBackLeftPortraitRightLyricsLayoutAndSupportsMirrorToggle() {
        val defaultCss = buildSpatialFixesCss(
            transparent = true,
            isCompanion = true,
            chromeVisible = true,
            modeId = "monet",
            stageWidthDp = 1180f,
            stageHeightDp = 520f,
            monetShowPortrait = true,
            monetPortraitStyle = MonetPortraitStyle.GALLERY_RECT,
            monetMirrorLayout = false,
        )
        assertTrue(
            "Default Companion Monet must scope exclusively to the inner flex row so the outer wrapper never shrinks it",
            defaultCss.contains("div.relative.z-10.overflow-hidden > div.flex.h-full.w-full.items-center:has(.group\\/monet-cover)"),
        )
        assertTrue("Default Companion Monet must place portrait LEFT and left-aligned lyrics RIGHT via row-reverse", defaultCss.contains("flex-direction: row-reverse !important"))
        assertTrue("Default Companion Monet must center the back-to-back cluster tightly with optical right nudge", defaultCss.contains("justify-content: center !important") && defaultCss.contains("gap: 32px !important") && defaultCss.contains("translateX(36px)"))
        assertTrue("Default Companion Monet must lock lyrics column height to the album brick height", defaultCss.contains("height: 316px !important") || defaultCss.contains("max-height:"))
        assertTrue("Square/rect cover must clear negative margin offset in back-to-back layout", defaultCss.contains("margin-left: 0 !important"))

        val mirroredCss = buildSpatialFixesCss(
            transparent = true,
            isCompanion = true,
            chromeVisible = true,
            modeId = "monet",
            stageWidthDp = 1180f,
            stageHeightDp = 520f,
            monetShowPortrait = true,
            monetPortraitStyle = MonetPortraitStyle.SQUARE,
            monetMirrorLayout = true,
        )
        assertTrue("Mirrored Companion Monet must flip to row so right-aligned lyrics stay LEFT and portrait RIGHT", mirroredCss.contains("flex-direction: row !important"))
    }

    @Test
    fun darkMonochromeCover_keepsCladdaghSungAccentColorBrightAndNeverBlack() {
        // Simulate a dark monochrome portrait cover (like Utada Hikaru's *First Love*)
        val darkPixels = IntArray(64) { idx ->
            val v = 0x16 + (idx % 12) * 3
            (0xFF shl 24) or (v shl 16) or (v shl 8) or (v + 4)
        }
        val coverPalette = extractCoverFluidPaletteFromArgbPixels(
            pixels = darkPixels,
            fallback = ThemePaletteId.AURORA,
            isDaylight = false,
        )
        val json = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(visualConfig = SpatialVisualConfig(useCoverThemeColors = true)),
                transparent = true,
                overrideModeId = "claddagh",
                coverPalette = coverPalette,
                isCompanion = true,
            ),
        )
        val theme = json.getJSONObject("theme")
        fun hexLuminance(hex: String): Float {
            val rgb = hex.removePrefix("#").toInt(16)
            val r = ((rgb ushr 16) and 0xFF) / 255f
            val g = ((rgb ushr 8) and 0xFF) / 255f
            val b = (rgb and 0xFF) / 255f
            return 0.2126f * r + 0.7152f * g + 0.0722f * b
        }
        val primaryLum = hexLuminance(theme.getString("primaryColor"))
        val accentLum = hexLuminance(theme.getString("accentColor"))
        val secondaryLum = hexLuminance(theme.getString("secondaryColor"))
        assertTrue("Dark-cover primaryColor (${theme.getString("primaryColor")}) must stay bright (>=0.80), got $primaryLum", primaryLum >= 0.80f)
        assertTrue("Dark-cover Claddagh sung accentColor (${theme.getString("accentColor")}) must stay luminous (>=0.62), never black! got $accentLum", accentLum >= 0.62f)
        assertTrue("Dark-cover secondaryColor (${theme.getString("secondaryColor")}) must stay legible (>=0.48), got $secondaryLum", secondaryLum >= 0.48f)
    }

    @Test
    fun restHoverZSeparation_isCollisionFreeAcrossAllAdjacentTilesAndBehindTriggerPlane() {
        // Verify across a 4×4 block grid (covering all 4 block parities and internal adjacencies)
        data class PlacedTile(val col: Int, val row: Int, val slot: Int, val x1: Int, val y1: Int, val x2: Int, val y2: Int, val z: Float)
        val placed = ArrayList<PlacedTile>()
        for (row in -1..2) {
            for (col in -1..2) {
                val tpl = IceSkateTemplates[selectIceSkateTemplateIndex(col, row)]
                tpl.forEachIndexed { slotIdx, s ->
                    val z = computeRestHoverTileZDp(col, row, slotIdx)
                    assertTrue("Responder Z ($z) must sit >=1.5dp ahead of base wall ($ICE_SKATE_WALL_Z_DP)", z >= ICE_SKATE_WALL_Z_DP + 1.5f)
                    assertTrue("Responder Z ($z) must sit strictly behind Trigger plane ($ICE_SKATE_REST_HOVER_TRIGGER_Z_DP)", z <= ICE_SKATE_REST_HOVER_TRIGGER_Z_DP - 0.2f)
                    placed += PlacedTile(
                        col = col,
                        row = row,
                        slot = slotIdx,
                        x1 = col * 12 + s.x,
                        y1 = row * 8 + s.y,
                        x2 = col * 12 + s.x + s.cols,
                        y2 = row * 8 + s.y + s.rows,
                        z = z,
                    )
                }
            }
        }
        for (i in placed.indices) {
            val a = placed[i]
            for (j in i + 1 until placed.size) {
                val b = placed[j]
                val touches = !(a.x2 < b.x1 || b.x2 < a.x1 || a.y2 < b.y1 || b.y2 < a.y1)
                if (touches) {
                    val dz = kotlin.math.abs(a.z - b.z)
                    assertTrue(
                        "Adjacent tiles (${a.col},${a.row}:${a.slot}) and (${b.col},${b.row}:${b.slot}) must not share Z (dz=$dz)",
                        dz >= 0.075f,
                    )
                }
            }
        }
    }

    @Test
    fun clippedMagneticCardVerticalSlice_clampsOverhangWithoutShiftingVisiblePixels() {
        // Card extending below safeBottom (700px) into the Bottom Bar band
        val bottomOverhang = computeClippedMagneticCardVerticalSlice(
            cardTopPx = 560f,
            cardHeightPx = 340f,
            clipTopPx = 76f,
            clipBottomPx = 700f,
        )
        assertTrue(bottomOverhang.isVisible)
        assertEquals(560f, bottomOverhang.topPx, 0.01f)
        assertEquals(140f, bottomOverhang.heightPx, 0.01f)
        assertEquals(0f, bottomOverhang.drawTranslateYPx, 0.01f)

        // Card extending above safeTop (76px) into the Top Bar band
        val topOverhang = computeClippedMagneticCardVerticalSlice(
            cardTopPx = -80f,
            cardHeightPx = 340f,
            clipTopPx = 76f,
            clipBottomPx = 700f,
        )
        assertTrue(topOverhang.isVisible)
        assertEquals(76f, topOverhang.topPx, 0.01f)
        assertEquals(184f, topOverhang.heightPx, 0.01f)
        assertEquals(-156f, topOverhang.drawTranslateYPx, 0.01f)
        // Visible content drawn at topPx + drawTranslateYPx lands at exact original cardTopPx (-80f)
        assertEquals(-80f, topOverhang.topPx + topOverhang.drawTranslateYPx, 0.01f)

        // Completely offscreen card produces invisible zero-size slice
        val offscreen = computeClippedMagneticCardVerticalSlice(
            cardTopPx = 760f,
            cardHeightPx = 340f,
            clipTopPx = 76f,
            clipBottomPx = 700f,
        )
        assertFalse(offscreen.isVisible)
        assertEquals(0f, offscreen.heightPx, 0.01f)
    }

    @Test
    fun shapedNativeWebClipAndMachiMetaphorXrPerformanceTuningAreEnforced() {
        // 1) Native OS-level WebView clip is active for Machi/Metaphor/etc. in Circle & Heart
        for (mode in listOf("machi", "metaphor", "nebbia", "tempera", "tune", "hanabi", "sonnet")) {
            assertTrue(
                "$mode in VINYL_OCULAR must enable native WebView shape clip",
                StageSceneGeometry.shouldUseNativeWebCanvasShapeClip(
                    modeId = mode,
                    stageSceneMode = FoliaStageSceneMode.VINYL_OCULAR,
                    isSpatialSplitEffective = true,
                    hasActiveModVisualizer = false,
                ),
            )
            assertTrue(
                "$mode in HEART_PULSE must enable native WebView shape clip",
                StageSceneGeometry.shouldUseNativeWebCanvasShapeClip(
                    modeId = mode,
                    stageSceneMode = FoliaStageSceneMode.HEART_PULSE,
                    isSpatialSplitEffective = true,
                    hasActiveModVisualizer = false,
                ),
            )
        }
        // Discrete breakout & soft-overflow bloom styles stay unclipped natively in stereo
        for (mode in listOf("lumiere", "fume", "cappella", "monet", "claddagh", "pendolo")) {
            assertFalse(
                "$mode in stereo VINYL_OCULAR must not hard-clip natively",
                StageSceneGeometry.shouldUseNativeWebCanvasShapeClip(
                    modeId = mode,
                    stageSceneMode = FoliaStageSceneMode.VINYL_OCULAR,
                    isSpatialSplitEffective = true,
                    hasActiveModVisualizer = false,
                ),
            )
            assertTrue(
                "$mode in flat 2D VINYL_OCULAR must enable native WebView shape clip",
                StageSceneGeometry.shouldUseNativeWebCanvasShapeClip(
                    modeId = mode,
                    stageSceneMode = FoliaStageSceneMode.VINYL_OCULAR,
                    isSpatialSplitEffective = false,
                    hasActiveModVisualizer = false,
                ),
            )
        }

        // 2) Machi & Metaphor XR performance tuning disables 4x MSAA+SMAA, mirror reflections, shadows & bokeh DoF
        val cfgJson = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(visualConfig = SpatialVisualConfig(visualizerMode = FoliaVisualizerMode.MACHI)),
                transparent = false,
            ),
        )
        val tunings = cfgJson.getJSONObject("visualizerTunings")
        val machi = tunings.getJSONObject("machi")
        val machiQuality = machi.getJSONObject("quality")
        assertEquals("fxaa", machiQuality.getString("antialias"))
        assertEquals("off", machiQuality.getString("shadows"))
        assertEquals("off", machiQuality.getString("reflections"))
        assertTrue(machiQuality.getDouble("renderScale") <= 0.72)
        assertEquals(0.0, machi.getDouble("dof"), 1e-4)
        assertEquals(0.0, machi.getDouble("tiltShift"), 1e-4)
        assertTrue(machiQuality.getBoolean("glow"))
        assertTrue(machiQuality.getBoolean("adaptive"))

        val metaphorRender = tunings.getJSONObject("metaphor").getJSONObject("render")
        assertTrue("Metaphor XR render scale must be <= 0.75", metaphorRender.getDouble("scale") <= 0.75)
        assertEquals("off", metaphorRender.getString("antialias"))
    }
}
