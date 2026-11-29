package com.salahview.core.format

import com.salahview.core.settings.Numerals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalTime

class FormatsTest {
    @Test
    fun countdown() {
        assertEquals("01:42:18", Formats.countdown(Duration.ofSeconds(3600 + 42 * 60 + 18), Numerals.WESTERN))
        assertEquals("00:00:00", Formats.countdown(Duration.ofSeconds(-5), Numerals.WESTERN))
        assertEquals("٠١:٤٢:١٨", Formats.countdown(Duration.ofSeconds(3600 + 42 * 60 + 18), Numerals.ARABIC_INDIC))
    }

    @Test
    fun clock() {
        assertEquals("19:21", Formats.clock(LocalTime.of(19, 21), true, Numerals.WESTERN))
        assertEquals("7:21", Formats.clock(LocalTime.of(19, 21), false, Numerals.WESTERN))
        assertEquals("12:05", Formats.clock(LocalTime.of(0, 5), false, Numerals.WESTERN))
        assertEquals("12:05", Formats.clock(LocalTime.of(12, 5), false, Numerals.WESTERN))
    }
}
