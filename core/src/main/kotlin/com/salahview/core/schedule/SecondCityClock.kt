package com.salahview.core.schedule

import com.salahview.core.prayer.Prayer
import com.salahview.core.settings.LocationSettings
import com.salahview.core.settings.SalahSettings
import com.salahview.core.settings.SecondCity
import java.time.Instant
import java.time.ZoneId

/** Local time and next prayer in a second city (e.g. family abroad). */
data class SecondCityInfo(val city: SecondCity, val zone: ZoneId, val nextPrayer: Prayer, val nextTime: Instant)

class SecondCityClock(base: SalahSettings, val city: SecondCity) {
    private val engine = ScheduleEngine(
        base.copy(
            location = LocationSettings(city.city, "", city.cityArabic, "", city.latitude, city.longitude, city.timeZoneId, false),
            prayer = base.prayer.copy(method = city.method, madhab = city.madhab),
        ),
    )

    fun at(now: Instant): SecondCityInfo {
        val today = now.atZone(engine.zone).toLocalDate()
        for (date in listOf(today, today.plusDays(1))) {
            val times = engine.day(date).times
            for (p in listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)) {
                if (times[p].isAfter(now)) return SecondCityInfo(city, engine.zone, p, times[p])
            }
        }
        val t = engine.day(today.plusDays(2)).times.fajr
        return SecondCityInfo(city, engine.zone, Prayer.FAJR, t)
    }
}
