package com.example.foliaspatial.p7f3a9c12.ui.spatial

import androidx.compose.ui.geometry.Offset
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Optional world-space pan limits for finite Bravais walls.
 * When `null`, [BravaisIceSkatePhysics] allows unbounded infinite skating.
 */
internal data class IceSkatePanBounds(
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float,
)

/**
 * Collision-free 64-bit key packing `(col, row, slotIndex)`:
 * - `col`: 21 bits, signed bias `[-1_048_576, +1_048_575]`
 * - `row`: 21 bits, signed bias `[-1_048_576, +1_048_575]`
 * - `slotIndex`: 22 bits, unsigned `[0, 4_194_303]`
 */
internal fun packFiniteSlotKey(col: Int, row: Int, slotIndex: Int): Long {
    val c = (col.toLong() + 0x10_0000L) and 0x1F_FFFFL
    val r = (row.toLong() + 0x10_0000L) and 0x1F_FFFFL
    val s = slotIndex.toLong() and 0x3F_FFFFL
    return (c shl 43) or (r shl 22) or s
}

/**
 * Deterministic 1-to-1 finite Bravais wall layout where every song occupies exactly one tile
 * (zero duplicates) and surrounding unfilled slots render as distance-darkened gray fillers.
 */
internal class FiniteWallPlan(
    val itemCount: Int,
    val isCollectionMode: Boolean,
    val slotToItemIndex: Map<Long, Int>,
    val itemCenterCellX: FloatArray,
    val itemCenterCellY: FloatArray,
    val contentMinXCell: Float,
    val contentMaxXCell: Float,
    val contentMinYCell: Float,
    val contentMaxYCell: Float,
) {
    /**
     * Resolves `(col, row, slotIndex)` to its assigned item index in `0 until itemCount`,
     * or `-1` for empty gray filler tiles.
     */
    fun resolveItemIndex(col: Int, row: Int, slotIndex: Int): Int {
        if (itemCount <= 0) return -1
        return slotToItemIndex[packFiniteSlotKey(col, row, slotIndex)] ?: -1
    }

    /**
     * Euclidean distance (in Bravais cell units) outside the assigned content bounding box,
     * or `0f` if `(cellX, cellY)` lies inside `[contentMin..contentMax]`.
     */
    fun distanceOutsideContentCells(cellX: Float, cellY: Float): Float {
        val dx = when {
            cellX < contentMinXCell -> contentMinXCell - cellX
            cellX > contentMaxXCell -> cellX - contentMaxXCell
            else -> 0f
        }
        val dy = when {
            cellY < contentMinYCell -> contentMinYCell - cellY
            cellY > contentMaxYCell -> cellY - contentMaxYCell
            else -> 0f
        }
        return hypot(dx, dy)
    }

    /**
     * Smooth exponential shade factor `[0.08f, 1.0f]` so gray filler tiles fade darker
     * the farther they lie from filled content (`越远越暗`).
     */
    fun computeFillerShadeFactor(cellX: Float, cellY: Float): Float {
        val dist = distanceOutsideContentCells(cellX, cellY)
        return exp(-dist / FILLER_SHADE_DECAY_CELLS).coerceIn(0.08f, 1.0f)
    }

    /**
     * Computes comfortable pan limits allowing every filled edge tile to be inspected with
     * roughly `0.35`-block gray margin without drifting off into empty infinity.
     * Guarantees `minX <= maxX` and `minY <= maxY` for every viewport / item count.
     */
    fun computePanBoundsPx(
        cellPitchPx: Float,
        blockPitchWPx: Float,
        blockPitchHPx: Float,
        viewportWPx: Float,
        viewportHPx: Float,
        halfSeamShiftPx: Float,
    ): IceSkatePanBounds {
        val halfW = viewportWPx * 0.5f
        val halfH = viewportHPx * 0.5f
        val marginX = blockPitchWPx * PAN_MARGIN_BLOCKS
        val marginY = blockPitchHPx * PAN_MARGIN_BLOCKS

        val leftShift = if (isCollectionMode) {
            if (contentMinXCell < 0f) -halfSeamShiftPx else halfSeamShiftPx
        } else {
            0f
        }
        val rightShift = if (isCollectionMode) {
            if (contentMaxXCell < 0f) -halfSeamShiftPx else halfSeamShiftPx
        } else {
            0f
        }

        val contentLeftPx = contentMinXCell * cellPitchPx + leftShift
        val contentRightPx = contentMaxXCell * cellPitchPx + rightShift
        val contentTopPx = contentMinYCell * cellPitchPx
        val contentBottomPx = contentMaxYCell * cellPitchPx

        val rawMinX = halfW - marginX - contentRightPx
        val rawMaxX = marginX - halfW - contentLeftPx
        val centerPanX = -((contentLeftPx + contentRightPx) * 0.5f)
        val minX: Float
        val maxX: Float
        if (rawMinX <= rawMaxX) {
            minX = rawMinX
            maxX = rawMaxX
        } else {
            val slackX = marginX * SMALL_CONTENT_SLACK_FACTOR
            minX = centerPanX - slackX
            maxX = centerPanX + slackX
        }

        val rawMinY = halfH - marginY - contentBottomPx
        val rawMaxY = marginY - halfH - contentTopPx
        val centerPanY = -((contentTopPx + contentBottomPx) * 0.5f)
        val minY: Float
        val maxY: Float
        if (rawMinY <= rawMaxY) {
            minY = rawMinY
            maxY = rawMaxY
        } else {
            val slackY = marginY * SMALL_CONTENT_SLACK_FACTOR
            minY = centerPanY - slackY
            maxY = centerPanY + slackY
        }

        return IceSkatePanBounds(
            minX = minX,
            maxX = maxX,
            minY = minY,
            maxY = maxY,
        )
    }

    /**
     * Computes the exact pan [Offset] that centers [itemIndex] inside the viewport,
     * or `null` if [itemIndex] is outside `0 until itemCount`.
     */
    fun computeLocatePanPx(
        itemIndex: Int,
        cellPitchPx: Float,
        halfSeamShiftPx: Float,
    ): Offset? {
        if (itemIndex !in 0 until itemCount) return null
        val cx = itemCenterCellX[itemIndex]
        val cy = itemCenterCellY[itemIndex]
        val wingShiftPx = when {
            !isCollectionMode -> 0f
            cx < 0f -> -halfSeamShiftPx
            else -> halfSeamShiftPx
        }
        return Offset(
            x = -(cx * cellPitchPx + wingShiftPx),
            y = -(cy * cellPitchPx),
        )
    }

    companion object {
        const val FILLER_SHADE_DECAY_CELLS = 9.5f
        const val PAN_MARGIN_BLOCKS = 0.35f
        private const val SMALL_CONTENT_SLACK_FACTOR = 0.5f
    }
}

private data class FiniteCandidateSlot(
    val col: Int,
    val row: Int,
    val slotIndex: Int,
    val centerCellX: Float,
    val centerCellY: Float,
    val minCellX: Float,
    val maxCellX: Float,
    val minCellY: Float,
    val maxCellY: Float,
    val sortDist: Float,
)

/**
 * Builds a balanced radial [FiniteWallPlan] around `(0, 0)` (symmetric across the `col = 0` seam
 * when [isCollectionMode] is `true`), assigning `0 until itemCount` strictly 1-to-1 with zero duplicates.
 */
internal fun buildFiniteWallPlan(
    itemCount: Int,
    isCollectionMode: Boolean,
): FiniteWallPlan {
    if (itemCount <= 0) {
        return FiniteWallPlan(
            itemCount = 0,
            isCollectionMode = isCollectionMode,
            slotToItemIndex = emptyMap(),
            itemCenterCellX = FloatArray(0),
            itemCenterCellY = FloatArray(0),
            contentMinXCell = 0f,
            contentMaxXCell = ICE_SKATE_BLOCK_COLS.toFloat(),
            contentMinYCell = 0f,
            contentMaxYCell = ICE_SKATE_BLOCK_ROWS.toFloat(),
        )
    }

    // Generous radial block window so distance sorting creates an organic rounded cluster.
    val minBlocks = max(4, ceil(itemCount / 12.0).toInt() * 3)
    var radiusCol = max(2, ceil(sqrt(minBlocks * 0.35)).toInt())
    var radiusRow = max(2, ceil(sqrt(minBlocks * 0.25)).toInt())
    while (4 * radiusCol * radiusRow * 12 < itemCount + 12) {
        radiusCol++
        radiusRow++
    }

    val colRange = -radiusCol until radiusCol
    val rowRange = -radiusRow until radiusRow
    val seamBiasCells = if (isCollectionMode) 2.0f else 0f

    val candidates = ArrayList<FiniteCandidateSlot>((2 * radiusCol) * (2 * radiusRow) * 12)
    for (row in rowRange) {
        for (col in colRange) {
            val template = IceSkateTemplates[selectIceSkateTemplateIndex(col, row)]
            val blockCellX = (col * ICE_SKATE_BLOCK_COLS).toFloat()
            val blockCellY = (row * ICE_SKATE_BLOCK_ROWS).toFloat()
            for (slotIndex in template.indices) {
                val slot = template[slotIndex]
                val minX = blockCellX + slot.x
                val maxX = minX + slot.cols
                val minY = blockCellY + slot.y
                val maxY = minY + slot.rows
                val cx = (minX + maxX) * 0.5f
                val cy = (minY + maxY) * 0.5f
                val dx = kotlin.math.abs(cx) + seamBiasCells
                val sortDist = hypot(dx, cy)
                candidates.add(
                    FiniteCandidateSlot(
                        col = col,
                        row = row,
                        slotIndex = slotIndex,
                        centerCellX = cx,
                        centerCellY = cy,
                        minCellX = minX,
                        maxCellX = maxX,
                        minCellY = minY,
                        maxCellY = maxY,
                        sortDist = sortDist,
                    ),
                )
            }
        }
    }

    candidates.sortWith(
        compareBy<FiniteCandidateSlot> { it.sortDist }
            .thenBy { kotlin.math.abs(it.col) }
            .thenBy { it.col }
            .thenBy { kotlin.math.abs(it.row) }
            .thenBy { it.row }
            .thenBy { it.slotIndex },
    )

    val slotToItem = HashMap<Long, Int>(itemCount * 2)
    val itemCenterX = FloatArray(itemCount)
    val itemCenterY = FloatArray(itemCount)

    var minCellX = Float.POSITIVE_INFINITY
    var maxCellX = Float.NEGATIVE_INFINITY
    var minCellY = Float.POSITIVE_INFINITY
    var maxCellY = Float.NEGATIVE_INFINITY

    for (i in 0 until itemCount) {
        val c = candidates[i]
        slotToItem[packFiniteSlotKey(c.col, c.row, c.slotIndex)] = i
        itemCenterX[i] = c.centerCellX
        itemCenterY[i] = c.centerCellY
        minCellX = min(minCellX, c.minCellX)
        maxCellX = max(maxCellX, c.maxCellX)
        minCellY = min(minCellY, c.minCellY)
        maxCellY = max(maxCellY, c.maxCellY)
    }

    return FiniteWallPlan(
        itemCount = itemCount,
        isCollectionMode = isCollectionMode,
        slotToItemIndex = slotToItem,
        itemCenterCellX = itemCenterX,
        itemCenterCellY = itemCenterY,
        contentMinXCell = minCellX,
        contentMaxXCell = maxCellX,
        contentMinYCell = minCellY,
        contentMaxYCell = maxCellY,
    )
}

/**
 * Searches blocks around [currentPanPx] on an infinite repeating Bravais wall for the tile matching
 * [itemIndex] whose target pan is closest to [currentPanPx], returning the exact pan [Offset] that centers it.
 */
internal fun findInfiniteWallLocatePanPx(
    itemIndex: Int,
    itemCount: Int,
    isCollectionMode: Boolean,
    cellPitchPx: Float,
    blockPitchWPx: Float,
    blockPitchHPx: Float,
    halfSeamShiftPx: Float,
    currentPanPx: Offset = Offset.Zero,
): Offset? {
    if (itemCount <= 0 || itemIndex !in 0 until itemCount) return null
    val safeBlockW = blockPitchWPx.coerceAtLeast(1f)
    val safeBlockH = blockPitchHPx.coerceAtLeast(1f)
    val centerCol = floor((-currentPanPx.x / safeBlockW).toDouble()).toInt()
    val centerRow = floor((-currentPanPx.y / safeBlockH).toDouble()).toInt()

    fun searchRadius(radius: Int): Offset? {
        var bestDistSq = Float.POSITIVE_INFINITY
        var bestPan: Offset? = null
        for (row in (centerRow - radius)..(centerRow + radius)) {
            for (col in (centerCol - radius)..(centerCol + radius)) {
                val template = IceSkateTemplates[selectIceSkateTemplateIndex(col, row)]
                val wingShiftPx = when {
                    !isCollectionMode -> 0f
                    col < 0 -> -halfSeamShiftPx
                    else -> halfSeamShiftPx
                }
                val blockX = col * blockPitchWPx + wingShiftPx
                val blockY = row * blockPitchHPx
                for (slotIndex in template.indices) {
                    if (mapIceSkateItemIndex(col, row, slotIndex, itemCount) != itemIndex) continue
                    val slot = template[slotIndex]
                    val tileCenterWorldX = blockX + (slot.x + slot.cols * 0.5f) * cellPitchPx
                    val tileCenterWorldY = blockY + (slot.y + slot.rows * 0.5f) * cellPitchPx
                    val candPanX = -tileCenterWorldX
                    val candPanY = -tileCenterWorldY
                    val dx = candPanX - currentPanPx.x
                    val dy = candPanY - currentPanPx.y
                    val distSq = dx * dx + dy * dy
                    if (distSq < bestDistSq) {
                        bestDistSq = distSq
                        bestPan = Offset(x = candPanX, y = candPanY)
                    }
                }
            }
        }
        return bestPan
    }

    return searchRadius(2) ?: searchRadius(4)
}
