package com.salahview.core.settings

import com.salahview.core.audio.SpokenNames
import com.salahview.core.prayer.Prayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpokenNamesTest {
    @Test fun languageOrderEndsWithEnglish() {
        assertEquals(listOf(AppLanguage.URDU, AppLanguage.ENGLISH), SpokenNames.languages(SpokenVoice.AUTO, AppLanguage.URDU))
        assertEquals(listOf(AppLanguage.ENGLISH), SpokenNames.languages(SpokenVoice.AUTO, AppLanguage.ENGLISH))
        assertEquals(listOf(AppLanguage.ARABIC, AppLanguage.ENGLISH), SpokenNames.languages(SpokenVoice.ARABIC, AppLanguage.URDU))
    }

    @Test fun phrases() {
        assertEquals("It is time for the Asr prayer.", SpokenNames.phrase(Prayer.ASR, AppLanguage.ENGLISH))
        assertEquals("It is time for the Jumuah prayer.", SpokenNames.phrase(Prayer.DHUHR, AppLanguage.ENGLISH, jumuah = true))
        assertEquals("مغرب کی نماز کا وقت ہو گیا ہے", SpokenNames.phrase(Prayer.MAGHRIB, AppLanguage.URDU))
        assertTrue(SpokenNames.phrase(Prayer.FAJR, AppLanguage.ARABIC).endsWith("الفجر"))
    }

    @Test fun oldSettingsDecodeWithDefaults() {
        val s = SettingsCodec.decodeOrNull("""{"audio":{"enabled":true,"spokenVoice":"KLINGON"}}""")!!
        assertEquals(false, s.audio.spokenNames)
        assertEquals(SpokenVoice.AUTO, s.audio.spokenVoice)
    }
}
