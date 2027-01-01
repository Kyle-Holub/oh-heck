"""
What the nicer taverns are made of: polished wood, dressed stone, marble and metal, and the means to carve, inlay and
light them. A Canvas is measured in the game's units with y running down, and drawn at S pixels a unit.
"""
import math
import os

import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageFilter

S, OUT = 4, 2

BRASS = ((0, "fbe3a0"), (0.35, "d9a548"), (0.6, "8f6426"), (1, "d3a24a"))
GOLD = ((0, "fff3c8"), (0.3, "eabd5f"), (0.5, "9d6d28"), (0.54, "f6d98d"), (0.8, "b07c34"), (1, "6f4b1c"))
IRON = ((0, "8b8c90"), (0.35, "55575c"), (0.7, "2b2c30"), (1, "46484d"))


def rgb(code):
    return np.array([int(code[i:i + 2], 16) for i in (0, 2, 4)], float)


def ramp(t, stops):
    """The colours of a gradient at each of t, from stops of (place, colour)."""
    places = [p for p, _ in stops]
    return np.stack([np.interp(t, places, [rgb(c)[k] for _, c in stops]) for k in range(3)], -1)


def noise(w, h, across, down, seed, octaves=3):
    """Smooth scattered noise from -1 to 1, its first lumps across by down pixels."""
    rng, total, weight = np.random.default_rng(seed), np.zeros((h, w)), 0
    for k in range(octaves):
        cols, rows = max(2, int(w / across * 2 ** k) + 2), max(2, int(h / down * 2 ** k) + 2)
        lumps = Image.fromarray(rng.uniform(-1, 1, (rows, cols)).astype(np.float32), "F")
        total += np.asarray(lumps.resize((w, h), Image.Resampling.BICUBIC)) / 2 ** k
        weight += 1 / 2 ** k
    return total / weight


def timber(w, h, dark, light, seed, upright=True, figure=1.0):
    """Polished wood, w by h pixels: fine grain bending round its figure."""
    a, b = (w, h) if upright else (h, w)
    xs = np.arange(a)[None, :] / S
    bend = noise(a, b, 60 * S, 120 * S, seed, 2) * 9 * figure
    rings = np.sin((xs + bend) * 1.1 + noise(a, b, 30 * S, 200 * S, seed + 1, 2) * 3) * 0.5 + 0.5
    fibre = noise(a, b, 1.3 * S, 60 * S, seed + 2, 2)
    t = np.clip(0.18 + 0.55 * rings ** 1.6 + 0.2 * fibre + 0.25 * noise(a, b, 50 * S, 90 * S, seed + 3, 2), 0, 1)[..., None]
    out = rgb(dark) * (1 - t) + rgb(light) * t
    return out if upright else np.swapaxes(out, 0, 1)


def stone(w, h, base, seed, rough=1.0):
    """The face of dressed stone: mottled, pitted and a little streaked."""
    tone = 0.16 * noise(w, h, 50 * S, 50 * S, seed, 3) + 0.10 * noise(w, h, 7 * S, 7 * S, seed + 1, 3) + 0.05 * noise(w, h, 1.2 * S, 1.2 * S, seed + 2, 1)
    warm = noise(w, h, 90 * S, 70 * S, seed + 3, 2)[..., None] * np.array((5, 1, -5))
    return np.clip(rgb(base) * (1 + rough * tone)[..., None] + warm, 0, 255)


def marble(w, h, base, vein, seed):
    """Polished marble, its veins wandering on a slant."""
    ys, xs = np.mgrid[0:h, 0:w] / S
    drift = noise(w, h, 46 * S, 46 * S, seed, 4) * 26
    line = 1 - np.abs(np.sin((xs * 0.7 + ys + drift) * 0.07))
    thin = 1 - np.abs(np.sin((xs - ys * 0.5 + drift * 1.4) * 0.13))
    t = np.clip(line ** 14 * 0.8 + thin ** 22 * 0.45 + 0.12 * noise(w, h, 60 * S, 60 * S, seed + 5, 2), 0, 1)[..., None]
    return rgb(base) * (1 - t) + rgb(vein) * t


class Canvas:

    def __init__(self, w, h, colour=None):
        self.w, self.h = w, h
        self.img = Image.new("RGBA", (round(w * S), round(h * S)), (0, 0, 0, 0) if colour is None else tuple(int(c) for c in rgb(colour)) + (255,))

    def mask(self, *paths, cut=(), line=0):
        """Where the paths lie, less those cut out of them; or only their outline, line units thick."""
        m = Image.new("L", self.img.size, 0)
        d = ImageDraw.Draw(m)
        for path, fill in [(p, 255) for p in paths] + [(p, 0) for p in cut]:
            points = [(x * S, y * S) for x, y in path]
            if line:
                d.line(points + points[:2], fill=255, width=max(1, round(line * S)), joint="curve")
            else:
                d.polygon(points, fill=fill)
        return m

    def lay(self, mask, paint, alpha=1.0):
        """Covers what a mask shows with a colour, an (h, w, 3) picture, or ("v" or "h", stops) shaded over the mask's own box."""
        box = mask.getbbox()
        if box is None:
            return mask
        w, h = box[2] - box[0], box[3] - box[1]
        if isinstance(paint, str):
            part = Image.new("RGB", (w, h), tuple(int(c) for c in rgb(paint)))
        elif isinstance(paint, tuple):
            way, stops = paint
            t = np.linspace(0, 1, h if way == "v" else w)
            row = ramp(t, stops)
            full = np.repeat(row[:, None], w, 1) if way == "v" else np.repeat(row[None], h, 0)
            part = Image.fromarray(full.astype(np.uint8), "RGB")
        else:
            part = Image.fromarray(np.clip(paint[:h, :w], 0, 255).astype(np.uint8), "RGB")
        cover = mask.crop(box)
        if alpha < 1:
            cover = cover.point(lambda a: int(a * alpha))
        over = part.convert("RGBA")
        over.putalpha(cover)
        self.img.alpha_composite(over, box[:2])
        return mask

    def size_of(self, mask):
        box = mask.getbbox()
        return box[2] - box[0], box[3] - box[1]

    def shadow(self, mask, down=3, soft=4, alpha=0.6):
        """What a thing shaped like the mask casts on whatever is there already."""
        cast = ImageChops.offset(mask, 0, round(down * S)).filter(ImageFilter.GaussianBlur(soft * S))
        self.lay(cast, "000000", alpha)

    def carve(self, mask, round_over=2.0, strength=0.5, sunk=False):
        """Rounds the edges of what the mask shows, lit from above and the left; sunk turns it into a hollow."""
        box = mask.getbbox()
        if box is None:
            return
        m = np.asarray(mask.filter(ImageFilter.GaussianBlur(round_over * S / 2)).crop(box), float) / 255
        gy, gx = np.gradient(m)
        slope = (gy * 1.0 + gx * 0.6) * round_over * S * (-1 if sunk else 1)
        inside = np.asarray(mask.crop(box), float) / 255
        for sign, colour in ((1, 255), (-1, 0)):
            a = np.clip(slope * sign * strength * 2, 0, 0.85) * inside
            over = np.zeros(m.shape + (4,), np.uint8)
            over[..., :3] = colour if colour == 0 else (255, 236, 200)
            over[..., 3] = (a * 255 * (1 if colour == 0 else 0.6)).astype(np.uint8)
            self.img.alpha_composite(Image.fromarray(over, "RGBA"), box[:2])

    def metal(self, mask, stops=BRASS, way="v", down=1.5):
        """A piece of metal standing a little proud."""
        self.shadow(mask, down, down, 0.6)
        self.lay(mask, (way, stops))
        self.carve(mask, 1.2, 0.5)

    def stud(self, x, y, r, stops=BRASS):
        m = self.mask(ellipse(x, y, r, r))
        self.shadow(m, r * 0.5, r * 0.3, 0.7)
        self.lay(m, ("v", stops))
        self.lay(self.mask(ellipse(x - r * 0.3, y - r * 0.35, r * 0.35, r * 0.35)), "ffffff", 0.75)

    def paste(self, other, x, y):
        self.img.alpha_composite(other.img if isinstance(other, Canvas) else other, (round(x * S), round(y * S)))

    def shade(self, t, colour="000000"):
        """Darkens (or tints) the picture by t, a number or an (h, w) array of them, keeping what is see-through so."""
        a = np.asarray(self.img, float).copy()
        t = np.broadcast_to(t, a.shape[:2])[..., None]
        a[..., :3] = a[..., :3] * (1 - t) + rgb(colour) * t
        self.img = Image.fromarray(a.astype(np.uint8), "RGBA")

    def small(self):
        return self.img.resize((self.img.width * OUT // S, self.img.height * OUT // S), Image.Resampling.LANCZOS)

    def save(self, out, name):
        if name.endswith(".jpg"):
            self.small().convert("RGB").save(os.path.join(out, name), quality=88)
        else:
            self.small().save(os.path.join(out, name), optimize=True)

    def save_cut(self, out, name):
        save_cut(self.small(), out, name)


def rect(x, y, w, h):
    return [(x, y), (x + w, y), (x + w, y + h), (x, y + h)]


def ellipse(x, y, rx, ry, steps=48):
    return [(x + rx * math.cos(math.tau * k / steps), y + ry * math.sin(math.tau * k / steps)) for k in range(steps)]


def round_arch(cx, base, half, spring, steps=40):
    """A doorway with a half-circle top: y runs down, so spring is above base and so less."""
    return [(cx - half, base)] + [(cx - half * math.cos(math.pi * k / steps), spring - half * math.sin(math.pi * k / steps)) for k in range(steps + 1)] \
        + [(cx + half, base)]


def pointed_arch(cx, base, half, spring, grow=0.0, steps=30):
    """A Gothic doorway: two arcs, each struck from the other side's foot, grow units outside that."""
    r = half * 2 + grow
    top = math.acos(half / r)
    left = [(cx + half - r * math.cos(top * k / steps), spring - r * math.sin(top * k / steps)) for k in range(steps + 1)]
    right = [(2 * cx - x, y) for x, y in reversed(left)]
    return [(cx - half - grow, base)] + left + right + [(cx + half + grow, base)]


def emblem(out, suit, size):
    """A suit's shape as a mask, size units across."""
    shape = Image.open(os.path.join(out, "emblem_%s.png" % suit)).convert("RGBA").getchannel("A")
    return shape.resize((round(size * S), round(size * S)), Image.Resampling.LANCZOS)


def placed(canvas, mask, x, y):
    """A small mask put on one as big as the canvas, its top left at x, y."""
    whole = Image.new("L", canvas.img.size, 0)
    whole.paste(mask, (round(x * S), round(y * S)))
    return whole


def sheet(parts):
    """Pictures of one size side by side."""
    all_of = Canvas(parts[0].w * len(parts), parts[0].h)
    for i, part in enumerate(parts):
        all_of.paste(part, i * part.w, 0)
    return all_of


def box_blur(a, reach):
    """Each pixel averaged with those up to reach away, across and then down."""
    for axis in (0, 1):
        wide = np.pad(a, [(reach + 1, reach) if k == axis else (0, 0) for k in range(3)], mode="edge").cumsum(axis)
        n = a.shape[axis]
        a = (np.take(wide, range(2 * reach + 1, n + 2 * reach + 1), axis) - np.take(wide, range(n), axis)) / (2 * reach + 1)
    return a


def save_cut(img, out, name):
    """Saves a big picture with see-through parts as two small files: its colours as name.jpg, run on past its edges so
    they stay clean, and its outline as name_cut.png. The game puts them back together (Assets.Cutout)."""
    a = np.asarray(img.convert("RGBA"), float)
    solid = a[..., 3:] / 255
    colours, weight = a[..., :3] * solid, solid
    for reach in (2, 6, 20, 60):
        blurred = box_blur(np.concatenate([colours, weight], -1), reach)
        spread = blurred[..., :3] / np.maximum(blurred[..., 3:], 1e-4)
        empty = (weight < 0.02) & (blurred[..., 3:] > 1e-3)
        colours, weight = np.where(empty, spread, colours), np.where(empty, 1, weight)
    shown = np.where(solid > 0.02, a[..., :3], colours)
    Image.fromarray(np.clip(shown, 0, 255).astype(np.uint8), "RGB").save(os.path.join(out, name + ".jpg"), quality=90, subsampling=0)
    Image.fromarray(a[..., 3].astype(np.uint8), "L").convert("RGB").save(os.path.join(out, name + "_cut.png"), optimize=True)
