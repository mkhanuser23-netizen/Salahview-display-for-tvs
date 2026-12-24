package com.salahview.core.settings

import com.salahview.core.prayer.CalculationMethod
import com.salahview.core.prayer.HighLatitudeRule
import com.salahview.core.prayer.Madhab
import com.salahview.core.prayer.Prayer
import com.salahview.core.prayer.PrayerOffsets
import com.salahview.core.prayer.Shafaq
import kotlinx.serialization.Serializable

/**
 * Complete persisted configuration. Every field has a safe default, so a missing or
 * partially corrupt file always decodes to something usable; [SettingsValidator.sanitize]
 * then clamps every value into its legal range.
 */
@Serializable
data class SalahSettings(
    val schemaVersion: Int = CURRENT_SCHEMA,
    val setupCompleted: Boolean = false,
    val location: LocationSettings = LocationSettings(),
    val prayer: PrayerSettings = PrayerSettings(),
    val iqamah: IqamahSettings = IqamahSettings(),
    val jumuah: JumuahSettings = JumuahSettings(),
    val ramadan: RamadanSettings = RamadanSettings(),
    val eid: EidSettings = EidSettings(),
    val states: StateTimingSettings = StateTimingSettings(),
    val display: DisplaySettings = DisplaySettings(),
    val night: NightSettings = NightSettings(),
    val language: AppLanguage = AppLanguage.ENGLISH,
    val content: ContentSettings = ContentSettings(),
    val audio: AudioSettings = AudioSettings(),
    val weather: WeatherSettings = WeatherSettings(),
    val kiosk: KioskSettings = KioskSettings(),
    val remoteAdmin: RemoteAdminSettings = RemoteAdminSettings(),
    val updates: UpdateSettings = UpdateSettings(),
    val background: BackgroundSettings = BackgroundSettings(),
    val layout: LayoutSettings = LayoutSettings(),
    val extras: ExtrasSettings = ExtrasSettings(),
    val khutbah: KhutbahSettings = KhutbahSettings(),
    /** Short notes from family, sent from the phone panel; each shows until it expires. */
    val messages: List<FamilyMessage> = emptyList(),
) {
    companion object {
        const val CURRENT_SCHEMA = 1
    }
}

@Serializable
data class LocationSettings(
    val city: String = "Abu Dhabi",
    val country: String = "UAE",
    val cityArabic: String = "أبو ظبي",
    val countryArabic: String = "الإمارات",
    val latitude: Double = 24.4539,
    val longitude: Double = 54.3773,
    val timeZoneId: String = "Asia/Dubai",
    /** Follow the Android device's time zone instead of [timeZoneId]. */
    val useDeviceTimeZone: Boolean = false,
)

@Serializable
data class PrayerSettings(
    val method: CalculationMethod = CalculationMethod.DUBAI,
    val madhab: Madhab = Madhab.STANDARD,
    val highLatitudeRule: HighLatitudeRule = HighLatitudeRule.AUTO,
    val shafaq: Shafaq = Shafaq.GENERAL,
    val customFajrAngle: Double = 18.0,
    val customIshaAngle: Double = 17.0,
    /** Custom method only: minutes after Maghrib for Isha (0 = use angle). */
    val customIshaIntervalMinutes: Int = 0,
    /** Administrator corrections in minutes, per prayer. */
    val offsets: PrayerOffsets = PrayerOffsets(),
    /** Days added to the calculated Hijri date to match local moon sighting. */
    val hijriAdjustmentDays: Int = 0,
    /** The Islamic day begins at Maghrib; optionally advance the shown Hijri date then. */
    val hijriAdvanceAtMaghrib: Boolean = false,
    /** Umm al-Qura convention: Isha 120 min after Maghrib during Ramadan. */
    val ummAlQuraRamadanIsha: Boolean = true,
    /** Count down to sunrise (end of Fajr time) after Fajr. */
    val countdownToSunrise: Boolean = true,
)

@Serializable
enum class IqamahMode { OFFSET, FIXED }

@Serializable
data class IqamahRule(
    val mode: IqamahMode = IqamahMode.OFFSET,
    /** Minutes after adhan. Also the fallback if a FIXED time falls before the adhan. */
    val offsetMinutes: Int = 15,
    /** Clock time "HH:mm" for FIXED mode. */
    val fixedTime: String = "",
)

@Serializable
data class IqamahPrayerConfig(
    val rule: IqamahRule = IqamahRule(),
    /** Optional per-weekday overrides, ISO day number 1 (Mon) … 7 (Sun) → rule. */
    val weekdayOverrides: Map<Int, IqamahRule> = emptyMap(),
)

@Serializable
data class IqamahSettings(
    val enabled: Boolean = true,
    val countdownEnabled: Boolean = true,
    val fajr: IqamahPrayerConfig = IqamahPrayerConfig(IqamahRule(offsetMinutes = 20)),
    val dhuhr: IqamahPrayerConfig = IqamahPrayerConfig(IqamahRule(offsetMinutes = 20)),
    val asr: IqamahPrayerConfig = IqamahPrayerConfig(IqamahRule(offsetMinutes = 20)),
    val maghrib: IqamahPrayerConfig = IqamahPrayerConfig(IqamahRule(offsetMinutes = 10)),
    val isha: IqamahPrayerConfig = IqamahPrayerConfig(IqamahRule(offsetMinutes = 20)),
) {
    fun configFor(prayer: Prayer): IqamahPrayerConfig? = when (prayer) {
        Prayer.FAJR -> fajr
        Prayer.DHUHR -> dhuhr
        Prayer.ASR -> asr
        Prayer.MAGHRIB -> maghrib
        Prayer.ISHA -> isha
        Prayer.SUNRISE -> null
    }

    fun withConfig(prayer: Prayer, config: IqamahPrayerConfig): IqamahSettings = when (prayer) {
        Prayer.FAJR -> copy(fajr = config)
        Prayer.DHUHR -> copy(dhuhr = config)
        Prayer.ASR -> copy(asr = config)
        Prayer.MAGHRIB -> copy(maghrib = config)
        Prayer.ISHA -> copy(isha = config)
        Prayer.SUNRISE -> this
    }
}

@Serializable
data class JumuahSettings(
    val enabled: Boolean = true,
    /** One or more congregation times "HH:mm", ascending. */
    val times: List<String> = listOf("12:30", "13:30"),
    /** Minutes each Jumu'ah (khutbah + salah) is considered in progress. */
    val durationMinutes: Int = 40,
)

@Serializable
enum class ModeSwitch { AUTO, ON, OFF }

@Serializable
data class RamadanSettings(
    val mode: ModeSwitch = ModeSwitch.AUTO,
    /** Imsak = Fajr − this many minutes (a precautionary convention; 0 disables). */
    val imsakMinutesBeforeFajr: Int = 10,
    val showFastingProgress: Boolean = true,
)

@Serializable
enum class EidType { FITR, ADHA }

@Serializable
data class EidSettings(
    val enabled: Boolean = true,
    /** Optional manual dates "yyyy-MM-dd". Blank = derive from the (adjusted) Hijri calendar. */
    val fitrDate: String = "",
    val adhaDate: String = "",
    /** Eid prayer time "HH:mm". Blank = sunrise + [prayerMinutesAfterSunrise] (approximate). */
    val fitrPrayerTime: String = "",
    val adhaPrayerTime: String = "",
    val prayerMinutesAfterSunrise: Int = 20,
    val countdownDays: Int = 3,
    val celebrationDays: Int = 1,
    val messageEnglish: String = "Eid Mubarak",
    val messageArabic: String = "عيد مبارك",
)

@Serializable
data class StateTimingSettings(
    /** Minutes before an adhan during which the display enters the pre-prayer state. */
    val prePrayerMinutes: Int = 15,
    /** Minutes the prominent adhan/prayer-time screen remains after the adhan. */
    val adhanDisplayMinutes: Int = 3,
    /** Minutes the congregation is considered in progress after iqamah. */
    val prayerDurationMinutes: Int = 10,
    /** Minutes of the post-prayer state after the congregation. */
    val postPrayerMinutes: Int = 10,
    /** Show the full-screen adhan composition (otherwise only the arch panel changes). */
    val prayerTimeScreen: Boolean = true,
    /** Calm, darker display while the congregation prays. */
    val dimDuringPrayer: Boolean = true,
)

@Serializable
enum class ThemeId { MIDNIGHT_TEAL, DESERT_NIGHT, EMERALD, HIGH_CONTRAST }

@Serializable
enum class ClockStyle { THIN, BOLD }

@Serializable
enum class AnimationLevel { FULL, REDUCED, OFF }

@Serializable
enum class Numerals { WESTERN, ARABIC_INDIC }

@Serializable
data class DisplaySettings(
    val theme: ThemeId = ThemeId.MIDNIGHT_TEAL,
    val use24HourClock: Boolean = true,
    val showSeconds: Boolean = true,
    val clockStyle: ClockStyle = ClockStyle.THIN,
    val animation: AnimationLevel = AnimationLevel.FULL,
    /** 0.3 … 1.0. Applied as window brightness where supported and as a dimming layer. */
    val brightness: Float = 1.0f,
    /** Extra safe margin for TVs that overscan HDMI input, percent of each edge (0–6). */
    val overscanPercent: Int = 0,
    val numerals: Numerals = Numerals.WESTERN,
    /** Small line on the prayer screen explaining how to switch back to normal TV. */
    val showWatchTvHint: Boolean = true,
    /** Show Arabic prayer names alongside English (and vice-versa). */
    val bilingualNames: Boolean = true,
    val burnInProtection: Boolean = true,
    /** Large-text mode: a bigger, simpler main screen (clock, next prayer, five prayer times only). */
    val largeText: Boolean = false,
)

@Serializable
enum class NightStyle {
    /** Darker palette and reduced brightness; all prayer information remains. */
    DIM,
    /** Only clock, next prayer and countdown. */
    MINIMAL,
    /** Black screen with a small drifting clock. Only when explicitly chosen. */
    BLANK,
}

@Serializable
data class NightSettings(
    val enabled: Boolean = true,
    val start: String = "23:00",
    val end: String = "05:00",
    val style: NightStyle = NightStyle.DIM,
    /** Brightness multiplier during night mode (0.15 … 1.0). */
    val brightness: Float = 0.45f,
    /** Leave night mode this many minutes before Fajr. */
    val wakeBeforeFajrMinutes: Int = 30,
)

@Serializable
data class FamilyMessage(
    val id: String,
    val text: String,
    /** Who sent it (optional), e.g. "Ali". */
    val from: String = "",
    val createdAtMs: Long = 0,
    val expiresAtMs: Long = 0,
) {
    fun isActive(nowMs: Long) = nowMs < expiresAtMs

    companion object {
        const val MAX = 5
        const val MAX_TEXT = 200
        const val MAX_FROM = 30
        /** Longest allowed lifetime: one week. */
        const val MAX_HOURS = 24 * 7

        /** Active messages, newest first. */
        fun active(list: List<FamilyMessage>, nowMs: Long) = list.filter { it.isActive(nowMs) }.sortedByDescending { it.createdAtMs }
    }
}

@Serializable
enum class SpokenVoice { AUTO, URDU, ARABIC, ENGLISH }

enum class AppLanguage(val tag: String) { ENGLISH("en"), ARABIC("ar"), URDU("ur") }

@Serializable
data class Announcement(
    val id: String,
    val text: String,
    val textArabic: String = "",
    val enabled: Boolean = true,
    /** Optional inclusive date window "yyyy-MM-dd". */
    val startDate: String = "",
    val endDate: String = "",
)

/** Script used to display Qur'anic text. */
@Serializable
enum class QuranScript {
    /** Madinah (KFGQPC Uthmani) script. */
    UTHMANI,
    /** South Asian (IndoPak) script, as in Qur'ans printed in Pakistan and India. */
    INDOPAK,
}

@Serializable
data class ContentSettings(
    val enabled: Boolean = true,
    val quranScript: QuranScript = QuranScript.UTHMANI,
    val showQuran: Boolean = true,
    val showDua: Boolean = true,
    val showDhikr: Boolean = true,
    val showReminders: Boolean = true,
    val showAnnouncements: Boolean = true,
    val showTranslation: Boolean = true,
    val rotationSeconds: Int = 45,
    val announcements: List<Announcement> = emptyList(),
)

@Serializable
enum class AudioSource { CHIME, CUSTOM_FILE }

@Serializable
data class AudioSettings(
    /** Off by default: sound only plays when the administrator explicitly enables it. */
    val enabled: Boolean = false,
    val source: AudioSource = AudioSource.CHIME,
    val fajr: Boolean = true,
    val dhuhr: Boolean = true,
    val asr: Boolean = true,
    val maghrib: Boolean = true,
    val isha: Boolean = true,
    /** Relative volume 0.05 … 1.0 on top of the TV's media volume. */
    val volume: Float = 0.8f,
    /** Do not play audio while night mode is active. */
    val muteDuringNight: Boolean = true,
    /** Soft chime this many minutes before each iqamah (0 = off). Independent of [enabled]. */
    val iqamahReminderMinutes: Int = 0,
    /** Say the prayer's name aloud at the adhan time (Android text-to-speech). Independent of [enabled]. */
    val spokenNames: Boolean = false,
    /** Which voice to use; AUTO follows the app language. Falls back to English, then silence. */
    val spokenVoice: SpokenVoice = SpokenVoice.AUTO,
) {
    fun playsFor(prayer: Prayer) = when (prayer) {
        Prayer.FAJR -> fajr
        Prayer.DHUHR -> dhuhr
        Prayer.ASR -> asr
        Prayer.MAGHRIB -> maghrib
        Prayer.ISHA -> isha
        Prayer.SUNRISE -> false
    }
}

@Serializable
enum class TemperatureUnit { CELSIUS, FAHRENHEIT }

@Serializable
data class WeatherSettings(
    val enabled: Boolean = true,
    val refreshMinutes: Int = 30,
    val unit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val showHumidity: Boolean = true,
    /** Open-Meteo compatible endpoint. Keyless by default; commercial plans use a different host. */
    val baseUrl: String = "https://api.open-meteo.com",
    /** Optional API key (commercial Open-Meteo). Stored only on this device. */
    val apiKey: String = "",
)

@Serializable
data class KioskSettings(
    val enabled: Boolean = false,
    val autoStartOnBoot: Boolean = true,
    /** Exposes SalahView as a Home app (the owner must still choose it in Android). */
    val offerAsHomeApp: Boolean = false,
    /** Salted SHA-256 of the admin PIN; blank = settings are not PIN-protected. */
    val pinHash: String = "",
    val pinSalt: String = "",
)

@Serializable
enum class BackgroundStyle {
    /** Gradient with the eight-pointed-star lattice (original look). */
    PATTERN,
    /** A drawn scene (mosque, night sky, dunes, arches, dawn), fixed or following the prayer time. */
    SCENE,
    /** The owner's uploaded photos, darkened for readability, optionally rotating. */
    PHOTO,
    /** A plain colour, optionally with the pattern. */
    PLAIN,
}

@Serializable
enum class BackgroundScene {
    BY_PRAYER_TIME, MOSQUE_DUSK, NIGHT_CRESCENT, DUNES, ARCHES, DAWN,
    NIGHT_MOSQUE_WATER, PURPLE_HALO, LANTERN_ARCH, AURORA,
}

@Serializable
enum class ClockPosition { LEFT, CENTER }

@Serializable
enum class NextPrayerStyle { ARCH, GLASS_CARD, GOLD_FRAME, RING, LARGE_TEXT }

@Serializable
enum class PrayerListStyle { STRIP, TABLE, TIMELINE, GRID, ARCADE }

@Serializable
enum class ContentPosition { UNDER_CLOCK, BOTTOM, HIDDEN }

@Serializable
enum class Accent { THEME, GOLD, TEAL, PURPLE, ROSE, GREEN }

/** Ready-made looks; choosing one fills every [LayoutSettings] part and the background. */
@Serializable
enum class LayoutPreset { CLASSIC, FOCUS, MASJID_BOARD, NIGHT_MOSQUE, PURPLE_HALO, GOLDEN_LANTERN, AURORA, CUSTOM }

/** How the prayer screen is composed. Every part can be mixed freely ("Custom"). */
@Serializable
data class LayoutSettings(
    val preset: LayoutPreset = LayoutPreset.CLASSIC,
    val clockPosition: ClockPosition = ClockPosition.LEFT,
    val nextPrayerStyle: NextPrayerStyle = NextPrayerStyle.ARCH,
    val prayerListStyle: PrayerListStyle = PrayerListStyle.STRIP,
    val contentPosition: ContentPosition = ContentPosition.UNDER_CLOCK,
    val accent: Accent = Accent.THEME,
)

object LayoutPresets {
    /**
     * For whole-settings saves (phone panel): a newly chosen preset is applied in full;
     * otherwise, any changed layout part turns the theme into CUSTOM.
     */
    fun reconcile(current: SalahSettings, incoming: SalahSettings): SalahSettings {
        val pr = incoming.layout.preset
        if (pr != current.layout.preset && pr != LayoutPreset.CUSTOM) return apply(incoming, pr)
        val partsChanged = incoming.layout.copy(preset = current.layout.preset) != current.layout
        return if (partsChanged && pr != LayoutPreset.CUSTOM) incoming.copy(layout = incoming.layout.copy(preset = LayoutPreset.CUSTOM)) else incoming
    }

    /** Applies [preset] to [s]: layout parts plus a matching background. CUSTOM changes nothing. */
    fun apply(s: SalahSettings, preset: LayoutPreset): SalahSettings {
        val bg = s.background
        fun scene(sc: BackgroundScene) = bg.copy(style = BackgroundStyle.SCENE, scene = sc)
        val (layout, background) = when (preset) {
            LayoutPreset.CLASSIC -> LayoutSettings() to bg.copy(style = BackgroundStyle.PATTERN)
            LayoutPreset.FOCUS -> LayoutSettings(LayoutPreset.FOCUS, ClockPosition.CENTER, NextPrayerStyle.LARGE_TEXT,
                PrayerListStyle.GRID, ContentPosition.HIDDEN, Accent.GOLD) to bg.copy(style = BackgroundStyle.PATTERN, patternStrength = 0)
            LayoutPreset.MASJID_BOARD -> LayoutSettings(LayoutPreset.MASJID_BOARD, ClockPosition.LEFT, NextPrayerStyle.GLASS_CARD,
                PrayerListStyle.TABLE, ContentPosition.BOTTOM, Accent.GOLD) to bg.copy(style = BackgroundStyle.PATTERN)
            LayoutPreset.NIGHT_MOSQUE -> LayoutSettings(LayoutPreset.NIGHT_MOSQUE, ClockPosition.LEFT, NextPrayerStyle.GLASS_CARD,
                PrayerListStyle.STRIP, ContentPosition.UNDER_CLOCK, Accent.GOLD) to scene(BackgroundScene.NIGHT_MOSQUE_WATER)
            LayoutPreset.PURPLE_HALO -> LayoutSettings(LayoutPreset.PURPLE_HALO, ClockPosition.CENTER, NextPrayerStyle.RING,
                PrayerListStyle.GRID, ContentPosition.BOTTOM, Accent.PURPLE) to scene(BackgroundScene.PURPLE_HALO)
            LayoutPreset.GOLDEN_LANTERN -> LayoutSettings(LayoutPreset.GOLDEN_LANTERN, ClockPosition.LEFT, NextPrayerStyle.GOLD_FRAME,
                PrayerListStyle.STRIP, ContentPosition.UNDER_CLOCK, Accent.GOLD) to scene(BackgroundScene.LANTERN_ARCH)
            LayoutPreset.AURORA -> LayoutSettings(LayoutPreset.AURORA, ClockPosition.LEFT, NextPrayerStyle.GLASS_CARD,
                PrayerListStyle.TIMELINE, ContentPosition.UNDER_CLOCK, Accent.TEAL) to scene(BackgroundScene.AURORA)
            LayoutPreset.CUSTOM -> return s.copy(layout = s.layout.copy(preset = LayoutPreset.CUSTOM))
        }
        return s.copy(layout = layout, background = background)
    }
}

@Serializable
enum class PlainColor { THEME, BLACK, NAVY, GREEN, MAROON }

@Serializable
data class BackgroundSettings(
    val style: BackgroundStyle = BackgroundStyle.PATTERN,
    val scene: BackgroundScene = BackgroundScene.BY_PRAYER_TIME,
    /** 0 = off … 3 = strong (pattern and plain styles). */
    val patternStrength: Int = 1,
    val plainColor: PlainColor = PlainColor.THEME,
    /** How much photos are darkened, 0.35 … 0.85. */
    val photoDim: Float = 0.6f,
    /** Soften photos so text in front stays crisp. */
    val photoSoft: Boolean = true,
    /** Change photo every N minutes (0 = always the first photo). */
    val photoRotateMinutes: Int = 30,
)

/** Self-update for sideloaded installs (Google Play builds update through the store). */
@Serializable
data class UpdateSettings(val autoCheck: Boolean = true)

@Serializable
data class RemoteAdminSettings(
    val enabled: Boolean = false,
    val port: Int = 8080,
    /** 6-digit pairing code shown on the TV and entered on the phone. */
    val pairingCode: String = "",
)


/** 1.4 extras: special-day banners and a second city's prayer times. */
@Serializable
data class ExtrasSettings(
    val specialDays: Boolean = true,
    val secondCity: SecondCity? = null,
)

@Serializable
data class SecondCity(
    val city: String,
    val cityArabic: String = "",
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String,
    val method: com.salahview.core.prayer.CalculationMethod = com.salahview.core.prayer.CalculationMethod.MUSLIM_WORLD_LEAGUE,
    val madhab: com.salahview.core.prayer.Madhab = com.salahview.core.prayer.Madhab.STANDARD,
)


/**
 * 1.5 khutbah player. Sources are added by the owner only (https links or uploaded recordings);
 * nothing is bundled. [selectedId] is the source that "Listen" and Friday auto-play use.
 */
@Serializable
data class KhutbahSettings(
    val sources: List<KhutbahSource> = emptyList(),
    val selectedId: String? = null,
    val autoPlayFriday: Boolean = false,
    /** Local time (HH:mm) on Fridays. */
    val autoPlayTime: String = "12:45",
    val volume: Float = 0.9f,
) {
    val selected: KhutbahSource? get() = sources.firstOrNull { it.id == selectedId } ?: sources.firstOrNull()

    companion object { const val MAX_SOURCES = 8 }
}

@Serializable
data class KhutbahSource(
    val id: String,
    val name: String,
    /** https link (audio file, stream, playlist or podcast feed); null for an uploaded file. */
    val url: String? = null,
) {
    val isUpload: Boolean get() = url == null
}
