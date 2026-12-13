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
# Wings at rest (owner 2026-12-13: the body flies level, so the wings beat up and down like a bird's or a dragon's):
# flat plates out from the body, raised a little, the back edge higher, swept back a touch.
WING_REST = (0.25, -0.15, 0.6)
# Wing plates (owner 2026-12-13: shaped and thick like the sheet's wings): u = out from the body, z front to back.
# The sheet's green leaf tips are painted into the back outer petals as an accent (owner 2026-12-13), not separate.
UPPER_PLATES = ((1, 10, -1, 4, "wing"), (2, 9, -2, -1, "wing"), (2, 9, 4, 5, "wing"), (10, 11, 0, 3, "wing"),
                (0, 1, 0, 3, "wing"))
UPPER_SPAN = (11, -2, 5)          # length out, front z, back z (of the petals)
LOWER_PLATES = ((1, 6, 4, 7, "wing"), (2, 5, 3, 4, "wing"), (2, 6, 7, 8, "wing"), (6, 7, 4, 6, "wing"),
                (0, 1, 4, 7, "wing"))
LOWER_SPAN = (7, 3, 8)
# Abdomen tapering to a point like the sheet's (x0, x1, h0, h1, z0, z1).
ABDOMEN = ((-2.5, 2.5, 2, 5, 2, 4), (-2, 2, 2.5, 4.5, 4, 6), (-1, 1, 3, 4, 6, 8))


def build():
    r = mk.Rig()
    r.part("body", "root", 0, 3.5, 0)                                 # the body bobs while it flies
    r.box("body", -3, 3, 2, 5, -3, 2, "fur")                           # thorax with the fuzzy collar
    for x0, x1, h0, h1, z0, z1 in ABDOMEN:                            # abdomen, tapering to a point
        r.box("body", x0, x1, h0, h1, z0, z1, "fur")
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
    # Wings: flower-shaped plates one pixel thick, stepped like the petals of the sheet's wings (no flat rectangle),
    # with green leaf tips at the back; they beat up and down round their root.
    r.part("right_wing", "body", -2.5, 5, 1, WING_REST)
    for u0, u1, z0, z1, mat in UPPER_PLATES:
        r.box("right_wing", -2.5 - u1, -2.5 - u0, 4.5, 5.5, z0, z1, mat)
    r.part("right_lower_wing", "body", -2.5, 3.5, 4, (WING_REST[0], WING_REST[1] - 0.25, WING_REST[2] - 0.2))
    for u0, u1, z0, z1, mat in LOWER_PLATES:
        r.box("right_lower_wing", -2.5 - u1, -2.5 - u0, 3, 4, z0, z1, mat)
    r.mirror("right_wing", parent="body")
    r.mirror("right_lower_wing", parent="body")
    parts = r.parts
    mk.pack(parts, TEX_W, TEX_H)
    global _PARTS
    _PARTS = parts
    return parts


SHEET_SCALE = 28.6
SHEET = "/mnt/user-data/uploads/4ca4e4c1-image.png"
_ONLY = (("body", 0), "head")
FRONT = View("front", (328.5, 530.0, 28.6, 28.6), only=_ONLY)
SIDE = View("side", (889.0, 530.0, 28.6, 28.6), only=_ONLY)
VIEWS = [FRONT, SIDE]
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


def _wing(u, v, span, upper, top):
    """Petal colours at a point of a wing (u out from the body, v = distance from the front edge): dark pink rim,
    rose petals with lighter flecks, on the upper wings a yellow centre like the sheet's flower."""
    length, depth = span[0], span[2] - span[1]
    cu, cv = length * 0.55, depth * 0.45
    du, dv = abs(u - cu) / (length / 2), abs(v - cv) / (depth / 2)
    if u > length - (4.0 if upper else 3.0) and v > depth - 2.0:          # leaf accent at the back outer corner
        return LIGHT_GREEN if (math.floor(u) + math.floor(v)) % 3 else GREEN
    if max(du, dv) > 0.82 or not top:
        return PINK
    if upper and abs(u - cu) + abs(v - cv) < 1.3:
        return GOLD
    if upper and abs(u - cu) + abs(v - cv) < 2.4 and abs(u - cu) < 2 and abs(v - cv) < 2:
        return YELLOW
    if not upper and abs(u - cu) + abs(v - cv) < 1.2:
        return LIGHT_ROSE
    tone = mk.hash01("petal", upper, math.floor(u), math.floor(v))
    return LIGHT_ROSE if tone < 0.25 else ROSE if tone < 0.85 else PINK


LIGHT_ROSE = (244, 190, 204)


def plate(part, box, face, world, palette, rock, hot):
    if box.mat in ("wing", "leaf"):
        upper = "lower" not in part.name
        span = UPPER_SPAN if upper else LOWER_SPAN
        local = _local(part, world)         # in the wing's own frame: its root (pivot) at x = 0
        u = abs(local[0])                    # out from the body
        v = local[2] + (1 if upper else 4) - span[1]       # back from the front edge (pivot z 1 / 4)
        if box.mat == "leaf":
            return LIGHT_GREEN if (math.floor(u) + math.floor(v)) % 3 else GREEN
        return _wing(u, v, span, upper, face in ("top", "bottom"))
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
    # Flutter: slow, soft wing beats up and down round their root like a butterfly's (0.8 s), the lower pair a little
    # behind; the body bobs gently, antennae and legs swing.
    flutter = {"right_wing": {"rot": mk.wave(0.8, (0, 0, 40), 0.0, 8)},
               "left_wing": {"rot": mk.wave(0.8, (0, 0, -40), 0.0, 8)},
               "right_lower_wing": {"rot": mk.wave(0.8, (0, 0, 30), 0.08, 8)},
               "left_lower_wing": {"rot": mk.wave(0.8, (0, 0, -30), 0.08, 8)},
               "body": {"pos": mk.wave(0.8, (0, 0.8, 0), 0.25, 8)},
               "right_antenna": {"rot": mk.wave(0.8, (5, 0, 0), 0.3, 8)},
               "left_antenna": {"rot": mk.wave(0.8, (5, 0, 0), 0.3, 8)}}
    for i in range(3):
        flutter[f"right_leg{i}"] = {"rot": mk.wave(0.8, (8, 0, 0), 0.1 * i, 8)}
        flutter[f"left_leg{i}"] = {"rot": mk.wave(0.8, (8, 0, 0), 0.1 * i, 8)}
    # Dive: the wings fold up over the back, the moth tips its head down; then the wings open again.
    dive = {"body": {"rot": _keys((0, 0, 0, 0), (0.15, 30, 0, 0), (0.6, 30, 0, 0), (0.8, 0, 0, 0))},
            "right_wing": {"rot": _keys((0, 0, 0, 0), (0.15, 0, 0, 50), (0.6, 0, 0, 50), (0.8, 0, 0, 0))},
            "left_wing": {"rot": _keys((0, 0, 0, 0), (0.15, 0, 0, -50), (0.6, 0, 0, -50), (0.8, 0, 0, 0))},
            "right_lower_wing": {"rot": _keys((0, 0, 0, 0), (0.15, 0, 0, 45), (0.6, 0, 0, 45), (0.8, 0, 0, 0))},
            "left_lower_wing": {"rot": _keys((0, 0, 0, 0), (0.15, 0, 0, -45), (0.6, 0, 0, -45), (0.8, 0, 0, 0))}}
    # Pollen: two slow, wide wing beats shake the pollen out.
    pollen = {"right_wing": {"rot": _keys((0, 0, 0, 0), (0.25, 0, 0, 55), (0.5, 0, 0, -35), (0.75, 0, 0, 55),
                                          (1.0, 0, 0, -35), (1.2, 0, 0, 0))},
              "left_wing": {"rot": _keys((0, 0, 0, 0), (0.25, 0, 0, -55), (0.5, 0, 0, 35), (0.75, 0, 0, -55),
                                         (1.0, 0, 0, 35), (1.2, 0, 0, 0))},
              "body": {"pos": _keys((0, 0, 0, 0), (0.25, 0, 1.0, 0), (0.5, 0, -0.5, 0), (0.75, 0, 1.0, 0),
                                    (1.0, 0, -0.5, 0), (1.2, 0, 0, 0))}}
    # Resting on a trunk: the wings stay raised over the back and open and close slowly, the antennae move a little.
    rest = {"right_wing": {"rot": [(3.0 * i / 8, 0, 0, 35 + 7 * math.sin(2 * math.pi * i / 8)) for i in range(9)]},
            "left_wing": {"rot": [(3.0 * i / 8, 0, 0, -35 - 7 * math.sin(2 * math.pi * i / 8)) for i in range(9)]},
            "right_lower_wing": {"rot": [(3.0 * i / 8, 0, 0, 28 + 5 * math.sin(2 * math.pi * (i / 8 - 0.05)))
                                         for i in range(9)]},
            "left_lower_wing": {"rot": [(3.0 * i / 8, 0, 0, -28 - 5 * math.sin(2 * math.pi * (i / 8 - 0.05)))
                                        for i in range(9)]},
            "right_antenna": {"rot": mk.wave(3.0, (6, 0, 0), 0.3, 8)},
            "left_antenna": {"rot": mk.wave(3.0, (6, 0, 0), 0.5, 8)}}
    return [
        {"name": "REST", "length": 3.0, "loop": True, "bones": rest,
         "doc": "Resting on a trunk or wall: the wings stay raised and open and close slowly, the antennae move."},
        {"name": "FLUTTER", "length": 0.8, "loop": True, "bones": flutter,
         "doc": "Flying (always running): slow, soft wing beats up and down round their root, the lower pair a "
                "little behind, the body bobs, antennae and legs swing."},
        {"name": "DIVE", "length": 0.8, "bones": dive,
         "doc": "Dive: the wings fold up over the back, the moth tips down onto its target, then the wings open again."},
        {"name": "POLLEN", "length": 1.2, "bones": pollen,
         "doc": "Pollen cloud: two slow, wide wing beats shake the pollen out."},
    ]


ANIMATION_DOC = """Keyframe animations of the Blossom Moth (vanilla animation system, like the warden's and the camel's).
Generated by tools/monsters/blossom_moth.py - edit the animations there, not here: the same data drives the preview
renderer. Rotations in degrees and positions in pixels are added to the model's rest pose."""

if __name__ == "__main__":
    mk.run(sys.modules[__name__], sys.argv)
