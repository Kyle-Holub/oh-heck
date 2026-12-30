#!/usr/bin/env python3
"""
Draws the game's card deck, card back, table, icons and UI frames in one warm
palette (espresso, cream, oxblood, gold), at high resolution.

Everything is drawn from vector shapes: the number cards here, the jacks, queens
and kings in court_art.py.

Usage: python3 tools/make_art.py [output dir, default assets/images]
Needs Pillow, NumPy, the DejaVu fonts and TeX Gyre Pagella (the bid numerals).
"""
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

import court_art
import deck_art
import hall_art

HERE = os.path.dirname(os.path.abspath(__file__))
SS = 4  # supersampling for smooth edges

# palette
CREAM = (243, 232, 210)
CREAM_EDGE = (226, 210, 180)
# card faces: a shade under CREAM, so the trump glints show against them
CARD_PAPER = (233, 221, 197)
PAPER_LINE = (184, 160, 122)
WAX_RED = ((150, 30, 26), (128, 22, 20), (84, 12, 10), (196, 74, 62))
WAX_BLACK = ((34, 30, 30), (24, 21, 21), (8, 7, 7), (96, 90, 88))
WAX_GOLD = ((204, 160, 64), (182, 140, 52), (120, 86, 28), (248, 222, 150))
RED = (150, 28, 31)
INK = (30, 27, 24)
OXBLOOD = (104, 18, 20)
OXBLOOD_DARK = (64, 10, 12)
GOLD = (210, 168, 82)
GOLD_LIGHT = (240, 206, 128)
GOLD_DARK = (140, 104, 44)
ESPRESSO = (24, 15, 10)

CARD_W, CARD_H = 219, 294  # 3x the original 73x98
SHEET_SCALE = 0.8
RANKS = ["A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K"]  # sheet column order
SUITS = ["clubs", "spades", "hearts", "diamonds"]  # sheet row order
SERIF_BOLD = "/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf"


def palette(img):
    """256 colours with dithering: for art without smooth shading it looks the same at a fraction of the size
    (smooth shading would band)."""
    return img.convert("RGBA").quantize(256, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.FLOYDSTEINBERG)


def downsample(img, w, h):
    return img.resize((w, h), Image.LANCZOS)


# ---------------------------------------------------------------- suit shapes

def suit_shape(draw, suit, cx, cy, size, fill):
    """Draws a suit symbol of height `size` centred on (cx, cy)."""
    s = size

    def P(x, y):
        return (cx + x * s, cy + y * s)

    def circle(x, y, r):
        draw.ellipse([cx + (x - r) * s, cy + (y - r) * s, cx + (x + r) * s, cy + (y + r) * s], fill=fill)

    if suit == "diamonds":
        draw.polygon([P(0, -0.5), P(0.36, 0), P(0, 0.5), P(-0.36, 0)], fill=fill)
    elif suit == "hearts":
        circle(-0.215, -0.2, 0.235)
        circle(0.215, -0.2, 0.235)
        draw.polygon([P(-0.445, -0.14), P(0.445, -0.14), P(0, 0.5)], fill=fill)
        draw.polygon([P(-0.2, -0.3), P(0.2, -0.3), P(0, 0)], fill=fill)
    elif suit == "spades":
        circle(-0.215, 0.08, 0.235)
        circle(0.215, 0.08, 0.235)
        draw.polygon([P(-0.445, 0.02), P(0.445, 0.02), P(0, -0.5)], fill=fill)
        draw.polygon([P(-0.2, 0.18), P(0.2, 0.18), P(0, -0.1)], fill=fill)
        draw.polygon([P(0, 0.12), P(-0.17, 0.5), P(0.17, 0.5)], fill=fill)
    elif suit == "clubs":
        circle(0, -0.24, 0.205)
        circle(-0.235, 0.07, 0.205)
        circle(0.235, 0.07, 0.205)
        circle(0, 0.0, 0.12)
        draw.polygon([P(0, 0.0), P(-0.16, 0.5), P(0.16, 0.5)], fill=fill)


def suit_colour(suit, deck):
    return deck["red"] if suit in ("hearts", "diamonds") else deck["black"]


# ---------------------------------------------------------------- cards

L, M, R = 0.0, 0.5, 1.0
PIPS = {
    "2": [(M, 0), (M, 1)],
    "3": [(M, 0), (M, 0.5), (M, 1)],
    "4": [(L, 0), (R, 0), (L, 1), (R, 1)],
    "5": [(L, 0), (R, 0), (M, 0.5), (L, 1), (R, 1)],
    "6": [(L, 0), (R, 0), (L, 0.5), (R, 0.5), (L, 1), (R, 1)],
    "7": [(L, 0), (R, 0), (M, 0.25), (L, 0.5), (R, 0.5), (L, 1), (R, 1)],
    "8": [(L, 0), (R, 0), (M, 0.25), (L, 0.5), (R, 0.5), (M, 0.75), (L, 1), (R, 1)],
    "9": [(L, 0), (R, 0), (L, 1 / 3), (R, 1 / 3), (M, 0.5), (L, 2 / 3), (R, 2 / 3), (L, 1), (R, 1)],
    "10": [(L, 0), (R, 0), (M, 1 / 6), (L, 1 / 3), (R, 1 / 3), (L, 2 / 3), (R, 2 / 3), (M, 5 / 6), (L, 1), (R, 1)],
}


def paper(w, h, seed, colour=CARD_PAPER):
    """Cream paper: a soft top-to-bottom gradient with faint fibre noise."""
    rng = np.random.default_rng(seed)
    y = np.linspace(0, 1, h)[:, None]
    base = np.array(colour, float)[None, None, :] * (1.02 - 0.05 * y[..., None])
    noise = rng.normal(0, 3.0, (h // 4 + 1, w // 4 + 1))
    noise = np.array(Image.fromarray(noise.astype(np.float32), mode="F").resize((w, h), Image.BICUBIC))
    img = np.clip(base + noise[..., None], 0, 255).astype(np.uint8)
    return Image.fromarray(img, "RGB").convert("RGBA")


def rounded_mask(w, h, r):
    m = Image.new("L", (w, h), 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, w - 1, h - 1], r, fill=255)
    return m


def card_base(seed, deck):
    W, H = CARD_W * SS, CARD_H * SS
    img = paper(W, H, seed, deck["paper"])
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([SS, SS, W - 1 - SS, H - 1 - SS], 15 * SS, outline=deck["line"], width=2 * SS)
    if deck.get("ornament"):
        band = deck_art.layer(SS)
        deck["ornament"](band, SS)
        img.alpha_composite(band)
        img.alpha_composite(band.rotate(180))
    img.putalpha(rounded_mask(W, H, 16 * SS))
    return img


def corner_index(img, rank, suit, deck):
    """Rank and small suit in the top-left corner, and the same turned round in the bottom-right."""
    W, H = img.size
    colour = suit_colour(suit, deck)
    font = ImageFont.truetype(SERIF_BOLD, (34 if rank == "10" else 40) * SS)
    layer = Image.new("RGBA", (40 * SS, 90 * SS), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    d.text((20 * SS, 4 * SS), rank, font=font, fill=colour, anchor="mt")
    suit_shape(d, suit, 20 * SS, 62 * SS, 26 * SS, colour)
    img.alpha_composite(layer, (8 * SS, 8 * SS))
    img.alpha_composite(layer.rotate(180), (W - 48 * SS, H - 98 * SS))


def number_card(rank, suit, seed, deck):
    img = card_base(seed, deck)
    d = ImageDraw.Draw(img)
    colour = suit_colour(suit, deck)
    W, H = img.size
    if rank == "A" and deck.get("ace"):
        deck["ace"](img, suit, colour, SS, suit_shape)
    elif rank == "A":
        suit_shape(d, suit, W / 2, H / 2, 96 * SS, colour)
    else:
        x0, x1 = 66 * SS, (CARD_W - 66) * SS
        y0, y1 = 52 * SS, (CARD_H - 52) * SS
        size = 40 * SS
        for fx, fy in PIPS[rank]:
            cx, cy = x0 + fx * (x1 - x0), y0 + fy * (y1 - y0)
            if fy > 0.5:  # lower pips point the other way, as on real cards
                pip = Image.new("RGBA", (size * 2, size * 2), (0, 0, 0, 0))
                suit_shape(ImageDraw.Draw(pip), suit, size, size, size, colour)
                pip = pip.rotate(180)
                img.alpha_composite(pip, (int(cx - size), int(cy - size)))
            else:
                suit_shape(d, suit, cx, cy, size, colour)
    corner_index(img, rank, suit, deck)
    if deck.get("wear"):
        img = deck["wear"](img, seed, SS)
    return downsample(img, CARD_W, CARD_H)


def face_card(rank, suit, seed, deck):
    """A court card: our own traditional-style figure (see court_art.py) in a gold-and-oxblood frame."""
    aw, ah = court_art.W, court_art.H  # clear of the corner indices
    court_art.dress(SUIT_RED=deck["red"], SUIT_BLACK=deck["black"], **deck["court"])
    art = court_art.court_art(rank, suit, SS, suit_shape)
    outer, inner = deck["court_frame"]
    img = card_base(seed, deck)
    W, H = img.size
    x, y = (W - aw * SS) // 2, (H - ah * SS) // 2
    img.alpha_composite(art, (x, y))
    d = ImageDraw.Draw(img)
    d.rectangle([x - 3 * SS, y - 3 * SS, x + aw * SS + 3 * SS, y + ah * SS + 3 * SS], outline=outer, width=2 * SS)
    d.rectangle([x - SS, y - SS, x + aw * SS + SS, y + ah * SS + SS], outline=inner, width=SS)
    corner_index(img, rank, suit, deck)
    if deck.get("wear"):
        img = deck["wear"](img, seed, SS)
    return downsample(img, CARD_W, CARD_H)


def card_sheet(out, deck):
    sheet = Image.new("RGBA", (CARD_W * 13, CARD_H * 4), (0, 0, 0, 0))
    for r, suit in enumerate(SUITS):
        for c, rank in enumerate(RANKS):
            seed = r * 13 + c
            card = face_card(rank, suit, seed, deck) if rank in "JQK" else number_card(rank, suit, seed, deck)
            sheet.paste(card, (c * CARD_W, r * CARD_H))
    court_art.dress()
    # stored at four fifths: a phone 1080 pixels tall draws a card in your hand about 265 pixels tall
    small = sheet.resize((round(CARD_W * SHEET_SCALE) * 13, round(CARD_H * SHEET_SCALE) * 4), Image.LANCZOS)
    palette(small).save(os.path.join(out, deck["name"] + ".png"), optimize=True)
    return sheet


def card_deck(out, deck, king_suit):
    """A whole deck: its sheet, and its king alone for the collection's carousel."""
    sheet = card_sheet(out, deck)
    row = SUITS.index(king_suit)
    king = sheet.crop((12 * CARD_W, row * CARD_H, 13 * CARD_W, (row + 1) * CARD_H))
    palette(king).save(
        os.path.join(out, deck["name"] + "_king.png"), optimize=True)


CLASSIC_DECK = dict(name="cards_hd", paper=CARD_PAPER, line=PAPER_LINE, red=RED, black=INK,
                    court={}, court_frame=(GOLD_DARK, OXBLOOD))


def card_back(out, name="back_hd.png", colour=OXBLOOD, deep=OXBLOOD_DARK, suit="spades", gilt=False):
    W, H = CARD_W * SS, CARD_H * SS
    y = np.linspace(0, 1, H)[:, None, None]
    x = np.linspace(0, 1, W)[None, :, None]
    r = np.sqrt((x - 0.5) ** 2 + (y - 0.5) ** 2)
    base = np.array(colour, float) * (1.15 - 0.6 * r)
    img = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), "RGB").convert("RGBA")
    d = ImageDraw.Draw(img)
    inset = 14 * SS
    # diamond lattice inside the border
    step = 18 * SS
    lattice = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ld = ImageDraw.Draw(lattice)
    for k in range(-H, W + H, step):
        ld.line([(k, 0), (k + H, H)], fill=GOLD + (90,), width=SS)
        ld.line([(k, H), (k + H, 0)], fill=GOLD + (90,), width=SS)
    clip = Image.new("L", (W, H), 0)
    ImageDraw.Draw(clip).rounded_rectangle([inset + 6 * SS, inset + 6 * SS, W - inset - 6 * SS, H - inset - 6 * SS], 8 * SS, fill=255)
    img.alpha_composite(Image.composite(lattice, Image.new("RGBA", (W, H), (0, 0, 0, 0)), clip))
    d.rounded_rectangle([inset, inset, W - inset, H - inset], 10 * SS, outline=GOLD, width=3 * SS)
    d.rounded_rectangle([inset + 6 * SS, inset + 6 * SS, W - inset - 6 * SS, H - inset - 6 * SS], 8 * SS, outline=GOLD_DARK, width=SS)
    # medallion
    cx, cy, rad = W / 2, H / 2, 38 * SS
    d.ellipse([cx - rad, cy - rad, cx + rad, cy + rad], fill=deep, outline=GOLD, width=3 * SS)
    d.ellipse([cx - rad + 7 * SS, cy - rad + 7 * SS, cx + rad - 7 * SS, cy + rad - 7 * SS], outline=GOLD_DARK, width=SS)
    suit_shape(d, suit, cx, cy, 40 * SS, GOLD)
    if gilt:
        gild(img, d, W, H, inset, cx, cy, rad, suit)
    d.rounded_rectangle([SS, SS, W - 1 - SS, H - 1 - SS], 15 * SS, outline=CREAM_EDGE, width=5 * SS)
    img.putalpha(rounded_mask(W, H, 16 * SS))
    palette(downsample(img, CARD_W, CARD_H)).save(os.path.join(out, name), optimize=True)


def gild(img, d, W, H, inset, cx, cy, rad, suit):
    """Gold leaf for the Gilded back: a burnished band inside the border, rays from the medallion,
    a ring of pips and a gold suit in each corner."""
    band = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    bd = ImageDraw.Draw(band)
    for k, a in ((0, 255), (5, 200), (10, 140)):
        bd.rounded_rectangle([inset - (9 - k) * SS, inset - (9 - k) * SS, W - inset + (9 - k) * SS, H - inset + (9 - k) * SS],
                             12 * SS, outline=GOLD_LIGHT + (a,), width=2 * SS)
    img.alpha_composite(band)
    rays = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    rd = ImageDraw.Draw(rays)
    for k in range(24):
        a = math.radians(k * 15)
        r0, r1 = rad + 6 * SS, rad + (34 if k % 2 == 0 else 20) * SS
        rd.line([(cx + r0 * math.cos(a), cy + r0 * math.sin(a)), (cx + r1 * math.cos(a), cy + r1 * math.sin(a))],
                fill=GOLD_LIGHT + (230,), width=2 * SS)
    img.alpha_composite(rays)
    for k in range(12):
        a = math.radians(k * 30 + 15)
        px, py = cx + (rad - 4 * SS) * math.cos(a), cy + (rad - 4 * SS) * math.sin(a)
        d.ellipse([px - 2.5 * SS, py - 2.5 * SS, px + 2.5 * SS, py + 2.5 * SS], fill=GOLD_LIGHT)
    for qx, qy in ((inset + 20 * SS, inset + 20 * SS), (W - inset - 20 * SS, inset + 20 * SS),
                   (inset + 20 * SS, H - inset - 20 * SS), (W - inset - 20 * SS, H - inset - 20 * SS)):
        d.ellipse([qx - 13 * SS, qy - 13 * SS, qx + 13 * SS, qy + 13 * SS], fill=GOLD_DARK, outline=GOLD_LIGHT, width=2 * SS)
        suit_shape(d, suit, qx, qy, 14 * SS, GOLD_LIGHT)


# ---------------------------------------------------------------- table and UI

def card_slot(out):
    """An empty card's place: a dashed outline of a card, for a hand dealt with no trump card."""
    W, H, r, line = CARD_W * SS, CARD_H * SS, 16 * SS, 5 * SS
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    inset = line
    d.rounded_rectangle([inset, inset, W - 1 - inset, H - 1 - inset], r, fill=(12, 8, 5, 70))
    x0, y0, x1, y1 = inset, inset, W - 1 - inset, H - 1 - inset
    path = []
    corners = [(x1 - r, y0 + r, -90), (x1 - r, y1 - r, 0), (x0 + r, y1 - r, 90), (x0 + r, y0 + r, 180)]
    for cx, cy, start in corners:
        for k in range(0, 91, 3):
            a = math.radians(start + k)
            path.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    path.append(path[0])
    lengths = [0.0]
    for (ax, ay), (bx, by) in zip(path, path[1:]):
        lengths.append(lengths[-1] + math.hypot(bx - ax, by - ay))
    total = lengths[-1]
    dashes = 34
    period = total / dashes

    def point_at(s):
        i = max(0, min(len(path) - 2, np.searchsorted(lengths, s) - 1))
        t = (s - lengths[i]) / max(1e-6, lengths[i + 1] - lengths[i])
        return (path[i][0] + (path[i + 1][0] - path[i][0]) * t, path[i][1] + (path[i + 1][1] - path[i][1]) * t)

    for k in range(dashes):
        start = k * period
        pts = [point_at(start + period * 0.55 * j / 8) for j in range(9)]
        d.line(pts, fill=CREAM_EDGE + (200,), width=line, joint="curve")
        for p in (pts[0], pts[-1]):
            d.ellipse([p[0] - line / 2, p[1] - line / 2, p[0] + line / 2, p[1] + line / 2], fill=CREAM_EDGE + (200,))
    downsample(img, CARD_W, CARD_H).save(os.path.join(out, "card_slot.png"), optimize=True)


def table(out, name="table.jpg", dark=(20, 12, 8), lit=(92, 58, 38), gilt=False):
    """Dark warm felt under a soft overhead spotlight, falling away to near-black."""
    W, H = 1280, 640
    rng = np.random.default_rng(7)
    y = np.linspace(-1, 1, H)[:, None]
    x = np.linspace(-1, 1, W)[None, :]
    r = np.sqrt((x / 1.25) ** 2 + ((y + 0.05) / 0.95) ** 2)
    light = np.clip(1 - r, 0, 1) ** 1.6
    dark = np.array(dark, float)
    lit = np.array(lit, float)
    img = dark[None, None, :] + (lit - dark)[None, None, :] * light[..., None]
    fibre = rng.normal(0, 1, (H, W)).astype(np.float32)
    fibre = np.clip(fibre * 40 + 128, 0, 255).astype(np.uint8)
    fibre = (np.asarray(Image.fromarray(fibre, "L").filter(ImageFilter.GaussianBlur(0.8))).astype(float) - 128) / 40
    img += fibre[..., None] * 3.5
    if gilt:
        flecks = np.clip(rng.normal(0, 1, (H, W)) - 2.6, 0, None) * light
        flecks = np.asarray(Image.fromarray(np.clip(flecks * 255, 0, 255).astype(np.uint8), "L").filter(ImageFilter.GaussianBlur(0.6))) / 255.0
        img += flecks[..., None] * np.array((255, 205, 110), float) * 1.4
    Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB").save(os.path.join(out, name), quality=80, optimize=True)


def open_hand_board(out):
    """The Open Hands' own board: blue-grey slate split along its grain, a little chalk dust left on it, lit from
    above like the felts and falling away to near-black at the edges."""
    W, H = 1280, 640
    rng = np.random.default_rng(11)
    y = np.linspace(-1, 1, H)[:, None]
    x = np.linspace(-1, 1, W)[None, :]
    r = np.sqrt((x / 1.25) ** 2 + ((y + 0.05) / 0.95) ** 2)
    light = np.clip(1 - r, 0, 1) ** 1.5
    dark, lit = np.array((10, 12, 15), float), np.array((78, 88, 98), float)
    img = dark[None, None, :] + (lit - dark)[None, None, :] * light[..., None]
    grain = rng.normal(0, 1, (H, W // 10)).astype(np.float32)
    grain = np.asarray(Image.fromarray(np.clip(grain * 40 + 128, 0, 255).astype(np.uint8), "L").resize((W, H), Image.BICUBIC)
                       .filter(ImageFilter.GaussianBlur(1.2))).astype(float)
    img += ((grain - 128) / 40)[..., None] * 7
    speck = rng.normal(0, 1, (H, W)).astype(np.float32)
    speck = (np.asarray(Image.fromarray(np.clip(speck * 40 + 128, 0, 255).astype(np.uint8), "L").filter(ImageFilter.GaussianBlur(0.7)))
             .astype(float) - 128) / 40
    img += speck[..., None] * 2
    dust = np.clip(rng.normal(0, 1, (H // 16, W // 16)), 0, None).astype(np.float32)
    dust = np.asarray(Image.fromarray(np.clip(dust * 90, 0, 255).astype(np.uint8), "L").resize((W, H), Image.BICUBIC)
                      .filter(ImageFilter.GaussianBlur(18))).astype(float) / 255
    img += (dust * np.sqrt(light))[..., None] * np.array((150, 156, 160), float) * 0.6
    Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB").save(os.path.join(out, "open_hand_board.jpg"), quality=60, optimize=True)


def nine_patch(name, out, fill, border, width=2, radius=12, size=48, glow=None):
    S = size * SS
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    inset = (4 if glow else 1) * SS
    if glow:
        g = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        ImageDraw.Draw(g).rounded_rectangle([inset, inset, S - inset, S - inset], radius * SS, outline=glow, width=4 * SS)
        img.alpha_composite(g.filter(ImageFilter.GaussianBlur(3 * SS)))
    d.rounded_rectangle([inset, inset, S - inset, S - inset], radius * SS, fill=fill, outline=border, width=width * SS)
    downsample(img, size, size).save(os.path.join(out, name + ".png"))


def highlight_ring(out, size=64, inset=10, radius=12):
    """The gold ring that marks what something is about: a rounded outline with a soft glow inside and out, the
    middle left clear (highlight.png, a nine-patch with a 24-pixel border; the ring sits 10 pixels in)."""
    S = size * SS
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    box = [inset * SS, inset * SS, S - inset * SS, S - inset * SS]
    glow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(glow).rounded_rectangle(box, radius * SS, outline=GOLD_LIGHT + (190,), width=7 * SS)
    img.alpha_composite(glow.filter(ImageFilter.GaussianBlur(4 * SS)))
    ring = ImageDraw.Draw(img)
    ring.rounded_rectangle(box, radius * SS, outline=(184, 128, 40, 255), width=4 * SS)
    inner = [v + (1 if i < 2 else -1) * SS for i, v in enumerate(box)]
    ring.rounded_rectangle(inner, (radius - 1) * SS, outline=GOLD_LIGHT + (255,), width=2 * SS)
    downsample(img, size, size).save(os.path.join(out, "highlight.png"))


def pencil_circle(out, w=160, h=64):
    """A loose pencil loop drawn round a word, its ends crossing where the hand went past the start (pencil_circle.png,
    white for tinting, stretched to fit the word)."""
    W, H = w * SS, h * SS
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    cx, cy, rx, ry = W / 2, H / 2, W / 2 - 5 * SS, H / 2 - 5 * SS
    steps = 220
    points = []
    for i in range(steps + 1):
        t = i / steps
        a = math.radians(200) + t * math.radians(380)
        grow = 1 + 0.06 * t - 0.03
        points.append((cx + rx * grow * math.cos(a), cy - ry * (grow + 0.04 * math.sin(3 * a)) * math.sin(a) + 2 * SS * t))
    for i in range(steps):
        t = i / steps
        width = SS * (1.2 + 1.3 * math.sin(math.pi * min(1, t * 1.1)))
        alpha = int(255 * (0.55 + 0.45 * math.sin(math.pi * t)))
        d.line([points[i], points[i + 1]], fill=(255, 255, 255, alpha), width=max(1, int(width)))
    downsample(img, w, h).save(os.path.join(out, "pencil_circle.png"))


def sunken_panel(name, out, fill, border, radius=12, size=48):
    """The reverse of the turn highlight: a darker panel pressed into the table, its dim edge
    shaded on the inside (heaviest along the top), and no glow."""
    S = size * SS
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    inset = 2 * SS
    box = [inset, inset, S - inset, S - inset]
    d.rounded_rectangle(box, radius * SS, fill=fill)
    # an inner shadow: a dark ring blurred inward, kept inside the panel
    ring = Image.new("L", (S, S), 0)
    rd = ImageDraw.Draw(ring)
    rd.rounded_rectangle(box, radius * SS, outline=255, width=7 * SS)
    rd.rectangle([inset, inset, S - inset, inset + 5 * SS], fill=255)
    ring = ring.filter(ImageFilter.GaussianBlur(3 * SS))
    inside = Image.new("L", (S, S), 0)
    ImageDraw.Draw(inside).rounded_rectangle(box, radius * SS, fill=255)
    shade = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    shade.putalpha(Image.fromarray((np.asarray(ring, np.float32) * np.asarray(inside, np.float32) / 255 * 0.7).astype(np.uint8)))
    img.alpha_composite(shade)
    d = ImageDraw.Draw(img)
    d.rounded_rectangle(box, radius * SS, outline=border, width=2 * SS)
    downsample(img, size, size).save(os.path.join(out, name + ".png"))


def icon_card(fill, inner=None, broad=True):
    """A small card-shaped icon: a gold edge, optional inner border like the card back.

    Placard icons have a broad edge (on a dark card it's the outline you see, so dark and
    light icons read the same size); the bid tracker's smaller cards keep a thinner one.
    """
    W, H = 84 * SS, 108 * SS
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    if broad:
        d.rounded_rectangle([2 * SS, 2 * SS, W - 2 * SS, H - 2 * SS], 12 * SS, fill=fill, outline=GOLD, width=8 * SS)
        if inner:
            d.rounded_rectangle([14 * SS, 14 * SS, W - 14 * SS, H - 14 * SS], 6 * SS, outline=inner, width=2 * SS)
    else:
        d.rounded_rectangle([3 * SS, 3 * SS, W - 3 * SS, H - 3 * SS], 12 * SS, fill=fill, outline=GOLD, width=5 * SS)
        if inner:
            d.rounded_rectangle([11 * SS, 11 * SS, W - 11 * SS, H - 11 * SS], 7 * SS, outline=inner, width=2 * SS)
    return img, d


def struck_zero(d, W, H, colour, shadow):
    """A circle struck through, drawn twice: a dark offset copy, then the symbol."""
    r, t, k = 24 * SS, 7 * SS, 24 * SS * 0.72
    for dx, c in ((2 * SS, shadow), (0, colour)):
        d.ellipse([W / 2 - r + dx, H / 2 - r + dx, W / 2 + r + dx, H / 2 + r + dx], outline=c, width=t)
        d.line([(W / 2 - k + dx, H / 2 + k + dx), (W / 2 + k + dx, H / 2 - k + dx)], fill=c, width=t)


# Icon symbols share one size (about the spade's): ICON_SYMBOL is the hourglass's and the X's scale
# against the drawings' original, card-filling size.
ICON_SYMBOL = 0.7


def hourglass(d, W, H, colour, shadow):
    """An hourglass: a bar top and bottom, two glass bulbs meeting at the waist, sand settled below."""
    u = SS * ICON_SYMBOL
    cx, cy, hw, hh, bar = W / 2, H / 2, 20 * u, 30 * u, 5 * u
    for dx, c in ((2 * SS, shadow), (0, colour)):
        x, y = cx + dx, cy + dx
        d.rounded_rectangle([x - hw - 5 * u, y - hh - bar, x + hw + 5 * u, y - hh], 2 * u, fill=c)
        d.rounded_rectangle([x - hw - 5 * u, y + hh, x + hw + 5 * u, y + hh + bar], 2 * u, fill=c)
        glass = [(x - hw, y - hh), (x + hw, y - hh), (x + 3 * u, y), (x + hw, y + hh), (x - hw, y + hh), (x - 3 * u, y)]
        d.line(glass + [glass[0]], fill=c, width=int(5 * u), joint="curve")
        if c == colour:
            # a little sand left above, a heap below
            d.polygon([(x - 9 * u, y - 11 * u), (x + 9 * u, y - 11 * u), (x, y - 1 * u)], fill=c)
            d.polygon([(x - hw + 4 * u, y + hh - 2 * u), (x + hw - 4 * u, y + hh - 2 * u), (x, y + 13 * u)], fill=c)


def brushed_x(d, W, H, colour, shadow):
    """An X of two slightly tapered strokes, thicker near their start, with a dark offset copy behind."""
    u = SS * ICON_SYMBOL
    k = 21 * u
    for dx, c in ((2 * SS, shadow), (0, colour)):
        for (x0, y0, x1, y1) in [(-k, -k * 1.15, k, k * 1.15), (k, -k * 1.15, -k, k * 1.15)]:
            for i in range(41):
                t = i / 40
                r = (7 - 2.5 * abs(t - 0.35)) * u
                cx, cy = W / 2 + x0 + (x1 - x0) * t + dx, H / 2 + y0 + (y1 - y0) * t + dx
                d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=c)


def icons(out):
    # a won trick: a small cream card with a gold edge and a dark pip
    W, H = 84 * SS, 108 * SS
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([3 * SS, 3 * SS, W - 3 * SS, H - 3 * SS], 12 * SS, fill=CREAM, outline=GOLD, width=5 * SS)
    suit_shape(d, "spades", W / 2, H / 2, 46 * SS, INK)
    downsample(img, 84, 108).save(os.path.join(out, "icon_trick.png"))
    # a trick over the bid: an oxblood card, inner gold border, a gold brushed X with an engraved shadow
    img, d = icon_card(OXBLOOD, inner=GOLD)
    brushed_x(d, W, H, GOLD_LIGHT, shadow=OXBLOOD_DARK)
    downsample(img, 84, 108).save(os.path.join(out, "icon_over.png"))
    # a bid of zero: an espresso card, inner gold border, a gold struck-through 0 with an engraved shadow
    img, d = icon_card((44, 30, 20), inner=GOLD_DARK)
    struck_zero(d, W, H, GOLD_LIGHT, shadow=(10, 6, 4))
    downsample(img, 84, 108).save(os.path.join(out, "icon_zero.png"))
    # no bid yet: an espresso card, inner gold border, a gold hourglass with an engraved shadow
    img, d = icon_card((44, 30, 20), inner=GOLD_DARK)
    hourglass(d, W, H, GOLD_LIGHT, shadow=(10, 6, 4))
    downsample(img, 84, 108).save(os.path.join(out, "icon_waiting.png"))
    # the dealer button: a gold chip with a D
    S = 108 * SS
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse([4 * SS, 4 * SS, S - 4 * SS, S - 4 * SS], fill=GOLD, outline=GOLD_DARK, width=4 * SS)
    d.ellipse([16 * SS, 16 * SS, S - 16 * SS, S - 16 * SS], fill=GOLD_LIGHT, outline=GOLD_DARK, width=2 * SS)
    font = ImageFont.truetype(SERIF_BOLD, 56 * SS)
    d.text((S / 2, S / 2 + 2 * SS), "D", font=font, fill=ESPRESSO, anchor="mm")
    downsample(img, 108, 108).save(os.path.join(out, "icon_dealer.png"))
    # the dealer button's other face, seen as it spins: the same chip with the four suits round its middle
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse([4 * SS, 4 * SS, S - 4 * SS, S - 4 * SS], fill=GOLD, outline=GOLD_DARK, width=4 * SS)
    d.ellipse([16 * SS, 16 * SS, S - 16 * SS, S - 16 * SS], fill=GOLD_LIGHT, outline=GOLD_DARK, width=2 * SS)
    for suit, dx, dy, ink in (("spades", 0, -1, ESPRESSO), ("hearts", 1, 0, OXBLOOD), ("clubs", 0, 1, ESPRESSO),
                              ("diamonds", -1, 0, OXBLOOD)):
        suit_shape(d, suit, S / 2 + dx * 19 * SS, S / 2 + dy * 19 * SS, 20 * SS, ink)
    downsample(img, 108, 108).save(os.path.join(out, "icon_dealer_back.png"))


def level_badges(out):
    """Difficulty badges: gold-rimmed chips like the dealer button, with one, two or three spades (Hard in oxblood)."""
    for level, name, fill in ((1, "easy", (44, 30, 20)), (2, "normal", (44, 30, 20)), (3, "hard", OXBLOOD)):
        S = 108 * SS
        img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        d.ellipse([4 * SS, 4 * SS, S - 4 * SS, S - 4 * SS], fill=fill, outline=GOLD, width=5 * SS)
        d.ellipse([14 * SS, 14 * SS, S - 14 * SS, S - 14 * SS], outline=GOLD_DARK, width=2 * SS)
        c = S / 2
        pips = {1: [(c, c)], 2: [(c - 17 * SS, c), (c + 17 * SS, c)],
                3: [(c, c - 15 * SS), (c - 18 * SS, c + 14 * SS), (c + 18 * SS, c + 14 * SS)]}[level]
        size = {1: 40, 2: 30, 3: 28}[level] * SS
        for (x, y) in pips:
            suit_shape(d, "spades", x + 1.5 * SS, y + 1.5 * SS, size, (10, 6, 4))
            suit_shape(d, "spades", x, y, size, GOLD_LIGHT)
        downsample(img, 108, 108).save(os.path.join(out, "level_" + name + ".png"))


def gilt_ring(out):
    """The gilding around a champion's level badge: a double gold ring set with eight diamonds, open in the middle
    so the badge shows through (drawn 1.3 times the badge's size)."""
    S = 140 * SS
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c = S / 2
    for r, colour, width in ((64, GOLD_DARK, 3), (60, GOLD_LIGHT, 4), (55, GOLD, 2)):
        d.ellipse([c - r * SS, c - r * SS, c + r * SS, c + r * SS], outline=colour + (255,), width=width * SS)
    for k in range(8):
        a = math.pi / 4 * k
        x, y = c + math.cos(a) * 60 * SS, c + math.sin(a) * 60 * SS
        suit_shape(d, "diamonds", x, y, 14 * SS, GOLD_LIGHT + (255,))
    palette(downsample(img, 140, 140)).save(os.path.join(out, "gilt_ring.png"), optimize=True)


def bid_icons(out):
    """The table's bid tracker, one card per trick in the hand: open (no bid on it yet), bid, and bid over the hand."""
    W, H = 84 * SS, 108 * SS
    # open: a faint silhouette of a card
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([4 * SS, 4 * SS, W - 4 * SS, H - 4 * SS], 12 * SS, fill=(70, 52, 36, 120),
                        outline=(150, 118, 70, 210), width=5 * SS)
    downsample(img, 84, 108).save(os.path.join(out, "bid_open.png"))
    # bid: a cream card with an inner gold border and a small gold diamond
    img, d = icon_card(CREAM, inner=GOLD_DARK, broad=False)
    c, r = (W / 2, H / 2), 13 * SS
    d.polygon([(c[0], c[1] - r * 1.3), (c[0] + r, c[1]), (c[0], c[1] + r * 1.3), (c[0] - r, c[1])], fill=GOLD_DARK)
    downsample(img, 84, 108).save(os.path.join(out, "bid_taken.png"))
    # over: the same card in a warm red, for bids beyond the cards in the hand
    img, d = icon_card((178, 46, 36), inner=GOLD_LIGHT, broad=False)
    d.polygon([(c[0], c[1] - r * 1.3), (c[0] + r, c[1]), (c[0], c[1] + r * 1.3), (c[0] - r, c[1])], fill=GOLD_LIGHT)
    downsample(img, 84, 108).save(os.path.join(out, "bid_over.png"))


NUMERAL_FONT = "/usr/share/texmf/fonts/opentype/public/tex-gyre/texgyrepagella-bold.otf"


def bid_digits(out):
    """Bid numerals 0-9 in one strip, then a plain 0 for the tens: gold, shaded darker toward
    the foot, with a dark edge and an engraved shadow; the first 0 (a bid of zero) is struck
    through like the zero-bid icon.
    The numeral font must be TeX Gyre Pagella: its empty-set sign is the slashed zero."""
    CW, CH = 64, 88
    W, H = CW * SS, CH * SS
    font = ImageFont.truetype(NUMERAL_FONT, 80 * SS)
    strip = Image.new("RGBA", (CW * 11, CH), (0, 0, 0, 0))
    for n in range(11):
        mask = Image.new("L", (W, H), 0)
        md = ImageDraw.Draw(mask)
        cx, cy = W / 2, H / 2 + 2 * SS
        # the 0 is the font's own slashed zero (the empty-set sign, drawn as its 0 struck through)
        if n == 0:
            # its slash reaches past the other digits, so a little smaller, centred on its own outline
            zero = ImageFont.truetype(NUMERAL_FONT, 72 * SS)
            l, t, r, b = md.textbbox((0, 0), "\u2205", font=zero)
            md.text((cx - (l + r) / 2, H / 2 - (t + b) / 2), "\u2205", font=zero, fill=255)
        else:
            md.text((cx, cy), str(n % 10), font=font, fill=255, anchor="mm")
        edge = mask.filter(ImageFilter.MaxFilter(2 * (2 * SS) + 1))
        img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        # engraved shadow, then a dark edge, then the gold
        shadow = Image.new("RGBA", (W, H), (10, 6, 4, 200))
        img.paste(shadow, (3 * SS, 3 * SS), edge)
        img.paste(Image.new("RGBA", (W, H), ESPRESSO + (255,)), (0, 0), edge)
        grad = Image.new("RGBA", (W, H))
        gd = ImageDraw.Draw(grad)
        for yy in range(H):
            t = min(max((yy - H * 0.22) / (H * 0.56), 0), 1)
            c = tuple(int(a + (b - a) * t) for a, b in zip((255, 232, 170), GOLD_DARK))
            gd.line([(0, yy), (W, yy)], fill=c + (255,))
        img.paste(grad, (0, 0), mask)
        strip.paste(downsample(img, CW, CH), (n * CW, 0))
    palette(strip).save(os.path.join(out, "bid_digits.png"), optimize=True)


def sprites(out):
    # soft shadow for cards: a blurred rounded rectangle with margin all round (card area 120x160 of 160x200)
    S = 4
    img = Image.new("L", (160 * S, 200 * S), 0)
    ImageDraw.Draw(img).rounded_rectangle([20 * S, 20 * S, 140 * S, 180 * S], 10 * S, fill=255)
    img = img.filter(ImageFilter.GaussianBlur(9 * S)).resize((160, 200), Image.LANCZOS)
    shadow = Image.new("RGBA", (160, 200), (0, 0, 0, 0))
    shadow.putalpha(img)
    shadow.save(os.path.join(out, "shadow.png"))
    # glow particle: white, fading out radially (tinted gold when drawn)
    n = 64
    y, x = np.mgrid[0:n, 0:n]
    r = np.sqrt((x - n / 2 + 0.5) ** 2 + (y - n / 2 + 0.5) ** 2) / (n / 2)
    a = np.clip(1 - r, 0, 1) ** 2.2
    glow = np.zeros((n, n, 4), np.uint8)
    glow[..., :3] = 255
    glow[..., 3] = (a * 255).astype(np.uint8)
    Image.fromarray(glow, "RGBA").save(os.path.join(out, "glow.png"))


def chapter_cosmetics(out):
    """Each chapter's prize: a card back and a felt. Chapter 1: emerald and club, a card-room green;
    2: midnight and diamond, a late-night navy; 3: amethyst and heart, a deep purple; 4: gilded and spade, gold leaf
    on old gold."""
    card_back(out, "back_ch1.png", colour=(22, 92, 58), deep=(10, 48, 30), suit="clubs")
    table(out, "table_ch1.jpg", dark=(6, 18, 12), lit=(30, 86, 56))
    card_back(out, "back_ch2.png", colour=(24, 38, 92), deep=(10, 16, 46), suit="diamonds")
    table(out, "table_ch2.jpg", dark=(6, 9, 22), lit=(30, 44, 92))
    card_back(out, "back_ch3.png", colour=(98, 40, 150), deep=(44, 14, 74), suit="hearts")
    table(out, "table_ch3.jpg", dark=(14, 6, 22), lit=(72, 34, 108))
    card_back(out, "back_ch4.png", colour=(150, 108, 34), deep=(70, 44, 10), suit="spades", gilt=True)
    table(out, "table_ch4.jpg", dark=(20, 14, 6), lit=(96, 70, 30), gilt=True)


def chapter_plaques(out):
    """The campaign hall's chapters: a tall arched plaque framed in gold, like a doorway, in a lit
    (wine) and a locked (ash) version."""
    W, H = 200 * SS, 300 * SS
    for name, top, bottom, edge, inner in (("plaque.png", (92, 30, 26), (40, 12, 12), GOLD, GOLD_DARK),
                                          ("plaque_locked.png", (46, 40, 36), (20, 17, 15), GOLD_DARK, (70, 58, 40))):
        y = np.linspace(0, 1, H)[:, None, None]
        x = np.linspace(0, 1, W)[None, :, None]
        glow = np.clip(1 - np.sqrt((x - 0.5) ** 2 * 3 + (y - 0.35) ** 2), 0, 1)
        fill = np.array(bottom, float) + (np.array(top, float) - np.array(bottom, float)) * glow
        body = Image.fromarray(np.clip(fill, 0, 255).astype(np.uint8), "RGB").convert("RGBA")
        mask = Image.new("L", (W, H), 0)
        md = ImageDraw.Draw(mask)
        r = W / 2
        md.ellipse([0, 0, W - 1, 2 * r], fill=255)
        md.rectangle([0, r, W - 1, H - 1], fill=255)
        body.putalpha(mask)
        d = ImageDraw.Draw(body)
        for inset, colour, width in ((3 * SS, edge, 4 * SS), (12 * SS, inner, 2 * SS), (17 * SS, edge, 1 * SS)):
            rr = r - inset
            d.arc([inset, inset, W - 1 - inset, inset + 2 * rr], 180, 360, fill=colour, width=width)
            d.line([(inset + width / 2 - SS, r), (inset + width / 2 - SS, H - 1 - inset)], fill=colour, width=width)
            d.line([(W - 1 - inset - width / 2 + SS, r), (W - 1 - inset - width / 2 + SS, H - 1 - inset)], fill=colour, width=width)
            d.line([(inset, H - 1 - inset - width / 2 + SS), (W - 1 - inset, H - 1 - inset - width / 2 + SS)], fill=colour, width=width)
        for cx, cy, size in ((W / 2, 12 * SS, 14 * SS), (14 * SS, H - 14 * SS, 10 * SS), (W - 14 * SS, H - 14 * SS, 10 * SS)):
            suit_shape(d, "diamonds", cx, cy, size, edge)
        downsample(body, 200, 300).save(os.path.join(out, name), optimize=True)
    duel_plaques(out)


def duel_plaques(out):
    """The duel's door in the hall: the same arch, but darker, in a heavy double gilt frame studded with iron,
    gold filigree in its corners, in a lit and a locked version. Its crown is drawn apart (hall(), duel_crown.png), as it
    stands above the arch."""
    W, H = 200 * SS, 300 * SS
    r = W / 2
    for name, top, bottom, edge, inner, stud in (("plaque_duel.png", (70, 14, 18), (14, 4, 6), GOLD_LIGHT, GOLD, (54, 46, 40)),
                                                ("plaque_duel_locked.png", (40, 34, 32), (14, 12, 11), GOLD_DARK, (88, 72, 46),
                                                 (40, 36, 32))):
        y = np.linspace(0, 1, H)[:, None, None]
        x = np.linspace(0, 1, W)[None, :, None]
        glow = np.clip(1 - np.sqrt((x - 0.5) ** 2 * 3 + (y - 0.3) ** 2), 0, 1) ** 1.4
        fill = np.array(bottom, float) + (np.array(top, float) - np.array(bottom, float)) * glow
        body = Image.fromarray(np.clip(fill, 0, 255).astype(np.uint8), "RGB").convert("RGBA")
        mask = Image.new("L", (W, H), 0)
        md = ImageDraw.Draw(mask)
        md.ellipse([0, 0, W - 1, 2 * r], fill=255)
        md.rectangle([0, r, W - 1, H - 1], fill=255)
        body.putalpha(mask)
        d = ImageDraw.Draw(body)

        def frame(inset, colour, width):
            rr = r - inset
            d.arc([inset, inset, W - 1 - inset, inset + 2 * rr], 180, 360, fill=colour, width=width)
            d.line([(inset + width / 2 - SS, r), (inset + width / 2 - SS, H - 1 - inset)], fill=colour, width=width)
            d.line([(W - 1 - inset - width / 2 + SS, r), (W - 1 - inset - width / 2 + SS, H - 1 - inset)], fill=colour, width=width)
            d.line([(inset, H - 1 - inset - width / 2 + SS), (W - 1 - inset, H - 1 - inset - width / 2 + SS)], fill=colour, width=width)

        for inset, colour, width in ((2 * SS, edge, 7 * SS), (11 * SS, GOLD_DARK, 2 * SS), (15 * SS, inner, 3 * SS),
                                     (21 * SS, edge, 1 * SS)):
            frame(inset, colour, width)
        rr = r - 6 * SS
        for k in range(15):
            a = math.radians(180 + 180 * (k + 0.5) / 15)
            sx, sy = W / 2 + rr * math.cos(a), r + rr * math.sin(a)
            d.ellipse([sx - 3 * SS, sy - 3 * SS, sx + 3 * SS, sy + 3 * SS], fill=stud, outline=GOLD_DARK, width=SS)
        for k in range(6):
            sy = r + 18 * SS + k * (H - r - 36 * SS) / 5
            for sx in (6 * SS, W - 6 * SS):
                d.ellipse([sx - 3 * SS, sy - 3 * SS, sx + 3 * SS, sy + 3 * SS], fill=stud, outline=GOLD_DARK, width=SS)
        for cx, sgn in ((24 * SS, 1), (W - 24 * SS, -1)):
            by = H - 24 * SS
            for k in range(3):
                d.arc([cx - (8 + 6 * k) * SS * (1 if sgn > 0 else 1), by - (8 + 6 * k) * SS, cx + (8 + 6 * k) * SS,
                       by + (8 + 6 * k) * SS], 270 if sgn > 0 else 180, 360 if sgn > 0 else 270, fill=inner, width=SS)
        body.putalpha(mask)
        downsample(body, 200, 300).save(os.path.join(out, name), optimize=True)


def campaign_art(out):
    """The campaign's cards: a dark face framed in gold for chapters and steps, a gold emblem per
    suit (each chapter has one), an icon per step, and the diamond pips that mark steps done."""
    W, H = CARD_W * SS, CARD_H * SS
    y = np.linspace(0, 1, H)[:, None, None]
    x = np.linspace(0, 1, W)[None, :, None]
    r = np.sqrt((x - 0.5) ** 2 + (y - 0.45) ** 2)
    face = np.array((58, 26, 20), float) * (1.2 - 0.7 * r)
    img = Image.fromarray(np.clip(face, 0, 255).astype(np.uint8), "RGB").convert("RGBA")
    d = ImageDraw.Draw(img)
    inset = 10 * SS
    d.rounded_rectangle([inset, inset, W - inset, H - inset], 10 * SS, outline=GOLD, width=3 * SS)
    d.rounded_rectangle([inset + 7 * SS, inset + 7 * SS, W - inset - 7 * SS, H - inset - 7 * SS], 7 * SS, outline=GOLD_DARK, width=SS)
    for cx, cy in [(inset + 7 * SS, inset + 7 * SS), (W - inset - 7 * SS, inset + 7 * SS), (inset + 7 * SS, H - inset - 7 * SS), (W - inset - 7 * SS, H - inset - 7 * SS)]:
        suit_shape(d, "diamonds", cx, cy, 16 * SS, GOLD)
    d.rounded_rectangle([SS, SS, W - 1 - SS, H - 1 - SS], 15 * SS, outline=GOLD_DARK, width=4 * SS)
    img.putalpha(rounded_mask(W, H, 16 * SS))
    downsample(img, CARD_W, CARD_H).save(os.path.join(out, "campaign_face.png"), optimize=True)

    def icon(name, draw_it):
        S = 264 * SS
        im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        draw_it(ImageDraw.Draw(im), S)
        downsample(im, 264, 264).save(os.path.join(out, name + ".png"))

    for suit in ("spades", "diamonds", "hearts", "clubs"):
        icon("emblem_" + suit, lambda dr, S, suit=suit: suit_shape(dr, suit, S / 2, S / 2, S * 0.86, GOLD + (255,)))

    def small_card(dr, cx, cy, w, h, angle, fill):
        pts = [(-w / 2, -h / 2), (w / 2, -h / 2), (w / 2, h / 2), (-w / 2, h / 2)]
        a = math.radians(angle)
        rot = [(cx + px * math.cos(a) - py * math.sin(a), cy + px * math.sin(a) + py * math.cos(a)) for px, py in pts]
        dr.polygon(rot, fill=fill, outline=GOLD_DARK + (255,), width=3 * SS)

    def table_icon(dr, S):
        for k, ang in enumerate((-22, 0, 22)):
            small_card(dr, S / 2 + (k - 1) * S * 0.14, S * 0.56, S * 0.32, S * 0.46, ang, GOLD + (255,))
        suit_shape(dr, "spades", S / 2, S * 0.52, S * 0.18, GOLD_DARK + (255,))

    def shots_icon(dr, S):
        c = S / 2
        for rr, col in ((0.44, GOLD), (0.32, GOLD_DARK), (0.2, GOLD), (0.08, GOLD_DARK)):
            dr.ellipse([c - rr * S, c - rr * S, c + rr * S, c + rr * S], fill=col + (255,))
        dr.line([(S * 0.86, S * 0.14), (c + 2 * SS, c - 2 * SS)], fill=GOLD_LIGHT + (255,), width=5 * SS)
        dr.polygon([(c, c), (c + 0.1 * S, c - 0.03 * S), (c + 0.03 * S, c - 0.1 * S)], fill=GOLD_LIGHT + (255,))

    def duel_icon(dr, S):
        small_card(dr, S * 0.4, S * 0.52, S * 0.36, S * 0.52, -18, GOLD + (255,))
        small_card(dr, S * 0.6, S * 0.48, S * 0.36, S * 0.52, 18, GOLD_LIGHT + (255,))
        suit_shape(dr, "hearts", S * 0.6, S * 0.48, S * 0.16, GOLD_DARK + (255,))

    icon("step_table", table_icon)
    icon("step_shots", shots_icon)
    icon("step_duel", duel_icon)
    icon("pip_on", lambda dr, S: suit_shape(dr, "diamonds", S / 2, S / 2, S * 0.9, GOLD_LIGHT + (255,)))


def play_menu_icons(out):
    """Gold icons for the Play screen's cards: continue, campaign, custom game, high scores."""
    def icon(name, draw_it):
        S = 264 * SS
        im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        draw_it(ImageDraw.Draw(im), S)
        palette(downsample(im, 264, 264)).save(os.path.join(out, name + ".png"), optimize=True)

    gold, dark, light = GOLD + (255,), GOLD_DARK + (255,), GOLD_LIGHT + (255,)

    def resume(d, S):
        c, r = S / 2, S * 0.42
        d.ellipse([c - r, c - r, c + r, c + r], outline=gold, width=6 * SS)
        d.polygon([(c - r * 0.35, c - r * 0.5), (c + r * 0.55, c), (c - r * 0.35, c + r * 0.5)], fill=light)

    def campaign(d, S):
        d.line([(S * 0.3, S * 0.12), (S * 0.3, S * 0.9)], fill=dark, width=6 * SS)
        d.polygon([(S * 0.32, S * 0.14), (S * 0.82, S * 0.28), (S * 0.32, S * 0.44)], fill=gold)
        suit_shape(d, "spades", S * 0.46, S * 0.29, S * 0.16, dark)
        d.ellipse([S * 0.22, S * 0.84, S * 0.38, S * 0.94], fill=gold)

    def custom(d, S):
        for k, at in enumerate((0.3, 0.6, 0.45)):
            y = S * (0.25 + 0.25 * k)
            d.line([(S * 0.14, y), (S * 0.86, y)], fill=dark, width=6 * SS)
            x = S * (0.14 + 0.72 * at)
            d.ellipse([x - S * 0.08, y - S * 0.08, x + S * 0.08, y + S * 0.08], fill=gold, outline=light, width=2 * SS)

    icon("menu_continue", resume)
    icon("menu_campaign", campaign)
    icon("menu_custom", custom)


def badge(out):
    """A gold medal with a star, for the badges in the Hall of Fame; unearned ones are drawn dim."""
    S = 108 * SS
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c, r = S / 2, S / 2 - 4 * SS
    d.ellipse([c - r, c - r, c + r, c + r], fill=GOLD_DARK + (255,))
    d.ellipse([c - r + 6 * SS, c - r + 6 * SS, c + r - 6 * SS, c + r - 6 * SS], fill=GOLD + (255,), outline=GOLD_LIGHT + (255,), width=2 * SS)
    points = []
    for k in range(10):
        a = math.pi / 2 + k * math.pi / 5
        rr = (r - 18 * SS) if k % 2 == 0 else (r - 18 * SS) * 0.45
        points.append((c + rr * math.cos(a), c - rr * math.sin(a)))
    d.polygon(points, fill=GOLD_LIGHT + (255,), outline=GOLD_DARK + (255,))
    downsample(img, 108, 108).save(os.path.join(out, "badge.png"))


# ---------------------------------------------------------------- badges

BADGE, BADGE_RIM, BADGE_CLEARANCE, BADGE_SHRINK = 256, 7, 6, 0.96
GOLD_METAL = ((96, 64, 22), (206, 160, 70), (252, 230, 168))
SILVER_METAL = ((78, 82, 92), (176, 182, 192), (248, 250, 252))
BRONZE_METAL = ((84, 42, 20), (182, 106, 58), (244, 196, 150))


def suit_outline(suit):
    return lambda d, cx, cy, s, f: suit_shape(d, suit, cx, cy, s, f)


def round_outline(d, cx, cy, s, f):
    d.ellipse([cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2], fill=f)


def star_outline(d, cx, cy, s, f):
    pts = []
    for k in range(16):
        a = -math.pi / 2 + k * math.pi / 8
        r = s / 2 if k % 2 == 0 else s / 2 * 0.74
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    d.polygon(pts, fill=f)


def hexagon_outline(d, cx, cy, s, f):
    d.polygon([(cx + s / 2 * math.cos(-math.pi / 2 + k * math.pi / 3), cy + s / 2 * math.sin(-math.pi / 2 + k * math.pi / 3))
               for k in range(6)], fill=f)


def shield_outline(d, cx, cy, s, f):
    pts = [(cx - 0.42 * s, cy - 0.46 * s), (cx, cy - 0.40 * s), (cx + 0.42 * s, cy - 0.46 * s), (cx + 0.42 * s, cy + 0.02 * s)]
    for k in range(1, 13):
        t = k / 12
        pts.append((cx + 0.42 * s * (1 - t) ** 1.3, cy + 0.02 * s + 0.48 * s * math.sin(t * math.pi / 2)))
    pts += [(cx - x + cx, y) for x, y in reversed(pts[3:])][1:]
    d.polygon(pts, fill=f)


def rosette_outline(d, cx, cy, s, f):
    pts = []
    for k in range(96):
        t = k / 96 * math.pi * 2
        r = s / 2 * (0.9 + 0.1 * abs(math.cos(t * 6)))
        pts.append((cx + r * math.cos(t), cy + r * math.sin(t)))
    d.polygon(pts, fill=f)


def crown_motif(d, cx, cy, s, f):
    w, h = 0.30 * s, 0.22 * s
    base = cy + h / 2
    d.polygon([(cx - w, base), (cx - w, cy - h / 2), (cx - w / 2, cy + h * 0.05), (cx, cy - h * 0.75),
               (cx + w / 2, cy + h * 0.05), (cx + w, cy - h / 2), (cx + w, base)], fill=f)
    for x, y in ((cx - w, cy - h / 2), (cx, cy - h * 0.75), (cx + w, cy - h / 2)):
        r = 0.035 * s
        d.ellipse([x - r, y - r, x + r, y + r], fill=f)
    d.rectangle([cx - w, base + 0.03 * s, cx + w, base + 0.08 * s], fill=f)


def chevrons_motif(d, cx, cy, s, f):
    for k in range(3):
        y = cy + 0.12 * s - k * 0.11 * s
        d.line([(cx - 0.17 * s, y + 0.09 * s), (cx, y - 0.02 * s), (cx + 0.17 * s, y + 0.09 * s)], fill=f, width=int(0.05 * s), joint="curve")


def mask_motif(d, cx, cy, s, f):
    top, bottom = [], []
    for k in range(25):
        t = k / 24
        x = cx + (t - 0.5) * 0.7 * s
        u = abs(t - 0.5) * 2
        top.append((x, cy - 0.06 * s - 0.1 * s * u ** 3 + 0.03 * s * (1 - u) ** 4))
        bottom.append((x, cy + 0.1 * s - 0.12 * s * u ** 2.5 - 0.06 * s * max(0, 1 - u * 4)))
    d.polygon(top + list(reversed(bottom)), fill=f)
    for side in (-1, 1):
        ex = cx + side * 0.15 * s
        d.polygon([(ex - side * 0.08 * s, cy + 0.01 * s), (ex, cy - 0.04 * s), (ex + side * 0.08 * s, cy - 0.02 * s),
                   (ex + side * 0.02 * s, cy + 0.04 * s)], fill=0)


def closed_eye_motif(d, cx, cy, s, f):
    w = 0.24 * s
    d.arc([cx - w, cy - 0.22 * s, cx + w, cy + 0.1 * s], 20, 160, fill=f, width=int(0.05 * s))
    for k in range(5):
        a = math.radians(40 + k * 25)
        x0, y0 = cx + w * 0.98 * math.cos(a), cy - 0.06 * s + 0.16 * s * math.sin(a)
        d.line([(x0, y0), (x0 + 0.06 * s * math.cos(a), y0 + 0.07 * s * math.sin(a))], fill=f, width=int(0.035 * s))


def hourglass_motif(d, cx, cy, s, f):
    w, h, bar = 0.16 * s, 0.22 * s, 0.04 * s
    d.rectangle([cx - w - 0.03 * s, cy - h - bar, cx + w + 0.03 * s, cy - h], fill=f)
    d.rectangle([cx - w - 0.03 * s, cy + h, cx + w + 0.03 * s, cy + h + bar], fill=f)
    d.polygon([(cx - w, cy - h), (cx + w, cy - h), (cx + 0.025 * s, cy), (cx + w, cy + h), (cx - w, cy + h), (cx - 0.025 * s, cy)], fill=f)


def swords_motif(d, cx, cy, s, f):
    for side in (-1, 1):
        blade = Image.new("L", d.im.size, 0)
        bd = ImageDraw.Draw(blade)
        bd.polygon([(cx - 0.03 * s, cy + 0.2 * s), (cx - 0.03 * s, cy - 0.28 * s), (cx, cy - 0.34 * s), (cx + 0.03 * s, cy - 0.28 * s),
                    (cx + 0.03 * s, cy + 0.2 * s)], fill=255)
        bd.rectangle([cx - 0.11 * s, cy + 0.18 * s, cx + 0.11 * s, cy + 0.23 * s], fill=255)
        bd.rectangle([cx - 0.022 * s, cy + 0.23 * s, cx + 0.022 * s, cy + 0.33 * s], fill=255)
        bd.ellipse([cx - 0.04 * s, cy + 0.32 * s, cx + 0.04 * s, cy + 0.4 * s], fill=255)
        blade = blade.rotate(side * 38, center=(cx, cy + 0.03 * s), resample=Image.BICUBIC)
        d.bitmap((0, 0), blade, fill=f)


def check_motif(d, cx, cy, s, f):
    d.line([(cx - 0.2 * s, cy + 0.0 * s), (cx - 0.05 * s, cy + 0.15 * s), (cx + 0.22 * s, cy - 0.16 * s)], fill=f, width=int(0.08 * s), joint="curve")


def chips_motif(d, cx, cy, s, f):
    w, h = 0.24 * s, 0.085 * s
    for k in range(3):
        y = cy + 0.13 * s - k * 0.1 * s
        d.rectangle([cx - w, y - 0.04 * s, cx + w, y], fill=f)
        d.ellipse([cx - w, y - h / 2, cx + w, y + h / 2], fill=f)
        d.ellipse([cx - w, y - 0.04 * s - h / 2, cx + w, y - 0.04 * s + h / 2], fill=f)
        if k < 2:
            d.arc([cx - w, y - 0.06 * s - h / 2, cx + w, y - 0.06 * s + h / 2], 0, 180, fill=0, width=int(0.012 * s))


def flag_motif(d, cx, cy, s, f):
    d.rectangle([cx - 0.15 * s, cy - 0.24 * s, cx - 0.11 * s, cy + 0.26 * s], fill=f)
    pts = [(cx - 0.11 * s, cy - 0.22 * s)]
    for k in range(9):
        t = k / 8
        pts.append((cx - 0.11 * s + t * 0.3 * s, cy - 0.22 * s + 0.03 * s * math.sin(t * math.pi * 2)))
    for k in range(8, -1, -1):
        t = k / 8
        pts.append((cx - 0.11 * s + t * 0.3 * s, cy + 0.0 * s + 0.03 * s * math.sin(t * math.pi * 2)))
    d.polygon(pts, fill=f)


def mask_of(drawer, scale, dy=0.0):
    S = BADGE * SS
    m = Image.new("L", (S, S), 0)
    drawer(ImageDraw.Draw(m), S / 2, S / 2 + dy * S, S * scale, 255)
    return m


def arr(img):
    return np.asarray(img, dtype=np.float64) / 255


def lambert(height, strength):
    gy, gx = np.gradient(height)
    nx, ny, nz = -gx * strength, -gy * strength, np.ones_like(height)
    n = np.sqrt(nx * nx + ny * ny + nz * nz)
    lx, ly, lz = -0.55, -0.65, 0.52
    ll = math.sqrt(lx * lx + ly * ly + lz * lz)
    return np.clip((nx * lx + ny * ly + nz * lz) / (n * ll), 0, 1)


def metal(t, stops):
    dark, mid, light = (np.array(c, np.float64) for c in stops)
    t = t[..., None]
    low = dark + (mid - dark) * np.clip(t / 0.6, 0, 1)
    high = mid + (light - mid) * np.clip((t - 0.6) / 0.3, 0, 1)
    out = np.where(t < 0.6, low, high)
    spec = np.clip((t - 0.9) / 0.1, 0, 1) ** 2
    return out + (255 - out) * spec


def fitted_motif(motif, scale, dy, inner):
    """The motif at the largest scale up to the one asked for that keeps it clear of the rim by BADGE_CLEARANCE."""
    room = arr(inner.filter(ImageFilter.GaussianBlur(BADGE_CLEARANCE * SS)).point(lambda v: 255 if v > 250 else 0))
    sign = mask_of(motif, scale, dy)
    while (arr(sign) * (1 - room)).max() > 0.5:
        scale *= BADGE_SHRINK
        sign = mask_of(motif, scale, dy)
    return sign


def badge_image(outline, motif, enamel, stops, motif_dy=0.0, motif_scale=0.88, outline_scale=0.88):
    S = BADGE * SS
    outer = mask_of(outline, outline_scale)
    inner = outer.filter(ImageFilter.GaussianBlur(BADGE_RIM * SS)).point(lambda v: 255 if v > 242 else 0).filter(ImageFilter.GaussianBlur(SS))
    sign = fitted_motif(motif, motif_scale, motif_dy, inner)
    o, i, m = arr(outer), arr(inner), arr(sign)
    b = 5 * SS
    height = (arr(outer.filter(ImageFilter.GaussianBlur(b))) - 0.45 * arr(inner.filter(ImageFilter.GaussianBlur(b * 0.6)))
              + 0.55 * arr(sign.filter(ImageFilter.GaussianBlur(b * 0.5))))
    light = lambert(height, 34 * SS)
    flat = lambert(np.zeros_like(height), 1)[0, 0]
    shine = np.clip(light / max(flat, 1e-6) * 0.62, 0, 1)
    metal_rgb = metal(shine, stops)
    yy, xx = np.mgrid[0:S, 0:S] / S
    base = np.array(enamel, np.float64)
    depth = 1.15 - 0.45 * yy
    shadow = arr(sign.transform(sign.size, Image.AFFINE, (1, 0, -3 * SS, 0, 1, -4 * SS)).filter(ImageFilter.GaussianBlur(3 * SS)))
    enamel_rgb = base * (depth * (0.55 + 0.6 * light / max(flat, 1e-6) * 0.6))[..., None] * (1 - 0.45 * shadow)[..., None]
    gloss = np.clip(1 - np.hypot((xx - 0.36) / 0.32, (yy - 0.3) / 0.18), 0, 1) ** 1.6 * 0.35
    enamel_rgb = enamel_rgb + (255 - enamel_rgb) * gloss[..., None]
    is_metal = np.clip(o - i + m, 0, 1)
    rgb = enamel_rgb * (1 - is_metal)[..., None] + metal_rgb * is_metal[..., None]
    img = np.zeros((S, S, 4), np.float64)
    img[..., :3] = np.clip(rgb, 0, 255)
    img[..., 3] = o * 255
    face = Image.fromarray(img.astype(np.uint8), "RGBA")
    drop = outer.transform(outer.size, Image.AFFINE, (1, 0, 0, 0, 1, -6 * SS)).filter(ImageFilter.GaussianBlur(5 * SS))
    shade = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    shade.putalpha(drop.point(lambda v: int(v * 0.6)))
    shade.alpha_composite(face)
    return shade.resize((BADGE, BADGE), Image.LANCZOS)


CHAMPION_BADGES = [
    ("badge_ch1.png", suit_outline("spades"), crown_motif, (26, 128, 78), GOLD_METAL, 0.04),
    ("badge_ch2.png", suit_outline("diamonds"), chevrons_motif, (34, 58, 150), GOLD_METAL, 0.0),
    ("badge_ch3.png", suit_outline("hearts"), mask_motif, (112, 48, 176), GOLD_METAL, -0.06, 0.82),
    ("badge_ch4.png", suit_outline("clubs"), hourglass_motif, (196, 128, 34), SILVER_METAL, -0.08),
]
FEAT_BADGES = [
    ("badge_first_duel.png", round_outline, swords_motif, (48, 92, 148), SILVER_METAL, 0.0),
    ("badge_clean_sweep.png", star_outline, check_motif, (18, 122, 122), SILVER_METAL, 0.0),
    ("badge_big_spender.png", hexagon_outline, chips_motif, (156, 22, 40), GOLD_METAL, 0.0),
    ("badge_poker_face.png", shield_outline, closed_eye_motif, (34, 32, 40), SILVER_METAL, 0.02),
    ("badge_marathoner.png", rosette_outline, flag_motif, (204, 92, 52), BRONZE_METAL, 0.0),
]


def badges(out):
    """Every badge in the Hall of Fame's case, each its own shape, enamel, metal and sign: the four champions' in
    their chapter's suit and colour, then the feats'. Drawn in enamel set in a raised metal rim, lit from the top left,
    on a soft drop shadow (the game draws an unearned one as a dark imprint of the same shape)."""
    for name, outline, motif, enamel, stops, *placing in CHAMPION_BADGES + FEAT_BADGES:
        badge_image(outline, motif, enamel, stops, *placing).save(os.path.join(out, name))


WATCH_W = 256
WATCH_H = 302
WATCH_RED = (178, 40, 32)
CINZEL = os.path.join(HERE, "fonts", "Cinzel.ttf")


def watch_point(cx, cy, r, turn):
    a = turn * 2 * math.pi - math.pi / 2
    return cx + math.cos(a) * r, cy + math.sin(a) * r


def watch_ticks(d, cx, cy, r, long, short, count, width):
    for i in range(count):
        major = i % 5 == 0
        x0, y0 = watch_point(cx, cy, r, i / count)
        x1, y1 = watch_point(cx, cy, r - (long if major else short), i / count)
        d.line([x0, y0, x1, y1], fill=INK, width=int(width * (2.4 if major else 1)))


def watch_case(img, cx, cy, r):
    d = ImageDraw.Draw(img)
    for turn in (-0.085, 0.085):
        x0, y0 = watch_point(cx, cy, r * 1.02, turn)
        x1, y1 = watch_point(cx, cy, r * 1.15, turn)
        d.line([x0, y0, x1, y1], fill=GOLD_DARK, width=int(r * 0.13))
        d.line([x0, y0, x1, y1], fill=GOLD, width=int(r * 0.08))
    d.rounded_rectangle([cx - r * 0.12, cy - r * 1.2, cx + r * 0.12, cy - r * 0.95], radius=r * 0.04, fill=GOLD, outline=GOLD_DARK, width=SS * 2)
    d.rounded_rectangle([cx - r * 0.18, cy - r * 1.27, cx + r * 0.18, cy - r * 1.16], radius=r * 0.04, fill=GOLD_LIGHT, outline=GOLD_DARK, width=SS * 2)
    for i in range(36):
        t = i / 35
        c = tuple(int(GOLD_DARK[k] + (GOLD_LIGHT[k] - GOLD_DARK[k]) * max(0.0, 1 - abs(t - 0.3) * 1.3)) for k in range(3))
        rr = r * (1 - t * 0.05)
        d.ellipse([cx - rr, cy - rr - r * 0.03 * t, cx + rr, cy + rr - r * 0.03 * t], fill=c)


def watch_dial(img, cx, cy, r):
    d = ImageDraw.Draw(img)
    d.ellipse([cx - r * 0.88, cy - r * 0.88, cx + r * 0.88, cy + r * 0.88], fill=CREAM, outline=GOLD_DARK, width=SS * 3)
    watch_ticks(d, cx, cy, r * 0.84, r * 0.13, r * 0.07, 60, SS * 1.3)
    numerals = ImageFont.truetype(CINZEL, int(r * 0.15))
    for n in range(1, 13):
        x, y = watch_point(cx, cy, r * 0.58, n / 12)
        d.text((x, y), str(n * 5), font=numerals, fill=INK, anchor="mm")
    sx, sy, sr = cx, cy - r * 0.3, r * 0.17
    d.ellipse([sx - sr, sy - sr, sx + sr, sy + sr], outline=INK, width=SS * 2)
    watch_ticks(d, sx, sy, sr * 0.92, sr * 0.22, sr * 0.12, 30, SS * 0.8)


def watch_hand(length, tail, width, colour, hub, hub_colour):
    S = WATCH_W * SS
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c = S / 2
    d.line([c, c + tail * S, c, c - length * S], fill=colour, width=int(width * SS))
    d.ellipse([c - hub * S, c - hub * S, c + hub * S, c + hub * S], fill=colour)
    d.ellipse([c - hub * S * 0.4, c - hub * S * 0.4, c + hub * S * 0.4, c + hub * S * 0.4], fill=hub_colour)
    return downsample(img, WATCH_W, WATCH_W)


def hall(out):
    """A chapter hall's wall and what hangs on it. Wall tiles that repeat: rough vertical planks with knots for the
    rundown taverns of chapters 1 and 2 (hall_planks.png), dark soot-stained brick for the upscale ones of 3 and 4
    (hall_brick.png). Cloth drawn pale so it can be tinted the chapter's colour: a bunting flag (bunting_flag.png, its
    top edge on the string) and a velvet pennant with a notched tail (pennant.png, hung from its top edge), with the
    pennant's gold edging and tassel apart (pennant_trim.png). A brass knob for the ends of the rail (brass_knob.png),
    and the duel door's crown (duel_crown.png, and dull for a locked door, duel_crown_locked.png), its band at the bottom."""
    rng = np.random.default_rng(83)
    T = 256
    planks = Image.new("RGB", (T, T))
    d = ImageDraw.Draw(planks)
    widths = [46, 38, 52, 42, 36, 42]
    x = 0
    for pw in widths:
        c = rng.uniform(64, 92)
        d.rectangle([x, 0, x + pw, T], fill=(int(c), int(c * 0.66), int(c * 0.4)))
        for _ in range(3):
            gx = x + rng.uniform(4, pw - 4)
            d.line([gx, 0, gx, T], fill=(int(c * 0.88), int(c * 0.58), int(c * 0.35)), width=1)
        ky = rng.uniform(30, T - 30)
        d.ellipse([x + pw / 2 - 4, ky - 6, x + pw / 2 + 4, ky + 6], outline=(44, 28, 16), width=2)
        d.line([x, 0, x, T], fill=(22, 14, 8), width=3)
        x += pw
    palette(planks).save(os.path.join(out, "hall_planks.png"), optimize=True)

    brick = Image.new("RGB", (T, T), (20, 16, 14))
    d = ImageDraw.Draw(brick)
    bw, rows = 64, 10
    bh = T / rows
    for row in range(rows):
        off = (row % 2) * bw / 2
        for col in range(-1, T // bw + 1):
            bx, by = col * bw + off, row * bh
            base = rng.uniform(58, 84)
            d.rectangle([bx + 3, by + 3, bx + bw - 2, by + bh - 2], fill=(int(base), int(base * 0.6), int(base * 0.5)))
    soot = rng.normal(0, 1, (T, T))
    soot = np.real(np.fft.ifft2(np.fft.fft2(soot) * np.exp(-((np.fft.fftfreq(T)[:, None] ** 2 + np.fft.fftfreq(T)[None, :] ** 2) * 4000))))
    soot = np.clip(soot / np.abs(soot).max(), 0, 1)[..., None] * 0.6
    rgb = np.asarray(brick, float) * (1 - soot) + np.array((12, 10, 9)) * soot
    palette(Image.fromarray(np.clip(rgb, 0, 255).astype(np.uint8), "RGB")).save(os.path.join(out, "hall_brick.png"), optimize=True)

    F = 64 * SS
    flag = Image.new("RGBA", (F, F), (0, 0, 0, 0))
    d = ImageDraw.Draw(flag)
    d.polygon([(2 * SS, 2 * SS), (F - 2 * SS, 2 * SS), (F / 2, F - 2 * SS)], fill=(236, 232, 224, 255), outline=(60, 50, 40, 255))
    d.line([(F / 2, 8 * SS), (F / 2, F * 0.7)], fill=(214, 208, 198, 255), width=3 * SS)
    downsample(flag, 64, 64).save(os.path.join(out, "bunting_flag.png"))

    PW, PH = 64 * SS, 240 * SS
    tail = PH * 0.86
    shape = [(0, 0), (PW, 0), (PW, PH), (PW / 2, tail), (0, PH)]
    cloth = Image.new("RGBA", (PW, PH), (0, 0, 0, 0))
    d = ImageDraw.Draw(cloth)
    d.polygon(shape, fill=(220, 216, 210, 255))
    d.line([(PW * 0.34, 4 * SS), (PW * 0.34, tail - 6 * SS)], fill=(250, 248, 244, 255), width=5 * SS)
    d.line([(PW * 0.72, 4 * SS), (PW * 0.72, tail - 6 * SS)], fill=(184, 178, 170, 255), width=6 * SS)
    downsample(cloth, 64, 240).save(os.path.join(out, "pennant.png"))
    trim = Image.new("RGBA", (PW, PH + 30 * SS), (0, 0, 0, 0))
    d = ImageDraw.Draw(trim)
    d.line([(2 * SS, 0), (2 * SS, PH)], fill=GOLD_DARK + (255,), width=4 * SS)
    d.line([(PW - 2 * SS, 0), (PW - 2 * SS, PH)], fill=GOLD_DARK + (255,), width=4 * SS)
    d.line([(0, PH), (PW / 2, tail), (PW, PH)], fill=GOLD + (255,), width=6 * SS)
    d.ellipse([PW / 2 - 6 * SS, tail - 4 * SS, PW / 2 + 6 * SS, tail + 12 * SS], fill=GOLD_LIGHT + (255,), outline=GOLD_DARK + (255,), width=SS)
    d.line([(PW / 2, tail + 12 * SS), (PW / 2, tail + 28 * SS)], fill=GOLD + (255,), width=5 * SS)
    downsample(trim, 64, 270).save(os.path.join(out, "pennant_trim.png"))

    K = 32 * SS
    knob = Image.new("RGBA", (K, K), (0, 0, 0, 0))
    d = ImageDraw.Draw(knob)
    d.ellipse([2 * SS, 2 * SS, K - 2 * SS, K - 2 * SS], fill=GOLD + (255,), outline=GOLD_DARK + (255,), width=2 * SS)
    d.ellipse([K * 0.28, K * 0.22, K * 0.5, K * 0.42], fill=GOLD_LIGHT + (255,))
    downsample(knob, 32, 32).save(os.path.join(out, "brass_knob.png"))

    for name, gold, dark, pearl, ruby, sapphire in (
            ("duel_crown.png", GOLD_LIGHT, GOLD_DARK, (246, 238, 214), (176, 28, 34), (40, 90, 150)),
            ("duel_crown_locked.png", (156, 128, 80), (78, 62, 40), (138, 128, 110), (96, 44, 44), (60, 64, 76))):
        CW, CH = 128 * SS, 88 * SS
        crown = Image.new("RGBA", (CW, CH), (0, 0, 0, 0))
        d = ImageDraw.Draw(crown)
        cx, base, w, h = CW / 2, CH - 8 * SS, 96 * SS, 64 * SS
        tips = [(-0.5, 0.62), (-0.25, 0.86), (0, 1.0), (0.25, 0.86), (0.5, 0.62)]
        dips = [(-0.375, 0.34), (-0.125, 0.44), (0.125, 0.44), (0.375, 0.34)]
        pts = [(cx - w / 2, base - 10 * SS)]
        for i, (tx, ty) in enumerate(tips):
            pts.append((cx + tx * w, base - ty * h))
            if i < len(dips):
                pts.append((cx + dips[i][0] * w, base - dips[i][1] * h))
        pts.append((cx + w / 2, base - 10 * SS))
        d.polygon(pts, fill=gold + (255,), outline=dark + (255,), width=2 * SS)
        d.rounded_rectangle([cx - w / 2 - 4 * SS, base - 16 * SS, cx + w / 2 + 4 * SS, base + 4 * SS], 5 * SS, fill=gold + (255,),
                            outline=dark + (255,), width=3 * SS)
        for tx, ty in tips:
            px, py, r = cx + tx * w, base - ty * h, (8 if ty == 1 else 7) * SS
            d.ellipse([px - r, py - r, px + r, py + r], fill=pearl + (255,), outline=dark + (255,), width=2 * SS)
        for jx, colour in ((cx - 30 * SS, sapphire), (cx, ruby), (cx + 30 * SS, sapphire)):
            d.ellipse([jx - 6 * SS, base - 12 * SS, jx + 6 * SS, base], fill=colour + (255,), outline=dark + (255,), width=SS)
        d.polygon([(cx, base - 44 * SS), (cx + 8 * SS, base - 33 * SS), (cx, base - 22 * SS), (cx - 8 * SS, base - 33 * SS)],
                  fill=ruby + (255,), outline=dark + (255,))
        downsample(crown, 128, 88).save(os.path.join(out, name))


def stopwatch(out):
    """The table's stopwatch, a railway stopwatch in brass: crown on top, a pusher either side, a white dial marked
    5 to 60 with a 30-minute register under the crown (stopwatch.png, the dial centred WATCH_W / 2 up from its
    bottom). Its hands turn over it, each drawn pointing up from the middle of its own square: the red seconds hand
    across the whole dial (stopwatch_seconds.png) and the register's minutes hand (stopwatch_minutes.png, centred on
    the register, 0.3 of the dial's radius above the middle). And the button's icon, the same watch in gold outline
    (stopwatch_icon.png)."""
    S = SS
    W, H = WATCH_W * S, WATCH_H * S
    r = W * 0.46
    cx, cy = W / 2, H - W / 2
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    shadow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).ellipse([cx - r, cy - r + r * 0.06, cx + r, cy + r + r * 0.08], fill=(0, 0, 0, 160))
    img.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(r * 0.07)))
    watch_case(img, cx, cy, r)
    watch_dial(img, cx, cy, r)
    downsample(img, WATCH_W, WATCH_H).save(os.path.join(out, "stopwatch.png"))
    watch_hand(0.37, 0.09, 3.4, WATCH_RED, 0.03, GOLD_LIGHT).save(os.path.join(out, "stopwatch_seconds.png"))
    watch_hand(0.065, 0.0, 2.2, INK, 0.012, INK).save(os.path.join(out, "stopwatch_minutes.png"))
    Z = 64 * S
    icon = Image.new("RGBA", (Z, Z), (0, 0, 0, 0))
    d = ImageDraw.Draw(icon)
    c, ir = Z / 2, Z * 0.34
    cy = c + Z * 0.06
    d.ellipse([c - ir, cy - ir, c + ir, cy + ir], outline=GOLD, width=int(Z * 0.07))
    d.rectangle([c - Z * 0.05, cy - ir - Z * 0.1, c + Z * 0.05, cy - ir], fill=GOLD)
    d.rectangle([c - Z * 0.12, cy - ir - Z * 0.15, c + Z * 0.12, cy - ir - Z * 0.09], fill=GOLD)
    x0, y0 = watch_point(c, cy, ir * 1.1, 0.125)
    x1, y1 = watch_point(c, cy, ir * 1.32, 0.125)
    d.line([x0, y0, x1, y1], fill=GOLD, width=int(Z * 0.07))
    x1, y1 = watch_point(c, cy, ir * 0.66, 0.17)
    d.line([c, cy, x1, y1], fill=GOLD_LIGHT, width=int(Z * 0.06))
    d.ellipse([c - Z * 0.05, cy - Z * 0.05, c + Z * 0.05, cy + Z * 0.05], fill=GOLD_LIGHT)
    downsample(icon, 64, 64).save(os.path.join(out, "stopwatch_icon.png"))


CASE_W, CASE_H, CASE_FRAME = 1100, 600, 30
VELVET = (64, 14, 22)
WALNUT = (84, 50, 28)


def badge_case(out):
    """The case the badges sit in: a walnut frame with a brass lip around crimson velvet, lit from above and shaded
    under the frame (badge_case.jpg), and the glass over it, a few soft streaks of light (badge_glass.png)."""
    W, H, F = CASE_W, CASE_H, CASE_FRAME
    rng = np.random.default_rng(31)
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float64)
    fibre = Image.fromarray((rng.random((H, W)) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(0.8))
    fibre = arr(fibre) - 0.5
    sheen = np.clip(1 - np.hypot((xx - W * 0.5) / (W * 0.62), (yy - H * 0.18) / (H * 0.75)), 0, 1)
    edge = np.minimum.reduce([xx - F, W - F - xx, yy - F, H - F - yy])
    cast = np.clip(np.minimum(xx - F, yy - F) / 26, 0, 1)
    vignette = np.clip(edge / 90, 0, 1) ** 0.6
    shade = (0.45 + 0.75 * sheen) * (0.45 + 0.55 * cast) * (0.55 + 0.45 * vignette) * (1 + 0.5 * fibre)
    rgb = np.array(VELVET, np.float64) * shade[..., None]

    grain_h = arr(Image.fromarray((rng.random((H // 6 + 1, W // 40 + 1)) * 255).astype(np.uint8)).resize((W, H), Image.BICUBIC)) - 0.5
    grain_v = arr(Image.fromarray((rng.random((H // 40 + 1, W // 6 + 1)) * 255).astype(np.uint8)).resize((W, H), Image.BICUBIC)) - 0.5
    sides = (xx < F) | (xx >= W - F)
    grain = np.where(sides & (yy > xx) & (yy < H - (W - xx)) | sides & (yy > W - xx) & (yy < H - xx) & (xx >= W - F), grain_v, grain_h)
    out_edge = np.minimum.reduce([xx, W - 1 - xx, yy, H - 1 - yy])
    top_left = (np.minimum(xx, yy) == np.minimum.reduce([xx, yy, W - 1 - xx, H - 1 - yy]))
    bevel = np.where(top_left, 1.18, 0.78) * (0.75 + 0.25 * np.clip(out_edge / 6, 0, 1))
    wood = np.array(WALNUT, np.float64) * (1 + 0.55 * grain)[..., None] * bevel[..., None]
    frame = edge < 0
    rgb = np.where(frame[..., None], wood, rgb)
    lip = (edge >= 0) & (edge < 4)
    brass = np.where(top_left, 1.0, 0.6)[..., None] * np.array((212, 168, 84), np.float64)
    rgb = np.where(lip[..., None], brass, rgb)
    Image.fromarray(np.clip(rgb, 0, 255).astype(np.uint8), "RGB").save(os.path.join(out, "badge_case.jpg"), quality=60, optimize=True)

    gw, gh = W // 2, H // 2
    gy, gx = np.mgrid[0:gh, 0:gw].astype(np.float64)
    u = (gx / gw) * 1.0 + (gy / gh) * 0.55
    glare = 0.07 * np.exp(-((u - 0.42) / 0.05) ** 2) + 0.045 * np.exp(-((u - 0.55) / 0.12) ** 2) + 0.05 * np.exp(-((u - 1.18) / 0.03) ** 2)
    glare += 0.06 * np.clip(1 - np.hypot(gx / (gw * 0.35), gy / (gh * 0.5)), 0, 1) ** 2
    glass = np.zeros((gh, gw, 4), np.uint8)
    glass[..., :3] = 255
    glass[..., 3] = np.clip(glare * 255, 0, 255).astype(np.uint8)
    Image.fromarray(glass, "RGBA").save(os.path.join(out, "badge_glass.png"))


def padlock(out):
    """A small gold padlock, shown on a bid button the dealer may not choose when it is tapped."""
    S = 108 * SS
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c = S / 2
    d.arc([c - 26 * SS, 12 * SS, c + 26 * SS, 64 * SS], 180, 360, fill=GOLD_LIGHT + (255,), width=10 * SS)
    d.line([c - 26 * SS + 5 * SS, 38 * SS, c - 26 * SS + 5 * SS, 52 * SS], fill=GOLD_LIGHT + (255,), width=10 * SS)
    d.line([c + 26 * SS - 5 * SS, 38 * SS, c + 26 * SS - 5 * SS, 52 * SS], fill=GOLD_LIGHT + (255,), width=10 * SS)
    d.rounded_rectangle([c - 36 * SS, 48 * SS, c + 36 * SS, 100 * SS], 10 * SS, fill=GOLD + (255,), outline=GOLD_DARK + (255,), width=3 * SS)
    d.ellipse([c - 7 * SS, 64 * SS, c + 7 * SS, 78 * SS], fill=GOLD_DARK + (255,))
    d.rectangle([c - 3 * SS, 72 * SS, c + 3 * SS, 88 * SS], fill=GOLD_DARK + (255,))
    downsample(img, 108, 108).save(os.path.join(out, "padlock.png"))


def locked_card(out):
    """A card not yet won, shown in its place in the collection: plain grey, a few soft swooshes across it, so
    nothing of the look shows before it is won."""
    W, H = CARD_W * SS, CARD_H * SS
    y = np.linspace(0, 1, H)[:, None, None]
    x = np.linspace(0, 1, W)[None, :, None]
    shade = 1.0 - 0.45 * np.sqrt((x - 0.4) ** 2 + (y - 0.35) ** 2)
    base = np.array((92, 90, 88), float) * shade
    img = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), "RGB").convert("RGBA")
    swoosh = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(swoosh)
    for i, (cy, r, a) in enumerate(((0.2, 1.1, 120), (0.45, 0.9, 96), (0.7, 1.3, 80), (0.95, 1.0, 64))):
        rr = r * W
        d.arc([W * 0.5 - rr, cy * H - rr * 0.5, W * 0.5 + rr, cy * H + rr * 0.5], 200, 340,
              fill=(220, 218, 214, a), width=int((12 - 2 * i) * SS))
    img.alpha_composite(swoosh.filter(ImageFilter.GaussianBlur(2 * SS)))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([SS, SS, W - 1 - SS, H - 1 - SS], 15 * SS, outline=(150, 146, 140), width=3 * SS)
    img.putalpha(rounded_mask(W, H, 16 * SS))
    downsample(img, CARD_W, CARD_H).save(os.path.join(out, "locked_card.png"), optimize=True)


def stone(out):
    """The campaign corridor's stone, as tiles that repeat seamlessly: a wall of rough blocks in staggered courses
    (stone_wall.png) and a floor of large worn flagstones (stone_floor.png). Grey-brown, with dark mortar and a
    little grain, so torchlight can warm them."""
    rng = np.random.default_rng(31)
    S = 256

    def tile(name, rows, cols, base, spread, mortar, stagger):
        grain = rng.normal(0, 1, (S, S))
        grain = np.real(np.fft.ifft2(np.fft.fft2(grain) * np.exp(-((np.fft.fftfreq(S)[:, None] ** 2 + np.fft.fftfreq(S)[None, :] ** 2) * 900))))
        grain = grain / np.abs(grain).max()
        rgb = np.zeros((S, S, 3))
        rgb[:] = mortar
        bh = S / rows
        for r in range(rows):
            bw = S / cols
            shift = (bw / 2 if stagger and r % 2 else 0) + rng.uniform(-6, 6) * (not stagger)
            for c in range(cols + 1):
                tint = np.array(base) + rng.uniform(-spread, spread) + np.array((rng.uniform(-4, 4), 0, rng.uniform(-6, 2)))
                x0, y0 = c * bw + shift + 3, r * bh + 3
                x1, y1 = x0 + bw - 6, y0 + bh - 6
                yy, xx = np.mgrid[0:S, 0:S]
                for off in (-S, 0, S):
                    inside = (xx >= x0 + off) & (xx < x1 + off) & (yy >= y0) & (yy < y1)
                    edge = np.minimum(np.minimum(xx - (x0 + off), (x1 + off) - xx), np.minimum(yy - y0, y1 - yy))
                    bevel = np.clip(edge / 5, 0, 1)
                    lit = 0.75 + 0.25 * bevel + 0.18 * (yy < y0 + 4)
                    rgb[inside] = (tint[None, :] * lit[inside][:, None])
        rgb = rgb * (1 + 0.22 * grain[..., None])
        palette(Image.fromarray(np.clip(rgb, 0, 255).astype(np.uint8), "RGB")).save(os.path.join(out, name), optimize=True)

    tile("stone_wall.png", 6, 3, (88, 78, 68), 12, (26, 21, 18), True)
    tile("stone_floor.png", 3, 2, (70, 62, 54), 10, (20, 16, 13), False)


def tavern(out):
    """The tavern corridor of chapters 1 and 2. Tiles that repeat along its length: a wall (tavern_wall.png) of warm
    plaster over dark panelled wainscot under a dado rail, one tile the wall's full height; floorboards
    (tavern_floor.png) and darker ceiling boards (tavern_ceiling.png) running down the corridor; a red runner rug
    (tavern_rug.png, its width top to bottom). Things on the walls and floor, drawn flat: two paintings in gilt frames,
    a side door and a shelf of bottles and tankards."""
    rng = np.random.default_rng(57)
    S = 256

    def smooth_noise(h, w, blur):
        n = rng.normal(0, 1, (h, w))
        n = np.real(np.fft.ifft2(np.fft.fft2(n) * np.exp(-((np.fft.fftfreq(h)[:, None] ** 2 + np.fft.fftfreq(w)[None, :] ** 2) * blur))))
        return n / np.abs(n).max()

    def boards(name, base, rows, seams):
        yy, xx = np.mgrid[0:S, 0:S]
        streak = smooth_noise(S, S, 60)[:, :]
        streak = np.real(np.fft.ifft2(np.fft.fft2(rng.normal(0, 1, (S, S))) * np.exp(-(np.fft.fftfreq(S)[:, None] ** 2 * 40 + np.fft.fftfreq(S)[None, :] ** 2 * 4000))))
        streak = streak / np.abs(streak).max()
        rgb = np.zeros((S, S, 3))
        bh = S / rows
        for r in range(rows):
            tint = np.array(base) * rng.uniform(0.82, 1.12)
            band = (yy >= r * bh) & (yy < (r + 1) * bh)
            rgb[band] = tint
            rgb[band & (yy < r * bh + 2)] *= 0.45
            joint = rng.uniform(0, S)
            for off in (0, S / 2):
                jx = (joint + off) % S
                rgb[band & (np.abs(xx - jx) < 1.2)] *= 0.5
            for _ in range(seams):
                nx, ny = rng.uniform(0, S), rng.uniform(r * bh + 4, (r + 1) * bh - 4)
                rgb[(xx - nx) ** 2 + (yy - ny) ** 2 < 5] *= 0.6
        rgb = rgb * (1 + 0.25 * streak[..., None])
        palette(Image.fromarray(np.clip(rgb, 0, 255).astype(np.uint8), "RGB")).save(os.path.join(out, name), optimize=True)

    boards("tavern_floor.png", (104, 68, 40), 5, 2)
    boards("tavern_ceiling.png", (64, 42, 26), 4, 0)

    yy, xx = np.mgrid[0:S, 0:S]
    wall = np.zeros((S, S, 3))
    plaster = np.array((150, 118, 80)) * (1 + 0.10 * smooth_noise(S, S, 300)[..., None])
    rail, wains = int(S * 0.56), int(S * 0.6)
    wall[:] = plaster
    wall[:10] = (52, 34, 20)
    wall[10:13] = (90, 60, 36)
    wall[rail:wains] = (72, 46, 26)
    wall[rail:rail + 2] = (110, 74, 44)
    wood = np.array((70, 44, 26)) * (1 + 0.2 * smooth_noise(S, S, 2000)[..., None])
    wall[wains:] = wood[wains:]
    for px in (0, S // 2):
        x0, x1, y0, y1 = px + 14, px + S // 2 - 14, wains + 14, S - 16
        inside = (xx >= x0) & (xx < x1) & (yy >= y0) & (yy < y1)
        wall[inside] *= 1.18
        wall[(xx >= x0) & (xx < x1) & (np.abs(yy - y0) < 2)] *= 0.5
        wall[(np.abs(xx - x0) < 2) & (yy >= y0) & (yy < y1)] *= 0.55
        wall[(xx >= x0) & (xx < x1) & (np.abs(yy - y1) < 2)] *= 1.5
        wall[(np.abs(xx - x1) < 2) & (yy >= y0) & (yy < y1)] *= 1.4
    wall[S - 8:] *= 0.55
    palette(Image.fromarray(np.clip(wall, 0, 255).astype(np.uint8), "RGB")).save(os.path.join(out, "tavern_wall.png"), optimize=True)

    W, H = 128, 128
    rug = np.zeros((H, W, 3))
    rug[:] = (116, 24, 30)
    ry, rx = np.mgrid[0:H, 0:W]
    for edge in (0, H - 1):
        d = np.abs(ry - edge)
        rug[d < 14] = (70, 14, 18)
        rug[(d >= 5) & (d < 9)] = (196, 150, 70)
    diamond = (np.abs((rx % 64) - 32) + np.abs(ry - H / 2)) < 26
    rug[diamond] = (150, 44, 40)
    rug[(np.abs((rx % 64) - 32) + np.abs(ry - H / 2)) < 12] = (196, 150, 70)
    rug *= (1 + 0.12 * smooth_noise(H, W, 600)[..., None])
    palette(Image.fromarray(np.clip(rug, 0, 255).astype(np.uint8), "RGB")).save(os.path.join(out, "tavern_rug.png"), optimize=True)

    def prop(name, w, h, draw_it):
        im = Image.new("RGBA", (w * SS, h * SS), (0, 0, 0, 0))
        draw_it(ImageDraw.Draw(im), w * SS, h * SS, SS)
        downsample(im, w, h).save(os.path.join(out, name), optimize=True)

    def frame(d, W, H, k):
        d.rectangle([0, 0, W, H], fill=(150, 112, 44))
        d.rectangle([5 * k, 5 * k, W - 5 * k, H - 5 * k], fill=(212, 170, 84))
        d.rectangle([10 * k, 10 * k, W - 10 * k, H - 10 * k], fill=(120, 86, 34))

    def landscape(d, W, H, k):
        frame(d, W, H, k)
        x0, y0, x1, y1 = 14 * k, 14 * k, W - 14 * k, H - 14 * k
        for i in range(20):
            t = i / 19
            c = tuple(int(a + (b - a) * t) for a, b in zip((60, 70, 100), (214, 150, 90)))
            d.rectangle([x0, y0 + (y1 - y0) * 0.6 * t, x1, y0 + (y1 - y0) * 0.6 * (t + 0.06)], fill=c)
        d.ellipse([x0 + (x1 - x0) * 0.6, y0 + (y1 - y0) * 0.36, x0 + (x1 - x0) * 0.78, y0 + (y1 - y0) * 0.54], fill=(240, 200, 120))
        d.polygon([(x0, y1), (x0, y0 + (y1 - y0) * 0.55), (x0 + (x1 - x0) * 0.4, y0 + (y1 - y0) * 0.42), (x1, y0 + (y1 - y0) * 0.6),
                   (x1, y1)], fill=(52, 70, 44))
        d.polygon([(x0, y1), (x0, y0 + (y1 - y0) * 0.75), (x1 * 0.8, y0 + (y1 - y0) * 0.7), (x1, y1)], fill=(36, 50, 32))

    def portrait(d, W, H, k):
        frame(d, W, H, k)
        x0, y0, x1, y1 = 14 * k, 14 * k, W - 14 * k, H - 14 * k
        d.rectangle([x0, y0, x1, y1], fill=(40, 30, 26))
        cx = (x0 + x1) / 2
        d.ellipse([cx - 26 * k, y0 + 30 * k, cx + 26 * k, y0 + 96 * k], fill=(196, 160, 126))
        d.chord([cx - 70 * k, y1 - 70 * k, cx + 70 * k, y1 + 70 * k], 180, 360, fill=(80, 22, 26))
        d.polygon([(cx - 14 * k, y1 - 66 * k), (cx + 14 * k, y1 - 66 * k), (cx, y1 - 40 * k)], fill=(230, 220, 200))
        d.pieslice([cx - 32 * k, y0 + 18 * k, cx + 32 * k, y0 + 76 * k], 180, 360, fill=(60, 40, 26))

    def door(d, W, H, k):
        d.rectangle([0, 0, W, H], fill=(60, 38, 22))
        d.rectangle([10 * k, 10 * k, W - 10 * k, H], fill=(92, 60, 34))
        for i in range(1, 5):
            x = 10 * k + (W - 20 * k) * i / 5
            d.line([(x, 10 * k), (x, H)], fill=(58, 36, 20), width=2 * k)
        for y in (0.22, 0.78):
            d.rectangle([10 * k, H * y - 6 * k, W - 10 * k, H * y + 6 * k], fill=(40, 36, 34))
            for x in (24, W // k - 24):
                d.ellipse([x * k - 3 * k, H * y - 3 * k, x * k + 3 * k, H * y + 3 * k], fill=(90, 84, 76))
        d.ellipse([W - 46 * k, H * 0.5 - 12 * k, W - 22 * k, H * 0.5 + 12 * k], outline=(150, 140, 120), width=3 * k)

    def shelf(d, W, H, k):
        for y in (0.45, 0.95):
            d.rectangle([0, H * y - 8 * k, W, H * y], fill=(84, 54, 30))
            for x in (0.1, 0.9):
                d.polygon([(W * x - 4 * k, H * y), (W * x + 4 * k, H * y), (W * x, H * y + 16 * k)], fill=(70, 44, 24))
        colours = [(40, 90, 50), (110, 40, 30), (60, 50, 90), (150, 120, 60), (40, 70, 80)]
        for row, y in enumerate((0.45, 0.95)):
            x = 14 * k
            while x < W - 30 * k:
                c = colours[int(rng.integers(len(colours)))]
                if rng.random() < 0.35:
                    tw, th = 26 * k, 34 * k
                    d.rectangle([x, H * y - 8 * k - th, x + tw, H * y - 8 * k], fill=(150, 150, 150))
                    d.arc([x + tw - 8 * k, H * y - 8 * k - th + 6 * k, x + tw + 10 * k, H * y - 8 * k - 8 * k], 270, 90,
                          fill=(150, 150, 150), width=3 * k)
                    x += tw + 18 * k
                else:
                    bw, bh = 18 * k, int(rng.uniform(52, 74)) * k
                    top = H * y - 8 * k - bh
                    d.rounded_rectangle([x, top + bh * 0.35, x + bw, H * y - 8 * k], 5 * k, fill=c)
                    d.rectangle([x + bw * 0.3, top, x + bw * 0.7, top + bh * 0.4], fill=c)
                    d.rectangle([x + bw * 0.3, top, x + bw * 0.7, top + 6 * k], fill=(200, 180, 150))
                    x += bw + 10 * k

    prop("tavern_painting_a.png", 160, 200, landscape)
    prop("tavern_painting_b.png", 160, 200, portrait)
    prop("tavern_door.png", 200, 360, door)
    prop("tavern_shelf.png", 220, 190, shelf)


def notice_board(out):
    """The notice boards, chapter by chapter. Each board's surface, stretched across it
    (board_ch1..4.jpg): cork, rough planks, plum velvet in gilt, walnut round a herringbone tweed memo board under a
    gold lattice. Each chapter's paper, a nine-patch with a 32-pixel border drawn at half size (note_ch1..4.png):
    cream, aged and torn, ivory card ruled in gold, letterhead. What tacks it up: a nail (nail.png), a brass pin
    (pin.png), a brass clip (clip.png); the letterhead needs none. A brass plate for headings and the seal tally in the
    upscale taverns (plate.png), and a silver tray for chapter 3's envelope (tray.png)."""
    W, H = 1400, 660
    boards = (board_cork(W, H), board_planks(out, W, H), board_velvet(W, H), board_walnut(W, H))
    for k, img in enumerate(boards, start=1):
        img.convert("RGB").save(os.path.join(out, "board_ch%d.jpg" % k), quality=60, optimize=True)
    for k, kind in ((1, "cream"), (2, "aged"), (3, "ivory"), (4, "letter")):
        downsample(note_paper(128 * SS, kind), 128, 128).save(os.path.join(out, "note_ch%d.png" % k))
    pin(out)
    nail(out)
    clip(out)
    plate(out)
    tray(out)


def grain(w, h, seed, base, spread, blur):
    rng = np.random.default_rng(seed)
    n = Image.fromarray(np.uint8(np.clip(128 + 40 * rng.normal(0, 1, (h, w)), 0, 255))).filter(ImageFilter.GaussianBlur(blur))
    a = np.asarray(n).astype(float) / 255 - 0.5
    out = np.array(base, float)[None, None, :] + spread * a[..., None] * 255
    return Image.fromarray(np.uint8(np.clip(out, 0, 255))).convert("RGBA")


def gilt_frame(img, inset, dark, light):
    d = ImageDraw.Draw(img)
    w, h = img.size
    d.rectangle([inset, inset, w - 1 - inset, h - 1 - inset], outline=dark + (255,), width=10)
    d.rectangle([inset + 3, inset + 3, w - 4 - inset, h - 4 - inset], outline=light + (255,), width=4)


def board_planks(out, w, h):
    tile = Image.open(os.path.join(out, "hall_planks.png")).convert("RGBA")
    img = Image.new("RGBA", (w, h))
    for x in range(0, w, tile.width):
        for y in range(0, h, tile.height):
            img.paste(tile, (x, y))
    return Image.eval(img, lambda v: int(v * 0.85))


def board_cork(w, h):
    rng = np.random.default_rng(57)
    base = np.zeros((h, w, 3))
    base[:] = (122, 84, 50)
    for scale, amount in ((4, 0.10), (16, 0.08)):
        n = rng.normal(0, 1, (h // scale + 1, w // scale + 1))
        n = np.array(Image.fromarray(n.astype(np.float32), mode="F").resize((w, h), Image.BICUBIC))
        base *= (1 + amount * n[..., None])
    specks = rng.random((h, w))
    base[specks > 0.992] *= 0.7
    base[specks < 0.006] *= 1.15
    return Image.fromarray(np.clip(base * 0.85, 0, 255).astype(np.uint8), "RGB").convert("RGBA")


def board_velvet(w, h):
    img = grain(w, h, 3, (100, 60, 108), 0.08, 0.6)
    lit = Image.new("L", (w, h), 0)
    ImageDraw.Draw(lit).ellipse((-w * 0.2, -h * 0.3, w * 1.2, h * 1.3), fill=255)
    dark = Image.eval(img, lambda v: int(v * 0.72))
    img = Image.composite(img, dark, lit.filter(ImageFilter.GaussianBlur(120)))
    gilt_frame(img, 0, (96, 70, 24), (206, 164, 72))
    return img


def board_walnut(w, h):
    rng = np.random.default_rng(9)
    xs = np.arange(w)
    wood = np.zeros((h, w))
    for k in range(14):
        f = rng.uniform(0.01, 0.05)
        wood += np.sin(xs[None, :] * f + rng.uniform(0, 6) + np.arange(h)[:, None] * rng.uniform(0.0005, 0.003)) * rng.uniform(0.3, 1)
    wood = (wood - wood.min()) / (wood.max() - wood.min())
    img = Image.fromarray(np.uint8(np.clip(np.array([96, 60, 32])[None, None, :] * (0.75 + 0.45 * wood[..., None]), 0, 255))).convert("RGBA")
    m = 20
    img.paste(tweed(w - 2 * m, h - 2 * m), (m, m))
    lattice(img, (m, m, w - m, h - m))
    gilt_frame(img, 0, (50, 22, 12), (206, 164, 72))
    return img


def tweed(w, h):
    rng = np.random.default_rng(5)
    y, x = np.mgrid[0:h, 0:w]
    diag = np.where((x // 16) % 2 == 0, x + y, x - y)
    weave = ((diag // 3) % 2).astype(float)
    base, light = np.array([128, 108, 82], float), np.array([156, 136, 104], float)
    img = base + (light - base) * weave[..., None] * 0.8 + rng.normal(0, 4, (h, w, 1))
    fleck = rng.random((h, w)) < 0.008
    colours = np.array([[150, 70, 50], [70, 90, 70], [190, 170, 120], [60, 48, 36]], float)
    img[fleck] = colours[rng.integers(0, len(colours), (h, w))[fleck]]
    return Image.fromarray(np.uint8(np.clip(img, 0, 255))).convert("RGBA").filter(ImageFilter.GaussianBlur(0.8))


def lattice(img, box):
    x0, y0, x1, y1 = box
    w, h = x1 - x0, y1 - y0
    layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    rows = 4
    cols = max(1, round(w / (h / rows)))
    step_x, step_y = w / cols, h / rows
    for k in range(-rows, cols + rows + 1):
        for a, b in (((k * step_x, 0), (k * step_x + rows * step_x, h)), ((k * step_x, h), (k * step_x + rows * step_x, 0))):
            d.line((a, b), fill=(120, 88, 32), width=11)
            d.line((a, b), fill=(214, 172, 82), width=7)
    for i in range(cols + 1):
        for j in range(rows + 1):
            cx, cy = i * step_x, j * step_y
            if (i + j) % 2 == 0 and 0 < cx < w and 0 < cy < h:
                d.ellipse((cx - 7, cy - 7, cx + 7, cy + 7), fill=(176, 132, 58), outline=(100, 70, 25), width=2)
                d.ellipse((cx - 3, cy - 4, cx + 1, cy), fill=(240, 210, 140))
    img.alpha_composite(layer, (x0, y0))
    d = ImageDraw.Draw(img)
    d.rectangle((x0, y0, x1 - 1, y1 - 1), outline=(196, 150, 70), width=3)
    d.rectangle((x0 + 6, y0 + 6, x1 - 7, y1 - 7), outline=(150, 110, 50), width=1)


def note_paper(S, kind):
    colours = {"aged": (222, 204, 162), "cream": CREAM, "ivory": (246, 240, 224), "letter": (236, 229, 212)}
    sheet = paper(S, S, 58, colours[kind])
    d = ImageDraw.Draw(sheet)
    if kind == "aged":
        edge = Image.new("L", (S, S), 0)
        ImageDraw.Draw(edge).rectangle([10 * SS, 10 * SS, S - 10 * SS, S - 10 * SS], fill=255)
        sheet = Image.composite(sheet, Image.eval(sheet, lambda v: int(v * 0.8)), edge.filter(ImageFilter.GaussianBlur(9 * SS)))
        rng = np.random.default_rng(61)
        tops = [(x, rng.integers(0, 5 * SS)) for x in range(0, S + 8 * SS, 6 * SS)]
        bottoms = [(x, S - 1 - rng.integers(0, 4 * SS)) for x in range(S + 8 * SS, -8 * SS, -6 * SS)]
        mask = Image.new("L", (S, S), 0)
        ImageDraw.Draw(mask).polygon(tops + [(S, S)] + bottoms + [(0, S)], fill=255)
        sheet.putalpha(mask)
        return sheet
    if kind == "ivory":
        d.rectangle([7 * SS, 7 * SS, S - 1 - 7 * SS, S - 1 - 7 * SS], outline=(190, 150, 70, 255), width=2 * SS)
    elif kind == "letter":
        d.line([(10 * SS, 9 * SS), (S - 10 * SS, 9 * SS)], fill=(176, 136, 56, 255), width=2 * SS)
        d.line([(10 * SS, 14 * SS), (S - 10 * SS, 14 * SS)], fill=(176, 136, 56, 255), width=SS)
    else:
        edge = Image.new("L", (S, S), 0)
        ImageDraw.Draw(edge).rectangle([0, 0, S - 1, S - 1], outline=255, width=3 * SS)
        shade = Image.new("RGBA", (S, S), PAPER_LINE + (0,))
        shade.putalpha(Image.fromarray((np.asarray(edge.filter(ImageFilter.GaussianBlur(4 * SS)), np.float32) * 0.8).astype(np.uint8)))
        sheet.alpha_composite(shade)
    sheet.putalpha(rounded_mask(S, S, 3 * SS))
    return sheet


def pin(out):
    S = 48 * SS
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    c = S / 2
    shadow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).ellipse([c - 14 * SS, c - 10 * SS, c + 20 * SS, c + 22 * SS], fill=(0, 0, 0, 120))
    img.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(3 * SS)))
    d = ImageDraw.Draw(img)
    d.ellipse([c - 15 * SS, c - 15 * SS, c + 15 * SS, c + 15 * SS], fill=GOLD_DARK + (255,))
    d.ellipse([c - 13 * SS, c - 14 * SS, c + 12 * SS, c + 11 * SS], fill=GOLD + (255,))
    d.ellipse([c - 8 * SS, c - 10 * SS, c + 1 * SS, c - 1 * SS], fill=GOLD_LIGHT + (255,))
    downsample(img, 48, 48).save(os.path.join(out, "pin.png"))


def nail(out):
    S = 48 * SS
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    c = S / 2
    shadow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).ellipse([c - 12 * SS, c - 8 * SS, c + 18 * SS, c + 20 * SS], fill=(0, 0, 0, 120))
    img.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(3 * SS)))
    d = ImageDraw.Draw(img)
    d.ellipse([c - 13 * SS, c - 13 * SS, c + 13 * SS, c + 13 * SS], fill=(52, 50, 47, 255))
    d.ellipse([c - 11 * SS, c - 12 * SS, c + 10 * SS, c + 9 * SS], fill=(92, 88, 82, 255))
    d.ellipse([c - 7 * SS, c - 9 * SS, c + 2 * SS, c], fill=(160, 156, 148, 255))
    downsample(img, 48, 48).save(os.path.join(out, "nail.png"))


def clip(out):
    W, H = 64, 36
    S = SS
    img = Image.new("RGBA", (W * S, H * S), (0, 0, 0, 0))
    shadow = Image.new("RGBA", img.size, (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle([6 * S, 8 * S, 62 * S, 34 * S], 4 * S, fill=(0, 0, 0, 110))
    img.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(2 * S)))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([2 * S, 3 * S, 58 * S, 29 * S], 5 * S, fill=(176, 132, 58, 255), outline=(110, 78, 30, 255), width=2 * S)
    d.line([(9 * S, 11 * S), (51 * S, 11 * S)], fill=(232, 200, 120, 255), width=2 * S)
    d.line([(9 * S, 22 * S), (51 * S, 22 * S)], fill=(128, 92, 38, 255), width=S)
    downsample(img, W, H).save(os.path.join(out, "clip.png"))


def plate(out):
    S = 128 * SS
    img = Image.new("RGBA", (S, S // 2), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    w, h = img.size
    d.rounded_rectangle([0, 0, w - 1, h - 1], 10 * SS, fill=(178, 140, 66, 255), outline=(110, 80, 30, 255), width=3 * SS)
    d.rounded_rectangle([8 * SS, 8 * SS, w - 1 - 8 * SS, h - 1 - 8 * SS], 6 * SS, outline=(236, 206, 134, 255), width=SS)
    for sx, sy in ((16, 16), (w // SS - 16, 16), (16, h // SS - 16), (w // SS - 16, h // SS - 16)):
        d.ellipse([(sx - 4) * SS, (sy - 4) * SS, (sx + 4) * SS, (sy + 4) * SS], fill=(110, 80, 30, 255))
    downsample(img, 128, 64).save(os.path.join(out, "plate.png"))


def tray(out):
    W, H = 280, 150
    S = SS
    img = Image.new("RGBA", (W * S, H * S), (0, 0, 0, 0))
    shadow = Image.new("RGBA", img.size, (0, 0, 0, 0))
    ImageDraw.Draw(shadow).ellipse([10 * S, 14 * S, (W - 2) * S, (H - 2) * S], fill=(0, 0, 0, 130))
    img.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(4 * S)))
    d = ImageDraw.Draw(img)
    d.ellipse([2 * S, 2 * S, (W - 8) * S, (H - 10) * S], fill=(170, 172, 178, 255), outline=(110, 112, 118, 255), width=3 * S)
    d.ellipse([16 * S, 12 * S, (W - 22) * S, (H - 22) * S], outline=(222, 224, 230, 255), width=2 * S)
    d.ellipse([26 * S, 20 * S, (W - 32) * S, (H - 30) * S], fill=(150, 152, 158, 255))
    downsample(img, W, H).save(os.path.join(out, "tray.png"))


def envelope(out):
    """The champion's rule, sealed in an envelope on a chapter's notice board, drawn in parts so it can open: the back
    (envelope_back.png), the front pocket, its top a V that runs along the closed flap's edges, so closed it shows only the
    flap and the folds from the bottom corners, all meeting under the seal, and open a letter rises out of the V
    (envelope_pocket.png),
    the flap, pointing down when closed and drawn flipped when open (envelope_flap.png), and a blob of wax, its
    emblem stamped on in the game: red (wax_seal.png), black (wax_seal_black.png) or gold (wax_seal_gold.png)."""
    W, H, F = 400, 220, 132
    S = SS
    back = paper(W * S, H * S, 71, CREAM_EDGE)
    ImageDraw.Draw(back).rectangle([0, 0, W * S - 1, H * S - 1], outline=PAPER_LINE + (255,), width=2 * S)
    downsample(back, W, H).save(os.path.join(out, "envelope_back.png"))

    pocket = paper(W * S, H * S, 72, CREAM)
    meet = F * S - 1
    edge = [(0, 0), (W * S / 2, meet), (W * S - 1, 0), (W * S - 1, H * S - 1), (0, H * S - 1)]
    cut = Image.new("L", (W * S, H * S), 0)
    ImageDraw.Draw(cut).polygon(edge, fill=255)
    pocket.putalpha(cut)
    d = ImageDraw.Draw(pocket)
    d.line([(0, H * S), (W * S / 2, meet), (W * S, H * S)], fill=PAPER_LINE + (255,), width=2 * S)
    d.line(edge + [edge[0]], fill=PAPER_LINE + (255,), width=2 * S)
    downsample(pocket, W, H).save(os.path.join(out, "envelope_pocket.png"))

    flap = paper(W * S, F * S, 73, CREAM_EDGE)
    tri = Image.new("L", (W * S, F * S), 0)
    ImageDraw.Draw(tri).polygon([(0, 0), (W * S, 0), (W * S / 2, F * S - 1)], fill=255)
    flap.putalpha(tri)
    d = ImageDraw.Draw(flap)
    d.line([(0, 0), (W * S / 2, F * S - 1), (W * S, 0)], fill=PAPER_LINE + (255,), width=2 * S)
    downsample(flap, W, F).save(os.path.join(out, "envelope_flap.png"))

    for name, colours in (("wax_seal.png", WAX_RED), ("wax_seal_black.png", WAX_BLACK), ("wax_seal_gold.png", WAX_GOLD)):
        wax_seal(out, name, colours)


def wax_seal(out, name, colours):
    blob_colour, inner, rim, shine = colours
    S = SS
    rng = np.random.default_rng(74)
    Z = 96 * S
    c = Z / 2
    wax = Image.new("RGBA", (Z, Z), (0, 0, 0, 0))
    shadow = Image.new("RGBA", (Z, Z), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).ellipse([c - 38 * S, c - 34 * S, c + 42 * S, c + 44 * S], fill=(0, 0, 0, 110))
    wax.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(3 * S)))
    d = ImageDraw.Draw(wax)
    blob = []
    for k in range(36):
        a = k / 36 * 2 * math.pi
        r = 40 * S * (1 + 0.06 * math.sin(k * 2.3) + 0.03 * rng.normal())
        blob.append((c + r * math.cos(a), c + r * math.sin(a)))
    d.polygon(blob, fill=blob_colour + (255,))
    d.ellipse([c - 29 * S, c - 29 * S, c + 29 * S, c + 29 * S], fill=inner + (255,))
    d.ellipse([c - 29 * S, c - 29 * S, c + 29 * S, c + 29 * S], outline=rim + (255,), width=3 * S)
    d.arc([c - 34 * S, c - 34 * S, c + 34 * S, c + 34 * S], 200, 290, fill=shine + (255,), width=3 * S)
    downsample(wax, 96, 96).save(os.path.join(out, name))


def halfway(out):
    """The Marathon's halfway bell: a brass bell (bell.png) and the innkeeper's chalk slate in a wooden frame
    (slate.png, chalk dust smudged on it), with a chalk crown and a chalk tankard to mark the leader and the last."""
    rng = np.random.default_rng(91)
    S = 4
    W, H = 160, 170
    im = Image.new("RGBA", (W * S, H * S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    cx = W * S / 2
    d.rectangle([cx - 4 * S, 0, cx + 4 * S, 18 * S], fill=GOLD_DARK)
    d.ellipse([cx - 12 * S, 8 * S, cx + 12 * S, 26 * S], outline=GOLD_DARK, width=4 * S)
    body = [(cx - 26 * S, 30 * S), (cx + 26 * S, 30 * S), (cx + 34 * S, 70 * S), (cx + 44 * S, 120 * S), (cx + 64 * S, 140 * S),
            (cx - 64 * S, 140 * S), (cx - 44 * S, 120 * S), (cx - 34 * S, 70 * S)]
    d.polygon(body, fill=GOLD)
    d.ellipse([cx - 30 * S, 18 * S, cx + 30 * S, 46 * S], fill=GOLD)
    d.polygon([(cx - 8 * S, 34 * S), (cx + 2 * S, 34 * S), (cx - 18 * S, 134 * S), (cx - 34 * S, 134 * S)], fill=GOLD_LIGHT)
    d.polygon([(cx + 22 * S, 40 * S), (cx + 30 * S, 40 * S), (cx + 52 * S, 134 * S), (cx + 40 * S, 134 * S)], fill=GOLD_DARK)
    d.rounded_rectangle([cx - 68 * S, 134 * S, cx + 68 * S, 148 * S], 7 * S, fill=GOLD_DARK)
    d.rounded_rectangle([cx - 66 * S, 135 * S, cx + 66 * S, 141 * S], 3 * S, fill=GOLD_LIGHT)
    d.ellipse([cx - 11 * S, 146 * S, cx + 11 * S, 168 * S], fill=GOLD_DARK)
    downsample(im, W, H).save(os.path.join(out, "bell.png"), optimize=True)

    W, H = 440, 300
    frame = 16
    base = np.zeros((H, W, 3))
    base[:] = (38, 42, 40)
    n = rng.normal(0, 1, (H // 4 + 1, W // 4 + 1))
    n = np.array(Image.fromarray(n.astype(np.float32), mode="F").resize((W, H), Image.BICUBIC))
    base *= (1 + 0.08 * n[..., None])
    for _ in range(14):
        x0, y0 = rng.uniform(frame, W - frame), rng.uniform(frame, H - frame)
        r = rng.uniform(20, 60)
        yy, xx = np.mgrid[0:H, 0:W]
        smudge = np.exp(-(((xx - x0) / (r * 1.6)) ** 2 + ((yy - y0) / r) ** 2))
        base += smudge[..., None] * 22
    wood = np.array((92, 60, 34))
    grain = rng.normal(0, 1, (H, W))
    grain = np.array(Image.fromarray(grain.astype(np.float32), mode="F").resize((W, H), Image.BILINEAR))
    yy, xx = np.mgrid[0:H, 0:W]
    edge = (xx < frame) | (xx >= W - frame) | (yy < frame) | (yy >= H - frame)
    base[edge] = wood * (1 + 0.12 * grain[edge][..., None])
    inner = (xx == frame) | (xx == W - frame - 1) | (yy == frame) | (yy == H - frame - 1)
    base[inner] = (30, 18, 10)
    slate = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), "RGB").convert("RGBA")
    slate.putalpha(rounded_mask(W, H, 8))
    slate.save(os.path.join(out, "slate.png"), optimize=True)

    def chalk(name, w, h, draw_it):
        img = Image.new("RGBA", (w * S, h * S), (0, 0, 0, 0))
        draw_it(ImageDraw.Draw(img), S)
        a = np.array(img).astype(np.float32)
        speckle = rng.uniform(0.55, 1.0, a.shape[:2])
        a[..., 3] *= speckle
        downsample(Image.fromarray(a.astype(np.uint8), "RGBA"), w, h).save(os.path.join(out, name), optimize=True)

    chalk_white = (236, 236, 228, 255)

    def crown(d, k):
        pts = [(4, 26), (4, 8), (12, 16), (20, 4), (28, 16), (36, 8), (36, 26)]
        d.line([(x * k, y * k) for x, y in pts + [pts[0]]], fill=chalk_white, width=3 * k, joint="curve")

    def tankard(d, k):
        d.rectangle([6 * k, 6 * k, 26 * k, 34 * k], outline=chalk_white, width=3 * k)
        d.arc([20 * k, 12 * k, 36 * k, 28 * k], 270, 90, fill=chalk_white, width=3 * k)
        for y in (14, 24):
            d.line([(8 * k, y * k), (24 * k, y * k)], fill=chalk_white, width=2 * k)

    chalk("chalk_crown.png", 40, 30, crown)
    chalk("chalk_tankard.png", 40, 40, tankard)


MAP_W, MAP_H, MAP_SS = 2048, 848, 2
MAP_BRASS, MAP_BRASS_DIM, MAP_GROOVE = (196, 152, 70, 255), (138, 104, 48, 255), (16, 9, 5, 210)
MAP_EBONY, MAP_SILVER = (22, 15, 11, 255), (176, 184, 192, 190)


def walnut_table(rng):
    """A dark walnut tabletop of planks, the shape of the screen, shaded towards its edges."""
    W, H = MAP_W, MAP_H
    yy, xx = np.mgrid[0:H, 0:W].astype(float)
    PLANK = 212
    plank = yy // PLANK
    wobble = np.zeros((H, W))
    for f, a in ((0.003, 22), (0.009, 9), (0.024, 3)):
        wobble += a * np.sin((xx + plank * 1300) * f * 0.35 + np.sin(yy * f * 2.1 + plank) * 2.4)
    grain = (np.sin((yy + wobble + plank * 97) * 0.17) * 0.5 + 0.5) ** 3
    fine = np.array(Image.fromarray(np.clip(rng.normal(128, 26, (H, W)), 0, 255).astype(np.uint8)).filter(
        ImageFilter.GaussianBlur(0.9)), float) / 255 - 0.5
    walnut, dark = np.array((74, 46, 28), float), np.array((36, 22, 13), float)
    rgb = walnut[None, None, :] * (1 - grain[..., None] * 0.5) + dark * grain[..., None] * 0.5
    rgb *= (1 + fine[..., None] * 0.3) * (0.93 + 0.07 * np.sin(plank * 1.7))[..., None]
    rgb[(yy % PLANK) < 2] *= 0.45
    edge = np.minimum(np.minimum(xx, W - 1 - xx) / W, np.minimum(yy, H - 1 - yy) / H * (H / W))
    rgb *= (0.7 + 0.3 * np.clip(edge / 0.06, 0, 1))[..., None]
    img = Image.fromarray(np.clip(rgb, 0, 255).astype(np.uint8), "RGB").convert("RGBA")
    return img


def map_line(d, points, colour, width):
    """A brass line set into the wood, its groove's shadow just below and right of it."""
    S = MAP_SS
    d.line([(x + 2 * S, y + 2 * S) for x, y in points], fill=MAP_GROOVE, width=(width + 2) * S, joint="curve")
    d.line(points, fill=colour, width=width * S, joint="curve")


def map_border(d):
    S = MAP_SS
    for inset, width, colour in ((22, 4, MAP_BRASS), (34, 2, MAP_BRASS_DIM)):
        x0, y0, x1, y1 = inset * S, inset * S, (MAP_W - inset) * S, (MAP_H - inset) * S
        map_line(d, [(x0, y0), (x1, y0), (x1, y1), (x0, y1), (x0, y0)], colour, width)


def map_mountain(d, fx, fy, size):
    S = MAP_SS
    x, y = fx * MAP_W * S, fy * MAP_H * S
    h, half = size * S, size * 0.75 * S
    map_line(d, [(x - half, y), (x, y - h), (x + half, y)], MAP_BRASS, 3)
    for k in range(1, 4):
        t = k / 4
        d.line([(x + half * t * 0.9, y - h * (1 - t) * 0.95), (x + half * t * 0.9 - 6 * S, y)], fill=MAP_BRASS_DIM, width=2 * S)


def map_tree(d, fx, fy, size):
    S = MAP_SS
    x, y = fx * MAP_W * S, fy * MAP_H * S
    r = size * S
    map_line(d, [(x, y + r * 0.4), (x, y + r * 1.3)], MAP_BRASS_DIM, 2)
    d.ellipse([x - r + 2 * S, y - r * 1.4 + 2 * S, x + r + 2 * S, y + r * 0.4 + 2 * S], outline=MAP_GROOVE, width=3 * S)
    d.ellipse([x - r, y - r * 1.4, x + r, y + r * 0.4], outline=MAP_BRASS, width=2 * S)


def burnish(im, c, r):
    """Shades a gold disc of radius r about (c, c), bright at the top left and deep at the bottom right."""
    y, x = np.mgrid[0:im.height, 0:im.width]
    pixels = np.array(im)
    light = np.clip(1.24 - (y + x * 0.5) / im.height * 0.42, 0, 1.25)[..., None]
    gold = np.clip(np.array((240, 188, 88)) * light, 0, 255).astype(np.uint8)
    inside = np.hypot(x + 0.5 - c, y + 0.5 - c) < r
    pixels[inside, :3] = gold[inside]
    im.paste(Image.fromarray(pixels, "RGBA"))


def campaign_map(out):
    """The campaign's map, inlaid in a dark walnut tavern table: brass mountains, forests and a compass rose, and a
    river and a lake of ebony rippled with silver, inside a brass-ruled border (map.jpg, the screen's shape; the
    road, the taverns and the lamplight are drawn by the game over it). And the brass medallion each tavern is marked
    with: open, with an oxblood enamel middle (medallion.png), struck in gold once the chapter is complete
    (medallion_gold.png), and locked, dark bronze (medallion_locked.png). The
    lamp's shade (lamp_shade.png): clear where the lamp held over the current chapter shines, falling to a warm dark
    over the rest of the table; the game draws it 2.6 map-widths across, so the light reaches 0.4 of a width. Also
    the grey wax seal the duel's VS sits in (seal_locked.png)."""
    rng = np.random.default_rng(41)
    W, H = MAP_W, MAP_H
    img = walnut_table(rng)
    S = MAP_SS
    inlay = Image.new("RGBA", (W * S, H * S), (0, 0, 0, 0))
    d = ImageDraw.Draw(inlay)
    BRASS, BRASS_DIM, GROOVE = MAP_BRASS, MAP_BRASS_DIM, MAP_GROOVE
    EBONY, SILVER = MAP_EBONY, MAP_SILVER

    def at(fx, fy):
        return fx * W * S, fy * H * S

    map_border(d)

    river = [at(0.555 - 0.07 * t + 0.025 * math.sin(t * 9), 0.05 + t * 0.9) for t in np.linspace(0, 1, 61)]
    d.line([(x + 3 * S, y + 3 * S) for x, y in river], fill=GROOVE, width=30 * S, joint="curve")
    d.line(river, fill=BRASS_DIM, width=30 * S, joint="curve")
    d.line(river, fill=EBONY, width=25 * S, joint="curve")
    for k in range(2, len(river) - 2, 3):
        (x0, y0), (x1, y1) = river[k], river[k + 1]
        side = (-1) ** k * 5 * S
        d.arc([x0 - 9 * S + side, y0 - 4 * S, x0 + 9 * S + side, y0 + 6 * S], 200, 340, fill=SILVER, width=2 * S)

    lx, ly = at(0.27, 0.66)
    d.ellipse([lx - 72 * S + 3 * S, ly - 32 * S + 3 * S, lx + 72 * S + 3 * S, ly + 32 * S + 3 * S], fill=GROOVE)
    d.ellipse([lx - 72 * S, ly - 32 * S, lx + 72 * S, ly + 32 * S], fill=EBONY, outline=BRASS_DIM, width=3 * S)
    for k in range(3):
        d.arc([lx - 40 * S + k * 25 * S, ly - 6 * S, lx - 22 * S + k * 25 * S, ly + 6 * S], 200, 340, fill=SILVER, width=2 * S)

    for fx, fy, size in ((0.24, 0.24, 46), (0.28, 0.21, 62), (0.33, 0.25, 40), (0.43, 0.2, 52), (0.48, 0.24, 38),
                         (0.68, 0.88, 44), (0.73, 0.85, 58), (0.78, 0.9, 40), (0.97, 0.88, 36)):
        map_mountain(d, fx, fy, size)

    for cx, cy, n in ((0.06, 0.5, 7), (0.5, 0.86, 8), (0.74, 0.14, 7), (0.95, 0.4, 6), (0.06, 0.9, 5)):
        for k in range(n):
            map_tree(d, cx + rng.uniform(-0.035, 0.035), cy + rng.uniform(-0.05, 0.05), rng.uniform(9, 14))

    cx, cy = at(0.3, 0.84)
    R = 56 * S
    d.ellipse([cx - R + 3 * S, cy - R + 3 * S, cx + R + 3 * S, cy + R + 3 * S], outline=GROOVE, width=4 * S)
    d.ellipse([cx - R, cy - R, cx + R, cy + R], outline=BRASS, width=3 * S)
    d.ellipse([cx - R * 0.72, cy - R * 0.72, cx + R * 0.72, cy + R * 0.72], outline=BRASS_DIM, width=2 * S)
    for k in range(8):
        a = math.pi / 4 * k
        long = R * (1.15 if k % 2 == 0 else 0.7)
        tip = (cx + math.sin(a) * long, cy - math.cos(a) * long)
        side = 9 * S
        left = (cx + math.sin(a - math.pi / 2) * side, cy - math.cos(a - math.pi / 2) * side)
        right = (cx + math.sin(a + math.pi / 2) * side, cy - math.cos(a + math.pi / 2) * side)
        d.polygon([tip, left, (cx, cy)], fill=BRASS)
        d.polygon([tip, right, (cx, cy)], fill=BRASS_DIM)
    d.ellipse([cx - 8 * S, cy - 8 * S, cx + 8 * S, cy + 8 * S], fill=EBONY, outline=GOLD_LIGHT + (255,), width=2 * S)
    font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf", 26 * S)
    d.text((cx, cy - R * 1.15 - 6 * S), "N", fill=BRASS, font=font, anchor="md")

    inlay = inlay.resize((W, H), Image.LANCZOS)
    img.alpha_composite(inlay)
    img.convert("RGB").save(os.path.join(out, "map.jpg"), quality=60, optimize=True)

    Z = 128 * SS
    for name, ring, beads, middle, rim in (("medallion.png", (204, 160, 74), (250, 220, 150), (116, 24, 22), GOLD_LIGHT),
                                           ("medallion_gold.png", (204, 160, 74), (250, 220, 150), (240, 188, 88), GOLD_LIGHT),
                                           ("medallion_locked.png", (96, 80, 58), (120, 104, 82), (44, 36, 30), (70, 60, 48))):
        im = Image.new("RGBA", (Z, Z), (0, 0, 0, 0))
        md = ImageDraw.Draw(im)
        c, R = Z / 2, Z * 0.46
        md.ellipse([c - R, c - R, c + R, c + R], fill=ring + (255,), outline=(70, 50, 24, 255), width=3 * SS)
        r = R * 0.84
        md.ellipse([c - r, c - r, c + r, c + r], fill=middle + (255,), outline=rim + (255,), width=3 * SS)
        if name == "medallion_gold.png":
            burnish(im, c, r - 3 * SS)
        for k in range(24):
            a = k * math.pi / 12
            bx, by = c + (R * 0.92) * math.cos(a), c + (R * 0.92) * math.sin(a)
            md.ellipse([bx - 2.2 * SS, by - 2.2 * SS, bx + 2.2 * SS, by + 2.2 * SS], fill=beads + (255,))
        shine = Image.new("RGBA", (Z, Z), (0, 0, 0, 0))
        ImageDraw.Draw(shine).ellipse([c - Z * 0.3, c - Z * 0.36, c - Z * 0.05, c - Z * 0.22], fill=(255, 255, 255, 30))
        im.alpha_composite(shine)
        downsample(im, 128, 128).save(os.path.join(out, name))

    L = 512
    ly, lx = np.mgrid[0:L, 0:L].astype(float)
    r = np.hypot(lx - L / 2 + 0.5, ly - L / 2 + 0.5) / (L / 2)
    light = np.clip(1 - r / 0.31, 0, 1) ** 1.5
    alpha = 0.74 * (1 - np.minimum(1, light * 1.25))
    shade = np.zeros((L, L, 4), np.uint8)
    shade[..., 0], shade[..., 1], shade[..., 2] = 24, 12, 6
    shade[..., 3] = np.clip(alpha * 255, 0, 255).astype(np.uint8)
    Image.fromarray(shade, "RGBA").save(os.path.join(out, "lamp_shade.png"))

    im = Image.new("RGBA", (Z, Z), (0, 0, 0, 0))
    sd = ImageDraw.Draw(im)
    c = Z / 2
    pts = []
    for k in range(48):
        a = math.pi * 2 * k / 48
        r = Z * 0.46 * (1 + 0.035 * math.sin(k * 2.7) + 0.02 * math.sin(k * 5.3))
        pts.append((c + math.cos(a) * r, c + math.sin(a) * r))
    sd.polygon(pts, fill=(52, 46, 42, 255))
    sd.ellipse([c - Z * 0.4, c - Z * 0.4, c + Z * 0.4, c + Z * 0.4], fill=(92, 84, 76, 255))
    sd.ellipse([c - Z * 0.4, c - Z * 0.4, c + Z * 0.4, c + Z * 0.4], outline=(130, 116, 96, 255), width=3 * SS)
    sd.ellipse([c - Z * 0.33, c - Z * 0.33, c + Z * 0.33, c + Z * 0.33], outline=(130, 116, 96, 160), width=1 * SS)
    shine = Image.new("RGBA", (Z, Z), (0, 0, 0, 0))
    ImageDraw.Draw(shine).ellipse([c - Z * 0.3, c - Z * 0.36, c - Z * 0.05, c - Z * 0.22], fill=(255, 255, 255, 38))
    im.alpha_composite(shine)
    downsample(im, 128, 128).save(os.path.join(out, "seal_locked.png"))



GAUNTLET_NAME_CLEARING = (2, 3)


def gauntlet_map(out):
    """The map's second part, past the fourth tavern, inlaid in the same table (map_gauntlet.jpg): a ring of mountains (open above, where the Gauntlet's name is written)
    around an arena of two brass circles and their pillars, where the Gauntlet stands, a forest to its west and an
    ebony river to its east. The road in from the fourth tavern, and the Gauntlet's medallion, are drawn by the game."""
    rng = np.random.default_rng(43)
    W, H, S = MAP_W, MAP_H, MAP_SS
    img = walnut_table(rng)
    inlay = Image.new("RGBA", (W * S, H * S), (0, 0, 0, 0))
    d = ImageDraw.Draw(inlay)
    map_border(d)
    cx, cy = W * S / 2, H * S / 2
    for r, colour, width in ((150, MAP_BRASS, 4), (122, MAP_BRASS_DIM, 2)):
        R = r * S
        d.ellipse([cx - R + 3 * S, cy - R + 3 * S, cx + R + 3 * S, cy + R + 3 * S], outline=MAP_GROOVE, width=(width + 2) * S)
        d.ellipse([cx - R, cy - R, cx + R, cy + R], outline=colour, width=width * S)
    for k in range(16):
        a = k * math.pi / 8
        inner, outer = 126 * S, 146 * S
        map_line(d, [(cx + inner * math.cos(a), cy + inner * math.sin(a)), (cx + outer * math.cos(a), cy + outer * math.sin(a))],
                 MAP_BRASS, 3)
    for k in range(14):
        if k in GAUNTLET_NAME_CLEARING:
            continue
        a = math.pi * (-0.8 + 1.6 * k / 13)
        fx, fy = 0.5 + 0.21 * math.cos(a), 0.5 + 0.3 * math.sin(a) + 0.08
        map_mountain(d, fx, fy, 40 + 18 * abs(math.sin(k * 1.9)))
    for fx, fy, size in ((0.08, 0.22, 44), (0.12, 0.18, 58), (0.9, 0.82, 50), (0.94, 0.86, 38)):
        map_mountain(d, fx, fy, size)
    for k in range(9):
        map_tree(d, 0.17 + rng.uniform(-0.05, 0.05), 0.45 + rng.uniform(-0.12, 0.12), rng.uniform(9, 14))
    river = [(W * S * (0.86 + 0.04 * math.sin(t * 7)), H * S * (0.04 + t * 0.6)) for t in np.linspace(0, 1, 41)]
    d.line([(x + 3 * S, y + 3 * S) for x, y in river], fill=MAP_GROOVE, width=26 * S, joint="curve")
    d.line(river, fill=MAP_BRASS_DIM, width=26 * S, joint="curve")
    d.line(river, fill=MAP_EBONY, width=21 * S, joint="curve")
    for k in range(2, len(river) - 2, 3):
        x0, y0 = river[k]
        side = (-1) ** k * 4 * S
        d.arc([x0 - 8 * S + side, y0 - 4 * S, x0 + 8 * S + side, y0 + 5 * S], 200, 340, fill=MAP_SILVER, width=2 * S)
    img.alpha_composite(inlay.resize((W, H), Image.LANCZOS))
    img.convert("RGB").save(os.path.join(out, "map_gauntlet.jpg"), quality=70, optimize=True)

def momentum_coins(out):
    """The momentum stack beside a placard is built from two images: a gold coin seen from a little above, its top
    face lit and its rim in shadow (momentum_coin.png), and the dashed outline of a coin still to come
    (momentum_slot.png). Both are 64 by 32, the face filling the top 26 pixels."""
    W, H, FACE = 64, 32, 26
    S = SS * 2
    w, h, face, rim = W * S, H * S, FACE * S, (H - FACE) * S
    coin = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(coin)
    d.ellipse([S, rim, w - 1 - S, h - 1 - S], fill=(120, 84, 28, 255))
    d.rectangle([S, face // 2, w - 1 - S, face // 2 + rim], fill=(150, 106, 36, 255))
    yy, xx = np.mgrid[0:face, 0:w]
    dist = np.sqrt(((xx - w * 0.4) / (w * 0.6)) ** 2 + ((yy - face * 0.35) / (face * 0.65)) ** 2)
    shade = np.clip(dist, 0, 1)[..., None]
    light, mid, dark = np.array((251, 231, 168), float), np.array((226, 182, 90), float), np.array((168, 122, 42), float)
    colour = np.where(shade < 0.6, light + (mid - light) * (shade / 0.6), mid + (dark - mid) * ((shade - 0.6) / 0.4))
    top = Image.fromarray(colour.astype(np.uint8), "RGB").convert("RGBA")
    mask = Image.new("L", (w, face), 0)
    ImageDraw.Draw(mask).ellipse([S, S, w - 1 - S, face - 1 - S], fill=255)
    top.putalpha(mask)
    coin.alpha_composite(top, (0, 0))
    d.ellipse([S, S, w - 1 - S, face - 1 - S], outline=(138, 100, 32, 255), width=S)
    d.ellipse([w * 0.16, face * 0.17, w * 0.84, face * 0.83], outline=(160, 116, 40, 200), width=S)
    downsample(coin, W, H).save(os.path.join(out, "momentum_coin.png"))
    slot = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    ds = ImageDraw.Draw(slot)
    steps = 28
    for k in range(steps):
        if k % 2:
            continue
        a0, a1 = k * 360 / steps, (k + 1) * 360 / steps
        ds.arc([S, S, w - 1 - S, face - 1 - S], a0, a1, fill=(201, 169, 106, 170), width=int(1.5 * S))
    downsample(slot, W, H).save(os.path.join(out, "momentum_slot.png"))


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "..", "assets", "images")
    os.makedirs(out, exist_ok=True)
    card_back(out)
    card_slot(out)
    chapter_cosmetics(out)
    open_hand_board(out)
    campaign_art(out)
    chapter_plaques(out)
    stone(out)
    tavern(out)
    halfway(out)
    envelope(out)
    campaign_map(out)
    gauntlet_map(out)
    play_menu_icons(out)
    badge(out)
    badges(out)
    badge_case(out)
    stopwatch(out)
    hall(out)
    hall_art.hall_doors(out)
    notice_board(out)
    padlock(out)
    locked_card(out)
    momentum_coins(out)
    card_deck(out, CLASSIC_DECK, "spades")
    for deck, suit in deck_art.CHAMPIONS:
        card_deck(out, deck, suit)
    table(out)
    icons(out)
    level_badges(out)
    gilt_ring(out)
    bid_icons(out)
    bid_digits(out)
    sprites(out)
    nine_patch("panel", out, fill=(18, 12, 8, 222), border=(176, 136, 66, 255))
    nine_patch("panel_turn", out, fill=(52, 36, 14, 236), border=GOLD_LIGHT + (255,), width=3, glow=GOLD_LIGHT + (200,))
    highlight_ring(out)
    pencil_circle(out)
    sunken_panel("panel_wait", out, fill=(10, 7, 5, 214), border=(98, 76, 46, 255))
    nine_patch("button", out, fill=(116, 22, 24, 245), border=GOLD + (255,))
    nine_patch("button_alt", out, fill=(30, 20, 14, 232), border=(150, 116, 60, 255))
    nine_patch("button_off", out, fill=(52, 46, 42, 220), border=(96, 88, 78, 255))
    print("done")
