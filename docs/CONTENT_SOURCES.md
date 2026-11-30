# Religious content: sources, accuracy and licences

SalahView does not invent religious content. Everything bundled is listed here.

## Prayer times
Calculated on the device with standard astronomical algorithms (J. Meeus, *Astronomical
Algorithms*) using the published parameters of each convention. The implementation is
cross-validated in `ReferenceCrossValidationTest` against the independent Adhan library
(Batoul Apps): 1,186,680 compared times, zero seconds difference. Local authorities may
apply their own adjustments; SalahView exposes per-prayer offsets for this.

## Hijri calendar
Umm al-Qura month lengths for AH 1300–1600 generated from the OpenJDK's official
`Hijrah-umalqura` data (verified for every day in the range). Outside that range the
arithmetical calendar is used. Local moon-sighting calendars may differ; an adjustment of
±3 days is provided.

## Qur'an (verses and du'a from the Qur'an)
- **Arabic**: Uthmani script from *The Noble Qur'an Encyclopedia* (quranenc.com,
  King Fahd Glorious Qur'an Printing Complex text).
- **English**: *Saheeh International* translation (Umm Muhammad / Al-Muntada), via tanzil.net.
- Packaged by **quran-json** v3.1.2 by Risan Bagja Pradana — **CC BY-SA 4.0**
  (licence text in `app/src/main/assets/licenses/`).
- Extraction is automated and verbatim (`tools/build_content_pack.py`); the only
  transformation is mapping three KFGQPC font-specific code points for "open tanween"
  (U+0657, U+065E, U+0656) to their standard Unicode equivalents (U+08F0–U+08F2) so a
  standard Qur'anic font (Amiri Quran) renders them correctly. Letters and marks are unchanged.
- Each item shows its sūrah and āyah reference on screen and is labelled "Qur'an" or
  "Du'a from the Qur'an".
- **Licensing note**: the Saheeh International translation is copyrighted; verify your
  permission before commercial distribution or replace the English text.

## Qur'an in the IndoPak (South Asian) script
Optional (Settings → Content → Qur'an script → IndoPak). The same verses in the script used by
Qur'ans printed in Pakistan and India:
- **Text**: IndoPak-15 layout data from the **quran-madina-html** npm package v2.2.2
  (Tarek Eldeeb; text from the Tanzil Project, IndoPak layout by DigitalKhatt) —
  **Waqf General Public License 2.0** (licence in `app/src/main/assets/licenses/`). Extracted
  verbatim by `tools/build_content_pack.py`; each verse is checked against its own numbered
  āyah marker before use.
- **Font**: "QMH IndoPak" — DigitalKhatt IndoPak by Amine Anane, **SIL OFL 1.1**, converted to
  TrueType outlines and subset by `tools/convert_indopak_font.py` so that older Android
  versions render it.
- Owners planning a commercial release should review the Waqf GPL terms.

## Dhikr
Short universal phrases (SubhanAllah, Alhamdulillah, Allahu Akbar, La ilaha illa Allah,
Astaghfirullah, SubhanAllahi wa bihamdihi, La hawla wa la quwwata illa billah) with plain
meanings. No virtues, counts or narrations are attributed to them.

## Hadith
**None are bundled**, to avoid unverified attributions. The content model supports a
`HADITH` type, but such items are rejected unless they carry a reference (e.g. collection
and number). Administrators who add hadith (e.g. as announcements) are responsible for
verifying them.

## Reminders
General etiquette notices (silence phones, straighten rows, keep the mosque clean, keep
quiet, drink water at suhoor), written in English and Arabic, with no religious claims.

## Fonts
Outfit, Noto Kufi Arabic and Amiri Quran — SIL Open Font License 1.1 (licence texts in
`app/src/main/assets/licenses/`).

## Audio
The built-in chime is synthesised by `tools/generate_chime.py` (original). No adhan
recording is bundled; owners may upload one they have rights to.
