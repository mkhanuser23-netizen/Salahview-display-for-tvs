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
import androidx.compose.ui.graphics.drawscope.withTransform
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
            when (bg.scene) {
                BackgroundScene.NIGHT_MOSQUE_WATER -> NightMosqueWater()
                BackgroundScene.PURPLE_HALO -> PurpleHalo()
                BackgroundScene.LANTERN_ARCH -> LanternWarm()
                BackgroundScene.AURORA -> AuroraLake()
                else -> {
                    val look = if (bg.scene == BackgroundScene.BY_PRAYER_TIME) lookForTime(state) else lookFor(bg.scene)
                    Crossfade(look, animationSpec = tween(if (animate) 4000 else 0), label = "scene") { SceneBackground(it) }
                }
            }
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
    else -> NIGHT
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

// --- Illustrated theme backgrounds (1.3.0) ---------------------------------------------

private fun DrawScope.starField(count: Int, maxY: Float, seed: Int) {
    val rnd = Random(seed)
    repeat(count) {
        drawCircle(Color.White.copy(alpha = 0.2f + rnd.nextFloat() * 0.6f), (0.5f + rnd.nextFloat()) * 1.dp.toPx(),
            Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * maxY))
    }
}

/** A detailed mosque: hall, big dome, side domes, four minarets; optional lit windows. */
private fun mosqueFigure(cx: Float, base: Float, sc: Float): Pair<Path, Path> {
    val body = Path()
    val lights = Path()
    body.addRect(Rect(cx - 260 * sc, base - 120 * sc, cx + 260 * sc, base))
    body.addPath(dome(cx, base - 120 * sc, 120 * sc, 190 * sc))
    for (dx in listOf(-170f, 170f)) body.addPath(dome(cx + dx * sc, base - 120 * sc, 55 * sc, 90 * sc))
    listOf(-330f to 470f, 330f to 470f, -230f to 360f, 230f to 360f).forEach { (dx, hgt) ->
        val x = cx + dx * sc
        val w = (if (hgt > 400) 16f else 11f) * sc
        val top = base - hgt * sc
        body.addRect(Rect(x - w, top, x + w, base))
        body.addRect(Rect(x - w * 1.6f, top + 60 * sc, x + w * 1.6f, top + 70 * sc))
        body.moveTo(x - w, top); body.lineTo(x, top - 60 * sc); body.lineTo(x + w, top); body.close()
        var y = top + 90 * sc
        while (y < base - 30 * sc) { lights.addRect(Rect(x - 3 * sc, y, x + 3 * sc, y + 20 * sc)); y += 60 * sc }
    }
    for (i in -6..6) {
        val x = cx + i * 38 * sc
        lights.addRoundRect(androidx.compose.ui.geometry.RoundRect(Rect(x - 11 * sc, base - 62 * sc, x + 11 * sc, base - 10 * sc),
            topLeft = androidx.compose.ui.geometry.CornerRadius(11 * sc), topRight = androidx.compose.ui.geometry.CornerRadius(11 * sc)))
    }
    return body to lights
}

@Composable
private fun NightMosqueWater() {
    Box(Modifier.fillMaxSize().drawWithCache {
        val w = size.width; val h = size.height
        val sky = Brush.verticalGradient(0f to Color(0xFF070B2A), 0.6f to Color(0xFF1B2463), 1f to Color(0xFF3A2F6E))
        val sc = h / 1080f * 0.4f
        val cx = w * 0.8f; val base = h * 0.77f
        val (body, lights) = mosqueFigure(cx, base, sc)
        val glow = Brush.radialGradient(listOf(Color(0x66FFB45A), Color.Transparent), Offset(cx, base - 140 * sc), 360 * sc)
        val left = Brush.horizontalGradient(listOf(Color(0xCC05071A), Color.Transparent), 0f, w * 0.45f)
        val vignette = Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f)), Offset(w / 2, h / 2), w * 0.75f)
        onDrawBehind {
            drawRect(sky); starField(220, h * 0.6f, 11)
            drawRect(glow)
            drawPath(body, Color(0xFF141433)); drawPath(lights, Color(0x99FFC870))
            // reflection in water
            drawRect(Color(0xFF0A0F2E).copy(alpha = 0.9f), Offset(0f, base), Size(w, h - base))
            withTransform({ scale(1f, -0.6f, Offset(cx, base)) }) {
                drawPath(body, Color(0xFF141433).copy(alpha = 0.5f)); drawPath(lights, Color(0x55FFC870))
            }
            for (i in 0 until 10) drawRect(Color(0x22FFC870), Offset(cx - 120 * sc - i * 8, base + 12 + i * 14), Size(240 * sc + i * 16, 2f))
            drawRect(left); drawRect(vignette)
        }
    })
}

@Composable
private fun PurpleHalo() {
    Box(Modifier.fillMaxSize().drawWithCache {
        val w = size.width; val h = size.height
        val sky = Brush.verticalGradient(0f to Color(0xFF0C0620), 0.55f to Color(0xFF2A0F4F), 1f to Color(0xFF4A1A6E))
        val hills = Path().apply {
            moveTo(0f, h * 0.84f); cubicTo(w * 0.15f, h * 0.76f, w * 0.32f, h * 0.89f, w * 0.5f, h * 0.82f)
            cubicTo(w * 0.7f, h * 0.75f, w * 0.85f, h * 0.81f, w, h * 0.8f); lineTo(w, h); lineTo(0f, h); close()
        }
        val sc = h / 1080f * 0.24f
        val skyline = listOf(w * 0.1f, w * 0.9f).map { mosqueFigure(it, h * 0.97f, sc).first }
        val haloC = Offset(w * 0.5f, h * 0.36f)
        val haloR = h * 0.2f
        val halo = Brush.radialGradient(0f to Color.Transparent, 0.78f to Color(0x00B57BFF), 0.9f to Color(0x55B57BFF), 1f to Color.Transparent, center = haloC, radius = haloR * 1.15f)
        val vignette = Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)), Offset(w / 2, h / 2), w * 0.75f)
        onDrawBehind {
            drawRect(sky); starField(150, h * 0.55f, 5)
            drawPath(hills, Color(0x735B2A8A))
            drawCircle(halo, haloR * 1.15f, haloC)
            drawCircle(Color(0x33D9B8FF), haloR, haloC, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
            skyline.forEach { drawPath(it, Color(0x660A0418)) }
            drawRect(vignette)
        }
    })
}

@Composable
private fun LanternWarm() {
    Box(Modifier.fillMaxSize().drawWithCache {
        val w = size.width; val h = size.height
        val bg = Brush.radialGradient(listOf(Color(0xFF2A1E12), Color(0xFF0B0806)), Offset(w * 0.6f, h * 0.4f), w * 0.8f)
        fun lantern(x: Float, y: Float, s: Float): List<Pair<Path, Color>> {
            val body = Path().apply { moveTo(x - 26 * s, y + 20 * s); lineTo(x + 26 * s, y + 20 * s); lineTo(x + 18 * s, y + 110 * s); lineTo(x - 18 * s, y + 110 * s); close() }
            val cap = Path().apply { moveTo(x - 34 * s, y + 20 * s); lineTo(x, y - 20 * s); lineTo(x + 34 * s, y + 20 * s); close() }
            return listOf(body to Color(0xFFFFC870), cap to Color(0xFFC9A25A))
        }
        val s1 = h / 1080f
        val lamps = listOf(Triple(w * 0.021f, h * 0.30f, s1 * 0.6f), Triple(w * 0.979f, h * 0.36f, s1 * 0.6f), Triple(w * 0.021f, h * 0.58f, s1 * 0.45f))
        onDrawBehind {
            drawRect(bg)
            lamps.forEach { (x, y, s) ->
                drawLine(Color(0xFFC9A25A), Offset(x, 0f), Offset(x, y), 2f)
                drawCircle(Brush.radialGradient(listOf(Color(0x66FFB45A), Color.Transparent), Offset(x, y + 60 * s), 140 * s), 140 * s, Offset(x, y + 60 * s))
                lantern(x, y, s).forEach { (p, c) -> drawPath(p, c) }
            }
            // thin gold frame around the screen
            val m = 10.dp.toPx()
            drawRoundRect(Color(0x66C9A25A), Offset(m, m), Size(w - 2 * m, h - 2 * m), androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()),
                style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
        }
    })
}

@Composable
private fun AuroraLake() {
    Box(Modifier.fillMaxSize().drawWithCache {
        val w = size.width; val h = size.height
        val sky = Brush.verticalGradient(0f to Color(0xFF020814), 0.6f to Color(0xFF06213A), 1f to Color(0xFF0B2C3F))
        fun band(y0: Float, amp: Float, thick: Float) = Path().apply {
            moveTo(0f, y0); cubicTo(w * 0.25f, y0 - amp, w * 0.5f, y0 + amp, w * 0.75f, y0 - amp * 0.5f); cubicTo(w * 0.88f, y0 - amp, w * 0.95f, y0, w, y0 - amp * 0.3f)
            lineTo(w, y0 - amp * 0.3f + thick); cubicTo(w * 0.8f, y0 + thick, w * 0.5f, y0 + amp + thick, w * 0.25f, y0 - amp + thick); cubicTo(w * 0.1f, y0 + thick, 0f, y0 + thick, 0f, y0 + thick); close()
        }
        val green = Brush.horizontalGradient(listOf(Color(0x003DFFB0), Color(0x663DFFB0), Color(0x003DFFB0)))
        val violet = Brush.horizontalGradient(listOf(Color(0x008A6BFF), Color(0x668A6BFF), Color(0x008A6BFF)))
        val mountains = Path().apply {
            moveTo(0f, h * 0.72f); lineTo(w * 0.13f, h * 0.56f); lineTo(w * 0.22f, h * 0.66f); lineTo(w * 0.33f, h * 0.52f); lineTo(w * 0.46f, h * 0.7f)
            lineTo(w * 0.58f, h * 0.58f); lineTo(w * 0.7f, h * 0.71f); lineTo(w * 0.82f, h * 0.55f); lineTo(w * 0.93f, h * 0.67f); lineTo(w, h * 0.6f); lineTo(w, h * 0.76f); lineTo(0f, h * 0.76f); close()
        }
        val vignette = Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)), Offset(w / 2, h / 2), w * 0.75f)
        onDrawBehind {
            drawRect(sky); starField(200, h * 0.55f, 21)
            drawPath(band(h * 0.28f, h * 0.12f, h * 0.1f), green)
            drawPath(band(h * 0.18f, h * 0.08f, h * 0.06f), violet)
            drawPath(mountains, Color(0xFF0A1A28))
            drawRect(Color(0xFF06131F), Offset(0f, h * 0.76f), Size(w, h * 0.24f))
            withTransform({ scale(1f, -0.35f, Offset(0f, h * 0.76f)) }) { drawPath(band(h * 0.28f, h * 0.12f, h * 0.1f), green, alpha = 0.35f) }
            drawRect(vignette)
        }
    })
}
