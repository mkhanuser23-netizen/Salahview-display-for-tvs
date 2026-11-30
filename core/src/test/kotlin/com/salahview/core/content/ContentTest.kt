package com.salahview.core.content

import com.salahview.core.settings.Announcement
import com.salahview.core.settings.ContentSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class ContentTest {
    private val pack = ContentPack.parse(File("../app/src/main/assets/content/content_pack.json").readText())
    private val today = LocalDate.of(2026, 11, 29)

    @Test
    fun bundledPackIsValidAndAttributed() {
        assertTrue(pack.items.size >= 40)
        assertTrue(pack.sources.containsKey("quran"))
        pack.items.filter { it.type == ContentType.QURAN || it.type == ContentType.DUA }.forEach {
            assertTrue("${it.id} must cite a reference", it.reference.isNotBlank() && it.arabic.isNotBlank() && it.english.isNotBlank())
            assertEquals("quran", it.source)
        }
        assertTrue("no hadith are bundled", pack.items.none { it.type == ContentType.HADITH })
        // Every Qur'an / du'a item also has IndoPak-script text ending with its own ayah marker.
        val arabicDigits = "٠١٢٣٤٥٦٧٨٩"
        pack.items.filter { it.type == ContentType.QURAN || it.type == ContentType.DUA }.forEach {
            assertTrue("${it.id} lacks IndoPak text", it.arabicIndoPak.isNotBlank())
            val lastAyah = it.reference.substringAfterLast(':').substringAfterLast('-')
            val marker = "\u06DD" + lastAyah.map { d -> arabicDigits[d - '0'] }.joinToString("")
            assertTrue("${it.id} IndoPak text should contain $marker", it.arabicIndoPak.contains(marker))
        }
    }

    @Test
    fun rejectsUnreferencedScriptureOrHadith() {
        val text = """{"items":[{"id":"x","type":"HADITH","english":"text"},{"id":"y","type":"QURAN","arabic":"a"},
            {"id":"z","type":"REMINDER","english":"ok"},{"id":"h","type":"HADITH","english":"t","reference":"Sahih Muslim 1"}]}"""
        assertEquals(listOf("z", "h"), ContentPack.parse(text).items.map { it.id })
        assertTrue(ContentPack.parse("garbage").items.isEmpty())
    }

    @Test
    fun contextAndTypeFiltering() {
        val friday = ContentRotator.playlist(pack, ContentSettings(), setOf(ContentContext.GENERAL, ContentContext.FRIDAY), today)
        assertEquals(ContentContext.FRIDAY in friday.first().contexts, true)
        val noQuran = ContentRotator.playlist(pack, ContentSettings(showQuran = false), setOf(ContentContext.GENERAL), today)
        assertTrue(noQuran.none { it.type == ContentType.QURAN })
        assertTrue(ContentRotator.playlist(pack, ContentSettings(enabled = false), setOf(ContentContext.GENERAL), today).isEmpty())
        val ramadan = ContentRotator.playlist(pack, ContentSettings(), setOf(ContentContext.GENERAL, ContentContext.RAMADAN), today)
        assertTrue(ramadan.take(6).count { ContentContext.RAMADAN in it.contexts } >= 3)
    }

    @Test
    fun announcementsInterleavedWithinDateWindow() {
        val s = ContentSettings(announcements = listOf(
            Announcement("a1", "Quran class after Maghrib"),
            Announcement("a2", "Old notice", endDate = "2026-01-01"),
            Announcement("a3", "Disabled", enabled = false),
        ))
        val list = ContentRotator.playlist(pack, s, setOf(ContentContext.GENERAL), today)
        val anns = list.filter { it.type == ContentType.ANNOUNCEMENT }
        assertTrue(anns.isNotEmpty() && anns.all { it.english == "Quran class after Maghrib" })
        assertEquals(ContentType.ANNOUNCEMENT, list[0].type)
        assertFalse(list[1].type == ContentType.ANNOUNCEMENT)
    }

    @Test
    fun rotationIsDeterministic() {
        assertEquals(0, ContentRotator.indexAt(0, 45, 10))
        assertEquals(0, ContentRotator.indexAt(44, 45, 10))
        assertEquals(1, ContentRotator.indexAt(45, 45, 10))
        assertEquals(0, ContentRotator.indexAt(450, 45, 10))
        assertEquals(-1, ContentRotator.indexAt(10, 45, 0))
    }
}
