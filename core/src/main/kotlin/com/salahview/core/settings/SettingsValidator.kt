package com.salahview.core.settings

import com.salahview.core.hijri.HijriCalendar
import com.salahview.core.prayer.PrayerOffsets
import com.salahview.core.time.TimeText

/** A human-readable validation problem tied to a settings field path. */
data class FieldError(val field: String, val message: String)

/**
 * Validates and repairs settings. [sanitize] never throws and always returns settings
 * that the rest of the app can use without further checks; [validate] reports what an
 * administrator typed wrong so the UI / web panel can reject it before saving.
 */
object SettingsValidator {

    const val MAX_OFFSET_MINUTES = 30
    const val MAX_IQAMAH_OFFSET = 90
    const val MAX_ANNOUNCEMENTS = 30
    const val MAX_TEXT = 400

    fun validate(s: SalahSettings): List<FieldError> {
        val e = mutableListOf<FieldError>()
        with(s.location) {
            if (!latitude.isFinite() || latitude !in -90.0..90.0) e += FieldError("location.latitude", "Latitude must be between -90 and 90")
            if (!longitude.isFinite() || longitude !in -180.0..180.0) e += FieldError("location.longitude", "Longitude must be between -180 and 180")
            if (!useDeviceTimeZone && TimeText.zoneOrNull(timeZoneId) == null) e += FieldError("location.timeZoneId", "Unknown time zone: $timeZoneId")
            if (city.isBlank()) e += FieldError("location.city", "City name is required")
        }
        with(s.prayer) {
            if (customFajrAngle !in 10.0..25.0) e += FieldError("prayer.customFajrAngle", "Fajr angle must be 10–25°")
            if (customIshaAngle !in 10.0..25.0) e += FieldError("prayer.customIshaAngle", "Isha angle must be 10–25°")
            if (customIshaIntervalMinutes !in 0..180) e += FieldError("prayer.customIshaIntervalMinutes", "Isha interval must be 0–180 min")
            if (hijriAdjustmentDays !in -HijriCalendar.MAX_ADJUSTMENT..HijriCalendar.MAX_ADJUSTMENT) {
                e += FieldError("prayer.hijriAdjustmentDays", "Hijri adjustment must be between -3 and +3 days")
            }
            listOf(offsets.fajr, offsets.sunrise, offsets.dhuhr, offsets.asr, offsets.maghrib, offsets.isha).forEach {
                if (it !in -MAX_OFFSET_MINUTES..MAX_OFFSET_MINUTES) e += FieldError("prayer.offsets", "Offsets must be within ±$MAX_OFFSET_MINUTES minutes")
            }
        }
        fun checkRule(path: String, r: IqamahRule) {
            if (r.offsetMinutes !in 0..MAX_IQAMAH_OFFSET) e += FieldError("$path.offsetMinutes", "Iqamah offset must be 0–$MAX_IQAMAH_OFFSET minutes")
            if (r.mode == IqamahMode.FIXED && TimeText.parseHm(r.fixedTime) == null) e += FieldError("$path.fixedTime", "Fixed iqamah needs a time as HH:mm")
        }
        listOf("fajr" to s.iqamah.fajr, "dhuhr" to s.iqamah.dhuhr, "asr" to s.iqamah.asr, "maghrib" to s.iqamah.maghrib, "isha" to s.iqamah.isha)
            .forEach { (name, cfg) ->
                checkRule("iqamah.$name", cfg.rule)
                cfg.weekdayOverrides.forEach { (day, rule) ->
                    if (day !in 1..7) e += FieldError("iqamah.$name.weekdayOverrides", "Weekday must be 1–7")
                    checkRule("iqamah.$name.weekdayOverrides.$day", rule)
                }
            }
        if (s.jumuah.enabled && s.jumuah.times.none { TimeText.parseHm(it) != null }) e += FieldError("jumuah.times", "Add at least one Jumu'ah time (HH:mm)")
        s.jumuah.times.forEach { if (TimeText.parseHm(it) == null) e += FieldError("jumuah.times", "Invalid Jumu'ah time: $it") }
        with(s.eid) {
            if (fitrDate.isNotBlank() && TimeText.parseDate(fitrDate) == null) e += FieldError("eid.fitrDate", "Date must be yyyy-MM-dd")
            if (adhaDate.isNotBlank() && TimeText.parseDate(adhaDate) == null) e += FieldError("eid.adhaDate", "Date must be yyyy-MM-dd")
            if (fitrPrayerTime.isNotBlank() && TimeText.parseHm(fitrPrayerTime) == null) e += FieldError("eid.fitrPrayerTime", "Time must be HH:mm")
            if (adhaPrayerTime.isNotBlank() && TimeText.parseHm(adhaPrayerTime) == null) e += FieldError("eid.adhaPrayerTime", "Time must be HH:mm")
        }
        if (TimeText.parseHm(s.night.start) == null) e += FieldError("night.start", "Time must be HH:mm")
        if (TimeText.parseHm(s.night.end) == null) e += FieldError("night.end", "Time must be HH:mm")
        if (s.weather.baseUrl.isNotBlank() && !isSafeHttpsUrl(s.weather.baseUrl)) e += FieldError("weather.baseUrl", "Weather URL must start with https://")
        if (s.remoteAdmin.port !in 1024..65535) e += FieldError("remoteAdmin.port", "Port must be 1024–65535")
        if (s.content.announcements.size > MAX_ANNOUNCEMENTS) e += FieldError("content.announcements", "At most $MAX_ANNOUNCEMENTS announcements")
        s.content.announcements.forEach {
            if (it.text.isBlank() && it.textArabic.isBlank()) e += FieldError("content.announcements", "Announcement text is empty")
            if (it.text.length > MAX_TEXT || it.textArabic.length > MAX_TEXT) e += FieldError("content.announcements", "Announcement is longer than $MAX_TEXT characters")
        }
        return e
    }

    fun isSafeHttpsUrl(url: String): Boolean = Regex("""^https://[A-Za-z0-9.\-]+(:\d{1,5})?(/[A-Za-z0-9._~\-/]*)?$""").matches(url.trim())

    /** Returns a copy with every value forced into range. Never throws. */
    fun sanitize(s: SalahSettings): SalahSettings {
        val defaults = SalahSettings()
        val loc = s.location.let {
            it.copy(
                city = it.city.trim().take(60).ifBlank { defaults.location.city },
                country = it.country.trim().take(60),
                cityArabic = it.cityArabic.trim().take(60),
                countryArabic = it.countryArabic.trim().take(60),
                latitude = if (it.latitude.isFinite() && it.latitude in -90.0..90.0) it.latitude else defaults.location.latitude,
                longitude = if (it.longitude.isFinite() && it.longitude in -180.0..180.0) it.longitude else defaults.location.longitude,
                timeZoneId = if (TimeText.zoneOrNull(it.timeZoneId) != null) it.timeZoneId.trim() else defaults.location.timeZoneId,
            )
        }
        val pr = s.prayer.let {
            it.copy(
                customFajrAngle = it.customFajrAngle.finiteOr(18.0).coerceIn(10.0, 25.0),
                customIshaAngle = it.customIshaAngle.finiteOr(17.0).coerceIn(10.0, 25.0),
                customIshaIntervalMinutes = it.customIshaIntervalMinutes.coerceIn(0, 180),
                offsets = it.offsets.clamp(MAX_OFFSET_MINUTES),
                hijriAdjustmentDays = it.hijriAdjustmentDays.coerceIn(-HijriCalendar.MAX_ADJUSTMENT, HijriCalendar.MAX_ADJUSTMENT),
            )
        }
        fun rule(r: IqamahRule): IqamahRule {
            val fixed = TimeText.normalizeHm(r.fixedTime)
            return r.copy(
                offsetMinutes = r.offsetMinutes.coerceIn(0, MAX_IQAMAH_OFFSET),
                fixedTime = fixed ?: "",
                // A FIXED rule without a valid time degrades to OFFSET rather than failing.
                mode = if (r.mode == IqamahMode.FIXED && fixed == null) IqamahMode.OFFSET else r.mode,
            )
        }
        fun cfg(c: IqamahPrayerConfig) = IqamahPrayerConfig(
            rule = rule(c.rule),
            weekdayOverrides = c.weekdayOverrides.filterKeys { it in 1..7 }.mapValues { rule(it.value) },
        )
        val iq = s.iqamah.copy(
            fajr = cfg(s.iqamah.fajr), dhuhr = cfg(s.iqamah.dhuhr), asr = cfg(s.iqamah.asr),
            maghrib = cfg(s.iqamah.maghrib), isha = cfg(s.iqamah.isha),
        )
        val jTimes = s.jumuah.times.mapNotNull(TimeText::normalizeHm).distinct().sorted().take(4)
        val ju = s.jumuah.copy(
            times = jTimes,
            enabled = s.jumuah.enabled && jTimes.isNotEmpty(),
            durationMinutes = s.jumuah.durationMinutes.coerceIn(15, 90),
        )
        val ra = s.ramadan.copy(imsakMinutesBeforeFajr = s.ramadan.imsakMinutesBeforeFajr.coerceIn(0, 30))
        val eid = s.eid.copy(
            fitrDate = TimeText.parseDate(s.eid.fitrDate)?.toString() ?: "",
            adhaDate = TimeText.parseDate(s.eid.adhaDate)?.toString() ?: "",
            fitrPrayerTime = TimeText.normalizeHm(s.eid.fitrPrayerTime) ?: "",
            adhaPrayerTime = TimeText.normalizeHm(s.eid.adhaPrayerTime) ?: "",
            prayerMinutesAfterSunrise = s.eid.prayerMinutesAfterSunrise.coerceIn(10, 90),
            countdownDays = s.eid.countdownDays.coerceIn(0, 30),
            celebrationDays = s.eid.celebrationDays.coerceIn(1, 4),
            messageEnglish = s.eid.messageEnglish.trim().take(80),
            messageArabic = s.eid.messageArabic.trim().take(80),
        )
        val st = s.states.copy(
            prePrayerMinutes = s.states.prePrayerMinutes.coerceIn(0, 60),
            adhanDisplayMinutes = s.states.adhanDisplayMinutes.coerceIn(1, 15),
            prayerDurationMinutes = s.states.prayerDurationMinutes.coerceIn(3, 30),
            postPrayerMinutes = s.states.postPrayerMinutes.coerceIn(0, 30),
        )
        val di = s.display.copy(
            brightness = s.display.brightness.finiteOr(1f).coerceIn(0.3f, 1f),
            overscanPercent = s.display.overscanPercent.coerceIn(0, 6),
        )
        val ni = s.night.copy(
            start = TimeText.normalizeHm(s.night.start) ?: defaults.night.start,
            end = TimeText.normalizeHm(s.night.end) ?: defaults.night.end,
            brightness = s.night.brightness.finiteOr(0.45f).coerceIn(0.15f, 1f),
            wakeBeforeFajrMinutes = s.night.wakeBeforeFajrMinutes.coerceIn(0, 120),
        )
        val co = s.content.copy(
            rotationSeconds = s.content.rotationSeconds.coerceIn(15, 600),
            announcements = s.content.announcements
                .filter { it.text.isNotBlank() || it.textArabic.isNotBlank() }
                .distinctBy { it.id }
                .take(MAX_ANNOUNCEMENTS)
                .map {
                    it.copy(
                        id = it.id.filter { ch -> ch.isLetterOrDigit() || ch == '-' }.take(40).ifBlank { "a" + it.text.hashCode().toUInt() },
                        text = it.text.trim().take(MAX_TEXT),
                        textArabic = it.textArabic.trim().take(MAX_TEXT),
                        startDate = TimeText.parseDate(it.startDate)?.toString() ?: "",
                        endDate = TimeText.parseDate(it.endDate)?.toString() ?: "",
                    )
                },
        )
        val bg = s.background.copy(
            patternStrength = s.background.patternStrength.coerceIn(0, 3),
            photoDim = s.background.photoDim.finiteOr(0.6f).coerceIn(0.35f, 0.85f),
            photoRotateMinutes = s.background.photoRotateMinutes.coerceIn(0, 24 * 60),
        )
        val au = s.audio.copy(volume = s.audio.volume.finiteOr(0.8f).coerceIn(0.05f, 1f), iqamahReminderMinutes = s.audio.iqamahReminderMinutes.coerceIn(0, 15))
        val we = s.weather.copy(
            refreshMinutes = s.weather.refreshMinutes.coerceIn(15, 360),
            baseUrl = s.weather.baseUrl.trim().trimEnd('/').let { if (isSafeHttpsUrl(it)) it else defaults.weather.baseUrl },
            apiKey = s.weather.apiKey.trim().filter { it.isLetterOrDigit() || it == '-' || it == '_' }.take(128),
        )
        val ki = s.kiosk.copy(
            pinHash = s.kiosk.pinHash.takeIf { it.matches(Regex("^[0-9a-f]{64}$")) } ?: "",
            pinSalt = if (s.kiosk.pinHash.matches(Regex("^[0-9a-f]{64}$"))) s.kiosk.pinSalt else "",
        )
        val rem = s.remoteAdmin.copy(
            port = s.remoteAdmin.port.takeIf { it in 1024..65535 } ?: 8080,
            pairingCode = s.remoteAdmin.pairingCode.filter(Char::isDigit).take(6).takeIf { it.length == 6 } ?: "",
        )
        val kh = s.khutbah.let { k ->
            val sources = k.sources
                .filter { it.id.matches(Regex("^[a-z0-9]{1,16}$")) && (it.url == null || KhutbahLinks.isAllowedUrl(it.url)) }
                .distinctBy { it.id }
                .take(KhutbahSettings.MAX_SOURCES)
                .map { it.copy(name = it.name.trim().take(60).ifBlank { "Khutbah" }) }
            k.copy(
                sources = sources,
                selectedId = k.selectedId?.takeIf { id -> sources.any { it.id == id } },
                autoPlayTime = k.autoPlayTime.takeIf { TimeText.parseHm(it) != null } ?: "12:45",
                volume = k.volume.finiteOr(0.9f).coerceIn(0.05f, 1f),
            )
        }
        return s.copy(
            khutbah = kh,
            messages = s.messages
                .filter { Regex("^m[0-9a-z]{1,16}$").matches(it.id) && it.text.isNotBlank() }
                .distinctBy { it.id }
                .map { it.copy(text = it.text.trim().take(FamilyMessage.MAX_TEXT), from = it.from.trim().take(FamilyMessage.MAX_FROM)) }
                .sortedByDescending { it.createdAtMs }
                .take(FamilyMessage.MAX),
            schemaVersion = SalahSettings.CURRENT_SCHEMA,
            location = loc, prayer = pr, iqamah = iq, jumuah = ju, ramadan = ra, eid = eid, states = st,
            display = di, night = ni, content = co, audio = au, background = bg, weather = we, kiosk = ki, remoteAdmin = rem,
        )
    }

    private fun Double.finiteOr(d: Double) = if (isFinite()) this else d
    private fun Float.finiteOr(d: Float) = if (isFinite()) this else d

    private fun PrayerOffsets.clamp(m: Int) = PrayerOffsets(
        fajr.coerceIn(-m, m), sunrise.coerceIn(-m, m), dhuhr.coerceIn(-m, m),
        asr.coerceIn(-m, m), maghrib.coerceIn(-m, m), isha.coerceIn(-m, m),
    )
}
