package com.salahview.tv.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salahview.tv.ui.theme.LocalPalette
import com.salahview.tv.ui.theme.LocalUi

/** Text with the app's typography defaults. */
@Composable
fun T(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 14.sp,
    color: Color = LocalPalette.current.text,
    weight: FontWeight = FontWeight.Normal,
    family: androidx.compose.ui.text.font.FontFamily? = null,
    align: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    lineHeight: TextUnit = TextUnit.Unspecified,
    features: String? = null,
) {
    val ui = LocalUi.current
    BasicText(
        text = text,
        modifier = modifier,
        maxLines = maxLines,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        style = TextStyle(
            color = color,
            fontSize = size,
            fontWeight = weight,
            fontFamily = family ?: ui.uiFont,
            textAlign = align ?: TextAlign.Unspecified,
            letterSpacing = letterSpacing,
            lineHeight = lineHeight,
            fontFeatureSettings = features,
        ),
    )
}

/**
 * Remote-friendly focusable surface: OK/Enter activates, focus shows a gold hairline and a
 * slight lift. No touch assumptions.
 */
@Composable
fun TvSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp),
    focusRequester: FocusRequester? = null,
    selected: Boolean = false,
    padding: Dp = 0.dp,
    onFocus: ((Boolean) -> Unit)? = null,
    content: @Composable (focused: Boolean) -> Unit,
) {
    val p = LocalPalette.current
    val motion = LocalUi.current.motion
    var focused by remember { mutableStateOf(false) }
    val bg by animateColorAsState(
        when {
            focused -> p.text.copy(alpha = 0.12f)
            selected -> p.highlight
            else -> Color.Transparent
        },
        tween(if (motion) 160 else 0), label = "bg",
    )
    val scale by animateFloatAsState(if (focused) 1.02f else 1f, tween(if (motion) 160 else 0), label = "scale")
    Box(
        modifier
            .let { if (focusRequester != null) it.focusRequester(focusRequester) else it }
            .onFocusChanged { focused = it.isFocused; onFocus?.invoke(it.isFocused) }
            .scale(scale)
            .background(bg, shape)
            .border(if (focused) 1.5.dp else 1.dp, if (focused) p.focus else if (selected) p.accent.copy(alpha = 0.4f) else Color.Transparent, shape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(padding),
    ) { content(focused) }
}

/** Primary button used in dialogs and the setup wizard. */
@Composable
fun TvButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    focusRequester: FocusRequester? = null,
) {
    val p = LocalPalette.current
    TvSurface(
        onClick = onClick,
        modifier = modifier.background(if (primary) p.accent.copy(alpha = 0.18f) else p.surface, RoundedCornerShape(22.dp)),
        shape = RoundedCornerShape(22.dp),
        focusRequester = focusRequester,
    ) { f ->
        T(
            label,
            Modifier.padding(horizontal = 22.dp, vertical = 9.dp),
            size = 15.sp,
            weight = FontWeight.Medium,
            color = if (f) p.text else if (primary) p.accent else p.textDim,
        )
    }
}
