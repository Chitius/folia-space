package com.example.foliaspatial.p7f3a9c12.ui.containers

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foliaspatial.p7f3a9c12.model.FoliaVisualizerMode
import com.example.foliaspatial.p7f3a9c12.model.PlaybackOrderMode
import com.example.foliaspatial.p7f3a9c12.model.PlaybackTelemetry
import com.example.foliaspatial.p7f3a9c12.model.StudioSurfaceMode
import com.example.foliaspatial.p7f3a9c12.platform.LaunchModeBus
import com.example.foliaspatial.p7f3a9c12.player.SpatialPlayerRepository
import com.example.foliaspatial.p7f3a9c12.ui.components.EyeHideGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.HeartGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.PlayPauseGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.PlaybackOrderGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.QueueListGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SkipGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.StyleListMenuGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.VolumeSpeakerGlyph
import com.example.foliaspatial.p7f3a9c12.ui.screens.COMPANION_WINDOW_ID
import com.example.foliaspatial.p7f3a9c12.ui.spatial.CapsuleMiniProgressBar
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassAmberInk
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassCardBorder
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassChipActiveFill
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassChipBorder
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassChipFill
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassCyanBorder
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassCyanDot
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassCyanFill
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassCyanInk
import com.example.foliaspatial.p7f3a9c12.ui.spatial.EffectsPanelSurface
import com.example.foliaspatial.p7f3a9c12.ui.spatial.FoliaUnifiedEffectsPanel
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassCardFill
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassDivider
import com.example.foliaspatial.p7f3a9c12.ui.spatial.StyleQuickControlsInlineBar
import com.example.foliaspatial.p7f3a9c12.ui.spatial.StyleQuickMenuPopoverOverlay
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassInkPrimary
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassInkSecondary
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassNavChipBorder
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassNavChipFill
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassNavInk
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassPlayButtonBorder
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassPlayButtonFill
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassPlayButtonIcon
import com.example.foliaspatial.p7f3a9c12.ui.spatial.LocalFoliaChromePalette
import com.example.foliaspatial.p7f3a9c12.ui.spatial.PlaybackQueuePopover
import com.example.foliaspatial.p7f3a9c12.ui.spatial.ProvideFoliaChromeTheme
import com.example.foliaspatial.p7f3a9c12.ui.spatial.SpatialCoverImage
import com.example.foliaspatial.p7f3a9c12.ui.spatial.SpatialDwellTooltipPill
import com.example.foliaspatial.p7f3a9c12.ui.spatial.SpatialHoverVolumePopover
import com.example.foliaspatial.p7f3a9c12.ui.spatial.SpatialHoverBackingBox
import com.example.foliaspatial.p7f3a9c12.ui.spatial.SpatialHoverBackingRow
import com.example.foliaspatial.p7f3a9c12.ui.spatial.SpatialMidgroundFocalLayer
import com.example.foliaspatial.p7f3a9c12.ui.spatial.SpatialPlayPauseCircleButton
import com.example.foliaspatial.p7f3a9c12.ui.spatial.liquidGlassBubble
import com.example.foliaspatial.p7f3a9c12.ui.spatial.rememberCoverFluidPalette
import com.example.foliaspatial.p7f3a9c12.ui.spatial.xrConsumePanelBackgroundTap
import com.example.foliaspatial.p7f3a9c12.ui.spatial.xrOutsideDismissTap
import com.example.foliaspatial.p7f3a9c12.ui.web.FoliaWebCanvas
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.SpatialHoverEffectGroup
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.foundation.hover.spatialHoverEffectGroup
import com.pico.spatial.ui.foundation.layout.zOffset
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private val CompanionThumbShape = RoundedCornerShape(12.dp)

/**
 * Shared Space borderless floating companion lyrics window:
 * - Authentic `folia-major` OBS transparent Web renderer (`?obs=1&splash=0`).
 * - Bottom Light Liquid Glass capsule aligned with Main Stage,
 *   plus dedicated `[效果 | <动态专属控件>]` pill and unified `FoliaUnifiedEffectsPanel`.
 */
@Composable
fun CompanionLyricsWindow(modifier: Modifier = Modifier) {
    val state by SpatialPlayerRepository.state.collectAsState()
    val companionModeId by LaunchModeBus.companionModeId.collectAsState()
    val chromeForceHidden by LaunchModeBus.chromeForceHidden.collectAsState()
    val busWakeEpoch by LaunchModeBus.wakeEpoch.collectAsState()
    val navigator = LocalSpatialNavigator.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var controlsVisible by remember { mutableStateOf(true) }
    var queuePopoverOpen by remember { mutableStateOf(false) }
    var effectMenuOpen by remember { mutableStateOf(false) }
    var companionQuickMenuKey by remember { mutableStateOf<String?>(null) }
    var localTouchEpoch by remember { mutableIntStateOf(0) }
    var handingOffToMain by remember { mutableStateOf(false) }

    val activeLyricSnippet = remember(state.parsedLyrics, state.activeLyric.activeLineIndex) {
        state.parsedLyrics.getOrNull(state.activeLyric.activeLineIndex)?.text?.takeIf { it.isNotBlank() }
    }

    val closeSelf: () -> Unit = {
        runCatching { navigator.closeWindowContainer() }
            .onFailure { navigator.closeWindowContainer(COMPANION_WINDOW_ID, tag = "companion") }
    }

    val returnToMainStudio: () -> Unit = {
        scope.launch {
            queuePopoverOpen = false
            effectMenuOpen = false
            handingOffToMain = true
            delay(100L)
            if (!LaunchModeBus.isMainStudioMounted.value) {
                LaunchModeBus.openMainStudioActivity(context)
                repeat(24) {
                    if (LaunchModeBus.isMainStudioMounted.value) return@repeat
                    delay(50L)
                }
                delay(120L)
            }
            closeSelf()
        }
    }

    DisposableEffect(Unit) {
        LaunchModeBus.setCompanionMounted(true)
        onDispose {
            LaunchModeBus.setCompanionMounted(false)
        }
    }

    LaunchedEffect(Unit) {
        LaunchModeBus.commands.collect { mode ->
            when (mode) {
                "close_companion" -> {
                    handingOffToMain = true
                    delay(80L)
                    closeSelf()
                }
                "restore_main" -> returnToMainStudio()
                "companion_effects_open" -> {
                    controlsVisible = true
                    queuePopoverOpen = false
                    effectMenuOpen = true
                }
                "companion_effects_close" -> {
                    effectMenuOpen = false
                }
                "companion_effects_toggle" -> {
                    controlsVisible = true
                    queuePopoverOpen = false
                    effectMenuOpen = !effectMenuOpen
                }
                "companion_queue_open", "queue_open" -> {
                    controlsVisible = true
                    effectMenuOpen = false
                    queuePopoverOpen = true
                }
                "companion_queue_close", "queue_close" -> {
                    queuePopoverOpen = false
                }
                "companion_queue_toggle", "queue_toggle" -> {
                    controlsVisible = true
                    effectMenuOpen = false
                    queuePopoverOpen = !queuePopoverOpen
                }
            }
        }
    }

    LaunchedEffect(companionModeId, effectMenuOpen, queuePopoverOpen, chromeForceHidden) {
        if (effectMenuOpen || queuePopoverOpen || chromeForceHidden == true) {
            companionQuickMenuKey = null
        }
    }
    LaunchedEffect(companionModeId, state.activeModVisualizerId) {
        companionQuickMenuKey = null
    }

    LaunchedEffect(controlsVisible, localTouchEpoch, busWakeEpoch, chromeForceHidden, queuePopoverOpen, effectMenuOpen, companionQuickMenuKey) {
        when {
            chromeForceHidden == true -> {
                controlsVisible = false
                queuePopoverOpen = false
                effectMenuOpen = false
                companionQuickMenuKey = null
            }
            chromeForceHidden == false -> controlsVisible = true
            queuePopoverOpen || effectMenuOpen || companionQuickMenuKey != null -> {
                // Keep chrome open while user picks a visualizer effect, quick tuning, or queued track.
            }
            controlsVisible -> {
                delay(3200L)
                controlsVisible = false
                queuePopoverOpen = false
                effectMenuOpen = false
                companionQuickMenuKey = null
            }
        }
    }

    val showControls = chromeForceHidden != true && controlsVisible
    val hasActiveModViz = state.visualModsEnabled && !state.activeModVisualizerId.isNullOrBlank()
    val currentEffectMode = FoliaVisualizerMode.fromId(companionModeId)
    val isCompanionPendoloStereo = !hasActiveModViz && currentEffectMode == FoliaVisualizerMode.PENDOLO
    val coverFluidPalette = rememberCoverFluidPalette(
        coverUrl = state.currentTrack?.coverUrl,
        fallback = state.visualConfig.palette,
        useCoverThemeColors = state.visualConfig.useCoverThemeColors,
        isDaylight = false,
        aiThemeOverride = state.activeSongAiTheme?.takeIf { state.aiThemeActiveForCurrentTrack },
    )

    ProvideFoliaChromeTheme(
        mode = state.visualConfig.chromeThemeMode,
        isStageOrCompanion = true,
    ) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .xrOutsideDismissTap(
                    enabled = showControls && (effectMenuOpen || queuePopoverOpen || companionQuickMenuKey != null),
                ) {
                    effectMenuOpen = false
                    queuePopoverOpen = false
                    companionQuickMenuKey = null
                    localTouchEpoch++
                }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            if (ev.changes.any { it.pressed }) {
                                LaunchModeBus.clearChromeOverrideOnTouch()
                                controlsVisible = true
                                localTouchEpoch++
                            }
                        }
                    }
                },
        ) {
            val companionWidthDp = maxWidth.value
            val companionHeightDp = maxHeight.value

            // Complete 360° unclipped stereo Pendolo horological astrolabe floating in open transparent space
            if (isCompanionPendoloStereo) {
                SpatialMidgroundFocalLayer(
                    visualizerMode = FoliaVisualizerMode.PENDOLO,
                    palette = coverFluidPalette,
                    coverUrl = state.currentTrack?.coverUrl,
                    trackTitle = state.currentTrack?.title.orEmpty(),
                    trackArtist = state.currentTrack?.artist.orEmpty(),
                    accentHex = state.currentTrack?.paletteHint?.accentHex ?: state.visualConfig.palette.accentHex,
                    midZDp = 12.dp,
                    mirrorLayout = state.visualConfig.mirrorLayoutEnabled,
                    rightOutOfFrameAllowed = true,
                    monetPortraitStyle = state.visualConfig.monetPortraitStyle,
                    hanabiColorPreset = state.visualConfig.hanabiColorPreset,
                    activeLineIndex = state.activeLyric.activeLineIndex,
                    activeAgentId = state.parsedLyrics.getOrNull(state.activeLyric.activeLineIndex)?.agentId,
                    trackSeed = state.currentTrack?.id.orEmpty(),
                    isCompanionContainer = true,
                    isPlaying = state.isPlaying && !state.isAudioBuffering,
                    telemetryFlow = SpatialPlayerRepository.telemetry,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            FoliaWebCanvas(
                state = state,
                transparent = true,
                isCompanion = true,
                chromeVisible = showControls,
                spatialSplitDecor = isCompanionPendoloStereo,
                edgeFeatherMask = !isCompanionPendoloStereo,
                overrideModeId = companionModeId,
                coverPalette = coverFluidPalette,
                fontScaleBoost = 0.68f,
                hostPaused = handingOffToMain,
                stageWidthDp = companionWidthDp,
                stageHeightDp = companionHeightDp,
                onStageTouchDown = {
                    var dismissed = false
                    if (effectMenuOpen) {
                        effectMenuOpen = false
                        dismissed = true
                    }
                    if (queuePopoverOpen) {
                        queuePopoverOpen = false
                        dismissed = true
                    }
                    if (companionQuickMenuKey != null) {
                        companionQuickMenuKey = null
                        dismissed = true
                    }
                    if (dismissed) {
                        localTouchEpoch++
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .zOffset {
                        if (isCompanionPendoloStereo && !handingOffToMain) 28.dp.toPx() else 0f
                    },
            )

            // Refined centered Liquid Glass emblem when an instrumental / pure-music track is active.
            AnimatedVisibility(
                visible = state.isPureMusicTrack && !(showControls && queuePopoverOpen),
                enter = fadeIn(animationSpec = tween(240)),
                exit = fadeOut(animationSpec = tween(180)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 16.dp)
                    .zOffset { if (isCompanionPendoloStereo) 32.dp.toPx() else 0f },
            ) {
                Box(
                    modifier = Modifier
                        .liquidGlassBubble(shape = CircleShape)
                        .padding(horizontal = 22.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "♪  纯音乐 · 敬请欣赏",
                        style = PicoTheme.typography.labelLarge.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.2.sp,
                        ),
                        color = GlassInkPrimary.copy(alpha = 0.88f),
                        maxLines = 1,
                    )
                }
            }

            // Shared floating playback queue popover directly above the bottom control capsule.
            AnimatedVisibility(
                visible = showControls && queuePopoverOpen,
                enter = fadeIn(animationSpec = tween(160)),
                exit = fadeOut(animationSpec = tween(120)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 86.dp)
                    .zOffset { if (isCompanionPendoloStereo) 48.dp.toPx() else 0f },
            ) {
                Box(modifier = Modifier.xrConsumePanelBackgroundTap()) {
                    PlaybackQueuePopover(
                        queueTracks = state.queueTracks,
                        currentTrackId = state.currentTrack?.id,
                        playbackOrderMode = state.playbackOrderMode,
                        onCycleOrder = { SpatialPlayerRepository.cyclePlaybackOrderMode() },
                        onPlayTrack = { track ->
                            SpatialPlayerRepository.playFromQueue(track, morphToStage = false)
                            queuePopoverOpen = false
                        },
                        onRemoveTrack = { SpatialPlayerRepository.removeFromQueue(it) },
                        onPlayNextTrack = { SpatialPlayerRepository.insertNextInQueue(it) },
                        onClearQueue = { SpatialPlayerRepository.clearQueue() },
                        onDismiss = { queuePopoverOpen = false },
                    )
                }
            }

            // Unified right-docked Effects Panel (background type cleanly disabled for transparent Companion window)
            AnimatedVisibility(
                visible = showControls && effectMenuOpen,
                enter = slideInHorizontally(initialOffsetX = { it / 2 }) + fadeIn(animationSpec = tween(180)),
                exit = slideOutHorizontally(targetOffsetX = { it / 2 }) + fadeOut(animationSpec = tween(140)),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(top = 12.dp, bottom = 74.dp, end = 16.dp)
                    .zOffset { if (isCompanionPendoloStereo) 48.dp.toPx() else 14.dp.toPx() },
            ) {
                FoliaUnifiedEffectsPanel(
                    state = state,
                    surface = EffectsPanelSurface.COMPANION,
                    activeVisualizerMode = currentEffectMode,
                    onSelectVisualizer = { mode ->
                        SpatialPlayerRepository.selectCompanionVisualizerMode(mode.id)
                        localTouchEpoch++
                    },
                    onSelectModVisualizer = { fullId ->
                        SpatialPlayerRepository.selectModVisualizer(fullId)
                        localTouchEpoch++
                    },
                    onClose = { effectMenuOpen = false },
                )
            }

            // Dynamic inline per-style quick menu dropdown anchored above the right action pill
            AnimatedVisibility(
                visible = showControls && companionQuickMenuKey != null && !effectMenuOpen && !queuePopoverOpen,
                enter = fadeIn(animationSpec = tween(150)),
                exit = fadeOut(animationSpec = tween(110)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 68.dp, bottom = 72.dp)
                    .zOffset { if (isCompanionPendoloStereo) 48.dp.toPx() else 16.dp.toPx() },
            ) {
                StyleQuickMenuPopoverOverlay(
                    state = state,
                    expandedMenuKey = companionQuickMenuKey,
                    onDismiss = {
                        companionQuickMenuKey = null
                        localTouchEpoch++
                    },
                )
            }

            // Aligned floating Liquid Glass Now-Playing capsule + [效果 | <动态专属控件>] pill + hide-UI eye pill.
            AnimatedVisibility(
                visible = showControls,
                enter = fadeIn(animationSpec = tween(160)),
                exit = fadeOut(animationSpec = tween(140)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp, start = 16.dp, end = 16.dp)
                    .zOffset { if (isCompanionPendoloStereo) 40.dp.toPx() else 0f },
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CompanionNowPlayingCapsule(
                        trackTitle = state.currentTrack?.title ?: "Folia Space",
                        trackArtist = state.currentTrack?.artist.orEmpty(),
                        trackAlbum = state.currentTrack?.album.orEmpty(),
                        trackCoverUrl = state.currentTrack?.coverUrl,
                        accentHex = state.currentTrack?.paletteHint?.accentHex ?: state.visualConfig.palette.accentHex,
                        isPlaying = state.isPlaying,
                        isLiked = state.currentTrack?.let { it.id in state.likedTrackIds } == true,
                        isMuted = state.isMuted,
                        appVolume = state.appVolume,
                        playbackOrderMode = state.playbackOrderMode,
                        queueCount = state.queueTracks.size,
                        queueOpen = queuePopoverOpen,
                        activeLyricSnippet = activeLyricSnippet,
                        telemetryFlow = SpatialPlayerRepository.telemetry,
                        onTogglePlayPause = { SpatialPlayerRepository.togglePlayPause() },
                        onPrevTrack = { SpatialPlayerRepository.prevTrack() },
                        onNextTrack = { SpatialPlayerRepository.nextTrack() },
                        onToggleLike = { SpatialPlayerRepository.toggleLikeCurrentTrack() },
                        onToggleMute = { SpatialPlayerRepository.toggleMute() },
                        onVolumeChange = { SpatialPlayerRepository.setAppVolume(it) },
                        onCyclePlaybackOrder = { SpatialPlayerRepository.cyclePlaybackOrderMode() },
                        onToggleQueuePopover = {
                            effectMenuOpen = false
                            companionQuickMenuKey = null
                            queuePopoverOpen = !queuePopoverOpen
                            localTouchEpoch++
                        },
                        onOpenPlayerStage = {
                            SpatialPlayerRepository.setSurfaceMode(StudioSurfaceMode.ORIGINAL_PLAYER_STAGE)
                            returnToMainStudio()
                        },
                        onReturnToMain = returnToMainStudio,
                        modifier = Modifier.weight(1f, fill = false),
                    )

                    // Dedicated [效果 | <动态专属控件>] pill directly adjacent to capsule (matches Main Stage)
                    val effectHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
                    val hideHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
                    var rightClusterRootLeftPx by remember { mutableFloatStateOf(0f) }
                    var effectBtnCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
                    var eyeBtnCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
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
                                        queuePopoverOpen = false
                                        companionQuickMenuKey = null
                                        effectMenuOpen = !effectMenuOpen
                                        localTouchEpoch++
                                    },
                                    active = effectMenuOpen,
                                    activeFill = GlassCyanFill,
                                    hoverGroup = effectHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                                    modifier = Modifier
                                        .size(34.dp)
                                        .onGloballyPositioned { coords ->
                                            effectBtnCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                                        },
                                ) {
                                    StyleListMenuGlyph(
                                        tint = if (effectMenuOpen) GlassCyanInk else GlassInkPrimary,
                                        size = 14.5.dp,
                                    )
                                }

                                StyleQuickControlsInlineBar(
                                    state = state,
                                    activeMode = currentEffectMode,
                                    isCompanion = true,
                                    expandedMenuKey = companionQuickMenuKey,
                                    onExpandedMenuKeyChange = { key ->
                                        if (key != null) {
                                            queuePopoverOpen = false
                                            effectMenuOpen = false
                                        }
                                        companionQuickMenuKey = key
                                        localTouchEpoch++
                                    },
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .liquidGlassBubble(shape = CircleShape)
                                    .spatialHoverEffectGroup(
                                        hideHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                                    )
                                    .onGloballyPositioned { coords ->
                                        eyeBtnCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                                    }
                                    .spatialHoverEffect()
                                    .clickable {
                                        queuePopoverOpen = false
                                        effectMenuOpen = false
                                        companionQuickMenuKey = null
                                        controlsVisible = false
                                        LaunchModeBus.setChromeForceHidden(true)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                EyeHideGlyph(tint = GlassInkPrimary, size = 20.dp)
                            }
                        }
                        if (!queuePopoverOpen && !effectMenuOpen && companionQuickMenuKey == null) {
                            if (!effectBtnCenterXPx.isNaN()) {
                                SpatialDwellTooltipPill(
                                    label = "效果",
                                    group = effectHoverGroup,
                                    anchorCenterXPx = effectBtnCenterXPx - rightClusterRootLeftPx,
                                    topOffsetDp = (-43).dp,
                                )
                            }
                            if (!eyeBtnCenterXPx.isNaN()) {
                                SpatialDwellTooltipPill(
                                    label = "隐藏界面",
                                    group = hideHoverGroup,
                                    anchorCenterXPx = eyeBtnCenterXPx - rightClusterRootLeftPx,
                                    topOffsetDp = (-43).dp,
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
private fun CompanionNowPlayingCapsule(
    trackTitle: String,
    trackArtist: String,
    trackAlbum: String,
    trackCoverUrl: String?,
    accentHex: Long,
    isPlaying: Boolean,
    isLiked: Boolean,
    isMuted: Boolean,
    appVolume: Float,
    playbackOrderMode: PlaybackOrderMode,
    queueCount: Int,
    queueOpen: Boolean,
    activeLyricSnippet: String?,
    telemetryFlow: StateFlow<PlaybackTelemetry>,
    onTogglePlayPause: () -> Unit,
    onPrevTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleMute: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onCyclePlaybackOrder: () -> Unit,
    onToggleQueuePopover: () -> Unit,
    onOpenPlayerStage: () -> Unit,
    onReturnToMain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalFoliaChromePalette.current
    val accentColor = Color(accentHex)
    val orderHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
    val volumeHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
    var boxRootLeftPx by remember { mutableFloatStateOf(0f) }
    var orderBtnRootCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
    var volBtnRootCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
    var speakerHovered by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.onGloballyPositioned { coords ->
            boxRootLeftPx = coords.positionInRoot().x
        },
    ) {
        Row(
            modifier = Modifier
                .widthIn(min = 500.dp, max = 640.dp)
                .liquidGlassBubble(shape = CircleShape)
                .padding(start = 16.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SpatialCoverImage(
                url = trackCoverUrl,
                accentColorHex = accentHex,
                contentDescription = trackTitle,
                cornerRadius = 12.dp,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CompanionThumbShape)
                    .border(0.5.dp, GlassCardBorder, CompanionThumbShape)
                    .spatialHoverEffect()
                    .clickable(onClick = onOpenPlayerStage),
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenPlayerStage),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = trackTitle,
                        style = PicoTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = GlassInkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (trackArtist.isNotBlank()) {
                        Text(
                            text = trackArtist,
                            style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                            color = GlassInkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Text(
                    text = activeLyricSnippet ?: trackAlbum.ifBlank { "轻触封面进入歌词页" },
                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                    color = if (activeLyricSnippet != null) GlassAmberInk else GlassInkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                CapsuleMiniProgressBar(
                    telemetryFlow = telemetryFlow,
                    accentColor = accentColor,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SpatialHoverBackingBox(
                    onClick = onPrevTrack,
                    modifier = Modifier.size(34.dp),
                ) {
                    SkipGlyph(forward = false, tint = GlassInkPrimary, size = 12.dp)
                }

                SpatialPlayPauseCircleButton(
                    onClick = onTogglePlayPause,
                    size = 38.dp,
                ) {
                    PlayPauseGlyph(
                        isPlaying = isPlaying,
                        tint = GlassPlayButtonIcon,
                        size = 14.dp,
                    )
                }

                SpatialHoverBackingBox(
                    onClick = onNextTrack,
                    modifier = Modifier.size(34.dp),
                ) {
                    SkipGlyph(forward = true, tint = GlassInkPrimary, size = 12.dp)
                }

                val likedTint = if (chrome.isDark) Color(0xFFFB7185) else Color(0xFFE11D48)
                SpatialHoverBackingBox(
                    onClick = onToggleLike,
                    active = isLiked,
                    activeFill = Color(0x33E11D48),
                    modifier = Modifier.size(34.dp),
                ) {
                    HeartGlyph(
                        filled = isLiked,
                        tint = if (isLiked) likedTint else GlassInkPrimary,
                        size = 13.dp,
                    )
                }

                SpatialHoverBackingBox(
                    onClick = onToggleMute,
                    active = isMuted,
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
                        muted = isMuted,
                        level = appVolume,
                        tint = if (isMuted) Color(0xFFDC2626) else GlassInkPrimary,
                        size = 14.dp,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(24.dp)
                    .background(GlassDivider),
            )

            SpatialHoverBackingBox(
                onClick = onCyclePlaybackOrder,
                hoverGroup = orderHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                modifier = Modifier
                    .size(34.dp)
                    .onGloballyPositioned { coords ->
                        orderBtnRootCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                    },
            ) {
                PlaybackOrderGlyph(
                    mode = playbackOrderMode,
                    tint = GlassInkPrimary,
                    size = 14.dp,
                )
            }

            SpatialHoverBackingRow(
                onClick = onToggleQueuePopover,
                active = queueOpen,
                activeFill = GlassChipActiveFill,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.height(34.dp),
            ) {
                QueueListGlyph(tint = GlassInkPrimary, size = 13.dp)
                Text(
                    text = "$queueCount",
                    style = PicoTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                    color = GlassInkSecondary,
                    maxLines = 1,
                )
            }

            SpatialHoverBackingRow(
                onClick = onReturnToMain,
                active = false,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
                modifier = Modifier.height(34.dp),
            ) {
                Text(
                    text = "主界面",
                    style = PicoTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = GlassNavInk,
                    maxLines = 1,
                )
            }
        }

        if (!queueOpen && !orderBtnRootCenterXPx.isNaN()) {
            SpatialDwellTooltipPill(
                label = playbackOrderMode.displayName,
                group = orderHoverGroup,
                anchorCenterXPx = orderBtnRootCenterXPx - boxRootLeftPx,
            )
        }
        if (!queueOpen && !volBtnRootCenterXPx.isNaN()) {
            SpatialHoverVolumePopover(
                volume = appVolume,
                isMuted = isMuted,
                group = volumeHoverGroup,
                anchorCenterXPx = volBtnRootCenterXPx - boxRootLeftPx,
                speakerPointerHovered = speakerHovered,
                onVolumeChange = onVolumeChange,
            )
        }
    }
}
