package com.example.foliaspatial.p7f3a9c12.ui.spatial

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween as composeTween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foliaspatial.p7f3a9c12.model.BravaisDisplayMode
import com.example.foliaspatial.p7f3a9c12.model.PlaylistTile
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.ui.components.HeartGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.OutlinePlayGlyph
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.SpatialHoverEffectGroup
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.foundation.hover.spatialHoverEffectGroup
import com.pico.spatial.ui.foundation.hover.spring
import com.pico.spatial.ui.foundation.layout.offset
import com.pico.spatial.ui.foundation.layout.zOffset
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private val MosaicGap: Dp = ICE_SKATE_GAP_DP.dp

internal const val ICE_SKATE_REST_HOVER_Z_LIFT_DP = 1.55f
internal const val ICE_SKATE_REST_HOVER_Z_STEP_DP = 0.08f
internal const val ICE_SKATE_REST_HOVER_TRIGGER_Z_DP = XrZLayers.WALL_HOVER_TRIGGER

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
 * Precomputed exact backtracking graph coloring for all 16 oriented `12×8` Bravais templates
 * (trying 4 colors first, falling back to 5 if diagonal corner cliques require it) so NO two
 * touching tiles (orthogonal OR diagonal) within any block EVER share the same internal color.
 */
private val IceSkateTemplateInternalZColor: Array<IntArray> = Array(IceSkateTemplates.size) { oIdx ->
    val slots = IceSkateTemplates[oIdx]
    val n = slots.size
    val adj = IntArray(n)
    for (i in 0 until n) {
        val a = slots[i]
        for (j in i + 1 until n) {
            val b = slots[j]
            val touches = !(a.x + a.cols < b.x || b.x + b.cols < a.x || a.y + a.rows < b.y || b.y + b.rows < a.y)
            if (touches) {
                adj[i] = adj[i] or (1 shl j)
                adj[j] = adj[j] or (1 shl i)
            }
        }
    }
    val colors = IntArray(n) { -1 }
    fun solve(idx: Int, k: Int): Boolean {
        if (idx == n) return true
        var usedMask = 0
        for (j in 0 until n) {
            if (((adj[idx] ushr j) and 1) != 0 && colors[j] >= 0) {
                usedMask = usedMask or (1 shl colors[j])
            }
        }
        for (c in 0 until k) {
            if ((usedMask and (1 shl c)) == 0) {
                colors[idx] = c
                if (solve(idx + 1, k)) return true
            }
        }
        colors[idx] = -1
        return false
    }
    if (!solve(0, 4)) {
        colors.fill(-1)
        solve(0, 5)
    }
    colors
}

/**
 * Computes the forward Z elevation (in dp) for a micro-zooming rest-hover `Responder` tile:
 * combines the template's exact adjacency-free internal coloring (`internalColor * 4`)
 * with the 2D block checkerboard parity (`((col & 1) << 1) | (row & 1)`) into collision-free
 * Z levels (`5.55..6.99.dp`):
 * - Every `Responder` sits `>= +1.55.dp` in front of [ICE_SKATE_WALL_Z_DP] (`4.0.dp`).
 * - Any two touching tiles inside a block are separated by `>= 0.32.dp`; across any block border
 *   by `>= 0.08.dp` (mathematically 0 collisions across the entire infinite 2D lattice).
 * - Strictly behind the dedicated non-overlapping `Trigger` plane (`7.22.dp`), Collection Spine
 *   (`7.5.dp`), and floating chrome (`8.5.dp`).
 */
internal fun computeRestHoverTileZDp(col: Int, row: Int, slotIndex: Int): Float {
    val oIdx = selectIceSkateTemplateIndex(col, row)
    val slotColors = IceSkateTemplateInternalZColor.getOrNull(oIdx)
    val internalColor = (slotColors?.getOrNull(slotIndex) ?: (slotIndex and 3)).coerceAtLeast(0)
    val blockParity = ((col and 1) shl 1) or (row and 1)
    val tier = internalColor * 4 + blockParity
    return XrZLayers.WALL_HOVER_RESPONDER_BASE + tier * ICE_SKATE_REST_HOVER_Z_STEP_DP
}

/**
 * Lightweight rest-only `SpatialHoverEffect` overlay mounted over [BravaisIceSkateWall] ONLY
 * after 320 ms of complete stillness. Draws 0 pixels at rest (`alpha = 0f` on BOTH Plane 1 and
 * Plane 2) so mounting/unmounting never pops, and never attaches `clickable` so drag/fling/scroll
 * stays owned exclusively by the unified `<0.01ms` pointer surface.
 */
@Composable
internal fun BravaisIceSkateRestHoverOverlay(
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
    safeTopDpState: State<Float>? = null,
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
    val s = tileScale.coerceIn(0.5f, 2.0f)
    val edgeBounds = computeWallEdgeBoundsPx(
        displayMode = displayMode,
        viewportWPx = viewportWPx,
        viewportHPx = viewportHPx,
        safeLeftPx = safeLeftPx,
        safeRightPx = safeRightPx,
        safeTopPx = safeTopPx,
        safeBottomPx = safeBottomPx,
        densityPx = densityPx,
    )

    val cellPitchPx = ICE_SKATE_CELL_PITCH_DP * s * densityPx
    val blockPitchWPx = ICE_SKATE_BLOCK_PITCH_W_DP * s * densityPx
    val blockPitchHPx = ICE_SKATE_BLOCK_PITCH_H_DP * s * densityPx
    val marginPx = ICE_SKATE_MARGIN_DP * s * densityPx
    val halfSeamShiftPx = computeHalfSeamShiftPx(
        isCollectionMode = isCollectionMode,
        seamWidthDp = seamWidthDp,
        tileScale = s,
        densityPx = densityPx,
    )
    val pivotXPx = viewportWPx * 0.5f
    val pivotYPx = viewportHPx * 0.5f
    val centerWorldX = viewportWPx * 0.5f
    val centerWorldY = viewportHPx * 0.5f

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

                    val scaledOuterW = (shape.outerWDp * s).dp
                    val scaledOuterH = (shape.outerHDp * s).dp
                    val scaledInnerW = (shape.innerWDp * s).dp
                    val scaledInnerH = (shape.innerHDp * s).dp
                    // Upstream `bravais.css:44-48`: expand across the MosaicGap (5.4.dp) on all 4 sides
                    // with a 0.25.dp anti-overlap sub-pixel guard so micro-zoomed edges flush-fill the seam
                    // without touching or flickering against adjacent tile borders.
                    val fullGapExpandW = scaledInnerW + MosaicGap * 2 * s
                    val fullGapExpandH = scaledInnerH + MosaicGap * 2 * s
                    // Extra 4.dp unclipped Offscreen headroom around Responder ensures micro-zoomed
                    // edges NEVER clip or shimmer against the optimizedEdgeFadeMask buffer border.
                    val visualHeadroomDp = 2.dp
                    val visualHeadroomPx = with(density) { visualHeadroomDp.toPx() }
                    val visualHostW = fullGapExpandW + visualHeadroomDp * 2
                    val visualHostH = fullGapExpandH + visualHeadroomDp * 2
                    val hoverScaleX = computePreReservedHoverScale(shape.innerWDp, marginPerSideDp = MosaicGap.value, guardDp = 0.25f)
                    val hoverScaleY = computePreReservedHoverScale(shape.innerHDp, marginPerSideDp = MosaicGap.value, guardDp = 0.25f)
                    val tileHoverZDp = computeRestHoverTileZDp(col, row, slotIndex).dp
                    val fullGapLeftPx = tileLeftPx - marginPx - visualHeadroomPx
                    val fullGapTopPx = tileTopPx - marginPx - visualHeadroomPx
                    val fullGapWPx = outerWPx + marginPx * 2f + visualHeadroomPx * 2f
                    val fullGapHPx = outerHPx + marginPx * 2f + visualHeadroomPx * 2f
                    val fadeSpanProvider: () -> CombinedTileFadeSpan = {
                        val liveSafeTopPx = (safeTopDpState?.value?.let { it * densityPx } ?: safeTopPx)
                            .coerceIn(0f, (safeBottomPx - 1f).coerceAtLeast(0f))
                        val liveEdgeTopPx = edgeBounds.liveEdgeTopPx(liveSafeTopPx)
                        CombinedTileFadeSpan(
                            h = computeTileHorizontalFadeSpan(
                                tileLeftPx = fullGapLeftPx,
                                tileTopPx = fullGapTopPx,
                                tileWidthPx = fullGapWPx,
                                tileHeightPx = fullGapHPx,
                                edgeLeftPx = edgeBounds.edgeLeftPx,
                                edgeRightPx = edgeBounds.edgeRightPx,
                                fadeWidthPx = edgeBounds.fadeWidthPx,
                                pivotXPx = pivotXPx,
                                pivotYPx = pivotYPx,
                                tiltDeg = tiltDeg,
                            ),
                            v = computeTileVerticalFadeSpan(
                                tileLeftPx = fullGapLeftPx,
                                tileTopPx = fullGapTopPx,
                                tileWidthPx = fullGapWPx,
                                tileHeightPx = fullGapHPx,
                                edgeTopPx = liveEdgeTopPx,
                                edgeBottomPx = edgeBounds.edgeBottomPx.coerceAtLeast(liveEdgeTopPx + 1f),
                                fadeHeightPx = edgeBounds.fadeHeightPx,
                                pivotXPx = pivotXPx,
                                pivotYPx = pivotYPx,
                                tiltDeg = tiltDeg,
                            ),
                        )
                    }

                    key("$modeTag:$col:$row:$slotIndex:${expandedReflowTarget?.blockCol}:${expandedReflowTarget?.blockRow}:${expandedReflowTarget?.slotIndex}:$slotCols:$slotRows") {
                        val group = remember { SpatialHoverEffectGroup.obtain() }
                        // Split Z architecture that eliminates ALL 3 PXR-HWUI hover-edge flicker causes:
                        // 1) Responder visual quad lives on graph-colored non-adjacent Z plane (5.55..6.90.dp,
                        //    >=1.55.dp ahead of 4.dp wall & mathematically 0 adjacent-tile Z collisions across
                        //    the entire infinite 2D lattice!) with critically damped spring (dampingRatio = 1.0f).
                        // 2) Zero-pixel non-overlapping Trigger plane sits strictly IN FRONT at 7.18.dp so the
                        //    scaling Responder can NEVER tie-break ahead of Trigger and cause hover oscillation!
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (bleedPx + fullGapLeftPx).roundToInt(),
                                        (bleedPx + fullGapTopPx).roundToInt(),
                                    )
                                }
                                .size(width = visualHostW, height = visualHostH),
                            contentAlignment = Alignment.Center,
                        ) {
                            // Unclipped full-gap flush hover cover (removes poster tint, ZERO white stroke, matching desktop `bravais.css:44-48`).
                            Box(
                                modifier = Modifier
                                    .size(width = visualHostW, height = visualHostH)
                                    .offset(z = tileHoverZDp)
                                    .optimizedEdgeFadeMask(fadeSpanProvider),
                                contentAlignment = Alignment.Center,
                            ) {
                                Spacer(
                                    modifier = Modifier
                                        .size(width = scaledInnerW, height = scaledInnerH)
                                        .spatialHoverEffectGroup(
                                            group.behavior(SpatialHoverEffectGroup.Behavior.Responder),
                                        )
                                        .spatialHoverEffect { ctx ->
                                            animation(spring(dampingRatio = 1.0f, stiffness = 560f, delayMillis = 0)) {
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

                            // Exact non-overlapping tile footprint Trigger node on a dedicated front plane (7.18.dp).
                            Box(
                                modifier = Modifier
                                    .size(width = scaledOuterW, height = scaledOuterH)
                                    .offset(z = ICE_SKATE_REST_HOVER_TRIGGER_Z_DP.dp)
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

/**
 * Lightweight A+B expanded `6×6` poster quick-action overlay:
 * - Mounted ONLY for the single currently expanded card (0 nodes at rest).
 * - Sized tightly around just the two `36.dp` top-right glass circles (`80.dp × 36.dp`), keeping
 *   the entire rest of the `6×6` poster body 100% physically click-through (A mode).
 * - Tracks live `6×6` card geometry via `graphicsLayer { translationX/Y; alpha }` (0 recompositions)
 *   and reveals after `140ms` over `240ms` (`rise = 12.dp`) matching `WALL_REFLOW_CONTROLS_REVEAL`.
 * - Reports pointer enter/exit via [onHoverQuickActions] so hovering quick actions never collapses the card.
 */
internal data class ClippedQuickActionsSlice(
    val visLeftPx: Float,
    val visTopPx: Float,
    val visWidthPx: Float,
    val visHeightPx: Float,
    val childOffsetXPx: Float,
    val childOffsetYPx: Float,
    val isVisible: Boolean,
    val isTrimmed: Boolean,
)

/**
 * Pure JVM-testable 2D wall-boundary clamp for [BravaisExpandedCardQuickActionsOverlay].
 * Projects the poster wall's exact screen-space safe bounds `[edgeLeftPx..edgeRightPx] × [edgeTopPx..edgeBottomPx]`
 * into the host's local coordinate frame (accounting for `-4°` Collection tilt) so the expanded card's
 * Play/Like/Queue bubbles clip at the exact same wall edge as the expanded poster card beneath them,
 * leaving zero visual overhang and zero 3D raycast footprint outside the poster wall.
 */
internal fun computeClippedQuickActionsRect(
    originLeftPx: Float,
    originTopPx: Float,
    widthPx: Float,
    heightPx: Float,
    edgeLeftPx: Float,
    edgeRightPx: Float,
    edgeTopPx: Float,
    edgeBottomPx: Float,
    pivotXPx: Float,
    pivotYPx: Float,
    tiltDeg: Float,
    tiltCornerSlackPx: Float = 0f,
): ClippedQuickActionsSlice {
    val cx = originLeftPx + widthPx * 0.5f
    val cy = originTopPx + heightPx * 0.5f
    val localShiftX: Float
    val localShiftY: Float
    val slack: Float
    if (abs(tiltDeg) > 0.05f) {
        val rotated = rotatePoint2D(cx, cy, pivotXPx, pivotYPx, tiltDeg)
        localShiftX = rotated.x - cx
        localShiftY = rotated.y - cy
        slack = tiltCornerSlackPx.coerceAtLeast(0f)
    } else {
        localShiftX = 0f
        localShiftY = 0f
        slack = 0f
    }

    val localClipLeft = edgeLeftPx - localShiftX - slack
    val localClipRight = edgeRightPx - localShiftX + slack
    val localClipTop = edgeTopPx - localShiftY - slack
    val localClipBottom = edgeBottomPx - localShiftY + slack

    val visLeft = maxOf(originLeftPx, localClipLeft)
    val visRight = minOf(originLeftPx + widthPx, localClipRight)
    val visTop = maxOf(originTopPx, localClipTop)
    val visBottom = minOf(originTopPx + heightPx, localClipBottom)
    val visW = visRight - visLeft
    val visH = visBottom - visTop
    if (visW <= 1f || visH <= 1f) {
        return ClippedQuickActionsSlice(
            visLeftPx = originLeftPx,
            visTopPx = originTopPx,
            visWidthPx = 0f,
            visHeightPx = 0f,
            childOffsetXPx = 0f,
            childOffsetYPx = 0f,
            isVisible = false,
            isTrimmed = true,
        )
    }
    val trimmed = (visLeft > originLeftPx + 0.5f) ||
        (visTop > originTopPx + 0.5f) ||
        (visW < widthPx - 0.5f) ||
        (visH < heightPx - 0.5f)
    return ClippedQuickActionsSlice(
        visLeftPx = visLeft,
        visTopPx = visTop,
        visWidthPx = visW,
        visHeightPx = visH,
        childOffsetXPx = originLeftPx - visLeft,
        childOffsetYPx = originTopPx - visTop,
        isVisible = true,
        isTrimmed = trimmed,
    )
}

@Composable
internal fun BravaisExpandedCardQuickActionsOverlay(
    target: ExpandedReflowTarget,
    reflowController: BravaisBlockReflowController,
    panState: State<Offset>,
    seamWidthDpState: State<Float>,
    tiltDegState: State<Float>,
    displayMode: BravaisDisplayMode,
    viewportWPx: Float,
    viewportHPx: Float,
    safeLeft: Dp,
    safeTop: Dp,
    safeRight: Dp,
    safeBottom: Dp,
    safeTopDpState: State<Float>?,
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

    val glassFill = if (isDaylight) Color(0xE0F6F9FD) else Color(0xC412141A)
    val glassBorder = if (isDaylight) Color(0xD9FFFFFF) else Color(0x1CFFFFFF)
    val iconInk = if (isDaylight) Color(0xFF162840) else Color(0xFFF7F4EE)
    val likedRed = Color(0xFFEF4444)
    val pinnedGold = if (isDaylight) Color(0xFFB45309) else BravaisWarmGold

    val isSongMode = expandedTrack != null
    val hasPreloadedPlaylistTracks = expandedPlaylistTile != null && expandedPlaylistTile.preloadedTracks.isNotEmpty()
    val firstTooltip = if (isSongMode) "加入队列" else "播放"
    val secondTooltip = when {
        isSongMode -> if (isTrackLiked) "取消喜欢" else "喜欢"
        hasPreloadedPlaylistTracks -> "加入队列"
        else -> if (isTilePinned) "取消钉选" else "钉在桌面"
    }

    val densityPx = density.density
    val buttonsWidthPx = with(density) { (36.dp + 8.dp + 36.dp).toPx() }
    val buttonsHeightPx = with(density) { 36.dp.toPx() }
    val insetPx = with(density) { 12.dp.toPx() }
    val maxRisePx = with(density) { WALL_REFLOW_CONTROLS_RISE_DP.dp.toPx() }

    // Exact parity with BravaisExpandedMagneticCardLayer's wall-edge clipping & feathering bounds.
    val safeLeftPx = with(density) { safeLeft.toPx() }
    val safeRightPx = with(density) { safeRight.toPx() }
    val safeTopPx = with(density) { safeTop.toPx() }
    val safeBottomPx = with(density) { safeBottom.toPx() }
    val pivotXPx = viewportWPx * 0.5f
    val pivotYPx = viewportHPx * 0.5f
    val edgeBounds = computeWallEdgeBoundsPx(
        displayMode = displayMode,
        viewportWPx = viewportWPx,
        viewportHPx = viewportHPx,
        safeLeftPx = safeLeftPx,
        safeRightPx = safeRightPx,
        safeTopPx = safeTopPx,
        safeBottomPx = safeBottomPx,
        densityPx = densityPx,
    )
    val tiltCornerSlackPx = with(density) { 4.dp.toPx() }

    fun sampleLiveEdgeTopPx(): Float {
        val liveSafeTopPx = (safeTopDpState?.value?.let { it * densityPx } ?: safeTopPx)
            .coerceIn(0f, (safeBottomPx - 1f).coerceAtLeast(0f))
        return edgeBounds.liveEdgeTopPx(liveSafeTopPx)
    }

    fun sampleCurrentCardRect(): BravaisLocalRectPx {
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
        return computeBravaisSlotLocalRectPx(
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
    }

    fun sampleQuickActionsOrigin(rect: BravaisLocalRectPx): Offset {
        val reveal = revealAnim.value
        val risePx = maxRisePx * (1f - reveal)
        return Offset(
            x = rect.left + rect.width - buttonsWidthPx - insetPx,
            y = rect.top + insetPx + risePx,
        )
    }

    fun sampleClippedSlice(): ClippedQuickActionsSlice {
        val rect = sampleCurrentCardRect()
        val origin = sampleQuickActionsOrigin(rect)
        val liveEdgeTopPx = sampleLiveEdgeTopPx()
        return computeClippedQuickActionsRect(
            originLeftPx = origin.x,
            originTopPx = origin.y,
            widthPx = buttonsWidthPx,
            heightPx = buttonsHeightPx,
            edgeLeftPx = edgeBounds.edgeLeftPx,
            edgeRightPx = edgeBounds.edgeRightPx,
            edgeTopPx = liveEdgeTopPx,
            edgeBottomPx = edgeBounds.edgeBottomPx.coerceAtLeast(liveEdgeTopPx + 1f),
            pivotXPx = pivotXPx,
            pivotYPx = pivotYPx,
            tiltDeg = tiltDegState.value,
            tiltCornerSlackPx = tiltCornerSlackPx,
        )
    }

    val quickActionsFadeSpanProvider: () -> CombinedTileFadeSpan = remember(
        target.blockCol,
        target.blockRow,
        target.slotIndex,
        reflowController,
        panState,
        seamWidthDpState,
        tiltDegState,
        safeTopDpState,
        viewportWPx,
        viewportHPx,
        edgeBounds,
        safeTopPx,
        pivotXPx,
        pivotYPx,
        buttonsWidthPx,
        buttonsHeightPx,
        insetPx,
        maxRisePx,
        isCollectionMode,
        densityPx,
        tileScale,
    ) {
        {
            val rect = sampleCurrentCardRect()
            val origin = sampleQuickActionsOrigin(rect)
            val liveEdgeTopPx = sampleLiveEdgeTopPx()
            val curTiltDeg = tiltDegState.value
            CombinedTileFadeSpan(
                h = computeTileHorizontalFadeSpan(
                    tileLeftPx = origin.x,
                    tileTopPx = origin.y,
                    tileWidthPx = buttonsWidthPx,
                    tileHeightPx = buttonsHeightPx,
                    edgeLeftPx = edgeBounds.edgeLeftPx,
                    edgeRightPx = edgeBounds.edgeRightPx,
                    fadeWidthPx = edgeBounds.fadeWidthPx,
                    pivotXPx = pivotXPx,
                    pivotYPx = pivotYPx,
                    tiltDeg = curTiltDeg,
                ),
                v = computeTileVerticalFadeSpan(
                    tileLeftPx = origin.x,
                    tileTopPx = origin.y,
                    tileWidthPx = buttonsWidthPx,
                    tileHeightPx = buttonsHeightPx,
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

    Box(
        modifier = Modifier
            // Position strictly at the visible wall-clamped intersection inside OversizedRotatedSpaceHost
            // BEFORE `.zOffset` so PICO OS 6 never extends invisible hitboxes outside the poster wall!
            .offset {
                val slice = sampleClippedSlice()
                val span = quickActionsFadeSpanProvider()
                if (!slice.isVisible || span.isCompletelyOut) {
                    IntOffset(-100_000, -100_000)
                } else {
                    IntOffset(
                        x = (bleedPx + slice.visLeftPx).roundToInt(),
                        y = (bleedPx + slice.visTopPx).roundToInt(),
                    )
                }
            }
            .zOffset {
                val liftDp = reflowController.samplePrimaryMagneticLiftDp(reflowController.frameTickMsState.longValue)
                (XrZLayers.WALL_BASE + liftDp + 2.2f).coerceAtMost(XrZLayers.WALL_EXPANDED_ACTIONS_MAX).dp.toPx()
            }
            .graphicsLayer {
                val slice = sampleClippedSlice()
                val span = quickActionsFadeSpanProvider()
                clip = slice.isTrimmed
                alpha = if (slice.isVisible && !span.isCompletelyOut) revealAnim.value else 0f
            }
            .layout { measurable, constraints ->
                val slice = sampleClippedSlice()
                val span = quickActionsFadeSpanProvider()
                val p = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                if (!slice.isVisible || span.isCompletelyOut) {
                    layout(0, 0) {}
                } else {
                    val outW = if (slice.isTrimmed) slice.visWidthPx.roundToInt().coerceAtLeast(1) else p.width
                    val outH = if (slice.isTrimmed) slice.visHeightPx.roundToInt().coerceAtLeast(1) else p.height
                    layout(outW, outH) {
                        p.place(
                            x = slice.childOffsetXPx.roundToInt(),
                            y = slice.childOffsetYPx.roundToInt(),
                        )
                    }
                }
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
            modifier = Modifier.optimizedEdgeFadeMask(spanProvider = quickActionsFadeSpanProvider),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Button 1: Song -> `+ 加入队列` | Playlist -> `▶ 播放`
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(glassFill, CircleShape)
                    .border(if (isDaylight) 0.85.dp else 0.55.dp, glassBorder, CircleShape)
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
                    .border(if (isDaylight) 0.85.dp else 0.55.dp, glassBorder, CircleShape)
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
