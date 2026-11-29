package com.salahview.tv.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import com.salahview.core.settings.SalahSettings
import com.salahview.core.store.AtomicJsonFile
import com.salahview.core.weather.WeatherRepository
import com.salahview.core.weather.WeatherView
import com.salahview.tv.demo.DemoState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Optional weather. Purely additive: every failure path keeps the cached snapshot and the
 * prayer display never depends on it. Fetches only when enabled, online, and due.
 */
class WeatherService(
    context: Context,
    settings: StateFlow<SalahSettings>,
    demo: StateFlow<DemoState?>,
    scope: CoroutineScope,
) {
    private val repo = WeatherRepository(AtomicJsonFile(File(context.filesDir, "weather.json")), ::httpGet)
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private val online = MutableStateFlow(isOnlineNow())
    private val _view = MutableStateFlow(WeatherView(null, stale = true, lastAttemptFailed = false))
    val view: StateFlow<WeatherView> = _view.asStateFlow()
    val isOnline: StateFlow<Boolean> = online.asStateFlow()

    init {
        registerNetworkCallback()
        @OptIn(ExperimentalCoroutinesApi::class)
        scope.launch {
            combine(settings, online, demo) { s, on, d -> Triple(s, on && d?.forceOffline != true, d?.forceOffline == true) }
                .distinctUntilChanged { a, b ->
                    a.first.weather == b.first.weather && a.first.location == b.first.location && a.second == b.second && a.third == b.third
                }
                .collectLatest { (s, isOnline, forcedOffline) ->
                    val lat = s.location.latitude
                    val lon = s.location.longitude
                    publish(lat, lon, forcedOffline)
                    if (!s.weather.enabled || !isOnline) return@collectLatest
                    while (true) {
                        val wait = repo.nextRefreshDelay(s.weather, lat, lon)
                        if (wait > 0) delay(wait)
                        withContext(Dispatchers.IO) { repo.refresh(s.weather, lat, lon) }
                        publish(lat, lon, false)
                        delay(5_000)
                    }
                }
        }
    }

    private fun publish(lat: Double, lon: Double, forcedOffline: Boolean) {
        val v = repo.view(lat, lon)
        _view.value = if (forcedOffline) v.copy(stale = true, lastAttemptFailed = true) else v
    }

    private fun isOnlineNow(): Boolean = try {
        val caps = connectivity?.getNetworkCapabilities(connectivity.activeNetwork)
        caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    } catch (_: Exception) {
        false
    }

    private fun registerNetworkCallback() {
        try {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) { online.value = true }
                override fun onLost(network: Network) { online.value = isOnlineNow() }
                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                    online.value = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) || isOnlineNow()
                }
            }
            if (Build.VERSION.SDK_INT >= 24) {
                connectivity?.registerDefaultNetworkCallback(callback)
            } else {
                val request = android.net.NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build()
                connectivity?.registerNetworkCallback(request, callback)
            }
        } catch (_: Exception) {
            // Some TV firmwares restrict callbacks; we then retry on the normal schedule.
            online.value = true
        }
    }

    companion object {
        private const val MAX_BYTES = 256 * 1024

        /** HTTPS GET with strict timeouts and size limit. Throws on any failure. */
        @Throws(IOException::class)
        fun httpGet(url: String): String {
            val u = URL(url)
            if (u.protocol != "https") throw IOException("HTTPS required")
            val c = u.openConnection() as HttpURLConnection
            try {
                c.connectTimeout = 10_000
                c.readTimeout = 10_000
                c.instanceFollowRedirects = false
                c.setRequestProperty("Accept", "application/json")
                c.setRequestProperty("User-Agent", "SalahView-TV")
                if (c.responseCode != 200) throw IOException("HTTP ${c.responseCode}")
                c.inputStream.use { input ->
                    val buf = java.io.ByteArrayOutputStream()
                    val chunk = ByteArray(8192)
                    while (true) {
                        val n = input.read(chunk)
                        if (n < 0) break
                        buf.write(chunk, 0, n)
                        if (buf.size() > MAX_BYTES) throw IOException("response too large")
                    }
                    return buf.toString("UTF-8")
                }
            } finally {
                c.disconnect()
            }
        }
    }
}
