"""Ghost Stump - model, textures and animations (single source, see monsterkit.py).

Owner concept sheet "Geisterbaumstumpf" (2026-12-13): a walking tree stump - a square trunk of wood with dark bark
furrows, a cap of moss dripping down its sides, tall grass blades on top (owner: no flower), two glowing eyes in dark
sockets, two branch arms with twig fingers and moss, two stubby legs. One model pixel is 20.4 sheet pixels (about 1.7
blocks with the grass).

  python3 tools/monsters/ghost_stump.py                  textures + Java (layer, animations)
  python3 tools/monsters/ghost_stump.py read <sheet>     read the texture from the concept sheet again
  python3 tools/monsters/ghost_stump.py preview [dir]    preview sheets
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import monsterkit as mk  # noqa: E402
from monsterkit import View  # noqa: E402

NAME = "ghost_stump"
TEX_W, TEX_H = 128, 64
PACKAGE, CLASS = "ghoststump", "GhostStump"
# The sheet's palette (Farbpalette - Geisterbaumstumpf).
DARK_WOOD, WOOD, LIGHT_WOOD, RING = (96, 64, 40), (130, 88, 54), (166, 120, 74), (206, 176, 128)
MOSS_DARK, MOSS, GRASS, GLOW = (86, 104, 44), (118, 140, 54), (166, 184, 72), (255, 240, 176)
# Grass blades on the cap (x0, x1, z0, z1, top) and their bent tips (x0, x1, h0, h1, z0, z1).
BLADES = ((-1, 1, -1, 0, 27), (2, 3, 0, 1, 25), (-4, -3, 1, 2, 24), (5, 6, -2, -1, 23), (-6, -5, -1, 0, 24),
          (1, 2, 3, 4, 24), (-2, -1, 4, 5, 23))
TIPS = ((3, 4, 24, 25, 0, 1), (-5, -4, 23, 24, 1, 2), (1, 2, 26, 27, -1, 0))


def build():
    r = mk.Rig()
    r.part("body", "root", 0, 5, 0)                                   # the trunk sways on its legs
    r.box("body", -6, 6, 5, 20, -6, 6, "wood")                        # trunk
    r.box("body", -9, 9, 17.5, 20.5, -7.5, 7.5, "cap")               # moss cap, wider than the trunk
    r.part("grass", "body", 0, 20.5, 0)
    for x0, x1, z0, z1, top in BLADES:
        r.box("grass", x0, x1, 20.5, top + 0.5, z0, z1, "blade")
    for x0, x1, h0, h1, z0, z1 in TIPS:
        r.box("grass", x0, x1, h0 + 0.5, h1 + 0.5, z0, z1, "blade")
    # Arms: branches hanging from the trunk's sides, splayed outwards, twig fingers at the end, a twig at the elbow.
    r.part("right_arm", "body", -6.5, 12, 0, (0.0, 0.0, 0.5))
    r.box("right_arm", -8, -5, 4, 12, -1.5, 1.5, "branch")
    r.box("right_arm", -8, -7, 1, 4, -1.5, -0.5, "twig")
    r.box("right_arm", -6, -5, 2, 4, 0.5, 1.5, "twig")
    r.box("right_arm", -9, -8, 2, 5, -0.5, 0.5, "twig")
    r.box("right_arm", -10, -8, 9, 10, -0.5, 0.5, "twig")
    r.box("right_arm", -11, -10, 9, 11, -0.5, 0.5, "twig")
    r.mirror("right_arm", parent="body")
    r.part("right_leg", "root", -3, 5, 0)
    r.box("right_leg", -5, -1, 1, 5, -2, 2, "wood")
    r.box("right_leg", -5.5, -0.5, 0, 1, -3, 3, "foot")
    r.mirror("right_leg")
    parts = r.parts
    mk.pack(parts, TEX_W, TEX_H)
    global _PARTS
    _PARTS = parts
    return parts


SHEET_SCALE = 20.4
SHEET = "/mnt/user-data/uploads/76a1daa8-image.png"
_ONLY = (("body", 0), ("body", 1))
FRONT = View("front", (302.5, 694.0, 20.4, 20.4), only=_ONLY)
SIDE = View("side", (769.0, 694.0, 20.4, 20.4), only=_ONLY)
BACK = View("back", (1244.0, 694.0, 20.4, 20.4), only=_ONLY)
VIEWS = [FRONT, SIDE, BACK]
CROPS = {"front": (30, 120, 580, 710), "side": (600, 120, 950, 710), "back": (980, 120, 1520, 710)}
PREVIEW_SCALE, PREVIEW_CENTRE = 13, (0, 10, 0)
CMP_SCALE = 18
COLOURS = 24
OUTLINE = 25
# The sheet's dark bark furrows, eye sockets and the shadows under the moss are part of the texture (owner
# 2026-12-13: the dark contours were missing, above all in the face).
KEEP_DARK = True
REACH = (0, 0)


def is_lava(c):
    return False


def is_rock(c):
    return not c[1] > c[0] + 5


def _local(part, world):
    import numpy as np
    inv = np.linalg.inv(np.array(mk.matrices(_PARTS)[part.name]))
    return inv @ [world[0], world[1], world[2], 1.0]


def plate(part, box, face, world, palette, rock, hot):
    pick = lambda tones, *k: tones[int(mk.hash01("stump", face, *k, *[math.floor(v) for v in world]) * len(tones))]  # noqa
    h = 24.0 - world[1]
    if box.mat == "blade":
        return pick([MOSS, GRASS, MOSS_DARK]) if h > 22 else pick([MOSS_DARK, MOSS])
    if box.mat == "cap":
        return pick([MOSS, GRASS, MOSS, MOSS_DARK]) if face != "bottom" else pick([MOSS_DARK, DARK_WOOD])
    if box.mat in ("branch", "twig"):
        if box.mat == "branch" and face == "top":
            return pick([MOSS, GRASS])
        row = _local(part, world)[1] - box.y if box.mat == "branch" else 99
        if row < 2.5 and face in ("west", "east", "north", "south"):
            return pick([MOSS, MOSS_DARK, WOOD])          # moss on the shoulder like the sheet's
        return pick([WOOD, LIGHT_WOOD, WOOD, DARK_WOOD])
    if box.mat == "foot":
        return pick([DARK_WOOD, (84, 56, 34)])
    if box.mat == "wood" and face == "top":
        return pick([RING, LIGHT_WOOD, RING])              # year rings on top of the legs
    if box.mat == "wood" and face == "bottom":
        return pick([DARK_WOOD, WOOD])
    return None


def prepare(parts, faces, palette):
    """Glowing texels the reader took from the sheet's eyes are dropped: the eyes are painted on the front only
    (owner 2026-12-13: two eyes, not also on the sides). On the trunk's sides the sheet's side view shows the arm in
    front of the trunk: that part is not read (it becomes bark)."""
    mats = mk.matrices(parts)
    box = parts[0].boxes[0]
    for key, rows in faces.items():
        side = key in ("body/0/west", "body/0/east")
        face = key.rsplit("/", 1)[1]
        for b, row in enumerate(rows):
            for i, c in enumerate(row):
                if c is None:
                    continue
                if sum(c) > 560 or (c[0] > 190 and c[1] > 170):
                    row[i] = None
                elif side:
                    x, y, z = mk.apply(mats["body"], mk.texel_point(box, face, i, b))
                    if (-3.0 < z < 3.0 and 24.0 - y < 13.5) or (z < -3.5 and 10.0 < 24.0 - y < 15.0):
                        row[i] = None           # the arm, and the sheet's eye seen from the side


def finish(parts, filled, palette):
    """Two glowing eyes on the front of the trunk where the sheet has them (its dark sockets are read from it)."""
    grid = filled[mk.face_key("body", 0, "north")]
    socket = (58, 38, 24)
    for a in (4, 8):
        for b in range(5, 10):           # dark sockets one texel round the eyes, like the sheet's
            for aa in (a - 1, a, a + 1):
                grid[b][aa] = socket
        for b in (6, 7):                 # trunk top at h 20: rows 6-7 are h 14 to 12
            grid[b][a] = GLOW
        grid[10][a] = socket             # the dark furrow running down from each socket


def glows(part, box, face, c):
    return tuple(c[:3]) == GLOW


def spawn_egg(palette):
    spots = {(x, y): (MOSS if (x + y) % 2 else GRASS) for x in range(3, 13) for y in (1, 2, 3)}
    spots.update({(6, 7): GLOW, (9, 7): GLOW, (6, 8): GLOW, (9, 8): GLOW, (5, 1): (240, 240, 230), (5, 0): GLOW})
    return mk.egg_from(NAME, [WOOD, DARK_WOOD, LIGHT_WOOD], spots)


def _keys(*rows):
    return [tuple(row) for row in rows]


def animations():
    # Walk: stubby legs swing, the trunk rocks from side to side, the arms swing opposite to the legs.
    # (owner 2026-12-13: the legs have to move visibly) big steps, the foot lifts while it swings forward.
    def step(phase):
        return {"rot": mk.wave(0.9, (50, 0, 0), phase, 8),
                "pos": [(0.9 * i / 8, 0, 1.2 * max(0.0, -math.sin(2 * math.pi * (i / 8 - phase))), 0)
                        for i in range(9)]}
    walk = {"right_leg": step(0.0),
            "left_leg": step(0.5),
            "body": {"rot": mk.wave(0.9, (0, 0, 6), 0.0, 8, math.cos),
                     "pos": [(0.9 * i / 8, 0, 0.8 * abs(math.sin(2 * math.pi * i / 8)), 0) for i in range(9)]},
            "right_arm": {"rot": mk.wave(0.9, (20, 0, 0), 0.5, 8)},
            "left_arm": {"rot": mk.wave(0.9, (20, 0, 0), 0.0, 8)},
            "grass": {"rot": mk.wave(0.9, (0, 0, 5), 0.2, 8, math.cos)}}
    idle = {"right_arm": {"rot": mk.wave(4.0, (4, 0, 3), 0.0, 8)},
            "left_arm": {"rot": mk.wave(4.0, (4, 0, -3), 0.3, 8)},
            "grass": {"rot": mk.wave(4.0, (3, 0, 4), 0.0, 8)},
            "body": {"pos": _keys((0, 0, 0, 0), (2.0, 0, 0.3, 0), (4.0, 0, 0, 0))}}
    # Branch swing: the right arm swings up and back, then sweeps down and across.
    swing = {"right_arm": {"rot": _keys((0, 0, 0, 0), (0.25, -110, 0, 10), (0.4, -20, -20, -20), (0.7, 0, 0, 0))},
             "body": {"rot": _keys((0, 0, 0, 0), (0.25, 0, 15, 0), (0.4, 0, -20, 0), (0.7, 0, 0, 0))}}
    # Root grip: both arms rise and slam down to the ground; the trunk dips.
    roots = {"right_arm": {"rot": _keys((0, 0, 0, 0), (0.4, -150, 0, -20), (0.55, -40, 0, 10), (1.0, 0, 0, 0))},
             "left_arm": {"rot": _keys((0, 0, 0, 0), (0.4, -150, 0, 20), (0.55, -40, 0, -10), (1.0, 0, 0, 0))},
             "body": {"rot": _keys((0, 0, 0, 0), (0.4, -8, 0, 0), (0.55, 12, 0, 0), (1.0, 0, 0, 0)),
                      "pos": _keys((0, 0, 0, 0), (0.4, 0, 1, 0), (0.55, 0, -1, 0), (1.0, 0, 0, 0))}}
    return [
        {"name": "WALK", "length": 0.9, "loop": True, "bones": walk,
         "doc": "Walk: the stubby legs swing, the trunk rocks, the arms swing opposite to the legs, the grass sways."},
        {"name": "IDLE", "length": 4.0, "loop": True, "bones": idle,
         "doc": "Standing: the arms and the grass sway a little, the trunk breathes."},
        {"name": "SWING", "length": 0.7, "bones": swing,
         "doc": "Branch swing: the right arm swings up and back, then sweeps down and across."},
        {"name": "ROOTS", "length": 1.0, "bones": roots,
         "doc": "Root grip: both arms rise and slam down to the ground, the trunk dips."},
    ]


ANIMATION_DOC = """Keyframe animations of the Ghost Stump (vanilla animation system, like the warden's and the camel's).
Generated by tools/monsters/ghost_stump.py - edit the animations there, not here: the same data drives the preview
renderer. Rotations in degrees and positions in pixels are added to the model's rest pose."""

CLOSED_LID = (88, 58, 36)


def sleeping_texture(parts, base):
    """The texture while it rests by day (owner 2026-12-13: eyes closed): the eyes become a closed lid - the socket
    stays dark, a line of bark closes it."""
    img = base.copy()
    fu, fv, fw, fh = mk.face_regions(parts[0].boxes[0])["north"]
    socket = (58, 38, 24, 255)
    for a in (4, 8):
        img.putpixel((fu + a, fv + 6), socket)
        img.putpixel((fu + a, fv + 7), CLOSED_LID + (255,))
    return img


if __name__ == "__main__":
    _parts, _base, _glow = mk.run(sys.modules[__name__], sys.argv)
    sleeping_texture(_parts, _base).save(mk.ASSETS / "entity" / NAME / f"{NAME}_sleeping.png")
