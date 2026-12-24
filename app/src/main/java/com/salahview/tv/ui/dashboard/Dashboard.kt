package com.salahview.tv.ui.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.salahview.core.format.Formats
import com.salahview.core.settings.NightStyle
import com.salahview.core.settings.ClockPosition
import com.salahview.core.settings.ContentPosition
import com.salahview.core.settings.NextPrayerStyle
import com.salahview.core.settings.SalahSettings
import com.salahview.core.settings.ThemeId
import com.salahview.core.state.DisplayState
import com.salahview.core.state.EidPhase
import com.salahview.core.state.Phase
import com.salahview.core.weather.WeatherView
import com.salahview.tv.R
import com.salahview.tv.demo.DemoState
import com.salahview.tv.ui.Frame
import com.salahview.tv.ui.Labels
import com.salahview.tv.ui.components.DashboardBackground
import com.salahview.tv.ui.components.GeometricBackground
import com.salahview.tv.ui.components.T
import com.salahview.tv.ui.watchtv.WatchTvHint
import com.salahview.tv.ui.theme.LocalPalette
import com.salahview.tv.ui.theme.LocalUi
import kotlin.math.PI
import kotlin.math.sin

private enum class Mode { MAIN, PRAYER_TIME, IN_PRAYER }

/**
 * The always-on display. Pure function of the current [Frame]: no timers of its own.
 * Layout is designed on the 960×540 canvas (see TvCanvas) with TV-safe margins.
 */
@Composable
fun Dashboard(
    frame: Frame,
    settings: SalahSettings,
    weather: WeatherView?,
    demoLabel: String?,
    modifier: Modifier = Modifier,
    photos: List<java.io.File> = emptyList(),
) {
    val s = frame.state
    val p = LocalPalette.current
    val ui = LocalUi.current
    val night = s.isNight
    val nightStyle = settings.night.style
    val epochMin = s.now.epochSecond / 60

    // Burn-in protection: a few dp of very slow movement for everything, and a slow
    // pattern drift. Changes at most once per minute.
    val shiftTarget = if (settings.display.burnInProtection) {
        Offset((5 * sin(2 * PI * epochMin / 37.0)).toFloat(), (3 * sin(2 * PI * epochMin / 53.0)).toFloat())
    } else Offset.Zero
    val shift by animateOffsetAsState(shiftTarget, tween(if (ui.motion) 20_000 else 0), label = "shift")
    val drift = Offset((epochMin % 64).toFloat(), ((epochMin / 2) % 64).toFloat())

    val mode = when {
        s.phase == Phase.PRAYER_TIME && settings.states.prayerTimeScreen && s.activeEvent != null -> Mode.PRAYER_TIME
        s.phase == Phase.IN_PRAYER && s.activeEvent != null -> Mode.IN_PRAYER
        else -> Mode.MAIN
    }
    val dimForPrayer = mode == Mode.IN_PRAYER && settings.states.dimDuringPrayer
    val brightness = settings.display.brightness * (if (night) settings.night.brightness else 1f) * (if (dimForPrayer) 0.6f else 1f)
    val margin = (24 + settings.display.overscanPercent * 5).dp
    val sideMargin = (40 + settings.display.overscanPercent * 9).dp

    Box(modifier.fillMaxSize().background(Color.Black)) {
        if (night && nightStyle == NightStyle.BLANK) {
            BlankNight(s, epochMin)
        } else {
            if (settings.display.theme == ThemeId.HIGH_CONTRAST) {
                GeometricBackground(p, drift, showPattern = false)
            } else {
                DashboardBackground(settings.background, s, p, drift, night, photos, ui.motion)
            }
            Column(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationX = shift.x.dp.toPx(); translationY = shift.y.dp.toPx() }
                    .padding(horizontal = sideMargin, vertical = margin),
            ) {
                val second = settings.extras.secondCity
                val secondClock = androidx.compose.runtime.remember(second, settings.prayer) {
                    second?.let { com.salahview.core.schedule.SecondCityClock(settings, it) }
                }
                val large = settings.display.largeText
                if (!large || mode != Mode.MAIN) {
                    TopBar(
                        s, settings, weather, second = secondClock?.at(s.now),
                        showWeather = !(night && nightStyle == NightStyle.MINIMAL),
                        compactClock = mode != Mode.MAIN,
                    )
                    Spacer(Modifier.height(10.dp))
                }
                AnimatedContent(
                    targetState = mode,
                    transitionSpec = { fadeIn(tween(if (ui.motion) 1200 else 0)) togetherWith fadeOut(tween(if (ui.motion) 800 else 0)) },
                    label = "mode",
                    modifier = Modifier.fillMaxWidth().weight(1f),
                ) { m ->
                    when (m) {
                        Mode.PRAYER_TIME -> PrayerTimeScreen(s)
                        Mode.IN_PRAYER -> InPrayerScreen(s)
                        Mode.MAIN -> if (large) LargeTextMain(s, settings, minimal = night && nightStyle == NightStyle.MINIMAL)
                            else MainArea(frame, settings, minimal = night && nightStyle == NightStyle.MINIMAL)
                    }
                }
                val lay = settings.layout
                val minimal = night && nightStyle == NightStyle.MINIMAL
                if (!large && mode == Mode.MAIN && !minimal && lay.contentPosition == ContentPosition.BOTTOM) {
                    BottomContent(frame, settings, Modifier.padding(top = 8.dp))
                }
                if (!large && mode == Mode.MAIN && !minimal) {
                    FamilyMessageBand(settings.messages, s.now.toEpochMilli(), large = false, modifier = Modifier.padding(top = 8.dp))
                }
                if (!large || mode != Mode.MAIN) {
                    Spacer(Modifier.height(10.dp))
                    PrayerList(s, lay.prayerListStyle, showIqamah = settings.iqamah.enabled)
                }
            }
        }
        if (brightness < 0.999f) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = (1f - brightness).coerceIn(0f, 0.85f))))
        }
        if (settings.display.showWatchTvHint && !(night && nightStyle == NightStyle.BLANK)) {
            WatchTvHint(Modifier.align(Alignment.BottomStart).padding(start = sideMargin, bottom = 5.dp))
        }
        if (demoLabel != null) {
            Row(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
                    .background(p.gold.copy(alpha = 0.18f), RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 2.dp),
            ) {
                T(stringResource(R.string.demo_badge) + " · " + demoLabel, size = 10.sp, color = p.gold, letterSpacing = 0.1.em)
            }
        }
    }
}

@Composable
private fun MainArea(frame: Frame, settings: SalahSettings, minimal: Boolean) {
    if (settings.layout.clockPosition == ClockPosition.CENTER) return CenterArea(frame, settings)
    val s = frame.state
    val p = LocalPalette.current
    val underClock = settings.layout.contentPosition == ContentPosition.UNDER_CLOCK
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).fillMaxHeight().padding(end = 26.dp)) {
            val extraStrips = (if (s.ramadan != null) 1 else 0) + (if (s.eid != null) 1 else 0)
            val clockSize = when {
                !underClock && extraStrips == 0 -> 150.sp
                extraStrips == 0 -> 132.sp
                extraStrips == 1 -> 116.sp
                else -> 104.sp
            }
            Spacer(Modifier.height(8.dp))
            BigClock(s.localNow, settings.display.clockStyle, settings.display.showSeconds, size = clockSize)
            Spacer(Modifier.height(14.dp))
            StatusLine(s, banner = dayBanner(s, settings))
            if (s.ramadan != null) {
                Spacer(Modifier.height(10.dp))
                RamadanStrip(s, settings)
            }
            Spacer(Modifier.height(14.dp))
            val eid = s.eid
            if (!underClock) {
                if (eid != null && !minimal && settings.layout.contentPosition == ContentPosition.HIDDEN) EidPanel(eid, settings, s, Modifier.fillMaxWidth().weight(1f))
                else Spacer(Modifier.weight(1f))
            } else if (eid != null && !minimal) {
                EidPanel(eid, settings, s, Modifier.fillMaxWidth().weight(1f))
            } else if (!minimal && settings.content.enabled && frame.content != null) {
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    Box(Modifier.width(1.dp).fillMaxHeight().background(p.surfaceBorder))
                    ContentPanel(
                        frame.content, frame.contentKey, settings.content.showTranslation,
                        Modifier.fillMaxSize().padding(start = 16.dp, top = 2.dp),
                        script = settings.content.quranScript,
                    )
                }
            } else {
                Spacer(Modifier.weight(1f))
            }
        }
        NextPrayerPanel(s, Modifier.width(316.dp).fillMaxHeight(), settings.layout.nextPrayerStyle)
    }
}

@Composable
private fun dayBanner(s: DisplayState, settings: SalahSettings): com.salahview.core.calendar.DayBanner? {
    if (!settings.extras.specialDays) return null
    val adj = settings.prayer.hijriAdjustmentDays
    return androidx.compose.runtime.remember(s.today.date, adj) { com.salahview.core.calendar.IslamicDays.banner(s.today.date, adj) }
}

/** Centre layout: clock across the top, the next prayer as a wide band beneath it. */
@Composable
private fun CenterArea(frame: Frame, settings: SalahSettings) {
    val s = frame.state
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        BigClock(s.localNow, settings.display.clockStyle, settings.display.showSeconds, size = if (s.ramadan != null || settings.layout.contentPosition == ContentPosition.BOTTOM) 64.sp else 84.sp)
        StatusLine(s, banner = dayBanner(s, settings))
        if (s.ramadan != null) {
            Spacer(Modifier.height(6.dp))
            RamadanStrip(s, settings)
        }
        Spacer(Modifier.weight(1f))
        NextPrayerBand(s, settings.layout.nextPrayerStyle, Modifier.fillMaxWidth())
        Spacer(Modifier.weight(1f))
    }
}

/** The verse / reminder (or Eid greeting) as one band above the prayer times. */
@Composable
private fun BottomContent(frame: Frame, settings: SalahSettings, modifier: Modifier = Modifier) {
    val s = frame.state
    val p = LocalPalette.current
    val eid = s.eid
    Box(modifier.fillMaxWidth().height(74.dp).background(p.surface, RoundedCornerShape(14.dp)).padding(horizontal = 16.dp, vertical = 4.dp)) {
        if (eid != null) {
            EidPanel(eid, settings, s, Modifier.fillMaxSize())
        } else if (settings.content.enabled && frame.content != null) {
            ContentPanel(frame.content, frame.contentKey, settings.content.showTranslation, Modifier.fillMaxSize(), script = settings.content.quranScript)
        }
    }
}

/** Night "dark screen": tiny clock + next prayer, relocated every minute (OLED/plasma safe). */
@Composable
private fun BlankNight(s: DisplayState, epochMin: Long) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    val x = (120 + 560 * ((epochMin * 37) % 100) / 100f)
    val y = (80 + 300 * ((epochMin * 61) % 100) / 100f)
    Column(Modifier.offset(x.dp, y.dp)) {
        T(Formats.clock(s.localNow.toLocalTime(), ui.use24h, ui.numerals), size = 40.sp, color = p.textDim, family = ui.numberFont, weight = FontWeight.ExtraLight)
        T(
            Labels.prayer(s.target.prayer) + "  " + Labels.time(s.target.time, s.today.zone, ui),
            size = 15.sp, color = p.textFaint,
        )
    }
}
