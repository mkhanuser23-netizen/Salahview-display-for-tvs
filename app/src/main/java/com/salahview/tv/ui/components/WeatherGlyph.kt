package com.salahview.tv.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.salahview.core.weather.WeatherCondition
import kotlin.math.cos
import kotlin.math.sin

/** Minimal line-art weather glyphs, drawn (no icon fonts or bitmaps). */
@Composable
fun WeatherGlyph(condition: WeatherCondition, isDay: Boolean, color: Color, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension
        val stroke = Stroke(width = s * 0.07f, cap = StrokeCap.Round)
        when (condition) {
            WeatherCondition.CLEAR -> if (isDay) sun(color, stroke, Offset(s / 2, s / 2), s * 0.2f) else moon(color, s)
            WeatherCondition.PARTLY_CLOUDY -> {
                if (isDay) sun(color, stroke, Offset(s * 0.35f, s * 0.35f), s * 0.14f) else moon(color, s * 0.7f)
                cloud(color, stroke, s, dy = s * 0.08f)
            }
            WeatherCondition.CLOUDY -> cloud(color, stroke, s)
            WeatherCondition.FOG, WeatherCondition.DUST -> {
                for (i in 0 until 3) {
                    val y = s * (0.35f + i * 0.17f)
                    drawLine(color, Offset(s * 0.18f + i * s * 0.04f, y), Offset(s * 0.82f - i * s * 0.04f, y), stroke.width, StrokeCap.Round)
                }
                if (condition == WeatherCondition.DUST) drawCircle(color, s * 0.04f, Offset(s * 0.8f, s * 0.22f))
            }
            WeatherCondition.DRIZZLE, WeatherCondition.RAIN -> {
                cloud(color, stroke, s, dy = -s * 0.1f)
                val n = if (condition == WeatherCondition.RAIN) 3 else 2
                for (i in 0 until n) {
                    val x = s * (0.36f + i * 0.14f)
                    drawLine(color, Offset(x, s * 0.72f), Offset(x - s * 0.05f, s * 0.88f), stroke.width, StrokeCap.Round)
                }
            }
            WeatherCondition.SNOW -> {
                cloud(color, stroke, s, dy = -s * 0.1f)
                for (i in 0 until 3) drawCircle(color, s * 0.035f, Offset(s * (0.34f + i * 0.16f), s * 0.82f))
            }
            WeatherCondition.THUNDER -> {
                cloud(color, stroke, s, dy = -s * 0.1f)
                val p = Path().apply {
                    moveTo(s * 0.52f, s * 0.62f); lineTo(s * 0.42f, s * 0.78f); lineTo(s * 0.52f, s * 0.78f); lineTo(s * 0.45f, s * 0.95f)
                }
                drawPath(p, color, style = stroke)
            }
            WeatherCondition.UNKNOWN -> drawCircle(color, s * 0.06f, Offset(s / 2, s / 2))
        }
    }
}

private fun DrawScope.sun(color: Color, stroke: Stroke, c: Offset, r: Float) {
    drawCircle(color, r, c, style = stroke)
    for (k in 0 until 8) {
        val a = Math.toRadians(k * 45.0)
        val d1 = r * 1.55f
        val d2 = r * 2.05f
        drawLine(color, Offset(c.x + d1 * cos(a).toFloat(), c.y + d1 * sin(a).toFloat()),
            Offset(c.x + d2 * cos(a).toFloat(), c.y + d2 * sin(a).toFloat()), stroke.width, StrokeCap.Round)
    }
}

private fun DrawScope.moon(color: Color, s: Float) {
    val r = s * 0.26f
    val c = Offset(s * 0.48f, s * 0.48f)
    val p = Path().apply {
        fillType = PathFillType.EvenOdd
        addOval(Rect(c, r))
        addOval(Rect(Offset(c.x + r * 0.5f, c.y - r * 0.25f), r * 0.85f))
    }
    drawPath(p, color)
}

private fun DrawScope.cloud(color: Color, stroke: Stroke, s: Float, dy: Float = 0f) {
    val p = Path().apply {
        moveTo(s * 0.26f, s * 0.70f + dy)
        cubicTo(s * 0.10f, s * 0.70f + dy, s * 0.10f, s * 0.50f + dy, s * 0.28f, s * 0.49f + dy)
        cubicTo(s * 0.30f, s * 0.32f + dy, s * 0.52f, s * 0.28f + dy, s * 0.60f, s * 0.42f + dy)
        cubicTo(s * 0.74f, s * 0.36f + dy, s * 0.90f, s * 0.48f + dy, s * 0.84f, s * 0.60f + dy)
        cubicTo(s * 0.92f, s * 0.68f + dy, s * 0.84f, s * 0.71f + dy, s * 0.76f, s * 0.70f + dy)
        close()
    }
    drawPath(p, color, style = stroke)
}
