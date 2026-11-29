package com.salahview.core.state

import com.salahview.core.prayer.Prayer
import com.salahview.core.schedule.DaySchedule
import com.salahview.core.schedule.SalahEvent
import com.salahview.core.schedule.ScheduleEngine
import com.salahview.core.settings.NightStyle
import com.salahview.core.time.TimeText
import java.time.Duration
import java.time.Instant
import java.time.LocalTime

/** Developer/demo overrides; all false in production. */
data class Overrides(
    val forceNight: Boolean = false,
    val forceFriday: Boolean = false,
)

/**
 * Pure function from (now, schedules, settings) to [DisplayState].
 *
 * Nothing here keeps timers: the UI calls [evaluate] on every tick with the current
 * wall-clock time, so device sleep, clock changes and time-zone changes are always
 * reflected immediately and the countdown cannot drift.
 */
class PrayerStateEngine(private val schedules: ScheduleEngine) {

    private val settings get() = schedules.settings

    fun evaluate(now: Instant, overrides: Overrides = Overrides()): DisplayState {
        val zone = schedules.zone
        val localNow = now.atZone(zone)
        val date = localNow.toLocalDate()
        val yesterday = schedules.day(date.minusDays(1))
        val today = schedules.day(date).let { if (overrides.forceFriday && !it.isFriday) asFriday(it) else it }
        val tomorrow = schedules.day(date.plusDays(1))

        val st = settings.states
        val adhanDisplay = Duration.ofMinutes(st.adhanDisplayMinutes.toLong())
        val prayerDuration = Duration.ofMinutes(st.prayerDurationMinutes.toLong())
        val jumuahDuration = Duration.ofMinutes(settings.jumuah.durationMinutes.toLong())
        val post = Duration.ofMinutes(st.postPrayerMinutes.toLong())
        val pre = Duration.ofMinutes(st.prePrayerMinutes.toLong())

        val events = yesterday.events + today.events + tomorrow.events
        val boundaries = mutableListOf<Instant>()

        // --- Which salah period are we in? (latest adhan <= now)
        val lastEvent = events.lastOrNull { !it.adhan.isAfter(now) }
        val currentPrayer = lastEvent?.prayer?.takeUnless {
            it == Prayer.FAJR && lastEvent.adhan.atZone(zone).toLocalDate() == date && !now.isBefore(today.sunrise)
        }

        // --- Phase relative to the last event
        var phase = Phase.NORMAL
        var active: SalahEvent? = null
        if (lastEvent != null) {
            val e = lastEvent
            val congregationEnd = congregationEnd(e, prayerDuration, jumuahDuration)
            val postEnd = congregationEnd.plus(post)
            boundaries += listOf(e.adhan.plus(adhanDisplay), congregationEnd, postEnd) + e.jumuahTimes + listOfNotNull(e.iqamah)
            when {
                now.isBefore(e.adhan.plus(adhanDisplay)) && (e.iqamah == null || now.isBefore(e.iqamah)) &&
                    (!e.isJumuah || now.isBefore(e.jumuahTimes.first())) -> { phase = Phase.PRAYER_TIME; active = e }
                e.isJumuah && now.isBefore(e.jumuahTimes.first()) -> { /* waiting for first Jumu'ah */ }
                e.isJumuah && inAnyJumuah(e, now, jumuahDuration) -> { phase = Phase.IN_PRAYER; active = e }
                e.isJumuah && now.isBefore(e.jumuahTimes.last()) -> { /* between Jumu'ah congregations */ }
                e.iqamah != null && now.isBefore(e.iqamah) && settings.iqamah.countdownEnabled -> { phase = Phase.IQAMAH_COUNTDOWN; active = e }
                e.iqamah != null && now.isBefore(e.iqamah) -> { /* iqamah countdown disabled */ }
                now.isBefore(congregationEnd) -> { phase = Phase.IN_PRAYER; active = e }
                now.isBefore(postEnd) -> { phase = Phase.POST_PRAYER; active = e }
            }
        }

        // --- Countdown target
        val target = countdownTarget(now, phase, active, today, tomorrow, events)
        boundaries += target.time
        val nextAdhanEvent = events.first { it.adhan.isAfter(now) }
        boundaries += nextAdhanEvent.adhan
        if (phase == Phase.NORMAL && !pre.isZero) {
            val preStart = nextAdhanEvent.adhan.minus(pre)
            boundaries += preStart
            if (!now.isBefore(preStart)) phase = Phase.PRE_PRAYER
        }
        if (phase == Phase.NORMAL && target.kind == TargetKind.JUMUAH && !pre.isZero) {
            val preStart = target.time.minus(pre)
            boundaries += preStart
            if (!now.isBefore(preStart)) phase = Phase.PRE_PRAYER
        }

        // --- Hijri (optionally the next Islamic day after Maghrib)
        val hijri = if (settings.prayer.hijriAdvanceAtMaghrib && !now.isBefore(today.times.maghrib)) tomorrow.hijri else today.hijri
        boundaries += today.times.maghrib

        val ramadan = ramadanState(now, today, tomorrow)
        val eid = eidState(now, date)
        val night = overrides.forceNight || isNight(now, today, tomorrow, phase)
        boundaries += date.plusDays(1).atStartOfDay(zone).toInstant()

        val nextChange = boundaries.filter { it.isAfter(now) }.minOrNull() ?: now.plusSeconds(60)
        return DisplayState(
            now = now, localNow = localNow, today = today, tomorrow = tomorrow, hijri = hijri,
            phase = phase, currentPrayer = currentPrayer, activeEvent = active,
            target = target, nextAdhanEvent = nextAdhanEvent,
            ramadan = ramadan, eid = eid, isNight = night, nextChangeAt = nextChange,
        )
    }

    private fun congregationEnd(e: SalahEvent, prayerDuration: Duration, jumuahDuration: Duration): Instant =
        if (e.isJumuah) e.jumuahTimes.last().plus(jumuahDuration) else e.congregationStart.plus(prayerDuration)

    private fun inAnyJumuah(e: SalahEvent, now: Instant, d: Duration) =
        e.jumuahTimes.any { !now.isBefore(it) && now.isBefore(it.plus(d)) }

    private fun countdownTarget(
        now: Instant, phase: Phase, active: SalahEvent?, today: DaySchedule, tomorrow: DaySchedule, events: List<SalahEvent>,
    ): CountdownTarget {
        fun tomorrowFlag(t: Instant) = t.atZone(schedules.zone).toLocalDate().isAfter(today.date)
        if (active != null && active.iqamah != null && now.isBefore(active.iqamah) &&
            (phase == Phase.PRAYER_TIME || phase == Phase.IQAMAH_COUNTDOWN)
        ) {
            return CountdownTarget(TargetKind.IQAMAH, active.prayer, active.iqamah, tomorrowFlag(active.iqamah))
        }
        // Upcoming Jumu'ah congregation (today) takes precedence over the next adhan once Dhuhr has begun.
        val jumuahEvent = events.firstOrNull { it.isJumuah && it.jumuahTimes.any { j -> j.isAfter(now) } && !it.adhan.isAfter(now) }
        if (jumuahEvent != null) {
            val idx = jumuahEvent.jumuahTimes.indexOfFirst { it.isAfter(now) }
            val t = jumuahEvent.jumuahTimes[idx]
            return CountdownTarget(TargetKind.JUMUAH, Prayer.DHUHR, t, tomorrowFlag(t), jumuahIndex = idx + 1)
        }
        // Sunrise (end of Fajr time).
        if (settings.prayer.countdownToSunrise) {
            for (d in listOf(today, tomorrow)) {
                if (!now.isBefore(d.times.fajr) && now.isBefore(d.sunrise)) {
                    return CountdownTarget(TargetKind.SUNRISE, Prayer.SUNRISE, d.sunrise, tomorrowFlag(d.sunrise))
                }
            }
        }
        val next = events.first { it.adhan.isAfter(now) }
        return if (next.isJumuah) {
            CountdownTarget(TargetKind.JUMUAH, Prayer.DHUHR, next.jumuahTimes.first(), tomorrowFlag(next.jumuahTimes.first()), jumuahIndex = 1)
        } else {
            CountdownTarget(TargetKind.ADHAN, next.prayer, next.adhan, tomorrowFlag(next.adhan))
        }
    }

    private fun ramadanState(now: Instant, today: DaySchedule, tomorrow: DaySchedule): RamadanState? {
        // The relevant fast is today's until Maghrib, tomorrow's afterwards.
        val fastDay = if (now.isBefore(today.times.maghrib)) today else tomorrow
        if (!fastDay.isRamadan) return null
        val fajr = fastDay.times.fajr
        val iftar = fastDay.times.maghrib
        val fasting = !now.isBefore(fajr) && now.isBefore(iftar)
        val progress = if (fasting) {
            (Duration.between(fajr, now).seconds.toDouble() / Duration.between(fajr, iftar).seconds.coerceAtLeast(1)).toFloat()
        } else null
        return RamadanState(
            dayNumber = fastDay.hijri.day,
            isFasting = fasting,
            imsak = fastDay.imsak,
            fajr = fajr,
            iftar = iftar,
            fastingProgress = progress?.coerceIn(0f, 1f),
            fastingRemaining = if (fasting) Duration.between(now, iftar) else null,
            untilImsak = if (now.isBefore(fastDay.imsak)) Duration.between(now, fastDay.imsak) else null,
        )
    }

    private fun eidState(now: Instant, date: java.time.LocalDate): EidState? {
        val e = settings.eid
        if (!e.enabled) return null
        // Celebration: an Eid began within the last celebrationDays days.
        for (back in 0 until e.celebrationDays) {
            val d = date.minusDays(back.toLong())
            val type = schedules.eidOn(d) ?: continue
            val eid = schedules.eidDay(type, d)
            val until = Duration.between(now, eid.prayerTime)
            val phase = if (back == 0 && until.toMinutes() > -60) EidPhase.PRAYER_TODAY else EidPhase.CELEBRATION
            return EidState(eid, phase, if (until.isNegative) Duration.ZERO else until)
        }
        if (e.countdownDays <= 0) return null
        val next = schedules.nextEid(date.plusDays(1), e.countdownDays - 1) ?: return null
        return EidState(next, EidPhase.COUNTDOWN, Duration.between(now, next.prayerTime))
    }

    private fun isNight(now: Instant, today: DaySchedule, tomorrow: DaySchedule, phase: Phase): Boolean {
        val n = settings.night
        if (!n.enabled) return false
        if (phase != Phase.NORMAL) return false // never during adhan/iqamah/prayer
        val start = TimeText.parseHm(n.start) ?: return false
        val end = TimeText.parseHm(n.end) ?: return false
        if (start == end) return false
        val t: LocalTime = now.atZone(schedules.zone).toLocalTime()
        val inWindow = if (start.isBefore(end)) !t.isBefore(start) && t.isBefore(end) else !t.isBefore(start) || t.isBefore(end)
        if (!inWindow) return false
        // Wake before Fajr so the dawn prayer is never shown dimmed.
        val wake = Duration.ofMinutes(n.wakeBeforeFajrMinutes.toLong())
        for (fajr in listOf(today.times.fajr, tomorrow.times.fajr)) {
            if (!now.isBefore(fajr.minus(wake)) && now.isBefore(fajr.plus(Duration.ofHours(2)))) return false
        }
        return true
    }

    /** Demo helper: treat [day] as a Friday (Dhuhr becomes Jumu'ah at the configured times). */
    private fun asFriday(day: DaySchedule): DaySchedule {
        val times = settings.jumuah.times.mapNotNull(TimeText::parseHm).sorted()
        if (!settings.jumuah.enabled || times.isEmpty()) return day.copy(isFriday = true)
        val jumuah = times.map { day.date.atTime(it).atZone(day.zone).toInstant() }
        return day.copy(
            isFriday = true,
            events = day.events.map { if (it.prayer == Prayer.DHUHR) it.copy(iqamah = null, jumuahTimes = jumuah) else it },
        )
    }

    companion object {
        /** True when night mode should hide secondary content. */
        fun hidesContent(style: NightStyle) = style != NightStyle.DIM
    }
}
