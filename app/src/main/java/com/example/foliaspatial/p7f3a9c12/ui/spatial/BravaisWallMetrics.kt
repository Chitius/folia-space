package com.example.foliaspatial.p7f3a9c12.ui.spatial

import androidx.compose.ui.geometry.Offset
import com.example.foliaspatial.p7f3a9c12.model.BravaisDisplayMode
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared single-source-of-truth 2D projection, seam-shift, and wall-edge boundary metrics for
 * the Bravais lattice wall, hover overlay, Collection spine, magnetic `6×6` card, and quick actions.
 */
internal fun rotatePoint2D(
    x: Float,
    y: Float,
    pivotX: Float,
    pivotY: Float,
    deg: Float,
): Offset {
    if (abs(deg) <= 0.001f) return Offset(x, y)
    val rad = Math.toRadians(deg.toDouble())
    val c = cos(rad).toFloat()
    val s = sin(rad).toFloat()
    val dx = x - pivotX
    val dy = y - pivotY
    return Offset(
        x = pivotX + dx * c - dy * s,
        y = pivotY + dx * s + dy * c,
    )
}

/**
 * Computes the horizontal half-seam displacement (in px) pushing left/right Collection wings away
 * from the central editorial spine. Uses a continuous `seamMarginFraction` ramp across
 * `0..CollectionSeamCollapsedWidth` so wall tiles, rest hover responders, expanded card anchors,
 * and hit tests stay 100% locked with zero `2.7.dp` drift during seam open/close transitions.
 */
internal fun computeHalfSeamShiftPx(
    isCollectionMode: Boolean,
    seamWidthDp: Float,
    tileScale: Float,
    densityPx: Float,
): Float {
    if (!isCollectionMode || seamWidthDp <= 0.01f) return 0f
    val s = tileScale.coerceIn(0.5f, 2.0f)
    val seamMarginFraction = (seamWidthDp / CollectionSeamCollapsedWidth.value).coerceIn(0f, 1f)
    return (seamWidthDp * 0.5f + ICE_SKATE_MARGIN_DP * s * seamMarginFraction) * densityPx
}

internal data class WallEdgeBoundsPx(
    val edgeLeftPx: Float,
    val edgeRightPx: Float,
    val fadeWidthPx: Float,
    val edgeTopPx: Float,
    val edgeBottomPx: Float,
    val fadeHeightPx: Float,
    val verticalFadeInsetPx: Float,
    val isFeathered: Boolean,
) {
    fun liveEdgeTopPx(liveSafeTopPx: Float): Float =
        if (isFeathered) liveSafeTopPx + verticalFadeInsetPx else liveSafeTopPx
}

internal fun computeWallEdgeBoundsPx(
    displayMode: BravaisDisplayMode,
    viewportWPx: Float,
    viewportHPx: Float,
    safeLeftPx: Float,
    safeRightPx: Float,
    safeTopPx: Float,
    safeBottomPx: Float,
    densityPx: Float,
): WallEdgeBoundsPx {
    val isFeathered = displayMode == BravaisDisplayMode.FEATHERED_BORDERLESS
    val verticalFadeInsetPx = VerticalFadeEdgeInsetDp.value * densityPx
    val clampedSafeBottomPx = safeBottomPx.coerceAtMost(viewportHPx.coerceAtLeast(1f))
    return if (isFeathered) {
        val edgeLeftPx = HorizontalFadeEdgeInsetDp.value * densityPx
        val edgeRightPx = (viewportWPx - edgeLeftPx).coerceAtLeast(edgeLeftPx + 1f)
        val fadeWidthPx = HorizontalFadeWidthDp.value * densityPx
        val edgeTopPx = safeTopPx + verticalFadeInsetPx
        val edgeBottomPx = (clampedSafeBottomPx - verticalFadeInsetPx).coerceAtLeast(edgeTopPx + 1f)
        val fadeHeightPx = VerticalFadeWidthDp.value * densityPx
        WallEdgeBoundsPx(
            edgeLeftPx = edgeLeftPx,
            edgeRightPx = edgeRightPx,
            fadeWidthPx = fadeWidthPx,
            edgeTopPx = edgeTopPx,
            edgeBottomPx = edgeBottomPx,
            fadeHeightPx = fadeHeightPx,
            verticalFadeInsetPx = verticalFadeInsetPx,
            isFeathered = true,
        )
    } else {
        val edgeLeftPx = safeLeftPx
        val edgeRightPx = safeRightPx.coerceAtLeast(edgeLeftPx + 1f)
        val fadeWidthPx = 1.5f * densityPx
        val edgeTopPx = safeTopPx
        val edgeBottomPx = clampedSafeBottomPx.coerceAtLeast(edgeTopPx + 1f)
        val fadeHeightPx = 1.5f * densityPx
        WallEdgeBoundsPx(
            edgeLeftPx = edgeLeftPx,
            edgeRightPx = edgeRightPx,
            fadeWidthPx = fadeWidthPx,
            edgeTopPx = edgeTopPx,
            edgeBottomPx = edgeBottomPx,
            fadeHeightPx = fadeHeightPx,
            verticalFadeInsetPx = verticalFadeInsetPx,
            isFeathered = false,
        )
    }
}
