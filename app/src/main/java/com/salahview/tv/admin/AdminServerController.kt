package com.salahview.tv.admin

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import com.salahview.core.admin.AdminApi
import com.salahview.core.admin.AdminBackend
import com.salahview.core.admin.AudioSlot
import com.salahview.core.admin.MiniHttpServer
import com.salahview.core.prayer.Prayer
import com.salahview.core.schedule.ScheduleEngine
import com.salahview.core.security.Pin
import com.salahview.core.settings.SalahSettings
import com.salahview.tv.data.SettingsRepository
import com.salahview.tv.system.NetworkInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File
import java.time.Instant
import java.time.LocalDate

data class AdminServerState(val running: Boolean = false, val url: String? = null, val error: Boolean = false)

/**
 * Runs the LAN admin panel while enabled in settings. Off by default. Advertised via
 * DNS-SD ("_http._tcp", name "SalahView") so phone apps that browse mDNS can find it;
 * the TV always shows its IP address too, because plain ".local" host names are not
 * resolvable on every phone/router.
 */
class AdminServerController(
    private val context: Context,
    private val settings: SettingsRepository,
    private val backgrounds: com.salahview.tv.data.BackgroundRepository,
    scope: CoroutineScope,
) : AdminBackend {

    private val _state = MutableStateFlow(AdminServerState())
    val state: StateFlow<AdminServerState> = _state.asStateFlow()

    private var server: MiniHttpServer? = null
    private var nsdListener: NsdManager.RegistrationListener? = null
    private val api = AdminApi(this) { settings.current.remoteAdmin.pairingCode }

    init {
        scope.launch(Dispatchers.IO) {
            settings.settings
                .map { it.remoteAdmin.enabled to it.remoteAdmin.port }
                .distinctUntilChanged()
                .collect { (enabled, port) ->
                    stopServer()
                    if (enabled) {
                        if (settings.current.remoteAdmin.pairingCode.isBlank()) regeneratePairingCode()
                        startServer(port)
                    }
                }
        }
    }

    fun regeneratePairingCode() {
        settings.update { it.copy(remoteAdmin = it.remoteAdmin.copy(pairingCode = Pin.newPairingCode())) }
    }

    fun refreshAddress() {
        val s = server ?: return
        _state.value = _state.value.copy(url = NetworkInfo.localIpv4()?.let { "http://$it:${s.port}" })
    }

    private fun startServer(port: Int) {
        try {
            val srv = MiniHttpServer(port, api::handle)
            srv.start()
            server = srv
            _state.value = AdminServerState(running = true, url = NetworkInfo.localIpv4()?.let { "http://$it:$port" })
            registerNsd(port)
        } catch (_: Exception) {
            _state.value = AdminServerState(running = false, error = true)
        }
    }

    private fun stopServer() {
        server?.stop()
        server = null
        unregisterNsd()
        _state.value = AdminServerState()
    }

    private fun registerNsd(port: Int) {
        try {
            val nsd = context.getSystemService(NsdManager::class.java) ?: return
            val info = NsdServiceInfo().apply {
                serviceName = "SalahView"
                serviceType = "_http._tcp."
                setPort(port)
            }
            val listener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(serviceInfo: NsdServiceInfo) {}
                override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {}
                override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
            }
            nsd.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
            nsdListener = listener
        } catch (_: Exception) {
            nsdListener = null
        }
    }

    private fun unregisterNsd() {
        val l = nsdListener ?: return
        runCatching { context.getSystemService(NsdManager::class.java)?.unregisterService(l) }
        nsdListener = null
    }

    // --- AdminBackend --------------------------------------------------------------

    override fun currentSettings(): SalahSettings = settings.current

    override fun applySettings(settings: SalahSettings) = this.settings.replace(settings)

    override fun statusJson(): String {
        val s = settings.current
        val engine = ScheduleEngine(s)
        val today = LocalDate.now(engine.zone)
        val day = engine.day(today)
        return buildJsonObject {
            put("now", Instant.now().toString())
            put("date", today.toString())
            put("hijri", "${day.hijri.day} ${day.hijri.monthInfo.english} ${day.hijri.year}")
            put("location", "${s.location.city}, ${s.location.country}")
            put("timeZone", engine.zone.id)
            put("isFriday", day.isFriday)
            put("isRamadan", day.isRamadan)
            put("customAudio", File(context.filesDir, "audio/${AudioSlot.ADHAN.fileName}").isFile)
            put("customFajrAudio", File(context.filesDir, "audio/${AudioSlot.FAJR.fileName}").isFile)
            put("prayers", buildJsonArray {
                for (p in Prayer.entries) {
                    add(buildJsonObject {
                        put("prayer", p.name)
                        put("adhan", day.times[p].atZone(engine.zone).toLocalTime().toString().take(5))
                        val e = day.event(p)
                        e?.iqamah?.let { put("iqamah", it.atZone(engine.zone).toLocalTime().toString().take(5)) }
                        if (e?.isJumuah == true) put("jumuah", buildJsonArray {
                            e.jumuahTimes.forEach { add(kotlinx.serialization.json.JsonPrimitive(it.atZone(engine.zone).toLocalTime().toString().take(5))) }
                        })
                    })
                }
            })
        }.toString()
    }

    override fun saveAudio(bytes: ByteArray, mimeType: String, slot: AudioSlot): Boolean = try {
        val dir = File(context.filesDir, "audio").apply { mkdirs() }
        val tmp = File(dir, "${slot.fileName}.tmp")
        tmp.writeBytes(bytes)
        val target = File(dir, slot.fileName)
        target.delete()
        tmp.renameTo(target)
    } catch (_: Exception) {
        false
    }

    override fun saveKhutbah(bytes: ByteArray, name: String): String? = synchronized(this) {
        val id = com.salahview.core.settings.KhutbahLinks.nextUploadId(settings.current.khutbah.sources) ?: return null
        if (settings.current.khutbah.sources.size >= com.salahview.core.settings.KhutbahSettings.MAX_SOURCES) return null
        try {
            val dir = File(context.filesDir, "khutbah").apply { mkdirs() }
            val tmp = File(dir, "$id.tmp")
            tmp.writeBytes(bytes)
            val target = File(dir, id)
            target.delete()
            if (!tmp.renameTo(target)) return null
            settings.update { st ->
                val k = st.khutbah
                st.copy(khutbah = k.copy(
                    sources = k.sources + com.salahview.core.settings.KhutbahSource(id, name),
                    selectedId = k.selectedId ?: id,
                ))
            }
            id
        } catch (_: Exception) {
            null
        }
    }

    override fun deleteKhutbah(id: String) {
        File(context.filesDir, "khutbah/$id").delete()
        settings.update { st -> st.copy(khutbah = st.khutbah.copy(sources = st.khutbah.sources.filterNot { it.id == id })) }
    }

    override fun deleteAudio(slot: AudioSlot) {
        File(context.filesDir, "audio/${slot.fileName}").delete()
    }

    override fun saveBackground(bytes: ByteArray): Boolean = backgrounds.save(bytes)
    override fun deleteBackground(id: String) = backgrounds.delete(id)
    override fun listBackgrounds(): List<String> = backgrounds.ids()

    override fun adminPageHtml(): String = try {
        context.assets.open("admin/index.html").bufferedReader().use { it.readText() }
    } catch (_: Exception) {
        "<!doctype html><title>SalahView</title><p>Admin page unavailable.</p>"
    }
}
