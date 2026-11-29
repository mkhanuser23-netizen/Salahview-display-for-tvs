package com.salahview.core.prayer

import com.salahview.core.astronomy.SolarTime
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

/** Calculated adhan times for one civil date. */
data class PrayerTimes(
    val date: LocalDate,
    val fajr: Instant,
    val sunrise: Instant,
    val dhuhr: Instant,
    val asr: Instant,
    val maghrib: Instant,
    val isha: Instant,
) {
    operator fun get(prayer: Prayer): Instant = when (prayer) {
        Prayer.FAJR -> fajr
        Prayer.SUNRISE -> sunrise
        Prayer.DHUHR -> dhuhr
        Prayer.ASR -> asr
        Prayer.MAGHRIB -> maghrib
        Prayer.ISHA -> isha
    }

    fun asList(): List<Pair<Prayer, Instant>> = Prayer.entries.map { it to get(it) }
}

/**
 * Deterministic astronomical prayer-time calculator.
 *
 * Mirrors the structure of the Adhan algorithm: transit/sunrise/sunset from interpolated
 * solar coordinates, twilight angles for Fajr/Isha bounded by a high-latitude "safe"
 * portion of the night, shadow-ratio Asr, then method + administrator offsets and rounding.
 *
 * Returns null if the sun does not rise or set on [date] (inside the polar circle).
 */
object PrayerCalculator {

    fun calculate(date: LocalDate, coordinates: Coordinates, params: CalculationParameters): PrayerTimes? {
        if (!coordinates.isValid) return null
        val lat = coordinates.latitude
        val lon = coordinates.longitude
        val solar = SolarTime(date.year, date.monthValue, date.dayOfMonth, lat, lon)
        val tomorrow = date.plusDays(1)
        val tomorrowSolar = SolarTime(tomorrow.year, tomorrow.monthValue, tomorrow.dayOfMonth, lat, lon)

        val transit = at(date, solar.transit) ?: return null
        val sunrise = at(date, solar.sunrise) ?: return null
        val sunset = at(date, solar.sunset) ?: return null
        val tomorrowSunrise = at(tomorrow, tomorrowSolar.sunrise) ?: return null
        val nightSeconds = tomorrowSunrise.epochSecond - sunset.epochSecond
        if (nightSeconds <= 0) return null

        val rule = params.highLatitudeRule.resolve(lat)
        val isMoonsighting = params.method == CalculationMethod.MOON_SIGHTING_COMMITTEE

        // Fajr
        var fajr: Instant? = if (isMoonsighting && lat >= 55) {
            sunrise.minusSeconds(nightSeconds / 7)
        } else {
            at(date, solar.hourAngle(-params.fajrAngle, afterTransit = false))
        }
        val safeFajr = if (isMoonsighting) {
            seasonAdjustedMorningTwilight(lat, date, sunrise)
        } else {
            sunrise.minusSeconds((nightPortion(rule, params, fajr = true) * nightSeconds).toLong())
        }
        if (fajr == null || fajr.isBefore(safeFajr)) fajr = safeFajr

        // Isha
        val isha: Instant = if (params.ishaIntervalMinutes > 0) {
            sunset.plusSeconds(params.ishaIntervalMinutes * 60L)
        } else {
            var candidate: Instant? = if (isMoonsighting && lat >= 55) {
                sunset.plusSeconds(nightSeconds / 7)
            } else {
                at(date, solar.hourAngle(-params.ishaAngle, afterTransit = true))
            }
            val safeIsha = if (isMoonsighting) {
                seasonAdjustedEveningTwilight(lat, date, sunset, params.shafaq)
            } else {
                sunset.plusSeconds((nightPortion(rule, params, fajr = false) * nightSeconds).toLong())
            }
            if (candidate == null || candidate.isAfter(safeIsha)) candidate = safeIsha
            candidate
        }

        // Maghrib (optionally angle-based, e.g. Tehran)
        var maghrib = sunset
        params.maghribAngle?.let { angle ->
            val angleBased = at(date, solar.hourAngle(-angle, afterTransit = true))
            if (angleBased != null && sunset.isBefore(angleBased) && isha.isAfter(angleBased)) {
                maghrib = angleBased
            }
        }

        val asr = at(date, solar.afternoon(params.madhab.shadowLength)) ?: return null

        val total = params.method.methodOffsets + params.offsets
        fun finish(p: Prayer, t: Instant) = round(t.plusSeconds(total[p] * 60L), params.rounding)

        return PrayerTimes(
            date = date,
            fajr = finish(Prayer.FAJR, fajr),
            sunrise = finish(Prayer.SUNRISE, sunrise),
            dhuhr = finish(Prayer.DHUHR, transit),
            asr = finish(Prayer.ASR, asr),
            maghrib = finish(Prayer.MAGHRIB, maghrib),
            isha = finish(Prayer.ISHA, isha),
        )
    }

    private fun nightPortion(rule: HighLatitudeRule, params: CalculationParameters, fajr: Boolean): Double =
        when (rule) {
            HighLatitudeRule.SEVENTH_OF_THE_NIGHT -> 1.0 / 7.0
            HighLatitudeRule.TWILIGHT_ANGLE -> (if (fajr) params.fajrAngle else params.ishaAngle) / 60.0
            else -> 0.5
        }

    /** Converts "hours after 00:00 UT of [date]" to an Instant truncated to whole seconds. */
    internal fun at(date: LocalDate, hours: Double): Instant? {
        if (hours.isNaN() || hours.isInfinite()) return null
        val h = floor(hours)
        val m = floor((hours - h) * 60.0)
        val s = floor((hours - (h + m / 60.0)) * 3600.0)
        val midnight = date.atStartOfDay(ZoneOffset.UTC).toEpochSecond()
        return Instant.ofEpochSecond(midnight + (h * 3600 + m * 60 + s).toLong())
    }

    internal fun round(t: Instant, rounding: Rounding): Instant {
        val sec = Math.floorMod(t.epochSecond, 60L)
        val base = t.epochSecond - sec
        return when (rounding) {
            Rounding.NEAREST -> Instant.ofEpochSecond(if (sec >= 30) base + 60 else base)
            Rounding.UP -> Instant.ofEpochSecond(if (sec > 0) base + 60 else base)
            Rounding.NONE -> Instant.ofEpochSecond(t.epochSecond)
        }
    }

    // --- Moonsighting Committee seasonal twilight (Khalid Shaukat) -----------------

    private fun daysSinceSolstice(date: LocalDate, latitude: Double): Int {
        val dayOfYear = date.dayOfYear
        val daysInYear = if (date.isLeapYear) 366 else 365
        return if (latitude >= 0) {
            var d = dayOfYear + 10
            if (d >= daysInYear) d -= daysInYear
            d
        } else {
            var d = dayOfYear - (if (date.isLeapYear) 173 else 172)
            if (d < 0) d += daysInYear
            d
        }
    }

    private fun piecewise(dyy: Int, a: Double, b: Double, c: Double, d: Double): Double = when {
        dyy < 91 -> a + (b - a) / 91.0 * dyy
        dyy < 137 -> b + (c - b) / 46.0 * (dyy - 91)
        dyy < 183 -> c + (d - c) / 46.0 * (dyy - 137)
        dyy < 229 -> d + (c - d) / 46.0 * (dyy - 183)
        dyy < 275 -> c + (b - c) / 46.0 * (dyy - 229)
        else -> b + (a - b) / 91.0 * (dyy - 275)
    }

    private fun seasonAdjustedMorningTwilight(latitude: Double, date: LocalDate, sunrise: Instant): Instant {
        val l = abs(latitude)
        val a = 75 + 28.65 / 55.0 * l
        val b = 75 + 19.44 / 55.0 * l
        val c = 75 + 32.74 / 55.0 * l
        val d = 75 + 48.10 / 55.0 * l
        val adj = piecewise(daysSinceSolstice(date, latitude), a, b, c, d)
        return sunrise.minusSeconds((adj * 60.0).roundToLong())
    }

    private fun seasonAdjustedEveningTwilight(latitude: Double, date: LocalDate, sunset: Instant, shafaq: Shafaq): Instant {
        val l = abs(latitude)
        val (a, b, c, d) = when (shafaq) {
            Shafaq.AHMER -> listOf(62 + 17.40 / 55.0 * l, 62 - 7.16 / 55.0 * l, 62 + 5.12 / 55.0 * l, 62 + 19.44 / 55.0 * l)
            Shafaq.ABYAD -> listOf(75 + 25.60 / 55.0 * l, 75 + 7.16 / 55.0 * l, 75 + 36.84 / 55.0 * l, 75 + 81.84 / 55.0 * l)
            Shafaq.GENERAL -> listOf(75 + 25.60 / 55.0 * l, 75 + 2.050 / 55.0 * l, 75 - 9.21 / 55.0 * l, 75 + 6.14 / 55.0 * l)
        }
        val adj = piecewise(daysSinceSolstice(date, latitude), a, b, c, d)
        return sunset.plusSeconds((adj * 60.0).roundToLong())
    }
}
