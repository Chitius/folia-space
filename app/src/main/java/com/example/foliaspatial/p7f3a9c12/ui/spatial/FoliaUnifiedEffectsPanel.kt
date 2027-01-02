package com.example.foliaspatial.p7f3a9c12.ui.spatial

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foliaspatial.p7f3a9c12.model.AiThemeGenerationStatus
import com.example.foliaspatial.p7f3a9c12.model.AudioStreamSpec
import com.example.foliaspatial.p7f3a9c12.model.CappellaAvatarSource
import com.example.foliaspatial.p7f3a9c12.model.ChromeThemeMode
import com.example.foliaspatial.p7f3a9c12.model.FoliaBackgroundMode
import com.example.foliaspatial.p7f3a9c12.model.FoliaStageSceneMode
import com.example.foliaspatial.p7f3a9c12.model.FoliaVisualizerMode
import com.example.foliaspatial.p7f3a9c12.model.FoliumModPerformanceMode
import com.example.foliaspatial.p7f3a9c12.model.FoliumModSurfaceOverride
import com.example.foliaspatial.p7f3a9c12.model.FoliumPicoSpatialMeta
import com.example.foliaspatial.p7f3a9c12.model.FoliumSettingField
import com.example.foliaspatial.p7f3a9c12.model.FoliumSettingType
import com.example.foliaspatial.p7f3a9c12.model.FoliumSpatialCapabilityResolver
import com.example.foliaspatial.p7f3a9c12.model.FumeTrackingMode
import com.example.foliaspatial.p7f3a9c12.model.HanabiColorPreset
import com.example.foliaspatial.p7f3a9c12.model.LatentDisplayMode
import com.example.foliaspatial.p7f3a9c12.model.LumiereColorMixPreset
import com.example.foliaspatial.p7f3a9c12.model.LyricAnimationIntensity
import com.example.foliaspatial.p7f3a9c12.model.LyricCandidate
import com.example.foliaspatial.p7f3a9c12.model.LyricFontStyle
import com.example.foliaspatial.p7f3a9c12.model.MAX_STAGE_Z_DEPTH_DP
import com.example.foliaspatial.p7f3a9c12.model.MIN_STAGE_Z_DEPTH_DP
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
import com.example.foliaspatial.p7f3a9c12.model.OnlineAudioQuality
import com.example.foliaspatial.p7f3a9c12.model.PLAYBACK_SPEED_PRESETS
import com.example.foliaspatial.p7f3a9c12.model.PlayerUiState
import com.example.foliaspatial.p7f3a9c12.model.StudioSurfaceMode
import com.example.foliaspatial.p7f3a9c12.model.TemperaColorMode
import com.example.foliaspatial.p7f3a9c12.model.ThemePaletteId
import com.example.foliaspatial.p7f3a9c12.model.TiltColorPreset
import com.example.foliaspatial.p7f3a9c12.model.TuneCharacterPreset
import com.example.foliaspatial.p7f3a9c12.model.TuneScenePreset
import com.example.foliaspatial.p7f3a9c12.platform.LaunchModeBus
import com.example.foliaspatial.p7f3a9c12.player.SpatialPlayerRepository
import com.example.foliaspatial.p7f3a9c12.ui.components.AiSparkleGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.AudioSlidersGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.CollapseChevronDownGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.PaletteSwatchGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.PlaybackOrderGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.ReadabilityOverlayLayersGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SearchMagnifierGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SettingsGearGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SimpleChevronLeftGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SimpleChevronRightGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.RandomDiceGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.StyleListMenuGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.ThemeSunMoonGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.VolumeSpeakerGlyph
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Slider
import com.pico.spatial.ui.design.Switch
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.foundation.layout.zOffset
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Host surface hosting the single unified [FoliaUnifiedEffectsPanel].
 */
internal enum class EffectsPanelSurface {
    STAGE,
    COMPANION,
    EXPLORE_WALL,
}

internal enum class EffectsBottomTab(val label: String) {
    CONTROL("控制"),
    LYRICS("歌词"),
    AUDIO("音效"),
    QUALITY("音质"),
    NOTES("笔记"),
}

internal enum class ExpandedEffectsPicker {
    NONE,
    SCENE,
    VISUALIZER,
    BACKGROUND,
}

internal enum class EffectsDetailSubPage(val title: String) {
    SCENE_MORE("场景 · 更多设置"),
    VISUALIZER_MORE("歌词样式 · 更多设置"),
    BACKGROUND_MORE("背景类型 · 更多设置"),
    THEME_DETAIL("主题与调色板"),
}

internal fun stepStageSceneMode(
    current: FoliaStageSceneMode,
    delta: Int,
): FoliaStageSceneMode {
    val entries = FoliaStageSceneMode.entries
    val curIdx = entries.indexOf(current).coerceAtLeast(0)
    return entries[Math.floorMod(curIdx + delta, entries.size)]
}

/**
 * Pure-JVM circular stepper across supported visualizer modes (skips `MACHI`/`NEBBIA` on Companion).
 */
internal fun stepVisualizerMode(
    current: FoliaVisualizerMode,
    delta: Int,
    isCompanion: Boolean,
): FoliaVisualizerMode {
    val allowed = if (isCompanion) {
        FoliaVisualizerMode.entries.filter {
            it != FoliaVisualizerMode.MACHI && it != FoliaVisualizerMode.NEBBIA
        }
    } else {
        FoliaVisualizerMode.entries
    }
    if (allowed.isEmpty()) return current
    val curIdx = allowed.indexOf(current).let { if (it < 0) 0 else it }
    val nextIdx = Math.floorMod(curIdx + delta, allowed.size)
    return allowed[nextIdx]
}

internal fun stepBackgroundMode(
    current: FoliaBackgroundMode,
    delta: Int,
): FoliaBackgroundMode {
    val entries = FoliaBackgroundMode.entries
    val curIdx = entries.indexOf(current).coerceAtLeast(0)
    return entries[Math.floorMod(curIdx + delta, entries.size)]
}

internal fun cycleAnimationIntensity(current: LyricAnimationIntensity): LyricAnimationIntensity {
    val entries = LyricAnimationIntensity.entries
    return entries[(entries.indexOf(current) + 1) % entries.size]
}

internal fun cycleLatentDisplayMode(current: LatentDisplayMode): LatentDisplayMode {
    val entries = LatentDisplayMode.entries
    return entries[(entries.indexOf(current) + 1) % entries.size]
}

internal fun cycleNomandEffectMode(current: NomandEffectMode): NomandEffectMode {
    val entries = NomandEffectMode.entries
    return entries[(entries.indexOf(current) + 1) % entries.size]
}

internal fun resolveEffectsThemeSegment(
    useCoverThemeColors: Boolean,
    aiThemeActive: Boolean,
    hasAiTheme: Boolean,
): Int = when {
    aiThemeActive && hasAiTheme -> 1
    useCoverThemeColors -> 0
    else -> 2
}

private val QuickMenuPopoverShape = RoundedCornerShape(18.dp)

private fun resolveFoliumModPreviewUrl(
    state: PlayerUiState,
    modId: String,
    registeredPreviewUrl: String? = null,
): String? {
    val direct = registeredPreviewUrl?.trim()?.takeIf { it.isNotEmpty() }
    if (direct != null) return direct
    val manifestPreview = state.installedVisualMods
        .firstOrNull { it.id == modId }
        ?.previewPath
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
    if (manifestPreview != null) {
        return "https://appassets.androidplatform.net/folium-mods/$modId/$manifestPreview"
    }
    return state.foliumMarketState.items
        .firstOrNull { it.id.equals(modId, ignoreCase = true) }
        ?.previewUrl
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
}

private fun resolveFoliumModSpatialMeta(
    state: PlayerUiState,
    modId: String,
    registeredMeta: FoliumPicoSpatialMeta? = null,
): FoliumPicoSpatialMeta? =
    state.installedVisualMods.firstOrNull { it.id == modId }?.foliaSpace ?: registeredMeta

@Composable
private fun FoliumModPreviewCardThumb(
    previewUrl: String?,
    modLabel: String,
    modId: String,
    cornerRadius: Dp = 10.dp,
    badgeText: String = "社区",
    isPicoOptimized: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalFoliaChromePalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val accentHex = remember(modId) {
        val palette = longArrayOf(
            0xFF38BDF8L,
            0xFF818CF8L,
            0xFF34D399L,
            0xFFF472B6L,
            0xFFFBBF24L,
            0xFFA78BFAL,
        )
        palette[(modId.hashCode() and 0x7FFFFFFF) % palette.size]
    }
    val accent = Color(accentHex)
    val initialGlyph = remember(modLabel, modId) {
        val clean = modLabel.trim().ifBlank { modId.removePrefix("sample-") }
        clean.take(2).uppercase()
    }

    Box(modifier = modifier.clip(shape)) {
        if (!previewUrl.isNullOrBlank()) {
            SpatialCoverImage(
                url = previewUrl,
                accentColorHex = accentHex,
                contentDescription = modLabel,
                cornerRadius = cornerRadius,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val deepBg = if (chrome.isDark) Color(0xFF111827) else Color(0xFF1E293B)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.56f),
                                accent.copy(alpha = 0.28f),
                                deepBg,
                            ),
                        ),
                        shape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(0x36FFFFFF), CircleShape)
                        .border(0.7.dp, Color(0x52FFFFFF), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = initialGlyph,
                        style = PicoTheme.typography.labelMedium.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color(0xFFF8FAFC),
                        maxLines = 1,
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xA60B101C), CircleShape)
                    .padding(horizontal = 5.dp, vertical = 1.5.dp),
            ) {
                Text(
                    text = badgeText,
                    style = PicoTheme.typography.bodyTiny.copy(
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = Color(0xFFEAF3FF),
                    maxLines = 1,
                )
            }
            if (isPicoOptimized) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xDC082F49), CircleShape)
                        .border(0.55.dp, Color(0x7838BDF8), CircleShape)
                        .padding(horizontal = 4.5.dp, vertical = 1.5.dp),
                ) {
                    Text(
                        text = "PICO",
                        style = PicoTheme.typography.bodyTiny.copy(
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color(0xFF7DD3FC),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Unified Effects Panel shared verbatim across:
 * - Main Lyric Stage (`STAGE`, keeps 效果/曲库/桥接 segmented tabs)
 * - Companion Floating Lyrics (`COMPANION`, keeps Background section visibly disabled & marks `machi`/`nebbia` Stage-only)
 * - Bravais Explore Wall (`EXPLORE_WALL`, exposes themes, palettes, lyric style & background preferences)
 */
@Composable
internal fun FoliaUnifiedEffectsPanel(
    state: PlayerUiState,
    surface: EffectsPanelSurface,
    activeVisualizerMode: FoliaVisualizerMode = state.visualConfig.visualizerMode,
    onSelectVisualizer: (FoliaVisualizerMode) -> Unit = { SpatialPlayerRepository.setVisualizerMode(it) },
    onSelectModVisualizer: (String) -> Unit = { SpatialPlayerRepository.selectModVisualizer(it) },
    activeTab: Int = 0,
    onTabChange: (Int) -> Unit = {},
    isAudioFxProcessorOpen: Boolean = false,
    onOpenAudioFxProcessor: (() -> Unit)? = null,
    onClose: () -> Unit,
    libraryPaneContent: (@Composable () -> Unit)? = null,
    bridgePaneContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalFoliaChromePalette.current
    val drawerShape = RoundedCornerShape(26.dp)
    val panelWidth = if (surface == EffectsPanelSurface.COMPANION) 388.dp else 392.dp
    val heightMod = if (surface == EffectsPanelSurface.COMPANION) {
        Modifier.fillMaxHeight().heightIn(max = 420.dp)
    } else {
        Modifier.fillMaxHeight()
    }

    Column(
        modifier = modifier
            .width(panelWidth)
            .then(heightMod)
            .liquidGlassBubble(
                shape = drawerShape,
                cornerRadiusDp = 26.dp,
                denser = true,
                useHardwareMaterial = false,
            )
            .xrConsumePanelBackgroundTap()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header row elevated 2dp above dense liquid-glass surface
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .zOffset { 2.dp.toPx() },
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (surface == EffectsPanelSurface.STAGE && libraryPaneContent != null && bridgePaneContent != null) {
                PanelSegmentedControl(
                    labels = listOf("效果", "曲库", "桥接"),
                    selectedIndex = activeTab.coerceIn(0, 2),
                    onSelect = onTabChange,
                    height = 32.dp,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StyleListMenuGlyph(tint = GlassCyanInk, size = 15.dp)
                    Text(
                        text = "效果",
                        style = PicoTheme.typography.labelLarge.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = GlassInkPrimary,
                        maxLines = 1,
                    )
                }
            }

            SpatialHoverBackingBox(
                onClick = onClose,
                modifier = Modifier.size(30.dp),
            ) {
                CollapseChevronDownGlyph(tint = GlassInkSecondary, size = 15.dp)
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .zOffset { 2.dp.toPx() },
        ) {
            when {
                surface == EffectsPanelSurface.STAGE && activeTab == 1 && libraryPaneContent != null -> libraryPaneContent()
                surface == EffectsPanelSurface.STAGE && activeTab == 2 && bridgePaneContent != null -> bridgePaneContent()
                else -> UnifiedEffectsBody(
                    state = state,
                    surface = surface,
                    activeVisualizerMode = activeVisualizerMode,
                    onSelectVisualizer = onSelectVisualizer,
                    onSelectModVisualizer = onSelectModVisualizer,
                    isAudioFxProcessorOpen = isAudioFxProcessorOpen,
                    onOpenAudioFxProcessor = onOpenAudioFxProcessor,
                    onCloseDrawer = onClose,
                )
            }
        }
    }
}

@Composable
private fun UnifiedEffectsBody(
    state: PlayerUiState,
    surface: EffectsPanelSurface,
    activeVisualizerMode: FoliaVisualizerMode,
    onSelectVisualizer: (FoliaVisualizerMode) -> Unit,
    onSelectModVisualizer: (String) -> Unit,
    isAudioFxProcessorOpen: Boolean,
    onOpenAudioFxProcessor: (() -> Unit)?,
    onCloseDrawer: () -> Unit,
) {
    val isCompanion = surface == EffectsPanelSurface.COMPANION
    var activeBottomTab by remember { mutableStateOf(EffectsBottomTab.CONTROL) }
    var expandedPicker by remember { mutableStateOf(ExpandedEffectsPicker.NONE) }
    var detailSubPage by remember { mutableStateOf<EffectsDetailSubPage?>(null) }

    LaunchedEffect(Unit) {
        LaunchModeBus.commands.collect { cmd ->
            when (cmd) {
                "effects_tab_control" -> {
                    activeBottomTab = EffectsBottomTab.CONTROL
                    expandedPicker = ExpandedEffectsPicker.NONE
                    detailSubPage = null
                }
                "effects_picker_scene" -> {
                    activeBottomTab = EffectsBottomTab.CONTROL
                    detailSubPage = null
                    expandedPicker = if (isCompanion) ExpandedEffectsPicker.NONE else ExpandedEffectsPicker.SCENE
                }
                "effects_picker_viz" -> {
                    activeBottomTab = EffectsBottomTab.CONTROL
                    detailSubPage = null
                    expandedPicker = ExpandedEffectsPicker.VISUALIZER
                }
                "effects_picker_bg" -> {
                    activeBottomTab = EffectsBottomTab.CONTROL
                    detailSubPage = null
                    expandedPicker = if (isCompanion) ExpandedEffectsPicker.NONE else ExpandedEffectsPicker.BACKGROUND
                }
                "effects_detail_scene" -> {
                    activeBottomTab = EffectsBottomTab.CONTROL
                    expandedPicker = ExpandedEffectsPicker.NONE
                    detailSubPage = EffectsDetailSubPage.SCENE_MORE
                }
                "effects_detail_viz" -> {
                    activeBottomTab = EffectsBottomTab.CONTROL
                    expandedPicker = ExpandedEffectsPicker.NONE
                    detailSubPage = EffectsDetailSubPage.VISUALIZER_MORE
                }
                "effects_detail_bg" -> {
                    activeBottomTab = EffectsBottomTab.CONTROL
                    expandedPicker = ExpandedEffectsPicker.NONE
                    detailSubPage = EffectsDetailSubPage.BACKGROUND_MORE
                }
                "effects_detail_theme" -> {
                    activeBottomTab = EffectsBottomTab.CONTROL
                    expandedPicker = ExpandedEffectsPicker.NONE
                    detailSubPage = EffectsDetailSubPage.THEME_DETAIL
                }
                "effects_tab_lyrics" -> {
                    activeBottomTab = EffectsBottomTab.LYRICS
                    expandedPicker = ExpandedEffectsPicker.NONE
                    detailSubPage = null
                }
                "effects_tab_audio" -> {
                    activeBottomTab = EffectsBottomTab.AUDIO
                    expandedPicker = ExpandedEffectsPicker.NONE
                    detailSubPage = null
                }
                "effects_tab_quality" -> {
                    activeBottomTab = EffectsBottomTab.QUALITY
                    expandedPicker = ExpandedEffectsPicker.NONE
                    detailSubPage = null
                }
                "effects_tab_notes" -> {
                    activeBottomTab = EffectsBottomTab.NOTES
                    expandedPicker = ExpandedEffectsPicker.NONE
                    detailSubPage = null
                }
            }
        }
    }

    val openAiSettings: () -> Unit = {
        onCloseDrawer()
        if (isCompanion) {
            SpatialPlayerRepository.setSurfaceMode(StudioSurfaceMode.SPATIAL_EXPLORE_WALL)
            LaunchModeBus.restoreMainThen("settings_tab_ai")
        } else {
            LaunchModeBus.dispatch("settings_tab_ai")
        }
    }

    val openSourceSettings: () -> Unit = {
        onCloseDrawer()
        if (isCompanion) {
            SpatialPlayerRepository.setSurfaceMode(StudioSurfaceMode.SPATIAL_EXPLORE_WALL)
            LaunchModeBus.restoreMainThen("settings_tab_0")
        } else {
            LaunchModeBus.dispatch("settings_tab_0")
        }
    }

    val openSelfHostedSettings: () -> Unit = {
        onCloseDrawer()
        if (isCompanion) {
            SpatialPlayerRepository.setSurfaceMode(StudioSurfaceMode.SPATIAL_EXPLORE_WALL)
            LaunchModeBus.restoreMainThen("settings_tab_3")
        } else {
            LaunchModeBus.dispatch("settings_tab_3")
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            AnimatedContent(
                targetState = Pair(activeBottomTab, detailSubPage),
                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(110)) },
                label = "effectsPanelContent",
            ) { (tab, subPage) ->
                when {
                    subPage != null -> EffectsDetailSubPageView(
                        subPage = subPage,
                        state = state,
                        activeVisualizerMode = activeVisualizerMode,
                        isCompanion = isCompanion,
                        onBack = { detailSubPage = null },
                        onOpenAiSettings = openAiSettings,
                    )
                    tab == EffectsBottomTab.CONTROL -> EffectsControlOverviewTab(
                        state = state,
                        activeVisualizerMode = activeVisualizerMode,
                        isCompanion = isCompanion,
                        expandedPicker = expandedPicker,
                        onTogglePicker = { target ->
                            expandedPicker = if (expandedPicker == target) ExpandedEffectsPicker.NONE else target
                        },
                        onSelectVisualizer = onSelectVisualizer,
                        onSelectModVisualizer = onSelectModVisualizer,
                        onOpenDetailSubPage = { page ->
                            expandedPicker = ExpandedEffectsPicker.NONE
                            detailSubPage = page
                        },
                        onJumpToAudioTab = {
                            expandedPicker = ExpandedEffectsPicker.NONE
                            detailSubPage = null
                            activeBottomTab = EffectsBottomTab.AUDIO
                        },
                        isAudioFxProcessorOpen = isAudioFxProcessorOpen,
                        onOpenAudioFxProcessor = onOpenAudioFxProcessor,
                        onOpenAiSettings = openAiSettings,
                    )
                    tab == EffectsBottomTab.LYRICS -> EffectsLyricsTab(
                        state = state,
                        isCompanion = isCompanion,
                        onCloseDrawer = onCloseDrawer,
                    )
                    tab == EffectsBottomTab.AUDIO -> EffectsAudioTab(
                        state = state,
                        onOpenAudioFxProcessor = onOpenAudioFxProcessor,
                    )
                    tab == EffectsBottomTab.QUALITY -> EffectsQualityTab(
                        state = state,
                        onOpenAudioFxProcessor = onOpenAudioFxProcessor,
                        onOpenSourceSettings = openSourceSettings,
                        onOpenSelfHostedSettings = openSelfHostedSettings,
                    )
                    else -> EffectsNotesTab(
                        state = state,
                        isCompanion = isCompanion,
                        onCloseDrawer = onCloseDrawer,
                    )
                }
            }
        }

        // Desktop-Folia-inspired pinned bottom tab bar: keeps overview compact & zero-scroll!
        PanelSegmentedControl(
            labels = EffectsBottomTab.entries.map { it.label },
            selectedIndex = EffectsBottomTab.entries.indexOf(activeBottomTab).coerceAtLeast(0),
            onSelect = { idx ->
                val next = EffectsBottomTab.entries[idx]
                activeBottomTab = next
                expandedPicker = ExpandedEffectsPicker.NONE
                detailSubPage = null
            },
            height = 32.dp,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun EffectsControlOverviewTab(
    state: PlayerUiState,
    activeVisualizerMode: FoliaVisualizerMode,
    isCompanion: Boolean,
    expandedPicker: ExpandedEffectsPicker,
    onTogglePicker: (ExpandedEffectsPicker) -> Unit,
    onSelectVisualizer: (FoliaVisualizerMode) -> Unit,
    onSelectModVisualizer: (String) -> Unit,
    onOpenDetailSubPage: (EffectsDetailSubPage) -> Unit,
    onJumpToAudioTab: () -> Unit,
    isAudioFxProcessorOpen: Boolean,
    onOpenAudioFxProcessor: (() -> Unit)?,
    onOpenAiSettings: () -> Unit,
) {
    val chrome = LocalFoliaChromePalette.current
    val cfg = state.visualConfig
    val activeModVizId = if (state.visualModsEnabled) state.activeModVisualizerId else null
    val activeModViz = state.foliumRegistry.visualizers.firstOrNull { it.fullId == activeModVizId }
    val activeModBgId = if (state.visualModsEnabled) state.activeModBackgroundId else null
    val activeModBg = state.foliumRegistry.backgrounds.firstOrNull { it.fullId == activeModBgId }

    val installedModVisualizers = if (state.visualModsEnabled) state.foliumRegistry.visualizers else emptyList()
    val installedModBackgrounds = if (state.visualModsEnabled) state.foliumRegistry.backgrounds else emptyList()

    fun stepVisualizerAcrossBuiltInAndMods(delta: Int) {
        val allowedBuiltIns = if (isCompanion) {
            FoliaVisualizerMode.entries.filter { it.supportsCompanionWindow }
        } else {
            FoliaVisualizerMode.entries
        }
        val allowedMods = if (isCompanion) {
            installedModVisualizers.filter { modViz ->
                FoliumSpatialCapabilityResolver.supportsCompanion(
                    registeredHostBackground = modViz.hostBackground,
                    meta = resolveFoliumModSpatialMeta(state, modViz.modId, modViz.foliaSpace),
                    override = state.foliumModSurfaceOverrides[modViz.modId] ?: FoliumModSurfaceOverride.AUTO,
                )
            }
        } else {
            installedModVisualizers
        }
        val total = allowedBuiltIns.size + allowedMods.size
        if (total <= 0) return
        val curIdx = if (activeModViz != null) {
            val mIdx = allowedMods.indexOfFirst { it.fullId == activeModViz.fullId }
            if (mIdx >= 0) allowedBuiltIns.size + mIdx else 0
        } else {
            allowedBuiltIns.indexOf(activeVisualizerMode).coerceAtLeast(0)
        }
        val nextIdx = Math.floorMod(curIdx + delta, total)
        if (nextIdx < allowedBuiltIns.size) {
            onSelectVisualizer(allowedBuiltIns[nextIdx])
        } else {
            onSelectModVisualizer(allowedMods[nextIdx - allowedBuiltIns.size].fullId)
        }
    }

    fun stepBackgroundAcrossBuiltInAndMods(delta: Int) {
        if (isCompanion) return
        val builtIns = FoliaBackgroundMode.entries
        val total = builtIns.size + installedModBackgrounds.size
        if (total <= 0) return
        val curIdx = if (activeModBg != null) {
            val mIdx = installedModBackgrounds.indexOfFirst { it.fullId == activeModBg.fullId }
            if (mIdx >= 0) builtIns.size + mIdx else 0
        } else {
            builtIns.indexOf(cfg.backgroundMode).coerceAtLeast(0)
        }
        val nextIdx = Math.floorMod(curIdx + delta, total)
        if (nextIdx < builtIns.size) {
            SpatialPlayerRepository.setBackgroundMode(builtIns[nextIdx])
        } else {
            SpatialPlayerRepository.selectModBackground(installedModBackgrounds[nextIdx - builtIns.size].fullId)
        }
    }

    val hasActiveModBg = state.visualModsEnabled && !state.activeModBackgroundId.isNullOrBlank()
    val splitSupported = !hasActiveModBg && if (activeModViz != null) {
        FoliumSpatialCapabilityResolver.allowsHostBackground(
            registeredHostBackground = activeModViz.hostBackground,
            meta = resolveFoliumModSpatialMeta(state, activeModViz.modId, activeModViz.foliaSpace),
            override = state.foliumModSurfaceOverrides[activeModViz.modId] ?: FoliumModSurfaceOverride.AUTO,
        )
    } else {
        activeVisualizerMode.supportsSpatialLayerSplit
    }
    val depthInt = cfg.zDepthDp.coerceIn(MIN_STAGE_Z_DEPTH_DP, MAX_STAGE_Z_DEPTH_DP).roundToInt()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        // 0) Compact single-line Volume bar (matching Desktop Fig 1 top volume slider)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .spatialHoverEffect()
                    .clickable { SpatialPlayerRepository.toggleMute() },
                contentAlignment = Alignment.Center,
            ) {
                VolumeSpeakerGlyph(
                    muted = state.isMuted,
                    level = state.appVolume,
                    tint = if (state.isMuted) GlassInkSecondary else GlassInkPrimary,
                    size = 15.dp,
                )
            }
            Slider(
                value = if (state.isMuted) 0f else state.appVolume.coerceIn(0f, 1f),
                onValueChange = { next ->
                    if (state.isMuted && next > 0.01f) {
                        SpatialPlayerRepository.toggleMute()
                    }
                    SpatialPlayerRepository.setAppVolume(next)
                },
                valueRange = 0f..1f,
                colors = foliaSliderColors(),
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${if (state.isMuted) 0 else (state.appVolume * 100).roundToInt()}%",
                style = PicoTheme.typography.bodyTiny.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                ).merge(FoliaTabularNumeralStyle),
                color = GlassInkSecondary,
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = Modifier.width(34.dp),
            )
        }

        // 1) Compact 3-Card Quick Strip (Desktop Fig 1 top quick tiles: 播放顺序 | 每首随机 | 音频效果器 ›)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            EffectsQuickActionTile(
                label = state.playbackOrderMode.displayName,
                active = false,
                onClick = { SpatialPlayerRepository.cyclePlaybackOrderMode() },
                icon = { tint ->
                    PlaybackOrderGlyph(mode = state.playbackOrderMode, tint = tint, size = 16.dp)
                },
                modifier = Modifier.weight(1f),
            )
            EffectsQuickActionTile(
                label = "每首随机",
                active = cfg.randomVisualizerPerSong,
                onClick = { SpatialPlayerRepository.setRandomVisualizerPerSong(!cfg.randomVisualizerPerSong) },
                icon = { tint ->
                    RandomDiceGlyph(tint = tint, size = 16.dp)
                },
                modifier = Modifier.weight(1f),
            )
            EffectsQuickActionTile(
                label = if (state.audioEqState.enabled) "音频 · ${state.audioEqState.preset.displayName}" else "音频效果器",
                active = isAudioFxProcessorOpen || state.audioEqState.enabled,
                trailingChevron = true,
                onClick = {
                    if (onOpenAudioFxProcessor != null) {
                        onOpenAudioFxProcessor()
                    } else {
                        onJumpToAudioTab()
                    }
                },
                icon = { tint ->
                    AudioSlidersGlyph(tint = tint, size = 16.dp)
                },
                modifier = Modifier.weight(1f),
            )
        }

        PanelInsetDivider()

        // 1.5) Compact Collapsible 场景 Row (Desktop Fig 1 top selector: 场景 — 经典/心跳/黑胶/折纸/3D 音乐球!)
        Column(
            modifier = Modifier.alpha(if (isCompanion) 0.45f else 1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val scenePickerOpen = !isCompanion && expandedPicker == ExpandedEffectsPicker.SCENE
            val activeScene = cfg.stageSceneMode
            EffectsCompactSelectorRow(
                categoryLabel = "场景",
                activeLabel = if (isCompanion) "仅主舞台" else activeScene.displayName,
                expanded = scenePickerOpen,
                enabled = !isCompanion,
                onStepPrev = {
                    SpatialPlayerRepository.setStageSceneMode(stepStageSceneMode(activeScene, -1))
                },
                onStepNext = {
                    SpatialPlayerRepository.setStageSceneMode(stepStageSceneMode(activeScene, +1))
                },
                onToggleExpand = {
                    if (!isCompanion) onTogglePicker(ExpandedEffectsPicker.SCENE)
                },
                thumbnail = {
                    StageScenePreviewThumb(
                        mode = activeScene,
                        cornerRadius = 9.dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                },
            )

            if (!isCompanion) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PanelTonalPill(
                        label = "节拍搏动",
                        selected = cfg.sceneBeatReactive,
                        onClick = { SpatialPlayerRepository.setSceneBeatReactive(!cfg.sceneBeatReactive) },
                        height = 26.dp,
                    )
                    PanelTonalPill(
                        label = "轮廓流光",
                        selected = cfg.sceneBorderGlow,
                        onClick = { SpatialPlayerRepository.setSceneBorderGlow(!cfg.sceneBorderGlow) },
                        height = 26.dp,
                    )
                    EffectsStyleMoreSettingsIconButton(
                        tooltip = "场景详细设置",
                        onClick = { onOpenDetailSubPage(EffectsDetailSubPage.SCENE_MORE) },
                        height = 26.dp,
                    )
                }
            }

            AnimatedVisibility(
                visible = scenePickerOpen,
                enter = expandVertically(tween(180)) + fadeIn(tween(140)),
                exit = shrinkVertically(tween(140)) + fadeOut(tween(100)),
            ) {
                EffectsSecondaryPickerContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        FoliaStageSceneMode.entries.chunked(3).forEach { rowScenes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                rowScenes.forEach { scene ->
                                    val selected = activeScene == scene
                                    val tileShape = RoundedCornerShape(12.dp)
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(tileShape)
                                            .background(
                                                if (selected) chrome.cyanFill.copy(alpha = if (chrome.isDark) 0.56f else 0.78f)
                                                else chrome.cardFill,
                                                tileShape,
                                            )
                                            .border(
                                                width = if (selected) 1.4.dp else 0.6.dp,
                                                color = if (selected) GlassCyanDot else chrome.cardBorder,
                                                shape = tileShape,
                                            )
                                            .spatialHoverEffect()
                                            .clickable { SpatialPlayerRepository.setStageSceneMode(scene) }
                                            .padding(4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(16f / 9f),
                                        ) {
                                            StageScenePreviewThumb(
                                                mode = scene,
                                                cornerRadius = 8.dp,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                        Text(
                                            text = scene.displayName,
                                            style = PicoTheme.typography.labelSmall.copy(
                                                fontSize = 11.5.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            ),
                                            color = if (selected) GlassCyanInk else GlassInkPrimary,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                                repeat(3 - rowScenes.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }

        // 2) Compact Collapsible 歌词样式 Row (< | thumb + label ⌄ | 律动 | >) + right-aligned quick chips + Fig 2 secondary dropdown
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val vizPickerOpen = expandedPicker == ExpandedEffectsPicker.VISUALIZER
            EffectsCompactSelectorRow(
                categoryLabel = "歌词样式",
                activeLabel = activeModViz?.label ?: activeVisualizerMode.displayName,
                expanded = vizPickerOpen,
                enabled = true,
                onStepPrev = { stepVisualizerAcrossBuiltInAndMods(-1) },
                onStepNext = { stepVisualizerAcrossBuiltInAndMods(+1) },
                onToggleExpand = { onTogglePicker(ExpandedEffectsPicker.VISUALIZER) },
                thumbnail = {
                    if (activeModViz != null) {
                        val activeModMeta = resolveFoliumModSpatialMeta(state, activeModViz.modId, activeModViz.foliaSpace)
                        FoliumModPreviewCardThumb(
                            previewUrl = resolveFoliumModPreviewUrl(state, activeModViz.modId, activeModViz.previewUrl),
                            modLabel = activeModViz.label,
                            modId = activeModViz.modId,
                            cornerRadius = 7.dp,
                            badgeText = "社区",
                            isPicoOptimized = activeModMeta?.picoOptimized == true,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        StylePreviewThumbnail(
                            assetKey = visualizerPreviewAssetKey(activeVisualizerMode),
                            contentDescription = activeVisualizerMode.displayName,
                            cornerRadius = 9.dp,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                },
                inlineRightBadge = {
                    PanelTonalPill(
                        label = cfg.animationIntensity.displayName,
                        selected = cfg.animationIntensity != LyricAnimationIntensity.NORMAL,
                        onClick = {
                            SpatialPlayerRepository.setAnimationIntensity(
                                cycleAnimationIntensity(cfg.animationIntensity),
                            )
                        },
                        height = 28.dp,
                    )
                },
            )

            // Right-aligned high-frequency per-style chips + far-right detail settings icon directly below 歌词样式
            if (activeModViz == null) {
                EffectsInlineVisualizerQuickChips(
                    state = state,
                    activeMode = activeVisualizerMode,
                    isCompanion = isCompanion,
                    onOpenMoreSettings = { onOpenDetailSubPage(EffectsDetailSubPage.VISUALIZER_MORE) },
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val perfMode = state.foliumModPerformanceMode
                    PanelTonalPill(
                        label = if (perfMode.isOptimized) "模组优化 · ${perfMode.shortLabel}" else "模组原画 · 2.0×",
                        selected = perfMode.isOptimized,
                        onClick = { SpatialPlayerRepository.setFoliumModPerformanceMode(perfMode.cycleQuick()) },
                        height = 26.dp,
                    )
                    EffectsStyleMoreSettingsIconButton(
                        tooltip = "样式详细设置",
                        onClick = { onOpenDetailSubPage(EffectsDetailSubPage.VISUALIZER_MORE) },
                        height = 26.dp,
                    )
                }
            }

            // Expandable 3-column thumbnail Secondary Menu
            AnimatedVisibility(
                visible = vizPickerOpen,
                enter = expandVertically(tween(190)) + fadeIn(tween(150)),
                exit = shrinkVertically(tween(150)) + fadeOut(tween(110)),
            ) {
                EffectsSecondaryPickerContainer {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 224.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        FoliaVisualizerMode.entries.chunked(3).forEach { rowModes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                rowModes.forEach { mode ->
                                    val isCompDisabled = isCompanion && !mode.supportsCompanionWindow
                                    val selected = !isCompDisabled && activeModViz == null && activeVisualizerMode == mode
                                    val tileShape = RoundedCornerShape(12.dp)
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .alpha(if (isCompDisabled) 0.36f else 1f)
                                            .clip(tileShape)
                                            .background(
                                                if (selected) chrome.cyanFill.copy(alpha = if (chrome.isDark) 0.56f else 0.78f)
                                                else chrome.cardFill,
                                                tileShape,
                                            )
                                            .border(
                                                width = if (selected) 1.4.dp else 0.6.dp,
                                                color = if (selected) GlassCyanDot else chrome.cardBorder,
                                                shape = tileShape,
                                            )
                                            .then(
                                                if (!isCompDisabled) {
                                                    Modifier
                                                        .spatialHoverEffect()
                                                        .clickable { onSelectVisualizer(mode) }
                                                } else {
                                                    Modifier
                                                },
                                            )
                                            .padding(4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(16f / 9f),
                                        ) {
                                            StylePreviewThumbnail(
                                                assetKey = visualizerPreviewAssetKey(mode),
                                                contentDescription = mode.displayName,
                                                cornerRadius = 8.dp,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                            if (isCompDisabled) {
                                                EffectsMiniCornerTag("仅主舞台", Modifier.align(Alignment.TopEnd))
                                            } else if (mode.supportsSpatialLayerSplit &&
                                                (!isCompanion || mode == FoliaVisualizerMode.PENDOLO || mode == FoliaVisualizerMode.CLADDAGH)
                                            ) {
                                                EffectsMiniCornerTag("立体", Modifier.align(Alignment.TopEnd))
                                            }
                                        }
                                        Text(
                                            text = mode.displayName,
                                            style = PicoTheme.typography.labelSmall.copy(
                                                fontSize = 11.5.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            ),
                                            color = if (selected) GlassCyanInk else GlassInkPrimary,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 1.dp),
                                        )
                                    }
                                }
                                repeat(3 - rowModes.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }

                        if (installedModVisualizers.isNotEmpty()) {
                            PanelSectionEyebrow(text = "模组词效 (Folium)")
                            installedModVisualizers.chunked(3).forEach { rowViz ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    rowViz.forEach { modViz ->
                                        val selected = activeModVizId == modViz.fullId
                                        val modMeta = resolveFoliumModSpatialMeta(state, modViz.modId, modViz.foliaSpace)
                                        val modOverride = state.foliumModSurfaceOverrides[modViz.modId] ?: FoliumModSurfaceOverride.AUTO
                                        val disabledInCompanion = isCompanion && !FoliumSpatialCapabilityResolver.supportsCompanion(
                                            registeredHostBackground = modViz.hostBackground,
                                            meta = modMeta,
                                            override = modOverride,
                                        )
                                        val tileShape = RoundedCornerShape(12.dp)
                                        val resolvedPreviewUrl = resolveFoliumModPreviewUrl(
                                            state = state,
                                            modId = modViz.modId,
                                            registeredPreviewUrl = modViz.previewUrl,
                                        )
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .alpha(if (disabledInCompanion) 0.42f else 1f)
                                                .clip(tileShape)
                                                .background(
                                                    if (selected) chrome.cyanFill.copy(alpha = if (chrome.isDark) 0.56f else 0.78f)
                                                    else chrome.cardFill,
                                                    tileShape,
                                                )
                                                .border(
                                                    width = if (selected) 1.4.dp else 0.6.dp,
                                                    color = if (selected) GlassCyanDot else chrome.cardBorder,
                                                    shape = tileShape,
                                                )
                                                .then(
                                                    if (disabledInCompanion) {
                                                        Modifier
                                                    } else {
                                                        Modifier
                                                            .spatialHoverEffect()
                                                            .clickable { onSelectModVisualizer(modViz.fullId) }
                                                    },
                                                )
                                                .padding(4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            FoliumModPreviewCardThumb(
                                                previewUrl = resolvedPreviewUrl,
                                                modLabel = modViz.label,
                                                modId = modViz.modId,
                                                cornerRadius = 8.dp,
                                                isPicoOptimized = modMeta?.picoOptimized == true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(16f / 9f),
                                            )
                                            Text(
                                                text = if (disabledInCompanion) "${modViz.label} · 仅主舞台" else modViz.label,
                                                style = PicoTheme.typography.labelSmall.copy(
                                                    fontSize = 11.5.sp,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                ),
                                                color = if (selected) GlassCyanInk else GlassInkPrimary,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                    }
                                    repeat(3 - rowViz.size) { Spacer(modifier = Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3) Compact Collapsible 背景类型 Row (< | thumb + label ⌄ | >) + right-aligned quick chips + secondary dropdown
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.alpha(if (isCompanion) 0.45f else 1f),
        ) {
            val bgPickerOpen = !isCompanion && expandedPicker == ExpandedEffectsPicker.BACKGROUND
            val usesFluidBg = activeVisualizerMode.usesNativeFluidBackdrop(cfg.nebbiaScene)
            val activeBgLabel = when {
                isCompanion -> "悬浮透明"
                activeModBg != null -> activeModBg.label
                !usesFluidBg && activeModViz == null -> "${cfg.backgroundMode.displayName} · 独享"
                else -> cfg.backgroundMode.displayName
            }
            EffectsCompactSelectorRow(
                categoryLabel = "背景类型",
                activeLabel = activeBgLabel,
                expanded = bgPickerOpen,
                enabled = !isCompanion,
                onStepPrev = { stepBackgroundAcrossBuiltInAndMods(-1) },
                onStepNext = { stepBackgroundAcrossBuiltInAndMods(+1) },
                onToggleExpand = {
                    if (!isCompanion) onTogglePicker(ExpandedEffectsPicker.BACKGROUND)
                },
                thumbnail = {
                    if (!isCompanion && activeModBg != null) {
                        val activeBgMeta = resolveFoliumModSpatialMeta(state, activeModBg.modId)
                        FoliumModPreviewCardThumb(
                            previewUrl = resolveFoliumModPreviewUrl(state, activeModBg.modId),
                            modLabel = activeModBg.label,
                            modId = activeModBg.modId,
                            cornerRadius = 7.dp,
                            badgeText = "社区",
                            isPicoOptimized = activeBgMeta?.picoOptimized == true,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        StylePreviewThumbnail(
                            assetKey = backgroundPreviewAssetKey(cfg.backgroundMode),
                            contentDescription = cfg.backgroundMode.displayName,
                            cornerRadius = 9.dp,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                },
            )

            // Right-aligned high-frequency background chips + far-right detail settings icon directly below 背景类型
            if (!isCompanion && activeModBg != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val perfMode = state.foliumModPerformanceMode
                    PanelTonalPill(
                        label = if (perfMode.isOptimized) "模组优化 · ${perfMode.shortLabel}" else "模组原画 · 2.0×",
                        selected = perfMode.isOptimized,
                        onClick = { SpatialPlayerRepository.setFoliumModPerformanceMode(perfMode.cycleQuick()) },
                        height = 26.dp,
                    )
                    EffectsStyleMoreSettingsIconButton(
                        tooltip = "背景详细设置",
                        onClick = { onOpenDetailSubPage(EffectsDetailSubPage.BACKGROUND_MORE) },
                        height = 26.dp,
                    )
                }
            } else if (!isCompanion && activeModBg == null) {
                val supportsReadabilityOverlay =
                    cfg.backgroundMode == FoliaBackgroundMode.LATENT ||
                        cfg.backgroundMode == FoliaBackgroundMode.NOMAND
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    when (cfg.backgroundMode) {
                        FoliaBackgroundMode.LATENT -> {
                            PanelTonalPill(
                                label = cfg.latentDisplayMode.displayName,
                                selected = true,
                                onClick = {
                                    SpatialPlayerRepository.setLatentDisplayMode(
                                        cycleLatentDisplayMode(cfg.latentDisplayMode),
                                    )
                                },
                                height = 26.dp,
                            )
                        }
                        FoliaBackgroundMode.NOMAND -> {
                            PanelTonalPill(
                                label = cfg.nomandEffectMode.displayName,
                                selected = true,
                                onClick = {
                                    SpatialPlayerRepository.setNomandEffectMode(
                                        cycleNomandEffectMode(cfg.nomandEffectMode),
                                    )
                                },
                                height = 26.dp,
                            )
                            PanelTonalPill(
                                label = "封面原色",
                                selected = cfg.nomandOriginalColors,
                                onClick = { SpatialPlayerRepository.setNomandOriginalColors(!cfg.nomandOriginalColors) },
                                height = 26.dp,
                            )
                        }
                        FoliaBackgroundMode.SORA -> {
                            PanelTonalPill(
                                label = "纯静",
                                selected = cfg.soraBlank,
                                onClick = { SpatialPlayerRepository.setSoraBlank(!cfg.soraBlank) },
                                height = 26.dp,
                            )
                        }
                        else -> Unit
                    }
                    PanelTonalPill(
                        label = "封面取色",
                        selected = cfg.useCoverThemeColors,
                        onClick = { SpatialPlayerRepository.setUseCoverThemeColors(!cfg.useCoverThemeColors) },
                        height = 26.dp,
                    )
                    if (supportsReadabilityOverlay) {
                        val active = cfg.backgroundOverlayEnabled
                        val btnShape = RoundedCornerShape(9.dp)
                        SpatialDwellTooltipAnchor(
                            label = "可读性叠色",
                            topOffsetDp = (-34).dp,
                        ) { triggerMod ->
                            Box(
                                modifier = Modifier
                                    .size(width = 30.dp, height = 26.dp)
                                    .clip(btnShape)
                                    .background(if (active) chrome.cyanFill else chrome.chipFill, btnShape)
                                    .border(
                                        width = if (active) 0.9.dp else 0.6.dp,
                                        color = if (active) chrome.cyanBorder else chrome.chipBorder,
                                        shape = btnShape,
                                    )
                                    .then(triggerMod)
                                    .spatialHoverEffect()
                                    .clickable {
                                        SpatialPlayerRepository.setBackgroundOverlayEnabled(!cfg.backgroundOverlayEnabled)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                ReadabilityOverlayLayersGlyph(
                                    tint = if (active) GlassCyanInk else GlassInkSecondary,
                                    size = 13.5.dp,
                                )
                            }
                        }
                    }
                    EffectsStyleMoreSettingsIconButton(
                        tooltip = "背景详细设置",
                        onClick = { onOpenDetailSubPage(EffectsDetailSubPage.BACKGROUND_MORE) },
                        height = 26.dp,
                    )
                }
            }

            // Expandable 3-column Background Secondary Menu
            AnimatedVisibility(
                visible = bgPickerOpen,
                enter = expandVertically(tween(180)) + fadeIn(tween(140)),
                exit = shrinkVertically(tween(140)) + fadeOut(tween(100)),
            ) {
                EffectsSecondaryPickerContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        FoliaBackgroundMode.entries.chunked(3).forEach { rowBgs ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                rowBgs.forEach { bg ->
                                    val selected = activeModBg == null && cfg.backgroundMode == bg
                                    val bgShape = RoundedCornerShape(12.dp)
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(bgShape)
                                            .background(
                                                if (selected) chrome.cyanFill.copy(alpha = if (chrome.isDark) 0.56f else 0.78f)
                                                else chrome.cardFill,
                                                bgShape,
                                            )
                                            .border(
                                                width = if (selected) 1.4.dp else 0.6.dp,
                                                color = if (selected) GlassCyanDot else chrome.cardBorder,
                                                shape = bgShape,
                                            )
                                            .spatialHoverEffect()
                                            .clickable { SpatialPlayerRepository.setBackgroundMode(bg) }
                                            .padding(4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        StylePreviewThumbnail(
                                            assetKey = backgroundPreviewAssetKey(bg),
                                            contentDescription = bg.displayName,
                                            cornerRadius = 8.dp,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(16f / 9f),
                                        )
                                        Text(
                                            text = bg.displayName,
                                            style = PicoTheme.typography.labelSmall.copy(
                                                fontSize = 11.5.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            ),
                                            color = if (selected) GlassCyanInk else GlassInkPrimary,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                repeat(3 - rowBgs.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }

                        if (installedModBackgrounds.isNotEmpty()) {
                            PanelSectionEyebrow(text = "模组背景 (Folium)")
                            installedModBackgrounds.chunked(3).forEach { rowModBgs ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    rowModBgs.forEach { modBg ->
                                        val selected = activeModBgId == modBg.fullId
                                        val bgShape = RoundedCornerShape(12.dp)
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(bgShape)
                                                .background(
                                                    if (selected) chrome.cyanFill.copy(alpha = if (chrome.isDark) 0.56f else 0.78f)
                                                    else chrome.cardFill,
                                                    bgShape,
                                                )
                                                .border(
                                                    width = if (selected) 1.4.dp else 0.6.dp,
                                                    color = if (selected) GlassCyanDot else chrome.cardBorder,
                                                    shape = bgShape,
                                                )
                                                .spatialHoverEffect()
                                                .clickable { SpatialPlayerRepository.selectModBackground(modBg.fullId) }
                                                .padding(4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            val modBgMeta = resolveFoliumModSpatialMeta(state, modBg.modId)
                                            FoliumModPreviewCardThumb(
                                                previewUrl = resolveFoliumModPreviewUrl(state, modBg.modId),
                                                modLabel = modBg.label,
                                                modId = modBg.modId,
                                                cornerRadius = 8.dp,
                                                isPicoOptimized = modBgMeta?.picoOptimized == true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(16f / 9f),
                                            )
                                            Text(
                                                text = modBg.label,
                                                style = PicoTheme.typography.labelSmall.copy(
                                                    fontSize = 11.5.sp,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                ),
                                                color = if (selected) GlassCyanInk else GlassInkPrimary,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                    }
                                    repeat(3 - rowModBgs.size) { Spacer(modifier = Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4) Single Compact 空间立体分层 Toggle Row (Desktop Fig 1 single-toggle cadence!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 1.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "空间立体分层",
                    style = PicoTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = GlassInkPrimary,
                )
                val badgeText = when {
                    isCompanion -> "悬浮支持时计与回环"
                    !splitSupported -> "全屏一体"
                    activeVisualizerMode == FoliaVisualizerMode.PENDOLO && cfg.pendoloHubView -> "俯视透视"
                    cfg.spatialLayeredStage -> "+${depthInt}dp"
                    else -> "平面"
                }
                Text(
                    text = badgeText,
                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp)
                        .merge(FoliaTabularNumeralStyle),
                    color = if (!isCompanion && splitSupported && cfg.spatialLayeredStage) GlassCyanInk else GlassInkSecondary,
                )
            }
            if (!isCompanion && splitSupported) {
                Switch(
                    checked = cfg.spatialLayeredStage,
                    onCheckedChange = { SpatialPlayerRepository.setSpatialLayeredStage(it) },
                )
            }
        }

        PanelInsetDivider()

        // 5) Compact Theme & AI Theme Section (Desktop Fig 1 bottom third!)
        val aiTheme = state.activeSongAiTheme
        val activeAiVariant = aiTheme?.let { if (chrome.isDark) it.dark else it.light }
        val isAiBusy = state.aiThemeStatus == AiThemeGenerationStatus.GENERATING ||
            state.aiThemeStatus == AiThemeGenerationStatus.TESTING_CONNECTION
        val themeSegIdx = resolveEffectsThemeSegment(
            useCoverThemeColors = cfg.useCoverThemeColors,
            aiThemeActive = state.aiThemeActiveForCurrentTrack,
            hasAiTheme = activeAiVariant != null,
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PanelSegmentedControl(
                    labels = listOf("封面", "AI主题", "预设"),
                    selectedIndex = themeSegIdx,
                    onSelect = { idx ->
                        when (idx) {
                            0 -> {
                                if (state.aiThemeActiveForCurrentTrack) {
                                    SpatialPlayerRepository.setAiThemeActiveForCurrentTrack(false)
                                }
                                SpatialPlayerRepository.setUseCoverThemeColors(true)
                            }
                            1 -> {
                                if (activeAiVariant != null) {
                                    SpatialPlayerRepository.setAiThemeActiveForCurrentTrack(true)
                                } else if (!isAiBusy) {
                                    if (state.aiThemeSettings.apiKey.isBlank()) {
                                        onOpenDetailSubPage(EffectsDetailSubPage.THEME_DETAIL)
                                    } else {
                                        SpatialPlayerRepository.generateAiThemeForCurrentTrack()
                                    }
                                }
                            }
                            2 -> {
                                if (state.aiThemeActiveForCurrentTrack) {
                                    SpatialPlayerRepository.setAiThemeActiveForCurrentTrack(false)
                                }
                                SpatialPlayerRepository.setUseCoverThemeColors(false)
                            }
                        }
                    },
                    height = 31.dp,
                    modifier = Modifier.weight(1f),
                )

                val palBtnShape = RoundedCornerShape(10.dp)
                Box(
                    modifier = Modifier
                        .size(31.dp)
                        .clip(palBtnShape)
                        .background(chrome.cardFill, palBtnShape)
                        .border(0.6.dp, chrome.cardBorder, palBtnShape)
                        .spatialHoverEffect()
                        .clickable { onOpenDetailSubPage(EffectsDetailSubPage.THEME_DETAIL) },
                    contentAlignment = Alignment.Center,
                ) {
                    PaletteSwatchGlyph(tint = GlassInkPrimary, size = 15.dp)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Active theme name + color swatch dot (tappable to open palette/theme detail)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenDetailSubPage(EffectsDetailSubPage.THEME_DETAIL) }
                        .padding(vertical = 3.dp, horizontal = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val dotColor = when {
                        activeAiVariant != null && state.aiThemeActiveForCurrentTrack ->
                            parseWebHexColor(activeAiVariant.accentColor, GlassCyanDot)
                        cfg.useCoverThemeColors -> GlassCyanDot
                        else -> Color(cfg.palette.accentHex)
                    }
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(dotColor, CircleShape),
                    )
                    Text(
                        text = when {
                            isAiBusy -> "AI 主题生成中…"
                            activeAiVariant != null && state.aiThemeActiveForCurrentTrack -> activeAiVariant.name
                            cfg.useCoverThemeColors -> "封面动态配色"
                            else -> cfg.palette.displayName
                        },
                        style = PicoTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = GlassInkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Compact Light / Dark toggle pill (matching Desktop Fig 1 sun/moon pill!)
                val toggleShape = RoundedCornerShape(10.dp)
                Row(
                    modifier = Modifier
                        .height(30.dp)
                        .clip(toggleShape)
                        .background(chrome.cardFill, toggleShape)
                        .border(0.6.dp, chrome.cardBorder, toggleShape)
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val lightSelected = !chrome.isDark
                    Box(
                        modifier = Modifier
                            .size(width = 28.dp, height = 26.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (lightSelected) GlassChipActiveFill else Color.Transparent)
                            .spatialHoverEffect()
                            .clickable { SpatialPlayerRepository.setChromeThemeMode(ChromeThemeMode.LIGHT_PEARL) },
                        contentAlignment = Alignment.Center,
                    ) {
                        ThemeSunMoonGlyph(
                            isDark = true, // Sun icon represents Light mode
                            tint = if (lightSelected) GlassCyanInk else GlassInkSecondary,
                            size = 13.dp,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(width = 28.dp, height = 26.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (!lightSelected) GlassChipActiveFill else Color.Transparent)
                            .spatialHoverEffect()
                            .clickable { SpatialPlayerRepository.setChromeThemeMode(ChromeThemeMode.OBSIDIAN_DARK) },
                        contentAlignment = Alignment.Center,
                    ) {
                        ThemeSunMoonGlyph(
                            isDark = false, // Moon icon represents Dark mode
                            tint = if (!lightSelected) GlassCyanInk else GlassInkSecondary,
                            size = 13.dp,
                        )
                    }
                }

                // Compact "✨ 生成AI主题" pill button (Desktop Fig 1!)
                val aiBtnShape = RoundedCornerShape(10.dp)
                Row(
                    modifier = Modifier
                        .height(30.dp)
                        .clip(aiBtnShape)
                        .background(
                            if (activeAiVariant != null && state.aiThemeActiveForCurrentTrack) GlassCyanFill
                            else chrome.cardFill,
                            aiBtnShape,
                        )
                        .border(
                            width = 0.7.dp,
                            color = if (activeAiVariant != null && state.aiThemeActiveForCurrentTrack) GlassCyanBorder else chrome.cardBorder,
                            shape = aiBtnShape,
                        )
                        .spatialHoverEffect()
                        .clickable {
                            if (isAiBusy) return@clickable
                            if (state.aiThemeSettings.apiKey.isBlank()) {
                                onOpenAiSettings()
                            } else {
                                SpatialPlayerRepository.generateAiThemeForCurrentTrack(
                                    forceRegenerate = activeAiVariant != null,
                                )
                            }
                        }
                        .padding(horizontal = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AiSparkleGlyph(tint = GlassCyanInk, size = 12.5.dp)
                    Text(
                        text = if (isAiBusy) "生成中" else "AI主题",
                        style = PicoTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = GlassInkPrimary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun EffectsQuickActionTile(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
    trailingChevron: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalFoliaChromePalette.current
    val shape = RoundedCornerShape(14.dp)
    val ink = if (active) GlassCyanInk else GlassInkPrimary
    Column(
        modifier = modifier
            .height(54.dp)
            .clip(shape)
            .background(
                if (active) chrome.cyanFill.copy(alpha = if (chrome.isDark) 0.50f else 0.72f)
                else chrome.cardFill,
                shape,
            )
            .border(
                width = if (active) 1.dp else 0.6.dp,
                color = if (active) GlassCyanBorder else chrome.cardBorder,
                shape = shape,
            )
            .spatialHoverEffect()
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon(ink)
            if (trailingChevron) {
                SimpleChevronRightGlyph(tint = GlassInkSecondary, size = 11.dp)
            }
        }
        Text(
            text = label,
            style = PicoTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EffectsCompactSelectorRow(
    categoryLabel: String,
    activeLabel: String,
    expanded: Boolean,
    enabled: Boolean,
    onStepPrev: () -> Unit,
    onStepNext: () -> Unit,
    onToggleExpand: () -> Unit,
    thumbnail: @Composable () -> Unit,
    inlineRightBadge: (@Composable () -> Unit)? = null,
) {
    val chrome = LocalFoliaChromePalette.current
    val pillShape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(width = 22.dp, height = 54.dp)
                .clip(RoundedCornerShape(9.dp))
                .then(
                    if (enabled) {
                        Modifier
                            .spatialHoverEffect()
                            .clickable(onClick = onStepPrev)
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            SimpleChevronLeftGlyph(tint = GlassInkSecondary, size = 13.dp)
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .height(68.dp)
                .clip(pillShape)
                .background(
                    if (expanded) chrome.cyanFill.copy(alpha = if (chrome.isDark) 0.42f else 0.62f)
                    else chrome.cardFill.copy(alpha = 0.78f),
                    pillShape,
                )
                .border(
                    width = if (expanded) 1.1.dp else 0.65.dp,
                    color = if (expanded) GlassCyanBorder else chrome.cardBorder,
                    shape = pillShape,
                )
                .then(
                    if (enabled) {
                        Modifier
                            .spatialHoverEffect()
                            .clickable(onClick = onToggleExpand)
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Flagship 96x54dp (16:9) primary preview thumbnail — strictly larger than ~82x46dp secondary picker tiles
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(54.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .border(0.6.dp, chrome.cardBorder, RoundedCornerShape(9.dp)),
            ) {
                thumbnail()
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = categoryLabel,
                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                    color = GlassInkSecondary,
                    maxLines = 1,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = activeLabel,
                        style = PicoTheme.typography.labelLarge.copy(
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = if (expanded) GlassCyanInk else GlassInkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (enabled) {
                        CollapseChevronDownGlyph(
                            tint = if (expanded) GlassCyanInk else GlassInkSecondary,
                            size = 12.dp,
                            modifier = Modifier.rotate(if (expanded) 180f else 0f),
                        )
                    }
                }
            }

            if (inlineRightBadge != null) {
                inlineRightBadge()
            }
        }

        Box(
            modifier = Modifier
                .size(width = 22.dp, height = 54.dp)
                .clip(RoundedCornerShape(9.dp))
                .then(
                    if (enabled) {
                        Modifier
                            .spatialHoverEffect()
                            .clickable(onClick = onStepNext)
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            SimpleChevronRightGlyph(tint = GlassInkSecondary, size = 13.dp)
        }
    }
}

@Composable
private fun EffectsStyleMoreSettingsIconButton(
    tooltip: String,
    onClick: () -> Unit,
    height: Dp = 26.dp,
) {
    val chrome = LocalFoliaChromePalette.current
    val btnShape = RoundedCornerShape(9.dp)
    SpatialDwellTooltipAnchor(
        label = tooltip,
        topOffsetDp = (-34).dp,
    ) { triggerMod ->
        Box(
            modifier = Modifier
                .size(width = 30.dp, height = height)
                .clip(btnShape)
                .background(chrome.chipFill, btnShape)
                .border(0.6.dp, chrome.chipBorder, btnShape)
                .then(triggerMod)
                .spatialHoverEffect()
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            SettingsGearGlyph(
                tint = GlassInkSecondary,
                size = 13.5.dp,
            )
        }
    }
}

@Composable
private fun EffectsSecondaryPickerContainer(
    content: @Composable () -> Unit,
) {
    val chrome = LocalFoliaChromePalette.current
    val trayShape = RoundedCornerShape(18.dp)
    val trayFill = if (chrome.isDark) Color(0xDC131419) else Color(0xE8F4F7FC)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(trayShape)
            .background(trayFill, trayShape)
            .border(if (chrome.isDark) 0.55.dp else 0.8.dp, chrome.cardBorder, trayShape)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        content()
    }
}

@Composable
private fun EffectsMiniCornerTag(
    label: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .padding(3.dp)
            .clip(CircleShape)
            .background(Color(0xA60B101C), CircleShape)
            .padding(horizontal = 4.5.dp, vertical = 1.dp),
    ) {
        Text(
            text = label,
            style = PicoTheme.typography.bodyTiny.copy(
                fontSize = 7.5.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = Color(0xFFEAF3FF),
            maxLines = 1,
        )
    }
}

/**
 * Right-aligned compact high-frequency toggle/cycler chips directly beneath `歌词样式`
 * (mirroring Desktop Fig 1's inline quick buttons beside/below the active style).
 */
@Composable
private fun EffectsInlineVisualizerQuickChips(
    state: PlayerUiState,
    activeMode: FoliaVisualizerMode,
    isCompanion: Boolean,
    onOpenMoreSettings: () -> Unit,
) {
    val cfg = state.visualConfig

    fun <T> cycleEntry(cur: T, entries: List<T>): T =
        entries[(entries.indexOf(cur).coerceAtLeast(0) + 1) % entries.size]

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (hasInlineQuickControls(activeMode, isCompanion)) {
        when (activeMode) {
            FoliaVisualizerMode.PARTITA -> {
                if (!isCompanion) {
                    PanelTonalPill("引导线", cfg.partitaShowGuideLines, { SpatialPlayerRepository.setPartitaShowGuideLines(!cfg.partitaShowGuideLines) }, height = 26.dp)
                }
                PanelTonalPill("手写", cfg.handwritingEnabled, { SpatialPlayerRepository.setHandwritingEnabled(!cfg.handwritingEnabled) }, height = 26.dp)
            }
            FoliaVisualizerMode.MONET -> {
                PanelTonalPill("画框", cfg.monetShowPortrait, { SpatialPlayerRepository.setMonetShowPortrait(!cfg.monetShowPortrait) }, height = 26.dp)
                if (cfg.monetShowPortrait) {
                    PanelTonalPill(
                        cfg.monetPortraitStyle.displayName,
                        true,
                        { SpatialPlayerRepository.setMonetPortraitStyle(cycleEntry(cfg.monetPortraitStyle, MonetPortraitStyle.entries)) },
                        height = 26.dp,
                    )
                }
                PanelTonalPill("镜像", cfg.mirrorLayoutEnabled, { SpatialPlayerRepository.setMirrorLayoutEnabled(!cfg.mirrorLayoutEnabled) }, height = 26.dp)
            }
            FoliaVisualizerMode.LUMIERE -> {
                PanelTonalPill("光迹", cfg.lumiereTrailsEnabled, { SpatialPlayerRepository.setLumiereTrailsEnabled(!cfg.lumiereTrailsEnabled) }, height = 26.dp)
                PanelTonalPill(
                    "光色·${cfg.lumiereColorMix.displayName}",
                    true,
                    { SpatialPlayerRepository.setLumiereColorMix(cycleEntry(cfg.lumiereColorMix, LumiereColorMixPreset.entries)) },
                    height = 26.dp,
                )
            }
            FoliaVisualizerMode.PENDOLO -> {
                PanelTonalPill("镜像", cfg.mirrorLayoutEnabled, { SpatialPlayerRepository.setMirrorLayoutEnabled(!cfg.mirrorLayoutEnabled) }, height = 26.dp)
                PanelTonalPill("俯视", cfg.pendoloHubView, { SpatialPlayerRepository.setPendoloHubView(!cfg.pendoloHubView) }, height = 26.dp)
            }
            FoliaVisualizerMode.TUNE -> {
                PanelTonalPill(
                    "角色·${cfg.tuneCharacter.displayName}",
                    true,
                    { SpatialPlayerRepository.setTuneCharacter(cycleEntry(cfg.tuneCharacter, TuneCharacterPreset.entries)) },
                    height = 26.dp,
                )
                PanelTonalPill(
                    "远景·${cfg.tuneScene.displayName}",
                    false,
                    { SpatialPlayerRepository.setTuneScene(cycleEntry(cfg.tuneScene, TuneScenePreset.entries)) },
                    height = 26.dp,
                )
            }
            FoliaVisualizerMode.MACHI -> {
                PanelTonalPill(cfg.machiScene.displayName, true, { SpatialPlayerRepository.setMachiScene(cycleEntry(cfg.machiScene, MachiScenePreset.entries)) }, height = 26.dp)
                PanelTonalPill(cfg.machiTimeOfDay.displayName, false, { SpatialPlayerRepository.setMachiTimeOfDay(cycleEntry(cfg.machiTimeOfDay, MachiTimePreset.entries)) }, height = 26.dp)
                PanelTonalPill(cfg.machiWeather.displayName, false, { SpatialPlayerRepository.setMachiWeather(cycleEntry(cfg.machiWeather, MachiWeatherPreset.entries)) }, height = 26.dp)
                PanelTonalPill("运镜", cfg.machiMotionEnabled, { SpatialPlayerRepository.setMachiMotionEnabled(!cfg.machiMotionEnabled) }, height = 26.dp)
            }
            FoliaVisualizerMode.NEBBIA -> {
                PanelTonalPill(cfg.nebbiaScene.displayName, true, { SpatialPlayerRepository.setNebbiaScene(cycleEntry(cfg.nebbiaScene, NebbiaScenePreset.entries)) }, height = 26.dp)
                PanelTonalPill(cfg.nebbiaAppear.displayName, false, { SpatialPlayerRepository.setNebbiaAppear(cycleEntry(cfg.nebbiaAppear, NebbiaAppearPreset.entries)) }, height = 26.dp)
                PanelTonalPill(cfg.nebbiaFade.displayName, false, { SpatialPlayerRepository.setNebbiaFade(cycleEntry(cfg.nebbiaFade, NebbiaFadePreset.entries)) }, height = 26.dp)
            }
            FoliaVisualizerMode.HANABI -> {
                PanelTonalPill(
                    "焰色·${cfg.hanabiColorPreset.displayName}",
                    true,
                    { SpatialPlayerRepository.setHanabiColorPreset(cycleEntry(cfg.hanabiColorPreset, HanabiColorPreset.entries)) },
                    height = 26.dp,
                )
            }
            FoliaVisualizerMode.SONNET -> {
                PanelTonalPill("引导线", cfg.sonnetShowGuide, { SpatialPlayerRepository.setSonnetShowGuide(!cfg.sonnetShowGuide) }, height = 26.dp)
                PanelTonalPill("胶片", cfg.filmPostProcessEnabled, { SpatialPlayerRepository.setFilmPostProcessEnabled(!cfg.filmPostProcessEnabled) }, height = 26.dp)
            }
            FoliaVisualizerMode.TEMPERA -> {
                PanelTonalPill(cfg.temperaColorMode.displayName, true, { SpatialPlayerRepository.setTemperaColorMode(cycleEntry(cfg.temperaColorMode, TemperaColorMode.entries)) }, height = 26.dp)
                PanelTonalPill("整句", cfg.temperaWholeLine, { SpatialPlayerRepository.setTemperaWholeLine(!cfg.temperaWholeLine) }, height = 26.dp)
                if (!isCompanion) {
                    PanelTonalPill("胶片", cfg.filmPostProcessEnabled, { SpatialPlayerRepository.setFilmPostProcessEnabled(!cfg.filmPostProcessEnabled) }, height = 26.dp)
                }
            }
            FoliaVisualizerMode.METAPHOR -> {
                PanelTonalPill("负片", cfg.metaphorNegative, { SpatialPlayerRepository.setMetaphorNegative(!cfg.metaphorNegative) }, height = 26.dp)
                PanelTonalPill("反相", cfg.metaphorFlipPaperInk, { SpatialPlayerRepository.setMetaphorFlipPaperInk(!cfg.metaphorFlipPaperInk) }, height = 26.dp)
                PanelTonalPill("漫墨", cfg.metaphorTransitionsEnabled, { SpatialPlayerRepository.setMetaphorTransitionsEnabled(!cfg.metaphorTransitionsEnabled) }, height = 26.dp)
            }
            FoliaVisualizerMode.CLASSIC -> {
                PanelTonalPill("词旋", cfg.classicWordRotation, { SpatialPlayerRepository.setClassicWordRotation(!cfg.classicWordRotation) }, height = 26.dp)
                PanelTonalPill("手写", cfg.handwritingEnabled, { SpatialPlayerRepository.setHandwritingEnabled(!cfg.handwritingEnabled) }, height = 26.dp)
            }
            FoliaVisualizerMode.CADENZA -> {
                PanelTonalPill("手写", cfg.handwritingEnabled, { SpatialPlayerRepository.setHandwritingEnabled(!cfg.handwritingEnabled) }, height = 26.dp)
            }
            FoliaVisualizerMode.FUME -> {
                PanelTonalPill(cfg.fumeTrackingMode.displayName, true, { SpatialPlayerRepository.setFumeTrackingMode(cycleEntry(cfg.fumeTrackingMode, FumeTrackingMode.entries)) }, height = 26.dp)
                if (!isCompanion) {
                    PanelTonalPill("裁切符", cfg.fumeShowPrintMarks, { SpatialPlayerRepository.setFumeShowPrintMarks(!cfg.fumeShowPrintMarks) }, height = 26.dp)
                }
                PanelTonalPill("手写", cfg.handwritingEnabled, { SpatialPlayerRepository.setHandwritingEnabled(!cfg.handwritingEnabled) }, height = 26.dp)
            }
            FoliaVisualizerMode.TILT -> {
                PanelTonalPill(cfg.tiltColorPreset.displayName, true, { SpatialPlayerRepository.setTiltColorPreset(cycleEntry(cfg.tiltColorPreset, TiltColorPreset.entries)) }, height = 26.dp)
            }
            FoliaVisualizerMode.CLADDAGH -> {
                PanelTonalPill("光轴", cfg.claddaghShowAxisLine, { SpatialPlayerRepository.setCladdaghShowAxisLine(!cfg.claddaghShowAxisLine) }, height = 26.dp)
            }
            FoliaVisualizerMode.CAPPELLA -> {
                PanelTonalPill(
                    "头像·${cfg.cappellaAvatarSource.displayName}",
                    true,
                    { SpatialPlayerRepository.setCappellaAvatarSource(cycleEntry(cfg.cappellaAvatarSource, CappellaAvatarSource.entries)) },
                    height = 26.dp,
                )
                PanelTonalPill("表情", cfg.cappellaShowEmoji, { SpatialPlayerRepository.setCappellaShowEmoji(!cfg.cappellaShowEmoji) }, height = 26.dp)
            }
            FoliaVisualizerMode.STILL -> Unit
        }
        }
        EffectsStyleMoreSettingsIconButton(
            tooltip = "样式详细设置",
            onClick = onOpenMoreSettings,
            height = 26.dp,
        )
    }
}

@Composable
private fun EffectsDetailSubPageView(
    subPage: EffectsDetailSubPage,
    state: PlayerUiState,
    activeVisualizerMode: FoliaVisualizerMode,
    isCompanion: Boolean,
    onBack: () -> Unit,
    onOpenAiSettings: () -> Unit,
) {
    val chrome = LocalFoliaChromePalette.current
    val cfg = state.visualConfig
    val activeModVizId = if (state.visualModsEnabled) state.activeModVisualizerId else null
    val activeModViz = state.foliumRegistry.visualizers.firstOrNull { it.fullId == activeModVizId }
    val activeModBgId = if (state.visualModsEnabled) state.activeModBackgroundId else null
    val activeModBg = state.foliumRegistry.backgrounds.firstOrNull { it.fullId == activeModBgId }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Sub-page back bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .spatialHoverEffect()
                .clickable(onClick = onBack)
                .padding(vertical = 4.dp, horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SimpleChevronLeftGlyph(tint = GlassCyanInk, size = 13.dp)
            Text(
                text = subPage.title,
                style = PicoTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = GlassInkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (subPage) {
                EffectsDetailSubPage.SCENE_MORE -> {
                    val activeScene = cfg.stageSceneMode
                    PanelGroupCard(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StageScenePreviewThumb(
                                mode = activeScene,
                                cornerRadius = 10.dp,
                                modifier = Modifier.width(86.dp).height(48.dp),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = activeScene.displayName,
                                    style = PicoTheme.typography.labelLarge.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = GlassInkPrimary,
                                )
                                Text(
                                    text = activeScene.description,
                                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                                    color = GlassInkSecondary,
                                )
                            }
                        }

                        PanelInsetDivider()

                        GlassSwitchRow(
                            title = "节拍搏动联动",
                            subtitle = "耦合低频鼓点，驱动画布弹性缩放与边缘呼吸光",
                            checked = cfg.sceneBeatReactive,
                            onCheckedChange = { SpatialPlayerRepository.setSceneBeatReactive(it) },
                        )

                        if (cfg.sceneBeatReactive) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("搏动强度", style = PicoTheme.typography.bodySmall, color = GlassInkSecondary)
                                    Text(
                                        "${(cfg.scenePulseIntensity * 100f).roundToInt()}%",
                                        style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                            .merge(FoliaTabularNumeralStyle),
                                        color = GlassCyanInk,
                                    )
                                }
                                Slider(
                                    value = cfg.scenePulseIntensity.coerceIn(0f, 1f),
                                    onValueChange = { SpatialPlayerRepository.setScenePulseIntensity(it) },
                                    valueRange = 0f..1f,
                                    colors = foliaSliderColors(),
                                )
                            }
                        }

                        PanelInsetDivider()
                        GlassSwitchRow(
                            title = "轮廓边缘流光",
                            subtitle = "沿矩形 / 心形 / 圆形轮廓绘制封面主色微光",
                            checked = cfg.sceneBorderGlow,
                            onCheckedChange = { SpatialPlayerRepository.setSceneBorderGlow(it) },
                        )
                    }
                }

                EffectsDetailSubPage.VISUALIZER_MORE -> {
                    val hasActiveModBg = state.visualModsEnabled && !state.activeModBackgroundId.isNullOrBlank()
                    val activeModMeta = activeModViz?.let {
                        resolveFoliumModSpatialMeta(state, it.modId, it.foliaSpace)
                    }
                    val activeModOverride = activeModViz?.let {
                        state.foliumModSurfaceOverrides[it.modId] ?: FoliumModSurfaceOverride.AUTO
                    } ?: FoliumModSurfaceOverride.AUTO
                    val splitSupported = !hasActiveModBg && if (activeModViz != null) {
                        FoliumSpatialCapabilityResolver.allowsHostBackground(
                            registeredHostBackground = activeModViz.hostBackground,
                            meta = activeModMeta,
                            override = activeModOverride,
                        )
                    } else {
                        activeVisualizerMode.supportsSpatialLayerSplit
                    }
                    val depthInt = cfg.zDepthDp.coerceIn(MIN_STAGE_Z_DEPTH_DP, MAX_STAGE_Z_DEPTH_DP).roundToInt()
                    val midInt = (depthInt * 0.46f).roundToInt()

                    if (activeModViz != null) {
                        FoliumModPerformanceCard(
                            mode = state.foliumModPerformanceMode,
                        )
                        FoliumModSpatialSurfaceCard(
                            modId = activeModViz.modId,
                            modLabel = activeModViz.label,
                            meta = activeModMeta,
                            registeredHostBackground = activeModViz.hostBackground,
                            override = activeModOverride,
                        )
                    }
                    if (activeModViz != null && activeModViz.settings.isNotEmpty()) {
                        FoliumModSettingsCard(
                            title = "${activeModViz.label} · 模组参数",
                            scope = "visualizer:${activeModViz.fullId.removePrefix("mod:")}",
                            fields = activeModViz.settings,
                            storedParams = state.foliumModParams["visualizer:${activeModViz.fullId.removePrefix("mod:")}"].orEmpty(),
                        )
                    } else if (activeModViz == null) {
                        ActiveVisualizerTuningCard(
                            state = state,
                            activeMode = activeVisualizerMode,
                            isCompanion = isCompanion,
                        )
                        if (!isCompanion && state.visualModsEnabled) {
                            val activeTunings = state.foliumRegistry.tunings.filter {
                                it.target.equals(activeVisualizerMode.id, ignoreCase = true) && it.settings.isNotEmpty()
                            }
                            activeTunings.forEach { tuning ->
                                val scopeKey = "tuning:${tuning.fullId}"
                                FoliumModSettingsCard(
                                    title = "${tuning.label} · 深度调参",
                                    scope = scopeKey,
                                    fields = tuning.settings,
                                    storedParams = state.foliumModParams[scopeKey].orEmpty(),
                                )
                            }
                        }
                    }

                    if (!isCompanion && state.visualModsEnabled && state.foliumRegistry.stageLayers.isNotEmpty()) {
                        PanelGroupCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)) {
                            Text(
                                text = "已加载舞台叠加层：${state.foliumRegistry.stageLayers.size} 个（player.stage）",
                                style = PicoTheme.typography.bodyTiny.merge(FoliaTabularNumeralStyle),
                                color = GlassCyanInk,
                            )
                        }
                    }

                    PanelGroupCard(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        if (isCompanion) {
                            Text(
                                text = "悬浮歌词支持「时计」立体星盘与「回环」水平星轨",
                                style = PicoTheme.typography.bodyTiny,
                                color = GlassInkSecondary,
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                                    Text(
                                        "立体效果 (XR 景深)",
                                        style = PicoTheme.typography.bodySmall.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                                        color = GlassInkPrimary,
                                    )
                                    Text(
                                        if (!splitSupported) {
                                            "当前「${activeModViz?.label ?: activeVisualizerMode.displayName}」为一体全屏样式"
                                        } else if (activeVisualizerMode == FoliaVisualizerMode.PENDOLO && cfg.pendoloHubView) {
                                            "已启用轮轴俯视视角，自动切换 Web 3D 透视"
                                        } else if (cfg.spatialLayeredStage) {
                                            "底幕 0dp · 中景 ${midInt}dp · 歌词 +${depthInt}dp"
                                        } else {
                                            "已关闭立体效果，使用平面渲染"
                                        },
                                        style = PicoTheme.typography.bodyTiny.merge(FoliaTabularNumeralStyle),
                                        color = GlassInkSecondary,
                                    )
                                }
                                if (splitSupported) {
                                    Switch(
                                        checked = cfg.spatialLayeredStage,
                                        onCheckedChange = { SpatialPlayerRepository.setSpatialLayeredStage(it) },
                                    )
                                }
                            }
                            if (splitSupported) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("层间景深跨度", style = PicoTheme.typography.bodySmall, color = GlassInkSecondary)
                                        Text(
                                            "${depthInt} dp",
                                            style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                                .merge(FoliaTabularNumeralStyle),
                                            color = GlassCyanInk,
                                        )
                                    }
                                    Slider(
                                        value = cfg.zDepthDp.coerceIn(MIN_STAGE_Z_DEPTH_DP, MAX_STAGE_Z_DEPTH_DP),
                                        onValueChange = { SpatialPlayerRepository.setSpatialStageZDepthDp(it) },
                                        valueRange = MIN_STAGE_Z_DEPTH_DP..MAX_STAGE_Z_DEPTH_DP,
                                        colors = foliaSliderColors(),
                                    )
                                }
                            }
                        }

                        PanelInsetDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("动画律动", style = PicoTheme.typography.bodySmall, color = GlassInkSecondary)
                            Text(cfg.animationIntensity.displayName, style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold), color = GlassCyanInk)
                        }
                        PanelSegmentedControl(
                            labels = LyricAnimationIntensity.entries.map { it.displayName },
                            selectedIndex = LyricAnimationIntensity.entries.indexOf(cfg.animationIntensity).coerceAtLeast(0),
                            onSelect = { idx -> SpatialPlayerRepository.setAnimationIntensity(LyricAnimationIntensity.entries[idx]) },
                            height = 28.dp,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("字体风格", style = PicoTheme.typography.bodySmall, color = GlassInkSecondary)
                            Text(cfg.lyricFontStyle.displayName, style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold), color = GlassCyanInk)
                        }
                        PanelSegmentedControl(
                            labels = LyricFontStyle.entries.map { it.displayName },
                            selectedIndex = LyricFontStyle.entries.indexOf(cfg.lyricFontStyle).coerceAtLeast(0),
                            onSelect = { idx -> SpatialPlayerRepository.setLyricFontStyle(LyricFontStyle.entries[idx]) },
                            height = 28.dp,
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("歌词字号缩放", style = PicoTheme.typography.bodySmall, color = GlassInkSecondary)
                                Text(
                                    "${(cfg.lyricsFontScale * 100).toInt()}%",
                                    style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                        .merge(FoliaTabularNumeralStyle),
                                    color = GlassCyanInk,
                                )
                            }
                            Slider(
                                value = cfg.lyricsFontScale,
                                onValueChange = { v -> SpatialPlayerRepository.updateVisualConfig { it.copy(lyricsFontScale = v) } },
                                valueRange = 0.7f..1.45f,
                                colors = foliaSliderColors(),
                            )
                            if (cfg.usesAutoComputedTypography()) {
                                Text(
                                    text = "当前样式启用自动构图字号",
                                    style = PicoTheme.typography.bodyTiny,
                                    color = GlassInkSecondary,
                                )
                            }
                        }
                    }
                }

                EffectsDetailSubPage.BACKGROUND_MORE -> {
                    if (!isCompanion && activeModBg != null) {
                        FoliumModPerformanceCard(
                            mode = state.foliumModPerformanceMode,
                        )
                    }
                    if (!isCompanion && activeModBg != null && activeModBg.settings.isNotEmpty()) {
                        FoliumModSettingsCard(
                            title = "${activeModBg.label} · 背景参数",
                            scope = "background:${activeModBg.fullId.removePrefix("mod:")}",
                            fields = activeModBg.settings,
                            storedParams = state.foliumModParams["background:${activeModBg.fullId.removePrefix("mod:")}"].orEmpty(),
                        )
                    }
                    PanelGroupCard(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        if (cfg.backgroundMode == FoliaBackgroundMode.LATENT) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("隐现图层", style = PicoTheme.typography.bodySmall, color = GlassInkSecondary)
                                Text(cfg.latentDisplayMode.displayName, style = PicoTheme.typography.bodyTiny, color = GlassCyanInk)
                            }
                            PanelSegmentedControl(
                                labels = LatentDisplayMode.entries.map { it.displayName },
                                selectedIndex = LatentDisplayMode.entries.indexOf(cfg.latentDisplayMode).coerceAtLeast(0),
                                onSelect = { idx -> SpatialPlayerRepository.setLatentDisplayMode(LatentDisplayMode.entries[idx]) },
                                height = 28.dp,
                            )
                            VisualizerTuningSwitchRow(
                                title = "可读性叠色",
                                subtitle = "在图片效果前叠加当前主题背景色，提升歌词可读性",
                                checked = cfg.backgroundOverlayEnabled,
                                onCheckedChange = { SpatialPlayerRepository.setBackgroundOverlayEnabled(it) },
                            )
                            if (cfg.backgroundOverlayEnabled) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("叠色透明度", style = PicoTheme.typography.bodySmall, color = GlassInkSecondary)
                                        Text(
                                            "${(cfg.backgroundOverlayOpacity * 100f).roundToInt()}%",
                                            style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                                .merge(FoliaTabularNumeralStyle),
                                            color = GlassCyanInk,
                                        )
                                    }
                                    Slider(
                                        value = cfg.backgroundOverlayOpacity.coerceIn(0f, 1f),
                                        onValueChange = { v -> SpatialPlayerRepository.setBackgroundOverlayOpacity(v) },
                                        valueRange = 0f..1f,
                                        colors = foliaSliderColors(),
                                    )
                                }
                            }
                            PanelInsetDivider()
                        } else if (cfg.backgroundMode == FoliaBackgroundMode.NOMAND) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("漫游特效", style = PicoTheme.typography.bodySmall, color = GlassInkSecondary)
                                Text(cfg.nomandEffectMode.displayName, style = PicoTheme.typography.bodyTiny, color = GlassCyanInk)
                            }
                            PanelSegmentedControl(
                                labels = NomandEffectMode.entries.map { it.displayName },
                                selectedIndex = NomandEffectMode.entries.indexOf(cfg.nomandEffectMode).coerceAtLeast(0),
                                onSelect = { idx -> SpatialPlayerRepository.setNomandEffectMode(NomandEffectMode.entries[idx]) },
                                height = 28.dp,
                            )
                            VisualizerTuningSwitchRow(
                                title = "保留封面原色",
                                subtitle = "关闭主题色调染色，忠实呈现封面原始色彩",
                                checked = cfg.nomandOriginalColors,
                                onCheckedChange = { SpatialPlayerRepository.setNomandOriginalColors(it) },
                            )
                            VisualizerTuningSwitchRow(
                                title = "可读性叠色",
                                subtitle = "在图片效果前叠加当前主题背景色，提升歌词可读性",
                                checked = cfg.backgroundOverlayEnabled,
                                onCheckedChange = { SpatialPlayerRepository.setBackgroundOverlayEnabled(it) },
                            )
                            if (cfg.backgroundOverlayEnabled) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("叠色透明度", style = PicoTheme.typography.bodySmall, color = GlassInkSecondary)
                                        Text(
                                            "${(cfg.backgroundOverlayOpacity * 100f).roundToInt()}%",
                                            style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                                .merge(FoliaTabularNumeralStyle),
                                            color = GlassCyanInk,
                                        )
                                    }
                                    Slider(
                                        value = cfg.backgroundOverlayOpacity.coerceIn(0f, 1f),
                                        onValueChange = { v -> SpatialPlayerRepository.setBackgroundOverlayOpacity(v) },
                                        valueRange = 0f..1f,
                                        colors = foliaSliderColors(),
                                    )
                                }
                            }
                            PanelInsetDivider()
                        } else if (cfg.backgroundMode == FoliaBackgroundMode.SORA) {
                            VisualizerTuningSwitchRow(
                                title = "纯静背景",
                                subtitle = "隐藏漂浮星点与微光，仅保留极简纯净底色",
                                checked = cfg.soraBlank,
                                onCheckedChange = { SpatialPlayerRepository.setSoraBlank(it) },
                            )
                            PanelInsetDivider()
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("背景流光浓度", style = PicoTheme.typography.bodySmall, color = GlassInkSecondary)
                                Text(
                                    "${(cfg.backgroundVibrancy * 100).toInt()}%",
                                    style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                        .merge(FoliaTabularNumeralStyle),
                                    color = GlassCyanInk,
                                )
                            }
                            Slider(
                                value = cfg.backgroundVibrancy,
                                onValueChange = { v -> SpatialPlayerRepository.updateVisualConfig { it.copy(backgroundVibrancy = v) } },
                                valueRange = 0.25f..0.95f,
                                colors = foliaSliderColors(),
                            )
                        }
                    }
                }

                EffectsDetailSubPage.THEME_DETAIL -> {
                    PanelGroupCard(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ThemeSunMoonGlyph(isDark = chrome.isDark, tint = GlassCyanInk, size = 13.dp)
                                Text(
                                    "外观主题",
                                    style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = GlassInkPrimary,
                                )
                            }
                            PanelSegmentedControl(
                                labels = ChromeThemeMode.entries.map { it.shortLabel },
                                selectedIndex = ChromeThemeMode.entries.indexOf(cfg.chromeThemeMode).coerceAtLeast(0),
                                onSelect = { idx -> SpatialPlayerRepository.setChromeThemeMode(ChromeThemeMode.entries[idx]) },
                                height = 28.dp,
                                modifier = Modifier.width(136.dp),
                            )
                        }

                        VisualizerTuningSwitchRow(
                            title = "舞台配色跟随外观",
                            subtitle = "浅色外观下同步切换浅色舞台（绘光 / 花火固定暗场）",
                            checked = cfg.stageFollowsChromeTheme,
                            onCheckedChange = { SpatialPlayerRepository.setStageFollowsChromeTheme(it) },
                        )

                        PanelInsetDivider()

                        GlassSwitchRow(
                            title = "自动跟随封面配色",
                            subtitle = "提取封面高亮色同步注入歌词",
                            checked = cfg.useCoverThemeColors,
                            onCheckedChange = { SpatialPlayerRepository.setUseCoverThemeColors(it) },
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("固定色调预设", style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold), color = GlassInkSecondary)
                            ThemePaletteId.entries.chunked(2).forEach { rowPals ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    rowPals.forEach { pal ->
                                        val selected = !cfg.useCoverThemeColors && cfg.palette == pal
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(CircleShape)
                                                .background(if (selected) GlassChipActiveFill else GlassChipFill.copy(alpha = 0.62f))
                                                .then(
                                                    if (selected) Modifier.border(1.dp, Color(pal.accentHex), CircleShape) else Modifier,
                                                )
                                                .spatialHoverEffect()
                                                .clickable {
                                                    SpatialPlayerRepository.setUseCoverThemeColors(false)
                                                    SpatialPlayerRepository.updateVisualConfig { it.copy(palette = pal) }
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(Color(pal.accentHex)))
                                            Text(pal.displayName, style = PicoTheme.typography.labelSmall, color = GlassInkPrimary, maxLines = 1)
                                        }
                                    }
                                    repeat(2 - rowPals.size) { Spacer(modifier = Modifier.weight(1f)) }
                                }
                            }
                        }

                        PanelInsetDivider()

                        AiThemeEffectsBlock(
                            state = state,
                            isDark = chrome.isDark,
                            includeSongNoteCard = false,
                            onOpenAiSettings = onOpenAiSettings,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EffectsLyricsTab(
    state: PlayerUiState,
    isCompanion: Boolean,
    onCloseDrawer: () -> Unit,
) {
    val chrome = LocalFoliaChromePalette.current
    val cfg = state.visualConfig
    var lyricInputFocused by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1) Manual Lyric Search & Source Rebind
        PanelGroupCard(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "搜词 / 换源",
                    style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = GlassInkPrimary,
                )
                Text(
                    text = when {
                        state.isSearchingLyrics -> "检索中…"
                        state.hasBoundCustomLyric -> "已手动绑定"
                        state.lyricCandidates.isNotEmpty() -> "候选 ${state.lyricCandidates.size} 条"
                        else -> state.lyricFormatLabel
                    },
                    style = PicoTheme.typography.bodyTiny.merge(FoliaTabularNumeralStyle),
                    color = if (state.hasBoundCustomLyric) GlassCyanInk else GlassInkSecondary,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(31.dp)
                        .clip(CircleShape)
                        .background(if (lyricInputFocused) GlassChipActiveFill else GlassInputBg)
                        .border(
                            width = if (lyricInputFocused) 1.dp else 0.5.dp,
                            color = if (lyricInputFocused) GlassCyanBorder else chrome.cardBorder,
                            shape = CircleShape,
                        )
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SearchMagnifierGlyph(
                        tint = if (lyricInputFocused) GlassCyanInk else GlassInkSecondary,
                        size = 12.dp,
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (state.lyricSearchQuery.isEmpty()) {
                            Text(
                                text = "输入歌名 歌手 手动搜词…",
                                style = PicoTheme.typography.bodyTiny.copy(fontSize = 11.sp),
                                color = GlassInkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = state.lyricSearchQuery,
                            onValueChange = { SpatialPlayerRepository.updateLyricSearchQuery(it) },
                            singleLine = true,
                            textStyle = PicoTheme.typography.bodySmall.copy(
                                color = GlassInkPrimary,
                                fontSize = 11.5.sp,
                            ),
                            cursorBrush = SolidColor(GlassCyanInk),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = { SpatialPlayerRepository.searchLyricCandidates(state.lyricSearchQuery) },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { lyricInputFocused = it.isFocused },
                        )
                    }
                    if (state.lyricSearchQuery.isNotEmpty()) {
                        Text(
                            text = "✕",
                            style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                            color = GlassInkSecondary,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { SpatialPlayerRepository.updateLyricSearchQuery("") }
                                .padding(horizontal = 3.dp, vertical = 1.dp),
                        )
                    }
                }

                PanelTonalPill(
                    label = "搜索",
                    selected = true,
                    onClick = { SpatialPlayerRepository.searchLyricCandidates(state.lyricSearchQuery) },
                    height = 31.dp,
                )

                if (state.hasBoundCustomLyric) {
                    PanelTonalPill(
                        label = "恢复",
                        selected = false,
                        onClick = { SpatialPlayerRepository.clearBoundLyricForCurrentTrack() },
                        height = 31.dp,
                    )
                }
            }

            if (state.lyricCandidates.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    state.lyricCandidates.take(8).forEach { candidate ->
                        LyricCandidateRow(
                            candidate = candidate,
                            onApply = { SpatialPlayerRepository.applyLyricCandidate(candidate) },
                        )
                    }
                }
            }
        }

        // 2) Per-Track Lyric Offset & Subtitle Toggles
        PanelGroupCard(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("单曲歌词时间轴", style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = GlassInkPrimary)
                Text(
                    if (cfg.lyricOffsetMs > 0) "+%.1fs".format(cfg.lyricOffsetMs / 1000.0)
                    else "%.1fs".format(cfg.lyricOffsetMs / 1000.0),
                    style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold)
                        .merge(FoliaTabularNumeralStyle),
                    color = GlassCyanInk,
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(
                    "-0.5s" to { SpatialPlayerRepository.adjustLyricOffset(-500L) },
                    "-0.2s" to { SpatialPlayerRepository.adjustLyricOffset(-200L) },
                    "0.0s" to { SpatialPlayerRepository.resetLyricOffset() },
                    "+0.2s" to { SpatialPlayerRepository.adjustLyricOffset(200L) },
                    "+0.5s" to { SpatialPlayerRepository.adjustLyricOffset(500L) },
                ).forEach { (label, action) ->
                    PanelTonalPill(
                        label = label,
                        selected = false,
                        onClick = action,
                        height = 27.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            PanelInsetDivider()

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    Triple("译文", cfg.showTranslation) { SpatialPlayerRepository.setShowTranslation(!cfg.showTranslation) },
                    Triple("音译", cfg.showPhonetic) { SpatialPlayerRepository.setShowPhonetic(!cfg.showPhonetic) },
                    Triple("和声", cfg.showHarmonySubtitle) { SpatialPlayerRepository.setShowHarmonySubtitle(!cfg.showHarmonySubtitle) },
                ).forEach { (label, active, onToggle) ->
                    PanelTonalPill(
                        label = label,
                        selected = active,
                        onClick = onToggle,
                        height = 28.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    Triple("净化首尾", cfg.filterLyricCredits) { SpatialPlayerRepository.setFilterLyricCredits(!cfg.filterLyricCredits) },
                    Triple("切歌报幕", cfg.showNowPlayingCard) { SpatialPlayerRepository.setShowNowPlayingCard(!cfg.showNowPlayingCard) },
                ).forEach { (label, active, onToggle) ->
                    PanelTonalPill(
                        label = label,
                        selected = active,
                        onClick = onToggle,
                        height = 28.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            PanelInsetDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("字体风格", style = PicoTheme.typography.bodySmall, color = GlassInkSecondary)
                Text(cfg.lyricFontStyle.displayName, style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold), color = GlassCyanInk)
            }
            PanelSegmentedControl(
                labels = LyricFontStyle.entries.map { it.displayName },
                selectedIndex = LyricFontStyle.entries.indexOf(cfg.lyricFontStyle).coerceAtLeast(0),
                onSelect = { idx -> SpatialPlayerRepository.setLyricFontStyle(LyricFontStyle.entries[idx]) },
                height = 28.dp,
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("歌词字号缩放", style = PicoTheme.typography.bodySmall, color = GlassInkSecondary)
                    Text(
                        "${(cfg.lyricsFontScale * 100).toInt()}%",
                        style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                            .merge(FoliaTabularNumeralStyle),
                        color = GlassCyanInk,
                    )
                }
                Slider(
                    value = cfg.lyricsFontScale,
                    onValueChange = { v -> SpatialPlayerRepository.updateVisualConfig { it.copy(lyricsFontScale = v) } },
                    valueRange = 0.7f..1.45f,
                    colors = foliaSliderColors(),
                )
            }

            state.currentTrack?.takeIf { it.artist.isNotBlank() && it.artist != "本地音乐" }?.let { track ->
                PanelTonalPill(
                    label = "查看「${track.artist}」热门单曲 ↗",
                    selected = false,
                    onClick = {
                        onCloseDrawer()
                        if (isCompanion) {
                            SpatialPlayerRepository.setSurfaceMode(StudioSurfaceMode.SPATIAL_EXPLORE_WALL)
                            LaunchModeBus.dispatch("restore_main")
                        }
                        SpatialPlayerRepository.openArtistHotSongs()
                    },
                    height = 30.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun EffectsAudioTab(
    state: PlayerUiState,
    onOpenAudioFxProcessor: (() -> Unit)?,
) {
    val telemetry by SpatialPlayerRepository.telemetry.collectAsState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1) Volume, Playback Speed & Sleep Timer
        PanelGroupCard(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VolumeSpeakerGlyph(
                        muted = state.isMuted,
                        level = state.appVolume,
                        tint = GlassCyanInk,
                        size = 14.dp,
                    )
                    Text(
                        text = if (state.isMuted) "应用音量（已静音）" else "应用音量 · ${(state.appVolume * 100).roundToInt()}%",
                        style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                            .merge(FoliaTabularNumeralStyle),
                        color = GlassInkPrimary,
                    )
                }
                PanelTonalPill(
                    label = if (state.isMuted) "取消静音" else "静音",
                    selected = state.isMuted,
                    onClick = { SpatialPlayerRepository.toggleMute() },
                    height = 24.dp,
                )
            }
            Slider(
                value = state.appVolume.coerceIn(0f, 1f),
                onValueChange = { SpatialPlayerRepository.setAppVolume(it) },
                valueRange = 0f..1f,
                colors = foliaSliderColors(),
            )

            PanelInsetDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("播放倍速", style = PicoTheme.typography.bodySmall, color = GlassInkSecondary)
                Text(
                    "%.2gx".format(state.playbackSpeed),
                    style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold)
                        .merge(FoliaTabularNumeralStyle),
                    color = GlassCyanInk,
                )
            }
            val speedIdx = PLAYBACK_SPEED_PRESETS.indexOfFirst { abs(state.playbackSpeed - it) < 0.02f }.coerceAtLeast(1)
            PanelSegmentedControl(
                labels = PLAYBACK_SPEED_PRESETS.map { "%.2gx".format(it) },
                selectedIndex = speedIdx,
                onSelect = { idx -> SpatialPlayerRepository.setPlaybackSpeed(PLAYBACK_SPEED_PRESETS[idx]) },
                height = 27.dp,
            )

            PanelInsetDivider()

            val sleepOpts = remember { listOf(-1 to "播完此曲", null to "关闭", 15 to "15分", 30 to "30分", 60 to "60分") }
            val sleepSelIdx = when {
                state.sleepStopAfterCurrent -> 0
                state.sleepTimerRemainingMin == null -> 1
                else -> sleepOpts.indexOfFirst { it.first == state.sleepTimerRemainingMin }.coerceAtLeast(1)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("睡眠定时", style = PicoTheme.typography.bodySmall, color = GlassInkSecondary)
                Text(
                    text = when {
                        state.sleepStopAfterCurrent -> "播完当前曲暂停"
                        state.sleepTimerRemainingMin != null -> "剩余 ${state.sleepTimerRemainingMin} 分钟"
                        else -> "关闭"
                    },
                    style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold)
                        .merge(FoliaTabularNumeralStyle),
                    color = if (state.sleepStopAfterCurrent || state.sleepTimerRemainingMin != null) GlassCyanInk else GlassInkSecondary,
                )
            }
            PanelSegmentedControl(
                labels = sleepOpts.map { it.second },
                selectedIndex = sleepSelIdx,
                onSelect = { idx ->
                    val chosen = sleepOpts[idx].first
                    if (chosen == -1) {
                        SpatialPlayerRepository.setSleepTimerStopAfterCurrent(true)
                    } else {
                        SpatialPlayerRepository.setSleepTimerStopAfterCurrent(false)
                        SpatialPlayerRepository.setSleepTimerMinutes(chosen)
                    }
                },
                height = 27.dp,
            )
        }

        // 2) Upgraded 10-Band EQ & Effect Chain Summary + Launcher to Full Audio Effects Processor
        AudioEqualizerControlBlock(
            eqState = state.audioEqState,
            useModalTokens = false,
            onToggleEnabled = { SpatialPlayerRepository.setAudioEqEnabled(it) },
            onSelectPreset = { SpatialPlayerRepository.selectAudioEqPreset(it) },
            onOpenFullProcessor = onOpenAudioFxProcessor,
        )

        // 3) Live Audio FFT Monitor
        PanelGroupCard(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("实时音频频谱", style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold), color = GlassInkSecondary)
                Text(telemetry.audioFft.sourceLabel, style = PicoTheme.typography.bodyTiny, color = GlassCyanInk)
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(26.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                telemetry.spectrum.take(16).forEach { level ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height((level.coerceIn(0.08f, 1f) * 24f).dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(GlassCyanDot.copy(alpha = 0.30f + level.coerceIn(0f, 1f) * 0.65f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun EffectsQualityTab(
    state: PlayerUiState,
    onOpenAudioFxProcessor: (() -> Unit)?,
    onOpenSourceSettings: () -> Unit,
    onOpenSelfHostedSettings: () -> Unit = onOpenSourceSettings,
) {
    val chrome = LocalFoliaChromePalette.current
    val track = state.currentTrack
    val spec = state.currentAudioSpec ?: track?.let {
        AudioStreamSpec.resolveFromMetadata(
            mimeType = null,
            pathOrUrl = it.audioPath ?: it.audioUrl,
            sourceType = it.sourceType,
            requestedQuality = state.audioQuality,
            isTrialPreview = state.isTrialPreview,
        )
    }
    val isLocalTrack = track?.audioPath != null || track?.sourceType == MusicSourceType.LOCAL_DEVICE
    val activeOnlineSource = when (track?.sourceType) {
        MusicSourceType.QQ_MUSIC,
        MusicSourceType.KUGOU_MUSIC,
        MusicSourceType.BODIAN_MUSIC,
        MusicSourceType.YOUTUBE_MUSIC,
        MusicSourceType.NETEASE_CLOUD,
        MusicSourceType.FN_MUSIC,
        MusicSourceType.LX_MUSIC,
        -> track.sourceType
        else -> when (state.currentSource) {
            MusicSourceType.QQ_MUSIC,
            MusicSourceType.KUGOU_MUSIC,
            MusicSourceType.BODIAN_MUSIC,
            MusicSourceType.YOUTUBE_MUSIC,
            MusicSourceType.NETEASE_CLOUD,
            MusicSourceType.FN_MUSIC,
            MusicSourceType.LX_MUSIC,
            -> state.currentSource
            else -> MusicSourceType.QQ_MUSIC
        }
    }
    val activeAccount = when (activeOnlineSource) {
        MusicSourceType.QQ_MUSIC -> state.qqAccount
        MusicSourceType.KUGOU_MUSIC -> state.kugouAccount
        MusicSourceType.BODIAN_MUSIC -> state.bodianAccount
        MusicSourceType.YOUTUBE_MUSIC -> state.youtubeMusicAccount
        MusicSourceType.NETEASE_CLOUD -> state.neteaseAccount
        else -> null
    }
    val eq = state.audioEqState
    val activeFxCount = eq.effects.activeEffectCount()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 1) Current Track Real Audio Specification Card
        PanelGroupCard(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val badgeShape = RoundedCornerShape(7.dp)
                    val isLossless = spec?.isLossless == true
                    val isTrial = spec?.isTrialPreview == true
                    val badgeBg = when {
                        isTrial -> GlassAmberFill
                        isLossless -> GlassAmberFill
                        else -> chrome.cyanFill.copy(alpha = if (chrome.isDark) 0.56f else 0.78f)
                    }
                    val badgeInk = when {
                        isTrial || isLossless -> GlassAmberInk
                        else -> GlassCyanInk
                    }
                    Box(
                        modifier = Modifier
                            .clip(badgeShape)
                            .background(badgeBg, badgeShape)
                            .border(0.7.dp, badgeInk.copy(alpha = 0.45f), badgeShape)
                            .padding(horizontal = 7.dp, vertical = 2.5.dp),
                    ) {
                        Text(
                            text = spec?.codecLabel ?: "待播",
                            style = PicoTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = badgeInk,
                        )
                    }
                    Text(
                        text = spec?.tierLabel ?: "尚未播放曲目",
                        style = PicoTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = GlassInkPrimary,
                    )
                }

                if (spec != null && spec.sourceLabel.isNotBlank()) {
                    val srcShape = RoundedCornerShape(7.dp)
                    Box(
                        modifier = Modifier
                            .clip(srcShape)
                            .background(chrome.cardFill, srcShape)
                            .border(0.6.dp, chrome.cardBorder, srcShape)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = spec.sourceLabel,
                            style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                            color = GlassInkSecondary,
                        )
                    }
                }
            }

            if (track != null) {
                Text(
                    text = if (track.artist.isNotBlank()) "${track.title} · ${track.artist}" else track.title,
                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 11.sp),
                    color = GlassInkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // 3-column real decoded audio telemetry strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                val cellShape = RoundedCornerShape(10.dp)
                val cellFill = if (chrome.isDark) Color(0x660B0F18) else Color(0xA6EDF3FC)
                val metrics = listOf(
                    "采样率" to (spec?.formattedSampleRate() ?: "—"),
                    "码率" to (spec?.formattedBitrate() ?: "—"),
                    "声道" to (spec?.formattedChannels() ?: "—"),
                )
                metrics.forEach { (metricLabel, metricVal) ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(cellShape)
                            .background(cellFill, cellShape)
                            .border(0.55.dp, chrome.cardBorder, cellShape)
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = metricLabel,
                            style = PicoTheme.typography.bodyTiny.copy(fontSize = 9.5.sp),
                            color = GlassInkSecondary,
                        )
                        Text(
                            text = metricVal,
                            style = PicoTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ).merge(FoliaTabularNumeralStyle),
                            color = GlassInkPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // 2) Online Streaming Quality Selector (supports in-place seamless reload!)
        PanelGroupCard(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "在线默认音质",
                    style = PicoTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = GlassInkPrimary,
                )
                Text(
                    text = state.audioQuality.shortLabel,
                    style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold),
                    color = GlassCyanInk,
                )
            }

            val qualityRows = remember {
                listOf(
                    Triple(OnlineAudioQuality.STANDARD, "标准 128k", "流畅省流 · MP3 / M4A"),
                    Triple(OnlineAudioQuality.EXHIGH, "极高 320k", "均衡高清 · 推荐默认"),
                    Triple(OnlineAudioQuality.LOSSLESS, "无损 FLAC", "原始母带 · 权限受限时自动降级"),
                )
            }
            qualityRows.forEach { (quality, title, desc) ->
                val selected = state.audioQuality == quality
                val rowShape = RoundedCornerShape(11.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .background(
                            if (selected) chrome.cyanFill.copy(alpha = if (chrome.isDark) 0.44f else 0.68f)
                            else chrome.cardFill.copy(alpha = 0.65f),
                            rowShape,
                        )
                        .border(
                            width = if (selected) 1.dp else 0.6.dp,
                            color = if (selected) GlassCyanBorder else chrome.cardBorder,
                            shape = rowShape,
                        )
                        .spatialHoverEffect()
                        .clickable { SpatialPlayerRepository.setAudioQuality(quality) }
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Text(
                            text = title,
                            style = PicoTheme.typography.labelSmall.copy(
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ).merge(FoliaTabularNumeralStyle),
                            color = if (selected) GlassCyanInk else GlassInkPrimary,
                        )
                        Text(
                            text = desc,
                            style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                            color = GlassInkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .border(
                                width = if (selected) 4.5.dp else 1.2.dp,
                                color = if (selected) GlassCyanDot else GlassInkSecondary.copy(alpha = 0.45f),
                                shape = CircleShape,
                            ),
                    )
                }
            }

            Text(
                text = if (isLocalTrack) {
                    "当前播放本地原文件，不受在线档位压缩；此设定作用于在线曲库。"
                } else {
                    "播放中切换在线音质会自动保留当前进度并原地重载新音轨。"
                },
                style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                color = GlassInkSecondary,
            )
        }

        // 3) Audio Signal Path Card (Desktop-inspired 3-stage pipeline summary)
        PanelGroupCard(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "音频信号链路",
                style = PicoTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = GlassInkPrimary,
            )

            SignalPathStageRow(
                dotColor = GlassCyanDot,
                title = "音源解码",
                detail = spec?.let { "${it.sourceLabel} · ${it.compactSummaryLine()}" } ?: "等待曲目加载",
                showConnector = true,
            )
            SignalPathStageRow(
                dotColor = if (eq.enabled) GlassCyanDot else GlassInkSecondary.copy(alpha = 0.48f),
                title = "音频效果器 (DSP)",
                detail = if (eq.enabled) {
                    "10 段均衡 · ${eq.preset.displayName}" + if (activeFxCount > 0) " + ${activeFxCount} 项效果链" else ""
                } else {
                    "直通旁路（原声直出）"
                },
                showConnector = true,
                actionLabel = if (onOpenAudioFxProcessor != null) "效果器 ›" else null,
                onAction = onOpenAudioFxProcessor,
            )
            val volLabel = if (state.isMuted) "静音" else "${(state.appVolume * 100f).roundToInt()}%"
            val speedLabel = "%.2gx".format(state.playbackSpeed)
            SignalPathStageRow(
                dotColor = GlassCyanDot,
                title = "空间输出混音",
                detail = "PICO OS 6 空间音频 · 音量 $volLabel · $speedLabel",
                showConnector = false,
            )
        }

        // 4) Compact Online / Self-Hosted Source Status (aligned with Desktop Quality tab)
        val sourceTitle: String
        val sourceStatusText: String
        val sourceReady: Boolean
        val sourceActionLabel: String
        val sourceActionClick: () -> Unit
        when (activeOnlineSource) {
            MusicSourceType.FN_MUSIC -> {
                val fn = state.fnMusicConfig
                val fnLabel = fn.nickname.ifBlank { fn.username }
                sourceTitle = activeOnlineSource.displayName
                sourceReady = fn.connected
                sourceStatusText = if (fn.connected) {
                    if (fnLabel.isNotBlank()) "已连接 · $fnLabel" else "已连接 · fnOS 自托管"
                } else {
                    "未连接（前往自托管设置配置）"
                }
                sourceActionLabel = "音源设置 ›"
                sourceActionClick = onOpenSelfHostedSettings
            }
            MusicSourceType.LX_MUSIC -> {
                val lx = state.lxMusicConfig
                val scriptName = lx.activeScript?.name?.takeIf { it.isNotBlank() }
                sourceTitle = activeOnlineSource.displayName
                sourceReady = lx.connected
                sourceStatusText = if (lx.connected) {
                    if (scriptName != null) "已就绪 · $scriptName" else "已就绪 · 自定义音源脚本"
                } else {
                    "未导入脚本（前往自托管设置导入）"
                }
                sourceActionLabel = "音源设置 ›"
                sourceActionClick = onOpenSelfHostedSettings
            }
            else -> {
                val account = activeAccount ?: state.qqAccount
                sourceTitle = "${account.platform.displayName} 账号"
                sourceReady = account.loggedIn || (activeOnlineSource == MusicSourceType.YOUTUBE_MUSIC && state.ytmGuestEnabled)
                sourceStatusText = when {
                    account.loggedIn -> "已登录 · ${account.nickname}"
                    activeOnlineSource == MusicSourceType.YOUTUBE_MUSIC && state.ytmGuestEnabled ->
                        "访客浏览已启用（登录后同步个人曲库）"
                    else -> "游客模式（登录后支持更高音质）"
                }
                sourceActionLabel = "账号设置 ›"
                sourceActionClick = onOpenSourceSettings
            }
        }
        PanelGroupCard(
            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = sourceTitle,
                        style = PicoTheme.typography.bodySmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = GlassInkPrimary,
                    )
                    Text(
                        text = sourceStatusText,
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                        color = if (sourceReady) GlassCyanInk else GlassInkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                PanelTonalPill(
                    label = sourceActionLabel,
                    selected = false,
                    onClick = sourceActionClick,
                    height = 26.dp,
                )
            }
        }
    }
}

@Composable
private fun SignalPathStageRow(
    dotColor: Color,
    title: String,
    detail: String,
    showConnector: Boolean,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            if (showConnector) {
                Box(
                    modifier = Modifier
                        .width(1.2.dp)
                        .height(18.dp)
                        .background(GlassDivider),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = title,
                style = PicoTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = GlassInkPrimary,
            )
            Text(
                text = detail,
                style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp)
                    .merge(FoliaTabularNumeralStyle),
                color = GlassInkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (actionLabel != null && onAction != null) {
            PanelTonalPill(
                label = actionLabel,
                selected = false,
                onClick = onAction,
                height = 24.dp,
            )
        }
    }
}

@Composable
private fun EffectsNotesTab(
    state: PlayerUiState,
    isCompanion: Boolean,
    onCloseDrawer: () -> Unit,
) {
    val currentTrack = state.currentTrack
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SongNoteEffectsCard(
            trackTitle = currentTrack?.title,
            existingNote = currentTrack?.id?.let { state.songNotes[it] },
            showNoteOnMonet = state.visualConfig.showSongNoteOnMonet,
            onSaveNote = { note, tags -> SpatialPlayerRepository.saveSongNoteForCurrentTrack(note, tags) },
            onDeleteNote = { SpatialPlayerRepository.deleteSongNoteForCurrentTrack() },
            onToggleShowOnMonet = { SpatialPlayerRepository.setShowSongNoteOnMonet(it) },
        )

        PanelGroupCard(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "莫奈短句显示",
                    style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = GlassInkPrimary,
                )
                Text(
                    text = state.visualConfig.monetDescriptionMode.displayName,
                    style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold),
                    color = GlassCyanInk,
                )
            }
            PanelSegmentedControl(
                labels = MonetDescriptionMode.entries.map { it.displayName },
                selectedIndex = MonetDescriptionMode.entries.indexOf(state.visualConfig.monetDescriptionMode).coerceAtLeast(0),
                onSelect = { idx -> SpatialPlayerRepository.setMonetDescriptionMode(MonetDescriptionMode.entries[idx]) },
                height = 28.dp,
            )
        }

        PanelTonalPill(
            label = "关于 Folia Space V0.2.1 · 致谢与 AGPL-3.0 许可 ↗",
            selected = false,
            onClick = {
                onCloseDrawer()
                if (isCompanion) {
                    LaunchModeBus.restoreMainThen("settings_about")
                } else {
                    LaunchModeBus.dispatch("settings_about")
                }
            },
            height = 32.dp,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun VisualizerTuningSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    GlassSwitchRow(
        title = title,
        subtitle = subtitle,
        checked = checked,
        onCheckedChange = onCheckedChange,
        emphasizedTitle = true,
    )
}

@Composable
internal fun <T> VisualizerTuningChipGrid(
    sectionLabel: String,
    items: List<T>,
    columns: Int,
    labelOf: (T) -> String,
    isSelected: (T) -> Boolean,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = sectionLabel,
            style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold),
            color = GlassInkSecondary,
        )
        items.chunked(columns.coerceAtLeast(1)).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                rowItems.forEach { item ->
                    PanelTonalPill(
                        label = labelOf(item),
                        selected = isSelected(item),
                        onClick = { onSelect(item) },
                        height = 28.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat((columns - rowItems.size).coerceAtLeast(0)) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ActiveVisualizerTuningCard(
    state: PlayerUiState,
    activeMode: FoliaVisualizerMode,
    isCompanion: Boolean,
) {
    val cfg = state.visualConfig

    PanelGroupCard(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "专属微调 · ${activeMode.displayName}",
                style = PicoTheme.typography.bodySmall.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                color = GlassInkPrimary,
            )
            Text(
                text = activeMode.id.uppercase(),
                style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold),
                color = GlassCyanInk,
            )
        }

        when (activeMode) {
            FoliaVisualizerMode.CLASSIC -> {
                VisualizerTuningSwitchRow(
                    title = "逐字旋转",
                    subtitle = "演唱到当前字符时施加轻盈角度旋转与回正律动",
                    checked = cfg.classicWordRotation,
                    onCheckedChange = { SpatialPlayerRepository.setClassicWordRotation(it) },
                )
                VisualizerTuningSwitchRow(
                    title = "汉字笔顺手写生成",
                    subtitle = "模拟真实毛笔/钢笔笔顺逐笔书写汉字",
                    checked = cfg.handwritingEnabled,
                    onCheckedChange = { SpatialPlayerRepository.setHandwritingEnabled(it) },
                )
            }

            FoliaVisualizerMode.FUME -> {
                VisualizerTuningChipGrid(
                    sectionLabel = "镜头追焦",
                    items = FumeTrackingMode.entries,
                    columns = 2,
                    labelOf = { it.displayName },
                    isSelected = { cfg.fumeTrackingMode == it },
                    onSelect = { SpatialPlayerRepository.setFumeTrackingMode(it) },
                )
                if (!isCompanion) {
                    VisualizerTuningSwitchRow(
                        title = "印刷裁切符",
                        subtitle = "在画幅四周叠加版式套准线与裁切标记",
                        checked = cfg.fumeShowPrintMarks,
                        onCheckedChange = { SpatialPlayerRepository.setFumeShowPrintMarks(it) },
                    )
                }
                VisualizerTuningSwitchRow(
                    title = "汉字笔顺手写生成",
                    subtitle = "模拟真实毛笔/钢笔笔顺逐笔书写汉字",
                    checked = cfg.handwritingEnabled,
                    onCheckedChange = { SpatialPlayerRepository.setHandwritingEnabled(it) },
                )
            }

            FoliaVisualizerMode.PARTITA -> {
                if (!isCompanion) {
                    VisualizerTuningSwitchRow(
                        title = "阶梯引导线",
                        subtitle = "绘制连接语义错落句群的乐章参考虚线",
                        checked = cfg.partitaShowGuideLines,
                        onCheckedChange = { SpatialPlayerRepository.setPartitaShowGuideLines(it) },
                    )
                }
                VisualizerTuningSwitchRow(
                    title = "汉字笔顺手写生成",
                    subtitle = "模拟真实毛笔/钢笔笔顺逐笔书写汉字",
                    checked = cfg.handwritingEnabled,
                    onCheckedChange = { SpatialPlayerRepository.setHandwritingEnabled(it) },
                )
            }

            FoliaVisualizerMode.CADENZA -> {
                VisualizerTuningSwitchRow(
                    title = "汉字笔顺手写生成",
                    subtitle = "模拟真实毛笔/钢笔笔顺逐笔书写汉字",
                    checked = cfg.handwritingEnabled,
                    onCheckedChange = { SpatialPlayerRepository.setHandwritingEnabled(it) },
                )
            }

            FoliaVisualizerMode.MACHI -> {
                VisualizerTuningChipGrid(
                    sectionLabel = "3D 街区场景",
                    items = MachiScenePreset.entries,
                    columns = 4,
                    labelOf = { it.displayName },
                    isSelected = { cfg.machiScene == it },
                    onSelect = { SpatialPlayerRepository.setMachiScene(it) },
                )
                VisualizerTuningChipGrid(
                    sectionLabel = "时段光影",
                    items = MachiTimePreset.entries,
                    columns = 4,
                    labelOf = { it.displayName },
                    isSelected = { cfg.machiTimeOfDay == it },
                    onSelect = { SpatialPlayerRepository.setMachiTimeOfDay(it) },
                )
                VisualizerTuningChipGrid(
                    sectionLabel = "天气氛围",
                    items = MachiWeatherPreset.entries,
                    columns = 5,
                    labelOf = { it.displayName },
                    isSelected = { cfg.machiWeather == it },
                    onSelect = { SpatialPlayerRepository.setMachiWeather(it) },
                )
                VisualizerTuningSwitchRow(
                    title = "自动运镜",
                    subtitle = "沿雨夜街景缓慢推进与平摇镜头景深",
                    checked = cfg.machiMotionEnabled,
                    onCheckedChange = { SpatialPlayerRepository.setMachiMotionEnabled(it) },
                )
            }

            FoliaVisualizerMode.NEBBIA -> {
                VisualizerTuningChipGrid(
                    sectionLabel = "窗外景致与凝雾",
                    items = NebbiaScenePreset.entries,
                    columns = 2,
                    labelOf = { it.displayName },
                    isSelected = { cfg.nebbiaScene == it },
                    onSelect = { SpatialPlayerRepository.setNebbiaScene(it) },
                )
                VisualizerTuningChipGrid(
                    sectionLabel = "出现方式",
                    items = NebbiaAppearPreset.entries,
                    columns = 3,
                    labelOf = { it.displayName },
                    isSelected = { cfg.nebbiaAppear == it },
                    onSelect = { SpatialPlayerRepository.setNebbiaAppear(it) },
                )
                VisualizerTuningChipGrid(
                    sectionLabel = "消散方式",
                    items = NebbiaFadePreset.entries,
                    columns = 2,
                    labelOf = { it.displayName },
                    isSelected = { cfg.nebbiaFade == it },
                    onSelect = { SpatialPlayerRepository.setNebbiaFade(it) },
                )
            }

            FoliaVisualizerMode.TUNE -> {
                VisualizerTuningChipGrid(
                    sectionLabel = "调谐律动角色",
                    items = TuneCharacterPreset.entries,
                    columns = 4,
                    labelOf = { it.displayName },
                    isSelected = { cfg.tuneCharacter == it },
                    onSelect = { SpatialPlayerRepository.setTuneCharacter(it) },
                )
                VisualizerTuningChipGrid(
                    sectionLabel = "调谐远景",
                    items = TuneScenePreset.entries,
                    columns = 5,
                    labelOf = { it.displayName },
                    isSelected = { cfg.tuneScene == it },
                    onSelect = { SpatialPlayerRepository.setTuneScene(it) },
                )
            }

            FoliaVisualizerMode.PENDOLO -> {
                VisualizerTuningSwitchRow(
                    title = "左右镜像构图",
                    subtitle = "将机械星盘与弧线歌词翻转至右侧视野（原生中景同步镜像）",
                    checked = cfg.mirrorLayoutEnabled,
                    onCheckedChange = { SpatialPlayerRepository.setMirrorLayoutEnabled(it) },
                )
                VisualizerTuningSwitchRow(
                    title = "轮轴俯视视角 (Hub View)",
                    subtitle = "开启后自动切换至 Web 3D 透视视角（暂跳过 2D 立体星盘）",
                    checked = cfg.pendoloHubView,
                    onCheckedChange = { SpatialPlayerRepository.setPendoloHubView(it) },
                )
            }

            FoliaVisualizerMode.MONET -> {
                VisualizerTuningSwitchRow(
                    title = "肖像画框显隐",
                    subtitle = if (isCompanion) "在悬浮歌词旁侧背靠背展示专辑肖像砖块" else "在歌词旁侧展示柔和晕影的专辑肖像画框",
                    checked = cfg.monetShowPortrait,
                    onCheckedChange = { SpatialPlayerRepository.setMonetShowPortrait(it) },
                )
                VisualizerTuningChipGrid(
                    sectionLabel = "肖像画框形态",
                    items = MonetPortraitStyle.entries,
                    columns = 2,
                    labelOf = { it.displayName },
                    isSelected = { cfg.monetPortraitStyle == it },
                    onSelect = { SpatialPlayerRepository.setMonetPortraitStyle(it) },
                )
                if (!isCompanion) {
                    VisualizerTuningChipGrid(
                        sectionLabel = "音频波形",
                        items = MonetAudioVisPreset.entries,
                        columns = 3,
                        labelOf = { it.displayName },
                        isSelected = { cfg.monetAudioVis == it },
                        onSelect = { SpatialPlayerRepository.setMonetAudioVis(it) },
                    )
                }
                VisualizerTuningSwitchRow(
                    title = "左右镜像构图",
                    subtitle = if (isCompanion) "对调悬浮专辑砖块与主歌词的背靠背左右位置" else "对调印象派柔焦肖像画框与主歌词排布左右位置",
                    checked = cfg.mirrorLayoutEnabled,
                    onCheckedChange = { SpatialPlayerRepository.setMirrorLayoutEnabled(it) },
                )
            }

            FoliaVisualizerMode.SONNET -> {
                if (isCompanion) {
                    Text(
                        text = "悬浮模式下仅保留纯净诗稿排版",
                        style = PicoTheme.typography.bodyTiny,
                        color = GlassInkSecondary,
                    )
                } else {
                    VisualizerTuningSwitchRow(
                        title = "边框引导线",
                        subtitle = "显示诗稿翻页的短线边框与对齐标尺",
                        checked = cfg.sonnetShowGuide,
                        onCheckedChange = { SpatialPlayerRepository.setSonnetShowGuide(it) },
                    )
                    VisualizerTuningSwitchRow(
                        title = "胶片颗粒与切句转场后处理",
                        subtitle = "叠加复古银盐颗粒与电影切句柔光曝光过渡",
                        checked = cfg.filmPostProcessEnabled,
                        onCheckedChange = { SpatialPlayerRepository.setFilmPostProcessEnabled(it) },
                    )
                }
            }

            FoliaVisualizerMode.TEMPERA -> {
                VisualizerTuningChipGrid(
                    sectionLabel = "色彩模式",
                    items = TemperaColorMode.entries,
                    columns = 3,
                    labelOf = { it.displayName },
                    isSelected = { cfg.temperaColorMode == it },
                    onSelect = { SpatialPlayerRepository.setTemperaColorMode(it) },
                )
                VisualizerTuningSwitchRow(
                    title = "整句同镜",
                    subtitle = "完整展示整句排布而非逐块切镜重组",
                    checked = cfg.temperaWholeLine,
                    onCheckedChange = { SpatialPlayerRepository.setTemperaWholeLine(it) },
                )
                if (!isCompanion) {
                    VisualizerTuningSwitchRow(
                        title = "胶片颗粒与切句转场后处理",
                        subtitle = "叠加复古银盐颗粒与电影切句柔光曝光过渡",
                        checked = cfg.filmPostProcessEnabled,
                        onCheckedChange = { SpatialPlayerRepository.setFilmPostProcessEnabled(it) },
                    )
                }
            }

            FoliaVisualizerMode.TILT -> {
                VisualizerTuningChipGrid(
                    sectionLabel = "双色分割方案",
                    items = TiltColorPreset.entries,
                    columns = 2,
                    labelOf = { it.displayName },
                    isSelected = { cfg.tiltColorPreset == it },
                    onSelect = { SpatialPlayerRepository.setTiltColorPreset(it) },
                )
            }

            FoliaVisualizerMode.HANABI -> {
                VisualizerTuningChipGrid(
                    sectionLabel = "烟火色彩模式",
                    items = HanabiColorPreset.entries,
                    columns = 3,
                    labelOf = { it.displayName },
                    isSelected = { cfg.hanabiColorPreset == it },
                    onSelect = { SpatialPlayerRepository.setHanabiColorPreset(it) },
                )
                if (!isCompanion) {
                    Text(
                        text = "立体效果开启时，夜空礼花与星屑将在中景微破框绽放",
                        style = PicoTheme.typography.bodyTiny,
                        color = GlassInkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            FoliaVisualizerMode.METAPHOR -> {
                VisualizerTuningSwitchRow(
                    title = "胶片负片反转",
                    subtitle = "在暗房负片剪影与高反差正片网点质感间切换",
                    checked = cfg.metaphorNegative,
                    onCheckedChange = { SpatialPlayerRepository.setMetaphorNegative(it) },
                )
                VisualizerTuningSwitchRow(
                    title = "纸墨反相",
                    subtitle = "互换宣纸底色与墨色前景对比层次",
                    checked = cfg.metaphorFlipPaperInk,
                    onCheckedChange = { SpatialPlayerRepository.setMetaphorFlipPaperInk(it) },
                )
                VisualizerTuningSwitchRow(
                    title = "漫墨转场",
                    subtitle = "切句时触发水墨洇散过渡效果",
                    checked = cfg.metaphorTransitionsEnabled,
                    onCheckedChange = { SpatialPlayerRepository.setMetaphorTransitionsEnabled(it) },
                )
            }

            FoliaVisualizerMode.LUMIERE -> {
                VisualizerTuningSwitchRow(
                    title = "曲线轨迹线",
                    subtitle = "保留体积光束掠过后的细微光迹曲线",
                    checked = cfg.lumiereTrailsEnabled,
                    onCheckedChange = { SpatialPlayerRepository.setLumiereTrailsEnabled(it) },
                )
                VisualizerTuningChipGrid(
                    sectionLabel = "光色融合比例",
                    items = LumiereColorMixPreset.entries,
                    columns = 3,
                    labelOf = { it.displayName },
                    isSelected = { cfg.lumiereColorMix == it },
                    onSelect = { SpatialPlayerRepository.setLumiereColorMix(it) },
                )
            }

            FoliaVisualizerMode.CAPPELLA -> {
                VisualizerTuningChipGrid(
                    sectionLabel = "对唱头像来源",
                    items = CappellaAvatarSource.entries,
                    columns = 3,
                    labelOf = { it.displayName },
                    isSelected = { cfg.cappellaAvatarSource == it },
                    onSelect = { SpatialPlayerRepository.setCappellaAvatarSource(it) },
                )
                VisualizerTuningSwitchRow(
                    title = "对唱表情包",
                    subtitle = "在声部气泡衔接处穿插轻量氛围表情回应",
                    checked = cfg.cappellaShowEmoji,
                    onCheckedChange = { SpatialPlayerRepository.setCappellaShowEmoji(it) },
                )
            }

            FoliaVisualizerMode.CLADDAGH -> {
                if (isCompanion) {
                    Text(
                        text = "悬浮模式下保持极简双轨行星环",
                        style = PicoTheme.typography.bodyTiny,
                        color = GlassInkSecondary,
                    )
                } else {
                    VisualizerTuningSwitchRow(
                        title = "中央律动光轴",
                        subtitle = "显示连接倾斜双轨行星环的极点方向光轴",
                        checked = cfg.claddaghShowAxisLine,
                        onCheckedChange = { SpatialPlayerRepository.setCladdaghShowAxisLine(it) },
                    )
                }
            }

            FoliaVisualizerMode.STILL -> {
                Text(
                    text = "极简低负载单行静态构图，使用独立静谧暗角/日间纯色底幕，不启用动态流体背景或频谱律动",
                    style = PicoTheme.typography.bodyTiny,
                    color = GlassInkSecondary,
                )
            }
        }
    }
}

@Composable
private fun LyricCandidateRow(
    candidate: LyricCandidate,
    onApply: () -> Unit,
) {
    val badgeParts = buildList {
        add(candidate.providerLabel)
        add(candidate.formatLabel)
        if (candidate.isWordByWord) add("逐字")
    }
    val rowShape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(GlassChipFill)
            .border(0.8.dp, GlassChipBorder, rowShape)
            .spatialHoverEffect()
            .clickable(onClick = onApply)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "[${badgeParts.joinToString(" · ")}]",
                style = PicoTheme.typography.bodyTiny.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = if (candidate.isWordByWord) GlassCyanInk else GlassInkSecondary,
                maxLines = 1,
            )
            if (candidate.hasTranslation) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(GlassAmberFill)
                        .border(0.6.dp, GlassAmberBorder, CircleShape)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = "译",
                        style = PicoTheme.typography.bodyTiny.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = GlassAmberInk,
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            if (candidate.durationMs > 0L) {
                Text(
                    text = formatMediaDurationMs(candidate.durationMs),
                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp)
                        .merge(FoliaTabularNumeralStyle),
                    color = GlassInkSecondary,
                )
            }
        }
        Text(
            text = "${candidate.title} - ${candidate.artist}",
            style = PicoTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = GlassInkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (candidate.previewSnippet.isNotBlank()) {
            Text(
                text = candidate.previewSnippet,
                style = PicoTheme.typography.bodyTiny,
                color = GlassInkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ============================================================================
// Dynamic Inline Per-Style Quick Controls (placed directly beside the 效果 icon)
// ============================================================================

/**
 * Returns whether [mode] exposes inline quick-access toggles or menus directly beside the `效果` button.
 */
internal fun hasInlineQuickControls(mode: FoliaVisualizerMode, isCompanion: Boolean): Boolean =
    when (mode) {
        FoliaVisualizerMode.STILL -> false
        FoliaVisualizerMode.SONNET -> !isCompanion
        FoliaVisualizerMode.CLADDAGH -> !isCompanion
        FoliaVisualizerMode.MACHI,
        FoliaVisualizerMode.NEBBIA,
        -> !isCompanion
        else -> true
    }

@Composable
private fun QuickToggleChip(
    label: String,
    active: Boolean,
    onToggle: () -> Unit,
) {
    SpatialHoverBackingRow(
        onClick = onToggle,
        active = active,
        activeFill = GlassCyanFill,
        contentPadding = PaddingValues(horizontal = 9.dp),
        modifier = Modifier.height(32.dp),
    ) {
        Text(
            text = label,
            style = PicoTheme.typography.labelSmall.copy(
                fontSize = 11.5.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (active) GlassCyanInk else GlassInkPrimary,
            maxLines = 1,
        )
    }
}

@Composable
private fun QuickMenuChip(
    menuKey: String,
    label: String,
    expandedMenuKey: String?,
    onExpandedMenuKeyChange: (String?) -> Unit,
) {
    val isOpen = expandedMenuKey == menuKey
    SpatialHoverBackingRow(
        onClick = { onExpandedMenuKeyChange(if (isOpen) null else menuKey) },
        active = isOpen,
        activeFill = GlassCyanFill,
        contentPadding = PaddingValues(horizontal = 9.dp),
        modifier = Modifier.height(32.dp),
    ) {
        Text(
            text = "$label ▾",
            style = PicoTheme.typography.labelSmall.copy(
                fontSize = 11.5.sp,
                fontWeight = if (isOpen) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (isOpen) GlassCyanInk else GlassInkPrimary,
            maxLines = 1,
        )
    }
}

/**
 * Compact horizontal row of active-style quick toggles & menu chips anchored right beside the `效果` button.
 */
@Composable
internal fun StyleQuickControlsInlineBar(
    state: PlayerUiState,
    activeMode: FoliaVisualizerMode,
    isCompanion: Boolean,
    expandedMenuKey: String?,
    onExpandedMenuKeyChange: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cfg = state.visualConfig
    val hasActiveModViz = state.visualModsEnabled && !state.activeModVisualizerId.isNullOrBlank()
    AnimatedVisibility(
        visible = !hasActiveModViz && hasInlineQuickControls(activeMode, isCompanion),
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(140)),
        modifier = modifier,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(20.dp)
                    .background(GlassDivider),
            )
            AnimatedContent(
                targetState = activeMode,
                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(110)) },
                label = "styleQuickControlsSwitch",
            ) { mode ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    when (mode) {
                        FoliaVisualizerMode.TUNE -> {
                            QuickMenuChip("tune_char", "角色·${cfg.tuneCharacter.displayName}", expandedMenuKey, onExpandedMenuKeyChange)
                            QuickMenuChip("tune_scene", "远景·${cfg.tuneScene.displayName}", expandedMenuKey, onExpandedMenuKeyChange)
                        }
                        FoliaVisualizerMode.MACHI -> {
                            QuickMenuChip("machi_scene", cfg.machiScene.displayName, expandedMenuKey, onExpandedMenuKeyChange)
                            QuickMenuChip("machi_time", cfg.machiTimeOfDay.displayName, expandedMenuKey, onExpandedMenuKeyChange)
                            QuickMenuChip("machi_weather", cfg.machiWeather.displayName, expandedMenuKey, onExpandedMenuKeyChange)
                            QuickToggleChip("运镜", cfg.machiMotionEnabled) {
                                SpatialPlayerRepository.setMachiMotionEnabled(!cfg.machiMotionEnabled)
                            }
                        }
                        FoliaVisualizerMode.NEBBIA -> {
                            QuickMenuChip("nebbia_scene", cfg.nebbiaScene.displayName, expandedMenuKey, onExpandedMenuKeyChange)
                            QuickMenuChip("nebbia_appear", cfg.nebbiaAppear.displayName, expandedMenuKey, onExpandedMenuKeyChange)
                            QuickMenuChip("nebbia_fade", cfg.nebbiaFade.displayName, expandedMenuKey, onExpandedMenuKeyChange)
                        }
                        FoliaVisualizerMode.MONET -> {
                            QuickToggleChip("画框", cfg.monetShowPortrait) {
                                SpatialPlayerRepository.setMonetShowPortrait(!cfg.monetShowPortrait)
                            }
                            if (cfg.monetShowPortrait) {
                                QuickMenuChip("monet_style", cfg.monetPortraitStyle.displayName, expandedMenuKey, onExpandedMenuKeyChange)
                            }
                            if (!isCompanion) {
                                QuickMenuChip("monet_audio", "波形·${cfg.monetAudioVis.displayName}", expandedMenuKey, onExpandedMenuKeyChange)
                            }
                            QuickToggleChip("镜像", cfg.mirrorLayoutEnabled) {
                                SpatialPlayerRepository.setMirrorLayoutEnabled(!cfg.mirrorLayoutEnabled)
                            }
                        }
                        FoliaVisualizerMode.PENDOLO -> {
                            QuickToggleChip("镜像", cfg.mirrorLayoutEnabled) {
                                SpatialPlayerRepository.setMirrorLayoutEnabled(!cfg.mirrorLayoutEnabled)
                            }
                            QuickToggleChip("俯视", cfg.pendoloHubView) {
                                SpatialPlayerRepository.setPendoloHubView(!cfg.pendoloHubView)
                            }
                        }
                        FoliaVisualizerMode.LUMIERE -> {
                            QuickToggleChip("光迹", cfg.lumiereTrailsEnabled) {
                                SpatialPlayerRepository.setLumiereTrailsEnabled(!cfg.lumiereTrailsEnabled)
                            }
                            QuickMenuChip("lumiere_mix", "光色·${cfg.lumiereColorMix.displayName}", expandedMenuKey, onExpandedMenuKeyChange)
                        }
                        FoliaVisualizerMode.HANABI -> {
                            QuickMenuChip("hanabi_color", "焰色·${cfg.hanabiColorPreset.displayName}", expandedMenuKey, onExpandedMenuKeyChange)
                        }
                        FoliaVisualizerMode.SONNET -> {
                            if (!isCompanion) {
                                QuickToggleChip("引导线", cfg.sonnetShowGuide) {
                                    SpatialPlayerRepository.setSonnetShowGuide(!cfg.sonnetShowGuide)
                                }
                                QuickToggleChip("胶片", cfg.filmPostProcessEnabled) {
                                    SpatialPlayerRepository.setFilmPostProcessEnabled(!cfg.filmPostProcessEnabled)
                                }
                            }
                        }
                        FoliaVisualizerMode.TEMPERA -> {
                            QuickMenuChip("tempera_color", cfg.temperaColorMode.displayName, expandedMenuKey, onExpandedMenuKeyChange)
                            QuickToggleChip("整句", cfg.temperaWholeLine) {
                                SpatialPlayerRepository.setTemperaWholeLine(!cfg.temperaWholeLine)
                            }
                            if (!isCompanion) {
                                QuickToggleChip("胶片", cfg.filmPostProcessEnabled) {
                                    SpatialPlayerRepository.setFilmPostProcessEnabled(!cfg.filmPostProcessEnabled)
                                }
                            }
                        }
                        FoliaVisualizerMode.METAPHOR -> {
                            QuickToggleChip("负片", cfg.metaphorNegative) {
                                SpatialPlayerRepository.setMetaphorNegative(!cfg.metaphorNegative)
                            }
                            QuickToggleChip("反相", cfg.metaphorFlipPaperInk) {
                                SpatialPlayerRepository.setMetaphorFlipPaperInk(!cfg.metaphorFlipPaperInk)
                            }
                            QuickToggleChip("漫墨", cfg.metaphorTransitionsEnabled) {
                                SpatialPlayerRepository.setMetaphorTransitionsEnabled(!cfg.metaphorTransitionsEnabled)
                            }
                        }
                        FoliaVisualizerMode.CLASSIC -> {
                            QuickToggleChip("词旋", cfg.classicWordRotation) {
                                SpatialPlayerRepository.setClassicWordRotation(!cfg.classicWordRotation)
                            }
                            QuickToggleChip("手写", cfg.handwritingEnabled) {
                                SpatialPlayerRepository.setHandwritingEnabled(!cfg.handwritingEnabled)
                            }
                        }
                        FoliaVisualizerMode.PARTITA -> {
                            if (!isCompanion) {
                                QuickToggleChip("引导线", cfg.partitaShowGuideLines) {
                                    SpatialPlayerRepository.setPartitaShowGuideLines(!cfg.partitaShowGuideLines)
                                }
                            }
                            QuickToggleChip("手写", cfg.handwritingEnabled) {
                                SpatialPlayerRepository.setHandwritingEnabled(!cfg.handwritingEnabled)
                            }
                        }
                        FoliaVisualizerMode.CADENZA -> {
                            QuickToggleChip("手写", cfg.handwritingEnabled) {
                                SpatialPlayerRepository.setHandwritingEnabled(!cfg.handwritingEnabled)
                            }
                        }
                        FoliaVisualizerMode.FUME -> {
                            QuickMenuChip("fume_track", cfg.fumeTrackingMode.displayName, expandedMenuKey, onExpandedMenuKeyChange)
                            if (!isCompanion) {
                                QuickToggleChip("裁切符", cfg.fumeShowPrintMarks) {
                                    SpatialPlayerRepository.setFumeShowPrintMarks(!cfg.fumeShowPrintMarks)
                                }
                            }
                            QuickToggleChip("手写", cfg.handwritingEnabled) {
                                SpatialPlayerRepository.setHandwritingEnabled(!cfg.handwritingEnabled)
                            }
                        }
                        FoliaVisualizerMode.TILT -> {
                            QuickMenuChip("tilt_color", cfg.tiltColorPreset.displayName, expandedMenuKey, onExpandedMenuKeyChange)
                        }
                        FoliaVisualizerMode.CLADDAGH -> {
                            if (!isCompanion) {
                                QuickToggleChip("光轴", cfg.claddaghShowAxisLine) {
                                    SpatialPlayerRepository.setCladdaghShowAxisLine(!cfg.claddaghShowAxisLine)
                                }
                            }
                        }
                        FoliaVisualizerMode.CAPPELLA -> {
                            QuickMenuChip("cappella_avatar", "头像·${cfg.cappellaAvatarSource.displayName}", expandedMenuKey, onExpandedMenuKeyChange)
                            QuickToggleChip("表情", cfg.cappellaShowEmoji) {
                                SpatialPlayerRepository.setCappellaShowEmoji(!cfg.cappellaShowEmoji)
                            }
                        }
                        FoliaVisualizerMode.STILL -> Unit
                    }
                }
            }
        }
    }
}

private data class QuickMenuOption(
    val label: String,
    val selected: Boolean,
    val onSelect: () -> Unit,
)

/**
 * Upward-anchored Liquid Glass dropdown popover for inline per-style menu chips.
 */
@Composable
internal fun StyleQuickMenuPopoverOverlay(
    state: PlayerUiState,
    expandedMenuKey: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cfg = state.visualConfig
    val menuData: Pair<String, List<QuickMenuOption>>? = when (expandedMenuKey) {
        "tune_char" -> "调谐律动角色" to TuneCharacterPreset.entries.map { p ->
            QuickMenuOption(p.displayName, cfg.tuneCharacter == p) { SpatialPlayerRepository.setTuneCharacter(p) }
        }
        "tune_scene" -> "调谐远景" to TuneScenePreset.entries.map { p ->
            QuickMenuOption(p.displayName, cfg.tuneScene == p) { SpatialPlayerRepository.setTuneScene(p) }
        }
        "machi_scene" -> "3D 街区场景" to MachiScenePreset.entries.map { p ->
            QuickMenuOption(p.displayName, cfg.machiScene == p) { SpatialPlayerRepository.setMachiScene(p) }
        }
        "machi_time" -> "时段光影" to MachiTimePreset.entries.map { p ->
            QuickMenuOption(p.displayName, cfg.machiTimeOfDay == p) { SpatialPlayerRepository.setMachiTimeOfDay(p) }
        }
        "machi_weather" -> "天气氛围" to MachiWeatherPreset.entries.map { p ->
            QuickMenuOption(p.displayName, cfg.machiWeather == p) { SpatialPlayerRepository.setMachiWeather(p) }
        }
        "nebbia_scene" -> "窗外景致" to NebbiaScenePreset.entries.map { p ->
            QuickMenuOption(p.displayName, cfg.nebbiaScene == p) { SpatialPlayerRepository.setNebbiaScene(p) }
        }
        "nebbia_appear" -> "出现方式" to NebbiaAppearPreset.entries.map { p ->
            QuickMenuOption(p.displayName, cfg.nebbiaAppear == p) { SpatialPlayerRepository.setNebbiaAppear(p) }
        }
        "nebbia_fade" -> "消散方式" to NebbiaFadePreset.entries.map { p ->
            QuickMenuOption(p.displayName, cfg.nebbiaFade == p) { SpatialPlayerRepository.setNebbiaFade(p) }
        }
        "monet_style" -> "肖像画框形态" to MonetPortraitStyle.entries.map { p ->
            QuickMenuOption(p.displayName, cfg.monetPortraitStyle == p) { SpatialPlayerRepository.setMonetPortraitStyle(p) }
        }
        "monet_audio" -> "音频波形" to MonetAudioVisPreset.entries.map { p ->
            QuickMenuOption(p.displayName, cfg.monetAudioVis == p) { SpatialPlayerRepository.setMonetAudioVis(p) }
        }
        "lumiere_mix" -> "光色融合比例" to LumiereColorMixPreset.entries.map { p ->
            QuickMenuOption(p.displayName, cfg.lumiereColorMix == p) { SpatialPlayerRepository.setLumiereColorMix(p) }
        }
        "hanabi_color" -> "烟火色彩模式" to HanabiColorPreset.entries.map { p ->
            QuickMenuOption(p.displayName, cfg.hanabiColorPreset == p) { SpatialPlayerRepository.setHanabiColorPreset(p) }
        }
        "tempera_color" -> "色彩模式" to TemperaColorMode.entries.map { p ->
            QuickMenuOption(p.displayName, cfg.temperaColorMode == p) { SpatialPlayerRepository.setTemperaColorMode(p) }
        }
        "fume_track" -> "镜头追焦" to FumeTrackingMode.entries.map { p ->
            QuickMenuOption(p.displayName, cfg.fumeTrackingMode == p) { SpatialPlayerRepository.setFumeTrackingMode(p) }
        }
        "tilt_color" -> "双色分割方案" to TiltColorPreset.entries.map { p ->
            QuickMenuOption(p.displayName, cfg.tiltColorPreset == p) { SpatialPlayerRepository.setTiltColorPreset(p) }
        }
        "cappella_avatar" -> "对唱头像来源" to CappellaAvatarSource.entries.map { p ->
            QuickMenuOption(p.displayName, cfg.cappellaAvatarSource == p) { SpatialPlayerRepository.setCappellaAvatarSource(p) }
        }
        else -> null
    }

    if (menuData == null) return
    val (title, options) = menuData
    val columns = when {
        options.size <= 2 -> options.size
        options.size == 3 -> 3
        options.size == 4 -> 2
        else -> 3
    }.coerceAtLeast(1)

    Column(
        modifier = modifier
            .widthIn(min = 216.dp, max = 336.dp)
            .liquidGlassBubble(
                shape = QuickMenuPopoverShape,
                cornerRadiusDp = 18.dp,
                denser = true,
                useHardwareMaterial = false,
            )
            .xrConsumePanelBackgroundTap()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = PicoTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = GlassInkPrimary,
            )
            Text(
                text = "✕",
                style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold),
                color = GlassInkSecondary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            options.chunked(columns).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    rowItems.forEach { opt ->
                        PanelTonalPill(
                            label = opt.label,
                            selected = opt.selected,
                            onClick = {
                                opt.onSelect()
                                onDismiss()
                            },
                            height = 28.dp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat((columns - rowItems.size).coerceAtLeast(0)) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun AiThemeEffectsBlock(
    state: PlayerUiState,
    isDark: Boolean,
    includeSongNoteCard: Boolean = true,
    onOpenAiSettings: () -> Unit,
) {
    val context = LocalContext.current
    val aiTheme = state.activeSongAiTheme
    val activeVariant = aiTheme?.let { if (isDark) it.dark else it.light }
    val isBusy = state.aiThemeStatus == AiThemeGenerationStatus.GENERATING ||
        state.aiThemeStatus == AiThemeGenerationStatus.TESTING_CONNECTION
    val isError = state.aiThemeStatus == AiThemeGenerationStatus.ERROR
    var quickEditOpen by remember(aiTheme?.generatedAtMs, isDark) { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AiSparkleGlyph(tint = GlassCyanInk, size = 13.5.dp)
                Text(
                    text = "AI 意境主题",
                    style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = GlassInkPrimary,
                )
            }
            Text(
                text = when {
                    state.aiThemeStatus == AiThemeGenerationStatus.GENERATING -> "生成中…"
                    activeVariant != null && state.aiThemeActiveForCurrentTrack -> activeVariant.name
                    activeVariant != null -> "已缓存"
                    else -> "未生成"
                },
                style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.Medium),
                color = if (activeVariant != null && state.aiThemeActiveForCurrentTrack) GlassCyanInk else GlassInkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (activeVariant != null) {
            val previewShape = RoundedCornerShape(12.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(previewShape)
                    .background(
                        if (state.aiThemeActiveForCurrentTrack) GlassCyanFill.copy(alpha = 0.28f)
                        else GlassChipFill.copy(alpha = 0.42f),
                        previewShape,
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf(
                            activeVariant.backgroundColor,
                            activeVariant.primaryColor,
                            activeVariant.accentColor,
                            activeVariant.secondaryColor,
                        ).forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(parseWebHexColor(hex, GlassCyanDot), CircleShape)
                                    .border(0.6.dp, Color(0x40FFFFFF), CircleShape),
                            )
                        }
                        Text(
                            text = activeVariant.name,
                            style = PicoTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = GlassInkPrimary,
                            maxLines = 1,
                            modifier = Modifier.padding(start = 3.dp),
                        )
                    }
                    Text(
                        text = "词色 ${activeVariant.wordColors.size} · 图标 ${activeVariant.lyricsIcons.size}",
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 9.5.sp)
                            .merge(FoliaTabularNumeralStyle),
                        color = GlassInkSecondary,
                        maxLines = 1,
                    )
                }
                if (activeVariant.description.isNotBlank()) {
                    Text(
                        text = activeVariant.description,
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                        color = GlassInkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PanelTonalPill(
                    label = if (state.aiThemeActiveForCurrentTrack) "已启用" else "启用",
                    selected = state.aiThemeActiveForCurrentTrack,
                    onClick = { SpatialPlayerRepository.setAiThemeActiveForCurrentTrack(!state.aiThemeActiveForCurrentTrack) },
                    height = 28.dp,
                    modifier = Modifier.weight(1f),
                )
                PanelTonalPill(
                    label = if (isBusy) "生成中…" else "重新生成",
                    selected = false,
                    onClick = {
                        if (isBusy) return@PanelTonalPill
                        if (state.aiThemeSettings.apiKey.isBlank()) {
                            onOpenAiSettings()
                        } else {
                            SpatialPlayerRepository.generateAiThemeForCurrentTrack(forceRegenerate = true)
                        }
                    },
                    height = 28.dp,
                    modifier = Modifier.weight(1f),
                )
                PanelTonalPill(
                    label = if (quickEditOpen) "收起微调" else "微调",
                    selected = quickEditOpen,
                    onClick = { quickEditOpen = !quickEditOpen },
                    height = 28.dp,
                    modifier = Modifier.weight(0.75f),
                )
                PanelTonalPill(
                    label = "清除",
                    selected = false,
                    onClick = { SpatialPlayerRepository.deleteAiThemeForCurrentTrack() },
                    height = 28.dp,
                    modifier = Modifier.weight(0.65f),
                )
            }
            if (quickEditOpen) {
                AiThemeQuickEditCard(
                    variant = activeVariant,
                    isDark = isDark,
                    onSave = { name, desc, accent ->
                        SpatialPlayerRepository.updateActiveAiThemeVariant(isDark, name, desc, accent)
                        quickEditOpen = false
                    },
                    onCancel = { quickEditOpen = false },
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PanelTonalPill(
                    label = if (isBusy) "生成中…" else "AI 生成本曲",
                    selected = true,
                    onClick = {
                        if (isBusy) return@PanelTonalPill
                        if (state.aiThemeSettings.apiKey.isBlank()) {
                            onOpenAiSettings()
                        } else {
                            SpatialPlayerRepository.generateAiThemeForCurrentTrack()
                        }
                    },
                    height = 29.dp,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PanelTonalPill(
                label = "复制 Prompt",
                selected = false,
                onClick = {
                    val prompt = SpatialPlayerRepository.buildCurrentTrackAiPrompt()
                    if (prompt.isNullOrBlank()) {
                        SpatialPlayerRepository.showTransientBanner("当前暂无曲目，无法生成提示词")
                    } else if (writeClipboardPlainText(context, "Folia AI Theme Prompt", prompt)) {
                        SpatialPlayerRepository.showTransientBanner("已复制本曲 Prompt，可在电脑 AI 对话中直接粘贴")
                    }
                },
                height = 27.dp,
                modifier = Modifier.weight(1f),
            )
            PanelTonalPill(
                label = "粘贴 JSON",
                selected = false,
                onClick = {
                    val clip = readClipboardPlainText(context)
                    if (clip.isBlank()) {
                        SpatialPlayerRepository.showTransientBanner("剪贴板为空，请先复制 AI 返回的主题 JSON")
                    } else {
                        SpatialPlayerRepository.importAiThemeJsonForCurrentTrack(clip)
                    }
                },
                height = 27.dp,
                modifier = Modifier.weight(1f),
            )
        }

        val statusMsg = state.aiThemeStatusMessage
        if (!statusMsg.isNullOrBlank()) {
            Text(
                text = statusMsg,
                style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                color = if (isError) GlassErrorInk else GlassCyanInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (includeSongNoteCard) {
            // Monet Literary Description Visibility (`auto` / `always` / `hidden`)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "莫奈短句显示",
                    style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = GlassInkPrimary,
                )
                Text(
                    text = state.visualConfig.monetDescriptionMode.displayName,
                    style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold),
                    color = GlassCyanInk,
                )
            }
            PanelSegmentedControl(
                labels = MonetDescriptionMode.entries.map { it.displayName },
                selectedIndex = MonetDescriptionMode.entries.indexOf(state.visualConfig.monetDescriptionMode).coerceAtLeast(0),
                onSelect = { idx -> SpatialPlayerRepository.setMonetDescriptionMode(MonetDescriptionMode.entries[idx]) },
                height = 27.dp,
            )

            val currentTrack = state.currentTrack
            SongNoteEffectsCard(
                trackTitle = currentTrack?.title,
                existingNote = currentTrack?.id?.let { state.songNotes[it] },
                showNoteOnMonet = state.visualConfig.showSongNoteOnMonet,
                onSaveNote = { note, tags -> SpatialPlayerRepository.saveSongNoteForCurrentTrack(note, tags) },
                onDeleteNote = { SpatialPlayerRepository.deleteSongNoteForCurrentTrack() },
                onToggleShowOnMonet = { SpatialPlayerRepository.setShowSongNoteOnMonet(it) },
            )
        }
    }
}

@Composable
internal fun FoliumModPerformanceCard(
    mode: FoliumModPerformanceMode,
    useModalTokens: Boolean = false,
) {
    PanelGroupCard(
        useModalTokens = useModalTokens,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                Text(
                    text = "为社区模组优化性能",
                    style = PicoTheme.typography.bodySmall.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                    color = GlassInkPrimary,
                )
                Text(
                    text = mode.summary,
                    style = PicoTheme.typography.bodyTiny,
                    color = GlassInkSecondary,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Switch(
                checked = mode.isOptimized,
                onCheckedChange = { SpatialPlayerRepository.setOptimizeCommunityModPerformance(it) },
            )
        }
        if (mode.isOptimized) {
            val tiers = FoliumModPerformanceMode.optimizedTiers
            PanelSegmentedControl(
                labels = tiers.map { it.displayName },
                selectedIndex = tiers.indexOf(mode).coerceAtLeast(0),
                onSelect = { idx ->
                    tiers.getOrNull(idx)?.let { SpatialPlayerRepository.setFoliumModPerformanceMode(it) }
                },
                useModalTokens = useModalTokens,
                height = 28.dp,
            )
            Text(
                text = "仅作用于社区视觉模组（动态调整画布倍率、2D 阴影与帧率），切回内置样式自动恢复 2.0× 原生画质",
                style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                color = GlassInkSecondary,
            )
        }
    }
}

@Composable
private fun FoliumModSpatialSurfaceCard(
    modId: String,
    modLabel: String,
    meta: FoliumPicoSpatialMeta?,
    registeredHostBackground: Boolean,
    override: FoliumModSurfaceOverride,
) {
    val allowsBg = FoliumSpatialCapabilityResolver.allowsHostBackground(
        registeredHostBackground = registeredHostBackground,
        meta = meta,
        override = override,
    )
    val allowsCompanion = FoliumSpatialCapabilityResolver.supportsCompanion(
        registeredHostBackground = registeredHostBackground,
        meta = meta,
        override = override,
    )
    val summaryParts = buildList {
        if (meta?.picoOptimized == true) add("PICO 适配")
        meta?.spatialMode?.let { add(it.displayName) }
        meta?.maxDpr?.let { add("DPR 上限 ${"%.2g".format(it)}×") }
        add(if (allowsBg) "立体分层可用" else "全屏独享")
        if (!allowsCompanion) add("仅主舞台")
    }
    PanelGroupCard(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "模组空间层叠 · $modLabel",
                style = PicoTheme.typography.bodySmall.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                color = GlassInkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = summaryParts.joinToString(" · "),
                style = PicoTheme.typography.bodyTiny.merge(FoliaTabularNumeralStyle),
                color = if (meta?.picoOptimized == true) GlassCyanInk else GlassInkSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val modes = FoliumModSurfaceOverride.entries
        PanelSegmentedControl(
            labels = modes.map { it.shortLabel },
            selectedIndex = modes.indexOf(override).coerceAtLeast(0),
            onSelect = { idx ->
                modes.getOrNull(idx)?.let { SpatialPlayerRepository.setFoliumModSurfaceOverride(modId, it) }
            },
            height = 27.dp,
        )
        Text(
            text = "若第三方桌面模组未正确声明透明层，可在此手动切换强制透明或强制全屏独享",
            style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
            color = GlassInkSecondary,
        )
    }
}

@Composable
private fun FoliumModSettingsCard(
    title: String,
    scope: String,
    fields: List<FoliumSettingField>,
    storedParams: Map<String, String>,
) {
    PanelGroupCard(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = GlassInkPrimary,
            )
            PanelTonalPill(
                label = "恢复默认",
                selected = false,
                onClick = { SpatialPlayerRepository.resetFoliumModParams(scope) },
                height = 24.dp,
            )
        }
        fields.forEachIndexed { idx, field ->
            if (idx > 0) PanelInsetDivider()
            val raw = storedParams[field.key] ?: field.defaultValue
            when (field.type) {
                FoliumSettingType.BOOLEAN -> {
                    val checked = raw.equals("true", ignoreCase = true) || raw == "1"
                    VisualizerTuningSwitchRow(
                        title = field.label,
                        subtitle = field.description,
                        checked = checked,
                        onCheckedChange = { next ->
                            SpatialPlayerRepository.setFoliumModParam(scope, field.key, next.toString())
                        },
                    )
                }
                FoliumSettingType.SELECT -> {
                    if (field.options.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(field.label, style = PicoTheme.typography.bodySmall, color = GlassInkSecondary)
                            val selIdx = field.options.indexOfFirst { it.value == raw }.coerceAtLeast(0)
                            PanelSegmentedControl(
                                labels = field.options.map { it.label },
                                selectedIndex = selIdx,
                                onSelect = { i ->
                                    SpatialPlayerRepository.setFoliumModParam(scope, field.key, field.options[i].value)
                                },
                                height = 27.dp,
                            )
                        }
                    }
                }
                FoliumSettingType.COLOR -> {
                    val parsedColor = parseWebHexColor(raw, Color(0xFF7DD3FC))
                    val presetHexes = remember { listOf("#7dd3fc", "#f8fafc", "#fda4af", "#fde047", "#a78bfa", "#34d399") }
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(field.label, style = PicoTheme.typography.bodySmall, color = GlassInkSecondary)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(parsedColor, CircleShape)
                                        .border(0.6.dp, GlassCardBorder, CircleShape),
                                )
                                Text(
                                    text = raw.ifBlank { field.defaultValue }.uppercase(),
                                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                                    color = GlassCyanInk,
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            presetHexes.forEach { hex ->
                                val c = parseWebHexColor(hex, Color.White)
                                val isSel = raw.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(c, CircleShape)
                                        .border(
                                            width = if (isSel) 1.6.dp else 0.6.dp,
                                            color = if (isSel) GlassInkPrimary else GlassCardBorder,
                                            shape = CircleShape,
                                        )
                                        .spatialHoverEffect()
                                        .clickable {
                                            SpatialPlayerRepository.setFoliumModParam(scope, field.key, hex)
                                        },
                                )
                            }
                        }
                    }
                }
                FoliumSettingType.STRING -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(field.label, style = PicoTheme.typography.bodySmall, color = GlassInkSecondary)
                        Text(
                            text = raw.ifBlank { "（空）" },
                            style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                            color = GlassInkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                FoliumSettingType.NUMBER -> {
                    val curVal = (raw.toFloatOrNull() ?: field.defaultValue.toFloatOrNull() ?: field.min)
                        .coerceIn(field.min, field.max)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(field.label, style = PicoTheme.typography.bodySmall, color = GlassInkSecondary)
                            Text(
                                text = "%.2f".format(curVal),
                                style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                    .merge(FoliaTabularNumeralStyle),
                                color = GlassCyanInk,
                            )
                        }
                        Slider(
                            value = curVal,
                            onValueChange = { v ->
                                SpatialPlayerRepository.setFoliumModParam(scope, field.key, "%.2f".format(java.util.Locale.US, v))
                            },
                            valueRange = field.min..field.max,
                            colors = foliaSliderColors(),
                        )
                    }
                }
            }
        }
    }
}
