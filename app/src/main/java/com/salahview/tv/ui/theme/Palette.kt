package com.salahview.tv.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.salahview.core.settings.ThemeId

@Immutable
data class Palette(
    val bgTop: Color,
    val bgBottom: Color,
    val glow: Color,
    val pattern: Color,
    val text: Color,
    val textDim: Color,
    val textFaint: Color,
    val accent: Color,
    val gold: Color,
    val goldSoft: Color,
    val surface: Color,
    val surfaceBorder: Color,
    val highlight: Color,
    val focus: Color,
) {
    /** Replaces the highlight colours with the chosen accent (THEME keeps the theme's own). */
    fun withAccent(a: com.salahview.core.settings.Accent): Palette {
        val (main, soft) = when (a) {
            com.salahview.core.settings.Accent.THEME -> return this
            com.salahview.core.settings.Accent.GOLD -> Color(0xFFF3C97A) to Color(0xFFB0905A)
            com.salahview.core.settings.Accent.TEAL -> Color(0xFF6FE0D2) to Color(0xFF4A9C94)
            com.salahview.core.settings.Accent.PURPLE -> Color(0xFFC9A8FF) to Color(0xFF8E74C8)
            com.salahview.core.settings.Accent.ROSE -> Color(0xFFFFB3C1) to Color(0xFFC27C8C)
            com.salahview.core.settings.Accent.GREEN -> Color(0xFF9BE3A0) to Color(0xFF6A9E6E)
        }
        return copy(gold = main, goldSoft = soft, focus = main)
    }

    companion object {
        fun of(theme: ThemeId): Palette = when (theme) {
            ThemeId.MIDNIGHT_TEAL -> Palette(
                bgTop = Color(0xFF071820), bgBottom = Color(0xFF040C11), glow = Color(0xFF0F3D48),
                pattern = Color(0xFF6FC7BE), text = Color(0xFFEEF3F2), textDim = Color(0xFFA7B9BA),
                textFaint = Color(0xFF6C8486), accent = Color(0xFF63CFC3), gold = Color(0xFFD9B872),
                goldSoft = Color(0xFF9C8450), surface = Color(0x0FFFFFFF), surfaceBorder = Color(0x1FFFFFFF),
                highlight = Color(0x2263CFC3), focus = Color(0xFFD9B872),
            )
            ThemeId.DESERT_NIGHT -> Palette(
                bgTop = Color(0xFF1A140E), bgBottom = Color(0xFF0C0906), glow = Color(0xFF3B2A17),
                pattern = Color(0xFFE6C38A), text = Color(0xFFF5EEE4), textDim = Color(0xFFC2B3A0),
                textFaint = Color(0xFF8A7B69), accent = Color(0xFF7FC8BC), gold = Color(0xFFE8BE78),
                goldSoft = Color(0xFFA2855A), surface = Color(0x10FFF3E0), surfaceBorder = Color(0x22FFE8C8),
                highlight = Color(0x24E8BE78), focus = Color(0xFFE8BE78),
            )
            ThemeId.EMERALD -> Palette(
                bgTop = Color(0xFF061812),
                bgBottom = Color(0xFF030C09), glow = Color(0xFF0E3B2B),
                pattern = Color(0xFF7FD3A8), text = Color(0xFFEEF5F1), textDim = Color(0xFFA6BDB2),
                textFaint = Color(0xFF6A8578), accent = Color(0xFF6CD3A0), gold = Color(0xFFD7B96E),
                goldSoft = Color(0xFF9A8550), surface = Color(0x0FFFFFFF), surfaceBorder = Color(0x1FFFFFFF),
                highlight = Color(0x226CD3A0), focus = Color(0xFFD7B96E),
            )
            ThemeId.HIGH_CONTRAST -> Palette(
                bgTop = Color(0xFF000000), bgBottom = Color(0xFF000000), glow = Color(0xFF101010),
                pattern = Color(0xFFFFFFFF), text = Color(0xFFFFFFFF), textDim = Color(0xFFE0E0E0),
                textFaint = Color(0xFFBDBDBD), accent = Color(0xFFFFD54A), gold = Color(0xFFFFD54A),
                goldSoft = Color(0xFFBFA036), surface = Color(0x1AFFFFFF), surfaceBorder = Color(0x66FFFFFF),
                highlight = Color(0x33FFD54A), focus = Color(0xFFFFD54A),
            )
        }
    }
}
