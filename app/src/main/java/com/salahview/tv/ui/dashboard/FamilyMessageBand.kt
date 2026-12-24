package com.salahview.tv.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salahview.core.settings.FamilyMessage
import com.salahview.tv.R
import com.salahview.tv.ui.components.T
import com.salahview.tv.ui.theme.LocalPalette
import com.salahview.tv.ui.theme.LocalUi

/** The message the dashboard shows now (newest first; several take turns every 12 s), or null. */
internal fun currentFamilyMessage(list: List<FamilyMessage>, nowMs: Long): Pair<FamilyMessage, String?>? {
    val active = FamilyMessage.active(list, nowMs)
    if (active.isEmpty()) return null
    val i = ((nowMs / 12_000) % active.size).toInt()
    return active[i] to if (active.size > 1) "${i + 1}/${active.size}" else null
}

/** A calm gold-framed band: "From Ali · Salaam Nani, coming at 6!". */
@Composable
internal fun FamilyMessageBand(list: List<FamilyMessage>, nowMs: Long, large: Boolean, modifier: Modifier = Modifier) {
    val (m, counter) = currentFamilyMessage(list, nowMs) ?: return
    val p = LocalPalette.current
    val ui = LocalUi.current
    val size: TextUnit = if (large) 26.sp else 20.sp
    Row(
        modifier.fillMaxWidth()
            .background(p.gold.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
            .border(1.5.dp, p.gold.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .padding(horizontal = 18.dp, vertical = if (large) 10.dp else 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        T("✉", size = size, color = p.gold)
        Spacer(Modifier.width(12.dp))
        if (m.from.isNotBlank()) {
            T(stringResource(R.string.msg_from, m.from), size = size, color = p.gold, weight = FontWeight.Medium, maxLines = 1)
            Spacer(Modifier.width(12.dp))
        }
        T(m.text, size = size, color = p.text, maxLines = 1, modifier = Modifier.weight(1f))
        if (counter != null) {
            Spacer(Modifier.width(12.dp))
            T(com.salahview.core.format.Formats.digits(counter, ui.numerals), size = 14.sp, color = p.textFaint)
        }
    }
}
