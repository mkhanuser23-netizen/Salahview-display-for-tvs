package com.salahview.core.weather

import com.salahview.core.settings.TemperatureUnit
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset

/** Broad condition groups derived from WMO weather interpretation codes. */
@Serializable
enum class WeatherCondition { CLEAR, PARTLY_CLOUDY, CLOUDY, FOG, DRIZZLE, RAIN, SNOW, THUNDER, DUST, UNKNOWN }

@Serializable
data class WeatherSnapshot(
    val temperatureC: Double,
    val humidity: Int? = null,
    val condition: WeatherCondition,
    val isDay: Boolean = true,
    val sunrise: String = "",
    val sunset: String = "",
    /** When the provider data was fetched (epoch ms). */
    val fetchedAtMillis: Long,
    val latitude: Double,
    val longitude: Double,
) {
    fun temperature(unit: TemperatureUnit): Double =
        if (unit == TemperatureUnit.CELSIUS) temperatureC else temperatureC * 9.0 / 5.0 + 32.0
}

object OpenMeteo {
    /**
     * Builds the forecast URL. Only coordinates (rounded to ~1 km) are sent — no device
     * or personal identifiers.
     */
    fun url(baseUrl: String, latitude: Double, longitude: Double, apiKey: String = ""): String {
        val lat = "%.2f".format(java.util.Locale.ROOT, latitude)
        val lon = "%.2f".format(java.util.Locale.ROOT, longitude)
        val key = if (apiKey.isNotBlank()) "&apikey=" + URLEncoder.encode(apiKey, "UTF-8") else ""
        return "${baseUrl.trimEnd('/')}/v1/forecast?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,relative_humidity_2m,weather_code,is_day" +
            "&daily=sunrise,sunset&forecast_days=1&timezone=auto$key"
    }

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /**
     * Parses and validates a response. Returns null for anything malformed or physically
     * implausible, so a bad response can never replace good cached data.
     */
    fun parse(body: String, nowMillis: Long, latitude: Double, longitude: Double): WeatherSnapshot? {
        if (body.length > 256_000) return null
        val root = try { json.parseToJsonElement(body) as? JsonObject } catch (_: Exception) { null } ?: return null
        val current = root["current"] as? JsonObject ?: return null
        val temp = (current["temperature_2m"] as? JsonPrimitive)?.doubleOrNull ?: return null
        if (!temp.isFinite() || temp < -90 || temp > 60) return null
        val humidity = (current["relative_humidity_2m"] as? JsonPrimitive)?.doubleOrNull?.toInt()?.takeIf { it in 0..100 }
        val code = (current["weather_code"] as? JsonPrimitive)?.intOrNull ?: return null
        val isDay = (current["is_day"] as? JsonPrimitive)?.intOrNull?.let { it == 1 } ?: true
        val daily = root["daily"] as? JsonObject
        fun firstTime(key: String): String {
            val v = ((daily?.get(key) as? JsonArray)?.firstOrNull() as? JsonPrimitive)?.content ?: return ""
            return try { LocalDateTime.parse(v).toLocalTime().toString().take(5) } catch (_: Exception) { "" }
        }
        return WeatherSnapshot(
            temperatureC = temp,
            humidity = humidity,
            condition = conditionFor(code),
            isDay = isDay,
            sunrise = firstTime("sunrise"),
            sunset = firstTime("sunset"),
            fetchedAtMillis = nowMillis,
            latitude = latitude,
            longitude = longitude,
        )
    }

    /** WMO 4677 weather interpretation codes as used by Open-Meteo. */
    fun conditionFor(code: Int): WeatherCondition = when (code) {
        0 -> WeatherCondition.CLEAR
        1, 2 -> WeatherCondition.PARTLY_CLOUDY
        3 -> WeatherCondition.CLOUDY
        45, 48 -> WeatherCondition.FOG
        51, 53, 55, 56, 57 -> WeatherCondition.DRIZZLE
        61, 63, 65, 66, 67, 80, 81, 82 -> WeatherCondition.RAIN
        71, 73, 75, 77, 85, 86 -> WeatherCondition.SNOW
        95, 96, 99 -> WeatherCondition.THUNDER
        6, 7, 8, 9, 30, 31, 32, 33, 34, 35 -> WeatherCondition.DUST
        else -> WeatherCondition.UNKNOWN
    }
}

/**
 * Refresh policy: honours the configured interval, backs off exponentially after
 * failures (max 2 h) and treats data older than [STALE_AFTER_MS] as stale (shown with an
 * offline marker) and older than [EXPIRED_AFTER_MS] as unusable.
 */
object WeatherPolicy {
    const val STALE_AFTER_MS = 2 * 60 * 60 * 1000L
    const val EXPIRED_AFTER_MS = 24 * 60 * 60 * 1000L
    private const val MAX_BACKOFF_MS = 2 * 60 * 60 * 1000L

    fun nextAttemptDelayMs(refreshMinutes: Int, consecutiveFailures: Int): Long {
        if (consecutiveFailures <= 0) return refreshMinutes * 60_000L
        val backoff = 60_000L * (1L shl (consecutiveFailures - 1).coerceAtMost(7))
        return backoff.coerceAtMost(MAX_BACKOFF_MS)
    }

    fun isStale(s: WeatherSnapshot, nowMillis: Long) = nowMillis - s.fetchedAtMillis > STALE_AFTER_MS
    fun isUsable(s: WeatherSnapshot, nowMillis: Long, lat: Double, lon: Double): Boolean =
        nowMillis - s.fetchedAtMillis in 0..EXPIRED_AFTER_MS &&
            kotlin.math.abs(s.latitude - lat) < 0.2 && kotlin.math.abs(s.longitude - lon) < 0.2

    @Suppress("unused")
    fun fetchedAt(s: WeatherSnapshot): Instant = Instant.ofEpochMilli(s.fetchedAtMillis).atOffset(ZoneOffset.UTC).toInstant()
}
