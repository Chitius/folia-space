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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.foliaspatial.p7f3a9c12.model.HanabiColorPreset
import com.example.foliaspatial.p7f3a9c12.model.LyricAnimationIntensity
import com.example.foliaspatial.p7f3a9c12.model.MonetPortraitStyle
import com.example.foliaspatial.p7f3a9c12.model.PlaybackTelemetry
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

/**
 * Continuous phase integrator & asymmetric attack/release FFT envelope holder.
 * All state properties are [mutableFloatStateOf] and are ONLY read inside [DrawScope] or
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
private const val COS_20 = 0.9396926f
private const val SIN_20 = 0.34202015f
private const val COS_20_SQ = COS_20 * COS_20
private const val SIN_20_SQ = SIN_20 * SIN_20

@Stable
private class CladdaghStrokeCache(
    val farPrimary: Stroke,
    val harmonicInner: Stroke,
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
                farPrimary = Stroke(width = 1.0.dp.toPx(), cap = StrokeCap.Round),
                harmonicInner = Stroke(width = 0.85.dp.toPx(), cap = StrokeCap.Round),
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

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val hostW = maxWidth + 16.dp + rightProtrudeDp
        val hostH = (maxHeight * 0.86f).coerceAtMost(540.dp)
        val topOffset = (maxHeight - hostH) * 0.5f

        Box(
            modifier = Modifier
                .outOfFrameStageHost(
                    offsetX = (-16).dp,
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

                val t = driver.phase.floatValue
                val bass = driver.smoothBass.floatValue
                val vocal = driver.smoothVocal.floatValue

                // Analytic -20° rotated ellipse fitting so left & right tilted apices reach cleanly to
                // `halfW - margin` (~14..16dp outside the stage borders into XR air) while top & bottom
                // stay strictly within `halfH - margin` (>45dp inside stage top & bottom, zero clipping).
                val starSafePad = 8.5.dp.toPx()
                val targetYMax = (h * 0.5f - starSafePad).coerceAtLeast(48f)
                val targetXMax = (w * 0.5f - starSafePad)
                    .coerceAtMost(targetYMax / 0.395f)
                    .coerceAtLeast(64f)

                val denom = (COS_20_SQ - SIN_20_SQ).coerceAtLeast(0.1f)
                val maxAllowedRySq = ((targetYMax * targetYMax * COS_20_SQ - targetXMax * targetXMax * SIN_20_SQ) / denom)
                    .coerceAtLeast(24.dp.toPx() * 24.dp.toPx())
                val maxAllowedRy = sqrt(maxAllowedRySq)

                val baseRxApprox = w * 0.485f
                val ry = (h * 0.37f)
                    .coerceAtMost(baseRxApprox * 0.62f)
                    .coerceAtMost(maxAllowedRy)
                val rx = sqrt(((targetXMax * targetXMax - ry * ry * SIN_20_SQ) / COS_20_SQ).coerceAtLeast(64f))

                val ovalTopLeft = Offset(cx - rx, cy - ry)
                val ovalSize = Size(rx * 2f, ry * 2f)

                val rxInner = rx * 0.92f
                val ryInner = ry * 0.90f
                val innerTopLeft = Offset(cx - rxInner, cy - ryInner)
                val innerSize = Size(rxInner * 2f, ryInner * 2f)

                // Subtle counter-tilted secondary harmonic inner ring (-16.5°)
                val strokeBoost = if (palette.isDaylight) 1.35f else 1.0f
                rotate(degrees = CLADDAGH_TILT_DEG + 3.5f, pivot = center) {
                    drawArc(
                        color = inkColor.copy(alpha = (0.10f * strokeBoost).coerceAtMost(0.32f)),
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = innerTopLeft,
                        size = innerSize,
                        style = strokes.harmonicInner,
                    )
                    drawArc(
                        color = (if (palette.isDaylight) palette.inkSecondary else palette.primary).copy(alpha = 0.18f),
                        startAngle = 0f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = innerTopLeft,
                        size = innerSize,
                        style = strokes.harmonicInner,
                    )
                }

                // Primary -20° planetary orbit + central audio-reactive glow axis + orbiting satellites
                rotate(degrees = CLADDAGH_TILT_DEG, pivot = center) {
                    // 1. Far upper half-arc (180°..360°): receded atmospheric depth
                    drawArc(
                        color = inkColor.copy(alpha = (0.22f * strokeBoost).coerceAtMost(0.46f)),
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = ovalTopLeft,
                        size = ovalSize,
                        style = strokes.farPrimary,
                    )

                    // 2. Audio-reactive central polar luminous axis beam (`showAxisLine`, rotated +90° to polar/minor axis)
                    if (showAxisLine) {
                        val axisHalfLen = ((216f + bass * 92f) * 0.5f).dp.toPx().coerceAtMost(ry * 1.15f)
                        val coreThickPx = (1.6f + bass * 1.25f + vocal * 0.65f).coerceIn(1.6f, 3.4f).dp.toPx()
                        val glowThickPx = coreThickPx * 3.8f
                        val haloRadiusPx = (30f + bass * 22f + vocal * 14f).dp.toPx()

                        withTransform({
                            translate(left = cx, top = cy)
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
                            translate(left = cx, top = cy)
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
                            translate(left = cx, top = cy)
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

                    // 3. Near lower half-arc (0°..180°): luminous stereo foreground glow + crisp core
                    drawArc(
                        color = accentTone.copy(alpha = 0.22f + bass * 0.10f),
                        startAngle = 0f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = ovalTopLeft,
                        size = ovalSize,
                        style = strokes.nearOuterGlow,
                    )
                    drawArc(
                        color = accentTone.copy(alpha = 0.44f),
                        startAngle = 0f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = ovalTopLeft,
                        size = ovalSize,
                        style = strokes.nearMidGlow,
                    )
                    drawArc(
                        color = accentTone.copy(alpha = 0.76f),
                        startAngle = 0f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = ovalTopLeft,
                        size = ovalSize,
                        style = strokes.nearCore,
                    )
                    drawArc(
                        color = inkColor.copy(alpha = if (palette.isDaylight) 0.34f else 0.42f),
                        startAngle = 14f,
                        sweepAngle = 152f,
                        useCenter = false,
                        topLeft = ovalTopLeft,
                        size = ovalSize,
                        style = strokes.nearHighlight,
                    )

                    // 4. Two orbiting satellite star nodes + 18° trailing comet arcs
                    val baseTheta = t * 0.52f
                    for (satIdx in 0 until 2) {
                        val theta = if (satIdx == 0) baseTheta else baseTheta + PI.toFloat()
                        val cosT = cos(theta.toDouble()).toFloat()
                        val sinT = sin(theta.toDouble()).toFloat()
                        // sinT > 0 is on the near lower half-arc; sinT < 0 is on the far upper half-arc
                        val nearDepth = (0.5f + 0.5f * sinT).coerceIn(0f, 1f)
                        val brightness = 0.44f + 0.56f * nearDepth
                        val satColor = if (satIdx == 0) accentTone else lerp(inkColor, palette.primary, 0.35f)

                        val headDeg = Math.toDegrees(theta.toDouble()).toFloat()
                        // 3-step graduated 18° trailing comet arc
                        drawArc(
                            color = satColor.copy(alpha = 0.16f * brightness),
                            startAngle = headDeg - 18f,
                            sweepAngle = 18f,
                            useCenter = false,
                            topLeft = ovalTopLeft,
                            size = ovalSize,
                            style = strokes.cometTail,
                        )
                        drawArc(
                            color = satColor.copy(alpha = 0.36f * brightness),
                            startAngle = headDeg - 11f,
                            sweepAngle = 11f,
                            useCenter = false,
                            topLeft = ovalTopLeft,
                            size = ovalSize,
                            style = strokes.cometMid,
                        )
                        drawArc(
                            color = inkColor.copy(alpha = 0.68f * brightness),
                            startAngle = headDeg - 5f,
                            sweepAngle = 5f,
                            useCenter = false,
                            topLeft = ovalTopLeft,
                            size = ovalSize,
                            style = strokes.cometHead,
                        )

                        val sx = cx + rx * cosT
                        val sy = cy + ry * sinT
                        val starCenter = Offset(sx, sy)
                        val starScale = 0.80f + 0.34f * nearDepth + bass * 0.12f
                        val starR = (6.8f * starScale).dp.toPx()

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
                        drawFourPointStarPath(
                            reusablePath = starPath,
                            center = starCenter,
                            radius = starR,
                            color = lerp(satColor, inkColor, 0.48f).copy(alpha = (0.62f + 0.36f * nearDepth).coerceIn(0f, 1f)),
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawFourPointStarPath(
    reusablePath: Path,
    center: Offset,
    radius: Float,
    color: Color,
) {
    val inner = radius * 0.25f
    reusablePath.reset()
    reusablePath.moveTo(center.x, center.y - radius)
    reusablePath.lineTo(center.x + inner, center.y - inner)
    reusablePath.lineTo(center.x + radius, center.y)
    reusablePath.lineTo(center.x + inner, center.y + inner)
    reusablePath.lineTo(center.x, center.y + radius)
    reusablePath.lineTo(center.x - inner, center.y + inner)
    reusablePath.lineTo(center.x - radius, center.y)
    reusablePath.lineTo(center.x - inner, center.y - inner)
    reusablePath.close()
    drawPath(path = reusablePath, color = color)
}

// ============================================================================
// 2. Hanabi (`花火`) — Restrained Out-of-Frame Rim Micro-Sparks & Corner Hairlines
// ============================================================================

private const val HANABI_RIM_SPARK_COUNT = 24
private const val HANABI_RIM_EMBER_COUNT = 28

private data class HanabiRimSparkSpec(
    val edge: Int, // 0=top, 1=bottom, 2=left, 3=right
    val alongFrac: Float, // 0..1 along that edge
    val rimOffsetDp: Float, // negative = outside stage border (-14..0), positive = slight inside (0..12)
    val radiusDp: Float,
    val periodSec: Float,
    val phaseOffset: Float,
    val colorSlot: Int,
)

private data class HanabiRimEmberSpec(
    val edge: Int,
    val alongFrac: Float,
    val rimOffsetDp: Float,
    val sizeDp: Float,
    val driftSpeed: Float,
    val phaseOffset: Float,
    val colorSlot: Int,
)

private val VividCoralGold = Color(0xFFFFB347)
private val VividSakuraRose = Color(0xFFFF6B9D)
private val VividCyanIce = Color(0xFF64DFDF)
private val VividVioletStar = Color(0xFFC77DFF)
private val WarmHanabiIvory = Color(0xFFFFF3D6)

private fun hanabiHash01(idx: Int, salt: Int): Float {
    var n = idx * 374761393 + salt * 668265263 + 1442695041
    n = (n xor (n ushr 13)) * 1274126177
    n = n xor (n ushr 16)
    return ((n and 0x7FFFFFFF).toFloat() / 2147483647f).coerceIn(0f, 1f)
}

private val HanabiRimSparks: Array<HanabiRimSparkSpec> = Array(HANABI_RIM_SPARK_COUNT) { i ->
    val edge = i % 4
    val rAlong = hanabiHash01(i, 11)
    val rOff = hanabiHash01(i, 29)
    val rSize = hanabiHash01(i, 47)
    val rPeriod = hanabiHash01(i, 71)
    val rPhase = hanabiHash01(i, 97)
    HanabiRimSparkSpec(
        edge = edge,
        alongFrac = 0.08f + rAlong * 0.84f,
        // Straddle the stage border: -11dp outside to +10dp inside (~32dp rim envelope with rays)
        rimOffsetDp = -10.5f + rOff * 20.5f,
        radiusDp = 2.6f + rSize * 2.8f,
        periodSec = 3.6f + rPeriod * 3.0f,
        phaseOffset = rPhase * 6.28318f,
        colorSlot = i % 4,
    )
}

private val HanabiRimEmbers: Array<HanabiRimEmberSpec> = Array(HANABI_RIM_EMBER_COUNT) { i ->
    val edge = i % 4
    val rAlong = hanabiHash01(i + 100, 17)
    val rOff = hanabiHash01(i + 100, 37)
    val rSize = hanabiHash01(i + 100, 59)
    val rSpeed = hanabiHash01(i + 100, 83)
    val rPhase = hanabiHash01(i + 100, 107)
    HanabiRimEmberSpec(
        edge = edge,
        alongFrac = 0.05f + rAlong * 0.90f,
        rimOffsetDp = -12.0f + rOff * 24.0f,
        sizeDp = 0.95f + rSize * 1.15f,
        driftSpeed = 0.14f + rSpeed * 0.22f,
        phaseOffset = rPhase * 6.28318f,
        colorSlot = (i + 1) % 4,
    )
}

/**
 * Tier-1 Restrained Out-of-Frame XR Midground Layer for `花火 (Hanabi)`:
 * - Plane 2 Web `Hanabi` owns 100% of the authentic interior lyric blocks, collages, and 14 firework types.
 * - This layer renders ONLY restrained periphery micro-sparks, delicate star embers, and subtle
 *   corner festival hairlines inside the outer `~32.dp` rim straddling/protruding `~14.dp` outside the
 *   stage frame edges (respecting `rightOutOfFrameAllowed`) for delicate binocular depth without
 *   obscuring or competing with the inner scene.
 */
@Composable
internal fun HanabiOutOfFrameFireworksLayer(
    palette: CoverFluidPalette,
    colorPreset: HanabiColorPreset,
    midZMod: Modifier,
    rightOutOfFrameAllowed: Boolean,
    telemetryFlow: StateFlow<PlaybackTelemetry>,
    isPlaying: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val driver = rememberTier1FrameDriver(
        telemetryFlow = telemetryFlow,
        baseSpeed = 1.0f,
        audioSpeed = 0.18f,
        isPlaying = isPlaying,
        pausedSpeedMultiplier = 0f,
        keepRawTimeOnPause = false,
    )
    val rightBleedDp by animateDpAsState(
        targetValue = if (rightOutOfFrameAllowed) 16.dp else 12.dp,
        animationSpec = tween(durationMillis = 240),
        label = "hanabiRightBleed",
    )

    val rimPalette = remember(palette, colorPreset) {
        when (colorPreset) {
            HanabiColorPreset.THEME -> arrayOf(
                palette.accent,
                WarmHanabiIvory,
                palette.primary,
                palette.secondary,
            )
            HanabiColorPreset.VIVID -> arrayOf(
                VividCoralGold,
                VividSakuraRose,
                VividCyanIce,
                VividVioletStar,
            )
            HanabiColorPreset.MIXED -> arrayOf(
                lerp(palette.accent, VividCoralGold, 0.45f),
                WarmHanabiIvory,
                lerp(palette.primary, VividSakuraRose, 0.42f),
                lerp(palette.secondary, VividCyanIce, 0.40f),
            )
        }
    }

    val sparkPath = remember { Path() }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val hostW = (maxWidth + 16.dp + rightBleedDp).coerceAtLeast(1.dp)
        val hostH = (maxHeight + 32.dp).coerceAtLeast(1.dp)

        Box(
            modifier = Modifier
                .outOfFrameStageHost(
                    offsetX = (-16).dp,
                    offsetY = (-16).dp,
                    width = hostW,
                    height = hostH,
                )
                .then(midZMod),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (w <= 64f || h <= 64f) return@Canvas

                val leftBleedPx = 16.dp.toPx()
                val topBleedPx = 16.dp.toPx()
                val bottomBleedPx = 16.dp.toPx()
                val rightBleedPx = rightBleedDp.toPx()

                val stageLeft = leftBleedPx
                val stageTop = topBleedPx
                val stageRight = (w - rightBleedPx).coerceAtLeast(stageLeft + 120f)
                val stageBottom = (h - bottomBleedPx).coerceAtLeast(stageTop + 120f)
                val stageW = stageRight - stageLeft
                val stageH = stageBottom - stageTop

                val t = driver.phase.floatValue
                val rawT = driver.rawTime.floatValue
                val bass = driver.smoothBass.floatValue
                val treble = driver.smoothTreble.floatValue
                val vocal = driver.smoothVocal.floatValue
                val edgeSoftBandPx = 4.5.dp.toPx()

                // 1. Subtle Corner Festival Hairlines straddling ~10..12.dp outside the stage corners
                val cornerOutPx = 10.5.dp.toPx()
                val armHPx = 26.dp.toPx()
                val armVPx = 22.dp.toPx()
                val innerStepPx = 5.dp.toPx()
                val innerArmPx = 11.dp.toPx()
                val miterGapPx = 3.dp.toPx()
                val hairlineSW = 1.0.dp.toPx()
                val fineSW = 0.75.dp.toPx()
                val cornerBreath = (0.78f + 0.22f * sin(rawT * 1.15f) + bass * 0.14f).coerceIn(0.6f, 1.1f)
                val cornerCol = rimPalette[0].copy(alpha = (0.42f * cornerBreath).coerceIn(0f, 0.72f))
                val cornerIvory = WarmHanabiIvory.copy(alpha = (0.30f * cornerBreath).coerceIn(0f, 0.56f))

                // If right edge is retracted (!rightOutOfFrameAllowed), clamp right rail inside canvas cleanly
                val rightCornerOutPx = if (rightOutOfFrameAllowed) cornerOutPx else 8.5.dp.toPx()
                val rightFrameX = (stageRight + rightCornerOutPx).coerceAtMost(w - 2.dp.toPx())
                val leftFrameX = (stageLeft - cornerOutPx).coerceAtLeast(2.dp.toPx())
                val topFrameY = (stageTop - cornerOutPx).coerceAtLeast(2.dp.toPx())
                val bottomFrameY = (stageBottom + cornerOutPx).coerceAtMost(h - 2.dp.toPx())

                for (c in 0 until 4) {
                    val sx = if (c % 2 == 0) 1f else -1f
                    val sy = if (c < 2) 1f else -1f
                    val vx = if (sx > 0f) leftFrameX else rightFrameX
                    val vy = if (sy > 0f) topFrameY else bottomFrameY

                    // Outer festival bracket with delicate miter gap
                    drawLine(
                        color = cornerCol,
                        start = Offset(vx + sx * miterGapPx, vy),
                        end = Offset(vx + sx * (miterGapPx + armHPx), vy),
                        strokeWidth = hairlineSW,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = cornerCol,
                        start = Offset(vx, vy + sy * miterGapPx),
                        end = Offset(vx, vy + sy * (miterGapPx + armVPx)),
                        strokeWidth = hairlineSW,
                        cap = StrokeCap.Round,
                    )
                    // Subtle secondary inner tick
                    val ivx = vx + sx * innerStepPx
                    val ivy = vy + sy * innerStepPx
                    drawLine(
                        color = cornerIvory,
                        start = Offset(ivx, ivy),
                        end = Offset(ivx + sx * innerArmPx, ivy),
                        strokeWidth = fineSW,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = cornerIvory,
                        start = Offset(ivx, ivy),
                        end = Offset(ivx, ivy + sy * innerArmPx),
                        strokeWidth = fineSW,
                        cap = StrokeCap.Round,
                    )
                    // Delicate corner star ember accent
                    val starR = (3.4f + bass * 1.4f + 0.6f * sin(rawT * 2.2f + c * 1.57f)).dp.toPx()
                    drawFourPointStarPath(
                        reusablePath = sparkPath,
                        center = Offset(vx + sx * 1.2.dp.toPx(), vy + sy * 1.2.dp.toPx()),
                        radius = starR,
                        color = (if (c % 2 == 0) rimPalette[0] else WarmHanabiIvory)
                            .copy(alpha = (0.62f * cornerBreath).coerceIn(0f, 0.90f)),
                    )
                }

                // 2. Restrained Periphery Micro-Sparks along the outer ~32.dp rim
                val driftPx = 2.6.dp.toPx()
                val rightClampFactor = if (rightOutOfFrameAllowed) 1f else 0.25f
                val rightRimAnchorX = if (rightOutOfFrameAllowed) {
                    stageRight
                } else {
                    minOf(stageRight, w - 4.dp.toPx())
                }
                for (i in HanabiRimSparks.indices) {
                    val s = HanabiRimSparks[i]
                    val col = rimPalette[s.colorSlot]
                    val cycle = ((t / s.periodSec) + s.phaseOffset / (2f * PI.toFloat()))
                    val u = cycle - floor(cycle.toDouble()).toFloat()
                    // Calm breathing sparkle envelope: soft fade-in, crisp peak, graceful fade-out
                    val env = sin((u * PI).toDouble()).toFloat().pow(1.6f).coerceIn(0f, 1f)
                    val sparkAlpha = env * (0.28f + 0.44f * treble + 0.22f * vocal)
                    if (sparkAlpha < 0.025f) continue

                    val offsetPx = s.rimOffsetDp.dp.toPx()
                    val sway = sin((rawT * 0.7f + s.phaseOffset).toDouble()).toFloat() * driftPx
                    val sxPos: Float
                    val syPos: Float
                    when (s.edge) {
                        0 -> { // Top rim
                            sxPos = (stageLeft + stageW * s.alongFrac + sway).coerceAtMost(rightRimAnchorX - 4.dp.toPx())
                            syPos = stageTop + offsetPx
                        }
                        1 -> { // Bottom rim
                            sxPos = (stageLeft + stageW * s.alongFrac - sway).coerceAtMost(rightRimAnchorX - 4.dp.toPx())
                            syPos = stageBottom - offsetPx
                        }
                        2 -> { // Left rim
                            sxPos = stageLeft + offsetPx
                            syPos = stageTop + stageH * s.alongFrac + sway
                        }
                        else -> { // Right rim (retracted inward gracefully when drawer is open)
                            val clampedOff = if (offsetPx < 0f) offsetPx * rightClampFactor else offsetPx
                            sxPos = rightRimAnchorX - clampedOff
                            syPos = stageTop + stageH * s.alongFrac - sway
                        }
                    }

                    val edgeGuard = computeBoxEdgeAlpha(sxPos, syPos, w, h, edgeSoftBandPx)
                    val finalAlpha = (sparkAlpha * edgeGuard).coerceIn(0f, 0.86f)
                    if (finalAlpha < 0.02f) continue

                    val r = (s.radiusDp * (0.68f + 0.42f * env + bass * 0.16f)).dp.toPx()
                    val pt = Offset(sxPos, syPos)

                    // Tiny soft micro-halo + crisp 4-point star glint
                    drawCircle(
                        color = col.copy(alpha = finalAlpha * 0.26f),
                        radius = r * 1.45f,
                        center = pt,
                    )
                    drawFourPointStarPath(
                        reusablePath = sparkPath,
                        center = pt,
                        radius = r,
                        color = lerp(col, WarmHanabiIvory, 0.48f).copy(alpha = finalAlpha),
                    )
                }

                // 3. Delicate Drifting Star Embers confined strictly to the outer rim band
                for (i in HanabiRimEmbers.indices) {
                    val e = HanabiRimEmbers[i]
                    val col = rimPalette[e.colorSlot]
                    val twinkle = (0.35f + 0.65f * (0.5f + 0.5f * sin((rawT * (2.6f + e.driftSpeed * 4f) + e.phaseOffset).toDouble()).toFloat()))
                    val eAlphaBase = twinkle * (0.24f + 0.34f * bass + 0.18f * treble)
                    if (eAlphaBase < 0.03f) continue

                    val floatShift = ((rawT * e.driftSpeed * 6f + e.phaseOffset) % 10f) - 5f
                    val floatPx = floatShift.dp.toPx()
                    val offsetPx = e.rimOffsetDp.dp.toPx()
                    val ex: Float
                    val ey: Float
                    when (e.edge) {
                        0 -> {
                            ex = (stageLeft + stageW * e.alongFrac).coerceAtMost(rightRimAnchorX - 4.dp.toPx())
                            ey = stageTop + offsetPx - floatPx * 0.45f
                        }
                        1 -> {
                            ex = (stageLeft + stageW * e.alongFrac).coerceAtMost(rightRimAnchorX - 4.dp.toPx())
                            ey = stageBottom - offsetPx + floatPx * 0.45f
                        }
                        2 -> {
                            ex = stageLeft + offsetPx - floatPx * 0.45f
                            ey = stageTop + stageH * e.alongFrac + floatPx * 0.55f
                        }
                        else -> {
                            val clampedOff = if (offsetPx < 0f) offsetPx * rightClampFactor else offsetPx
                            ex = rightRimAnchorX - clampedOff - floatPx * 0.35f * rightClampFactor
                            ey = stageTop + stageH * e.alongFrac - floatPx * 0.55f
                        }
                    }

                    val edgeGuard = computeBoxEdgeAlpha(ex, ey, w, h, edgeSoftBandPx)
                    val finalAlpha = (eAlphaBase * edgeGuard).coerceIn(0f, 0.78f)
                    if (finalAlpha < 0.025f) continue

                    val dotR = (e.sizeDp * (0.85f + 0.25f * twinkle)).dp.toPx()
                    drawCircle(
                        color = col.copy(alpha = finalAlpha * 0.30f),
                        radius = dotR * 2.1f,
                        center = Offset(ex, ey),
                    )
                    drawCircle(
                        color = lerp(col, Color.White, 0.55f).copy(alpha = finalAlpha),
                        radius = dotR,
                        center = Offset(ex, ey),
                    )
                }
            }
        }
    }
}

private fun computeBoxEdgeAlpha(x: Float, y: Float, w: Float, h: Float, softBandPx: Float): Float {
    val dMin = minOf(minOf(x, w - x), minOf(y, h - y))
    if (dMin <= 0f) return 0f
    if (dMin >= softBandPx) return 1f
    return dMin / softBandPx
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
 * - Opposite lower-corner `220×28.dp` impressionist audio-reactive water-lily sine ripple ribbon.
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
    rightOutOfFrameAllowed: Boolean,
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

    val density = LocalDensity.current
    val primaryRippleStroke = remember(density) {
        with(density) { Stroke(width = 1.35.dp.toPx(), cap = StrokeCap.Round) }
    }
    val secondaryRippleStroke = remember(density) {
        with(density) { Stroke(width = 0.9.dp.toPx(), cap = StrokeCap.Round) }
    }
    val primaryWavePath = remember { Path() }
    val secondaryWavePath = remember { Path() }

    val rippleEndClearanceDp by animateDpAsState(
        targetValue = if (mirrorLayout && !rightOutOfFrameAllowed) 112.dp else 132.dp,
        animationSpec = tween(durationMillis = 240),
        label = "monetRippleClearance",
    )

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
        val baseRectH = (baseRectW / 0.74f).coerceAtMost(maxHeight - 36.dp)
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

        // 2. Opposite Lower-Corner Impressionist Water-Lily Audio Ripple Ribbon (220.dp × 28.dp)
        // Aligned along the exact same ~116dp visual gallery margin axis as the Monet lyric column.
        Canvas(
            modifier = Modifier
                .align(if (mirrorLayout) Alignment.BottomEnd else Alignment.BottomStart)
                .padding(
                    start = if (mirrorLayout) 0.dp else 132.dp,
                    end = if (mirrorLayout) rippleEndClearanceDp else 0.dp,
                    bottom = 28.dp,
                )
                .size(width = 220.dp, height = 28.dp)
                .then(midZMod),
        ) {
            val w = size.width
            val h = size.height
            val cy = h * 0.5f
            val t = driver.phase.floatValue
            val bass = driver.smoothBass.floatValue
            val mid = driver.smoothMid.floatValue
            val vocal = driver.smoothVocal.floatValue

            // Whisper water-horizon reference hairline
            drawLine(
                color = inkColor.copy(alpha = if (palette.isDaylight) 0.14f else 0.08f),
                start = Offset(8.dp.toPx(), cy),
                end = Offset(w - 8.dp.toPx(), cy),
                strokeWidth = 0.75.dp.toPx(),
                cap = StrokeCap.Round,
            )

            val ampPrimary = (2.8f + bass * 5.8f + vocal * 3.6f).coerceAtMost(11.5f).dp.toPx()
            val ampSecondary = (1.8f + mid * 4.4f + vocal * 2.6f).coerceAtMost(8.5f).dp.toPx()
            val steps = 44

            primaryWavePath.reset()
            secondaryWavePath.reset()

            for (i in 0..steps) {
                val frac = i.toFloat() / steps
                val x = frac * w
                // Smooth sine window tapers amplitude cleanly to 0 at both ribbon ends
                val window = sin((frac * PI).toDouble()).toFloat()

                val wave1 = sin((frac * PI * 3.4 - t * 2.35).toDouble()).toFloat() * 0.72f +
                    sin((frac * PI * 6.2 + t * 1.45).toDouble()).toFloat() * 0.28f
                val wave2 = sin((frac * PI * 2.6 - t * 1.75 + 1.15).toDouble()).toFloat() * 0.68f +
                    cos((frac * PI * 5.0 - t * 2.05).toDouble()).toFloat() * 0.32f

                val y1 = cy + wave1 * ampPrimary * window
                val y2 = cy + wave2 * ampSecondary * window

                if (i == 0) {
                    primaryWavePath.moveTo(x, y1)
                    secondaryWavePath.moveTo(x, y2)
                } else {
                    primaryWavePath.lineTo(x, y1)
                    secondaryWavePath.lineTo(x, y2)
                }
            }

            val rippleAccent = if (palette.isDaylight) palette.inkAccent else palette.accent
            val rippleSecondary = if (palette.isDaylight) palette.inkSecondary else palette.primary
            drawPath(
                path = secondaryWavePath,
                color = lerp(inkColor, rippleSecondary, 0.45f).copy(alpha = if (palette.isDaylight) 0.28f else 0.20f),
                style = secondaryRippleStroke,
            )
            drawPath(
                path = primaryWavePath,
                color = lerp(rippleAccent, inkColor, 0.22f).copy(alpha = if (palette.isDaylight) 0.44f else 0.32f),
                style = primaryRippleStroke,
            )

            // Three delicate floating water-glint motes along the ripple
            for (m in 0 until 3) {
                val mf = 0.26f + m * 0.24f
                val mx = mf * w
                val mWin = sin((mf * PI).toDouble()).toFloat()
                val mw = sin((mf * PI * 3.4 - t * 2.35).toDouble()).toFloat() * 0.72f +
                    sin((mf * PI * 6.2 + t * 1.45).toDouble()).toFloat() * 0.28f
                val my = cy + mw * ampPrimary * mWin
                drawCircle(
                    color = inkColor.copy(alpha = (if (palette.isDaylight) 0.38f else 0.26f) * mWin),
                    radius = 1.4.dp.toPx(),
                    center = Offset(mx, my),
                )
            }
        }
    }
}
