"""Naga Queen (boss) - model, textures and animations of her head and raised fore-body (see monsterkit.py).

Owner concept sheet (2026-12-13; owner: like the Twilight Forest mod's Naga): a giant olive-green cobra with a wide
hood, a cream belly, golden horns on her head, glowing yellow eyes, fangs and a long red forked tongue. Her fore-body
stands raised in an S-curve from a coil on the ground; the rest of her body follows her as separate segments
(naga_segment.py). Drawn twice the model's size: about 3.5 blocks tall, the hood about 2.75 blocks wide.

  python3 tools/monsters/naga_queen.py                  textures + Java (layer + animations)
  python3 tools/monsters/naga_queen.py preview [dir]    preview sheets
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import monsterkit as mk  # noqa: E402
from monsterkit import View  # noqa: E402

NAME = "naga_queen"
TEX_W, TEX_H = 128, 128
PACKAGE, CLASS = "nagaqueen", "NagaQueen"
# The sheet's palette.
DARK, GREEN, LIGHT = (56, 60, 31), (90, 100, 43), (151, 164, 81)
CREAM, BELLY, TAN = (226, 218, 173), (224, 208, 162), (184, 154, 104)
MOUTH, TONGUE = (158, 106, 81), (131, 60, 53)
GOLD, GOLD_LIGHT, FANG = (196, 160, 70), (226, 196, 104), (236, 228, 200)
EYE, PUPIL = (255, 214, 64), (60, 30, 10)


def build():
    r = mk.Rig()
    r.part("coil", "root", 0, 0, 2)
    r.box("coil", -6, 6, 0, 6, -4, 9, "scales")                         # the coil on the ground (joins the body)
    r.part("neck1", "coil", 0, 5, 0)
    r.box("neck1", -4, 4, 5, 12, -3, 4, "scales")
    r.part("neck2", "neck1", 0, 12, 1)
    r.box("neck2", -3.5, 3.5, 12, 18, -2, 4, "scales")
    # The hood: wide plates behind the neck, flaring out (widest at the head's height, as on the sheet).
    r.box("neck2", -8, 8, 9, 15, 3, 5, "hood")
    r.part("neck3", "neck2", 0, 18, 1)
    r.box("neck3", -3.5, 3.5, 18, 22, -3, 3, "scales")
    r.box("neck3", -11, 11, 15, 22, 2, 4, "hood")
    r.box("neck3", -9, 9, 22, 25, 2, 4, "hood")
    r.part("head", "neck3", 0, 22, 0)
    r.box("head", -4.5, 4.5, 22, 27, -7, 1, "skull")
    r.box("head", -3.5, 3.5, 22, 25, -11, -7, "skull")                  # snout
    r.box("head", -3, -2, 20, 22, -10, -9, "fang")                      # fangs
    r.box("head", 2, 3, 20, 22, -10, -9, "fang")
    for x0, x1, h0, h1, z0, z1 in ((-0.5, 0.5, 27, 30, -3, -2),          # golden horns: a crown of five
                                   (-3.5, -2.5, 27, 29, -2, -1), (-4.5, -3.5, 29, 30, -2, -1),
                                   (2.5, 3.5, 27, 29, -2, -1), (3.5, 4.5, 29, 30, -2, -1),
                                   (-2, -1, 27, 28, 0, 1), (1, 2, 27, 28, 0, 1)):
        r.box("head", x0, x1, h0, h1, z0, z1, "horn")
    r.part("jaw", "head", 0, 22, 0)
    r.box("jaw", -3.5, 3.5, 20, 22, -10, 0, "jaw")
    r.part("tongue", "jaw", 0, 21, -9)
    r.box("tongue", -0.5, 0.5, 15, 21, -11, -10, "tongue")              # the long forked tongue, hanging out
    r.box("tongue", -1.5, -0.5, 14, 15, -11, -10, "tongue")
    r.box("tongue", 0.5, 1.5, 14, 15, -11, -10, "tongue")
    parts = r.parts
    mk.pack(parts, TEX_W, TEX_H)
    return parts


SHEET_SCALE = 1.0
SHEET = "/mnt/user-data/uploads/6f6fffaa-image.png"
FRONT = View("front", (72.0, 200.0, 3.1, 3.1), only=(("coil", 0),))
VIEWS = [FRONT]
CROPS = {"front": (0, 10, 150, 210)}
PREVIEW_SCALE, PREVIEW_CENTRE = 8, (0, 14, 0)
CMP_SCALE = 8
COLOURS = 20
OUTLINE = 25
KEEP_DARK = True
REACH = (0, 0)


def is_lava(c):
    return False


def is_rock(c):
    return True


def _tone(face, world, tones, cell=1.0, seed="naga"):
    return tones[int(mk.hash01(seed, face, *[math.floor(v / cell) for v in world]) * len(tones))]


def scales(face, world, belly_front):
    """Olive scales in a mottled pattern, darker on the back; the cream belly plates in front (rows of plates)."""
    if belly_front and face == "north" and abs(world[0]) < 2.6:
        return BELLY if math.floor(world[1]) % 2 else CREAM
    if face == "bottom":
        return _tone(face, world, [BELLY, TAN])
    if face == "top":
        return _tone(face, world, [DARK, GREEN, DARK])
    return _tone(face, world, [GREEN, DARK, LIGHT, GREEN, GREEN, DARK], 2.0)


def plate(part, box, face, world, palette, rock, hot):
    name = part.name
    if box.mat == "scales":
        return scales(face, world, name in ("neck1", "neck2", "neck3", "coil"))
    if box.mat == "hood":
        if face == "north":                          # the hood's front: lighter green towards the middle
            return _tone(face, world, [GREEN, LIGHT, GREEN] if abs(world[0]) < 6 else [DARK, GREEN, DARK], 2.0)
        return _tone(face, world, [GREEN, DARK, LIGHT, GREEN], 2.0)
    if box.mat == "skull":
        if face == "bottom":
            return _tone(face, world, [BELLY, TAN])
        return _tone(face, world, [GREEN, DARK, LIGHT, GREEN], 2.0)
    if box.mat == "jaw":
        if face == "top":
            return MOUTH                              # inside the mouth
        return _tone(face, world, [BELLY, CREAM, TAN]) if face in ("bottom", "north") else \
            _tone(face, world, [GREEN, DARK])
    if box.mat == "horn":
        return _tone(face, world, [GOLD, GOLD_LIGHT, GOLD])
    if box.mat == "fang":
        return FANG
    if box.mat == "tongue":
        return TONGUE
    return None


def prepare(parts, faces, palette):
    """Everything is painted in the sheet's palette (the sheet is too small to read textures from)."""
    for rows in faces.values():
        for row in rows:
            row[:] = [None] * len(row)


def finish(parts, filled, palette):
    """Glowing yellow eyes with a slit pupil at the front corners of the head, as on the sheet's front view, and the
    mouth's corners dark along the snout."""
    grid = filled[mk.face_key("head", 0, "north")]           # skull front: 9 wide, 5 high (its lower part is the snout)
    for c in (0, 1, len(grid[0]) - 2, len(grid[0]) - 1):
        grid[1][c] = EYE
        grid[2][c] = EYE
    grid[1][1] = PUPIL
    grid[2][1] = PUPIL
    grid[1][len(grid[0]) - 2] = PUPIL
    grid[2][len(grid[0]) - 2] = PUPIL
    for face in ("east", "west"):
        grid = filled[mk.face_key("head", 1, face)]          # snout sides: the mouth line at the bottom
        grid[-1] = [MOUTH] * len(grid[-1])


def glows(part, box, face, c):
    return tuple(c[:3]) == EYE


def spawn_egg(palette):
    spots = {(x, y): GOLD for x in (5, 8, 11) for y in (0, 1)}
    spots.update({(x, y): CREAM for x in range(6, 10) for y in range(6, 14)})
    spots.update({(6, 4): EYE, (9, 4): EYE, (7, 8): TONGUE, (8, 9): TONGUE})
    return mk.egg_from(NAME, [GREEN, DARK, LIGHT], spots)


def _keys(*rows):
    return [tuple(row) for row in rows]


def animations():
    # Standing: the raised fore-body sways from side to side, the tongue flicks.
    idle = {"neck1": {"rot": mk.wave(4.0, (0, 0, 3), 0.0, 12)},
            "neck2": {"rot": mk.wave(4.0, (2, 0, -4), 0.15, 12)},
            "neck3": {"rot": mk.wave(4.0, (0, 0, 4), 0.3, 12)},
            "head": {"rot": mk.wave(4.0, (3, 0, -3), 0.45, 12)},
            "tongue": {"rot": mk.wave(1.0, (25, 0, 0), 0.0, 8)}}
    # Hiss before a charge: she rears up, the hood spreads, the mouth opens wide.
    hiss = {"neck1": {"rot": _keys((0, 0, 0, 0), (0.25, -12, 0, 0), (0.75, -12, 0, 0), (1.0, 0, 0, 0))},
            "neck2": {"rot": _keys((0, 0, 0, 0), (0.25, -8, 0, 0), (0.75, -8, 0, 0), (1.0, 0, 0, 0))},
            "head": {"rot": _keys((0, 0, 0, 0), (0.25, 15, 0, 0), (0.75, 15, 0, 0), (1.0, 0, 0, 0))},
            "jaw": {"rot": _keys((0, 0, 0, 0), (0.2, 45, 0, 0), (0.8, 45, 0, 0), (1.0, 0, 0, 0))}}
    # Bite: the head strikes forward and down, jaws snapping shut.
    bite = {"neck2": {"rot": _keys((0, 0, 0, 0), (0.15, -15, 0, 0), (0.3, 35, 0, 0), (0.6, 0, 0, 0))},
            "neck3": {"rot": _keys((0, 0, 0, 0), (0.15, -10, 0, 0), (0.3, 25, 0, 0), (0.6, 0, 0, 0))},
            "head": {"rot": _keys((0, 0, 0, 0), (0.15, 10, 0, 0), (0.3, -35, 0, 0), (0.6, 0, 0, 0))},
            "jaw": {"rot": _keys((0, 0, 0, 0), (0.15, 50, 0, 0), (0.28, 50, 0, 0), (0.33, 0, 0, 0), (0.6, 0, 0, 0))}}
    # Slither: the fore-body sways while she moves, the coil rocks.
    slither = {"coil": {"rot": mk.wave(1.0, (0, 10, 0), 0.0, 8)},
               "neck1": {"rot": mk.wave(1.0, (0, 0, 6), 0.1, 8)},
               "neck2": {"rot": mk.wave(1.0, (0, 0, -6), 0.25, 8)},
               "neck3": {"rot": mk.wave(1.0, (0, 0, 5), 0.4, 8)}}
    return [
        {"name": "IDLE", "length": 4.0, "loop": True, "bones": idle,
         "doc": "Standing: the raised fore-body sways from side to side, the tongue flicks."},
        {"name": "SLITHER", "length": 1.0, "loop": True, "bones": slither,
         "doc": "Moving: the fore-body sways and the coil rocks."},
        {"name": "HISS", "length": 1.0, "bones": hiss,
         "doc": "Hiss before a charge: she rears up and opens her mouth wide."},
        {"name": "BITE", "length": 0.6, "bones": bite,
         "doc": "Bite: the head strikes forward and down, the jaws snap shut."},
    ]


ANIMATION_DOC = """Keyframe animations of the Naga Queen's head and raised fore-body (vanilla animation system).
Generated by tools/monsters/naga_queen.py - edit the animations there, not here."""

if __name__ == "__main__":
    mk.run(sys.modules[__name__], sys.argv)
