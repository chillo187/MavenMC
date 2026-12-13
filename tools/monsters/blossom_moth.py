"""Blossom Moth - model, textures and animations (single source, see monsterkit.py).

Owner concept sheet "Bluetenmotte" (2026-12-13): a fuzzy beige moth with big dark eyes, brown antennae and legs and
two pairs of wings shaped like pink flowers with a yellow centre and green leaf tips. Wingspan about 1.3 blocks: one
model pixel is 28.6 sheet pixels. The sheet's own colour palette (Farbpalette) gives the tones.

  python3 tools/monsters/blossom_moth.py                  textures + Java (layer, animations)
  python3 tools/monsters/blossom_moth.py read <sheet>     read the body texture from the concept sheet again
  python3 tools/monsters/blossom_moth.py preview [dir]    preview sheets
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import monsterkit as mk  # noqa: E402
from monsterkit import View  # noqa: E402

NAME = "blossom_moth"
TEX_W, TEX_H = 64, 64
PACKAGE, CLASS = "blossommoth", "BlossomMoth"
# The sheet's colour palette.
DARK_BROWN, BROWN, BEIGE, LIGHT_BEIGE = (101, 73, 55), (155, 113, 82), (206, 176, 135), (243, 222, 182)
YELLOW, ROSE, PINK, GREEN, LIGHT_GREEN = (254, 212, 90), (234, 160, 178), (212, 108, 142), (113, 131, 42), (180, 198, 99)
GOLD = (240, 182, 52)
UPPER = (11, 6)       # upper wing: length out from the body, height
LOWER = (7, 4)
SWEEP_UPPER, SWEEP_LOWER = 0.8, 0.55       # how far the wings sweep back (radians)


def build():
    r = mk.Rig()
    r.part("body", "root", 0, 3.5, 0)                                 # the body bobs while it flies
    r.box("body", -3, 3, 2, 5, -3, 2, "fur")                           # thorax with the fuzzy collar
    r.box("body", -2.5, 2.5, 2, 5, 2, 7, "fur")                        # abdomen
    r.part("head", "body", 0, 5, -3)
    r.box("head", -2.5, 2.5, 4, 8, -6.5, -2.5, "fur")
    for side, sign in (("right", -1), ("left", 1)):
        name = f"{side}_antenna"
        r.part(name, "head", sign * 1.5, 8, -4.5)
        for x0, x1, h0, h1, z0, z1 in ((1, 2, 8, 10, -5, -4), (2, 3, 10, 11, -6, -4), (2, 4, 11, 12, -7, -5)):
            lo, hi = sorted((sign * x0, sign * x1))
            r.box(name, lo, hi, h0, h1, z0, z1, "antenna")
    for i, z in enumerate((-2.5, 0, 2.5)):
        name = f"right_leg{i}"
        r.part(name, "body", -2, 2, z)
        r.box(name, -2.5, -1.5, 0, 2, z - 0.5, z + 0.5, "leg", skin="leg")
        r.mirror(name, parent="body")
    # Wings: thin flower-shaped plates out from the body, swept back; they flap round their root at the body.
    r.part("right_wing", "body", -2.5, 5, 0, (0.0, -SWEEP_UPPER, 0.0))
    r.box("right_wing", -2.5 - UPPER[0], -2.5, 4, 4 + UPPER[1], -0.5, 0.5, "wing", skin="upper_wing")
    r.part("right_lower_wing", "body", -2.5, 3, 1, (0.0, -SWEEP_LOWER, 0.0))
    r.box("right_lower_wing", -2.5 - LOWER[0], -2.5, 1, 1 + LOWER[1], 0.5, 1.5, "wing", skin="lower_wing")
    r.mirror("right_wing", parent="body")
    r.mirror("right_lower_wing", parent="body")
    parts = r.parts
    mk.pack(parts, TEX_W, TEX_H)
    global _PARTS
    _PARTS = parts
    return parts


SHEET_SCALE = 28.6
SHEET = "/mnt/user-data/uploads/4ca4e4c1-image.png"
_ONLY = (("body", 0), ("body", 1), "head")
FRONT = View("front", (328.5, 530.0, 28.6, 28.6), only=_ONLY)
SIDE = View("side", (889.0, 530.0, 28.6, 28.6), only=_ONLY)
BACK = View("back", (1453.5, 530.0, 28.6, 28.6), only=(("body", 1),))
VIEWS = [FRONT, SIDE, BACK]
CROPS = {"front": (20, 170, 640, 545), "side": (680, 170, 1130, 545), "back": (1150, 170, 1760, 545)}
PREVIEW_SCALE, PREVIEW_CENTRE = 30, (0, 8, 1)
CMP_SCALE = 34
COLOURS = 10
OUTLINE = 60
REACH = (0, 0)


def is_lava(c):
    return False


def is_rock(c):
    return True


def _local(part, world):
    import numpy as np
    inv = np.linalg.inv(np.array(mk.matrices(_PARTS)[part.name]))
    return inv @ [world[0], world[1], world[2], 1.0]


def _wing(u, v, size):
    """Flower-shaped wing seen flat: u = distance out from the body, v = height from the wing's lower edge.
    Rounded petals (transparent corners), a dark pink rim, rose petals, a yellow centre and green leaf tips at the
    outer lower corner - like the sheet's wings."""
    length, height = size
    cu, cv = length * 0.55, height * 0.58
    # Leaf tips first: they stick out under the outer petals.
    if u > length - 3.0 and v < 1.0:
        return LIGHT_GREEN if (math.floor(u) + math.floor(v)) % 3 else GREEN
    corner = (u < 1 and v > height - 2) or (u > length - 1 and v > height - 2) or (u < 1 and v < 1) \
        or (v > height - 1 and (u < 2 or u > length - 2))
    if corner:
        return None
    rim = u < 1 or u > length - 1 or v < 1 or v > height - 1 or (v > height - 2 and (u < 2 or u > length - 2))
    du, dv = abs(u - cu), abs(v - cv)
    if size == LOWER:       # the small lower wings only have a pale centre
        if du + dv < 1.2:
            return LIGHT_ROSE
    elif du + dv < 1.2:
        return GOLD
    if size == UPPER and du + dv < 2.3 and du < 2 and dv < 2:
        return YELLOW
    if rim:
        return PINK
    tone = mk.hash01("petal", math.floor(u), math.floor(v))
    return LIGHT_ROSE if tone < 0.25 else ROSE if tone < 0.85 else PINK


LIGHT_ROSE = (244, 190, 204)


def plate(part, box, face, world, palette, rock, hot):
    if box.mat == "wing":
        local = _local(part, world)
        u = abs(local[0] - (box.x + box.w if part.name.startswith("right") else box.x))
        v = (box.y + box.h) - local[1]
        size = UPPER if box.w == UPPER[0] else LOWER
        if face in ("north", "south"):
            return _wing(u, v, size)
        c = _wing(min(max(u, 0.01), size[0] - 0.01), min(max(v, 0.01), size[1] - 0.01), size)
        return PINK if c is not None and c not in (GREEN, LIGHT_GREEN) else c
    if box.mat == "antenna":
        local = _local(part, world)
        return BROWN if local[1] > -3 else (140, 100, 72)
    if box.mat == "leg":
        return DARK_BROWN
    if box.mat == "fur":
        k = mk.hash01("fuzz", face, *[math.floor(v) for v in world])
        return LIGHT_BEIGE if k < 0.3 else BEIGE if k < 0.85 else (224, 198, 156)
    return None


def prepare(parts, faces, palette):
    """The sheet's beige fur is read from its front and side views; the reader's colours are snapped to the sheet's
    own palette so the fur keeps the clean tones."""
    tones = [BEIGE, LIGHT_BEIGE, (224, 198, 156), BROWN, DARK_BROWN]
    for rows in faces.values():
        for row in rows:
            for i, c in enumerate(row):
                if c is not None:
                    row[i] = min(tones, key=lambda t: sum((a - b) ** 2 for a, b in zip(c, t)))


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


EYE, EYE_SHINE = (44, 36, 34), (236, 232, 228)


def finish(parts, filled, palette):
    """Big dark eyes round the front corners of the head, with a white shine, like the sheet's."""
    for x in ((-2.5, -1.5), (1.5, 2.5)):
        paint_where(parts, filled, "head", 0, "north", EYE, x=x, h=(4, 6.5))
        paint_where(parts, filled, "head", 0, "north", EYE_SHINE, x=x, h=(6, 7))
    for face in ("west", "east"):
        paint_where(parts, filled, "head", 0, face, EYE, h=(4, 7), z=(-6.5, -5.5))
    paint_where(parts, filled, "head", 0, "north", BROWN, x=(-1, 1), h=(4, 4.6))


def glows(part, box, face, c):
    return False


def spawn_egg(palette):
    spots = {(x, y): ROSE if (x + y) % 3 else PINK for x, y in ((3, 5), (4, 5), (3, 6), (4, 6), (5, 6), (3, 7), (4, 7),
                                                                 (11, 5), (12, 5), (10, 6), (11, 6), (12, 6), (11, 7),
                                                                 (12, 7))}
    spots.update({(4, 6): YELLOW, (11, 6): YELLOW, (6, 4): EYE, (9, 4): EYE, (6, 1): BROWN, (9, 1): BROWN})
    return mk.egg_from(NAME, [BEIGE, LIGHT_BEIGE, BEIGE, (224, 198, 156)], spots)


def _keys(*rows):
    return [tuple(row) for row in rows]


def animations():
    # Flutter: the wings beat up and down round their root, the lower pair a little behind; the body bobs.
    flutter = {"right_wing": {"rot": mk.wave(0.5, (0, 0, 32), 0.0, 8)},
               "left_wing": {"rot": mk.wave(0.5, (0, 0, -32), 0.0, 8)},
               "right_lower_wing": {"rot": mk.wave(0.5, (0, 0, 24), 0.1, 8)},
               "left_lower_wing": {"rot": mk.wave(0.5, (0, 0, -24), 0.1, 8)},
               "body": {"pos": mk.wave(0.5, (0, 0.6, 0), 0.25, 8)},
               "right_antenna": {"rot": mk.wave(0.5, (5, 0, 0), 0.3, 8)},
               "left_antenna": {"rot": mk.wave(0.5, (5, 0, 0), 0.3, 8)}}
    for i in range(3):
        flutter[f"right_leg{i}"] = {"rot": mk.wave(0.5, (8, 0, 0), 0.1 * i, 8)}
        flutter[f"left_leg{i}"] = {"rot": mk.wave(0.5, (8, 0, 0), 0.1 * i, 8)}
    # Dive: wings fold back, the moth tips its head down; then the wings snap open again.
    dive = {"body": {"rot": _keys((0, 0, 0, 0), (0.15, 30, 0, 0), (0.6, 30, 0, 0), (0.8, 0, 0, 0))},
            "right_wing": {"rot": _keys((0, 0, 0, 0), (0.15, 0, -30, -40), (0.6, 0, -30, -40), (0.8, 0, 0, 0))},
            "left_wing": {"rot": _keys((0, 0, 0, 0), (0.15, 0, 30, 40), (0.6, 0, 30, 40), (0.8, 0, 0, 0))},
            "right_lower_wing": {"rot": _keys((0, 0, 0, 0), (0.15, 0, -25, -30), (0.6, 0, -25, -30), (0.8, 0, 0, 0))},
            "left_lower_wing": {"rot": _keys((0, 0, 0, 0), (0.15, 0, 25, 30), (0.6, 0, 25, 30), (0.8, 0, 0, 0))}}
    # Pollen: the wings clap wide twice and shake the pollen out.
    pollen = {"right_wing": {"rot": _keys((0, 0, 0, 0), (0.2, 0, 0, 50), (0.35, 0, 0, -20), (0.55, 0, 0, 50),
                                          (0.7, 0, 0, -20), (1.0, 0, 0, 0))},
              "left_wing": {"rot": _keys((0, 0, 0, 0), (0.2, 0, 0, -50), (0.35, 0, 0, 20), (0.55, 0, 0, -50),
                                         (0.7, 0, 0, 20), (1.0, 0, 0, 0))},
              "body": {"pos": _keys((0, 0, 0, 0), (0.2, 0, 1.0, 0), (0.35, 0, -0.5, 0), (0.55, 0, 1.0, 0),
                                    (0.7, 0, -0.5, 0), (1.0, 0, 0, 0))}}
    return [
        {"name": "FLUTTER", "length": 0.5, "loop": True, "bones": flutter,
         "doc": "Flying (always running): the wings beat round their root, the lower pair a little behind, the body "
                "bobs, antennae and legs swing."},
        {"name": "DIVE", "length": 0.8, "bones": dive,
         "doc": "Dive: the wings fold back, the moth tips down onto its target, then the wings snap open again."},
        {"name": "POLLEN", "length": 1.0, "bones": pollen,
         "doc": "Pollen cloud: the wings clap wide twice and shake the pollen out."},
    ]


ANIMATION_DOC = """Keyframe animations of the Blossom Moth (vanilla animation system, like the warden's and the camel's).
Generated by tools/monsters/blossom_moth.py - edit the animations there, not here: the same data drives the preview
renderer. Rotations in degrees and positions in pixels are added to the model's rest pose."""

if __name__ == "__main__":
    mk.run(sys.modules[__name__], sys.argv)
