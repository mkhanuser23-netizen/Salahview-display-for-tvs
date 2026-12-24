package com.salahview.core.admin

import com.salahview.core.security.Pin
import com.salahview.core.settings.FamilyMessage
import com.salahview.core.settings.SalahSettings
import com.salahview.core.settings.SettingsCodec
import com.salahview.core.settings.SettingsValidator
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.security.MessageDigest

/** Uploaded audio: the regular adhan, and an optional separate Fajr adhan. */
enum class AudioSlot(val fileName: String) { ADHAN("adhan"), FAJR("adhan_fajr") }

/** What the admin API needs from the running app. Implemented in the Android layer. */
interface AdminBackend {
    fun currentSettings(): SalahSettings
    /** Persists and applies already-validated settings. */
    fun applySettings(settings: SalahSettings)
    fun statusJson(): String
    fun saveAudio(bytes: ByteArray, mimeType: String, slot: AudioSlot): Boolean
    fun deleteAudio(slot: AudioSlot)
    /** Stores an uploaded khutbah recording and adds it as a source; returns its id, or null when full/failed. */
    fun saveKhutbah(bytes: ByteArray, name: String): String? = null
    fun deleteKhutbah(id: String) {}
    /** Stores an uploaded background photo; false when full (8 photos) or on error. */
    fun saveBackground(bytes: ByteArray): Boolean
    fun deleteBackground(id: String)
    fun listBackgrounds(): List<String>
    fun adminPageHtml(): String
    fun nowMillis(): Long = System.currentTimeMillis()
}

/**
 * Routes for the LAN admin panel.
 *
 * Security model: the panel is off by default; when on, the TV shows a random 6-digit
 * pairing code. A phone exchanges it for a bearer token (kept in memory only, 12 h).
 * Five wrong codes lock pairing for 5 minutes. Bearer tokens (not cookies) make CSRF
 * impossible, and the Host header must be an IP literal / .local name to defeat DNS
 * rebinding. The kiosk PIN and the remote-admin settings themselves cannot be changed
 * remotely, so the panel can never lock the owner out of the TV.
 */
class AdminApi(private val backend: AdminBackend, private val pairingCode: () -> String) {

    private val tokens = HashMap<String, Long>()
    private var failedAttempts = 0
    private var lockedUntil = 0L

    private val json = Json { ignoreUnknownKeys = true }

    @Synchronized
    fun handle(req: HttpRequest): HttpResponse {
        if (!isAllowedHost(req.header("host"))) return HttpResponse.text(403, "Forbidden host")
        return when {
            req.method == "GET" && (req.path == "/" || req.path == "/index.html") -> HttpResponse.html(backend.adminPageHtml())
            req.path == "/api/pair" && req.method == "POST" -> pair(req)
            req.path.startsWith("/api/") -> {
                if (!authorized(req)) return HttpResponse.json(401, """{"error":"unauthorized"}""")
                route(req)
            }
            else -> HttpResponse.text(404, "Not found")
        }
    }

    private fun route(req: HttpRequest): HttpResponse = when ("${req.method} ${req.path}") {
        "GET /api/settings" -> HttpResponse.json(200, redact(backend.currentSettings()))
        "PUT /api/settings" -> putSettings(req)
        "GET /api/status" -> HttpResponse.json(200, backend.statusJson())
        "POST /api/audio" -> uploadAudio(req)
        "POST /api/khutbah" -> uploadKhutbah(req)
        "DELETE /api/khutbah" -> {
            val id = req.query.split('&').firstOrNull { it.startsWith("id=") }?.substringAfter('=').orEmpty()
            if (!id.matches(Regex("^k[1-8]$"))) HttpResponse.json(400, """{"error":"bad id"}""")
            else { backend.deleteKhutbah(id); HttpResponse.json(200, """{"ok":true}""") }
        }
        "DELETE /api/audio" -> { backend.deleteAudio(slotOf(req)); HttpResponse.json(200, """{"ok":true}""") }
        "GET /api/backgrounds" -> HttpResponse.json(200, buildJsonObject {
            put("photos", buildJsonArray { backend.listBackgrounds().forEach { add(JsonPrimitive(it)) } })
        }.toString())
        "POST /api/background" -> uploadBackground(req)
        "DELETE /api/background" -> {
            val id = req.query.split('&').firstOrNull { it.startsWith("id=") }?.removePrefix("id=").orEmpty()
            if (!id.matches(Regex("^bg[0-9]{1,2}$"))) HttpResponse.json(400, """{"error":"bad id"}""")
            else { backend.deleteBackground(id); HttpResponse.json(200, """{"ok":true}""") }
        }
        "POST /api/message" -> postMessage(req)
        "DELETE /api/message" -> {
            val id = req.query.split('&').firstOrNull { it.startsWith("id=") }?.substringAfter('=').orEmpty()
            val cur = backend.currentSettings()
            if (cur.messages.none { it.id == id }) HttpResponse.json(404, """{"error":"no such message"}""")
            else { backend.applySettings(cur.copy(messages = cur.messages.filterNot { it.id == id })); HttpResponse.json(200, """{"ok":true}""") }
        }
        "POST /api/logout" -> { tokens.remove(bearer(req)); HttpResponse.json(200, """{"ok":true}""") }
        else -> HttpResponse.json(404, """{"error":"not found"}""")
    }

    private fun pair(req: HttpRequest): HttpResponse {
        val now = backend.nowMillis()
        if (now < lockedUntil) return HttpResponse.json(429, """{"error":"locked","retryAfterSeconds":${(lockedUntil - now) / 1000}}""")
        val code = try {
            (json.parseToJsonElement(req.bodyText()) as? JsonObject)?.get("code")?.jsonPrimitive?.contentOrNull
        } catch (_: Exception) { null }
        val expected = pairingCode()
        val ok = code != null && expected.length == 6 &&
            MessageDigest.isEqual(code.toByteArray(), expected.toByteArray())
        if (!ok) {
            failedAttempts++
            if (failedAttempts >= 5) { lockedUntil = now + 5 * 60_000; failedAttempts = 0 }
            return HttpResponse.json(401, """{"error":"invalid code"}""")
        }
        failedAttempts = 0
        tokens.entries.removeAll { it.value < now }
        if (tokens.size > 16) tokens.clear()
        val token = Pin.newToken()
        tokens[token] = now + TOKEN_TTL_MS
        return HttpResponse.json(200, buildJsonObject { put("token", token) }.toString())
    }

    private fun bearer(req: HttpRequest): String? =
        req.header("authorization")?.takeIf { it.startsWith("Bearer ") }?.removePrefix("Bearer ")?.trim()

    private fun authorized(req: HttpRequest): Boolean {
        val t = bearer(req) ?: return false
        val exp = tokens[t] ?: return false
        if (exp < backend.nowMillis()) { tokens.remove(t); return false }
        return true
    }

    private fun redact(s: SalahSettings): String {
        val safe = s.copy(
            kiosk = s.kiosk.copy(pinHash = "", pinSalt = ""),
            remoteAdmin = s.remoteAdmin.copy(pairingCode = ""),
            weather = s.weather.copy(apiKey = if (s.weather.apiKey.isBlank()) "" else API_KEY_PLACEHOLDER),
        )
        return SettingsCodec.encode(safe)
    }

    /** {"text": "...", "from": "Ali", "hours": 3} — shows on the TV for that many hours (max one week). */
    private fun postMessage(req: HttpRequest): HttpResponse {
        val o = try { json.parseToJsonElement(req.bodyText()) as? JsonObject } catch (_: Exception) { null }
            ?: return HttpResponse.json(400, """{"error":"invalid JSON"}""")
        val text = o["text"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (text.isEmpty()) return HttpResponse.json(422, """{"error":"message is empty"}""")
        if (text.length > FamilyMessage.MAX_TEXT) return HttpResponse.json(422, """{"error":"message is longer than ${FamilyMessage.MAX_TEXT} characters"}""")
        val from = o["from"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().take(FamilyMessage.MAX_FROM)
        val hours = o["hours"]?.jsonPrimitive?.contentOrNull?.toIntOrNull()?.coerceIn(1, FamilyMessage.MAX_HOURS) ?: 24
        val now = backend.nowMillis()
        val cur = backend.currentSettings()
        val id = "m" + java.lang.Long.toString(now, 36)
        val msg = FamilyMessage(id, text, from, now, now + hours * 3_600_000L)
        // Drop expired ones; keep the newest MAX.
        val list = (listOf(msg) + cur.messages.filter { it.isActive(now) && it.id != id }).take(FamilyMessage.MAX)
        backend.applySettings(SettingsValidator.sanitize(cur.copy(messages = list)))
        return HttpResponse.json(200, buildJsonObject { put("ok", true); put("id", id); put("expiresAtMs", msg.expiresAtMs) }.toString())
    }

    private fun putSettings(req: HttpRequest): HttpResponse {
        val incoming = try {
            SettingsCodec.json.decodeFromString(SalahSettings.serializer(), req.bodyText())
        } catch (e: Exception) {
            return HttpResponse.json(400, """{"error":"invalid JSON"}""")
        }
        val current = backend.currentSettings()
        // Fields that must never be changed remotely.
        val merged = com.salahview.core.settings.LayoutPresets.reconcile(current, incoming).copy(
            setupCompleted = current.setupCompleted,
            kiosk = current.kiosk,
            remoteAdmin = current.remoteAdmin,
            // Family messages are managed only through /api/message, so a stale page can't undo a send/delete.
            messages = current.messages,
            weather = incoming.weather.copy(
                apiKey = if (incoming.weather.apiKey == API_KEY_PLACEHOLDER) current.weather.apiKey else incoming.weather.apiKey,
            ),
        )
        val errors = SettingsValidator.validate(merged)
        if (errors.isNotEmpty()) {
            val body = buildJsonObject {
                put("error", "validation")
                put("fields", buildJsonArray {
                    errors.forEach { add(buildJsonObject { put("field", it.field); put("message", it.message) }) }
                })
            }
            return HttpResponse.json(422, body.toString())
        }
        backend.applySettings(SettingsValidator.sanitize(merged))
        return HttpResponse.json(200, """{"ok":true}""")
    }

    private fun uploadKhutbah(req: HttpRequest): HttpResponse {
        val type = req.header("content-type")?.substringBefore(';')?.trim()?.lowercase() ?: ""
        if (type !in AUDIO_TYPES) return HttpResponse.json(415, """{"error":"use mp3, m4a, ogg or wav"}""")
        if (req.body.isEmpty()) return HttpResponse.json(400, """{"error":"empty file"}""")
        if (!looksLikeAudio(req.body)) return HttpResponse.json(415, """{"error":"file is not a recognised audio format"}""")
        val raw = req.query.split('&').firstOrNull { it.startsWith("name=") }?.substringAfter('=').orEmpty()
        val name = runCatching { java.net.URLDecoder.decode(raw, "UTF-8") }.getOrDefault("").trim().take(60).ifBlank { "Khutbah" }
        val id = backend.saveKhutbah(req.body, name) ?: return HttpResponse.json(409, """{"error":"no room (8 sources max)"}""")
        return HttpResponse.json(200, """{"ok":true,"id":"$id"}""")
    }

    private fun uploadAudio(req: HttpRequest): HttpResponse {
        if (req.body.size > SMALL_UPLOAD_BYTES) return HttpResponse.json(413, """{"error":"max 8 MB"}""")
        val type = req.header("content-type")?.substringBefore(';')?.trim()?.lowercase() ?: ""
        if (type !in AUDIO_TYPES) return HttpResponse.json(415, """{"error":"use mp3, m4a, ogg or wav"}""")
        if (req.body.isEmpty()) return HttpResponse.json(400, """{"error":"empty file"}""")
        if (!looksLikeAudio(req.body)) return HttpResponse.json(415, """{"error":"file is not a recognised audio format"}""")
        return if (backend.saveAudio(req.body, type, slotOf(req))) HttpResponse.json(200, """{"ok":true}""")
        else HttpResponse.json(500, """{"error":"could not save"}""")
    }

    private fun uploadBackground(req: HttpRequest): HttpResponse {
        if (req.body.size > SMALL_UPLOAD_BYTES) return HttpResponse.json(413, """{"error":"max 8 MB"}""")
        if (req.body.isEmpty()) return HttpResponse.json(400, """{"error":"empty file"}""")
        if (!looksLikeImage(req.body)) return HttpResponse.json(415, """{"error":"use a JPEG, PNG or WebP photo"}""")
        return if (backend.saveBackground(req.body)) HttpResponse.json(200, """{"ok":true}""")
        else HttpResponse.json(409, """{"error":"up to 8 photos; delete one first"}""")
    }

    private fun slotOf(req: HttpRequest): AudioSlot =
        if (req.query.split('&').any { it.equals("slot=fajr", ignoreCase = true) }) AudioSlot.FAJR else AudioSlot.ADHAN

    companion object {
        const val TOKEN_TTL_MS = 12 * 60 * 60 * 1000L
        /** Adhan audio and photos; khutbah recordings may use the server's full 40 MB. */
        const val SMALL_UPLOAD_BYTES = 8 * 1024 * 1024
        const val API_KEY_PLACEHOLDER = "__unchanged__"
        val AUDIO_TYPES = setOf("audio/mpeg", "audio/mp3", "audio/mp4", "audio/x-m4a", "audio/aac", "audio/ogg", "audio/wav", "audio/x-wav", "audio/wave")

        /** Magic-number check so arbitrary files are not stored as "audio". */
        fun looksLikeAudio(b: ByteArray): Boolean {
            if (b.size < 12) return false
            fun at(i: Int, s: String) = s.toByteArray(Charsets.ISO_8859_1).withIndex().all { (k, v) -> b[i + k] == v }
            return at(0, "ID3") ||
                (b[0] == 0xFF.toByte() && (b[1].toInt() and 0xE0) == 0xE0) || // MPEG / ADTS frame sync
                at(0, "OggS") ||
                (at(0, "RIFF") && at(8, "WAVE")) ||
                at(4, "ftyp")
        }

        /** JPEG, PNG or WebP by magic number. */
        fun looksLikeImage(b: ByteArray): Boolean {
            if (b.size < 12) return false
            fun at(i: Int, s: String) = s.toByteArray(Charsets.ISO_8859_1).withIndex().all { (k, v) -> b[i + k] == v }
            return (b[0] == 0xFF.toByte() && b[1] == 0xD8.toByte() && b[2] == 0xFF.toByte()) ||
                (b[0] == 0x89.toByte() && at(1, "PNG")) ||
                (at(0, "RIFF") && at(8, "WEBP"))
        }

        /** Accept IP literals, localhost and mDNS names; reject anything else (DNS rebinding). */
        fun isAllowedHost(host: String?): Boolean {
            if (host.isNullOrBlank()) return false
            val h = host.substringBeforeLast(':').removePrefix("[").removeSuffix("]").lowercase()
            if (h == "localhost" || h.endsWith(".local")) return true
            if (Regex("""^\d{1,3}(\.\d{1,3}){3}$""").matches(h)) return true
            if (host.startsWith("[") && h.contains(':')) return true
            return false
        }

        @Suppress("unused")
        private fun JsonPrimitive.asString() = contentOrNull
    }
}
