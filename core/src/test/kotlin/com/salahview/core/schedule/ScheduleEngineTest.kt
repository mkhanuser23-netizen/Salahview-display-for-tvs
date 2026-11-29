package com.salahview.core.schedule

import com.salahview.core.Fixtures
import com.salahview.core.prayer.CalculationMethod
import com.salahview.core.prayer.Prayer
import com.salahview.core.settings.EidType
import com.salahview.core.settings.IqamahMode
import com.salahview.core.settings.IqamahPrayerConfig
import com.salahview.core.settings.IqamahRule
import com.salahview.core.settings.LocationSettings
import com.salahview.core.settings.ModeSwitch
import com.salahview.core.settings.PrayerSettings
import com.salahview.core.settings.RamadanSettings
import com.salahview.core.settings.SalahSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class ScheduleEngineTest {
    private val sunday = LocalDate.of(2026, 11, 29)
    private val friday = LocalDate.of(2026, 12, 4)

    @Test
    fun abuDhabiDefaultsAreSane() {
        val day = Fixtures.engine().day(sunday)
        val local = day.times.asList().map { it.second.atZone(day.zone).toLocalTime() }
        // Expected local ranges for late November in Abu Dhabi.
        assertTrue(local[0] in LocalTime.of(5, 10)..LocalTime.of(5, 35))   // Fajr
        assertTrue(local[1] in LocalTime.of(6, 30)..LocalTime.of(6, 50))   // Sunrise
        assertTrue(local[2] in LocalTime.of(12, 0)..LocalTime.of(12, 20))  // Dhuhr
        assertTrue(local[3] in LocalTime.of(15, 0)..LocalTime.of(15, 25))  // Asr
        assertTrue(local[4] in LocalTime.of(17, 30)..LocalTime.of(17, 45)) // Maghrib
        assertTrue(local[5] in LocalTime.of(18, 45)..LocalTime.of(19, 5))  // Isha
        assertEquals(5, day.events.size)
        assertFalse(day.isFriday)
        assertEquals(19, day.hijri.day)
    }

    @Test
    fun iqamahOffsetsAreSeparateFromAdhan() {
        val day = Fixtures.engine().day(sunday)
        val maghrib = day.event(Prayer.MAGHRIB)!!
        assertEquals(Duration.ofMinutes(10), Duration.between(maghrib.adhan, maghrib.iqamah))
        assertEquals(Duration.ofMinutes(20), Duration.between(day.event(Prayer.FAJR)!!.adhan, day.event(Prayer.FAJR)!!.iqamah))
    }

    @Test
    fun fixedIqamahAndFallback() {
        val s = SalahSettings().let {
            it.copy(iqamah = it.iqamah.copy(
                isha = IqamahPrayerConfig(IqamahRule(IqamahMode.FIXED, offsetMinutes = 15, fixedTime = "20:00")),
                fajr = IqamahPrayerConfig(IqamahRule(IqamahMode.FIXED, offsetMinutes = 25, fixedTime = "04:00")),
            ))
        }
        val day = Fixtures.engine(s).day(sunday)
        assertEquals(LocalTime.of(20, 0), day.event(Prayer.ISHA)!!.iqamah!!.atZone(day.zone).toLocalTime())
        // 04:00 is before the Fajr adhan: falls back to adhan + offset and is flagged.
        val fajr = day.event(Prayer.FAJR)!!
        assertEquals(Duration.ofMinutes(25), Duration.between(fajr.adhan, fajr.iqamah))
        assertTrue(fajr.iqamahAdjusted)
    }

    @Test
    fun weekdayOverride() {
        val s = SalahSettings().let {
            it.copy(iqamah = it.iqamah.copy(
                asr = IqamahPrayerConfig(IqamahRule(offsetMinutes = 20), weekdayOverrides = mapOf(7 to IqamahRule(offsetMinutes = 5))),
            ))
        }
        val e = Fixtures.engine(s)
        val sun = e.day(sunday).event(Prayer.ASR)!!
        val mon = e.day(sunday.plusDays(1)).event(Prayer.ASR)!!
        assertEquals(Duration.ofMinutes(5), Duration.between(sun.adhan, sun.iqamah))
        assertEquals(Duration.ofMinutes(20), Duration.between(mon.adhan, mon.iqamah))
    }

    @Test
    fun iqamahDisabled() {
        val day = Fixtures.engine(SalahSettings().let { it.copy(iqamah = it.iqamah.copy(enabled = false)) }).day(sunday)
        assertTrue(day.events.all { it.iqamah == null })
    }

    @Test
    fun fridayDetectionAndJumuah() {
        val day = Fixtures.engine().day(friday)
        assertTrue(day.isFriday)
        val dhuhr = day.event(Prayer.DHUHR)!!
        assertTrue(dhuhr.isJumuah)
        assertNull(dhuhr.iqamah)
        assertEquals(listOf(LocalTime.of(12, 30), LocalTime.of(13, 30)), dhuhr.jumuahTimes.map { it.atZone(day.zone).toLocalTime() })
        // Other prayers on Friday keep their iqamah
        assertTrue(day.event(Prayer.ASR)!!.iqamah != null)
        // Jumu'ah disabled -> normal Dhuhr
        val off = Fixtures.engine(SalahSettings().let { it.copy(jumuah = it.jumuah.copy(enabled = false)) }).day(friday)
        assertFalse(off.event(Prayer.DHUHR)!!.isJumuah)
    }

    @Test
    fun ramadanDetectionIsDerivedFromHijri() {
        val e = Fixtures.engine()
        assertFalse(e.isRamadan(LocalDate.of(2027, 2, 7)))
        assertTrue(e.isRamadan(LocalDate.of(2027, 2, 8)))  // 1 Ramadan 1448
        assertTrue(e.isRamadan(LocalDate.of(2027, 3, 8)))  // 29 Ramadan (Umm al-Qura: 29-day month)
        assertFalse(e.isRamadan(LocalDate.of(2027, 3, 9))) // 1 Shawwal
        // Manual switches
        assertTrue(Fixtures.engine(SalahSettings(ramadan = RamadanSettings(mode = ModeSwitch.ON))).isRamadan(sunday))
        assertFalse(Fixtures.engine(SalahSettings(ramadan = RamadanSettings(mode = ModeSwitch.OFF))).isRamadan(LocalDate.of(2027, 2, 15)))
        // Hijri adjustment moves the start of Ramadan
        val adjusted = Fixtures.engine(SalahSettings(prayer = PrayerSettings(hijriAdjustmentDays = -1)))
        assertFalse(adjusted.isRamadan(LocalDate.of(2027, 2, 8)))
        assertTrue(adjusted.isRamadan(LocalDate.of(2027, 2, 9)))
    }

    @Test
    fun imsakAndUmmAlQuraRamadanIsha() {
        val s = SalahSettings(prayer = PrayerSettings(method = CalculationMethod.UMM_AL_QURA))
        val e = Fixtures.engine(s)
        val ramadanDay = e.day(LocalDate.of(2027, 2, 15))
        val normalDay = e.day(LocalDate.of(2027, 1, 15))
        assertEquals(Duration.ofMinutes(10), Duration.between(ramadanDay.imsak, ramadanDay.times.fajr))
        assertEquals(120, Duration.between(ramadanDay.times.maghrib, ramadanDay.times.isha).toMinutes())
        assertEquals(90, Duration.between(normalDay.times.maghrib, normalDay.times.isha).toMinutes())
    }

    @Test
    fun eidAutoAndManual() {
        val e = Fixtures.engine()
        assertEquals(EidType.FITR, e.eidOn(LocalDate.of(2027, 3, 9)))
        val adha = (0..400L).map { LocalDate.of(2027, 1, 1).plusDays(it) }.first { e.eidOn(it) == EidType.ADHA }
        assertEquals(12, e.hijriFor(adha).month); assertEquals(10, e.hijriFor(adha).day)
        val eidDay = e.eidDay(EidType.FITR, LocalDate.of(2027, 3, 9))
        assertTrue(eidDay.prayerTimeApproximate)
        val manual = Fixtures.engine(SalahSettings().let { it.copy(eid = it.eid.copy(fitrDate = "2027-03-11", fitrPrayerTime = "06:05")) })
        assertNull(manual.eidOn(LocalDate.of(2027, 3, 9)))
        assertEquals(EidType.FITR, manual.eidOn(LocalDate.of(2027, 3, 11)))
        val m = manual.eidDay(EidType.FITR, LocalDate.of(2027, 3, 11))
        assertFalse(m.prayerTimeApproximate)
        assertEquals(LocalTime.of(6, 5), m.prayerTime.atZone(manual.zone).toLocalTime())
        assertNull(Fixtures.engine(SalahSettings().let { it.copy(eid = it.eid.copy(enabled = false)) }).eidOn(LocalDate.of(2027, 3, 9)))
    }

    @Test
    fun polarDayIsApproximatedNotCrashing() {
        val tromso = SalahSettings(location = LocationSettings(city = "Tromsø", latitude = 69.6492, longitude = 18.9553, timeZoneId = "Europe/Oslo"))
        val e = ScheduleEngine(tromso)
        val midsummer = e.day(LocalDate.of(2027, 6, 21))
        assertTrue(midsummer.approximated)
        val t = midsummer.times
        assertTrue(t.fajr < t.sunrise && t.sunrise < t.dhuhr && t.dhuhr < t.asr && t.asr < t.maghrib && t.maghrib < t.isha)
        assertFalse(e.day(LocalDate.of(2027, 3, 21)).approximated)
    }

    @Test
    fun dstTransitionDaysAreOrdered() {
        for ((zone, lat, lon, dates) in listOf(
            listOf("Europe/London", 51.5074, -0.1278, listOf(LocalDate.of(2026, 3, 29), LocalDate.of(2026, 10, 25))),
            listOf("America/New_York", 40.7128, -74.006, listOf(LocalDate.of(2026, 3, 8), LocalDate.of(2026, 11, 1))),
        )) {
            @Suppress("UNCHECKED_CAST")
            val e = ScheduleEngine(SalahSettings(location = LocationSettings(latitude = lat as Double, longitude = lon as Double, timeZoneId = zone as String)))
            for (d in dates as List<LocalDate>) {
                val t = e.day(d).times
                assertTrue(t.fajr < t.sunrise && t.sunrise < t.dhuhr && t.dhuhr < t.asr && t.asr < t.maghrib && t.maghrib < t.isha)
                assertEquals(d, t.dhuhr.atZone(ZoneId.of(zone)).toLocalDate())
            }
        }
    }

    @Test
    fun deviceTimeZoneOption() {
        val s = SalahSettings(location = LocationSettings(useDeviceTimeZone = true))
        assertEquals(ZoneId.of("Asia/Karachi"), ScheduleEngine(s, ZoneId.of("Asia/Karachi")).zone)
        assertEquals(ZoneId.of("Asia/Dubai"), ScheduleEngine(SalahSettings(), ZoneId.of("Asia/Karachi")).zone)
    }
}
