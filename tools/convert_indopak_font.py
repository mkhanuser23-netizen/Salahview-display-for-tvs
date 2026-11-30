#!/usr/bin/env python3
"""Prepares the IndoPak Qur'an font for Android.

Source: "QMH IndoPak" (DigitalKhatt IndoPak by Amine Anane, SIL OFL 1.1, as modified and
packaged in the quran-madina-html npm package). The source uses CFF2 outlines, which older
Android versions cannot render, so outlines are converted to TrueType quadratics and the
font is subset to the characters used by SalahView's content pack (all OpenType layout
features retained).

Usage: python3 tools/convert_indopak_font.py <indopak-qmh.woff2> <content_pack.json> <out.ttf>
"""
import json, sys
from fontTools.ttLib import TTFont, newTable
from fontTools.pens.cu2quPen import Cu2QuPen
from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools import subset

src, pack_path, out = sys.argv[1:4]
font = TTFont(src)
font.flavor = None

# --- CFF2 -> glyf ---------------------------------------------------------------
glyph_order = font.getGlyphOrder()
glyph_set = font.getGlyphSet()
glyf = newTable("glyf"); glyf.glyphOrder = glyph_order; glyf.glyphs = {}
for name in glyph_order:
    pen = TTGlyphPen(glyph_set)
    try:
        glyph_set[name].draw(Cu2QuPen(pen, max_err=1.0, reverse_direction=True))
        glyf.glyphs[name] = pen.glyph()
    except Exception:
        glyf.glyphs[name] = TTGlyphPen(None).glyph()
font["glyf"] = glyf
font["loca"] = newTable("loca")
del font["CFF2"]
if "VORG" in font: del font["VORG"]
font["maxp"].tableVersion = 0x00010000
for attr in ("maxZones", "maxTwilightPoints", "maxStorage", "maxFunctionDefs", "maxInstructionDefs",
             "maxStackElements", "maxSizeOfInstructions", "maxComponentElements"):
    setattr(font["maxp"], attr, 0)
font["maxp"].maxZones = 1
font["post"].formatType = 2.0
font["post"].extraNames = []; font["post"].mapping = {}
font["head"].glyphDataFormat = 0
font.sfntVersion = "\x00\x01\x00\x00"
tmp = out + ".full.ttf"
font.save(tmp)

# --- subset to the characters actually used -------------------------------------
pack = json.load(open(pack_path, encoding="utf-8"))
chars = set()
for it in pack["items"]:
    chars.update(it.get("arabicIndoPak", ""))
chars.update("٠١٢٣٤٥٦٧٨٩۝ ")
opts = subset.Options()
opts.layout_features = ["*"]
opts.name_IDs = ["*"]; opts.name_languages = ["*"]
opts.notdef_outline = True
opts.glyph_names = False
opts.hinting = False
f = TTFont(tmp)
s = subset.Subsetter(opts)
s.populate(unicodes=[ord(c) for c in chars])
s.subset(f)
f.save(out)
import os
os.remove(tmp)
print("wrote", out, os.path.getsize(out), "bytes,", len(chars), "characters")
