package com.salahview.tv.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/** Eight-pointed star (khatam) polygon. */
fun starPath(center: Offset, radius: Float, rotationDeg: Float = 0f): Path {
    val inner = radius * (cos(Math.toRadians(45.0)) / cos(Math.toRadians(22.5))).toFloat()
    val p = Path()
    for (k in 0 until 16) {
        val ang = Math.toRadians(-90.0 + rotationDeg + k * 22.5)
        val r = if (k % 2 == 0) radius else inner
        val x = center.x + r * cos(ang).toFloat()
        val y = center.y + r * sin(ang).toFloat()
        if (k == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    return p
}

/** Small star ornament used as a separator/bullet. */
@Composable
fun StarMark(color: Color, size: Dp = 8.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        drawPath(starPath(center, this.size.minDimension / 2f), color)
    }
}

/** Crescent glyph (Ramadan / Eid accents). */
@Composable
fun Crescent(color: Color, size: Dp = 14.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val p = Path().apply {
            fillType = PathFillType.EvenOdd
            addOval(androidx.compose.ui.geometry.Rect(center, r))
            addOval(androidx.compose.ui.geometry.Rect(Offset(center.x + r * 0.42f, center.y - r * 0.08f), r * 0.82f))
        }
        drawPath(p, color)
    }
}

/**
 * Pointed (mihrab) arch outline: straight sides rising to a two-centred pointed top.
 * [springRatio] is where the curve begins, as a fraction of height from the top.
 */
fun archPath(size: Size, springRatio: Float = 0.30f, inset: Float = 0f): Path {
    val w = size.width - inset * 2
    val h = size.height - inset * 2
    val x0 = inset
    val y0 = inset
    val spring = y0 + h * springRatio
    val p = Path()
    p.moveTo(x0, y0 + h)
    p.lineTo(x0, spring)
    p.cubicTo(x0, spring - h * springRatio * 0.62f, x0 + w * 0.30f, y0 + h * springRatio * 0.18f, x0 + w / 2f, y0)
    p.cubicTo(x0 + w * 0.70f, y0 + h * springRatio * 0.18f, x0 + w, spring - h * springRatio * 0.62f, x0 + w, spring)
    p.lineTo(x0 + w, y0 + h)
    p.close()
    return p
}

/**
 * A glassy arch panel: faint fill, hairline border, a second inner hairline for depth and
 * an optional soft glow. Contents are placed inside the arch's straight section.
 */
@Composable
fun ArchPanel(
    border: Color,
    fill: Color,
    glow: Color,
    modifier: Modifier = Modifier,
    springRatio: Float = 0.30f,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier.drawWithCache {
            val outer = archPath(size, springRatio)
            val inner = archPath(size, springRatio, inset = 7.dp.toPx())
            val glowBrush = Brush.radialGradient(
                listOf(glow, Color.Transparent),
                center = Offset(size.width / 2, size.height * 0.42f),
                radius = size.maxDimension * 0.75f,
            )
            val fillBrush = Brush.verticalGradient(listOf(fill.copy(alpha = fill.alpha * 1.6f), fill))
            onDrawBehind {
                drawPath(outer, glowBrush)
                drawPath(outer, fillBrush)
                drawPath(outer, border, style = Stroke(1.4.dp.toPx()))
                drawPath(inner, border.copy(alpha = border.alpha * 0.35f), style = Stroke(0.8.dp.toPx()))
                drawPath(starPath(Offset(size.width / 2, 0f), 5.dp.toPx()), border)
            }
        },
        content = content,
    )
}
