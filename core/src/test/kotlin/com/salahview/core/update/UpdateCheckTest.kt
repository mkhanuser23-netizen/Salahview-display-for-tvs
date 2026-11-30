package com.salahview.core.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckTest {
    private fun release(tag: String, url: String = "https://github.com/o/r/releases/download/$tag/SalahView.apk", extra: String = "") = """
        {"tag_name":"$tag","draft":false,"prerelease":false,"body":"Notes"$extra,
         "assets":[{"name":"SalahView-x-debug.apk","size":5,"browser_download_url":"https://github.com/o/r/releases/download/$tag/other.apk"},
                   {"name":"SalahView.apk","size":11539175,"browser_download_url":"$url"}]}"""

    @Test fun parsesLatestRelease() {
        val r = UpdateCheck.parseLatest(release("v1.2.0"))!!
        assertEquals("1.2.0", r.version)
        assertEquals("https://github.com/o/r/releases/download/v1.2.0/SalahView.apk", r.apkUrl)
        assertEquals(11539175, r.sizeBytes)
    }

    @Test fun rejectsUntrustedOrMalformed() {
        assertNull(UpdateCheck.parseLatest(release("v1.2.0", url = "http://github.com/o/r/releases/download/v1.2.0/SalahView.apk")))
        assertNull(UpdateCheck.parseLatest(release("v1.2.0", url = "https://evil.example/releases/download/x/SalahView.apk")))
        assertNull(UpdateCheck.parseLatest(release("v1.2.0", extra = ""","prerelease_ignored":1""").replace("\"prerelease\":false", "\"prerelease\":true")))
        assertNull(UpdateCheck.parseLatest(release("nightly")))
        assertNull(UpdateCheck.parseLatest("<html>rate limited</html>"))
        assertNull(UpdateCheck.parseLatest("""{"tag_name":"v2.0.0","assets":[]}"""))
    }

    @Test fun comparesVersions() {
        assertTrue(UpdateCheck.isNewer("v1.1.0", "1.0.1-debug"))
        assertTrue(UpdateCheck.isNewer("1.0.10", "1.0.9"))
        assertTrue(UpdateCheck.isNewer("V2", "1.9.9"))
        assertFalse(UpdateCheck.isNewer("v1.1.0", "1.1.0-debug"))
        assertFalse(UpdateCheck.isNewer("v1.0.9", "1.1.0"))
        assertFalse(UpdateCheck.isNewer("garbage", "1.0.0"))
    }
}
