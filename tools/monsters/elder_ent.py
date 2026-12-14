"""Elder Ent (boss) - model, textures and animations (single source, see monsterkit.py).

Owner concept sheet (2026-12-13): a giant stationary tree with an evil face - glowing slanted eyes under angry
brows, a nose, a frowning open mouth - a thick bark trunk, buttress roots spreading wide with moss on them, a big
blocky crown of red-orange leaves and green vines hanging from it. About 9.6 blocks tall and 10 wide (owner 2026-12-14: bigger,
finer textures - see DETAIL). Owner: its eyes and mouth work (the pupils follow the player, it blinks, it opens its mouth), its
roots move and strike.

  python3 tools/monsters/elder_ent.py                  textures + Java (layer + animations)
  python3 tools/monsters/elder_ent.py preview [dir]    preview sheets
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import monsterkit as mk  # noqa: E402
from monsterkit import View  # noqa: E402

NAME = "elder_ent"
TEX_W, TEX_H = 1024, 512
# Owner 2026-12-14: bigger and less pixelated. The model is built in design pixels (the measurements below) times
# DETAIL texels, and drawn at RENDER_SCALE: one texel is about a vanilla pixel (3.2 / 3 = 1.07), the tree about
# 9.6 blocks tall and 10 wide (1.6 times the first version).
DETAIL = 3
RENDER_SCALE = 3.2 / DETAIL
PACKAGE, CLASS = "elderent", "ElderEnt"
# The sheet's palette.
BARK_DARK, BARK, BARK_LIGHT, PALE = (68, 48, 41), (112, 79, 60), (170, 141, 107), (184, 163, 117)
MOSS, MOSS_DARK = (138, 153, 68), (101, 111, 47)
LEAF, LEAF_DARK, AMBER = (149, 73, 52), (133, 60, 51), (217, 151, 51)
LEAF_LIGHT, HOLLOW = (184, 96, 56), (30, 20, 16)
EYE, PUPIL = (255, 196, 80), (40, 22, 12)

# Buttress roots spreading from the trunk (angle from the front towards its left, degrees); none straight in front,
# so the face stays free. Each can lift and strike (ElderEntModel).
ROOT_ANGLES = (-157.5, -112.5, -67.5, -22.5, 22.5, 67.5, 112.5, 157.5)
# Vines hanging from the crown: (x, z, top, bottom).
VINES = ((-18, -6, 30, 17), (-20, 2, 30, 20), (-16, 10, 30, 18), (18, -6, 30, 18), (20, 2, 30, 21), (16, 10, 30, 17))
# Leaf clumps around the crown (x0, x1, h0, h1, z0, z1): the sheet's jagged, blocky outline.
CLUMPS = ((-24, -19, 31, 36, -9, 3), (19, 24, 32, 37, -6, 6), (-13, -4, 29, 33, -23, -19), (3, 13, 30, 34, -23, -19),
          (-12, -2, 30, 34, 19, 23), (4, 14, 29, 33, 19, 23), (-20, -12, 41, 45, -12, -4), (11, 19, 41, 46, 2, 10),
          (-6, 2, 46, 50, -6, 2), (4, 10, 45, 49, -10, -4), (-22, -16, 36, 40, 8, 14), (16, 22, 36, 40, -16, -10),
          (-3, 3, 31, 34, -24, -20), (-24, -18, 29, 32, -16, -10), (18, 24, 29, 32, 10, 16), (-8, 0, 28, 31, 19, 22),
          (8, 16, 28, 31, -22, -19), (22, 25, 34, 38, -2, 6), (-25, -22, 33, 37, 4, 10))
ROOT_PIVOTS = {}


class _Scaled:
    """A rig taking design pixels: positions and sizes are multiplied by DETAIL."""

    def __init__(self):
        self.rig = mk.Rig()
        self.parts, self.by_name = self.rig.parts, self.rig.by_name

    def part(self, name, parent, x, h, z, rot=(0.0, 0.0, 0.0)):
        return self.rig.part(name, parent, x * DETAIL, h * DETAIL, z * DETAIL, rot)

    def box(self, part, x0, x1, h0, h1, z0, z1, mat):
        return self.rig.box(part, *[v * DETAIL for v in (x0, x1, h0, h1, z0, z1)], mat)


def build():
    r = _Scaled()
    r.part("body", "root", 0, 0, 0)
    r.box("body", -12, 12, 0, 8, -11, 11, "bark")                       # flared base
    r.box("body", -10, 10, 8, 34, -9, 9, "bark")                        # trunk
    r.box("body", -14, -8, 28, 34, -4, 4, "bark")                       # branches into the crown
    r.box("body", 8, 14, 29, 35, -3, 5, "bark")
    # The face on the trunk's front: angry brows in a V, a nose, the upper lip over a dark open mouth.
    r.box("body", -8, -1, 25, 27, -10, -9, "brow")
    r.box("body", 1, 8, 25, 27, -10, -9, "brow")
    r.box("body", -3, -1, 24, 25, -10, -9, "brow")
    r.box("body", 1, 3, 24, 25, -10, -9, "brow")
    r.box("body", -1.5, 1.5, 19, 24, -11, -9, "bark")                   # nose
    r.box("body", -5, 5, 19, 20, -10, -9, "bark")                       # upper lip
    r.box("body", -4, 4, 16, 19, -9.5, -8.5, "hollow")                  # inside of the mouth
    for side in ("right", "left"):
        s = -1 if side == "right" else 1
        x0, x1 = (-6, -2) if side == "right" else (2, 6)
        r.part(f"{side}_eye", "body", (x0 + x1) / 2, 23, -9.5)
        r.box(f"{side}_eye", x0, x1, 22, 24, -10, -9, "eye")            # the glowing eye
        r.part(f"{side}_pupil", f"{side}_eye", (x0 + x1) / 2, 23, -10)
        r.box(f"{side}_pupil", (x0 + x1) / 2 - 0.5, (x0 + x1) / 2 + 0.5, 22.5, 23.5, -11, -10, "pupil")
        r.part(f"{side}_lid", "body", (x0 + x1) / 2, 24, -10)
        r.box(f"{side}_lid", x0 - 0.5, x1 + 0.5, 22, 24, -11.5, -10.5, "bark")   # closes when it blinks
        del s
    r.part("jaw", "body", 0, 17, -9)
    r.box("jaw", -5, 5, 15, 16, -10, -9, "bark")                        # lower lip: drops when it opens its mouth
    # The crown: a broad bottom layer, two smaller layers on top, clumps around the outline.
    r.part("crown", "body", 0, 32, 0)
    r.box("crown", -22, 22, 32, 41, -19, 19, "leaves")
    r.box("crown", -17, 17, 41, 46, -15, 15, "leaves")
    r.box("crown", -9, 9, 46, 49, -9, 8, "leaves")
    for c in CLUMPS:
        r.box("crown", *c, "leaves")
    for i, (x, z, top, bottom) in enumerate(VINES):
        r.part(f"vine{i}", "crown", x, top, z)
        r.box(f"vine{i}", x, x + 1, bottom, top, z, z + 1, "vine")
        r.box(f"vine{i}", x - 1, x, bottom + 2, top - 3, z + 1, z + 2, "vine")
    for i, angle in enumerate(ROOT_ANGLES):
        a = math.radians(angle)
        radius = 8.0
        px, pz = -radius * math.sin(a), -radius * math.cos(a)
        name = f"root{i}"
        r.part(name, "root", px, 0, pz, (0.0, a, 0.0))
        for z0, z1, w, h in ((0, 6, 7, 15), (6, 11, 6, 10), (11, 16, 5, 6), (16, 20, 4, 3)):
            r.box(name, px - w / 2, px + w / 2, 0, h, pz - z1, pz - z0, "root")
        ROOT_PIVOTS[name] = (px * DETAIL, 24.0, pz * DETAIL)
    parts = r.parts
    mk.pack(parts, TEX_W, TEX_H)
    return parts


SHEET_SCALE = 1.0
SHEET = "/mnt/user-data/uploads/6f6fffaa-image.png"
FRONT = View("front", (690.0, 202.0, 2.0, 2.0), only=(("body", 1),))
VIEWS = [FRONT]
CROPS = {"front": (585, 10, 800, 210)}
PREVIEW_SCALE, PREVIEW_CENTRE = 4, (0, 20, 0)
CMP_SCALE = 4
COLOURS = 20
OUTLINE = 25
KEEP_DARK = True
REACH = (0, 0)


def is_lava(c):
    return False


def is_rock(c):
    return True


def _tone(face, world, tones, cell=1.0, seed="ent"):
    return tones[int(mk.hash01(seed, face, *[math.floor(v / cell) for v in world]) * len(tones))]


def _noise(seed, x, y, sx, sy):
    """Smooth value noise in [0, 1): random values on a grid of sx by sy texels, blended in between."""
    gx, gy = x / sx, y / sy
    x0, y0 = math.floor(gx), math.floor(gy)
    fx, fy = gx - x0, gy - y0
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    v = [[mk.hash01(seed, x0 + i, y0 + j) for i in (0, 1)] for j in (0, 1)]
    top = v[0][0] + (v[0][1] - v[0][0]) * fx
    bottom = v[1][0] + (v[1][1] - v[1][0]) * fx
    return top + (bottom - top) * fy


def _uv(face, world):
    """The two texture directions of a face in model texels: across, and along (up for the sides)."""
    if face in ("north", "south"):
        return world[0], world[1]
    if face in ("east", "west"):
        return world[2], world[1]
    return world[0], world[2]


def _shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


def _bark(face, world, seed="bark"):
    """Bark: long vertical ridges and dark furrows between them, a few lighter flakes."""
    u, v = _uv(face, world)
    if face in ("top", "bottom"):
        n = _noise(seed + "t", u, v, 3, 3)
        return _shade(BARK, 0.75 + 0.45 * n)
    ridge = _noise(seed, u, v, 2.5, 14) * 0.7 + _noise(seed + "2", u, v, 1.2, 5) * 0.3
    if ridge < 0.32:
        return _shade(BARK_DARK, 0.8 + ridge)                      # furrow
    if ridge > 0.72:
        return BARK_LIGHT if mk.hash01(seed, face, math.floor(u), math.floor(v)) < 0.5 else _shade(BARK_LIGHT, 0.9)
    return _shade(BARK, 0.85 + 0.35 * (ridge - 0.32))


def _leaves(face, world):
    """Leaves: clusters of red-orange leaves with light edges and dark gaps; dark underneath."""
    u, v = _uv(face, world)
    n = _noise("leaf", u, v, 4, 4) * 0.65 + _noise("leaf2", u, v, 1.5, 1.5) * 0.35
    if face == "bottom":
        return _shade(LEAF_DARK, 0.55 + 0.4 * n)
    if face == "top":
        n = min(0.999, n + 0.12)                                    # the sunlit top is brighter
    if n < 0.2:
        return _shade(LEAF_DARK, 0.7)                               # gaps between the clusters
    if n < 0.38:
        return LEAF_DARK
    if n < 0.62:
        return LEAF
    if n < 0.84:
        return LEAF_LIGHT
    return AMBER if n > 0.92 else (200, 112, 56)


def _moss(face, world):
    u, v = _uv(face, world)
    n = _noise("moss", u, v, 2.5, 2.5)
    return MOSS_DARK if n < 0.4 else MOSS if n < 0.8 else (162, 178, 84)


def plate(part, box, face, world, palette, rock, hot):
    if box.mat == "bark":
        return _bark(face, world)
    if box.mat == "brow":                                           # the brows stand out dark over the glowing eyes
        return _shade(_bark(face, world, "brow"), 0.55)
    if box.mat == "root":
        u, v = _uv(face, world)
        if face == "top" and _noise("rootmoss", u, v, 4, 4) > 0.35:
            return _moss(face, world)                               # moss on the roots, as on the sheet
        if face in ("east", "west") and _noise("rootmoss2", u, v, 5, 3) > 0.78:
            return _moss(face, world)
        return _bark(face, world, "rootbark")
    if box.mat == "leaves":
        return _leaves(face, world)
    if box.mat == "vine":
        u, v = _uv(face, world)
        return _shade(MOSS, 0.7 + 0.5 * _noise("vine", u, v, 1, 3))
    if box.mat == "hollow":
        u, v = _uv(face, world)
        return _shade(HOLLOW, 0.8 + 0.4 * _noise("hollow", u, v, 2, 2))
    if box.mat == "eye":                                            # bright in the middle, deeper amber at the rim
        rim = abs(abs(world[0]) - 4 * DETAIL) > 1.4 * DETAIL or abs(world[1] - (24.0 - 23 * DETAIL)) > 0.6 * DETAIL
        return AMBER if rim else EYE
    if box.mat == "pupil":
        return PUPIL
    return None


def prepare(parts, faces, palette):
    """Everything is painted in the sheet's palette (the sheet is too small to read textures from)."""
    for rows in faces.values():
        for row in rows:
            row[:] = [None] * len(row)


def glows(part, box, face, c):
    return box.mat == "eye"


def spawn_egg(palette):
    spots = {(x, y): (LEAF if (x + y) % 2 else AMBER) for x in range(2, 14) for y in range(0, 5)}
    spots.update({(6, 7): EYE, (9, 7): EYE, (7, 10): HOLLOW, (8, 10): HOLLOW})
    spots.update({(x, 13): MOSS for x in range(4, 12)})
    return mk.egg_from(NAME, [BARK, BARK_DARK, BARK_LIGHT], spots)


def _keys(*rows):
    return [tuple(row) for row in rows]


def animations():
    # Standing: the crown sways slowly, the vines swing, the roots twitch now and then.
    idle = {"crown": {"rot": mk.wave(8.0, (1.5, 0, 1.0), 0.0, 16)}}
    for i in range(len(VINES)):
        idle[f"vine{i}"] = {"rot": mk.wave(4.0, (6, 0, 5), i / len(VINES), 12)}
    # Roar: the mouth opens wide, the crown shakes.
    roar = {"jaw": {"pos": _keys((0, 0, 0, 0), (0.3, 0, -3 * DETAIL, 0), (1.6, 0, -3 * DETAIL, 0), (2.0, 0, 0, 0))},
            "crown": {"rot": _keys((0, 0, 0, 0), (0.3, 3, 0, 2), (0.6, -2, 0, -3), (0.9, 3, 0, 2), (1.2, -2, 0, -2),
                                   (1.6, 1, 0, 1), (2.0, 0, 0, 0))}}
    return [
        {"name": "IDLE", "length": 8.0, "loop": True, "bones": idle,
         "doc": "Standing: the crown sways slowly and the vines swing."},
        {"name": "ROAR", "length": 2.0, "bones": roar,
         "doc": "Roar: the mouth opens wide and the crown shakes."},
    ]


ANIMATION_DOC = """Keyframe animations of the Elder Ent (vanilla animation system). Generated by tools/monsters/elder_ent.py -
edit the animations there, not here. The eyes, blinking and the root strikes are set in code (ElderEntModel)."""

if __name__ == "__main__":
    mk.run(sys.modules[__name__], sys.argv)
