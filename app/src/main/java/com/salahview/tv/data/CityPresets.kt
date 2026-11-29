package com.salahview.tv.data

import com.salahview.core.prayer.CalculationMethod
import com.salahview.core.prayer.Madhab

/**
 * Convenience presets so locations can be set with the remote instead of typing
 * coordinates. Coordinates are city centres; for a specific masjid, enter exact
 * coordinates in Settings. Suggested methods are common local conventions — always
 * confirm with your local authority.
 */
data class CityPreset(
    val city: String,
    val country: String,
    val cityArabic: String,
    val countryArabic: String,
    val latitude: Double,
    val longitude: Double,
    val zone: String,
    val method: CalculationMethod? = null,
    val madhab: Madhab? = null,
)

object CityPresets {
    val ALL = listOf(
        CityPreset("Abu Dhabi", "UAE", "أبو ظبي", "الإمارات", 24.4539, 54.3773, "Asia/Dubai", CalculationMethod.DUBAI),
        CityPreset("Dubai", "UAE", "دبي", "الإمارات", 25.2048, 55.2708, "Asia/Dubai", CalculationMethod.DUBAI),
        CityPreset("Sharjah", "UAE", "الشارقة", "الإمارات", 25.3463, 55.4209, "Asia/Dubai", CalculationMethod.DUBAI),
        CityPreset("Al Ain", "UAE", "العين", "الإمارات", 24.2075, 55.7447, "Asia/Dubai", CalculationMethod.DUBAI),
        CityPreset("Ajman", "UAE", "عجمان", "الإمارات", 25.4052, 55.5136, "Asia/Dubai", CalculationMethod.DUBAI),
        CityPreset("Ras Al Khaimah", "UAE", "رأس الخيمة", "الإمارات", 25.8007, 55.9762, "Asia/Dubai", CalculationMethod.DUBAI),
        CityPreset("Fujairah", "UAE", "الفجيرة", "الإمارات", 25.1288, 56.3265, "Asia/Dubai", CalculationMethod.DUBAI),
        CityPreset("Makkah", "Saudi Arabia", "مكة المكرمة", "السعودية", 21.4225, 39.8262, "Asia/Riyadh", CalculationMethod.UMM_AL_QURA),
        CityPreset("Madinah", "Saudi Arabia", "المدينة المنورة", "السعودية", 24.4686, 39.6142, "Asia/Riyadh", CalculationMethod.UMM_AL_QURA),
        CityPreset("Riyadh", "Saudi Arabia", "الرياض", "السعودية", 24.7136, 46.6753, "Asia/Riyadh", CalculationMethod.UMM_AL_QURA),
        CityPreset("Jeddah", "Saudi Arabia", "جدة", "السعودية", 21.4858, 39.1925, "Asia/Riyadh", CalculationMethod.UMM_AL_QURA),
        CityPreset("Doha", "Qatar", "الدوحة", "قطر", 25.2854, 51.5310, "Asia/Qatar", CalculationMethod.QATAR),
        CityPreset("Kuwait City", "Kuwait", "مدينة الكويت", "الكويت", 29.3759, 47.9774, "Asia/Kuwait", CalculationMethod.KUWAIT),
        CityPreset("Manama", "Bahrain", "المنامة", "البحرين", 26.2285, 50.5860, "Asia/Bahrain"),
        CityPreset("Muscat", "Oman", "مسقط", "عُمان", 23.5880, 58.3829, "Asia/Muscat"),
        CityPreset("Cairo", "Egypt", "القاهرة", "مصر", 30.0444, 31.2357, "Africa/Cairo", CalculationMethod.EGYPTIAN),
        CityPreset("Amman", "Jordan", "عمّان", "الأردن", 31.9454, 35.9284, "Asia/Amman"),
        CityPreset("Baghdad", "Iraq", "بغداد", "العراق", 33.3152, 44.3661, "Asia/Baghdad"),
        CityPreset("Istanbul", "Türkiye", "إسطنبول", "تركيا", 41.0082, 28.9784, "Europe/Istanbul", CalculationMethod.TURKEY, Madhab.HANAFI),
        CityPreset("Tehran", "Iran", "طهران", "إيران", 35.6892, 51.3890, "Asia/Tehran", CalculationMethod.TEHRAN),
        CityPreset("Karachi", "Pakistan", "كراتشي", "باكستان", 24.8607, 67.0011, "Asia/Karachi", CalculationMethod.KARACHI, Madhab.HANAFI),
        CityPreset("Lahore", "Pakistan", "لاهور", "باكستان", 31.5204, 74.3587, "Asia/Karachi", CalculationMethod.KARACHI, Madhab.HANAFI),
        CityPreset("Delhi", "India", "دلهي", "الهند", 28.6139, 77.2090, "Asia/Kolkata", CalculationMethod.KARACHI, Madhab.HANAFI),
        CityPreset("Dhaka", "Bangladesh", "دكا", "بنغلاديش", 23.8103, 90.4125, "Asia/Dhaka", CalculationMethod.KARACHI, Madhab.HANAFI),
        CityPreset("Kuala Lumpur", "Malaysia", "كوالالمبور", "ماليزيا", 3.1390, 101.6869, "Asia/Kuala_Lumpur", CalculationMethod.SINGAPORE),
        CityPreset("Singapore", "Singapore", "سنغافورة", "سنغافورة", 1.3521, 103.8198, "Asia/Singapore", CalculationMethod.SINGAPORE),
        CityPreset("Jakarta", "Indonesia", "جاكرتا", "إندونيسيا", -6.2088, 106.8456, "Asia/Jakarta", CalculationMethod.SINGAPORE),
        CityPreset("Casablanca", "Morocco", "الدار البيضاء", "المغرب", 33.5731, -7.5898, "Africa/Casablanca"),
        CityPreset("Lagos", "Nigeria", "لاغوس", "نيجيريا", 6.5244, 3.3792, "Africa/Lagos"),
        CityPreset("Johannesburg", "South Africa", "جوهانسبرغ", "جنوب أفريقيا", -26.2041, 28.0473, "Africa/Johannesburg"),
        CityPreset("London", "UK", "لندن", "المملكة المتحدة", 51.5074, -0.1278, "Europe/London", CalculationMethod.MOON_SIGHTING_COMMITTEE),
        CityPreset("Paris", "France", "باريس", "فرنسا", 48.8566, 2.3522, "Europe/Paris"),
        CityPreset("Berlin", "Germany", "برلين", "ألمانيا", 52.5200, 13.4050, "Europe/Berlin"),
        CityPreset("New York", "USA", "نيويورك", "الولايات المتحدة", 40.7128, -74.0060, "America/New_York", CalculationMethod.NORTH_AMERICA),
        CityPreset("Chicago", "USA", "شيكاغو", "الولايات المتحدة", 41.8781, -87.6298, "America/Chicago", CalculationMethod.NORTH_AMERICA),
        CityPreset("Toronto", "Canada", "تورونتو", "كندا", 43.6532, -79.3832, "America/Toronto", CalculationMethod.NORTH_AMERICA),
        CityPreset("Sydney", "Australia", "سيدني", "أستراليا", -33.8688, 151.2093, "Australia/Sydney"),
    )

    /** Time zones offered in Settings (plus any zone already configured). */
    val ZONES: List<String> = (ALL.map { it.zone } + listOf("UTC", "Europe/Amsterdam", "Europe/Brussels", "Europe/Stockholm",
        "America/Los_Angeles", "America/Denver", "Asia/Tokyo", "Asia/Shanghai", "Australia/Perth", "Pacific/Auckland",
        "Asia/Tashkent", "Asia/Almaty", "Asia/Kabul", "Africa/Nairobi", "Africa/Algiers", "Africa/Tunis", "Africa/Khartoum"))
        .distinct().sorted()
}
