package com.example.foliaspatial.p7f3a9c12.ui.spatial

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween as composeTween
import kotlinx.coroutines.delay
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import android.graphics.RuntimeShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.input.pointer.util.VelocityTracker
import kotlin.math.hypot
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foliaspatial.p7f3a9c12.R
import com.example.foliaspatial.p7f3a9c12.model.BravaisDisplayMode
import com.example.foliaspatial.p7f3a9c12.model.CustomUserPlaylist
import com.example.foliaspatial.p7f3a9c12.model.ExploreCategory
import com.example.foliaspatial.p7f3a9c12.model.MusicSourceType
import com.example.foliaspatial.p7f3a9c12.model.PlaybackOrderMode
import com.example.foliaspatial.p7f3a9c12.model.PlaybackTelemetry
import com.example.foliaspatial.p7f3a9c12.model.PlayerUiState
import com.example.foliaspatial.p7f3a9c12.model.PlaylistTile
import com.example.foliaspatial.p7f3a9c12.model.QrLoginPlatform
import com.example.foliaspatial.p7f3a9c12.model.SpatialVisualConfig
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.platform.LaunchModeBus
import com.example.foliaspatial.p7f3a9c12.player.SpatialPlayerRepository
import com.example.foliaspatial.p7f3a9c12.ui.components.DiagonalExpandCollapseGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.DirectionalChevronGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.FloatingLyricsGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.FolderPlusGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.HeartGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.InwardCrosshairGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.OutlinePlayGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.PlayPauseGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.PlaybackOrderGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.QueueListGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SearchMagnifierGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SettingsGearGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SimpleChevronLeftGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SkipGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SpatialEdgeFadeGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SpatialPosterFocusTintGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.StyleListMenuGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.ThemeSunMoonGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.VolumeSpeakerGlyph
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.effect3d.rotate3D
import com.pico.spatial.ui.foundation.geometry.Rotation3D
import com.pico.spatial.ui.foundation.geometry.RotationAxis3D
import com.pico.spatial.ui.foundation.hover.SpatialHoverEffectGroup
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.foundation.hover.spatialHoverEffectGroup
import com.pico.spatial.ui.foundation.hover.spring
import com.pico.spatial.ui.foundation.hover.tween
import com.pico.spatial.ui.foundation.layout.offset
import com.pico.spatial.ui.foundation.layout.zOffset
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// Authentic Desktop Folia editorial tokens & cached shapes.
private val TextMuted = Color(0xFFA1A1AA)
private val EditorialInk = Color(0xFFF7F4EE)
private val EditorialMuted = Color(0xFFC8C5BF)
private val WarmGold = Color(0xFFF5B841)
private val IceCyan = Color(0xFF70D6FF)
private val SkeletonPosterBg = Color(0xFF16161C)

private val TopBarShape = CircleShape
private val ChipShape = RoundedCornerShape(8.dp)
private val ThumbShape = RoundedCornerShape(12.dp)
private val QueuePopoverShape = RoundedCornerShape(18.dp)

// Desktop Folia infinite 12x8 square-cell Bravais lattice metrics.
// Outer slots touch seamlessly (0.dp outer gap); each tile keeps a transparent 4.dp inner margin
// pre-reserved for hover cover expansion + fine white inner-glow rim with zero clipping!
private const val BLOCK_COLS = 12
private const val BLOCK_ROWS = 8
private val CellWidth: Dp = 50.4.dp
private val CellHeight: Dp = 50.4.dp
private val MosaicGap: Dp = 5.4.dp
private val TileHoverMargin: Dp = MosaicGap / 2 // 2.7.dp per side = 5.4.dp resting seam at 0.dp outer gap
private val CellPitch: Dp = CellWidth + MosaicGap // 55.8.dp
private val BlockPitchW: Dp = CellPitch * BLOCK_COLS // 669.6.dp
private val BlockPitchH: Dp = CellPitch * BLOCK_ROWS // 446.4.dp
internal val CollectionSeamFullWidth: Dp = 216.dp
internal val CollectionSeamCollapsedWidth: Dp = 52.dp
private val LatticeOverscanX: Dp = 68.dp
private val LatticeOverscanY: Dp = 62.dp
private val CullStep: Dp = 55.8.dp // 1x CellPitch — compact mounted pool (~35-38 tiles)
private val HorizontalFadeWidthDp: Dp = 192.dp // Per-pixel horizontal edge fade band on left/right
private val HorizontalFadeEdgeInsetDp: Dp = 14.dp // Pixels reach alpha=0 slightly inside viewport edge
private val VerticalFadeWidthDp: Dp = 42.dp // Narrow vertical edge transition band on top/bottom
private val VerticalFadeEdgeInsetDp: Dp = 2.dp // Pixels reach alpha=0 cleanly at safeTop / safeBottom
private val RotateBleed: Dp = 440.dp // Oversizes rotated SpaceRenderNode far beyond viewport so -4 deg edges never clip tiles
private const val MAX_RADIAL_DOME_Z_DP = 68f // Option A radial convex center protrusion peak (strictly below 94.dp bars)
private const val HOME_TILT_DEG = 0f
private const val COLLECTION_TILT_DEG = -4f

private data class BlockSlot(val x: Int, val y: Int, val cols: Int, val rows: Int)

private data class BravaisDisplayItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val coverUrl: String?,
    val accentColorHex: Long,
    val badgeText: String,
    val isPinned: Boolean,
    val isCurrentTrack: Boolean,
    val onClick: () -> Unit,
)

private class CachedSlotStyle(
    val slotCols: Int,
    val slotRows: Int,
    val outerW: Dp,
    val outerH: Dp,
    val innerW: Dp,
    val innerH: Dp,
    val expandedW: Dp,
    val expandedH: Dp,
    val baseTierZDp: Float,
    val isHero: Boolean,
    val isMedium: Boolean,
    val showSubtitle: Boolean,
    val textPadding: Dp,
    val titleSize: TextUnit,
    val titleLineHeight: TextUnit,
    val titleWeight: FontWeight,
    val subtitleSize: TextUnit,
    val subtitleLineHeight: TextUnit,
    val coverHoverMod: Modifier,
    val glowRimHoverMod: Modifier,
)

// Verbatim port of Desktop folia-major src/components/wall/blockTemplates.ts (all 4 exact 12x8 coverings).
private val BravaisTemplates: List<List<BlockSlot>> = listOf(
    listOf(
        BlockSlot(x = 0, y = 0, cols = 3, rows = 2),
        BlockSlot(x = 3, y = 0, cols = 6, rows = 4),
        BlockSlot(x = 9, y = 0, cols = 3, rows = 2),
        BlockSlot(x = 0, y = 2, cols = 3, rows = 2),
        BlockSlot(x = 9, y = 2, cols = 3, rows = 4),
        BlockSlot(x = 0, y = 4, cols = 4, rows = 4),
        BlockSlot(x = 4, y = 4, cols = 2, rows = 2),
        BlockSlot(x = 6, y = 4, cols = 3, rows = 2),
        BlockSlot(x = 4, y = 6, cols = 2, rows = 2),
        BlockSlot(x = 6, y = 6, cols = 2, rows = 2),
        BlockSlot(x = 8, y = 6, cols = 2, rows = 2),
        BlockSlot(x = 10, y = 6, cols = 2, rows = 2),
    ),
    listOf(
        BlockSlot(x = 0, y = 0, cols = 2, rows = 3),
        BlockSlot(x = 2, y = 0, cols = 2, rows = 3),
        BlockSlot(x = 4, y = 0, cols = 2, rows = 3),
        BlockSlot(x = 6, y = 0, cols = 6, rows = 4),
        BlockSlot(x = 0, y = 3, cols = 6, rows = 2),
        BlockSlot(x = 6, y = 4, cols = 2, rows = 4),
        BlockSlot(x = 8, y = 4, cols = 2, rows = 4),
        BlockSlot(x = 10, y = 4, cols = 2, rows = 2),
        BlockSlot(x = 0, y = 5, cols = 2, rows = 3),
        BlockSlot(x = 2, y = 5, cols = 2, rows = 3),
        BlockSlot(x = 4, y = 5, cols = 2, rows = 3),
        BlockSlot(x = 10, y = 6, cols = 2, rows = 2),
    ),
    listOf(
        BlockSlot(x = 0, y = 0, cols = 6, rows = 4),
        BlockSlot(x = 6, y = 0, cols = 6, rows = 3),
        BlockSlot(x = 6, y = 3, cols = 4, rows = 3),
        BlockSlot(x = 10, y = 3, cols = 2, rows = 2),
        BlockSlot(x = 0, y = 4, cols = 4, rows = 2),
        BlockSlot(x = 4, y = 4, cols = 2, rows = 2),
        BlockSlot(x = 10, y = 5, cols = 2, rows = 3),
        BlockSlot(x = 0, y = 6, cols = 2, rows = 2),
        BlockSlot(x = 2, y = 6, cols = 2, rows = 2),
        BlockSlot(x = 4, y = 6, cols = 2, rows = 2),
        BlockSlot(x = 6, y = 6, cols = 2, rows = 2),
        BlockSlot(x = 8, y = 6, cols = 2, rows = 2),
    ),
    listOf(
        BlockSlot(x = 0, y = 0, cols = 2, rows = 2),
        BlockSlot(x = 2, y = 0, cols = 2, rows = 2),
        BlockSlot(x = 4, y = 0, cols = 4, rows = 3),
        BlockSlot(x = 8, y = 0, cols = 2, rows = 4),
        BlockSlot(x = 10, y = 0, cols = 2, rows = 4),
        BlockSlot(x = 0, y = 2, cols = 2, rows = 3),
        BlockSlot(x = 2, y = 2, cols = 2, rows = 2),
        BlockSlot(x = 4, y = 3, cols = 4, rows = 3),
        BlockSlot(x = 2, y = 4, cols = 2, rows = 2),
        BlockSlot(x = 8, y = 4, cols = 4, rows = 4),
        BlockSlot(x = 0, y = 5, cols = 2, rows = 3),
        BlockSlot(x = 2, y = 6, cols = 6, rows = 2),
    ),
)

// Pre-cached per-(cols, rows) SpatialHoverEffect & staggered multi-tier stereo Z depths.
// Zero outer spacing between slots; cover & white inner-glow rim expand into the pre-reserved
// transparent 4.dp margin while editorial typography remains crisp and un-magnified!
private val SlotStyleCache: Map<Int, CachedSlotStyle> = buildMap {
    BRAVAIS_SUPPORTED_TILE_SHAPES.forEach { (cols, rows) ->
        val key = (cols shl 8) or rows
        val outerW = CellPitch * cols
        val outerH = CellPitch * rows
        val innerW = outerW - TileHoverMargin * 2
        val innerH = outerH - TileHoverMargin * 2
        val isHero = (cols >= 4 && rows >= 3) || isExpanded6x6Shape(cols, rows)
        val isMedium = !isHero && (cols >= 3 || rows >= 3 || isTallStrip2x6Shape(cols, rows))

        // Fold resting multi-tier stereo relief directly into the outer node's depthZMod
        // so we eliminate redundant nested SpaceRenderNodes/AHardwareBuffers per tile.
        val baseTierZDp = when {
            isHero -> 12f
            isMedium -> 8f
            else -> 4f
        }

        // Upstream `bravais.css:44-48`: expand each side by a full `MosaicGap` so hovered tiles completely fill the gap.
        val hoverScaleX = computePreReservedHoverScale(innerW.value, marginPerSideDp = MosaicGap.value, guardDp = 0f)
        val hoverScaleY = computePreReservedHoverScale(innerH.value, marginPerSideDp = MosaicGap.value, guardDp = 0f)
        val expandedW = innerW * hoverScaleX
        val expandedH = innerH * hoverScaleY

        put(
            key,
            CachedSlotStyle(
                slotCols = cols,
                slotRows = rows,
                outerW = outerW,
                outerH = outerH,
                innerW = innerW,
                innerH = innerH,
                expandedW = expandedW,
                expandedH = expandedH,
                baseTierZDp = baseTierZDp,
                isHero = isHero,
                isMedium = isMedium,
                showSubtitle = isHero || isMedium,
                textPadding = when {
                    isHero -> 11.25.dp
                    isMedium -> 9.dp
                    else -> 7.65.dp
                },
                titleSize = when {
                    isHero -> 14.4.sp
                    isMedium -> 10.35.sp
                    else -> 9.sp
                },
                titleLineHeight = when {
                    isHero -> 16.2.sp
                    isMedium -> 12.15.sp
                    else -> 10.8.sp
                },
                titleWeight = if (isHero) FontWeight.Bold else FontWeight.SemiBold,
                subtitleSize = if (isHero) 8.55.sp else 8.1.sp,
                subtitleLineHeight = if (isHero) 10.35.sp else 9.9.sp,
                coverHoverMod = Modifier
                    .size(width = innerW, height = innerH)
                    .spatialHoverEffect { ctx ->
                        animation(spring(dampingRatio = 0.82f, stiffness = 500f, delayMillis = 0)) {
                            scale(
                                if (ctx.isActive) hoverScaleX else 1.0f,
                                if (ctx.isActive) hoverScaleY else 1.0f,
                                origin = TransformOrigin.Center,
                            )
                        }
                    },
                // Coplanar full-tile glow rim inside the same spatialHoverEffectGroup (no .offset(z) so
                // it never intercepts 3D raycast with a null hoverEffectGroup!). Delayed 85ms so the
                // cover finishes expanding first, then the rim lights up cleanly and stays lit.
                glowRimHoverMod = Modifier
                    .size(width = expandedW, height = expandedH)
                    .spatialHoverEffect { ctx ->
                        animation(
                            tween(
                                durationMillis = if (ctx.isActive) 150 else 110,
                                delayMillis = if (ctx.isActive) 85 else 0,
                            ),
                        ) {
                            alpha(if (ctx.isActive) 1.0f else 0.0f)
                        }
                    },
            ),
        )
    }
}

private fun ExploreCategory.shortTabLabel(): String = when (this) {
    ExploreCategory.RECOMMEND -> "推荐"
    ExploreCategory.TOPLIST -> "榜单"
    ExploreCategory.DAILY_30 -> "每日"
    ExploreCategory.LIKED -> "喜欢"
    ExploreCategory.PINNED -> "已钉"
    ExploreCategory.RECENT -> "最近"
    ExploreCategory.MY_PLAYLISTS -> "我的"
    ExploreCategory.PERSONAL_FM -> "漫游"
}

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
    onPinTile: (PlaylistTile?) -> Unit,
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
    stageReturnNonce: Int = 0,
    onPlayCollectionTrack: (TrackItem) -> Unit = onPlayTrack,
    onShufflePlayExpanded: () -> Unit = onPlayAllExpanded,
    homePanState: MutableState<Offset> = remember { mutableStateOf(Offset.Zero) },
    telemetryFlow: StateFlow<PlaybackTelemetry> = SpatialPlayerRepository.telemetry,
) {
    val expandedTile = state.expandedTile
    val isCollectionMode = expandedTile != null
    val displayMode = state.bravaisDisplayMode
    val fadeEnabled = displayMode == BravaisDisplayMode.FEATHERED_BORDERLESS

    val chrome = LocalFoliaChromePalette.current
    val wallIsDaylight = !chrome.isDark
    val wallBackdropPalette = rememberCoverFluidPalette(
        coverUrl = state.currentTrack?.coverUrl ?: expandedTile?.coverUrl,
        fallback = state.visualConfig.palette,
        isDaylight = wallIsDaylight,
    )
    val targetWallBackdropColor = if (!wallIsDaylight) {
        lerp(Color(0xFF040508), wallBackdropPalette.deepBase, 0.34f)
    } else if (isCollectionMode) {
        // Deeper cool slate-porcelain behind the -4° frosted Xuan-paper spine so it floats unmistakably
        lerp(Color(0xFFB4BFCE), wallBackdropPalette.secondary, 0.16f)
    } else {
        lerp(Color(0xFFC8D0DC), wallBackdropPalette.secondary, 0.14f)
    }
    val wallBackdropColor by animateColorAsState(
        targetValue = targetWallBackdropColor,
        animationSpec = composeTween(durationMillis = 280),
        label = "wallBackdropColor",
    )

    val targetGravityColor = Color(
        expandedTile?.accentColorHex
            ?: state.pinnedTiles.firstOrNull()?.accentColorHex
            ?: state.currentTrack?.paletteHint?.accentHex
            ?: state.visualConfig.palette.accentHex,
    )
    val gravityColorState = animateColorAsState(
        targetValue = targetGravityColor,
        animationSpec = composeTween(durationMillis = 650),
        label = "coverColorGravity",
    )

    val isPendingStageReturnOnMount = stageReturnNonce > lastConsumedStageReturnNonce
    // Process-once 90 Hz radial dark-to-light 3D ripple entrance when entering Folia Space,
    // followed by staggered top/bottom Liquid Glass chrome reveal once the wave reaches the outer ring.
    val entranceProgressState = remember {
        mutableFloatStateOf(if (hasPlayedInitialAppEntrance || isPendingStageReturnOnMount) 1f else 0f)
    }
    var topChromeEntranceVisible by remember { mutableStateOf(hasPlayedInitialAppEntrance || isPendingStageReturnOnMount) }
    var bottomChromeEntranceVisible by remember { mutableStateOf(hasPlayedInitialAppEntrance || isPendingStageReturnOnMount) }
    var entranceRunId by remember { mutableIntStateOf(if (hasPlayedInitialAppEntrance || isPendingStageReturnOnMount) 0 else 1) }
    var entranceFrozen by remember { mutableStateOf(false) }

    // Unified transition & Collection spine retention state (prevents 1-frame blink or tile overlap).
    var exitingSeamTile by remember { mutableStateOf<PlaylistTile?>(null) }
    var exitingSeamTrackCount by remember { mutableIntStateOf(0) }
    var exitingSeamCollapsed by remember { mutableStateOf(false) }
    var holdExitSeamGapOpen by remember { mutableStateOf(false) }
    val prevSourceRef = remember { arrayOf(state.currentSource) }
    val prevCategoryRef = remember { arrayOf(state.exploreCategory) }
    val prevExpandedIdRef = remember { arrayOf(expandedTile?.id) }
    val prevExpandedTileRef = remember { arrayOf<PlaylistTile?>(expandedTile) }
    val prevExpandedTrackCountRef = remember { intArrayOf(0) }
    val prevExpandedCollapsedRef = remember { booleanArrayOf(false) }
    val prevStageReturnNonceRef = remember { intArrayOf(lastConsumedStageReturnNonce) }

    var collectionFilterQuery by remember { mutableStateOf("") }
    var isSpineCollapsed by remember { mutableStateOf(false) }
    var queuePopoverOpen by remember { mutableStateOf(false) }
    var playlistPickerOpen by remember { mutableStateOf(false) }
    var settingsModalOpen by remember { mutableStateOf(false) }
    var pendingLocateTrackId by remember { mutableStateOf<String?>(null) }

    val pendingExitSeamTile = if (expandedTile == null &&
        exitingSeamTile == null &&
        prevExpandedTileRef[0] != null &&
        stageReturnNonce == prevStageReturnNonceRef[0] &&
        entranceProgressState.floatValue >= 0.999f
    ) {
        prevExpandedTileRef[0]
    } else {
        null
    }
    val pendingEnterCollection = prevExpandedIdRef[0] == null &&
        expandedTile != null &&
        stageReturnNonce == prevStageReturnNonceRef[0] &&
        entranceProgressState.floatValue >= 0.999f
    val renderedSeamTile = expandedTile ?: exitingSeamTile ?: pendingExitSeamTile
    val renderedSeamCollapsed = when {
        expandedTile != null -> isSpineCollapsed
        exitingSeamTile != null -> exitingSeamCollapsed
        else -> prevExpandedCollapsedRef[0]
    }
    val effectiveSeamOpen = isCollectionMode ||
        exitingSeamTile != null ||
        pendingExitSeamTile != null ||
        holdExitSeamGapOpen
    val holdCollectionTilt = effectiveSeamOpen

    val tiltDegState = animateFloatAsState(
        targetValue = if (holdCollectionTilt) COLLECTION_TILT_DEG else HOME_TILT_DEG,
        animationSpec = if (holdCollectionTilt) {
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
        else -> state.neteaseAccount
    }
    val qrTargetPlatform = when (state.currentSource) {
        MusicSourceType.QQ_MUSIC -> QrLoginPlatform.QQ
        MusicSourceType.KUGOU_MUSIC -> QrLoginPlatform.KUGOU
        else -> QrLoginPlatform.NETEASE
    }
    val supportsWebLogin = state.currentSource == MusicSourceType.QQ_MUSIC ||
        state.currentSource == MusicSourceType.KUGOU_MUSIC ||
        state.currentSource == MusicSourceType.NETEASE_CLOUD
    val availableLoginPlatforms = remember(state.communityModsEnabled, state.sourceEntries) {
        buildList {
            add(QrLoginPlatform.QQ)
            add(QrLoginPlatform.KUGOU)
            if (state.communityModsEnabled &&
                state.sourceEntries.any { it.source == MusicSourceType.NETEASE_CLOUD && it.installed }
            ) {
                add(QrLoginPlatform.NETEASE)
            }
        }
    }
    val pinnedTileIds = remember(state.pinnedTiles) {
        state.pinnedTiles.mapTo(HashSet()) { it.id }
    }

    val homeIcePhysics = rememberBravaisIceSkatePhysics(
        initialPan = homePanState.value,
        externalPanSink = homePanState,
    )
    val collectionIcePhysics = rememberBravaisIceSkatePhysics(
        initialPan = Offset.Zero,
    )
    val collectionPanState = collectionIcePhysics.renderPanState
    val activeIcePhysics = if (isCollectionMode) collectionIcePhysics else homeIcePhysics
    val activeIcePhysicsUpdated by rememberUpdatedState(activeIcePhysics)
    val currentIsCollection by rememberUpdatedState(isCollectionMode)
    val seamWidthDpState = animateFloatAsState(
        targetValue = if (renderedSeamCollapsed) CollectionSeamCollapsedWidth.value else CollectionSeamFullWidth.value,
        animationSpec = composeTween(durationMillis = 240),
        label = "collectionSeamWidthDp",
    )
    val targetWallSeamGapDp = if (effectiveSeamOpen) {
        if (renderedSeamCollapsed) CollectionSeamCollapsedWidth.value else CollectionSeamFullWidth.value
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
    val wallTransition = remember {
        BravaisWallTransitionController().apply {
            if (isPendingStageReturnOnMount) {
                begin(
                    kind = BravaisWallTransitionKind.STAGE_RETURN_LIFT_IN,
                    snapshot = null,
                    originScreenPx = Offset.Zero,
                    radialFlip = false,
                )
            }
        }
    }
    val lastStableSnapshotRef = remember { arrayOf<BravaisWallTransitionSnapshot?>(null) }
    val lastCollectionSnapshotRef = remember { arrayOf<BravaisWallTransitionSnapshot?>(null) }
    val transitionTokenRef = remember { intArrayOf(0) }
    val lastTappedScreenPosRef = remember { arrayOf<Offset?>(null) }
    val seamFlipRotY = remember {
        Animatable(if (expandedTile != null && !isPendingStageReturnOnMount) 0f else -90f)
    }
    val seamFlipRotYState = remember { seamFlipRotY.asState() }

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

    LaunchedEffect(entranceRunId, entranceFrozen) {
        if (entranceRunId == 0 || entranceFrozen) return@LaunchedEffect
        hasPlayedInitialAppEntrance = true
        entranceProgressState.floatValue = 0f
        topChromeEntranceVisible = false
        bottomChromeEntranceVisible = false

        // Wait for real explore tiles & initial cover bakes before launching the radial wave
        // so the sweep reveals vibrant album art instead of empty grey boxes.
        val waitStartNs = System.nanoTime()
        while (SpatialPlayerRepository.state.value.exploreTiles.isEmpty() &&
            (System.nanoTime() - waitStartNs) < 1_050_000_000L
        ) {
            val waitedNs = System.nanoTime() - waitStartNs
            if (waitedNs > 360_000_000L && !SpatialPlayerRepository.state.value.isLoadingExplore) break
            withFrameNanos { }
        }
        val targetTiles = minOf(12, SpatialPlayerRepository.state.value.exploreTiles.size)
        if (targetTiles > 0) {
            while (BravaisTileTextureCache.cachedTileCount() < targetTiles &&
                (System.nanoTime() - waitStartNs) < 1_450_000_000L
            ) {
                withFrameNanos { }
            }
        }

        val waveDurationNs = 1_720_000_000L
        var startNs = 0L
        var topRevealed = false
        var bottomRevealed = false
        while (true) {
            val done = withFrameNanos { nowNs ->
                if (startNs == 0L) startNs = nowNs
                val elapsedNs = (nowNs - startNs).coerceAtLeast(0L)
                val p = (elapsedNs.toFloat() / waveDurationNs.toFloat()).coerceIn(0f, 1f)
                entranceProgressState.floatValue = p
                if (!topRevealed && p >= 0.76f) {
                    topRevealed = true
                    topChromeEntranceVisible = true
                }
                if (!bottomRevealed && p >= 0.84f) {
                    bottomRevealed = true
                    bottomChromeEntranceVisible = true
                }
                p >= 1f
            }
            if (done) break
        }
        entranceProgressState.floatValue = 1f
        topChromeEntranceVisible = true
        bottomChromeEntranceVisible = true
    }

    val recenterCollectionSpine: () -> Unit = {
        val start = collectionIcePhysics.renderPanState.value
        collectionIcePhysics.animateTo(Offset(0f, start.y), durationMs = 260L)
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
                "settings_open", "settings_about", "settings_tab_ai", "settings_tab_market", "settings_tab_visuals" -> {
                    if (mode == "settings_tab_market") {
                        requestHomeSettingsTab(5)
                    } else if (mode == "settings_tab_visuals") {
                        requestHomeSettingsTab(1)
                    } else if (mode == "settings_tab_ai") {
                        requestHomeSettingsTab(2)
                    } else if (mode == "settings_about") {
                        requestHomeSettingsTab(4)
                    }
                    queuePopoverOpen = false
                    playlistPickerOpen = false
                    settingsModalOpen = true
                }
                "settings_close" -> settingsModalOpen = false
                "settings_toggle" -> {
                    val next = !settingsModalOpen
                    if (next) {
                        queuePopoverOpen = false
                        playlistPickerOpen = false
                    }
                    settingsModalOpen = next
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
                    entranceFrozen = false
                    entranceProgressState.floatValue = 0f
                    topChromeEntranceVisible = false
                    bottomChromeEntranceVisible = false
                    entranceRunId += 1
                }
                else -> {
                    if (mode.startsWith("entrance_phase_")) {
                        val pct = mode.removePrefix("entrance_phase_").toIntOrNull()
                        if (pct != null) {
                            hasPlayedInitialAppEntrance = true
                            val p = (pct / 100f).coerceIn(0f, 1f)
                            entranceFrozen = true
                            entranceProgressState.floatValue = p
                            topChromeEntranceVisible = p >= 0.74f
                            bottomChromeEntranceVisible = p >= 0.81f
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

    val displayItems: List<BravaisDisplayItem> = remember(
        isCollectionMode,
        state.exploreTiles,
        pinnedTileIds,
        expandedTile,
        filteredCollectionTracks,
        rawCollectionTracks.size,
        state.currentTrack?.id,
    ) {
        if (!isCollectionMode) {
            state.exploreTiles.map { tile ->
                val isPinned = tile.id in pinnedTileIds
                val badge = when {
                    isPinned -> "已钉"
                    tile.isToplist -> "榜单"
                    tile.trackCount == 1 -> "单曲"
                    tile.trackCount > 0 -> "歌单 · ${tile.trackCount}"
                    else -> tile.sourceType.shortLabel
                }
                BravaisDisplayItem(
                    id = "home_${tile.sourceType}_${tile.id}",
                    title = tile.title,
                    subtitle = tile.subtitle,
                    coverUrl = tile.localCoverPath?.takeIf { it.isNotBlank() } ?: tile.coverUrl,
                    accentColorHex = tile.accentColorHex,
                    badgeText = badge,
                    isPinned = isPinned,
                    isCurrentTrack = false,
                    onClick = { onOpenTile(tile) },
                )
            }
        } else {
            val fallbackCover = expandedTile?.localCoverPath?.takeIf { it.isNotBlank() }
                ?: expandedTile?.coverUrl
            val fallbackAccent = expandedTile?.accentColorHex ?: 0xFF70D6FF
            val totalCount = rawCollectionTracks.size.coerceAtLeast(1)
            filteredCollectionTracks.map { (origIdx, track) ->
                val isCurrent = track.id == state.currentTrack?.id
                val idxText = formatCollectionTrackBadge(origIdx, totalCount)
                BravaisDisplayItem(
                    id = "track_${track.sourceType}_${track.id}_$origIdx",
                    title = track.title,
                    subtitle = track.artist,
                    coverUrl = track.coverUrl?.takeIf { it.isNotBlank() } ?: fallbackCover,
                    accentColorHex = if (track.paletteHint.accentHex != 0L) track.paletteHint.accentHex else fallbackAccent,
                    badgeText = if (isCurrent) "♪ $idxText" else idxText,
                    isPinned = false,
                    isCurrentTrack = isCurrent,
                    onClick = {
                        if (isCurrent) onEnterPlayerStage() else onPlayCollectionTrack(track)
                    },
                )
            }
        }
    }

    val iceSkateItems: List<BravaisIceSkateItem> = remember(displayItems, state.songNotes) {
        displayItems.map { item ->
            BravaisIceSkateItem(
                id = item.id,
                title = item.title,
                subtitle = item.subtitle,
                coverUrl = item.coverUrl,
                accentColorHex = item.accentColorHex,
                badgeText = item.badgeText,
                isPinned = item.isPinned,
                isCurrentTrack = item.isCurrentTrack,
                onClick = item.onClick,
                hasNote = state.songNotes.containsKey(item.id),
            )
        }
    }
    val finiteWallPlan: FiniteWallPlan? = remember(iceSkateItems.size, isCollectionMode, state.bravaisFiniteWallMode) {
        if (state.bravaisFiniteWallMode) {
            buildFiniteWallPlan(itemCount = iceSkateItems.size, isCollectionMode = isCollectionMode)
        } else {
            null
        }
    }
    val finiteWallPlanUpdated by rememberUpdatedState(finiteWallPlan)
    val tileScale = state.bravaisTileScale.coerceIn(0.70f, 1.40f)
    val bakeTierScale = resolveIceSkateBakeTierScale(tileScale)
    val retainedHomeTableRef = remember(state.currentSource, state.exploreCategory, bakeTierScale, wallIsDaylight) {
        arrayOf<Pair<List<String>, BravaisFastTileTable>?>(null)
    }
    val currentItemIds = remember(iceSkateItems) { iceSkateItems.map { it.id } }
    val fastTable = remember(currentItemIds, isCollectionMode, bakeTierScale, wallIsDaylight) {
        if (!isCollectionMode) {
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
            )
        }
    }
    val hoverFastTable = fastTable

    val wallIdentityMatchesPrev = state.currentSource == prevSourceRef[0] &&
        state.exploreCategory == prevCategoryRef[0] &&
        expandedTile?.id == prevExpandedIdRef[0] &&
        stageReturnNonce == prevStageReturnNonceRef[0]

    // Read wallTransition.isActiveState.value inside this composition scope so finishing a
    // transition ALWAYS triggers this SideEffect and snapshots the live Collection/Home wall!
    val isWallTransitionActive = wallTransition.isActiveState.value

    fun buildCurrentWallSnapshot(): BravaisWallTransitionSnapshot? {
        if (iceSkateItems.isEmpty()) return null
        return BravaisWallTransitionSnapshot(
            items = iceSkateItems,
            fastTable = fastTable,
            pan = activeIcePhysics.renderPanState.value,
            isCollectionMode = isCollectionMode,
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

    androidx.compose.runtime.SideEffect {
        if (!isWallTransitionActive && wallIdentityMatchesPrev && iceSkateItems.isNotEmpty()) {
            buildCurrentWallSnapshot()?.let { fresh ->
                lastStableSnapshotRef[0] = fresh
                if (isCollectionMode) {
                    lastCollectionSnapshotRef[0] = fresh
                }
            }
        } else if (isCollectionMode && expandedTile?.id == prevExpandedIdRef[0] && iceSkateItems.isNotEmpty()) {
            // Keep a fresh live Collection snapshot even during Enter tail so immediate Back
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

    val hasSearchStrip = !isCollectionMode && state.searchResults.isNotEmpty()
    val hasStatusBanner = !state.statusBanner.isNullOrBlank()
    val latestHasSearchStrip by rememberUpdatedState(hasSearchStrip)
    val isSettingsModalVisible = !isCollectionMode && settingsModalOpen
    val hasExploreModalOverlay = isSettingsModalVisible ||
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
                    isSettingsModalVisible -> settingsModalOpen = false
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

        // Symmetric synchronous freeze on Frame N BEFORE first draw:
        // - Collection -> Home: freeze outgoing Collection wings so Home tiles never flash behind exiting spine.
        // - Home -> Collection: freeze outgoing Home wall so Collection/empty tiles never flash for 1 frame!
        androidx.compose.runtime.SideEffect {
            when {
                pendingExitSeamTile != null &&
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
                pendingEnterCollection &&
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

        // Unified Bravais wall & Collection spine choreography (rotateY flip, source Lift Wave,
        // and Lyric Stage -> Bravais Wall top-left diagonal lift wave with zero spine overlap).
        val latestExpandedTile by rememberUpdatedState(expandedTile)
        val latestWaitingForWall by rememberUpdatedState(if (isCollectionMode) state.isLoadingExpandedTile else state.isLoadingExplore)
        val latestItemsEmpty by rememberUpdatedState(iceSkateItems.isEmpty())

        LaunchedEffect(state.currentSource, state.exploreCategory, expandedTile?.id, stageReturnNonce) {
            val prevSrc = prevSourceRef[0]
            val prevCat = prevCategoryRef[0]
            val prevExpId = prevExpandedIdRef[0]
            val prevExpTile = prevExpandedTileRef[0]
            val prevStageNonce = prevStageReturnNonceRef[0]

            val curSrc = state.currentSource
            val curCat = state.exploreCategory
            val curExpTile = expandedTile
            val curExpId = curExpTile?.id
            val curStageNonce = stageReturnNonce

            prevSourceRef[0] = curSrc
            prevCategoryRef[0] = curCat
            prevExpandedIdRef[0] = curExpId
            prevExpandedTileRef[0] = curExpTile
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
                holdExitSeamGapOpen = false
                entranceFrozen = false
                entranceProgressState.floatValue = 1f
                topChromeEntranceVisible = true
                bottomChromeEntranceVisible = true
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
                    if (curExpTile != null) {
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
                        holdExitSeamGapOpen = false
                        seamFlipRotY.snapTo(if (latestExpandedTile != null) 0f else -90f)
                        latestBuildWallSnapshot()?.let { fresh ->
                            lastStableSnapshotRef[0] = fresh
                            if (fresh.isCollectionMode) lastCollectionSnapshotRef[0] = fresh
                        }
                    }
                }
                return@LaunchedEffect
            }

            if (entranceProgressState.floatValue < 0.999f) {
                if (curExpTile != null) {
                    collectionIcePhysics.snapTo(Offset.Zero)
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
                if (curExpTile != null) {
                    collectionIcePhysics.snapTo(Offset.Zero)
                    collectionFilterQuery = ""
                    isSpineCollapsed = false
                    seamFlipRotY.snapTo(0f)
                } else {
                    seamFlipRotY.snapTo(-90f)
                }
                return@LaunchedEffect
            }

            val wallChanged = curSrc != prevSrc ||
                (prevExpId == null && curExpId != null) ||
                (prevExpId != null && curExpId == null) ||
                (prevExpId != null && curExpId != null && prevExpId != curExpId) ||
                (curExpId == null && curCat != prevCat)
            if (!wallChanged) return@LaunchedEffect

            if (curSrc != prevSrc || (prevExpId != null && curExpId == null)) {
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
                        holdExitSeamGapOpen = false
                        seamFlipRotY.snapTo(-90f)
                        if (curExpTile != null) {
                            collectionIcePhysics.snapTo(Offset.Zero)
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
                        if (curExpTile != null) {
                            seamFlipRotY.animateTo(
                                targetValue = 0f,
                                animationSpec = composeTween(
                                    durationMillis = 220,
                                    easing = CubicBezierEasing(0.2f, 0.7f, 0.25f, 1f),
                                ),
                            )
                        }
                    }

                    prevExpId == null && curExpId != null -> {
                        // Enter Collection (Unified double-sided wall flip + earlier spine enter at 240ms):
                        // Seam opens 0 -> 216.dp & wall tilts 0° -> -4° while double-sided cards flip in-place;
                        // spine starts flipping in (-90° -> 0°, 220ms) concurrently at elapsedMs >= 240f.
                        exitingSeamTile = null
                        holdExitSeamGapOpen = false
                        seamFlipRotY.snapTo(-90f)
                        collectionIcePhysics.snapTo(Offset.Zero)
                        collectionFilterQuery = ""
                        isSpineCollapsed = false

                        val origin = lastTappedScreenPosRef[0] ?: Offset(viewportWPx * 0.5f, viewportHPx * 0.5f)
                        lastTappedScreenPosRef[0] = null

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

                    prevExpId != null && curExpId == null -> {
                        // Leave Collection: retain exiting seam & hold wings/seam frozen at elapsedMs=0,
                        // flip seam out FIRST (0° -> 90°, 150ms), unmount seam, ~55ms breath, then close
                        // animatedWallSeamGapDp (216 -> 0.dp) & tilt (-4° -> 0°) while flipping tiles back to Home.
                        exitingSeamTile = prevExpTile
                        exitingSeamTrackCount = prevExpandedTrackCountRef[0]
                        exitingSeamCollapsed = prevExpandedCollapsedRef[0]
                        holdExitSeamGapOpen = true
                        val exitSnap = snap.takeIf { it.isCollectionMode }
                            ?: lastCollectionSnapshotRef[0]
                            ?: snap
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

                    prevExpId != null && curExpId != null && prevExpId != curExpId -> {
                        // Direct Collection -> Collection switch: flip old seam out, flip wings double-sided,
                        // and bring new spine in concurrently at elapsedMs >= 240f.
                        exitingSeamTile = prevExpTile
                        exitingSeamTrackCount = prevExpandedTrackCountRef[0]
                        exitingSeamCollapsed = prevExpandedCollapsedRef[0]
                        holdExitSeamGapOpen = true
                        val switchSnap = snap.takeIf { it.isCollectionMode }
                            ?: lastCollectionSnapshotRef[0]
                            ?: snap
                        wallTransition.begin(
                            kind = BravaisWallTransitionKind.FLIP_ENTER_COLLECTION,
                            snapshot = switchSnap,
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
                        holdExitSeamGapOpen = false
                        seamFlipRotY.snapTo(-90f)
                        collectionIcePhysics.snapTo(Offset.Zero)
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

                    curExpId == null && curCat != prevCat -> {
                        exitingSeamTile = null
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
                    holdExitSeamGapOpen = false
                    seamFlipRotY.snapTo(if (latestExpandedTile != null) 0f else -90f)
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
            isCollectionMode -> if (displayMode == BravaisDisplayMode.CLASSIC_RECT) 34f else 18f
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
            isCollectionMode -> 18.dp
            hasSearchStrip -> 130.dp
            else -> 72.dp
        }
        val hitSafeBottom = (viewportH - 86.dp).coerceAtLeast(hitSafeTop + 80.dp)
        val isChromeModalBlocking = queuePopoverOpen || playlistPickerOpen || isSettingsModalVisible || state.qrLoginState.visible || effectsPanelOpen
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
        val isEntranceSettled = entranceProgressState.floatValue >= 0.999f
        val expandedReflowTarget = reflowController.expandedBlockState.value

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
        LaunchedEffect(activeIcePhysics, finiteWallPlan, viewportWPx, viewportHPx, density.density, tileScale, isCollectionMode, seamWidthDpState.value) {
            val plan = finiteWallPlan
            if (plan == null) {
                activeIcePhysics.panBounds = null
            } else {
                val cellPitchPx = ICE_SKATE_CELL_PITCH_DP * tileScale * density.density
                val blockPitchWPx = ICE_SKATE_BLOCK_PITCH_W_DP * tileScale * density.density
                val blockPitchHPx = ICE_SKATE_BLOCK_PITCH_H_DP * tileScale * density.density
                val halfSeamShiftPx = if (isCollectionMode) {
                    (seamWidthDpState.value * 0.5f + ICE_SKATE_MARGIN_DP * tileScale) * density.density
                } else {
                    0f
                }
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
            val halfSeamShiftPx = if (isCol) {
                (seamWidthDpState.value * 0.5f + ICE_SKATE_MARGIN_DP * tileScaleUpdated) * densityPxUpdated
            } else {
                0f
            }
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
        var activeOffscreenSpineSide by remember(expandedTile?.id) { mutableStateOf(OffscreenSpineSide.NONE) }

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
                                            val rawDx = -scrollDelta.x
                                            val rawDy = -scrollDelta.y
                                            val rad = Math.toRadians(-tiltDegState.value.toDouble())
                                            val c = cos(rad).toFloat()
                                            val s = sin(rad).toFloat()
                                            val localScroll = Offset(
                                                x = rawDx * c - rawDy * s,
                                                y = rawDx * s + rawDy * c,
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
                                        val rad = Math.toRadians(-tiltDegState.value.toDouble())
                                        val c = cos(rad).toFloat()
                                        val s = sin(rad).toFloat()
                                        val localDelta = Offset(
                                            x = delta.x * c - delta.y * s,
                                            y = delta.x * s + delta.y * c,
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
                        val ep = entranceProgressState.floatValue
                        if (ep > 0.02f) {
                            val c = gravityColorState.value
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        c.copy(alpha = 0.13f * ep),
                                        c.copy(alpha = 0.04f * ep),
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
                val isWaiting = if (isCollectionMode) state.isLoadingExpandedTile else state.isLoadingExplore

                BravaisIceSkateWall(
                    displayItems = iceSkateItems,
                    isCollectionMode = isCollectionMode,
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
                    entranceProgressState = entranceProgressState,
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
                )

                // Rest-state SpatialHoverEffect overlay: stays active even when a 6×6 card is pinned
                // open so gazing or hovering ANY OTHER tile immediately lifts poster tint & fills seams!
                // (Only suspended during active panning, wall transitions, or the 649ms reflow flight.)
                val showRestHoverOverlay = !activeIcePhysics.isKineticGlidingState.value &&
                    entranceProgressState.floatValue >= 0.999f &&
                    !wallTransition.isActiveState.value &&
                    !pendingEnterCollection &&
                    pendingExitSeamTile == null &&
                    !isChromeModalBlocking &&
                    !reflowController.isAnimatingState.value &&
                    iceSkateItems.isNotEmpty()
                if (showRestHoverOverlay) {
                    val modeTag = if (isCollectionMode) "rest_${expandedTile?.id}" else "rest_${state.currentSource}_${state.exploreCategory}"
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
                            isCollectionMode = isCollectionMode,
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
                            seamWidthDp = seamWidthDpState.value,
                            tileScale = tileScale,
                            isDaylight = wallIsDaylight,
                            finiteWallPlan = finiteWallPlan,
                            reflowController = reflowController,
                            expandedReflowTarget = expandedReflowTarget,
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
                            .offset(z = 4.dp)
                            .drawBehind {
                                val ep = entranceProgressState.floatValue
                                if (ep <= 0.02f) return@drawBehind
                                val liveSafeTopPx = animatedSafeTopDpState.value * density.density
                                val g = gravityColorState.value
                                val maxExtPx = 36.dp.toPx()
                                val glowWPx = 9.5.dp.toPx()
                                portalShader.setFloatUniform("uRect", safeLeftPx, liveSafeTopPx, safeRightPx, safeBottomPx)
                                portalShader.setFloatUniform("uGlowWidth", glowWPx)
                                portalShader.setFloatUniform("uMaxExtent", maxExtPx)
                                portalShader.setFloatUniform("uCornerRadius", 0f)
                                portalShader.setFloatUniform("uStrength", portalGlowStrength * ep)
                                portalShader.setFloatUniform("uAccent", g.red, g.green, g.blue)
                                drawRect(brush = portalBrush)
                            },
                    )
                } else if (displayMode == BravaisDisplayMode.CLASSIC_RECT) {
                    val safeLeftPx = with(density) { safeLeft.toPx() }
                    val safeRightPx = with(density) { safeRight.toPx() }
                    val safeBottomPx = with(density) { safeBottom.toPx() }
                    val borderCol = if (wallIsDaylight) Color(0x28181A20) else Color(0x28FFFFFF)
                    Spacer(
                        modifier = Modifier
                            .fillMaxSize()
                            .offset(z = 4.dp)
                            .drawBehind {
                                val liveSafeTopPx = animatedSafeTopDpState.value * density.density
                                val strokeW = 0.75.dp.toPx()
                                val half = strokeW * 0.5f
                                drawRect(
                                    color = borderCol,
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

            // Dedicated full-height -4° host for BravaisCollectionSeam sharing exact tile-parity
            // fade (FEATHERED_BORDERLESS vs CLASSIC_RECT) flush with the flat wall plane.
            // Remains mounted via `renderedSeamTile` during exit flip so `-4°` & `0° -> 90°` complete cleanly.
            if (renderedSeamTile != null) {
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
                val isFeatheredMode = displayMode == BravaisDisplayMode.FEATHERED_BORDERLESS
                val activeEdgeLeftPx: Float
                val activeEdgeRightPx: Float
                val activeFadeWidthPx: Float
                val activeEdgeTopPx: Float
                val activeEdgeBottomPx: Float
                val activeFadeHeightPx: Float
                if (isFeatheredMode) {
                    activeEdgeLeftPx = with(density) { HorizontalFadeEdgeInsetDp.toPx() }
                    activeEdgeRightPx = (viewportWPx - activeEdgeLeftPx).coerceAtLeast(activeEdgeLeftPx + 1f)
                    activeFadeWidthPx = with(density) { HorizontalFadeWidthDp.toPx() }
                    activeEdgeTopPx = safeTopPx + with(density) { VerticalFadeEdgeInsetDp.toPx() }
                    activeEdgeBottomPx = (safeBottomPx - with(density) { VerticalFadeEdgeInsetDp.toPx() }).coerceAtLeast(activeEdgeTopPx + 1f)
                    activeFadeHeightPx = with(density) { VerticalFadeWidthDp.toPx() }
                } else {
                    activeEdgeLeftPx = safeLeftPx
                    activeEdgeRightPx = safeRightPx.coerceAtLeast(activeEdgeLeftPx + 1f)
                    activeFadeWidthPx = with(density) { 1.5.dp.toPx() }
                    activeEdgeTopPx = safeTopPx
                    activeEdgeBottomPx = safeBottomPx.coerceAtLeast(activeEdgeTopPx + 1f)
                    activeFadeHeightPx = with(density) { 1.5.dp.toPx() }
                }
                val pivotXPx = viewportWPx * 0.5f
                val pivotYPx = viewportHPx * 0.5f
                val edgeTriggerPx = with(density) { 56.dp.toPx() }

                val verticalFadeInsetPx = with(density) { VerticalFadeEdgeInsetDp.toPx() }
                val seamCombinedFadeSpanProvider: () -> CombinedTileFadeSpan = remember(
                    viewportWPx,
                    bleedPx,
                    rotHPx,
                    activeEdgeLeftPx,
                    activeEdgeRightPx,
                    activeFadeWidthPx,
                    activeEdgeBottomPx,
                    activeFadeHeightPx,
                    isFeatheredMode,
                    verticalFadeInsetPx,
                    pivotXPx,
                    pivotYPx,
                    collectionPanState,
                    seamWidthDpState,
                    animatedSafeTopDpState,
                    density,
                ) {
                    {
                        val curSeamWidthPx = with(density) { seamWidthDpState.value.dp.toPx() }
                        val curStaticSeamXPx = (viewportWPx - curSeamWidthPx) * 0.5f
                        val leftPx = curStaticSeamXPx + collectionPanState.value.x
                        val liveEdgeTopPx = if (isFeatheredMode) {
                            animatedSafeTopDpState.value * density.density + verticalFadeInsetPx
                        } else {
                            animatedSafeTopDpState.value * density.density
                        }
                        CombinedTileFadeSpan(
                            h = computeTileHorizontalFadeSpan(
                                tileLeftPx = leftPx,
                                tileTopPx = -bleedPx,
                                tileWidthPx = curSeamWidthPx,
                                tileHeightPx = rotHPx.toFloat(),
                                edgeLeftPx = activeEdgeLeftPx,
                                edgeRightPx = activeEdgeRightPx,
                                fadeWidthPx = activeFadeWidthPx,
                                pivotXPx = pivotXPx,
                                pivotYPx = pivotYPx,
                                tiltDeg = COLLECTION_TILT_DEG,
                            ),
                            v = computeTileVerticalFadeSpan(
                                tileLeftPx = leftPx,
                                tileTopPx = -bleedPx,
                                tileWidthPx = curSeamWidthPx,
                                tileHeightPx = rotHPx.toFloat(),
                                edgeTopPx = liveEdgeTopPx,
                                edgeBottomPx = activeEdgeBottomPx.coerceAtLeast(liveEdgeTopPx + 1f),
                                fadeHeightPx = activeFadeHeightPx,
                                pivotXPx = pivotXPx,
                                pivotYPx = pivotYPx,
                                tiltDeg = COLLECTION_TILT_DEG,
                            ),
                        )
                    }
                }

                val offscreenSpineSide by remember(
                    viewportWPx,
                    safeTopPx,
                    safeBottomPx,
                    edgeTriggerPx,
                    pivotXPx,
                    pivotYPx,
                    collectionPanState,
                    seamWidthDpState,
                    density,
                ) {
                    derivedStateOf {
                        val curSeamWidthPx = with(density) { seamWidthDpState.value.dp.toPx() }
                        val curStaticSeamXPx = (viewportWPx - curSeamWidthPx) * 0.5f
                        resolveOffscreenSpineSide(
                            seamLeftPx = curStaticSeamXPx + collectionPanState.value.x,
                            seamTopPx = safeTopPx,
                            seamWidthPx = curSeamWidthPx,
                            seamHeightPx = (safeBottomPx - safeTopPx).coerceAtLeast(1f),
                            viewportWidthPx = viewportWPx.toFloat(),
                            edgeTriggerPx = edgeTriggerPx,
                            pivotXPx = pivotXPx,
                            pivotYPx = pivotYPx,
                            tiltDeg = COLLECTION_TILT_DEG,
                        )
                    }
                }

                LaunchedEffect(offscreenSpineSide) {
                    activeOffscreenSpineSide = offscreenSpineSide
                }

                OversizedRotatedSpaceHost(
                    rotWPx = rotWPx,
                    rotHPx = rotHPx,
                    bleedRoundPx = bleedRoundPx,
                    zDp = 0.dp,
                    tiltDegProvider = { tiltDegState.value },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    BravaisCollectionSeam(
                        tile = renderedSeamTile,
                        trackCount = renderedSeamTrackCount,
                        isLoading = expandedTile != null && state.isLoadingExpandedTile && rawCollectionTracks.isEmpty(),
                        isPinned = renderedSeamTile.id in pinnedTileIds,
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
                        onTogglePin = {
                            onPinTile(renderedSeamTile)
                        },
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
                        modifier = Modifier
                            .offset {
                                val curSeamWidthPx = with(density) { seamWidthDpState.value.dp.toPx() }
                                val curStaticSeamXPx = (viewportWPx - curSeamWidthPx) * 0.5f
                                IntOffset(
                                    x = (bleedPx + curStaticSeamXPx + collectionPanState.value.x).roundToInt(),
                                    y = 0,
                                )
                            }
                            .zOffset { 4.5.dp.toPx() }
                            .optimizedEdgeFadeMask(seamCombinedFadeSpanProvider),
                    )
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

            val expandedTrack: TrackItem? = if (isCollectionMode) {
                filteredCollectionTracks.getOrNull(expandedReflowTarget.itemIndex)?.second
            } else {
                state.exploreTiles.getOrNull(expandedReflowTarget.itemIndex)
                    ?.preloadedTracks?.takeIf { it.size == 1 }?.firstOrNull()
            }
            val expandedPlaylistTile: PlaylistTile? = if (!isCollectionMode) {
                state.exploreTiles.getOrNull(expandedReflowTarget.itemIndex)
                    ?.takeIf { it.preloadedTracks.size != 1 }
            } else {
                null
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
                        viewportWPx = viewportWPx,
                        viewportHPx = viewportHPx,
                        hitSafeTopPx = hitSafeTopPxUpdated,
                        hitSafeBottomPx = hitSafeBottomPxUpdated,
                        bleedPx = bleedPx,
                        isCollectionMode = isCollectionMode,
                        tileScale = tileScale,
                        isDaylight = wallIsDaylight,
                        expandedTrack = expandedTrack,
                        expandedPlaylistTile = expandedPlaylistTile,
                        isTrackLiked = expandedTrack != null && expandedTrack.id in state.likedTrackIds,
                        isTilePinned = expandedPlaylistTile != null && expandedPlaylistTile.id in pinnedTileIds,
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
                            } else {
                                onPinTile(tile)
                            }
                        },
                        onPinPlaylistTile = { tile ->
                            onPinTile(tile)
                        },
                    )
                }
            }
        }

        // Off-screen docked vertical quick-nav pills mounted OUTSIDE the tile pointerInput Box so taps never leak through.
        if (expandedTile != null) {
            AnimatedVisibility(
                visible = activeOffscreenSpineSide == OffscreenSpineSide.LEFT,
                enter = fadeIn(animationSpec = composeTween(180)),
                exit = fadeOut(animationSpec = composeTween(140)),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 16.dp, bottom = 36.dp)
                    .zOffset { 8.5.dp.toPx() },
            ) {
                OffscreenSpineQuickNavPill(
                    title = expandedTile.title,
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
                    .zOffset { 8.5.dp.toPx() },
            ) {
                OffscreenSpineQuickNavPill(
                    title = expandedTile.title,
                    pointLeft = false,
                    onClick = recenterCollectionSpine,
                )
            }
        }

        // Empty state: all-grey Bravais tile wall + concise floating status bubble toast (no center card).

        // Home mode floating top bar + inline search hits strip (emerges smoothly after tile ripple wave).
        AnimatedVisibility(
            visible = !isCollectionMode && topChromeEntranceVisible,
            enter = fadeIn(animationSpec = composeTween(480)) +
                slideInVertically(animationSpec = composeTween(480)) { -it / 3 },
            exit = fadeOut(animationSpec = composeTween(140)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = 14.dp)
                .zOffset { 6.5.dp.toPx() },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FloatingBravaisTopBar(
                    enabledSources = state.enabledSources,
                    currentSource = state.currentSource,
                    currentCategory = state.exploreCategory,
                    posterTintEnabled = state.bravaisPosterTintEnabled,
                    fadeEnabled = fadeEnabled,
                    showTooltips = !settingsModalOpen && !state.qrLoginState.visible && !playlistPickerOpen && !effectsPanelOpen,
                    searchQuery = state.searchQuery,
                    showWebLogin = supportsWebLogin,
                    accountLoggedIn = activeAccount.loggedIn,
                    accountNickname = activeAccount.nickname,
                    playlistPickerOpen = playlistPickerOpen,
                    onSelectSource = onSelectSource,
                    onSelectCategory = onSelectCategory,
                    onTogglePosterTint = { SpatialPlayerRepository.toggleBravaisPosterTint() },
                    onToggleFade = onToggleDisplayMode,
                    onSearchQueryChange = onSearchQueryChange,
                    onSearchSubmit = onSearchSubmit,
                    onOpenWebLogin = {
                        queuePopoverOpen = false
                        playlistPickerOpen = false
                        if (effectsPanelOpen) onToggleEffectsPanel()
                        onOpenQrLogin(qrTargetPlatform)
                    },
                    onOpenCustomPlaylistPicker = {
                        val next = !playlistPickerOpen
                        if (next) {
                            queuePopoverOpen = false
                            if (effectsPanelOpen) onToggleEffectsPanel()
                        }
                        playlistPickerOpen = next
                    },
                    onRefreshExplore = onRefreshExplore,
                    onOpenSettings = {
                        queuePopoverOpen = false
                        playlistPickerOpen = false
                        if (effectsPanelOpen) onToggleEffectsPanel()
                        settingsModalOpen = true
                    },
                    modifier = Modifier
                        .widthIn(max = 1360.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )

                AnimatedVisibility(
                    visible = state.searchResults.isNotEmpty(),
                    enter = fadeIn(animationSpec = composeTween(160)),
                    exit = fadeOut(animationSpec = composeTween(120)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .zOffset { 2.5.dp.toPx() },
                ) {
                    QuickSearchHitsStrip(
                        results = state.searchResults,
                        currentTrackId = state.currentTrack?.id,
                        isPlaying = state.isPlaying,
                        onPlayTrack = onPlayTrack,
                        onClearSearch = { onSearchQueryChange("") },
                    )
                }
            }
        }

        // Invisible zero-draw outside-tap catcher for Playback Queue popover.
        if (queuePopoverOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zOffset { 13.dp.toPx() }
                    .xrOutsideDismissTap { queuePopoverOpen = false },
            )
        }

        // Floating playback queue popover strictly above the flat wall & bottom capsule.
        AnimatedVisibility(
            visible = queuePopoverOpen,
            enter = fadeIn(animationSpec = composeTween(160)),
            exit = fadeOut(animationSpec = composeTween(120)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 94.dp)
                .zOffset { 14.dp.toPx() },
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

        // Invisible zero-draw outside-tap catcher for Custom Playlist Picker popover.
        if (playlistPickerOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zOffset { 15.dp.toPx() }
                    .xrOutsideDismissTap { playlistPickerOpen = false },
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
                .zOffset { 16.dp.toPx() },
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

        // Independent floating status popup toast hovering cleanly ABOVE the tiles & capsule.
        AnimatedVisibility(
            visible = hasStatusBanner,
            enter = fadeIn(animationSpec = composeTween(150)),
            exit = fadeOut(animationSpec = composeTween(140)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 114.dp)
                .zOffset { 16.dp.toPx() },
        ) {
            state.statusBanner?.takeIf { it.isNotBlank() }?.let { banner ->
                val isGoldHint = banner.contains("VIP") ||
                    banner.contains("试听") ||
                    banner.contains("登录") ||
                    banner.contains("30s")
                Box(
                    modifier = Modifier
                        .liquidGlassBubble(shape = CircleShape, denser = true)
                        .padding(horizontal = 16.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = banner,
                        style = PicoTheme.typography.bodyTiny.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = if (isGoldHint) GlassAmberInk else GlassInkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Bottom Light Liquid Glass Now-Playing capsule row (emerges right after top bar as ripple finishes).
        AnimatedVisibility(
            visible = bottomChromeEntranceVisible,
            enter = fadeIn(animationSpec = composeTween(500)) +
                slideInVertically(animationSpec = composeTween(500)) { it / 3 },
            exit = fadeOut(animationSpec = composeTween(140)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
                .zOffset { 6.5.dp.toPx() },
        ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Collection mode: icon-only Back circle flanks LEFT of bottom Now-Playing capsule.
                AnimatedVisibility(
                    visible = isCollectionMode,
                    enter = fadeIn(animationSpec = composeTween(180)),
                    exit = fadeOut(animationSpec = composeTween(140)),
                ) {
                    val colBackHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
                    var backBoxRootLeftPx by remember { mutableFloatStateOf(0f) }
                    var backBtnCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
                    Box(
                        modifier = Modifier.onGloballyPositioned { coords ->
                            backBoxRootLeftPx = coords.positionInRoot().x
                        },
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .liquidGlassNavBubble(shape = CircleShape)
                                .spatialHoverEffectGroup(
                                    colBackHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                                )
                                .spatialHoverEffect()
                                .clickable(onClick = onCloseExpandedTile)
                                .onGloballyPositioned { coords ->
                                    backBtnCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            DirectionalChevronGlyph(pointLeft = true, tint = GlassNavInk, size = 18.dp)
                        }
                        if (!queuePopoverOpen && !playlistPickerOpen && !backBtnCenterXPx.isNaN()) {
                            SpatialDwellTooltipPill(
                                label = "返回书库",
                                group = colBackHoverGroup,
                                anchorCenterXPx = backBtnCenterXPx - backBoxRootLeftPx,
                                topOffsetDp = (-43).dp,
                            )
                        }
                    }
                }

                FloatingNowPlayingCapsule(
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
                    activeLyricSnippet = activeLyricSnippet,
                    telemetryFlow = telemetryFlow,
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
                )

                // Home mode: standalone icon-only `效果` bubble flanks RIGHT of bottom Now-Playing capsule.
                AnimatedVisibility(
                    visible = !isCollectionMode,
                    enter = fadeIn(animationSpec = composeTween(180)),
                    exit = fadeOut(animationSpec = composeTween(140)),
                ) {
                    val homeEffectHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
                    var homeEffectRootLeftPx by remember { mutableFloatStateOf(0f) }
                    var homeEffectCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
                    Box(
                        modifier = Modifier.onGloballyPositioned { coords ->
                            homeEffectRootLeftPx = coords.positionInRoot().x
                        },
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .liquidGlassBubble(shape = CircleShape)
                                .then(
                                    if (effectsPanelOpen) {
                                        Modifier.background(GlassCyanFill, CircleShape)
                                    } else {
                                        Modifier
                                    },
                                )
                                .spatialHoverEffectGroup(
                                    homeEffectHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                                )
                                .spatialHoverEffect()
                                .clickable {
                                    if (!effectsPanelOpen) {
                                        queuePopoverOpen = false
                                        playlistPickerOpen = false
                                        settingsModalOpen = false
                                    }
                                    onToggleEffectsPanel()
                                }
                                .onGloballyPositioned { coords ->
                                    homeEffectCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            StyleListMenuGlyph(
                                tint = if (effectsPanelOpen) GlassCyanInk else GlassInkPrimary,
                                size = 16.5.dp,
                            )
                        }
                        if (!queuePopoverOpen && !playlistPickerOpen && !effectsPanelOpen && !homeEffectCenterXPx.isNaN()) {
                            SpatialDwellTooltipPill(
                                label = "效果",
                                group = homeEffectHoverGroup,
                                anchorCenterXPx = homeEffectCenterXPx - homeEffectRootLeftPx,
                                topOffsetDp = (-43).dp,
                            )
                        }
                    }
                }

                // Collection mode: icon-only `效果 · 海报聚焦叠色 · 边缘渐隐` bubble flanks RIGHT of bottom Now-Playing capsule.
                AnimatedVisibility(
                    visible = isCollectionMode,
                    enter = fadeIn(animationSpec = composeTween(180)),
                    exit = fadeOut(animationSpec = composeTween(140)),
                ) {
                    val colEffectHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
                    val colPosterTintHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
                    val colFadeHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
                    var flankRootLeftPx by remember { mutableFloatStateOf(0f) }
                    var colEffectCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
                    var colPosterTintCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
                    var colFadeCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
                    Box(
                        modifier = Modifier.onGloballyPositioned { coords ->
                            flankRootLeftPx = coords.positionInRoot().x
                        },
                    ) {
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .liquidGlassBubble(shape = CircleShape)
                                .padding(horizontal = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SpatialIconToggleCircle(
                                enabled = effectsPanelOpen,
                                onToggle = {
                                    if (!effectsPanelOpen) {
                                        queuePopoverOpen = false
                                        playlistPickerOpen = false
                                    }
                                    onToggleEffectsPanel()
                                },
                                size = 34.dp,
                                hoverGroup = colEffectHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                                modifier = Modifier.onGloballyPositioned { coords ->
                                    colEffectCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                                },
                            ) { tint, _ ->
                                StyleListMenuGlyph(tint = tint, size = 15.dp)
                            }
                            SpatialIconToggleCircle(
                                enabled = state.bravaisPosterTintEnabled,
                                onToggle = { SpatialPlayerRepository.toggleBravaisPosterTint() },
                                size = 34.dp,
                                hoverGroup = colPosterTintHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                                modifier = Modifier.onGloballyPositioned { coords ->
                                    colPosterTintCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                                },
                            ) { tint, active ->
                                SpatialPosterFocusTintGlyph(tint = tint, size = 16.dp, active = active)
                            }
                            SpatialIconToggleCircle(
                                enabled = fadeEnabled,
                                onToggle = onToggleDisplayMode,
                                size = 34.dp,
                                hoverGroup = colFadeHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                                modifier = Modifier.onGloballyPositioned { coords ->
                                    colFadeCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                                },
                            ) { tint, active ->
                                SpatialEdgeFadeGlyph(tint = tint, size = 18.dp, active = active)
                            }
                        }
                        if (!queuePopoverOpen && !playlistPickerOpen && !effectsPanelOpen) {
                            if (!colEffectCenterXPx.isNaN()) {
                                SpatialDwellTooltipPill(
                                    label = "效果",
                                    group = colEffectHoverGroup,
                                    anchorCenterXPx = colEffectCenterXPx - flankRootLeftPx,
                                    topOffsetDp = (-43).dp,
                                )
                            }
                            if (!colPosterTintCenterXPx.isNaN()) {
                                SpatialDwellTooltipPill(
                                    label = "海报聚焦叠色",
                                    group = colPosterTintHoverGroup,
                                    anchorCenterXPx = colPosterTintCenterXPx - flankRootLeftPx,
                                    topOffsetDp = (-43).dp,
                                )
                            }
                            if (!colFadeCenterXPx.isNaN()) {
                                SpatialDwellTooltipPill(
                                    label = "边缘渐隐",
                                    group = colFadeHoverGroup,
                                    anchorCenterXPx = colFadeCenterXPx - flankRootLeftPx,
                                    topOffsetDp = (-43).dp,
                                )
                            }
                        }
                    }
                }
            }
        }
        }

        // Invisible zero-draw outside-tap catcher for Home Settings modal (no full-window dark sheet!).
        if (!isCollectionMode && settingsModalOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zOffset { 18.dp.toPx() }
                    .xrOutsideDismissTap { settingsModalOpen = false },
            )
        }

        // Forward-floating compact opaque Home Settings card strictly above peak tiles & popovers.
        AnimatedVisibility(
            visible = !isCollectionMode && settingsModalOpen,
            enter = fadeIn(animationSpec = composeTween(180)),
            exit = fadeOut(animationSpec = composeTween(150)),
            modifier = Modifier
                .align(Alignment.Center)
                .zOffset { 22.dp.toPx() },
        ) {
            HomeSettingsSpatialModal(
                state = state,
                onOpenQrLogin = { platform ->
                    settingsModalOpen = false
                    onOpenQrLogin(platform)
                },
                onResetWallPan = {
                    homeIcePhysics.snapTo(Offset.Zero)
                    collectionIcePhysics.snapTo(Offset.Zero)
                },
                onDismiss = { settingsModalOpen = false },
            )
        }

        // Invisible zero-draw outside-tap catcher for Web Login modal (no full-window dark sheet!).
        if (state.qrLoginState.visible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zOffset { 20.dp.toPx() }
                    .xrOutsideDismissTap { onCloseQrLogin() },
            )
        }

        // Forward-floating compact opaque Web Login card strictly above peak tiles & popovers.
        AnimatedVisibility(
            visible = state.qrLoginState.visible,
            enter = fadeIn(animationSpec = composeTween(200)),
            exit = fadeOut(animationSpec = composeTween(180)),
            modifier = Modifier
                .align(Alignment.Center)
                .zOffset { 24.dp.toPx() },
        ) {
            QrLoginSpatialModal(
                qrState = state.qrLoginState,
                onSwitchPlatform = onSwitchPlatformQr,
                onRefreshQr = { onSwitchPlatformQr(state.qrLoginState.platform) },
                onSubmitManualCookie = { cookie ->
                    onSubmitManualCookie(state.qrLoginState.platform, cookie)
                },
                onDismiss = onCloseQrLogin,
                availablePlatforms = availableLoginPlatforms,
                modifier = Modifier.xrConsumePanelBackgroundTap(),
            )
        }
    }
}

internal data class VisibleTileCandidate(
    val cellUid: Long,
    val shapeKey: Int,
    val col: Int,
    val row: Int,
    val slotIndex: Int,
)

/**
 * Pure JVM-testable shape-keyed pool allocator for the infinite Bravais lattice.
 * Keeps visible tiles pinned to their exact pool index across pan steps (zero key churn,
 * zero bitmap reload, zero hover drop), while recycling off-screen slots in-place so only
 * ~38-48 tiles stay mounted instead of 144!
 */
internal class BravaisShapePool {
    private val activeByCell = HashMap<Long, Pair<Int, Int>>() // cellUid -> (shapeKey, poolIdx)
    private val maxAllocatedByShape = HashMap<Int, Int>()
    private val freeByShape = HashMap<Int, java.util.PriorityQueue<Int>>()

    fun assign(candidates: List<VisibleTileCandidate>): IntArray {
        val surviving = HashSet<Long>(candidates.size * 2)
        for (c in candidates) surviving.add(c.cellUid)

        val it = activeByCell.entries.iterator()
        while (it.hasNext()) {
            val entry = it.next()
            if (entry.key !in surviving) {
                val (shapeKey, idx) = entry.value
                freeByShape.getOrPut(shapeKey) { java.util.PriorityQueue() }.add(idx)
                it.remove()
            }
        }

        val out = IntArray(candidates.size)
        for (i in candidates.indices) {
            val c = candidates[i]
            val existing = activeByCell[c.cellUid]
            val poolIdx = if (existing != null && existing.first == c.shapeKey) {
                existing.second
            } else {
                val freeQ = freeByShape[c.shapeKey]
                val allocated = if (freeQ != null && freeQ.isNotEmpty()) {
                    freeQ.poll()!!
                } else {
                    val cur = maxAllocatedByShape[c.shapeKey] ?: 0
                    maxAllocatedByShape[c.shapeKey] = cur + 1
                    cur
                }
                activeByCell[c.cellUid] = c.shapeKey to allocated
                allocated
            }
            out[i] = poolIdx
        }
        return out
    }

    fun activeCount(): Int = activeByCell.size
    fun totalCapacity(): Int = maxAllocatedByShape.values.sum()
}

private fun packLatticeCellUid(col: Int, row: Int, slotIndex: Int): Long {
    val c = (col.toLong() and 0xFFFFFFFL)
    val r = (row.toLong() and 0xFFFFFFFL)
    val s = (slotIndex.toLong() and 0xFFL)
    return (c shl 36) or (r shl 8) or s
}

/**
 * High-performance infinite Bravais tile field:
 * - Visible-only shape-keyed pool (`~38-46` mounted tiles instead of `144`).
 * - Single parent GPU sub-step pan `Box` moves at 90 Hz with ZERO child relayouts.
 * - Dome Z quantized to `18.dp` steps; horizontal edge fade quantized to `6.dp` steps
 *   with cached `Brush.linearGradient` instances (zero per-frame allocations).
 */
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

@Composable
private fun BravaisLatticeTilesLayer(
    isCollectionMode: Boolean,
    displayMode: BravaisDisplayMode,
    modeTag: String,
    isWaiting: Boolean,
    isActivelyPanningState: State<Boolean>,
    displayItems: List<BravaisDisplayItem>,
    viewportW: Dp,
    viewportH: Dp,
    bleedPx: Float,
    safeLeft: Dp,
    safeTop: Dp,
    safeRight: Dp,
    safeBottom: Dp,
    hitSafeTop: Dp,
    hitSafeBottom: Dp,
    chromeModalBlocking: Boolean,
    tiltDeg: Float,
    panState: State<Offset>,
    seamWidthDpState: State<Float>,
    entranceProgressState: State<Float>,
    isDaylight: Boolean = false,
) {
    val density = LocalDensity.current
    val cullStepPx = with(density) { CullStep.toPx() }.coerceAtLeast(1f)
    val fadeStepPx = with(density) { 6.dp.toPx() }.coerceAtLeast(1f)
    val viewportWPx = with(density) { viewportW.toPx() }
    val viewportHPx = with(density) { viewportH.toPx() }
    val safeLeftPx = with(density) { safeLeft.toPx() }
    val safeRightPx = with(density) { safeRight.toPx() }
    val safeTopPx = with(density) { safeTop.toPx() }
    val safeBottomPx = with(density) { safeBottom.toPx() }
    val hitSafeTopPx = with(density) { hitSafeTop.toPx() }
    val hitSafeBottomPx = with(density) { hitSafeBottom.toPx() }
    val isFeathered = displayMode == BravaisDisplayMode.FEATHERED_BORDERLESS
    val activeEdgeLeftPx: Float
    val activeEdgeRightPx: Float
    val activeFadeWidthPx: Float
    val activeEdgeTopPx: Float
    val activeEdgeBottomPx: Float
    val activeFadeHeightPx: Float
    if (isFeathered) {
        activeEdgeLeftPx = with(density) { HorizontalFadeEdgeInsetDp.toPx() }
        activeEdgeRightPx = (viewportWPx - activeEdgeLeftPx).coerceAtLeast(activeEdgeLeftPx + 1f)
        activeFadeWidthPx = with(density) { HorizontalFadeWidthDp.toPx() }
        activeEdgeTopPx = safeTopPx + with(density) { VerticalFadeEdgeInsetDp.toPx() }
        activeEdgeBottomPx = (safeBottomPx - with(density) { VerticalFadeEdgeInsetDp.toPx() }).coerceAtLeast(activeEdgeTopPx + 1f)
        activeFadeHeightPx = with(density) { VerticalFadeWidthDp.toPx() }
    } else {
        activeEdgeLeftPx = safeLeftPx
        activeEdgeRightPx = safeRightPx.coerceAtLeast(activeEdgeLeftPx + 1f)
        activeFadeWidthPx = with(density) { 1.5.dp.toPx() }
        activeEdgeTopPx = safeTopPx
        activeEdgeBottomPx = safeBottomPx.coerceAtLeast(activeEdgeTopPx + 1f)
        activeFadeHeightPx = with(density) { 1.5.dp.toPx() }
    }
    val marginPx = with(density) { TileHoverMargin.toPx() }
    val centerXPx = viewportWPx * 0.5f
    val centerYPx = (safeTopPx + safeBottomPx) * 0.5f
    val rippleRadiusXPx = (viewportWPx * 0.54f).coerceAtLeast(1f)
    val rippleRadiusYPx = (viewportHPx * 0.58f).coerceAtLeast(1f)
    val peakCrestPx = with(density) { ENTRANCE_WAVE_PEAK_CREST_DP.dp.toPx() }

    val stepPair by remember(panState, cullStepPx) {
        derivedStateOf {
            val p = panState.value
            kotlin.math.round(p.x / cullStepPx).toInt() to kotlin.math.round(p.y / cullStepPx).toInt()
        }
    }
    val fadePanState = remember(panState, fadeStepPx) {
        derivedStateOf {
            val p = panState.value
            Offset(
                x = kotlin.math.round(p.x / fadeStepPx) * fadeStepPx,
                y = kotlin.math.round(p.y / fadeStepPx) * fadeStepPx,
            )
        }
    }

    val anchorPanXDp = CullStep * stepPair.first
    val anchorPanYDp = CullStep * stepPair.second
    val anchorPanXPx = with(density) { anchorPanXDp.toPx() }
    val anchorPanYPx = with(density) { anchorPanYDp.toPx() }
    val centerWorldX = viewportW / 2
    val centerWorldY = viewportH / 2
    val halfSeamShiftDp = if (isCollectionMode) CollectionSeamFullWidth / 2 + TileHoverMargin else 0.dp
    val collapseOverscanDp = if (isCollectionMode) 96.dp else 0.dp
    val tiltRad = Math.toRadians(abs(tiltDeg).toDouble())
    val tiltSearchPadDp = if (abs(tiltDeg) > 0.1f) {
        ((viewportW.value * 0.55f + viewportH.value * 0.55f) * sin(tiltRad).toFloat()).dp + 56.dp
    } else {
        0.dp
    }

    val visLeftScreen = -LatticeOverscanX - collapseOverscanDp - tiltSearchPadDp
    val visRightScreen = viewportW + LatticeOverscanX + collapseOverscanDp + tiltSearchPadDp
    val visTopScreen = safeTop - LatticeOverscanY - tiltSearchPadDp
    val visBottomScreen = safeBottom + LatticeOverscanY + tiltSearchPadDp

    val visLeftLocal = visLeftScreen - (centerWorldX + anchorPanXDp)
    val visRightLocal = visRightScreen - (centerWorldX + anchorPanXDp)
    val visTopLocal = visTopScreen - (centerWorldY + anchorPanYDp)
    val visBottomLocal = visBottomScreen - (centerWorldY + anchorPanYDp)

    val colMin = floor(((visLeftLocal - halfSeamShiftDp) / BlockPitchW).toDouble()).toInt()
    val colMax = floor(((visRightLocal + halfSeamShiftDp) / BlockPitchW).toDouble()).toInt()
    val rowMin = floor((visTopLocal / BlockPitchH).toDouble()).toInt()
    val rowMax = floor((visBottomLocal / BlockPitchH).toDouble()).toInt()

    val pivotXPx = viewportWPx * 0.5f
    val pivotYPx = viewportHPx * 0.5f
    val cullLeftDp = -88f - collapseOverscanDp.value
    val cullRightDp = viewportW.value + 88f + collapseOverscanDp.value
    val cullTopDp = safeTop.value - 88f
    val cullBottomDp = safeBottom.value + 88f
    val invDensity = if (density.density > 0f) 1f / density.density else 1f
    val activeHGateLeftDp = (activeEdgeLeftPx + activeFadeWidthPx) * invDensity + 52f
    val activeHGateRightDp = (activeEdgeRightPx - activeFadeWidthPx) * invDensity - 52f
    val activeVGateTopDp = (activeEdgeTopPx + activeFadeHeightPx) * invDensity + 52f
    val activeVGateBottomDp = (activeEdgeBottomPx - activeFadeHeightPx) * invDensity - 52f

    val shapePool = remember(modeTag) { BravaisShapePool() }
    val assignedVisible = remember(
        stepPair,
        isCollectionMode,
        viewportW,
        viewportH,
        safeTop,
        safeBottom,
        tiltDeg,
        shapePool,
    ) {
        val candidates = ArrayList<VisibleTileCandidate>(56)
        for (row in rowMin..rowMax) {
            for (col in colMin..colMax) {
                val template = BravaisTemplates[selectBlockTemplateIndex(col, row, BravaisTemplates.size)]
                val wingShift = when {
                    !isCollectionMode -> 0.dp
                    col < 0 -> -halfSeamShiftDp
                    else -> halfSeamShiftDp
                }
                val blockWorldX = centerWorldX + BlockPitchW * col + wingShift
                val blockWorldY = centerWorldY + BlockPitchH * row

                template.forEachIndexed { slotIndex, slot ->
                    val shapeKey = (slot.cols shl 8) or slot.rows
                    val style = SlotStyleCache[shapeKey] ?: return@forEachIndexed
                    val tileWorldX = blockWorldX + CellPitch * slot.x
                    val tileWorldY = blockWorldY + CellPitch * slot.y
                    val rotBounds = computeRotatedTileScreenBounds(
                        tileLeft = (tileWorldX + anchorPanXDp).value,
                        tileTop = (tileWorldY + anchorPanYDp).value,
                        tileWidth = style.outerW.value,
                        tileHeight = style.outerH.value,
                        pivotX = centerWorldX.value,
                        pivotY = centerWorldY.value,
                        tiltDeg = tiltDeg,
                    )
                    if (rotBounds.maxX >= cullLeftDp &&
                        rotBounds.minX <= cullRightDp &&
                        rotBounds.maxY >= cullTopDp &&
                        rotBounds.minY <= cullBottomDp
                    ) {
                        candidates.add(
                            VisibleTileCandidate(
                                cellUid = packLatticeCellUid(col, row, slotIndex),
                                shapeKey = shapeKey,
                                col = col,
                                row = row,
                                slotIndex = slotIndex,
                            ),
                        )
                    }
                }
            }
        }
        val poolIds = shapePool.assign(candidates)
        candidates to poolIds
    }

    // SINGLE parent GPU sub-step pan node: moves ALL ~42 visible tiles together at 90 Hz
    // without touching any child LayoutNode's placement or re-triggering onPlaced()!
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zOffset { 0f }
            .offset {
                val p = panState.value
                IntOffset(
                    x = (p.x - anchorPanXPx).roundToInt(),
                    y = (p.y - anchorPanYPx).roundToInt(),
                )
            },
    ) {
        val (candidates, poolIds) = assignedVisible
        for (i in candidates.indices) {
            val cand = candidates[i]
            val poolIdx = poolIds[i]
            val style = SlotStyleCache[cand.shapeKey] ?: continue
            val slot = BravaisTemplates[selectBlockTemplateIndex(cand.col, cand.row, BravaisTemplates.size)][cand.slotIndex]
            val wingShift = when {
                !isCollectionMode -> 0.dp
                cand.col < 0 -> -halfSeamShiftDp
                else -> halfSeamShiftDp
            }
            val wingSign = when {
                !isCollectionMode -> 0f
                cand.col < 0 -> -1f
                else -> 1f
            }
            val tileWorldX = centerWorldX + BlockPitchW * cand.col + wingShift + CellPitch * slot.x
            val tileWorldY = centerWorldY + BlockPitchH * cand.row + CellPitch * slot.y
            val tileW = style.outerW
            val tileH = style.outerH
            val rotBounds = computeRotatedTileScreenBounds(
                tileLeft = (tileWorldX + anchorPanXDp).value,
                tileTop = (tileWorldY + anchorPanYDp).value,
                tileWidth = tileW.value,
                tileHeight = tileH.value,
                pivotX = centerWorldX.value,
                pivotY = centerWorldY.value,
                tiltDeg = tiltDeg,
            )
            // Widen mask eligibility during collection wing reflow so newly exposed edge tiles fade smoothly.
            val edgeReflowPadDp = if (isCollectionMode) 90f else 0f
            val needsEdgeFadeMask =
                rotBounds.minX < activeHGateLeftDp + edgeReflowPadDp ||
                    rotBounds.maxX > activeHGateRightDp - edgeReflowPadDp ||
                    rotBounds.minY < activeVGateTopDp ||
                    rotBounds.maxY > activeVGateBottomDp

            key("$modeTag:${cand.shapeKey}:$poolIdx") {
                val tileWorldXPx = with(density) { tileWorldX.toPx() }
                val tileWorldYPx = with(density) { tileWorldY.toPx() }
                val outerWPx = with(density) { tileW.toPx() }
                val outerHPx = with(density) { tileH.toPx() }
                val innerWPx = with(density) { style.innerW.toPx() }
                val innerHPx = with(density) { style.innerH.toPx() }
                val staticX = (bleedPx + tileWorldXPx + anchorPanXPx).roundToInt()
                val staticY = (bleedPx + tileWorldYPx + anchorPanYPx).roundToInt()
                val placementOffsetMod = remember(staticX, staticY, wingSign, seamWidthDpState, density) {
                    if (wingSign == 0f) {
                        Modifier.offset { IntOffset(staticX, staticY) }
                    } else {
                        Modifier.offset {
                            val wingDeltaPx = with(density) {
                                ((seamWidthDpState.value - CollectionSeamFullWidth.value) * 0.5f).dp.toPx()
                            } * wingSign
                            IntOffset((staticX + wingDeltaPx).roundToInt(), staticY)
                        }
                    }
                }
                val itemIdx = if (displayItems.isEmpty()) -1 else mapToroidalItemIndex(cand.col, cand.row, cand.slotIndex, displayItems.size)
                val isCurrentTrack = if (itemIdx >= 0) displayItems[itemIdx].isCurrentTrack else false
                val baseTierZDp = style.baseTierZDp
                val rDx = (tileWorldXPx + anchorPanXPx + outerWPx * 0.5f - centerXPx) / rippleRadiusXPx
                val rDy = (tileWorldYPx + anchorPanYPx + outerHPx * 0.5f - centerYPx) / rippleRadiusYPx
                val tileRadialNorm = kotlin.math.sqrt(rDx * rDx + rDy * rDy)
                val depthZMod = remember(
                    isCurrentTrack,
                    baseTierZDp,
                    entranceProgressState,
                    tileRadialNorm,
                    peakCrestPx,
                ) {
                    Modifier.zOffset {
                        val activeBoost = if (isCurrentTrack) 4f else 0f
                        val restingZPx = (baseTierZDp + activeBoost).dp.toPx()
                        val ep = entranceProgressState.value
                        if (ep >= 0.999f) {
                            restingZPx
                        } else {
                            val u = computeTileRippleLocalU(ep, tileRadialNorm)
                            computeRippleTileZOffsetPx(u, restingZPx, peakCrestPx)
                        }
                    }
                }
                val fadeSpanProvider: (() -> CombinedTileFadeSpan)? = if (needsEdgeFadeMask) {
                    remember(
                        tileWorldXPx,
                        tileWorldYPx,
                        marginPx,
                        innerWPx,
                        innerHPx,
                        activeEdgeLeftPx,
                        activeEdgeRightPx,
                        activeFadeWidthPx,
                        activeEdgeTopPx,
                        activeEdgeBottomPx,
                        activeFadeHeightPx,
                        pivotXPx,
                        pivotYPx,
                        tiltDeg,
                        fadePanState,
                        wingSign,
                        seamWidthDpState,
                        density,
                    ) {
                        {
                            val p = fadePanState.value
                            val wingDeltaPx = if (wingSign == 0f) 0f else {
                                with(density) { ((seamWidthDpState.value - CollectionSeamFullWidth.value) * 0.5f).dp.toPx() } * wingSign
                            }
                            val leftPx = tileWorldXPx + wingDeltaPx + marginPx + p.x
                            val topPx = tileWorldYPx + marginPx + p.y
                            CombinedTileFadeSpan(
                                h = computeTileHorizontalFadeSpan(
                                    tileLeftPx = leftPx,
                                    tileTopPx = topPx,
                                    tileWidthPx = innerWPx,
                                    tileHeightPx = innerHPx,
                                    edgeLeftPx = activeEdgeLeftPx,
                                    edgeRightPx = activeEdgeRightPx,
                                    fadeWidthPx = activeFadeWidthPx,
                                    pivotXPx = pivotXPx,
                                    pivotYPx = pivotYPx,
                                    tiltDeg = tiltDeg,
                                ),
                                v = computeTileVerticalFadeSpan(
                                    tileLeftPx = leftPx,
                                    tileTopPx = topPx,
                                    tileWidthPx = innerWPx,
                                    tileHeightPx = innerHPx,
                                    edgeTopPx = activeEdgeTopPx,
                                    edgeBottomPx = activeEdgeBottomPx,
                                    fadeHeightPx = activeFadeHeightPx,
                                    pivotXPx = pivotXPx,
                                    pivotYPx = pivotYPx,
                                    tiltDeg = tiltDeg,
                                ),
                            )
                        }
                    }
                } else {
                    null
                }

                if (displayItems.isEmpty()) {
                    val emptyTileTone = if (isDaylight) {
                        when (posMod(cand.col + cand.row + cand.slotIndex, 3)) {
                            0 -> Color(0xFFEAECEF)
                            1 -> Color(0xFFE2E6EC)
                            else -> Color(0xFFDCE1E9)
                        }
                    } else {
                        when (posMod(cand.col + cand.row + cand.slotIndex, 3)) {
                            0 -> Color(0xFF1E1F25)
                            1 -> Color(0xFF18191F)
                            else -> Color(0xFF14151A)
                        }
                    }
                    Box(
                        modifier = placementOffsetMod
                            .size(width = tileW, height = tileH)
                            .then(depthZMod),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = style.innerW, height = style.innerH)
                                .graphicsLayer {
                                    val ep = entranceProgressState.value
                                    if (ep < 0.999f) {
                                        val u = computeTileRippleLocalU(ep, tileRadialNorm)
                                        alpha = computeRippleTileAlpha(u)
                                        val sc = computeRippleTileScale(u)
                                        scaleX = sc
                                        scaleY = sc
                                    } else {
                                        alpha = 1f
                                        scaleX = 1f
                                        scaleY = 1f
                                    }
                                }
                                .optimizedEdgeFadeMask(fadeSpanProvider)
                                .background(
                                    if (isWaiting) {
                                        if (isDaylight) Color(0xFFE6E9EF) else SkeletonPosterBg
                                    } else {
                                        emptyTileTone
                                    },
                                )
                                .border(
                                    0.5.dp,
                                    if (isDaylight) Color(0xFFCBD2DC) else Color(0x16FFFFFF),
                                    RectangleShape,
                                ),
                        )
                    }
                } else {
                    BravaisMosaicTile(
                        style = style,
                        item = displayItems[itemIdx],
                        placementOffsetMod = placementOffsetMod,
                        depthZMod = depthZMod,
                        fadeSpanProvider = fadeSpanProvider,
                        entranceProgressState = entranceProgressState,
                        tileRadialNorm = tileRadialNorm,
                        tileWorldYPx = tileWorldYPx,
                        outerHPx = outerHPx,
                        panState = panState,
                        hitSafeTopPx = hitSafeTopPx,
                        hitSafeBottomPx = hitSafeBottomPx,
                        chromeModalBlocking = chromeModalBlocking,
                        isDaylight = isDaylight,
                    )
                }
            }
        }
    }
}

@Composable
private fun SpatialIconToggleCircle(
    enabled: Boolean,
    onToggle: () -> Unit,
    size: Dp = 34.dp,
    hoverGroup: SpatialHoverEffectGroup? = null,
    modifier: Modifier = Modifier,
    content: @Composable (tint: Color, active: Boolean) -> Unit,
) {
    val tint = if (enabled) GlassCyanInk else GlassInkSecondary
    SpatialHoverBackingBox(
        onClick = onToggle,
        active = enabled,
        activeFill = GlassCyanFill,
        hoverGroup = hoverGroup,
        modifier = modifier.size(size),
    ) {
        content(tint, enabled)
    }
}

@Composable
private fun FloatingBravaisTopBar(
    enabledSources: List<MusicSourceType>,
    currentSource: MusicSourceType,
    currentCategory: ExploreCategory,
    posterTintEnabled: Boolean,
    fadeEnabled: Boolean,
    showTooltips: Boolean = true,
    searchQuery: String,
    showWebLogin: Boolean,
    accountLoggedIn: Boolean,
    accountNickname: String,
    onSelectSource: (MusicSourceType) -> Unit,
    onSelectCategory: (ExploreCategory) -> Unit,
    onTogglePosterTint: () -> Unit,
    onToggleFade: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onOpenWebLogin: () -> Unit,
    onRefreshExplore: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    playlistPickerOpen: Boolean = false,
    onOpenCustomPlaylistPicker: () -> Unit = {},
) {
    val chrome = LocalFoliaChromePalette.current
    val loginLabel = if (accountLoggedIn && accountNickname.isNotBlank()) {
        accountNickname
    } else {
        "登录"
    }
    val showNewPlaylistAction = currentCategory == ExploreCategory.MY_PLAYLISTS ||
        currentCategory == ExploreCategory.PINNED ||
        currentCategory == ExploreCategory.LIKED
    val visibleSources = remember(enabledSources, currentSource) {
        val base = enabledSources.ifEmpty {
            listOf(
                MusicSourceType.QQ_MUSIC,
                MusicSourceType.KUGOU_MUSIC,
                MusicSourceType.LOCAL_DEVICE,
            )
        }
        if (currentSource in base) base else base + currentSource
    }

    val posterTintHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
    val fadeHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
    val themeHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
    val settingsHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
    var topBarRootLeftPx by remember { mutableFloatStateOf(0f) }
    var posterTintCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
    var fadeCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
    var themeCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
    var settingsCenterXPx by remember { mutableFloatStateOf(Float.NaN) }

    Box(
        modifier = modifier.onGloballyPositioned { coords ->
            topBarRootLeftPx = coords.positionInRoot().x
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .liquidGlassBubble(shape = TopBarShape)
                .padding(horizontal = 13.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
        // Left: Folia Space 3D logo + dynamically enabled source selector tabs.
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(id = currentFoliaLogoResId()),
                contentDescription = "Folia Space",
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(6.dp)),
            )
            Spacer(modifier = Modifier.width(6.dp))
            visibleSources.forEach { source ->
                MinimalTopBarTab(
                    label = source.shortLabel,
                    selected = currentSource == source,
                    accentColor = GlassInkPrimary,
                    onClick = { onSelectSource(source) },
                )
            }
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(20.dp)
                .background(GlassDivider),
        )

        // Center: Category tabs (推荐 / 榜单 / 每日 / 喜欢 / 已钉 / 最近 / 我的 / 漫游).
        Row(
            modifier = Modifier
                .weight(1f, fill = false)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ExploreCategory.entries.forEach { category ->
                MinimalTopBarTab(
                    label = category.shortTabLabel(),
                    selected = currentCategory == category,
                    accentColor = GlassCyanInk,
                    onClick = { onSelectCategory(category) },
                )
            }
        }

        // Right: (+ 歌单 on library tabs) + Dual toggles (海报聚焦叠色 · 边缘渐隐) + SearchField + Web Login + Refresh + Settings.
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showNewPlaylistAction) {
                SpatialHoverBackingRow(
                    onClick = onOpenCustomPlaylistPicker,
                    active = playlistPickerOpen,
                    activeFill = GlassCyanFill,
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.height(34.dp),
                ) {
                    FolderPlusGlyph(tint = GlassCyanInk, size = 12.5.dp)
                    Text(
                        text = "+ 歌单",
                        style = PicoTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = GlassCyanInk,
                        maxLines = 1,
                    )
                }
            }

            SpatialIconToggleCircle(
                enabled = posterTintEnabled,
                onToggle = onTogglePosterTint,
                size = 34.dp,
                hoverGroup = posterTintHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                modifier = Modifier.onGloballyPositioned { coords ->
                    posterTintCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                },
            ) { tint, active ->
                SpatialPosterFocusTintGlyph(tint = tint, size = 16.dp, active = active)
            }
            SpatialIconToggleCircle(
                enabled = fadeEnabled,
                onToggle = onToggleFade,
                size = 34.dp,
                hoverGroup = fadeHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                modifier = Modifier.onGloballyPositioned { coords ->
                    fadeCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                },
            ) { tint, active ->
                SpatialEdgeFadeGlyph(tint = tint, size = 18.dp, active = active)
            }

            CompactTopBarSearchPill(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                onSearchSubmit = onSearchSubmit,
                modifier = Modifier.width(124.dp),
            )

            if (showWebLogin) {
                SpatialHoverBackingRow(
                    onClick = onOpenWebLogin,
                    active = false,
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                    modifier = Modifier
                        .widthIn(min = 50.dp, max = 116.dp)
                        .height(34.dp),
                ) {
                    if (accountLoggedIn) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(GlassCyanDot),
                        )
                    }
                    Text(
                        text = loginLabel,
                        style = PicoTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = if (accountLoggedIn) GlassInkPrimary else GlassCyanInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            SpatialHoverBackingRow(
                onClick = onRefreshExplore,
                contentPadding = PaddingValues(horizontal = 9.dp),
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.height(34.dp),
            ) {
                Text(
                    text = "↻ 换一批",
                    style = PicoTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = GlassInkPrimary,
                    maxLines = 1,
                )
            }

            SpatialHoverBackingBox(
                onClick = { SpatialPlayerRepository.toggleChromeThemeMode() },
                hoverGroup = themeHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                modifier = Modifier
                    .size(34.dp)
                    .onGloballyPositioned { coords ->
                        themeCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                    },
            ) {
                ThemeSunMoonGlyph(
                    isDark = chrome.isDark,
                    tint = GlassInkPrimary,
                    size = 15.5.dp,
                )
            }

            SpatialHoverBackingBox(
                onClick = onOpenSettings,
                hoverGroup = settingsHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                modifier = Modifier
                    .size(34.dp)
                    .onGloballyPositioned { coords ->
                        settingsCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                    },
            ) {
                SettingsGearGlyph(tint = GlassInkPrimary, size = 16.dp)
            }
        }
        }

        if (showTooltips) {
            if (!posterTintCenterXPx.isNaN()) {
                SpatialDwellTooltipPill(
                    label = "海报聚焦叠色",
                    group = posterTintHoverGroup,
                    anchorCenterXPx = posterTintCenterXPx - topBarRootLeftPx,
                    placementBelow = true,
                    topOffsetDp = 52.dp,
                    zOffsetDp = 16.dp,
                )
            }
            if (!fadeCenterXPx.isNaN()) {
                SpatialDwellTooltipPill(
                    label = "边缘渐隐",
                    group = fadeHoverGroup,
                    anchorCenterXPx = fadeCenterXPx - topBarRootLeftPx,
                    placementBelow = true,
                    topOffsetDp = 52.dp,
                    zOffsetDp = 16.dp,
                )
            }
            if (!themeCenterXPx.isNaN()) {
                SpatialDwellTooltipPill(
                    label = if (chrome.isDark) "浅色主题" else "深色主题",
                    group = themeHoverGroup,
                    anchorCenterXPx = themeCenterXPx - topBarRootLeftPx,
                    placementBelow = true,
                    topOffsetDp = 52.dp,
                    zOffsetDp = 16.dp,
                )
            }
            if (!settingsCenterXPx.isNaN()) {
                SpatialDwellTooltipPill(
                    label = "设置",
                    group = settingsHoverGroup,
                    anchorCenterXPx = settingsCenterXPx - topBarRootLeftPx,
                    placementBelow = true,
                    topOffsetDp = 52.dp,
                    zOffsetDp = 16.dp,
                )
            }
        }
    }
}

/**
 * Compact 34.dp-tall pill search input aligned 1:1 in height with all sibling top-bar buttons
 * (SpatialUI's default SearchField enforces a 48.dp minimum height).
 */
@Composable
private fun CompactTopBarSearchPill(
    value: String,
    onValueChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(if (isFocused) GlassChipActiveFill else GlassInputBg)
            .border(
                width = if (isFocused) 0.85.dp else 0.dp,
                color = if (isFocused) GlassCyanBorder else Color.Transparent,
                shape = CircleShape,
            )
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SearchMagnifierGlyph(
            tint = if (isFocused) GlassCyanInk else GlassInkSecondary,
            size = 13.5.dp,
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = PicoTheme.typography.bodySmall.copy(
                color = GlassInkPrimary,
                fontSize = 12.sp,
            ),
            cursorBrush = SolidColor(GlassCyanInk),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
            modifier = Modifier
                .weight(1f)
                .onFocusChanged { isFocused = it.isFocused },
        )
        if (value.isNotEmpty()) {
            Text(
                text = "✕",
                style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                color = GlassInkSecondary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onValueChange("") }
                    .padding(horizontal = 3.dp, vertical = 1.dp),
            )
        }
    }
}

@Composable
private fun MinimalTopBarTab(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) GlassChipActiveFill else Color.Transparent, CircleShape)
            .spatialHoverEffect()
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = PicoTheme.typography.labelSmall.copy(
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) GlassInkPrimary else GlassInkSecondary,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .width(if (selected) 16.dp else 0.dp)
                .height(1.5.dp)
                .background(if (selected) accentColor else Color.Transparent),
        )
    }
}

@Composable
private fun QuickSearchHitsStrip(
    results: List<TrackItem>,
    currentTrackId: String?,
    isPlaying: Boolean,
    onPlayTrack: (TrackItem) -> Unit,
    onClearSearch: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .height(48.dp)
                .liquidGlassBubble(shape = CircleShape)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "单曲命中 · ${results.size}",
                    style = PicoTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = GlassAmberInk,
                    maxLines = 1,
                )
                Text(
                    text = "✕",
                    style = PicoTheme.typography.labelSmall,
                    color = GlassInkSecondary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onClearSearch)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
        }

        results.take(18).forEach { track ->
            val isCurrent = track.id == currentTrackId
            Row(
                modifier = Modifier
                    .widthIn(min = 186.dp, max = 250.dp)
                    .height(48.dp)
                    .liquidGlassBubble(shape = CircleShape)
                    .then(
                        if (isCurrent) Modifier.background(GlassAmberFill, CircleShape)
                        else Modifier,
                    )
                    .spatialHoverEffect()
                    .clickable { onPlayTrack(track) }
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SpatialCoverImage(
                    url = track.coverUrl,
                    accentColorHex = track.paletteHint.accentHex,
                    contentDescription = track.title,
                    cornerRadius = 12.dp,
                    modifier = Modifier.size(34.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = if (isCurrent && isPlaying) "♪ ${track.title}" else track.title,
                        style = PicoTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = if (isCurrent) GlassAmberInk else GlassInkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artist,
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                        color = GlassInkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = formatTrackTime(track.durationMs),
                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                    color = GlassInkSecondary,
                )
            }
        }
    }
}

/**
 * Breakthrough 3-node zero-outer-gap Bravais tile (`v0.9.1`):
 * - Outer slot (`outerW × outerH`) touches neighbors seamlessly at 0.dp spacing with NO clip.
 * - Plane 1 collapses 11 Compose LayoutNodes/Texts/Clips into ONE leaf `Spacer` drawing a
 *   pre-baked immutable `HARDWARE` `ImageBitmap` from `BravaisTileTextureCache`.
 * - Active pan/fling swaps edge-band `DstIn` offscreen FBOs to zero-cost `SpaceRenderNode` alpha,
 *   snapping back to exact pixel-aligned `DstIn` gradient fade once settled at rest.
 * - Plane 2 preserves the exact coplanar `expandedW × expandedH` delayed white inner-glow rim.
 */
private var hasPlayedInitialAppEntrance = false
private var lastConsumedStageReturnNonce = 0
private const val ENTRANCE_WAVE_PEAK_CREST_DP = 56f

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

    float3 haloRgb = mix(float3(0.90, 0.95, 1.0), uAccent, 0.34);
    float t = clamp(d / max(uMaxExtent, 1.0), 0.0, 1.0);
    float steepness = max(uMaxExtent / max(uGlowWidth, 1.0), 1.0);
    float envelope = pow(1.0 - t, 2.6);
    float fastCore = 1.0 / (1.0 + steepness * t);
    float glowA = 0.36 * envelope * fastCore * uStrength;

    float sillOuter = (1.0 - smoothstep(0.0, 1.25, d)) * 0.26 * uStrength;
    float a = clamp(glowA + sillOuter, 0.0, 1.0);
    return half4(half3(haloRgb * a), half(a));
}
"""

/**
 * Lightweight rest-only `SpatialHoverEffect` overlay mounted over [BravaisIceSkateWall] ONLY
 * after 320 ms of complete stillness. Draws 0 pixels at rest (`alpha = 0f` on BOTH Plane 1 and
 * Plane 2) so mounting/unmounting never pops, and never attaches `clickable` so drag/fling/scroll
 * stays owned exclusively by the unified `<0.01ms` pointer surface.
 */
@Composable
private fun BravaisIceSkateRestHoverOverlay(
    modeTag: String,
    items: List<BravaisIceSkateItem>,
    fastTable: BravaisFastTileTable,
    hoverFastTable: BravaisFastTileTable = fastTable,
    isCollectionMode: Boolean,
    displayMode: BravaisDisplayMode,
    viewportW: Dp,
    viewportH: Dp,
    bleedPx: Float,
    safeLeft: Dp,
    safeTop: Dp,
    safeRight: Dp,
    safeBottom: Dp,
    hitSafeTop: Dp,
    hitSafeBottom: Dp,
    tiltDeg: Float,
    settledPan: Offset,
    seamWidthDp: Float,
    tileScale: Float = 1f,
    isDaylight: Boolean = false,
    finiteWallPlan: FiniteWallPlan? = null,
    reflowController: BravaisBlockReflowController? = null,
    expandedReflowTarget: ExpandedReflowTarget? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val densityPx = density.density
    val viewportWPx = with(density) { viewportW.toPx() }.coerceAtLeast(1f)
    val viewportHPx = with(density) { viewportH.toPx() }.coerceAtLeast(1f)
    val safeLeftPx = with(density) { safeLeft.toPx() }
    val safeRightPx = with(density) { safeRight.toPx() }
    val safeTopPx = with(density) { safeTop.toPx() }
    val safeBottomPx = with(density) { safeBottom.toPx() }
    val hitSafeTopPx = with(density) { hitSafeTop.toPx() }
    val hitSafeBottomPx = with(density) { hitSafeBottom.toPx() }
    val isFeathered = displayMode == BravaisDisplayMode.FEATHERED_BORDERLESS
    val s = tileScale.coerceIn(0.5f, 2.0f)

    val activeEdgeLeftPx: Float
    val activeEdgeRightPx: Float
    val activeFadeWidthPx: Float
    val activeEdgeTopPx: Float
    val activeEdgeBottomPx: Float
    val activeFadeHeightPx: Float
    if (isFeathered) {
        activeEdgeLeftPx = with(density) { HorizontalFadeEdgeInsetDp.toPx() }
        activeEdgeRightPx = (viewportWPx - activeEdgeLeftPx).coerceAtLeast(activeEdgeLeftPx + 1f)
        activeFadeWidthPx = with(density) { HorizontalFadeWidthDp.toPx() }
        activeEdgeTopPx = safeTopPx + with(density) { VerticalFadeEdgeInsetDp.toPx() }
        activeEdgeBottomPx = (safeBottomPx - with(density) { VerticalFadeEdgeInsetDp.toPx() }).coerceAtLeast(activeEdgeTopPx + 1f)
        activeFadeHeightPx = with(density) { VerticalFadeWidthDp.toPx() }
    } else {
        activeEdgeLeftPx = safeLeftPx
        activeEdgeRightPx = safeRightPx.coerceAtLeast(activeEdgeLeftPx + 1f)
        activeFadeWidthPx = with(density) { 1.5.dp.toPx() }
        activeEdgeTopPx = safeTopPx
        activeEdgeBottomPx = safeBottomPx.coerceAtLeast(activeEdgeTopPx + 1f)
        activeFadeHeightPx = with(density) { 1.5.dp.toPx() }
    }

    val cellPitchPx = ICE_SKATE_CELL_PITCH_DP * s * densityPx
    val blockPitchWPx = ICE_SKATE_BLOCK_PITCH_W_DP * s * densityPx
    val blockPitchHPx = ICE_SKATE_BLOCK_PITCH_H_DP * s * densityPx
    val marginPx = ICE_SKATE_MARGIN_DP * s * densityPx
    val halfSeamShiftPx = if (isCollectionMode) (seamWidthDp * 0.5f + ICE_SKATE_MARGIN_DP * s) * densityPx else 0f
    val pivotXPx = viewportWPx * 0.5f
    val pivotYPx = viewportHPx * 0.5f
    val centerWorldX = viewportWPx * 0.5f
    val centerWorldY = viewportHPx * 0.5f
    val restHoverZDp = ICE_SKATE_WALL_Z_DP.dp + 0.5.dp

    val bounds = remember(settledPan, viewportWPx, viewportHPx, blockPitchWPx, blockPitchHPx, halfSeamShiftPx, tiltDeg) {
        computeVisibleLatticeBounds(
            panX = settledPan.x,
            panY = settledPan.y,
            viewportWPx = viewportWPx,
            viewportHPx = viewportHPx,
            blockPitchWPx = blockPitchWPx,
            blockPitchHPx = blockPitchHPx,
            halfSeamShiftPx = halfSeamShiftPx,
            tiltDeg = tiltDeg,
            extraOverscanPx = 0f,
        )
    }

    LaunchedEffect(hoverFastTable, fastTable, items, settledPan, viewportWPx, viewportHPx, densityPx, density.fontScale, isCollectionMode, tiltDeg, s) {
        if (hoverFastTable !== fastTable) {
            hoverFastTable.prewarmInitialRing(
                context = context,
                items = items,
                panX = settledPan.x,
                panY = settledPan.y,
                viewportWPx = viewportWPx,
                viewportHPx = viewportHPx,
                density = densityPx,
                fontScale = density.fontScale,
                isCollectionMode = isCollectionMode,
                tiltDeg = tiltDeg,
                scope = scope,
                onBaked = {},
                tileScale = s,
            )
        }
        fastTable.prewarmInitialRing(
            context = context,
            items = items,
            panX = settledPan.x,
            panY = settledPan.y,
            viewportWPx = viewportWPx,
            viewportHPx = viewportHPx,
            density = densityPx,
            fontScale = density.fontScale,
            isCollectionMode = isCollectionMode,
            tiltDeg = tiltDeg,
            scope = scope,
            onBaked = {},
            tileScale = s,
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        for (row in bounds.rowMin..bounds.rowMax) {
            val blockScreenY = centerWorldY + settledPan.y + row * blockPitchHPx
            for (col in bounds.colMin..bounds.colMax) {
                val wingShiftPx = when {
                    !isCollectionMode -> 0f
                    col < 0 -> -halfSeamShiftPx
                    else -> halfSeamShiftPx
                }
                val blockScreenX = centerWorldX + settledPan.x + col * blockPitchWPx + wingShiftPx
                val template = IceSkateTemplates[selectIceSkateTemplateIndex(col, row)]
                val activeReflowCh = reflowController?.findActiveChannel(col, row)
                    ?.takeIf { it.targetExpandedSlot >= 0 }
                for (slotIndex in template.indices) {
                    // Upstream `bravais.css:46`: the pinned expanded 6×6 focus card never pops on hover.
                    if (activeReflowCh != null && activeReflowCh.targetExpandedSlot == slotIndex) continue

                    val baseSlot = template[slotIndex]
                    val slotX: Int
                    val slotY: Int
                    val slotCols: Int
                    val slotRows: Int
                    val slotShapeIdx: Int
                    if (activeReflowCh != null) {
                        slotX = activeReflowCh.toX[slotIndex].roundToInt()
                        slotY = activeReflowCh.toY[slotIndex].roundToInt()
                        slotCols = activeReflowCh.toCols[slotIndex].roundToInt()
                        slotRows = activeReflowCh.toRows[slotIndex].roundToInt()
                        slotShapeIdx = findIceSkateShapeIndex(slotCols, slotRows).takeIf { it >= 0 } ?: baseSlot.shapeIdx
                    } else {
                        slotX = baseSlot.x
                        slotY = baseSlot.y
                        slotCols = baseSlot.cols
                        slotRows = baseSlot.rows
                        slotShapeIdx = baseSlot.shapeIdx
                    }
                    val shape = IceSkateShapes[slotShapeIdx]
                    val outerWPx = shape.outerWDp * s * densityPx
                    val outerHPx = shape.outerHDp * s * densityPx
                    val innerWPx = shape.innerWDp * s * densityPx
                    val innerHPx = shape.innerHDp * s * densityPx
                    val tileLeftPx = blockScreenX + slotX * cellPitchPx
                    val tileTopPx = blockScreenY + slotY * cellPitchPx
                    val tileBotPx = tileTopPx + outerHPx
                    if (minOf(tileBotPx, hitSafeBottomPx) - maxOf(tileTopPx, hitSafeTopPx) < 14f) continue
                    if (tileLeftPx + outerWPx < safeLeftPx || tileLeftPx > safeRightPx) continue

                    val itemIdx = if (finiteWallPlan != null) {
                        finiteWallPlan.resolveItemIndex(col, row, slotIndex)
                    } else {
                        mapIceSkateItemIndex(col, row, slotIndex, items.size)
                    }
                    if (itemIdx !in items.indices) continue
                    val styleKey = (slotCols shl 8) or slotRows
                    val style = SlotStyleCache[styleKey] ?: continue

                    val scaledOuterW = style.outerW * s
                    val scaledOuterH = style.outerH * s
                    val scaledInnerW = style.innerW * s
                    val scaledInnerH = style.innerH * s
                    // Upstream `bravais.css:44-48`: expand by a FULL MosaicGap (5.4.dp) on all 4 sides
                    // so the hovered tile cleanly flush-fills the entire seam with ZERO leftover gap and ZERO white border!
                    val fullGapExpandW = scaledInnerW + MosaicGap * 2 * s
                    val fullGapExpandH = scaledInnerH + MosaicGap * 2 * s
                    val hoverScaleX = computePreReservedHoverScale(style.innerW.value, marginPerSideDp = MosaicGap.value, guardDp = 0f)
                    val hoverScaleY = computePreReservedHoverScale(style.innerH.value, marginPerSideDp = MosaicGap.value, guardDp = 0f)
                    val fullGapLeftPx = tileLeftPx - marginPx
                    val fullGapTopPx = tileTopPx - marginPx
                    val fullGapWPx = outerWPx + marginPx * 2f
                    val fullGapHPx = outerHPx + marginPx * 2f
                    val fadeSpanProvider: () -> CombinedTileFadeSpan = {
                        CombinedTileFadeSpan(
                            h = computeTileHorizontalFadeSpan(
                                tileLeftPx = fullGapLeftPx,
                                tileTopPx = fullGapTopPx,
                                tileWidthPx = fullGapWPx,
                                tileHeightPx = fullGapHPx,
                                edgeLeftPx = activeEdgeLeftPx,
                                edgeRightPx = activeEdgeRightPx,
                                fadeWidthPx = activeFadeWidthPx,
                                pivotXPx = pivotXPx,
                                pivotYPx = pivotYPx,
                                tiltDeg = tiltDeg,
                            ),
                            v = computeTileVerticalFadeSpan(
                                tileLeftPx = fullGapLeftPx,
                                tileTopPx = fullGapTopPx,
                                tileWidthPx = fullGapWPx,
                                tileHeightPx = fullGapHPx,
                                edgeTopPx = activeEdgeTopPx,
                                edgeBottomPx = activeEdgeBottomPx,
                                fadeHeightPx = activeFadeHeightPx,
                                pivotXPx = pivotXPx,
                                pivotYPx = pivotYPx,
                                tiltDeg = tiltDeg,
                            ),
                        )
                    }

                    key("$modeTag:$col:$row:$slotIndex:${expandedReflowTarget?.blockCol}:${expandedReflowTarget?.blockRow}:${expandedReflowTarget?.slotIndex}:$slotCols:$slotRows") {
                        val group = remember { SpatialHoverEffectGroup.obtain() }
                        // Outer non-clipping visual host sized to fullGapExpandW × fullGapExpandH;
                        // inner Trigger Box matches scaledOuterW × scaledOuterH so sibling hitboxes never overlap,
                        // while Spacer uses TriggerAndResponder so both cover and seam border trigger cleanly.
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (bleedPx + fullGapLeftPx).roundToInt(),
                                        (bleedPx + fullGapTopPx).roundToInt(),
                                    )
                                }
                                .size(width = fullGapExpandW, height = fullGapExpandH)
                                .offset(z = restHoverZDp),
                            contentAlignment = Alignment.Center,
                        ) {
                            // Unclipped full-gap flush hover cover (removes poster tint, ZERO white stroke, matching desktop `bravais.css:44-48`).
                            Box(
                                modifier = Modifier
                                    .size(width = fullGapExpandW, height = fullGapExpandH)
                                    .optimizedEdgeFadeMask(fadeSpanProvider),
                                contentAlignment = Alignment.Center,
                            ) {
                                Spacer(
                                    modifier = Modifier
                                        .size(width = scaledInnerW, height = scaledInnerH)
                                        .spatialHoverEffectGroup(
                                            group.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                                        )
                                        .spatialHoverEffect { ctx ->
                                            animation(spring(dampingRatio = 0.82f, stiffness = 500f, delayMillis = 0)) {
                                                alpha(if (ctx.isActive) 1.0f else 0.0f)
                                                scale(
                                                    if (ctx.isActive) hoverScaleX else 1.0f,
                                                    if (ctx.isActive) hoverScaleY else 1.0f,
                                                    origin = TransformOrigin.Center,
                                                )
                                            }
                                        }
                                        .drawBehind {
                                            @Suppress("UNUSED_VARIABLE")
                                            val rev = hoverFastTable.bakeRevision.intValue + fastTable.bakeRevision.intValue
                                            val bmp = hoverFastTable.getFast(itemIdx, slotShapeIdx)
                                                ?: fastTable.getFast(itemIdx, slotShapeIdx)
                                            if (bmp != null) {
                                                drawImage(
                                                    image = bmp,
                                                    dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)),
                                                )
                                            }
                                        },
                                )
                            }

                            // Exact non-overlapping tile footprint Trigger node (extends hover trigger into seam margin).
                            Box(
                                modifier = Modifier
                                    .size(width = scaledOuterW, height = scaledOuterH)
                                    .spatialHoverEffectGroup(
                                        group.behavior(SpatialHoverEffectGroup.Behavior.Trigger),
                                    )
                                    .spatialHoverEffect {
                                        alpha(1.0f)
                                    },
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun computeTileRippleLocalU(globalProgress: Float, radialNorm: Float): Float {
    if (globalProgress >= 0.999f) return 1f
    if (globalProgress <= 0.0001f) return 0f
    val r = radialNorm.coerceIn(0f, 1.25f)
    val delay = r * 0.46f
    val span = 0.42f
    return ((globalProgress - delay) / span).coerceIn(0f, 1f)
}

internal fun computeRippleTileAlpha(u: Float): Float {
    if (u >= 0.72f) return 1f
    if (u <= 0f) return 0f
    val t = (u / 0.72f).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

internal fun computeRippleTileDarknessVeil(u: Float): Float {
    if (u >= 0.98f) return 0f
    if (u <= 0.08f) return 0.90f
    val lit = ((u - 0.08f) / 0.90f).coerceIn(0f, 1f)
    val smoothLit = lit * lit * (3f - 2f * lit)
    return (1f - smoothLit) * 0.90f
}

internal fun computeRippleTileCrestSheen(u: Float): Float {
    if (u <= 0.01f || u >= 0.99f) return 0f
    val s = sin((u * Math.PI).toDouble()).toFloat()
    return s * s * 0.30f
}

internal fun computeRippleTileScale(u: Float): Float {
    if (u >= 0.999f) return 1f
    if (u <= 0f) return 0.76f
    val inv = 1f - u
    val ease = 1f - inv * inv * inv
    return 0.76f + 0.24f * ease
}

internal fun computeRippleTileZOffsetPx(
    u: Float,
    restingZPx: Float,
    peakCrestPx: Float,
): Float {
    if (u <= 0.001f) return 0f
    if (u >= 0.999f) return restingZPx.coerceAtLeast(0f)
    val inv = (1f - u).coerceIn(0f, 1f)
    val ease = 1f - inv * inv * inv
    val crest = sin((u * Math.PI).toDouble()).toFloat() * kotlin.math.sqrt(inv) * peakCrestPx
    return (restingZPx * ease + crest).coerceAtLeast(0f)
}

@Composable
private fun BravaisMosaicTile(
    style: CachedSlotStyle,
    item: BravaisDisplayItem,
    placementOffsetMod: Modifier,
    depthZMod: Modifier,
    fadeSpanProvider: (() -> CombinedTileFadeSpan)?,
    entranceProgressState: State<Float>,
    tileRadialNorm: Float,
    tileWorldYPx: Float,
    outerHPx: Float,
    panState: State<Offset>,
    hitSafeTopPx: Float,
    hitSafeBottomPx: Float,
    chromeModalBlocking: Boolean,
    isDaylight: Boolean = false,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val innerWPx = with(density) { style.innerW.roundToPx() }.coerceAtLeast(1)
    val innerHPx = with(density) { style.innerH.roundToPx() }.coerceAtLeast(1)
    val normalizedCoverUrl = remember(item.coverUrl) { SpatialCoverCache.normalizeUrl(item.coverUrl) }
    val bakeSpec = remember(
        item.id,
        item.title,
        item.subtitle,
        item.badgeText,
        item.accentColorHex,
        item.isCurrentTrack,
        item.isPinned,
        normalizedCoverUrl,
        style,
        innerWPx,
        innerHPx,
        density.density,
        density.fontScale,
        isDaylight,
    ) {
        BravaisTileBakeSpec(
            itemId = item.id,
            cols = style.slotCols,
            rows = style.slotRows,
            innerWidthPx = innerWPx,
            innerHeightPx = innerHPx,
            density = density.density,
            fontScale = density.fontScale,
            title = item.title,
            subtitle = item.subtitle,
            badgeText = item.badgeText,
            showSubtitle = style.showSubtitle,
            isHero = style.isHero,
            textPaddingDp = style.textPadding.value,
            titleSp = style.titleSize.value,
            titleLineHeightSp = style.titleLineHeight.value,
            subtitleSp = style.subtitleSize.value,
            accentColorHex = item.accentColorHex,
            normalizedCoverUrl = normalizedCoverUrl,
            isCurrentTrack = item.isCurrentTrack,
            isPinned = item.isPinned,
            isDaylight = isDaylight,
        )
    }
    val bakeKey = remember(bakeSpec) { buildTileBakeCacheKey(bakeSpec) }
    val syncBaked = remember(bakeKey) { BravaisTileTextureCache.getMemory(bakeKey) }
    var asyncBaked by remember(bakeKey) { mutableStateOf(syncBaked) }
    val texReveal = remember(bakeKey) { Animatable(if (syncBaked != null) 1f else 0f) }
    LaunchedEffect(bakeKey) {
        if (syncBaked == null) {
            asyncBaked = BravaisTileTextureCache.getOrBake(context, bakeSpec)
            texReveal.animateTo(1f, animationSpec = composeTween(durationMillis = 260))
        } else {
            asyncBaked = syncBaked
            texReveal.snapTo(1f)
        }
    }

    val group = remember { SpatialHoverEffectGroup.obtain() }
    val handleSafeTileClick = {
        if (!chromeModalBlocking) {
            val curTop = tileWorldYPx + panState.value.y
            val curBot = curTop + outerHPx
            val visibleTop = maxOf(curTop, hitSafeTopPx)
            val visibleBot = minOf(curBot, hitSafeBottomPx)
            if (visibleBot - visibleTop >= 14f) {
                item.onClick()
            }
        }
    }
    val tileInHitBand by remember(tileWorldYPx, outerHPx, hitSafeTopPx, hitSafeBottomPx, panState, chromeModalBlocking) {
        derivedStateOf {
            if (chromeModalBlocking) {
                false
            } else {
                val curTop = tileWorldYPx + panState.value.y
                val curBot = curTop + outerHPx
                minOf(curBot, hitSafeBottomPx) - maxOf(curTop, hitSafeTopPx) >= 14f
            }
        }
    }

    Box(
        modifier = placementOffsetMod
            .size(width = style.outerW, height = style.outerH)
            .then(depthZMod)
            .then(
                if (tileInHitBand) {
                    Modifier
                        .spatialHoverEffectGroup(group)
                        .clickable(onClick = handleSafeTileClick)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Plane 1: Parent wrapper Box owns entrance ripple + DstIn edge-fade on its own RenderNode;
        // inner leaf Spacer owns ONLY style.coverHoverMod.drawBehind { ... } so hover scale never
        // collides with BlockGraphicsLayerModifier's RenderNode.updateLayerBlock.
        Box(
            modifier = Modifier
                .size(width = style.innerW, height = style.innerH)
                .graphicsLayer {
                    val ep = entranceProgressState.value
                    if (ep < 0.999f) {
                        val u = computeTileRippleLocalU(ep, tileRadialNorm)
                        alpha = computeRippleTileAlpha(u)
                        val sc = computeRippleTileScale(u)
                        scaleX = sc
                        scaleY = sc
                    } else {
                        alpha = 1f
                        scaleX = 1f
                        scaleY = 1f
                    }
                }
                .optimizedEdgeFadeMask(fadeSpanProvider),
            contentAlignment = Alignment.Center,
        ) {
            Spacer(
                modifier = style.coverHoverMod
                    .drawBehind {
                        val bmp = syncBaked ?: asyncBaked
                        val revealAlpha = texReveal.value
                        if (bmp == null || revealAlpha < 0.999f) {
                            drawRect(color = if (isDaylight) Color(0xFFE6E9EF) else Color(0xFF14161D))
                            drawRect(color = Color(item.accentColorHex).copy(alpha = if (isDaylight) 0.14f else 0.20f))
                        }
                        if (bmp != null) {
                            drawImage(
                                image = bmp,
                                dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                                alpha = revealAlpha,
                            )
                        }
                        val ep = entranceProgressState.value
                        if (ep < 0.999f) {
                            val u = computeTileRippleLocalU(ep, tileRadialNorm)
                            val veil = computeRippleTileDarknessVeil(u)
                            if (veil > 0.004f) {
                                val veilColor = if (isDaylight) Color(0xFFDCE3EC) else Color.Black
                                val effVeil = if (isDaylight) veil * 0.85f else veil
                                drawRect(color = veilColor.copy(alpha = effVeil))
                            }
                            val sheen = computeRippleTileCrestSheen(u)
                            if (sheen > 0.004f) {
                                drawRect(color = Color.White.copy(alpha = sheen))
                            }
                        }
                    },
            )
        }

        // Plane 2 (mounted ONLY when tileInHitBand so it always belongs to an active spatialHoverEffectGroup):
        // Parent wrapper Box owns entrance ripple + DstIn edge-fade; inner leaf Spacer owns ONLY
        // style.glowRimHoverMod.drawBehind { ... } so PXR-HWUI's AlphaEffect(1f, 0f) exclusively owns
        // the Spacer's RenderNode (0f at rest, 1f after 85ms hover) without being clobbered by graphicsLayer!
        if (tileInHitBand) {
            Box(
                modifier = Modifier
                    .size(width = style.expandedW, height = style.expandedH)
                    .graphicsLayer {
                        val ep = entranceProgressState.value
                        if (ep < 0.999f) {
                            val u = computeTileRippleLocalU(ep, tileRadialNorm)
                            alpha = computeRippleTileAlpha(u)
                            val sc = computeRippleTileScale(u)
                            scaleX = sc
                            scaleY = sc
                        } else {
                            alpha = 1f
                            scaleX = 1f
                            scaleY = 1f
                        }
                    }
                    .optimizedEdgeFadeMask(fadeSpanProvider),
                contentAlignment = Alignment.Center,
            ) {
                Spacer(
                    modifier = style.glowRimHoverMod
                        .drawBehind {
                            if (isDaylight) {
                                val outerW = 1.5.dp.toPx()
                                val outerInset = outerW * 0.5f
                                drawRect(
                                    color = Color(0xCC1E293B),
                                    topLeft = Offset(outerInset, outerInset),
                                    size = Size(
                                        width = (size.width - outerW).coerceAtLeast(1f),
                                        height = (size.height - outerW).coerceAtLeast(1f),
                                    ),
                                    style = Stroke(width = outerW),
                                )
                                val innerW = 1.0.dp.toPx()
                                val innerInset = outerW + innerW * 0.5f
                                drawRect(
                                    color = Color(0xEBFFFFFF),
                                    topLeft = Offset(innerInset, innerInset),
                                    size = Size(
                                        width = (size.width - outerW * 2f - innerW).coerceAtLeast(1f),
                                        height = (size.height - outerW * 2f - innerW).coerceAtLeast(1f),
                                    ),
                                    style = Stroke(width = innerW),
                                )
                            } else {
                                val haloW = 3.0.dp.toPx()
                                val haloInset = haloW * 0.5f
                                drawRect(
                                    color = Color(0x42FFFFFF),
                                    topLeft = Offset(haloInset, haloInset),
                                    size = Size(
                                        width = (size.width - haloW).coerceAtLeast(1f),
                                        height = (size.height - haloW).coerceAtLeast(1f),
                                    ),
                                    style = Stroke(width = haloW),
                                )
                                val rimW = 1.15.dp.toPx()
                                val rimInset = rimW * 0.5f
                                drawRect(
                                    color = Color(0xF0FFFFFF),
                                    topLeft = Offset(rimInset, rimInset),
                                    size = Size(
                                        width = (size.width - rimW).coerceAtLeast(1f),
                                        height = (size.height - rimW).coerceAtLeast(1f),
                                    ),
                                    style = Stroke(width = rimW),
                                )
                            }
                        },
                )
            }
        }
    }
}

/**
 * Textured central vertical editorial spine (`216.dp` full / `52.dp` collapsed strip)
 * embedded in the `-4°` Collection wall. Bleeds seamlessly past both top & bottom edges and
 * toggles smoothly between full editorial spine and Desktop Folia compact narrow strip.
 */
@Composable
private fun BravaisCollectionSeam(
    tile: PlaylistTile,
    trackCount: Int,
    isLoading: Boolean,
    isPinned: Boolean,
    isCollapsed: Boolean,
    seamWidthDpState: State<Float>,
    filterQuery: String,
    onFilterQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onRecenter: () -> Unit,
    onToggleCollapse: () -> Unit,
    onPlayAll: () -> Unit,
    onShufflePlay: () -> Unit,
    onAppendToQueue: () -> Unit,
    onTogglePin: () -> Unit,
    visualConfig: SpatialVisualConfig,
    backgroundCoverUrl: String?,
    isPlaying: Boolean,
    viewportW: Dp,
    panState: State<Offset>,
    viewportH: Dp,
    safeTop: Dp,
    bottomClearance: Dp,
    modifier: Modifier = Modifier,
    isDaylight: Boolean = false,
    seamFlipRotYDegState: State<Float>? = null,
    interactionEnabled: Boolean = true,
) {
    val accent = Color(tile.accentColorHex)
    val density = LocalDensity.current
    val spineHeight = viewportH + RotateBleed * 2
    val seamPalette = rememberCoverFluidPalette(
        coverUrl = backgroundCoverUrl,
        fallback = visualConfig.palette,
        isDaylight = isDaylight,
    )
    val spineInk = if (isDaylight) Color(0xFF1C1917) else EditorialInk
    val spineMuted = if (isDaylight) Color(0xFF44403C) else EditorialMuted
    val spineDisabled = if (isDaylight) Color(0xFF9CA3AF) else TextMuted
    val spineHairline = if (isDaylight) Color(0x261C1917) else Color(0x2EFFFFFF)
    val spineVeilColor = if (isDaylight) {
        if (isCollapsed) Color(0xBAFAF9F6) else Color(0xAEF5F5F4)
    } else {
        if (isCollapsed) Color(0x92090A0E) else Color(0x88090A0E)
    }
    val spineCardBg = if (isDaylight) Color(0x66FFFFFF) else Color(0x1C000000)
    val spineCardBorder = if (isDaylight) Color(0x1F1C1917) else Color(0x20FFFFFF)
    val spineQuoteColor = spineInk.copy(alpha = if (isDaylight) 0.42f else 0.58f)
    val spineBreadcrumbSep = spineInk.copy(alpha = if (isDaylight) 0.36f else 0.40f)
    val spinePinnedColor = if (isDaylight) Color(0xFFB45309) else WarmGold
    val spineLoadingColor = if (isDaylight) Color(0xFF0284C7) else IceCyan
    val spinePlayAllBg = if (isDaylight) {
        Color(if (trackCount > 0) 0xFF1C1917 else 0x1A1C1917)
    } else {
        Color(if (trackCount > 0) 0x28FFFFFF else 0x14FFFFFF)
    }
    val spinePlayAllBorder = if (isDaylight) {
        Color(if (trackCount > 0) 0xFF1C1917 else 0x241C1917)
    } else {
        Color(if (trackCount > 0) 0x36FFFFFF else 0x1AFFFFFF)
    }
    val spinePlayAllInk = if (isDaylight) {
        if (trackCount > 0) Color(0xFFFAF9F6) else spineDisabled
    } else {
        if (trackCount > 0) EditorialInk else TextMuted
    }
    val spineSecondaryBtnBg = if (isDaylight) Color(0xB8FFFFFF) else Color(0x22FFFFFF)
    val spineSecondaryBtnBorder = if (isDaylight) Color(0x261C1917) else Color(0x32FFFFFF)
    val spineQueueBtnBg = if (isDaylight) {
        Color(if (trackCount > 0) 0x99FFFFFF else 0x4DFFFFFF)
    } else {
        Color(if (trackCount > 0) 0x1CFFFFFF else 0x0CFFFFFF)
    }
    val spineQueueBtnBorder = if (isDaylight) {
        Color(if (trackCount > 0) 0x241C1917 else 0x181C1917)
    } else {
        Color(if (trackCount > 0) 0x2EFFFFFF else 0x16FFFFFF)
    }

    val seamHiddenByFlip by remember(seamFlipRotYDegState, interactionEnabled) {
        derivedStateOf {
            if (!interactionEnabled) return@derivedStateOf true
            val ry = seamFlipRotYDegState?.value ?: 0f
            abs(ry) >= FLIP_EDGE_CUTOFF_DEG
        }
    }

    Box(
        modifier = modifier
            .width(seamWidthDpState.value.dp)
            .height(spineHeight)
            .graphicsLayer {
                val ry = seamFlipRotYDegState?.value ?: 0f
                val absRy = abs(ry)
                when {
                    absRy >= FLIP_EDGE_CUTOFF_DEG -> {
                        scaleX = 0.001f
                        alpha = 0f
                    }
                    absRy > 0.05f -> {
                        val c = cos(Math.toRadians(absRy.toDouble())).toFloat()
                        scaleX = c.coerceAtLeast(0.001f)
                        alpha = (c * 1.4f).coerceIn(0f, 1f)
                    }
                    else -> {
                        scaleX = 1f
                        alpha = 1f
                    }
                }
            },
    ) {
        // Live active background slice matching Desktop Folia `has-clear-seam`
        Layout(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds(),
            content = {
                NativeCoverFluidBackdrop(
                    palette = seamPalette,
                    coverUrl = backgroundCoverUrl,
                    backgroundMode = visualConfig.backgroundMode,
                    vibrancy = visualConfig.backgroundVibrancy,
                    isPlaying = isPlaying,
                    latentDisplayMode = visualConfig.latentDisplayMode,
                    nomandEffectMode = visualConfig.nomandEffectMode,
                    nomandOriginalColors = visualConfig.nomandOriginalColors,
                    soraBlank = visualConfig.soraBlank,
                )
            },
        ) { measurables, constraints ->
            val fullW = with(density) { viewportW.roundToPx() }.coerceAtLeast(constraints.maxWidth)
            val fullH = constraints.maxHeight.coerceAtLeast(1)
            val placeable = measurables.first().measure(Constraints.fixed(fullW, fullH))
            layout(constraints.maxWidth, constraints.maxHeight) {
                val curW = constraints.maxWidth.toFloat()
                val leftInViewport = ((fullW - curW) * 0.5f + panState.value.x)
                    .coerceIn(0f, (fullW - curW).coerceAtLeast(0f))
                placeable.place(-leftInViewport.roundToInt(), 0)
            }
        }

        // Translucent editorial paper veil (daylight Xuan-paper in `.is-daylight`, obsidian in dark) + crisp hairlines
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val fullSize = androidx.compose.ui.geometry.Size(size.width, size.height)
                    drawRect(
                        color = spineVeilColor,
                        size = fullSize,
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            colorStops = if (isDaylight) {
                                arrayOf(
                                    0.0f to Color(0x28FFFFFF),
                                    0.22f to Color.Transparent,
                                    0.78f to Color.Transparent,
                                    1.0f to Color(0x181C1917),
                                )
                            } else {
                                arrayOf(
                                    0.0f to Color(0x10F7F4EE),
                                    0.22f to Color.Transparent,
                                    0.78f to Color.Transparent,
                                    1.0f to Color(0x24000000),
                                )
                            },
                        ),
                        size = fullSize,
                    )
                    drawLine(spineHairline, Offset(0f, 0f), Offset(0f, size.height), strokeWidth = 1.2f)
                    drawLine(spineHairline, Offset(size.width, 0f), Offset(size.width, size.height), strokeWidth = 1.2f)
                },
        )
        if (isCollapsed) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = RotateBleed + 28.dp,
                        bottom = RotateBleed + 116.dp,
                    )
                    .then(
                        if (seamHiddenByFlip) {
                            Modifier
                        } else {
                            Modifier.pointerInput(Unit) {
                                detectTapGestures { onToggleCollapse() }
                            }
                        },
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top cluster: < Back & Inward Crosshair Recenter
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .spatialHoverEffect()
                            .clickable(enabled = !seamHiddenByFlip, onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        SimpleChevronLeftGlyph(tint = spineInk, size = 14.dp)
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .spatialHoverEffect()
                            .clickable(enabled = !seamHiddenByFlip, onClick = onRecenter),
                        contentAlignment = Alignment.Center,
                    ) {
                        InwardCrosshairGlyph(tint = spineInk.copy(alpha = 0.90f), size = 15.dp)
                    }
                }

                // Upper-middle: Compact vertical playlist title + track count
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CompactVerticalSpineTitle(
                        title = tile.title,
                        inkColor = spineInk,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "$trackCount",
                        style = PicoTheme.typography.bodyTiny.copy(
                            fontSize = 10.5.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = spineMuted,
                        maxLines = 1,
                    )
                    Text(
                        text = "首",
                        style = PicoTheme.typography.bodyTiny.copy(
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = spineMuted.copy(alpha = 0.85f),
                        maxLines = 1,
                    )
                }

                // Bottom cluster: ▷ Play All, 🔀 Shuffle, ⤢ Expand
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .spatialHoverEffect()
                            .clickable(enabled = !seamHiddenByFlip && trackCount > 0, onClick = onPlayAll),
                        contentAlignment = Alignment.Center,
                    ) {
                        OutlinePlayGlyph(
                            tint = if (trackCount > 0) spineInk else spineDisabled,
                            size = 15.dp,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .spatialHoverEffect()
                            .clickable(enabled = !seamHiddenByFlip && trackCount > 0, onClick = onShufflePlay),
                        contentAlignment = Alignment.Center,
                    ) {
                        PlaybackOrderGlyph(
                            mode = PlaybackOrderMode.SHUFFLE,
                            tint = if (trackCount > 0) spineInk else spineDisabled,
                            size = 14.dp,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .spatialHoverEffect()
                            .clickable(enabled = !seamHiddenByFlip, onClick = onToggleCollapse),
                        contentAlignment = Alignment.Center,
                    ) {
                        DiagonalExpandCollapseGlyph(
                            expand = true,
                            tint = spineInk,
                            size = 14.dp,
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = 18.dp,
                        end = 18.dp,
                        top = RotateBleed + (safeTop + 8.dp).coerceAtLeast(24.dp),
                        bottom = RotateBleed + bottomClearance.coerceAtLeast(108.dp),
                    )
                    // Clicking the expanded spine background folds it into the compact 52dp strip.
                    .then(
                        if (seamHiddenByFlip) {
                            Modifier
                        } else {
                            Modifier.pointerInput(Unit) {
                                detectTapGestures { onToggleCollapse() }
                            }
                        },
                    ),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top: Breadcrumb + Collapse toggle + Inline filter field.
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "‹ 书库",
                            style = PicoTheme.typography.labelSmall.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = spineInk,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable(enabled = !seamHiddenByFlip, onClick = onBack)
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                        Text(
                            text = "›",
                            style = PicoTheme.typography.labelSmall,
                            color = spineBreadcrumbSep,
                        )
                        Text(
                            text = tile.title,
                            style = PicoTheme.typography.bodyTiny.copy(fontSize = 11.5.sp),
                            color = spineMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .spatialHoverEffect()
                                .clickable(enabled = !seamHiddenByFlip, onClick = onToggleCollapse),
                            contentAlignment = Alignment.Center,
                        ) {
                            DiagonalExpandCollapseGlyph(
                                expand = false,
                                tint = spineMuted,
                                size = 12.dp,
                            )
                        }
                    }

                    CollectionSpineSearchField(
                        value = filterQuery,
                        onValueChange = onFilterQueryChange,
                        accentColor = if (isDaylight) Color(0xFF1C1917) else accent,
                        inkColor = spineInk,
                        mutedColor = spineMuted,
                        isDaylight = isDaylight,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Center: Authentic vertical-rl editorial title framed inside a subtle rounded card.
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(spineCardBg)
                        .border(0.75.dp, spineCardBorder, RoundedCornerShape(14.dp))
                        .then(
                            if (seamHiddenByFlip) {
                                Modifier
                            } else {
                                Modifier.pointerInput(Unit) {
                                    detectTapGestures { onToggleCollapse() }
                                }
                            },
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = "〃",
                        style = PicoTheme.typography.labelSmall.copy(fontSize = 15.sp),
                        color = spineQuoteColor,
                        modifier = Modifier.align(Alignment.TopEnd),
                    )
                    Text(
                        text = "〃",
                        style = PicoTheme.typography.labelSmall.copy(fontSize = 15.sp),
                        color = spineQuoteColor,
                        modifier = Modifier.align(Alignment.BottomStart),
                    )
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        VerticalEditorialTitle(
                            title = tile.title,
                            accentColor = accent,
                            inkColor = spineInk,
                            showQuotes = false,
                        )
                        if (isLoading) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "正在加载曲目…",
                                style = PicoTheme.typography.bodyTiny.copy(fontSize = 11.sp),
                                color = spineLoadingColor,
                            )
                        } else if (filterQuery.isNotBlank() && trackCount == 0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "无匹配曲目 · 清除",
                                style = PicoTheme.typography.bodyTiny.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = spinePinnedColor,
                                modifier = Modifier.clickable { onFilterQueryChange("") },
                            )
                        }
                    }
                }

                // Bottom: Track count + pin toggle + Play All / Shuffle + Add to Queue.
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "$trackCount 首",
                            style = PicoTheme.typography.bodyTiny.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = spineMuted,
                        )
                        Text(
                            text = if (isPinned) "★ 已钉" else "☆ 钉在桌面",
                            style = PicoTheme.typography.bodyTiny.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = if (isPinned) spinePinnedColor else spineMuted,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable(enabled = !seamHiddenByFlip, onClick = onTogglePin)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(ChipShape)
                                .background(spinePlayAllBg)
                                .border(0.65.dp, spinePlayAllBorder, ChipShape)
                                .spatialHoverEffect()
                                .clickable(enabled = !seamHiddenByFlip && trackCount > 0, onClick = onPlayAll),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "▶ 播放全部",
                                style = PicoTheme.typography.labelSmall.copy(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = spinePlayAllInk,
                                maxLines = 1,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(width = 40.dp, height = 36.dp)
                                .clip(ChipShape)
                                .background(spineSecondaryBtnBg)
                                .border(0.65.dp, spineSecondaryBtnBorder, ChipShape)
                                .spatialHoverEffect()
                                .clickable(enabled = !seamHiddenByFlip && trackCount > 0, onClick = onShufflePlay),
                            contentAlignment = Alignment.Center,
                        ) {
                            PlaybackOrderGlyph(
                                mode = PlaybackOrderMode.SHUFFLE,
                                tint = if (trackCount > 0) spineInk else spineDisabled,
                                size = 15.dp,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(32.dp)
                            .clip(ChipShape)
                            .background(spineQueueBtnBg)
                            .border(0.65.dp, spineQueueBtnBorder, ChipShape)
                            .spatialHoverEffect()
                            .clickable(enabled = !seamHiddenByFlip && trackCount > 0, onClick = onAppendToQueue),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "+ 加入播放队列",
                            style = PicoTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = if (trackCount > 0) spineInk else spineDisabled,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactVerticalSpineTitle(
    title: String,
    modifier: Modifier = Modifier,
    inkColor: Color = EditorialInk,
) {
    val segments = remember(title) { tokenizeVerticalEditorialTitle(title, maxUnits = 18) }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.5.dp),
    ) {
        segments.forEach { seg ->
            when (seg) {
                is VerticalTitleSegment.UprightChar -> {
                    Text(
                        text = seg.ch,
                        style = PicoTheme.typography.labelMedium.copy(
                            fontSize = 14.5.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = inkColor,
                        maxLines = 1,
                    )
                }

                is VerticalTitleSegment.RotatedRun -> {
                    Layout(
                        content = {
                            Text(
                                text = seg.text,
                                style = PicoTheme.typography.labelMedium.copy(
                                    fontSize = 13.5.sp,
                                    lineHeight = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.4.sp,
                                ),
                                color = inkColor,
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                        modifier = Modifier.padding(vertical = 2.dp),
                    ) { measurables, _ ->
                        val loose = measurables.first().measure(Constraints())
                        val w = loose.width
                        val h = loose.height
                        layout(width = h, height = w) {
                            loose.placeWithLayer(
                                x = (h - w) / 2,
                                y = (w - h) / 2,
                            ) {
                                rotationZ = 90f
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalEditorialTitle(
    title: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    inkColor: Color = EditorialInk,
    showQuotes: Boolean = true,
) {
    val segments = remember(title) { tokenizeVerticalEditorialTitle(title, maxUnits = 20) }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (showQuotes) {
            Text(
                text = "〃",
                style = PicoTheme.typography.labelSmall.copy(fontSize = 16.sp),
                color = accentColor.copy(alpha = 0.65f),
            )
        }
        segments.forEach { seg ->
            when (seg) {
                is VerticalTitleSegment.UprightChar -> {
                    Text(
                        text = seg.ch,
                        style = PicoTheme.typography.headlineSmall.copy(
                            fontSize = 20.sp,
                            lineHeight = 23.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = inkColor,
                        maxLines = 1,
                    )
                }

                is VerticalTitleSegment.RotatedRun -> {
                    Layout(
                        content = {
                            Text(
                                text = seg.text,
                                style = PicoTheme.typography.headlineSmall.copy(
                                    fontSize = 18.sp,
                                    lineHeight = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                ),
                                color = inkColor,
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                        modifier = Modifier.padding(vertical = 3.dp),
                    ) { measurables, _ ->
                        val loose = measurables.first().measure(Constraints())
                        val w = loose.width
                        val h = loose.height
                        layout(width = h, height = w) {
                            loose.placeWithLayer(
                                x = (h - w) / 2,
                                y = (w - h) / 2,
                            ) {
                                rotationZ = 90f
                            }
                        }
                    }
                }
            }
        }
        if (showQuotes) {
            Text(
                text = "〃",
                style = PicoTheme.typography.labelSmall.copy(fontSize = 16.sp),
                color = accentColor.copy(alpha = 0.65f),
            )
        }
    }
}

@Composable
private fun CollectionSpineSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier,
    inkColor: Color = EditorialInk,
    mutedColor: Color = EditorialMuted,
    isDaylight: Boolean = false,
) {
    var isFocused by remember { mutableStateOf(false) }
    val idleLineColor = if (isDaylight) Color(0x331C1917) else Color(0x2EF7F4EE)
    val lineColor = if (isFocused) accentColor.copy(alpha = 0.82f) else idleLineColor
    Row(
        modifier = modifier
            .height(32.dp)
            .drawBehind {
                drawLine(
                    color = lineColor,
                    start = Offset(0f, size.height - 0.5.dp.toPx()),
                    end = Offset(size.width, size.height - 0.5.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SearchMagnifierGlyph(
            tint = if (isFocused) accentColor else mutedColor,
            size = 12.5.dp,
        )
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) {
                Text(
                    text = "搜索",
                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 11.5.sp),
                    color = mutedColor.copy(alpha = 0.85f),
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = PicoTheme.typography.bodyTiny.copy(
                    color = inkColor,
                    fontSize = 11.5.sp,
                ),
                cursorBrush = SolidColor(accentColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused },
            )
        }
        if (value.isNotEmpty()) {
            Text(
                text = "✕",
                style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                color = mutedColor,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onValueChange("") }
                    .padding(horizontal = 3.dp, vertical = 1.dp),
            )
        }
    }
}

/**
 * Floating liquid-glass queue popover aligned above the bottom capsule,
 * featuring live in-queue search filtering, locate-current, artist hot songs, and save-to-playlist.
 */
@Composable
internal fun PlaybackQueuePopover(
    queueTracks: List<TrackItem>,
    currentTrackId: String?,
    playbackOrderMode: PlaybackOrderMode,
    onCycleOrder: () -> Unit,
    onPlayTrack: (TrackItem) -> Unit,
    onRemoveTrack: (String) -> Unit,
    onDismiss: () -> Unit,
    onPlayNextTrack: (TrackItem) -> Unit = {},
    onClearQueue: () -> Unit = {},
    onOpenArtistHotSongs: (() -> Unit)? = { SpatialPlayerRepository.openArtistHotSongs() },
    onAddToCustomPlaylist: (() -> Unit)? = null,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var queueFilterQuery by remember { mutableStateOf("") }
    var filterFocused by remember { mutableStateOf(false) }

    val trimmedFilter = queueFilterQuery.trim()
    val filteredTracks = remember(queueTracks, trimmedFilter) {
        if (trimmedFilter.isEmpty()) {
            queueTracks
        } else {
            queueTracks.filter { track ->
                track.title.contains(trimmedFilter, ignoreCase = true) ||
                    track.artist.contains(trimmedFilter, ignoreCase = true) ||
                    track.album.contains(trimmedFilter, ignoreCase = true)
            }
        }
    }
    val activeIdx = remember(queueTracks, currentTrackId) {
        queueTracks.indexOfFirst { it.id == currentTrackId }
    }

    LaunchedEffect(currentTrackId, queueTracks.size) {
        if (queueFilterQuery.isBlank() && activeIdx >= 0) {
            runCatching { listState.scrollToItem((activeIdx - 1).coerceAtLeast(0)) }
        }
    }

    Column(
        modifier = Modifier
            .width(464.dp)
            .heightIn(min = 176.dp, max = 408.dp)
            .liquidGlassBubble(shape = QueuePopoverShape, cornerRadiusDp = 18.dp, denser = true)
            .xrConsumePanelBackgroundTap()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (trimmedFilter.isEmpty()) {
                    "播放队列 · ${queueTracks.size} 首"
                } else {
                    "播放队列 · ${filteredTracks.size}/${queueTracks.size}"
                },
                style = PicoTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = GlassInkPrimary,
                maxLines = 1,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onOpenArtistHotSongs != null && currentTrackId != null) {
                    Text(
                        text = "歌手热歌",
                        style = PicoTheme.typography.bodyTiny.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = GlassAmberInk,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(GlassAmberFill)
                            .border(0.75.dp, GlassAmberBorder, CircleShape)
                            .spatialHoverEffect()
                            .clickable(onClick = onOpenArtistHotSongs)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                if (onAddToCustomPlaylist != null && currentTrackId != null) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(GlassCyanFill)
                            .border(0.75.dp, GlassCyanBorder, CircleShape)
                            .spatialHoverEffect()
                            .clickable(onClick = onAddToCustomPlaylist)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FolderPlusGlyph(tint = GlassCyanInk, size = 11.dp)
                        Text(
                            text = "存入歌单",
                            style = PicoTheme.typography.bodyTiny.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = GlassCyanInk,
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(GlassChipFill)
                        .border(0.75.dp, GlassChipBorder, CircleShape)
                        .clickable(onClick = onCycleOrder)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlaybackOrderGlyph(mode = playbackOrderMode, tint = GlassInkPrimary, size = 12.dp)
                    Text(
                        text = playbackOrderMode.shortLabel,
                        style = PicoTheme.typography.bodyTiny,
                        color = GlassInkPrimary,
                    )
                }
                if (queueTracks.isNotEmpty()) {
                    Text(
                        text = "清空",
                        style = PicoTheme.typography.bodyTiny.copy(fontWeight = FontWeight.Medium),
                        color = Color(0xFFDC2626),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0x1EDC2626))
                            .border(0.75.dp, Color(0x52DC2626), CircleShape)
                            .clickable(onClick = onClearQueue)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = "收起",
                    style = PicoTheme.typography.labelSmall,
                    color = GlassInkSecondary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 5.dp, vertical = 3.dp),
                )
            }
        }

        // Compact 30.dp live in-queue search filter bar + "定位当前" action
        if (queueTracks.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .clip(CircleShape)
                    .background(if (filterFocused) GlassChipActiveFill else GlassInputBg)
                    .border(
                        width = 1.dp,
                        color = if (filterFocused) GlassCyanBorder else GlassChipBorder,
                        shape = CircleShape,
                    )
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchMagnifierGlyph(
                    tint = if (filterFocused) GlassCyanInk else GlassInkSecondary,
                    size = 12.5.dp,
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (queueFilterQuery.isEmpty()) {
                        Text(
                            text = "过滤队列歌曲 / 歌手…",
                            style = PicoTheme.typography.bodyTiny.copy(fontSize = 11.sp),
                            color = GlassInkSecondary,
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = queueFilterQuery,
                        onValueChange = { queueFilterQuery = it },
                        singleLine = true,
                        textStyle = PicoTheme.typography.bodyTiny.copy(
                            color = GlassInkPrimary,
                            fontSize = 11.5.sp,
                        ),
                        cursorBrush = SolidColor(GlassCyanInk),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { filterFocused = it.isFocused },
                    )
                }
                if (queueFilterQuery.isNotEmpty()) {
                    Text(
                        text = "✕",
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                        color = GlassInkSecondary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { queueFilterQuery = "" }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                } else if (activeIdx >= 0) {
                    Text(
                        text = "定位当前",
                        style = PicoTheme.typography.bodyTiny.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = GlassCyanInk,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                scope.launch {
                                    runCatching { listState.animateScrollToItem((activeIdx - 1).coerceAtLeast(0)) }
                                }
                            }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }
            }
        }

        if (queueTracks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "队列为空，点击歌单中的「+ 加入播放队列」开始编排",
                    style = PicoTheme.typography.bodySmall,
                    color = GlassInkSecondary,
                )
            }
        } else if (filteredTracks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(76.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "队列中无匹配「$trimmedFilter」· 点击清除过滤",
                    style = PicoTheme.typography.bodySmall,
                    color = GlassAmberInk,
                    modifier = Modifier.clickable { queueFilterQuery = "" },
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                items(filteredTracks, key = { "${it.sourceType}_${it.id}" }) { track ->
                    val isCurrent = track.id == currentTrackId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isCurrent) GlassChipActiveFill else GlassCardFill)
                            .border(
                                0.75.dp,
                                if (isCurrent) GlassAmberBorder else GlassCardBorder,
                                RoundedCornerShape(10.dp),
                            )
                            .clickable { onPlayTrack(track) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SpatialCoverImage(
                            url = track.coverUrl,
                            accentColorHex = track.paletteHint.accentHex,
                            cornerRadius = 6.dp,
                            modifier = Modifier.size(32.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(
                                text = if (isCurrent) "♪ ${track.title}" else track.title,
                                style = PicoTheme.typography.labelSmall.copy(
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (isCurrent) GlassAmberInk else GlassInkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${track.artist} · ${track.providerLabel}",
                                style = PicoTheme.typography.bodyTiny,
                                color = GlassInkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (!isCurrent) {
                            Text(
                                text = "下一首",
                                style = PicoTheme.typography.bodyTiny.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Medium),
                                color = GlassCyanInk,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(GlassCyanFill)
                                    .border(0.6.dp, GlassCyanBorder, CircleShape)
                                    .clickable { onPlayNextTrack(track) }
                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                        Text(
                            text = "✕",
                            style = PicoTheme.typography.bodyTiny,
                            color = GlassInkSecondary,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onRemoveTrack(track.id) }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Custom Cross-Source Playlists Picker & Creator Popover (`自建歌单`).
 */
@Composable
internal fun CustomPlaylistPickerPopover(
    customPlaylists: List<CustomUserPlaylist>,
    currentTrack: TrackItem?,
    onCreatePlaylist: (String, TrackItem?) -> Unit,
    onAddTrackToPlaylist: (String, TrackItem) -> Unit,
    onOpenPlaylistTile: (CustomUserPlaylist) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    var inputFocused by remember { mutableStateOf(false) }
    val popoverShape = RoundedCornerShape(20.dp)

    Column(
        modifier = Modifier
            .width(436.dp)
            .heightIn(min = 172.dp, max = 392.dp)
            .liquidGlassBubble(shape = popoverShape, cornerRadiusDp = 20.dp, denser = true)
            .xrConsumePanelBackgroundTap()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header: title + current track subtitle + ✕ close
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FolderPlusGlyph(tint = GlassCyanInk, size = 14.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = "加入自建跨源歌单",
                    style = PicoTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = GlassInkPrimary,
                    maxLines = 1,
                )
                Text(
                    text = currentTrack?.let { "当前曲目：${it.title} · ${it.artist}" }
                        ?: "创建或管理 QQ / 酷狗 / 本地跨源混编歌单",
                    style = PicoTheme.typography.bodyTiny,
                    color = GlassInkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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

        // Create new custom playlist row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(CircleShape)
                    .background(if (inputFocused) GlassChipActiveFill else GlassInputBg)
                    .border(
                        width = 1.dp,
                        color = if (inputFocused) GlassCyanBorder else GlassChipBorder,
                        shape = CircleShape,
                    )
                    .padding(horizontal = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (newName.isEmpty()) {
                        Text(
                            text = "输入新歌单名…",
                            style = PicoTheme.typography.bodyTiny.copy(fontSize = 11.5.sp),
                            color = GlassInkSecondary,
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        textStyle = PicoTheme.typography.bodySmall.copy(
                            color = GlassInkPrimary,
                            fontSize = 12.sp,
                        ),
                        cursorBrush = SolidColor(GlassCyanInk),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                val trimmed = newName.trim()
                                onCreatePlaylist(trimmed, currentTrack)
                                if (trimmed.isNotEmpty()) newName = ""
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { inputFocused = it.isFocused },
                    )
                }
                if (newName.isNotEmpty()) {
                    Text(
                        text = "✕",
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                        color = GlassInkSecondary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { newName = "" }
                            .padding(horizontal = 3.dp, vertical = 1.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .height(32.dp)
                    .clip(CircleShape)
                    .background(GlassCyanFill)
                    .border(1.dp, GlassCyanBorder, CircleShape)
                    .spatialHoverEffect()
                    .clickable {
                        val trimmed = newName.trim()
                        onCreatePlaylist(trimmed, currentTrack)
                        if (trimmed.isNotEmpty()) newName = ""
                    }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (currentTrack != null) "+ 新建并加入" else "+ 新建歌单",
                    style = PicoTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = GlassCyanInk,
                    maxLines = 1,
                )
            }
        }

        // Existing custom playlists list
        if (customPlaylists.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "暂无自建歌单，输入名称即可将跨音源心头好混编入同一张歌单",
                    style = PicoTheme.typography.bodyTiny,
                    color = GlassInkSecondary,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                items(customPlaylists, key = { it.id }) { pl ->
                    val containsCurrent = currentTrack != null && pl.tracks.any { it.id == currentTrack.id }
                    val rowShape = RoundedCornerShape(12.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape)
                            .background(if (containsCurrent) GlassAmberFill else GlassCardFill)
                            .border(
                                width = 0.8.dp,
                                color = if (containsCurrent) GlassAmberBorder else GlassCardBorder,
                                shape = rowShape,
                            )
                            .spatialHoverEffect()
                            .clickable {
                                if (currentTrack != null && !containsCurrent) {
                                    onAddTrackToPlaylist(pl.id, currentTrack)
                                } else {
                                    onOpenPlaylistTile(pl)
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SpatialCoverImage(
                            url = pl.tracks.firstOrNull { !it.coverUrl.isNullOrBlank() }?.coverUrl,
                            accentColorHex = pl.accentColorHex,
                            cornerRadius = 7.dp,
                            modifier = Modifier.size(32.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(
                                text = "★ ${pl.name}",
                                style = PicoTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = GlassInkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${pl.tracks.size} 首跨源曲目",
                                style = PicoTheme.typography.bodyTiny,
                                color = GlassInkSecondary,
                                maxLines = 1,
                            )
                        }
                        if (currentTrack != null) {
                            if (containsCurrent) {
                                Text(
                                    text = "✓ 已包含",
                                    style = PicoTheme.typography.bodyTiny.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = GlassAmberInk,
                                )
                            } else {
                                Text(
                                    text = "+ 加入",
                                    style = PicoTheme.typography.bodyTiny.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = GlassCyanInk,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(GlassCyanFill)
                                        .border(0.6.dp, GlassCyanBorder, CircleShape)
                                        .clickable { onAddTrackToPlaylist(pl.id, currentTrack) }
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                        Text(
                            text = "展开 ↗",
                            style = PicoTheme.typography.bodyTiny.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = GlassInkPrimary,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(GlassChipFill)
                                .border(0.6.dp, GlassChipBorder, CircleShape)
                                .clickable { onOpenPlaylistTile(pl) }
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                        Text(
                            text = "✕",
                            style = PicoTheme.typography.bodyTiny,
                            color = GlassInkSecondary,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onDeletePlaylist(pl.id) }
                                .padding(horizontal = 5.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Isolated thin progress scrubber consuming high-frequency `telemetryFlow` so 20 Hz ticks
 * only redraw this tiny bar instead of recomposing the bottom capsule or Bravais wall.
 */
@Composable
internal fun CapsuleMiniProgressBar(
    telemetryFlow: StateFlow<PlaybackTelemetry>,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val telemetry by telemetryFlow.collectAsState()
    val dur = telemetry.durationMs.coerceAtLeast(1000L)
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val liveFraction = (telemetry.positionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
    val shownFraction = dragFraction ?: liveFraction
    val shownPosMs = dragFraction?.let { (it * dur).toLong() } ?: telemetry.positionMs

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = formatTrackTime(shownPosMs),
            style = PicoTheme.typography.bodyTiny.copy(fontSize = 9.5.sp),
            color = GlassInkSecondary,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(12.dp)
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
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(GlassDivider),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = shownFraction)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(
                        if (dragFraction != null) accentColor.copy(alpha = 0.94f)
                        else GlassInkPrimary.copy(alpha = 0.82f),
                    ),
            )
        }
        Text(
            text = formatTrackTime(dur),
            style = PicoTheme.typography.bodyTiny.copy(fontSize = 9.5.sp),
            color = GlassInkSecondary,
        )
    }
}

/**
 * Redesigned obsidian bottom Now-Playing capsule (#5 & #6):
 * - Generous left inset (`start = 16.dp`) with rounded `42.dp` cover thumbnail (`RoundedCornerShape(12.dp)`).
 * - Clicking thumbnail or song info enters Lyric Visualizer Stage directly.
 * - Streamlined controls: `⏮ 上一首`, `▶/⏸`, `⏭ 下一首`, `顺序/随机/单曲`, `队列`, and `悬浮歌词`.
 * - Removed `全空间` and redundant `进入歌词页 ↗` buttons.
 */
@Composable
private fun FloatingNowPlayingCapsule(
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
    playlistPickerOpen: Boolean,
    activeLyricSnippet: String?,
    telemetryFlow: StateFlow<PlaybackTelemetry>,
    onTogglePlayPause: () -> Unit,
    onPrevTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onToggleLike: () -> Unit,
    onTogglePlaylistPicker: () -> Unit,
    onOpenArtistHotSongs: () -> Unit,
    onToggleMute: () -> Unit,
    onCyclePlaybackOrder: () -> Unit,
    onToggleQueuePopover: () -> Unit,
    onLocatePlaying: () -> Unit = {},
    onEnterCompanion: () -> Unit,
    onEnterPlayerStage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accentColor = Color(accentHex)
    val orderHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
    val volumeHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
    val locateHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
    val companionHoverGroup = remember { SpatialHoverEffectGroup.obtain() }
    var boxRootLeftPx by remember { mutableFloatStateOf(0f) }
    var orderBtnRootCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
    var volBtnRootCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
    var locateBtnRootCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
    var companionBtnRootCenterXPx by remember { mutableFloatStateOf(Float.NaN) }
    var speakerHovered by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.onGloballyPositioned { coords ->
            boxRootLeftPx = coords.positionInRoot().x
        },
    ) {
        Row(
            modifier = Modifier
                .width(838.dp)
                .liquidGlassBubble(shape = CircleShape)
                .padding(start = 18.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left: Inset rounded album thumbnail (tap enters lyric visualizer stage).
            SpatialCoverImage(
                url = trackCoverUrl,
                accentColorHex = accentHex,
                contentDescription = trackTitle,
                cornerRadius = 12.dp,
                modifier = Modifier
                    .size(44.dp)
                    .clip(ThumbShape)
                    .border(0.5.dp, GlassCardBorder, ThumbShape)
                    .spatialHoverEffect()
                    .clickable(onClick = onEnterPlayerStage),
            )

            // Track title + clickable artist hot-songs link + live lyric line + slim scrubber.
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = trackTitle,
                        style = PicoTheme.typography.labelLarge.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = GlassInkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clickable(onClick = onEnterPlayerStage),
                    )
                    if (trackArtist.isNotBlank()) {
                        Text(
                            text = "$trackArtist ↗",
                            style = PicoTheme.typography.bodyTiny.copy(fontSize = 11.sp),
                            color = GlassInkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(CircleShape)
                                .spatialHoverEffect()
                                .clickable(onClick = onOpenArtistHotSongs)
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
                Text(
                    text = activeLyricSnippet
                        ?: trackAlbum.ifBlank { "轻触封面进入歌词页 · 拖拽自由漫游" },
                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                    color = if (activeLyricSnippet != null) GlassAmberInk else GlassInkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onEnterPlayerStage),
                )
                CapsuleMiniProgressBar(
                    telemetryFlow = telemetryFlow,
                    accentColor = accentColor,
                )
            }

            // Core transport: Prev / Play-Pause / Next (hover-only borderless icons + subtle grey Play).
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SpatialHoverBackingBox(
                    onClick = onPrevTrack,
                    modifier = Modifier.size(34.dp),
                ) {
                    SkipGlyph(forward = false, tint = GlassInkPrimary, size = 13.dp)
                }

                SpatialPlayPauseCircleButton(
                    onClick = onTogglePlayPause,
                    size = 38.dp,
                ) {
                    PlayPauseGlyph(isPlaying = isPlaying, tint = GlassPlayButtonIcon, size = 15.dp)
                }

                SpatialHoverBackingBox(
                    onClick = onNextTrack,
                    modifier = Modifier.size(34.dp),
                ) {
                    SkipGlyph(forward = true, tint = GlassInkPrimary, size = 13.dp)
                }
            }

            // Favorite heart, '+ 歌单' custom playlist circle, & quick mute pills (uniform 34.dp, borderless)
            SpatialHoverBackingBox(
                onClick = onToggleLike,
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
                onClick = onTogglePlaylistPicker,
                active = playlistPickerOpen,
                activeFill = GlassCyanFill,
                modifier = Modifier.size(34.dp),
            ) {
                FolderPlusGlyph(
                    tint = if (playlistPickerOpen) GlassCyanInk else GlassInkPrimary,
                    size = 14.dp,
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

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(24.dp)
                    .background(GlassDivider),
            )

            // Playback order toggle button (experimental compositor-native dwell tooltip).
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

            // Queue button (opens floating queue popover).
            SpatialHoverBackingRow(
                onClick = onToggleQueuePopover,
                active = queueOpen,
                activeFill = GlassChipActiveFill,
                contentPadding = PaddingValues(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.height(34.dp),
            ) {
                QueueListGlyph(tint = GlassInkPrimary, size = 14.dp)
                Text(
                    text = "$queueCount",
                    style = PicoTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                    color = GlassInkSecondary,
                    maxLines = 1,
                )
            }

            // Locate currently playing song on the Bravais wall.
            SpatialHoverBackingBox(
                onClick = onLocatePlaying,
                hoverGroup = locateHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                modifier = Modifier
                    .size(34.dp)
                    .onGloballyPositioned { coords ->
                        locateBtnRootCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
                    },
            ) {
                InwardCrosshairGlyph(tint = GlassInkPrimary, size = 14.dp)
            }

            // Floating lyrics icon-only button with dwell tooltip (keeps GlassNavInk hue).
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

        if (!queueOpen && !playlistPickerOpen && !orderBtnRootCenterXPx.isNaN()) {
            SpatialDwellTooltipPill(
                label = playbackOrderMode.displayName,
                group = orderHoverGroup,
                anchorCenterXPx = orderBtnRootCenterXPx - boxRootLeftPx,
            )
        }
        if (!queueOpen && !playlistPickerOpen && !locateBtnRootCenterXPx.isNaN()) {
            SpatialDwellTooltipPill(
                label = "定位当前曲",
                group = locateHoverGroup,
                anchorCenterXPx = locateBtnRootCenterXPx - boxRootLeftPx,
            )
        }
        if (!queueOpen && !playlistPickerOpen && !companionBtnRootCenterXPx.isNaN()) {
            SpatialDwellTooltipPill(
                label = "悬浮歌词",
                group = companionHoverGroup,
                anchorCenterXPx = companionBtnRootCenterXPx - boxRootLeftPx,
            )
        }
        if (!queueOpen && !playlistPickerOpen && !volBtnRootCenterXPx.isNaN()) {
            SpatialHoverVolumePopover(
                volume = appVolume,
                isMuted = isMuted,
                group = volumeHoverGroup,
                anchorCenterXPx = volBtnRootCenterXPx - boxRootLeftPx,
                speakerPointerHovered = speakerHovered,
                onVolumeChange = { SpatialPlayerRepository.setAppVolume(it) },
            )
        }
    }
}

// Pure lattice, feathered boundary & typography helpers (unit-tested in BravaisInfiniteLatticeTest).
internal fun posMod(value: Long, modulus: Int): Int {
    if (modulus <= 0) return 0
    val m = modulus.toLong()
    return (((value % m) + m) % m).toInt()
}

internal fun posMod(value: Int, modulus: Int): Int = posMod(value.toLong(), modulus)

internal fun selectBlockTemplateIndex(col: Int, row: Int, templateCount: Int = 4): Int =
    posMod(col.toLong() * 3L + row.toLong() * 2L, templateCount)

internal fun mapToroidalItemIndex(col: Int, row: Int, slotIndex: Int, itemCount: Int): Int {
    if (itemCount <= 0) return -1
    val rowStride = if (itemCount > 12) (itemCount / 2).coerceAtLeast(13) else 7
    return posMod(row.toLong() * rowStride.toLong() + col.toLong() * 12L + slotIndex.toLong(), itemCount)
}

internal fun formatCollectionTrackBadge(indexZeroBased: Int, totalCount: Int): String {
    val width = maxOf(2, totalCount.coerceAtLeast(1).toString().length)
    return (indexZeroBased + 1).toString().padStart(width, '0')
}

internal fun computeUniformPopScale(
    tileExtentDp: Float,
    overhangTotalDp: Float = 10f,
    minScale: Float = 1.024f,
    maxScale: Float = 1.078f,
): Float = ((tileExtentDp + overhangTotalDp) / tileExtentDp.coerceAtLeast(1f)).coerceIn(minScale, maxScale)

/**
 * Computes the hover expansion scale for a tile whose cover occupies `(innerExtentDp)` inside a
 * zero-outer-gap slot with `marginPerSideDp` pre-reserved transparent margin per side.
 * Leaves `guardDp` clearance so even hovered tiles never collide or clip against neighbors.
 */
internal fun computePreReservedHoverScale(
    innerExtentDp: Float,
    marginPerSideDp: Float = 4f,
    guardDp: Float = 0.45f,
): Float {
    val safeInner = innerExtentDp.coerceAtLeast(1f)
    val expandTotal = ((marginPerSideDp - guardDp).coerceAtLeast(0f)) * 2f
    return (safeInner + expandTotal) / safeInner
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

internal fun computeTileMinInsetPx(
    tileLeftPx: Float,
    tileTopPx: Float,
    tileWidthPx: Float,
    tileHeightPx: Float,
    safeLeftPx: Float,
    safeTopPx: Float,
    safeRightPx: Float,
    safeBottomPx: Float,
    pivotXPx: Float,
    pivotYPx: Float,
    tiltDeg: Float,
    horizontalOnly: Boolean = true,
): Float {
    val x0 = tileLeftPx
    val y0 = tileTopPx
    val x1 = tileLeftPx + tileWidthPx
    val y1 = tileTopPx + tileHeightPx

    val minX: Float
    val maxX: Float
    val minY: Float
    val maxY: Float

    if (abs(tiltDeg) < 0.01f) {
        minX = x0
        maxX = x1
        minY = y0
        maxY = y1
    } else {
        val rad = Math.toRadians(tiltDeg.toDouble())
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        val dx0 = x0 - pivotXPx
        val dy0 = y0 - pivotYPx
        val dx1 = x1 - pivotXPx
        val dy1 = y1 - pivotYPx

        val ax = pivotXPx + dx0 * c - dy0 * s
        val ay = pivotYPx + dx0 * s + dy0 * c
        val bx = pivotXPx + dx1 * c - dy0 * s
        val by = pivotYPx + dx1 * s + dy0 * c
        val cx = pivotXPx + dx0 * c - dy1 * s
        val cy = pivotYPx + dx0 * s + dy1 * c
        val dx = pivotXPx + dx1 * c - dy1 * s
        val dy = pivotYPx + dx1 * s + dy1 * c

        minX = min(min(ax, bx), min(cx, dx))
        maxX = maxOf(maxOf(ax, bx), maxOf(cx, dx))
        minY = min(min(ay, by), min(cy, dy))
        maxY = maxOf(maxOf(ay, by), maxOf(cy, dy))
    }

    val hInset = min(minX - safeLeftPx, safeRightPx - maxX)
    return if (horizontalOnly) {
        hInset
    } else {
        min(hInset, min(minY - safeTopPx, safeBottomPx - maxY))
    }
}

internal fun computeFeatheredTileAlpha(
    minInsetPx: Float,
    featherBandPx: Float,
    minVisibleAlpha: Float = 0.16f,
): Float {
    if (minInsetPx < 0f) return 0f
    if (featherBandPx <= 0f || minInsetPx >= featherBandPx) return 1f
    val t = (minInsetPx / featherBandPx).coerceIn(0f, 1f)
    val smooth = t * t * (3f - 2f * t)
    return minVisibleAlpha + (1f - minVisibleAlpha) * smooth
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
    val criticalXs = floatArrayOf(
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
    for (cx in criticalXs) {
        val u = (cx - span.minScreenX) / range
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

/**
 * Always-on vertical smoothstep fade alpha for the extended `-4°` Collection editorial spine.
 * Independent of the `渐隐` toggle: returns `0f` outside `[visTopPx..visBottomPx]`, smoothly
 * fades across `topFadePx` at the top and `bottomFadePx` at the bottom, and stays `1f` inside.
 */
internal fun computeCollectionSpineVerticalAlpha(
    yPx: Float,
    visTopPx: Float,
    visBottomPx: Float,
    topFadePx: Float,
    bottomFadePx: Float,
): Float {
    if (yPx <= visTopPx || yPx >= visBottomPx) return 0f
    val topAlpha = if (topFadePx <= 0f) 1f else {
        val t = ((yPx - visTopPx) / topFadePx).coerceIn(0f, 1f)
        t * t * (3f - 2f * t)
    }
    val bottomAlpha = if (bottomFadePx <= 0f) 1f else {
        val t = ((visBottomPx - yPx) / bottomFadePx).coerceIn(0f, 1f)
        t * t * (3f - 2f * t)
    }
    return min(topAlpha, bottomAlpha)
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

internal enum class OffscreenSpineSide { NONE, LEFT, RIGHT }

internal fun resolveOffscreenSpineSide(
    seamLeftPx: Float,
    seamTopPx: Float,
    seamWidthPx: Float,
    seamHeightPx: Float,
    viewportWidthPx: Float,
    edgeTriggerPx: Float,
    pivotXPx: Float,
    pivotYPx: Float,
    tiltDeg: Float,
): OffscreenSpineSide {
    val bounds = computeRotatedTileScreenBounds(
        tileLeft = seamLeftPx,
        tileTop = seamTopPx,
        tileWidth = seamWidthPx,
        tileHeight = seamHeightPx,
        pivotX = pivotXPx,
        pivotY = pivotYPx,
        tiltDeg = tiltDeg,
    )
    return when {
        bounds.maxX <= edgeTriggerPx -> OffscreenSpineSide.LEFT
        bounds.minX >= viewportWidthPx - edgeTriggerPx -> OffscreenSpineSide.RIGHT
        else -> OffscreenSpineSide.NONE
    }
}

@Composable
private fun OffscreenSpineQuickNavPill(
    title: String,
    pointLeft: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val segments = remember(title) { tokenizeVerticalEditorialTitle(title, maxUnits = 10) }
    Column(
        modifier = modifier
            .width(42.dp)
            .liquidGlassBubble(shape = CircleShape, denser = true)
            .spatialHoverEffect()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(GlassNavChipFill),
            contentAlignment = Alignment.Center,
        ) {
            DirectionalChevronGlyph(pointLeft = pointLeft, tint = GlassNavInk, size = 13.dp)
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            segments.forEach { seg ->
                when (seg) {
                    is VerticalTitleSegment.UprightChar -> {
                        Text(
                            text = seg.ch,
                            style = PicoTheme.typography.labelSmall.copy(
                                fontSize = 12.5.sp,
                                lineHeight = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = GlassInkPrimary,
                            maxLines = 1,
                        )
                    }

                    is VerticalTitleSegment.RotatedRun -> {
                        Layout(
                            content = {
                                Text(
                                    text = seg.text,
                                    style = PicoTheme.typography.labelSmall.copy(
                                        fontSize = 10.5.sp,
                                        lineHeight = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = GlassInkPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            },
                            modifier = Modifier.padding(vertical = 2.dp),
                        ) { measurables, _ ->
                            val loose = measurables.first().measure(Constraints())
                            val w = loose.width
                            val h = loose.height
                            layout(width = h, height = w) {
                                loose.placeWithLayer(
                                    x = (h - w) / 2,
                                    y = (w - h) / 2,
                                ) {
                                    rotationZ = 90f
                                }
                            }
                        }
                    }
                }
            }
        }
    }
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
private fun Modifier.optimizedEdgeFadeMask(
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

internal fun lerpBravaisChromeZ(flatDp: Float, domeDp: Float, strength: Float): Float {
    val s = strength.coerceIn(0f, 1f)
    return flatDp + (domeDp - flatDp) * s
}

/**
 * Computes normalized Option A radial convex 3D focal dome factor in [0f..1f].
 * Center equals 1f, perimeter smoothly settles to 0f.
 * In -4° Collection mode, rotates the tile center around (pivotXPx, pivotYPx) first
 * so the convex peak stays anchored on the user's true visual center.
 */
internal fun computeRadialConvexDomeFactor(
    tileCenterXPx: Float,
    tileCenterYPx: Float,
    domeCenterXPx: Float,
    domeCenterYPx: Float,
    radiusXPx: Float,
    radiusYPx: Float,
    pivotXPx: Float = domeCenterXPx,
    pivotYPx: Float = domeCenterYPx,
    tiltDeg: Float = 0f,
): Float {
    if (radiusXPx <= 0f || radiusYPx <= 0f) return 0f
    val screenX: Float
    val screenY: Float
    if (abs(tiltDeg) < 0.01f) {
        screenX = tileCenterXPx
        screenY = tileCenterYPx
    } else {
        val rad = Math.toRadians(tiltDeg.toDouble())
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        val dx = tileCenterXPx - pivotXPx
        val dy = tileCenterYPx - pivotYPx
        screenX = pivotXPx + dx * c - dy * s
        screenY = pivotYPx + dx * s + dy * c
    }
    val normDx = (screenX - domeCenterXPx) / radiusXPx
    val normDy = (screenY - domeCenterYPx) / radiusYPx
    val rSq = normDx * normDx + normDy * normDy
    if (rSq >= 2.6f) return 0f
    val factor = exp(-rSq * 1.55f).coerceIn(0f, 1f)
    return ((factor - 0.018f) / (1f - 0.018f)).coerceIn(0f, 1f)
}

/**
 * Computes Option A radial convex 3D focal dome Z elevation (in dp, strictly >= 0f).
 */
internal fun computeRadialConvexDomeZ(
    tileCenterXPx: Float,
    tileCenterYPx: Float,
    domeCenterXPx: Float,
    domeCenterYPx: Float,
    radiusXPx: Float,
    radiusYPx: Float,
    pivotXPx: Float = domeCenterXPx,
    pivotYPx: Float = domeCenterYPx,
    tiltDeg: Float = 0f,
    maxDomeZDp: Float = MAX_RADIAL_DOME_Z_DP,
): Float {
    if (maxDomeZDp <= 0f) return 0f
    return maxDomeZDp * computeRadialConvexDomeFactor(
        tileCenterXPx, tileCenterYPx, domeCenterXPx, domeCenterYPx,
        radiusXPx, radiusYPx, pivotXPx, pivotYPx, tiltDeg,
    )
}

internal sealed interface VerticalTitleSegment {
    data class UprightChar(val ch: String) : VerticalTitleSegment
    data class RotatedRun(val text: String) : VerticalTitleSegment
}

internal fun tokenizeVerticalEditorialTitle(raw: String, maxUnits: Int = 22): List<VerticalTitleSegment> {
    val text = raw.trim()
    if (text.isEmpty() || maxUnits <= 0) return emptyList()

    val out = mutableListOf<VerticalTitleSegment>()
    var i = 0
    while (i < text.length && out.size < maxUnits) {
        val ch = text[i]
        when {
            ch.isWhitespace() -> i++
            ch.code in 0x21..0x7E -> {
                val start = i
                while (i < text.length) {
                    val cur = text[i]
                    if (cur.code in 0x21..0x7E) {
                        i++
                    } else if (cur == ' ' && i + 1 < text.length && text[i + 1].code in 0x21..0x7E) {
                        i++
                    } else {
                        break
                    }
                }
                val run = text.substring(start, i).trim()
                if (run.isNotEmpty()) out.add(VerticalTitleSegment.RotatedRun(run))
            }

            else -> {
                out.add(VerticalTitleSegment.UprightChar(ch.toString()))
                i++
            }
        }
    }
    if (i < text.length && out.isNotEmpty()) {
        if (out.size >= maxUnits) {
            out[out.lastIndex] = VerticalTitleSegment.UprightChar("…")
        } else {
            out.add(VerticalTitleSegment.UprightChar("…"))
        }
    }
    return out
}

internal fun formatTrackTime(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%02d:%02d".format(min, sec)
}

private data class HoveredBravaisTileKey(
    val col: Int,
    val row: Int,
    val slotIndex: Int,
    val itemIndex: Int,
)

/**
 * Lightweight A+B expanded `6×6` poster quick-action overlay:
 * - Mounted ONLY for the single currently expanded card (0 nodes at rest).
 * - Sized tightly around just the two `36.dp` top-right glass circles (`80.dp × 36.dp`), keeping
 *   the entire rest of the `6×6` poster body 100% physically click-through (A mode).
 * - Tracks live `6×6` card geometry via `graphicsLayer { translationX/Y; alpha }` (0 recompositions)
 *   and reveals after `140ms` over `240ms` (`rise = 12.dp`) matching `WALL_REFLOW_CONTROLS_REVEAL`.
 * - Reports pointer enter/exit via [onHoverQuickActions] so hovering quick actions never collapses the card.
 */
@Composable
private fun BravaisExpandedCardQuickActionsOverlay(
    target: ExpandedReflowTarget,
    reflowController: BravaisBlockReflowController,
    panState: State<Offset>,
    seamWidthDpState: State<Float>,
    tiltDegState: State<Float>,
    viewportWPx: Float,
    viewportHPx: Float,
    hitSafeTopPx: Float,
    hitSafeBottomPx: Float,
    bleedPx: Float,
    isCollectionMode: Boolean,
    tileScale: Float,
    isDaylight: Boolean,
    expandedTrack: TrackItem?,
    expandedPlaylistTile: PlaylistTile?,
    isTrackLiked: Boolean,
    isTilePinned: Boolean,
    onHoverQuickActions: (Boolean) -> Unit,
    onAppendTrackToQueue: (TrackItem) -> Unit,
    onToggleLikeTrack: (TrackItem) -> Unit,
    onPlayPlaylistTile: (PlaylistTile) -> Unit,
    onAppendPlaylistTileToQueue: (PlaylistTile) -> Unit,
    onPinPlaylistTile: (PlaylistTile) -> Unit,
) {
    val density = LocalDensity.current
    val revealAnim = remember(target.blockCol, target.blockRow, target.slotIndex, target.expandedSinceMs) {
        Animatable(0f)
    }
    var buttonsInteractive by remember(target.blockCol, target.blockRow, target.slotIndex, target.expandedSinceMs) {
        mutableStateOf(false)
    }

    LaunchedEffect(target.blockCol, target.blockRow, target.slotIndex, target.expandedSinceMs) {
        revealAnim.snapTo(0f)
        buttonsInteractive = false
        delay(WALL_REFLOW_CONTROLS_DELAY_MS)
        buttonsInteractive = true
        revealAnim.animateTo(
            targetValue = 1f,
            animationSpec = composeTween(
                durationMillis = WALL_REFLOW_CONTROLS_DURATION_MS.toInt(),
                easing = CubicBezierEasing(0.2f, 0.8f, 0.25f, 1f),
            ),
        )
    }

    DisposableEffect(Unit) {
        onDispose { onHoverQuickActions(false) }
    }

    val firstHoverGroup = remember(target.blockCol, target.blockRow, target.slotIndex) {
        SpatialHoverEffectGroup.obtain()
    }
    val secondHoverGroup = remember(target.blockCol, target.blockRow, target.slotIndex) {
        SpatialHoverEffectGroup.obtain()
    }
    val firstCenterXPx = with(density) { 18.dp.toPx() }
    val secondCenterXPx = with(density) { (36.dp + 8.dp + 18.dp).toPx() }

    val glassFill = if (isDaylight) Color(0xE0F6F9FD) else Color(0xBF10131C)
    val glassBorder = if (isDaylight) Color(0xD9FFFFFF) else Color(0x47FFFFFF)
    val iconInk = if (isDaylight) Color(0xFF162840) else Color(0xFFF7F4EE)
    val likedRed = Color(0xFFEF4444)
    val pinnedGold = if (isDaylight) Color(0xFFB45309) else WarmGold

    val isSongMode = expandedTrack != null
    val hasPreloadedPlaylistTracks = expandedPlaylistTile != null && expandedPlaylistTile.preloadedTracks.isNotEmpty()
    val firstTooltip = if (isSongMode) "加入队列" else "播放"
    val secondTooltip = when {
        isSongMode -> if (isTrackLiked) "取消喜欢" else "喜欢"
        hasPreloadedPlaylistTracks -> "加入队列"
        else -> if (isTilePinned) "取消钉选" else "钉在桌面"
    }

    Box(
        modifier = Modifier
            .zOffset { 5.2.dp.toPx() }
            .graphicsLayer {
                val nowMs = reflowController.frameTickMsState.longValue
                val ch = reflowController.primary
                val cellX: Float
                val cellY: Float
                val cellCols: Float
                val cellRows: Float
                if (ch.active &&
                    ch.blockCol == target.blockCol &&
                    ch.blockRow == target.blockRow &&
                    ch.targetExpandedSlot == target.slotIndex
                ) {
                    val p = ch.progress(nowMs)
                    cellX = ch.fromX[target.slotIndex] + (ch.toX[target.slotIndex] - ch.fromX[target.slotIndex]) * p
                    cellY = ch.fromY[target.slotIndex] + (ch.toY[target.slotIndex] - ch.fromY[target.slotIndex]) * p
                    cellCols = ch.fromCols[target.slotIndex] + (ch.toCols[target.slotIndex] - ch.fromCols[target.slotIndex]) * p
                    cellRows = ch.fromRows[target.slotIndex] + (ch.toRows[target.slotIndex] - ch.fromRows[target.slotIndex]) * p
                } else {
                    val settled = ORIENTED_REFLOWS[target.orientation][target.slotIndex][target.slotIndex]
                    cellX = settled.x.toFloat()
                    cellY = settled.y.toFloat()
                    cellCols = settled.cols.toFloat()
                    cellRows = settled.rows.toFloat()
                }
                val pan = panState.value
                val rect = computeBravaisSlotLocalRectPx(
                    blockCol = target.blockCol,
                    blockRow = target.blockRow,
                    cellX = cellX,
                    cellY = cellY,
                    cellCols = cellCols,
                    cellRows = cellRows,
                    panX = pan.x,
                    panY = pan.y,
                    viewportWPx = viewportWPx,
                    viewportHPx = viewportHPx,
                    densityPx = density.density,
                    isCollectionMode = isCollectionMode,
                    seamWidthDp = seamWidthDpState.value,
                    tileScale = tileScale,
                )
                val reveal = revealAnim.value
                val insetPx = 12.dp.toPx()
                val risePx = WALL_REFLOW_CONTROLS_RISE_DP.dp.toPx() * (1f - reveal)
                val quickCenterLocalX = rect.left + rect.width - insetPx - size.width * 0.5f
                val quickCenterLocalY = rect.top + insetPx + size.height * 0.5f
                val tiltDeg = tiltDegState.value
                val screenX: Float
                val screenY: Float
                if (abs(tiltDeg) > 0.001f) {
                    val rad = Math.toRadians(tiltDeg.toDouble())
                    val c = cos(rad).toFloat()
                    val s = sin(rad).toFloat()
                    val dx = quickCenterLocalX - viewportWPx * 0.5f
                    val dy = quickCenterLocalY - viewportHPx * 0.5f
                    screenX = viewportWPx * 0.5f + dx * c - dy * s
                    screenY = viewportHPx * 0.5f + dx * s + dy * c
                } else {
                    screenX = quickCenterLocalX
                    screenY = quickCenterLocalY
                }
                val inSafeViewport = screenX >= 0f && screenX <= viewportWPx &&
                    screenY >= hitSafeTopPx && screenY <= hitSafeBottomPx
                translationX = bleedPx + rect.left + rect.width - size.width - insetPx
                translationY = bleedPx + rect.top + insetPx + risePx
                alpha = if (inSafeViewport) reveal else 0f
            }
            .pointerInput(target.blockCol, target.blockRow, target.slotIndex) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        when (ev.type) {
                            PointerEventType.Enter, PointerEventType.Move -> onHoverQuickActions(true)
                            PointerEventType.Exit -> onHoverQuickActions(false)
                            else -> Unit
                        }
                    }
                }
            },
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Button 1: Song -> `+ 加入队列` | Playlist -> `▶ 播放`
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(glassFill, CircleShape)
                    .border(0.85.dp, glassBorder, CircleShape)
                    .spatialHoverEffectGroup(
                        firstHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                    )
                    .spatialHoverEffect()
                    .clickable(enabled = buttonsInteractive) {
                        if (expandedTrack != null) {
                            onAppendTrackToQueue(expandedTrack)
                        } else if (expandedPlaylistTile != null) {
                            onPlayPlaylistTile(expandedPlaylistTile)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (isSongMode) {
                    QueuePlusGlyph(tint = iconInk, size = 15.dp)
                } else {
                    OutlinePlayGlyph(tint = iconInk, size = 15.dp)
                }
            }

            // Button 2: Song -> `♡ / ♥ 喜欢` | Playlist -> `+ 加入队列` (preloaded) or `★ / ☆ 钉在桌面`
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(glassFill, CircleShape)
                    .border(0.85.dp, glassBorder, CircleShape)
                    .spatialHoverEffectGroup(
                        secondHoverGroup.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder),
                    )
                    .spatialHoverEffect()
                    .clickable(enabled = buttonsInteractive) {
                        when {
                            expandedTrack != null -> onToggleLikeTrack(expandedTrack)
                            expandedPlaylistTile != null && hasPreloadedPlaylistTracks ->
                                onAppendPlaylistTileToQueue(expandedPlaylistTile)
                            expandedPlaylistTile != null -> onPinPlaylistTile(expandedPlaylistTile)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                when {
                    isSongMode -> HeartGlyph(
                        filled = isTrackLiked,
                        tint = if (isTrackLiked) likedRed else iconInk,
                        size = 15.dp,
                    )
                    hasPreloadedPlaylistTracks -> QueuePlusGlyph(tint = iconInk, size = 15.dp)
                    else -> Text(
                        text = if (isTilePinned) "★" else "☆",
                        style = PicoTheme.typography.labelMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = if (isTilePinned) pinnedGold else iconInk,
                        maxLines = 1,
                    )
                }
            }
        }

        if (buttonsInteractive) {
            SpatialDwellTooltipPill(
                label = firstTooltip,
                group = firstHoverGroup,
                anchorCenterXPx = firstCenterXPx,
                dwellMillis = 360,
                placementBelow = true,
                topOffsetDp = 42.dp,
                zOffsetDp = 2.dp,
            )
            SpatialDwellTooltipPill(
                label = secondTooltip,
                group = secondHoverGroup,
                anchorCenterXPx = secondCenterXPx,
                dwellMillis = 360,
                placementBelow = true,
                topOffsetDp = 42.dp,
                zOffsetDp = 2.dp,
            )
        }
    }
}

@Composable
private fun QueuePlusGlyph(
    tint: Color,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier,
) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawBehind {
                val w = this.size.width
                val h = this.size.height
                val stroke = (w * 0.11f).coerceAtLeast(1.4f)
                // Two top queue bars
                drawLine(
                    color = tint,
                    start = Offset(w * 0.12f, h * 0.24f),
                    end = Offset(w * 0.86f, h * 0.24f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.12f, h * 0.50f),
                    end = Offset(w * 0.56f, h * 0.50f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.12f, h * 0.76f),
                    end = Offset(w * 0.44f, h * 0.76f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                // Bottom-right '+' add mark
                val cx = w * 0.74f
                val cy = h * 0.72f
                val arm = w * 0.18f
                drawLine(
                    color = tint,
                    start = Offset(cx - arm, cy),
                    end = Offset(cx + arm, cy),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = tint,
                    start = Offset(cx, cy - arm),
                    end = Offset(cx, cy + arm),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            },
    )
}
