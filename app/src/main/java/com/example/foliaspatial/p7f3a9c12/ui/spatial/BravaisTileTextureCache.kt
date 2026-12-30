package com.example.foliaspatial.p7f3a9c12.ui.spatial

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext

internal data class BravaisTileBakeSpec(
    val itemId: String,
    val cols: Int,
    val rows: Int,
    val innerWidthPx: Int,
    val innerHeightPx: Int,
    val density: Float,
    val fontScale: Float,
    val title: String,
    val subtitle: String,
    val badgeText: String,
    val showSubtitle: Boolean,
    val isHero: Boolean,
    val textPaddingDp: Float,
    val titleSp: Float,
    val titleLineHeightSp: Float,
    val subtitleSp: Float,
    val accentColorHex: Long,
    val normalizedCoverUrl: String?,
    val isCurrentTrack: Boolean,
    val isPinned: Boolean,
    val isDaylight: Boolean = false,
)

/**
 * All 13 Bravais mosaic tile cell shapes (`cols × rows`), combining the 11 base resting
 * Mondrian template shapes plus the 2 reflow expansion shapes (`6×6` expanded poster and
 * `2×6` tall vertical neighbor strip).
 */
internal val BRAVAIS_SUPPORTED_TILE_SHAPES: List<Pair<Int, Int>> = listOf(
    3 to 2,
    6 to 4,
    3 to 4,
    4 to 4,
    2 to 2,
    2 to 3,
    6 to 2,
    2 to 4,
    6 to 3,
    4 to 3,
    4 to 2,
    6 to 6,
    2 to 6,
)

internal fun isExpanded6x6Shape(cols: Int, rows: Int): Boolean = cols >= 6 && rows >= 6

internal fun isTallStrip2x6Shape(cols: Int, rows: Int): Boolean = cols == 2 && rows >= 6

internal fun resolveBravaisBadgeSp(cols: Int, rows: Int): Float = when {
    isExpanded6x6Shape(cols, rows) -> 10.2f
    isTallStrip2x6Shape(cols, rows) -> 8.2f
    else -> 8.8f
}

/**
 * Renders the top-left badge pill and bottom-left editorial typography (subtitle + title)
 * onto an Android [Canvas] whose local origin is `(0, 0)` and extent is `tileW × tileH`.
 *
 * Shared by both off-thread [BravaisTileTextureCache] baking and 90 Hz live reflow flight
 * in `BravaisIceSkateCanvas` so reflowing tiles keep crisp, smoothly scaling text with zero
 * disappearance or pop-in during block expansion/collapse.
 */
internal fun drawBravaisTileTypography(
    canvas: Canvas,
    tileW: Float,
    tileH: Float,
    effDensity: Float,
    effScaledDensity: Float,
    title: String,
    subtitle: String,
    badgeText: String,
    textPaddingDp: Float,
    titleSp: Float,
    subtitleSp: Float,
    badgeSp: Float,
    subtitleAlpha: Float,
    expandedFactor: Float,
    isHero: Boolean,
    isCurrentTrack: Boolean,
    isPinned: Boolean,
    isDaylight: Boolean,
    tileAlpha: Float = 1f,
    layoutCache: LruCache<String, StaticLayout>? = null,
) {
    if (tileAlpha <= 0.01f || tileW < 8f || tileH < 8f) return
    val clampedTileAlpha = tileAlpha.coerceIn(0f, 1f)
    val clampedExp = expandedFactor.coerceIn(0f, 1f)
    val clampedSubAlpha = subtitleAlpha.coerceIn(0f, 1f)
    val padding = textPaddingDp * effDensity

    // Top-left badge pill
    if (badgeText.isNotBlank()) {
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = badgeSp * effScaledDensity
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.04f
            color = when {
                isCurrentTrack || isPinned -> 0xFF09090B.toInt()
                isDaylight -> 0xFF111215.toInt()
                else -> 0xFFF7F4EE.toInt()
            }
            alpha = (alpha * clampedTileAlpha).roundToInt().coerceIn(0, 255)
        }
        val badgeTextW = badgeTextPaint.measureText(badgeText)
        val fm = badgeTextPaint.fontMetrics
        val badgeTextH = fm.descent - fm.ascent
        val padH = (5f + 1.5f * clampedExp) * effDensity
        val padV = (2f + 0.6f * clampedExp) * effDensity
        // On expanded 6×6 posters, smoothly reserve top-right breathing room for floating quick actions.
        val topRightReserve = (102f * clampedExp) * effDensity
        val badgeMaxRight = (tileW - padding - topRightReserve).coerceAtLeast(padding + 32f * effDensity)
        val pillRect = RectF(
            padding,
            padding,
            (padding + badgeTextW + padH * 2f).coerceAtMost(badgeMaxRight),
            padding + badgeTextH + padV * 2f,
        )
        val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = when {
                isCurrentTrack -> 0xFFF5B841.toInt()
                isPinned -> 0xEAF5B841.toInt()
                isDaylight -> 0xD9FFFFFF.toInt()
                else -> 0xB4000000.toInt()
            }
            alpha = (alpha * clampedTileAlpha).roundToInt().coerceIn(0, 255)
        }
        canvas.drawRect(pillRect, pillBgPaint)
        if (isDaylight && !isCurrentTrack && !isPinned) {
            val pillBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 0.65f * effDensity
                color = 0x26181A20
                alpha = (alpha * clampedTileAlpha).roundToInt().coerceIn(0, 255)
            }
            canvas.drawRect(pillRect, pillBorderPaint)
        }
        canvas.save()
        canvas.clipRect(pillRect)
        canvas.drawText(badgeText, pillRect.left + padH, pillRect.top + padV - fm.ascent, badgeTextPaint)
        canvas.restore()
    }

    // Bottom-left editorial typography (subtitle + 2/3-line title)
    val rawAvailW = (tileW - padding * 2f - 4f * effDensity).roundToInt().coerceAtLeast(24)
    val availW = if (layoutCache != null) ((rawAvailW + 3) / 6 * 6).coerceAtLeast(24) else rawAvailW
    var textBottomY = tileH - padding

    val cleanSubtitle = subtitle.trim().takeUnless { it.equals("null", ignoreCase = true) }.orEmpty()
    if (clampedSubAlpha > 0.02f && cleanSubtitle.isNotBlank()) {
        val subTextSizePx = subtitleSp * effScaledDensity
        val subBaseAlpha = if (isDaylight) 0xE0 else 0xFF
        val effSubAlpha = (subBaseAlpha * clampedSubAlpha * clampedTileAlpha).roundToInt().coerceIn(0, 255)
        val subLayout = if (layoutCache != null) {
            val sizeKey = (subTextSizePx * 4f).roundToInt()
            val cacheKey = "s|$cleanSubtitle|$availW|$sizeKey|${if (isDaylight) 1 else 0}"
            layoutCache.get(cacheKey) ?: run {
                val subPaint = createSubtitleTextPaint(subTextSizePx, isDaylight)
                StaticLayout.Builder
                    .obtain(cleanSubtitle, 0, cleanSubtitle.length, subPaint, availW)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setMaxLines(1)
                    .setEllipsize(TextUtils.TruncateAt.END)
                    .setIncludePad(false)
                    .build()
                    .also { layoutCache.put(cacheKey, it) }
            }
        } else {
            val subPaint = createSubtitleTextPaint(subTextSizePx, isDaylight)
            StaticLayout.Builder
                .obtain(cleanSubtitle, 0, cleanSubtitle.length, subPaint, availW)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setMaxLines(1)
                .setEllipsize(TextUtils.TruncateAt.END)
                .setIncludePad(false)
                .build()
        }
        subLayout.paint.alpha = effSubAlpha
        val gapDp = when {
            clampedExp > 0.01f -> 2f + (if (isHero) 2f else 0f) + 1.5f * clampedExp
            isHero -> 4f
            else -> 2f
        }
        textBottomY -= subLayout.height * clampedSubAlpha
        canvas.save()
        canvas.translate(padding, textBottomY)
        subLayout.draw(canvas)
        canvas.restore()
        textBottomY -= gapDp * effDensity * clampedSubAlpha
    }

    if (title.isNotBlank()) {
        val titleTextSizePx = titleSp * effScaledDensity
        val maxLines = if (clampedExp > 0.5f) 3 else 2
        val effTitleAlpha = (255f * clampedTileAlpha).roundToInt().coerceIn(0, 255)
        val titleLayout = if (layoutCache != null) {
            val sizeKey = (titleTextSizePx * 4f).roundToInt()
            val cacheKey = "t|$title|$availW|$sizeKey|$maxLines|${if (isHero) 1 else 0}|${if (isDaylight) 1 else 0}"
            layoutCache.get(cacheKey) ?: run {
                val titlePaint = createTitleTextPaint(titleTextSizePx, isHero, isDaylight)
                StaticLayout.Builder
                    .obtain(title, 0, title.length, titlePaint, availW)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setMaxLines(maxLines)
                    .setEllipsize(TextUtils.TruncateAt.END)
                    .setLineSpacing(0f, 1.04f)
                    .setIncludePad(false)
                    .build()
                    .also { layoutCache.put(cacheKey, it) }
            }
        } else {
            val titlePaint = createTitleTextPaint(titleTextSizePx, isHero, isDaylight)
            StaticLayout.Builder
                .obtain(title, 0, title.length, titlePaint, availW)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setMaxLines(maxLines)
                .setEllipsize(TextUtils.TruncateAt.END)
                .setLineSpacing(0f, 1.04f)
                .setIncludePad(false)
                .build()
        }
        titleLayout.paint.alpha = effTitleAlpha
        val titleTopY = (textBottomY - titleLayout.height).coerceAtLeast(padding)
        canvas.save()
        canvas.translate(padding, titleTopY)
        titleLayout.draw(canvas)
        canvas.restore()
    }
}

private fun createSubtitleTextPaint(textSizePx: Float, isDaylight: Boolean): TextPaint =
    TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = textSizePx
        typeface = if (isDaylight) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                Typeface.create(Typeface.DEFAULT, 600, false)
            } else {
                Typeface.DEFAULT_BOLD
            }
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                Typeface.create(Typeface.DEFAULT, 500, false)
            } else {
                Typeface.DEFAULT
            }
        }
        color = if (isDaylight) 0xE0181A20.toInt() else 0xFFC8C5BF.toInt()
    }

private fun createTitleTextPaint(textSizePx: Float, isHero: Boolean, isDaylight: Boolean): TextPaint =
    TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = textSizePx
        typeface = if (isDaylight) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                Typeface.create(Typeface.DEFAULT, if (isHero) 800 else 700, false)
            } else {
                Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        } else {
            if (isHero) {
                Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                Typeface.create(Typeface.DEFAULT, 600, false)
            } else {
                Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
        }
        color = if (isDaylight) 0xFF111215.toInt() else 0xFFF7F4EE.toInt()
        letterSpacing = if (isHero) -0.02f else -0.006f
    }

internal fun buildTileBakeCacheKey(spec: BravaisTileBakeSpec): String =
    buildString(128) {
        append(spec.itemId)
        append('|').append(spec.cols).append('x').append(spec.rows)
        append('|').append(spec.innerWidthPx).append('x').append(spec.innerHeightPx)
        append('|').append((spec.density * 100f).roundToInt())
        append('x').append((spec.fontScale * 100f).roundToInt())
        append('|').append(if (spec.isCurrentTrack) '1' else '0')
        append(if (spec.isPinned) '1' else '0')
        append("|d=").append(if (spec.isDaylight) 1 else 0)
        append('|').append(spec.badgeText)
        append('|').append(spec.normalizedCoverUrl.orEmpty())
        append("|v3")
    }

/**
 * Off-thread pre-baked single-bitmap tile cache for the Bravais mosaic wall.
 * Renders rounded clip + center-cropped cover (or accent fallback) + scrim + badge pill
 * + StaticLayout editorial typography + crisp border into ONE immutable HARDWARE ImageBitmap
 * on Dispatchers.Default, slashing Compose LayoutNodes per tile from 14 down to 3.
 */
internal object BravaisTileTextureCache {
    private const val RASTER_SCALE = 1.0f
    private const val MAX_CACHE_BYTES = 64 * 1024 * 1024

    private val memoryCache = object : LruCache<String, ImageBitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            (value.width * value.height * 4).coerceAtLeast(1024)
    }
    private val inFlight = ConcurrentHashMap<String, Deferred<ImageBitmap>>()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val coverIoDispatcher = Dispatchers.IO.limitedParallelism(10)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val bakeScope = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(4))

    fun getMemory(key: String): ImageBitmap? = memoryCache.get(key)

    fun cachedTileCount(): Int = (memoryCache.putCount() - memoryCache.evictionCount()).coerceAtLeast(0)

    suspend fun getOrBake(context: Context, spec: BravaisTileBakeSpec): ImageBitmap {
        val key = buildTileBakeCacheKey(spec)
        memoryCache.get(key)?.let { return it }

        val appCtx = context.applicationContext
        val deferred = inFlight.computeIfAbsent(key) {
            bakeScope.async {
                try {
                    memoryCache.get(key)?.let { return@async it }
                    val url = spec.normalizedCoverUrl
                    val coverBmp = if (url != null) {
                        SpatialCoverCache.getSoftwareMemory(url)?.takeIf { !it.isRecycled }
                            ?: withContext(coverIoDispatcher) {
                                SpatialCoverCache.loadSoftwareBitmap(appCtx, url)
                            }
                    } else {
                        null
                    }
                    if (url != null && coverBmp != null && SpatialCoverCache.getMemory(url) == null) {
                        withContext(coverIoDispatcher) {
                            SpatialCoverCache.load(appCtx, url)
                        }
                    }
                    val baked = bakeTileBitmap(spec, coverBmp)
                    // Only cache permanently if no cover was expected OR cover loaded successfully.
                    if (url == null || coverBmp != null) {
                        memoryCache.put(key, baked)
                    }
                    baked
                } catch (ce: CancellationException) {
                    throw ce
                } finally {
                    inFlight.remove(key)
                }
            }
        }
        return deferred.await()
    }

    private fun bakeTileBitmap(spec: BravaisTileBakeSpec, coverBmp: Bitmap?): ImageBitmap {
        val targetW = (spec.innerWidthPx * RASTER_SCALE).roundToInt().coerceAtLeast(64)
        val targetH = (spec.innerHeightPx * RASTER_SCALE).roundToInt().coerceAtLeast(64)
        val effDensity = spec.density * RASTER_SCALE
        val effScaledDensity = spec.density * spec.fontScale * RASTER_SCALE

        val sw = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sw)
        val fullRect = RectF(0f, 0f, targetW.toFloat(), targetH.toFloat())

        canvas.save()
        canvas.clipRect(fullRect)

        // Base surface matching theme polarity
        canvas.drawColor(if (spec.isDaylight) 0xFFE6E9EF.toInt() else 0xFF141418.toInt())

        // Cover art (center-cropped) or accent gradient placeholder
        if (coverBmp != null && !coverBmp.isRecycled) {
            val srcW = coverBmp.width.toFloat()
            val srcH = coverBmp.height.toFloat()
            val dstW = targetW.toFloat()
            val dstH = targetH.toFloat()
            val scale = max(dstW / srcW.coerceAtLeast(1f), dstH / srcH.coerceAtLeast(1f))
            val cropW = (dstW / scale).roundToInt().coerceIn(1, coverBmp.width)
            val cropH = (dstH / scale).roundToInt().coerceIn(1, coverBmp.height)
            val srcLeft = ((coverBmp.width - cropW) / 2).coerceAtLeast(0)
            val srcTop = ((coverBmp.height - cropH) / 2).coerceAtLeast(0)
            val srcRect = Rect(srcLeft, srcTop, srcLeft + cropW, srcTop + cropH)
            val dstRect = Rect(0, 0, targetW, targetH)
            val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(coverBmp, srcRect, dstRect, imgPaint)
        } else {
            drawAccentPlaceholder(canvas, fullRect, spec.accentColorHex, spec.isDaylight)
        }

        val isExpanded6x6 = isExpanded6x6Shape(spec.cols, spec.rows)
        val isTallStrip2x6 = isTallStrip2x6Shape(spec.cols, spec.rows)

        // Tall upward-decaying bottom scrim matching upstream `.lattice-poster-shade`,
        // upgraded on expanded 6×6 posters to upstream `wall.css:231-235`'s exact dual-axis
        // orthogonal overlapping gradients (bottom 0deg + left-to-right 90deg).
        // Poster-tint resting veil is drawn at 90Hz OVER the whole baked tile (including text & badge)
        // in `BravaisIceSkateCanvas.drawVisibleSliceTiles`, matching upstream `.lattice-poster-tint` z-index: 3.
        if (isExpanded6x6) {
            // Pass 1 (90deg left -> right): 88% @ 0% -> 50% @ 52% -> 8% @ 100%
            val leftColors = if (spec.isDaylight) {
                intArrayOf(0xE0FFFFFF.toInt(), 0x80FFFFFF.toInt(), 0x14FFFFFF)
            } else {
                intArrayOf(0xE0000000.toInt(), 0x80000000.toInt(), 0x14000000)
            }
            val leftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    targetW.toFloat(),
                    0f,
                    leftColors,
                    floatArrayOf(0.0f, 0.52f, 1.0f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(fullRect, leftPaint)

            // Pass 2 (0deg bottom -> top): 86% @ 0% -> 62% @ 14% -> 26% @ 30% -> 0% @ 46%
            val bottomColors = if (spec.isDaylight) {
                intArrayOf(0x00FFFFFF, 0x42FFFFFF, 0x9EFFFFFF.toInt(), 0xDBFFFFFF.toInt())
            } else {
                intArrayOf(0x00000000, 0x42000000, 0x9E000000.toInt(), 0xDB000000.toInt())
            }
            val bottomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    targetH * 0.54f,
                    0f,
                    targetH.toFloat(),
                    bottomColors,
                    floatArrayOf(0.0f, 0.3478f, 0.6957f, 1.0f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(fullRect, bottomPaint)
        } else {
            val scrimColors = if (spec.isDaylight) {
                intArrayOf(
                    0x00FFFFFF,
                    0x0DFFFFFF,
                    0x42FFFFFF,
                    0xB8FFFFFF.toInt(),
                    0xEAFFFFFF.toInt(),
                    0xF7FFFFFF.toInt(),
                )
            } else {
                intArrayOf(
                    0x0F000000,
                    0x17000000,
                    0x4A000000,
                    0x96030305.toInt(),
                    0xD4040406.toInt(),
                    0xF0040406.toInt(),
                )
            }
            val scrimStops = when {
                isTallStrip2x6 && spec.isDaylight -> floatArrayOf(0.0f, 0.44f, 0.62f, 0.76f, 0.88f, 1.0f)
                isTallStrip2x6 -> floatArrayOf(0.0f, 0.42f, 0.60f, 0.76f, 0.89f, 1.0f)
                spec.isDaylight -> floatArrayOf(0.0f, 0.32f, 0.54f, 0.72f, 0.86f, 1.0f)
                else -> floatArrayOf(0.0f, 0.28f, 0.50f, 0.72f, 0.88f, 1.0f)
            }
            val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    0f,
                    targetH.toFloat(),
                    scrimColors,
                    scrimStops,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(fullRect, scrimPaint)
        }

        drawBravaisTileTypography(
            canvas = canvas,
            tileW = targetW.toFloat(),
            tileH = targetH.toFloat(),
            effDensity = effDensity,
            effScaledDensity = effScaledDensity,
            title = spec.title,
            subtitle = spec.subtitle,
            badgeText = spec.badgeText,
            textPaddingDp = spec.textPaddingDp,
            titleSp = spec.titleSp,
            subtitleSp = spec.subtitleSp,
            badgeSp = resolveBravaisBadgeSp(spec.cols, spec.rows),
            subtitleAlpha = if (spec.showSubtitle) 1f else 0f,
            expandedFactor = if (isExpanded6x6) 1f else 0f,
            isHero = spec.isHero,
            isCurrentTrack = spec.isCurrentTrack,
            isPinned = spec.isPinned,
            isDaylight = spec.isDaylight,
            tileAlpha = 1f,
            layoutCache = null,
        )

        canvas.restore()

        // Crisp sharp rectangular inside border
        val strokeW = (when {
            spec.isCurrentTrack -> 2f
            spec.isPinned -> 1.5f
            else -> 0.6f
        }) * effDensity
        val halfStroke = strokeW * 0.5f
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.MITER
            strokeWidth = strokeW
            color = when {
                spec.isCurrentTrack -> if (spec.isDaylight) 0xFFE8A220.toInt() else 0xFFF5B841.toInt()
                spec.isPinned -> if (spec.isDaylight) 0xDCE8A220.toInt() else 0xE0F5B841.toInt()
                spec.isDaylight -> 0x22181A20
                else -> 0x24FFFFFF
            }
        }
        val borderRect = RectF(
            halfStroke,
            halfStroke,
            targetW - halfStroke,
            targetH - halfStroke,
        )
        canvas.drawRect(borderRect, borderPaint)

        val hwBmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { sw.copy(Bitmap.Config.HARDWARE, false) }.getOrNull()
        } else {
            null
        }
        return if (hwBmp != null) {
            sw.recycle()
            hwBmp.asImageBitmap()
        } else {
            sw.asImageBitmap()
        }
    }

    private fun drawAccentPlaceholder(
        canvas: Canvas,
        rect: RectF,
        accentColorHex: Long,
        isDaylight: Boolean = false,
    ) {
        val raw = accentColorHex.toInt()
        val r = AndroidColor.red(raw) / 255f
        val g = AndroidColor.green(raw) / 255f
        val b = AndroidColor.blue(raw) / 255f

        val deep = if (isDaylight) {
            AndroidColor.argb(
                255,
                ((r * 0.22f + 0.68f).coerceIn(0f, 1f) * 255f).roundToInt(),
                ((g * 0.22f + 0.70f).coerceIn(0f, 1f) * 255f).roundToInt(),
                ((b * 0.24f + 0.72f).coerceIn(0f, 1f) * 255f).roundToInt(),
            )
        } else {
            AndroidColor.argb(
                255,
                ((r * 0.22f + 0.04f).coerceIn(0f, 1f) * 255f).roundToInt(),
                ((g * 0.22f + 0.04f).coerceIn(0f, 1f) * 255f).roundToInt(),
                ((b * 0.26f + 0.06f).coerceIn(0f, 1f) * 255f).roundToInt(),
            )
        }
        val mid = if (isDaylight) {
            AndroidColor.argb(
                220,
                ((r * 0.36f + 0.56f).coerceIn(0f, 1f) * 255f).roundToInt(),
                ((g * 0.36f + 0.58f).coerceIn(0f, 1f) * 255f).roundToInt(),
                ((b * 0.38f + 0.60f).coerceIn(0f, 1f) * 255f).roundToInt(),
            )
        } else {
            AndroidColor.argb(
                180,
                (r * 255f).roundToInt(),
                (g * 255f).roundToInt(),
                (b * 255f).roundToInt(),
            )
        }
        val highlight = if (isDaylight) {
            AndroidColor.argb(
                245,
                ((r * 0.20f + 0.78f).coerceIn(0f, 1f) * 255f).roundToInt(),
                ((g * 0.20f + 0.79f).coerceIn(0f, 1f) * 255f).roundToInt(),
                ((b * 0.20f + 0.81f).coerceIn(0f, 1f) * 255f).roundToInt(),
            )
        } else {
            AndroidColor.argb(
                225,
                ((r * 0.72f + 0.14f).coerceIn(0f, 1f) * 255f).roundToInt(),
                ((g * 0.72f + 0.14f).coerceIn(0f, 1f) * 255f).roundToInt(),
                ((b * 0.78f + 0.16f).coerceIn(0f, 1f) * 255f).roundToInt(),
            )
        }

        val linearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                rect.width(),
                rect.height(),
                intArrayOf(highlight, mid, deep),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(rect, linearPaint)

        val radialPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                rect.width() * 0.5f,
                rect.height() * 0.5f,
                max(rect.width(), rect.height()) * 0.7f,
                intArrayOf(if (isDaylight) 0x45FFFFFF else 0x29FFFFFF, 0x00FFFFFF),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(rect, radialPaint)
    }
}
