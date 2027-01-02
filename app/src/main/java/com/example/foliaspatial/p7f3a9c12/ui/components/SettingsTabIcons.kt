package com.example.foliaspatial.p7f3a9c12.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Cohesive 6-icon vector family for Folia Space's Settings sidebar navigation rail.
 *
 * All glyphs share a single canonical 24×24 optical grid:
 * - Unified stroke thickness (`2.30u`, ~1.44.dp at 15.dp) with [StrokeCap.Round] & [StrokeJoin.Round]
 * - Consistent ~82% optical bounding box (`~2.1u..21.9u`) with circular optical compensation
 * - Generous interior negative space (`>= 1.65u`) for razor-sharp XR readability in both
 *   Dark Smoked-Obsidian and Light Porcelain themes.
 */
private const val SETTINGS_TAB_STROKE_U = 2.30f

private fun settingsTabStroke(u: Float, strokeU: Float = SETTINGS_TAB_STROKE_U): Stroke = Stroke(
    width = strokeU * u,
    cap = StrokeCap.Round,
    join = StrokeJoin.Round,
)

/**
 * Tab 0 (`音源与模组`): Beamed double eighth-note (`♫`) with geometric hollow noteheads
 * evoking music streaming sources, local libraries, and audio source plugins.
 */
@Composable
fun SettingsMusicSourcesTabGlyph(
    tint: Color,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier,
) {
    val stemBeamPath = remember { Path() }
    Canvas(modifier = modifier.size(size)) {
        val dim = minOf(this.size.width, this.size.height)
        val u = dim / 24f
        val ox = (this.size.width - dim) * 0.5f
        val oy = (this.size.height - dim) * 0.5f
        val stroke = settingsTabStroke(u)

        val headR = 2.75f * u
        val leftHeadCenter = Offset(ox + 6.4f * u, oy + 17.5f * u)
        val rightHeadCenter = Offset(ox + 17.4f * u, oy + 15.5f * u)

        // Hollow geometric noteheads
        drawCircle(color = tint, radius = headR, center = leftHeadCenter, style = stroke)
        drawCircle(color = tint, radius = headR, center = rightHeadCenter, style = stroke)

        // Tangential stems joined by a gently angled top beam
        stemBeamPath.reset()
        stemBeamPath.moveTo(leftHeadCenter.x + headR, leftHeadCenter.y)
        stemBeamPath.lineTo(leftHeadCenter.x + headR, oy + 5.3f * u)
        stemBeamPath.lineTo(rightHeadCenter.x + headR, oy + 3.5f * u)
        stemBeamPath.lineTo(rightHeadCenter.x + headR, rightHeadCenter.y)
        drawPath(path = stemBeamPath, color = tint, style = stroke)
    }
}

/**
 * Tab 5 (`模组市场`): 2×2 modular tile grid whose top-right add-on block is rotated 45°
 * and slightly lifted outward, evoking an installable community extension/mod marketplace.
 */
@Composable
fun SettingsModMarketTabGlyph(
    tint: Color,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val dim = minOf(this.size.width, this.size.height)
        val u = dim / 24f
        val ox = (this.size.width - dim) * 0.5f
        val oy = (this.size.height - dim) * 0.5f
        val stroke = settingsTabStroke(u)

        val tileSide = 5.6f * u
        val tileSize = Size(tileSide, tileSide)
        val tileCorner = CornerRadius(1.35f * u, 1.35f * u)

        // Top-left, bottom-left, and bottom-right base modules
        drawRoundRect(
            color = tint,
            topLeft = Offset(ox + 3.6f * u, oy + 4.6f * u),
            size = tileSize,
            cornerRadius = tileCorner,
            style = stroke,
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(ox + 3.6f * u, oy + 14.8f * u),
            size = tileSize,
            cornerRadius = tileCorner,
            style = stroke,
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(ox + 13.8f * u, oy + 14.8f * u),
            size = tileSize,
            cornerRadius = tileCorner,
            style = stroke,
        )

        // Top-right rotated add-on module snapping into the grid
        val addonCenter = Offset(ox + 16.9f * u, oy + 7.1f * u)
        val addonSide = 5.4f * u
        val addonHalf = addonSide * 0.5f
        rotate(degrees = 45f, pivot = addonCenter) {
            drawRoundRect(
                color = tint,
                topLeft = Offset(addonCenter.x - addonHalf, addonCenter.y - addonHalf),
                size = Size(addonSide, addonSide),
                cornerRadius = CornerRadius(1.25f * u, 1.25f * u),
                style = stroke,
            )
        }
    }
}

/**
 * Tab 1 (`界面与播放`): Three horizontal precision slider rails with staggered circular ring
 * thumbs, evoking appearance, wall/stage visuals, audio EQ, and playback controls.
 */
@Composable
fun SettingsVisualsPlaybackTabGlyph(
    tint: Color,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val dim = minOf(this.size.width, this.size.height)
        val u = dim / 24f
        val ox = (this.size.width - dim) * 0.5f
        val oy = (this.size.height - dim) * 0.5f
        val sw = SETTINGS_TAB_STROKE_U * u
        val stroke = settingsTabStroke(u)

        val leftX = ox + 3.2f * u
        val rightX = ox + 20.8f * u
        val thumbR = 2.15f * u

        fun drawSliderRow(yU: Float, knobXU: Float) {
            val y = oy + yU * u
            val kx = ox + knobXU * u
            drawLine(
                color = tint,
                start = Offset(leftX, y),
                end = Offset(kx - thumbR, y),
                strokeWidth = sw,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = tint,
                start = Offset(kx + thumbR, y),
                end = Offset(rightX, y),
                strokeWidth = sw,
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = tint,
                radius = thumbR,
                center = Offset(kx, y),
                style = stroke,
            )
        }

        drawSliderRow(yU = 5.5f, knobXU = 8.4f)
        drawSliderRow(yU = 12.0f, knobXU = 15.8f)
        drawSliderRow(yU = 18.5f, knobXU = 9.6f)
    }
}

/**
 * Tab 2 (`AI 主题`): Harmonized stroked 4-point primary star paired with an upper-right
 * companion cross-sparkle and lower-right gleaming accent dot.
 */
@Composable
fun SettingsAiThemeTabGlyph(
    tint: Color,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier,
) {
    val starPath = remember { Path() }
    Canvas(modifier = modifier.size(size)) {
        val dim = minOf(this.size.width, this.size.height)
        val u = dim / 24f
        val ox = (this.size.width - dim) * 0.5f
        val oy = (this.size.height - dim) * 0.5f
        val stroke = settingsTabStroke(u)

        // Primary stroked 4-point star
        val cx = ox + 10.4f * u
        val cy = oy + 12.8f * u
        val outerR = 7.2f * u
        val ctrl = 0.42f * u

        starPath.reset()
        starPath.moveTo(cx, cy - outerR)
        starPath.quadraticTo(cx + ctrl, cy - ctrl, cx + outerR, cy)
        starPath.quadraticTo(cx + ctrl, cy + ctrl, cx, cy + outerR)
        starPath.quadraticTo(cx - ctrl, cy + ctrl, cx - outerR, cy)
        starPath.quadraticTo(cx - ctrl, cy - ctrl, cx, cy - outerR)
        starPath.close()
        drawPath(path = starPath, color = tint, style = stroke)

        // Upper-right companion cross-sparkle
        val sx = ox + 18.4f * u
        val sy = oy + 5.5f * u
        val arm = 2.35f * u
        val subSw = 2.15f * u
        drawLine(
            color = tint,
            start = Offset(sx - arm, sy),
            end = Offset(sx + arm, sy),
            strokeWidth = subSw,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(sx, sy - arm),
            end = Offset(sx, sy + arm),
            strokeWidth = subSw,
            cap = StrokeCap.Round,
        )

        // Lower-right gleaming accent dot
        drawCircle(
            color = tint,
            radius = 1.20f * u,
            center = Offset(ox + 19.0f * u, oy + 18.6f * u),
        )
    }
}

/**
 * Tab 3 (`自托管与脚本`): Rounded console/terminal window enclosing a crisp `>_` prompt,
 * evoking self-hosted music servers (Navidrome/fnOS), PC stage bridges, and custom JS scripts.
 */
@Composable
fun SettingsSelfHostScriptTabGlyph(
    tint: Color,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier,
) {
    val chevronPath = remember { Path() }
    Canvas(modifier = modifier.size(size)) {
        val dim = minOf(this.size.width, this.size.height)
        val u = dim / 24f
        val ox = (this.size.width - dim) * 0.5f
        val oy = (this.size.height - dim) * 0.5f
        val sw = SETTINGS_TAB_STROKE_U * u
        val stroke = settingsTabStroke(u)

        // Console frame
        drawRoundRect(
            color = tint,
            topLeft = Offset(ox + 3.2f * u, oy + 4.0f * u),
            size = Size(17.6f * u, 16.0f * u),
            cornerRadius = CornerRadius(2.8f * u, 2.8f * u),
            style = stroke,
        )

        // Prompt chevron `>`
        chevronPath.reset()
        chevronPath.moveTo(ox + 7.2f * u, oy + 9.0f * u)
        chevronPath.lineTo(ox + 10.6f * u, oy + 12.0f * u)
        chevronPath.lineTo(ox + 7.2f * u, oy + 15.0f * u)
        drawPath(path = chevronPath, color = tint, style = stroke)

        // Baseline cursor `_`
        drawLine(
            color = tint,
            start = Offset(ox + 13.2f * u, oy + 15.0f * u),
            end = Offset(ox + 16.8f * u, oy + 15.0f * u),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Tab 4 (`关于与致谢`): Classic optical circular info emblem (`i` with balanced dot and stem)
 * aligned with visionOS / Apple HIG "About" iconography.
 */
@Composable
fun SettingsAboutInfoTabGlyph(
    tint: Color,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val dim = minOf(this.size.width, this.size.height)
        val u = dim / 24f
        val ox = (this.size.width - dim) * 0.5f
        val oy = (this.size.height - dim) * 0.5f
        val sw = SETTINGS_TAB_STROKE_U * u
        val stroke = settingsTabStroke(u)

        val cx = ox + 12.0f * u
        val cy = oy + 12.0f * u

        // Outer optical circle
        drawCircle(
            color = tint,
            radius = 8.7f * u,
            center = Offset(cx, cy),
            style = stroke,
        )

        // Dot of `i`
        drawCircle(
            color = tint,
            radius = 1.25f * u,
            center = Offset(cx, oy + 7.6f * u),
        )

        // Vertical stem of `i`
        drawLine(
            color = tint,
            start = Offset(cx, oy + 11.8f * u),
            end = Offset(cx, oy + 16.4f * u),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
    }
}
