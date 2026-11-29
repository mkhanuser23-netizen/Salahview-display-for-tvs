#!/usr/bin/env python3
"""Generates SalahView's launcher icon, splash icon, TV banner and Play Store graphics.

The mark is an original eight-pointed star (khatam) with a crescent, drawn from geometry.
Run from the repo root:  python3 tools/generate_brand_assets.py
Requires Pillow. Fonts are read from app/src/main/res/font.
"""
import math, os
from PIL import Image, ImageDraw, ImageFont, ImageFilter

ROOT = os.path.join(os.path.dirname(__file__), '..')
RES = os.path.join(ROOT, 'app', 'src', 'main', 'res')
STORE = os.path.join(ROOT, 'docs', 'store')
GOLD = (212, 178, 106)
BG1 = (6, 18, 25)
BG2 = (14, 52, 62)

def star_points(cx, cy, r):
    inner = r * math.cos(math.radians(45)) / math.cos(math.radians(22.5))
    pts = []
    for k in range(16):
        ang = math.radians(-90 + k * 22.5)
        rr = r if k % 2 == 0 else inner
        pts.append((cx + rr * math.cos(ang), cy + rr * math.sin(ang)))
    return pts

def vector_path(cx, cy, r):
    p = star_points(cx, cy, r)
    return 'M' + ' L'.join(f'{x:.2f},{y:.2f}' for x, y in p) + ' Z'

def crescent_path(cx, cy, r):
    # Outer arc (full circle radius r) minus a circle of radius r*0.82 offset right.
    r2 = r * 0.82
    off = r * 0.42
    # Intersection points of the two circles
    d = off
    a = (r * r - r2 * r2 + d * d) / (2 * d)
    h = math.sqrt(max(r * r - a * a, 0))
    x0, y0 = cx + a, cy - h
    x1, y1 = cx + a, cy + h
    return (f'M{x0:.2f},{y0:.2f} A{r:.2f},{r:.2f} 0 1,0 {x1:.2f},{y1:.2f} '
            f'A{r2:.2f},{r2:.2f} 0 1,1 {x0:.2f},{y0:.2f} Z')

def write(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        f.write(text)

def vectors():
    fg = f'''<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
    <path android:fillColor="#D4B26A" android:pathData="{vector_path(54, 54, 30)}"/>
    <path android:fillColor="#0A2430" android:pathData="{vector_path(54, 54, 24.5)}"/>
    <path android:fillColor="#D4B26A" android:pathData="{crescent_path(52, 54, 11)}"/>
</vector>
'''
    write(os.path.join(RES, 'drawable', 'ic_launcher_foreground.xml'), fg)
    write(os.path.join(RES, 'drawable', 'ic_splash.xml'), fg)
    write(os.path.join(RES, 'mipmap-anydpi-v26', 'ic_launcher.xml'), '''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/icon_bg"/>
    <foreground android:drawable="@drawable/ic_launcher_foreground"/>
    <monochrome android:drawable="@drawable/ic_launcher_foreground"/>
</adaptive-icon>
''')

def gradient(w, h):
    img = Image.new('RGB', (w, h), BG1)
    px = img.load()
    for y in range(h):
        for x in range(w):
            t = max(0.0, 1 - math.hypot((x - w * 0.25) / w, (y - h * 0.5) / h) * 1.6)
            px[x, y] = tuple(int(BG1[i] + (BG2[i] - BG1[i]) * t) for i in range(3))
    return img

def draw_mark(img, cx, cy, r):
    d = ImageDraw.Draw(img)
    d.polygon(star_points(cx, cy, r), fill=GOLD)
    d.polygon(star_points(cx, cy, r * 24.5 / 30), fill=(10, 36, 48))
    cr = r * 11 / 30
    ccx = cx - r * 2 / 30
    mask = Image.new('L', img.size, 0)
    md = ImageDraw.Draw(mask)
    md.ellipse([ccx - cr, cy - cr, ccx + cr, cy + cr], fill=255)
    r2, off = cr * 0.82, cr * 0.42
    md.ellipse([ccx + off - r2, cy - r2, ccx + off + r2, cy + r2], fill=0)
    img.paste(Image.new('RGB', img.size, GOLD), (0, 0), mask)

def font(name, size):
    return ImageFont.truetype(os.path.join(RES, 'font', name), size)

def banner(w, h, path, subtitle=True):
    s = 4  # supersample
    img = gradient(w * s // 4, h * s // 4).resize((w * s, h * s))
    draw_mark(img, h * s * 0.42, h * s * 0.5, h * s * 0.25)
    d = ImageDraw.Draw(img)
    title = font('outfit_300.ttf', int(h * s * 0.18))
    d.text((h * s * 0.80, h * s * 0.53), 'SalahView', font=title, fill=(238, 243, 242), anchor='lm' if not subtitle else 'ls')
    if subtitle:
        sub = font('outfit_400.ttf', int(h * s * 0.07))
        d.text((h * s * 0.82, h * s * 0.65), 'PRAYER TIMES  ·  TV', font=sub, fill=GOLD, anchor='lm')
    img = img.resize((w, h), Image.LANCZOS)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path, optimize=True)

def icon_png(size, path):
    s = 4
    img = Image.new('RGB', (size * s, size * s), (10, 36, 48))
    draw_mark(img, size * s / 2, size * s / 2, size * s * 0.33)
    img.resize((size, size), Image.LANCZOS).save(path, optimize=True)

if __name__ == '__main__':
    vectors()
    banner(320, 180, os.path.join(RES, 'drawable-xhdpi', 'tv_banner.png'))
    os.makedirs(STORE, exist_ok=True)
    banner(1280, 720, os.path.join(STORE, 'tv-banner-1280x720.png'))
    banner(1024, 500, os.path.join(STORE, 'feature-graphic-1024x500.png'))
    icon_png(512, os.path.join(STORE, 'icon-512.png'))
    for dens, px in {'mdpi': 48, 'hdpi': 72, 'xhdpi': 96, 'xxhdpi': 144, 'xxxhdpi': 192}.items():
        d = os.path.join(RES, f'mipmap-{dens}')
        os.makedirs(d, exist_ok=True)
        icon_png(px, os.path.join(d, 'ic_launcher.png'))
    print('brand assets generated')
