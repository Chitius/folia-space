package com.example.foliaspatial.p7f3a9c12.ui.spatial

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.foliaspatial.p7f3a9c12.model.LyricAnimationIntensity
import com.example.foliaspatial.p7f3a9c12.model.MonetPortraitStyle
import com.example.foliaspatial.p7f3a9c12.model.PlaybackTelemetry
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

/**
 * Continuous phase integrator & asymmetric attack/release FFT envelope holder.
 * All state properties are [mutableFloatStateOf] and are ONLY read inside Canvas DrawScope or
 * [Modifier.graphicsLayer], guaranteeing zero parent Compose recomposition at 60/90 Hz.
 */
@Stable
private class Tier1FrameDriver {
    val phase = mutableFloatStateOf(0f)
    val rawTime = mutableFloatStateOf(0f)
    val smoothBass = mutableFloatStateOf(0.07f)
    val smoothMid = mutableFloatStateOf(0.06f)
    val smoothVocal = mutableFloatStateOf(0.06f)
    val smoothTreble = mutableFloatStateOf(0.05f)
    val smoothPower = mutableFloatStateOf(0.07f)
}

@Composable
private fun rememberTier1FrameDriver(
    telemetryFlow: StateFlow<PlaybackTelemetry>,
    baseSpeed: Float = 1.0f,
    audioSpeed: Float = 0.28f,
    isPlaying: Boolean = true,
    pausedSpeedMultiplier: Float = 0f,
    keepRawTimeOnPause: Boolean = false,
): Tier1FrameDriver {
    val driver = remember { Tier1FrameDriver() }
    val latestPlaying by rememberUpdatedState(isPlaying)
    val latestPausedMul by rememberUpdatedState(pausedSpeedMultiplier)
    val latestKeepRaw by rememberUpdatedState(keepRawTimeOnPause)
    LaunchedEffect(telemetryFlow, baseSpeed, audioSpeed) {
        var lastNanos = 0L
        var playMul = if (latestPlaying) 1f else latestPausedMul
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    val playingNow = latestPlaying
                    val targetMul = if (playingNow) 1f else latestPausedMul
                    playMul += (targetMul - playMul) * (1f - kotlin.math.exp(-dt / 0.26f))
                    val fft = telemetryFlow.value.audioFft
                    val targetBass = if (playingNow) (fft.bass255 / 255f).coerceIn(0f, 1f) else 0f
                    val targetMid = if (playingNow) (fft.mid255 / 255f).coerceIn(0f, 1f) else 0f
                    val targetVocal = if (playingNow) (fft.vocal255 / 255f).coerceIn(0f, 1f) else 0f
                    val targetTreble = if (playingNow) (fft.treble255 / 255f).coerceIn(0f, 1f) else 0f
                    val targetPower = if (playingNow) (fft.audioPower255 / 255f).coerceIn(0f, 1f) else 0f

                    // Asymmetric fast-attack (0.42) / slow-release (0.14) normalized to 60 Hz dt
                    val frameScale = (dt * 60f).coerceIn(0.25f, 3.0f)
                    val attackK = (1f - (1f - 0.42f).pow(frameScale)).coerceIn(0.05f, 0.85f)
                    val releaseK = (1f - (1f - 0.14f).pow(frameScale)).coerceIn(0.02f, 0.45f)

                    val nextBass = smoothAsymmetric(driver.smoothBass.floatValue, targetBass, attackK, releaseK)
                    val nextMid = smoothAsymmetric(driver.smoothMid.floatValue, targetMid, attackK, releaseK)
                    val nextVocal = smoothAsymmetric(driver.smoothVocal.floatValue, targetVocal, attackK, releaseK)
                    val nextTreble = smoothAsymmetric(driver.smoothTreble.floatValue, targetTreble, attackK, releaseK)
                    val nextPower = smoothAsymmetric(driver.smoothPower.floatValue, targetPower, attackK, releaseK)

                    driver.smoothBass.floatValue = nextBass
                    driver.smoothMid.floatValue = nextMid
                    driver.smoothVocal.floatValue = nextVocal
                    driver.smoothTreble.floatValue = nextTreble
                    driver.smoothPower.floatValue = nextPower

                    val rawStep = if (latestKeepRaw) dt else dt * playMul
                    var nextRaw = driver.rawTime.floatValue + rawStep
                    if (nextRaw > 20_000f) nextRaw -= 20_000f
                    driver.rawTime.floatValue = nextRaw

                    var nextPhase = driver.phase.floatValue + dt * (baseSpeed * playMul + nextPower * audioSpeed * playMul)
                    if (nextPhase > 20_000f) nextPhase -= 20_000f
                    driver.phase.floatValue = nextPhase
                }
                lastNanos = nanos
            }
        }
    }
    return driver
}

private fun smoothAsymmetric(current: Float, target: Float, attack: Float, release: Float): Float {
    val k = if (target > current) attack else release
    return current + (target - current) * k
}

// ============================================================================
// 1. Claddagh (`回环`) — Tilted 20° Out-of-Frame Dual Planetary Orbit + Glow Axis
// ============================================================================

private const val CLADDAGH_TILT_DEG = -20f
private const val CLADDAGH_STEREO_RADIUS_SCALE = 1.24f
private const val CLADDAGH_COMPANION_RADIUS_SCALE = 0.84f
private const val CLADDAGH_PERSPECTIVE_K = 0.24f
private const val CLADDAGH_ELLIPSE_RX_RATIO = 0.72f
private const val CLADDAGH_ELLIPSE_RY_RATIO = 0.115f

/**
 * True pinhole-perspective projection of a 3D circular Saturn ring:
 *   `k = R / D = 0.24`,
 *   `x(θ) = a0 * sin(θ) / (1 - k * cos(θ))`,
 *   `y(θ) = b0 * cos(θ) / (1 - k * cos(θ)) - yc`.
 *
 * By projective conic identity, this curve is strictly an exact smooth convex ellipse
 * `((x / a)^2 + (y / b)^2 == 1)` with semi-axes `a = 0.72 * orbitR`, `b = 0.115 * orbitR` —
 * zero far-arc inward pinch or pointed side corners — while naturally giving orbiting
 * satellite stars realistic perspective speed (faster across the near arc, slower in back).
 */
internal fun sampleCladdaghOrbitPoint(
    angleRad: Float,
    cx: Float,
    cy: Float,
    orbitR: Float,
): Offset {
    val k = CLADDAGH_PERSPECTIVE_K
    val a = orbitR * CLADDAGH_ELLIPSE_RX_RATIO
    val b = orbitR * CLADDAGH_ELLIPSE_RY_RATIO
    val oneMinusK2 = 1f - k * k
    val a0 = a * kotlin.math.sqrt(oneMinusK2)
    val b0 = b * oneMinusK2
    val yc = b * k
    val cosA = cos(angleRad.toDouble()).toFloat()
    val sinA = sin(angleRad.toDouble()).toFloat()
    val denom = (1f - k * cosA).coerceAtLeast(0.25f)
    val x = (a0 * sinA) / denom
    val y = (b0 * cosA) / denom - yc
    return Offset(cx + x, cy + y)
}

@Stable
private class CladdaghStrokeCache(
    val nearOuterGlow: Stroke,
    val nearMidGlow: Stroke,
    val nearCore: Stroke,
    val nearHighlight: Stroke,
    val cometTail: Stroke,
    val cometMid: Stroke,
    val cometHead: Stroke,
)

/**
 * Tier-1 Out-of-Frame XR Midground Layer for `回环 (Claddagh)`:
 * - Tilted `-20°` primary & harmonic planetary ellipses whose left & right apices step `~14..18.dp`
 *   outside the stage border into open XR space (`~24..28.dp` with stereo `+midZMod` perspective)
 *   while retracting cleanly on the right whenever the right drawer is open (`!rightOutOfFrameAllowed`).
 * - 3D near/far depth shading (soft far upper half-arc, luminous crisp near lower half-arc).
 * - Audio-reactive central glow axis beam (`290..440.dp`) & 2 orbiting 4-point satellite stars with
 *   `18°` comet trails.
 */
@Composable
internal fun CladdaghOutOfFrameOrbitLayer(
    palette: CoverFluidPalette,
    midZMod: Modifier,
    rightOutOfFrameAllowed: Boolean,
    telemetryFlow: StateFlow<PlaybackTelemetry>,
    showAxisLine: Boolean = true,
    isPlaying: Boolean = true,
    isCompanionContainer: Boolean = false,
    inkColor: Color = Color.White,
    modifier: Modifier = Modifier,
) {
    val driver = rememberTier1FrameDriver(
        telemetryFlow = telemetryFlow,
        baseSpeed = 1.0f,
        audioSpeed = 0.24f,
        isPlaying = isPlaying,
        pausedSpeedMultiplier = 0f,
        keepRawTimeOnPause = false,
    )
    val rightProtrudeDp by animateDpAsState(
        targetValue = if (rightOutOfFrameAllowed) 16.dp else 12.dp,
        animationSpec = tween(durationMillis = 240),
        label = "claddaghRightProtrude",
    )

    val density = LocalDensity.current
    val strokes = remember(density) {
        with(density) {
            CladdaghStrokeCache(
                nearOuterGlow = Stroke(width = 4.6.dp.toPx(), cap = StrokeCap.Round),
                nearMidGlow = Stroke(width = 2.7.dp.toPx(), cap = StrokeCap.Round),
                nearCore = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round),
                nearHighlight = Stroke(width = 0.85.dp.toPx(), cap = StrokeCap.Round),
                cometTail = Stroke(width = 3.4.dp.toPx(), cap = StrokeCap.Round),
                cometMid = Stroke(width = 2.3.dp.toPx(), cap = StrokeCap.Round),
                cometHead = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
            )
        }
    }

    // Cached unit-space (-100..+100) brushes transformed via DrawScope matrix (zero per-frame Brush allocations)
    val accentTone = if (palette.isDaylight) palette.inkAccent else palette.accent
    val axisGlowBrush = remember(palette, inkColor) {
        Brush.horizontalGradient(
            0.00f to Color.Transparent,
            0.18f to palette.primary.copy(alpha = if (palette.isDaylight) 0.16f else 0.12f),
            0.50f to accentTone.copy(alpha = 0.34f),
            0.82f to palette.primary.copy(alpha = if (palette.isDaylight) 0.16f else 0.12f),
            1.00f to Color.Transparent,
            startX = -100f,
            endX = 100f,
        )
    }
    val axisCoreBrush = remember(palette, inkColor) {
        val hotCore = lerp(inkColor, accentTone, if (palette.isDaylight) 0.55f else 0.28f)
        Brush.horizontalGradient(
            0.00f to Color.Transparent,
            0.14f to accentTone.copy(alpha = 0.12f),
            0.34f to accentTone.copy(alpha = 0.46f),
            0.50f to hotCore.copy(alpha = 0.66f),
            0.66f to accentTone.copy(alpha = 0.46f),
            0.86f to accentTone.copy(alpha = 0.12f),
            1.00f to Color.Transparent,
            startX = -100f,
            endX = 100f,
        )
    }
    val centerHaloBrush = remember(palette, inkColor) {
        Brush.radialGradient(
            colors = listOf(
                inkColor.copy(alpha = if (palette.isDaylight) 0.14f else 0.22f),
                accentTone.copy(alpha = 0.16f),
                palette.primary.copy(alpha = 0.05f),
                Color.Transparent,
            ),
            center = Offset.Zero,
            radius = 100f,
        )
    }
    val starPath = remember { Path() }
    val orbitPath = remember { Path() }
    val cometPath = remember { Path() }
    var cachedOrbitW by remember { mutableFloatStateOf(-1f) }
    var cachedOrbitH by remember { mutableFloatStateOf(-1f) }
    var cachedOrbitR by remember { mutableFloatStateOf(-1f) }
    var cachedRingDrop by remember { mutableFloatStateOf(-1f) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val stageWidthDpVal = maxWidth.value
        val hostOffsetX = if (isCompanionContainer) 0.dp else (-16).dp
        val hostW = if (isCompanionContainer) maxWidth else maxWidth + 16.dp + rightProtrudeDp
        val hostH = if (isCompanionContainer) maxHeight else (maxHeight * 0.86f).coerceAtMost(540.dp)
        val topOffset = if (isCompanionContainer) 0.dp else (maxHeight - hostH) * 0.5f

        Box(
            modifier = Modifier
                .outOfFrameStageHost(
                    offsetX = hostOffsetX,
                    offsetY = topOffset,
                    width = hostW,
                    height = hostH,
                )
                .then(midZMod),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (w <= 32f || h <= 32f) return@Canvas

                val cx = w * 0.5f
                val cy = h * 0.5f
                val center = Offset(cx, cy)
                val effectiveTiltDeg = if (isCompanionContainer) 0f else CLADDAGH_TILT_DEG
                // Drop the glowing Saturn orbit + satellites along the polar normal (+Y in rotated space)
                // while Plane 2 lifts lyrics symmetrically along `-Y`, threading the ring cleanly through
                // the gap between Line 1 (original lyric) and Line 2 (translation), slightly above gap center.
                val ringAxialDropPx = if (isCompanionContainer) 17.dp.toPx() else 25.dp.toPx()
                val ringCy = cy + ringAxialDropPx

                val t = driver.phase.floatValue
                val bass = driver.smoothBass.floatValue
                val vocal = driver.smoothVocal.floatValue

                // Match Plane 2 `VisualizerCladdagh-tfL6NfEI.js`'s EXACT perspective-pinched orbital
                // locus 1:1 across all window sizes and drawer states:
                //   `x(θ) = sin(θ) * R * (0.35 + 0.65 * ((cos(θ) + 1) / 2)^1.2)`
                //   `y(θ) = cos(θ) * (0.09 * R)`
                val starSafePad = 10.dp.toPx()
                val targetYMax = (h * 0.5f - starSafePad - ringAxialDropPx).coerceAtLeast(48f)
                val targetXMax = (w * 0.5f - starSafePad).coerceAtLeast(64f)
                val maxOrbitRForBox = if (isCompanionContainer) {
                    minOf(targetXMax / (CLADDAGH_ELLIPSE_RX_RATIO + 0.02f), targetYMax / (CLADDAGH_ELLIPSE_RY_RATIO + 0.04f))
                        .coerceAtLeast(96.dp.toPx())
                } else {
                    minOf(targetXMax / 0.72f, targetYMax / 0.35f).coerceAtLeast(96.dp.toPx())
                }

                val effectiveRadiusScale = if (isCompanionContainer) {
                    CLADDAGH_COMPANION_RADIUS_SCALE
                } else {
                    CLADDAGH_STEREO_RADIUS_SCALE
                }
                val webRxDp = minOf(stageWidthDpVal * 0.44f, 560f) * effectiveRadiusScale
                val orbitR = (webRxDp * 1.03f).dp.toPx().coerceIn(96.dp.toPx(), maxOrbitRForBox)
                val ry = orbitR * CLADDAGH_ELLIPSE_RY_RATIO

                if (abs(cachedOrbitW - w) > 0.5f ||
                    abs(cachedOrbitH - h) > 0.5f ||
                    abs(cachedOrbitR - orbitR) > 0.5f ||
                    abs(cachedRingDrop - ringAxialDropPx) > 0.5f
                ) {
                    orbitPath.rewind()
                    val steps = 96
                    for (i in 0..steps) {
                        val a = (i.toFloat() / steps.toFloat()) * (2f * PI.toFloat())
                        val pt = sampleCladdaghOrbitPoint(a, cx, ringCy, orbitR)
                        if (i == 0) orbitPath.moveTo(pt.x, pt.y) else orbitPath.lineTo(pt.x, pt.y)
                    }
                    orbitPath.close()
                    cachedOrbitW = w
                    cachedOrbitH = h
                    cachedOrbitR = orbitR
                    cachedRingDrop = ringAxialDropPx
                }

                // Single cohesive -20° perspective planetary orbit (removed counter-tilted -16.5° faint grey
                // inner harmonic hairline so no stray grey oval outline ever floats around the lyrics!).
                val strokeBoost = if (palette.isDaylight) 1.35f else 1.0f
                val orbitFarColor = lerp(accentTone, inkColor, 0.32f)
                    .copy(alpha = (0.28f * strokeBoost).coerceAtMost(0.48f))
                val orbitMidColor = lerp(inkColor, accentTone, 0.56f)
                    .copy(alpha = (0.50f * strokeBoost).coerceAtMost(0.70f))
                val orbitNearColor = accentTone.copy(alpha = 0.82f)
                val orbitCoreGrad = Brush.verticalGradient(
                    0.00f to orbitFarColor,
                    0.35f to lerp(orbitFarColor, orbitMidColor, 0.55f),
                    0.50f to orbitMidColor,
                    0.72f to lerp(orbitMidColor, orbitNearColor, 0.72f),
                    1.00f to orbitNearColor,
                    startY = ringCy - ry,
                    endY = ringCy + ry,
                )
                val orbitOuterGlowGrad = Brush.verticalGradient(
                    0.00f to Color.Transparent,
                    0.26f to Color.Transparent,
                    0.50f to accentTone.copy(alpha = (0.08f + bass * 0.04f)),
                    0.78f to accentTone.copy(alpha = (0.18f + bass * 0.08f)),
                    1.00f to accentTone.copy(alpha = (0.24f + bass * 0.10f)),
                    startY = ringCy - ry,
                    endY = ringCy + ry,
                )
                val orbitMidGlowGrad = Brush.verticalGradient(
                    0.00f to Color.Transparent,
                    0.22f to Color.Transparent,
                    0.50f to accentTone.copy(alpha = 0.16f),
                    0.78f to accentTone.copy(alpha = 0.36f),
                    1.00f to accentTone.copy(alpha = 0.44f),
                    startY = ringCy - ry,
                    endY = ringCy + ry,
                )
                val orbitHighlightGrad = Brush.verticalGradient(
                    0.00f to Color.Transparent,
                    0.46f to Color.Transparent,
                    0.76f to inkColor.copy(alpha = if (palette.isDaylight) 0.18f else 0.24f),
                    1.00f to inkColor.copy(alpha = if (palette.isDaylight) 0.34f else 0.42f),
                    startY = ringCy - ry,
                    endY = ringCy + ry,
                )

                rotate(degrees = effectiveTiltDeg, pivot = center) {
                    // 1. Audio-reactive central polar luminous axis beam (`showAxisLine`, rotated +90° to polar/minor axis)
                    if (showAxisLine) {
                        val axisHalfLen = ((216f + bass * 92f) * 0.5f).dp.toPx().coerceAtMost(ry * 1.15f)
                        val coreThickPx = (1.6f + bass * 1.25f + vocal * 0.65f).coerceIn(1.6f, 3.4f).dp.toPx()
                        val glowThickPx = coreThickPx * 3.8f
                        val haloRadiusPx = (30f + bass * 22f + vocal * 14f).dp.toPx()

                        withTransform({
                            translate(left = cx, top = ringCy)
                            rotate(degrees = 90f, pivot = Offset.Zero)
                            val s = haloRadiusPx / 100f
                            scale(scaleX = s, scaleY = s * 0.58f, pivot = Offset.Zero)
                        }) {
                            drawCircle(
                                brush = centerHaloBrush,
                                radius = 100f,
                                center = Offset.Zero,
                            )
                        }

                        withTransform({
                            translate(left = cx, top = ringCy)
                            rotate(degrees = 90f, pivot = Offset.Zero)
                            scale(scaleX = axisHalfLen / 100f, scaleY = glowThickPx / 20f, pivot = Offset.Zero)
                        }) {
                            drawRoundRect(
                                brush = axisGlowBrush,
                                topLeft = Offset(-100f, -10f),
                                size = Size(200f, 20f),
                                cornerRadius = CornerRadius(10f, 10f),
                            )
                        }

                        withTransform({
                            translate(left = cx, top = ringCy)
                            rotate(degrees = 90f, pivot = Offset.Zero)
                            scale(scaleX = axisHalfLen / 100f, scaleY = coreThickPx / 20f, pivot = Offset.Zero)
                        }) {
                            drawRoundRect(
                                brush = axisCoreBrush,
                                topLeft = Offset(-100f, -10f),
                                size = Size(200f, 20f),
                                cornerRadius = CornerRadius(10f, 10f),
                            )
                        }
                    }

                    // 2. Seamless full-360° perspective-pinched planetary orbit with continuous far-to-near depth shading
                    drawPath(
                        path = orbitPath,
                        brush = orbitOuterGlowGrad,
                        style = strokes.nearOuterGlow,
                    )
                    drawPath(
                        path = orbitPath,
                        brush = orbitMidGlowGrad,
                        style = strokes.nearMidGlow,
                    )
                    drawPath(
                        path = orbitPath,
                        brush = orbitCoreGrad,
                        style = strokes.nearCore,
                    )
                    drawPath(
                        path = orbitPath,
                        brush = orbitHighlightGrad,
                        style = strokes.nearHighlight,
                    )

                    // 4. Two orbiting satellite star nodes + 18° trailing comet arcs along the exact pinched track
                    val baseTheta = -t * 0.52f
                    val trailRadTail = Math.toRadians(18.0).toFloat()
                    val trailRadMid = Math.toRadians(11.0).toFloat()
                    val trailRadHead = Math.toRadians(5.0).toFloat()
                    for (satIdx in 0 until 2) {
                        val theta = if (satIdx == 0) baseTheta else baseTheta + PI.toFloat()
                        val cosT = cos(theta.toDouble()).toFloat()
                        // cosT > 0 is on the near lower half-arc; cosT < 0 is on the far upper half-arc
                        val nearDepth = ((cosT + 1f) * 0.5f).coerceIn(0f, 1f)
                        val brightness = 0.44f + 0.56f * nearDepth
                        val satColor = if (satIdx == 0) accentTone else lerp(inkColor, palette.primary, 0.35f)

                        fun drawPinchedCometArc(spanRad: Float, color: Color, style: Stroke) {
                            cometPath.rewind()
                            val segs = 10
                            for (k in 0..segs) {
                                val a = theta + spanRad * (1f - k.toFloat() / segs.toFloat())
                                val pt = sampleCladdaghOrbitPoint(a, cx, ringCy, orbitR)
                                if (k == 0) cometPath.moveTo(pt.x, pt.y) else cometPath.lineTo(pt.x, pt.y)
                            }
                            drawPath(path = cometPath, color = color, style = style)
                        }

                        drawPinchedCometArc(trailRadTail, satColor.copy(alpha = 0.16f * brightness), strokes.cometTail)
                        drawPinchedCometArc(trailRadMid, satColor.copy(alpha = 0.36f * brightness), strokes.cometMid)
                        drawPinchedCometArc(trailRadHead, inkColor.copy(alpha = 0.68f * brightness), strokes.cometHead)

                        val starCenter = sampleCladdaghOrbitPoint(theta, cx, ringCy, orbitR)
                        val starScale = 0.72f + 0.40f * nearDepth + bass * 0.12f
                        val starR = (6.4f * starScale).dp.toPx()

                        // Soft radial star bloom + crisp 4-point star core
                        drawCircle(
                            color = satColor.copy(alpha = 0.22f * brightness),
                            radius = starR * 1.65f,
                            center = starCenter,
                        )
                        drawCircle(
                            color = satColor.copy(alpha = 0.42f * brightness),
                            radius = starR * 0.78f,
                            center = starCenter,
                        )
                        drawFourPointSparkle(
                            cx = starCenter.x,
                            cy = starCenter.y,
                            radius = starR,
                            color = lerp(satColor, inkColor, 0.48f).copy(alpha = (0.62f + 0.36f * nearDepth).coerceIn(0f, 1f)),
                            innerRatio = 0.25f,
                            reusablePath = starPath,
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 3. Monet (`莫奈`) — Out-of-Frame Passe-Partout Gallery Frame & Lily Ripple
// ============================================================================

private val MonetOuterFrameShape = RoundedCornerShape(34.dp)
private val MonetInnerCoverShape = RoundedCornerShape(29.dp)
private val MonetSquareFrameShape = RoundedCornerShape(32.dp)
private val MonetHaloPadding = 22.dp

/**
 * Tier-1 XR Midground Layer for `莫奈 (Monet)`:
 * - Museum whisper-translucent gallery frame matching Desktop `VisualizerMonet` 1:1 in dimensions,
 *   corner radii, border alpha, vertical centering (`y = 0.dp`), and right-to-left slide-in entrance.
 * - Soft radial cover-tinted gallery backlight aura + gentle `±2.0.dp` RenderNode breathing suspension.
 */
@Composable
internal fun MonetOutOfFrameGalleryLayer(
    palette: CoverFluidPalette,
    coverUrl: String?,
    coverDesc: String?,
    accentHex: Long,
    portraitStyle: MonetPortraitStyle,
    mirrorLayout: Boolean,
    midZMod: Modifier,
    @Suppress("UNUSED_PARAMETER") rightOutOfFrameAllowed: Boolean,
    viewportWindowWidthDp: Dp = Dp.Unspecified,
    telemetryFlow: StateFlow<PlaybackTelemetry>,
    showPortrait: Boolean = true,
    inkColor: Color = Color.White,
    isPlaying: Boolean = true,
    animationIntensity: LyricAnimationIntensity = LyricAnimationIntensity.NORMAL,
    modifier: Modifier = Modifier,
) {
    val driver = rememberTier1FrameDriver(
        telemetryFlow = telemetryFlow,
        baseSpeed = 1.0f,
        audioSpeed = 0.25f,
        isPlaying = isPlaying,
        pausedSpeedMultiplier = 0.15f,
        keepRawTimeOnPause = true,
    )

    val entranceProgress = remember { Animatable(0f) }
    LaunchedEffect(mirrorLayout) {
        entranceProgress.snapTo(0f)
        delay(180L)
        entranceProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 1350,
                easing = CubicBezierEasing(0.25f, 1f, 0.5f, 1f),
            ),
        )
    }

    val outerBorderColor = remember(portraitStyle, inkColor, palette.isDaylight) {
        val alpha = if (portraitStyle == MonetPortraitStyle.GALLERY_RECT) {
            if (palette.isDaylight) 0.16f else 0.10f
        } else {
            if (palette.isDaylight) 0.11f else 0.07f
        }
        inkColor.copy(alpha = alpha)
    }
    val rectOuterFill = remember(palette, portraitStyle) {
        if (portraitStyle == MonetPortraitStyle.GALLERY_RECT) {
            palette.deepBase.copy(alpha = 0.15f)
        } else {
            Color.Transparent
        }
    }
    val rectTopWhisperBrush = remember(portraitStyle, inkColor) {
        if (portraitStyle == MonetPortraitStyle.GALLERY_RECT) {
            Brush.linearGradient(
                colors = listOf(
                    inkColor.copy(alpha = 0.03f),
                    Color.Transparent,
                ),
            )
        } else {
            null
        }
    }
    val galleryAuraBrush = remember(palette) {
        Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to palette.accent.copy(alpha = 0.10f),
                0.56f to palette.primary.copy(alpha = 0.04f),
                1.00f to Color.Transparent,
            ),
            center = Offset.Zero,
            radius = 100f,
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val vwWidth = if (viewportWindowWidthDp != Dp.Unspecified && viewportWindowWidthDp > 0.dp) {
            maxOf(maxWidth, viewportWindowWidthDp)
        } else {
            maxWidth
        }
        val colW = (vwWidth * 0.28f).coerceIn(220.dp, 430.dp)
        val rightPad = when {
            vwWidth >= 1280.dp -> 48.dp
            vwWidth >= 1024.dp -> 40.dp
            else -> 32.dp
        }
        val maxPortraitW = (vwWidth * 0.26f).coerceIn(210.dp, 380.dp)
        val safeMaxStagePortraitW = (maxWidth * 0.42f).coerceAtLeast(210.dp)
        val baseRectW = (colW - rightPad - 12.dp).coerceIn(210.dp, minOf(maxPortraitW, safeMaxStagePortraitW))
        val baseRectH = (baseRectW / 0.74f).coerceAtMost((maxHeight - 36.dp).coerceAtLeast(210.dp))
        val sqSide = baseRectH.coerceAtMost(vwWidth * 0.34f).coerceAtMost((maxWidth * 0.46f).coerceAtLeast(210.dp))
        val targetFrameW = when (portraitStyle) {
            MonetPortraitStyle.GALLERY_RECT -> baseRectW
            MonetPortraitStyle.SQUARE -> sqSide
        }
        val targetFrameH = when (portraitStyle) {
            MonetPortraitStyle.GALLERY_RECT -> baseRectH
            MonetPortraitStyle.SQUARE -> sqSide
        }
        val targetMatPad = when (portraitStyle) {
            MonetPortraitStyle.GALLERY_RECT -> 6.dp
            MonetPortraitStyle.SQUARE -> 0.dp
        }
        val outerShape = if (portraitStyle == MonetPortraitStyle.GALLERY_RECT) {
            MonetOuterFrameShape
        } else {
            MonetSquareFrameShape
        }
        val innerShape = if (portraitStyle == MonetPortraitStyle.GALLERY_RECT) {
            MonetInnerCoverShape
        } else {
            MonetSquareFrameShape
        }
        val innerCornerRadius = if (portraitStyle == MonetPortraitStyle.GALLERY_RECT) 29.dp else 32.dp

        val frameW by animateDpAsState(targetFrameW, tween(durationMillis = 280), label = "monetFrameW")
        val frameH by animateDpAsState(targetFrameH, tween(durationMillis = 280), label = "monetFrameH")
        val matPad by animateDpAsState(targetMatPad, tween(durationMillis = 280), label = "monetMatPad")

        val targetFrameOffsetDp = if (mirrorLayout) rightPad else -rightPad
        val xOffsetDp by animateDpAsState(
            targetValue = targetFrameOffsetDp,
            animationSpec = tween(durationMillis = 260),
            label = "monetFrameInset",
        )
        // Compensate for the symmetric 22.dp ambient aura padding around the centered frame
        val hostXOffsetDp = if (mirrorLayout) {
            xOffsetDp - MonetHaloPadding
        } else {
            xOffsetDp + MonetHaloPadding
        }

        val hostW = frameW + MonetHaloPadding * 2
        val hostH = frameH + MonetHaloPadding * 2

        // 1. Inner Gallery Column Whisper-Translucent Artwork + Soft Backlight Aura (vertically centered)
        if (showPortrait) {
            Box(
                modifier = Modifier
                    .align(if (mirrorLayout) Alignment.CenterStart else Alignment.CenterEnd)
                    .offset(x = hostXOffsetDp, y = 0.dp)
                    .size(width = hostW, height = hostH)
                    .then(midZMod)
                    .graphicsLayer {
                        val p = entranceProgress.value
                        val dir = if (mirrorLayout) -1f else 1f
                        val amp = when (animationIntensity) {
                            LyricAnimationIntensity.CALM -> 0.50f
                            LyricAnimationIntensity.NORMAL -> 0.80f
                            LyricAnimationIntensity.CHAOTIC -> 1.00f
                        }
                        // Exact upstream 9.0s diagonal sinusoidal drift (top-left -9/-18dp paired with +1.2° tilt)
                        val floatSin = -sin((driver.rawTime.floatValue * (2.0 * Math.PI / 9.0)).toDouble()).toFloat()
                        alpha = p
                        translationX = (1f - p) * 50.dp.toPx() * dir + floatSin * (9f * amp).dp.toPx() * p
                        translationY = floatSin * (18f * amp).dp.toPx() * p
                        val sc = 0.95f + 0.05f * p
                        scaleX = sc
                        scaleY = sc
                        rotationZ = (1f - p) * 1.0f * dir - floatSin * (1.2f * amp) * p
                    }
                    .drawBehind {
                        val radius = size.maxDimension * 0.52f
                        withTransform({
                            translate(left = size.width * 0.5f, top = size.height * 0.5f)
                            val s = radius / 100f
                            scale(scaleX = s, scaleY = s, pivot = Offset.Zero)
                        }) {
                            drawCircle(
                                brush = galleryAuraBrush,
                                radius = 100f,
                                center = Offset.Zero,
                            )
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                val sheenMod = if (rectTopWhisperBrush != null) {
                    Modifier.background(rectTopWhisperBrush)
                } else {
                    Modifier
                }
                Box(
                    modifier = Modifier
                        .size(width = frameW, height = frameH)
                        .clip(outerShape)
                        .background(rectOuterFill)
                        .then(sheenMod)
                        .border(width = 1.dp, color = outerBorderColor, shape = outerShape),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(matPad)
                            .clip(innerShape),
                    ) {
                        SpatialCoverImage(
                            url = coverUrl,
                            accentColorHex = accentHex,
                            contentDescription = coverDesc,
                            cornerRadius = innerCornerRadius,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}
