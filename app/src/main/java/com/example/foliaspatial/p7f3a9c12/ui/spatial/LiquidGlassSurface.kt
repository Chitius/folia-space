package com.example.foliaspatial.p7f3a9c12.ui.spatial

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.delay
import com.example.foliaspatial.p7f3a9c12.R
import com.example.foliaspatial.p7f3a9c12.model.ChromeThemeMode
import com.example.foliaspatial.p7f3a9c12.ui.components.VolumeSpeakerGlyph
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.SliderColors
import com.pico.spatial.ui.design.SliderDefaults
import com.pico.spatial.ui.design.Switch
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.TextFieldColors
import com.pico.spatial.ui.design.TextFieldDefaults
import com.pico.spatial.ui.foundation.hover.SpatialHoverEffectGroup
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.foundation.hover.spatialHoverEffectGroup
import com.pico.spatial.ui.foundation.hover.spring as hoverSpring
import com.pico.spatial.ui.foundation.hover.tween as hoverTween
import com.pico.spatial.ui.foundation.layout.zOffset
import com.pico.spatial.ui.foundation.material.backgroundMaterial
import com.pico.spatial.ui.platform.Material
import com.pico.spatial.ui.platform.MaterialHighlight
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Dual-Theme Liquid Glass Bubble palette (`浅色` + `深色`) & surface helpers.
 * Strictly SpatialUI-only (zero Material imports).
 *
 * Includes both translucent spatial glass tokens (paired with `backgroundMaterial` on light theme)
 * and 100% opaque solid modal tokens (`modal*`, zero `backgroundMaterial` to prevent PXR-HWUI Z-fighting).
 */
@Immutable
internal data class FoliaChromePalette(
    val isDark: Boolean,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val lyricLiveInk: Color,
    val likeInk: Color,
    val divider: Color,
    val chipFill: Color,
    val chipActiveFill: Color,
    val chipBorder: Color,
    val cardFill: Color,
    val cardBorder: Color,
    val playButtonFill: Color,
    val playButtonIcon: Color,
    val inputBg: Color,
    val cyanInk: Color,
    val cyanDot: Color,
    val cyanFill: Color,
    val cyanBorder: Color,
    val amberInk: Color,
    val amberDot: Color,
    val amberFill: Color,
    val amberBorder: Color,
    val successInk: Color,
    val errorInk: Color,
    val navInk: Color,
    val navChipFill: Color,
    val navBubbleFillBrush: Brush,
    val navBorderBrush: Brush,
    val bubbleFillBrush: Brush,
    val popoverFillBrush: Brush,
    val specularBorderBrush: Brush,
    val fresnelRimColor: Color,
    val navFresnelRimColor: Color,
    val modalCardBrush: Brush,
    val modalCardBorder: Color,
    val modalCardBorderBrush: Brush,
    val modalSectionFill: Color,
    val modalSubtleFill: Color,
    val modalSectionBorder: Color,
    val modalChipFill: Color,
    val modalChipActiveFill: Color,
    val modalAmberFill: Color,
    val modalAmberBorder: Color,
    val modalCyanFill: Color,
    val modalCyanBorder: Color,
    val modalRoseFill: Color,
)

internal val LightPearlChromePalette = FoliaChromePalette(
    isDark = false,
    inkPrimary = Color(0xFF162840),
    inkSecondary = Color(0xFF52657D),
    lyricLiveInk = Color(0xC7162840),
    likeInk = Color(0xFFE11D48),
    divider = Color(0x307C93B0),
    chipFill = Color(0xD6DCE5F1),
    chipActiveFill = Color(0xF7FFFFFF),
    chipBorder = Color(0x949AAEC7),
    cardFill = Color(0xCCFFFFFF),
    cardBorder = Color(0x2E7E95B3),
    playButtonFill = Color(0xFFD3DFEE),
    playButtonIcon = Color(0xFF162840),
    inputBg = Color(0xE6E2EAF4),
    cyanInk = Color(0xFF1748A6),
    cyanDot = Color(0xFF285FC2),
    cyanFill = Color(0xFFC5D8F6),
    cyanBorder = Color(0xFF7FA3E0),
    amberInk = Color(0xFF825008),
    amberDot = Color(0xFFC97A10),
    amberFill = Color(0x36D98612),
    amberBorder = Color(0x88C88728),
    successInk = Color(0xFF0F6B4E),
    errorInk = Color(0xFFB33745),
    navInk = Color(0xFF1A4694),
    navChipFill = Color(0xFFD1E1F7),
    navBubbleFillBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xF4E6EFFB),
            Color(0xEED9E7F8),
            Color(0xF2DFECFA),
        ),
    ),
    navBorderBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xF5FFFFFF),
            Color(0xAA8EB0E2),
            Color(0xCC9BB8E4),
        ),
    ),
    bubbleFillBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.00f to Color(0xF5F6F9FD),
            0.45f to Color(0xEEECF1F8),
            1.00f to Color(0xF2E3ECF6),
        ),
    ),
    popoverFillBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.00f to Color(0xFAF8FAFE),
            0.55f to Color(0xF6EEF3F9),
            1.00f to Color(0xF8E6EEF7),
        ),
    ),
    specularBorderBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xF5FFFFFF),
            Color(0x949AAEC7),
            Color(0xC8B8C8DC),
        ),
    ),
    fresnelRimColor = Color(0x24285FC2),
    navFresnelRimColor = Color(0x2E285FC2),
    modalCardBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFF5F8FC),
            Color(0xFFEAF0F7),
            Color(0xFFEEF3F9),
        ),
    ),
    modalCardBorder = Color(0x668DA3C0),
    modalCardBorderBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.00f to Color(0x88FFFFFF),
            0.35f to Color(0x668DA3C0),
            1.00f to Color(0x528DA3C0),
        ),
    ),
    modalSectionFill = Color(0xFFFFFFFF),
    modalSubtleFill = Color(0xFFE2E9F3),
    modalSectionBorder = Color(0x28768EAC),
    modalChipFill = Color(0xFFE7EEF7),
    modalChipActiveFill = Color(0xFFFFFFFF),
    modalAmberFill = Color(0xFFF7EBD6),
    modalAmberBorder = Color(0x66C79242),
    modalCyanFill = Color(0xFFDCE9FC),
    modalCyanBorder = Color(0x805486D6),
    modalRoseFill = Color(0xFFFDE6E8),
)

internal val ObsidianDarkChromePalette = FoliaChromePalette(
    isDark = true,
    inkPrimary = Color(0xFFF0F2F6),
    inkSecondary = Color(0xFF939AA6),
    lyricLiveInk = Color(0xFFCED6E2),
    likeInk = Color(0xFFFB7185),
    divider = Color(0x14FFFFFF),
    chipFill = Color(0xCC191B21),
    chipActiveFill = Color(0xEB262932),
    chipBorder = Color(0x13FFFFFF),
    cardFill = Color(0xCC181A20),
    cardBorder = Color(0x0DFFFFFF),
    playButtonFill = Color(0xFF23262E),
    playButtonIcon = Color(0xFFECEFF4),
    inputBg = Color(0xDC0E0F13),
    cyanInk = Color(0xFF9ECFFF),
    cyanDot = Color(0xFF5CAEFF),
    cyanFill = Color(0xD61B2738),
    cyanBorder = Color(0x2E6CA8F2),
    amberInk = Color(0xFFFDE68A),
    amberDot = Color(0xFFEAB308),
    amberFill = Color(0x28EAB308),
    amberBorder = Color(0x3BEAB308),
    successInk = Color(0xFF4ADE80),
    errorInk = Color(0xFFF87171),
    navInk = Color(0xFFE0E6F0),
    navChipFill = Color(0xD91B2330),
    navBubbleFillBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.00f to Color(0xF01C1E25),
            0.48f to Color(0xEC16181E),
            1.00f to Color(0xF0181A21),
        ),
    ),
    navBorderBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.00f to Color(0x1DFFFFFF),
            0.38f to Color(0x0DFFFFFF),
            1.00f to Color(0x06FFFFFF),
        ),
    ),
    bubbleFillBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.00f to Color(0xEE17181D),
            0.46f to Color(0xEA111216),
            1.00f to Color(0xEE131419),
        ),
    ),
    popoverFillBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.00f to Color(0xF718191F),
            0.52f to Color(0xF5111217),
            1.00f to Color(0xF714151B),
        ),
    ),
    specularBorderBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.00f to Color(0x18FFFFFF),
            0.35f to Color(0x0BFFFFFF),
            1.00f to Color(0x05FFFFFF),
        ),
    ),
    fresnelRimColor = Color(0x07FFFFFF),
    navFresnelRimColor = Color(0x0AFFFFFF),
    modalCardBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF15161B),
            Color(0xFF101116),
            Color(0xFF13141A),
        ),
    ),
    modalCardBorder = Color(0x15FFFFFF),
    modalCardBorderBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.00f to Color(0x1BFFFFFF),
            0.32f to Color(0x0BFFFFFF),
            1.00f to Color(0x05FFFFFF),
        ),
    ),
    modalSectionFill = Color(0xFF1A1C22),
    modalSubtleFill = Color(0xFF13151B),
    modalSectionBorder = Color(0x0CFFFFFF),
    modalChipFill = Color(0xFF21242D),
    modalChipActiveFill = Color(0xFF2C313E),
    modalAmberFill = Color(0xFF282115),
    modalAmberBorder = Color(0x36C48A2A),
    modalCyanFill = Color(0xFF192638),
    modalCyanBorder = Color(0x38548ED0),
    modalRoseFill = Color(0xFF2A181F),
)

internal val LocalFoliaChromePalette = staticCompositionLocalOf { LightPearlChromePalette }

@Composable
internal fun currentFoliaLogoResId(): Int = if (LocalFoliaChromePalette.current.isDark) {
    R.drawable.ic_folia_logo_dark_dual
} else {
    R.mipmap.ic_spatial_launcher
}

@Composable
internal fun ProvideFoliaChromeTheme(
    mode: ChromeThemeMode,
    isStageOrCompanion: Boolean,
    content: @Composable () -> Unit,
) {
    val palette = if (mode.resolveIsDark(isStageOrCompanion)) {
        ObsidianDarkChromePalette
    } else {
        LightPearlChromePalette
    }
    CompositionLocalProvider(LocalFoliaChromePalette provides palette, content = content)
}

internal val GlassInkPrimary: Color
    @Composable get() = LocalFoliaChromePalette.current.inkPrimary

internal val GlassInkSecondary: Color
    @Composable get() = LocalFoliaChromePalette.current.inkSecondary

internal val GlassLyricLiveInk: Color
    @Composable get() = LocalFoliaChromePalette.current.lyricLiveInk

internal val GlassLikeInk: Color
    @Composable get() = LocalFoliaChromePalette.current.likeInk

internal val GlassDivider: Color
    @Composable get() = LocalFoliaChromePalette.current.divider

internal val GlassChipFill: Color
    @Composable get() = LocalFoliaChromePalette.current.chipFill

internal val GlassChipActiveFill: Color
    @Composable get() = LocalFoliaChromePalette.current.chipActiveFill

internal val GlassChipBorder: Color
    @Composable get() = LocalFoliaChromePalette.current.chipBorder

internal val GlassCardFill: Color
    @Composable get() = LocalFoliaChromePalette.current.cardFill

internal val GlassCardBorder: Color
    @Composable get() = LocalFoliaChromePalette.current.cardBorder

internal val GlassPlayButtonFill: Color
    @Composable get() = LocalFoliaChromePalette.current.playButtonFill

internal val GlassPlayButtonIcon: Color
    @Composable get() = LocalFoliaChromePalette.current.playButtonIcon

internal val GlassInputBg: Color
    @Composable get() = LocalFoliaChromePalette.current.inputBg

internal val GlassCyanInk: Color
    @Composable get() = LocalFoliaChromePalette.current.cyanInk

internal val GlassCyanDot: Color
    @Composable get() = LocalFoliaChromePalette.current.cyanDot

internal val GlassCyanFill: Color
    @Composable get() = LocalFoliaChromePalette.current.cyanFill

internal val GlassCyanBorder: Color
    @Composable get() = LocalFoliaChromePalette.current.cyanBorder

internal val GlassAmberInk: Color
    @Composable get() = LocalFoliaChromePalette.current.amberInk

internal val GlassAmberDot: Color
    @Composable get() = LocalFoliaChromePalette.current.amberDot

internal val GlassAmberFill: Color
    @Composable get() = LocalFoliaChromePalette.current.amberFill

internal val GlassAmberBorder: Color
    @Composable get() = LocalFoliaChromePalette.current.amberBorder

internal val GlassSuccessInk: Color
    @Composable get() = LocalFoliaChromePalette.current.successInk

internal val GlassErrorInk: Color
    @Composable get() = LocalFoliaChromePalette.current.errorInk

// Distinct view-switching navigation bubble tokens (cool periwinkle in light mode, satin titanium-graphite in dark mode)
// (`主界面`, `悬浮歌词`, `← 返回书库`, `← 返回曲库` / `← 曲库`).
internal val GlassNavInk: Color
    @Composable get() = LocalFoliaChromePalette.current.navInk

internal val GlassNavChipFill: Color
    @Composable get() = LocalFoliaChromePalette.current.navChipFill

/**
 * Layered Liquid Glass bubble surface:
 * - In Light Pearl (`!palette.isDark && useHardwareMaterial`), pairs PICO OS 6 hardware spatial glass
 *   (`backgroundMaterial`) with an edge-opaque -> interior-translucent pearlescent wash.
 * - In Obsidian Dark (`palette.isDark`) or drawers hosting child `.zOffset` `Switch`/`Slider` nodes
 *   (`useHardwareMaterial = false`), omits PICO's light-frosted `backgroundMaterial` so child
 *   `SpaceRenderNode`s never inherit a white frosted backing plate and dark glass stays deep obsidian.
 */
@Composable
internal fun Modifier.liquidGlassBubble(
    shape: Shape = CircleShape,
    cornerRadiusDp: Dp = 999.dp,
    denser: Boolean = false,
    useHardwareMaterial: Boolean = true,
): Modifier {
    val palette = LocalFoliaChromePalette.current
    val fillBrush = if (denser) palette.popoverFillBrush else palette.bubbleFillBrush
    val rimColor = palette.fresnelRimColor
    val borderBrush = palette.specularBorderBrush
    val base = this.clip(shape)
    val withMaterial = if (!palette.isDark && useHardwareMaterial) {
        base.backgroundMaterial(
            enable = true,
            style = if (denser) Material.Regular else Material.Thin,
            highlight = MaterialHighlight.Visible,
        )
    } else {
        base
    }
    return withMaterial
        .background(fillBrush, shape)
        .drawBehind {
            // Unified 3-layer optical finish: restrained neutral top catch-light in dark obsidian,
            // pearlescent skylight + glacial pool in light pearl.
            val skylightColor = if (palette.isDark) Color(0x07FFFFFF) else Color(0x52FFFFFF)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(skylightColor, Color.Transparent),
                    center = Offset(size.width * 0.18f, size.height * 0.12f),
                    radius = (size.maxDimension * 0.72f).coerceAtLeast(1f),
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(rimColor, Color.Transparent),
                    center = Offset(size.width * 0.82f, size.height * 0.92f),
                    radius = (size.maxDimension * 0.64f).coerceAtLeast(1f),
                ),
            )
        }
        .border(if (palette.isDark) 0.55.dp else 0.85.dp, borderBrush, shape)
}

@Composable
internal fun Modifier.liquidGlassNavBubble(
    shape: Shape = CircleShape,
    cornerRadiusDp: Dp = 999.dp,
): Modifier {
    val palette = LocalFoliaChromePalette.current
    val rimColor = palette.navFresnelRimColor
    val base = this.clip(shape)
    val withMaterial = if (!palette.isDark) {
        base.backgroundMaterial(
            enable = true,
            style = Material.Thin,
            highlight = MaterialHighlight.Visible,
        )
    } else {
        base
    }
    return withMaterial
        .background(palette.navBubbleFillBrush, shape)
        .drawBehind {
            val skylightColor = if (palette.isDark) Color(0x09FFFFFF) else Color(0x58FFFFFF)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(skylightColor, Color.Transparent),
                    center = Offset(size.width * 0.18f, size.height * 0.12f),
                    radius = (size.maxDimension * 0.72f).coerceAtLeast(1f),
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(rimColor, Color.Transparent),
                    center = Offset(size.width * 0.82f, size.height * 0.92f),
                    radius = (size.maxDimension * 0.64f).coerceAtLeast(1f),
                ),
            )
        }
        .border(if (palette.isDark) 0.55.dp else 0.85.dp, palette.navBorderBrush, shape)
}

@Composable
internal fun liquidGlassInputColors(): TextFieldColors =
    TextFieldDefaults.textFieldColors(
        textColor = GlassInkPrimary,
        backgroundColor = GlassInputBg,
        focusedColor = GlassCyanInk,
        placeholderColor = GlassInkSecondary,
        errorColor = GlassErrorInk,
    )

@Composable
internal fun modalLiquidGlassInputColors(): TextFieldColors {
    val chrome = LocalFoliaChromePalette.current
    return TextFieldDefaults.textFieldColors(
        textColor = GlassInkPrimary,
        backgroundColor = chrome.modalSubtleFill,
        focusedColor = GlassCyanInk,
        placeholderColor = GlassInkSecondary,
        errorColor = GlassErrorInk,
    )
}

internal fun formatMediaDurationMs(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%02d:%02d".format(Locale.US, min, sec)
}

/**
 * High-contrast theme-adaptive [SliderColors] so tracks and thumbs stay crisp and legible
 * on both pure-white Porcelain Light cards and Smoked-Obsidian Dark cards.
 */
@Composable
internal fun foliaSliderColors(): SliderColors {
    val chrome = LocalFoliaChromePalette.current
    return if (chrome.isDark) {
        SliderDefaults.sliderColors(
            trackColor = Color(0xFF2B3344),
            progressColor = Color(0xFF3477F6),
            progressHighColor = Color(0xFF4F8BFF),
            thumbColor = Color(0xFFF3F7FC),
            thumbHighColor = Color(0xFFFFFFFF),
        )
    } else {
        SliderDefaults.sliderColors(
            trackColor = Color(0xFFC8D5E8),
            progressColor = Color(0xFF3477F6),
            progressHighColor = Color(0xFF2564DF),
            thumbColor = Color(0xFFF5F8FC),
            thumbHighColor = Color(0xFFFFFFFF),
        )
    }
}

internal fun readClipboardPlainText(context: Context): String {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return ""
    val clip = cm.primaryClip ?: return ""
    if (clip.itemCount <= 0) return ""
    return clip.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
}

internal fun writeClipboardPlainText(context: Context, label: String, text: String): Boolean {
    return runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return@runCatching false
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        true
    }.getOrDefault(false)
}

/**
 * Borderless compositor-native hover-only fill box for floating bar controls:
 * - When `active == false`: completely transparent at rest (zero bubble fill, zero border, zero rim glow),
 *   matching `MinimalTopBarTab`'s `Color.Transparent` + `.spatialHoverEffect()` pattern so PICO OS 6
 *   renders the soft hover pill ONLY when gazed or mouse-hovered.
 * - When `active == true`: preserves `activeFill` (and optional `activeBorder`) so toggle/selected state is clear.
 */
@Composable
internal fun SpatialHoverBackingBox(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    active: Boolean = false,
    activeFill: Color = Color.Transparent,
    activeBorder: Color = Color.Transparent,
    enabled: Boolean = true,
    hoverGroup: SpatialHoverEffectGroup? = null,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (active) activeFill else Color.Transparent, shape)
            .then(
                if (active && activeBorder != Color.Transparent) {
                    Modifier.border(0.85.dp, activeBorder, shape)
                } else {
                    Modifier
                },
            )
            .then(if (hoverGroup != null) Modifier.spatialHoverEffectGroup(hoverGroup) else Modifier)
            .spatialHoverEffect(enabled = enabled)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = contentAlignment,
    ) {
        content()
    }
}

/**
 * Borderless compositor-native hover-only fill pill row matching `SpatialHoverBackingBox` & `MinimalTopBarTab`.
 */
@Composable
internal fun SpatialHoverBackingRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    active: Boolean = false,
    activeFill: Color = Color.Transparent,
    activeBorder: Color = Color.Transparent,
    enabled: Boolean = true,
    hoverGroup: SpatialHoverEffectGroup? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 10.dp),
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(5.dp),
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (active) activeFill else Color.Transparent, shape)
            .then(
                if (active && activeBorder != Color.Transparent) {
                    Modifier.border(0.85.dp, activeBorder, shape)
                } else {
                    Modifier
                },
            )
            .then(if (hoverGroup != null) Modifier.spatialHoverEffectGroup(hoverGroup) else Modifier)
            .spatialHoverEffect(enabled = enabled)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(contentPadding),
        horizontalArrangement = horizontalArrangement,
        verticalAlignment = verticalAlignment,
        content = content,
    )
}

/**
 * Compositor-native dwell tooltip pill rendered outside the clipped capsule Row:
 * - Zero app-side polling or recomposition (runs natively inside PICO OS 6 PXR-HWUI).
 * - `Behavior.Responder` ensures hovering empty air above the bar NEVER triggers the tooltip.
 * - Omits `backgroundMaterial` so `alpha(0f)` at rest leaves zero blur ghosting.
 */
@Composable
internal fun SpatialDwellTooltipPill(
    label: String,
    group: SpatialHoverEffectGroup,
    anchorCenterXPx: Float,
    dwellMillis: Int = 550,
    placementBelow: Boolean = false,
    topOffsetDp: Dp = if (placementBelow) 52.dp else (-38).dp,
    zOffsetDp: Dp = 4.dp,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalFoliaChromePalette.current
    val density = LocalDensity.current
    val yOffsetPx = with(density) { topOffsetDp.roundToPx() }
    val idleY = if (placementBelow) (-5).dp else 5.dp
    val pillShape = RoundedCornerShape(12.dp)
    val fill = if (chrome.isDark) Color(0xF416181E) else Color(0xF7FFFFFF)
    val borderCol = if (chrome.isDark) Color(0x16FFFFFF) else Color(0x4D7E95B3)

    Layout(
        modifier = modifier,
        content = {
            Box(
                modifier = Modifier
                    .zOffset { zOffsetDp.toPx() }
                    .spatialHoverEffectGroup(group.behavior(SpatialHoverEffectGroup.Behavior.Responder))
                    .spatialHoverEffect { ctx ->
                        animation(
                            hoverTween(
                                durationMillis = if (ctx.isActive) 180 else 110,
                                delayMillis = if (ctx.isActive) dwellMillis else 0,
                            ),
                        ) {
                            alpha(if (ctx.isActive) 1.0f else 0.0f)
                            offset(x = 0.dp, y = if (ctx.isActive) 0.dp else idleY)
                            scale(if (ctx.isActive) 1.0f else 0.92f)
                        }
                    }
                    .clip(pillShape)
                    .background(fill, pillShape)
                    .border(0.65.dp, borderCol, pillShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = PicoTheme.typography.bodyTiny.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = GlassInkPrimary,
                    maxLines = 1,
                )
            }
        },
    ) { measurables, constraints ->
        val placeable = measurables.first().measure(constraints.copy(minWidth = 0, minHeight = 0))
        layout(0, 0) {
            placeable.place(
                x = (anchorCenterXPx - placeable.width * 0.5f).roundToInt(),
                y = yOffsetPx,
            )
        }
    }
}

/**
 * Interactive floating vertical volume popover anchored above the speaker button:
 * - Single-pass `Layout(0, 0)` places the pill centered directly above `anchorCenterXPx`.
 * - Works seamlessly for both PICO OS 6 eye-gaze (`SpatialHoverEffectGroup` Responder + 950ms grace delay)
 *   and mouse/controller-ray pointer hover (`PointerEventType.Enter` / `Exit` bridge delay).
 * - Omits `backgroundMaterial` so `alpha(0f)` leaves zero blur ghost when hidden.
 */
@Composable
internal fun SpatialHoverVolumePopover(
    volume: Float,
    isMuted: Boolean,
    group: SpatialHoverEffectGroup,
    anchorCenterXPx: Float,
    speakerPointerHovered: Boolean,
    onVolumeChange: (Float) -> Unit,
    topOffsetDp: Dp = (-148).dp,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalFoliaChromePalette.current
    val density = LocalDensity.current
    val yOffsetPx = with(density) { topOffsetDp.roundToPx() }
    val pillShape = RoundedCornerShape(23.dp)
    val fill = if (chrome.isDark) Color(0xF615171D) else Color(0xF8FFFFFF)
    val borderCol = if (chrome.isDark) Color(0x16FFFFFF) else Color(0x4D7E95B3)
    val trackColor = if (chrome.isDark) Color(0x26FFFFFF) else Color(0x3D526580)
    val activeAccent = if (chrome.isDark) Color(0xC8FFFFFF) else Color(0xFF3477F6)
    val thumbFill = Color(0xFFFFFFFF)
    val thumbStroke = if (chrome.isDark) Color(0x330A0C12) else activeAccent
    val thumbStrokeWidthDp = if (chrome.isDark) 1.0.dp else 1.8.dp

    var pillPointerHovered by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var interactionHoldEpoch by remember { mutableIntStateOf(0) }
    var holdOpen by remember { mutableStateOf(false) }
    var pointerBridgeOpen by remember { mutableStateOf(false) }

    LaunchedEffect(interactionHoldEpoch) {
        if (interactionHoldEpoch > 0) {
            holdOpen = true
            delay(1400L)
            holdOpen = false
        }
    }

    LaunchedEffect(speakerPointerHovered, pillPointerHovered, isDragging) {
        if (speakerPointerHovered || pillPointerHovered || isDragging) {
            pointerBridgeOpen = true
        } else {
            delay(320L)
            pointerBridgeOpen = false
        }
    }

    val pinnedVisible = isDragging || holdOpen || pointerBridgeOpen
    val shownVol = if (isMuted) 0f else volume.coerceIn(0f, 1f)
    val volLabel = if (isMuted || shownVol < 0.005f) "静音" else "${(shownVol * 100f).roundToInt()}%"

    Layout(
        modifier = modifier,
        content = {
            Box(
                modifier = Modifier
                    .width(46.dp)
                    .height(140.dp)
                    .zOffset { 6.dp.toPx() }
                    .spatialHoverEffectGroup(group.behavior(SpatialHoverEffectGroup.Behavior.Responder))
                    .spatialHoverEffect { ctx ->
                        val show = pinnedVisible || ctx.isActive
                        animation(
                            hoverTween(
                                durationMillis = if (show) 160 else 200,
                                delayMillis = when {
                                    pinnedVisible -> 0
                                    ctx.isActive -> 120
                                    else -> 950
                                },
                            ),
                        ) {
                            alpha(if (show) 1.0f else 0.0f)
                            offset(x = 0.dp, y = if (show) 0.dp else 6.dp)
                            scale(if (show) 1.0f else 0.92f)
                        }
                    }
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val ev = awaitPointerEvent(PointerEventPass.Initial)
                                when (ev.type) {
                                    PointerEventType.Enter -> pillPointerHovered = true
                                    PointerEventType.Exit -> pillPointerHovered = false
                                }
                            }
                        }
                    }
                    .clip(pillShape)
                    .background(fill, pillShape)
                    .border(0.7.dp, borderCol, pillShape)
                    .padding(vertical = 11.dp, horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Text(
                        text = volLabel,
                        style = PicoTheme.typography.bodyTiny.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        ).merge(FoliaTabularNumeralStyle),
                        color = if (isMuted) Color(0xFFDC2626) else GlassInkPrimary,
                        maxLines = 1,
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .width(28.dp)
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    val next = (1f - offset.y / h).coerceIn(0f, 1f)
                                    onVolumeChange(next)
                                    interactionHoldEpoch++
                                }
                            }
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = { start ->
                                        isDragging = true
                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                        val next = (1f - start.y / h).coerceIn(0f, 1f)
                                        onVolumeChange(next)
                                        interactionHoldEpoch++
                                    },
                                    onVerticalDrag = { change, _ ->
                                        change.consume()
                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                        val next = (1f - change.position.y / h).coerceIn(0f, 1f)
                                        onVolumeChange(next)
                                        interactionHoldEpoch++
                                    },
                                    onDragEnd = {
                                        isDragging = false
                                        interactionHoldEpoch++
                                    },
                                    onDragCancel = {
                                        isDragging = false
                                        interactionHoldEpoch++
                                    },
                                )
                            },
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val trackW = 5.dp.toPx()
                            val thumbR = 6.5.dp.toPx()
                            val centerX = size.width * 0.5f
                            val topY = thumbR
                            val botY = (size.height - thumbR).coerceAtLeast(topY + 1f)
                            val trackH = botY - topY

                            // Inactive vertical track
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset(centerX - trackW * 0.5f, topY),
                                size = Size(trackW, trackH),
                                cornerRadius = CornerRadius(trackW * 0.5f, trackW * 0.5f),
                            )

                            // Bottom-up active volume fill
                            val thumbY = botY - trackH * shownVol
                            val fillH = (botY - thumbY).coerceAtLeast(0f)
                            if (fillH > 0.5f) {
                                drawRoundRect(
                                    color = activeAccent,
                                    topLeft = Offset(centerX - trackW * 0.5f, thumbY),
                                    size = Size(trackW, fillH),
                                    cornerRadius = CornerRadius(trackW * 0.5f, trackW * 0.5f),
                                )
                            }

                            // Crisp high-contrast circular thumb
                            drawCircle(
                                color = thumbFill,
                                radius = thumbR,
                                center = Offset(centerX, thumbY),
                            )
                            drawCircle(
                                color = thumbStroke,
                                radius = thumbR,
                                center = Offset(centerX, thumbY),
                                style = Stroke(width = thumbStrokeWidthDp.toPx()),
                            )
                        }
                    }
                }
            }
        },
    ) { measurables, constraints ->
        val placeable = measurables.first().measure(constraints.copy(minWidth = 0, minHeight = 0))
        layout(0, 0) {
            placeable.place(
                x = (anchorCenterXPx - placeable.width * 0.5f).roundToInt(),
                y = yOffsetPx,
            )
        }
    }
}

/**
 * State holder for anchoring a [SpatialDwellTooltipPill] from a trigger inside a `.clip(...)`
 * liquid-glass capsule to an unclipped sibling overlay host.
 */
internal class SpatialDwellAnchorState(
    val group: SpatialHoverEffectGroup,
) {
    var triggerCenterXPx by mutableFloatStateOf(Float.NaN)
        private set

    fun triggerBehavior(): SpatialHoverEffectGroup =
        group.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder)

    fun trackPositionModifier(): Modifier = Modifier.onGloballyPositioned { coords ->
        triggerCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
    }

    fun relativeCenterXPx(hostRootLeftPx: Float): Float = triggerCenterXPx - hostRootLeftPx

    val isMeasured: Boolean get() = !triggerCenterXPx.isNaN()
}

@Composable
internal fun rememberSpatialDwellAnchor(): SpatialDwellAnchorState =
    remember { SpatialDwellAnchorState(SpatialHoverEffectGroup.obtain()) }

/**
 * Self-contained unclipped anchor wrapper pairing any interactive trigger with a
 * compositor-native [SpatialDwellTooltipPill].
 *
 * The [content] lambda receives a pre-configured `triggerModifier` carrying
 * `spatialHoverEffectGroup(TriggerAndResponder)` and horizontal center tracking so callers
 * avoid repeating `SpatialHoverEffectGroup.obtain()` + `onGloballyPositioned` boilerplate.
 *
 * Note: Do not place inside a `.clip(...)` capsule Row if the tooltip extends outside that
 * clip; for clipped capsule controls, use [rememberSpatialDwellAnchor] with a sibling
 * [SpatialDwellTooltipPill] outside the clipped Row.
 */
@Composable
internal fun SpatialDwellTooltipAnchor(
    label: String,
    modifier: Modifier = Modifier,
    showTooltip: Boolean = true,
    dwellMillis: Int = 550,
    placementBelow: Boolean = false,
    topOffsetDp: Dp = if (placementBelow) 52.dp else (-38).dp,
    zOffsetDp: Dp = 4.dp,
    content: @Composable (triggerModifier: Modifier) -> Unit,
) {
    val anchor = rememberSpatialDwellAnchor()
    var hostRootLeftPx by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier.onGloballyPositioned { coords ->
            hostRootLeftPx = coords.positionInRoot().x
        },
    ) {
        val triggerMod = Modifier
            .spatialHoverEffectGroup(anchor.triggerBehavior())
            .then(anchor.trackPositionModifier())
        content(triggerMod)
        if (showTooltip && anchor.isMeasured) {
            SpatialDwellTooltipPill(
                label = label,
                group = anchor.group,
                anchorCenterXPx = anchor.relativeCenterXPx(hostRootLeftPx),
                dwellMillis = dwellMillis,
                placementBelow = placementBelow,
                topOffsetDp = topOffsetDp,
                zOffsetDp = zOffsetDp,
            )
        }
    }
}

/**
 * Shared state connecting a [SpatialVolumeSpeakerButton] inside a clipped capsule Row with
 * an unclipped sibling [SpatialHoverVolumePopover].
 */
internal class SpatialVolumePopoverAnchorState(
    val hoverGroup: SpatialHoverEffectGroup,
) {
    var buttonRootCenterXPx by mutableFloatStateOf(Float.NaN)
        internal set
    var speakerPointerHovered by mutableStateOf(false)
        internal set

    val isMeasured: Boolean get() = !buttonRootCenterXPx.isNaN()
    fun relativeCenterXPx(hostRootLeftPx: Float): Float = buttonRootCenterXPx - hostRootLeftPx
}

@Composable
internal fun rememberSpatialVolumePopoverAnchor(): SpatialVolumePopoverAnchorState =
    remember { SpatialVolumePopoverAnchorState(SpatialHoverEffectGroup.obtain()) }

@Composable
internal fun SpatialHoverVolumePopover(
    volume: Float,
    isMuted: Boolean,
    anchorState: SpatialVolumePopoverAnchorState,
    hostRootLeftPx: Float,
    onVolumeChange: (Float) -> Unit,
    topOffsetDp: Dp = (-148).dp,
    modifier: Modifier = Modifier,
) {
    if (!anchorState.isMeasured) return
    SpatialHoverVolumePopover(
        volume = volume,
        isMuted = isMuted,
        group = anchorState.hoverGroup,
        anchorCenterXPx = anchorState.relativeCenterXPx(hostRootLeftPx),
        speakerPointerHovered = anchorState.speakerPointerHovered,
        onVolumeChange = onVolumeChange,
        topOffsetDp = topOffsetDp,
        modifier = modifier,
    )
}

/**
 * Unified speaker mute button + hover-reveal vertical volume popover (preserves white fill &
 * white knob in Dark mode, crisp blue accent in Light mode).
 *
 * - Pass [popoverAnchor] when placed inside a `.clip(...)` capsule Row so the caller renders
 *   [SpatialHoverVolumePopover] as an unclipped sibling using the same anchor state.
 * - Omit [popoverAnchor] (`null`) for standalone unclipped placements where this button renders
 *   its own hover volume popover directly above itself.
 */
@Composable
internal fun SpatialVolumeSpeakerButton(
    volume: Float,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp,
    iconSize: Dp = 14.dp,
    showPopover: Boolean = true,
    topOffsetDp: Dp = (-148).dp,
    popoverAnchor: SpatialVolumePopoverAnchorState? = null,
) {
    val activeAnchor = popoverAnchor ?: rememberSpatialVolumePopoverAnchor()
    val triggerModifier = Modifier
        .size(size)
        .onGloballyPositioned { coords ->
            activeAnchor.buttonRootCenterXPx = coords.positionInRoot().x + coords.size.width * 0.5f
        }
        .pointerInput(activeAnchor) {
            awaitPointerEventScope {
                while (true) {
                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                    when (ev.type) {
                        PointerEventType.Enter -> activeAnchor.speakerPointerHovered = true
                        PointerEventType.Exit -> activeAnchor.speakerPointerHovered = false
                    }
                }
            }
        }

    if (popoverAnchor != null) {
        SpatialHoverBackingBox(
            onClick = onToggleMute,
            active = isMuted,
            activeFill = Color(0x28DC2626),
            hoverGroup = activeAnchor.hoverGroup.behavior(
                SpatialHoverEffectGroup.Behavior.TriggerAndResponder,
            ),
            modifier = modifier.then(triggerModifier),
        ) {
            VolumeSpeakerGlyph(
                muted = isMuted,
                level = volume,
                tint = if (isMuted) Color(0xFFDC2626) else GlassInkPrimary,
                size = iconSize,
            )
        }
    } else {
        var hostRootLeftPx by remember { mutableFloatStateOf(0f) }
        Box(
            modifier = modifier.onGloballyPositioned { coords ->
                hostRootLeftPx = coords.positionInRoot().x
            },
        ) {
            SpatialHoverBackingBox(
                onClick = onToggleMute,
                active = isMuted,
                activeFill = Color(0x28DC2626),
                hoverGroup = activeAnchor.hoverGroup.behavior(
                    SpatialHoverEffectGroup.Behavior.TriggerAndResponder,
                ),
                modifier = triggerModifier,
            ) {
                VolumeSpeakerGlyph(
                    muted = isMuted,
                    level = volume,
                    tint = if (isMuted) Color(0xFFDC2626) else GlassInkPrimary,
                    size = iconSize,
                )
            }
            if (showPopover) {
                SpatialHoverVolumePopover(
                    volume = volume,
                    isMuted = isMuted,
                    anchorState = activeAnchor,
                    hostRootLeftPx = hostRootLeftPx,
                    onVolumeChange = onVolumeChange,
                    topOffsetDp = topOffsetDp,
                )
            }
        }
    }
}

/**
 * Unified label + optional subtitle + SpatialUI [Switch] row shared across
 * Settings modal cards and Effects panel tuning sections.
 */
@Composable
internal fun GlassSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    emphasizedTitle: Boolean = false,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = if (emphasizedTitle) 8.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = if (emphasizedTitle) {
                    PicoTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                } else {
                    PicoTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                },
                color = GlassInkPrimary,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = if (emphasizedTitle) {
                        PicoTheme.typography.bodyTiny
                    } else {
                        PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp)
                    },
                    color = GlassInkSecondary,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

/**
 * Permanent low-contrast grey Play/Pause circle button using subtle compositor-native scale on hover
 * (instead of default `SpatialHoverStyle.Default`, which layers an extra white highlight sheet).
 */
@Composable
internal fun SpatialPlayPauseCircleButton(
    onClick: () -> Unit,
    size: Dp = 38.dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .size(size)
            .spatialHoverEffect { ctx ->
                animation(hoverSpring(dampingRatio = 0.82f, stiffness = 560f, delayMillis = 0)) {
                    scale(if (ctx.isActive) 1.08f else 1.0f)
                }
            }
            .clip(CircleShape)
            .background(GlassPlayButtonFill, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * Quiet editorial section eyebrow sitting above grouped tonal panel cards
 * (visionOS / Porcelain Settings hierarchy).
 */
@Composable
internal fun PanelSectionEyebrow(
    text: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = PicoTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp,
            ).merge(FoliaTabularNumeralStyle),
            color = GlassInkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                style = PicoTheme.typography.bodyTiny.copy(fontSize = 10.5.sp)
                    .merge(FoliaTabularNumeralStyle),
                color = GlassInkSecondary.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Whisper 0.5.dp inset hairline separating rows inside a single [PanelGroupCard],
 * replacing stacked box-in-box borders with clean tonal rhythm.
 */
@Composable
internal fun PanelInsetDivider(
    modifier: Modifier = Modifier,
    horizontalInset: Dp = 0.dp,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalInset)
            .height(0.6.dp)
            .background(GlassDivider.copy(alpha = 0.65f)),
    )
}

/**
 * Elevated tonal group card for Settings & Stage Drawers:
 * soft tonal surface contrast + whisper 0.6.dp border (zero heavy outline soup).
 */
@Composable
internal fun PanelGroupCard(
    modifier: Modifier = Modifier,
    useModalTokens: Boolean = false,
    cornerRadius: Dp = 16.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(10.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val chrome = LocalFoliaChromePalette.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val fill = if (useModalTokens) chrome.modalSectionFill else chrome.cardFill
    val borderColor = if (useModalTokens) chrome.modalSectionBorder else chrome.cardBorder
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(fill, shape)
            .border(if (chrome.isDark) 0.5.dp else 0.65.dp, borderColor, shape)
            .padding(contentPadding),
        verticalArrangement = verticalArrangement,
        content = content,
    )
}

/**
 * Recessed tonal segmented control (2..5 segments) with a clean elevated active pill
 * and zero heavy strokes around inactive segments.
 */
@Composable
internal fun PanelSegmentedControl(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    useModalTokens: Boolean = false,
    height: Dp = 32.dp,
) {
    val chrome = LocalFoliaChromePalette.current
    val trackFill = if (useModalTokens) chrome.modalSubtleFill else chrome.chipFill.copy(alpha = 0.72f)
    val activeFill = if (useModalTokens) chrome.modalChipActiveFill else chrome.chipActiveFill
    val activeBorder = if (chrome.isDark) Color(0x14FFFFFF) else Color(0x287890B0)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackFill, CircleShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        labels.forEachIndexed { idx, label ->
            val sel = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(height - 6.dp)
                    .clip(CircleShape)
                    .background(if (sel) activeFill else Color.Transparent, CircleShape)
                    .then(
                        if (sel) Modifier.border(0.6.dp, activeBorder, CircleShape) else Modifier,
                    )
                    .spatialHoverEffect()
                    .clickable { onSelect(idx) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = PicoTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (sel) GlassInkPrimary else GlassInkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Quiet monochrome-plus-one-accent tonal pill button (borderless at rest, subtle accent fill when active).
 */
@Composable
internal fun PanelTonalPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    useModalTokens: Boolean = false,
    accentActive: Boolean = true,
    height: Dp = 30.dp,
) {
    val chrome = LocalFoliaChromePalette.current
    val fill = when {
        selected && accentActive -> if (useModalTokens) chrome.modalCyanFill else chrome.cyanFill
        selected -> if (useModalTokens) chrome.modalChipActiveFill else chrome.chipActiveFill
        else -> if (useModalTokens) chrome.modalChipFill else chrome.chipFill.copy(alpha = 0.62f)
    }
    val ink = when {
        selected && accentActive -> chrome.cyanInk
        selected -> chrome.inkPrimary
        else -> chrome.inkSecondary
    }
    Box(
        modifier = modifier
            .height(height)
            .clip(CircleShape)
            .background(fill, CircleShape)
            .spatialHoverEffect()
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = PicoTheme.typography.labelSmall.copy(
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
