# Configuration guide

Press **OK** on the remote (or MENU) on the dashboard → **Settings**. Navigation:
UP/DOWN move, RIGHT enters a category, LEFT/RIGHT adjust values on rows marked ‹ ›, OK opens
lists, time pickers and text input, BACK returns to the category list / closes.
Changes apply immediately and are saved automatically.

## Location
- **Choose a city**: presets for the UAE, GCC and major cities worldwide (sets coordinates,
  time zone and a common local calculation method).
- **Latitude / Longitude**: enter exact coordinates (e.g. of your masjid). Validated ranges.
- **Time zone**: an IANA zone (default *Asia/Dubai*) or **Use the device time zone**.

## Prayer times
- **Calculation method**: UAE (Dubai) 18.2°/18.2° *(default)*, Muslim World League, Egyptian,
  Karachi, Umm al-Qura, Moonsighting Committee, ISNA, Kuwait, Qatar, Singapore, Turkey,
  Tehran, or **Custom angles** (Fajr/Isha angle or Isha interval).
- **Asr method**: Standard (Shafi'i, Maliki, Hanbali) or Hanafi.
- **High-latitude rule**: Automatic, middle of the night, one-seventh, twilight angle.
- **Adjustments**: ±30 minutes per prayer (to match a local timetable exactly).
- **Hijri date adjustment**: ±3 days, because the calculated (Umm al-Qura) calendar can
  differ from local moon sighting. **Advance Hijri date at Maghrib** is optional.
- **Count down to sunrise after Fajr**.

> Always compare the first days with your local authority's published timetable
> (e.g. UAE: the official Awqaf timetable) and use the per-prayer adjustments if needed.

## Iqamah
- **Show iqamah times** and **Iqamah countdown after adhan**.
- Per prayer: **Minutes after adhan** or **Fixed time** (if a fixed time would fall before the
  adhan, the minutes value is used and the time is marked as adjusted).
- **Different on Fridays** (e.g. a later Isha on Friday nights). Other weekday overrides can
  be set from the phone panel JSON.

## Jumu'ah
Up to four congregation times (default 12:30 and 13:30), on/off, and the khutbah + prayer
duration used for the "prayer in progress" state. On Fridays the Dhuhr column becomes Jumu'ah.

## Ramadan & Eid
- **Ramadan mode**: Automatic (from the adjusted Hijri date), On, or Off.
- **Imsak before Fajr** (default 10 min; 0 hides imsak) and **fasting progress**.
- **Eid mode**: automatic dates from the Hijri calendar (1 Shawwal, 10 Dhu al-Hijjah) or
  manual dates; **Eid prayer times** (set the official time; otherwise "sunrise + 20 min" is
  shown and marked *approx.*); countdown days; greeting text in English and Arabic.

## Display
Theme (Midnight Teal, Desert Night, Emerald, High contrast), 24-hour clock, seconds, clock
style, animation (full/reduced/off), brightness, overscan margin, numerals (0123 / ٠١٢٣),
bilingual names, burn-in protection, the small "how to watch TV" line (English and Urdu), pre-prayer window, prayer-time screen and its duration,
prayer-in-progress and after-prayer durations, calm display during prayer.

## Next 7 days (1.9)
Press OK on the remote → **Prayer times: next 7 days**. One row per day (today in gold) with Fajr, sunrise,
Dhuhr, Asr, Maghrib and Isha; on Fridays the Dhuhr column shows the first Jumu'ah time. LEFT / RIGHT shows
the following weeks (up to 4 ahead), BACK closes. Times use the same settings as the main screen.

## Family messages (1.8)
Phone panel → **Family message**: type a short note (up to 200 characters), your name, and how long it should
stay (1 hour … 1 week), then **Send to TV**. It appears straight away as a gold band on the main screen
("From Ali · …"), also in large-text mode; up to 5 messages take turns every 12 seconds. It is hidden on the
adhan/prayer screens and in night mode's minimal/dark styles, and disappears on its own when it expires.
Remove one from the phone panel (Delete), from Settings → Extras → Family messages, or press OK on the remote
and choose **Hide family messages** in the menu.

## Large text (1.7)
One switch: Settings → Display → **Large text**, or simply Menu → **Large text: turn on / turn off**
(also in the phone panel). The main screen then shows only the clock, the date (weekday, Hijri and
Gregorian), the next prayer with its time and countdown, and the five prayer times in big cells — no
verses, weather or extra lines. On Fridays the Jumu'ah cell shows the first Jumu'ah time. The adhan,
iqamah and prayer-in-progress screens, night mode and backgrounds work as before.

## Theme & layout
Settings → **Theme & layout** (or the phone panel → *Theme & layout*). There is no fixed layout:
- **Ready-made theme** sets everything at once (layout, accent and background):
  Classic · Focus (large) · Masjid board · Night mosque · Purple halo · Golden lantern · Aurora timeline.
- Then change any part; the theme becomes **Custom**:
  - **Clock position**: side (clock left, next prayer right; mirrored in Arabic/Urdu) or centre.
  - **Next prayer style**: arch, glass card, gold frame, ring (progress over the last 3 hours), large text.
  - **Prayer times style**: strip, table (masjid board with Adhan and Iqamah rows), timeline,
    grid (cards in two rows), arches.
  - **Verse / reminder position**: under the clock, above the prayer times, or hidden.
  - **Accent colour**: theme colour, gold, teal, purple, rose, green.
Every style keeps the iqamah times visible. Choosing a ready-made theme replaces the background;
pick another background afterwards on the Background page if you like.

## Extras (1.4)
Settings → **Extras**:
- **Special Islamic days on screen**: a small gold label next to the status line on Islamic New Year,
  Ashura, the first day of Ramadan, the last ten nights, Day of Arafah, the Days of Tashreeq and the
  White Days (13–15 of each month); the day before an important day it says "Tomorrow: …".
  Dates follow the Hijri adjustment (Settings → Prayer times). Names only — no text is added about them.
- **Second city clock**: pick a city to show its local time and next prayer in the top bar.
Settings → **Audio** → **Iqamah reminder chime**: a soft chime 1–15 minutes before each iqamah
(works even when the adhan sound is off; respects "mute at night").
Menu → **Islamic calendar**: the Hijri month with Gregorian dates (LEFT/RIGHT change month) and the next
special days with a countdown in days.
Updates: when a new version is published, the TV downloads it quietly; the menu then starts with
**Install update** (press OK twice).

## Khutbah (1.5)
Only plays what **you** add — nothing is bundled and no broadcaster's stream is built in (for example,
TV channels such as QTV own their broadcasts; add a link only if you have permission to use it).
- **Sources** (up to 8): an **https** link to an MP3/M4A file, a live audio stream (incl. HLS), a playlist
  (`.m3u`/`.pls`, the first entry plays) or a podcast feed (RSS/Atom, the newest episode plays); or a
  **recording uploaded** from the phone panel (mp3/m4a/ogg/wav, max 40 MB). Plain `http://` links are refused.
- Settings → **Khutbah**: choose the source, **Listen now**, add a link (typed with the remote), remove a
  source, **Play automatically on Friday** at a set time (default 12:45), and the khutbah volume.
- Menu → **Listen to khutbah** (shown once a source exists). A full-screen player shows the source, elapsed
  time, clock and next prayer. **OK or BACK stops it**; LEFT/RIGHT switch to the other sources.
- It plays as media with audio focus (pauses for other apps taking focus), stops on its own after 3 hours,
  and the adhan/iqamah chime still work as before.

## Background
Settings → **Background** (or the phone panel):
- **Geometric pattern** (default) with adjustable **pattern strength** (off, subtle, medium, strong).
- **Drawn scene**: mosque at dusk, night sky with crescent, desert dunes, arches, dawn, mosque by the
  water, purple halo, golden lanterns, aurora — or
  **Changes with prayer times** (dawn at Fajr, day, golden afternoon from Asr, sunset at
  Maghrib, night from Isha). All scenes are original drawings, kept low and dark so text stays readable.
- **My photos**: upload up to 8 JPEG/PNG/WebP photos (≤ 8 MB) in the phone panel → *Background
  photos*. Adjustable darkening, soft focus, and *change photo every* N minutes (or never).
- **Plain colour**: theme, black, navy, green or maroon, with optional pattern.
The High-contrast theme always uses a plain black background.

## Night mode
Automatic window (default 23:00–05:00), style (dimmed / minimal / dark screen), night
brightness, and **wake before Fajr** (default 30 min). Night mode never activates during
adhan, iqamah or prayer states. The dark-screen style only applies when explicitly chosen.

## Language
English, العربية or **اردو** (full right-to-left layout, Urdu dates and Hijri month names).

## Content & announcements
**Qur'an script**: Madinah (Uthmani) or **IndoPak (South Asian)** as in Qur'ans printed in
Pakistan/India. Toggle Qur'an verses, du'a, dhikr, reminders and announcements; translation on/off;
rotation speed. Announcements (English and optional Arabic, optional date window) can be
added on the TV or from the phone panel.

## Audio
**Spoken prayer names (1.6):** Settings → Audio → **Say the prayer name**. At each adhan time the TV says, for
example, "It is time for the Asr prayer" (Urdu: «عصر کی نماز کا وقت ہو گیا ہے», Arabic: «حان الآن وقت صلاة العصر»;
on Fridays it says Jumu'ah). It uses the TV's own text-to-speech voice: **Voice language** = same as the app,
Urdu, Arabic or English. If the TV has no voice for that language English is used; if it has no voice at all
nothing is spoken. The settings page shows which case applies; voices can be added in the TV's Android settings
(Text-to-speech). It works with or without the adhan sound — when the adhan is on, the name is spoken first and
the adhan follows. It follows the per-prayer switches and "Silent in night mode". **Test voice** says it once.

Off by default. When enabled: built-in gentle chime or an uploaded adhan recording (upload
from the phone panel). A **separate Fajr adhan** can also be uploaded (phone panel → Fajr
adhan); if none is uploaded, Fajr uses the regular adhan. Also: per-prayer selection, relative volume, silent during night mode, test
button. Audio plays only at the adhan moment (never replayed after a restart).

## Weather
On/off, refresh interval (15–360 min), °C/°F, humidity, service URL and optional API key
(Open-Meteo compatible). If unavailable, the last data is shown with a small "offline"
mark; after 24 h it is hidden. The prayer display never depends on weather.

## Kiosk & security
See INSTALL_MI_BOX.md §4–5 (kiosk, auto-start, Home app, PIN, recovery). Also: run the
first-time setup again, reset all settings.

## Phone admin panel
1. **Settings → Phone admin panel → Allow phone admin on this Wi-Fi**.
2. On a phone on the same network open the address shown (e.g. `http://192.168.1.50:8080`).
3. Enter the 6-digit pairing code shown on the TV.

The panel edits location, prayer method and offsets, iqamah, Jumu'ah, Ramadan/Eid, display,
night mode, content, announcements, audio (including uploading an adhan file), khutbah sources
(links and uploaded recordings), family messages and weather.
It cannot change the kiosk PIN or the panel itself. The service is also advertised via
DNS-SD as "SalahView" (`_http._tcp`); a plain `salahview.local` host name is **not**
guaranteed to resolve on every phone/router, so the TV always shows its IP address.

## Updates (sideloaded version)
SalahView checks GitHub for a newer version every 12 hours when online (Settings → About →
*Check for updates automatically*). When one exists, a small notice appears at the top of the
prayer screen: press **OK → Install update**. The first time, Android asks you to allow
SalahView to install apps; allow it, press BACK and choose *Install update* again. Android then
shows its own install confirmation. Settings are kept. Only a normal request to GitHub is
made; no data is sent.

## Using only the TV's remote
See INSTALL_MI_BOX.md §3b (HDMI-CEC / Samsung Anynet+). The menu also opens with INFO or the
coloured A/B/C/D buttons.

## Watch TV (switching back to normal TV channels)
Menu → **Watch TV** shows, in English and Urdu, how to switch the television back to normal
channels with the TV's own remote (SOURCE → TV), with a picture of the button. An app on the
TV box is not allowed to switch the television's input itself (Android reserves HDMI-CEC
control for the system), so this is guidance rather than an automatic switch. The same hint is
shown as a small line at the bottom of the prayer screen (Settings → Display to hide it).

## Preview modes
Menu → **Preview modes**: jump to Fajr/Dhuhr/Maghrib/Isha adhan, sunrise countdown, pre-prayer,
iqamah countdown, prayer in progress, after prayer, midnight transition, Jumu'ah, Ramadan
fasting/iftar/suhoor, Eid countdown/day, night mode, offline. A "PREVIEW" badge is shown;
Menu → **Exit preview** returns to real time. Real settings are never modified.
