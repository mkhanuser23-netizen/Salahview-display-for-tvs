package com.salahview.tv.ui.demo

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salahview.tv.R
import com.salahview.tv.demo.DemoScenario
import com.salahview.tv.ui.components.GeometricBackground
import com.salahview.tv.ui.components.T
import com.salahview.tv.ui.components.TvSurface
import com.salahview.tv.ui.theme.LocalPalette

fun demoLabelRes(s: DemoScenario) = when (s) {
    DemoScenario.FAJR -> R.string.demo_fajr
    DemoScenario.SUNRISE -> R.string.demo_sunrise
    DemoScenario.DHUHR -> R.string.demo_dhuhr
    DemoScenario.ASR_PRE -> R.string.demo_asr
    DemoScenario.MAGHRIB -> R.string.demo_maghrib
    DemoScenario.IQAMAH -> R.string.demo_iqamah
    DemoScenario.IN_PRAYER -> R.string.demo_in_prayer
    DemoScenario.POST_PRAYER -> R.string.demo_post
    DemoScenario.ISHA -> R.string.demo_isha
    DemoScenario.MIDNIGHT -> R.string.demo_midnight
    DemoScenario.JUMUAH -> R.string.demo_jumuah
    DemoScenario.RAMADAN_FASTING -> R.string.demo_ramadan
    DemoScenario.RAMADAN_IFTAR -> R.string.demo_iftar
    DemoScenario.RAMADAN_SUHOOR -> R.string.demo_suhoor
    DemoScenario.EID_COUNTDOWN -> R.string.demo_eid_countdown
    DemoScenario.EID_DAY -> R.string.demo_eid_day
    DemoScenario.NIGHT -> R.string.demo_night
    DemoScenario.OFFLINE -> R.string.demo_offline
}

@Composable
fun DemoScreen(onPick: (DemoScenario) -> Unit, onBack: () -> Unit) {
    val p = LocalPalette.current
    val first = remember { FocusRequester() }
    BackHandler(onBack = onBack)
    Box(Modifier.fillMaxSize()) {
        GeometricBackground(p, Offset.Zero, showPattern = true, patternAlpha = 0.035f)
        Column(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 30.dp)) {
            T(stringResource(R.string.demo_title), size = 24.sp, weight = FontWeight.Light)
            T(stringResource(R.string.demo_hint), size = 13.sp, color = p.textFaint, modifier = Modifier.padding(top = 4.dp, bottom = 16.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(DemoScenario.entries) { sc ->
                    TvSurface(
                        onClick = { onPick(sc) },
                        modifier = Modifier.fillMaxWidth().padding(1.dp),
                        focusRequester = if (sc == DemoScenario.entries.first()) first else null,
                    ) { f ->
                        T(stringResource(demoLabelRes(sc)), size = 15.sp, color = if (f) p.text else p.textDim,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp), maxLines = 1)
                    }
                }
            }
        }
    }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
}
