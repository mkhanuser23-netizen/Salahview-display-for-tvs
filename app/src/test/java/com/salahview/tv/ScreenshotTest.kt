package com.salahview.tv

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.salahview.core.content.ContentContext
import com.salahview.core.content.ContentPack
import com.salahview.core.content.ContentRotator
import com.salahview.core.content.ContentType
import com.salahview.core.schedule.ScheduleEngine
import com.salahview.core.settings.AppLanguage
import com.salahview.core.settings.ModeSwitch
import com.salahview.core.settings.NightStyle
import com.salahview.core.settings.SalahSettings
import com.salahview.core.state.Overrides
import com.salahview.core.state.PrayerStateEngine
import com.salahview.core.weather.WeatherCondition
import com.salahview.core.weather.WeatherSnapshot
import com.salahview.core.weather.WeatherView
import com.salahview.tv.ui.Frame
import com.salahview.tv.ui.ThemeScope
import com.salahview.tv.ui.dashboard.Dashboard
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.ZoneId

/**
 * Renders real screens at TV resolutions:
 *   1920×1080 → qualifiers w960dp-h540dp-xhdpi   (density 2.0)
 *   1280×720  → qualifiers w960dp-h540dp-tvdpi   (density 1.33)
 * PNGs are written to app/build/screenshots/ for visual review.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-xhdpi")
class ScreenshotTest {
    @get:Rule val compose = createComposeRule()

    private val zone = ZoneId.of("Asia/Dubai")
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val pack by lazy { ctx.assets.open("content/content_pack.json").bufferedReader().use { ContentPack.parse(it.readText()) } }
    private val weather = WeatherView(
        WeatherSnapshot(27.4, 55, WeatherCondition.PARTLY_CLOUDY, true, "06:41", "17:33", System.currentTimeMillis(), 24.4539, 54.3773),
        stale = false, lastAttemptFailed = false,
    )

    private fun frame(settings: SalahSettings, date: LocalDate, h: Int, m: Int, sec: Int = 18, overrides: Overrides = Overrides(), contentId: String? = null): Frame {
        val engine = ScheduleEngine(settings, zone)
        val now = date.atTime(h, m, sec).atZone(zone).toInstant()
        val state = PrayerStateEngine(engine).evaluate(now, overrides)
        val items = ContentRotator.playlist(pack, settings.content, setOf(ContentContext.GENERAL), date)
        val item = contentId?.let { id -> pack.items.first { it.id == id } } ?: items.first { it.type == ContentType.QURAN }
        return Frame(state, item, 1, null)
    }

    private fun shot(name: String, settings: SalahSettings, frame: Frame, weatherView: WeatherView? = weather, photos: List<java.io.File> = emptyList()) {
        compose.setContent { ThemeScope(settings, frame.state.isNight) { Dashboard(frame, settings, weatherView, null, photos = photos) } }
        compose.onRoot().captureRoboImage("build/screenshots/$name.png")
    }

    @Composable
    private fun Screen(settings: SalahSettings, frame: Frame, w: WeatherView?) {
        ThemeScope(settings, frame.state.isNight) { Dashboard(frame, settings, w, null) }
    }

    private val base = SalahSettings(setupCompleted = true)
    private val sunday = LocalDate.of(2026, 11, 29)

    @Test fun dashboard_1080p_normal() = shot("01_dashboard_1080p", base, frame(base, sunday, 16, 42, contentId = "q13-28"))

    @Config(qualifiers = "w960dp-h540dp-land-tvdpi")
    @Test fun dashboard_720p_normal() = shot("02_dashboard_720p", base, frame(base, sunday, 16, 42, contentId = "q13-28"))

    @Test fun dashboard_prePrayer() = shot("03_pre_prayer", base, frame(base, sunday, 17, 25, contentId = "q2-45"))

    private fun localOf(i: java.time.Instant) = i.atZone(zone).toLocalTime()
    private fun at(t: java.time.LocalTime, plusSec: Long) = t.plusSeconds(plusSec)
    private val maghrib get() = ScheduleEngine(base, zone).day(sunday).event(com.salahview.core.prayer.Prayer.MAGHRIB)!!

    @Test fun dashboard_prayerTime() { val t = at(localOf(maghrib.adhan), 40); shot("04_prayer_time_maghrib", base, frame(base, sunday, t.hour, t.minute, t.second)) }

    @Test fun dashboard_iqamahCountdown() { val t = at(localOf(maghrib.adhan), 5 * 60 + 12); shot("05_iqamah_countdown", base, frame(base, sunday, t.hour, t.minute, t.second, contentId = "dh1")) }

    @Test fun dashboard_inPrayer() { val t = at(localOf(maghrib.iqamah!!), 90); shot("06_in_prayer", base, frame(base, sunday, t.hour, t.minute, t.second)) }

    @Test fun dashboard_friday() = shot("07_friday_jumuah", base, frame(base, LocalDate.of(2026, 12, 4), 11, 5, contentId = "q62-9"))

    @Test fun dashboard_ramadan() = shot("08_ramadan_fasting", base, frame(base, LocalDate.of(2027, 2, 15), 14, 2, contentId = "q2-183"))

    @Test fun dashboard_eid() = shot("09_eid_countdown", base, frame(base, LocalDate.of(2027, 3, 7), 20, 15))

    private val arabic = base.copy(language = AppLanguage.ARABIC)

    @Test fun dashboard_arabic_1080p() = shot("10_arabic_rtl_1080p", arabic, frame(arabic, sunday, 16, 42, contentId = "q13-28"))

    @Config(qualifiers = "w960dp-h540dp-land-tvdpi")
    @Test fun dashboard_arabic_720p() = shot("11_arabic_rtl_720p", arabic, frame(arabic, LocalDate.of(2026, 12, 4), 11, 5, contentId = "q62-9"))

    @Test fun dashboard_night() = shot("12_night_dim", base, frame(base, sunday, 23, 40, contentId = "q21-87"))

    private val blank = base.copy(night = base.night.copy(style = NightStyle.BLANK))
    @Test fun dashboard_nightBlank() = shot("13_night_blank", blank, frame(blank, sunday, 23, 40))

    @Test fun dashboard_offline() = shot("14_offline_weather", base, frame(base, sunday, 9, 30, contentId = "r1"),
        weather.copy(stale = true, lastAttemptFailed = true))

    private val ramadanForced = base.copy(ramadan = base.ramadan.copy(mode = ModeSwitch.ON), language = AppLanguage.ARABIC)
    @Test fun dashboard_ramadanArabicSuhoor() = shot("15_ramadan_suhoor_arabic", ramadanForced, frame(ramadanForced, sunday, 4, 40, contentId = "q97-1-3"))

    @Test fun dashboard_desertTheme12h() {
        val s = base.copy(display = base.display.copy(theme = com.salahview.core.settings.ThemeId.DESERT_NIGHT, use24HourClock = false))
        shot("16_desert_theme_12h", s, frame(s, sunday, 13, 5, contentId = "q2-201"))
    }

    private val indoPak = base.copy(content = base.content.copy(quranScript = com.salahview.core.settings.QuranScript.INDOPAK))
    @Test fun dashboard_indoPakScript() = shot("18_indopak_script", indoPak, frame(indoPak, sunday, 16, 42, contentId = "q13-28"))

    @Config(qualifiers = "w960dp-h540dp-land-tvdpi")
    @Test fun dashboard_indoPakScript720() = shot("19_indopak_script_720p", indoPak, frame(indoPak, sunday, 21, 15, contentId = "q20-14"))

    private val urdu = base.copy(language = AppLanguage.URDU, content = base.content.copy(quranScript = com.salahview.core.settings.QuranScript.INDOPAK))
    @Test fun dashboard_urdu() = shot("28_urdu_1080p", urdu, frame(urdu, sunday, 16, 42, contentId = "q13-28"))

    @Config(qualifiers = "w960dp-h540dp-land-tvdpi")
    @Test fun dashboard_urduFriday720() = shot("29_urdu_friday_720p", urdu, frame(urdu, LocalDate.of(2026, 12, 4), 11, 5, contentId = "q62-9"))

    private fun bg(b: com.salahview.core.settings.BackgroundSettings) = base.copy(background = b)
    private val BG = com.salahview.core.settings.BackgroundSettings()
    @Test fun bg_sceneMosqueDusk() = bg(BG.copy(style = com.salahview.core.settings.BackgroundStyle.SCENE, scene = com.salahview.core.settings.BackgroundScene.MOSQUE_DUSK)).let { shot("31_bg_mosque_dusk", it, frame(it, sunday, 16, 42, contentId = "q13-28")) }
    @Test fun bg_sceneNight() = bg(BG.copy(style = com.salahview.core.settings.BackgroundStyle.SCENE, scene = com.salahview.core.settings.BackgroundScene.NIGHT_CRESCENT)).let { shot("32_bg_night_crescent", it, frame(it, sunday, 21, 15, contentId = "q20-14")) }
    @Test fun bg_sceneDunes() = bg(BG.copy(style = com.salahview.core.settings.BackgroundStyle.SCENE, scene = com.salahview.core.settings.BackgroundScene.DUNES)).let { shot("33_bg_dunes", it, frame(it, sunday, 16, 42, contentId = "q2-201")) }
    @Test fun bg_sceneArches() = bg(BG.copy(style = com.salahview.core.settings.BackgroundStyle.SCENE, scene = com.salahview.core.settings.BackgroundScene.ARCHES)).let { shot("34_bg_arches", it, frame(it, sunday, 13, 5, contentId = "q2-152")) }
    @Test fun bg_sceneByTimeSunset() = bg(BG.copy(style = com.salahview.core.settings.BackgroundStyle.SCENE)).let { shot("35_bg_by_time_sunset", it, frame(it, sunday, 18, 20, contentId = "q94-5-6")) }
    @Test fun bg_sceneByTimeDawn() = bg(BG.copy(style = com.salahview.core.settings.BackgroundStyle.SCENE)).let { shot("36_bg_by_time_dawn", it, frame(it, sunday, 6, 10, contentId = "q2-152")) }
    @Test fun bg_plainNavyStrong() = bg(BG.copy(style = com.salahview.core.settings.BackgroundStyle.PLAIN, plainColor = com.salahview.core.settings.PlainColor.NAVY, patternStrength = 3)).let { shot("37_bg_plain_navy_pattern", it, frame(it, sunday, 16, 42, contentId = "q13-28")) }
    @Test fun bg_photo() {
        val f = java.io.File(ctx.filesDir, "testphoto.jpg")
        val bmp = android.graphics.Bitmap.createBitmap(1600, 900, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)
        val paint = android.graphics.Paint().apply {
            shader = android.graphics.LinearGradient(0f, 0f, 1600f, 900f, 0xFF3B6E8F.toInt(), 0xFFE0A050.toInt(), android.graphics.Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, 1600f, 900f, paint)
        paint.shader = null; paint.color = 0xFFF5F0E0.toInt()
        c.drawCircle(1150f, 300f, 160f, paint)
        f.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, it) }
        val st = bg(BG.copy(style = com.salahview.core.settings.BackgroundStyle.PHOTO))
        shot("38_bg_photo", st, frame(st, sunday, 16, 42, contentId = "q13-28"), photos = listOf(f))
    }

    @Test fun dashboard_afterIshaTomorrow() = shot("17_after_isha_tomorrow_fajr", base, frame(base, sunday, 21, 15, contentId = "q20-14"))

    // --- 1.3.0 theme presets: every preset at 1080p, plus 720p and RTL checks ---
    private fun preset(pr: com.salahview.core.settings.LayoutPreset, lang: AppLanguage = AppLanguage.ENGLISH) =
        com.salahview.core.settings.LayoutPresets.apply(base.copy(language = lang), pr)
    private fun themeShot(name: String, pr: com.salahview.core.settings.LayoutPreset, lang: AppLanguage = AppLanguage.ENGLISH) =
        preset(pr, lang).let { shot(name, it, frame(it, sunday, 16, 42, contentId = "q13-28")) }

    @Test fun theme_classic() = themeShot("40_theme_classic", com.salahview.core.settings.LayoutPreset.CLASSIC)
    @Test fun theme_focus() = themeShot("41_theme_focus", com.salahview.core.settings.LayoutPreset.FOCUS)
    @Test fun theme_masjid() = themeShot("42_theme_masjid_board", com.salahview.core.settings.LayoutPreset.MASJID_BOARD)
    @Test fun theme_nightMosque() = themeShot("43_theme_night_mosque", com.salahview.core.settings.LayoutPreset.NIGHT_MOSQUE)
    @Test fun theme_purpleHalo() = themeShot("44_theme_purple_halo", com.salahview.core.settings.LayoutPreset.PURPLE_HALO)
    @Test fun theme_goldenLantern() = themeShot("45_theme_golden_lantern", com.salahview.core.settings.LayoutPreset.GOLDEN_LANTERN)
    @Test fun theme_aurora() = themeShot("46_theme_aurora", com.salahview.core.settings.LayoutPreset.AURORA)
    @Test fun theme_arcadeCustom() = base.copy(layout = com.salahview.core.settings.LayoutSettings(
        preset = com.salahview.core.settings.LayoutPreset.CUSTOM, prayerListStyle = com.salahview.core.settings.PrayerListStyle.ARCADE,
        accent = com.salahview.core.settings.Accent.ROSE)).let { shot("47_theme_custom_arcade", it, frame(it, sunday, 16, 42, contentId = "q13-28")) }

    @Config(qualifiers = "w960dp-h540dp-land-tvdpi")
    @Test fun theme_masjid720() = themeShot("48_theme_masjid_720p", com.salahview.core.settings.LayoutPreset.MASJID_BOARD)
    @Config(qualifiers = "w960dp-h540dp-land-tvdpi")
    @Test fun theme_purple720() = themeShot("49_theme_purple_720p", com.salahview.core.settings.LayoutPreset.PURPLE_HALO)
    @Config(qualifiers = "w960dp-h540dp-land-tvdpi")
    @Test fun theme_focus720() = themeShot("50_theme_focus_720p", com.salahview.core.settings.LayoutPreset.FOCUS)
    @Test fun theme_auroraArabic() = themeShot("51_theme_aurora_arabic", com.salahview.core.settings.LayoutPreset.AURORA, AppLanguage.ARABIC)
    @Test fun theme_masjidUrdu() = themeShot("52_theme_masjid_urdu", com.salahview.core.settings.LayoutPreset.MASJID_BOARD, AppLanguage.URDU)
    @Test fun theme_focusRamadan() = preset(com.salahview.core.settings.LayoutPreset.FOCUS).let { shot("53_theme_focus_ramadan", it, frame(it, LocalDate.of(2027, 2, 15), 14, 2)) }
    @Test fun theme_nightMosqueFriday() = preset(com.salahview.core.settings.LayoutPreset.NIGHT_MOSQUE).let { shot("54_theme_night_mosque_friday", it, frame(it, LocalDate.of(2026, 12, 4), 11, 5, contentId = "q62-9")) }

    // --- 1.4.0: special-day banner + second city ---
    private val karachi = com.salahview.core.settings.SecondCity("Karachi", "كراتشي", 24.8607, 67.0011, "Asia/Karachi",
        com.salahview.core.prayer.CalculationMethod.KARACHI, com.salahview.core.prayer.Madhab.HANAFI)
    private val arafahEve get() = com.salahview.core.hijri.HijriCalendar.toGregorian(com.salahview.core.hijri.HijriDate(1448, 12, 9)).minusDays(1)
    @Test fun extras_bannerAndSecondCity() = base.copy(extras = com.salahview.core.settings.ExtrasSettings(secondCity = karachi)).let {
        shot("55_extras_arafah_eve_karachi", it, frame(it, arafahEve, 16, 42, contentId = "q13-28"))
    }
    @Test fun extras_whiteDaysArabic() = base.copy(language = AppLanguage.ARABIC, extras = com.salahview.core.settings.ExtrasSettings(secondCity = karachi)).let {
        shot("56_extras_white_days_arabic", it, frame(it, com.salahview.core.hijri.HijriCalendar.toGregorian(com.salahview.core.hijri.HijriDate(1448, 7, 14)), 16, 42, contentId = "q13-28"))
    }
    @Config(qualifiers = "w960dp-h540dp-land-tvdpi")
    @Test fun extras_focusUrdu720() = com.salahview.core.settings.LayoutPresets.apply(base.copy(language = AppLanguage.URDU,
        extras = com.salahview.core.settings.ExtrasSettings(secondCity = karachi)), com.salahview.core.settings.LayoutPreset.FOCUS).let {
        shot("57_extras_focus_urdu_720p", it, frame(it, arafahEve, 16, 42))
    }

    // --- 1.5.0: khutbah player (owner-added sources only; names here are placeholders) ---
    private val khSources = listOf(
        com.salahview.core.settings.KhutbahSource("k1", "Friday khutbah (recording)"),
        com.salahview.core.settings.KhutbahSource("k2", "Masjid khutbah"),
    )
    private fun khShot(name: String, settings: SalahSettings, state: com.salahview.tv.audio.KhutbahState, nowMs: Long) {
        val f = frame(settings, LocalDate.of(2026, 12, 4), 13, 2)
        compose.setContent {
            ThemeScope(settings, false) {
                com.salahview.tv.ui.khutbah.KhutbahScreen(state, khSources, f.state, nowMs, {}, {})
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/$name.png")
    }
    private fun khSettings(lang: AppLanguage) = base.copy(language = lang,
        display = base.display.copy(animation = com.salahview.core.settings.AnimationLevel.OFF),
        khutbah = com.salahview.core.settings.KhutbahSettings(sources = khSources))
    @Test fun khutbah_playing() = khShot("61_khutbah_playing", khSettings(AppLanguage.ENGLISH),
        com.salahview.tv.audio.KhutbahState.Playing(khSources[0], 1_000_000L), 1_000_000L + 754_000L)
    @Test fun khutbah_urdu() = khShot("62_khutbah_urdu", khSettings(AppLanguage.URDU),
        com.salahview.tv.audio.KhutbahState.Playing(khSources[1], 0L), 1_312_000L)
    @Config(qualifiers = "w960dp-h540dp-land-tvdpi")
    @Test fun khutbah_error720() = khShot("63_khutbah_error_720p", khSettings(AppLanguage.ENGLISH),
        com.salahview.tv.audio.KhutbahState.Error(khSources[0], com.salahview.tv.audio.KhutbahState.Reason.NO_CONNECTION), 0L)

    // --- 1.7.0: large-text mode ---
    private fun large(lang: AppLanguage = AppLanguage.ENGLISH) = base.copy(language = lang, display = base.display.copy(largeText = true))
    @Test fun large_english() = large().let { shot("68_large_text", it, frame(it, LocalDate.of(2026, 12, 17), 14, 2)) }
    @Test fun large_urdu() = large(AppLanguage.URDU).let { shot("69_large_text_urdu", it, frame(it, LocalDate.of(2026, 12, 17), 14, 2)) }
    @Test fun large_friday12h() = large().let { s -> s.copy(display = s.display.copy(use24HourClock = false)) }.let {
        shot("70_large_text_friday_12h", it, frame(it, LocalDate.of(2026, 12, 18), 11, 5))
    }
    @Config(qualifiers = "w960dp-h540dp-land-tvdpi")
    @Test fun large_arabic720() = large(AppLanguage.ARABIC).let { shot("71_large_text_arabic_720p", it, frame(it, LocalDate.of(2026, 12, 17), 20, 40)) }

    // --- 1.8.0: family messages ---
    private fun withMsgs(st: SalahSettings, date: LocalDate, h: Int, m: Int, vararg msgs: Pair<String, String>): SalahSettings {
        val now = date.atTime(h, m, 18).atZone(zone).toInstant().toEpochMilli()
        return st.copy(messages = msgs.mapIndexed { i, (from, text) ->
            com.salahview.core.settings.FamilyMessage("m$i", text, from, now - 60_000L * (i + 1), now + 3_600_000L)
        })
    }
    private val d25 = LocalDate.of(2026, 12, 25)
    @Test fun message_classic() = withMsgs(base, d25, 16, 42, "Ali" to "Salaam Nani! Coming to see you at 6 pm, insha'Allah.").let {
        shot("72_family_message", it, frame(it, d25, 16, 42, contentId = "q13-28"))
    }
    @Test fun message_largeUrdu() = withMsgs(base.copy(language = AppLanguage.URDU, display = base.display.copy(largeText = true)), d25, 16, 42,
        "علی" to "السلام علیکم نانی جان! آج شام چھ بجے آ رہے ہیں۔").let {
        shot("73_family_message_large_urdu", it, frame(it, d25, 16, 42))
    }
    @Config(qualifiers = "w960dp-h540dp-land-tvdpi")
    @Test fun message_masjidArabic720() = com.salahview.core.settings.LayoutPresets.apply(
        withMsgs(base.copy(language = AppLanguage.ARABIC), d25, 16, 42, "سارة" to "سنتصل بك بعد صلاة المغرب", "Ali" to "Second message"),
        com.salahview.core.settings.LayoutPreset.MASJID_BOARD).let {
        shot("74_family_message_masjid_arabic_720p", it, frame(it, d25, 16, 42))
    }
}
