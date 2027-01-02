package com.example.foliaspatial.p7f3a9c12.ui.spatial

import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix as ComposeColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint as ComposePaint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foliaspatial.p7f3a9c12.model.ArtistProfileData
import com.example.foliaspatial.p7f3a9c12.model.PlaybackOrderMode
import com.example.foliaspatial.p7f3a9c12.model.SpatialVisualConfig
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.ui.components.InwardCrosshairGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.OutlinePlayGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.PlaybackOrderGlyph
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import java.text.BreakIterator
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal const val ARTIST_POSTER_TILT_DEG = -10f
internal const val BRAVAIS_POSTER_SCRAP_COUNT = 2
internal const val BRAVAIS_POSTER_SHAPE_RISE = 100f

internal fun computeArtistPosterSeamWidthDp(viewportWidthDp: Float): Float =
    (viewportWidthDp * 0.34f).coerceIn(420f, 492f)

/**
 * Computes physical XR stereo elevation (dp above the Artist Poster plane) for the foreground
 * white-to-silver artist title face. Stays flush (`0.dp`) while the slit is narrow and smoothly
 * floats forward up to `+14.dp` as the poster completes opening.
 */
internal fun computeFloatingArtistTitleLiftDp(
    openWidthDp: Float,
    fullWidthDp: Float,
    maxLiftDp: Float = XrZLayers.WALL_ARTIST_TITLE - XrZLayers.WALL_COLLECTION_SPINE,
): Float {
    if (fullWidthDp <= 1f || maxLiftDp <= 0f) return 0f
    val frac = (openWidthDp / fullWidthDp).coerceIn(0f, 1f)
    if (frac <= 0.60f) return 0f
    val t = ((frac - 0.60f) / 0.40f).coerceIn(0f, 1f)
    val smooth = t * t * (3f - 2f * t)
    return maxLiftDp * smooth
}

/**
 * Upstream-aligned rapid expand-reveal opacity curve (`bravaisFrame.ts`):
 * stays hidden while the slit barely cracks open (< 20%), then rapidly fades in to 1.0 by 78%
 * width while left & right poster wings finish gliding apart.
 */
internal fun computePosterExpandAlpha(openWidthDp: Float, fullWidthDp: Float): Float {
    val ratio = openWidthDp / fullWidthDp.coerceAtLeast(1f)
    return ((ratio - 0.20f) / 0.58f).coerceIn(0f, 1f)
}

/**
 * Compensates vertical screen-space drift of a vertical seam placed inside a fixed-pivot
 * Z-rotated host (`OversizedRotatedSpaceHost`) so horizontal wall panning (`panXPx`) translates
 * seam content **purely horizontally in screen coordinates** (`ΔY_screen ≡ 0`) while keeping
 * its left & right borders strictly flush with the slanted wall slit.
 */
internal fun computeSeamHorizontalPanVerticalCompPx(
    panXPx: Float,
    tiltDeg: Float,
): Float {
    if (abs(tiltDeg) < 0.01f || abs(panXPx) < 0.01f) return 0f
    val rad = Math.toRadians(tiltDeg.toDouble())
    return (-panXPx * kotlin.math.tan(rad)).toFloat()
}

// =============================================================================
// Upstream-faithful deterministic composition & typography core (JVM-testable)
// Mirrors `bravaisPosterComposition.ts` + `BravaisSeamPoster.tsx`
// =============================================================================

internal sealed interface BravaisPosterShape {
    data class Polygon(val points: List<Pair<Float, Float>>) : BravaisPosterShape
    data class Circle(val cx: Float, val cy: Float) : BravaisPosterShape
}

internal data class BravaisPosterScrap(
    val x: Float,
    val y: Float,
    val size: Float,
    val deg: Float,
    val opacity: Float,
)

internal data class BravaisPosterThroughLine(
    val y: Float,
    val deg: Float,
)

internal data class BravaisPosterComposition(
    val shape: BravaisPosterShape,
    val ghostX: Float,
    val ghostY: Float,
    val through: List<BravaisPosterThroughLine>,
    val scraps: List<BravaisPosterScrap>,
    val hatchOnRight: Boolean,
    val hatchY: Float,
    val dotsX: Float,
    val dotsY: Float,
)

internal data class HeroWordSegment(
    val text: String,
    val isHero: Boolean,
)

internal data class ArtistPosterPalette(
    val ground: Color,
    val groundDeep: Color,
    val edge: Color,
    val shapeFill: Color,
    val ghost: Color,
    val extrude: List<Color>,
    val scrap: Color,
    val wallTint: Color,
)

private val POSTER_SHAPES: List<BravaisPosterShape> = listOf(
    BravaisPosterShape.Polygon(listOf(18f to 0f, 100f to 0f, 100f to 58f, 46f to 74f)),
    BravaisPosterShape.Polygon(listOf(0f to 0f, 100f to 0f, 100f to 50f, 0f to 66f)),
    BravaisPosterShape.Polygon(listOf(44f to 0f, 100f to 0f, 100f to 66f, 58f to 76f)),
    BravaisPosterShape.Circle(cx = 64f, cy = 30f),
)

private val POSTER_SCRAP_SPOTS: List<Pair<Float, Float>> = listOf(
    -2f to 30f,
    4f to 20f,
    30f to 24f,
    16f to 40f,
)
private const val POSTER_SCRAP_MIN_GAP = 10f

/** Exact 32-bit FNV-1a matching upstream `hashPosterSeed`. */
internal fun hashPosterSeed(seed: String): Long {
    var hash = 2166136261L.toInt()
    for (ch in seed) {
        hash = (hash xor ch.code) * 16777619
    }
    return hash.toLong() and 0xFFFF_FFFFL
}

/** Exact `mulberry32` PRNG matching upstream `createRandom`. */
internal fun createPosterRandom(seed: Long): () -> Double {
    var state = (seed and 0xFFFF_FFFFL).toInt()
    return {
        state = state + 0x6d2b79f5
        var value = state
        value = (value xor (value ushr 15)) * (value or 1)
        value = value xor (value + ((value xor (value ushr 7)) * (value or 61)))
        val out = (value xor (value ushr 14)).toLong() and 0xFFFF_FFFFL
        out.toDouble() / 4294967296.0
    }
}

internal fun resolveArtistPosterComposition(seed: String): BravaisPosterComposition {
    val random = createPosterRandom(hashPosterSeed(seed))
    fun between(minVal: Float, maxVal: Float): Float =
        minVal + (maxVal - minVal) * random().toFloat()

    val base = POSTER_SHAPES[(random() * POSTER_SHAPES.size).toInt().coerceIn(0, POSTER_SHAPES.lastIndex)]
    val mirror = random() < 0.4
    fun flip(x: Float): Float = if (mirror) 100f - x else x

    val shape = when (base) {
        is BravaisPosterShape.Polygon -> BravaisPosterShape.Polygon(
            base.points.map { (x, y) -> flip(x) to y },
        )
        is BravaisPosterShape.Circle -> BravaisPosterShape.Circle(
            cx = flip(base.cx),
            cy = base.cy,
        )
    }
    val ghostSign = if (random() < 0.5) -1f else 1f
    val spots = POSTER_SCRAP_SPOTS.toMutableList()
    val scraps = mutableListOf<BravaisPosterScrap>()
    val sizes = floatArrayOf(8f, 5f)
    val opacities = floatArrayOf(0.8f, 0.55f)
    for (rank in 0 until BRAVAIS_POSTER_SCRAP_COUNT) {
        val candidates = spots.filter { spot ->
            scraps.all { other -> abs(other.y - spot.second) >= POSTER_SCRAP_MIN_GAP }
        }
        val picked = candidates[(random() * candidates.size).toInt().coerceIn(0, candidates.lastIndex)]
        spots.remove(picked)
        scraps += BravaisPosterScrap(
            x = picked.first,
            y = picked.second,
            size = sizes[rank] * between(0.85f, 1.15f),
            deg = between(-9f, 9f),
            opacity = opacities[rank],
        )
    }
    return BravaisPosterComposition(
        shape = shape,
        ghostX = 16f * ghostSign * (if (mirror) -1f else 1f),
        ghostY = 16f,
        through = listOf(
            BravaisPosterThroughLine(
                y = between(8f, 18f),
                deg = between(2f, 7f) * (if (random() < 0.5) -1f else 1f),
            ),
            BravaisPosterThroughLine(
                y = between(78f, 88f),
                deg = between(3f, 8f) * (if (random() < 0.5) -1f else 1f),
            ),
        ),
        scraps = scraps,
        hatchOnRight = mirror,
        hatchY = between(11f, 16f),
        dotsX = between(30f, 56f),
        dotsY = between(7f, 11f),
    )
}

/** Extends top-edge (`y == 0`) vertices upward along their side edge to `y = -rise`. */
internal fun risePosterPoints(
    points: List<Pair<Float, Float>>,
    rise: Float = BRAVAIS_POSTER_SHAPE_RISE,
): List<Pair<Float, Float>> = points.mapIndexed { index, (x, y) ->
    if (y != 0f) {
        x to y
    } else {
        val prev = points[(index - 1 + points.size) % points.size]
        val next = points[(index + 1) % points.size]
        val side = when {
            prev.second != 0f -> prev
            next.second != 0f -> next
            else -> null
        }
        if (side == null) {
            x to -rise
        } else {
            (x + ((x - side.first) / side.second) * rise) to -rise
        }
    }
}

private fun isWordLikeSegment(segment: String): Boolean =
    segment.any { it.isLetterOrDigit() }

/**
 * Splits a song title into word-like and separator segments and marks the longest word-like
 * segment as hero (when >= 2 word-like segments exist), matching upstream `splitHeroWord`.
 */
internal fun splitHeroWord(title: String): List<HeroWordSegment> {
    if (title.isEmpty()) return emptyList()
    val rawParts = mutableListOf<Pair<String, Boolean>>()
    val iterator = BreakIterator.getWordInstance(Locale.getDefault())
    iterator.setText(title)
    var start = iterator.first()
    var end = iterator.next()
    while (end != BreakIterator.DONE) {
        val seg = title.substring(start, end)
        if (seg.isNotEmpty()) {
            rawParts += seg to isWordLikeSegment(seg)
        }
        start = end
        end = iterator.next()
    }
    var heroIdx = -1
    var heroLen = 0
    var wordCount = 0
    rawParts.forEachIndexed { idx, (seg, wordLike) ->
        if (wordLike) {
            wordCount++
            val len = seg.codePointCount(0, seg.length)
            if (len > heroLen) {
                heroLen = len
                heroIdx = idx
            }
        }
    }
    if (wordCount < 2) heroIdx = -1
    return rawParts.mapIndexed { idx, (seg, _) ->
        HeroWordSegment(text = seg, isHero = idx == heroIdx)
    }
}

/**
 * Extracts up to 2 unique scrap words from the artist's top songs, matching upstream `scrapWords`.
 */
internal fun scrapWords(songTitles: List<String>): List<String> {
    val used = HashSet<String>()
    val out = mutableListOf<String>()
    for (rawTitle in songTitles) {
        val title = rawTitle.trim()
        if (title.isEmpty()) continue
        val parts = splitHeroWord(title)
        val wordLikes = parts.map { it.text }.filter(::isWordLikeSegment)
        val byLength = if (wordLikes.size < 2) {
            emptyList()
        } else {
            wordLikes.sortedByDescending { it.codePointCount(0, it.length) }
        }
        val prefixTwo = buildString {
            var count = 0
            var i = 0
            while (i < title.length && count < 2) {
                val cp = title.codePointAt(i)
                appendCodePoint(cp)
                i += Character.charCount(cp)
                count++
            }
        }
        val picked = (byLength + listOf(prefixTwo)).firstOrNull { candidate ->
            candidate.isNotBlank() && candidate.lowercase() !in used
        } ?: continue
        used += picked.lowercase()
        out += picked
        if (out.size >= BRAVAIS_POSTER_SCRAP_COUNT) break
    }
    return out
}

internal fun estimatePosterNameColumns(name: String): Float {
    var cols = 0f
    var i = 0
    while (i < name.length) {
        val cp = name.codePointAt(i)
        val isCjk = (cp in 0x3040..0x30FF) ||
            (cp in 0x4E00..0x9FFF) ||
            (cp in 0x3400..0x4DBF) ||
            (cp in 0xAC00..0xD7AF) ||
            (cp in 0xFF00..0xFFEF)
        cols += if (isCjk) 1.02f else 0.62f
        i += Character.charCount(cp)
    }
    return cols.coerceAtLeast(2f)
}

private val TEMPERA_POSTER_PAPER = Color(0xFF2B2B2E)
private val TEMPERA_POSTER_INK = Color(0xFFF4F4F4)
private val TEMPERA_TONE_STOPS = floatArrayOf(0.12f, 0.30f, 0.52f, 0.72f)
private const val TEMPERA_THEME_HUE_MIX = 0.32f
private const val TEMPERA_CHROMA_MIX = 0.78f

internal val DEFAULT_ARTIST_POSTER_PALETTE = ArtistPosterPalette(
    ground = Color(0xFF5F5F62),
    groundDeep = Color(0xFF4C4C4F),
    edge = Color(0xFF3A3A3D),
    shapeFill = Color(0xFF1D1D1F),
    ghost = Color(0xFF3F3F42),
    extrude = listOf(
        Color(0xFF9A9A9C),
        Color(0xFF7D7D80),
        Color(0xFF626265),
        Color(0xFF4B4B4E),
    ),
    scrap = Color(0xFF8C8C8F),
    wallTint = Color(0xFF7A7A80),
)

private val ArtistPosterPaletteMemoryCache = LruCache<String, ArtistPosterPalette>(32)

/** Pre-generated static 160×160 monochrome film grain tiled across full poster bleed (`0.055f`). */
internal val ArtistPosterGrainBitmap: ImageBitmap by lazy {
    val size = 160
    val pixels = IntArray(size * size)
    val rng = createPosterRandom(hashPosterSeed("folia:tempera:grain160"))
    for (i in pixels.indices) {
        val v = (rng() * 255.0).toInt().coerceIn(0, 255)
        pixels[i] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
    }
    Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
}

internal fun rec709Luma255(color: Color): Float =
    (0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue) * 255f

/**
 * Matches upstream `resolvePosterPaletteSources`: collects up to [maxCount] (default 3) distinct
 * non-blank cover URLs, prioritizing the artist's **top hot songs FIRST**, topping up from
 * `albums`, and falling back to `avatarUrl` only when no song/album covers exist.
 */
internal fun resolveArtistPosterPaletteSources(
    profile: ArtistProfileData,
    maxCount: Int = 3,
): List<String> {
    val out = ArrayList<String>(maxCount)
    val seen = HashSet<String>()
    fun offer(raw: String?) {
        if (out.size >= maxCount) return
        val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return
        val norm = SpatialCoverCache.normalizeUrl(trimmed) ?: trimmed
        if (seen.add(norm)) {
            out += trimmed
        }
    }
    for (song in profile.topSongs) offer(song.coverUrl)
    for (album in profile.albums) offer(album.coverUrl)
    if (out.isEmpty()) offer(profile.avatarUrl)
    return out
}

/**
 * Pure-JVM upstream-aligned 2-color representative hue extractor operating on raw ARGB pixels.
 * Buckets saturated mid-tone pixels into 12 hue sectors (`30°` each) and picks up to 2 well-separated
 * representative hues (`>= 60°` apart) so multi-cover interleaving captures the artist's real palette.
 */
internal fun extractPosterRepresentativeColors(pixels: IntArray): List<Color> {
    if (pixels.isEmpty()) return emptyList()
    val bucketCount = 12
    val sumR = DoubleArray(bucketCount)
    val sumG = DoubleArray(bucketCount)
    val sumB = DoubleArray(bucketCount)
    val sumW = DoubleArray(bucketCount)
    var totalChromaticWeight = 0.0

    for (argb in pixels) {
        val alpha = (argb ushr 24) and 0xFF
        if (alpha < 64) continue
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val maxC = maxOf(r, g, b)
        val minC = minOf(r, g, b)
        val delta = maxC - minC
        val sat = if (maxC > 0.001f) delta / maxC else 0f
        if (sat < 0.12f || delta < 0.06f) continue
        val lum = 0.2126f * r + 0.7152f * g + 0.0722f * b
        if (lum < 0.08f || lum > 0.94f) continue

        var hue = when (maxC) {
            r -> ((g - b) / delta) % 6f
            g -> ((b - r) / delta) + 2f
            else -> ((r - g) / delta) + 4f
        } * 60f
        if (hue < 0f) hue += 360f
        val bucket = (floor(hue / 30f).toInt() % bucketCount + bucketCount) % bucketCount
        // Use HSL lightness (channel-symmetric) rather than Rec.709 luma so saturated reds/blues
        // are weighted identically to saturated greens.
        val lightness = (maxC + minC) * 0.5f
        val midLumaBonus = (1f - abs(lightness - 0.50f) * 1.35f).coerceIn(0.25f, 1f)
        val weight = (sat * sat * 2.4f + sat * 0.6f) * midLumaBonus
        sumR[bucket] += r * weight
        sumG[bucket] += g * weight
        sumB[bucket] += b * weight
        sumW[bucket] += weight
        totalChromaticWeight += weight
    }

    if (totalChromaticWeight <= 0.15) return emptyList()

    fun bucketColor(idx: Int): Color = Color(
        red = (sumR[idx] / sumW[idx]).toFloat().coerceIn(0f, 1f),
        green = (sumG[idx] / sumW[idx]).toFloat().coerceIn(0f, 1f),
        blue = (sumB[idx] / sumW[idx]).toFloat().coerceIn(0f, 1f),
        alpha = 1f,
    )

    val sortedBuckets = (0 until bucketCount)
        .filter { sumW[it] > 0.0 }
        .sortedByDescending { sumW[it] }
    if (sortedBuckets.isEmpty()) return emptyList()

    val firstBucket = sortedBuckets.first()
    val firstColor = bucketColor(firstBucket)
    val secondBucket = sortedBuckets.drop(1).firstOrNull { cand ->
        val diff = abs(cand - firstBucket)
        min(diff, bucketCount - diff) >= 2 && sumW[cand] >= sumW[firstBucket] * 0.12
    } ?: sortedBuckets.getOrNull(1)?.takeIf { sumW[it] >= sumW[firstBucket] * 0.18 }

    return if (secondBucket != null) {
        listOf(firstColor, bucketColor(secondBucket))
    } else {
        listOf(firstColor)
    }
}

/** Exact upstream `interleavePosterColors`: `[c0_0, c1_0, c2_0, c0_1, c1_1, c2_1]`. */
internal fun interleaveArtistPosterColors(perCoverColors: List<List<Color>>): List<Color> {
    if (perCoverColors.isEmpty()) return emptyList()
    val maxSlots = perCoverColors.maxOfOrNull { it.size } ?: 0
    val out = ArrayList<Color>(perCoverColors.size * maxSlots)
    for (slot in 0 until maxSlots) {
        for (cover in perCoverColors) {
            cover.getOrNull(slot)?.let(out::add)
        }
    }
    return out
}

internal fun matchTemperaLuminance(
    mixed: Color,
    targetLuma: Float,
    fallbackRung: Color,
): Color {
    fun scaleToTarget(src: Color): Color? {
        val cur = rec709Luma255(src)
        if (cur <= 0.5f) return null
        val s = targetLuma / cur
        val cand = Color(
            red = (src.red * s).coerceIn(0f, 1f),
            green = (src.green * s).coerceIn(0f, 1f),
            blue = (src.blue * s).coerceIn(0f, 1f),
            alpha = 1f,
        )
        return if (abs(rec709Luma255(cand) - targetLuma) <= 1.5f) cand else null
    }
    scaleToTarget(mixed)?.let { return it }

    // Binary search max hue preservation toward fallbackRung that stays strictly within 1.5 luma.
    var lo = 0f
    var hi = 1f
    var best = fallbackRung
    for (step in 0 until 8) {
        val mid = (lo + hi) * 0.5f
        val trial = scaleToTarget(lerp(fallbackRung, mixed, mid))
        if (trial != null) {
            best = trial
            lo = mid
        } else {
            hi = mid
        }
    }
    return best
}

/**
 * Exact Kotlin port of upstream `resolveBravaisPosterPalette` + `resolveTemperaPalette('gradient')`:
 * - `#2b2b2e` Tempera dark paper + `#f4f4f4` ink
 * - 32% theme blend toward `[accent, secondary, ink, ink]`
 * - Rec.709 luminance sort across 4 tone stops `[0.12, 0.30, 0.52, 0.72]`
 * - 78% chroma mix + exact Rec.709 `matchLuminance` calibration
 * - Produces vivid, distinct per-artist Tempera atmospheres while guaranteeing crisp readability.
 */
internal fun resolveArtistPosterPaletteFromColors(interleavedColors: List<Color>): ArtistPosterPalette {
    if (interleavedColors.size < 2) return DEFAULT_ARTIST_POSTER_PALETTE

    val accent = interleavedColors[0]
    val secondary = interleavedColors[1]
    val themeSlots = listOf(accent, secondary, TEMPERA_POSTER_INK, TEMPERA_POSTER_INK)
    val blended = List(4) { i ->
        lerp(interleavedColors[i % interleavedColors.size], themeSlots[i], TEMPERA_THEME_HUE_MIX)
    }
    val ordered = blended.sortedBy { rec709Luma255(it) }
    val tones = List(4) { i ->
        val rung = lerp(TEMPERA_POSTER_PAPER, TEMPERA_POSTER_INK, TEMPERA_TONE_STOPS[i])
        val mixed = lerp(rung, ordered[i], TEMPERA_CHROMA_MIX)
        matchTemperaLuminance(mixed, targetLuma = rec709Luma255(rung), fallbackRung = rung)
    }
    val tone1 = tones[0]
    val tone2 = tones[1]
    val tone3 = tones[2]

    return ArtistPosterPalette(
        ground = tone2,
        groundDeep = lerp(tone1, tone2, 0.40f),
        edge = lerp(TEMPERA_POSTER_PAPER, tone1, 0.50f),
        shapeFill = lerp(TEMPERA_POSTER_PAPER, tone1, 0.30f),
        ghost = tone1,
        extrude = listOf(
            tone3,
            lerp(tone2, tone3, 0.50f),
            tone2,
            tone1,
        ),
        scrap = tone3,
        wallTint = tone3,
    )
}

internal fun resolveArtistPosterPalette(coverPalette: CoverFluidPalette?): ArtistPosterPalette {
    if (coverPalette == null) return DEFAULT_ARTIST_POSTER_PALETTE
    return resolveArtistPosterPaletteFromColors(
        listOf(coverPalette.primary, coverPalette.accent, coverPalette.secondary),
    )
}

/**
 * Shared hoistable composable resolving upstream's 3-cover interleaved Tempera palette for an artist.
 * Returns `(targetPalette, animatedPalette)` so `BravaisFastTileTable` keys strictly off stable
 * `targetPalette` while `BravaisArtistPosterSeam` smoothly crossfades colors without gray flashes.
 */
@Composable
internal fun rememberArtistPosterPaletteState(
    profile: ArtistProfileData,
): Pair<ArtistPosterPalette, ArtistPosterPalette> {
    val context = LocalContext.current
    val coverSources = remember(profile.topSongs, profile.albums, profile.avatarUrl) {
        resolveArtistPosterPaletteSources(profile, maxCount = 3)
    }
    val cacheKey = remember(profile.sourceType, profile.artistId, profile.artistName, coverSources) {
        "${profile.sourceType.name}:${profile.artistId.ifBlank { profile.artistName }}|${coverSources.joinToString(",")}"
    }
    val baseArtistKey = remember(profile.sourceType, profile.artistId, profile.artistName) {
        "base:${profile.sourceType.name}:${profile.artistId.ifBlank { profile.artistName }}"
    }
    var targetPalette by remember(baseArtistKey) {
        mutableStateOf(
            ArtistPosterPaletteMemoryCache.get(cacheKey)
                ?: ArtistPosterPaletteMemoryCache.get(baseArtistKey)
                ?: DEFAULT_ARTIST_POSTER_PALETTE,
        )
    }

    LaunchedEffect(cacheKey) {
        ArtistPosterPaletteMemoryCache.get(cacheKey)?.let { cached ->
            targetPalette = cached
            return@LaunchedEffect
        }
        if (coverSources.isEmpty()) return@LaunchedEffect

        val resolved = withContext(Dispatchers.IO) {
            val perCoverColors = ArrayList<List<Color>>(coverSources.size)
            for (url in coverSources) {
                val extracted = runCatching {
                    val img = SpatialCoverCache.load(context.applicationContext, url) ?: return@runCatching emptyList()
                    val srcBmp = img.asAndroidBitmap()
                    val swBmp = if (srcBmp.config == Bitmap.Config.HARDWARE) {
                        srcBmp.copy(Bitmap.Config.ARGB_8888, false) ?: return@runCatching emptyList()
                    } else {
                        srcBmp
                    }
                    val scaled = Bitmap.createScaledBitmap(swBmp, 24, 24, true)
                    val pixels = IntArray(24 * 24)
                    scaled.getPixels(pixels, 0, 24, 0, 0, 24, 24)
                    if (scaled !== swBmp) scaled.recycle()
                    if (swBmp !== srcBmp) swBmp.recycle()
                    extractPosterRepresentativeColors(pixels)
                }.getOrDefault(emptyList())
                if (extracted.isNotEmpty()) {
                    perCoverColors += extracted
                }
            }
            val interleaved = interleaveArtistPosterColors(perCoverColors)
            resolveArtistPosterPaletteFromColors(interleaved)
        }
        ArtistPosterPaletteMemoryCache.put(cacheKey, resolved)
        ArtistPosterPaletteMemoryCache.put(baseArtistKey, resolved)
        targetPalette = resolved
    }

    val animSpec = tween<Color>(durationMillis = 420)
    val ground by animateColorAsState(targetPalette.ground, animSpec, label = "posterGround")
    val groundDeep by animateColorAsState(targetPalette.groundDeep, animSpec, label = "posterGroundDeep")
    val edge by animateColorAsState(targetPalette.edge, animSpec, label = "posterEdge")
    val shapeFill by animateColorAsState(targetPalette.shapeFill, animSpec, label = "posterShapeFill")
    val ghost by animateColorAsState(targetPalette.ghost, animSpec, label = "posterGhost")
    val ext0 by animateColorAsState(targetPalette.extrude[0], animSpec, label = "posterExt0")
    val ext1 by animateColorAsState(targetPalette.extrude[1], animSpec, label = "posterExt1")
    val ext2 by animateColorAsState(targetPalette.extrude[2], animSpec, label = "posterExt2")
    val ext3 by animateColorAsState(targetPalette.extrude[3], animSpec, label = "posterExt3")
    val scrap by animateColorAsState(targetPalette.scrap, animSpec, label = "posterScrap")
    val wallTint by animateColorAsState(targetPalette.wallTint, animSpec, label = "posterWallTint")

    val animatedPalette = ArtistPosterPalette(
        ground = ground,
        groundDeep = groundDeep,
        edge = edge,
        shapeFill = shapeFill,
        ghost = ghost,
        extrude = listOf(ext0, ext1, ext2, ext3),
        scrap = scrap,
        wallTint = wallTint,
    )
    return targetPalette to animatedPalette
}

// =============================================================================
// Tempera-language Artist Poster Composable (SpatialUI only)
// =============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BravaisArtistPosterSeam(
    profile: ArtistProfileData,
    isLoading: Boolean,
    showingAllSongs: Boolean,
    albumFilterQuery: String,
    onAlbumFilterChange: (String) -> Unit,
    @Suppress("UNUSED_PARAMETER") onBack: () -> Unit,
    onPlayTopSongs: () -> Unit,
    onShuffleTopSongs: () -> Unit,
    onEnqueueTopSongs: () -> Unit,
    onPlaySong: (TrackItem) -> Unit,
    onToggleAllSongs: () -> Unit,
    onRecenter: () -> Unit,
    onRefresh: () -> Unit,
    visualConfig: SpatialVisualConfig,
    fullWidthDp: Float,
    openWidthDpState: State<Float>,
    viewportH: Dp,
    safeTop: Dp,
    bottomClearance: Dp,
    modifier: Modifier = Modifier,
    contentCrossfadeAlphaState: State<Float>? = null,
    interactionEnabled: Boolean = true,
    bodyFadeModifier: Modifier = Modifier,
    leafFadeResolver: SeamLeafFadeSpanResolver? = null,
    posterPaletteOverride: ArtistPosterPalette? = null,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val spineHeight = viewportH + RotateBleed * 2

    val posterPalette = posterPaletteOverride ?: rememberArtistPosterPaletteState(profile).second
    val portraitFallbackCover = remember(profile.topSongs, profile.albums) {
        profile.topSongs.firstNotNullOfOrNull { it.coverUrl?.takeIf(String::isNotBlank) }
            ?: profile.albums.firstNotNullOfOrNull { it.coverUrl?.takeIf(String::isNotBlank) }
    }

    val compositionSeed = remember(profile.sourceType, profile.artistId, profile.artistName, showingAllSongs) {
        val baseKey = "artist:${profile.sourceType.name}:${profile.artistId.ifBlank { profile.artistName }}"
        if (showingAllSongs) "$baseKey:allSongs" else baseKey
    }
    val composition = remember(compositionSeed) {
        resolveArtistPosterComposition(compositionSeed)
    }
    val topThreeSongs = remember(profile.topSongs) { profile.topSongs.take(3) }
    val scraps = remember(topThreeSongs) {
        scrapWords(topThreeSongs.map { it.title })
    }

    // Load artist portrait / fallback cover asynchronously via SpatialCoverCache
    val portraitUrl = profile.avatarUrl?.takeIf { it.isNotBlank() } ?: portraitFallbackCover
    var portraitBitmap by remember(portraitUrl) {
        mutableStateOf<ImageBitmap?>(
            portraitUrl?.let { SpatialCoverCache.normalizeUrl(it) }?.let { SpatialCoverCache.getMemory(it) },
        )
    }
    LaunchedEffect(portraitUrl) {
        val url = portraitUrl ?: return@LaunchedEffect
        val loaded = SpatialCoverCache.load(context.applicationContext, url)
        if (loaded != null) {
            portraitBitmap = loaded
        }
    }

    // Exact upstream Tempera monochrome filter (`contrast(1.08) brightness(0.72)`) for cutout portrait
    val portraitGrayscaleFilter = remember {
        val sat = ColorMatrix().apply { setSaturation(0f) }
        val contrast = 1.08f
        val brightness = 0.72f
        val offset = (-0.5f * contrast + 0.5f) * 255f * brightness
        val tone = ColorMatrix(
            floatArrayOf(
                contrast * brightness, 0f, 0f, 0f, offset,
                0f, contrast * brightness, 0f, 0f, offset,
                0f, 0f, contrast * brightness, 0f, offset,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        sat.postConcat(tone)
        ColorFilter.colorMatrix(ComposeColorMatrix(sat.array))
    }
    val backdropGrayscaleFilter = remember {
        val sat = ColorMatrix().apply { setSaturation(0f) }
        val dim = ColorMatrix(
            floatArrayOf(
                0.82f, 0f, 0f, 0f, 0f,
                0f, 0.82f, 0f, 0f, 0f,
                0f, 0f, 0.82f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        sat.postConcat(dim)
        ColorFilter.colorMatrix(ComposeColorMatrix(sat.array))
    }
    val layerPaint = remember { ComposePaint() }
    val backdropLayerPaint = remember { ComposePaint().apply { alpha = 0.16f } }

    var filterFieldOpen by remember(profile.artistName) { mutableStateOf(false) }
    var bioExpanded by remember(profile.artistName) { mutableStateOf(false) }
    LaunchedEffect(albumFilterQuery) {
        if (albumFilterQuery.isNotBlank()) filterFieldOpen = true
    }

    val bleedPx = with(density) { RotateBleed.toPx() }
    val viewportHPx = with(density) { viewportH.toPx() }

    val availTitleWidthDp = (fullWidthDp - 52f - if (showingAllSongs) 62f else 36f).coerceAtLeast(180f)
    val cols = estimatePosterNameColumns(profile.artistName)
    val nameFontSp = (availTitleWidthDp / (cols + 0.45f)).coerceIn(28f, 60f)
    val titleExpandFadePx = with(density) { 20.dp.toPx() }
    val buttonExpandFadePx = with(density) { 10.dp.toPx() }

    var posterRootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val isSlitFullyOpen = interactionEnabled && openWidthDpState.value >= fullWidthDp - 2f
    val stereoLiftFactor by animateFloatAsState(
        targetValue = if (isSlitFullyOpen) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "artistPosterStereoLiftFactor",
    )
    val titleMaxLiftDp = XrZLayers.WALL_ARTIST_TITLE - XrZLayers.WALL_COLLECTION_SPINE
    val heroWordMaxLiftDp = XrZLayers.WALL_ARTIST_HERO_WORD - XrZLayers.WALL_COLLECTION_SPINE
    val buttonMaxLiftDp = XrZLayers.WALL_SEAM_BUTTONS - XrZLayers.WALL_COLLECTION_SPINE
    val titleLiftProvider: () -> Float = remember(openWidthDpState, fullWidthDp, titleMaxLiftDp) {
        {
            computeFloatingArtistTitleLiftDp(
                openWidthDp = openWidthDpState.value,
                fullWidthDp = fullWidthDp,
                maxLiftDp = titleMaxLiftDp * stereoLiftFactor,
            )
        }
    }
    val heroWordLiftProvider: () -> Float = remember(openWidthDpState, fullWidthDp, heroWordMaxLiftDp) {
        {
            computeFloatingArtistTitleLiftDp(
                openWidthDp = openWidthDpState.value,
                fullWidthDp = fullWidthDp,
                maxLiftDp = heroWordMaxLiftDp * stereoLiftFactor,
            )
        }
    }
    val buttonLiftProvider: () -> Float = remember(openWidthDpState, fullWidthDp, buttonMaxLiftDp) {
        {
            computeFloatingArtistTitleLiftDp(
                openWidthDp = openWidthDpState.value,
                fullWidthDp = fullWidthDp,
                maxLiftDp = buttonMaxLiftDp * stereoLiftFactor,
            )
        }
    }
    val flatLiftProvider: () -> Float = remember { { 0f } }
    val posterCoordsProvider: () -> LayoutCoordinates? = remember { { posterRootCoords } }

    // Expanding slit matching Desktop `folia-major` (`bravaisFrame.ts`):
    // - Child 0: Background bleed canvas + cutout portrait + decorative collage, wrapped in
    //   `bodyFadeModifier` (`Offscreen` top/bottom + left/right DstIn edge fade).
    // - Child 1: Non-Offscreen safe-area UI layer where Hero Title (+14.dp), Top-3 bold keywords
    //   (+11.dp), and all discrete framed buttons (+8.dp) float genuinely in XR space above their
    //   ground shadows while each leaf clips/feathers pixel-perfectly at perspective-aligned wall edges!
    Layout(
        modifier = modifier
            .height(spineHeight)
            .then(if (isSlitFullyOpen) Modifier else Modifier.clipToBounds()),
        content = {
            // Child 0: Full-bleed Tempera Poster Background (wrapped in bodyFadeModifier)
            Box(
                modifier = Modifier
                    .width(fullWidthDp.dp)
                    .height(spineHeight)
                    .then(bodyFadeModifier)
                    .clipToBounds()
                    .graphicsLayer {
                        val expandAlpha = computePosterExpandAlpha(openWidthDpState.value, fullWidthDp)
                        val crossAlpha = contentCrossfadeAlphaState?.value ?: 1f
                        alpha = (expandAlpha * crossAlpha).coerceIn(0f, 1f)
                    }
                    .onGloballyPositioned { posterRootCoords = it },
            ) {
        // ---------------------------------------------------------------------
        // Layer 1: Full-bleed Tempera Poster Ground, Cutout Portrait & Graphics
        // ---------------------------------------------------------------------
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val posterTop = bleedPx
            val posterH = viewportHPx.coerceAtLeast(320f)

            // 1) Radial Tempera slate ground + right-edge shadow fade into wall
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to posterPalette.ground,
                        0.58f to posterPalette.groundDeep,
                        1.0f to posterPalette.edge,
                    ),
                    center = Offset(w * 0.42f, posterTop + posterH * 0.42f),
                    radius = maxOf(w * 1.15f, posterH * 0.90f),
                ),
            )
            val fadeEdgeColor = lerp(posterPalette.edge, Color.Black, 0.30f)
            drawRect(
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.78f to Color.Transparent,
                        0.90f to fadeEdgeColor.copy(alpha = 0.45f),
                        1.0f to fadeEdgeColor.copy(alpha = 0.96f),
                    ),
                ),
            )

            // Helper to draw center-cropped portrait aligned strictly to the visible poster box
            fun drawAlignedPortrait(
                bmp: ImageBitmap,
                colorFilter: ColorFilter,
                alpha: Float,
            ) {
                val srcW = bmp.width.toFloat().coerceAtLeast(1f)
                val srcH = bmp.height.toFloat().coerceAtLeast(1f)
                val scale = maxOf(w / srcW, posterH / srcH)
                val cropW = w / scale
                val cropH = posterH / scale
                // Exact upstream object-position: 70% 22%
                val srcLeft = ((srcW - cropW) * 0.70f).coerceIn(0f, (srcW - 1f).coerceAtLeast(0f))
                val srcTop = ((srcH - cropH) * 0.22f).coerceIn(0f, (srcH - 1f).coerceAtLeast(0f))
                drawImage(
                    image = bmp,
                    srcOffset = IntOffset(srcLeft.roundToInt(), srcTop.roundToInt()),
                    srcSize = IntSize(
                        width = cropW.roundToInt().coerceIn(1, bmp.width - srcLeft.roundToInt().coerceAtLeast(0)),
                        height = cropH.roundToInt().coerceIn(1, bmp.height - srcTop.roundToInt().coerceAtLeast(0)),
                    ),
                    dstOffset = IntOffset(0, posterTop.roundToInt()),
                    dstSize = IntSize(w.roundToInt().coerceAtLeast(1), posterH.roundToInt().coerceAtLeast(1)),
                    alpha = alpha,
                    colorFilter = colorFilter,
                )
            }

            // 2) Faint full-bleed duotone grayscale portrait backdrop (`mix-blend-mode: color` @ 0.55)
            val bmp = portraitBitmap
            if (bmp != null) {
                drawContext.canvas.saveLayer(
                    androidx.compose.ui.geometry.Rect(0f, posterTop, w, posterTop + posterH),
                    backdropLayerPaint,
                )
                drawAlignedPortrait(bmp, backdropGrayscaleFilter, alpha = 1.0f)
                drawRect(
                    color = posterPalette.wallTint.copy(alpha = 0.55f),
                    topLeft = Offset(0f, posterTop),
                    size = Size(w, posterH),
                    blendMode = BlendMode.Color,
                )
                drawContext.canvas.restore()
                // Soft vertical fade-out over the lower half of the backdrop
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to posterPalette.groundDeep.copy(alpha = 0.55f),
                            0.12f to Color.Transparent,
                            0.36f to Color.Transparent,
                            0.72f to posterPalette.groundDeep.copy(alpha = 0.85f),
                            1.0f to posterPalette.edge.copy(alpha = 0.92f),
                        ),
                        startY = posterTop,
                        endY = posterTop + posterH,
                    ),
                    topLeft = Offset(0f, posterTop),
                    size = Size(w, posterH),
                )
            }

            // 3) Build geometric cutout Path (risen upward above posterTop for -10° tilt bleed!)
            val cutoutPath = Path()
            when (val shape = composition.shape) {
                is BravaisPosterShape.Polygon -> {
                    val risen = risePosterPoints(shape.points, rise = BRAVAIS_POSTER_SHAPE_RISE)
                    risen.forEachIndexed { idx, (pxPct, pyPct) ->
                        val px = (pxPct / 100f) * w
                        val py = posterTop + (pyPct / 100f) * posterH
                        if (idx == 0) cutoutPath.moveTo(px, py) else cutoutPath.lineTo(px, py)
                    }
                    cutoutPath.close()
                }
                is BravaisPosterShape.Circle -> {
                    val r = min(w * 0.34f, posterH * 0.27f)
                    val cx = (shape.cx / 100f) * w
                    val cy = posterTop + (shape.cy / 100f) * posterH
                    cutoutPath.addOval(
                        androidx.compose.ui.geometry.Rect(
                            left = cx - r,
                            top = cy - r,
                            right = cx + r,
                            bottom = cy + r,
                        ),
                    )
                }
            }

            // 4) Offset darker ghost shape
            val ghostXPx = composition.ghostX.dp.toPx()
            val ghostYPx = composition.ghostY.dp.toPx()
            withTransform({
                translate(left = ghostXPx, top = ghostYPx)
            }) {
                drawPath(
                    path = cutoutPath,
                    color = posterPalette.ghost.copy(alpha = 0.85f),
                )
            }

            // 5) Clipped monochrome-duotone halftone portrait (`mix-blend-mode: color` @ 0.55)
            clipPath(cutoutPath) {
                drawContext.canvas.saveLayer(
                    androidx.compose.ui.geometry.Rect(0f, 0f, w, h),
                    layerPaint,
                )
                drawRect(color = posterPalette.shapeFill)
                if (bmp != null) {
                    drawAlignedPortrait(bmp, portraitGrayscaleFilter, alpha = 1.0f)
                }
                // True upstream duotone color tint (`mix-blend-mode: color; opacity: 0.55`)
                drawRect(
                    color = posterPalette.wallTint.copy(alpha = 0.55f),
                    blendMode = BlendMode.Color,
                )
                drawContext.canvas.restore()
                // Top bleed smooth transition so portrait upper edge melts into shapeFill
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(posterPalette.shapeFill, Color.Transparent),
                        startY = posterTop,
                        endY = posterTop + posterH * 0.10f,
                    ),
                    topLeft = Offset(0f, posterTop),
                    size = Size(w, posterH * 0.10f),
                )
                // Halftone dot screen (6.5.dp grid, 0.95.dp white dots)
                val stepPx = 6.5.dp.toPx()
                val dotRadius = 0.95.dp.toPx()
                val dotColor = Color.White.copy(alpha = 0.16f)
                val dotStartY = (posterTop - posterH * 0.15f).coerceAtLeast(0f)
                val dotEndY = (posterTop + posterH * 0.82f).coerceAtMost(h)
                var yy = dotStartY
                while (yy < dotEndY) {
                    var xx = 0f
                    while (xx < w) {
                        drawCircle(color = dotColor, radius = dotRadius, center = Offset(xx, yy))
                        xx += stepPx
                    }
                    yy += stepPx
                }
                // Diagonal bottom-right shade inside cutout (protects white 3D title contrast over bright portraits)
                drawRect(
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.36f to Color(0x18141418),
                            0.72f to Color(0x78141418),
                            1.0f to Color(0xB8141418),
                        ),
                        start = Offset(w * 0.78f, posterTop),
                        end = Offset(w * 0.22f, posterTop + posterH * 0.80f),
                    ),
                )
            }

            // 6) Crisp 1.5.dp white geometric border stroke
            drawPath(
                path = cutoutPath,
                color = Color.White.copy(alpha = 0.90f),
                style = Stroke(width = 1.5.dp.toPx()),
            )

            // 7) Full-bleed tiled 160×160 static film grain (`opacity: 0.055`, covers top/bottom bleed)
            val grainBmp = ArtistPosterGrainBitmap
            val tileSize = grainBmp.width.coerceAtLeast(1)
            var gy = 0
            val maxH = h.roundToInt()
            val maxW = w.roundToInt()
            while (gy < maxH) {
                var gx = 0
                while (gx < maxW) {
                    drawImage(
                        image = grainBmp,
                        topLeft = Offset(gx.toFloat(), gy.toFloat()),
                        alpha = 0.055f,
                    )
                    gx += tileSize
                }
                gy += tileSize
            }

            // 8) Two diagonal white through-lines spanning the entire poster
            composition.through.forEachIndexed { idx, line ->
                val lineY = posterTop + (line.y / 100f) * posterH
                val lineAlpha = if (idx == 0) 0.55f else 0.30f
                withTransform({
                    rotate(degrees = line.deg, pivot = Offset(w * 0.5f, lineY))
                }) {
                    drawLine(
                        color = Color.White.copy(alpha = lineAlpha),
                        start = Offset(-w * 0.25f, lineY),
                        end = Offset(w * 1.25f, lineY),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            }

            // 9) Four sharp viewfinder corner brackets (`┌ ┐ └ ┘`)
            val cornerStroke = 1.5.dp.toPx()
            val cornerColor = Color.White.copy(alpha = 0.74f)
            val cornerLen = 13.dp.toPx()
            val cLeft = 20.dp.toPx()
            val cRight = w - 20.dp.toPx()
            val cTop = posterTop + safeTop.toPx() + 72.dp.toPx()
            val cBottom = posterTop + posterH - bottomClearance.toPx() - 2.dp.toPx()
            // TL
            drawLine(cornerColor, Offset(cLeft, cTop), Offset(cLeft + cornerLen, cTop), cornerStroke)
            drawLine(cornerColor, Offset(cLeft, cTop), Offset(cLeft, cTop + cornerLen), cornerStroke)
            // TR
            drawLine(cornerColor, Offset(cRight - cornerLen, cTop), Offset(cRight, cTop), cornerStroke)
            drawLine(cornerColor, Offset(cRight, cTop), Offset(cRight, cTop + cornerLen), cornerStroke)
            // BL
            drawLine(cornerColor, Offset(cLeft, cBottom), Offset(cLeft + cornerLen, cBottom), cornerStroke)
            drawLine(cornerColor, Offset(cLeft, cBottom - cornerLen), Offset(cLeft, cBottom), cornerStroke)
            // BR
            drawLine(cornerColor, Offset(cRight - cornerLen, cBottom), Offset(cRight, cBottom), cornerStroke)
            drawLine(cornerColor, Offset(cRight, cBottom - cornerLen), Offset(cRight, cBottom), cornerStroke)

            // 10) Tall left & right viewfinder edge brackets
            val finderColor = Color.White.copy(alpha = 0.48f)
            val fTop = posterTop + posterH * 0.30f
            val fBottom = posterTop + posterH * 0.64f
            val fW = 18.dp.toPx()
            val fLeft = 11.dp.toPx()
            val fRight = w - 11.dp.toPx()
            drawLine(finderColor, Offset(fLeft, fTop), Offset(fLeft, fBottom), cornerStroke)
            drawLine(finderColor, Offset(fLeft, fTop), Offset(fLeft + fW, fTop), cornerStroke)
            drawLine(finderColor, Offset(fLeft, fBottom), Offset(fLeft + fW, fBottom), cornerStroke)
            drawLine(finderColor, Offset(fRight, fTop), Offset(fRight, fBottom), cornerStroke)
            drawLine(finderColor, Offset(fRight - fW, fTop), Offset(fRight, fTop), cornerStroke)
            drawLine(finderColor, Offset(fRight - fW, fBottom), Offset(fRight, fBottom), cornerStroke)

            // 11) Twin diagonal-hatched rectangles opposite the portrait
            val hatchW = 30.dp.toPx()
            val hatchH = 22.dp.toPx()
            val hatchGap = 6.dp.toPx()
            val hatchPad = 34.dp.toPx()
            val hatchTop = maxOf(
                posterTop + (composition.hatchY / 100f) * posterH,
                cTop + 14.dp.toPx(),
            )
            val hatchColor = Color.White.copy(alpha = 0.74f)
            val baseX = if (composition.hatchOnRight) {
                w - hatchPad - hatchW * 2f - hatchGap
            } else {
                hatchPad
            }
            for (boxIdx in 0..1) {
                val bx = baseX + boxIdx * (hatchW + hatchGap)
                drawRect(
                    color = hatchColor,
                    topLeft = Offset(bx, hatchTop),
                    size = Size(hatchW, hatchH),
                    style = Stroke(width = 1.4.dp.toPx()),
                )
                val stripeStep = 5.5.dp.toPx()
                val rectPath = Path().apply {
                    addRect(androidx.compose.ui.geometry.Rect(bx, hatchTop, bx + hatchW, hatchTop + hatchH))
                }
                clipPath(rectPath) {
                    var sx = -hatchH
                    while (sx < hatchW + hatchH) {
                        drawLine(
                            color = hatchColor,
                            start = Offset(bx + sx, hatchTop + hatchH),
                            end = Offset(bx + sx + hatchH, hatchTop),
                            strokeWidth = 1.3.dp.toPx(),
                        )
                        sx += stripeStep
                    }
                }
            }
        }

        // ---------------------------------------------------------------------
        // Layer 1.5: Editorial `· · ·` & Giant Tilted Scrap Words (in poster band)
        // ---------------------------------------------------------------------
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(viewportH)
                .offset(y = RotateBleed)
                .clipToBounds(),
        ) {
            // `· · ·` dots
            Text(
                text = "· · ·",
                style = PicoTheme.typography.titleMedium.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 5.sp,
                ),
                color = Color.White.copy(alpha = 0.72f),
                modifier = Modifier.offset(
                    x = (fullWidthDp * (composition.dotsX / 100f)).dp,
                    y = (viewportH.value * (composition.dotsY / 100f)).dp,
                ),
            )

            // Up to 2 giant tilted scrap words tucked into the open collage margin (opposite the cutout)
            scraps.forEachIndexed { idx, word ->
                val spot = composition.scraps.getOrNull(idx) ?: return@forEachIndexed
                val scrapSp = (viewportH.value * (spot.size / 100f)).coerceIn(32f, 64f)
                val rawScrapX = if (composition.hatchOnRight) {
                    (fullWidthDp * (0.94f - spot.x / 100f) - scrapSp * 1.45f)
                        .coerceIn(14f, (fullWidthDp - scrapSp * 1.6f).coerceAtLeast(14f))
                } else {
                    fullWidthDp * (spot.x / 100f)
                }
                val scrapY = viewportH.value * (spot.y / 100f)
                Text(
                    text = word,
                    style = PicoTheme.typography.displaySmall.copy(
                        fontSize = scrapSp.sp,
                        lineHeight = (scrapSp * 1.04f).sp,
                        fontWeight = FontWeight.Black,
                        shadow = Shadow(
                            color = posterPalette.extrude.last().copy(alpha = 0.65f),
                            offset = Offset(scrapSp * 0.12f, scrapSp * 0.12f),
                            blurRadius = 0f,
                        ),
                    ),
                    color = posterPalette.scrap.copy(alpha = (spot.opacity * 0.65f).coerceIn(0.24f, 0.56f)),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .offset(x = rawScrapX.dp, y = scrapY.dp)
                        .graphicsLayer {
                            rotationZ = spot.deg
                        },
                )
            }
        }
            }

            // Child 1: Non-Offscreen Safe-Area Stereo UI Layer (True XR zOffset on titles, Top-3 keywords & clean translucent buttons!)
            val safePadHorizontal = 26.dp
            val contentTop = RotateBleed + safeTop + 34.dp
            val contentBottom = RotateBleed + bottomClearance + 28.dp
            val posterGhostBtnBg = Color(0x28141416)
            val posterGhostActiveBg = Color(0x36FFFFFF)

            Column(
                modifier = Modifier
                    .width(fullWidthDp.dp)
                    .height(spineHeight)
                    .graphicsLayer {
                        val expandAlpha = computePosterExpandAlpha(openWidthDpState.value, fullWidthDp)
                        val crossAlpha = contentCrossfadeAlphaState?.value ?: 1f
                        alpha = (expandAlpha * crossAlpha).coerceIn(0f, 1f)
                    }
                    .padding(
                        top = contentTop,
                        bottom = contentBottom,
                        start = safePadHorizontal,
                        end = safePadHorizontal,
                    ),
            ) {
                // 1) Top Row: clean right-aligned floating `≡ 过滤专辑` button (airy translucent pill, no residual ground fill)
                if (!showingAllSongs) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End,
                    ) {
                        SeamStereoFloatingBox(
                            seamRootCoordsProvider = posterCoordsProvider,
                            leafFadeResolver = leafFadeResolver,
                            liftDpProvider = buttonLiftProvider,
                            expandFadeRectPx = buttonExpandFadePx,
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(32.dp)
                                    .background(
                                        if (filterFieldOpen || albumFilterQuery.isNotBlank()) {
                                            posterGhostActiveBg
                                        } else {
                                            posterGhostBtnBg
                                        },
                                    )
                                    .border(1.1.dp, Color.White.copy(alpha = 0.72f))
                                    .spatialHoverEffect()
                                    .clickable(enabled = interactionEnabled) {
                                        if (filterFieldOpen && albumFilterQuery.isNotBlank()) {
                                            onAlbumFilterChange("")
                                            filterFieldOpen = false
                                        } else {
                                            filterFieldOpen = !filterFieldOpen
                                        }
                                    }
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (albumFilterQuery.isNotBlank()) "× 清除过滤" else "≡ 过滤专辑",
                                    style = PicoTheme.typography.labelMedium.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                // Optional inline sharp album filter input (floats cleanly at button depth)
                if (filterFieldOpen && !showingAllSongs) {
                    Spacer(modifier = Modifier.height(8.dp))
                    SeamStereoFloatingBox(
                        seamRootCoordsProvider = posterCoordsProvider,
                        leafFadeResolver = leafFadeResolver,
                        liftDpProvider = buttonLiftProvider,
                        expandFadeRectPx = buttonExpandFadePx,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .background(Color(0x48141416))
                                .border(1.1.dp, Color.White.copy(alpha = 0.70f))
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (albumFilterQuery.isEmpty()) {
                                    Text(
                                        text = "输入专辑名或年份过滤…",
                                        style = PicoTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                        color = Color.White.copy(alpha = 0.55f),
                                        maxLines = 1,
                                    )
                                }
                                BasicTextField(
                                    value = albumFilterQuery,
                                    onValueChange = onAlbumFilterChange,
                                    singleLine = true,
                                    textStyle = PicoTheme.typography.bodySmall.copy(
                                        color = Color.White,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    cursorBrush = SolidColor(Color.White),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (albumFilterQuery.isNotEmpty()) {
                                Text(
                                    text = "✕",
                                    style = PicoTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                    color = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .clickable(enabled = interactionEnabled) { onAlbumFilterChange("") }
                                        .padding(horizontal = 4.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // 2) Hero Title Block: flat kicker (`歌手` / `全部歌曲`) + stereo-floating (+14.dp) Artist Name
                val kickerText = if (showingAllSongs) "全部歌曲" else "歌手"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SeamStereoFloatingBox(
                        seamRootCoordsProvider = posterCoordsProvider,
                        leafFadeResolver = leafFadeResolver,
                        liftDpProvider = flatLiftProvider,
                        expandFadeRectPx = buttonExpandFadePx,
                    ) {
                        Text(
                            text = kickerText,
                            style = PicoTheme.typography.labelMedium.copy(
                                fontSize = (nameFontSp * 0.28f).coerceIn(12f, 16f).sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp,
                                shadow = Shadow(
                                    color = posterPalette.extrude.last(),
                                    offset = Offset(2.5f, 2.5f),
                                    blurRadius = 0f,
                                ),
                            ),
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier
                                .padding(bottom = (nameFontSp * 0.16f).dp)
                                .graphicsLayer { rotationZ = -3f },
                        )
                    }

                    SeamStereoFloatingBox(
                        seamRootCoordsProvider = posterCoordsProvider,
                        leafFadeResolver = leafFadeResolver,
                        liftDpProvider = titleLiftProvider,
                        expandFadeRectPx = titleExpandFadePx,
                        modifier = Modifier.weight(1f, fill = false),
                        groundShadow = {
                            ExtrudedTemperaTitle(
                                text = profile.artistName,
                                fontSizeSp = nameFontSp,
                                extrudeColors = posterPalette.extrude,
                                layerMode = ExtrudedTitleLayerMode.BASE_SHADOW_AND_EXTRUDE,
                            )
                        },
                    ) {
                        ExtrudedTemperaTitle(
                            text = profile.artistName,
                            fontSizeSp = nameFontSp,
                            extrudeColors = posterPalette.extrude,
                            layerMode = ExtrudedTitleLayerMode.FLOATING_INK_FACE,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 3) Artist Bio + Stats line (flat on poster plane, per-leaf wall-edge faded!)
                SeamStereoFloatingBox(
                    seamRootCoordsProvider = posterCoordsProvider,
                    leafFadeResolver = leafFadeResolver,
                    liftDpProvider = flatLiftProvider,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (profile.description.isNotBlank()) {
                            Text(
                                text = profile.description,
                                style = PicoTheme.typography.bodySmall.copy(
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.5.sp,
                                    fontWeight = FontWeight.Normal,
                                ),
                                color = Color.White.copy(alpha = 0.80f),
                                maxLines = if (bioExpanded) 5 else 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = interactionEnabled) { bioExpanded = !bioExpanded },
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                        }

                        val statsText = buildString {
                            if (isLoading && profile.topSongs.isEmpty()) {
                                append("正在载入歌手档案与作品…")
                            } else {
                                val tracksNum = maxOf(profile.trackCount, profile.allSongs.size, profile.topSongs.size)
                                val albumsNum = maxOf(profile.albumCount, profile.albums.size)
                                if (tracksNum > 0) append("$tracksNum 首歌")
                                if (albumsNum > 0) {
                                    if (isNotEmpty()) append(" · ")
                                    append("$albumsNum 张专辑")
                                }
                                if (isEmpty()) append(profile.sourceType.shortLabel)
                                if (isLoading) append(" · 同步中…")
                            }
                        }
                        Text(
                            text = statsText,
                            style = PicoTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.4.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 4) Overview Top 3 Hot Songs (bold hero keywords pop out +11.dp!) OR All-Songs Giant 3D Count (+14.dp!)
                if (showingAllSongs) {
                    val countVal = maxOf(profile.allSongs.size, profile.topSongs.size)
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SeamStereoFloatingBox(
                            seamRootCoordsProvider = posterCoordsProvider,
                            leafFadeResolver = leafFadeResolver,
                            liftDpProvider = titleLiftProvider,
                            expandFadeRectPx = titleExpandFadePx,
                            groundShadow = {
                                ExtrudedTemperaTitle(
                                    text = countVal.toString(),
                                    fontSizeSp = 52f,
                                    extrudeColors = posterPalette.extrude,
                                    layerMode = ExtrudedTitleLayerMode.BASE_SHADOW_AND_EXTRUDE,
                                )
                            },
                        ) {
                            ExtrudedTemperaTitle(
                                text = countVal.toString(),
                                fontSizeSp = 52f,
                                extrudeColors = posterPalette.extrude,
                                layerMode = ExtrudedTitleLayerMode.FLOATING_INK_FACE,
                            )
                        }
                        SeamStereoFloatingBox(
                            seamRootCoordsProvider = posterCoordsProvider,
                            leafFadeResolver = leafFadeResolver,
                            liftDpProvider = flatLiftProvider,
                            expandFadeRectPx = buttonExpandFadePx,
                        ) {
                            Text(
                                text = "首歌曲",
                                style = PicoTheme.typography.labelMedium.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp,
                                    shadow = Shadow(
                                        color = posterPalette.extrude.last(),
                                        offset = Offset(2f, 2f),
                                        blurRadius = 0f,
                                    ),
                                ),
                                color = Color.White,
                                modifier = Modifier
                                    .padding(bottom = 8.dp)
                                    .graphicsLayer { rotationZ = -3f },
                            )
                        }
                    }
                } else if (topThreeSongs.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        topThreeSongs.forEachIndexed { idx, song ->
                            ArtistPosterTopSongRow(
                                index = idx,
                                track = song,
                                extrudeMidColor = posterPalette.extrude.getOrElse(1) { posterPalette.extrude.last() },
                                extrudeDeepColor = posterPalette.extrude.last(),
                                enabled = interactionEnabled,
                                seamRootCoordsProvider = posterCoordsProvider,
                                leafFadeResolver = leafFadeResolver,
                                heroWordLiftProvider = heroWordLiftProvider,
                                flatLiftProvider = flatLiftProvider,
                                expandFadeRectPx = buttonExpandFadePx,
                                onClick = { onPlaySong(song) },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 5) Primary Tempera Action Row: floating cleanly +8.dp with airy original styling (zero detached ground fill)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Solid white primary split button floating cleanly +8.dp
                    SeamStereoFloatingBox(
                        seamRootCoordsProvider = posterCoordsProvider,
                        leafFadeResolver = leafFadeResolver,
                        liftDpProvider = buttonLiftProvider,
                        expandFadeRectPx = buttonExpandFadePx,
                    ) {
                        Row(
                            modifier = Modifier
                                .height(36.dp)
                                .background(Color.White)
                                .border(1.4.dp, Color.White),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .spatialHoverEffect()
                                    .clickable(enabled = interactionEnabled) { onPlayTopSongs() }
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                OutlinePlayGlyph(tint = Color(0xFF222226), size = 13.dp)
                                Text(
                                    text = if (showingAllSongs) "播放全部" else "播放热门",
                                    style = PicoTheme.typography.labelLarge.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black,
                                    ),
                                    color = Color(0xFF222226),
                                    maxLines = 1,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(18.dp)
                                    .background(Color(0x28000000)),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(32.dp)
                                    .spatialHoverEffect()
                                    .clickable(enabled = interactionEnabled) { onShuffleTopSongs() },
                                contentAlignment = Alignment.Center,
                            ) {
                                PlaybackOrderGlyph(
                                    mode = PlaybackOrderMode.SHUFFLE,
                                    tint = Color(0xFF222226),
                                    size = 14.dp,
                                )
                            }
                        }
                    }

                    // Sharp white-bordered `≡+ 热门歌曲加入队列` floating +8.dp (airy translucent fill)
                    SeamStereoFloatingBox(
                        seamRootCoordsProvider = posterCoordsProvider,
                        leafFadeResolver = leafFadeResolver,
                        liftDpProvider = buttonLiftProvider,
                        expandFadeRectPx = buttonExpandFadePx,
                    ) {
                        Box(
                            modifier = Modifier
                                .height(36.dp)
                                .background(posterGhostBtnBg)
                                .border(1.1.dp, Color.White.copy(alpha = 0.74f))
                                .spatialHoverEffect()
                                .clickable(enabled = interactionEnabled) { onEnqueueTopSongs() }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (showingAllSongs) "≡+ 全部加入队列" else "≡+ 热门歌曲加入队列",
                                style = PicoTheme.typography.labelMedium.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = Color.White,
                                maxLines = 1,
                            )
                        }
                    }

                    // Sharp white-bordered `≡ 全部歌曲` / `← 歌手概览` floating +8.dp (airy translucent fill)
                    SeamStereoFloatingBox(
                        seamRootCoordsProvider = posterCoordsProvider,
                        leafFadeResolver = leafFadeResolver,
                        liftDpProvider = buttonLiftProvider,
                        expandFadeRectPx = buttonExpandFadePx,
                    ) {
                        Box(
                            modifier = Modifier
                                .height(36.dp)
                                .background(if (showingAllSongs) posterGhostActiveBg else posterGhostBtnBg)
                                .border(1.1.dp, Color.White.copy(alpha = 0.74f))
                                .spatialHoverEffect()
                                .clickable(enabled = interactionEnabled) { onToggleAllSongs() }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (showingAllSongs) "← 歌手概览" else "≡ 全部歌曲",
                                style = PicoTheme.typography.labelMedium.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = Color.White,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 6) Secondary Tempera Square Utility Row (`[⌖] [↻]`) floating +8.dp (airy translucent fill)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SeamStereoFloatingBox(
                        seamRootCoordsProvider = posterCoordsProvider,
                        leafFadeResolver = leafFadeResolver,
                        liftDpProvider = buttonLiftProvider,
                        expandFadeRectPx = buttonExpandFadePx,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(posterGhostBtnBg)
                                .border(1.0.dp, Color.White.copy(alpha = 0.68f))
                                .spatialHoverEffect()
                                .clickable(enabled = interactionEnabled) { onRecenter() },
                            contentAlignment = Alignment.Center,
                        ) {
                            InwardCrosshairGlyph(tint = Color.White, size = 14.dp)
                        }
                    }
                    SeamStereoFloatingBox(
                        seamRootCoordsProvider = posterCoordsProvider,
                        leafFadeResolver = leafFadeResolver,
                        liftDpProvider = buttonLiftProvider,
                        expandFadeRectPx = buttonExpandFadePx,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(posterGhostBtnBg)
                                .border(1.0.dp, Color.White.copy(alpha = 0.68f))
                                .spatialHoverEffect()
                                .clickable(enabled = interactionEnabled) { onRefresh() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "↻",
                                style = PicoTheme.typography.titleSmall.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = Color.White,
                            )
                        }
                    }
                }
            }
        },
    ) { measurables, constraints ->
        val fullW = with(density) { fullWidthDp.dp.roundToPx() }.coerceAtLeast(1)
        val openW = with(density) { openWidthDpState.value.dp.roundToPx() }.coerceIn(0, fullW)
        val h = constraints.maxHeight.coerceAtLeast(1)
        val bgPlaceable = measurables[0].measure(Constraints.fixed(fullW, h))
        val uiPlaceable = measurables[1].measure(Constraints.fixed(fullW, h))
        layout(width = openW, height = h) {
            if (openW > 0) {
                val baseX = (openW - fullW) / 2
                bgPlaceable.place(x = baseX, y = 0)
                uiPlaceable.place(x = baseX, y = 0)
            }
        }
    }
}

private enum class ExtrudedTitleLayerMode {
    FULL,
    BASE_SHADOW_AND_EXTRUDE,
    FLOATING_INK_FACE,
}

/**
 * Upstream Tempera 3D-extruded gradient title with optional XR stereo layer split:
 * - [BASE_SHADOW_AND_EXTRUDE]: renders the soft cast shadow + 4 stepped diagonal extrude layers
 *   resting on the Tempera poster surface.
 * - [FLOATING_INK_FACE]: renders the luminous white-to-silver gradient face physically lifted `+14.dp`
 *   in front of the poster for real binocular XR depth parallax.
 */
@Composable
private fun ExtrudedTemperaTitle(
    text: String,
    fontSizeSp: Float,
    extrudeColors: List<Color>,
    modifier: Modifier = Modifier,
    layerMode: ExtrudedTitleLayerMode = ExtrudedTitleLayerMode.FULL,
) {
    val baseStyle = PicoTheme.typography.displayMedium.copy(
        fontSize = fontSizeSp.sp,
        lineHeight = (fontSizeSp * 1.02f).sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 0.3.sp,
        fontFeatureSettings = "tnum",
    )
    val step1 = (fontSizeSp * 0.025f).dp
    val step2 = (fontSizeSp * 0.050f).dp
    val step3 = (fontSizeSp * 0.075f).dp
    val step4 = (fontSizeSp * 0.100f).dp

    Box(modifier = modifier) {
        if (layerMode == ExtrudedTitleLayerMode.FULL || layerMode == ExtrudedTitleLayerMode.BASE_SHADOW_AND_EXTRUDE) {
            // Soft drop shadow behind deepest extrude
            Text(
                text = text,
                style = baseStyle,
                color = Color.Black.copy(alpha = 0.34f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.offset(x = step4 * 1.35f, y = step4 * 1.45f),
            )
            // 4 diagonal extrude steps (deepest -> lightest)
            val steps = listOf(step4, step3, step2, step1)
            for (i in 3 downTo 0) {
                val col = extrudeColors.getOrElse(i) { Color(0xFF626265) }
                Text(
                    text = text,
                    style = baseStyle,
                    color = col,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.offset(x = steps[3 - i], y = steps[3 - i]),
                )
            }
        }
        if (layerMode == ExtrudedTitleLayerMode.FULL || layerMode == ExtrudedTitleLayerMode.FLOATING_INK_FACE) {
            // Top white-to-silver vertical gradient ink face
            Text(
                text = text,
                style = baseStyle.copy(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White,
                            0.40f to Color.White,
                            1.0f to Color(0xFFC9C9CC),
                        ),
                    ),
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ArtistPosterTopSongRow(
    index: Int,
    track: TrackItem,
    extrudeMidColor: Color,
    extrudeDeepColor: Color,
    enabled: Boolean,
    seamRootCoordsProvider: () -> LayoutCoordinates?,
    leafFadeResolver: SeamLeafFadeSpanResolver?,
    heroWordLiftProvider: () -> Float,
    flatLiftProvider: () -> Float,
    expandFadeRectPx: Float,
    onClick: () -> Unit,
) {
    val segments = remember(track.title) { splitHeroWord(track.title) }
    val heroIdx = remember(segments) { segments.indexOfFirst { it.isHero } }
    val prefixText = remember(segments, heroIdx) {
        if (heroIdx < 0) track.title else segments.subList(0, heroIdx).joinToString("") { it.text }
    }
    val heroText = remember(segments, heroIdx) {
        if (heroIdx < 0) "" else segments[heroIdx].text
    }
    val suffixText = remember(segments, heroIdx) {
        if (heroIdx < 0 || heroIdx >= segments.lastIndex) ""
        else segments.subList(heroIdx + 1, segments.size).joinToString("") { it.text }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .spatialHoverEffect()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SeamStereoFloatingBox(
            seamRootCoordsProvider = seamRootCoordsProvider,
            leafFadeResolver = leafFadeResolver,
            liftDpProvider = flatLiftProvider,
        ) {
            Text(
                text = (index + 1).toString().padStart(2, '0'),
                style = PicoTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black,
                    fontFeatureSettings = "tnum",
                ),
                color = Color.White.copy(alpha = 0.56f),
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.Bottom,
        ) {
            if (prefixText.isNotEmpty()) {
                SeamStereoFloatingBox(
                    seamRootCoordsProvider = seamRootCoordsProvider,
                    leafFadeResolver = leafFadeResolver,
                    liftDpProvider = flatLiftProvider,
                    modifier = if (heroText.isEmpty()) Modifier.weight(1f, fill = false) else Modifier,
                ) {
                    Text(
                        text = prefixText,
                        style = PicoTheme.typography.titleSmall.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = Color(0xFFE4E4E8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (heroText.isNotEmpty()) {
                // Bold hero keyword floats physically +11.dp forward above its hard diagonal shadow!
                val heroStyle = PicoTheme.typography.headlineSmall.copy(
                    fontSize = 23.sp,
                    lineHeight = 25.sp,
                    fontWeight = FontWeight.Black,
                )
                SeamStereoFloatingBox(
                    seamRootCoordsProvider = seamRootCoordsProvider,
                    leafFadeResolver = leafFadeResolver,
                    liftDpProvider = heroWordLiftProvider,
                    expandFadeRectPx = expandFadeRectPx,
                    groundShadow = {
                        // Upstream 2-step Tempera extrude shadow (`extrude[3]` + `extrude[1]`)
                        Box {
                            Text(
                                text = heroText,
                                style = heroStyle,
                                color = extrudeDeepColor,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.offset(x = 3.2.dp, y = 3.4.dp),
                            )
                            Text(
                                text = heroText,
                                style = heroStyle,
                                color = extrudeMidColor,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.offset(x = 1.6.dp, y = 1.7.dp),
                            )
                        }
                    },
                ) {
                    Text(
                        text = heroText,
                        style = heroStyle,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            if (suffixText.isNotEmpty()) {
                SeamStereoFloatingBox(
                    seamRootCoordsProvider = seamRootCoordsProvider,
                    leafFadeResolver = leafFadeResolver,
                    liftDpProvider = flatLiftProvider,
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    Text(
                        text = suffixText,
                        style = PicoTheme.typography.titleSmall.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = Color(0xFFE4E4E8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
