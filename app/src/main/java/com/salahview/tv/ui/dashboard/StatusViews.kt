package com.salahview.tv.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.salahview.core.format.Formats
import com.salahview.core.prayer.Prayer
import com.salahview.core.settings.EidType
import com.salahview.core.settings.SalahSettings
import com.salahview.core.state.DisplayState
import com.salahview.core.state.EidPhase
import com.salahview.core.state.EidState
import com.salahview.core.state.Phase
import com.salahview.tv.R
import com.salahview.tv.ui.Labels
import com.salahview.tv.ui.components.Crescent
import com.salahview.tv.ui.components.StarMark
import com.salahview.tv.ui.components.T
import com.salahview.tv.ui.theme.Fonts
import com.salahview.tv.ui.theme.LocalPalette
import com.salahview.tv.ui.theme.LocalUi

/** One calm line under the clock describing the current period. */
/** Name of a special day ("Day of Arafah", "Tomorrow: Ashura"). */
@Composable
fun dayBannerText(b: com.salahview.core.calendar.DayBanner): String {
    val name = stringResource(
        when (b.day) {
            com.salahview.core.calendar.IslamicDay.ISLAMIC_NEW_YEAR -> R.string.day_new_year
            com.salahview.core.calendar.IslamicDay.ASHURA -> R.string.day_ashura
            com.salahview.core.calendar.IslamicDay.RAMADAN_START -> R.string.day_ramadan_start
            com.salahview.core.calendar.IslamicDay.LAST_TEN_NIGHTS -> R.string.day_last_ten
            com.salahview.core.calendar.IslamicDay.EID_AL_FITR -> R.string.day_eid_fitr
            com.salahview.core.calendar.IslamicDay.DAY_OF_ARAFAH -> R.string.day_arafah
            com.salahview.core.calendar.IslamicDay.EID_AL_ADHA -> R.string.day_eid_adha
            com.salahview.core.calendar.IslamicDay.DAYS_OF_TASHREEQ -> R.string.day_tashreeq
            com.salahview.core.calendar.IslamicDay.WHITE_DAYS -> R.string.day_white_days
        },
    )
    return if (b.tomorrow) stringResource(R.string.day_tomorrow, name) else name
}

@Composable
fun StatusLine(s: DisplayState, modifier: Modifier = Modifier, banner: com.salahview.core.calendar.DayBanner? = null) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    val zone = s.today.zone
    val jumuahToday = s.today.event(Prayer.DHUHR)?.isJumuah == true
    val text = when {
        s.phase == Phase.POST_PRAYER && s.activeEvent != null ->
            stringResource(R.string.prayer_concluded, Labels.prayer(s.activeEvent!!.prayer, s.activeEvent!!.isJumuah))
        s.currentPrayer != null -> stringResource(
            R.string.current_time_of,
            Labels.prayer(s.currentPrayer!!, jumuah = s.currentPrayer == Prayer.DHUHR && jumuahToday && s.localNow.toLocalDate() == s.today.date),
        )
        else -> stringResource(R.string.duha_period, Labels.time(s.today.times.dhuhr, zone, ui))
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(22.dp).height(1.dp).background(p.gold.copy(alpha = 0.6f)))
        Spacer(Modifier.width(10.dp))
        T(text, size = 19.sp, color = p.textDim, maxLines = 1)
        if (s.isFriday) {
            Spacer(Modifier.width(14.dp))
            StarMark(p.goldSoft, 6.dp)
            Spacer(Modifier.width(10.dp))
            T(stringResource(R.string.jumuah_today), size = 15.sp, color = p.gold, maxLines = 1)
        }
        if (banner != null) {
            Spacer(Modifier.width(14.dp))
            Row(
                Modifier.background(p.gold.copy(alpha = 0.14f), androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                    .border(1.dp, p.gold.copy(alpha = 0.45f), androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                com.salahview.tv.ui.components.Crescent(p.gold, 11.dp)
                Spacer(Modifier.width(7.dp))
                T(dayBannerText(banner), size = 14.sp, color = p.gold, maxLines = 1)
            }
        }
    }
}

/** Ramadan line: day number, fasting progress and iftar/suhoor countdown. */
@Composable
fun RamadanStrip(s: DisplayState, settings: SalahSettings, modifier: Modifier = Modifier) {
    val r = s.ramadan ?: return
    val p = LocalPalette.current
    val ui = LocalUi.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Crescent(p.gold, 13.dp)
            Spacer(Modifier.width(8.dp))
            T(stringResource(R.string.ramadan_day, Formats.digits(r.dayNumber.toString(), ui.numerals)), size = 15.sp, color = p.gold)
            Spacer(Modifier.width(16.dp))
            val info = when {
                r.isFasting && r.fastingRemaining != null -> stringResource(R.string.fasting_remaining, Labels.hm(r.fastingRemaining!!, ui))
                r.untilImsak != null -> stringResource(R.string.suhoor_ends_in, Labels.hm(r.untilImsak!!, ui)) +
                    "  ·  " + stringResource(R.string.imsak) + " " + Labels.time(r.imsak, s.today.zone, ui)
                else -> stringResource(R.string.iftar) + " " + Labels.time(r.iftar, s.today.zone, ui)
            }
            T(info, size = 15.sp, color = p.textDim, maxLines = 1)
        }
        val progress = r.fastingProgress
        if (settings.ramadan.showFastingProgress && progress != null) {
            val track = p.text.copy(alpha = 0.10f)
            val fill = p.gold
            Canvas(Modifier.fillMaxWidth(0.82f).height(4.dp)) {
                val y = size.height / 2
                drawLine(track, Offset(0f, y), Offset(size.width, y), size.height, StrokeCap.Round)
                drawLine(fill, Offset(0f, y), Offset(size.width * progress, y), size.height, StrokeCap.Round)
            }
        }
    }
}

/** Eid card: countdown before, prayer time on the day, then the greeting. */
@Composable
fun EidPanel(e: EidState, settings: SalahSettings, s: DisplayState, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    val name = stringResource(if (e.eid.type == EidType.FITR) R.string.eid_al_fitr else R.string.eid_al_adha)
    val arabic = if (e.eid.type == EidType.FITR) "عيد الفطر" else "عيد الأضحى"
    Column(
        modifier.background(p.surface, RoundedCornerShape(18.dp)).padding(horizontal = 22.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Crescent(p.gold, 16.dp)
            Spacer(Modifier.width(10.dp))
            T(name, size = 20.sp, color = p.text, weight = FontWeight.Light, maxLines = 1)
            if (!ui.isRtl) {
                Spacer(Modifier.width(12.dp))
                T(arabic, size = 20.sp, family = Fonts.AmiriQuran, color = p.gold, maxLines = 1)
            }
        }
        Spacer(Modifier.height(4.dp))
        when (e.phase) {
            EidPhase.CELEBRATION -> {
                val msg = if (ui.isRtl) settings.eid.messageArabic.ifBlank { settings.eid.messageEnglish } else settings.eid.messageEnglish
                T(msg, size = 30.sp, color = p.gold, weight = FontWeight.Light)
                if (!ui.isRtl && settings.eid.messageArabic.isNotBlank()) {
                    T(settings.eid.messageArabic, size = 26.sp, family = Fonts.AmiriQuran, color = p.textDim)
                }
            }
            else -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T(stringResource(R.string.eid_prayer), size = 15.sp, color = p.textDim)
                    Spacer(Modifier.width(10.dp))
                    T(Labels.time(e.eid.prayerTime, s.today.zone, ui), size = 22.sp, color = p.text, family = ui.numberFont)
                    if (e.eid.prayerTimeApproximate) {
                        Spacer(Modifier.width(8.dp))
                        T(stringResource(R.string.approximate), size = 11.sp, color = p.textFaint)
                    }
                    if (e.phase == EidPhase.COUNTDOWN || e.phase == EidPhase.PRAYER_TODAY) {
                        Spacer(Modifier.width(18.dp))
                        T(stringResource(R.string.eid_in, Labels.daysHm(e.untilPrayer, ui)), size = 17.sp, color = p.gold)
                    }
                }
            }
        }
    }
}

/** Prominent, calm composition shown for a few minutes from the adhan. */
@Composable
fun PrayerTimeScreen(s: DisplayState, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    val e = s.activeEvent ?: return
    val zone = s.today.zone
    Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StarMark(p.gold, 8.dp)
            Spacer(Modifier.width(10.dp))
            T(if (ui.isRtl) stringResource(R.string.adhan) else stringResource(R.string.adhan).uppercase(), size = 13.sp, color = p.gold,
                letterSpacing = if (ui.isRtl) 0.sp else 0.3.em, weight = FontWeight.Medium)
            Spacer(Modifier.width(10.dp))
            StarMark(p.gold, 8.dp)
        }
        Spacer(Modifier.height(6.dp))
        T(Labels.arabic(e.prayer, e.isJumuah), size = 76.sp, family = Fonts.AmiriQuran, color = p.gold, maxLines = 1, lineHeight = 1.25.em)
        if (!ui.isRtl || ui.bilingual) {
            T(Labels.secondary(e.prayer, ui.copy(language = com.salahview.core.settings.AppLanguage.ARABIC), e.isJumuah).uppercase(),
                size = 24.sp, color = p.text, weight = FontWeight.Light, letterSpacing = 0.3.em)
        }
        Spacer(Modifier.height(6.dp))
        T(stringResource(R.string.time_now_for, Labels.prayer(e.prayer, e.isJumuah)), size = 18.sp, color = p.textDim, align = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(22.dp)) {
            T(stringResource(R.string.adhan) + "  " + Labels.time(e.adhan, zone, ui), size = 20.sp, color = p.textDim)
            if (e.iqamah != null) {
                Box(Modifier.width(1.dp).height(22.dp).background(p.surfaceBorder))
                T(stringResource(R.string.iqamah) + "  " + Labels.time(e.iqamah!!, zone, ui), size = 20.sp, color = p.text)
                Countdown(Formats.countdown(s.remaining, ui.numerals), 30.sp, p.gold)
            }
        }
    }
}

/** Shown while the congregation prays: minimal, dimmed, no seconds ticking. */
@Composable
fun InPrayerScreen(s: DisplayState, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val e = s.activeEvent ?: return
    Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        T(Labels.arabic(e.prayer, e.isJumuah), size = 64.sp, family = Fonts.AmiriQuran, color = p.gold.copy(alpha = 0.85f), maxLines = 1)
        Spacer(Modifier.height(8.dp))
        T(stringResource(R.string.prayer_in_progress), size = 26.sp, color = p.text, weight = FontWeight.Light)
        Spacer(Modifier.height(10.dp))
        T(stringResource(R.string.silence_phone), size = 16.sp, color = p.textDim)
    }
}
