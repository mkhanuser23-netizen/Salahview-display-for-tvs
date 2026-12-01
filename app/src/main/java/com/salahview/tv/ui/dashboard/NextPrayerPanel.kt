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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
import com.salahview.core.settings.NextPrayerStyle
import com.salahview.tv.R
import com.salahview.tv.ui.Labels
import com.salahview.tv.ui.components.ArchPanel
import com.salahview.tv.ui.components.T
import com.salahview.tv.ui.theme.Fonts
import com.salahview.tv.ui.theme.LocalPalette
import com.salahview.tv.ui.theme.LocalUi

/** The arch-framed "next prayer" feature: what, when, and how long to wait. */
@Composable
fun NextPrayerPanel(s: DisplayState, modifier: Modifier = Modifier, style: NextPrayerStyle = NextPrayerStyle.ARCH) {
    val p = LocalPalette.current
    val info = nextInfo(s)
    val border = info.border
    val glow = info.glow
    when (style) {
        NextPrayerStyle.ARCH -> ArchPanel(border = border, fill = p.surface, glow = glow, modifier = modifier) {
            NextBody(s, info, Modifier.fillMaxSize().padding(start = 22.dp, end = 22.dp, top = 50.dp, bottom = 18.dp))
        }
        NextPrayerStyle.GLASS_CARD -> Box(
            modifier.background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.04f))), RoundedCornerShape(22.dp))
                .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.28f), border.copy(alpha = 0.25f))), RoundedCornerShape(22.dp)),
        ) {
            NextBody(s, info, Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 18.dp))
        }
        NextPrayerStyle.GOLD_FRAME -> Box(
            modifier.background(p.surface, RoundedCornerShape(6.dp)).drawBehind {
                val g = p.gold
                drawRect(g.copy(alpha = 0.85f), style = Stroke(1.5.dp.toPx()))
                val m = 6.dp.toPx()
                drawRect(g.copy(alpha = 0.4f), Offset(m, m), Size(size.width - 2 * m, size.height - 2 * m), style = Stroke(1.dp.toPx()))
                val c = 14.dp.toPx()
                for ((x, y) in listOf(0f to 0f, size.width to 0f, 0f to size.height, size.width to size.height)) {
                    rotate(45f, Offset(x, y)) { drawRect(g, Offset(x - c / 3, y - c / 3), Size(c * 2 / 3, c * 2 / 3)) }
                }
            },
        ) {
            NextBody(s, info, Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp))
        }
        NextPrayerStyle.RING -> RingNext(s, info, modifier)
        NextPrayerStyle.LARGE_TEXT -> Box(modifier) {
            NextBody(s, info, Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp), big = true)
        }
    }
}

private class NextInfo(
    val header: String, val label: String, val footer: String?, val isJumuah: Boolean,
    val countdownColor: Color, val border: Color, val glow: Color,
)

@Composable
private fun nextInfo(s: DisplayState): NextInfo {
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
    // Footer: the secondary time that matters next (iqamah stays visible in every style).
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
    return NextInfo(header, label, footer, isJumuah, countdownColor, border, glow)

}

@Composable
private fun NextBody(s: DisplayState, info: NextInfo, modifier: Modifier, big: Boolean = false) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    val t = s.target
    val zone = s.today.zone
    BoxWithConstraints(modifier) {
    val compact = !big && maxHeight < 290.dp
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        T(
            if (ui.isRtl) info.header else info.header.uppercase(),
            size = if (big) 15.sp else 12.sp, color = p.gold, weight = FontWeight.Medium, letterSpacing = if (ui.isRtl) 0.sp else 0.22.em,
        )
        Spacer(Modifier.height(if (compact) 2.dp else 6.dp))
        T(
            Labels.prayer(t.prayer, jumuah = info.isJumuah),
            size = if (big) 54.sp else if (compact) 28.sp else if (ui.isRtl) 32.sp else 36.sp, weight = FontWeight.Light, color = p.text, maxLines = 1, lineHeight = 1.1.em,
        )
        if (ui.bilingual && !compact) {
            T(
                Labels.secondary(t.prayer, ui, jumuah = info.isJumuah),
                size = if (ui.isRtl) 15.sp else if (big) 28.sp else 22.sp, lineHeight = 1.2.em,
                family = if (ui.isRtl) Fonts.Outfit else Fonts.AmiriQuran,
                color = p.goldSoft, maxLines = 1,
                letterSpacing = if (ui.isRtl) 0.18.em else 0.sp,
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            T(info.label, size = if (big) 18.sp else 15.sp, color = p.textDim)
            T(Labels.time(t.time, zone, ui) + (Labels.amPm(t.time, zone, ui)?.let { " $it" } ?: ""),
                size = if (big) 28.sp else 22.sp, color = p.text, family = ui.numberFont, features = "tnum")
            if (t.isTomorrow) {
                T(
                    stringResource(R.string.tomorrow), size = 11.sp, color = p.accent,
                    modifier = Modifier.background(p.accent.copy(alpha = 0.12f), RoundedCornerShape(8.dp)).padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Countdown(Formats.countdown(s.remaining, ui.numerals), if (big) 84.sp else if (compact) 44.sp else 52.sp, info.countdownColor)
        if (!compact) {
            Spacer(Modifier.height(4.dp))
            T(stringResource(R.string.remaining), size = 12.sp, color = p.textFaint, letterSpacing = if (ui.isRtl) 0.sp else 0.14.em)
        }
        Spacer(Modifier.weight(1f))
        Footer(info, t.kind == TargetKind.SUNRISE, big)
    }
    }
}

/**
 * Centre layouts: the next prayer as one wide band (name | countdown | time + iqamah),
 * framed according to [style]. RING puts the countdown inside a progress ring.
 */
@Composable
fun NextPrayerBand(s: DisplayState, style: NextPrayerStyle, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    val info = nextInfo(s)
    val t = s.target
    val zone = s.today.zone
    val frame: Modifier = when (style) {
        NextPrayerStyle.LARGE_TEXT -> Modifier
        NextPrayerStyle.GOLD_FRAME -> Modifier.background(p.surface, RoundedCornerShape(6.dp)).border(1.5.dp, p.gold.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
        NextPrayerStyle.ARCH -> Modifier.background(p.surface, RoundedCornerShape(topStart = 60.dp, topEnd = 60.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
            .border(1.dp, info.border, RoundedCornerShape(topStart = 60.dp, topEnd = 60.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
        else -> Modifier.background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.04f))), RoundedCornerShape(22.dp))
            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(22.dp))
    }
    val big = style == NextPrayerStyle.LARGE_TEXT
    Row(modifier.then(frame).padding(horizontal = 28.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            T(if (ui.isRtl) info.header else info.header.uppercase(), size = 13.sp, color = p.gold, weight = FontWeight.Medium,
                letterSpacing = if (ui.isRtl) 0.sp else 0.22.em)
            T(Labels.prayer(t.prayer, jumuah = info.isJumuah), size = if (big) 52.sp else 42.sp, weight = FontWeight.Light, color = p.text, maxLines = 1, lineHeight = 1.1.em)
            if (ui.bilingual) {
                T(Labels.secondary(t.prayer, ui, jumuah = info.isJumuah), size = if (ui.isRtl) 15.sp else 24.sp, lineHeight = 1.2.em,
                    family = if (ui.isRtl) Fonts.Outfit else Fonts.AmiriQuran, color = p.goldSoft, maxLines = 1)
            }
        }
        if (style == NextPrayerStyle.RING) {
            val frac = 1f - (s.remaining.seconds / (3 * 3600f)).coerceIn(0f, 1f)
            val g = p.gold
            Box(
                Modifier.size(150.dp).drawBehind {
                    val sw = 6.dp.toPx()
                    val r = size.minDimension / 2 - sw * 2
                    drawCircle(Brush.radialGradient(listOf(g.copy(alpha = 0.25f), Color.Transparent), center, r * 1.4f), r * 1.4f)
                    drawCircle(Color.Black.copy(alpha = 0.25f), r)
                    drawCircle(g.copy(alpha = 0.18f), r, style = Stroke(sw))
                    drawArc(g, -90f, 360f * frac.coerceAtLeast(0.01f), false, Offset(center.x - r, center.y - r), Size(2 * r, 2 * r), style = Stroke(sw, cap = StrokeCap.Round))
                },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Countdown(Formats.countdown(s.remaining, ui.numerals), 24.sp, info.countdownColor)
                    T(stringResource(R.string.remaining), size = 11.sp, color = p.textFaint)
                }
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Countdown(Formats.countdown(s.remaining, ui.numerals), if (big) 76.sp else 60.sp, info.countdownColor)
                T(stringResource(R.string.remaining), size = 12.sp, color = p.textFaint, letterSpacing = if (ui.isRtl) 0.sp else 0.14.em)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                T(info.label, size = 16.sp, color = p.textDim)
                T(Labels.time(t.time, zone, ui) + (Labels.amPm(t.time, zone, ui)?.let { " $it" } ?: ""),
                    size = 26.sp, color = p.text, family = ui.numberFont, features = "tnum")
            }
            if (t.isTomorrow) {
                T(stringResource(R.string.tomorrow), size = 11.sp, color = p.accent,
                    modifier = Modifier.background(p.accent.copy(alpha = 0.12f), RoundedCornerShape(8.dp)).padding(horizontal = 7.dp, vertical = 2.dp))
            }
            Footer(info, t.kind == TargetKind.SUNRISE, big = true)
        }
    }
}

@Composable
private fun Footer(info: NextInfo, sunrise: Boolean, big: Boolean = false) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    val footer = info.footer ?: return
    Row(
        Modifier.then(if (big) Modifier else Modifier.fillMaxWidth())
            .background(p.text.copy(alpha = 0.05f), RoundedCornerShape(14.dp)).padding(vertical = 6.dp, horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        T(footer, size = if (big) 18.sp else 15.sp, color = p.textDim, align = TextAlign.Center, maxLines = 1, lineHeight = 1.15.em,
            family = if (sunrise) null else ui.uiFont)
    }
}

/** A glowing progress ring (the last three hours before the target) with the countdown inside. */
@Composable
private fun RingNext(s: DisplayState, info: NextInfo, modifier: Modifier) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    val t = s.target
    val zone = s.today.zone
    val frac = 1f - (s.remaining.seconds / (3 * 3600f)).coerceIn(0f, 1f)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val d = minOf(maxWidth, maxHeight)
            val g = p.gold
            Box(
                Modifier.size(d).drawBehind {
                    val sw = 7.dp.toPx()
                    val r = size.minDimension / 2 - sw * 2
                    drawCircle(Brush.radialGradient(listOf(g.copy(alpha = 0.22f), Color.Transparent), center, r * 1.35f), r * 1.35f)
                    drawCircle(Color.Black.copy(alpha = 0.25f), r)
                    drawCircle(g.copy(alpha = 0.18f), r, style = Stroke(sw))
                    drawArc(g, -90f, 360f * frac.coerceAtLeast(0.01f), false, Offset(center.x - r, center.y - r), Size(2 * r, 2 * r), style = Stroke(sw, cap = StrokeCap.Round))
                },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    T(if (ui.isRtl) info.header else info.header.uppercase(), size = 11.sp, color = p.gold, letterSpacing = if (ui.isRtl) 0.sp else 0.2.em)
                    T(Labels.prayer(t.prayer, jumuah = info.isJumuah), size = 30.sp, weight = FontWeight.Light, color = p.text, maxLines = 1)
                    Countdown(Formats.countdown(s.remaining, ui.numerals), 40.sp, info.countdownColor)
                    T(info.label + "  " + Labels.time(t.time, zone, ui), size = 13.sp, color = p.textDim, family = ui.numberFont)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Footer(info, t.kind == TargetKind.SUNRISE, big = true)
    }
}
