"""Ash Guardian - model, textures and animations (single source, see monsterkit.py).

Owner concept sheet "Aschewaechter" (2026-12-13): a broad basalt golem with glowing lava veins, a heavy brow over
glowing eyes, huge shoulders and forearms and lava crystals on head and back. One pixel of the sheet is two model
pixels, so the golem stands about 2.5 blocks tall (iron golem size) and the texture keeps the sheet's blocks.

  python3 tools/monsters/ash_guardian.py                  textures + Java (layer, animations)
  python3 tools/monsters/ash_guardian.py read <sheet>     read the texture from the concept sheet again
  python3 tools/monsters/ash_guardian.py preview [dir]    preview sheets
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import monsterkit as mk  # noqa: E402
from monsterkit import View  # noqa: E402

NAME = "ash_guardian"
TEX_W, TEX_H = 256, 128


def build():
    r = mk.Rig()
    r.part("body", "root", 0, 12, 0)
    r.box("body", -3, 3, 10, 15, -4, 4, "rock")              # pelvis between the thighs
    r.box("body", -5, 5, 12, 14, -4, 4, "rock")              # waist, widening upwards in three steps
    r.box("body", -6, 6, 14, 16, -4, 5, "rock")
    r.box("body", -7, 7, 16, 18, -5, 5, "rock")
    r.box("body", -8, 8, 18, 24, -5, 6, "rock")              # belly with the lava "Y"
    r.box("body", -8, 8, 24, 32, -5, 7, "rock")              # chest, behind the head; the back bulges
    r.box("body", -7, 7, 32, 34, -3, 6, "rock")              # hump
    r.box("body", -6, -1, 19, 27, 7, 8, "rock")              # back plates left and right of the spine's lava
    r.box("body", 1, 6, 19, 27, 7, 8, "rock")
    r.box("body", -7, -5, 34, 38, 1, 3, "crystal")           # crystals on the hump's corners
    r.box("body", 5, 7, 34, 38, 1, 3, "crystal")
    r.box("body", -5, -4, 34, 36, 3, 4, "crystal")
    r.box("body", 4, 5, 34, 36, 3, 4, "crystal")
    # Crystals down the spine, leaning back like in the sheet's side view.
    r.part("crystal_top", "body", 0, 33, 3, (-0.22, 0, 0))
    r.box("crystal_top", -3, 3, 33, 38, 1, 4, "crystal")
    r.box("crystal_top", -1.5, 1.5, 38, 41, 1.5, 3.5, "crystal")
    r.part("crystal_mid", "body", 0, 32, 6, (-0.55, 0, 0))
    r.box("crystal_mid", -2, 2, 32, 38, 4.5, 7.5, "crystal")
    r.part("crystal_low", "body", 0, 28, 7.5, (-0.8, 0, 0))
    r.box("crystal_low", -1.5, 1.5, 28, 33, 6, 9, "crystal")

    r.part("head", "body", 0, 27, -5)
    r.box("head", -6, 6, 24, 32, -11, -1, "rock")            # skull; its front shows only in the eye row
    r.box("head", -6, 6, 32, 34, -8, -1, "rock")             # crown, set back
    r.box("head", -6, 6, 30, 32, -12, -11, "rock")           # brow
    r.box("head", -6, 6, 24, 28, -12, -11, "rock")           # cheeks and chin

    r.part("right_arm", "body", -12, 27, 0.5)
    r.box("right_arm", -16, -8, 23, 30, -5, 6, "rock")       # shoulder
    r.box("right_arm", -10, -8, 30, 33, 0, 2, "crystal")
    r.box("right_arm", -12, -10, 30, 31, -1, 2, "rock")
    r.box("right_arm", -15, -9, 18, 23, -2.5, 3.5, "rock")   # upper arm
    r.part("right_forearm", "right_arm", -13.5, 18, 0.5)
    r.box("right_forearm", -18, -9, 8, 18, -4, 5, "rock")
    r.box("right_forearm", -17.5, -9.5, 5, 8, -3.5, 4.5, "rock")  # fist
    r.box("right_forearm", -16, -11, 4, 5, -2.5, 3.5, "rock")
    r.mirror("right_arm")
    r.mirror("right_forearm")

    r.part("right_leg", "root", -4.5, 12, 0)
    r.box("right_leg", -7.5, -1.5, 8, 12, -3, 3, "rock")
    r.part("right_shin", "right_leg", -4.5, 8, 0)
    r.box("right_shin", -8, -1, 2, 8, -4, 4, "rock")
    r.box("right_shin", -8, -1, 0, 2, -4, 4, "rock", grow=(0.4, 0.0, 0.4))   # glowing sole
    r.mirror("right_leg")
    r.mirror("right_shin")
    parts = r.parts
    mk.pack(parts, TEX_W, TEX_H)
    global _PARTS
    _PARTS = parts
    return parts


SHEET_SCALE = 10.35      # sheet pixels per model pixel in the front view
FRONT = View("front", (194.5, 425.0, 10.35, 10.35))
BACK = View("back", (872.0, 425.0, 9.6, 10.35))
# The sheet's side view is turned a little and shows the arm raised, so each part gets its own place in it.
SIDE = View("side", only=("head", ("right_arm", 0), ("left_arm", 0), ("right_arm", 3), ("left_arm", 3),
                          "right_forearm", "left_forearm", "right_shin", "left_shin"),
            open=("right_forearm", "left_forearm"),
            part_fits={
                "head": [((-12, 32), (410, 87)), ((-1, 32), (525, 87)), ((-1, 24), (525, 180)), ((-12, 24), (410, 180))],
                ("right_arm", 0): [((-5, 30), (499, 115)), ((6, 30), (612, 115)), ((6, 23), (612, 182)),
                                   ((-5, 23), (499, 182))],
                ("right_arm", 3): [((-2.5, 23), (506, 182)), ((3.5, 23), (590, 182)), ((3.5, 18), (590, 222)),
                                   ((-2.5, 18), (506, 222))],
                "right_forearm": [((-4, 18), (497, 227)), ((5, 18), (597, 258)), ((5, 4), (548, 375)),
                                  ((-4, 4), (458, 337))],
                "right_shin": [((-4, 8), (487, 342)), ((4, 8), (613, 342)), ((4, 0), (613, 424)), ((-4, 0), (487, 424))],
            })
for _key in list(SIDE.part_fits):
    _left = (_key[0].replace("right", "left"), _key[1]) if isinstance(_key, tuple) else _key.replace("right", "left")
    SIDE.part_fits[_left] = SIDE.part_fits[_key]
VIEWS = [FRONT, BACK, SIDE]

COLOURS = 22
ROCK_CELL = 2.0          # the sheet's blocks are two model pixels wide
REACH = (2, 5)
NEAR = 2
PACKAGE, CLASS = "ashguardian", "AshGuardian"
PREVIEW_SCALE, PREVIEW_CENTRE = 9, (0, 2, 0)
CROPS = {"front": (0, 0, 390, 440), "side": (390, 0, 700, 440), "back": (700, 0, 1054, 440)}


GLOW, YELLOW, AMBER, ORANGE, EMBER, RED = ((255, 236, 120), (252, 204, 2), (252, 166, 2), (250, 98, 3), (244, 61, 3),
                                           (190, 43, 8))


def prepare(parts, faces, palette):
    """The crystals are painted, not read: the sheet draws them in perspective."""
    for part in parts:
        for index, box in enumerate(part.boxes):
            if box.mat == "crystal":
                for face in mk.FACES:
                    faces.pop(mk.face_key(part.name, index, face), None)


def plate(part, box, face, world, palette, rock, hot):
    """Crystals like the sheet's: bright yellow at the tip, orange below, red-orange where they grow from the rock."""
    if box.mat != "crystal":
        return None
    boxes = [b for b in part.boxes if b.mat == "crystal"] if part.name.startswith("crystal") else [box]
    top, bottom = min(b.y for b in boxes), max(b.y + b.h for b in boxes)
    local = world[1] if not part.name.startswith("crystal") else None
    if local is None:       # leaning crystals: height along the crystal, not in the world
        inv = __import__("numpy").linalg.inv(__import__("numpy").array(mk.matrices(_PARTS)[part.name]))
        local = float(inv[1] @ [world[0], world[1], world[2], 1.0])
    else:
        local = world[1] - mk.matrices(_PARTS)[part.name][1][3]
    t = (local - top) / max(1.0, bottom - top)
    if face == "top":
        return YELLOW if t < 0.4 else AMBER
    edge = mk.hash01("crystal", part.name, round(world[0]), round(world[2])) * 0.14
    t += edge
    return YELLOW if t < 0.3 else AMBER if t < 0.45 else ORANGE if t < 0.7 else EMBER if t < 0.9 else RED


def finish(parts, filled, palette):
    # Eyes like the sheet's: a bright core, yellow around it, an orange glow towards the temples.
    _ = None
    mk.paint_rows(filled, "head", 0, "north", 2, 2, [[RED, ORANGE, YELLOW, _, _, YELLOW, ORANGE, RED],
                                                     [RED, YELLOW, GLOW, _, _, GLOW, YELLOW, RED]])
    for side, a in (("west", 8), ("east", 0)):      # the eye sockets glow on the sides of the head too
        cols = [ORANGE, YELLOW] if side == "west" else [YELLOW, ORANGE]
        mk.paint_rows(filled, "head", 0, side, a, 2, [cols, cols])


def glows(part, box, face, c):
    return mk.is_lava(c)


def spawn_egg(palette):
    rock = [c for c in palette if not mk.is_lava(c)][2:8]
    lava = [c for c in palette if mk.is_lava(c)]
    hot, bright = lava[len(lava) // 2], lava[-1]
    spots = {(7, 4): hot, (8, 4): hot, (7, 5): bright, (8, 6): hot, (5, 8): hot, (6, 8): bright, (6, 9): hot,
             (10, 9): hot, (10, 10): bright, (9, 11): hot, (4, 11): hot, (11, 6): hot}
    return mk.egg_from(NAME, rock, spots)


def _keys(*rows):
    return [tuple(row) for row in rows]


def animations():
    walk = {}
    for side, phase in (("right", 0.0), ("left", 0.5)):
        sign = 1 if side == "right" else -1
        walk[f"{side}_leg"] = {"rot": mk.wave(1.0, (26, 0, 0), phase)}
        # The knee bends while the leg travels forward and is straight when it carries the weight.
        walk[f"{side}_shin"] = {"rot": [(i / 8, 30 * max(0.0, math.sin(2 * math.pi * (i / 8 - phase - 0.25))), 0, 0)
                                        for i in range(9)]}
        walk[f"{side}_arm"] = {"rot": mk.wave(1.0, (-9, 0, 0), phase)}
        walk[f"{side}_forearm"] = {"rot": mk.wave(1.0, (-5, 0, 0), phase + 0.05)}
        del sign
    walk["body"] = {"rot": mk.wave(1.0, (0, 0, 2.5), 0.0, fn=math.cos),
                    "pos": [(i / 8, 0, -0.5 - 0.5 * math.cos(4 * math.pi * i / 8), 0) for i in range(9)]}
    walk["head"] = {"rot": mk.wave(1.0, (0, 0, -2.0), 0.0, fn=math.cos)}
    idle = {
        "body": {"pos": _keys((0, 0, 0, 0), (2, 0, -0.5, 0), (4, 0, 0, 0)), "rot": mk.wave(4.0, (0.8, 0, 0), 0.0, 8)},
        "head": {"rot": mk.wave(4.0, (1.5, 0, 0), 0.1, 8)},
        "right_arm": {"rot": mk.wave(4.0, (1.0, 0, 1.5), 0.0, 8)},
        "left_arm": {"rot": mk.wave(4.0, (1.0, 0, -1.5), 0.0, 8)},
        "right_forearm": {"rot": mk.wave(4.0, (-1.5, 0, 0), 0.15, 8)},
        "left_forearm": {"rot": mk.wave(4.0, (-1.5, 0, 0), 0.15, 8)},
    }
    # Heavy strike: the right fist goes up and back, then comes down in front of the golem at 0.45 s (AshGuardian
    # .STRIKE_HIT_TICK), the whole body follows.
    strike = {
        "right_arm": {"rot": _keys((0, 0, 0, 0), (0.3, -165, 0, 12), (0.38, -165, 0, 12), (0.45, -55, 0, -6),
                                   (0.65, -45, 0, -6), (1.0, 0, 0, 0))},
        "right_forearm": {"rot": _keys((0, 0, 0, 0), (0.3, -35, 0, 0), (0.45, -5, 0, 0), (1.0, 0, 0, 0))},
        "left_arm": {"rot": _keys((0, 0, 0, 0), (0.3, 18, 0, -8), (0.45, -12, 0, -4), (1.0, 0, 0, 0))},
        "body": {"rot": _keys((0, 0, 0, 0), (0.3, -8, 14, 0), (0.45, 16, -10, 0), (0.65, 14, -8, 0), (1.0, 0, 0, 0)),
                 "pos": _keys((0, 0, 0, 0), (0.45, 0, -1.0, 0), (1.0, 0, 0, 0))},
        "head": {"rot": _keys((0, 0, 0, 0), (0.3, 6, -10, 0), (0.45, -10, 8, 0), (1.0, 0, 0, 0))},
        "right_leg": {"rot": _keys((0, 0, 0, 0), (0.3, 6, 0, 0), (0.45, -14, 0, 0), (1.0, 0, 0, 0))},
        "right_shin": {"rot": _keys((0, 0, 0, 0), (0.45, 16, 0, 0), (1.0, 0, 0, 0))},
    }

    def both(name, *rows):
        return {f"right_{name}": {"rot": _keys(*rows)},
                f"left_{name}": {"rot": _keys(*[(t, x, -y, -z) for t, x, y, z in rows])}}

    # Ash shockwave: both fists rise over the head, the golem drops into a crouch and drives them into the ground at
    # 0.75 s (AshGuardian.SHOCKWAVE_IMPACT_TICK), stays down while the ring runs outwards, then gets up.
    wave = {
        "body": {"rot": _keys((0, 0, 0, 0), (0.55, -10, 0, 0), (0.75, 34, 0, 0), (1.1, 32, 0, 0), (1.5, 0, 0, 0)),
                 "pos": _keys((0, 0, 0, 0), (0.55, 0, 0.5, 0), (0.75, 0, -5.0, -1.0), (1.1, 0, -5.0, -1.0),
                              (1.5, 0, 0, 0))},
        "head": {"rot": _keys((0, 0, 0, 0), (0.55, -12, 0, 0), (0.75, -26, 0, 0), (1.1, -24, 0, 0), (1.5, 0, 0, 0))},
        **both("arm", (0, 0, 0, 0), (0.5, -160, 0, 10), (0.6, -165, 0, 10), (0.75, -62, 0, -4), (1.1, -60, 0, -4),
               (1.5, 0, 0, 0)),
        **both("forearm", (0, 0, 0, 0), (0.5, -30, 0, 0), (0.75, -8, 0, 0), (1.1, -8, 0, 0), (1.5, 0, 0, 0)),
        **both("leg", (0, 0, 0, 0), (0.55, 4, 0, 0), (0.75, -42, 0, 6), (1.1, -42, 0, 6), (1.5, 0, 0, 0)),
        **both("shin", (0, 0, 0, 0), (0.55, 0, 0, 0), (0.75, 70, 0, 0), (1.1, 70, 0, 0), (1.5, 0, 0, 0)),
    }
    return [
        {"name": "WALK", "length": 1.0, "loop": True, "bones": walk,
         "doc": "Heavy walk: long swinging steps with bending knees, the arms swing against the legs, the body rolls "
                "from side to side and dips on every step."},
        {"name": "IDLE", "length": 4.0, "loop": True, "bones": idle,
         "doc": "Breathing: the body rises and sinks, head and arms follow slowly."},
        {"name": "STRIKE", "length": 1.0, "bones": strike,
         "doc": "Heavy strike (1 s, hit at 0.45 s): the right fist goes up and back and comes down in front of the "
                "golem, body and head follow the blow."},
        {"name": "SHOCKWAVE", "length": 1.5, "bones": wave,
         "doc": "Ash shockwave (1.5 s, impact at 0.75 s): both fists rise over the head, the golem drops into a "
                "crouch and drives them into the ground, stays down while the ring runs outwards and gets up."},
    ]


ANIMATION_DOC = """Keyframe animations of the Ash Guardian (vanilla animation system, like the warden's and the camel's).
Generated by tools/monsters/ash_guardian.py - edit the animations there, not here: the same data drives the preview
renderer. Rotations in degrees and positions in pixels are added to the model's rest pose."""

if __name__ == "__main__":
    mk.run(sys.modules[__name__], sys.argv)
