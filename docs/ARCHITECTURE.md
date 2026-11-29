# Architecture

SalahView has two Gradle modules:

```
:core   Pure Kotlin/JVM. No Android dependencies. All domain logic, fully unit-tested.
:app    Android TV application (Jetpack Compose UI, Android services, persistence glue).
```

Keeping the domain in `:core` means the prayer engine, Hijri calendar, state machine,
settings validation, content rules, weather parsing and admin API are tested on the plain
JVM in seconds, without an emulator.

## `:core` — domain

| Package | Responsibility |
|---|---|
| `astronomy` | Solar coordinates, transit, hour angles, Asr shadow (Meeus). |
| `prayer` | `PrayerCalculator`, `CalculationMethod` (12 conventions + custom), madhab, high-latitude rules, offsets, rounding. |
| `hijri` | Umm al-Qura table (AH 1300–1600) + tabular fallback, adjustment. |
| `qibla` | Great-circle bearing and distance to the Ka'bah. |
| `schedule` | `ScheduleEngine` → `DaySchedule`: adhan + iqamah (offset / fixed / weekday overrides), Jumu'ah, Ramadan (imsak, Umm al-Qura Isha +30), Eid detection, polar-day fallback. Memoised per date. |
| `state` | `PrayerStateEngine`: pure function `(now, schedules, settings) → DisplayState` (phase, countdown target, Ramadan/Eid/night state). |
| `settings` | `SalahSettings` model, `SettingsValidator` (validate + sanitize), JSON codec. |
| `content` | Content model, validation (scripture/hadith must be cited), deterministic rotation. |
| `weather` | Open-Meteo URL/parser with validation, refresh/backoff policy, offline-first repository. |
| `store` | `AtomicJsonFile`: fsync + atomic rename + `.bak` recovery. |
| `admin` | `MiniHttpServer` (LAN only, bounded) and `AdminApi` (pairing, token auth, validation). |
| `format`, `time`, `security` | Digit/clock formatting, time source, PIN hashing. |

### Time and the countdown

There are no long-running timers in the domain. Once per wall-clock second the UI calls
`PrayerStateEngine.evaluate(now)`, where `now` is read from the system clock at that moment
(`TimeSource`). Consequences:

- **No drift**: each tick is computed from the real clock, not by decrementing a counter.
- **Sleep/resume, NTP and manual clock changes** are picked up on the next tick; the
  activity also listens to `TIME_SET`, `TIMEZONE_CHANGED` and `DATE_CHANGED` and rebuilds
  time-zone-dependent state immediately.
- **Midnight/date changes** need no special code: the engine always considers yesterday,
  today and tomorrow and picks the next event (e.g. tomorrow's Fajr after Isha).
- **Previews** are the same code with an offset clock (`OffsetTimeSource`).

Astronomical work happens only when a new date is first requested (memoised, 8 days LRU).

### Prayer states

```
           pre window            adhan screen        iqamah wait          congregation       post
NORMAL ──► PRE_PRAYER ──adhan──► PRAYER_TIME ──────► IQAMAH_COUNTDOWN ──► IN_PRAYER ───────► POST_PRAYER ──► NORMAL
```
Friday Dhuhr becomes Jumu'ah: the countdown targets each congregation time in turn and
`IN_PRAYER` covers each khutbah + prayer. Sunrise is shown as "Fajr time ends" (it is not a
salah and has no adhan/iqamah).

## `:app` — Android

```
SalahViewApp / AppContainer      process singletons (no DI framework)
data/   SettingsRepository       StateFlow<SalahSettings>, debounced atomic persistence
        ContentRepository        bundled content pack (assets/content/content_pack.json)
        WeatherService           connectivity-aware refresh loop around core WeatherRepository
        CityPresets              remote-friendly location presets
audio/  PrayerAudioPlayer        MediaPlayer on the media stream, audio focus, opt-in only
admin/  AdminServerController    starts/stops the LAN panel, DNS-SD advertisement, AdminBackend
demo/   DemoController           preview scenarios (offset clock + overrides)
system/ BootReceiver             optional auto-start; HomeAppToggle (activity-alias); NetworkInfo
ui/     MainActivity             full-screen, keep-screen-on, brightness, time-change receiver
        MainViewModel            once-per-second Frame flow (state + content), audio trigger
        Root                     navigation (dashboard/settings/qiblah/previews/setup), kiosk BACK, recovery
        theme/                   palettes, fonts, 960×540 design canvas (TvCanvas), language/RTL
        dashboard/               clock, arch "next prayer" panel, timetable, content, Ramadan/Eid, adhan & in-prayer screens
        settings/                remote-navigable settings (rows, steppers, dialogs, PIN pad)
        setup/ qibla/ demo/ menu/ components/
```

### Layout and scaling

Every screen is designed on a **960 × 540 dp canvas**. `TvCanvas` overrides density so that
canvas exactly fills the TV, whether the box reports 720p (tvdpi), 1080p (xhdpi) or a 4K UI.
TV-safe margins are built in and an extra overscan margin (0–6 %) is configurable for older
TVs that crop HDMI input.

### Localisation

The app language is independent of the system language: `Localized` provides a
configuration context (resources) and layout direction (RTL for Arabic). Clock and
countdown digits stay left-to-right in both languages; Arabic-Indic digits are optional.
Language splits are disabled in the App Bundle so both languages are always installed.

### Persistence and failure handling

- Settings: `files/settings.json` (+ `.bak`), written atomically; corrupt files fall back to
  the backup, then to defaults. Every load passes through `SettingsValidator.sanitize`.
- Weather cache: `files/weather.json`; served first, replaced only by validated responses.
- Uploaded adhan audio: `files/audio/adhan` (magic-number checked).
- No database; nothing to migrate beyond the JSON schema version.

### Security model (admin panel)

Off by default. When enabled: random 6-digit pairing code shown on the TV → bearer token
(memory only, 12 h); 5 wrong codes → 5-minute lockout; connections accepted only from
private/link-local addresses; Host header must be an IP or `.local` (DNS-rebinding defence);
bounded request sizes and timeouts; the kiosk PIN and the panel's own settings cannot be
changed remotely. HTTP (not HTTPS) — keep it on the LAN, never port-forward it.
