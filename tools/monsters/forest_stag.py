"""Forest Stag - model, textures and animations (single source, see monsterkit.py).

Owner concept sheet "Waldhirsch" (2026-12-13): a brown stag with a beige chest, big blocky antlers hung with moss,
a cape of moss over its back and white tail. 2 blocks tall with the antlers: one model pixel is about 21.4 sheet
pixels.

  python3 tools/monsters/forest_stag.py                  textures + Java (layer, animations)
  python3 tools/monsters/forest_stag.py read <sheet>     read the texture from the concept sheet again
  python3 tools/monsters/forest_stag.py preview [dir]    preview sheets
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import monsterkit as mk  # noqa: E402
from monsterkit import View  # noqa: E402

NAME = "forest_stag"
TEX_W, TEX_H = 128, 128
PACKAGE, CLASS = "foreststag", "ForestStag"


# One antler, measured for the stag's right side (-x) and mirrored: (x0, x1, h0, h1, z0, z1). The sheet's front view
# gives the spread, its side view how far the antler sweeps back.
ANTLER = (
    (-3, -1, 25, 27, -11, -9),     # base on the head
    (-5, -2, 26, 28, -10, -8),     # rising outwards
    (-4, -3, 28, 30, -10, -8),     # front tine
    (-6, -3, 26, 28, -9, -2),      # lower beam sweeping back
    (-4, -3, 28, 30, -6, -4),      # middle tine
    (-8, -5, 28, 30, -6, 1),       # upper beam further out
    (-7, -6, 30, 32, -3, -1),      # the tallest tine
    (-8, -7, 30, 32, -1, 1),       # outer tine at the back
)

# The female's very short antlers (owner 2026-12-13): a small fork on the same base, same notation.
SHORT_ANTLER = (
    (-3, -1, 25, 27, -11, -9),     # base on the head
    (-4, -3, 27, 29, -11, -10),    # short front tine
    (-2, -1, 27, 28, -10, -9),     # stub
)


def build():
    r = mk.Rig()
    r.part("body", "root", 0, 13.5, 0)
    r.box("body", -4, 4, 9.5, 17.5, -8.5, 8.5, "fur")                # torso under its moss cape
    r.part("tail", "body", 0, 16, 8.5)
    r.box("tail", -1.5, 1.5, 10, 16, 8.5, 10.5, "fur")
    r.part("neck", "body", 0, 13, -7)                                # graze: the neck lowers the head
    r.box("neck", -3, 3, 9, 20, -11.5, -5.5, "fur")                  # neck with the beige chest in front
    r.part("head", "neck", 0, 20, -9)
    r.box("head", -3, 3, 20, 25, -13.5, -8.5, "fur")
    r.box("head", -1.5, 1.5, 20, 22, -15.5, -13.5, "fur")           # snout
    r.box("head", -6, -3, 23, 25, -9, -6, "fur", skin="ear")         # ears
    r.box("head", 3, 6, 23, 25, -9, -6, "fur", skin="ear_left")
    for side, sign in (("right", 1), ("left", -1)):
        name = f"{side}_antler"
        r.part(name, "head", -sign * 2, 25, -10)
        for x0, x1, h0, h1, z0, z1 in ANTLER:
            lo, hi = sorted((sign * x0, sign * x1))
            r.box(name, lo, hi, h0, h1, z0, z1, "antler")
    for side, sign in (("right", 1), ("left", -1)):
        name = f"{side}_short_antler"
        r.part(name, "head", -sign * 2, 25, -10)
        for x0, x1, h0, h1, z0, z1 in SHORT_ANTLER:
            lo, hi = sorted((sign * x0, sign * x1))
            r.box(name, lo, hi, h0, h1, z0, z1, "antler")
    r.part("moss_strands", "left_antler", 7, 28, -2)                 # moss hanging from the left antler
    r.box("moss_strands", 6.5, 7.5, 22, 28, -2.5, -1.5, "strand")
    r.box("moss_strands", 7.5, 8.5, 24, 28, -3.5, -2.5, "strand")
    r.part("right_front_leg", "root", -2, 10, -7)
    r.box("right_front_leg", -3.5, -0.5, 0, 10, -9, -5, "leg")
    r.part("right_hind_leg", "root", -2, 10, 6)
    r.box("right_hind_leg", -3.5, -0.5, 0, 7, 4, 8, "leg")
    r.box("right_hind_leg", -3.5, -0.5, 7, 10, 3, 8, "leg")          # thigh
    r.mirror("right_front_leg")
    r.mirror("right_hind_leg")
    parts = r.parts
    mk.pack(parts, TEX_W, TEX_H)
    global _PARTS
    _PARTS = parts
    return parts


SHEET_SCALE = 21.4
SHEET = "/mnt/user-data/uploads/2309c20b-image.png"
FRONT = View("front", (331.0, 700.0, 21.4, 21.4))
BACK = View("back", (1448.5, 700.0, 21.4, 21.4))
SIDE = View("side", (925.0, 700.0, 21.4, 21.4))
VIEWS = [FRONT, BACK, SIDE]
CROPS = {"front": (140, 0, 540, 720), "side": (560, 0, 1180, 720), "back": (1250, 0, 1650, 720)}
PREVIEW_SCALE, PREVIEW_CENTRE = 13, (0, -2, 0)
CMP_SCALE = 21

COLOURS = 20
OUTLINE = 70
REACH = (0, 0)


def is_lava(c):
    return False        # nothing glows on the stag


def is_rock(c):
    return _kind(c) == "fur"


def _kind(c):
    r, g, b = c[:3]
    if g > r + 8 and g > b + 40:
        return "moss"
    if r > 160 and g > 135:
        return "beige"
    if sum(c[:3]) < 190:
        return "hoof"
    return "fur"


def _tones(palette, kind):
    tones = [c for c in palette if _kind(c) == kind]
    return tones or [palette[len(palette) // 2]]


def plate(part, box, face, world, palette, rock, hot):
    """Faces the sheet does not show: the moss cape on the back, beige antlers, brown fur everywhere else."""
    pick = lambda tones: tones[int(mk.hash01("stag", face, *[math.floor(v) for v in world]) * len(tones))]  # noqa
    if box.mat == "antler":
        return pick(_tones(palette, "beige")[-3:])
    if box.mat == "strand":
        return pick(_tones(palette, "moss"))
    if face == "top" and part.name in ("body", "neck", "head"):
        return pick(_tones(palette, "moss"))
    if face == "bottom" and box.mat == "leg":
        return min(_tones(palette, "hoof"), key=sum)
    return None


EYE, EYE_WHITE, NOSE = (30, 26, 24), (226, 214, 190), (52, 40, 36)


def paint_where(parts, filled, part, index, face, colour, x=None, h=None, z=None):
    """Paints every texel of a face whose centre lies in the given ranges (rig measurements: x, height, z)."""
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
    """The sheet's dark eyes and nose fall under the reader's outline filter: painted after the sheet - the eyes only on
    the sides of the head (owner 2026-12-13: an animal has two eyes; the sheet's front view shows the same two eyes
    from the front). The moss cape keeps a closed band along the top of the back like in the sheet's side view."""
    for face in ("west", "east"):
        paint_where(parts, filled, "head", 0, face, EYE, h=(22, 23), z=(-11.5, -10.5))
        paint_where(parts, filled, "head", 0, face, EYE_WHITE, h=(22, 23), z=(-10.5, -9.5))
        paint_where(parts, filled, "head", 1, face, NOSE, h=(21, 22), z=(-15.5, -14.5))
    paint_where(parts, filled, "head", 1, "north", NOSE, x=(-1, 1), h=(21, 22))
    # The sheet's front view shows the eyes' white glint at the corners of the face: fur there, the eyes sit on the sides.
    fur = sorted(_tones(palette, "fur"), key=sum)
    for x in ((-3, -2), (2, 3)):
        paint_where(parts, filled, "head", 0, "north", fur[len(fur) // 2], x=x, h=(22, 23))
    moss = _tones(palette, "moss")
    for face in ("west", "east", "north", "south"):
        grid = filled[mk.face_key("body", 0, face)]
        for b in range(2):
            for a, c in enumerate(grid[b]):
                if _kind(c) != "moss":
                    grid[b][a] = moss[int(mk.hash01("cape", face, a, b) * len(moss))]


def spawn_egg(palette):
    fur = _tones(palette, "fur")[:4]
    moss = _tones(palette, "moss")
    beige = _tones(palette, "beige")
    spots = {(x, y): moss[(x + y) % len(moss)] for x, y in ((6, 1), (7, 1), (8, 1), (9, 1), (5, 2), (6, 2), (9, 2),
                                                            (10, 2), (5, 3), (10, 3), (7, 3))}
    spots.update({(x, y): beige[-1] for x, y in ((6, 9), (7, 9), (8, 9), (7, 10), (8, 10), (7, 11))})
    return mk.egg_from(NAME, fur, spots)


def _keys(*rows):
    return [tuple(row) for row in rows]


def animations():
    # Walk: diagonal legs together like the vanilla quadrupeds; the neck nods a little, the tail swings.
    walk = {}
    for name in ("front", "hind"):
        for side in ("right", "left"):
            phase = 0.5 if (name == "front") == (side == "right") else 0.0
            walk[f"{side}_{name}_leg"] = {"rot": mk.wave(1.0, (30, 0, 0), phase, 8)}
    walk["neck"] = {"rot": mk.wave(1.0, (3, 0, 0), 0.0, 8, lambda x: math.sin(2 * x))}
    walk["tail"] = {"rot": mk.wave(1.0, (0, 0, 8), 0.0, 8)}
    idle = {"tail": {"rot": _keys((0, 0, 0, 0), (2.0, 0, 0, 0), (2.15, 0, 0, 14), (2.3, 0, 0, -10), (2.45, 0, 0, 0),
                                  (4, 0, 0, 0))},
            "neck": {"rot": _keys((0, 0, 0, 0), (2.0, 2, 0, 0), (4, 0, 0, 0))},
            "moss_strands": {"rot": mk.wave(4.0, (6, 0, 4), 0.0, 8)}}
    # Graze: the neck sinks to the grass, the head nibbles, then it lifts again.
    graze = {"neck": {"rot": _keys((0, 0, 0, 0), (0.5, 65, 0, 0), (2.5, 65, 0, 0), (3.0, 0, 0, 0))},
             "head": {"rot": _keys((0, 0, 0, 0), (0.5, 15, 0, 0), (0.8, 25, 0, 0), (1.1, 15, 0, 0), (1.4, 25, 0, 0),
                                   (1.7, 15, 0, 0), (2.0, 25, 0, 0), (2.3, 15, 0, 0), (2.5, 15, 0, 0),
                                   (3.0, 0, 0, 0))}}
    # Stomp: it rears up on its hind legs and comes down hard at 0.5 s.
    stomp = {"body": {"rot": _keys((0, 0, 0, 0), (0.3, -25, 0, 0), (0.45, -25, 0, 0), (0.55, 4, 0, 0), (1.0, 0, 0, 0)),
                      "pos": _keys((0, 0, 0, 0), (0.3, 0, 3, 0), (0.45, 0, 3, 0), (0.55, 0, -0.5, 0), (1.0, 0, 0, 0))},
             "right_front_leg": {"rot": _keys((0, 0, 0, 0), (0.3, -60, 0, 0), (0.45, -70, 0, 0), (0.55, 0, 0, 0),
                                              (1.0, 0, 0, 0)),
                                 "pos": _keys((0, 0, 0, 0), (0.3, 0, 5, 1), (0.45, 0, 5, 1), (0.55, 0, 0, 0),
                                              (1.0, 0, 0, 0))},
             "left_front_leg": {"rot": _keys((0, 0, 0, 0), (0.3, -50, 0, 0), (0.45, -60, 0, 0), (0.55, 0, 0, 0),
                                             (1.0, 0, 0, 0)),
                                "pos": _keys((0, 0, 0, 0), (0.3, 0, 5, 1), (0.45, 0, 5, 1), (0.55, 0, 0, 0),
                                             (1.0, 0, 0, 0))},
             "right_hind_leg": {"rot": _keys((0, 0, 0, 0), (0.3, 20, 0, 0), (0.45, 20, 0, 0), (0.55, 0, 0, 0),
                                             (1.0, 0, 0, 0))},
             "left_hind_leg": {"rot": _keys((0, 0, 0, 0), (0.3, 20, 0, 0), (0.45, 20, 0, 0), (0.55, 0, 0, 0),
                                            (1.0, 0, 0, 0))},
             "neck": {"rot": _keys((0, 0, 0, 0), (0.3, -15, 0, 0), (0.55, 25, 0, 0), (1.0, 0, 0, 0))}}
    # Ram hit: the lowered antlers jerk up through the target.
    ram = {"neck": {"rot": _keys((0, 35, 0, 0), (0.12, 50, 0, 0), (0.3, -20, 0, 0), (0.6, 0, 0, 0))},
           "head": {"rot": _keys((0, 0, 0, 0), (0.12, 10, 0, 0), (0.3, -15, 0, 0), (0.6, 0, 0, 0))}}
    return [
        {"name": "WALK", "length": 1.0, "loop": True, "bones": walk,
         "doc": "Walk: diagonal legs move together, the neck nods, the tail swings."},
        {"name": "IDLE", "length": 4.0, "loop": True, "bones": idle,
         "doc": "Standing: the tail flicks, the neck breathes, the moss in the antlers sways."},
        {"name": "GRAZE", "length": 3.0, "bones": graze,
         "doc": "Graze: the neck sinks to the grass, the head nibbles, then it lifts again."},
        {"name": "STOMP", "length": 1.0, "bones": stomp,
         "doc": "Stomp: it rears up on its hind legs and comes down hard at 0.5 s."},
        {"name": "RAM", "length": 0.6, "bones": ram,
         "doc": "Ram hit: the lowered antlers jerk up through the target."},
    ]


ANIMATION_DOC = """Keyframe animations of the Forest Stag (vanilla animation system, like the warden's and the camel's).
Generated by tools/monsters/forest_stag.py - edit the animations there, not here: the same data drives the preview
renderer. Rotations in degrees and positions in pixels are added to the model's rest pose."""

if __name__ == "__main__":
    mk.run(sys.modules[__name__], sys.argv)
