package com.salahview.core.weather

import com.salahview.core.settings.WeatherSettings
import com.salahview.core.store.AtomicJsonFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class WeatherTest {
    @get:Rule val tmp = TemporaryFolder()

    private val good = """{"latitude":24.45,"longitude":54.375,"current":{"time":"2026-11-29T16:00","temperature_2m":27.4,
        "relative_humidity_2m":55,"weather_code":1,"is_day":1},"daily":{"sunrise":["2026-11-29T06:41"],"sunset":["2026-11-29T17:33"]}}"""

    @Test
    fun parsesValidResponse() {
        val s = OpenMeteo.parse(good, 1000, 24.45, 54.37)!!
        assertEquals(27.4, s.temperatureC, 0.0)
        assertEquals(55, s.humidity)
        assertEquals(WeatherCondition.PARTLY_CLOUDY, s.condition)
        assertEquals("06:41", s.sunrise)
        assertEquals("17:33", s.sunset)
    }

    @Test
    fun rejectsMalformedOrImplausible() {
        assertNull(OpenMeteo.parse("<html>502</html>", 0, 0.0, 0.0))
        assertNull(OpenMeteo.parse("""{"current":{}}""", 0, 0.0, 0.0))
        assertNull(OpenMeteo.parse("""{"current":{"temperature_2m":"hot","weather_code":1}}""", 0, 0.0, 0.0))
        assertNull(OpenMeteo.parse("""{"current":{"temperature_2m":500,"weather_code":1}}""", 0, 0.0, 0.0))
        val noHumidity = OpenMeteo.parse("""{"current":{"temperature_2m":20,"relative_humidity_2m":180,"weather_code":99}}""", 0, 0.0, 0.0)!!
        assertNull(noHumidity.humidity)
        assertEquals(WeatherCondition.THUNDER, noHumidity.condition)
    }

    @Test
    fun urlSendsOnlyRoundedCoordinates() {
        val u = OpenMeteo.url("https://api.open-meteo.com", 24.453912, 54.377311)
        assertTrue(u.startsWith("https://api.open-meteo.com/v1/forecast?latitude=24.45&longitude=54.38"))
        assertFalse(u.contains("apikey"))
    }

    @Test
    fun offlineKeepsCacheAndBacksOff() {
        var now = 1_000_000_000L
        var online = true
        val file = File(tmp.root, "weather.json")
        val repo = WeatherRepository(AtomicJsonFile(file), fetch = { if (online) good else throw IOException("no network") }, clock = { now })
        assertNull(repo.view(24.45, 54.37).snapshot)
        assertTrue(repo.refresh(WeatherSettings(), 24.45, 54.37))
        assertNotNull(repo.view(24.45, 54.37).snapshot)

        online = false
        now += 60 * 60_000
        assertFalse(repo.refresh(WeatherSettings(), 24.45, 54.37))
        val v = repo.view(24.45, 54.37)
        assertNotNull("cached data survives failures", v.snapshot)
        assertTrue(v.lastAttemptFailed)
        assertEquals(60_000, repo.nextRefreshDelay(WeatherSettings(), 24.45, 54.37))
        repo.refresh(WeatherSettings(), 24.45, 54.37)
        assertEquals(120_000, repo.nextRefreshDelay(WeatherSettings(), 24.45, 54.37))

        // App restart while offline: cache is loaded from disk
        val restarted = WeatherRepository(AtomicJsonFile(file), fetch = { throw IOException() }, clock = { now })
        assertNotNull(restarted.view(24.45, 54.37).snapshot)
        // After 3h it is shown as stale; after 24h it is no longer shown
        now += 3 * 3600_000L
        assertTrue(restarted.view(24.45, 54.37).stale)
        now += 24 * 3600_000L
        assertNull(restarted.view(24.45, 54.37).snapshot)

        // Bad response does not replace the cache
        online = true
        val bad = WeatherRepository(AtomicJsonFile(file), fetch = { "garbage" }, clock = { 1_000_000_000L + 60_000 })
        assertFalse(bad.refresh(WeatherSettings(), 24.45, 54.37))
        assertNotNull(bad.view(24.45, 54.37).snapshot)
        // Moving the location invalidates the cached snapshot
        assertNull(bad.view(51.5, -0.12).snapshot)
    }

    @Test
    fun disabledWeatherDoesNothing() {
        var calls = 0
        val repo = WeatherRepository(AtomicJsonFile(File(tmp.root, "w.json")), fetch = { calls++; good })
        assertFalse(repo.refresh(WeatherSettings(enabled = false), 0.0, 0.0))
        assertEquals(0, calls)
    }
}
