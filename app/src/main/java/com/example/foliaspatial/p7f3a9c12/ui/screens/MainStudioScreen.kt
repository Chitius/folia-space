package com.example.foliaspatial.p7f3a9c12.ui.screens

import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foliaspatial.p7f3a9c12.model.CappellaAvatarSource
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
import com.example.foliaspatial.p7f3a9c12.model.MonetPortraitStyle
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.NebbiaAppearPreset
import com.example.foliaspatial.p7f3a9c12.model.NebbiaFadePreset
import com.example.foliaspatial.p7f3a9c12.model.NebbiaScenePreset
import com.example.foliaspatial.p7f3a9c12.model.NomandEffectMode
import com.example.foliaspatial.p7f3a9c12.model.PlaybackOrderMode
import com.example.foliaspatial.p7f3a9c12.model.PlayerUiState
import com.example.foliaspatial.p7f3a9c12.model.QrLoginPlatform
import com.example.foliaspatial.p7f3a9c12.model.StudioSurfaceMode
import com.example.foliaspatial.p7f3a9c12.model.TemperaColorMode
import com.example.foliaspatial.p7f3a9c12.model.ThemePaletteId
import com.example.foliaspatial.p7f3a9c12.model.TiltColorPreset
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.model.TuneCharacterPreset
import com.example.foliaspatial.p7f3a9c12.model.TuneScenePreset
import com.example.foliaspatial.p7f3a9c12.platform.LaunchModeBus
import com.example.foliaspatial.p7f3a9c12.player.SpatialPlayerRepository
import com.example.foliaspatial.p7f3a9c12.ui.components.EyeHideGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.FloatingLyricsGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.HeartGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.PlayPauseGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.PlaybackOrderGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SearchMagnifierGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SkipGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SpatialStereoDepthGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.StyleListMenuGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.ThemeSunMoonGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.TimelineSeekGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.VolumeSpeakerGlyph
import com.example.foliaspatial.p7f3a9c12.ui.spatial.EffectsPanelSurface
import com.example.foliaspatial.p7f3a9c12.ui.spatial.FoliaUnifiedEffectsPanel
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassAmberBorder
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassAmberFill
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassAmberInk
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassCardBorder
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassCardFill
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassChipActiveFill
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassChipBorder
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassChipFill
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassCyanBorder
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassCyanDot
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassCyanFill
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassCyanInk
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassDivider
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassInkPrimary
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassInkSecondary
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassInputBg
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassNavChipBorder
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassNavChipFill
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassPlayButtonBorder
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassPlayButtonFill
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassPlayButtonIcon
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassNavInk
import com.example.foliaspatial.p7f3a9c12.ui.spatial.HanabiNightSkyBackdrop
import com.example.foliaspatial.p7f3a9c12.ui.spatial.LocalFoliaChromePalette
import com.example.foliaspatial.p7f3a9c12.ui.spatial.NativeCoverFluidBackdrop
import com.example.foliaspatial.p7f3a9c12.ui.spatial.PanelGroupCard
import com.example.foliaspatial.p7f3a9c12.ui.spatial.PanelInsetDivider
import com.example.foliaspatial.p7f3a9c12.ui.spatial.PanelSectionEyebrow
import com.example.foliaspatial.p7f3a9c12.ui.spatial.PanelSegmentedControl
import com.example.foliaspatial.p7f3a9c12.ui.spatial.PanelTonalPill
import com.example.foliaspatial.p7f3a9c12.ui.spatial.ProvideFoliaChromeTheme
import com.example.foliaspatial.p7f3a9c12.ui.spatial.SpatialBravaisExploreView
import com.example.foliaspatial.p7f3a9c12.ui.spatial.SpatialCoverImage
import com.example.foliaspatial.p7f3a9c12.ui.spatial.SpatialDwellTooltipPill
import com.example.foliaspatial.p7f3a9c12.ui.spatial.SpatialHoverVolumePopover
import com.example.foliaspatial.p7f3a9c12.ui.spatial.SpatialHoverBackingBox
import com.example.foliaspatial.p7f3a9c12.ui.spatial.SpatialHoverBackingRow
import com.example.foliaspatial.p7f3a9c12.ui.spatial.SpatialMidgroundFocalLayer
import com.example.foliaspatial.p7f3a9c12.ui.spatial.SpatialPlayPauseCircleButton
import com.example.foliaspatial.p7f3a9c12.ui.spatial.StillQuietVignetteBackdrop
import com.example.foliaspatial.p7f3a9c12.ui.spatial.StylePreviewThumbnail
import com.example.foliaspatial.p7f3a9c12.ui.spatial.StyleQuickControlsInlineBar
import com.example.foliaspatial.p7f3a9c12.ui.spatial.StyleQuickMenuPopoverOverlay
import com.example.foliaspatial.p7f3a9c12.ui.spatial.backgroundPreviewAssetKey
import com.example.foliaspatial.p7f3a9c12.ui.spatial.foliaSliderColors
import com.example.foliaspatial.p7f3a9c12.ui.spatial.lerpBravaisChromeZ
import com.example.foliaspatial.p7f3a9c12.ui.spatial.liquidGlassBubble
import com.example.foliaspatial.p7f3a9c12.ui.spatial.liquidGlassInputColors
import com.example.foliaspatial.p7f3a9c12.ui.spatial.liquidGlassNavBubble
import com.example.foliaspatial.p7f3a9c12.ui.spatial.readClipboardPlainText
import com.example.foliaspatial.p7f3a9c12.ui.spatial.rememberCoverFluidPalette
import com.example.foliaspatial.p7f3a9c12.ui.spatial.requestHomeSettingsTab
import com.example.foliaspatial.p7f3a9c12.ui.spatial.visualizerPreviewAssetKey
import com.example.foliaspatial.p7f3a9c12.ui.spatial.xrConsumePanelBackgroundTap
import com.example.foliaspatial.p7f3a9c12.ui.spatial.xrOutsideDismissTap
import com.example.foliaspatial.p7f3a9c12.ui.web.FoliaWebCanvas
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.ListItem
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.SearchField
import com.pico.spatial.ui.design.Slider
import com.pico.spatial.ui.design.Switch
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.TextField
import com.pico.spatial.ui.foundation.hover.SpatialHoverEffectGroup
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.foundation.hover.spatialHoverEffectGroup
import com.pico.spatial.ui.foundation.hover.tween as hoverTween
import com.pico.spatial.ui.foundation.layout.zOffset
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

const val COMPANION_WINDOW_ID = "CompanionLyrics"
private const val STAGE_FRUSTUM_DISTANCE_DP = 1080f

private enum class StageBackdropSlot {
    NONE,
    FLUID,
    HANABI_SKY,
    STILL_VIGNETTE,
}

private val StageProviders = listOf(
    "netease" to "网易云",
    "qq" to "QQ音乐",
    "bodian" to "波点",
    "kugou" to "酷狗",
)

@Composable
private fun StageProviderChips(
    selectedProvider: String,
    onSelect: (String) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        StageProviders.forEach { (id, label) ->
            val sel = selectedProvider.equals(id, ignoreCase = true)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (sel) GlassCyanFill else GlassChipFill)
                    .border(
                        1.dp,
                        if (sel) GlassCyanBorder else GlassChipBorder,
                        CircleShape,
                    )
                    .clickable { onSelect(id) }
                    .padding(vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = PicoTheme.typography.labelSmall.copy(
                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (sel) GlassCyanInk else GlassInkSecondary,
                )
            }
        }
    }
}

/**
 * Main FoliaSpatial Studio Hub:
 * - Surface 1: Infinite 2D Bravais Lattice Wall (`SpatialBravaisExploreView`)
 * - Surface 2: Authentic `folia-major` (v0.8.4) Web visualizer stage pinned at `z = 0.dp`
 *   with `transparent = false` so ALL 5 WebGL dynamic fluid backgrounds stay 100% reactive
 *   and `uni_render` write-fence drops / lyric jitter are eliminated.
 * - Framed visualizers optionally mount `SpatialForegroundStereoLayer` strictly inside the
 *   central lyric stage bounds (`z = 0.55x / 1.0x`) for crisp binocular parallax without
 *   window-edge clipping.
 * - Top Bar, Bottom Capsule, Status Banner, and Right Settings Drawer sit in dedicated
 *   non-overlapping gutters with unified Light Liquid Glass Bubble styling and a fixed
 *   resting Z depth (`14.dp`) that NEVER moves when adjusting the lyric depth slider.
 */
@Composable
fun MainStudioScreen(modifier: Modifier = Modifier) {
    val state by SpatialPlayerRepository.state.collectAsState()
    val navigator = LocalSpatialNavigator.current
    val scope = rememberCoroutineScope()
    var panelOpen by remember { mutableStateOf(false) }
    var panelTab by remember { mutableIntStateOf(0) } // 0: 词效, 1: 队列与曲库, 2: 桥接
    var timelinePopoverOpen by remember { mutableStateOf(false) }
    var stageQuickMenuKey by remember { mutableStateOf<String?>(null) }
    var handingOffToCompanion by remember { mutableStateOf(false) }
    var stageReturnNonce by remember { mutableIntStateOf(0) }
    var prevSurfaceMode by remember { mutableStateOf(state.surfaceMode) }
    val homePanState = remember { mutableStateOf(Offset.Zero) }

    remember(state.surfaceMode) {
        if (prevSurfaceMode == StudioSurfaceMode.ORIGINAL_PLAYER_STAGE &&
            state.surfaceMode == StudioSurfaceMode.SPATIAL_EXPLORE_WALL
        ) {
            stageReturnNonce += 1
        }
        prevSurfaceMode = state.surfaceMode
    }

    val chromeForceHidden by LaunchModeBus.chromeForceHidden.collectAsState()

    // Track Main Studio mount lifecycle for single-WebGL companion handoff
    DisposableEffect(Unit) {
        LaunchModeBus.setMainStudioMounted(true)
        onDispose {
            LaunchModeBus.setMainStudioMounted(false)
        }
    }

    val enterCompanion: () -> Unit = {
        scope.launch {
            panelOpen = false
            timelinePopoverOpen = false
            stageQuickMenuKey = null
            LaunchModeBus.setChromeForceHidden(null)
            handingOffToCompanion = true
            delay(100L)
            if (!LaunchModeBus.isCompanionMounted.value) {
                navigator.openWindowContainer(COMPANION_WINDOW_ID, tag = "companion")
                repeat(24) {
                    if (LaunchModeBus.isCompanionMounted.value) return@repeat
                    delay(50L)
                }
                delay(120L)
            }
            if (LaunchModeBus.isCompanionMounted.value) {
                Log.i("FoliaNav", "Companion mounted -> closing FoliaMainStudio container")
                navigator.closeWindowContainer()
            } else {
                Log.w("FoliaNav", "Companion did not report mounted in time; keeping FoliaMainStudio open")
                handingOffToCompanion = false
            }
        }
    }

    val handleNavCommand: (String) -> Unit = { mode ->
        when (mode) {
            "companion" -> enterCompanion()
            "panel_open" -> {
                timelinePopoverOpen = false
                panelOpen = true
            }
            "panel_close" -> panelOpen = false
            "panel_themes", "tab_studio" -> {
                timelinePopoverOpen = false
                panelOpen = true
                panelTab = 0
            }
            "panel_library", "tab_library" -> {
                timelinePopoverOpen = false
                panelOpen = true
                panelTab = 1
            }
            "panel_bridge", "tab_bridge" -> {
                timelinePopoverOpen = false
                panelOpen = true
                panelTab = 2
            }
            "tab_stage" -> panelOpen = false
            "timeline_open" -> {
                panelOpen = false
                timelinePopoverOpen = true
            }
            "timeline_close" -> timelinePopoverOpen = false
            "timeline_toggle" -> {
                val next = !timelinePopoverOpen
                if (next) panelOpen = false
                timelinePopoverOpen = next
            }
            "settings_open", "settings_toggle", "qr_qq", "qr_kugou", "qr_netease" -> {
                panelOpen = false
                timelinePopoverOpen = false
                stageQuickMenuKey = null
            }
            "settings_tab_0", "settings_tab_1", "settings_tab_2", "settings_tab_3", "settings_tab_4", "settings_tab_ai", "settings_about" -> {
                val targetTab = when (mode) {
                    "settings_tab_0" -> 0
                    "settings_tab_1" -> 1
                    "settings_tab_2", "settings_tab_ai" -> 2
                    "settings_tab_3" -> 3
                    else -> 4
                }
                requestHomeSettingsTab(targetTab)
                if (mode == "settings_about" || mode == "settings_tab_ai") {
                    panelOpen = false
                    timelinePopoverOpen = false
                    stageQuickMenuKey = null
                    SpatialPlayerRepository.closeExpandedTile()
                    SpatialPlayerRepository.setSurfaceMode(StudioSurfaceMode.SPATIAL_EXPLORE_WALL)
                    scope.launch {
                        delay(60L)
                        LaunchModeBus.dispatch("settings_open")
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        LaunchModeBus.consumeInitialMode()?.let { initial ->
            delay(250L)
            handleNavCommand(initial)
        }
    }

    LaunchedEffect(Unit) {
        LaunchModeBus.commands.collect { mode ->
            handleNavCommand(mode)
        }
    }

    val showChrome = chromeForceHidden != true
    val isExploreWall = state.surfaceMode == StudioSurfaceMode.SPATIAL_EXPLORE_WALL
    val hasActiveModViz = state.visualModsEnabled && !state.activeModVisualizerId.isNullOrBlank()
    val hasActiveModBg = state.visualModsEnabled && !state.activeModBackgroundId.isNullOrBlank()
    val activeModVizAllowsHostBg = state.foliumRegistry.visualizers
        .firstOrNull { it.fullId == state.activeModVisualizerId }
        ?.hostBackground ?: true
    val isSpatialSplitEffective = state.visualConfig.isSpatialSplitEffective(
        hasActiveModViz = hasActiveModViz,
        activeModVizAllowsHostBg = activeModVizAllowsHostBg,
        hasActiveModBg = hasActiveModBg,
    )
    val usesNativeFluid = state.visualConfig.visualizerMode.usesNativeFluidBackdrop(state.visualConfig.nebbiaScene)
    val usesDedicatedPlane0 = state.visualConfig.visualizerMode.usesDedicatedStagePlane0Backdrop()
    val hasStatusBanner = !state.statusBanner.isNullOrBlank()

    LaunchedEffect(state.surfaceMode) {
        panelOpen = false
        timelinePopoverOpen = false
        stageQuickMenuKey = null
    }
    LaunchedEffect(showChrome, panelOpen, isExploreWall, timelinePopoverOpen, state.visualConfig.visualizerMode) {
        if (!showChrome || panelOpen || isExploreWall) {
            timelinePopoverOpen = false
            stageQuickMenuKey = null
        } else if (timelinePopoverOpen) {
            stageQuickMenuKey = null
        }
    }
    LaunchedEffect(state.visualConfig.visualizerMode, state.activeModVisualizerId) {
        stageQuickMenuKey = null
    }

    val stageRevealProgress by animateFloatAsState(
        targetValue = if (isExploreWall) 0f else 1f,
        animationSpec = tween(durationMillis = 260),
        label = "stageRevealProgress",
    )
    val stageVisible = !isExploreWall || stageRevealProgress > 0.01f

    val animatedStageDepthDp by animateFloatAsState(
        targetValue = if (!isExploreWall && isSpatialSplitEffective) {
            state.visualConfig.zDepthDp.coerceIn(MIN_STAGE_Z_DEPTH_DP, MAX_STAGE_Z_DEPTH_DP)
        } else {
            0f
        },
        animationSpec = tween(durationMillis = 280),
        label = "stageDepthDp",
    )
    val latestExploreWall by rememberUpdatedState(isExploreWall)
    val latestStageDepthDp by rememberUpdatedState(animatedStageDepthDp)
    val latestMidDepthFraction by rememberUpdatedState(
        if (state.visualConfig.visualizerMode == FoliaVisualizerMode.PENDOLO) 0.54f else 0.46f,
    )
    val webStageZMod = remember {
        Modifier.zOffset { if (latestExploreWall) 0f else latestStageDepthDp.dp.toPx() }
    }

    // Smooth 0..1 stereo-on progress driven ONLY by whether 立体效果 is active (never by zDepthDp slider value!).
    val stageChromeStereoProgress by animateFloatAsState(
        targetValue = if (!isExploreWall && isSpatialSplitEffective) 1f else 0f,
        animationSpec = tween(durationMillis = 280),
        label = "stageChromeStereoProgress",
    )
    val latestStageChromeStereo by rememberUpdatedState(stageChromeStereoProgress)
    // Almost flush (3.5.dp) with the flat stage when 立体效果 is OFF; fixed 46.dp when ON (independent of zDepthDp).
    val fixedStageChromeZMod = remember {
        Modifier.zOffset { lerpBravaisChromeZ(3.5f, 46f, latestStageChromeStereo).dp.toPx() }
    }
    // Subtle Z depth for the Pure-Music Stage Emblem (pointerInput passthrough).
    val pureMusicEmblemZMod = remember {
        Modifier.zOffset { lerpBravaisChromeZ(2f, 26f, latestStageChromeStereo).dp.toPx() }
    }
    // Elevated Z depth for the floating Lyric Timeline Seek Popover above the Stage chrome.
    val timelinePopoverZMod = remember {
        Modifier.zOffset { lerpBravaisChromeZ(10f, 60f, latestStageChromeStereo).dp.toPx() }
    }

    // Non-overlapping stage gutters kept strictly invariant across `showChrome` and transient status
    // toasts so hiding/showing UI NEVER resizes WebView or triggers a ResizeObserver layout jump.
    // Symmetric 54.dp horizontal spatial runway lets out-of-frame stereo midground elements (such as
    // Pendolo's 360° clockwork outer teeth) step ~18..22.dp outside the rounded stage border into XR space
    // while keeping ample safety clearance inside the WindowContainer bounds!
    val stageTopPad = 30.dp
    val stageBottomPad = 84.dp
    val stageStartPad = 54.dp
    val stageEndPad = if (panelOpen) 426.dp else 54.dp

    val stageDaylight = state.visualConfig.resolveStageDaylight()
    val stageFrameBorderColor = if (stageDaylight) Color(0x280F172A) else Color(0x38FFFFFF)
    val coverFluidPalette = rememberCoverFluidPalette(
        coverUrl = state.currentTrack?.coverUrl,
        fallback = state.visualConfig.palette,
        useCoverThemeColors = state.visualConfig.useCoverThemeColors,
        isDaylight = stageDaylight,
        aiThemeOverride = state.activeSongAiTheme?.takeIf { state.aiThemeActiveForCurrentTrack },
    )

    ProvideFoliaChromeTheme(
        mode = state.visualConfig.chromeThemeMode,
        isStageOrCompanion = state.surfaceMode == StudioSurfaceMode.ORIGINAL_PLAYER_STAGE,
    ) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .xrOutsideDismissTap(
                enabled = panelOpen || timelinePopoverOpen || stageQuickMenuKey != null,
            ) {
                panelOpen = false
                timelinePopoverOpen = false
                stageQuickMenuKey = null
            }
            .pointerInput(isExploreWall) {
                if (!isExploreWall) {
                    awaitPointerEventScope {
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            if (ev.changes.any { it.pressed }) {
                                LaunchModeBus.markMainWindowActive()
                                LaunchModeBus.clearChromeOverrideOnTouch()
                            }
                        }
                    }
                }
            },
    ) {
        val windowWidthDp = maxWidth.value
        val windowHeightDp = maxHeight.value
        val liveStageWidthDp = (windowWidthDp - stageStartPad.value - stageEndPad.value).coerceAtLeast(320f)
        val liveStageHeightDp = (windowHeightDp - stageTopPad.value - stageBottomPad.value).coerceAtLeast(240f)
        val frustumScale = ((STAGE_FRUSTUM_DISTANCE_DP - animatedStageDepthDp) / STAGE_FRUSTUM_DISTANCE_DP)
            .coerceIn(0.94f, 1f)

        // Plane 0 & Plane 1 host inside padded stage bounds (native Compose nodes never suffer AndroidViewHolder double-offset).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = stageStartPad,
                    top = stageTopPad,
                    end = stageEndPad,
                    bottom = stageBottomPad,
                )
                .graphicsLayer {
                    alpha = stageRevealProgress
                    val scale = 0.965f + 0.035f * stageRevealProgress
                    scaleX = scale
                    scaleY = scale
                },
        ) {
            // Plane 0 (z = 0.dp): Authoritative stage backdrop matching Desktop ownership across BOTH stereo ON & OFF.
            val backdropSlot = when {
                !stageVisible || hasActiveModBg -> StageBackdropSlot.NONE
                hasActiveModViz -> if (activeModVizAllowsHostBg) StageBackdropSlot.FLUID else StageBackdropSlot.NONE
                usesNativeFluid || usesDedicatedPlane0 -> when (state.visualConfig.visualizerMode) {
                    FoliaVisualizerMode.HANABI -> StageBackdropSlot.HANABI_SKY
                    FoliaVisualizerMode.STILL -> StageBackdropSlot.STILL_VIGNETTE
                    else -> StageBackdropSlot.FLUID
                }
                else -> StageBackdropSlot.NONE
            }
            if (stageVisible) {
                // Keep NativeCoverFluidBackdrop mounted & EGL/shader warm across non-fluid mode switches
                // (TUNE, MACHI, HANABI, STILL) to eliminate EGL14 teardown/recompile stalls and ANRs.
                val fluidAlpha by animateFloatAsState(
                    targetValue = if (backdropSlot == StageBackdropSlot.FLUID) 1f else 0f,
                    animationSpec = tween(durationMillis = 320),
                    label = "fluidSlotAlpha",
                )
                val fluidPaused = backdropSlot != StageBackdropSlot.FLUID && fluidAlpha <= 0.01f
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(26.dp)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = fluidAlpha }
                            .then(
                                if (fluidAlpha > 0.01f) {
                                    Modifier.border(1.dp, stageFrameBorderColor, RoundedCornerShape(26.dp))
                                } else {
                                    Modifier
                                },
                            ),
                    ) {
                        NativeCoverFluidBackdrop(
                            palette = coverFluidPalette,
                            coverUrl = state.currentTrack?.coverUrl,
                            backgroundMode = state.visualConfig.backgroundMode,
                            latentDisplayMode = state.visualConfig.latentDisplayMode,
                            nomandEffectMode = state.visualConfig.nomandEffectMode,
                            nomandOriginalColors = state.visualConfig.nomandOriginalColors,
                            soraBlank = state.visualConfig.soraBlank,
                            vibrancy = state.visualConfig.backgroundVibrancy,
                            isPlaying = state.isPlaying,
                            paused = fluidPaused,
                            heavyForegroundShader = !isExploreWall && (
                                state.visualConfig.visualizerMode == FoliaVisualizerMode.LUMIERE ||
                                    state.visualConfig.visualizerMode == FoliaVisualizerMode.SONNET ||
                                    state.visualConfig.visualizerMode == FoliaVisualizerMode.TEMPERA ||
                                    state.visualConfig.visualizerMode == FoliaVisualizerMode.METAPHOR
                                ),
                            stereo3dBackdrop = isSpatialSplitEffective,
                            stereoDepthDp = animatedStageDepthDp,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    Crossfade(
                        targetState = backdropSlot,
                        animationSpec = tween(durationMillis = 320),
                        label = "stageNonFluidPlane0Crossfade",
                        modifier = Modifier.fillMaxSize(),
                    ) { slot ->
                        when (slot) {
                            StageBackdropSlot.HANABI_SKY -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .border(1.dp, Color(0x38FFFFFF), RoundedCornerShape(26.dp)),
                                ) {
                                    HanabiNightSkyBackdrop(
                                        accentColor = coverFluidPalette.accent,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                            StageBackdropSlot.STILL_VIGNETTE -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .border(1.dp, stageFrameBorderColor, RoundedCornerShape(26.dp)),
                                ) {
                                    StillQuietVignetteBackdrop(
                                        palette = coverFluidPalette,
                                        isDaylight = stageDaylight,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                            else -> Box(modifier = Modifier.fillMaxSize())
                        }
                    }
                }
            }

            // Plane 1 (z = +0.46x / +0.54x): Out-of-frame XR stereo midground focal layer
            if (stageVisible && isSpatialSplitEffective && !hasActiveModViz) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val midZ = if (latestExploreWall) 0f else latestStageDepthDp * latestMidDepthFraction
                            val midFrustumScale = ((STAGE_FRUSTUM_DISTANCE_DP - midZ) / STAGE_FRUSTUM_DISTANCE_DP)
                                .coerceIn(0.94f, 1f)
                            scaleX = midFrustumScale
                            scaleY = midFrustumScale
                        },
                ) {
                    SpatialMidgroundFocalLayer(
                        visualizerMode = state.visualConfig.visualizerMode,
                        palette = coverFluidPalette,
                        coverUrl = state.currentTrack?.coverUrl,
                        trackTitle = state.currentTrack?.title.orEmpty(),
                        trackArtist = state.currentTrack?.artist.orEmpty(),
                        accentHex = state.currentTrack?.paletteHint?.accentHex ?: state.visualConfig.palette.accentHex,
                        midZDp = (animatedStageDepthDp * 0.46f).dp,
                        mirrorLayout = state.visualConfig.mirrorLayoutEnabled,
                        rightOutOfFrameAllowed = !panelOpen,
                        viewportWindowWidthDp = windowWidthDp.dp,
                        monetPortraitStyle = state.visualConfig.monetPortraitStyle,
                        hanabiColorPreset = state.visualConfig.hanabiColorPreset,
                        fumeShowPrintMarks = state.visualConfig.fumeShowPrintMarks,
                        claddaghShowAxisLine = state.visualConfig.claddaghShowAxisLine,
                        monetShowPortrait = state.visualConfig.monetShowPortrait,
                        isPlaying = state.isPlaying && !state.isAudioBuffering,
                        animationIntensity = state.visualConfig.animationIntensity,
                        activeLineIndex = state.activeLyric.activeLineIndex,
                        activeAgentId = state.parsedLyrics.getOrNull(state.activeLyric.activeLineIndex)?.agentId,
                        trackSeed = state.currentTrack?.id.orEmpty(),
                        telemetryFlow = SpatialPlayerRepository.telemetry,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        // Plane 2: Root-anchored `(0, 0)` `FoliaWebCanvas` (`AndroidViewHolder mLeft=0, mTop=0`).
        // Stage framing, border-radius, reveal alpha, and perspective frustum scale are applied inside CSS `#root`
        // so PICO OS 6 `PXR-HWUI` NEVER double-applies ancestor padding when `zOffset > 0`!
        val webTransparent = usesNativeFluid || usesDedicatedPlane0 ||
            (state.visualModsEnabled && (!state.activeModVisualizerId.isNullOrBlank() || !state.activeModBackgroundId.isNullOrBlank()))
        FoliaWebCanvas(
            state = state,
            transparent = webTransparent,
            spatialSplitDecor = isSpatialSplitEffective && !(state.visualModsEnabled && !state.activeModVisualizerId.isNullOrBlank()),
            edgeFeatherMask = false,
            coverPalette = coverFluidPalette,
            hostPaused = isExploreWall || handingOffToCompanion,
            prewarmInBackground = true,
            isCompanion = false,
            chromeVisible = showChrome,
            stageWidthDp = liveStageWidthDp,
            stageHeightDp = liveStageHeightDp,
            rightOutOfFrameAllowed = !panelOpen,
            windowWidthDp = windowWidthDp,
            windowHeightDp = windowHeightDp,
            stageStartDp = stageStartPad.value,
            stageTopDp = stageTopPad.value,
            stageEndDp = stageEndPad.value,
            stageBottomDp = stageBottomPad.value,
            stageRevealAlpha = if (isExploreWall) 0f else stageRevealProgress,
            frustumScale = frustumScale,
            onStageTouchDown = {
                if (panelOpen) panelOpen = false
                if (timelinePopoverOpen) timelinePopoverOpen = false
                if (stageQuickMenuKey != null) stageQuickMenuKey = null
            },
            modifier = Modifier
                .fillMaxSize()
                .then(webStageZMod)
                .alpha(if (isExploreWall && stageRevealProgress <= 0.001f) 0f else 1f),
        )

        // Pure-Music centered translucent Liquid Glass emblem (Z = 18.dp, pointerInput passthrough)
        AnimatedVisibility(
            visible = !isExploreWall && state.isPureMusicTrack,
            enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.96f, animationSpec = tween(240)),
            exit = fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(end = if (panelOpen) 398.dp else 0.dp)
                .then(pureMusicEmblemZMod),
        ) {
            PureMusicStageEmblem(track = state.currentTrack)
        }

        // Surface 1: Borderless Infinite Bravais Constellation Explore Wall
        AnimatedVisibility(
            visible = isExploreWall,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(220)) + scaleOut(targetScale = 1.025f, animationSpec = tween(240)),
            modifier = Modifier.fillMaxSize(),
        ) {
            SpatialBravaisExploreView(
                state = state,
                onSelectSource = remember { { SpatialPlayerRepository.selectSource(it) } },
                onSelectCategory = remember { { SpatialPlayerRepository.selectExploreCategory(it) } },
                onToggleDisplayMode = remember { { SpatialPlayerRepository.toggleBravaisDisplayMode() } },
                onRefreshExplore = remember { { SpatialPlayerRepository.refreshExploreWall() } },
                onSearchQueryChange = remember { { SpatialPlayerRepository.updateSearchQuery(it) } },
                onSearchSubmit = remember { { SpatialPlayerRepository.performSearch() } },
                onOpenTile = remember { { SpatialPlayerRepository.openPlaylistTile(it) } },
                onCloseExpandedTile = remember { { SpatialPlayerRepository.closeExpandedTile() } },
                onPlayTrack = remember { { SpatialPlayerRepository.playTrack(it, autoStart = true, morphToStage = true) } },
                onPlayCollectionTrack = remember { { SpatialPlayerRepository.playTrackInCollection(it) } },
                onPlayAllExpanded = remember { { SpatialPlayerRepository.playAllFromExpandedTile(morphToStage = false) } },
                onShufflePlayExpanded = remember { { SpatialPlayerRepository.shufflePlayFromExpandedTile(morphToStage = false) } },
                onAppendExpandedToQueue = remember {
                    {
                        val cur = SpatialPlayerRepository.state.value
                        val list = cur.expandedTileTracks.ifEmpty { cur.expandedTile?.preloadedTracks.orEmpty() }
                        SpatialPlayerRepository.appendTracksToQueue(
                            list,
                            cur.expandedTile?.title ?: "当前歌单",
                            originTile = cur.expandedTile,
                        )
                    }
                },
                onPinTile = remember { { SpatialPlayerRepository.pinTileToDesk(it) } },
                onOpenQrLogin = remember { { SpatialPlayerRepository.openQrLogin(it) } },
                onSwitchPlatformQr = remember { { SpatialPlayerRepository.openQrLogin(it) } },
                onSubmitManualCookie = remember { { platform, cookie -> SpatialPlayerRepository.applyManualPlatformCookie(platform, cookie) } },
                onCloseQrLogin = remember { { SpatialPlayerRepository.closeQrLogin() } },
                onTogglePlayPause = remember { { SpatialPlayerRepository.togglePlayPause() } },
                onPrevTrack = remember { { SpatialPlayerRepository.prevTrack() } },
                onNextTrack = remember { { SpatialPlayerRepository.nextTrack() } },
                onCyclePlaybackOrder = remember { { SpatialPlayerRepository.cyclePlaybackOrderMode() } },
                onPlayQueueTrack = remember { { SpatialPlayerRepository.playFromQueue(it, morphToStage = false) } },
                onRemoveQueueTrack = remember { { SpatialPlayerRepository.removeFromQueue(it) } },
                onEnterPlayerStage = remember { { SpatialPlayerRepository.setSurfaceMode(StudioSurfaceMode.ORIGINAL_PLAYER_STAGE) } },
                onEnterCompanion = enterCompanion,
                effectsPanelOpen = panelOpen,
                onToggleEffectsPanel = { panelOpen = !panelOpen },
                stageReturnNonce = stageReturnNonce,
                homePanState = homePanState,
                telemetryFlow = SpatialPlayerRepository.telemetry,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Floating Light Liquid Glass status banner in reserved bottom gutter
        AnimatedVisibility(
            visible = !isExploreWall && hasStatusBanner && showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 84.dp)
                .then(fixedStageChromeZMod),
        ) {
            Row(
                modifier = Modifier
                    .liquidGlassBubble(shape = CircleShape)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = state.statusBanner.orEmpty(),
                    style = PicoTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = GlassAmberInk,
                )
                if (state.isTrialPreview || state.statusBanner?.contains("VIP") == true) {
                    SpatialHoverBackingRow(
                        onClick = {
                            val platform = when (state.currentTrack?.sourceType) {
                                MusicSourceType.QQ_MUSIC -> QrLoginPlatform.QQ
                                MusicSourceType.KUGOU_MUSIC -> QrLoginPlatform.KUGOU
                                else -> QrLoginPlatform.NETEASE
                            }
                            SpatialPlayerRepository.setSurfaceMode(StudioSurfaceMode.SPATIAL_EXPLORE_WALL)
                            SpatialPlayerRepository.openQrLogin(platform)
                        },
                        active = false,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "网页登录",
                            style = PicoTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = GlassCyanInk,
                        )
                    }
                }
            }
        }

        // Full-Song Lyric Timeline Click-to-Seek Popover anchored cleanly above the bottom bar
        AnimatedVisibility(
            visible = !isExploreWall && timelinePopoverOpen && showChrome && !panelOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 74.dp)
                .then(timelinePopoverZMod),
        ) {
            LyricTimelineSeekPopover(
                state = state,
                onDismiss = { timelinePopoverOpen = false },
            )
        }

        // Dynamic inline per-style quick menu dropdown anchored cleanly above the bottom right pill
        AnimatedVisibility(
            visible = !isExploreWall && stageQuickMenuKey != null && showChrome && !panelOpen && !timelinePopoverOpen,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(110)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 110.dp, bottom = 74.dp)
                .then(timelinePopoverZMod),
        ) {
            StyleQuickMenuPopoverOverlay(
                state = state,
                expandedMenuKey = stageQuickMenuKey,
                onDismiss = { stageQuickMenuKey = null },
            )
        }

        // Bottom row: [← 返回曲库]  [FoliaBottomCapsule]  [立体分层 · 时间轴 · 样式]  [隐藏界面]
        AnimatedVisibility(
            visible = !isExploreWall && showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
                .then(fixedStageChromeZMod),
        ) {
            val splitSupported = !hasActiveModBg && if (hasActiveModViz) {
                activeModVizAllowsHostBg
            } else {
                state.visualConfig.visualizerMode.supportsSpatialLayerSplit
            }
            val splitActive = isSpatialSplitEffective
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .liquidGlassNavBubble(shape = CircleShape)
                        .spatialHoverEffect()
                        .clickable {
                            panelOpen = false
                            timelinePopoverOpen = false
                            stageQuickMenuKey = null
                            SpatialPlayerRepository.setSurfaceMode(StudioSurfaceMode.SPATIAL_EXPLORE_WALL)
                        }
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "← 返回曲库",
                        style = PicoTheme.typography.labelLarge.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = GlassNavInk,
                        maxLines = 1,
                    )
                }

                FoliaBottomCapsule(
                    state = state,
                    showTooltips = !timelinePopoverOpen,
                    onOpenLibrary = {
                        panelOpen = false
                        timelinePopoverOpen = false
                        stageQuickMenuKey = null
                        SpatialPlayerRepository.setSurfaceMode(StudioSurfaceMode.SPATIAL_EXPLORE_WALL)
                    },
                    onEnterCompanion = enterCompanion,
                )

                // Grouped icon-only "时间轴 · 效果" + standalone "立体效果" + standalone "隐藏界面" with dwell tooltips
                val timelineHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
                val effectHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
                val stereoHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
                val hideHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
                var rightClusterRootLeftPx by remember { mutableFloatStateOf(0f) }
                var timelineBtnCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
                var effectBtnCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
                var stereoBtnCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
                var hideBtnCenterXPx by remember { mutableFloatStateOf(Float.NaN) }

                Box(
                    modifier = Modifier.onGloballyPositioned { coords ->
                        rightClusterRootLeftPx = coords.positionInRoot().x
                    },
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .liquidGlassBubble(shape = CircleShape)
                                .padding(horizontal = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SpatialHoverBackingBox(
                                onClick = {
                                    val next = !timelinePopoverOpen
                                    if (next) {
                                        panelOpen = false
                                        stageQuickMenuKey = null
                                    }
                                    timelinePopoverOpen = next
                                },
                                active = timelinePopoverOpen,
                                activeFill = GlassCyanFill,
                                hoverGroup = timelineHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                                modifier = Modifier
                                    .size(34.dp)
                                    .onGloballyPositioned { coords ->
                                        timelineBtnCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                                    },
                            ) {
                                TimelineSeekGlyph(
                                    tint = if (timelinePopoverOpen) GlassCyanInk else GlassInkPrimary,
                                    size = 15.dp,
                                )
                            }

                            SpatialHoverBackingBox(
                                onClick = {
                                    val next = !panelOpen
                                    if (next) {
                                        timelinePopoverOpen = false
                                        stageQuickMenuKey = null
                                    }
                                    panelOpen = next
                                },
                                active = panelOpen,
                                activeFill = GlassCyanFill,
                                hoverGroup = effectHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                                modifier = Modifier
                                    .size(34.dp)
                                    .onGloballyPositioned { coords ->
                                        effectBtnCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                                    },
                            ) {
                                StyleListMenuGlyph(
                                    tint = if (panelOpen) GlassCyanInk else GlassInkPrimary,
                                    size = 15.dp,
                                )
                            }

                            StyleQuickControlsInlineBar(
                                state = state,
                                activeMode = state.visualConfig.visualizerMode,
                                isCompanion = false,
                                expandedMenuKey = stageQuickMenuKey,
                                onExpandedMenuKeyChange = { key ->
                                    if (key != null) {
                                        timelinePopoverOpen = false
                                        panelOpen = false
                                    }
                                    stageQuickMenuKey = key
                                },
                            )
                        }

                        // Standalone icon-only 立体效果 bubble immediately left of the hide-UI eye bubble
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .alpha(if (splitSupported) 1f else 0.42f)
                                .liquidGlassBubble(shape = CircleShape)
                                .then(
                                    if (splitSupported && splitActive) {
                                        Modifier.background(GlassCyanFill, CircleShape)
                                    } else {
                                        Modifier
                                    },
                                )
                                .spatialHoverEffectGroup(
                                    stereoHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                                )
                                .onGloballyPositioned { coords ->
                                    stereoBtnCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                                }
                                .then(
                                    if (splitSupported) {
                                        Modifier
                                            .spatialHoverEffect()
                                            .clickable { SpatialPlayerRepository.toggleSpatialLayeredStage() }
                                    } else {
                                        Modifier.spatialHoverEffect {
                                            animation(hoverTween(durationMillis = 120)) {
                                                alpha(1.0f)
                                            }
                                        }
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            SpatialStereoDepthGlyph(
                                tint = when {
                                    !splitSupported -> GlassInkSecondary
                                    splitActive -> GlassCyanInk
                                    else -> GlassInkPrimary
                                },
                                size = 18.dp,
                                active = splitSupported && splitActive,
                            )
                        }

                        // Independent icon-only hide-UI bubble directly adjacent to the right edge
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .liquidGlassBubble(shape = CircleShape)
                                .spatialHoverEffectGroup(
                                    hideHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                                )
                                .onGloballyPositioned { coords ->
                                    hideBtnCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                                }
                                .spatialHoverEffect()
                                .clickable {
                                    panelOpen = false
                                    timelinePopoverOpen = false
                                    LaunchModeBus.setChromeForceHidden(true)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            EyeHideGlyph(tint = GlassInkPrimary, size = 20.dp)
                        }
                    }

                    if (!timelinePopoverOpen) {
                        if (!timelineBtnCenterXPx.isNaN()) {
                            SpatialDwellTooltipPill(
                                label = "时间轴",
                                group = timelineHoverGroup,
                                anchorCenterXPx = timelineBtnCenterXPx - rightClusterRootLeftPx,
                                topOffsetDp = (-43).dp,
                            )
                        }
                        if (!effectBtnCenterXPx.isNaN()) {
                            SpatialDwellTooltipPill(
                                label = "效果",
                                group = effectHoverGroup,
                                anchorCenterXPx = effectBtnCenterXPx - rightClusterRootLeftPx,
                                topOffsetDp = (-43).dp,
                            )
                        }
                        if (!stereoBtnCenterXPx.isNaN()) {
                            SpatialDwellTooltipPill(
                                label = if (splitSupported) "立体效果" else "不支持立体效果",
                                group = stereoHoverGroup,
                                anchorCenterXPx = stereoBtnCenterXPx - rightClusterRootLeftPx,
                                topOffsetDp = (-43).dp,
                            )
                        }
                        if (!hideBtnCenterXPx.isNaN()) {
                            SpatialDwellTooltipPill(
                                label = "隐藏界面",
                                group = hideHoverGroup,
                                anchorCenterXPx = hideBtnCenterXPx - rightClusterRootLeftPx,
                                topOffsetDp = (-43).dp,
                            )
                        }
                    }
                }
            }
        }

        // Right-docked Unified Light Liquid Glass Effects Panel (works across BOTH Explore Wall and Lyric Stage!)
        AnimatedVisibility(
            visible = panelOpen && (isExploreWall || showChrome),
            enter = slideInHorizontally(initialOffsetX = { it / 2 }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it / 2 }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(
                    top = if (isExploreWall) 72.dp else stageTopPad,
                    bottom = if (isExploreWall) 78.dp else stageBottomPad,
                    end = 18.dp,
                )
                .then(
                    if (isExploreWall) {
                        Modifier.zOffset { 22.dp.toPx() }
                    } else {
                        fixedStageChromeZMod
                    },
                ),
        ) {
            if (isExploreWall) {
                FoliaUnifiedEffectsPanel(
                    state = state,
                    surface = EffectsPanelSurface.EXPLORE_WALL,
                    onClose = { panelOpen = false },
                )
            } else {
                FoliaUnifiedEffectsPanel(
                    state = state,
                    surface = EffectsPanelSurface.STAGE,
                    activeTab = panelTab,
                    onTabChange = { panelTab = it },
                    onClose = { panelOpen = false },
                    libraryPaneContent = { DrawerLibraryPane(state) },
                    bridgePaneContent = { DrawerBridgePane(state) },
                )
            }
        }
    }
    }
}

@Composable
private fun LyricTimelineSeekPopover(
    state: PlayerUiState,
    onDismiss: () -> Unit,
) {
    val lines = state.parsedLyrics
    val activeIdx = state.activeLyric.activeLineIndex
    val offsetMs = state.visualConfig.lyricOffsetMs
    val showTrans = state.visualConfig.showTranslation
    val listState = rememberLazyListState()

    LaunchedEffect(activeIdx, lines.size) {
        if (activeIdx in lines.indices) {
            val targetIdx = (activeIdx - 2).coerceAtLeast(0)
            runCatching { listState.animateScrollToItem(targetIdx) }
        }
    }

    val popoverShape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .width(460.dp)
            .heightIn(min = 176.dp, max = 430.dp)
            .liquidGlassBubble(shape = popoverShape, cornerRadiusDp = 22.dp, denser = true)
            .xrConsumePanelBackgroundTap()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header: track title + line count + quick -0.2s / 归零 / +0.2s offset chips + ✕ close
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TimelineSeekGlyph(tint = GlassAmberInk, size = 14.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = state.currentTrack?.title ?: "歌词时间轴",
                    style = PicoTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = GlassInkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val offsetBadge = if (offsetMs == 0L) {
                    "点击任意歌词即刻跳播"
                } else if (offsetMs > 0L) {
                    "偏移 +%.1fs · 点击任意行跳播".format(offsetMs / 1000.0)
                } else {
                    "偏移 %.1fs · 点击任意行跳播".format(offsetMs / 1000.0)
                }
                Text(
                    text = "${lines.size} 行 · $offsetBadge",
                    style = PicoTheme.typography.bodyTiny,
                    color = if (offsetMs != 0L) GlassAmberInk else GlassInkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(
                    "-0.2s" to { SpatialPlayerRepository.adjustLyricOffset(-200L) },
                    "归零" to { SpatialPlayerRepository.resetLyricOffset() },
                    "+0.2s" to { SpatialPlayerRepository.adjustLyricOffset(200L) },
                ).forEach { (label, action) ->
                    val highlightZero = label == "归零" && offsetMs != 0L
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (highlightZero) GlassAmberFill else GlassChipFill)
                            .border(
                                0.8.dp,
                                if (highlightZero) GlassAmberBorder else GlassChipBorder,
                                CircleShape,
                            )
                            .spatialHoverEffect()
                            .clickable(onClick = action)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = PicoTheme.typography.bodyTiny.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = if (highlightZero) GlassAmberInk else GlassInkPrimary,
                            maxLines = 1,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(GlassChipFill)
                        .border(0.8.dp, GlassChipBorder, CircleShape)
                        .spatialHoverEffect()
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "✕",
                        style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.SemiBold),
                        color = GlassInkSecondary,
                    )
                }
            }
        }

        if (lines.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "当前曲目暂无时间轴歌词，可在右侧「效果 → 搜词 / 换源」手动匹配",
                    style = PicoTheme.typography.bodySmall,
                    color = GlassInkSecondary,
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                itemsIndexed(lines, key = { idx, line -> "${idx}_${line.startMs}" }) { index, line ->
                    val isActive = index == activeIdx
                    val rowShape = RoundedCornerShape(12.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape)
                            .background(if (isActive) GlassAmberFill else GlassCardFill)
                            .border(
                                width = if (isActive) 1.dp else 0.6.dp,
                                color = if (isActive) GlassAmberBorder else GlassCardBorder,
                                shape = rowShape,
                            )
                            .spatialHoverEffect()
                            .clickable {
                                val targetMs = (line.startMs - state.visualConfig.lyricOffsetMs).coerceAtLeast(0L)
                                SpatialPlayerRepository.seekTo(targetMs)
                                if (!state.isPlaying) {
                                    SpatialPlayerRepository.togglePlayPause()
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = "[${formatDuration(line.startMs)}]",
                            style = PicoTheme.typography.bodyTiny.copy(
                                fontSize = 10.5.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (isActive) GlassAmberInk else GlassInkSecondary,
                            maxLines = 1,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = line.text.ifBlank { "··· 间奏 ···" },
                                style = PicoTheme.typography.bodySmall.copy(
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (isActive) GlassAmberInk else GlassInkPrimary,
                            )
                            if (showTrans && !line.translation.isNullOrBlank()) {
                                Text(
                                    text = line.translation,
                                    style = PicoTheme.typography.bodyTiny,
                                    color = if (isActive) GlassAmberInk.copy(alpha = 0.88f) else GlassInkSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FoliaBottomCapsule(
    state: PlayerUiState,
    showTooltips: Boolean = true,
    onOpenLibrary: () -> Unit,
    onEnterCompanion: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = state.currentTrack
    val accentHex = track?.paletteHint?.accentHex ?: state.visualConfig.palette.accentHex
    val orderMode = state.playbackOrderMode
    val isLiked = track != null && track.id in state.likedTrackIds
    val orderHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
    val volumeHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
    val companionHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
    var boxRootLeftPx by remember { mutableFloatStateOf(0f) }
    var orderBtnRootCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
    var volBtnRootCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
    var companionBtnRootCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
    var speakerHovered by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.onGloballyPositioned { coords ->
            boxRootLeftPx = coords.positionInRoot().x
        },
    ) {
        Row(
            modifier = Modifier
                .width(548.dp)
                .liquidGlassBubble(shape = CircleShape)
                .padding(start = 18.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Inset rounded album cover thumbnail
            SpatialCoverImage(
                url = track?.coverUrl,
                accentColorHex = accentHex,
                contentDescription = track?.title,
                cornerRadius = 12.dp,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(0.5.dp, GlassCardBorder, RoundedCornerShape(12.dp))
                    .spatialHoverEffect()
                    .clickable { onOpenLibrary() },
            )

            // Track title + isolated thin progress scrubber
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenLibrary() },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = track?.title ?: "Folia Space",
                        style = PicoTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = GlassInkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = track?.artist.orEmpty(),
                        style = PicoTheme.typography.bodyTiny,
                        color = GlassInkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                StageTelemetryProgressBar()
            }

            // Transport controls: Prev / Play-Pause / Next (hover-only borderless icons + subtle grey Play)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                SpatialHoverBackingBox(
                    onClick = { SpatialPlayerRepository.prevTrack() },
                    modifier = Modifier.size(34.dp),
                ) { SkipGlyph(forward = false, tint = GlassInkPrimary, size = 14.dp) }

                SpatialPlayPauseCircleButton(
                    onClick = { SpatialPlayerRepository.togglePlayPause() },
                    size = 38.dp,
                ) {
                    PlayPauseGlyph(isPlaying = state.isPlaying, tint = GlassPlayButtonIcon, size = 15.dp)
                }

                SpatialHoverBackingBox(
                    onClick = { SpatialPlayerRepository.nextTrack() },
                    modifier = Modifier.size(34.dp),
                ) { SkipGlyph(forward = true, tint = GlassInkPrimary, size = 14.dp) }
            }

            // Favorite heart & quick mute pills (permanent borderless fill only when ON)
            SpatialHoverBackingBox(
                onClick = { SpatialPlayerRepository.toggleLikeCurrentTrack() },
                active = isLiked,
                activeFill = Color(0x2EE11D48),
                modifier = Modifier.size(34.dp),
            ) {
                HeartGlyph(
                    filled = isLiked,
                    tint = if (isLiked) Color(0xFFE11D48) else GlassInkPrimary,
                    size = 14.dp,
                )
            }

            SpatialHoverBackingBox(
                onClick = { SpatialPlayerRepository.toggleMute() },
                active = state.isMuted,
                activeFill = Color(0x28DC2626),
                hoverGroup = volumeHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                modifier = Modifier
                    .size(34.dp)
                    .onGloballyPositioned { coords ->
                        volBtnRootCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                    }
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val ev = awaitPointerEvent(PointerEventPass.Initial)
                                when (ev.type) {
                                    PointerEventType.Enter -> speakerHovered = true
                                    PointerEventType.Exit -> speakerHovered = false
                                }
                            }
                        }
                    },
            ) {
                VolumeSpeakerGlyph(
                    muted = state.isMuted,
                    level = state.appVolume,
                    tint = if (state.isMuted) Color(0xFFDC2626) else GlassInkPrimary,
                    size = 14.dp,
                )
            }

            // Playback order mode toggle (experimental compositor-native dwell tooltip).
            SpatialHoverBackingBox(
                onClick = { SpatialPlayerRepository.cyclePlaybackOrderMode() },
                hoverGroup = orderHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                modifier = Modifier
                    .size(34.dp)
                    .onGloballyPositioned { coords ->
                        orderBtnRootCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                    },
            ) {
                PlaybackOrderGlyph(
                    mode = orderMode,
                    tint = GlassInkPrimary,
                    size = 14.dp,
                )
            }

            // Floating lyrics icon-only quick button with dwell tooltip (keeps GlassNavInk hue)
            SpatialHoverBackingBox(
                onClick = onEnterCompanion,
                hoverGroup = companionHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                modifier = Modifier
                    .size(34.dp)
                    .onGloballyPositioned { coords ->
                        companionBtnRootCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                    },
            ) {
                FloatingLyricsGlyph(tint = GlassNavInk, size = 15.dp)
            }
        }

        if (showTooltips && !orderBtnRootCenterXPx.isNaN()) {
            SpatialDwellTooltipPill(
                label = orderMode.displayName,
                group = orderHoverGroup,
                anchorCenterXPx = orderBtnRootCenterXPx - boxRootLeftPx,
            )
        }
        if (showTooltips && !companionBtnRootCenterXPx.isNaN()) {
            SpatialDwellTooltipPill(
                label = "悬浮歌词",
                group = companionHoverGroup,
                anchorCenterXPx = companionBtnRootCenterXPx - boxRootLeftPx,
            )
        }
        if (showTooltips && !volBtnRootCenterXPx.isNaN()) {
            SpatialHoverVolumePopover(
                volume = state.appVolume,
                isMuted = state.isMuted,
                group = volumeHoverGroup,
                anchorCenterXPx = volBtnRootCenterXPx - boxRootLeftPx,
                speakerPointerHovered = speakerHovered,
                onVolumeChange = { SpatialPlayerRepository.setAppVolume(it) },
            )
        }
    }
}

@Composable
private fun StageTelemetryProgressBar() {
    val telemetry by SpatialPlayerRepository.telemetry.collectAsState()
    val dur = telemetry.durationMs.coerceAtLeast(1000L)
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val liveFraction = (telemetry.positionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
    val shownFraction = dragFraction ?: liveFraction
    val shownPosMs = dragFraction?.let { (it * dur).toLong() } ?: telemetry.positionMs

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(formatDuration(shownPosMs), style = PicoTheme.typography.bodyTiny, color = GlassInkSecondary)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(14.dp)
                .pointerInput(dur) {
                    detectTapGestures { offset ->
                        val f = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        SpatialPlayerRepository.seekTo((f * dur).toLong())
                    }
                }
                .pointerInput(dur) {
                    detectHorizontalDragGestures(
                        onDragStart = { startOffset ->
                            dragFraction = (startOffset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            dragFraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            dragFraction?.let { f ->
                                SpatialPlayerRepository.seekTo((f * dur).toLong())
                            }
                            dragFraction = null
                        },
                        onDragCancel = {
                            dragFraction = null
                        },
                    )
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .clip(CircleShape)
                    .background(GlassDivider),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = shownFraction)
                    .height(3.5.dp)
                    .clip(CircleShape)
                    .background(
                        if (dragFraction != null) GlassCyanDot else GlassInkPrimary.copy(alpha = 0.86f),
                    ),
            )
        }
        Text(formatDuration(dur), style = PicoTheme.typography.bodyTiny, color = GlassInkSecondary)
    }
}

@Composable
private fun PureMusicStageEmblem(track: TrackItem?) {
    val emblemShape = RoundedCornerShape(22.dp)
    val metaSubtitle = listOfNotNull(
        track?.artist?.takeIf { it.isNotBlank() },
        track?.album?.takeIf { it.isNotBlank() },
    ).joinToString(" · ")

    Column(
        modifier = Modifier
            .widthIn(min = 240.dp, max = 420.dp)
            .liquidGlassBubble(
                shape = emblemShape,
                cornerRadiusDp = 22.dp,
                useHardwareMaterial = false,
            )
            .padding(horizontal = 24.dp, vertical = 13.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "♪  纯音乐 · 敬请欣赏",
            style = PicoTheme.typography.labelLarge.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
            ),
            color = GlassInkPrimary,
            maxLines = 1,
        )
        if (metaSubtitle.isNotBlank()) {
            Text(
                text = metaSubtitle,
                style = PicoTheme.typography.bodyTiny,
                color = GlassInkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DrawerLibraryPane(state: PlayerUiState) {
    var query by remember { mutableStateOf(state.searchQuery) }
    val glassInputColors = liquidGlassInputColors()
    val inputTextStyle = PicoTheme.typography.bodyMedium.copy(color = GlassInkPrimary)

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Source chips filtered strictly to enabled sources (neutral defaults unless folium-netease installed)
        val drawerSources = remember(state.enabledSources, state.currentSource) {
            val base = state.enabledSources.ifEmpty {
                listOf(MusicSourceType.QQ_MUSIC, MusicSourceType.KUGOU_MUSIC, MusicSourceType.LOCAL_DEVICE)
            }
            if (state.currentSource in base) base else base + state.currentSource
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            drawerSources.chunked(3).forEach { rowSources ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    rowSources.forEach { src ->
                        val sel = state.currentSource == src
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (sel) GlassChipActiveFill else GlassCardFill)
                                .border(1.dp, if (sel) GlassCyanBorder else GlassCardBorder, CircleShape)
                                .clickable { SpatialPlayerRepository.selectSource(src) }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                src.shortLabel,
                                style = PicoTheme.typography.labelSmall.copy(
                                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (sel) GlassCyanInk else GlassInkSecondary,
                            )
                        }
                    }
                    repeat(3 - rowSources.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
        }

        if (state.currentSource == MusicSourceType.NETEASE_CLOUD ||
            state.currentSource == MusicSourceType.QQ_MUSIC ||
            state.currentSource == MusicSourceType.KUGOU_MUSIC
        ) {
            val (acc, platform) = when (state.currentSource) {
                MusicSourceType.QQ_MUSIC -> state.qqAccount to QrLoginPlatform.QQ
                MusicSourceType.KUGOU_MUSIC -> state.kugouAccount to QrLoginPlatform.KUGOU
                else -> state.neteaseAccount to QrLoginPlatform.NETEASE
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    acc.nickname,
                    style = PicoTheme.typography.bodyTiny,
                    color = if (acc.loggedIn) GlassAmberInk else GlassInkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        SpatialPlayerRepository.setSurfaceMode(StudioSurfaceMode.SPATIAL_EXPLORE_WALL)
                        SpatialPlayerRepository.openQrLogin(platform)
                    },
                    size = ButtonDefaults.Small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GlassAmberFill,
                        contentColor = GlassAmberInk,
                    ),
                ) { Text(if (acc.loggedIn) "切换账号" else "网页登录") }
            }
        }

        if (state.currentSource == MusicSourceType.PC_FOLIA_STAGE) {
            StageProviderChips(
                selectedProvider = state.stageState.remoteProvider,
                onSelect = { SpatialPlayerRepository.setStageProvider(it) },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (state.stageState.connected) "PC Stage 在线 · 逐字词同步" else "请先在「桥接」连接电脑端",
                    style = PicoTheme.typography.bodyTiny,
                    color = if (state.stageState.connected) GlassAmberInk else GlassInkSecondary,
                )
                Button(
                    onClick = { SpatialPlayerRepository.loadFoliaStageQueue(switchToFoliaSource = true) },
                    size = ButtonDefaults.Small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GlassChipActiveFill,
                        contentColor = GlassInkPrimary,
                    ),
                ) { Text("同步当前队列") }
            }
        }

        SearchField(
            value = query,
            onValueChange = {
                query = it
                SpatialPlayerRepository.updateSearchQuery(it)
            },
            placeholder = { Text("搜索", color = GlassInkSecondary) },
            onSearch = { SpatialPlayerRepository.performSearch() },
            textStyle = inputTextStyle,
            colors = glassInputColors,
            modifier = Modifier.fillMaxWidth(),
        )

        val displayList = if (query.isNotBlank() && state.searchResults.isNotEmpty()) state.searchResults else state.tracks
        if (displayList.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    when (state.currentSource) {
                        MusicSourceType.PC_FOLIA_STAGE -> "输入歌名回车搜索，或点击「同步当前队列」拉取电脑端曲目"
                        MusicSourceType.NAVIDROME_SUBSONIC -> "请先在「桥接」配置 Navidrome 服务器"
                        MusicSourceType.LOCAL_DEVICE -> "未扫描到头显本地音频文件"
                        else -> "暂无匹配曲目"
                    },
                    style = PicoTheme.typography.bodySmall,
                    color = GlassInkSecondary,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                items(displayList, key = { "${it.sourceType}_${it.id}" }) { track ->
                    val isCurrent = track.id == state.currentTrack?.id
                    ListItem(
                        headlineContent = {
                            Text(
                                track.title,
                                style = PicoTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (isCurrent) GlassAmberInk else GlassInkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        supportingContent = {
                            Text(
                                "${track.artist} · ${track.providerLabel}",
                                style = PicoTheme.typography.bodyTiny,
                                color = GlassInkSecondary,
                                maxLines = 1,
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isCurrent) GlassChipActiveFill else GlassCardFill)
                            .border(
                                0.8.dp,
                                if (isCurrent) GlassAmberBorder else GlassCardBorder,
                                RoundedCornerShape(14.dp),
                            )
                            .clickable { SpatialPlayerRepository.playTrack(track, autoStart = true) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerBridgePane(state: PlayerUiState) {
    val st = state.stageState
    val sub = state.subsonicConfig
    val context = LocalContext.current
    val glassInputColors = liquidGlassInputColors()
    val inputTextStyle = PicoTheme.typography.bodyMedium.copy(color = GlassInkPrimary)

    var stageUrl by remember(st.baseUrl) { mutableStateOf(st.baseUrl) }
    var stageToken by remember(st.token) { mutableStateOf(st.token) }
    var subUrl by remember(sub.serverUrl) { mutableStateOf(sub.serverUrl) }
    var subUser by remember(sub.username) { mutableStateOf(sub.username) }
    var subPass by remember(sub.password) { mutableStateOf(sub.password) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("PC Folia Stage API 联动", style = PicoTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = GlassInkPrimary)
        Text(
            "桌面端 Folia 默认仅监听本机 127.0.0.1（:32107 / :32109）。USB 连线可直接选「USB 直连」；拔线使用请选择「Wi-Fi 桥接」并在电脑运行 folia-lan-bridge.mjs。",
            style = PicoTheme.typography.bodyTiny,
            color = GlassInkSecondary,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "USB 直连" to "http://127.0.0.1:32107",
                "Wi-Fi 桥接" to "http://192.168.1.100:32117",
                "模拟器" to "http://10.0.2.2:32107",
            ).forEach { (label, url) ->
                Button(
                    onClick = { stageUrl = url },
                    size = ButtonDefaults.Small,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GlassChipFill,
                        contentColor = GlassInkPrimary,
                    ),
                ) { Text(label) }
            }
        }
        TextField(
            value = stageUrl,
            onValueChange = { stageUrl = it },
            textStyle = inputTextStyle,
            colors = glassInputColors,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("http://127.0.0.1:32107", color = GlassInkSecondary) },
        )
        TextField(
            value = stageToken,
            onValueChange = { stageToken = it },
            textStyle = inputTextStyle,
            colors = glassInputColors,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("粘贴电脑端 Stage Bearer Token", color = GlassInkSecondary) },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(
                onClick = {
                    val clip = readClipboardPlainText(context)
                    if (clip.isNotEmpty()) stageToken = clip
                },
                size = ButtonDefaults.Small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GlassChipActiveFill,
                    contentColor = GlassInkPrimary,
                ),
            ) { Text("粘贴剪贴板 Token") }
            Button(
                onClick = { stageToken = "" },
                size = ButtonDefaults.Small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GlassChipFill,
                    contentColor = GlassInkSecondary,
                ),
            ) { Text("清空") }
        }

        Text("搜歌默认音源", style = PicoTheme.typography.labelSmall, color = GlassInkSecondary)
        StageProviderChips(
            selectedProvider = st.remoteProvider,
            onSelect = { SpatialPlayerRepository.setStageProvider(it) },
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    SpatialPlayerRepository.updateStageConfig(stageUrl, stageToken, st.remoteProvider)
                    SpatialPlayerRepository.connectToFoliaStage()
                },
                size = ButtonDefaults.Small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GlassCyanFill,
                    contentColor = GlassCyanInk,
                ),
            ) { Text("测试并连接 Stage") }
            if (st.connected || st.wsConnected) {
                Button(
                    onClick = { SpatialPlayerRepository.disconnectFoliaStage() },
                    size = ButtonDefaults.Small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GlassChipFill,
                        contentColor = GlassInkSecondary,
                    ),
                ) { Text("断开") }
            }
        }
        Text(
            st.statusMessage,
            style = PicoTheme.typography.bodyTiny,
            color = if (st.wsConnected) GlassAmberInk else GlassInkSecondary,
        )

        Spacer(Modifier.height(4.dp))
        Text("Navidrome / Subsonic 自托管", style = PicoTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = GlassInkPrimary)
        TextField(
            value = subUrl,
            onValueChange = { subUrl = it },
            textStyle = inputTextStyle,
            colors = glassInputColors,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("http://your-nas:4533", color = GlassInkSecondary) },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextField(
                value = subUser,
                onValueChange = { subUser = it },
                textStyle = inputTextStyle,
                colors = glassInputColors,
                singleLine = true,
                modifier = Modifier.weight(1f),
                placeholder = { Text("用户名", color = GlassInkSecondary) },
            )
            TextField(
                value = subPass,
                onValueChange = { subPass = it },
                textStyle = inputTextStyle,
                colors = glassInputColors,
                singleLine = true,
                modifier = Modifier.weight(1f),
                placeholder = { Text("密码", color = GlassInkSecondary) },
            )
        }
        Button(
            onClick = {
                SpatialPlayerRepository.updateSubsonicConfig(subUrl, subUser, subPass)
                SpatialPlayerRepository.connectSubsonic()
            },
            size = ButtonDefaults.Small,
            colors = ButtonDefaults.buttonColors(
                containerColor = GlassChipActiveFill,
                contentColor = GlassInkPrimary,
            ),
        ) { Text("连接并拉取曲库") }
        Text(sub.statusMessage, style = PicoTheme.typography.bodyTiny, color = GlassInkSecondary)

        Spacer(Modifier.height(4.dp))
        Text("本地音乐与同名逐字歌词目录", style = PicoTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = GlassInkPrimary)
        Text(SpatialPlayerRepository.getLocalMusicDirectoryPath(), style = PicoTheme.typography.bodyTiny, color = GlassAmberInk)
    }
}

fun formatDuration(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%02d:%02d".format(min, sec)
}
