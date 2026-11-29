package com.salahview.tv.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.salahview.tv.ui.components.T
import com.salahview.tv.ui.components.TvSurface
import com.salahview.tv.ui.theme.LocalPalette
import com.salahview.tv.ui.theme.LocalUi

/** Remembers which row had focus so it regains focus after a dialog closes. */
class FocusMemory {
    var key: String? = null
}

val LocalFocusMemory = staticCompositionLocalOf { FocusMemory() }

@Composable
private fun rememberRowFocus(key: String): FocusRequester {
    val memory = LocalFocusMemory.current
    val requester = remember { FocusRequester() }
    LaunchedEffect(key) {
        if (memory.key == key) runCatching { requester.requestFocus() }
    }
    return requester
}

@Composable
fun SectionTitle(text: String) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    T(
        if (ui.isArabic) text else text.uppercase(), size = 11.sp, color = p.gold, weight = FontWeight.Medium,
        letterSpacing = if (ui.isArabic) 0.sp else 0.2.em,
        modifier = Modifier.padding(top = 14.dp, bottom = 4.dp, start = 14.dp),
    )
}

@Composable
private fun RowShell(
    key: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (Boolean) -> Unit,
) {
    val memory = LocalFocusMemory.current
    val req = rememberRowFocus(key)
    TvSurface(
        onClick = { memory.key = key; onClick() },
        modifier = modifier.fillMaxWidth(),
        focusRequester = req,
        onFocus = { if (it) memory.key = key },
        shape = RoundedCornerShape(10.dp),
    ) { f -> Box(Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) { content(f) } }
}

@Composable
private fun RowLabels(title: String, subtitle: String?, focused: Boolean, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Column(modifier) {
        T(title, size = 15.sp, color = if (focused) p.text else p.text.copy(alpha = 0.9f), maxLines = 1)
        if (!subtitle.isNullOrBlank()) T(subtitle, size = 11.sp, color = p.textFaint, maxLines = 2)
    }
}

@Composable
fun ToggleRow(key: String, title: String, checked: Boolean, onChange: (Boolean) -> Unit, subtitle: String? = null) {
    val p = LocalPalette.current
    RowShell(key, { onChange(!checked) }) { f ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            RowLabels(title, subtitle, f, Modifier.weight(1f))
            Spacer(Modifier.width(12.dp))
            // Switch
            Box(
                Modifier.size(38.dp, 20.dp).background(if (checked) p.accent.copy(alpha = 0.55f) else p.text.copy(alpha = 0.14f), RoundedCornerShape(10.dp)),
                contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
            ) {
                Box(Modifier.padding(3.dp).size(14.dp).background(if (checked) p.text else p.textDim, CircleShape))
            }
        }
    }
}

@Composable
fun ValueRow(key: String, title: String, value: String, onClick: () -> Unit, subtitle: String? = null) {
    val p = LocalPalette.current
    RowShell(key, onClick) { f ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            RowLabels(title, subtitle, f, Modifier.weight(1f))
            Spacer(Modifier.width(12.dp))
            T(value, size = 14.sp, color = if (f) p.gold else p.textDim, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
            Spacer(Modifier.width(6.dp))
            T("›", size = 16.sp, color = p.textFaint)
        }
    }
}

/** LEFT/RIGHT adjust the value directly; OK does nothing special. */
@Composable
fun StepperRow(
    key: String,
    title: String,
    value: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    subtitle: String? = null,
) {
    val p = LocalPalette.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    RowShell(
        key, onClick = {},
        modifier = Modifier.onPreviewKeyEvent { e ->
            if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            when (e.key) {
                Key.DirectionLeft -> { if (rtl) onIncrement() else onDecrement(); true }
                Key.DirectionRight -> { if (rtl) onDecrement() else onIncrement(); true }
                else -> false
            }
        },
    ) { f ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            RowLabels(title, subtitle, f, Modifier.weight(1f))
            Spacer(Modifier.width(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                T("‹", size = 18.sp, color = if (f) p.gold else p.textFaint)
                T(value, size = 14.sp, color = if (f) p.text else p.textDim, maxLines = 1)
                T("›", size = 18.sp, color = if (f) p.gold else p.textFaint)
            }
        }
    }
}

@Composable
fun ActionRow(key: String, title: String, onClick: () -> Unit, subtitle: String? = null, danger: Boolean = false) {
    val p = LocalPalette.current
    RowShell(key, onClick) { f ->
        Column {
            T(title, size = 15.sp, color = if (danger) p.gold else if (f) p.text else p.accent, maxLines = 1)
            if (!subtitle.isNullOrBlank()) T(subtitle, size = 11.sp, color = p.textFaint, maxLines = 2)
        }
    }
}

@Composable
fun InfoText(text: String) {
    val p = LocalPalette.current
    T(text, size = 12.sp, color = p.textFaint, modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), lineHeight = 1.4.em)
}

@Composable
fun ProvideFocusMemory(memory: FocusMemory, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalFocusMemory provides memory, content = content)
