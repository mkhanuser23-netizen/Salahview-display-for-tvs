package com.salahview.core.schedule

import com.salahview.core.hijri.HijriDate
import com.salahview.core.prayer.Prayer
import com.salahview.core.prayer.PrayerTimes
import com.salahview.core.settings.EidType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** One salah on one day: its adhan time and, separately, its congregation (iqamah) time. */
data class SalahEvent(
    val prayer: Prayer,
    val adhan: Instant,
    /** Null when iqamah display is disabled, or for Jumu'ah (see [jumuahTimes]). */
    val iqamah: Instant?,
    /** True when a FIXED iqamah fell before the adhan and the offset was used instead. */
    val iqamahAdjusted: Boolean = false,
    /** Non-empty on Fridays when Jumu'ah replaces Dhuhr: congregation times in order. */
    val jumuahTimes: List<Instant> = emptyList(),
) {
    val isJumuah: Boolean get() = jumuahTimes.isNotEmpty()

    /** When the congregation (first Jumu'ah, iqamah, or adhan) begins. */
    val congregationStart: Instant get() = jumuahTimes.firstOrNull() ?: iqamah ?: adhan
}

data class EidDay(
    val type: EidType,
    val date: LocalDate,
    val prayerTime: Instant,
    /** True when the prayer time was derived from sunrise rather than configured. */
    val prayerTimeApproximate: Boolean,
)

data class DaySchedule(
    val date: LocalDate,
    val zone: ZoneId,
    /** Hijri date for the daylight part of [date] (adjustment applied). */
    val hijri: HijriDate,
    val times: PrayerTimes,
    val events: List<SalahEvent>,
    val isFriday: Boolean,
    val isRamadan: Boolean,
    /** Fajr minus the configured imsak margin; equals Fajr when the margin is 0. */
    val imsak: Instant,
    /** True when astronomical times did not exist (polar day/night) and were approximated. */
    val approximated: Boolean = false,
) {
    val sunrise: Instant get() = times.sunrise
    fun event(prayer: Prayer): SalahEvent? = events.firstOrNull { it.prayer == prayer }
}
