package com.example.foliaspatial.p7f3a9c12.ui.spatial

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.foliaspatial.p7f3a9c12.model.FoliaBackgroundMode
import com.example.foliaspatial.p7f3a9c12.model.LatentDisplayMode
import com.example.foliaspatial.p7f3a9c12.model.NomandEffectMode
import com.example.foliaspatial.p7f3a9c12.player.SpatialPlayerRepository
import com.pico.spatial.ui.foundation.layout.zOffset
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

internal data class BokehMoteSpec(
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

internal fun fluidHash21(ix: Int, iy: Int): Float = outOfFrameHash21(ix, iy)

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
    readabilityOverlayEnabled: Boolean = true,
    readabilityOverlayOpacity: Float = 0.35f,
    paused: Boolean = false,
    heavyForegroundShader: Boolean = false,
    stereo3dBackdrop: Boolean = false,
    stereoDepthDp: Float = 0f,
    baseZDp: Float = 0f,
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
    val latestBaseZ by rememberUpdatedState(baseZDp)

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
            playBlend += (blendTarget - playBlend) * (1f - exp(-dtSec / 0.28f))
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

    fun DrawScope.drawSoraContent(w: Float, h: Float) {
        val isDay = palette.isDaylight
        drawRect(color = if (isDay) palette.deepBase else Color.Black)
        if (soraBlank) return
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

    fun DrawScope.drawCommonContent(w: Float, h: Float) {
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

        val vigColor = if (isDaylightColor(palette)) palette.inkPrimary.copy(alpha = 0.21f) else Color.Black.copy(alpha = 0.60f)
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

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { sz ->
                if (sz.width > 0 && sz.height > 0) {
                    displayAspectBits.set(java.lang.Float.floatToIntBits(sz.width.toFloat() / sz.height.toFloat()))
                }
            },
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .zOffset { latestBaseZ.dp.toPx() },
        ) {
            val w = size.width.coerceAtLeast(1f)
            val h = size.height.coerceAtLeast(1f)
            displayAspectBits.set(java.lang.Float.floatToIntBits(w / h))

            when (backgroundMode) {
                FoliaBackgroundMode.SORA -> drawSoraContent(w, h)
                FoliaBackgroundMode.COMMON -> drawCommonContent(w, h)
                else -> {
                    val img = if (useFallback) fallbackImage else pingPongImages[activeSlot]
                    val dst = IntSize(
                        width = w.toInt().coerceAtLeast(1),
                        height = h.toInt().coerceAtLeast(1),
                    )
                    val holdAlpha = holdAlphaState.floatValue
                    drawImage(
                        image = img,
                        dstOffset = IntOffset.Zero,
                        dstSize = dst,
                        filterQuality = drawQuality,
                    )
                    if (holdAlpha > 0.01f && !holdBitmap.isRecycled) {
                        drawImage(
                            image = holdImage,
                            dstOffset = IntOffset.Zero,
                            dstSize = dst,
                            alpha = holdAlpha,
                            filterQuality = drawQuality,
                        )
                    }
                    // Verbatim Desktop `可读性叠色` (`overlayEnabled` / `overlayOpacity`, default ON 35%):
                    // layers `theme.backgroundColor` (`palette.deepBase`) directly above Latent / Nomand shaders.
                    if (readabilityOverlayEnabled &&
                        readabilityOverlayOpacity > 0.005f &&
                        (backgroundMode == FoliaBackgroundMode.LATENT || backgroundMode == FoliaBackgroundMode.NOMAND)
                    ) {
                        drawRect(
                            color = palette.deepBase.copy(alpha = readabilityOverlayOpacity.coerceIn(0f, 1f)),
                        )
                    }
                }
            }
        }

        if (useTwoPlaneSora) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .zOffset { (latestBaseZ + latestStereoDepth * 0.32f).dp.toPx() },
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
                    .zOffset { (latestBaseZ + latestStereoDepth * 0.28f).dp.toPx() },
            ) {
                val w = size.width.coerceAtLeast(1f)
                val h = size.height.coerceAtLeast(1f)
                drawCommonShapesAndParticles(w, h, frameTimeState.floatValue, palette.isDaylight, palette, smoothedBandsState)
            }
        }
    }
}

private fun isDaylightColor(palette: CoverFluidPalette): Boolean = palette.isDaylight

private fun DrawScope.drawCommonShapesAndParticles(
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

/**
 * Computes the authentic Desktop `createHanabiPixiRuntime` 4-stop twilight night-sky gradient
 * (`Ei(accentColor)`), shared identically by [HanabiNightSkyBackdrop] and [OrigamiStandalone3dFloor]
 * so Hanabi's twilight sky transitions seamlessly down onto the 3D curved Origami floor.
 */
internal fun computeHanabiNightSkyStops(accentColor: Color): Array<Pair<Float, Color>> {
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
        when (maxC) {
            r -> ((g - b) / d + if (g < b) 6f else 0f) / 6f
            g -> ((b - r) / d + 2f) / 6f
            else -> ((r - g) / d + 4f) / 6f
        }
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
    return arrayOf(
        0.00f to lerp(nightBase, hslToRgb(shiftHue(0.66f), 0.62f, 0.06f), 0.85f),
        0.45f to lerp(nightBase, hslToRgb(shiftHue(0.70f), 0.50f, 0.11f), 0.85f),
        0.82f to lerp(nightBase, hslToRgb(shiftHue(0.80f), 0.48f, 0.19f), 0.85f),
        1.00f to lerp(nightBase, hslToRgb(shiftHue(0.90f), 0.55f, 0.27f), 0.85f),
    )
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
    val stops = remember(accentColor) { computeHanabiNightSkyStops(accentColor) }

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

/**
 * Authentic Desktop `VisualizerLumiere` dark-theater stage field (`createLumierePixiRuntime`:
 * `Ei(theme, darkField = 0.75)` -> `mix(bg, #000, 0.06)` at `alpha = 0.75` dark / `0.94` daylight).
 * Rendered natively on Plane 0 inside `plane0ClipShape` so the deep obsidian theater veil hugs
 * Rect / Heart / Circle 1:1 with lockstep beat scaling while Plane 2 stays cleanly transparent
 * for crisp XR volumetric smoke & feathered light beams!
 */
@Composable
internal fun LumiereDarkFieldOverlay(
    palette: CoverFluidPalette,
    isDaylight: Boolean = palette.isDaylight,
    modifier: Modifier = Modifier,
) {
    val veilColor = remember(palette.deepBase) {
        lerp(palette.deepBase, Color.Black, 0.94f)
    }
    val baseAlpha = if (isDaylight) 0.94f else 0.76f
    Canvas(modifier = modifier) {
        drawRect(color = veilColor.copy(alpha = baseAlpha))
        val radius = maxOf(size.width, size.height) * 0.76f
        if (radius >= 4f) {
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to Color.Transparent,
                        0.48f to Color.Black.copy(alpha = 0.06f),
                        1.00f to Color.Black.copy(alpha = 0.28f),
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                    radius = radius,
                ),
            )
        }
    }
}

private val SonnetFilmVignetteStops = arrayOf(
    0.00f to Color.Transparent,
    0.52f to Color.Transparent,
    0.66f to Color.Black.copy(alpha = 0.042f),
    0.80f to Color.Black.copy(alpha = 0.120f),
    0.92f to Color.Black.copy(alpha = 0.190f),
    1.00f to Color.Black.copy(alpha = 0.220f),
)

/**
 * Lightweight native Plane 0 dark film vignette for `商籁 (Sonnet)`, matching upstream
 * `sonnet-print-vignette` (`smoothstep(0.52, 1.08, r) * 0.32 * 0.6`).
 * Mounted inside the `plane0ClipShape`-clipped Plane 0 backdrop for exact silhouette alignment,
 * lockstep beat-pulse scaling, and zero edge gap during `pausedFloat`.
 */
@Composable
internal fun SonnetFilmVignetteOverlay(
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w < 4f || h < 4f) return@Canvas
        val cx = w * 0.5f
        val cy = h * 0.5f
        val base = maxOf(w, h)
        withTransform({
            scale(scaleX = w / base, scaleY = h / base, pivot = Offset(cx, cy))
        }) {
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = SonnetFilmVignetteStops,
                    center = Offset(cx, cy),
                    radius = base * 0.54f,
                ),
                topLeft = Offset(cx - base * 0.5f, cy - base * 0.5f),
                size = Size(base, base),
            )
        }
    }
}
