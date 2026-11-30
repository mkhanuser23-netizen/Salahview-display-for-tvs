package com.salahview.core.hijri

import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min

data class HijriDate(val year: Int, val month: Int, val day: Int) {
    init {
        require(month in 1..12) { "month $month" }
        require(day in 1..30) { "day $day" }
    }

    val monthInfo: HijriMonth get() = HijriMonth.entries[month - 1]
    val isRamadan: Boolean get() = month == 9
}

enum class HijriMonth(val english: String, val arabic: String, val urdu: String) {
    MUHARRAM("Muharram", "محرم", "محرم"),
    SAFAR("Safar", "صفر", "صفر"),
    RABI_AL_AWWAL("Rabi' al-Awwal", "ربيع الأول", "ربیع الاول"),
    RABI_AL_THANI("Rabi' al-Thani", "ربيع الآخر", "ربیع الثانی"),
    JUMADA_AL_ULA("Jumada al-Ula", "جمادى الأولى", "جمادی الاول"),
    JUMADA_AL_AKHIRAH("Jumada al-Akhirah", "جمادى الآخرة", "جمادی الثانی"),
    RAJAB("Rajab", "رجب", "رجب"),
    SHABAN("Sha'ban", "شعبان", "شعبان"),
    RAMADAN("Ramadan", "رمضان", "رمضان"),
    SHAWWAL("Shawwal", "شوال", "شوال"),
    DHU_AL_QIDAH("Dhu al-Qi'dah", "ذو القعدة", "ذوالقعدہ"),
    DHU_AL_HIJJAH("Dhu al-Hijjah", "ذو الحجة", "ذوالحجہ"),
}

/**
 * Gregorian ↔ Hijri conversion.
 *
 * Uses the Umm al-Qura calendar (Saudi Arabia's official civil calendar) within
 * AH 1300–1600 and the arithmetical (tabular) Islamic calendar outside that range.
 *
 * IMPORTANT: Local Islamic dates are frequently set by moon sighting and can differ
 * from any calculated calendar by a day or more. Callers expose [adjustmentDays] to
 * administrators so the display matches their local authority.
 */
object HijriCalendar {

    const val MAX_ADJUSTMENT = 3

    fun fromGregorian(date: LocalDate, adjustmentDays: Int = 0): HijriDate {
        val adj = adjustmentDays.coerceIn(-MAX_ADJUSTMENT, MAX_ADJUSTMENT)
        return fromEpochDay(date.toEpochDay() + adj)
    }

    /** Gregorian date on which the given Hijri date falls (inverse of [fromGregorian]). */
    fun toGregorian(hijri: HijriDate, adjustmentDays: Int = 0): LocalDate {
        val adj = adjustmentDays.coerceIn(-MAX_ADJUSTMENT, MAX_ADJUSTMENT)
        return LocalDate.ofEpochDay(toEpochDay(hijri) - adj)
    }

    fun lengthOfMonth(year: Int, month: Int): Int {
        if (year in UmmAlQuraData.FIRST_YEAR..UmmAlQuraData.LAST_YEAR) {
            val mask = UmmAlQuraData.MONTH_MASKS[year - UmmAlQuraData.FIRST_YEAR]
            return if (mask and (1 shl (month - 1)) != 0) 30 else 29
        }
        return (Tabular.toJd(if (month == 12) year + 1 else year, if (month == 12) 1 else month + 1, 1) -
            Tabular.toJd(year, month, 1)).toInt()
    }

    internal fun fromEpochDay(epochDay: Long): HijriDate {
        var remaining = epochDay - UmmAlQuraData.FIRST_EPOCH_DAY
        if (remaining >= 0) {
            for (yi in UmmAlQuraData.MONTH_MASKS.indices) {
                val mask = UmmAlQuraData.MONTH_MASKS[yi]
                val yearLen = 348 + Integer.bitCount(mask)
                if (remaining < yearLen) {
                    for (m in 1..12) {
                        val len = if (mask and (1 shl (m - 1)) != 0) 30 else 29
                        if (remaining < len) return HijriDate(UmmAlQuraData.FIRST_YEAR + yi, m, remaining.toInt() + 1)
                        remaining -= len
                    }
                }
                remaining -= yearLen
            }
        }
        return Tabular.fromJd(epochDay + 2440587.5)
    }

    internal fun toEpochDay(h: HijriDate): Long {
        if (h.year in UmmAlQuraData.FIRST_YEAR..UmmAlQuraData.LAST_YEAR) {
            var days = UmmAlQuraData.FIRST_EPOCH_DAY
            for (y in UmmAlQuraData.FIRST_YEAR until h.year) {
                days += 348 + Integer.bitCount(UmmAlQuraData.MONTH_MASKS[y - UmmAlQuraData.FIRST_YEAR])
            }
            for (m in 1 until h.month) days += lengthOfMonth(h.year, m)
            return days + h.day - 1
        }
        return (Tabular.toJd(h.year, h.month, h.day) - 2440587.5).toLong()
    }

    /** Arithmetical Islamic calendar (civil epoch, 30-year cycle). */
    private object Tabular {
        private const val EPOCH = 1948439.5

        fun toJd(year: Int, month: Int, day: Int): Double =
            day + ceil(29.5 * (month - 1)) + (year - 1) * 354.0 + floor((3 + 11.0 * year) / 30.0) + EPOCH - 1

        fun fromJd(jdIn: Double): HijriDate {
            val jd = floor(jdIn) + 0.5
            val year = floor((30 * (jd - EPOCH) + 10646) / 10631).toInt()
            val month = min(12, (ceil((jd - (29 + toJd(year, 1, 1))) / 29.5) + 1).toInt()).coerceAtLeast(1)
            val day = (jd - toJd(year, month, 1) + 1).toInt()
            return HijriDate(year, month, day.coerceIn(1, 30))
        }
    }
}
