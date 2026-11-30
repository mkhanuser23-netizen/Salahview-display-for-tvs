package com.salahview.tv.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.salahview.tv.R

object Fonts {
    /** Latin UI and large numerals. */
    val Outfit = FontFamily(
        Font(R.font.outfit_200, FontWeight.ExtraLight),
        Font(R.font.outfit_300, FontWeight.Light),
        Font(R.font.outfit_400, FontWeight.Normal),
        Font(R.font.outfit_500, FontWeight.Medium),
        Font(R.font.outfit_600, FontWeight.SemiBold),
    )

    /** Arabic UI (includes Latin glyphs and Arabic-Indic digits). */
    val Kufi = FontFamily(
        Font(R.font.kufi_400, FontWeight.Normal),
        Font(R.font.kufi_500, FontWeight.Medium),
        Font(R.font.kufi_700, FontWeight.Bold),
    )

    /** Qur'anic text and large Arabic prayer names. */
    val AmiriQuran = FontFamily(Font(R.font.amiri_quran, FontWeight.Normal))

    /** South Asian (IndoPak) Qur'anic script — DigitalKhatt IndoPak (SIL OFL 1.1). */
    val IndoPakQuran = FontFamily(Font(R.font.indopak_quran, FontWeight.Normal))
}
