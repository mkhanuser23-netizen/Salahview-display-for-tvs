package com.salahview.core.format

import com.salahview.core.settings.Numerals
import java.time.Duration
import java.time.LocalTime

/** Locale-independent, allocation-light formatting used by the TV UI and web panel. */
object Formats {
    private const val ARABIC_INDIC_ZERO = '٠'

    fun digits(text: String, numerals: Numerals): String {
        if (numerals == Numerals.WESTERN) return text
        val sb = StringBuilder(text.length)
        for (c in text) sb.append(if (c in '0'..'9') ARABIC_INDIC_ZERO + (c - '0') else c)
        return sb.toString()
    }

    private fun two(n: Int) = if (n < 10) "0$n" else n.toString()

    /** "05:07" (24h) or "5:07" (12h). AM/PM marker returned separately by [amPm]. */
    fun clock(t: LocalTime, use24h: Boolean, numerals: Numerals): String {
        val h = if (use24h) two(t.hour) else ((t.hour + 11) % 12 + 1).toString()
        return digits("$h:${two(t.minute)}", numerals)
    }

    fun seconds(t: LocalTime, numerals: Numerals) = digits(two(t.second), numerals)

    fun isPm(t: LocalTime) = t.hour >= 12

    /** Always HH:MM:SS (hours may exceed 24 for long countdowns). */
    fun countdown(d: Duration, numerals: Numerals): String {
        val total = d.seconds.coerceAtLeast(0)
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return digits("${two(h.toInt())}:${two(m.toInt())}:${two(s.toInt())}", numerals)
    }

    /** "6h 12m" style compact duration (unit labels supplied by caller for localisation). */
    fun hoursMinutes(d: Duration, hLabel: String, mLabel: String, numerals: Numerals): String {
        val total = d.toMinutes().coerceAtLeast(0)
        val h = total / 60
        val m = total % 60
        val text = if (h > 0) "$h$hLabel $m$mLabel" else "$m$mLabel"
        return digits(text, numerals)
    }

    fun number(n: Number, numerals: Numerals) = digits(n.toString(), numerals)
}
