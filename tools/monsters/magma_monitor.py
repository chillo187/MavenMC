"""The Magma Monitor of True Monsters (owner concept sheet "Feuerwaran"): model, textures and animations in one place.

  python3 tools/monsters/magma_monitor.py            writes the textures, the Java layer and the Java animations
  python3 tools/monsters/magma_monitor.py preview [dir]   also writes preview sheets (rest views, animation frames)

Model after the concept's turnaround: skull with a sloped brow plate over recessed glowing eyes, a nose bridge, snout
with nose pad and nostrils, lower jaw with teeth, two-step bone horns, a neck with an orange dewlap, a torso of chest
and hips with a spine ridge, belly scutes and stepped dorsal spikes, upright legs of thigh, shin and paw with three
separate two-step claws, and a tail of four tapering segments.
"""
import math
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import monsterkit as mk  # noqa: E402
from monsterkit import B, D, Part, hash01  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
MOD = ROOT / "minecraft/mods/monsters/src"
ASSETS = MOD / "main/resources/assets/true_monsters/textures"
CLIENT = MOD / "client/java/net/mavenmc/monsters/client/magmamonitor"
TEX_W, TEX_H = 128, 128


# ================================================================ model

def _leg(prefix, side, parent, pivot, front):
    """Thigh, shin and paw of one leg; side -1 = right (model -x), +1 = left. Sturdy like the concept's columns, but
    jointed: front legs carry the elbow slightly back, hind legs the knee slightly forward, the paw stays flat. Three
    separate claws per paw, each a thick base and a smaller tip."""
    xs = -2 if side > 0 else -3
    claws = []
    for cx in (-2.25, -0.5, 1.25):
        claws += [B(cx, 0, -6, 1, 2, 2, "claw", "claw", (0.2, 0, 0)),
                  B(cx, 1, -7, 1, 1, 1, "claw_tip", "claw_tip", (0.05, 0, 0))]
    if front:
        thigh = Part(prefix + "_leg", parent, pivot, (0.08, 0, -side * 0.04), [B(xs, -1, -3, 5, 6, 6, "leg")])
        shin = Part(prefix + "_shin", prefix + "_leg", (side * 0.5, 4.5, 0), (-0.16, 0, 0),
                    [B(-2, -1, -2.5, 4, 6, 5, "shin")])
        paw = Part(prefix + "_paw", prefix + "_shin", (0, 4.6, 0), (0.08, 0, side * 0.04),
                   [B(-2.5, 0, -4, 5, 2, 7, "paw")] + claws)
    else:
        thigh = Part(prefix + "_leg", parent, pivot, (-0.14, 0, -side * 0.04), [B(xs, -1, -3.5, 5, 6, 7, "leg")])
        shin = Part(prefix + "_shin", prefix + "_leg", (side * 0.5, 4.5, 0), (0.28, 0, 0),
                    [B(-2, -1, -2.5, 4, 6, 5, "shin")])
        paw = Part(prefix + "_paw", prefix + "_shin", (0, 4.6, 0), (-0.14, 0, side * 0.04),
                   [B(-2.5, 0, -4, 5, 2, 7, "paw")] + claws)
    return [thigh, shin, paw]


def build():
    parts = [
        Part("body", "root", (0, 12.5, 3)),
        Part("chest", "body", (0, 0, -1), boxes=[
            B(-5.5, -5.5, -9, 11, 10, 12, "torso"),            # shoulders: world y 7..17
            B(-2, -6.5, -9, 4, 1, 12, "ridge"),
            B(-4, 4.5, -9, 8, 1, 6, "scute"), B(-4, 4.5, -3, 8, 1, 6, "scute"),
            B(-1, -8.5, -8, 2, 2, 2, "bone", "spike_low_a"), B(-1, -10.5, -6, 2, 4, 2, "bone", "spike_tall_a"),
            B(-1, -8.5, -1, 2, 2, 2, "bone", "spike_low_a"), B(-1, -10.5, 1, 2, 4, 2, "bone", "spike_tall_a"),
        ]),
        Part("hips", "body", (0, 0, 1), boxes=[
            B(-5, -4, -1, 10, 9, 10, "torso"),                 # world y 8.5..17.5
            B(-2, -5, 2, 4, 1, 7, "ridge"),
            B(-4, 5, -1, 8, 1, 5, "scute"), B(-4, 5, 4, 8, 1, 5, "scute"),
            B(-1, -6, 3, 2, 1, 2, "bone", "spike_low_b"), B(-1, -8, 5, 2, 3, 2, "bone", "spike_tall_b"),
        ]),
        Part("neck", "chest", (0, -0.4, -9), (-0.15, 0, 0), [
            B(-4, -4, -5, 8, 7, 6, "neck"),
            B(-3, 3.5, -4.5, 6, 2, 5, "dewlap"),
        ]),
        Part("head", "neck", (0, -0.4, -2.5), (0.15, 0, 0), [
            B(-5, -4, -8, 10, 7, 8, "skull"),
            B(-2, -4, -10, 4, 2, 2, "bridge"),
            B(-3, -2, -14, 6, 5, 6, "snout"),
            B(-2, -3, -14, 4, 1, 2, "nosepad"),
            B(-4, 3, -4, 8, 2, 4, "jowl"),
        ] + [B(x, 2.75, z, 1, 1, 1, "tooth", "tooth") for x in (-2.75, 1.75) for z in (-12.75, -10.75, -8.75)]),
        Part("brow", "head", (0, -4, -2), (0.08, 0, 0), [
            B(-5.5, -2, -7, 11, 2, 9, "brow"),
            B(-1, -4, -3, 2, 2, 2, "crest_dark"),
            B(-1, -3, -5, 2, 1, 2, "crest_hot"),
        ]),
        Part("left_horn", "head", (3.5, -5.5, -1.5), (-0.04, 0, 0.12), [
            B(-2, -4, -2, 3, 4, 3, "bone"), B(-1, -7, 0, 3, 6, 3, "bone"),
        ]),
        Part("right_horn", "head", (-3.5, -5.5, -1.5), (-0.04, 0, -0.12), [
            B(-1, -4, -2, 3, 4, 3, "bone"), B(-2, -7, 0, 3, 6, 3, "bone"),
        ]),
        Part("jaw", "head", (0, 3, -5), boxes=[
            B(-3, 0, -8, 6, 2, 8, "jaw"),
        ] + [B(x, -0.75, z, 1, 1, 1, "tooth", "tooth") for x in (-2.75, 1.75) for z in (-7, -5, -3)]
          + [B(x, -0.75, -7.75, 1, 1, 1, "tooth", "tooth") for x in (-1.5, 0.5)]),
        Part("tail_base", "hips", (0, 0, 8.5), (-0.04, 0, 0), [
            B(-4, -3, 0, 8, 7, 7, "tail"),
            B(-1, -4, 1, 2, 1, 2, "bone", "spike_low_b"), B(-1, -6, 3, 2, 3, 2, "bone", "spike_tall_b"),
        ]),
        Part("tail_mid", "tail_base", (0, 0.25, 6.5), boxes=[
            B(-3.5, -2.5, 0, 7, 6, 7, "tail"),
            B(-1, -3.5, 1, 2, 1, 2, "bone", "spike_low_b"), B(-1, -4.5, 3, 2, 2, 2, "bone", "spike_tall_c"),
        ]),
        Part("tail_end", "tail_mid", (0, 0.5, 6.5), (0.04, 0, 0), [
            B(-2.5, -2, 0, 5, 5, 6, "tail"),
            B(-0.5, -3, 1, 1, 1, 2, "bone", "spike_low_d"), B(-0.5, -4, 3, 1, 2, 2, "bone", "spike_tall_d"),
        ]),
        Part("tail_tip", "tail_end", (0, 0.5, 5.5), (0.08, 0, 0), [
            B(-2, -1.5, 0, 4, 4, 5, "tail"),
            B(-1, -0.5, 5, 2, 3, 4, "tail"),
            B(-0.5, -2.5, 1.5, 1, 1, 2, "bone", "spike_low_d"),
        ]),
    ]
    parts += _leg("right_front", -1, "chest", (-6.5, 0, -6), True)
    parts += _leg("left_front", 1, "chest", (6.5, 0, -6), True)
    parts += _leg("right_hind", -1, "hips", (-6, 0, 6), False)
    parts += _leg("left_hind", 1, "hips", (6, 0, 6), False)
    _stand_on_ground(parts)
    mk.pack(parts, TEX_W, TEX_H)
    return parts


def _stand_on_ground(parts):
    """Moves each leg's shoulder/hip up or down so the paw's sole is exactly on the ground (y = 24)."""
    mats = mk.matrices(parts)
    by_name = {p.name: p for p in parts}
    for prefix in ("right_front", "left_front", "right_hind", "left_hind"):
        paw = by_name[prefix + "_paw"]
        sole = mk.apply(mats[paw.name], (0, 2, -1))[1]
        leg = by_name[prefix + "_leg"]
        leg.pivot = (leg.pivot[0], round(leg.pivot[1] + 24 - sole, 2), leg.pivot[2])


# ================================================================ texture

# Palette sampled from the concept sheet.
BASALT = [(52, 46, 49), (66, 59, 63), (80, 72, 77), (96, 87, 92), (112, 102, 107)]
CHARCOAL = [(32, 28, 30), (40, 35, 37), (48, 42, 44)]
HALO = (96, 38, 32)
LAVA = (248, 104, 10)
LAVA_HI = (253, 148, 14)
LAVA_CORE = (255, 208, 44)
EMBER = (206, 44, 34)
EMBER_DARK = (140, 30, 28)
BONE = [(246, 238, 212), (236, 224, 190), (220, 204, 166), (196, 178, 140), (164, 146, 112)]
EYE = (252, 210, 24)
EYE_HI = (255, 244, 150)
SCUTE = [(255, 176, 84), (246, 150, 62), (226, 124, 50), (196, 100, 44)]
SOCKET = (22, 16, 18)
BLACK = (14, 12, 13)
LIP = (44, 22, 24)
MOUTH = (58, 14, 16)
GUM = (132, 28, 30)
TONGUE = (220, 74, 40)

SMALL = mk.Voronoi3(11, 2.2)    # blotches of the basalt plates
MID = mk.Voronoi3(12, 3.4)      # runs of one colour along a crack
CRACKS = mk.Voronoi3(13, 7.0, (2.9, 3.7, 1.3))   # the lava crack network (borders of these cells)
# Share of the crack network's borders that glow, per material (an open, branching network like the concept).
KEEP = {"torso": 0.55, "tail": 0.62, "neck": 0.4, "leg": 0.42, "shin": 0.34, "skull": 0.25, "brow": 0.3, "ridge": 0.55, "jowl": 0.2}


class Texel:
    """Everything a painter needs to know about one texel."""
    __slots__ = ("part", "box", "face", "a", "b", "fw", "fh", "local", "world", "crack", "hot", "wide", "rim")


def _plate(t, shift=0.0):
    """Mottled basalt like the concept: blotches of charcoal and a few greys, lighter on top, darker underneath."""
    r = hash01("tone", SMALL.cell(t.world))
    j = hash01("j", t.part, t.box.u, t.face, t.a, t.b)
    if r < 0.24 and shift < 0.3:
        return CHARCOAL[1 + (j < 0.5)]
    centre = 3.9 * max(0.0, (r - 0.24) / 0.76) ** 1.2 + shift + (0.5 if t.face == "top" else 0) \
        - (1.2 if t.face == "bottom" else 0) + (j - 0.5) * 0.8
    return BASALT[min(4, max(0, round(centre)))]


def _scales(t, shift=0.0):
    """Basalt plates with the lava veins of the concept: a hot 1 pixel core (yellow where veins meet, orange, some
    ember red) with a cooler ember red edge beside it on about half of its length, and a faint dark red glow on the
    plates next to it."""
    if t.crack:
        r = hash01("run", MID.cell(t.world))
        if t.hot and r < 0.75:
            return LAVA_CORE, LAVA_CORE
        c = EMBER if r < 0.12 else (LAVA_HI if r < 0.45 else LAVA)
        return c, c
    if t.wide and hash01("wide", MID.cell(t.world)) < 0.36:
        r = hash01("wide2", t.part, t.box.u, t.face, t.a, t.b)
        if r < 0.55:
            return EMBER, EMBER
        if r < 0.8:
            return LAVA, LAVA
        return EMBER_DARK, None
    if t.rim and hash01("halo", t.part, t.box.u, t.face, t.a, t.b) < 0.12:
        return HALO, None
    return _plate(t, shift), None


def _bone(t):
    if t.face == "top":
        return BONE[0 if hash01("b", t.box.u, t.a, t.b) < 0.8 else 1], None
    if t.face == "bottom":
        return BONE[4], None
    row = t.b / max(1, t.fh - 1) if t.fh > 1 else 0.5
    i = 0 if row < 0.25 else (1 if row < 0.7 else 2)
    if hash01("bn", t.box.u, t.face, t.a, t.b) < 0.12:
        i += 1
    return BONE[min(4, i)], None


def _belly_rows(t):
    """Orange scute bands across the belly: every band light at its front edge, dark at its back edge."""
    k = int(math.floor(t.world[2])) % 3
    return SCUTE[(0, 1, 3)[k]], None


def paint_texel(t):
    mat, face = t.box.mat, t.face
    lx, ly, lz = t.local
    if mat in ("torso", "tail"):
        if face == "bottom":
            return _belly_rows(t)
        if face in ("west", "east") or (mat == "tail" and face == "south"):
            # Glowing lower flank of the concept: an orange band along the belly edge, ember red above it in places.
            if t.b == t.fh - 1:
                return SCUTE[1 if hash01("band", t.box.u, t.a) < 0.7 else 0], None
            if t.b == t.fh - 2 and not t.crack:
                r = hash01("band2", MID.cell(t.world))
                if r < 0.35:
                    return EMBER, None
                if r < 0.6:
                    return SCUTE[2], None
        return _scales(t)
    if mat in ("neck", "leg", "shin", "jowl"):
        if face == "bottom":
            return CHARCOAL[0], None
        return _scales(t)
    if mat == "paw":
        if face == "bottom":
            return CHARCOAL[0], None
        c = _plate(t, -0.9)
        return (CHARCOAL[1] if face != "top" and t.b == t.fh - 1 else c), None
    if mat == "ridge":
        return _scales(t, -0.5)
    if mat == "scute":
        if face == "bottom":
            return _belly_rows(t)
        return SCUTE[1 if hash01("sc", t.box.u, t.face, t.a) < 0.6 else 2], None
    if mat == "dewlap":
        if face == "bottom":
            return _belly_rows(t)
        return SCUTE[min(3, t.b + (hash01("dw", t.box.u, t.face, t.a, t.b) < 0.3))], None
    if mat in ("bone", "claw", "claw_tip", "tooth"):
        if mat == "claw_tip" and face in ("north", "top"):
            return BONE[0], None
        return _bone(t)
    if mat == "crest_dark":
        return CHARCOAL[1 if face == "top" else 0], None
    if mat == "crest_hot":
        c = LAVA_HI if face == "top" else (LAVA if face == "north" else EMBER)
        return c, c
    if mat == "brow":
        if face == "bottom":
            return SOCKET, None
        if face == "top":
            return _scales(t, 0.2)
        if abs(lx) > 3.5 and lz < -5 and t.b == 1:
            return EMBER, EMBER                      # the eyes' glow on the brow's edge
        return (_plate(t, 0.3) if t.b == 0 else CHARCOAL[2]), None
    if mat == "bridge":
        if face in ("west", "east"):
            return (HALO if t.b >= 1 and t.a == (t.fw - 1 if face == "west" else 0) else CHARCOAL[0]), None
        return _plate(t, 0.2), None
    if mat == "nosepad":
        return BASALT[3 if face == "top" else 2], None
    if mat == "snout":
        return _snout(t, lx, ly, lz)
    if mat == "jaw":
        return _jaw(t, lx, ly, lz)
    if mat == "skull":
        return _skull(t, lx, ly, lz)
    raise ValueError(mat)


def _snout(t, lx, ly, lz):
    face = t.face
    if face == "bottom":  # palate
        edge = abs(lx) > 2 or lz < -13
        return (GUM if edge else MOUTH), None
    if face == "north":
        if t.b == t.fh - 1:
            return ((112, 26, 26) if abs(lx) < 2 else LIP), None    # mouth line
        if t.b == 2 and abs(lx) == 1.5:
            return BLACK, None                      # nostrils
        return _plate(t, 0.3), None
    if face in ("west", "east"):
        if t.b == t.fh - 1:
            return CHARCOAL[1], None
        return _plate(t, 0.0), None
    return _plate(t, 0.2), None


def _jaw(t, lx, ly, lz):
    face = t.face
    if face == "top":      # mouth floor: gums, tongue, a glow deep in the throat
        if abs(lx) > 2 or lz < -7:
            return GUM, None
        if abs(lx) < 1:
            return (LAVA_HI, LAVA_HI) if lz > -2 else (TONGUE, None)
        return MOUTH, None
    if face == "bottom":
        return _belly_rows(t)
    if t.b == 0:
        return (EMBER if face == "north" or hash01("lip", t.face, t.a) < 0.6 else LAVA), None   # glowing lower lip
    return SCUTE[0 if face == "north" else 1], None


# Eye sockets under the brow: a big yellow glowing eye that wraps around the head's front corner, shadowed at its
# inner top (the angry look of the concept), orange towards the nose, dark red behind, an orange glow on the cheek.
_EYE_FRONT = [[SOCKET, EYE, EYE], [LAVA, EYE_HI, EYE], [None, LAVA, EYE]]                       # inner -> outer
_EYE_SIDE = [[EYE, EYE, LAVA, SOCKET, SOCKET], [EYE_HI, EYE, EYE, EMBER_DARK, SOCKET],
             [EYE, EYE, LAVA, EMBER_DARK, SOCKET]]                                              # front -> back
_CHEEK_FRONT = [[SOCKET, SOCKET], [EMBER, LAVA], [None, EMBER_DARK], [None, None]]              # inner -> outer
_CHEEK_SIDE = [[SOCKET, SOCKET, SOCKET, SOCKET, None, None], [LAVA, LAVA_HI, LAVA, EMBER, None, None],
               [None, EMBER, LAVA, EMBER, EMBER_DARK, None]]                                    # front -> back


def _lit(c):
    return (c, c) if c in (LAVA, LAVA_HI, LAVA_CORE, EYE, EYE_HI, EMBER) else (c, None)


def _skull(t, lx, ly, lz):
    face = t.face
    row = int(ly + 4)            # 0 = top row of the skull
    if face == "north":
        col = int(abs(lx) - 2)   # 0 = next to the nose bridge
        if col >= 0 and row <= 2 and _EYE_FRONT[row][col]:
            return _lit(_EYE_FRONT[row][col])
        if abs(lx) > 3 and row >= 3:
            c = _CHEEK_FRONT[row - 3][int(abs(lx) - 3)]
            if c:
                return _lit(c)
        return _plate(t, -0.4), None
    if face in ("west", "east"):
        col = int(lz + 8)        # 0 = front column
        if col <= 4 and row <= 2:
            return _lit(_EYE_SIDE[row][col])
        if 3 <= row <= 5 and col <= 5:
            c = _CHEEK_SIDE[row - 3][col]
            if c:
                return _lit(c)
        if row == 6:
            return CHARCOAL[1], None
        return _scales(t, -0.2)
    if face == "bottom":
        return (MOUTH if lz < -5 else CHARCOAL[0]), None
    return _scales(t, -0.2)


def paint(parts):
    base = Image.new("RGBA", (TEX_W, TEX_H), (0, 0, 0, 0))
    glow = Image.new("RGBA", (TEX_W, TEX_H), (0, 0, 0, 0))
    mats = mk.matrices(parts)
    painted = set()
    for part in parts:
        m = mats[part.name]
        for box in part.boxes:
            if (box.u, box.v) in painted:
                continue
            painted.add((box.u, box.v))
            keep = KEEP.get(box.mat, 0.0)
            for face, (fu, fv, fw, fh) in mk.face_regions(box).items():
                cells = {}
                if keep:
                    for b in range(-1, fh + 1):
                        for a in range(-1, fw + 1):
                            cells[(a, b)] = CRACKS.cell(mk.apply(m, mk.texel_point(box, face, a, b)))

                def crack(a, b):
                    """A texel is a crack if its right or lower neighbour lies in another cell: 1 pixel wide lines."""
                    me = cells[(a, b)]
                    others = {cells[(a + 1, b)], cells[(a, b + 1)]} - {me}
                    return any(hash01("keep", tuple(sorted((me, o)))) < keep for o in others)

                mask = {(a, b) for b in range(-1, fh) for a in range(-1, fw) if crack(a, b)} if keep else set()
                wide = {(a, b) for b in range(fh) for a in range(fw)
                        if (a, b) not in mask and ((a - 1, b) in mask or (a, b - 1) in mask)}
                for b in range(fh):
                    for a in range(fw):
                        t = Texel()
                        t.part, t.box, t.face, t.a, t.b, t.fw, t.fh = part.name, box, face, a, b, fw, fh
                        t.local = mk.texel_point(box, face, a, b)
                        t.world = mk.apply(m, t.local)
                        t.crack = (a, b) in mask
                        t.hot = t.crack and len({cells[(a + i, b + j)] for i in (0, 1) for j in (0, 1)}) >= 3
                        t.wide = (a, b) in wide
                        t.rim = not t.crack and any((a + i, b + j) in mask or (a + i, b + j) in wide
                                                    for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                        color, light = paint_texel(t)
                        base.putpixel((fu + a, fv + b), color + (255,))
                        if light:
                            glow.putpixel((fu + a, fv + b), light + (255,))
    return base, glow


def spawn_egg():
    """16 x 16 egg in the shape and shading style of the repository's spawn eggs: basalt shell, lava cracks."""
    shape = ["......####......", ".....######.....", "....########....", "...##########...", "...##########...",
             "..############..", "..############..", ".##############.", ".##############.", ".##############.",
             ".##############.", ".##############.", ".##############.", "..############..", "...##########...",
             ".....######....."]
    cracks = {(7, 2), (7, 3), (6, 4), (6, 5), (5, 6), (7, 5), (8, 6), (9, 7), (10, 7), (11, 8), (4, 7), (4, 8),
              (5, 9), (6, 10), (7, 10), (8, 11), (8, 12), (11, 9), (11, 10), (10, 11), (3, 10), (9, 13)}
    core = {(6, 5), (9, 7), (6, 10), (11, 9)}
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(shape):
        for x, ch in enumerate(row):
            if ch != "#":
                continue
            left = x == 0 or row[x - 1] != "#"
            right = x == 15 or row[x + 1] != "#"
            top = y == 0 or shape[y - 1][x] != "#"
            bottom = y == 15 or shape[y + 1][x] != "#"
            if right or bottom:
                c = BLACK
            elif left or top:
                c = CHARCOAL[0]
            elif (x, y) in core:
                c = LAVA_CORE
            elif (x, y) in cracks:
                c = LAVA
            elif x <= 3 or y <= 3:
                c = BASALT[4]
            elif x >= 12 or y >= 13:
                c = BASALT[0]
            else:
                c = BASALT[2] if (x * 7 + y * 3) % 5 else BASALT[1]
            img.putpixel((x, y), c + (255,))
    return img


# ================================================================ animations

def _stride(front, phase, swing=22.0, fold=36.0, steps=16):
    """Keyframes of one leg over a 1 s walk loop. Stance (first half): the thigh swings the paw backwards on the
    ground. Swing (second half): the leg folds - thigh and shin turn against each other, which lifts the paw about
    2 pixels - and travels forward. The paw counter-rotates so its sole stays level, toes slightly down in the air.
    Front legs fold with the elbow going back, hind legs with the knee going forward."""
    thigh, shin, paw = [], [], []
    sign = 1.0 if front else -1.0
    for i in range(steps + 1):
        t = i / steps
        ph = (t - phase) % 1.0
        a = -swing * math.cos(2 * math.pi * ph)
        up = math.sin(math.pi * (ph - 0.5) * 2) if ph > 0.5 else 0.0
        thigh.append((t, a + sign * fold * up, 0, 0))
        shin.append((t, -sign * 2 * fold * up, 0, 0))
        paw.append((t, -a + sign * fold * up + 12.0 * up, 0, 0))
    return thigh, shin, paw


def animations():
    walk = {}
    for prefix, front, phase in (("right_front", True, 0.0), ("left_hind", False, 0.0),
                                 ("left_front", True, 0.5), ("right_hind", False, 0.5)):
        thigh, shin, paw = _stride(front, phase)
        walk[prefix + "_leg"] = {"rot": thigh}
        walk[prefix + "_shin"] = {"rot": shin}
        walk[prefix + "_paw"] = {"rot": paw}
    # Lizard gait: shoulders and hips swing against each other, the head stays steady, the tail trails in a wave.
    walk["chest"] = {"rot": mk.wave(1.0, (0, -3.5, 1.2), fn=math.cos)}
    walk["hips"] = {"rot": mk.wave(1.0, (0, 3.5, -1.2), fn=math.cos)}
    walk["neck"] = {"rot": mk.wave(1.0, (0, 2.0, -0.6), fn=math.cos)}
    walk["head"] = {"rot": mk.wave(1.0, (0, 1.5, -0.6), fn=math.cos)}
    # The body sinks a little when the legs are spread furthest, so the standing paws stay on the ground.
    walk["body"] = {"pos": [(i / 8, 0, -0.25 - 0.25 * math.cos(4 * math.pi * i / 8), 0) for i in range(9)]}
    for name, amp, phase in (("tail_base", 5, 0.1), ("tail_mid", 8, 0.22), ("tail_end", 10, 0.34), ("tail_tip", 12, 0.46)):
        walk[name] = {"rot": mk.wave(1.0, (0, amp, 0), phase, fn=math.cos)}

    idle = {
        "body": {"pos": [(0, 0, 0, 0), (2, 0, -0.3, 0), (4, 0, 0, 0)]},
        "neck": {"rot": mk.wave(4.0, (1.5, 0, 0), 0.05, 8)},
        "head": {"rot": mk.wave(4.0, (-1.5, 0, 0), 0.15, 8)},
        "jaw": {"rot": [(0, 0, 0, 0), (1.6, 0, 0, 0), (2.0, 3, 0, 0), (2.6, 0, 0, 0), (4, 0, 0, 0)]},
        "tail_base": {"rot": mk.wave(4.0, (0, 4, 0), 0.0, 8)},
        "tail_mid": {"rot": mk.wave(4.0, (1, 6, 0), 0.1, 8)},
        "tail_end": {"rot": mk.wave(4.0, (2, 8, 0), 0.2, 8)},
        "tail_tip": {"rot": mk.wave(4.0, (3, 10, 0), 0.3, 8)},
    }

    bite = {
        "neck": {"rot": [(0, 0, 0, 0), (0.15, -12, 0, 0), (0.25, -12, 0, 0), (0.38, 4, 0, 0), (0.55, 2, 0, 0),
                         (0.75, 0, 0, 0)]},
        "head": {"rot": [(0, 0, 0, 0), (0.15, -8, 0, 0), (0.25, -8, 0, 0), (0.38, 3, 0, 0), (0.75, 0, 0, 0)]},
        "jaw": {"rot": [(0, 0, 0, 0), (0.15, 38, 0, 0), (0.3, 40, 0, 0), (0.4, 0, 0, 0), (0.75, 0, 0, 0)]},
        "body": {"pos": [(0, 0, 0, 0), (0.15, 0, 0, 1.0), (0.38, 0, -0.3, -3.0), (0.75, 0, 0, 0)]},
        "chest": {"rot": [(0, 0, 0, 0), (0.15, -4, 0, 0), (0.38, 2, 0, 0), (0.75, 0, 0, 0)]},
        "right_front_leg": {"rot": [(0, 0, 0, 0), (0.15, 6, 0, 0), (0.38, -12, 0, 0), (0.75, 0, 0, 0)]},
        "left_front_leg": {"rot": [(0, 0, 0, 0), (0.15, 6, 0, 0), (0.38, -12, 0, 0), (0.75, 0, 0, 0)]},
        "right_front_paw": {"rot": [(0, 0, 0, 0), (0.15, -2, 0, 0), (0.38, 10, 0, 0), (0.75, 0, 0, 0)]},
        "left_front_paw": {"rot": [(0, 0, 0, 0), (0.15, -2, 0, 0), (0.38, 10, 0, 0), (0.75, 0, 0, 0)]},
        "tail_base": {"rot": [(0, 0, 0, 0), (0.38, 8, 6, 0), (0.75, 0, 0, 0)]},
        "tail_mid": {"rot": [(0, 0, 0, 0), (0.38, 8, 8, 0), (0.75, 0, 0, 0)]},
        "tail_end": {"rot": [(0, 0, 0, 0), (0.38, 6, 10, 0), (0.75, 0, 0, 0)]},
    }

    def hold(value, windup):
        """Wind-up pose at 0.4 s, breath pose from 0.6 s to 2.55 s, back to rest at 3 s."""
        return [(0, 0, 0, 0), (0.4,) + windup, (0.6,) + value, (2.55,) + value, (3.0, 0, 0, 0)]

    breath = {
        "neck": {"rot": [(0, 0, 0, 0), (0.4, -18, 0, 0), (0.6, -2, -7, 0), (1.55, -2, 7, 0), (2.5, -2, -5, 0),
                         (2.75, 0, 0, 0), (3.0, 0, 0, 0)]},
        "head": {"rot": [(0, 0, 0, 0), (0.4, -10, 0, 0), (0.6, -6, -4, 0), (1.55, -6, 4, 0), (2.5, -6, -3, 0),
                         (3.0, 0, 0, 0)]},
        "jaw": {"rot": [(0, 0, 0, 0), (0.4, 16, 0, 0), (0.58, 40, 0, 0), (2.55, 40, 0, 0), (2.85, 5, 0, 0),
                        (3.0, 0, 0, 0)]},
        "body": {"pos": [(0, 0, 0, 0), (0.4, 0, 0.5, 1.5), (0.6, 0, -1.0, -1.0), (2.55, 0, -1.0, -1.0), (3.0, 0, 0, 0)]},
        "chest": {"rot": hold((1, 0, 0), (-5, 0, 0))},
        "right_front_leg": {"rot": hold((-12, 0, -6), (4, 0, 0))},
        "left_front_leg": {"rot": hold((-12, 0, 6), (4, 0, 0))},
        "right_front_shin": {"rot": hold((14, 0, 0), (0, 0, 0))},
        "left_front_shin": {"rot": hold((14, 0, 0), (0, 0, 0))},
        "right_front_paw": {"rot": hold((-2, 0, 6), (-4, 0, 0))},
        "left_front_paw": {"rot": hold((-2, 0, -6), (-4, 0, 0))},
        "tail_base": {"rot": hold((10, 0, 0), (4, 0, 0))},
        "tail_mid": {"rot": hold((10, 0, 0), (2, 0, 0))},
        "tail_end": {"rot": hold((12, 0, 0), (0, 0, 0))},
        "tail_tip": {"rot": hold((14, 0, 0), (0, 0, 0))},
    }
    return [
        {"name": "WALK", "length": 1.0, "loop": True, "bones": walk,
         "doc": "Walk cycle (1 s): diagonal leg pairs, knees and elbows bend while a paw travels forward, shoulders "
                "and hips swing against each other, the tail trails in a wave."},
        {"name": "IDLE", "length": 4.0, "loop": True, "bones": idle,
         "doc": "Calm breathing: body rises and sinks, a small nod, the jaw opens a crack, the tail sways."},
        {"name": "BITE", "length": 0.75, "bones": bite,
         "doc": "Bite: neck rears with the jaw wide open, lunges forward and snaps shut, the front legs reach."},
        {"name": "FIRE_BREATH", "length": 3.0, "bones": breath,
         "doc": "Fire breath (3 s, matches MagmaMonitor.BREATH_TICKS): 0.5 s wind-up with the head raised, then "
                "2 s of fire with the jaw wide open, braced front legs, raised tail and a sweeping head."},
    ]


ANIMATION_DOC = """Keyframe animations of the Magma Monitor (vanilla animation system, like the warden's and the camel's).
Generated by tools/monsters/magma_monitor.py - edit the animations there, not here: the same data drives the
preview renderer, so every frame is checked before a game test. Rotations in degrees and positions in pixels are
added to the model's rest pose."""


# ================================================================ output

def write_java(parts):
    model = CLIENT / "MagmaMonitorModel.java"
    s = model.read_text()
    start, end = "        // <generated-layer>\n", "        // </generated-layer>\n"
    a, b = s.index(start) + len(start), s.index(end)
    model.write_text(s[:a] + mk.java_layer(parts, TEX_W, TEX_H) + "\n" + s[b:])
    (CLIENT / "MagmaMonitorAnimations.java").write_text(mk.java_animations(
        "net.mavenmc.monsters.client.magmamonitor", "MagmaMonitorAnimations", ANIMATION_DOC, animations()))


def previews(parts, base, glow, out):
    out.mkdir(parents=True, exist_ok=True)
    anims = {a["name"]: a for a in animations()}
    view = lambda yaw, pitch, pose=None, **kw: mk.render(parts, base, yaw * D, pitch * D, pose, glow=glow, **kw)  # noqa: E731
    mk.sheet([view(90, 0), view(180, 0), view(0, 0), view(135, 18), view(90, -70), view(45, 20)], 3).save(out / "rest.png")
    mk.sheet([view(135, 18, night=True), view(90, 0, night=True)], 2).save(out / "night.png")
    walk = [mk.sample(anims["WALK"], t) for t in (0.0, 0.125, 0.25, 0.375, 0.5, 0.625, 0.75, 0.875)]
    mk.sheet([view(90, 0, p) for p in walk], 4).save(out / "walk_side.png")
    mk.sheet([view(90, -70, p) for p in walk[::2]] + [view(135, 18, p) for p in walk[::2]], 4).save(out / "walk_top.png")
    bite = [mk.sample(anims["BITE"], t) for t in (0.15, 0.3, 0.38, 0.5)]
    breath = [mk.sample(anims["FIRE_BREATH"], t) for t in (0.4, 0.6, 1.55, 2.5)]
    mk.sheet([view(90, 0, p) for p in bite] + [view(90, 0, p) for p in breath], 4).save(out / "attacks.png")
    mk.sheet([view(150, 12, bite[1], scale=16, centre=(0, 10, -10)), view(120, 10, breath[2], scale=16, centre=(0, 10, -10)),
              view(180, 0, scale=16, centre=(0, 10, 0)), view(110, 8, scale=16, centre=(0, 10, -8))], 2).save(out / "head.png")
    big = Image.new("RGB", (TEX_W * 6 * 2, TEX_H * 6), (40, 40, 40))
    big.paste(base.resize((TEX_W * 6, TEX_H * 6), Image.NEAREST), (0, 0), base.resize((TEX_W * 6, TEX_H * 6), Image.NEAREST))
    big.paste(glow.resize((TEX_W * 6, TEX_H * 6), Image.NEAREST), (TEX_W * 6, 0), glow.resize((TEX_W * 6, TEX_H * 6), Image.NEAREST))
    big.save(out / "texture.png")


def main():
    parts = build()
    base, glow = paint(parts)
    folder = ASSETS / "entity/magma_monitor"
    folder.mkdir(parents=True, exist_ok=True)
    base.save(folder / "magma_monitor.png")
    glow.save(folder / "magma_monitor_glow.png")
    (ASSETS / "item").mkdir(parents=True, exist_ok=True)
    spawn_egg().save(ASSETS / "item/magma_monitor_spawn_egg.png")
    if "nojava" not in sys.argv:
        write_java(parts)
    if "preview" in sys.argv:
        previews(parts, base, glow, Path(sys.argv[sys.argv.index("preview") + 1] if len(sys.argv) > sys.argv.index("preview") + 1
                                         and sys.argv[sys.argv.index("preview") + 1] != "nojava" else "/tmp/monster_preview"))
    print(f"{sum(len(p.boxes) for p in parts)} cuboids in {len(parts)} parts")


if __name__ == "__main__":
    main()
