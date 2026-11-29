package com.salahview.core.store

import com.salahview.core.settings.SalahSettings
import com.salahview.core.settings.SettingsCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AtomicJsonFileTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test
    fun persistsAndRecoversFromCorruption() {
        val f = File(tmp.root, "settings.json")
        val store = AtomicJsonFile(f)
        assertNull(store.read(SettingsCodec::decodeOrNull))
        val a = SalahSettings(setupCompleted = true)
        store.write(SettingsCodec.encode(a))
        assertEquals(a, store.read(SettingsCodec::decodeOrNull))
        val b = a.copy(location = a.location.copy(city = "Dubai"))
        store.write(SettingsCodec.encode(b))
        assertEquals(b, store.read(SettingsCodec::decodeOrNull))
        // Power loss mid-write corrupts the main file: the previous version is recovered.
        f.writeText("{\"truncat")
        assertEquals(a, store.read(SettingsCodec::decodeOrNull))
        // A fresh instance (app restart) reads the same thing.
        assertEquals(a, AtomicJsonFile(f).read(SettingsCodec::decodeOrNull))
    }
}
