package com.salahview.core.schedule

import com.salahview.core.prayer.CalculationMethod
import com.salahview.core.prayer.Madhab
import com.salahview.core.prayer.Prayer
import com.salahview.core.settings.SalahSettings
import com.salahview.core.settings.SecondCity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZonedDateTime
import java.time.ZoneId

class SecondCityClockTest {
    private val karachi = SecondCity("Karachi", "كراتشي", 24.8607, 67.0011, "Asia/Karachi", CalculationMethod.KARACHI, Madhab.HANAFI)

    @Test
    fun nextPrayerInOtherCity() {
        val now = ZonedDateTime.of(2026, 12, 1, 13, 0, 0, 0, ZoneId.of("Asia/Karachi")).toInstant()
        val info = SecondCityClock(SalahSettings(), karachi).at(now)
        assertEquals(Prayer.ASR, info.nextPrayer) // Hanafi Asr is after 13:00 in Karachi
        assertTrue(info.nextTime.isAfter(now))
        assertEquals(ZoneId.of("Asia/Karachi"), info.zone)
    }

    @Test
    fun afterIshaIsTomorrowsFajr() {
        val now = ZonedDateTime.of(2026, 12, 1, 23, 30, 0, 0, ZoneId.of("Asia/Karachi")).toInstant()
        assertEquals(Prayer.FAJR, SecondCityClock(SalahSettings(), karachi).at(now).nextPrayer)
    }
}
