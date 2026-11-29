package com.salahview.core.astronomy

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.round
import kotlin.math.sin

/**
 * Low-level solar astronomy, after Jean Meeus, "Astronomical Algorithms" (2nd ed.).
 *
 * This is the same family of formulas used by the widely deployed Adhan libraries
 * (Batoul Apps) and by PrayTimes.org. SalahView's unit tests cross-validate the full
 * prayer pipeline against the Adhan reference implementation for many cities,
 * methods and dates.
 *
 * All angles are in degrees unless a name says otherwise.
 */
internal object Astronomy {

    fun Double.toRad(): Double = Math.toRadians(this)
    fun Double.toDeg(): Double = Math.toDegrees(this)

    fun normalize(value: Double, max: Double): Double = value - max * floor(value / max)

    fun unwindAngle(angle: Double): Double = normalize(angle, 360.0)

    fun closestAngle(angle: Double): Double =
        if (angle >= -180.0 && angle <= 180.0) angle else angle - 360.0 * round(angle / 360.0)

    /** Julian day for a civil (proleptic Gregorian) date at [hours] UT. Meeus ch. 7. */
    fun julianDay(year: Int, month: Int, day: Int, hours: Double = 0.0): Double {
        val y = if (month > 2) year else year - 1
        val m = if (month > 2) month else month + 12
        val d = day + hours / 24.0
        val a = y / 100
        val b = 2 - a + a / 4
        val i0 = (365.25 * (y + 4716)).toInt()
        val i1 = (30.6001 * (m + 1)).toInt()
        return i0 + i1 + d + b - 1524.5
    }

    fun julianCentury(jd: Double): Double = (jd - 2451545.0) / 36525.0

    /** Geometric mean longitude of the sun (Meeus 25.2). */
    fun meanSolarLongitude(t: Double): Double =
        unwindAngle(280.4664567 + 36000.76983 * t + 0.0003032 * t * t)

    /** Mean longitude of the moon (Meeus p.144). */
    fun meanLunarLongitude(t: Double): Double = unwindAngle(218.3165 + 481267.8813 * t)

    /** Longitude of the ascending node of the moon's mean orbit (Meeus p.144). */
    fun ascendingLunarNodeLongitude(t: Double): Double =
        unwindAngle(125.04452 - 1934.136261 * t + 0.0020708 * t * t + t * t * t / 450000.0)

    /** Mean anomaly of the sun (Meeus 25.3). */
    fun meanSolarAnomaly(t: Double): Double =
        unwindAngle(357.52911 + 35999.05029 * t - 0.0001537 * t * t)

    /** Sun's equation of the centre (Meeus p.164). */
    fun solarEquationOfTheCenter(t: Double, m: Double): Double {
        val mr = m.toRad()
        val term1 = (1.914602 - 0.004817 * t - 0.000014 * t * t) * sin(mr)
        val term2 = (0.019993 - 0.000101 * t) * sin(2 * mr)
        val term3 = 0.000289 * sin(3 * mr)
        return term1 + term2 + term3
    }

    /** Apparent longitude of the sun, corrected for nutation and aberration (Meeus p.164). */
    fun apparentSolarLongitude(t: Double, l0: Double): Double {
        val longitude = l0 + solarEquationOfTheCenter(t, meanSolarAnomaly(t))
        val omega = 125.04 - 1934.136 * t
        val lambda = longitude - 0.00569 - 0.00478 * sin(omega.toRad())
        return unwindAngle(lambda)
    }

    /** Mean obliquity of the ecliptic (Meeus 22.2). */
    fun meanObliquityOfTheEcliptic(t: Double): Double =
        23.439291 - 0.013004167 * t - 0.0000001639 * t * t + 0.0000005036 * t * t * t

    /** Apparent obliquity (Meeus p.165). */
    fun apparentObliquityOfTheEcliptic(t: Double, e0: Double): Double {
        val o = 125.04 - 1934.136 * t
        return e0 + 0.00256 * cos(o.toRad())
    }

    /** Mean sidereal time at Greenwich (Meeus 12.4). */
    fun meanSiderealTime(t: Double): Double {
        val jd = t * 36525 + 2451545.0
        val theta = 280.46061837 + 360.98564736629 * (jd - 2451545) +
            0.000387933 * t * t - t * t * t / 38710000.0
        return unwindAngle(theta)
    }

    fun nutationInLongitude(l0: Double, lp: Double, omega: Double): Double {
        val term1 = (-17.2 / 3600) * sin(omega.toRad())
        val term2 = (1.32 / 3600) * sin(2 * l0.toRad())
        val term3 = (0.23 / 3600) * sin(2 * lp.toRad())
        val term4 = (0.21 / 3600) * sin(2 * omega.toRad())
        return term1 - term2 - term3 + term4
    }

    fun nutationInObliquity(l0: Double, lp: Double, omega: Double): Double {
        val term1 = (9.2 / 3600) * cos(omega.toRad())
        val term2 = (0.57 / 3600) * cos(2 * l0.toRad())
        val term3 = (0.10 / 3600) * cos(2 * lp.toRad())
        val term4 = (0.09 / 3600) * cos(2 * omega.toRad())
        return term1 + term2 + term3 - term4
    }

    /** Altitude of a celestial body (Meeus 13.6). */
    fun altitudeOfCelestialBody(phi: Double, delta: Double, h: Double): Double {
        val term1 = sin(phi.toRad()) * sin(delta.toRad())
        val term2 = cos(phi.toRad()) * cos(delta.toRad()) * cos(h.toRad())
        return asin(term1 + term2).toDeg()
    }

    /** Approximate transit as a fraction of the day (Meeus 15.2). */
    fun approximateTransit(longitude: Double, siderealTime: Double, rightAscension: Double): Double {
        val lw = -longitude
        return normalize((rightAscension + lw - siderealTime) / 360.0, 1.0)
    }

    /** Transit in hours UT, corrected by interpolation (Meeus 15.2). */
    fun correctedTransit(
        m0: Double, longitude: Double, siderealTime: Double,
        ra: Double, raPrev: Double, raNext: Double,
    ): Double {
        val lw = -longitude
        val theta = unwindAngle(siderealTime + 360.985647 * m0)
        val alpha = unwindAngle(interpolateAngles(ra, raPrev, raNext, m0))
        val h = closestAngle(theta - lw - alpha)
        val dm = h / -360.0
        return (m0 + dm) * 24.0
    }

    /**
     * Time (hours UT) at which the sun reaches altitude [h0], before or after transit.
     * Returns NaN if the sun never reaches that altitude on this day (polar regions).
     */
    fun correctedHourAngle(
        m0: Double, h0: Double, latitude: Double, longitude: Double, afterTransit: Boolean,
        siderealTime: Double,
        ra: Double, raPrev: Double, raNext: Double,
        dec: Double, decPrev: Double, decNext: Double,
    ): Double {
        val lw = -longitude
        val term1 = sin(h0.toRad()) - sin(latitude.toRad()) * sin(dec.toRad())
        val term2 = cos(latitude.toRad()) * cos(dec.toRad())
        val ratio = term1 / term2
        if (ratio.isNaN() || ratio < -1.0 || ratio > 1.0) return Double.NaN
        val hourAngle0 = acos(ratio).toDeg()
        val m = if (afterTransit) m0 + hourAngle0 / 360.0 else m0 - hourAngle0 / 360.0
        val theta = unwindAngle(siderealTime + 360.985647 * m)
        val alpha = unwindAngle(interpolateAngles(ra, raPrev, raNext, m))
        val delta = interpolate(dec, decPrev, decNext, m)
        val h = theta - lw - alpha
        val altitude = altitudeOfCelestialBody(latitude, delta, h)
        val term3 = altitude - h0
        val term4 = 360.0 * cos(delta.toRad()) * cos(latitude.toRad()) * sin(h.toRad())
        val dm = term3 / term4
        return (m + dm) * 24.0
    }

    /** Interpolation of a value given equidistant previous and next values (Meeus 3.3). */
    fun interpolate(y2: Double, y1: Double, y3: Double, n: Double): Double {
        val a = y2 - y1
        val b = y3 - y2
        val c = b - a
        return y2 + (n / 2.0) * (a + b + n * c)
    }

    /** Interpolation of an angle, unwinding across 0/360. */
    fun interpolateAngles(y2: Double, y1: Double, y3: Double, n: Double): Double {
        val a = unwindAngle(y2 - y1)
        val b = unwindAngle(y3 - y2)
        val c = b - a
        return y2 + (n / 2.0) * (a + b + n * c)
    }

    @Suppress("unused")
    fun isFinite(v: Double) = !v.isNaN() && !v.isInfinite() && abs(v) < 1e6

    fun atan2Deg(y: Double, x: Double) = atan2(y, x).toDeg()
}

/** Apparent solar coordinates for a Julian day. */
internal class SolarCoordinates(julianDay: Double) {
    val declination: Double
    val rightAscension: Double
    val apparentSiderealTime: Double

    init {
        with(Astronomy) {
            val t = julianCentury(julianDay)
            val l0 = meanSolarLongitude(t)
            val lp = meanLunarLongitude(t)
            val omega = ascendingLunarNodeLongitude(t)
            val lambda = apparentSolarLongitude(t, l0).toRad()
            val theta0 = meanSiderealTime(t)
            val dPsi = nutationInLongitude(l0, lp, omega)
            val dEpsilon = nutationInObliquity(l0, lp, omega)
            val e0 = meanObliquityOfTheEcliptic(t)
            val eApp = apparentObliquityOfTheEcliptic(t, e0).toRad()

            declination = asin(sin(eApp) * sin(lambda)).toDeg()
            rightAscension = unwindAngle(atan2Deg(cos(eApp) * sin(lambda), cos(lambda)))
            apparentSiderealTime = theta0 + ((dPsi * 3600) * cos((e0 + dEpsilon).toRad())) / 3600
        }
    }
}

/**
 * Solar events for one civil date at a location. All returned values are hours
 * after 00:00 UT of that date (may be negative or exceed 24), or NaN if the event
 * does not occur.
 */
internal class SolarTime(year: Int, month: Int, day: Int, private val latitude: Double, private val longitude: Double) {
    private val prev: SolarCoordinates
    val solar: SolarCoordinates
    private val next: SolarCoordinates
    private val approxTransit: Double

    val transit: Double
    val sunrise: Double
    val sunset: Double

    init {
        val jd = Astronomy.julianDay(year, month, day)
        prev = SolarCoordinates(jd - 1)
        solar = SolarCoordinates(jd)
        next = SolarCoordinates(jd + 1)
        approxTransit = Astronomy.approximateTransit(longitude, solar.apparentSiderealTime, solar.rightAscension)
        transit = Astronomy.correctedTransit(
            approxTransit, longitude, solar.apparentSiderealTime,
            solar.rightAscension, prev.rightAscension, next.rightAscension,
        )
        val standardAltitude = -50.0 / 60.0
        sunrise = hourAngle(standardAltitude, afterTransit = false)
        sunset = hourAngle(standardAltitude, afterTransit = true)
    }

    fun hourAngle(angle: Double, afterTransit: Boolean): Double = Astronomy.correctedHourAngle(
        approxTransit, angle, latitude, longitude, afterTransit, solar.apparentSiderealTime,
        solar.rightAscension, prev.rightAscension, next.rightAscension,
        solar.declination, prev.declination, next.declination,
    )

    /** Time when an object's shadow equals [shadowLength] × its height plus its noon shadow (Asr). */
    fun afternoon(shadowLength: Double): Double {
        with(Astronomy) {
            val tangent = abs(latitude - solar.declination)
            val inverse = shadowLength + kotlin.math.tan(tangent.toRad())
            val angle = kotlin.math.atan(1.0 / inverse).toDeg()
            return hourAngle(angle, afterTransit = true)
        }
    }
}
