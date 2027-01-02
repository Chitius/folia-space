package com.example.foliaspatial.p7f3a9c12.ui.spatial

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foliaspatial.p7f3a9c12.model.PlaybackOrderMode
import com.example.foliaspatial.p7f3a9c12.model.PlaylistTile
import com.example.foliaspatial.p7f3a9c12.model.SpatialVisualConfig
import com.example.foliaspatial.p7f3a9c12.ui.components.DiagonalExpandCollapseGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.DirectionalChevronGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.InwardCrosshairGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.OutlinePlayGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.PlaybackOrderGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SearchMagnifierGlyph
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt

private val TextMuted = Color(0xFFA1A1AA)
private val EditorialInk = Color(0xFFF7F4EE)
private val EditorialMuted = Color(0xFFC8C5BF)
private val IceCyan = Color(0xFF70D6FF)
private val ChipShape = RoundedCornerShape(8.dp)

internal val CollectionSeamFullWidth: Dp = 216.dp
internal val CollectionSeamCollapsedWidth: Dp = 52.dp

/**
 * Computes physical XR stereo elevation (dp above the Collection Spine plane) for the foreground
 * vertical editorial title. Tucks cleanly to `0.dp` as the spine rotates edge-on during 3D flip
 * transitions and floats `+11.dp` forward when expanded (`+6.dp` when collapsed to 52dp strip).
 */
internal fun computeFloatingCollectionTitleLiftDp(
    absFlipRotYDeg: Float,
    isCollapsed: Boolean,
    expandedLiftDp: Float = XrZLayers.WALL_COLLECTION_TITLE - XrZLayers.WALL_COLLECTION_SPINE,
    collapsedLiftDp: Float = 6.0f,
): Float {
    if (absFlipRotYDeg >= FLIP_EDGE_CUTOFF_DEG) return 0f
    val maxLift = if (isCollapsed) collapsedLiftDp else expandedLiftDp
    if (absFlipRotYDeg <= 0.05f) return maxLift
    val c = cos(Math.toRadians(absFlipRotYDeg.toDouble())).toFloat().coerceIn(0f, 1f)
    return maxLift * c * c
}

internal enum class OffscreenSpineSide { NONE, LEFT, RIGHT }

internal fun resolveOffscreenSpineSide(
    seamLeftPx: Float,
    seamTopPx: Float,
    seamWidthPx: Float,
    seamHeightPx: Float,
    viewportWidthPx: Float,
    edgeTriggerPx: Float,
    pivotXPx: Float,
    pivotYPx: Float,
    tiltDeg: Float,
): OffscreenSpineSide {
    val bounds = computeRotatedTileScreenBounds(
        tileLeft = seamLeftPx,
        tileTop = seamTopPx,
        tileWidth = seamWidthPx,
        tileHeight = seamHeightPx,
        pivotX = pivotXPx,
        pivotY = pivotYPx,
        tiltDeg = tiltDeg,
    )
    return when {
        bounds.maxX <= edgeTriggerPx -> OffscreenSpineSide.LEFT
        bounds.minX >= viewportWidthPx - edgeTriggerPx -> OffscreenSpineSide.RIGHT
        else -> OffscreenSpineSide.NONE
    }
}

@Composable
internal fun OffscreenSpineQuickNavPill(
    title: String,
    pointLeft: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val segments = remember(title) { tokenizeVerticalEditorialTitle(title, maxUnits = 10) }
    Column(
        modifier = modifier
            .width(42.dp)
            .liquidGlassBubble(shape = CircleShape, denser = true)
            .spatialHoverEffect()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(GlassNavChipFill),
            contentAlignment = Alignment.Center,
        ) {
            DirectionalChevronGlyph(pointLeft = pointLeft, tint = GlassNavInk, size = 13.dp)
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            segments.forEach { seg ->
                when (seg) {
                    is VerticalTitleSegment.UprightChar -> {
                        Text(
                            text = seg.ch,
                            style = PicoTheme.typography.labelSmall.copy(
                                fontSize = 12.5.sp,
                                lineHeight = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = GlassInkPrimary,
                            maxLines = 1,
                        )
                    }

                    is VerticalTitleSegment.RotatedRun -> {
                        Layout(
                            content = {
                                Text(
                                    text = seg.text,
                                    style = PicoTheme.typography.labelSmall.copy(
                                        fontSize = 10.5.sp,
                                        lineHeight = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = GlassInkPrimary,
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
}

internal sealed interface VerticalTitleSegment {
    data class UprightChar(val ch: String) : VerticalTitleSegment
    data class RotatedRun(val text: String) : VerticalTitleSegment
}

private const val VERTICAL_ROTATE_CJK_PUNCT = "《》〈〉「」『』（）【】〔〕ー—–…～~"

/**
 * Wraps an editorial playlist title into multi-column `vertical-rl` columns (Column 0 on right,
 * Column 1 to its left, etc.) so long titles wrap gracefully downward and leftward instead of
 * truncating prematurely.
 */
internal fun wrapVerticalEditorialTitleColumns(
    raw: String,
    maxUnitsPerColumn: Int = 14,
    maxColumns: Int = 3,
): List<List<VerticalTitleSegment>> {
    val text = raw.trim()
    if (text.isEmpty()) return emptyList()
    val safePerCol = maxUnitsPerColumn.coerceAtLeast(4).toFloat()
    val safeMaxCols = maxColumns.coerceAtLeast(1)

    // Tokenize generously across all allowed columns (only append ellipsis if overflowing all columns).
    val allTokens = tokenizeVerticalEditorialTitle(
        raw = text,
        maxUnits = (safePerCol.toInt() * safeMaxCols + 8),
    )
    if (allTokens.isEmpty()) return emptyList()

    fun segmentVerticalUnits(seg: VerticalTitleSegment): Float = when (seg) {
        is VerticalTitleSegment.UprightChar -> 1.0f
        is VerticalTitleSegment.RotatedRun -> (seg.text.length * 0.62f).coerceAtLeast(1.0f)
    }

    val columns = mutableListOf<MutableList<VerticalTitleSegment>>()
    var currentCol = mutableListOf<VerticalTitleSegment>()
    var currentUnits = 0f
    var truncated = false

    for (seg in allTokens) {
        val segUnits = segmentVerticalUnits(seg)
        if (currentCol.isNotEmpty() && currentUnits + segUnits > safePerCol) {
            if (columns.size + 1 < safeMaxCols) {
                columns.add(currentCol)
                currentCol = mutableListOf()
                currentUnits = 0f
            } else {
                truncated = true
                break
            }
        }
        currentCol.add(seg)
        currentUnits += segUnits
    }
    if (currentCol.isNotEmpty()) {
        if (truncated && currentCol.last() != VerticalTitleSegment.UprightChar("…")) {
            currentCol[currentCol.lastIndex] = VerticalTitleSegment.UprightChar("…")
        }
        columns.add(currentCol)
    }
    return columns
}

internal fun tokenizeVerticalEditorialTitle(raw: String, maxUnits: Int = 22): List<VerticalTitleSegment> {
    val text = raw.trim()
    if (text.isEmpty() || maxUnits <= 0) return emptyList()

    val out = mutableListOf<VerticalTitleSegment>()
    var i = 0
    while (i < text.length && out.size < maxUnits) {
        val ch = text[i]
        when {
            ch.isWhitespace() -> i++
            ch.code in 0x21..0x7E -> {
                val start = i
                while (i < text.length) {
                    val cur = text[i]
                    if (cur.code in 0x21..0x7E) {
                        i++
                    } else if (cur == ' ' && i + 1 < text.length && text[i + 1].code in 0x21..0x7E) {
                        i++
                    } else {
                        break
                    }
                }
                val run = text.substring(start, i).trim()
                if (run.isNotEmpty()) out.add(VerticalTitleSegment.RotatedRun(run))
            }

            else -> {
                out.add(VerticalTitleSegment.UprightChar(ch.toString()))
                i++
            }
        }
    }
    if (i < text.length && out.isNotEmpty()) {
        if (out.size >= maxUnits) {
            out[out.lastIndex] = VerticalTitleSegment.UprightChar("…")
        } else {
            out.add(VerticalTitleSegment.UprightChar("…"))
        }
    }
    return out
}

/**
 * Textured central vertical editorial spine (`216.dp` full / `52.dp` collapsed strip)
 * embedded in the `-4°` Collection wall. Bleeds seamlessly past both top & bottom edges and
 * toggles smoothly between full editorial spine and Desktop Folia compact narrow strip.
 */
@Composable
internal fun BravaisCollectionSeam(
    tile: PlaylistTile,
    trackCount: Int,
    isLoading: Boolean,
    isCollapsed: Boolean,
    seamWidthDpState: State<Float>,
    filterQuery: String,
    onFilterQueryChange: (String) -> Unit,
    @Suppress("UNUSED_PARAMETER") onBack: () -> Unit,
    onRecenter: () -> Unit,
    onToggleCollapse: () -> Unit,
    onPlayAll: () -> Unit,
    onShufflePlay: () -> Unit,
    onAppendToQueue: () -> Unit,
    visualConfig: SpatialVisualConfig,
    backgroundCoverUrl: String?,
    isPlaying: Boolean,
    viewportW: Dp,
    panState: State<Offset>,
    viewportH: Dp,
    safeTop: Dp,
    bottomClearance: Dp,
    modifier: Modifier = Modifier,
    isDaylight: Boolean = false,
    seamFlipRotYDegState: State<Float>? = null,
    interactionEnabled: Boolean = true,
    bodyFadeModifier: Modifier = Modifier,
    leafFadeResolver: SeamLeafFadeSpanResolver? = null,
) {
    val accent = Color(tile.accentColorHex)
    val density = LocalDensity.current
    val spineHeight = viewportH + RotateBleed * 2
    val seamPalette = rememberCoverFluidPalette(
        coverUrl = backgroundCoverUrl,
        fallback = visualConfig.palette,
        useCoverThemeColors = visualConfig.useCoverThemeColors,
        isDaylight = isDaylight,
    )
    val spineInk = if (isDaylight) Color(0xFF1C1917) else EditorialInk
    val spineMuted = if (isDaylight) Color(0xFF44403C) else EditorialMuted
    val spineDisabled = if (isDaylight) Color(0xFF9CA3AF) else TextMuted
    val spineHairline = if (isDaylight) Color(0x221C1917) else Color(0x16FFFFFF)
    val spineVeilColor = if (isDaylight) {
        if (isCollapsed) Color(0x52FAF9F6) else Color(0x46F5F5F4)
    } else {
        if (isCollapsed) Color(0x48090A0E) else Color(0x3A090A0E)
    }
    val spineCardBg = if (isDaylight) Color(0x36FFFFFF) else Color(0x14000000)
    val spineCardBorder = if (isDaylight) Color(0x161C1917) else Color(0x12FFFFFF)
    val spineQuoteColor = spineInk.copy(alpha = if (isDaylight) 0.42f else 0.58f)
    val spineWarnColor = if (isDaylight) Color(0xFFB45309) else BravaisWarmGold
    val spineLoadingColor = if (isDaylight) Color(0xFF0284C7) else IceCyan
    val spinePlayAllBg = if (isDaylight) {
        Color(if (trackCount > 0) 0xFF1C1917 else 0x1A1C1917)
    } else {
        Color(if (trackCount > 0) 0x26FFFFFF else 0x12FFFFFF)
    }
    val spinePlayAllBorder = if (isDaylight) {
        Color(if (trackCount > 0) 0xFF1C1917 else 0x221C1917)
    } else {
        Color(if (trackCount > 0) 0x1EFFFFFF else 0x10FFFFFF)
    }
    val spinePlayAllInk = if (isDaylight) {
        if (trackCount > 0) Color(0xFFFAF9F6) else spineDisabled
    } else {
        if (trackCount > 0) EditorialInk else TextMuted
    }
    val spineSecondaryBtnBg = if (isDaylight) Color(0x88FFFFFF) else Color(0x1EFFFFFF)
    val spineSecondaryBtnBorder = if (isDaylight) Color(0x221C1917) else Color(0x1AFFFFFF)
    val spineQueueBtnBg = if (isDaylight) {
        Color(if (trackCount > 0) 0x7AFFFFFF else 0x3EFFFFFF)
    } else {
        Color(if (trackCount > 0) 0x1AFFFFFF else 0x0CFFFFFF)
    }
    val spineQueueBtnBorder = if (isDaylight) {
        Color(if (trackCount > 0) 0x201C1917 else 0x161C1917)
    } else {
        Color(if (trackCount > 0) 0x1AFFFFFF else 0x10FFFFFF)
    }

    val seamHiddenByFlip by remember(seamFlipRotYDegState, interactionEnabled) {
        derivedStateOf {
            if (!interactionEnabled) return@derivedStateOf true
            val ry = seamFlipRotYDegState?.value ?: 0f
            abs(ry) >= FLIP_EDGE_CUTOFF_DEG
        }
    }

    val titleCastShadowColor = if (isDaylight) {
        Color(0xFF1C1917).copy(alpha = 0.14f)
    } else {
        Color.Black.copy(alpha = 0.42f)
    }
    val expandFadePx = with(density) { 10.dp.toPx() }
    var spineRootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val targetSeamWidthDp = if (isCollapsed) CollectionSeamCollapsedWidth.value else CollectionSeamFullWidth.value
    val isSpineSettled = !seamHiddenByFlip &&
        abs(seamFlipRotYDegState?.value ?: 0f) < 0.8f &&
        abs(seamWidthDpState.value - targetSeamWidthDp) < 2f
    val stereoLiftFactor by animateFloatAsState(
        targetValue = if (isSpineSettled) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "collectionSpineStereoLiftFactor",
    )
    val titleMaxLiftDp = if (isCollapsed) 6.0f else (XrZLayers.WALL_COLLECTION_TITLE - XrZLayers.WALL_COLLECTION_SPINE)
    val buttonMaxLiftDp = if (isCollapsed) 6.0f else (XrZLayers.WALL_SEAM_BUTTONS - XrZLayers.WALL_COLLECTION_SPINE)
    val titleLiftProvider: () -> Float = remember(seamFlipRotYDegState, isCollapsed, titleMaxLiftDp) {
        {
            val absRy = abs(seamFlipRotYDegState?.value ?: 0f)
            computeFloatingCollectionTitleLiftDp(
                absFlipRotYDeg = absRy,
                isCollapsed = isCollapsed,
                expandedLiftDp = titleMaxLiftDp * stereoLiftFactor,
                collapsedLiftDp = titleMaxLiftDp * stereoLiftFactor,
            )
        }
    }
    val buttonLiftProvider: () -> Float = remember(seamFlipRotYDegState, isCollapsed, buttonMaxLiftDp) {
        {
            val absRy = abs(seamFlipRotYDegState?.value ?: 0f)
            computeFloatingCollectionTitleLiftDp(
                absFlipRotYDeg = absRy,
                isCollapsed = isCollapsed,
                expandedLiftDp = buttonMaxLiftDp * stereoLiftFactor,
                collapsedLiftDp = buttonMaxLiftDp * stereoLiftFactor,
            )
        }
    }
    val flatLiftProvider: () -> Float = remember { { 0f } }
    val spineCoordsProvider: () -> LayoutCoordinates? = remember { { spineRootCoords } }

    val flipLayerMod = Modifier.graphicsLayer {
        val ry = seamFlipRotYDegState?.value ?: 0f
        val absRy = abs(ry)
        when {
            absRy >= FLIP_EDGE_CUTOFF_DEG -> {
                scaleX = 0.001f
                alpha = 0f
            }
            absRy > 0.05f -> {
                val c = cos(Math.toRadians(absRy.toDouble())).toFloat()
                scaleX = c.coerceAtLeast(0.001f)
                alpha = (c * 1.4f).coerceIn(0f, 1f)
            }
            else -> {
                scaleX = 1f
                alpha = 1f
            }
        }
    }

    // Outer host stays free of `CompositingStrategy.Offscreen`:
    // - Child 0: Background fluid slice + editorial veil + hairlines wrapped in `bodyFadeModifier`.
    // - Child 1: Safe-Area Interactive & Stereo UI Layer where the vertical editorial title (+11.dp)
    //   and all discrete pill/circle buttons (+8.dp / +6.dp) float genuinely in XR space with
    //   per-leaf perspective-aligned wall-edge fading/clipping!
    Box(
        modifier = modifier
            .width(seamWidthDpState.value.dp)
            .height(spineHeight),
    ) {
        // Child 0: Spine Background Bleed Layer (wrapped in bodyFadeModifier for vertical/horizontal fade)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(bodyFadeModifier)
                .then(flipLayerMod)
                .onGloballyPositioned { spineRootCoords = it },
        ) {
            // Live active background slice matching Desktop Folia `has-clear-seam`
            Layout(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds(),
                content = {
                    NativeCoverFluidBackdrop(
                        palette = seamPalette,
                        coverUrl = backgroundCoverUrl,
                        backgroundMode = visualConfig.backgroundMode,
                        vibrancy = visualConfig.backgroundVibrancy,
                        isPlaying = isPlaying,
                        latentDisplayMode = visualConfig.latentDisplayMode,
                        nomandEffectMode = visualConfig.nomandEffectMode,
                        nomandOriginalColors = visualConfig.nomandOriginalColors,
                        soraBlank = visualConfig.soraBlank,
                        readabilityOverlayEnabled = false,
                    )
                },
            ) { measurables, constraints ->
                val fullW = with(density) { viewportW.roundToPx() }.coerceAtLeast(constraints.maxWidth)
                val fullH = constraints.maxHeight.coerceAtLeast(1)
                val placeable = measurables.first().measure(Constraints.fixed(fullW, fullH))
                layout(constraints.maxWidth, constraints.maxHeight) {
                    val curW = constraints.maxWidth.toFloat()
                    val leftInViewport = ((fullW - curW) * 0.5f + panState.value.x)
                        .coerceIn(0f, (fullW - curW).coerceAtLeast(0f))
                    placeable.place(-leftInViewport.roundToInt(), 0)
                }
            }

            // Translucent editorial paper veil (daylight Xuan-paper in `.is-daylight`, obsidian in dark) + crisp hairlines
            Spacer(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val fullSize = Size(size.width, size.height)
                        drawRect(
                            color = spineVeilColor,
                            size = fullSize,
                        )
                        drawRect(
                            brush = Brush.verticalGradient(
                                colorStops = if (isDaylight) {
                                    arrayOf(
                                        0.0f to Color(0x28FFFFFF),
                                        0.22f to Color.Transparent,
                                        0.78f to Color.Transparent,
                                        1.0f to Color(0x181C1917),
                                    )
                                } else {
                                    arrayOf(
                                        0.0f to Color(0x10F7F4EE),
                                        0.22f to Color.Transparent,
                                        0.78f to Color.Transparent,
                                        1.0f to Color(0x24000000),
                                    )
                                },
                            ),
                            size = fullSize,
                        )
                        drawLine(spineHairline, Offset(0f, 0f), Offset(0f, size.height), strokeWidth = 1.2f)
                        drawLine(spineHairline, Offset(size.width, 0f), Offset(size.width, size.height), strokeWidth = 1.2f)
                    },
            )
        }

        // Child 1: Non-Offscreen Safe-Area Interactive & Stereo UI Layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(flipLayerMod),
        ) {
        if (isCollapsed) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = RotateBleed + 28.dp,
                        bottom = RotateBleed + 116.dp,
                    )
                    .then(
                        if (seamHiddenByFlip) {
                            Modifier
                        } else {
                            Modifier.pointerInput(Unit) {
                                detectTapGestures { onToggleCollapse() }
                            }
                        },
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top cluster: floating Inward Crosshair Recenter (clean translucent pill, no detached ground shadow)
                SeamStereoFloatingBox(
                    seamRootCoordsProvider = spineCoordsProvider,
                    leafFadeResolver = leafFadeResolver,
                    liftDpProvider = buttonLiftProvider,
                    expandFadeRectPx = expandFadePx,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(spineSecondaryBtnBg, CircleShape)
                            .border(0.6.dp, spineSecondaryBtnBorder, CircleShape)
                            .spatialHoverEffect()
                            .clickable(enabled = !seamHiddenByFlip, onClick = onRecenter),
                        contentAlignment = Alignment.Center,
                    ) {
                        InwardCrosshairGlyph(tint = spineInk.copy(alpha = 0.90f), size = 15.dp)
                    }
                }

                // Upper-middle: Floating compact vertical playlist title (+6.dp) + flat track count
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    SeamStereoFloatingBox(
                        seamRootCoordsProvider = spineCoordsProvider,
                        leafFadeResolver = leafFadeResolver,
                        liftDpProvider = titleLiftProvider,
                        expandFadeRectPx = expandFadePx,
                        modifier = Modifier.weight(1f, fill = false),
                        groundShadow = {
                            CompactVerticalSpineTitle(
                                title = tile.title,
                                inkColor = titleCastShadowColor,
                                modifier = Modifier.offset(x = 1.8.dp, y = 2.4.dp),
                            )
                        },
                    ) {
                        CompactVerticalSpineTitle(
                            title = tile.title,
                            inkColor = spineInk,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    SeamStereoFloatingBox(
                        seamRootCoordsProvider = spineCoordsProvider,
                        leafFadeResolver = leafFadeResolver,
                        liftDpProvider = flatLiftProvider,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$trackCount",
                                style = PicoTheme.typography.bodyTiny
                                    .copy(
                                        fontSize = 10.5.sp,
                                        lineHeight = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    .merge(FoliaTabularNumeralStyle),
                                color = spineMuted,
                                maxLines = 1,
                            )
                            Text(
                                text = "首",
                                style = PicoTheme.typography.bodyTiny.copy(
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = spineMuted.copy(alpha = 0.85f),
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Bottom cluster: Floating ▷ Play All & 🔀 Shuffle (+6.dp, airy translucent pills) + flat ⤢ Expand
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SeamStereoFloatingBox(
                        seamRootCoordsProvider = spineCoordsProvider,
                        leafFadeResolver = leafFadeResolver,
                        liftDpProvider = buttonLiftProvider,
                        expandFadeRectPx = expandFadePx,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(spineSecondaryBtnBg, CircleShape)
                                .border(0.6.dp, spineSecondaryBtnBorder, CircleShape)
                                .spatialHoverEffect()
                                .clickable(enabled = !seamHiddenByFlip && trackCount > 0, onClick = onPlayAll),
                            contentAlignment = Alignment.Center,
                        ) {
                            OutlinePlayGlyph(
                                tint = if (trackCount > 0) spineInk else spineDisabled,
                                size = 15.dp,
                            )
                        }
                    }
                    SeamStereoFloatingBox(
                        seamRootCoordsProvider = spineCoordsProvider,
                        leafFadeResolver = leafFadeResolver,
                        liftDpProvider = buttonLiftProvider,
                        expandFadeRectPx = expandFadePx,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(spineSecondaryBtnBg, CircleShape)
                                .border(0.6.dp, spineSecondaryBtnBorder, CircleShape)
                                .spatialHoverEffect()
                                .clickable(enabled = !seamHiddenByFlip && trackCount > 0, onClick = onShufflePlay),
                            contentAlignment = Alignment.Center,
                        ) {
                            PlaybackOrderGlyph(
                                mode = PlaybackOrderMode.SHUFFLE,
                                tint = if (trackCount > 0) spineInk else spineDisabled,
                                size = 14.dp,
                            )
                        }
                    }
                    SeamStereoFloatingBox(
                        seamRootCoordsProvider = spineCoordsProvider,
                        leafFadeResolver = leafFadeResolver,
                        liftDpProvider = flatLiftProvider,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(spineSecondaryBtnBg, CircleShape)
                                .border(0.6.dp, spineSecondaryBtnBorder, CircleShape)
                                .spatialHoverEffect()
                                .clickable(enabled = !seamHiddenByFlip, onClick = onToggleCollapse),
                            contentAlignment = Alignment.Center,
                        ) {
                            DiagonalExpandCollapseGlyph(
                                expand = true,
                                tint = spineInk,
                                size = 14.dp,
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = 18.dp,
                        end = 18.dp,
                        top = RotateBleed + (safeTop + 8.dp).coerceAtLeast(24.dp),
                        bottom = RotateBleed + bottomClearance.coerceAtLeast(108.dp),
                    )
                    // Clicking the expanded spine background folds it into the compact 52dp strip.
                    .then(
                        if (seamHiddenByFlip) {
                            Modifier
                        } else {
                            Modifier.pointerInput(Unit) {
                                detectTapGestures { onToggleCollapse() }
                            }
                        },
                    ),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top: Clean inline filter field + floating collapse button (native bottom-left `<` handles Back!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SeamStereoFloatingBox(
                        seamRootCoordsProvider = spineCoordsProvider,
                        leafFadeResolver = leafFadeResolver,
                        liftDpProvider = flatLiftProvider,
                        modifier = Modifier.weight(1f),
                    ) {
                        CollectionSpineSearchField(
                            value = filterQuery,
                            onValueChange = onFilterQueryChange,
                            accentColor = if (isDaylight) Color(0xFF1C1917) else accent,
                            inkColor = spineInk,
                            mutedColor = spineMuted,
                            isDaylight = isDaylight,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    SeamStereoFloatingBox(
                        seamRootCoordsProvider = spineCoordsProvider,
                        leafFadeResolver = leafFadeResolver,
                        liftDpProvider = flatLiftProvider,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(spineSecondaryBtnBg, CircleShape)
                                .border(0.6.dp, spineSecondaryBtnBorder, CircleShape)
                                .spatialHoverEffect()
                                .clickable(enabled = !seamHiddenByFlip, onClick = onToggleCollapse),
                            contentAlignment = Alignment.Center,
                        ) {
                            DiagonalExpandCollapseGlyph(
                                expand = false,
                                tint = spineInk,
                                size = 12.dp,
                            )
                        }
                    }
                }

                // Center: Subtle rounded card frame (flat) + floating vertical editorial title (+11.dp above cast shadow!)
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                ) {
                    val titleAvailableHeight = (maxHeight - 20.dp).coerceAtLeast(140.dp)
                    // Flat card backdrop, border & corner quotes
                    SeamStereoFloatingBox(
                        seamRootCoordsProvider = spineCoordsProvider,
                        leafFadeResolver = leafFadeResolver,
                        liftDpProvider = flatLiftProvider,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(spineCardBg)
                                .border(0.75.dp, spineCardBorder, RoundedCornerShape(14.dp))
                                .then(
                                    if (seamHiddenByFlip) {
                                        Modifier
                                    } else {
                                        Modifier.pointerInput(Unit) {
                                            detectTapGestures { onToggleCollapse() }
                                        }
                                    },
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = "〃",
                                style = PicoTheme.typography.labelSmall.copy(fontSize = 15.sp),
                                color = spineQuoteColor,
                                modifier = Modifier.align(Alignment.TopEnd),
                            )
                            Text(
                                text = "〃",
                                style = PicoTheme.typography.labelSmall.copy(fontSize = 15.sp),
                                color = spineQuoteColor,
                                modifier = Modifier.align(Alignment.BottomStart),
                            )
                        }
                    }

                    // Centered stereo-floating vertical title (+11.dp) + flat status subtitle
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        SeamStereoFloatingBox(
                            seamRootCoordsProvider = spineCoordsProvider,
                            leafFadeResolver = leafFadeResolver,
                            liftDpProvider = titleLiftProvider,
                            expandFadeRectPx = expandFadePx,
                            groundShadow = {
                                VerticalEditorialTitle(
                                    title = tile.title,
                                    accentColor = titleCastShadowColor,
                                    inkColor = titleCastShadowColor,
                                    showQuotes = false,
                                    maxHeightDp = titleAvailableHeight,
                                    modifier = Modifier.offset(x = 3.dp, y = 4.dp),
                                )
                            },
                        ) {
                            VerticalEditorialTitle(
                                title = tile.title,
                                accentColor = accent,
                                inkColor = spineInk,
                                showQuotes = false,
                                maxHeightDp = titleAvailableHeight,
                            )
                        }
                        if (isLoading) {
                            Spacer(modifier = Modifier.height(10.dp))
                            SeamStereoFloatingBox(
                                seamRootCoordsProvider = spineCoordsProvider,
                                leafFadeResolver = leafFadeResolver,
                                liftDpProvider = flatLiftProvider,
                            ) {
                                Text(
                                    text = "正在加载曲目…",
                                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 11.sp),
                                    color = spineLoadingColor,
                                )
                            }
                        } else if (filterQuery.isNotBlank() && trackCount == 0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            SeamStereoFloatingBox(
                                seamRootCoordsProvider = spineCoordsProvider,
                                leafFadeResolver = leafFadeResolver,
                                liftDpProvider = flatLiftProvider,
                            ) {
                                Text(
                                    text = "无匹配曲目 · 清除",
                                    style = PicoTheme.typography.bodyTiny.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = spineWarnColor,
                                    modifier = Modifier.clickable { onFilterQueryChange("") },
                                )
                            }
                        }
                    }
                }

                // Bottom: Plain metadata row (flat) + 3 floating discrete action buttons (+8.dp above cast shadows!)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SeamStereoFloatingBox(
                        seamRootCoordsProvider = spineCoordsProvider,
                        leafFadeResolver = leafFadeResolver,
                        liftDpProvider = flatLiftProvider,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Start,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "$trackCount 首",
                                style = PicoTheme.typography.bodyTiny
                                    .copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    .merge(FoliaTabularNumeralStyle),
                                color = spineMuted,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SeamStereoFloatingBox(
                            seamRootCoordsProvider = spineCoordsProvider,
                            leafFadeResolver = leafFadeResolver,
                            liftDpProvider = buttonLiftProvider,
                            expandFadeRectPx = expandFadePx,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(36.dp)
                                    .clip(ChipShape)
                                    .background(spinePlayAllBg, ChipShape)
                                    .border(0.65.dp, spinePlayAllBorder, ChipShape)
                                    .spatialHoverEffect()
                                    .clickable(enabled = !seamHiddenByFlip && trackCount > 0, onClick = onPlayAll),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "▶ 播放全部",
                                    style = PicoTheme.typography.labelSmall.copy(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = spinePlayAllInk,
                                    maxLines = 1,
                                )
                            }
                        }
                        SeamStereoFloatingBox(
                            seamRootCoordsProvider = spineCoordsProvider,
                            leafFadeResolver = leafFadeResolver,
                            liftDpProvider = buttonLiftProvider,
                            expandFadeRectPx = expandFadePx,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 40.dp, height = 36.dp)
                                    .clip(ChipShape)
                                    .background(spineSecondaryBtnBg, ChipShape)
                                    .border(0.65.dp, spineSecondaryBtnBorder, ChipShape)
                                    .spatialHoverEffect()
                                    .clickable(enabled = !seamHiddenByFlip && trackCount > 0, onClick = onShufflePlay),
                                contentAlignment = Alignment.Center,
                            ) {
                                PlaybackOrderGlyph(
                                    mode = PlaybackOrderMode.SHUFFLE,
                                    tint = if (trackCount > 0) spineInk else spineDisabled,
                                    size = 15.dp,
                                )
                            }
                        }
                    }

                    SeamStereoFloatingBox(
                        seamRootCoordsProvider = spineCoordsProvider,
                        leafFadeResolver = leafFadeResolver,
                        liftDpProvider = buttonLiftProvider,
                        expandFadeRectPx = expandFadePx,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(32.dp)
                                .clip(ChipShape)
                                .background(spineQueueBtnBg, ChipShape)
                                .border(0.65.dp, spineQueueBtnBorder, ChipShape)
                                .spatialHoverEffect()
                                .clickable(enabled = !seamHiddenByFlip && trackCount > 0, onClick = onAppendToQueue),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "+ 加入播放队列",
                                style = PicoTheme.typography.labelSmall.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = if (trackCount > 0) spineInk else spineDisabled,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun CompactVerticalSpineTitle(
    title: String,
    modifier: Modifier = Modifier,
    inkColor: Color = EditorialInk,
) {
    val segments = remember(title) { tokenizeVerticalEditorialTitle(title, maxUnits = 18) }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.5.dp),
    ) {
        segments.forEach { seg ->
            when (seg) {
                is VerticalTitleSegment.UprightChar -> {
                    Text(
                        text = seg.ch,
                        style = PicoTheme.typography.labelMedium.copy(
                            fontSize = 14.5.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Bold,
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
                                style = PicoTheme.typography.labelMedium.copy(
                                    fontSize = 13.5.sp,
                                    lineHeight = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.4.sp,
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

@Composable
private fun VerticalEditorialTitle(
    title: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    inkColor: Color = EditorialInk,
    showQuotes: Boolean = true,
    maxHeightDp: Dp = 360.dp,
) {
    // Estimate how many upright vertical units fit inside the card height without vertical clipping,
    // then wrap long titles right-to-left (`writing-mode: vertical-rl`) into multiple columns!
    val unitHeightDp = 24.5f
    val usableHeightDp = (maxHeightDp.value - if (showQuotes) 54f else 22f).coerceAtLeast(140f)
    val maxUnitsPerColumn = (usableHeightDp / unitHeightDp).toInt().coerceIn(7, 19)
    val columns = remember(title, maxUnitsPerColumn) {
        wrapVerticalEditorialTitleColumns(
            raw = title,
            maxUnitsPerColumn = maxUnitsPerColumn,
            maxColumns = 3,
        )
    }
    val charFontSp = when {
        columns.size >= 3 -> 16.5.sp
        columns.size == 2 -> 18.5.sp
        else -> 20.sp
    }
    val charLineHeightSp = when {
        columns.size >= 3 -> 19.5.sp
        columns.size == 2 -> 21.5.sp
        else -> 23.sp
    }
    val asciiFontSp = when {
        columns.size >= 3 -> 15.sp
        columns.size == 2 -> 16.5.sp
        else -> 18.sp
    }
    val asciiLineHeightSp = when {
        columns.size >= 3 -> 17.sp
        columns.size == 2 -> 18.5.sp
        else -> 20.sp
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (showQuotes) {
            Text(
                text = "〃",
                style = PicoTheme.typography.labelSmall.copy(fontSize = 16.sp),
                color = accentColor.copy(alpha = 0.65f),
            )
        }
        // Render columns in right-to-left East Asian `vertical-rl` progression:
        // Column 1 stands on the RIGHT (top-to-bottom), Column 2 wraps to its LEFT (starting at top)!
        Row(
            horizontalArrangement = Arrangement.spacedBy(if (columns.size >= 3) 6.dp else 9.dp),
            verticalAlignment = Alignment.Top,
        ) {
            columns.asReversed().forEach { colSegments ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.5.dp),
                ) {
                    colSegments.forEach { seg ->
                        when (seg) {
                            is VerticalTitleSegment.UprightChar -> {
                                val rotatePunct = seg.ch.length == 1 && seg.ch[0] in VERTICAL_ROTATE_CJK_PUNCT
                                Text(
                                    text = seg.ch,
                                    style = PicoTheme.typography.headlineSmall.copy(
                                        fontSize = charFontSp,
                                        lineHeight = charLineHeightSp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = inkColor,
                                    maxLines = 1,
                                    modifier = if (rotatePunct) {
                                        Modifier.graphicsLayer { rotationZ = 90f }
                                    } else {
                                        Modifier
                                    },
                                )
                            }

                            is VerticalTitleSegment.RotatedRun -> {
                                Layout(
                                    content = {
                                        Text(
                                            text = seg.text,
                                            style = PicoTheme.typography.headlineSmall.copy(
                                                fontSize = asciiFontSp,
                                                lineHeight = asciiLineHeightSp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.6.sp,
                                            ),
                                            color = inkColor,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    },
                                    modifier = Modifier.padding(vertical = 3.dp),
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
        }
        if (showQuotes) {
            Text(
                text = "〃",
                style = PicoTheme.typography.labelSmall.copy(fontSize = 16.sp),
                color = accentColor.copy(alpha = 0.65f),
            )
        }
    }
}

@Composable
private fun CollectionSpineSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier,
    inkColor: Color = EditorialInk,
    mutedColor: Color = EditorialMuted,
    isDaylight: Boolean = false,
) {
    var isFocused by remember { mutableStateOf(false) }
    val idleLineColor = if (isDaylight) Color(0x331C1917) else Color(0x2EF7F4EE)
    val lineColor = if (isFocused) accentColor.copy(alpha = 0.82f) else idleLineColor
    Row(
        modifier = modifier
            .height(32.dp)
            .drawBehind {
                drawLine(
                    color = lineColor,
                    start = Offset(0f, size.height - 0.5.dp.toPx()),
                    end = Offset(size.width, size.height - 0.5.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SearchMagnifierGlyph(
            tint = if (isFocused) accentColor else mutedColor,
            size = 12.5.dp,
        )
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) {
                Text(
                    text = "搜索",
                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 11.5.sp),
                    color = mutedColor.copy(alpha = 0.85f),
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = PicoTheme.typography.bodyTiny.copy(
                    color = inkColor,
                    fontSize = 11.5.sp,
                ),
                cursorBrush = SolidColor(accentColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused },
            )
        }
        if (value.isNotEmpty()) {
            Text(
                text = "✕",
                style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                color = mutedColor,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onValueChange("") }
                    .padding(horizontal = 3.dp, vertical = 1.dp),
            )
        }
    }
}
