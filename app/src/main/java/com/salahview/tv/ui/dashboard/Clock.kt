package com.salahview.tv.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import com.salahview.core.format.Formats
import com.salahview.core.settings.ClockStyle
import com.salahview.tv.ui.theme.LocalPalette
import com.salahview.tv.ui.theme.LocalUi
import java.time.ZonedDateTime

val TightLines = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both)

/** Large wall clock. Digits are tabular so nothing shifts as seconds change. */
@Composable
fun BigClock(
    now: ZonedDateTime,
    style: ClockStyle,
    showSeconds: Boolean,
    size: TextUnit = 132.sp,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    val t = now.toLocalTime()
    val main = Formats.clock(t, ui.use24h, ui.numerals)
    val weight = if (style == ClockStyle.THIN) FontWeight.ExtraLight else FontWeight.Normal
    // Clock reads left-to-right in both languages.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(modifier, verticalAlignment = Alignment.Bottom) {
            BasicText(
                main,
                style = TextStyle(
                    color = p.text, fontSize = size, fontWeight = weight, fontFamily = ui.numberFont,
                    fontFeatureSettings = "tnum", lineHeight = 0.8.em, lineHeightStyle = TightLines, letterSpacing = (-0.02).em,
                ),
            )
            Column(Modifier.padding(start = 10.dp, bottom = (size.value * 0.02f).dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (!ui.use24h) {
                    BasicText(
                        if (Formats.isPm(t)) (if (ui.isArabic) "م" else "PM") else (if (ui.isArabic) "ص" else "AM"),
                        style = TextStyle(color = p.textDim, fontSize = (size.value * 0.16f).sp, fontFamily = ui.uiFont, fontWeight = FontWeight.Medium),
                    )
                }
                if (showSeconds) {
                    BasicText(
                        Formats.seconds(t, ui.numerals),
                        style = TextStyle(
                            color = p.textFaint, fontSize = (size.value * 0.27f).sp, fontWeight = FontWeight.Light,
                            fontFamily = ui.numberFont, fontFeatureSettings = "tnum", lineHeight = 1.em, lineHeightStyle = TightLines,
                        ),
                    )
                }
            }
        }
    }
}

/** HH:MM:SS countdown with tabular digits. */
@Composable
fun Countdown(text: String, size: TextUnit, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier, weight: FontWeight = FontWeight.Light) {
    val ui = LocalUi.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BasicText(
            text,
            modifier,
            style = TextStyle(
                color = color, fontSize = size, fontWeight = weight, fontFamily = ui.numberFont,
                fontFeatureSettings = "tnum", lineHeight = 1.em, lineHeightStyle = TightLines,
            ),
        )
    }
}
