package com.salahview.core.weather

import com.salahview.core.settings.WeatherSettings
import com.salahview.core.store.AtomicJsonFile
import kotlinx.serialization.json.Json

/** What the UI shows: possibly-cached data and whether it is fresh. */
data class WeatherView(val snapshot: WeatherSnapshot?, val stale: Boolean, val lastAttemptFailed: Boolean)

/**
 * Offline-first weather: the cached snapshot is always served first; network refreshes
 * only replace it with validated data. Any failure (no network, timeout, HTTP error,
 * malformed body) keeps the cache and is reported as a quiet "offline" flag.
 *
 * [fetch] performs the HTTP GET and returns the body, or throws.
 */
class WeatherRepository(
    private val store: AtomicJsonFile,
    private val fetch: (url: String) -> String,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile private var cached: WeatherSnapshot? =
        store.read { runCatching { json.decodeFromString(WeatherSnapshot.serializer(), it) }.getOrNull() }

    @Volatile var consecutiveFailures: Int = 0
        private set

    @Volatile var lastAttemptMillis: Long = 0
        private set

    fun view(latitude: Double, longitude: Double): WeatherView {
        val now = clock()
        val s = cached?.takeIf { WeatherPolicy.isUsable(it, now, latitude, longitude) }
        return WeatherView(s, s == null || WeatherPolicy.isStale(s, now), consecutiveFailures > 0)
    }

    /** Milliseconds until the next refresh should be attempted. */
    fun nextRefreshDelay(settings: WeatherSettings, latitude: Double, longitude: Double): Long {
        val now = clock()
        val s = cached
        val interval = WeatherPolicy.nextAttemptDelayMs(settings.refreshMinutes, consecutiveFailures)
        val reference = if (consecutiveFailures > 0 || s == null || !WeatherPolicy.isUsable(s, now, latitude, longitude)) {
            lastAttemptMillis
        } else {
            s.fetchedAtMillis
        }
        return (reference + interval - now).coerceAtLeast(0)
    }

    /** Attempts one refresh. Returns true when fresh data was stored. Never throws. */
    fun refresh(settings: WeatherSettings, latitude: Double, longitude: Double): Boolean {
        if (!settings.enabled) return false
        lastAttemptMillis = clock()
        val body = try {
            fetch(OpenMeteo.url(settings.baseUrl, latitude, longitude, settings.apiKey))
        } catch (_: Exception) {
            consecutiveFailures++
            return false
        }
        val parsed = OpenMeteo.parse(body, clock(), latitude, longitude)
        if (parsed == null) {
            consecutiveFailures++
            return false
        }
        cached = parsed
        consecutiveFailures = 0
        runCatching { store.write(json.encodeToString(WeatherSnapshot.serializer(), parsed)) }
        return true
    }
}
