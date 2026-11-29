package com.salahview.tv.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salahview.core.time.TimeText
import com.salahview.tv.R
import com.salahview.tv.ui.components.T
import com.salahview.tv.ui.components.TvButton
import com.salahview.tv.ui.components.TvSurface
import com.salahview.tv.ui.theme.LocalPalette
import com.salahview.tv.ui.theme.LocalUi
import java.time.LocalTime

sealed interface DialogSpec {
    data class Choice(val title: String, val options: List<String>, val selected: Int, val onPick: (Int) -> Unit) : DialogSpec
    data class TextInput(
        val title: String,
        val initial: String,
        val keyboard: KeyboardType = KeyboardType.Text,
        val validate: (String) -> String? = { null },
        val onSave: (String) -> Unit,
    ) : DialogSpec
    data class Time(val title: String, val initial: LocalTime?, val allowClear: Boolean, val onSave: (LocalTime?) -> Unit) : DialogSpec
    data class Pin(val title: String, val onSubmit: (String) -> Boolean) : DialogSpec
    data class Confirm(val title: String, val body: String, val confirmLabel: String, val onConfirm: () -> Unit) : DialogSpec
}

/** Full-screen modal card. Underlying UI is not composed while open, so focus cannot escape. */
@Composable
fun DialogHost(spec: DialogSpec, onDismiss: () -> Unit) {
    val p = LocalPalette.current
    BackHandler(onBack = onDismiss)
    Box(Modifier.fillMaxSize().background(p.bgBottom.copy(alpha = 0.92f)), contentAlignment = Alignment.Center) {
        Column(
            Modifier.width(460.dp).heightIn(max = 470.dp)
                .background(p.bgTop, RoundedCornerShape(20.dp))
                .border(1.dp, p.surfaceBorder, RoundedCornerShape(20.dp))
                .padding(22.dp),
        ) {
            val title = when (spec) {
                is DialogSpec.Choice -> spec.title
                is DialogSpec.TextInput -> spec.title
                is DialogSpec.Time -> spec.title
                is DialogSpec.Pin -> spec.title
                is DialogSpec.Confirm -> spec.title
            }
            T(title, size = 19.sp, color = p.text, weight = FontWeight.Medium)
            Spacer(Modifier.height(14.dp))
            when (spec) {
                is DialogSpec.Choice -> ChoiceBody(spec, onDismiss)
                is DialogSpec.TextInput -> TextBody(spec, onDismiss)
                is DialogSpec.Time -> TimeBody(spec, onDismiss)
                is DialogSpec.Pin -> PinBody(spec, onDismiss)
                is DialogSpec.Confirm -> ConfirmBody(spec, onDismiss)
            }
        }
    }
}

@Composable
private fun ChoiceBody(spec: DialogSpec.Choice, onDismiss: () -> Unit) {
    val p = LocalPalette.current
    val state = rememberLazyListState(initialFirstVisibleItemIndex = (spec.selected - 2).coerceAtLeast(0))
    val selectedReq = remember { FocusRequester() }
    LazyColumn(state = state, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        itemsIndexed(spec.options) { i, label ->
            TvSurface(
                onClick = { spec.onPick(i); onDismiss() },
                modifier = Modifier.fillMaxWidth(),
                selected = i == spec.selected,
                focusRequester = if (i == spec.selected.coerceAtLeast(0)) selectedReq else null,
            ) { f ->
                Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(if (i == spec.selected) p.gold else p.text.copy(alpha = 0.15f), CircleShape))
                    Spacer(Modifier.width(12.dp))
                    T(label, size = 15.sp, color = if (f) p.text else p.textDim, maxLines = 2)
                }
            }
        }
    }
    LaunchedEffect(Unit) { runCatching { selectedReq.requestFocus() } }
}

@Composable
private fun TextBody(spec: DialogSpec.TextInput, onDismiss: () -> Unit) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    var text by remember { mutableStateOf(spec.initial) }
    var error by remember { mutableStateOf<String?>(null) }
    val req = remember { FocusRequester() }
    fun save() {
        val err = spec.validate(text.trim())
        if (err != null) error = err else { spec.onSave(text.trim()); onDismiss() }
    }
    BasicTextField(
        value = text,
        onValueChange = { text = it.take(400); error = null },
        modifier = Modifier.fillMaxWidth().focusRequester(req)
            .background(p.surface, RoundedCornerShape(10.dp))
            .border(1.dp, p.focus, RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        textStyle = TextStyle(color = p.text, fontSize = 17.sp, fontFamily = ui.uiFont),
        cursorBrush = SolidColor(p.gold),
        keyboardOptions = KeyboardOptions(keyboardType = spec.keyboard, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { save() }),
        singleLine = spec.keyboard != KeyboardType.Text,
        maxLines = 4,
    )
    if (error != null) {
        Spacer(Modifier.height(6.dp))
        T(error!!, size = 13.sp, color = p.gold)
    }
    Spacer(Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TvButton(stringResource(R.string.save), ::save, primary = true)
        TvButton(stringResource(R.string.cancel), onDismiss)
    }
    LaunchedEffect(Unit) { runCatching { req.requestFocus() } }
}

@Composable
private fun TimeBody(spec: DialogSpec.Time, onDismiss: () -> Unit) {
    val ui = LocalUi.current
    var hour by remember { mutableIntStateOf(spec.initial?.hour ?: 12) }
    var minute by remember { mutableIntStateOf(spec.initial?.minute ?: 0) }
    val first = remember { FocusRequester() }
    val memory = remember { FocusMemory() }
    ProvideFocusMemory(memory) {
        Column(Modifier.focusRequester(first)) {
            StepperRow("h", stringResource(R.string.unit_h).uppercase(), com.salahview.core.format.Formats.digits("%02d".format(hour), ui.numerals),
                { hour = (hour + 23) % 24 }, { hour = (hour + 1) % 24 })
            StepperRow("m", stringResource(R.string.unit_m).uppercase(), com.salahview.core.format.Formats.digits("%02d".format(minute), ui.numerals),
                { minute = (minute + 59) % 60 }, { minute = (minute + 1) % 60 })
        }
    }
    Spacer(Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TvButton(stringResource(R.string.save), { spec.onSave(LocalTime.of(hour, minute)); onDismiss() }, primary = true)
        if (spec.allowClear) TvButton(stringResource(R.string.not_set), { spec.onSave(null); onDismiss() })
        TvButton(stringResource(R.string.cancel), onDismiss)
    }
    LaunchedEffect(Unit) { memory.key = "h"; runCatching { first.requestFocus() } }
}

@Composable
private fun PinBody(spec: DialogSpec.Pin, onDismiss: () -> Unit) {
    val p = LocalPalette.current
    var pin by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    val firstKey = remember { FocusRequester() }
    fun submit() {
        if (spec.onSubmit(pin)) onDismiss() else { wrong = true; pin = "" }
    }
    fun type(c: Char) { if (pin.length < 8) { pin += c; wrong = false } }
    Column(
        Modifier.onPreviewKeyEvent { e ->
            if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            val digit = when (e.key) {
                Key.Zero, Key.NumPad0 -> '0'; Key.One, Key.NumPad1 -> '1'; Key.Two, Key.NumPad2 -> '2'
                Key.Three, Key.NumPad3 -> '3'; Key.Four, Key.NumPad4 -> '4'; Key.Five, Key.NumPad5 -> '5'
                Key.Six, Key.NumPad6 -> '6'; Key.Seven, Key.NumPad7 -> '7'; Key.Eight, Key.NumPad8 -> '8'
                Key.Nine, Key.NumPad9 -> '9'; else -> null
            }
            if (digit != null) { type(digit); true } else false
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.height(18.dp)) {
            repeat(maxOf(4, pin.length)) { i ->
                Box(Modifier.size(12.dp).background(if (i < pin.length) p.gold else p.text.copy(alpha = 0.15f), CircleShape))
            }
        }
        if (wrong) T(stringResource(R.string.pin_wrong), size = 13.sp, color = p.gold, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(12.dp))
        val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "⌫", "0", "✓")
        for (row in keys.chunked(3)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (k in row) {
                    TvSurface(
                        onClick = {
                            when (k) {
                                "⌫" -> pin = pin.dropLast(1)
                                "✓" -> submit()
                                else -> type(k[0])
                            }
                        },
                        modifier = Modifier.size(64.dp, 46.dp).background(p.surface, RoundedCornerShape(12.dp)),
                        shape = RoundedCornerShape(12.dp),
                        focusRequester = if (k == "1") firstKey else null,
                    ) { f ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            T(k, size = 20.sp, color = if (k == "✓") p.accent else if (f) p.text else p.textDim)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        TvButton(stringResource(R.string.cancel), onDismiss)
    }
    LaunchedEffect(Unit) { runCatching { firstKey.requestFocus() } }
}

@Composable
private fun ConfirmBody(spec: DialogSpec.Confirm, onDismiss: () -> Unit) {
    val p = LocalPalette.current
    val cancel = remember { FocusRequester() }
    T(spec.body, size = 15.sp, color = p.textDim)
    Spacer(Modifier.height(18.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Cancel is focused first so a stray OK press never confirms a destructive action.
        TvButton(stringResource(R.string.cancel), onDismiss, focusRequester = cancel)
        TvButton(spec.confirmLabel, { spec.onConfirm(); onDismiss() }, primary = true)
    }
    LaunchedEffect(Unit) { runCatching { cancel.requestFocus() } }
}

/** Validation helpers shared by settings inputs. */
object Validators {
    fun latitude(s: String): String? = s.toDoubleOrNull()?.takeIf { it in -90.0..90.0 }?.let { null } ?: "−90 … 90"
    fun longitude(s: String): String? = s.toDoubleOrNull()?.takeIf { it in -180.0..180.0 }?.let { null } ?: "−180 … 180"
    fun nonBlank(s: String): String? = if (s.isBlank()) "—" else null
    fun date(s: String): String? = if (s.isBlank() || TimeText.parseDate(s) != null) null else "yyyy-MM-dd"
    fun httpsUrl(s: String): String? = if (com.salahview.core.settings.SettingsValidator.isSafeHttpsUrl(s)) null else "https://…"
}
