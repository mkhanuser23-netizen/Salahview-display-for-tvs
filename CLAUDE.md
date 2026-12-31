# SalahView — notes for Claude sessions

Android TV prayer-time display (Kotlin, Jetpack Compose). Owner sideloads it on a Xiaomi Mi Box
(HDMI → Samsung TV, Abu Dhabi). Grandmother uses it; keep things simple and remote-friendly.

## Layout
- `:core` — pure Kotlin/JVM domain: prayer engine (`prayer/`, `astronomy/`), Umm al-Qura Hijri,
  Qibla, `schedule/ScheduleEngine`, `state/PrayerStateEngine` (pure `evaluate(now)`), settings
  model + `SettingsValidator`, content, weather, `admin/` LAN HTTP server, update check.
- `:app` — Android TV app. `ui/Root.kt` navigation; `ui/dashboard/` main screen; `ui/settings/`
  remote-navigable settings; `MainViewModel` ticks once per wall-clock second.
- `docs/` — user docs (install, configuration, release, content sources, testing).
- `tools/` — asset generators (content pack, IndoPak font, brand assets, chime).

## Build & test
- Needs **JDK 21** (test reference lib `adhan2-jvm` is Java 21 bytecode) and Android SDK 36.
- `./gradlew test lintDebug assembleDebug` (lint must stay at 0 errors).
- Maven Central is flaky through the sandbox proxy: `settings.gradle.kts` lists Google's Central
  mirror first; Robolectric's runtime jars use the same mirror (`robolectric.dependency.repo.url`).
- Robolectric tests run with `forkEvery = 1`; tests that wait on `vm.frame` must be in their own
  class (shared JVM state makes them hang). Release unit tests are disabled (debug-only test manifest).
- Screenshots: `ScreenshotTest`/`ScreensScreenshotTest` write `app/build/screenshots/*.png`
  (1920×1080 and 1280×720). Look at them after UI changes; copy to `docs/screenshots/` as JPG.
- Every new string needs EN (`values`), AR (`values-ar`) and UR (`values-ur`) or lint fails.

## Releases
- Sideload APK = **debug build** signed with the committed, intentionally public
  `app/sideload-debug.keystore`, so releases install as updates. Never use it for Play.
- `.github/workflows/release.yml`: dispatch with input `tag` (e.g. `v1.1.0`) creates tag+release
  from the branch and attaches `SalahView.apk` (+ versioned copy). Trigger via
  `gh api -X POST repos/mkhanuser23-netizen/salahview-display-for-tvs/actions/workflows/release.yml/dispatches -f ref=<branch> -f 'inputs[tag]=vX.Y.Z' -f 'inputs[notes]=...'`.
  The session cannot push tags itself.
- Bump `versionCode`/`versionName` in `app/build.gradle.kts` for every release.
- Stable link: `https://github.com/mkhanuser23-netizen/Salahview-display-for-tvs/releases/latest/download/SalahView.apk`.
- Dev branch: `claude/salahview-android-tv-cp57lx` (repo has no main branch).

## Features added after 1.0 (where to look)
- 1.0.1: IndoPak Qur'an script (`QuranScript`, `res/font/indopak_quran.ttf`, `tools/convert_indopak_font.py`);
  Watch TV help screen + hint (`ui/watchtv/`) — apps cannot switch the TV input, so it explains SOURCE → TV.
- 1.1.0: Urdu UI (`values-ur`, `UiPrefs.isRtl/isUrdu`, Urdu dates in `ui/Labels.kt`); separate Fajr adhan
  (`AudioSlot`, files `audio/adhan` + `audio/adhan_fajr`); sideload-only self-updater (`update/UpdateManager.kt`,
  `src/debug/AndroidManifest.xml`, `BuildConfig.SELF_UPDATE`); INFO/A–D keys open the menu (HDMI-CEC remotes).
- 1.2.0: backgrounds (`BackgroundSettings`: PATTERN / SCENE / PHOTO / PLAIN; drawn scenes incl.
  by-prayer-time; uploaded photos in `files/backgrounds/bg1..bg8` via `BackgroundRepository` and the phone panel).
  Renderer: `ui/components/Backgrounds.kt` (scenes drawn in code; keep silhouettes below ~0.76 of the height
  so they stay behind the timetable, never behind text). Admin API: `/api/backgrounds`, `/api/background`.
- 1.3.0: custom themes. `LayoutSettings` (`SalahSettings.layout`: preset, clockPosition, nextPrayerStyle,
  prayerListStyle, contentPosition, accent) + `LayoutPresets.apply/reconcile` (core `settings/Settings.kt`;
  reconcile is used by PUT /api/settings so the phone panel can pick presets). Dashboard: `MainArea` (side) /
  `CenterArea` (centre, uses `NextPrayerBand`), `BottomContent`; `NextPrayerPanel(style)` = ARCH/GLASS_CARD/
  GOLD_FRAME/RING/LARGE_TEXT (compact below 290dp height so the iqamah footer never clips);
  `PrayerListStyles.kt` = STRIP(Timetable)/TABLE/TIMELINE/GRID/ARCADE sharing `timetableCells()`.
  Accent: `Palette.withAccent` in `ThemeScope`. Scenes NIGHT_MOSQUE_WATER/PURPLE_HALO/LANTERN_ARCH/AURORA are
  custom composables at the end of `Backgrounds.kt` (lanterns only inside the side margins; RTL: mirror any
  manual x positions in drawBehind, see timeline). Settings: `Category.THEME` → `ThemePage`.
  Screenshots 40–54 + 26_settings_theme.

- 1.4.0: new logo (arched window + crescent + five prayer dots): `tools/generate_brand_assets.py` (vectors incl.
  `ic_launcher_monochrome`, PNG mipmaps, TV banner, store art) and the same geometry in Compose
  `ui/components/BrandMark.kt` (used in top bar, menu, settings, qibla, watch TV, setup). Features:
  `core/calendar/IslamicDays` (named days by Hijri date, `banner()`, `upcoming()`; names only), `StatusLine(banner)`;
  `ui/calendar/CalendarScreen` (menu → Islamic calendar); `ExtrasSettings` (specialDays, secondCity) +
  `core/schedule/SecondCityClock` shown in `TopBar(second)` (top bar drops weather text/Gregorian year then);
  `AudioSettings.iqamahReminderMinutes` → `MainViewModel.maybeRemindIqamah` (plays the built-in chime);
  live `ThemePreview` on the Theme page (scaled Dashboard); updater pre-downloads (`UpdateState.Ready`) and
  the update item is first in the menu. Settings `Category.EXTRAS` → `ExtrasPage`. Screenshots 55–60.

- 1.5.0: khutbah player. `KhutbahSettings`/`KhutbahSource` (core `settings/Settings.kt`; ids k1..k8 = uploads in
  `files/khutbah/<id>`, l1..l8 = https links) + `settings/KhutbahLinks` (URL check, playlist/feed parsing, ids),
  sanitized in `SettingsValidator`. Admin API `POST /api/khutbah?name=` (≤40 MB; adhan/photos capped at 8 MB) and
  `DELETE /api/khutbah?id=`. Player `audio/KhutbahPlayer` (state flow, https-only redirects, media focus, 3 h cap);
  `MainViewModel.playKhutbah/addKhutbahLink/removeKhutbahSource/maybeAutoKhutbah` (Friday auto-play);
  full-screen `ui/khutbah/KhutbahScreen` drawn by `Root.kt` over everything while not Idle; menu item when sources
  exist; Settings `Category.KHUTBAH` → `KhutbahPage`; phone panel "Khutbah" section. Screenshots 61–65.
- 1.6.0: spoken prayer names. `AudioSettings.spokenNames/spokenVoice` (`SpokenVoice` AUTO/URDU/ARABIC/ENGLISH);
  core `audio/SpokenNames` (language order: chosen → English → silence; fixed EN/AR/UR announcement phrases, no
  religious text); app `audio/PrayerSpeaker` (lazy TextToSpeech, `voices` flow, media focus, 20 s cap, `then`
  callback runs once so the adhan follows). `MainViewModel.maybePlayAudio` speaks first, then the adhan;
  `testVoice()`. Settings → Audio top section (+ status line). Phone panel fields. Screenshots 66–67.
- 1.7.0: large-text mode. `DisplaySettings.largeText`; `ui/dashboard/LargeText.kt` (`LargeTextMain`: clock + dates,
  `NextBox`, `LargeTimes` with Jumu'ah time on Fridays) replaces TopBar/MainArea/PrayerList in `Dashboard` only for
  Mode.MAIN (prayer-time screens unchanged). Toggle in Settings → Display, menu item in `Root.kt`, phone panel.
  Screenshots 68–71.
- 1.8.0: family messages. `SalahSettings.messages: List<FamilyMessage>` (id m…, text ≤200, from ≤30, created/expires
  epoch ms, max 5; `FamilyMessage.active`), sanitized in `SettingsValidator`. Admin `POST /api/message`
  {text, from, hours≤168} / `DELETE /api/message?id=`; PUT /api/settings keeps the TV's messages (stale pages can't
  undo). TV: `ui/dashboard/FamilyMessageBand.kt` (rotates every 12 s) above the prayer list and in `LargeTextMain`
  (which shrinks clock/NextBox while a message shows); menu "Hide family messages"; Settings → Extras list with
  delete. Phone panel "Family message" section. Screenshots 72–74.
- 1.9.0: next 7 days. `ui/week/WeekScreen` (Root `Screen.WEEK`, menu item after Islamic calendar): builds its own
  `ScheduleEngine(effective)` for 7 days, today highlighted, Friday Dhuhr cell = first Jumu'ah time; LEFT/RIGHT page
  weeks (0..4, mirrored in RTL). Screenshots 75–77.

## Content rules (important)
- Never invent religious text. Qur'an text comes verbatim from `quran-json` (Uthmani) and
  `quran-madina-html` (IndoPak); no hadith bundled. See `docs/CONTENT_SOURCES.md`.
- English translation (Saheeh International) is copyrighted — flag before any commercial use.

## Weekly update routine (scheduled every Friday 00:00 Asia/Dubai)
Owner agreed: each run takes the NEXT unchecked item below (one big or two small), builds it with EN/AR/UR
strings, tests (`./gradlew test lintDebug assembleDebug`, 0 lint errors), reviews screenshots, bumps the
version, updates docs + this file (tick the item), commits and pushes to the dev branch — then STOPS and
sends the owner a short summary with screenshots. Do NOT dispatch the release workflow until the owner
replies "go" (grandmother's TV installs updates). Keep it simple and remote-friendly.

Backlog (in order):
- [x] Urdu khutbah player (1.5.0): Settings → "Khutbah" with a **source dropdown** of owner-added sources
  (audio/MP3/stream/podcast URLs entered in the phone panel, or audio files uploaded like the adhan).
  Menu → "Listen to khutbah"; optional auto-play on Friday at a set time; stop with BACK/OK.
  Do NOT bundle or hard-code copyrighted broadcasts (e.g. QTV) and never invent URLs — only play what the
  owner adds. Validate https URLs/content types; keep audio focus behaviour like `PrayerAudioPlayer`.
- [x] Spoken prayer names (1.6.0) (Android TTS, Urdu/Arabic/English if a voice exists; fall back silently).
- [x] Large-text mode (1.7.0) (one switch; bigger, simpler dashboard).
- [x] Family messages (1.8.0) from the phone panel shown on the TV (with expiry).
- [x] Weekly prayer timetable screen (1.9.0) (next 7 days) from the menu.
- [ ] Tasbih counter screen (OK counts; daily reset).

## Ideas not done yet
(Background page edits do not mark the theme Custom; second city is TV-only, not in the phone panel.)
Touch support for
tablets; web version for non-Android TVs; Google Play release (signed key, licences); mosque
multi-screen mode; Urdu Qur'an translation (needs a licensed source).
