"""
The carpentry of chapter 1's hall, drawn plank by plank: the wall and floor behind the doors, each table's door with its
frame and hanging sign, the bar that shuts a door, and the champion's door with what stands beside it. The finer halls of
the later chapters are taverns_art.py's.

Everything is measured in the game's own units (the screen is 480 high) and drawn at SS pixels a unit, then brought down
to OUT pixels a unit. make_art.py calls hall_doors().
"""
import math
import os

import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

from tavern_kit import save_cut

SS, OUT = 6, 2
HERE = os.path.dirname(os.path.abspath(__file__))
CINZEL = os.path.join(HERE, "fonts", "Cinzel.ttf")

WALL_W, WALL_H, FLOOR_H = 1300, 424, 52
LEAF_W, LEAF_H, FRAME_SIDE, FRAME_TOP = 136, 232, 34, 40
SIGN_W, SIGN_H = 180, 54
CREAM, GILT = (236, 220, 180), (236, 197, 102)
IRON = ((98, 94, 87), (54, 52, 47), (26, 25, 22))
BRASS = ((243, 207, 131), (169, 122, 48), (91, 61, 20))

# each door: its planks, posts, lintel, how crooked the lintel hangs, its sign, and what is painted on it
DOORS = (
    dict(planks=("8a5a30", "7d5029", "94633a"), post="6a4525", lintel="734b29", tilt=-0.35, sign="8a5c33", paint="cards"),
    dict(planks=("6f4a2b", "7a5230", "654226"), post="5d3b1f", lintel="664224", tilt=0.5, sign="7a5230", paint="coins", straps=True),
    dict(planks=("2f5a42", "28503a", "36664b"), post="4f3820", lintel="56401f", tilt=-0.25, sign="6d4f2b", paint="mugs", straps=True,
         stable=True),
    dict(planks=("5c2620", "6a2d25", "52211c"), post="4a2417", lintel="5a2c1c", tilt=0, sign="6b2f24", paint="trophy", straps=True,
         brass=True),
)


def rnd(i):
    """The same scattered number between 0 and 1 for the same i, every time."""
    s = math.sin(i * 127.1 + 11.7) * 43758.5453
    return s - math.floor(s)


def rgb(code):
    return tuple(int(code[i:i + 2], 16) for i in (0, 2, 4))


def px(v):
    return int(round(v * SS))


def clear(w, h):
    return Image.new("RGBA", (px(w), px(h)), (0, 0, 0, 0))


def save(img, out, name):
    small(img).save(os.path.join(out, name), **({"quality": 90} if name.endswith(".jpg") else {"optimize": True}))


def wood(w, h, base, seed, upright=False, fine=1):
    """A plank: its grain wandering along it, light on one edge and shadow on the other. A finer grain has more, thinner lines."""
    img = Image.new("RGB", (px(w), px(h)), rgb(base))
    d = ImageDraw.Draw(img, "RGBA")
    across, along = (w, h) if upright else (h, w)
    for i in range(int(across * fine / 3)):
        shade = (255, 200, 130) if rnd(i + seed) > 0.5 else (0, 0, 0)
        a, bend, back = rnd(i * 7 + seed) * across, 4 * rnd(i), 5 * rnd(i + 3)
        line = []
        for k in range(25):
            t = k / 24
            off = a + 3 * (1 - t) ** 2 * t * bend - 3 * (1 - t) * t * t * back + t ** 3 * 2
            line.append((px(off), px(t * along)) if upright else (px(t * along), px(off)))
        d.line(line, fill=shade + (int(255 * (0.05 + 0.1 * rnd(i * 3 + seed))),), width=max(1, px((0.6 + 1.4 * rnd(i + seed * 2)) / fine)))
    light, dark, edge = (255, 217, 160, 31), (0, 0, 0, 119), 2.5 / fine
    if upright:
        d.rectangle([0, 0, px(edge * 0.8), px(h)], fill=light)
        d.rectangle([px(w - edge), 0, px(w), px(h)], fill=dark)
    else:
        d.rectangle([0, 0, px(w), px(edge * 0.8)], fill=light)
        d.rectangle([0, px(h - edge), px(w), px(h)], fill=dark)
    return img.convert("RGBA")


def lay(img, part, x, y, turn=0):
    """Lays a part on a picture with its top left at x, y, turned about its middle."""
    if turn:
        grown = Image.new("RGBA", (part.width + px(40), part.height + px(40)), (0, 0, 0, 0))
        grown.paste(part, (px(20), px(20)))
        part, x, y = grown.rotate(turn, Image.Resampling.BICUBIC), x - 20, y - 20
    if img.mode == "RGB":
        img.paste(part, (px(x), px(y)), part)
    else:
        whole = Image.new("RGBA", img.size, (0, 0, 0, 0))
        whole.paste(part, (px(x), px(y)))
        img.alpha_composite(whole)


def shape(img, kind, box, fill, **more):
    """Draws a see-through shape over a picture, which ImageDraw alone would cut into it instead."""
    over = Image.new("RGBA", img.size, (0, 0, 0, 0))
    spots = [tuple(px(v) for v in p) for p in box] if isinstance(box[0], tuple) else [px(v) for v in box]
    getattr(ImageDraw.Draw(over), kind)(spots, fill=fill, **{k: px(v) if k == "width" else v for k, v in more.items()})
    img.paste(Image.alpha_composite(img.convert("RGBA"), over).convert(img.mode))


def disc(img, x, y, r, fill):
    shape(img, "ellipse", [x - r, y - r, x + r, y + r], fill)


def nail(img, x, y, r=3.4):
    disc(img, x + 1, y + 1.6, r, (0, 0, 0, 136))
    disc(img, x, y, r, (75, 74, 72, 255))
    disc(img, x - r * 0.3, y - r * 0.35, r * 0.35, (165, 162, 155, 255))


def polished(w, h, metal, upright=True):
    """A bar of metal, bright along its top."""
    t = np.linspace(0, 1, px(h) if upright else px(w))
    bands = np.stack([np.interp(t, (0, 0.45, 1), [m[c] for m in metal]) for c in range(3)], -1)
    grid = np.repeat(bands[:, None], px(w), 1) if upright else np.repeat(bands[None], px(h), 0)
    return Image.fromarray(grid.astype(np.uint8), "RGB").convert("RGBA")


def strap(img, x, y, length, thick, metal, leftwards, nails, nail_size=2.6):
    """A hinge strap from the door's edge, ending in a point."""
    way = -1 if leftwards else 1
    lie = [(x, y), (x + way * length * 0.84, y + 1), (x + way * length, y + thick / 2), (x + way * length * 0.84, y + thick - 1), (x, y + thick)]
    shape(img, "polygon", [(a, b + 3) for a, b in lie], (0, 0, 0, 136))
    mask = Image.new("L", img.size, 0)
    ImageDraw.Draw(mask).polygon([(px(a), px(b)) for a, b in lie], fill=255)
    whole = Image.new("RGBA", img.size, (0, 0, 0, 0))
    whole.paste(polished(length, thick, metal), (px(min(x, x + way * length)), px(y)))
    whole.putalpha(ImageChops.multiply(whole.getchannel("A"), mask))
    img.alpha_composite(whole)
    for along in nails:
        nail(img, x + way * along, y + thick / 2, nail_size)


def ring_handle(img, x, y, r, bright):
    for width, colour in ((r / 2, (21, 19, 15, 255)), (r * 0.28, bright)):
        over = Image.new("RGBA", img.size, (0, 0, 0, 0))
        reach = r + width / 2
        ImageDraw.Draw(over).ellipse([px(x - reach), px(y - reach), px(x + reach), px(y + reach)], outline=colour, width=px(width))
        img.alpha_composite(over)
    nail(img, x, y - r, r * 0.45)


# ---- what is painted on the doors, on a 240 square ----

class Paint:
    """A picture painted in one coat after another, some of them scratched back out."""

    def __init__(self, scale=2):
        self.s = scale
        self.img = Image.new("RGBA", (240 * scale, 240 * scale), (0, 0, 0, 0))

    def coat(self, colour, draw, scratch=False):
        mask = Image.new("L", self.img.size, 0)
        draw(ImageDraw.Draw(mask), self.s)
        if scratch:
            self.img.putalpha(ImageChops.subtract(self.img.getchannel("A"), mask))
        else:
            self.img.paste(colour + (255,), (0, 0), mask)

    def worn(self, seed):
        """Rubbed away along the grain."""
        mask = Image.new("L", self.img.size, 0)
        s = self.s
        for i in range(90):
            one = Image.new("L", self.img.size, 0)
            x, y = rnd(i + 3 + seed) * 240, rnd(i + 8 + seed) * 240
            ImageDraw.Draw(one).rectangle([x * s, y * s, (x + 1.5 + 2.5 * rnd(i + 1)) * s, (y + 8 + 44 * rnd(i + 5)) * s],
                                          fill=int(255 * (0.12 + 0.5 * rnd(i + seed))))
            mask = ImageChops.add(mask, one)
        self.img.putalpha(ImageChops.subtract(self.img.getchannel("A"), mask))
        return self.img


def turned(points, x, y, angle):
    c, s = math.cos(angle), math.sin(angle)
    return [(x + a * c - b * s, y + a * s + b * c) for a, b in points]


def scaled(points, s):
    return [(a * s, b * s) for a, b in points]


def bezier(a, b, c, d, steps=20):
    return [tuple((1 - t) ** 3 * a[k] + 3 * (1 - t) ** 2 * t * b[k] + 3 * (1 - t) * t * t * c[k] + t ** 3 * d[k] for k in (0, 1))
            for t in (i / steps for i in range(steps + 1))]


def painted_cards(p, out):
    card = [(-34, -50), (34, -50), (34, 50), (-34, 50)]
    for angle, shift in ((-0.38, -34), (0, 0), (0.38, 34)):
        at = turned(card, 120 + shift, 132 + abs(shift) * 0.25, angle)
        p.coat(CREAM, lambda d, s: d.polygon(scaled(at, s), fill=255))
        p.coat(CREAM, lambda d, s: d.line(scaled(at + at[:2], s), fill=255, width=5 * s, joint="curve"), scratch=True)
    emblem = Image.open(os.path.join(out, "emblem_spades.png")).convert("RGBA").getchannel("A").resize((44 * p.s, 44 * p.s))
    whole = Image.new("L", p.img.size, 0)
    whole.paste(emblem, (98 * p.s, 110 * p.s))
    p.img.putalpha(ImageChops.subtract(p.img.getchannel("A"), whole))


def painted_coins(p, _):
    for x, count in ((78, 3), (142, 5)):
        for i in range(count):
            y = 186 - i * 19
            for colour, dy, rx, ry in (((226, 180, 88), 0, 34, 13), ((168, 122, 44), 5, 34, 13), ((226, 180, 88), 0, 32, 11)):
                p.coat(colour, lambda d, s: d.ellipse([(x - rx) * s, (y + dy - ry) * s, (x + rx) * s, (y + dy + ry) * s], fill=255))
    font = ImageFont.truetype(CINZEL, 46 * p.s)
    font.set_variation_by_axes([800])
    p.coat(CREAM, lambda d, s: d.text((82 * s, 104 * s), "x2", font=font, fill=255, anchor="ms"))


def painted_mugs(p, _):
    for side in (-1, 1):
        def at(points):
            return [(120 + side * (42 + a * math.cos(-0.2) - b * math.sin(-0.2)), 140 + a * math.sin(-0.2) + b * math.cos(-0.2)) for a, b in points]
        body = at([(-26, -30), (26, -30), (26, 40), (-26, 40)])
        handle = at([(30 + 17 * math.cos(t / 10), 4 + 17 * math.sin(t / 10)) for t in range(-14, 15)])
        p.coat(CREAM, lambda d, s: d.polygon(scaled(body, s), fill=255))
        p.coat(CREAM, lambda d, s: d.line(scaled(handle, s), fill=255, width=9 * s, joint="curve"))
        for x, y, r in ((-20, -34, 13), (-4, -42, 15), (14, -36, 14)):
            (cx, cy), = at([(x, y)])
            p.coat(CREAM, lambda d, s: d.ellipse([(cx - r) * s, (cy - r) * s, (cx + r) * s, (cy + r) * s], fill=255))
        for x in (-13, 3, 16):
            slot = at([(x, -14), (x + 4, -14), (x + 4, 28), (x, 28)])
            p.coat(CREAM, lambda d, s: d.polygon(scaled(slot, s), fill=255), scratch=True)
    for a in (-0.5, 0, 0.5):
        ray = [(120 + math.sin(a) * 52, 76 - math.cos(a) * 14), (120 + math.sin(a) * 82, 64 - math.cos(a) * 34)]
        p.coat(CREAM, lambda d, s: d.line(scaled(ray, s), fill=255, width=6 * s))


def painted_trophy(p, _):
    for x in (76, 164):
        p.coat(GILT, lambda d, s: d.ellipse([(x - 30) * s, 59 * s, (x + 30) * s, 125 * s], outline=255, width=11 * s))
    bowl = [(72, 58), (168, 58)] + bezier((168, 58), (168, 116), (152, 140), (128, 148)) + [(128, 172), (112, 172)] \
        + bezier((112, 148), (88, 140), (72, 116), (72, 58))
    p.coat(GILT, lambda d, s: d.polygon(scaled(bowl, s), fill=255))
    for x, y, w, h in ((94, 172, 52, 12), (80, 188, 80, 18), (64, 48, 112, 12)):
        p.coat(GILT, lambda d, s: d.rectangle([x * s, y * s, (x + w) * s, (y + h) * s], fill=255))


PAINTED = dict(cards=painted_cards, coins=painted_coins, mugs=painted_mugs, trophy=painted_trophy)


def painted_on(leaf, picture, x, y, size):
    picture = picture.resize((px(size), px(size)), Image.Resampling.LANCZOS)
    shadow = Image.new("RGBA", picture.size, (0, 0, 0, 0))
    shadow.putalpha(picture.getchannel("A").filter(ImageFilter.GaussianBlur(px(1.5))).point(lambda a: int(a * 0.55)))
    lay(leaf, shadow, x, y)
    lay(leaf, picture, x, y)


def door_leaf(door, i, out):
    img, planks = clear(LEAF_W, LEAF_H), 6
    each = LEAF_W / planks
    for k in range(planks):
        lay(img, wood(each, LEAF_H, door["planks"][k % 3], i * 40 + k * 7, True), k * each, 0)
        shape(img, "rectangle", [k * each - 0.8, 0, k * each + 0.8, LEAF_H], (15, 7, 3, 255))
    if door.get("stable"):
        shape(img, "rectangle", [0, 142, LEAF_W, 146], (12, 6, 3, 255))
        lay(img, wood(LEAF_W, 9, "24483a", 4), 0, 146)
    metal = BRASS if door.get("brass") else IRON
    for y in (14, LEAF_H - 30) + ((120,) if door.get("straps") else ()):
        strap(img, 0, y, 56, 13, metal, False, (10, 32))
        strap(img, LEAF_W, y, 56, 13, metal, True, (10, 32))
    if door.get("brass"):
        for y in range(6, LEAF_H, 17):
            for x in (5, LEAF_W - 5):
                disc(img, x, y, 2.6, (226, 180, 88, 255))
    picture = Paint()
    PAINTED[door["paint"]](picture, out)
    painted_on(img, picture.worn(i * 9 + 2), LEAF_W / 2 - 47, 42, 94)
    ring_handle(img, LEAF_W - 15, 150, 9, (226, 180, 88, 255) if door.get("brass") else (139, 134, 123, 255))
    return img


def door_frame(door, i):
    """Two posts and a lintel, the doorway between them cut out. Sockets for the seals are pressed into the lintel in the game."""
    w, h, cx = LEAF_W + 2 * FRAME_SIDE, LEAF_H + FRAME_TOP, LEAF_W / 2 + FRAME_SIDE
    img = clear(w, h)
    shape(img, "rectangle", [6, 0, w - 6, h], (0, 0, 0, 170))
    for k, x in enumerate((FRAME_SIDE - 24, FRAME_SIDE + LEAF_W)):
        lay(img, wood(24, h - FRAME_TOP + 4, door["post"], k * 2 - 1 + i * 5 + 30, True), x, FRAME_TOP - 4)
    ImageDraw.Draw(img).rectangle([px(FRAME_SIDE), px(FRAME_TOP), px(FRAME_SIDE + LEAF_W), px(h)], fill=(0, 0, 0, 0))
    lintel = wood(w, 34, door["lintel"], i + 50)
    if door.get("brass"):
        shape(lintel, "rectangle", [3, 3, w - 3, 31], None, outline=(217, 165, 72, 255), width=2)
    for x in (cx - LEAF_W / 2 - 25, cx + LEAF_W / 2 + 25):
        nail(lintel, x, 17)
    lay(img, lintel, 0, 4, door["tilt"])
    return img


def door_sign(door, i):
    img = clear(SIGN_W, SIGN_H)
    lay(img, wood(172, 46, door["sign"], i + 15), 4, 4)
    edge, width = ((226, 180, 88, 255), 2.5) if door.get("brass") else ((43, 24, 11, 255), 1.5)
    shape(img, "rectangle", [5, 5, 175, 49], None, outline=edge, width=width)
    for x in (14, 166):
        nail(img, x, 13, 2.6)
    return img


def sheet(parts):
    """Pictures of one size side by side."""
    w, h = parts[0].size
    img = Image.new("RGBA", (w * len(parts), h), (0, 0, 0, 0))
    for i, part in enumerate(parts):
        img.paste(part, (i * w, 0))
    return img


def wall():
    """Planks between posts and beams, over floorboards running towards you. Wider than any phone, and centred."""
    img = Image.new("RGB", (px(WALL_W), px(WALL_H)), (27, 16, 8))
    base, middle, x, k = WALL_H - FLOOR_H, WALL_W / 2, 0.0, 0
    while x < WALL_W:
        w = 36 + 18 * rnd(k + 500)
        plank = wood(w, base, ("4e331e", "583a22", "472e1b", "523620")[k % 4], k * 13 + 200, True)
        if k % 2:
            knot = 60 + 250 * rnd(k + 900)
            shape(plank, "ellipse", [w / 2 - 5, knot - 8, w / 2 + 5, knot + 8], (30, 18, 10, 150), outline=(24, 14, 8, 220), width=1.5)
        lay(img, plank, x, 0)
        x, k = x + w, k + 1
    d = ImageDraw.Draw(img)
    for i in range(-18, 18):
        top, bottom = middle + i * 52, middle + i * 96
        board = [(px(top), px(base)), (px(top + 52), px(base)), (px(bottom + 96), px(WALL_H)), (px(bottom), px(WALL_H))]
        d.polygon(board, fill=rgb(("5d3b20", "553419", "694325")[int(rnd(i + 40) * 3)]))
        d.line(board + board[:1], fill=(28, 15, 6), width=px(2))
    fade = np.interp(np.arange(px(FLOOR_H)) / px(FLOOR_H), (0, 0.35), (0.33, 1))[:, None, None]
    floor = np.asarray(img.crop((0, px(base), img.width, img.height)), float) * fade
    img.paste(Image.fromarray(floor.astype(np.uint8), "RGB"), (0, px(base)))
    lay(img, wood(WALL_W, 12, "3b2412", 3), 0, base - 10)
    lay(img, wood(WALL_W, 20, "432a15", 5), 0, 0)
    for off in (-632, -502, -220, 194, 476, 606):
        lay(img, wood(26, base, "4a2e17", off + 520, True), middle + off - 13, 0)
        if abs(off) < 300:
            for side in (-1, 1):
                lay(img, wood(12, 52, "3f2612", off + side, True), middle + off - 6 - side * 18, 12, -side * 45)
    return img


def bar():
    img = clear(322, 50)
    lay(img, wood(310, 34, "8a5a30", 21), 6, 8)
    shape(img, "rectangle", [6, 8, 316, 42], None, outline=(34, 19, 10, 255), width=1.5)
    for x in (20, 302):
        for y in (17, 33):
            nail(img, x, y, 3)
    return img


CHAMPION_W, CHAMPION_H, CHAMPION_SIDE, CHAMPION_TOP = 208, 282, 56, 50


def champions_leaves(out):
    """Both leaves of the champion's door, shut, with a spade somebody painted by hand across them."""
    img, planks = clear(CHAMPION_W, CHAMPION_H), 8
    each = CHAMPION_W / planks
    for k in range(planks):
        lay(img, wood(each, CHAMPION_H, ("7a4c27", "6d4221", "845530", "734725")[k % 4], k * 11 + 1, True), k * each, 0)
        shape(img, "rectangle", [k * each - 1, 0, k * each + 1, CHAMPION_H], (20, 10, 4, 255))
    emblem = Image.open(os.path.join(out, "emblem_spades.png")).convert("RGBA").getchannel("A").resize((480, 480), Image.Resampling.LANCZOS)
    spade = Paint()
    spade.img = Image.new("RGBA", (480, 480), (44, 138, 87, 0))
    spade.img.putalpha(emblem.point(lambda a: int(a * 0.92)))
    painted_on(img, spade.worn(0), CHAMPION_W / 2 - 66, 50, 132)
    for y in (26, CHAMPION_H - 48):
        strap(img, 0, y, 92, 17, IRON, False, (14, 42, 70), 3.4)
        strap(img, CHAMPION_W, y, 92, 17, IRON, True, (14, 42, 70), 3.4)
    for side in (-1, 1):
        ring_handle(img, CHAMPION_W / 2 + side * 20, 203, 12, (139, 134, 123, 255))
    return img


def champions_frame():
    w, h = CHAMPION_W + 2 * CHAMPION_SIDE, CHAMPION_H + CHAMPION_TOP
    img = clear(w, h)
    shape(img, "rectangle", [10, 4, w - 10, h], (0, 0, 0, 170))
    for k, x in enumerate((CHAMPION_SIDE - 38, CHAMPION_SIDE + CHAMPION_W)):
        lay(img, wood(38, CHAMPION_H + 4, "5a381c", k * 2 + 29, True), x, CHAMPION_TOP - 4)
    ImageDraw.Draw(img).rectangle([px(CHAMPION_SIDE), px(CHAMPION_TOP), px(CHAMPION_SIDE + CHAMPION_W), px(h)], fill=(0, 0, 0, 0))
    lintel = wood(CHAMPION_W + 108, 42, "65401f", 77)
    for x in (12, CHAMPION_W + 96):
        for y in (10, 32):
            nail(lintel, x, y, 4.2)
    lay(img, lintel, CHAMPION_SIDE - 54, 8, 0.45)
    return img


def socket():
    """The dark hollow a seal is pressed into, light catching its lower edge."""
    img = clear(32, 32)
    disc(img, 16, 16, 14, (28, 15, 7, 255))
    shape(img, "arc", [2, 2, 30, 30], (156, 106, 56, 255), start=17, end=166, width=1.6)
    return img


def barrel(img, x, y, w, h):
    bulge, ys = w * 0.09, np.linspace(0, 1, 30)
    side = [(x + w - bulge + 2 * bulge * 2 * (t - t * t) * 1.8, y + t * h) for t in ys]
    other = [(2 * x + w - a, b) for a, b in reversed(side)]
    mask = Image.new("L", img.size, 0)
    ImageDraw.Draw(mask).polygon([(px(a), px(b)) for a, b in side + other], fill=255)
    body = clear(img.width / SS, img.height / SS)
    round_wood = ((42, 23, 10), (154, 100, 51), (109, 66, 31), (29, 16, 7))
    t = np.linspace(0, 1, px(w + 2 * bulge))
    bands = np.stack([np.interp(t, (0, 0.35, 0.6, 1), [m[c] for m in round_wood]) for c in range(3)], -1)
    body.paste(Image.fromarray(np.repeat(bands[None], px(h), 0).astype(np.uint8), "RGB"), (px(x - bulge), px(y)))
    for i in range(1, 7):
        shape(body, "rectangle", [x + i * w / 7, y, x + i * w / 7 + 1.5, y + h], (0, 0, 0, 102))
    hoop = np.stack([np.interp(t, (0, 0.35, 1), v) for v in ((21, 119, 18), (19, 115, 16), (15, 106, 13))], -1)
    for at in (0.1, 0.27, 0.68, 0.86):
        body.paste(Image.fromarray(np.repeat(hoop[None], px(h * 0.055), 0).astype(np.uint8), "RGB"), (px(x - bulge), px(y + h * at)))
    body.putalpha(ImageChops.multiply(body.getchannel("A"), mask))
    img.alpha_composite(body)
    shape(img, "ellipse", [x + bulge, y - 5, x + w - bulge, y + 5], (123, 77, 38, 255), outline=(44, 24, 9, 255), width=1.5)


def mug(img, x, y, size):
    shape(img, "arc", [x + 6 * size, y - 17 * size, x + 20 * size, y - 3 * size], (141, 138, 132, 255), start=-85, end=85, width=3 * size)
    t = np.linspace(0, 1, px(22 * size))
    pewter = np.stack([np.interp(t, (0, 0.35, 1), v) for v in ((85, 210, 98), (82, 207, 94), (76, 199, 87))], -1)
    img.paste(Image.fromarray(np.repeat(pewter[None], px(21 * size), 0).astype(np.uint8), "RGB"), (px(x - 11 * size), px(y - 21 * size)))
    for i in range(-2, 3):
        disc(img, x + i * 5 * size, y - 22 * size, 4.4 * size, (243, 234, 210, 255))


def candle(img, x, y, h):
    shape(img, "rectangle", [x - 3.5, y - h, x + 3.5, y], (233, 220, 192, 255))
    shape(img, "rectangle", [x - 2.5, y - h, x - 0.9, y], (255, 255, 255, 119))


def barrels():
    """Barrels to the left of the champion's door, with a mug and a candle. The flame is lit in the game."""
    img = clear(180, 170)
    barrel(img, 10, 82, 72, 84)
    barrel(img, 88, 76, 78, 92)
    mug(img, 120, 75, 1)
    candle(img, 146, 76, 15)
    return img


def corner_table():
    img = clear(220, 100)
    disc_at = [6, 86, 214, 98]
    shape(img, "ellipse", disc_at, (0, 0, 0, 119))
    for x, seed in ((24, 4), (180, 6)):
        lay(img, wood(14, 62, "4a2d15", seed, True), x, 30)
    lay(img, wood(206, 16, "80522b", 9), 6, 24)
    mug(img, 146, 24, 1.1)
    candle(img, 180, 24, 18)
    return img


def rug():
    img = clear(290, FLOOR_H)
    shape(img, "polygon", [(53, 3), (237, 3), (285, FLOOR_H), (5, FLOOR_H)], (116, 24, 27, 255))
    for side in (-1, 1):
        shape(img, "polygon", [(145 + side * 82, 3), (145 + side * 86, 3), (145 + side * 131, FLOOR_H), (145 + side * 126, FLOOR_H)],
              (196, 149, 63, 255))
    return img


def lantern():
    """An iron lantern hung from its top, its panes left out for the light behind them."""
    img = clear(44, 102)
    iron = (36, 33, 27, 255)
    shape(img, "rectangle", [21, 0, 23, 26], (43, 40, 34, 255))
    shape(img, "polygon", [(13, 24), (31, 24), (41, 38), (3, 38)], iron)
    shape(img, "polygon", [(14, 25), (18, 25), (10, 37), (5, 37)], (70, 64, 52, 255))
    shape(img, "rectangle", [3, 80, 41, 87], iron)
    shape(img, "rectangle", [3, 80, 41, 81.5], (78, 71, 57, 255))
    for x in (7, 20.5, 34):
        shape(img, "rectangle", [x, 38, x + 3, 80], iron)
    shape(img, "rectangle", [19, 66, 25, 80], (233, 220, 192, 255))
    return img


def paper():
    """A scrap of paper to nail to a door."""
    w, h = 116, 40
    t = np.linspace(0, 1, px(h))[:, None, None]
    grain = np.random.default_rng(12).normal(0, 2, (px(h) // 6 + 1, px(w) // 6 + 1)).repeat(6, 0).repeat(6, 1)[:px(h), :px(w), None]
    sheet_of = np.array((246, 236, 210)) * (1 - t) + np.array((223, 207, 166)) * t + grain
    return Image.fromarray(np.clip(np.broadcast_to(sheet_of, (px(h), px(w), 3)), 0, 255).astype(np.uint8), "RGB").convert("RGBA")


# ---- the corridor to the champion's door: everything its walls are made of, on one sheet ----

SHEET_W, SHEET_H, MARGIN = 2048, 1536, 12
# where each piece lies on the sheet: x, y, width, height, as PassageCells has them
CELLS = dict(plaster=(16, 16, 1024, 512), floor=(16, 556, 1024, 512), ceiling=(16, 1096, 1024, 384), rug=(1068, 16, 256, 256),
             panel=(1352, 16, 256, 256), beam=(1636, 16, 256, 256), rail=(1068, 300, 256, 256), staves=(1352, 300, 512, 256),
             shelf=(1068, 584, 428, 370), crown=(1524, 584, 256, 176), iron=(1808, 584, 40, 40), wax=(1876, 584, 40, 40),
             flag=(1808, 652, 40, 40), plain_flag=(1876, 652, 40, 40), leaves=(1068, 982, 416, 516))
FINE = 3


def grained(w, h, base, seed, upright=False):
    """Wood w by h pixels on the sheet."""
    return wood(w / 4, h / 4, base, seed, upright, FINE).resize((w, h), Image.Resampling.LANCZOS)


def boards(w, h, count, bases):
    """Boards laid along the sheet, each with a joint and its nails."""
    img = Image.new("RGBA", (w, h))
    for i in range(count):
        top, high = i * h // count, (i + 1) * h // count - i * h // count
        img.paste(grained(w, high, bases[i % len(bases)], i * 13 + 3), (0, top))
        d, joint = ImageDraw.Draw(img), int(rnd(i + 9) * (w - 124) + 60)
        d.rectangle([joint, top, joint + 3, top + high], fill=(10, 5, 2))
        d.rectangle([0, top, w, top + 3], fill=(10, 5, 2))
        for x in (joint - 14, joint + 18):
            for y in (top + 12, top + high - 12):
                d.ellipse([x - 3, y - 3, x + 3, y + 3], fill=(10, 5, 2))
    return img


def plaster(w, h):
    """Old plaster, blotched and cracked, fallen from the brick in two places."""
    rng = np.random.default_rng(29)
    tone = np.zeros((h, w))
    ys, xs = np.mgrid[0:h, 0:w]
    for _ in range(420):
        x, y, r = rng.uniform(0, w), rng.uniform(0, h), rng.uniform(12, 80)
        for shift in (-w, 0, w):
            tone += rng.choice((-1, 1)) * 0.1 * np.clip(1 - np.hypot(xs - x - shift, ys - y) / r, 0, 1)
    rgb_of = np.array((143, 109, 68)) * (1 + np.clip(tone, -0.4, 0.4))[..., None]
    img = Image.fromarray(np.clip(rgb_of, 0, 255).astype(np.uint8), "RGB").convert("RGBA")
    for x, y, size in ((190, 130, 1.0), (720, 300, 0.8)):
        hole = Image.new("L", (w, h), 0)
        rim = [(x + math.cos(k * 0.449) * (60 + 34 * rnd(k + x)) * size, y + math.sin(k * 0.449) * (40 + 24 * rnd(k + y)) * size) for k in range(14)]
        ImageDraw.Draw(hole).polygon(rim, fill=255)
        brick = Image.new("RGBA", (w, h), (92, 68, 38, 255))
        d = ImageDraw.Draw(brick)
        for row in range(-5, 6):
            for col in range(-4, 5):
                bx, by = x + col * 36 + row % 2 * 18, y + row * 17
                d.rectangle([bx, by, bx + 33, by + 14], fill=rgb(("8c4b2f", "7a3f27", "9a5836")[int(rnd(row * 9 + col) * 3)]))
        img.paste(brick, (0, 0), hole)
        ImageDraw.Draw(img).line(rim + rim[:1], fill=(62, 42, 22), width=3)
    d = ImageDraw.Draw(img)
    for i in range(9):
        x, y = rnd(i + 3) * w, rnd(i + 33) * h * 0.7
        crack = [(x, y)]
        for k in range(9):
            x, y = x + 20 * rnd(i * k + 1) - 8, y + 16 * rnd(i + k * 3)
            crack.append((x, y))
        d.line(crack, fill=(84, 56, 28), width=2)
    return img


def runner(out):
    img = Image.new("RGBA", (256, 256), (140, 27, 32, 255))
    d = ImageDraw.Draw(img)
    for y in range(0, 256, 4):
        d.rectangle([0, y, 255, y + 1], fill=tuple(int(c * (0.9 - 0.1 * rnd(y))) for c in (140, 27, 32)))
    for x, w, colour in ((10, 14, (216, 164, 69)), (232, 14, (216, 164, 69)), (30, 8, (91, 15, 20)), (218, 8, (91, 15, 20))):
        d.rectangle([x, 0, x + w - 1, 255], fill=colour)
    for r, colour in ((65, (216, 164, 69)), (52, (112, 20, 25))):
        d.polygon([(128, 128 - r), (128 + r, 128), (128, 128 + r), (128 - r, 128)], fill=colour)
    for y in (0, 256):
        d.polygon([(128, y - 20), (148, y), (128, y + 20), (108, y)], fill=(185, 129, 47))
    spade = Image.open(os.path.join(out, "emblem_spades.png")).convert("RGBA").resize((52, 52), Image.Resampling.LANCZOS)
    img.alpha_composite(spade, (102, 102))
    return img


def staves(w, h):
    """The side of a barrel laid flat, its hoops with it."""
    img = Image.new("RGBA", (w, h))
    for i in range(14):
        left, right = i * w // 14, (i + 1) * w // 14
        img.paste(grained(right - left, h, ("8a5a2e", "7a4d26", "946336")[i % 3], i + 90, True), (left, 0))
    d = ImageDraw.Draw(img)
    for y in (0.08, 0.29, 0.66, 0.87):
        top = int(y * h)
        for k, colour in enumerate(((96, 92, 84), (74, 71, 65), (52, 50, 45), (36, 34, 30), (24, 23, 20))):
            d.rectangle([0, top + k * 3, w, top + k * 3 + 2], fill=colour)
    return img


def passage_sheet(out):
    flat = dict(iron=(43, 41, 37), wax=(233, 220, 192), flag=(20, 104, 62), plain_flag=(92, 66, 34))
    pieces = {name: Image.new("RGBA", CELLS[name][2:], colour + (255,)) for name, colour in flat.items()}
    pieces.update(plaster=plaster(1024, 512), floor=boards(1024, 512, 8, ("7a4e2a", "6b4222", "875830", "724826")),
                  ceiling=boards(1024, 384, 7, ("4a2e18", "402713", "52341c")), rug=runner(out), panel=grained(256, 256, "7d4d27", 71, True),
                  beam=grained(256, 256, "6b4523", 31, True), rail=grained(256, 256, "5a3519", 47), staves=staves(512, 256))
    for name, source in (("shelf", "tavern_shelf"), ("crown", "duel_crown")):
        pieces[name] = Image.open(os.path.join(out, source + ".png")).convert("RGBA").resize(CELLS[name][2:], Image.Resampling.LANCZOS)
    pieces["leaves"] = small(champions_leaves(out)).resize(CELLS["leaves"][2:], Image.Resampling.LANCZOS)
    sheet_of = np.zeros((SHEET_H, SHEET_W, 4), np.uint8)
    for name, (x, y, w, h) in CELLS.items():
        spread = np.pad(np.asarray(pieces[name]), ((MARGIN, MARGIN), (MARGIN, MARGIN), (0, 0)), mode="edge")
        sheet_of[y - MARGIN:y + h + MARGIN, x - MARGIN:x + w + MARGIN] = spread
    save_cut(Image.fromarray(sheet_of, "RGBA"), out, "passage_ch1")


def small(img):
    return img.resize((img.width * OUT // SS, img.height * OUT // SS), Image.Resampling.LANCZOS)


def room(out):
    """The wall again with the champion's corner of the tavern before it: shelves, barrels, a table, a slate and a rug."""
    img, middle, base = wall(), WALL_W / 2, WALL_H - FLOOR_H
    for name, x, y, w, h in (("tavern_shelf", -468, 121, 214, 185), ("slate", 248, 164, 200, 136)):
        piece = Image.open(os.path.join(out, name + ".png")).convert("RGBA").resize((px(w), px(h)), Image.Resampling.LANCZOS)
        lay(img, piece, middle + x, base - y - h)
    for piece, x, y, h in ((barrels(), -490, -12, 170), (corner_table(), 256, -6, 100), (rug(), -145, -FLOOR_H, FLOOR_H)):
        lay(img, piece, middle + x, base - y - h)
    return img


def hall_doors(out):
    save(wall(), out, "hall_ch1.jpg")
    save(room(out), out, "room_ch1.jpg")
    for name, img in (("door_leaves", sheet([door_leaf(d, i, out) for i, d in enumerate(DOORS)])), ("door_frames", sheet([door_frame(d, i) for i, d in enumerate(DOORS)])),
                      ("door_signs", sheet([door_sign(d, i) for i, d in enumerate(DOORS)])), ("champions_leaves", champions_leaves(out)),
                      ("champions_frame", champions_frame())):
        save_cut(small(img), out, name + "_ch1")
    for name, img in (("door_bar_ch1", bar()), ("lantern_ch1", lantern()), ("seal_socket", socket()), ("door_note", paper())):
        save(img, out, name + ".png")
    passage_sheet(out)
