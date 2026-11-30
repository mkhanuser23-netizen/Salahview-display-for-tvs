package com.salahview.tv.ui.dashboard

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.salahview.core.format.Formats
import com.salahview.core.prayer.Prayer
import com.salahview.core.state.DisplayState
import com.salahview.core.state.Phase
import com.salahview.core.state.TargetKind
import com.salahview.tv.R
import com.salahview.tv.ui.Labels
import com.salahview.tv.ui.components.ArchPanel
import com.salahview.tv.ui.components.T
import com.salahview.tv.ui.theme.Fonts
import com.salahview.tv.ui.theme.LocalPalette
import com.salahview.tv.ui.theme.LocalUi

/** The arch-framed "next prayer" feature: what, when, and how long to wait. */
@Composable
fun NextPrayerPanel(s: DisplayState, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    val zone = s.today.zone
    val t = s.target
    val pre = s.phase == Phase.PRE_PRAYER
    val iqamahWait = t.kind == TargetKind.IQAMAH
    val anim = if (ui.motion) 1500 else 0
    val border by animateColorAsState(
        when {
            pre || iqamahWait -> p.gold.copy(alpha = 0.85f)
            else -> p.goldSoft.copy(alpha = 0.55f)
        },
        tween(anim), label = "archBorder",
    )
    val glow by animateColorAsState(if (pre || iqamahWait) p.gold.copy(alpha = 0.16f) else p.accent.copy(alpha = 0.07f), tween(anim), label = "archGlow")
    val countdownColor by animateColorAsState(if (pre || iqamahWait) p.gold else p.text, tween(anim), label = "cd")
    val isJumuah = t.kind == TargetKind.JUMUAH
    val ramadan = s.ramadan

    val header = when {
        iqamahWait -> stringResource(R.string.iqamah_in)
        t.kind == TargetKind.SUNRISE -> stringResource(R.string.prayer_sunrise)
        ramadan != null && t.prayer == Prayer.MAGHRIB && t.kind == TargetKind.ADHAN -> stringResource(R.string.iftar)
        pre -> stringResource(R.string.approaching)
        isJumuah -> stringResource(R.string.prayer_jumuah)
        else -> stringResource(R.string.next_prayer)
    }

    ArchPanel(border = border, fill = p.surface, glow = glow, modifier = modifier) {
        Column(
            Modifier.fillMaxSize().padding(start = 22.dp, end = 22.dp, top = 50.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            T(
                if (ui.isRtl) header else header.uppercase(),
                size = 12.sp, color = p.gold, weight = FontWeight.Medium, letterSpacing = if (ui.isRtl) 0.sp else 0.22.em,
            )
            Spacer(Modifier.height(6.dp))
            // Prayer name, bilingual
            T(
                Labels.prayer(t.prayer, jumuah = isJumuah),
                size = if (ui.isRtl) 32.sp else 36.sp, weight = FontWeight.Light, color = p.text, maxLines = 1, lineHeight = 1.1.em,
            )
            if (ui.bilingual) {
                T(
                    Labels.secondary(t.prayer, ui, jumuah = isJumuah),
                    size = if (ui.isRtl) 15.sp else 22.sp, lineHeight = 1.2.em,
                    family = if (ui.isRtl) Fonts.Outfit else Fonts.AmiriQuran,
                    color = p.goldSoft, maxLines = 1,
                    letterSpacing = if (ui.isRtl) 0.18.em else 0.sp,
                )
            }
            Spacer(Modifier.height(4.dp))
            // Which time is being counted to: adhan, iqamah, Jumu'ah or sunrise.
            val label = when (t.kind) {
                TargetKind.ADHAN -> stringResource(R.string.adhan)
                TargetKind.IQAMAH -> stringResource(R.string.iqamah)
                TargetKind.JUMUAH -> when (t.jumuahIndex) {
                    1 -> stringResource(R.string.jumuah_first)
                    2 -> stringResource(R.string.jumuah_second)
                    3 -> stringResource(R.string.jumuah_third)
                    else -> stringResource(R.string.jumuah_fourth)
                }
                TargetKind.SUNRISE -> stringResource(R.string.prayer_sunrise)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                T(label, size = 15.sp, color = p.textDim)
                T(Labels.time(t.time, zone, ui) + (Labels.amPm(t.time, zone, ui)?.let { " $it" } ?: ""),
                    size = 22.sp, color = p.text, family = ui.numberFont, features = "tnum")
                if (t.isTomorrow) {
                    T(
                        stringResource(R.string.tomorrow), size = 11.sp, color = p.accent,
                        modifier = Modifier.background(p.accent.copy(alpha = 0.12f), RoundedCornerShape(8.dp)).padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Countdown(Formats.countdown(s.remaining, ui.numerals), 52.sp, countdownColor)
            Spacer(Modifier.height(4.dp))
            T(stringResource(R.string.remaining), size = 12.sp, color = p.textFaint, letterSpacing = if (ui.isRtl) 0.sp else 0.14.em)
            Spacer(Modifier.weight(1f))
            // Footer: the secondary time that matters next.
            val footer: String? = when {
                t.kind == TargetKind.ADHAN -> s.nextAdhanEvent.takeIf { it.prayer == t.prayer }?.iqamah?.let {
                    stringResource(R.string.iqamah) + "  " + Labels.time(it, zone, ui)
                }
                t.kind == TargetKind.IQAMAH -> s.activeEvent?.let { stringResource(R.string.adhan) + "  " + Labels.time(it.adhan, zone, ui) }
                t.kind == TargetKind.SUNRISE -> stringResource(R.string.sunrise_ends_fajr)
                isJumuah -> (s.activeEvent ?: s.nextAdhanEvent).jumuahTimes.takeIf { it.size > 1 }
                    ?.joinToString("  ·  ") { Labels.time(it, zone, ui) }
                else -> null
            }
            if (footer != null) {
                Row(
                    Modifier.fillMaxWidth().background(p.text.copy(alpha = 0.05f), RoundedCornerShape(14.dp)).padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    T(footer, size = 15.sp, color = p.textDim, align = TextAlign.Center, maxLines = 1, lineHeight = 1.15.em,
                        family = if (t.kind == TargetKind.SUNRISE) null else ui.uiFont)
                }
            }
        }
    }
}
