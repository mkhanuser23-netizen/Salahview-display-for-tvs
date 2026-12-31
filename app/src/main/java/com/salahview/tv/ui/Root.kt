package com.salahview.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.salahview.core.settings.SalahSettings
import com.salahview.tv.R
import com.salahview.tv.ui.dashboard.Dashboard
import com.salahview.tv.ui.demo.DemoScreen
import com.salahview.tv.ui.demo.demoLabelRes
import com.salahview.tv.ui.menu.MenuItem
import com.salahview.tv.ui.menu.MenuOverlay
import com.salahview.tv.ui.qibla.QiblaScreen
import com.salahview.tv.ui.settings.DialogHost
import com.salahview.tv.ui.settings.DialogSpec
import com.salahview.tv.ui.settings.SettingsScreen
import com.salahview.tv.ui.setup.SetupWizard
import com.salahview.tv.ui.watchtv.WatchTvScreen
import com.salahview.tv.update.UpdateState
import com.salahview.tv.ui.theme.Localized
import com.salahview.tv.ui.theme.LocalPalette
import com.salahview.tv.ui.theme.LocalUi
import com.salahview.tv.ui.theme.Palette
import com.salahview.tv.ui.theme.TvCanvas
import com.salahview.tv.ui.theme.UiPrefs

enum class Screen { DASHBOARD, SETTINGS, QIBLA, DEMO, WATCH_TV, CALENDAR, WEEK }

/** Konami-style owner recovery sequence on the dashboard (documented in the setup guide). */
private val RECOVERY = listOf(Key.DirectionUp, Key.DirectionUp, Key.DirectionDown, Key.DirectionDown,
    Key.DirectionLeft, Key.DirectionRight, Key.DirectionLeft, Key.DirectionRight)

@Composable
fun SalahViewRoot(vm: MainViewModel, onExit: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val effective by vm.effectiveSettings.collectAsStateWithLifecycle()
    val frame by vm.frame.collectAsStateWithLifecycle()
    val weather by vm.weather.view.collectAsStateWithLifecycle()
    val update by vm.updates.state.collectAsStateWithLifecycle()
    val photos by vm.backgrounds.photos.collectAsStateWithLifecycle()
    var screen by rememberSaveable { mutableStateOf(Screen.DASHBOARD) }
    var menuOpen by remember { mutableStateOf(false) }
    var recoveryOpen by remember { mutableStateOf(false) }
    var rerunSetup by rememberSaveable { mutableStateOf(false) }
    val khutbahState by vm.khutbah.state.collectAsStateWithLifecycle()

    val night = frame?.state?.isNight == true
    ThemeScope(effective, night) {
        if (!settings.setupCompleted || rerunSetup) {
            SetupWizard(settings, vm::updateSettings) { rerunSetup = false; screen = Screen.DASHBOARD }
            return@ThemeScope
        }
        when (screen) {
            Screen.SETTINGS -> SettingsScreen(vm, settings, onClose = { screen = Screen.DASHBOARD }, onRerunSetup = { rerunSetup = true })
            Screen.QIBLA -> QiblaScreen(effective) { screen = Screen.DASHBOARD }
            Screen.CALENDAR -> com.salahview.tv.ui.calendar.CalendarScreen(effective, frame?.state?.today?.date ?: java.time.LocalDate.now()) { screen = Screen.DASHBOARD }
            Screen.WEEK -> com.salahview.tv.ui.week.WeekScreen(effective, frame?.state?.today?.date ?: java.time.LocalDate.now()) { screen = Screen.DASHBOARD }
            Screen.WATCH_TV -> WatchTvScreen { screen = Screen.DASHBOARD }
            Screen.DEMO -> DemoScreen(onPick = { vm.startDemo(it); screen = Screen.DASHBOARD }, onBack = { screen = Screen.DASHBOARD })
            Screen.DASHBOARD -> DashboardHost(
                vm, settings, effective, frame, weather, update, photos,
                menuOpen = menuOpen,
                onMenu = { menuOpen = it },
                onRecovery = { recoveryOpen = true },
                onExit = onExit,
                navigate = { menuOpen = false; screen = it },
            )
        }
        if (khutbahState !is com.salahview.tv.audio.KhutbahState.Idle) {
            com.salahview.tv.ui.khutbah.KhutbahScreen(
                khutbahState, settings.khutbah.sources, frame?.state,
                nowMs = frame.let { System.currentTimeMillis() }, // re-read on every 1 s frame
                onStop = { vm.khutbah.stop() },
                onPlay = { vm.playKhutbah(it) },
            )
        }
        if (recoveryOpen) {
            DialogHost(
                DialogSpec.Confirm(
                    stringResource(R.string.recovery_title), stringResource(R.string.recovery_body), stringResource(R.string.recovery_confirm),
                ) { vm.updateSettings { it.copy(kiosk = it.kiosk.copy(enabled = false, pinHash = "", pinSalt = "")) } },
            ) { recoveryOpen = false }
        }
    }
}

@Composable
private fun DashboardHost(
    vm: MainViewModel,
    settings: SalahSettings,
    effective: SalahSettings,
    frame: Frame?,
    weather: com.salahview.core.weather.WeatherView,
    update: UpdateState,
    photos: List<java.io.File>,
    menuOpen: Boolean,
    onMenu: (Boolean) -> Unit,
    onRecovery: () -> Unit,
    onExit: () -> Unit,
    navigate: (Screen) -> Unit,
) {
    val focus = remember { FocusRequester() }
    val keys = remember { ArrayDeque<Key>() }
    // Kiosk: BACK never leaves the display. Otherwise default behaviour (finish).
    BackHandler(enabled = settings.kiosk.enabled && !menuOpen) { onMenu(true) }
    Box(
        Modifier.fillMaxSize()
            .focusRequester(focus)
            .focusable()
            .onKeyEvent { e ->
                if (e.type != KeyEventType.KeyUp || menuOpen) return@onKeyEvent false
                when (e.key) {
                    // OK/Select, Menu, and (for TV remotes over HDMI-CEC) INFO and the coloured A–D keys.
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter, Key.Menu, Key.ButtonSelect,
                    Key.Info, Key.ProgramRed, Key.ProgramGreen, Key.ProgramYellow, Key.ProgramBlue,
                    -> { onMenu(true); true }
                    Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight -> {
                        keys.addLast(e.key)
                        while (keys.size > RECOVERY.size) keys.removeFirst()
                        if (keys.toList() == RECOVERY) { keys.clear(); onRecovery() }
                        true
                    }
                    else -> false
                }
            },
    ) {
        if (frame != null) {
            val demo = frame.demo
            Dashboard(frame, effective, weather, demo?.let { stringResource(demoLabelRes(it.scenario)) }, photos = photos)
            UpdateNotice(update, Modifier.align(androidx.compose.ui.Alignment.TopCenter))
        }
        if (menuOpen) {
            val demoActive = frame?.demo != null
            val items = buildList {
                // A waiting update goes first, so OK → OK installs it.
                updateMenuLabel(update)?.let { label -> add(MenuItem(label) { vm.updates.install() }) }
                add(MenuItem(stringResource(R.string.menu_back)) { onMenu(false) })
                if (settings.khutbah.sources.isNotEmpty()) {
                    add(MenuItem(stringResource(R.string.menu_khutbah)) { onMenu(false); vm.playKhutbah() })
                }
                add(MenuItem(stringResource(R.string.menu_watch_tv)) { navigate(Screen.WATCH_TV) })
                add(MenuItem(stringResource(R.string.menu_settings)) { navigate(Screen.SETTINGS) })
                add(MenuItem(stringResource(R.string.menu_calendar)) { navigate(Screen.CALENDAR) })
                add(MenuItem(stringResource(R.string.menu_week)) { navigate(Screen.WEEK) })
                if (frame?.let { com.salahview.core.settings.FamilyMessage.active(settings.messages, it.state.now.toEpochMilli()).isNotEmpty() } == true) {
                    add(MenuItem(stringResource(R.string.menu_clear_messages)) {
                        vm.updateSettings { it.copy(messages = emptyList()) }; onMenu(false)
                    })
                }
                val large = settings.display.largeText
                add(MenuItem(stringResource(if (large) R.string.menu_large_off else R.string.menu_large_on)) {
                    vm.updateSettings { it.copy(display = it.display.copy(largeText = !large)) }; onMenu(false)
                })
                add(MenuItem(stringResource(R.string.menu_qibla)) { navigate(Screen.QIBLA) })
                if (demoActive) add(MenuItem(stringResource(R.string.menu_exit_demo)) { vm.stopDemo(); onMenu(false) })
                add(MenuItem(stringResource(R.string.menu_demo)) { navigate(Screen.DEMO) })
                if (!settings.kiosk.enabled) add(MenuItem(stringResource(R.string.menu_close)) { onExit() })
            }
            MenuOverlay(items) { onMenu(false) }
        }
    }
    LaunchedEffect(menuOpen) { if (!menuOpen) runCatching { focus.requestFocus() } }
}

@Composable
fun ThemeScope(settings: SalahSettings, night: Boolean, content: @Composable () -> Unit) {
    Localized(settings.language) {
        TvCanvas {
            val ui = UiPrefs.from(settings.language, settings.display, nightReducesMotion = night)
            CompositionLocalProvider(
                LocalPalette provides Palette.of(settings.display.theme).withAccent(settings.layout.accent),
                LocalUi provides ui,
            ) {
                Box(Modifier.fillMaxSize()) { content() }
            }
        }
    }
}

/** Menu entry for an available/in-progress update, or null when there is nothing to do. */
@Composable
private fun updateMenuLabel(u: UpdateState): String? = when (u) {
    is UpdateState.Available -> stringResource(R.string.menu_update, u.release.version)
    is UpdateState.Ready -> stringResource(R.string.menu_update, u.release.version)
    is UpdateState.NeedsPermission -> stringResource(R.string.menu_update, u.release.version)
    is UpdateState.Downloading -> stringResource(R.string.update_downloading, u.percent.toString())
    is UpdateState.Failed -> u.release?.let { stringResource(R.string.menu_update, it.version) }
    else -> null
}

/** Small, calm notice on the prayer screen while an update is waiting or downloading. */
@Composable
private fun UpdateNotice(u: UpdateState, modifier: Modifier) {
    val text = when (u) {
        is UpdateState.Available -> stringResource(R.string.update_available, u.release.version)
        is UpdateState.Ready -> stringResource(R.string.update_ready, u.release.version)
        is UpdateState.Downloading -> stringResource(R.string.update_downloading, u.percent.toString())
        is UpdateState.NeedsPermission -> stringResource(R.string.update_allow_install)
        is UpdateState.Failed -> if (u.release != null) stringResource(R.string.update_failed) else null
        else -> null
    } ?: return
    val p = LocalPalette.current
    com.salahview.tv.ui.components.T(
        text, size = 11.sp, color = p.gold, maxLines = 1,
        modifier = modifier.padding(top = 6.dp)
            .background(p.bgTop.copy(alpha = 0.85f), androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 3.dp),
    )
}
