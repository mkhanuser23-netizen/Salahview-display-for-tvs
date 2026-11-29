package com.salahview.core.prayer

import com.batoulapps.adhan2.data.DateComponents
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.math.abs
import kotlin.time.ExperimentalTime
import com.batoulapps.adhan2.CalculationMethod as RefMethod
import com.batoulapps.adhan2.Coordinates as RefCoordinates
import com.batoulapps.adhan2.HighLatitudeRule as RefHighLat
import com.batoulapps.adhan2.Madhab as RefMadhab
import com.batoulapps.adhan2.PrayerTimes as RefPrayerTimes

/**
 * Cross-validates SalahView's engine against the independent Adhan reference library
 * across cities on every continent, every shared method, both madhabs, both
 * high-latitude rules and 16 years of dates (incl. leap days and DST transitions).
 */
@OptIn(ExperimentalTime::class)
class ReferenceCrossValidationTest {

    private val cities = mapOf(
        "Abu Dhabi" to Coordinates(24.4539, 54.3773),
        "Makkah" to Coordinates(21.4225, 39.8262),
        "Cairo" to Coordinates(30.0444, 31.2357),
        "Karachi" to Coordinates(24.8607, 67.0011),
        "Jakarta" to Coordinates(-6.2088, 106.8456),
        "London" to Coordinates(51.5074, -0.1278),
        "New York" to Coordinates(40.7128, -74.0060),
        "Sydney" to Coordinates(-33.8688, 151.2093),
        "Oslo" to Coordinates(59.9139, 10.7522),
        "Cape Town" to Coordinates(-33.9249, 18.4241),
    )

    private val methods = mapOf(
        CalculationMethod.DUBAI to RefMethod.DUBAI,
        CalculationMethod.MUSLIM_WORLD_LEAGUE to RefMethod.MUSLIM_WORLD_LEAGUE,
        CalculationMethod.EGYPTIAN to RefMethod.EGYPTIAN,
        CalculationMethod.KARACHI to RefMethod.KARACHI,
        CalculationMethod.UMM_AL_QURA to RefMethod.UMM_AL_QURA,
        CalculationMethod.MOON_SIGHTING_COMMITTEE to RefMethod.MOON_SIGHTING_COMMITTEE,
        CalculationMethod.NORTH_AMERICA to RefMethod.NORTH_AMERICA,
        CalculationMethod.KUWAIT to RefMethod.KUWAIT,
        CalculationMethod.QATAR to RefMethod.QATAR,
        CalculationMethod.SINGAPORE to RefMethod.SINGAPORE,
        CalculationMethod.TURKEY to RefMethod.TURKEY,
    )

    @Test
    fun matchesReferenceImplementation() {
        var compared = 0
        var exact = 0
        var maxDiff = 0L
        var worst = ""
        for ((cityName, c) in cities) {
            for ((method, ref) in methods) {
                for (madhab in Madhab.entries) {
                    for (rule in listOf(HighLatitudeRule.MIDDLE_OF_THE_NIGHT, HighLatitudeRule.SEVENTH_OF_THE_NIGHT)) {
                        var date = LocalDate.of(2020, 1, 1).plusDays((cityName.length * 3L) % 11)
                        while (date.year < 2036) {
                            val mine = PrayerCalculator.calculate(
                                date, c, CalculationParameters(method = method, madhab = madhab, highLatitudeRule = rule),
                            )!!
                            val refParams = ref.parameters.copy(
                                madhab = if (madhab == Madhab.HANAFI) RefMadhab.HANAFI else RefMadhab.SHAFI,
                                highLatitudeRule = if (rule == HighLatitudeRule.SEVENTH_OF_THE_NIGHT) RefHighLat.SEVENTH_OF_THE_NIGHT else RefHighLat.MIDDLE_OF_THE_NIGHT,
                            )
                            val r = RefPrayerTimes(
                                RefCoordinates(c.latitude, c.longitude),
                                DateComponents(date.year, date.monthValue, date.dayOfMonth),
                                refParams,
                            )
                            val pairs = listOf(
                                mine.fajr.epochSecond to r.fajr.epochSeconds,
                                mine.sunrise.epochSecond to r.sunrise.epochSeconds,
                                mine.dhuhr.epochSecond to r.dhuhr.epochSeconds,
                                mine.asr.epochSecond to r.asr.epochSeconds,
                                mine.maghrib.epochSecond to r.maghrib.epochSeconds,
                                mine.isha.epochSecond to r.isha.epochSeconds,
                            )
                            for ((i, p) in pairs.withIndex()) {
                                compared++
                                val d = abs(p.first - p.second)
                                if (d == 0L) exact++
                                if (d > maxDiff) { maxDiff = d; worst = "$cityName $method $madhab $rule $date ${Prayer.entries[i]}" }
                            }
                            date = date.plusDays(13)
                        }
                    }
                }
            }
        }
        println("Compared $compared times; exact=$exact; maxDiff=${maxDiff}s ($worst)")
        assertTrue("Max difference ${maxDiff}s at $worst", maxDiff <= 60)
        assertTrue("Exact ratio too low: $exact/$compared", exact.toDouble() / compared > 0.999)
    }

    @Test
    fun leapDayIsHandled() {
        val t = PrayerCalculator.calculate(LocalDate.of(2028, 2, 29), cities.getValue("Abu Dhabi"), CalculationParameters(CalculationMethod.DUBAI))
        assertEquals(LocalDate.of(2028, 2, 29), t!!.date)
        assertTrue(t.fajr < t.sunrise && t.sunrise < t.dhuhr && t.dhuhr < t.asr && t.asr < t.maghrib && t.maghrib < t.isha)
    }
}
