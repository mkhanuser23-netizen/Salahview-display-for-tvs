package com.salahview.tv.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.salahview.core.format.Formats
import com.salahview.core.hijri.HijriDate
import com.salahview.core.prayer.Prayer
import com.salahview.core.settings.Numerals
import com.salahview.core.weather.WeatherCondition
import com.salahview.tv.R
import com.salahview.tv.ui.theme.UiPrefs
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object Labels {
    private val ARABIC = mapOf(
        Prayer.FAJR to "الفجر", Prayer.SUNRISE to "الشروق", Prayer.DHUHR to "الظهر",
        Prayer.ASR to "العصر", Prayer.MAGHRIB to "المغرب", Prayer.ISHA to "العشاء",
    )
    private val ENGLISH = mapOf(
        Prayer.FAJR to "Fajr", Prayer.SUNRISE to "Sunrise", Prayer.DHUHR to "Dhuhr",
        Prayer.ASR to "Asr", Prayer.MAGHRIB to "Maghrib", Prayer.ISHA to "Isha",
    )
    const val JUMUAH_AR = "الجمعة"
    const val JUMUAH_EN = "Jumu'ah"

    fun res(p: Prayer) = when (p) {
        Prayer.FAJR -> R.string.prayer_fajr
        Prayer.SUNRISE -> R.string.prayer_sunrise
        Prayer.DHUHR -> R.string.prayer_dhuhr
        Prayer.ASR -> R.string.prayer_asr
        Prayer.MAGHRIB -> R.string.prayer_maghrib
        Prayer.ISHA -> R.string.prayer_isha
    }

    @Composable
    fun prayer(p: Prayer, jumuah: Boolean = false): String =
        stringResource(if (jumuah && p == Prayer.DHUHR) R.string.prayer_jumuah else res(p))

    /** Name in the *other* language, for bilingual display. */
    fun secondary(p: Prayer, ui: UiPrefs, jumuah: Boolean = false): String {
        val j = jumuah && p == Prayer.DHUHR
        return if (ui.isRtl) (if (j) JUMUAH_EN else ENGLISH.getValue(p)) else (if (j) JUMUAH_AR else ARABIC.getValue(p))
    }

    fun arabic(p: Prayer, jumuah: Boolean = false) = if (jumuah && p == Prayer.DHUHR) JUMUAH_AR else ARABIC.getValue(p)

    private val MONTHS_EN = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    private val MONTHS_AR = listOf("يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر")
    private val DAYS_EN = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    private val DAYS_AR = listOf("الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد")
    private val MONTHS_UR = listOf("جنوری", "فروری", "مارچ", "اپریل", "مئی", "جون", "جولائی", "اگست", "ستمبر", "اکتوبر", "نومبر", "دسمبر")
    private val DAYS_UR = listOf("پیر", "منگل", "بدھ", "جمعرات", "جمعہ", "ہفتہ", "اتوار")

    @Composable
    fun weekdayFriday(): String = com.salahview.tv.ui.theme.LocalUi.current.let {
        if (it.isUrdu) "جمعہ" else if (it.isRtl) "الجمعة" else "Friday"
    }

    fun weekday(d: LocalDate, ui: UiPrefs) = (if (ui.isUrdu) DAYS_UR else if (ui.isRtl) DAYS_AR else DAYS_EN)[d.dayOfWeek.value - 1]

    fun gregorian(d: LocalDate, ui: UiPrefs): String {
        val m = (if (ui.isUrdu) MONTHS_UR else if (ui.isRtl) MONTHS_AR else MONTHS_EN)[d.monthValue - 1]
        return Formats.digits("${d.dayOfMonth} $m ${d.year}", ui.numerals)
    }

    /** "14 May" — used when the top bar is busy (second city shown). */
    fun gregorianShort(d: LocalDate, ui: UiPrefs): String {
        val m = (if (ui.isUrdu) MONTHS_UR else if (ui.isRtl) MONTHS_AR else MONTHS_EN)[d.monthValue - 1]
        return Formats.digits("${d.dayOfMonth} $m", ui.numerals)
    }

    fun hijri(h: HijriDate, ui: UiPrefs): String {
        val m = if (ui.isUrdu) h.monthInfo.urdu else if (ui.isRtl) h.monthInfo.arabic else h.monthInfo.english
        val suffix = if (ui.isUrdu) "ھ" else if (ui.isRtl) "هـ" else "AH"
        return Formats.digits("${h.day} $m ${h.year} $suffix", ui.numerals)
    }

    fun time(i: Instant, zone: ZoneId, ui: UiPrefs): String = Formats.clock(i.atZone(zone).toLocalTime(), ui.use24h, ui.numerals)

    fun amPm(i: Instant, zone: ZoneId, ui: UiPrefs): String? =
        if (ui.use24h) null else amPmText(Formats.isPm(i.atZone(zone).toLocalTime()), ui)

    fun amPmText(pm: Boolean, ui: UiPrefs): String = when {
        ui.isUrdu -> if (pm) "شام" else "صبح"
        ui.isRtl -> if (pm) "م" else "ص"
        else -> if (pm) "PM" else "AM"
    }

    fun number(n: Number, numerals: Numerals) = Formats.digits(n.toString(), numerals)

    @Composable
    fun hm(d: Duration, ui: UiPrefs): String =
        Formats.hoursMinutes(d, stringResource(R.string.unit_h), stringResource(R.string.unit_m), ui.numerals)

    @Composable
    fun daysHm(d: Duration, ui: UiPrefs): String {
        val days = d.toDays()
        return if (days >= 1) Formats.digits("$days", ui.numerals) + stringResource(R.string.unit_d) + " " + hm(d.minusDays(days), ui) else hm(d, ui)
    }

    fun weather(c: WeatherCondition) = when (c) {
        WeatherCondition.CLEAR -> R.string.wx_clear
        WeatherCondition.PARTLY_CLOUDY -> R.string.wx_partly_cloudy
        WeatherCondition.CLOUDY -> R.string.wx_cloudy
        WeatherCondition.FOG -> R.string.wx_fog
        WeatherCondition.DRIZZLE -> R.string.wx_drizzle
        WeatherCondition.RAIN -> R.string.wx_rain
        WeatherCondition.SNOW -> R.string.wx_snow
        WeatherCondition.THUNDER -> R.string.wx_thunder
        WeatherCondition.DUST -> R.string.wx_dust
        WeatherCondition.UNKNOWN -> R.string.wx_unknown
    }
}
