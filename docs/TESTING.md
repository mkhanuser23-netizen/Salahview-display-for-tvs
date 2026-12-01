# Testing

Run everything with:
```bash
./gradlew test lintDebug assembleDebug assembleRelease bundleRelease
```

## Automated test suite (109 tests, all passing)

### `:core` — JVM (58 tests)
| Area | Test | What is verified |
|---|---|---|
| Prayer calculations | `ReferenceCrossValidationTest` | 1,186,680 times vs the Adhan reference library — **0 s difference** (10 cities incl. high latitude & southern hemisphere, 11 methods, both madhabs, 2 high-latitude rules, 2020–2035); leap day. |
| Hijri | `HijriCalendarTest` | Every day 1882–2174 equals the JDK Umm al-Qura calendar; known dates (29 Nov 2026 = 19 Jumada al-Akhirah 1448); ±adjustment; month boundaries; continuity of the fallback. |
| Qiblah | `QiblaTest` | Matches reference for 8 cities; Abu Dhabi 260.2°, ~1527 km. |
| Schedule / Iqamah / Friday / Ramadan / Eid | `ScheduleEngineTest` | Abu Dhabi sanity ranges; iqamah offset, fixed, fixed-before-adhan fallback, weekday override, disabled; Friday detection & Jumu'ah; Ramadan from Hijri, manual on/off, adjustment; imsak & Umm al-Qura Ramadan Isha; Eid auto & manual; polar-day approximation; DST transition days (London, New York); device time zone. |
| Countdown / transitions / midnight | `PrayerStateEngineTest` | Full Maghrib cycle (normal → pre → prayer time → iqamah countdown → in prayer → post → normal); countdown strictly decreasing every second and reaching zero exactly at the adhan; midnight transition (target tomorrow's Fajr, timetable switches date); sunrise countdown & Duha period; Jumu'ah flow with two congregations; Ramadan fasting/suhoor states; Eid countdown/day/celebration; night window & wake before Fajr; Hijri advance at Maghrib; 2-day sweep with no negative countdowns. |
| Settings | `SettingsTest` | Abu Dhabi defaults; round trip; corrupt/hostile JSON; invalid enums; clamping of every field; Jumu'ah without valid times disabled. |
| Persistence | `AtomicJsonFileTest` | Atomic write, restart, recovery from a truncated file via backup. |
| Offline / weather | `WeatherTest` | Valid parse; malformed, implausible, missing fields rejected; only rounded coordinates sent; offline keeps cache, exponential backoff, restart while offline, stale after 2 h, hidden after 24 h, bad response doesn't replace cache, location change invalidates. |
| Content | `ContentTest` | Bundled pack valid and attributed; unreferenced scripture/hadith rejected; context playlists; announcements & date windows; deterministic rotation. |
| Admin panel security | `AdminApiTest` | Pairing required; wrong codes → lockout; PIN hash never exposed; validation (422); kiosk PIN cannot be changed remotely; audio type/magic/size checks; DNS-rebinding Host check; LAN-only client filter; malformed HTTP. |
| Formatting | `FormatsTest` | HH:MM:SS, Arabic-Indic digits, 12/24 h. |

### `:app` — Robolectric (33 tests)
| Area | Test | What is verified |
|---|---|---|
| Visual 1920×1080 and 1280×720 | `ScreenshotTest` (19) | Renders the real dashboard in every state: normal, pre-prayer, prayer time, iqamah countdown, in prayer, Friday, Ramadan, Eid, Arabic RTL (both resolutions), night dim, night dark screen, offline weather, Ramadan suhoor (Arabic), Desert theme 12-h, after Isha. Images in `docs/screenshots/`. |
| Screens | `ScreensScreenshotTest` (8) | Settings (EN/AR), setup wizard, Qiblah, preview modes, menu, PIN pad, Watch TV help. |
| TV navigation | `AppBehaviourTest` | D-pad focus in Settings (rail → page), LEFT/RIGHT steppers change values; OK on the dashboard opens the menu with focus; first run shows the wizard with focus on Begin. |
| Arabic RTL | `AppBehaviourTest.arabicLayoutIsRightToLeft` | Arch panel left of the location; location on the right. |
| Settings persistence | `AppBehaviourTest` | Survives restart; corrupt file → defaults; invalid values never stored. |
| Kiosk | `KioskTest` | BACK does not leave the activity in kiosk mode. |
| Preview modes | `DemoScenarioTest` | Each preview scenario drives the real engine into the advertised state. |

### Static checks and builds
- Android lint: 0 errors.
- Release build: R8 minified + resource shrinking, signed (verified with `apksigner`),
  ≈2.3 MB APK; AAB ≈4.3 MB; locales limited to English + Arabic.

## What could not be verified in CI — please check on the real device
No Android TV hardware or hardware-accelerated emulator was available in the build
environment, so these must be confirmed on the Mi Box:

- [ ] Install and first launch; splash → setup wizard → dashboard.
- [ ] Remote: every Settings category reachable; BACK behaviour; text entry for coordinates with the TV keyboard.
- [ ] 1080p and 720p output on the actual TV, overscan setting, readability at 3–4 m.
- [ ] Preview each state (Menu → Preview modes), including adhan audio with sound enabled.
- [ ] Leave running ≥ 24 h: countdown matches a reference clock, transitions occur at the right times, memory stable (`adb shell dumpsys meminfo com.salahview.tv`).
- [ ] Disconnect Wi-Fi: dashboard keeps working; weather shows "offline"; reconnect refreshes.
- [ ] Change the box's time/time zone: SalahView updates within a second.
- [ ] Reboot with auto-start enabled; if blocked, Home-app route.
- [ ] Phone admin panel from a phone on the same Wi-Fi; upload an adhan file.
- [ ] Compare a week of times against the local authority timetable; set offsets if needed.

## Performance notes
- Astronomical calculations run only once per new date (memoised); each second the UI
  evaluates a small pure function and recomposes the dashboard (no per-frame work).
- Animations are short tweens (no infinite animations); background drift and burn-in shift
  update at most once per minute; reduced-motion and night mode disable motion.
- Network: weather at most once per refresh interval, only when online, with backoff.
- No wakelocks or background services; the screen is kept on only while SalahView is visible.
