"""Flame Ghost - model, textures and animations (single source, see monsterkit.py).

Owner concept sheet "Flammengeist" (2026-12-13): a hovering ghost of glowing rock and flame - horned head with big
glowing eyes, slanted shoulder plates, burning arms and a body that tapers into a flame instead of legs.

  python3 tools/monsters/flame_ghost.py                  textures + Java (layer, animations)
  python3 tools/monsters/flame_ghost.py read <sheet>     read the texture from the concept sheet again
  python3 tools/monsters/flame_ghost.py preview [dir]    preview sheets
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import monsterkit as mk  # noqa: E402
from monsterkit import View  # noqa: E402

NAME = "flame_ghost"
TEX_W, TEX_H = 128, 64
PACKAGE, CLASS = "flameghost", "FlameGhost"
HOVER = 3            # the flame's tip floats this many pixels above the ground


def build():
    r = mk.Rig()
    r.part("body", "root", 0, 19, 0)
    r.box("body", -5, 5, 19, 25, -3.5, 3.5, "rock")              # chest with the lava "Y"
    r.box("body", -4, 4, 17, 19, -3, 3, "rock")          # waist
    r.box("body", -3, 3, 24, 26, -2, 2, "rock")              # neck
    r.part("tail_base", "body", 0, 17, 0)                    # the flame the body ends in, four swaying segments
    r.box("tail_base", -4, 4, 11, 17, -3, 3, "flame")
    r.part("tail_mid", "tail_base", 0, 11, 0)
    r.box("tail_mid", -3, 3, 8, 11, -2, 2, "flame")
    r.part("tail_end", "tail_mid", 0, 8, 0)
    r.box("tail_end", -2, 2, 5, 8, -1.5, 1.5, "flame")
    r.part("tail_tip", "tail_end", 0, 5, 0)
    r.box("tail_tip", -1, 1, 3, 5, -1, 1, "flame")

    r.part("head", "body", 0, 26, 0)
    r.box("head", -4, 4, 26, 34, -4, 4, "rock")
    r.box("head", -2.5, 2.5, 34, 36, -3, 3, "rock")          # crown
    r.box("head", -6, -4, 30, 32, -1, 1, "rock")             # horns: a stem, a broad burning blade, a tip
    r.box("head", -8, -4, 32, 37, -1.5, 1.5, "horn")
    r.box("head", -6, -4, 37, 39, -1, 1, "horn")
    r.box("head", 4, 6, 30, 32, -1, 1, "rock")
    r.box("head", 4, 8, 32, 37, -1.5, 1.5, "horn")
    r.box("head", 4, 6, 37, 39, -1, 1, "horn")

    r.part("right_arm", "body", -7, 23.5, 0)
    r.box("right_arm", -9, -5, 19, 24, -2, 2, "ember")       # upper arm
    r.part("right_pad", "right_arm", -7, 24.5, 0, (0, 0, -0.2))
    r.box("right_pad", -10, -4, 23, 26, -3, 3, "rock")       # slanted shoulder plate
    r.part("right_forearm", "right_arm", -8, 19.5, 0)
    r.box("right_forearm", -11, -6, 13, 20, -2.5, 2.5, "ember")
    r.box("right_forearm", -10, -6, 10, 13, -2, 2, "ember")  # hand
    r.mirror("right_arm")
    r.mirror("right_pad")
    r.mirror("right_forearm")
    parts = r.parts
    mk.pack(parts, TEX_W, TEX_H)
    global _PARTS
    _PARTS = parts
    return parts


SHEET_SCALE = 11.5
FRONT = View("front", (219.0, 449.5, 11.5, 11.5))
BACK = View("back", (827.5, 449.5, 11.5, 11.5))
SIDE = View("side", only=(("head", 0), "right_pad", "left_pad", "right_forearm", "left_forearm", "tail_base", "tail_mid",
                          "tail_end", "tail_tip"),
            part_fits={
                ("head", 0): [((-4, 34), (457, 50)), ((4, 34), (577, 50)), ((4, 26), (577, 148)), ((-4, 26), (457, 148))],
                "right_pad": [((-3, 26), (500, 137)), ((3, 26), (587, 155)), ((3, 23), (585, 195)), ((-3, 23), (500, 180))],
                "right_forearm": [((-2.5, 20), (498, 233)), ((2.5, 20), (573, 233)), ((2.5, 10), (573, 330)),
                                  ((-2.5, 10), (498, 330))],
                "tail_base": [((-3, 17), (483, 255)), ((3, 17), (573, 255)), ((3, 11), (573, 325)), ((-3, 11), (483, 325))],
                "tail_mid": [((-2, 11), (495, 325)), ((2, 11), (560, 325)), ((2, 8), (560, 360)), ((-2, 8), (495, 360))],
                "tail_end": [((-1.5, 8), (505, 360)), ((1.5, 8), (545, 360)), ((1.5, 5), (545, 395)), ((-1.5, 5), (505, 395))],
                "tail_tip": [((-1, 5), (515, 393)), ((1, 5), (537, 393)), ((1, 3), (537, 413)), ((-1, 3), (515, 413))],
            })
for _key in list(SIDE.part_fits):
    if isinstance(_key, str) and "right" in _key:
        SIDE.part_fits[_key.replace("right", "left")] = SIDE.part_fits[_key]
VIEWS = [FRONT, BACK, SIDE]
COLOURS = 18
OUTLINE = 70
REACH = (1, 2)


def is_rock(c):
    return True      # the ghost's rock is dark red


def plate(part, box, face, world, palette, rock, hot):
    """Surfaces no view shows: flame and horns stay fire, the arms are fire with chunks of rock."""
    if box.mat in ("flame", "horn"):
        return hot(part, box, face, world)
    if box.mat == "ember":
        key = tuple(math.floor(v + 1e-4) for v in world)
        return rock(part, box, face, world) if mk.hash01("ember", key) < 0.3 else hot(part, box, face, world)
    return None


GLOW, YELLOW, ORANGE, EMBER, RED = (255, 240, 130), (253, 214, 20), (250, 120, 6), (224, 62, 10), (168, 40, 16)


def finish(parts, filled, palette):
    # Eyes like the sheet's: two big bright rectangles with a glow around them.
    _ = None
    mk.paint_rows(filled, "head", 0, "north", 0, 2, [[_, EMBER, EMBER, _, _, EMBER, EMBER, _],
                                                     [EMBER, YELLOW, GLOW, RED, RED, GLOW, YELLOW, EMBER],
                                                     [EMBER, YELLOW, YELLOW, RED, RED, YELLOW, YELLOW, EMBER],
                                                     [_, EMBER, EMBER, _, _, EMBER, EMBER, _]])
    mk.paint_rows(filled, "head", 0, "west", 7, 3, [[ORANGE], [ORANGE]])     # the glow reaches round the corners
    mk.paint_rows(filled, "head", 0, "east", 0, 3, [[ORANGE], [ORANGE]])


def spawn_egg(palette):
    rock = [c for c in palette if not mk.is_lava(c)][1:5]
    lava = [c for c in palette if mk.is_lava(c)]
    hot, bright = lava[len(lava) // 2], lava[-1]
    spots = {(6, 5): bright, (9, 5): bright, (5, 5): hot, (10, 5): hot, (7, 8): hot, (8, 8): hot, (7, 9): bright,
             (8, 10): bright, (7, 11): hot, (8, 12): bright, (4, 9): hot, (11, 9): hot, (7, 13): hot}
    return mk.egg_from(NAME, rock, spots)


def _keys(*rows):
    return [tuple(row) for row in rows]


TAIL = ("tail_base", "tail_mid", "tail_end", "tail_tip")


def animations():
    # Hovering: the ghost bobs, the flame below it sways like a flame, the arms hang a little away from the body.
    idle = {"body": {"pos": [(3.0 * i / 8, 0, 1.0 * math.sin(2 * math.pi * i / 8), 0) for i in range(9)]},
            "head": {"rot": mk.wave(3.0, (1.5, 0, 0), 0.1, 8)}}
    for i, name in enumerate(TAIL):
        idle[name] = {"rot": [(3.0 * k / 12, 3 * math.sin(4 * math.pi * (k / 12 - 0.1 * i)), 0,
                               (4 + 3 * i) * math.sin(2 * math.pi * (k / 12 - 0.13 * i))) for k in range(13)]}
    for side, sign in (("right", 1), ("left", -1)):
        idle[f"{side}_arm"] = {"rot": [(3.0 * k / 8, 2 * math.sin(2 * math.pi * k / 8), 0,
                                        sign * (7 + 2 * math.sin(2 * math.pi * (k / 8 - 0.2)))) for k in range(9)]}
        idle[f"{side}_forearm"] = {"rot": [(3.0 * k / 8, -6 - 2 * math.sin(2 * math.pi * k / 8), 0, sign * 3)
                                           for k in range(9)]}
    # Gliding: the body leans into the movement and the flame and the arms trail behind.
    glide = {"body": {"rot": _keys((0, 12, 0, 0), (1, 12, 0, 0))},
             "head": {"rot": _keys((0, -10, 0, 0), (1, -10, 0, 0))},
             "right_arm": {"rot": _keys((0, 16, 0, 0), (1, 16, 0, 0))},
             "left_arm": {"rot": _keys((0, 16, 0, 0), (1, 16, 0, 0))}}
    for i, name in enumerate(TAIL):
        glide[name] = {"rot": _keys((0, 9 + 2 * i, 0, 0), (1, 9 + 2 * i, 0, 0))}
    # Fireball: the right arm snaps forward (the ball leaves the hand at the start), the body recoils.
    shoot = {
        "right_arm": {"rot": _keys((0, 0, 0, 0), (0.08, -92, -8, 0), (0.3, -88, -8, 0), (0.6, 0, 0, 0))},
        "right_forearm": {"rot": _keys((0, 0, 0, 0), (0.08, 6, 0, -3), (0.3, 6, 0, -3), (0.6, 0, 0, 0))},
        "left_arm": {"rot": _keys((0, 0, 0, 0), (0.1, 18, 0, -6), (0.6, 0, 0, 0))},
        "body": {"rot": _keys((0, 0, 0, 0), (0.1, -7, -10, 0), (0.3, -5, -8, 0), (0.6, 0, 0, 0)),
                 "pos": _keys((0, 0, 0, 0), (0.1, 0, 0, 1.0), (0.6, 0, 0, 0))},
        "head": {"rot": _keys((0, 0, 0, 0), (0.1, 5, 10, 0), (0.3, 4, 8, 0), (0.6, 0, 0, 0))},
        "tail_base": {"rot": _keys((0, 0, 0, 0), (0.12, -12, 0, 0), (0.6, 0, 0, 0))},
        "tail_mid": {"rot": _keys((0, 0, 0, 0), (0.16, -12, 0, 0), (0.6, 0, 0, 0))},
        "tail_end": {"rot": _keys((0, 0, 0, 0), (0.2, -12, 0, 0), (0.6, 0, 0, 0))},
    }
    return [
        {"name": "HOVER", "length": 3.0, "loop": True, "bones": idle,
         "doc": "Hovering (always running): the ghost bobs up and down, the flame under it sways, the arms hang a "
                "little away from the body."},
        {"name": "GLIDE", "length": 1.0, "loop": True, "bones": glide,
         "doc": "Gliding (blended in with the speed): the body leans forward, flame and arms trail behind."},
        {"name": "SHOOT", "length": 0.6, "bones": shoot,
         "doc": "Fireball: the right arm snaps forward as the ball leaves the hand, the body recoils."},
    ]


ANIMATION_DOC = """Keyframe animations of the Flame Ghost (vanilla animation system, like the warden's and the camel's).
Generated by tools/monsters/flame_ghost.py - edit the animations there, not here: the same data drives the preview
renderer. Rotations in degrees and positions in pixels are added to the model's rest pose."""

if __name__ == "__main__":
    mk.run(sys.modules[__name__], sys.argv)
