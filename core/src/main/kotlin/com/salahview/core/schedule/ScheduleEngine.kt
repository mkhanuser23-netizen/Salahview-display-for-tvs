package com.salahview.core.schedule

import com.salahview.core.hijri.HijriCalendar
import com.salahview.core.hijri.HijriDate
import com.salahview.core.prayer.CalculationMethod
import com.salahview.core.prayer.CalculationParameters
import com.salahview.core.prayer.Coordinates
import com.salahview.core.prayer.Prayer
import com.salahview.core.prayer.PrayerCalculator
import com.salahview.core.prayer.PrayerTimes
import com.salahview.core.settings.EidType
import com.salahview.core.settings.IqamahMode
import com.salahview.core.settings.IqamahRule
import com.salahview.core.settings.ModeSwitch
import com.salahview.core.settings.SalahSettings
import com.salahview.core.time.TimeText
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Builds [DaySchedule]s from settings. Immutable per settings snapshot and memoised, so
 * the once-per-second UI tick never repeats astronomical work. Create a new engine
 * whenever settings change.
 */
class ScheduleEngine(
    val settings: SalahSettings,
    /** Zone to use when settings say "follow device". */
    deviceZone: ZoneId = ZoneId.systemDefault(),
) {
    val zone: ZoneId = if (settings.location.useDeviceTimeZone) deviceZone
    else TimeText.zoneOrNull(settings.location.timeZoneId) ?: deviceZone

    val coordinates = Coordinates(settings.location.latitude, settings.location.longitude)

    private val cache = object : LinkedHashMap<LocalDate, DaySchedule>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<LocalDate, DaySchedule>?) = size > 8
    }

    fun hijriFor(date: LocalDate): HijriDate = HijriCalendar.fromGregorian(date, settings.prayer.hijriAdjustmentDays)

    fun isRamadan(date: LocalDate): Boolean = when (settings.ramadan.mode) {
        ModeSwitch.ON -> true
        ModeSwitch.OFF -> false
        ModeSwitch.AUTO -> hijriFor(date).isRamadan
    }

    @Synchronized
    fun day(date: LocalDate): DaySchedule = cache.getOrPut(date) { build(date) }

    fun parameters(ramadan: Boolean): CalculationParameters {
        val p = settings.prayer
        val base = if (p.method == CalculationMethod.CUSTOM) {
            CalculationParameters.custom(p.customFajrAngle, p.customIshaAngle, p.customIshaIntervalMinutes, p.madhab)
        } else {
            CalculationParameters(method = p.method, madhab = p.madhab)
        }
        val ishaInterval = if (ramadan && p.method == CalculationMethod.UMM_AL_QURA && p.ummAlQuraRamadanIsha) 120 else base.ishaIntervalMinutes
        return base.copy(
            highLatitudeRule = p.highLatitudeRule,
            shafaq = p.shafaq,
            offsets = p.offsets,
            ishaIntervalMinutes = ishaInterval,
        )
    }

    private fun build(date: LocalDate): DaySchedule {
        val ramadan = isRamadan(date)
        val params = parameters(ramadan)
        var approximated = false
        val times = PrayerCalculator.calculate(date, coordinates, params) ?: run {
            approximated = true
            approximate(date, params)
        }
        val isFriday = date.dayOfWeek == DayOfWeek.FRIDAY
        val events = Prayer.SALAH.map { prayer -> event(date, prayer, times[prayer], isFriday) }
        val imsakMinutes = settings.ramadan.imsakMinutesBeforeFajr.toLong()
        return DaySchedule(
            date = date,
            zone = zone,
            hijri = hijriFor(date),
            times = times,
            events = events,
            isFriday = isFriday,
            isRamadan = ramadan,
            imsak = times.fajr.minus(Duration.ofMinutes(imsakMinutes)),
            approximated = approximated,
        )
    }

    /**
     * Polar day/night: reuse the clock times of the nearest calculable day (searching
     * up to 6 months away), projected onto [date]. Clearly flagged as approximate.
     */
    private fun approximate(date: LocalDate, params: CalculationParameters): PrayerTimes {
        for (delta in 1L..183L) {
            for (candidate in listOf(date.minusDays(delta), date.plusDays(delta))) {
                val t = PrayerCalculator.calculate(candidate, coordinates, params) ?: continue
                fun shift(i: Instant): Instant {
                    val local = i.atZone(zone)
                    return local.toLocalTime().atDate(date.plusDays(local.toLocalDate().toEpochDay() - candidate.toEpochDay()))
                        .atZone(zone).toInstant()
                }
                return PrayerTimes(date, shift(t.fajr), shift(t.sunrise), shift(t.dhuhr), shift(t.asr), shift(t.maghrib), shift(t.isha))
            }
        }
        // Unreachable for valid coordinates; keep a deterministic fallback anyway.
        val noon = date.atTime(12, 0).atZone(zone).toInstant()
        return PrayerTimes(
            date, noon.minusSeconds(6 * 3600), noon.minusSeconds(5 * 3600), noon,
            noon.plusSeconds(3 * 3600), noon.plusSeconds(6 * 3600), noon.plusSeconds(7 * 3600 + 1800),
        )
    }

    private fun event(date: LocalDate, prayer: Prayer, adhan: Instant, isFriday: Boolean): SalahEvent {
        if (prayer == Prayer.DHUHR && isFriday && settings.jumuah.enabled) {
            val jumuah = settings.jumuah.times
                .mapNotNull(TimeText::parseHm)
                .sorted()
                .map { date.atTime(it).atZone(zone).toInstant() }
            if (jumuah.isNotEmpty()) return SalahEvent(prayer, adhan, iqamah = null, jumuahTimes = jumuah)
        }
        if (!settings.iqamah.enabled) return SalahEvent(prayer, adhan, iqamah = null)
        val cfg = settings.iqamah.configFor(prayer) ?: return SalahEvent(prayer, adhan, null)
        val rule = cfg.weekdayOverrides[date.dayOfWeek.value] ?: cfg.rule
        val (iqamah, adjusted) = resolveIqamah(date, adhan, rule)
        return SalahEvent(prayer, adhan, iqamah, adjusted)
    }

    private fun resolveIqamah(date: LocalDate, adhan: Instant, rule: IqamahRule): Pair<Instant, Boolean> {
        val byOffset = adhan.plus(Duration.ofMinutes(rule.offsetMinutes.toLong()))
        if (rule.mode == IqamahMode.OFFSET) return byOffset to false
        val fixed = TimeText.parseHm(rule.fixedTime) ?: return byOffset to true
        val fixedInstant = date.atTime(fixed).atZone(zone).toInstant()
        return if (fixedInstant.isBefore(adhan)) byOffset to true else fixedInstant to false
    }

    // --- Eid ---------------------------------------------------------------------

    /** The Eid falling on [date], if any (manual dates take precedence over the calendar). */
    fun eidOn(date: LocalDate): EidType? {
        val e = settings.eid
        if (!e.enabled) return null
        val fitrManual = TimeText.parseDate(e.fitrDate)
        val adhaManual = TimeText.parseDate(e.adhaDate)
        if (fitrManual == date) return EidType.FITR
        if (adhaManual == date) return EidType.ADHA
        val h = hijriFor(date)
        if (fitrManual == null && h.month == 10 && h.day == 1) return EidType.FITR
        if (adhaManual == null && h.month == 12 && h.day == 10) return EidType.ADHA
        return null
    }

    /** Next Eid on or after [from], searching [withinDays]. */
    fun nextEid(from: LocalDate, withinDays: Int): EidDay? {
        for (i in 0..withinDays.toLong()) {
            val d = from.plusDays(i)
            val type = eidOn(d) ?: continue
            return eidDay(type, d)
        }
        return null
    }

    fun eidDay(type: EidType, date: LocalDate): EidDay {
        val configured = TimeText.parseHm(if (type == EidType.FITR) settings.eid.fitrPrayerTime else settings.eid.adhaPrayerTime)
        return if (configured != null) {
            EidDay(type, date, date.atTime(configured).atZone(zone).toInstant(), prayerTimeApproximate = false)
        } else {
            val sunrise = day(date).sunrise
            EidDay(type, date, sunrise.plus(Duration.ofMinutes(settings.eid.prayerMinutesAfterSunrise.toLong())), prayerTimeApproximate = true)
        }
    }
}
