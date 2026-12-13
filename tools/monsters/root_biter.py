"""Root Biter - model, textures and animations (single source, see monsterkit.py).

Owner concept sheet "Wurzelbeisser" (2026-12-13): a living grass block - a dirt body with a grass top and dripping
grass, a tuft of tall grass on its back, two pale eyes, a dark mouth with two cream tusks and four short splayed legs
with grass tops. 0.8 blocks high without the tuft, about 1.2 blocks long: one model pixel is 23.4 sheet pixels.

  python3 tools/monsters/root_biter.py                  textures + Java (layer, animations)
  python3 tools/monsters/root_biter.py read <sheet>     read the texture from the concept sheet again
  python3 tools/monsters/root_biter.py preview [dir]    preview sheets
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import monsterkit as mk  # noqa: E402
from monsterkit import View  # noqa: E402

NAME = "root_biter"
TEX_W, TEX_H = 128, 64
PACKAGE, CLASS = "rootbiter", "RootBiter"
TOP = 13      # top of the dirt body, height above the ground in pixels
# Grass blades of the tuft on its back (x0, x1, z0, z1, top) and the leaflets sticking out of them (x0, x1, h, z0, z1).
BLADES = ((-1, 1, -1, 1, 21), (-4, -2, -3, -1, 19), (2, 4, 0, 2, 20), (-6, -4, 1, 3, 17), (4, 6, -3, -1, 17),
          (-2, 0, 3, 5, 18), (1, 3, -5, -3, 18), (-3, -1, 6, 8, 16), (3, 5, 4, 6, 16), (-1, 1, -6, -4, 16))
LEAFLETS = ((-8, -6, 18, 1, 2), (-6, -4, 20, -2, -1), (6, 8, 18, -2, -1), (4, 6, 21, 1, 2), (-3, -1, 21, 0, 1),
            (0, 2, 19, 4, 5), (-4, -3, 17, 6, 7), (5, 7, 17, 5, 6))
LEGS = (("front", -6.0, -3.0), ("hind", -6.0, 8.0))


def build():
    r = mk.Rig()
    r.part("body", "root", 0, 6, 0)
    r.box("body", -7, 7, 3, TOP, -9, 9, "dirt")                       # the grass block body
    r.box("body", -3, 3, 4, 7, -10, -9, "mouth")                       # dark mouth sticking out a little
    r.box("body", -3, -1, 4, 6, -10.5, -9.5, "tusk", skin="tusk")
    r.box("body", 1, 3, 4, 6, -10.5, -9.5, "tusk", skin="tusk")
    r.part("tuft", "body", 0, TOP, 0)                                  # the tuft sways like grass
    for x0, x1, z0, z1, top in BLADES:
        r.box("tuft", x0, x1, TOP, top, z0, z1, "grass")
    for x0, x1, h, z0, z1 in LEAFLETS:
        r.box("tuft", x0, x1, h - 1, h, z0, z1, "grass")
    for name, x, z in LEGS:
        r.part(f"right_{name}_leg", "root", x, 6, z, (0, 0, 0.3))
        r.box(f"right_{name}_leg", x - 2, x + 2, 0, 6, z - 2, z + 2, "leg", skin="right_leg")
        r.mirror(f"right_{name}_leg", parent="root")
    parts = r.parts
    mk.pack(parts, TEX_W, TEX_H)
    global _PARTS
    _PARTS = parts
    return parts


SHEET_SCALE = 23.4
SHEET = "/mnt/user-data/uploads/2857c4a3-image.png"
_ONLY = (("body", 0),)
FRONT = View("front", (324.5, 558.0, 23.4, 23.4), only=_ONLY)
BACK = View("back", (1452.5, 558.0, 23.4, 23.4), only=_ONLY)
SIDE = View("side", (880.0, 558.0, 23.4, 23.4), only=_ONLY)
VIEWS = [FRONT, BACK, SIDE]
CROPS = {"front": (90, 40, 560, 580), "side": (620, 40, 1150, 580), "back": (1210, 40, 1700, 580)}
PREVIEW_SCALE, PREVIEW_CENTRE = 16, (0, 12, 0)
CMP_SCALE = 23
COLOURS = 16
OUTLINE = 60
REACH = (0, 0)
EYE = (240, 226, 178)
TUSK = [(222, 210, 176), (204, 190, 152), (236, 226, 196)]
MOUTH = [(52, 34, 22), (62, 42, 26)]
GRASS = [(96, 140, 36), (110, 156, 44), (128, 172, 52), (84, 124, 30), (142, 184, 64)]


def is_lava(c):
    return False


def is_rock(c):
    return not (c[1] > c[0] + 5)       # the dirt tones


def plate(part, box, face, world, palette, rock, hot):
    h = 24.0 - world[1]
    pick = lambda tones, *k: tones[int(mk.hash01("biter", face, *k, *[math.floor(v) for v in world]) * len(tones))]  # noqa
    if box.mat == "grass":
        return pick(GRASS[3:4] + GRASS[:3]) if h < box_top(box, part) - 1 else pick(GRASS[2:])
    if box.mat == "tusk":
        return pick(TUSK)
    if box.mat == "mouth":
        return pick(MOUTH)
    if box.mat == "leg":
        local = _local(part, world)
        row = local[1] - box.y
        if face == "top" or row < 2:
            return pick(GRASS[:4])
        return rock(part, box, face, world)
    if box.mat == "dirt" and face == "top":
        return pick(GRASS[:4])
    return None


def box_top(box, part):
    return 24.0 - (mk.matrices(_PARTS)[part.name][1][3] + box.y)


def _local(part, world):
    import numpy as np
    inv = np.linalg.inv(np.array(mk.matrices(_PARTS)[part.name]))
    return inv @ [world[0], world[1], world[2], 1.0]


def prepare(parts, faces, palette):
    """Only the body is read from the sheet: its legs stand splayed and its tuft is a thicket of overlapping blades."""


def paint_where(parts, filled, part, index, face, colour, x=None, h=None, z=None):
    mats = mk.matrices(parts)
    box = next(p for p in parts if p.name == part).boxes[index]
    grid = filled[mk.face_key(part, index, face)]
    for b, row in enumerate(grid):
        for a in range(len(row)):
            wx, wy, wz = mk.apply(mats[part], mk.texel_point(box, face, a, b))
            here = (wx, 24.0 - wy, wz)
            if all(r is None or r[0] <= v <= r[1] for v, r in zip(here, (x, h, z))):
                row[a] = colour


def finish(parts, filled, palette):
    """Pale square eyes like the sheet's on the front only (owner 2026-12-13: an animal has two eyes; the sheet's side
    view shows the same eye from the side) - the pale texels the reader took from there become dirt again."""
    for x in ((-4, -2), (2, 4)):
        paint_where(parts, filled, "body", 0, "north", EYE, x=x, h=(7, 9))
    dirt = [c for c in palette if is_rock(c) and 150 < sum(c) < 420]
    mats = mk.matrices(parts)
    box = parts[0].boxes[0]
    for face in ("west", "east"):
        grid = filled[mk.face_key("body", 0, face)]
        for b, row in enumerate(grid):
            for a, c in enumerate(row):
                wx, wy, wz = mk.apply(mats["body"], mk.texel_point(box, face, a, b))
                if wz < -6 and 24.0 - wy > 5 and sum(c[:3]) > 420 and not c[1] > c[0] + 5:
                    row[a] = dirt[int(mk.hash01("eye", face, a, b) * len(dirt))]


def spawn_egg(palette):
    dirt = [c for c in palette if is_rock(c) and sum(c) > 150][:4]
    spots = {(x, y): GRASS[(x + y) % 3] for x in range(4, 12) for y in (2, 3)}
    spots.update({(x, y): GRASS[1] for x, y in ((6, 4), (9, 4), (10, 5), (5, 5))})
    spots.update({(6, 8): EYE, (9, 8): EYE, (7, 11): TUSK[0], (9, 11): TUSK[0]})
    return mk.egg_from(NAME, dirt, spots)


def _keys(*rows):
    return [tuple(row) for row in rows]


def animations():
    # Waddle: diagonal legs together like a quadruped, the body rocks, the tuft sways behind.
    walk = {}
    for name, _, _ in LEGS:
        for side in ("right", "left"):
            phase = 0.5 if (name == "front") == (side == "right") else 0.0
            walk[f"{side}_{name}_leg"] = {"rot": mk.wave(0.5, (40, 0, 0), phase, 8)}
    walk["body"] = {"rot": mk.wave(0.5, (0, 0, 3), 0.0, 8, math.cos),
                    "pos": [(0.5 * i / 8, 0, 0.4 * abs(math.sin(2 * math.pi * i / 8)), 0) for i in range(9)]}
    walk["tuft"] = {"rot": mk.wave(0.5, (6, 0, 4), 0.2, 8)}
    idle = {"tuft": {"rot": mk.wave(3.0, (3, 0, 4), 0.0, 8)},
            "body": {"pos": _keys((0, 0, 0, 0), (1.5, 0, 0.25, 0), (3, 0, 0, 0))}}
    # Bite at the feet: the body ducks, snaps forward and down, then settles.
    bite = {"body": {"pos": _keys((0, 0, 0, 0), (0.1, 0, 0.5, 1.5), (0.2, 0, -1.0, -3.0), (0.4, 0, 0, 0)),
                     "rot": _keys((0, 0, 0, 0), (0.1, -10, 0, 0), (0.2, 16, 0, 0), (0.4, 0, 0, 0))},
            "tuft": {"rot": _keys((0, 0, 0, 0), (0.1, 10, 0, 0), (0.2, -14, 0, 0), (0.4, 0, 0, 0))}}
    # Hidden: legs tucked in, only the tuft above the ground sways like a plant.
    hidden = {"tuft": {"rot": mk.wave(3.0, (4, 0, 6), 0.0, 8)}}
    for name, _, _ in LEGS:
        for side, sign in (("right", 1), ("left", -1)):
            hidden[f"{side}_{name}_leg"] = {"rot": _keys((0, 0, 0, sign * -17), (3, 0, 0, sign * -17))}
    return [
        {"name": "WALK", "length": 0.5, "loop": True, "bones": walk,
         "doc": "Waddle: diagonal legs move together, the body rocks, the tuft sways behind."},
        {"name": "IDLE", "length": 3.0, "loop": True, "bones": idle,
         "doc": "Standing: the tuft sways, the body breathes."},
        {"name": "BITE", "length": 0.4, "bones": bite,
         "doc": "Bite at the feet: the body ducks, snaps forward and down and settles."},
        {"name": "HIDDEN", "length": 3.0, "loop": True, "bones": hidden,
         "doc": "Buried: legs tucked in, only the tuft above the ground sways like a plant (the renderer sinks the "
                "body into the ground)."},
    ]


ANIMATION_DOC = """Keyframe animations of the Root Biter (vanilla animation system, like the warden's and the camel's).
Generated by tools/monsters/root_biter.py - edit the animations there, not here: the same data drives the preview
renderer. Rotations in degrees and positions in pixels are added to the model's rest pose."""

if __name__ == "__main__":
    mk.run(sys.modules[__name__], sys.argv)
