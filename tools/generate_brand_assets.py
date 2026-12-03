#!/usr/bin/env python3
"""Generates SalahView's launcher icon, splash icon, TV banner and Play Store graphics.

The mark (1.4): an arched window (mihrab) with a crescent inside and five dots beneath it,
one for each daily prayer, the middle one larger (the next prayer). Drawn from geometry.
Run from the repo root:  python3 tools/generate_brand_assets.py
Requires Pillow. Fonts are read from app/src/main/res/font.
The same geometry is drawn in Compose by ui/components/BrandMark.kt.
"""
import math, os
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.join(os.path.dirname(__file__), '..')
RES = os.path.join(ROOT, 'app', 'src', 'main', 'res')
STORE = os.path.join(ROOT, 'docs', 'store')
GOLD = (233, 196, 120)
INNER = (19, 62, 76)
BG1 = (5, 16, 24)
BG2 = (14, 58, 70)
ICON_BG = (9, 33, 44)

# --- geometry in the 108×108 adaptive-icon viewport (safe zone: r 33 around 54,54) ---
OUTER = [('M', 35, 81), ('L', 35, 53), ('C', 35, 40, 45, 31, 54, 23), ('C', 63, 31, 73, 40, 73, 53), ('L', 73, 81), ('Z',)]
INNER_ARCH = [('M', 39.5, 81), ('L', 39.5, 53.5), ('C', 39.5, 43, 47, 35.5, 54, 29), ('C', 61, 35.5, 68.5, 43, 68.5, 53.5), ('L', 68.5, 81), ('Z',)]
CRESCENT = (54, 50, 9.5)  # cx, cy, r — circle minus a circle offset to the right
DOTS = [(43, 71.5, 1.9), (48.5, 69.3, 1.9), (54, 68.5, 2.9), (59.5, 69.3, 1.9), (65, 71.5, 1.9)]

def path_d(cmds):
    out = []
    for c in cmds:
        out.append(c[0] + ','.join(f'{v:g}' for v in c[1:]) if len(c) > 1 else c[0])
    return ' '.join(out)

def crescent_path(cx, cy, r):
    r2, off = r * 0.82, r * 0.42
    a = (r * r - r2 * r2 + off * off) / (2 * off)
    h = math.sqrt(max(r * r - a * a, 0))
    x0, y0, x1, y1 = cx + a, cy - h, cx + a, cy + h
    return (f'M{x0:.2f},{y0:.2f} A{r:.2f},{r:.2f} 0 1,0 {x1:.2f},{y1:.2f} '
            f'A{r2:.2f},{r2:.2f} 0 1,1 {x0:.2f},{y0:.2f} Z')

def circle_path(cx, cy, r):
    return f'M{cx - r:.2f},{cy:.2f} a{r:.2f},{r:.2f} 0 1,0 {2 * r:.2f},0 a{r:.2f},{r:.2f} 0 1,0 {-2 * r:.2f},0 Z'

def hexc(c):
    return '#FF%02X%02X%02X' % c

def write(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        f.write(text)

def vectors():
    dots = ''.join(f'\n    <path android:fillColor="{hexc(GOLD)}" android:pathData="{circle_path(*d)}"/>' for d in DOTS)
    head = '''<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">'''
    fg = f'''{head}
    <path android:fillColor="{hexc(GOLD)}" android:pathData="{path_d(OUTER)}"/>
    <path android:fillColor="{hexc(INNER)}" android:pathData="{path_d(INNER_ARCH)}"/>
    <path android:fillColor="{hexc(GOLD)}" android:pathData="{crescent_path(*CRESCENT)}"/>{dots}
</vector>
'''
    mono = f'''{head}
    <path android:fillColor="#FFFFFFFF" android:fillType="evenOdd" android:pathData="{path_d(OUTER)} {path_d(INNER_ARCH)}"/>
    <path android:fillColor="#FFFFFFFF" android:pathData="{crescent_path(*CRESCENT)}"/>{dots.replace(hexc(GOLD), '#FFFFFFFF')}
</vector>
'''
    write(os.path.join(RES, 'drawable', 'ic_launcher_foreground.xml'), fg)
    write(os.path.join(RES, 'drawable', 'ic_launcher_monochrome.xml'), mono)
    write(os.path.join(RES, 'drawable', 'ic_splash.xml'), fg)
    write(os.path.join(RES, 'mipmap-anydpi-v26', 'ic_launcher.xml'), '''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/icon_bg"/>
    <foreground android:drawable="@drawable/ic_launcher_foreground"/>
    <monochrome android:drawable="@drawable/ic_launcher_monochrome"/>
</adaptive-icon>
''')

# --- raster ---
def sample(cmds, ox, oy, k):
    pts, cur = [], (0, 0)
    for c in cmds:
        if c[0] in 'ML':
            cur = (c[1], c[2]); pts.append(cur)
        elif c[0] == 'C':
            x0, y0 = cur
            x1, y1, x2, y2, x3, y3 = c[1:]
            for i in range(1, 25):
                t = i / 24
                u = 1 - t
                pts.append((u**3 * x0 + 3 * u * u * t * x1 + 3 * u * t * t * x2 + t**3 * x3,
                            u**3 * y0 + 3 * u * u * t * y1 + 3 * u * t * t * y2 + t**3 * y3))
            cur = (x3, y3)
    return [(ox + (x - 54) * k, oy + (y - 54) * k) for x, y in pts]

def draw_mark(img, cx, cy, size):
    """Draws the mark centred at (cx, cy); `size` = pixels per 108-unit viewport."""
    k = size / 108
    d = ImageDraw.Draw(img)
    d.polygon(sample(OUTER, cx, cy, k), fill=GOLD)
    d.polygon(sample(INNER_ARCH, cx, cy, k), fill=INNER)
    ccx, ccy, r = CRESCENT
    X, Y, R = cx + (ccx - 54) * k, cy + (ccy - 54) * k, r * k
    d.ellipse([X - R, Y - R, X + R, Y + R], fill=GOLD)
    r2, off = R * 0.82, R * 0.42
    d.ellipse([X + off - r2, Y - r2, X + off + r2, Y + r2], fill=INNER)
    for x, y, rr in DOTS:
        X, Y, R = cx + (x - 54) * k, cy + (y - 54) * k, rr * k
        d.ellipse([X - R, Y - R, X + R, Y + R], fill=GOLD)

def gradient(w, h, cx=0.3):
    img = Image.new('RGB', (w, h), BG1)
    px = img.load()
    for y in range(h):
        for x in range(w):
            t = max(0.0, 1 - math.hypot((x - w * cx) / w, (y - h * 0.5) / h) * 1.5)
            px[x, y] = tuple(int(BG1[i] + (BG2[i] - BG1[i]) * t) for i in range(3))
    return img

def font(name, size):
    return ImageFont.truetype(os.path.join(RES, 'font', name), size)

def banner(w, h, path, subtitle=True):
    s = 4
    img = gradient(w // 4, h // 4).resize((w * s, h * s), Image.BICUBIC)
    H = h * s
    draw_mark(img, H * 0.42, H * 0.5, H * 1.05)
    d = ImageDraw.Draw(img)
    title = font('outfit_400.ttf', int(H * 0.2))
    x = H * 0.80
    y = H * 0.55 if subtitle else H * 0.6
    d.text((x, y), 'Salah', font=title, fill=(240, 244, 243), anchor='ls')
    d.text((x + d.textlength('Salah', font=title), y), 'View', font=title, fill=GOLD, anchor='ls')
    if subtitle:
        sub = font('outfit_500.ttf', int(H * 0.065))
        d.text((x + H * 0.01, H * 0.67), 'P R A Y E R   T I M E S', font=sub, fill=(170, 196, 196), anchor='lm')
    img.resize((w, h), Image.LANCZOS).save(path, optimize=True)

def icon_png(size, path, round_=False):
    s = 4
    img = Image.new('RGB', (size * s, size * s), ICON_BG)
    draw_mark(img, size * s / 2, size * s / 2, size * s * 1.2)
    img = img.resize((size, size), Image.LANCZOS)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path, optimize=True)

if __name__ == '__main__':
    vectors()
    banner(320, 180, os.path.join(RES, 'drawable-xhdpi', 'tv_banner.png'))
    os.makedirs(STORE, exist_ok=True)
    banner(1280, 720, os.path.join(STORE, 'tv-banner-1280x720.png'))
    banner(1024, 500, os.path.join(STORE, 'feature-graphic-1024x500.png'))
    icon_png(512, os.path.join(STORE, 'icon-512.png'))
    for dens, px in {'mdpi': 48, 'hdpi': 72, 'xhdpi': 96, 'xxhdpi': 144, 'xxxhdpi': 192}.items():
        icon_png(px, os.path.join(RES, f'mipmap-{dens}', 'ic_launcher.png'))
    print('brand assets generated')
