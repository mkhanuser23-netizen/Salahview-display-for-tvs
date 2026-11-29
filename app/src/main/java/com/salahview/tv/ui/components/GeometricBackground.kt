package com.salahview.tv.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.salahview.tv.ui.theme.Palette

/**
 * Deep gradient with a faint eight-pointed-star lattice (after traditional girih / zellige
 * tiling) and a vignette. The lattice path is built once per size; [drift] translates it by
 * a few dp over many minutes for burn-in protection without redrawing anything else.
 */
@Composable
fun GeometricBackground(
    palette: Palette,
    drift: Offset,
    showPattern: Boolean,
    patternAlpha: Float = 0.055f,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .fillMaxSize()
            .drawWithCache {
                val cell = 64.dp.toPx()
                val r = cell * 0.36f
                val lattice = Path()
                val cols = (size.width / cell).toInt() + 3
                val rows = (size.height / cell).toInt() + 3
                for (i in -1 until cols) for (j in -1 until rows) {
                    val c = Offset(i * cell, j * cell)
                    lattice.addPath(starPath(c, r))
                    // Connect neighbouring stars with the short bridges typical of the pattern.
                    lattice.moveTo(c.x + r * 0.77f, c.y)
                    lattice.lineTo(c.x + cell - r * 0.77f, c.y)
                    lattice.moveTo(c.x, c.y + r * 0.77f)
                    lattice.lineTo(c.x, c.y + cell - r * 0.77f)
                }
                val bg = Brush.verticalGradient(listOf(palette.bgTop, palette.bgBottom))
                val glow = Brush.radialGradient(
                    listOf(palette.glow.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(size.width * 0.72f, size.height * 0.36f),
                    radius = size.width * 0.55f,
                )
                val vignette = Brush.radialGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)),
                    center = Offset(size.width / 2, size.height / 2),
                    radius = size.width * 0.75f,
                )
                val stroke = Stroke(0.7.dp.toPx())
                val patternColor = palette.pattern.copy(alpha = patternAlpha)
                onDrawBehind {
                    drawRect(bg)
                    drawRect(glow)
                    if (showPattern) {
                        translate(drift.x.dp.toPx() - cell, drift.y.dp.toPx() - cell) {
                            drawPath(lattice, patternColor, style = stroke)
                        }
                    }
                    drawRect(vignette)
                }
            },
    )
}
