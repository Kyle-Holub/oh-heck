"""The champions' card faces: one themed deck for each chapter's champion, won by clearing the chapter.

A deck is a dict that make_art.py reads when it draws a card sheet:
    paper, line         the card's paper and its outline
    red, black          the colours of the red and the black suits
    court               colours handed to court_art.dress
    court_art(rank, suit, k, suit_shape)   draws a court card's whole picture instead of court_art (optional)
    court_frame         the two lines framing a court card's picture
    ornament(img, k)    drawn in the free band at the top (and, turned round, at the bottom)
    ace(img, suit, colour, k, suit_shape)   draws the whole middle of an ace

Nathaniel (chapter 1) plays a Celtic deck in greens with knotwork, Phillip (2) an Art Deco high roller's deck
in amethyst, black and gold, Mortimer (3) a deck of sugar skulls with flowers round their eyes and the suit for a
nose, Wilfred (4) a banknote's deck of guilloche rosettes and cameo portraits in gilt ovals.
"""

import math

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


# ---- courts drawn whole: one picture for the top half, turned round for the bottom

AW, AH = court_art.W, court_art.H


def two_headed(k, background, figure, divider):
    art = Image.new("RGBA", (AW * k, AH * k), (0, 0, 0, 0))
    background(court_art.Pen(art, k))
    top = Image.new("RGBA", art.size, (0, 0, 0, 0))
    figure(court_art.Pen(top, k))
    mask = Image.new("L", art.size, 0)
    ImageDraw.Draw(mask).rectangle([0, 0, AW * k, AH // 2 * k], fill=255)
    half = Image.new("RGBA", art.size, (0, 0, 0, 0))
    half.paste(top, (0, 0), mask)
    art.alpha_composite(half)
    art.alpha_composite(half.rotate(180))
    ImageDraw.Draw(art).line([(0, AH / 2 * k), (AW * k, AH / 2 * k)], fill=divider, width=k)
    return art


def sign_badge(p, suit, colour, suit_shape, disc, ring):
    p.ellipse(13, 13, 9, 9, disc, outline=ring)
    suit_shape(p.d, suit, 13 * p.k, 13.5 * p.k, 11 * p.k, colour)


def suit_ink(deck, suit):
    return deck["red"] if suit in ("hearts", "diamonds") else deck["black"]


def ellipse_points(cx, cy, rx, ry, a0, a1, n=40):
    return [(cx + rx * math.cos(math.radians(a0 + (a1 - a0) * i / n)),
             cy + ry * math.sin(math.radians(a0 + (a1 - a0) * i / n))) for i in range(n + 1)]


# ---- Phillip: Art Deco, a high roller's deck in amethyst, black and gold

DECO_INK = (26, 20, 34)
AMETHYST = (104, 54, 146)
AMETHYST_LIGHT = (134, 82, 176)
DECO_GOLD = (214, 172, 86)
IVORY = (242, 234, 218)
DECO_SKIN = (238, 214, 190)


def sunburst(p, cx, cy, r, rays, a, b, line):
    for i in range(rays):
        a0, a1 = 180 + i * 180 / rays, 180 + (i + 1) * 180 / rays
        p.poly([(cx, cy)] + ellipse_points(cx, cy, r, r, a0, a1, 6), a if i % 2 == 0 else b, outline=None)
    for i in range(rays + 1):
        t = math.radians(180 + i * 180 / rays)
        p.stroke([(cx, cy), (cx + r * math.cos(t), cy + r * math.sin(t))], fill=line, width=0.6)


def deco_background(p):
    p.d.rectangle([0, 0, p.img.size[0], p.img.size[1]], fill=DECO_INK)
    sunburst(p, AW / 2, AH / 2, 110, 14, AMETHYST, AMETHYST_LIGHT, DECO_GOLD)
    for i, r in enumerate((30, 44)):
        p.arc(AW / 2, AH / 2, r, 180, 360, fill=DECO_GOLD, width=0.8)


def deco_figure(rank, suit, deck, suit_shape):
    red = suit in ("hearts", "diamonds")
    jacket = DECO_INK
    accent = deck["red"] if red else AMETHYST

    def draw(p):
        p.zoom(1.15, 58, 58, 4)
        p.poly([(4, 96), (12, 78), (34, 68), (82, 68), (104, 78), (112, 96)], jacket, outline=DECO_GOLD)
        p.poly([(46, 68), (70, 68), (58, 96)], IVORY, outline=None)
        p.poly([(34, 68), (46, 68), (56, 96), (42, 96)], (48, 38, 60), outline=DECO_GOLD)
        p.poly([(82, 68), (70, 68), (60, 96), (74, 96)], (48, 38, 60), outline=DECO_GOLD)
        for y in (80, 88):
            p.ellipse(58, y, 1.2, 1.2, DECO_GOLD, outline=None)
        p.poly([(52, 58), (64, 58), (63, 69), (53, 69)], DECO_SKIN, outline=DECO_INK)
        if rank == "Q":
            for i in range(9):
                t = math.radians(200 + i * 140 / 8)
                p.stroke([(58, 30), (58 + 34 * math.cos(t), 30 + 34 * math.sin(t))], fill=DECO_GOLD, width=2.2)
            p.arc(58, 30, 34, 200, 340, fill=DECO_GOLD, width=1.4)
        face = ellipse_points(58, 38, 13, 18, 0, 360)
        p.poly(face, DECO_SKIN, outline=DECO_INK)
        for sx in (-1, 1):
            p.arc(58 + sx * 5.5, 36, 3.2, 200, 340, fill=DECO_INK, width=0.9)
            p.stroke([(58 + sx * 3.5, 31), (58 + sx * 8.5, 30)], fill=DECO_INK, width=0.8)
        p.stroke([(58, 36), (57, 44), (59, 45)], fill=DECO_INK, width=0.6)
        p.poly([(54.5, 49), (58, 47.5), (61.5, 49), (58, 51)], deck["red"], outline=None)
        if rank == "K":
            p.poly([(45, 24), (45, 30), (49, 26), (58, 23), (67, 26), (71, 30), (71, 24), (64, 19), (52, 19)], DECO_INK, outline=None)
            p.poly([(46, 47), (58, 58), (70, 47), (70, 52), (58, 63), (46, 52)], DECO_INK, outline=None)
            p.poly([(42, 22), (42, 14), (47, 14), (47, 9), (53, 9), (53, 4), (63, 4), (63, 9), (69, 9), (69, 14), (74, 14),
                    (74, 22)], DECO_GOLD, outline=DECO_INK)
            p.poly([(55, 9), (61, 9), (58, 15)], accent, outline=None)
            p.stroke([(100, 96), (100, 30)], fill=DECO_GOLD, width=2.2)
            p.ellipse(100, 27, 4, 4, DECO_GOLD, outline=DECO_INK)
        elif rank == "Q":
            p.poly([(44, 44), (42, 30), (46, 21), (58, 18), (70, 21), (74, 30), (72, 44), (68, 44), (68, 30), (58, 26),
                    (48, 30), (48, 44)], DECO_INK, outline=None)
            p.poly([(50, 21), (58, 14), (66, 21)], accent, outline=DECO_GOLD)
            for i in range(11):
                t = math.radians(20 + i * 140 / 10)
                p.ellipse(58 + 14 * math.cos(t), 62 + 9 * math.sin(t), 1.3, 1.3, IVORY, outline=None)
        else:
            p.poly([(45, 34), (44, 26), (50, 20), (62, 19), (70, 23), (72, 32), (68, 27), (56, 26), (48, 29)], DECO_INK, outline=None)
            p.stroke([(52, 22), (62, 26)], fill=DECO_GOLD, width=0.6)
            p.poly([(50, 70), (58, 73), (66, 70), (66, 76), (58, 73), (50, 76)], accent, outline=DECO_GOLD)
        p.zoom(1)
        sign_badge(p, suit, suit_ink(deck, suit), suit_shape, IVORY, DECO_GOLD)
    return draw


def deco_court(deck):
    def court(rank, suit, k, suit_shape):
        return two_headed(k, deco_background, deco_figure(rank, suit, deck, suit_shape), DECO_GOLD + (255,))
    return court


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
    court={}, court_frame=(DECO_GOLD, DECO_INK), ornament=deco_ornament, ace=deco_ace)
DECO["court_art"] = deco_court(DECO)


# ---- Mortimer: sugar skulls, decorated with flowers, the suit for a nose

BONE = (242, 234, 216)
MIDNIGHT = (22, 28, 58)
MARIGOLD = (238, 152, 42)
ROSE = (200, 40, 62)
TEAL = (38, 140, 150)
SKULL_INK = (20, 22, 40)


def calavera(p, suit, nose, suit_shape):
    """A decorated skull facing front, centred on (58, 42) in art-box pixels."""
    head = ellipse_points(58, 40, 22, 23, 160, 380) + [(75, 50), (72, 58), (66, 66), (50, 66), (44, 58), (41, 50)]
    p.poly(head, BONE, outline=SKULL_INK)
    for i in range(6):
        t = math.radians(i * 60 - 90)
        p.ellipse(58 + 4.6 * math.cos(t), 25 + 4.6 * math.sin(t), 2.6, 2.6, TEAL, outline=None)
    p.ellipse(58, 25, 2, 2, MARIGOLD, outline=None)
    for ex in (48.5, 67.5):
        for i in range(10):
            t = math.radians(i * 36)
            p.ellipse(ex + 10 * math.cos(t), 43 + 10.5 * math.sin(t), 2.3, 2.3, MARIGOLD if i % 2 else ROSE, outline=None)
        p.ellipse(ex, 43, 7, 7.6, SKULL_INK, outline=None)
        p.ellipse(ex + 2, 41, 1.4, 1.4, BONE, outline=None)
    for sx in (-1, 1):
        p.arc(58 + sx * 15, 55, 3, 0, 360, fill=ROSE, width=0.8)
    suit_shape(p.d, suit, p.x(58), p.y(54), 10 * p.k * p.s, nose)
    p.stroke([(46, 61), (70, 61)], fill=SKULL_INK, width=1.0)
    for x in range(48, 70, 3):
        p.stroke([(x, 58.5), (x, 63.5)], fill=SKULL_INK, width=0.6)


def skull_background(p):
    p.d.rectangle([0, 0, p.img.size[0], p.img.size[1]], fill=MIDNIGHT)
    for i in range(26):
        x, y = (i * 37) % AW, (i * 53) % (AH // 2)
        p.ellipse(x, y, 1.2, 1.2, (58, 66, 110), outline=None)


def skull_figure(rank, suit, deck, suit_shape):
    red = suit in ("hearts", "diamonds")
    robe = (132, 22, 38) if red else (58, 52, 108)

    def draw(p):
        if rank == "Q":
            p.poly([(34, 26), (82, 26), (96, 96), (20, 96)], (206, 200, 222), outline=SKULL_INK)
            for i in range(8):
                p.stroke([(30 - i * 1.4, 40 + i * 7), (86 + i * 1.4, 40 + i * 7)], fill=(180, 174, 204), width=0.5)
        p.patterned([(4, 96), (12, 80), (36, 72), (80, 72), (104, 80), (112, 96)], court_art.dots(robe, DECO_GOLD, 5.0),
                    outline=SKULL_INK)
        ruff = []
        for i in range(15):
            ruff.append((32 + i * 3.7, 66 if i % 2 == 0 else 76))
        p.poly([(32, 66)] + ruff + [(84, 66)], BONE, outline=SKULL_INK)
        calavera(p, suit, suit_ink(deck, suit), suit_shape)
        if rank == "K":
            p.poly([(38, 22), (38, 8), (44, 15), (51, 4), (58, 13), (65, 4), (72, 15), (78, 8), (78, 22)], DECO_GOLD, outline=SKULL_INK)
            for x in (44, 58, 72):
                p.ellipse(x, 18, 1.8, 1.8, ROSE, outline=None)
            p.stroke([(100, 96), (100, 34)], fill=DECO_GOLD, width=2.2)
            p.ellipse(100, 28, 6, 6.4, BONE, outline=SKULL_INK)
            for sx in (-1, 1):
                p.ellipse(100 + sx * 2.2, 28, 1.4, 1.6, SKULL_INK, outline=None)
        elif rank == "Q":
            for i in range(5):
                x, y = 40 + i * 9, 18 - 4 * math.sin(math.pi * i / 4)
                for j in range(8):
                    t = math.radians(j * 45)
                    p.ellipse(x + 3 * math.cos(t), y + 3 * math.sin(t), 2.2, 2.2, MARIGOLD if i % 2 == 0 else ROSE,
                              outline=None)
                p.ellipse(x, y, 1.6, 1.6, (120, 40, 20), outline=None)
            p.stroke([(18, 96), (20, 64)], fill=(60, 110, 60), width=1.6)
            for j in range(8):
                t = math.radians(j * 45)
                p.ellipse(20 + 3.4 * math.cos(t), 60 + 3.4 * math.sin(t), 2.6, 2.6, ROSE, outline=None)
        else:
            p.poly([(34, 26), (38, 12), (58, 4), (78, 10), (84, 24)], robe, outline=SKULL_INK)
            p.poly([(32, 24), (86, 22), (86, 28), (32, 30)], DECO_GOLD, outline=SKULL_INK)
            p.stroke([(80, 12), (92, 2), (102, 0)], fill=MARIGOLD, width=2.4)
            p.stroke([(104, 96), (104, 10)], fill=(110, 76, 48), width=1.8)
            p.poly([(104, 10), (86, 4), (76, 8), (90, 10), (104, 16)], (196, 202, 214), outline=SKULL_INK)
        sign_badge(p, suit, suit_ink(deck, suit), suit_shape, BONE, DECO_GOLD)
    return draw


def skull_court(deck):
    def court(rank, suit, k, suit_shape):
        return two_headed(k, skull_background, skull_figure(rank, suit, deck, suit_shape), DECO_GOLD + (255,))
    return court


def skull_ornament(img, k):
    d = ImageDraw.Draw(img)
    flourish(d, k, W / 2, 18, 40, SKULL_INK)
    p = court_art.Pen(img, k)
    p.ellipse(W / 2, 16.5, 6, 5.6, BONE, outline=SKULL_INK)
    p.poly([(W / 2 - 4, 19), (W / 2 + 4, 19), (W / 2 + 3, 23), (W / 2 - 3, 23)], BONE, outline=SKULL_INK)
    p.ellipse(W / 2, 17, 5.2, 4.6, BONE, outline=None)
    for sx in (-1, 1):
        p.ellipse(W / 2 + sx * 2.4, 17, 1.6, 1.8, SKULL_INK, outline=None)
    p.ellipse(W / 2, 13.2, 1.1, 1.1, ROSE, outline=None)


def skull_ace(img, suit, colour, k, suit_shape):
    s = 2
    big = Image.new("RGBA", (AW * k * s, 80 * k * s), (0, 0, 0, 0))
    p = court_art.Pen(big, k * s)
    for x, c in ((22, MARIGOLD), (94, MARIGOLD), (16, ROSE), (100, ROSE)):
        for j in range(8):
            t = math.radians(j * 45)
            p.ellipse(x + 3.6 * math.cos(t), 60 + 3.6 * math.sin(t), 2.8, 2.8, c, outline=None)
        p.ellipse(x, 60, 2, 2, (120, 40, 20), outline=None)
    calavera(p, suit, colour, suit_shape)
    x, y = int((W / 2 - AW * s / 2) * k), int((H / 2 - 40 * s - 4) * k)
    img.alpha_composite(big, (x, y))


SKULLS = dict(
    name="cards_ch3", paper=(236, 228, 210), line=(130, 124, 140), red=(166, 24, 32), black=SKULL_INK,
    court={}, court_frame=(DECO_GOLD, SKULL_INK), ornament=skull_ornament, ace=skull_ace)
SKULLS["court_art"] = skull_court(SKULLS)

# ---- Wilfred: engraved like a banknote, classical portraits in gilt ovals over guilloche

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


def engraved_background(p):
    p.d.rectangle([0, 0, p.img.size[0], p.img.size[1]], fill=(238, 226, 196))
    for row in range(6):
        guilloche_band(p, 0, AW, row * 16, row * 16 + 16, 5, GUILLOCHE)


def cameo(p, rank):
    """A head in profile, looking left, in ivory relief on bronze, with what it wears by rank."""
    ivory, line = (248, 238, 214), (150, 112, 56)
    p.poly([(34, 84), (40, 75), (52, 69), (66, 69), (78, 75), (84, 84)], ivory, outline=None)
    for i in range(4):
        p.arc(48 + i * 7, 80, 6, 200, 320, fill=line, width=0.6)
    p.poly([(57, 54), (70, 54), (72, 70), (55, 70)], ivory, outline=None)
    face = [(66, 22), (56, 24), (52, 31), (51, 36), (45.5, 42.5), (50.5, 44.5), (49.5, 47.5), (52.5, 49),
            (51, 52), (53, 56), (60, 59), (68, 58), (74, 50), (76, 34), (72, 24)]
    p.poly(face, ivory, outline=None)
    hair = [(62, 20), (76, 20), (83, 30), (83, 46), (77, 56), (70, 57), (74, 44), (72, 30), (64, 24)]
    if rank == "Q":
        hair = [(60, 20), (78, 20), (86, 30), (86, 50), (80, 64), (72, 60), (75, 44), (72, 30), (62, 24)]
    p.poly(hair, ivory, outline=None)
    p.stroke(face[1:12], fill=line, width=0.5)
    p.stroke([(54, 35.6), (57.5, 34.6), (59.5, 35.6)], fill=line, width=0.8)
    p.stroke([(54, 32), (58, 30.8), (61, 31.6)], fill=line, width=0.7)
    p.stroke([(50.5, 47.4), (53.5, 47.6)], fill=line, width=0.7)
    p.arc(69, 40, 2.6, 300, 120, fill=line, width=0.6)
    for i in range(7):
        p.arc(77, 24 + i * 4.6, 3.4, 140, 340, fill=line, width=0.6)
    if rank == "K":
        for i in range(9):
            t = math.radians(200 + i * 17)
            x, y = 68 + 15 * math.cos(t), 33 + 14 * math.sin(t)
            for sgn in (-1, 1):
                p.ellipse(x + sgn * 1.6, y + sgn * 1.2, 2.4, 1.3, GILT_BAND, outline=None)
        p.stroke([(82, 34), (88, 44), (86, 52)], fill=GILT_BAND, width=1.4)
        p.stroke([(82, 34), (92, 40), (94, 48)], fill=GILT_BAND, width=1.4)
        p.poly([(50, 50), (53, 56), (60, 59), (68, 58), (72, 52), (70, 62), (60, 66), (52, 60)], ivory, outline=None)
        for i in range(5):
            p.arc(55 + i * 3, 59, 2, 0, 180, fill=line, width=0.5)
    elif rank == "Q":
        p.ellipse(84, 30, 6, 6, ivory, outline=None)
        for i in range(4):
            p.arc(84, 30, 1.4 + i * 1.4, 0, 300, fill=line, width=0.5)
        for i in range(5):
            x = 56 + i * 4.4
            p.poly([(x - 2, 21), (x, 15 - (i % 2) * 2), (x + 2, 21)], GILT_BAND, outline=None)
        for i in range(8):
            p.ellipse(56 + i * 2.2, 64 + 0.4 * i, 0.9, 0.9, ivory, outline=line)
    else:
        p.poly([(50, 28), (52, 16), (62, 10), (76, 12), (84, 22), (84, 34), (76, 30), (72, 24), (58, 26)], GILT_BAND,
               outline=line)
        p.poly([(58, 12), (66, 2), (84, 2), (90, 10), (78, 14)], ivory, outline=line)
        for i in range(7):
            p.stroke([(66 + i * 3.2, 3), (64 + i * 3.2, 11)], fill=line, width=0.5)


def engraved_figure(rank, suit, deck, suit_shape):
    def draw(p):
        p.ellipse(58, 47, 42, 44, GILT_BAND, outline=ENGRAVE)
        for i in range(44):
            t = math.radians(i * 360 / 44)
            p.ellipse(58 + 38.6 * math.cos(t), 47 + 40.6 * math.sin(t), 0.9, 0.9, (250, 226, 156), outline=None)
        p.ellipse(58, 47, 35, 37, (98, 66, 30), outline=ENGRAVE)
        rosette(p, 58, 47, 34, (124, 88, 46), loops=24, width=0.35)
        cameo(p, rank)
        sign_badge(p, suit, suit_ink(deck, suit), suit_shape, NOTE_PAPER, GILT_BAND)
    return draw


def engraved_court(deck):
    def court(rank, suit, k, suit_shape):
        return two_headed(k, engraved_background, engraved_figure(rank, suit, deck, suit_shape), GILT_BAND + (255,))
    return court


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
    court={}, court_frame=(GILT_BAND, ENGRAVE), ornament=engraved_ornament, ace=engraved_ace)
ENGRAVED["court_art"] = engraved_court(ENGRAVED)

CHAMPIONS = [(CELTIC, "spades"), (DECO, "diamonds"), (SKULLS, "hearts"), (ENGRAVED, "clubs")]
