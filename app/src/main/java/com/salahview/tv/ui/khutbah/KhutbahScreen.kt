package com.salahview.tv.ui.khutbah

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salahview.core.format.Formats
import com.salahview.core.settings.KhutbahSource
import com.salahview.core.state.DisplayState
import com.salahview.tv.R
import com.salahview.tv.audio.KhutbahState
import com.salahview.tv.ui.Labels
import com.salahview.tv.ui.components.BrandMark
import com.salahview.tv.ui.components.GeometricBackground
import com.salahview.tv.ui.components.T
import com.salahview.tv.ui.theme.LocalPalette
import com.salahview.tv.ui.theme.LocalUi

/**
 * Full-screen "listening" view while a khutbah plays (or loads / failed).
 * OK, BACK or ENTER stop it; LEFT/RIGHT switch to the previous/next source.
 */
@Composable
fun KhutbahScreen(
    state: KhutbahState,
    sources: List<KhutbahSource>,
    display: DisplayState?,
    nowMs: Long,
    onStop: () -> Unit,
    onPlay: (KhutbahSource) -> Unit,
) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    val source = when (state) {
        is KhutbahState.Loading -> state.source
        is KhutbahState.Playing -> state.source
        is KhutbahState.Error -> state.source
        KhutbahState.Idle -> return
    }
    BackHandler(onBack = onStop)
    val focus = remember { FocusRequester() }
    fun step(d: Int) {
        if (sources.size < 2) return
        val i = sources.indexOfFirst { it.id == source.id }
        onPlay(sources[Math.floorMod(i + d, sources.size)])
    }
    val next = if (ui.isRtl) Key.DirectionLeft else Key.DirectionRight
    val prev = if (ui.isRtl) Key.DirectionRight else Key.DirectionLeft
    Box(
        Modifier.fillMaxSize().background(p.bgBottom).focusRequester(focus).focusable().onKeyEvent { e ->
            if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
            when (e.key) {
                Key.DirectionCenter, Key.Enter, Key.NumPadEnter, Key.ButtonSelect -> { onStop(); true }
                next -> { step(1); true }
                prev -> { step(-1); true }
                else -> false
            }
        },
    ) {
        GeometricBackground(p, Offset.Zero, showPattern = true, patternAlpha = 0.05f)
        Column(Modifier.fillMaxSize().padding(horizontal = 56.dp, vertical = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandMark(28.dp)
                Spacer(Modifier.width(12.dp))
                T(stringResource(R.string.kh_title), size = 22.sp, color = p.gold, weight = FontWeight.Normal)
                Spacer(Modifier.weight(1f))
                if (display != null) {
                    T(Formats.clock(display.localNow.toLocalTime(), ui.use24h, ui.numerals), size = 24.sp, color = p.text,
                        family = ui.numberFont, features = "tnum")
                }
            }
            Spacer(Modifier.weight(1f))
            Equalizer(active = state is KhutbahState.Playing && ui.motion)
            Spacer(Modifier.height(26.dp))
            T(source.name, size = 44.sp, weight = FontWeight.Light, color = p.text, maxLines = 1, align = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            val status = when (state) {
                is KhutbahState.Loading -> stringResource(R.string.kh_connecting)
                is KhutbahState.Playing -> stringResource(R.string.kh_playing_for, elapsed((nowMs - state.startedAtMs) / 1000, ui.numerals))
                is KhutbahState.Error -> stringResource(
                    when (state.reason) {
                        KhutbahState.Reason.NOT_AUDIO -> R.string.kh_err_not_audio
                        KhutbahState.Reason.NO_CONNECTION -> R.string.kh_err_connection
                        KhutbahState.Reason.MISSING_FILE -> R.string.kh_err_missing
                        KhutbahState.Reason.FAILED -> R.string.kh_err_failed
                    },
                )
                KhutbahState.Idle -> ""
            }
            T(status, size = 20.sp, color = if (state is KhutbahState.Error) p.gold else p.textDim, align = TextAlign.Center, maxLines = 2)
            Spacer(Modifier.weight(1f))
            if (display != null) {
                val t = display.target
                T(stringResource(R.string.next_prayer) + ":  " + Labels.prayer(t.prayer) + "  " + Labels.time(t.time, display.today.zone, ui),
                    size = 16.sp, color = p.textDim)
                Spacer(Modifier.height(8.dp))
            }
            T(stringResource(if (sources.size > 1) R.string.kh_hint_multi else R.string.kh_hint), size = 13.sp, color = p.textFaint,
                modifier = Modifier.background(p.surface, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 5.dp))
        }
    }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
}

private fun elapsed(seconds: Long, numerals: com.salahview.core.settings.Numerals): String {
    val s = seconds.coerceAtLeast(0)
    val text = if (s >= 3600) "%d:%02d:%02d".format(s / 3600, (s / 60) % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
    return Formats.digits(text, numerals)
}

/** Five gently moving bars (static when motion is reduced or while loading). */
@Composable
private fun Equalizer(active: Boolean) {
    val p = LocalPalette.current
    val still = listOf(0.4f, 0.7f, 1f, 0.7f, 0.4f)
    Row(Modifier.height(56.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
        if (active) {
            val t = rememberInfiniteTransition(label = "eq")
            listOf(700, 900, 600, 1000, 800).forEachIndexed { i, ms ->
                val h by t.animateFloat(0.3f, 1f, infiniteRepeatable(tween(ms), RepeatMode.Reverse), label = "bar$i")
                Bar(h, p.gold.copy(alpha = 0.9f))
            }
        } else {
            still.forEach { Bar(it, p.gold.copy(alpha = 0.45f)) }
        }
    }
}

@Composable
private fun Bar(frac: Float, color: androidx.compose.ui.graphics.Color) =
    Box(Modifier.width(9.dp).height((56 * frac).dp).background(color, RoundedCornerShape(5.dp)))
