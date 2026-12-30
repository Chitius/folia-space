package com.example.foliaspatial.p7f3a9c12.ui.spatial

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foliaspatial.p7f3a9c12.model.AiSongThemeVariant
import com.example.foliaspatial.p7f3a9c12.model.AudioEqPreset
import com.example.foliaspatial.p7f3a9c12.model.AudioEqState
import com.example.foliaspatial.p7f3a9c12.model.EQ_BAND_LABELS
import com.example.foliaspatial.p7f3a9c12.model.SongNoteRecord
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Slider
import com.pico.spatial.ui.design.Switch
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.TextField
import com.pico.spatial.ui.design.TextFieldDefaults
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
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

private fun formatEqDbLabel(gainDb: Int): String =
    if (gainDb > 0) "+${gainDb}dB" else "${gainDb}dB"

private fun formatStrengthPercent(value: Int): String =
    "${(value.coerceIn(0, 1000) / 10f).roundToInt()}%"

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
 * SpatialUI-only 5-band equalizer + bass boost + loudness control block.
 * Respects [useModalTokens] so cards inside [HomeSettingsSpatialModal] remain 100% opaque
 * with zero `backgroundMaterial` flicker.
 */
@Composable
internal fun AudioEqualizerControlBlock(
    eqState: AudioEqState,
    useModalTokens: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (AudioEqPreset) -> Unit,
    onBandGainChange: (Int, Int) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onLoudnessChange: (Int) -> Unit,
) {
    val sliderColors = foliaSliderColors()
    val presetRows = remember { AudioEqPreset.entries.chunked(4) }

    PanelGroupCard(
        useModalTokens = useModalTokens,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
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
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "均衡器与音效",
                    style = PicoTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = GlassInkPrimary,
                )
                Text(
                    text = if (eqState.enabled) "当前预设：${eqState.preset.displayName}" else "未启用 · 保持原声直出",
                    style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp),
                    color = GlassInkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Switch(
                checked = eqState.enabled,
                onCheckedChange = onToggleEnabled,
            )
        }

        // 2-row preset chip grid
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            presetRows.forEach { rowPresets ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    rowPresets.forEach { preset ->
                        PanelTonalPill(
                            label = preset.displayName,
                            selected = eqState.preset == preset,
                            onClick = { onSelectPreset(preset) },
                            useModalTokens = useModalTokens,
                            height = 29.dp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(4 - rowPresets.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        if (eqState.enabled) {
            PanelInsetDivider()

            // 5 compact band sliders
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                EQ_BAND_LABELS.forEachIndexed { index, bandLabel ->
                    val gainDb = eqState.bandGainsDb.getOrElse(index) { 0 }.coerceIn(-12, 12)
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = bandLabel,
                                style = PicoTheme.typography.bodyTiny.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = GlassInkSecondary,
                            )
                            Text(
                                text = formatEqDbLabel(gainDb),
                                style = PicoTheme.typography.bodyTiny.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = if (gainDb != 0) GlassCyanInk else GlassInkSecondary,
                            )
                        }
                        Slider(
                            value = gainDb.toFloat(),
                            onValueChange = { raw ->
                                onBandGainChange(index, raw.roundToInt().coerceIn(-12, 12))
                            },
                            valueRange = -12f..12f,
                            colors = sliderColors,
                        )
                    }
                }
            }

            PanelInsetDivider()

            // Bass boost & Loudness balance sliders
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val bassStrength = eqState.bassBoostStrength.coerceIn(0, 1000)
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "低音增强",
                            style = PicoTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = GlassInkPrimary,
                        )
                        Text(
                            text = formatStrengthPercent(bassStrength),
                            style = PicoTheme.typography.bodyTiny.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = if (bassStrength > 0) GlassCyanInk else GlassInkSecondary,
                        )
                    }
                    Slider(
                        value = bassStrength.toFloat(),
                        onValueChange = { raw ->
                            onBassBoostChange(raw.roundToInt().coerceIn(0, 1000))
                        },
                        valueRange = 0f..1000f,
                        colors = sliderColors,
                    )
                }

                val loudnessMb = eqState.loudnessGainMb.coerceIn(0, 1000)
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "响度平衡",
                            style = PicoTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = GlassInkPrimary,
                        )
                        Text(
                            text = formatStrengthPercent(loudnessMb),
                            style = PicoTheme.typography.bodyTiny.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = if (loudnessMb > 0) GlassCyanInk else GlassInkSecondary,
                        )
                    }
                    Slider(
                        value = loudnessMb.toFloat(),
                        onValueChange = { raw ->
                            onLoudnessChange(raw.roundToInt().coerceIn(0, 1000))
                        },
                        valueRange = 0f..1000f,
                        colors = sliderColors,
                    )
                }
            }
        }
    }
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
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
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
                        style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.sp),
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
