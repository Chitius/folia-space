package com.example.foliaspatial.p7f3a9c12.ui.spatial

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foliaspatial.p7f3a9c12.model.PlaybackTelemetry
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.flow.StateFlow

private const val PI_F = PI.toFloat()

private val CORNER_SIGNS_X = floatArrayOf(1f, -1f, 1f, -1f)
private val CORNER_SIGNS_Y = floatArrayOf(1f, 1f, -1f, -1f)

/**
 * Equalizer wave profile weights for the 9 outer vocal sonar segments in `群唱 Cappella`.
 */
private val CAPPELLA_EQ_WEIGHTS = floatArrayOf(
    0.46f,
    0.66f,
    0.84f,
    0.96f,
    1.00f,
    0.94f,
    0.82f,
    0.64f,
    0.44f,
)

/**
 * Pre-allocated density-keyed [Stroke] instances so 60/90 Hz [Canvas] [DrawScope] blocks perform
 * zero per-frame heap allocations.
 */
private class Tier2StrokeSet(density: Density) {
    val hair075 = Stroke(width = with(density) { 0.75.dp.toPx() })
    val thin090 = Stroke(width = with(density) { 0.90.dp.toPx() })
    val fine105 = Stroke(width = with(density) { 1.05.dp.toPx() })
    val reg125 = Stroke(width = with(density) { 1.25.dp.toPx() })
    val med150 = Stroke(width = with(density) { 1.50.dp.toPx() })
    val round095 = Stroke(width = with(density) { 0.95.dp.toPx() }, cap = StrokeCap.Round)
    val round120 = Stroke(width = with(density) { 1.20.dp.toPx() }, cap = StrokeCap.Round)
    val round165 = Stroke(width = with(density) { 1.65.dp.toPx() }, cap = StrokeCap.Round)
    val round230 = Stroke(width = with(density) { 2.30.dp.toPx() }, cap = StrokeCap.Round)
}

@Composable
private fun rememberTier2Strokes(): Tier2StrokeSet {
    val density = LocalDensity.current
    return remember(density) { Tier2StrokeSet(density) }
}

/**
 * Deterministic 2D integer hash in `[0f, 1f]` matching `SpatialStageDepthLayers.fluidHash21`.
 */
private fun tier2Hash21(ix: Int, iy: Int): Float {
    var h = ix * 374761393 + iy * 668265263
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return (h and 0x7FFFFFFF) / 2147483647f
}

/**
 * Continuous frame-integrated phase clock (`withFrameNanos`) read exclusively inside [DrawScope]
 * for zero-recomposition 60/90 Hz animation.
 */
@Composable
private fun rememberTier2PhaseState(
    speed: Float = 0.55f,
    isPlaying: Boolean = true,
    pausedSpeedMultiplier: Float = 0.18f,
): State<Float> {
    val phaseState = remember { mutableFloatStateOf(0f) }
    val latestPlaying by rememberUpdatedState(isPlaying)
    val latestPausedMul by rememberUpdatedState(pausedSpeedMultiplier)
    LaunchedEffect(speed) {
        var lastNanos = 0L
        var playMul = if (latestPlaying) 1f else latestPausedMul
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    val targetMul = if (latestPlaying) 1f else latestPausedMul
                    playMul += (targetMul - playMul) * (1f - kotlin.math.exp(-dt / 0.26f))
                    var next = phaseState.floatValue + dt * speed * playMul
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

private fun DrawScope.drawFourPointEditorialStar(
    reusablePath: Path,
    centerX: Float,
    centerY: Float,
    radius: Float,
    color: Color,
) {
    val inner = radius * 0.24f
    reusablePath.reset()
    reusablePath.moveTo(centerX, centerY - radius)
    reusablePath.lineTo(centerX + inner, centerY - inner)
    reusablePath.lineTo(centerX + radius, centerY)
    reusablePath.lineTo(centerX + inner, centerY + inner)
    reusablePath.lineTo(centerX, centerY + radius)
    reusablePath.lineTo(centerX - inner, centerY + inner)
    reusablePath.lineTo(centerX - radius, centerY)
    reusablePath.lineTo(centerX - inner, centerY - inner)
    reusablePath.close()
    drawPath(path = reusablePath, color = color)
}

private fun DrawScope.drawDiamondPin(
    reusablePath: Path,
    centerX: Float,
    centerY: Float,
    radius: Float,
    color: Color,
) {
    reusablePath.reset()
    reusablePath.moveTo(centerX, centerY - radius)
    reusablePath.lineTo(centerX + radius, centerY)
    reusablePath.lineTo(centerX, centerY + radius)
    reusablePath.lineTo(centerX - radius, centerY)
    reusablePath.close()
    drawPath(path = reusablePath, color = color)
}

/**
 * 1. `浮名 Fume` — Out-of-Frame Print-Editorial Crop Marks, Registration Bullseyes (`⊕`),
 * Breathing 4-Point Stars (`✦`), Cover-Palette Calibration Dots, and Central Compass Arcs.
 */
@Composable
internal fun FumeOutOfFrameCropMarksLayer(
    palette: CoverFluidPalette,
    midZMod: Modifier,
    rightOutOfFrameAllowed: Boolean,
    isPlaying: Boolean = true,
    inkColor: Color = Color(0xFFFBF6EC),
    modifier: Modifier = Modifier,
) {
    val rightBleedDp by animateDpAsState(
        targetValue = if (rightOutOfFrameAllowed) 13.dp else 12.dp,
        animationSpec = tween(durationMillis = 240),
        label = "fumeRightBleedDp",
    )
    val phaseState = rememberTier2PhaseState(speed = 0.50f, isPlaying = isPlaying, pausedSpeedMultiplier = 0.18f)
    val strokes = rememberTier2Strokes()
    val starPath = remember { Path() }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val hostWidth = (maxWidth + 13.dp + rightBleedDp).coerceAtLeast(1.dp)
        val hostHeight = (maxHeight + 24.dp).coerceAtLeast(1.dp)

        Box(
            modifier = Modifier
                .outOfFrameStageHost(
                    offsetX = (-13).dp,
                    offsetY = (-12).dp,
                    width = hostWidth,
                    height = hostHeight,
                )
                .then(midZMod),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = phaseState.value
                val w = size.width
                val h = size.height

                // Outer bleed rail coordinates (11dp outside left/right, 10dp outside top/bottom of stage card)
                val outerInsetX = 2.0.dp.toPx()
                val outerInsetY = 2.0.dp.toPx()
                val leftRail = outerInsetX
                val rightRail = (w - outerInsetX).coerceAtLeast(leftRail + 1f)
                val topRail = outerInsetY
                val bottomRail = (h - outerInsetY).coerceAtLeast(topRail + 1f)

                val cx = (leftRail + rightRail) * 0.5f
                val cy = (topRail + bottomRail) * 0.5f

                val breath = 0.86f + 0.14f * sin(t * 1.05f)
                val counterBreath = 0.86f + 0.14f * cos(t * 0.92f + 0.9f)
                val driftPx = 2.8.dp.toPx()
                val driftX = sin(t * 0.72f) * driftPx
                val driftY = cos(t * 0.61f + 0.8f) * driftPx

                val accentCol = if (palette.isDaylight) palette.inkAccent else palette.accent
                val warmIvory = lerp(inkColor, accentCol, 0.20f)
                val cropGold = accentCol.copy(alpha = 0.68f * breath)
                val cropIvory = warmIvory.copy(alpha = 0.54f * breath)
                val strokeCrop = 1.45.dp.toPx()
                val strokeFine = 0.90.dp.toPx()

                val cropArmH = 28.dp.toPx()
                val cropArmV = 24.dp.toPx()
                val miterGap = 3.2.dp.toPx()
                val bullR = 4.2.dp.toPx()
                val bullCross = 6.6.dp.toPx()
                val bullSpin = (t * 12f) % 360f

                // 1. 4 Out-of-Frame Editorial Print Crop Brackets, Registration Bullseyes (⊕) & Breathing Stars (✦)
                for (c in 0 until 4) {
                    val sx = CORNER_SIGNS_X[c]
                    val sy = CORNER_SIGNS_Y[c]
                    val vx = if (sx > 0f) leftRail else rightRail
                    val vy = if (sy > 0f) topRail else bottomRail

                    // Press crop bracket with authentic printmaker's corner miter gap + trim spur
                    drawLine(
                        color = cropGold,
                        start = Offset(vx + sx * miterGap, vy),
                        end = Offset(vx + sx * (miterGap + cropArmH), vy),
                        strokeWidth = strokeCrop,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = cropGold,
                        start = Offset(vx, vy + sy * miterGap),
                        end = Offset(vx, vy + sy * (miterGap + cropArmV)),
                        strokeWidth = strokeCrop,
                        cap = StrokeCap.Round,
                    )
                    // Inner fine registration step tick
                    val stepIn = 5.2.dp.toPx()
                    val innerArm = 12.dp.toPx()
                    drawLine(
                        color = cropIvory.copy(alpha = 0.36f),
                        start = Offset(vx + sx * stepIn, vy + sy * stepIn),
                        end = Offset(vx + sx * (stepIn + innerArm), vy + sy * stepIn),
                        strokeWidth = strokeFine,
                    )
                    drawLine(
                        color = cropIvory.copy(alpha = 0.36f),
                        start = Offset(vx + sx * stepIn, vy + sy * stepIn),
                        end = Offset(vx + sx * stepIn, vy + sy * (stepIn + innerArm)),
                        strokeWidth = strokeFine,
                    )

                    // Registration bullseye (⊕) hovering along each outer vertical bleed rail
                    val bx = vx + sx * 7.2.dp.toPx()
                    val by = vy + sy * 42.dp.toPx()
                    val bullCol = if (c % 2 == 0) cropGold.copy(alpha = 0.62f) else cropIvory.copy(alpha = 0.56f)
                    drawCircle(
                        color = bullCol,
                        radius = bullR,
                        center = Offset(bx, by),
                        style = strokes.thin090,
                    )
                    drawCircle(
                        color = bullCol.copy(alpha = bullCol.alpha * 0.65f),
                        radius = bullR * 0.38f,
                        center = Offset(bx, by),
                    )
                    rotate(degrees = if (c % 2 == 0) bullSpin else -bullSpin, pivot = Offset(bx, by)) {
                        drawLine(
                            color = bullCol,
                            start = Offset(bx - bullCross, by),
                            end = Offset(bx + bullCross, by),
                            strokeWidth = strokeFine,
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = bullCol,
                            start = Offset(bx, by - bullCross),
                            end = Offset(bx, by + bullCross),
                            strokeWidth = strokeFine,
                            cap = StrokeCap.Round,
                        )
                    }

                    // Breathing gold/ivory 4-point editorial star (✦) hovering right outside Plane 0's 26dp rounded corner arc
                    val starPhaseSign = if (c == 0 || c == 3) 1f else -1f
                    val starX = (vx + sx * 11.5.dp.toPx() + driftX * starPhaseSign).coerceIn(9.5.dp.toPx(), (w - 9.5.dp.toPx()).coerceAtLeast(9.5.dp.toPx()))
                    val starY = (vy + sy * 11.5.dp.toPx() + driftY * sx).coerceIn(9.5.dp.toPx(), (h - 9.5.dp.toPx()).coerceAtLeast(9.5.dp.toPx()))
                    val starScale = if (c % 2 == 0) breath else counterBreath
                    val starRadius = (if (c == 1 || c == 2) 8.4.dp.toPx() else 7.2.dp.toPx()) * starScale
                    val starColor = if (c == 0 || c == 3) {
                        palette.accent.copy(alpha = 0.84f)
                    } else {
                        warmIvory.copy(alpha = 0.78f)
                    }
                    drawFourPointEditorialStar(
                        reusablePath = starPath,
                        centerX = starX,
                        centerY = starY,
                        radius = starRadius,
                        color = starColor,
                    )
                }

                // 2. Top & Bottom Mid-Edge Print Calibration Micro-Ticks + Top-Left Cover-Palette Registration Dots
                val calHalfSpan = 54.dp.toPx()
                val calStep = 18.dp.toPx()
                drawLine(
                    color = cropIvory.copy(alpha = 0.24f),
                    start = Offset(cx - calHalfSpan, topRail + 3.dp.toPx()),
                    end = Offset(cx + calHalfSpan, topRail + 3.dp.toPx()),
                    strokeWidth = 0.75.dp.toPx(),
                )
                drawLine(
                    color = cropIvory.copy(alpha = 0.24f),
                    start = Offset(cx - calHalfSpan, bottomRail - 3.dp.toPx()),
                    end = Offset(cx + calHalfSpan, bottomRail - 3.dp.toPx()),
                    strokeWidth = 0.75.dp.toPx(),
                )
                for (k in -3..3) {
                    val tx = cx + k * calStep
                    val tickLen = if (k == 0) 6.2.dp.toPx() else 3.2.dp.toPx()
                    val tickCol = if (k == 0) cropGold else cropIvory.copy(alpha = 0.38f)
                    drawLine(
                        color = tickCol,
                        start = Offset(tx, topRail),
                        end = Offset(tx, topRail + tickLen),
                        strokeWidth = if (k == 0) 1.15.dp.toPx() else 0.80.dp.toPx(),
                    )
                    drawLine(
                        color = tickCol,
                        start = Offset(tx, bottomRail - tickLen),
                        end = Offset(tx, bottomRail),
                        strokeWidth = if (k == 0) 1.15.dp.toPx() else 0.80.dp.toPx(),
                    )
                }

                // Cover-palette CMYK-style registration color dots along the top-left outer bleed rail
                val dotY = topRail + 4.4.dp.toPx()
                val dotStartX = leftRail + 48.dp.toPx()
                val dotPitch = 8.5.dp.toPx()
                val dotRadius = 1.55.dp.toPx() // 3.1dp diameter print swatch circles at 0.55f alpha
                for (d in 0 until 4) {
                    val dx = dotStartX + d * dotPitch
                    val swatch = when (d) {
                        0 -> lerp(palette.deepBase, warmIvory, 0.22f)
                        1 -> palette.primary
                        2 -> palette.secondary
                        else -> palette.accent
                    }
                    drawCircle(
                        color = swatch.copy(alpha = 0.55f),
                        radius = dotRadius,
                        center = Offset(dx, dotY),
                    )
                    drawCircle(
                        color = warmIvory.copy(alpha = 0.28f),
                        radius = dotRadius + 0.55.dp.toPx(),
                        center = Offset(dx, dotY),
                        style = strokes.hair075,
                    )
                }

                // 3. Central Counter-Rotating Editorial Compass Arcs & Drifting `+ / ×` Typography Marks
                val arcR = size.minDimension * 0.34f
                val arcSpinDeg = (t * 9.2f) % 360f
                val arcTopLeft = Offset(cx - arcR, cy - arcR)
                val arcSize = Size(arcR * 2f, arcR * 2f)

                drawArc(
                    color = palette.accent.copy(alpha = 0.24f),
                    startAngle = -38f + arcSpinDeg,
                    sweepAngle = 76f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = strokes.round095,
                )
                drawArc(
                    color = warmIvory.copy(alpha = 0.18f),
                    startAngle = 142f + arcSpinDeg,
                    sweepAngle = 76f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = strokes.round095,
                )

                val innerArcR = arcR * 0.85f
                val innerTopLeft = Offset(cx - innerArcR, cy - innerArcR)
                val innerSize = Size(innerArcR * 2f, innerArcR * 2f)
                drawArc(
                    color = palette.accent.copy(alpha = 0.16f),
                    startAngle = 48f - arcSpinDeg * 0.78f,
                    sweepAngle = 58f,
                    useCenter = false,
                    topLeft = innerTopLeft,
                    size = innerSize,
                    style = strokes.hair075,
                )
                drawArc(
                    color = warmIvory.copy(alpha = 0.13f),
                    startAngle = 228f - arcSpinDeg * 0.78f,
                    sweepAngle = 58f,
                    useCenter = false,
                    topLeft = innerTopLeft,
                    size = innerSize,
                    style = strokes.hair075,
                )

                // Drifting `+` and `×` editorial typography registration marks framing the hero lyrics
                val plusArm = 5.8.dp.toPx()
                val plusSpin = (t * 13.5f) % 360f
                val plusL = Offset(cx - arcR * 1.18f + driftX * 1.4f, cy - arcR * 0.56f + driftY)
                val plusR = Offset(cx + arcR * 1.18f - driftX * 1.4f, cy + arcR * 0.56f - driftY)
                val regGold = palette.accent.copy(alpha = 0.46f * breath)
                val regIvory = warmIvory.copy(alpha = 0.36f * counterBreath)

                drawCircle(regGold.copy(alpha = 0.26f), radius = plusArm * 0.68f, center = plusL, style = strokes.hair075)
                rotate(degrees = plusSpin, pivot = plusL) {
                    drawLine(regGold, Offset(plusL.x - plusArm, plusL.y), Offset(plusL.x + plusArm, plusL.y), 0.95.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(regGold, Offset(plusL.x, plusL.y - plusArm), Offset(plusL.x, plusL.y + plusArm), 0.95.dp.toPx(), cap = StrokeCap.Round)
                }

                drawCircle(regIvory.copy(alpha = 0.24f), radius = plusArm * 0.68f, center = plusR, style = strokes.hair075)
                rotate(degrees = -plusSpin, pivot = plusR) {
                    drawLine(regIvory, Offset(plusR.x - plusArm, plusR.y), Offset(plusR.x + plusArm, plusR.y), 0.95.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(regIvory, Offset(plusR.x, plusR.y - plusArm), Offset(plusR.x, plusR.y + plusArm), 0.95.dp.toPx(), cap = StrokeCap.Round)
                }

                val crossArm = 4.6.dp.toPx()
                val crossSpin = 45f - (t * 10.5f) % 360f
                val crossL = Offset(cx - arcR * 1.05f - driftY, cy + arcR * 0.44f + driftX)
                val crossR = Offset(cx + arcR * 1.05f + driftY, cy - arcR * 0.44f - driftX)
                rotate(degrees = crossSpin, pivot = crossL) {
                    drawLine(regIvory, Offset(crossL.x - crossArm, crossL.y), Offset(crossL.x + crossArm, crossL.y), 0.90.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(regIvory, Offset(crossL.x, crossL.y - crossArm), Offset(crossL.x, crossL.y + crossArm), 0.90.dp.toPx(), cap = StrokeCap.Round)
                }
                rotate(degrees = -crossSpin, pivot = crossR) {
                    drawLine(regGold, Offset(crossR.x - crossArm, crossR.y), Offset(crossR.x + crossArm, crossR.y), 0.90.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(regGold, Offset(crossR.x, crossR.y - crossArm), Offset(crossR.x, crossR.y + crossArm), 0.90.dp.toPx(), cap = StrokeCap.Round)
                }
            }
        }
    }
}

/**
 * 2A. `十四行 Sonnet` (Plane 1 `+midZDp`) — Optical Anamorphic Director's Finder Gate hovering
 * outside the Plane 0 stage border with double-stepped corner brackets, rangefinder center-axis
 * ticks, `2.39 : 1` vertical graduation micro-rulers, and gentle breathing focal crosshairs.
 */
@Composable
internal fun SonnetOutOfFrameViewfinderLayer(
    palette: CoverFluidPalette,
    midZMod: Modifier,
    rightOutOfFrameAllowed: Boolean,
    isPlaying: Boolean = true,
    inkColor: Color = Color.White,
    modifier: Modifier = Modifier,
) {
    val rightBleedDp by animateDpAsState(
        targetValue = if (rightOutOfFrameAllowed) 11.dp else 10.dp,
        animationSpec = tween(durationMillis = 240),
        label = "sonnetRightBleedDp",
    )
    val phaseState = rememberTier2PhaseState(speed = 0.42f, isPlaying = isPlaying, pausedSpeedMultiplier = 0.18f)
    val strokes = rememberTier2Strokes()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val hostWidth = (maxWidth + 11.dp + rightBleedDp).coerceAtLeast(1.dp)
        val hostHeight = (maxHeight + 22.dp).coerceAtLeast(1.dp)

        Box(
            modifier = Modifier
                .outOfFrameStageHost(
                    offsetX = (-11).dp,
                    offsetY = (-11).dp,
                    width = hostWidth,
                    height = hostHeight,
                )
                .then(midZMod),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = phaseState.value
                val w = size.width
                val h = size.height

                val inset = 1.8.dp.toPx()
                val left = inset
                val right = (w - inset).coerceAtLeast(left + 1f)
                val top = inset
                val bottom = (h - inset).coerceAtLeast(top + 1f)
                val cx = (left + right) * 0.5f
                val cy = (top + bottom) * 0.5f

                val accentTone = if (palette.isDaylight) palette.inkAccent else palette.accent
                val focalBreath = 0.85f + 0.15f * sin(t * 1.15f)
                val whiteBracket = inkColor.copy(alpha = 0.62f)
                val accentBracket = accentTone.copy(alpha = 0.72f * focalBreath)
                val railHairline = inkColor.copy(alpha = if (palette.isDaylight) 0.18f else 0.13f)

                val outerArmH = 30.dp.toPx()
                val outerArmV = 24.dp.toPx()
                val stepOffset = 5.5.dp.toPx()
                val innerArmH = 15.dp.toPx()
                val innerArmV = 12.dp.toPx()
                val centerGap = 24.dp.toPx()

                // Gapped outer anamorphic finder gate guide rails
                val hRailInset = outerArmH + 10.dp.toPx()
                if (cx - centerGap > left + hRailInset) {
                    drawLine(railHairline, Offset(left + hRailInset, top), Offset(cx - centerGap, top), 0.75.dp.toPx())
                    drawLine(railHairline, Offset(cx + centerGap, top), Offset(right - hRailInset, top), 0.75.dp.toPx())
                    drawLine(railHairline, Offset(left + hRailInset, bottom), Offset(cx - centerGap, bottom), 0.75.dp.toPx())
                    drawLine(railHairline, Offset(cx + centerGap, bottom), Offset(right - hRailInset, bottom), 0.75.dp.toPx())
                }

                // 1. Double-Stepped Outer White / Accent Viewfinder Corner Brackets
                for (c in 0 until 4) {
                    val sx = CORNER_SIGNS_X[c]
                    val sy = CORNER_SIGNS_Y[c]
                    val px = if (sx > 0f) left else right
                    val py = if (sy > 0f) top else bottom

                    drawLine(whiteBracket, Offset(px, py), Offset(px + sx * outerArmH, py), 1.40.dp.toPx(), cap = StrokeCap.Square)
                    drawLine(whiteBracket, Offset(px, py), Offset(px, py + sy * outerArmV), 1.40.dp.toPx(), cap = StrokeCap.Square)

                    val ix = px + sx * stepOffset
                    val iy = py + sy * stepOffset
                    drawLine(accentBracket, Offset(ix, iy), Offset(ix + sx * innerArmH, iy), 0.95.dp.toPx(), cap = StrokeCap.Square)
                    drawLine(accentBracket, Offset(ix, iy), Offset(ix, iy + sy * innerArmV), 0.95.dp.toPx(), cap = StrokeCap.Square)

                    drawCircle(
                        color = accentBracket,
                        radius = 1.3.dp.toPx(),
                        center = Offset(ix + sx * 3.2.dp.toPx(), iy + sy * 3.2.dp.toPx()),
                    )
                }

                // 2. Top / Bottom / Left / Right Optical Center-Axis Rangefinder Ticks
                val chHalf = 6.2.dp.toPx() * (0.94f + 0.06f * focalBreath)
                val vernierStep = 9.5.dp.toPx()

                // Top & bottom center optical rangefinders
                drawLine(accentBracket, Offset(cx - chHalf, top), Offset(cx + chHalf, top), 1.1.dp.toPx())
                drawLine(whiteBracket, Offset(cx, top), Offset(cx, top + chHalf * 1.15f), 1.0.dp.toPx())
                drawLine(accentBracket, Offset(cx - chHalf, bottom), Offset(cx + chHalf, bottom), 1.1.dp.toPx())
                drawLine(whiteBracket, Offset(cx, bottom - chHalf * 1.15f), Offset(cx, bottom), 1.0.dp.toPx())

                for (v in -2..2) {
                    if (v == 0) continue
                    val vx = cx + v * vernierStep
                    val vLen = 3.0.dp.toPx()
                    drawLine(inkColor.copy(alpha = 0.28f), Offset(vx, top), Offset(vx, top + vLen), 0.75.dp.toPx())
                    drawLine(inkColor.copy(alpha = 0.28f), Offset(vx, bottom - vLen), Offset(vx, bottom), 0.75.dp.toPx())
                }

                // Quarter-frame anamorphic horizontal gate markers (25% / 75%)
                val spanW = right - left
                val qTick = 3.8.dp.toPx()
                for (q in 0 until 2) {
                    val qx = left + spanW * if (q == 0) 0.25f else 0.75f
                    drawLine(inkColor.copy(alpha = 0.34f), Offset(qx, top), Offset(qx, top + qTick), 0.85.dp.toPx())
                    drawLine(inkColor.copy(alpha = 0.34f), Offset(qx, bottom - qTick), Offset(qx, bottom), 0.85.dp.toPx())
                    drawCircle(accentBracket.copy(alpha = 0.48f), 1.3.dp.toPx(), Offset(qx, top + qTick + 3.dp.toPx()))
                    drawCircle(accentBracket.copy(alpha = 0.48f), 1.3.dp.toPx(), Offset(qx, bottom - qTick - 3.dp.toPx()))
                }

                // Left & right center optical rangefinders
                drawLine(accentBracket, Offset(left, cy - chHalf), Offset(left, cy + chHalf), 1.1.dp.toPx())
                drawLine(whiteBracket, Offset(left, cy), Offset(left + chHalf * 1.15f, cy), 1.0.dp.toPx())
                drawLine(accentBracket, Offset(right, cy - chHalf), Offset(right, cy + chHalf), 1.1.dp.toPx())
                drawLine(whiteBracket, Offset(right - chHalf * 1.15f, cy), Offset(right, cy), 1.0.dp.toPx())

                // 3. Subtle 2.39 : 1 Widescreen Gate Emblem & Vertical Graduation Micro-Rulers along Left & Right Outer Rails
                val rulerPitch = 14.dp.toPx()
                val majorTick = 5.4.dp.toPx()
                val minorTick = 2.8.dp.toPx()
                for (g in -6..6) {
                    if (g == 0) continue
                    val gy = cy + g * rulerPitch
                    if (gy <= top + outerArmV + 8.dp.toPx() || gy >= bottom - outerArmV - 8.dp.toPx()) continue
                    val isMajor = (g % 3 == 0)
                    val len = if (isMajor) majorTick else minorTick
                    val col = if (isMajor) accentBracket.copy(alpha = 0.56f) else inkColor.copy(alpha = 0.26f)
                    val sw = if (isMajor) 0.95.dp.toPx() else 0.75.dp.toPx()
                    drawLine(col, Offset(left, gy), Offset(left + len, gy), sw)
                    drawLine(col, Offset(right - len, gy), Offset(right, gy), sw)
                }

                // Crisp 2.39 : 1 miniature anamorphic aspect gate icon above both vertical rulers
                val badgeW = 9.6.dp.toPx()
                val badgeH = 4.1.dp.toPx() // exact 2.39 : 1 ratio
                val badgeY = (cy - 7.5f * rulerPitch).coerceAtLeast(top + outerArmV + 10.dp.toPx())
                drawRect(
                    color = accentBracket.copy(alpha = 0.52f),
                    topLeft = Offset(left + 0.8.dp.toPx(), badgeY - badgeH * 0.5f),
                    size = Size(badgeW, badgeH),
                    style = strokes.hair075,
                )
                drawRect(
                    color = accentBracket.copy(alpha = 0.52f),
                    topLeft = Offset(right - 0.8.dp.toPx() - badgeW, badgeY - badgeH * 0.5f),
                    size = Size(badgeW, badgeH),
                    style = strokes.hair075,
                )

                // 4. Gentle Breathing Focal Crosshairs at outer rule-of-thirds optical anchor points
                val focusArm = 4.6.dp.toPx() * (0.90f + 0.10f * focalBreath)
                val focusGap = 1.8.dp.toPx()
                val focusCol = accentTone.copy(alpha = 0.34f * focalBreath)
                val focusWhite = inkColor.copy(alpha = 0.24f * focalBreath)
                val spanH = bottom - top
                for (r in 0 until 4) {
                    val fx = left + spanW * if (r % 2 == 0) 0.14f else 0.86f
                    val fy = top + spanH * if (r < 2) 0.20f else 0.80f
                    drawLine(focusCol, Offset(fx - focusArm, fy), Offset(fx - focusGap, fy), 0.85.dp.toPx())
                    drawLine(focusCol, Offset(fx + focusGap, fy), Offset(fx + focusArm, fy), 0.85.dp.toPx())
                    drawLine(focusWhite, Offset(fx, fy - focusArm), Offset(fx, fy - focusGap), 0.85.dp.toPx())
                    drawLine(focusWhite, Offset(fx, fy + focusGap), Offset(fx, fy + focusArm), 0.85.dp.toPx())
                }
            }
        }
    }
}

private data class SonnetWatermarkLabels(
    val primaryDisplay: String,
    val secondaryDisplay: String,
)

private fun buildSonnetWatermarkLabels(
    trackTitle: String,
    trackArtist: String,
): SonnetWatermarkLabels {
    val cleanedTitle = trackTitle
        .substringBefore('(')
        .substringBefore('（')
        .substringBefore('[')
        .substringBefore('【')
        .trim()
        .ifBlank { trackTitle.trim() }
        .uppercase()
        .take(14)
        .ifBlank { "SONNET" }

    val cleanedArtist = trackArtist
        .replace("/", " · ")
        .replace("&", " · ")
        .trim()
        .uppercase()
        .take(18)
        .ifBlank { "SONNET · XIV" }

    return SonnetWatermarkLabels(
        primaryDisplay = cleanedTitle,
        secondaryDisplay = cleanedArtist,
    )
}

/**
 * 2B. `十四行 Sonnet` (Plane 0 `0.dp`, mounted inside the clipped Plane 0 rounded stage card) —
 * Whisper-subtle Swiss editorial grid hairlines, giant geometric construction circle/arc rule,
 * and oversized decorative display typography (`108.sp` / `76.sp`) anchored at Plane 0 so `+56.dp`
 * foreground poetry floats dramatically in front with rich binocular parallax.
 */
@Composable
fun SonnetBackdropTypographyWatermark(
    palette: CoverFluidPalette,
    trackTitle: String,
    trackArtist: String,
    inkColor: Color = if (palette.isDaylight) palette.inkPrimary else Color.White,
    modifier: Modifier = Modifier,
) {
    val labels = remember(trackTitle, trackArtist) {
        buildSonnetWatermarkLabels(trackTitle = trackTitle, trackArtist = trackArtist)
    }
    val strokes = rememberTier2Strokes()
    val accentTone = if (palette.isDaylight) palette.inkAccent else palette.accent

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val minDim = size.minDimension

            val gridWhite = inkColor.copy(alpha = if (palette.isDaylight) 0.082f else 0.058f)
            val gridAccent = accentTone.copy(alpha = 0.072f)
            val nodeCol = inkColor.copy(alpha = if (palette.isDaylight) 0.11f else 0.085f)
            val hairPx = 0.85.dp.toPx()

            val colA = w * 0.16f
            val colB = w * 0.62f
            val colC = w * 0.85f
            val rowTop = h * 0.22f
            val rowMid = h * 0.50f
            val rowBot = h * 0.78f

            // Swiss modular orthogonal grid hairlines
            drawLine(gridWhite, Offset(colA, 0f), Offset(colA, h), hairPx)
            drawLine(gridAccent, Offset(colB, 0f), Offset(colB, h), hairPx)
            drawLine(gridWhite, Offset(colC, 0f), Offset(colC, h), hairPx)

            drawLine(gridWhite, Offset(0f, rowTop), Offset(w, rowTop), hairPx)
            drawLine(gridWhite.copy(alpha = 0.045f), Offset(0f, rowMid), Offset(w, rowMid), hairPx)
            drawLine(gridWhite, Offset(0f, rowBot), Offset(w, rowBot), hairPx)

            // Architectural Swiss diagonal construction rule
            drawLine(
                color = accentTone.copy(alpha = 0.056f),
                start = Offset(colA, h * 0.94f),
                end = Offset(colC, h * 0.06f),
                strokeWidth = hairPx,
            )

            // Giant geometric Swiss circle & concentric arc rule
            val circleCenter = Offset(colB, rowMid)
            val mainR = minDim * 0.45f
            drawCircle(
                color = accentTone.copy(alpha = 0.078f),
                radius = mainR,
                center = circleCenter,
                style = strokes.fine105,
            )
            val outerR = minDim * 0.58f
            drawArc(
                color = inkColor.copy(alpha = if (palette.isDaylight) 0.082f else 0.058f),
                startAngle = -125f,
                sweepAngle = 215f,
                useCenter = false,
                topLeft = Offset(circleCenter.x - outerR, circleCenter.y - outerR),
                size = Size(outerR * 2f, outerR * 2f),
                style = strokes.hair075,
            )
            drawCircle(
                color = inkColor.copy(alpha = if (palette.isDaylight) 0.078f else 0.055f),
                radius = minDim * 0.24f,
                center = circleCenter,
                style = strokes.hair075,
            )

            // Grid intersection registration crosshairs
            val crossArm = 4.5.dp.toPx()
            for (ix in 0 until 2) {
                val gx = if (ix == 0) colA else colB
                for (iy in 0 until 2) {
                    val gy = if (iy == 0) rowTop else rowBot
                    drawLine(nodeCol, Offset(gx - crossArm, gy), Offset(gx + crossArm, gy), hairPx)
                    drawLine(nodeCol, Offset(gx, gy - crossArm), Offset(gx, gy + crossArm), hairPx)
                }
            }
        }

        // Top-left monumental 108.sp decorative title watermark
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 34.dp, top = 22.dp, end = 96.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "SONNET · XIV  //  SWISS EDITION",
                style = PicoTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp,
                ),
                color = accentTone.copy(alpha = if (palette.isDaylight) 0.095f else 0.082f),
                maxLines = 1,
                overflow = TextOverflow.Clip,
            )
            Text(
                text = labels.primaryDisplay,
                style = PicoTheme.typography.labelMedium.copy(
                    fontSize = 108.sp,
                    lineHeight = 110.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 6.sp,
                ),
                color = accentTone.copy(alpha = if (palette.isDaylight) 0.078f else 0.065f),
                maxLines = 1,
                overflow = TextOverflow.Clip,
            )
        }

        // Bottom-right oversized 76.sp artist / SONNET · XIV editorial watermark
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(start = 96.dp, end = 36.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = labels.secondaryDisplay,
                style = PicoTheme.typography.labelMedium.copy(
                    fontSize = 76.sp,
                    lineHeight = 80.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 5.sp,
                ),
                color = inkColor.copy(alpha = if (palette.isDaylight) 0.088f else 0.065f),
                maxLines = 1,
                overflow = TextOverflow.Clip,
            )
            Text(
                text = "SONNET · XIV  ·  2.39 : 1",
                style = PicoTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 3.5.sp,
                ),
                color = inkColor.copy(alpha = if (palette.isDaylight) 0.098f else 0.074f),
                maxLines = 1,
                overflow = TextOverflow.Clip,
            )
        }
    }
}

private data class TemperaMatSeedSpec(
    val paperEdgeOffsetDp: Float,
    val cornerArmHDp: Float,
    val cornerArmVDp: Float,
)

private fun buildTemperaMatSeedSpec(trackSeed: String): TemperaMatSeedSpec {
    val h = trackSeed.hashCode()
    val r0 = tier2Hash21(h, 101)
    val r1 = tier2Hash21(h, 211)
    val r2 = tier2Hash21(h, 307)
    return TemperaMatSeedSpec(
        paperEdgeOffsetDp = 10.0f + r0 * 2.5f,
        cornerArmHDp = 24f + r1 * 6f,
        cornerArmVDp = 20f + r2 * 5f,
    )
}

/**
 * 3. `蛋彩 Tempera` — Restrained Out-of-Frame Museum Mat Corner Brackets, Subtle Registration Ticks,
 * and Thin Outer Paper-Edge Accents stepping `~10..14.dp` outside the four corners/edges of the stage
 * frame at `midZMod` (respecting `rightOutOfFrameAllowed`).
 *
 * Plane 2 Web `Tempera` now renders 100% of its `duo` + `textInversion` blocks, shadows, echoes, and
 * fragments, so all interior overlapping collage slabs have been removed.
 */
@Composable
internal fun TemperaOutOfFrameCollageMatLayer(
    palette: CoverFluidPalette,
    trackSeed: String,
    midZMod: Modifier,
    rightOutOfFrameAllowed: Boolean,
    inkColor: Color = Color(0xFFF5EFE6),
    modifier: Modifier = Modifier,
) {
    val rightBleedDp by animateDpAsState(
        targetValue = if (rightOutOfFrameAllowed) 14.dp else 11.dp,
        animationSpec = tween(durationMillis = 250),
        label = "temperaRightBleedDp",
    )
    val spec = remember(trackSeed) { buildTemperaMatSeedSpec(trackSeed) }
    val strokes = rememberTier2Strokes()
    val diamondPath = remember { Path() }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val hostWidth = (maxWidth + 14.dp + rightBleedDp).coerceAtLeast(1.dp)
        val hostHeight = (maxHeight + 28.dp).coerceAtLeast(1.dp)

        Box(
            modifier = Modifier
                .outOfFrameStageHost(
                    offsetX = (-14).dp,
                    offsetY = (-14).dp,
                    width = hostWidth,
                    height = hostHeight,
                )
                .then(midZMod),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                val leftBleedPx = 14.dp.toPx()
                val topBleedPx = 14.dp.toPx()
                val bottomBleedPx = 14.dp.toPx()
                val rightBleedPx = rightBleedDp.toPx()

                // Exact Plane 0 stage trim boundaries inside this unclipped Canvas
                val trimLeft = leftBleedPx
                val trimTop = topBleedPx
                val trimRight = (w - rightBleedPx).coerceAtLeast(trimLeft + 1f)
                val trimBottom = (h - bottomBleedPx).coerceAtLeast(trimTop + 1f)

                val warmLinenIvory = inkColor
                val accentTone = if (palette.isDaylight) palette.inkAccent else palette.accent
                val matEdgePx = spec.paperEdgeOffsetDp.dp.toPx()
                val outerLeft = (trimLeft - matEdgePx).coerceAtLeast(2.dp.toPx())
                val outerTop = (trimTop - matEdgePx).coerceAtLeast(2.dp.toPx())
                val outerBottom = (trimBottom + matEdgePx).coerceAtMost(h - 2.dp.toPx())
                val outerRight = if (rightOutOfFrameAllowed) {
                    (trimRight + matEdgePx).coerceAtMost(w - 2.dp.toPx())
                } else {
                    (trimRight + 8.dp.toPx()).coerceAtMost(w - 2.dp.toPx())
                }
                val cx = (outerLeft + outerRight) * 0.5f
                val cy = (outerTop + outerBottom) * 0.5f

                val cornerArmH = spec.cornerArmHDp.dp.toPx()
                val cornerArmV = spec.cornerArmVDp.dp.toPx()
                val stepInPx = 4.6.dp.toPx()
                val innerArmPx = 11.dp.toPx()
                val diamondR = 2.0.dp.toPx()

                val bracketIvory = warmLinenIvory.copy(alpha = 0.52f)
                val bracketAccent = lerp(warmLinenIvory, accentTone, 0.55f).copy(alpha = 0.62f)
                val paperEdgeCol = warmLinenIvory.copy(alpha = 0.24f)
                val paperEdgeAccent = lerp(warmLinenIvory, if (palette.isDaylight) palette.inkSecondary else palette.primary, 0.45f).copy(alpha = 0.20f)
                val tickCol = warmLinenIvory.copy(alpha = 0.34f)
                val tickAccent = accentTone.copy(alpha = 0.52f)

                // 1. Thin Outer Paper-Edge Accents (gapped museum rag-paper edge lines flanking all 4 outer sides)
                val gapH = cornerArmH + 16.dp.toPx()
                val gapV = cornerArmV + 16.dp.toPx()
                val centerGap = 28.dp.toPx()
                val paperSW = 0.80.dp.toPx()
                val doubleShift = 2.6.dp.toPx()

                if (cx - centerGap > outerLeft + gapH) {
                    drawLine(paperEdgeCol, Offset(outerLeft + gapH, outerTop), Offset(cx - centerGap, outerTop), paperSW)
                    drawLine(paperEdgeCol, Offset(cx + centerGap, outerTop), Offset(outerRight - gapH, outerTop), paperSW)
                    drawLine(paperEdgeCol, Offset(outerLeft + gapH, outerBottom), Offset(cx - centerGap, outerBottom), paperSW)
                    drawLine(paperEdgeCol, Offset(cx + centerGap, outerBottom), Offset(outerRight - gapH, outerBottom), paperSW)

                    // Subtle secondary deckle paper-sheet shadow edge stepped 2.6.dp outward
                    val deckleLeft = outerLeft + gapH + 34.dp.toPx()
                    val deckleRight = outerRight - gapH - 34.dp.toPx()
                    if (deckleRight > deckleLeft && cx - centerGap > deckleLeft) {
                        drawLine(paperEdgeAccent, Offset(deckleLeft, outerTop - doubleShift), Offset(cx - centerGap - 18.dp.toPx(), outerTop - doubleShift), 0.65.dp.toPx())
                        drawLine(paperEdgeAccent, Offset(cx + centerGap + 18.dp.toPx(), outerBottom + doubleShift), Offset(deckleRight, outerBottom + doubleShift), 0.65.dp.toPx())
                    }
                }
                if (cy - centerGap > outerTop + gapV) {
                    drawLine(paperEdgeCol, Offset(outerLeft, outerTop + gapV), Offset(outerLeft, cy - centerGap), paperSW)
                    drawLine(paperEdgeCol, Offset(outerLeft, cy + centerGap), Offset(outerLeft, outerBottom - gapV), paperSW)
                    drawLine(paperEdgeCol, Offset(outerRight, outerTop + gapV), Offset(outerRight, cy - centerGap), paperSW)
                    drawLine(paperEdgeCol, Offset(outerRight, cy + centerGap), Offset(outerRight, outerBottom - gapV), paperSW)
                }

                // 2. Out-of-Frame Museum Mat Corner Brackets (outer ivory/accent L + inner fine step + diamond pin)
                for (c in 0 until 4) {
                    val sx = CORNER_SIGNS_X[c]
                    val sy = CORNER_SIGNS_Y[c]
                    val px = if (sx > 0f) outerLeft else outerRight
                    val py = if (sy > 0f) outerTop else outerBottom

                    drawLine(
                        color = bracketAccent,
                        start = Offset(px, py),
                        end = Offset(px + sx * cornerArmH, py),
                        strokeWidth = 1.25.dp.toPx(),
                        cap = StrokeCap.Square,
                    )
                    drawLine(
                        color = bracketIvory,
                        start = Offset(px, py),
                        end = Offset(px, py + sy * cornerArmV),
                        strokeWidth = 1.25.dp.toPx(),
                        cap = StrokeCap.Square,
                    )

                    val ix = px + sx * stepInPx
                    val iy = py + sy * stepInPx
                    drawLine(
                        color = bracketIvory.copy(alpha = 0.34f),
                        start = Offset(ix, iy),
                        end = Offset(ix + sx * innerArmPx, iy),
                        strokeWidth = 0.75.dp.toPx(),
                    )
                    drawLine(
                        color = bracketIvory.copy(alpha = 0.34f),
                        start = Offset(ix, iy),
                        end = Offset(ix, iy + sy * innerArmPx),
                        strokeWidth = 0.75.dp.toPx(),
                    )

                    drawDiamondPin(
                        reusablePath = diamondPath,
                        centerX = px + sx * 2.2.dp.toPx(),
                        centerY = py + sy * 2.2.dp.toPx(),
                        radius = diamondR,
                        color = bracketAccent.copy(alpha = 0.80f),
                    )
                }

                // 3. Subtle Registration Ticks at Mid-Edges & Quarter-Edges + Top-Left Pigment Swatch Dots
                val majTick = 5.4.dp.toPx()
                val minTick = 3.2.dp.toPx()
                for (k in -1..1) {
                    val tx = cx + k * 14.dp.toPx()
                    val tLen = if (k == 0) majTick else minTick
                    val tCol = if (k == 0) tickAccent else tickCol
                    val tSW = if (k == 0) 1.05.dp.toPx() else 0.75.dp.toPx()
                    drawLine(tCol, Offset(tx, outerTop - tLen * 0.35f), Offset(tx, outerTop + tLen * 0.65f), tSW)
                    drawLine(tCol, Offset(tx, outerBottom - tLen * 0.65f), Offset(tx, outerBottom + tLen * 0.35f), tSW)
                }
                for (k in -1..1) {
                    val ty = cy + k * 14.dp.toPx()
                    val tLen = if (k == 0) majTick else minTick
                    val tCol = if (k == 0) tickAccent else tickCol
                    val tSW = if (k == 0) 1.05.dp.toPx() else 0.75.dp.toPx()
                    drawLine(tCol, Offset(outerLeft - tLen * 0.35f, ty), Offset(outerLeft + tLen * 0.65f, ty), tSW)
                    drawLine(tCol, Offset(outerRight - tLen * 0.65f, ty), Offset(outerRight + tLen * 0.35f, ty), tSW)
                }

                // Discreet 3-dot archival pigment swatch row near top-left outer mat edge
                val swatchY = outerTop + 3.6.dp.toPx()
                val swatchStartX = outerLeft + cornerArmH + 22.dp.toPx()
                val swatchStep = 7.5.dp.toPx()
                val swatchR = 1.4.dp.toPx()
                for (d in 0 until 3) {
                    val swatchCol = when (d) {
                        0 -> palette.primary
                        1 -> palette.secondary
                        else -> palette.accent
                    }
                    val sx = swatchStartX + d * swatchStep
                    drawCircle(swatchCol.copy(alpha = 0.50f), radius = swatchR, center = Offset(sx, swatchY))
                    drawCircle(warmLinenIvory.copy(alpha = 0.24f), radius = swatchR + 0.5.dp.toPx(), center = Offset(sx, swatchY), style = strokes.hair075)
                }
            }
        }
    }
}

private fun DrawScope.drawCappellaVocalSonarAssembly(
    centerX: Float,
    centerY: Float,
    baseRadius: Float,
    isLeftSide: Boolean,
    focus: Float,
    vocalNorm: Float,
    phase: Float,
    baseColor: Color,
    highlightColor: Color,
    strokes: Tier2StrokeSet,
) {
    val isActivelySinging = focus > 0.5f
    val activity = ((focus - 0.22f) / 0.78f).coerceIn(0f, 1f)
    val idleBreath = 1f + 0.022f * sin(phase * 0.85f + if (isLeftSide) 0f else 1.2f)
    val vocalExpansion = 1f + activity * (0.032f + 0.108f * vocalNorm) // 1.00x .. 1.14x singing breath
    val breathScale = if (isActivelySinging) vocalExpansion else idleBreath * (0.98f + 0.05f * activity * vocalNorm)

    val center = Offset(centerX, centerY)
    val glowAlpha = 0.040f + activity * (0.045f + 0.055f * vocalNorm)

    // Layered zero-allocation soft vocal aura discs
    drawCircle(
        color = baseColor.copy(alpha = glowAlpha * 0.55f),
        radius = baseRadius * 0.94f * breathScale,
        center = center,
    )
    drawCircle(
        color = highlightColor.copy(alpha = glowAlpha),
        radius = baseRadius * 0.62f * breathScale,
        center = center,
    )

    // 3 Concentric vocal harmonic rings
    val ringAlphaBase = 0.16f + activity * (0.20f + 0.18f * vocalNorm)
    val r1 = baseRadius * 0.45f * breathScale
    val r2 = baseRadius * 0.67f * breathScale
    val r3 = baseRadius * 0.87f * breathScale

    drawCircle(
        color = baseColor.copy(alpha = ringAlphaBase * 0.72f),
        radius = r1,
        center = center,
        style = strokes.thin090,
    )
    drawCircle(
        color = lerp(baseColor, highlightColor, 0.35f).copy(alpha = ringAlphaBase * 0.88f),
        radius = r2,
        center = center,
        style = if (isActivelySinging) strokes.reg125 else strokes.thin090,
    )
    drawCircle(
        color = highlightColor.copy(alpha = ringAlphaBase),
        radius = r3,
        center = center,
        style = if (isActivelySinging) strokes.med150 else strokes.fine105,
    )

    // Outward-traveling vocal sonar ripple waves stepping outside the stage border when singing
    if (activity > 0.04f) {
        val outwardCenterDeg = if (isLeftSide) 180f else 0f
        for (wIdx in 0 until 2) {
            val prog = ((phase * 0.52f + wIdx * 0.50f) % 1f + 1f) % 1f
            val env = sin(prog * PI_F).coerceIn(0f, 1f)
            val rippleR = baseRadius * (0.56f + prog * (0.45f + 0.07f * vocalNorm))
            val rippleAlpha = env * activity * (0.18f + 0.28f * vocalNorm)
            if (rippleAlpha > 0.01f) {
                drawArc(
                    color = highlightColor.copy(alpha = rippleAlpha),
                    startAngle = outwardCenterDeg - 74f,
                    sweepAngle = 148f,
                    useCenter = false,
                    topLeft = Offset(centerX - rippleR, centerY - rippleR),
                    size = Size(rippleR * 2f, rippleR * 2f),
                    style = strokes.round120,
                )
            }
        }
    }

    // Outer segmented equalizer wave-arcs stepping 14..18dp outside the stage border into open XR space
    val outwardBaseDeg = if (isLeftSide) 180f else 0f
    val segCount = CAPPELLA_EQ_WEIGHTS.size
    val segStepDeg = 15.5f
    val segSweepBase = 10.2f
    val eqBaseR = baseRadius * 0.945f * breathScale

    for (i in 0 until segCount) {
        val relIdx = i - (segCount / 2)
        val weight = CAPPELLA_EQ_WEIGHTS[i]
        val waveMod = 0.5f + 0.5f * sin(phase * 3.1f + i * 0.72f + if (isLeftSide) 0f else 1.7f)
        val segLift = activity * vocalNorm * weight * (0.045f + 0.032f * waveMod)
        val segR = eqBaseR * (1f + segLift)
        val segAlpha = (0.15f + activity * (0.24f + 0.36f * vocalNorm * weight)).coerceIn(0.08f, 0.86f)
        val segCenterDeg = outwardBaseDeg + relIdx * segStepDeg
        val sweep = segSweepBase * (0.86f + 0.22f * activity * weight)

        drawArc(
            color = lerp(baseColor, highlightColor, 0.30f + 0.50f * weight * activity).copy(alpha = segAlpha),
            startAngle = segCenterDeg - sweep * 0.5f,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = Offset(centerX - segR, centerY - segR),
            size = Size(segR * 2f, segR * 2f),
            style = if (isActivelySinging && weight > 0.75f) strokes.round230 else strokes.round165,
        )
    }

    // Delicate inner duet-facing counter-arc framing the central dialogue lyrics
    val inwardCenterDeg = if (isLeftSide) 0f else 180f
    val innerFrameR = baseRadius * 0.95f * (0.98f + 0.04f * activity * vocalNorm)
    drawArc(
        color = baseColor.copy(alpha = 0.12f + 0.16f * activity),
        startAngle = inwardCenterDeg - 38f,
        sweepAngle = 76f,
        useCenter = false,
        topLeft = Offset(centerX - innerFrameR, centerY - innerFrameR),
        size = Size(innerFrameR * 2f, innerFrameR * 2f),
        style = strokes.round095,
    )
}

/**
 * 4. `群唱 Cappella` — Turn-Taking Left/Right Vocal-Band-Driven Out-of-Frame Duet Sonar Assemblies.
 * Tracks `activeAgentId` & `activeLineIndex` (`v1`/`v2`/`duet`/`v1000`/`v2000`/`chorus`) and reads
 * live `vocal255` FFT energy directly inside the 60/90 Hz [Canvas] [DrawScope] with zero recomposition.
 */
@Composable
internal fun CappellaOutOfFrameDuetSonarLayer(
    palette: CoverFluidPalette,
    activeLineIndex: Int,
    activeAgentId: String?,
    midZMod: Modifier,
    rightOutOfFrameAllowed: Boolean,
    telemetryFlow: StateFlow<PlaybackTelemetry>,
    isPlaying: Boolean = true,
    inkColor: Color = Color.White,
    modifier: Modifier = Modifier,
) {
    val normalizedAgent = activeAgentId?.trim()?.lowercase().orEmpty()
    val isChorusBoth =
        normalizedAgent == "v1000" ||
            normalizedAgent == "v2000" ||
            normalizedAgent.contains("chorus")
    val isRightLead = !isChorusBoth && (
        normalizedAgent == "v2" ||
            normalizedAgent == "duet" ||
            (normalizedAgent.isEmpty() && activeLineIndex >= 0 && activeLineIndex % 2 == 1)
        )
    val isLeftLead = isChorusBoth || (!isRightLead && activeLineIndex >= 0)

    val leftFocus by animateFloatAsState(
        targetValue = if (isLeftLead) 1f else 0.22f,
        animationSpec = tween(durationMillis = 320),
        label = "cappellaLeftFocus",
    )
    val rightFocus by animateFloatAsState(
        targetValue = if (isRightLead || isChorusBoth) 1f else 0.22f,
        animationSpec = tween(durationMillis = 320),
        label = "cappellaRightFocus",
    )
    val rightBleedDp by animateDpAsState(
        targetValue = if (rightOutOfFrameAllowed) 16.dp else 11.dp,
        animationSpec = tween(durationMillis = 240),
        label = "cappellaRightBleedDp",
    )

    // Continuous 60/90 Hz phase integrator + asymmetric attack/release vocal envelope (Principle 3)
    val phaseState = remember { mutableFloatStateOf(0f) }
    val smoothVocalState = remember { mutableFloatStateOf(0.08f) }
    val latestPlaying by rememberUpdatedState(isPlaying)
    LaunchedEffect(telemetryFlow) {
        var lastNanos = 0L
        var playMul = if (latestPlaying) 1f else 0f
        while (true) {
            withFrameNanos { nanos ->
                val playingNow = latestPlaying
                val targetVocal = if (playingNow) (telemetryFlow.value.audioFft.vocal255 / 255f).coerceIn(0f, 1f) else 0f
                val prevVocal = smoothVocalState.floatValue
                val k = if (targetVocal > prevVocal) 0.42f else 0.14f
                val envVocal = prevVocal + (targetVocal - prevVocal) * k
                smoothVocalState.floatValue = envVocal

                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    val targetMul = if (playingNow) 1f else 0f
                    playMul += (targetMul - playMul) * (1f - kotlin.math.exp(-dt / 0.26f))
                    var next = phaseState.floatValue + dt * (0.72f + envVocal * 1.10f) * playMul
                    if (next > 10_000f) next -= 10_000f
                    phaseState.floatValue = next
                }
                lastNanos = nanos
            }
        }
    }

    val strokes = rememberTier2Strokes()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val hostWidth = (maxWidth + 16.dp + rightBleedDp).coerceAtLeast(1.dp)
        val hostHeight = maxHeight.coerceAtLeast(1.dp)

        Box(
            modifier = Modifier
                .outOfFrameStageHost(
                    offsetX = (-16).dp,
                    offsetY = 0.dp,
                    width = hostWidth,
                    height = hostHeight,
                )
                .then(midZMod),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = phaseState.floatValue
                val liveVocal = (telemetryFlow.value.audioFft.vocal255 / 255f).coerceIn(0f, 1f)
                val vocalNorm = (smoothVocalState.floatValue * 0.72f + liveVocal * 0.28f).coerceIn(0f, 1f)

                val leftBleedPx = 16.dp.toPx()
                val rightBleedPx = rightBleedDp.toPx()
                val trimLeft = leftBleedPx
                val trimRight = (size.width - rightBleedPx).coerceAtLeast(trimLeft + 1f)
                val stageW = (trimRight - trimLeft).coerceAtLeast(1f)
                val stageH = size.height

                // ~0.33 * height radius anchored around x = 0.17 * width / 0.83 * width so outer ripples
                // step ~14.5dp outside the left/right stage borders while preserving ~1.5dp Canvas anti-clip margin
                val baseR = stageH * 0.33f
                val centerInsetX = min(stageW * 0.17f, baseR * 1.015f)
                val centerY = stageH * 0.50f

                val leftCenterX = trimLeft + centerInsetX
                val rightRetractShiftPx = 16.dp.toPx() - rightBleedPx
                val rightCenterX = trimRight - centerInsetX - rightRetractShiftPx

                val leftBase = if (palette.isDaylight) palette.inkSecondary else palette.primary
                val rightBase = if (palette.isDaylight) palette.inkAccent else palette.accent
                val leftHighlight = if (palette.isDaylight) {
                    lerp(leftBase, inkColor, 0.28f)
                } else {
                    lerp(palette.primary, Color(0xFFE8FBFF), 0.42f)
                }
                val rightHighlight = if (palette.isDaylight) {
                    lerp(rightBase, inkColor, 0.22f)
                } else {
                    lerp(palette.accent, Color(0xFFFFF8EE), 0.32f)
                }

                drawCappellaVocalSonarAssembly(
                    centerX = leftCenterX,
                    centerY = centerY,
                    baseRadius = baseR,
                    isLeftSide = true,
                    focus = leftFocus,
                    vocalNorm = vocalNorm,
                    phase = t,
                    baseColor = leftBase,
                    highlightColor = leftHighlight,
                    strokes = strokes,
                )

                drawCappellaVocalSonarAssembly(
                    centerX = rightCenterX,
                    centerY = centerY,
                    baseRadius = baseR,
                    isLeftSide = false,
                    focus = rightFocus,
                    vocalNorm = vocalNorm,
                    phase = t,
                    baseColor = rightBase,
                    highlightColor = rightHighlight,
                    strokes = strokes,
                )
            }
        }
    }
}
