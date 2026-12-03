package com.salahview.core.settings

import java.net.URI

/**
 * Helpers for owner-added khutbah links. The TV only plays what the owner adds; links must be https.
 * Supported: direct audio / live streams (incl. HLS .m3u8), .m3u / .pls playlists, podcast RSS feeds
 * (the newest episode). Web pages and video sites are not audio and are rejected with a clear message.
 */
object KhutbahLinks {
    enum class Kind { AUDIO, PLAYLIST, FEED, PAGE, UNKNOWN }

    fun isAllowedUrl(url: String): Boolean {
        if (url.length > 500 || url.any { it.isWhitespace() }) return false
        return try {
            val u = URI(url)
            u.scheme.equals("https", ignoreCase = true) && !u.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    private val audioExt = setOf("mp3", "m4a", "aac", "ogg", "opus", "wav", "m3u8", "mp4a", "flac")

    fun kindOf(url: String, contentType: String?): Kind {
        val ct = contentType?.substringBefore(';')?.trim()?.lowercase().orEmpty()
        val ext = runCatching { URI(url).path }.getOrNull().orEmpty().substringAfterLast('.', "").lowercase()
        return when {
            ct == "audio/x-mpegurl" && ext != "m3u8" || ct == "audio/mpegurl" && ext == "m3u" || ct == "audio/x-scpls" || ext == "m3u" || ext == "pls" -> Kind.PLAYLIST
            ct.startsWith("audio/") || ct == "application/vnd.apple.mpegurl" || ct == "application/x-mpegurl" || ct == "application/ogg" -> Kind.AUDIO
            ct.contains("rss") || ct.contains("atom") || ct == "application/xml" || ct == "text/xml" -> Kind.FEED
            ct == "text/html" || ct.startsWith("video/") -> Kind.PAGE
            ext in audioExt -> Kind.AUDIO
            else -> Kind.UNKNOWN
        }
    }

    /** First https entry of an .m3u or .pls playlist. */
    fun firstFromPlaylist(text: String): String? =
        text.lineSequence()
            .map { it.trim() }
            .map { if (it.startsWith("File", ignoreCase = true) && it.contains('=')) it.substringAfter('=').trim() else it }
            .firstOrNull { !it.startsWith("#") && isAllowedUrl(it) }

    /** Audio enclosure of the newest item in a podcast RSS/Atom feed (feeds list newest first). */
    fun latestFromFeed(xml: String): String? {
        val enclosure = Regex("""<enclosure\b[^>]*>""", RegexOption.IGNORE_CASE)
        for (m in enclosure.findAll(xml)) {
            val tag = m.value
            val type = Regex("""type\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(tag)?.groupValues?.get(1).orEmpty()
            val url = Regex("""url\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(tag)?.groupValues?.get(1)
                ?.replace("&amp;", "&") ?: continue
            if ((type.isEmpty() || type.startsWith("audio")) && isAllowedUrl(url)) return url
        }
        // Atom-style <link rel="enclosure" href="...">
        Regex("""<link\b[^>]*rel\s*=\s*["']enclosure["'][^>]*>""", RegexOption.IGNORE_CASE).findAll(xml).forEach { m ->
            val url = Regex("""href\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(m.value)?.groupValues?.get(1)?.replace("&amp;", "&")
            if (url != null && isAllowedUrl(url)) return url
        }
        return null
    }

    /** Next free id for an uploaded recording (k1..k8). */
    fun nextUploadId(existing: List<KhutbahSource>): String? =
        (1..KhutbahSettings.MAX_SOURCES).map { "k$it" }.firstOrNull { id -> existing.none { it.id == id } }

    /** Next free id for a link (l1..l8). */
    fun nextLinkId(existing: List<KhutbahSource>): String? =
        (1..KhutbahSettings.MAX_SOURCES).map { "l$it" }.firstOrNull { id -> existing.none { it.id == id } }

    /** True for ids of uploaded recordings (k1..k8), whose audio lives in files/khutbah/<id>. */
    fun isUploadId(id: String): Boolean = Regex("k[1-8]").matches(id)
}
