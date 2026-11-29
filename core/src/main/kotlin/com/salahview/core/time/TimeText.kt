package com.salahview.core.time

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeParseException

/** Parsing helpers for the textual time/date fields stored in settings. */
object TimeText {
    private val HM = Regex("""^([01]?\d|2[0-3]):([0-5]\d)$""")

    fun parseHm(text: String?): LocalTime? {
        val m = HM.matchEntire(text?.trim() ?: return null) ?: return null
        return LocalTime.of(m.groupValues[1].toInt(), m.groupValues[2].toInt())
    }

    fun formatHm(time: LocalTime): String = "%02d:%02d".format(time.hour, time.minute)

    fun normalizeHm(text: String?): String? = parseHm(text)?.let(::formatHm)

    fun parseDate(text: String?): LocalDate? {
        val t = text?.trim().orEmpty()
        if (t.isEmpty()) return null
        return try { LocalDate.parse(t) } catch (_: DateTimeParseException) { null }
    }

    fun zoneOrNull(id: String?): ZoneId? = try {
        if (id.isNullOrBlank()) null else ZoneId.of(id.trim())
    } catch (_: Exception) {
        null
    }
}
