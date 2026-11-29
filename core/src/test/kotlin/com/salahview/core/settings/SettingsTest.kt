package com.salahview.core.settings

import com.salahview.core.prayer.CalculationMethod
import com.salahview.core.prayer.PrayerOffsets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsTest {
    @Test
    fun defaultsAreAbuDhabi() {
        val s = SalahSettings()
        assertEquals("Abu Dhabi", s.location.city)
        assertEquals("UAE", s.location.country)
        assertEquals("Asia/Dubai", s.location.timeZoneId)
        assertEquals(CalculationMethod.DUBAI, s.prayer.method)
        assertTrue(SettingsValidator.validate(s).isEmpty())
        assertEquals(false, s.audio.enabled) // never plays sound unless explicitly enabled
    }

    @Test
    fun roundTrip() {
        val s = SalahSettings(setupCompleted = true, language = AppLanguage.ARABIC,
            prayer = PrayerSettings(method = CalculationMethod.KARACHI, offsets = PrayerOffsets(fajr = 2, isha = -3)))
        assertEquals(s, SettingsCodec.decodeOrNull(SettingsCodec.encode(s)))
    }

    @Test
    fun corruptOrHostileInputNeverCrashes() {
        assertNull(SettingsCodec.decodeOrNull("not json"))
        assertNull(SettingsCodec.decodeOrNull(""))
        val partial = SettingsCodec.decodeOrNull("""{"location":{"city":"Doha"},"unknownField":42}""")!!
        assertEquals("Doha", partial.location.city)
        assertEquals(24.4539, partial.location.latitude, 0.0)
        val badEnum = SettingsCodec.decodeOrNull("""{"prayer":{"method":"NOT_A_METHOD"},"language":"KLINGON"}""")!!
        assertEquals(CalculationMethod.DUBAI, badEnum.prayer.method)
        assertEquals(AppLanguage.ENGLISH, badEnum.language)
    }

    @Test
    fun sanitizeClampsEverything() {
        val bad = SalahSettings(
            location = LocationSettings(city = "  ", latitude = 200.0, longitude = Double.NaN, timeZoneId = "Mars/Olympus"),
            prayer = PrayerSettings(offsets = PrayerOffsets(fajr = 500), hijriAdjustmentDays = 9, customFajrAngle = 90.0),
            iqamah = IqamahSettings(isha = IqamahPrayerConfig(IqamahRule(IqamahMode.FIXED, offsetMinutes = 999, fixedTime = "25:99"))),
            jumuah = JumuahSettings(times = listOf("13:30", "bad", "12:30", "12:30")),
            night = NightSettings(start = "x", brightness = 5f),
            display = DisplaySettings(brightness = 0f, overscanPercent = 50),
            weather = WeatherSettings(baseUrl = "http://evil.example", refreshMinutes = 1),
            remoteAdmin = RemoteAdminSettings(port = 80, pairingCode = "12"),
        )
        assertTrue(SettingsValidator.validate(bad).size >= 8)
        val s = SettingsValidator.sanitize(bad)
        assertEquals("Abu Dhabi", s.location.city)
        assertEquals(24.4539, s.location.latitude, 0.0)
        assertEquals(54.3773, s.location.longitude, 0.0)
        assertEquals("Asia/Dubai", s.location.timeZoneId)
        assertEquals(30, s.prayer.offsets.fajr)
        assertEquals(3, s.prayer.hijriAdjustmentDays)
        assertEquals(25.0, s.prayer.customFajrAngle, 0.0)
        assertEquals(IqamahMode.OFFSET, s.iqamah.isha.rule.mode)
        assertEquals(90, s.iqamah.isha.rule.offsetMinutes)
        assertEquals(listOf("12:30", "13:30"), s.jumuah.times)
        assertEquals("23:00", s.night.start)
        assertEquals(1f, s.night.brightness)
        assertEquals(0.3f, s.display.brightness)
        assertEquals(6, s.display.overscanPercent)
        assertEquals("https://api.open-meteo.com", s.weather.baseUrl)
        assertEquals(15, s.weather.refreshMinutes)
        assertEquals(8080, s.remoteAdmin.port)
        assertEquals("", s.remoteAdmin.pairingCode)
        // sanitized output passes validation (except intrinsic things like an empty Jumu'ah list)
        assertTrue(SettingsValidator.validate(s).isEmpty())
    }

    @Test
    fun jumuahWithNoValidTimesIsDisabled() {
        val s = SettingsValidator.sanitize(SalahSettings(jumuah = JumuahSettings(times = listOf("x"))))
        assertEquals(false, s.jumuah.enabled)
    }
}
