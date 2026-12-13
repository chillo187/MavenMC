"""Magma Beetle - model, textures and animations (single source, see monsterkit.py).

Owner concept sheet "Magmakaefer" (2026-12-13): a low beetle under a stepped dome of rock with broad lava cracks, a
plated head with glowing eyes and two orange mandibles, six sturdy legs with glowing feet. One pixel of the sheet is
one model pixel: about one block wide and tall.

  python3 tools/monsters/magma_beetle.py                  textures + Java (layer, animations)
  python3 tools/monsters/magma_beetle.py read <sheet>     read the texture from the concept sheet again
  python3 tools/monsters/magma_beetle.py preview [dir]    preview sheets
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import monsterkit as mk  # noqa: E402
from monsterkit import View  # noqa: E402

NAME = "magma_beetle"
TEX_W, TEX_H = 128, 64
PACKAGE, CLASS = "magmabeetle", "MagmaBeetle"
# Hips of the front, middle and hind legs: (x, z, lean outwards, lean forwards(-)/backwards(+)).
LEGS = (("front", -6.0, -5.0, 0.12, -0.18), ("middle", -7.5, 1.0, 0.25, 0.04), ("hind", -7.0, 6.5, 0.18, 0.22))


def build():
    r = mk.Rig()
    r.part("body", "root", 0, 8, 0)
    r.box("body", -5, 5, 4, 9, -6, 7, "belly")               # underside with the glowing belly
    r.box("body", -8, 8, 8, 10, -7, 9, "shell")              # rim with the lava band
    r.box("body", -8, 8, 10, 15, -5, 6, "shell")             # dome
    r.box("body", -7, 7, 10, 13, 6, 8, "shell")              # the dome steps down towards the back
    r.box("body", -4, 4, 10, 16, -6, -5, "shell")            # raised plate at the front
    r.box("body", -5, 5, 15, 16, -5, 4, "shell")
    r.box("body", -4, 4, 16, 17, -5, 2, "shell")

    r.part("head", "body", 0, 6, -6)
    r.box("head", -6, 6, 2, 10, -11, -6, "rock")
    r.box("head", -3, 3, 5, 9, -12, -11, "rock")             # nose plate between the eyes
    r.part("right_mandible", "head", -2.5, 5.5, -11, (-0.3, 0, 0))
    r.box("right_mandible", -3.5, -1.5, 0.5, 5.5, -12.5, -10.5, "mandible")
    r.mirror("right_mandible")

    for name, x, z, splay, rake in LEGS:
        r.part(f"right_{name}_leg", "root", x, 7.9, z, (rake, 0, splay))
        r.box(f"right_{name}_leg", x - 1.5, x + 1.5, -0.1, 7.9, z - 1.5, z + 1.5, "leg", skin="right_leg")
        r.mirror(f"right_{name}_leg", parent="root")
    parts = r.parts
    mk.pack(parts, TEX_W, TEX_H)
    global _PARTS
    _PARTS = parts
    return parts


SHEET_SCALE = 15.0
FRONT = View("front", (187.0, 383.0, 15.0, 15.0))
BACK = View("back", (897.5, 387.0, 14.2, 14.7))
# The legs take their sides from the sheet's middle leg, the one it shows square on.
_LEG_SIDE = [((-1.5, 7.9), (567, 287)), ((1.5, 7.9), (612, 287)), ((1.5, 0), (617, 387)), ((-1.5, 0), (572, 387))]
SIDE = View("side", (567.5, 386.0, 17.5, 14.6), skip=("right_middle_leg", "left_middle_leg", "right_hind_leg",
                                                      "left_hind_leg"),
            part_fits={f"{side}_front_leg": [((h + LEGS[0][2], height), px) for (h, height), px in _LEG_SIDE]
                       for side in ("right", "left")})
VIEWS = [FRONT, BACK, SIDE]
COLOURS = 16
OUTLINE = 70
REACH = (2, 4)
GLOW, YELLOW, ORANGE, EMBER = (255, 240, 130), (253, 214, 20), (250, 120, 6), (224, 62, 10)


def is_rock(c):
    return c[0] < 150      # the beetle's rock is red-brown; the brighter browns belong to the mandibles


MANDIBLE = [(226, 112, 52), (206, 92, 40), (184, 76, 34), (160, 62, 30)]


def prepare(parts, faces, palette):
    """Legs and mandibles are painted after the sheet (dark rock, glowing feet; orange-brown mandibles), not read:
    the sheet shows them slanted and half hidden."""
    for part in parts:
        for index, box in enumerate(part.boxes):
            if box.mat in ("leg", "mandible"):
                for face in mk.FACES:
                    faces.pop(mk.face_key(part.name, index, face), None)


def plate(part, box, face, world, palette, rock, hot):
    if box.mat == "belly" and face == "bottom":
        return hot(part, box, face, world)
    if box.mat in ("leg", "mandible"):
        inv = __import__("numpy").linalg.inv(__import__("numpy").array(mk.matrices(_PARTS)[part.name]))
        local = inv @ [world[0], world[1], world[2], 1.0]
        row = int(math.floor(local[1] - box.y + 1e-4))      # texel row from the top of the cuboid
        if box.mat == "mandible":
            return MANDIBLE[min(3, max(0, row - 1 + (1 if face in ("south", "bottom") else 0)))]
        if face == "bottom" or row >= box.h - 1:
            return YELLOW if face != "south" else ORANGE
        if row == box.h - 2:
            return ORANGE
        if row == box.h - 3:
            return EMBER if mk.hash01("foot", part.name[:5], face, round(local[0]), round(local[2])) < 0.7 else ORANGE
    return None


def finish(parts, filled, palette):
    # Eyes like the sheet's: big glowing squares left and right of the nose plate, reaching round the corners.
    eye = [[YELLOW, GLOW], [YELLOW, YELLOW]]
    mk.paint_rows(filled, "head", 0, "north", 1, 2, eye)
    mk.paint_rows(filled, "head", 0, "north", 9, 2, [row[::-1] for row in eye])
    mk.paint_rows(filled, "head", 0, "west", 3, 2, [[ORANGE, YELLOW], [ORANGE, YELLOW]])
    mk.paint_rows(filled, "head", 0, "east", 0, 2, [[YELLOW, ORANGE], [YELLOW, ORANGE]])


def glows(part, box, face, c):
    return box.mat != "mandible" and mk.is_lava(c)


def spawn_egg(palette):
    rock = [c for c in palette if not mk.is_lava(c)][1:5]
    spots = {(6, 3): ORANGE, (7, 3): YELLOW, (8, 4): ORANGE, (9, 5): YELLOW, (5, 6): YELLOW, (6, 6): ORANGE,
             (10, 7): ORANGE, (4, 9): ORANGE, (5, 9): YELLOW, (7, 9): ORANGE, (8, 10): YELLOW, (9, 10): ORANGE,
             (11, 10): YELLOW, (6, 12): ORANGE, (7, 12): YELLOW}
    return mk.egg_from(NAME, rock, spots)


def _keys(*rows):
    return [tuple(row) for row in rows]


def animations():
    # Scuttle: alternating tripods like a real beetle - front and hind leg of one side move with the middle leg of
    # the other; a leg lifts outwards while it travels forward.
    walk = {}
    for name, _, _, _, _ in LEGS:
        for side, sign in (("right", 1), ("left", -1)):
            tripod = (name == "middle") != (side == "right")
            phase = 0.5 if tripod else 0.0
            keys = []
            for i in range(9):
                t = i / 8 - phase
                swing = 24 * math.sin(2 * math.pi * t)                       # + = foot back
                lift = 14 * max(0.0, -math.cos(2 * math.pi * t))             # while the foot travels forward
                keys.append((0.4 * i / 8, swing, 0, sign * lift))
            walk[f"{side}_{name}_leg"] = {"rot": keys}
    walk["body"] = {"rot": mk.wave(0.4, (0, 0, 2.0), 0.0, 8, math.cos),
                    "pos": [(0.4 * i / 8, 0, 0.3 * abs(math.sin(2 * math.pi * i / 8)), 0) for i in range(9)]}
    walk["head"] = {"rot": mk.wave(0.4, (0, 3.0, 0), 0.0, 8, math.cos)}
    idle = {
        "body": {"pos": _keys((0, 0, 0, 0), (1.5, 0, 0.3, 0), (3, 0, 0, 0))},
        "head": {"rot": _keys((0, 0, 0, 0), (0.8, 2, 5, 0), (1.5, 0, 0, 0), (2.3, 2, -5, 0), (3, 0, 0, 0))},
        "right_mandible": {"rot": _keys((0, 0, 0, 0), (1.0, 0, 0, 0), (1.2, 0, 0, 9), (1.4, 0, 0, 0), (1.6, 0, 0, 9),
                                        (1.8, 0, 0, 0), (3, 0, 0, 0))},
        "left_mandible": {"rot": _keys((0, 0, 0, 0), (1.0, 0, 0, 0), (1.2, 0, 0, -9), (1.4, 0, 0, 0), (1.6, 0, 0, -9),
                                       (1.8, 0, 0, 0), (3, 0, 0, 0))},
    }
    # Bite: the mandibles spread, the beetle rams its head forward and they snap shut.
    bite = {
        "body": {"pos": _keys((0, 0, 0, 0), (0.1, 0, 0, 1.0), (0.2, 0, 0, -2.0), (0.4, 0, 0, 0)),
                 "rot": _keys((0, 0, 0, 0), (0.1, -5, 0, 0), (0.2, 6, 0, 0), (0.4, 0, 0, 0))},
        "head": {"pos": _keys((0, 0, 0, 0), (0.1, 0, 0, 0.5), (0.2, 0, 0, -2.0), (0.4, 0, 0, 0)),
                 "rot": _keys((0, 0, 0, 0), (0.1, -12, 0, 0), (0.2, 8, 0, 0), (0.4, 0, 0, 0))},
        "right_mandible": {"rot": _keys((0, 0, 0, 0), (0.1, -15, 0, 30), (0.17, -15, 0, 30), (0.22, 10, 0, -8),
                                        (0.4, 0, 0, 0))},
        "left_mandible": {"rot": _keys((0, 0, 0, 0), (0.1, -15, 0, -30), (0.17, -15, 0, -30), (0.22, 10, 0, 8),
                                       (0.4, 0, 0, 0))},
    }
    return [
        {"name": "WALK", "length": 0.4, "loop": True, "bones": walk,
         "doc": "Scuttle: alternating tripods (front and hind leg of one side with the middle leg of the other), a "
                "leg lifts outwards while it travels forward, the body rocks."},
        {"name": "IDLE", "length": 3.0, "loop": True, "bones": idle,
         "doc": "Standing: the body rises and sinks a little, the head looks left and right, the mandibles click."},
        {"name": "BITE", "length": 0.4, "bones": bite,
         "doc": "Bite: the mandibles spread, the beetle rams its head forward and they snap shut."},
    ]


ANIMATION_DOC = """Keyframe animations of the Magma Beetle (vanilla animation system, like the warden's and the camel's).
Generated by tools/monsters/magma_beetle.py - edit the animations there, not here: the same data drives the preview
renderer. Rotations in degrees and positions in pixels are added to the model's rest pose."""

if __name__ == "__main__":
    mk.run(sys.modules[__name__], sys.argv)
