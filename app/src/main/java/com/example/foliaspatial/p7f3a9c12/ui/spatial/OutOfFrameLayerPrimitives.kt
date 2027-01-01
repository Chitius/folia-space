package com.example.foliaspatial.p7f3a9c12.ui.spatial

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import kotlin.math.exp

/**
 * Continuous frame-integrated phase clock (`withFrameNanos`) read exclusively inside [DrawScope]
 * for zero-recomposition 60/90 Hz animation across stage midground & out-of-frame layers.
 */
@Composable
internal fun rememberOutOfFramePhaseState(
    isPlaying: Boolean,
    pausedDriftRate: Float = 0.20f,
    isActive: Boolean = true,
    speed: Float = 1.0f,
): State<Float> {
    val phaseState = remember { mutableFloatStateOf(0f) }
    val latestPlaying by rememberUpdatedState(isPlaying)
    val latestPausedMul by rememberUpdatedState(pausedDriftRate)
    val latestSpeed by rememberUpdatedState(speed)
    LaunchedEffect(isActive) {
        if (!isActive) return@LaunchedEffect
        var lastNanos = 0L
        var curMul = if (latestPlaying) 1f else latestPausedMul
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    val targetMul = if (latestPlaying) 1f else latestPausedMul
                    curMul += (targetMul - curMul) * (1f - exp(-dt / 0.26f))
                    var next = phaseState.floatValue + dt * latestSpeed * curMul
                    if (next > 10_000f) next -= 10_000f
                    phaseState.floatValue = next
                }
                lastNanos = nanos
            }
        }
    }
    return phaseState
}

/**
 * Shared 4-point editorial/celestial sparkle star (`✦`) rendered with an optional caller-owned
 * [reusablePath] to guarantee zero per-frame allocations inside 60/90 Hz [DrawScope] loops.
 */
internal fun DrawScope.drawFourPointSparkle(
    cx: Float,
    cy: Float,
    radius: Float,
    color: Color,
    innerRatio: Float = 0.20f,
    reusablePath: Path? = null,
) {
    val path = reusablePath ?: Path()
    val inner = radius * innerRatio
    path.reset()
    path.moveTo(cx, cy - radius)
    path.lineTo(cx + inner, cy - inner)
    path.lineTo(cx + radius, cy)
    path.lineTo(cx + inner, cy + inner)
    path.lineTo(cx, cy + radius)
    path.lineTo(cx - inner, cy + inner)
    path.lineTo(cx - radius, cy)
    path.lineTo(cx - inner, cy - inner)
    path.close()
    drawPath(path = path, color = color)
}

/**
 * Deterministic 1D integer hash in `[0f, 1f]` for procedural out-of-frame particle & mat layouts.
 */
internal fun outOfFrameHash01(seed: Int): Float = outOfFrameHash21(seed, 1)

/**
 * Deterministic 2D integer hash in `[0f, 1f]` shared by fluid backdrops, cinema bokeh, and Tier-2 mats.
 */
internal fun outOfFrameHash21(ix: Int, iy: Int): Float {
    var h = ix * 374761393 + iy * 668265263
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return (h and 0x7FFFFFFF) / 2147483647f
}

/**
 * Measures the downstream elevated `SpaceRenderNode` (`midZMod`) at exact unbounded `[width, height]`
 * and places it at `[offsetX, offsetY]` relative to the Plane 0 stage top-left corner `(0, 0)`,
 * preventing `BoxWithConstraints` incoming constraints from clamping out-of-frame bleed geometry.
 */
internal fun Modifier.outOfFrameStageHost(
    offsetX: Dp,
    offsetY: Dp,
    width: Dp,
    height: Dp,
): Modifier = this.layout { measurable, constraints ->
    val wPx = width.roundToPx().coerceAtLeast(1)
    val hPx = height.roundToPx().coerceAtLeast(1)
    val xPx = offsetX.roundToPx()
    val yPx = offsetY.roundToPx()
    val placeable = measurable.measure(Constraints.fixed(wPx, hPx))
    val reportedW = constraints.maxWidth.coerceAtLeast(1)
    val reportedH = constraints.maxHeight.coerceAtLeast(1)
    layout(reportedW, reportedH) {
        placeable.place(xPx, yPx)
    }
}
