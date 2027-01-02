"""
The decks drawn as SVG and painted by resvg. Each champion's is in the manner of his tavern: a woodcut printed on stained
parchment, ivory inlaid in walnut and brass, stained glass set in stone, and gold on black marble. The reserve deck
(cards_upper, back_upper, table_upper) is the regulars' in the better houses: a traditional one on fine gilt-edged stock. A deck is its
sheet of 52 faces (cards_chN.jpg, cut out by cards_chN_cut.png), its champion's king and queen alone (cards_chN_king.png, cards_chN_queen.png), its
back (back_chN.png) and the felt it is played on (table_chN.jpg). The court figures are figures.py's.
"""
import functools
import io
import os
import random

import numpy as np
import resvg_py
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont
from PIL import Image, ImageFilter

from figures import Figure, ROBE, SUITS, both_sides, box, circle, moved, path
from tavern_kit import save_cut

W, H = 250, 336
CELL_W, CELL_H = 208, 280  # whole JPEG blocks, so no card's edge bleeds into the next
BACK_W, BACK_H = 219, 294
RANKS = ["A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K"]
ROWS = "CSHD"  # both in the order of the game's Rank and Suit
COURTS = "JQK"
REDS = "HD"
TURNED = ("translate(250,0) scale(-1,1)", "translate(0,336) scale(1,-1)")  # top right, bottom left
CINZEL = os.path.join(os.path.dirname(os.path.abspath(__file__)), "fonts", "Cinzel.ttf")
GOLD_LEAF = ((0, "#fff0b8"), (0.3, "#e8bd5c"), (0.55, "#a8742a"), (0.78, "#f2d488"), (1, "#96631f"))
SHINE = {"H": "M-36,-18 C-36,-32 -28,-38 -20,-38", "S": "M-35,14 C-34,0 -20,-12 -8,-26", "D": "M-25,-2 C-16,-10 -9,-20 -4,-32",
         "C": "M-14,-30 C-13,-38 -6,-41 0,-41"}
LEFT, MIDDLE, RIGHT = -1, 0, 1
PIPS = {
    "2": [(MIDDLE, 0), (MIDDLE, 1)], "3": [(MIDDLE, 0), (MIDDLE, 1 / 2), (MIDDLE, 1)], "4": [(x, y) for y in (0, 1) for x in (LEFT, RIGHT)],
    "5": [(x, y) for y in (0, 1) for x in (LEFT, RIGHT)] + [(MIDDLE, 1 / 2)], "6": [(x, y) for y in (0, 1 / 2, 1) for x in (LEFT, RIGHT)],
    "7": [(x, y) for y in (0, 1 / 2, 1) for x in (LEFT, RIGHT)] + [(MIDDLE, 1 / 4)],
    "8": [(x, y) for y in (0, 1 / 2, 1) for x in (LEFT, RIGHT)] + [(MIDDLE, 1 / 4), (MIDDLE, 3 / 4)],
    "9": [(x, y) for y in (0, 1 / 3, 2 / 3, 1) for x in (LEFT, RIGHT)] + [(MIDDLE, 1 / 2)],
    "10": [(x, y) for y in (0, 1 / 3, 2 / 3, 1) for x in (LEFT, RIGHT)] + [(MIDDLE, 1 / 6), (MIDDLE, 5 / 6)]}


def linear(name, stops, across="0 0 0 1"):
    x1, y1, x2, y2 = across.split()
    return f'<linearGradient id="{name}" x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}">' + stops_of(stops) + "</linearGradient>"


def radial(name, stops, at=".5 .4 .7"):
    x, y, r = at.split()
    return f'<radialGradient id="{name}" cx="{x}" cy="{y}" r="{r}">' + stops_of(stops) + "</radialGradient>"


def stops_of(stops):
    return "".join(f'<stop offset="{at}" stop-color="{colour}"/>' for at, colour in stops)


def speckle(name, kind, frequency, octaves, seed, tint, more=""):
    """Noise of one colour, its strength the last of tint's sums."""
    return (f'<filter id="{name}" {more}><feTurbulence type="{kind}" baseFrequency="{frequency}" numOctaves="{octaves}" seed="{seed}"/>'
            f'<feColorMatrix values="{tint}"/></filter>')


def shadow(name, blur, colour, strength, drop=0):
    return (f'<filter id="{name}" x="-30%" y="-30%" width="160%" height="160%"><feDropShadow dx="0" dy="{drop}" stdDeviation="{blur}" '
            f'flood-color="{colour}" flood-opacity="{strength}"/></filter>')


def through(name, body):
    return f'<g filter="url(#{name})">{body}</g>'


def clipped(name, shape, body):
    return f'<clipPath id="{name}">{shape}</clipPath><g clip-path="url(#{name})">{body}</g>'


def spun(x, y, count, draw, start=0):
    """Something repeated round a point."""
    return "".join(moved(f"translate({x},{y}) rotate({start + i * 360 / count})", draw(i)) for i in range(count))


def scattered(step_x, step_y, draw, top=0):
    """Something repeated in staggered rows over the whole card."""
    out = ""
    for j, y in enumerate(range(top, H + step_y, step_y)):
        for x in range((j % 2) * step_x // 2, W + step_x, step_x):
            out += moved(f"translate({x},{y})", draw)
    return out


@functools.lru_cache(None)
def letters(text):
    """A rank in bold Cinzel as a path, centred on x = 0, standing on y = 0, a 1000-unit em."""
    font = bold()
    shapes, names = font.getGlyphSet(), font.getBestCmap()
    out, x = "", 0
    for letter in text:
        pen = SVGPathPen(shapes)
        shapes[names[ord(letter)]].draw(pen)
        out += f'<path transform="translate({x},0)" d="{pen.getCommands()}"/>'
        x += shapes[names[ord(letter)]].width
    return f'<g transform="scale({1000 / font["head"].unitsPerEm},{-1000 / font["head"].unitsPerEm}) translate({-x / 2},0)">{out}</g>'


@functools.lru_cache(None)
def bold():
    return instantiateVariableFont(TTFont(CINZEL), {"wght": 800})


class Deck:
    """What every champion's deck shares: where the pips, the corner and the figure go."""

    edge = "#000"
    rough = None  # the filter its lettering goes through

    def card(self, rank, suit):
        seed = ord(suit) + 7 * ord(rank[0])
        if rank in COURTS:
            body = self.ground(seed) + self.court(rank, suit) + self.plate() + self.corner(rank, suit)
        else:
            body = self.ground(seed) + self.frame() + (self.ace(suit) if rank == "A" else self.pips(rank, suit)) + self.corner(rank, suit)
            body += moved("translate(250,336) rotate(180) translate(6,6) scale(.62)", self.corner(rank, suit))
        return self.picture(body)

    def picture(self, body):
        whole = f'<clipPath id="card"><rect width="{W}" height="{H}" rx="14"/></clipPath>'
        return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}"><defs>{self.defs()}{whole}</defs>'
                f'<g clip-path="url(#card)">{body}</g>' + box(0.7, 0.7, W - 1.4, H - 1.4, "none", self.edge, 1.4, 13.4) + "</svg>")

    def pips(self, rank, suit):
        count = int(rank)
        size, middle, reach, top = (0.47, 133, 38, 56) if count > 6 else (0.6 if count > 3 else 0.74, 128, 42, 70)
        out = ""
        for x, y in PIPS[rank]:
            turn = " rotate(180)" if y > 0.5 else ""
            out += moved(f"translate({middle + x * reach},{top + y * (H - 2 * top)}) scale({size}){turn}", self.pip(suit))
        return out

    def corner(self, rank, suit):
        narrow = {"10": 0.68, "Q": 0.84}.get(rank, 1)
        text = moved(f"translate(38,60) scale({0.052 * narrow},{0.0551})", letters(rank), f'fill="{self.ink(suit)}"')
        return (through(self.rough, text) if self.rough else text) + moved("translate(37,86) scale(.33)", self.pip(suit))

    def figure(self, rank, suit, x, y, size):
        return moved(f"translate({x},{y}) scale({size})", Figure(rank, suit, self.style()).draw())


class Woodcut(Deck):
    BLACK, BRICK, GREEN, OCHRE, PALE = "#1e1510", "#a32a1a", "#2f5d3c", "#c98a2c", "#ead9ae"
    edge, rough = "#4e3114", "rough"

    def defs(self):
        warp = '<feTurbulence type="fractalNoise" baseFrequency=".045" numOctaves="2" seed="4" result="warp"/>'
        hatch = f'<pattern id="hatch" width="5" height="5" patternUnits="userSpaceOnUse" patternTransform="rotate(38)"><rect width="1.9" height="5" fill="{self.BLACK}"/></pattern>'
        rough = f'<filter id="rough" x="-5%" y="-5%" width="110%" height="110%">{warp}<feDisplacementMap in="SourceGraphic" in2="warp" scale="3.2"/></filter>'
        inked = ('<filter id="inked" x="-5%" y="-5%" width="110%" height="110%"><feTurbulence type="fractalNoise" baseFrequency=".22" numOctaves="3" seed="9" result="n"/>'
                 '<feColorMatrix in="n" values="0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 -5 4.1" result="gaps"/>' + warp
                 + '<feDisplacementMap in="SourceGraphic" in2="warp" scale="3" result="cut"/><feComposite in="cut" in2="gaps" operator="in"/></filter>')
        stain = speckle("stain", "fractalNoise", ".012 .02", 4, 3, "0 0 0 0 .32 0 0 0 0 .17 0 0 0 0 .05 0 0 0 2.2 -.95")
        fibre = speckle("fibre", "fractalNoise", ".9 .25", 2, 6, "0 0 0 0 .25 0 0 0 0 .15 0 0 0 0 .05 0 0 0 .7 -.25")
        return hatch + rough + inked + stain + fibre + radial("parchment", ((0, "#f0e2ba"), (0.62, "#e4d09d"), (0.88, "#c69f62"), (1, "#7d5329")), ".5 .5 .74")

    def ink(self, suit):
        return self.BRICK if suit in REDS else self.BLACK

    def style(self):
        black = self.BLACK
        return dict(line=black, width=3, gold="#d79b35", gilt="#d79b35", shade="url(#hatch)", shading=0.75, skins=("#f0dfb6", "#f0dfb6", "#d6ad72", "#b07d4b"),
                    hair=dict(grey=("#ead9ae", black), red=("#b5541f", black), black=("#2b211b", "#8a7350"), brown=("#6d3517", black), fair=("#d9a545", black)),
                    robes={"S": (self.GREEN, "#dcc48c"), "H": (self.BRICK, "#dcc48c"), "D": (self.OCHRE, self.BRICK), "C": ("#2b2a33", self.GREEN)},
                    fur="#f0e3c0", spot=black, lace="#f4e9cb", pearl="#f4e9cb", gem=self.BRICK, gem2=self.GREEN, disc="#f0e0b6", pip=self.ink, cheek=self.BRICK,
                    eye="#f7eed4", iris=black, feature=black, lip=self.BRICK, wood="#9a5a26", steel="#cfc4a6", dark_steel="#a69c84", feather="#f0e0b6",
                    rose=self.BRICK, leaf=self.GREEN, clover="#4f8a55", fan=False, helmets="", props=dict(KS="tankard", KC="tankard"),
                    weave=lambda suit: "".join(path(f"M{x},190 v160", "none", black, 1.1, 'opacity=".55"') for x in range(-106, 108, 9)))

    def ground(self, seed):
        stains = box(0, 0, 800, 800, "#000", more='filter="url(#stain)" opacity=".55"')
        return box(0, 0, W, H, "url(#parchment)") + moved(f"translate({-seed * 37 % 200 - 200},{-seed * 23 % 200 - 200})", stains) + box(
            0, 0, W, H, "#000", more='filter="url(#fibre)" opacity=".5"')

    def frame(self):
        return through("rough", box(9, 9, 232, 318, "none", self.BLACK, 2, 8, 'opacity=".75"'))

    def pip(self, suit):
        nick = {"H": "M-33,-22 C-32,-32 -24,-36 -18,-36 M-36,-10 C-34,-2 -30,4 -25,9", "S": "M-33,14 C-32,4 -24,-6 -17,-14 M-31,25 C-29,29 -25,30 -21,30",
                "D": "M-25,-2 C-17,-10 -10,-19 -6,-28 M-22,7 L-13,15", "C": "M-12,-34 C-10,-39 -5,-41 0,-41 M-38,12 C-38,4 -33,-1 -28,-3"}[suit]
        return through("inked", path(SUITS[suit], self.ink(suit)) + path(nick, "none", self.PALE, 4.5))

    def court(self, rank, suit):
        ray = {"S": self.GREEN, "H": self.BRICK, "D": self.OCHRE, "C": "#4a4337"}[suit]
        body = spun(132, 120, 36, lambda i: path("M0,-64 L-5,-300 L5,-300Z", ray, more='opacity=".5"')) + self.figure(rank, suit, 137, 10, 0.985)
        return through("rough", clipped("inside", box(13, 13, 224, 310, "#000", r=6), body) + box(13, 13, 224, 310, "none", self.BLACK, 3.4, 6)
                       + box(8, 8, 234, 320, "none", self.BLACK, 1.2, 9))

    def plate(self):
        return through("rough", path("M14,14 H74 V102 L44,116 L14,102Z", self.PALE, self.BLACK, 3))

    def ace(self, suit):
        rays = spun(125, 168, 24, lambda i: path("M0,-84 L-4,-112 L4,-112Z" if i % 2 else "M0,-84 L-2.5,-100 L2.5,-100Z", self.BLACK))
        return through("rough", rays + circle(125, 168, 76, "none", self.BLACK, 3)) + moved("translate(125,168) scale(1.12)", self.pip(suit))

    def back(self):
        """A block print in green ink, the parchment left bare for its pattern."""
        pale, green, deep = self.PALE, "#2c5a3b", "#1d4029"
        small = moved("scale(.1)", path(SUITS["S"], "#5f8a63"))
        print_ = clipped("inside", box(15, 15, 220, 306, "#000", r=6), box(0, 0, W, H, green) + scattered(22, 20, small))
        print_ += box(15, 15, 220, 306, "none", deep, 3, 6) + box(22, 22, 206, 292, "none", pale, 2.6, 4) + box(27, 27, 196, 282, "none", pale, 1, 3)
        for x, y, turn in ((27, 27, 0), (223, 27, 90), (223, 309, 180), (27, 309, 270)):
            print_ += moved(f"translate({x},{y}) rotate({turn})", path("M0,0 H46 C40,24 24,40 0,46Z", deep, pale, 2) + moved(
                "translate(15,15) rotate(-45) scale(.17)", path(SUITS["S"], pale)))
        rays = spun(125, 168, 24, lambda i: path("M0,-70 L-5,-104 L0,-112 L5,-104Z" if i % 2 else "M0,-70 L-4,-88 L4,-88Z", pale))
        middle = path("M125,42 L218,168 L125,294 L32,168Z", deep, pale, 2.6) + rays + circle(125, 168, 66, deep, pale, 4) + circle(125, 168, 57, "none", pale, 1.4)
        return self.picture(self.ground(11) + through("inked", print_ + middle + moved("translate(125,168) scale(.82)", path(SUITS["S"], pale))))


class Inlay(Deck):
    edge = "#1d0d05"
    CORNER = (path("M13,48 C13,26 26,13 48,13 M13,38 C22,38 38,22 38,13", "none", "url(#brass)", 1.6) + path("M20,20 l6,6 l-6,6 l-6,-6Z", "url(#brass)"))

    def defs(self):
        lattice = ('<pattern id="lattice" width="26" height="36" patternUnits="userSpaceOnUse"><path d="M13,1 L25,18 L13,35 L1,18Z" fill="none" stroke="#e8bd5c" '
                   'stroke-width=".8" opacity=".55"/><circle cx="13" cy="18" r="1.8" fill="#e8bd5c" opacity=".7"/></pattern>')
        return (lattice + linear("brass", GOLD_LEAF, "0 0 1 1") + radial("ivory", ((0, "#f9f0dc"), (0.7, "#f2e7cf"), (1, "#e2d0ac")), ".45 .35 .8")
                + linear("walnut", ((0, "#6a3a1c"), (0.5, "#4a2410"), (1, "#32170a"))) + linear("blue", ((0, "#2b4a92"), (1, "#101d44")))
                + linear("red", ((0, "#d33a48"), (1, "#7d0f20"))) + linear("ink", ((0, "#34406c"), (1, "#0d1430")))
                + radial("navy", ((0, "#3c62b4"), (1, "#142452")), ".5 .35 .7") + radial("crimson", ((0, "#b93444"), (1, "#5a0d1a")), ".5 .35 .7")
                + shadow("lifted", 1.6, "#2a1206", 0.5, 2))

    def ink(self, suit):
        return "#9c1426" if suit in REDS else "#14203f"

    def filled(self, suit):
        return "url(#red)" if suit in REDS else "url(#ink)"

    def style(self):
        small = "opacity=\".8\""
        return dict(line="#1a0f0a", width=1.7, gold="url(#brass)", gilt="#e8bd5c", shade="#8a4a2c", shading=0.3, skins=("#f0cba6", "#f9dfc4", "#cf9866", "#98643f"),
                    hair=dict(grey=("#e9e3d6", "#8f8878"), red=("#a8451d", "#5e1f08"), black=("#2a2022", "#7b6a66"), brown=("#5b2d17", "#2c1208"), fair=("#dcae58", "#8a5f1c")),
                    robes={"S": ("url(#blue)", "#e9dcc2"), "H": ("url(#red)", "#e9dcc2"), "D": ("url(#red)", "#1b2f66"), "C": ("url(#blue)", "#8c1526")},
                    fur="#fbf5e8", spot="#1a0f0a", lace="#fffaf0", pearl="#fffaf0", gem="#c0202f", gem2="#2b4a92", disc="#fbf3e2", pip=self.filled, cheek="#d9604a",
                    eye="#fffaf2", iris="#26407e", feature="#4a2413", lip="#b3312f", wood="#4a2410", steel="#d4dbe6", dark_steel="#9aa4b4", feather="#fbf5e8",
                    rose="#c9283a", leaf="#3f6b46", clover="#5f9a63", fan=False, helmets="", props={},
                    weave=lambda suit: "".join(moved(f"translate({x},{y}) scale(.075)", path(SUITS[suit], "#e8bd5c", more=small))
                                               for j, y in enumerate(range(206, 340, 20)) for x in range(-110 + (j % 2) * 10, 112, 20)))

    def ground(self, seed):
        return box(0, 0, W, H, "url(#ivory)")

    def border(self):
        return box(0, 0, W, H, "none", "url(#walnut)", 19, 13) + box(9.5, 9.5, W - 19, H - 19, "none", "url(#brass)", 2.4, 8)

    def frame(self):
        return self.border() + "".join(moved(turn, self.CORNER) for turn in TURNED)

    def pip(self, suit):
        return through("lifted", path(SUITS[suit], self.filled(suit), "url(#brass)", 5)) + path(SHINE[suit], "none", "#fff", 3.4, 'opacity=".5"')

    def court(self, rank, suit):
        body = box(0, 0, W, H, "url(#crimson)" if suit in REDS else "url(#navy)") + box(0, 0, W, H, "url(#lattice)") + circle(137, 122, 92, "none", "url(#brass)", 1.2)
        body += spun(137, 122, 48, lambda i: path(f"M0,-94 V{-108 if i % 2 else -122}", "none", "#d9a850", 1.5))
        return body + through("lifted", self.figure(rank, suit, 142, 12, 0.985))

    def plate(self):
        return path("M0,0 H76 C76,40 68,64 66,112 C42,106 20,110 0,116Z", "url(#ivory)", "url(#brass)", 2.4) + self.border()

    def ace(self, suit):
        rays = spun(125, 168, 36, lambda i: path("M0,-80 V-96", "none", "#a8742a", 1.2) if i % 2 else path("M0,-78 L-3.4,-104 L0,-112 L3.4,-104Z", "url(#brass)"))
        ring = circle(125, 168, 76, "url(#crimson)" if suit in REDS else "url(#navy)", "url(#brass)", 4) + circle(125, 168, 66, "url(#ivory)", "url(#brass)", 2)
        return rays + ring + moved("translate(125,168) scale(.98)", self.pip(suit))

    def back(self):
        out = box(0, 0, W, H, "url(#navy)") + box(0, 0, W, H, "url(#lattice)") + box(0, 0, W, H, "none", "url(#walnut)", 28, 13)
        out += box(14, 14, 222, 308, "none", "url(#brass)", 2.6, 7) + box(20, 20, 210, 296, "none", "url(#brass)", 1, 5)
        out += path("M125,48 L208,168 L125,288 L42,168Z", "#101d44", "url(#brass)", 3) + path("M125,66 L195,168 L125,270 L55,168Z", "none", "url(#brass)", 1.2)
        out += spun(125, 168, 24, lambda i: path("M0,-46 V-60", "none", "#e8bd5c", 1.6)) + circle(125, 168, 42, "url(#ivory)", "url(#brass)", 3)
        out += moved("translate(125,168) scale(.56)", self.pip("D"))
        for x, y in ((36, 40), (214, 40), (36, 296), (214, 296)):
            out += moved(f"translate({x},{y}) scale(.17)", path(SUITS["D"], "url(#brass)"))
        return self.picture(out)


class Glass(Deck):
    LEAD, edge = "#17131c", "#1e1a24"
    ARCH = "M15,322 V104 C15,44 62,14 125,14 C188,14 235,44 235,104 V322Z"
    INKS = dict(S="#1a2280", C="#07503a", H="#b3122c", D="#b84406")
    JEWELS = dict(S=("#3f4fd0", "#131a66"), C=("#1f9a78", "#07402f"), H=("#f0384e", "#7c0a1e"), D=("#ff9a2e", "#a83c06"))
    RAYS = {"S": ("#7d5fe0", "#ffcf6a"), "H": ("#ff9db0", "#8a4ad6"), "D": ("#ffd36a", "#7a3fd0"), "C": ("#8ce0c0", "#ffcf6a")}

    def defs(self):
        jewels = "".join(radial("jewel" + suit, ((0, light), (1, dark)), ".38 .3 .8") for suit, (light, dark) in self.JEWELS.items())
        whole = 'x="0" y="0" width="100%" height="100%"'
        return (jewels + linear("gold", ((0, "#ffe08a"), (1, "#d08a1e"))) + radial("pale", ((0, "#fffdf4"), (0.6, "#ece6f4"), (1, "#b9adcf")), ".5 .42 .75")
                + linear("stone", ((0, "#8d8693"), (1, "#4c4654"))) + radial("sun", ((0, "#fff6c8"), (0.5, "#ffcf5a"), (1, "#d9731c")), ".5 .5 .6")
                + speckle("seeded", "fractalNoise", ".018 .03", 3, 8, "0 0 0 0 1 0 0 0 0 1 0 0 0 0 1 0 0 0 2.4 -1.15", whole)
                + speckle("grit", "fractalNoise", ".25", 3, 5, "0 0 0 0 .1 0 0 0 0 .08 0 0 0 0 .13 0 0 0 1.5 -.6", whole) + shadow("lead", 1, "#000", 0.45, 1.5))

    def ink(self, suit):
        return self.INKS[suit]

    def style(self):
        lead = self.LEAD
        seams = both_sides(path("M-22,214 L-104,262 M-20,256 L-108,312 M-60,190 L-70,340", "none", lead, 3.2) + path("M-64,214 L-100,232 L-102,258 L-70,238Z", "#fff",
                                                                                                                  more='opacity=".16"'))
        return dict(line=lead, width=3.3, gold="url(#gold)", gilt="#ffd15e", shade="#c06a3c", shading=0.34, skins=("#ffdcb4", "#ffe8cc", "#dca066", "#a86a3c"),
                    hair=dict(grey=("#dfe6f5", "#8490b4"), red=("#c9501c", "#6e2206"), black=("#3a2f52", "#8d7fb0"), brown=("#8f3b16", "#4a1806"), fair=("#f0b548", "#9a5c0c")),
                    robes={"S": ("#3446c4", "#9a5be0"), "H": ("#d22440", "#8a3fd0"), "D": ("#ee7d1c", "#b81f3c"), "C": ("#188a68", "#e0a21c")}, fur="#f6f3ff", spot=lead,
                    lace="#f4f0ff", pearl="#fff", gem="#f0384e", gem2="#28b48c", disc="#fff6df", pip=lambda suit: f"url(#jewel{suit})", cheek="#f06a50", eye="#fff",
                    iris="#2a2f80", feature="#5c2a1a", lip="#c42a3a", wood="#8a4b22", steel="#c3d2ec", dark_steel="#8fa4cc", feather="#fff", rose="#f0384e", leaf="#1f9a5a", clover="#3cc47c",
                    fan=False, helmets="SD", props={}, weave=lambda suit: seams)

    def wall(self):
        return box(0, 0, W, H, "url(#stone)") + box(0, 0, W, H, "#000", more='filter="url(#grit)" opacity=".8"')

    def panes(self, seed, colours, wide, high, lead, width, faint):
        rng, out = random.Random(seed), ""
        for i in range(-3, 9):
            for j in range(-1, 9):
                x, y = i * wide + (j % 2) * wide // 2 - 10, j * high - 6
                out += path(f"M{x},{y - high} L{x + wide // 2},{y} L{x},{y + high} L{x - wide // 2},{y}Z", rng.choice(colours), lead, width,
                            f'opacity="{rng.uniform(0.12, 0.34) if faint else 1:.2f}"')
        return out

    def sheen(self, strength):
        return box(0, 0, W, H, "#fff", more=f'filter="url(#seeded)" opacity="{strength}"')

    def ground(self, seed):
        panes = self.panes(seed, ("#cdb8ea", "#ffe9b0", "#bcd6f2", "#fff", "#fff", "#f6d3dc"), 44, 46, "#6e6482", 1, True)
        return self.wall() + clipped("window", box(13, 13, 224, 310, "#000", r=7), box(0, 0, W, H, "url(#pale)") + panes + self.sheen(0.5))

    def frame(self):
        joints = "M4,160 H13 M237,160 H246 M84,4 V13 M166,4 V13 M84,323 V332 M166,323 V332 M4,80 H13 M237,80 H246 M4,250 H13 M237,250 H246"
        return box(13, 13, 224, 310, "none", self.LEAD, 4, 7) + box(1.5, 1.5, W - 3, H - 3, "none", "#2a2631", 3, 12) + path(joints, "none", "#332e3b", 2)

    def pip(self, suit):
        shine = {"H": "M-35,-16 C-36,-32 -28,-37 -20,-37 C-14,-37 -12,-32 -14,-28 C-24,-28 -32,-24 -35,-16Z", "S": "M-35,16 C-34,0 -18,-14 -6,-30 C-8,-10 -24,0 -35,16Z",
                 "D": "M-26,-1 C-16,-10 -8,-22 -3,-36 C-4,-16 -12,-4 -26,-1Z", "C": "M-14,-26 C-14,-37 -6,-41 2,-41 C-4,-36 -8,-32 -14,-26Z"}[suit]
        return through("lead", path(SUITS[suit], f"url(#jewel{suit})", self.LEAD, 8)) + path(shine, "#fff", more='opacity=".55"')

    def court(self, rank, suit):
        light, other = self.RAYS[suit]
        rng = random.Random(ord(suit) + ord(rank))
        ray = lambda i: path("M0,0 L-33,-210 L33,-210Z", (light, other, "#cfe0ff" if i % 4 else light)[i % 3] if i % 2 else light, self.LEAD, 2.6,
                             f'opacity="{rng.uniform(0.72, 1):.2f}"')
        body = box(0, 0, W, H, light) + spun(139, 122, 20, ray) + circle(139, 122, 84, "url(#sun)", self.LEAD, 3.4)
        body += spun(139, 122, 12, lambda i: path("M0,-60 V-84", "none", self.LEAD, 2.4), 15) + self.figure(rank, suit, 141, 14, 0.975) + self.sheen(0.1)
        light_edge = path(self.ARCH, "none", "#a8a0b2", 1, 'transform="translate(-3.5,-3) scale(1.028,1.016)"')
        return self.wall() + clipped("arch", path(self.ARCH, "#000"), body) + path(self.ARCH, "none", self.LEAD, 5) + light_edge

    def plate(self):
        return path("M16,16 H74 C74,50 70,80 66,110 C48,104 30,106 16,111Z", "#fffbe8", self.LEAD, 4) + box(1.5, 1.5, W - 3, H - 3, "none", "#2a2631", 3, 12)

    def ace(self, suit):
        colours = ("#8a4ad6", "#ffcf6a", "#4f74e0", "#f6a7b6")
        petal = "M0,-50 L-22,-74 C-20,-92 -10,-98 0,-100 C10,-98 20,-92 22,-74Z"
        rose = spun(125, 172, 12, lambda i: path(petal, colours[i % 4], self.LEAD, 3.4)) + circle(125, 172, 64, "#fffbe8", self.LEAD, 5)
        return through("lead", rose) + moved("translate(125,172) scale(.88)", self.pip(suit))

    def back(self):
        colours = ("#ffcf6a", "#d22440", "#b88af0", "#3f6ad8")
        petal = "M0,-44 L-16,-72 C-14,-92 -6,-98 0,-100 C6,-98 14,-92 16,-72Z"
        body = box(0, 0, W, H, "#3b1a6e") + self.panes(5, ("#4a2290", "#5f30b0", "#3a1874", "#7440c8", "#2f2a8a"), 44, 42, self.LEAD, 2.4, False)
        body += spun(125, 168, 16, lambda i: path(petal, colours[i % 4], self.LEAD, 3)) + circle(125, 168, 50, "#fff3d0", self.LEAD, 4.5)
        body += moved("translate(125,168) scale(.68)", self.pip("H")) + self.sheen(0.28)
        return self.picture(self.wall() + clipped("window", box(14, 14, 222, 308, "#000", r=7), body) + self.frame())


class Gilt(Deck):
    CORNER = (path("M14,58 V14 H58", "none", "url(#leaf)", 2.4) + path("M20,64 C20,40 40,20 64,20", "none", "url(#leaf)", 1.6)
              + path("M18,18 C34,20 40,28 42,42 C28,40 20,34 18,18Z", "url(#leaf)") + circle(47, 47, 3, "url(#ruby)", "#f2d488", 1))

    def defs(self):
        return (linear("leaf", GOLD_LEAF, "0 0 1 1") + linear("ray", ((0, "#fff2c0"), (0.45, "#d9a441"), (1, "#8a5a1a")))
                + radial("marble", ((0, "#2c2629"), (0.6, "#151215"), (1, "#070607")), ".5 .35 .8") + radial("ruby", ((0, "#ff6a5c"), (0.5, "#c8162a"), (1, "#5c0512")), ".35 .28 .85")
                + radial("pearl", ((0, "#ffffff"), (0.55, "#efe4cc"), (1, "#b39d72")), ".35 .28 .85")
                + "".join(linear("skin%d" % i, ((0, a), (0.6, b), (1, c))) for i, (a, b, c) in enumerate((
                    ("#fff3cc", "#eec476", "#c08a3a"), ("#fff8de", "#f6d590", "#cc9a4c"), ("#f4cf8a", "#d29a4a", "#94601f"), ("#e0ac66", "#a86c30", "#6e3e14"))))
                + linear("red", ((0, "#b3182c"), (1, "#4c0610"))) + linear("night", ((0, "#2e3242"), (1, "#0b0c14"))) + linear("green", ((0, "#14664a"), (1, "#04261a")))
                + radial("halo", ((0, "#ffe9a8"), (0.35, "#b47c26"), (1, "#1a1108")), ".5 .36 .62")
                + speckle("veins", "turbulence", ".008 .013", 5, 12, "0 0 0 0 .86 0 0 0 0 .64 0 0 0 0 .3 -16 0 0 0 1.5")
                + shadow("aglow", 5, "#ffb640", 0.45) + shadow("lifted", 3, "#000", 0.8, 2))

    def ink(self, suit):
        return "#ff6a5a" if suit in REDS else "#f8ecd0"

    def filled(self, suit):
        return "url(#ruby)" if suit in REDS else "url(#pearl)"

    def style(self):
        chevrons = "".join(path(f"M{x},{y} l8,11 l-8,11 l-8,-11Z", "none", "#d9a441", 1, 'opacity=".75"') + circle(x, y + 11, 1.5, "#f2d488")
                           for j, y in enumerate(range(196, 340, 22)) for x in range(-112 + (j % 2) * 8, 114, 16))
        return dict(line="#2b1605", width=1.5, gold="url(#leaf)", gilt="#f2d488", shade="#7a430c", shading=0.36, skins=tuple("url(#skin%d)" % i for i in range(4)),
                    hair=dict(grey=("#f4ead2", "#a98c52"), red=("#8e2f12", "#e0a050"), black=("#1d1418", "#c99a48"), brown=("#4a2410", "#d9a441"), fair=("#e6b85c", "#8a5a1a")),
                    robes={"S": ("url(#night)", "#e9dcc2"), "H": ("url(#red)", "#17141a"), "D": ("url(#red)", "#e9dcc2"), "C": ("url(#green)", "#17141a")},
                    fur="#fbf3df", spot="#1a1108", lace="#fbf3df", pearl="url(#pearl)", gem="url(#ruby)", gem2="#1f9a6c", disc="#100d10", pip=self.filled, cheek=None,
                    eye="#fffaf0", iris="#3a1a05", feature="#4a2507", lip="#a81a28", wood="#4a2810", steel="#f0ead8", dark_steel="#c9b98e", feather="#fbf3df",
                    rose="url(#ruby)", leaf="#1f7a52", clover="#3aa878", fan=True, helmets="", props={}, weave=lambda suit: chevrons)

    def ground(self, seed):
        veins = box(0, 0, 700, 700, "#000", more='filter="url(#veins)" opacity=".55"')
        return box(0, 0, W, H, "url(#marble)") + moved(f"translate({-(seed * 71 % 300)},{-(seed * 43 % 260)})", veins)

    def border(self):
        return box(3.5, 3.5, W - 7, H - 7, "none", "url(#leaf)", 4, 11) + box(9, 9, W - 18, H - 18, "none", "url(#leaf)", 1.1, 7)

    def frame(self):
        return self.border() + "".join(moved(turn, self.CORNER) for turn in TURNED)

    def pip(self, suit):
        return through("aglow", path(SUITS[suit], self.filled(suit), "url(#leaf)", 6)) + path(SHINE[suit], "none", "#fff", 4, 'opacity=".75"')

    def court(self, rank, suit):
        ray = lambda i: path(f"M0,-74 L-2.6,{-250 if i % 2 else -170} H2.6Z", "#ffe2a0", more=f'opacity="{0.34 if i % 2 else 0.5}"')
        out = box(0, 0, W, H, "url(#halo)", more='opacity=".9"') + spun(139, 124, 60, ray)
        out += circle(139, 124, 80, "#120d0c", "url(#leaf)", 5) + circle(139, 124, 71, "none", "url(#leaf)", 1.3)
        out += spun(139, 124, 36, lambda i: circle(0, -75.5, 1.9, "#fff2c0"))
        return out + through("lifted", self.figure(rank, suit, 142, 13, 0.98))

    def plate(self):
        return path("M0,0 H76 C76,40 68,64 66,112 C42,106 20,110 0,116Z", "#0d0a0c", "url(#leaf)", 2) + self.border()

    def ace(self, suit):
        rays = spun(125, 168, 48, lambda i: path(f"M0,-70 L-2.4,{-104 if i % 2 else -124} H2.4Z", "url(#ray)", more='opacity=".95"'))
        rings = circle(125, 168, 74, "#120d0c", "url(#leaf)", 5) + circle(125, 168, 65, "none", "url(#leaf)", 1.3)
        return rays + rings + moved("translate(125,168) scale(1.02)", self.pip(suit))

    def back(self):
        out = box(0, 0, W, H, "#3c060d") + box(0, 0, W, H, "url(#red)", more='opacity=".8"')
        out += scattered(24, 22, moved("scale(.1)", path(SUITS["C"], "#e8bd5c", more='opacity=".55"')), 20)
        out += spun(125, 168, 48, lambda i: path(f"M0,-60 L-2.6,{-100 if i % 2 else -126} H2.6Z", "url(#ray)"))
        out += circle(125, 168, 70, "url(#marble)", "url(#leaf)", 6) + circle(125, 168, 60, "none", "url(#leaf)", 1.3)
        out += through("aglow", moved("translate(125,172) scale(.8)", path(SUITS["C"], "url(#leaf)")))
        return self.picture(out + self.frame() + self.CORNER + moved("translate(250,336) scale(-1,-1)", self.CORNER))


class Reserve(Deck):
    """A traditional deck's mirrored courts, in the new figures, gilt-framed on cream stock."""

    edge = "#8a6a34"
    RED, BLUE, OCHRE = "#a31a24", "#22366e", "#d8a945"
    ART = (56, 20, 194, 316)
    LEAN = 12  # the cut between the two halves of a court runs this far off level

    def defs(self):
        def cloth(name, w, h, drawn):
            return f'<pattern id="{name}" width="{w}" height="{h}" patternUnits="userSpaceOnUse">{drawn}</pattern>'
        return (linear("foil", GOLD_LEAF, "0 0 1 1") + radial("cream", ((0, "#f8efda"), (0.75, "#f1e5ca"), (1, "#e0cfa8")), ".45 .35 .85")
                + cloth("linen", 4, 4, path("M0,0 H4 M0,0 V4", "none", "#8a7048", 0.5, 'opacity=".22"'))
                + cloth("scrolls", 15, 15, path("M3,9 a4,4 0 1 1 5,3 M8,9 a1.4,1.4 0 1 1 1.5,1.4", "none", "#e8c46c", 1.3))
                + cloth("checks", 12, 12, path("M0,0 h6 v6 h-6Z M6,6 h6 v6 h-6Z", "#e8c46c", more='opacity=".8"'))
                + cloth("teeth", 10, 12, path("M0,10 L5,2 L10,10Z", "#f6ead0", more='opacity=".85"'))
                + cloth("lattice", 22, 30, path("M11,0 L22,15 L11,30 L0,15Z", "none", "#c89a4a", 0.7, 'opacity=".55"')))

    def ink(self, suit):
        return self.RED if suit in REDS else "#1a1716"

    def style(self):
        weaves = {"S": "scrolls", "H": "scrolls", "D": "teeth", "C": "checks"}
        return dict(line="#1c1613", width=1.9, gold="url(#foil)", gilt="#e8c46c", shade="#7a5a48", shading=0.2, skins=("#f7e6d0", "#f9e9d6", "#f3dcc0", "#f7e6d0"),
                    hair=dict(grey=("#ece6da", "#8f8878"), red=("#a8451d", "#5e1f08"), black=("#2a2426", "#857a76"), brown=("#5e351c", "#2c1208"), fair=("#dcb25e", "#8a5f1c")),
                    robes={"S": (self.BLUE, self.RED), "H": (self.RED, self.BLUE), "D": (self.RED, self.OCHRE), "C": (self.BLUE, self.OCHRE)},
                    fur="#fbf6ea", spot="#1c1613", lace="#fffaf0", pearl="#fffaf0", gem=self.RED, gem2=self.BLUE, disc="#fbf5e8", pip=self.ink, cheek="#d9705a",
                    eye="#fffaf2", iris="#26407e", feature="#4a2c1c", lip="#a8302c", wood="#5a3217", steel="#dfe3e8", dark_steel="#a9b0ba", feather="#fbf6ea",
                    rose=self.RED, leaf="#3f6b46", clover="#4f8a55", fan=False, helmets="", props={}, weave=lambda suit: path(ROBE, f"url(#{weaves[suit]})"))

    def ground(self, seed):
        return box(0, 0, W, H, "url(#cream)") + box(0, 0, W, H, "url(#linen)")

    def frame(self):
        return box(6, 6, W - 12, H - 12, "none", "url(#foil)", 2.2, 9) + box(10.5, 10.5, W - 21, H - 21, "none", "#b98a3c", 0.8, 6)

    def pip(self, suit):
        return path(SUITS[suit], self.ink(suit))

    def plate(self):
        return ""

    def court(self, rank, suit):
        x0, y0, x1, y1 = self.ART
        w, h, middle = x1 - x0, y1 - y0, (y0 + y1) / 2
        low, high = middle + self.LEAN, middle - self.LEAN
        half = clipped("half", path(f"M{x0},{y0} H{x1} V{high} L{x0},{low}Z", "#000"), self.figure(rank, suit, W / 2, 26, 0.56))
        both = half + moved(f"translate({W},{H}) rotate(180)", half) + path(f"M{x0},{low} L{x1},{high}", "none", "url(#foil)", 2.4)
        ground = box(x0, y0, w, h, "#f0e5cb") + box(x0, y0, w, h, "url(#lattice)")
        edges = box(x0, y0, w, h, "none", "url(#foil)", 3.2) + box(x0 + 4, y0 + 4, w - 8, h - 8, "none", "#8a5a1a", 0.7)
        other_end = moved("translate(250,336) rotate(180)", self.corner(rank, suit))
        return self.frame() + ground + clipped("art", box(x0, y0, w, h, "#000"), both) + edges + other_end

    def corner(self, rank, suit):
        narrow = {"10": 0.62, "Q": 0.68}.get(rank, 0.94)
        text = moved(f"translate({30 if rank == 'Q' else 33},54) scale({0.046 * narrow},0.048)", letters(rank), f'fill="{self.ink(suit)}"')
        return text + moved("translate(33,78) scale(.27)", self.pip(suit))

    def ace(self, suit):
        rays = spun(125, 168, 24, lambda i: path("M0,-66 L-3,-76 L0,-84 L3,-76Z", "url(#foil)"))
        rings = circle(125, 168, 62, "none", "url(#foil)", 2.4) + circle(125, 168, 56, "none", "#b98a3c", 0.8)
        return rings + rays + moved("translate(125,168) scale(.8)", self.pip(suit))

    def back(self):
        """The four suits in gold on burgundy, over interlocking rings."""
        rings = "".join(circle(x, y, 20, "none", "#c8913c", 1, 'opacity=".7"') for j, y in enumerate(range(0, 360, 20)) for x in range((j % 2) * 20, 270, 40))
        out = box(0, 0, W, H, "#fbf3e0") + box(9, 9, W - 18, H - 18, "#4a0f16", "url(#foil)", 2.6, 8)
        out += clipped("inside", box(18, 18, W - 36, H - 36, "#000", r=5), rings) + box(18, 18, W - 36, H - 36, "none", "url(#foil)", 1.4, 5)
        out += '<ellipse cx="125" cy="168" rx="58" ry="76" fill="#320a0f" stroke="url(#foil)" stroke-width="3.4"/>'
        out += '<ellipse cx="125" cy="168" rx="51" ry="69" fill="none" stroke="#c8913c" stroke-width="1"/>'
        for suit, x, y in (("S", 125, 132), ("H", 151, 168), ("C", 125, 204), ("D", 99, 168)):
            out += moved(f"translate({x},{y}) scale(.24)", path(SUITS[suit], "url(#foil)"))
        return self.picture(out + moved("translate(125,168) scale(.1)", path(SUITS["D"], "url(#foil)")))


DECKS = {"ch1": (Woodcut(), "S"), "ch2": (Inlay(), "D"), "ch3": (Glass(), "H"), "ch4": (Gilt(), "C"), "upper": (Reserve(), "H")}  # and whose king and queen are shown alone


def painted(svg, w, h):
    """An SVG card's picture, painted at twice the size and brought down."""
    picture = Image.open(io.BytesIO(bytes(resvg_py.svg_to_bytes(svg_string=svg, width=2 * w, skip_system_fonts=True))))
    return picture.convert("RGBA").resize((w, h), Image.LANCZOS)


def filled_corners(card):
    """A card on its edge's colour, so nothing dark or light shows round its corners once it is cut out again."""
    ground = Image.new("RGBA", card.size, card.getpixel((card.width // 2, 0))[:3] + (255,))
    ground.alpha_composite(card)
    ground.putalpha(card.getchannel("A"))
    return ground


def decks(out):
    for name, (deck, suit_shown) in DECKS.items():
        sheet = Image.new("RGBA", (CELL_W * len(RANKS), CELL_H * len(ROWS)))
        for row, suit in enumerate(ROWS):
            for column, rank in enumerate(RANKS):
                sheet.paste(filled_corners(painted(deck.card(rank, suit), CELL_W, CELL_H)), (column * CELL_W, row * CELL_H))
        save_cut(sheet, out, "cards_" + name)
        for rank, court in (("K", "king"), ("Q", "queen")):
            painted(deck.card(rank, suit_shown), BACK_W, BACK_H).save(os.path.join(out, "cards_%s_%s.png" % (name, court)), optimize=True)
        painted(deck.back(), BACK_W, BACK_H).save(os.path.join(out, "back_%s.png" % name), optimize=True)


# ---- the felts: dark cloth under a lamp, a pattern woven in that shows only where the light falls ----

CLOTH_W, CLOTH_H = 1280, 640
MID_X, MID_Y = CLOTH_W // 2, 304  # where the lamp hangs


def tiled(step_x, step_y, draw):
    return "".join(moved(f"translate({x + (j % 2) * step_x // 2},{y})", draw) for j, y in enumerate(range(0, CLOTH_H + step_y, step_y))
                   for x in range(0, CLOTH_W + step_x, step_x))


def baize():
    """Spades printed on cheap baize, ringed by years of wet tankards."""
    rings = "".join(circle(x, y, r, "none", "#fff", 7, f'opacity="{a}"') + circle(x + 2, y - 1, r - 7, "none", "#fff", 2, f'opacity="{a}"')
                    for x, y, r, a in ((352, 214, 42, 0.5), (884, 402, 46, 0.55), (934, 430, 40, 0.3), (470, 470, 38, 0.3), (806, 146, 40, 0.35)))
    return tiled(64, 54, moved("scale(.17)", path(SUITS["S"], "#fff", more='opacity=".55"'))) + rings


def damask():
    return tiled(92, 66, path("M0,-62 L44,0 L0,62 L-44,0Z", "none", "#fff", 1.6, 'opacity=".7"') + circle(0, 0, 3, "#fff")) + tiled(
        92, 66, moved("translate(0,0) scale(.2)", path(SUITS["D"], "#fff", more='opacity=".5"')))


def tracery():
    """A rose window's lines."""
    petal = "M0,-70 C-46,-110 -46,-170 0,-214 C46,-170 46,-110 0,-70Z"
    out = spun(MID_X, MID_Y, 12, lambda i: path(petal, "none", "#fff", 3)) + "".join(circle(MID_X, MID_Y, r, "none", "#fff", 3) for r in (66, 222, 300))
    out += spun(MID_X, MID_Y, 24, lambda i: circle(0, -261, 26, "none", "#fff", 2.4))
    return out + spun(MID_X, MID_Y, 24, lambda i: path("M0,-300 L-52,-620 M0,-300 L52,-620", "none", "#fff", 2.4))


def sunburst():
    rays = spun(MID_X, MID_Y, 72, lambda i: path(f"M0,-120 L-{7 if i % 2 else 3},-900 H{7 if i % 2 else 3}Z", "#fff", more='opacity=".6"'))
    return rays + circle(MID_X, MID_Y, 112, "none", "#fff", 5) + circle(MID_X, MID_Y, 100, "none", "#fff", 1.6) + tiled(
        80, 62, moved("scale(.14)", path(SUITS["C"], "#fff", more='opacity=".6"')))


def medallions():
    return tiled(70, 46, path("M0,-20 C10,-8 10,8 0,20 C-10,8 -10,-8 0,-20Z", "none", "#fff", 1.4) + circle(0, 0, 2.4, "#fff"))


FELTS = {"ch1": (baize, (6, 18, 12), (32, 90, 58), (120, 160, 110), 0.2), "ch2": (damask, (6, 9, 22), (30, 48, 104), (214, 176, 104), 0.2),
         "ch3": (tracery, (14, 6, 22), (76, 36, 116), (196, 150, 240), 0.2), "ch4": (sunburst, (22, 5, 8), (118, 22, 32), (240, 190, 100), 0.17),
         "upper": (medallions, (20, 11, 7), (124, 72, 38), (250, 206, 130), 0.3)}


def felt(pattern, dark, lit, thread, strength):
    rng = np.random.default_rng(7)
    y, x = np.linspace(-1, 1, CLOTH_H)[:, None], np.linspace(-1, 1, CLOTH_W)[None, :]
    light = (np.clip(1 - np.sqrt((x / 1.25) ** 2 + ((y + 0.05) / 0.95) ** 2), 0, 1) ** 1.6)[..., None]
    drawn = f'<svg xmlns="http://www.w3.org/2000/svg" width="{CLOTH_W}" height="{CLOTH_H}">{pattern()}</svg>'
    woven = np.asarray(Image.open(io.BytesIO(bytes(resvg_py.svg_to_bytes(svg_string=drawn, skip_system_fonts=True)))).convert("RGBA"), float)[..., 3:] / 255
    fibre = np.clip(rng.normal(0, 1, (CLOTH_H, CLOTH_W)) * 40 + 128, 0, 255).astype(np.uint8)
    fibre = (np.asarray(Image.fromarray(fibre, "L").filter(ImageFilter.GaussianBlur(0.8)), float)[..., None] - 128) / 40
    cloth = np.array(dark, float) + (np.array(lit, float) - dark) * light
    cloth += (np.array(thread, float) - cloth) * woven * strength * np.sqrt(light) + fibre * 3.5
    return Image.fromarray(np.clip(cloth, 0, 255).astype(np.uint8), "RGB")


def felts(out):
    for name, made in FELTS.items():
        felt(*made).save(os.path.join(out, "table_%s.jpg" % name), quality=84, optimize=True)
