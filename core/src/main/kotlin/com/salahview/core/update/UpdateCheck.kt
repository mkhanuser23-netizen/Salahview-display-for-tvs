package com.salahview.core.update

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import java.net.URI

/** A published release that offers an installable APK. */
data class ReleaseInfo(
    val version: String,
    val tag: String,
    val apkUrl: String,
    val sizeBytes: Long,
    val notes: String,
)

/**
 * Reads the GitHub "latest release" API response and decides whether it is newer than the
 * installed version. Only HTTPS download links on github.com are accepted, and malformed or
 * unexpected responses are ignored.
 */
object UpdateCheck {
    const val ASSET_NAME = "SalahView.apk"
    private const val MAX_APK_BYTES = 100L * 1024 * 1024
    private val json = Json { ignoreUnknownKeys = true }

    fun latestReleaseUrl(repo: String) = "https://api.github.com/repos/$repo/releases/latest"

    fun parseLatest(body: String): ReleaseInfo? {
        if (body.length > 1_000_000) return null
        val root = try { json.parseToJsonElement(body) as? JsonObject } catch (_: Exception) { null } ?: return null
        if ((root["draft"] as? JsonPrimitive)?.booleanOrNull == true) return null
        if ((root["prerelease"] as? JsonPrimitive)?.booleanOrNull == true) return null
        val tag = (root["tag_name"] as? JsonPrimitive)?.contentOrNull ?: return null
        val version = normalize(tag) ?: return null
        val assets = root["assets"] as? JsonArray ?: return null
        val apk = assets.mapNotNull { it as? JsonObject }.firstOrNull {
            (it["name"] as? JsonPrimitive)?.contentOrNull == ASSET_NAME
        } ?: return null
        val url = (apk["browser_download_url"] as? JsonPrimitive)?.contentOrNull ?: return null
        if (!isTrustedDownload(url)) return null
        val size = (apk["size"] as? JsonPrimitive)?.longOrNull ?: return null
        if (size <= 0 || size > MAX_APK_BYTES) return null
        val notes = ((root["body"] as? JsonPrimitive)?.contentOrNull ?: "").take(2000)
        return ReleaseInfo(version, tag, url, size, notes)
    }

    fun isTrustedDownload(url: String): Boolean = try {
        val u = URI(url)
        u.scheme == "https" && u.host == "github.com" && u.path.contains("/releases/download/")
    } catch (_: Exception) {
        false
    }

    /** "v1.2.3", "V1.2", "1.2.3-debug" → "1.2.3" / "1.2". Null if not a version. */
    fun normalize(raw: String): String? {
        val core = raw.trim().removePrefix("v").removePrefix("V").substringBefore('-').substringBefore('+')
        return core.takeIf { Regex("""^\d+(\.\d+){0,3}$""").matches(it) }
    }

    /** True when [candidate] is a strictly higher version than [installed]. */
    fun isNewer(candidate: String, installed: String): Boolean {
        val a = normalize(candidate)?.split('.')?.map { it.toInt() } ?: return false
        val b = normalize(installed)?.split('.')?.map { it.toInt() } ?: return false
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }
}
