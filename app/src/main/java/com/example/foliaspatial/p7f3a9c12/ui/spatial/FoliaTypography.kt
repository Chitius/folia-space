package com.example.foliaspatial.p7f3a9c12.ui.spatial

import android.content.Context
import android.graphics.Typeface
import android.graphics.fonts.Font as PlatformFont
import android.graphics.fonts.FontFamily as PlatformFontFamily
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.isUnspecified
import com.example.foliaspatial.p7f3a9c12.R
import com.pico.spatial.ui.design.LocalTextStyle
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.ProvideTextStyle
import com.pico.spatial.ui.design.Typography

/**
 * Lightweight bundled Inter (Latin subset, SIL OFL 1.1, ~338 KB total across 400-800 weights)
 * aligned with upstream Desktop `folia-major`'s `"Inter", "Noto Sans CJK SC", sans-serif` stack.
 *
 * Non-Latin glyphs (CJK, Japanese Kana, Korean Hangul, symbols, emoji) fall back seamlessly
 * to PICO OS 6's system Noto Sans CJK / sans-serif chain at matching weights.
 */
val FoliaInterFontFamily: FontFamily = FontFamily(
    Font(resId = R.font.inter_regular, weight = FontWeight.Normal),
    Font(resId = R.font.inter_medium, weight = FontWeight.Medium),
    Font(resId = R.font.inter_semibold, weight = FontWeight.SemiBold),
    Font(resId = R.font.inter_bold, weight = FontWeight.Bold),
    Font(resId = R.font.inter_extrabold, weight = FontWeight.ExtraBold),
)

/** OpenType tabular numerals (`tnum`) feature string supported natively by Inter. */
const val FOLIA_TABULAR_NUMS_FEATURE: String = "tnum"

/** Reusable tabular-numeral TextStyle for playback clocks, lyric `[MM:SS]`, and counters. */
val FoliaTabularNumeralStyle: TextStyle = TextStyle(
    fontFamily = FoliaInterFontFamily,
    fontFeatureSettings = FOLIA_TABULAR_NUMS_FEATURE,
)

/** Monospace + tabular numerals for film-edge badges and strict-width diagnostics/clocks. */
val FoliaMonoTabularStyle: TextStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontFeatureSettings = FOLIA_TABULAR_NUMS_FEATURE,
)

/** Applies [FoliaInterFontFamily] across all 18 SpatialUI [Typography] roles. */
fun Typography.withFoliaInterFont(): Typography {
    fun TextStyle.inter(tightTracking: Boolean = false): TextStyle = copy(
        fontFamily = FoliaInterFontFamily,
        letterSpacing = if (tightTracking && letterSpacing.isUnspecified) (-0.01).em else letterSpacing,
    )
    return copy(
        displayLarge = displayLarge.inter(tightTracking = true),
        displayMedium = displayMedium.inter(tightTracking = true),
        displaySmall = displaySmall.inter(tightTracking = true),
        headlineLarge = headlineLarge.inter(tightTracking = true),
        headlineMedium = headlineMedium.inter(tightTracking = true),
        headlineSmall = headlineSmall.inter(tightTracking = true),
        titleLarge = titleLarge.inter(tightTracking = true),
        titleMedium = titleMedium.inter(tightTracking = true),
        titleSmall = titleSmall.inter(tightTracking = true),
        bodyLarge = bodyLarge.inter(),
        bodyLargeMultiline = bodyLargeMultiline.inter(),
        bodyMedium = bodyMedium.inter(),
        bodyMediumMultiline = bodyMediumMultiline.inter(),
        bodySmall = bodySmall.inter(),
        bodyTiny = bodyTiny.inter(),
        labelLarge = labelLarge.inter(),
        labelMedium = labelMedium.inter(),
        labelSmall = labelSmall.inter(),
    )
}

/**
 * Root theme wrapper for every Folia Space SpatialUI container.
 * Wraps [PicoTheme] with Inter typography + [ProvideTextStyle] so both themed and ad-hoc
 * `Text(...)` calls inherit Inter Latin/digits with automatic system CJK fallback, while
 * lazily priming [FoliaCanvasFonts] for off-thread poster wall Canvas rendering.
 */
@Composable
fun FoliaTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(context) {
        FoliaCanvasFonts.init(context)
    }
    PicoTheme {
        val baseTypography = PicoTheme.typography
        val interTypography = remember(baseTypography) {
            baseTypography.withFoliaInterFont()
        }
        PicoTheme(
            colorScheme = PicoTheme.colorScheme,
            typography = interTypography,
        ) {
            val baseTextStyle = LocalTextStyle.current
            val interTextStyle = remember(baseTextStyle) {
                baseTextStyle.copy(fontFamily = FoliaInterFontFamily)
            }
            ProvideTextStyle(textStyle = interTextStyle, content = content)
        }
    }
}

/**
 * Cached Android [Typeface] family built via [Typeface.CustomFallbackBuilder] (API 29+)
 * pairing bundled Inter (400-800) with explicit `"sans-serif"` (Noto Sans CJK) system fallback.
 * Safe in headless JVM unit tests: falls back gracefully to [Typeface.DEFAULT] when uninitialized.
 */
internal object FoliaCanvasFonts {
    @Volatile
    private var baseFamily: Typeface? = null

    @Volatile
    private var weight400: Typeface? = null

    @Volatile
    private var weight500: Typeface? = null

    @Volatile
    private var weight600: Typeface? = null

    @Volatile
    private var weight700: Typeface? = null

    @Volatile
    private var weight800: Typeface? = null

    fun init(context: Context) {
        if (baseFamily != null) return
        synchronized(this) {
            if (baseFamily != null) return
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
            val res = context.applicationContext?.resources ?: context.resources ?: return
            runCatching {
                val platformFamily = PlatformFontFamily.Builder(
                    PlatformFont.Builder(res, R.font.inter_regular).setWeight(400).build(),
                )
                    .addFont(PlatformFont.Builder(res, R.font.inter_medium).setWeight(500).build())
                    .addFont(PlatformFont.Builder(res, R.font.inter_semibold).setWeight(600).build())
                    .addFont(PlatformFont.Builder(res, R.font.inter_bold).setWeight(700).build())
                    .addFont(PlatformFont.Builder(res, R.font.inter_extrabold).setWeight(800).build())
                    .build()
                val base = Typeface.CustomFallbackBuilder(platformFamily)
                    .setSystemFallback("sans-serif")
                    .build()
                baseFamily = base
                weight400 = Typeface.create(base, 400, false)
                weight500 = Typeface.create(base, 500, false)
                weight600 = Typeface.create(base, 600, false)
                weight700 = Typeface.create(base, 700, false)
                weight800 = Typeface.create(base, 800, false)
            }
        }
    }

    fun forWeight(weight: Int): Typeface {
        val cached = when {
            weight >= 750 -> weight800
            weight >= 650 -> weight700
            weight >= 550 -> weight600
            weight >= 450 -> weight500
            else -> weight400
        }
        if (cached != null) return cached
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { Typeface.create(Typeface.DEFAULT, weight.coerceIn(100, 900), false) }
                .getOrElse { if (weight >= 650) Typeface.DEFAULT_BOLD else Typeface.DEFAULT }
        } else {
            if (weight >= 650) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
    }
}
