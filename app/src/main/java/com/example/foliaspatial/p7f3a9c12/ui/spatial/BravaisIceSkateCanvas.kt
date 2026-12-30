package com.example.foliaspatial.p7f3a9c12.ui.spatial

import android.content.Context
import android.graphics.Camera as AndroidCamera
import android.graphics.Color as AndroidColor
import android.graphics.Matrix as AndroidMatrix
import android.graphics.Paint as AndroidPaint
import android.text.StaticLayout
import android.util.LruCache
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.foliaspatial.p7f3a9c12.model.BravaisDisplayMode
import com.pico.spatial.ui.foundation.layout.offset
import java.util.concurrent.atomic.AtomicIntegerArray
import java.util.concurrent.atomic.AtomicLongArray
import java.util.concurrent.atomic.AtomicReferenceArray
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Pure display item contract for [BravaisIceSkateWall] (decoupled from `SpatialBravaisExploreView.kt`
 * so this 100× engine compiles standalone with zero cross-session edit conflicts).
 */
internal const val BRAVAIS_REST_TILE_DIM_ALPHA = 0.34f
private val BravaisRestTileDimColor = Color(0xFF0E0E12)
internal const val BRAVAIS_DAYLIGHT_TILE_MIST_ALPHA = 0.34f
private val BravaisDaylightTileMistColor = Color(0xFFF3F5F8)

private val LiveReflowDarkScrimBrush = Brush.verticalGradient(
    colorStops = arrayOf(
        0.00f to Color(0x0F000000),
        0.28f to Color(0x17000000),
        0.50f to Color(0x4A000000),
        0.72f to Color(0x96030305),
        0.88f to Color(0xD4040406),
        1.00f to Color(0xF0040406),
    ),
    startY = 0f,
    endY = 100f,
)

private val LiveReflowDaylightScrimBrush = Brush.verticalGradient(
    colorStops = arrayOf(
        0.00f to Color(0x00FFFFFF),
        0.32f to Color(0x0DFFFFFF),
        0.54f to Color(0x42FFFFFF),
        0.72f to Color(0xB8FFFFFF),
        0.86f to Color(0xEAFFFFFF),
        1.00f to Color(0xF7FFFFFF),
    ),
    startY = 0f,
    endY = 100f,
)

// Upstream `wall.css:231-235` dual-axis orthogonal scrim brushes for expanded 6×6 focus posters.
private val LiveReflowExpandedLeftDarkScrimBrush = Brush.horizontalGradient(
    colorStops = arrayOf(
        0.00f to Color(0xE0000000),
        0.52f to Color(0x80000000),
        1.00f to Color(0x14000000),
    ),
    startX = 0f,
    endX = 100f,
)

private val LiveReflowExpandedBottomDarkScrimBrush = Brush.verticalGradient(
    colorStops = arrayOf(
        0.54f to Color(0x00000000),
        0.70f to Color(0x42000000),
        0.86f to Color(0x9E000000),
        1.00f to Color(0xDB000000),
    ),
    startY = 0f,
    endY = 100f,
)

private val LiveReflowExpandedLeftDaylightScrimBrush = Brush.horizontalGradient(
    colorStops = arrayOf(
        0.00f to Color(0xE0FFFFFF),
        0.52f to Color(0x80FFFFFF),
        1.00f to Color(0x14FFFFFF),
    ),
    startX = 0f,
    endX = 100f,
)

private val LiveReflowExpandedBottomDaylightScrimBrush = Brush.verticalGradient(
    colorStops = arrayOf(
        0.54f to Color(0x00FFFFFF),
        0.70f to Color(0x42FFFFFF),
        0.86f to Color(0x9EFFFFFF),
        1.00f to Color(0xDBFFFFFF),
    ),
    startY = 0f,
    endY = 100f,
)

internal data class BravaisIceSkateItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val coverUrl: String?,
    val accentColorHex: Long,
    val badgeText: String,
    val isPinned: Boolean,
    val isCurrentTrack: Boolean,
    val onClick: () -> Unit,
    val hasNote: Boolean = false,
    val normalizedCoverUrl: String? = SpatialCoverCache.normalizeUrl(coverUrl),
)

internal data class IceSkateSlot(
    val x: Int,
    val y: Int,
    val cols: Int,
    val rows: Int,
    val shapeIdx: Int,
)

internal data class IceSkateShapeSpec(
    val shapeIdx: Int,
    val cols: Int,
    val rows: Int,
    val outerWDp: Float,
    val outerHDp: Float,
    val innerWDp: Float,
    val innerHDp: Float,
    val baseTierZDp: Float,
    val isHero: Boolean,
    val isMedium: Boolean,
    val showSubtitle: Boolean,
    val textPaddingDp: Float,
    val titleSp: Float,
    val titleLineHeightSp: Float,
    val subtitleSp: Float,
)

internal data class IceSkateHitResult(
    val col: Int,
    val row: Int,
    val slotIndex: Int,
    val itemIndex: Int,
)

internal data class IceSkateVisibleBounds(
    val colMin: Int,
    val colMax: Int,
    val rowMin: Int,
    val rowMax: Int,
)

// Exact Desktop `folia-major` 12×8 Bravais lattice metrics (1:1 parity with SpatialBravaisExploreView.kt).
internal const val ICE_SKATE_BLOCK_COLS = 12
internal const val ICE_SKATE_BLOCK_ROWS = 8
internal const val ICE_SKATE_CELL_DP = 50.4f
internal const val ICE_SKATE_GAP_DP = 5.4f
internal const val ICE_SKATE_MARGIN_DP = ICE_SKATE_GAP_DP * 0.5f // 2.7.dp per side = 5.4.dp resting seam
internal const val ICE_SKATE_CELL_PITCH_DP = ICE_SKATE_CELL_DP + ICE_SKATE_GAP_DP // 55.8.dp
internal const val ICE_SKATE_BLOCK_PITCH_W_DP = ICE_SKATE_CELL_PITCH_DP * ICE_SKATE_BLOCK_COLS // 669.6.dp
internal const val ICE_SKATE_BLOCK_PITCH_H_DP = ICE_SKATE_CELL_PITCH_DP * ICE_SKATE_BLOCK_ROWS // 446.4.dp
internal const val ICE_SKATE_COLLECTION_SEAM_FULL_DP = 216f
internal const val ICE_SKATE_HORIZONTAL_FADE_WIDTH_DP = 192f
internal const val ICE_SKATE_HORIZONTAL_FADE_INSET_DP = 14f
internal const val ICE_SKATE_VERTICAL_FADE_WIDTH_DP = 42f
internal const val ICE_SKATE_VERTICAL_FADE_INSET_DP = 2f
internal const val ICE_SKATE_HOME_TILT_DEG = 0f
internal const val ICE_SKATE_COLLECTION_TILT_DEG = -4f
internal const val ICE_SKATE_ENTRANCE_CREST_DP = 36f

/**
 * Single flat GPU wall Z plane (`SpaceRenderNode`s TOTAL = 1, vs ~168 in Compose node mode).
 * Zero per-frame Z-offset IPC during 90 Hz drag & fling!
 */
internal const val ICE_SKATE_WALL_Z_DP = 4f

internal val IceSkateShapes: Array<IceSkateShapeSpec> = run {
    val distinct = BRAVAIS_SUPPORTED_TILE_SHAPES
    Array(distinct.size) { idx ->
        val (cols, rows) = distinct[idx]
        val outerW = ICE_SKATE_CELL_PITCH_DP * cols
        val outerH = ICE_SKATE_CELL_PITCH_DP * rows
        val innerW = outerW - ICE_SKATE_MARGIN_DP * 2f
        val innerH = outerH - ICE_SKATE_MARGIN_DP * 2f
        val isExpanded6x6 = isExpanded6x6Shape(cols, rows)
        val isTallStrip2x6 = isTallStrip2x6Shape(cols, rows)
        val isHero = isExpanded6x6 || (cols >= 4 && rows >= 3)
        val isMedium = !isHero && (isTallStrip2x6 || cols >= 3 || rows >= 3)
        IceSkateShapeSpec(
            shapeIdx = idx,
            cols = cols,
            rows = rows,
            outerWDp = outerW,
            outerHDp = outerH,
            innerWDp = innerW,
            innerHDp = innerH,
            baseTierZDp = when {
                isExpanded6x6 -> 14f
                isHero -> 12f
                isMedium -> 8f
                else -> 4f
            },
            isHero = isHero,
            isMedium = isMedium,
            showSubtitle = isHero || isMedium,
            textPaddingDp = when {
                isExpanded6x6 -> 16.0f
                isHero -> 11.25f
                isTallStrip2x6 -> 8.0f
                isMedium -> 9.0f
                else -> 7.65f
            },
            titleSp = when {
                isExpanded6x6 -> 19.5f
                isHero -> 14.4f
                isTallStrip2x6 -> 9.4f
                isMedium -> 10.35f
                else -> 9.0f
            },
            titleLineHeightSp = when {
                isExpanded6x6 -> 22.0f
                isHero -> 16.2f
                isTallStrip2x6 -> 11.2f
                isMedium -> 12.15f
                else -> 10.8f
            },
            subtitleSp = when {
                isExpanded6x6 -> 11.2f
                isHero -> 8.55f
                isTallStrip2x6 -> 7.8f
                else -> 8.1f
            },
        )
    }
}

// Flat O(1) zero-allocation lookup table indexed by `cols * 7 + rows` (`cols, rows in 0..6`).
private val IceSkateShapeIndexLookup: IntArray = IntArray(7 * 7) { -1 }.also { table ->
    for (shape in IceSkateShapes) {
        if (shape.cols in 0..6 && shape.rows in 0..6) {
            table[shape.cols * 7 + shape.rows] = shape.shapeIdx
        }
    }
}

internal fun findIceSkateShapeIndex(cols: Int, rows: Int): Int {
    if (cols !in 0..6 || rows !in 0..6) return -1
    return IceSkateShapeIndexLookup[cols * 7 + rows]
}

/** 16 oriented `12×8` templates (`4 base × 4 reflections`) sharing 1:1 slot order with [ORIENTED_REFLOWS]. */
internal val IceSkateTemplates: Array<Array<IceSkateSlot>> = Array(ORIENTED_BASE_TEMPLATES.size) { oIdx ->
    val rawList = ORIENTED_BASE_TEMPLATES[oIdx]
    Array(rawList.size) { sIdx ->
        val r = rawList[sIdx]
        IceSkateSlot(
            x = r.x,
            y = r.y,
            cols = r.cols,
            rows = r.rows,
            shapeIdx = findIceSkateShapeIndex(r.cols, r.rows).coerceAtLeast(0),
        )
    }
}

internal fun iceSkatePosMod(a: Int, n: Int): Int {
    if (n <= 0) return 0
    val r = a % n
    return if (r < 0) r + n else r
}

internal fun selectIceSkateTemplateIndex(col: Int, row: Int, templateCount: Int = IceSkateTemplates.size): Int {
    if (templateCount <= 1) return 0
    if (templateCount == BRAVAIS_ORIENTATION_COUNT) {
        return getBravaisBlockOrientation(col, row)
    }
    return iceSkatePosMod(col + row * 2, templateCount)
}

internal fun mapIceSkateItemIndex(col: Int, row: Int, slotIndex: Int, itemCount: Int): Int {
    if (itemCount <= 0) return -1
    val hash = (col * 37 + row * 59 + slotIndex * 11)
    return iceSkatePosMod(hash, itemCount)
}

internal fun screenToLatticeLocal(
    screenX: Float,
    screenY: Float,
    pivotX: Float,
    pivotY: Float,
    tiltDeg: Float,
): Offset {
    if (abs(tiltDeg) <= 0.001f) return Offset(screenX, screenY)
    val rad = Math.toRadians(-tiltDeg.toDouble())
    val c = cos(rad).toFloat()
    val s = sin(rad).toFloat()
    val dx = screenX - pivotX
    val dy = screenY - pivotY
    return Offset(
        x = pivotX + dx * c - dy * s,
        y = pivotY + dx * s + dy * c,
    )
}

internal fun computeVisibleLatticeBounds(
    panX: Float,
    panY: Float,
    viewportWPx: Float,
    viewportHPx: Float,
    blockPitchWPx: Float,
    blockPitchHPx: Float,
    halfSeamShiftPx: Float,
    tiltDeg: Float,
    extraOverscanPx: Float = 0f,
): IceSkateVisibleBounds {
    val centerWorldX = viewportWPx * 0.5f
    val centerWorldY = viewportHPx * 0.5f
    val tiltPadPx = if (abs(tiltDeg) > 0.01f) {
        val sinT = abs(sin(Math.toRadians(tiltDeg.toDouble()))).toFloat()
        (viewportWPx * 0.55f + viewportHPx * 0.55f) * sinT + 48f
    } else {
        0f
    }
    val pad = extraOverscanPx + tiltPadPx
    val visLeftLocal = -pad - (centerWorldX + panX)
    val visRightLocal = (viewportWPx + pad) - (centerWorldX + panX)
    val visTopLocal = -pad - (centerWorldY + panY)
    val visBottomLocal = (viewportHPx + pad) - (centerWorldY + panY)

    return IceSkateVisibleBounds(
        colMin = floor(((visLeftLocal - halfSeamShiftPx) / blockPitchWPx).toDouble()).toInt(),
        colMax = floor(((visRightLocal + halfSeamShiftPx) / blockPitchWPx).toDouble()).toInt(),
        rowMin = floor((visTopLocal / blockPitchHPx).toDouble()).toInt(),
        rowMax = floor((visBottomLocal / blockPitchHPx).toDouble()).toInt(),
    )
}

internal fun resolveIceSkateBakeTierScale(tileScale: Float): Float = when {
    tileScale < 0.88f -> 0.85f
    tileScale <= 1.12f -> 1.00f
    else -> 1.30f
}

internal data class BravaisLocalRectPx(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
)

/**
 * Computes the exact lattice-local inner pixel rect of a slot (or interpolated reflow cell rect)
 * for pixel-locked overlay anchoring (such as the expanded `6×6` A+B quick-action buttons).
 */
internal fun computeBravaisSlotLocalRectPx(
    blockCol: Int,
    blockRow: Int,
    cellX: Float,
    cellY: Float,
    cellCols: Float,
    cellRows: Float,
    panX: Float,
    panY: Float,
    viewportWPx: Float,
    viewportHPx: Float,
    densityPx: Float,
    isCollectionMode: Boolean,
    seamWidthDp: Float,
    tileScale: Float = 1f,
): BravaisLocalRectPx {
    val s = tileScale.coerceIn(0.5f, 2.0f)
    val cellPitchPx = ICE_SKATE_CELL_PITCH_DP * s * densityPx
    val blockPitchWPx = ICE_SKATE_BLOCK_PITCH_W_DP * s * densityPx
    val blockPitchHPx = ICE_SKATE_BLOCK_PITCH_H_DP * s * densityPx
    val marginPx = ICE_SKATE_MARGIN_DP * s * densityPx
    val halfSeamShiftPx = if (isCollectionMode) (seamWidthDp * 0.5f + ICE_SKATE_MARGIN_DP * s) * densityPx else 0f
    val wingShiftPx = when {
        !isCollectionMode -> 0f
        blockCol < 0 -> -halfSeamShiftPx
        else -> halfSeamShiftPx
    }
    val blockScreenX = viewportWPx * 0.5f + panX + blockCol * blockPitchWPx + wingShiftPx
    val blockScreenY = viewportHPx * 0.5f + panY + blockRow * blockPitchHPx
    val left = blockScreenX + cellX * cellPitchPx + marginPx
    val top = blockScreenY + cellY * cellPitchPx + marginPx
    val width = (cellCols * cellPitchPx - marginPx * 2f).coerceAtLeast(1f)
    val height = (cellRows * cellPitchPx - marginPx * 2f).coerceAtLeast(1f)
    return BravaisLocalRectPx(left = left, top = top, width = width, height = height)
}

/**
 * `< 0.01 ms` zero-allocation mathematical hit test for tapping or hovering tiles instantly
 * even 1 ms after halting a 90 Hz ice-skating fling.
 *
 * When [reflowController] has an active block, checks the expanded `6×6` slot FIRST (matching
 * topmost draw order) and uses live interpolated rects for that block's 12 slots.
 */
internal fun hitTestBravaisIceSkateTile(
    screenX: Float,
    screenY: Float,
    panX: Float,
    panY: Float,
    viewportWPx: Float,
    viewportHPx: Float,
    densityPx: Float,
    itemCount: Int,
    isCollectionMode: Boolean,
    seamWidthDp: Float,
    tiltDeg: Float,
    hitSafeTopPx: Float,
    hitSafeBottomPx: Float,
    tileScale: Float = 1f,
    finiteWallPlan: FiniteWallPlan? = null,
    reflowController: BravaisBlockReflowController? = null,
    reflowNowMs: Long = 0L,
    includeSeamPadding: Boolean = false,
): IceSkateHitResult? {
    if (itemCount <= 0) return null
    if (screenY < hitSafeTopPx || screenY > hitSafeBottomPx) return null

    val pivotX = viewportWPx * 0.5f
    val pivotY = viewportHPx * 0.5f
    val localPt = screenToLatticeLocal(screenX, screenY, pivotX, pivotY, tiltDeg)

    val s = tileScale.coerceIn(0.5f, 2.0f)
    val centerWorldX = viewportWPx * 0.5f
    val centerWorldY = viewportHPx * 0.5f
    val cellPitchPx = ICE_SKATE_CELL_PITCH_DP * s * densityPx
    val blockPitchWPx = ICE_SKATE_BLOCK_PITCH_W_DP * s * densityPx
    val blockPitchHPx = ICE_SKATE_BLOCK_PITCH_H_DP * s * densityPx
    val marginPx = ICE_SKATE_MARGIN_DP * s * densityPx
    val hitInsetPx = if (includeSeamPadding) 0f else marginPx
    val seamMarginFraction = (seamWidthDp / 52f).coerceIn(0f, 1f)
    val curHalfSeamShiftPx = if (isCollectionMode && seamWidthDp > 0.01f) {
        (seamWidthDp * 0.5f + ICE_SKATE_MARGIN_DP * s * seamMarginFraction) * densityPx
    } else {
        0f
    }

    // Reject hits falling inside the central Collection editorial spine band.
    val relFromCenterX = localPt.x - (centerWorldX + panX)
    if (isCollectionMode && abs(relFromCenterX) < curHalfSeamShiftPx) return null

    val worldY = localPt.y - (centerWorldY + panY)
    val row = floor((worldY / blockPitchHPx).toDouble()).toInt()
    val inBlockY = worldY - row * blockPitchHPx

    val wingAdjustedX = when {
        !isCollectionMode -> relFromCenterX
        relFromCenterX < 0f -> relFromCenterX + curHalfSeamShiftPx
        else -> relFromCenterX - curHalfSeamShiftPx
    }
    val col = floor((wingAdjustedX / blockPitchWPx).toDouble()).toInt()
    val inBlockX = wingAdjustedX - col * blockPitchWPx

    val reflowCh = reflowController?.findActiveChannel(col, row)
    if (reflowCh != null) {
        val nowMs = if (reflowNowMs > 0L) reflowNowMs else reflowController.frameTickMsState.longValue
        val p = reflowCh.progress(nowMs)
        val expandedSlot = reflowCh.targetExpandedSlot
        // 1) Check topmost expanded 6×6 card FIRST (matches topmost draw order).
        if (expandedSlot in 0 until BRAVAIS_SLOTS_PER_BLOCK) {
            val rx = reflowCh.fromX[expandedSlot] + (reflowCh.toX[expandedSlot] - reflowCh.fromX[expandedSlot]) * p
            val ry = reflowCh.fromY[expandedSlot] + (reflowCh.toY[expandedSlot] - reflowCh.fromY[expandedSlot]) * p
            val rc = reflowCh.fromCols[expandedSlot] + (reflowCh.toCols[expandedSlot] - reflowCh.fromCols[expandedSlot]) * p
            val rr = reflowCh.fromRows[expandedSlot] + (reflowCh.toRows[expandedSlot] - reflowCh.fromRows[expandedSlot]) * p
            val left = rx * cellPitchPx + hitInsetPx
            val top = ry * cellPitchPx + hitInsetPx
            val right = (rx + rc) * cellPitchPx - hitInsetPx
            val bottom = (ry + rr) * cellPitchPx - hitInsetPx
            if (inBlockX >= left && inBlockX <= right && inBlockY >= top && inBlockY <= bottom) {
                val itemIdx = if (finiteWallPlan != null) {
                    finiteWallPlan.resolveItemIndex(col, row, expandedSlot)
                } else {
                    mapIceSkateItemIndex(col, row, expandedSlot, itemCount)
                }
                if (itemIdx < 0) return null
                return IceSkateHitResult(
                    col = col,
                    row = row,
                    slotIndex = expandedSlot,
                    itemIndex = itemIdx,
                )
            }
        }
        // 2) Check the other 11 reflowing slots in this block using their live interpolated rects.
        for (slotIndex in 0 until BRAVAIS_SLOTS_PER_BLOCK) {
            if (slotIndex == expandedSlot) continue
            val rx = reflowCh.fromX[slotIndex] + (reflowCh.toX[slotIndex] - reflowCh.fromX[slotIndex]) * p
            val ry = reflowCh.fromY[slotIndex] + (reflowCh.toY[slotIndex] - reflowCh.fromY[slotIndex]) * p
            val rc = reflowCh.fromCols[slotIndex] + (reflowCh.toCols[slotIndex] - reflowCh.fromCols[slotIndex]) * p
            val rr = reflowCh.fromRows[slotIndex] + (reflowCh.toRows[slotIndex] - reflowCh.fromRows[slotIndex]) * p
            val left = rx * cellPitchPx + hitInsetPx
            val top = ry * cellPitchPx + hitInsetPx
            val right = (rx + rc) * cellPitchPx - hitInsetPx
            val bottom = (ry + rr) * cellPitchPx - hitInsetPx
            if (inBlockX >= left && inBlockX <= right && inBlockY >= top && inBlockY <= bottom) {
                val itemIdx = if (finiteWallPlan != null) {
                    finiteWallPlan.resolveItemIndex(col, row, slotIndex)
                } else {
                    mapIceSkateItemIndex(col, row, slotIndex, itemCount)
                }
                if (itemIdx < 0) return null
                return IceSkateHitResult(
                    col = col,
                    row = row,
                    slotIndex = slotIndex,
                    itemIndex = itemIdx,
                )
            }
        }
        return null
    }

    val template = IceSkateTemplates[selectIceSkateTemplateIndex(col, row)]
    for (slotIndex in template.indices) {
        val slot = template[slotIndex]
        val left = slot.x * cellPitchPx + hitInsetPx
        val top = slot.y * cellPitchPx + hitInsetPx
        val right = (slot.x + slot.cols) * cellPitchPx - hitInsetPx
        val bottom = (slot.y + slot.rows) * cellPitchPx - hitInsetPx
        if (inBlockX >= left && inBlockX <= right && inBlockY >= top && inBlockY <= bottom) {
            val itemIdx = if (finiteWallPlan != null) {
                finiteWallPlan.resolveItemIndex(col, row, slotIndex)
            } else {
                mapIceSkateItemIndex(col, row, slotIndex, itemCount)
            }
            if (itemIdx < 0) return null
            return IceSkateHitResult(
                col = col,
                row = row,
                slotIndex = slotIndex,
                itemIndex = itemIdx,
            )
        }
    }
    return null
}

/**
 * Zero-allocation `O(1)` lookup table storing pre-baked GPU `HARDWARE` [ImageBitmap]s
 * indexed directly by `itemIdx * shapeCount + shapeIdx`.
 *
 * Eliminates all per-frame `StringBuilder`, key hashing, and `LruCache` synchronization
 * from the 90 Hz `drawBehind` hot path!
 */
internal class BravaisFastTileTable(
    val itemCount: Int,
    val bakeTierScale: Float = 1f,
    val shapeCount: Int = IceSkateShapes.size,
    val isDaylight: Boolean = false,
) {
    private val totalSlots = (itemCount * shapeCount).coerceAtLeast(1)
    private val bitmaps = AtomicReferenceArray<ImageBitmap?>(totalSlots)
    private val states = AtomicIntegerArray(totalSlots) // 0=unrequested, 1=pending, 2=ready
    private val readyUptimeMs = AtomicLongArray(totalSlots) // -1=sync hit (no fade), >0=async bake timestamp
    val bakeRevision = mutableIntStateOf(0)

    fun getFast(itemIdx: Int, shapeIdx: Int): ImageBitmap? {
        if (itemIdx < 0 || itemIdx >= itemCount || shapeIdx < 0 || shapeIdx >= shapeCount) return null
        return bitmaps.get(itemIdx * shapeCount + shapeIdx)
    }

    fun getRevealAlpha(itemIdx: Int, shapeIdx: Int, nowMs: Long): Float {
        if (itemIdx < 0 || itemIdx >= itemCount || shapeIdx < 0 || shapeIdx >= shapeCount) return 1f
        val readyMs = readyUptimeMs.get(itemIdx * shapeCount + shapeIdx)
        if (readyMs <= 0L) return 1f
        val elapsed = (nowMs - readyMs).coerceAtLeast(0L)
        if (elapsed >= ASYNC_COVER_CROSSFADE_MS) {
            readyUptimeMs.set(itemIdx * shapeCount + shapeIdx, -1L)
            return 1f
        }
        val t = elapsed.toFloat() / ASYNC_COVER_CROSSFADE_MS.toFloat()
        return t * t * (3f - 2f * t)
    }

    fun requestBakeIfNeeded(
        context: Context,
        itemIdx: Int,
        shapeIdx: Int,
        items: List<BravaisIceSkateItem>,
        density: Float,
        fontScale: Float,
        scope: CoroutineScope,
        onBaked: () -> Unit,
    ): ImageBitmap? {
        if (itemIdx < 0 || itemIdx >= itemCount || shapeIdx < 0 || shapeIdx >= shapeCount) return null
        val flatIdx = itemIdx * shapeCount + shapeIdx
        bitmaps.get(flatIdx)?.let { return it }
        if (states.get(flatIdx) != 0) return null
        if (!states.compareAndSet(flatIdx, 0, 1)) return bitmaps.get(flatIdx)

        val item = items.getOrNull(itemIdx) ?: run {
            states.set(flatIdx, 0)
            return null
        }
        val shape = IceSkateShapes[shapeIdx]
        val spec = BravaisTileBakeSpec(
            itemId = item.id,
            cols = shape.cols,
            rows = shape.rows,
            innerWidthPx = (shape.innerWDp * bakeTierScale * density).roundToInt().coerceAtLeast(1),
            innerHeightPx = (shape.innerHDp * bakeTierScale * density).roundToInt().coerceAtLeast(1),
            density = density * bakeTierScale,
            fontScale = fontScale,
            title = item.title,
            subtitle = item.subtitle,
            badgeText = item.badgeText,
            showSubtitle = shape.showSubtitle,
            isHero = shape.isHero,
            textPaddingDp = shape.textPaddingDp,
            titleSp = shape.titleSp,
            titleLineHeightSp = shape.titleLineHeightSp,
            subtitleSp = shape.subtitleSp,
            accentColorHex = item.accentColorHex,
            normalizedCoverUrl = SpatialCoverCache.normalizeUrl(item.coverUrl),
            isCurrentTrack = item.isCurrentTrack,
            isPinned = item.isPinned,
            isDaylight = isDaylight,
        )
        val cacheKey = buildTileBakeCacheKey(spec)
        val syncHit = BravaisTileTextureCache.getMemory(cacheKey)
        if (syncHit != null) {
            bitmaps.set(flatIdx, syncHit)
            readyUptimeMs.set(flatIdx, -1L)
            states.set(flatIdx, 2)
            return syncHit
        }

        val appCtx = context.applicationContext
        scope.launch(Dispatchers.Default) {
            try {
                val bmp = BravaisTileTextureCache.getOrBake(appCtx, spec)
                bitmaps.set(flatIdx, bmp)
                readyUptimeMs.set(flatIdx, android.os.SystemClock.uptimeMillis())
                states.set(flatIdx, 2)
                scope.launch(Dispatchers.Main.immediate) {
                    bakeRevision.intValue += 1
                    onBaked()
                }
            } catch (_: Throwable) {
                states.set(flatIdx, 0)
            }
        }
        return null
    }

    companion object {
        const val ASYNC_COVER_CROSSFADE_MS = 260L
    }

    /**
     * Eagerly warms the initially visible lattice plus a 1-block surrounding ring so tiles
     * are already resident in GPU `HARDWARE` VRAM before the user's first drag.
     */
    fun prewarmInitialRing(
        context: Context,
        items: List<BravaisIceSkateItem>,
        panX: Float,
        panY: Float,
        viewportWPx: Float,
        viewportHPx: Float,
        density: Float,
        fontScale: Float,
        isCollectionMode: Boolean,
        tiltDeg: Float,
        scope: CoroutineScope,
        onBaked: () -> Unit,
        tileScale: Float = 1f,
        finiteWallPlan: FiniteWallPlan? = null,
    ) {
        if (items.isEmpty()) return
        val s = tileScale.coerceIn(0.5f, 2.0f)
        val halfSeamPx = if (isCollectionMode) (ICE_SKATE_COLLECTION_SEAM_FULL_DP * 0.5f + ICE_SKATE_MARGIN_DP * s) * density else 0f
        val bounds = computeVisibleLatticeBounds(
            panX = panX,
            panY = panY,
            viewportWPx = viewportWPx,
            viewportHPx = viewportHPx,
            blockPitchWPx = ICE_SKATE_BLOCK_PITCH_W_DP * s * density,
            blockPitchHPx = ICE_SKATE_BLOCK_PITCH_H_DP * s * density,
            halfSeamShiftPx = halfSeamPx,
            tiltDeg = tiltDeg,
            extraOverscanPx = ICE_SKATE_BLOCK_PITCH_W_DP * s * density * 0.5f,
        )
        for (row in bounds.rowMin..bounds.rowMax) {
            for (col in bounds.colMin..bounds.colMax) {
                val template = IceSkateTemplates[selectIceSkateTemplateIndex(col, row)]
                for (slotIndex in template.indices) {
                    val slot = template[slotIndex]
                    val itemIdx = if (finiteWallPlan != null) {
                        finiteWallPlan.resolveItemIndex(col, row, slotIndex)
                    } else {
                        mapIceSkateItemIndex(col, row, slotIndex, items.size)
                    }
                    if (itemIdx < 0) continue
                    requestBakeIfNeeded(context, itemIdx, slot.shapeIdx, items, density, fontScale, scope, onBaked)
                }
            }
        }
    }
}

private fun buildStaticHorizontalFadeBrush(
    viewportWPx: Float,
    isFeathered: Boolean,
    safeLeftPx: Float,
    safeRightPx: Float,
    densityPx: Float,
): Brush {
    val w = viewportWPx.coerceAtLeast(1f)
    if (!isFeathered) {
        val l = (safeLeftPx / w).coerceIn(0f, 0.49f)
        val r = (safeRightPx / w).coerceIn(0.51f, 1f)
        return Brush.horizontalGradient(
            colorStops = arrayOf(
                0f to Color.Transparent,
                (l - 0.001f).coerceAtLeast(0f) to Color.Transparent,
                l to Color.Black,
                r to Color.Black,
                (r + 0.001f).coerceAtMost(1f) to Color.Transparent,
                1f to Color.Transparent,
            ),
            startX = 0f,
            endX = w,
        )
    }
    val insetPx = ICE_SKATE_HORIZONTAL_FADE_INSET_DP * densityPx
    val fadePx = ICE_SKATE_HORIZONTAL_FADE_WIDTH_DP * densityPx
    val l0 = (insetPx / w).coerceIn(0f, 0.45f)
    val l1 = ((insetPx + fadePx * 0.25f) / w).coerceIn(l0, 0.47f)
    val l2 = ((insetPx + fadePx * 0.50f) / w).coerceIn(l1, 0.48f)
    val l3 = ((insetPx + fadePx * 0.75f) / w).coerceIn(l2, 0.49f)
    val l4 = ((insetPx + fadePx) / w).coerceIn(l3, 0.50f)
    val r4 = (1f - l4).coerceAtLeast(l4)
    val r3 = (1f - l3).coerceAtLeast(r4)
    val r2 = (1f - l2).coerceAtLeast(r3)
    val r1 = (1f - l1).coerceAtLeast(r2)
    val r0 = (1f - l0).coerceAtLeast(r1)
    return Brush.horizontalGradient(
        colorStops = arrayOf(
            0f to Color.Transparent,
            l0 to Color.Transparent,
            l1 to Color.Black.copy(alpha = 0.156f),
            l2 to Color.Black.copy(alpha = 0.50f),
            l3 to Color.Black.copy(alpha = 0.844f),
            l4 to Color.Black,
            r4 to Color.Black,
            r3 to Color.Black.copy(alpha = 0.844f),
            r2 to Color.Black.copy(alpha = 0.50f),
            r1 to Color.Black.copy(alpha = 0.156f),
            r0 to Color.Transparent,
            1f to Color.Transparent,
        ),
        startX = 0f,
        endX = w,
    )
}

private fun buildStaticVerticalFadeBrush(
    viewportHPx: Float,
    isFeathered: Boolean,
    safeTopPx: Float,
    safeBottomPx: Float,
    densityPx: Float,
): Brush {
    val h = viewportHPx.coerceAtLeast(1f)
    if (!isFeathered) {
        val t = (safeTopPx / h).coerceIn(0f, 0.49f)
        val b = (safeBottomPx / h).coerceIn(0.51f, 1f)
        return Brush.verticalGradient(
            colorStops = arrayOf(
                0f to Color.Transparent,
                (t - 0.001f).coerceAtLeast(0f) to Color.Transparent,
                t to Color.Black,
                b to Color.Black,
                (b + 0.001f).coerceAtMost(1f) to Color.Transparent,
                1f to Color.Transparent,
            ),
            startY = 0f,
            endY = h,
        )
    }
    val insetPx = ICE_SKATE_VERTICAL_FADE_INSET_DP * densityPx
    val fadePx = ICE_SKATE_VERTICAL_FADE_WIDTH_DP * densityPx
    val t0 = ((safeTopPx + insetPx) / h).coerceIn(0f, 0.45f)
    val t1 = ((safeTopPx + insetPx + fadePx * 0.5f) / h).coerceIn(t0, 0.48f)
    val t2 = ((safeTopPx + insetPx + fadePx) / h).coerceIn(t1, 0.50f)
    val b2 = ((safeBottomPx - insetPx - fadePx) / h).coerceIn(t2, 0.96f)
    val b1 = ((safeBottomPx - insetPx - fadePx * 0.5f) / h).coerceIn(b2, 0.99f)
    val b0 = ((safeBottomPx - insetPx) / h).coerceIn(b1, 1f)
    return Brush.verticalGradient(
        colorStops = arrayOf(
            0f to Color.Transparent,
            t0 to Color.Transparent,
            t1 to Color.Black.copy(alpha = 0.50f),
            t2 to Color.Black,
            b2 to Color.Black,
            b1 to Color.Black.copy(alpha = 0.50f),
            b0 to Color.Transparent,
            1f to Color.Transparent,
        ),
        startY = 0f,
        endY = h,
    )
}

private class VerticalFadeBrushCache {
    private var cachedSafeTopPx = Float.NaN
    private var cachedBrush: Brush? = null

    fun get(
        safeTopPx: Float,
        viewportHPx: Float,
        isFeathered: Boolean,
        safeBottomPx: Float,
        densityPx: Float,
    ): Brush {
        val cur = cachedBrush
        if (cur != null && abs(safeTopPx - cachedSafeTopPx) <= 0.25f) {
            return cur
        }
        val rebuilt = buildStaticVerticalFadeBrush(
            viewportHPx = viewportHPx,
            isFeathered = isFeathered,
            safeTopPx = safeTopPx,
            safeBottomPx = safeBottomPx,
            densityPx = densityPx,
        )
        cachedSafeTopPx = safeTopPx
        cachedBrush = rebuilt
        return rebuilt
    }
}

/**
 * 100× Zero-Recomposition GPU Bravais Tile Wall Renderer.
 *
 * Architectural breakthrough vs legacy `BravaisLatticeTilesLayer`:
 * - **Always 1 single flat `SpaceRenderNode`** at [ICE_SKATE_WALL_Z_DP] (`4.dp`) with zero Z-IPC
 *   during drag/fling, zero `OversizedRotatedSpaceHost`, and at most **1 static `DstIn` FBO**
 *   (only in `FEATHERED_BORDERLESS`; `CLASSIC_RECT` uses `clipRect` with 0 FBOs!).
 * - **Zero recompositions** during 90 Hz drag/fling/scroll (`panState` read exclusively in `drawBehind`).
 * - **Zero allocations** in the hot draw loop (pre-indexed `IceSkateTemplates` + `BravaisFastTileTable`).
 * - **Pixel-exact `0°` screen-space `DstIn` feathering** stays 100% locked across drag, fling, and `-4°` tilt.
 */
@Composable
internal fun BravaisIceSkateWall(
    displayItems: List<BravaisIceSkateItem>,
    isCollectionMode: Boolean,
    displayMode: BravaisDisplayMode,
    isWaiting: Boolean,
    viewportW: Dp,
    viewportH: Dp,
    safeLeft: Dp,
    safeTop: Dp,
    safeRight: Dp,
    safeBottom: Dp,
    tiltDegState: State<Float>,
    panState: State<Offset>,
    seamWidthDpState: State<Float>,
    entranceProgressState: State<Float>,
    modifier: Modifier = Modifier,
    tileScale: Float = 1f,
    posterTintEnabled: Boolean = true,
    backdropColor: Color = Color.Transparent,
    backdropOpacity: Float = 0f,
    isDaylight: Boolean = false,
    externalFastTable: BravaisFastTileTable? = null,
    finiteWallPlan: FiniteWallPlan? = null,
    wallTransition: BravaisWallTransitionController? = null,
    reflowController: BravaisBlockReflowController? = null,
    safeTopDpState: State<Float>? = null,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val densityPx = density.density
    val fontScale = density.fontScale
    val scope = rememberCoroutineScope()

    val s = tileScale.coerceIn(0.5f, 2.0f)
    val bakeTierScale = resolveIceSkateBakeTierScale(s)
    val viewportWPx = with(density) { viewportW.toPx() }.coerceAtLeast(1f)
    val viewportHPx = with(density) { viewportH.toPx() }.coerceAtLeast(1f)
    val safeLeftPx = with(density) { safeLeft.toPx() }
    val safeRightPx = with(density) { safeRight.toPx() }
    val safeTopPx = with(density) { safeTop.toPx() }
    val safeBottomPx = with(density) { safeBottom.toPx() }
    val isFeathered = displayMode == BravaisDisplayMode.FEATHERED_BORDERLESS

    val bakeVersionState = remember { mutableIntStateOf(0) }
    val crossfadeNowMsState = remember { mutableLongStateOf(0L) }
    val fastTable = externalFastTable ?: remember(displayItems, bakeTierScale, isDaylight) {
        BravaisFastTileTable(
            displayItems.size,
            bakeTierScale = bakeTierScale,
            isDaylight = isDaylight,
        )
    }
    val flipCamera = remember {
        AndroidCamera().apply { setLocation(0f, 0f, -18f) }
    }
    val flipMatrix = remember { AndroidMatrix() }
    val reflowRect4 = remember { FloatArray(4) }

    // Lightweight 280ms frame invalidation loop whenever an async cover bake finishes
    // (including pre-bakes triggered directly on fastTable from SpatialBravaisExploreView!)
    // so 260ms cover crossfades animate smoothly and never leave stale gray placeholders.
    val combinedBakeRev = bakeVersionState.intValue + fastTable.bakeRevision.intValue
    LaunchedEffect(combinedBakeRev) {
        if (combinedBakeRev == 0) return@LaunchedEffect
        val startMs = android.os.SystemClock.uptimeMillis()
        while (true) {
            val nowMs = withFrameNanos { android.os.SystemClock.uptimeMillis() }
            crossfadeNowMsState.longValue = nowMs
            if (nowMs - startMs >= 280L) break
        }
    }

    LaunchedEffect(fastTable, viewportWPx, viewportHPx, densityPx, fontScale, isCollectionMode, bakeTierScale, finiteWallPlan) {
        val p = panState.value
        fastTable.prewarmInitialRing(
            context = context,
            items = displayItems,
            panX = p.x,
            panY = p.y,
            viewportWPx = viewportWPx,
            viewportHPx = viewportHPx,
            density = densityPx,
            fontScale = fontScale,
            isCollectionMode = isCollectionMode,
            tiltDeg = tiltDegState.value,
            scope = scope,
            onBaked = { bakeVersionState.intValue += 1 },
            tileScale = s,
            finiteWallPlan = finiteWallPlan,
        )
    }

    val horizontalFadeBrush = remember(viewportWPx, isFeathered, safeLeftPx, safeRightPx, densityPx) {
        buildStaticHorizontalFadeBrush(viewportWPx, isFeathered, safeLeftPx, safeRightPx, densityPx)
    }
    val verticalFadeCache = remember(viewportHPx, isFeathered, safeBottomPx, densityPx) {
        VerticalFadeBrushCache()
    }

    val cellPitchPx = ICE_SKATE_CELL_PITCH_DP * s * densityPx
    val blockPitchWPx = ICE_SKATE_BLOCK_PITCH_W_DP * s * densityPx
    val blockPitchHPx = ICE_SKATE_BLOCK_PITCH_H_DP * s * densityPx
    val marginPx = ICE_SKATE_MARGIN_DP * s * densityPx
    val pivotXPx = viewportWPx * 0.5f
    val pivotYPx = viewportHPx * 0.5f
    val centerXPx = viewportWPx * 0.5f
    val rippleRadiusXPx = (viewportWPx * 0.54f).coerceAtLeast(1f)
    val rippleRadiusYPx = (viewportHPx * 0.58f).coerceAtLeast(1f)

    Box(modifier = modifier.fillMaxSize()) {
        // Offscreen DstIn FBO is required ONLY in FEATHERED_BORDERLESS so tiles clip & feather cleanly.
        // In CLASSIC_RECT, clipRect in 0° screen space needs 0 FBOs and gives a razor-sharp inner edge!
        val needsEdgeFadeFbo = isFeathered
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .offset(z = ICE_SKATE_WALL_Z_DP.dp)
                .then(
                    if (needsEdgeFadeFbo) {
                        Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    } else {
                        Modifier
                    },
                )
                .drawBehind {
                    // Read draw-phase states directly (zero recomposition!).
                    val pan = panState.value
                    val tiltDeg = tiltDegState.value
                    val seamWidthDp = seamWidthDpState.value
                    val ep = entranceProgressState.value
                    val nowMs = crossfadeNowMsState.longValue
                    val liveSafeTopPx = (safeTopDpState?.value?.let { it * densityPx } ?: safeTopPx)
                        .coerceIn(0f, (safeBottomPx - 1f).coerceAtLeast(0f))
                    val liveCenterYPx = (liveSafeTopPx + safeBottomPx) * 0.5f
                    val txActive = wallTransition?.isActiveState?.value == true
                    val txElapsedMs = if (txActive) wallTransition!!.elapsedMsState.floatValue else 0f
                    val txSnap = if (txActive) wallTransition!!.snapshot else null
                    val txKind = if (txActive) wallTransition!!.kind else BravaisWallTransitionKind.NONE
                    val txOrigin = if (txActive) wallTransition!!.originScreenPx else Offset.Zero
                    val txRadial = if (txActive) wallTransition!!.radialFlip else true
                    val reflowNowMs = reflowController?.frameTickMsState?.longValue ?: 0L
                    @Suppress("UNUSED_VARIABLE")
                    val bakeRev = bakeVersionState.intValue + fastTable.bakeRevision.intValue

                    val seamMarginFraction = (seamWidthDp / 52f).coerceIn(0f, 1f)
                    val liveHalfSeamShiftPx = if (seamWidthDp > 0.01f) {
                        (seamWidthDp * 0.5f + ICE_SKATE_MARGIN_DP * s * seamMarginFraction) * densityPx
                    } else {
                        0f
                    }
                    val liveHasSeam = liveHalfSeamShiftPx > 0.01f
                    val effectiveHalfSeamShiftPx = if (isCollectionMode || txActive) liveHalfSeamShiftPx else 0f
                    val effectiveHasSeam = effectiveHalfSeamShiftPx > 0.01f

                    val bounds = computeVisibleLatticeBounds(
                        panX = pan.x,
                        panY = pan.y,
                        viewportWPx = viewportWPx,
                        viewportHPx = viewportHPx,
                        blockPitchWPx = blockPitchWPx,
                        blockPitchHPx = blockPitchHPx,
                        halfSeamShiftPx = effectiveHalfSeamShiftPx,
                        tiltDeg = tiltDeg,
                        extraOverscanPx = cellPitchPx * 1.5f,
                    )
                    val centerWorldX = viewportWPx * 0.5f
                    val centerWorldY = viewportHPx * 0.5f
                    val effectiveBgAlpha = if (backdropColor.alpha > 0.001f) {
                        (backdropOpacity.coerceIn(0f, 1f) * (ep * 1.15f).coerceIn(0f, 1f)).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    val liftPx = WALL_WAVE_LIFT_DP * s * densityPx
                    val stageReturnLiftPx = STAGE_RETURN_LIFT_DP * s * densityPx

                    fun DrawScope.renderWallPasses() {
                        val canRunTx = txActive &&
                            txKind != BravaisWallTransitionKind.NONE &&
                            (txSnap != null || txKind == BravaisWallTransitionKind.STAGE_RETURN_LIFT_IN)
                        if (canRunTx) {
                            val isUnifiedSingleWallFlip = txSnap != null && (
                                txKind == BravaisWallTransitionKind.FLIP_ENTER_COLLECTION ||
                                    txKind == BravaisWallTransitionKind.FLIP_EXIT_COLLECTION
                                )
                            val unifiedPan = if (isUnifiedSingleWallFlip) {
                                val panT = solveCubicBezierY((txElapsedMs / 250f).coerceIn(0f, 1f), 0.4f, 0f, 0.2f, 1f)
                                Offset(
                                    x = txSnap!!.pan.x + (pan.x - txSnap.pan.x) * panT,
                                    y = txSnap.pan.y + (pan.y - txSnap.pan.y) * panT,
                                )
                            } else {
                                pan
                            }

                            if (txKind != BravaisWallTransitionKind.STAGE_RETURN_LIFT_IN && txSnap != null) {
                                val snapS = if (isUnifiedSingleWallFlip) s else txSnap.tileScale.coerceIn(0.5f, 2.0f)
                                val snapCellPitch = if (isUnifiedSingleWallFlip) cellPitchPx else ICE_SKATE_CELL_PITCH_DP * snapS * densityPx
                                val snapBlockW = if (isUnifiedSingleWallFlip) blockPitchWPx else ICE_SKATE_BLOCK_PITCH_W_DP * snapS * densityPx
                                val snapBlockH = if (isUnifiedSingleWallFlip) blockPitchHPx else ICE_SKATE_BLOCK_PITCH_H_DP * snapS * densityPx
                                val snapMargin = if (isUnifiedSingleWallFlip) marginPx else ICE_SKATE_MARGIN_DP * snapS * densityPx
                                val snapHalfSeam = if (isUnifiedSingleWallFlip) {
                                    liveHalfSeamShiftPx
                                } else if (txSnap.isCollectionMode) {
                                    (txSnap.seamWidthDp * 0.5f + ICE_SKATE_MARGIN_DP * snapS) * densityPx
                                } else {
                                    0f
                                }
                                val snapHasSeam = if (isUnifiedSingleWallFlip) liveHasSeam else txSnap.isCollectionMode
                                val snapTiltDeg = if (isUnifiedSingleWallFlip) tiltDeg else txSnap.tiltDeg
                                val snapPan = if (isUnifiedSingleWallFlip) unifiedPan else txSnap.pan
                                val snapBounds = computeVisibleLatticeBounds(
                                    panX = snapPan.x,
                                    panY = snapPan.y,
                                    viewportWPx = viewportWPx,
                                    viewportHPx = viewportHPx,
                                    blockPitchWPx = snapBlockW,
                                    blockPitchHPx = snapBlockH,
                                    halfSeamShiftPx = snapHalfSeam,
                                    tiltDeg = snapTiltDeg,
                                    extraOverscanPx = snapCellPitch * 1.5f,
                                )
                                val outPass = BravaisTransitionDrawPass(
                                    kind = txKind,
                                    elapsedMs = txElapsedMs,
                                    passIsIncoming = false,
                                    originX = txOrigin.x,
                                    originY = txOrigin.y,
                                    radialMode = txRadial,
                                    viewportLeftPx = safeLeftPx,
                                    viewportTopPx = liveSafeTopPx,
                                    liftPx = liftPx,
                                    camera = flipCamera,
                                    matrix = flipMatrix,
                                )
                                withTransform({
                                    if (abs(snapTiltDeg) > 0.01f) {
                                        rotate(degrees = snapTiltDeg, pivot = Offset(pivotXPx, pivotYPx))
                                    }
                                }) {
                                    drawVisibleSliceTiles(
                                        bounds = snapBounds,
                                        pan = snapPan,
                                        centerWorldX = centerWorldX,
                                        centerWorldY = centerWorldY,
                                        blockPitchWPx = snapBlockW,
                                        blockPitchHPx = snapBlockH,
                                        cellPitchPx = snapCellPitch,
                                        marginPx = snapMargin,
                                        halfSeamShiftPx = snapHalfSeam,
                                        isCollectionMode = snapHasSeam,
                                        isWaiting = false,
                                        posterTintEnabled = posterTintEnabled,
                                        isDaylight = txSnap.isDaylight,
                                        centerXPx = centerXPx,
                                        centerYPx = liveCenterYPx,
                                        rippleRadiusXPx = rippleRadiusXPx,
                                        rippleRadiusYPx = rippleRadiusYPx,
                                        entranceProgress = 1f,
                                        nowMs = nowMs,
                                        densityPx = densityPx,
                                        tileScale = snapS,
                                        fontScale = fontScale,
                                        displayItems = txSnap.items,
                                        fastTable = txSnap.fastTable,
                                        context = context,
                                        scope = scope,
                                        onBaked = { bakeVersionState.intValue += 1 },
                                        finiteWallPlan = txSnap.finiteWallPlan,
                                        transitionPass = outPass,
                                    )
                                }
                            }

                            val inPan = if (isUnifiedSingleWallFlip) unifiedPan else pan
                            val inHalfSeam = if (isUnifiedSingleWallFlip) liveHalfSeamShiftPx else effectiveHalfSeamShiftPx
                            val inHasSeam = if (isUnifiedSingleWallFlip) liveHasSeam else effectiveHasSeam
                            val inBounds = if (isUnifiedSingleWallFlip) {
                                computeVisibleLatticeBounds(
                                    panX = inPan.x,
                                    panY = inPan.y,
                                    viewportWPx = viewportWPx,
                                    viewportHPx = viewportHPx,
                                    blockPitchWPx = blockPitchWPx,
                                    blockPitchHPx = blockPitchHPx,
                                    halfSeamShiftPx = inHalfSeam,
                                    tiltDeg = tiltDeg,
                                    extraOverscanPx = cellPitchPx * 1.5f,
                                )
                            } else {
                                bounds
                            }
                            val inPass = BravaisTransitionDrawPass(
                                kind = txKind,
                                elapsedMs = txElapsedMs,
                                passIsIncoming = true,
                                originX = txOrigin.x,
                                originY = txOrigin.y,
                                radialMode = txRadial,
                                viewportLeftPx = safeLeftPx,
                                viewportTopPx = liveSafeTopPx,
                                liftPx = if (txKind == BravaisWallTransitionKind.STAGE_RETURN_LIFT_IN) stageReturnLiftPx else liftPx,
                                camera = flipCamera,
                                matrix = flipMatrix,
                            )
                            withTransform({
                                if (abs(tiltDeg) > 0.01f) {
                                    rotate(degrees = tiltDeg, pivot = Offset(pivotXPx, pivotYPx))
                                }
                            }) {
                                drawVisibleSliceTiles(
                                    bounds = inBounds,
                                    pan = inPan,
                                    centerWorldX = centerWorldX,
                                    centerWorldY = centerWorldY,
                                    blockPitchWPx = blockPitchWPx,
                                    blockPitchHPx = blockPitchHPx,
                                    cellPitchPx = cellPitchPx,
                                    marginPx = marginPx,
                                    halfSeamShiftPx = inHalfSeam,
                                    isCollectionMode = inHasSeam,
                                    isWaiting = isWaiting,
                                    posterTintEnabled = posterTintEnabled,
                                    isDaylight = isDaylight,
                                    centerXPx = centerXPx,
                                    centerYPx = liveCenterYPx,
                                    rippleRadiusXPx = rippleRadiusXPx,
                                    rippleRadiusYPx = rippleRadiusYPx,
                                    entranceProgress = 1f,
                                    nowMs = nowMs,
                                    densityPx = densityPx,
                                    tileScale = s,
                                    fontScale = fontScale,
                                    displayItems = displayItems,
                                    fastTable = fastTable,
                                    context = context,
                                    scope = scope,
                                    onBaked = { bakeVersionState.intValue += 1 },
                                    finiteWallPlan = finiteWallPlan,
                                    transitionPass = inPass,
                                )
                            }
                        } else {
                            withTransform({
                                if (abs(tiltDeg) > 0.01f) {
                                    rotate(degrees = tiltDeg, pivot = Offset(pivotXPx, pivotYPx))
                                }
                            }) {
                                drawVisibleSliceTiles(
                                    bounds = bounds,
                                    pan = pan,
                                    centerWorldX = centerWorldX,
                                    centerWorldY = centerWorldY,
                                    blockPitchWPx = blockPitchWPx,
                                    blockPitchHPx = blockPitchHPx,
                                    cellPitchPx = cellPitchPx,
                                    marginPx = marginPx,
                                    halfSeamShiftPx = effectiveHalfSeamShiftPx,
                                    isCollectionMode = effectiveHasSeam,
                                    isWaiting = isWaiting,
                                    posterTintEnabled = posterTintEnabled,
                                    isDaylight = isDaylight,
                                    centerXPx = centerXPx,
                                    centerYPx = liveCenterYPx,
                                    rippleRadiusXPx = rippleRadiusXPx,
                                    rippleRadiusYPx = rippleRadiusYPx,
                                    entranceProgress = ep,
                                    nowMs = nowMs,
                                    densityPx = densityPx,
                                    tileScale = s,
                                    fontScale = fontScale,
                                    displayItems = displayItems,
                                    fastTable = fastTable,
                                    context = context,
                                    scope = scope,
                                    onBaked = { bakeVersionState.intValue += 1 },
                                    finiteWallPlan = finiteWallPlan,
                                    reflowController = reflowController,
                                    reflowNowMs = reflowNowMs,
                                    reflowRect4 = reflowRect4,
                                )
                            }
                        }
                    }

                    if (!isFeathered) {
                        clipRect(
                            left = safeLeftPx,
                            top = liveSafeTopPx,
                            right = safeRightPx,
                            bottom = safeBottomPx,
                        ) {
                            if (effectiveBgAlpha > 0.004f) {
                                drawRect(
                                    color = backdropColor.copy(alpha = backdropColor.alpha * effectiveBgAlpha),
                                    topLeft = Offset(safeLeftPx, liveSafeTopPx),
                                    size = Size(
                                        width = (safeRightPx - safeLeftPx).coerceAtLeast(0f),
                                        height = (safeBottomPx - liveSafeTopPx).coerceAtLeast(0f),
                                    ),
                                )
                            }
                            renderWallPasses()
                        }
                    } else {
                        if (effectiveBgAlpha > 0.004f) {
                            drawRect(
                                color = backdropColor.copy(alpha = backdropColor.alpha * effectiveBgAlpha),
                                size = Size(size.width, size.height),
                            )
                        }
                        renderWallPasses()

                        // Pixel-exact 0° screen-space DstIn feathering (never rotates, zero allocations!).
                        drawRect(
                            brush = horizontalFadeBrush,
                            size = Size(size.width, size.height),
                            blendMode = BlendMode.DstIn,
                        )
                        val liveVerticalFadeBrush = verticalFadeCache.get(
                            safeTopPx = liveSafeTopPx,
                            viewportHPx = viewportHPx,
                            isFeathered = isFeathered,
                            safeBottomPx = safeBottomPx,
                            densityPx = densityPx,
                        )
                        drawRect(
                            brush = liveVerticalFadeBrush,
                            size = Size(size.width, size.height),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                },
        )
    }
}

private class BravaisTransitionDrawPass(
    val kind: BravaisWallTransitionKind,
    val elapsedMs: Float,
    val passIsIncoming: Boolean,
    val originX: Float,
    val originY: Float,
    val radialMode: Boolean,
    val viewportLeftPx: Float,
    val viewportTopPx: Float,
    val liftPx: Float,
    val camera: AndroidCamera,
    val matrix: AndroidMatrix,
)

private val LiveReflowTextLayoutCache = LruCache<String, StaticLayout>(192)
private val ExpandedCardDropShadowPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
    style = AndroidPaint.Style.FILL
}

private fun lerpScalar(a: Float, b: Float, t: Float): Float = a + (b - a) * t

private fun DrawScope.drawLiveReflowCoverTile(
    item: BravaisIceSkateItem,
    drawLeft: Float,
    drawTop: Float,
    drawW: Float,
    drawH: Float,
    tileAlpha: Float,
    isDaylight: Boolean,
    applyRestingTint: Boolean,
    drawStandardBorder: Boolean,
    densityPx: Float,
    tileScale: Float,
    fontScale: Float,
    fromShapeIdx: Int,
    toShapeIdx: Int,
    reflowProgress: Float,
    isExpandedFocusCard: Boolean = false,
) {
    val safeW = drawW.coerceAtLeast(1f)
    val safeH = drawH.coerceAtLeast(1f)
    val fromShape = IceSkateShapes[fromShapeIdx.coerceIn(0, IceSkateShapes.lastIndex)]
    val toShape = IceSkateShapes[toShapeIdx.coerceIn(0, IceSkateShapes.lastIndex)]
    val t = reflowProgress.coerceIn(0f, 1f)
    val fromIsExpanded = isExpanded6x6Shape(fromShape.cols, fromShape.rows)
    val toIsExpanded = isExpanded6x6Shape(toShape.cols, toShape.rows)
    val expandedFactor = if (isExpandedFocusCard && toIsExpanded) {
        lerpScalar(if (fromIsExpanded) 1f else 0f, 1f, t)
    } else {
        lerpScalar(if (fromIsExpanded) 1f else 0f, if (toIsExpanded) 1f else 0f, t)
    }
    val rawCover = item.normalizedCoverUrl?.let(SpatialCoverCache::getMemory)
    if (rawCover != null && rawCover.width > 0 && rawCover.height > 0) {
        val srcW = rawCover.width.toFloat()
        val srcH = rawCover.height.toFloat()
        val coverScale = maxOf(safeW / srcW, safeH / srcH)
        val cropW = (safeW / coverScale).roundToInt().coerceIn(1, rawCover.width)
        val cropH = (safeH / coverScale).roundToInt().coerceIn(1, rawCover.height)
        val srcLeft = ((rawCover.width - cropW) / 2).coerceAtLeast(0)
        val srcTop = ((rawCover.height - cropH) / 2).coerceAtLeast(0)
        drawImage(
            image = rawCover,
            srcOffset = IntOffset(srcLeft, srcTop),
            srcSize = IntSize(cropW, cropH),
            dstOffset = IntOffset(drawLeft.roundToInt(), drawTop.roundToInt()),
            dstSize = IntSize(safeW.roundToInt().coerceAtLeast(1), safeH.roundToInt().coerceAtLeast(1)),
            alpha = tileAlpha,
        )
    } else {
        val baseColor = if (isDaylight) Color(0xFFE6E9EF) else Color(0xFF141418)
        val accent = Color(item.accentColorHex)
        val washColor = if (isDaylight) {
            lerp(Color(0xFFC8CED8), accent, 0.24f)
        } else {
            lerp(Color(0xFF1E222D), accent, 0.65f)
        }
        drawRect(
            color = baseColor.copy(alpha = tileAlpha),
            topLeft = Offset(drawLeft, drawTop),
            size = Size(safeW, safeH),
        )
        drawRect(
            color = washColor.copy(alpha = (if (isDaylight) 0.52f else 0.44f) * tileAlpha),
            topLeft = Offset(drawLeft, drawTop),
            size = Size(safeW, safeH),
        )
    }

    // Editorial scrim matching BravaisTileTextureCache: smoothly blends between normal bottom scrim
    // and upstream `wall.css:231-235` dual-axis bottom+left scrim across expansion/collapse.
    withTransform({
        translate(left = drawLeft, top = drawTop)
        scale(scaleX = safeW / 100f, scaleY = safeH / 100f, pivot = Offset.Zero)
    }) {
        val normalScrimAlpha = (1f - expandedFactor) * tileAlpha
        val expandedScrimAlpha = expandedFactor * tileAlpha
        if (normalScrimAlpha > 0.01f) {
            drawRect(
                brush = if (isDaylight) LiveReflowDaylightScrimBrush else LiveReflowDarkScrimBrush,
                topLeft = Offset.Zero,
                size = Size(100f, 100f),
                alpha = normalScrimAlpha,
            )
        }
        if (expandedScrimAlpha > 0.01f) {
            drawRect(
                brush = if (isDaylight) LiveReflowExpandedLeftDaylightScrimBrush else LiveReflowExpandedLeftDarkScrimBrush,
                topLeft = Offset.Zero,
                size = Size(100f, 100f),
                alpha = expandedScrimAlpha,
            )
            drawRect(
                brush = if (isDaylight) LiveReflowExpandedBottomDaylightScrimBrush else LiveReflowExpandedBottomDarkScrimBrush,
                topLeft = Offset.Zero,
                size = Size(100f, 100f),
                alpha = expandedScrimAlpha,
            )
        }
    }

    // Live editorial typography (badge + subtitle + title) glued to the tile's animating rect
    // throughout the entire 649ms expand/collapse flight — zero disappearing text or swap pop!
    val effDensity = densityPx * tileScale
    val effScaledDensity = densityPx * fontScale * tileScale
    val livePaddingDp = lerpScalar(fromShape.textPaddingDp, toShape.textPaddingDp, t)
    val liveTitleSp = lerpScalar(fromShape.titleSp, toShape.titleSp, t)
    val liveSubtitleSp = lerpScalar(fromShape.subtitleSp, toShape.subtitleSp, t)
    val liveBadgeSp = lerpScalar(
        resolveBravaisBadgeSp(fromShape.cols, fromShape.rows),
        resolveBravaisBadgeSp(toShape.cols, toShape.rows),
        t,
    )
    val liveSubtitleAlpha = lerpScalar(
        if (fromShape.showSubtitle) 1f else 0f,
        if (toShape.showSubtitle) 1f else 0f,
        t,
    )
    val liveIsHero = if (t >= 0.5f) toShape.isHero else fromShape.isHero
    val nc = drawContext.canvas.nativeCanvas
    val savedText = nc.save()
    nc.clipRect(drawLeft, drawTop, drawLeft + safeW, drawTop + safeH)
    nc.translate(drawLeft, drawTop)
    drawBravaisTileTypography(
        canvas = nc,
        tileW = safeW,
        tileH = safeH,
        effDensity = effDensity,
        effScaledDensity = effScaledDensity,
        title = item.title,
        subtitle = item.subtitle,
        badgeText = item.badgeText,
        textPaddingDp = livePaddingDp,
        titleSp = liveTitleSp,
        subtitleSp = liveSubtitleSp,
        badgeSp = liveBadgeSp,
        subtitleAlpha = liveSubtitleAlpha,
        expandedFactor = expandedFactor,
        isHero = liveIsHero,
        isCurrentTrack = item.isCurrentTrack,
        isPinned = item.isPinned,
        isDaylight = isDaylight,
        tileAlpha = tileAlpha,
        layoutCache = LiveReflowTextLayoutCache,
    )
    nc.restoreToCount(savedText)

    // Resting matte poster tint drawn OVER cover + live typography (matching `.lattice-poster-tint` z-index: 3).
    if (applyRestingTint) {
        val tintColor = if (isDaylight) BravaisDaylightTileMistColor else BravaisRestTileDimColor
        val tintBaseAlpha = if (isDaylight) BRAVAIS_DAYLIGHT_TILE_MIST_ALPHA else BRAVAIS_REST_TILE_DIM_ALPHA
        drawRect(
            color = tintColor.copy(alpha = tintBaseAlpha * tileAlpha),
            topLeft = Offset(drawLeft, drawTop),
            size = Size(safeW, safeH),
        )
    }

    if (drawStandardBorder) {
        val strokeW = (when {
            item.isCurrentTrack -> 2f
            item.isPinned -> 1.5f
            else -> 0.6f
        }) * densityPx
        val halfStroke = strokeW * 0.5f
        val borderColor = when {
            item.isCurrentTrack -> if (isDaylight) Color(0xFFE8A220) else Color(0xFFF5B841)
            item.isPinned -> if (isDaylight) Color(0xDCE8A220) else Color(0xE0F5B841)
            isDaylight -> Color(0x22181A20)
            else -> Color(0x24FFFFFF)
        }
        drawRect(
            color = borderColor.copy(alpha = borderColor.alpha * tileAlpha),
            topLeft = Offset(drawLeft + halfStroke, drawTop + halfStroke),
            size = Size((safeW - strokeW).coerceAtLeast(1f), (safeH - strokeW).coerceAtLeast(1f)),
            style = Stroke(width = strokeW),
        )
    }
}

private fun DrawScope.drawVisibleSliceTiles(
    bounds: IceSkateVisibleBounds,
    pan: Offset,
    centerWorldX: Float,
    centerWorldY: Float,
    blockPitchWPx: Float,
    blockPitchHPx: Float,
    cellPitchPx: Float,
    marginPx: Float,
    halfSeamShiftPx: Float,
    isCollectionMode: Boolean,
    isWaiting: Boolean,
    posterTintEnabled: Boolean,
    isDaylight: Boolean = false,
    centerXPx: Float,
    centerYPx: Float,
    rippleRadiusXPx: Float,
    rippleRadiusYPx: Float,
    entranceProgress: Float,
    nowMs: Long,
    densityPx: Float,
    tileScale: Float,
    fontScale: Float,
    displayItems: List<BravaisIceSkateItem>,
    fastTable: BravaisFastTileTable,
    context: Context,
    scope: CoroutineScope,
    onBaked: () -> Unit,
    finiteWallPlan: FiniteWallPlan? = null,
    transitionPass: BravaisTransitionDrawPass? = null,
    reflowController: BravaisBlockReflowController? = null,
    reflowNowMs: Long = 0L,
    reflowRect4: FloatArray? = null,
) {
    val itemCount = displayItems.size
    val hasRipple = entranceProgress < 0.999f
    val allowReflow = transitionPass == null && !hasRipple && reflowController != null && reflowController.hasAnyReflowBlock() && reflowRect4 != null

    // Defer the single expanded 6×6 tile until the end of the draw pass so it always draws
    // topmost (with subtle elevation shadow & zero resting dim veil) without any heap allocation.
    var hasDeferredExpanded = false
    var deferredSlotIndex = -1
    var deferredItemIdx = -1
    var deferredRestShapeIdx = 0
    var deferredFromShapeIdx = 0
    var deferredTargetShapeIdx = -1
    var deferredLeft = 0f
    var deferredTop = 0f
    var deferredW = 0f
    var deferredH = 0f
    var deferredProgress = 0f

    for (row in bounds.rowMin..bounds.rowMax) {
        val blockScreenY = centerWorldY + pan.y + row * blockPitchHPx
        for (col in bounds.colMin..bounds.colMax) {
            val wingShiftPx = when {
                !isCollectionMode -> 0f
                col < 0 -> -halfSeamShiftPx
                else -> halfSeamShiftPx
            }
            val blockScreenX = centerWorldX + pan.x + col * blockPitchWPx + wingShiftPx
            val template = IceSkateTemplates[selectIceSkateTemplateIndex(col, row)]
            val reflowCh = if (allowReflow) reflowController!!.findActiveChannel(col, row) else null

            for (slotIndex in template.indices) {
                val slot = template[slotIndex]
                val shape = IceSkateShapes[slot.shapeIdx]

                var innerLeft = blockScreenX + slot.x * cellPitchPx + marginPx
                var innerTop = blockScreenY + slot.y * cellPitchPx + marginPx
                var innerW = shape.innerWDp * tileScale * densityPx
                var innerH = shape.innerHDp * tileScale * densityPx
                var isReflowExpandedSlot = false
                var reflowFromShapeIdx = slot.shapeIdx
                var reflowTargetShapeIdx = -1
                var isReflowSizeChanging = false
                var reflowProg = 0f

                if (reflowCh != null && reflowRect4 != null) {
                    reflowProg = reflowCh.progress(reflowNowMs)
                    reflowCh.sampleSlotCellRect(slotIndex, reflowNowMs, reflowRect4)
                    innerLeft = blockScreenX + reflowRect4[0] * cellPitchPx + marginPx
                    innerTop = blockScreenY + reflowRect4[1] * cellPitchPx + marginPx
                    innerW = (reflowRect4[2] * cellPitchPx - marginPx * 2f).coerceAtLeast(1f)
                    innerH = (reflowRect4[3] * cellPitchPx - marginPx * 2f).coerceAtLeast(1f)
                    isReflowExpandedSlot = reflowCh.targetExpandedSlot == slotIndex
                    val fCols = reflowCh.fromCols[slotIndex].roundToInt()
                    val fRows = reflowCh.fromRows[slotIndex].roundToInt()
                    val tCols = reflowCh.toCols[slotIndex].roundToInt()
                    val tRows = reflowCh.toRows[slotIndex].roundToInt()
                    reflowFromShapeIdx = findIceSkateShapeIndex(fCols, fRows).takeIf { it >= 0 } ?: slot.shapeIdx
                    reflowTargetShapeIdx = findIceSkateShapeIndex(tCols, tRows)
                    isReflowSizeChanging = abs(reflowCh.fromCols[slotIndex] - reflowCh.toCols[slotIndex]) > 0.01f ||
                        abs(reflowCh.fromRows[slotIndex] - reflowCh.toRows[slotIndex]) > 0.01f ||
                        (reflowTargetShapeIdx >= 0 && reflowTargetShapeIdx != slot.shapeIdx)
                }

                val itemIdx = when {
                    itemCount <= 0 -> -1
                    finiteWallPlan != null -> finiteWallPlan.resolveItemIndex(col, row, slotIndex)
                    else -> mapIceSkateItemIndex(col, row, slotIndex, itemCount)
                }
                val isFiniteFiller = finiteWallPlan != null && itemIdx < 0

                // Defer drawing the expanded 6×6 card so it renders LAST (topmost) after all other tiles.
                if (isReflowExpandedSlot && !isFiniteFiller && itemIdx >= 0) {
                    hasDeferredExpanded = true
                    deferredSlotIndex = slotIndex
                    deferredItemIdx = itemIdx
                    deferredRestShapeIdx = slot.shapeIdx
                    deferredFromShapeIdx = reflowFromShapeIdx
                    deferredTargetShapeIdx = reflowTargetShapeIdx
                    deferredLeft = innerLeft
                    deferredTop = innerTop
                    deferredW = innerW
                    deferredH = innerH
                    deferredProgress = reflowProg
                    continue
                }

                var drawLeft = innerLeft
                var drawTop = innerTop
                var drawW = innerW
                var drawH = innerH
                var veilAlpha = 0f
                var crestAlpha = 0f
                var tileAlpha = 1f
                var flipAngleDeg = 0f
                var flipEdgeShadeAlpha = 0f

                if (transitionPass != null) {
                    val tcx = innerLeft + innerW * 0.5f
                    val tcy = innerTop + innerH * 0.5f
                    val eval = when (transitionPass.kind) {
                        BravaisWallTransitionKind.LIFT_WAVE_SOURCE -> computeLiftWaveTilePhase(
                            elapsedMs = transitionPass.elapsedMs,
                            tileLeftPx = innerLeft,
                            tileTopPx = innerTop,
                            viewportLeftPx = transitionPass.viewportLeftPx,
                            viewportTopPx = transitionPass.viewportTopPx,
                            pitchPx = cellPitchPx,
                            liftPx = transitionPass.liftPx,
                        )
                        BravaisWallTransitionKind.STAGE_RETURN_LIFT_IN -> computeStageReturnLiftInTilePhase(
                            elapsedMs = transitionPass.elapsedMs,
                            tileLeftPx = innerLeft,
                            tileTopPx = innerTop,
                            viewportLeftPx = transitionPass.viewportLeftPx,
                            viewportTopPx = transitionPass.viewportTopPx,
                            pitchPx = cellPitchPx,
                            liftPx = transitionPass.liftPx,
                        )
                        else -> computeFlipTilePhase(
                            elapsedMs = transitionPass.elapsedMs,
                            tileCenterX = tcx,
                            tileCenterY = tcy,
                            originX = transitionPass.originX,
                            originY = transitionPass.originY,
                            pitchPx = cellPitchPx,
                            radialMode = transitionPass.radialMode,
                        )
                    }
                    if (!eval.visible || eval.isIncoming != transitionPass.passIsIncoming) continue
                    tileAlpha *= eval.alpha
                    flipAngleDeg = eval.angleYDeg
                    flipEdgeShadeAlpha = eval.edgeShadeAlpha
                    if (abs(eval.scale - 1f) > 0.001f || abs(eval.offsetYPx) > 0.1f) {
                        drawW = innerW * eval.scale
                        drawH = innerH * eval.scale
                        drawLeft = innerLeft + (innerW - drawW) * 0.5f
                        drawTop = innerTop + (innerH - drawH) * 0.5f + eval.offsetYPx
                    }
                } else if (hasRipple) {
                    val rDx = (innerLeft + innerW * 0.5f - centerXPx) / rippleRadiusXPx
                    val rDy = (innerTop + innerH * 0.5f - centerYPx) / rippleRadiusYPx
                    val radialNorm = sqrt(rDx * rDx + rDy * rDy).coerceIn(0f, 1.25f)
                    val u = computeTileRippleLocalU(entranceProgress, radialNorm)
                    if (u <= 0f) continue
                    tileAlpha = computeRippleTileAlpha(u)
                    val scale = computeRippleTileScale(u)
                    drawW = innerW * scale
                    drawH = innerH * scale
                    drawLeft = innerLeft + (innerW - drawW) * 0.5f
                    drawTop = innerTop + (innerH - drawH) * 0.5f
                    veilAlpha = computeRippleTileDarknessVeil(u)
                    crestAlpha = computeRippleTileCrestSheen(u)
                }

                val useFlip3d = transitionPass != null && abs(flipAngleDeg) > 0.05f
                val nc = if (useFlip3d) drawContext.canvas.nativeCanvas else null
                val savedFlipCount = if (useFlip3d && nc != null) {
                    val cx = drawLeft + drawW * 0.5f
                    val cy = drawTop + drawH * 0.5f
                    transitionPass!!.camera.save()
                    transitionPass.camera.rotateY(flipAngleDeg)
                    transitionPass.camera.getMatrix(transitionPass.matrix)
                    transitionPass.camera.restore()
                    transitionPass.matrix.preTranslate(-cx, -cy)
                    transitionPass.matrix.postTranslate(cx, cy)
                    val sc = nc.save()
                    nc.concat(transitionPass.matrix)
                    sc
                } else {
                    -1
                }

                if (isFiniteFiller) {
                    val tileCenterCellX = col * ICE_SKATE_BLOCK_COLS + slot.x + slot.cols * 0.5f
                    val tileCenterCellY = row * ICE_SKATE_BLOCK_ROWS + slot.y + slot.rows * 0.5f
                    val shade = finiteWallPlan!!.computeFillerShadeFactor(tileCenterCellX, tileCenterCellY)
                    val fillerColor = if (isDaylight) {
                        lerp(Color(0xFF9AA3B2), Color(0xFFE3E7EE), shade)
                    } else {
                        lerp(Color(0xFF090A0F), Color(0xFF282C38), shade)
                    }
                    val fillerAlpha = if (isDaylight) {
                        (0.16f + 0.68f * shade) * tileAlpha
                    } else {
                        (0.16f + 0.72f * shade) * tileAlpha
                    }
                    drawRect(
                        color = fillerColor.copy(alpha = fillerAlpha),
                        topLeft = Offset(drawLeft, drawTop),
                        size = Size(drawW, drawH),
                    )
                    if (isDaylight) {
                        val borderW = 0.5f * densityPx
                        val half = borderW * 0.5f
                        drawRect(
                            color = Color(0xFF9AA3B2).copy(alpha = (0.18f + 0.42f * shade) * tileAlpha),
                            topLeft = Offset(drawLeft + half, drawTop + half),
                            size = Size((drawW - borderW).coerceAtLeast(1f), (drawH - borderW).coerceAtLeast(1f)),
                            style = Stroke(width = borderW),
                        )
                    }
                } else if (itemCount == 0) {
                    val emptyColor = if (isDaylight) {
                        when {
                            isWaiting -> Color(0xFFE6E9EF)
                            iceSkatePosMod(col + row + slotIndex, 3) == 0 -> Color(0xFFEAECEF)
                            iceSkatePosMod(col + row + slotIndex, 3) == 1 -> Color(0xFFE2E6EC)
                            else -> Color(0xFFDCE1E9)
                        }
                    } else {
                        when {
                            isWaiting -> Color(0xFF16161C)
                            iceSkatePosMod(col + row + slotIndex, 3) == 0 -> Color(0xFF1E1F25)
                            iceSkatePosMod(col + row + slotIndex, 3) == 1 -> Color(0xFF18191F)
                            else -> Color(0xFF14151A)
                        }
                    }
                    drawRect(
                        color = emptyColor.copy(alpha = emptyColor.alpha * tileAlpha),
                        topLeft = Offset(drawLeft, drawTop),
                        size = Size(drawW, drawH),
                    )
                    if (isDaylight) {
                        val borderW = 0.6f * densityPx
                        val half = borderW * 0.5f
                        drawRect(
                            color = Color(0xFFCBD2DC).copy(alpha = 0.85f * tileAlpha),
                            topLeft = Offset(drawLeft + half, drawTop + half),
                            size = Size((drawW - borderW).coerceAtLeast(1f), (drawH - borderW).coerceAtLeast(1f)),
                            style = Stroke(width = borderW),
                        )
                    }
                } else {
                    val item = displayItems[itemIdx]
                    val applyRestingTint = posterTintEnabled && !item.isCurrentTrack
                    if (reflowCh != null && isReflowSizeChanging) {
                        // Zero aspect-ratio stretch & zero gray placeholder flash during/after reflow:
                        // - In flight (< 0.96): draw live object-fit: cover + bottom scrim + resting tint.
                        // - Settled (>= 0.96): draw pre-baked target bitmap at alpha = 1f (bypassing getRevealAlpha);
                        //   if bake is still completing, keep live object-fit: cover seamlessly until ready.
                        val targetIdx = if (reflowTargetShapeIdx >= 0) reflowTargetShapeIdx else slot.shapeIdx
                        val settledBmp = if (reflowProg >= 0.96f) {
                            fastTable.getFast(itemIdx, targetIdx) ?: fastTable.requestBakeIfNeeded(
                                context = context,
                                itemIdx = itemIdx,
                                shapeIdx = targetIdx,
                                items = displayItems,
                                density = densityPx,
                                fontScale = fontScale,
                                scope = scope,
                                onBaked = onBaked,
                            )
                        } else {
                            null
                        }
                        if (settledBmp != null) {
                            drawImage(
                                image = settledBmp,
                                dstOffset = IntOffset(drawLeft.roundToInt(), drawTop.roundToInt()),
                                dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1)),
                                alpha = tileAlpha,
                            )
                            if (applyRestingTint) {
                                val tintColor = if (isDaylight) BravaisDaylightTileMistColor else BravaisRestTileDimColor
                                val tintBaseAlpha = if (isDaylight) BRAVAIS_DAYLIGHT_TILE_MIST_ALPHA else BRAVAIS_REST_TILE_DIM_ALPHA
                                drawRect(
                                    color = tintColor.copy(alpha = tintBaseAlpha * tileAlpha),
                                    topLeft = Offset(drawLeft, drawTop),
                                    size = Size(drawW, drawH),
                                )
                            }
                        } else {
                            drawLiveReflowCoverTile(
                                item = item,
                                drawLeft = drawLeft,
                                drawTop = drawTop,
                                drawW = drawW,
                                drawH = drawH,
                                tileAlpha = tileAlpha,
                                isDaylight = isDaylight,
                                applyRestingTint = applyRestingTint,
                                drawStandardBorder = true,
                                densityPx = densityPx,
                                tileScale = tileScale,
                                fontScale = fontScale,
                                fromShapeIdx = reflowFromShapeIdx,
                                toShapeIdx = targetIdx,
                                reflowProgress = reflowProg,
                            )
                        }
                    } else {
                        val bmp = fastTable.getFast(itemIdx, slot.shapeIdx) ?: fastTable.requestBakeIfNeeded(
                            context = context,
                            itemIdx = itemIdx,
                            shapeIdx = slot.shapeIdx,
                            items = displayItems,
                            density = densityPx,
                            fontScale = fontScale,
                            scope = scope,
                            onBaked = onBaked,
                        )
                        val placeholderBase = if (isDaylight) Color(0xFFE6E9EF) else Color(0xFF161820)
                        val placeholderAccentAlpha = if (isDaylight) 0.14f else 0.24f
                        if (bmp != null) {
                            val revealAlpha = fastTable.getRevealAlpha(itemIdx, slot.shapeIdx, nowMs)
                            if (revealAlpha < 0.999f) {
                                drawRect(
                                    color = placeholderBase.copy(alpha = tileAlpha),
                                    topLeft = Offset(drawLeft, drawTop),
                                    size = Size(drawW, drawH),
                                )
                                drawRect(
                                    color = Color(item.accentColorHex).copy(alpha = placeholderAccentAlpha * tileAlpha),
                                    topLeft = Offset(drawLeft, drawTop),
                                    size = Size(drawW, drawH),
                                )
                            }
                            drawImage(
                                image = bmp,
                                dstOffset = IntOffset(drawLeft.roundToInt(), drawTop.roundToInt()),
                                dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1)),
                                alpha = tileAlpha * revealAlpha,
                            )
                            // Resting matte editorial tint matching upstream `.lattice-poster-tint` (`z-index: 3`):
                            // drawn OVER the entire tile bitmap (cover, scrim, badge & text) in BOTH Light & Dark themes;
                            // cleared smoothly when hover/focus overlay lifts the un-veiled bitmap.
                            if (applyRestingTint) {
                                val tintColor = if (isDaylight) BravaisDaylightTileMistColor else BravaisRestTileDimColor
                                val tintBaseAlpha = if (isDaylight) BRAVAIS_DAYLIGHT_TILE_MIST_ALPHA else BRAVAIS_REST_TILE_DIM_ALPHA
                                drawRect(
                                    color = tintColor.copy(alpha = tintBaseAlpha * tileAlpha * revealAlpha),
                                    topLeft = Offset(drawLeft, drawTop),
                                    size = Size(drawW, drawH),
                                )
                            }
                        } else {
                            drawRect(
                                color = placeholderBase.copy(alpha = tileAlpha),
                                topLeft = Offset(drawLeft, drawTop),
                                size = Size(drawW, drawH),
                            )
                            drawRect(
                                color = Color(item.accentColorHex).copy(alpha = placeholderAccentAlpha * tileAlpha),
                                topLeft = Offset(drawLeft, drawTop),
                                size = Size(drawW, drawH),
                            )
                        }
                    }
                    if (item.hasNote) {
                        val badgeRadiusPx = 2.6f * densityPx * tileScale
                        val badgeInsetPx = 9f * densityPx * tileScale
                        val badgeCenter = Offset(
                            x = drawLeft + drawW - badgeInsetPx,
                            y = drawTop + badgeInsetPx,
                        )
                        drawCircle(
                            color = (if (isDaylight) Color.White else Color(0xFF0E0E14)).copy(alpha = 0.65f * tileAlpha),
                            radius = badgeRadiusPx + 1.0f * densityPx,
                            center = badgeCenter,
                        )
                        drawCircle(
                            color = Color(0xFFF6C453).copy(alpha = 0.96f * tileAlpha),
                            radius = badgeRadiusPx,
                            center = badgeCenter,
                        )
                    }
                }

                if (veilAlpha > 0.004f) {
                    val veilColor = if (isDaylight) Color(0xFFDCE3EC) else Color.Black
                    val effectiveVeilAlpha = if (isDaylight) veilAlpha * 0.85f else veilAlpha
                    drawRect(
                        color = veilColor.copy(alpha = effectiveVeilAlpha),
                        topLeft = Offset(drawLeft, drawTop),
                        size = Size(drawW, drawH),
                    )
                }
                if (crestAlpha > 0.004f) {
                    drawRect(
                        color = Color.White.copy(alpha = crestAlpha),
                        topLeft = Offset(drawLeft, drawTop),
                        size = Size(drawW, drawH),
                    )
                }
                if (flipEdgeShadeAlpha > 0.004f) {
                    drawRect(
                        color = Color.Black.copy(alpha = flipEdgeShadeAlpha * tileAlpha),
                        topLeft = Offset(drawLeft, drawTop),
                        size = Size(drawW, drawH),
                    )
                }
                if (savedFlipCount >= 0 && nc != null) {
                    nc.restoreToCount(savedFlipCount)
                }
            }
        }
    }

    // Draw the expanded 6×6 poster LAST (topmost) with a true hardware-accelerated Gaussian
    // drop shadow (zero hard-edged dark rectangular frame!), crisp focus border, live typography
    // during flight, and ZERO resting dim veil so it stays 100% vibrant!
    if (hasDeferredExpanded && deferredItemIdx in displayItems.indices && deferredSlotIndex >= 0) {
        val elevFactor = deferredProgress.coerceIn(0f, 1f)
        if (elevFactor > 0.02f) {
            val blurRadiusPx = (22f * densityPx * tileScale * elevFactor).coerceAtLeast(1f)
            val shadowOffsetYPx = 7f * densityPx * tileScale * elevFactor
            val shadowAlpha = ((if (isDaylight) 0x36 else 0x7A) * elevFactor).roundToInt().coerceIn(0, 255)
            val shadowArgb = if (isDaylight) {
                AndroidColor.argb(shadowAlpha, 15, 23, 42)
            } else {
                AndroidColor.argb(shadowAlpha, 0, 0, 0)
            }
            ExpandedCardDropShadowPaint.color = if (isDaylight) 0xFFE6E9EF.toInt() else 0xFF0E0E12.toInt()
            ExpandedCardDropShadowPaint.setShadowLayer(blurRadiusPx, 0f, shadowOffsetYPx, shadowArgb)
            drawContext.canvas.nativeCanvas.drawRect(
                deferredLeft,
                deferredTop,
                deferredLeft + deferredW,
                deferredTop + deferredH,
                ExpandedCardDropShadowPaint,
            )
            ExpandedCardDropShadowPaint.clearShadowLayer()
        }

        val expandedItem = displayItems[deferredItemIdx]
        val target6x6ShapeIdx = if (deferredTargetShapeIdx >= 0) deferredTargetShapeIdx else deferredRestShapeIdx
        val settled6x6Bmp = if (deferredProgress >= 0.96f) {
            fastTable.getFast(deferredItemIdx, target6x6ShapeIdx) ?: fastTable.requestBakeIfNeeded(
                context = context,
                itemIdx = deferredItemIdx,
                shapeIdx = target6x6ShapeIdx,
                items = displayItems,
                density = densityPx,
                fontScale = fontScale,
                scope = scope,
                onBaked = onBaked,
            )
        } else {
            null
        }
        if (settled6x6Bmp != null) {
            drawImage(
                image = settled6x6Bmp,
                dstOffset = IntOffset(deferredLeft.roundToInt(), deferredTop.roundToInt()),
                dstSize = IntSize(deferredW.roundToInt().coerceAtLeast(1), deferredH.roundToInt().coerceAtLeast(1)),
                alpha = 1f,
            )
        } else {
            drawLiveReflowCoverTile(
                item = expandedItem,
                drawLeft = deferredLeft,
                drawTop = deferredTop,
                drawW = deferredW,
                drawH = deferredH,
                tileAlpha = 1f,
                isDaylight = isDaylight,
                applyRestingTint = false,
                drawStandardBorder = false,
                densityPx = densityPx,
                tileScale = tileScale,
                fontScale = fontScale,
                fromShapeIdx = deferredFromShapeIdx,
                toShapeIdx = target6x6ShapeIdx,
                reflowProgress = deferredProgress,
                isExpandedFocusCard = true,
            )
        }

        if (displayItems[deferredItemIdx].hasNote) {
            val badgeRadiusPx = 3.2f * densityPx * tileScale
            val badgeInsetPx = 12f * densityPx * tileScale
            val badgeCenter = Offset(
                x = deferredLeft + badgeInsetPx,
                y = deferredTop + deferredH - badgeInsetPx,
            )
            drawCircle(
                color = (if (isDaylight) Color.White else Color(0xFF0E0E14)).copy(alpha = 0.72f),
                radius = badgeRadiusPx + 1.1f * densityPx,
                center = badgeCenter,
            )
            drawCircle(
                color = Color(0xFFF6C453),
                radius = badgeRadiusPx,
                center = badgeCenter,
            )
        }

        // Crisp outer focus frame matching Desktop `wall.css:164-174` / `195-201` (white stroke + dark hairline in dark; ink + white hairline in daylight).
        val outerHairW = 0.75f * densityPx
        val rimW = 2.0f * densityPx
        val rimOutset = outerHairW * 0.5f
        val rimHalf = rimW * 0.5f
        drawRect(
            color = if (isDaylight) Color(0xC8FFFFFF) else Color(0x99000000),
            topLeft = Offset(deferredLeft - rimOutset, deferredTop - rimOutset),
            size = Size((deferredW + outerHairW).coerceAtLeast(1f), (deferredH + outerHairW).coerceAtLeast(1f)),
            style = Stroke(width = outerHairW),
        )
        drawRect(
            color = if (isDaylight) Color(0xEB1C1917) else Color(0xF5F7F4EE),
            topLeft = Offset(deferredLeft + rimHalf, deferredTop + rimHalf),
            size = Size((deferredW - rimW).coerceAtLeast(1f), (deferredH - rimW).coerceAtLeast(1f)),
            style = Stroke(width = rimW),
        )
    }
}
