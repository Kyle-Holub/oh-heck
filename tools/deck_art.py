"""The champions' card faces: one themed deck for each chapter's champion, won by clearing the chapter.

A deck is a dict that make_art.py reads when it draws a card sheet:
    paper, line         the card's paper and its outline
    red, black          the colours of the red and the black suits
    court               colours handed to court_art.dress
    court_frame         the two lines framing a court card's picture
    ornament(img, k)    drawn in the free band at the top (and, turned round, at the bottom)
    ace(img, suit, colour, k, suit_shape)   draws the whole middle of an ace
    wear(img, seed, k)  ages the finished card (optional)

Every deck's courts are the classic figures of court_art.py in its own colours. Nathaniel (chapter 1) plays a Celtic
deck in greens with knotwork, Phillip (2) a high roller's deck in amethyst, black and gold with Art Deco aces,
Mortimer (3) a worn deck whose courts are skulls in profile with red eyes, Wilfred (4) a banknote's deck of guilloche rosettes
and heavy gilding.
"""

import math

import numpy as np
from PIL import Image, ImageDraw

import court_art

W, H = 219, 294
GOLD = (210, 168, 82)
GOLD_LIGHT = (240, 206, 128)
GOLD_DARK = (140, 104, 44)
INK = (30, 27, 24)


def layer(k):
    return Image.new("RGBA", (W * k, H * k), (0, 0, 0, 0))


def box(cx, cy, rx, ry, k):
    return [(cx - rx) * k, (cy - ry) * k, (cx + rx) * k, (cy + ry) * k]


def flourish(d, k, cx, cy, half, colour):
    """A fine line either side of an ornament, ending in a dot."""
    for s in (-1, 1):
        d.line([((cx + s * 14) * k, cy * k), ((cx + s * half) * k, cy * k)], fill=colour, width=k)
        d.ellipse(box(cx + s * (half + 2), cy, 1.6, 1.6, k), fill=colour)


# ---- Nathaniel: Celtic

GREEN = (24, 88, 54)
GREEN_DARK = (14, 52, 32)


def trefoil(d, k, cx, cy, size, ribbon, edge):
    """A trefoil knot: one ribbon looped three times, drawn edge first so it reads as a band."""
    pts = []
    for i in range(241):
        t = i / 240 * 2 * math.pi
        x, y = math.sin(t) + 2 * math.sin(2 * t), math.cos(t) - 2 * math.cos(2 * t)
        pts.append(((cx + x * size / 6) * k, (cy - y * size / 6) * k))
    d.line(pts, fill=edge, width=int(size * 0.26 * k), joint="curve")
    d.line(pts, fill=ribbon, width=int(size * 0.13 * k), joint="curve")


def celtic_ornament(img, k):
    d = ImageDraw.Draw(img)
    flourish(d, k, W / 2, 18, 44, GREEN)
    trefoil(d, k, W / 2, 18, 15, GOLD_LIGHT, GREEN_DARK)


def celtic_ace(img, suit, colour, k, suit_shape):
    d = ImageDraw.Draw(img)
    cx, cy = W / 2, H / 2
    for r, c, w in ((60, GREEN_DARK, 11), (60, GREEN, 7), (63.5, GOLD, 1), (56.5, GOLD, 1)):
        d.ellipse(box(cx, cy, r, r, k), outline=c, width=int(w * k))
    for a in range(4):
        ang = math.radians(a * 90)
        trefoil(d, k, cx + 60 * math.cos(ang), cy + 60 * math.sin(ang), 20, GOLD_LIGHT, GREEN_DARK)
    d.ellipse(box(cx, cy, 48, 48, k), fill=(234, 226, 198))
    suit_shape(d, suit, cx * k, cy * k, 70 * k, colour)


CELTIC = dict(
    name="cards_ch1", paper=(232, 226, 198), line=(126, 150, 112), red=(156, 30, 34), black=(16, 44, 28),
    court=dict(NAVY=(22, 76, 48), HAIR={"J": (184, 92, 40), "Q": (120, 48, 26), "K": (226, 220, 206)},
               STRAND={"J": (120, 52, 22), "Q": INK, "K": (22, 76, 48)}, PAPER=(230, 226, 196),
               LATTICE=(212, 214, 184)),
    court_frame=(GREEN, GOLD), ornament=celtic_ornament, ace=celtic_ace)


def ellipse_points(cx, cy, rx, ry, a0, a1, n=40):
    return [(cx + rx * math.cos(math.radians(a0 + (a1 - a0) * i / n)),
             cy + ry * math.sin(math.radians(a0 + (a1 - a0) * i / n))) for i in range(n + 1)]


# ---- Phillip: a high roller's deck in amethyst, black and gold, with Art Deco aces

DECO_INK = (26, 20, 34)
AMETHYST = (104, 54, 146)
AMETHYST_LIGHT = (134, 82, 176)
DECO_GOLD = (214, 172, 86)
IVORY = (242, 234, 218)


def sunburst(p, cx, cy, r, rays, a, b, line):
    for i in range(rays):
        a0, a1 = 180 + i * 180 / rays, 180 + (i + 1) * 180 / rays
        p.poly([(cx, cy)] + ellipse_points(cx, cy, r, r, a0, a1, 6), a if i % 2 == 0 else b, outline=None)
    for i in range(rays + 1):
        t = math.radians(180 + i * 180 / rays)
        p.stroke([(cx, cy), (cx + r * math.cos(t), cy + r * math.sin(t))], fill=line, width=0.6)




def deco_ornament(img, k):
    p = court_art.Pen(img, k)
    sunburst(p, W / 2, 25, 11, 7, DECO_GOLD, AMETHYST, DECO_INK)
    for i, y in enumerate((26.5, 28.5)):
        p.stroke([(W / 2 - 18 + i * 4, y), (W / 2 + 18 - i * 4, y)], fill=DECO_GOLD if i == 0 else AMETHYST, width=0.9)


def deco_ace(img, suit, colour, k, suit_shape):
    p = court_art.Pen(img, k)
    cx, cy = W / 2, H / 2 + 8
    sunburst(p, cx, cy, 78, 16, AMETHYST, AMETHYST_LIGHT, DECO_GOLD)
    for r in (80, 58):
        p.arc(cx, cy, r, 180, 360, fill=DECO_GOLD, width=1.6)
    steps = [(cx - 78, cy), (cx + 78, cy), (cx + 78, cy + 6), (cx + 60, cy + 6), (cx + 60, cy + 12), (cx + 40, cy + 12),
             (cx + 40, cy + 18), (cx - 40, cy + 18), (cx - 40, cy + 12), (cx - 60, cy + 12), (cx - 60, cy + 6), (cx - 78, cy + 6)]
    p.poly(steps, DECO_INK, outline=DECO_GOLD)
    p.ellipse(cx, cy - 22, 30, 30, IVORY, outline=DECO_GOLD)
    suit_shape(p.d, suit, cx * k, (cy - 22) * k, 40 * k, colour)


DECO = dict(
    name="cards_ch2", paper=(240, 234, 222), line=(150, 136, 150), red=(156, 26, 46), black=DECO_INK,
    court=dict(NAVY=AMETHYST, RED=DECO_INK, OXBLOOD=(66, 30, 96), GOLD=DECO_GOLD, CREAM=IVORY,
               STRAND={"J": GOLD_DARK, "Q": INK, "K": AMETHYST}, PAPER=(238, 230, 222), LATTICE=(222, 208, 222)),
    court_frame=(DECO_GOLD, DECO_INK), ornament=deco_ornament, ace=deco_ace)


# ---- Mortimer: skulls with red eyes, night-dark panels, on worn and grainy card

BONE = (236, 226, 200)
BONE_SHADE = (196, 182, 150)
NIGHT = (30, 22, 38)
DUSK = (62, 44, 76)
EMBER = (238, 98, 54)
BRASS = (218, 168, 74)
STEEL = (182, 188, 200)
SKULL_INK = (24, 18, 22)
BLOOD = (160, 28, 34)


def skull(p, cx, cy, s, sign=None, suit=None, suit_shape=None, eye=EMBER):
    """A skull facing front, s times the size of a court's: sockets lit by an ember, the suit on its brow."""
    head = ellipse_points(cx, cy - 4 * s, 15 * s, 14 * s, 150, 390) + [
        (cx + 12 * s, cy + 4 * s), (cx + 10 * s, cy + 10 * s), (cx + 6 * s, cy + 13 * s), (cx - 6 * s, cy + 13 * s),
        (cx - 10 * s, cy + 10 * s), (cx - 12 * s, cy + 4 * s)]

    def shaded(q):
        court_art.solid(BONE)(q)
        q.ellipse(cx + 9 * s, cy + 1 * s, 8 * s, 15 * s, BONE_SHADE, outline=None)
        q.ellipse(cx - 6 * s, cy - 11 * s, 4 * s, 2.6 * s, (250, 244, 228), outline=None)
    p.patterned(head, shaded, outline=SKULL_INK)
    for sx in (-1, 1):
        p.ellipse(cx + sx * 6 * s, cy + 1 * s, 4.4 * s, 4.8 * s, SKULL_INK, outline=None)
        p.ellipse(cx + sx * 5.2 * s, cy + 1.6 * s, 1.2 * s, 1.2 * s, eye, outline=None)
    p.poly([(cx, cy + 5.5 * s), (cx - 1.8 * s, cy + 8.5 * s), (cx + 1.8 * s, cy + 8.5 * s)], SKULL_INK, outline=None)
    p.stroke([(cx - 6.5 * s, cy + 10.5 * s), (cx + 6.5 * s, cy + 10.5 * s)], fill=SKULL_INK, width=0.8 * s)
    for i in range(-3, 4):
        p.stroke([(cx + i * 1.8 * s, cy + 9 * s), (cx + i * 1.8 * s, cy + 12.4 * s)], fill=SKULL_INK, width=0.5 * s)
    if sign is not None:
        suit_shape(p.d, suit, p.x(cx), p.y(cy - 9.5 * s), 8.5 * s * p.k, sign)


def night_panel(p, x0, y0, x1, y1, glow_x, glow_y, glow_r):
    p.d.rounded_rectangle([p.x(x0), p.y(y0), p.x(x1), p.y(y1)], 6 * p.k, fill=NIGHT)
    for i in range(8):
        f = i / 8
        r = glow_r * (1 - f * 0.85)
        c = tuple(int(NIGHT[j] + (DUSK[j] - NIGHT[j]) * (0.2 + 0.8 * f)) for j in range(3))
        p.ellipse(glow_x, glow_y, r, r * 1.1, c, outline=None)
    for i, (sx, sy) in enumerate(((0.12, 0.1), (0.85, 0.16), (0.1, 0.86), (0.88, 0.9), (0.5, 0.95), (0.3, 0.06))):
        p.ellipse(x0 + (x1 - x0) * sx, y0 + (y1 - y0) * sy, 0.9, 0.9, BRASS if i % 2 else STEEL, outline=None)


def bones_ornament(img, k):
    d = ImageDraw.Draw(img)
    flourish(d, k, W / 2, 18, 40, SKULL_INK)
    skull(court_art.Pen(img, k), W / 2, 18, 0.42)


def bones_ace(img, suit, colour, k, suit_shape):
    p = court_art.Pen(img, k)
    cx, cy = W / 2, H / 2
    night_panel(p, cx - 58, cy - 74, cx + 58, cy + 74, cx, cy - 6, 56)
    skull(p, cx, cy + 4, 3.1, colour if suit in ("hearts", "diamonds") else SKULL_INK, suit, suit_shape)


def worn(img, seed, k):
    """Wear on a card: a coarse grain, faint scuffs and scratches, and grime gathered towards the edges."""
    rng = np.random.default_rng(1000 + seed)
    w, h = img.size
    a = np.asarray(img).astype(np.float32)
    coarse = rng.normal(0, 1, (h // (k * 2) + 1, w // (k * 2) + 1)).astype(np.float32)
    coarse = np.array(Image.fromarray(coarse, mode="F").resize((w, h), Image.BILINEAR))
    y, x = np.mgrid[0:h, 0:w]
    edge = np.minimum(np.minimum(x, w - 1 - x), np.minimum(y, h - 1 - y)) / (k * 22.0)
    grime = np.clip(1 - edge, 0, 1) ** 2
    shade = 1 + 0.06 * coarse - 0.13 * grime
    a[..., :3] *= shade[..., None]
    a[..., :3] += (np.array((18, 8, -6)) * grime[..., None])
    out = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGBA")
    marks = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(marks)
    for _ in range(9):
        x0, y0 = rng.uniform(0, w), rng.uniform(0, h)
        ang, length = rng.uniform(0, math.pi), rng.uniform(10, 40) * k
        light = rng.random() < 0.5
        d.line([(x0, y0), (x0 + length * math.cos(ang), y0 + length * math.sin(ang))],
               fill=(255, 250, 235, 70) if light else (70, 50, 30, 50), width=max(1, k // 2))
    for _ in range(26):
        x0, y0, r = rng.uniform(0, w), rng.uniform(0, h), rng.uniform(0.4, 1.4) * k
        d.ellipse([x0 - r, y0 - r, x0 + r, y0 + r], fill=(60, 40, 24, int(rng.uniform(30, 90))))
    out.alpha_composite(marks)
    out.putalpha(img.getchannel("A"))
    return out


RED_EYE = (236, 30, 30)


def skull_head(p, rank):
    """A court's head in profile as a skull: the classic face's outline in bone, a red eye in its socket."""
    for i in range(3):
        p.ellipse(66, 57 + i * 3.6, 3.6, 1.8, BONE_SHADE, outline=SKULL_INK)
    p.ellipse(70, 36, 14, 15, BONE, outline=SKULL_INK)
    p.ellipse(76, 38, 7, 10, BONE_SHADE, outline=None)
    face = [(66, 22), (56, 24), (52, 31), (51, 36), (47, 42.5), (50.5, 44.5), (50, 47.5), (52.5, 49), (51.5, 52),
            (53, 56), (60, 58), (67, 56), (72, 48), (76, 34), (72, 24)]
    p.poly(face, BONE, outline=SKULL_INK)
    p.poly([(56, 44), (62, 42), (68, 46), (66, 49), (58, 48)], BONE_SHADE, outline=None)
    p.poly([(53.5, 32.5), (60, 31.5), (62, 36), (59.5, 40), (54, 39.5)], SKULL_INK, outline=None)
    p.ellipse(57.2, 36, 1.5, 1.5, RED_EYE, outline=None)
    p.ellipse(57.2, 36, 0.6, 0.6, (255, 170, 150), outline=None)
    p.poly([(50.5, 41), (53.5, 40.5), (53, 44.5), (50.8, 44)], SKULL_INK, outline=None)
    p.stroke([(51, 49.5), (60, 50.5)], fill=SKULL_INK, width=0.8)
    for i in range(5):
        x = 52 + i * 1.8
        p.stroke([(x, 47.8), (x + 0.2, 51.6)], fill=SKULL_INK, width=0.5)
    p.stroke([(60, 50.5), (64, 46), (70, 40)], fill=SKULL_INK, width=0.6)
    p.ellipse(68.5, 40.5, 1.6, 1.2, SKULL_INK, outline=None)


BONES = dict(
    name="cards_ch3", paper=(232, 220, 192), line=(130, 110, 88), red=(150, 22, 26), black=SKULL_INK,
    court=dict(NAVY=DUSK, RED=BLOOD, OXBLOOD=(92, 16, 20), CREAM=BONE, SKIN=BONE, PAPER=(226, 214, 186),
               LATTICE=(206, 192, 164), GOLD=BRASS, HEAD=skull_head),
    court_frame=(BRASS, SKULL_INK), ornament=bones_ornament, ace=bones_ace, wear=worn)


# ---- Wilfred: engraved like a banknote, guilloche rosettes and heavily gilded courts

ENGRAVE = (92, 62, 22)
GUILLOCHE = (212, 186, 126)
NOTE_PAPER = (244, 234, 208)
GILT_BAND = (198, 156, 70)


def guilloche_band(p, x0, x1, y0, y1, lines, colour, waves=3.0):
    for j in range(lines):
        phase = j * math.pi / lines
        pts = []
        for i in range(81):
            x = x0 + (x1 - x0) * i / 80
            yy = y0 + (y1 - y0) * (0.5 + 0.45 * math.sin(waves * 2 * math.pi * i / 80 + phase))
            pts.append((x, yy))
        p.stroke(pts, fill=colour, width=0.45)


def rosette(p, cx, cy, r, colour, loops=18, width=0.5):
    """A guilloche rosette: a hypotrochoid traced round and round, as on a banknote."""
    big, small, pen = r * 0.62, r * 0.62 / loops * 5, r * 0.38
    pts = []
    for i in range(1441):
        t = 2 * math.pi * 5 * i / 1440
        x = (big - small) * math.cos(t) + pen * math.cos((big - small) / small * t)
        y = (big - small) * math.sin(t) - pen * math.sin((big - small) / small * t)
        pts.append((cx + x, cy + y))
    p.stroke(pts, fill=colour, width=width)


def engraved_ornament(img, k):
    p = court_art.Pen(img, k)
    rosette(p, W / 2, 18, 9, GILT_BAND, loops=14, width=0.8)
    for s in (-1, 1):
        guilloche_band(p, W / 2 + s * 12, W / 2 + s * 44, 15, 21, 3, GUILLOCHE, waves=2)


def engraved_ace(img, suit, colour, k, suit_shape):
    p = court_art.Pen(img, k)
    cx, cy = W / 2, H / 2
    rosette(p, cx, cy, 82, GUILLOCHE, loops=30, width=0.8)
    rosette(p, cx, cy, 64, GILT_BAND, loops=22, width=0.9)
    p.ellipse(cx, cy, 38, 38, NOTE_PAPER, outline=ENGRAVE)
    for i in range(48):
        t = math.radians(i * 7.5)
        p.ellipse(cx + 34.5 * math.cos(t), cy + 34.5 * math.sin(t), 0.9, 0.9, GILT_BAND, outline=None)
    suit_shape(p.d, suit, cx * k, cy * k, 46 * k, colour)


ENGRAVED = dict(
    name="cards_ch4", paper=(242, 232, 206), line=GILT_BAND, red=(150, 28, 31), black=(36, 28, 20),
    court=dict(NAVY=(184, 138, 54), RED=(30, 70, 52), OXBLOOD=(20, 48, 36), GOLD=(232, 192, 100),
               GOLD_LIGHT=(250, 224, 150), CREAM=(250, 236, 192), PAPER=NOTE_PAPER, LATTICE=GUILLOCHE,
               STRAND={"J": ENGRAVE, "Q": INK, "K": ENGRAVE}),
    court_frame=(GILT_BAND, ENGRAVE), ornament=engraved_ornament, ace=engraved_ace)

CHAMPIONS = [(CELTIC, "spades"), (DECO, "diamonds"), (BONES, "hearts"), (ENGRAVED, "clubs")]
