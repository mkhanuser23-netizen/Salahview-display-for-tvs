package com.salahview.core.calendar

import com.salahview.core.hijri.HijriCalendar
import com.salahview.core.hijri.HijriDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IslamicDaysTest {
    @Test
    fun namedDays() {
        assertEquals(listOf(IslamicDay.ASHURA), IslamicDays.on(HijriDate(1448, 1, 10)))
        assertEquals(listOf(IslamicDay.DAY_OF_ARAFAH), IslamicDays.on(HijriDate(1448, 12, 9)))
        assertEquals(listOf(IslamicDay.DAYS_OF_TASHREEQ), IslamicDays.on(HijriDate(1448, 12, 13)))
        assertEquals(listOf(IslamicDay.WHITE_DAYS), IslamicDays.on(HijriDate(1448, 6, 14)))
        assertTrue(IslamicDays.on(HijriDate(1448, 6, 20)).isEmpty())
    }

    @Test
    fun bannerShowsTomorrowForImportantDays() {
        val arafah = HijriCalendar.toGregorian(HijriDate(1447, 12, 9))
        assertEquals(DayBanner(IslamicDay.DAY_OF_ARAFAH, tomorrow = true), IslamicDays.banner(arafah.minusDays(1), 0))
        assertEquals(DayBanner(IslamicDay.DAY_OF_ARAFAH, tomorrow = false), IslamicDays.banner(arafah, 0))
        // Eid itself is not a banner (the Eid panel shows it).
        assertNull(IslamicDays.banner(arafah.plusDays(1), 0))
    }

    @Test
    fun upcomingIsOrdered() {
        val list = IslamicDays.upcoming(java.time.LocalDate.of(2026, 12, 1), 0, 400)
        assertTrue(list.zipWithNext().all { (a, b) -> !a.first.isAfter(b.first) })
        assertTrue(list.any { it.second == IslamicDay.RAMADAN_START })
    }
}
