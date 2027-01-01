package com.example.foliaspatial.p7f3a9c12.ui.containers

import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foliaspatial.p7f3a9c12.model.FoliaVisualizerMode
import com.example.foliaspatial.p7f3a9c12.model.StudioSurfaceMode
import com.example.foliaspatial.p7f3a9c12.model.VisualizerStageSurface
import com.example.foliaspatial.p7f3a9c12.platform.LaunchModeBus
import com.example.foliaspatial.p7f3a9c12.player.SpatialPlayerRepository
import com.example.foliaspatial.p7f3a9c12.ui.components.DirectionalChevronGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.EyeHideGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.StyleListMenuGlyph
import com.example.foliaspatial.p7f3a9c12.ui.screens.COMPANION_WINDOW_ID
import com.example.foliaspatial.p7f3a9c12.ui.spatial.AudioEffectsProcessorPopover
import com.example.foliaspatial.p7f3a9c12.ui.spatial.EffectsPanelSurface
import com.example.foliaspatial.p7f3a9c12.ui.spatial.FoliaNowPlayingCapsule
import com.example.foliaspatial.p7f3a9c12.ui.spatial.FoliaUnifiedEffectsPanel
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassCyanFill
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassCyanInk
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassInkPrimary
import com.example.foliaspatial.p7f3a9c12.ui.spatial.GlassNavInk
import com.example.foliaspatial.p7f3a9c12.ui.spatial.PlaybackQueuePopover
import com.example.foliaspatial.p7f3a9c12.ui.spatial.ProvideFoliaChromeTheme
import com.example.foliaspatial.p7f3a9c12.ui.spatial.SpatialDwellTooltipAnchor
import com.example.foliaspatial.p7f3a9c12.ui.spatial.SpatialDwellTooltipPill
import com.example.foliaspatial.p7f3a9c12.ui.spatial.SpatialHoverBackingBox
import com.example.foliaspatial.p7f3a9c12.ui.spatial.SpatialMidgroundFocalLayer
import com.example.foliaspatial.p7f3a9c12.ui.spatial.StyleQuickControlsInlineBar
import com.example.foliaspatial.p7f3a9c12.ui.spatial.StyleQuickMenuPopoverOverlay
import com.example.foliaspatial.p7f3a9c12.ui.spatial.liquidGlassBubble
import com.example.foliaspatial.p7f3a9c12.ui.spatial.liquidGlassNavBubble
import com.example.foliaspatial.p7f3a9c12.ui.spatial.rememberCoverFluidPalette
import com.example.foliaspatial.p7f3a9c12.ui.spatial.rememberSpatialDwellAnchor
import com.example.foliaspatial.p7f3a9c12.ui.spatial.xrConsumePanelBackgroundTap
import com.example.foliaspatial.p7f3a9c12.ui.spatial.xrOutsideDismissTap
import com.example.foliaspatial.p7f3a9c12.ui.web.FoliaWebCanvas
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.foundation.layout.zOffset
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val COMPANION_TAG = "CompanionLyricsWindow"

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
    var audioFxPopoverOpen by remember { mutableStateOf(false) }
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

    val returnToMainStudio: (StudioSurfaceMode?) -> Unit = { targetSurface ->
        if (!handingOffToMain) {
            handingOffToMain = true
            scope.launch {
                queuePopoverOpen = false
                effectMenuOpen = false
                audioFxPopoverOpen = false
                companionQuickMenuKey = null
                if (targetSurface != null) {
                    SpatialPlayerRepository.setSurfaceMode(targetSurface)
                }
                SpatialPlayerRepository.syncVisualizerForStageTransition(
                    targetSurface = VisualizerStageSurface.MAIN_STAGE,
                    deferNoticeUntilMounted = true,
                )
                delay(100L)
                if (!LaunchModeBus.isMainStudioMounted.value) {
                    LaunchModeBus.openMainStudioActivity(context)
                    withTimeoutOrNull(1400L) {
                        LaunchModeBus.isMainStudioMounted.first { it }
                    }
                    if (LaunchModeBus.isMainStudioMounted.value) {
                        delay(120L)
                    }
                }
                if (LaunchModeBus.isMainStudioMounted.value) {
                    closeSelf()
                } else {
                    Log.w(COMPANION_TAG, "Main Studio did not mount within 1400ms; keeping Companion window open")
                    SpatialPlayerRepository.syncVisualizerForStageTransition(VisualizerStageSurface.COMPANION)
                    handingOffToMain = false
                }
            }
        }
    }

    DisposableEffect(Unit) {
        LaunchModeBus.setCompanionMounted(true)
        SpatialPlayerRepository.syncVisualizerForStageTransition(VisualizerStageSurface.COMPANION)
        SpatialPlayerRepository.flushPendingStageTransitionNotice()
        onDispose {
            LaunchModeBus.setCompanionMounted(false)
        }
    }

    LaunchedEffect(Unit) {
        LaunchModeBus.commands.collect { mode ->
            when (mode) {
                "close_companion" -> {
                    if (!LaunchModeBus.isMainStudioMounted.value) {
                        Log.w(COMPANION_TAG, "Ignoring close_companion while Main Studio is not mounted")
                    } else if (!handingOffToMain) {
                        handingOffToMain = true
                        delay(80L)
                        if (LaunchModeBus.isMainStudioMounted.value) {
                            closeSelf()
                        } else {
                            Log.w(COMPANION_TAG, "Main Studio unmounted before close_companion; keeping Companion open")
                            handingOffToMain = false
                        }
                    }
                }
                "restore_main" -> returnToMainStudio(null)
                "companion_effects_open" -> {
                    controlsVisible = true
                    queuePopoverOpen = false
                    effectMenuOpen = true
                }
                "companion_effects_close" -> {
                    effectMenuOpen = false
                    audioFxPopoverOpen = false
                }
                "audio_fx_open" -> {
                    controlsVisible = true
                    queuePopoverOpen = false
                    effectMenuOpen = true
                    audioFxPopoverOpen = true
                }
                "audio_fx_close" -> {
                    audioFxPopoverOpen = false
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

    LaunchedEffect(effectMenuOpen) {
        if (!effectMenuOpen) audioFxPopoverOpen = false
    }
    LaunchedEffect(controlsVisible, localTouchEpoch, busWakeEpoch, chromeForceHidden, queuePopoverOpen, effectMenuOpen, audioFxPopoverOpen, companionQuickMenuKey) {
        when {
            chromeForceHidden == true -> {
                controlsVisible = false
                queuePopoverOpen = false
                effectMenuOpen = false
                audioFxPopoverOpen = false
                companionQuickMenuKey = null
            }
            chromeForceHidden == false -> controlsVisible = true
            queuePopoverOpen || effectMenuOpen || audioFxPopoverOpen || companionQuickMenuKey != null -> {
                // Keep chrome open while user picks a visualizer effect, audio FX, quick tuning, or queued track.
            }
            controlsVisible -> {
                delay(3200L)
                controlsVisible = false
                queuePopoverOpen = false
                effectMenuOpen = false
                audioFxPopoverOpen = false
                companionQuickMenuKey = null
            }
        }
    }

    val showControls = chromeForceHidden != true && controlsVisible
    val hasActiveModViz = state.visualModsEnabled && !state.activeModVisualizerId.isNullOrBlank()
    val currentEffectMode = FoliaVisualizerMode.fromId(companionModeId)
    val isCompanionPendoloStereo = !hasActiveModViz && currentEffectMode == FoliaVisualizerMode.PENDOLO
    val isCompanionCladdaghStereo = !hasActiveModViz && currentEffectMode == FoliaVisualizerMode.CLADDAGH
    val isCompanionMidgroundStereo = isCompanionPendoloStereo || isCompanionCladdaghStereo
    val isCompanionMonetPortrait = !hasActiveModViz &&
        currentEffectMode == FoliaVisualizerMode.MONET &&
        state.visualConfig.monetShowPortrait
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
                    enabled = showControls && (effectMenuOpen || audioFxPopoverOpen || queuePopoverOpen || companionQuickMenuKey != null),
                ) {
                    effectMenuOpen = false
                    audioFxPopoverOpen = false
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

            // Complete 360° unclipped stereo Pendolo astrolabe OR flat 0° Claddagh Saturn orbit in transparent space
            if (isCompanionMidgroundStereo) {
                SpatialMidgroundFocalLayer(
                    visualizerMode = currentEffectMode,
                    palette = coverFluidPalette,
                    coverUrl = state.currentTrack?.coverUrl,
                    trackTitle = state.currentTrack?.title.orEmpty(),
                    trackArtist = state.currentTrack?.artist.orEmpty(),
                    accentHex = state.currentTrack?.paletteHint?.accentHex ?: state.visualConfig.palette.accentHex,
                    midZDp = if (isCompanionPendoloStereo) 12.dp else 8.dp,
                    mirrorLayout = state.visualConfig.mirrorLayoutEnabled,
                    rightOutOfFrameAllowed = true,
                    monetPortraitStyle = state.visualConfig.monetPortraitStyle,
                    claddaghShowAxisLine = state.visualConfig.claddaghShowAxisLine,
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
                spatialSplitDecor = isCompanionMidgroundStereo,
                edgeFeatherMask = !isCompanionMidgroundStereo && !isCompanionMonetPortrait,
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
                        when {
                            handingOffToMain -> 0f
                            isCompanionPendoloStereo -> 28.dp.toPx()
                            isCompanionCladdaghStereo -> 20.dp.toPx()
                            else -> 0f
                        }
                    },
            )

            // Floating status / incompatibility fallback notice pill at top center (always visible while active)
            AnimatedVisibility(
                visible = !state.statusBanner.isNullOrBlank(),
                enter = fadeIn(animationSpec = tween(180)),
                exit = fadeOut(animationSpec = tween(180)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
                    .zOffset { if (isCompanionMidgroundStereo) 54.dp.toPx() else 24.dp.toPx() },
            ) {
                Box(
                    modifier = Modifier
                        .liquidGlassBubble(shape = CircleShape)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = state.statusBanner.orEmpty(),
                        style = PicoTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = GlassInkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Refined centered Liquid Glass emblem when an instrumental / pure-music track is active.
            AnimatedVisibility(
                visible = state.isPureMusicTrack && !(showControls && queuePopoverOpen),
                enter = fadeIn(animationSpec = tween(240)),
                exit = fadeOut(animationSpec = tween(180)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 16.dp)
                    .zOffset { if (isCompanionMidgroundStereo) 32.dp.toPx() else 0f },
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
                    .zOffset { if (isCompanionMidgroundStereo) 48.dp.toPx() else 0f },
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

            // Side-by-side Floating Audio Effects Processor (compact height for Companion window)
            AnimatedVisibility(
                visible = showControls && effectMenuOpen && audioFxPopoverOpen,
                enter = fadeIn(animationSpec = tween(180)) + slideInHorizontally(initialOffsetX = { it / 6 }),
                exit = fadeOut(animationSpec = tween(140)) + slideOutHorizontally(targetOffsetX = { it / 6 }),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(top = 10.dp, bottom = 72.dp, end = 416.dp)
                    .zOffset { if (isCompanionMidgroundStereo) 52.dp.toPx() else 18.dp.toPx() },
            ) {
                AudioEffectsProcessorPopover(
                    eqState = state.audioEqState,
                    onToggleEnabled = { SpatialPlayerRepository.setAudioEqEnabled(it) },
                    onSelectPreset = { SpatialPlayerRepository.selectAudioEqPreset(it) },
                    onBandGainChange = { idx, db -> SpatialPlayerRepository.setAudioEqBandGain(idx, db) },
                    onEffectParamChange = { param, v -> SpatialPlayerRepository.setAudioEffectParam(param, v) },
                    onResetSlot = { SpatialPlayerRepository.resetActiveAudioEqSlot() },
                    onClose = { audioFxPopoverOpen = false },
                    compactHeight = true,
                )
            }

            // Unified right-docked Effects Panel (background type cleanly disabled for transparent Companion window)
            AnimatedVisibility(
                visible = showControls && effectMenuOpen,
                enter = slideInHorizontally(initialOffsetX = { it / 2 }) + fadeIn(animationSpec = tween(180)),
                exit = slideOutHorizontally(targetOffsetX = { it / 2 }) + fadeOut(animationSpec = tween(140)),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(top = 12.dp, bottom = 74.dp, end = 16.dp)
                    .zOffset { if (isCompanionMidgroundStereo) 48.dp.toPx() else 14.dp.toPx() },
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
                    isAudioFxProcessorOpen = audioFxPopoverOpen,
                    onOpenAudioFxProcessor = {
                        audioFxPopoverOpen = !audioFxPopoverOpen
                        localTouchEpoch++
                    },
                    onClose = {
                        effectMenuOpen = false
                        audioFxPopoverOpen = false
                    },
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
                    .zOffset { if (isCompanionMidgroundStereo) 48.dp.toPx() else 16.dp.toPx() },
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
                    .zOffset { if (isCompanionMidgroundStereo) 40.dp.toPx() else 0f },
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Left icon-only Back circle returning directly to the Library / Poster Wall (matches Collection & Lyrics Stage).
                    SpatialDwellTooltipAnchor(
                        label = "返回曲库",
                        showTooltip = !queuePopoverOpen && !effectMenuOpen && companionQuickMenuKey == null,
                        topOffsetDp = (-43).dp,
                    ) { triggerMod ->
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .liquidGlassNavBubble(shape = CircleShape)
                                .then(triggerMod)
                                .spatialHoverEffect()
                                .clickable {
                                    returnToMainStudio(StudioSurfaceMode.SPATIAL_EXPLORE_WALL)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            DirectionalChevronGlyph(pointLeft = true, tint = GlassNavInk, size = 18.dp)
                        }
                    }

                    FoliaNowPlayingCapsule(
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
                        telemetryFlow = SpatialPlayerRepository.telemetry,
                        onCoverClick = {
                            returnToMainStudio(StudioSurfaceMode.ORIGINAL_PLAYER_STAGE)
                        },
                        onTogglePlayPause = { SpatialPlayerRepository.togglePlayPause() },
                        onPrevTrack = { SpatialPlayerRepository.prevTrack() },
                        onNextTrack = { SpatialPlayerRepository.nextTrack() },
                        onToggleLike = { SpatialPlayerRepository.toggleLikeCurrentTrack() },
                        onToggleMute = { SpatialPlayerRepository.toggleMute() },
                        onVolumeChange = { SpatialPlayerRepository.setAppVolume(it) },
                        onCyclePlaybackOrder = { SpatialPlayerRepository.cyclePlaybackOrderMode() },
                        modifier = Modifier.weight(1f, fill = false),
                        capsuleModifier = Modifier.widthIn(min = 476.dp, max = 610.dp),
                        activeLyricSnippet = activeLyricSnippet,
                        showLiveLyricRow = true,
                        emptySubtitle = "轻触封面进入歌词页",
                        compactProgress = true,
                        contentPadding = PaddingValues(start = 16.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
                        horizontalSpacing = 8.dp,
                        showSectionDivider = true,
                        showPopovers = !queuePopoverOpen,
                        queueCount = state.queueTracks.size,
                        queueOpen = queuePopoverOpen,
                        onToggleQueuePopover = {
                            effectMenuOpen = false
                            companionQuickMenuKey = null
                            queuePopoverOpen = !queuePopoverOpen
                            localTouchEpoch++
                        },
                        companionActive = true,
                        companionTooltip = "返回歌词页",
                        onCompanionAction = {
                            returnToMainStudio(StudioSurfaceMode.ORIGINAL_PLAYER_STAGE)
                        },
                    )

                    // Dedicated [效果 | <动态专属控件>] pill directly adjacent to capsule (matches Main Stage)
                    val effectAnchor = rememberSpatialDwellAnchor()
                    var effectPillRootLeftPx by remember { mutableFloatStateOf(0f) }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.onGloballyPositioned { coords ->
                                effectPillRootLeftPx = coords.positionInRoot().x
                            },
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
                                    hoverGroup = effectAnchor.triggerBehavior(),
                                    modifier = Modifier
                                        .size(34.dp)
                                        .then(effectAnchor.trackPositionModifier()),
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

                            if (!queuePopoverOpen && !effectMenuOpen && companionQuickMenuKey == null && effectAnchor.isMeasured) {
                                SpatialDwellTooltipPill(
                                    label = "效果",
                                    group = effectAnchor.group,
                                    anchorCenterXPx = effectAnchor.relativeCenterXPx(effectPillRootLeftPx),
                                    topOffsetDp = (-43).dp,
                                )
                            }
                        }

                        SpatialDwellTooltipAnchor(
                            label = "隐藏界面",
                            showTooltip = !queuePopoverOpen && !effectMenuOpen && companionQuickMenuKey == null,
                            topOffsetDp = (-43).dp,
                        ) { triggerMod ->
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .liquidGlassBubble(shape = CircleShape)
                                    .then(triggerMod)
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
                    }
                }
            }
        }
    }
}
