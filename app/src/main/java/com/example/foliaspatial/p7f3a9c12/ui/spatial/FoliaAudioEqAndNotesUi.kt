package com.example.foliaspatial.p7f3a9c12.ui.spatial

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foliaspatial.p7f3a9c12.model.AiSongThemeVariant
import com.example.foliaspatial.p7f3a9c12.model.AudioEffectChainParams
import com.example.foliaspatial.p7f3a9c12.model.AudioEffectParamId
import com.example.foliaspatial.p7f3a9c12.model.AudioEqPreset
import com.example.foliaspatial.p7f3a9c12.model.AudioEqState
import com.example.foliaspatial.p7f3a9c12.model.EQ_BAND_LABELS
import com.example.foliaspatial.p7f3a9c12.model.SongNoteRecord
import com.example.foliaspatial.p7f3a9c12.ui.components.CloseCrossGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.ResetUndoGlyph
import com.example.foliaspatial.p7f3a9c12.ui.components.SimpleChevronRightGlyph
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Switch
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.TextField
import com.pico.spatial.ui.design.TextFieldDefaults
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import kotlin.math.abs
import kotlin.math.roundToInt

private val AI_THEME_ACCENT_SWATCHES = listOf(
    "#f29cb8",
    "#7dd3fc",
    "#fde68a",
    "#a78bfa",
    "#6ee7b7",
    "#fdba74",
)

private val HEX_WITH_HASH_REGEX = Regex("^#[0-9a-fA-F]{6}$")
private val HEX_BARE_REGEX = Regex("^[0-9a-fA-F]{6}$")
private val NOTE_TAG_SPLIT_REGEX = Regex("[,，、;；\\s]+")

private fun formatEqBandReadout(gainDb: Float): String {
    val snapped = ((gainDb.coerceIn(-12f, 12f) * 2f).roundToInt() / 2f)
    if (abs(snapped) < 0.05f) return "0"
    val isWhole = abs(snapped - snapped.roundToInt().toFloat()) < 0.05f
    val num = if (isWhole) "${snapped.roundToInt()}" else "%.1f".format(snapped)
    return if (snapped > 0f) "+$num" else num
}

private fun summarizeActiveEffects(fx: AudioEffectChainParams): String {
    val parts = mutableListOf<String>()
    if (fx.highpassHz > 21f) parts += "低切 ${AudioEffectParamId.HIGHPASS.formatValue(fx.highpassHz)}"
    if (fx.lowpassHz < 19900f) parts += "高切 ${AudioEffectParamId.LOWPASS.formatValue(fx.lowpassHz)}"
    if (fx.drive > 0.01f) parts += "饱和 ${(fx.drive * 100f).roundToInt()}%"
    if (fx.crush > 0.01f) parts += "降质 ${(fx.crush * 100f).roundToInt()}%"
    if (fx.wow > 0.01f) parts += "抖晃 ${(fx.wow * 100f).roundToInt()}%"
    if (fx.noise > 0.01f) parts += "黑胶 ${(fx.noise * 100f).roundToInt()}%"
    if (abs(fx.width - 1f) > 0.02f) parts += "声场 ${(fx.width * 100f).roundToInt()}%"
    if (fx.space > 0.01f) parts += "混响 ${(fx.space * 100f).roundToInt()}%"
    if (fx.punch > 0.01f) parts += "压缩 ${(fx.punch * 100f).roundToInt()}%"
    return if (parts.isEmpty()) "无附加效果链" else parts.take(4).joinToString(" · ") + if (parts.size > 4) "…" else ""
}

/**
 * Full Desktop-aligned floating **音频效果器** window rendered beside `FoliaUnifiedEffectsPanel`:
 * - Header: title + subtitle + live status + master `Switch` + `✕` close
 * - 8 verbatim Desktop presets (`水平`, `Lo-Fi`, `收音机`, `大厅`, `人声`, `低音增强`, `自定义 1`, `自定义 2`) + `↺` reset
 * - Interactive 10-band vertical Graphic Equalizer (`31..16k Hz`, `-12..+12 dB`) with smooth cubic curve
 * - 3×3 precision Effect Chain slider grid (`低频截止`, `高频截止`, `饱和失真`, `比特降质`, `抖晃`, `黑胶噪声`, `立体声宽度`, `空间混响`, `动态压缩`)
 */
@Composable
internal fun AudioEffectsProcessorPopover(
    eqState: AudioEqState,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (AudioEqPreset) -> Unit,
    onBandGainChange: (Int, Float) -> Unit,
    onEffectParamChange: (AudioEffectParamId, Float) -> Unit,
    onResetSlot: () -> Unit,
    onClose: () -> Unit,
    compactHeight: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalFoliaChromePalette.current
    val outerShape = RoundedCornerShape(24.dp)
    val innerDeckShape = RoundedCornerShape(16.dp)
    val innerDeckFill = if (chrome.isDark) Color(0x9C0D0E13) else Color(0xC8EEF3FB)
    val innerDeckBorder = if (chrome.isDark) Color(0x0EFFFFFF) else Color(0x240F172A)
    val bands = eqState.normalizedBands()
    val fx = eqState.effects.sanitized()
    val canReset = eqState.preset != AudioEqPreset.FLAT ||
        bands.any { abs(it) > 0.05f } ||
        fx.activeEffectCount() > 0

    Column(
        modifier = modifier
            .width(if (compactHeight) 642.dp else 668.dp)
            .heightIn(max = if (compactHeight) 466.dp else 576.dp)
            .liquidGlassBubble(shape = outerShape, cornerRadiusDp = 24.dp, denser = true)
            .xrConsumePanelBackgroundTap()
            .padding(horizontal = 20.dp, vertical = if (compactHeight) 14.dp else 18.dp),
        verticalArrangement = Arrangement.spacedBy(if (compactHeight) 10.dp else 13.dp),
    ) {
        // 1) Header Row: 音频效果器 / 频段均衡与音频效果  |  音频处理已开启/关闭 [Switch] [✕]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "音频效果器",
                    style = PicoTheme.typography.titleSmall.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = GlassInkPrimary,
                )
                Text(
                    text = "频段均衡与音频效果",
                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 11.5.sp),
                    color = GlassInkSecondary,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (eqState.enabled) "音频处理已开启" else "音频处理已关闭",
                    style = PicoTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = if (eqState.enabled) GlassCyanInk else GlassInkSecondary,
                )
                Switch(
                    checked = eqState.enabled,
                    onCheckedChange = onToggleEnabled,
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(chrome.cardFill, CircleShape)
                        .border(0.6.dp, chrome.cardBorder, CircleShape)
                        .spatialHoverEffect()
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    CloseCrossGlyph(tint = GlassInkSecondary, size = 12.5.dp)
                }
            }
        }

        // 2) Preset Chips Row + Reset button (matching Desktop single horizontal strip!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AudioEqPreset.entries.forEach { preset ->
                    val selected = eqState.preset == preset
                    val chipShape = RoundedCornerShape(9.dp)
                    val chipBg = when {
                        selected && chrome.isDark -> Color(0xFF93C5FD)
                        selected -> Color(0xFF2563EB)
                        else -> chrome.cardFill
                    }
                    val chipInk = when {
                        selected && chrome.isDark -> Color(0xFF0F172A)
                        selected -> Color.White
                        else -> GlassInkPrimary
                    }
                    Box(
                        modifier = Modifier
                            .height(29.dp)
                            .clip(chipShape)
                            .background(chipBg, chipShape)
                            .border(
                                width = if (selected) 0.dp else 0.6.dp,
                                color = if (selected) Color.Transparent else chrome.cardBorder,
                                shape = chipShape,
                            )
                            .spatialHoverEffect()
                            .clickable { onSelectPreset(preset) }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = preset.displayName,
                            style = PicoTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = chipInk,
                            maxLines = 1,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(29.dp)
                    .alpha(if (canReset) 1f else 0.40f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(chrome.cardFill, RoundedCornerShape(9.dp))
                    .border(0.6.dp, chrome.cardBorder, RoundedCornerShape(9.dp))
                    .then(
                        if (canReset) {
                            Modifier
                                .spatialHoverEffect()
                                .clickable(onClick = onResetSlot)
                        } else {
                            Modifier
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                ResetUndoGlyph(tint = GlassInkSecondary, size = 14.dp)
            }
        }

        // Scrollable body ONLY if host window is extra tight (normal Stage fits 100% zero-scroll!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(if (compactHeight) 10.dp else 13.dp),
        ) {
            // 3) 频段增益 — 10-Band Interactive Vertical Graphic EQ Deck
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    text = "频段增益",
                    style = PicoTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = GlassInkSecondary,
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(innerDeckShape)
                        .background(innerDeckFill, innerDeckShape)
                        .border(if (chrome.isDark) 0.55.dp else 0.7.dp, innerDeckBorder, innerDeckShape)
                        .padding(horizontal = 14.dp, vertical = if (compactHeight) 10.dp else 12.dp),
                ) {
                    GraphicEqualizer10BandDeck(
                        bandsDb = bands,
                        enabled = eqState.enabled,
                        graphHeight = if (compactHeight) 96.dp else 124.dp,
                        onBandGainChange = onBandGainChange,
                    )
                }
            }

            // 4) 效果链 — 3×3 Precision Effect Chain Slider Grid ("在频段之后处理")
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "效果链",
                        style = PicoTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = GlassInkSecondary,
                    )
                    Text(
                        text = "在频段之后处理",
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 11.sp),
                        color = GlassInkSecondary.copy(alpha = 0.78f),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(innerDeckShape)
                        .background(innerDeckFill, innerDeckShape)
                        .border(if (chrome.isDark) 0.55.dp else 0.7.dp, innerDeckBorder, innerDeckShape)
                        .alpha(if (eqState.enabled) 1f else 0.62f)
                        .padding(horizontal = 14.dp, vertical = if (compactHeight) 10.dp else 12.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compactHeight) 8.dp else 11.dp),
                ) {
                    AudioEffectParamId.entries.chunked(3).forEach { rowParams ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            rowParams.forEach { param ->
                                AudioEffectMiniSliderCell(
                                    param = param,
                                    value = fx.get(param),
                                    enabled = eqState.enabled,
                                    onValueChange = { next -> onEffectParamChange(param, next) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(3 - rowParams.size) { Spacer(modifier = Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GraphicEqualizer10BandDeck(
    bandsDb: List<Float>,
    enabled: Boolean,
    graphHeight: Dp,
    onBandGainChange: (Int, Float) -> Unit,
) {
    val chrome = LocalFoliaChromePalette.current
    val accentColor = if (enabled) {
        if (chrome.isDark) Color(0xFF7DD3FC) else Color(0xFF2563EB)
    } else {
        if (chrome.isDark) Color(0xFF64748B) else Color(0xFF94A3B8)
    }
    val railColor = if (chrome.isDark) Color(0x28FFFFFF) else Color(0x220F172A)
    val zeroLineColor = if (chrome.isDark) Color(0x4094A3B8) else Color(0x38475569)
    val knobFill = if (chrome.isDark) Color(0xFFE2E8F0) else Color.White
    val knobBorder = if (enabled) accentColor else Color(0xFF64748B)
    val latestOnChange by rememberUpdatedState(onBandGainChange)
    var hoveredBandIdx by remember { mutableIntStateOf(-1) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.68f),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Top live dB numeric readouts aligned over each of the 10 bands
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(modifier = Modifier.width(38.dp))
            Row(modifier = Modifier.weight(1f)) {
                for (i in EQ_BAND_LABELS.indices) {
                    val gain = bandsDb.getOrElse(i) { 0f }
                    Text(
                        text = formatEqBandReadout(gain),
                        style = PicoTheme.typography.bodyTiny.copy(
                            fontSize = 10.sp,
                            fontWeight = if (abs(gain) > 0.05f) FontWeight.SemiBold else FontWeight.Normal,
                        ).merge(FoliaTabularNumeralStyle),
                        color = if (enabled && abs(gain) > 0.05f) GlassCyanInk else GlassInkSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(modifier = Modifier.width(18.dp))
        }

        // Middle: left +12/0/-12 dB axis + interactive 10-band fader graph
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(graphHeight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .width(38.dp)
                    .fillMaxHeight()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                val axisStyle = PicoTheme.typography.bodyTiny.copy(fontSize = 9.5.sp)
                    .merge(FoliaTabularNumeralStyle)
                Text("+12 dB", style = axisStyle, color = GlassInkSecondary)
                Text("0", style = axisStyle, color = GlassInkSecondary)
                Text("-12 dB", style = axisStyle, color = GlassInkSecondary)
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(start = 6.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val vPad = 9.dp.toPx()
                    val usableH = (h - vPad * 2f).coerceAtLeast(12f)
                    val zeroY = vPad + usableH * 0.5f
                    val colW = w / EQ_BAND_LABELS.size.toFloat()

                    val pts = List(EQ_BAND_LABELS.size) { i ->
                        val g = bandsDb.getOrElse(i) { 0f }.coerceIn(-12f, 12f)
                        val normY = (12f - g) / 24f
                        Offset(colW * (i + 0.5f), vPad + normY * usableH)
                    }

                    // Horizontal 0 dB center axis
                    drawLine(
                        color = zeroLineColor,
                        start = Offset(colW * 0.35f, zeroY),
                        end = Offset(w - colW * 0.35f, zeroY),
                        strokeWidth = 1.dp.toPx(),
                    )

                    // Vertical rails + active segment from 0 dB to knob
                    val railStroke = 1.8.dp.toPx()
                    pts.forEachIndexed { idx, pt ->
                        val isBandHovered = idx == hoveredBandIdx
                        drawLine(
                            color = if (isBandHovered) accentColor.copy(alpha = 0.42f) else railColor,
                            start = Offset(pt.x, vPad),
                            end = Offset(pt.x, h - vPad),
                            strokeWidth = if (isBandHovered) 2.2.dp.toPx() else railStroke,
                            cap = StrokeCap.Round,
                        )
                        if (abs(pt.y - zeroY) > 1f) {
                            drawLine(
                                color = accentColor.copy(alpha = if (isBandHovered) 0.78f else 0.55f),
                                start = Offset(pt.x, zeroY),
                                end = pt,
                                strokeWidth = 2.6.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    }

                    // Smooth cubic spline linking all 10 band points + translucent area fill
                    val curvePath = Path().apply {
                        moveTo(pts.first().x, pts.first().y)
                        for (i in 0 until pts.lastIndex) {
                            val p0 = pts[i]
                            val p1 = pts[i + 1]
                            val midX = (p0.x + p1.x) * 0.5f
                            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                        }
                    }
                    val fillPath = Path().apply {
                        addPath(curvePath)
                        lineTo(pts.last().x, zeroY)
                        lineTo(pts.first().x, zeroY)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                accentColor.copy(alpha = if (enabled) 0.24f else 0.08f),
                                accentColor.copy(alpha = 0.02f),
                                accentColor.copy(alpha = if (enabled) 0.16f else 0.05f),
                            ),
                            startY = vPad,
                            endY = h - vPad,
                        ),
                    )
                    drawPath(
                        path = curvePath,
                        color = accentColor.copy(alpha = if (enabled) 0.85f else 0.45f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )

                    // 10 crisp circular fader knobs (tight hover halo directly on hovered knob — zero white box!)
                    val baseKnobR = 6.2.dp.toPx()
                    pts.forEachIndexed { idx, pt ->
                        val isBandHovered = idx == hoveredBandIdx
                        val activeBand = enabled && abs(bandsDb.getOrElse(idx) { 0f }) > 0.05f
                        val knobR = if (isBandHovered) baseKnobR * 1.18f else baseKnobR
                        if (isBandHovered || activeBand) {
                            drawCircle(
                                color = accentColor.copy(alpha = if (isBandHovered) 0.34f else 0.24f),
                                radius = knobR * (if (isBandHovered) 1.75f else 1.50f),
                                center = pt,
                            )
                        }
                        drawCircle(
                            color = knobFill,
                            radius = knobR,
                            center = pt,
                        )
                        drawCircle(
                            color = if (isBandHovered) accentColor else knobBorder,
                            radius = knobR,
                            center = pt,
                            style = Stroke(width = if (isBandHovered || activeBand) 1.8.dp.toPx() else 1.dp.toPx()),
                        )
                    }
                }

                // Transparent per-band vertical drag / tap / double-tap-to-zero interactive columns
                // Uses tight in-Canvas circular knob glow instead of oversized rectangular spatialHoverEffect()!
                Row(modifier = Modifier.fillMaxSize()) {
                    for (bandIdx in EQ_BAND_LABELS.indices) {
                        var lastTapMs by remember(bandIdx) { mutableStateOf(0L) }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .pointerInput(bandIdx) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                                            when (ev.type) {
                                                PointerEventType.Enter -> hoveredBandIdx = bandIdx
                                                PointerEventType.Exit -> if (hoveredBandIdx == bandIdx) hoveredBandIdx = -1
                                            }
                                        }
                                    }
                                }
                                .pointerInput(bandIdx) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val vPadPx = 9.dp.toPx()
                                        val usableH = (size.height - vPadPx * 2f).coerceAtLeast(12f)

                                        fun applyY(py: Float) {
                                            val frac = ((py - vPadPx) / usableH).coerceIn(0f, 1f)
                                            val rawDb = 12f - frac * 24f
                                            val snapped = ((rawDb * 2f).roundToInt() / 2f).coerceIn(-12f, 12f)
                                            latestOnChange(bandIdx, snapped)
                                        }

                                        val now = System.currentTimeMillis()
                                        val isDoubleTap = (now - lastTapMs) < 300L
                                        lastTapMs = now
                                        var dragged = false

                                        if (!isDoubleTap) {
                                            applyY(down.position.y)
                                        }
                                        down.consume()

                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Main)
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                            if (!change.pressed) {
                                                if (isDoubleTap && !dragged) {
                                                    latestOnChange(bandIdx, 0f)
                                                }
                                                change.consume()
                                                break
                                            }
                                            if (abs(change.position.y - down.position.y) > 4f) {
                                                dragged = true
                                            }
                                            applyY(change.position.y)
                                            change.consume()
                                        }
                                    }
                                },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(18.dp))
        }

        // Bottom frequency labels (`31 .. 16k  Hz`)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(modifier = Modifier.width(38.dp))
            Row(modifier = Modifier.weight(1f).padding(start = 6.dp)) {
                val freqStyle = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp)
                    .merge(FoliaTabularNumeralStyle)
                EQ_BAND_LABELS.forEach { freqLabel ->
                    Text(
                        text = freqLabel,
                        style = freqStyle,
                        color = GlassInkSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Text(
                text = "Hz",
                style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
                color = GlassInkSecondary.copy(alpha = 0.78f),
                textAlign = TextAlign.End,
                modifier = Modifier.width(18.dp),
            )
        }
    }
}

@Composable
private fun AudioEffectMiniSliderCell(
    param: AudioEffectParamId,
    value: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalFoliaChromePalette.current
    val isModified = abs(value - param.neutral) > if (param.isHzUnit) 1f else 0.005f
    val fraction = param.valueToFraction(value)
    val neutralFraction = param.valueToFraction(param.neutral)
    val latestOnChange by rememberUpdatedState(onValueChange)

    val trackBg = if (chrome.isDark) Color(0x2EFFFFFF) else Color(0x220F172A)
    val activeFill = if (enabled) {
        if (chrome.isDark) Color(0xFF7DD3FC) else Color(0xFF2563EB)
    } else {
        if (chrome.isDark) Color(0xFF64748B) else Color(0xFF94A3B8)
    }
    val knobColor = if (chrome.isDark) Color(0xFFE2E8F0) else Color.White

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = param.label,
                    style = PicoTheme.typography.bodySmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = GlassInkPrimary,
                    maxLines = 1,
                )
                if (param.addsNoise) {
                    val badgeShape = RoundedCornerShape(5.dp)
                    Box(
                        modifier = Modifier
                            .clip(badgeShape)
                            .background(
                                if (chrome.isDark) Color(0x22FFFFFF) else Color(0x160F172A),
                                badgeShape,
                            )
                            .padding(horizontal = 4.5.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = "噪声",
                            style = PicoTheme.typography.bodyTiny.copy(fontSize = 8.5.sp),
                            color = GlassInkSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
            Text(
                text = param.formatValue(value),
                style = PicoTheme.typography.bodyTiny.copy(
                    fontSize = 10.5.sp,
                    fontWeight = if (isModified) FontWeight.SemiBold else FontWeight.Normal,
                ).merge(FoliaTabularNumeralStyle),
                color = if (enabled && isModified) GlassCyanInk else GlassInkSecondary,
                maxLines = 1,
            )
        }

        // Sleek Desktop-proportional precision slider (tap, drag, double-tap to reset to neutral)
        // Uses tight in-Canvas circular thumb halo instead of an oversized white rectangular spatialHoverEffect() box!
        var lastTapMs by remember(param) { mutableStateOf(0L) }
        var isSliderHovered by remember(param) { mutableStateOf(false) }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .pointerInput(param) {
                    awaitPointerEventScope {
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            when (ev.type) {
                                PointerEventType.Enter -> isSliderHovered = true
                                PointerEventType.Exit -> isSliderHovered = false
                            }
                        }
                    }
                }
                .pointerInput(param) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val hPad = 7.dp.toPx()
                        val usableW = (size.width - hPad * 2f).coerceAtLeast(12f)

                        fun applyX(px: Float) {
                            val frac = ((px - hPad) / usableW).coerceIn(0f, 1f)
                            latestOnChange(param.fractionToValue(frac))
                        }

                        val now = System.currentTimeMillis()
                        val isDoubleTap = (now - lastTapMs) < 300L
                        lastTapMs = now
                        var dragged = false

                        if (!isDoubleTap) {
                            applyX(down.position.x)
                        }
                        down.consume()

                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (isDoubleTap && !dragged) {
                                    latestOnChange(param.neutral)
                                }
                                change.consume()
                                break
                            }
                            if (abs(change.position.x - down.position.x) > 4f) {
                                dragged = true
                            }
                            applyX(change.position.x)
                            change.consume()
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val hPad = 7.dp.toPx()
                val usableW = (size.width - hPad * 2f).coerceAtLeast(12f)
                val cy = size.height * 0.5f
                val trackH = 3.6.dp.toPx()
                val knobR = 6.dp.toPx()

                // Full background rail
                drawRoundRect(
                    color = if (isSliderHovered) activeFill.copy(alpha = 0.28f) else trackBg,
                    topLeft = Offset(hPad, cy - trackH * 0.5f),
                    size = Size(usableW, trackH),
                    cornerRadius = CornerRadius(trackH * 0.5f, trackH * 0.5f),
                )

                // Active progress fill (drawn cleanly from 0 or from neutral on HighCut/Width)
                val knobX = hPad + fraction * usableW
                val fillStart = when (param) {
                    AudioEffectParamId.LOWPASS -> hPad
                    AudioEffectParamId.WIDTH -> minOf(knobX, hPad + neutralFraction * usableW)
                    else -> hPad
                }
                val fillEnd = when (param) {
                    AudioEffectParamId.LOWPASS -> knobX
                    AudioEffectParamId.WIDTH -> maxOf(knobX, hPad + neutralFraction * usableW)
                    else -> knobX
                }
                if (fillEnd - fillStart > 1f) {
                    drawRoundRect(
                        color = activeFill.copy(alpha = if (enabled) (if (isSliderHovered) 0.94f else 0.78f) else 0.42f),
                        topLeft = Offset(fillStart, cy - trackH * 0.5f),
                        size = Size(fillEnd - fillStart, trackH),
                        cornerRadius = CornerRadius(trackH * 0.5f, trackH * 0.5f),
                    )
                }

                // Crisp circular thumb with subtle focused ring on hover
                val drawKnobR = if (isSliderHovered) knobR * 1.18f else knobR
                if (isSliderHovered) {
                    drawCircle(
                        color = activeFill.copy(alpha = 0.30f),
                        radius = drawKnobR * 1.65f,
                        center = Offset(knobX, cy),
                    )
                }
                drawCircle(
                    color = knobColor,
                    radius = drawKnobR,
                    center = Offset(knobX, cy),
                )
                drawCircle(
                    color = if (isSliderHovered || (enabled && isModified)) activeFill else Color(0x6664748B),
                    radius = drawKnobR,
                    center = Offset(knobX, cy),
                    style = Stroke(width = if (isSliderHovered) 1.6.dp.toPx() else 1.2.dp.toPx()),
                )
            }
        }
    }
}

/**
 * Compact 10-band EQ & Effect Chain summary card shown inside the narrow `音效` tab
 * and inside [HomeSettingsSpatialModal]. Displays a live 10-band curve preview,
 * the 8 Desktop presets, active effects summary, and a one-tap launcher into the
 * full floating [AudioEffectsProcessorPopover].
 */
@Composable
internal fun AudioEqualizerControlBlock(
    eqState: AudioEqState,
    useModalTokens: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (AudioEqPreset) -> Unit,
    onOpenFullProcessor: (() -> Unit)? = null,
) {
    val chrome = LocalFoliaChromePalette.current
    val presetRows = remember { AudioEqPreset.entries.chunked(4) }
    val bands = eqState.normalizedBands()
    val fx = eqState.effects.sanitized()
    val curveShape = RoundedCornerShape(12.dp)
    val curveFill = if (chrome.isDark) Color(0x880B0F18) else Color(0xC2ECF2FC)
    val accentColor = if (eqState.enabled) {
        if (chrome.isDark) Color(0xFF7DD3FC) else Color(0xFF2563EB)
    } else {
        if (chrome.isDark) Color(0xFF64748B) else Color(0xFF94A3B8)
    }

    PanelGroupCard(
        useModalTokens = useModalTokens,
        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "音频效果器 (10 段 EQ)",
                    style = PicoTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = GlassInkPrimary,
                )
                Text(
                    text = if (eqState.enabled) {
                        "${eqState.preset.displayName} · ${summarizeActiveEffects(fx)}"
                    } else {
                        "未启用 · 保持原声直出"
                    },
                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp)
                        .merge(FoliaTabularNumeralStyle),
                    color = if (eqState.enabled) GlassCyanInk else GlassInkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Switch(
                checked = eqState.enabled,
                onCheckedChange = onToggleEnabled,
            )
        }

        // Live 10-band mini EQ response curve preview (tap to open full Audio Effects Processor!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(curveShape)
                .background(curveFill, curveShape)
                .border(0.6.dp, chrome.cardBorder, curveShape)
                .then(
                    if (onOpenFullProcessor != null) {
                        Modifier
                            .spatialHoverEffect()
                            .clickable(onClick = onOpenFullProcessor)
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = 10.dp, vertical = 7.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val vPad = 6.dp.toPx()
                val usableH = (h - vPad * 2f).coerceAtLeast(8f)
                val zeroY = vPad + usableH * 0.5f
                val stepX = w / (EQ_BAND_LABELS.size - 1).coerceAtLeast(1).toFloat()

                drawLine(
                    color = if (chrome.isDark) Color(0x28FFFFFF) else Color(0x200F172A),
                    start = Offset(0f, zeroY),
                    end = Offset(w, zeroY),
                    strokeWidth = 1.dp.toPx(),
                )

                val pts = List(EQ_BAND_LABELS.size) { i ->
                    val g = bands.getOrElse(i) { 0f }.coerceIn(-12f, 12f)
                    Offset(i * stepX, vPad + ((12f - g) / 24f) * usableH)
                }
                val curve = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    for (i in 0 until pts.lastIndex) {
                        val p0 = pts[i]
                        val p1 = pts[i + 1]
                        val mx = (p0.x + p1.x) * 0.5f
                        cubicTo(mx, p0.y, mx, p1.y, p1.x, p1.y)
                    }
                }
                val fill = Path().apply {
                    addPath(curve)
                    lineTo(pts.last().x, zeroY)
                    lineTo(pts.first().x, zeroY)
                    close()
                }
                drawPath(
                    path = fill,
                    color = accentColor.copy(alpha = if (eqState.enabled) 0.22f else 0.08f),
                )
                drawPath(
                    path = curve,
                    color = accentColor,
                    style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                pts.forEach { pt ->
                    drawCircle(
                        color = accentColor,
                        radius = 2.6.dp.toPx(),
                        center = pt,
                    )
                }
            }
        }

        // 2-row 8-preset selector matching Desktop verbatim
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            presetRows.forEach { rowPresets ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    rowPresets.forEach { preset ->
                        PanelTonalPill(
                            label = preset.displayName,
                            selected = eqState.preset == preset,
                            onClick = { onSelectPreset(preset) },
                            useModalTokens = useModalTokens,
                            height = 28.dp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(4 - rowPresets.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        if (onOpenFullProcessor != null) {
            val openShape = RoundedCornerShape(11.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(33.dp)
                    .clip(openShape)
                    .background(chrome.cyanFill.copy(alpha = if (chrome.isDark) 0.36f else 0.56f), openShape)
                    .border(0.7.dp, GlassCyanBorder, openShape)
                    .spatialHoverEffect()
                    .clickable(onClick = onOpenFullProcessor)
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "展开完整 10 段均衡与效果链",
                    style = PicoTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = GlassCyanInk,
                )
                SimpleChevronRightGlyph(tint = GlassCyanInk, size = 12.dp)
            }
        }
    }
}

private fun parseNoteTags(raw: String): List<String> =
    raw.split(NOTE_TAG_SPLIT_REGEX)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()

private fun normalizeAccentHex(raw: String, fallback: String): String {
    val trimmed = raw.trim()
    val candidate = when {
        HEX_WITH_HASH_REGEX.matches(trimmed) -> trimmed
        HEX_BARE_REGEX.matches(trimmed) -> "#$trimmed"
        else -> {
            val fb = fallback.trim()
            when {
                HEX_WITH_HASH_REGEX.matches(fb) -> fb
                HEX_BARE_REGEX.matches(fb) -> "#$fb"
                else -> "#7dd3fc"
            }
        }
    }
    return candidate.lowercase()
}

/**
 * Compact glass card for per-track song notes inside `FoliaUnifiedEffectsPanel`.
 * Keyed on `existingNote?.trackId` / `existingNote?.updatedAtMs` (and [trackTitle])
 * so switching tracks refreshes the input fields cleanly.
 */
@Composable
internal fun SongNoteEffectsCard(
    trackTitle: String?,
    existingNote: SongNoteRecord?,
    showNoteOnMonet: Boolean,
    onSaveNote: (String, List<String>) -> Unit,
    onDeleteNote: () -> Unit,
    onToggleShowOnMonet: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val inputColors = liquidGlassInputColors()
    val inputTextStyle = PicoTheme.typography.bodySmall.copy(color = GlassInkPrimary)

    var noteText by remember(existingNote?.trackId, existingNote?.updatedAtMs, trackTitle) {
        mutableStateOf(existingNote?.note.orEmpty())
    }
    var tagsText by remember(existingNote?.trackId, existingNote?.updatedAtMs, trackTitle) {
        mutableStateOf(existingNote?.tags?.joinToString("、").orEmpty())
    }

    PanelGroupCard(
        useModalTokens = false,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = "歌曲笔记",
                    style = PicoTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = GlassInkPrimary,
                )
                if (!trackTitle.isNullOrBlank()) {
                    Text(
                        text = trackTitle,
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                        color = GlassInkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            val recorded = existingNote != null
            Text(
                text = if (recorded) "已记录" else "未记录",
                style = PicoTheme.typography.bodyTiny.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = if (recorded) GlassSuccessInk else GlassInkSecondary,
            )
        }

        // Note body input
        TextField(
            value = noteText,
            onValueChange = { noteText = it },
            textStyle = inputTextStyle,
            colors = inputColors,
            singleLine = false,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp),
            placeholder = {
                Text(
                    text = "写下这首歌的感受或听歌随笔…",
                    style = PicoTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = GlassInkSecondary,
                )
            },
        )

        // Optional tags input
        TextField(
            value = tagsText,
            onValueChange = { tagsText = it },
            textStyle = inputTextStyle,
            colors = inputColors,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    text = "标签（如 深夜、雨天、回忆）",
                    style = PicoTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = GlassInkSecondary,
                )
            },
        )

        // Action pills row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PanelTonalPill(
                label = "粘贴",
                selected = false,
                onClick = {
                    val clip = readClipboardPlainText(context)
                    if (clip.isNotEmpty()) {
                        noteText = if (noteText.isBlank()) clip else "${noteText.trimEnd()} $clip"
                    }
                },
                useModalTokens = false,
                height = 29.dp,
            )
            PanelTonalPill(
                label = "保存",
                selected = true,
                onClick = {
                    val trimmedNote = noteText.trim()
                    val parsedTags = parseNoteTags(tagsText)
                    if (trimmedNote.isNotEmpty() || parsedTags.isNotEmpty()) {
                        onSaveNote(trimmedNote, parsedTags)
                    }
                },
                useModalTokens = false,
                height = 29.dp,
            )
            if (existingNote != null) {
                PanelTonalPill(
                    label = "清除",
                    selected = false,
                    onClick = {
                        noteText = ""
                        tagsText = ""
                        onDeleteNote()
                    },
                    useModalTokens = false,
                    height = 29.dp,
                )
            }
        }

        PanelInsetDivider()

        // Monet stage display switch
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "莫奈舞台展示笔记",
                style = PicoTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = GlassInkPrimary,
            )
            Switch(
                checked = showNoteOnMonet,
                onCheckedChange = onToggleShowOnMonet,
            )
        }
    }
}

/**
 * Compact inline quick editor for fine-tuning the active AI song theme variant's
 * name (<= 10 chars), literary description (15-30 chars), and accent hex color.
 */
@Composable
internal fun AiThemeQuickEditCard(
    variant: AiSongThemeVariant,
    isDark: Boolean,
    onSave: (name: String, description: String, accentHex: String) -> Unit,
    onCancel: () -> Unit,
) {
    val targetPalette = if (isDark) ObsidianDarkChromePalette else LightPearlChromePalette

    CompositionLocalProvider(LocalFoliaChromePalette provides targetPalette) {
        val chrome = LocalFoliaChromePalette.current
        val inputColors = TextFieldDefaults.textFieldColors(
            textColor = GlassInkPrimary,
            backgroundColor = chrome.modalSubtleFill,
            focusedColor = GlassCyanInk,
            placeholderColor = GlassInkSecondary,
            errorColor = GlassErrorInk,
        )
        val inputTextStyle = PicoTheme.typography.bodySmall.copy(color = GlassInkPrimary)

        var nameText by remember(variant.name, variant.description, variant.accentColor) {
            mutableStateOf(variant.name.take(10))
        }
        var descriptionText by remember(variant.name, variant.description, variant.accentColor) {
            mutableStateOf(variant.description)
        }
        var accentInput by remember(variant.name, variant.description, variant.accentColor) {
            mutableStateOf(normalizeAccentHex(variant.accentColor, variant.accentColor))
        }

        val resolvedAccentHex = normalizeAccentHex(accentInput, variant.accentColor)
        val previewAccentColor = parseWebHexColor(resolvedAccentHex, Color(0xFF7DD3FC))

        PanelGroupCard(
            useModalTokens = true,
            cornerRadius = 16.dp,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isDark) "微调当前主题 · 深色" else "微调当前主题 · 浅色",
                    style = PicoTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = GlassInkPrimary,
                )
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(previewAccentColor, CircleShape)
                        .border(0.8.dp, chrome.modalCardBorder, CircleShape),
                )
            }

            // Theme name (<= 10 chars)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "主题名称",
                        style = PicoTheme.typography.bodyTiny.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = GlassInkSecondary,
                    )
                    Text(
                        text = "${nameText.length}/10",
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp)
                            .merge(FoliaTabularNumeralStyle),
                        color = GlassInkSecondary,
                    )
                }
                TextField(
                    value = nameText,
                    onValueChange = { nameText = it.take(10) },
                    textStyle = inputTextStyle,
                    colors = inputColors,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            text = "不超过 10 个字",
                            style = PicoTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = GlassInkSecondary,
                        )
                    },
                )
            }

            // Literary quote / description (15-30 chars)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "意境短句",
                        style = PicoTheme.typography.bodyTiny.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = GlassInkSecondary,
                    )
                    Text(
                        text = "${descriptionText.length} 字 · 建议 15–30 字",
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp)
                            .merge(FoliaTabularNumeralStyle),
                        color = GlassInkSecondary,
                    )
                }
                TextField(
                    value = descriptionText,
                    onValueChange = { descriptionText = it },
                    textStyle = inputTextStyle,
                    colors = inputColors,
                    singleLine = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp),
                    placeholder = {
                        Text(
                            text = "15–30 字文艺氛围短句…",
                            style = PicoTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = GlassInkSecondary,
                        )
                    },
                )
            }

            // Accent hex + 6 curated swatch dots
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "强调色 (Hex)",
                    style = PicoTheme.typography.bodyTiny.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = GlassInkSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextField(
                        value = accentInput,
                        onValueChange = { accentInput = it },
                        textStyle = inputTextStyle,
                        colors = inputColors,
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text(
                                text = "#rrggbb",
                                style = PicoTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = GlassInkSecondary,
                            )
                        },
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AI_THEME_ACCENT_SWATCHES.forEach { hex ->
                            val swatchColor = parseWebHexColor(hex, previewAccentColor)
                            val isSelected = resolvedAccentHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor, CircleShape)
                                    .border(
                                        width = if (isSelected) 2.dp else 0.75.dp,
                                        color = if (isSelected) GlassInkPrimary else chrome.modalCardBorder,
                                        shape = CircleShape,
                                    )
                                    .spatialHoverEffect()
                                    .clickable { accentInput = hex },
                            )
                        }
                    }
                }
            }

            PanelInsetDivider()

            // Cancel + Save action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PanelTonalPill(
                    label = "取消",
                    selected = false,
                    onClick = onCancel,
                    useModalTokens = true,
                    height = 30.dp,
                    modifier = Modifier.weight(1f),
                )
                PanelTonalPill(
                    label = "应用微调",
                    selected = true,
                    onClick = {
                        val safeName = nameText.trim().take(10).ifEmpty { variant.name.take(10) }
                        val safeDesc = descriptionText.trim()
                        val safeHex = normalizeAccentHex(accentInput, variant.accentColor)
                        onSave(safeName, safeDesc, safeHex)
                    },
                    useModalTokens = true,
                    height = 30.dp,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
