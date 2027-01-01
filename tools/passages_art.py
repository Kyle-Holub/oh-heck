"""
What the corridors to the champions of chapters 2 to 4 are made of, a sheet each, laid out as hall_art's first one is
(CELLS, as the game's PassageCell has them), with two more places: the champion's doorway, and a picture of the tavern's own.
"""
import math
import os

import numpy as np
from PIL import Image, ImageDraw

import castle_art
import taverns_art as halls
from hall_art import CELLS as FIRST_CELLS, MARGIN, SHEET_H, SHEET_W
from tavern_kit import GOLD, OUT, Canvas, S, emblem, marble, noise, placed, rect, rgb, round_arch, save_cut, stone, timber

CELLS = dict(FIRST_CELLS, portal=(1524, 982, 500, 516), own=(1808, 716, 224, 244))
WALL, ACROSS = (256, 128), (256, 96)
POLISHED = ("2c180d", "7a5233")


def picture(colours):
    return Image.fromarray(np.clip(colours, 0, 255).astype(np.uint8), "RGB").convert("RGBA")


def runner(out, suit, field, edge, line):
    """A length of carpet, the tavern's suit in a lozenge."""
    c = Canvas(64, 64)
    whole = c.mask(rect(0, 0, 64, 64))
    c.lay(whole, rgb(field) * (1 + 0.14 * noise(256, 256, 2 * S, 1 * S, 8, 1))[..., None])
    for x, w, colour in ((2.5, 3.5, edge), (58, 3.5, edge), (8, 1.4, line), (54.6, 1.4, line)):
        c.lay(c.mask(rect(x, 0, w, 64)), colour)
    for r, colour in ((17, edge), (14.6, line), (13.4, field)):
        c.lay(c.mask([(32, 32 - r), (32 + r, 32), (32, 32 + r), (32 - r, 32)]), colour)
    for y in (0, 64):
        c.lay(c.mask([(32, y - 6), (38, y), (32, y + 6), (26, y)]), edge)
    c.lay(placed(c, emblem(out, suit, 15), 24.5, 24.5), edge)
    return c.img


def rounded(w, h, face, rings, metal):
    """What wraps round a column or an urn, with bands of metal: each ring is (how far down, how thick)."""
    img = picture(face)
    c = Canvas(w / S, h / S)
    c.img.alpha_composite(img)
    for y, thick in rings:
        c.metal(c.mask(rect(-4, y * h / S, w / S + 8, thick)), metal, down=1)
    return c.img


def crop_of(path, box=None):
    """A picture already drawn, or a part of it; one saved in two files (tavern_kit.save_cut) is named without an ending."""
    if os.path.exists(path + "_cut.png"):
        img = Image.open(path + ".jpg").convert("RGBA")
        img.putalpha(Image.open(path + "_cut.png").convert("L"))
    else:
        img = Image.open(path).convert("RGBA")
    return img.crop(box) if box else img


def room_piece(out, name, x, y, w, h):
    """A piece of a picture of the champion's room, given in the room's units."""
    return crop_of(os.path.join(out, name), tuple(int(v * OUT) for v in (x, y, x + w, y + h)))


def doorway(out, chapter):
    return crop_of(os.path.join(out, "champions_frame_ch%d" % chapter))


def coffers():
    c = Canvas(*ACROSS)
    c.lay(c.mask(rect(0, 0, *ACROSS)), timber(*c.img.size, *POLISHED, 21, False))
    for i in range(6):
        for k in range(3):
            halls.raised_panel(c, i * 42.67 + 4, k * 32 + 3, 34.67, 26, POLISHED, 40 + i * 9 + k * 3, 4, False)
    return c.img


def panel(wood, seed):
    c = Canvas(64, 64)
    c.lay(c.mask(rect(0, 0, 64, 64)), timber(256, 256, *wood, seed))
    halls.raised_panel(c, 5, 6, 54, 52, wood, seed + 1, 6)
    return c.img


def second(out):
    paper = picture(halls.damask(5 * 46 * S, 128 * S, 3, out)).resize((1024, 512), Image.Resampling.LANCZOS)
    tile = picture(halls.parquet())
    floor = Image.new("RGBA", (960, 480))
    for x in (0, 480):
        floor.paste(tile, (x, 0))
    urn = rgb("1d3a80") * (1 + 0.1 * noise(512, 256, 30 * S, 30 * S, 61, 2))[..., None]
    return dict(plaster=paper, floor=floor, ceiling=coffers(), rug=runner(out, "diamonds", "1c3470", "d9a548", "4a6db4"), panel=panel(halls.WALNUT, 71),
                beam=picture(timber(256, 256, *POLISHED, 31)), rail=picture(timber(256, 256, *POLISHED, 47, False)),
                staves=rounded(512, 256, urn, ((0.02, 4), (0.2, 2), (0.5, 1.4), (0.78, 2), (0.92, 4)), GOLD),
                shelf=room_piece(out, "room_ch2.jpg", halls.MIDDLE - 480, halls.BASE - 320, 220, 204), portal=doorway(out, 2),
                own=Image.new("RGBA", (16, 16), (217, 165, 72, 255)), iron=flat("a87c34"), wax=flat("fff0cf"), flag=flat("2c4f9a"), plain_flag=flat("d9a548"))


def flat(code):
    return Image.new("RGBA", (40, 40), tuple(int(v) for v in rgb(code)) + (255,))


def blocks(w, h, base, seed, high, wide):
    c = Canvas(w, h)
    halls.built(c, 0, 0, w, h, base, seed, high, wide)
    return c


def hanging(out, suit, colour, metal):
    c = Canvas(150, 216)
    halls.tapestry(c, out, 16, 12, 118, 184, suit, colour, metal)
    return c.img


def knight():
    c = Canvas(112, 256)
    halls.armour(c, 52, 252)
    return c.img


def third(out):
    drum = stone(512, 256, halls.PALE, 81)
    drum[::64] *= 0.4
    return dict(plaster=blocks(*WALL, halls.GREY, 71, 21.3, 42).img, floor=picture(halls.flagstones()[:512, :1024]),
                ceiling=blocks(*ACROSS, "5c5762", 74, 16, 40).img, rug=runner(out, "hearts", "4c1f7c", "d0a050", "8a5cc8"), panel=blocks(64, 64, halls.DEEP, 75, 21.3, 34).img,
                beam=picture(stone(256, 256, halls.PALE, 31)), rail=picture(stone(256, 256, halls.DEEP, 47)),
                staves=rounded(512, 256, drum, ((0.0, 5), (0.94, 5)), ((0, "b5adbd"), (1, "6a6470"))), shelf=hanging(out, "hearts", ("2a0d4a", "7a42b4"), GOLD),
                portal=doorway(out, 3), own=knight(), iron=flat("2f3036"), wax=flat("ffe9c9"), flag=flat("54307c"), plain_flag=flat("47424e"))


def starry():
    """A vault painted as the night sky, with gold stars."""
    c = Canvas(*ACROSS)
    c.lay(c.mask(rect(0, 0, *ACROSS)), rgb("141c3c") * (1 + 0.3 * noise(*c.img.size, 60 * S, 40 * S, 91, 3))[..., None])
    for i in range(12):
        for k in range(6):
            x, y, r = (i + 0.5 + 0.5 * (k % 2)) * ACROSS[0] / 12, (k + 0.5) * 16, 3.4 if (i + k) % 3 == 0 else 2.3
            star = [(x + (r if j % 2 == 0 else r * 0.42) * math.sin(j * math.pi / 5), y - (r if j % 2 == 0 else r * 0.42) * math.cos(j * math.pi / 5)) for j in range(10)]
            c.lay(c.mask(star), ("v", GOLD))
    return c.img


def castle_side():
    """A castle wall from the floor to where its vault springs: marble under gold arches, and pale stone above."""
    c = blocks(*WALL, halls.IVORY, 95, 21.3, 52)
    low = c.mask(rect(0, 82, 256, 46))
    halls.marble_block(c, low, halls.NIGHT, halls.VEIN, 96, 3)
    for y, high in ((79, 4), (122, 3), (0, 3)):
        c.metal(c.mask(rect(-4, y, 264, high)), GOLD)
    for k in range(16):
        c.metal(c.mask(round_arch(k * 16 + 8, 121, 5.6, 96), line=1), GOLD, down=0.5)
    return c.img


def amber_window():
    c = Canvas(66, 122)
    shape = round_arch(33, 120, 29, 31)
    c.lay(c.mask(shape), "8d8068")
    c.metal(c.mask(round_arch(33, 116, 25.5, 31)), GOLD)
    glass = c.mask(round_arch(33, 114, 23, 31))
    w, h = c.size_of(glass)
    t = np.linspace(0, 1, h)[:, None, None]
    c.lay(glass, (rgb("ffd67c") * (1 - t) + rgb("b3601c") * t) * (0.85 + 0.25 * noise(w, h, 9 * S, 11 * S, 97, 1))[..., None])
    lead = Image.new("L", c.img.size, 0)
    d = ImageDraw.Draw(lead)
    for k in range(-5, 12):
        for way in (-1, 1):
            d.line([8 * S, (k * 15) * S, 58 * S, (k * 15 + way * 50) * S], fill=255, width=5)
    lead.paste(0, (0, 0), glass.point(lambda a: 255 - a))
    c.lay(lead, "1c0f04")
    c.metal(c.mask(rect(32, 8, 2, 106)), GOLD)
    return c.img


def fourth(out):
    chequered = picture(halls.chequers())
    floor = Image.new("RGBA", (chequered.width * 2, chequered.height))
    for x in (0, chequered.width):
        floor.paste(chequered, (x, 0))
    k, front = castle_art.K, os.path.join(out, "castle_front")
    left, right = (int((halls.WALL_W / 2 + side * 218 * k) * OUT) for side in (-1, 1))
    portal = crop_of(front, (left, 0, right, int(castle_art.FOOT * k * OUT)))
    return dict(plaster=castle_side(), floor=floor, ceiling=starry(), rug=runner(out, "clubs", "8a1a20", "e6bd62", "c98f3a"),
                panel=picture(marble(256, 256, halls.NIGHT, halls.VEIN, 75)), beam=picture(marble(256, 256, "a89b80", "c9a55c", 31)),
                rail=picture(timber(256, 256, "8a6428", "e6bd62", 47, False)),
                staves=rounded(512, 256, marble(512, 256, halls.NIGHT, halls.VEIN, 81) * 1.4, ((0.0, 7), (0.13, 2), (0.84, 2), (0.9, 7)), GOLD),
                shelf=hanging(out, "clubs", ("3c070b", "9a1a22"), GOLD), portal=portal, own=amber_window(),
                iron=flat("c9953f"), wax=flat("fff2d2"), flag=flat("8a1a20"), plain_flag=flat("d9a548"))


def sheet(out, chapter, pieces):
    pieces = dict(pieces, crown=crop_of(os.path.join(out, "duel_crown.png")),
                  leaves=crop_of(os.path.join(out, "castle_leaves" if chapter == 4 else "champions_leaves_ch%d" % chapter)))
    whole = np.zeros((SHEET_H, SHEET_W, 4), np.uint8)
    for name, (x, y, w, h) in CELLS.items():
        piece = pieces[name].convert("RGBA").resize((w, h), Image.Resampling.LANCZOS)
        whole[y - MARGIN:y + h + MARGIN, x - MARGIN:x + w + MARGIN] = np.pad(np.asarray(piece), ((MARGIN, MARGIN), (MARGIN, MARGIN), (0, 0)), mode="edge")
    save_cut(Image.fromarray(whole, "RGBA"), out, "passage_ch%d" % chapter)


def passages(out):
    for chapter, made in ((2, second), (3, third), (4, fourth)):
        sheet(out, chapter, made(out))
