package com.example.foliaspatial.p7f3a9c12.player

import android.content.Context
import android.content.SharedPreferences
import com.example.foliaspatial.p7f3a9c12.model.CappellaAvatarSource
import com.example.foliaspatial.p7f3a9c12.model.ChromeThemeMode
import com.example.foliaspatial.p7f3a9c12.model.DEFAULT_STAGE_Z_DEPTH_DP
import com.example.foliaspatial.p7f3a9c12.model.FoliaStageSceneMode
import com.example.foliaspatial.p7f3a9c12.model.FoliaVisualizerMode
import com.example.foliaspatial.p7f3a9c12.model.FumeTrackingMode
import com.example.foliaspatial.p7f3a9c12.model.HanabiColorPreset
import com.example.foliaspatial.p7f3a9c12.model.LatentDisplayMode
import com.example.foliaspatial.p7f3a9c12.model.LumiereColorMixPreset
import com.example.foliaspatial.p7f3a9c12.model.LyricAnimationIntensity
import com.example.foliaspatial.p7f3a9c12.model.LyricFontStyle
import com.example.foliaspatial.p7f3a9c12.model.MAX_STAGE_Z_DEPTH_DP
import com.example.foliaspatial.p7f3a9c12.model.MIN_STAGE_Z_DEPTH_DP
import com.example.foliaspatial.p7f3a9c12.model.MachiScenePreset
import com.example.foliaspatial.p7f3a9c12.model.MachiTimePreset
import com.example.foliaspatial.p7f3a9c12.model.MachiWeatherPreset
import com.example.foliaspatial.p7f3a9c12.model.MonetAudioVisPreset
import com.example.foliaspatial.p7f3a9c12.model.MonetDescriptionMode
import com.example.foliaspatial.p7f3a9c12.model.MonetPortraitStyle
import com.example.foliaspatial.p7f3a9c12.model.NebbiaAppearPreset
import com.example.foliaspatial.p7f3a9c12.model.NebbiaFadePreset
import com.example.foliaspatial.p7f3a9c12.model.NebbiaScenePreset
import com.example.foliaspatial.p7f3a9c12.model.NomandEffectMode
import com.example.foliaspatial.p7f3a9c12.model.SpatialVisualConfig
import com.example.foliaspatial.p7f3a9c12.model.TemperaColorMode
import com.example.foliaspatial.p7f3a9c12.model.ThemePaletteId
import com.example.foliaspatial.p7f3a9c12.model.TiltColorPreset
import com.example.foliaspatial.p7f3a9c12.model.TuneCharacterPreset
import com.example.foliaspatial.p7f3a9c12.model.TuneScenePreset

/**
 * Single source of truth for reading and persisting [SpatialVisualConfig] preferences in
 * `folia_spatial_prefs`. Preserves every existing preference key string and default verbatim
 * for seamless headset migration.
 *
 * Non-persisted / per-track [SpatialVisualConfig] fields intentionally excluded from [PERSISTED_KEYS]:
 * - `backgroundMode` (session-scoped; defaults to [com.example.foliaspatial.p7f3a9c12.model.FoliaBackgroundMode.LATENT])
 * - `backgroundVibrancy` (session-scoped; defaults to `0.78f`)
 * - `blurInactiveLines` (defaults to `true`)
 * - `lyricsFontScale` (session-scoped; defaults to `1.0f`)
 * - `lyricOffsetMs` (persisted per-track in [UserLibraryPersistence], never globally)
 */
internal object VisualConfigPrefsStore {

    const val PREFS_NAME = "folia_spatial_prefs"

    const val KEY_CHROME_THEME_MODE = "chrome_theme_mode"
    const val KEY_STAGE_FOLLOWS_CHROME_THEME = "stage_follows_chrome_theme"
    const val KEY_VISUALIZER_MODE_ID = "visualizer_mode_id"
    const val KEY_LATENT_DISPLAY_MODE = "latent_display_mode"
    const val KEY_NOMAND_EFFECT_MODE = "nomand_effect_mode"
    const val KEY_NOMAND_ORIGINAL_COLORS = "nomand_original_colors"
    const val KEY_SORA_BLANK = "sora_blank"
    const val KEY_BG_READABILITY_OVERLAY_ENABLED = "bg_readability_overlay_enabled"
    const val KEY_BG_READABILITY_OVERLAY_OPACITY = "bg_readability_overlay_opacity"
    const val KEY_VISUAL_PALETTE_ID = "visual_palette_id"
    const val KEY_LYRIC_FONT_STYLE = "viz_lyric_font_style"
    const val KEY_ANIMATION_INTENSITY = "viz_animation_intensity"
    const val KEY_SPATIAL_LAYERED_STAGE = "spatial_layered_stage"
    const val KEY_SPATIAL_STAGE_Z_DEPTH_DP = "spatial_stage_z_depth_v2_dp"
    const val KEY_SHOW_TRANSLATION = "show_translation"
    const val KEY_SHOW_PHONETIC = "show_phonetic"
    const val KEY_SHOW_HARMONY_SUBTITLE = "show_harmony_subtitle"
    const val KEY_SHOW_NOW_PLAYING_CARD = "show_now_playing_card"
    const val KEY_FILTER_LYRIC_CREDITS = "filter_lyric_credits"
    const val KEY_USE_COVER_THEME_COLORS = "use_cover_theme_colors"
    const val KEY_RANDOM_VISUALIZER_PER_SONG = "random_visualizer_per_song"
    const val KEY_HANDWRITING_ENABLED = "viz_handwriting_enabled"
    const val KEY_MIRROR_LAYOUT_ENABLED = "viz_mirror_layout_enabled"
    const val KEY_PENDOLO_HUB_VIEW = "viz_pendolo_hub_view"
    const val KEY_FILM_POST_PROCESS = "viz_film_post_process"
    const val KEY_METAPHOR_NEGATIVE = "viz_metaphor_negative"
    const val KEY_METAPHOR_FLIP_PAPER_INK = "viz_metaphor_flip_paper_ink"
    const val KEY_METAPHOR_TRANSITIONS = "viz_metaphor_transitions"
    const val KEY_MACHI_SCENE = "viz_machi_scene"
    const val KEY_MACHI_TIME = "viz_machi_time"
    const val KEY_MACHI_WEATHER = "viz_machi_weather"
    const val KEY_MACHI_MOTION = "viz_machi_motion"
    const val KEY_NEBBIA_SCENE = "viz_nebbia_scene"
    const val KEY_NEBBIA_APPEAR = "viz_nebbia_appear"
    const val KEY_NEBBIA_FADE = "viz_nebbia_fade"
    const val KEY_TUNE_SCENE = "viz_tune_scene"
    const val KEY_TUNE_CHARACTER = "viz_tune_character"
    const val KEY_TILT_COLOR = "viz_tilt_color"
    const val KEY_HANABI_COLOR = "viz_hanabi_color"
    const val KEY_LUMIERE_TRAILS = "viz_lumiere_trails"
    const val KEY_LUMIERE_COLOR_MIX = "viz_lumiere_color_mix"
    const val KEY_CAPPELLA_AVATAR = "viz_cappella_avatar"
    const val KEY_CAPPELLA_EMOJI = "viz_cappella_emoji"
    const val KEY_TEMPERA_COLOR = "viz_tempera_color"
    const val KEY_TEMPERA_WHOLE_LINE = "viz_tempera_whole_line"
    const val KEY_FUME_TRACKING = "viz_fume_tracking"
    const val KEY_FUME_PRINT_MARKS = "viz_fume_print_marks"
    const val KEY_CLADDAGH_AXIS_LINE = "viz_claddagh_axis_line"
    const val KEY_CLASSIC_WORD_ROTATION = "viz_classic_word_rotation"
    const val KEY_PARTITA_GUIDE_LINES = "viz_partita_guide_lines"
    const val KEY_SONNET_GUIDE = "viz_sonnet_guide"
    const val KEY_MONET_PORTRAIT_STYLE = "viz_monet_portrait_style"
    const val KEY_MONET_SHOW_PORTRAIT = "viz_monet_show_portrait"
    const val KEY_MONET_AUDIO_VIS = "viz_monet_audio_vis"
    const val KEY_MONET_DESC_MODE = "viz_monet_desc_mode"
    const val KEY_SHOW_SONG_NOTE_ON_MONET = "viz_show_note_on_monet"
    const val KEY_STAGE_SCENE_MODE = "stage_scene_mode"
    const val KEY_STAGE_SCENE_BEAT_REACTIVE = "stage_scene_beat_reactive"
    const val KEY_STAGE_SCENE_PULSE_INTENSITY = "stage_scene_pulse_intensity"
    const val KEY_STAGE_SCENE_BORDER_GLOW = "stage_scene_border_glow"

    /** Auxiliary keys updated alongside visualizer mode switches (not fields of [SpatialVisualConfig]). */
    const val KEY_COMPANION_MODE_ID = "companion_mode_id"
    const val KEY_ACTIVE_MOD_VISUALIZER_ID = "active_mod_visualizer_id"

    /**
     * Exact registry of all 60 preference keys read by [loadVisualConfig] and written symmetrically
     * by [saveVisualConfig].
     */
    val PERSISTED_KEYS: Set<String> = linkedSetOf(
        KEY_CHROME_THEME_MODE,
        KEY_STAGE_FOLLOWS_CHROME_THEME,
        KEY_VISUALIZER_MODE_ID,
        KEY_LATENT_DISPLAY_MODE,
        KEY_NOMAND_EFFECT_MODE,
        KEY_NOMAND_ORIGINAL_COLORS,
        KEY_SORA_BLANK,
        KEY_BG_READABILITY_OVERLAY_ENABLED,
        KEY_BG_READABILITY_OVERLAY_OPACITY,
        KEY_VISUAL_PALETTE_ID,
        KEY_LYRIC_FONT_STYLE,
        KEY_ANIMATION_INTENSITY,
        KEY_SPATIAL_LAYERED_STAGE,
        KEY_SPATIAL_STAGE_Z_DEPTH_DP,
        KEY_SHOW_TRANSLATION,
        KEY_SHOW_PHONETIC,
        KEY_SHOW_HARMONY_SUBTITLE,
        KEY_SHOW_NOW_PLAYING_CARD,
        KEY_FILTER_LYRIC_CREDITS,
        KEY_USE_COVER_THEME_COLORS,
        KEY_RANDOM_VISUALIZER_PER_SONG,
        KEY_HANDWRITING_ENABLED,
        KEY_MIRROR_LAYOUT_ENABLED,
        KEY_PENDOLO_HUB_VIEW,
        KEY_FILM_POST_PROCESS,
        KEY_METAPHOR_NEGATIVE,
        KEY_METAPHOR_FLIP_PAPER_INK,
        KEY_METAPHOR_TRANSITIONS,
        KEY_MACHI_SCENE,
        KEY_MACHI_TIME,
        KEY_MACHI_WEATHER,
        KEY_MACHI_MOTION,
        KEY_NEBBIA_SCENE,
        KEY_NEBBIA_APPEAR,
        KEY_NEBBIA_FADE,
        KEY_TUNE_SCENE,
        KEY_TUNE_CHARACTER,
        KEY_TILT_COLOR,
        KEY_HANABI_COLOR,
        KEY_LUMIERE_TRAILS,
        KEY_LUMIERE_COLOR_MIX,
        KEY_CAPPELLA_AVATAR,
        KEY_CAPPELLA_EMOJI,
        KEY_TEMPERA_COLOR,
        KEY_TEMPERA_WHOLE_LINE,
        KEY_FUME_TRACKING,
        KEY_FUME_PRINT_MARKS,
        KEY_CLADDAGH_AXIS_LINE,
        KEY_CLASSIC_WORD_ROTATION,
        KEY_PARTITA_GUIDE_LINES,
        KEY_SONNET_GUIDE,
        KEY_MONET_PORTRAIT_STYLE,
        KEY_MONET_SHOW_PORTRAIT,
        KEY_MONET_AUDIO_VIS,
        KEY_MONET_DESC_MODE,
        KEY_SHOW_SONG_NOTE_ON_MONET,
        KEY_STAGE_SCENE_MODE,
        KEY_STAGE_SCENE_BEAT_REACTIVE,
        KEY_STAGE_SCENE_PULSE_INTENSITY,
        KEY_STAGE_SCENE_BORDER_GLOW,
    )

    fun loadVisualConfig(
        prefs: SharedPreferences,
        base: SpatialVisualConfig = SpatialVisualConfig(),
    ): SpatialVisualConfig {
        val savedVizMode = prefs.getString(KEY_VISUALIZER_MODE_ID, null)
            ?.takeIf { it.isNotBlank() }
            ?.let { FoliaVisualizerMode.fromId(it) }
            ?: FoliaVisualizerMode.LUMIERE
        val savedPalName = prefs.getString(KEY_VISUAL_PALETTE_ID, null)
        val savedPalette = ThemePaletteId.entries.firstOrNull { it.name == savedPalName }
            ?: ThemePaletteId.AURORA

        return base.copy(
            visualizerMode = savedVizMode,
            chromeThemeMode = ChromeThemeMode.fromId(
                prefs.getString(KEY_CHROME_THEME_MODE, ChromeThemeMode.LIGHT_PEARL.id),
            ),
            stageFollowsChromeTheme = prefs.getBoolean(KEY_STAGE_FOLLOWS_CHROME_THEME, true),
            spatialLayeredStage = prefs.getBoolean(KEY_SPATIAL_LAYERED_STAGE, true),
            zDepthDp = prefs.getFloat(KEY_SPATIAL_STAGE_Z_DEPTH_DP, DEFAULT_STAGE_Z_DEPTH_DP)
                .coerceIn(MIN_STAGE_Z_DEPTH_DP, MAX_STAGE_Z_DEPTH_DP),
            latentDisplayMode = LatentDisplayMode.fromId(
                prefs.getString(KEY_LATENT_DISPLAY_MODE, LatentDisplayMode.BOTH.id),
            ),
            nomandEffectMode = NomandEffectMode.fromId(
                prefs.getString(KEY_NOMAND_EFFECT_MODE, NomandEffectMode.DITHERING.id),
            ),
            nomandOriginalColors = prefs.getBoolean(KEY_NOMAND_ORIGINAL_COLORS, false),
            soraBlank = prefs.getBoolean(KEY_SORA_BLANK, false),
            backgroundOverlayEnabled = prefs.getBoolean(KEY_BG_READABILITY_OVERLAY_ENABLED, true),
            backgroundOverlayOpacity = prefs.getFloat(KEY_BG_READABILITY_OVERLAY_OPACITY, 0.35f)
                .coerceIn(0f, 1f),
            lyricFontStyle = LyricFontStyle.fromId(
                prefs.getString(KEY_LYRIC_FONT_STYLE, LyricFontStyle.SERIF.id),
            ),
            animationIntensity = LyricAnimationIntensity.fromId(
                prefs.getString(KEY_ANIMATION_INTENSITY, LyricAnimationIntensity.NORMAL.id),
            ),
            showTranslation = prefs.getBoolean(KEY_SHOW_TRANSLATION, true),
            showPhonetic = prefs.getBoolean(KEY_SHOW_PHONETIC, true),
            showHarmonySubtitle = prefs.getBoolean(KEY_SHOW_HARMONY_SUBTITLE, true),
            showNowPlayingCard = prefs.getBoolean(KEY_SHOW_NOW_PLAYING_CARD, true),
            filterLyricCredits = prefs.getBoolean(KEY_FILTER_LYRIC_CREDITS, true),
            useCoverThemeColors = prefs.getBoolean(KEY_USE_COVER_THEME_COLORS, true),
            palette = savedPalette,
            randomVisualizerPerSong = prefs.getBoolean(KEY_RANDOM_VISUALIZER_PER_SONG, false),
            handwritingEnabled = prefs.getBoolean(KEY_HANDWRITING_ENABLED, false),
            mirrorLayoutEnabled = prefs.getBoolean(KEY_MIRROR_LAYOUT_ENABLED, false),
            pendoloHubView = prefs.getBoolean(KEY_PENDOLO_HUB_VIEW, false),
            filmPostProcessEnabled = prefs.getBoolean(KEY_FILM_POST_PROCESS, false),
            metaphorNegative = prefs.getBoolean(KEY_METAPHOR_NEGATIVE, true),
            metaphorFlipPaperInk = prefs.getBoolean(KEY_METAPHOR_FLIP_PAPER_INK, false),
            metaphorTransitionsEnabled = prefs.getBoolean(KEY_METAPHOR_TRANSITIONS, true),
            machiScene = MachiScenePreset.fromId(
                prefs.getString(KEY_MACHI_SCENE, MachiScenePreset.AUTO.id),
            ),
            machiTimeOfDay = MachiTimePreset.fromId(
                prefs.getString(KEY_MACHI_TIME, MachiTimePreset.AUTO.id),
            ),
            machiWeather = MachiWeatherPreset.fromId(
                prefs.getString(KEY_MACHI_WEATHER, MachiWeatherPreset.RAIN.id),
            ),
            machiMotionEnabled = prefs.getBoolean(KEY_MACHI_MOTION, true),
            nebbiaScene = NebbiaScenePreset.fromId(
                prefs.getString(KEY_NEBBIA_SCENE, NebbiaScenePreset.NIGHT.id),
            ),
            nebbiaAppear = NebbiaAppearPreset.fromId(
                prefs.getString(KEY_NEBBIA_APPEAR, NebbiaAppearPreset.AUTO.id),
            ),
            nebbiaFade = NebbiaFadePreset.fromId(
                prefs.getString(KEY_NEBBIA_FADE, NebbiaFadePreset.FOG.id),
            ),
            tuneScene = TuneScenePreset.fromId(
                prefs.getString(KEY_TUNE_SCENE, TuneScenePreset.AUTO.id),
            ),
            tuneCharacter = TuneCharacterPreset.fromId(
                prefs.getString(KEY_TUNE_CHARACTER, TuneCharacterPreset.FOLIA.id),
            ),
            tiltColorPreset = TiltColorPreset.fromId(
                prefs.getString(KEY_TILT_COLOR, TiltColorPreset.DEFAULT.id),
            ),
            hanabiColorPreset = HanabiColorPreset.fromId(
                prefs.getString(KEY_HANABI_COLOR, HanabiColorPreset.MIXED.id),
            ),
            lumiereTrailsEnabled = prefs.getBoolean(KEY_LUMIERE_TRAILS, true),
            lumiereColorMix = LumiereColorMixPreset.fromId(
                prefs.getString(KEY_LUMIERE_COLOR_MIX, LumiereColorMixPreset.BALANCED.id),
            ),
            cappellaAvatarSource = CappellaAvatarSource.fromId(
                prefs.getString(KEY_CAPPELLA_AVATAR, CappellaAvatarSource.COVER.id),
            ),
            cappellaShowEmoji = prefs.getBoolean(KEY_CAPPELLA_EMOJI, true),
            temperaColorMode = TemperaColorMode.fromId(
                prefs.getString(KEY_TEMPERA_COLOR, TemperaColorMode.DUO.id),
            ),
            temperaWholeLine = prefs.getBoolean(KEY_TEMPERA_WHOLE_LINE, false),
            fumeTrackingMode = FumeTrackingMode.fromId(
                prefs.getString(KEY_FUME_TRACKING, FumeTrackingMode.SMOOTH.id),
            ),
            fumeShowPrintMarks = prefs.getBoolean(KEY_FUME_PRINT_MARKS, true),
            claddaghShowAxisLine = prefs.getBoolean(KEY_CLADDAGH_AXIS_LINE, true),
            classicWordRotation = prefs.getBoolean(KEY_CLASSIC_WORD_ROTATION, true),
            partitaShowGuideLines = prefs.getBoolean(KEY_PARTITA_GUIDE_LINES, true),
            sonnetShowGuide = prefs.getBoolean(KEY_SONNET_GUIDE, false),
            monetPortraitStyle = MonetPortraitStyle.fromId(
                prefs.getString(KEY_MONET_PORTRAIT_STYLE, MonetPortraitStyle.GALLERY_RECT.id),
            ),
            monetShowPortrait = prefs.getBoolean(KEY_MONET_SHOW_PORTRAIT, true),
            monetAudioVis = MonetAudioVisPreset.fromId(
                prefs.getString(KEY_MONET_AUDIO_VIS, MonetAudioVisPreset.OFF.id),
            ),
            monetDescriptionMode = MonetDescriptionMode.fromId(
                prefs.getString(KEY_MONET_DESC_MODE, MonetDescriptionMode.AUTO.id),
            ),
            showSongNoteOnMonet = prefs.getBoolean(KEY_SHOW_SONG_NOTE_ON_MONET, false),
            stageSceneMode = FoliaStageSceneMode.fromId(
                prefs.getString(KEY_STAGE_SCENE_MODE, FoliaStageSceneMode.NONE.id),
            ),
            sceneBeatReactive = prefs.getBoolean(KEY_STAGE_SCENE_BEAT_REACTIVE, false),
            scenePulseIntensity = prefs.getFloat(KEY_STAGE_SCENE_PULSE_INTENSITY, 0.68f)
                .coerceIn(0f, 1f),
            sceneBorderGlow = prefs.getBoolean(KEY_STAGE_SCENE_BORDER_GLOW, false),
        )
    }

    fun saveVisualConfig(prefs: SharedPreferences, config: SpatialVisualConfig) {
        prefs.edit().apply {
            putString(KEY_CHROME_THEME_MODE, config.chromeThemeMode.id)
            putBoolean(KEY_STAGE_FOLLOWS_CHROME_THEME, config.stageFollowsChromeTheme)
            putString(KEY_VISUALIZER_MODE_ID, config.visualizerMode.id)
            putString(KEY_LATENT_DISPLAY_MODE, config.latentDisplayMode.id)
            putString(KEY_NOMAND_EFFECT_MODE, config.nomandEffectMode.id)
            putBoolean(KEY_NOMAND_ORIGINAL_COLORS, config.nomandOriginalColors)
            putBoolean(KEY_SORA_BLANK, config.soraBlank)
            putBoolean(KEY_BG_READABILITY_OVERLAY_ENABLED, config.backgroundOverlayEnabled)
            putFloat(KEY_BG_READABILITY_OVERLAY_OPACITY, config.backgroundOverlayOpacity.coerceIn(0f, 1f))
            putString(KEY_VISUAL_PALETTE_ID, config.palette.name)
            putString(KEY_LYRIC_FONT_STYLE, config.lyricFontStyle.id)
            putString(KEY_ANIMATION_INTENSITY, config.animationIntensity.id)
            putBoolean(KEY_SPATIAL_LAYERED_STAGE, config.spatialLayeredStage)
            putFloat(
                KEY_SPATIAL_STAGE_Z_DEPTH_DP,
                config.zDepthDp.coerceIn(MIN_STAGE_Z_DEPTH_DP, MAX_STAGE_Z_DEPTH_DP),
            )
            putBoolean(KEY_SHOW_TRANSLATION, config.showTranslation)
            putBoolean(KEY_SHOW_PHONETIC, config.showPhonetic)
            putBoolean(KEY_SHOW_HARMONY_SUBTITLE, config.showHarmonySubtitle)
            putBoolean(KEY_SHOW_NOW_PLAYING_CARD, config.showNowPlayingCard)
            putBoolean(KEY_FILTER_LYRIC_CREDITS, config.filterLyricCredits)
            putBoolean(KEY_USE_COVER_THEME_COLORS, config.useCoverThemeColors)
            putBoolean(KEY_RANDOM_VISUALIZER_PER_SONG, config.randomVisualizerPerSong)
            putBoolean(KEY_HANDWRITING_ENABLED, config.handwritingEnabled)
            putBoolean(KEY_MIRROR_LAYOUT_ENABLED, config.mirrorLayoutEnabled)
            putBoolean(KEY_PENDOLO_HUB_VIEW, config.pendoloHubView)
            putBoolean(KEY_FILM_POST_PROCESS, config.filmPostProcessEnabled)
            putBoolean(KEY_METAPHOR_NEGATIVE, config.metaphorNegative)
            putBoolean(KEY_METAPHOR_FLIP_PAPER_INK, config.metaphorFlipPaperInk)
            putBoolean(KEY_METAPHOR_TRANSITIONS, config.metaphorTransitionsEnabled)
            putString(KEY_MACHI_SCENE, config.machiScene.id)
            putString(KEY_MACHI_TIME, config.machiTimeOfDay.id)
            putString(KEY_MACHI_WEATHER, config.machiWeather.id)
            putBoolean(KEY_MACHI_MOTION, config.machiMotionEnabled)
            putString(KEY_NEBBIA_SCENE, config.nebbiaScene.id)
            putString(KEY_NEBBIA_APPEAR, config.nebbiaAppear.id)
            putString(KEY_NEBBIA_FADE, config.nebbiaFade.id)
            putString(KEY_TUNE_SCENE, config.tuneScene.id)
            putString(KEY_TUNE_CHARACTER, config.tuneCharacter.id)
            putString(KEY_TILT_COLOR, config.tiltColorPreset.id)
            putString(KEY_HANABI_COLOR, config.hanabiColorPreset.id)
            putBoolean(KEY_LUMIERE_TRAILS, config.lumiereTrailsEnabled)
            putString(KEY_LUMIERE_COLOR_MIX, config.lumiereColorMix.id)
            putString(KEY_CAPPELLA_AVATAR, config.cappellaAvatarSource.id)
            putBoolean(KEY_CAPPELLA_EMOJI, config.cappellaShowEmoji)
            putString(KEY_TEMPERA_COLOR, config.temperaColorMode.id)
            putBoolean(KEY_TEMPERA_WHOLE_LINE, config.temperaWholeLine)
            putString(KEY_FUME_TRACKING, config.fumeTrackingMode.id)
            putBoolean(KEY_FUME_PRINT_MARKS, config.fumeShowPrintMarks)
            putBoolean(KEY_CLADDAGH_AXIS_LINE, config.claddaghShowAxisLine)
            putBoolean(KEY_CLASSIC_WORD_ROTATION, config.classicWordRotation)
            putBoolean(KEY_PARTITA_GUIDE_LINES, config.partitaShowGuideLines)
            putBoolean(KEY_SONNET_GUIDE, config.sonnetShowGuide)
            putString(KEY_MONET_PORTRAIT_STYLE, config.monetPortraitStyle.id)
            putBoolean(KEY_MONET_SHOW_PORTRAIT, config.monetShowPortrait)
            putString(KEY_MONET_AUDIO_VIS, config.monetAudioVis.id)
            putString(KEY_MONET_DESC_MODE, config.monetDescriptionMode.id)
            putBoolean(KEY_SHOW_SONG_NOTE_ON_MONET, config.showSongNoteOnMonet)
            putString(KEY_STAGE_SCENE_MODE, config.stageSceneMode.id)
            putBoolean(KEY_STAGE_SCENE_BEAT_REACTIVE, config.sceneBeatReactive)
            putFloat(KEY_STAGE_SCENE_PULSE_INTENSITY, config.scenePulseIntensity.coerceIn(0f, 1f))
            putBoolean(KEY_STAGE_SCENE_BORDER_GLOW, config.sceneBorderGlow)
        }.apply()
    }

    fun loadCompanionFallbackMode(
        prefs: SharedPreferences,
        mainMode: FoliaVisualizerMode,
    ): FoliaVisualizerMode {
        val savedCompanionRaw = prefs.getString(KEY_COMPANION_MODE_ID, null)
            ?.takeIf { it.isNotBlank() }
            ?.let { FoliaVisualizerMode.fromId(it) }
        return when {
            mainMode.supportsCompanionWindow -> mainMode
            savedCompanionRaw != null && savedCompanionRaw.supportsCompanionWindow -> savedCompanionRaw
            else -> FoliaVisualizerMode.LUMIERE
        }
    }

    fun saveVisualizerModeSelection(
        context: Context?,
        mode: FoliaVisualizerMode,
        activeModVisualizerId: String? = null,
    ) {
        val prefs = context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
        prefs.edit().apply {
            putString(KEY_VISUALIZER_MODE_ID, mode.id)
            if (mode.supportsCompanionWindow) {
                putString(KEY_COMPANION_MODE_ID, mode.id)
            }
            if (activeModVisualizerId == null) {
                remove(KEY_ACTIVE_MOD_VISUALIZER_ID)
            } else {
                putString(KEY_ACTIVE_MOD_VISUALIZER_ID, activeModVisualizerId)
            }
        }.apply()
    }

    fun putBoolean(context: Context?, key: String, value: Boolean) {
        context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putBoolean(key, value)
            ?.apply()
    }

    fun putFloat(context: Context?, key: String, value: Float) {
        context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putFloat(key, value)
            ?.apply()
    }

    fun putString(context: Context?, key: String, value: String) {
        context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString(key, value)
            ?.apply()
    }
}
