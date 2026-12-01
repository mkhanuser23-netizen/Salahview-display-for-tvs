package com.salahview.tv.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.salahview.core.settings.BackgroundScene
import com.salahview.core.settings.BackgroundSettings
import com.salahview.core.settings.BackgroundStyle
import com.salahview.core.settings.PlainColor
import com.salahview.core.state.DisplayState
import com.salahview.tv.ui.theme.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import kotlin.random.Random

/** The dashboard background chosen in Settings → Background. */
@Composable
fun DashboardBackground(
    bg: BackgroundSettings,
    state: DisplayState,
    palette: Palette,
    drift: Offset,
    night: Boolean,
    photos: List<File>,
    animate: Boolean,
) {
    when (bg.style) {
        BackgroundStyle.PATTERN -> GeometricBackground(palette, drift, showPattern = !night && bg.patternStrength > 0,
            patternAlpha = patternAlpha(bg.patternStrength))
        BackgroundStyle.PLAIN -> PlainBackground(bg, palette, drift, night)
        BackgroundStyle.SCENE -> {
            val look = if (bg.scene == BackgroundScene.BY_PRAYER_TIME) lookForTime(state) else lookFor(bg.scene)
            Crossfade(look, animationSpec = tween(if (animate) 4000 else 0), label = "scene") { SceneBackground(it) }
        }
        BackgroundStyle.PHOTO -> {
            if (photos.isEmpty()) {
                GeometricBackground(palette, drift, showPattern = !night, patternAlpha = patternAlpha(1))
            } else {
                val minutes = state.now.epochSecond / 60
                val idx = if (bg.photoRotateMinutes <= 0) 0 else ((minutes / bg.photoRotateMinutes) % photos.size).toInt()
                val file = photos[idx]
                Crossfade(file, animationSpec = tween(if (animate) 2500 else 0), label = "photo") {
                    PhotoBackground(it, bg.photoSoft, bg.photoDim)
                }
            }
        }
    }
}

fun patternAlpha(strength: Int) = when (strength) { 0 -> 0f; 1 -> 0.055f; 2 -> 0.095f; else -> 0.15f }

@Composable
private fun PlainBackground(bg: BackgroundSettings, palette: Palette, drift: Offset, night: Boolean) {
    val (top, bottom) = when (bg.plainColor) {
        PlainColor.THEME -> palette.bgTop to palette.bgBottom
        PlainColor.BLACK -> Color(0xFF050505) to Color(0xFF000000)
        PlainColor.NAVY -> Color(0xFF0C1A36) to Color(0xFF060D1E)
        PlainColor.GREEN -> Color(0xFF0C2A1C) to Color(0xFF05140D)
        PlainColor.MAROON -> Color(0xFF2E1018) to Color(0xFF16070B)
    }
    val p = palette.copy(bgTop = top, bgBottom = bottom, glow = top)
    GeometricBackground(p, drift, showPattern = !night && bg.patternStrength > 0, patternAlpha = patternAlpha(bg.patternStrength))
}

// --- Drawn scenes (original artwork, no images) ----------------------------------------

enum class Silhouette { MOSQUE, DUNES, ARCHES }

data class SceneLook(
    val skyTop: Color,
    val skyMid: Color,
    val horizon: Color,
    val glow: Color,
    val stars: Float,
    val moon: Boolean,
    val sunGlowX: Float,
    val silhouette: Silhouette,
)

private val NIGHT = SceneLook(Color(0xFF040915), Color(0xFF0A1730), Color(0xFF132848), Color(0x33A9C4FF), 1f, true, 0.82f, Silhouette.MOSQUE)
private val DAWN = SceneLook(Color(0xFF0A1534), Color(0xFF2A3263), Color(0xFF6E4A60), Color(0x55FFB4A0), 0.35f, false, 0.7f, Silhouette.MOSQUE)
private val DAY = SceneLook(Color(0xFF0A1F33), Color(0xFF133A54), Color(0xFF285468), Color(0x33FFF1C8), 0f, false, 0.6f, Silhouette.ARCHES)
private val AFTERNOON = SceneLook(Color(0xFF111C2A), Color(0xFF33301F), Color(0xFF6A4A22), Color(0x55FFC870), 0f, false, 0.25f, Silhouette.DUNES)
private val SUNSET = SceneLook(Color(0xFF120D24), Color(0xFF431C2C), Color(0xFF8A3A22), Color(0x66FF8A4A), 0.15f, false, 0.35f, Silhouette.MOSQUE)
private val DUSK = SceneLook(Color(0xFF0B1330), Color(0xFF291D3E), Color(0xFF5A3838), Color(0x44FFB070), 0.5f, false, 0.7f, Silhouette.MOSQUE)
private val DUNES_NIGHT = SceneLook(Color(0xFF080E1C), Color(0xFF221A28), Color(0xFF4A3424), Color(0x44FFC890), 0.7f, true, 0.2f, Silhouette.DUNES)
private val ARCADE = SceneLook(Color(0xFF061820), Color(0xFF0C2A30), Color(0xFF15403F), Color(0x44E8C880), 0.25f, false, 0.5f, Silhouette.ARCHES)

fun lookFor(scene: BackgroundScene): SceneLook = when (scene) {
    BackgroundScene.MOSQUE_DUSK -> DUSK
    BackgroundScene.NIGHT_CRESCENT -> NIGHT
    BackgroundScene.DUNES -> DUNES_NIGHT
    BackgroundScene.ARCHES -> ARCADE
    BackgroundScene.DAWN -> DAWN
    BackgroundScene.BY_PRAYER_TIME -> NIGHT
}

/** Dawn at Fajr, day until Asr, golden afternoon, sunset at Maghrib, night from Isha. */
fun lookForTime(s: DisplayState): SceneLook {
    val t = s.today.times
    val now: Instant = s.now
    return when {
        now.isBefore(t.fajr) -> NIGHT
        now.isBefore(t.sunrise) -> DAWN
        now.isBefore(t.asr) -> DAY
        now.isBefore(t.maghrib) -> AFTERNOON
        now.isBefore(t.isha) -> SUNSET
        else -> NIGHT
    }
}

@Composable
fun SceneBackground(look: SceneLook, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxSize().drawWithCache {
            val w = size.width
            val h = size.height
            val sky = Brush.verticalGradient(0f to look.skyTop, 0.55f to look.skyMid, 1f to look.horizon)
            val glow = Brush.radialGradient(listOf(look.glow, Color.Transparent), Offset(w * look.sunGlowX, h * 0.92f), w * 0.5f)
            val rnd = Random(7)
            val stars = List((140 * look.stars).toInt()) {
                Triple(Offset(rnd.nextFloat() * w, rnd.nextFloat() * h * 0.6f), (0.5f + rnd.nextFloat()) * 1.dp.toPx(), 0.25f + rnd.nextFloat() * 0.55f)
            }
            val silhouette = silhouettePath(look.silhouette, Size(w, h))
            val silhouetteColor = Color(0xFF02060A).copy(alpha = 0.92f)
            // Darken the area behind the clock and text for readability.
            val readability = Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent), 0f, w * 0.6f)
            val vignette = Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f)), Offset(w / 2, h / 2), w * 0.75f)
            onDrawBehind {
                drawRect(sky)
                drawRect(glow)
                stars.forEach { (o, r, a) -> drawCircle(Color.White.copy(alpha = a), r, o) }
                if (look.moon) drawMoon(Offset(w * 0.56f, h * 0.17f), 17.dp.toPx())
                drawPath(silhouette, if (look.silhouette == Silhouette.ARCHES) silhouetteColor.copy(alpha = 0.6f) else silhouetteColor)
                drawRect(readability)
                drawRect(vignette)
            }
        },
    )
}

private fun DrawScope.drawMoon(c: Offset, r: Float) {
    drawCircle(Brush.radialGradient(listOf(Color(0x33FFF3D0), Color.Transparent), c, r * 4), r * 4, c)
    val p = Path().apply {
        fillType = PathFillType.EvenOdd
        addOval(Rect(c, r))
        addOval(Rect(Offset(c.x + r * 0.45f, c.y - r * 0.15f), r * 0.85f))
    }
    drawPath(p, Color(0xFFF4E6C0))
}

private fun silhouettePath(kind: Silhouette, s: Size): Path {
    val w = s.width
    val h = s.height
    val p = Path()
    when (kind) {
        Silhouette.MOSQUE -> {
            // Kept low (behind the timetable) so it never sits behind text.
            val base = h * 0.95f
            p.addRect(Rect(0f, base, w, h))
            val cx = w * 0.5f
            val hall = h * 0.88f
            p.addRect(Rect(cx - w * 0.11f, hall, cx + w * 0.11f, base))
            p.addPath(dome(cx, hall, w * 0.06f, h * 0.085f))
            for (dx in listOf(-0.085f, 0.085f)) p.addPath(dome(cx + w * dx, hall, w * 0.022f, h * 0.035f))
            for (mx in listOf(cx - w * 0.16f, cx + w * 0.16f)) {
                val mw = w * 0.008f
                p.addRect(Rect(mx - mw, h * 0.79f, mx + mw, base))
                p.addRect(Rect(mx - mw * 1.6f, h * 0.83f, mx + mw * 1.6f, h * 0.84f))
                p.moveTo(mx - mw, h * 0.79f); p.lineTo(mx, h * 0.76f); p.lineTo(mx + mw, h * 0.79f); p.close()
            }
            p.addRect(Rect(0f, h * 0.92f, w * 0.3f, base))
            p.addPath(dome(w * 0.15f, h * 0.92f, w * 0.025f, h * 0.035f))
            p.addRect(Rect(w * 0.72f, h * 0.915f, w, base))
            p.addPath(dome(w * 0.86f, h * 0.915f, w * 0.03f, h * 0.04f))
        }
        Silhouette.DUNES -> {
            p.moveTo(0f, h * 0.84f)
            p.cubicTo(w * 0.25f, h * 0.76f, w * 0.45f, h * 0.9f, w * 0.7f, h * 0.82f)
            p.cubicTo(w * 0.85f, h * 0.77f, w * 0.95f, h * 0.8f, w, h * 0.79f)
            p.lineTo(w, h); p.lineTo(0f, h); p.close()
            // palm silhouette
            val px = w * 0.12f
            p.addRect(Rect(px - w * 0.004f, h * 0.7f, px + w * 0.004f, h * 0.82f))
            for (a in listOf(-1f, -0.5f, 0.5f, 1f)) {
                p.moveTo(px, h * 0.7f)
                p.quadraticTo(px + a * w * 0.03f, h * 0.665f, px + a * w * 0.05f, h * 0.7f + kotlin.math.abs(a) * h * 0.015f)
                p.quadraticTo(px + a * w * 0.03f, h * 0.68f, px, h * 0.705f)
                p.close()
            }
        }
        Silhouette.ARCHES -> {
            // An arcade: dark band with pointed-arch openings.
            p.fillType = PathFillType.EvenOdd
            p.addRect(Rect(0f, h * 0.8f, w, h))
            val n = 9
            val span = w / n
            for (i in 0 until n) {
                val ow = span * 0.64f
                val x0 = i * span + (span - ow) / 2
                p.addPath(archPath(Size(ow, h * 0.16f)).also { it.translate(Offset(x0, h * 0.825f)) })
            }
        }
    }
    return p
}

private fun dome(cx: Float, baseY: Float, rx: Float, height: Float): Path = Path().apply {
    moveTo(cx - rx, baseY)
    cubicTo(cx - rx, baseY - height * 0.75f, cx - rx * 0.3f, baseY - height * 0.92f, cx, baseY - height)
    cubicTo(cx + rx * 0.3f, baseY - height * 0.92f, cx + rx, baseY - height * 0.75f, cx + rx, baseY)
    close()
    // finial
    addRect(Rect(cx - rx * 0.04f, baseY - height * 1.18f, cx + rx * 0.04f, baseY - height * 0.98f))
}

@Composable
private fun PhotoBackground(file: File, soft: Boolean, dim: Float) {
    val bitmap by produceState<ImageBitmap?>(null, file, soft) {
        value = withContext(Dispatchers.IO) { decode(file, if (soft) 480 else 1920) }
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        bitmap?.let {
            Image(
                it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                filterQuality = if (soft) FilterQuality.Low else FilterQuality.Medium,
            )
        }
        Box(
            Modifier.fillMaxSize().drawWithCache {
                val dimBrush = Color.Black.copy(alpha = dim)
                val readability = Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent), 0f, size.width * 0.6f)
                val vignette = Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)), Offset(size.width / 2, size.height / 2), size.width * 0.75f)
                onDrawBehind { drawRect(dimBrush); drawRect(readability); drawRect(vignette) }
            },
        )
    }
}

/** Decodes at roughly [targetWidth] px wide (low widths give a soft-focus look and save memory). */
private fun decode(file: File, targetWidth: Int): ImageBitmap? = try {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= targetWidth) sample *= 2
    BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
} catch (_: Throwable) {
    null
}
