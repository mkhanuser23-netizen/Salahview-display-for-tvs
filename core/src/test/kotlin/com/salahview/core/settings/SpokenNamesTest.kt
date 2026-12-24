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

class FamilyMessageTest {
    @Test fun activeFiltersExpiredNewestFirst() {
        val a = FamilyMessage("ma", "old", createdAtMs = 1, expiresAtMs = 100)
        val b = FamilyMessage("mb", "new", createdAtMs = 5, expiresAtMs = 100)
        val c = FamilyMessage("mc", "gone", createdAtMs = 9, expiresAtMs = 10)
        assertEquals(listOf(b, a), FamilyMessage.active(listOf(a, b, c), 50))
    }

    @Test fun sanitizeCapsAndDropsBadIds() {
        val list = (1..7).map { FamilyMessage("m$it", "hi $it", createdAtMs = it.toLong(), expiresAtMs = 99) } +
            FamilyMessage("../x", "bad", expiresAtMs = 99) + FamilyMessage("m9", "   ", expiresAtMs = 99)
        val out = SettingsValidator.sanitize(SalahSettings(messages = list)).messages
        assertEquals(listOf("m7", "m6", "m5", "m4", "m3"), out.map { it.id })
    }
}
