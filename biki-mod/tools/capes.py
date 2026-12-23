"""Draws the animated cape frames (64x32 Minecraft cape layout)."""
import math, random
from pathlib import Path
from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/biki_mod/textures/cape"
FRAMES = 16
B = ["####.", "#...#", "#...#", "####.", "#...#", "#...#", "####."]

def mix(a, b, f):
    return tuple(int(a[i] + (b[i] - a[i]) * f) for i in range(3))

def nebula(x, y, t):
    wave = math.sin(x * 0.55 + t) + math.sin(y * 0.4 - t + x * 0.2)
    return mix((24, 8, 60), (150, 80, 255), max(0, min(1, 0.35 + wave * 0.28)))

def sunset(x, y, t):
    base = mix((255, 170, 70), (120, 30, 110), y / 15)
    if y > 9 and math.sin(x * 0.9 + t + y * 1.7) > 0.55:
        base = mix(base, (255, 225, 150), 0.6)
    return base

def face(img, ox, t, kind):
    for y in range(16):
        for x in range(10):
            img.putpixel((ox + x, 1 + y), (nebula if kind == "nebula" else sunset)(x, y, t) + (255,))
    if kind == "nebula":
        rnd = random.Random(7)
        for i in range(9):
            x, y = rnd.randrange(10), rnd.randrange(16)
            glow = 0.5 + 0.5 * math.sin(t * 2 + i * 1.3)
            img.putpixel((ox + x, 1 + y), mix((90, 60, 170), (255, 255, 255), glow) + (255,))
    for j, row in enumerate(B):
        for i, c in enumerate(row):
            if c == "#":
                shine = max(0, math.sin(t - (i + j) * 0.5))
                img.putpixel((ox + 2 + i, 5 + j), mix((225, 215, 255) if kind == "nebula" else (255, 244, 220), (255, 255, 255), shine) + (255,))

for kind in ("nebula", "sunset"):
    for n in range(FRAMES):
        t = 2 * math.pi * n / FRAMES
        img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        edge = (60, 30, 110, 255) if kind == "nebula" else (110, 30, 90, 255)
        d.rectangle([0, 1, 21, 16], fill=edge)   # sides, front and back
        d.rectangle([1, 0, 20, 0], fill=edge)    # top and bottom
        face(img, 1, t, kind)
        face(img, 12, t, kind)
        img.save(OUT / f"bk-cape-{kind}_{n}.png")
print("OK")
