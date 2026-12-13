"""Forest Spider - model, textures and animations (single source, see monsterkit.py).

Owner concept sheet "Waldspinne" (2026-12-13): the vanilla spider's build - head, neck, abdomen, eight legs - with
an abdomen about 20 % bigger and covered with grass, dirt-and-grass texture from the sheet, legs bent at a knee (out
and up from the body, then down to the ground) instead of the vanilla spider's straight legs, the eyes where the
vanilla spider has them but yellow and glowing at night, and two movable fangs. One model pixel is 21 sheet pixels.

  python3 tools/monsters/forest_spider.py                  textures + Java (layer, animations)
  python3 tools/monsters/forest_spider.py read <sheet>     read the texture from the concept sheet again
  python3 tools/monsters/forest_spider.py preview [dir]    preview sheets
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import monsterkit as mk  # noqa: E402
from monsterkit import View  # noqa: E402

NAME = "forest_spider"
TEX_W, TEX_H = 128, 64
PACKAGE, CLASS = "forestspider", "ForestSpider"
# Legs (front to back): hip (x, height, z) at the side of the neck, knee out and a little higher, foot on the ground
# - measured in the sheet's front view (spread) and side view (where the feet stand).
# Owner 2026-12-13: closer to the ground (the body 1.5 px lower, about 12 %), knees lower and further out.
DROP = 1.5
LEGS = (
    ((3.5, 9.5, -2.5), (9.5, 7.5, -5.0), (7.0, 0, -7.5)),
    ((3.5, 9.5, -0.8), (12.5, 9.5, -1.0), (11.0, 0, -0.5)),
    ((3.5, 9.5, 0.8), (14.0, 10.0, 3.5), (14.0, 0, 6.5)),
    ((3.5, 9.5, 2.5), (13.5, 9.5, 8.0), (15.0, 0, 13.0)),
)
LEG = 3          # leg thickness in pixels
GRASS = [(90, 130, 38), (112, 156, 52), (128, 170, 64), (78, 112, 34)]
GRASS_LIGHT = (168, 196, 104)
DIRT = [(92, 64, 44), (112, 78, 52), (78, 54, 38), (136, 100, 72)]
DARK = (70, 50, 36)
EYE, EYE_HI = (250, 212, 70), (255, 238, 140)
FANG = [(78, 68, 56), (64, 56, 46), (90, 80, 66)]
SILK = [(236, 236, 230), (222, 222, 216)]


def _leg_parts(index, side):
    """Upper and lower leg of one side (sign -1 right, +1 left) as relative parts: the upper one points from the hip
    to the knee, the lower one hangs from the knee to the foot."""
    import numpy as np
    hip, knee, foot = LEGS[index]
    sign = 1 if side == "left" else -1
    to_model = lambda p: np.array([sign * p[0], 24.0 - p[1], p[2]])  # noqa: E731
    h, k, f = to_model(hip), to_model(knee), to_model(foot)
    up = k - h
    l1 = int(round(float(np.linalg.norm(up))))
    t = up / np.linalg.norm(up)
    # upper box lies along -x (right legs) / +x (left legs); align that axis with hip->knee
    if side == "right":
        ry = math.asin(max(-1.0, min(1.0, t[2])))
        rz = math.atan2(-t[1], -t[0])
        upper_box = mk.B(-l1, -LEG / 2, -LEG / 2, l1, LEG, LEG, "leg", skin=f"upper_leg{index}")
        tip = (-l1, 0.0, 0.0)
    else:
        ry = math.asin(max(-1.0, min(1.0, -t[2])))
        rz = math.atan2(t[1], t[0])
        upper_box = mk.B(0, -LEG / 2, -LEG / 2, l1, LEG, LEG, "leg", skin=f"upper_leg{index}")
        tip = (l1, 0.0, 0.0)
    upper = mk.Part(f"{side}_leg{index}", "root", tuple(float(v) for v in h), (0.0, ry, rz), [upper_box])
    m = np.array(mk.part_matrix(upper.pivot, upper.rot))
    knee_at = m @ np.array(list(tip) + [1.0])
    down = f - knee_at[:3]
    l2 = int(round(float(np.linalg.norm(down))))
    tl = np.linalg.inv(m[:3, :3]) @ (down / np.linalg.norm(down))
    rx = math.asin(max(-1.0, min(1.0, tl[2])))
    rz2 = math.atan2(-tl[0], tl[1])
    lower = mk.Part(f"{side}_shin{index}", upper.name, tip, (rx, 0.0, rz2),
                    [mk.B(-LEG / 2, 0, -LEG / 2, LEG, l2, LEG, "shin", skin=f"shin{index}")])
    return upper, lower


def build():
    d = DROP
    r = mk.Rig()
    r.part("body", "root", 0, 12 - d, 0)
    r.box("body", -3, 3, 9 - d, 15 - d, -2.5, 1.5, "dirt")                    # neck
    r.part("abdomen", "body", 0, 13 - d, 1)
    r.box("abdomen", -6, 6, 8 - d, 18 - d, 1, 15, "dirt")                    # abdomen, 20 % bigger than the vanilla one
    for x0, x1, h0, h1, z0, z1 in ((-2, -1, 18, 20, 5, 6), (-3, -2, 19, 20, 5, 6), (-1, 0, 20, 21, 5, 6),
                                   (2, 3, 18, 21, 9, 10), (3, 4, 20, 21, 9, 10), (1, 2, 21, 22, 9, 10)):
        r.box("abdomen", x0, x1, h0 - d, h1 - d, z0, z1, "sprout")
    r.part("head", "body", 0, 12 - d, -2)
    r.box("head", -4, 4, 8 - d, 16 - d, -10, -2, "dirt")
    # Abseiling thread (owner 2026-12-13): one block of silk from the spinnerets upwards, stretched by the model to the
    # point it hangs from; only shown while the spider lets itself down.
    r.part("thread", "root", 0, 18 - d, 13)
    r.box("thread", -0.5, 0.5, 18 - d, 34 - d, 12.5, 13.5, "silk")
    r.part("right_fang", "head", -2, 8 - d, -9.5)
    r.box("right_fang", -3, -1, 5 - d, 8 - d, -10.5, -8.5, "fang", skin="fang")
    r.mirror("right_fang", parent="head")
    parts = r.parts
    for i in range(len(LEGS)):
        for side in ("right", "left"):
            parts.extend(_leg_parts(i, side))
    mk.pack(parts, TEX_W, TEX_H)
    global _PARTS
    _PARTS = parts
    return parts


SHEET_SCALE = 21.0
SHEET = "/mnt/user-data/uploads/09dc9484-image.png"
_ONLY = ("body", "abdomen", ("head", 0))
# The sheet's front view looks slightly down on the spider: its head sits lower there than in the side view.
# The model stands DROP px lower than the sheet's spider: the fits' ground moves up by as much, so the same sheet
# pixels are read.
_GROUND = 570.0 - 1.5 * 21.0
FRONT = View("front", (301.5, _GROUND, 21.0, 21.0), only=_ONLY,
             part_fits={("head", 0): [((-4, 6.5), (225, 435)), ((4, 6.5), (380, 435)), ((4, 14.5), (380, 262)),
                                      ((-4, 14.5), (225, 262))]})
SIDE = View("side", (836.0, _GROUND, 21.0, 21.0), only=_ONLY)
BACK = View("back", (1474.5, _GROUND, 21.0, 21.0), only=_ONLY)
VIEWS = [FRONT, SIDE, BACK]
CROPS = {"front": (0, 100, 600, 600), "side": (600, 100, 1180, 600), "back": (1170, 100, 1774, 600)}
PREVIEW_SCALE, PREVIEW_CENTRE = 16, (0, 14, 3)
CMP_SCALE = 22
COLOURS = 16
OUTLINE = 60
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
    pick = lambda tones, *k: tones[int(mk.hash01("spider", face, *k, *[math.floor(v) for v in world]) * len(tones))]  # noqa
    if box.mat == "sprout":
        return pick(GRASS[1:3] + [GRASS_LIGHT])
    if box.mat == "silk":
        return pick(SILK)
    if box.mat == "fang":
        return pick(FANG)
    if box.mat == "leg":
        # upper leg: dirt, grass on its top side and on the outer third towards the knee
        out = abs(_local(part, world)[0])
        if face == "top" or out > box.w * 0.62:
            return pick(GRASS)
        return pick(DIRT + [DARK])
    if box.mat == "shin":
        row = _local(part, world)[1]
        if row < 2.5 or row > box.h - 3:
            return pick(GRASS)
        return pick(DIRT + [DARK])
    if face == "top":
        return pick(GRASS + [GRASS_LIGHT])
    if face == "bottom":
        return pick(DIRT[:3])
    return None


def prepare(parts, faces, palette):
    """The sheet's yellow eyes are painted where the vanilla spider has them, not read (the sheet also shows them
    from the side)."""
    for key, rows in faces.items():
        for row in rows:
            for i, c in enumerate(row):
                if c is not None and c[0] > 200 and c[1] > 160 and c[2] < 140:
                    row[i] = None


def finish(parts, filled, palette):
    """Eyes as on the vanilla spider's face, yellow: two at the outer corners, two lower and further in."""
    grid = filled[mk.face_key("head", 0, "north")]
    for a, b, c in ((0, 3, EYE), (7, 3, EYE), (2, 5, EYE_HI), (5, 5, EYE_HI), (1, 5, EYE), (6, 5, EYE)):
        grid[b][a] = c


def glows(part, box, face, c):
    return tuple(c[:3]) in (EYE, EYE_HI)


def spawn_egg(palette):
    spots = {(x, y): GRASS[(x + y) % 3] for x in range(4, 12) for y in (1, 2, 3)}
    spots.update({(5, 9): EYE, (10, 9): EYE, (7, 10): EYE, (8, 10): EYE, (6, 12): FANG[0], (9, 12): FANG[0]})
    return mk.egg_from(NAME, DIRT[:3], spots)


def _keys(*rows):
    return [tuple(row) for row in rows]


def animations():
    # Walk: like the vanilla spider's - the legs swing forward and back in alternating groups (1st and 3rd pair of one
    # side with the 2nd and 4th of the other) and lift while they move forward.
    walk = {}
    for i in range(len(LEGS)):
        for side, sign in (("right", 1), ("left", -1)):
            phase = 0.5 if (i % 2 == 0) == (side == "right") else 0.0
            keys = []
            for k in range(9):
                t = k / 8 - phase
                swing = 22 * math.sin(2 * math.pi * t)
                lift = 16 * max(0.0, math.cos(2 * math.pi * t))
                keys.append((0.5 * k / 8, 0, swing, sign * lift))
            walk[f"{side}_leg{i}"] = {"rot": keys}
            walk[f"{side}_shin{i}"] = {"rot": [(0.5 * k / 8, 0, 0, -sign * 10 * max(0.0, math.cos(
                2 * math.pi * (k / 8 - phase)))) for k in range(9)]}
    walk["body"] = {"pos": [(0.5 * k / 8, 0, 0.3 * abs(math.sin(2 * math.pi * k / 8)), 0) for k in range(9)]}
    idle = {"right_fang": {"rot": _keys((0, 0, 0, 0), (1.8, 0, 0, 0), (2.0, 0, 15, 0), (2.2, 0, 0, 0),
                                        (2.4, 0, 15, 0), (2.6, 0, 0, 0), (4, 0, 0, 0))},
            "left_fang": {"rot": _keys((0, 0, 0, 0), (1.8, 0, 0, 0), (2.0, 0, -15, 0), (2.2, 0, 0, 0),
                                       (2.4, 0, -15, 0), (2.6, 0, 0, 0), (4, 0, 0, 0))},
            "abdomen": {"rot": mk.wave(4.0, (2, 0, 0), 0.0, 8)}}
    # Bite: the fangs spread, the body lunges, the fangs snap shut.
    bite = {"body": {"pos": _keys((0, 0, 0, 0), (0.1, 0, 0, 1.0), (0.2, 0, 0, -2.0), (0.4, 0, 0, 0))},
            "head": {"rot": _keys((0, 0, 0, 0), (0.1, -10, 0, 0), (0.2, 8, 0, 0), (0.4, 0, 0, 0))},
            "right_fang": {"rot": _keys((0, 0, 0, 0), (0.1, -20, 30, 0), (0.18, -20, 30, 0), (0.24, 10, -10, 0),
                                        (0.4, 0, 0, 0))},
            "left_fang": {"rot": _keys((0, 0, 0, 0), (0.1, -20, -30, 0), (0.18, -20, -30, 0), (0.24, 10, 10, 0),
                                       (0.4, 0, 0, 0))}}
    # Spit a thread: the abdomen tips up, the body leans back and jerks forward.
    shoot = {"body": {"rot": _keys((0, 0, 0, 0), (0.2, -8, 0, 0), (0.3, 6, 0, 0), (0.6, 0, 0, 0))},
             "abdomen": {"rot": _keys((0, 0, 0, 0), (0.2, -25, 0, 0), (0.3, -30, 0, 0), (0.6, 0, 0, 0))},
             "right_fang": {"rot": _keys((0, 0, 0, 0), (0.2, 0, 25, 0), (0.4, 0, 25, 0), (0.6, 0, 0, 0))},
             "left_fang": {"rot": _keys((0, 0, 0, 0), (0.2, 0, -25, 0), (0.4, 0, -25, 0), (0.6, 0, 0, 0))}}
    return [
        {"name": "WALK", "length": 0.5, "loop": True, "bones": walk,
         "doc": "Walk: the legs swing in alternating groups like the vanilla spider's and lift while they travel."},
        {"name": "IDLE", "length": 4.0, "loop": True, "bones": idle,
         "doc": "Standing: the fangs click now and then, the abdomen breathes."},
        {"name": "BITE", "length": 0.4, "bones": bite,
         "doc": "Bite: the fangs spread, the body lunges, the fangs snap shut."},
        {"name": "SHOOT", "length": 0.6, "bones": shoot,
         "doc": "Spider thread: the abdomen tips up, the body leans back and jerks forward."},
    ]


ANIMATION_DOC = """Keyframe animations of the Forest Spider (vanilla animation system, like the warden's and the camel's).
Generated by tools/monsters/forest_spider.py - edit the animations there, not here: the same data drives the preview
renderer. Rotations in degrees and positions in pixels are added to the model's rest pose."""

if __name__ == "__main__":
    mk.run(sys.modules[__name__], sys.argv)
