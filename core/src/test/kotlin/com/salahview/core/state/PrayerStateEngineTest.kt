package com.salahview.core.state

import com.salahview.core.Fixtures
import com.salahview.core.prayer.Prayer
import com.salahview.core.settings.ModeSwitch
import com.salahview.core.settings.NightSettings
import com.salahview.core.settings.PrayerSettings
import com.salahview.core.settings.RamadanSettings
import com.salahview.core.settings.SalahSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime

class PrayerStateEngineTest {
    private val sunday = LocalDate.of(2026, 11, 29)
    private val friday = LocalDate.of(2026, 12, 4)

    private fun engine(s: SalahSettings = SalahSettings()): Pair<PrayerStateEngine, com.salahview.core.schedule.ScheduleEngine> {
        val sch = Fixtures.engine(s)
        return PrayerStateEngine(sch) to sch
    }

    @Test
    fun fullMaghribCycle() {
        val (eng, sch) = engine()
        val day = sch.day(sunday)
        val m = day.event(Prayer.MAGHRIB)!!

        val before = eng.evaluate(m.adhan.minusSeconds(30 * 60))
        assertEquals(Phase.NORMAL, before.phase)
        assertEquals(Prayer.ASR, before.currentPrayer)
        assertEquals(TargetKind.ADHAN, before.target.kind)
        assertEquals(Prayer.MAGHRIB, before.target.prayer)
        assertEquals(Duration.ofMinutes(30), before.remaining)

        assertEquals(Phase.PRE_PRAYER, eng.evaluate(m.adhan.minusSeconds(10 * 60)).phase)

        val atAdhan = eng.evaluate(m.adhan)
        assertEquals(Phase.PRAYER_TIME, atAdhan.phase)
        assertEquals(Prayer.MAGHRIB, atAdhan.currentPrayer)
        assertEquals(TargetKind.IQAMAH, atAdhan.target.kind)
        assertEquals(m.iqamah, atAdhan.target.time)

        val waiting = eng.evaluate(m.adhan.plusSeconds(5 * 60))
        assertEquals(Phase.IQAMAH_COUNTDOWN, waiting.phase)
        assertEquals(Duration.ofMinutes(5), waiting.remaining)

        assertEquals(Phase.IN_PRAYER, eng.evaluate(m.iqamah!!.plusSeconds(60)).phase)
        assertEquals(Phase.POST_PRAYER, eng.evaluate(m.iqamah!!.plusSeconds(12 * 60)).phase)

        val after = eng.evaluate(m.iqamah!!.plusSeconds(25 * 60))
        assertEquals(Phase.NORMAL, after.phase)
        assertEquals(Prayer.ISHA, after.target.prayer)
    }

    @Test
    fun iqamahCountdownCanBeDisabled() {
        val (eng, sch) = engine(SalahSettings().let { it.copy(iqamah = it.iqamah.copy(countdownEnabled = false)) })
        val m = sch.day(sunday).event(Prayer.MAGHRIB)!!
        val s = eng.evaluate(m.adhan.plusSeconds(5 * 60))
        assertEquals(Phase.NORMAL, s.phase)
    }

    @Test
    fun countdownIsMonotonicAndHitsZeroThenAdvances() {
        val (eng, sch) = engine()
        val isha = sch.day(sunday).event(Prayer.ISHA)!!.adhan
        var last = Long.MAX_VALUE
        for (sec in 120 downTo 1) {
            val st = eng.evaluate(isha.minusSeconds(sec.toLong()))
            assertEquals(Prayer.ISHA, st.target.prayer)
            assertTrue(st.remaining.seconds < last)
            last = st.remaining.seconds
        }
        assertEquals(1, last)
        val now = eng.evaluate(isha)
        assertEquals(Phase.PRAYER_TIME, now.phase)
        assertEquals(TargetKind.IQAMAH, now.target.kind)
        assertTrue(!now.remaining.isNegative)
    }

    @Test
    fun midnightTransitionAfterIsha() {
        val (eng, sch) = engine()
        val beforeMidnight = eng.evaluate(Fixtures.at(sunday, 23, 59, 59))
        val afterMidnight = eng.evaluate(Fixtures.at(sunday.plusDays(1), 0, 0, 1))
        val fajrTomorrow = sch.day(sunday.plusDays(1)).times.fajr
        assertEquals(Prayer.FAJR, beforeMidnight.target.prayer)
        assertEquals(fajrTomorrow, beforeMidnight.target.time)
        assertTrue(beforeMidnight.target.isTomorrow)
        assertEquals(fajrTomorrow, afterMidnight.target.time)
        assertFalse(afterMidnight.target.isTomorrow)
        assertEquals(Prayer.ISHA, afterMidnight.currentPrayer)
        // Timetable switches to the new calendar day.
        assertEquals(sunday, beforeMidnight.today.date)
        assertEquals(sunday.plusDays(1), afterMidnight.today.date)
        assertEquals(Duration.ofSeconds(2), beforeMidnight.remaining.minus(afterMidnight.remaining))
    }

    @Test
    fun sunriseCountdownAfterFajrAndDuhaPeriod() {
        val (eng, sch) = engine()
        val d = sch.day(sunday)
        val afterFajrIqamah = eng.evaluate(d.event(Prayer.FAJR)!!.iqamah!!.plusSeconds(30 * 60))
        assertEquals(TargetKind.SUNRISE, afterFajrIqamah.target.kind)
        assertEquals(d.sunrise, afterFajrIqamah.target.time)
        val duha = eng.evaluate(d.sunrise.plusSeconds(3600))
        assertNull(duha.currentPrayer)
        assertEquals(Prayer.DHUHR, duha.target.prayer)
        // Sunrise countdown can be turned off
        val (eng2, _) = engine(SalahSettings(prayer = PrayerSettings(countdownToSunrise = false)))
        assertEquals(Prayer.DHUHR, eng2.evaluate(d.event(Prayer.FAJR)!!.iqamah!!.plusSeconds(30 * 60)).target.prayer)
    }

    @Test
    fun fridayJumuahFlow() {
        val (eng, sch) = engine()
        val d = sch.day(friday)
        val dhuhr = d.event(Prayer.DHUHR)!!
        val morning = eng.evaluate(Fixtures.at(friday, 10, 0))
        assertTrue(morning.isFriday)
        assertEquals(TargetKind.JUMUAH, morning.target.kind)
        assertEquals(1, morning.target.jumuahIndex)
        assertEquals(LocalTime.of(12, 30), morning.target.time.atZone(d.zone).toLocalTime())
        assertEquals(Phase.PRE_PRAYER, eng.evaluate(Fixtures.at(friday, 12, 20)).phase)
        assertEquals(Phase.IN_PRAYER, eng.evaluate(Fixtures.at(friday, 12, 45)).phase)
        val between = eng.evaluate(Fixtures.at(friday, 13, 15))
        assertEquals(TargetKind.JUMUAH, between.target.kind)
        assertEquals(2, between.target.jumuahIndex)
        assertEquals(Phase.PRE_PRAYER, between.phase)
        assertEquals(Phase.IN_PRAYER, eng.evaluate(Fixtures.at(friday, 13, 45)).phase)
        assertEquals(Phase.POST_PRAYER, eng.evaluate(Fixtures.at(friday, 14, 15)).phase)
        val later = eng.evaluate(Fixtures.at(friday, 14, 40))
        assertEquals(Prayer.ASR, later.target.prayer)
        assertTrue(dhuhr.adhan.isBefore(Fixtures.at(friday, 12, 30)))
        // Not Friday on Saturday
        assertFalse(eng.evaluate(Fixtures.at(friday.plusDays(1), 10, 0)).isFriday)
    }

    @Test
    fun forcedFridayForDemo() {
        val (eng, _) = engine()
        val s = eng.evaluate(Fixtures.at(sunday, 10, 0), Overrides(forceFriday = true))
        assertTrue(s.isFriday)
        assertEquals(TargetKind.JUMUAH, s.target.kind)
    }

    @Test
    fun ramadanStates() {
        val (eng, sch) = engine()
        val day = LocalDate.of(2027, 2, 15)
        val d = sch.day(day)
        val noon = eng.evaluate(Fixtures.at(day, 12, 0))
        val r = noon.ramadan!!
        assertTrue(r.isFasting)
        assertEquals(d.times.maghrib, r.iftar)
        assertEquals(Duration.between(noon.now, d.times.maghrib), r.fastingRemaining)
        assertTrue(r.fastingProgress!! in 0.4f..0.7f)
        assertEquals(8, r.dayNumber)
        // After iftar: tomorrow's fast; suhoor countdown to imsak.
        val night = eng.evaluate(Fixtures.at(day, 22, 0))
        assertFalse(night.ramadan!!.isFasting)
        assertEquals(9, night.ramadan!!.dayNumber)
        assertNotNull(night.ramadan!!.untilImsak)
        // Night before 1 Ramadan already shows Ramadan (first suhoor)
        assertNotNull(eng.evaluate(Fixtures.at(LocalDate.of(2027, 2, 7), 21, 0)).ramadan)
        assertNull(eng.evaluate(Fixtures.at(LocalDate.of(2027, 2, 7), 12, 0)).ramadan)
        // Off switch
        val (off, _) = engine(SalahSettings(ramadan = RamadanSettings(mode = ModeSwitch.OFF)))
        assertNull(off.evaluate(Fixtures.at(day, 12, 0)).ramadan)
    }

    @Test
    fun eidCountdownAndDay() {
        val (eng, _) = engine()
        val before = eng.evaluate(Fixtures.at(LocalDate.of(2027, 3, 7), 12, 0))
        assertEquals(EidPhase.COUNTDOWN, before.eid!!.phase)
        val eidMorning = eng.evaluate(Fixtures.at(LocalDate.of(2027, 3, 9), 5, 30))
        assertEquals(EidPhase.PRAYER_TODAY, eidMorning.eid!!.phase)
        val eidEvening = eng.evaluate(Fixtures.at(LocalDate.of(2027, 3, 9), 20, 0))
        assertEquals(EidPhase.CELEBRATION, eidEvening.eid!!.phase)
        assertNull(eng.evaluate(Fixtures.at(LocalDate.of(2027, 3, 10), 12, 0)).eid)
        assertNull(eng.evaluate(Fixtures.at(LocalDate.of(2027, 1, 1), 12, 0)).eid)
    }

    @Test
    fun nightModeWindowAndFajrWake() {
        val (eng, sch) = engine(SalahSettings(night = NightSettings(start = "23:00", end = "05:00", wakeBeforeFajrMinutes = 30)))
        assertTrue(eng.evaluate(Fixtures.at(sunday, 23, 30)).isNight)
        assertTrue(eng.evaluate(Fixtures.at(sunday.plusDays(1), 2, 0)).isNight)
        assertFalse(eng.evaluate(Fixtures.at(sunday, 21, 0)).isNight)
        val fajr = sch.day(sunday.plusDays(1)).times.fajr
        assertFalse(eng.evaluate(fajr.minusSeconds(20 * 60)).isNight)
        val (off, _) = engine(SalahSettings(night = NightSettings(enabled = false)))
        assertFalse(off.evaluate(Fixtures.at(sunday, 23, 30)).isNight)
        assertTrue(eng.evaluate(Fixtures.at(sunday, 12, 0), Overrides(forceNight = true)).isNight)
    }

    @Test
    fun hijriAdvancesAtMaghribWhenConfigured() {
        val (eng, sch) = engine(SalahSettings(prayer = PrayerSettings(hijriAdvanceAtMaghrib = true)))
        val m = sch.day(sunday).times.maghrib
        assertEquals(19, eng.evaluate(m.minusSeconds(60)).hijri.day)
        assertEquals(20, eng.evaluate(m.plusSeconds(60)).hijri.day)
        val (plain, _) = engine()
        assertEquals(19, plain.evaluate(m.plusSeconds(60)).hijri.day)
    }

    @Test
    fun nextChangeIsInTheFutureAndBounded() {
        val (eng, _) = engine()
        var t = Fixtures.at(sunday, 0, 0)
        val end = Fixtures.at(sunday.plusDays(2), 0, 0)
        var steps = 0
        while (t.isBefore(end)) {
            val s = eng.evaluate(t)
            assertTrue(s.nextChangeAt.isAfter(t))
            assertTrue(!s.remaining.isNegative)
            t = t.plusSeconds(97)
            steps++
        }
        assertTrue(steps > 1000)
    }
}
