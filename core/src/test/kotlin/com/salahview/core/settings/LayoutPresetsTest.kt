package com.salahview.core.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class LayoutPresetsTest {
    @Test fun presetsSetEveryPart() {
        val s = LayoutPresets.apply(SalahSettings(), LayoutPreset.MASJID_BOARD)
        assertEquals(PrayerListStyle.TABLE, s.layout.prayerListStyle)
        assertEquals(LayoutPreset.MASJID_BOARD, s.layout.preset)
        val a = LayoutPresets.apply(s, LayoutPreset.AURORA)
        assertEquals(BackgroundStyle.SCENE, a.background.style)
        assertEquals(BackgroundScene.AURORA, a.background.scene)
        assertEquals(LayoutSettings(), LayoutPresets.apply(a, LayoutPreset.CLASSIC).layout)
    }

    @Test fun customKeepsParts() {
        val s = LayoutPresets.apply(SalahSettings(), LayoutPreset.FOCUS)
        val c = LayoutPresets.apply(s, LayoutPreset.CUSTOM)
        assertEquals(s.layout.copy(preset = LayoutPreset.CUSTOM), c.layout)
    }

    @Test fun oldSettingsFilesStillLoad() {
        val old = """{"setupCompleted":true,"layout":{"prayerListStyle":"NOT_A_STYLE"}}"""
        val s = SettingsCodec.decodeOrNull(old)!!
        assertEquals(PrayerListStyle.STRIP, s.layout.prayerListStyle)
    }

    @Test
    fun reconcileAppliesNewPresetAndMarksEditsCustom() {
        val cur = SalahSettings()
        val chosen = LayoutPresets.reconcile(cur, cur.copy(layout = cur.layout.copy(preset = LayoutPreset.AURORA)))
        assertEquals(PrayerListStyle.TIMELINE, chosen.layout.prayerListStyle)
        assertEquals(BackgroundScene.AURORA, chosen.background.scene)
        val edited = LayoutPresets.reconcile(chosen, chosen.copy(layout = chosen.layout.copy(accent = Accent.ROSE)))
        assertEquals(LayoutPreset.CUSTOM, edited.layout.preset)
        assertEquals(Accent.ROSE, edited.layout.accent)
        assertEquals(chosen, LayoutPresets.reconcile(chosen, chosen))
    }
}
