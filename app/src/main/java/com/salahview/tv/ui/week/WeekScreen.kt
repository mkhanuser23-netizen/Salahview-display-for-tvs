package com.salahview.tv.ui.week

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salahview.core.format.Formats
import com.salahview.core.prayer.Prayer
import com.salahview.core.schedule.ScheduleEngine
import com.salahview.core.settings.SalahSettings
import com.salahview.tv.R
import com.salahview.tv.ui.Labels
import com.salahview.tv.ui.components.BrandMark
import com.salahview.tv.ui.components.GeometricBackground
import com.salahview.tv.ui.components.T
import com.salahview.tv.ui.theme.LocalPalette
import com.salahview.tv.ui.theme.LocalUi
import java.time.DayOfWeek
import java.time.LocalDate

/** Prayer times for the next 7 days, one row per day. LEFT/RIGHT page by week, BACK closes. */
@Composable
fun WeekScreen(settings: SalahSettings, today: LocalDate, onBack: () -> Unit) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    BackHandler(onBack = onBack)
    val engine = remember(settings) { ScheduleEngine(settings) }
    var week by remember { mutableIntStateOf(0) }
    val days = remember(engine, today, week) { (0 until 7).map { engine.day(today.plusDays(week * 7L + it)) } }
    val focus = remember { FocusRequester() }
    val forward = if (ui.isRtl) Key.DirectionLeft else Key.DirectionRight
    val back = if (ui.isRtl) Key.DirectionRight else Key.DirectionLeft
    val prayers = Prayer.entries

    Box(
        Modifier.fillMaxSize().focusRequester(focus).focusable().onKeyEvent { e ->
            if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
            when (e.key) {
                forward -> { week = (week + 1).coerceAtMost(MAX_WEEKS); true }
                back -> { week = (week - 1).coerceAtLeast(0); true }
                else -> false
            }
        },
    ) {
        GeometricBackground(p, Offset.Zero, showPattern = true, patternAlpha = 0.04f)
        Column(Modifier.fillMaxSize().padding(horizontal = 44.dp, vertical = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandMark(30.dp)
                Spacer(Modifier.width(12.dp))
                T(stringResource(R.string.week_title), size = 26.sp, weight = FontWeight.Light, maxLines = 1)
                Spacer(Modifier.width(16.dp))
                T(Labels.gregorianShort(days.first().date, ui) + " – " + Labels.gregorian(days.last().date, ui),
                    size = 15.sp, color = p.gold, maxLines = 1)
                Spacer(Modifier.weight(1f))
                T(stringResource(R.string.week_hint), size = 12.sp, color = p.textFaint, maxLines = 1)
            }
            Spacer(Modifier.height(10.dp))
            Column(
                Modifier.fillMaxSize().background(p.surface, RoundedCornerShape(18.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // Header row: prayer names
                Row(Modifier.fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.weight(DAY_WEIGHT))
                    prayers.forEach { pr ->
                        T(Labels.prayer(pr), size = 16.sp, color = if (pr == Prayer.SUNRISE) p.textFaint else p.gold,
                            maxLines = 1, align = TextAlign.Center, modifier = Modifier.weight(1f))
                    }
                }
                days.forEach { d ->
                    val isToday = d.date == today
                    val friday = d.date.dayOfWeek == DayOfWeek.FRIDAY
                    Row(
                        Modifier.fillMaxWidth().weight(1f)
                            .background(if (isToday) p.gold.copy(alpha = 0.16f) else p.text.copy(alpha = 0.03f), RoundedCornerShape(10.dp))
                            .then(if (isToday) Modifier.border(1.5.dp, p.gold, RoundedCornerShape(10.dp)) else Modifier)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(DAY_WEIGHT).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                            val name = if (isToday) stringResource(R.string.cal_today) + " · " + Labels.weekday(d.date, ui) else Labels.weekday(d.date, ui)
                            T(name, size = if (ui.isRtl) 17.sp else 18.sp, color = if (isToday || friday) p.gold else p.text, maxLines = 1,
                                weight = if (isToday) FontWeight.SemiBold else FontWeight.Normal, lineHeight = if (ui.isRtl) 20.sp else 24.sp)
                            val hm = if (ui.isUrdu) d.hijri.monthInfo.urdu else if (ui.isRtl) d.hijri.monthInfo.arabic else d.hijri.monthInfo.english
                            T(Labels.gregorianShort(d.date, ui) + "  ·  " + Formats.digits("${d.hijri.day} $hm", ui.numerals),
                                size = if (ui.isRtl) 10.sp else 11.sp, color = p.textFaint, maxLines = 1, lineHeight = if (ui.isRtl) 13.sp else 15.sp)
                        }
                        prayers.forEach { pr -> TimeCell(d, pr) }
                    }
                }
            }
        }
    }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
}

@Composable
private fun RowScope.TimeCell(d: com.salahview.core.schedule.DaySchedule, pr: Prayer) {
    val zone = d.zone
    val p = LocalPalette.current
    val ui = LocalUi.current
    val event = d.event(pr)
    val jumuah = event?.isJumuah == true
    val time = if (jumuah) event!!.jumuahTimes.first() else d.times[pr]
    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        T(Labels.time(time, zone, ui), size = 21.sp, family = ui.numberFont, maxLines = 1,
            color = if (pr == Prayer.SUNRISE) p.textDim else p.text, align = TextAlign.Center)
        if (jumuah) T(Labels.prayer(pr, true), size = 11.sp, color = p.gold, maxLines = 1, align = TextAlign.Center)
    }
}

private const val DAY_WEIGHT = 1.9f
private const val MAX_WEEKS = 4
