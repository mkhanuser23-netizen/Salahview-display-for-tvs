package com.salahview.tv

import android.app.Application
import android.view.KeyEvent
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.getBoundsInRoot
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.salahview.core.settings.AppLanguage
import com.salahview.core.settings.SalahSettings
import com.salahview.tv.data.SettingsRepository
import com.salahview.tv.ui.MainActivity
import com.salahview.tv.ui.MainViewModel
import com.salahview.tv.ui.SalahViewRoot
import com.salahview.tv.ui.ThemeScope
import com.salahview.tv.ui.settings.SettingsScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-xhdpi")
class AppBehaviourTest {
    @get:Rule val compose = createComposeRule()

    private val app: Application get() = ApplicationProvider.getApplicationContext()
    private fun container() = (app as SalahViewApp).container

    @Test
    fun settingsPersistAcrossRestart() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val repo = SettingsRepository(app, scope)
        repo.update { it.copy(setupCompleted = true, location = it.location.copy(city = "Dubai", latitude = 25.2048)) }
        Thread.sleep(800) // debounce + write
        val restarted = SettingsRepository(app, scope)
        assertEquals("Dubai", restarted.current.location.city)
        assertEquals(25.2048, restarted.current.location.latitude, 0.0)
        // Invalid input is never stored: it is replaced by a safe default.
        repo.update { it.copy(location = it.location.copy(latitude = 999.0)) }
        assertEquals(24.4539, repo.current.location.latitude, 0.0)
    }

    @Test
    fun corruptSettingsFileFallsBackToDefaults() {
        File(app.filesDir, "settings.json").writeText("{garbage")
        File(app.filesDir, "settings.json.bak").delete()
        val repo = SettingsRepository(app, CoroutineScope(Dispatchers.Unconfined))
        assertEquals("Abu Dhabi", repo.current.location.city)
        assertFalse(repo.current.setupCompleted)
    }

    @Test
    fun remoteNavigatesSettingsAndAdjustsValues() {
        container().settings.replace(SalahSettings(setupCompleted = true))
        val vm = MainViewModel(app)
        var closed = false
        compose.setContent {
            val s = vm.settings.collectAsStateCompat()
            ThemeScope(s, false) { SettingsScreen(vm, s, { closed = true }, {}) }
        }
        compose.waitForIdle()
        compose.onAllNodesWithText("Location")[0].assertIsFocused()
        // DOWN to "Prayer times", then RIGHT into the page and down to Asr method etc.
        compose.onRoot().performKeyInput { pressKey(Key.DirectionDown) }   // Prayer times
        compose.onRoot().performKeyInput { pressKey(Key.DirectionDown) }   // Iqamah
        compose.waitForIdle()
        compose.onAllNodesWithText("Iqamah")[0].assertIsFocused()
        compose.onRoot().performKeyInput { pressKey(Key.DirectionRight) }  // into the page
        compose.waitForIdle()
        compose.onAllNodesWithText("Iqamah")[0].assertIsNotFocused()
        // Focus the Fajr minutes stepper and adjust it with LEFT/RIGHT.
        compose.onNodeWithText("Fajr · minutes after adhan").requestFocus()
        val before = vm.settings.value.iqamah.fajr.rule.offsetMinutes
        compose.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
        compose.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
        compose.waitForIdle()
        assertEquals(before + 2, vm.settings.value.iqamah.fajr.rule.offsetMinutes)
        compose.onRoot().performKeyInput { pressKey(Key.DirectionLeft) }
        compose.waitForIdle()
        assertEquals(before + 1, vm.settings.value.iqamah.fajr.rule.offsetMinutes)
        assertFalse(closed)
    }

    @Test
    fun firstRunShowsSetupWizard() {
        container().settings.replace(SalahSettings(setupCompleted = false))
        val vm = MainViewModel(app)
        compose.setContent { SalahViewRoot(vm) {} }
        compose.waitForIdle()
        compose.onNodeWithText("Welcome to SalahView").assertExists()
        compose.onNodeWithText("Begin").assertIsFocused()
    }

}

/** Small helper so the test can read the latest settings in composition. */
@androidx.compose.runtime.Composable
private fun kotlinx.coroutines.flow.StateFlow<SalahSettings>.collectAsStateCompat(): SalahSettings {
    val v = androidx.compose.runtime.produceState(SalahSettings(setupCompleted = true)) { collect { value = it } }
    return v.value
}

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-xhdpi")
class KioskTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun backDoesNotLeaveDisplayInKioskMode() {
        val c = (ApplicationProvider.getApplicationContext<Application>() as SalahViewApp).container
        c.settings.replace(SalahSettings(setupCompleted = true, kiosk = SalahSettings().kiosk.copy(enabled = true)))
        compose.waitForIdle()
        compose.activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK))
        compose.activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK))
        compose.waitForIdle()
        assertFalse(compose.activity.isFinishing)
    }
}

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-xhdpi")
class ArabicRtlTest {
    @get:Rule val compose = createComposeRule()
    private val app: Application get() = ApplicationProvider.getApplicationContext()
    private fun container() = (app as SalahViewApp).container

    @Test
    fun arabicLayoutIsRightToLeft() {
        val s = SalahSettings(setupCompleted = true, language = AppLanguage.ARABIC)
        container().settings.replace(s)
        val vm = MainViewModel(app)
        compose.setContent { SalahViewRoot(vm) {} }
        compose.waitUntil(30_000) { vm.frame.value != null }
        compose.waitForIdle()
        // In RTL the location is on the right and the dates on the left.
        // Independent of the time of day: the Hijri date (ends in هـ) sits at the start (left) in RTL.
        val arch = compose.onNodeWithText("هـ", substring = true).getBoundsInRoot()
        val location = compose.onNodeWithText("أبو ظبي، الإمارات").getBoundsInRoot()
        assertTrue(arch.left < location.left)
        assertTrue(location.right.value > 700f)
    }
}

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-xhdpi")
class DashboardMenuTest {
    @get:Rule val compose = createComposeRule()
    private val app: Application get() = ApplicationProvider.getApplicationContext()
    private fun container() = (app as SalahViewApp).container

    @Test
    fun okOnDashboardOpensMenu() {
        container().settings.replace(SalahSettings(setupCompleted = true))
        val vm = MainViewModel(app)
        compose.setContent { SalahViewRoot(vm) {} }
        compose.waitUntil(30_000) { vm.frame.value != null }
        compose.waitForIdle()
        compose.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
        compose.waitForIdle()
        compose.onNodeWithText("Settings").assertExists()
        compose.onNodeWithText("Qiblah").assertExists()
        compose.onNodeWithText("Back to display").assertIsFocused()
        compose.onRoot().performKeyInput { pressKey(Key.DirectionDown) }
        compose.onNodeWithText("Watch TV").assertIsFocused()
        compose.onRoot().performKeyInput { pressKey(Key.DirectionDown) }
        compose.onNodeWithText("Settings").assertIsFocused()
    }
}
