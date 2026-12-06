#!/usr/bin/env python3
"""
Draws the Android launcher icon in the game's palette: the ace of spades and a
card back fanned on a dark spotlit background with a few gold sparkles.

Writes an adaptive icon (background + foreground layers, so launchers can mask
it to any shape), a one-colour version for Android 13 themed icons, and plain
icons for older Android versions; and the Play Store's 512x512 icon and 1024x500
feature graphic (the title lettering over a fan of cards) into the store folder.

Usage: python3 tools/make_icon.py [images dir, default assets/images] [res dir, default android/res]
       [store dir, default android/store]
(run make_art.py first; needs Pillow and NumPy)
"""
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, "..")
RES = os.path.join(ROOT, "android", "res")
IMAGES = os.path.join(ROOT, "assets", "images")
STORE = os.path.join(ROOT, "android", "store")
FEATURE_W, FEATURE_H = 1024, 500

S = 432  # 108 dp at xxxhdpi; the layers are drawn at this size and scaled down
DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}
WEBP = dict(format="WEBP", quality=90, method=6)  # the launcher icons: a sixth the size of PNG, and alike to the eye


def background(w=S, h=S, cx=0.5, cy=0.42, sparkles=26):
    y, x = np.mgrid[0:h, 0:w].astype(float)
    r = np.sqrt((x - w * cx) ** 2 + (y - h * cy) ** 2) / (max(w, h) * 0.62)
    light = np.clip(1 - r, 0, 1) ** 1.4
    dark, lit = np.array([22, 13, 9], float), np.array([104, 64, 40], float)
    img = dark + (lit - dark) * light[..., None]
    out = Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB").convert("RGBA")
    # a few soft gold sparkles
    rng = np.random.default_rng(3)
    glow = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(glow)
    for _ in range(sparkles):
        sx, sy = rng.uniform(0, w), rng.uniform(0, h)
        rad = rng.uniform(2, 7)
        a = int(rng.uniform(70, 170))
        d.ellipse([sx - rad, sy - rad, sx + rad, sy + rad], fill=(255, 205, 110, a))
    out.alpha_composite(glow.filter(ImageFilter.GaussianBlur(2.2)))
    return out


def rotated_card(card, height, angle):
    w = int(card.width * height / card.height)
    c = card.resize((w, height), Image.LANCZOS)
    return c.rotate(angle, resample=Image.BICUBIC, expand=True)


def card(rank, suit):
    """rank: column in the sheet (0 = ace), suit: row (0 clubs, 1 spades, 2 hearts, 3 diamonds)."""
    sheet = Image.open(os.path.join(IMAGES, "cards_hd.png")).convert("RGBA")
    w, h = sheet.width // 13, sheet.height // 4
    return sheet.crop((rank * w, suit * h, (rank + 1) * w, (suit + 1) * h))


def lay(layer, cards, h, cx, cy):
    """cards: (image, angle, dx, dy), drawn in order with soft shadows."""
    for img, angle, dx, dy in cards:
        c = rotated_card(img, h, angle)
        x, y = int(cx - c.width / 2 + dx), int(cy - c.height / 2 + dy)
        shadow = Image.new("RGBA", c.size, (0, 0, 0, 0))
        shadow.putalpha(c.getchannel("A").point(lambda v: int(v * 0.6)))
        layer.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(h * 0.04)), (x + h // 36, y + h // 21))
        layer.alpha_composite(c, (x, y))


def foreground():
    back = Image.open(os.path.join(IMAGES, "back_hd.png")).convert("RGBA")
    layer = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    lay(layer, ((back, 14, -34, 6), (card(0, 1), -9, 30, -2)), 214, S // 2, S // 2)  # inside the 66 dp safe zone
    return layer


def feature_graphic():
    out = background(FEATURE_W, FEATURE_H, cx=0.62, cy=0.45, sparkles=60)
    back = Image.open(os.path.join(IMAGES, "back_hd.png")).convert("RGBA")
    fan = [(back, 20, -110, 30), (card(12, 2), 10, -55, 6), (card(11, 3), 0, 0, -2), (card(10, 0), -10, 55, 6),
           (card(0, 1), -20, 110, 30)]
    lay(out, fan, 250, FEATURE_W * 0.75, FEATURE_H * 0.47)
    title = Image.open(os.path.join(ROOT, "assets", "images", "titleText.png")).convert("RGBA")  # hand-lettered, not generated
    tw = 420
    title = title.resize((tw, int(title.height * tw / title.width)), Image.LANCZOS)
    glow = Image.new("RGBA", out.size, (0, 0, 0, 0))
    glow.alpha_composite(title, (50, FEATURE_H // 2 - title.height // 2))
    shade = Image.new("RGBA", out.size, (0, 0, 0, 0))
    shade.putalpha(glow.getchannel("A").point(lambda v: int(v * 0.7)))
    out.alpha_composite(shade.filter(ImageFilter.GaussianBlur(8)), (3, 6))
    out.alpha_composite(glow)
    return out.convert("RGB")


def monochrome():
    """A spade silhouette for themed icons (Android tints it)."""
    img = Image.new("L", (S * 4, S * 4), 0)
    d = ImageDraw.Draw(img)
    cx, cy, s = S * 2, S * 2, S * 4 * 0.42

    def P(x, y):
        return (cx + x * s, cy + y * s)

    def circle(x, y, r):
        d.ellipse([cx + (x - r) * s, cy + (y - r) * s, cx + (x + r) * s, cy + (y + r) * s], fill=255)

    circle(-0.215, 0.08, 0.235)
    circle(0.215, 0.08, 0.235)
    d.polygon([P(-0.445, 0.02), P(0.445, 0.02), P(0, -0.5)], fill=255)
    d.polygon([P(-0.2, 0.18), P(0.2, 0.18), P(0, -0.1)], fill=255)
    d.polygon([P(0, 0.12), P(-0.17, 0.5), P(0.17, 0.5)], fill=255)
    out = Image.new("RGBA", (S, S), (255, 255, 255, 0))
    out.putalpha(img.resize((S, S), Image.LANCZOS))
    return out


def legacy(bg, fg, size):
    """For Android 7 and older: the middle 72 dp of the layers in a rounded square."""
    full = bg.copy()
    full.alpha_composite(fg)
    m = int(S * 18 / 108)
    crop = full.crop((m, m, S - m, S - m)).resize((size * 4, size * 4), Image.LANCZOS)
    mask = Image.new("L", crop.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, crop.width - 1, crop.height - 1], int(crop.width * 0.18), fill=255)
    crop.putalpha(mask)
    return crop.resize((size, size), Image.LANCZOS)


def main():
    global IMAGES, RES, STORE
    if len(sys.argv) > 1:
        IMAGES = sys.argv[1]
    if len(sys.argv) > 2:
        RES = sys.argv[2]
    if len(sys.argv) > 3:
        STORE = sys.argv[3]
    bg, fg, mono = background(), foreground(), monochrome()
    for name, scale in DENSITIES.items():
        d = os.path.join(RES, "mipmap-" + name)
        os.makedirs(d, exist_ok=True)
        layer = int(108 * scale)
        bg.resize((layer, layer), Image.LANCZOS).save(os.path.join(d, "ic_launcher_background.webp"), **WEBP)
        fg.resize((layer, layer), Image.LANCZOS).save(os.path.join(d, "ic_launcher_foreground.webp"), **WEBP)
        mono.resize((layer, layer), Image.LANCZOS).save(os.path.join(d, "ic_launcher_monochrome.webp"), **WEBP)
        legacy(bg, fg, int(48 * scale)).save(os.path.join(d, "ic_launcher.webp"), **WEBP)
    d = os.path.join(RES, "mipmap-anydpi-v26")
    os.makedirs(d, exist_ok=True)
    with open(os.path.join(d, "ic_launcher.xml"), "w") as f:
        f.write('<?xml version="1.0" encoding="utf-8"?>\n'
                '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
                '  <background android:drawable="@mipmap/ic_launcher_background" />\n'
                '  <foreground android:drawable="@mipmap/ic_launcher_foreground" />\n'
                '  <monochrome android:drawable="@mipmap/ic_launcher_monochrome" />\n'
                '</adaptive-icon>\n')
    os.makedirs(STORE, exist_ok=True)
    play = bg.copy()
    play.alpha_composite(fg)
    play.resize((512, 512), Image.LANCZOS).convert("RGB").save(os.path.join(STORE, "icon-512.png"))
    feature_graphic().save(os.path.join(STORE, "feature-graphic.png"))
    # a preview of how launchers show it: circle and rounded square masks
    full = bg.copy()
    full.alpha_composite(fg)
    prev = Image.new("RGBA", (S * 3 + 40, S + 20), (240, 240, 240, 255))
    for i, shape in enumerate(["circle", "squircle"]):
        m = Image.new("L", (S, S), 0)
        inset = int(S * 9 / 108)
        if shape == "circle":
            ImageDraw.Draw(m).ellipse([inset, inset, S - inset, S - inset], fill=255)
        else:
            ImageDraw.Draw(m).rounded_rectangle([inset, inset, S - inset, S - inset], int(S * 0.24), fill=255)
        t = full.copy()
        t.putalpha(m)
        prev.alpha_composite(t, (10 + i * (S + 10), 10))
    prev.alpha_composite(legacy(bg, fg, S - 60), (10 + 2 * (S + 10) + 30, 40))
    prev.save(os.path.join(os.environ.get("TMPDIR", "/tmp"), "icon_preview.png"))
    print("icon written")


if __name__ == "__main__":
    main()
