package com.salahview.tv.ui.qibla

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salahview.core.format.Formats
import com.salahview.core.prayer.Coordinates
import com.salahview.core.qibla.Qibla
import com.salahview.core.settings.SalahSettings
import com.salahview.tv.R
import com.salahview.tv.ui.components.GeometricBackground
import com.salahview.tv.ui.components.StarMark
import com.salahview.tv.ui.components.T
import com.salahview.tv.ui.components.starPath
import com.salahview.tv.ui.theme.LocalPalette
import com.salahview.tv.ui.theme.LocalUi
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Qiblah bearing. Android TV boxes have no magnetometer, so by default the compass is
 * drawn north-up with the calculated bearing and a clear explanation. If the device
 * does report a rotation-vector sensor, the dial rotates live.
 */
@Composable
fun QiblaScreen(settings: SalahSettings, onBack: () -> Unit) {
    val p = LocalPalette.current
    val ui = LocalUi.current
    BackHandler(onBack = onBack)
    val coords = Coordinates(settings.location.latitude, settings.location.longitude)
    val bearing = Qibla.bearing(coords)
    val distance = Qibla.distanceKm(coords)
    val heading = rememberDeviceHeading()
    val dialRotation = -(heading ?: 0f)

    Box(Modifier.fillMaxSize()) {
        GeometricBackground(p, Offset.Zero, showPattern = true, patternAlpha = 0.04f)
        Row(Modifier.fillMaxSize().padding(horizontal = 60.dp, vertical = 40.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(360.dp)) {
                val c = center
                val r = size.minDimension / 2f - 8.dp.toPx()
                rotate(dialRotation, c) {
                    drawCircle(p.surfaceBorder, r, c, style = Stroke(1.dp.toPx()))
                    drawCircle(p.surfaceBorder, r * 0.82f, c, style = Stroke(0.6.dp.toPx()))
                    for (deg in 0 until 360 step 5) {
                        val a = Math.toRadians(deg.toDouble() - 90)
                        val len = if (deg % 90 == 0) 16.dp.toPx() else if (deg % 30 == 0) 10.dp.toPx() else 5.dp.toPx()
                        drawLine(
                            if (deg % 90 == 0) p.text else p.textFaint,
                            Offset(c.x + (r - len) * cos(a).toFloat(), c.y + (r - len) * sin(a).toFloat()),
                            Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat()),
                            strokeWidth = if (deg % 90 == 0) 2.dp.toPx() else 1.dp.toPx(),
                        )
                    }
                    // North marker
                    drawPath(starPath(Offset(c.x, c.y - r * 0.68f), 7.dp.toPx()), p.text)
                    // Qiblah needle
                    rotate(bearing.toFloat(), c) {
                        val needle = Path().apply {
                            moveTo(c.x, c.y - r * 0.80f)
                            lineTo(c.x + 9.dp.toPx(), c.y)
                            lineTo(c.x, c.y + 14.dp.toPx())
                            lineTo(c.x - 9.dp.toPx(), c.y)
                            close()
                        }
                        drawPath(needle, p.gold)
                        drawPath(starPath(Offset(c.x, c.y - r * 0.90f), 10.dp.toPx()), p.gold)
                    }
                }
                drawCircle(p.bgTop, 6.dp.toPx(), c)
                drawCircle(p.gold, 3.dp.toPx(), c)
            }
            Spacer(Modifier.width(50.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    com.salahview.tv.ui.components.BrandMark(24.dp)
                    Spacer(Modifier.width(10.dp))
                    T(stringResource(R.string.qibla_title), size = 28.sp, weight = FontWeight.Light)
                }
                T(Formats.digits("%.1f".format(java.util.Locale.ROOT, bearing), ui.numerals) + "°", size = 72.sp, color = p.gold,
                    family = ui.numberFont, weight = FontWeight.ExtraLight)
                T(stringResource(R.string.qibla_bearing) + " · " + Qibla.COMPASS_EN[Qibla.compassPoint(bearing)], size = 16.sp, color = p.textDim)
                T(stringResource(R.string.qibla_distance, Formats.digits(distance.roundToInt().toString(), ui.numerals)), size = 15.sp, color = p.textDim)
                Spacer(Modifier.height(8.dp))
                val place = if (ui.isRtl) settings.location.cityArabic.ifBlank { settings.location.city } else settings.location.city
                T(
                    if (heading != null) stringResource(R.string.qibla_sensor_live)
                    else stringResource(R.string.qibla_no_sensor, place, Formats.digits("${bearing.roundToInt()}°", ui.numerals)),
                    size = 14.sp, color = p.textFaint, lineHeight = 20.sp,
                )
            }
        }
    }
}

/** Device azimuth in degrees if a rotation-vector sensor exists (most TV boxes: null). */
@Composable
private fun rememberDeviceHeading(): Float? {
    val context = LocalContext.current
    var heading by remember { mutableStateOf<Float?>(null) }
    DisposableEffect(Unit) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val listener = object : SensorEventListener {
            private val rot = FloatArray(9)
            private val orient = FloatArray(3)
            override fun onSensorChanged(e: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rot, e.values)
                SensorManager.getOrientation(rot, orient)
                heading = ((Math.toDegrees(orient[0].toDouble()) + 360) % 360).toFloat()
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (sensor != null) sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm?.unregisterListener(listener) }
    }
    return heading
}
