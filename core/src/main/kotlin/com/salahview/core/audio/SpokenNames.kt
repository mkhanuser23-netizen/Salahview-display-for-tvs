package com.salahview.core.audio

import com.salahview.core.prayer.Prayer
import com.salahview.core.settings.AppLanguage
import com.salahview.core.settings.SpokenVoice

/**
 * The short sentence spoken at the adhan time ("It is time for the Asr prayer").
 * Plain announcements only — no religious text is spoken.
 */
object SpokenNames {
    /** Languages to try, best first. Ends with English; if no voice exists the TV stays silent. */
    fun languages(voice: SpokenVoice, app: AppLanguage): List<AppLanguage> {
        val first = when (voice) {
            SpokenVoice.AUTO -> app
            SpokenVoice.URDU -> AppLanguage.URDU
            SpokenVoice.ARABIC -> AppLanguage.ARABIC
            SpokenVoice.ENGLISH -> AppLanguage.ENGLISH
        }
        return listOf(first, AppLanguage.ENGLISH).distinct()
    }

    fun phrase(prayer: Prayer, lang: AppLanguage, jumuah: Boolean = false): String {
        val friday = jumuah && prayer == Prayer.DHUHR
        return when (lang) {
            AppLanguage.ENGLISH -> if (friday) "It is time for the Jumuah prayer." else "It is time for the ${name(prayer, lang)} prayer."
            AppLanguage.ARABIC -> "حان الآن وقت صلاة " + (if (friday) "الجمعة" else name(prayer, lang))
            AppLanguage.URDU -> (if (friday) "جمعہ" else name(prayer, lang)) + " کی نماز کا وقت ہو گیا ہے"
        }
    }

    fun name(prayer: Prayer, lang: AppLanguage): String = when (lang) {
        AppLanguage.ENGLISH -> when (prayer) {
            Prayer.FAJR -> "Fajr"; Prayer.SUNRISE -> "Sunrise"; Prayer.DHUHR -> "Dhuhr"
            Prayer.ASR -> "Asr"; Prayer.MAGHRIB -> "Maghrib"; Prayer.ISHA -> "Isha"
        }
        AppLanguage.ARABIC -> when (prayer) {
            Prayer.FAJR -> "الفجر"; Prayer.SUNRISE -> "الشروق"; Prayer.DHUHR -> "الظهر"
            Prayer.ASR -> "العصر"; Prayer.MAGHRIB -> "المغرب"; Prayer.ISHA -> "العشاء"
        }
        AppLanguage.URDU -> when (prayer) {
            Prayer.FAJR -> "فجر"; Prayer.SUNRISE -> "طلوع آفتاب"; Prayer.DHUHR -> "ظہر"
            Prayer.ASR -> "عصر"; Prayer.MAGHRIB -> "مغرب"; Prayer.ISHA -> "عشاء"
        }
    }
}
