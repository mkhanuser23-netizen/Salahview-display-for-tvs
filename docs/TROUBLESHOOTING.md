# Troubleshooting

| Symptom | Cause / fix |
|---|---|
| Times differ by 1–3 minutes from the local mosque | Different convention or rounding. Check the calculation method and Asr method, then use **Prayer times → adjustments** (±30 min per prayer). |
| Times wrong by exactly 1 hour | Time-zone/DST mismatch. Check **Location → Time zone** (or enable *device time zone*) and the box's own date & time (Settings → Device Preferences → Date & time → *Use network-provided time*). |
| Hijri date off by one day | Local moon sighting differs from the calculated calendar: **Prayer times → Hijri date adjustment**. |
| Edges of the screen cut off | TV overscan. Set the TV to *Fit to Screen / Just Scan*, or increase **Display → Screen margin**. |
| Text looks small/large | The layout scales to the full screen; use the TV's picture size, not Android font size. |
| Screen goes dark / screensaver appears | SalahView keeps the screen on while visible. If another app is on top or the box sleeps, set *Screen saver: Never* and *Put device to sleep: Never*. Check the TV's own eco/auto-off. Also check SalahView **Night mode** (dimmed/dark-screen styles). |
| Weather shows "offline" | No internet or the weather service is unreachable. Prayer times are unaffected. Weather refreshes automatically when the network returns (backs off up to 2 h after failures). |
| No weather at all | Disabled, never fetched successfully, or older than 24 h. Check Wi-Fi; check **Weather → Service URL** is `https://api.open-meteo.com`. |
| No sound at adhan | Audio is **off by default**: enable **Audio → Play sound at prayer time**, check per-prayer switches, *Silent during night mode*, the TV/box volume and HDMI audio output. Use **Play test sound**. |
| Uploaded adhan does not play | Use mp3/m4a/ogg/wav ≤ 8 MB; choose **Audio → Sound → Uploaded audio**. Some very unusual encodings may not be supported by the box; re-encode as MP3 128 kbps. |
| Phone panel unreachable | TV and phone must be on the same network (no guest/isolated Wi-Fi). Use the IP shown on the TV, not `salahview.local`. If "Could not start" appears, another app uses the port. |
| Pairing code rejected / locked | Codes are case-free 6 digits; after 5 wrong attempts pairing is locked for 5 minutes. Generate a new code in Settings if needed. |
| App does not start after reboot | Your firmware blocks background starts. Use **Offer SalahView as Home app** (INSTALL_MI_BOX.md §4). |
| Stuck in kiosk mode / forgot PIN | On the dashboard press ↑ ↑ ↓ ↓ ← → ← →, or use HOME, or `adb shell pm clear com.salahview.tv`. |
| "approx." next to the city | At extreme latitudes the sun may not rise/set; times are projected from the nearest day where they exist. |
| Eid prayer shows "approx." | No official Eid prayer time configured: set it under **Ramadan & Eid**. |
| Settings reset unexpectedly | The settings file was unreadable (e.g. storage failure); SalahView fell back to the backup or defaults rather than crashing. Re-apply settings; consider exporting them via the phone panel. |

Logs: SalahView does not write diagnostic logs in release builds. For debugging use the
debug APK and `adb logcat`.
