package com.example.foliaspatial.p7f3a9c12.ui.spatial

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import com.example.foliaspatial.p7f3a9c12.model.AiDualTheme
import com.example.foliaspatial.p7f3a9c12.model.ThemePaletteId
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
    val inkAccent: Color = accent,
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

/**
 * Guarantees that dark-stage & transparent-Companion lyric ink/accent colors never drop into
 * muddy dark charcoal/black on monochrome or low-key album covers (e.g. *First Love*), while
 * preserving the cover's authentic OKLCH hue & saturation.
 */
internal fun ensureDarkStageInkLuminance(
    color: Color,
    minOkL: Float = 0.82f,
    maxOkC: Float = 0.16f,
): Color {
    val lch = oklabToOklch(srgbToOklab(color.red, color.green, color.blue))
    val targetL = lch[0].coerceAtLeast(minOkL)
    val targetC = lch[1].coerceAtMost(maxOkC)
    if (lch[0] >= minOkL && lch[1] <= maxOkC) return color
    return oklchToColor(okL = targetL, okC = targetC, hDeg = lch[2])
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

    val luminousInkAccent = ensureDarkStageInkLuminance(accent, minOkL = 0.82f, maxOkC = 0.16f)
    val luminousInkPrimary = ensureDarkStageInkLuminance(
        lerp(Color(0xFFF4F4F5), luminousInkAccent, 0.12f),
        minOkL = 0.92f,
        maxOkC = 0.08f,
    )
    val luminousInkSecondary = ensureDarkStageInkLuminance(
        lerp(Color(0xFFA8B0BC), secondary, 0.25f),
        minOkL = 0.68f,
        maxOkC = 0.09f,
    )

    return CoverFluidPalette(
        deepBase = deepBase,
        primary = primary,
        secondary = secondary,
        accent = accent,
        isDaylight = false,
        inkPrimary = luminousInkPrimary,
        inkSecondary = luminousInkSecondary,
        inkAccent = luminousInkAccent,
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
