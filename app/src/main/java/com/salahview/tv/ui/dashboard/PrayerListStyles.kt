package com.salahview.tv.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.salahview.core.settings.PrayerListStyle
import com.salahview.core.state.DisplayState
import com.salahview.tv.R
import com.salahview.tv.ui.Labels
import com.salahview.tv.ui.components.T
import com.salahview.tv.ui.theme.LocalPalette
import com.salahview.tv.ui.theme.LocalUi

/** The day's prayer times in the chosen style. Every style shows adhan and iqamah. */
@Composable
fun PrayerList(s: DisplayState, style: PrayerListStyle, showIqamah: Boolean, modifier: Modifier = Modifier) {
    when (style) {
        PrayerListStyle.STRIP -> Timetable(s, showIqamah, modifier)
        PrayerListStyle.TABLE -> TableList(timetableCells(s, showIqamah), showIqamah, modifier)
        PrayerListStyle.TIMELINE -> TimelineList(timetableCells(s, showIqamah), modifier)
        PrayerListStyle.GRID -> GridList(timetableCells(s, showIqamah), modifier)
        PrayerListStyle.ARCADE -> ArcadeList(timetableCells(s, showIqamah), modifier)
    }
}

@Composable
private fun cellTitle(c: Cell): String = if (LocalUi.current.isRtl) c.title else c.title.uppercase()

/** Masjid notice board: a row of names, then an Adhan row and an Iqamah row. */
@Composable
private fun TableList(cells: List<Cell>, showIqamah: Boolean, modifier: Modifier) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    Column(
        modifier.fillMaxWidth().background(p.surface, RoundedCornerShape(14.dp)).border(1.dp, p.surfaceBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        @Composable
        fun line(label: String, labelColor: Color, value: @Composable (Cell) -> Unit) {
            Row(Modifier.fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
                T(label, size = 12.sp, color = labelColor, modifier = Modifier.width(84.dp), maxLines = 1)
                cells.forEach { c ->
                    Box(
                        Modifier.weight(1f).fillMaxHeight().padding(horizontal = 2.dp)
                            .background(if (c.isNext) p.gold.copy(alpha = 0.14f) else if (c.isCurrent) p.highlight else Color.Transparent, RoundedCornerShape(6.dp))
                            .alpha(if (c.isPast) 0.55f else 1f),
                        contentAlignment = Alignment.Center,
                    ) { value(c) }
                }
            }
        }
        line("", p.textDim) { c ->
            T(cellTitle(c), size = if (ui.isRtl) 14.sp else 12.sp, color = if (c.isNext) p.gold else p.textDim, weight = FontWeight.Medium,
                letterSpacing = if (ui.isRtl) 0.sp else 0.14.em, maxLines = 1)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.surfaceBorder))
        line(stringResource(R.string.adhan), p.textDim) { c ->
            T(Labels.time(c.time, c.zone, ui), size = 22.sp, color = if (c.isNext) p.gold else p.text, family = ui.numberFont, features = "tnum", maxLines = 1)
        }
        if (showIqamah) {
            line(stringResource(R.string.iqamah), p.goldSoft) { c ->
                T(c.iqamah ?: "—", size = if ((c.iqamah?.length ?: 0) > 8) 12.sp else 20.sp, color = p.goldSoft, family = ui.numberFont, features = "tnum", maxLines = 1)
            }
        }
    }
}

/** A line across the day with a dot per prayer; the next one glows. */
@Composable
private fun TimelineList(cells: List<Cell>, modifier: Modifier) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    val gold = p.gold
    val faint = p.textFaint
    Row(
        modifier.fillMaxWidth().height(100.dp).background(p.surface.copy(alpha = p.surface.alpha * 0.7f), RoundedCornerShape(18.dp))
            .drawBehind {
                val y = 34.dp.toPx()
                val step = size.width / cells.size
                val nextIdx = cells.indexOfFirst { it.isNext }
                val rtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
                fun xOf(i: Int) = (step * i + step / 2).let { if (rtl) size.width - it else it }
                drawLine(faint.copy(alpha = 0.5f), Offset(step / 2, y), Offset(size.width - step / 2, y), 1.5.dp.toPx())
                if (nextIdx > 0) drawLine(gold.copy(alpha = 0.7f), Offset(xOf(0), y), Offset(xOf(nextIdx), y), 2.dp.toPx())
                cells.forEachIndexed { i, c ->
                    val x = xOf(i)
                    if (c.isNext) {
                        drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = 0.55f), Color.Transparent), Offset(x, y), 18.dp.toPx()), 18.dp.toPx(), Offset(x, y))
                        drawCircle(gold, 6.dp.toPx(), Offset(x, y))
                    } else {
                        drawCircle(if (c.isPast || c.isCurrent) gold.copy(alpha = 0.7f) else faint, 4.dp.toPx(), Offset(x, y))
                    }
                }
            },
    ) {
        cells.forEach { c ->
            Column(Modifier.weight(1f).fillMaxHeight().alpha(if (c.isPast) 0.55f else 1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(6.dp))
                T(cellTitle(c), size = if (ui.isRtl) 14.sp else 11.sp, color = if (c.isNext) gold else p.textDim, weight = FontWeight.Medium,
                    letterSpacing = if (ui.isRtl) 0.sp else 0.16.em, maxLines = 1)
                Spacer(Modifier.height(24.dp))
                T(Labels.time(c.time, c.zone, ui), size = 24.sp, color = if (c.isNext) gold else p.text, family = ui.numberFont, weight = FontWeight.Light, features = "tnum", maxLines = 1)
                T(c.sub ?: " ", size = 10.sp, color = p.textFaint, maxLines = 1, align = TextAlign.Center, modifier = Modifier.fillMaxWidth(0.95f))
            }
        }
    }
}

/** Compact cards in two rows (3×2, or 4+3 in Ramadan with Imsak). */
@Composable
private fun GridList(cells: List<Cell>, modifier: Modifier) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    val perRow = (cells.size + 1) / 2
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        cells.chunked(perRow).forEach { row ->
            Row(Modifier.fillMaxWidth().height(52.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { c ->
                    Row(
                        Modifier.weight(1f).fillMaxHeight()
                            .background(if (c.isNext) p.gold.copy(alpha = 0.16f) else p.surface, RoundedCornerShape(12.dp))
                            .border(1.dp, if (c.isNext) p.gold.copy(alpha = 0.8f) else p.surfaceBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp).alpha(if (c.isPast) 0.55f else 1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            T(cellTitle(c), size = if (ui.isRtl) 14.sp else 11.sp, color = if (c.isNext) p.gold else p.textDim, weight = FontWeight.Medium,
                                letterSpacing = if (ui.isRtl) 0.sp else 0.14.em, maxLines = 1)
                            c.iqamah?.let { T(stringResource(R.string.iqamah) + " " + it, size = 10.sp, color = p.textFaint, maxLines = 1) }
                        }
                        T(Labels.time(c.time, c.zone, ui), size = 24.sp, color = if (c.isNext) p.gold else p.text, family = ui.numberFont, weight = FontWeight.Light, features = "tnum", maxLines = 1)
                    }
                }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** A row of small arches, one per prayer. */
@Composable
private fun ArcadeList(cells: List<Cell>, modifier: Modifier) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    Row(modifier.fillMaxWidth().height(104.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        cells.forEach { c ->
            val line = if (c.isNext) p.gold else p.goldSoft.copy(alpha = 0.45f)
            val fill = if (c.isNext) p.gold.copy(alpha = 0.14f) else if (c.isCurrent) p.highlight else p.surface
            Box(
                Modifier.weight(1f).fillMaxHeight().alpha(if (c.isPast) 0.55f else 1f).drawBehind {
                    val w = size.width; val h = size.height; val spring = h * 0.32f
                    val path = Path().apply {
                        moveTo(0f, h); lineTo(0f, spring)
                        quadraticTo(0f, 0f, w / 2, 0f); quadraticTo(w, 0f, w, spring)
                        lineTo(w, h); close()
                    }
                    drawPath(path, fill)
                    drawPath(path, line, style = Stroke(if (c.isNext) 2.dp.toPx() else 1.dp.toPx()))
                },
                contentAlignment = Alignment.Center,
            ) {
                Column(Modifier.padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    T(cellTitle(c), size = if (ui.isRtl) 14.sp else 11.sp, color = if (c.isNext) p.gold else p.textDim, weight = FontWeight.Medium,
                        letterSpacing = if (ui.isRtl) 0.sp else 0.14.em, maxLines = 1)
                    T(Labels.time(c.time, c.zone, ui), size = 25.sp, color = if (c.isNext) p.gold else p.text, family = ui.numberFont, weight = FontWeight.Light, features = "tnum", maxLines = 1)
                    T(c.sub ?: " ", size = 10.sp, color = p.textFaint, maxLines = 1, align = TextAlign.Center, modifier = Modifier.fillMaxWidth(0.95f))
                }
            }
        }
    }
}
