package com.salahview.core.state

import com.salahview.core.hijri.HijriDate
import com.salahview.core.prayer.Prayer
import com.salahview.core.schedule.DaySchedule
import com.salahview.core.schedule.EidDay
import com.salahview.core.schedule.SalahEvent
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime

/** Visual/behavioural phase of the display. */
enum class Phase {
    /** Between prayers; shows the next prayer and countdown. */
    NORMAL,
    /** Shortly before an adhan (configurable window). */
    PRE_PRAYER,
    /** The adhan has just begun: prayer name shown prominently. */
    PRAYER_TIME,
    /** After the adhan, counting down to the iqamah. */
    IQAMAH_COUNTDOWN,
    /** The congregation is praying (from iqamah / Jumu'ah for a set duration). */
    IN_PRAYER,
    /** Calm period after the congregation before returning to NORMAL. */
    POST_PRAYER,
}

/** What the big countdown is counting towards. */
enum class TargetKind { ADHAN, IQAMAH, JUMUAH, SUNRISE }

data class CountdownTarget(
    val kind: TargetKind,
    val prayer: Prayer,
    val time: Instant,
    /** The target falls on the next calendar day (e.g. Fajr after Isha). */
    val isTomorrow: Boolean,
    /** For Jumu'ah: 1-based index among the day's Jumu'ah times. */
    val jumuahIndex: Int = 0,
) {
    fun remaining(now: Instant): Duration = Duration.between(now, time).let { if (it.isNegative) Duration.ZERO else it }
}

data class RamadanState(
    /** Hijri day of the fast (the upcoming fast when evaluated at night). */
    val dayNumber: Int,
    /** True between Fajr and Maghrib on a fasting day. */
    val isFasting: Boolean,
    val imsak: Instant,
    val fajr: Instant,
    val iftar: Instant,
    /** 0…1 progress through the fast, or null when not fasting. */
    val fastingProgress: Float?,
    val fastingRemaining: Duration?,
    /** Time until imsak when the fast has not yet started, else null. */
    val untilImsak: Duration?,
)

enum class EidPhase { COUNTDOWN, PRAYER_TODAY, CELEBRATION }

data class EidState(val eid: EidDay, val phase: EidPhase, val untilPrayer: Duration)

data class DisplayState(
    val now: Instant,
    val localNow: ZonedDateTime,
    /** Schedule whose timetable is shown (the local calendar day). */
    val today: DaySchedule,
    val tomorrow: DaySchedule,
    /** Hijri date to display (may advance at Maghrib when configured). */
    val hijri: HijriDate,
    val phase: Phase,
    /** The salah whose time is currently running (null between sunrise and Dhuhr). */
    val currentPrayer: Prayer?,
    /** The salah event the [phase] refers to (adhan/iqamah/in-prayer/post), else null. */
    val activeEvent: SalahEvent?,
    val target: CountdownTarget,
    /** The next salah after the countdown target, for secondary display. */
    val nextAdhanEvent: SalahEvent,
    val ramadan: RamadanState?,
    val eid: EidState?,
    val isNight: Boolean,
    /** Earliest instant at which [phase]/[target] can change. */
    val nextChangeAt: Instant,
) {
    val remaining: Duration get() = target.remaining(now)
    val isFriday: Boolean get() = today.isFriday
}
