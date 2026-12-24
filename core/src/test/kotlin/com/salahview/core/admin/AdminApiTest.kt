package com.salahview.core.admin

import com.salahview.core.settings.SalahSettings
import com.salahview.core.settings.SettingsCodec
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.Socket
import java.net.URL

class AdminApiTest {
    private var settings = SalahSettings(setupCompleted = true).let { it.copy(kiosk = it.kiosk.copy(pinHash = "a".repeat(64), pinSalt = "s")) }
    private var audio: ByteArray? = null
    private var fajrAudio: ByteArray? = null
    private val bgs = mutableListOf<String>()
    private val backend = object : AdminBackend {
        override fun currentSettings() = settings
        override fun applySettings(settings: SalahSettings) { this@AdminApiTest.settings = settings }
        override fun statusJson() = """{"ok":true}"""
        override fun saveAudio(bytes: ByteArray, mimeType: String, slot: AudioSlot): Boolean {
            if (slot == AudioSlot.FAJR) fajrAudio = bytes else audio = bytes
            return true
        }
        override fun deleteAudio(slot: AudioSlot) { if (slot == AudioSlot.FAJR) fajrAudio = null else audio = null }
        override fun adminPageHtml() = "<html>SalahView</html>"
        override fun saveBackground(bytes: ByteArray): Boolean { if (bgs.size >= 8) return false; bgs += "bg${bgs.size + 1}"; return true }
        override fun deleteBackground(id: String) { bgs.remove(id) }
        override fun listBackgrounds(): List<String> = bgs.toList()
        override fun saveKhutbah(bytes: ByteArray, name: String): String? {
            val id = com.salahview.core.settings.KhutbahLinks.nextUploadId(settings.khutbah.sources) ?: return null
            settings = settings.copy(khutbah = settings.khutbah.copy(sources = settings.khutbah.sources + com.salahview.core.settings.KhutbahSource(id, name)))
            return id
        }
        override fun deleteKhutbah(id: String) {
            settings = settings.copy(khutbah = settings.khutbah.copy(sources = settings.khutbah.sources.filterNot { it.id == id }))
        }
    }
    private val api = AdminApi(backend) { "123456" }
    private val server = MiniHttpServer(0, api::handle, maxBodyBytes = 64 * 1024, bindAddress = InetAddress.getLoopbackAddress())

    @Before fun start() = server.start()
    @After fun stop() = server.stop()

    private fun call(method: String, path: String, body: String? = null, token: String? = null, type: String = "application/json", bytes: ByteArray? = null): Pair<Int, String> {
        val c = URL("http://127.0.0.1:${server.port}$path").openConnection() as HttpURLConnection
        c.requestMethod = method
        token?.let { c.setRequestProperty("Authorization", "Bearer $it") }
        val payload = bytes ?: body?.toByteArray()
        if (payload != null) {
            c.doOutput = true
            c.setRequestProperty("Content-Type", type)
            c.outputStream.use { it.write(payload) }
        }
        val code = c.responseCode
        val text = (if (code < 400) c.inputStream else c.errorStream)?.readBytes()?.toString(Charsets.UTF_8) ?: ""
        return code to text
    }

    private fun pair(): String {
        val (code, body) = call("POST", "/api/pair", """{"code":"123456"}""")
        assertEquals(200, code)
        return Regex("\"token\":\"([0-9a-f]+)\"").find(body)!!.groupValues[1]
    }

    @Test
    fun servesPageAndRequiresPairing() {
        assertEquals(200, call("GET", "/").first)
        assertEquals(401, call("GET", "/api/settings").first)
        assertEquals(401, call("GET", "/api/settings", token = "deadbeef").first)
        assertEquals(401, call("POST", "/api/pair", """{"code":"000000"}""").first)
        val token = pair()
        val (code, body) = call("GET", "/api/settings", token = token)
        assertEquals(200, code)
        assertFalse("PIN hash must never leave the TV", body.contains("a".repeat(64)))
    }

    @Test
    fun locksOutAfterRepeatedWrongCodes() {
        repeat(5) { assertEquals(401, call("POST", "/api/pair", """{"code":"999999"}""").first) }
        assertEquals(429, call("POST", "/api/pair", """{"code":"123456"}""").first)
    }

    @Test
    fun validatesAndProtectsSettings() {
        val token = pair()
        val invalid = SettingsCodec.encode(settings.copy(location = settings.location.copy(latitude = 123.0)))
        assertEquals(422, call("PUT", "/api/settings", invalid, token).first)
        val attempt = settings.copy(
            location = settings.location.copy(city = "Dubai"),
            kiosk = settings.kiosk.copy(pinHash = "", enabled = true),
        )
        assertEquals(200, call("PUT", "/api/settings", SettingsCodec.encode(attempt), token).first)
        assertEquals("Dubai", settings.location.city)
        assertEquals("kiosk PIN cannot be removed remotely", "a".repeat(64), settings.kiosk.pinHash)
        assertFalse(settings.kiosk.enabled)
        assertEquals(400, call("PUT", "/api/settings", "{oops", token).first)
    }

    @Test
    fun audioUploadChecksTypeAndSize() {
        val token = pair()
        val mp3 = "ID3".toByteArray() + ByteArray(100)
        assertEquals(415, call("POST", "/api/audio", token = token, type = "text/html", bytes = mp3).first)
        assertEquals(415, call("POST", "/api/audio", token = token, type = "audio/mpeg", bytes = ByteArray(100)).first)
        assertEquals(200, call("POST", "/api/audio", token = token, type = "audio/mpeg", bytes = mp3).first)
        assertTrue(audio != null)
        assertEquals(null, fajrAudio)
        assertEquals(200, call("POST", "/api/audio?slot=fajr", token = token, type = "audio/mpeg", bytes = mp3).first)
        assertTrue(fajrAudio != null)
        assertEquals(200, call("DELETE", "/api/audio?slot=fajr", token = token).first)
        assertEquals(null, fajrAudio)
        assertTrue("regular adhan untouched", audio != null)
        assertEquals(413, runCatching { call("POST", "/api/audio", token = token, type = "audio/mpeg", bytes = ByteArray(100 * 1024)).first }.getOrDefault(413))
    }

    @Test
    fun backgroundPhotos() {
        val token = pair()
        val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()) + ByteArray(100)
        assertEquals(415, call("POST", "/api/background", token = token, type = "image/jpeg", bytes = ByteArray(100)).first)
        repeat(8) { assertEquals(200, call("POST", "/api/background", token = token, type = "image/jpeg", bytes = jpeg).first) }
        assertEquals(409, call("POST", "/api/background", token = token, type = "image/jpeg", bytes = jpeg).first)
        assertTrue(call("GET", "/api/backgrounds", token = token).second.contains("bg8"))
        assertEquals(400, call("DELETE", "/api/background?id=../x", token = token).first)
        assertEquals(200, call("DELETE", "/api/background?id=bg3", token = token).first)
        assertFalse(bgs.contains("bg3"))
    }

    @Test
    fun rejectsForeignHostHeader() {
        Socket("127.0.0.1", server.port).use { s ->
            s.getOutputStream().write("GET / HTTP/1.1\r\nHost: attacker.example.com\r\n\r\n".toByteArray())
            val resp = s.getInputStream().readBytes().toString(Charsets.UTF_8)
            assertTrue(resp.startsWith("HTTP/1.1 403"))
        }
        assertTrue(AdminApi.isAllowedHost("192.168.1.20:8080"))
        assertTrue(AdminApi.isAllowedHost("salahview.local:8080"))
        assertFalse(AdminApi.isAllowedHost("evil.com"))
        assertFalse(AdminApi.isAllowedHost(null))
    }

    @Test
    fun onlyLocalNetworkClients() {
        fun ip(s: String) = InetAddress.getByName(s)
        assertTrue(MiniHttpServer.isLocalNetwork(ip("192.168.0.10")))
        assertTrue(MiniHttpServer.isLocalNetwork(ip("10.1.2.3")))
        assertTrue(MiniHttpServer.isLocalNetwork(ip("172.20.0.1")))
        assertTrue(MiniHttpServer.isLocalNetwork(ip("127.0.0.1")))
        assertTrue(MiniHttpServer.isLocalNetwork(ip("fd12::1")))
        assertFalse(MiniHttpServer.isLocalNetwork(ip("8.8.8.8")))
        assertFalse(MiniHttpServer.isLocalNetwork(ip("2001:4860::8888")))
    }

    @Test
    fun malformedRequestsAreRejected() {
        Socket("127.0.0.1", server.port).use { s ->
            s.getOutputStream().write("NONSENSE\r\n\r\n".toByteArray())
            assertTrue(s.getInputStream().readBytes().toString(Charsets.UTF_8).startsWith("HTTP/1.1 400"))
        }
    }

    @Test
    fun khutbahUploadNamesAndDeletes() {
        val t = pair()
        val mp3 = "ID3".toByteArray() + ByteArray(64)
        val (code, body) = call("POST", "/api/khutbah?name=Jumu%27ah%20khutbah", token = t, type = "audio/mpeg", bytes = mp3)
        assertEquals(200, code)
        assertTrue(body.contains("k1"))
        assertEquals("Jumu'ah khutbah", settings.khutbah.sources.single().name)
        assertEquals(415, call("POST", "/api/khutbah?name=x", token = t, type = "audio/mpeg", bytes = "hello world".toByteArray()).first)
        assertEquals(415, call("POST", "/api/khutbah", token = t, type = "text/html", bytes = mp3).first)
        assertEquals(400, call("DELETE", "/api/khutbah?id=../etc", token = t).first)
        assertEquals(200, call("DELETE", "/api/khutbah?id=k1", token = t).first)
        assertTrue(settings.khutbah.sources.isEmpty())
        assertEquals(401, call("POST", "/api/khutbah", type = "audio/mpeg", bytes = mp3).first)
    }

    @Test
    fun familyMessagesSendExpireAndSurviveStalePut() {
        val t = pair()
        val (code, body) = call("POST", "/api/message", """{"text":"  Salaam Nani, coming at 6!  ","from":"Ali","hours":3}""", token = t)
        assertEquals(200, code)
        val m = settings.messages.single()
        assertEquals("Salaam Nani, coming at 6!", m.text)
        assertEquals("Ali", m.from)
        assertEquals(3 * 3_600_000L, m.expiresAtMs - m.createdAtMs)
        assertTrue(body.contains(m.id))
        assertEquals(422, call("POST", "/api/message", """{"text":"   "}""", token = t).first)
        assertEquals(422, call("POST", "/api/message", """{"text":"${"x".repeat(201)}"}""", token = t).first)
        // A PUT from a page loaded before the message was sent must not delete it.
        val stale = SettingsCodec.encode(settings.copy(messages = emptyList()))
        assertEquals(200, call("PUT", "/api/settings", stale, token = t).first)
        assertEquals(1, settings.messages.size)
        assertEquals(404, call("DELETE", "/api/message?id=nope", token = t).first)
        assertEquals(200, call("DELETE", "/api/message?id=${m.id}", token = t).first)
        assertTrue(settings.messages.isEmpty())
    }
}
