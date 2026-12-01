package com.salahview.tv.ui.dashboard

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.salahview.core.prayer.Prayer
import com.salahview.core.state.DisplayState
import com.salahview.core.state.TargetKind
import com.salahview.tv.R
import com.salahview.tv.ui.Labels
import com.salahview.tv.ui.components.T
import com.salahview.tv.ui.theme.Fonts
import com.salahview.tv.ui.theme.LocalPalette
import com.salahview.tv.ui.theme.LocalUi
import java.time.Instant

internal data class Cell(
    val title: String,
    val secondary: String?,
    val secondaryArabic: Boolean,
    val time: Instant,
    val sub: String?,
    val isCurrent: Boolean,
    val isNext: Boolean,
    val isPast: Boolean,
    val muted: Boolean = false,
    val zone: java.time.ZoneId,
    val iqamah: String? = null,
    val prayer: Prayer? = null,
)

/** The day's complete timetable: adhan large, iqamah beneath, current and next marked. */
@Composable
fun Timetable(s: DisplayState, showIqamah: Boolean, modifier: Modifier = Modifier, height: Dp = 96.dp) {
    val p = LocalPalette.current
    val cells = timetableCells(s, showIqamah)
    Row(
        modifier.fillMaxWidth().height(height).background(p.surface, RoundedCornerShape(18.dp)),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        cells.forEach { c -> TimetableCell(c, Modifier.weight(1f)) }
    }
}

/** The day's rows (Imsak in Ramadan, five prayers + sunrise), shared by every list style. */
@Composable
internal fun timetableCells(s: DisplayState, showIqamah: Boolean): List<Cell> {
    val ui = LocalUi.current
    val zone = s.today.zone
    val day = s.today
    val nextPrayer = when (s.target.kind) {
        TargetKind.IQAMAH -> null
        TargetKind.SUNRISE -> Prayer.SUNRISE
        else -> s.target.prayer.takeIf { !s.target.isTomorrow }
    }
    val cells = buildList {
        if (s.ramadan != null && day.isRamadan) {
            add(
                Cell(stringResource(R.string.imsak), if (ui.bilingual) (if (ui.isRtl) "Imsak" else "الإمساك") else null, !ui.isRtl,
                    day.imsak, null, isCurrent = false, isNext = false, isPast = s.now.isAfter(day.imsak), muted = true, zone = zone),
            )
        }
        for (prayer in Prayer.entries) {
            val event = day.event(prayer)
            val jumuah = event?.isJumuah == true
            val time = day.times[prayer]
            val sub: String? = when {
                prayer == Prayer.SUNRISE -> null
                jumuah -> event!!.jumuahTimes.joinToString(" · ") { Labels.time(it, zone, ui) }
                showIqamah && event?.iqamah != null -> stringResource(R.string.iqamah) + " " + Labels.time(event.iqamah!!, zone, ui)
                else -> null
            }
            val isCurrent = s.currentPrayer == prayer && prayer.isSalah
            add(
                Cell(
                    title = Labels.prayer(prayer, jumuah),
                    secondary = if (ui.bilingual) Labels.secondary(prayer, ui, jumuah) else null,
                    secondaryArabic = !ui.isRtl,
                    time = time,
                    sub = sub,
                    isCurrent = isCurrent,
                    isNext = nextPrayer == prayer,
                    isPast = !isCurrent && !s.now.isBefore(time) && nextPrayer != prayer,
                    muted = prayer == Prayer.SUNRISE,
                    zone = zone,
                    iqamah = when {
                        prayer == Prayer.SUNRISE -> null
                        jumuah -> event!!.jumuahTimes.joinToString(" · ") { Labels.time(it, zone, ui) }
                        showIqamah && event?.iqamah != null -> Labels.time(event.iqamah!!, zone, ui)
                        else -> null
                    },
                    prayer = prayer,
                ),
            )
        }
    }
    return cells
}

@Composable
private fun TimetableCell(c: Cell, modifier: Modifier) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    val motion = if (ui.motion) 1200 else 0
    val bg by animateColorAsState(if (c.isCurrent) p.highlight else Color.Transparent, tween(motion), label = "cellBg")
    val timeColor by animateColorAsState(
        when {
            c.isNext -> p.gold
            c.isCurrent -> p.text
            c.muted -> p.textDim
            else -> p.text
        },
        tween(motion), label = "cellTime",
    )
    val goldLine = p.gold
    Box(
        modifier
            .fillMaxHeight()
            .padding(horizontal = 3.dp, vertical = 4.dp)
            .background(bg, RoundedCornerShape(14.dp))
            .drawBehind {
                if (c.isCurrent || c.isNext) {
                    val w = size.width * 0.36f
                    drawLine(
                        if (c.isCurrent) goldLine else goldLine.copy(alpha = 0.45f),
                        Offset((size.width - w) / 2, 1.dp.toPx()), Offset((size.width + w) / 2, 1.dp.toPx()),
                        strokeWidth = 2.dp.toPx(),
                    )
                }
            }
            .alpha(if (c.isPast) 0.5f else 1f),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                T(
                    if (ui.isRtl) c.title else c.title.uppercase(),
                    size = if (ui.isRtl) 14.sp else 12.sp,
                    color = if (c.isCurrent || c.isNext) p.text else p.textDim,
                    weight = FontWeight.Medium,
                    letterSpacing = if (ui.isRtl) 0.sp else 0.16.em,
                    maxLines = 1,
                )
                if (c.secondary != null) {
                    Spacer(Modifier.padding(start = 6.dp))
                    T(
                        c.secondary,
                        size = if (c.secondaryArabic) 15.sp else 10.sp,
                        family = if (c.secondaryArabic) Fonts.AmiriQuran else Fonts.Outfit,
                        color = p.goldSoft, maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            T(
                Labels.time(c.time, c.zone, ui),
                size = 29.sp, color = timeColor, family = ui.numberFont, weight = FontWeight.Light, features = "tnum", maxLines = 1,
            )
            run {
                T(c.sub ?: " ", size = 11.sp, color = p.textFaint, maxLines = 1, modifier = Modifier.padding(top = 1.dp).fillMaxWidth(0.95f),
                    align = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}

