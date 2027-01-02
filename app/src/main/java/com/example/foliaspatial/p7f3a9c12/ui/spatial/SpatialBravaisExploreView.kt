package com.example.foliaspatial.p7f3a9c12.ui.spatial

import android.graphics.RuntimeShader
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween as composeTween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.foliaspatial.p7f3a9c12.model.AiDualTheme
import com.example.foliaspatial.p7f3a9c12.model.ArtistProfileData
import com.example.foliaspatial.p7f3a9c12.model.BravaisDisplayMode
import com.example.foliaspatial.p7f3a9c12.model.ExploreCategory
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.PlaybackTelemetry
import com.example.foliaspatial.p7f3a9c12.model.PlayerUiState
import com.example.foliaspatial.p7f3a9c12.model.PlaylistTile
import com.example.foliaspatial.p7f3a9c12.model.QrLoginPlatform
import com.example.foliaspatial.p7f3a9c12.model.SpatialSearchDockSide
import com.example.foliaspatial.p7f3a9c12.model.ThemePaletteId
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.platform.LaunchModeBus
import com.example.foliaspatial.p7f3a9c12.player.SpatialPlayerRepository
import com.pico.spatial.ui.foundation.effect3d.rotate3D
import com.pico.spatial.ui.foundation.geometry.Rotation3D
import com.pico.spatial.ui.foundation.geometry.RotationAxis3D
import com.pico.spatial.ui.foundation.layout.offset
import com.pico.spatial.ui.foundation.layout.zOffset
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// Authentic Desktop Folia editorial tokens & lattice metrics shared across ui.spatial.
internal val BravaisWarmGold = Color(0xFFF5B841)
internal val HorizontalFadeWidthDp: Dp = 192.dp // Per-pixel horizontal edge fade band on left/right
internal val HorizontalFadeEdgeInsetDp: Dp = 14.dp // Pixels reach alpha=0 slightly inside viewport edge
internal val VerticalFadeWidthDp: Dp = 42.dp // Narrow vertical edge transition band on top/bottom
internal val VerticalFadeEdgeInsetDp: Dp = 2.dp // Pixels reach alpha=0 cleanly at safeTop / safeBottom
internal val RotateBleed: Dp = 440.dp // Oversizes rotated SpaceRenderNode far beyond viewport so -4 deg edges never clip tiles
private const val HOME_TILT_DEG = 0f
private const val COLLECTION_TILT_DEG = -4f

/**
 * Authentic Desktop `folia-major` infinite 2D Bravais lattice wall for PICO OS 6 (v0.8).
 *
 * Key upgrades:
 * - Zero-recomposition 90 Hz pan/fling: coarse `90.dp` culling step + RenderThread `graphicsLayer` translation.
 * - Dual display modes:
 *   - `FEATHERED_BORDERLESS` (`无界羽化`, default): culls tiles cut by `safeBounds` and gently fades
 *     outer-band tiles semi-transparently (rotation-aware in `-4°` Collection mode).
 *   - `CLASSIC_RECT` (`满幅海报`): clean rounded-rect viewport strictly inside `safeBounds`.
 * - Zero overlap with top menu bar or bottom playback capsule in either mode.
 * - Multi-tier physical stereo Z depths across Hero / Medium / Small covers + unclipped compact text plane.
 * - Textured obsidian `-4°` Collection spine with `.requiredHeight(viewportH + 400.dp)` (zero bottom cutoff)
 *   and `+ 加入队列`.
 * - Redesigned bottom capsule with generous left cover inset, `⏮ / ▶⏸ / ⏭ / 顺序 / 队列 / 悬浮歌词`,
 *   and floating `PlaybackQueuePopover`.
 */
@Composable
fun SpatialBravaisExploreView(
    state: PlayerUiState,
    onSelectSource: (MusicSourceType) -> Unit,
    onSelectCategory: (ExploreCategory) -> Unit,
    onToggleDisplayMode: () -> Unit,
    onRefreshExplore: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onOpenTile: (PlaylistTile) -> Unit,
    onCloseExpandedTile: () -> Unit,
    onPlayTrack: (TrackItem) -> Unit,
    onPlayAllExpanded: () -> Unit,
    onAppendExpandedToQueue: () -> Unit,
    onOpenQrLogin: (QrLoginPlatform) -> Unit,
    onSwitchPlatformQr: (QrLoginPlatform) -> Unit,
    onSubmitManualCookie: (QrLoginPlatform, String) -> Unit,
    onCloseQrLogin: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onCyclePlaybackOrder: () -> Unit,
    onPlayQueueTrack: (TrackItem) -> Unit,
    onRemoveQueueTrack: (String) -> Unit,
    onEnterPlayerStage: () -> Unit,
    onEnterCompanion: () -> Unit,
    modifier: Modifier = Modifier,
    effectsPanelOpen: Boolean = false,
    onToggleEffectsPanel: () -> Unit = {},
    settingsModalOpen: Boolean = false,
    onOpenSettings: () -> Unit = {},
    stageReturnNonce: Int = 0,
    onPlayCollectionTrack: (TrackItem) -> Unit = onPlayTrack,
    onShufflePlayExpanded: () -> Unit = onPlayAllExpanded,
    homePanState: MutableState<Offset> = remember { mutableStateOf(Offset.Zero) },
    telemetryFlow: StateFlow<PlaybackTelemetry> = SpatialPlayerRepository.telemetry,
) {
    val expandedTile = state.expandedTile
    val activeArtistProfile = state.activeArtistProfile
    val isCollectionMode = expandedTile != null
    val isAlbumPosterMode = expandedTile != null && expandedTile.isAlbumCollection()
    val isArtistMode = activeArtistProfile != null && expandedTile == null
    val isWidePosterMode = isArtistMode || isAlbumPosterMode
    val isSubWallMode = isCollectionMode || isArtistMode
    val activeSubWallId: String? = when {
        expandedTile != null -> "col:${expandedTile.id}"
        activeArtistProfile != null -> "artist:${activeArtistProfile.sourceType.name}:${activeArtistProfile.artistName}:${state.artistShowingAllSongs}"
        else -> null
    }
    val displayMode = state.bravaisDisplayMode
    val fadeEnabled = displayMode == BravaisDisplayMode.FEATHERED_BORDERLESS

    val chrome = LocalFoliaChromePalette.current
    val wallIsDaylight = !chrome.isDark
    val activeWallAiTheme = state.activeSongAiTheme?.takeIf { state.aiThemeActiveForCurrentTrack }
    val wallBackdropPalette = rememberCoverFluidPalette(
        coverUrl = activeArtistProfile?.avatarUrl ?: state.currentTrack?.coverUrl ?: expandedTile?.coverUrl,
        fallback = state.visualConfig.palette,
        useCoverThemeColors = state.visualConfig.useCoverThemeColors,
        isDaylight = wallIsDaylight,
        aiThemeOverride = activeWallAiTheme,
    )
    val targetWallBackdropColor = if (!wallIsDaylight) {
        lerp(Color(0xFF040508), wallBackdropPalette.deepBase, 0.34f)
    } else if (isSubWallMode) {
        // Deeper cool slate-porcelain behind the -4° / -10° sub-wall seam so it floats unmistakably
        lerp(Color(0xFFB4BFCE), wallBackdropPalette.secondary, 0.16f)
    } else {
        lerp(Color(0xFFC8D0DC), wallBackdropPalette.secondary, 0.14f)
    }
    val wallBackdropColor by animateColorAsState(
        targetValue = targetWallBackdropColor,
        animationSpec = composeTween(durationMillis = 280),
        label = "wallBackdropColor",
    )

    val targetGravityColor = resolveWallThemeHaloColor(
        palette = state.visualConfig.palette,
        useCoverThemeColors = state.visualConfig.useCoverThemeColors,
        activeAiTheme = activeWallAiTheme,
        coverPalette = wallBackdropPalette,
        isDaylight = wallIsDaylight,
    )
    val gravityColorState = animateColorAsState(
        targetValue = targetGravityColor,
        animationSpec = composeTween(durationMillis = 520),
        label = "coverColorGravity",
    )

    val isPendingStageReturnOnMount = stageReturnNonce > lastConsumedStageReturnNonce
    val isColdLaunchOnMount = !hasPlayedInitialAppEntrance && !isPendingStageReturnOnMount
    // Process-once 3-stage cold-launch entrance:
    // Phase A: Dimmed Bravais backdrop & outer portal glow emerge from dark space while tiles stay hidden.
    // Phase B: Diagonal top-left -> bottom-right focus-fade-in (same lift/scale/fade as source switch).
    // Phase C: Floating top bar & bottom playback capsule fade in smoothly after the tiles settle.
    val backdropEntranceState = remember {
        mutableFloatStateOf(if (hasPlayedInitialAppEntrance || isPendingStageReturnOnMount) 1f else 0f)
    }
    val entranceProgressState = remember { mutableFloatStateOf(1f) }
    var topChromeEntranceVisible by remember { mutableStateOf(hasPlayedInitialAppEntrance || isPendingStageReturnOnMount) }
    var bottomChromeEntranceVisible by remember { mutableStateOf(hasPlayedInitialAppEntrance || isPendingStageReturnOnMount) }
    var entranceRunId by remember { mutableIntStateOf(if (hasPlayedInitialAppEntrance || isPendingStageReturnOnMount) 0 else 1) }
    var entranceFrozen by remember { mutableStateOf(false) }

    val wallTransition = remember {
        BravaisWallTransitionController().apply {
            if (isPendingStageReturnOnMount) {
                begin(
                    kind = BravaisWallTransitionKind.STAGE_RETURN_LIFT_IN,
                    snapshot = null,
                    originScreenPx = Offset.Zero,
                    radialFlip = false,
                )
            } else if (isColdLaunchOnMount) {
                beginColdLaunchHold()
            }
        }
    }
    val isColdLaunchActive = wallTransition.isActiveState.value &&
        wallTransition.kind == BravaisWallTransitionKind.COLD_LAUNCH_LIFT_IN

    // Unified transition & Collection / Artist Poster seam retention state (prevents 1-frame blink or tile overlap).
    var exitingSeamTile by remember { mutableStateOf<PlaylistTile?>(null) }
    var exitingArtistProfile by remember { mutableStateOf<ArtistProfileData?>(null) }
    var exitingArtistAllSongs by remember { mutableStateOf(false) }
    var exitingSeamTrackCount by remember { mutableIntStateOf(0) }
    var exitingSeamCollapsed by remember { mutableStateOf(false) }
    var holdExitSeamGapOpen by remember { mutableStateOf(false) }
    val prevSourceRef = remember { arrayOf(state.currentSource) }
    val prevCategoryRef = remember { arrayOf(state.exploreCategory) }
    val prevSubWallIdRef = remember { arrayOf(activeSubWallId) }
    val prevExpandedTileRef = remember { arrayOf<PlaylistTile?>(expandedTile) }
    val prevArtistProfileRef = remember { arrayOf<ArtistProfileData?>(if (isArtistMode) activeArtistProfile else null) }
    val prevArtistAllSongsRef = remember { booleanArrayOf(state.artistShowingAllSongs) }
    val prevExpandedTrackCountRef = remember { intArrayOf(0) }
    val prevExpandedCollapsedRef = remember { booleanArrayOf(false) }
    val prevStageReturnNonceRef = remember { intArrayOf(lastConsumedStageReturnNonce) }
    val lastViewportWidthDpState = remember { mutableFloatStateOf(1380f) }

    var collectionFilterQuery by remember { mutableStateOf("") }
    var isSpineCollapsed by remember { mutableStateOf(false) }
    var queuePopoverOpen by remember { mutableStateOf(false) }
    var playlistPickerOpen by remember { mutableStateOf(false) }
    var pendingLocateTrackId by remember { mutableStateOf<String?>(null) }

    val pendingExitSeamTile = if (expandedTile == null &&
        exitingSeamTile == null &&
        prevExpandedTileRef[0] != null &&
        stageReturnNonce == prevStageReturnNonceRef[0] &&
        entranceProgressState.floatValue >= 0.999f &&
        !isColdLaunchActive
    ) {
        prevExpandedTileRef[0]
    } else {
        null
    }
    val pendingExitArtistProfile = if (!isArtistMode &&
        exitingArtistProfile == null &&
        prevArtistProfileRef[0] != null &&
        stageReturnNonce == prevStageReturnNonceRef[0] &&
        entranceProgressState.floatValue >= 0.999f &&
        !isColdLaunchActive
    ) {
        prevArtistProfileRef[0]
    } else {
        null
    }
    val pendingEnterSubWall = prevSubWallIdRef[0] == null &&
        activeSubWallId != null &&
        stageReturnNonce == prevStageReturnNonceRef[0] &&
        entranceProgressState.floatValue >= 0.999f &&
        !isColdLaunchActive
    val renderedSeamTile = expandedTile ?: exitingSeamTile ?: pendingExitSeamTile
    val isRenderedAlbumPoster = renderedSeamTile != null && renderedSeamTile.isAlbumCollection()
    val renderedArtistProfile = if (renderedSeamTile == null) {
        (if (isArtistMode) activeArtistProfile else null) ?: exitingArtistProfile ?: pendingExitArtistProfile
    } else {
        null
    }
    val renderedArtistAllSongs = if (isArtistMode) {
        state.artistShowingAllSongs
    } else if (exitingArtistProfile != null) {
        exitingArtistAllSongs
    } else {
        prevArtistAllSongsRef[0]
    }
    val renderedSeamCollapsed = when {
        expandedTile != null -> isSpineCollapsed
        exitingSeamTile != null -> exitingSeamCollapsed
        else -> prevExpandedCollapsedRef[0]
    }
    val effectiveSeamOpen = isSubWallMode ||
        exitingSeamTile != null ||
        pendingExitSeamTile != null ||
        holdExitSeamGapOpen
    val targetTiltDeg = when {
        isArtistMode ->
            if (state.artistAlbumFilterQuery.isNotBlank()) HOME_TILT_DEG else ARTIST_POSTER_TILT_DEG
        isAlbumPosterMode ->
            if (collectionFilterQuery.isNotBlank()) HOME_TILT_DEG else ALBUM_POSTER_TILT_DEG
        effectiveSeamOpen -> COLLECTION_TILT_DEG
        else -> HOME_TILT_DEG
    }
    val isTiltingIn = targetTiltDeg != HOME_TILT_DEG

    val tiltDegState = animateFloatAsState(
        targetValue = targetTiltDeg,
        animationSpec = if (isTiltingIn) {
            composeTween(
                durationMillis = 950,
                delayMillis = 120,
                easing = CubicBezierEasing(0.45f, 0f, 0.2f, 1f),
            )
        } else {
            composeTween(
                durationMillis = 500,
                delayMillis = 0,
                easing = CubicBezierEasing(0.45f, 0f, 0.2f, 1f),
            )
        },
        label = "bravaisTiltDeg",
    )

    val activeLyricSnippet = remember(state.parsedLyrics, state.activeLyric.activeLineIndex) {
        state.parsedLyrics.getOrNull(state.activeLyric.activeLineIndex)?.text?.takeIf { it.isNotBlank() }
    }

    val activeAccount = when (state.currentSource) {
        MusicSourceType.QQ_MUSIC -> state.qqAccount
        MusicSourceType.KUGOU_MUSIC -> state.kugouAccount
        MusicSourceType.BODIAN_MUSIC -> state.bodianAccount
        MusicSourceType.YOUTUBE_MUSIC -> state.youtubeMusicAccount
        else -> state.neteaseAccount
    }
    val qrTargetPlatform = when (state.currentSource) {
        MusicSourceType.QQ_MUSIC -> QrLoginPlatform.QQ
        MusicSourceType.KUGOU_MUSIC -> QrLoginPlatform.KUGOU
        MusicSourceType.BODIAN_MUSIC -> QrLoginPlatform.BODIAN
        MusicSourceType.YOUTUBE_MUSIC -> QrLoginPlatform.YOUTUBE_MUSIC
        else -> QrLoginPlatform.NETEASE
    }
    val supportsWebLogin = state.currentSource == MusicSourceType.QQ_MUSIC ||
        state.currentSource == MusicSourceType.KUGOU_MUSIC ||
        state.currentSource == MusicSourceType.BODIAN_MUSIC ||
        state.currentSource == MusicSourceType.YOUTUBE_MUSIC ||
        state.currentSource == MusicSourceType.NETEASE_CLOUD

    val homeIcePhysics = rememberBravaisIceSkatePhysics(
        initialPan = homePanState.value,
        externalPanSink = homePanState,
    )
    val collectionIcePhysics = rememberBravaisIceSkatePhysics(
        initialPan = Offset.Zero,
    )
    val collectionPanState = collectionIcePhysics.renderPanState
    val activeIcePhysics = if (isSubWallMode) collectionIcePhysics else homeIcePhysics
    val activeIcePhysicsUpdated by rememberUpdatedState(activeIcePhysics)
    val currentIsCollection by rememberUpdatedState(isSubWallMode)
    val artistPosterTargetWidthDp = computeArtistPosterSeamWidthDp(lastViewportWidthDpState.floatValue)
    val resolvedOpenSeamWidthDp = when {
        renderedArtistProfile != null || isRenderedAlbumPoster -> artistPosterTargetWidthDp
        renderedSeamCollapsed -> CollectionSeamCollapsedWidth.value
        else -> CollectionSeamFullWidth.value
    }
    val seamWidthDpState = animateFloatAsState(
        targetValue = resolvedOpenSeamWidthDp,
        animationSpec = composeTween(durationMillis = 280),
        label = "collectionSeamWidthDp",
    )
    val targetWallSeamGapDp = if (effectiveSeamOpen) {
        resolvedOpenSeamWidthDp
    } else {
        0f
    }
    val animatedWallSeamGapDpState = animateFloatAsState(
        targetValue = targetWallSeamGapDp,
        animationSpec = composeTween(
            durationMillis = 360,
            easing = CubicBezierEasing(0.65f, 0f, 0.35f, 1f),
        ),
        label = "bravaisWallSeamGapDp",
    )
    val lastStableSnapshotRef = remember { arrayOf<BravaisWallTransitionSnapshot?>(null) }
    val lastCollectionSnapshotRef = remember { arrayOf<BravaisWallTransitionSnapshot?>(null) }
    val transitionTokenRef = remember { intArrayOf(0) }
    val lastTappedScreenPosRef = remember { arrayOf<Offset?>(null) }
    val seamFlipRotY = remember {
        Animatable(if (isSubWallMode && !isPendingStageReturnOnMount) 0f else -90f)
    }
    val seamFlipRotYState = remember { seamFlipRotY.asState() }
    val posterCrossfadeAlpha = remember { Animatable(1f) }
    val posterCrossfadeAlphaState = remember { posterCrossfadeAlpha.asState() }

    // Dwell-hover 6×6 block reflow controller (zero-recomposition 90 Hz animation).
    val reflowController = remember { BravaisBlockReflowController() }
    val rawHoveredTileKeyState = remember { mutableStateOf<HoveredBravaisTileKey?>(null) }
    val stableHoveredTileKeyState = remember { mutableStateOf<HoveredBravaisTileKey?>(null) }
    val isHoveringQuickActionsState = remember { mutableStateOf(false) }

    val isReflowAnimating = reflowController.isAnimatingState.value
    LaunchedEffect(isReflowAnimating, reflowController) {
        if (!isReflowAnimating) return@LaunchedEffect
        while (true) {
            val keepRunning = withFrameNanos { _ ->
                reflowController.stepFrame(android.os.SystemClock.uptimeMillis())
            }
            if (!keepRunning) break
        }
    }

    LaunchedEffect(settingsModalOpen, state.qrLoginState.visible) {
        if (settingsModalOpen || state.qrLoginState.visible) {
            queuePopoverOpen = false
            playlistPickerOpen = false
        }
    }

    LaunchedEffect(entranceRunId, entranceFrozen) {
        if (entranceRunId == 0 || entranceFrozen) return@LaunchedEffect
        hasPlayedInitialAppEntrance = true
        entranceProgressState.floatValue = 1f
        backdropEntranceState.floatValue = 0f
        topChromeEntranceVisible = false
        bottomChromeEntranceVisible = false
        reflowController.collapseImmediate()
        rawHoveredTileKeyState.value = null
        stableHoveredTileKeyState.value = null
        isHoveringQuickActionsState.value = false
        val myColdToken = ++transitionTokenRef[0]
        wallTransition.beginColdLaunchHold()

        try {
            // Phase A (~250ms): Dimmed Bravais backdrop & outer portal glow emerge briskly from dark space
            // (cubic ease-out) while tiles stay cleanly hidden via COLD_LAUNCH_LIFT_IN at elapsedMs = 0f.
            val phaseADurationMs = 250f
            var phaseALastNs = 0L
            var phaseAElapsedMs = 0f
            while (phaseAElapsedMs < phaseADurationMs) {
                val dtMs = withFrameNanos { nowNs ->
                    val dt = if (phaseALastNs == 0L) 16f else ((nowNs - phaseALastNs) / 1_000_000f).coerceIn(0f, 50f)
                    phaseALastNs = nowNs
                    dt
                }
                if (transitionTokenRef[0] != myColdToken) return@LaunchedEffect
                phaseAElapsedMs = (phaseAElapsedMs + dtMs).coerceAtMost(phaseADurationMs)
                val u = (phaseAElapsedMs / phaseADurationMs).coerceIn(0f, 1f)
                val inv = 1f - u
                backdropEntranceState.floatValue = 1f - inv * inv * inv
            }
            backdropEntranceState.floatValue = 1f

            // Wait up to 850ms (max) after Phase A ONLY if exploreTiles or initial tile covers
            // haven't baked yet so the diagonal wave reveals album covers instead of blank boxes.
            val waitStartNs = System.nanoTime()
            val maxWaitNs = 850_000_000L
            while (SpatialPlayerRepository.state.value.exploreTiles.isEmpty() &&
                (System.nanoTime() - waitStartNs) < maxWaitNs
            ) {
                val waitedNs = System.nanoTime() - waitStartNs
                if (waitedNs > 320_000_000L && !SpatialPlayerRepository.state.value.isLoadingExplore) break
                withFrameNanos { }
                if (transitionTokenRef[0] != myColdToken) return@LaunchedEffect
            }
            val targetTiles = minOf(12, SpatialPlayerRepository.state.value.exploreTiles.size)
            if (targetTiles > 0) {
                while (BravaisTileTextureCache.cachedTileCount() < targetTiles &&
                    (System.nanoTime() - waitStartNs) < maxWaitNs
                ) {
                    withFrameNanos { }
                    if (transitionTokenRef[0] != myColdToken) return@LaunchedEffect
                }
            }

            // Phase B (760ms): Diagonal top-left -> bottom-right focus-fade-in wave matching
            // source-switch LIFT_WAVE_SOURCE enter phase (48.dp lift, 30ms/cell stagger, 420ms drop/scale/fade).
            // Pre-mounted top & bottom chrome fade in smoothly on RenderThread mid-wave (240ms / 320ms)
            // with zero first-mount composition hitch!
            wallTransition.launchColdLaunchWave()
            var phaseBLastNs = 0L
            var phaseBElapsedMs = 0f
            var topRevealed = false
            var bottomRevealed = false
            while (phaseBElapsedMs < COLD_LAUNCH_TOTAL_MS) {
                val dtMs = withFrameNanos { nowNs ->
                    val dt = if (phaseBLastNs == 0L) 16f else ((nowNs - phaseBLastNs) / 1_000_000f).coerceIn(0f, 50f)
                    phaseBLastNs = nowNs
                    dt
                }
                if (transitionTokenRef[0] != myColdToken) return@LaunchedEffect
                phaseBElapsedMs = (phaseBElapsedMs + dtMs).coerceAtMost(COLD_LAUNCH_TOTAL_MS)
                wallTransition.elapsedMsState.floatValue = phaseBElapsedMs
                if (!topRevealed && phaseBElapsedMs >= 240f) {
                    topRevealed = true
                    topChromeEntranceVisible = true
                }
                if (!bottomRevealed && phaseBElapsedMs >= 320f) {
                    bottomRevealed = true
                    bottomChromeEntranceVisible = true
                }
            }
            wallTransition.finish()
            topChromeEntranceVisible = true
            bottomChromeEntranceVisible = true
        } finally {
            if (transitionTokenRef[0] == myColdToken) {
                if (wallTransition.kind == BravaisWallTransitionKind.COLD_LAUNCH_LIFT_IN) {
                    wallTransition.finish()
                }
                if (!entranceFrozen) {
                    backdropEntranceState.floatValue = 1f
                    topChromeEntranceVisible = true
                    bottomChromeEntranceVisible = true
                }
            }
        }
    }

    val rootDensityPx = LocalDensity.current.density
    val recenterCollectionSpine: () -> Unit = {
        val start = collectionIcePhysics.renderPanState.value
        val targetXPx = if (isWidePosterMode) {
            val vwDp = lastViewportWidthDpState.floatValue
            val seamDp = computeArtistPosterSeamWidthDp(vwDp)
            (vwDp * 0.145f - (vwDp - seamDp) * 0.5f) * rootDensityPx
        } else {
            0f
        }
        collectionIcePhysics.animateTo(Offset(targetXPx, start.y), durationMs = 260L)
    }

    LaunchedEffect(Unit) {
        LaunchModeBus.commands.collect { mode ->
            when (mode) {
                "queue_open" -> {
                    playlistPickerOpen = false
                    queuePopoverOpen = true
                }
                "queue_close" -> queuePopoverOpen = false
                "queue_toggle" -> {
                    val next = !queuePopoverOpen
                    if (next) playlistPickerOpen = false
                    queuePopoverOpen = next
                }
                "playlist_picker_open" -> {
                    queuePopoverOpen = false
                    playlistPickerOpen = true
                }
                "playlist_picker_close" -> playlistPickerOpen = false
                "playlist_picker_toggle" -> {
                    val next = !playlistPickerOpen
                    if (next) queuePopoverOpen = false
                    playlistPickerOpen = next
                }
                "spine_collapse" -> isSpineCollapsed = true
                "spine_expand" -> isSpineCollapsed = false
                "spine_toggle" -> isSpineCollapsed = !isSpineCollapsed
                "pan_collection_left" -> collectionIcePhysics.snapTo(Offset(-280f, 0f))
                "pan_collection_right" -> collectionIcePhysics.snapTo(Offset(280f, 0f))
                "pan_collection_far_left" -> collectionIcePhysics.snapTo(Offset(-1600f, 0f))
                "pan_collection_far_right" -> collectionIcePhysics.snapTo(Offset(1600f, 0f))
                "recenter_spine" -> recenterCollectionSpine()
                "pan_home_far" -> homeIcePhysics.snapTo(Offset(-5400f, 0f))
                "pan_reset" -> {
                    homeIcePhysics.snapTo(Offset.Zero)
                    collectionIcePhysics.snapTo(Offset.Zero)
                }
                "reflow_expand_center" -> {
                    val itemsNow = SpatialPlayerRepository.state.value.let { st ->
                        if (st.expandedTile != null) {
                            (if (st.expandedTileTracks.isNotEmpty()) st.expandedTileTracks else st.expandedTile.preloadedTracks).size
                        } else {
                            st.exploreTiles.size
                        }
                    }
                    if (itemsNow > 0) {
                        val slotIndex = 1
                        val itemIdx = mapIceSkateItemIndex(0, 0, slotIndex, itemsNow)
                        if (itemIdx in 0 until itemsNow) {
                            reflowController.expand(
                                blockCol = 0,
                                blockRow = 0,
                                slotIndex = slotIndex,
                                itemIndex = itemIdx,
                                nowMs = android.os.SystemClock.uptimeMillis(),
                            )
                        }
                    }
                }
                "reflow_collapse" -> {
                    reflowController.collapse(android.os.SystemClock.uptimeMillis())
                }
                "replay_entrance" -> {
                    transitionTokenRef[0] += 1
                    entranceFrozen = false
                    entranceProgressState.floatValue = 1f
                    backdropEntranceState.floatValue = 0f
                    topChromeEntranceVisible = false
                    bottomChromeEntranceVisible = false
                    wallTransition.beginColdLaunchHold()
                    entranceRunId += 1
                }
                else -> {
                    if (mode.startsWith("entrance_phase_")) {
                        val pct = mode.removePrefix("entrance_phase_").toIntOrNull()
                        if (pct != null) {
                            hasPlayedInitialAppEntrance = true
                            transitionTokenRef[0] += 1
                            val p = (pct / 100f).coerceIn(0f, 1f)
                            entranceFrozen = true
                            entranceProgressState.floatValue = 1f
                            when {
                                p <= 0.25f -> {
                                    val u = (p / 0.25f).coerceIn(0f, 1f)
                                    val inv = 1f - u
                                    backdropEntranceState.floatValue = 1f - inv * inv * inv
                                    wallTransition.beginColdLaunchHold()
                                    topChromeEntranceVisible = false
                                    bottomChromeEntranceVisible = false
                                }
                                p < 0.85f -> {
                                    backdropEntranceState.floatValue = 1f
                                    val waveU = ((p - 0.25f) / 0.60f).coerceIn(0f, 1f)
                                    wallTransition.beginColdLaunchHold()
                                    wallTransition.elapsedMsState.floatValue = waveU * COLD_LAUNCH_TOTAL_MS
                                    topChromeEntranceVisible = waveU >= (680f / COLD_LAUNCH_TOTAL_MS)
                                    bottomChromeEntranceVisible = false
                                }
                                else -> {
                                    backdropEntranceState.floatValue = 1f
                                    wallTransition.finish()
                                    topChromeEntranceVisible = true
                                    bottomChromeEntranceVisible = true
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val rawCollectionTracks = remember(expandedTile?.id, state.expandedTileTracks, expandedTile?.preloadedTracks) {
        if (state.expandedTileTracks.isNotEmpty()) state.expandedTileTracks
        else expandedTile?.preloadedTracks.orEmpty()
    }
    val filteredCollectionTracks = remember(rawCollectionTracks, collectionFilterQuery) {
        val q = collectionFilterQuery.trim()
        if (q.isEmpty()) {
            rawCollectionTracks.mapIndexed { idx, track -> idx to track }
        } else {
            rawCollectionTracks.mapIndexedNotNull { idx, track ->
                val matches = track.title.contains(q, ignoreCase = true) ||
                    track.artist.contains(q, ignoreCase = true) ||
                    track.album.contains(q, ignoreCase = true)
                if (matches) idx to track else null
            }
        }
    }

    val rawArtistAlbums = activeArtistProfile?.albums.orEmpty()
    val filteredArtistAlbums = remember(rawArtistAlbums, state.artistAlbumFilterQuery) {
        val q = state.artistAlbumFilterQuery.trim()
        if (q.isEmpty()) {
            rawArtistAlbums
        } else {
            rawArtistAlbums.filter { album ->
                album.title.contains(q, ignoreCase = true) ||
                    album.subtitle.contains(q, ignoreCase = true)
            }
        }
    }
    val artistAllSongsList = remember(activeArtistProfile) {
        val p = activeArtistProfile ?: return@remember emptyList()
        p.allSongs.ifEmpty { p.topSongs }
    }

    val albumWallArtPlan = remember(isAlbumPosterMode, expandedTile, rawCollectionTracks, collectionFilterQuery) {
        if (isAlbumPosterMode && expandedTile != null && collectionFilterQuery.isBlank()) {
            resolveAlbumWallArtPlan(expandedTile, rawCollectionTracks)
        } else {
            null
        }
    }
    val albumMosaicUrl = if (albumWallArtPlan?.mode == AlbumWallArtMode.MOSAIC) {
        albumWallArtPlan.mosaicCoverUrl
    } else {
        null
    }
    val appCtxForMosaic = LocalContext.current.applicationContext
    var albumMosaicBitmap by remember(albumMosaicUrl) {
        mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(
            albumMosaicUrl?.let { SpatialCoverCache.normalizeUrl(it) }?.let { SpatialCoverCache.getMemory(it) },
        )
    }
    LaunchedEffect(albumMosaicUrl) {
        val url = albumMosaicUrl ?: run {
            albumMosaicBitmap = null
            return@LaunchedEffect
        }
        val loaded = SpatialCoverCache.load(appCtxForMosaic, url)
        if (loaded != null) {
            albumMosaicBitmap = loaded
        }
    }

    val iceSkateItems: List<BravaisIceSkateItem> = remember(
        isCollectionMode,
        isArtistMode,
        state.exploreTiles,
        expandedTile,
        filteredCollectionTracks,
        rawCollectionTracks.size,
        albumWallArtPlan,
        activeArtistProfile,
        filteredArtistAlbums,
        artistAllSongsList,
        state.artistShowingAllSongs,
        state.currentTrack?.id,
        state.songNotes,
    ) {
        when {
            isCollectionMode -> {
                val fallbackCover = expandedTile?.localCoverPath?.takeIf { it.isNotBlank() }
                    ?: expandedTile?.coverUrl
                val fallbackAccent = expandedTile?.accentColorHex ?: 0xFF70D6FF
                val totalCount = rawCollectionTracks.size.coerceAtLeast(1)
                val shardSet = if (albumWallArtPlan?.mode == AlbumWallArtMode.SHARD) {
                    albumWallArtPlan.shardTrackIndices
                } else {
                    emptySet()
                }
                filteredCollectionTracks.map { (origIdx, track) ->
                    val itemId = "track_${track.sourceType}_${track.id}_$origIdx"
                    val isCurrent = track.id == state.currentTrack?.id
                    val idxText = formatCollectionTrackBadge(origIdx, totalCount)
                    BravaisIceSkateItem(
                        id = itemId,
                        title = track.title,
                        subtitle = track.artist,
                        coverUrl = track.coverUrl?.takeIf { it.isNotBlank() } ?: fallbackCover,
                        accentColorHex = if (track.paletteHint.accentHex != 0L) track.paletteHint.accentHex else fallbackAccent,
                        badgeText = if (isCurrent) "♪ $idxText" else idxText,
                        isCurrentTrack = isCurrent,
                        onClick = {
                            if (isCurrent) onEnterPlayerStage() else onPlayCollectionTrack(track)
                        },
                        hasNote = state.songNotes.containsKey(itemId),
                        useAlbumShard = origIdx in shardSet,
                    )
                }
            }

            isArtistMode -> {
                val profile = activeArtistProfile!!
                val fallbackCover = profile.avatarUrl
                val fallbackAccent = profile.accentColorHex
                if (state.artistShowingAllSongs) {
                    val total = artistAllSongsList.size.coerceAtLeast(1)
                    artistAllSongsList.mapIndexed { idx, track ->
                        val itemId = "artist_all_${track.sourceType}_${track.id}_$idx"
                        val isCurrent = track.id == state.currentTrack?.id
                        val idxText = formatCollectionTrackBadge(idx, total)
                        BravaisIceSkateItem(
                            id = itemId,
                            title = track.title,
                            subtitle = track.artist,
                            coverUrl = track.coverUrl?.takeIf { it.isNotBlank() } ?: fallbackCover,
                            accentColorHex = if (track.paletteHint.accentHex != 0L) track.paletteHint.accentHex else fallbackAccent,
                            badgeText = if (isCurrent) "♪ $idxText" else idxText,
                            isCurrentTrack = isCurrent,
                            onClick = {
                                if (isCurrent) onEnterPlayerStage()
                                else SpatialPlayerRepository.playTrackInArtistProfile(track)
                            },
                            hasNote = state.songNotes.containsKey(itemId),
                        )
                    }
                } else {
                    val topSongs = profile.topSongs
                    val topCount = topSongs.size.coerceAtLeast(1)
                    val out = ArrayList<BravaisIceSkateItem>(topSongs.size + filteredArtistAlbums.size)
                    // Hot Songs FIRST (never filtered out by album filter — matches upstream bravaisArtistModel.ts)
                    topSongs.forEachIndexed { idx, track ->
                        val itemId = "artist_song_${track.sourceType}_${track.id}_$idx"
                        val isCurrent = track.id == state.currentTrack?.id
                        val idxText = formatCollectionTrackBadge(idx, topCount)
                        out += BravaisIceSkateItem(
                            id = itemId,
                            title = track.title,
                            subtitle = track.artist,
                            coverUrl = track.coverUrl?.takeIf { it.isNotBlank() } ?: fallbackCover,
                            accentColorHex = if (track.paletteHint.accentHex != 0L) track.paletteHint.accentHex else fallbackAccent,
                            badgeText = if (isCurrent) "♪ $idxText" else idxText,
                            isCurrentTrack = isCurrent,
                            onClick = {
                                if (isCurrent) onEnterPlayerStage()
                                else SpatialPlayerRepository.playTrackInArtistProfile(track)
                            },
                            hasNote = state.songNotes.containsKey(itemId),
                        )
                    }
                    // Artist Albums SECOND (filtered by albumFilterQuery, clicking opens Album Collection)
                    filteredArtistAlbums.forEachIndexed { idx, album ->
                        val itemId = "artist_alb_${album.sourceType}_${album.id}_$idx"
                        val badge = if (album.trackCount > 0) "专辑 · ${album.trackCount}" else "专辑"
                        out += BravaisIceSkateItem(
                            id = itemId,
                            title = album.title,
                            subtitle = album.subtitle,
                            coverUrl = album.coverUrl?.takeIf { it.isNotBlank() } ?: fallbackCover,
                            accentColorHex = album.accentColorHex,
                            badgeText = badge,
                            isCurrentTrack = false,
                            onClick = { onOpenTile(album) },
                            hasNote = state.songNotes.containsKey(itemId),
                        )
                    }
                    out
                }
            }

            else -> {
                state.exploreTiles.map { tile ->
                    val itemId = "home_${tile.sourceType}_${tile.id}"
                    val badge = when {
                        tile.isToplist -> "榜单"
                        tile.trackCount == 1 -> "单曲"
                        tile.trackCount > 0 -> "歌单 · ${tile.trackCount}"
                        else -> tile.sourceType.shortLabel
                    }
                    BravaisIceSkateItem(
                        id = itemId,
                        title = tile.title,
                        subtitle = tile.subtitle,
                        coverUrl = tile.localCoverPath?.takeIf { it.isNotBlank() } ?: tile.coverUrl,
                        accentColorHex = tile.accentColorHex,
                        badgeText = badge,
                        isCurrentTrack = false,
                        onClick = { onOpenTile(tile) },
                        hasNote = state.songNotes.containsKey(itemId),
                    )
                }
            }
        }
    }
    val finiteWallPlan: FiniteWallPlan? = remember(iceSkateItems.size, isSubWallMode, state.bravaisFiniteWallMode) {
        if (state.bravaisFiniteWallMode) {
            buildFiniteWallPlan(itemCount = iceSkateItems.size, isCollectionMode = isSubWallMode)
        } else {
            null
        }
    }
    val finiteWallPlanUpdated by rememberUpdatedState(finiteWallPlan)
    val tileScale = state.bravaisTileScale.coerceIn(0.70f, 1.40f)
    val bakeTierScale = resolveIceSkateBakeTierScale(tileScale)
    val activeArtistPalettePair = renderedArtistProfile?.let { rememberArtistPosterPaletteState(it) }
    val activeAlbumPalettePair = if (isRenderedAlbumPoster && renderedSeamTile != null) {
        rememberAlbumPosterPaletteState(renderedSeamTile, rawCollectionTracks)
    } else {
        null
    }
    val artistWallTintArgb = if (isArtistMode && activeArtistPalettePair != null) {
        activeArtistPalettePair.first.wallTint.toArgb()
    } else {
        0
    }
    val albumShardBlockArgb = if (isAlbumPosterMode && albumWallArtPlan?.mode == AlbumWallArtMode.SHARD && activeAlbumPalettePair != null) {
        activeAlbumPalettePair.first.block.toArgb()
    } else {
        0
    }
    val albumShardAccentArgb = if (isAlbumPosterMode && albumWallArtPlan?.mode == AlbumWallArtMode.SHARD && activeAlbumPalettePair != null) {
        activeAlbumPalettePair.first.accent.toArgb()
    } else {
        0
    }
    val retainedHomeTableRef = remember(state.currentSource, state.exploreCategory, bakeTierScale, wallIsDaylight) {
        arrayOf<Pair<List<String>, BravaisFastTileTable>?>(null)
    }
    val currentItemIds = remember(iceSkateItems) { iceSkateItems.map { it.id } }
    val fastTable = remember(
        currentItemIds,
        isSubWallMode,
        bakeTierScale,
        wallIsDaylight,
        artistWallTintArgb,
        albumShardBlockArgb,
        albumShardAccentArgb,
    ) {
        if (!isSubWallMode) {
            val cached = retainedHomeTableRef[0]
            if (cached != null && cached.first == currentItemIds) {
                cached.second
            } else {
                BravaisFastTileTable(
                    itemCount = iceSkateItems.size,
                    bakeTierScale = bakeTierScale,
                    isDaylight = wallIsDaylight,
                ).also { table ->
                    if (iceSkateItems.isNotEmpty()) {
                        retainedHomeTableRef[0] = currentItemIds to table
                    }
                }
            }
        } else {
            BravaisFastTileTable(
                itemCount = iceSkateItems.size,
                bakeTierScale = bakeTierScale,
                isDaylight = wallIsDaylight,
                artistWallTintArgb = artistWallTintArgb,
                albumShardBlockArgb = albumShardBlockArgb,
                albumShardAccentArgb = albumShardAccentArgb,
            )
        }
    }
    // Upstream `.has-poster-wall` & `.has-album-wall`: hovered resting tiles instantly clear tint/shard/mosaic to 100% vivid cover art.
    val hoverFastTable = if (artistWallTintArgb != 0 || albumShardBlockArgb != 0 || albumMosaicBitmap != null) {
        remember(currentItemIds, bakeTierScale, wallIsDaylight) {
            BravaisFastTileTable(
                itemCount = iceSkateItems.size,
                bakeTierScale = bakeTierScale,
                isDaylight = wallIsDaylight,
                artistWallTintArgb = 0,
                albumShardBlockArgb = 0,
                albumShardAccentArgb = 0,
            )
        }
    } else {
        fastTable
    }

    val wallIdentityMatchesPrev = state.currentSource == prevSourceRef[0] &&
        state.exploreCategory == prevCategoryRef[0] &&
        activeSubWallId == prevSubWallIdRef[0] &&
        stageReturnNonce == prevStageReturnNonceRef[0]

    // Read wallTransition.isActiveState.value inside this composition scope so finishing a
    // transition ALWAYS triggers this SideEffect and snapshots the live Collection/Artist/Home wall!
    val isWallTransitionActive = wallTransition.isActiveState.value

    fun buildCurrentWallSnapshot(): BravaisWallTransitionSnapshot? {
        if (iceSkateItems.isEmpty()) return null
        return BravaisWallTransitionSnapshot(
            items = iceSkateItems,
            fastTable = fastTable,
            pan = activeIcePhysics.renderPanState.value,
            isCollectionMode = isSubWallMode,
            seamWidthDp = animatedWallSeamGapDpState.value,
            tiltDeg = tiltDegState.value,
            finiteWallPlan = finiteWallPlan,
            tileScale = tileScale,
            isDaylight = wallIsDaylight,
        )
    }
    val latestBuildWallSnapshot by rememberUpdatedState<() -> BravaisWallTransitionSnapshot?> {
        buildCurrentWallSnapshot()
    }
    val latestFilteredTrackCount by rememberUpdatedState(filteredCollectionTracks.size)
    val latestIsSpineCollapsed by rememberUpdatedState(isSpineCollapsed)

    SideEffect {
        if (!isWallTransitionActive && wallIdentityMatchesPrev && iceSkateItems.isNotEmpty()) {
            buildCurrentWallSnapshot()?.let { fresh ->
                lastStableSnapshotRef[0] = fresh
                if (isSubWallMode) {
                    lastCollectionSnapshotRef[0] = fresh
                }
            }
        } else if (isSubWallMode && activeSubWallId == prevSubWallIdRef[0] && iceSkateItems.isNotEmpty()) {
            // Keep a fresh live sub-wall snapshot even during Enter tail so immediate Back
            // never falls back to a stale HomeSnapshot.
            buildCurrentWallSnapshot()?.let { fresh ->
                lastCollectionSnapshotRef[0] = fresh
            }
        }
        if (expandedTile != null && !isWallTransitionActive && wallIdentityMatchesPrev) {
            prevExpandedTrackCountRef[0] = filteredCollectionTracks.size
            prevExpandedCollapsedRef[0] = isSpineCollapsed
        }
    }

    val renderedSeamTrackCount = when {
        expandedTile != null -> filteredCollectionTracks.size
        exitingSeamTile != null -> exitingSeamTrackCount
        else -> prevExpandedTrackCountRef[0]
    }

    val hasSearchStrip = false
    val hasStatusBanner = !state.statusBanner.isNullOrBlank()
    val latestHasSearchStrip by rememberUpdatedState(hasSearchStrip)
    val hasExploreModalOverlay = settingsModalOpen ||
        state.qrLoginState.visible ||
        queuePopoverOpen ||
        playlistPickerOpen

    val portalGlowStrength by animateFloatAsState(
        targetValue = if (displayMode == BravaisDisplayMode.CLASSIC_RECT) 1f else 0f,
        animationSpec = composeTween(durationMillis = 340),
        label = "portalWindowGlow",
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .xrOutsideDismissTap(enabled = hasExploreModalOverlay) {
                when {
                    state.qrLoginState.visible -> onCloseQrLogin()
                    settingsModalOpen -> LaunchModeBus.dispatch("settings_close")
                    playlistPickerOpen -> playlistPickerOpen = false
                    queuePopoverOpen -> queuePopoverOpen = false
                }
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                        if (event.type == PointerEventType.Release &&
                            reflowController.expandedBlockState.value != null &&
                            !isHoveringQuickActionsState.value
                        ) {
                            val releasePos = event.changes.firstOrNull()?.position
                            if (releasePos != null) {
                                val topBandPx = when {
                                    currentIsCollection -> 18.dp.toPx()
                                    latestHasSearchStrip -> 130.dp.toPx()
                                    else -> 72.dp.toPx()
                                }
                                val bottomBandPx = (size.height - 86.dp.toPx()).coerceAtLeast(topBandPx + 80.dp.toPx())
                                if (releasePos.y < topBandPx || releasePos.y > bottomBandPx) {
                                    rawHoveredTileKeyState.value = null
                                    stableHoveredTileKeyState.value = null
                                    reflowController.collapse(android.os.SystemClock.uptimeMillis())
                                }
                            }
                        }
                    }
                }
            },
    ) {
        val viewportW = maxWidth
        val viewportH = maxHeight
        val density = LocalDensity.current
        val context = LocalContext.current
        val reflowScope = rememberCoroutineScope()
        val viewportWPx = with(density) { viewportW.toPx() }
        val viewportHPx = with(density) { viewportH.toPx() }
        val artistSeamWidthPx = with(density) { computeArtistPosterSeamWidthDp(viewportW.value).dp.toPx() }
        val artistDefaultPanXPx = viewportWPx * 0.145f - (viewportWPx - artistSeamWidthPx) * 0.5f

        SideEffect {
            lastViewportWidthDpState.floatValue = viewportW.value
        }

        // If SpatialBravaisExploreView mounts directly into Artist or Album Poster Mode, snap left-center poster framing immediately.
        LaunchedEffect(isWidePosterMode, viewportWPx) {
            if (isWidePosterMode && abs(collectionIcePhysics.renderPanState.value.x) < 1f) {
                collectionIcePhysics.snapTo(Offset(artistDefaultPanXPx, 0f))
            }
        }

        // Symmetric synchronous freeze on Frame N BEFORE first draw:
        // - SubWall -> Home: freeze outgoing Collection/Artist wings so Home tiles never flash behind exiting seam.
        // - Home -> SubWall: freeze outgoing Home wall so Collection/Artist tiles never flash for 1 frame!
        SideEffect {
            when {
                (pendingExitSeamTile != null || pendingExitArtistProfile != null) &&
                    (!wallTransition.isActiveState.value || wallTransition.kind != BravaisWallTransitionKind.FLIP_EXIT_COLLECTION) -> {
                    val snap = lastStableSnapshotRef[0]?.takeIf { it.isCollectionMode }
                        ?: lastCollectionSnapshotRef[0]
                        ?: lastStableSnapshotRef[0]
                    if (snap != null) {
                        transitionTokenRef[0] += 1
                        wallTransition.begin(
                            kind = BravaisWallTransitionKind.FLIP_EXIT_COLLECTION,
                            snapshot = snap,
                            originScreenPx = Offset(viewportWPx * 0.5f, viewportHPx * 0.5f),
                            radialFlip = true,
                        )
                    }
                }
                pendingEnterSubWall &&
                    (!wallTransition.isActiveState.value || wallTransition.kind != BravaisWallTransitionKind.FLIP_ENTER_COLLECTION) -> {
                    val snap = lastStableSnapshotRef[0]
                    if (snap != null) {
                        transitionTokenRef[0] += 1
                        val origin = lastTappedScreenPosRef[0] ?: Offset(viewportWPx * 0.5f, viewportHPx * 0.5f)
                        wallTransition.begin(
                            kind = BravaisWallTransitionKind.FLIP_ENTER_COLLECTION,
                            snapshot = snap,
                            originScreenPx = origin,
                            radialFlip = true,
                        )
                    }
                }
            }
        }

        // Unified Bravais wall, Collection spine & Artist Poster choreography (rotateY flip, source Lift Wave,
        // and Lyric Stage -> Bravais Wall top-left diagonal lift wave with zero seam overlap).
        val latestExpandedTile by rememberUpdatedState(expandedTile)
        val latestIsSubWallMode by rememberUpdatedState(isSubWallMode)
        val latestWaitingForWall by rememberUpdatedState(
            when {
                isCollectionMode -> state.isLoadingExpandedTile
                isArtistMode -> state.isLoadingArtistProfile
                else -> state.isLoadingExplore
            },
        )
        val latestItemsEmpty by rememberUpdatedState(iceSkateItems.isEmpty())

        LaunchedEffect(state.currentSource, state.exploreCategory, activeSubWallId, stageReturnNonce) {
            val prevSrc = prevSourceRef[0]
            val prevCat = prevCategoryRef[0]
            val prevSubId = prevSubWallIdRef[0]
            val prevExpTile = prevExpandedTileRef[0]
            val prevArtProf = prevArtistProfileRef[0]
            val prevArtAll = prevArtistAllSongsRef[0]
            val prevStageNonce = prevStageReturnNonceRef[0]

            val curSrc = state.currentSource
            val curCat = state.exploreCategory
            val curSubId = activeSubWallId
            val curExpTile = expandedTile
            val curArtProf = if (isArtistMode) activeArtistProfile else null
            val curArtAll = state.artistShowingAllSongs
            val curStageNonce = stageReturnNonce

            prevSourceRef[0] = curSrc
            prevCategoryRef[0] = curCat
            prevSubWallIdRef[0] = curSubId
            prevExpandedTileRef[0] = curExpTile
            prevArtistProfileRef[0] = curArtProf
            prevArtistAllSongsRef[0] = curArtAll
            prevStageReturnNonceRef[0] = curStageNonce

            val isStageReturn = curStageNonce > 0 && curStageNonce != prevStageNonce
            if (isStageReturn) {
                val myToken = ++transitionTokenRef[0]
                lastConsumedStageReturnNonce = curStageNonce
                hasPlayedInitialAppEntrance = true
                reflowController.collapseImmediate()
                rawHoveredTileKeyState.value = null
                stableHoveredTileKeyState.value = null
                isHoveringQuickActionsState.value = false
                exitingSeamTile = null
                exitingArtistProfile = null
                holdExitSeamGapOpen = false
                entranceFrozen = false
                backdropEntranceState.floatValue = 1f
                entranceProgressState.floatValue = 1f
                topChromeEntranceVisible = true
                bottomChromeEntranceVisible = true
                if (curArtProf != null || curExpTile?.isAlbumCollection() == true) {
                    collectionIcePhysics.snapTo(Offset(artistDefaultPanXPx, 0f))
                }
                try {
                    seamFlipRotY.snapTo(-90f)
                    wallTransition.begin(
                        kind = BravaisWallTransitionKind.STAGE_RETURN_LIFT_IN,
                        snapshot = null,
                        originScreenPx = Offset.Zero,
                        radialFlip = false,
                    )
                    var lastNs = 0L
                    var elapsedMs = 0f
                    while (elapsedMs < STAGE_RETURN_TOTAL_MS) {
                        val dtMs = withFrameNanos { nowNs ->
                            val dt = if (lastNs == 0L) 16f else ((nowNs - lastNs) / 1_000_000f).coerceIn(0f, 50f)
                            lastNs = nowNs
                            dt
                        }
                        elapsedMs = (elapsedMs + dtMs).coerceAtMost(STAGE_RETURN_TOTAL_MS)
                        wallTransition.elapsedMsState.floatValue = elapsedMs
                    }
                    wallTransition.finish()
                    if (curSubId != null) {
                        seamFlipRotY.animateTo(
                            targetValue = 0f,
                            animationSpec = composeTween(
                                durationMillis = 220,
                                easing = CubicBezierEasing(0.2f, 0.7f, 0.25f, 1f),
                            ),
                        )
                    }
                } finally {
                    if (transitionTokenRef[0] == myToken) {
                        wallTransition.finish()
                        exitingSeamTile = null
                        exitingArtistProfile = null
                        holdExitSeamGapOpen = false
                        seamFlipRotY.snapTo(if (latestIsSubWallMode) 0f else -90f)
                        latestBuildWallSnapshot()?.let { fresh ->
                            lastStableSnapshotRef[0] = fresh
                            if (fresh.isCollectionMode) lastCollectionSnapshotRef[0] = fresh
                        }
                    }
                }
                return@LaunchedEffect
            }

            val curIsWidePoster = curArtProf != null || curExpTile?.isAlbumCollection() == true
            val prevWasWidePoster = (prevExpTile == null && prevArtProf != null) ||
                prevExpTile?.isAlbumCollection() == true

            if (entranceProgressState.floatValue < 0.999f ||
                (wallTransition.isActiveState.value && wallTransition.kind == BravaisWallTransitionKind.COLD_LAUNCH_LIFT_IN)
            ) {
                if (curSubId != null) {
                    collectionIcePhysics.snapTo(if (curIsWidePoster) Offset(artistDefaultPanXPx, 0f) else Offset.Zero)
                    collectionFilterQuery = ""
                    isSpineCollapsed = false
                    seamFlipRotY.snapTo(0f)
                } else {
                    seamFlipRotY.snapTo(-90f)
                }
                return@LaunchedEffect
            }

            val snap = lastStableSnapshotRef[0]
            if (snap == null) {
                if (curSubId != null) {
                    collectionIcePhysics.snapTo(if (curIsWidePoster) Offset(artistDefaultPanXPx, 0f) else Offset.Zero)
                    collectionFilterQuery = ""
                    isSpineCollapsed = false
                    seamFlipRotY.snapTo(0f)
                } else {
                    seamFlipRotY.snapTo(-90f)
                }
                return@LaunchedEffect
            }

            val wallChanged = curSrc != prevSrc ||
                (prevSubId == null && curSubId != null) ||
                (prevSubId != null && curSubId == null) ||
                (prevSubId != null && curSubId != null && prevSubId != curSubId) ||
                (curSubId == null && curCat != prevCat)
            if (!wallChanged) return@LaunchedEffect

            if (curSrc != prevSrc || (prevSubId != null && curSubId == null)) {
                pendingLocateTrackId = null
            }

            reflowController.collapseImmediate()
            rawHoveredTileKeyState.value = null
            stableHoveredTileKeyState.value = null
            isHoveringQuickActionsState.value = false

            val myToken = ++transitionTokenRef[0]
            try {
                when {
                    curSrc != prevSrc -> {
                        exitingSeamTile = null
                        exitingArtistProfile = null
                        holdExitSeamGapOpen = false
                        seamFlipRotY.snapTo(-90f)
                        if (curSubId != null) {
                            collectionIcePhysics.snapTo(if (curIsWidePoster) Offset(artistDefaultPanXPx, 0f) else Offset.Zero)
                            collectionFilterQuery = ""
                            isSpineCollapsed = false
                        }
                        wallTransition.begin(
                            kind = BravaisWallTransitionKind.LIFT_WAVE_SOURCE,
                            snapshot = snap,
                            originScreenPx = Offset(viewportWPx * 0.5f, viewportHPx * 0.5f),
                            radialFlip = true,
                        )
                        var lastNs = 0L
                        var elapsedMs = 0f
                        var heldMidMs = 0f
                        while (elapsedMs < WALL_WAVE_TOTAL_MS) {
                            val dtMs = withFrameNanos { nowNs ->
                                val dt = if (lastNs == 0L) 16f else ((nowNs - lastNs) / 1_000_000f).coerceIn(0f, 50f)
                                lastNs = nowNs
                                dt
                            }
                            if (elapsedMs >= WALL_WAVE_EXIT_TOTAL_MS &&
                                latestItemsEmpty &&
                                latestWaitingForWall &&
                                heldMidMs < 500f
                            ) {
                                heldMidMs += dtMs
                                wallTransition.elapsedMsState.floatValue = WALL_WAVE_EXIT_TOTAL_MS
                                continue
                            }
                            elapsedMs = (elapsedMs + dtMs).coerceAtMost(WALL_WAVE_TOTAL_MS)
                            wallTransition.elapsedMsState.floatValue = elapsedMs
                        }
                        wallTransition.finish()
                        if (curSubId != null) {
                            seamFlipRotY.animateTo(
                                targetValue = 0f,
                                animationSpec = composeTween(
                                    durationMillis = 220,
                                    easing = CubicBezierEasing(0.2f, 0.7f, 0.25f, 1f),
                                ),
                            )
                        }
                    }

                    prevSubId == null && curSubId != null -> {
                        exitingSeamTile = null
                        exitingArtistProfile = null
                        holdExitSeamGapOpen = false
                        collectionIcePhysics.snapTo(if (curIsWidePoster) Offset(artistDefaultPanXPx, 0f) else Offset.Zero)
                        collectionFilterQuery = ""
                        isSpineCollapsed = false

                        val origin = lastTappedScreenPosRef[0] ?: Offset(viewportWPx * 0.5f, viewportHPx * 0.5f)
                        lastTappedScreenPosRef[0] = null

                        if (curIsWidePoster) {
                            // Enter Wide Artist or Album Poster (Desktop expand + rapid fade-in reveal):
                            // NO 3D flip; left & right posters smoothly push apart (`0 -> 468.dp`) while
                            // the Tempera poster emerges cleanly inside the widening slit!
                            seamFlipRotY.snapTo(0f)
                            posterCrossfadeAlpha.snapTo(1f)
                            wallTransition.begin(
                                kind = BravaisWallTransitionKind.FLIP_ENTER_COLLECTION,
                                snapshot = snap,
                                originScreenPx = origin,
                                radialFlip = true,
                            )
                            if (latestItemsEmpty && latestWaitingForWall) {
                                var waited = 0L
                                while (latestItemsEmpty && latestWaitingForWall && waited < 420L) {
                                    delay(16L)
                                    waited += 16L
                                }
                            }
                            var lastNs = 0L
                            var elapsedMs = 0f
                            while (elapsedMs < FLIP_MAX_TOTAL_MS) {
                                val dtMs = withFrameNanos { nowNs ->
                                    val dt = if (lastNs == 0L) 16f else ((nowNs - lastNs) / 1_000_000f).coerceIn(0f, 50f)
                                    lastNs = nowNs
                                    dt
                                }
                                elapsedMs = (elapsedMs + dtMs).coerceAtMost(FLIP_MAX_TOTAL_MS)
                                wallTransition.elapsedMsState.floatValue = elapsedMs
                            }
                            wallTransition.finish()
                        } else {
                            // Enter Narrow Collection Spine (Unified double-sided wall flip + earlier spine enter at 240ms)
                            seamFlipRotY.snapTo(-90f)
                            wallTransition.begin(
                                kind = BravaisWallTransitionKind.FLIP_ENTER_COLLECTION,
                                snapshot = snap,
                                originScreenPx = origin,
                                radialFlip = true,
                            )
                            if (latestItemsEmpty && latestWaitingForWall) {
                                var waited = 0L
                                while (latestItemsEmpty && latestWaitingForWall && waited < 420L) {
                                    delay(16L)
                                    waited += 16L
                                }
                            }
                            var lastNs = 0L
                            var elapsedMs = 0f
                            var spineFlipLaunched = false
                            var spineFlipJob: Job? = null
                            while (elapsedMs < FLIP_MAX_TOTAL_MS) {
                                val dtMs = withFrameNanos { nowNs ->
                                    val dt = if (lastNs == 0L) 16f else ((nowNs - lastNs) / 1_000_000f).coerceIn(0f, 50f)
                                    lastNs = nowNs
                                    dt
                                }
                                elapsedMs = (elapsedMs + dtMs).coerceAtMost(FLIP_MAX_TOTAL_MS)
                                wallTransition.elapsedMsState.floatValue = elapsedMs
                                if (!spineFlipLaunched && elapsedMs >= 240f) {
                                    spineFlipLaunched = true
                                    spineFlipJob = launch {
                                        seamFlipRotY.animateTo(
                                            targetValue = 0f,
                                            animationSpec = composeTween(
                                                durationMillis = 220,
                                                easing = CubicBezierEasing(0.2f, 0.7f, 0.25f, 1f),
                                            ),
                                        )
                                    }
                                }
                            }
                            spineFlipJob?.join()
                            if (!spineFlipLaunched) {
                                seamFlipRotY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = composeTween(
                                        durationMillis = 220,
                                        easing = CubicBezierEasing(0.2f, 0.7f, 0.25f, 1f),
                                    ),
                                )
                            }
                            wallTransition.finish()
                        }
                    }

                    prevSubId != null && curSubId == null -> {
                        val exitSnap = snap.takeIf { it.isCollectionMode }
                            ?: lastCollectionSnapshotRef[0]
                            ?: snap
                        if (prevWasWidePoster) {
                            // Leave Wide Artist or Album Poster (Desktop reverse collapse + fade-out):
                            // Immediately release gap (`468 -> 0.dp`) and tilt (`-10° -> 0°`) while keeping
                            // outgoing poster mounted so it smoothly closes & fades out as walls rejoin!
                            exitingSeamTile = prevExpTile
                            exitingArtistProfile = if (prevExpTile == null) prevArtProf else null
                            exitingArtistAllSongs = prevArtAll
                            holdExitSeamGapOpen = false
                            seamFlipRotY.snapTo(0f)
                            posterCrossfadeAlpha.snapTo(1f)
                            wallTransition.begin(
                                kind = BravaisWallTransitionKind.FLIP_EXIT_COLLECTION,
                                snapshot = exitSnap,
                                originScreenPx = Offset(viewportWPx * 0.5f, viewportHPx * 0.5f),
                                radialFlip = true,
                            )
                            var lastNs = 0L
                            var elapsedMs = 0f
                            while (elapsedMs < FLIP_MAX_TOTAL_MS) {
                                val dtMs = withFrameNanos { nowNs ->
                                    val dt = if (lastNs == 0L) 16f else ((nowNs - lastNs) / 1_000_000f).coerceIn(0f, 50f)
                                    lastNs = nowNs
                                    dt
                                }
                                elapsedMs = (elapsedMs + dtMs).coerceAtMost(FLIP_MAX_TOTAL_MS)
                                wallTransition.elapsedMsState.floatValue = elapsedMs
                            }
                            exitingSeamTile = null
                            exitingArtistProfile = null
                            collectionFilterQuery = ""
                            wallTransition.finish()
                        } else {
                            // Leave Narrow Collection Spine: flip seam out FIRST (0° -> 90°, 150ms),
                            // unmount seam, ~55ms breath, then close seam gap & tilt back to 0° while flipping tiles to Home.
                            exitingSeamTile = prevExpTile
                            exitingArtistProfile = null
                            exitingSeamTrackCount = prevExpandedTrackCountRef[0]
                            exitingSeamCollapsed = prevExpandedCollapsedRef[0]
                            holdExitSeamGapOpen = true
                            wallTransition.begin(
                                kind = BravaisWallTransitionKind.FLIP_EXIT_COLLECTION,
                                snapshot = exitSnap,
                                originScreenPx = Offset(viewportWPx * 0.5f, viewportHPx * 0.5f),
                                radialFlip = true,
                            )
                            seamFlipRotY.animateTo(
                                targetValue = 90f,
                                animationSpec = composeTween(
                                    durationMillis = 150,
                                    easing = CubicBezierEasing(0.55f, 0f, 0.9f, 0.45f),
                                ),
                            )
                            exitingSeamTile = null
                            collectionFilterQuery = ""
                            isSpineCollapsed = false
                            delay(55L)
                            holdExitSeamGapOpen = false
                            var lastNs = 0L
                            var elapsedMs = 0f
                            while (elapsedMs < FLIP_MAX_TOTAL_MS) {
                                val dtMs = withFrameNanos { nowNs ->
                                    val dt = if (lastNs == 0L) 16f else ((nowNs - lastNs) / 1_000_000f).coerceIn(0f, 50f)
                                    lastNs = nowNs
                                    dt
                                }
                                elapsedMs = (elapsedMs + dtMs).coerceAtMost(FLIP_MAX_TOTAL_MS)
                                wallTransition.elapsedMsState.floatValue = elapsedMs
                            }
                            wallTransition.finish()
                        }
                    }

                    prevSubId != null && curSubId != null && prevSubId != curSubId -> {
                        val switchSnap = snap.takeIf { it.isCollectionMode }
                            ?: lastCollectionSnapshotRef[0]
                            ?: snap
                        val prevWasArtist = prevWasWidePoster
                        val curIsArtist = curIsWidePoster

                        exitingSeamTile = prevExpTile
                        exitingArtistProfile = if (prevWasArtist) prevArtProf else null
                        exitingArtistAllSongs = prevArtAll
                        exitingSeamTrackCount = prevExpandedTrackCountRef[0]
                        exitingSeamCollapsed = prevExpandedCollapsedRef[0]
                        holdExitSeamGapOpen = true

                        wallTransition.begin(
                            kind = BravaisWallTransitionKind.FLIP_ENTER_COLLECTION,
                            snapshot = switchSnap,
                            originScreenPx = Offset(viewportWPx * 0.5f, viewportHPx * 0.5f),
                            radialFlip = true,
                        )
                        if (prevWasArtist) {
                            // Wide Artist Poster exits with crisp fade-out (no awkward 468dp spin)
                            posterCrossfadeAlpha.animateTo(
                                targetValue = 0f,
                                animationSpec = composeTween(durationMillis = 120),
                            )
                        } else {
                            seamFlipRotY.animateTo(
                                targetValue = 90f,
                                animationSpec = composeTween(
                                    durationMillis = 150,
                                    easing = CubicBezierEasing(0.55f, 0f, 0.9f, 0.45f),
                                ),
                            )
                        }
                        exitingSeamTile = null
                        exitingArtistProfile = null
                        holdExitSeamGapOpen = false
                        if (curIsArtist) {
                            seamFlipRotY.snapTo(0f)
                            posterCrossfadeAlpha.snapTo(0f)
                        } else {
                            seamFlipRotY.snapTo(-90f)
                            posterCrossfadeAlpha.snapTo(1f)
                        }
                        collectionIcePhysics.snapTo(if (curIsArtist) Offset(artistDefaultPanXPx, 0f) else Offset.Zero)
                        collectionFilterQuery = ""
                        isSpineCollapsed = false
                        if (latestItemsEmpty && latestWaitingForWall) {
                            var waited = 0L
                            while (latestItemsEmpty && latestWaitingForWall && waited < 420L) {
                                delay(16L)
                                waited += 16L
                            }
                        }
                        var lastNs = 0L
                        var elapsedMs = 0f
                        var revealLaunched = false
                        var revealJob: Job? = null
                        val revealDelayMs = if (curIsArtist) 110f else 240f
                        while (elapsedMs < FLIP_MAX_TOTAL_MS) {
                            val dtMs = withFrameNanos { nowNs ->
                                val dt = if (lastNs == 0L) 16f else ((nowNs - lastNs) / 1_000_000f).coerceIn(0f, 50f)
                                lastNs = nowNs
                                dt
                            }
                            elapsedMs = (elapsedMs + dtMs).coerceAtMost(FLIP_MAX_TOTAL_MS)
                            wallTransition.elapsedMsState.floatValue = elapsedMs
                            if (!revealLaunched && elapsedMs >= revealDelayMs) {
                                revealLaunched = true
                                revealJob = launch {
                                    if (curIsArtist) {
                                        posterCrossfadeAlpha.animateTo(
                                            targetValue = 1f,
                                            animationSpec = composeTween(durationMillis = 190),
                                        )
                                    } else {
                                        seamFlipRotY.animateTo(
                                            targetValue = 0f,
                                            animationSpec = composeTween(
                                                durationMillis = 220,
                                                easing = CubicBezierEasing(0.2f, 0.7f, 0.25f, 1f),
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                        revealJob?.join()
                        if (!revealLaunched) {
                            if (curIsArtist) {
                                posterCrossfadeAlpha.animateTo(1f, composeTween(190))
                            } else {
                                seamFlipRotY.animateTo(0f, composeTween(220, easing = CubicBezierEasing(0.2f, 0.7f, 0.25f, 1f)))
                            }
                        }
                        wallTransition.finish()
                    }

                    curSubId == null && curCat != prevCat -> {
                        exitingSeamTile = null
                        exitingArtistProfile = null
                        holdExitSeamGapOpen = false
                        seamFlipRotY.snapTo(-90f)
                        wallTransition.begin(
                            kind = BravaisWallTransitionKind.FLIP_CATEGORY,
                            snapshot = snap,
                            originScreenPx = Offset(viewportWPx * 0.5f, viewportHPx * 0.5f),
                            radialFlip = false,
                        )
                        if (latestItemsEmpty && latestWaitingForWall) {
                            var waited = 0L
                            while (latestItemsEmpty && latestWaitingForWall && waited < 420L) {
                                delay(16L)
                                waited += 16L
                            }
                        }
                        var lastNs = 0L
                        var elapsedMs = 0f
                        while (elapsedMs < FLIP_MAX_TOTAL_MS) {
                            val dtMs = withFrameNanos { nowNs ->
                                val dt = if (lastNs == 0L) 16f else ((nowNs - lastNs) / 1_000_000f).coerceIn(0f, 50f)
                                lastNs = nowNs
                                dt
                            }
                            elapsedMs = (elapsedMs + dtMs).coerceAtMost(FLIP_MAX_TOTAL_MS)
                            wallTransition.elapsedMsState.floatValue = elapsedMs
                        }
                        wallTransition.finish()
                    }
                }
            } finally {
                if (transitionTokenRef[0] == myToken) {
                    wallTransition.finish()
                    exitingSeamTile = null
                    exitingArtistProfile = null
                    holdExitSeamGapOpen = false
                    seamFlipRotY.snapTo(if (latestIsSubWallMode) 0f else -90f)
                    posterCrossfadeAlpha.snapTo(1f)
                    latestBuildWallSnapshot()?.let { fresh ->
                        lastStableSnapshotRef[0] = fresh
                        if (fresh.isCollectionMode) lastCollectionSnapshotRef[0] = fresh
                    }
                    if (latestExpandedTile != null) {
                        prevExpandedTrackCountRef[0] = latestFilteredTrackCount
                        prevExpandedCollapsedRef[0] = latestIsSpineCollapsed
                    }
                }
            }
        }

        // Non-overlapping safe viewport band (#7 + #8 smooth vertical border expand/contract):
        // tiles NEVER overlap top menu bar or bottom capsule, and safeTop glides smoothly in sync with top bar.
        // In CLASSIC_RECT, reserve a 38.dp outer runway for the exterior-only window-portal halo.
        val classicPortalInset = if (displayMode == BravaisDisplayMode.CLASSIC_RECT) 38.dp else 18.dp
        val safeLeft = classicPortalInset
        val safeRight = (viewportW - classicPortalInset).coerceAtLeast(safeLeft + 100.dp)
        val targetSafeTopDp = when {
            isSubWallMode -> if (displayMode == BravaisDisplayMode.CLASSIC_RECT) 34f else 18f
            hasSearchStrip -> 132f
            else -> 76f
        }
        val animatedSafeTopDpState = animateFloatAsState(
            targetValue = targetSafeTopDp,
            animationSpec = composeTween(
                durationMillis = 260,
                easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f),
            ),
            label = "bravaisSafeTopDp",
        )
        val safeTop = targetSafeTopDp.dp
        val safeBottom = (viewportH - 90.dp)
            .coerceAtLeast(safeTop + 120.dp)
        val hitSafeTop = when {
            isSubWallMode -> 18.dp
            hasSearchStrip -> 130.dp
            else -> 72.dp
        }
        val hitSafeBottom = (viewportH - 86.dp).coerceAtLeast(hitSafeTop + 80.dp)
        val isChromeModalBlocking = queuePopoverOpen || playlistPickerOpen || settingsModalOpen || state.qrLoginState.visible || effectsPanelOpen
        val isChromeModalBlockingUpdated by rememberUpdatedState(isChromeModalBlocking)
        val iceSkateItemsUpdated by rememberUpdatedState(iceSkateItems)
        val hitSafeTopPxUpdated by rememberUpdatedState(with(density) { hitSafeTop.toPx() })
        val hitSafeBottomPxUpdated by rememberUpdatedState(with(density) { hitSafeBottom.toPx() })
        val viewportWPxUpdated by rememberUpdatedState(viewportWPx)
        val viewportHPxUpdated by rememberUpdatedState(viewportHPx)
        val densityPxUpdated by rememberUpdatedState(density.density)
        val tileScaleUpdated by rememberUpdatedState(tileScale)

        // Desktop-style pinned 6×6 dwell expansion + forgiving 180ms hover exit grace:
        // - Never auto-collapses on pointer leave, cross-tile sweeps, or gentle wall panning!
        // - Only collapses on modal open, transition start, entrance reset, empty/chrome tap, or entering a tile.
        val isWallTransitioning = wallTransition.isActiveState.value
        val isEntranceSettled = entranceProgressState.floatValue >= 0.999f && !isColdLaunchActive
        val expandedReflowTarget = reflowController.expandedBlockState.value
        val activeMagneticCard = reflowController.activeMagneticCardState.value

        LaunchedEffect(isChromeModalBlocking, isWallTransitioning, isEntranceSettled) {
            if (isChromeModalBlocking || isWallTransitioning || !isEntranceSettled) {
                rawHoveredTileKeyState.value = null
                stableHoveredTileKeyState.value = null
                reflowController.collapse(android.os.SystemClock.uptimeMillis())
            }
        }

        val rawHoveredTileKey = rawHoveredTileKeyState.value
        LaunchedEffect(rawHoveredTileKey) {
            if (rawHoveredTileKey != null) {
                stableHoveredTileKeyState.value = rawHoveredTileKey
            } else {
                // 180ms grace debounce so micro-saccades / SpaceRenderNode boundary flickers
                // never reset an in-progress dwell!
                delay(WALL_REFLOW_HOVER_EXIT_GRACE_MS)
                stableHoveredTileKeyState.value = null
            }
        }

        val stableHoveredTileKey = stableHoveredTileKeyState.value
        val dwellTileIdentity = if (stableHoveredTileKey != null) {
            Triple(stableHoveredTileKey.col, stableHoveredTileKey.row, stableHoveredTileKey.slotIndex)
        } else {
            null
        }
        LaunchedEffect(dwellTileIdentity) {
            val identity = dwellTileIdentity ?: return@LaunchedEffect
            val (col, row, slotIndex) = identity
            if (isChromeModalBlockingUpdated ||
                wallTransition.isActiveState.value ||
                entranceProgressState.floatValue < 0.999f ||
                isHoveringQuickActionsState.value
            ) {
                return@LaunchedEffect
            }
            val curExpanded = reflowController.expandedBlockState.value
            if (curExpanded != null &&
                curExpanded.blockCol == col &&
                curExpanded.blockRow == row &&
                curExpanded.slotIndex == slotIndex
            ) {
                return@LaunchedEffect
            }
            delay(WALL_REFLOW_DWELL_MS)
            if (isChromeModalBlockingUpdated ||
                wallTransition.isActiveState.value ||
                entranceProgressState.floatValue < 0.999f ||
                isHoveringQuickActionsState.value ||
                activeIcePhysicsUpdated.isActivelyMoving
            ) {
                return@LaunchedEffect
            }
            val itemsNow = iceSkateItemsUpdated
            val resolvedItemIdx = finiteWallPlanUpdated?.resolveItemIndex(col, row, slotIndex)
                ?: mapIceSkateItemIndex(col, row, slotIndex, itemsNow.size)
            if (resolvedItemIdx in itemsNow.indices) {
                reflowController.expand(
                    blockCol = col,
                    blockRow = row,
                    slotIndex = slotIndex,
                    itemIndex = resolvedItemIdx,
                    nowMs = android.os.SystemClock.uptimeMillis(),
                )
            }
        }

        // Pre-bake ALL 12 target shapes of the reflowing block (both 6×6 expanded slot AND all 11
        // neighbor target shapes) ONCE at expansion start with a real invalidation callback so
        // settled tiles swap cleanly to crisp typography with ZERO gray placeholder boxes!
        LaunchedEffect(expandedReflowTarget, fastTable, iceSkateItems, wallIsDaylight, finiteWallPlan) {
            val target = expandedReflowTarget ?: return@LaunchedEffect
            if (iceSkateItems.isEmpty()) return@LaunchedEffect
            val reflowSlots = ORIENTED_REFLOWS[target.orientation][target.slotIndex]
            for (sIdx in reflowSlots.indices) {
                val rs = reflowSlots[sIdx]
                val shapeIdx = findIceSkateShapeIndex(rs.cols, rs.rows)
                if (shapeIdx < 0) continue
                val itemIdx = if (finiteWallPlan != null) {
                    finiteWallPlan.resolveItemIndex(target.blockCol, target.blockRow, sIdx)
                } else {
                    mapIceSkateItemIndex(target.blockCol, target.blockRow, sIdx, iceSkateItems.size)
                }
                if (itemIdx !in iceSkateItems.indices) continue
                val item = iceSkateItems[itemIdx]
                val normUrl = item.normalizedCoverUrl
                if (normUrl != null && SpatialCoverCache.getMemory(normUrl) == null) {
                    reflowScope.launch(Dispatchers.IO) {
                        SpatialCoverCache.load(context.applicationContext, normUrl)
                        reflowScope.launch(Dispatchers.Main.immediate) {
                            reflowController.frameTickMsState.longValue = android.os.SystemClock.uptimeMillis()
                        }
                    }
                }
                fastTable.requestBakeIfNeeded(
                    context = context,
                    itemIdx = itemIdx,
                    shapeIdx = shapeIdx,
                    items = iceSkateItems,
                    density = density.density,
                    fontScale = density.fontScale,
                    scope = reflowScope,
                    onBaked = {
                        reflowController.frameTickMsState.longValue = android.os.SystemClock.uptimeMillis()
                    },
                )
            }
        }

        // Bind finite wall pan bounds into active physics (null = infinite unbounded skating)
        LaunchedEffect(activeIcePhysics, finiteWallPlan, viewportWPx, viewportHPx, density.density, tileScale, isSubWallMode, seamWidthDpState.value) {
            val plan = finiteWallPlan
            if (plan == null) {
                activeIcePhysics.panBounds = null
            } else {
                val cellPitchPx = ICE_SKATE_CELL_PITCH_DP * tileScale * density.density
                val blockPitchWPx = ICE_SKATE_BLOCK_PITCH_W_DP * tileScale * density.density
                val blockPitchHPx = ICE_SKATE_BLOCK_PITCH_H_DP * tileScale * density.density
                val halfSeamShiftPx = computeHalfSeamShiftPx(
                    isCollectionMode = isSubWallMode,
                    seamWidthDp = seamWidthDpState.value,
                    tileScale = tileScale,
                    densityPx = density.density,
                )
                val bounds = plan.computePanBoundsPx(
                    cellPitchPx = cellPitchPx,
                    blockPitchWPx = blockPitchWPx,
                    blockPitchHPx = blockPitchHPx,
                    viewportWPx = viewportWPx,
                    viewportHPx = viewportHPx,
                    halfSeamShiftPx = halfSeamShiftPx,
                )
                activeIcePhysics.panBounds = bounds
                val cur = activeIcePhysics.renderPanState.value
                if (cur.x < bounds.minX || cur.x > bounds.maxX || cur.y < bounds.minY || cur.y > bounds.maxY) {
                    activeIcePhysics.animateTo(
                        Offset(cur.x.coerceIn(bounds.minX, bounds.maxX), cur.y.coerceIn(bounds.minY, bounds.maxY)),
                        durationMs = 240L,
                    )
                }
            }
        }

        fun glideToWallItemIndex(
            targetIdx: Int,
            items: List<BravaisIceSkateItem>,
            isCol: Boolean,
            physics: BravaisIceSkatePhysics,
            plan: FiniteWallPlan?,
        ) {
            if (targetIdx !in items.indices) return
            val cellPitchPx = ICE_SKATE_CELL_PITCH_DP * tileScaleUpdated * densityPxUpdated
            val blockPitchWPx = ICE_SKATE_BLOCK_PITCH_W_DP * tileScaleUpdated * densityPxUpdated
            val blockPitchHPx = ICE_SKATE_BLOCK_PITCH_H_DP * tileScaleUpdated * densityPxUpdated
            val halfSeamShiftPx = computeHalfSeamShiftPx(
                isCollectionMode = isCol,
                seamWidthDp = seamWidthDpState.value,
                tileScale = tileScaleUpdated,
                densityPx = densityPxUpdated,
            )
            val targetPan = plan?.computeLocatePanPx(targetIdx, cellPitchPx, halfSeamShiftPx)
                ?: findInfiniteWallLocatePanPx(
                    itemIndex = targetIdx,
                    itemCount = items.size,
                    isCollectionMode = isCol,
                    cellPitchPx = cellPitchPx,
                    blockPitchWPx = blockPitchWPx,
                    blockPitchHPx = blockPitchHPx,
                    halfSeamShiftPx = halfSeamShiftPx,
                    currentPanPx = physics.renderPanState.value,
                )
            if (targetPan != null) {
                physics.animateTo(targetPan, durationMs = 420L)
            }
        }

        // Complete pending locate glide automatically as soon as the target Collection finishes loading & settling.
        LaunchedEffect(
            pendingLocateTrackId,
            expandedTile?.id,
            iceSkateItems.size,
            filteredCollectionTracks.size,
            wallTransition.isActiveState.value,
        ) {
            val targetTrackId = pendingLocateTrackId ?: return@LaunchedEffect
            if (wallTransition.isActiveState.value) return@LaunchedEffect
            if (expandedTile == null) return@LaunchedEffect
            if (rawCollectionTracks.isEmpty()) return@LaunchedEffect

            if (collectionFilterQuery.isNotBlank() &&
                filteredCollectionTracks.none { it.second.id == targetTrackId } &&
                rawCollectionTracks.any { it.id == targetTrackId }
            ) {
                collectionFilterQuery = ""
                return@LaunchedEffect
            }

            val targetIdx = filteredCollectionTracks.indexOfFirst { it.second.id == targetTrackId }
                .takeIf { it >= 0 }
                ?: iceSkateItems.indexOfFirst { it.isCurrentTrack }
            if (targetIdx in iceSkateItems.indices) {
                glideToWallItemIndex(
                    targetIdx = targetIdx,
                    items = iceSkateItems,
                    isCol = true,
                    physics = collectionIcePhysics,
                    plan = finiteWallPlan,
                )
                pendingLocateTrackId = null
            } else if (!state.isLoadingExpandedTile) {
                pendingLocateTrackId = null
            }
        }

        // One-tap "locate playing song" glide triggered by LaunchModeBus or UI button.
        val latestStateForLocate by rememberUpdatedState(state)
        val latestOnOpenTileForLocate by rememberUpdatedState(onOpenTile)
        val latestRawCollectionTracks by rememberUpdatedState(rawCollectionTracks)
        val latestFilteredCollectionTracks by rememberUpdatedState(filteredCollectionTracks)
        val latestCollectionFilterQuery by rememberUpdatedState(collectionFilterQuery)
        val locateCurrentPlaying: () -> Unit = {
            val st = latestStateForLocate
            val curTrack = st.currentTrack
            if (curTrack == null) {
                SpatialPlayerRepository.showTransientBanner("当前没有正在播放的曲目")
            } else {
                val curExpanded = st.expandedTile
                val sourceTile = st.playingSourceTile
                if (curExpanded == null) {
                    if (sourceTile != null) {
                        pendingLocateTrackId = curTrack.id
                        latestOnOpenTileForLocate(sourceTile)
                    } else {
                        val directHomeIdx = st.exploreTiles.indexOfFirst { tile ->
                            tile.id == curTrack.id || tile.preloadedTracks.any { it.id == curTrack.id }
                        }
                        val curItems = iceSkateItemsUpdated
                        if (directHomeIdx in curItems.indices) {
                            glideToWallItemIndex(
                                targetIdx = directHomeIdx,
                                items = curItems,
                                isCol = false,
                                physics = homeIcePhysics,
                                plan = finiteWallPlanUpdated,
                            )
                        } else {
                            SpatialPlayerRepository.showTransientBanner("当前曲目未在当前书库页中")
                        }
                    }
                } else {
                    if (sourceTile != null && sourceTile.id != curExpanded.id) {
                        pendingLocateTrackId = curTrack.id
                        latestOnOpenTileForLocate(sourceTile)
                    } else {
                        val curItems = iceSkateItemsUpdated
                        val filteredTracks = latestFilteredCollectionTracks
                        val rawTracks = latestRawCollectionTracks
                        val visibleIdx = filteredTracks.indexOfFirst { it.second.id == curTrack.id }
                            .takeIf { it >= 0 }
                            ?: curItems.indexOfFirst { it.isCurrentTrack }
                        when {
                            visibleIdx in curItems.indices -> {
                                glideToWallItemIndex(
                                    targetIdx = visibleIdx,
                                    items = curItems,
                                    isCol = true,
                                    physics = collectionIcePhysics,
                                    plan = finiteWallPlanUpdated,
                                )
                            }
                            latestCollectionFilterQuery.isNotBlank() && rawTracks.any { it.id == curTrack.id } -> {
                                pendingLocateTrackId = curTrack.id
                                collectionFilterQuery = ""
                            }
                            else -> {
                                SpatialPlayerRepository.showTransientBanner("当前曲目不在此歌单中")
                            }
                        }
                    }
                }
            }
        }
        val latestLocateCurrentPlaying by rememberUpdatedState(locateCurrentPlaying)
        LaunchedEffect(Unit) {
            LaunchModeBus.commands.collect { cmd ->
                if (cmd == "locate_playing") latestLocateCurrentPlaying()
            }
        }

        // Keep off-screen spine side visible outside the tile pointerInput Box so quick-nav taps never hit edge tiles.
        var activeOffscreenSpineSide by remember(activeSubWallId) { mutableStateOf(OffscreenSpineSide.NONE) }

        // Full-bleed unified ice-skate pointer surface (drag + inertia fling + scroll wheel + hover dwell + <0.01ms hit-test tap).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    val dragSlopPx = maxOf(viewConfiguration.touchSlop, 10.dp.toPx())
                    awaitPointerEventScope {
                        var isPointerDown = false
                        var didDrag = false
                        var wasGlidingOnDown = false
                        var longPinchExpandedThisPress = false
                        var longPinchJob: kotlinx.coroutines.Job? = null
                        var downTimeMs = 0L
                        var downPos = Offset.Zero
                        var totalMoved = Offset.Zero
                        var lastHovered: HoveredBravaisTileKey? = null

                        fun updateHoverFromScreenPos(pos: Offset) {
                            val canHover = !isPointerDown &&
                                !isChromeModalBlockingUpdated &&
                                !wallTransition.isActiveState.value &&
                                !activeIcePhysicsUpdated.isActivelyMoving &&
                                entranceProgressState.floatValue >= 0.999f
                            val nextHover = if (canHover) {
                                val items = iceSkateItemsUpdated
                                val pan = activeIcePhysicsUpdated.renderPanState.value
                                val hit = hitTestBravaisIceSkateTile(
                                    screenX = pos.x,
                                    screenY = pos.y,
                                    panX = pan.x,
                                    panY = pan.y,
                                    viewportWPx = viewportWPxUpdated,
                                    viewportHPx = viewportHPxUpdated,
                                    densityPx = densityPxUpdated,
                                    itemCount = items.size,
                                    isCollectionMode = currentIsCollection,
                                    seamWidthDp = animatedWallSeamGapDpState.value,
                                    tiltDeg = tiltDegState.value,
                                    hitSafeTopPx = hitSafeTopPxUpdated,
                                    hitSafeBottomPx = hitSafeBottomPxUpdated,
                                    tileScale = tileScaleUpdated,
                                    finiteWallPlan = finiteWallPlanUpdated,
                                    reflowController = reflowController,
                                    reflowNowMs = android.os.SystemClock.uptimeMillis(),
                                    includeSeamPadding = true,
                                )
                                if (hit != null && hit.itemIndex in items.indices) {
                                    HoveredBravaisTileKey(hit.col, hit.row, hit.slotIndex, hit.itemIndex)
                                } else {
                                    null
                                }
                            } else {
                                null
                            }
                            val sameIdentity = lastHovered?.col == nextHover?.col &&
                                lastHovered?.row == nextHover?.row &&
                                lastHovered?.slotIndex == nextHover?.slotIndex
                            if (!sameIdentity) {
                                lastHovered = nextHover
                                rawHoveredTileKeyState.value = nextHover
                            }
                        }

                        while (true) {
                            val event = awaitPointerEvent()
                            when (event.type) {
                                PointerEventType.Enter -> {
                                    val pos = event.changes.firstOrNull()?.position ?: continue
                                    updateHoverFromScreenPos(pos)
                                }
                                PointerEventType.Exit -> {
                                    if (lastHovered != null) {
                                        lastHovered = null
                                        rawHoveredTileKeyState.value = null
                                    }
                                }
                                PointerEventType.Scroll -> {
                                    if (!isChromeModalBlockingUpdated) {
                                        val scrollDelta = event.changes.firstOrNull()?.scrollDelta ?: Offset.Zero
                                        if (scrollDelta != Offset.Zero) {
                                            event.changes.forEach { it.consume() }
                                            if (lastHovered != null) {
                                                lastHovered = null
                                                rawHoveredTileKeyState.value = null
                                                stableHoveredTileKeyState.value = null
                                            }
                                            // Do NOT collapse a pinned 6×6 card on gentle wall scrolling!
                                            // Match natural scroll direction (-delta) rotated into lattice-local space.
                                            val localScroll = rotatePoint2D(
                                                x = -scrollDelta.x,
                                                y = -scrollDelta.y,
                                                pivotX = 0f,
                                                pivotY = 0f,
                                                deg = -tiltDegState.value,
                                            )
                                            activeIcePhysicsUpdated.injectScrollImpulse(
                                                scrollDeltaLocal = localScroll,
                                                nowMs = event.changes.firstOrNull()?.uptimeMillis ?: android.os.SystemClock.uptimeMillis(),
                                            )
                                        }
                                    }
                                }
                                PointerEventType.Press -> {
                                    if (isChromeModalBlockingUpdated) continue
                                    val change = event.changes.firstOrNull { it.changedToDownIgnoreConsumed() } ?: continue
                                    isPointerDown = true
                                    didDrag = false
                                    longPinchExpandedThisPress = false
                                    longPinchJob?.cancel()
                                    downTimeMs = change.uptimeMillis
                                    downPos = change.position
                                    totalMoved = Offset.Zero
                                    val physics = activeIcePhysicsUpdated
                                    wasGlidingOnDown = physics.isActivelyMoving
                                    // Brake immediately only if wall is already gliding; defer onPointerDown
                                    // until drag slop (10.dp) is exceeded so pure press micro-jitter never
                                    // cancels hover dwell or flips kinetic gliding state!
                                    if (wasGlidingOnDown) {
                                        physics.onPointerDown(change.uptimeMillis)
                                    } else {
                                        // Eye-gaze + pinch support (PICO OS 6 Shared Space isolates raw gaze
                                        // hover coordinates, so a brief 300ms stationary pinch-hold on any gazed
                                        // tile expands it to 6×6 while quick-pinch still enters immediately!).
                                        val pressSnapshotPos = downPos
                                        longPinchJob = reflowScope.launch {
                                            delay(300L)
                                            if (!isPointerDown || didDrag || wasGlidingOnDown) return@launch
                                            if (isChromeModalBlockingUpdated || wallTransition.isActiveState.value) return@launch
                                            if (entranceProgressState.floatValue < 0.999f) return@launch
                                            val items = iceSkateItemsUpdated
                                            if (items.isEmpty()) return@launch
                                            val nowMs = android.os.SystemClock.uptimeMillis()
                                            val pan = activeIcePhysicsUpdated.renderPanState.value
                                            val hit = hitTestBravaisIceSkateTile(
                                                screenX = pressSnapshotPos.x,
                                                screenY = pressSnapshotPos.y,
                                                panX = pan.x,
                                                panY = pan.y,
                                                viewportWPx = viewportWPxUpdated,
                                                viewportHPx = viewportHPxUpdated,
                                                densityPx = densityPxUpdated,
                                                itemCount = items.size,
                                                isCollectionMode = currentIsCollection,
                                                seamWidthDp = animatedWallSeamGapDpState.value,
                                                tiltDeg = tiltDegState.value,
                                                hitSafeTopPx = hitSafeTopPxUpdated,
                                                hitSafeBottomPx = hitSafeBottomPxUpdated,
                                                tileScale = tileScaleUpdated,
                                                finiteWallPlan = finiteWallPlanUpdated,
                                                reflowController = reflowController,
                                                reflowNowMs = nowMs,
                                                includeSeamPadding = true,
                                            )
                                            if (hit != null && hit.itemIndex in items.indices) {
                                                val curExp = reflowController.expandedBlockState.value
                                                val alreadyExpandedThis = curExp != null &&
                                                    curExp.blockCol == hit.col &&
                                                    curExp.blockRow == hit.row &&
                                                    curExp.slotIndex == hit.slotIndex
                                                if (!alreadyExpandedThis) {
                                                    longPinchExpandedThisPress = true
                                                    reflowController.expand(
                                                        blockCol = hit.col,
                                                        blockRow = hit.row,
                                                        slotIndex = hit.slotIndex,
                                                        itemIndex = hit.itemIndex,
                                                        nowMs = nowMs,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                PointerEventType.Move -> {
                                    if (isChromeModalBlockingUpdated) {
                                        longPinchJob?.cancel()
                                        longPinchJob = null
                                        isPointerDown = false
                                        didDrag = false
                                        continue
                                    }
                                    val change = event.changes.firstOrNull() ?: continue
                                    if (!isPointerDown) {
                                        updateHoverFromScreenPos(change.position)
                                        continue
                                    }
                                    val delta = change.positionChangeIgnoreConsumed()
                                    if (delta == Offset.Zero) continue
                                    totalMoved += delta
                                    if (!didDrag && hypot(totalMoved.x, totalMoved.y) > dragSlopPx) {
                                        didDrag = true
                                        longPinchJob?.cancel()
                                        longPinchJob = null
                                        if (!wasGlidingOnDown) {
                                            activeIcePhysicsUpdated.onPointerDown(downTimeMs)
                                        }
                                        if (lastHovered != null) {
                                            lastHovered = null
                                            rawHoveredTileKeyState.value = null
                                            stableHoveredTileKeyState.value = null
                                        }
                                        // Do NOT collapse a pinned 6×6 card on gentle wall panning!
                                    }
                                    if (didDrag) {
                                        change.consume()
                                        val localDelta = rotatePoint2D(
                                            x = delta.x,
                                            y = delta.y,
                                            pivotX = 0f,
                                            pivotY = 0f,
                                            deg = -tiltDegState.value,
                                        )
                                        activeIcePhysicsUpdated.onDragDelta(localDelta, change.uptimeMillis)
                                    }
                                }
                                PointerEventType.Release -> {
                                    longPinchJob?.cancel()
                                    longPinchJob = null
                                    if (isChromeModalBlockingUpdated) {
                                        isPointerDown = false
                                        didDrag = false
                                        longPinchExpandedThisPress = false
                                        continue
                                    }
                                    if (!isPointerDown) continue
                                    val change = event.changes.firstOrNull { it.changedToUpIgnoreConsumed() } ?: event.changes.firstOrNull()
                                    val nowMs = change?.uptimeMillis ?: android.os.SystemClock.uptimeMillis()
                                    val releasePos = change?.position ?: downPos
                                    val physics = activeIcePhysicsUpdated
                                    if (longPinchExpandedThisPress) {
                                        // Long-pinch just expanded this tile to 6×6: keep it pinned open!
                                        longPinchExpandedThisPress = false
                                    } else if (didDrag) {
                                        physics.onDragEnd(nowMs)
                                    } else if (wasGlidingOnDown) {
                                        physics.onDragCancel(nowMs)
                                    } else {
                                        val items = iceSkateItemsUpdated
                                        val pan = physics.renderPanState.value
                                        val hit = hitTestBravaisIceSkateTile(
                                            screenX = releasePos.x,
                                            screenY = releasePos.y,
                                            panX = pan.x,
                                            panY = pan.y,
                                            viewportWPx = viewportWPxUpdated,
                                            viewportHPx = viewportHPxUpdated,
                                            densityPx = densityPxUpdated,
                                            itemCount = items.size,
                                            isCollectionMode = currentIsCollection,
                                            seamWidthDp = animatedWallSeamGapDpState.value,
                                            tiltDeg = tiltDegState.value,
                                            hitSafeTopPx = hitSafeTopPxUpdated,
                                            hitSafeBottomPx = hitSafeBottomPxUpdated,
                                            tileScale = tileScaleUpdated,
                                            finiteWallPlan = finiteWallPlanUpdated,
                                            reflowController = reflowController,
                                            reflowNowMs = android.os.SystemClock.uptimeMillis(),
                                        )
                                        if (lastHovered != null) {
                                            lastHovered = null
                                            rawHoveredTileKeyState.value = null
                                            stableHoveredTileKeyState.value = null
                                        }
                                        // Collapse pinned 6×6 card on empty non-tile tap OR entering a tile/song.
                                        reflowController.collapse(android.os.SystemClock.uptimeMillis())
                                        if (hit != null && hit.itemIndex in items.indices) {
                                            lastTappedScreenPosRef[0] = releasePos
                                            items[hit.itemIndex].onClick()
                                        }
                                    }
                                    isPointerDown = false
                                    didDrag = false
                                }
                                else -> {
                                    if (isPointerDown && event.changes.none { it.pressed }) {
                                        longPinchJob?.cancel()
                                        longPinchJob = null
                                        longPinchExpandedThisPress = false
                                        if (didDrag || wasGlidingOnDown) {
                                            activeIcePhysicsUpdated.onDragCancel(android.os.SystemClock.uptimeMillis())
                                        }
                                        isPointerDown = false
                                        didDrag = false
                                    }
                                }
                            }
                        }
                    }
                },
        ) {
            // Draw-phase ambient cover color gravity glow (0 recompositions during 650ms transition).
            Spacer(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val backdropEp = backdropEntranceState.floatValue.coerceIn(0f, 1f)
                        if (backdropEp > 0.01f) {
                            val c = gravityColorState.value
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        c.copy(alpha = 0.13f * backdropEp),
                                        c.copy(alpha = 0.04f * backdropEp),
                                        Color.Transparent,
                                    ),
                                    radius = size.maxDimension * 0.65f,
                                ),
                            )
                        }
                    },
            )

            // 100× Zero-Recomposition BravaisIceSkateWall + rest-only SpatialHoverEffect overlay.
            run {
                val bleedPx = with(density) { RotateBleed.toPx() }
                val bleedRoundPx = bleedPx.roundToInt()
                val viewportWRoundPx = with(density) { viewportW.roundToPx() }
                val viewportHRoundPx = with(density) { viewportH.roundToPx() }
                val rotWPx = viewportWRoundPx + bleedRoundPx * 2
                val rotHPx = viewportHRoundPx + bleedRoundPx * 2
                val activePanState = activeIcePhysics.renderPanState
                val isWaiting = when {
                    isCollectionMode -> state.isLoadingExpandedTile
                    isArtistMode -> state.isLoadingArtistProfile
                    else -> state.isLoadingExplore
                }

                BravaisIceSkateWall(
                    displayItems = iceSkateItems,
                    isCollectionMode = isSubWallMode,
                    displayMode = displayMode,
                    isWaiting = isWaiting,
                    viewportW = viewportW,
                    viewportH = viewportH,
                    safeLeft = safeLeft,
                    safeTop = safeTop,
                    safeRight = safeRight,
                    safeBottom = safeBottom,
                    tiltDegState = tiltDegState,
                    panState = activePanState,
                    seamWidthDpState = animatedWallSeamGapDpState,
                    tileScale = tileScale,
                    posterTintEnabled = state.bravaisPosterTintEnabled,
                    backdropColor = wallBackdropColor,
                    backdropOpacity = state.bravaisBackdropOpacity,
                    isDaylight = wallIsDaylight,
                    externalFastTable = fastTable,
                    finiteWallPlan = finiteWallPlan,
                    wallTransition = wallTransition,
                    reflowController = reflowController,
                    safeTopDpState = animatedSafeTopDpState,
                    renderExpandedCardInSeparate3dLayer = !isChromeModalBlocking && !isWallTransitioning,
                    backdropEntranceProgressState = backdropEntranceState,
                    albumMosaicCover = if (isAlbumPosterMode && collectionFilterQuery.isBlank() && albumWallArtPlan?.mode == AlbumWallArtMode.MOSAIC) {
                        albumMosaicBitmap
                    } else {
                        null
                    },
                )

                // Card-local single-SpaceRenderNode experimental 3D top-left magnetic peel-up & reverse
                // collapse plane for the active 6×6 focus poster (`z = 4.dp -> 26.dp`).
                // Mounted inside OversizedRotatedSpaceHost and sized TIGHTLY around ONLY the single
                // expanded card itself (never fillMaxSize!) so sibling tiles at `z = 4.5.dp` remain
                // 100% unobstructed along PICO OS 6 eye-gaze raycasts!
                if (activeMagneticCard != null &&
                    !isChromeModalBlocking &&
                    !isWallTransitioning &&
                    iceSkateItems.isNotEmpty()
                ) {
                    OversizedRotatedSpaceHost(
                        rotWPx = rotWPx,
                        rotHPx = rotHPx,
                        bleedRoundPx = bleedRoundPx,
                        zDp = 0.dp,
                        tiltDegProvider = { tiltDegState.value },
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        BravaisExpandedMagneticCardLayer(
                            displayItems = iceSkateItems,
                            fastTable = fastTable,
                            reflowController = reflowController,
                            isCollectionMode = isSubWallMode,
                            displayMode = displayMode,
                            viewportW = viewportW,
                            viewportH = viewportH,
                            bleedPx = bleedPx,
                            safeLeft = safeLeft,
                            safeTop = safeTop,
                            safeRight = safeRight,
                            safeBottom = safeBottom,
                            tiltDegState = tiltDegState,
                            panState = activePanState,
                            seamWidthDpState = animatedWallSeamGapDpState,
                            tileScale = tileScale,
                            isDaylight = wallIsDaylight,
                            posterTintEnabled = state.bravaisPosterTintEnabled,
                            safeTopDpState = animatedSafeTopDpState,
                        )
                    }
                }

                // Rest-state SpatialHoverEffect overlay: stays active even when a 6×6 card is pinned
                // open so gazing or hovering ANY OTHER tile immediately lifts poster tint & fills seams!
                // (Only suspended during active panning, wall transitions, or the 649ms reflow flight.)
                val showRestHoverOverlay = !activeIcePhysics.isKineticGlidingState.value &&
                    entranceProgressState.floatValue >= 0.999f &&
                    !wallTransition.isActiveState.value &&
                    !pendingEnterSubWall &&
                    pendingExitSeamTile == null &&
                    pendingExitArtistProfile == null &&
                    !isChromeModalBlocking &&
                    !reflowController.isAnimatingState.value &&
                    iceSkateItems.isNotEmpty()
                if (showRestHoverOverlay) {
                    val modeTag = when {
                        isCollectionMode -> "rest_${expandedTile?.id}"
                        isArtistMode -> "rest_artist_${activeArtistProfile?.artistName}_${state.artistShowingAllSongs}"
                        else -> "rest_${state.currentSource}_${state.exploreCategory}"
                    }
                    OversizedRotatedSpaceHost(
                        rotWPx = rotWPx,
                        rotHPx = rotHPx,
                        bleedRoundPx = bleedRoundPx,
                        zDp = 0.dp,
                        tiltDegProvider = { tiltDegState.value },
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        BravaisIceSkateRestHoverOverlay(
                            modeTag = "${modeTag}_${if (wallIsDaylight) "d" else "n"}",
                            items = iceSkateItems,
                            fastTable = fastTable,
                            hoverFastTable = hoverFastTable,
                            isCollectionMode = isSubWallMode,
                            displayMode = displayMode,
                            viewportW = viewportW,
                            viewportH = viewportH,
                            bleedPx = bleedPx,
                            safeLeft = safeLeft,
                            safeTop = safeTop,
                            safeRight = safeRight,
                            safeBottom = safeBottom,
                            hitSafeTop = hitSafeTop,
                            hitSafeBottom = hitSafeBottom,
                            tiltDeg = tiltDegState.value,
                            settledPan = activeIcePhysics.settledPanState.value,
                            seamWidthDp = animatedWallSeamGapDpState.value,
                            tileScale = tileScale,
                            isDaylight = wallIsDaylight,
                            finiteWallPlan = finiteWallPlan,
                            reflowController = reflowController,
                            expandedReflowTarget = expandedReflowTarget,
                            safeTopDpState = animatedSafeTopDpState,
                        )
                    }
                }

                if (portalGlowStrength > 0.004f) {
                    val safeLeftPx = with(density) { safeLeft.toPx() }
                    val safeRightPx = with(density) { safeRight.toPx() }
                    val safeBottomPx = with(density) { safeBottom.toPx() }
                    val portalShader = remember { RuntimeShader(PORTAL_OUTER_HALO_AGSL) }
                    val portalBrush = remember(portalShader) { ShaderBrush(portalShader) }
                    Spacer(
                        modifier = Modifier
                            .fillMaxSize()
                            .offset(z = XrZLayers.WALL_BASE.dp)
                            .drawBehind {
                                val backdropEp = backdropEntranceState.floatValue.coerceIn(0f, 1f)
                                if (backdropEp <= 0.01f) return@drawBehind
                                val liveSafeTopPx = animatedSafeTopDpState.value * density.density
                                val g = gravityColorState.value
                                val maxExtPx = 36.dp.toPx()
                                val glowWPx = (if (wallIsDaylight) 10.5.dp else 14.dp).toPx()
                                portalShader.setFloatUniform("uRect", safeLeftPx, liveSafeTopPx, safeRightPx, safeBottomPx)
                                portalShader.setFloatUniform("uGlowWidth", glowWPx)
                                portalShader.setFloatUniform("uMaxExtent", maxExtPx)
                                portalShader.setFloatUniform("uCornerRadius", 0f)
                                portalShader.setFloatUniform("uStrength", portalGlowStrength * backdropEp)
                                portalShader.setFloatUniform("uSillStrength", if (wallIsDaylight) 0.22f else 0.30f)
                                portalShader.setFloatUniform("uCoreWhiteMix", if (wallIsDaylight) 0.14f else 0.16f)
                                portalShader.setFloatUniform("uGlowGain", if (wallIsDaylight) 0.44f else 0.72f)
                                portalShader.setFloatUniform("uAccent", g.red, g.green, g.blue)
                                drawRect(brush = portalBrush)
                            },
                    )
                } else if (displayMode == BravaisDisplayMode.CLASSIC_RECT) {
                    val safeLeftPx = with(density) { safeLeft.toPx() }
                    val safeRightPx = with(density) { safeRight.toPx() }
                    val safeBottomPx = with(density) { safeBottom.toPx() }
                    val borderCol = if (wallIsDaylight) Color(0x28181A20) else Color(0x14FFFFFF)
                    Spacer(
                        modifier = Modifier
                            .fillMaxSize()
                            .offset(z = XrZLayers.WALL_BASE.dp)
                            .drawBehind {
                                val backdropEp = backdropEntranceState.floatValue.coerceIn(0f, 1f)
                                if (backdropEp <= 0.01f) return@drawBehind
                                val liveSafeTopPx = animatedSafeTopDpState.value * density.density
                                val strokeW = (if (wallIsDaylight) 0.75.dp else 0.55.dp).toPx()
                                val half = strokeW * 0.5f
                                drawRect(
                                    color = borderCol.copy(alpha = borderCol.alpha * backdropEp),
                                    topLeft = Offset(safeLeftPx + half, liveSafeTopPx + half),
                                    size = Size(
                                        width = (safeRightPx - safeLeftPx - strokeW).coerceAtLeast(1f),
                                        height = (safeBottomPx - liveSafeTopPx - strokeW).coerceAtLeast(1f),
                                    ),
                                    style = Stroke(width = strokeW),
                                )
                            },
                    )
                }
            }

            // Dedicated full-height rotated host for BravaisCollectionSeam (-4°) OR BravaisArtistPosterSeam (-10°)
            // sharing exact tile-parity fade (FEATHERED_BORDERLESS vs CLASSIC_RECT) flush with the flat wall plane.
            if (renderedSeamTile != null || renderedArtistProfile != null) {
                val density = LocalDensity.current
                val bleedPx = with(density) { RotateBleed.toPx() }
                val bleedRoundPx = bleedPx.roundToInt()
                val viewportWPx = with(density) { viewportW.roundToPx() }
                val viewportHPx = with(density) { viewportH.roundToPx() }
                val rotWPx = viewportWPx + bleedRoundPx * 2
                val rotHPx = viewportHPx + bleedRoundPx * 2
                val safeLeftPx = with(density) { safeLeft.toPx() }
                val safeRightPx = with(density) { safeRight.toPx() }
                val safeTopPx = with(density) { safeTop.toPx() }
                val safeBottomPx = with(density) { safeBottom.toPx() }
                val edgeBounds = computeWallEdgeBoundsPx(
                    displayMode = displayMode,
                    viewportWPx = viewportWPx.toFloat(),
                    viewportHPx = viewportHPx.toFloat(),
                    safeLeftPx = safeLeftPx,
                    safeRightPx = safeRightPx,
                    safeTopPx = safeTopPx,
                    safeBottomPx = safeBottomPx,
                    densityPx = density.density,
                )
                val pivotXPx = viewportWPx * 0.5f
                val pivotYPx = viewportHPx * 0.5f
                val edgeTriggerPx = with(density) { 56.dp.toPx() }

                val isArtistSeamRendered = (renderedSeamTile == null && renderedArtistProfile != null) || isRenderedAlbumPoster
                // Computes exact seam pan.x synchronized 1:1 with `BravaisIceSkateCanvas` unifiedPan during
                // enter/exit transitions AND exact vertical compensation `yComp = -panX * tan(tiltDeg)` so
                // panning horizontally moves BOTH Collection Spine (-4°) & Artist Poster (-10°) purely
                // horizontally in screen space (`ΔY_screen ≡ 0`)!
                fun resolveLiveSeamPanXPx(): Float {
                    val baseX = collectionPanState.value.x
                    if (wallTransition.isActiveState.value &&
                        (wallTransition.kind == BravaisWallTransitionKind.FLIP_ENTER_COLLECTION ||
                            wallTransition.kind == BravaisWallTransitionKind.FLIP_EXIT_COLLECTION)
                    ) {
                        val snapPanX = wallTransition.snapshot?.pan?.x
                        if (snapPanX != null) {
                            val panT = solveCubicBezierY(
                                (wallTransition.elapsedMsState.value / 250f).coerceIn(0f, 1f),
                                0.4f,
                                0f,
                                0.2f,
                                1f,
                            )
                            return snapPanX + (baseX - snapPanX) * panT
                        }
                    }
                    return baseX
                }

                fun resolveDisplayedSeamWidthPx(): Float {
                    val widthDp = if (isArtistSeamRendered) {
                        animatedWallSeamGapDpState.value.coerceAtMost(artistPosterTargetWidthDp)
                    } else {
                        seamWidthDpState.value
                    }
                    return with(density) { widthDp.dp.toPx() }.coerceAtLeast(0f)
                }

                val seamCombinedFadeSpanProvider: () -> CombinedTileFadeSpan = remember(
                    viewportWPx,
                    bleedPx,
                    rotHPx,
                    edgeBounds,
                    pivotXPx,
                    pivotYPx,
                    collectionPanState,
                    seamWidthDpState,
                    animatedWallSeamGapDpState,
                    animatedSafeTopDpState,
                    tiltDegState,
                    isArtistSeamRendered,
                    artistPosterTargetWidthDp,
                    density,
                ) {
                    {
                        val curSeamWidthPx = resolveDisplayedSeamWidthPx().coerceAtLeast(1f)
                        val curStaticSeamXPx = (viewportWPx - curSeamWidthPx) * 0.5f
                        val livePanXPx = resolveLiveSeamPanXPx()
                        val leftPx = curStaticSeamXPx + livePanXPx
                        val liveEdgeTopPx = edgeBounds.liveEdgeTopPx(animatedSafeTopDpState.value * density.density)
                        val curTiltDeg = tiltDegState.value
                        val yCompPx = computeSeamHorizontalPanVerticalCompPx(livePanXPx, curTiltDeg)
                            .coerceIn(-bleedPx * 0.85f, bleedPx * 0.85f)
                        CombinedTileFadeSpan(
                            h = computeTileHorizontalFadeSpan(
                                tileLeftPx = leftPx,
                                tileTopPx = -bleedPx + yCompPx,
                                tileWidthPx = curSeamWidthPx,
                                tileHeightPx = rotHPx.toFloat(),
                                edgeLeftPx = edgeBounds.edgeLeftPx,
                                edgeRightPx = edgeBounds.edgeRightPx,
                                fadeWidthPx = edgeBounds.fadeWidthPx,
                                pivotXPx = pivotXPx,
                                pivotYPx = pivotYPx,
                                tiltDeg = curTiltDeg,
                            ),
                            v = computeTileVerticalFadeSpan(
                                tileLeftPx = leftPx,
                                tileTopPx = -bleedPx + yCompPx,
                                tileWidthPx = curSeamWidthPx,
                                tileHeightPx = rotHPx.toFloat(),
                                edgeTopPx = liveEdgeTopPx,
                                edgeBottomPx = edgeBounds.edgeBottomPx.coerceAtLeast(liveEdgeTopPx + 1f),
                                fadeHeightPx = edgeBounds.fadeHeightPx,
                                pivotXPx = pivotXPx,
                                pivotYPx = pivotYPx,
                                tiltDeg = curTiltDeg,
                            ),
                        )
                    }
                }

                val offscreenSpineSide by remember(
                    viewportWPx,
                    bleedPx,
                    safeTopPx,
                    safeBottomPx,
                    edgeTriggerPx,
                    pivotXPx,
                    pivotYPx,
                    collectionPanState,
                    seamWidthDpState,
                    animatedWallSeamGapDpState,
                    tiltDegState,
                    isArtistSeamRendered,
                    artistPosterTargetWidthDp,
                    density,
                ) {
                    derivedStateOf {
                        val curSeamWidthPx = resolveDisplayedSeamWidthPx().coerceAtLeast(1f)
                        val curStaticSeamXPx = (viewportWPx - curSeamWidthPx) * 0.5f
                        val livePanXPx = resolveLiveSeamPanXPx()
                        val curTiltDeg = tiltDegState.value
                        val yCompPx = computeSeamHorizontalPanVerticalCompPx(livePanXPx, curTiltDeg)
                            .coerceIn(-bleedPx * 0.85f, bleedPx * 0.85f)
                        resolveOffscreenSpineSide(
                            seamLeftPx = curStaticSeamXPx + livePanXPx,
                            seamTopPx = safeTopPx + yCompPx,
                            seamWidthPx = curSeamWidthPx,
                            seamHeightPx = (safeBottomPx - safeTopPx).coerceAtLeast(1f),
                            viewportWidthPx = viewportWPx.toFloat(),
                            edgeTriggerPx = edgeTriggerPx,
                            pivotXPx = pivotXPx,
                            pivotYPx = pivotYPx,
                            tiltDeg = curTiltDeg,
                        )
                    }
                }

                LaunchedEffect(offscreenSpineSide) {
                    activeOffscreenSpineSide = offscreenSpineSide
                }

                val seamPositionModifier = Modifier
                    .offset {
                        val curSeamWidthPx = resolveDisplayedSeamWidthPx()
                        val curStaticSeamXPx = (viewportWPx - curSeamWidthPx) * 0.5f
                        val livePanXPx = resolveLiveSeamPanXPx()
                        val yCompPx = computeSeamHorizontalPanVerticalCompPx(livePanXPx, tiltDegState.value)
                            .coerceIn(-bleedPx * 0.85f, bleedPx * 0.85f)
                        IntOffset(
                            x = (bleedPx + curStaticSeamXPx + livePanXPx).roundToInt(),
                            y = yCompPx.roundToInt(),
                        )
                    }
                    .zOffset { XrZLayers.WALL_COLLECTION_SPINE.dp.toPx() }
                val seamBodyFadeModifier = Modifier.optimizedEdgeFadeMask(seamCombinedFadeSpanProvider)
                val seamLeafFadeResolver = remember(
                    viewportWPx,
                    bleedPx,
                    edgeBounds,
                    pivotXPx,
                    pivotYPx,
                    collectionPanState,
                    seamWidthDpState,
                    animatedWallSeamGapDpState,
                    animatedSafeTopDpState,
                    tiltDegState,
                    isArtistSeamRendered,
                    artistPosterTargetWidthDp,
                    density,
                ) {
                    SeamLeafFadeSpanResolver { leafOffsetInSeamPx, leafSizePx, leafTotalZDp ->
                        val curSeamWidthPx = resolveDisplayedSeamWidthPx().coerceAtLeast(1f)
                        val curStaticSeamXPx = (viewportWPx - curSeamWidthPx) * 0.5f
                        val livePanXPx = resolveLiveSeamPanXPx()
                        val liveEdgeTopPx = edgeBounds.liveEdgeTopPx(animatedSafeTopDpState.value * density.density)
                        val curTiltDeg = tiltDegState.value
                        val yCompPx = computeSeamHorizontalPanVerticalCompPx(livePanXPx, curTiltDeg)
                            .coerceIn(-bleedPx * 0.85f, bleedPx * 0.85f)
                        val leafLeftPx = curStaticSeamXPx + livePanXPx + leafOffsetInSeamPx.x
                        val leafTopPx = -bleedPx + yCompPx + leafOffsetInSeamPx.y
                        val leafW = leafSizePx.width.toFloat().coerceAtLeast(1f)
                        val leafH = leafSizePx.height.toFloat().coerceAtLeast(1f)
                        val alignedLeftPx = computePerspectiveAlignedEdgeX(
                            borderScreenXPx = edgeBounds.edgeLeftPx,
                            pivotXPx = pivotXPx,
                            leafTotalZDp = leafTotalZDp,
                        )
                        val alignedRightPx = computePerspectiveAlignedEdgeX(
                            borderScreenXPx = edgeBounds.edgeRightPx,
                            pivotXPx = pivotXPx,
                            leafTotalZDp = leafTotalZDp,
                        )
                        val alignedFadeW = if (edgeBounds.fadeWidthPx <= 0.5f) {
                            0f
                        } else {
                            edgeBounds.fadeWidthPx * ((alignedRightPx - alignedLeftPx) / (edgeBounds.edgeRightPx - edgeBounds.edgeLeftPx).coerceAtLeast(1f))
                        }
                        CombinedTileFadeSpan(
                            h = computeTileHorizontalFadeSpan(
                                tileLeftPx = leafLeftPx,
                                tileTopPx = leafTopPx,
                                tileWidthPx = leafW,
                                tileHeightPx = leafH,
                                edgeLeftPx = alignedLeftPx,
                                edgeRightPx = alignedRightPx,
                                fadeWidthPx = alignedFadeW,
                                pivotXPx = pivotXPx,
                                pivotYPx = pivotYPx,
                                tiltDeg = curTiltDeg,
                            ),
                            v = computeTileVerticalFadeSpan(
                                tileLeftPx = leafLeftPx,
                                tileTopPx = leafTopPx,
                                tileWidthPx = leafW,
                                tileHeightPx = leafH,
                                edgeTopPx = liveEdgeTopPx,
                                edgeBottomPx = edgeBounds.edgeBottomPx.coerceAtLeast(liveEdgeTopPx + 1f),
                                fadeHeightPx = edgeBounds.fadeHeightPx,
                                pivotXPx = pivotXPx,
                                pivotYPx = pivotYPx,
                                tiltDeg = curTiltDeg,
                            ),
                        )
                    }
                }

                OversizedRotatedSpaceHost(
                    rotWPx = rotWPx,
                    rotHPx = rotHPx,
                    bleedRoundPx = bleedRoundPx,
                    zDp = 0.dp,
                    tiltDegProvider = { tiltDegState.value },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (renderedSeamTile != null) {
                        if (renderedSeamTile.isAlbumCollection()) {
                            BravaisAlbumPosterSeam(
                                tile = renderedSeamTile,
                                tracks = rawCollectionTracks,
                                isLoading = expandedTile != null && state.isLoadingExpandedTile && rawCollectionTracks.isEmpty(),
                                filterQuery = collectionFilterQuery,
                                onFilterQueryChange = { collectionFilterQuery = it },
                                onOpenArtist = { artistName ->
                                    SpatialPlayerRepository.openArtistHotSongs(
                                        artistName = artistName,
                                        preferredSource = renderedSeamTile.sourceType,
                                    )
                                },
                                onPlayAll = onPlayAllExpanded,
                                onShufflePlay = onShufflePlayExpanded,
                                onAppendToQueue = onAppendExpandedToQueue,
                                onRecenter = recenterCollectionSpine,
                                onRefresh = {
                                    SpatialPlayerRepository.openPlaylistTile(
                                        renderedSeamTile.copy(preloadedTracks = emptyList()),
                                    )
                                },
                                fullWidthDp = artistPosterTargetWidthDp,
                                openWidthDpState = animatedWallSeamGapDpState,
                                viewportH = viewportH,
                                safeTop = if (displayMode == BravaisDisplayMode.CLASSIC_RECT) 40.dp else 28.dp,
                                bottomClearance = 122.dp,
                                activeArtistHint = state.activeArtistProfile?.artistName.orEmpty(),
                                interactionEnabled = expandedTile != null,
                                bodyFadeModifier = seamBodyFadeModifier,
                                leafFadeResolver = seamLeafFadeResolver,
                                albumPaletteOverride = activeAlbumPalettePair?.second,
                                modifier = seamPositionModifier,
                            )
                        } else {
                            BravaisCollectionSeam(
                                tile = renderedSeamTile,
                                trackCount = renderedSeamTrackCount,
                                isLoading = expandedTile != null && state.isLoadingExpandedTile && rawCollectionTracks.isEmpty(),
                                isCollapsed = renderedSeamCollapsed,
                                seamWidthDpState = seamWidthDpState,
                                filterQuery = collectionFilterQuery,
                                onFilterQueryChange = { collectionFilterQuery = it },
                                onBack = onCloseExpandedTile,
                                onRecenter = recenterCollectionSpine,
                                onToggleCollapse = { isSpineCollapsed = !isSpineCollapsed },
                                onPlayAll = onPlayAllExpanded,
                                onShufflePlay = onShufflePlayExpanded,
                                onAppendToQueue = onAppendExpandedToQueue,
                                visualConfig = state.visualConfig,
                                backgroundCoverUrl = state.currentTrack?.coverUrl ?: renderedSeamTile.coverUrl,
                                isPlaying = state.isPlaying,
                                isDaylight = wallIsDaylight,
                                seamFlipRotYDegState = seamFlipRotYState,
                                interactionEnabled = expandedTile != null,
                                viewportW = viewportW,
                                panState = collectionPanState,
                                viewportH = viewportH,
                                safeTop = if (displayMode == BravaisDisplayMode.CLASSIC_RECT) 40.dp else 28.dp,
                                bottomClearance = 122.dp,
                                bodyFadeModifier = seamBodyFadeModifier,
                                leafFadeResolver = seamLeafFadeResolver,
                                modifier = seamPositionModifier,
                            )
                        }
                    } else if (renderedArtistProfile != null) {
                        BravaisArtistPosterSeam(
                            profile = renderedArtistProfile,
                            isLoading = isArtistMode && state.isLoadingArtistProfile,
                            showingAllSongs = renderedArtistAllSongs,
                            albumFilterQuery = state.artistAlbumFilterQuery,
                            onAlbumFilterChange = { SpatialPlayerRepository.updateArtistAlbumFilter(it) },
                            onBack = { SpatialPlayerRepository.closeArtistProfile() },
                            onPlayTopSongs = { SpatialPlayerRepository.playArtistTopSongs(shuffle = false, morphToStage = false) },
                            onShuffleTopSongs = { SpatialPlayerRepository.playArtistTopSongs(shuffle = true, morphToStage = false) },
                            onEnqueueTopSongs = { SpatialPlayerRepository.enqueueArtistTopSongs() },
                            onPlaySong = { track -> SpatialPlayerRepository.playTrackInArtistProfile(track) },
                            onToggleAllSongs = { SpatialPlayerRepository.toggleArtistAllSongs() },
                            onRecenter = recenterCollectionSpine,
                            onRefresh = { SpatialPlayerRepository.refreshArtistProfile() },
                            visualConfig = state.visualConfig,
                            fullWidthDp = artistPosterTargetWidthDp,
                            openWidthDpState = animatedWallSeamGapDpState,
                            viewportH = viewportH,
                            safeTop = if (displayMode == BravaisDisplayMode.CLASSIC_RECT) 40.dp else 28.dp,
                            bottomClearance = 122.dp,
                            contentCrossfadeAlphaState = posterCrossfadeAlphaState,
                            interactionEnabled = isArtistMode,
                            bodyFadeModifier = seamBodyFadeModifier,
                            leafFadeResolver = seamLeafFadeResolver,
                            posterPaletteOverride = activeArtistPalettePair?.second,
                            modifier = seamPositionModifier,
                        )
                    }
                }
            }
        }

        // Single lightweight A+B quick-action overlay for the currently expanded 6×6 poster.
        // Mounted OUTSIDE the tile pointerInput Box so quick-action taps never leak through to tile clicks,
        // while sizing strictly to the compact top-right 2-button cluster keeps the 6×6 poster body 100% click-through!
        // Remains mounted during gentle wall panning so the controls track the pinned 6×6 poster at 90 Hz.
        if (expandedReflowTarget != null &&
            !isChromeModalBlocking &&
            !isWallTransitioning &&
            iceSkateItems.isNotEmpty()
        ) {
            val bleedPx = with(density) { RotateBleed.toPx() }
            val bleedRoundPx = bleedPx.roundToInt()
            val viewportWRoundPx = with(density) { viewportW.roundToPx() }
            val viewportHRoundPx = with(density) { viewportH.roundToPx() }
            val rotWPx = viewportWRoundPx + bleedRoundPx * 2
            val rotHPx = viewportHRoundPx + bleedRoundPx * 2

            val expandedTrack: TrackItem? = when {
                isCollectionMode -> filteredCollectionTracks.getOrNull(expandedReflowTarget.itemIndex)?.second
                isArtistMode -> {
                    if (state.artistShowingAllSongs) {
                        artistAllSongsList.getOrNull(expandedReflowTarget.itemIndex)
                    } else {
                        activeArtistProfile?.topSongs?.getOrNull(expandedReflowTarget.itemIndex)
                    }
                }
                else -> state.exploreTiles.getOrNull(expandedReflowTarget.itemIndex)
                    ?.preloadedTracks?.takeIf { it.size == 1 }?.firstOrNull()
            }
            val expandedPlaylistTile: PlaylistTile? = when {
                isCollectionMode -> null
                isArtistMode -> {
                    if (state.artistShowingAllSongs) null
                    else {
                        val albumIdx = expandedReflowTarget.itemIndex - (activeArtistProfile?.topSongs?.size ?: 0)
                        filteredArtistAlbums.getOrNull(albumIdx)
                    }
                }
                else -> state.exploreTiles.getOrNull(expandedReflowTarget.itemIndex)
                    ?.takeIf { it.preloadedTracks.size != 1 }
            }

            if (expandedTrack != null || expandedPlaylistTile != null) {
                OversizedRotatedSpaceHost(
                    rotWPx = rotWPx,
                    rotHPx = rotHPx,
                    bleedRoundPx = bleedRoundPx,
                    zDp = 0.dp,
                    tiltDegProvider = { tiltDegState.value },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    BravaisExpandedCardQuickActionsOverlay(
                        target = expandedReflowTarget,
                        reflowController = reflowController,
                        panState = activeIcePhysics.renderPanState,
                        seamWidthDpState = animatedWallSeamGapDpState,
                        tiltDegState = tiltDegState,
                        displayMode = displayMode,
                        viewportWPx = viewportWPx,
                        viewportHPx = viewportHPx,
                        safeLeft = safeLeft,
                        safeTop = safeTop,
                        safeRight = safeRight,
                        safeBottom = safeBottom,
                        safeTopDpState = animatedSafeTopDpState,
                        bleedPx = bleedPx,
                        isCollectionMode = isSubWallMode,
                        tileScale = tileScale,
                        isDaylight = wallIsDaylight,
                        expandedTrack = expandedTrack,
                        expandedPlaylistTile = expandedPlaylistTile,
                        isTrackLiked = expandedTrack != null && expandedTrack.id in state.likedTrackIds,
                        onHoverQuickActions = { hovering ->
                            isHoveringQuickActionsState.value = hovering
                        },
                        onAppendTrackToQueue = { track ->
                            SpatialPlayerRepository.appendTracksToQueue(listOf(track), track.title)
                        },
                        onToggleLikeTrack = { track ->
                            SpatialPlayerRepository.toggleLikeTrack(track)
                        },
                        onPlayPlaylistTile = { tile ->
                            rawHoveredTileKeyState.value = null
                            stableHoveredTileKeyState.value = null
                            isHoveringQuickActionsState.value = false
                            reflowController.collapse(android.os.SystemClock.uptimeMillis())
                            onOpenTile(tile)
                            if (tile.preloadedTracks.isNotEmpty()) {
                                SpatialPlayerRepository.playAllFromExpandedTile(morphToStage = false)
                            }
                        },
                        onAppendPlaylistTileToQueue = { tile ->
                            if (tile.preloadedTracks.isNotEmpty()) {
                                SpatialPlayerRepository.appendTracksToQueue(tile.preloadedTracks, tile.title)
                            }
                        },
                    )
                }
            }
        }

        // Off-screen docked vertical quick-nav pills mounted OUTSIDE the tile pointerInput Box so taps never leak through.
        val offscreenSeamTitle = expandedTile?.title ?: if (isArtistMode) activeArtistProfile?.artistName else null
        if (offscreenSeamTitle != null) {
            AnimatedVisibility(
                visible = activeOffscreenSpineSide == OffscreenSpineSide.LEFT,
                enter = fadeIn(animationSpec = composeTween(180)),
                exit = fadeOut(animationSpec = composeTween(140)),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 16.dp, bottom = 36.dp)
                    .zOffset { XrZLayers.WALL_CHROME_BARS.dp.toPx() },
            ) {
                OffscreenSpineQuickNavPill(
                    title = offscreenSeamTitle,
                    pointLeft = true,
                    onClick = recenterCollectionSpine,
                )
            }
            AnimatedVisibility(
                visible = activeOffscreenSpineSide == OffscreenSpineSide.RIGHT,
                enter = fadeIn(animationSpec = composeTween(180)),
                exit = fadeOut(animationSpec = composeTween(140)),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 16.dp, bottom = 36.dp)
                    .zOffset { XrZLayers.WALL_CHROME_BARS.dp.toPx() },
            ) {
                OffscreenSpineQuickNavPill(
                    title = offscreenSeamTitle,
                    pointLeft = false,
                    onClick = recenterCollectionSpine,
                )
            }
        }

        // Empty state: all-grey Bravais tile wall + concise floating status bubble toast (no center card).

        // Pre-mounted GPU RenderThread entrance alpha for top bar & bottom capsule (eliminates
        // first-mount Compose inflation / Liquid Glass shader compilation hitch during cold launch!).
        val topChromeEntranceAlpha by animateFloatAsState(
            targetValue = if (topChromeEntranceVisible) 1f else 0f,
            animationSpec = composeTween(durationMillis = 320),
            label = "topChromeEntranceAlpha",
        )
        val bottomChromeEntranceAlpha by animateFloatAsState(
            targetValue = if (bottomChromeEntranceVisible) 1f else 0f,
            animationSpec = composeTween(durationMillis = 340),
            label = "bottomChromeEntranceAlpha",
        )

        // Home mode floating top bar (pre-mounted at frame 0, pure GPU fade-in; hidden in Collection & Artist Poster views).
        AnimatedVisibility(
            visible = !isSubWallMode,
            enter = fadeIn(animationSpec = composeTween(220)),
            exit = fadeOut(animationSpec = composeTween(140)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = 14.dp)
                .zOffset { XrZLayers.WALL_CHROME_BARS.dp.toPx() }
                .graphicsLayer {
                    alpha = topChromeEntranceAlpha
                    translationY = (1f - topChromeEntranceAlpha) * (-10.dp.toPx())
                },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FloatingBravaisTopBar(
                    visibleSources = filterTopBarVisibleSources(
                        enabledSources = state.enabledSources,
                        qqLoggedIn = state.qqAccount.loggedIn,
                        kugouLoggedIn = state.kugouAccount.loggedIn,
                        neteaseLoggedIn = state.neteaseAccount.loggedIn,
                        subsonicReady = state.subsonicConfig.serverUrl.isNotBlank() && state.subsonicConfig.username.isNotBlank(),
                        bridgeConnected = state.stageState.connected,
                        bodianLoggedIn = state.bodianAccount.loggedIn,
                        ytmReady = state.youtubeMusicAccount.loggedIn || state.ytmGuestEnabled,
                        fnMusicConnected = state.fnMusicConfig.connected,
                        lxMusicReady = state.lxMusicConfig.connected,
                    ),
                    currentSource = state.currentSource,
                    currentCategory = state.exploreCategory,
                    finiteWallEnabled = state.bravaisFiniteWallMode,
                    posterTintEnabled = state.bravaisPosterTintEnabled,
                    fadeEnabled = fadeEnabled,
                    showTooltips = !settingsModalOpen && !state.qrLoginState.visible && !playlistPickerOpen && !effectsPanelOpen,
                    searchQuery = state.searchQuery,
                    showWebLogin = supportsWebLogin,
                    accountLoggedIn = activeAccount.loggedIn,
                    accountNickname = activeAccount.nickname,
                    accountAvatarUrl = activeAccount.avatarUrl,
                    onSelectSource = onSelectSource,
                    onOpenSourceSettings = {
                        queuePopoverOpen = false
                        playlistPickerOpen = false
                        if (effectsPanelOpen) onToggleEffectsPanel()
                        LaunchModeBus.dispatch("settings_tab_0")
                    },
                    onSelectCategory = onSelectCategory,
                    onToggleFiniteWall = {
                        SpatialPlayerRepository.setBravaisFiniteWallMode(!state.bravaisFiniteWallMode)
                    },
                    onTogglePosterTint = { SpatialPlayerRepository.toggleBravaisPosterTint() },
                    onToggleFade = onToggleDisplayMode,
                    onSearchQueryChange = onSearchQueryChange,
                    onSearchSubmit = onSearchSubmit,
                    onOpenSearchPanel = {
                        if (state.searchPanel.open && state.searchQuery.isBlank()) {
                            SpatialPlayerRepository.closeSearchPanel()
                        } else {
                            SpatialPlayerRepository.openSearchPanel(
                                initialQuery = state.searchQuery,
                                preferredSource = state.currentSource,
                                autoSubmit = state.searchQuery.isNotBlank(),
                            )
                        }
                    },
                    searchPanelOpen = state.searchPanel.open,
                    onOpenWebLogin = {
                        queuePopoverOpen = false
                        playlistPickerOpen = false
                        if (effectsPanelOpen) onToggleEffectsPanel()
                        onOpenQrLogin(qrTargetPlatform)
                    },
                    onRefreshExplore = onRefreshExplore,
                    onOpenSettings = {
                        queuePopoverOpen = false
                        playlistPickerOpen = false
                        if (effectsPanelOpen) onToggleEffectsPanel()
                        onOpenSettings()
                    },
                    modifier = Modifier
                        .widthIn(max = 1360.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )
            }
        }

        // Persistent Spatial Search Side Panel: floats beside the poster wall (Right or Left),
        // NEVER auto-dismisses on outside taps, wall pans, track playback, or category switches;
        // closes ONLY when the user explicitly clicks its manual ✕ button.
        val searchDockAlignment = if (state.searchPanel.dockSide == SpatialSearchDockSide.LEFT) {
            Alignment.CenterStart
        } else {
            Alignment.CenterEnd
        }
        val searchAvailableSources = remember(
            state.enabledSources,
            state.currentSource,
            state.qqAccount.loggedIn,
            state.kugouAccount.loggedIn,
            state.neteaseAccount.loggedIn,
            state.subsonicConfig.serverUrl,
            state.subsonicConfig.username,
            state.stageState.connected,
            state.bodianAccount.loggedIn,
            state.youtubeMusicAccount.loggedIn,
            state.ytmGuestEnabled,
            state.fnMusicConfig.connected,
            state.lxMusicConfig.connected,
        ) {
            val visible = filterTopBarVisibleSources(
                enabledSources = state.enabledSources,
                qqLoggedIn = state.qqAccount.loggedIn,
                kugouLoggedIn = state.kugouAccount.loggedIn,
                neteaseLoggedIn = state.neteaseAccount.loggedIn,
                subsonicReady = state.subsonicConfig.serverUrl.isNotBlank() && state.subsonicConfig.username.isNotBlank(),
                bridgeConnected = state.stageState.connected,
                bodianLoggedIn = state.bodianAccount.loggedIn,
                ytmReady = state.youtubeMusicAccount.loggedIn || state.ytmGuestEnabled,
                fnMusicConnected = state.fnMusicConfig.connected,
                lxMusicReady = state.lxMusicConfig.connected,
            )
            (listOf(state.searchPanel.activeSource, state.currentSource) + visible).distinct()
        }
        AnimatedVisibility(
            visible = state.searchPanel.open,
            enter = fadeIn(animationSpec = composeTween(180)),
            exit = fadeOut(animationSpec = composeTween(140)),
            modifier = Modifier
                .align(searchDockAlignment)
                .padding(top = 74.dp, bottom = 92.dp, start = 18.dp, end = 18.dp)
                .zOffset { XrZLayers.WALL_DRAWER.dp.toPx() },
        ) {
            SpatialSearchSidePanel(
                panelState = state.searchPanel,
                availableSources = searchAvailableSources,
                currentTrackId = state.currentTrack?.id,
                isPlaying = state.isPlaying,
                onQueryChange = { SpatialPlayerRepository.updateSearchPanelQuery(it) },
                onSubmit = { SpatialPlayerRepository.submitSearchPanel(loadMore = false) },
                onSelectSource = { SpatialPlayerRepository.selectSearchPanelSource(it) },
                onSelectKind = { SpatialPlayerRepository.selectSearchPanelKind(it) },
                onPlayTrack = { track ->
                    SpatialPlayerRepository.playTrack(track, autoStart = true, morphToStage = false)
                },
                onEnqueueTrack = { track ->
                    SpatialPlayerRepository.appendTracksToQueue(listOf(track), track.title)
                },
                onOpenArtist = { artistName, source ->
                    SpatialPlayerRepository.openArtistHotSongs(artistName = artistName, preferredSource = source)
                },
                onOpenCollection = { tile ->
                    onOpenTile(tile)
                },
                onLoadMore = { SpatialPlayerRepository.submitSearchPanel(loadMore = true) },
                onToggleDockSide = { SpatialPlayerRepository.toggleSearchPanelDockSide() },
                onClose = { SpatialPlayerRepository.closeSearchPanel() },
            )
        }

        // Floating playback queue popover strictly above chrome bars & flat wall
        // (outside-tap dismissal is owned by root BoxWithConstraints.xrOutsideDismissTap).
        AnimatedVisibility(
            visible = queuePopoverOpen,
            enter = fadeIn(animationSpec = composeTween(160)),
            exit = fadeOut(animationSpec = composeTween(120)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 94.dp)
                .zOffset { XrZLayers.WALL_POPOVER.dp.toPx() },
        ) {
            PlaybackQueuePopover(
                queueTracks = state.queueTracks,
                currentTrackId = state.currentTrack?.id,
                playbackOrderMode = state.playbackOrderMode,
                onCycleOrder = onCyclePlaybackOrder,
                onPlayTrack = { track ->
                    onPlayQueueTrack(track)
                    queuePopoverOpen = false
                },
                onRemoveTrack = onRemoveQueueTrack,
                onPlayNextTrack = { SpatialPlayerRepository.insertNextInQueue(it) },
                onClearQueue = { SpatialPlayerRepository.clearQueue() },
                onOpenArtistHotSongs = if (state.currentTrack?.artist?.isNotBlank() == true) {
                    {
                        queuePopoverOpen = false
                        SpatialPlayerRepository.openArtistHotSongs()
                    }
                } else {
                    null
                },
                onAddToCustomPlaylist = {
                    queuePopoverOpen = false
                    playlistPickerOpen = true
                },
                onDismiss = { queuePopoverOpen = false },
            )
        }

        // Custom Cross-Source Playlist Picker Popover elevated above the bottom capsule & tiles.
        AnimatedVisibility(
            visible = playlistPickerOpen,
            enter = fadeIn(animationSpec = composeTween(160)),
            exit = fadeOut(animationSpec = composeTween(120)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 94.dp)
                .zOffset { XrZLayers.WALL_POPOVER.dp.toPx() },
        ) {
            CustomPlaylistPickerPopover(
                customPlaylists = state.customPlaylists,
                currentTrack = state.currentTrack,
                onCreatePlaylist = { name, track ->
                    SpatialPlayerRepository.createCustomPlaylist(name, track)
                },
                onAddTrackToPlaylist = { playlistId, track ->
                    SpatialPlayerRepository.addTrackToCustomPlaylist(playlistId, track)
                },
                onOpenPlaylistTile = { pl ->
                    playlistPickerOpen = false
                    onOpenTile(pl.toPlaylistTile())
                },
                onDeletePlaylist = { playlistId ->
                    SpatialPlayerRepository.deleteCustomPlaylist(playlistId)
                },
                onDismiss = { playlistPickerOpen = false },
            )
        }

        // Independent floating status popup toast hovering strictly ABOVE popovers & bottom capsule.
        AnimatedVisibility(
            visible = hasStatusBanner && bottomChromeEntranceVisible,
            enter = fadeIn(animationSpec = composeTween(150)),
            exit = fadeOut(animationSpec = composeTween(140)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (playlistPickerOpen || queuePopoverOpen) 496.dp else 114.dp)
                .zOffset { XrZLayers.WALL_TOAST.dp.toPx() },
        ) {
            state.statusBanner?.takeIf { it.isNotBlank() }?.let { banner ->
                BravaisStatusToastBanner(banner = banner)
            }
        }

        // Bottom Light Liquid Glass Now-Playing capsule row (pre-mounted at frame 0, pure GPU fade-in).
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
                .zOffset { XrZLayers.WALL_CHROME_BARS.dp.toPx() }
                .graphicsLayer {
                    alpha = bottomChromeEntranceAlpha
                    translationY = (1f - bottomChromeEntranceAlpha) * (10.dp.toPx())
                },
        ) {
            BravaisBottomChromeRow(
                isCollectionMode = isSubWallMode,
                trackTitle = state.currentTrack?.title ?: "Folia Space",
                trackArtist = state.currentTrack?.artist.orEmpty(),
                trackAlbum = state.currentTrack?.album.orEmpty(),
                trackCoverUrl = state.currentTrack?.coverUrl,
                accentHex = state.currentTrack?.paletteHint?.accentHex ?: state.visualConfig.palette.accentHex,
                isPlaying = state.isPlaying,
                isLiked = state.currentTrack != null && state.currentTrack.id in state.likedTrackIds,
                isMuted = state.isMuted,
                appVolume = state.appVolume,
                playbackOrderMode = state.playbackOrderMode,
                queueCount = state.queueTracks.size,
                queueOpen = queuePopoverOpen,
                playlistPickerOpen = playlistPickerOpen,
                effectsPanelOpen = effectsPanelOpen,
                settingsModalOpen = settingsModalOpen,
                qrLoginVisible = state.qrLoginState.visible,
                finiteWallEnabled = state.bravaisFiniteWallMode,
                posterTintEnabled = state.bravaisPosterTintEnabled,
                fadeEnabled = fadeEnabled,
                activeLyricSnippet = activeLyricSnippet,
                telemetryFlow = telemetryFlow,
                onCloseExpandedTile = {
                    if (isArtistMode) {
                        SpatialPlayerRepository.closeArtistProfile()
                    } else {
                        onCloseExpandedTile()
                    }
                },
                onTogglePlayPause = onTogglePlayPause,
                onPrevTrack = onPrevTrack,
                onNextTrack = onNextTrack,
                onToggleLike = { SpatialPlayerRepository.toggleLikeCurrentTrack() },
                onTogglePlaylistPicker = {
                    val next = !playlistPickerOpen
                    if (next) queuePopoverOpen = false
                    playlistPickerOpen = next
                },
                onOpenArtistHotSongs = { SpatialPlayerRepository.openArtistHotSongs() },
                onToggleMute = { SpatialPlayerRepository.toggleMute() },
                onCyclePlaybackOrder = onCyclePlaybackOrder,
                onToggleQueuePopover = {
                    val next = !queuePopoverOpen
                    if (next) playlistPickerOpen = false
                    queuePopoverOpen = next
                },
                onLocatePlaying = locateCurrentPlaying,
                onEnterCompanion = onEnterCompanion,
                onEnterPlayerStage = onEnterPlayerStage,
                onToggleEffectsPanel = {
                    if (!effectsPanelOpen) {
                        queuePopoverOpen = false
                        playlistPickerOpen = false
                        if (settingsModalOpen) LaunchModeBus.dispatch("settings_close")
                    }
                    onToggleEffectsPanel()
                },
                onOpenSettings = {
                    queuePopoverOpen = false
                    playlistPickerOpen = false
                    if (effectsPanelOpen) onToggleEffectsPanel()
                    onOpenSettings()
                },
                onToggleFiniteWall = {
                    SpatialPlayerRepository.setBravaisFiniteWallMode(!state.bravaisFiniteWallMode)
                },
                onTogglePosterTint = { SpatialPlayerRepository.toggleBravaisPosterTint() },
                onToggleDisplayMode = onToggleDisplayMode,
            )
        }
    }
}

/**
 * Separates the unrotated full-window host `Layout` from the oversized rotated child `Box`
 * so the child's own `LayoutNode` dimensions are truly `rotWPx × rotHPx` (`viewport + 880.dp`).
 * This prevents PICO OS 6 `PXR-HWUI` from sizing and rotating a viewport-bounded
 * `SpaceRenderNode` clip box by `-4°`.
 */
@Composable
private fun OversizedRotatedSpaceHost(
    rotWPx: Int,
    rotHPx: Int,
    bleedRoundPx: Int,
    zDp: Dp,
    tiltDegProvider: () -> Float,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(
        modifier = modifier,
        content = {
            Box(
                modifier = Modifier
                    .offset(z = zDp)
                    .rotate3D {
                        Rotation3D(degree = tiltDegProvider(), axis = RotationAxis3D.Z)
                    },
            ) {
                content()
            }
        },
    ) { measurables, constraints ->
        val placeable = measurables.first().measure(Constraints.fixed(rotWPx, rotHPx))
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.place(-bleedRoundPx, -bleedRoundPx)
        }
    }
}

private var hasPlayedInitialAppEntrance = false
private var lastConsumedStageReturnNonce = 0

internal val WALL_HALO_DARK_GREY = Color(0xFF7A7F88)
internal val WALL_HALO_LIGHT_GREY = Color(0xFFD2D6DE)

/**
 * Pure JVM-testable resolver for the poster wall's exterior halo color.
 * Keeps the exterior glow strictly neutral and theme-matched (calm deep grey in dark mode,
 * clean light grey in light mode) so chromatic theme/cover accents never cast yellow or neon fringes.
 */
internal fun resolveWallThemeHaloColor(
    palette: ThemePaletteId,
    useCoverThemeColors: Boolean,
    activeAiTheme: AiDualTheme?,
    coverPalette: CoverFluidPalette?,
    isDaylight: Boolean,
): Color = if (isDaylight) WALL_HALO_LIGHT_GREY else WALL_HALO_DARK_GREY

/**
 * Pure JVM-testable inverse-power exterior-only outer glow falloff for the CLASSIC_RECT + flat
 * window-portal frame (inspired by Thru3D-Media-Player's `passthrough_relight_glow.gdshader`).
 * Strictly `0f` for all interior pixels (`distanceOutsidePx < 0f`).
 */
internal fun computePortalOuterHaloAlpha(
    distanceOutsidePx: Float,
    glowWidthPx: Float,
    maxExtentPx: Float,
    peakAlpha: Float = 0.36f,
): Float {
    if (distanceOutsidePx < 0f || maxExtentPx <= 0f || distanceOutsidePx >= maxExtentPx) return 0f
    val t = (distanceOutsidePx / maxExtentPx).coerceIn(0f, 1f)
    val steepness = (maxExtentPx / glowWidthPx.coerceAtLeast(1f)).coerceAtLeast(1f)
    val envelope = Math.pow((1.0 - t.toDouble()), 2.6).toFloat()
    val fastCore = 1f / (1f + steepness * t)
    return (peakAlpha * envelope * fastCore).coerceIn(0f, 1f)
}

private const val PORTAL_OUTER_HALO_AGSL = """
uniform float4 uRect;
uniform float uGlowWidth;
uniform float uMaxExtent;
uniform float uCornerRadius;
uniform float uStrength;
uniform float uSillStrength;
uniform float uCoreWhiteMix;
uniform float uGlowGain;
uniform float3 uAccent;

half4 main(float2 fragCoord) {
    float2 center = 0.5 * (uRect.xy + uRect.zw);
    float2 halfSize = 0.5 * (uRect.zw - uRect.xy);
    float r = min(uCornerRadius, min(halfSize.x, halfSize.y));
    float2 q = abs(fragCoord - center) - (halfSize - r);
    float d = length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;

    if (d < 0.0 || d >= uMaxExtent) {
        return half4(0.0);
    }

    float t = clamp(d / max(uMaxExtent, 1.0), 0.0, 1.0);
    float3 coreRgb = mix(uAccent, float3(1.0, 1.0, 1.0), clamp(uCoreWhiteMix, 0.0, 0.25));
    float3 haloRgb = mix(coreRgb, uAccent, smoothstep(0.0, 0.34, t));
    float steepness = max(uMaxExtent / max(uGlowWidth, 1.0), 1.0);
    float envelope = pow(1.0 - t, 2.35);
    float fastCore = 1.0 / (1.0 + steepness * t);
    float glowA = uGlowGain * envelope * fastCore * uStrength;

    float sillOuter = (1.0 - smoothstep(0.0, 1.35, d)) * uSillStrength * uStrength;
    float a = clamp(glowA + sillOuter, 0.0, 1.0);
    return half4(half3(haloRgb * a), half(a));
}
"""

// Pure lattice, feathered boundary & typography helpers (unit-tested in BravaisInfiniteLatticeTest).
internal fun posMod(value: Long, modulus: Int): Int {
    if (modulus <= 0) return 0
    val m = modulus.toLong()
    return (((value % m) + m) % m).toInt()
}

internal fun posMod(value: Int, modulus: Int): Int = posMod(value.toLong(), modulus)

internal fun formatCollectionTrackBadge(indexZeroBased: Int, totalCount: Int): String {
    val width = maxOf(2, totalCount.coerceAtLeast(1).toString().length)
    return (indexZeroBased + 1).toString().padStart(width, '0')
}

/**
 * Computes the signed minimum inset (in px) from all 4 corners of a (possibly Z-rotated) tile
 * to the legal display boundaries.
 * - When `horizontalOnly = true` (default for `渐隐` mode), checks ONLY left/right edges so top
 *   and bottom stay dense and cleanly bounded by the outer `0°` `SpaceRenderNode`.
 * - `< 0f`: at least one corner falls outside / is truncated (should be culled).
 * - `0f..featherBandPx`: near left/right edge (smoothly faded semi-transparent).
 * - `>= featherBandPx`: comfortably inside center (fully opaque `1.0f`).
 */
internal data class RotatedScreenBounds(
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float,
)

internal fun computeRotatedTileScreenBounds(
    tileLeft: Float,
    tileTop: Float,
    tileWidth: Float,
    tileHeight: Float,
    pivotX: Float,
    pivotY: Float,
    tiltDeg: Float,
): RotatedScreenBounds {
    val x0 = tileLeft
    val y0 = tileTop
    val x1 = tileLeft + tileWidth
    val y1 = tileTop + tileHeight
    if (abs(tiltDeg) < 0.01f) {
        return RotatedScreenBounds(x0, x1, y0, y1)
    }
    val rad = Math.toRadians(tiltDeg.toDouble())
    val c = cos(rad).toFloat()
    val s = sin(rad).toFloat()
    val dx0 = x0 - pivotX
    val dy0 = y0 - pivotY
    val dx1 = x1 - pivotX
    val dy1 = y1 - pivotY

    val ax = pivotX + dx0 * c - dy0 * s
    val ay = pivotY + dx0 * s + dy0 * c
    val bx = pivotX + dx1 * c - dy0 * s
    val by = pivotY + dx1 * s + dy0 * c
    val cx = pivotX + dx0 * c - dy1 * s
    val cy = pivotY + dx0 * s + dy1 * c
    val dx = pivotX + dx1 * c - dy1 * s
    val dy = pivotY + dx1 * s + dy1 * c

    return RotatedScreenBounds(
        minX = min(min(ax, bx), min(cx, dx)),
        maxX = maxOf(maxOf(ax, bx), maxOf(cx, dx)),
        minY = min(min(ay, by), min(cy, dy)),
        maxY = maxOf(maxOf(ay, by), maxOf(cy, dy)),
    )
}

/**
 * Continuous per-pixel horizontal edge fade alpha in [0f..1f] based purely on distance
 * to the left/right boundaries (vertical position is ignored).
 */
internal fun computeHorizontalEdgeFadeAlpha(
    screenXPx: Float,
    edgeLeftPx: Float,
    edgeRightPx: Float,
    fadeWidthPx: Float,
): Float {
    val dist = min(screenXPx - edgeLeftPx, edgeRightPx - screenXPx)
    if (dist <= 0f) return 0f
    if (fadeWidthPx <= 0f || dist >= fadeWidthPx) return 1f
    val t = (dist / fadeWidthPx).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

internal data class HorizontalFadeSpan(
    val minScreenX: Float,
    val maxScreenX: Float,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val edgeLeftPx: Float,
    val edgeRightPx: Float,
    val fadeWidthPx: Float,
    val needsMask: Boolean,
    val isCompletelyOut: Boolean,
)

/**
 * Maps a (possibly Z-rotated) tile's local coordinate system to the exact screen-horizontal
 * gradient axis g = (cos(tilt), -sin(tilt)) so every pixel (lx, ly) receives its exact
 * screen-space horizontal edge fade alpha without hiding boundary tiles.
 */
internal fun computeTileHorizontalFadeSpan(
    tileLeftPx: Float,
    tileTopPx: Float,
    tileWidthPx: Float,
    tileHeightPx: Float,
    edgeLeftPx: Float,
    edgeRightPx: Float,
    fadeWidthPx: Float,
    pivotXPx: Float,
    pivotYPx: Float,
    tiltDeg: Float,
): HorizontalFadeSpan {
    val rad = Math.toRadians(tiltDeg.toDouble())
    val c = cos(rad).toFloat()
    val s = sin(rad).toFloat()
    val s0 = pivotXPx + (tileLeftPx - pivotXPx) * c - (tileTopPx - pivotYPx) * s

    // screenX(lx, ly) = s0 + lx * c - ly * s across the 4 local corners
    val d00 = 0f
    val d10 = tileWidthPx * c
    val d01 = -tileHeightPx * s
    val d11 = tileWidthPx * c - tileHeightPx * s

    val dMin = min(min(d00, d10), min(d01, d11))
    val dMax = maxOf(maxOf(d00, d10), maxOf(d01, d11))
    val minScreenX = s0 + dMin
    val maxScreenX = s0 + dMax

    val isOut = maxScreenX <= edgeLeftPx || minScreenX >= edgeRightPx
    val isFullyOpaque = minScreenX >= edgeLeftPx + fadeWidthPx && maxScreenX <= edgeRightPx - fadeWidthPx
    val needsMask = !isOut && !isFullyOpaque && (dMax - dMin) > 0.5f

    return HorizontalFadeSpan(
        minScreenX = minScreenX,
        maxScreenX = maxScreenX,
        startX = dMin * c,
        startY = -dMin * s,
        endX = dMax * c,
        endY = -dMax * s,
        edgeLeftPx = edgeLeftPx,
        edgeRightPx = edgeRightPx,
        fadeWidthPx = fadeWidthPx,
        needsMask = needsMask,
        isCompletelyOut = isOut,
    )
}

/**
 * Builds sorted gradient stop positions in `[0f..1f]` including the exact normalized
 * positions of the 4 critical screen-space fade boundaries so wide and narrow adjacent
 * tiles always reach identical alpha at every shared `screenX` coordinate.
 */
internal fun buildHorizontalFadeStopPositions(span: HorizontalFadeSpan): FloatArray {
    val range = (span.maxScreenX - span.minScreenX).coerceAtLeast(1f)
    val raw = mutableListOf(0f, 0.125f, 0.25f, 0.375f, 0.5f, 0.625f, 0.75f, 0.875f, 1f)
    val criticalXs = if (span.fadeWidthPx <= 0.5f) {
        // Hard-edge CLASSIC_RECT cut: tight 1px step pair right at left/right wall boundaries
        // so tilted & Z-lifted leaves clip crisply to the exact wall edge without premature pop-out.
        floatArrayOf(
            span.edgeLeftPx - 0.5f,
            span.edgeLeftPx + 0.5f,
            span.edgeRightPx - 0.5f,
            span.edgeRightPx + 0.5f,
        )
    } else {
        floatArrayOf(
            span.edgeLeftPx,
            span.edgeLeftPx + span.fadeWidthPx * 0.25f,
            span.edgeLeftPx + span.fadeWidthPx * 0.50f,
            span.edgeLeftPx + span.fadeWidthPx * 0.75f,
            span.edgeLeftPx + span.fadeWidthPx,
            span.edgeRightPx - span.fadeWidthPx,
            span.edgeRightPx - span.fadeWidthPx * 0.75f,
            span.edgeRightPx - span.fadeWidthPx * 0.50f,
            span.edgeRightPx - span.fadeWidthPx * 0.25f,
            span.edgeRightPx,
        )
    }
    for (cx in criticalXs) {
        val u = (cx - span.minScreenX) / range
        if (u > 0.0005f && u < 0.9995f) {
            raw.add(u)
        }
    }
    raw.sort()
    val dedup = mutableListOf<Float>()
    for (u in raw) {
        if (dedup.isEmpty() || u - dedup.last() > 0.0002f) {
            dedup.add(u)
        }
    }
    return dedup.toFloatArray()
}

internal const val WALL_PERSPECTIVE_EYE_DISTANCE_DP = 1280f

/**
 * Compensates 3D perspective expansion for XR-lifted leaves (`z > WALL_BASE`) so their per-pixel
 * horizontal wall-edge cut / feather band projects visually flush with normal wall posters behind them.
 */
internal fun computePerspectiveAlignedEdgeX(
    borderScreenXPx: Float,
    pivotXPx: Float,
    leafTotalZDp: Float,
    wallRefZDp: Float = XrZLayers.WALL_BASE,
    eyeDistanceDp: Float = WALL_PERSPECTIVE_EYE_DISTANCE_DP,
): Float {
    val dz = leafTotalZDp - wallRefZDp
    if (abs(dz) < 0.05f || eyeDistanceDp <= leafTotalZDp + 10f) return borderScreenXPx
    val ratio = ((eyeDistanceDp - leafTotalZDp) / (eyeDistanceDp - wallRefZDp)).coerceIn(0.85f, 1.05f)
    return pivotXPx + (borderScreenXPx - pivotXPx) * ratio
}

internal fun interface SeamLeafFadeSpanResolver {
    fun resolve(
        leafOffsetInSeamPx: IntOffset,
        leafSizePx: IntSize,
        leafTotalZDp: Float,
    ): CombinedTileFadeSpan
}

private class SeamLeafGeometryRef {
    var offsetPx: IntOffset = IntOffset.Zero
    var sizePx: IntSize = IntSize(1, 1)
}

/**
 * Reusable true-3D stereo floating leaf container for Collection Spine & Artist Poster elements
 * (titles, Top-3 bold keywords, and discrete bordered/pill buttons).
 *
 * - Sits OUTSIDE any parent `CompositingStrategy.Offscreen` layer so `zOffset` delivers real XR
 *   binocular parallax on PICO OS 6.
 * - Applies per-leaf perspective-aligned `optimizedEdgeFadeMask` ONLY when this specific leaf enters
 *   the wall's left/right boundary (zero FBO overhead in interior; smooth 240dp feather in borderless
 *   mode and razor-sharp 1px cut in classic rect mode, flush with normal posters!).
 * - Keeps optional [groundShadow] resting down on the seam plane (`z = 0.dp`) while [content]
 *   (including its native `.clickable` & `.spatialHoverEffect`) floats forward at `+liftDp`!
 */
@Composable
internal fun SeamStereoFloatingBox(
    seamRootCoordsProvider: () -> androidx.compose.ui.layout.LayoutCoordinates?,
    leafFadeResolver: SeamLeafFadeSpanResolver?,
    liftDpProvider: () -> Float,
    baseZDp: Float = XrZLayers.WALL_COLLECTION_SPINE,
    expandFadeRectPx: Float = 0f,
    modifier: Modifier = Modifier,
    groundShadow: (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val geomRef = remember { SeamLeafGeometryRef() }
    val groundSpanProvider: (() -> CombinedTileFadeSpan)? = remember(leafFadeResolver, baseZDp) {
        if (leafFadeResolver == null) {
            null
        } else {
            { leafFadeResolver.resolve(geomRef.offsetPx, geomRef.sizePx, baseZDp) }
        }
    }
    val liftedSpanProvider: (() -> CombinedTileFadeSpan)? = remember(leafFadeResolver, baseZDp, liftDpProvider) {
        if (leafFadeResolver == null) {
            null
        } else {
            { leafFadeResolver.resolve(geomRef.offsetPx, geomRef.sizePx, baseZDp + liftDpProvider()) }
        }
    }
    Box(
        modifier = modifier.onGloballyPositioned { coords ->
            val root = seamRootCoordsProvider()
            if (root != null && root.isAttached && coords.isAttached) {
                val pos = root.localPositionOf(coords, Offset.Zero)
                geomRef.offsetPx = IntOffset(pos.x.roundToInt(), pos.y.roundToInt())
                geomRef.sizePx = IntSize(
                    width = coords.size.width.coerceAtLeast(1),
                    height = coords.size.height.coerceAtLeast(1),
                )
            }
        },
    ) {
        if (groundShadow != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .optimizedEdgeFadeMask(groundSpanProvider, expandRectPx = expandFadeRectPx),
                content = groundShadow,
            )
        }
        Box(
            modifier = Modifier
                .zOffset { liftDpProvider().dp.toPx() }
                .optimizedEdgeFadeMask(liftedSpanProvider, expandRectPx = expandFadeRectPx),
            content = content,
        )
    }
}

internal fun computeVerticalEdgeFadeAlpha(
    screenYPx: Float,
    edgeTopPx: Float,
    edgeBottomPx: Float,
    fadeHeightPx: Float,
): Float {
    val dist = min(screenYPx - edgeTopPx, edgeBottomPx - screenYPx)
    if (dist <= 0f) return 0f
    if (fadeHeightPx <= 0f || dist >= fadeHeightPx) return 1f
    val t = (dist / fadeHeightPx).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

internal data class VerticalFadeSpan(
    val minScreenY: Float,
    val maxScreenY: Float,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val edgeTopPx: Float,
    val edgeBottomPx: Float,
    val fadeHeightPx: Float,
    val needsMask: Boolean,
    val isCompletelyOut: Boolean,
)

internal fun computeTileVerticalFadeSpan(
    tileLeftPx: Float,
    tileTopPx: Float,
    tileWidthPx: Float,
    tileHeightPx: Float,
    edgeTopPx: Float,
    edgeBottomPx: Float,
    fadeHeightPx: Float,
    pivotXPx: Float,
    pivotYPx: Float,
    tiltDeg: Float,
): VerticalFadeSpan {
    val rad = Math.toRadians(tiltDeg.toDouble())
    val c = cos(rad).toFloat()
    val s = sin(rad).toFloat()
    val sY0 = pivotYPx + (tileLeftPx - pivotXPx) * s + (tileTopPx - pivotYPx) * c

    // screenY(lx, ly) = sY0 + lx * s + ly * c across the 4 local corners
    val d00 = 0f
    val d10 = tileWidthPx * s
    val d01 = tileHeightPx * c
    val d11 = tileWidthPx * s + tileHeightPx * c

    val dMin = min(min(d00, d10), min(d01, d11))
    val dMax = maxOf(maxOf(d00, d10), maxOf(d01, d11))
    val minScreenY = sY0 + dMin
    val maxScreenY = sY0 + dMax

    val isOut = maxScreenY <= edgeTopPx || minScreenY >= edgeBottomPx
    val isFullyOpaque = minScreenY >= edgeTopPx + fadeHeightPx && maxScreenY <= edgeBottomPx - fadeHeightPx
    val needsMask = !isOut && !isFullyOpaque && (dMax - dMin) > 0.5f

    return VerticalFadeSpan(
        minScreenY = minScreenY,
        maxScreenY = maxScreenY,
        startX = dMin * s,
        startY = dMin * c,
        endX = dMax * s,
        endY = dMax * c,
        edgeTopPx = edgeTopPx,
        edgeBottomPx = edgeBottomPx,
        fadeHeightPx = fadeHeightPx,
        needsMask = needsMask,
        isCompletelyOut = isOut,
    )
}

internal fun buildVerticalFadeStopPositions(span: VerticalFadeSpan): FloatArray {
    val range = (span.maxScreenY - span.minScreenY).coerceAtLeast(1f)
    val raw = mutableListOf(0f, 0.25f, 0.5f, 0.75f, 1f)
    val criticalYs = floatArrayOf(
        span.edgeTopPx,
        span.edgeTopPx + span.fadeHeightPx * 0.25f,
        span.edgeTopPx + span.fadeHeightPx * 0.50f,
        span.edgeTopPx + span.fadeHeightPx * 0.75f,
        span.edgeTopPx + span.fadeHeightPx,
        span.edgeBottomPx - span.fadeHeightPx,
        span.edgeBottomPx - span.fadeHeightPx * 0.75f,
        span.edgeBottomPx - span.fadeHeightPx * 0.50f,
        span.edgeBottomPx - span.fadeHeightPx * 0.25f,
        span.edgeBottomPx,
    )
    for (cy in criticalYs) {
        val u = (cy - span.minScreenY) / range
        if (u > 0.001f && u < 0.999f) {
            raw.add(u)
        }
    }
    raw.sort()
    val dedup = mutableListOf<Float>()
    for (u in raw) {
        if (dedup.isEmpty() || u - dedup.last() > 0.0005f) {
            dedup.add(u)
        }
    }
    return dedup.toFloatArray()
}

internal data class CombinedTileFadeSpan(
    val h: HorizontalFadeSpan,
    val v: VerticalFadeSpan,
) {
    val needsAnyMask: Boolean get() = h.needsMask || v.needsMask
    val isCompletelyOut: Boolean get() = h.isCompletelyOut || v.isCompletelyOut
}

private class EdgeFadeBrushCache {
    var lastMinX: Int = Int.MIN_VALUE
    var lastMaxX: Int = Int.MIN_VALUE
    var lastEdgeLeftX: Int = Int.MIN_VALUE
    var lastEdgeRightX: Int = Int.MIN_VALUE
    var cachedHBrush: Brush? = null
    var lastMinY: Int = Int.MIN_VALUE
    var lastMaxY: Int = Int.MIN_VALUE
    var lastEdgeTopY: Int = Int.MIN_VALUE
    var lastEdgeBottomY: Int = Int.MIN_VALUE
    var cachedVBrush: Brush? = null
}

internal data class EdgeFadeRenderDecision(
    val useOffscreenDstIn: Boolean,
    val layerAlpha: Float,
)

internal fun resolveEdgeFadeMode(
    needsMask: Boolean,
    isCompletelyOut: Boolean,
): EdgeFadeRenderDecision = when {
    isCompletelyOut -> EdgeFadeRenderDecision(useOffscreenDstIn = false, layerAlpha = 0f)
    !needsMask -> EdgeFadeRenderDecision(useOffscreenDstIn = false, layerAlpha = 1f)
    else -> EdgeFadeRenderDecision(useOffscreenDstIn = true, layerAlpha = 1f)
}

/**
 * Always-consistent leaf-level horizontal + narrow vertical per-pixel `DstIn` edge fade
 * controlled uniformly by `渐隐`:
 * - Zero `graphicsLayer` overhead on interior tiles (`spanProvider == null`).
 * - Exact pixel-aligned `DstIn` gradient stays active during drag, fling, AND rest —
 *   no whole-tile alpha fallback and zero delay after releasing the pointer.
 */
@Composable
internal fun Modifier.optimizedEdgeFadeMask(
    spanProvider: (() -> CombinedTileFadeSpan)?,
    expandRectPx: Float = 0f,
): Modifier {
    if (spanProvider == null) return this
    val cache = remember(spanProvider) { EdgeFadeBrushCache() }
    return this
        .graphicsLayer {
            val span = spanProvider()
            val decision = resolveEdgeFadeMode(
                needsMask = span.needsAnyMask,
                isCompletelyOut = span.isCompletelyOut,
            )
            compositingStrategy = if (decision.useOffscreenDstIn) {
                CompositingStrategy.Offscreen
            } else {
                CompositingStrategy.Auto
            }
            alpha = decision.layerAlpha
        }
        .drawWithContent {
            drawContent()
            val span = spanProvider()
            if (span.isCompletelyOut) return@drawWithContent
            val rectTopLeft = Offset(-expandRectPx, -expandRectPx)
            val rectSize = Size(
                width = size.width + expandRectPx * 2f,
                height = size.height + expandRectPx * 2f,
            )
            if (span.h.needsMask) {
                val h = span.h
                val minKey = h.minScreenX.roundToInt()
                val maxKey = h.maxScreenX.roundToInt()
                val edgeLeftKey = h.edgeLeftPx.roundToInt()
                val edgeRightKey = h.edgeRightPx.roundToInt()
                val hBrush = if (
                    cache.cachedHBrush != null &&
                    cache.lastMinX == minKey &&
                    cache.lastMaxX == maxKey &&
                    cache.lastEdgeLeftX == edgeLeftKey &&
                    cache.lastEdgeRightX == edgeRightKey
                ) {
                    cache.cachedHBrush!!
                } else {
                    val range = (h.maxScreenX - h.minScreenX).coerceAtLeast(1f)
                    val sampleUs = buildHorizontalFadeStopPositions(h)
                    val stops = Array(sampleUs.size) { i ->
                        val u = sampleUs[i]
                        val sx = h.minScreenX + u * range
                        val a = computeHorizontalEdgeFadeAlpha(
                            screenXPx = sx,
                            edgeLeftPx = h.edgeLeftPx,
                            edgeRightPx = h.edgeRightPx,
                            fadeWidthPx = h.fadeWidthPx,
                        )
                        u to Color.Black.copy(alpha = a)
                    }
                    Brush.linearGradient(
                        colorStops = stops,
                        start = Offset(h.startX, h.startY),
                        end = Offset(h.endX, h.endY),
                    ).also {
                        cache.lastMinX = minKey
                        cache.lastMaxX = maxKey
                        cache.lastEdgeLeftX = edgeLeftKey
                        cache.lastEdgeRightX = edgeRightKey
                        cache.cachedHBrush = it
                    }
                }
                drawRect(
                    brush = hBrush,
                    topLeft = rectTopLeft,
                    size = rectSize,
                    blendMode = BlendMode.DstIn,
                )
            }
            if (span.v.needsMask) {
                val v = span.v
                val minKey = v.minScreenY.roundToInt()
                val maxKey = v.maxScreenY.roundToInt()
                val edgeTopKey = v.edgeTopPx.roundToInt()
                val edgeBottomKey = v.edgeBottomPx.roundToInt()
                val vBrush = if (
                    cache.cachedVBrush != null &&
                    cache.lastMinY == minKey &&
                    cache.lastMaxY == maxKey &&
                    cache.lastEdgeTopY == edgeTopKey &&
                    cache.lastEdgeBottomY == edgeBottomKey
                ) {
                    cache.cachedVBrush!!
                } else {
                    val range = (v.maxScreenY - v.minScreenY).coerceAtLeast(1f)
                    val sampleUs = buildVerticalFadeStopPositions(v)
                    val stops = Array(sampleUs.size) { i ->
                        val u = sampleUs[i]
                        val sy = v.minScreenY + u * range
                        val a = computeVerticalEdgeFadeAlpha(
                            screenYPx = sy,
                            edgeTopPx = v.edgeTopPx,
                            edgeBottomPx = v.edgeBottomPx,
                            fadeHeightPx = v.fadeHeightPx,
                        )
                        u to Color.Black.copy(alpha = a)
                    }
                    Brush.linearGradient(
                        colorStops = stops,
                        start = Offset(v.startX, v.startY),
                        end = Offset(v.endX, v.endY),
                    ).also {
                        cache.lastMinY = minKey
                        cache.lastMaxY = maxKey
                        cache.lastEdgeTopY = edgeTopKey
                        cache.lastEdgeBottomY = edgeBottomKey
                        cache.cachedVBrush = it
                    }
                }
                drawRect(
                    brush = vBrush,
                    topLeft = rectTopLeft,
                    size = rectSize,
                    blendMode = BlendMode.DstIn,
                )
            }
        }
}

private data class HoveredBravaisTileKey(
    val col: Int,
    val row: Int,
    val slotIndex: Int,
    val itemIndex: Int,
)
