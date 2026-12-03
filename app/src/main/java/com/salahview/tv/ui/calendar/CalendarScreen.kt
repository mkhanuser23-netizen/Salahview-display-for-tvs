package com.salahview.tv.ui.calendar

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salahview.core.calendar.DayBanner
import com.salahview.core.calendar.IslamicDays
import com.salahview.core.format.Formats
import com.salahview.core.hijri.HijriCalendar
import com.salahview.core.hijri.HijriDate
import com.salahview.core.settings.SalahSettings
import com.salahview.tv.R
import com.salahview.tv.ui.Labels
import com.salahview.tv.ui.components.BrandMark
import com.salahview.tv.ui.components.GeometricBackground
import com.salahview.tv.ui.components.T
import com.salahview.tv.ui.dashboard.dayBannerText
import com.salahview.tv.ui.theme.LocalPalette
import com.salahview.tv.ui.theme.LocalUi
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Hijri month view (with Gregorian dates) and the next special days. LEFT/RIGHT change month. */
@Composable
fun CalendarScreen(settings: SalahSettings, today: LocalDate, onBack: () -> Unit) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    BackHandler(onBack = onBack)
    val adj = settings.prayer.hijriAdjustmentDays
    val todayH = remember(today, adj) { HijriCalendar.fromGregorian(today, adj) }
    var offset by remember { mutableIntStateOf(0) }
    val (year, month) = remember(todayH, offset) {
        val idx = todayH.year * 12 + (todayH.month - 1) + offset
        idx / 12 to idx % 12 + 1
    }
    val length = remember(year, month) { HijriCalendar.lengthOfMonth(year, month) }
    val first = remember(year, month, adj) { HijriCalendar.toGregorian(HijriDate(year, month, 1), adj) }
    val upcoming = remember(today, adj) { IslamicDays.upcoming(today, adj, 400).take(6) }
    val focus = remember { FocusRequester() }
    val forward = if (ui.isRtl) Key.DirectionLeft else Key.DirectionRight
    val back = if (ui.isRtl) Key.DirectionRight else Key.DirectionLeft

    Box(
        Modifier.fillMaxSize().focusRequester(focus).focusable().onKeyEvent { e ->
            if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
            when (e.key) {
                forward -> { offset = (offset + 1).coerceAtMost(24); true }
                back -> { offset = (offset - 1).coerceAtLeast(-24); true }
                else -> false
            }
        },
    ) {
        GeometricBackground(p, Offset.Zero, showPattern = true, patternAlpha = 0.04f)
        Column(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 30.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandMark(30.dp)
                Spacer(Modifier.width(12.dp))
                T(stringResource(R.string.menu_calendar), size = 26.sp, weight = FontWeight.Light)
                Spacer(Modifier.weight(1f))
                T(stringResource(R.string.cal_hint), size = 12.sp, color = p.textFaint)
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxSize()) {
                // Month grid
                Column(Modifier.weight(1.45f).fillMaxHeight().background(p.surface, RoundedCornerShape(18.dp)).padding(16.dp)) {
                    val monthInfo = HijriDate(year, month, 1).monthInfo
                    val mName = if (ui.isUrdu) monthInfo.urdu else if (ui.isRtl) monthInfo.arabic else monthInfo.english
                    val last = first.plusDays(length - 1L)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        T(Formats.digits("$mName $year", ui.numerals), size = 24.sp, color = p.gold, maxLines = 1)
                        Spacer(Modifier.weight(1f))
                        T(Labels.gregorianShort(first, ui) + " – " + Labels.gregorian(last, ui), size = 13.sp, color = p.textDim, maxLines = 1)
                    }
                    Spacer(Modifier.height(10.dp))
                    val order = listOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
                    Row(Modifier.fillMaxWidth()) {
                        order.forEach { d ->
                            T(Labels.weekday(LocalDate.of(2024, 1, d.value), ui).take(if (ui.isRtl) 12 else 3), size = 12.sp,
                                color = if (d == DayOfWeek.FRIDAY) p.gold else p.textFaint, maxLines = 1,
                                modifier = Modifier.weight(1f), align = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    val lead = first.dayOfWeek.value - 1
                    val cells = lead + length
                    val rows = (cells + 6) / 7
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        for (r in 0 until rows) {
                            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                for (c in 0 until 7) {
                                    val dayNum = r * 7 + c - lead + 1
                                    if (dayNum !in 1..length) { Spacer(Modifier.weight(1f)); continue }
                                    val greg = first.plusDays(dayNum - 1L)
                                    val special = IslamicDays.on(HijriDate(year, month, dayNum))
                                    val isToday = greg == today
                                    Box(
                                        Modifier.weight(1f).fillMaxHeight()
                                            .background(if (isToday) p.gold.copy(alpha = 0.18f) else p.text.copy(alpha = 0.03f), RoundedCornerShape(9.dp))
                                            .then(if (isToday) Modifier.border(1.5.dp, p.gold, RoundedCornerShape(9.dp)) else Modifier),
                                    ) {
                                        T(Formats.digits("$dayNum", ui.numerals), size = 18.sp, color = if (isToday) p.gold else p.text,
                                            family = ui.numberFont, modifier = Modifier.align(Alignment.TopStart).padding(start = 8.dp, top = 3.dp))
                                        T(Formats.digits("${greg.dayOfMonth}", ui.numerals), size = 10.sp, color = p.textFaint,
                                            family = ui.numberFont, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 7.dp, bottom = 3.dp))
                                        if (special.isNotEmpty()) {
                                            Box(Modifier.align(Alignment.BottomStart).padding(start = 9.dp, bottom = 7.dp).size(6.dp)
                                                .background(if (special.any { it.important }) p.gold else p.goldSoft, CircleShape))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.width(18.dp))
                // Upcoming special days
                Column(Modifier.weight(1f).fillMaxHeight().background(p.surface, RoundedCornerShape(18.dp)).padding(18.dp)) {
                    T(stringResource(R.string.cal_upcoming), size = 18.sp, color = p.gold)
                    Spacer(Modifier.height(10.dp))
                    upcoming.forEach { (date, day) ->
                        val days = ChronoUnit.DAYS.between(today, date)
                        Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(7.dp).background(p.gold, CircleShape))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                T(dayBannerText(DayBanner(day, false)), size = 16.sp, color = p.text, maxLines = 1)
                                T(Labels.gregorian(date, ui) + "  ·  " + Labels.hijri(HijriCalendar.fromGregorian(date, adj), ui),
                                    size = 11.sp, color = p.textFaint, maxLines = 1)
                            }
                            T(if (days == 0L) stringResource(R.string.cal_today) else stringResource(R.string.cal_in_days, Formats.digits("$days", ui.numerals)),
                                size = 13.sp, color = p.goldSoft, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
}
