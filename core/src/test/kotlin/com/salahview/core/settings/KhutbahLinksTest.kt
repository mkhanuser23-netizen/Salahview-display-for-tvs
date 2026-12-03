package com.salahview.core.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KhutbahLinksTest {
    @Test
    fun onlyHttps() {
        assertTrue(KhutbahLinks.isAllowedUrl("https://example.org/k.mp3"))
        assertFalse(KhutbahLinks.isAllowedUrl("http://example.org/k.mp3"))
        assertFalse(KhutbahLinks.isAllowedUrl("file:///sdcard/k.mp3"))
        assertFalse(KhutbahLinks.isAllowedUrl("https://exa mple.org/k.mp3"))
    }

    @Test
    fun kinds() {
        assertEquals(KhutbahLinks.Kind.AUDIO, KhutbahLinks.kindOf("https://a.org/x.mp3", null))
        assertEquals(KhutbahLinks.Kind.AUDIO, KhutbahLinks.kindOf("https://a.org/live", "audio/mpeg"))
        assertEquals(KhutbahLinks.Kind.AUDIO, KhutbahLinks.kindOf("https://a.org/live.m3u8", "application/vnd.apple.mpegurl"))
        assertEquals(KhutbahLinks.Kind.PLAYLIST, KhutbahLinks.kindOf("https://a.org/radio.pls", "audio/x-scpls"))
        assertEquals(KhutbahLinks.Kind.FEED, KhutbahLinks.kindOf("https://a.org/feed", "application/rss+xml"))
        assertEquals(KhutbahLinks.Kind.PAGE, KhutbahLinks.kindOf("https://a.org/watch", "text/html; charset=utf-8"))
    }

    @Test
    fun playlistAndFeed() {
        assertEquals("https://s.org/stream", KhutbahLinks.firstFromPlaylist("#EXTM3U\n#EXTINF:-1,Radio\nhttps://s.org/stream\n"))
        assertEquals("https://s.org/a", KhutbahLinks.firstFromPlaylist("[playlist]\nFile1=https://s.org/a\nTitle1=x\n"))
        assertNull(KhutbahLinks.firstFromPlaylist("#EXTM3U\nhttp://insecure.org/a\n"))
        val rss = """<rss><channel><item><title>New</title><enclosure url="https://p.org/new.mp3?a=1&amp;b=2" type="audio/mpeg" length="1"/></item>
            <item><enclosure url="https://p.org/old.mp3" type="audio/mpeg"/></item></channel></rss>"""
        assertEquals("https://p.org/new.mp3?a=1&b=2", KhutbahLinks.latestFromFeed(rss))
        assertNull(KhutbahLinks.latestFromFeed("<rss><item><enclosure url=\"https://v.org/a.mp4\" type=\"video/mp4\"/></item></rss>"))
    }

    @Test
    fun sanitizeDropsBadSources() {
        val s = SalahSettings(khutbah = KhutbahSettings(
            sources = listOf(KhutbahSource("l1", " Masjid ", "https://m.org/k.mp3"), KhutbahSource("l2", "Bad", "http://m.org"),
                KhutbahSource("k1", "Upload")),
            selectedId = "l2", autoPlayTime = "25:99", volume = 9f))
        val k = SettingsValidator.sanitize(s).khutbah
        assertEquals(listOf("l1", "k1"), k.sources.map { it.id })
        assertEquals("Masjid", k.sources[0].name)
        assertNull(k.selectedId)
        assertEquals("12:45", k.autoPlayTime)
        assertEquals(1f, k.volume)
        assertEquals("l2", KhutbahLinks.nextLinkId(k.sources))
        assertEquals("k2", KhutbahLinks.nextUploadId(k.sources))
    }
}
