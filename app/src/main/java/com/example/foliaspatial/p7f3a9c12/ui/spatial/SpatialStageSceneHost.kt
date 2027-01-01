package com.example.foliaspatial.p7f3a9c12.ui.spatial

import android.graphics.BlurMaskFilter
import android.graphics.Matrix
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RuntimeShader
import android.graphics.SweepGradient
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.foliaspatial.p7f3a9c12.model.FoliaStageSceneMode
import com.example.foliaspatial.p7f3a9c12.player.SpatialPlayerRepository
import java.net.URLEncoder
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow

/**
 * Pure-JVM stereo Z-depth allocation for the 3 stage planes (`Plane 0` backdrop, `Plane 1`
 * midground focal decor, `Plane 2` WebView lyric core) inside PICO OS 6 `Form.Planar` `[0..640dp]`.
 */
internal data class StageDepthPlan(
    val plane0BaseZDp: Float,
    val plane1SeparationDp: Float,
    val plane2WebZDp: Float,
) {
    val plane1WorldZDp: Float get() = plane0BaseZDp + plane1SeparationDp
    val totalSeparationDp: Float get() = plane2WebZDp - plane0BaseZDp
}

/**
 * Pure-JVM deterministic geometry and audio-reactive pulse math shared identically by
 * Compose Plane 0 (`SpatialStageSceneHost`) and WebView Plane 2 CSS (`FoliaWebBridge`),
 * guaranteeing sub-pixel alignment across all 3 spatial canvas silhouettes (`矩形 / 心形 / 圆形`).
 */
internal object StageSceneGeometry {
    const val VINYL_RADIUS_RATIO = 0.480f
    const val HEART_POLYGON_STEPS = 72

    /** Minimum valid Z depth inside PICO OS 6 `Form.Planar` `WindowContainer` (`0.dp` back plane). */
    const val MIN_SAFE_PLANE0_Z_DP = 0f

    /** Minimum clearance kept by UI chrome strictly IN FRONT of `FoliaWebCanvas` (zero raycast occlusion). */
    const val CHROME_AHEAD_OF_WEB_MARGIN_DP = 16f

    /** Baseline UI chrome depth when stereo depth is active. */
    const val STAGE_CHROME_STEREO_Z_DP = 46f

    /**
     * Computes strictly non-negative, unclipped stage plane depths (`z in [0..640dp]`) across all scenes.
     */
    fun computeStageDepthPlan(
        isExploreWall: Boolean,
        isSpatialSplitEffective: Boolean,
        requestedZDepthDp: Float,
        minZDepthDp: Float,
        maxZDepthDp: Float,
        midDepthFraction: Float,
    ): StageDepthPlan {
        if (isExploreWall || !isSpatialSplitEffective) return StageDepthPlan(0f, 0f, 0f)
        val safeMidFrac = midDepthFraction.coerceIn(0.20f, 0.80f)
        val sep = requestedZDepthDp.coerceIn(minZDepthDp, maxZDepthDp)
        return StageDepthPlan(
            plane0BaseZDp = 0f,
            plane1SeparationDp = sep * safeMidFrac,
            plane2WebZDp = sep,
        )
    }

    /**
     * Computes UI chrome Z depth when stereo is active, guaranteeing chrome stays strictly at least
     * [CHROME_AHEAD_OF_WEB_MARGIN_DP] (`+16.dp`) IN FRONT of `FoliaWebCanvas`.
     */
    fun computeSafeChromeStereoZDp(plane2WebZDp: Float): Float =
        maxOf(STAGE_CHROME_STEREO_Z_DP, plane2WebZDp + CHROME_AHEAD_OF_WEB_MARGIN_DP)

    /**
     * Computes Z depth for the right-hand Effects Drawer cleanly ahead of `FoliaWebCanvas`.
     */
    fun computeSafeStageDrawerZDp(plane2WebZDp: Float): Float =
        computeSafeChromeStereoZDp(plane2WebZDp)

    /**
     * Computes Z depth for floating popovers (`AudioEffectsProcessorPopover`, `LyricTimelineSeekPopover`,
     * `StyleQuickMenuPopoverOverlay`) strictly ahead of UI chrome and `FoliaWebCanvas`.
     */
    fun computeSafeStagePopoverZDp(plane2WebZDp: Float): Float =
        maxOf(computeSafeChromeStereoZDp(plane2WebZDp) + 14f, plane2WebZDp + 24f)

    private fun evalCubic(p0: Float, c1: Float, c2: Float, p3: Float, t: Float): Float {
        val u = 1f - t
        return u * u * u * p0 + 3f * u * u * t * c1 + 3f * u * t * t * c2 + t * t * t * p3
    }

    /**
     * Evaluates a classic balanced heart silhouette (`~1.21:1` aspect ratio, true semicircular
     * upper lobes meeting at a clean shallow valley, smoothly tapering convex lower flanks into
     * a crisp ~113° bottom tip — matching standard iconic heart proportions).
     */
    fun sampleNormalizedHeartPolygon(
        steps: Int = 84,
        stageWidth: Float = 1f,
        stageHeight: Float = 1f,
    ): List<Pair<Float, Float>> {
        val w = stageWidth.coerceAtLeast(1f)
        val h = stageHeight.coerceAtLeast(1f)
        val side = min(w * 0.96f, h * 0.98f)
        val halfW = (side * 0.595f) / w
        val halfH = (side * 0.490f) / h
        val centerY = 0.492f

        val count = steps.coerceAtLeast(24)
        // 4 symmetric segments fitted to classic iconic heart geometry:
        // 0: top cleft (0, -0.71) -> right circular shoulder (1.00, -0.36)
        // 1: right shoulder (1.00, -0.36) -> clean bottom point (0, +1.00)
        // 2: bottom point (0, +1.00) -> left shoulder (-1.00, -0.36)
        // 3: left shoulder (-1.00, -0.36) -> top cleft (0, -0.71)
        return List(count) { i ->
            val uGlobal = (i.toFloat() / count.toFloat()) * 4f
            val seg = uGlobal.toInt().coerceIn(0, 3)
            val t = (uGlobal - seg).coerceIn(0f, 1f)
            val nx: Float
            val ny: Float
            when (seg) {
                0 -> {
                    nx = evalCubic(0.00f, 0.20f, 0.98f, 1.00f, t)
                    ny = evalCubic(-0.71f, -1.12f, -1.10f, -0.36f, t)
                }
                1 -> {
                    nx = evalCubic(1.00f, 1.01f, 0.58f, 0.00f, t)
                    ny = evalCubic(-0.36f, 0.18f, 0.62f, 1.00f, t)
                }
                2 -> {
                    nx = evalCubic(0.00f, -0.58f, -1.01f, -1.00f, t)
                    ny = evalCubic(1.00f, 0.62f, 0.18f, -0.36f, t)
                }
                else -> {
                    nx = evalCubic(-1.00f, -0.98f, -0.20f, 0.00f, t)
                    ny = evalCubic(-0.36f, -1.10f, -1.12f, -0.71f, t)
                }
            }
            val u = (0.5f + nx * halfW).coerceIn(0.01f, 0.99f)
            val v = (centerY + ny * halfH).coerceIn(0.01f, 0.985f)
            u to v
        }
    }

    /**
     * Single source of truth for heart silhouette vertices in local pixel coordinates.
     * Used uniformly across Compose `Path`, Compose window-space clip `Shape`, Android `ViewOutlineProvider`
     * `Path`, WebView CSS `clip-path`, and SVG feathered `mask-image` (consistent `steps = 72` and
     * consistent `centerYRatio = 0.5f` pivot).
     */
    fun evaluateHeartPointsPx(
        width: Float,
        height: Float,
        steps: Int = HEART_POLYGON_STEPS,
        scale: Float = 1f,
        centerYRatio: Float = 0.5f,
    ): List<Offset> {
        val w = width.coerceAtLeast(1f)
        val h = height.coerceAtLeast(1f)
        val pts = sampleNormalizedHeartPolygon(steps = steps, stageWidth = w, stageHeight = h)
        val cx = w * 0.5f
        val cy = h * centerYRatio
        return pts.map { (u, v) ->
            Offset(
                x = cx + (u * w - cx) * scale,
                y = cy + (v * h - cy) * scale,
            )
        }
    }

    fun computeVinylRadiusPx(width: Float, height: Float, scale: Float = 1f): Float =
        min(width.coerceAtLeast(1f), height.coerceAtLeast(1f)) * VINYL_RADIUS_RATIO * scale

    fun buildHeartPath(width: Float, height: Float, scaleFromCenter: Float = 1f): Path {
        val pts = evaluateHeartPointsPx(
            width = width,
            height = height,
            steps = HEART_POLYGON_STEPS,
            scale = scaleFromCenter,
            centerYRatio = 0.5f,
        )
        return Path().apply {
            pts.forEachIndexed { idx, pt ->
                if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
            }
            close()
        }
    }

    fun buildPlane0ClipShape(mode: FoliaStageSceneMode): Shape = buildSceneClipShape(mode)

    /**
     * Pure-JVM predicate determining whether `FoliaWebCanvas` must enforce an OS-level native
     * Compose `.clip(...)` + `WebView.clipToOutline` hardware mask in addition to CSS `clip-path`.
     * Prevents Chromium WebGL2 (`machi` / `metaphor` / `nebbia` / `tempera` / etc.) from ever
     * flashing unclipped rectangular pixels outside `圆形` or `心形` during buffer swaps or transitions.
     */
    fun shouldUseNativeWebCanvasShapeClip(
        modeId: String,
        stageSceneMode: FoliaStageSceneMode,
        isSpatialSplitEffective: Boolean,
        hasActiveModVisualizer: Boolean,
    ): Boolean {
        if (!stageSceneMode.isShapedMask) return false
        if (hasActiveModVisualizer) return true
        if (!isSpatialSplitEffective) return true
        val fullFieldClip = com.example.foliaspatial.p7f3a9c12.ui.web.visualizerClipsToShapedCanvasInStereo(modeId)
        if (!fullFieldClip) return false
        // Soft-overflow volumetric bloom styles (`lumiere`, `fume`) intentionally feather past the rim in stereo.
        return modeId != "lumiere" && modeId != "fume"
    }

    /**
     * Builds the exact window-space Compose [Shape] for a root-anchored `(0, 0)` `FoliaWebCanvas`
     * matching Plane 0's inset `圆形` or `心形` silhouette scaled by `frustumScale * beatPulseScale`.
     */
    fun buildWindowSpaceWebClipShape(
        mode: FoliaStageSceneMode,
        stageStartPx: Float,
        stageTopPx: Float,
        stageEndPx: Float,
        stageBottomPx: Float,
        scale: Float,
    ): Shape = GenericShape { size, _ ->
        val stageW = (size.width - stageStartPx - stageEndPx).coerceAtLeast(1f)
        val stageH = (size.height - stageTopPx - stageBottomPx).coerceAtLeast(1f)
        val cx = stageStartPx + stageW * 0.5f
        val cy = stageTopPx + stageH * 0.5f
        val safeScale = scale.coerceIn(0.75f, 1.25f)
        when (mode) {
            FoliaStageSceneMode.VINYL_OCULAR -> {
                val r = computeVinylRadiusPx(stageW, stageH, safeScale)
                addOval(Rect(cx - r, cy - r, cx + r, cy + r))
            }
            FoliaStageSceneMode.HEART_PULSE -> {
                val pts = evaluateHeartPointsPx(
                    width = stageW,
                    height = stageH,
                    steps = HEART_POLYGON_STEPS,
                    scale = safeScale,
                    centerYRatio = 0.5f,
                )
                pts.forEachIndexed { idx, pt ->
                    val x = stageStartPx + pt.x
                    val y = stageTopPx + pt.y
                    if (idx == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            FoliaStageSceneMode.NONE -> {
                val halfW = stageW * 0.5f * safeScale
                val halfH = stageH * 0.5f * safeScale
                addRect(Rect(cx - halfW, cy - halfH, cx + halfW, cy + halfH))
            }
        }
    }

    /**
     * Populates a native Android [AndroidPath] for `WebView`'s hardware `ViewOutlineProvider`
     * (`Outline.setPath` on API 35) matching [buildWindowSpaceWebClipShape] pixel-for-pixel.
     */
    fun buildWindowSpaceAndroidClipPath(
        mode: FoliaStageSceneMode,
        viewWidthPx: Float,
        viewHeightPx: Float,
        stageStartPx: Float,
        stageTopPx: Float,
        stageEndPx: Float,
        stageBottomPx: Float,
        scale: Float,
    ): AndroidPath {
        val out = AndroidPath()
        val stageW = (viewWidthPx - stageStartPx - stageEndPx).coerceAtLeast(1f)
        val stageH = (viewHeightPx - stageTopPx - stageBottomPx).coerceAtLeast(1f)
        val cx = stageStartPx + stageW * 0.5f
        val cy = stageTopPx + stageH * 0.5f
        val safeScale = scale.coerceIn(0.75f, 1.25f)
        when (mode) {
            FoliaStageSceneMode.VINYL_OCULAR -> {
                val r = computeVinylRadiusPx(stageW, stageH, safeScale)
                out.addOval(cx - r, cy - r, cx + r, cy + r, AndroidPath.Direction.CW)
            }
            FoliaStageSceneMode.HEART_PULSE -> {
                val pts = evaluateHeartPointsPx(
                    width = stageW,
                    height = stageH,
                    steps = HEART_POLYGON_STEPS,
                    scale = safeScale,
                    centerYRatio = 0.5f,
                )
                pts.forEachIndexed { idx, pt ->
                    val x = stageStartPx + pt.x
                    val y = stageTopPx + pt.y
                    if (idx == 0) out.moveTo(x, y) else out.lineTo(x, y)
                }
                out.close()
            }
            FoliaStageSceneMode.NONE -> {
                val halfW = stageW * 0.5f * safeScale
                val halfH = stageH * 0.5f * safeScale
                out.addRect(cx - halfW, cy - halfH, cx + halfW, cy + halfH, AndroidPath.Direction.CW)
            }
        }
        return out
    }

    fun buildSceneClipShape(mode: FoliaStageSceneMode): Shape = when (mode) {
        FoliaStageSceneMode.NONE -> RoundedCornerShape(26.dp)
        FoliaStageSceneMode.HEART_PULSE -> GenericShape { size, _ ->
            addPath(buildHeartPath(size.width, size.height))
        }
        FoliaStageSceneMode.VINYL_OCULAR -> GenericShape { size, _ ->
            val r = computeVinylRadiusPx(size.width, size.height)
            addOval(
                Rect(
                    left = size.width * 0.5f - r,
                    top = size.height * 0.5f - r,
                    right = size.width * 0.5f + r,
                    bottom = size.height * 0.5f + r,
                ),
            )
        }
    }

    /**
     * Generates the exact synchronized 100%-scale CSS `clip-path` declaration matching
     * [buildSceneClipShape] pixel-for-pixel across `心形` and `圆形`.
     */
    fun buildStageSceneCssClipPath(
        mode: FoliaStageSceneMode,
        stageWidthDp: Float,
        stageHeightDp: Float,
    ): String? = when (mode) {
        FoliaStageSceneMode.NONE -> null
        FoliaStageSceneMode.HEART_PULSE -> {
            val safeW = stageWidthDp.coerceAtLeast(1f)
            val safeH = stageHeightDp.coerceAtLeast(1f)
            val pts = evaluateHeartPointsPx(
                width = safeW,
                height = safeH,
                steps = HEART_POLYGON_STEPS,
                scale = 1f,
                centerYRatio = 0.5f,
            )
            val poly = pts.joinToString(", ") { pt ->
                "%.2f%% %.2f%%".format(Locale.US, (pt.x / safeW) * 100f, (pt.y / safeH) * 100f)
            }
            "polygon($poly)"
        }
        FoliaStageSceneMode.VINYL_OCULAR -> {
            val rPx = computeVinylRadiusPx(stageWidthDp, stageHeightDp).coerceAtLeast(80f)
            "circle(%.1fpx at 50%% 50%%)".format(Locale.US, rPx)
        }
    }

    /**
     * Generates a pure-SVG / CSS radial feathered `mask-image` declaration for expanded stereo
     * WebView canvases (`绘光`/`浮名` bleed) so volumetric glow decays smoothly to zero strictly
     * before the expanded canvas edges across `矩形`, `心形`, and `圆形`.
     */
    fun buildStageSceneFeatheredMaskCss(
        mode: FoliaStageSceneMode,
        stageWidthDp: Float,
        stageHeightDp: Float,
        bleedLeftPx: Float,
        bleedTopPx: Float,
        bleedRightPx: Float,
        bleedBottomPx: Float,
    ): String {
        val safeW = stageWidthDp.coerceAtLeast(1f)
        val safeH = stageHeightDp.coerceAtLeast(1f)
        val safeBL = bleedLeftPx.coerceAtLeast(0f)
        val safeBT = bleedTopPx.coerceAtLeast(0f)
        val safeBR = bleedRightPx.coerceAtLeast(0f)
        val safeBB = bleedBottomPx.coerceAtLeast(0f)
        val expW = safeW + safeBL + safeBR
        val expH = safeH + safeBT + safeBB

        fun encodeSvgDataUri(svg: String): String {
            val encoded = URLEncoder.encode(svg, "UTF-8").replace("+", "%20")
            return """url("data:image/svg+xml,$encoded")"""
        }

        return when (mode) {
            FoliaStageSceneMode.NONE -> {
                val x0 = (safeBL - 5f).coerceAtLeast(2f)
                val y0 = (safeBT - 5f).coerceAtLeast(2f)
                val x1 = (safeBL + safeW + 5f).coerceAtMost((expW - 2f).coerceAtLeast(x0 + 1f))
                val y1 = (safeBT + safeH + 5f).coerceAtMost((expH - 2f).coerceAtLeast(y0 + 1f))
                val rw = (x1 - x0).coerceAtLeast(1f)
                val rh = (y1 - y0).coerceAtLeast(1f)
                val svg = String.format(
                    Locale.US,
                    "<svg xmlns='http://www.w3.org/2000/svg' width='%.1f' height='%.1f' viewBox='0 0 %.1f %.1f'>" +
                        "<defs><filter id='f' x='-25%%' y='-25%%' width='150%%' height='150%%'>" +
                        "<feGaussianBlur stdDeviation='12'/></filter></defs>" +
                        "<rect x='%.1f' y='%.1f' width='%.1f' height='%.1f' rx='28' ry='28' fill='white' filter='url(#f)'/>" +
                        "</svg>",
                    expW, expH, expW, expH, x0, y0, rw, rh,
                )
                encodeSvgDataUri(svg)
            }

            FoliaStageSceneMode.VINYL_OCULAR -> {
                val cx = safeBL + safeW * 0.5f
                val cy = safeBT + safeH * 0.5f
                val r = computeVinylRadiusPx(safeW, safeH).coerceAtLeast(40f)
                String.format(
                    Locale.US,
                    "radial-gradient(circle at %.1fpx %.1fpx, #000 0px, #000 %.1fpx, rgba(0,0,0,0.68) %.1fpx, rgba(0,0,0,0.18) %.1fpx, transparent %.1fpx)",
                    cx, cy, r * 0.88f, r, r + 12f, r + 22f,
                )
            }

            FoliaStageSceneMode.HEART_PULSE -> {
                val pts = evaluateHeartPointsPx(
                    width = safeW,
                    height = safeH,
                    steps = HEART_POLYGON_STEPS,
                    scale = 1.025f,
                    centerYRatio = 0.5f,
                )
                val maxX = (expW - 2f).coerceAtLeast(2f)
                val maxY = (expH - 2f).coerceAtLeast(2f)
                val polyPoints = pts.joinToString(" ") { pt ->
                    val sx = pt.x + safeBL
                    val sy = pt.y + safeBT
                    "%.1f,%.1f".format(Locale.US, sx.coerceIn(2f, maxX), sy.coerceIn(2f, maxY))
                }
                val svg = String.format(
                    Locale.US,
                    "<svg xmlns='http://www.w3.org/2000/svg' width='%.1f' height='%.1f' viewBox='0 0 %.1f %.1f'>" +
                        "<defs><filter id='f' x='-25%%' y='-25%%' width='150%%' height='150%%'>" +
                        "<feGaussianBlur stdDeviation='11'/></filter></defs>" +
                        "<polygon points='%s' fill='white' filter='url(#f)'/>" +
                        "</svg>",
                    expW, expH, expW, expH, polyPoints,
                )
                encodeSvgDataUri(svg)
            }
        }
    }

    /**
     * Computes beat-coupled scale factor `[1.0f .. 1.078f]` from audio FFT bass + beatEnergy.
     */
    fun computeBeatScale(
        mode: FoliaStageSceneMode,
        beatEnergy: Float,
        bass255: Float,
        pulseIntensity: Float,
        beatReactive: Boolean,
        isPlaying: Boolean,
        idleBreath01: Float,
    ): Float {
        if (!beatReactive) return 1f
        val intensity = pulseIntensity.coerceIn(0f, 1f)
        if (!isPlaying) {
            val idleAmp = when (mode) {
                FoliaStageSceneMode.HEART_PULSE -> 0.012f
                FoliaStageSceneMode.NONE -> 0.0045f
                FoliaStageSceneMode.VINYL_OCULAR -> 0.005f
            }
            return 1f + idleBreath01.coerceIn(0f, 1f) * idleAmp * intensity
        }
        val bassNorm = (bass255 / 255f).coerceIn(0f, 1f)
        val combined = (beatEnergy.coerceIn(0f, 1f) * 0.58f + bassNorm * 0.42f).pow(1.25f)
        val maxGain = when (mode) {
            FoliaStageSceneMode.HEART_PULSE -> 0.072f
            FoliaStageSceneMode.VINYL_OCULAR -> 0.026f
            FoliaStageSceneMode.NONE -> 0.022f
        }
        return (1f + combined * maxGain * intensity).coerceIn(1f, 1.08f)
    }
}

internal fun evaluateHeartPointsPx(
    width: Float,
    height: Float,
    steps: Int = StageSceneGeometry.HEART_POLYGON_STEPS,
    scale: Float = 1f,
    centerYRatio: Float = 0.5f,
): List<Offset> = StageSceneGeometry.evaluateHeartPointsPx(
    width = width,
    height = height,
    steps = steps,
    scale = scale,
    centerYRatio = centerYRatio,
)

/**
 * Zero-recomposition beat-pulse state holder. Only read inside draw / `graphicsLayer` scopes
 * so neither `MainStudioScreen` nor `FoliaWebCanvas` recomposes on telemetry or breathing frames
 * (0 Hz idle cost when `!active` or `!beatReactive`).
 */
internal class StageScenePulseState {
    var scale by mutableFloatStateOf(1f)
    var glow by mutableFloatStateOf(0f)
}

@Composable
internal fun rememberStageScenePulseState(
    sceneMode: FoliaStageSceneMode,
    beatReactive: Boolean,
    pulseIntensity: Float,
    isPlaying: Boolean,
    active: Boolean = true,
): StageScenePulseState {
    val holder = remember { StageScenePulseState() }
    val latestIntensity by rememberUpdatedState(pulseIntensity.coerceIn(0f, 1f))

    LaunchedEffect(active, sceneMode, beatReactive, isPlaying) {
        if (!active || !beatReactive) {
            holder.scale = 1f
            holder.glow = 0f
            return@LaunchedEffect
        }
        var smoothedPulse = 0f
        val startMs = System.currentTimeMillis()
        while (isActive) {
            val tSec = (System.currentTimeMillis() - startMs) / 1000f
            val idleBreath = (0.5f - 0.5f * cos(tSec * 2.243995f)).coerceIn(0f, 1f)
            val tel = SpatialPlayerRepository.telemetry.value
            val rawTarget = if (isPlaying) {
                val bassNorm = (tel.audioFft.bass255 / 255f).coerceIn(0f, 1f)
                (tel.beatEnergy.coerceIn(0f, 1f) * 0.60f + bassNorm * 0.40f)
            } else {
                0f
            }
            smoothedPulse = if (rawTarget > smoothedPulse) {
                smoothedPulse + (rawTarget - smoothedPulse) * 0.56f
            } else {
                smoothedPulse * 0.78f + rawTarget * 0.22f
            }
            val intensity = latestIntensity
            holder.scale = StageSceneGeometry.computeBeatScale(
                mode = sceneMode,
                beatEnergy = smoothedPulse,
                bass255 = tel.audioFft.bass255,
                pulseIntensity = intensity,
                beatReactive = true,
                isPlaying = isPlaying,
                idleBreath01 = idleBreath,
            )
            holder.glow = ((smoothedPulse * 0.85f + idleBreath * 0.15f) * intensity).coerceIn(0f, 1f)
            delay(if (isPlaying) 33L else 50L)
        }
    }

    return holder
}

private const val STAGE_RECT_EXTERIOR_HALO_AGSL = """
uniform float4 uRect;
uniform float uCornerRadius;
uniform float uMaxExtent;
uniform float uGlowWidth;
uniform float uStrength;
uniform float3 uAccent;
uniform float3 uPrimary;

half4 main(float2 fragCoord) {
    float2 center = 0.5 * (uRect.xy + uRect.zw);
    float2 halfSize = 0.5 * (uRect.zw - uRect.xy);
    float r = min(uCornerRadius, min(halfSize.x, halfSize.y));
    float2 q = abs(fragCoord - center) - (halfSize - r);
    float d = length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;

    if (d <= 0.0 || d >= uMaxExtent) {
        return half4(0.0);
    }

    float t = clamp(d / max(uMaxExtent, 1.0), 0.0, 1.0);
    float expFalloff = exp(-d / max(uGlowWidth, 1.0));
    float invFalloff = 1.0 / (1.0 + 3.2 * t * t);
    float smoothEdge = pow(max(1.0 - t, 0.0001), 2.2);
    float falloff = mix(expFalloff, invFalloff, 0.35) * smoothEdge;

    float2 dir = normalize(fragCoord - center + float2(0.0001));
    float diag = clamp(0.5 + 0.5 * (dir.x * 0.707 + dir.y * 0.707), 0.0, 1.0);
    float3 tint = mix(uAccent, uPrimary, diag * 0.45);
    float3 haloRgb = mix(tint, float3(1.0), 0.16 * (1.0 - t));

    float a = clamp(falloff * uStrength, 0.0, 0.55);
    return half4(half3(haloRgb * a), half(a));
}
"""

private class CachedAndroidHeartPath {
    var width: Float = -1f
    var height: Float = -1f
    var scale: Float = -1f
    var path: AndroidPath? = null

    fun obtain(w: Float, h: Float, scaleFromCenter: Float): AndroidPath {
        val existing = path
        if (existing != null && width == w && height == h && scale == scaleFromCenter) {
            return existing
        }
        val built = StageSceneGeometry.buildHeartPath(w, h, scaleFromCenter = scaleFromCenter).asAndroidPath()
        width = w
        height = h
        scale = scaleFromCenter
        path = built
        return built
    }
}

private class StageRimShaderCache {
    var cx: Float = Float.NaN
    var cy: Float = Float.NaN
    var colorKey: Int = 0
    var shader: SweepGradient? = null
    val matrix: Matrix = Matrix()

    fun obtain(
        cx: Float,
        cy: Float,
        primaryCol: Color,
        accentCol: Color,
        coreWhite: Color,
        styleAlphaMul: Float,
    ): SweepGradient {
        val key = (primaryCol.toArgb() * 31 + accentCol.toArgb()) * 31 +
            coreWhite.toArgb() * 17 + (styleAlphaMul * 100f).toInt()
        val existing = shader
        if (existing != null && this.cx == cx && this.cy == cy && this.colorKey == key) {
            return existing
        }
        fun stopCol(c: Color, baseAlpha: Float): Int =
            c.copy(alpha = (baseAlpha * styleAlphaMul).coerceIn(0f, 1f)).toArgb()

        val trough = stopCol(primaryCol, 0.035f)
        val colors = intArrayOf(
            trough,
            stopCol(primaryCol, 0.30f),
            stopCol(accentCol, 0.65f),
            stopCol(coreWhite, 0.85f),
            stopCol(accentCol, 0.55f),
            stopCol(primaryCol, 0.16f),
            trough,
            trough,
            stopCol(primaryCol, 0.28f),
            stopCol(accentCol, 0.62f),
            stopCol(coreWhite, 0.82f),
            stopCol(accentCol, 0.52f),
            stopCol(primaryCol, 0.15f),
            trough,
            trough,
        )
        val positions = floatArrayOf(
            0.000f, 0.032f, 0.062f, 0.082f, 0.108f, 0.145f, 0.172f,
            0.500f, 0.532f, 0.562f, 0.582f, 0.608f, 0.645f, 0.672f,
            1.000f,
        )
        val built = SweepGradient(cx, cy, colors, positions)
        this.cx = cx
        this.cy = cy
        this.colorKey = key
        this.shader = built
        return built
    }
}

/**
 * Soft exterior-only luminous bloom drawn immediately behind Plane 0 inside a `28.dp` out-of-frame
 * bleed host so `SpaceRenderNode` never hard-chops the outer falloff across `矩形`, `心形`, and `圆形`.
 * Draws nothing when [borderGlowEnabled] is `false`.
 */
@Composable
internal fun StageSceneUnderlayDecor(
    sceneMode: FoliaStageSceneMode,
    palette: CoverFluidPalette,
    isDaylight: Boolean,
    pulseState: StageScenePulseState,
    borderGlowEnabled: Boolean,
    hostZMod: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    if (!borderGlowEnabled) return

    val density = LocalDensity.current
    val rectHaloShader = remember { RuntimeShader(STAGE_RECT_EXTERIOR_HALO_AGSL) }
    val rectHaloBrush = remember(rectHaloShader) { ShaderBrush(rectHaloShader) }
    val heartCache = remember { CachedAndroidHeartPath() }
    val outerWidePaint = remember(density) {
        val blurPx = with(density) { 16.dp.toPx() }.coerceAtLeast(1f)
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.FILL
            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.OUTER)
        }
    }
    val outerTightPaint = remember(density) {
        val blurPx = with(density) { 5.5.dp.toPx() }.coerceAtLeast(1f)
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.FILL
            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.OUTER)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val bleedDp = 28.dp
        val hostW = (maxWidth + bleedDp * 2).coerceAtLeast(1.dp)
        val hostH = (maxHeight + bleedDp * 2).coerceAtLeast(1.dp)

        Box(
            modifier = Modifier
                .outOfFrameStageHost(
                    offsetX = -bleedDp,
                    offsetY = -bleedDp,
                    width = hostW,
                    height = hostH,
                )
                .then(hostZMod),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val bleedPx = bleedDp.toPx()
                val stageW = (size.width - bleedPx * 2f).coerceAtLeast(8f)
                val stageH = (size.height - bleedPx * 2f).coerceAtLeast(8f)
                val beatGlow = pulseState.glow
                val daylightMul = if (isDaylight) 0.78f else 1.0f
                val accentCol = if (isDaylight) palette.inkAccent else palette.accent
                val primaryCol = if (isDaylight) palette.inkSecondary else palette.primary

                when (sceneMode) {
                    FoliaStageSceneMode.NONE -> {
                        rectHaloShader.setFloatUniform("uRect", bleedPx, bleedPx, bleedPx + stageW, bleedPx + stageH)
                        rectHaloShader.setFloatUniform("uCornerRadius", 26.dp.toPx())
                        rectHaloShader.setFloatUniform("uMaxExtent", 26.dp.toPx())
                        rectHaloShader.setFloatUniform("uGlowWidth", (9.5f + beatGlow * 3.5f).dp.toPx())
                        rectHaloShader.setFloatUniform("uStrength", (0.30f + beatGlow * 0.24f) * daylightMul)
                        rectHaloShader.setFloatUniform("uAccent", accentCol.red, accentCol.green, accentCol.blue)
                        rectHaloShader.setFloatUniform("uPrimary", primaryCol.red, primaryCol.green, primaryCol.blue)
                        drawRect(brush = rectHaloBrush)
                    }

                    FoliaStageSceneMode.HEART_PULSE -> {
                        val androidHeart = heartCache.obtain(stageW, stageH, scaleFromCenter = 1f)
                        val bloomTint = lerp(accentCol, primaryCol, 0.28f)
                        outerWidePaint.color = bloomTint
                            .copy(alpha = ((0.30f + beatGlow * 0.24f) * daylightMul).coerceIn(0f, 0.62f))
                            .toArgb()
                        outerTightPaint.color = lerp(accentCol, Color.White, 0.16f)
                            .copy(alpha = ((0.22f + beatGlow * 0.18f) * daylightMul).coerceIn(0f, 0.48f))
                            .toArgb()
                        drawIntoCanvas { canvas ->
                            val nc = canvas.nativeCanvas
                            nc.save()
                            nc.translate(bleedPx, bleedPx)
                            nc.drawPath(androidHeart, outerWidePaint)
                            nc.drawPath(androidHeart, outerTightPaint)
                            nc.restore()
                        }
                    }

                    FoliaStageSceneMode.VINYL_OCULAR -> {
                        val cx = bleedPx + stageW * 0.5f
                        val cy = bleedPx + stageH * 0.5f
                        val r = min(stageW, stageH) * StageSceneGeometry.VINYL_RADIUS_RATIO
                        val bloomTint = lerp(accentCol, primaryCol, 0.28f)
                        outerWidePaint.color = bloomTint
                            .copy(alpha = ((0.30f + beatGlow * 0.24f) * daylightMul).coerceIn(0f, 0.62f))
                            .toArgb()
                        outerTightPaint.color = lerp(accentCol, Color.White, 0.16f)
                            .copy(alpha = ((0.22f + beatGlow * 0.18f) * daylightMul).coerceIn(0f, 0.48f))
                            .toArgb()
                        drawIntoCanvas { canvas ->
                            val nc = canvas.nativeCanvas
                            nc.drawCircle(cx, cy, r, outerWidePaint)
                            nc.drawCircle(cx, cy, r, outerTightPaint)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Silky animated flowing-light contour rim drawn flush on the clipped edge across all 3 scenes
 * (`矩形 / 心形 / 圆形`) using a rotating `SweepGradient` with long quiet troughs and two opposing
 * luminous light arcs. Returns immediately (draws nothing) when [borderGlowEnabled] is `false`.
 */
@Composable
internal fun StageSceneForegroundRim(
    sceneMode: FoliaStageSceneMode,
    palette: CoverFluidPalette,
    isDaylight: Boolean,
    isPlaying: Boolean,
    pulseState: StageScenePulseState,
    borderGlowEnabled: Boolean,
    isSelfBackgroundStyle: Boolean = false,
    hostZMod: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    if (!borderGlowEnabled) return

    val density = LocalDensity.current
    val flowPhaseState = remember { mutableFloatStateOf(0f) }
    val latestPlaying by rememberUpdatedState(isPlaying)
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        var speedDegPerSec = if (latestPlaying) 40f else 10f // 40 deg/s == 9000ms full orbit
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    val targetSpeed = if (latestPlaying) 40f else 10f
                    speedDegPerSec += (targetSpeed - speedDegPerSec) * (1f - exp(-dt / 0.30f))
                    flowPhaseState.floatValue = (flowPhaseState.floatValue + dt * speedDegPerSec) % 360f
                }
                lastNanos = nanos
            }
        }
    }

    val shaderCache = remember { StageRimShaderCache() }
    val heartCache = remember { CachedAndroidHeartPath() }
    val whisperPaint = remember(density) {
        val strokePx = with(density) { 3.5.dp.toPx() }
        val blurPx = with(density) { 3.5.dp.toPx() }.coerceAtLeast(1f)
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeWidth = strokePx
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
        }
    }
    val corePaint = remember(density) {
        val strokePx = with(density) { 1.15.dp.toPx() }
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeWidth = strokePx
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val bleedDp = 12.dp
        val hostW = (maxWidth + bleedDp * 2).coerceAtLeast(1.dp)
        val hostH = (maxHeight + bleedDp * 2).coerceAtLeast(1.dp)

        Box(
            modifier = Modifier
                .outOfFrameStageHost(
                    offsetX = -bleedDp,
                    offsetY = -bleedDp,
                    width = hostW,
                    height = hostH,
                )
                .then(hostZMod),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val bleedPx = bleedDp.toPx()
                val stageW = (size.width - bleedPx * 2f).coerceAtLeast(8f)
                val stageH = (size.height - bleedPx * 2f).coerceAtLeast(8f)
                val cx = bleedPx + stageW * 0.5f
                val cy = bleedPx + stageH * 0.5f
                val insetPx = 0.55.dp.toPx()
                val beatGlow = pulseState.glow
                val flowPhase = flowPhaseState.floatValue

                val styleAlphaMul = if (isSelfBackgroundStyle) 0.50f else 0.85f
                val primaryCol = if (isDaylight) palette.inkSecondary else palette.primary
                val accentCol = if (isDaylight) palette.inkAccent else palette.accent
                val coreWhite = if (isDaylight) lerp(Color.White, palette.inkAccent, 0.14f) else Color.White

                val sweepShader = shaderCache.obtain(
                    cx = cx,
                    cy = cy,
                    primaryCol = primaryCol,
                    accentCol = accentCol,
                    coreWhite = coreWhite,
                    styleAlphaMul = styleAlphaMul,
                )
                shaderCache.matrix.setRotate(flowPhase, cx, cy)
                sweepShader.setLocalMatrix(shaderCache.matrix)

                whisperPaint.shader = sweepShader
                whisperPaint.alpha = ((0.56f + beatGlow * 0.26f).coerceIn(0f, 1f) * 255f).toInt()
                corePaint.shader = sweepShader
                corePaint.alpha = ((0.88f + beatGlow * 0.12f).coerceIn(0f, 1f) * 255f).toInt()

                drawIntoCanvas { canvas ->
                    val nc = canvas.nativeCanvas
                    when (sceneMode) {
                        FoliaStageSceneMode.NONE -> {
                            val cornerPx = (26.dp.toPx() - insetPx).coerceAtLeast(1f)
                            val l = bleedPx + insetPx
                            val t = bleedPx + insetPx
                            val r = bleedPx + stageW - insetPx
                            val b = bleedPx + stageH - insetPx
                            nc.drawRoundRect(l, t, r, b, cornerPx, cornerPx, whisperPaint)
                            nc.drawRoundRect(l, t, r, b, cornerPx, cornerPx, corePaint)
                        }

                        FoliaStageSceneMode.HEART_PULSE -> {
                            val heartScale = 1f - (insetPx * 2f / min(stageW, stageH)).coerceIn(0f, 0.01f)
                            val androidHeart = heartCache.obtain(stageW, stageH, scaleFromCenter = heartScale)
                            nc.save()
                            nc.translate(bleedPx, bleedPx)
                            nc.drawPath(androidHeart, whisperPaint)
                            nc.drawPath(androidHeart, corePaint)
                            nc.restore()
                        }

                        FoliaStageSceneMode.VINYL_OCULAR -> {
                            val radius = (min(stageW, stageH) * StageSceneGeometry.VINYL_RADIUS_RATIO - insetPx)
                                .coerceAtLeast(4f)
                            nc.drawCircle(cx, cy, radius, whisperPaint)
                            nc.drawCircle(cx, cy, radius, corePaint)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Refined, understated 16:9 thumbnail preview for `矩形 / 心形 / 圆形`:
 * - Clean atmospheric shape fill with soft translucent glass edge (no harsh high-contrast white outline)
 * - No synthetic horizontal lyric bar inside the silhouette
 */
@Composable
internal fun StageScenePreviewThumb(
    mode: FoliaStageSceneMode,
    cornerRadius: Dp = 9.dp,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalFoliaChromePalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val bgTop = if (chrome.isDark) Color(0xFF141A28) else Color(0xFF1F2A3E)
    val bgBot = if (chrome.isDark) Color(0xFF0A0E17) else Color(0xFF101828)

    Canvas(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(bgTop, bgBot)), shape),
    ) {
        val w = size.width
        val h = size.height
        if (w < 4f || h < 4f) return@Canvas

        when (mode) {
            FoliaStageSceneMode.NONE -> {
                val padX = w * 0.14f
                val padY = h * 0.17f
                val rectW = w - padX * 2f
                val rectH = h - padY * 2f
                val cr = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0x5A38BDF8), Color(0x4E818CF8), Color(0x3A312E81)),
                        start = Offset(padX, padY),
                        end = Offset(padX + rectW, padY + rectH),
                    ),
                    topLeft = Offset(padX, padY),
                    size = Size(rectW, rectH),
                    cornerRadius = cr,
                )
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0x58E2E8F0), Color(0x3A93C5FD), Color(0x286366F1)),
                        start = Offset(padX, padY),
                        end = Offset(padX + rectW, padY + rectH),
                    ),
                    topLeft = Offset(padX, padY),
                    size = Size(rectW, rectH),
                    cornerRadius = cr,
                    style = Stroke(width = 0.9.dp.toPx()),
                )
            }

            FoliaStageSceneMode.HEART_PULSE -> {
                val heart = StageSceneGeometry.buildHeartPath(w, h, scaleFromCenter = 0.80f)
                drawPath(
                    path = heart,
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xB8F43F5E), Color(0x888B5CF6), Color(0x543B1D5E)),
                        center = Offset(w * 0.48f, h * 0.42f),
                        radius = min(w, h) * 0.50f,
                    ),
                )
                drawPath(
                    path = heart,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0x66FDA4AF), Color(0x42C4B5FD)),
                        start = Offset(w * 0.25f, h * 0.15f),
                        end = Offset(w * 0.75f, h * 0.85f),
                    ),
                    style = Stroke(width = 0.9.dp.toPx(), join = StrokeJoin.Round),
                )
            }

            FoliaStageSceneMode.VINYL_OCULAR -> {
                val cx = w * 0.5f
                val cy = h * 0.5f
                val r = min(w, h) * 0.39f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xB838BDF8), Color(0x8A6366F1), Color(0x541E293B)),
                        center = Offset(cx - r * 0.18f, cy - r * 0.18f),
                        radius = r * 1.15f,
                    ),
                    radius = r,
                    center = Offset(cx, cy),
                )
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0x64BAE6FD), Color(0x3C818CF8)),
                        start = Offset(cx - r, cy - r),
                        end = Offset(cx + r, cy + r),
                    ),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 0.9.dp.toPx()),
                )
            }
        }
    }
}
