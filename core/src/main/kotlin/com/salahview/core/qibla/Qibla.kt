package com.salahview.core.qibla

import com.salahview.core.prayer.Coordinates
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Great-circle direction and distance to the Ka'bah. */
object Qibla {
    /** Coordinates of the Ka'bah, Masjid al-Haram, Makkah. */
    val KAABA = Coordinates(21.4225241, 39.8261818)
    private const val EARTH_RADIUS_KM = 6371.0088

    /** Initial great-circle bearing from [from] to the Ka'bah, degrees clockwise from true north. */
    fun bearing(from: Coordinates): Double {
        val phi1 = Math.toRadians(from.latitude)
        val phi2 = Math.toRadians(KAABA.latitude)
        val dLambda = Math.toRadians(KAABA.longitude - from.longitude)
        val y = sin(dLambda)
        val x = cos(phi1) * kotlin.math.tan(phi2) - sin(phi1) * cos(dLambda)
        val deg = Math.toDegrees(atan2(y, x))
        return (deg + 360.0) % 360.0
    }

    /** Haversine distance in kilometres. */
    fun distanceKm(from: Coordinates): Double {
        val phi1 = Math.toRadians(from.latitude)
        val phi2 = Math.toRadians(KAABA.latitude)
        val dPhi = phi2 - phi1
        val dLambda = Math.toRadians(KAABA.longitude - from.longitude)
        val a = sin(dPhi / 2).let { it * it } + cos(phi1) * cos(phi2) * sin(dLambda / 2).let { it * it }
        return 2 * EARTH_RADIUS_KM * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }

    /** 16-point compass label index (0 = N, 1 = NNE, … 15 = NNW). */
    fun compassPoint(bearing: Double): Int = (((bearing % 360 + 360) % 360 + 11.25) / 22.5).toInt() % 16

    val COMPASS_EN = listOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
}
