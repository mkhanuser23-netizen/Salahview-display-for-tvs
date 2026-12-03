package com.salahview.tv.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salahview.core.security.Pin
import com.salahview.core.settings.SalahSettings
import com.salahview.tv.R
import com.salahview.tv.ui.MainViewModel
import com.salahview.tv.ui.components.GeometricBackground
import com.salahview.tv.ui.components.StarMark
import com.salahview.tv.ui.components.T
import com.salahview.tv.ui.components.TvSurface
import com.salahview.tv.ui.theme.LocalPalette

enum class Category(val title: Int) {
    LOCATION(R.string.cat_location), PRAYER(R.string.cat_prayer), IQAMAH(R.string.cat_iqamah), JUMUAH(R.string.cat_jumuah),
    RAMADAN_EID(R.string.cat_ramadan_eid), DISPLAY(R.string.cat_display), THEME(R.string.cat_theme), BACKGROUND(R.string.cat_background), NIGHT(R.string.cat_night), LANGUAGE(R.string.cat_language),
    CONTENT(R.string.cat_content), ANNOUNCEMENTS(R.string.cat_announcements), AUDIO(R.string.cat_audio), KHUTBAH(R.string.cat_khutbah), EXTRAS(R.string.cat_extras), WEATHER(R.string.cat_weather),
    KIOSK(R.string.cat_kiosk), REMOTE(R.string.cat_remote), ABOUT(R.string.cat_about),
}

/** Context handed to each settings page. */
class PageScope(
    val settings: SalahSettings,
    val vm: MainViewModel,
    val open: (DialogSpec) -> Unit,
    val onRerunSetup: () -> Unit,
) {
    fun update(t: (SalahSettings) -> SalahSettings) = vm.updateSettings(t)
}

@Composable
fun SettingsScreen(vm: MainViewModel, settings: SalahSettings, onClose: () -> Unit, onRerunSetup: () -> Unit, initialCategory: Category = Category.LOCATION) {
    val p = LocalPalette.current
    var unlocked by rememberSaveable { mutableStateOf(settings.kiosk.pinHash.isBlank()) }
    var dialog by remember { mutableStateOf<DialogSpec?>(null) }
    var category by rememberSaveable { mutableStateOf(initialCategory) }
    var paneFocused by remember { mutableStateOf(false) }
    val railRequesters = remember { Category.entries.associateWith { FocusRequester() } }
    val memory = remember { FocusMemory() }
    val pageScroll = rememberScrollState()

    if (!unlocked) {
        DialogHost(
            DialogSpec.Pin(stringResource(R.string.pin_enter)) { pin ->
                Pin.verify(pin, settings.kiosk.pinSalt, settings.kiosk.pinHash).also { if (it) unlocked = true }
            },
            onDismiss = { if (!unlocked) onClose() },
        )
        return
    }

    val d = dialog
    if (d != null) {
        DialogHost(d) { dialog = null }
        return
    }

    BackHandler {
        if (paneFocused) runCatching { railRequesters.getValue(category).requestFocus() } else onClose()
    }

    Box(Modifier.fillMaxSize()) {
        GeometricBackground(p, androidx.compose.ui.geometry.Offset.Zero, showPattern = true, patternAlpha = 0.035f)
        Row(Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 26.dp)) {
            // Category rail
            Column(Modifier.width(220.dp).fillMaxHeight()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 12.dp, bottom = 12.dp)) {
                    com.salahview.tv.ui.components.BrandMark(24.dp)
                    Spacer(Modifier.width(10.dp))
                    T(stringResource(R.string.settings_title), size = 22.sp, weight = FontWeight.Light)
                }
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Category.entries.forEach { c ->
                        TvSurface(
                            onClick = { category = c },
                            modifier = Modifier.fillMaxWidth(),
                            focusRequester = railRequesters.getValue(c),
                            selected = c == category,
                            onFocus = { if (it && category != c) { category = c; memory.key = null } },
                        ) { f ->
                            T(stringResource(c.title), size = 15.sp, color = if (f || c == category) p.text else p.textDim,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), maxLines = 1)
                        }
                    }
                }
            }
            Spacer(Modifier.width(22.dp))
            Box(Modifier.width(1.dp).fillMaxHeight().background(p.surfaceBorder))
            Spacer(Modifier.width(22.dp))
            // Page
            Column(Modifier.weight(1f).fillMaxHeight()) {
                T(stringResource(category.title), size = 20.sp, color = p.text, modifier = Modifier.padding(start = 14.dp, bottom = 4.dp))
                T(stringResource(R.string.back_hint), size = 11.sp, color = p.textFaint, modifier = Modifier.padding(start = 14.dp, bottom = 8.dp))
                ProvideFocusMemory(memory) {
                    Column(
                        Modifier.fillMaxWidth().weight(1f)
                            .onFocusChanged { paneFocused = it.hasFocus }
                            .verticalScroll(pageScroll),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        val scope = PageScope(settings, vm, { memoryKeep -> dialog = memoryKeep }, onRerunSetup)
                        SettingsPage(category, scope)
                        Spacer(Modifier.height(30.dp))
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (memory.key == null) runCatching { railRequesters.getValue(category).requestFocus() }
    }
}
