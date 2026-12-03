package com.salahview.tv.ui.setup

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.salahview.core.format.Formats
import com.salahview.core.prayer.CalculationMethod
import com.salahview.core.prayer.Madhab
import com.salahview.core.prayer.Prayer
import com.salahview.core.settings.AppLanguage
import com.salahview.core.settings.SalahSettings
import com.salahview.core.settings.ThemeId
import com.salahview.tv.R
import com.salahview.tv.data.CityPresets
import com.salahview.tv.ui.Labels
import com.salahview.tv.ui.components.GeometricBackground
import com.salahview.tv.ui.components.StarMark
import com.salahview.tv.ui.components.T
import com.salahview.tv.ui.components.TvButton
import com.salahview.tv.ui.components.TvSurface
import com.salahview.tv.ui.settings.FocusMemory
import com.salahview.tv.ui.settings.ProvideFocusMemory
import com.salahview.tv.ui.settings.StepperRow
import com.salahview.tv.ui.settings.madhabLabels
import com.salahview.tv.ui.settings.methodLabels
import com.salahview.tv.ui.settings.themeLabels
import com.salahview.tv.ui.theme.LocalPalette
import com.salahview.tv.ui.theme.LocalUi
import com.salahview.tv.ui.theme.Palette

private const val STEPS = 8

/** First-run setup. Every choice is applied live, so language and theme preview instantly. */
@Composable
fun SetupWizard(settings: SalahSettings, update: ((SalahSettings) -> SalahSettings) -> Unit, onFinish: () -> Unit) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    var step by rememberSaveable { mutableIntStateOf(0) }
    val primary = remember(step) { FocusRequester() }
    BackHandler(enabled = step > 0) { step-- }

    Box(Modifier.fillMaxSize()) {
        GeometricBackground(p, Offset.Zero, showPattern = true, patternAlpha = 0.05f)
        Row(Modifier.fillMaxSize().padding(horizontal = 56.dp, vertical = 40.dp)) {
            // Narrative column
            Column(Modifier.width(330.dp).fillMaxHeight()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    com.salahview.tv.ui.components.BrandMark(40.dp)
                    Spacer(Modifier.width(10.dp))
                    T("SalahView", size = 18.sp, color = p.gold, letterSpacing = 0.1.em)
                }
                Spacer(Modifier.height(30.dp))
                T(stringResource(R.string.wz_step, Formats.digits("${step + 1}", ui.numerals), Formats.digits("$STEPS", ui.numerals)), size = 12.sp, color = p.textFaint)
                Spacer(Modifier.height(8.dp))
                val (title, body) = when (step) {
                    0 -> R.string.wz_welcome_title to R.string.wz_welcome_body
                    1 -> R.string.wz_location_title to R.string.wz_location_body
                    2 -> R.string.wz_method_title to R.string.wz_method_body
                    3 -> R.string.wz_asr_title to R.string.wz_asr_body
                    4 -> R.string.wz_iqamah_title to R.string.wz_iqamah_body
                    5 -> R.string.wz_language_title to null
                    6 -> R.string.wz_theme_title to null
                    else -> R.string.wz_finish_title to R.string.wz_finish_body
                }
                T(stringResource(title), size = 34.sp, weight = FontWeight.Light, lineHeight = 1.2.em)
                if (body != null) {
                    Spacer(Modifier.height(14.dp))
                    T(stringResource(body), size = 15.sp, color = p.textDim, lineHeight = 1.5.em)
                }
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(STEPS) { i ->
                        Box(Modifier.size(if (i == step) 22.dp else 7.dp, 7.dp).background(if (i <= step) p.gold else p.text.copy(alpha = 0.15f), RoundedCornerShape(4.dp)))
                    }
                }
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (step > 0) TvButton(stringResource(R.string.wz_back), { step-- })
                    when (step) {
                        0 -> TvButton(stringResource(R.string.wz_begin), { step++ }, primary = true, focusRequester = primary)
                        STEPS - 1 -> TvButton(stringResource(R.string.wz_start), {
                            update { it.copy(setupCompleted = true) }
                            onFinish()
                        }, primary = true, focusRequester = primary)
                        else -> TvButton(stringResource(R.string.wz_next), { step++ }, primary = true, focusRequester = if (step == 4) primary else null)
                    }
                }
            }
            Spacer(Modifier.width(40.dp))
            // Options column
            Box(Modifier.weight(1f).fillMaxHeight()) {
                when (step) {
                    1 -> OptionList(
                        CityPresets.ALL.map { if (ui.isRtl) "${it.cityArabic} · ${it.countryArabic}" else "${it.city} · ${it.country}" },
                        CityPresets.ALL.indexOfFirst { it.city == settings.location.city && it.latitude == settings.location.latitude },
                    ) { i ->
                        val c = CityPresets.ALL[i]
                        update {
                            it.copy(
                                location = it.location.copy(city = c.city, country = c.country, cityArabic = c.cityArabic, countryArabic = c.countryArabic,
                                    latitude = c.latitude, longitude = c.longitude, timeZoneId = c.zone),
                                prayer = it.prayer.copy(method = c.method ?: it.prayer.method, madhab = c.madhab ?: it.prayer.madhab),
                            )
                        }
                    }
                    2 -> OptionList(methodLabels(), settings.prayer.method.ordinal) { i -> update { it.copy(prayer = it.prayer.copy(method = CalculationMethod.entries[i])) } }
                    3 -> OptionList(madhabLabels(), settings.prayer.madhab.ordinal) { i -> update { it.copy(prayer = it.prayer.copy(madhab = Madhab.entries[i])) } }
                    4 -> IqamahStep(settings, update)
                    5 -> OptionList(listOf(stringResource(R.string.lang_english), stringResource(R.string.lang_arabic), stringResource(R.string.lang_urdu)), settings.language.ordinal) { i ->
                        update { it.copy(language = AppLanguage.entries[i]) }
                    }
                    6 -> ThemeStep(settings, update)
                    7 -> Summary(settings)
                    else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Canvas8(p)
                    }
                }
            }
        }
    }
    LaunchedEffect(step) { if (step == 0 || step == 4 || step == STEPS - 1) runCatching { primary.requestFocus() } }
}

@Composable
private fun OptionList(options: List<String>, selected: Int, onPick: (Int) -> Unit) {
    val p = LocalPalette.current
    val req = remember { FocusRequester() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEachIndexed { i, label ->
            TvSurface(
                onClick = { onPick(i) },
                modifier = Modifier.fillMaxWidth(),
                selected = i == selected,
                focusRequester = if (i == selected.coerceAtLeast(0)) req else null,
            ) { f ->
                Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(9.dp).background(if (i == selected) p.gold else p.text.copy(alpha = 0.15f), CircleShape))
                    Spacer(Modifier.width(14.dp))
                    T(label, size = 16.sp, color = if (f || i == selected) p.text else p.textDim, maxLines = 1)
                }
            }
        }
    }
    LaunchedEffect(Unit) { runCatching { req.requestFocus() } }
}

@Composable
private fun IqamahStep(settings: SalahSettings, update: ((SalahSettings) -> SalahSettings) -> Unit) {
    val ui = LocalUi.current
    val memory = remember { FocusMemory() }
    ProvideFocusMemory(memory) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (prayer in Prayer.SALAH) {
                val cfg = settings.iqamah.configFor(prayer)!!
                StepperRow(
                    "wz-$prayer", Labels.prayer(prayer),
                    stringResource(R.string.minutes_after_adhan, Formats.digits(cfg.rule.offsetMinutes.toString(), ui.numerals)),
                    { update { it.copy(iqamah = it.iqamah.withConfig(prayer, cfg.copy(rule = cfg.rule.copy(offsetMinutes = (cfg.rule.offsetMinutes - 1).coerceAtLeast(0))))) } },
                    { update { it.copy(iqamah = it.iqamah.withConfig(prayer, cfg.copy(rule = cfg.rule.copy(offsetMinutes = (cfg.rule.offsetMinutes + 1).coerceAtMost(90))))) } },
                )
            }
        }
    }
}

@Composable
private fun ThemeStep(settings: SalahSettings, update: ((SalahSettings) -> SalahSettings) -> Unit) {
    val labels = themeLabels()
    val req = remember { FocusRequester() }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ThemeId.entries.forEachIndexed { i, id ->
            val sw = Palette.of(id)
            TvSurface(
                onClick = { update { it.copy(display = it.display.copy(theme = id)) } },
                modifier = Modifier.fillMaxWidth(),
                selected = settings.display.theme == id,
                focusRequester = if (settings.display.theme == id) req else null,
            ) { _ ->
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.border(1.dp, sw.surfaceBorder, RoundedCornerShape(8.dp))) {
                        listOf(sw.bgTop, sw.glow, sw.accent, sw.gold).forEach { Box(Modifier.size(28.dp, 28.dp).background(it)) }
                    }
                    Spacer(Modifier.width(16.dp))
                    T(labels[i], size = 16.sp)
                }
            }
        }
    }
    LaunchedEffect(Unit) { runCatching { req.requestFocus() } }
}

@Composable
private fun Summary(settings: SalahSettings) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    val method = methodLabels()[settings.prayer.method.ordinal]
    val madhab = madhabLabels()[settings.prayer.madhab.ordinal]
    Column(Modifier.fillMaxWidth().background(p.surface, RoundedCornerShape(16.dp)).padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val city = if (ui.isRtl) settings.location.cityArabic.ifBlank { settings.location.city } else settings.location.city
        T(city, size = 24.sp, weight = FontWeight.Light)
        T(method, size = 15.sp, color = p.textDim)
        T(madhab, size = 15.sp, color = p.textDim)
        T(settings.location.timeZoneId, size = 13.sp, color = p.textFaint)
    }
}

@Composable
private fun Canvas8(p: Palette) {
    androidx.compose.foundation.Canvas(Modifier.size(220.dp)) {
        drawPath(com.salahview.tv.ui.components.starPath(center, size.minDimension / 2), p.gold.copy(alpha = 0.85f))
        drawPath(com.salahview.tv.ui.components.starPath(center, size.minDimension / 2 * 0.8f), p.bgTop)
    }
}
