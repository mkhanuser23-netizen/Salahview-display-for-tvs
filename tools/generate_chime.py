#!/usr/bin/env python3
"""Synthesizes SalahView's built-in gentle notification chime (original, no samples).
Three soft bell tones with inharmonic partials and exponential decay; 22.05 kHz mono WAV.
Output: app/src/main/res/raw/chime.wav
"""
import math, os, struct, wave

RATE = 22050
DUR = 5.0
notes = [(0.00, 659.25), (0.55, 523.25), (1.10, 440.00)]  # E5, C5, A4
partials = [(1.0, 1.0), (2.0, 0.35), (2.76, 0.18), (5.4, 0.06)]
n = int(RATE * DUR)
buf = [0.0] * n
for start, f in notes:
    s0 = int(start * RATE)
    for i in range(s0, n):
        t = (i - s0) / RATE
        attack = min(1.0, t / 0.008)
        v = 0.0
        for mult, amp in partials:
            v += amp * math.exp(-t * (1.6 + mult * 0.9)) * math.sin(2 * math.pi * f * mult * t)
        buf[i] += 0.28 * attack * v
peak = max(abs(x) for x in buf)
fade = int(0.3 * RATE)
out = os.path.join(os.path.dirname(__file__), '..', 'app', 'src', 'main', 'res', 'raw', 'chime.wav')
with wave.open(out, 'wb') as w:
    w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE)
    frames = bytearray()
    for i, x in enumerate(buf):
        g = 1.0 if i < n - fade else (n - i) / fade
        frames += struct.pack('<h', int(x / peak * 0.8 * g * 32767))
    w.writeframes(bytes(frames))
print('chime written', os.path.getsize(out), 'bytes')
