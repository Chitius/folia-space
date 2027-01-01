package com.example.foliaspatial.p7f3a9c12.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.foliaspatial.p7f3a9c12.model.PlaybackOrderMode

/**
 * Pure Compose Canvas vector glyphs built for SpatialUI.
 */
@Composable
fun PlayPauseGlyph(
    isPlaying: Boolean,
    tint: Color,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        if (isPlaying) {
            val barW = w * 0.24f
            val barH = h * 0.68f
            val top = (h - barH) / 2f
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.2f, top),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW * 0.35f),
            )
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.56f, top),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW * 0.35f),
            )
        } else {
            val path = Path().apply {
                moveTo(w * 0.26f, h * 0.16f)
                lineTo(w * 0.84f, h * 0.5f)
                lineTo(w * 0.26f, h * 0.84f)
                close()
            }
            drawPath(path, color = tint)
        }
    }
}

@Composable
fun SkipGlyph(
    forward: Boolean,
    tint: Color,
    size: Dp = 18.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            if (forward) {
                moveTo(w * 0.18f, h * 0.2f)
                lineTo(w * 0.68f, h * 0.5f)
                lineTo(w * 0.18f, h * 0.8f)
                close()
            } else {
                moveTo(w * 0.82f, h * 0.2f)
                lineTo(w * 0.32f, h * 0.5f)
                lineTo(w * 0.82f, h * 0.8f)
                close()
            }
        }
        drawPath(path, color = tint)
        val barX = if (forward) w * 0.72f else w * 0.16f
        drawRoundRect(
            color = tint,
            topLeft = Offset(barX, h * 0.2f),
            size = Size(w * 0.12f, h * 0.6f),
            cornerRadius = CornerRadius(w * 0.05f),
        )
    }
}

/**
 * Crisp vector glyph representing Sequential / Shuffle / Repeat-One playback order.
 */
@Composable
fun PlaybackOrderGlyph(
    mode: PlaybackOrderMode,
    tint: Color,
    size: Dp = 16.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.095f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (mode) {
            PlaybackOrderMode.SEQUENTIAL -> {
                // Repeat-all loop rectangle with twin arrowheads
                val topY = h * 0.28f
                val botY = h * 0.72f
                val leftX = w * 0.16f
                val rightX = w * 0.84f
                val topPath = Path().apply {
                    moveTo(leftX, h * 0.50f)
                    lineTo(leftX, topY + h * 0.08f)
                    quadraticTo(leftX, topY, leftX + w * 0.10f, topY)
                    lineTo(rightX - w * 0.06f, topY)
                }
                drawPath(topPath, color = tint, style = stroke)
                drawLine(tint, Offset(rightX - w * 0.20f, topY - h * 0.14f), Offset(rightX - w * 0.04f, topY), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(rightX - w * 0.20f, topY + h * 0.14f), Offset(rightX - w * 0.04f, topY), strokeWidth = sw, cap = StrokeCap.Round)

                val botPath = Path().apply {
                    moveTo(rightX, h * 0.50f)
                    lineTo(rightX, botY - h * 0.08f)
                    quadraticTo(rightX, botY, rightX - w * 0.10f, botY)
                    lineTo(leftX + w * 0.06f, botY)
                }
                drawPath(botPath, color = tint, style = stroke)
                drawLine(tint, Offset(leftX + w * 0.20f, botY - h * 0.14f), Offset(leftX + w * 0.04f, botY), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(leftX + w * 0.20f, botY + h * 0.14f), Offset(leftX + w * 0.04f, botY), strokeWidth = sw, cap = StrokeCap.Round)
            }

            PlaybackOrderMode.SHUFFLE -> {
                val p1 = Path().apply {
                    moveTo(w * 0.14f, h * 0.28f)
                    lineTo(w * 0.36f, h * 0.28f)
                    lineTo(w * 0.64f, h * 0.72f)
                    lineTo(w * 0.84f, h * 0.72f)
                }
                val p2 = Path().apply {
                    moveTo(w * 0.14f, h * 0.72f)
                    lineTo(w * 0.36f, h * 0.72f)
                    lineTo(w * 0.64f, h * 0.28f)
                    lineTo(w * 0.84f, h * 0.28f)
                }
                drawPath(p1, color = tint, style = stroke)
                drawPath(p2, color = tint, style = stroke)
                // Arrowheads
                drawLine(tint, Offset(w * 0.72f, h * 0.15f), Offset(w * 0.86f, h * 0.28f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.72f, h * 0.41f), Offset(w * 0.86f, h * 0.28f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.72f, h * 0.59f), Offset(w * 0.86f, h * 0.72f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.72f, h * 0.85f), Offset(w * 0.86f, h * 0.72f), strokeWidth = sw, cap = StrokeCap.Round)
            }

            PlaybackOrderMode.REPEAT_ONE -> {
                val topY = h * 0.24f
                val botY = h * 0.76f
                val leftX = w * 0.15f
                val rightX = w * 0.85f
                val topPath = Path().apply {
                    moveTo(leftX, h * 0.48f)
                    lineTo(leftX, topY + h * 0.08f)
                    quadraticTo(leftX, topY, leftX + w * 0.10f, topY)
                    lineTo(rightX - w * 0.06f, topY)
                }
                drawPath(topPath, color = tint, style = stroke)
                drawLine(tint, Offset(rightX - w * 0.19f, topY - h * 0.12f), Offset(rightX - w * 0.04f, topY), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(rightX - w * 0.19f, topY + h * 0.12f), Offset(rightX - w * 0.04f, topY), strokeWidth = sw, cap = StrokeCap.Round)

                val botPath = Path().apply {
                    moveTo(rightX, h * 0.52f)
                    lineTo(rightX, botY - h * 0.08f)
                    quadraticTo(rightX, botY, rightX - w * 0.10f, botY)
                    lineTo(leftX + w * 0.06f, botY)
                }
                drawPath(botPath, color = tint, style = stroke)
                drawLine(tint, Offset(leftX + w * 0.19f, botY - h * 0.12f), Offset(leftX + w * 0.04f, botY), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(leftX + w * 0.19f, botY + h * 0.12f), Offset(leftX + w * 0.04f, botY), strokeWidth = sw, cap = StrokeCap.Round)

                // Crisp numeral "1" centered inside the loop
                drawLine(tint, Offset(w * 0.45f, h * 0.43f), Offset(w * 0.52f, h * 0.37f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.52f, h * 0.37f), Offset(w * 0.52f, h * 0.63f), strokeWidth = sw, cap = StrokeCap.Round)
            }
        }
    }
}

@Composable
fun QueueListGlyph(
    tint: Color,
    size: Dp = 16.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = h * 0.105f
        val tri = Path().apply {
            moveTo(w * 0.14f, h * 0.20f)
            lineTo(w * 0.34f, h * 0.31f)
            lineTo(w * 0.14f, h * 0.42f)
            close()
        }
        drawPath(tri, color = tint)
        drawLine(tint, Offset(w * 0.42f, h * 0.31f), Offset(w * 0.88f, h * 0.31f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.14f, h * 0.56f), Offset(w * 0.88f, h * 0.56f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.14f, h * 0.80f), Offset(w * 0.72f, h * 0.80f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

@Composable
fun FloatingLyricsGlyph(
    tint: Color,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val frameStroke = Stroke(width = w * 0.072f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val frameTopLeft = Offset(w * 0.10f, h * 0.17f)
        val frameSize = Size(w * 0.80f, h * 0.66f)
        val frameRadius = CornerRadius(w * 0.18f)
        // Very faint semi-transparent canvas ghost frame conveying that the stage backdrop fades away
        // while the lyrics float freely in open spatial air.
        drawRoundRect(
            color = tint.copy(alpha = 0.07f),
            topLeft = frameTopLeft,
            size = frameSize,
            cornerRadius = frameRadius,
        )
        drawRoundRect(
            color = tint.copy(alpha = 0.28f),
            topLeft = frameTopLeft,
            size = frameSize,
            cornerRadius = frameRadius,
            style = frameStroke,
        )
        // Crisp, solid floating lyric lines hovering unobstructed inside the vanished frame.
        drawLine(
            color = tint,
            start = Offset(w * 0.25f, h * 0.41f),
            end = Offset(w * 0.75f, h * 0.41f),
            strokeWidth = w * 0.105f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint.copy(alpha = 0.90f),
            start = Offset(w * 0.25f, h * 0.61f),
            end = Offset(w * 0.61f, h * 0.61f),
            strokeWidth = w * 0.105f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun EyeHideGlyph(
    tint: Color,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.088f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val eye = Path().apply {
            moveTo(w * 0.08f, h * 0.50f)
            quadraticTo(w * 0.50f, h * 0.14f, w * 0.92f, h * 0.50f)
            quadraticTo(w * 0.50f, h * 0.86f, w * 0.08f, h * 0.50f)
            close()
        }
        drawPath(eye, color = tint, style = stroke)
        drawCircle(
            color = tint,
            radius = w * 0.125f,
            center = Offset(w * 0.50f, h * 0.50f),
            style = stroke,
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.16f, h * 0.84f),
            end = Offset(w * 0.84f, h * 0.16f),
            strokeWidth = sw * 1.05f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun SettingsGearGlyph(
    tint: Color,
    size: Dp = 16.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width * 0.5f
        val cy = this.size.height * 0.5f
        val baseR = this.size.minDimension * 0.31f
        val toothOuterR = this.size.minDimension * 0.45f
        val sw = this.size.minDimension * 0.095f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(color = tint, radius = baseR, center = Offset(cx, cy), style = stroke)
        drawCircle(color = tint, radius = baseR * 0.42f, center = Offset(cx, cy), style = stroke)
        for (i in 0 until 8) {
            val rad = i * (kotlin.math.PI / 4.0)
            val c = kotlin.math.cos(rad).toFloat()
            val s = kotlin.math.sin(rad).toFloat()
            drawLine(
                color = tint,
                start = Offset(cx + c * (baseR + sw * 0.1f), cy + s * (baseR + sw * 0.1f)),
                end = Offset(cx + c * toothOuterR, cy + s * toothOuterR),
                strokeWidth = sw * 1.15f,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
fun DirectionalChevronGlyph(
    pointLeft: Boolean,
    tint: Color,
    size: Dp = 14.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.12f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val chevron = Path().apply {
            if (pointLeft) {
                moveTo(w * 0.56f, h * 0.22f)
                lineTo(w * 0.24f, h * 0.50f)
                lineTo(w * 0.56f, h * 0.78f)
            } else {
                moveTo(w * 0.44f, h * 0.22f)
                lineTo(w * 0.76f, h * 0.50f)
                lineTo(w * 0.44f, h * 0.78f)
            }
        }
        drawPath(chevron, color = tint, style = stroke)
        drawLine(
            color = tint,
            start = Offset(w * 0.28f, h * 0.50f),
            end = Offset(w * 0.72f, h * 0.50f),
            strokeWidth = sw * 0.92f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun SimpleChevronLeftGlyph(
    tint: Color,
    size: Dp = 14.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.125f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(w * 0.64f, h * 0.18f)
            lineTo(w * 0.30f, h * 0.50f)
            lineTo(w * 0.64f, h * 0.82f)
        }
        drawPath(path, color = tint, style = stroke)
    }
}

@Composable
fun InwardCrosshairGlyph(
    tint: Color,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val sw = w * 0.092f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Center dot
        drawCircle(color = tint, radius = w * 0.065f, center = Offset(cx, cy))
        // 4 inward ticks from edges toward center
        val inner = w * 0.22f
        val outer = w * 0.44f
        val wing = w * 0.095f
        // Top arrow pointing down
        drawLine(tint, Offset(cx, cy - outer), Offset(cx, cy - inner), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(cx - wing, cy - inner - wing), Offset(cx, cy - inner), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(cx + wing, cy - inner - wing), Offset(cx, cy - inner), strokeWidth = sw, cap = StrokeCap.Round)
        // Bottom arrow pointing up
        drawLine(tint, Offset(cx, cy + outer), Offset(cx, cy + inner), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(cx - wing, cy + inner + wing), Offset(cx, cy + inner), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(cx + wing, cy + inner + wing), Offset(cx, cy + inner), strokeWidth = sw, cap = StrokeCap.Round)
        // Left arrow pointing right
        drawLine(tint, Offset(cx - outer, cy), Offset(cx - inner, cy), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(cx - inner - wing, cy - wing), Offset(cx - inner, cy), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(cx - inner - wing, cy + wing), Offset(cx - inner, cy), strokeWidth = sw, cap = StrokeCap.Round)
        // Right arrow pointing left
        drawLine(tint, Offset(cx + outer, cy), Offset(cx + inner, cy), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(cx + inner + wing, cy - wing), Offset(cx + inner, cy), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(cx + inner + wing, cy + wing), Offset(cx + inner, cy), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

@Composable
fun OutlinePlayGlyph(
    tint: Color,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.095f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val tri = Path().apply {
            moveTo(w * 0.28f, h * 0.18f)
            lineTo(w * 0.80f, h * 0.50f)
            lineTo(w * 0.28f, h * 0.82f)
            close()
        }
        drawPath(tri, color = tint, style = stroke)
    }
}

@Composable
fun DiagonalExpandCollapseGlyph(
    expand: Boolean,
    tint: Color,
    size: Dp = 14.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.105f
        if (expand) {
            // Outward diagonal arrows: ↗ and ↙
            drawLine(tint, Offset(w * 0.58f, h * 0.42f), Offset(w * 0.84f, h * 0.16f), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(tint, Offset(w * 0.62f, h * 0.16f), Offset(w * 0.84f, h * 0.16f), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(tint, Offset(w * 0.84f, h * 0.16f), Offset(w * 0.84f, h * 0.38f), strokeWidth = sw, cap = StrokeCap.Round)

            drawLine(tint, Offset(w * 0.42f, h * 0.58f), Offset(w * 0.16f, h * 0.84f), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(tint, Offset(w * 0.16f, h * 0.62f), Offset(w * 0.16f, h * 0.84f), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(tint, Offset(w * 0.16f, h * 0.84f), Offset(w * 0.38f, h * 0.84f), strokeWidth = sw, cap = StrokeCap.Round)
        } else {
            // Inward diagonal arrows: ↙ toward center and ↗ toward center
            drawLine(tint, Offset(w * 0.84f, h * 0.16f), Offset(w * 0.56f, h * 0.44f), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(tint, Offset(w * 0.56f, h * 0.24f), Offset(w * 0.56f, h * 0.44f), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(tint, Offset(w * 0.56f, h * 0.44f), Offset(w * 0.76f, h * 0.44f), strokeWidth = sw, cap = StrokeCap.Round)

            drawLine(tint, Offset(w * 0.16f, h * 0.84f), Offset(w * 0.44f, h * 0.56f), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(tint, Offset(w * 0.24f, h * 0.56f), Offset(w * 0.44f, h * 0.56f), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(tint, Offset(w * 0.44f, h * 0.56f), Offset(w * 0.44f, h * 0.76f), strokeWidth = sw, cap = StrokeCap.Round)
        }
    }
}

@Composable
fun HeartGlyph(
    filled: Boolean,
    tint: Color,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.84f)
            cubicTo(w * 0.14f, h * 0.60f, w * 0.06f, h * 0.30f, w * 0.28f, h * 0.18f)
            cubicTo(w * 0.40f, h * 0.12f, w * 0.48f, h * 0.20f, w * 0.50f, h * 0.28f)
            cubicTo(w * 0.52f, h * 0.20f, w * 0.60f, h * 0.12f, w * 0.72f, h * 0.18f)
            cubicTo(w * 0.94f, h * 0.30f, w * 0.86f, h * 0.60f, w * 0.50f, h * 0.84f)
            close()
        }
        if (filled) {
            drawPath(path, color = tint)
        } else {
            drawPath(
                path,
                color = tint,
                style = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
fun VolumeSpeakerGlyph(
    muted: Boolean,
    level: Float = 1f,
    tint: Color,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.095f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val cone = Path().apply {
            moveTo(w * 0.12f, h * 0.38f)
            lineTo(w * 0.28f, h * 0.38f)
            lineTo(w * 0.48f, h * 0.20f)
            lineTo(w * 0.48f, h * 0.80f)
            lineTo(w * 0.28f, h * 0.62f)
            lineTo(w * 0.12f, h * 0.62f)
            close()
        }
        drawPath(cone, color = tint, style = stroke)
        if (muted || level <= 0.02f) {
            drawLine(tint, Offset(w * 0.62f, h * 0.36f), Offset(w * 0.86f, h * 0.64f), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(tint, Offset(w * 0.86f, h * 0.36f), Offset(w * 0.62f, h * 0.64f), strokeWidth = sw, cap = StrokeCap.Round)
        } else {
            val arc1 = Path().apply {
                moveTo(w * 0.62f, h * 0.36f)
                quadraticTo(w * 0.74f, h * 0.50f, w * 0.62f, h * 0.64f)
            }
            drawPath(arc1, color = tint, style = stroke)
            if (level >= 0.48f) {
                val arc2 = Path().apply {
                    moveTo(w * 0.74f, h * 0.24f)
                    quadraticTo(w * 0.92f, h * 0.50f, w * 0.74f, h * 0.76f)
                }
                drawPath(arc2, color = tint, style = stroke)
            }
        }
    }
}

@Composable
fun SearchMagnifierGlyph(
    tint: Color,
    size: Dp = 13.5.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.115f
        drawCircle(
            color = tint,
            radius = w * 0.275f,
            center = Offset(w * 0.43f, h * 0.43f),
            style = Stroke(width = sw, cap = StrokeCap.Round),
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.63f, h * 0.63f),
            end = Offset(w * 0.86f, h * 0.86f),
            strokeWidth = sw * 1.05f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun StyleListMenuGlyph(
    tint: Color,
    size: Dp = 13.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = h * 0.115f
        val dotR = h * 0.068f
        for (ry in floatArrayOf(0.24f, 0.50f, 0.76f)) {
            val y = h * ry
            drawCircle(color = tint, radius = dotR, center = Offset(w * 0.16f, y))
            drawLine(
                color = tint,
                start = Offset(w * 0.34f, y),
                end = Offset(w * 0.88f, y),
                strokeWidth = sw,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
fun TimelineSeekGlyph(
    tint: Color,
    size: Dp = 13.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = h * 0.11f
        // Upper lyric line
        drawLine(
            color = tint.copy(alpha = 0.78f),
            start = Offset(w * 0.14f, h * 0.23f),
            end = Offset(w * 0.84f, h * 0.23f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
        // Active middle lyric line with seek play indicator wedge
        val wedge = Path().apply {
            moveTo(w * 0.11f, h * 0.38f)
            lineTo(w * 0.33f, h * 0.50f)
            lineTo(w * 0.11f, h * 0.62f)
            close()
        }
        drawPath(wedge, color = tint)
        drawLine(
            color = tint,
            start = Offset(w * 0.42f, h * 0.50f),
            end = Offset(w * 0.89f, h * 0.50f),
            strokeWidth = sw * 1.05f,
            cap = StrokeCap.Round,
        )
        // Lower lyric line
        drawLine(
            color = tint.copy(alpha = 0.78f),
            start = Offset(w * 0.14f, h * 0.77f),
            end = Offset(w * 0.70f, h * 0.77f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun FolderPlusGlyph(
    tint: Color,
    size: Dp = 13.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.10f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val folder = Path().apply {
            moveTo(w * 0.11f, h * 0.28f)
            lineTo(w * 0.11f, h * 0.22f)
            quadraticTo(w * 0.11f, h * 0.15f, w * 0.19f, h * 0.15f)
            lineTo(w * 0.38f, h * 0.15f)
            lineTo(w * 0.47f, h * 0.26f)
            lineTo(w * 0.81f, h * 0.26f)
            quadraticTo(w * 0.89f, h * 0.26f, w * 0.89f, h * 0.34f)
            lineTo(w * 0.89f, h * 0.76f)
            quadraticTo(w * 0.89f, h * 0.84f, w * 0.81f, h * 0.84f)
            lineTo(w * 0.19f, h * 0.84f)
            quadraticTo(w * 0.11f, h * 0.84f, w * 0.11f, h * 0.76f)
            close()
        }
        drawPath(folder, color = tint, style = stroke)
        // Centered '+' cross inside folder body
        val cx = w * 0.50f
        val cy = h * 0.55f
        val arm = w * 0.145f
        drawLine(tint, Offset(cx - arm, cy), Offset(cx + arm, cy), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(cx, cy - arm), Offset(cx, cy + arm), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

/**
 * 5-tile Bravais cross icon for XR stereo depth (`立体效果` / `景深`):
 * ALL 5 tiles share the EXACT same solid color with a single clean enlarged center tile
 * (no double-layer stroke/shadow step).
 */
@Composable
fun SpatialStereoDepthGlyph(
    tint: Color,
    size: Dp = 16.dp,
    active: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val solidColor = tint.copy(alpha = if (active) 0.98f else 0.90f)
        val smallCorner = CornerRadius(w * 0.035f)
        val centerCorner = CornerRadius(w * 0.052f)

        // 4 smaller outer tiles symmetrically surrounding the center tile
        drawRoundRect(
            color = solidColor,
            topLeft = Offset(w * 0.38f, h * 0.04f),
            size = Size(w * 0.24f, h * 0.155f),
            cornerRadius = smallCorner,
        )
        drawRoundRect(
            color = solidColor,
            topLeft = Offset(w * 0.38f, h * 0.805f),
            size = Size(w * 0.24f, h * 0.155f),
            cornerRadius = smallCorner,
        )
        drawRoundRect(
            color = solidColor,
            topLeft = Offset(w * 0.04f, h * 0.38f),
            size = Size(w * 0.155f, h * 0.24f),
            cornerRadius = smallCorner,
        )
        drawRoundRect(
            color = solidColor,
            topLeft = Offset(w * 0.805f, h * 0.38f),
            size = Size(w * 0.155f, h * 0.24f),
            cornerRadius = smallCorner,
        )

        // Single clean enlarged center hero tile
        drawRoundRect(
            color = solidColor,
            topLeft = Offset(w * 0.285f, h * 0.285f),
            size = Size(w * 0.43f, h * 0.43f),
            cornerRadius = centerCorner,
        )
    }
}

/**
 * 3-course staggered brick wall icon (`有限墙模式`), matching Desktop Folia's Lucide `brick-wall` icon.
 */
@Composable
fun SpatialFiniteWallGlyph(
    tint: Color,
    size: Dp = 16.5.dp,
    active: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokePx = (w * 0.088f).coerceIn(1.25.dp.toPx(), 1.9.dp.toPx())
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val col = tint.copy(alpha = if (active) 0.98f else 0.88f)
        val left = w * 0.10f
        val top = h * 0.12f
        val rectW = w * 0.80f
        val rectH = h * 0.76f
        val row1Y = top + rectH / 3f
        val row2Y = top + rectH * 2f / 3f
        val corner = CornerRadius(w * 0.13f, w * 0.13f)

        drawRoundRect(
            color = col,
            topLeft = Offset(left, top),
            size = Size(rectW, rectH),
            cornerRadius = corner,
            style = stroke,
        )
        // 2 horizontal mortar lines
        drawLine(col, Offset(left, row1Y), Offset(left + rectW, row1Y), strokePx)
        drawLine(col, Offset(left, row2Y), Offset(left + rectW, row2Y), strokePx)
        // Top & bottom courses: joints at ~28% and ~72% (3 bricks each)
        val xLeft = left + rectW * 0.28f
        val xRight = left + rectW * 0.72f
        drawLine(col, Offset(xLeft, top), Offset(xLeft, row1Y), strokePx)
        drawLine(col, Offset(xRight, top), Offset(xRight, row1Y), strokePx)
        drawLine(col, Offset(xLeft, row2Y), Offset(xLeft, top + rectH), strokePx)
        drawLine(col, Offset(xRight, row2Y), Offset(xRight, top + rectH), strokePx)
        // Middle course: 1 center joint at 50% (2 staggered bricks)
        val xMid = left + rectW * 0.50f
        drawLine(col, Offset(xMid, row1Y), Offset(xMid, row2Y), strokePx)
    }
}

/**
 * Clean minimal `+` glyph for the top-bar "添加更多音源" action button.
 */
@Composable
fun AddSourcePlusGlyph(
    tint: Color,
    size: Dp = 13.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val arm = w * 0.34f
        val strokePx = (w * 0.135f).coerceIn(1.3.dp.toPx(), 1.9.dp.toPx())
        drawLine(tint, Offset(cx - arm, cy), Offset(cx + arm, cy), strokePx, cap = StrokeCap.Round)
        drawLine(tint, Offset(cx, cy - arm), Offset(cx, cy + arm), strokePx, cap = StrokeCap.Round)
    }
}

/**
 * 3×3 nine-grid poster focus tint icon (`海报聚焦叠色`):
 * 8 opaque darker charcoal/slate outer tiles surrounding 1 opaque brighter grey center tile
 * (zero semi-transparency on outer tiles, zero white inner-glow stroke on center tile).
 */
@Composable
fun SpatialPosterFocusTintGlyph(
    tint: Color,
    size: Dp = 16.dp,
    active: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cellW = w * 0.256f
        val cellH = h * 0.256f
        val coords = floatArrayOf(0.06f, 0.372f, 0.684f)
        val corner = CornerRadius((w * 0.018f).coerceAtLeast(0.4f))
        val lum = 0.2126f * tint.red + 0.7152f * tint.green + 0.0722f * tint.blue
        val onLightSurface = lum < 0.45f
        val outerColor = if (onLightSurface) {
            if (active) Color(0xFF284778) else Color(0xFF434D5E)
        } else {
            if (active) Color(0xFF43536B) else Color(0xFF4D5565)
        }
        val centerColor = if (onLightSurface) {
            if (active) Color(0xFF7FA6E6) else Color(0xFF9AA6B8)
        } else {
            if (active) Color(0xFFD8E6FA) else Color(0xFFD0D8E5)
        }

        for (r in 0..2) {
            for (c in 0..2) {
                if (r == 1 && c == 1) continue
                drawRoundRect(
                    color = outerColor,
                    topLeft = Offset(w * coords[c], h * coords[r]),
                    size = Size(cellW, cellH),
                    cornerRadius = corner,
                )
            }
        }

        drawRoundRect(
            color = centerColor,
            topLeft = Offset(w * coords[1], h * coords[1]),
            size = Size(cellW, cellH),
            cornerRadius = corner,
        )
    }
}

/**
 * 13-tile diamond/plus halftone grid for edge fade (`边缘渐隐`):
 * 3×3 core plus 4 cardinal tips (13 equal-pitch slots total), all drawn with ONE identical solid grey
 * color (`alpha` unchanged across every tile) while expressing inward-to-outward fade cleanly via
 * crisp halftone dot-matrix sizing so every single dot stays razor-sharp at 16–18.dp.
 */
@Composable
fun SpatialEdgeFadeGlyph(
    tint: Color,
    size: Dp = 17.dp,
    active: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val pitch = w * 0.194f
        val fullTile = w * 0.168f
        val solidGrey = tint.copy(alpha = if (active) 0.96f else 0.90f)

        for (dr in -2..2) {
            for (dc in -2..2) {
                val adr = kotlin.math.abs(dr)
                val adc = kotlin.math.abs(dc)
                val manhattan = adr + adc
                if (!((adr <= 1 && adc <= 1) || manhattan == 2)) continue

                val dotSide = when {
                    manhattan == 0 -> fullTile               // 100% solid core
                    manhattan == 1 -> fullTile * 0.78f       // dense inner ring
                    adr == 1 && adc == 1 -> fullTile * 0.54f // medium diagonal corners
                    else -> fullTile * 0.34f                 // crisp outer tips
                }
                val corner = CornerRadius((dotSide * 0.16f).coerceAtLeast(0.35f))
                drawRoundRect(
                    color = solidGrey,
                    topLeft = Offset(cx + dc * pitch - dotSide * 0.5f, cy + dr * pitch - dotSide * 0.5f),
                    size = Size(dotSide, dotSide),
                    cornerRadius = corner,
                )
            }
        }
    }
}

/**
 * Geometric theme toggle icon: crisp Sun when `isDark == true` (switch to light),
 * sleek Crescent Moon + 4-point star dot when `isDark == false` (switch to dark).
 */
@Composable
fun ThemeSunMoonGlyph(
    isDark: Boolean,
    tint: Color,
    size: Dp = 16.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val minDim = this.size.minDimension

        if (isDark) {
            val coreR = minDim * 0.20f
            val rayStart = minDim * 0.32f
            val rayEnd = minDim * 0.44f
            val coreStrokeW = 1.4.dp.toPx()
            val rayStrokeW = 1.25.dp.toPx()
            drawCircle(
                color = tint,
                radius = coreR,
                center = Offset(cx, cy),
                style = Stroke(width = coreStrokeW, cap = StrokeCap.Round),
            )
            for (i in 0 until 8) {
                val rad = i * (kotlin.math.PI / 4.0)
                val cos = kotlin.math.cos(rad).toFloat()
                val sin = kotlin.math.sin(rad).toFloat()
                drawLine(
                    color = tint,
                    start = Offset(cx + cos * rayStart, cy + sin * rayStart),
                    end = Offset(cx + cos * rayEnd, cy + sin * rayEnd),
                    strokeWidth = rayStrokeW,
                    cap = StrokeCap.Round,
                )
            }
        } else {
            val moonCircle = Path().apply {
                addOval(
                    androidx.compose.ui.geometry.Rect(
                        left = w * 0.12f,
                        top = h * 0.17f,
                        right = w * 0.82f,
                        bottom = h * 0.87f,
                    ),
                )
            }
            val cutoutCircle = Path().apply {
                addOval(
                    androidx.compose.ui.geometry.Rect(
                        left = w * 0.32f,
                        top = h * 0.06f,
                        right = w * 0.94f,
                        bottom = h * 0.68f,
                    ),
                )
            }
            val crescent = Path().apply {
                op(moonCircle, cutoutCircle, PathOperation.Difference)
            }
            drawPath(path = crescent, color = tint)

            val sx = w * 0.77f
            val sy = h * 0.23f
            val rOuter = minDim * 0.105f
            val rInner = minDim * 0.036f
            val star = Path().apply {
                moveTo(sx, sy - rOuter)
                lineTo(sx + rInner, sy - rInner)
                lineTo(sx + rOuter, sy)
                lineTo(sx + rInner, sy + rInner)
                lineTo(sx, sy + rOuter)
                lineTo(sx - rInner, sy + rInner)
                lineTo(sx - rOuter, sy)
                lineTo(sx - rInner, sy - rInner)
                close()
            }
            drawPath(path = star, color = tint)
        }
    }
}

/**
 * Minimal downward chevron glyph for collapsing floating menus & popovers (no text label needed).
 */
@Composable
fun CollapseChevronDownGlyph(
    tint: Color,
    size: Dp = 14.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.22f, h * 0.36f)
            lineTo(w * 0.50f, h * 0.66f)
            lineTo(w * 0.78f, h * 0.36f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(
                width = w * 0.125f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

/**
 * Minimal crisp 4-point sparkle glyph used for AI Theme generation controls and settings tab.
 */
@Composable
fun AiSparkleGlyph(
    tint: Color,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.44f
        val cy = h * 0.54f
        val outerR = minOf(w, h) * 0.36f
        val innerR = outerR * 0.28f
        val mainStar = Path().apply {
            moveTo(cx, cy - outerR)
            quadraticTo(cx + innerR * 0.5f, cy - innerR * 0.5f, cx + outerR, cy)
            quadraticTo(cx + innerR * 0.5f, cy + innerR * 0.5f, cx, cy + outerR)
            quadraticTo(cx - innerR * 0.5f, cy + innerR * 0.5f, cx - outerR, cy)
            quadraticTo(cx - innerR * 0.5f, cy - innerR * 0.5f, cx, cy - outerR)
            close()
        }
        drawPath(path = mainStar, color = tint)

        val sx = w * 0.78f
        val sy = h * 0.24f
        val sr = minOf(w, h) * 0.15f
        val si = sr * 0.30f
        val accentStar = Path().apply {
            moveTo(sx, sy - sr)
            quadraticTo(sx + si * 0.5f, sy - si * 0.5f, sx + sr, sy)
            quadraticTo(sx + si * 0.5f, sy + si * 0.5f, sx, sy + sr)
            quadraticTo(sx - si * 0.5f, sy + si * 0.5f, sx - sr, sy)
            quadraticTo(sx - si * 0.5f, sy - si * 0.5f, sx, sy - sr)
            close()
        }
        drawPath(path = accentStar, color = tint.copy(alpha = 0.85f))
    }
}

/**
 * Minimal crisp right-pointing chevron matching [SimpleChevronLeftGlyph].
 */
@Composable
fun SimpleChevronRightGlyph(
    tint: Color,
    size: Dp = 14.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.125f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(w * 0.36f, h * 0.18f)
            lineTo(w * 0.70f, h * 0.50f)
            lineTo(w * 0.36f, h * 0.82f)
        }
        drawPath(path, color = tint, style = stroke)
    }
}

/**
 * Three-rail horizontal audio equalizer / FX sliders glyph matching Desktop Folia's `音频效果器` tile.
 */
@Composable
fun AudioSlidersGlyph(
    tint: Color,
    size: Dp = 16.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = (minOf(w, h) * 0.095f).coerceAtLeast(1.3f)
        val knobR = minOf(w, h) * 0.105f
        val rows = listOf(
            0.25f to 0.34f,
            0.50f to 0.68f,
            0.75f to 0.44f,
        )
        for ((yFrac, knobXFrac) in rows) {
            val y = h * yFrac
            val kx = w * knobXFrac
            drawLine(
                color = tint,
                start = Offset(w * 0.14f, y),
                end = Offset((kx - knobR * 1.15f).coerceAtLeast(w * 0.14f), y),
                strokeWidth = sw,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = tint,
                start = Offset((kx + knobR * 1.15f).coerceAtMost(w * 0.86f), y),
                end = Offset(w * 0.86f, y),
                strokeWidth = sw,
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = tint,
                radius = knobR,
                center = Offset(kx, y),
                style = Stroke(width = sw),
            )
        }
    }
}

/**
 * Minimalist geometric palette glyph for theme & color swatch panel entry.
 */
@Composable
fun PaletteSwatchGlyph(
    tint: Color,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = (minOf(w, h) * 0.095f).coerceAtLeast(1.3f)
        drawCircle(
            color = tint,
            radius = minOf(w, h) * 0.38f,
            center = Offset(w * 0.50f, h * 0.50f),
            style = Stroke(width = sw),
        )
        val dotR = minOf(w, h) * 0.072f
        drawCircle(color = tint, radius = dotR, center = Offset(w * 0.37f, h * 0.40f))
        drawCircle(color = tint, radius = dotR, center = Offset(w * 0.56f, h * 0.34f))
        drawCircle(color = tint, radius = dotR, center = Offset(w * 0.65f, h * 0.52f))
        drawCircle(color = tint, radius = dotR, center = Offset(w * 0.42f, h * 0.62f))
    }
}

/**
 * Minimalist rounded die glyph (3 diagonal pips) representing "每首随机" per-track random visualizer.
 */
@Composable
fun RandomDiceGlyph(
    tint: Color,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = (minOf(w, h) * 0.095f).coerceAtLeast(1.3f)
        val pad = minOf(w, h) * 0.16f
        val corner = CornerRadius(minOf(w, h) * 0.18f, minOf(w, h) * 0.18f)
        drawRoundRect(
            color = tint,
            topLeft = Offset(pad, pad),
            size = Size(w - pad * 2f, h - pad * 2f),
            cornerRadius = corner,
            style = Stroke(width = sw),
        )
        val pipR = minOf(w, h) * 0.072f
        drawCircle(color = tint, radius = pipR, center = Offset(w * 0.34f, h * 0.34f))
        drawCircle(color = tint, radius = pipR, center = Offset(w * 0.50f, h * 0.50f))
        drawCircle(color = tint, radius = pipR, center = Offset(w * 0.66f, h * 0.66f))
    }
}

/**
 * Minimal counter-clockwise reset arrow glyph (`↺`) for Audio FX preset reset.
 */
@Composable
fun ResetUndoGlyph(
    tint: Color,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = (minOf(w, h) * 0.10f).coerceAtLeast(1.3f)
        val inset = minOf(w, h) * 0.18f
        drawArc(
            color = tint,
            startAngle = -145f,
            sweepAngle = 295f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(w - inset * 2f, h - inset * 2f),
            style = Stroke(width = sw, cap = StrokeCap.Round),
        )
        // Arrowhead at top-left end of arc
        val head = Path().apply {
            moveTo(w * 0.21f, h * 0.19f)
            lineTo(w * 0.21f, h * 0.42f)
            lineTo(w * 0.43f, h * 0.38f)
        }
        drawPath(
            path = head,
            color = tint,
            style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/**
 * Minimal crisp close cross (`✕`) glyph for floating windows & popovers.
 */
@Composable
fun CloseCrossGlyph(
    tint: Color,
    size: Dp = 14.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = (minOf(w, h) * 0.115f).coerceAtLeast(1.4f)
        val pad = minOf(w, h) * 0.24f
        drawLine(
            color = tint,
            start = Offset(pad, pad),
            end = Offset(w - pad, h - pad),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(w - pad, pad),
            end = Offset(pad, h - pad),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Stacked 3-layer diamond icon matching Desktop Lucide `Layers` for `可读性叠色` (Readability Overlay).
 */
@Composable
fun ReadabilityOverlayLayersGlyph(
    tint: Color,
    size: Dp = 14.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = (minOf(w, h) * 0.095f).coerceAtLeast(1.25f)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Top diamond
        val topLayer = Path().apply {
            moveTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.88f, h * 0.34f)
            lineTo(w * 0.50f, h * 0.54f)
            lineTo(w * 0.12f, h * 0.34f)
            close()
        }
        drawPath(path = topLayer, color = tint, style = stroke)

        // Middle chevron
        val midLayer = Path().apply {
            moveTo(w * 0.12f, h * 0.53f)
            lineTo(w * 0.50f, h * 0.73f)
            lineTo(w * 0.88f, h * 0.53f)
        }
        drawPath(path = midLayer, color = tint, style = stroke)

        // Bottom chevron
        val botLayer = Path().apply {
            moveTo(w * 0.12f, h * 0.71f)
            lineTo(w * 0.50f, h * 0.91f)
            lineTo(w * 0.88f, h * 0.71f)
        }
        drawPath(path = botLayer, color = tint, style = stroke)
    }
}

/**
 * Crisp GitHub Octocat mark silhouette (24×24 canonical path normalized to [size]).
 */
@Composable
fun GitHubMarkGlyph(
    tint: Color,
    size: Dp = 16.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val sx = this.size.width / 24f
        val sy = this.size.height / 24f
        fun px(x: Float) = x * sx
        fun py(y: Float) = y * sy
        val path = Path().apply {
            moveTo(px(12f), py(2.0f))
            cubicTo(px(6.477f), py(2.0f), px(2.0f), py(6.484f), px(2.0f), py(12.017f))
            cubicTo(px(2.0f), py(16.442f), px(4.865f), py(20.197f), px(8.839f), py(21.522f))
            cubicTo(px(9.339f), py(21.613f), px(9.521f), py(21.305f), px(9.521f), py(21.041f))
            cubicTo(px(9.521f), py(20.803f), px(9.512f), py(20.014f), px(9.508f), py(19.177f))
            cubicTo(px(6.726f), py(19.782f), px(6.139f), py(17.997f), px(6.139f), py(17.997f))
            cubicTo(px(5.684f), py(16.840f), px(5.029f), py(16.533f), px(5.029f), py(16.533f))
            cubicTo(px(4.121f), py(15.912f), px(5.098f), py(15.925f), px(5.098f), py(15.925f))
            cubicTo(px(6.101f), py(15.995f), px(6.629f), py(16.957f), px(6.629f), py(16.957f))
            cubicTo(px(7.521f), py(18.487f), px(8.970f), py(18.045f), px(9.541f), py(17.789f))
            cubicTo(px(9.631f), py(17.142f), px(9.889f), py(16.701f), px(10.175f), py(16.451f))
            cubicTo(px(7.954f), py(16.198f), px(5.620f), py(15.339f), px(5.620f), py(11.500f))
            cubicTo(px(5.620f), py(10.406f), px(6.010f), py(9.512f), px(6.649f), py(8.811f))
            cubicTo(px(6.546f), py(8.558f), px(6.203f), py(7.539f), px(6.747f), py(6.161f))
            cubicTo(px(6.747f), py(6.161f), px(7.586f), py(5.892f), px(9.497f), py(7.188f))
            cubicTo(px(10.295f), py(6.966f), px(11.150f), py(6.855f), px(12.000f), py(6.851f))
            cubicTo(px(12.850f), py(6.855f), px(13.705f), py(6.966f), px(14.505f), py(7.188f))
            cubicTo(px(16.414f), py(5.892f), px(17.251f), py(6.161f), px(17.251f), py(6.161f))
            cubicTo(px(17.797f), py(7.539f), px(17.454f), py(8.558f), px(17.351f), py(8.811f))
            cubicTo(px(17.991f), py(9.512f), px(18.378f), py(10.406f), px(18.378f), py(11.500f))
            cubicTo(px(18.378f), py(15.349f), px(16.040f), py(16.195f), px(13.813f), py(16.443f))
            cubicTo(px(14.172f), py(16.753f), px(14.492f), py(17.365f), px(14.492f), py(18.301f))
            cubicTo(px(14.492f), py(19.643f), px(14.480f), py(20.725f), px(14.480f), py(21.041f))
            cubicTo(px(14.480f), py(21.308f), px(14.660f), py(21.619f), px(15.168f), py(21.521f))
            cubicTo(px(19.138f), py(20.194f), px(22.0f), py(16.441f), px(22.0f), py(12.017f))
            cubicTo(px(22.0f), py(6.484f), px(17.523f), py(2.0f), px(12.0f), py(2.0f))
            close()
        }
        drawPath(path = path, color = tint)
    }
}



