package com.salahview.tv.ui.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.salahview.core.content.ContentItem
import com.salahview.core.content.ContentType
import com.salahview.core.settings.QuranScript
import com.salahview.tv.R
import com.salahview.tv.ui.components.StarMark
import com.salahview.tv.ui.components.T
import com.salahview.tv.ui.theme.Fonts
import com.salahview.tv.ui.theme.LocalPalette
import com.salahview.tv.ui.theme.LocalUi

/**
 * Rotating Qur'an / du'a / dhikr / reminder / announcement. The type label is always
 * shown so scripture is never confused with general notices. Text auto-fits its box.
 */
@Composable
fun ContentPanel(
    item: ContentItem?,
    key: Long,
    showTranslation: Boolean,
    modifier: Modifier = Modifier,
    script: QuranScript = QuranScript.UTHMANI,
) {
    val ui = LocalUi.current
    AnimatedContent(
        targetState = item to key,
        transitionSpec = { fadeIn(tween(if (ui.motion) 900 else 0)) togetherWith fadeOut(tween(if (ui.motion) 600 else 0)) },
        contentKey = { it.first?.id },
        label = "content",
        modifier = modifier,
    ) { (it, _) ->
        if (it != null) ContentBody(it, showTranslation, script)
    }
}

@Composable
private fun ContentBody(item: ContentItem, showTranslation: Boolean, script: QuranScript) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    val (label, labelColor) = when (item.type) {
        ContentType.QURAN -> stringResource(R.string.label_quran) to p.gold
        ContentType.DUA -> stringResource(R.string.label_dua) to p.accent
        ContentType.DHIKR -> stringResource(R.string.label_dhikr) to p.accent
        ContentType.HADITH -> stringResource(R.string.label_hadith) to p.gold
        ContentType.REMINDER -> stringResource(R.string.label_reminder) to p.textDim
        ContentType.ANNOUNCEMENT -> stringResource(R.string.label_announcement) to p.accent
    }
    val reference = if (ui.isRtl && item.referenceArabic.isNotBlank()) item.referenceArabic else item.reference
    val scripture = item.type == ContentType.QURAN || item.type == ContentType.DUA
    val indoPak = scripture && script == QuranScript.INDOPAK && item.arabicIndoPak.isNotBlank()
    val arabicText = if (indoPak) item.arabicIndoPak else item.arabic
    BoxWithConstraints(Modifier.fillMaxSize()) {
    // When space is really short (e.g. Ramadan + Eid strips), show one language only rather than
    // clipped text. Scripture keeps its Arabic; other items keep the UI language.
    val compact = maxHeight < 84.dp
    var showEnglish = item.english.isNotBlank() && (showTranslation || !ui.isRtl || item.arabic.isBlank())
    var showArabic = item.arabic.isNotBlank() && (ui.isRtl || ui.bilingual || !showEnglish)
    if (compact && showArabic && showEnglish) {
        if (ui.isRtl || scripture) showEnglish = false else showArabic = false
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StarMark(labelColor, 7.dp)
            Spacer(Modifier.width(8.dp))
            T(if (ui.isRtl) label else label.uppercase(), size = 11.sp, color = labelColor, weight = FontWeight.Medium,
                letterSpacing = if (ui.isRtl) 0.sp else 0.18.em)
            if (reference.isNotBlank()) {
                Spacer(Modifier.width(10.dp))
                T(reference, size = 12.sp, color = p.textFaint, maxLines = 1)
            }
        }
        if (showArabic) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                BasicText(
                    arabicText,
                    // Room for the ayah ornament, which some Qur'anic fonts draw past the line end.
                    modifier = Modifier.fillMaxWidth().weight(1.2f).padding(end = 14.dp),
                    maxLines = 3,
                    autoSize = TextAutoSize.StepBased(minFontSize = 15.sp, maxFontSize = if (scripture) 27.sp else 30.sp, stepSize = 1.sp),
                    style = TextStyle(
                        color = p.text,
                        fontFamily = when {
                            indoPak -> Fonts.IndoPakQuran
                            scripture -> Fonts.AmiriQuran
                            else -> Fonts.Kufi
                        },
                        textAlign = TextAlign.Start, textDirection = TextDirection.Rtl, lineHeight = 1.55.em,
                    ),
                )
            }
        }
        if (showEnglish) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                BasicText(
                    item.english,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    maxLines = 4,
                    autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = if (showArabic) 16.sp else 22.sp, stepSize = 0.5.sp),
                    style = TextStyle(
                        color = if (showArabic) p.textDim else p.text, fontFamily = Fonts.Outfit, fontWeight = FontWeight.Light,
                        textAlign = TextAlign.Start, textDirection = TextDirection.Ltr, lineHeight = 1.35.em,
                    ),
                )
            }
        }
        if (!showArabic && !showEnglish) Spacer(Modifier.height(1.dp))
    }
    }
}
