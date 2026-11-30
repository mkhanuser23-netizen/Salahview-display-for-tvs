package com.salahview.core.content

import com.salahview.core.settings.Announcement
import com.salahview.core.settings.ContentSettings
import com.salahview.core.time.TimeText
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate

/**
 * Kinds of content, always labelled distinctly on screen so Qur'an, supplication,
 * remembrance, hadith and general notices are never confused.
 */
@Serializable
enum class ContentType { QURAN, DUA, DHIKR, HADITH, REMINDER, ANNOUNCEMENT }

@Serializable
enum class ContentContext { GENERAL, SALAH, FRIDAY, RAMADAN, EID, NIGHT }

@Serializable
data class ContentItem(
    val id: String,
    val type: ContentType,
    val arabic: String = "",
    /** The same Qur'anic text in the South Asian (IndoPak) script, when available. */
    val arabicIndoPak: String = "",
    val english: String = "",
    /** Citation, e.g. "Ar-Ra'd 13:28". Required for QURAN, DUA (from Qur'an) and HADITH. */
    val reference: String = "",
    val referenceArabic: String = "",
    /** Key into [ContentPack.sources] for attribution. */
    val source: String = "",
    val contexts: Set<ContentContext> = setOf(ContentContext.GENERAL),
)

@Serializable
data class ContentPack(
    val version: Int = 1,
    val sources: Map<String, String> = emptyMap(),
    val items: List<ContentItem> = emptyList(),
) {
    companion object {
        private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

        /**
         * Parses and validates a pack. Items that could mislead are dropped: scripture or
         * hadith without a reference, or items with no text at all.
         */
        fun parse(text: String): ContentPack {
            val raw = try { json.decodeFromString(serializer(), text) } catch (_: Exception) { return ContentPack() }
            return raw.copy(items = raw.items.filter(::isAcceptable).distinctBy { it.id })
        }

        fun isAcceptable(item: ContentItem): Boolean {
            if (item.id.isBlank()) return false
            if (item.arabic.isBlank() && item.english.isBlank()) return false
            if (item.arabic.length > 1200 || item.english.length > 1200) return false
            return when (item.type) {
                ContentType.QURAN, ContentType.HADITH -> item.reference.isNotBlank()
                ContentType.DUA -> item.reference.isNotBlank() || item.source.isNotBlank()
                else -> true
            }
        }
    }
}

/**
 * Deterministic content rotation: the item shown is a pure function of time, so it never
 * needs timers of its own and survives restarts without "jumping back to the start".
 */
object ContentRotator {

    fun announcementItems(settings: ContentSettings, today: LocalDate): List<ContentItem> =
        settings.announcements.filter { isActive(it, today) }.map {
            ContentItem(id = "ann-${it.id}", type = ContentType.ANNOUNCEMENT, arabic = it.textArabic, english = it.text)
        }

    fun isActive(a: Announcement, today: LocalDate): Boolean {
        if (!a.enabled) return false
        val start = TimeText.parseDate(a.startDate)
        val end = TimeText.parseDate(a.endDate)
        if (start != null && today.isBefore(start)) return false
        if (end != null && today.isAfter(end)) return false
        return true
    }

    /**
     * Builds the playlist for the current context. Context-specific items (Friday,
     * Ramadan, Eid, around prayer) are interleaved with general items; announcements
     * are given every other slot so notices are seen regularly.
     */
    fun playlist(
        pack: ContentPack,
        settings: ContentSettings,
        contexts: Set<ContentContext>,
        today: LocalDate,
    ): List<ContentItem> {
        if (!settings.enabled) return emptyList()
        val allowed = pack.items.filter {
            when (it.type) {
                ContentType.QURAN -> settings.showQuran
                ContentType.DUA -> settings.showDua
                ContentType.DHIKR -> settings.showDhikr
                ContentType.HADITH -> settings.showQuran || settings.showReminders
                ContentType.REMINDER -> settings.showReminders
                ContentType.ANNOUNCEMENT -> settings.showAnnouncements
            }
        }
        val special = contexts - ContentContext.GENERAL
        val contextual = allowed.filter { it.contexts.any { c -> c in special } }
        val general = allowed.filter { ContentContext.GENERAL in it.contexts && it !in contextual }
        val base = interleave(contextual, general)
        val announcements = if (settings.showAnnouncements) announcementItems(settings, today) else emptyList()
        return withAnnouncements(announcements, base)
    }

    /** a0, b0, a1, b1, … then the rest of the longer list. */
    private fun <T> interleave(a: List<T>, b: List<T>): List<T> {
        val out = ArrayList<T>(a.size + b.size)
        for (i in 0 until maxOf(a.size, b.size)) {
            if (i < a.size) out += a[i]
            if (i < b.size) out += b[i]
        }
        return out
    }

    /** Announcements cycled before every base item (or alone when there is no base). */
    private fun <T> withAnnouncements(ann: List<T>, base: List<T>): List<T> {
        if (ann.isEmpty()) return base
        if (base.isEmpty()) return ann
        val out = ArrayList<T>(base.size * 2)
        base.forEachIndexed { i, item -> out += ann[i % ann.size]; out += item }
        return out
    }

    /** Index into [playlist] for the given epoch second; stable for [rotationSeconds]. */
    fun indexAt(epochSecond: Long, rotationSeconds: Int, size: Int): Int {
        if (size <= 0) return -1
        val slot = Math.floorDiv(epochSecond, rotationSeconds.coerceAtLeast(1).toLong())
        return Math.floorMod(slot, size.toLong()).toInt()
    }
}
