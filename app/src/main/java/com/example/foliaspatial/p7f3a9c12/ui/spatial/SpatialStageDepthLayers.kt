package com.example.foliaspatial.p7f3a9c12.ui.spatial

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.foliaspatial.p7f3a9c12.model.AiDualTheme
import com.example.foliaspatial.p7f3a9c12.model.FoliaBackgroundMode
import com.example.foliaspatial.p7f3a9c12.model.FoliaVisualizerMode
import com.example.foliaspatial.p7f3a9c12.model.HanabiColorPreset
import com.example.foliaspatial.p7f3a9c12.model.LatentDisplayMode
import com.example.foliaspatial.p7f3a9c12.model.MonetPortraitStyle
import com.example.foliaspatial.p7f3a9c12.model.NomandEffectMode
import com.example.foliaspatial.p7f3a9c12.model.PlaybackTelemetry
import com.example.foliaspatial.p7f3a9c12.model.ThemePaletteId
import com.example.foliaspatial.p7f3a9c12.player.SpatialPlayerRepository
import com.pico.spatial.ui.foundation.layout.zOffset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

/**
 * 4-stop cover-driven palette used by Layer 0 (AGSL fluid backdrop) and Layer 1 (midground XR decor),
 * extended with Desktop `folia-major v0.8.4` OKLab dual-theme ink tokens (`isDaylight` / `ink*`).
 */
data class CoverFluidPalette(
    val deepBase: Color,
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val isDaylight: Boolean = false,
    val inkPrimary: Color = Color(0xFFF4F4F5),
    val inkSecondary: Color = Color(0xFFA1A1AA),
    val inkAccent: Color = Color(0xFFF5B841),
)

private val CoverPaletteMemoryCache = LruCache<String, CoverFluidPalette>(64)

private fun srgbToLinear(c: Float): Float {
    val v = c.coerceIn(0f, 1f)
    return if (v <= 0.04045f) v / 12.92f else ((v + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()
}

private fun linearToSrgb(c: Float): Float {
    val v = c.coerceIn(0f, 1f)
    return if (v <= 0.0031308f) v * 12.92f else (1.055 * v.toDouble().pow(1.0 / 2.4) - 0.055).toFloat().coerceIn(0f, 1f)
}

private fun signedCbrt(x: Float): Float =
    if (x >= 0f) x.toDouble().pow(1.0 / 3.0).toFloat() else -((-x).toDouble().pow(1.0 / 3.0)).toFloat()

private fun relativeLuminance(color: Color): Float =
    0.2126f * srgbToLinear(color.red) +
        0.7152f * srgbToLinear(color.green) +
        0.0722f * srgbToLinear(color.blue)

private fun wcagContrastRatio(a: Color, b: Color): Float {
    val la = relativeLuminance(a)
    val lb = relativeLuminance(b)
    val hi = maxOf(la, lb)
    val lo = minOf(la, lb)
    return (hi + 0.05f) / (lo + 0.05f)
}

// Björn Ottosson OKLab <-> sRGB exact matrices
private fun srgbToOklab(r: Float, g: Float, b: Float): FloatArray {
    val lr = srgbToLinear(r)
    val lg = srgbToLinear(g)
    val lb = srgbToLinear(b)
    val l = 0.4122214708f * lr + 0.5363325363f * lg + 0.0514459929f * lb
    val m = 0.2119034982f * lr + 0.6806995451f * lg + 0.1073969566f * lb
    val s = 0.0883024619f * lr + 0.2817188376f * lg + 0.6299787005f * lb
    val l_ = signedCbrt(l)
    val m_ = signedCbrt(m)
    val s_ = signedCbrt(s)
    return floatArrayOf(
        0.2104542553f * l_ + 0.7936177850f * m_ - 0.0040720468f * s_,
        1.9779984951f * l_ - 2.4285922050f * m_ + 0.4505937099f * s_,
        0.0259040371f * l_ + 0.7827717662f * m_ - 0.8086757660f * s_,
    )
}

private fun oklabToLinearRgb(okL: Float, okA: Float, okB: Float): FloatArray {
    val l_ = okL + 0.3963377774f * okA + 0.2158037573f * okB
    val m_ = okL - 0.1055613458f * okA - 0.0638541728f * okB
    val s_ = okL - 0.0894841775f * okA - 1.2914855480f * okB
    val l = l_ * l_ * l_
    val m = m_ * m_ * m_
    val s = s_ * s_ * s_
    return floatArrayOf(
        +4.0767416621f * l - 3.3077115913f * m + 0.2309699292f * s,
        -1.2684380046f * l + 2.6097574011f * m - 0.3413193965f * s,
        -0.0041960863f * l - 0.7034186147f * m + 1.7076147010f * s,
    )
}

private fun oklabToOklch(lab: FloatArray): FloatArray {
    val c = kotlin.math.sqrt(lab[1] * lab[1] + lab[2] * lab[2])
    var hDeg = Math.toDegrees(kotlin.math.atan2(lab[2].toDouble(), lab[1].toDouble())).toFloat()
    if (hDeg < 0f) hDeg += 360f
    return floatArrayOf(lab[0], c, hDeg)
}

private fun oklchToColor(okL: Float, okC: Float, hDeg: Float): Color {
    val hRad = Math.toRadians(hDeg.toDouble())
    val cosH = cos(hRad).toFloat()
    val sinH = sin(hRad).toFloat()
    val clampedL = okL.coerceIn(0f, 1f)
    var targetC = okC.coerceAtLeast(0f)

    fun isInGamut(c: Float): Boolean {
        val lin = oklabToLinearRgb(clampedL, c * cosH, c * sinH)
        return lin[0] in 0f..1f && lin[1] in 0f..1f && lin[2] in 0f..1f
    }

    if (!isInGamut(targetC)) {
        var lo = 0f
        var hi = targetC
        for (i in 0 until 10) {
            val mid = (lo + hi) * 0.5f
            if (isInGamut(mid)) lo = mid else hi = mid
        }
        targetC = lo
    }

    val lin = oklabToLinearRgb(clampedL, targetC * cosH, targetC * sinH)
    return Color(
        red = linearToSrgb(lin[0]),
        green = linearToSrgb(lin[1]),
        blue = linearToSrgb(lin[2]),
        alpha = 1f,
    )
}

/**
 * Anti-mud yellow-green hue bend mirroring Desktop `folia-major v0.8.4`:
 * pushes hues in `[78°, 148°]` 75% toward `70°` (warm amber) or `150°` (fresh jade).
 */
private fun antiMudHueBend(hDeg: Float): Float {
    val h = ((hDeg % 360f) + 360f) % 360f
    if (h !in 78f..148f) return h
    val target = if (h < 113f) 70f else 150f
    return h + (target - h) * 0.75f
}

internal fun defaultCoverFluidPalette(
    fallback: ThemePaletteId,
    isDaylight: Boolean = false,
): CoverFluidPalette {
    if (!isDaylight) {
        return CoverFluidPalette(
            deepBase = Color(fallback.deepBgHex),
            primary = Color(fallback.secondaryHex),
            secondary = Color(fallback.accentHex),
            accent = Color(fallback.primaryHex),
            isDaylight = false,
            inkPrimary = Color(fallback.primaryHex),
            inkSecondary = Color(fallback.secondaryHex),
            inkAccent = Color(fallback.accentHex),
        )
    }

    val bg = Color(fallback.lightBgHex)
    val inkP = Color(fallback.lightPrimaryHex)
    val inkS = Color(fallback.lightSecondaryHex)
    val inkA = Color(fallback.lightAccentHex)
    val bgLch = oklabToOklch(srgbToOklab(bg.red, bg.green, bg.blue))
    val secSrc = Color(fallback.secondaryHex)
    val secLch = oklabToOklch(srgbToOklab(secSrc.red, secSrc.green, secSrc.blue))
    val accLch = oklabToOklch(srgbToOklab(inkA.red, inkA.green, inkA.blue))

    val paperPrimary = oklchToColor(
        okL = 0.79f,
        okC = secLch[1].coerceIn(0.025f, 0.095f),
        hDeg = if (secLch[1] > 0.01f) antiMudHueBend(secLch[2]) else bgLch[2],
    )
    val paperSecondary = oklchToColor(
        okL = 0.85f,
        okC = (accLch[1] * 0.62f).coerceIn(0.022f, 0.082f),
        hDeg = if (accLch[1] > 0.01f) antiMudHueBend(accLch[2]) else bgLch[2],
    )
    val paperAccent = oklchToColor(
        okL = 0.68f,
        okC = accLch[1].coerceIn(0.065f, 0.14f),
        hDeg = if (accLch[1] > 0.01f) antiMudHueBend(accLch[2]) else accLch[2],
    )
    return CoverFluidPalette(
        deepBase = bg,
        primary = paperPrimary,
        secondary = paperSecondary,
        accent = paperAccent,
        isDaylight = true,
        inkPrimary = inkP,
        inkSecondary = inkS,
        inkAccent = inkA,
    )
}

/**
 * Pure JVM-testable dominant fluid palette extractor operating on raw ARGB pixel ints.
 * Supports both dark-room mode (`isDaylight = false`) and Desktop `folia-major v0.8.4`
 * OKLab dual-state Xuan-paper mode (`isDaylight = true`) with WCAG contrast guarantees.
 */
internal fun extractCoverFluidPaletteFromArgbPixels(
    pixels: IntArray,
    fallback: ThemePaletteId = ThemePaletteId.AURORA,
    isDaylight: Boolean = false,
): CoverFluidPalette {
    val fb = defaultCoverFluidPalette(fallback, isDaylight = isDaylight)
    if (pixels.isEmpty()) return fb

    var sumR = 0.0
    var sumG = 0.0
    var sumB = 0.0
    var totalW = 0.0

    var warmR = 0.0
    var warmG = 0.0
    var warmB = 0.0
    var warmW = 0.0

    var coolR = 0.0
    var coolG = 0.0
    var coolB = 0.0
    var coolW = 0.0

    var bestSatScore = -1f
    var accentR = fb.accent.red
    var accentG = fb.accent.green
    var accentB = fb.accent.blue

    for (argb in pixels) {
        val alpha = (argb ushr 24) and 0xFF
        if (alpha < 48) continue

        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f

        val maxC = maxOf(r, g, b)
        val minC = minOf(r, g, b)
        val sat = if (maxC > 0.001f) (maxC - minC) / maxC else 0f
        val lum = 0.2126f * r + 0.7152f * g + 0.0722f * b

        val w = 0.25 + sat * 1.85 + (1f - kotlin.math.abs(lum - 0.52f)) * 0.45
        sumR += r * w
        sumG += g * w
        sumB += b * w
        totalW += w

        if (r >= b) {
            warmR += r * w
            warmG += g * w
            warmB += b * w
            warmW += w
        } else {
            coolR += r * w
            coolG += g * w
            coolB += b * w
            coolW += w
        }

        // Prefer vibrant mid-bright hues for accent highlights
        val lumFactor = (1f - kotlin.math.abs(lum - 0.58f) * 1.4f).coerceIn(0.15f, 1f)
        val satScore = sat * lumFactor
        if (satScore > bestSatScore) {
            bestSatScore = satScore
            accentR = r
            accentG = g
            accentB = b
        }
    }

    if (totalW <= 0.001) return fb

    val avgR = (sumR / totalW).toFloat().coerceIn(0f, 1f)
    val avgG = (sumG / totalW).toFloat().coerceIn(0f, 1f)
    val avgB = (sumB / totalW).toFloat().coerceIn(0f, 1f)

    if (isDaylight) {
        val avgLch = oklabToOklch(srgbToOklab(avgR, avgG, avgB))
        val accLch = oklabToOklch(srgbToOklab(accentR, accentG, accentB))
        val warmAvgR = if (warmW > 0.001) (warmR / warmW).toFloat().coerceIn(0f, 1f) else avgR
        val warmAvgG = if (warmW > 0.001) (warmG / warmW).toFloat().coerceIn(0f, 1f) else avgG
        val warmAvgB = if (warmW > 0.001) (warmB / warmW).toFloat().coerceIn(0f, 1f) else avgB
        val coolAvgR = if (coolW > 0.001) (coolR / coolW).toFloat().coerceIn(0f, 1f) else avgR
        val coolAvgG = if (coolW > 0.001) (coolG / coolW).toFloat().coerceIn(0f, 1f) else avgG
        val coolAvgB = if (coolW > 0.001) (coolB / coolW).toFloat().coerceIn(0f, 1f) else avgB
        val warmLch = oklabToOklch(srgbToOklab(warmAvgR, warmAvgG, warmAvgB))
        val coolLch = oklabToOklch(srgbToOklab(coolAvgR, coolAvgG, coolAvgB))

        val baseHue = when {
            avgLch[1] > 0.015f -> avgLch[2]
            accLch[1] > 0.02f -> accLch[2]
            else -> 65f
        }
        val paperL = (0.942f + (avgLch[0] - 0.5f) * 0.028f).coerceIn(0.90f, 0.965f)
        val paperC = (avgLch[1] * 0.14f).coerceIn(0.005f, 0.019f)
        val paperBase = oklchToColor(okL = paperL, okC = paperC, hDeg = baseHue)

        // Deep inkPrimary: L in [0.10, 0.20], guaranteed WCAG contrast >= 9.0:1 vs paperBase
        var inkPL = 0.155f
        val inkPC = (avgLch[1] * 0.18f).coerceIn(0.006f, 0.028f)
        var inkPrimary = oklchToColor(okL = inkPL, okC = inkPC, hDeg = baseHue)
        while (wcagContrastRatio(inkPrimary, paperBase) < 9.0f && inkPL > 0.10f) {
            inkPL = (inkPL - 0.01f).coerceAtLeast(0.10f)
            inkPrimary = oklchToColor(okL = inkPL, okC = inkPC, hDeg = baseHue)
        }

        // Secondary ink: L in [0.32, 0.46], guaranteed WCAG contrast >= 4.5:1 vs paperBase
        var inkSL = 0.40f
        val inkSC = (avgLch[1] * 0.24f).coerceIn(0.008f, 0.042f)
        var inkSecondary = oklchToColor(okL = inkSL, okC = inkSC, hDeg = baseHue)
        while (wcagContrastRatio(inkSecondary, paperBase) < 4.5f && inkSL > 0.32f) {
            inkSL = (inkSL - 0.015f).coerceAtLeast(0.32f)
            inkSecondary = oklchToColor(okL = inkSL, okC = inkSC, hDeg = baseHue)
        }

        // OKLCH inkAccent: L in [0.52, 0.60], C in [0.08, 0.15], anti-mud bend, WCAG >= 3.2:1 vs paperBase
        val rawAccentHue = when {
            bestSatScore > 0.10f && accLch[1] > 0.025f -> accLch[2]
            avgLch[1] > 0.02f -> avgLch[2]
            else -> 32f
        }
        val bentAccentHue = antiMudHueBend(rawAccentHue)
        var inkAL = 0.56f
        val inkAC = (if (bestSatScore > 0.10f) accLch[1] else avgLch[1]).coerceIn(0.08f, 0.15f)
        var inkAccent = oklchToColor(okL = inkAL, okC = inkAC, hDeg = bentAccentHue)
        while (wcagContrastRatio(inkAccent, paperBase) < 3.2f && inkAL > 0.52f) {
            inkAL = (inkAL - 0.015f).coerceAtLeast(0.52f)
            inkAccent = oklchToColor(okL = inkAL, okC = inkAC, hDeg = bentAccentHue)
        }

        // Harmonious watercolor fluid washes for light paper (never muddy black)
        val pHue = antiMudHueBend(if (warmW > coolW * 0.4f && warmLch[1] > 0.015f) warmLch[2] else baseHue)
        val sHue = antiMudHueBend(if (coolW > 0.001 && coolLch[1] > 0.015f) coolLch[2] else (baseHue + 32f) % 360f)
        val paperPrimary = oklchToColor(
            okL = (0.78f + (warmLch[0] - 0.5f) * 0.06f).coerceIn(0.72f, 0.85f),
            okC = (maxOf(warmLch[1], avgLch[1]) * 0.68f).coerceIn(0.035f, 0.105f),
            hDeg = pHue,
        )
        val paperSecondary = oklchToColor(
            okL = (0.83f + (coolLch[0] - 0.5f) * 0.05f).coerceIn(0.76f, 0.89f),
            okC = (maxOf(coolLch[1], avgLch[1]) * 0.62f).coerceIn(0.030f, 0.092f),
            hDeg = sHue,
        )
        val paperAccent = oklchToColor(
            okL = (inkAL + 0.09f).coerceIn(0.58f, 0.72f),
            okC = inkAC.coerceIn(0.08f, 0.15f),
            hDeg = bentAccentHue,
        )

        return CoverFluidPalette(
            deepBase = paperBase,
            primary = paperPrimary,
            secondary = paperSecondary,
            accent = paperAccent,
            isDaylight = true,
            inkPrimary = inkPrimary,
            inkSecondary = inkSecondary,
            inkAccent = inkAccent,
        )
    }

    val deepBase = Color(
        red = (avgR * 0.16f + 0.025f).coerceIn(0.02f, 0.18f),
        green = (avgG * 0.16f + 0.028f).coerceIn(0.02f, 0.19f),
        blue = (avgB * 0.22f + 0.045f).coerceIn(0.03f, 0.24f),
        alpha = 1f,
    )

    val primary = if (warmW > coolW * 0.45 && warmW > 0.001) {
        Color(
            red = ((warmR / warmW).toFloat() * 0.85f + 0.08f).coerceIn(0f, 1f),
            green = ((warmG / warmW).toFloat() * 0.85f + 0.06f).coerceIn(0f, 1f),
            blue = ((warmB / warmW).toFloat() * 0.85f + 0.08f).coerceIn(0f, 1f),
            alpha = 1f,
        )
    } else {
        Color(
            red = (avgR * 0.88f + 0.05f).coerceIn(0f, 1f),
            green = (avgG * 0.88f + 0.06f).coerceIn(0f, 1f),
            blue = (avgB * 0.92f + 0.09f).coerceIn(0f, 1f),
            alpha = 1f,
        )
    }

    val secondary = if (coolW > 0.001) {
        Color(
            red = ((coolR / coolW).toFloat() * 0.82f + 0.06f).coerceIn(0f, 1f),
            green = ((coolG / coolW).toFloat() * 0.82f + 0.08f).coerceIn(0f, 1f),
            blue = ((coolB / coolW).toFloat() * 0.92f + 0.10f).coerceIn(0f, 1f),
            alpha = 1f,
        )
    } else {
        Color(
            red = (fb.secondary.red * 0.5f + avgR * 0.5f).coerceIn(0f, 1f),
            green = (fb.secondary.green * 0.5f + avgG * 0.5f).coerceIn(0f, 1f),
            blue = (fb.secondary.blue * 0.5f + avgB * 0.5f).coerceIn(0f, 1f),
            alpha = 1f,
        )
    }

    val accent = if (bestSatScore > 0.12f) {
        Color(
            red = (accentR * 0.90f + 0.10f).coerceIn(0f, 1f),
            green = (accentG * 0.90f + 0.10f).coerceIn(0f, 1f),
            blue = (accentB * 0.90f + 0.10f).coerceIn(0f, 1f),
            alpha = 1f,
        )
    } else {
        fb.accent
    }

    return CoverFluidPalette(
        deepBase = deepBase,
        primary = primary,
        secondary = secondary,
        accent = accent,
        isDaylight = false,
        inkPrimary = lerp(Color(0xFFF4F4F5), accent, 0.08f),
        inkSecondary = lerp(Color(0xFFA1A1AA), secondary, 0.22f),
        inkAccent = accent,
    )
}

internal fun parseWebHexColor(hex: String?, fallback: Color): Color {
    val clean = hex?.trim()?.removePrefix("#").orEmpty()
    val expanded = when (clean.length) {
        3 -> "${clean[0]}${clean[0]}${clean[1]}${clean[1]}${clean[2]}${clean[2]}"
        6 -> clean
        else -> return fallback
    }
    val rgb = expanded.toLongOrNull(16) ?: return fallback
    return Color((0xFF000000L or rgb).toInt())
}

/**
 * Converts a generated or imported [AiDualTheme] into the 4-stop [CoverFluidPalette]
 * consumed by Plane 0 (GLSL/AGSL fluid backdrop) and Plane 1 (stereo midground decor).
 */
internal fun aiDualThemeToCoverFluidPalette(
    aiTheme: AiDualTheme,
    isDaylight: Boolean,
): CoverFluidPalette {
    val v = if (isDaylight) aiTheme.light else aiTheme.dark
    val bg = parseWebHexColor(v.backgroundColor, if (isDaylight) Color(0xFFF7F5F0) else Color(0xFF0F172A))
    val primaryInk = parseWebHexColor(v.primaryColor, if (isDaylight) Color(0xFF18212F) else Color(0xFFF8FAFC))
    val secondaryInk = parseWebHexColor(v.secondaryColor, if (isDaylight) Color(0xFF475569) else Color(0xFFCBD5E1))
    val accent = parseWebHexColor(v.accentColor, if (isDaylight) Color(0xFF2563EB) else Color(0xFF7DD3FC))
    return CoverFluidPalette(
        deepBase = bg,
        primary = lerp(bg, secondaryInk, if (isDaylight) 0.28f else 0.54f),
        secondary = lerp(bg, accent, if (isDaylight) 0.24f else 0.60f),
        accent = accent,
        isDaylight = isDaylight,
        inkPrimary = primaryInk,
        inkSecondary = secondaryInk,
        inkAccent = accent,
    )
}

@Composable
fun rememberCoverFluidPalette(
    coverUrl: String?,
    fallback: ThemePaletteId,
    useCoverThemeColors: Boolean = true,
    isDaylight: Boolean = false,
    aiThemeOverride: AiDualTheme? = null,
): CoverFluidPalette {
    val context = LocalContext.current
    val normalizedUrl = remember(coverUrl) { SpatialCoverCache.normalizeUrl(coverUrl) }
    val aiSig = remember(aiThemeOverride, isDaylight) {
        aiThemeOverride?.let {
            val v = if (isDaylight) it.light else it.dark
            "ai:${v.backgroundColor}|${v.primaryColor}|${v.accentColor}|${v.secondaryColor}"
        } ?: "none"
    }
    val cacheKey = remember(normalizedUrl, fallback, isDaylight) {
        "${normalizedUrl ?: "none"}|day=$isDaylight|fb=${fallback.name}"
    }
    var targetPalette by remember(cacheKey, useCoverThemeColors, isDaylight, fallback, aiSig) {
        mutableStateOf(
            when {
                aiThemeOverride != null -> aiDualThemeToCoverFluidPalette(aiThemeOverride, isDaylight = isDaylight)
                !useCoverThemeColors || normalizedUrl == null -> defaultCoverFluidPalette(fallback, isDaylight = isDaylight)
                else -> CoverPaletteMemoryCache.get(cacheKey) ?: defaultCoverFluidPalette(fallback, isDaylight = isDaylight)
            },
        )
    }

    LaunchedEffect(cacheKey, useCoverThemeColors, isDaylight, fallback, aiSig) {
        if (aiThemeOverride != null) {
            targetPalette = aiDualThemeToCoverFluidPalette(aiThemeOverride, isDaylight = isDaylight)
            return@LaunchedEffect
        }
        if (!useCoverThemeColors || normalizedUrl == null) {
            targetPalette = defaultCoverFluidPalette(fallback, isDaylight = isDaylight)
            return@LaunchedEffect
        }
        CoverPaletteMemoryCache.get(cacheKey)?.let {
            targetPalette = it
            return@LaunchedEffect
        }
        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                val imageBitmap = SpatialCoverCache.load(context, normalizedUrl) ?: return@runCatching null
                val srcBmp = imageBitmap.asAndroidBitmap()
                // API 35 SpatialCoverCache prefers Bitmap.Config.HARDWARE; copy to software ARGB_8888 before pixel reads.
                val swBmp = if (srcBmp.config == Bitmap.Config.HARDWARE) {
                    srcBmp.copy(Bitmap.Config.ARGB_8888, false) ?: return@runCatching null
                } else {
                    srcBmp
                }
                val scaled = Bitmap.createScaledBitmap(swBmp, 8, 8, true)
                val pixels = IntArray(64)
                scaled.getPixels(pixels, 0, 8, 0, 0, 8, 8)
                if (scaled !== swBmp) scaled.recycle()
                if (swBmp !== srcBmp) swBmp.recycle()
                extractCoverFluidPaletteFromArgbPixels(pixels, fallback, isDaylight = isDaylight)
            }.getOrNull()
        }
        if (extracted != null) {
            CoverPaletteMemoryCache.put(cacheKey, extracted)
            targetPalette = extracted
        } else {
            targetPalette = defaultCoverFluidPalette(fallback, isDaylight = isDaylight)
        }
    }

    val animSpec = tween<Color>(durationMillis = 680)
    val deepBase by animateColorAsState(targetPalette.deepBase, animSpec, label = "fluidDeep")
    val primary by animateColorAsState(targetPalette.primary, animSpec, label = "fluidPrimary")
    val secondary by animateColorAsState(targetPalette.secondary, animSpec, label = "fluidSecondary")
    val accent by animateColorAsState(targetPalette.accent, animSpec, label = "fluidAccent")
    val inkPrimary by animateColorAsState(targetPalette.inkPrimary, animSpec, label = "fluidInkPrimary")
    val inkSecondary by animateColorAsState(targetPalette.inkSecondary, animSpec, label = "fluidInkSecondary")
    val inkAccent by animateColorAsState(targetPalette.inkAccent, animSpec, label = "fluidInkAccent")
    return CoverFluidPalette(
        deepBase = deepBase,
        primary = primary,
        secondary = secondary,
        accent = accent,
        isDaylight = isDaylight,
        inkPrimary = inkPrimary,
        inkSecondary = inkSecondary,
        inkAccent = inkAccent,
    )
}

private data class BokehMoteSpec(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val speed: Float,
    val phaseOffset: Float,
    val alpha: Float,
)

// 2-pass separable box blur helper for silky impressionist Monet cover backdrops (64x36).
internal fun boxBlurArgbPixels(src: IntArray, width: Int, height: Int, radius: Int = 2): IntArray {
    if (src.size < width * height || width <= 0 || height <= 0 || radius <= 0) return src
    val tmp = IntArray(width * height)
    val out = IntArray(width * height)
    val inv = 1f / (radius * 2 + 1)

    // Horizontal pass
    for (y in 0 until height) {
        val rowOff = y * width
        for (x in 0 until width) {
            var sr = 0
            var sg = 0
            var sb = 0
            for (k in -radius..radius) {
                val sx = (x + k).coerceIn(0, width - 1)
                val p = src[rowOff + sx]
                sr += (p ushr 16) and 0xFF
                sg += (p ushr 8) and 0xFF
                sb += p and 0xFF
            }
            val r = (sr * inv).toInt().coerceIn(0, 255)
            val g = (sg * inv).toInt().coerceIn(0, 255)
            val b = (sb * inv).toInt().coerceIn(0, 255)
            tmp[rowOff + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }

    // Vertical pass
    for (y in 0 until height) {
        for (x in 0 until width) {
            var sr = 0
            var sg = 0
            var sb = 0
            for (k in -radius..radius) {
                val sy = (y + k).coerceIn(0, height - 1)
                val p = tmp[sy * width + x]
                sr += (p ushr 16) and 0xFF
                sg += (p ushr 8) and 0xFF
                sb += p and 0xFF
            }
            val r = (sr * inv).toInt().coerceIn(0, 255)
            val g = (sg * inv).toInt().coerceIn(0, 255)
            val b = (sb * inv).toInt().coerceIn(0, 255)
            out[y * width + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
    return out
}

private const val COVER_SAMPLE_W = 64
private const val COVER_SAMPLE_H = 36
private const val SHARP_COVER_SIZE = 512
private const val BLURRED_COVER_SIZE = 384

private fun createCenterCroppedSquareBitmap(src: Bitmap, targetSize: Int): Bitmap {
    val w = src.width.coerceAtLeast(1)
    val h = src.height.coerceAtLeast(1)
    val side = minOf(w, h)
    val offsetX = (w - side) / 2
    val offsetY = (h - side) / 2
    val out = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(out)
    val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG or android.graphics.Paint.DITHER_FLAG)
    val srcRect = android.graphics.Rect(offsetX, offsetY, offsetX + side, offsetY + side)
    val dstRect = android.graphics.Rect(0, 0, targetSize, targetSize)
    canvas.drawBitmap(src, srcRect, dstRect, paint)
    return out
}

private data class DualResolutionCoverData(
    val blurredPixels: IntArray,
    val blurredBitmap: Bitmap,
    val sharpBitmap: Bitmap,
)

private val BAYER_4X4 = floatArrayOf(
    0f / 16f, 8f / 16f, 2f / 16f, 10f / 16f,
    12f / 16f, 4f / 16f, 14f / 16f, 6f / 16f,
    3f / 16f, 11f / 16f, 1f / 16f, 9f / 16f,
    15f / 16f, 7f / 16f, 13f / 16f, 5f / 16f,
)

private fun fluidHash21(ix: Int, iy: Int): Float {
    var h = ix * 374761393 + iy * 668265263
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return ((h and 0x7FFFFFFF) / 2147483647f)
}

private fun sampleCoverBilinear(
    cover: IntArray,
    coverW: Int,
    coverH: Int,
    u: Float,
    v: Float,
): FloatArray {
    val fx = u.coerceIn(0f, 1f) * (coverW - 1)
    val fy = v.coerceIn(0f, 1f) * (coverH - 1)
    val x0 = floor(fx).toInt().coerceIn(0, coverW - 1)
    val y0 = floor(fy).toInt().coerceIn(0, coverH - 1)
    val x1 = (x0 + 1).coerceAtMost(coverW - 1)
    val y1 = (y0 + 1).coerceAtMost(coverH - 1)
    val tx = fx - x0
    val ty = fy - y0

    val p00 = cover[y0 * coverW + x0]
    val p10 = cover[y0 * coverW + x1]
    val p01 = cover[y1 * coverW + x0]
    val p11 = cover[y1 * coverW + x1]

    fun ch(shift: Int): Float {
        val c00 = ((p00 ushr shift) and 0xFF) / 255f
        val c10 = ((p10 ushr shift) and 0xFF) / 255f
        val c01 = ((p01 ushr shift) and 0xFF) / 255f
        val c11 = ((p11 ushr shift) and 0xFF) / 255f
        val top = c00 + (c10 - c00) * tx
        val bot = c01 + (c11 - c01) * tx
        return top + (bot - top) * ty
    }
    return floatArrayOf(ch(16), ch(8), ch(0))
}

private fun softLightFloat(b: Float, s: Float): Float =
    if (s <= 0.5f) {
        b - (1f - 2f * s) * b * (1f - b)
    } else {
        val d = if (b <= 0.25f) ((16f * b - 12f) * b + 4f) * b else kotlin.math.sqrt(b.coerceAtLeast(0f))
        b + (2f * s - 1f) * (d - b)
    }.coerceIn(0f, 1f)

/**
 * Pure JVM-unit-testable flowing-sand fallback renderer matching `FoliaGlFluidRenderer`
 * (`pow(dist, 3.5)` folded MeshGradient + 5-pass coupled cosine warp + W3C `soft-light`).
 */
internal fun renderFluidBackdropFrameArgb(
    outPixels: IntArray,
    width: Int,
    height: Int,
    mode: FoliaBackgroundMode,
    palette: CoverFluidPalette,
    blurredCover64x36: IntArray?,
    timeSec: Float,
    energy: Float,
    vibrancy: Float,
    latentDisplayMode: LatentDisplayMode = LatentDisplayMode.BOTH,
    coverSampleW: Int = COVER_SAMPLE_W,
    coverSampleH: Int = COVER_SAMPLE_H,
    displayAspect: Float = width.toFloat() / height.toFloat().coerceAtLeast(1f),
    nomandOriginalColors: Boolean = false,
    soraBlank: Boolean = false,
) {
    if (outPixels.size < width * height || width <= 0 || height <= 0) return
    val liveAspect = displayAspect.coerceIn(0.20f, 6.0f)
    val isDaylight = palette.isDaylight

    val dR = palette.deepBase.red
    val dG = palette.deepBase.green
    val dB = palette.deepBase.blue

    val c1R = palette.primary.red
    val c1G = palette.primary.green
    val c1B = palette.primary.blue

    val c2R = palette.secondary.red
    val c2G = palette.secondary.green
    val c2B = palette.secondary.blue

    val c3R = palette.accent.red
    val c3G = palette.accent.green
    val c3B = palette.accent.blue

    val iaR = palette.inkAccent.red
    val iaG = palette.inkAccent.green
    val iaB = palette.inkAccent.blue

    val hasCover = blurredCover64x36 != null &&
        coverSampleW > 0 && coverSampleH > 0 &&
        blurredCover64x36.size >= coverSampleW * coverSampleH
    val e = energy.coerceIn(0f, 1.4f)
    val vib = vibrancy.coerceIn(0.25f, 0.96f)
    val invW = 1f / width.coerceAtLeast(1)
    val invH = 1f / height.coerceAtLeast(1)
    val t = timeSec
    val tMesh = 0.5f * (t + 41.5f)
    val tDither = 0.5f * t

    // High-contrast sand front + back (daylight keeps deepBase paper + mid-tone ink front)
    val fR: Float
    val fG: Float
    val fB: Float
    val bR: Float
    val bG: Float
    val bB: Float
    if (isDaylight) {
        fR = (c1R * 0.56f + iaR * 0.44f).coerceIn(0.28f, 0.72f)
        fG = (c1G * 0.56f + iaG * 0.44f).coerceIn(0.28f, 0.72f)
        fB = (c1B * 0.56f + iaB * 0.44f).coerceIn(0.28f, 0.72f)
        bR = dR
        bG = dG
        bB = dB
    } else {
        val maxA = maxOf(c3R, c3G, c3B, 0.05f)
        val lift = (0.90f / maxA).coerceIn(1.0f, 2.2f)
        fR = (c3R * lift * 0.78f + 0.22f).coerceIn(0f, 1f)
        fG = (c3G * lift * 0.78f + 0.22f).coerceIn(0f, 1f)
        fB = (c3B * lift * 0.78f + 0.22f).coerceIn(0f, 1f)
        bR = (dR * 0.36f).coerceIn(0f, 0.12f)
        bG = (dG * 0.36f).coerceIn(0f, 0.12f)
        bB = (dB * 0.36f).coerceIn(0f, 0.14f)
    }

    // Precompute 6 MeshGradient anchor points
    val ax = FloatArray(6)
    val ay = FloatArray(6)
    val c5Scale = if (isDaylight) 1.0f else 0.88f
    val acR = floatArrayOf(c1R, c2R, c3R, (c1R + c2R) * 0.5f, dR, fR * c5Scale)
    val acG = floatArrayOf(c1G, c2G, c3G, (c1G + c2G) * 0.5f, dG, fG * c5Scale)
    val acB = floatArrayOf(c1B, c2B, c3B, (c1B + c2B) * 0.5f, dB, fB * c5Scale)
    for (i in 0 until 6) {
        val fi = i.toFloat()
        val a = fi * 0.37f
        val bF = 0.6f + ((fi / 3f) - floor(fi / 3f)) * 0.9f
        val cF = 0.8f + (((fi + 1f) / 4f) - floor((fi + 1f) / 4f))
        ax[i] = 0.5f + 0.5f * sin(tMesh * bF + a)
        ay[i] = 0.5f + 0.5f * cos(tMesh * cF + a * 1.5f)
    }

    val overlayOpacity = (1f - vib * 0.78f).coerceIn(0.12f, 0.38f)
    val ditherOpacity = (0.68f + e * 0.18f).coerceIn(0.55f, 0.95f)
    val distortion = 0.80f + e * 0.45f

    for (y in 0 until height) {
        val v = (y + 0.5f) * invH
        val rowOff = y * width

        for (x in 0 until width) {
            val u = (x + 0.5f) * invW
            var r: Float
            var g: Float
            var b: Float

            when (mode) {
                FoliaBackgroundMode.LATENT -> {
                    // Folded MeshGradient (pow(dist, 3.5))
                    var mr = dR
                    var mg = dG
                    var mb = dB
                    if (latentDisplayMode != LatentDisplayMode.DITHERING) {
                        var mu = u
                        var mv = v
                        val dx = u - 0.5f
                        val dy = v - 0.5f
                        val rad = kotlin.math.sqrt(dx * dx + dy * dy).coerceIn(0f, 1f)
                        val center = 1f - rad * rad * (3f - 2f * rad)
                        for (i in 1..2) {
                            val fi = i.toFloat()
                            val sv = mv.coerceIn(0f, 1f)
                            val su = mu.coerceIn(0f, 1f)
                            val smy = sv * sv * (3f - 2f * sv)
                            val smx = su * su * (3f - 2f * su)
                            mu += distortion * center / fi * sin(tMesh + fi * 0.4f * smy) * cos(0.2f * tMesh + fi * 2.4f * smy)
                            mv += distortion * center / fi * cos(tMesh + fi * 2.0f * smx)
                        }
                        var totalW = 0f
                        var sumR = 0f
                        var sumG = 0f
                        var sumB = 0f
                        for (i in 0 until 6) {
                            val px = mu - ax[i]
                            val py = mv - ay[i]
                            val dist = kotlin.math.sqrt(px * px + py * py)
                            val w = 1f / (dist.toDouble().pow(3.5).toFloat() + 1e-3f)
                            sumR += acR[i] * w
                            sumG += acG[i] * w
                            sumB += acB[i] * w
                            totalW += w
                        }
                        val invTot = 1f / totalW.coerceAtLeast(1e-4f)
                        mr = (sumR * invTot).coerceIn(0f, 1f)
                        mg = (sumG * invTot).coerceIn(0f, 1f)
                        mb = (sumB * invTot).coerceIn(0f, 1f)
                    }

                    if (latentDisplayMode == LatentDisplayMode.MESH) {
                        r = mr
                        g = mg
                        b = mb
                    } else {
                        // 5-pass coupled cosine warp + 0.15 / |sin| caustic sand veins + Bayer4x4
                        var su = (u - 0.5f) * 3.84f
                        var sv = (v - 0.5f) * 2.16f
                        for (i in 1..5) {
                            val fi = i.toFloat()
                            su += 0.6f / fi * cos(fi * 2.5f * sv + tDither)
                            sv += 0.6f / fi * cos(fi * 1.5f * su + tDither)
                        }
                        val rawVein = 0.15f / kotlin.math.abs(sin(tDither - sv - su)).coerceAtLeast(0.001f)
                        val st = ((rawVein - 0.02f) / 0.98f).coerceIn(0f, 1f)
                        val shape = st * st * (3f - 2f * st)
                        val bayer = BAYER_4X4[((y and 3) shl 2) or (x and 3)] - 0.5f
                        val res = if (shape + bayer >= 0.5f) 1f else 0f
                        val dr = bR + (fR - bR) * res
                        val dg = bG + (fG - bG) * res
                        val db = bB + (fB - bB) * res
                        if (latentDisplayMode == LatentDisplayMode.DITHERING) {
                            r = dr
                            g = dg
                            b = db
                        } else {
                            r = mr + (softLightFloat(mr, dr) - mr) * ditherOpacity
                            g = mg + (softLightFloat(mg, dg) - mg) * ditherOpacity
                            b = mb + (softLightFloat(mb, db) - mb) * ditherOpacity
                        }
                    }
                }

                FoliaBackgroundMode.MONET -> {
                    val cu = if (liveAspect > 1f) u else (u - 0.5f) * liveAspect + 0.5f
                    val cv = if (liveAspect > 1f) (v - 0.5f) / liveAspect + 0.5f else v
                    val su = (cu + sin(v * 4.4f + t * 0.42f) * 0.07f + cos(u * 3.1f - t * 0.35f) * 0.035f).coerceIn(0f, 1f)
                    val sv = (cv + cos(u * 4.1f - t * 0.38f) * 0.07f).coerceIn(0f, 1f)
                    val streak = 0.5f + 0.5f * sin(u * 5.2f + v * 3.4f + sin(v * 6.0f - t * 0.5f) * 0.7f + t * 0.45f)
                    if (hasCover) {
                        val cov = sampleCoverBilinear(blurredCover64x36!!, coverSampleW, coverSampleH, su, sv)
                        val luma = 0.2126f * cov[0] + 0.7152f * cov[1] + 0.0722f * cov[2]
                        val satBoost = if (isDaylight) 1.12f else 1.34f
                        val scale = if (isDaylight) 1.0f else 0.92f
                        r = (luma + (cov[0] - luma) * satBoost).coerceIn(0f, 1f) * scale
                        g = (luma + (cov[1] - luma) * satBoost).coerceIn(0f, 1f) * scale
                        b = (luma + (cov[2] - luma) * satBoost).coerceIn(0f, 1f) * scale
                        if (isDaylight) {
                            r += (dR - r) * 0.28f
                            g += (dG - g) * 0.28f
                            b += (dB - b) * 0.28f
                        }
                    } else {
                        r = dR + (c1R - dR) * streak * 0.74f
                        g = dG + (c1G - dG) * streak * 0.74f
                        b = dB + (c1B - dB) * streak * 0.74f
                    }
                    val wash1 = streak * 0.28f
                    r += (c1R - r) * wash1
                    g += (c1G - g) * wash1
                    b += (c1B - b) * wash1
                    val wash2 = (1f - streak) * 0.22f
                    r += (c2R - r) * wash2
                    g += (c2G - g) * wash2
                    b += (c2B - b) * wash2
                    val streakGain = if (isDaylight) 0.035f + e * 0.02f else 0.12f + e * 0.06f
                    r += c3R * (streak * streak) * streakGain
                    g += c3G * (streak * streak) * streakGain
                    b += c3B * (streak * streak) * streakGain
                }

                FoliaBackgroundMode.NOMAND -> {
                    // Authentic 4x4 Bayer ordered-dithered album cover artwork (with daylight inversion & original color toggle)
                    val cellStep = 2
                    val bx = x / cellStep
                    val by = y / cellStep
                    val bu = (bx * cellStep + 0.5f) * invW
                    val bv = (by * cellStep + 0.5f) * invH
                    val bayer = BAYER_4X4[((by and 3) shl 2) or (bx and 3)]
                    val drift = sin(bv * 3.2f + t * 0.45f) * 0.015f
                    val cu = if (liveAspect > 1f) bu else (bu - 0.5f) * liveAspect + 0.5f
                    val cv = if (liveAspect > 1f) (bv - 0.5f) / liveAspect + 0.5f else bv
                    if (hasCover) {
                        val cov = sampleCoverBilinear(blurredCover64x36!!, coverSampleW, coverSampleH, (cu + drift).coerceIn(0f, 1f), cv.coerceIn(0f, 1f))
                        val luma = (0.2126f * cov[0] + 0.7152f * cov[1] + 0.0722f * cov[2] + e * 0.06f).coerceIn(0f, 1f)
                        if (isDaylight) {
                            val printInk = luma <= bayer * 0.85f + 0.08f
                            if (printInk) {
                                r = if (nomandOriginalColors) cov[0] * 0.90f else iaR * 0.76f + palette.inkPrimary.red * 0.24f
                                g = if (nomandOriginalColors) cov[1] * 0.90f else iaG * 0.76f + palette.inkPrimary.green * 0.24f
                                b = if (nomandOriginalColors) cov[2] * 0.90f else iaB * 0.76f + palette.inkPrimary.blue * 0.24f
                            } else {
                                r = dR
                                g = dG
                                b = dB
                            }
                        } else {
                            if (luma > bayer * 0.85f + 0.08f) {
                                r = if (nomandOriginalColors) cov[0] else cov[0] * 0.62f + c3R * 0.38f
                                g = if (nomandOriginalColors) cov[1] else cov[1] * 0.62f + c3G * 0.38f
                                b = if (nomandOriginalColors) cov[2] else cov[2] * 0.62f + c3B * 0.38f
                            } else {
                                r = dR * 0.78f + cov[0] * 0.22f
                                g = dG * 0.78f + cov[1] * 0.22f
                                b = dB * 0.78f + cov[2] * 0.22f
                            }
                        }
                    } else {
                        val field = ((bu * 0.6f + bv * 0.4f + sin(t * 0.35f) * 0.18f)).coerceIn(0f, 1f)
                        if (isDaylight) {
                            if (field <= bayer * 0.85f + 0.08f) {
                                r = iaR * 0.76f + palette.inkPrimary.red * 0.24f
                                g = iaG * 0.76f + palette.inkPrimary.green * 0.24f
                                b = iaB * 0.76f + palette.inkPrimary.blue * 0.24f
                            } else {
                                r = dR
                                g = dG
                                b = dB
                            }
                        } else if (field > bayer * 0.85f + 0.08f) {
                            r = c1R * 0.65f + c3R * 0.35f
                            g = c1G * 0.65f + c3G * 0.35f
                            b = c1B * 0.65f + c3B * 0.35f
                        } else {
                            r = dR * 0.82f + c2R * 0.18f
                            g = dG * 0.82f + c2G * 0.18f
                            b = dB * 0.82f + c2B * 0.18f
                        }
                    }
                }

                FoliaBackgroundMode.SORA -> {
                    if (soraBlank || isDaylight) {
                        r = dR
                        g = dG
                        b = dB
                    } else {
                        // Authentic cosmic starry night (星空 / Sora) with cover-tinted nebula wisps
                        val skyT = v.coerceIn(0f, 1f)
                        val zenithR = 0.03f + dR * 0.45f
                        val zenithG = 0.05f + dG * 0.55f
                        val zenithB = 0.12f + c2B * 0.32f
                        val horizonR = 0.10f + c1R * 0.38f
                        val horizonG = 0.14f + c2G * 0.36f
                        val horizonB = 0.26f + c2B * 0.42f
                        r = zenithR + (horizonR - zenithR) * skyT
                        g = zenithG + (horizonG - zenithG) * skyT
                        b = zenithB + (horizonB - zenithB) * skyT

                        val neb1 = 0.5f + 0.5f * sin(u * 4.6f + sin(v * 3.8f + t * 0.22f) * 0.85f + t * 0.18f)
                        val neb2 = 0.5f + 0.5f * cos(u * 3.4f - v * 5.0f - t * 0.15f)
                        val nebMask = (neb1 * neb2).coerceIn(0f, 1f)
                        val band = exp(-((v - 0.52f) * 2.5f) * ((v - 0.52f) * 2.5f))
                        r += c3R * nebMask * band * (0.36f + e * 0.12f)
                        g += c2G * nebMask * band * (0.34f + e * 0.10f)
                        b += (c2B * 0.65f + c3B * 0.35f) * nebMask * (0.38f + e * 0.12f)
                    }
                }

                FoliaBackgroundMode.COMMON -> {
                    val comC1x = -0.34f + sin(t * 0.26f) * 0.26f
                    val comC1y = -0.14f + cos(t * 0.21f) * 0.18f
                    val comC2x = 0.36f + cos(t * 0.23f) * 0.24f
                    val comC2y = 0.18f + sin(t * 0.25f) * 0.18f
                    val px = (u - 0.5f) * (width.toFloat() / height.toFloat().coerceAtLeast(1f))
                    val py = v - 0.5f
                    val d1 = (px - comC1x) * (px - comC1x) + (py - comC1y) * (py - comC1y)
                    val d2 = (px - comC2x) * (px - comC2x) + (py - comC2y) * (py - comC2y)
                    val dc = px * px + (py + 0.03f) * (py + 0.03f)
                    val bloomScale = if (isDaylight) 0.62f else 1.0f
                    val h1 = exp(-d1 * 2.4f) * (0.78f + e * 0.10f) * bloomScale
                    val h2 = exp(-d2 * 2.6f) * (0.74f + e * 0.08f) * bloomScale
                    val hc = exp(-dc * 4.2f) * (0.30f + e * 0.10f) * bloomScale
                    r = dR + (c1R - dR) * h1
                    g = dG + (c1G - dG) * h1
                    b = dB + (c1B - dB) * h1
                    r += (c2R - r) * h2
                    g += (c2G - g) * h2
                    b += (c2B - b) * h2
                    r += c3R * hc
                    g += c3G * hc
                    b += c3B * hc
                }
            }

            // Soft readability veil (blends toward paper deepBase in daylight, subtle dim in dark)
            if (isDaylight) {
                val veil = when (mode) {
                    FoliaBackgroundMode.NOMAND -> (0.22f + overlayOpacity * 0.42f).coerceIn(0.22f, 0.38f)
                    FoliaBackgroundMode.SORA -> 0f
                    else -> (overlayOpacity * 0.52f).coerceIn(0f, 0.24f)
                }
                r = (r + (dR - r) * veil).coerceIn(0f, 1f)
                g = (g + (dG - g) * veil).coerceIn(0f, 1f)
                b = (b + (dB - b) * veil).coerceIn(0f, 1f)
            } else {
                val dim = (overlayOpacity * 0.65f).coerceIn(0f, 0.35f)
                r = (r * (1f - dim) + dR * dim * 0.45f).coerceIn(0f, 1f)
                g = (g * (1f - dim) + dG * dim * 0.45f).coerceIn(0f, 1f)
                b = (b * (1f - dim) + dB * dim * 0.45f).coerceIn(0f, 1f)
            }

            val ri = (r * 255f + 0.5f).toInt().coerceIn(0, 255)
            val gi = (g * 255f + 0.5f).toInt().coerceIn(0, 255)
            val bi = (b * 255f + 0.5f).toInt().coerceIn(0, 255)
            outPixels[rowOff + x] = (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi
        }
    }
}

private fun soraHash2(px: Double, py: Double): Float {
    val v = sin(px * 127.1 + py * 311.7) * 43758.5453123
    return (v - floor(v)).toFloat()
}

private fun fractPos(x: Float): Float = x - floor(x)

/**
 * Verbatim port of Desktop `folia-major v0.8.4` `SoraBackground` (`Xd / Zd` shader) particle spec.
 */
private data class SoraParticleSpec(
    val speedRand: Float,
    val sizeRand: Float,
    val yRand: Float,
    val xRand: Float,
    val blinkRand: Float,
    val isAccent: Boolean,
)

private val SoraParticles: List<SoraParticleSpec> = List(150) { i ->
    val seed = i * 123.456
    SoraParticleSpec(
        speedRand = soraHash2(seed, 1.1),
        sizeRand = soraHash2(seed, 2.2),
        yRand = soraHash2(seed, 3.3),
        xRand = soraHash2(seed, 4.4),
        blinkRand = soraHash2(seed, 5.5),
        isAccent = soraHash2(seed, 6.6) > 0.90f,
    )
}

private enum class CommonShapeKind { CIRCLE, SQUARE, TRIANGLE, CROSS }

private data class CommonShapeSpec(
    val kind: CommonShapeKind,
    val xFrac: Float,
    val yFrac: Float,
    val sizeDp: Float,
    val durationSec: Float,
    val delaySec: Float,
    val opacity: Float,
    val reverse: Boolean,
    val filled: Boolean,
    val initialRotationDeg: Float,
    val bandIndex: Int,
)

private val CommonShapes: List<CommonShapeSpec> = List(15) { i ->
    val rKind = fluidHash21(i + 11, 47)
    val kind = when {
        rKind < 0.25f -> CommonShapeKind.CIRCLE
        rKind < 0.50f -> CommonShapeKind.SQUARE
        rKind < 0.75f -> CommonShapeKind.TRIANGLE
        else -> CommonShapeKind.CROSS
    }
    CommonShapeSpec(
        kind = kind,
        xFrac = 0.06f + fluidHash21(i + 23, 89) * 0.88f,
        yFrac = 0.08f + fluidHash21(i + 37, 151) * 0.84f,
        sizeDp = 25f + fluidHash21(i + 53, 211) * 60f,
        durationSec = 30f + fluidHash21(i + 71, 263) * 30f,
        delaySec = fluidHash21(i + 83, 307) * 5f,
        opacity = 0.11f + fluidHash21(i + 97, 353) * 0.08f,
        reverse = fluidHash21(i + 109, 397) > 0.5f,
        filled = fluidHash21(i + 127, 443) < 0.30f,
        initialRotationDeg = fluidHash21(i + 139, 491) * 360f,
        bandIndex = i % 5, // 0=bass, 1=lowMid, 2=mid, 3=vocal, 4=treble
    )
}

private data class CommonParticleSpec(
    val sizeDp: Float,
    val xFrac: Float,
    val yFrac: Float,
    val peakOpacity: Float,
    val durationSec: Float,
    val delaySec: Float,
)

private val CommonRisingParticles: List<CommonParticleSpec> = List(20) { i ->
    CommonParticleSpec(
        sizeDp = 1.0f + fluidHash21(i + 19, 521) * 2.2f,
        xFrac = 0.03f + fluidHash21(i + 41, 569) * 0.94f,
        yFrac = 0.10f + fluidHash21(i + 67, 613) * 0.86f,
        peakOpacity = 0.10f + fluidHash21(i + 79, 659) * 0.22f,
        durationSec = 15f + fluidHash21(i + 101, 709) * 20f,
        delaySec = fluidHash21(i + 113, 757) * 10f,
    )
}

/**
 * Plane 0 (`z = 0.dp`): Hybrid `#Uni-Render#`-native dynamic backdrop:
 * - Optical/pixel shaders (`LATENT`, `MONET`, `NOMAND`) use EGL14 + GLES30 (`1152×648` ping-pong Bitmap)
 *   fed by a dual-resolution cover pipeline (`384×384` gentle 2-pass blurred + `512×512` sharp center-cropped).
 * - Vector/particle backgrounds (`SORA`, `COMMON`) render directly at full DPI on Compose `Canvas`
 *   with zero GL readback and zero Compose recomposition.
 */
@Composable
fun NativeCoverFluidBackdrop(
    palette: CoverFluidPalette,
    coverUrl: String?,
    backgroundMode: FoliaBackgroundMode,
    vibrancy: Float,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    latentDisplayMode: LatentDisplayMode = LatentDisplayMode.BOTH,
    nomandEffectMode: NomandEffectMode = NomandEffectMode.DITHERING,
    nomandOriginalColors: Boolean = false,
    soraBlank: Boolean = false,
    paused: Boolean = false,
    heavyForegroundShader: Boolean = false,
    stereo3dBackdrop: Boolean = false,
    stereoDepthDp: Float = 0f,
) {
    val context = LocalContext.current
    val normalizedUrl = remember(coverUrl) { SpatialCoverCache.normalizeUrl(coverUrl) }
    var blurredCoverPixels by remember { mutableStateOf<IntArray?>(null) }
    var blurredCoverBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var sharpCoverBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var coverVersion by remember { mutableIntStateOf(0) }
    var sharpCoverVersion by remember { mutableIntStateOf(0) }

    val bufW = 1152
    val bufH = 648
    val pingPongBitmaps = remember {
        arrayOf(
            Bitmap.createBitmap(bufW, bufH, Bitmap.Config.ARGB_8888),
            Bitmap.createBitmap(bufW, bufH, Bitmap.Config.ARGB_8888),
        )
    }
    val pingPongImages = remember {
        arrayOf(
            pingPongBitmaps[0].asImageBitmap(),
            pingPongBitmaps[1].asImageBitmap(),
        )
    }
    // Single pre-allocated hold frame for smooth GL-to-GL background mode cross-dissolves
    val holdBitmap = remember { Bitmap.createBitmap(bufW, bufH, Bitmap.Config.ARGB_8888) }
    val holdImage = remember { holdBitmap.asImageBitmap() }
    val holdAlphaState = remember { mutableFloatStateOf(0f) }
    var hasRenderedGlFrame by remember { mutableStateOf(false) }
    val glResources = remember {
        val executor = Executors.newSingleThreadExecutor { r ->
            Thread(r, "FoliaGlFluidThread").apply { isDaemon = true }
        }
        val dispatcher = executor.asCoroutineDispatcher()
        val renderer = FoliaGlFluidRenderer(bufW, bufH)
        Triple(executor, dispatcher, renderer)
    }

    // Track current bitmaps in refs so old bitmaps are safely recycled on the FIFO GL executor after swap
    val latestCoverBmpState = rememberUpdatedState(blurredCoverBitmap)
    val latestSharpBmpState = rememberUpdatedState(sharpCoverBitmap)

    fun scheduleSafeRecycle(bitmap: Bitmap?) {
        if (bitmap == null || bitmap.isRecycled) return
        val (executor, _, _) = glResources
        runCatching {
            executor.execute {
                if (!bitmap.isRecycled) bitmap.recycle()
            }
        }
    }

    DisposableEffect(glResources) {
        onDispose {
            val (executor, _, renderer) = glResources
            val bToRecycle = latestCoverBmpState.value
            val sToRecycle = latestSharpBmpState.value
            runCatching {
                executor.execute {
                    renderer.release()
                    if (bToRecycle != null && !bToRecycle.isRecycled) bToRecycle.recycle()
                    if (sToRecycle != null && !sToRecycle.isRecycled) sToRecycle.recycle()
                }
                executor.shutdown()
            }
        }
    }

    LaunchedEffect(normalizedUrl) {
        val oldBlurred = blurredCoverBitmap
        val oldSharp = sharpCoverBitmap
        if (normalizedUrl == null) {
            blurredCoverPixels = null
            blurredCoverBitmap = null
            sharpCoverBitmap = null
            coverVersion++
            sharpCoverVersion++
            scheduleSafeRecycle(oldBlurred)
            scheduleSafeRecycle(oldSharp)
            return@LaunchedEffect
        }
        val sampled = withContext(Dispatchers.IO) {
            runCatching {
                val rawSwBmp = SpatialCoverCache.getSoftwareMemory(normalizedUrl)?.takeIf { !it.isRecycled }
                    ?: SpatialCoverCache.loadSoftwareBitmap(context, normalizedUrl)?.takeIf { !it.isRecycled }
                    ?: return@runCatching null
                val srcSw = if (rawSwBmp.config == Bitmap.Config.HARDWARE) {
                    rawSwBmp.copy(Bitmap.Config.ARGB_8888, false) ?: return@runCatching null
                } else {
                    rawSwBmp
                }
                val sharpBmp = createCenterCroppedSquareBitmap(srcSw, SHARP_COVER_SIZE)
                val blurBaseBmp = createCenterCroppedSquareBitmap(sharpBmp, BLURRED_COVER_SIZE)
                val raw = IntArray(BLURRED_COVER_SIZE * BLURRED_COVER_SIZE)
                blurBaseBmp.getPixels(raw, 0, BLURRED_COVER_SIZE, 0, 0, BLURRED_COVER_SIZE, BLURRED_COVER_SIZE)
                blurBaseBmp.recycle()
                if (srcSw !== rawSwBmp && !srcSw.isRecycled) srcSw.recycle()

                // Light 2-pass separable box blur (radii 3, 2) on 384×384 matching Desktop Monet soft-focus blur(8px)
                val blurredPass1 = boxBlurArgbPixels(raw, BLURRED_COVER_SIZE, BLURRED_COVER_SIZE, radius = 3)
                val blurred = boxBlurArgbPixels(blurredPass1, BLURRED_COVER_SIZE, BLURRED_COVER_SIZE, radius = 2)
                val blurredBmp = Bitmap.createBitmap(BLURRED_COVER_SIZE, BLURRED_COVER_SIZE, Bitmap.Config.ARGB_8888)
                blurredBmp.setPixels(blurred, 0, BLURRED_COVER_SIZE, 0, 0, BLURRED_COVER_SIZE, BLURRED_COVER_SIZE)
                DualResolutionCoverData(
                    blurredPixels = blurred,
                    blurredBitmap = blurredBmp,
                    sharpBitmap = sharpBmp,
                )
            }.getOrNull()
        }
        blurredCoverPixels = sampled?.blurredPixels
        blurredCoverBitmap = sampled?.blurredBitmap
        sharpCoverBitmap = sampled?.sharpBitmap
        coverVersion++
        sharpCoverVersion++
        if (oldBlurred !== sampled?.blurredBitmap) scheduleSafeRecycle(oldBlurred)
        if (oldSharp !== sampled?.sharpBitmap) scheduleSafeRecycle(oldSharp)
    }

    val fallbackW = 192
    val fallbackH = 108
    val fallbackPixels = remember { IntArray(fallbackW * fallbackH) }
    val fallbackBitmap = remember { Bitmap.createBitmap(fallbackW, fallbackH, Bitmap.Config.ARGB_8888) }
    val fallbackImage = remember { fallbackBitmap.asImageBitmap() }
    var useFallback by remember { mutableStateOf(false) }

    var activeSlot by remember { mutableIntStateOf(0) }
    val frameTimeState = remember { mutableFloatStateOf(1.4f) }
    val smoothedBandsState = remember { FloatArray(5) { 28f } }
    val smoothedEnergyState = remember { mutableFloatStateOf(0.16f) }
    val displayAspectBits = remember { java.util.concurrent.atomic.AtomicInteger(java.lang.Float.floatToIntBits(1272f / 634f)) }

    val latestPalette by rememberUpdatedState(palette)
    val latestCover by rememberUpdatedState(blurredCoverPixels)
    val latestCoverBmp by rememberUpdatedState(blurredCoverBitmap)
    val latestCoverVer by rememberUpdatedState(coverVersion)
    val latestSharpBmp by rememberUpdatedState(sharpCoverBitmap)
    val latestSharpVer by rememberUpdatedState(sharpCoverVersion)
    val latestMode by rememberUpdatedState(backgroundMode)
    val latestLatentDisplay by rememberUpdatedState(latentDisplayMode)
    val latestNomandEffect by rememberUpdatedState(nomandEffectMode)
    val latestNomandOriginal by rememberUpdatedState(nomandOriginalColors)
    val latestSoraBlank by rememberUpdatedState(soraBlank)
    val latestVibrancy by rememberUpdatedState(vibrancy)
    val latestPlaying by rememberUpdatedState(isPlaying)
    val latestHeavyForeground by rememberUpdatedState(heavyForegroundShader)
    val latestStereoDepth by rememberUpdatedState(stereoDepthDp)

    val isCanvasFastPath = backgroundMode == FoliaBackgroundMode.SORA ||
        backgroundMode == FoliaBackgroundMode.COMMON

    // Fast-path continuous clock + asymmetric FFT smoothing for full-DPI SORA / COMMON (zero recomposition)
    LaunchedEffect(isCanvasFastPath, backgroundMode, paused) {
        if (!isCanvasFastPath || paused) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dtSec = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    val fft = SpatialPlayerRepository.telemetry.value.audioFft
                    val playing = latestPlaying
                    val targets = floatArrayOf(
                        if (playing) fft.bass255 else 10f,
                        if (playing) fft.lowMid255 else 10f,
                        if (playing) fft.mid255 else 10f,
                        if (playing) fft.vocal255 else 10f,
                        if (playing) fft.treble255 else 10f,
                    )
                    for (b in 0 until 5) {
                        val cur = smoothedBandsState[b]
                        val tgt = targets[b].coerceIn(0f, 255f)
                        val k = if (tgt > cur) 0.42f else 0.14f
                        smoothedBandsState[b] = cur + (tgt - cur) * k
                    }
                    val targetE = if (playing) (fft.audioPower255 / 255f).coerceIn(0f, 1f) else 0.04f
                    val curE = smoothedEnergyState.floatValue
                    val eK = if (targetE > curE) 0.42f else 0.14f
                    smoothedEnergyState.floatValue = curE + (targetE - curE) * eK

                    val speed = if (playing) {
                        if (latestMode == FoliaBackgroundMode.SORA) 1.0f + smoothedEnergyState.floatValue * 0.25f else 1.0f
                    } else {
                        0.18f
                    }
                    var nextT = frameTimeState.floatValue + dtSec * speed
                    if (nextT > 10_000f) nextT -= 10_000f
                    frameTimeState.floatValue = nextT
                }
                lastNanos = nanos
            }
        }
    }

    // Smooth GL-to-GL background mode cross-dissolve snapshot
    var lastGlKey by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(backgroundMode, latentDisplayMode, nomandEffectMode, nomandOriginalColors, palette.isDaylight, isCanvasFastPath) {
        val key = "${backgroundMode.name}|${latentDisplayMode.name}|${nomandEffectMode.name}|orig=$nomandOriginalColors|day=${palette.isDaylight}"
        if (!isCanvasFastPath && hasRenderedGlFrame && lastGlKey != null && lastGlKey != key) {
            runCatching {
                android.graphics.Canvas(holdBitmap).drawBitmap(pingPongBitmaps[activeSlot], 0f, 0f, null)
                holdAlphaState.floatValue = 1f
            }
            lastGlKey = key
            var startNs = 0L
            val durNs = 280_000_000L
            while (true) {
                val done = withFrameNanos { nowNs ->
                    if (startNs == 0L) startNs = nowNs
                    val t = ((nowNs - startNs).toFloat() / durNs).coerceIn(0f, 1f)
                    holdAlphaState.floatValue = 1f - t * t * (3f - 2f * t)
                    t >= 1f
                }
                if (done) break
            }
            holdAlphaState.floatValue = 0f
        } else {
            lastGlKey = key
            if (isCanvasFastPath) holdAlphaState.floatValue = 0f
        }
    }

    // GLES30 offscreen shader loop strictly for pixel/optical modes (LATENT, MONET, NOMAND)
    LaunchedEffect(isCanvasFastPath, paused, backgroundMode, latentDisplayMode, nomandEffectMode, nomandOriginalColors, palette.isDaylight, normalizedUrl) {
        if (isCanvasFastPath || paused) return@LaunchedEffect
        val (_, glDispatcher, glRenderer) = glResources
        var meshTime = frameTimeState.floatValue
        var ditherTime = frameTimeState.floatValue
        var wallTimeSec = 18.5f
        var pulse = smoothedEnergyState.floatValue
        var fastE = smoothedEnergyState.floatValue
        var baseE = smoothedEnergyState.floatValue
        var prevE = 0f
        var beatOnset = 0f
        var playBlend = if (latestPlaying) 1f else 0f
        var bassFast = 0.12f
        var vocalFast = 0.10f
        var lastRenderedAspect = -1f
        var resizeBurstFrames = 0
        var lastLoopNs = System.nanoTime()
        while (true) {
            val iterStartNs = System.nanoTime()
            val dtSec = ((iterStartNs - lastLoopNs) / 1_000_000_000f).coerceIn(0.005f, 0.075f)
            lastLoopNs = iterStartNs
            // Continuous 240s wall-clock phase drives MonetBackground drift regardless of play/pause
            wallTimeSec = (wallTimeSec + dtSec) % 240f
            val aspectNow = java.lang.Float.intBitsToFloat(displayAspectBits.get()).coerceIn(0.20f, 6.0f)
            if (lastRenderedAspect < 0f || kotlin.math.abs(aspectNow - lastRenderedAspect) > 0.002f) {
                lastRenderedAspect = aspectNow
                resizeBurstFrames = 12
            } else if (resizeBurstFrames > 0) {
                resizeBurstFrames--
            }

            val fft = SpatialPlayerRepository.telemetry.value.audioFft
            val playingNow = latestPlaying
            val rawBass = if (playingNow) (fft.bass255 / 255f).coerceIn(0f, 1f) else 0f
            val rawLowMid = if (playingNow) (fft.lowMid255 / 255f).coerceIn(0f, 1f) else 0f
            val rawMid = if (playingNow) (fft.mid255 / 255f).coerceIn(0f, 1f) else 0f
            val rawVocal = if (playingNow) (fft.vocal255 / 255f).coerceIn(0f, 1f) else 0f
            val rawTreble = if (playingNow) (fft.treble255 / 255f).coerceIn(0f, 1f) else 0f

            // Verbatim upstream perceptual 5-band composite E & 7x derivative beat-onset Pi
            val compositeE = (0.22f * rawBass + 0.18f * rawLowMid + 0.22f * rawMid + 0.28f * rawVocal + 0.10f * rawTreble)
                .coerceAtLeast(0f)
                .pow(0.55f)
            val blendTarget = if (playingNow) 1f else 0f
            playBlend += (blendTarget - playBlend) * (1f - kotlin.math.exp(-dtSec / 0.28f))
            fastE += (compositeE - fastE) * (if (compositeE > fastE) 0.78f else 0.22f)
            baseE += (compositeE - baseE) * 0.08f
            val onsetFlux = maxOf((compositeE - prevE) * 7.2f, (fastE - baseE) * 3.4f).coerceIn(0f, 1f)
            beatOnset = if (playingNow) {
                maxOf(beatOnset * 0.80f, onsetFlux)
            } else {
                beatOnset * 0.82f
            }
            prevE = compositeE
            val targetPulse = if (playingNow) (compositeE * 0.42f + beatOnset * 0.85f).coerceIn(0f, 1f) else 0.02f
            pulse += (targetPulse - pulse) * (if (targetPulse > pulse) 0.62f else 0.15f)
            bassFast += (rawBass - bassFast) * (if (rawBass > bassFast) 0.65f else 0.18f)
            val vocalRaw = maxOf(rawMid, rawVocal)
            vocalFast += (vocalRaw - vocalFast) * (if (vocalRaw > vocalFast) 0.58f else 0.16f)

            val activeMeshSpeed = 0.30f + pulse * 1.95f + beatOnset * 0.55f
            val activeDitherSpeed = 0.10f + pulse * 1.15f + beatOnset * 0.42f
            val meshSpeed = 0.036f + (activeMeshSpeed - 0.036f) * playBlend
            val ditherSpeed = 0.012f + (activeDitherSpeed - 0.012f) * playBlend
            meshTime = (meshTime + dtSec * meshSpeed).let { if (it > 10_000f) it - 10_000f else it }
            ditherTime = (ditherTime + dtSec * ditherSpeed).let { if (it > 10_000f) it - 10_000f else it }

            val modeNow = latestMode
            val latentNow = latestLatentDisplay
            val nomandNow = latestNomandEffect
            val nomandOrigNow = latestNomandOriginal
            val soraBlankNow = latestSoraBlank
            val palNow = latestPalette
            val covBmpNow = latestCoverBmp?.takeIf { !it.isRecycled }
            val covVerNow = latestCoverVer
            val sharpBmpNow = latestSharpBmp?.takeIf { !it.isRecycled }
            val sharpVerNow = latestSharpVer
            val covNow = latestCover
            val vibNow = latestVibrancy
            val mTime = meshTime
            val dTime = ditherTime
            val wTime = wallTimeSec
            val eNow = pulse
            val bNow = bassFast
            val vNow = vocalFast
            val nextSlot = activeSlot xor 1

            val glOk = withContext(glDispatcher) {
                glRenderer.renderToBitmap(
                    target = pingPongBitmaps[nextSlot],
                    mode = modeNow,
                    latentDisplayMode = latentNow,
                    palette = palNow,
                    coverBitmap = covBmpNow?.takeIf { !it.isRecycled },
                    coverVersion = covVerNow,
                    sharpCoverBitmap = sharpBmpNow?.takeIf { !it.isRecycled },
                    sharpCoverVersion = sharpVerNow,
                    nomandEffect = nomandNow,
                    meshTime = mTime,
                    ditherTime = dTime,
                    energy = eNow,
                    bassNorm = bNow,
                    vibrancy = vibNow,
                    beatOnset = beatOnset,
                    vocalNorm = vNow,
                    wallTimeSec = wTime,
                    displayAspect = aspectNow,
                    isDaylight = palNow.isDaylight,
                    nomandOriginalColors = nomandOrigNow,
                )
            }

            if (glOk) {
                useFallback = false
                hasRenderedGlFrame = true
                activeSlot = nextSlot
            } else {
                withContext(Dispatchers.Default) {
                    renderFluidBackdropFrameArgb(
                        outPixels = fallbackPixels,
                        width = fallbackW,
                        height = fallbackH,
                        mode = modeNow,
                        palette = palNow,
                        blurredCover64x36 = covNow,
                        timeSec = mTime,
                        energy = eNow,
                        vibrancy = vibNow,
                        latentDisplayMode = latentNow,
                        coverSampleW = BLURRED_COVER_SIZE,
                        coverSampleH = BLURRED_COVER_SIZE,
                        displayAspect = aspectNow,
                        nomandOriginalColors = nomandOrigNow,
                        soraBlank = soraBlankNow,
                    )
                }
                fallbackBitmap.setPixels(fallbackPixels, 0, fallbackW, 0, 0, fallbackW, fallbackH)
                useFallback = true
            }

            frameTimeState.floatValue = mTime
            smoothedEnergyState.floatValue = eNow
            val targetMs = when {
                resizeBurstFrames > 0 -> 16L
                playingNow && latestHeavyForeground -> 26L
                playingNow -> 20L
                modeNow == FoliaBackgroundMode.MONET -> 30L
                else -> 66L
            }
            val elapsedMs = (System.nanoTime() - iterStartNs) / 1_000_000L
            delay((targetMs - elapsedMs).coerceAtLeast(4L))
        }
    }

    val drawQuality = when {
        useFallback && (
            backgroundMode == FoliaBackgroundMode.NOMAND ||
                (backgroundMode == FoliaBackgroundMode.LATENT && latentDisplayMode != LatentDisplayMode.MESH)
            ) -> FilterQuality.None
        backgroundMode == FoliaBackgroundMode.LATENT && latentDisplayMode != LatentDisplayMode.MESH -> FilterQuality.None
        backgroundMode == FoliaBackgroundMode.NOMAND -> FilterQuality.None
        else -> FilterQuality.Medium
    }

    val useTwoPlaneSora = backgroundMode == FoliaBackgroundMode.SORA &&
        !soraBlank && stereo3dBackdrop && stereoDepthDp > 1f
    val useTwoPlaneCommon = backgroundMode == FoliaBackgroundMode.COMMON &&
        stereo3dBackdrop && stereoDepthDp > 1f

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { sz ->
                if (sz.width > 0 && sz.height > 0) {
                    displayAspectBits.set(java.lang.Float.floatToIntBits(sz.width.toFloat() / sz.height.toFloat()))
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width.coerceAtLeast(1f)
            val h = size.height.coerceAtLeast(1f)
            displayAspectBits.set(java.lang.Float.floatToIntBits(w / h))

            when (backgroundMode) {
                FoliaBackgroundMode.SORA -> {
                    val isDay = palette.isDaylight
                    drawRect(color = if (isDay) palette.deepBase else Color.Black)
                    if (soraBlank) return@Canvas
                    val t = frameTimeState.floatValue
                    val aspect = w / h
                    val margin = 0.05f
                    val span = aspect + margin * 2f
                    val primaryLight = if (isDay) palette.inkPrimary else lerp(Color(0xFFEEF4FF), palette.deepBase, 0.14f)
                    val accentLight = if (isDay) palette.inkAccent else palette.accent
                    val alphaScale = if (isDay) 0.56f else 1.0f

                    for (p in SoraParticles) {
                        if (useTwoPlaneSora && p.sizeRand >= 0.70f) continue
                        val speed = 0.008f + p.speedRand * 0.024f
                        val xWrap = fractPos(p.xRand + t * speed)
                        val xWorld = xWrap * span - (aspect * 0.5f + margin)
                        val xPx = (xWorld / aspect + 0.5f) * w

                        val yBase = -0.45f + p.yRand * 0.90f
                        val wave = sin((t * 0.3f + p.yRand * 2f * PI.toFloat()).toDouble()).toFloat() * 0.005f
                        val yPx = (0.5f + yBase + wave) * h

                        val outerR = ((0.0006f + 0.0030f * p.sizeRand.pow(4.0f)) * h * 1.68f).coerceAtLeast(1.0f)
                        val blink = (0.3f + 0.7f * sin((t * (1.0f + p.blinkRand * 2.5f) + p.xRand * 2f * PI.toFloat()).toDouble()).toFloat())
                            .coerceIn(0f, 1f)
                        if (blink < 0.02f) continue

                        val baseColor = if (p.isAccent) accentLight else primaryLight
                        val center = Offset(xPx, yPx)
                        drawCircle(color = baseColor.copy(alpha = blink * 0.16f * alphaScale), radius = outerR, center = center)
                        drawCircle(color = baseColor.copy(alpha = blink * 0.44f * alphaScale), radius = outerR * 0.56f, center = center)
                        drawCircle(color = baseColor.copy(alpha = blink * 0.95f * alphaScale), radius = (outerR * 0.26f).coerceAtLeast(0.75f), center = center)
                    }
                }

                FoliaBackgroundMode.COMMON -> {
                    val isDay = palette.isDaylight
                    val t = frameTimeState.floatValue
                    val vocalPulse = ((smoothedBandsState[3] - 10f) / 190f).coerceIn(0f, 1f)
                    val maxDim = size.maxDimension.coerceAtLeast(1f)
                    drawRect(color = palette.deepBase)
                    blurredCoverBitmap?.takeIf { !it.isRecycled }?.let { covBmp ->
                        val srcW = covBmp.width
                        val srcH = covBmp.height
                        val dstAspect = w / h
                        val srcAspect = srcW.toFloat() / srcH.coerceAtLeast(1).toFloat()
                        val cropW: Int
                        val cropH: Int
                        if (dstAspect > srcAspect) {
                            cropW = srcW
                            cropH = (srcW / dstAspect).toInt().coerceIn(1, srcH)
                        } else {
                            cropH = srcH
                            cropW = (srcH * dstAspect).toInt().coerceIn(1, srcW)
                        }
                        val covAlpha = if (isDay) (0.14f * vibrancy).coerceIn(0.05f, 0.16f) else (0.20f * vibrancy).coerceIn(0.06f, 0.22f)
                        drawImage(
                            image = covBmp.asImageBitmap(),
                            srcOffset = IntOffset((srcW - cropW) / 2, (srcH - cropH) / 2),
                            srcSize = IntSize(cropW, cropH),
                            dstOffset = IntOffset.Zero,
                            dstSize = IntSize(w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1)),
                            alpha = covAlpha,
                            filterQuality = FilterQuality.Medium,
                        )
                    }
                    val r1A = if (isDay) 0.18f + vocalPulse * 0.04f else 0.24f + vocalPulse * 0.06f
                    val r2A = if (isDay) 0.15f else 0.20f
                    val r3A = if (isDay) 0.09f + vocalPulse * 0.04f else 0.11f + vocalPulse * 0.05f
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(palette.primary.copy(alpha = r1A), Color.Transparent),
                            center = Offset(w * (0.28f + sin(t * 0.14f) * 0.10f), h * (0.34f + cos(t * 0.11f) * 0.10f)),
                            radius = maxDim * 0.62f,
                        ),
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(palette.secondary.copy(alpha = r2A), Color.Transparent),
                            center = Offset(w * (0.74f + cos(t * 0.12f) * 0.10f), h * (0.66f + sin(t * 0.13f) * 0.09f)),
                            radius = maxDim * 0.58f,
                        ),
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(palette.accent.copy(alpha = r3A), Color.Transparent),
                            center = Offset(w * 0.50f, h * 0.48f),
                            radius = maxDim * 0.42f,
                        ),
                    )

                    if (!useTwoPlaneCommon) {
                        drawCommonShapesAndParticles(w, h, t, isDay, palette, smoothedBandsState)
                    }

                    val vigColor = if (isDay) palette.inkPrimary.copy(alpha = 0.21f) else Color.Black.copy(alpha = 0.60f)
                    drawRect(
                        brush = Brush.radialGradient(
                            0.0f to Color.Transparent,
                            0.40f to Color.Transparent,
                            1.0f to vigColor,
                            center = Offset(w * 0.5f, h * 0.5f),
                            radius = maxDim * 0.72f,
                        ),
                    )
                }

                else -> {
                    val img = if (useFallback) fallbackImage else pingPongImages[activeSlot]
                    val dst = IntSize(
                        width = w.toInt().coerceAtLeast(1),
                        height = h.toInt().coerceAtLeast(1),
                    )
                    drawImage(
                        image = img,
                        dstOffset = IntOffset.Zero,
                        dstSize = dst,
                        filterQuality = drawQuality,
                    )
                    val holdAlpha = holdAlphaState.floatValue
                    if (holdAlpha > 0.01f && !holdBitmap.isRecycled) {
                        drawImage(
                            image = holdImage,
                            dstOffset = IntOffset.Zero,
                            dstSize = dst,
                            alpha = holdAlpha,
                            filterQuality = drawQuality,
                        )
                    }
                }
            }
        }

        if (useTwoPlaneSora) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .zOffset { (latestStereoDepth * 0.32f).dp.toPx() },
            ) {
                val w = size.width.coerceAtLeast(1f)
                val h = size.height.coerceAtLeast(1f)
                val isDay = palette.isDaylight
                val t = frameTimeState.floatValue
                val aspect = w / h
                val margin = 0.05f
                val span = aspect + margin * 2f
                val primaryLight = if (isDay) palette.inkPrimary else lerp(Color(0xFFEEF4FF), palette.deepBase, 0.14f)
                val accentLight = if (isDay) palette.inkAccent else palette.accent
                val alphaScale = if (isDay) 0.56f else 1.0f

                for (p in SoraParticles) {
                    if (p.sizeRand < 0.70f) continue
                    val speed = 0.008f + p.speedRand * 0.024f
                    val xWrap = fractPos(p.xRand + t * speed)
                    val xWorld = xWrap * span - (aspect * 0.5f + margin)
                    val xPx = (xWorld / aspect + 0.5f) * w

                    val yBase = -0.45f + p.yRand * 0.90f
                    val wave = sin((t * 0.3f + p.yRand * 2f * PI.toFloat()).toDouble()).toFloat() * 0.005f
                    val yPx = (0.5f + yBase + wave) * h

                    val outerR = ((0.0006f + 0.0030f * p.sizeRand.pow(4.0f)) * h * 1.68f).coerceAtLeast(1.0f)
                    val blink = (0.3f + 0.7f * sin((t * (1.0f + p.blinkRand * 2.5f) + p.xRand * 2f * PI.toFloat()).toDouble()).toFloat())
                        .coerceIn(0f, 1f)
                    if (blink < 0.02f) continue

                    val baseColor = if (p.isAccent) accentLight else primaryLight
                    val center = Offset(xPx, yPx)
                    drawCircle(color = baseColor.copy(alpha = blink * 0.16f * alphaScale), radius = outerR, center = center)
                    drawCircle(color = baseColor.copy(alpha = blink * 0.44f * alphaScale), radius = outerR * 0.56f, center = center)
                    drawCircle(color = baseColor.copy(alpha = blink * 0.95f * alphaScale), radius = (outerR * 0.26f).coerceAtLeast(0.75f), center = center)
                }
            }
        } else if (useTwoPlaneCommon) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .zOffset { (latestStereoDepth * 0.28f).dp.toPx() },
            ) {
                val w = size.width.coerceAtLeast(1f)
                val h = size.height.coerceAtLeast(1f)
                drawCommonShapesAndParticles(w, h, frameTimeState.floatValue, palette.isDaylight, palette, smoothedBandsState)
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCommonShapesAndParticles(
    w: Float,
    h: Float,
    t: Float,
    isDay: Boolean,
    palette: CoverFluidPalette,
    smoothedBandsState: FloatArray,
) {
    val strokeWidth = 1.1.dp.toPx()
    val driftXMax = 15.dp.toPx()
    val driftYMax = 30.dp.toPx()
    val shapeBaseCol = if (isDay) palette.inkSecondary else palette.secondary
    for (shape in CommonShapes) {
        val dir = if (shape.reverse) -1f else 1f
        val progress = fractPos((t + shape.delaySec) / shape.durationSec)
        val triangleWave = if (progress < 0.5f) progress * 2f else (1f - progress) * 2f
        val dx = (-driftXMax + driftXMax * 2f * triangleWave) * dir
        val dy = (driftYMax - driftYMax * 2f * triangleWave) * dir
        val rotation = shape.initialRotationDeg + progress * 360f * dir

        val bandVal = smoothedBandsState[shape.bandIndex]
        val scale = 0.95f + ((bandVal - 10f) / 190f).coerceIn(0f, 1f) * (1.42f - 0.95f)
        val dim = shape.sizeDp.dp.toPx() * scale
        val half = dim * 0.5f
        val cx = w * shape.xFrac + dx
        val cy = h * shape.yFrac + dy
        val col = shapeBaseCol.copy(alpha = shape.opacity)

        rotate(degrees = rotation, pivot = Offset(cx, cy)) {
            when (shape.kind) {
                CommonShapeKind.CIRCLE -> {
                    if (shape.filled) {
                        drawCircle(color = col, radius = half, center = Offset(cx, cy))
                    } else {
                        drawCircle(color = col, radius = half, center = Offset(cx, cy), style = Stroke(width = strokeWidth))
                    }
                }
                CommonShapeKind.SQUARE -> {
                    if (shape.filled) {
                        drawRect(color = col, topLeft = Offset(cx - half, cy - half), size = Size(dim, dim))
                    } else {
                        drawRect(color = col, topLeft = Offset(cx - half, cy - half), size = Size(dim, dim), style = Stroke(width = strokeWidth))
                    }
                }
                CommonShapeKind.TRIANGLE -> {
                    val path = Path().apply {
                        moveTo(cx, cy - half)
                        lineTo(cx - half, cy + half)
                        lineTo(cx + half, cy + half)
                        close()
                    }
                    if (shape.filled) {
                        drawPath(path = path, color = col)
                    } else {
                        drawPath(path = path, color = col, style = Stroke(width = strokeWidth))
                    }
                }
                CommonShapeKind.CROSS -> {
                    val inner = half * 0.36f
                    val path = Path().apply {
                        moveTo(cx - inner, cy - half)
                        lineTo(cx + inner, cy - half)
                        lineTo(cx + inner, cy - inner)
                        lineTo(cx + half, cy - inner)
                        lineTo(cx + half, cy + inner)
                        lineTo(cx + inner, cy + inner)
                        lineTo(cx + inner, cy + half)
                        lineTo(cx - inner, cy + half)
                        lineTo(cx - inner, cy + inner)
                        lineTo(cx - half, cy + inner)
                        lineTo(cx - half, cy - inner)
                        lineTo(cx - inner, cy - inner)
                        close()
                    }
                    if (shape.filled) {
                        drawPath(path = path, color = col)
                    } else {
                        drawPath(path = path, color = col, style = Stroke(width = strokeWidth))
                    }
                }
            }
        }
    }

    val riseDist = 100.dp.toPx()
    val ptBaseCol = if (isDay) palette.inkAccent else palette.accent
    for (pt in CommonRisingParticles) {
        val progress = fractPos((t + pt.delaySec) / pt.durationSec)
        val alpha = pt.peakOpacity * sin((progress * PI).toDouble()).toFloat().coerceIn(0f, 1f)
        if (alpha < 0.01f) continue
        val px = w * pt.xFrac
        val py = h * pt.yFrac - progress * riseDist
        drawCircle(color = ptBaseCol.copy(alpha = alpha), radius = pt.sizeDp.dp.toPx() * 0.5f, center = Offset(px, py))
    }
}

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

@Composable
private fun rememberSmoothPhaseState(
    speed: Float = 0.65f,
    isPlaying: Boolean = true,
    pausedSpeedMultiplier: Float = 0.16f,
): State<Float> {
    val phaseState = remember { mutableFloatStateOf(0f) }
    val latestPlaying by rememberUpdatedState(isPlaying)
    val latestPausedMul by rememberUpdatedState(pausedSpeedMultiplier)
    LaunchedEffect(speed) {
        var lastNanos = 0L
        var curMul = if (latestPlaying) 1f else latestPausedMul
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    val targetMul = if (latestPlaying) 1f else latestPausedMul
                    curMul += (targetMul - curMul) * (1f - kotlin.math.exp(-dt / 0.26f))
                    var next = phaseState.floatValue + dt * speed * curMul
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
 * Complete 360-degree horological astrolabe porting Desktop `VisualizerPendolo`'s procedural
 * vector clockwork (`Ce` + `z` + `B` + `be` + `xe` + `Se`):
 * - 36-tooth trapezoidal main escapement wheel + 6-spoke lightening-hole web + 48-ray guilloché sunburst + 12 perimeter rivets
 * - 60-tick outer degree ring & concentric astrolabe hair-rings
 * - 12-tooth counter-rotating center pinion + 3 orbiting 14-tooth planetary gears
 * - Upper 20-tooth balance wheel with 3.5-turn breathing Archimedean hairspring
 * - Lower meshing gear train: 24-tooth 5-spoke transmission wheel + 15-tooth second wheel + 10-tooth idler pinion
 * - Ruby/gold jewel bearings + active-lyric focal pointer arrow
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHorologicalGear(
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

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSpokedWheelWeb(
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

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawJewelBearing(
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
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val t = phaseState.value
        val w = size.width
        val h = size.height
        val driftX = 28.dp.toPx()
        val driftY = 20.dp.toPx()
        for (mote in LumiereCinemaBokehMotes) {
            val mx = w * mote.xFrac + sin((t * mote.speed + mote.phaseOffset).toDouble()).toFloat() * driftX
            val my = h * mote.yFrac + cos((t * mote.speed * 0.78f + mote.phaseOffset).toDouble()).toFloat() * driftY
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
    mirrorLayout: Boolean = false,
    rightOutOfFrameAllowed: Boolean = true,
    viewportWindowWidthDp: Dp = Dp.Unspecified,
    monetPortraitStyle: MonetPortraitStyle = MonetPortraitStyle.GALLERY_RECT,
    hanabiColorPreset: HanabiColorPreset = HanabiColorPreset.MIXED,
    activeLineIndex: Int = -1,
    activeAgentId: String? = null,
    trackSeed: String = "",
    isCompanionContainer: Boolean = false,
    telemetryFlow: StateFlow<PlaybackTelemetry> = SpatialPlayerRepository.telemetry,
    fumeShowPrintMarks: Boolean = true,
    claddaghShowAxisLine: Boolean = true,
    monetShowPortrait: Boolean = true,
    isPlaying: Boolean = true,
    animationIntensity: com.example.foliaspatial.p7f3a9c12.model.LyricAnimationIntensity =
        com.example.foliaspatial.p7f3a9c12.model.LyricAnimationIntensity.NORMAL,
    modifier: Modifier = Modifier,
) {
    val inkColor = if (palette.isDaylight) palette.inkPrimary else Color.White
    val warmInkColor = if (palette.isDaylight) palette.inkPrimary else Color(0xFFFBF6EC)
    val linenInkColor = if (palette.isDaylight) palette.inkPrimary else Color(0xFFF5EFE6)
    val latestMidZ by rememberUpdatedState(midZDp)
    val midZMod = remember { Modifier.zOffset { latestMidZ.toPx() } }
    // Pendolo eye-ray perspective lock: z1 = 0.54 * zDepthDp (matching midZDp = 0.46 * zDepthDp)
    val pendoloZMod = remember {
        Modifier.zOffset {
            (latestMidZ.value / 0.46f * 0.54f).coerceAtLeast(0f).dp.toPx()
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

            FoliaVisualizerMode.HANABI -> {
                HanabiOutOfFrameFireworksLayer(
                    palette = palette,
                    colorPreset = hanabiColorPreset,
                    midZMod = midZMod,
                    rightOutOfFrameAllowed = rightOutOfFrameAllowed,
                    telemetryFlow = telemetryFlow,
                    isPlaying = isPlaying,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            FoliaVisualizerMode.PENDOLO -> {
                // Out-of-Frame Complete 360° Horological Astrolabe (`微破框悬浮`):
                // Unclipped full 360° watch-face cover + multi-gear train whose outermost left arc of gear teeth & degree ticks
                // steps ~18..22dp outside the Plane 0 stage border into open XR space with zero top/bottom/left truncation!
                val phaseState = rememberSmoothPhaseState(speed = 0.72f, isPlaying = isPlaying, pausedSpeedMultiplier = 0f)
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
                                    .alpha(0.66f),
                            )
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val r = size.minDimension * 0.5f
                                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colorStops = arrayOf(
                                            0.00f to Color.Transparent,
                                            0.54f to palette.deepBase.copy(alpha = 0.18f),
                                            0.84f to palette.deepBase.copy(alpha = 0.56f),
                                            1.00f to palette.deepBase.copy(alpha = 0.84f),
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
                            baseRadiusPx = with(androidx.compose.ui.platform.LocalDensity.current) { baseRadiusDp.toPx() },
                            hubCenterX = with(androidx.compose.ui.platform.LocalDensity.current) { (hostW * 0.5f).toPx() },
                            hubCenterY = with(androidx.compose.ui.platform.LocalDensity.current) { (hostH * 0.5f).toPx() },
                            mirrorLayout = mirrorLayout,
                            inkColor = inkColor,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            FoliaVisualizerMode.LUMIERE -> {
                val phaseState = rememberSmoothPhaseState(speed = 0.62f, isPlaying = isPlaying, pausedSpeedMultiplier = 0.18f)
                LumiereCinemaBokehCanvas(
                    palette = palette,
                    phaseState = phaseState,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(width = 860.dp, height = 380.dp)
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
                    inkColor = inkColor,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            FoliaVisualizerMode.PARTITA -> {
                val phaseState = rememberSmoothPhaseState(speed = 0.42f, isPlaying = isPlaying, pausedSpeedMultiplier = 0.18f)
                LumiereCinemaBokehCanvas(
                    palette = palette,
                    phaseState = phaseState,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(width = 880.dp, height = 340.dp)
                        .then(midZMod),
                )
            }

            FoliaVisualizerMode.CLASSIC -> {
                // Pure Desktop Classic centered karaoke typography with zero non-Desktop side cover plaque;
                // ultra-clean subtle stereo bokeh focal motes preserve gentle binocular depth cues.
                val phaseState = rememberSmoothPhaseState(speed = 0.38f, isPlaying = isPlaying, pausedSpeedMultiplier = 0.18f)
                LumiereCinemaBokehCanvas(
                    palette = palette,
                    phaseState = phaseState,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(width = 920.dp, height = 360.dp)
                        .then(midZMod),
                )
            }

            else -> {
                // Remaining engines: subtle non-intrusive cinema bokeh depth motes without rigid boxes
                val phaseState = rememberSmoothPhaseState(speed = 0.45f, isPlaying = isPlaying, pausedSpeedMultiplier = 0.18f)
                LumiereCinemaBokehCanvas(
                    palette = palette,
                    phaseState = phaseState,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(width = 1060.dp, height = 480.dp)
                        .then(midZMod),
                )
            }
        }
    }
}

/**
 * Plane 0 (`z = 0.dp`) Lumiere volumetric stage spotlight & Tyndall light-field backdrop.
 * Mounted inside the clipped Plane 0 stage container whenever `立体效果` is ON for `流光`
 * so full-bleed beams/fog stay pinned at exact `z = 0.dp` position & `1.00×` scale.
 */
@Composable
fun LumiereStageLightFieldBackdrop(
    palette: CoverFluidPalette,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val phaseState = rememberSmoothPhaseState(speed = if (isPlaying) 0.34f else 0.08f)
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val t = phaseState.value
        val swayA = kotlin.math.sin(t * 0.85f) * w * 0.06f
        val swayB = kotlin.math.cos(t * 0.62f + 1.1f) * w * 0.07f
        val lightCol = palette.accent.copy(alpha = 0.9f)
        val softCol = palette.primary.copy(alpha = 0.85f)

        // Subtle overhead Tyndall haze anchored at top edge (y = 0)
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to lightCol.copy(alpha = 0.14f),
                    0.32f to softCol.copy(alpha = 0.07f),
                    0.75f to Color.Transparent,
                    1.00f to Color(0x2805070B),
                ),
            ),
            size = size,
        )

        // Central hero spotlight cone
        val centerTopX = w * 0.50f + swayA * 0.45f
        val centerBotHalf = w * 0.24f
        val centerCone = Path().apply {
            moveTo(centerTopX - w * 0.032f, 0f)
            lineTo(centerTopX + w * 0.032f, 0f)
            lineTo(centerTopX + centerBotHalf, h)
            lineTo(centerTopX - centerBotHalf, h)
            close()
        }
        drawPath(
            path = centerCone,
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to Color.White.copy(alpha = 0.20f),
                    0.35f to lightCol.copy(alpha = 0.11f),
                    0.82f to softCol.copy(alpha = 0.035f),
                    1.00f to Color.Transparent,
                ),
            ),
        )

        // Left sweeping diagonal beam
        val leftTopX = w * 0.20f
        val leftBotX = w * 0.46f + swayB
        val leftBeam = Path().apply {
            moveTo(leftTopX - w * 0.02f, 0f)
            lineTo(leftTopX + w * 0.045f, 0f)
            lineTo(leftBotX + w * 0.12f, h)
            lineTo(leftBotX - w * 0.10f, h)
            close()
        }
        drawPath(
            path = leftBeam,
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to softCol.copy(alpha = 0.14f),
                    0.45f to lightCol.copy(alpha = 0.07f),
                    1.00f to Color.Transparent,
                ),
            ),
        )

        // Right sweeping diagonal beam
        val rightTopX = w * 0.80f
        val rightBotX = w * 0.54f - swayA
        val rightBeam = Path().apply {
            moveTo(rightTopX - w * 0.045f, 0f)
            lineTo(rightTopX + w * 0.02f, 0f)
            lineTo(rightBotX + w * 0.10f, h)
            lineTo(rightBotX - w * 0.12f, h)
            close()
        }
        drawPath(
            path = rightBeam,
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to softCol.copy(alpha = 0.13f),
                    0.45f to lightCol.copy(alpha = 0.065f),
                    1.00f to Color.Transparent,
                ),
            ),
        )

        // Subtle pinned z = 0dp corner L-frame hairlines echoing Desktop Lumiere overlayFrame
        val pad = 18.dp.toPx()
        val arm = 24.dp.toPx()
        val strokeW = 1.25.dp.toPx()
        val frameCol = softCol.copy(alpha = 0.34f)
        listOf(
            Triple(Offset(pad, pad), 1f, 1f),
            Triple(Offset(w - pad, pad), -1f, 1f),
            Triple(Offset(pad, h - pad), 1f, -1f),
            Triple(Offset(w - pad, h - pad), -1f, -1f),
        ).forEach { (pt, dx, dy) ->
            drawLine(frameCol, pt, Offset(pt.x + dx * arm, pt.y), strokeWidth = strokeW)
            drawLine(frameCol, pt, Offset(pt.x, pt.y + dy * arm), strokeWidth = strokeW)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFourPointStar(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val inner = radius * 0.24f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path, color = color)
}

/**
 * Authentic Desktop `createHanabiPixiRuntime` 4-stop twilight night-sky gradient (`Ei(accentColor)`),
 * blended at `0.85` opacity over `#0B0D24` on Plane 0 (`z = 0dp`) so Hanabi keeps its exclusive
 * festival night-sky backdrop across both stereo ON and OFF.
 */
@Composable
fun HanabiNightSkyBackdrop(
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val stops = remember(accentColor) {
        val r = accentColor.red
        val g = accentColor.green
        val b = accentColor.blue
        val maxC = maxOf(r, g, b)
        val minC = minOf(r, g, b)
        val l = (maxC + minC) * 0.5f
        val d = maxC - minC
        val sat = if (d < 0.0001f) 0f else if (l > 0.5f) d / (2f - maxC - minC) else d / (maxC + minC)
        val hue = if (d < 0.0001f) {
            0f
        } else {
            val raw = when (maxC) {
                r -> ((g - b) / d + if (g < b) 6f else 0f) / 6f
                g -> ((b - r) / d + 2f) / 6f
                else -> ((r - g) / d + 4f) / 6f
            }
            raw
        }

        fun shiftHue(baseH: Float): Float {
            if (sat < 0.2f) return baseH
            var diff = hue - baseH
            if (diff > 0.5f) diff -= 1f
            if (diff < -0.5f) diff += 1f
            return (baseH + diff * 0.30f + 1f) % 1f
        }

        fun hslToRgb(hIn: Float, s: Float, ll: Float): Color {
            val h = ((hIn % 1f) + 1f) % 1f
            val q = if (ll < 0.5f) ll * (1f + s) else ll + s - ll * s
            val p = 2f * ll - q
            fun hue2rgb(tIn: Float): Float {
                var t = tIn
                if (t < 0f) t += 1f
                if (t > 1f) t -= 1f
                return when {
                    t < 1f / 6f -> p + (q - p) * 6f * t
                    t < 0.5f -> q
                    t < 2f / 3f -> p + (q - p) * (2f / 3f - t) * 6f
                    else -> p
                }
            }
            return Color(hue2rgb(h + 1f / 3f), hue2rgb(h), hue2rgb(h - 1f / 3f), 1f)
        }

        val nightBase = Color(0xFF0B0D24)
        arrayOf(
            0.00f to lerp(nightBase, hslToRgb(shiftHue(0.66f), 0.62f, 0.06f), 0.85f),
            0.45f to lerp(nightBase, hslToRgb(shiftHue(0.70f), 0.50f, 0.11f), 0.85f),
            0.82f to lerp(nightBase, hslToRgb(shiftHue(0.80f), 0.48f, 0.19f), 0.85f),
            1.00f to lerp(nightBase, hslToRgb(shiftHue(0.90f), 0.55f, 0.27f), 0.85f),
        )
    }

    Canvas(modifier = modifier) {
        drawRect(brush = Brush.verticalGradient(colorStops = stops))
    }
}

/**
 * Authentic Desktop `VisualizerStill` exclusive backdrop (`background: false`):
 * calm theme tint with the exact radial edge vignette on Plane 0 (`z = 0dp`),
 * adapting cleanly between dark room and daylight Xuan paper.
 */
@Composable
fun StillQuietVignetteBackdrop(
    palette: CoverFluidPalette,
    isDaylight: Boolean = palette.isDaylight,
    modifier: Modifier = Modifier,
) {
    val bgColor by animateColorAsState(
        targetValue = palette.deepBase,
        animationSpec = tween(durationMillis = 480),
        label = "stillBackdropColor",
    )
    val vignetteColor = if (isDaylight) palette.inkPrimary else Color.Black
    val midAlpha = if (isDaylight) 0.05f else 0.24f
    val edgeAlpha = if (isDaylight) 0.16f else 0.65f
    Canvas(modifier = modifier) {
        drawRect(color = bgColor)
        val radius = maxOf(size.width, size.height) * 0.72f
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to Color.Transparent,
                    0.46f to vignetteColor.copy(alpha = midAlpha),
                    1.00f to vignetteColor.copy(alpha = edgeAlpha),
                ),
                center = Offset(size.width * 0.5f, size.height * 0.5f),
                radius = radius.coerceAtLeast(1f),
            ),
        )
    }
}
