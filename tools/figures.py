"""
The champions' court cards' figures, drawn as SVG: one large bust each, facing you, twelve to a deck, no two alike. TRAITS
says who wears what; a deck's style (deck_art.py) says in what colours and how thick a line.
"""

SUITS = {
    "H": "M0,50 C-10,34 -49,12 -49,-17 C-49,-40 -33,-49 -22,-49 C-9,-49 -2,-39 0,-29 C2,-39 9,-49 22,-49 C33,-49 49,-40 49,-17 C49,12 10,34 0,50Z",
    "S": "M0,-51 C8,-33 47,-12 47,14 C47,32 33,39 23,39 C13,39 6,34 4,26 C5,38 9,45 18,50 L-18,50 C-9,45 -5,38 -4,26 C-6,34 -13,39 -23,39 "
         "C-33,39 -47,32 -47,14 C-47,-12 -8,-33 0,-51Z",
    "D": "M0,-52 C8,-32 23,-13 39,0 C23,13 8,32 0,52 C-8,32 -23,13 -39,0 C-23,-13 -8,-32 0,-52Z",
    "C": "M0,-50 C14,-50 23,-40 23,-28 C23,-19 18,-12 12,-7 C17,-11 22,-12 27,-12 C40,-12 48,-2 48,10 C48,23 38,32 27,32 C16,32 8,26 4,18 "
         "C5,34 9,44 18,50 L-18,50 C-9,44 -5,34 -4,18 C-8,26 -16,32 -27,32 C-38,32 -48,23 -48,10 C-48,-2 -40,-12 -27,-12 C-22,-12 -17,-11 -12,-7 "
         "C-18,-12 -23,-19 -23,-28 C-23,-40 -14,-50 0,-50Z"}

# hair colour and skin tone are places in the style's lists
TRAITS = {
    "KS": dict(hair="grey", skin=0, beard="long", crown="points", prop="sword"),
    "KH": dict(hair="red", skin=1, beard="full", crown="arched", prop="sceptre"),
    "KD": dict(hair="black", skin=2, beard="pointed", crown="fleur", prop="axe"),
    "KC": dict(hair="brown", skin=3, beard="forked", crown="battlements", prop="orb"),
    "QS": dict(hair="black", skin=0, locks="straight", crown="spires", prop="goblet"),
    "QH": dict(hair="brown", skin=1, locks="waves", crown="points", prop="rose"),
    "QD": dict(hair="fair", skin=1, locks="plaits", crown="tiara", prop="mirror"),
    "QC": dict(hair="black", skin=3, locks="rippled", crown="fleur", prop="sprig"),
    "JS": dict(hair="black", skin=0, cut="bob", hat="beret", face="moustache", prop="dagger"),
    "JH": dict(hair="fair", skin=1, cut="bob", hat="tall", face="clean", prop="letter"),
    "JD": dict(hair="red", skin=1, cut="short", hat="peaked", face="goatee", prop="cards"),
    "JC": dict(hair="brown", skin=3, cut="rippled", hat="bonnet", face="clean", prop="staff")}


def path(d, fill="none", line="none", width=0, more=""):
    return (f'<path d="{d}" fill="{fill}" stroke="{line}" stroke-width="{width}" stroke-linejoin="round" stroke-linecap="round" {more}/>')


def circle(x, y, r, fill, line="none", width=0, more=""):
    return f'<circle cx="{x}" cy="{y}" r="{r}" fill="{fill}" stroke="{line}" stroke-width="{width}" {more}/>'


def box(x, y, w, h, fill, line="none", width=0, r=0, more=""):
    return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{fill}" stroke="{line}" stroke-width="{width}" {more}/>'


def moved(how, body, more=""):
    return f'<g transform="{how}" {more}>{body}</g>'


def both_sides(body):
    return body + moved("scale(-1,1)", body)


FACE = "M-32,100 C-33,72 33,72 32,100 C32,128 22,156 0,164 C-22,156 -32,128 -32,100Z"
ROBE = "M-22,184 C-52,192 -92,200 -104,246 L-112,340 L112,340 L104,246 C92,200 52,192 22,184 Q0,206 -22,184Z"

KINGS_HAIR = ("M0,70 C-44,68 -48,100 -44,132 C-42,152 -54,160 -48,180 L48,180 C54,160 42,152 44,132 C48,100 44,68 0,70Z",
              "M-37,96 C-44,124 -36,146 -44,172")
LOCKS = {
    "waves": ("M0,66 C-44,62 -50,104 -46,134 C-42,166 -66,176 -60,214 C-52,232 -24,226 -18,200 L18,200 C24,226 52,232 60,214 C66,176 42,166 46,134 "
              "C50,104 44,62 0,66Z", "M-38,92 C-48,124 -28,156 -50,206 M-28,96 C-40,130 -24,160 -38,214"),
    "straight": ("M0,66 C-46,62 -50,100 -50,140 L-55,216 L-20,216 L-18,196 L18,196 L20,216 L55,216 L50,140 C50,100 46,62 0,66Z",
                 "M-40,96 L-46,210 M-32,130 L-34,212"),
    "rippled": ("M0,66 C-40,60 -54,84 -46,106 C-59,116 -56,134 -49,142 C-62,154 -60,172 -52,180 C-64,194 -56,218 -44,224 C-32,228 -22,216 -18,200 L18,200 "
                "C22,216 32,228 44,224 C56,218 64,194 52,180 C60,172 62,154 49,142 C56,134 59,116 46,106 C54,84 40,60 0,66Z",
                "M-39,92 C-49,112 -37,126 -45,144 C-54,162 -41,178 -50,210 M-31,128 C-38,146 -28,160 -35,178 C-40,192 -34,204 -38,216"),
    "plaits": ("M0,66 C-42,62 -46,98 -42,124 C-41,138 -38,146 -30,152 L30,152 C38,146 41,138 42,124 C46,98 42,62 0,66Z", "M-36,96 C-41,116 -36,134 -32,146")}
CUTS = {
    "bob": ("M0,70 C-42,68 -46,100 -44,128 C-44,146 -46,156 -36,164 C-26,168 -20,160 -20,150 L20,150 C20,160 26,168 36,164 C46,156 44,146 44,128 "
            "C46,100 42,68 0,70Z", "M-37,100 C-41,126 -40,144 -32,160"),
    "rippled": ("M0,70 C-40,66 -52,86 -45,105 C-56,114 -53,130 -47,137 C-56,148 -48,164 -36,165 C-26,166 -20,158 -20,150 L20,150 C20,158 26,166 36,165 "
                "C48,164 56,148 47,137 C53,130 56,114 45,105 C52,86 40,66 0,70Z", "M-38,98 C-46,112 -36,124 -42,138 C-46,148 -38,154 -36,160"),
    "short": ("M0,70 C-40,68 -42,98 -38,126 L-30,132 L30,132 L38,126 C42,98 40,68 0,70Z", "M-36,98 L-35,124")}
BEARDS = {
    "long": ("M-33,112 C-32,140 -24,138 -14,139 Q0,146 14,139 C24,138 32,140 33,112 C40,150 36,186 16,208 Q6,216 0,228 Q-6,216 -16,208 "
             "C-36,186 -40,150 -33,112Z", "M-28,142 C-28,170 -20,188 -8,206 M-16,152 C-18,174 -10,190 -3,212"),
    "full": ("M-33,110 C-33,138 -25,137 -14,139 Q0,146 14,139 C25,137 33,138 33,110 C48,138 46,182 20,194 Q0,204 -20,194 C-46,182 -48,138 -33,110Z",
             "M-34,140 q4,8 -2,14 M-28,160 q7,5 4,14 M-14,160 q6,7 1,15 M-20,180 q7,2 9,9 M-3,172 q5,6 0,14"),
    "pointed": ("M-31,126 C-27,142 -18,140 -13,140 Q0,146 13,140 C18,140 27,142 31,126 C31,150 15,166 0,200 C-15,166 -31,150 -31,126Z",
                "M-18,150 C-14,164 -6,172 -2,188"),
    "forked": ("M-33,112 C-32,140 -24,138 -14,139 Q0,146 14,139 C24,138 32,140 33,112 C43,148 42,184 26,216 C15,208 7,198 0,182 C-7,198 -15,208 -26,216 "
               "C-42,184 -43,148 -33,112Z", "M-30,142 C-34,168 -30,188 -26,206 M-18,152 C-20,172 -20,186 -18,200")}
DROOPING = "M0,138 C-10,133 -22,138 -32,150 C-22,152 -8,152 0,143Z"
CURLED = "M0,138 C-10,133 -20,140 -28,137 C-34,134 -36,127 -31,124 C-35,138 -28,147 -18,147 C-10,147 -4,146 0,143Z"
CROWNS = {
    "points": ("M-38,84 L-48,36 L-28,54 L-20,24 L-6,50 L0,14 L6,50 L20,24 L28,54 L48,36 L38,84 Q0,68 -38,84Z", ((48, 34), (20, 22)), "cross"),
    "arched": ("M-38,84 L-40,58 C-54,26 -24,8 -4,13 L-4,22 C-24,20 -40,34 -29,58 L-5,56 L-5,13 L5,13 L5,56 L29,58 C40,34 24,20 4,22 L4,13 "
               "C24,8 54,26 40,58 L38,84 Q0,68 -38,84Z", ((44, 38), (30, 20)), "orb"),
    "fleur": ("M-38,84 L-44,52 C-52,46 -48,34 -38,38 C-38,26 -26,30 -29,44 L-16,56 L-7,38 C-16,31 -10,16 0,10 C10,16 16,31 7,38 L16,56 L29,44 "
              "C26,30 38,26 38,38 C48,34 52,46 44,52 L38,84 Q0,68 -38,84Z", ((20, 52),), "none"),
    "battlements": ("M-38,84 L-45,32 L-32,30 L-30,44 L-20,43 L-21,27 L-7,26 L-7,41 L7,41 L7,26 L21,27 L20,43 L30,44 L32,30 L45,32 L38,84 "
                    "Q0,68 -38,84Z", ((38, 25), (14, 21)), "none"),
    "spires": ("M-38,80 C-40,62 -46,52 -50,40 L-30,56 L-18,30 L-8,54 L0,20 L8,54 L18,30 L30,56 L50,40 C46,52 40,62 38,80 Q0,62 -38,80Z",
               ((18, 28), (50, 38)), "jewel"),
    "tiara": ("M-37,82 C-39,72 -41,66 -43,58 C-31,61 -21,56 -15,46 C-11,38 -7,32 0,20 C7,32 11,38 15,46 C21,56 31,61 43,58 C41,66 39,72 37,82 "
              "Q0,64 -37,82Z", ((43, 56), (15, 43)), "jewel")}


class Figure:
    """Draws one court card's bust round x = 0, its face about 90 high, in a deck's style."""

    def __init__(self, rank, suit, style):
        self.rank, self.suit, self.style = rank, suit, style
        self.traits = TRAITS[rank + suit]
        self.line, self.width, self.gold = style["line"], style["width"], style["gold"]
        self.hair, self.strand = style["hair"][self.traits["hair"]]
        self.skin = style["skins"][self.traits["skin"]]
        self.robe, self.trim = style["robes"][suit]

    def piece(self, d, fill, width=1.0):
        return path(d, fill, self.line, self.width * width)

    def strands(self, d):
        return path(d, "none", self.strand, self.width * 0.7)

    def shade(self, d, much=1.0):
        return path(d, self.style["shade"], more=f'opacity="{self.style["shading"] * much}"')

    def gem(self, x, y, r, fill):
        return circle(x, y, r, fill, self.line, self.width * 0.55)

    def emblem(self, x, y, size, turn=0):
        return moved(f"translate({x},{y}) rotate({turn}) scale({size / 100})", path(SUITS[self.suit], self.style["pip"](self.suit)))

    def draw(self):
        order = (self.behind, self.back_hair, self.neck, self.clothes, self.collar, self.brooch, self.face, self.whiskers, self.front_hair, self.headwear, self.held)
        return "".join(step() for step in order)

    def back_hair(self):
        if self.rank == "K":
            shape = KINGS_HAIR
        else:
            shape = (LOCKS if self.rank == "Q" else CUTS)[self.traits.get("locks") or self.traits["cut"]]
        out = self.piece(shape[0], self.hair) + both_sides(self.strands(shape[1]))
        if self.traits.get("locks") == "plaits":
            out += self.plaits()
        return out

    def plaits(self):
        out = ""
        for k in range(7):
            y = 152 + k * 15
            out += both_sides(moved(f"translate(-46,{y}) rotate({24 if k % 2 else -24})", f'<ellipse rx="{12 - k * 0.6}" ry="10" fill="{self.hair}" stroke="{self.line}" '
                                    f'stroke-width="{self.width}"/>'))
        return out + both_sides(self.piece("M-53,252 h14 l3,16 l-10,-5 l-10,5Z", self.style["gem"], 0.8))

    def neck(self):
        return self.piece("M-15,146 L-16,190 Q0,206 16,190 L15,146Z", self.skin) + self.shade("M-15,150 Q0,178 15,150 L16,172 Q0,186 -15,170Z")

    def clothes(self):
        inside = f"robe{self.rank}{self.suit}"
        body = self.style["weave"](self.suit) + self.piece("M-26,176 L-50,196 L-18,344 L18,344 L50,196 L26,176 Q0,206 -26,176Z", self.trim)
        body += self.shade("M0,150 L0,345 L130,345 L130,150Z", 0.8)
        body += both_sides(path("M-74,212 C-66,250 -70,300 -78,340 M-90,228 C-88,270 -92,300 -98,340", "none", self.line, self.width * 0.8))
        return self.piece(ROBE, self.robe) + f'<clipPath id="{inside}"><path d="{ROBE}"/></clipPath><g clip-path="url(#{inside})">{body}</g>'

    def collar(self):
        return {"K": self.ermine, "Q": self.neckline, "J": self.ruff}[self.rank]()

    def ermine(self):
        out = self.piece("M-22,182 C-58,188 -88,198 -98,226 C-80,226 -66,222 -56,226 L-22,316 L-8,316 L-24,214 Q0,226 24,214 L8,316 L22,316 L56,226 "
                         "C66,222 80,226 98,226 C88,198 58,188 22,182 Q0,212 -22,182Z", self.style["fur"])
        for x, y in ((-76, 212), (-54, 206), (-38, 222), (-30, 246), (-22, 272), (-17, 298), (-36, 200)):
            out += both_sides(path(f"M{x},{y} l-2.5,8 l2.5,-2 l2.5,2Z", self.style["spot"]))
        return out

    def neckline(self):
        pearl = self.style["pearl"]
        out = self.piece("M-20,182 C-44,190 -60,196 -66,206 L-30,234 Q0,252 30,234 L66,206 C60,196 44,190 20,182 Q0,210 -20,182Z", self.skin)
        out += self.shade("M0,196 L0,244 Q18,244 30,234 L66,206 C60,196 44,190 20,182 Q12,194 0,196Z", 0.8)
        out += self.piece("M-70,204 L-30,231 Q0,249 30,231 L70,204 L74,212 L32,241 Q0,260 -32,241 L-74,212Z", self.gold, 0.8)
        for i in range(-3, 4):
            out += self.gem(i * 8.6, round(209 - abs(i) ** 1.7 * 1.9, 2), 3.2, pearl)
        return out + self.piece("M0,210 L5,219 L0,229 L-5,219Z", self.style["gem"], 0.6)

    def ruff(self):
        out = ""
        for i in range(-4, 5):
            out += moved(f"translate(0,150) rotate({-i * 13})", self.piece("M-7,26 L-9,47 Q0,55 9,47 L7,26Z", self.style["lace"], 0.7)
                         + path("M0,30 L0,48", "none", self.line, self.width * 0.4))
        return out + "".join(self.gem(0, y, 4, self.gold) for y in (296, 314, 332))

    def brooch(self):
        y = {"K": 268, "Q": 282, "J": 262}[self.rank]
        return self.gem(0, y, 27, self.gold) + self.gem(0, y, 23, self.style["disc"]) + self.emblem(0, y, 33)

    def face(self):
        style, woman = self.style, self.rank == "Q"
        out = self.piece(FACE, self.skin) + self.shade("M1,76 L1,110 L8,131 L1,136 L1,164 C22,156 32,128 32,100 C32,84 18,78 1,76Z")
        if self.rank != "K" and style["cheek"]:
            out += both_sides(circle(-18, 132, 7, style["cheek"], more='opacity=".35"'))
        brow = {"K": 3.4, "Q": 1.8, "J": 2.6}[self.rank]
        for side in (-1, 1):
            x = side * 14
            out += path(f"M{x - 8},113 Q{x},105 {x + 8},112 Q{x},118 {x - 8},113Z", style["eye"]) + circle(x, 112, 3.5, style["iris"]) + circle(x - 1, 110.8, 1, style["eye"])
            out += path(f"M{x - 9},113 Q{x},{104 if woman else 105} {x + 9},112", "none", style["feature"], max(1.6, self.width * (1.2 if woman else 0.9)))
            out += path(f"M{x - side * 9},{100 if woman else 101} Q{x + side},{92 if woman else 94} {x + side * 11},{99 if woman else 101}", "none", self.brow(), brow)
        out += path("M3,110 L8,130 Q3,136 -4,133", "none", style["feature"], max(1.3, self.width * 0.7))
        if self.rank == "K":
            return out
        lips = "M-9,147 Q-4,142.5 0,145 Q4,142.5 9,147 Q0,155 -9,147Z" if woman else "M-9,147 Q0,150 10,145 Q3,154 -9,147Z"
        return out + path(lips, style["lip"])

    def brow(self):
        return self.strand if self.traits["hair"] in ("grey", "fair") else self.hair

    def whiskers(self):
        kind = self.traits.get("face")
        if kind == "moustache":
            return both_sides(path("M0,140 C-5,136 -9,139 -14,143 C-10,144 -4,143 0,142Z", self.brow()))
        if kind == "goatee":
            return path("M-6,154 Q0,151 6,154 L3,166 L0,170 L-3,166Z", self.hair, self.line, self.width * 0.5)
        if self.rank != "K":
            return ""
        shape, strands = BEARDS[self.traits["beard"]]
        moustache = CURLED if self.traits["beard"] == "pointed" else DROOPING
        return (self.piece(shape, self.hair) + both_sides(self.strands(strands)) + path("M-7,148 Q0,153 7,148 Q0,157 -7,148Z", self.style["lip"])
                + both_sides(self.piece(moustache, self.hair, 0.8)))

    def front_hair(self):
        if self.rank == "Q":
            drops = self.gem(-36, 140, 3.6, self.style["pearl"]) + self.piece("M-36,146 l-3.5,8 l3.5,5 l3.5,-5Z", self.style["gem"], 0.5)
            return both_sides(self.piece("M0,74 C-20,74 -36,90 -35,124 C-44,104 -42,70 0,66Z", self.hair, 0.9) + drops)
        if self.rank == "J" and not self.helmeted():
            return both_sides(self.piece("M0,74 C-16,76 -30,84 -34,118 C-42,96 -38,74 0,68Z", self.hair, 0.9))
        return ""

    def helmeted(self):
        return self.rank == "J" and self.suit in self.style["helmets"]

    def headwear(self):
        if self.rank != "J":
            return self.crown()
        if self.helmeted():
            return self.helmet()
        return {"beret": self.beret, "tall": self.tall_hat, "peaked": self.peaked_hat, "bonnet": self.bonnet}[self.traits["hat"]]()

    def crown(self):
        style, king = self.style, self.rank == "K"
        shape, balls, top = CROWNS[self.traits["crown"]]
        out = self.piece("M-33,62 C-44,28 -18,16 0,22 C18,16 44,28 33,62Z", self.robe) if king else ""
        out += self.piece(shape, self.gold) + self.piece("M-39,86 L-41,72 Q0,54 41,72 L39,86 Q0,69 -39,86Z", self.gold, 0.8)
        for x, y in balls:
            out += self.gem(-x, y, 4, style["pearl"]) + self.gem(x, y, 4, style["pearl"])
        out += both_sides(self.gem(-24, 70, 3.4, style["gem2"])) + self.piece("M0,57 l6,7.5 l-6,7.5 l-6,-7.5Z", style["gem"], 0.6)
        if top == "jewel":
            return out + self.gem(0, 18, 5, style["gem"])
        if top == "none":
            return out
        cross = "M0,2 v18 M-7,9 h14" if top == "cross" else "M0,-6 v12 M-5,-1 h10"
        out += path(cross, "none", self.line, self.width * 2.2 + 1.6) + path(cross, "none", style["gilt"], self.width * 0.9 + 1.6)
        return out + (self.gem(0, 11, 5.5, self.gold) if top == "orb" else "")

    def helmet(self):
        style = self.style
        out = self.piece("M-38,166 C-46,120 -46,58 0,48 C46,58 46,120 38,166 L26,160 C34,130 36,100 28,90 Q0,74 -28,90 C-36,100 -34,130 -26,160Z", style["steel"])
        out += self.piece("M-42,92 C-40,70 -24,62 0,60 C24,62 40,70 42,92 L30,86 Q0,72 -30,86Z", style["dark_steel"])
        out += both_sides(self.gem(-40, 92, 4, self.gold)) + self.piece("M-3,48 L0,30 L3,48Z", self.gold)
        out += self.piece("M0,40 C-8,10 30,-6 62,18 C78,32 76,56 70,70 C66,44 44,30 20,36 C10,38 4,42 0,48Z", self.trim)
        return out + path("M8,34 C26,14 50,18 66,42", "none", self.line, self.width * 0.6)

    def feather(self, how):
        return moved(how, self.piece("M30,58 C44,20 78,14 92,34 C98,48 88,66 76,74 C84,54 74,40 62,42 C48,44 42,54 36,66Z", self.style["feather"])
                     + path("M36,60 C50,34 70,26 86,44 M58,32 l2,10 M70,28 l0,11 M82,34 l-5,9", "none", self.line, self.width * 0.6))

    def beret(self):
        out = self.piece("M-50,76 C-54,50 -34,34 -4,36 C26,30 52,44 50,70 C30,62 -20,64 -50,76Z", self.robe)
        out += self.piece("M-56,82 C-40,62 30,56 58,72 C60,78 56,80 50,79 C20,70 -26,74 -50,88 C-56,90 -58,86 -56,82Z", self.trim)
        return out + self.feather("translate(0,0)") + self.gem(34, 64, 6, self.gold) + self.gem(34, 64, 2.6, self.style["gem"])

    def tall_hat(self):
        out = self.feather("translate(-14,-26) rotate(8)") + self.piece("M-33,76 L-31,28 C-20,14 20,12 33,26 L34,76 Q0,58 -33,76Z", self.robe)
        out += self.piece("M-60,80 C-40,60 40,60 60,80 C48,92 36,76 0,75 C-36,76 -48,92 -60,80Z", self.trim)
        return out + self.piece("M-33,64 Q0,46 34,64 L34,54 Q0,37 -32,54Z", self.gold, 0.8) + self.gem(0, 50, 5, self.style["gem"])

    def peaked_hat(self):
        out = self.feather("translate(-46,-4) rotate(6)")
        out += self.piece("M46,80 C34,42 -8,22 -66,62 C-72,66 -74,74 -66,76 C-40,68 -20,70 0,74 C20,74 36,84 46,80Z", self.robe)
        return out + self.piece("M50,84 C30,66 -26,60 -68,74 C-52,84 -22,78 0,81 C22,82 40,94 50,84Z", self.trim) + self.gem(-14, 50, 5.5, self.gold)

    def bonnet(self):
        """A soft low crown in a turned-up brim, slashed to show its lining."""
        out = self.feather("translate(-22,-14) rotate(-4)") + self.piece("M-36,62 C-44,30 -18,20 2,24 C26,18 48,32 38,62 Q0,46 -36,62Z", self.robe)
        out += self.strands("M-16,30 Q-20,42 -18,52 M12,28 Q16,40 15,50")
        out += self.piece("M-50,84 C-58,72 -56,58 -46,54 Q0,34 48,54 C58,58 60,72 52,84 Q0,54 -50,84Z", self.trim)
        out += both_sides(self.piece("M-38,60 L-31,57 L-34,71 L-41,75Z", self.robe, 0.7))
        return out + self.gem(0, 55, 6, self.gold) + self.gem(0, 55, 2.8, self.style["gem"])

    def behind(self):
        style, prop, out = self.style, self.prop(), ""
        if self.rank == "Q" and style["fan"]:
            for a in range(-72, 73, 16):
                out += moved(f"translate(0,178) rotate({a})", self.piece("M-10,0 L-15,-112 Q0,-128 15,-112 L10,0Z", style["lace"], 0.7) + self.gem(0, -112, 3.4, self.gold))
        held = {"sword": self.blade, "dagger": self.blade, "sceptre": self.sceptre, "staff": self.sceptre, "axe": self.axe, "halberd": self.halberd}.get(prop)
        return out + (moved("translate(-84,0)", held()) if held else "")

    def prop(self):
        return "halberd" if self.helmeted() else self.style["props"].get(self.rank + self.suit, self.traits["prop"])

    def blade(self):
        top = 40 if self.rank == "K" else 128
        return self.piece(f"M-5,{top} L0,{top - 14} L5,{top} L5,240 L-5,240Z", self.style["steel"]) + path(f"M0,{top} V236", "none", self.line, self.width * 0.6)

    def sceptre(self):
        top = 130
        head = self.gem(0, top, 19, self.gold) + self.gem(0, top, 15, self.style["disc"]) + self.emblem(0, top, 20)
        return self.piece("M-3.5,146 H3.5 V340 H-3.5Z", self.gold) + head + self.gem(0, top + 24, 5, self.gold)

    def axe(self):
        out = self.piece("M-3.5,112 H3.5 V340 H-3.5Z", self.style["wood"])
        return out + self.piece("M3,122 C14,122 20,112 30,104 C38,122 38,150 30,168 C20,158 14,150 3,150Z", self.style["steel"]) + self.piece(
            "M-3,126 L-16,136 L-3,146Z", self.style["dark_steel"]) + self.gem(0, 112, 5, self.gold)

    def halberd(self):
        out = self.piece("M-3,120 H3 V340 H-3Z", self.style["wood"]) + self.piece("M0,112 L7,136 L0,152 L-7,136Z", self.style["steel"])
        return out + self.piece("M4,148 C24,136 32,152 28,174 C21,166 12,168 4,172Z", self.style["dark_steel"]) + self.piece("M-4,152 L-20,160 L-4,168Z", self.style["dark_steel"])

    def hand(self, x, y):
        out = self.piece(f"M{x - 13},{y - 8} C{x - 15},{y - 16} {x + 13},{y - 16} {x + 13},{y - 7} L{x + 13},{y + 10} C{x + 11},{y + 18} {x - 11},{y + 18} "
                         f"{x - 13},{y + 10}Z", self.skin)
        return out + path(f"M{x - 12},{y - 2} h14 M{x - 12},{y + 5} h14", "none", self.line, self.width * 0.6)

    def held(self):
        prop = self.prop()
        if prop in ("sword", "dagger"):
            grip = self.piece("M-110,238 h52 v9 h-52Z", self.gold) + self.piece("M-89,246 h10 v34 h-10Z", self.style["wood"]) + self.gem(-84, 286, 7, self.gold)
            return grip + self.hand(-84, 262)
        if prop in ("sceptre", "staff", "axe", "halberd"):
            shaft = self.gold if prop in ("sceptre", "staff") else self.style["wood"]
            return self.piece("M-87.5,214 h7 V340 h-7Z", shaft) + self.hand(-84, 262)
        return getattr(self, prop)()

    def orb(self):
        ball = circle(-80, 234, 21, self.gold, self.line, self.width) + path("M-100,230 Q-80,240 -60,230 M-80,213 V236", "none", self.line, self.width * 0.8)
        cross = path("M-80,214 v-18 M-88,203 h16", "none", self.line, self.width * 2.2 + 2) + path("M-80,214 v-18 M-88,203 h16", "none", self.style["gilt"], self.width + 1.6)
        return cross + ball + self.gem(-80, 239, 4, self.style["gem"]) + self.hand(-80, 264)

    def tankard(self):
        out = self.piece("M-58,236 h16 q8,0 8,10 v24 q0,10 -8,10 h-16", "none", 2.6) + self.piece("M-104,226 h48 v66 h-48Z", self.style["wood"])
        out += path("M-92,230 v58 M-80,230 v58 M-68,230 v58", "none", self.line, self.width * 0.7)
        out += self.piece("M-106,240 h52 v6 h-52Z M-106,276 h52 v6 h-52Z", self.gold, 0.8)
        return out + self.piece("M-108,228 C-114,214 -98,208 -94,214 C-90,202 -72,202 -70,212 C-62,204 -48,212 -52,228 Q-58,236 -62,228 Q-70,240 -78,228 "
                                "Q-90,238 -108,228Z", self.style["lace"])

    def stem(self):
        line = "M66,330 C74,300 80,280 82,254"
        return path(line, "none", self.line, self.width + 4) + path(line, "none", self.style["leaf"], self.width + 1) + self.piece(
            "M76,292 C92,284 102,290 106,300 C94,304 82,302 76,292Z", self.style["leaf"], 0.7)

    def rose(self):
        petals = "M82,240 m-5,0 a5,5 0 1 1 8,4 a10,10 0 1 1 -12,-10 a14,14 0 0 1 22,4"
        return self.stem() + circle(82, 240, 18, self.style["rose"], self.line, self.width) + path(petals, "none", self.line, self.width * 0.8)

    def sprig(self):
        leaves = "".join(circle(x, y, 13, self.style["clover"], self.line, self.width) for x, y in ((82, 222), (68, 243), (96, 243)))
        return moved("translate(-10,0)", self.stem() + leaves + path("M82,240 V218 M80,243 L66,243 M84,243 L98,243", "none", self.line, self.width * 0.6))

    def goblet(self):
        cup = "M62,212 H102 C104,236 94,250 85,253 L85,272 L98,280 H66 L79,272 L79,253 C70,250 60,236 62,212Z"
        return self.piece(cup, self.gold) + self.gem(82, 231, 5, self.style["gem"]) + self.hand(82, 266)

    def mirror(self):
        out = self.piece("M78,252 h8 v44 h-8Z", self.gold) + circle(82, 230, 24, self.gold, self.line, self.width) + circle(82, 230, 17, self.style["steel"], self.line, self.width * 0.7)
        return out + path("M72,232 L84,219 M78,240 L94,223", "none", self.style["lace"], 2.4) + self.hand(82, 276)

    def letter(self):
        sheet = box(-22, -17, 44, 32, self.style["lace"], self.line, self.width * 0.9, 2) + path("M-22,-16 L0,3 L22,-16", "none", self.line, self.width * 0.7)
        return moved("translate(-78,240) rotate(-12)", sheet + self.gem(0, 3, 6.5, self.style["gem"])) + self.hand(-78, 268)

    def cards(self):
        out = ""
        for turn in (-26, -6, 14):
            out += moved(f"translate(-76,286) rotate({turn})", box(-15, -56, 30, 44, self.style["lace"], self.line, self.width * 0.8, 3) + self.emblem(0, -34, 17))
        return out + self.hand(-76, 280)
