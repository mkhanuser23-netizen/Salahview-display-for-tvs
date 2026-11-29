package com.salahview.tv

import com.salahview.core.schedule.ScheduleEngine
import com.salahview.core.settings.SalahSettings
import com.salahview.core.state.EidPhase
import com.salahview.core.state.Overrides
import com.salahview.core.state.Phase
import com.salahview.core.state.PrayerStateEngine
import com.salahview.core.state.TargetKind
import com.salahview.tv.demo.DemoController
import com.salahview.tv.demo.DemoScenario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/** Every preview must actually put the real engine into the state it advertises. */
class DemoScenarioTest {
    private val base = SalahSettings(setupCompleted = true)
    private val now = Instant.parse("2026-11-29T08:00:00Z")

    private fun eval(sc: DemoScenario, plusSeconds: Long = 0) = DemoController.build(sc, base, now).let { d ->
        val settings = d.settingsOverride(base)
        val state = PrayerStateEngine(ScheduleEngine(settings)).evaluate(now.plusMillis(d.clockOffsetMillis).plusSeconds(plusSeconds), Overrides(forceNight = d.forceNight))
        d to state
    }

    @Test fun adhanScenariosReachPrayerTime() {
        for (sc in listOf(DemoScenario.FAJR, DemoScenario.DHUHR, DemoScenario.MAGHRIB, DemoScenario.ISHA)) {
            val (_, before) = eval(sc)
            assertTrue("$sc starts just before adhan", before.phase == Phase.PRE_PRAYER)
            val (_, after) = eval(sc, plusSeconds = 20)
            assertEquals("$sc reaches adhan", Phase.PRAYER_TIME, after.phase)
        }
    }

    @Test fun otherScenarios() {
        assertEquals(TargetKind.SUNRISE, eval(DemoScenario.SUNRISE).second.target.kind)
        assertEquals(Phase.PRE_PRAYER, eval(DemoScenario.ASR_PRE).second.phase)
        assertEquals(Phase.IQAMAH_COUNTDOWN, eval(DemoScenario.IQAMAH).second.phase)
        assertEquals(Phase.IN_PRAYER, eval(DemoScenario.IN_PRAYER).second.phase)
        assertEquals(Phase.POST_PRAYER, eval(DemoScenario.POST_PRAYER).second.phase)
        val midnight = eval(DemoScenario.MIDNIGHT).second
        assertTrue(midnight.target.isTomorrow)
        val afterMidnight = eval(DemoScenario.MIDNIGHT, plusSeconds = 30).second
        assertTrue(!afterMidnight.target.isTomorrow && afterMidnight.today.date == midnight.today.date.plusDays(1))
        val jumuah = eval(DemoScenario.JUMUAH).second
        assertTrue(jumuah.isFriday)
        assertEquals(TargetKind.JUMUAH, jumuah.target.kind)
        assertTrue(eval(DemoScenario.RAMADAN_FASTING).second.ramadan!!.isFasting)
        val iftar = eval(DemoScenario.RAMADAN_IFTAR, plusSeconds = 25).second
        assertEquals(Phase.PRAYER_TIME, iftar.phase)
        assertNotNull(eval(DemoScenario.RAMADAN_SUHOOR).second.ramadan!!.untilImsak)
        assertEquals(EidPhase.COUNTDOWN, eval(DemoScenario.EID_COUNTDOWN).second.eid!!.phase)
        assertEquals(EidPhase.PRAYER_TODAY, eval(DemoScenario.EID_DAY).second.eid!!.phase)
        assertTrue(eval(DemoScenario.NIGHT).second.isNight)
        assertTrue(eval(DemoScenario.OFFLINE).first.forceOffline)
    }
}
