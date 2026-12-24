package com.salahview.tv.ui.settings

import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import com.salahview.core.settings.Accent
import com.salahview.core.settings.ClockPosition
import com.salahview.core.settings.ContentPosition
import com.salahview.core.settings.LayoutPreset
import com.salahview.core.settings.LayoutPresets
import com.salahview.core.settings.LayoutSettings
import com.salahview.core.settings.NextPrayerStyle
import com.salahview.core.settings.PrayerListStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.salahview.core.format.Formats
import com.salahview.core.prayer.CalculationMethod
import com.salahview.core.prayer.HighLatitudeRule
import com.salahview.core.prayer.Madhab
import com.salahview.core.prayer.Prayer
import com.salahview.core.security.Pin
import com.salahview.core.settings.Announcement
import com.salahview.core.settings.AnimationLevel
import com.salahview.core.settings.AppLanguage
import com.salahview.core.settings.AudioSource
import com.salahview.core.settings.ClockStyle
import com.salahview.core.settings.IqamahMode
import com.salahview.core.settings.IqamahPrayerConfig
import com.salahview.core.settings.ModeSwitch
import com.salahview.core.settings.NightStyle
import com.salahview.core.settings.Numerals
import com.salahview.core.settings.QuranScript
import com.salahview.core.settings.BackgroundScene
import com.salahview.core.settings.BackgroundStyle
import com.salahview.core.settings.PlainColor
import com.salahview.core.settings.SalahSettings
import com.salahview.core.settings.TemperatureUnit
import com.salahview.core.settings.ThemeId
import com.salahview.core.time.TimeText
import com.salahview.tv.BuildConfig
import com.salahview.tv.R
import com.salahview.tv.data.CityPresets
import com.salahview.tv.system.HomeAppToggle
import com.salahview.tv.ui.Labels
import com.salahview.tv.ui.theme.LocalUi
import androidx.compose.ui.platform.LocalContext
import java.time.LocalTime
import kotlin.math.roundToInt

@Composable
fun SettingsPage(c: Category, s: PageScope) = when (c) {
    Category.LOCATION -> LocationPage(s)
    Category.PRAYER -> PrayerPage(s)
    Category.IQAMAH -> IqamahPage(s)
    Category.JUMUAH -> JumuahPage(s)
    Category.RAMADAN_EID -> RamadanEidPage(s)
    Category.DISPLAY -> DisplayPage(s)
    Category.THEME -> ThemePage(s)
    Category.EXTRAS -> ExtrasPage(s)
    Category.BACKGROUND -> BackgroundPage(s)
    Category.NIGHT -> NightPage(s)
    Category.LANGUAGE -> LanguagePage(s)
    Category.CONTENT -> ContentPage(s)
    Category.ANNOUNCEMENTS -> AnnouncementsPage(s)
    Category.AUDIO -> AudioPage(s)
    Category.KHUTBAH -> KhutbahPage(s)
    Category.WEATHER -> WeatherPage(s)
    Category.KIOSK -> KioskPage(s)
    Category.REMOTE -> RemotePage(s)
    Category.ABOUT -> AboutPage(s)
}

@Composable private fun num(n: Any): String = Formats.digits(n.toString(), LocalUi.current.numerals)
@Composable private fun minutes(n: Int) = stringResource(R.string.minutes_value, num(n))
@Composable private fun signedMinutes(n: Int) = stringResource(R.string.minutes_value, num(if (n > 0) "+$n" else n.toString()))
private fun hm(t: String) = TimeText.parseHm(t)
private fun clamp(v: Int, lo: Int, hi: Int) = v.coerceIn(lo, hi)

@Composable
private fun LocationPage(s: PageScope) {
    val loc = s.settings.location
    val ui = LocalUi.current
    val presetsTitle = stringResource(R.string.loc_preset)
    ValueRow("preset", presetsTitle, if (ui.isRtl) loc.cityArabic.ifBlank { loc.city } else loc.city, {
        val list = CityPresets.ALL
        s.open(DialogSpec.Choice(presetsTitle, list.map { if (ui.isRtl) "${it.cityArabic} · ${it.countryArabic}" else "${it.city} · ${it.country}" },
            list.indexOfFirst { it.city == loc.city }) { i ->
            val c = list[i]
            s.update { st ->
                st.copy(
                    location = st.location.copy(city = c.city, country = c.country, cityArabic = c.cityArabic, countryArabic = c.countryArabic,
                        latitude = c.latitude, longitude = c.longitude, timeZoneId = c.zone),
                    prayer = st.prayer.copy(method = c.method ?: st.prayer.method, madhab = c.madhab ?: st.prayer.madhab),
                )
            }
        })
    })
    val cityT = stringResource(R.string.loc_city)
    ValueRow("city", cityT, loc.city, { s.open(DialogSpec.TextInput(cityT, loc.city, validate = Validators::nonBlank) { v -> s.update { it.copy(location = it.location.copy(city = v)) } }) })
    val countryT = stringResource(R.string.loc_country)
    ValueRow("country", countryT, loc.country, { s.open(DialogSpec.TextInput(countryT, loc.country) { v -> s.update { it.copy(location = it.location.copy(country = v)) } }) })
    val latT = stringResource(R.string.loc_latitude)
    ValueRow("lat", latT, "%.4f".format(java.util.Locale.ROOT, loc.latitude), {
        s.open(DialogSpec.TextInput(latT, loc.latitude.toString(), KeyboardType.Decimal, Validators::latitude) { v ->
            s.update { it.copy(location = it.location.copy(latitude = v.toDouble())) }
        })
    })
    val lonT = stringResource(R.string.loc_longitude)
    ValueRow("lon", lonT, "%.4f".format(java.util.Locale.ROOT, loc.longitude), {
        s.open(DialogSpec.TextInput(lonT, loc.longitude.toString(), KeyboardType.Decimal, Validators::longitude) { v ->
            s.update { it.copy(location = it.location.copy(longitude = v.toDouble())) }
        })
    })
    ToggleRow("devtz", stringResource(R.string.loc_device_tz), loc.useDeviceTimeZone, { v -> s.update { it.copy(location = it.location.copy(useDeviceTimeZone = v)) } })
    if (!loc.useDeviceTimeZone) {
        val tzT = stringResource(R.string.loc_timezone)
        ValueRow("tz", tzT, loc.timeZoneId, {
            val zones = (CityPresets.ZONES + loc.timeZoneId).distinct().sorted()
            s.open(DialogSpec.Choice(tzT, zones, zones.indexOf(loc.timeZoneId)) { i -> s.update { it.copy(location = it.location.copy(timeZoneId = zones[i])) } })
        })
    }
}

@Composable
private fun methodLabel(m: CalculationMethod): String = stringResource(
    when (m) {
        CalculationMethod.DUBAI -> R.string.method_DUBAI
        CalculationMethod.MUSLIM_WORLD_LEAGUE -> R.string.method_MUSLIM_WORLD_LEAGUE
        CalculationMethod.EGYPTIAN -> R.string.method_EGYPTIAN
        CalculationMethod.KARACHI -> R.string.method_KARACHI
        CalculationMethod.UMM_AL_QURA -> R.string.method_UMM_AL_QURA
        CalculationMethod.MOON_SIGHTING_COMMITTEE -> R.string.method_MOON_SIGHTING_COMMITTEE
        CalculationMethod.NORTH_AMERICA -> R.string.method_NORTH_AMERICA
        CalculationMethod.KUWAIT -> R.string.method_KUWAIT
        CalculationMethod.QATAR -> R.string.method_QATAR
        CalculationMethod.SINGAPORE -> R.string.method_SINGAPORE
        CalculationMethod.TURKEY -> R.string.method_TURKEY
        CalculationMethod.TEHRAN -> R.string.method_TEHRAN
        CalculationMethod.CUSTOM -> R.string.method_CUSTOM
    },
)

@Composable
fun methodLabels(): List<String> = CalculationMethod.entries.map { methodLabel(it) }

@Composable
fun madhabLabels(): List<String> = listOf(stringResource(R.string.pr_madhab_standard), stringResource(R.string.pr_madhab_hanafi))

@Composable
private fun PrayerPage(s: PageScope) {
    val pr = s.settings.prayer
    val methodT = stringResource(R.string.pr_method)
    val labels = methodLabels()
    ValueRow("method", methodT, methodLabel(pr.method), {
        s.open(DialogSpec.Choice(methodT, labels, pr.method.ordinal) { i -> s.update { it.copy(prayer = it.prayer.copy(method = CalculationMethod.entries[i])) } })
    })
    if (pr.method == CalculationMethod.CUSTOM) {
        StepperRow("cfajr", stringResource(R.string.pr_custom_fajr), num(pr.customFajrAngle) + "°",
            { s.update { it.copy(prayer = it.prayer.copy(customFajrAngle = ((it.prayer.customFajrAngle - 0.1) * 10).roundToInt() / 10.0)) } },
            { s.update { it.copy(prayer = it.prayer.copy(customFajrAngle = ((it.prayer.customFajrAngle + 0.1) * 10).roundToInt() / 10.0)) } })
        StepperRow("cisha", stringResource(R.string.pr_custom_isha), num(pr.customIshaAngle) + "°",
            { s.update { it.copy(prayer = it.prayer.copy(customIshaAngle = ((it.prayer.customIshaAngle - 0.1) * 10).roundToInt() / 10.0)) } },
            { s.update { it.copy(prayer = it.prayer.copy(customIshaAngle = ((it.prayer.customIshaAngle + 0.1) * 10).roundToInt() / 10.0)) } })
        StepperRow("cint", stringResource(R.string.pr_custom_isha_interval), minutes(pr.customIshaIntervalMinutes),
            { s.update { it.copy(prayer = it.prayer.copy(customIshaIntervalMinutes = clamp(it.prayer.customIshaIntervalMinutes - 5, 0, 180))) } },
            { s.update { it.copy(prayer = it.prayer.copy(customIshaIntervalMinutes = clamp(it.prayer.customIshaIntervalMinutes + 5, 0, 180))) } })
    }
    val madhabT = stringResource(R.string.pr_madhab)
    val mLabels = madhabLabels()
    ValueRow("madhab", madhabT, mLabels[pr.madhab.ordinal], {
        s.open(DialogSpec.Choice(madhabT, mLabels, pr.madhab.ordinal) { i -> s.update { it.copy(prayer = it.prayer.copy(madhab = Madhab.entries[i])) } })
    })
    val hlT = stringResource(R.string.pr_high_lat)
    val hl = listOf(stringResource(R.string.pr_hl_auto), stringResource(R.string.pr_hl_middle), stringResource(R.string.pr_hl_seventh), stringResource(R.string.pr_hl_twilight))
    ValueRow("hl", hlT, hl[pr.highLatitudeRule.ordinal], {
        s.open(DialogSpec.Choice(hlT, hl, pr.highLatitudeRule.ordinal) { i -> s.update { it.copy(prayer = it.prayer.copy(highLatitudeRule = HighLatitudeRule.entries[i])) } })
    })
    SectionTitle(stringResource(R.string.pr_offset, ""))
    for (p in Prayer.entries) {
        val v = pr.offsets[p]
        StepperRow("off-$p", stringResource(R.string.pr_offset, Labels.prayer(p)), signedMinutes(v),
            { s.update { it.copy(prayer = it.prayer.copy(offsets = it.prayer.offsets.with(p, clamp(it.prayer.offsets[p] - 1, -30, 30)))) } },
            { s.update { it.copy(prayer = it.prayer.copy(offsets = it.prayer.offsets.with(p, clamp(it.prayer.offsets[p] + 1, -30, 30)))) } })
    }
    SectionTitle(stringResource(R.string.pr_hijri_adjust))
    StepperRow("hijri", stringResource(R.string.pr_hijri_adjust), stringResource(R.string.days_value, num(if (pr.hijriAdjustmentDays > 0) "+${pr.hijriAdjustmentDays}" else pr.hijriAdjustmentDays.toString())),
        { s.update { it.copy(prayer = it.prayer.copy(hijriAdjustmentDays = clamp(it.prayer.hijriAdjustmentDays - 1, -3, 3))) } },
        { s.update { it.copy(prayer = it.prayer.copy(hijriAdjustmentDays = clamp(it.prayer.hijriAdjustmentDays + 1, -3, 3))) } },
        subtitle = stringResource(R.string.pr_hijri_adjust_hint))
    ToggleRow("hijriMaghrib", stringResource(R.string.pr_hijri_maghrib), pr.hijriAdvanceAtMaghrib, { v -> s.update { it.copy(prayer = it.prayer.copy(hijriAdvanceAtMaghrib = v)) } })
    ToggleRow("sunriseCd", stringResource(R.string.pr_sunrise_countdown), pr.countdownToSunrise, { v -> s.update { it.copy(prayer = it.prayer.copy(countdownToSunrise = v)) } })
}

@Composable
private fun IqamahPage(s: PageScope) {
    val iq = s.settings.iqamah
    ToggleRow("iqOn", stringResource(R.string.iq_enabled), iq.enabled, { v -> s.update { it.copy(iqamah = it.iqamah.copy(enabled = v)) } })
    if (!iq.enabled) return
    ToggleRow("iqCd", stringResource(R.string.iq_countdown), iq.countdownEnabled, { v -> s.update { it.copy(iqamah = it.iqamah.copy(countdownEnabled = v)) } })
    for (p in Prayer.SALAH) {
        val cfg = iq.configFor(p)!!
        val name = Labels.prayer(p)
        SectionTitle(stringResource(R.string.iq_mode, name))
        val modeT = stringResource(R.string.iq_mode, name)
        val modes = listOf(stringResource(R.string.iq_mode_offset), stringResource(R.string.iq_mode_fixed))
        ValueRow("iqm-$p", modeT, modes[cfg.rule.mode.ordinal], {
            s.open(DialogSpec.Choice(modeT, modes, cfg.rule.mode.ordinal) { i ->
                s.update { st ->
                    val c = st.iqamah.configFor(p)!!
                    val mode = IqamahMode.entries[i]
                    val fixed = if (mode == IqamahMode.FIXED && c.rule.fixedTime.isBlank()) defaultFixed(st, p) else c.rule.fixedTime
                    st.copy(iqamah = st.iqamah.withConfig(p, c.copy(rule = c.rule.copy(mode = mode, fixedTime = fixed))))
                }
            })
        })
        StepperRow("iqo-$p", stringResource(R.string.iq_offset, name), minutes(cfg.rule.offsetMinutes),
            { s.update { st -> st.iqamahOffset(p, -1) } }, { s.update { st -> st.iqamahOffset(p, +1) } })
        if (cfg.rule.mode == IqamahMode.FIXED) {
            val fixedT = stringResource(R.string.iq_fixed, name)
            ValueRow("iqf-$p", fixedT, cfg.rule.fixedTime, {
                s.open(DialogSpec.Time(fixedT, hm(cfg.rule.fixedTime), allowClear = false) { t ->
                    if (t != null) s.update { st ->
                        val c = st.iqamah.configFor(p)!!
                        st.copy(iqamah = st.iqamah.withConfig(p, c.copy(rule = c.rule.copy(fixedTime = TimeText.formatHm(t)))))
                    }
                })
            })
        }
        if (p != Prayer.DHUHR) {
            // Friday variation (e.g. later Isha on Friday nights)
            val friday = cfg.weekdayOverrides[5]
            ToggleRow("iqfri-$p", stringResource(R.string.iq_friday_override, name), friday != null, { on ->
                s.update { st ->
                    val c = st.iqamah.configFor(p)!!
                    val o = if (on) c.weekdayOverrides + (5 to c.rule) else c.weekdayOverrides - 5
                    st.copy(iqamah = st.iqamah.withConfig(p, c.copy(weekdayOverrides = o)))
                }
            })
            if (friday != null) {
                StepperRow("iqfrio-$p", stringResource(R.string.iq_offset, name) + " · " + Labels.weekdayFriday(), minutes(friday.offsetMinutes),
                    { s.update { st -> st.iqamahFridayOffset(p, -1) } }, { s.update { st -> st.iqamahFridayOffset(p, +1) } })
            }
        }
    }
}

private fun defaultFixed(st: SalahSettings, p: Prayer): String = when (p) {
    Prayer.FAJR -> "05:45"; Prayer.DHUHR -> "12:45"; Prayer.ASR -> "15:45"; Prayer.MAGHRIB -> "18:15"; else -> "19:45"
}

private fun SalahSettings.iqamahOffset(p: Prayer, d: Int): SalahSettings {
    val c = iqamah.configFor(p)!!
    return copy(iqamah = iqamah.withConfig(p, c.copy(rule = c.rule.copy(offsetMinutes = (c.rule.offsetMinutes + d).coerceIn(0, 90)))))
}

private fun SalahSettings.iqamahFridayOffset(p: Prayer, d: Int): SalahSettings {
    val c: IqamahPrayerConfig = iqamah.configFor(p)!!
    val f = c.weekdayOverrides[5] ?: return this
    return copy(iqamah = iqamah.withConfig(p, c.copy(weekdayOverrides = c.weekdayOverrides + (5 to f.copy(mode = IqamahMode.OFFSET, offsetMinutes = (f.offsetMinutes + d).coerceIn(0, 90))))))
}

@Composable
private fun JumuahPage(s: PageScope) {
    val j = s.settings.jumuah
    ToggleRow("juOn", stringResource(R.string.ju_enabled), j.enabled, { v ->
        s.update { it.copy(jumuah = it.jumuah.copy(enabled = v, times = it.jumuah.times.ifEmpty { listOf("12:30") })) }
    })
    j.times.forEachIndexed { i, t ->
        val title = stringResource(R.string.ju_time, num(i + 1))
        ValueRow("ju-$i", title, t, {
            s.open(DialogSpec.Time(title, hm(t), allowClear = j.times.size > 1) { nt ->
                s.update { st ->
                    val list = st.jumuah.times.toMutableList()
                    if (nt == null) list.removeAt(i) else list[i] = TimeText.formatHm(nt)
                    st.copy(jumuah = st.jumuah.copy(times = list))
                }
            })
        })
    }
    if (j.times.size < 4) {
        val addT = stringResource(R.string.ju_add)
        ActionRow("juAdd", addT, {
            s.open(DialogSpec.Time(addT, LocalTime.of(13, 30), allowClear = false) { nt ->
                if (nt != null) s.update { st -> st.copy(jumuah = st.jumuah.copy(enabled = true, times = st.jumuah.times + TimeText.formatHm(nt))) }
            })
        })
    }
    StepperRow("juDur", stringResource(R.string.ju_duration), minutes(j.durationMinutes),
        { s.update { it.copy(jumuah = it.jumuah.copy(durationMinutes = clamp(it.jumuah.durationMinutes - 5, 15, 90))) } },
        { s.update { it.copy(jumuah = it.jumuah.copy(durationMinutes = clamp(it.jumuah.durationMinutes + 5, 15, 90))) } })
}

@Composable
private fun RamadanEidPage(s: PageScope) {
    val r = s.settings.ramadan
    val e = s.settings.eid
    val modes = listOf(stringResource(R.string.auto), stringResource(R.string.on), stringResource(R.string.off))
    val rT = stringResource(R.string.ra_mode)
    ValueRow("raMode", rT, modes[r.mode.ordinal], { s.open(DialogSpec.Choice(rT, modes, r.mode.ordinal) { i -> s.update { it.copy(ramadan = it.ramadan.copy(mode = ModeSwitch.entries[i])) } }) })
    StepperRow("imsak", stringResource(R.string.ra_imsak), minutes(r.imsakMinutesBeforeFajr),
        { s.update { it.copy(ramadan = it.ramadan.copy(imsakMinutesBeforeFajr = clamp(it.ramadan.imsakMinutesBeforeFajr - 1, 0, 30))) } },
        { s.update { it.copy(ramadan = it.ramadan.copy(imsakMinutesBeforeFajr = clamp(it.ramadan.imsakMinutesBeforeFajr + 1, 0, 30))) } })
    ToggleRow("raProg", stringResource(R.string.ra_progress), r.showFastingProgress, { v -> s.update { it.copy(ramadan = it.ramadan.copy(showFastingProgress = v)) } })
    SectionTitle(stringResource(R.string.eid_enabled))
    ToggleRow("eidOn", stringResource(R.string.eid_enabled), e.enabled, { v -> s.update { it.copy(eid = it.eid.copy(enabled = v)) } })
    if (!e.enabled) return
    val auto = stringResource(R.string.eid_time_auto, num(e.prayerMinutesAfterSunrise))
    for ((key, isFitr) in listOf("fitr" to true, "adha" to false)) {
        val tT = stringResource(if (isFitr) R.string.eid_fitr_time else R.string.eid_adha_time)
        val cur = if (isFitr) e.fitrPrayerTime else e.adhaPrayerTime
        ValueRow("eidT-$key", tT, cur.ifBlank { auto }, {
            s.open(DialogSpec.Time(tT, hm(cur) ?: LocalTime.of(6, 15), allowClear = true) { t ->
                val v = t?.let(TimeText::formatHm) ?: ""
                s.update { st -> st.copy(eid = if (isFitr) st.eid.copy(fitrPrayerTime = v) else st.eid.copy(adhaPrayerTime = v)) }
            })
        })
        val dT = stringResource(if (isFitr) R.string.eid_fitr_date else R.string.eid_adha_date)
        val curD = if (isFitr) e.fitrDate else e.adhaDate
        ValueRow("eidD-$key", dT, curD.ifBlank { stringResource(R.string.auto) }, {
            s.open(DialogSpec.TextInput(dT, curD, KeyboardType.Text, Validators::date) { v ->
                s.update { st -> st.copy(eid = if (isFitr) st.eid.copy(fitrDate = v) else st.eid.copy(adhaDate = v)) }
            })
        })
    }
    StepperRow("eidCd", stringResource(R.string.eid_countdown_days), stringResource(R.string.days_value, num(e.countdownDays)),
        { s.update { it.copy(eid = it.eid.copy(countdownDays = clamp(it.eid.countdownDays - 1, 0, 30))) } },
        { s.update { it.copy(eid = it.eid.copy(countdownDays = clamp(it.eid.countdownDays + 1, 0, 30))) } })
    val enT = stringResource(R.string.eid_message_en)
    ValueRow("eidEn", enT, e.messageEnglish, { s.open(DialogSpec.TextInput(enT, e.messageEnglish) { v -> s.update { it.copy(eid = it.eid.copy(messageEnglish = v)) } }) })
    val arT = stringResource(R.string.eid_message_ar)
    ValueRow("eidAr", arT, e.messageArabic, { s.open(DialogSpec.TextInput(arT, e.messageArabic) { v -> s.update { it.copy(eid = it.eid.copy(messageArabic = v)) } }) })
}

@Composable
fun themeLabels() = ThemeId.entries.map {
    stringResource(when (it) {
        ThemeId.MIDNIGHT_TEAL -> R.string.theme_MIDNIGHT_TEAL
        ThemeId.DESERT_NIGHT -> R.string.theme_DESERT_NIGHT
        ThemeId.EMERALD -> R.string.theme_EMERALD
        ThemeId.HIGH_CONTRAST -> R.string.theme_HIGH_CONTRAST
    })
}

@Composable
private fun DisplayPage(s: PageScope) {
    val d = s.settings.display
    val st = s.settings.states
    ToggleRow("large", stringResource(R.string.di_large), d.largeText, { v -> s.update { it.copy(display = it.display.copy(largeText = v)) } },
        subtitle = stringResource(R.string.di_large_sub))
    val themeT = stringResource(R.string.di_theme)
    val themes = themeLabels()
    ValueRow("theme", themeT, themes[d.theme.ordinal], { s.open(DialogSpec.Choice(themeT, themes, d.theme.ordinal) { i -> s.update { it.copy(display = it.display.copy(theme = ThemeId.entries[i])) } }) })
    ToggleRow("24h", stringResource(R.string.di_24h), d.use24HourClock, { v -> s.update { it.copy(display = it.display.copy(use24HourClock = v)) } })
    ToggleRow("secs", stringResource(R.string.di_seconds), d.showSeconds, { v -> s.update { it.copy(display = it.display.copy(showSeconds = v)) } })
    val csT = stringResource(R.string.di_clock_style)
    val cs = listOf(stringResource(R.string.clock_THIN), stringResource(R.string.clock_BOLD))
    ValueRow("cstyle", csT, cs[d.clockStyle.ordinal], { s.open(DialogSpec.Choice(csT, cs, d.clockStyle.ordinal) { i -> s.update { it.copy(display = it.display.copy(clockStyle = ClockStyle.entries[i])) } }) })
    val anT = stringResource(R.string.di_animation)
    val an = listOf(stringResource(R.string.anim_FULL), stringResource(R.string.anim_REDUCED), stringResource(R.string.anim_OFF))
    ValueRow("anim", anT, an[d.animation.ordinal], { s.open(DialogSpec.Choice(anT, an, d.animation.ordinal) { i -> s.update { it.copy(display = it.display.copy(animation = AnimationLevel.entries[i])) } }) })
    StepperRow("bright", stringResource(R.string.di_brightness), stringResource(R.string.percent_value, num((d.brightness * 100).roundToInt())),
        { s.update { it.copy(display = it.display.copy(brightness = ((it.display.brightness - 0.05f) * 20).roundToInt() / 20f)) } },
        { s.update { it.copy(display = it.display.copy(brightness = ((it.display.brightness + 0.05f) * 20).roundToInt() / 20f)) } })
    StepperRow("overscan", stringResource(R.string.di_overscan), stringResource(R.string.percent_value, num(d.overscanPercent)),
        { s.update { it.copy(display = it.display.copy(overscanPercent = clamp(it.display.overscanPercent - 1, 0, 6))) } },
        { s.update { it.copy(display = it.display.copy(overscanPercent = clamp(it.display.overscanPercent + 1, 0, 6))) } })
    val nuT = stringResource(R.string.di_numerals)
    val nu = listOf(stringResource(R.string.num_WESTERN), stringResource(R.string.num_ARABIC_INDIC))
    ValueRow("numerals", nuT, nu[d.numerals.ordinal], { s.open(DialogSpec.Choice(nuT, nu, d.numerals.ordinal) { i -> s.update { it.copy(display = it.display.copy(numerals = Numerals.entries[i])) } }) })
    ToggleRow("bilingual", stringResource(R.string.di_bilingual), d.bilingualNames, { v -> s.update { it.copy(display = it.display.copy(bilingualNames = v)) } })
    ToggleRow("burnin", stringResource(R.string.di_burnin), d.burnInProtection, { v -> s.update { it.copy(display = it.display.copy(burnInProtection = v)) } })
    ToggleRow("tvHint", stringResource(R.string.di_watch_tv_hint), d.showWatchTvHint, { v -> s.update { it.copy(display = it.display.copy(showWatchTvHint = v)) } })
    SectionTitle(stringResource(R.string.di_adhan_screen))
    StepperRow("pre", stringResource(R.string.di_pre_minutes), minutes(st.prePrayerMinutes),
        { s.update { it.copy(states = it.states.copy(prePrayerMinutes = clamp(it.states.prePrayerMinutes - 1, 0, 60))) } },
        { s.update { it.copy(states = it.states.copy(prePrayerMinutes = clamp(it.states.prePrayerMinutes + 1, 0, 60))) } })
    ToggleRow("adhanScreen", stringResource(R.string.di_adhan_screen), st.prayerTimeScreen, { v -> s.update { it.copy(states = it.states.copy(prayerTimeScreen = v)) } })
    StepperRow("adhanMin", stringResource(R.string.di_adhan_minutes), minutes(st.adhanDisplayMinutes),
        { s.update { it.copy(states = it.states.copy(adhanDisplayMinutes = clamp(it.states.adhanDisplayMinutes - 1, 1, 15))) } },
        { s.update { it.copy(states = it.states.copy(adhanDisplayMinutes = clamp(it.states.adhanDisplayMinutes + 1, 1, 15))) } })
    StepperRow("prayMin", stringResource(R.string.di_prayer_minutes), minutes(st.prayerDurationMinutes),
        { s.update { it.copy(states = it.states.copy(prayerDurationMinutes = clamp(it.states.prayerDurationMinutes - 1, 3, 30))) } },
        { s.update { it.copy(states = it.states.copy(prayerDurationMinutes = clamp(it.states.prayerDurationMinutes + 1, 3, 30))) } })
    StepperRow("postMin", stringResource(R.string.di_post_minutes), minutes(st.postPrayerMinutes),
        { s.update { it.copy(states = it.states.copy(postPrayerMinutes = clamp(it.states.postPrayerMinutes - 1, 0, 30))) } },
        { s.update { it.copy(states = it.states.copy(postPrayerMinutes = clamp(it.states.postPrayerMinutes + 1, 0, 30))) } })
    ToggleRow("dimPrayer", stringResource(R.string.di_dim_prayer), st.dimDuringPrayer, { v -> s.update { it.copy(states = it.states.copy(dimDuringPrayer = v)) } })
}

/** Live, scaled-down copy of the main screen with the current theme (updates as parts change). */
@Composable
private fun ThemePreview(s: PageScope) {
    val frame = s.vm.frame.collectAsState().value ?: return
    val weather = s.vm.weather.view.collectAsState().value
    val photos = s.vm.backgrounds.photos.collectAsState().value
    val p = com.salahview.tv.ui.theme.LocalPalette.current
    val scale = 0.42f
    androidx.compose.foundation.layout.Box(
        Modifier.padding(vertical = 6.dp).size((960 * scale).dp, (540 * scale).dp)
            .border(1.dp, p.surfaceBorder, androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp)),
    ) {
        androidx.compose.foundation.layout.Box(
            Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).requiredSize(960.dp, 540.dp)
                .graphicsLayer { scaleX = scale; scaleY = scale; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f) },
        ) {
            com.salahview.tv.ui.dashboard.Dashboard(frame, s.settings, weather, null, photos = photos)
        }
    }
}

@Composable
private fun ExtrasPage(s: PageScope) {
    val x = s.settings.extras
    ToggleRow("exSpecial", stringResource(R.string.ex_special), x.specialDays, { v -> s.update { it.copy(extras = it.extras.copy(specialDays = v)) } })
    val cityT = stringResource(R.string.ex_city)
    val cities = com.salahview.tv.data.CityPresets.ALL
    val names = listOf(stringResource(R.string.off)) + cities.map { (if (com.salahview.tv.ui.theme.LocalUi.current.isRtl) it.cityArabic else it.city) + " · " + it.country }
    val current = x.secondCity?.let { sc -> cities.indexOfFirst { it.city == sc.city && it.zone == sc.timeZoneId } + 1 } ?: 0
    ValueRow("exCity", cityT, names[current.coerceAtLeast(0)], {
        s.open(DialogSpec.Choice(cityT, names, current.coerceAtLeast(0)) { i ->
            s.update { st ->
                val c = cities.getOrNull(i - 1)
                st.copy(extras = st.extras.copy(secondCity = c?.let {
                    com.salahview.core.settings.SecondCity(it.city, it.cityArabic, it.latitude, it.longitude, it.zone,
                        it.method ?: com.salahview.core.prayer.CalculationMethod.MUSLIM_WORLD_LEAGUE, it.madhab ?: com.salahview.core.prayer.Madhab.STANDARD)
                }))
            }
        })
    })
    InfoText(stringResource(R.string.ex_city_hint))
    SectionTitle(stringResource(R.string.ex_messages))
    val now = System.currentTimeMillis()
    val active = com.salahview.core.settings.FamilyMessage.active(s.settings.messages, now)
    if (active.isEmpty()) InfoText(stringResource(R.string.ex_messages_none))
    active.forEach { m ->
        ActionRow("msg-${m.id}", stringResource(R.string.msg_delete, m.text.take(40)), {
            s.update { st -> st.copy(messages = st.messages.filterNot { it.id == m.id }) }
        }, subtitle = m.from.ifBlank { null }, danger = true)
    }
    InfoText(stringResource(R.string.ex_messages_hint))
}

@Composable
private fun KhutbahPage(s: PageScope) {
    val k = s.settings.khutbah
    val ui = LocalUi.current
    val sel = k.selected
    if (k.sources.isEmpty()) {
        InfoText(stringResource(R.string.kh_none))
    } else {
        val srcT = stringResource(R.string.kh_source)
        val names = k.sources.map { it.name }
        val idx = k.sources.indexOf(sel).coerceAtLeast(0)
        ValueRow("khSrc", srcT, names[idx], {
            s.open(DialogSpec.Choice(srcT, names, idx) { i -> s.update { it.copy(khutbah = it.khutbah.copy(selectedId = it.khutbah.sources.getOrNull(i)?.id)) } })
        })
        ActionRow("khPlay", stringResource(R.string.kh_listen_now), { s.vm.playKhutbah() })
    }
    val linkT = stringResource(R.string.kh_add_link)
    val badUrl = stringResource(R.string.kh_bad_url)
    val fullT = stringResource(R.string.kh_full)
    if (k.sources.size < com.salahview.core.settings.KhutbahSettings.MAX_SOURCES) {
        ActionRow("khAdd", linkT, {
            s.open(DialogSpec.TextInput(linkT, "https://", androidx.compose.ui.text.input.KeyboardType.Uri,
                validate = { if (com.salahview.core.settings.KhutbahLinks.isAllowedUrl(it.trim())) null else badUrl }) { url ->
                s.vm.addKhutbahLink(url.trim())
            })
        }, subtitle = stringResource(R.string.kh_add_link_hint))
    } else {
        InfoText(fullT)
    }
    if (k.sources.isNotEmpty()) {
        val rmT = stringResource(R.string.kh_remove)
        ActionRow("khRemove", rmT, {
            s.open(DialogSpec.Choice(rmT, k.sources.map { it.name }, -1) { i -> k.sources.getOrNull(i)?.let { s.vm.removeKhutbahSource(it.id) } })
        }, danger = true)
    }
    SectionTitle(stringResource(R.string.kh_friday))
    ToggleRow("khAuto", stringResource(R.string.kh_auto), k.autoPlayFriday, { v -> s.update { it.copy(khutbah = it.khutbah.copy(autoPlayFriday = v)) } })
    if (k.autoPlayFriday) {
        val timeT = stringResource(R.string.kh_auto_time)
        val t = hm(k.autoPlayTime)
        ValueRow("khTime", timeT, t?.let { Formats.clock(it, ui.use24h, ui.numerals) } ?: k.autoPlayTime, {
            s.open(DialogSpec.Time(timeT, t, allowClear = false) { nt ->
                if (nt != null) s.update { it.copy(khutbah = it.khutbah.copy(autoPlayTime = TimeText.formatHm(nt))) }
            })
        })
    }
    StepperRow("khVol", stringResource(R.string.au_volume), stringResource(R.string.percent_value, num((k.volume * 100).roundToInt())),
        { s.update { it.copy(khutbah = it.khutbah.copy(volume = (((it.khutbah.volume - 0.05f) * 20).roundToInt() / 20f).coerceIn(0.05f, 1f))) } },
        { s.update { it.copy(khutbah = it.khutbah.copy(volume = (((it.khutbah.volume + 0.05f) * 20).roundToInt() / 20f).coerceIn(0.05f, 1f))) } })
    InfoText(stringResource(R.string.kh_phone_hint))
}

@Composable
private fun ThemePage(s: PageScope) {
    val l = s.settings.layout
    InfoText(stringResource(R.string.th_hint))
    ThemePreview(s)
    val presetT = stringResource(R.string.th_preset)
    val presets = listOf(R.string.preset_CLASSIC, R.string.preset_FOCUS, R.string.preset_MASJID_BOARD, R.string.preset_NIGHT_MOSQUE,
        R.string.preset_PURPLE_HALO, R.string.preset_GOLDEN_LANTERN, R.string.preset_AURORA, R.string.preset_CUSTOM).map { stringResource(it) }
    ValueRow("thPreset", presetT, presets[l.preset.ordinal], {
        s.open(DialogSpec.Choice(presetT, presets, l.preset.ordinal) { i -> s.update { LayoutPresets.apply(it, LayoutPreset.entries[i]) } })
    })
    fun custom(f: (LayoutSettings) -> LayoutSettings) = s.update { it.copy(layout = f(it.layout).copy(preset = LayoutPreset.CUSTOM)) }
    @Composable
    fun part(key: String, title: Int, names: List<Int>, current: Int, set: (Int) -> Unit) {
        val t = stringResource(title)
        val opts = names.map { stringResource(it) }
        ValueRow(key, t, opts[current], { s.open(DialogSpec.Choice(t, opts, current) { i -> set(i) }) })
    }
    part("thClock", R.string.th_clock, listOf(R.string.clock_LEFT, R.string.clock_CENTER), l.clockPosition.ordinal) { i ->
        custom { it.copy(clockPosition = ClockPosition.entries[i]) }
    }
    part("thNext", R.string.th_next, listOf(R.string.next_ARCH, R.string.next_GLASS_CARD, R.string.next_GOLD_FRAME, R.string.next_RING, R.string.next_LARGE_TEXT),
        l.nextPrayerStyle.ordinal) { i -> custom { it.copy(nextPrayerStyle = NextPrayerStyle.entries[i]) } }
    part("thList", R.string.th_list, listOf(R.string.list_STRIP, R.string.list_TABLE, R.string.list_TIMELINE, R.string.list_GRID, R.string.list_ARCADE),
        l.prayerListStyle.ordinal) { i -> custom { it.copy(prayerListStyle = PrayerListStyle.entries[i]) } }
    part("thContent", R.string.th_content, listOf(R.string.cpos_UNDER_CLOCK, R.string.cpos_BOTTOM, R.string.cpos_HIDDEN),
        l.contentPosition.ordinal) { i -> custom { it.copy(contentPosition = ContentPosition.entries[i]) } }
    part("thAccent", R.string.th_accent, listOf(R.string.accent_THEME, R.string.accent_GOLD, R.string.accent_TEAL, R.string.accent_PURPLE,
        R.string.accent_ROSE, R.string.accent_GREEN), l.accent.ordinal) { i -> custom { it.copy(accent = Accent.entries[i]) } }
}

@Composable
private fun BackgroundPage(s: PageScope) {
    val b = s.settings.background
    val styleT = stringResource(R.string.bg_style)
    val styles = listOf(R.string.bg_PATTERN, R.string.bg_SCENE, R.string.bg_PHOTO, R.string.bg_PLAIN).map { stringResource(it) }
    ValueRow("bgStyle", styleT, styles[b.style.ordinal], {
        s.open(DialogSpec.Choice(styleT, styles, b.style.ordinal) { i -> s.update { it.copy(background = it.background.copy(style = BackgroundStyle.entries[i])) } })
    })
    when (b.style) {
        BackgroundStyle.SCENE -> {
            val sceneT = stringResource(R.string.bg_scene)
            val scenes = listOf(R.string.scene_BY_PRAYER_TIME, R.string.scene_MOSQUE_DUSK, R.string.scene_NIGHT_CRESCENT,
                R.string.scene_DUNES, R.string.scene_ARCHES, R.string.scene_DAWN, R.string.scene_NIGHT_MOSQUE_WATER,
                R.string.scene_PURPLE_HALO, R.string.scene_LANTERN_ARCH, R.string.scene_AURORA).map { stringResource(it) }
            ValueRow("bgScene", sceneT, scenes[b.scene.ordinal], {
                s.open(DialogSpec.Choice(sceneT, scenes, b.scene.ordinal) { i -> s.update { it.copy(background = it.background.copy(scene = BackgroundScene.entries[i])) } })
            })
        }
        BackgroundStyle.PHOTO -> {
            val count = s.vm.backgrounds.photos.collectAsState().value.size
            InfoText(stringResource(R.string.bg_photos, num(count)))
            StepperRow("bgDim", stringResource(R.string.bg_dim), stringResource(R.string.percent_value, num((b.photoDim * 100).roundToInt())),
                { s.update { it.copy(background = it.background.copy(photoDim = ((it.background.photoDim - 0.05f) * 20).roundToInt() / 20f)) } },
                { s.update { it.copy(background = it.background.copy(photoDim = ((it.background.photoDim + 0.05f) * 20).roundToInt() / 20f)) } })
            ToggleRow("bgSoft", stringResource(R.string.bg_soft), b.photoSoft, { v -> s.update { it.copy(background = it.background.copy(photoSoft = v)) } })
            val steps = listOf(0, 5, 10, 15, 30, 60, 120, 240, 1440)
            StepperRow("bgRotate", stringResource(R.string.bg_rotate),
                if (b.photoRotateMinutes == 0) stringResource(R.string.bg_never) else minutes(b.photoRotateMinutes),
                { s.update { st -> st.copy(background = st.background.copy(photoRotateMinutes = steps.lastOrNull { it < st.background.photoRotateMinutes } ?: 0)) } },
                { s.update { st -> st.copy(background = st.background.copy(photoRotateMinutes = steps.firstOrNull { it > st.background.photoRotateMinutes } ?: 1440)) } })
        }
        BackgroundStyle.PLAIN -> {
            val colT = stringResource(R.string.bg_plain)
            val cols = listOf(R.string.plain_THEME, R.string.plain_BLACK, R.string.plain_NAVY, R.string.plain_GREEN, R.string.plain_MAROON).map { stringResource(it) }
            ValueRow("bgPlain", colT, cols[b.plainColor.ordinal], {
                s.open(DialogSpec.Choice(colT, cols, b.plainColor.ordinal) { i -> s.update { it.copy(background = it.background.copy(plainColor = PlainColor.entries[i])) } })
            })
        }
        BackgroundStyle.PATTERN -> Unit
    }
    if (b.style == BackgroundStyle.PATTERN || b.style == BackgroundStyle.PLAIN) {
        val strengths = listOf(R.string.strength_0, R.string.strength_1, R.string.strength_2, R.string.strength_3).map { stringResource(it) }
        StepperRow("bgPattern", stringResource(R.string.bg_pattern), strengths[b.patternStrength.coerceIn(0, 3)],
            { s.update { it.copy(background = it.background.copy(patternStrength = (it.background.patternStrength - 1).coerceIn(0, 3))) } },
            { s.update { it.copy(background = it.background.copy(patternStrength = (it.background.patternStrength + 1).coerceIn(0, 3))) } })
    }
}

@Composable
private fun NightPage(s: PageScope) {
    val n = s.settings.night
    ToggleRow("nOn", stringResource(R.string.ni_enabled), n.enabled, { v -> s.update { it.copy(night = it.night.copy(enabled = v)) } })
    if (!n.enabled) return
    val startT = stringResource(R.string.ni_start)
    ValueRow("nStart", startT, n.start, { s.open(DialogSpec.Time(startT, hm(n.start), false) { t -> t?.let { v -> s.update { it.copy(night = it.night.copy(start = TimeText.formatHm(v))) } } }) })
    val endT = stringResource(R.string.ni_end)
    ValueRow("nEnd", endT, n.end, { s.open(DialogSpec.Time(endT, hm(n.end), false) { t -> t?.let { v -> s.update { it.copy(night = it.night.copy(end = TimeText.formatHm(v))) } } }) })
    val styleT = stringResource(R.string.ni_style)
    val styles = listOf(stringResource(R.string.night_DIM), stringResource(R.string.night_MINIMAL), stringResource(R.string.night_BLANK))
    ValueRow("nStyle", styleT, styles[n.style.ordinal], { s.open(DialogSpec.Choice(styleT, styles, n.style.ordinal) { i -> s.update { it.copy(night = it.night.copy(style = NightStyle.entries[i])) } }) })
    StepperRow("nBright", stringResource(R.string.ni_brightness), stringResource(R.string.percent_value, num((n.brightness * 100).roundToInt())),
        { s.update { it.copy(night = it.night.copy(brightness = ((it.night.brightness - 0.05f) * 20).roundToInt() / 20f)) } },
        { s.update { it.copy(night = it.night.copy(brightness = ((it.night.brightness + 0.05f) * 20).roundToInt() / 20f)) } })
    StepperRow("nWake", stringResource(R.string.ni_wake), minutes(n.wakeBeforeFajrMinutes),
        { s.update { it.copy(night = it.night.copy(wakeBeforeFajrMinutes = clamp(it.night.wakeBeforeFajrMinutes - 5, 0, 120))) } },
        { s.update { it.copy(night = it.night.copy(wakeBeforeFajrMinutes = clamp(it.night.wakeBeforeFajrMinutes + 5, 0, 120))) } })
}

@Composable
private fun LanguagePage(s: PageScope) {
    ToggleRow("en", stringResource(R.string.lang_english), s.settings.language == AppLanguage.ENGLISH, { s.update { it.copy(language = AppLanguage.ENGLISH) } })
    ToggleRow("ar", stringResource(R.string.lang_arabic), s.settings.language == AppLanguage.ARABIC, { s.update { it.copy(language = AppLanguage.ARABIC) } })
    ToggleRow("ur", stringResource(R.string.lang_urdu), s.settings.language == AppLanguage.URDU, { s.update { it.copy(language = AppLanguage.URDU) } })
}

@Composable
private fun ContentPage(s: PageScope) {
    val c = s.settings.content
    ToggleRow("coOn", stringResource(R.string.co_enabled), c.enabled, { v -> s.update { it.copy(content = it.content.copy(enabled = v)) } })
    if (c.enabled) {
        val scriptT = stringResource(R.string.co_script)
        val scripts = listOf(stringResource(R.string.script_UTHMANI), stringResource(R.string.script_INDOPAK))
        ValueRow("coScript", scriptT, scripts[c.quranScript.ordinal], {
            s.open(DialogSpec.Choice(scriptT, scripts, c.quranScript.ordinal) { i ->
                s.update { it.copy(content = it.content.copy(quranScript = QuranScript.entries[i])) }
            })
        })
        ToggleRow("coQ", stringResource(R.string.co_quran), c.showQuran, { v -> s.update { it.copy(content = it.content.copy(showQuran = v)) } })
        ToggleRow("coD", stringResource(R.string.co_dua), c.showDua, { v -> s.update { it.copy(content = it.content.copy(showDua = v)) } })
        ToggleRow("coDh", stringResource(R.string.co_dhikr), c.showDhikr, { v -> s.update { it.copy(content = it.content.copy(showDhikr = v)) } })
        ToggleRow("coR", stringResource(R.string.co_reminders), c.showReminders, { v -> s.update { it.copy(content = it.content.copy(showReminders = v)) } })
        ToggleRow("coA", stringResource(R.string.co_announcements), c.showAnnouncements, { v -> s.update { it.copy(content = it.content.copy(showAnnouncements = v)) } })
        ToggleRow("coT", stringResource(R.string.co_translation), c.showTranslation, { v -> s.update { it.copy(content = it.content.copy(showTranslation = v)) } })
        StepperRow("coRot", stringResource(R.string.co_rotation), stringResource(R.string.seconds_value, num(c.rotationSeconds)),
            { s.update { it.copy(content = it.content.copy(rotationSeconds = clamp(it.content.rotationSeconds - 5, 15, 600))) } },
            { s.update { it.copy(content = it.content.copy(rotationSeconds = clamp(it.content.rotationSeconds + 5, 15, 600))) } })
    }
    InfoText(stringResource(R.string.co_sources))
}

@Composable
private fun AnnouncementsPage(s: PageScope) {
    val list = s.settings.content.announcements
    if (list.isEmpty()) InfoText(stringResource(R.string.an_empty))
    val delT = stringResource(R.string.delete)
    list.forEach { a ->
        ToggleRow("an-${a.id}", a.text.ifBlank { a.textArabic }, a.enabled, { v ->
            s.update { st -> st.copy(content = st.content.copy(announcements = st.content.announcements.map { if (it.id == a.id) it.copy(enabled = v) else it })) }
        }, subtitle = listOf(a.textArabic, listOf(a.startDate, a.endDate).filter { it.isNotBlank() }.joinToString(" → ")).filter { it.isNotBlank() }.joinToString(" · "))
        ActionRow("and-${a.id}", "$delT · ${a.text.ifBlank { a.textArabic }.take(30)}", {
            s.open(DialogSpec.Confirm(delT, a.text.ifBlank { a.textArabic }, delT) {
                s.update { st -> st.copy(content = st.content.copy(announcements = st.content.announcements.filterNot { it.id == a.id })) }
            })
        })
    }
    val addT = stringResource(R.string.an_add)
    val textT = stringResource(R.string.an_text)
    val arT = stringResource(R.string.an_text_ar)
    ActionRow("anAdd", addT, {
        s.open(DialogSpec.TextInput(textT, "", KeyboardType.Text, Validators::nonBlank) { en ->
            val id = "a" + System.currentTimeMillis().toString(36)
            s.update { st -> st.copy(content = st.content.copy(announcements = st.content.announcements + Announcement(id, en))) }
            s.open(DialogSpec.TextInput(arT, "") { ar ->
                if (ar.isNotBlank()) s.update { st -> st.copy(content = st.content.copy(announcements = st.content.announcements.map { if (it.id == id) it.copy(textArabic = ar) else it })) }
            })
        })
    })
}

@Composable
private fun AudioPage(s: PageScope) {
    val a = s.settings.audio
    val steps = listOf(0, 1, 2, 3, 5, 10, 15)
    StepperRow("auRemind", stringResource(R.string.au_reminder),
        if (a.iqamahReminderMinutes == 0) stringResource(R.string.off) else stringResource(R.string.au_reminder_before, minutes(a.iqamahReminderMinutes)),
        { s.update { st -> st.copy(audio = st.audio.copy(iqamahReminderMinutes = steps.lastOrNull { it < st.audio.iqamahReminderMinutes } ?: 0)) } },
        { s.update { st -> st.copy(audio = st.audio.copy(iqamahReminderMinutes = steps.firstOrNull { it > st.audio.iqamahReminderMinutes } ?: 15)) } })
    SectionTitle(stringResource(R.string.sp_section))
    ToggleRow("spOn", stringResource(R.string.sp_enabled), a.spokenNames, { v -> s.update { it.copy(audio = it.audio.copy(spokenNames = v)) } },
        subtitle = stringResource(R.string.sp_enabled_sub))
    if (a.spokenNames) {
        androidx.compose.runtime.LaunchedEffect(Unit) { s.vm.speaker.warmUp() }
        val voices by s.vm.speaker.voices.collectAsState()
        val voiceT = stringResource(R.string.sp_voice)
        val names = listOf(stringResource(R.string.sp_voice_auto), "اردو", "العربية", "English")
        ValueRow("spVoice", voiceT, names[a.spokenVoice.ordinal], {
            s.open(DialogSpec.Choice(voiceT, names, a.spokenVoice.ordinal) { i -> s.update { it.copy(audio = it.audio.copy(spokenVoice = com.salahview.core.settings.SpokenVoice.entries[i])) } })
        })
        ActionRow("spTest", stringResource(R.string.sp_test), { s.vm.testVoice() })
        val wanted = com.salahview.core.audio.SpokenNames.languages(a.spokenVoice, s.settings.language)
        val v = voices
        InfoText(when {
            v == null -> stringResource(R.string.sp_checking)
            v.isEmpty() || wanted.none { it in v } -> stringResource(R.string.sp_none)
            wanted.first() !in v -> stringResource(R.string.sp_fallback_english)
            else -> stringResource(R.string.sp_ok)
        })
    }
    SectionTitle(stringResource(R.string.sp_adhan_section))
    ToggleRow("auOn", stringResource(R.string.au_enabled), a.enabled, { v -> s.update { it.copy(audio = it.audio.copy(enabled = v)) } })
    val hasCustom = s.vm.audio.hasCustomAudio()
    val srcT = stringResource(R.string.au_source)
    val srcs = listOf(stringResource(R.string.au_chime), stringResource(if (hasCustom) R.string.au_custom else R.string.au_custom_missing))
    ValueRow("auSrc", srcT, srcs[a.source.ordinal], { s.open(DialogSpec.Choice(srcT, srcs, a.source.ordinal) { i -> s.update { it.copy(audio = it.audio.copy(source = AudioSource.entries[i])) } }) })
    for (p in Prayer.SALAH) {
        ToggleRow("au-$p", stringResource(R.string.au_for, Labels.prayer(p)), a.playsFor(p), { v ->
            s.update {
                it.copy(audio = when (p) {
                    Prayer.FAJR -> it.audio.copy(fajr = v); Prayer.DHUHR -> it.audio.copy(dhuhr = v); Prayer.ASR -> it.audio.copy(asr = v)
                    Prayer.MAGHRIB -> it.audio.copy(maghrib = v); else -> it.audio.copy(isha = v)
                })
            }
        })
    }
    StepperRow("auVol", stringResource(R.string.au_volume), stringResource(R.string.percent_value, num((a.volume * 100).roundToInt())),
        { s.update { it.copy(audio = it.audio.copy(volume = ((it.audio.volume - 0.05f) * 20).roundToInt() / 20f)) } },
        { s.update { it.copy(audio = it.audio.copy(volume = ((it.audio.volume + 0.05f) * 20).roundToInt() / 20f)) } })
    ToggleRow("auNight", stringResource(R.string.au_night_mute), a.muteDuringNight, { v -> s.update { it.copy(audio = it.audio.copy(muteDuringNight = v)) } })
    InfoText(stringResource(if (s.vm.audio.hasFajrAudio()) R.string.au_fajr_uploaded else R.string.au_fajr_missing))
    ActionRow("auTest", stringResource(R.string.au_test), { s.vm.testAudio() })
    InfoText(stringResource(R.string.au_hint))
}

@Composable
private fun WeatherPage(s: PageScope) {
    val w = s.settings.weather
    ToggleRow("weOn", stringResource(R.string.we_enabled), w.enabled, { v -> s.update { it.copy(weather = it.weather.copy(enabled = v)) } })
    if (w.enabled) {
        StepperRow("weRef", stringResource(R.string.we_refresh), minutes(w.refreshMinutes),
            { s.update { it.copy(weather = it.weather.copy(refreshMinutes = clamp(it.weather.refreshMinutes - 15, 15, 360))) } },
            { s.update { it.copy(weather = it.weather.copy(refreshMinutes = clamp(it.weather.refreshMinutes + 15, 15, 360))) } })
        val uT = stringResource(R.string.we_unit)
        val units = listOf("°C", "°F")
        ValueRow("weUnit", uT, units[w.unit.ordinal], { s.open(DialogSpec.Choice(uT, units, w.unit.ordinal) { i -> s.update { it.copy(weather = it.weather.copy(unit = TemperatureUnit.entries[i])) } }) })
        ToggleRow("weHum", stringResource(R.string.we_humidity), w.showHumidity, { v -> s.update { it.copy(weather = it.weather.copy(showHumidity = v)) } })
        val urlT = stringResource(R.string.we_url)
        ValueRow("weUrl", urlT, w.baseUrl, { s.open(DialogSpec.TextInput(urlT, w.baseUrl, KeyboardType.Uri, Validators::httpsUrl) { v -> s.update { it.copy(weather = it.weather.copy(baseUrl = v)) } }) })
        val keyT = stringResource(R.string.we_key)
        ValueRow("weKey", keyT, if (w.apiKey.isBlank()) stringResource(R.string.not_set) else "••••" + w.apiKey.takeLast(3), {
            s.open(DialogSpec.TextInput(keyT, "", KeyboardType.Password) { v -> s.update { it.copy(weather = it.weather.copy(apiKey = v)) } })
        })
    }
    InfoText(stringResource(R.string.we_hint))
}

@Composable
private fun KioskPage(s: PageScope) {
    val k = s.settings.kiosk
    val context = LocalContext.current
    ToggleRow("kOn", stringResource(R.string.ki_enabled), k.enabled, { v -> s.update { it.copy(kiosk = it.kiosk.copy(enabled = v)) } }, subtitle = stringResource(R.string.ki_enabled_hint))
    ToggleRow("kBoot", stringResource(R.string.ki_autostart), k.autoStartOnBoot, { v -> s.update { it.copy(kiosk = it.kiosk.copy(autoStartOnBoot = v)) } })
    ToggleRow("kHome", stringResource(R.string.ki_home), k.offerAsHomeApp, { v ->
        s.update { it.copy(kiosk = it.kiosk.copy(offerAsHomeApp = v)) }
        HomeAppToggle.apply(context, v)
    }, subtitle = stringResource(R.string.ki_home_hint))
    SectionTitle(stringResource(R.string.ki_pin))
    InfoText(stringResource(if (k.pinHash.isBlank()) R.string.ki_pin_none else R.string.ki_pin_active))
    val newPinT = stringResource(R.string.pin_new)
    ActionRow("kPin", stringResource(R.string.ki_pin_set), {
        s.open(DialogSpec.Pin(newPinT) { pin ->
            if (!Pin.isValidFormat(pin)) false else {
                val salt = Pin.newSalt()
                s.update { it.copy(kiosk = it.kiosk.copy(pinSalt = salt, pinHash = Pin.hash(pin, salt))) }
                true
            }
        })
    })
    if (k.pinHash.isNotBlank()) {
        ActionRow("kPinRm", stringResource(R.string.ki_pin_remove), { s.update { it.copy(kiosk = it.kiosk.copy(pinHash = "", pinSalt = "")) } })
    }
    SectionTitle(stringResource(R.string.cat_kiosk))
    ActionRow("kSetup", stringResource(R.string.ki_rerun_setup), { s.onRerunSetup() })
    val resetT = stringResource(R.string.ki_reset)
    val resetBody = stringResource(R.string.ki_reset_confirm)
    ActionRow("kReset", resetT, {
        s.open(DialogSpec.Confirm(resetT, resetBody, resetT) {
            HomeAppToggle.apply(context, false)
            s.update { SalahSettings() }
        })
    }, danger = true)
}

@Composable
private fun RemotePage(s: PageScope) {
    val r = s.settings.remoteAdmin
    val state by s.vm.admin.state.collectAsState()
    ToggleRow("raOn", stringResource(R.string.ra_enabled), r.enabled, { v -> s.update { it.copy(remoteAdmin = it.remoteAdmin.copy(enabled = v)) } })
    if (r.enabled) {
        when {
            state.error -> InfoText(stringResource(R.string.ra_failed))
            state.url == null -> InfoText(stringResource(R.string.ra_no_network))
            else -> {
                ValueRow("raUrl", stringResource(R.string.ra_address), state.url!!, { s.vm.admin.refreshAddress() })
                ValueRow("raCode", stringResource(R.string.ra_code), r.pairingCode.chunked(3).joinToString(" "), {})
            }
        }
        ActionRow("raNew", stringResource(R.string.ra_new_code), { s.vm.admin.regeneratePairingCode() })
    }
    InfoText(stringResource(R.string.ra_hint))
}

@Composable
private fun AboutPage(s: PageScope) {
    InfoText("SalahView · " + stringResource(R.string.ab_version, BuildConfig.VERSION_NAME))
    val up = s.vm.updates
    if (up.supported) {
        val state by up.state.collectAsState()
        ToggleRow("upAuto", stringResource(R.string.up_auto), s.settings.updates.autoCheck, { v -> s.update { it.copy(updates = it.updates.copy(autoCheck = v)) } })
        val status = when (val u = state) {
            is com.salahview.tv.update.UpdateState.Checking -> stringResource(R.string.up_checking)
            is com.salahview.tv.update.UpdateState.UpToDate -> stringResource(R.string.up_latest, u.version)
            is com.salahview.tv.update.UpdateState.Available -> stringResource(R.string.update_available, u.release.version)
            is com.salahview.tv.update.UpdateState.Downloading -> stringResource(R.string.update_downloading, u.percent.toString())
            is com.salahview.tv.update.UpdateState.NeedsPermission -> stringResource(R.string.update_allow_install)
            is com.salahview.tv.update.UpdateState.Failed -> stringResource(R.string.update_failed)
            else -> null
        }
        ActionRow("upCheck", stringResource(R.string.up_check), { up.checkNow() }, subtitle = status)
        if (state is com.salahview.tv.update.UpdateState.Available || state is com.salahview.tv.update.UpdateState.NeedsPermission ||
            (state as? com.salahview.tv.update.UpdateState.Failed)?.release != null
        ) {
            val v = (state as? com.salahview.tv.update.UpdateState.Available)?.release?.version
                ?: (state as? com.salahview.tv.update.UpdateState.NeedsPermission)?.release?.version
                ?: (state as? com.salahview.tv.update.UpdateState.Failed)?.release?.version ?: ""
            ActionRow("upInstall", stringResource(R.string.menu_update, v), { up.install() })
        }
    }
    InfoText(stringResource(R.string.ab_privacy))
    InfoText(stringResource(R.string.ab_licenses))
}
