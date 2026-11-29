package com.salahview.tv.demo

import com.salahview.core.prayer.Prayer
import com.salahview.core.schedule.ScheduleEngine
import com.salahview.core.settings.ModeSwitch
import com.salahview.core.settings.SalahSettings
import com.salahview.core.time.TimeText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

enum class DemoScenario {
    FAJR, SUNRISE, DHUHR, ASR_PRE, MAGHRIB, IQAMAH, IN_PRAYER, POST_PRAYER, ISHA, MIDNIGHT,
    JUMUAH, RAMADAN_FASTING, RAMADAN_IFTAR, RAMADAN_SUHOOR, EID_COUNTDOWN, EID_DAY, NIGHT, OFFLINE,
}

/**
 * A preview is "the real app with a shifted clock" plus a few overrides. The state
 * engine, timetable and transitions all run unmodified, so previews are faithful.
 */
data class DemoState(
    val scenario: DemoScenario,
    val clockOffsetMillis: Long,
    val forceNight: Boolean = false,
    val forceOffline: Boolean = false,
    val settingsOverride: (SalahSettings) -> SalahSettings = { it },
)

class DemoController {
    private val _state = MutableStateFlow<DemoState?>(null)
    val state: StateFlow<DemoState?> = _state.asStateFlow()

    fun stop() { _state.value = null }

    fun start(scenario: DemoScenario, settings: SalahSettings, now: Instant = Instant.now()) {
        _state.value = build(scenario, settings, now)
    }

    companion object {
        fun build(scenario: DemoScenario, base: SalahSettings, now: Instant): DemoState {
            val override: (SalahSettings) -> SalahSettings = when (scenario) {
                DemoScenario.RAMADAN_FASTING, DemoScenario.RAMADAN_IFTAR, DemoScenario.RAMADAN_SUHOOR ->
                    { s -> s.copy(ramadan = s.ramadan.copy(mode = ModeSwitch.ON)) }
                DemoScenario.EID_COUNTDOWN -> { s ->
                    s.copy(eid = s.eid.copy(enabled = true, fitrDate = LocalDate.now(ScheduleEngine(s).zone).plusDays(2).toString()))
                }
                DemoScenario.EID_DAY -> { s ->
                    s.copy(eid = s.eid.copy(enabled = true, fitrDate = LocalDate.now(ScheduleEngine(s).zone).toString()))
                }
                else -> { s -> s }
            }
            val settings = override(base)
            val engine = ScheduleEngine(settings)
            val today = LocalDate.now(engine.zone)
            val day = engine.day(today)
            fun at(date: LocalDate, hh: Int, mm: Int) = date.atTime(hh, mm).atZone(engine.zone).toInstant()
            fun adhan(p: Prayer) = day.event(p)!!.adhan
            val target: Instant = when (scenario) {
                DemoScenario.FAJR -> adhan(Prayer.FAJR).minusSeconds(15)
                DemoScenario.SUNRISE -> day.sunrise.minusSeconds(20 * 60)
                DemoScenario.DHUHR -> adhan(Prayer.DHUHR).minusSeconds(5)
                DemoScenario.ASR_PRE -> adhan(Prayer.ASR).minusSeconds(8 * 60)
                DemoScenario.MAGHRIB -> adhan(Prayer.MAGHRIB).minusSeconds(5)
                DemoScenario.IQAMAH -> (day.event(Prayer.MAGHRIB)!!.iqamah ?: adhan(Prayer.MAGHRIB)).minusSeconds(90)
                DemoScenario.IN_PRAYER -> day.event(Prayer.ISHA)!!.congregationStart.plusSeconds(30)
                DemoScenario.POST_PRAYER -> day.event(Prayer.ISHA)!!.congregationStart.plusSeconds(
                    (settings.states.prayerDurationMinutes + 1) * 60L,
                )
                DemoScenario.ISHA -> adhan(Prayer.ISHA).minusSeconds(5)
                DemoScenario.MIDNIGHT -> at(today, 23, 59).plusSeconds(45)
                DemoScenario.JUMUAH -> {
                    val friday = today.with(TemporalAdjusters.nextOrSame(java.time.DayOfWeek.FRIDAY))
                    val first = settings.jumuah.times.firstNotNullOfOrNull(TimeText::parseHm)
                    if (first != null) friday.atTime(first).atZone(engine.zone).toInstant().minusSeconds(10 * 60) else at(friday, 11, 30)
                }
                DemoScenario.RAMADAN_FASTING -> at(today, 14, 0)
                DemoScenario.RAMADAN_IFTAR -> day.times.maghrib.minusSeconds(20)
                DemoScenario.RAMADAN_SUHOOR -> engine.day(today.plusDays(1)).times.fajr.minusSeconds(25 * 60)
                DemoScenario.EID_COUNTDOWN -> at(today, 12, 0)
                DemoScenario.EID_DAY -> engine.eidDay(com.salahview.core.settings.EidType.FITR, today).prayerTime.minusSeconds(20 * 60)
                DemoScenario.NIGHT, DemoScenario.OFFLINE -> now
            }
            return DemoState(
                scenario = scenario,
                clockOffsetMillis = target.toEpochMilli() - now.toEpochMilli(),
                forceNight = scenario == DemoScenario.NIGHT,
                forceOffline = scenario == DemoScenario.OFFLINE,
                settingsOverride = override,
            )
        }
    }
}
