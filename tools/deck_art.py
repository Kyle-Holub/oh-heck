"""The champions' card faces: one themed deck for each chapter's champion, won by clearing the chapter.

A deck is a dict that make_art.py reads when it draws a card sheet:
    paper, line         the card's paper and its outline
    red, black          the colours of the red and the black suits
    court               colours handed to court_art.dress (and SKULL for skeletal courts)
    court_frame         the two lines framing a court card's picture
    frame(img, k)       drawn on the bare paper, round the edge
    ornament(img, k)    drawn in the free band at the top (and, turned round, at the bottom)
    ace(img, suit, colour, k, suit_shape)   draws the whole middle of an ace

Nathaniel (chapter 1) plays a Celtic deck in greens with knotwork, Phillip (2) a peacock deck in plum and teal,
Mortimer (3) a deck of aged bone with skulls and skeletal courts, Wilfred (4) a gilded deck with gold edges,
coins and crowns.
"""

import math

from PIL import Image, ImageDraw

W, H = 219, 294
GOLD = (210, 168, 82)
GOLD_LIGHT = (240, 206, 128)
GOLD_DARK = (140, 104, 44)
INK = (30, 27, 24)


def layer(k):
    return Image.new("RGBA", (W * k, H * k), (0, 0, 0, 0))


def box(cx, cy, rx, ry, k):
    return [(cx - rx) * k, (cy - ry) * k, (cx + rx) * k, (cy + ry) * k]


def inset_line(img, k, inset, colour, width, radius=13):
    ImageDraw.Draw(img).rounded_rectangle([inset * k, inset * k, (W - inset) * k, (H - inset) * k], radius * k,
                                          outline=colour, width=max(1, int(width * k)))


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


def celtic_frame(img, k):
    inset_line(img, k, 4, GREEN, 1.6)
    inset_line(img, k, 6.5, GOLD, 0.8, 11)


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
    court_frame=(GREEN, GOLD), frame=celtic_frame, ornament=celtic_ornament, ace=celtic_ace)


# ---- Phillip: peacock

TEAL = (18, 96, 108)
PLUM = (104, 34, 104)
PEACOCK_EYE = ((176, 132, 60), (44, 128, 86), (24, 112, 150), (28, 34, 86))


def feather_eye(d, k, cx, cy, size, angle=0.0):
    """A peacock feather's eye: gold, green, blue and a dark heart, longer along the feather."""
    for i, c in enumerate(PEACOCK_EYE):
        f = 1 - i * 0.24
        rx, ry = size * f, size * 0.74 * f
        pts = []
        for j in range(36):
            t = j / 36 * 2 * math.pi
            x, y = rx * math.cos(t), ry * math.sin(t)
            pts.append(((cx + x * math.cos(angle) - y * math.sin(angle)) * k,
                        (cy + x * math.sin(angle) + y * math.cos(angle)) * k))
        d.polygon(pts, fill=c)


def feather(d, k, x0, y0, angle, length, eye):
    tip_x, tip_y = x0 + length * math.cos(angle), y0 + length * math.sin(angle)
    for j in range(1, 9):
        f = j / 9
        bx, by = x0 + (tip_x - x0) * f, y0 + (tip_y - y0) * f
        spread = 3 + 6 * f
        for s in (-1, 1):
            a = angle + s * 0.9
            d.line([(bx * k, by * k), ((bx + spread * math.cos(a)) * k, (by + spread * math.sin(a)) * k)],
                   fill=(64, 112, 84), width=max(1, k // 2))
    d.line([(x0 * k, y0 * k), (tip_x * k, tip_y * k)], fill=GOLD_DARK, width=k)
    feather_eye(d, k, tip_x, tip_y, eye, angle)


def peacock_frame(img, k):
    inset_line(img, k, 4, TEAL, 1.4)
    d = ImageDraw.Draw(img)
    for x in range(14, W - 12, 6):
        for y in (7, H - 7):
            d.ellipse(box(x, y, 0.8, 0.8, k), fill=PLUM)
    for y in range(110, H - 106, 6):
        for x in (7, W - 7):
            d.ellipse(box(x, y, 0.8, 0.8, k), fill=PLUM)


def peacock_ornament(img, k):
    d = ImageDraw.Draw(img)
    cx = W / 2
    for i in range(5):
        a = math.radians(-90 + (i - 2) * 26)
        feather(d, k, cx, 31, a, 15, 4.2)


def peacock_ace(img, suit, colour, k, suit_shape):
    d = ImageDraw.Draw(img)
    cx, cy = W / 2, H / 2
    for i in range(11):
        a = math.radians(-90 + (i - 5) * 12)
        feather(d, k, cx, cy + 50, a, 92, 8.5)
    for i in range(10):
        a = math.radians(-90 + (i - 4.5) * 12)
        feather(d, k, cx, cy + 50, a, 64, 6)
    d.ellipse(box(cx, cy + 6, 40, 40, k), fill=(238, 230, 216), outline=GOLD, width=int(1.6 * k))
    suit_shape(d, suit, cx * k, (cy + 6) * k, 56 * k, colour)


PEACOCK = dict(
    name="cards_ch2", paper=(236, 228, 214), line=(150, 128, 150), red=(156, 24, 58), black=(30, 24, 56),
    court=dict(RED=(112, 34, 108), OXBLOOD=(70, 18, 66), NAVY=TEAL, PAPER=(236, 228, 216),
               LATTICE=(222, 210, 214), STRAND={"J": GOLD_DARK, "Q": INK, "K": TEAL}),
    court_frame=(TEAL, PLUM), frame=peacock_frame, ornament=peacock_ornament, ace=peacock_ace)


# ---- Mortimer: bone and skulls

BONE = (228, 218, 192)
BONE_SHADE = (184, 170, 140)


def skull(d, k, cx, cy, size, bone, ink, outline=True):
    """A skull face on: a dome, two sockets, a nose and a row of teeth, size tall."""
    s = size / 20
    line = max(1, int(0.9 * k * s)) if outline else 0
    o = ink if outline else None
    d.rounded_rectangle(box(cx, cy + 6 * s, 5.6 * s, 4 * s, k), int(2 * s * k), fill=bone, outline=o, width=line)
    d.ellipse(box(cx, cy - 2 * s, 9 * s, 8.4 * s, k), fill=bone, outline=o, width=line)
    d.rectangle(box(cx, cy + 4 * s, 5 * s, 2.4 * s, k), fill=bone)
    for sx in (-1, 1):
        d.ellipse(box(cx + sx * 3.8 * s, cy - 0.6 * s, 2.7 * s, 2.9 * s, k), fill=ink)
    d.polygon([((cx) * k, (cy + 2.6 * s) * k), ((cx - 1.4 * s) * k, (cy + 5 * s) * k),
               ((cx + 1.4 * s) * k, (cy + 5 * s) * k)], fill=ink)
    d.line([((cx - 4.4 * s) * k, (cy + 7.4 * s) * k), ((cx + 4.4 * s) * k, (cy + 7.4 * s) * k)], fill=ink,
           width=max(1, int(0.6 * k * s)))
    for tx in (-3, -1, 1, 3):
        d.line([((cx + tx * 1.1 * s) * k, (cy + 6.2 * s) * k), ((cx + tx * 1.1 * s) * k, (cy + 8.8 * s) * k)],
               fill=ink, width=max(1, int(0.5 * k * s)))


def bone_shape(d, k, x0, y0, x1, y1, w, bone, ink):
    """A long bone with knobbed ends."""
    for c, extra in ((ink, 0.9), (bone, 0)):
        d.line([(x0 * k, y0 * k), (x1 * k, y1 * k)], fill=c, width=int((w + extra * 2) * k))
        for x, y in ((x0, y0), (x1, y1)):
            a = math.atan2(y1 - y0, x1 - x0) + math.pi / 2
            for s in (-1, 1):
                px, py = x + s * w * 0.55 * math.cos(a), y + s * w * 0.55 * math.sin(a)
                r = w * 0.62 + extra
                d.ellipse(box(px, py, r, r, k), fill=c)


def crossbones(d, k, cx, cy, half, w, bone, ink):
    bone_shape(d, k, cx - half, cy - half * 0.5, cx + half, cy + half * 0.5, w, bone, ink)
    bone_shape(d, k, cx - half, cy + half * 0.5, cx + half, cy - half * 0.5, w, bone, ink)


def bone_frame(img, k):
    vignette = layer(k)
    vd = ImageDraw.Draw(vignette)
    for i in range(14):
        vd.rounded_rectangle([i * k, i * k, (W - i) * k, (H - i) * k], 16 * k, outline=(96, 66, 30, 64 - i * 4),
                             width=k)
    img.alpha_composite(vignette)
    inset_line(img, k, 4, INK, 1.2)
    inset_line(img, k, 6.5, INK, 0.6, 11)


def bone_ornament(img, k):
    d = ImageDraw.Draw(img)
    flourish(d, k, W / 2, 18, 44, INK)
    crossbones(d, k, W / 2, 19, 9, 2.2, BONE, INK)
    skull(d, k, W / 2, 17, 14, BONE, INK)


def bone_ace(img, suit, colour, k, suit_shape):
    d = ImageDraw.Draw(img)
    cx, cy = W / 2, H / 2
    crossbones(d, k, cx, cy + 4, 58, 8, BONE, INK)
    suit_shape(d, suit, cx * k, cy * k, 100 * k, colour)
    lift = {"hearts": -8, "spades": 6, "clubs": -6, "diamonds": 0}[suit]
    skull(d, k, cx, cy + lift, 34, (226, 214, 186), colour, outline=False)


MORTIMER_COURT = dict(SKULL=True, SKIN=BONE, NAVY=(46, 42, 40), RED=(118, 16, 16), OXBLOOD=(70, 10, 10),
                      GOLD=(176, 146, 86), GOLD_LIGHT=(206, 180, 120), GOLD_DARK=(112, 88, 44),
                      CREAM=(226, 216, 190), PAPER=(222, 210, 180), LATTICE=(206, 192, 162))

BONES = dict(
    name="cards_ch3", paper=(226, 214, 186), line=(120, 100, 76), red=(122, 14, 14), black=(22, 18, 16),
    court=MORTIMER_COURT, court_frame=(INK, (122, 14, 14)), frame=bone_frame, ornament=bone_ornament, ace=bone_ace)


# ---- Wilfred: gilded

def gilded_frame(img, k):
    for i, c in enumerate((GOLD_DARK, GOLD, GOLD_LIGHT, GOLD_LIGHT, GOLD, GOLD_DARK)):
        inset_line(img, k, 0.5 + i * 0.9, c, 1.1, 15.5 - i * 0.6)


def crown_shape(d, k, cx, cy, w):
    s = w / 24
    pts = [(-12, 6), (-12, -2), (-7, 3), (-4, -6), (0, 1), (4, -6), (7, 3), (12, -2), (12, 6)]
    d.polygon([((cx + x * s) * k, (cy + y * s) * k) for x, y in pts], fill=GOLD, outline=GOLD_DARK,
              width=max(1, int(0.8 * k * s)))
    d.rectangle(box(cx, cy + 6.5 * s, 12 * s, 1.8 * s, k), fill=GOLD_LIGHT, outline=GOLD_DARK, width=max(1, int(0.6 * k)))
    for x, y in ((-12, -2), (-4, -6), (4, -6), (12, -2)):
        d.ellipse(box(cx + x * s, cy + y * s, 1.6 * s, 1.6 * s, k), fill=GOLD_LIGHT, outline=GOLD_DARK)
    d.ellipse(box(cx, cy + 1.5 * s, 1.8 * s, 1.8 * s, k), fill=(150, 28, 31))


def laurel(d, k, cx, cy, side, leaves=5, length=34, colour=GOLD):
    for i in range(leaves):
        f = (i + 0.5) / leaves
        x, y = cx + side * (12 + f * length), cy + 3 * math.sin(f * math.pi) - 1
        for up in (-1, 1):
            a = math.radians(side * -150 + up * 40) if side > 0 else math.radians(-30 + up * -40)
            lx, ly = x + 4 * math.cos(a), y + 3.2 * math.sin(a) * up * up
            d.ellipse(box((x + lx) / 2, (y + ly) / 2 + up * 1.6, 2.6, 1.3, k), fill=colour)
    d.line([((cx + side * 12) * k, cy * k), ((cx + side * (12 + length)) * k, (cy + 1) * k)], fill=GOLD_DARK,
           width=max(1, k // 2))


def gilded_ornament(img, k):
    d = ImageDraw.Draw(img)
    laurel(d, k, W / 2, 19, -1)
    laurel(d, k, W / 2, 19, 1)
    crown_shape(d, k, W / 2, 17, 18)


def gilded_ace(img, suit, colour, k, suit_shape):
    d = ImageDraw.Draw(img)
    cx, cy = W / 2, H / 2
    rays = layer(k)
    rd = ImageDraw.Draw(rays)
    for i in range(32):
        a = math.radians(i * 360 / 32)
        r0, r1 = 64, 98 if i % 2 == 0 else 82
        rd.line([((cx + r0 * math.cos(a)) * k, (cy + r0 * math.sin(a)) * k),
                 ((cx + r1 * math.cos(a)) * k, (cy + r1 * math.sin(a)) * k)], fill=GOLD + (200,), width=int(1.6 * k))
    img.alpha_composite(rays)
    d.ellipse(box(cx, cy, 60, 60, k), fill=GOLD_DARK)
    d.ellipse(box(cx, cy, 57, 57, k), fill=GOLD)
    d.ellipse(box(cx, cy, 50, 50, k), fill=GOLD_LIGHT, outline=GOLD_DARK, width=int(1.2 * k))
    for i in range(36):
        a = math.radians(i * 10)
        d.ellipse(box(cx + 53.5 * math.cos(a), cy + 53.5 * math.sin(a), 1.3, 1.3, k), fill=GOLD_LIGHT)
    d.ellipse(box(cx, cy, 44, 44, k), fill=(244, 232, 200))
    suit_shape(d, suit, cx * k, cy * k, 64 * k, colour)


GILDED = dict(
    name="cards_ch4", paper=(240, 228, 196), line=GOLD_DARK, red=(150, 28, 31), black=INK,
    court=dict(CREAM=(246, 224, 160), PAPER=(240, 224, 176), LATTICE=(220, 190, 116), NAVY=(36, 30, 26),
               STRAND={"J": GOLD_DARK, "Q": INK, "K": GOLD_DARK}),
    court_frame=(GOLD, GOLD_DARK), frame=gilded_frame, ornament=gilded_ornament, ace=gilded_ace)

CHAMPIONS = [(CELTIC, "spades"), (PEACOCK, "diamonds"), (BONES, "hearts"), (GILDED, "clubs")]
