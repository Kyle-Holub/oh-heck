"""The champions' card faces: one themed deck for each chapter's champion, won by clearing the chapter.

A deck is a dict that make_art.py reads when it draws a card sheet:
    paper, line         the card's paper and its outline
    red, black          the colours of the red and the black suits
    court               colours handed to court_art.dress
    court_art(rank, suit, k, suit_shape)   draws a court card's whole picture instead of court_art (optional)
    court_frame         the two lines framing a court card's picture
    ornament(img, k)    drawn in the free band at the top (and, turned round, at the bottom)
    ace(img, suit, colour, k, suit_shape)   draws the whole middle of an ace
    wear(img, seed, k)  ages the finished card (optional)

Nathaniel (chapter 1) plays a Celtic deck in greens with knotwork, Phillip (2) a high roller's deck in amethyst,
black and gold with Art Deco aces and seventeenth-century courts, Mortimer (3) a worn deck of skulls and crowned
skeletons on night-dark panels, Wilfred (4) a banknote's deck of guilloche rosettes and cameo portraits in gilt ovals.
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


# ---- Phillip: a high roller's deck in amethyst, black and gold, Art Deco aces and seventeenth-century courts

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


def damask_background(p):
    court_art.dots(AMETHYST, DECO_GOLD, 6.0)(p)
    for x in range(0, AW + 12, 12):
        p.stroke([(x, 0), (x, AH)], fill=(92, 46, 130), width=0.5)


def curls(p, chain, r, colour):
    for x, y in chain:
        p.ellipse(x, y, r, r, colour, outline=DECO_INK)
        p.arc(x, y, r * 0.55, 200, 420, fill=DECO_INK, width=0.5)


def side_chains(x_top, x_bottom, y_top, y_bottom, n):
    left = [(x_top + (x_bottom - x_top) * i / (n - 1), y_top + (y_bottom - y_top) * i / (n - 1)) for i in range(n)]
    return left, [(AW - x, y) for x, y in left]


def front_face(p, lips):
    p.poly([(52, 52), (64, 52), (64, 62), (52, 62)], DECO_SKIN, outline=DECO_INK)
    p.poly(ellipse_points(58, 40, 11, 14, 0, 360), DECO_SKIN, outline=DECO_INK)
    for sx in (-1, 1):
        p.poly([(58 + sx * 2, 37.5), (58 + sx * 5, 36), (58 + sx * 8, 37.5), (58 + sx * 5, 39)], IVORY, outline=DECO_INK)
        p.ellipse(58 + sx * 5, 37.5, 1.1, 1.1, DECO_INK, outline=None)
        p.stroke([(58 + sx * 2, 33.5), (58 + sx * 5, 32.4), (58 + sx * 8.5, 33.8)], fill=DECO_INK, width=0.9)
        p.ellipse(58 + sx * 6, 44, 2.2, 1.5, (232, 172, 150), outline=None)
    p.stroke([(58.5, 38), (57.5, 44.5), (59.5, 45)], fill=DECO_INK, width=0.6)
    p.poly([(55, 48.5), (58, 47.6), (61, 48.5), (58, 50)], lips, outline=None)


def cavalier_figure(rank, suit, deck, suit_shape):
    red = suit in ("hearts", "diamonds")
    robe = deck["red"] if red else AMETHYST
    trim = DECO_GOLD
    wig = {"K": (64, 40, 26), "Q": (112, 52, 30), "J": (150, 108, 60)}[rank]

    def draw(p):
        if rank == "Q":
            p.poly([(58, 44)] + ellipse_points(58, 44, 32, 30, 180, 360), IVORY, outline=DECO_INK)
            for i in range(13):
                t = math.radians(180 + i * 15)
                p.stroke([(58, 44), (58 + 31 * math.cos(t), 44 + 29 * math.sin(t))], fill=(214, 202, 214), width=0.5)
        p.poly([(6, 96), (14, 78), (34, 70), (82, 70), (102, 78), (110, 96)], robe if rank != "J" else (40, 30, 52),
               outline=DECO_INK)
        for x0 in (22, 94):
            p.patterned([(x0 - 6, 96), (x0 - 4, 78), (x0 + 4, 76), (x0 + 6, 96)], court_art.checks(trim, DECO_INK, 2.2))
        left, right = side_chains(46, 40, 26, 66 if rank != "J" else 58, 6)
        curls(p, left + right, 5.2 if rank == "K" else 4.4, wig)
        curls(p, [(48 + i * 5, 25 - 2 * math.sin(math.pi * i / 4)) for i in range(5)], 4.6, wig)
        front_face(p, deck["red"])
        if rank == "K":
            p.poly([(49, 46.5), (58, 45), (67, 46.5), (70, 44), (66, 49), (58, 47.2), (50, 49), (46, 44)], wig, outline=DECO_INK)
            p.poly([(56, 50.5), (60, 50.5), (58, 56)], wig, outline=DECO_INK)
            p.poly([(52, 62), (64, 62), (68, 72), (58, 76), (48, 72)], IVORY, outline=DECO_INK)
            for i in range(4):
                p.arc(58, 64 + i * 3, 6 - i, 20, 160, fill=DECO_INK, width=0.5)
            p.poly([(44, 20), (44, 8), (49, 13), (53, 4), (58, 11), (63, 4), (67, 13), (72, 8), (72, 20)], trim, outline=DECO_INK)
            for x in (49, 58, 67):
                p.ellipse(x, 16, 1.6, 1.6, deck["red"], outline=None)
            p.stroke([(100, 96), (100, 30)], fill=trim, width=2.2)
            p.ellipse(100, 27, 4, 4, trim, outline=DECO_INK)
            p.ellipse(100, 70, 4, 3.6, DECO_SKIN, outline=DECO_INK)
        elif rank == "Q":
            for i in range(9):
                t = math.radians(30 + i * 15)
                p.ellipse(58 + 9 * math.cos(t), 54 + 4 * math.sin(t), 1.1, 1.1, IVORY, outline=DECO_INK)
            p.poly([(44, 70), (58, 86), (72, 70)], DECO_SKIN, outline=DECO_INK)
            p.stroke([(44, 70), (58, 86), (72, 70)], fill=trim, width=1.2)
            p.poly([(50, 20), (52, 13), (55, 17), (58, 11), (61, 17), (64, 13), (66, 20)], trim, outline=DECO_INK)
            p.stroke([(20, 92), (22, 64)], fill=(60, 96, 52), width=1.4)
            for j in range(5):
                t = math.radians(j * 72)
                p.ellipse(22 + 3 * math.cos(t), 60 + 3 * math.sin(t), 2.6, 2.6, deck["red"] if not red else AMETHYST,
                          outline=None)
            p.ellipse(20, 90, 4, 3.4, DECO_SKIN, outline=DECO_INK)
        else:
            p.stroke([(55, 46.8), (58, 45.6), (61, 46.8)], fill=wig, width=1.1)
            p.poly([(32, 74), (40, 66), (76, 66), (84, 74), (58, 82)], IVORY, outline=DECO_INK)
            for i in range(9):
                p.ellipse(36 + i * 5.5, 75 + 3 * math.sin(math.pi * i / 8), 1, 1, (200, 190, 200), outline=None)
            for y in (86, 92):
                p.ellipse(58, y, 1.2, 1.2, trim, outline=None)
            p.poly([(44, 22), (47, 8), (69, 8), (72, 22)], DECO_INK, outline=DECO_INK)
            p.patterned([(44, 22), (72, 22), (72, 18), (44, 18)], court_art.solid(trim))
            p.ellipse(58, 23, 28, 4.6, DECO_INK, outline=DECO_INK)
            for i in range(5):
                p.stroke([(68, 12), (80 + i * 2, 2 + i * 2), (94 + i * 2, 6 + i * 3)], fill=IVORY if i % 2 else AMETHYST_LIGHT,
                         width=1.8)
            p.stroke([(104, 96), (104, 40)], fill=(196, 202, 214), width=1.2)
            p.arc(104, 74, 5, 180, 360, fill=trim, width=1.2)
            p.stroke([(98, 76), (110, 76)], fill=trim, width=1.4)
        sign_badge(p, suit, suit_ink(deck, suit), suit_shape, IVORY, trim)
    return draw


def cavalier_court(deck):
    def court(rank, suit, k, suit_shape):
        return two_headed(k, damask_background, cavalier_figure(rank, suit, deck, suit_shape), DECO_GOLD + (255,))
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
DECO["court_art"] = cavalier_court(DECO)


# ---- Mortimer: skulls and crowned skeletons on night-dark panels, on worn and grainy card

BONE = (236, 226, 200)
BONE_SHADE = (196, 182, 150)
NIGHT = (30, 22, 38)
DUSK = (62, 44, 76)
EMBER = (238, 98, 54)
BRASS = (218, 168, 74)
STEEL = (182, 188, 200)
SKULL_INK = (24, 18, 22)
BLOOD = (160, 28, 34)
SHADE_PURPLE = (78, 56, 104)


def skull(p, cx, cy, s, sign=None, suit=None, suit_shape=None):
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
        p.ellipse(cx + sx * 5.2 * s, cy + 1.6 * s, 1.2 * s, 1.2 * s, EMBER, outline=None)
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


def bones_background(p):
    night_panel(p, -6, -6, AW + 6, AH + 6, AW / 2, 40, 46)


def skeleton_figure(rank, suit, deck, suit_shape):
    red = suit in ("hearts", "diamonds")
    robe = BLOOD if red else SHADE_PURPLE

    def draw(p):
        if rank == "Q":
            p.poly([(36, 20), (80, 20), (94, 72), (22, 72)], DUSK, outline=SKULL_INK)
        p.poly([(6, 96), (14, 78), (36, 68), (80, 68), (102, 78), (110, 96)], robe, outline=SKULL_INK)
        p.stroke([(40, 68), (58, 88), (76, 68)], fill=BRASS, width=1.6)
        p.stroke([(58, 88), (58, 96)], fill=BRASS, width=1.6)
        for x in range(16, 104, 6):
            p.ellipse(x, 92, 1, 1, BRASS, outline=None)
        p.poly([(52, 52), (64, 52), (64, 68), (52, 68)], BONE, outline=SKULL_INK)
        for y in (57, 61, 65):
            p.stroke([(52, y), (64, y)], fill=SKULL_INK, width=0.6)
        if rank == "J":
            p.poly([(38, 34), (38, 16), (50, 6), (66, 6), (78, 16), (78, 34), (74, 34), (72, 20), (44, 20), (42, 34)], robe,
                   outline=SKULL_INK)
        skull(p, 58, 34, 1.25)
        if rank == "K":
            p.poly([(42, 18), (42, 6), (48, 12), (53, 2), (58, 10), (63, 2), (68, 12), (74, 6), (74, 18)], BRASS, outline=SKULL_INK)
            for x in (48, 58, 68):
                p.ellipse(x, 14.5, 1.6, 1.6, BLOOD, outline=None)
            p.poly([(98, 2), (101, 6), (101, 62), (95, 62), (95, 6)], STEEL, outline=SKULL_INK)
            p.poly([(88, 62), (108, 62), (108, 66), (88, 66)], BRASS, outline=SKULL_INK)
            p.poly([(96, 66), (100, 66), (100, 76), (96, 76)], (92, 60, 40), outline=SKULL_INK)
            p.ellipse(98, 72, 4.4, 4, BONE, outline=SKULL_INK)
        elif rank == "Q":
            p.poly([(46, 18), (46, 10), (50, 13), (54, 7), (58, 12), (62, 7), (66, 13), (70, 10), (70, 18)], BRASS, outline=SKULL_INK)
            p.ellipse(58, 14, 1.4, 1.4, BLOOD, outline=None)
            p.stroke([(18, 92), (20, 62)], fill=(70, 118, 70), width=1.4)
            for j in range(6):
                t = math.radians(j * 60)
                p.ellipse(20 + 2.8 * math.cos(t), 58 + 2.8 * math.sin(t), 2.6, 2.6, BLOOD, outline=None)
            p.ellipse(19, 88, 4, 3.6, BONE, outline=SKULL_INK)
        else:
            p.stroke([(104, 96), (104, 8)], fill=(120, 84, 50), width=1.8)
            p.poly([(104, 8), (114, 4), (116, 16), (104, 22)], STEEL, outline=SKULL_INK)
            p.poly([(104, 4), (106, -2), (102, -2)], STEEL, outline=SKULL_INK)
            p.ellipse(104, 70, 4.4, 4, BONE, outline=SKULL_INK)
        sign_badge(p, suit, suit_ink(deck, suit), suit_shape, BONE, BRASS)
    return draw


def bones_court(deck):
    def court(rank, suit, k, suit_shape):
        return two_headed(k, bones_background, skeleton_figure(rank, suit, deck, suit_shape), BRASS + (255,))
    return court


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


BONES = dict(
    name="cards_ch3", paper=(232, 220, 192), line=(130, 110, 88), red=(150, 22, 26), black=SKULL_INK,
    court={}, court_frame=(BRASS, SKULL_INK), ornament=bones_ornament, ace=bones_ace, wear=worn)
BONES["court_art"] = bones_court(BONES)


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

CHAMPIONS = [(CELTIC, "spades"), (DECO, "diamonds"), (BONES, "hearts"), (ENGRAVED, "clubs")]
