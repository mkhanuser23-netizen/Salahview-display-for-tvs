package com.salahview.tv.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salahview.core.format.Formats
import com.salahview.core.settings.SalahSettings
import com.salahview.core.settings.TemperatureUnit
import com.salahview.core.state.DisplayState
import com.salahview.core.weather.WeatherView
import com.salahview.tv.R
import com.salahview.tv.ui.Labels
import com.salahview.tv.ui.components.Crescent
import com.salahview.tv.ui.components.StarMark
import com.salahview.tv.ui.components.T
import com.salahview.tv.ui.components.WeatherGlyph
import com.salahview.tv.ui.theme.LocalPalette
import com.salahview.tv.ui.theme.LocalUi
import kotlin.math.roundToInt

/** Location · weather on the start side; Gregorian · Hijri dates on the end side. */
@Composable
fun TopBar(
    s: DisplayState,
    settings: SalahSettings,
    weather: WeatherView?,
    showWeather: Boolean,
    compactClock: Boolean,
    modifier: Modifier = Modifier,
    second: com.salahview.core.schedule.SecondCityInfo? = null,
) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    val loc = settings.location
    val city = if (ui.isRtl && loc.cityArabic.isNotBlank()) loc.cityArabic else loc.city
    val country = if (ui.isRtl && loc.countryArabic.isNotBlank()) loc.countryArabic else loc.country
    Row(modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically) {
        com.salahview.tv.ui.components.BrandMark(18.dp)
        Spacer(Modifier.width(9.dp))
        T(if (country.isBlank()) city else city + (if (ui.isRtl) "، " else ", ") + country, size = 17.sp, color = p.text, maxLines = 1)
        if (s.today.approximated) {
            Spacer(Modifier.width(8.dp))
            T(stringResource(R.string.approximate), size = 11.sp, color = p.gold)
        }
        if (showWeather && settings.weather.enabled) {
            val snap = weather?.snapshot
            if (snap != null) {
                Spacer(Modifier.width(18.dp))
                Box(Modifier.size(1.dp, 16.dp).background(p.surfaceBorder))
                Spacer(Modifier.width(16.dp))
                WeatherGlyph(snap.condition, snap.isDay, p.textDim, 20.dp)
                Spacer(Modifier.width(8.dp))
                val temp = snap.temperature(settings.weather.unit).roundToInt()
                T(Formats.digits("$temp°", ui.numerals) + if (settings.weather.unit == TemperatureUnit.FAHRENHEIT) "F" else "",
                    size = 17.sp, color = p.text, family = ui.numberFont)
                if (!compactClock && second == null) {
                    Spacer(Modifier.width(8.dp))
                    T(stringResource(Labels.weather(snap.condition)), size = 13.sp, color = p.textDim, maxLines = 1)
                }
                if (!compactClock && second == null && settings.weather.showHumidity && snap.humidity != null) {
                    Spacer(Modifier.width(10.dp))
                    T(stringResource(R.string.humidity, Formats.digits(snap.humidity.toString(), ui.numerals)), size = 13.sp, color = p.textFaint, maxLines = 1)
                }
            }
            if (weather != null && (weather.lastAttemptFailed || (snap != null && weather.stale))) {
                Spacer(Modifier.width(10.dp))
                Box(Modifier.size(6.dp).background(p.textFaint, CircleShape))
                Spacer(Modifier.width(5.dp))
                T(stringResource(R.string.weather_offline), size = 11.sp, color = p.textFaint)
            }
        }
        if (second != null) {
            Spacer(Modifier.width(16.dp))
            Box(Modifier.size(1.dp, 16.dp).background(p.surfaceBorder))
            Spacer(Modifier.width(14.dp))
            val name = if (ui.isRtl && second.city.cityArabic.isNotBlank()) second.city.cityArabic else second.city.city
            T(name, size = 14.sp, color = p.textDim, maxLines = 1)
            Spacer(Modifier.width(7.dp))
            T(Formats.clock(s.now.atZone(second.zone).toLocalTime(), ui.use24h, ui.numerals), size = 16.sp, color = p.text,
                family = ui.numberFont, features = "tnum", maxLines = 1)
            if (!compactClock) {
                Spacer(Modifier.width(7.dp))
                T(Labels.prayer(second.nextPrayer) + " " + Labels.time(second.nextTime, second.zone, ui), size = 13.sp, color = p.goldSoft, maxLines = 1)
            }
        }
        Spacer(Modifier.weight(1f))
        if (compactClock) {
            T(Formats.clock(s.localNow.toLocalTime(), ui.use24h, ui.numerals), size = 20.sp, color = p.text, family = ui.numberFont, features = "tnum")
            Spacer(Modifier.width(16.dp))
        }
        T(Labels.weekday(s.today.date, ui) + "  " + (if (second != null) Labels.gregorianShort(s.today.date, ui) else Labels.gregorian(s.today.date, ui)), size = 16.sp, color = p.textDim, maxLines = 1)
        Spacer(Modifier.width(12.dp))
        if (s.ramadan != null && s.today.isRamadan) {
            Crescent(p.gold, 13.dp)
            Spacer(Modifier.width(6.dp))
        } else {
            StarMark(p.goldSoft, 6.dp)
            Spacer(Modifier.width(12.dp))
        }
        T(Labels.hijri(s.hijri, ui), size = 16.sp, color = p.gold, weight = FontWeight.Normal, maxLines = 1)
    }
}
