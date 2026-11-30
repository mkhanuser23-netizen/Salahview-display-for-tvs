# Installing on a Xiaomi Mi Box / Mi TV Stick (and other Android TV boxes)

SalahView runs on Android TV / Google TV 6.0 (API 23) and newer. Mi Box S / Mi Box 4 /
Mi TV Stick (Android 9–11) are the reference devices.

## 1. Prepare the box

1. **Settings → Device Preferences → About → Build**: press OK 7 times to enable Developer options.
2. **Settings → Device Preferences → Developer options**: enable **USB debugging** (on many
   firmwares this also enables network ADB). Note the box's IP address
   (**Settings → Network & Internet → your Wi-Fi**).
3. Optional but recommended for an always-on display:
   - **Device Preferences → Screen saver → When to start: Never** (SalahView also keeps the
     screen on while it is in front).
   - **Device Preferences → Screen saver → Put device to sleep: Never**.
   - **Display & Sound → Resolution**: 1080p 60 Hz (or 720p for HD-ready TVs).

## 2. Install the APK

### Option A — from a computer with ADB (recommended)
```bash
adb connect 192.168.1.50:5555          # the box's IP; accept the prompt on the TV
adb install -r app-release.apk         # or app-debug.apk
```

### Option B — without a computer
Use a sideloading helper from the Play Store on the TV (e.g. a "Downloader" or "Send files
to TV" style app), allow it in **Device Preferences → Security & restrictions → Unknown
sources**, then open the APK. Turn the unknown-source permission off again afterwards.

### Option B2 — Downloader app on the TV (no computer, no phone)
Install **Downloader** (AFTVnews) from the Play Store on the TV, allow it under *Unknown
sources*, and enter this address. It always points to the newest published APK:
```
https://github.com/mkhanuser23-netizen/Salahview-display-for-tvs/releases/latest/download/SalahView.apk
```
(The repository must be public. Making a short link once, e.g. with tinyurl.com, saves typing.)

**Updates**: download and install the same way; the new version installs over the old one
and keeps your settings. Exception: version 1.0.0 was signed with a temporary key, so going
from 1.0.0 to 1.0.1 needs one uninstall first (Settings → Apps → SalahView → Uninstall).

### Option C — Google Play
Once published, install from the Play Store on the TV (see GOOGLE_PLAY.md).

SalahView appears in the TV's app row (banner with the gold star). The first launch opens the
setup wizard (Abu Dhabi is pre-selected).

## 3. HDMI TV setup (older Samsung TVs and others)

- **Picture size**: set the HDMI input to *Screen Fit* / *Fit to Screen* / *Just Scan*
  (Samsung: *Picture → Picture Size Settings → Fit to Screen*). This disables overscan so the
  edges are not cropped. If your TV cannot disable overscan, use SalahView
  **Settings → Display → Screen margin (overscan)**.
- **Picture mode**: *Standard* or *Movie*; lower *Backlight/Contrast* reduces burn-in risk on
  plasma/OLED panels. SalahView's burn-in protection (enabled by default) moves the layout a
  few pixels very slowly and drifts the background pattern.
- **Auto power off / Eco**: disable the TV's "Auto Power Off" / "No signal power off" if the
  TV switches off during long, static displays.
- **HDMI-CEC (Samsung Anynet+)**: optional; lets the box remote control TV power/volume.
- **Audio**: adhan/notification audio uses the box's media volume. If the TV is muted or
  audio is routed elsewhere, nothing is heard; SalahView never forces volume.

## 3b. Use only the TV's remote (HDMI-CEC / Samsung Anynet+)

The Mi Box must stay plugged in (it runs SalahView), but its remote is optional:
1. **Samsung TV**: *Settings → General → External Device Manager → Anynet+ (HDMI-CEC) → On*
   (older models: *System → Anynet+*).
2. **Mi Box**: *Settings → Device Preferences → Inputs (or Display & Sound) → HDMI control /
   Consumer Electronic Control (CEC)* → turn on **HDMI control**, and ideally **Device auto
   power off** and **TV auto power on**.
3. Unplug the Mi Box power for 10 seconds and plug it back in once, so both devices re-detect.

Now the Samsung remote's arrows, middle button and RETURN control SalahView; the menu also
opens with **INFO** or the coloured **A/B/C/D** buttons. SOURCE still switches back to normal
TV. CEC behaviour varies by TV model; if a key does nothing, use the Mi Box remote for it.

## 4. Auto-start and kiosk mode

In SalahView: **OK → Settings → Kiosk & security**.

| Setting | Effect |
|---|---|
| Kiosk mode | BACK no longer leaves the display (BACK opens the menu instead); the menu hides "Close". |
| Start after the TV box boots | SalahView tries to open itself after boot. |
| Offer SalahView as Home app | Registers SalahView as a possible Home screen (launcher). |
| Admin PIN | Protects Settings with a 4–8 digit PIN. |

**Auto-start reliability.** Android allows an app to start itself after boot on many TV
firmwares (including Android 9 Mi Box builds), but Android 10+ and some Google TV builds
block it. In that case use the Home-app route, which is fully reliable:

1. Enable **Offer SalahView as Home app**.
2. Press the remote's **HOME** button. If Android asks which Home app to use, choose
   **SalahView → Always**.
3. Some Android TV/Google TV launchers never ask. From a computer you can set it explicitly:
   ```bash
   adb shell cmd package set-home-activity com.salahview.tv/com.salahview.tv.HomeAlias
   ```
   To return to the normal TV launcher, turn **Offer as Home app** off in SalahView (Android
   then falls back to the stock launcher) or run the same command with the stock launcher's
   component (e.g. `com.google.android.tvlauncher/.MainActivity`).

## 5. Getting out (owner escape — you can never be locked out)

- **Kiosk exit**: OK → Settings (enter PIN if set) → Kiosk & security → Kiosk mode off.
- **Forgot the PIN?** On the dashboard press **↑ ↑ ↓ ↓ ← → ← →** on the remote. A recovery
  dialog offers to turn kiosk mode off and remove the PIN (Cancel is focused by default).
- **HOME** always returns to the Android launcher unless SalahView itself is the Home app.
- **From a computer**: `adb shell am force-stop com.salahview.tv`,
  `adb shell pm clear com.salahview.tv` (resets settings) or `adb uninstall com.salahview.tv`.
- **Android Settings → Apps → SalahView → Force stop / Uninstall** is always available.
