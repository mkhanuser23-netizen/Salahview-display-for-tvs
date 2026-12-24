package com.salahview.tv.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salahview.core.format.Formats
import com.salahview.core.prayer.Prayer
import com.salahview.core.settings.SalahSettings
import com.salahview.core.state.DisplayState
import com.salahview.core.state.TargetKind
import com.salahview.tv.R
import com.salahview.tv.ui.Labels
import com.salahview.tv.ui.components.T
import com.salahview.tv.ui.theme.LocalPalette
import com.salahview.tv.ui.theme.LocalUi

/**
 * Large-text mode: only what matters, as big as possible — the clock and date, the next prayer with
 * its time and countdown, and the five prayer times. No verses, weather or extra lines.
 */
@Composable
internal fun LargeTextMain(s: DisplayState, settings: SalahSettings, minimal: Boolean) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    val msg = !minimal && currentFamilyMessage(settings.messages, s.now.toEpochMilli()) != null
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BigClock(s.localNow, settings.display.clockStyle, showSeconds = false, size = if (msg) 118.sp else 150.sp)
                Spacer(Modifier.height(6.dp))
                T(Labels.weekday(s.localNow.toLocalDate(), ui) + "  ·  " + Labels.hijri(s.hijri, ui), size = 28.sp, color = p.text, maxLines = 1)
                Spacer(Modifier.height(4.dp))
                T(Labels.gregorian(s.localNow.toLocalDate(), ui), size = 22.sp, color = p.textDim, maxLines = 1)
            }
            Spacer(Modifier.width(24.dp))
            NextBox(s, Modifier.width(380.dp), compact = msg)
        }
        if (!minimal) {
            FamilyMessageBand(settings.messages, s.now.toEpochMilli(), large = true, modifier = Modifier.padding(top = 10.dp))
            Spacer(Modifier.height(if (msg) 10.dp else 14.dp))
            LargeTimes(s)
        }
    }
}

@Composable
private fun NextBox(s: DisplayState, modifier: Modifier, compact: Boolean) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    val t = s.target
    val header = stringResource(if (t.kind == TargetKind.IQAMAH) R.string.iqamah_in else R.string.next_prayer)
    val name = if (t.kind == TargetKind.SUNRISE) stringResource(R.string.prayer_sunrise) else Labels.prayer(t.prayer, t.kind == TargetKind.JUMUAH)
    Column(
        modifier.background(p.surface, RoundedCornerShape(22.dp)).border(2.dp, p.gold.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
            .padding(horizontal = 20.dp, vertical = if (compact) 10.dp else 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        T(header, size = 24.sp, color = p.gold, maxLines = 1)
        T(name, size = if (compact) 44.sp else 56.sp, color = p.text, maxLines = 1, align = TextAlign.Center)
        T(Labels.time(t.time, s.today.zone, ui), size = if (compact) 30.sp else 36.sp, color = p.textDim, family = ui.numberFont, features = "tnum", maxLines = 1)
        Spacer(Modifier.height(if (compact) 2.dp else 6.dp))
        T(Formats.countdown(s.remaining, ui.numerals), size = if (compact) 42.sp else 52.sp, color = p.gold, family = ui.numberFont, features = "tnum",
            weight = FontWeight.Light, maxLines = 1)
    }
}

/** The five prayers, one big cell each; the next (or current iqamah) one is highlighted. */
@Composable
private fun LargeTimes(s: DisplayState) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    val t = s.target
    val highlight = t.prayer.takeIf { !t.isTomorrow && t.kind != TargetKind.SUNRISE }
    Row(Modifier.fillMaxWidth().height(118.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        for (prayer in Prayer.SALAH) {
            val on = prayer == highlight
            val event = s.today.event(prayer)
            // On Fridays show the (first) Jumu'ah congregation time, matching the next-prayer box.
            val time = event?.jumuahTimes?.firstOrNull() ?: s.today.times[prayer]
            Column(
                Modifier.weight(1f).fillMaxHeight()
                    .background(if (on) p.gold.copy(alpha = 0.22f) else p.surface, RoundedCornerShape(16.dp))
                    .border(if (on) 2.dp else 0.dp, if (on) p.gold else p.surface, RoundedCornerShape(16.dp))
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                T(Labels.prayer(prayer, event?.isJumuah == true), size = 26.sp, color = if (on) p.gold else p.textDim, maxLines = 1)
                T(Labels.time(time, s.today.zone, ui), size = 40.sp, color = p.text, family = ui.numberFont, features = "tnum", maxLines = 1)
            }
        }
    }
}
