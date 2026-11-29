package com.salahview.tv.ui.menu

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salahview.tv.R
import com.salahview.tv.ui.components.StarMark
import com.salahview.tv.ui.components.T
import com.salahview.tv.ui.components.TvSurface
import com.salahview.tv.ui.theme.LocalPalette

data class MenuItem(val label: String, val action: () -> Unit)

/** Side sheet over the dashboard. BACK closes it. */
@Composable
fun MenuOverlay(items: List<MenuItem>, onDismiss: () -> Unit) {
    val p = LocalPalette.current
    val first = remember { FocusRequester() }
    BackHandler(onBack = onDismiss)
    Box(Modifier.fillMaxSize().background(p.bgBottom.copy(alpha = 0.55f)), contentAlignment = Alignment.CenterEnd) {
        Column(
            Modifier.width(300.dp).fillMaxHeight()
                .background(p.bgTop.copy(alpha = 0.97f))
                .border(1.dp, p.surfaceBorder, RoundedCornerShape(0.dp))
                .padding(horizontal = 24.dp, vertical = 34.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StarMark(p.gold, 9.dp)
                Spacer(Modifier.width(10.dp))
                T("SalahView", size = 20.sp, weight = FontWeight.Light)
            }
            Spacer(Modifier.height(18.dp))
            items.forEachIndexed { i, item ->
                TvSurface(
                    onClick = item.action,
                    modifier = Modifier.fillMaxWidth(),
                    focusRequester = if (i == 0) first else null,
                ) { f ->
                    T(item.label, size = 17.sp, color = if (f) p.text else p.textDim, modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp))
                }
            }
            Spacer(Modifier.weight(1f))
            T(stringResource(R.string.press_ok_for_menu), size = 11.sp, color = p.textFaint)
        }
    }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
}
