#!/usr/bin/env python3
"""Builds app/src/main/assets/content/content_pack.json.

Qur'an text and English translation are extracted VERBATIM from the `quran-json`
npm package (v3.1.2, CC-BY-SA-4.0, https://github.com/risan/quran-json):
  * Arabic: Uthmani script, The Noble Qur'an Encyclopedia (quranenc.com / KFGQPC)
  * English: Saheeh International, via tanzil.net
Nothing is typed by hand except the general dhikr phrases and etiquette reminders,
which make no claims about sources. No hadith are included.

IndoPak script (optional 2nd argument): the same verses in the South Asian (IndoPak) script
are taken verbatim from the `quran-madina-html` npm package (v2.2.2, IndoPak-15 layout data,
Tanzil-derived text adapted by DigitalKhatt; Waqf General Public License 2.0). Each verse is
checked against its own ayah-number marker before it is used.

Usage: python3 tools/build_content_pack.py <quran-json package dir> [<quran-madina-html package dir>]
"""
import json, os, sys

pkg = sys.argv[1]
madina = sys.argv[2] if len(sys.argv) > 2 else None
quran = json.load(open(os.path.join(pkg, 'dist', 'quran_en.json'), encoding='utf-8'))
surah = {c['id']: c for c in quran}
AR_DIGITS = str.maketrans('0123456789', '٠١٢٣٤٥٦٧٨٩')
# The source uses KFGQPC font-specific code points for the "open" (iqlab/ikhfa) tanween.
# Map them to the standard Unicode characters (U+08F0..U+08F2) so any Unicode-compliant
# Qur'anic font (Amiri Quran here) renders them correctly. Encoding only; text unchanged.
KFGQPC_TO_UNICODE = str.maketrans({'\u0657': '\u08F0', '\u065E': '\u08F1', '\u0656': '\u08F2'})

def verses(ref):
    s, rng = ref.split(':')
    s = int(s)
    a, b = (rng.split('-') + [None])[:2]
    a = int(a); b = int(b) if b else a
    vs = [v for v in surah[s]['verses'] if a <= v['id'] <= b]
    assert len(vs) == b - a + 1, ref
    multi = b > a
    ar = ' '.join(v['text'].translate(KFGQPC_TO_UNICODE) + ' ﴿' + str(v['id']).translate(AR_DIGITS) + '﴾' for v in vs)
    en = ' '.join((f"({v['id']}) " if multi else '') + v['translation'] for v in vs)
    return s, ar, en

ITEMS = [
    # (reference, type, contexts)
    ('2:152', 'QURAN', ['GENERAL']),
    ('2:153', 'QURAN', ['GENERAL', 'SALAH']),
    ('2:186', 'QURAN', ['GENERAL', 'RAMADAN']),
    ('13:28', 'QURAN', ['GENERAL']),
    ('39:53', 'QURAN', ['GENERAL']),
    ('40:60', 'QURAN', ['GENERAL']),
    ('94:5-6', 'QURAN', ['GENERAL']),
    ('2:45', 'QURAN', ['GENERAL', 'SALAH']),
    ('33:41-42', 'QURAN', ['GENERAL']),
    ('112:1-4', 'QURAN', ['GENERAL']),
    ('20:14', 'QURAN', ['SALAH']),
    ('2:238', 'QURAN', ['SALAH']),
    ('11:114', 'QURAN', ['SALAH']),
    ('23:1-2', 'QURAN', ['SALAH']),
    ('29:45', 'QURAN', ['SALAH']),
    ('62:9', 'QURAN', ['FRIDAY']),
    ('62:10', 'QURAN', ['FRIDAY']),
    ('2:183', 'QURAN', ['RAMADAN']),
    ('97:1-3', 'QURAN', ['RAMADAN']),
    ('87:14-15', 'QURAN', ['EID']),
    ('108:1-3', 'QURAN', ['EID']),
    ('22:37', 'QURAN', ['EID']),
    # Supplications taken directly from the Qur'an
    ('2:201', 'DUA', ['GENERAL']),
    ('3:8', 'DUA', ['GENERAL']),
    ('7:23', 'DUA', ['GENERAL']),
    ('14:40', 'DUA', ['GENERAL', 'SALAH']),
    ('14:41', 'DUA', ['GENERAL']),
    ('17:24', 'DUA', ['GENERAL']),
    ('25:74', 'DUA', ['GENERAL']),
    ('23:118', 'DUA', ['GENERAL']),
    ('20:25-28', 'DUA', ['GENERAL']),
    ('21:87', 'DUA', ['GENERAL', 'NIGHT']),
]

DHIKR = [
    ('سُبْحَانَ اللَّهِ', 'SubhanAllah — Glory be to Allah'),
    ('الْحَمْدُ لِلَّهِ', 'Alhamdulillah — All praise is due to Allah'),
    ('اللَّهُ أَكْبَرُ', 'Allahu Akbar — Allah is the Greatest'),
    ('لَا إِلَٰهَ إِلَّا اللَّهُ', 'La ilaha illa Allah — There is no deity except Allah'),
    ('أَسْتَغْفِرُ اللَّهَ', "Astaghfirullah — I seek Allah's forgiveness"),
    ('سُبْحَانَ اللَّهِ وَبِحَمْدِهِ', 'SubhanAllahi wa bihamdihi — Glory and praise be to Allah'),
    ('لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ', 'La hawla wa la quwwata illa billah — There is no power nor strength except through Allah'),
]

REMINDERS = [
    ('يرجى إغلاق الهاتف المحمول قبل الصلاة', 'Please silence your mobile phone before the prayer.', ['GENERAL', 'SALAH']),
    ('يرجى تسوية الصفوف وسد الفرج', 'Please straighten the rows and close the gaps.', ['SALAH']),
    ('حافظوا على نظافة المسجد', 'Please help keep the mosque clean.', ['GENERAL']),
    ('يرجى الحفاظ على الهدوء داخل المصلى', 'Kindly keep the prayer hall quiet.', ['GENERAL']),
    ('احرص على شرب الماء الكافي وقت السحور', 'Remember to drink enough water at suhoor.', ['RAMADAN']),
]

# --- IndoPak text: entries [sura-1, aya+1, page, parts] -----------------------------
indopak = {}
if madina:
    import glob
    for f in sorted(glob.glob(os.path.join(madina, 'assets', 'db', 'v2', 'IndoPak-15', 'juz-*.json'))):
        for e in json.load(open(f, encoding='utf-8'))['d']:
            key = (e[0] + 1, e[1] - 1)
            t = ' '.join(p['t'] for p in e[3] if p['t'])
            indopak[key] = (indopak.get(key, '') + ' ' + t).strip()

def indopak_verses(ref):
    s, rng = ref.split(':')
    s = int(s)
    a, b = (rng.split('-') + [None])[:2]
    a = int(a); b = int(b) if b else a
    out = []
    for v in range(a, b + 1):
        t = indopak.get((s, v), '')
        marker = '\u06DD' + str(v).translate(AR_DIGITS)
        assert marker in t, f'IndoPak text for {s}:{v} lacks its marker'
        out.append(t)
    return ' '.join(out)

items = []
for ref, typ, ctx in ITEMS:
    s, ar, en = verses(ref)
    items.append({
        'id': f"q{ref.replace(':', '-')}",
        'type': typ,
        'arabic': ar,
        'english': en,
        'reference': f"{surah[s]['transliteration']} {ref}",
        'referenceArabic': f"{surah[s]['name']} {ref.translate(AR_DIGITS)}",
        'source': 'quran',
        'contexts': ctx,
        **({'arabicIndoPak': indopak_verses(ref)} if madina else {}),
    })
for i, (ar, en) in enumerate(DHIKR):
    items.append({'id': f'dh{i+1}', 'type': 'DHIKR', 'arabic': ar, 'english': en, 'contexts': ['GENERAL', 'SALAH']})
for i, (ar, en, ctx) in enumerate(REMINDERS):
    items.append({'id': f'r{i+1}', 'type': 'REMINDER', 'arabic': ar, 'english': en, 'contexts': ctx})

pack = {
    'version': 1,
    'sources': {
        'quran': "Qur'an Arabic text: The Noble Qur'an Encyclopedia (quranenc.com, KFGQPC Uthmani). "
                 "English: Saheeh International (via tanzil.net). Packaged by quran-json (CC BY-SA 4.0). "
                 "IndoPak script: Tanzil-derived text and DigitalKhatt IndoPak font via quran-madina-html "
                 "(Waqf GPL 2.0; font SIL OFL 1.1)."
    },
    'items': items,
}
out = os.path.join(os.path.dirname(__file__), '..', 'app', 'src', 'main', 'assets', 'content', 'content_pack.json')
with open(out, 'w', encoding='utf-8') as f:
    json.dump(pack, f, ensure_ascii=False, indent=1)
print(f'wrote {len(items)} items to {os.path.normpath(out)}')
