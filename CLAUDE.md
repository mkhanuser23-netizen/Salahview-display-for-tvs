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

## NEXT: 1.3.0 — custom themes (agreed with owner, not built yet)
Owner wants no fixed layout: a theme system = ready-made presets + a mix-and-match builder.
- New `ThemeSettings` (in core settings): `preset`, `clockPosition` (LEFT/CENTER),
  `nextPrayerStyle` (ARCH, GLASS_CARD, GOLD_FRAME, RING, LARGE_TEXT),
  `prayerListStyle` (STRIP, TABLE, TIMELINE, GRID, ARCADE), `contentPosition` (UNDER_CLOCK, BOTTOM, HIDDEN),
  `accent` (GOLD, TEAL, PURPLE, ROSE, GREEN). Background keeps `BackgroundSettings`; add scenes
  NIGHT_MOSQUE_WATER (lit mosque + reflection), PURPLE_HALO (glow ring + skyline), LANTERN_ARCH
  (gold arch frame + lanterns), AURORA (aurora over mountains/lake).
- Presets apply a full combination: Classic (current), Focus (centre clock, LARGE_TEXT, GRID/STRIP big,
  content hidden), Masjid board (TABLE), Night mosque, Purple halo, Golden lantern, Aurora timeline.
  Choosing a preset then editing any part = "Custom".
- Approved mockups (HTML, rendered with Playwright) were in the session scratchpad; designs: glass
  cards (translucent fills, no real blur — Mi Box is API 28), gold-framed card, timeline with glowing
  dot on next prayer, compact 3×2 grid, small arches row. Keep iqamah times visible in every style;
  no sidebar menu (OK opens the menu). All art drawn in code (no photos/stock images).
- UI: Settings → "Theme" page (preset list + each part), phone panel section, EN/AR/UR strings,
  screenshots of every preset at 1080p and 720p, Arabic/Urdu RTL check.

## Content rules (important)
- Never invent religious text. Qur'an text comes verbatim from `quran-json` (Uthmani) and
  `quran-madina-html` (IndoPak); no hadith bundled. See `docs/CONTENT_SOURCES.md`.
- English translation (Saheeh International) is copyrighted — flag before any commercial use.

## Ideas not done yet
Reminder chime before iqamah; Islamic calendar day banners; large-text mode; touch support for
tablets; web version for non-Android TVs; Google Play release (signed key, licences); mosque
multi-screen mode; Urdu Qur'an translation (needs a licensed source).
