package com.salahview.core.prayer

import kotlinx.serialization.Serializable

/** Daily times shown on the timetable. [SUNRISE] is an astronomical marker, not a salah. */
@Serializable
enum class Prayer {
    FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA;

    val isSalah: Boolean get() = this != SUNRISE

    companion object {
        /** The five daily salawat, in order. */
        val SALAH: List<Prayer> = listOf(FAJR, DHUHR, ASR, MAGHRIB, ISHA)
    }
}

@Serializable
data class Coordinates(val latitude: Double, val longitude: Double) {
    val isValid: Boolean
        get() = latitude.isFinite() && longitude.isFinite() &&
            latitude in -90.0..90.0 && longitude in -180.0..180.0
}

/** Asr juristic method. Shadow length factor: 1 for the majority, 2 for Hanafi. */
@Serializable
enum class Madhab(val shadowLength: Double) {
    /** Shafi'i, Maliki and Hanbali (and Ja'fari): shadow = 1× object length. */
    STANDARD(1.0),
    /** Hanafi: shadow = 2× object length. */
    HANAFI(2.0),
}

/** How Fajr/Isha are bounded when twilight never fully ends (high latitudes). */
@Serializable
enum class HighLatitudeRule {
    /** Middle of the night above 48° latitude, otherwise middle of the night as a safety bound. */
    AUTO,
    MIDDLE_OF_THE_NIGHT,
    SEVENTH_OF_THE_NIGHT,
    TWILIGHT_ANGLE;

    internal fun resolve(latitude: Double): HighLatitudeRule = when (this) {
        AUTO -> if (latitude > 48.0) SEVENTH_OF_THE_NIGHT else MIDDLE_OF_THE_NIGHT
        else -> this
    }
}

/** Twilight type used by the Moonsighting Committee method for Isha. */
@Serializable
enum class Shafaq { GENERAL, AHMER, ABYAD }

@Serializable
enum class Rounding { NEAREST, UP, NONE }

/** Minute offsets, applied per prayer. */
@Serializable
data class PrayerOffsets(
    val fajr: Int = 0,
    val sunrise: Int = 0,
    val dhuhr: Int = 0,
    val asr: Int = 0,
    val maghrib: Int = 0,
    val isha: Int = 0,
) {
    operator fun get(prayer: Prayer): Int = when (prayer) {
        Prayer.FAJR -> fajr
        Prayer.SUNRISE -> sunrise
        Prayer.DHUHR -> dhuhr
        Prayer.ASR -> asr
        Prayer.MAGHRIB -> maghrib
        Prayer.ISHA -> isha
    }

    fun with(prayer: Prayer, minutes: Int): PrayerOffsets = when (prayer) {
        Prayer.FAJR -> copy(fajr = minutes)
        Prayer.SUNRISE -> copy(sunrise = minutes)
        Prayer.DHUHR -> copy(dhuhr = minutes)
        Prayer.ASR -> copy(asr = minutes)
        Prayer.MAGHRIB -> copy(maghrib = minutes)
        Prayer.ISHA -> copy(isha = minutes)
    }

    operator fun plus(other: PrayerOffsets) = PrayerOffsets(
        fajr + other.fajr, sunrise + other.sunrise, dhuhr + other.dhuhr,
        asr + other.asr, maghrib + other.maghrib, isha + other.isha,
    )
}

/**
 * Well-known calculation conventions. Angles/intervals follow the published parameters
 * of each authority (as also encoded in the Adhan reference library).
 */
@Serializable
enum class CalculationMethod(
    val fajrAngle: Double,
    val ishaAngle: Double,
    /** Fixed minutes after Maghrib for Isha (0 = use [ishaAngle]). */
    val ishaIntervalMinutes: Int = 0,
    val maghribAngle: Double? = null,
    val methodOffsets: PrayerOffsets = PrayerOffsets(),
    val rounding: Rounding = Rounding.NEAREST,
) {
    /** UAE (General Authority of Islamic Affairs & Endowments). Fajr 18.2°, Isha 18.2°. */
    DUBAI(18.2, 18.2, methodOffsets = PrayerOffsets(sunrise = -3, dhuhr = 3, asr = 3, maghrib = 3)),
    MUSLIM_WORLD_LEAGUE(18.0, 17.0, methodOffsets = PrayerOffsets(dhuhr = 1)),
    EGYPTIAN(19.5, 17.5, methodOffsets = PrayerOffsets(dhuhr = 1)),
    KARACHI(18.0, 18.0, methodOffsets = PrayerOffsets(dhuhr = 1)),
    UMM_AL_QURA(18.5, 0.0, ishaIntervalMinutes = 90),
    MOON_SIGHTING_COMMITTEE(18.0, 18.0, methodOffsets = PrayerOffsets(dhuhr = 5, maghrib = 3)),
    NORTH_AMERICA(15.0, 15.0, methodOffsets = PrayerOffsets(dhuhr = 1)),
    KUWAIT(18.0, 17.5),
    QATAR(18.0, 0.0, ishaIntervalMinutes = 90),
    SINGAPORE(20.0, 18.0, methodOffsets = PrayerOffsets(dhuhr = 1), rounding = Rounding.UP),
    TURKEY(18.0, 17.0, methodOffsets = PrayerOffsets(sunrise = -7, dhuhr = 5, asr = 4, maghrib = 7)),
    TEHRAN(17.7, 14.0, maghribAngle = 4.5),
    /** Administrator-supplied angles (see [CalculationParameters.custom]). */
    CUSTOM(18.0, 17.0);
}

/** Fully resolved inputs to the calculator. */
data class CalculationParameters(
    val method: CalculationMethod,
    val fajrAngle: Double = method.fajrAngle,
    val ishaAngle: Double = method.ishaAngle,
    val ishaIntervalMinutes: Int = method.ishaIntervalMinutes,
    val maghribAngle: Double? = method.maghribAngle,
    val madhab: Madhab = Madhab.STANDARD,
    val highLatitudeRule: HighLatitudeRule = HighLatitudeRule.AUTO,
    val shafaq: Shafaq = Shafaq.GENERAL,
    val rounding: Rounding = method.rounding,
    /** Administrator offsets, added on top of [CalculationMethod.methodOffsets]. */
    val offsets: PrayerOffsets = PrayerOffsets(),
) {
    companion object {
        fun custom(
            fajrAngle: Double,
            ishaAngle: Double,
            ishaIntervalMinutes: Int = 0,
            madhab: Madhab = Madhab.STANDARD,
        ) = CalculationParameters(
            method = CalculationMethod.CUSTOM,
            fajrAngle = fajrAngle,
            ishaAngle = ishaAngle,
            ishaIntervalMinutes = ishaIntervalMinutes,
            maghribAngle = null,
            madhab = madhab,
        )
    }
}
