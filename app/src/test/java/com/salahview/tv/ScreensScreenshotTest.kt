package com.salahview.tv

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.salahview.core.settings.AppLanguage
import com.salahview.core.settings.SalahSettings
import com.salahview.tv.ui.MainViewModel
import com.salahview.tv.ui.ThemeScope
import com.salahview.tv.ui.demo.DemoScreen
import com.salahview.tv.ui.menu.MenuItem
import com.salahview.tv.ui.menu.MenuOverlay
import com.salahview.tv.ui.qibla.QiblaScreen
import com.salahview.tv.ui.settings.DialogHost
import com.salahview.tv.ui.settings.DialogSpec
import com.salahview.tv.ui.settings.SettingsScreen
import com.salahview.tv.ui.setup.SetupWizard
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-xhdpi")
class ScreensScreenshotTest {
    @get:Rule val compose = createComposeRule()
    private val base = SalahSettings(setupCompleted = true)

    private fun vm() = MainViewModel(ApplicationProvider.getApplicationContext())

    @Test fun settings_prayer() {
        val vm = vm()
        compose.setContent { ThemeScope(base, false) { SettingsScreen(vm, base, {}, {}) } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/20_settings.png")
    }

    @Test fun settings_arabic() {
        val s = base.copy(language = AppLanguage.ARABIC)
        val vm = vm()
        compose.setContent { ThemeScope(s, false) { SettingsScreen(vm, s, {}, {}) } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/21_settings_arabic.png")
    }

    @Test fun settings_theme() {
        val s = com.salahview.core.settings.LayoutPresets.apply(base, com.salahview.core.settings.LayoutPreset.MASJID_BOARD)
        val vm = vm()
        compose.setContent { ThemeScope(s, false) { SettingsScreen(vm, s, {}, {}, com.salahview.tv.ui.settings.Category.THEME) } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/26_settings_theme.png")
    }

    @Test fun calendar() {
        compose.setContent { ThemeScope(base, false) { com.salahview.tv.ui.calendar.CalendarScreen(base, java.time.LocalDate.of(2026, 12, 3)) {} } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/58_calendar.png")
    }

    @Test fun calendarUrdu() {
        val s = base.copy(language = AppLanguage.URDU)
        compose.setContent { ThemeScope(s, false) { com.salahview.tv.ui.calendar.CalendarScreen(s, java.time.LocalDate.of(2026, 12, 3)) {} } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/59_calendar_urdu.png")
    }

    @Test fun week() {
        compose.setContent { ThemeScope(base, false) { com.salahview.tv.ui.week.WeekScreen(base, java.time.LocalDate.of(2026, 12, 3)) {} } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/75_week.png")
    }

    @Test fun weekUrdu() {
        val s = base.copy(language = AppLanguage.URDU)
        compose.setContent { ThemeScope(s, false) { com.salahview.tv.ui.week.WeekScreen(s, java.time.LocalDate.of(2026, 12, 3)) {} } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/76_week_urdu.png")
    }

    @Config(qualifiers = "w960dp-h540dp-land-tvdpi")
    @Test fun weekArabic720() {
        val s = base.copy(language = AppLanguage.ARABIC)
        compose.setContent { ThemeScope(s, false) { com.salahview.tv.ui.week.WeekScreen(s, java.time.LocalDate.of(2026, 12, 3)) {} } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/77_week_arabic_720p.png")
    }

    @Test fun settings_extras() {
        val vm = vm()
        compose.setContent { ThemeScope(base, false) { SettingsScreen(vm, base, {}, {}, com.salahview.tv.ui.settings.Category.EXTRAS) } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/60_settings_extras.png")
    }

    @Test fun settings_khutbah() {
        val vm = vm()
        val s = base.copy(khutbah = com.salahview.core.settings.KhutbahSettings(
            sources = listOf(com.salahview.core.settings.KhutbahSource("k1", "Friday khutbah (recording)"),
                com.salahview.core.settings.KhutbahSource("l1", "example.com", "https://example.com/khutbah.mp3")),
            autoPlayFriday = true))
        compose.setContent { ThemeScope(s, false) { SettingsScreen(vm, s, {}, {}, com.salahview.tv.ui.settings.Category.KHUTBAH) } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/64_settings_khutbah.png")
    }

    @Test fun settings_khutbahUrdu() {
        val vm = vm()
        val s = base.copy(language = AppLanguage.URDU)
        compose.setContent { ThemeScope(s, false) { SettingsScreen(vm, s, {}, {}, com.salahview.tv.ui.settings.Category.KHUTBAH) } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/65_settings_khutbah_urdu_empty.png")
    }

    @Test fun settings_spokenNames() {
        val vm = vm()
        val s = base.copy(audio = base.audio.copy(spokenNames = true))
        compose.setContent { ThemeScope(s, false) { SettingsScreen(vm, s, {}, {}, com.salahview.tv.ui.settings.Category.AUDIO) } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/66_settings_spoken_names.png")
    }

    @Test fun settings_spokenNamesUrdu() {
        val vm = vm()
        val s = base.copy(language = AppLanguage.URDU, audio = base.audio.copy(spokenNames = true))
        compose.setContent { ThemeScope(s, false) { SettingsScreen(vm, s, {}, {}, com.salahview.tv.ui.settings.Category.AUDIO) } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/67_settings_spoken_names_urdu.png")
    }

    @Test fun setup_welcome() {
        val s = SalahSettings()
        compose.setContent { ThemeScope(s, false) { SetupWizard(s, {}, {}) } }
        compose.onRoot().captureRoboImage("build/screenshots/22_setup_welcome.png")
    }

    @Test fun qibla() {
        compose.setContent { ThemeScope(base, false) { QiblaScreen(base) {} } }
        compose.onRoot().captureRoboImage("build/screenshots/23_qibla.png")
    }

    @Test fun demo() {
        compose.setContent { ThemeScope(base, false) { DemoScreen({}, {}) } }
        compose.onRoot().captureRoboImage("build/screenshots/24_preview_modes.png")
    }

    @Test fun menu() {
        compose.setContent {
            ThemeScope(base, false) {
                MenuOverlay(listOf(MenuItem("Back to display") {}, MenuItem("Settings") {}, MenuItem("Qiblah") {}, MenuItem("Preview modes") {}, MenuItem("Close SalahView") {})) {}
            }
        }
        compose.onRoot().captureRoboImage("build/screenshots/25_menu.png")
    }

    @Test fun settings_urdu() {
        val s = base.copy(language = AppLanguage.URDU)
        val vm = vm()
        compose.setContent { ThemeScope(s, false) { SettingsScreen(vm, s, {}, {}) } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/30_settings_urdu.png")
    }

    @Test fun watchTv() {
        compose.setContent { ThemeScope(base, false) { com.salahview.tv.ui.watchtv.WatchTvScreen {} } }
        compose.onRoot().captureRoboImage("build/screenshots/27_watch_tv.png")
    }

    @Test fun pinDialog() {
        compose.setContent { ThemeScope(base, false) { DialogHost(DialogSpec.Pin("Enter admin PIN") { false }) {} } }
        compose.onRoot().captureRoboImage("build/screenshots/26_pin.png")
    }
}
