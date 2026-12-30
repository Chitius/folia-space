package com.example.foliaspatial.p7f3a9c12.ui.spatial

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foliaspatial.p7f3a9c12.model.AiThemeGenerationStatus
import com.example.foliaspatial.p7f3a9c12.model.CappellaAvatarSource
import com.example.foliaspatial.p7f3a9c12.model.FoliumSettingField
import com.example.foliaspatial.p7f3a9c12.model.FoliumSettingType
import com.example.foliaspatial.p7f3a9c12.model.ChromeThemeMode
import com.example.foliaspatial.p7f3a9c12.model.FoliaBackgroundMode
import com.example.foliaspatial.p7f3a9c12.model.FoliaVisualizerMode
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
import com.example.foliaspatial.p7f3a9c12.model.NebbiaAppearPreset
import com.example.foliaspatial.p7f3a9c12.model.NebbiaFadePreset
import com.example.foliaspatial.p7f3a9c12.model.NebbiaScenePreset
import com.example.foliaspatial.p7f3a9c12.model.NomandEffectMode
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
import com.example.foliaspatial.p7f3a9c12.ui.components.CollapseChevronDownGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SearchMagnifierGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.StyleListMenuGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.ThemeSunMoonGlyph
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Slider
import com.pico.spatial.ui.design.Switch
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.foundation.layout.zOffset
import kotlin.math.roundToInt

/**
 * Host surface hosting the single unified [FoliaUnifiedEffectsPanel].
 */
internal enum class EffectsPanelSurface {
    STAGE,
    COMPANION,
    EXPLORE_WALL,
}

private val QuickMenuPopoverShape = RoundedCornerShape(18.dp)

/**
 * XR-tolerant click-outside dismissal catcher with generous `28.dp` hand-pinch drift budget.
 * Never paints a dark scrim or hardware material (avoids PICO OS 6 PXR-HWUI flicker).
 * Designed for root ancestor containers on PICO OS 6 (where `SpatialHitPathBuilder.buildFullPath`
 * walks ancestors of drawn `SpaceRenderNode`s rather than empty sibling `Box`es):
 * runs on bottom-up `PointerEventPass.Main`, so taps handled by any interactive child or absorbed
 * by a floating panel's [xrConsumePanelBackgroundTap] arrive already consumed and never dismiss.
 */
internal fun Modifier.xrOutsideDismissTap(
    enabled: Boolean = true,
    onDismiss: () -> Unit,
): Modifier = composed {
    val focusManager = LocalFocusManager.current
    val latestOnDismiss by rememberUpdatedState(onDismiss)
    this.pointerInput(enabled) {
        if (!enabled) return@pointerInput
        val maxDriftPx = 28.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (down.isConsumed) return@awaitEachGesture
            val downId = down.id
            val startPos = down.position
            var drifted = false
            var upCleanly = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                val change = event.changes.firstOrNull { it.id == downId } ?: break
                if ((change.position - startPos).getDistance() > maxDriftPx) {
                    drifted = true
                }
                if (!change.pressed) {
                    if (!drifted && !change.isConsumed && change.changedToUp()) {
                        change.consume()
                        upCleanly = true
                    }
                    break
                }
                if (change.isConsumed) {
                    drifted = true
                }
            }
            if (upCleanly) {
                focusManager.clearFocus(force = true)
                latestOnDismiss()
            }
        }
    }
}

/**
 * Absorbs bare taps on a floating panel/modal's non-interactive background or padding so they
 * never fall through to an outside-dismiss catcher behind or wrapping the panel, without stealing
 * clicks or drags from child buttons, sliders, switches, text fields, or scrollable lists.
 */
internal fun Modifier.xrConsumePanelBackgroundTap(): Modifier = this.pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val downId = down.id
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            val change = event.changes.firstOrNull { it.id == downId } ?: break
            if (!change.pressed) {
                if (!change.isConsumed) {
                    change.consume()
                }
                break
            }
        }
    }
}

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

@Composable
private fun FoliumModPreviewCardThumb(
    previewUrl: String?,
    modLabel: String,
    modId: String,
    cornerRadius: Dp = 10.dp,
    badgeText: String = "模组",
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

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .clip(CircleShape)
                .background(Color(0x9E0B101C), CircleShape)
                .padding(horizontal = 5.5.dp, vertical = 1.5.dp),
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
    }
}

private fun formatPanelDuration(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%02d:%02d".format(min, sec)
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
    onCloseDrawer: () -> Unit,
) {
    val chrome = LocalFoliaChromePalette.current
    val cfg = state.visualConfig
    val isCompanion = surface == EffectsPanelSurface.COMPANION
    var lyricInputFocused by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1) Visual Lyric Visualizer Gallery (18 modes + registered Folium mod visualizers)
        val activeModVizId = if (state.visualModsEnabled) state.activeModVisualizerId else null
        val activeModViz = state.foliumRegistry.visualizers.firstOrNull { it.fullId == activeModVizId }
        val activeModBgId = if (state.visualModsEnabled) state.activeModBackgroundId else null
        val activeModBg = state.foliumRegistry.backgrounds.firstOrNull { it.fullId == activeModBgId }
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            PanelSectionEyebrow(
                text = "歌词样式",
                trailing = activeModViz?.label ?: activeVisualizerMode.displayName,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FoliaVisualizerMode.entries.chunked(2).forEach { rowModes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowModes.forEach { mode ->
                            val isCompanionDisabled = isCompanion &&
                                (mode == FoliaVisualizerMode.MACHI || mode == FoliaVisualizerMode.NEBBIA)
                            val selected = !isCompanionDisabled && activeModViz == null && activeVisualizerMode == mode
                            val cardShape = RoundedCornerShape(14.dp)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .alpha(if (isCompanionDisabled) 0.38f else 1f)
                                    .clip(cardShape)
                                    .background(
                                        if (selected) chrome.cyanFill.copy(alpha = if (chrome.isDark) 0.58f else 0.75f)
                                        else chrome.cardFill,
                                        cardShape,
                                    )
                                    .border(
                                        width = if (selected) 1.35.dp else 0.6.dp,
                                        color = if (selected) GlassCyanDot else chrome.cardBorder,
                                        shape = cardShape,
                                    )
                                    .then(
                                        if (!isCompanionDisabled) {
                                            Modifier
                                                .spatialHoverEffect()
                                                .clickable { onSelectVisualizer(mode) }
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .padding(5.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f),
                                ) {
                                    StylePreviewThumbnail(
                                        assetKey = visualizerPreviewAssetKey(mode),
                                        contentDescription = mode.displayName,
                                        cornerRadius = 9.dp,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    if (isCompanionDisabled) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xB80B101C), CircleShape)
                                                .padding(horizontal = 5.dp, vertical = 1.5.dp),
                                        ) {
                                            Text(
                                                text = "仅主舞台",
                                                style = PicoTheme.typography.bodyTiny.copy(
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = Color(0xFFE2E8F0),
                                                maxLines = 1,
                                            )
                                        }
                                    } else if (mode.supportsSpatialLayerSplit && (!isCompanion || mode == FoliaVisualizerMode.PENDOLO)) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .clip(CircleShape)
                                                .background(Color(0x9E0B101C), CircleShape)
                                                .padding(horizontal = 5.dp, vertical = 1.5.dp),
                                        ) {
                                            Text(
                                                text = "立体",
                                                style = PicoTheme.typography.bodyTiny.copy(
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = Color(0xFFEAF3FF),
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = mode.displayName,
                                    style = PicoTheme.typography.labelMedium.copy(
                                        fontSize = 13.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (selected) GlassCyanInk else GlassInkPrimary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                )
                            }
                        }
                        repeat(2 - rowModes.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }

                if (state.visualModsEnabled && state.foliumRegistry.visualizers.isNotEmpty()) {
                    PanelSectionEyebrow(text = "模组词效 (Folium)")
                    state.foliumRegistry.visualizers.chunked(2).forEach { rowViz ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowViz.forEach { modViz ->
                                val selected = activeModVizId == modViz.fullId
                                val cardShape = RoundedCornerShape(14.dp)
                                val resolvedPreviewUrl = resolveFoliumModPreviewUrl(
                                    state = state,
                                    modId = modViz.modId,
                                    registeredPreviewUrl = modViz.previewUrl,
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(cardShape)
                                        .background(
                                            if (selected) chrome.cyanFill.copy(alpha = if (chrome.isDark) 0.58f else 0.75f)
                                            else chrome.cardFill,
                                            cardShape,
                                        )
                                        .border(
                                            width = if (selected) 1.35.dp else 0.6.dp,
                                            color = if (selected) GlassCyanDot else chrome.cardBorder,
                                            shape = cardShape,
                                        )
                                        .spatialHoverEffect()
                                        .clickable { onSelectModVisualizer(modViz.fullId) }
                                        .padding(5.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    FoliumModPreviewCardThumb(
                                        previewUrl = resolvedPreviewUrl,
                                        modLabel = modViz.label,
                                        modId = modViz.modId,
                                        cornerRadius = 10.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f),
                                    )
                                    Text(
                                        text = modViz.label,
                                        style = PicoTheme.typography.labelMedium.copy(
                                            fontSize = 13.5.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        ),
                                        color = if (selected) GlassCyanInk else GlassInkPrimary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp),
                                    )
                                }
                            }
                            repeat(2 - rowViz.size) { Spacer(modifier = Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }

        // 2) Background Engine Gallery (disabled cleanly inside transparent Companion window)
        val usesFluidBg = activeVisualizerMode.usesNativeFluidBackdrop(cfg.nebbiaScene)
        Column(
            verticalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.alpha(if (isCompanion) 0.44f else 1f),
        ) {
            PanelSectionEyebrow(
                text = "背景类型",
                trailing = when {
                    isCompanion -> "悬浮歌词透明背景不可选"
                    activeModBg != null -> "模组 · ${activeModBg.label}"
                    !usesFluidBg && activeModViz == null -> "当前样式独享背景"
                    else -> cfg.backgroundMode.displayName
                },
            )
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                FoliaBackgroundMode.entries.chunked(3).forEach { rowBgs ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        rowBgs.forEach { bg ->
                            val selected = !isCompanion && activeModBg == null && cfg.backgroundMode == bg
                            val bgShape = RoundedCornerShape(12.dp)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(bgShape)
                                    .background(
                                        if (selected) chrome.cyanFill.copy(alpha = if (chrome.isDark) 0.58f else 0.75f)
                                        else chrome.cardFill,
                                        bgShape,
                                    )
                                    .border(
                                        width = if (selected) 1.3.dp else 0.6.dp,
                                        color = if (selected) GlassCyanDot else chrome.cardBorder,
                                        shape = bgShape,
                                    )
                                    .then(
                                        if (!isCompanion) {
                                            Modifier
                                                .spatialHoverEffect()
                                                .clickable { SpatialPlayerRepository.setBackgroundMode(bg) }
                                        } else {
                                            Modifier
                                        },
                                    )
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
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (selected) GlassCyanInk else GlassInkSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                        repeat(3 - rowBgs.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }
                if (!isCompanion && state.visualModsEnabled && state.foliumRegistry.backgrounds.isNotEmpty()) {
                    state.foliumRegistry.backgrounds.chunked(3).forEach { rowModBgs ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            rowModBgs.forEach { modBg ->
                                val selected = activeModBgId == modBg.fullId
                                val bgShape = RoundedCornerShape(12.dp)
                                val resolvedPreviewUrl = resolveFoliumModPreviewUrl(
                                    state = state,
                                    modId = modBg.modId,
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(bgShape)
                                        .background(
                                            if (selected) chrome.cyanFill.copy(alpha = if (chrome.isDark) 0.58f else 0.75f)
                                            else chrome.cardFill,
                                            bgShape,
                                        )
                                        .border(
                                            width = if (selected) 1.3.dp else 0.6.dp,
                                            color = if (selected) GlassCyanDot else chrome.cardBorder,
                                            shape = bgShape,
                                        )
                                        .spatialHoverEffect()
                                        .clickable { SpatialPlayerRepository.selectModBackground(modBg.fullId) }
                                        .padding(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    FoliumModPreviewCardThumb(
                                        previewUrl = resolvedPreviewUrl,
                                        modLabel = modBg.label,
                                        modId = modBg.modId,
                                        cornerRadius = 10.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f),
                                    )
                                    Text(
                                        text = modBg.label,
                                        style = PicoTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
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

            if (isCompanion) {
                PanelGroupCard(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = "悬浮歌词使用透明窗口，背景类型仅在主舞台生效",
                        style = PicoTheme.typography.bodyTiny,
                        color = GlassInkSecondary,
                    )
                }
            } else {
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
                            Text("${(cfg.backgroundVibrancy * 100).toInt()}%", style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = GlassCyanInk)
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
        }

        // 3) Active Visualizer Soul Tuning & XR Stereo Depth
        val hasActiveModBg = state.visualModsEnabled && !state.activeModBackgroundId.isNullOrBlank()
        val splitSupported = !hasActiveModBg && if (activeModViz != null) {
            activeModViz.hostBackground
        } else {
            activeVisualizerMode.supportsSpatialLayerSplit
        }
        val depthInt = cfg.zDepthDp.coerceIn(MIN_STAGE_Z_DEPTH_DP, MAX_STAGE_Z_DEPTH_DP).roundToInt()
        val midInt = (depthInt * 0.46f).roundToInt()
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            PanelSectionEyebrow(
                text = "当前词效与立体景深",
                trailing = activeModViz?.label ?: activeVisualizerMode.displayName,
            )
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
            if (!isCompanion && activeModBg != null && activeModBg.settings.isNotEmpty()) {
                FoliumModSettingsCard(
                    title = "${activeModBg.label} · 背景参数",
                    scope = "background:${activeModBg.fullId.removePrefix("mod:")}",
                    fields = activeModBg.settings,
                    storedParams = state.foliumModParams["background:${activeModBg.fullId.removePrefix("mod:")}"].orEmpty(),
                )
            }
            if (!isCompanion && state.visualModsEnabled && state.foliumRegistry.stageLayers.isNotEmpty()) {
                PanelGroupCard(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = "已加载舞台叠加层：${state.foliumRegistry.stageLayers.size} 个（player.stage）",
                        style = PicoTheme.typography.bodyTiny,
                        color = GlassCyanInk,
                    )
                }
            }

            PanelGroupCard(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (isCompanion) {
                    Text(
                        text = "悬浮歌词仅「时计」启用独立立体星盘",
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
                                    "当前「${activeVisualizerMode.displayName}」为一体全屏样式"
                                } else if (activeVisualizerMode == FoliaVisualizerMode.PENDOLO && cfg.pendoloHubView) {
                                    "已启用轮轴俯视视角，自动切换 Web 3D 透视"
                                } else if (cfg.spatialLayeredStage) {
                                    "底幕 0dp · 中景 ${midInt}dp · 歌词 +${depthInt}dp"
                                } else {
                                    "已关闭立体效果，使用平面渲染"
                                },
                                style = PicoTheme.typography.bodyTiny,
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
                                Text("${depthInt} dp", style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = GlassCyanInk)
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
            }
        }

        // 4) Appearance, Palette, Subtitles & Manual Lyric Search
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            PanelSectionEyebrow(text = "外观、配色与字幕", trailing = state.lyricFormatLabel)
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
                        ThemeSunMoonGlyph(
                            isDark = chrome.isDark,
                            tint = GlassCyanInk,
                            size = 13.dp,
                        )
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

                AiThemeEffectsBlock(
                    state = state,
                    isDark = chrome.isDark,
                    onOpenAiSettings = {
                        onCloseDrawer()
                        if (isCompanion) {
                            SpatialPlayerRepository.setSurfaceMode(StudioSurfaceMode.SPATIAL_EXPLORE_WALL)
                            LaunchModeBus.dispatch("restore_main")
                        }
                        LaunchModeBus.dispatch("settings_tab_ai")
                    },
                )

                PanelInsetDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text("自动跟随封面配色", style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = GlassInkPrimary)
                        Text("提取封面高亮色同步注入歌词", style = PicoTheme.typography.bodyTiny, color = GlassInkSecondary)
                    }
                    Switch(
                        checked = cfg.useCoverThemeColors,
                        onCheckedChange = { SpatialPlayerRepository.setUseCoverThemeColors(it) },
                    )
                }

                if (!cfg.useCoverThemeColors) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("固定色调预设", style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold), color = GlassInkSecondary)
                        ThemePaletteId.entries.chunked(2).forEach { rowPals ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                rowPals.forEach { pal ->
                                    val selected = cfg.palette == pal
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(CircleShape)
                                            .background(if (selected) GlassChipActiveFill else GlassChipFill.copy(alpha = 0.62f))
                                            .then(
                                                if (selected) Modifier.border(1.dp, Color(pal.accentHex), CircleShape) else Modifier,
                                            )
                                            .spatialHoverEffect()
                                            .clickable { SpatialPlayerRepository.updateVisualConfig { it.copy(palette = pal) } }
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

                PanelInsetDivider()

                // Manual Lyric Search
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "搜词 / 换源",
                        style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = GlassInkPrimary,
                    )
                    Text(
                        text = when {
                            state.isSearchingLyrics -> "检索中…"
                            state.hasBoundCustomLyric -> "已手动绑定"
                            state.lyricCandidates.isNotEmpty() -> "候选 ${state.lyricCandidates.size} 条"
                            else -> "跨源歌词匹配"
                        },
                        style = PicoTheme.typography.bodyTiny,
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
                        state.lyricCandidates.take(6).forEach { candidate ->
                            LyricCandidateRow(
                                candidate = candidate,
                                onApply = { SpatialPlayerRepository.applyLyricCandidate(candidate) },
                            )
                        }
                    }
                }
            }
        }

        // 5) Timing, Typography, Random Mode & Audio
        val telemetry by SpatialPlayerRepository.telemetry.collectAsState()
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            PanelSectionEyebrow(text = "时间轴、字体与音频")
            PanelGroupCard(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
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
                        style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold),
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

                PanelInsetDivider()

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("歌词字号缩放", style = PicoTheme.typography.bodySmall, color = GlassInkSecondary)
                        Text("${(cfg.lyricsFontScale * 100).toInt()}%", style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = GlassCyanInk)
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

                PanelInsetDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text("每首随机词效", style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = GlassInkPrimary)
                        Text("切歌时自动轮换 18 套视觉引擎", style = PicoTheme.typography.bodyTiny, color = GlassInkSecondary)
                    }
                    Switch(
                        checked = cfg.randomVisualizerPerSong,
                        onCheckedChange = { SpatialPlayerRepository.setRandomVisualizerPerSong(it) },
                    )
                }

                PanelInsetDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (state.isMuted) "应用音量（已静音）" else "应用音量 · ${(state.appVolume * 100).roundToInt()}%",
                        style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = GlassInkPrimary,
                    )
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
                val sleepOpts = remember { listOf(null to "关闭", 15 to "15分", 30 to "30分", 60 to "60分") }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("睡眠定时", style = PicoTheme.typography.bodyTiny, color = GlassInkSecondary)
                    Text(
                        text = state.sleepTimerRemainingMin?.let { "剩余 ${it} 分钟" } ?: "关闭",
                        style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold),
                        color = if (state.sleepTimerRemainingMin != null) GlassCyanInk else GlassInkSecondary,
                    )
                }
                PanelSegmentedControl(
                    labels = sleepOpts.map { it.second },
                    selectedIndex = sleepOpts.indexOfFirst { it.first == state.sleepTimerRemainingMin }.coerceAtLeast(0),
                    onSelect = { idx -> SpatialPlayerRepository.setSleepTimerMinutes(sleepOpts[idx].first) },
                    height = 27.dp,
                )

                PanelInsetDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("实时音频频谱", style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold), color = GlassInkSecondary)
                    Text(telemetry.audioFft.sourceLabel, style = PicoTheme.typography.bodyTiny, color = GlassCyanInk)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().height(28.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    telemetry.spectrum.take(16).forEach { level ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height((level.coerceIn(0.08f, 1f) * 26f).dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(GlassCyanDot.copy(alpha = 0.30f + level.coerceIn(0f, 1f) * 0.65f)),
                        )
                    }
                }
            }
        }

        PanelTonalPill(
            label = "关于 Folia Space V0.1.0 · 致谢与 AGPL-3.0 许可 ↗",
            selected = false,
            onClick = {
                onCloseDrawer()
                if (isCompanion) {
                    LaunchModeBus.dispatch("restore_main")
                }
                LaunchModeBus.dispatch("settings_about")
            },
            height = 32.dp,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
internal fun VisualizerTuningSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = PicoTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = GlassInkPrimary,
            )
            Text(
                text = subtitle,
                style = PicoTheme.typography.bodyTiny,
                color = GlassInkSecondary,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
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
                if (!isCompanion) {
                    VisualizerTuningSwitchRow(
                        title = "肖像画框显隐",
                        subtitle = "在歌词旁侧展示柔和晕影的专辑肖像画框",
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
                }
                VisualizerTuningChipGrid(
                    sectionLabel = "音频波形",
                    items = MonetAudioVisPreset.entries,
                    columns = 3,
                    labelOf = { it.displayName },
                    isSelected = { cfg.monetAudioVis == it },
                    onSelect = { SpatialPlayerRepository.setMonetAudioVis(it) },
                )
                if (!isCompanion) {
                    VisualizerTuningSwitchRow(
                        title = "左右镜像构图",
                        subtitle = "对调印象派柔焦肖像画框与主歌词排布左右位置",
                        checked = cfg.mirrorLayoutEnabled,
                        onCheckedChange = { SpatialPlayerRepository.setMirrorLayoutEnabled(it) },
                    )
                }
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
                    text = formatPanelDuration(candidate.durationMs),
                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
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
                            if (!isCompanion) {
                                QuickToggleChip("画框", cfg.monetShowPortrait) {
                                    SpatialPlayerRepository.setMonetShowPortrait(!cfg.monetShowPortrait)
                                }
                                if (cfg.monetShowPortrait) {
                                    QuickMenuChip("monet_style", cfg.monetPortraitStyle.displayName, expandedMenuKey, onExpandedMenuKeyChange)
                                }
                            }
                            QuickMenuChip("monet_audio", "波形·${cfg.monetAudioVis.displayName}", expandedMenuKey, onExpandedMenuKeyChange)
                            if (!isCompanion) {
                                QuickToggleChip("镜像", cfg.mirrorLayoutEnabled) {
                                    SpatialPlayerRepository.setMirrorLayoutEnabled(!cfg.mirrorLayoutEnabled)
                                }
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
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 9.5.sp),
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
                                style = PicoTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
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
