package com.example.foliaspatial.p7f3a9c12

import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import com.example.foliaspatial.p7f3a9c12.model.AudioEffectChainParams
import com.example.foliaspatial.p7f3a9c12.model.AudioEqCustomSlot
import com.example.foliaspatial.p7f3a9c12.model.AudioEqPreset
import com.example.foliaspatial.p7f3a9c12.model.AudioEqState
import com.example.foliaspatial.p7f3a9c12.model.CappellaAvatarSource
import com.example.foliaspatial.p7f3a9c12.model.ChromeThemeMode
import com.example.foliaspatial.p7f3a9c12.model.ExploreCategory
import com.example.foliaspatial.p7f3a9c12.model.PlaylistTile
import com.example.foliaspatial.p7f3a9c12.model.FoliaStageSceneMode
import com.example.foliaspatial.p7f3a9c12.model.FoliaVisualizerMode
import com.example.foliaspatial.p7f3a9c12.model.FumeTrackingMode
import com.example.foliaspatial.p7f3a9c12.model.HanabiColorPreset
import com.example.foliaspatial.p7f3a9c12.model.LatentDisplayMode
import com.example.foliaspatial.p7f3a9c12.model.LumiereColorMixPreset
import com.example.foliaspatial.p7f3a9c12.model.LyricAnimationIntensity
import com.example.foliaspatial.p7f3a9c12.model.LyricFontStyle
import com.example.foliaspatial.p7f3a9c12.model.MachiScenePreset
import com.example.foliaspatial.p7f3a9c12.model.MachiTimePreset
import com.example.foliaspatial.p7f3a9c12.model.MachiWeatherPreset
import com.example.foliaspatial.p7f3a9c12.model.MonetAudioVisPreset
import com.example.foliaspatial.p7f3a9c12.model.MonetDescriptionMode
import com.example.foliaspatial.p7f3a9c12.model.MonetPortraitStyle
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.NebbiaAppearPreset
import com.example.foliaspatial.p7f3a9c12.model.NebbiaFadePreset
import com.example.foliaspatial.p7f3a9c12.model.NebbiaScenePreset
import com.example.foliaspatial.p7f3a9c12.model.NomandEffectMode
import com.example.foliaspatial.p7f3a9c12.model.PlaybackNotice
import com.example.foliaspatial.p7f3a9c12.model.PlayerUiState
import com.example.foliaspatial.p7f3a9c12.model.SpatialVisualConfig
import com.example.foliaspatial.p7f3a9c12.model.TemperaColorMode
import com.example.foliaspatial.p7f3a9c12.model.ThemePaletteId
import com.example.foliaspatial.p7f3a9c12.model.TiltColorPreset
import com.example.foliaspatial.p7f3a9c12.model.ToastNotice
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.model.TuneCharacterPreset
import com.example.foliaspatial.p7f3a9c12.model.TuneScenePreset
import com.example.foliaspatial.p7f3a9c12.platform.EffectsNavTarget
import com.example.foliaspatial.p7f3a9c12.platform.LaunchModeBus
import com.example.foliaspatial.p7f3a9c12.platform.PopoverAction
import com.example.foliaspatial.p7f3a9c12.platform.SettingsTab
import com.example.foliaspatial.p7f3a9c12.platform.SpatialNavEvent
import com.example.foliaspatial.p7f3a9c12.platform.SpatialPopover
import com.example.foliaspatial.p7f3a9c12.platform.toWireCommand
import com.example.foliaspatial.p7f3a9c12.player.AudioEqPrefsStore
import com.example.foliaspatial.p7f3a9c12.player.SpatialPlayerRepository
import com.example.foliaspatial.p7f3a9c12.player.VisualConfigPrefsStore
import com.example.foliaspatial.p7f3a9c12.sources.FoliaCookieUtils
import com.example.foliaspatial.p7f3a9c12.sources.FoliaHashUtils
import com.example.foliaspatial.p7f3a9c12.sources.FoliaHttpClients
import com.example.foliaspatial.p7f3a9c12.sources.FoliaSourcePluginRegistry
import org.junit.Assert.assertSame
import com.example.foliaspatial.p7f3a9c12.ui.spatial.CoverFluidPalette
import com.example.foliaspatial.p7f3a9c12.ui.spatial.LightPearlChromePalette
import com.example.foliaspatial.p7f3a9c12.ui.spatial.ObsidianDarkChromePalette
import com.example.foliaspatial.p7f3a9c12.ui.spatial.XrZLayers
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeClippedMagneticCardBounds2D
import com.example.foliaspatial.p7f3a9c12.ui.spatial.computeHalfSeamShiftPx
import com.example.foliaspatial.p7f3a9c12.ui.web.FoliaWebPayloadBuilder
import com.example.foliaspatial.p7f3a9c12.ui.web.buildCoverPaletteSig
import com.example.foliaspatial.p7f3a9c12.ui.web.buildSpatialFixesCss
import com.example.foliaspatial.p7f3a9c12.ui.web.buildSurfaceOptsJson
import com.example.foliaspatial.p7f3a9c12.ui.web.buildWebConfigKey
import com.example.foliaspatial.p7f3a9c12.ui.web.buildWebSurfaceSpec
import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Compile-time & CI architectural guardrails preventing recurring regressions:
 * 1. XrZLayers strict monotonic depth ordering (expanded 6x6 cards never occlude chrome/popovers/modals).
 * 2. BravaisWallMetrics continuous seam shift & 2D expanded-card clamping.
 * 3. Exhaustive MusicSourceDescriptor registry & structured BannerNotice contracts.
 * 4. WebConfigKey / WebSurfaceSpec completeness, dead-field exclusion, resize stageSig & Companion Monet no-waveform.
 * 5. Shipped Web bundle CSS hook existence & scoped :has(...) selector safety.
 * 6. LaunchModeBus post-mount command delivery & non-stale publish semantics.
 */
class ArchitectureGuardrailsTest {

    @Test
    fun xrZLayersExploreWallHierarchyIsStrictlyMonotonic() {
        val orderedLayers = listOf(
            "WALL_BASE" to XrZLayers.WALL_BASE,
            "WALL_HOVER_RESPONDER_BASE" to XrZLayers.WALL_HOVER_RESPONDER_BASE,
            "WALL_HOVER_TRIGGER" to XrZLayers.WALL_HOVER_TRIGGER,
            "WALL_COLLECTION_SPINE" to XrZLayers.WALL_COLLECTION_SPINE,
            "WALL_EXPANDED_CARD_MAX" to XrZLayers.WALL_EXPANDED_CARD_MAX,
            "WALL_EXPANDED_ACTIONS_MAX" to XrZLayers.WALL_EXPANDED_ACTIONS_MAX,
            "WALL_CHROME_BARS" to XrZLayers.WALL_CHROME_BARS,
            "WALL_POPOVER" to XrZLayers.WALL_POPOVER,
            "WALL_TOAST" to XrZLayers.WALL_TOAST,
            "WALL_DRAWER" to XrZLayers.WALL_DRAWER,
            "WALL_DRAWER_POPOVER" to XrZLayers.WALL_DRAWER_POPOVER,
            "WALL_MODAL_SETTINGS" to XrZLayers.WALL_MODAL_SETTINGS,
            "WALL_MODAL_QR" to XrZLayers.WALL_MODAL_QR,
        )
        for (i in 0 until orderedLayers.lastIndex) {
            val (nameA, zA) = orderedLayers[i]
            val (nameB, zB) = orderedLayers[i + 1]
            assertTrue(
                "Z-inversion detected: $nameA ($zA) must be strictly < $nameB ($zB)",
                zA < zB,
            )
        }
        assertTrue(
            "Chrome bars must clear expanded card actions by >= 3dp",
            XrZLayers.WALL_CHROME_BARS - XrZLayers.WALL_EXPANDED_ACTIONS_MAX >= 3.0f,
        )
    }

    @Test
    fun bravaisWallMetricsSeamShiftIsContinuousAndMagneticCardClamps2D() {
        val zero = computeHalfSeamShiftPx(isCollectionMode = true, seamWidthDp = 0f, tileScale = 1f, densityPx = 2f)
        val tiny = computeHalfSeamShiftPx(isCollectionMode = true, seamWidthDp = 2f, tileScale = 1f, densityPx = 2f)
        val full = computeHalfSeamShiftPx(isCollectionMode = true, seamWidthDp = 216f, tileScale = 1f, densityPx = 2f)
        assertEquals(0f, zero, 0.001f)
        assertTrue("Tiny seam opening must smoothly interpolate without 2.7dp jump ($tiny)", tiny in 1f..4f)
        assertTrue("Full seam shift must exceed half seam width", full > 216f)

        val clipped = computeClippedMagneticCardBounds2D(
            cardLeftPx = 1650f,
            cardTopPx = 40f,
            cardWidthPx = 300f,
            cardHeightPx = 300f,
            clipLeftPx = 38f,
            clipRightPx = 1722f,
            clipTopPx = 76f,
            clipBottomPx = 930f,
        )
        assertTrue(clipped.isVisible)
        assertEquals(1650f, clipped.leftPx, 0.01f)
        assertEquals(72f, clipped.widthPx, 0.01f)
        assertEquals(76f, clipped.topPx, 0.01f)
        assertEquals(264f, clipped.heightPx, 0.01f)
        assertEquals(-36f, clipped.drawTranslateYPx, 0.01f)
    }

    @Test
    fun musicSourceDescriptorCoversEverySourceAndBannerNoticesAreTyped() {
        for (source in MusicSourceType.entries) {
            val desc = FoliaSourcePluginRegistry.descriptorFor(source)
            assertEquals(source, desc.source)
            assertTrue("Descriptor subtitle must be non-blank for $source", desc.subtitle.isNotBlank())
        }
        val trial = PlaybackNotice.TrialPreview(MusicSourceType.QQ_MUSIC, "试听中")
        assertTrue(trial.authRequired)
        val loading = PlaybackNotice.Loading("正在解析…")
        assertFalse(loading.authRequired)
        val toast = ToastNotice(id = 42L, message = "已展开热门单曲")
        assertEquals(3200L, toast.durationMs)

        // Scheme A live lyric token stays neutral & distinct from warning amber in both themes
        assertNotEquals(LightPearlChromePalette.amberInk, LightPearlChromePalette.lyricLiveInk)
        assertNotEquals(ObsidianDarkChromePalette.amberInk, ObsidianDarkChromePalette.lyricLiveInk)
    }

    @Test
    fun webConfigKeyAndSurfaceSpecExcludeDeadFieldsTrackAlbumAndResizeAndHideCompanionMonetWaveform() {
        val baseTrack = TrackItem(
            id = "t1",
            title = "First Love",
            artist = "宇多田光",
            album = "First Love",
            durationMs = 258_000L,
            sourceType = MusicSourceType.LOCAL_DEVICE,
        )
        val baseState = PlayerUiState(
            currentTrack = baseTrack,
            visualConfig = SpatialVisualConfig(
                visualizerMode = FoliaVisualizerMode.MONET,
                monetAudioVis = MonetAudioVisPreset.BARS,
                zDepthDp = 42f,
            ),
        )

        // Dead zDepthDp must NOT trigger WebView config or surface pushes
        val deeperState = baseState.copy(visualConfig = baseState.visualConfig.copy(zDepthDp = 96f))
        assertEquals(buildWebConfigKey(baseState), buildWebConfigKey(deeperState))
        assertEquals(
            buildWebSurfaceSpec(state = baseState, stageWidthDp = 1272f, stageHeightDp = 634f),
            buildWebSurfaceSpec(state = deeperState, stageWidthDp = 1272f, stageHeightDp = 634f),
        )

        // Album changes MUST invalidate WebConfigKey
        val renamedAlbum = baseState.copy(currentTrack = baseTrack.copy(album = "First Love (2014 Remaster)"))
        assertNotEquals(buildWebConfigKey(baseState), buildWebConfigKey(renamedAlbum))

        // Ink luminance changes MUST invalidate coverPaletteSig even when accent/secondary are unchanged
        val palA = CoverFluidPalette(
            deepBase = Color(0xFF0A0C12),
            primary = Color(0xFF334455),
            secondary = Color(0xFF556677),
            accent = Color(0xFF8899AA),
            inkPrimary = Color(0xFFE0E5EE),
            inkSecondary = Color(0xFFA0AABB),
            inkAccent = Color(0xFF9ECFFF),
        )
        val palB = palA.copy(inkPrimary = Color(0xFFFFFFFF))
        assertNotEquals(buildCoverPaletteSig(palA, true), buildCoverPaletteSig(palB, true))

        // Container resize MUST update stageSig inside surfaceOpts JSON
        val surfSmall = JSONObject(buildSurfaceOptsJson(buildWebSurfaceSpec(state = baseState, stageWidthDp = 1100f, stageHeightDp = 600f)))
        val surfLarge = JSONObject(buildSurfaceOptsJson(buildWebSurfaceSpec(state = baseState, stageWidthDp = 1400f, stageHeightDp = 760f)))
        assertNotEquals(surfSmall.getString("stageSig"), surfLarge.getString("stageSig"))

        // Companion Monet MUST suppress bottom audio waveform even when monetAudioVis == BARS
        val compCfg = JSONObject(FoliaWebPayloadBuilder.buildConfigJson(baseState, transparent = true, isCompanion = true))
        assertFalse(compCfg.getJSONObject("visualizerTunings").getJSONObject("monet").getBoolean("showAudioVisualization"))
        val stageCfg = JSONObject(FoliaWebPayloadBuilder.buildConfigJson(baseState, transparent = false, isCompanion = false))
        assertTrue(stageCfg.getJSONObject("visualizerTunings").getJSONObject("monet").getBoolean("showAudioVisualization"))

        val compMonetCss = buildSpatialFixesCss(
            transparent = true,
            isCompanion = true,
            chromeVisible = true,
            modeId = "monet",
            monetShowPortrait = true,
        )
        assertTrue("Companion Monet CSS must force-hide bottom waveform host", compMonetCss.contains("div.absolute.bottom-0.z-20.h-10 { display: none !important; }"))
    }

    @Test
    fun shippedWebBundleContainsAllCssHookTokensAndHasSelectorsRemainScoped() {
        // 1) Guardrail: every :has(...) in generated CSS across all modes/surfaces must be explicitly anchored
        val broadHasRegex = Regex("""(^|[\n{,]\s*)div\.flex\.h-full\.w-full\.items-center:has\(""")
        for (mode in FoliaVisualizerMode.entries) {
            for (isCompanion in listOf(false, true)) {
                for (scene in FoliaStageSceneMode.entries) {
                    val css = buildSpatialFixesCss(
                        transparent = isCompanion,
                        isCompanion = isCompanion,
                        chromeVisible = true,
                        modeId = mode.id,
                        stageSceneMode = scene,
                        monetShowPortrait = true,
                    )
                    assertFalse(
                        "Unscoped broad Monet flex :has() selector leaked for mode=${mode.id}, companion=$isCompanion",
                        broadHasRegex.containsMatchIn(css),
                    )
                }
            }
        }

        // 2) Guardrail: verify shipped folia-major asset bundle still contains key DOM tokens our CSS hooks target
        val assetsDir = listOf(
            File("src/main/assets/folia/assets"),
            File("app/src/main/assets/folia/assets"),
        ).firstOrNull { it.isDirectory }
        if (assetsDir != null) {
            val allBundleJs = assetsDir.listFiles { f -> f.isFile && f.name.endsWith(".js") }
                .orEmpty()
                .joinToString("\n") { it.readText() }
            val requiredTokens = listOf(
                "2xl:px-20",
                "group/monet-cover",
                "group/monet-description",
                "data-monet-mirrored",
                "data-now-playing-card",
                "data-overlap-fit-line",
                "data-visualizer-style",
                "rounded-3xl",
                "max-w-4xl",
            )
            for (token in requiredTokens) {
                assertTrue("Shipped folia-major bundle missing CSS hook token '$token'", allBundleJs.contains(token))
            }
        }
    }

    @Test
    fun launchModeBusPostMountQueueAndMountedPublishBehaveDeterministically() {
        LaunchModeBus.consumeInitialMode()
        LaunchModeBus.consumePendingPostMountCommands()

        // Publishing while MainStudio is already mounted must NOT leave stale initialLaunchMode behind
        LaunchModeBus.setMainStudioMounted(true)
        LaunchModeBus.publish("settings_open")
        assertNull("publish while mounted must not leave stale initialLaunchMode", LaunchModeBus.consumeInitialMode())

        // restoreMainThen queues follow-up commands cleanly until MainStudio mounts and drains them once
        LaunchModeBus.setMainStudioMounted(false)
        LaunchModeBus.restoreMainThen("settings_tab_ai")
        val drained = LaunchModeBus.consumePendingPostMountCommands()
        assertEquals(listOf("settings_tab_ai"), drained)
        assertTrue("Second drain must be empty", LaunchModeBus.consumePendingPostMountCommands().isEmpty())
    }

    @Test
    fun visualConfigPrefsStoreRoundTripsAll60PersistedKeysSymmetrically() {
        val emptyPrefs = InMemorySharedPreferences()
        val defaultCfg = SpatialVisualConfig()
        assertEquals(
            "Empty prefs must load exact SpatialVisualConfig defaults",
            defaultCfg,
            VisualConfigPrefsStore.loadVisualConfig(emptyPrefs),
        )

        fun <E : Enum<E>> otherThan(current: E, all: List<E>): E =
            all.firstOrNull { it != current } ?: current

        val mutated = SpatialVisualConfig(
            chromeThemeMode = otherThan(defaultCfg.chromeThemeMode, ChromeThemeMode.entries),
            stageFollowsChromeTheme = !defaultCfg.stageFollowsChromeTheme,
            visualizerMode = otherThan(defaultCfg.visualizerMode, FoliaVisualizerMode.entries),
            latentDisplayMode = otherThan(defaultCfg.latentDisplayMode, LatentDisplayMode.entries),
            nomandEffectMode = otherThan(defaultCfg.nomandEffectMode, NomandEffectMode.entries),
            nomandOriginalColors = !defaultCfg.nomandOriginalColors,
            soraBlank = !defaultCfg.soraBlank,
            backgroundOverlayEnabled = !defaultCfg.backgroundOverlayEnabled,
            backgroundOverlayOpacity = 0.55f,
            palette = otherThan(defaultCfg.palette, ThemePaletteId.entries),
            lyricFontStyle = otherThan(defaultCfg.lyricFontStyle, LyricFontStyle.entries),
            animationIntensity = otherThan(defaultCfg.animationIntensity, LyricAnimationIntensity.entries),
            spatialLayeredStage = !defaultCfg.spatialLayeredStage,
            zDepthDp = 32f,
            showTranslation = !defaultCfg.showTranslation,
            showPhonetic = !defaultCfg.showPhonetic,
            showHarmonySubtitle = !defaultCfg.showHarmonySubtitle,
            showNowPlayingCard = !defaultCfg.showNowPlayingCard,
            filterLyricCredits = !defaultCfg.filterLyricCredits,
            useCoverThemeColors = !defaultCfg.useCoverThemeColors,
            randomVisualizerPerSong = !defaultCfg.randomVisualizerPerSong,
            handwritingEnabled = !defaultCfg.handwritingEnabled,
            mirrorLayoutEnabled = !defaultCfg.mirrorLayoutEnabled,
            pendoloHubView = !defaultCfg.pendoloHubView,
            filmPostProcessEnabled = !defaultCfg.filmPostProcessEnabled,
            metaphorNegative = !defaultCfg.metaphorNegative,
            metaphorFlipPaperInk = !defaultCfg.metaphorFlipPaperInk,
            metaphorTransitionsEnabled = !defaultCfg.metaphorTransitionsEnabled,
            machiScene = otherThan(defaultCfg.machiScene, MachiScenePreset.entries),
            machiTimeOfDay = otherThan(defaultCfg.machiTimeOfDay, MachiTimePreset.entries),
            machiWeather = otherThan(defaultCfg.machiWeather, MachiWeatherPreset.entries),
            machiMotionEnabled = !defaultCfg.machiMotionEnabled,
            nebbiaScene = otherThan(defaultCfg.nebbiaScene, NebbiaScenePreset.entries),
            nebbiaAppear = otherThan(defaultCfg.nebbiaAppear, NebbiaAppearPreset.entries),
            nebbiaFade = otherThan(defaultCfg.nebbiaFade, NebbiaFadePreset.entries),
            tuneScene = otherThan(defaultCfg.tuneScene, TuneScenePreset.entries),
            tuneCharacter = otherThan(defaultCfg.tuneCharacter, TuneCharacterPreset.entries),
            tiltColorPreset = otherThan(defaultCfg.tiltColorPreset, TiltColorPreset.entries),
            hanabiColorPreset = otherThan(defaultCfg.hanabiColorPreset, HanabiColorPreset.entries),
            lumiereTrailsEnabled = !defaultCfg.lumiereTrailsEnabled,
            lumiereColorMix = otherThan(defaultCfg.lumiereColorMix, LumiereColorMixPreset.entries),
            cappellaAvatarSource = otherThan(defaultCfg.cappellaAvatarSource, CappellaAvatarSource.entries),
            cappellaShowEmoji = !defaultCfg.cappellaShowEmoji,
            temperaColorMode = otherThan(defaultCfg.temperaColorMode, TemperaColorMode.entries),
            temperaWholeLine = !defaultCfg.temperaWholeLine,
            fumeTrackingMode = otherThan(defaultCfg.fumeTrackingMode, FumeTrackingMode.entries),
            fumeShowPrintMarks = !defaultCfg.fumeShowPrintMarks,
            claddaghShowAxisLine = !defaultCfg.claddaghShowAxisLine,
            classicWordRotation = !defaultCfg.classicWordRotation,
            partitaShowGuideLines = !defaultCfg.partitaShowGuideLines,
            sonnetShowGuide = !defaultCfg.sonnetShowGuide,
            monetPortraitStyle = otherThan(defaultCfg.monetPortraitStyle, MonetPortraitStyle.entries),
            monetShowPortrait = !defaultCfg.monetShowPortrait,
            monetAudioVis = otherThan(defaultCfg.monetAudioVis, MonetAudioVisPreset.entries),
            monetDescriptionMode = otherThan(defaultCfg.monetDescriptionMode, MonetDescriptionMode.entries),
            showSongNoteOnMonet = !defaultCfg.showSongNoteOnMonet,
            stageSceneMode = otherThan(defaultCfg.stageSceneMode, FoliaStageSceneMode.entries),
            sceneBeatReactive = !defaultCfg.sceneBeatReactive,
            scenePulseIntensity = 0.92f,
            sceneBorderGlow = !defaultCfg.sceneBorderGlow,
        )

        val prefs = InMemorySharedPreferences()
        VisualConfigPrefsStore.saveVisualConfig(prefs, mutated)
        assertEquals(
            "Every key in PERSISTED_KEYS must be written by saveVisualConfig",
            VisualConfigPrefsStore.PERSISTED_KEYS,
            prefs.all.keys,
        )
        assertEquals(
            "Loaded SpatialVisualConfig must round-trip all 60 persisted fields identically",
            mutated,
            VisualConfigPrefsStore.loadVisualConfig(prefs),
        )
    }

    @Test
    fun audioEqPrefsStoreRoundTripsV2AndMigratesLegacyPrefs() {
        val v2Prefs = InMemorySharedPreferences()
        val state = AudioEqState(
            enabled = true,
            preset = AudioEqPreset.LOFI,
            bandGainsDb = listOf(2f, 1.5f, 0f, -1f, -2f, 0.5f, 1f, 2.5f, -3f, -4f),
            effects = AudioEffectChainParams(
                highpassHz = 120f,
                lowpassHz = 9500f,
                drive = 0.35f,
                noise = 0.25f,
            ),
            customSlots = listOf(
                AudioEqCustomSlot(bandGainsDb = List(10) { it * 0.5f }),
                AudioEqCustomSlot(bandGainsDb = List(10) { -it * 0.25f }),
            ),
        )
        AudioEqPrefsStore.save(v2Prefs, state)
        val restored = AudioEqPrefsStore.load(v2Prefs)
        assertEquals(state.enabled, restored.enabled)
        assertEquals(state.preset, restored.preset)
        assertEquals(state.bandGainsDb, restored.bandGainsDb)
        assertEquals(state.effects.highpassHz, restored.effects.highpassHz, 0.01f)
        assertEquals(state.effects.lowpassHz, restored.effects.lowpassHz, 0.01f)

        val legacyPrefs = InMemorySharedPreferences()
        legacyPrefs.edit()
            .putBoolean(AudioEqPrefsStore.KEY_LEGACY_ENABLED, true)
            .putString(AudioEqPrefsStore.KEY_LEGACY_PRESET, AudioEqPreset.VOCAL.id)
            .apply()
        val migrated = AudioEqPrefsStore.load(legacyPrefs)
        assertTrue(migrated.enabled)
        assertEquals(AudioEqPreset.VOCAL, migrated.preset)
    }

    @Test
    fun spatialNavEventRoundTripsCanonicalWireCommandsAndNormalizesAliases() {
        val canonicalEvents = listOf(
            SpatialNavEvent.RestoreMain,
            SpatialNavEvent.EnterCompanion,
            SpatialNavEvent.CloseCompanion,
            SpatialNavEvent.OpenSettings(null),
            SpatialNavEvent.OpenSettings(SettingsTab.SOURCES),
            SpatialNavEvent.OpenSettings(SettingsTab.VISUALS),
            SpatialNavEvent.OpenSettings(SettingsTab.AI_THEME),
            SpatialNavEvent.OpenSettings(SettingsTab.SELF_HOSTED),
            SpatialNavEvent.OpenSettings(SettingsTab.ABOUT),
            SpatialNavEvent.OpenSettings(SettingsTab.MARKETPLACE),
            SpatialNavEvent.CloseSettings,
            SpatialNavEvent.ToggleSettings,
            SpatialNavEvent.OpenPanel(SpatialNavEvent.PANEL_DEFAULT),
            SpatialNavEvent.OpenPanel(SpatialNavEvent.PANEL_THEMES),
            SpatialNavEvent.ClosePanel,
            SpatialNavEvent.SetPopover(SpatialPopover.QUEUE, PopoverAction.TOGGLE),
            SpatialNavEvent.SetPopover(SpatialPopover.AUDIO_FX, PopoverAction.OPEN),
            SpatialNavEvent.NavigateEffects(EffectsNavTarget.PICKER_SCENE),
            SpatialNavEvent.LocatePlaying,
            SpatialNavEvent.ResetWallPan,
            SpatialNavEvent.RecenterCollectionSpine,
        )
        for (event in canonicalEvents) {
            val wire = event.toWireCommand()
            assertEquals("Round-trip mismatch for $event -> '$wire'", event, SpatialNavEvent.fromWireCommand(wire))
        }
        assertEquals(
            SpatialNavEvent.OpenSettings(SettingsTab.VISUALS),
            SpatialNavEvent.fromWireCommand("settings_tab_visuals"),
        )
        assertEquals(
            SpatialNavEvent.OpenSettings(SettingsTab.AI_THEME),
            SpatialNavEvent.fromWireCommand("settings_tab_2"),
        )
    }

    @Test
    fun foliaHttpClientsShareGlobalConnectionPoolAndDispatcherAndCommonUtilsWork() {
        val derived = FoliaHttpClients.newClient(connectTimeoutSec = 5L, readTimeoutSec = 10L)
        assertSame(
            "Derived HTTP clients must share the global OkHttp ConnectionPool",
            FoliaHttpClients.shared.connectionPool,
            derived.connectionPool,
        )
        assertSame(
            "Derived HTTP clients must share the global OkHttp Dispatcher",
            FoliaHttpClients.shared.dispatcher,
            derived.dispatcher,
        )

        assertEquals("900150983cd24fb0d6963f7d28e17f72", FoliaHashUtils.md5Hex("abc"))
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            FoliaHashUtils.sha256Hex("abc"),
        )
        val parsed = FoliaCookieUtils.parseCookieMap("MUSIC_U=abc123; __csrf=xyz; foo=bar")
        assertEquals("abc123", FoliaCookieUtils.extractCookieValue(parsed, "music_u"))
        val merged = FoliaCookieUtils.mergeCookies("a=1; b=2", mapOf("b" to "9", "c" to "3"))
        assertEquals("9", FoliaCookieUtils.extractCookieValue(merged, "b"))
        assertEquals("3", FoliaCookieUtils.extractCookieValue(merged, "c"))
    }

    @Test
    fun clearingSearchDismissesResultsStripAndRestoresPreSearchWall() {
        val originalTile = PlaylistTile(
            id = "pl_1",
            sourceType = MusicSourceType.KUGOU_MUSIC,
            title = "原推荐歌单",
            subtitle = "酷狗",
            coverUrl = null,
        )
        val searchTile = PlaylistTile(
            id = "search_1",
            sourceType = MusicSourceType.KUGOU_MUSIC,
            title = "搜索 · ビビデバ",
            subtitle = "搜索结果",
            coverUrl = null,
        )
        val hit = TrackItem(
            id = "kg_1",
            title = "ビビデバ",
            artist = "星街すいせい",
            album = "新星目録",
            durationMs = 165_000L,
            sourceType = MusicSourceType.KUGOU_MUSIC,
            sourceRef = "hash1",
        )
        val activeSearch = PlayerUiState(
            currentSource = MusicSourceType.KUGOU_MUSIC,
            exploreCategory = ExploreCategory.RECOMMEND,
            searchQuery = "ビビデバ",
            searchResults = listOf(hit),
            isSearching = true,
            exploreTiles = listOf(searchTile),
        )
        val snapshot = Triple(MusicSourceType.KUGOU_MUSIC, ExploreCategory.RECOMMEND, listOf(originalTile))

        val (clearedWithSnapshot, reloadWithSnapshot) = SpatialPlayerRepository.computeClearedSearchState(
            current = activeSearch,
            snapshot = snapshot,
            restoredLocalTracks = null,
        )
        assertEquals("", clearedWithSnapshot.searchQuery)
        assertTrue(clearedWithSnapshot.searchResults.isEmpty())
        assertFalse(clearedWithSnapshot.isSearching)
        assertEquals(listOf(originalTile), clearedWithSnapshot.exploreTiles)
        assertFalse("Snapshot hit should restore wall instantly without network reload", reloadWithSnapshot)

        val (clearedWithoutSnapshot, reloadWithoutSnapshot) = SpatialPlayerRepository.computeClearedSearchState(
            current = activeSearch,
            snapshot = null,
            restoredLocalTracks = null,
        )
        assertTrue(clearedWithoutSnapshot.searchResults.isEmpty())
        assertTrue("Missing snapshot on online search clear should request wall reload", reloadWithoutSnapshot)
    }
}

private class InMemorySharedPreferences : SharedPreferences {
    private val map = LinkedHashMap<String, Any?>()

    override fun getAll(): MutableMap<String, *> = LinkedHashMap(map)
    override fun getString(key: String?, defValue: String?): String? = map[key] as? String ?: defValue
    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
        (map[key] as? Set<String>)?.toMutableSet() ?: defValues
    override fun getInt(key: String?, defValue: Int): Int = map[key] as? Int ?: defValue
    override fun getLong(key: String?, defValue: Long): Long = map[key] as? Long ?: defValue
    override fun getFloat(key: String?, defValue: Float): Float = map[key] as? Float ?: defValue
    override fun getBoolean(key: String?, defValue: Boolean): Boolean = map[key] as? Boolean ?: defValue
    override fun contains(key: String?): Boolean = map.containsKey(key)
    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val pending = LinkedHashMap<String, Any?>()
        private var clearAll = false

        override fun putString(key: String?, value: String?) = apply { if (key != null) pending[key] = value }
        override fun putStringSet(key: String?, values: MutableSet<String>?) = apply { if (key != null) pending[key] = values?.toSet() }
        override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
        override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
        override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
        override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
        override fun remove(key: String?) = apply { if (key != null) pending[key] = null }
        override fun clear() = apply { clearAll = true }
        override fun commit(): Boolean {
            apply()
            return true
        }
        override fun apply() {
            if (clearAll) map.clear()
            for ((k, v) in pending) {
                if (v == null) map.remove(k) else map[k] = v
            }
        }
    }
}
