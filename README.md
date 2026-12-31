# SalahView — Android TV prayer display

SalahView is a dedicated, always-on Islamic prayer-time display for Android TV / Google TV
boxes (e.g. Xiaomi Mi Box / Mi TV Stick) connected by HDMI to any television. It shows the
current time, Gregorian and Hijri dates, the current and next prayer, a large drift-free
countdown, the full daily timetable with **separate adhan and iqamah times**, Jumu'ah,
Ramadan and Eid modes, Qur'anic content, optional weather, and a Qiblah page. Everything
works offline; it is operated entirely with a TV remote.

![Dashboard at 1920×1080](docs/screenshots/01_dashboard_1080p.jpg)

| Prayer time (adhan) | Iqamah countdown | Friday · Jumu'ah |
|---|---|---|
| ![](docs/screenshots/04_prayer_time_maghrib.jpg) | ![](docs/screenshots/05_iqamah_countdown.jpg) | ![](docs/screenshots/07_friday_jumuah.jpg) |
| **Ramadan** | **Arabic (RTL)** | **Eid countdown** |
| ![](docs/screenshots/08_ramadan_fasting.jpg) | ![](docs/screenshots/10_arabic_rtl_1080p.jpg) | ![](docs/screenshots/09_eid_countdown.jpg) |
| **Settings** | **First-run setup** | **Qiblah** |
| ![](docs/screenshots/20_settings.jpg) | ![](docs/screenshots/22_setup_welcome.jpg) | ![](docs/screenshots/23_qibla.jpg) |

All screenshots are rendered by the automated test suite from the real app code
(`app/src/test/.../ScreenshotTest.kt`), at 1920×1080 and 1280×720.

## Highlights

- **Accurate, deterministic prayer engine** written for SalahView (solar algorithms after
  J. Meeus) and **verified against the widely used Adhan library: 1,186,680 compared times,
  0 seconds difference** (10 cities, 11 methods, both Asr methods, 2020–2035).
- **Abu Dhabi, UAE by default** (24.4539, 54.3773, Asia/Dubai, UAE/Dubai method 18.2°/18.2°).
- **Umm al-Qura Hijri calendar** (official table, AH 1300–1600, verified day-by-day against
  the JDK) with a ±3-day moon-sighting adjustment.
- **Adhan vs iqamah are always distinct**: iqamah by minutes-after-adhan or fixed clock
  time, per-weekday overrides, optional iqamah countdown.
- **Prayer states**: normal → pre-prayer → prayer time → iqamah countdown → prayer in
  progress → post-prayer, with calm transitions (no flashing).
- **Jumu'ah** (multiple congregations), **Ramadan** (imsak, fasting progress, iftar/suhoor
  countdowns), **Eid** (auto from Hijri or manual dates, prayer time, countdown, greeting).
- **Offline-first**: prayer display needs no network; weather is optional and cached.
- **English and Arabic** with proper right-to-left layout, Arabic-Indic numerals option.
- **Qur'an in Madinah (Uthmani) or IndoPak (South Asian) script.**
- **English, Arabic and Urdu** interface; **separate Fajr adhan**; **in-app updates** for sideloaded installs.
- **1.9**: **next 7 days** — a weekly prayer timetable from the menu (Jumu'ah time on Fridays).
- **1.8**: **family messages** — send a short note from your phone; it shows on the TV until the time you pick.
- **1.7**: **large-text mode** — one switch (also in the menu) for a bigger, simpler screen.
- **1.6**: **spoken prayer names** — the TV says "It is time for the Asr prayer" in Urdu, Arabic or English
  at the adhan time (uses the TV's voice; silent if none).
- **1.5**: **khutbah player** — play khutbah recordings or https links/streams/podcasts that you add (phone
  panel or remote), from the menu or automatically on Friday at a set time; OK/BACK stops it.
- **1.4**: new logo; **Islamic calendar** screen (Hijri month + coming special days); **special-day banners**
  (Ashura, Day of Arafah, White Days, last ten nights…); **iqamah reminder chime**; **second city clock**
  (time + next prayer, e.g. family abroad); **live theme preview**; updates download in the background
  and install with OK → OK.
- **Custom themes** (1.3): 7 ready-made themes (Classic, Focus, Masjid board, Night mosque, Purple halo,
  Golden lantern, Aurora timeline) or mix your own: clock position, next-prayer style, prayer-times style,
  verse position and accent colour.
- **Backgrounds**: geometric pattern, drawn scenes (also changing with prayer times), your own photos, or plain colours.
- **Watch TV help** (English & Urdu) showing which TV-remote button returns to normal channels.
- **TV-first**: D-pad only, no touch; obvious-but-elegant focus; remote-friendly settings.
- **Always-on care**: night mode, brightness, burn-in protection, reduced-motion.
- **Kiosk mode** with owner escape, optional auto-start, optional Home-app mode.
- **Phone admin panel** on the local network (off by default; pairing code; LAN only).
- **Preview modes** to see every state (Fajr…Isha, Jumu'ah, Ramadan, Eid, night, offline) now.
- **Privacy**: no accounts, no analytics, no personal data. Three permissions only.

## Documentation

| Topic | File |
|---|---|
| Project structure & architecture | [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) |
| Development setup, debug/release APK & AAB, signing, versioning | [docs/BUILD_AND_RELEASE.md](docs/BUILD_AND_RELEASE.md) |
| Installing on a Mi Box, HDMI TV setup, auto-start & kiosk | [docs/INSTALL_MI_BOX.md](docs/INSTALL_MI_BOX.md) |
| Configuration guide (every setting, phone panel) | [docs/CONFIGURATION.md](docs/CONFIGURATION.md) |
| Troubleshooting | [docs/TROUBLESHOOTING.md](docs/TROUBLESHOOTING.md) |
| Google Play preparation & store listing | [docs/GOOGLE_PLAY.md](docs/GOOGLE_PLAY.md) |
| Privacy policy (template) | [docs/PRIVACY_POLICY.md](docs/PRIVACY_POLICY.md) |
| Religious content sources & licences | [docs/CONTENT_SOURCES.md](docs/CONTENT_SOURCES.md) |
| Testing checklist & results | [docs/TESTING.md](docs/TESTING.md) |

## Quick start

```bash
# Requirements: JDK 21+ and the Android SDK (platform 36, build-tools 36)
echo "sdk.dir=$ANDROID_HOME" > local.properties
./gradlew test            # 109 unit, engine, UI and screenshot tests
./gradlew assembleDebug   # app/build/outputs/apk/debug/app-debug.apk
adb connect <tv-box-ip>:5555 && adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On the TV: the first-run wizard appears; afterwards press **OK** on the remote for the
menu (Settings, Qiblah, Preview modes).

## Required services / APIs

| Service | Required? | Notes |
|---|---|---|
| None for prayer times | — | Calculated on the device. Works with no internet. |
| Open-Meteo forecast API | Optional | Weather only. Keyless for non-commercial use; a commercial plan needs a key (set in Settings → Weather, stored only on the TV). Only rounded coordinates are sent. |
| Local network | Optional | Phone admin panel (off by default). |

## Android permissions

| Permission | Why |
|---|---|
| `INTERNET` | Optional weather requests; the opt-in local admin panel (a local server socket). |
| `ACCESS_NETWORK_STATE` | Know when Wi-Fi returns so cached weather refreshes; avoid requests while offline. |
| `RECEIVE_BOOT_COMPLETED` | Optional auto-start after the box boots (owner setting). |

No location, storage, microphone, camera, account or overlay permissions are requested.
