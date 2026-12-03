package com.salahview.core.calendar

import com.salahview.core.hijri.HijriCalendar
import com.salahview.core.hijri.HijriDate
import java.time.LocalDate

/**
 * Well-known days of the Islamic year, by Hijri date. Names only: the app shows
 * which day it is, never claims about it. Local dates follow the Hijri adjustment.
 */
enum class IslamicDay(val important: Boolean) {
    ISLAMIC_NEW_YEAR(true),     // 1 Muharram
    ASHURA(true),               // 10 Muharram
    RAMADAN_START(true),        // 1 Ramadan
    LAST_TEN_NIGHTS(false),     // 21 Ramadan – end of Ramadan
    EID_AL_FITR(true),          // 1 Shawwal
    DAY_OF_ARAFAH(true),        // 9 Dhu al-Hijjah
    EID_AL_ADHA(true),          // 10 Dhu al-Hijjah
    DAYS_OF_TASHREEQ(false),    // 11–13 Dhu al-Hijjah
    WHITE_DAYS(false),          // 13–15 of every month (except Tashreeq)
}

data class DayBanner(val day: IslamicDay, val tomorrow: Boolean)

object IslamicDays {
    fun on(h: HijriDate): List<IslamicDay> = buildList {
        when {
            h.month == 1 && h.day == 1 -> add(IslamicDay.ISLAMIC_NEW_YEAR)
            h.month == 1 && h.day == 10 -> add(IslamicDay.ASHURA)
            h.month == 9 && h.day == 1 -> add(IslamicDay.RAMADAN_START)
            h.month == 9 && h.day >= 21 -> add(IslamicDay.LAST_TEN_NIGHTS)
            h.month == 10 && h.day == 1 -> add(IslamicDay.EID_AL_FITR)
            h.month == 12 && h.day == 9 -> add(IslamicDay.DAY_OF_ARAFAH)
            h.month == 12 && h.day == 10 -> add(IslamicDay.EID_AL_ADHA)
            h.month == 12 && h.day in 11..13 -> add(IslamicDay.DAYS_OF_TASHREEQ)
        }
        if (h.day in 13..15 && !(h.month == 12 && h.day == 13) && h.month != 9) add(IslamicDay.WHITE_DAYS)
    }

    /**
     * What to show on the main screen for [date]: today's day, else tomorrow's important one.
     * Eid itself is left out (the Eid panel already covers it).
     */
    fun banner(date: LocalDate, adjustmentDays: Int): DayBanner? {
        val skip = setOf(IslamicDay.EID_AL_FITR, IslamicDay.EID_AL_ADHA)
        on(HijriCalendar.fromGregorian(date, adjustmentDays)).firstOrNull { it !in skip }?.let { return DayBanner(it, false) }
        on(HijriCalendar.fromGregorian(date.plusDays(1), adjustmentDays)).firstOrNull { it.important && it !in skip }
            ?.let { return DayBanner(it, true) }
        return null
    }

    /** Important days in the next [days] days (for the calendar screen). */
    fun upcoming(from: LocalDate, adjustmentDays: Int, days: Int = 400): List<Pair<LocalDate, IslamicDay>> =
        (0 until days).flatMap { i ->
            val d = from.plusDays(i.toLong())
            val h = HijriCalendar.fromGregorian(d, adjustmentDays)
            on(h).filter { it.important }.map { d to it }
        }
}
