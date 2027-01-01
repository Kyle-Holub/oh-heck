"""
The halls of chapters 2 to 4, each finer than the last: walnut, brass and wallpaper, then dressed stone and iron, then a
castle. Each has the wall behind its doors, four doors with their frames and hanging signs, a lantern, the bar that shuts a
door, and its champion's doorway with the room round it; hall_art.py draws the first, rough one. Measured as hall_art is,
and every picture of a kind is the same size in every chapter, so the game lays them all out alike. The castle's doorway
is castle_art.py's, and what the corridors are made of is passages_art.py's.
"""
import math

import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageFilter

import hall_art as rough
from tavern_kit import (BRASS, GOLD, IRON, Canvas, S, ellipse, emblem, marble, noise, placed, pointed_arch, rect, rgb, round_arch, sheet,
                        stone, timber)

WALL_W, WALL_H, FLOOR_H = rough.WALL_W, rough.WALL_H, rough.FLOOR_H
BASE, MIDDLE = WALL_H - FLOOR_H, WALL_W / 2
LEAF_W, LEAF_H, SIDE, TOP = rough.LEAF_W, rough.LEAF_H, rough.FRAME_SIDE, rough.FRAME_TOP
FRAME_W, FRAME_H = LEAF_W + 2 * SIDE, LEAF_H + TOP
SIGN_W, SIGN_H = rough.SIGN_W, rough.SIGN_H
BIG_W, BIG_H, BIG_SIDE, BIG_TOP = rough.CHAMPION_W, rough.CHAMPION_H, rough.CHAMPION_SIDE, rough.CHAMPION_TOP
GAPS = (-500, -250, 0, 250, 500)
WALNUT, MAHOGANY, EBONY = ("2a140a", "7c4a26"), ("2b0d08", "8a3a20"), ("120906", "4a2c1a")


def px(v):
    return round(v * S)


# ---- what hangs on or is set into every chapter's doors ----

def picture(kind, out, size):
    """What a door is for, as a mask size units across: hall_art's painted pictures, and a few of these taverns' own."""
    if kind in rough.PAINTED:
        p = rough.Paint(4)
        rough.PAINTED[kind](p, out)
        mask = p.img.getchannel("A")
    else:
        mask = Image.new("L", (960, 960), 0)
        OWN[kind](mask, out)
    return mask.resize((px(size), px(size)), Image.Resampling.LANCZOS)


def suit_on(mask, out, suit, x, y, size, fill=255):
    shape = Image.open("%s/emblem_%s.png" % (out, suit)).convert("RGBA").getchannel("A").resize((size, size), Image.Resampling.LANCZOS)
    mask.paste(fill, (x, y), shape)


def four_suits(mask, out):
    """The dealer picks trump: all four suits to choose from."""
    for suit, x, y in (("spades", 140, 120), ("hearts", 500, 120), ("clubs", 140, 500), ("diamonds", 500, 500)):
        suit_on(mask, out, suit, x, y, 320)


def one_more(mask, out):
    """Bid plus one: a tally of three and one more."""
    d = ImageDraw.Draw(mask)
    for x in (170, 290, 410):
        d.rounded_rectangle([x, 230, x + 54, 730], 27, fill=255)
    d.rounded_rectangle([540, 455, 820, 509], 20, fill=255)
    d.rounded_rectangle([653, 342, 707, 622], 20, fill=255)


def two_aside(mask, out):
    """The widow: two cards set aside, face down and up."""
    d = ImageDraw.Draw(mask)
    d.rounded_rectangle([150, 170, 520, 690], 44, fill=255)
    lattice = Image.new("L", mask.size, 0)
    lines = ImageDraw.Draw(lattice)
    for k in range(-12, 12):
        lines.line([(184 + k * 60, 656), (184 + k * 60 + 452, 204)], fill=255, width=14)
    mask.paste(lattice.crop((184, 204, 486, 656)), (184, 204))
    d.rounded_rectangle([404, 264, 830, 844], 56, fill=0)
    d.rounded_rectangle([434, 294, 800, 814], 44, fill=255)
    suit_on(mask, out, "clubs", 512, 450, 210, 0)


OWN = dict(suits=four_suits, one_more=one_more, widow=two_aside)


def inlaid(c, mask, x, y, stops=BRASS, proud=1.2):
    """A picture let into a door in metal."""
    whole = placed(c, mask, x, y)
    c.shadow(whole, proud, proud, 0.75)
    c.lay(whole, ("v", stops))
    c.carve(whole, 1.3, 0.55)


def ring_pull(c, x, y, r, stops=BRASS):
    ring = c.mask(ellipse(x, y, r, r), cut=(ellipse(x, y, r * 0.66, r * 0.66),))
    c.metal(ring, stops, down=2)
    c.stud(x, y - r, r * 0.42, stops)


def perspective_floor(draw_tile, seed_shade=0.5, far=1.0, near=1.9, deep=520):
    """The strip of floor at the foot of the wall, a pattern seen running towards you."""
    h, w = px(FLOOR_H), px(WALL_W)
    tile = draw_tile()
    th, tw = tile.shape[:2]
    scale = np.linspace(far, near, h)[:, None]
    xs = ((np.arange(w)[None, :] - w / 2) / scale + tw / 2).astype(int) % tw
    ys = np.broadcast_to(((1 - 1 / scale) * deep * S).astype(int) % th, xs.shape)
    lit = np.interp(np.linspace(0, 1, h), (0, 0.06, 0.35, 1), (0.16, 0.4, 0.85, 1))[:, None, None]
    return tile[ys, xs] * lit


def soft_light(c, x, y, rx, ry, colour, alpha):
    """Light lying on a surface."""
    h, w = c.img.height, c.img.width
    ys, xs = np.ogrid[0:h, 0:w]
    far = np.sqrt(((xs / S - x) / rx) ** 2 + ((ys / S - y) / ry) ** 2)
    c.shade(np.clip(1 - far, 0, 1) ** 1.6 * alpha, colour)


# ---- chapter 2: still wood, but polished, panelled and trimmed with brass ----

def raised_panel(c, x, y, w, h, wood, seed, moulding=5, upright=True, trim=True):
    """A panel let into its surround: a hollow, a bead of moulding, and a field standing up in the middle."""
    hole = c.mask(rect(x, y, w, h))
    c.lay(hole, "0d0603", 0.85)
    c.carve(hole, 3, 0.5, sunk=True)
    bead = c.mask(rect(x + 1.5, y + 1.5, w - 3, h - 3), cut=(rect(x + 1.5 + moulding, y + 1.5 + moulding, w - 3 - 2 * moulding, h - 3 - 2 * moulding),))
    c.lay(bead, timber(*c.size_of(bead), *wood, seed + 1, upright))
    c.carve(bead, moulding * 0.9, 0.6)
    if trim:
        c.lay(c.mask(rect(x + moulding + 2.5, y + moulding + 2.5, w - 2 * moulding - 5, h - 2 * moulding - 5), line=0.9), ("v", BRASS), 0.9)
    gap = moulding + 5
    if w > 2 * gap + 6 and h > 2 * gap + 6:
        field = c.mask(rect(x + gap, y + gap, w - 2 * gap, h - 2 * gap))
        c.shadow(field, 1, 1.5, 0.6)
        c.lay(field, timber(*c.size_of(field), *wood, seed + 2, upright, 1.6))
        c.carve(field, 4, 0.45)


def column(c, x, top, foot, w, wood, seed, metal=BRASS):
    """A fluted half-column with its base and a metal capital."""
    shaft = c.mask(rect(x - w / 2, top, w, foot - top))
    c.shadow(shaft, 0, 6, 0.6)
    c.lay(shaft, timber(*c.size_of(shaft), *wood, seed))
    for k in range(1, 5):
        groove = c.mask(rect(x - w / 2 + k * w / 5 - 1.4, top + 34, 2.8, foot - top - 72))
        c.lay(groove, "000000", 0.35)
        c.carve(groove, 2.4, 0.7, sunk=True)
    c.carve(shaft, 4, 0.5)
    for y, high, out_by in ((top, 10, 7), (top + 10, 8, 4), (foot - 24, 8, 4), (foot - 16, 16, 7)):
        block = c.mask(rect(x - w / 2 - out_by, y, w + 2 * out_by, high))
        c.shadow(block, 1.5, 2, 0.5)
        c.lay(block, timber(*c.size_of(block), *wood, seed + 3, False))
        c.carve(block, 3, 0.6)
    for y in (top + 20, foot - 28):
        c.metal(c.mask(rect(x - w / 2 - 2, y, w + 4, 3.5)), metal)


def damask(w, h, seed, out):
    """Deep blue wallpaper with a pattern of diamonds in a lighter silk."""
    base = rgb("182b57") * (1 + 0.10 * noise(w, h, 80 * S, 80 * S, seed, 2) + 0.05 * noise(w, h, 1.2 * S, 1.2 * S, seed + 1, 1))[..., None]
    pattern = Image.new("L", (w, h), 0)
    d = ImageDraw.Draw(pattern)
    across, down = 46 * S, 62 * S
    for row in range(-1, h // (down // 2) + 2):
        for col in range(-1, w // across + 2):
            cx, cy = col * across + (row % 2) * across // 2, row * down // 2
            for rx, ry, fill in ((20, 29, 90), (17.5, 26, 0), (9, 14, 150), (4, 7, 0)):
                d.polygon([(cx, cy - ry * S), (cx + rx * S, cy), (cx, cy + ry * S), (cx - rx * S, cy)], fill=fill)
            for dx, dy in ((0, -21), (0, 21)):
                d.ellipse([cx + (dx - 1.8) * S, cy + (dy - 1.8) * S, cx + (dx + 1.8) * S, cy + (dy + 1.8) * S], fill=140)
    t = np.asarray(pattern.filter(ImageFilter.GaussianBlur(0.7)), float)[..., None] / 255
    return base * (1 - t) + rgb("4a6db4") * t * 0.9 + base * t * 0.1


def parquet():
    """Oak and walnut laid in a herringbone, 120 units to a repeat."""
    n = 120 * S
    out = np.zeros((n, n, 3))
    oak, nut = timber(n, n, "5a3216", "a8703c", 5), timber(n, n, "3a1c0c", "7d4c28", 9)
    ys, xs = np.mgrid[0:n, 0:n] / S
    for way, source in ((0, oak), (1, nut)):
        lean = (xs + ys if way == 0 else xs - ys) % 30
        half = (xs % 60 < 30) == (way == 0)
        out[half] = source[half]
        out[half & (lean < 1.1)] *= 0.25
    out[np.abs(xs % 30) < 0.6] *= 0.3
    return out


def cornice(c, wood, seed, metal):
    for y, high in ((0, 18), (18, 7), (25, 4)):
        run = c.mask(rect(0, y, c.w, high))
        c.shadow(run, 3, 4, 0.6)
        c.lay(run, timber(*c.size_of(run), *wood, seed + y, False))
        c.carve(run, 4, 0.55)
    c.metal(c.mask(rect(0, 15.5, c.w, 2.5)), metal)


def panelled_wall(out, gaps=GAPS):
    c = Canvas(WALL_W, WALL_H, "0c0603")
    paper = c.mask(rect(0, 0, WALL_W, BASE - 118))
    c.lay(paper, damask(*c.size_of(paper), 3, out))
    low = c.mask(rect(0, BASE - 118, WALL_W, 118))
    c.lay(low, timber(*c.size_of(low), *WALNUT, 21, False))
    for k in range(-9, 9):
        raised_panel(c, MIDDLE + k * 76 + 6, BASE - 102, 64, 84, WALNUT, k * 7 + 90)
    rail = c.mask(rect(0, BASE - 124, WALL_W, 12))
    c.shadow(rail, 3, 3, 0.6)
    c.lay(rail, timber(*c.size_of(rail), *MAHOGANY, 31, False))
    c.carve(rail, 4, 0.6)
    c.metal(c.mask(rect(0, BASE - 127, WALL_W, 2.6)), BRASS)
    skirt = c.mask(rect(0, BASE - 14, WALL_W, 14))
    c.lay(skirt, timber(*c.size_of(skirt), *MAHOGANY, 33, False))
    c.carve(skirt, 4, 0.5)
    for x in gaps:
        column(c, MIDDLE + x, 28, BASE, 30, MAHOGANY, x + 700)
    cornice(c, MAHOGANY, 41, BRASS)
    c.lay(c.mask(rect(0, BASE, WALL_W, FLOOR_H)), perspective_floor(parquet))
    return c


def two_leaf(out, wood, kind, seed, metal=BRASS, field=None):
    """A six-panelled door, a picture inlaid in its big one."""
    c = Canvas(LEAF_W, LEAF_H)
    slab = c.mask(rect(0, 0, LEAF_W, LEAF_H))
    c.lay(slab, timber(*c.size_of(slab), *wood, seed))
    raised_panel(c, 11, 10, 53, 24, wood, seed + 3, 3.5, False)
    raised_panel(c, LEAF_W - 64, 10, 53, 24, wood, seed + 6, 3.5, False)
    raised_panel(c, 11, 40, LEAF_W - 22, 100, wood, seed + 9, 5)
    if field:
        c.lay(c.mask(rect(21, 50, LEAF_W - 42, 80)), field, 0.8)
    raised_panel(c, 11, 148, 53, 72, wood, seed + 12, 4)
    raised_panel(c, LEAF_W - 64, 148, 53, 72, wood, seed + 15, 4)
    inlaid(c, picture(kind, out, 76), LEAF_W / 2 - 38, 52, metal)
    for y in (18, 110, 205):
        c.metal(c.mask(rect(0, y, 5, 18)), metal)
    c.metal(c.mask(rect(LEAF_W - 12, 112, 9, 30)), metal)
    c.stud(LEAF_W - 7.5, 122, 5.2, metal)
    c.carve(slab, 2, 0.5)
    return c


def two_frame(wood, seed, metal=BRASS, grand=False):
    """Fluted posts under a carved lintel with a lip over it. The seals are set along the lintel in the game."""
    c = Canvas(FRAME_W, FRAME_H)
    hole = rect(SIDE, TOP, LEAF_W, LEAF_H)
    c.lay(c.mask(rect(6, 2, FRAME_W - 12, FRAME_H - 2), cut=(hole,)), "000000", 0.55)
    for x in (SIDE - 27, SIDE + LEAF_W):
        post = c.mask(rect(x, TOP - 4, 27, FRAME_H - TOP + 4))
        c.lay(post, timber(*c.size_of(post), *wood, seed + round(x)))
        for k in (7, 13.5, 20):
            groove = c.mask(rect(x + k - 1.3, TOP + 12, 2.6, LEAF_H - 48))
            c.lay(groove, "000000", 0.35)
            c.carve(groove, 2.2, 0.7, sunk=True)
        c.carve(post, 3.5, 0.55)
        foot = c.mask(rect(x - 2, FRAME_H - 24, 31, 24))
        c.lay(foot, timber(*c.size_of(foot), *wood, seed + 2))
        c.carve(foot, 3.5, 0.6)
        c.metal(c.mask(rect(x - 1, FRAME_H - 27, 29, 3)), metal)
    lintel = c.mask(rect(4, 7, FRAME_W - 8, 30))
    c.shadow(lintel, 3, 3, 0.6)
    c.lay(lintel, timber(*c.size_of(lintel), *wood, seed + 5, False))
    c.carve(lintel, 4, 0.5)
    lip = c.mask([(0, 0), (FRAME_W, 0), (FRAME_W - 6, 8), (6, 8)])
    c.lay(lip, timber(*c.size_of(lip), *wood, seed + 8, False))
    c.carve(lip, 3, 0.7)
    c.metal(c.mask(rect(6, 7.2, FRAME_W - 12, 2)), metal)
    c.metal(c.mask(rect(6, 34.5, FRAME_W - 12, 2)), metal)
    c.lay(c.mask(hole, line=2.4), ("v", metal))
    for x in (18, FRAME_W - 18):
        c.stud(x, 22, 5, metal)
    c.img.paste((0, 0, 0, 0), None, c.mask(hole))
    return c


def two_sign(wood, seed, metal=BRASS):
    c = Canvas(SIGN_W, SIGN_H)
    board = c.mask(plaque(4, 4, 172, 46, 9))
    c.lay(board, timber(*c.size_of(board), *wood, seed, False))
    c.carve(board, 4, 0.55)
    c.metal(c.mask(plaque(7, 7, 166, 40, 8), cut=(plaque(9.4, 9.4, 161.2, 35.2, 7),)), metal)
    for x in (16, SIGN_W - 16):
        c.stud(x, 27, 2.6, metal)
    return c


def plaque(x, y, w, h, bite):
    """A board with its corners bitten out in a curve."""
    spots = []
    for cx, cy, start in ((x, y, 90), (x + w, y, 180), (x + w, y + h, 270), (x, y + h, 360)):
        spots += [(cx + bite * math.cos(math.radians(start - a)), cy + bite * math.sin(math.radians(start - a))) for a in range(0, 91, 10)]
    return spots


LACQUER = ("0a1530", "20407c")
OXBLOOD = ("240607", "6e1a1c")
TWO = ((WALNUT, "cards"), (("33190b", "95592c"), "suits"), (LACQUER, "mugs"), (OXBLOOD, "trophy"))


def two_bar():
    c = Canvas(322, 50)
    bar = c.mask(rect(8, 9, 306, 32))
    c.shadow(bar, 2, 2, 0.6)
    c.lay(bar, timber(*c.size_of(bar), *MAHOGANY, 77, False))
    c.carve(bar, 5, 0.6)
    for x in (4, 84, 222, 302):
        c.metal(c.mask(rect(x, 6, 16, 38)))
        for y in (13, 37):
            c.stud(x + 8, y, 2.6)
    return c


def lantern(metal, pointed=False):
    """A lantern hung from its top, its panes left out for the light behind them, as hall_art's is."""
    c = Canvas(44, 102)
    c.metal(c.mask(rect(21, 0, 2.4, 20)), metal, "h")
    c.metal(c.mask(ellipse(22, 21, 4, 4), cut=(ellipse(22, 21, 2, 2),)), metal)
    roof = [(22, 22), (26, 27), (38, 33), (41, 38), (3, 38), (6, 33), (18, 27)] if not pointed else [(22, 14), (25, 24), (40, 36), (40, 38), (4, 38), (4, 36), (19, 24)]
    c.metal(c.mask(roof), metal)
    c.metal(c.mask([(3, 80), (41, 80), (37, 88), (7, 88)]), metal)
    c.stud(22, 92, 3.4, metal)
    bars = (6, 20.9, 35.8) if not pointed else (6, 15.9, 25.9, 35.8)
    for x in bars:
        c.metal(c.mask(rect(x, 38, 2.4, 42)), metal, "h")
    if pointed:
        for a, b in zip(bars, bars[1:]):
            arch = pointed_arch((a + b + 2.4) / 2, 52, 3.9, 49)
            c.lay(c.mask(rect(a + 1, 38, b - a + 1, 12), cut=(arch,)), ("v", metal))
    else:
        c.metal(c.mask(rect(6, 46, 32, 1.8)), metal)
    return c


def bottle(c, x, foot, high, glass, neck=0.34):
    w = high * 0.34
    body = [(x - w / 2, foot), (x - w / 2, foot - high * 0.55), (x - w * 0.18, foot - high * 0.72), (x - w * 0.18, foot - high), (x + w * 0.18, foot - high),
            (x + w * 0.18, foot - high * 0.72), (x + w / 2, foot - high * 0.55), (x + w / 2, foot)]
    m = c.mask(body)
    dark, light = glass
    c.lay(m, ("h", ((0, dark), (0.25, light), (0.5, dark), (1, dark))))
    c.carve(m, 2, 0.5)
    c.lay(c.mask(rect(x - w * 0.34, foot - high * 0.5, w * 0.12, high * 0.42)), "ffffff", 0.45)
    c.metal(c.mask(rect(x - w * 0.24, foot - high - 2, w * 0.48, 5)))
    c.lay(c.mask(rect(x - w * 0.42, foot - high * 0.36, w * 0.84, high * 0.2)), "e9d9b0", 0.85)


def goblet(c, x, foot, high, metal=BRASS):
    w = high * 0.62
    shape = [(x - w / 2, foot - high), (x + w / 2, foot - high), (x + w * 0.42, foot - high * 0.55), (x + w * 0.1, foot - high * 0.42), (x + w * 0.08, foot - high * 0.1),
             (x + w * 0.36, foot), (x - w * 0.36, foot), (x - w * 0.08, foot - high * 0.1), (x - w * 0.1, foot - high * 0.42), (x - w * 0.42, foot - high * 0.55)]
    c.metal(c.mask(shape), metal, "h")


def taper(c, x, foot, high, metal=BRASS):
    """A candle on a stick, its flame lit in the game at foot - high."""
    c.metal(c.mask([(x - 9, foot), (x + 9, foot), (x + 3, foot - 4), (x + 2, foot - 9), (x + 6, foot - 11), (x - 6, foot - 11), (x - 2, foot - 9), (x - 3, foot - 4)]), metal, "h")
    wax = c.mask(rect(x - 3, foot - high, 6, high - 10))
    c.lay(wax, ("h", ((0, "c9b893"), (0.3, "fff6df"), (1, "b09a70"))))


def drapes(c, colour, top=28):
    """Velvet swags along the top of the wall, fringed with gold."""
    dark, light = colour
    for k in range(-5, 6):
        x = MIDDLE + k * 130
        for fold in range(7, -1, -1):
            t = fold / 7
            sag = [(x - 65 + 130 * u, top + (10 + 34 * t) * 4 * u * (1 - u)) for u in np.linspace(0, 1, 24)]
            m = c.mask(sag + [(x + 65, top - 4), (x - 65, top - 4)])
            c.lay(m, light if fold % 2 else dark)
            c.carve(m, 3, 0.35)
            if fold == 7:
                c.metal(c.mask(sag + [(a, b + 3) for a, b in reversed(sag)]))
        c.metal(c.mask(ellipse(x - 65, top + 2, 5, 5)))
        for dx, high in ((-4, 30), (4, 36)):
            tail = c.mask([(x - 65 + dx - 7, top + 4), (x - 65 + dx + 7, top + 4), (x - 65 + dx + 9, top + high), (x - 65 + dx - 9, top + high - 6)])
            c.lay(tail, ("h", ((0, dark), (0.4, light), (1, dark))))


def carpet(c, colour, edge, half_far=92, half_near=140):
    """A carpet running from the champion's door towards you."""
    def strip(a, b):
        return [(MIDDLE + a * half_far, BASE + 3), (MIDDLE + b * half_far, BASE + 3), (MIDDLE + b * half_near, WALL_H), (MIDDLE + a * half_near, WALL_H)]
    whole = c.mask(strip(-1, 1))
    c.shadow(whole, 1, 2, 0.6)
    w, h = c.size_of(whole)
    c.lay(whole, rgb(colour) * (1 + 0.14 * noise(w, h, 2 * S, 1.2 * S, 8, 1))[..., None])
    for side in (-1, 1):
        c.lay(c.mask(strip(side * 0.93, side * 0.87)), edge)
        c.lay(c.mask(strip(side * 0.82, side * 0.80)), edge, 0.7)


def framed_slate(c, x, y, w, h, frame, seed, metal=BRASS):
    """The slate the tally is chalked on, in a frame to suit the room. Its face is where hall_art's slate has its own."""
    border = c.mask(rect(x, y, w, h))
    c.shadow(border, 5, 6, 0.7)
    c.lay(border, frame(*c.size_of(border), seed))
    c.carve(border, 5, 0.55)
    face = c.mask(rect(x + 12, y + 12, w - 24, h - 24))
    fw, fh = c.size_of(face)
    c.lay(face, rgb("20262a") * (1 + 0.16 * noise(fw, fh, 40 * S, 16 * S, 4, 3))[..., None])
    c.carve(face, 3, 0.6, sunk=True)
    c.lay(c.mask(rect(x + 10.5, y + 10.5, w - 21, h - 21), line=1.6), ("v", metal))


def two_room(out):
    """The champion's room: the same panelling, a drinks cabinet, and the slate over a side table."""
    c = panelled_wall(out, (-610, -230, 230, 610))
    left, top = MIDDLE - 480, BASE - 312
    case = c.mask(rect(left, top, 220, 196))
    c.shadow(case, 5, 7, 0.7)
    c.lay(case, timber(*c.size_of(case), *MAHOGANY, 61))
    c.carve(case, 5, 0.5)
    back = c.mask(rect(left + 12, top + 14, 196, 170))
    c.lay(back, ("v", ((0, "1a0d08"), (0.5, "3a2418"), (1, "150a06"))))
    c.carve(back, 4, 0.6, sunk=True)
    crown = c.mask([(left - 8, top - 10), (left + 228, top - 10), (left + 220, top + 4), (left, top + 4)])
    c.lay(crown, timber(*c.size_of(crown), *MAHOGANY, 63, False))
    c.carve(crown, 4, 0.6)
    c.metal(c.mask(rect(left, top + 3, 220, 2.6)))
    green, amber, blue, ruby = ("0c2e1a", "3f9a5c"), ("4a2606", "d8923a"), ("0a1838", "4a78d0"), ("2e0508", "b0303a")
    for row, items in enumerate(((green, amber, None, blue, ruby, None, amber), (None, ruby, green, None, amber, blue, None))):
        foot = top + 96 + row * 82
        board = c.mask(rect(left + 12, foot, 196, 6))
        c.lay(board, timber(*c.size_of(board), *MAHOGANY, 65 + row, False))
        c.carve(board, 2.5, 0.6)
        for k, glass in enumerate(items):
            x = left + 30 + k * 26.5
            if glass:
                bottle(c, x, foot, 52 + 12 * rough.rnd(k + row * 9), glass)
            else:
                goblet(c, x, foot, 28)
    counter = BASE - 88
    body = c.mask(rect(MIDDLE - 490, counter, 196, 88))
    c.shadow(body, 0, 7, 0.7)
    c.lay(body, timber(*c.size_of(body), *WALNUT, 71))
    for k in range(3):
        raised_panel(c, MIDDLE - 484 + k * 62, counter + 16, 58, 64, WALNUT, 72 + k * 3, 4)
    slab = c.mask(rect(MIDDLE - 498, counter - 2, 212, 12))
    c.lay(slab, marble(*c.size_of(slab), "1b2436", "8fa0c4", 5))
    c.carve(slab, 4, 0.6)
    goblet(c, MIDDLE - 400, counter - 2, 26)
    bottle(c, MIDDLE - 440, counter - 2, 50, blue)
    taper(c, MIDDLE - 344, counter - 2, 15 + 1)
    framed_slate(c, MIDDLE + 248, BASE - 300, 200, 136, lambda w, h, s: timber(w, h, *MAHOGANY, s, False), 81)
    for x in (270, 448):
        leg = c.mask([(MIDDLE + x - 7, BASE - 72), (MIDDLE + x + 7, BASE - 72), (MIDDLE + x + 3, BASE), (MIDDLE + x - 3, BASE)])
        c.lay(leg, timber(*c.size_of(leg), *MAHOGANY, x))
        c.carve(leg, 3, 0.6)
    apron = c.mask(rect(MIDDLE + 262, BASE - 74, 196, 16))
    c.lay(apron, timber(*c.size_of(apron), *MAHOGANY, 84, False))
    c.carve(apron, 3, 0.5)
    c.stud(MIDDLE + 360, BASE - 66, 3)
    board = c.mask(rect(MIDDLE + 254, BASE - 80, 212, 8))
    c.lay(board, marble(*c.size_of(board), "1b2436", "8fa0c4", 6))
    c.carve(board, 3, 0.6)
    bottle(c, MIDDLE + 330, BASE - 80, 44, amber)
    goblet(c, MIDDLE + 366, BASE - 80, 24)
    goblet(c, MIDDLE + 392, BASE - 80, 24)
    taper(c, MIDDLE + 432, BASE - 80, 12 + 1)
    drapes(c, ("0b1736", "2c4f9a"))
    carpet(c, "1c3470", "d9a548")
    return c


def two_champions_leaves(out):
    """A pair of tall doors in mahogany, a great brass diamond across them."""
    c = Canvas(BIG_W, BIG_H)
    half = BIG_W / 2
    for side in (0, 1):
        x = side * half
        slab = c.mask(rect(x, 0, half, BIG_H))
        c.lay(slab, timber(*c.size_of(slab), *MAHOGANY, 101 + side))
        raised_panel(c, x + 9, 10, half - 18, 30, MAHOGANY, 103 + side, 4, False)
        raised_panel(c, x + 9, 48, half - 18, 142, MAHOGANY, 106 + side, 6)
        raised_panel(c, x + 9, 212, half - 18, 60, MAHOGANY, 109 + side, 5)
        c.carve(slab, 2.5, 0.6)
        for y in (20, 130, 240):
            c.metal(c.mask(rect(x + (0 if side == 0 else half - 6), y, 6, 24)))
    diamond = emblem(out, "diamonds", 138)
    plate = placed(c, diamond, half - 69, 50)
    c.shadow(plate, 3, 4, 0.8)
    c.lay(plate, ("v", GOLD))
    c.carve(plate, 3, 0.6)
    inner = placed(c, emblem(out, "diamonds", 104), half - 52, 67)
    c.lay(inner, ("v", ((0, "2c55a8"), (0.5, "122a60"), (1, "0a1738"))))
    c.carve(inner, 3, 0.7, sunk=True)
    inlaid(c, emblem(out, "diamonds", 66), half - 33, 86, GOLD)
    c.lay(c.mask(rect(half - 0.7, 0, 1.4, BIG_H)), "080302")
    for side in (-1, 1):
        c.metal(c.mask(rect(half + side * 15 - 5, 196, 10, 40)))
        ring_pull(c, half + side * 15, 216, 9)
    return c


def two_champions_frame():
    w, h = BIG_W + 2 * BIG_SIDE, BIG_H + BIG_TOP
    c = Canvas(w, h)
    hole = rect(BIG_SIDE, BIG_TOP, BIG_W, BIG_H)
    c.lay(c.mask(rect(8, 4, w - 16, h - 4), cut=(hole,)), "000000", 0.6)
    for x in (BIG_SIDE - 42, BIG_SIDE + BIG_W):
        post = c.mask(rect(x, BIG_TOP - 6, 42, BIG_H + 6))
        c.lay(post, timber(*c.size_of(post), *MAHOGANY, 121 + round(x)))
        c.carve(post, 5, 0.55)
        for edge in (5, 35):
            c.metal(c.mask(rect(x + edge, BIG_TOP + 4, 2, BIG_H - 30)), BRASS, "h")
        foot = c.mask(rect(x - 3, h - 22, 48, 22))
        c.lay(foot, timber(*c.size_of(foot), *MAHOGANY, 124))
        c.carve(foot, 4, 0.6)
    lintel = c.mask(rect(4, 8, w - 8, 42))
    c.shadow(lintel, 4, 4, 0.7)
    c.lay(lintel, timber(*c.size_of(lintel), *MAHOGANY, 131, False))
    c.carve(lintel, 5, 0.5)
    lip = c.mask([(0, 0), (w, 0), (w - 8, 9), (8, 9)])
    c.lay(lip, timber(*c.size_of(lip), *MAHOGANY, 132, False))
    c.carve(lip, 3.5, 0.7)
    for y in (8.6, 46):
        c.metal(c.mask(rect(8, y, w - 16, 2.6)))
    c.lay(c.mask(hole, line=3), ("v", BRASS))
    for x in (22, w - 22):
        inlaid(c, emblem(OUT_DIR[0], "diamonds", 26), x - 13, 16, GOLD)
    c.img.paste((0, 0, 0, 0), None, c.mask(hole))
    return c


OUT_DIR = [None]


def chapter_two(out):
    panelled_wall(out).save(out, "hall_ch2.jpg")
    sheet([two_leaf(out, wood, kind, 300 + 31 * i) for i, (wood, kind) in enumerate(TWO)]).save_cut(out, "door_leaves_ch2")
    sheet([two_frame(wood, 500 + 17 * i) for i, (wood, _) in enumerate(TWO)]).save_cut(out, "door_frames_ch2")
    sheet([two_sign(wood, 600 + 7 * i) for i, (wood, _) in enumerate(TWO)]).save_cut(out, "door_signs_ch2")
    two_bar().save(out, "door_bar_ch2.png")
    lantern(BRASS).save(out, "lantern_ch2.png")
    two_room(out).save(out, "room_ch2.jpg")
    two_champions_leaves(out).save_cut(out, "champions_leaves_ch2")
    two_champions_frame().save_cut(out, "champions_frame_ch2")


# ---- chapter 3: dressed stone, round arches, oak and black iron ----

GREY, PALE, DEEP = "6a6470", "8d8693", "47424e"
OAK, BLACK_OAK, PLUM = ("20140c", "6a4a2e"), ("0e0a0a", "3c2f2b"), ("1c0a2e", "54307c")
AMETHYST = ((0, "ecd8ff"), (0.35, "a466e0"), (0.6, "5a2596"), (1, "9a5cd8"))


def masonry(w, h, base, seed, high=34, wide=78, joint=1.6):
    """Courses of cut blocks with mortar between: the picture, and a mask of the blocks alone to carve."""
    face, blocks = stone(w, h, base, seed), Image.new("L", (w, h), 0)
    d, tone = ImageDraw.Draw(blocks), np.ones((h, w))
    for row in range(math.ceil(h / px(high))):
        x, k = -px(wide * rough.rnd(row + seed)), 0
        while x < w:
            long = px(wide * (0.65 + 0.7 * rough.rnd(row * 37 + k + seed)))
            d.rounded_rectangle([x + px(joint) / 2, row * px(high) + px(joint) / 2, x + long - px(joint) / 2, (row + 1) * px(high) - px(joint) / 2], px(2), fill=255)
            tone[row * px(high):(row + 1) * px(high), max(0, x):max(0, x + long)] = 0.82 + 0.36 * rough.rnd(row * 53 + k * 7 + seed)
            x, k = x + long, k + 1
    return face * tone[..., None], blocks


def built(c, x, y, w, h, base, seed, high=34, wide=78, clip=None):
    """A stretch of wall built of blocks, cut to a mask if one is given."""
    face, blocks = masonry(px(w), px(h), base, seed, high, wide)
    whole = placed(c, blocks, x, y)
    ground = c.mask(rect(x, y, w, h))
    if clip is not None:
        whole, ground = ImageChops.multiply(whole, clip), ImageChops.multiply(ground, clip)
    c.lay(ground, "17141a")
    box = ground.getbbox()
    c.lay(whole, face[max(0, whole.getbbox()[1] - px(y)):, max(0, whole.getbbox()[0] - px(x)):])
    c.carve(whole, 3, 0.55)
    return box


def cut_stone(c, mask, base, seed, round_over=4, cast=True):
    """One dressed piece of stone."""
    if mask.getbbox() is None:
        return
    if cast:
        c.shadow(mask, 3, 4, 0.55)
    c.lay(mask, stone(*c.size_of(mask), base, seed))
    c.carve(mask, round_over, 0.6)


def stone_column(c, x, top, foot, w, base, seed, metal=None):
    shaft = c.mask(rect(x - w / 2, top, w, foot - top))
    c.shadow(shaft, 0, 7, 0.65)
    sw, sh = c.size_of(shaft)
    turn = np.interp(np.linspace(0, 1, sw), (0, 0.3, 0.55, 1), (0.42, 1.25, 0.95, 0.35))[None, :, None]
    c.lay(shaft, stone(sw, sh, base, seed) * turn)
    for y in range(round(top) + 60, round(foot) - 30, 62):
        c.lay(c.mask(rect(x - w / 2, y, w, 1.4)), "000000", 0.5)
    for y, high, out_by in ((top, 12, 9), (top + 12, 8, 5), (top + 20, 5, 2), (foot - 30, 6, 3), (foot - 24, 9, 6), (foot - 15, 15, 9)):
        cut_stone(c, c.mask(rect(x - w / 2 - out_by, y, w + 2 * out_by, high)), base, seed + y, 3.5)
    if metal:
        for y in (top + 27, foot - 36):
            c.metal(c.mask(rect(x - w / 2 - 2, y, w + 4, 4)), metal)


def flagstones():
    face, blocks = masonry(WALL_W * S, 280 * S, "5c5762", 51, 40, 60, 2)
    m = np.asarray(blocks.filter(ImageFilter.GaussianBlur(3)), float)[..., None] / 255
    return face * (0.35 + 0.65 * m)


def stone_wall(out, gaps=GAPS):
    c = Canvas(WALL_W, WALL_H, "17141a")
    built(c, 0, 0, WALL_W, BASE, GREY, 71)
    grime = noise(c.img.width, c.img.height, 130 * S, 160 * S, 73, 3)
    c.shade(np.clip(grime, 0, 1) * 0.4, "120e16")
    foot = c.mask(rect(0, BASE - 26, WALL_W, 26))
    cut_stone(c, foot, DEEP, 75, 5)
    for x in gaps:
        stone_column(c, MIDDLE + x, 26, BASE, 32, PALE, 800 + x)
    for y, high in ((0, 20), (20, 8)):
        cut_stone(c, c.mask(rect(0, y, WALL_W, high)), PALE, 77 + y, 4)
    for k in range(-33, 34):
        cut_stone(c, c.mask(rect(MIDDLE + k * 20 - 6, 28, 12, 9)), PALE, 90 + k, 2.5, False)
    c.lay(c.mask(rect(0, BASE, WALL_W, FLOOR_H)), perspective_floor(flagstones))
    return c


def iron_strap(c, x, y, length, high, left_to_right, metal=IRON):
    """A hinge strap that splits into two curls."""
    way = 1 if left_to_right else -1
    bar = [(x, y), (x + way * length * 0.8, y), (x + way * length, y + high / 2), (x + way * length * 0.8, y + high), (x, y + high)]
    curls = [c.mask(ellipse(x + way * length * 0.72, y + high / 2 + side * high * 0.95, high * 0.75, high * 0.75), cut=(ellipse(x + way * length * 0.72, y + high / 2 + side * high * 0.95, high * 0.36, high * 0.36),))
             for side in (-1, 1)]
    m = c.mask(bar)
    for curl in curls:
        m = ImageChops.lighter(m, curl)
    c.metal(m, metal)
    for t in (0.12, 0.38, 0.6):
        c.stud(x + way * length * t, y + high / 2, high * 0.24, metal)


def planked(c, mask, wood, seed, count):
    """Oak boards side by side, filling a mask."""
    x0, y0, x1, y1 = mask.getbbox()
    wide = (x1 - x0) / count
    face = np.zeros((y1 - y0, x1 - x0, 3))
    boards = Image.new("L", c.img.size, 0)
    for k in range(count):
        a, b = round(k * wide), round((k + 1) * wide)
        face[:, a:b] = timber(b - a, y1 - y0, *wood, seed + k * 5) * (0.86 + 0.28 * rough.rnd(seed + k))
        ImageDraw.Draw(boards).rectangle([x0 + a + 2, y0, x0 + b - 3, y1], fill=255)
    c.lay(mask, "050303")
    boards = ImageChops.multiply(boards, mask)
    c.lay(boards, face[:, max(0, boards.getbbox()[0] - x0):])
    c.carve(boards, 2.4, 0.6)


def three_leaf(out, wood, kind, seed, metal=IRON, picture_in=None):
    c = Canvas(LEAF_W, LEAF_H)
    whole = c.mask(round_arch(LEAF_W / 2, LEAF_H, LEAF_W / 2, LEAF_W / 2))
    planked(c, whole, wood, seed, 6)
    rim = c.mask(round_arch(LEAF_W / 2, LEAF_H + 9, LEAF_W / 2, LEAF_W / 2), cut=(round_arch(LEAF_W / 2, LEAF_H - 9, LEAF_W / 2 - 9, LEAF_W / 2),))
    c.metal(rim, metal)
    for k in range(13):
        a = math.pi * k / 12
        c.stud(LEAF_W / 2 - 63.5 * math.cos(a), LEAF_W / 2 - 63.5 * math.sin(a), 2.3, metal)
    for y in range(86, 226, 20):
        for x in (4.5, LEAF_W - 4.5):
            c.stud(x, y, 2.3, metal)
    for y in (150, 205):
        iron_strap(c, 9, y, 52, 9, True, metal)
        iron_strap(c, LEAF_W - 9, y, 52, 9, False, metal)
    c.metal(c.mask(ellipse(LEAF_W / 2, 88, 46, 46), cut=(ellipse(LEAF_W / 2, 88, 41, 41),)), metal)
    ground = c.mask(ellipse(LEAF_W / 2, 88, 41, 41))
    c.lay(ground, "120c16", 0.78)
    c.carve(ground, 4, 0.7, sunk=True)
    inlaid(c, picture(kind, out, 68), LEAF_W / 2 - 34, 53, picture_in or BRASS)
    ring_pull(c, LEAF_W - 22, 184, 9, metal)
    c.img.putalpha(ImageChops.multiply(c.img.getchannel("A"), whole))
    return c


def wedges(c, cx, spring, inner, outer, count, base, seed, key=6):
    """The stones of a round arch, its keystone standing proud."""
    for k in range(count):
        a, b = math.pi * k / count + 0.012, math.pi * (k + 1) / count - 0.012
        far = outer + (key if k == count // 2 else 0)
        ring = [(cx - far * math.cos(a + (b - a) * t / 6), spring - far * math.sin(a + (b - a) * t / 6)) for t in range(7)] \
            + [(cx - inner * math.cos(b - (b - a) * t / 6), spring - inner * math.sin(b - (b - a) * t / 6)) for t in range(7)]
        cut_stone(c, c.mask(ring), base, seed + k, 3.5, False)


def three_frame(seed, metal=None):
    c = Canvas(FRAME_W, FRAME_H)
    cx, spring, half = FRAME_W / 2, TOP + LEAF_W / 2, LEAF_W / 2
    hole = round_arch(cx, FRAME_H, half, spring)
    c.lay(c.mask(rect(4, 3, FRAME_W - 8, FRAME_H - 3), cut=(hole,)), "000000", 0.6)
    built(c, 6, 36, FRAME_W - 12, FRAME_H - 36, DEEP, seed, 29, 34)
    for side in (0, 1):
        for k in range(6):
            x = cx - half - 24 if side == 0 else cx + half
            cut_stone(c, c.mask(rect(x - (0 if k % 2 else 4 * (1 - side)), spring + 2 + k * 28, 24 + (0 if k % 2 else 4), 27)), PALE, seed + 40 + k + side * 9, 3.5, False)
    wedges(c, cx, spring, half, half + 24, 11, PALE, seed + 60, 0)
    band = c.mask(rect(1, 5, FRAME_W - 2, 32))
    cut_stone(c, band, PALE, seed + 80, 5)
    lip = c.mask([(0, 0), (FRAME_W, 0), (FRAME_W - 5, 8), (5, 8)])
    cut_stone(c, lip, PALE, seed + 81, 3, False)
    if metal:
        for y in (8.4, 34):
            c.metal(c.mask(rect(5, y, FRAME_W - 10, 2)), metal)
    c.img.paste((0, 0, 0, 0), None, c.mask(hole))
    edge = c.mask(hole, line=2)
    c.lay(edge, "0b090d", 0.7)
    return c


def three_sign(seed, metal, wood):
    """A board in an iron frame, scrolled at the ends."""
    c = Canvas(SIGN_W, SIGN_H)
    board = c.mask(rect(9, 7, SIGN_W - 18, SIGN_H - 14))
    planked_across(c, board, wood, seed)
    c.metal(c.mask(rect(6, 4, SIGN_W - 12, SIGN_H - 8), cut=(rect(10, 8, SIGN_W - 20, SIGN_H - 16),)), metal)
    for x in (8, SIGN_W - 8):
        for y in (6, SIGN_H - 6):
            c.stud(x, y, 4, metal)
    return c


def planked_across(c, board, wood, seed):
    w, h = c.size_of(board)
    c.lay(board, timber(w, h, *wood, seed, False))
    c.carve(board, 3, 0.6, sunk=True)


THREE = ((OAK, "cards", IRON), (BLACK_OAK, "one_more", IRON), (PLUM, "mugs", IRON), (BLACK_OAK, "trophy", BRASS))


def iron_bar():
    c = Canvas(322, 50)
    c.metal(c.mask(rect(6, 13, 310, 24)), IRON, down=3)
    for x in (4, 292):
        c.metal(c.mask(rect(x, 8, 26, 34)), IRON)
        for y in (15, 35):
            c.stud(x + 13, y, 3, IRON)
    for x in range(52, 290, 31):
        c.stud(x, 25, 3.2, IRON)
    return c


def tapestry(c, out, x, y, w, h, suit, colour, metal=GOLD):
    """A woven hanging with the tavern's suit, on a pole."""
    dark, light = colour
    cloth = c.mask([(x, y), (x + w, y), (x + w, y + h)] + [(x + w - w * t, y + h + 9 * abs(math.sin(t * math.pi * 5))) for t in np.linspace(0, 1, 60)] + [(x, y + h)])
    c.shadow(cloth, 5, 7, 0.7)
    cw, ch = c.size_of(cloth)
    folds = 0.86 + 0.16 * np.sin(np.linspace(0, 7 * math.pi, cw))[None, :] + 0.08 * noise(cw, ch, 1.1 * S, 1.1 * S, 7, 1)
    t = np.linspace(0, 1, ch)[:, None, None]
    c.lay(cloth, (rgb(light) * (1 - t) + rgb(dark) * t) * folds[..., None])
    for inset, line in ((7, 2.6), (12, 1)):
        c.lay(c.mask(rect(x + inset, y + inset, w - 2 * inset, h - 2 * inset), line=line), ("v", metal), 0.95)
    for dx in (18, w - 18):
        for dy in (18, h - 18):
            m = placed(c, emblem(out, suit, 14), x + dx - 7, y + dy - 7)
            c.lay(m, ("v", metal), 0.9)
    size = min(w, h) * 0.58
    inlaid(c, emblem(out, suit, size), x + w / 2 - size / 2, y + h / 2 - size / 2, metal, 0.8)
    c.metal(c.mask(rect(x - 12, y - 5, w + 24, 6)), metal)
    for a in (x - 13, x + w + 13):
        c.stud(a, y - 2, 6, metal)


def armour(c, x, foot):
    """A knight's armour on its stand."""
    steel = ((0, "e6e8ee"), (0.3, "9aa0ac"), (0.6, "4a4e5a"), (1, "7c8290"))
    def piece(points):
        c.metal(c.mask([(x + a, foot - b) for a, b in points]), steel, "h", 2)
    for side in (-1, 1):
        piece([(side * 4, 12), (side * 19, 12), (side * 17, 50), (side * 21, 84), (side * 3, 84), (side * 5, 50)])
        piece([(side * 3, 0), (side * 27, 0), (side * 22, 13), (side * 4, 13)])
        piece([(side * 24, 92), (side * 36, 92), (side * 40, 128), (side * 36, 158), (side * 24, 158), (side * 28, 128)])
        c.metal(c.mask(ellipse(x + side * 31, foot - 160, 15, 13)), steel, "h", 2)
        c.metal(c.mask(ellipse(x + side * 11, foot - 52, 8, 8)), steel, "h", 1)
        c.metal(c.mask(ellipse(x + side * 30, foot - 86, 8, 10)), steel, "h", 1)
    piece([(-24, 80), (24, 80), (20, 100), (27, 150), (18, 168), (-18, 168), (-27, 150), (-20, 100)])
    c.lay(c.mask([(x - 1, foot - 166), (x + 1, foot - 166), (x + 1, foot - 104), (x - 1, foot - 104)]), "1c1e26", 0.7)
    c.metal(c.mask(rect(x - 22, foot - 102, 44, 6)), BRASS)
    piece([(-15, 170), (15, 170), (17, 190), (12, 208), (0, 214), (-12, 208), (-17, 190)])
    for dx in (-8, -4, 0, 4, 8):
        c.lay(c.mask(rect(x + dx - 1, foot - 184, 2, 9)), "14151c")
    c.lay(c.mask(rect(x - 14, foot - 193, 28, 4)), "0c0d12")
    plume = [(x, foot - 212), (x - 6, foot - 232), (x + 10, foot - 246), (x + 26, foot - 236), (x + 30, foot - 214), (x + 20, foot - 224), (x + 8, foot - 226)]
    m = c.mask(plume)
    c.lay(m, ("v", ((0, "b57af0"), (1, "3c1664"))))
    c.carve(m, 4, 0.5)


def three_room(out):
    c = stone_wall(out, (-610, 610))
    for side in (-1, 1):
        stone_column(c, MIDDLE + side * 226, 26, BASE, 34, PALE, 900 + side)
    tapestry(c, out, MIDDLE - 470, 66, 120, 190, "hearts", ("2a0d4a", "7a42b4"))
    block = c.mask(rect(MIDDLE - 400, BASE - 86, 106, 86))
    cut_stone(c, block, DEEP, 301, 6)
    cut_stone(c, c.mask(rect(MIDDLE - 408, BASE - 92, 122, 12)), PALE, 302, 4)
    cut_stone(c, c.mask(rect(MIDDLE - 408, BASE - 14, 122, 14)), PALE, 303, 4)
    inlaid(c, emblem(out, "hearts", 40), MIDDLE - 367, BASE - 70, IRON)
    goblet(c, MIDDLE - 378, BASE - 92, 28)
    taper(c, MIDDLE - 344, BASE - 92, 12)
    armour(c, MIDDLE - 280, BASE + 4)
    framed_slate(c, MIDDLE + 248, BASE - 300, 200, 136, lambda w, h, s: stone(w, h, PALE, s), 311, IRON)
    for x in (286, 436):
        cut_stone(c, c.mask([(MIDDLE + x - 15, BASE - 70), (MIDDLE + x + 15, BASE - 70), (MIDDLE + x + 11, BASE - 50), (MIDDLE + x + 13, BASE), (MIDDLE + x - 13, BASE), (MIDDLE + x - 11, BASE - 50)]), DEEP, 312 + x, 4)
    cut_stone(c, c.mask(rect(MIDDLE + 256, BASE - 80, 210, 13)), PALE, 314, 4)
    bottle(c, MIDDLE + 300, BASE - 80, 44, ("1a0830", "7a4cc0"))
    goblet(c, MIDDLE + 336, BASE - 80, 28)
    goblet(c, MIDDLE + 364, BASE - 80, 28)
    taper(c, MIDDLE + 432, BASE - 80, 13)
    carpet(c, "4c1f7c", "d0a050")
    return c


def three_champions_leaves(out):
    c = Canvas(BIG_W, BIG_H)
    half = BIG_W / 2
    shape = round_arch(half, BIG_H, half, half)
    whole = c.mask(shape)
    planked(c, whole, BLACK_OAK, 400, 10)
    rim = c.mask(round_arch(half, BIG_H + 12, half, half), cut=(round_arch(half, BIG_H - 12, half - 12, half),))
    c.metal(rim, IRON)
    for k in range(19):
        a = math.pi * k / 18
        c.stud(half - (half - 6) * math.cos(a), half - (half - 6) * math.sin(a), 3, IRON)
    for y in range(124, 276, 22):
        for x in (6, BIG_W - 6):
            c.stud(x, y, 3, IRON)
    for y in (66, 196, 246):
        iron_strap(c, 12 if y > 100 else 24, y, 84 if y > 100 else 40, 13, True)
        iron_strap(c, BIG_W - (12 if y > 100 else 24), y, 84 if y > 100 else 40, 13, False)
    heart = placed(c, emblem(out, "hearts", 128), half - 64, 62)
    c.shadow(heart, 4, 5, 0.85)
    c.lay(heart, ("v", IRON))
    c.carve(heart, 4, 0.7)
    jewel = placed(c, emblem(out, "hearts", 92), half - 46, 78)
    c.lay(jewel, ("v", AMETHYST))
    c.carve(jewel, 9, 0.5)
    c.lay(placed(c, emblem(out, "hearts", 92), half - 46, 78).point(lambda a: a), noise(px(92), px(92), 14 * S, 14 * S, 5, 2)[..., None] * 60 + rgb("b98af0"), 0.16)
    c.lay(c.mask(rect(half - 0.8, 0, 1.6, BIG_H)), "040206")
    for side in (-1, 1):
        ring_pull(c, half + side * 20, 218, 13, IRON)
    c.img.putalpha(ImageChops.multiply(c.img.getchannel("A"), whole))
    return c


def three_champions_frame(out):
    w, h = BIG_W + 2 * BIG_SIDE, BIG_H + BIG_TOP
    c = Canvas(w, h)
    cx, half, spring = w / 2, BIG_W / 2, BIG_TOP + BIG_W / 2
    hole = round_arch(cx, h, half, spring)
    c.lay(c.mask(rect(6, 5, w - 12, h - 5), cut=(hole,)), "000000", 0.65)
    built(c, 10, 44, w - 20, h - 44, DEEP, 431, 36, 46)
    wedges(c, cx, spring, half, half + 26, 15, PALE, 440, 0)
    for side in (-1, 1):
        x = cx + side * (half + 18)
        post = c.mask(rect(x - 20, 46, 40, h - 46))
        c.shadow(post, 0, 5, 0.6)
        pw, ph = c.size_of(post)
        turn = np.interp(np.linspace(0, 1, pw), (0, 0.3, 0.6, 1), (0.5, 1.2, 0.95, 0.42))[None, :, None]
        c.lay(post, stone(pw, ph, PALE, 450 + side) * turn)
        for y, high, by in ((46, 12, 6), (h - 20, 20, 6), (h - 28, 8, 3)):
            cut_stone(c, c.mask(rect(x - 20 - by, y, 40 + 2 * by, high)), PALE, 452 + y, 4)
    cut_stone(c, c.mask(rect(3, 8, w - 6, 40)), PALE, 460, 6)
    cut_stone(c, c.mask([(0, 0), (w, 0), (w - 8, 10), (8, 10)]), PALE, 461, 4)
    for y in (10.5, 44):
        c.metal(c.mask(rect(6, y, w - 12, 2.4)), IRON)
    for x in (24, w - 24):
        inlaid(c, emblem(out, "hearts", 24), x - 12, 16, AMETHYST)
    c.img.paste((0, 0, 0, 0), None, c.mask(hole))
    c.lay(c.mask(hole, line=2.6), "0b090d", 0.8)
    return c


def chapter_three(out):
    stone_wall(out).save(out, "hall_ch3.jpg")
    sheet([three_leaf(out, wood, kind, 300 + 31 * i, metal) for i, (wood, kind, metal) in enumerate(THREE)]).save_cut(out, "door_leaves_ch3")
    sheet([three_frame(500 + 17 * i, BRASS if i == 3 else None) for i in range(4)]).save_cut(out, "door_frames_ch3")
    sheet([three_sign(600 + 7 * i, metal, wood) for i, (wood, _, metal) in enumerate(THREE)]).save_cut(out, "door_signs_ch3")
    iron_bar().save(out, "door_bar_ch3.png")
    lantern(IRON).save(out, "lantern_ch3.png")
    three_room(out).save(out, "room_ch3.jpg")
    three_champions_leaves(out).save_cut(out, "champions_leaves_ch3")
    three_champions_frame(out).save_cut(out, "champions_frame_ch3")


# ---- chapter 4: a castle, of pale stone and black marble, and gold on everything ----

IVORY, NIGHT, VEIN = "b3a78f", "15120f", "a98a4c"
JET, FOREST, CRIMSON, ROYAL = ("0a0806", "2e241a"), ("04150d", "15503a"), ("240407", "7c161c"), ("060c26", "223c86")


def chequers():
    """Black and cream marble, laid on the square."""
    n, each = 104 * S, 52 * S
    light, dark = marble(n, n, "cfc2a6", "9c8a66", 11), marble(n, n, "16130f", "86703f", 12)
    ys, xs = np.mgrid[0:n, 0:n]
    out = np.where(((xs // each + ys // each) % 2 == 0)[..., None], light, dark)
    out[(xs % each < 3) | (ys % each < 3)] = rgb("b98d42")
    return out


def marble_block(c, mask, base, vein, seed, round_over=4, cast=True):
    if mask.getbbox() is None:
        return
    if cast:
        c.shadow(mask, 3, 4, 0.6)
    c.lay(mask, marble(*c.size_of(mask), base, vein, seed))
    c.carve(mask, round_over, 0.55)


def marble_column(c, x, top, foot, w, seed, base=NIGHT, vein=VEIN):
    """A fluted column of marble with gilded rings, its capital spread with leaves."""
    shaft = c.mask(rect(x - w / 2, top, w, foot - top))
    c.shadow(shaft, 0, 8, 0.7)
    sw, sh = c.size_of(shaft)
    turn = np.interp(np.linspace(0, 1, sw), (0, 0.28, 0.36, 0.6, 1), (0.5, 1.5, 2.1, 1.0, 0.4))[None, :, None]
    c.lay(shaft, marble(sw, sh, base, vein, seed) * turn)
    for k in range(1, 6):
        groove = c.mask(rect(x - w / 2 + k * w / 6 - 1, top + 46, 2, foot - top - 92))
        c.lay(groove, "000000", 0.45)
    bell = c.mask([(x - w / 2 - 12, top + 12), (x + w / 2 + 12, top + 12), (x + w / 2 + 2, top + 38), (x - w / 2 - 2, top + 38)])
    c.metal(bell, GOLD)
    for k in range(7):
        lx = x - w / 2 - 5 + k * (w + 10) / 6
        leaf = c.mask([(lx - 4, top + 38), (lx - 5, top + 24), (lx, top + 13), (lx + 5, top + 24), (lx + 4, top + 38)])
        c.metal(leaf, GOLD, down=1)
    for y, high, by in ((top, 12, 14), (top + 38, 5, 4), (foot - 46, 4, 3), (foot - 20, 20, 12), (foot - 30, 10, 7)):
        c.metal(c.mask(rect(x - w / 2 - by, y, w + 2 * by, high)), GOLD)


def castle_wall(out, gaps=GAPS):
    c = Canvas(WALL_W, WALL_H, "1a1712")
    built(c, 0, 0, WALL_W, BASE, IVORY, 171, 46, 110)
    c.shade(np.clip(noise(c.img.width, c.img.height, 150 * S, 170 * S, 173, 3), 0, 1) * 0.3, "2a2014")
    low = c.mask(rect(0, BASE - 92, WALL_W, 92))
    marble_block(c, low, NIGHT, VEIN, 175, 4)
    for k in range(-17, 18):
        x = MIDDLE + k * 38
        arch = pointed_arch(x, BASE - 20, 14, BASE - 62)
        c.lay(c.mask(arch), "050403", 0.6)
        c.metal(c.mask(arch, line=1.4), GOLD, down=0.6)
    for y, high in ((BASE - 97, 6), (BASE - 15, 4)):
        c.metal(c.mask(rect(0, y, WALL_W, high)), GOLD)
    for x in gaps:
        marble_column(c, MIDDLE + x, 22, BASE, 34, 900 + x)
    marble_block(c, c.mask(rect(0, 0, WALL_W, 20)), NIGHT, VEIN, 177, 4)
    for y, high in ((19, 5), (3, 2)):
        c.metal(c.mask(rect(0, y, WALL_W, high)), GOLD)
    for k in range(-44, 45):
        if k % 4:
            c.stud(MIDDLE + k * 15, 11, 2.2, GOLD)
        else:
            c.metal(placed(c, emblem(out, "clubs", 11), MIDDLE + k * 15 - 5.5, 5.5), GOLD, down=0.8)
    c.lay(c.mask(rect(0, BASE, WALL_W, FLOOR_H)), perspective_floor(chequers))
    return c


LEAF_SPRING = LEAF_W / 2 * math.sqrt(3)


def four_leaf(out, colour, kind, seed):
    """Lacquer under gold tracery, the picture in a gilded rose."""
    c = Canvas(LEAF_W, LEAF_H)
    cx, half = LEAF_W / 2, LEAF_W / 2
    whole = c.mask(pointed_arch(cx, LEAF_H, half, LEAF_SPRING))
    w, h = c.size_of(whole)
    t = np.linspace(0, 1, h)[:, None, None]
    c.lay(whole, (rgb(colour[1]) * (1 - t) + rgb(colour[0]) * t) * (1 + 0.14 * noise(w, h, 2 * S, 90 * S, seed, 2))[..., None])
    for inset, line in ((0, 6), (10, 1.2)):
        outer = pointed_arch(cx, LEAF_H - inset, half - inset, LEAF_SPRING + inset * 0.3)
        inner = pointed_arch(cx, LEAF_H - inset - line, half - inset - line, LEAF_SPRING + (inset + line) * 0.3)
        c.metal(c.mask(outer, cut=(inner,)), GOLD, down=1)
    for side in (-1, 1):
        for y, high in ((166, 50),):
            x = cx + side * 26
            box = c.mask(rect(x - 20, y, 40, high))
            c.carve(box, 3, 0.7, sunk=True)
            for k in range(-5, 9):
                bar = ImageChops.multiply(c.mask([(x - 20 + k * 9, y), (x - 20 + k * 9 + 1.2, y), (x - 20 + k * 9 + 31.2, y + high), (x - 20 + k * 9 + 30, y + high)]), box)
                back = ImageChops.multiply(c.mask([(x + 20 - k * 9, y), (x + 20 - k * 9 - 1.2, y), (x + 20 - k * 9 - 31.2, y + high), (x + 20 - k * 9 - 30, y + high)]), box)
                c.lay(bar, "d9a548", 0.6)
                c.lay(back, "d9a548", 0.6)
            c.metal(c.mask(rect(x - 20, y, 40, high), cut=(rect(x - 17.5, y + 2.5, 35, high - 5),)), GOLD, down=1)
    y, r = 94, 47
    for k in range(12):
        a = math.tau * k / 12
        c.metal(c.mask(ellipse(cx + (r + 1) * math.cos(a), y + (r + 1) * math.sin(a), 6.4, 6.4)), GOLD, down=1)
    c.metal(c.mask(ellipse(cx, y, r, r), cut=(ellipse(cx, y, r - 5, r - 5),)), GOLD)
    well = c.mask(ellipse(cx, y, r - 5, r - 5))
    c.lay(well, ("v", ((0, colour[0]), (1, colour[1]))))
    c.carve(well, 5, 0.7, sunk=True)
    inlaid(c, picture(kind, out, 70), cx - 35, y - 35, GOLD, 1.8)
    gem = c.mask(ellipse(cx, 31, 5, 6.5))
    c.metal(c.mask(ellipse(cx, 31, 7.5, 9)), GOLD)
    c.lay(gem, ("v", ((0, "ff9a8a"), (0.4, "c41a24"), (1, "4a0408"))))
    ring_pull(c, LEAF_W - 21, 152, 8, GOLD)
    c.img.putalpha(ImageChops.multiply(c.img.getchannel("A"), whole))
    return c


def four_frame(out, seed):
    c = Canvas(FRAME_W, FRAME_H)
    cx, half, spring = FRAME_W / 2, LEAF_W / 2, TOP + LEAF_SPRING
    hole = pointed_arch(cx, FRAME_H, half, spring)
    c.lay(c.mask(rect(3, 2, FRAME_W - 6, FRAME_H - 2), cut=(hole,)), "000000", 0.65)
    marble_block(c, c.mask(rect(7, 34, FRAME_W - 14, FRAME_H - 34)), NIGHT, VEIN, seed, 3)
    for side in (-1, 1):
        mid = (cx + side * 72, TOP + 28)
        c.metal(c.mask(ellipse(*mid, 15, 15), cut=(ellipse(*mid, 12.4, 12.4),)), GOLD, down=1)
        inlaid(c, emblem(out, "clubs", 18), mid[0] - 9, mid[1] - 9, GOLD)
    for grow, tone in ((22, IVORY), (14, "8d8068"), (7, IVORY)):
        ring = c.mask(pointed_arch(cx, FRAME_H, half, spring, grow))
        c.shadow(ring, 1, 2.5, 0.6)
        c.lay(ring, stone(*c.size_of(ring), tone, seed + grow))
        c.carve(ring, 5, 0.6)
        c.metal(c.mask(pointed_arch(cx, FRAME_H + 3, half, spring, grow), cut=(pointed_arch(cx, FRAME_H + 3, half, spring, grow - 1.6),)), GOLD, down=0.6)
    for side in (-1, 1):
        x = cx + side * (half + 15)
        shaft = c.mask(rect(x - 9, spring + 4, 18, FRAME_H - spring - 4))
        sw, sh = c.size_of(shaft)
        turn = np.interp(np.linspace(0, 1, sw), (0, 0.3, 0.6, 1), (0.5, 1.9, 1.0, 0.4))[None, :, None]
        c.shadow(shaft, 0, 3, 0.6)
        c.lay(shaft, marble(sw, sh, NIGHT, VEIN, seed + 40 + side) * turn)
        for y, high, by in ((spring - 4, 9, 4), (spring + 5, 4, 1), (FRAME_H - 15, 15, 4), (FRAME_H - 20, 5, 2)):
            c.metal(c.mask(rect(x - 9 - by, y, 18 + 2 * by, high)), GOLD)
    marble_block(c, c.mask(rect(2, 5, FRAME_W - 4, 32)), NIGHT, VEIN, seed + 50, 4)
    for box in ((0, 2, FRAME_W, 5), (2, 33, FRAME_W - 4, 4)):
        c.metal(c.mask(rect(*box)), GOLD)
    for x in (17, FRAME_W - 17):
        inlaid(c, emblem(out, "clubs", 19), x - 9.5, 11, GOLD)
    c.img.paste((0, 0, 0, 0), None, c.mask(hole))
    return c


def four_sign(colour, seed):
    """A lacquered cartouche in a gilded frame, a jewel at each end."""
    c = Canvas(SIGN_W, SIGN_H)
    board = c.mask(plaque(5, 5, 170, 44, 12))
    w, h = c.size_of(board)
    t = np.linspace(0, 1, h)[:, None, None]
    c.lay(board, (rgb(colour[1]) * (1 - t) + rgb(colour[0]) * t) * (1 + 0.08 * noise(w, h, 60 * S, 2 * S, seed, 2))[..., None])
    c.metal(c.mask(plaque(4, 4, 172, 46, 12), cut=(plaque(9, 9, 162, 36, 11),)), GOLD)
    c.metal(c.mask(plaque(12, 12, 156, 30, 10), cut=(plaque(13.2, 13.2, 153.6, 27.6, 9.5),)), GOLD, down=0.5)
    for x in (9, SIGN_W - 9):
        c.metal(c.mask(ellipse(x, 27, 8, 9.5)), GOLD)
        c.lay(c.mask(ellipse(x, 27, 4.6, 6)), ("v", ((0, "ff9a8a"), (0.4, "c41a24"), (1, "4a0408"))))
    return c


FOUR = ((ROYAL, "cards"), (FOREST, "widow"), (CRIMSON, "mugs"), (JET, "trophy"))


def gilded_bar():
    c = Canvas(322, 50)
    c.metal(c.mask(plaque(5, 11, 312, 28, 6)), GOLD, down=3)
    for x in (44, 100, 222, 278):
        c.metal(c.mask(ellipse(x, 25, 9, 9)), BRASS)
        c.lay(c.mask(ellipse(x, 25, 5.5, 5.5)), ("v", ((0, "ff9a8a"), (0.4, "c41a24"), (1, "4a0408"))))
    for x in (3, 303):
        c.metal(c.mask(plaque(x, 5, 16, 40, 4)), GOLD)
    return c


def chapter_four(out):
    castle_wall(out).save(out, "hall_ch4.jpg")
    sheet([four_leaf(out, colour, kind, 300 + 31 * i) for i, (colour, kind) in enumerate(FOUR)]).save_cut(out, "door_leaves_ch4")
    sheet([four_frame(out, 500 + 17 * i) for i in range(4)]).save_cut(out, "door_frames_ch4")
    sheet([four_sign(colour, 600 + 7 * i) for i, (colour, _) in enumerate(FOUR)]).save_cut(out, "door_signs_ch4")
    gilded_bar().save(out, "door_bar_ch4.png")
    lantern(GOLD, True).save(out, "lantern_ch4.png")


def halls(out):
    OUT_DIR[0] = out
    chapter_two(out)
    chapter_three(out)
    chapter_four(out)
