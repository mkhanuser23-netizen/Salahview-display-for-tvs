package com.salahview.tv.ui.watchtv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.salahview.tv.R
import com.salahview.tv.ui.components.GeometricBackground
import com.salahview.tv.ui.components.StarMark
import com.salahview.tv.ui.components.T
import com.salahview.tv.ui.components.TvButton
import com.salahview.tv.ui.theme.Fonts
import com.salahview.tv.ui.theme.LocalPalette

/*
 * An app on the TV box is not allowed to switch the television's input (Android reserves
 * HDMI-CEC control for the system), so SalahView explains, clearly and in Urdu too, which
 * button on the TV's own remote does it.
 */

private const val URDU_HINT = "ٹی وی دیکھنے کے لیے: سام سنگ ریموٹ پر SOURCE دبائیں، پھر TV"
private const val URDU_TITLE = "ٹی وی دیکھنے کے لیے"
private const val URDU_STEP1 = "سام سنگ ریموٹ پر اوپر دائیں طرف SOURCE بٹن دبائیں (لال بٹن کے ساتھ)"
private const val URDU_STEP2 = "فہرست میں TV منتخب کریں اور درمیان والا بٹن دبائیں"
private const val URDU_BACK = "نماز کی اسکرین پر واپس آنے کے لیے: SOURCE دبائیں اور HDMI منتخب کریں"

/** One discreet line on the prayer screen (can be turned off in Settings → Display). */
@Composable
fun WatchTvHint(modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        T(stringResource(R.string.watch_tv_hint), size = 10.sp, color = p.textFaint, maxLines = 1)
        // In Urdu mode the line above is already Urdu; otherwise add the Urdu version too.
        if (!com.salahview.tv.ui.theme.LocalUi.current.isUrdu) {
            Spacer(Modifier.width(10.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                T(URDU_HINT, size = 10.sp, color = p.textFaint, family = Fonts.Kufi, maxLines = 1)
            }
        }
    }
}

@Composable
fun WatchTvScreen(onBack: () -> Unit) {
    val p = LocalPalette.current
    val ok = remember { FocusRequester() }
    BackHandler(onBack = onBack)
    Box(Modifier.fillMaxSize()) {
        GeometricBackground(p, Offset.Zero, showPattern = true, patternAlpha = 0.035f)
        Row(Modifier.fillMaxSize().padding(horizontal = 54.dp, vertical = 34.dp), verticalAlignment = Alignment.CenterVertically) {
            SamsungRemoteTop(Modifier.size(210.dp, 330.dp))
            Spacer(Modifier.width(44.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    com.salahview.tv.ui.components.BrandMark(24.dp)
                    Spacer(Modifier.width(10.dp))
                    T(stringResource(R.string.watch_tv_title), size = 28.sp, weight = FontWeight.Light)
                }
                Step("1", stringResource(R.string.watch_tv_step1))
                Step("2", stringResource(R.string.watch_tv_step2))
                T(stringResource(R.string.watch_tv_back), size = 14.sp, color = p.textDim, lineHeight = 1.4.em)
                Spacer(Modifier.height(4.dp))
                // Urdu
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(
                        Modifier.fillMaxWidth().background(p.surface, RoundedCornerShape(14.dp)).padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        T(URDU_TITLE, size = 20.sp, family = Fonts.Kufi, color = p.gold)
                        T("١۔ $URDU_STEP1", size = 15.sp, family = Fonts.Kufi, color = p.text, lineHeight = 1.6.em)
                        T("٢۔ $URDU_STEP2", size = 15.sp, family = Fonts.Kufi, color = p.text, lineHeight = 1.6.em)
                        T(URDU_BACK, size = 13.sp, family = Fonts.Kufi, color = p.textDim, lineHeight = 1.6.em)
                    }
                }
                T(stringResource(R.string.watch_tv_tip), size = 12.sp, color = p.textFaint, lineHeight = 1.4.em)
                Spacer(Modifier.height(4.dp))
                TvButton(stringResource(R.string.menu_back), onBack, primary = true, focusRequester = ok)
            }
        }
    }
    LaunchedEffect(Unit) { runCatching { ok.requestFocus() } }
}

@Composable
private fun Step(n: String, text: String) {
    val p = LocalPalette.current
    Row(verticalAlignment = Alignment.Top) {
        Box(Modifier.size(24.dp).background(p.gold.copy(alpha = 0.18f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            T(n, size = 13.sp, color = p.gold, weight = FontWeight.Medium)
        }
        Spacer(Modifier.width(10.dp))
        T(text, size = 17.sp, color = p.text, lineHeight = 1.4.em, modifier = Modifier.weight(1f))
    }
}

/** Simplified top of a Samsung TV remote: red power button and the SOURCE button highlighted. */
@Composable
private fun SamsungRemoteTop(modifier: Modifier) {
    val p = LocalPalette.current
    Box(modifier, contentAlignment = Alignment.TopCenter) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width * 0.62f
            val left = (size.width - w) / 2
            val body = Color(0xFF15191C)
            drawRoundRect(body, Offset(left, 0f), Size(w, size.height), CornerRadius(26.dp.toPx()))
            drawRoundRect(Color(0xFF2A3136), Offset(left, 0f), Size(w, size.height), CornerRadius(26.dp.toPx()), style = Stroke(1.5.dp.toPx()))
            // power button (top left)
            drawCircle(Color(0xFFD8322F), 14.dp.toPx(), Offset(left + w * 0.28f, 34.dp.toPx()))
            // SOURCE button (top right) with glow
            val src = Offset(left + w * 0.72f, 34.dp.toPx())
            drawCircle(p.gold.copy(alpha = 0.22f), 34.dp.toPx(), src)
            drawRoundRect(Color(0xFF2D3438), Offset(src.x - 22.dp.toPx(), src.y - 11.dp.toPx()), Size(44.dp.toPx(), 22.dp.toPx()), CornerRadius(4.dp.toPx()))
            drawRoundRect(p.gold, Offset(src.x - 24.dp.toPx(), src.y - 13.dp.toPx()), Size(48.dp.toPx(), 26.dp.toPx()), CornerRadius(5.dp.toPx()), style = Stroke(2.5.dp.toPx()))
            // number keys
            for (r in 0 until 4) for (c in 0 until 3) {
                val x = left + w * (0.22f + c * 0.28f)
                val y = 118.dp.toPx() + r * 36.dp.toPx()
                drawRoundRect(Color(0xFF252B2F), Offset(x - 15.dp.toPx(), y - 11.dp.toPx()), Size(30.dp.toPx(), 22.dp.toPx()), CornerRadius(4.dp.toPx()))
            }
        }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(72.dp))
            Row(Modifier.fillMaxWidth(0.62f), horizontalArrangement = Arrangement.End) {
                T("↑ SOURCE", size = 16.sp, color = p.gold, weight = FontWeight.Medium, family = Fonts.Outfit, modifier = Modifier.padding(end = 6.dp))
            }
        }
    }
}
