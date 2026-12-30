package com.example.foliaspatial.p7f3a9c12

import androidx.compose.ui.graphics.Color
import com.example.foliaspatial.p7f3a9c12.model.CappellaAvatarSource
import com.example.foliaspatial.p7f3a9c12.model.ChromeThemeMode
import com.example.foliaspatial.p7f3a9c12.model.FoliaBackgroundMode
import com.example.foliaspatial.p7f3a9c12.model.FoliaVisualizerMode
import com.example.foliaspatial.p7f3a9c12.model.FumeTrackingMode
import com.example.foliaspatial.p7f3a9c12.model.LumiereColorMixPreset
import com.example.foliaspatial.p7f3a9c12.model.LyricAnimationIntensity
import com.example.foliaspatial.p7f3a9c12.model.LyricFontStyle
import com.example.foliaspatial.p7f3a9c12.model.MachiTimePreset
import com.example.foliaspatial.p7f3a9c12.model.MonetAudioVisPreset
import com.example.foliaspatial.p7f3a9c12.model.NebbiaAppearPreset
import com.example.foliaspatial.p7f3a9c12.model.NebbiaFadePreset
import com.example.foliaspatial.p7f3a9c12.model.PlayerUiState
import com.example.foliaspatial.p7f3a9c12.model.SpatialVisualConfig
import com.example.foliaspatial.p7f3a9c12.model.TemperaColorMode
import com.example.foliaspatial.p7f3a9c12.model.ThemePaletteId
import com.example.foliaspatial.p7f3a9c12.model.TiltColorPreset
import com.example.foliaspatial.p7f3a9c12.model.TuneCharacterPreset
import com.example.foliaspatial.p7f3a9c12.ui.spatial.extractCoverFluidPaletteFromArgbPixels
import com.example.foliaspatial.p7f3a9c12.ui.web.FoliaWebPayloadBuilder
import kotlin.math.pow
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DaylightThemeAndTuningsTest {

    private fun srgbChannelToLinear(c: Float): Float =
        if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)

    private fun relLuma(color: Color): Float =
        0.2126f * srgbChannelToLinear(color.red) +
            0.7152f * srgbChannelToLinear(color.green) +
            0.0722f * srgbChannelToLinear(color.blue)

    private fun contrastRatio(a: Color, b: Color): Float {
        val la = relLuma(a)
        val lb = relLuma(b)
        val hi = maxOf(la, lb)
        val lo = minOf(la, lb)
        return (hi + 0.05f) / (lo + 0.05f)
    }

    @Test
    fun resolveStageDaylightRespectsThemeFollowAndDarkChamberContracts() {
        val lightMonet = SpatialVisualConfig(
            chromeThemeMode = ChromeThemeMode.LIGHT_PEARL,
            stageFollowsChromeTheme = true,
            visualizerMode = FoliaVisualizerMode.MONET,
        )
        assertTrue(lightMonet.resolveStageDaylight())

        val darkMonet = lightMonet.copy(chromeThemeMode = ChromeThemeMode.OBSIDIAN_DARK)
        assertFalse(darkMonet.resolveStageDaylight())

        val unfollowedMonet = lightMonet.copy(stageFollowsChromeTheme = false)
        assertFalse(unfollowedMonet.resolveStageDaylight())

        // Lumiere & Hanabi MUST remain dark-stage to preserve Plane 0/1 visibility and night-sky text contrast.
        assertFalse(lightMonet.copy(visualizerMode = FoliaVisualizerMode.LUMIERE).resolveStageDaylight())
        assertFalse(lightMonet.copy(visualizerMode = FoliaVisualizerMode.HANABI).resolveStageDaylight())
    }

    @Test
    fun pendoloHubViewBypasses2DStereoSplit() {
        val normalPendolo = SpatialVisualConfig(
            visualizerMode = FoliaVisualizerMode.PENDOLO,
            spatialLayeredStage = true,
            pendoloHubView = false,
        )
        assertTrue(normalPendolo.isSpatialSplitEffective())

        val hubPendolo = normalPendolo.copy(pendoloHubView = true)
        assertFalse(hubPendolo.isSpatialSplitEffective())
    }

    @Test
    fun okLabDaylightPaletteProducesHighContrastXuanPaperColors() {
        // Synthesize a rich warm-crimson cover pixel buffer
        val pixels = IntArray(400) { idx ->
            when {
                idx % 3 == 0 -> 0xFFB81D38.toInt()
                idx % 3 == 1 -> 0xFF283048.toInt()
                else -> 0xFFD88440.toInt()
            }
        }
        val dayPal = extractCoverFluidPaletteFromArgbPixels(
            pixels = pixels,
            fallback = ThemePaletteId.AURORA,
            isDaylight = true,
        )
        val nightPal = extractCoverFluidPaletteFromArgbPixels(
            pixels = pixels,
            fallback = ThemePaletteId.AURORA,
            isDaylight = false,
        )
        assertTrue(dayPal.isDaylight)
        assertFalse(nightPal.isDaylight)
        assertTrue("Daylight deepBase should be bright paper", relLuma(dayPal.deepBase) > 0.72f)
        assertTrue("Dark deepBase should remain deep", relLuma(nightPal.deepBase) < 0.15f)
        assertTrue(
            "Primary ink WCAG contrast should be >= 9.0, was ${contrastRatio(dayPal.inkPrimary, dayPal.deepBase)}",
            contrastRatio(dayPal.inkPrimary, dayPal.deepBase) >= 9.0f,
        )
        assertTrue(
            "Accent ink WCAG contrast should be >= 3.2, was ${contrastRatio(dayPal.inkAccent, dayPal.deepBase)}",
            contrastRatio(dayPal.inkAccent, dayPal.deepBase) >= 3.2f,
        )
    }

    @Test
    fun webConfigSerializesDaylightAndAllP0P1TuningsWithExactUpstreamIds() {
        val cfg = SpatialVisualConfig(
            chromeThemeMode = ChromeThemeMode.LIGHT_PEARL,
            stageFollowsChromeTheme = true,
            visualizerMode = FoliaVisualizerMode.MONET,
            backgroundMode = FoliaBackgroundMode.NOMAND,
            nomandOriginalColors = true,
            soraBlank = true,
            palette = ThemePaletteId.FOLIA_DEFAULT,
            lyricFontStyle = LyricFontStyle.MONO,
            animationIntensity = LyricAnimationIntensity.CHAOTIC,
            showTranslation = true,
            showPhonetic = true,
            tuneCharacter = TuneCharacterPreset.KIMI,
            tiltColorPreset = TiltColorPreset.PRIMARY_ALL,
            machiTimeOfDay = MachiTimePreset.DAY,
            machiMotionEnabled = false,
            cappellaAvatarSource = CappellaAvatarSource.SOLID,
            cappellaShowEmoji = false,
            nebbiaAppear = NebbiaAppearPreset.BREATH,
            nebbiaFade = NebbiaFadePreset.WIPE,
            metaphorFlipPaperInk = true,
            metaphorTransitionsEnabled = false,
            temperaColorMode = TemperaColorMode.GRADIENT,
            temperaWholeLine = true,
            fumeTrackingMode = FumeTrackingMode.SNAP,
            fumeShowPrintMarks = false,
            claddaghShowAxisLine = false,
            classicWordRotation = false,
            partitaShowGuideLines = false,
            sonnetShowGuide = false,
            lumiereTrailsEnabled = false,
            lumiereColorMix = LumiereColorMixPreset.COVER,
            monetShowPortrait = false,
            monetAudioVis = MonetAudioVisPreset.LINE,
        )

        val json = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(visualConfig = cfg),
                transparent = true,
                spatialSplitDecor = false,
                isCompanion = false,
            ),
        )
        assertTrue(json.getBoolean("isDaylight"))
        assertEquals("both", json.getString("subtitleContentMode"))
        assertFalse(json.getBoolean("hideTranslationSubtitle"))
        assertEquals(0.0, json.getDouble("subtitleOverlayOpacity"), 0.001)

        val theme = json.getJSONObject("theme")
        assertEquals("#f5f5f4", theme.getString("backgroundColor"))
        assertEquals("#1c1917", theme.getString("primaryColor"))
        assertEquals("mono", theme.getString("fontStyle"))
        assertTrue(theme.isNull("fontWeight"))
        assertEquals("chaotic", theme.getString("animationIntensity"))

        val tunings = json.getJSONObject("visualizerTunings")
        assertEquals("kimi", tunings.getJSONObject("tune").getString("character"))
        assertEquals("primaryAll", tunings.getJSONObject("tilt").getString("colorScheme"))
        assertEquals("day", tunings.getJSONObject("machi").getString("timeOfDay"))
        assertFalse(tunings.getJSONObject("machi").getBoolean("motion"))
        assertEquals("color", tunings.getJSONObject("cappella").getString("avatarSource"))
        assertFalse(tunings.getJSONObject("cappella").getBoolean("showEmoMessages"))
        assertEquals("breath", tunings.getJSONObject("nebbia").getJSONArray("appear").getString(0))
        assertEquals("fingers", tunings.getJSONObject("nebbia").getJSONArray("fade").getString(0))
        assertTrue(tunings.getJSONObject("metaphor").getBoolean("flip"))
        assertFalse(tunings.getJSONObject("metaphor").getBoolean("transitions"))
        assertEquals("gradient", tunings.getJSONObject("tempera").getString("colorMode"))
        assertTrue(tunings.getJSONObject("tempera").getBoolean("wholeLineLyrics"))
        assertEquals("stepped", tunings.getJSONObject("fume").getString("cameraTrackingMode"))
        assertTrue(tunings.getJSONObject("fume").getBoolean("hidePrintSymbols"))
        assertFalse(tunings.getJSONObject("claddagh").getBoolean("showAxisLine"))
        assertFalse(tunings.getJSONObject("classic").getBoolean("enableWordRotation"))
        assertFalse(tunings.getJSONObject("partita").getBoolean("showGuideLines"))
        assertFalse(tunings.getJSONObject("sonnet").getBoolean("showGuide"))
        assertFalse(tunings.getJSONObject("sonnet").getBoolean("enableTransitions"))
        assertFalse(tunings.getJSONObject("lumiere").getBoolean("trails"))
        assertEquals(0.85, tunings.getJSONObject("lumiere").getDouble("themeColorMix"), 0.001)
        assertEquals("none", tunings.getJSONObject("monet").getString("portraitSource"))
        assertTrue(tunings.getJSONObject("monet").getBoolean("showAudioVisualization"))
        assertEquals("line", tunings.getJSONObject("monet").getString("audioStyle"))

        // Verify Hanabi & Lumiere stay dark even under Light Pearl ChromeThemeMode
        val hanabiJson = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(visualConfig = cfg.copy(visualizerMode = FoliaVisualizerMode.HANABI)),
                transparent = true,
                spatialSplitDecor = true,
                isCompanion = false,
            ),
        )
        assertFalse(hanabiJson.getBoolean("isDaylight"))
        assertEquals("#0b0d24", hanabiJson.getJSONObject("theme").getString("backgroundColor"))

        val lumiereJson = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(visualConfig = cfg.copy(visualizerMode = FoliaVisualizerMode.LUMIERE)),
                transparent = true,
                spatialSplitDecor = true,
                isCompanion = false,
            ),
        )
        assertFalse(lumiereJson.getBoolean("isDaylight"))

        // CompanionLyrics always stays luminous (isDaylight = false)
        val companionJson = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(visualConfig = cfg.copy(visualizerMode = FoliaVisualizerMode.MONET)),
                transparent = true,
                spatialSplitDecor = false,
                isCompanion = true,
            ),
        )
        assertFalse(companionJson.getBoolean("isDaylight"))

        // GLM character preset check
        val glmJson = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(visualConfig = cfg.copy(tuneCharacter = TuneCharacterPreset.GLM)),
                transparent = true,
                spatialSplitDecor = false,
                isCompanion = false,
            ),
        )
        assertEquals("glm", glmJson.getJSONObject("visualizerTunings").getJSONObject("tune").getString("character"))
    }

    @Test
    fun standardLrcMarksSyntheticSyllablesAndEmitsSingleWebLineWord() {
        val rawLrc = """
            [00:05.00]云阶缓慢飘散在夜空
            [00:13.00]第二句歌词
        """.trimIndent()
        val parsed = com.example.foliaspatial.p7f3a9c12.lyrics.LyricParser.parse(rawLrc, durationMs = 20_000L)
        assertTrue(parsed.isNotEmpty())
        assertTrue(parsed[0].isSyntheticSyllables)
        assertFalse(parsed[0].hasAuthenticWordTimings)

        val (_, yrcWordFlag) = com.example.foliaspatial.p7f3a9c12.lyrics.YrcParser.parseNetEaseLyrics(
            yrc = "",
            lrc = rawLrc,
            durationMs = 20_000L,
        )
        assertFalse(yrcWordFlag)

        val ttml = com.example.foliaspatial.p7f3a9c12.lyrics.LyricSanitizer.serializeLinesToTtml(parsed)
        assertFalse("Synthetic LRC must not emit fake word <span> tags", ttml.contains("<span begin="))

        val cfgJson = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(parsedLyrics = parsed),
                transparent = true,
                spatialSplitDecor = true,
            ),
        )
        val lyricsObj = cfgJson.getJSONObject("lyrics")
        assertFalse(lyricsObj.getBoolean("isWordByWord"))
        val firstWords = lyricsObj.getJSONArray("lines").getJSONObject(0).getJSONArray("words")
        assertEquals(1, firstWords.length())
        assertEquals("云阶缓慢飘散在夜空", firstWords.getJSONObject(0).getString("text"))
    }

    @Test
    fun authenticWordTimingsPreserveVariableCadenceAndGroupLatinSubwordSyllables() {
        val line = com.example.foliaspatial.p7f3a9c12.model.LyricLine(
            index = 0,
            startMs = 1_000L,
            endMs = 6_000L,
            text = "for-ever 云",
            syllables = listOf(
                com.example.foliaspatial.p7f3a9c12.model.LyricSyllable("for", 1_000L, 1_180L),
                com.example.foliaspatial.p7f3a9c12.model.LyricSyllable("ev", 1_180L, 1_850L),
                com.example.foliaspatial.p7f3a9c12.model.LyricSyllable("er ", 1_850L, 3_400L),
                com.example.foliaspatial.p7f3a9c12.model.LyricSyllable("云", 3_800L, 4_120L),
            ),
            isSyntheticSyllables = false,
        )
        assertTrue(line.hasAuthenticWordTimings)
        val cfgJson = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(parsedLyrics = listOf(line)),
                transparent = true,
                spatialSplitDecor = true,
            ),
        )
        val lyricsObj = cfgJson.getJSONObject("lyrics")
        assertTrue(lyricsObj.getBoolean("isWordByWord"))
        val words = lyricsObj.getJSONArray("lines").getJSONObject(0).getJSONArray("words")
        // Latin sub-word syllables merge into 1 LyricWord keeping all 3 sub-syllable timings; CJK stays separate
        assertEquals(2, words.length())
        val engWord = words.getJSONObject(0)
        assertEquals("forever ", engWord.getString("text"))
        assertEquals(3, engWord.getJSONArray("syllables").length())
        assertEquals(1.0, engWord.getJSONArray("syllables").getJSONObject(0).getDouble("startTime"), 0.001)
        assertEquals(1.18, engWord.getJSONArray("syllables").getJSONObject(0).getDouble("endTime"), 0.001)
        assertEquals(3.4, engWord.getJSONArray("syllables").getJSONObject(2).getDouble("endTime"), 0.001)
        val cjkWord = words.getJSONObject(1)
        assertEquals("云", cjkWord.getString("text"))
        assertEquals(3.8, cjkWord.getDouble("startTime"), 0.001)
        assertEquals(4.12, cjkWord.getDouble("endTime"), 0.001)
    }

    @Test
    fun cadenzaSupportsStereoAndSonnetEnablesHardwareAntialiasing() {
        assertTrue(FoliaVisualizerMode.CADENZA.supportsSpatialLayerSplit)
        val sonnetJson = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(visualConfig = SpatialVisualConfig(visualizerMode = FoliaVisualizerMode.SONNET)),
                transparent = true,
                spatialSplitDecor = true,
            ),
        )
        val sonnet = sonnetJson.getJSONObject("visualizerTunings").getJSONObject("sonnet")
        assertEquals("auto", sonnet.getJSONObject("render").getString("antialias"))
        assertEquals(1.35, sonnet.getDouble("textureResolution"), 0.001)
        assertFalse(sonnet.getBoolean("showGuide"))
        assertFalse(sonnet.getBoolean("enableTransitions"))

        val monetCss = com.example.foliaspatial.p7f3a9c12.ui.web.buildSpatialFixesCss(
            transparent = true,
            isCompanion = false,
            chromeVisible = true,
            modeId = "monet",
            spatialSplitDecor = false,
            animationIntensity = "normal",
        )
        assertTrue(monetCss.contains("foliaMonetFloat"))
    }

    @Test
    fun lumiereAndHanabiCapBloomFboWhileSonnetAndTemperaKeepFullSharpness() {
        val cfgJson = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(visualConfig = SpatialVisualConfig(visualizerMode = FoliaVisualizerMode.LUMIERE)),
                transparent = true,
                spatialSplitDecor = true,
            ),
        )
        val tunings = cfgJson.getJSONObject("visualizerTunings")
        val lumiere = tunings.getJSONObject("lumiere")
        val hanabi = tunings.getJSONObject("hanabi")
        val sonnet = tunings.getJSONObject("sonnet")
        val tempera = tunings.getJSONObject("tempera")

        // 3w x 3h bloom FBO visualizers MUST stay capped to avoid 8192x4096 Adreno GMEM spill / flicker
        assertTrue(lumiere.getJSONObject("render").getDouble("scale") <= 0.55)
        assertEquals("off", lumiere.getJSONObject("render").getString("antialias"))
        assertEquals("balanced", lumiere.getString("renderQuality"))
        assertEquals(3, lumiere.getInt("fogOctaves"))

        assertTrue(hanabi.getJSONObject("render").getDouble("scale") <= 0.55)
        assertEquals("off", hanabi.getJSONObject("render").getString("antialias"))
        assertEquals("balanced", hanabi.getString("renderQuality"))

        // Guard #5: Sonnet & Tempera use balanced 1.35x supersampling + auto antialias (no MSAA filter FBO GMEM spill)
        assertEquals("auto", sonnet.getJSONObject("render").getString("antialias"))
        assertEquals(1.35, sonnet.getDouble("textureResolution"), 0.001)
        assertEquals("auto", tempera.getJSONObject("render").getString("antialias"))
        assertEquals(1.35, tempera.getDouble("textureResolution"), 0.001)
    }

    @Test
    fun offsetMetaTagParsesAcrossLrcQrcKrcAndClockAppliesXrLead() {
        val lrcWithPosOffset = """
            [offset:500]
            [00:05.00]测试歌词
        """.trimIndent()
        assertEquals(500L, com.example.foliaspatial.p7f3a9c12.lyrics.LyricParser.extractOffsetTagMs(lrcWithPosOffset))
        val lrcLines = com.example.foliaspatial.p7f3a9c12.lyrics.LyricParser.parse(lrcWithPosOffset, durationMs = 20_000L)
        assertEquals(4500L, lrcLines.first().startMs)

        val lrcWithNegOffset = """
            [offset:-300]
            [00:05.00]负偏移歌词
        """.trimIndent()
        assertEquals(-300L, com.example.foliaspatial.p7f3a9c12.lyrics.LyricParser.extractOffsetTagMs(lrcWithNegOffset))
        val negLines = com.example.foliaspatial.p7f3a9c12.lyrics.LyricParser.parse(lrcWithNegOffset, durationMs = 20_000L)
        assertEquals(5300L, negLines.first().startMs)

        val qrcText = "[offset:400]\n[1000,2000]你(1000,500)好(1500,500)"
        val qrcLines = com.example.foliaspatial.p7f3a9c12.lyrics.QrcDecryptor.parseQrcToLyricLines(qrcText, durationMs = 10_000L)
        assertEquals(600L, qrcLines.first().startMs)
        assertEquals(600L, qrcLines.first().syllables.first().startMs)

        val krcText = "[offset:-200]\n[1000,2000]<0,500,0>你<500,500,0>好"
        val krcLines = com.example.foliaspatial.p7f3a9c12.lyrics.KrcDecryptor.parseKrcText(krcText, durationMs = 10_000L)
        assertEquals(1200L, krcLines.first().startMs)
        assertEquals(1200L, krcLines.first().syllables.first().startMs)

        val playingClock = JSONObject(
            FoliaWebPayloadBuilder.buildClockJson(
                state = PlayerUiState(isPlaying = true),
                telemetry = com.example.foliaspatial.p7f3a9c12.model.PlaybackTelemetry(positionMs = 10_000L, durationMs = 60_000L),
                xrLeadMs = 400L,
            ),
        )
        assertEquals(10.4, playingClock.getDouble("currentTime"), 0.001)

        val pausedAtZeroClock = JSONObject(
            FoliaWebPayloadBuilder.buildClockJson(
                state = PlayerUiState(isPlaying = false),
                telemetry = com.example.foliaspatial.p7f3a9c12.model.PlaybackTelemetry(positionMs = 0L, durationMs = 60_000L),
                xrLeadMs = 400L,
            ),
        )
        assertEquals(0.0, pausedAtZeroClock.getDouble("currentTime"), 0.001)

        val pausedMidSongClock = JSONObject(
            FoliaWebPayloadBuilder.buildClockJson(
                state = PlayerUiState(isPlaying = false),
                telemetry = com.example.foliaspatial.p7f3a9c12.model.PlaybackTelemetry(positionMs = 10_000L, durationMs = 60_000L),
                xrLeadMs = 400L,
            ),
        )
        assertEquals(10.4, pausedMidSongClock.getDouble("currentTime"), 0.001)
    }

    @Test
    fun companionModePreservesTightToLyricMicroEffectsAcrossStyles() {
        val companionJson = JSONObject(
            FoliaWebPayloadBuilder.buildConfigJson(
                state = PlayerUiState(visualConfig = SpatialVisualConfig()),
                transparent = true,
                spatialSplitDecor = false,
                isCompanion = true,
            ),
        )
        val t = companionJson.getJSONObject("visualizerTunings")
        // Partita stairs ("阶梯"), Sonnet MG accents, Tempera paint blocks/decor, Fume print marks & trails,
        // Lumiere lineArt/themeIcons, Claddagh axis line must stay alive in floating companion lyrics!
        assertTrue(t.getJSONObject("partita").getBoolean("showGuideLines"))
        assertFalse(t.getJSONObject("sonnet").getBoolean("showOnlyText"))
        assertTrue(t.getJSONObject("sonnet").getBoolean("showBackgroundMg"))
        assertTrue(t.getJSONObject("sonnet").getBoolean("showFixedGeo"))
        assertEquals("none", t.getJSONObject("sonnet").getString("outerFrameMode"))
        assertTrue(t.getJSONObject("tempera").getBoolean("showBlocks"))
        assertTrue(t.getJSONObject("tempera").getBoolean("showDecor"))
        assertFalse(t.getJSONObject("tempera").getBoolean("showCornerMarks"))
        assertFalse(t.getJSONObject("fume").getBoolean("disableGeometricBackground"))
        assertFalse(t.getJSONObject("fume").getBoolean("hidePrintSymbols"))
        assertTrue(t.getJSONObject("lumiere").getBoolean("lineArt"))
        assertTrue(t.getJSONObject("lumiere").getBoolean("themeIcons"))
        assertFalse(t.getJSONObject("lumiere").getBoolean("overlayFrame"))
        assertTrue(t.getJSONObject("claddagh").getBoolean("showAxisLine"))
        assertEquals(0, t.getJSONObject("claddagh").getInt("ellipseTiltDeg"))
    }
}
