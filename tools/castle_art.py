"""
The champion's doorway at the end of the castle, chapter 4's: a portal of stepped arches at the head of a flight of stairs,
between pillars and under banners. Drawn in layers, so the game can light it, hang chains across it and open it: the wall,
all that stands before it with the doorway cut out, both leaves, and the loose pieces. Laid out on the 1040 by 480 picture
it was first designed on, whose middle is the door's, and brought to the game's units by K.
"""
import math

import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageFont

from tavern_kit import BRASS, GOLD, Canvas, S, ellipse, emblem, marble, noise, placed, rect, rgb, stone
from taverns_art import IVORY, NIGHT, VEIN, WALL_H, WALL_W, built, chequers, marble_block, perspective_floor

K = WALL_H / 480
HALF, SPRING, FOOT, ARCH_STEPS = 132, 196, 384, 60
SOCKETS = 12


def at(x, y):
    """A spot on the design, in the wall's units."""
    return WALL_W / 2 + x * K, y * K


def doorway(grow):
    """The outline of the doorway, grow outside the leaves."""
    r = HALF + grow
    return [at(-r, FOOT)] + [at(-r * math.cos(math.pi * k / ARCH_STEPS), SPRING - r * math.sin(math.pi * k / ARCH_STEPS)) for k in range(ARCH_STEPS + 1)] \
        + [at(r, FOOT)]


def box(x, y, w, h):
    return rect(*at(x, y), w * K, h * K)


def socket(i):
    """Where seal i is set: up the left post, round the arch, and down the right."""
    r, side, k = HALF + 20, -1 if i < SOCKETS // 2 else 1, min(i, SOCKETS - 1 - i)
    if k < 2:
        return side * r, FOOT - 34 - k * 70
    a = math.radians((k - 2) / 3 * 54 + 10)
    return side * r * math.cos(a), SPRING - r * math.sin(a)


def window(c, x):
    """A tall window of amber glass, leaded in gold."""
    def shape(g):
        return [at(x - 44 - g, 306 + g), at(x - 44 - g, 74)] + [at(x - (44 + g) * math.cos(math.pi * k / 30), 74 - (44 + g) * math.sin(math.pi * k / 30)) for k in range(31)] + [at(x + 44 + g, 306 + g)]
    surround = c.mask(shape(13))
    c.shadow(surround, 2, 6, 0.6)
    c.lay(surround, stone(*c.size_of(surround), "8d8068", 1210 + round(x)))
    c.carve(surround, 6, 0.6)
    glass = c.mask(shape(0))
    w, h = c.size_of(glass)
    ys = np.linspace(0, 1, h)[:, None, None]
    panes = noise(w, h, 12 * S, 16 * S, 1220 + round(x), 1)[..., None]
    c.lay(glass, (rgb("ffcf70") * (1 - ys) + rgb("8a4310") * ys) * (0.8 + 0.3 * panes))
    lead = Image.new("L", c.img.size, 0)
    d = ImageDraw.Draw(lead)
    for k in range(-14, 24):
        for way in (-1, 1):
            a, b = at(x - 60, 20 + k * 26), at(x + 60, 20 + k * 26 + way * 100)
            d.line([a[0] * S, a[1] * S, b[0] * S, b[1] * S], fill=255, width=round(1.5 * S))
    c.lay(ImageChops.multiply(lead, glass), "1c0f04", 0.9)
    c.metal(c.mask(shape(3), cut=(shape(0),)), GOLD)
    c.metal(c.mask(box(x - 1.5, 30, 3, 276)), GOLD)


def wall():
    c = Canvas(WALL_W, WALL_H, "14110d")
    built(c, 0, 0, WALL_W, WALL_H, "8a7d68", 201, 40, 104)
    c.shade(np.clip(noise(c.img.width, c.img.height, 160 * S, 160 * S, 203, 3), 0, 1) * 0.35, "1c140a")
    for x in (-600, -366, 366, 600):
        window(c, x)
    c.shade(np.clip((np.linspace(0, 1, c.img.height)[:, None] - 0.72) * 3, 0, 0.8), "0a0704")
    c.lay(c.mask(rect(0, WALL_H - 40, WALL_W, 52)), perspective_floor(chequers)[:40 * S])
    return c


def moulding(c, outer, inner, tone, seed, gilt):
    ring = c.mask(doorway(outer), cut=(doorway(inner),))
    c.shadow(ring, 2, 5, 0.7)
    w, h = c.size_of(ring)
    side = np.interp(np.linspace(0, 1, w), (0, 0.15, 0.5, 0.85, 1), (0.35, 0.8, 1.15, 0.8, 0.35))[None, :, None]
    c.lay(ring, stone(w, h, tone, seed) * side)
    c.carve(ring, 7, 0.65)
    if gilt:
        c.metal(c.mask(doorway(outer), cut=(doorway(outer - 2.4),)), GOLD, down=1)
        r = HALF + outer - 9
        for k in range(1, 30):
            a = math.pi * k / 30
            c.stud(*at(-r * math.cos(a), SPRING - r * math.sin(a)), 2.4, GOLD)
        for side in (-1, 1):
            for y in range(SPRING + 18, FOOT, 18):
                c.stud(*at(side * r, y), 2.4, GOLD)


def pillar(c, x, w, foot, seed):
    shaft = c.mask(box(x - w / 2, -4, w, foot + 4))
    c.shadow(shaft, 0, 10, 0.75)
    sw, sh = c.size_of(shaft)
    turn = np.interp(np.linspace(0, 1, sw), (0, 0.25, 0.36, 0.6, 1), (0.4, 1.5, 2.3, 1.0, 0.3))[None, :, None]
    c.lay(shaft, marble(sw, sh, NIGHT, VEIN, seed) * turn)
    for k in range(1, 7):
        groove = c.mask(box(x - w / 2 + k * w / 7 - 1.5, 96, 3, foot - 146))
        c.lay(groove, "000000", 0.45)
        c.carve(groove, 2, 0.6, sunk=True)
    for k in range(7):
        lx = x - w / 2 - 4 + k * (w + 8) / 6
        c.metal(c.mask([at(lx - 6, 94), at(lx - 8, 76), at(lx, 58), at(lx + 8, 76), at(lx + 6, 94)]), GOLD)
    for y, high, by in ((44, 16, 15), (60, 5, 9), (94, 7, 5), (226, 6, 4), (foot - 48, 6, 4), (foot - 32, 12, 8), (foot - 20, 22, 15)):
        c.metal(c.mask(box(x - w / 2 - by, y, w + 2 * by, high)), GOLD)


def stairs(c):
    """Seven steps of pale marble running down towards you, carpeted in crimson."""
    for k in range(7):
        y, y2 = (FOOT - 2 + j * j * 1.15 + j * 7.4 for j in (k, k + 1))
        half, tread = 212 + k * 52, y + (y2 - y) * 0.42
        for top, high, tone in ((y, tread - y, 1.25), (tread, y2 - tread + 1, 0.5)):
            m = c.mask(box(-half, top, half * 2, high))
            if m.getbbox() is None:
                continue
            w, h = c.size_of(m)
            fade = np.interp(np.linspace(0, 1, w), (0, 0.5, 1), (0.25, 1, 0.25))[None, :, None]
            c.lay(m, marble(w, h, "a89b80", "6d5c3a", 240 + k) * fade * tone)
            wide = 62 + k * 13
            runner = c.mask(box(-wide, top, wide * 2, high))
            rw, rh = c.size_of(runner)
            c.lay(runner, rgb("9a1c22" if tone > 1 else "540d12") * (1 + 0.12 * noise(rw, rh, 2 * S, 1.2 * S, 9, 1))[..., None])
            for side in (-1, 1):
                c.lay(c.mask(box(side * (wide - 7) - 2, top, 4, high)), "e0b054" if tone > 1 else "8d6a2c")
        c.lay(c.mask(box(-half, y, half * 2, 1.2)), "fbe3a0", 0.5)
        if k < 6:
            for side in (-1, 1):
                high = 9 + k * 1.6
                c.lay(c.mask(box(side * (150 + k * 31) - 2.4 - k * 0.2, y + 4 - high, 4.8 + k * 0.4, high)), "efe3c8")


def front():
    """Everything standing before the wall, the doorway itself left open."""
    c = Canvas(WALL_W, WALL_H)
    for k, tone in zip(range(5, -1, -1), ("4d4435", "a3967c", "574d3d", "ab9d82", "615644", "b3a78f")):
        moulding(c, 38 + k * 17 + 17, 38 + k * 17 - 4, tone, 250 + k, k % 2 == 0)
    band = c.mask(doorway(38), cut=(doorway(0),))
    c.lay(band, marble(*c.size_of(band), NIGHT, VEIN, 260))
    c.carve(band, 6, 0.6)
    for outer, inner in ((39, 34.5), (5.5, 0)):
        c.metal(c.mask(doorway(outer), cut=(doorway(inner),)), GOLD)
    for i in range(SOCKETS):
        x, y = at(*socket(i))
        c.metal(c.mask(ellipse(x, y, 16 * K, 16 * K)), GOLD, down=1)
        hollow = c.mask(ellipse(x, y, 13.6 * K, 13.6 * K))
        c.lay(hollow, "0a0705")
        c.carve(hollow, 3, 0.7, sunk=True)
    c.img.paste((0, 0, 0, 0), None, c.mask(doorway(0)))
    stairs(c)
    for side in (-1, 1):
        pillar(c, side * 640, 84, 430, 270 + side)
        pillar(c, side * 284, 58, 404, 272 + side)
        pillar(c, side * 478, 92, 440, 274 + side)
    return c


def leaves(out):
    """Both leaves, shut: black lacquer, gold, and one colossal club."""
    w, h = 2 * HALF * K, (FOOT - SPRING + HALF) * K
    c = Canvas(w, h)
    cx, r = w / 2, HALF * K
    def outline(inset):
        q = r - inset
        return [(cx - q, h - inset)] + [(cx - q * math.cos(math.pi * k / ARCH_STEPS), r - q * math.sin(math.pi * k / ARCH_STEPS)) for k in range(ARCH_STEPS + 1)] + [(cx + q, h - inset)]
    whole = c.mask(outline(0))
    pw, ph = c.size_of(whole)
    t = np.linspace(0, 1, ph)[:, None, None]
    c.lay(whole, (rgb("4a3416") * (1 - t) + rgb("120c05") * t) * (1 + 0.16 * noise(pw, ph, 2 * S, 120 * S, 281, 2))[..., None])
    for inset, line in ((7, 3), (14, 1.2)):
        for side in (-1, 1):
            keep = c.mask(rect(cx + 7 if side > 0 else 0, 0, cx - 7, h))
            ring = ImageChops.multiply(c.mask(outline(inset), cut=(outline(inset + line),)), keep)
            c.metal(ring, GOLD, down=1)
            edge = ImageChops.multiply(c.mask(rect(cx + side * (inset + 1) - line / 2, 12 + inset, line, h - 12 - 2 * inset)), whole)
            c.metal(edge, GOLD, down=1)
    for side in (-1, 1):
        for y in range(round(r) + 8, round(h) - 6, 20):
            c.stud(cx + side * (r - 3.6), y, 2.4, GOLD)
        x, y, wide, high = cx + side * 60, h - 64, 78, 44
        panel = c.mask(rect(x - wide / 2, y, wide, high))
        c.carve(panel, 4, 0.7, sunk=True)
        for k in range(-5, 9):
            for way in (-1, 1):
                a = x - way * wide / 2 + way * k * 12
                bar = c.mask([(a, y), (a + 1.4, y), (a + way * 44 + 1.4, y + high), (a + way * 44, y + high)])
                c.lay(ImageChops.multiply(bar, panel), "d9a548", 0.55)
        c.metal(c.mask(rect(x - wide / 2, y, wide, high), cut=(rect(x - wide / 2 + 2.6, y + 2.6, wide - 5.2, high - 5.2),)), GOLD)
    size, top = 164, 44
    club = placed(c, emblem(out, "clubs", size), cx - size / 2, top)
    c.shadow(club, 5, 8, 0.9)
    c.lay(club, ("v", GOLD))
    c.carve(club, 7, 0.55)
    inner = placed(c, emblem(out, "clubs", size * 0.66), cx - size * 0.33, top + size * 0.2)
    c.lay(inner, ("v", ((0, "2a1c0a"), (1, "0a0603"))))
    c.carve(inner, 4, 0.7, sunk=True)
    c.metal(placed(c, emblem(out, "clubs", size * 0.5), cx - size * 0.25, top + size * 0.28), GOLD, down=2)
    c.lay(c.mask(rect(cx - 0.8, 0, 1.6, h)), "050301")
    for side in (-1, 1):
        ring = c.mask(ellipse(cx + side * 24, 216, 11, 11), cut=(ellipse(cx + side * 24, 216, 7, 7),))
        c.metal(ring, GOLD, down=2)
        c.stud(cx + side * 24, 205, 5, GOLD)
    c.img.putalpha(ImageChops.multiply(c.img.getchannel("A"), whole))
    return c


def banner(out):
    """A velvet banner hung from above, forked at the foot."""
    c = Canvas(86, 264)
    def cloth(g):
        return [(3 + g, -2), (83 - g, -2), (83 - g, 260 - 2.4 * g), (43, 230 - 1.6 * g), (3 + g, 260 - 2.4 * g)]
    m = c.mask(cloth(0))
    w, h = c.size_of(m)
    folds = np.interp(np.linspace(0, 1, w), (0, 0.15, 0.3, 0.5, 0.65, 0.82, 1), (0.5, 0.8, 1.25, 0.8, 0.7, 1.15, 0.45))[None, :]
    c.lay(m, rgb("7a1219") * (folds + 0.06 * noise(w, h, 1.1 * S, 1.1 * S, 7, 1))[..., None])
    c.metal(c.mask(cloth(0), cut=(cloth(3.4),)), GOLD, down=1)
    c.metal(c.mask(cloth(8), cut=(cloth(9.2),)), GOLD, down=0.5)
    c.metal(placed(c, emblem(out, "clubs", 52), 17, 92), GOLD, down=2)
    crown = Image.open(out + "/duel_crown.png").convert("RGBA").resize((44 * S, 30 * S), Image.Resampling.LANCZOS)
    c.paste(crown, 21, 54)
    font = ImageFont.truetype(__file__.replace("castle_art.py", "fonts/Cinzel.ttf"), 26 * S)
    font.set_variation_by_axes([700])
    numeral = Image.new("L", c.img.size, 0)
    ImageDraw.Draw(numeral).text((43 * S, 186 * S), "IV", font=font, fill=255, anchor="ms")
    c.metal(numeral, GOLD, down=1)
    return c


def brazier():
    """A gilded bowl on a foot. Its fire is lit in the game, from its rim."""
    c = Canvas(56, 60)
    bowl = [(2, 4), (54, 4), (48, 17), (38, 25), (31, 27), (31, 46), (42, 52), (44, 57), (12, 57), (14, 52), (25, 46), (25, 27), (18, 25), (8, 17)]
    c.metal(c.mask(bowl), GOLD, "h", 2)
    c.metal(c.mask(rect(1, 3, 54, 4)), BRASS)
    c.lay(c.mask(ellipse(28, 4, 25, 3)), "0b0704")
    return c


def chain_link():
    """Two links of a chain, one face on and the next edge on."""
    c = Canvas(44, 16)
    iron = ((0, "d9ccb0"), (0.4, "9b8c74"), (1, "4a4032"))
    c.metal(c.mask(ellipse(11, 8, 10.5, 6.6), cut=(ellipse(11, 8, 7.2, 3.4),)), iron, down=1)
    c.metal(c.mask(ellipse(33, 8, 10, 3.2), cut=(ellipse(33, 8, 6.8, 0.9),)), iron, down=1)
    return c


def rays():
    """Light streaming out from the middle, pale so that the game can colour it."""
    n = 512
    ys, xs = np.mgrid[0:n, 0:n] - (n - 1) / 2
    far, turn = np.hypot(xs, ys) / (n / 2), np.arctan2(ys, xs)
    total, rng = np.zeros((n, n)), np.random.default_rng(6)
    for k in range(30):
        a, w, bright = k / 30 * math.tau + rng.uniform(0, 0.12), rng.uniform(0.02, 0.075), rng.uniform(0.35, 0.75)
        off = np.abs((turn - a + math.pi) % math.tau - math.pi)
        total = np.maximum(total, bright * np.clip((w - off) / 0.012, 0, 1))
    shade = np.clip(total * np.clip(1 - far, 0, 1) * 255, 0, 255).astype(np.uint8)
    img = np.full((n, n, 4), 255, np.uint8)
    img[..., 3] = shade
    return Image.fromarray(img, "RGBA")


def castle(out):
    wall().save(out, "castle_wall.jpg")
    front().save_cut(out, "castle_front")
    leaves(out).save_cut(out, "castle_leaves")
    banner(out).save_cut(out, "castle_banner")
    brazier().save(out, "castle_brazier.png")
    chain_link().save(out, "castle_chain.png")
    rays().save(out + "/castle_rays.png", optimize=True)
