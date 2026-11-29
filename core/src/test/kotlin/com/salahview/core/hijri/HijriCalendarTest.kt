package com.salahview.core.hijri

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

class HijriCalendarTest {

    @Test
    fun matchesJdkUmmAlQuraForEveryDayInRange() {
        var d = LocalDate.of(1882, 11, 12)
        val end = LocalDate.of(2174, 1, 1)
        var count = 0
        while (d.isBefore(end)) {
            val jdk = HijrahDate.from(d)
            val mine = HijriCalendar.fromGregorian(d)
            assertEquals("on $d", HijriDate(jdk.get(ChronoField.YEAR), jdk.get(ChronoField.MONTH_OF_YEAR), jdk.get(ChronoField.DAY_OF_MONTH)), mine)
            assertEquals(d, HijriCalendar.toGregorian(mine))
            d = d.plusDays(1); count++
        }
        assert(count > 100_000)
    }

    @Test
    fun knownDates() {
        assertEquals(HijriDate(1448, 6, 19), HijriCalendar.fromGregorian(LocalDate.of(2026, 11, 29)))
        assertEquals(HijriDate(1448, 9, 1), HijriCalendar.fromGregorian(LocalDate.of(2027, 2, 8)))
        assertEquals(HijriMonth.JUMADA_AL_AKHIRAH, HijriCalendar.fromGregorian(LocalDate.of(2026, 11, 29)).monthInfo)
    }

    @Test
    fun adjustmentShiftsDays() {
        val d = LocalDate.of(2026, 11, 29)
        assertEquals(HijriDate(1448, 6, 20), HijriCalendar.fromGregorian(d, 1))
        assertEquals(HijriDate(1448, 6, 18), HijriCalendar.fromGregorian(d, -1))
        // clamped to ±3
        assertEquals(HijriCalendar.fromGregorian(d, 3), HijriCalendar.fromGregorian(d, 10))
        // round-trip honours the adjustment
        assertEquals(d, HijriCalendar.toGregorian(HijriCalendar.fromGregorian(d, 2), 2))
    }

    @Test
    fun monthBoundaryWithAdjustment() {
        // 1 Ramadan 1448 = 2027-02-08; with -1 adjustment it is one day later.
        assertEquals(8, HijriCalendar.fromGregorian(LocalDate.of(2027, 2, 8), -1).month)
        assertEquals(HijriDate(1448, 9, 1), HijriCalendar.fromGregorian(LocalDate.of(2027, 2, 9), -1))
    }

    @Test
    fun tabularFallbackOutsideRangeIsContinuous() {
        var prev = HijriCalendar.fromGregorian(LocalDate.of(1800, 1, 1))
        var d = LocalDate.of(1800, 1, 2)
        while (d.isBefore(LocalDate.of(1890, 1, 1))) {
            val h = HijriCalendar.fromGregorian(d)
            val continuous = (h.year == prev.year && h.month == prev.month && h.day == prev.day + 1) ||
                (h.day == 1 && (h.month == prev.month + 1 || (h.month == 1 && prev.month == 12 && h.year == prev.year + 1)))
            assert(continuous) { "discontinuity $prev -> $h at $d" }
            prev = h; d = d.plusDays(1)
        }
    }
}
