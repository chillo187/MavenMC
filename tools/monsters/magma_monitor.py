"""The Magma Monitor of True Monsters (owner concept sheet "Feuerwaran"): model, textures and animations in one place.

  python3 tools/monsters/magma_monitor.py            writes the textures, the Java layer and the Java animations
  python3 tools/monsters/magma_monitor.py preview [dir]   also writes preview sheets (rest views, animation frames)
  python3 tools/monsters/magma_monitor.py extract <concept sheet>   re-samples the concept sheet first

Model after the concept's turnaround: skull with a sloped brow plate over recessed glowing eyes, a nose bridge, snout
with nose pad and nostrils, lower jaw with teeth, two-step bone horns, a neck with an orange dewlap, a torso of chest
and hips with a spine ridge, belly scutes and stepped dorsal spikes, upright legs of thigh, shin and paw with three
separate block claws, and a tail of four tapering segments.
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
TEX_SCALE = 1   # texture pixels per texel of the layout

# ================================================================ model

def _leg(prefix, side, parent, pivot, front):
    """Thigh, shin and paw of one leg; side -1 = right (model -x), +1 = left. Sturdy like the concept's columns, but
    jointed: front legs carry the elbow slightly back, hind legs the knee slightly forward, the paw stays flat. Three
    separate block claws per paw, like the concept's."""
    xs = -2 if side > 0 else -3
    claws = [B(cx, 0.75, -5.5, 1, 1, 2, "claw", "claw", (0.1, 0.25, 0)) for cx in (-2.25, -0.5, 1.25)]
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

# The texture is copied from the owner's concept sheet, not invented: the big surfaces (flanks, tail, legs) are
# projected from the sheet's side, front and back view (extract() samples the sheet once per texel and stores the
# colours in magma_monitor_concept.json, so the generator runs without the image); the head, claws, horns and belly
# are painted by hand from the sheet's own colours and shapes; faces the sheet does not show (tops, insides) continue
# its style. The basalt between the veins is painted as calm blotches in the sheet's greys (brightened a little on side
# faces because the game shades them darker than the sheet's light).
CONCEPT_JSON = Path(__file__).resolve().parent / "magma_monitor_concept.json"
FULL = (0.0, 0.0, 1.0, 1.0)
# Quads in the concept sheet (pixels of the 1448 x 1086 image): top-left, top-right, bottom-right, bottom-left.
FLANK = [(551, 207), (785, 222), (785, 338), (553, 336)]
TAIL = [[(786, 246), (866, 260), (866, 347), (786, 345)], [(866, 266), (922, 279), (922, 350), (866, 348)],
        [(922, 286), (1005, 297), (1005, 355), (922, 352)], [(1005, 307), (1060, 318), (1060, 355), (1005, 355)],
        [(1060, 318), (1101, 326), (1101, 355), (1060, 355)]]
SIDE_LEG = {True: {"leg": [(560, 277), (625, 277), (625, 330), (560, 330)],
                   "shin": [(563, 325), (625, 325), (625, 377), (563, 377)],
                   "paw": [(548, 380), (625, 380), (625, 398), (548, 398)]},
            False: {"leg": [(725, 277), (805, 277), (805, 350), (725, 350)],
                    "shin": [(747, 352), (812, 352), (812, 382), (747, 382)],
                    "paw": [(740, 385), (812, 385), (812, 400), (740, 400)]}}
FRONT_LEG = {"leg": [(60, 272), (109, 272), (109, 349), (60, 349)], "shin": [(57, 351), (127, 351), (127, 392), (57, 392)]}
BACK_LEG = {"leg": [(1163, 274), (1210, 274), (1210, 349), (1163, 349)],
            "shin": [(1157, 352), (1213, 352), (1213, 400), (1157, 400)]}


def projections():
    """{(part, box index, face kind): (quad, sub rectangle, mirrored)} for every face copied from the concept."""
    out = {("chest", 0, "side"): (FLANK, (0.0, 0.0, 0.6, 0.952), False),
           ("hips", 0, "side"): (FLANK, (0.5, 0.143, 1.0, 1.0), False),
           ("tail_base", 0, "side"): (TAIL[0], FULL, False), ("tail_mid", 0, "side"): (TAIL[1], FULL, False),
           ("tail_end", 0, "side"): (TAIL[2], FULL, False), ("tail_tip", 0, "side"): (TAIL[3], FULL, False),
           ("tail_tip", 1, "side"): (TAIL[4], FULL, False)}
    for prefix, front, right in (("right_front", True, True), ("left_front", True, False),
                                 ("right_hind", False, True), ("left_hind", False, False)):
        for suffix in ("leg", "shin", "paw"):
            out[(f"{prefix}_{suffix}", 0, "side")] = (SIDE_LEG[front][suffix], FULL, False)
        for suffix in ("leg", "shin"):
            out[(f"{prefix}_{suffix}", 0, "north")] = (FRONT_LEG[suffix], FULL, not right)
            out[(f"{prefix}_{suffix}", 0, "south")] = (BACK_LEG[suffix], FULL, right)
    return out


SUB = 4  # samples per texel and axis when reading the concept sheet


def extract(concept_path, parts):
    """Reads the concept sheet for every projected face: 4 x 4 samples per texel, each snapped to the sheet's palette;
    a texel becomes lava (or belly tan) when enough of its samples are, in the most common such colour - so the
    veins keep the sheet's layout as clean one-texel pixel art. Everything else is basalt plate -> JSON."""
    import json

    import cv2
    import numpy as np
    # Mean shift flattens the sheet's noise and soft shading inside its blocks and keeps the blocks' edges sharp.
    img = cv2.pyrMeanShiftFiltering(np.array(Image.open(concept_path).convert("RGB")), 6, 18).astype(int)
    by_name = {p.name: p for p in parts}
    palette = snap_palette()
    lava = {palette.index(c) for c in (VEIN_YELLOW, ORANGE_HI, ORANGE, RED, MAROON)}
    tan = {i for i, c in enumerate(palette) if c in TAN or c == (150, 74, 34)}
    data = {"palette": palette}
    for (part, index, kind), (quad, (u0, v0, u1, v1), mirrored) in projections().items():
        box = by_name[part].boxes[index]
        fw, fh = (box.d if kind == "side" else box.w), box.h
        rows = []
        for b in range(fh):
            row = ""
            for a in range(fw):
                found = []
                for j in range(SUB):
                    for i in range(SUB):
                        u = (a + (i + 0.5) / SUB) / fw
                        u = 1.0 - u if mirrored else u
                        u, v = u0 + u * (u1 - u0), v0 + (b + (j + 0.5) / SUB) / fh * (v1 - v0)
                        top = [quad[0][k] + (quad[1][k] - quad[0][k]) * u for k in (0, 1)]
                        bottom = [quad[3][k] + (quad[2][k] - quad[3][k]) * u for k in (0, 1)]
                        c = img[round(top[1] + (bottom[1] - top[1]) * v), round(top[0] + (bottom[0] - top[0]) * v)]
                        found.append(min(range(len(palette)),
                                         key=lambda n: sum((palette[n][k] - c[k]) ** 2 for k in range(3))))
                hot = [n for n in found if n in lava]
                warm = [n for n in found if n in tan]
                if len(hot) >= 7:
                    pick = max(set(hot), key=hot.count)
                elif len(warm) + len(hot) >= 9 and warm:
                    pick = max(set(warm), key=warm.count)
                else:
                    pick = None
                row += "." if pick is None else chr(65 + pick)
            rows.append(row)
        data[f"{part}/{index}/{kind}"] = rows
    CONCEPT_JSON.write_text(json.dumps(data, indent=0, separators=(",", ":")) + "\n")


def _concept():
    """{face key: rows of colours, one per texel; None = basalt plate}."""
    import json
    data = json.loads(CONCEPT_JSON.read_text())
    palette = [tuple(c) for c in data.pop("palette")]
    return {key: [[None if ch == "." else palette[ord(ch) - 65] for ch in row] for row in rows]
            for key, rows in data.items()}


# Colours measured on the concept sheet.
PLATE = [(42, 38, 41), (54, 47, 50), (67, 59, 63), (80, 70, 74), (94, 84, 91)]
PLATE_TOP = [(84, 75, 80), (96, 86, 92), (108, 97, 102), (120, 108, 113)]
YELLOW, GLINT, GOLD = (253, 226, 10), (255, 246, 170), (251, 200, 3)
ORANGE, ORANGE_HI, RED, MAROON = (248, 100, 6), (255, 142, 20), (223, 44, 17), (150, 36, 30)
PUPIL, SOCKET, SOCKET_RED = (64, 14, 5), (40, 14, 12), (93, 12, 9)
LIP, MOUTH_LINE, MOUTH, GUM, TONGUE = (218, 37, 18), (78, 16, 20), (58, 14, 16), (132, 28, 30), (220, 74, 40)
TAN = [(232, 146, 70), (214, 123, 53), (199, 107, 50), (170, 88, 40)]
BONE_TOP, BONE_FRONT, BONE_SIDE, BONE_DARK = (244, 232, 202), (238, 216, 176), (220, 196, 154), (180, 156, 118)
VEIN_YELLOW, DARK_MAROON = (253, 190, 20), (100, 24, 22)
BLACK = (16, 12, 13)
GLOWING = {YELLOW, GLINT, GOLD, ORANGE, ORANGE_HI, RED}
SIDE_GAIN = 1.15  # the game shades side faces a little darker than the concept's soft light


def is_lava(c):
    r, g, b = c
    return (r > 200 and b < 36) or (r > 170 and g < 75 and b < 60)


def lit(c):
    """Concept colour -> texture colour for a side face: greys are brightened, lava and saturated colours stay."""
    r, g, b = c
    if is_lava(c) or r - b > 60:
        return c
    return tuple(min(255, round(v * SIDE_GAIN)) for v in c)


def snap_palette():
    """The concept's own palette (plates, lava, belly tan): every colour sampled from the sheet snaps to one of these,
    so the copy is as clean as the sheet's flat blocks."""
    return PLATE + [VEIN_YELLOW, ORANGE_HI, ORANGE, RED, MAROON, DARK_MAROON] + TAN + [(150, 74, 34)]


BLOTCH = mk.Voronoi3(21, 1.9, (0.7, 1.1, 0.3))


def plate(t, shift=0):
    """Calm basalt like the concept's flat blocks: blotches of neighbouring greys, lighter on top faces."""
    r = hash01("plate", BLOTCH.cell(t.world))
    if t.face == "top":
        return PLATE_TOP[min(3, max(0, int(r * 3.2) + shift))]
    if t.face == "bottom":
        return lit(PLATE[int(r * 2)])
    i = 1 + (r > 0.3) + (r > 0.72) + shift - (r < 0.08)
    return lit(PLATE[min(4, max(0, i))])


class Texel:
    """Everything a painter needs to know about one texel."""
    __slots__ = ("part", "index", "box", "face", "a", "b", "fw", "fh", "local", "world")


def _bone(t):
    if t.face == "top":
        return BONE_TOP
    if t.face == "bottom":
        return BONE_DARK
    c = BONE_FRONT if t.face == "north" else BONE_SIDE
    if t.fh >= 3 and t.b == t.fh - 1:
        return BONE_DARK if t.face != "north" else BONE_SIDE
    return c


def _belly(t):
    """Scute bands across the underside: every band light at its front edge, darker behind."""
    return TAN[(1, 2, 3)[int(math.floor(t.world[2])) % 3]]


def _map(rows, col, row):
    """Colour of a hand-painted pixel map (rows of strings / colour tuples); None = not covered."""
    if 0 <= row < len(rows) and 0 <= col < len(rows[row]):
        return rows[row][col]
    return None


_ = None
# Eye after the concept: under the brow a gold front part, the dark slit pupil, the big yellow eye with a glint and the
# dark red back of the socket; below it the cheek's lava glow running back and down.
EYE_SIDE = [[SOCKET, SOCKET, SOCKET, SOCKET, SOCKET, _, _, _],          # columns: front -> back
            [GOLD, PUPIL, GLINT, YELLOW, SOCKET_RED, _, _, _],
            [ORANGE_HI, PUPIL, YELLOW, YELLOW, SOCKET_RED, _, _, _],
            [_, _, _, MAROON, RED, ORANGE, ORANGE, _],
            [_, _, _, ORANGE, RED, _, _, _]]
EYE_FRONT = [[SOCKET, SOCKET, SOCKET],                                   # columns: outer -> inner
             [SOCKET_RED, YELLOW, PUPIL],
             [SOCKET_RED, GOLD, PUPIL]]
CHEEK_FRONT = [[SOCKET_RED, GOLD], [ORANGE, ORANGE_HI], [ORANGE, _], [RED, _], [_, _]]   # rows 2.., outer -> inner


def _skull(t, lx, ly, lz):
    row = int(ly + 4)
    if t.face == "north":
        outer = int(5 - abs(lx))            # 0 = outermost column
        if row <= 1 and outer <= 2:
            return EYE_FRONT[row][outer]
        if row >= 2 and outer <= 1:
            c = CHEEK_FRONT[row - 2][outer]
            if c:
                return c
        return plate(t)
    if t.face in ("west", "east"):
        c = _map(EYE_SIDE, int(lz + 8), row)
        if c:
            return c
        return plate(t, -1 if row == 6 else 0)
    if t.face == "bottom":
        return MOUTH if lz < -5 else lit(PLATE[0])
    return plate(t)


def _snout(t, lx, ly, lz):
    if t.face == "bottom":      # palate
        return GUM if abs(lx) > 2 or lz < -13 else MOUTH
    if t.face == "north":
        if t.b == t.fh - 1:
            return MOUTH_LINE if abs(lx) < 2 else lit(PLATE[1])
        if t.b == 2 and abs(lx) == 1.5:
            return BLACK                     # nostrils
        return lit(PLATE[4] if t.b == 0 else PLATE[3])
    if t.face in ("west", "east"):
        if t.b == 2 and -13 < lz < -12:
            return BLACK                     # nostril on the side
        if t.b == t.fh - 1:
            return lit(PLATE[1])
        return lit(PLATE[3] if (t.b == 0 or hash01("sn", BLOTCH.cell(t.world)) < 0.35) else PLATE[2])
    return plate(t)


def _jaw(t, lx, ly, lz):
    if t.face == "top":         # mouth floor: gums, tongue, a glow deep in the throat
        if abs(lx) > 2 or lz < -7:
            return GUM
        if abs(lx) < 1:
            return ORANGE_HI if lz > -2 else TONGUE
        return MOUTH
    if t.face == "bottom":
        return _belly(t)
    if t.face == "north":
        return LIP if t.b == 0 else TAN[1]
    if t.b == 0:                # glowing lower lip, red at the front corner like the concept
        return LIP if lz < -7 else ORANGE
    return TAN[2] if lz > -3 else TAN[1]


def paint_texel(t):
    mat, face = t.box.mat, t.face
    lx, ly, lz = t.local
    if mat in ("torso", "tail", "leg", "shin", "ridge") and face == "top":
        return plate(t, -1 if mat == "ridge" else 0)
    if mat in ("torso", "tail") and face == "bottom":
        return _belly(t)
    if mat in ("torso", "tail", "neck", "leg", "shin", "jowl", "ridge", "bridge"):
        if mat == "tail" and face == "south" and t.part == "tail_tip":      # glowing bands, like the sheet's back view
            if t.b % 2 == 0:
                return plate(t, -1)
            return RED if t.a in (0, t.fw - 1) and t.fw > 2 else ORANGE
        return plate(t)
    if mat == "paw":
        return lit(PLATE[0]) if face in ("bottom", "north") else plate(t, -1 if face != "top" else 0)
    if mat == "scute":
        return _belly(t) if face == "bottom" else TAN[1 if t.a % 3 else 0]
    if mat == "dewlap":
        return _belly(t) if face == "bottom" else TAN[min(3, 1 + t.b)]
    if mat in ("bone", "claw", "tooth"):
        return _bone(t)
    if mat == "crest_dark":
        return PLATE_TOP[0] if face == "top" else lit(PLATE[0])
    if mat == "crest_hot":
        return ORANGE_HI if face == "top" else (ORANGE if face == "north" else RED)
    if mat == "brow":
        if face == "bottom":
            return SOCKET
        if face == "top":
            if abs(lx) > 3.5 and -6 < lz < -3:
                return RED if abs(lx) > 4.5 else ORANGE      # lava glow on the brow's front corners
            return plate(t)
        if face == "north":
            return RED if abs(lx) > 4.5 and t.b == 1 else lit(PLATE[4] if t.b == 0 else PLATE[2])
        return lit(PLATE[3] if t.b == 0 else PLATE[1])
    if mat == "nosepad":
        return PLATE_TOP[2] if face == "top" else lit(PLATE[4])
    if mat == "snout":
        return _snout(t, lx, ly, lz)
    if mat == "jaw":
        return _jaw(t, lx, ly, lz)
    if mat == "skull":
        return _skull(t, lx, ly, lz)
    raise ValueError(mat)


WARM = set(TAN) | {(150, 74, 34)}


def _copied(t, c):
    """Colour of a texel read from the concept sheet: its lava vein, the orange band along the belly edge, else plate."""
    mat = t.box.mat
    band = mat in ("torso", "tail") and t.face in ("west", "east") and t.b >= t.fh - (2 if t.part == "tail_base" else 1)
    if c in WARM:
        c = c if band else (ORANGE if mat in ("leg", "shin") else None)
    if band and (c is None or t.b == t.fh - 1) and t.box.h > 3:
        return TAN[1] if hash01("band", t.part, t.a // 2) < 0.6 else TAN[0]
    if c is None or mat == "paw":
        return plate(t, -1 if mat == "paw" else 0)
    if c == MAROON and t.face in ("north", "south"):
        return RED          # the sheet's front and back views are lit brighter than its side view
    return c


CONCEPT_PIXEL = 1.27  # width of one pixel of the concept sheet in model pixels


def _top_vein(box, part, edge, x, z):
    """Lava veins that reach the upper edge of a flank run on over the back for one to three concept pixels (the
    concept's veins glow on the top faces too). edge = the flank's top row of samples; x, z = point on the top face."""
    col = min(len(edge) - 1, max(0, int((z - box.z) * TEX_SCALE)))
    if edge[col] is None or not is_lava(edge[col]):
        return None
    reach = CONCEPT_PIXEL * (1 + int(hash01("reach", part, int((z - box.z) / CONCEPT_PIXEL)) * 3))
    return edge[col] if min(x - box.x, box.x + box.w - x) < reach else None


def paint(parts):
    s = TEX_SCALE
    base = Image.new("RGBA", (TEX_W * s, TEX_H * s), (0, 0, 0, 0))
    glow = Image.new("RGBA", (TEX_W * s, TEX_H * s), (0, 0, 0, 0))
    concept = _concept()
    mats = mk.matrices(parts)
    painted = set()

    def put(x, y, color, emissive):
        base.putpixel((x, y), color + (255,))
        if emissive:
            glow.putpixel((x, y), color + (255,))

    for part in parts:
        m = mats[part.name]
        for index, box in enumerate(part.boxes):
            if (box.u, box.v) in painted:
                continue
            painted.add((box.u, box.v))
            side = concept.get(f"{part.name}/{index}/side")
            for face, (fu, fv, fw, fh) in mk.face_regions(box).items():
                rows = concept.get(f"{part.name}/{index}/{'side' if face in ('west', 'east') else face}")
                for b in range(fh):
                    for a in range(fw):
                        t = Texel()
                        t.part, t.index, t.box, t.face, t.a, t.b, t.fw, t.fh = part.name, index, box, face, a, b, fw, fh
                        t.local = mk.texel_point(box, face, a, b)
                        t.world = mk.apply(m, t.local)
                        own = None if rows else paint_texel(t)
                        for j in range(s):
                            for i in range(s):
                                if rows:        # copied from the concept sheet
                                    sa = a * s + i
                                    color = _copied(t, rows[b * s + j][fw * s - 1 - sa if face == "west" else sa])
                                else:
                                    color = own
                                    if face == "top" and side and box.mat in ("torso", "tail", "leg"):
                                        x = box.x + a + (i + 0.5) / s
                                        z = box.z + box.d - b - (j + 0.5) / s
                                        color = _top_vein(box, part.name, side[0], x, z) or own
                                emissive = color in GLOWING or (is_lava(color) and box.mat not in ("jaw", "dewlap", "scute"))
                                put((fu + a) * s + i, (fv + b) * s + j, color, emissive)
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
                c = PLATE[0]
            elif (x, y) in core:
                c = YELLOW
            elif (x, y) in cracks:
                c = ORANGE
            elif x <= 3 or y <= 3:
                c = PLATE_TOP[2]
            elif x >= 12 or y >= 13:
                c = lit(PLATE[1])
            else:
                c = lit(PLATE[3]) if (x * 7 + y * 3) % 5 else lit(PLATE[2])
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
    big = Image.new("RGB", (base.width * 2, base.height), (40, 40, 40))
    big.paste(base, (0, 0), base)
    big.paste(glow, (base.width, 0), glow)
    big.save(out / "texture.png")


def main():
    parts = build()
    if "extract" in sys.argv:
        extract(sys.argv[sys.argv.index("extract") + 1], parts)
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
