package com.salahview.tv.ui.theme

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.salahview.core.settings.AnimationLevel
import com.salahview.core.settings.AppLanguage
import com.salahview.core.settings.DisplaySettings
import com.salahview.core.settings.Numerals
import java.util.Locale

/** Per-composition UI preferences. */
@Immutable
data class UiPrefs(
    val language: AppLanguage,
    val numerals: Numerals,
    val use24h: Boolean,
    val bilingual: Boolean,
    val animation: AnimationLevel,
) {
    /** Right-to-left, Arabic-script UI (Arabic or Urdu). */
    val isRtl get() = language != AppLanguage.ENGLISH
    val isUrdu get() = language == AppLanguage.URDU
    /** Main UI family for the current language. */
    val uiFont: FontFamily get() = if (isRtl) Fonts.Kufi else Fonts.Outfit
    /** Family for digits (Arabic-Indic digits need the Kufi font). */
    val numberFont: FontFamily get() = if (numerals == Numerals.ARABIC_INDIC) Fonts.Kufi else Fonts.Outfit
    val motion: Boolean get() = animation != AnimationLevel.OFF

    companion object {
        fun from(language: AppLanguage, d: DisplaySettings, nightReducesMotion: Boolean = false) = UiPrefs(
            language = language,
            numerals = d.numerals,
            use24h = d.use24HourClock,
            bilingual = d.bilingualNames,
            animation = if (nightReducesMotion) AnimationLevel.OFF else d.animation,
        )
    }
}

val LocalPalette = staticCompositionLocalOf { Palette.of(com.salahview.core.settings.ThemeId.MIDNIGHT_TEAL) }
val LocalUi = staticCompositionLocalOf {
    UiPrefs(AppLanguage.ENGLISH, Numerals.WESTERN, true, true, AnimationLevel.FULL)
}

/** Design canvas: every screen is laid out on 960 × 540 dp and scaled to the TV. */
const val DESIGN_WIDTH_DP = 960f
const val DESIGN_HEIGHT_DP = 540f

/**
 * Overrides density so the 960×540 design canvas fills the screen exactly, whatever the
 * TV box reports (720p tvdpi, 1080p xhdpi, 4K boxes rendering at 1080p…). Text scale is
 * fixed: the layout is designed for viewing distance, not system font size.
 */
@Composable
fun TvCanvas(content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val base = LocalDensity.current
        val wPx = with(base) { maxWidth.toPx() }
        val hPx = with(base) { maxHeight.toPx() }
        val scale = minOf(wPx / DESIGN_WIDTH_DP, hPx / DESIGN_HEIGHT_DP)
        CompositionLocalProvider(LocalDensity provides Density(scale, 1f)) { content() }
    }
}

/** Applies the chosen app language (independent of the Android system language). */
@Composable
fun Localized(language: AppLanguage, content: @Composable () -> Unit) {
    val base = LocalContext.current
    val config = LocalConfiguration.current
    val localized: Pair<Context, Configuration> = remember(language, base, config) {
        val locale = Locale.forLanguageTag(language.tag)
        val c = Configuration(config).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        base.createConfigurationContext(c) to c
    }
    CompositionLocalProvider(
        LocalContext provides LocalizedContextWrapper(base, localized.first),
        LocalConfiguration provides localized.second,
        LocalLayoutDirection provides if (language != AppLanguage.ENGLISH) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) { content() }
}

/** Keeps the Activity as base context (for window/activity lookups) but serves localized resources. */
private class LocalizedContextWrapper(base: Context, private val localized: Context) : android.content.ContextWrapper(base) {
    override fun getResources(): android.content.res.Resources = localized.resources
    override fun getAssets(): android.content.res.AssetManager = localized.assets
}
