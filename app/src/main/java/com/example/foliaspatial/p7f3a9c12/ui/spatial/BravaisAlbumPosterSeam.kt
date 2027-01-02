package com.example.foliaspatial.p7f3a9c12.ui.spatial

import android.graphics.Bitmap
import android.graphics.Paint as AndroidPaint
import android.graphics.Typeface
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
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
import com.example.foliaspatial.p7f3a9c12.model.PlaybackOrderMode
import com.example.foliaspatial.p7f3a9c12.model.PlaylistTile
import com.example.foliaspatial.p7f3a9c12.model.TrackItem
import com.example.foliaspatial.p7f3a9c12.ui.components.InwardCrosshairGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.OutlinePlayGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.PlaybackOrderGlyph
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// =============================================================================
// Upstream `folia-major v0.8.6` Album Poster (`BravaisSeamAlbumPoster`) Core
// Mirrors: bravaisPosterComposition.ts, bravaisPosterPalette.ts,
//          bravaisAlbumWall.ts, BravaisSeamAlbumPoster.tsx, bravaisAlbumPoster.css
// =============================================================================

internal const val ALBUM_POSTER_TILT_DEG = -10f

internal enum class AlbumGhostSide { LEFT, RIGHT }

internal data class BravaisAlbumComposition(
    val coverDeg: Float,
    val tapeX: Float,
    val tapeDeg: Float,
    val dividerLeft: Float,
    val dividerRight: Float,
    val underlinePct: Float,
    val heroXEm: Float,
    val heroYEm: Float,
    val heroDeg: Float,
    val ghostSide: AlbumGhostSide,
)

internal data class BravaisAlbumPosterPalette(
    val paper: Color,
    val ink: Color,
    val block: Color,
    val blockDeep: Color,
    val title: Color,
    val extrude: List<Color>,
    val accent: Color,
)

internal enum class AlbumWallArtMode {
    NONE,
    MOSAIC,
    SHARD,
}

internal data class AlbumWallArtPlan(
    val mode: AlbumWallArtMode,
    val mosaicCoverUrl: String? = null,
    val shardTrackIndices: Set<Int> = emptySet(),
)

internal data class NormalizedCoverCrop(
    val u0: Float,
    val v0: Float,
    val u1: Float,
    val v1: Float,
)

private val ALBUM_PAPER_BASE = Color(0xFFEFE9DC)
private val ALBUM_INK_BASE = Color(0xFF141210)
private val ALBUM_TONE_STOPS = floatArrayOf(0.12f, 0.30f, 0.52f, 0.72f)
private const val ALBUM_THEME_HUE_MIX = 0.32f
private const val ALBUM_CHROMA_MIX = 0.78f

internal val DEFAULT_ALBUM_POSTER_PALETTE = BravaisAlbumPosterPalette(
    paper = Color(0xFFEFE9DC),
    ink = Color(0xFF141210),
    block = Color(0xFF22305F),
    blockDeep = Color(0xFF1A223E),
    title = Color(0xFFECDCAE),
    extrude = listOf(
        Color(0xFFB9A679),
        Color(0xFF8A7C5B),
        Color(0xFF4A4560),
        Color(0xFF18224A),
    ),
    accent = Color(0xFFE4462B),
)

private val AlbumPosterPaletteMemoryCache = LruCache<String, BravaisAlbumPosterPalette>(32)

/**
 * Exact 13-draw deterministic port of upstream `resolveAlbumComposition(seed)`
 * (`bravaisPosterComposition.ts:144-160`).
 */
internal fun resolveAlbumComposition(seed: String): BravaisAlbumComposition {
    val random = createPosterRandom(hashPosterSeed("album:$seed"))
    fun between(minVal: Float, maxVal: Float): Float =
        minVal + (maxVal - minVal) * random().toFloat()
    fun sign(): Float = if (random() < 0.5) -1f else 1f

    val high = between(44f, 50f)            // #1
    val low = between(56f, 62f)             // #2
    val leftHigh = random() < 0.5           // #3
    val coverDeg = between(2.5f, 6f) * sign() // #4, #5
    val tapeX = between(28f, 58f)           // #6
    val tapeDeg = between(-5f, 5f)          // #7
    val underline = between(38f, 62f)       // #8
    val heroX = between(0.04f, 0.12f)       // #9
    val heroY = between(0.12f, 0.22f)       // #10
    val heroDeg = between(2f, 7f) * sign()  // #11, #12
    val ghostSide = if (random() < 0.5) AlbumGhostSide.LEFT else AlbumGhostSide.RIGHT // #13

    return BravaisAlbumComposition(
        coverDeg = coverDeg,
        tapeX = tapeX,
        tapeDeg = tapeDeg,
        dividerLeft = if (leftHigh) high else low,
        dividerRight = if (leftHigh) low else high,
        underlinePct = underline,
        heroXEm = heroX,
        heroYEm = heroY,
        heroDeg = heroDeg,
        ghostSide = ghostSide,
    )
}

private fun isWideCjkCodePoint(cp: Int): Boolean =
    (cp in 0x3040..0x30FF) ||
        (cp in 0x4E00..0x9FFF) ||
        (cp in 0x3400..0x4DBF) ||
        (cp in 0xAC00..0xD7AF) ||
        (cp in 0xFF00..0xFFEF)

private fun rawColumnsOf(text: String): Float {
    var cols = 0f
    var i = 0
    while (i < text.length) {
        val cp = text.codePointAt(i)
        cols += if (isWideCjkCodePoint(cp)) 1.02f else 0.62f
        i += Character.charCount(cp)
    }
    return cols
}

/**
 * Exact upstream `titleColumns(title)` (`BravaisSeamAlbumPoster.tsx`):
 * fits title into `<= 3` lines without splitting the longest non-CJK word.
 */
internal fun estimateAlbumTitleColumns(title: String): Float {
    val trimmed = title.trim()
    if (trimmed.isEmpty()) return 2f
    val longestNonCjk = trimmed.split(Regex("\\s+"))
        .filter { word ->
            word.isNotEmpty() && word.codePoints().noneMatch(::isWideCjkCodePoint)
        }
        .maxOfOrNull(::rawColumnsOf) ?: 0f
    return maxOf(2f, longestNonCjk, rawColumnsOf(trimmed) / 3f)
}

/** Exact upstream `ghost` watermark: last single codepoint of the hero word (or full title). */
internal fun extractAlbumGhostChar(title: String): String {
    val trimmed = title.trim()
    if (trimmed.isEmpty()) return ""
    val hero = splitHeroWord(trimmed).firstOrNull { it.isHero }?.text?.trim()
    val src = hero?.takeIf { it.isNotEmpty() } ?: trimmed
    val lastCp = src.codePointBefore(src.length)
    return String(Character.toChars(lastCp))
}

/**
 * Extracts up to [maxColors] (default 5) well-separated representative cover hues so
 * even a small vivid highlight on the album cover is captured for the Tempera accent!
 */
internal fun extractAlbumRepresentativeColors(
    pixels: IntArray,
    maxColors: Int = 5,
): List<Color> {
    if (pixels.isEmpty()) return emptyList()
    val bucketCount = 12
    val sumR = DoubleArray(bucketCount)
    val sumG = DoubleArray(bucketCount)
    val sumB = DoubleArray(bucketCount)
    val sumW = DoubleArray(bucketCount)
    var darkR = 0.0
    var darkG = 0.0
    var darkB = 0.0
    var darkW = 0.0
    var totalChromatic = 0.0

    for (argb in pixels) {
        val alpha = (argb ushr 24) and 0xFF
        if (alpha < 128) continue
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val maxC = maxOf(r, g, b)
        val minC = minOf(r, g, b)
        val delta = maxC - minC
        val sat = if (maxC > 0.001f) delta / maxC else 0f
        val lightness = (maxC + minC) * 0.5f

        if (lightness < 0.45f) {
            val w = 0.4 + sat * 1.2
            darkR += r * w
            darkG += g * w
            darkB += b * w
            darkW += w
        }

        if (sat < 0.12f || delta < 0.06f) continue
        if (lightness < 0.06f || lightness > 0.95f) continue

        var hue = when (maxC) {
            r -> ((g - b) / delta) % 6f
            g -> ((b - r) / delta) + 2f
            else -> ((r - g) / delta) + 4f
        } * 60f
        if (hue < 0f) hue += 360f
        val bucket = (floor(hue / 30f).toInt() % bucketCount + bucketCount) % bucketCount
        val midBonus = (1f - abs(lightness - 0.52f) * 1.25f).coerceIn(0.28f, 1f)
        val weight = (sat * sat * 2.5f + sat * 0.7f) * midBonus
        sumR[bucket] += r * weight
        sumG[bucket] += g * weight
        sumB[bucket] += b * weight
        sumW[bucket] += weight
        totalChromatic += weight
    }

    if (totalChromatic <= 0.12) return emptyList()

    fun bucketColor(idx: Int): Color = Color(
        red = (sumR[idx] / sumW[idx]).toFloat().coerceIn(0f, 1f),
        green = (sumG[idx] / sumW[idx]).toFloat().coerceIn(0f, 1f),
        blue = (sumB[idx] / sumW[idx]).toFloat().coerceIn(0f, 1f),
        alpha = 1f,
    )

    val sorted = (0 until bucketCount)
        .filter { sumW[it] > 0.0 }
        .sortedByDescending { sumW[it] }
    val pickedBuckets = mutableListOf<Int>()
    for (cand in sorted) {
        if (pickedBuckets.size >= maxColors) break
        val separated = pickedBuckets.all { prev ->
            val d = abs(cand - prev)
            min(d, bucketCount - d) >= 2
        }
        if (separated) pickedBuckets += cand
    }
    if (pickedBuckets.size < maxColors) {
        for (cand in sorted) {
            if (pickedBuckets.size >= maxColors) break
            if (cand !in pickedBuckets) pickedBuckets += cand
        }
    }
    val out = pickedBuckets.map(::bucketColor).toMutableList()
    if (out.size < maxColors && darkW > 0.5) {
        out += Color(
            red = (darkR / darkW).toFloat().coerceIn(0f, 1f),
            green = (darkG / darkW).toFloat().coerceIn(0f, 1f),
            blue = (darkB / darkW).toFloat().coerceIn(0f, 1f),
            alpha = 1f,
        )
    }
    return out.take(maxColors)
}

private fun hsvSaturation(c: Color): Float {
    val maxC = maxOf(c.red, c.green, c.blue)
    if (maxC <= 0.0001f) return 0f
    val minC = minOf(c.red, c.green, c.blue)
    return (maxC - minC) / maxC
}

private fun normalizedRgbDistance(a: Color, b: Color): Float {
    val dr = (a.red - b.red) * 255f
    val dg = (a.green - b.green) * 255f
    val db = (a.blue - b.blue) * 255f
    return (kotlin.math.sqrt(dr * dr + dg * dg + db * db) / 441.67f).coerceIn(0f, 1f)
}

/**
 * Exact Kotlin port of upstream `resolveBravaisAlbumPalette` (`bravaisPosterPalette.ts`):
 * - Light Tempera paper (`#efe9dc`) -> dark ink (`#141210`) ramp sorted DESCENDING by Rec.709 luma
 * - `block` = darkest tone pulled 25% toward `#141210`
 * - `accent` = color maximizing `hsvSaturation(c) * distanceToBlock(c)` across non-darkest tones + raw colors
 * - `title` = warm paper tinted 12% toward `accent`, with 4 hard extrude steps into `block`/`ink`
 * - `paper` = warm `#efe9dc` tinted 6% toward lightest tone.
 */
internal fun resolveBravaisAlbumPaletteFromColors(colors: List<Color>): BravaisAlbumPosterPalette {
    if (colors.size < 2) return DEFAULT_ALBUM_POSTER_PALETTE

    val accentSeed = colors[0]
    val secondarySeed = colors[1]
    val themeSlots = listOf(accentSeed, secondarySeed, ALBUM_INK_BASE, ALBUM_INK_BASE)
    val blended = List(4) { i ->
        lerp(colors[i % colors.size], themeSlots[i], ALBUM_THEME_HUE_MIX)
    }
    // Light paper (#efe9dc) -> dark ink (#141210): sort DESCENDING (lightest -> darkest)!
    val ordered = blended.sortedByDescending { rec709Luma255(it) }
    val tones = List(4) { i ->
        val rung = lerp(ALBUM_PAPER_BASE, ALBUM_INK_BASE, ALBUM_TONE_STOPS[i])
        val mixed = lerp(rung, ordered[i], ALBUM_CHROMA_MIX)
        matchTemperaLuminance(mixed, targetLuma = rec709Luma255(rung), fallbackRung = rung)
    }
    val darkest = tones.minBy { rec709Luma255(it) }
    val block = lerp(darkest, ALBUM_INK_BASE, 0.25f)
    val accentCandidates = tones.filter { it != darkest } + colors
    val accent = accentCandidates.maxByOrNull { c ->
        hsvSaturation(c) * normalizedRgbDistance(c, block)
    } ?: accentSeed
    val title = lerp(ALBUM_PAPER_BASE, accent, 0.12f)
    val paper = lerp(ALBUM_PAPER_BASE, tones[0], 0.06f)

    return BravaisAlbumPosterPalette(
        paper = paper,
        ink = ALBUM_INK_BASE,
        block = block,
        blockDeep = lerp(block, ALBUM_INK_BASE, 0.45f),
        title = title,
        extrude = listOf(
            lerp(title, block, 0.25f),
            lerp(title, block, 0.45f),
            lerp(title, block, 0.65f),
            lerp(block, ALBUM_INK_BASE, 0.30f),
        ),
        accent = accent,
    )
}

/**
 * Resolves the exact upstream `.has-album-wall` rendering strategy (`bravaisAlbumWall.ts`):
 * - Single-cover album (<= 1 distinct cover across tracks): **MOSAIC** (giant continuous album artwork
 *   mapped across every `12×8` Bravais block!).
 * - Multi-cover album (>= 2 distinct covers): **SHARD** (first occurrence of each cover renders normally;
 *   repeated covers or coverless tracks become zoomed `2.0..3.5×` `block ↔ accent` duotone halftone shards!).
 */
internal fun resolveAlbumWallArtPlan(
    tile: PlaylistTile,
    tracks: List<TrackItem>,
): AlbumWallArtPlan {
    val albumCoverRaw = tile.localCoverPath?.takeIf { it.isNotBlank() } ?: tile.coverUrl?.takeIf { it.isNotBlank() }
    val albumCoverNorm = SpatialCoverCache.normalizeUrl(albumCoverRaw)
    val ownCovers = LinkedHashSet<String>()
    for (t in tracks) {
        val norm = SpatialCoverCache.normalizeUrl(t.coverUrl)
        if (!norm.isNullOrBlank()) ownCovers += norm
    }
    val singleCover = ownCovers.size == 0 ||
        (ownCovers.size == 1 && (albumCoverNorm.isNullOrBlank() || ownCovers.contains(albumCoverNorm)))

    if (singleCover) {
        val mosaicUrl = albumCoverRaw ?: tracks.firstNotNullOfOrNull { it.coverUrl?.takeIf(String::isNotBlank) }
        return if (!mosaicUrl.isNullOrBlank()) {
            AlbumWallArtPlan(mode = AlbumWallArtMode.MOSAIC, mosaicCoverUrl = mosaicUrl)
        } else {
            AlbumWallArtPlan(mode = AlbumWallArtMode.NONE)
        }
    }

    val seen = HashSet<String>()
    val shardIndices = HashSet<Int>()
    tracks.forEachIndexed { idx, track ->
        val norm = SpatialCoverCache.normalizeUrl(track.coverUrl)
        if (norm.isNullOrBlank()) {
            shardIndices += idx
        } else if (!seen.add(norm)) {
            shardIndices += idx
        }
    }
    return AlbumWallArtPlan(
        mode = AlbumWallArtMode.SHARD,
        mosaicCoverUrl = albumCoverRaw,
        shardTrackIndices = shardIndices,
    )
}

/**
 * Exact upstream `mosaicPlacement` (`bravaisAlbumWall.ts`): computes normalized `[u0..u1] × [v0..v1]`
 * crop inside a square album cover spanning the full `12×8` Bravais block width, vertically centered.
 */
internal fun computeAlbumMosaicNormalizedCrop(
    cellX: Float,
    cellY: Float,
    cellCols: Float,
    cellRows: Float,
    cellPitchDp: Float = ICE_SKATE_CELL_PITCH_DP,
    gapDp: Float = ICE_SKATE_GAP_DP,
): NormalizedCoverCrop {
    val blockW = ICE_SKATE_BLOCK_COLS * cellPitchDp - gapDp
    val blockH = ICE_SKATE_BLOCK_ROWS * cellPitchDp - gapDp
    val mosaicSize = max(blockW, blockH).coerceAtLeast(1f)
    val imgOffX = (blockW - mosaicSize) * 0.5f
    val imgOffY = (blockH - mosaicSize) * 0.5f

    val tileX = cellX * cellPitchDp
    val tileY = cellY * cellPitchDp
    val tileW = (cellCols * cellPitchDp - gapDp).coerceAtLeast(1f)
    val tileH = (cellRows * cellPitchDp - gapDp).coerceAtLeast(1f)

    val u0 = ((tileX - imgOffX) / mosaicSize).coerceIn(0f, 1f)
    val v0 = ((tileY - imgOffY) / mosaicSize).coerceIn(0f, 1f)
    val u1 = ((tileX + tileW - imgOffX) / mosaicSize).coerceIn(u0, 1f)
    val v1 = ((tileY + tileH - imgOffY) / mosaicSize).coerceIn(v0, 1f)
    return NormalizedCoverCrop(u0 = u0, v0 = v0, u1 = u1, v1 = v1)
}

private val SHARD_FALLBACK_SPOTS = listOf(
    0.50f to 0.50f,
    0.35f to 0.40f,
    0.65f to 0.60f,
    0.40f to 0.65f,
    0.60f to 0.35f,
)

/**
 * Upstream `findCoverSpots` (`bravaisAlbumWall.ts`): slides a 20% window over L1 luminance gradient
 * energy on a downsampled cover and picks up to 6 non-overlapping visual interest centers.
 */
internal fun findAlbumCoverFocalSpots(pixels: IntArray, side: Int): List<Pair<Float, Float>> {
    if (side < 6 || pixels.size < side * side) return SHARD_FALLBACK_SPOTS
    val lum = FloatArray(side * side) { i ->
        val argb = pixels[i]
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        0.2126f * r + 0.7152f * g + 0.0722f * b
    }
    val energy = FloatArray(side * side)
    for (y in 1 until side - 1) {
        val row = y * side
        for (x in 1 until side - 1) {
            val dx = abs(lum[row + x + 1] - lum[row + x - 1])
            val dy = abs(lum[row + x + side] - lum[row + x - side])
            energy[row + x] = dx + dy
        }
    }
    val win = max(4, (side / 5f).roundToInt())
    val step = max(2, (win / 2f).roundToInt())
    val minDist = win.toFloat() / side.toFloat()
    val candidates = ArrayList<Triple<Float, Float, Float>>()
    var wy = 0
    while (wy <= side - win) {
        var wx = 0
        while (wx <= side - win) {
            var sum = 0f
            for (dy in 0 until win) {
                val base = (wy + dy) * side + wx
                for (dx in 0 until win) {
                    sum += energy[base + dx]
                }
            }
            if (sum > 0.01f) {
                candidates += Triple((wx + win * 0.5f) / side, (wy + win * 0.5f) / side, sum)
            }
            wx += step
        }
        wy += step
    }
    if (candidates.isEmpty()) return SHARD_FALLBACK_SPOTS
    candidates.sortByDescending { it.third }
    val picked = ArrayList<Pair<Float, Float>>(6)
    for ((cx, cy, _) in candidates) {
        if (picked.size >= 6) break
        if (picked.all { (px, py) -> max(abs(cx - px), abs(cy - py)) >= minDist }) {
            picked += cx to cy
        }
    }
    return picked.ifEmpty { SHARD_FALLBACK_SPOTS }
}

/**
 * Exact upstream `shardPlacement`: deterministically picks a focal spot and zooms `2.0..3.5×`
 * into the cover, returning normalized `[u0..u1] × [v0..v1]` crop coordinates for the tile.
 */
internal fun computeAlbumShardNormalizedCrop(
    itemKey: String,
    tileW: Float,
    tileH: Float,
    spots: List<Pair<Float, Float>> = SHARD_FALLBACK_SPOTS,
): NormalizedCoverCrop {
    val list = spots.ifEmpty { SHARD_FALLBACK_SPOTS }
    val random = createPosterRandom(hashPosterSeed("shard:$itemKey"))
    val spot = list[(random() * list.size).toInt().coerceIn(0, list.lastIndex)]
    val zoom = 2.0f + 1.5f * random().toFloat()
    val w = tileW.coerceAtLeast(1f)
    val h = tileH.coerceAtLeast(1f)
    val size = max(w, h) * zoom
    val spanU = (w / size).coerceIn(0.05f, 1f)
    val spanV = (h / size).coerceIn(0.05f, 1f)
    val u0 = (spot.first - spanU * 0.5f).coerceIn(0f, (1f - spanU).coerceAtLeast(0f))
    val v0 = (spot.second - spanV * 0.5f).coerceIn(0f, (1f - spanV).coerceAtLeast(0f))
    return NormalizedCoverCrop(
        u0 = u0,
        v0 = v0,
        u1 = (u0 + spanU).coerceAtMost(1f),
        v1 = (v0 + spanV).coerceAtMost(1f),
    )
}

internal fun resolveAlbumArtistNames(
    tile: PlaylistTile,
    tracks: List<TrackItem>,
    activeArtistFallback: String = "",
): List<String> {
    val raw = tile.albumArtist.trim()
        .ifBlank {
            tracks.firstOrNull { it.artist.isNotBlank() && it.artist != "未知艺人" }?.artist.orEmpty()
        }
        .ifBlank {
            if (!Regex("^\\d{4}$").matches(tile.subtitle.trim()) &&
                !tile.subtitle.contains("首") &&
                !tile.subtitle.contains("专辑")
            ) {
                tile.subtitle.trim()
            } else {
                ""
            }
        }
        .ifBlank { activeArtistFallback.trim() }
    if (raw.isBlank()) return emptyList()
    return raw.split("/", "、", "&", " feat. ", " Feat. ")
        .map { it.trim() }
        .filter { it.isNotEmpty() && it != "未知艺人" }
        .distinct()
        .take(6)
}

internal fun formatAlbumTotalDuration(tracks: List<TrackItem>): String {
    val totalSec = (tracks.sumOf { it.durationMs.coerceAtLeast(0L) } / 1000L).toInt()
    if (totalSec <= 0) return ""
    val hours = totalSec / 3600
    val mins = (totalSec % 3600) / 60
    val secs = totalSec % 60
    return if (hours > 0) {
        "${hours}小时${mins}分"
    } else {
        "${mins}分${secs.toString().padStart(2, '0')}秒"
    }
}

/**
 * Shared hoistable composable resolving upstream's light-paper/dark-block Tempera Album Palette.
 * Samples the album cover (up to 5 colors for vibrant accent discovery) + up to 2 track covers,
 * returning `(targetPalette, animatedPalette)` with per-album memory caching.
 */
@Composable
internal fun rememberAlbumPosterPaletteState(
    tile: PlaylistTile,
    tracks: List<TrackItem>,
): Pair<BravaisAlbumPosterPalette, BravaisAlbumPosterPalette> {
    val context = LocalContext.current
    val coverSources = remember(tile.id, tile.coverUrl, tile.localCoverPath, tracks) {
        val out = ArrayList<String>(3)
        val seen = HashSet<String>()
        fun offer(raw: String?) {
            if (out.size >= 3) return
            val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return
            val norm = SpatialCoverCache.normalizeUrl(trimmed) ?: trimmed
            if (seen.add(norm)) out += trimmed
        }
        offer(tile.localCoverPath)
        offer(tile.coverUrl)
        for (t in tracks) offer(t.coverUrl)
        out
    }
    val cacheKey = remember(tile.id, coverSources) {
        "alb:${tile.id}|${coverSources.joinToString(",")}"
    }
    val baseKey = remember(tile.id) { "albBase:${tile.id}" }
    var targetPalette by remember(baseKey) {
        mutableStateOf(
            AlbumPosterPaletteMemoryCache.get(cacheKey)
                ?: AlbumPosterPaletteMemoryCache.get(baseKey)
                ?: DEFAULT_ALBUM_POSTER_PALETTE,
        )
    }

    LaunchedEffect(cacheKey) {
        AlbumPosterPaletteMemoryCache.get(cacheKey)?.let { cached ->
            targetPalette = cached
            return@LaunchedEffect
        }
        if (coverSources.isEmpty()) return@LaunchedEffect

        val resolved = withContext(Dispatchers.IO) {
            val perCover2 = ArrayList<List<Color>>(coverSources.size)
            var lead5: List<Color> = emptyList()
            coverSources.forEachIndexed { idx, url ->
                val pixels = runCatching {
                    val img = SpatialCoverCache.load(context.applicationContext, url) ?: return@runCatching null
                    val srcBmp = img.asAndroidBitmap()
                    val swBmp = if (srcBmp.config == Bitmap.Config.HARDWARE) {
                        srcBmp.copy(Bitmap.Config.ARGB_8888, false) ?: return@runCatching null
                    } else {
                        srcBmp
                    }
                    val scaled = Bitmap.createScaledBitmap(swBmp, 36, 36, true)
                    val px = IntArray(36 * 36)
                    scaled.getPixels(px, 0, 36, 0, 0, 36, 36)
                    if (scaled !== swBmp) scaled.recycle()
                    if (swBmp !== srcBmp) swBmp.recycle()
                    px
                }.getOrNull() ?: return@forEachIndexed

                val c2 = extractPosterRepresentativeColors(pixels)
                if (c2.isNotEmpty()) perCover2 += c2
                if (idx == 0) {
                    lead5 = extractAlbumRepresentativeColors(pixels, maxColors = 5)
                }
            }
            val interleaved = interleaveArtistPosterColors(perCover2)
            val combined = buildList {
                addAll(interleaved)
                for (c in lead5) {
                    if (none { normalizedRgbDistance(it, c) < 0.04f }) add(c)
                }
            }
            resolveBravaisAlbumPaletteFromColors(combined)
        }
        AlbumPosterPaletteMemoryCache.put(cacheKey, resolved)
        AlbumPosterPaletteMemoryCache.put(baseKey, resolved)
        targetPalette = resolved
    }

    val animSpec = tween<Color>(durationMillis = 420)
    val paper by animateColorAsState(targetPalette.paper, animSpec, label = "albPaper")
    val ink by animateColorAsState(targetPalette.ink, animSpec, label = "albInk")
    val block by animateColorAsState(targetPalette.block, animSpec, label = "albBlock")
    val blockDeep by animateColorAsState(targetPalette.blockDeep, animSpec, label = "albBlockDeep")
    val title by animateColorAsState(targetPalette.title, animSpec, label = "albTitle")
    val ext0 by animateColorAsState(targetPalette.extrude[0], animSpec, label = "albExt0")
    val ext1 by animateColorAsState(targetPalette.extrude[1], animSpec, label = "albExt1")
    val ext2 by animateColorAsState(targetPalette.extrude[2], animSpec, label = "albExt2")
    val ext3 by animateColorAsState(targetPalette.extrude[3], animSpec, label = "albExt3")
    val accent by animateColorAsState(targetPalette.accent, animSpec, label = "albAccent")

    val animated = BravaisAlbumPosterPalette(
        paper = paper,
        ink = ink,
        block = block,
        blockDeep = blockDeep,
        title = title,
        extrude = listOf(ext0, ext1, ext2, ext3),
        accent = accent,
    )
    return targetPalette to animated
}

// =============================================================================
// Upstream-Faithful Tempera Album Poster Composable (SpatialUI Only)
// =============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BravaisAlbumPosterSeam(
    tile: PlaylistTile,
    tracks: List<TrackItem>,
    isLoading: Boolean,
    filterQuery: String,
    onFilterQueryChange: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onPlayAll: () -> Unit,
    onShufflePlay: () -> Unit,
    onAppendToQueue: () -> Unit,
    onRecenter: () -> Unit,
    onRefresh: () -> Unit,
    fullWidthDp: Float,
    openWidthDpState: State<Float>,
    viewportH: Dp,
    safeTop: Dp,
    bottomClearance: Dp,
    modifier: Modifier = Modifier,
    activeArtistHint: String = "",
    interactionEnabled: Boolean = true,
    bodyFadeModifier: Modifier = Modifier,
    leafFadeResolver: SeamLeafFadeSpanResolver? = null,
    albumPaletteOverride: BravaisAlbumPosterPalette? = null,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val spineHeight = viewportH + RotateBleed * 2

    val albumPalette = albumPaletteOverride ?: rememberAlbumPosterPaletteState(tile, tracks).second
    val composition = remember(tile.id) { resolveAlbumComposition(tile.id) }
    val ghostChar = remember(tile.title) { extractAlbumGhostChar(tile.title) }
    val titleWords = remember(tile.title) { splitHeroWord(tile.title) }
    val artistNames = remember(tile, tracks, activeArtistHint) {
        resolveAlbumArtistNames(tile, tracks, activeArtistHint)
    }
    val yearText = remember(tile.releaseYear, tile.subtitle) {
        tile.releaseYear.trim().ifBlank {
            Regex("""(19\d{2}|20\d{2})""").find(tile.subtitle)?.value.orEmpty()
        }
    }
    val kickerText = remember(yearText) {
        if (yearText.isNotBlank()) "专辑 · $yearText" else "专辑"
    }
    val scrapText = remember(tile.title, kickerText) {
        "${tile.title} · $kickerText"
    }
    val totalDurationText = remember(tracks) { formatAlbumTotalDuration(tracks) }
    val trackCount = maxOf(tracks.size, tile.trackCount)

    // Load sharp square album cover asynchronously
    val coverUrl = tile.localCoverPath?.takeIf { it.isNotBlank() }
        ?: tile.coverUrl?.takeIf { it.isNotBlank() }
        ?: tracks.firstNotNullOfOrNull { it.coverUrl?.takeIf(String::isNotBlank) }
    var coverBitmap by remember(coverUrl) {
        mutableStateOf<ImageBitmap?>(
            coverUrl?.let { SpatialCoverCache.normalizeUrl(it) }?.let { SpatialCoverCache.getMemory(it) },
        )
    }
    LaunchedEffect(coverUrl) {
        val url = coverUrl ?: return@LaunchedEffect
        val loaded = SpatialCoverCache.load(context.applicationContext, url)
        if (loaded != null) coverBitmap = loaded
    }

    var filterFieldOpen by remember(tile.id) { mutableStateOf(false) }
    LaunchedEffect(filterQuery) {
        if (filterQuery.isNotBlank()) filterFieldOpen = true
    }

    // Staged entrance progress matching upstream `bravaisAlbumPoster.css` (paper sweep -> cover -> underline)
    val entranceAnim = remember(tile.id) { Animatable(0f) }
    LaunchedEffect(tile.id) {
        entranceAnim.snapTo(0f)
        entranceAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 820, easing = CubicBezierEasing(0.25f, 0.8f, 0.25f, 1f)),
        )
    }

    val bleedPx = with(density) { RotateBleed.toPx() }
    val viewportHPx = with(density) { viewportH.toPx() }

    val titleCols = remember(tile.title) { estimateAlbumTitleColumns(tile.title) }
    val titleFontSp = remember(fullWidthDp, viewportH, titleCols) {
        val maxByHeight = viewportH.value * 0.115f
        val maxByWidth = ((fullWidthDp - 64f) / (titleCols + 1.2f))
        minOf(72f, maxByHeight, maxByWidth).coerceIn(26f, 64f)
    }

    val titleExpandFadePx = with(density) { 20.dp.toPx() }
    val buttonExpandFadePx = with(density) { 10.dp.toPx() }
    var posterRootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var titleBlockTopInPosterPx by remember(tile.id) { mutableStateOf<Float?>(null) }

    val isSlitFullyOpen = interactionEnabled && openWidthDpState.value >= fullWidthDp - 2f
    val stereoLiftFactor by animateFloatAsState(
        targetValue = if (isSlitFullyOpen) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "albumPosterStereoLiftFactor",
    )
    val titleMaxLiftDp = XrZLayers.WALL_ARTIST_TITLE - XrZLayers.WALL_COLLECTION_SPINE
    val coverMaxLiftDp = 10.0f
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
    val coverLiftProvider: () -> Float = remember(openWidthDpState, fullWidthDp, coverMaxLiftDp) {
        {
            computeFloatingArtistTitleLiftDp(
                openWidthDp = openWidthDpState.value,
                fullWidthDp = fullWidthDp,
                maxLiftDp = coverMaxLiftDp * stereoLiftFactor,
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

    // Expanding slit matching Desktop `folia-major` (`bravaisFrame.ts`) & `BravaisArtistPosterSeam`:
    // - Child 0: Full-bleed dotted paper + slanted -58° ink hatch + deep block + watermark + grain.
    // - Child 1: Non-Offscreen XR stereo UI layer with floating tilted taped cover (+10.dp),
    //            floating 3D-extruded cream title (+14.dp), clickable artists & floating buttons (+8.dp).
    Layout(
        modifier = modifier
            .height(spineHeight)
            .then(if (isSlitFullyOpen) Modifier else Modifier.clipToBounds()),
        content = {
            // Child 0: Full-bleed Album Poster Ground (wrapped in bodyFadeModifier)
            Box(
                modifier = Modifier
                    .width(fullWidthDp.dp)
                    .height(spineHeight)
                    .then(bodyFadeModifier)
                    .clipToBounds()
                    .graphicsLayer {
                        val expandAlpha = computePosterExpandAlpha(openWidthDpState.value, fullWidthDp)
                        alpha = expandAlpha.coerceIn(0f, 1f)
                    }
                    .onGloballyPositioned { posterRootCoords = it },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val posterTop = bleedPx
                    val posterH = viewportHPx.coerceAtLeast(320f)
                    val ep = entranceAnim.value

                    // 1) Lower deep color block covering entire bleed
                    drawRect(color = albumPalette.block)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.60f to Color.Transparent,
                                1.0f to albumPalette.blockDeep.copy(alpha = 0.65f),
                            ),
                            startY = posterTop,
                            endY = posterTop + posterH,
                        ),
                    )

                    // 2) Bottom-right soft radial halftone dot cluster (`18%` paper dots on 10dp grid)
                    val clusterAlpha = ((ep - 0.35f) / 0.45f).coerceIn(0f, 1f)
                    if (clusterAlpha > 0.01f) {
                        val cCenterX = w * 0.76f
                        val cCenterY = posterTop + posterH * 0.77f
                        val cRx = w * 0.34f
                        val cRy = posterH * 0.18f
                        val dotStep = 10.dp.toPx()
                        val dotRad = 1.4.dp.toPx()
                        val startX = (cCenterX - cRx).coerceAtLeast(0f)
                        val endX = (cCenterX + cRx).coerceAtMost(w)
                        val startY = (cCenterY - cRy).coerceAtLeast(posterTop)
                        val endY = (cCenterY + cRy).coerceAtMost(posterTop + posterH)
                        var dy = startY
                        while (dy < endY) {
                            var dx = startX
                            while (dx < endX) {
                                val nx = (dx - cCenterX) / cRx.coerceAtLeast(1f)
                                val ny = (dy - cCenterY) / cRy.coerceAtLeast(1f)
                                val dist = hypot(nx, ny)
                                if (dist < 1f) {
                                    val falloff = ((1f - dist) / 0.60f).coerceIn(0f, 1f)
                                    drawCircle(
                                        color = albumPalette.paper.copy(alpha = 0.18f * falloff * clusterAlpha),
                                        radius = dotRad,
                                        center = Offset(dx, dy),
                                    )
                                }
                                dx += dotStep
                            }
                            dy += dotStep
                        }
                    }

                    // 3) Giant outlined watermark character (`52cqh`, `1.5dp` stroke `paper @ 16%`)
                    if (ghostChar.isNotEmpty() && clusterAlpha > 0.01f) {
                        val ghostPx = minOf(320.dp.toPx(), posterH * 0.50f)
                        val ghostPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                            style = AndroidPaint.Style.STROKE
                            strokeWidth = 1.5.dp.toPx()
                            textSize = ghostPx
                            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                            color = albumPalette.paper.copy(alpha = 0.16f * clusterAlpha).toArgb()
                        }
                        val measuredW = ghostPaint.measureText(ghostChar)
                        val gx = if (composition.ghostSide == AlbumGhostSide.RIGHT) {
                            w - measuredW * 0.82f
                        } else {
                            -measuredW * 0.12f
                        }
                        val gy = posterTop + posterH * 0.99f
                        drawContext.canvas.nativeCanvas.drawText(ghostChar, gx, gy, ghostPaint)
                    }

                    // 4) Upper warm dotted paper (`#efe9dc` tinted 6% + `9dp` ink dot grid) clipped to slanted divider
                    // Anchor divider midpoint cleanly above the measured Title Block so the cover stage always
                    // rests on light dotted paper and the cream 3D title + kicker ALWAYS rest on the deep color block!
                    val paperSweep = (ep / 0.72f).coerceIn(0f, 1f)
                    val bandH = (posterH * 0.032f).coerceIn(14.dp.toPx(), 24.dp.toPx())
                    val rawSlopeHalfPx = ((composition.dividerRight - composition.dividerLeft) / 100f) * posterH * 0.36f
                    val defaultMidY = posterTop + ((composition.dividerLeft + composition.dividerRight) * 0.5f / 100f) * posterH
                    val measuredTitleTop = titleBlockTopInPosterPx
                    val anchoredMidY = if (measuredTitleTop != null) {
                        (measuredTitleTop - bandH - abs(rawSlopeHalfPx) - 10.dp.toPx())
                            .coerceIn(posterTop + posterH * 0.24f, posterTop + posterH * 0.66f)
                    } else {
                        defaultMidY
                    }
                    val targetLeftY = anchoredMidY - rawSlopeHalfPx
                    val targetRightY = anchoredMidY + rawSlopeHalfPx
                    val liveLeftY = posterTop + posterH + (targetLeftY - (posterTop + posterH)) * paperSweep
                    val liveRightY = posterTop + posterH + (targetRightY - (posterTop + posterH)) * paperSweep

                    val paperPath = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(w, 0f)
                        lineTo(w, liveRightY)
                        lineTo(0f, liveLeftY)
                        close()
                    }
                    clipPath(paperPath) {
                        drawRect(color = albumPalette.paper)
                        val gridStep = 9.dp.toPx()
                        val dotRadius = 1.0.dp.toPx()
                        val dotColor = albumPalette.ink.copy(alpha = 0.20f)
                        val maxDotY = max(liveLeftY, liveRightY).coerceAtMost(h)
                        var py = 0f
                        while (py < maxDotY) {
                            var px = 0f
                            while (px < w) {
                                drawCircle(color = dotColor, radius = dotRadius, center = Offset(px, py))
                                px += gridStep
                            }
                            py += gridStep
                        }
                    }

                    // 5) Slanted diagonal `-58°` ink hatch band (`3.2cqh` tall along divider seam)
                    val hatchAlpha = ((ep - 0.35f) / 0.40f).coerceIn(0f, 1f)
                    if (hatchAlpha > 0.01f) {
                        val hatchPath = Path().apply {
                            moveTo(0f, targetLeftY)
                            lineTo(w, targetRightY)
                            lineTo(w, targetRightY + bandH)
                            lineTo(0f, targetLeftY + bandH)
                            close()
                        }
                        clipPath(hatchPath) {
                            // Subtle tint backing so hatch reads crisply at seam
                            drawRect(color = albumPalette.paper.copy(alpha = 0.22f * hatchAlpha))
                            val stripeStep = 8.dp.toPx()
                            val stripeW = 1.9.dp.toPx()
                            val strokeCol = albumPalette.ink.copy(alpha = 0.90f * hatchAlpha)
                            val yTop = min(targetLeftY, targetRightY) - 4f
                            val yBot = max(targetLeftY, targetRightY) + bandH + 4f
                            val spanY = yBot - yTop
                            // -58° slope: dx / dy ≈ -0.625
                            val dxShift = spanY * 0.625f
                            var sx = -dxShift
                            while (sx < w + dxShift) {
                                drawLine(
                                    color = strokeCol,
                                    start = Offset(sx, yBot),
                                    end = Offset(sx + dxShift, yTop),
                                    strokeWidth = stripeW,
                                )
                                sx += stripeStep
                            }
                        }
                    }

                    // 6) Right-edge subtle seam vignette blending into album wall
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.86f to Color.Transparent,
                                1.0f to Color.Black.copy(alpha = 0.24f),
                            ),
                        ),
                    )

                    // 7) Full-bleed tiled 160×160 static film grain (`opacity: 0.055`)
                    val grainBmp = ArtistPosterGrainBitmap
                    val tileSize = grainBmp.width.coerceAtLeast(1)
                    val maxH = h.roundToInt()
                    val maxW = w.roundToInt()
                    var gy = 0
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
                }
            }

            // Child 1: Non-Offscreen XR Stereo Safe-Area UI Layer
            val safePadH = 26.dp
            val contentTop = RotateBleed + safeTop + 26.dp
            val contentBottom = RotateBleed + bottomClearance + 26.dp

            Column(
                modifier = Modifier
                    .width(fullWidthDp.dp)
                    .height(spineHeight)
                    .graphicsLayer {
                        alpha = computePosterExpandAlpha(openWidthDpState.value, fullWidthDp).coerceIn(0f, 1f)
                    }
                    .padding(
                        top = contentTop,
                        bottom = contentBottom,
                        start = safePadH,
                        end = safePadH,
                    ),
            ) {
                // 1) Top bar over light dotted paper -> `--album-ink`! (Native bottom-left `←` handles Back.)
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
                                    if (filterFieldOpen || filterQuery.isNotBlank()) {
                                        albumPalette.ink.copy(alpha = 0.14f)
                                    } else {
                                        albumPalette.paper.copy(alpha = 0.45f)
                                    },
                                )
                                .border(1.4.dp, albumPalette.ink)
                                .spatialHoverEffect()
                                .clickable(enabled = interactionEnabled) {
                                    if (filterFieldOpen && filterQuery.isNotBlank()) {
                                        onFilterQueryChange("")
                                        filterFieldOpen = false
                                    } else {
                                        filterFieldOpen = !filterFieldOpen
                                    }
                                }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (filterQuery.isNotBlank()) "× 清除过滤" else "≡ 过滤曲目",
                                style = PicoTheme.typography.labelMedium.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = albumPalette.ink,
                                maxLines = 1,
                            )
                        }
                    }
                }

                if (filterFieldOpen) {
                    Spacer(modifier = Modifier.height(6.dp))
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
                                .height(32.dp)
                                .background(albumPalette.paper.copy(alpha = 0.90f))
                                .border(1.3.dp, albumPalette.ink)
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (filterQuery.isEmpty()) {
                                    Text(
                                        text = "搜索专辑内曲目…",
                                        style = PicoTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                        color = albumPalette.ink.copy(alpha = 0.55f),
                                        maxLines = 1,
                                    )
                                }
                                BasicTextField(
                                    value = filterQuery,
                                    onValueChange = onFilterQueryChange,
                                    singleLine = true,
                                    textStyle = PicoTheme.typography.bodySmall.copy(
                                        color = albumPalette.ink,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    cursorBrush = SolidColor(albumPalette.ink),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (filterQuery.isNotEmpty()) {
                                Text(
                                    text = "✕",
                                    style = PicoTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                    color = albumPalette.ink,
                                    modifier = Modifier
                                        .clickable(enabled = interactionEnabled) { onFilterQueryChange("") }
                                        .padding(horizontal = 4.dp),
                                )
                            }
                        }
                    }
                }

                // 2) Upper Stage over warm dotted paper: Tilted Square Album Cover (+10.dp XR!) + Vertical Scrap
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 26.dp),
                ) {
                    val stageMaxH = maxHeight
                    val coverSizeDp = minOf(
                        maxWidth * 0.58f,
                        (stageMaxH - 22.dp).coerceAtLeast(110.dp),
                        (fullWidthDp * 0.50f).dp,
                        (viewportH.value * 0.28f).dp,
                    ).coerceIn(124.dp, 218.dp)

                    val coverReveal = ((entranceAnim.value - 0.12f) / 0.55f).coerceIn(0f, 1f)
                    val tapeReveal = ((entranceAnim.value - 0.72f) / 0.28f).coerceIn(0f, 1f)

                    // Tilted square album sleeve with masking tape floating +10.dp above its crisp ink shadow
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 16.dp)
                            .graphicsLayer {
                                rotationZ = composition.coverDeg
                                alpha = coverReveal
                                val sc = 1.10f - 0.10f * coverReveal
                                scaleX = sc
                                scaleY = sc
                                translationY = (-18.dp.toPx()) * (1f - coverReveal)
                            },
                    ) {
                        SeamStereoFloatingBox(
                            seamRootCoordsProvider = posterCoordsProvider,
                            leafFadeResolver = leafFadeResolver,
                            liftDpProvider = coverLiftProvider,
                            expandFadeRectPx = titleExpandFadePx,
                            groundShadow = {
                                // Exact upstream `::before`: solid `--album-ink` hard offset shadow (+11dp, +11dp)
                                Box(
                                    modifier = Modifier
                                        .padding(top = 11.dp)
                                        .size(coverSizeDp)
                                        .offset(x = 11.dp, y = 11.dp)
                                        .background(albumPalette.ink),
                                )
                            },
                        ) {
                            Box(
                                modifier = Modifier.size(width = coverSizeDp, height = coverSizeDp + 11.dp),
                            ) {
                                // Sharp square album cover (object-fit: cover, zero border radius)
                                Canvas(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .size(coverSizeDp)
                                        .border(1.dp, albumPalette.ink.copy(alpha = 0.25f)),
                                ) {
                                    drawRect(color = albumPalette.block)
                                    val bmp = coverBitmap
                                    if (bmp != null && bmp.width > 0 && bmp.height > 0) {
                                        val side = min(bmp.width, bmp.height)
                                        val sx = (bmp.width - side) / 2
                                        val sy = (bmp.height - side) / 2
                                        drawImage(
                                            image = bmp,
                                            srcOffset = IntOffset(sx, sy),
                                            srcSize = IntSize(side, side),
                                            dstOffset = IntOffset.Zero,
                                            dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)),
                                        )
                                    }
                                }

                                // Translucent washi masking tape stamped cleanly across top edge of cover
                                val tapeW = coverSizeDp * 0.34f
                                val tapeH = 22.dp
                                val tapeLeft = (coverSizeDp * (composition.tapeX / 100f) - tapeW * 0.5f)
                                    .coerceIn(8.dp, (coverSizeDp - tapeW - 8.dp).coerceAtLeast(8.dp))
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .offset(x = tapeLeft, y = 0.dp)
                                        .size(width = tapeW, height = tapeH)
                                        .graphicsLayer {
                                            rotationZ = composition.tapeDeg
                                            alpha = tapeReveal
                                            val ts = 1.45f - 0.45f * tapeReveal
                                            scaleX = ts
                                            scaleY = ts
                                        }
                                        .background(Color(0xDCD3C9B6))
                                        .border(0.75.dp, Color(0x42141210)),
                                )
                            }
                        }
                    }

                    // Right-margin vertical-rl editorial scrap (`title · 专辑 · YYYY`)
                    SeamStereoFloatingBox(
                        seamRootCoordsProvider = posterCoordsProvider,
                        leafFadeResolver = leafFadeResolver,
                        liftDpProvider = flatLiftProvider,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 8.dp, end = 2.dp),
                    ) {
                        AlbumVerticalScrapText(
                            text = scrapText,
                            inkColor = albumPalette.ink.copy(alpha = 0.85f),
                            maxHeightDp = (stageMaxH * 0.78f).coerceAtLeast(100.dp),
                        )
                    }
                }

                // 3) Title Block over deep color block: Kicker + 3D-Extruded Cream Title (+14.dp!) + Accent Underline
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .onGloballyPositioned { coords ->
                            val root = posterRootCoords
                            if (root != null && root.isAttached && coords.isAttached) {
                                titleBlockTopInPosterPx = root.localPositionOf(coords, Offset.Zero).y
                            }
                        },
                ) {
                    // Rotated `-2°` Ink Kicker Badge
                    SeamStereoFloatingBox(
                        seamRootCoordsProvider = posterCoordsProvider,
                        leafFadeResolver = leafFadeResolver,
                        liftDpProvider = flatLiftProvider,
                        expandFadeRectPx = buttonExpandFadePx,
                    ) {
                        Box(
                            modifier = Modifier
                                .graphicsLayer { rotationZ = -2f }
                                .background(albumPalette.ink)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = kickerText,
                                style = PicoTheme.typography.labelSmall.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.4.sp,
                                ),
                                color = albumPalette.paper,
                                maxLines = 1,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // 3D-Extruded Cream Multi-Line Title floating +14.dp above 4-step extrude stack
                    SeamStereoFloatingBox(
                        seamRootCoordsProvider = posterCoordsProvider,
                        leafFadeResolver = leafFadeResolver,
                        liftDpProvider = titleLiftProvider,
                        expandFadeRectPx = titleExpandFadePx,
                        modifier = Modifier.fillMaxWidth(),
                        groundShadow = {
                            AlbumExtrudedTitleFlow(
                                words = titleWords,
                                fontSizeSp = titleFontSp,
                                composition = composition,
                                titleColor = albumPalette.title,
                                extrudeColors = albumPalette.extrude,
                                drawExtrudeOnly = true,
                            )
                        },
                    ) {
                        AlbumExtrudedTitleFlow(
                            words = titleWords,
                            fontSizeSp = titleFontSp,
                            composition = composition,
                            titleColor = albumPalette.title,
                            extrudeColors = albumPalette.extrude,
                            drawExtrudeOnly = false,
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Vibrant `-1°` Accent Underline (`38..62%` width, `7.5.dp` tall)
                    val underlineScale = ((entranceAnim.value - 0.55f) / 0.45f).coerceIn(0f, 1f)
                    SeamStereoFloatingBox(
                        seamRootCoordsProvider = posterCoordsProvider,
                        leafFadeResolver = leafFadeResolver,
                        liftDpProvider = flatLiftProvider,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((composition.underlinePct / 100f).coerceIn(0.35f, 0.65f))
                                .height(7.5.dp)
                                .graphicsLayer {
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                    scaleX = underlineScale
                                    rotationZ = -1f
                                }
                                .background(albumPalette.accent),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 4) Bottom Facts Row: Clickable Artist Links + Track Count + Total Duration
                SeamStereoFloatingBox(
                    seamRootCoordsProvider = posterCoordsProvider,
                    leafFadeResolver = leafFadeResolver,
                    liftDpProvider = flatLiftProvider,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (artistNames.isNotEmpty()) {
                            artistNames.forEachIndexed { idx, artist ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(
                                        modifier = Modifier
                                            .width(IntrinsicSize.Max)
                                            .spatialHoverEffect()
                                            .clickable(enabled = interactionEnabled) { onOpenArtist(artist) }
                                            .padding(bottom = 1.dp),
                                    ) {
                                        Text(
                                            text = artist,
                                            style = PicoTheme.typography.titleSmall.copy(
                                                fontSize = 15.5.sp,
                                                fontWeight = FontWeight.Black,
                                            ),
                                            color = albumPalette.paper,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(1.8.dp)
                                                .background(albumPalette.paper.copy(alpha = 0.78f)),
                                        )
                                    }
                                    if (idx < artistNames.lastIndex) {
                                        Text(
                                            text = " / ",
                                            style = PicoTheme.typography.titleSmall.copy(
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = albumPalette.paper.copy(alpha = 0.50f),
                                        )
                                    }
                                }
                            }
                        }

                        val metaParts = buildList {
                            if (isLoading && tracks.isEmpty()) add("正在载入曲目…")
                            else if (trackCount > 0) add("$trackCount 首")
                            if (totalDurationText.isNotBlank()) add(totalDurationText)
                        }
                        metaParts.forEachIndexed { idx, fact ->
                            val prefix = if (artistNames.isNotEmpty() || idx > 0) "·  " else ""
                            Text(
                                text = "$prefix$fact",
                                style = PicoTheme.typography.labelMedium.copy(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = albumPalette.paper.copy(alpha = 0.80f),
                                maxLines = 1,
                                modifier = Modifier.align(Alignment.CenterVertically),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 5) Action Row: Sharp Tempera floating buttons (+8.dp XR, zero detached wall shadow box!)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Primary Split Button (`albumPalette.accent` fill, adaptive high-contrast ink/paper text, `ink` border)
                    val primaryBtnInk = if (rec709Luma255(albumPalette.accent) > 164f) {
                        albumPalette.ink
                    } else {
                        albumPalette.paper
                    }
                    SeamStereoFloatingBox(
                        seamRootCoordsProvider = posterCoordsProvider,
                        leafFadeResolver = leafFadeResolver,
                        liftDpProvider = buttonLiftProvider,
                        expandFadeRectPx = buttonExpandFadePx,
                    ) {
                        Row(
                            modifier = Modifier
                                .height(38.dp)
                                .background(albumPalette.accent)
                                .border(1.6.dp, albumPalette.ink),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .spatialHoverEffect()
                                    .clickable(enabled = interactionEnabled && trackCount > 0, onClick = onPlayAll)
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                OutlinePlayGlyph(tint = primaryBtnInk, size = 13.dp)
                                Text(
                                    text = "播放全部",
                                    style = PicoTheme.typography.labelLarge.copy(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Black,
                                    ),
                                    color = primaryBtnInk,
                                    maxLines = 1,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(18.dp)
                                    .background(primaryBtnInk.copy(alpha = 0.34f)),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(34.dp)
                                    .spatialHoverEffect()
                                    .clickable(enabled = interactionEnabled && trackCount > 0, onClick = onShufflePlay),
                                contentAlignment = Alignment.Center,
                            ) {
                                PlaybackOrderGlyph(
                                    mode = PlaybackOrderMode.SHUFFLE,
                                    tint = primaryBtnInk,
                                    size = 14.dp,
                                )
                            }
                        }
                    }

                    // Secondary Button (`albumPalette.paper` warm cream fill, `albumPalette.ink` text & border)
                    SeamStereoFloatingBox(
                        seamRootCoordsProvider = posterCoordsProvider,
                        leafFadeResolver = leafFadeResolver,
                        liftDpProvider = buttonLiftProvider,
                        expandFadeRectPx = buttonExpandFadePx,
                    ) {
                        Box(
                            modifier = Modifier
                                .height(38.dp)
                                .background(albumPalette.paper)
                                .border(1.6.dp, albumPalette.ink)
                                .spatialHoverEffect()
                                .clickable(enabled = interactionEnabled && trackCount > 0, onClick = onAppendToQueue)
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "≡+ 加入队列",
                                style = PicoTheme.typography.labelMedium.copy(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = albumPalette.ink,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 6) Utility Square Row (`[⌖] [↻]`)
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
                                .background(albumPalette.paper)
                                .border(1.4.dp, albumPalette.ink)
                                .spatialHoverEffect()
                                .clickable(enabled = interactionEnabled, onClick = onRecenter),
                            contentAlignment = Alignment.Center,
                        ) {
                            InwardCrosshairGlyph(tint = albumPalette.ink, size = 14.dp)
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
                                .background(albumPalette.paper)
                                .border(1.4.dp, albumPalette.ink)
                                .spatialHoverEffect()
                                .clickable(enabled = interactionEnabled, onClick = onRefresh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "↻",
                                style = PicoTheme.typography.titleSmall.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                ),
                                color = albumPalette.ink,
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

/**
 * Multi-line Tempera 3D-extruded cream album title with upstream's playful `0.72em` tilted/offset
 * hero word contrast. Split cleanly into `drawExtrudeOnly = true` (ground plane) and `false`
 * (floating `+14.dp` cream face) for real binocular XR stereo relief.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlbumExtrudedTitleFlow(
    words: List<HeroWordSegment>,
    fontSizeSp: Float,
    composition: BravaisAlbumComposition,
    titleColor: Color,
    extrudeColors: List<Color>,
    drawExtrudeOnly: Boolean,
) {
    val safeWords = remember(words) { words.ifEmpty { listOf(HeroWordSegment("", false)) } }
    val step1 = (fontSizeSp * 0.025f).dp
    val step2 = (fontSizeSp * 0.050f).dp
    val step3 = (fontSizeSp * 0.075f).dp
    val step4 = (fontSizeSp * 0.100f).dp
    val steps = listOf(step4, step3, step2, step1)

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        safeWords.forEach { seg ->
            val segSp = if (seg.isHero) fontSizeSp * 0.72f else fontSizeSp
            val baseStyle = PicoTheme.typography.displaySmall.copy(
                fontSize = segSp.sp,
                lineHeight = (segSp * 1.04f).sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.4).sp,
            )
            val heroMod = if (seg.isHero) {
                Modifier.graphicsLayer {
                    translationX = (composition.heroXEm * fontSizeSp).dp.toPx()
                    translationY = (composition.heroYEm * fontSizeSp).dp.toPx()
                    rotationZ = composition.heroDeg
                }
            } else {
                Modifier
            }
            Box(modifier = heroMod) {
                if (drawExtrudeOnly) {
                    for (i in 3 downTo 0) {
                        Text(
                            text = seg.text,
                            style = baseStyle,
                            color = extrudeColors.getOrElse(i) { Color(0xFF18224A) },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.offset(x = steps[3 - i], y = steps[3 - i]),
                        )
                    }
                } else {
                    Text(
                        text = seg.text,
                        style = baseStyle,
                        color = titleColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumVerticalScrapText(
    text: String,
    inkColor: Color,
    maxHeightDp: Dp,
) {
    val maxUnits = (maxHeightDp.value / 15f).toInt().coerceIn(6, 18)
    val segments = remember(text, maxUnits) { tokenizeVerticalEditorialTitle(text, maxUnits = maxUnits) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        segments.forEach { seg ->
            when (seg) {
                is VerticalTitleSegment.UprightChar -> {
                    Text(
                        text = seg.ch,
                        style = PicoTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            lineHeight = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = inkColor,
                        maxLines = 1,
                    )
                }
                is VerticalTitleSegment.RotatedRun -> {
                    Layout(
                        content = {
                            Text(
                                text = seg.text,
                                style = PicoTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    lineHeight = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.2.sp,
                                ),
                                color = inkColor,
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                        modifier = Modifier.padding(vertical = 2.dp),
                    ) { measurables, _ ->
                        val loose = measurables.first().measure(Constraints())
                        val w = loose.width
                        val h = loose.height
                        layout(width = h, height = w) {
                            loose.placeWithLayer(
                                x = (h - w) / 2,
                                y = (w - h) / 2,
                            ) {
                                rotationZ = 90f
                            }
                        }
                    }
                }
            }
        }
    }
}
