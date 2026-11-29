package com.salahview.core

import com.salahview.core.schedule.ScheduleEngine
import com.salahview.core.settings.SalahSettings
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object Fixtures {
    val DUBAI_ZONE: ZoneId = ZoneId.of("Asia/Dubai")
    fun engine(s: SalahSettings = SalahSettings()) = ScheduleEngine(s, deviceZone = DUBAI_ZONE)
    fun at(date: LocalDate, hh: Int, mm: Int, ss: Int = 0, zone: ZoneId = DUBAI_ZONE): Instant =
        date.atTime(hh, mm, ss).atZone(zone).toInstant()
}
