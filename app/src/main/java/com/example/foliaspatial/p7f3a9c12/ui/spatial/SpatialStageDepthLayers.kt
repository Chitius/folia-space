package com.example.foliaspatial.p7f3a9c12.ui.spatial

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.foliaspatial.p7f3a9c12.model.FoliaStageSceneMode
import com.example.foliaspatial.p7f3a9c12.model.FoliaVisualizerMode
import com.example.foliaspatial.p7f3a9c12.model.LyricAnimationIntensity
import com.example.foliaspatial.p7f3a9c12.model.MonetPortraitStyle
import com.example.foliaspatial.p7f3a9c12.model.PlaybackTelemetry
import com.example.foliaspatial.p7f3a9c12.player.SpatialPlayerRepository
import com.pico.spatial.ui.foundation.layout.zOffset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

private val LumiereCinemaBokehMotes: List<BokehMoteSpec> = List(16) { i ->
    val r1 = fluidHash21(i + 7, 811)
    val r2 = fluidHash21(i + 29, 859)
    val r3 = fluidHash21(i + 43, 907)
    val r4 = fluidHash21(i + 59, 953)
    BokehMoteSpec(
        xFrac = 0.04f + r1 * 0.92f,
        yFrac = 0.06f + r2 * 0.88f,
        radiusDp = 16f + r3 * 34f,
        speed = 0.18f + r4 * 0.24f,
        phaseOffset = i * 1.13f,
        alpha = 0.07f + r3 * 0.10f,
    )
}

/**
 * Complete 360-degree horological astrolabe porting Desktop `VisualizerPendolo`'s procedural
 * vector clockwork (`Ce` + `z` + `B` + `be` + `xe` + `Se`):
 * - 36-tooth trapezoidal main escapement wheel + 6-spoke lightening-hole web + 48-ray guilloché sunburst + 12 perimeter rivets
 * - 60-tick outer degree ring & concentric astrolabe hair-rings
 * - 12-tooth counter-rotating center pinion + 3 orbiting 14-tooth planetary gears
 * - Upper 20-tooth balance wheel with 3.5-turn breathing Archimedean hairspring
 * - Lower meshing gear train: 24-tooth 5-spoke transmission wheel + 15-tooth second wheel + 10-tooth idler pinion
 * - Ruby/gold jewel bearings + active-lyric focal pointer arrow
 */
private fun DrawScope.drawHorologicalGear(
    cx: Float,
    cy: Float,
    outerR: Float,
    teeth: Int,
    toothDepth: Float,
    angleRad: Float,
    strokeColor: Color,
    strokeWidth: Float,
    fillColor: Color? = null,
    reusablePath: Path,
) {
    if (teeth < 4 || outerR <= toothDepth) return
    val innerR = outerR - toothDepth
    val step = (2.0 * PI / teeth).toFloat()
    reusablePath.reset()
    for (i in 0 until teeth) {
        val base = angleRad + i * step
        val a0 = base - step * 0.22f
        val a1 = base - step * 0.12f
        val a2 = base + step * 0.12f
        val a3 = base + step * 0.22f
        val x0 = cx + innerR * cos(a0.toDouble()).toFloat()
        val y0 = cy + innerR * sin(a0.toDouble()).toFloat()
        val x1 = cx + outerR * cos(a1.toDouble()).toFloat()
        val y1 = cy + outerR * sin(a1.toDouble()).toFloat()
        val x2 = cx + outerR * cos(a2.toDouble()).toFloat()
        val y2 = cy + outerR * sin(a2.toDouble()).toFloat()
        val x3 = cx + innerR * cos(a3.toDouble()).toFloat()
        val y3 = cy + innerR * sin(a3.toDouble()).toFloat()
        if (i == 0) reusablePath.moveTo(x0, y0) else reusablePath.lineTo(x0, y0)
        reusablePath.lineTo(x1, y1)
        reusablePath.lineTo(x2, y2)
        reusablePath.lineTo(x3, y3)
    }
    reusablePath.close()
    if (fillColor != null) {
        drawPath(path = reusablePath, color = fillColor)
    }
    drawPath(path = reusablePath, color = strokeColor, style = Stroke(width = strokeWidth))
}

private fun DrawScope.drawSpokedWheelWeb(
    cx: Float,
    cy: Float,
    hubR: Float,
    rimR: Float,
    spokes: Int,
    angleRad: Float,
    strokeColor: Color,
    strokeWidth: Float,
) {
    val c = Offset(cx, cy)
    drawCircle(color = strokeColor, radius = hubR, center = c, style = Stroke(width = strokeWidth))
    drawCircle(color = strokeColor, radius = rimR, center = c, style = Stroke(width = strokeWidth))
    val step = (2.0 * PI / spokes).toFloat()
    val midR = (hubR + rimR) * 0.5f
    val holeR = (rimR - hubR) * 0.21f
    for (i in 0 until spokes) {
        val a = angleRad + i * step
        val ca = cos(a.toDouble()).toFloat()
        val sa = sin(a.toDouble()).toFloat()
        drawLine(
            color = strokeColor,
            start = Offset(cx + hubR * ca, cy + hubR * sa),
            end = Offset(cx + rimR * ca, cy + rimR * sa),
            strokeWidth = strokeWidth,
        )
        val ha = a + step * 0.5f
        val hca = cos(ha.toDouble()).toFloat()
        val hsa = sin(ha.toDouble()).toFloat()
        drawCircle(
            color = strokeColor.copy(alpha = strokeColor.alpha * 0.72f),
            radius = holeR,
            center = Offset(cx + midR * hca, cy + midR * hsa),
            style = Stroke(width = strokeWidth * 0.85f),
        )
    }
}

private fun DrawScope.drawJewelBearing(
    cx: Float,
    cy: Float,
    outerR: Float,
    innerR: Float,
    strokeColor: Color,
    fillColor: Color,
    strokeW: Float,
) {
    val c = Offset(cx, cy)
    drawCircle(color = fillColor, radius = outerR, center = c)
    drawCircle(color = strokeColor, radius = outerR, center = c, style = Stroke(width = strokeW))
    drawCircle(color = strokeColor.copy(alpha = 0.88f), radius = innerR, center = c, style = Stroke(width = strokeW * 0.75f))
}

@Composable
private fun PendoloFullAstrolabeCanvas(
    palette: CoverFluidPalette,
    phaseState: State<Float>,
    baseRadiusPx: Float,
    hubCenterX: Float,
    hubCenterY: Float,
    mirrorLayout: Boolean = false,
    inkColor: Color = Color.White,
    modifier: Modifier = Modifier,
) {
    val gearPath = remember { Path() }
    val spiralPath = remember { Path() }
    Canvas(modifier = modifier) {
        val r = baseRadiusPx.coerceAtLeast(48f)
        val cx = hubCenterX
        val cy = hubCenterY
        val center = Offset(cx, cy)
        val dir = if (mirrorLayout) -1f else 1f
        val t = phaseState.value
        val escAngle = t * 0.22f * dir

        val primaryCol = inkColor
        val accentCol = if (palette.isDaylight) palette.inkAccent else palette.accent
        val strokeBoost = if (palette.isDaylight) 1.24f else 1.0f
        val primaryAlpha15 = primaryCol.copy(alpha = (0.16f * strokeBoost).coerceAtMost(0.45f))
        val gearPrimaryAlpha = primaryCol.copy(alpha = (0.38f * strokeBoost).coerceAtMost(0.72f))
        val gearPrimarySubtle = primaryCol.copy(alpha = (0.26f * strokeBoost).coerceAtMost(0.56f))
        val gearAccentAlpha = accentCol.copy(alpha = 0.64f)
        val gearAccentStrong = accentCol.copy(alpha = 0.82f)
        val planetAlpha = primaryCol.copy(alpha = 0.28f)
        val jewelFill = accentCol.copy(alpha = 0.32f)
        val jewelStroke = accentCol.copy(alpha = 0.78f)

        // 1. Concentric astrolabe reference hair-rings (100% full 360°)
        val hairW = 0.9.dp.toPx()
        for (factor in floatArrayOf(0.30f, 0.60f, 0.85f, 1.12f)) {
            drawCircle(
                color = primaryAlpha15,
                radius = r * factor,
                center = center,
                style = Stroke(width = hairW),
            )
        }

        // 2. 60-tick outer degree ring (protrudes cleanly ~18..24dp past the stage left frame into XR space!)
        val tickBaseR = r * 1.12f
        val majorLen = 8.5.dp.toPx()
        val minorLen = 4.2.dp.toPx()
        for (i in 0 until 60) {
            val a = i * (2.0 * PI / 60.0) + escAngle * 0.20
            val ca = cos(a).toFloat()
            val sa = sin(a).toFloat()
            val major = i % 5 == 0
            val len = if (major) majorLen else minorLen
            drawLine(
                color = if (major) accentCol.copy(alpha = 0.54f) else primaryCol.copy(alpha = 0.22f),
                start = Offset(cx + tickBaseR * ca, cy + tickBaseR * sa),
                end = Offset(cx + (tickBaseR + len) * ca, cy + (tickBaseR + len) * sa),
                strokeWidth = if (major) 1.4.dp.toPx() else 0.9.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        // 3. Main 36-tooth trapezoidal escapement wheel + 6-spoke web + bevel rings + 48-ray guilloché + 12 rivets
        drawHorologicalGear(
            cx = cx,
            cy = cy,
            outerR = r + 7.5.dp.toPx(),
            teeth = 36,
            toothDepth = 8.5.dp.toPx(),
            angleRad = escAngle,
            strokeColor = gearAccentAlpha,
            strokeWidth = 1.9.dp.toPx(),
            fillColor = accentCol.copy(alpha = 0.07f),
            reusablePath = gearPath,
        )
        drawSpokedWheelWeb(
            cx = cx,
            cy = cy,
            hubR = r * 0.20f,
            rimR = r * 0.85f,
            spokes = 6,
            angleRad = escAngle,
            strokeColor = gearPrimaryAlpha,
            strokeWidth = 1.45.dp.toPx(),
        )
        drawCircle(primaryCol.copy(alpha = 0.22f), radius = r * 0.88f, center = center, style = Stroke(0.85.dp.toPx()))
        drawCircle(primaryCol.copy(alpha = 0.18f), radius = r * 0.92f, center = center, style = Stroke(0.85.dp.toPx()))

        val gInner = r * 0.62f
        val gOuter = r * 0.83f
        for (i in 0 until 48) {
            val a = escAngle + i * (2.0 * PI / 48.0).toFloat()
            val r0 = if (i % 2 == 0) gInner else gInner + (gOuter - gInner) * 0.30f
            val ca = cos(a.toDouble()).toFloat()
            val sa = sin(a.toDouble()).toFloat()
            drawLine(
                color = primaryCol.copy(alpha = if (i % 2 == 0) 0.11f else 0.07f),
                start = Offset(cx + r0 * ca, cy + r0 * sa),
                end = Offset(cx + gOuter * ca, cy + gOuter * sa),
                strokeWidth = 0.75.dp.toPx(),
            )
        }

        val rivetR = r * 0.955f
        val rivetDotR = 2.0.dp.toPx()
        for (i in 0 until 12) {
            val a = escAngle + i * (2.0 * PI / 12.0).toFloat()
            drawCircle(
                color = primaryCol.copy(alpha = 0.30f),
                radius = rivetDotR,
                center = Offset(
                    cx + rivetR * cos(a.toDouble()).toFloat(),
                    cy + rivetR * sin(a.toDouble()).toFloat(),
                ),
                style = Stroke(width = 0.85.dp.toPx()),
            )
        }

        // Counter-rotating 12-tooth center pinion & central jewel
        drawHorologicalGear(
            cx = cx,
            cy = cy,
            outerR = r * 0.22f,
            teeth = 12,
            toothDepth = 4.8.dp.toPx(),
            angleRad = -escAngle * 2.5f,
            strokeColor = gearAccentStrong,
            strokeWidth = 1.75.dp.toPx(),
            reusablePath = gearPath,
        )
        drawJewelBearing(cx, cy, 4.4.dp.toPx(), 2.3.dp.toPx(), jewelStroke, jewelFill, 1.15.dp.toPx())

        // 4. Three orbiting 14-tooth planetary gears
        val orbitR = r * 0.52f
        val planetR = r * 0.155f
        val orbitBase = escAngle * 0.40f
        for (pIdx in 0 until 3) {
            val oa = orbitBase + pIdx * (2.0 * PI / 3.0).toFloat()
            val px = cx + orbitR * cos(oa.toDouble()).toFloat()
            val py = cy + orbitR * sin(oa.toDouble()).toFloat()
            drawHorologicalGear(
                cx = px,
                cy = py,
                outerR = planetR,
                teeth = 14,
                toothDepth = 4.2.dp.toPx(),
                angleRad = -escAngle * 3.0f + pIdx * 0.5f,
                strokeColor = planetAlpha,
                strokeWidth = 1.4.dp.toPx(),
                reusablePath = gearPath,
            )
            drawJewelBearing(px, py, 3.2.dp.toPx(), 1.6.dp.toPx(), jewelStroke, jewelFill, 0.95.dp.toPx())
        }

        // 5. Upper 20-tooth Balance Wheel + 3.5-turn breathing Archimedean hairspring
        val balCx = cx + dir * r * 0.20f
        val balCy = cy - r * 0.72f
        val balR = r * 0.26f
        val balAngle = sin((t * 2.4f).toDouble()).toFloat() * 0.55f + t * 0.12f * dir
        drawHorologicalGear(
            cx = balCx,
            cy = balCy,
            outerR = balR,
            teeth = 20,
            toothDepth = 5.6.dp.toPx(),
            angleRad = balAngle,
            strokeColor = gearAccentStrong,
            strokeWidth = 1.75.dp.toPx(),
            fillColor = accentCol.copy(alpha = 0.09f),
            reusablePath = gearPath,
        )
        drawCircle(
            color = gearPrimarySubtle,
            radius = balR * 0.52f,
            center = Offset(balCx, balCy),
            style = Stroke(width = 1.4.dp.toPx()),
        )
        val turns = 3.5f
        val segs = 120
        val spInner = balR * 0.18f
        val spOuter = balR * 0.84f
        spiralPath.reset()
        for (s in 0..segs) {
            val frac = s.toFloat() / segs
            val sa = balAngle * 0.6f + frac * turns * (2.0 * PI).toFloat()
            val sr = spInner + (spOuter - spInner) * frac.pow(0.92f)
            val sx = balCx + sr * cos(sa.toDouble()).toFloat()
            val sy = balCy + sr * sin(sa.toDouble()).toFloat()
            if (s == 0) spiralPath.moveTo(sx, sy) else spiralPath.lineTo(sx, sy)
        }
        drawPath(spiralPath, color = accentCol.copy(alpha = 0.34f), style = Stroke(width = 0.85.dp.toPx()))
        drawJewelBearing(balCx, balCy, 3.2.dp.toPx(), 1.6.dp.toPx(), jewelStroke, jewelFill, 0.95.dp.toPx())

        // 6. Lower Meshing Gear Train: 24-tooth Transmission + 15-tooth Second + 10-tooth Idler
        val transCx = cx + dir * r * 0.32f
        val transCy = cy + r * 0.74f
        val transR = r * 0.31f
        val transAngle = -escAngle * 1.4f
        drawHorologicalGear(
            cx = transCx,
            cy = transCy,
            outerR = transR,
            teeth = 24,
            toothDepth = 5.8.dp.toPx(),
            angleRad = transAngle,
            strokeColor = gearPrimaryAlpha,
            strokeWidth = 1.55.dp.toPx(),
            fillColor = primaryCol.copy(alpha = 0.04f),
            reusablePath = gearPath,
        )
        drawSpokedWheelWeb(
            cx = transCx,
            cy = transCy,
            hubR = transR * 0.25f,
            rimR = transR * 0.84f,
            spokes = 5,
            angleRad = transAngle,
            strokeColor = gearPrimarySubtle,
            strokeWidth = 1.25.dp.toPx(),
        )
        drawJewelBearing(transCx, transCy, 3.2.dp.toPx(), 1.6.dp.toPx(), jewelStroke, jewelFill, 0.95.dp.toPx())

        val secCx = cx + dir * r * 0.66f
        val secCy = cy + r * 0.72f
        val secR = r * 0.155f
        val secAngle = escAngle * 2.1f
        drawHorologicalGear(
            cx = secCx,
            cy = secCy,
            outerR = secR,
            teeth = 15,
            toothDepth = 4.2.dp.toPx(),
            angleRad = secAngle,
            strokeColor = gearAccentAlpha,
            strokeWidth = 1.5.dp.toPx(),
            fillColor = accentCol.copy(alpha = 0.06f),
            reusablePath = gearPath,
        )
        drawSpokedWheelWeb(
            cx = secCx,
            cy = secCy,
            hubR = secR * 0.28f,
            rimR = secR * 0.76f,
            spokes = 4,
            angleRad = -secAngle,
            strokeColor = gearPrimarySubtle,
            strokeWidth = 1.1.dp.toPx(),
        )
        drawJewelBearing(secCx, secCy, 2.6.dp.toPx(), 1.3.dp.toPx(), jewelStroke, jewelFill, 0.85.dp.toPx())

        val idlCx = (transCx + secCx) * 0.5f + dir * r * 0.04f
        val idlCy = (transCy + secCy) * 0.5f - r * 0.02f
        val idlR = r * 0.082f
        drawHorologicalGear(
            cx = idlCx,
            cy = idlCy,
            outerR = idlR,
            teeth = 10,
            toothDepth = 3.0.dp.toPx(),
            angleRad = escAngle * 2.2f,
            strokeColor = primaryCol.copy(alpha = 0.32f),
            strokeWidth = 1.15.dp.toPx(),
            reusablePath = gearPath,
        )
        drawJewelBearing(idlCx, idlCy, 2.0.dp.toPx(), 1.0.dp.toPx(), jewelStroke, jewelFill, 0.75.dp.toPx())

        // 7. Focal active-lyric pointer axis & arrow-head (stops cleanly 12dp short of the curved lyric column)
        val axisStart = cx + dir * r * 0.86f
        val axisEnd = cx + dir * (r * 1.07f)
        drawLine(
            color = gearAccentStrong,
            start = Offset(axisStart, cy),
            end = Offset(axisEnd, cy),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round,
        )
        val arrowTipX = axisEnd + dir * 6.dp.toPx()
        val arrowHalfH = 3.6.dp.toPx()
        gearPath.reset()
        gearPath.moveTo(axisEnd, cy - arrowHalfH)
        gearPath.lineTo(arrowTipX, cy)
        gearPath.lineTo(axisEnd, cy + arrowHalfH)
        gearPath.close()
        drawPath(gearPath, color = gearAccentStrong)
    }
}

@Composable
private fun LumiereCinemaBokehCanvas(
    palette: CoverFluidPalette,
    phaseState: State<Float>,
    isShapedScene: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val t = phaseState.value
        val w = size.width
        val h = size.height
        val spreadX = if (isShapedScene) 0.54f else 0.72f
        val spreadY = if (isShapedScene) 0.52f else 0.56f
        val driftX = (if (isShapedScene) 18f else 24f).dp.toPx()
        val driftY = (if (isShapedScene) 14f else 18f).dp.toPx()
        for (mote in LumiereCinemaBokehMotes) {
            val xFrac = 0.5f + (mote.xFrac - 0.5f) * spreadX
            val yFrac = 0.5f + (mote.yFrac - 0.5f) * spreadY
            val mx = w * xFrac + sin((t * mote.speed + mote.phaseOffset).toDouble()).toFloat() * driftX
            val my = h * yFrac + cos((t * mote.speed * 0.78f + mote.phaseOffset).toDouble()).toFloat() * driftY
            val r = mote.radiusDp.dp.toPx() * (0.94f + sin((t * 0.45f + mote.phaseOffset).toDouble()).toFloat() * 0.08f)
            val center = Offset(mx, my)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = mote.alpha),
                        palette.primary.copy(alpha = mote.alpha * 0.42f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = r * 2.2f,
                ),
                radius = r * 2.2f,
                center = center,
            )
        }
    }
}

/**
 * Plane 1 (`midZDp` = `0.46 * zDepthDp`): Compact bounded midground stereo focal references.
 * Every `.zOffset` child `SpaceRenderNode` is strictly sized to its compact central bounding box
 * (never `.fillMaxSize()`), preserving fill-rate budget and eliminating edge seams.
 */
@Composable
fun SpatialMidgroundFocalLayer(
    visualizerMode: FoliaVisualizerMode,
    palette: CoverFluidPalette,
    coverUrl: String?,
    trackTitle: String,
    trackArtist: String,
    accentHex: Long,
    midZDp: Dp,
    baseZDp: Dp = 0.dp,
    mirrorLayout: Boolean = false,
    rightOutOfFrameAllowed: Boolean = true,
    viewportWindowWidthDp: Dp = Dp.Unspecified,
    monetPortraitStyle: MonetPortraitStyle = MonetPortraitStyle.GALLERY_RECT,
    stageSceneMode: FoliaStageSceneMode = FoliaStageSceneMode.NONE,
    activeLineIndex: Int = -1,
    activeAgentId: String? = null,
    trackSeed: String = "",
    isCompanionContainer: Boolean = false,
    telemetryFlow: StateFlow<PlaybackTelemetry> = SpatialPlayerRepository.telemetry,
    fumeShowPrintMarks: Boolean = true,
    claddaghShowAxisLine: Boolean = true,
    monetShowPortrait: Boolean = true,
    isPlaying: Boolean = true,
    animationIntensity: LyricAnimationIntensity = LyricAnimationIntensity.NORMAL,
    modifier: Modifier = Modifier,
) {
    val inkColor = if (palette.isDaylight) palette.inkPrimary else Color.White
    val warmInkColor = if (palette.isDaylight) palette.inkPrimary else Color(0xFFFBF6EC)
    val linenInkColor = if (palette.isDaylight) palette.inkPrimary else Color(0xFFF5EFE6)
    val latestMidZ by rememberUpdatedState(midZDp)
    val latestBaseZ by rememberUpdatedState(baseZDp)
    val midZMod = remember { Modifier.zOffset { (latestBaseZ + latestMidZ).toPx() } }
    // Pendolo eye-ray perspective lock: z1 = baseZ + 0.54 * sep (matching midZDp = 0.46 * sep)
    val pendoloZMod = remember {
        Modifier.zOffset {
            (latestBaseZ.value + (latestMidZ.value / 0.46f * 0.54f).coerceAtLeast(0f)).dp.toPx()
        }
    }
    val coverDesc = remember(trackTitle, trackArtist) {
        if (trackArtist.isNotBlank()) "$trackTitle - $trackArtist" else trackTitle.ifBlank { null }
    }

    var displayedMode by remember { mutableStateOf(visualizerMode) }
    val transitionAlpha = remember { Animatable(1f) }
    LaunchedEffect(visualizerMode) {
        if (visualizerMode != displayedMode) {
            val fadeOutMs = (150f * transitionAlpha.value).toInt()
            if (fadeOutMs > 0) {
                transitionAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = fadeOutMs),
                )
            } else {
                transitionAlpha.snapTo(0f)
            }
            displayedMode = visualizerMode
            delay(120L)
            transitionAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 300,
                    easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f),
                ),
            )
        } else if (transitionAlpha.value < 0.999f) {
            transitionAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 300,
                    easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f),
                ),
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = transitionAlpha.value },
    ) {
        when (displayedMode) {
            FoliaVisualizerMode.MONET -> {
                MonetOutOfFrameGalleryLayer(
                    palette = palette,
                    coverUrl = coverUrl,
                    coverDesc = coverDesc,
                    accentHex = accentHex,
                    portraitStyle = monetPortraitStyle,
                    mirrorLayout = mirrorLayout,
                    midZMod = midZMod,
                    rightOutOfFrameAllowed = rightOutOfFrameAllowed,
                    viewportWindowWidthDp = viewportWindowWidthDp,
                    telemetryFlow = telemetryFlow,
                    showPortrait = monetShowPortrait,
                    inkColor = inkColor,
                    isPlaying = isPlaying,
                    animationIntensity = animationIntensity,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            FoliaVisualizerMode.PENDOLO -> {
                // Out-of-Frame Complete 360° Horological Astrolabe (`微破框悬浮`):
                // Unclipped full 360° watch-face cover + multi-gear train whose outermost left arc of gear teeth & degree ticks
                // steps ~18..22dp outside the Plane 0 stage border into open XR space with zero top/bottom/left truncation!
                val phaseState = rememberOutOfFramePhaseState(
                    isPlaying = isPlaying,
                    pausedDriftRate = 0f,
                    speed = 0.72f,
                )
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val minStageDp = minOf(maxWidth, maxHeight)
                    val baseRadiusDp = minStageDp * 0.295f
                    val coverDiameterDp = baseRadiusDp * 1.72f // 2 * 0.86 * r
                    val hostW = baseRadiusDp * 2.50f
                    val hostH = baseRadiusDp * 2.30f
                    val outOfFrameShift = when {
                        isCompanionContainer -> 0.dp
                        mirrorLayout && !rightOutOfFrameAllowed -> (-16).dp
                        else -> baseRadiusDp * 0.25f
                    }

                    Box(
                        modifier = Modifier
                            .align(if (mirrorLayout) Alignment.CenterEnd else Alignment.CenterStart)
                            .offset(x = if (mirrorLayout) outOfFrameShift else -outOfFrameShift)
                            .size(width = hostW, height = hostH)
                            .then(pendoloZMod),
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(coverDiameterDp)
                                .clip(CircleShape),
                        ) {
                            SpatialCoverImage(
                                url = coverUrl,
                                accentColorHex = accentHex,
                                contentDescription = coverDesc,
                                clipToShape = false,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(0.78f),
                            )
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val r = size.minDimension * 0.5f
                                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colorStops = arrayOf(
                                            0.00f to Color.Transparent,
                                            0.76f to Color.Transparent,
                                            0.90f to palette.deepBase.copy(alpha = 0.14f),
                                            1.00f to palette.deepBase.copy(alpha = 0.34f),
                                        ),
                                        center = c,
                                        radius = r,
                                    ),
                                    radius = r,
                                    center = c,
                                )
                            }
                        }

                        PendoloFullAstrolabeCanvas(
                            palette = palette,
                            phaseState = phaseState,
                            baseRadiusPx = with(LocalDensity.current) { baseRadiusDp.toPx() },
                            hubCenterX = with(LocalDensity.current) { (hostW * 0.5f).toPx() },
                            hubCenterY = with(LocalDensity.current) { (hostH * 0.5f).toPx() },
                            mirrorLayout = mirrorLayout,
                            inkColor = inkColor,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            FoliaVisualizerMode.LUMIERE -> {
                val phaseState = rememberOutOfFramePhaseState(
                    isPlaying = isPlaying,
                    pausedDriftRate = 0.18f,
                    speed = 0.62f,
                )
                // Full-stage canvas with centered soft radial bokeh so glow halos decay cleanly to 0
                // well inside stage bounds (eliminates the previous 380.dp top/bottom hard cutoff edge!).
                LumiereCinemaBokehCanvas(
                    palette = palette,
                    phaseState = phaseState,
                    isShapedScene = stageSceneMode.isShapedMask,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(midZMod),
                )
            }

            FoliaVisualizerMode.CAPPELLA -> {
                CappellaOutOfFrameDuetSonarLayer(
                    palette = palette,
                    activeLineIndex = activeLineIndex,
                    activeAgentId = activeAgentId,
                    midZMod = midZMod,
                    rightOutOfFrameAllowed = rightOutOfFrameAllowed,
                    telemetryFlow = telemetryFlow,
                    isPlaying = isPlaying,
                    stageSceneMode = stageSceneMode,
                    inkColor = inkColor,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            FoliaVisualizerMode.STILL -> {
                // Ultra-minimalist quiet magazine poster hairlines (no gold 4-point star frame).
                Canvas(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(width = 760.dp, height = 340.dp)
                        .then(midZMod),
                ) {
                    val left = 16.dp.toPx()
                    val right = size.width - 16.dp.toPx()
                    val top = 14.dp.toPx()
                    val bottom = size.height - 14.dp.toPx()
                    val tick = 3.dp.toPx()
                    val hairlineAlpha = if (palette.isDaylight) 0.24f else 0.18f
                    val tickAlpha = if (palette.isDaylight) 0.36f else 0.28f
                    val hairline = inkColor.copy(alpha = hairlineAlpha)
                    val tickCol = inkColor.copy(alpha = tickAlpha)
                    val strokeW = 0.85.dp.toPx()

                    drawLine(hairline, Offset(left, top), Offset(right, top), strokeW)
                    drawLine(hairline, Offset(left, bottom), Offset(right, bottom), strokeW)

                    drawLine(tickCol, Offset(left, top - tick), Offset(left, top + tick), strokeW)
                    drawLine(tickCol, Offset(right, top - tick), Offset(right, top + tick), strokeW)
                    drawLine(tickCol, Offset(left, bottom - tick), Offset(left, bottom + tick), strokeW)
                    drawLine(tickCol, Offset(right, bottom - tick), Offset(right, bottom + tick), strokeW)
                }
            }

            FoliaVisualizerMode.FUME -> {
                if (fumeShowPrintMarks) {
                    FumeOutOfFrameCropMarksLayer(
                        palette = palette,
                        midZMod = midZMod,
                        rightOutOfFrameAllowed = rightOutOfFrameAllowed,
                        isPlaying = isPlaying,
                        isShapedScene = stageSceneMode.isShapedMask,
                        inkColor = warmInkColor,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            FoliaVisualizerMode.SONNET -> {
                SonnetOutOfFrameViewfinderLayer(
                    palette = palette,
                    midZMod = midZMod,
                    rightOutOfFrameAllowed = rightOutOfFrameAllowed,
                    isPlaying = isPlaying,
                    inkColor = inkColor,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            FoliaVisualizerMode.TEMPERA -> {
                TemperaOutOfFrameCollageMatLayer(
                    palette = palette,
                    trackSeed = trackSeed.ifBlank { "$trackTitle|$trackArtist" },
                    midZMod = midZMod,
                    rightOutOfFrameAllowed = rightOutOfFrameAllowed,
                    inkColor = linenInkColor,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            FoliaVisualizerMode.CLADDAGH -> {
                CladdaghOutOfFrameOrbitLayer(
                    palette = palette,
                    midZMod = midZMod,
                    rightOutOfFrameAllowed = rightOutOfFrameAllowed,
                    telemetryFlow = telemetryFlow,
                    showAxisLine = claddaghShowAxisLine,
                    isPlaying = isPlaying,
                    isCompanionContainer = isCompanionContainer,
                    inkColor = inkColor,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            FoliaVisualizerMode.PARTITA -> {
                val phaseState = rememberOutOfFramePhaseState(
                    isPlaying = isPlaying,
                    pausedDriftRate = 0.18f,
                    speed = 0.42f,
                )
                LumiereCinemaBokehCanvas(
                    palette = palette,
                    phaseState = phaseState,
                    isShapedScene = stageSceneMode.isShapedMask,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(width = 880.dp, height = 340.dp)
                        .then(midZMod),
                )
            }

            FoliaVisualizerMode.CLASSIC -> {
                // Pure Desktop Classic centered karaoke typography with zero non-Desktop side cover plaque;
                // ultra-clean subtle stereo bokeh focal motes preserve gentle binocular depth cues.
                val phaseState = rememberOutOfFramePhaseState(
                    isPlaying = isPlaying,
                    pausedDriftRate = 0.18f,
                    speed = 0.38f,
                )
                LumiereCinemaBokehCanvas(
                    palette = palette,
                    phaseState = phaseState,
                    isShapedScene = stageSceneMode.isShapedMask,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(width = 920.dp, height = 360.dp)
                        .then(midZMod),
                )
            }

            else -> {
                // Remaining engines: subtle non-intrusive cinema bokeh depth motes without rigid boxes
                val phaseState = rememberOutOfFramePhaseState(
                    isPlaying = isPlaying,
                    pausedDriftRate = 0.18f,
                    speed = 0.45f,
                )
                LumiereCinemaBokehCanvas(
                    palette = palette,
                    phaseState = phaseState,
                    isShapedScene = stageSceneMode.isShapedMask,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(width = 1060.dp, height = 480.dp)
                        .then(midZMod),
                )
            }
        }
    }
}
