package com.salahview.tv.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.unit.Dp
import com.salahview.tv.ui.theme.LocalPalette

/**
 * The SalahView mark (1.4): an arched window with a crescent and five prayer dots.
 * Same geometry as tools/generate_brand_assets.py (108-unit viewport, cropped to the mark).
 */
@Composable
fun BrandMark(size: Dp, modifier: Modifier = Modifier, color: Color = LocalPalette.current.gold) {
    Canvas(modifier.size(size)) {
        // The mark spans x 35..73, y 23..81 in the viewport; fit its height.
        val k = this.size.height / 58f
        val ox = (this.size.width - 38f * k) / 2f - 35f * k
        val oy = -23f * k
        fun x(v: Float) = ox + v * k
        fun y(v: Float) = oy + v * k
        val arch = Path().apply {
            fillType = PathFillType.EvenOdd
            moveTo(x(35f), y(81f)); lineTo(x(35f), y(53f))
            cubicTo(x(35f), y(40f), x(45f), y(31f), x(54f), y(23f))
            cubicTo(x(63f), y(31f), x(73f), y(40f), x(73f), y(53f))
            lineTo(x(73f), y(81f)); close()
            moveTo(x(39.5f), y(81f)); lineTo(x(39.5f), y(53.5f))
            cubicTo(x(39.5f), y(43f), x(47f), y(35.5f), x(54f), y(29f))
            cubicTo(x(61f), y(35.5f), x(68.5f), y(43f), x(68.5f), y(53.5f))
            lineTo(x(68.5f), y(81f)); close()
        }
        drawPath(arch, color)
        val r = 9.5f * k
        val c = Offset(x(54f), y(50f))
        val crescent = Path().apply {
            fillType = PathFillType.EvenOdd
            addOval(androidx.compose.ui.geometry.Rect(c, r))
            addOval(androidx.compose.ui.geometry.Rect(Offset(c.x + r * 0.42f, c.y), r * 0.82f))
        }
        drawPath(crescent, color)
        listOf(Triple(43f, 71.5f, 1.9f), Triple(48.5f, 69.3f, 1.9f), Triple(54f, 68.5f, 2.9f), Triple(59.5f, 69.3f, 1.9f), Triple(65f, 71.5f, 1.9f))
            .forEach { (dx, dy, dr) -> drawCircle(color, dr * k, Offset(x(dx), y(dy))) }
    }
}
