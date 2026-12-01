"""The champions' card faces: one themed deck for each chapter's champion, won by clearing the chapter.

A deck is a dict that make_art.py reads when it draws a card sheet:
    paper, line         the card's paper and its outline
    red, black          the colours of the red and the black suits
    court               colours handed to court_art.dress
    court_art(rank, suit, k, suit_shape)   draws a court card's whole picture instead of court_art (optional)
    court_frame         the two lines framing a court card's picture
    ornament(img, k)    drawn in the free band at the top (and, turned round, at the bottom)
    ace(img, suit, colour, k, suit_shape)   draws the whole middle of an ace

Nathaniel (chapter 1) plays a Celtic deck in greens with knotwork, Phillip (2) a peacock deck in plum and teal,
Mortimer (3) a pixel-art deck of skulls and skeletal courts on night-dark panels, Wilfred (4) a gilded deck with
coins and crowns.
"""

import math

import numpy as np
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
    court_frame=(TEAL, PLUM), ornament=peacock_ornament, ace=peacock_ace)


# ---- Mortimer: pixel art, in the manner of a joker card's chunky sprites

PX_INK = (26, 18, 24)
BONE = (232, 222, 196)
BLOOD = (170, 28, 34)
NIGHT = (30, 22, 38)
DUSK = (58, 40, 70)
EMBER = (232, 92, 52)
BRASS = (222, 170, 72)
STEEL = (176, 184, 196)
GREEN_STEM = (70, 128, 70)
EMPTY = 0

SKULL_HALF = [  # the left half of the skull, mirrored for the right: b bone, k a hole, r an eye's glint
    "......bbbbb",
    "....bbbbbbb",
    "...bbbbbbbb",
    "..bbbbbbbbb",
    ".bbbbbbbbbb",
    ".bbbbbbbbbb",
    ".bbbbbbbbbb",
    ".bbbbbbbbbb",
    ".bbbbbbbbbb",
    ".bbkkkkbbbb",
    ".bkkkkkkbbb",
    ".bkkkrkkbbb",
    ".bkkkkkkbbb",
    ".bbkkkkbbbk",
    "..bbbbbbbkk",
    "...bbbbbbbb",
    "...bbbbbbbb",
    "....bkbkbkb",
    "....bbbbbbb",
    ".....bbbbbb",
]


def sprite_from_rows(rows, colours):
    w = max(len(r) for r in rows)
    img = Image.new("RGBA", (w, len(rows)), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in colours:
                img.putpixel((x, y), colours[ch] + (255,))
    return img


def mirrored(half_rows):
    return [r + r[::-1] for r in half_rows]


def finish_sprite(img, pad=1, flat=(PX_INK, NIGHT)):
    """Outlines a flat sprite in ink and shades it: lit on its upper left, shadowed on its lower right."""
    src = np.array(img)
    h, w = src.shape[:2]
    a = np.zeros((h + 2 * pad, w + 2 * pad, 4), np.uint8)
    a[pad:pad + h, pad:pad + w] = src
    filled = a[..., 3] > 0
    grown = filled.copy()
    grown[1:] |= filled[:-1]
    grown[:-1] |= filled[1:]
    grown[:, 1:] |= filled[:, :-1]
    grown[:, :-1] |= filled[:, 1:]
    edge = grown & ~filled
    out = a.astype(float)
    rgb = out[..., :3]
    keep = np.zeros(filled.shape, bool)
    for c in flat:
        keep |= np.all(a[..., :3] == c, axis=-1)
    shadow = filled & ~keep & (np.roll(edge, -1, 1) | np.roll(edge, -1, 0))
    light = filled & ~keep & ~shadow & (np.roll(edge, 1, 1) | np.roll(edge, 1, 0))
    rgb[shadow] *= 0.7
    rgb[light] = rgb[light] * 0.75 + 255 * 0.25
    out[edge] = PX_INK + (255,)
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGBA")


def place(img, sprite, x, y, px, k):
    """Draws a sprite with its top left at (x, y) in card pixels, each of its pixels px card pixels square."""
    big = sprite.resize((sprite.width * px * k, sprite.height * px * k), Image.NEAREST)
    img.alpha_composite(big, (int(x * k), int(y * k)))


def pixel_pip(suit, size, colour, suit_shape):
    pip = Image.new("RGBA", (size + 2, size + 2), (0, 0, 0, 0))
    big = Image.new("RGBA", ((size + 2) * 8, (size + 2) * 8), (0, 0, 0, 0))
    suit_shape(ImageDraw.Draw(big), suit, big.width / 2, big.height / 2, size * 8, colour + (255,))
    small = np.array(big.resize(pip.size, Image.BOX))
    small[..., 3] = np.where(small[..., 3] > 110, 255, 0)
    small[..., :3] = colour
    return Image.fromarray(small, "RGBA")


def skull_sprite(suit, colour, suit_shape):
    skull = sprite_from_rows(mirrored(SKULL_HALF), {"b": BONE, "k": PX_INK, "r": EMBER})
    pip = pixel_pip(suit, 9, colour, suit_shape)
    skull.alpha_composite(pip, (11 - pip.width // 2, 1))
    return finish_sprite(skull)


def panel(w, h, glow_y):
    """A night-dark art panel with stepped corners and a dithered glow behind the figure."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([1, 0, w - 2, h - 1], fill=NIGHT)
    d.rectangle([0, 1, w - 1, h - 2], fill=NIGHT)
    cx = (w - 1) / 2
    for y in range(h):
        for x in range(w):
            r = math.hypot((x - cx) / (w * 0.5), (y - glow_y) / (h * 0.42))
            if r < 0.55 or (r < 0.8 and (x + y) % 2 == 0) or (r < 1.0 and x % 2 == 0 and y % 2 == 0):
                if img.getpixel((x, y))[3]:
                    img.putpixel((x, y), DUSK + (255,))
    return img


def pixel_ornament(img, k):
    mini = sprite_from_rows(mirrored([
        "..bbb",
        ".bbbb",
        "bbbbb",
        "bkkbb",
        "bkkbb",
        ".bbbk",
        "..bkb",
    ]), {"b": BONE, "k": PX_INK})
    place(img, finish_sprite(mini), W / 2 - 12 / 2 * 2, 8, 2, k)


def pixel_ace(img, suit, colour, k, suit_shape):
    pw, ph, px = 28, 34, 4
    x0, y0 = (W - pw * px) / 2, (H - ph * px) / 2
    place(img, panel(pw, ph, ph * 0.42), x0, y0, px, k)
    skull = skull_sprite(suit, BLOOD if suit in ("hearts", "diamonds") else PX_INK, suit_shape)
    place(img, skull, x0 + (pw - skull.width) / 2 * px, y0 + 5 * px, px, k)
    for i, (sx, sy) in enumerate(((3, 3), (24, 5), (4, 28), (23, 29), (14, 31))):
        place(img, Image.new("RGBA", (1, 1), (BRASS if i % 2 else STEEL) + (255,)), x0 + sx * px, y0 + sy * px, px, k)


def court_bust(rank, suit):
    """A skeletal court figure from the waist up, 38 by 32 pixels: robe in the suit's colour, the headwear and what
    is held by rank."""
    red = suit in ("hearts", "diamonds")
    robe, trim = (BLOOD, BRASS) if red else ((74, 52, 96), BRASS)
    img = Image.new("RGBA", (38, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.polygon([(5, 31), (8, 22), (14, 19), (24, 19), (30, 22), (33, 31)], fill=robe)
    d.line([(14, 19), (19, 27), (24, 19)], fill=trim)
    d.line([(19, 27), (19, 31)], fill=trim)
    for x in range(8, 32, 3):
        d.point((x, 29), fill=trim)
    d.rectangle([17, 16, 21, 19], fill=BONE)
    d.point([(17, 17), (21, 17)], fill=PX_INK)
    d.ellipse([12, 4, 26, 17], fill=BONE)
    d.rectangle([14, 13, 24, 18], fill=BONE)
    d.rectangle([14, 9, 17, 12], fill=PX_INK)
    d.rectangle([21, 9, 24, 12], fill=PX_INK)
    d.point([(15, 10), (22, 10)], fill=EMBER)
    d.point([(19, 13), (19, 14)], fill=PX_INK)
    for x in (16, 18, 20, 22):
        d.point((x, 17), fill=PX_INK)
    if rank == "K":
        d.polygon([(12, 6), (12, 1), (15, 4), (19, 0), (23, 4), (26, 1), (26, 6)], fill=BRASS)
        d.point([(19, 3), (15, 5), (23, 5)], fill=BLOOD)
        d.rectangle([34, 1, 35, 22], fill=STEEL)
        d.rectangle([31, 21, 37, 22], fill=BRASS)
        d.rectangle([34, 23, 35, 26], fill=(92, 60, 40))
        d.rectangle([32, 24, 35, 27], fill=BONE)
    elif rank == "Q":
        d.polygon([(10, 7), (12, 3), (26, 3), (28, 7), (30, 20), (26, 20), (25, 9), (13, 9), (12, 20), (8, 20)], fill=DUSK)
        d.polygon([(13, 4), (13, 1), (16, 3), (19, 0), (22, 3), (25, 1), (25, 4)], fill=BRASS)
        d.point((19, 2), fill=BLOOD)
        d.line([(4, 28), (4, 18)], fill=GREEN_STEM)
        d.ellipse([2, 14, 6, 18], fill=BLOOD)
        d.rectangle([3, 26, 6, 29], fill=BONE)
    else:
        d.polygon([(11, 9), (12, 4), (17, 1), (24, 2), (27, 7), (27, 9)], fill=robe)
        d.line([(11, 9), (27, 9)], fill=trim)
        d.line([(24, 2), (31, 0)], fill=BONE)
        d.line([(33, 0), (33, 28)], fill=(120, 84, 50))
        d.polygon([(31, 3), (36, 1), (36, 8), (31, 6)], fill=STEEL)
        d.rectangle([32, 20, 35, 23], fill=BONE)
    return finish_sprite(img, pad=0, flat=(PX_INK, EMBER))


def pixel_court(rank, suit, k, suit_shape):
    import court_art
    aw, ah = court_art.W, court_art.H
    art = Image.new("RGBA", (aw * k, ah * k), (0, 0, 0, 0))
    px = 3
    bg = panel(aw // px + 1, ah // px + 1, ah / px * 0.25)
    place(art, bg, -1, -1, px, k)
    bust = court_bust(rank, suit)
    half = Image.new("RGBA", (aw * k, ah // 2 * k), (0, 0, 0, 0))
    place(half, bust, (aw - bust.width * px) / 2, ah / 2 - bust.height * px, px, k)
    sign = finish_sprite(pixel_pip(suit, 9, BLOOD if suit in ("hearts", "diamonds") else BONE, suit_shape))
    place(half, sign, 4, 4, px, k)
    art.alpha_composite(half, (0, 0))
    art.alpha_composite(half.rotate(180), (0, ah // 2 * k))
    ImageDraw.Draw(art).line([(0, ah // 2 * k), (aw * k, ah // 2 * k)], fill=BRASS + (255,), width=k)
    return art


BONES = dict(
    name="cards_ch3", paper=(234, 224, 200), line=(150, 128, 104), red=(150, 22, 26), black=PX_INK,
    court={}, court_art=pixel_court, court_frame=(PX_INK, (150, 22, 26)), ornament=pixel_ornament, ace=pixel_ace)


# ---- Wilfred: gilded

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
    court_frame=(GOLD, GOLD_DARK), ornament=gilded_ornament, ace=gilded_ace)

CHAMPIONS = [(CELTIC, "spades"), (PEACOCK, "diamonds"), (BONES, "hearts"), (GILDED, "clubs")]
