"""Carnivorous Plant - model, textures and animations (single source, see monsterkit.py).

Owner concept sheet "Fleischfressende Pflanze" (2026-12-13): a big purple flower head with petal lobes around a
gaping mouth - bone-white teeth above and below, a red tongue hanging out, poison-green drool dripping from it - on a
long, flexible green stem with broad leaves, rooted in a clump of dirt. Stationary and poisonous: it rears back and
snaps forward on its stem. About 2 blocks tall: one model pixel is 24 sheet pixels.

The stem is a chain of three segments (lower, middle, upper) carrying the head, so the snap can bend and stretch it;
the lower jaw hangs on the head on its own hinge.

  python3 tools/monsters/carnivorous_plant.py                  textures + Java (layer + animations)
  python3 tools/monsters/carnivorous_plant.py read <sheet>     read the texture from the concept sheet again
  python3 tools/monsters/carnivorous_plant.py preview [dir]    preview sheets
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import monsterkit as mk  # noqa: E402
from monsterkit import View  # noqa: E402

NAME = "carnivorous_plant"
TEX_W, TEX_H = 128, 128
PACKAGE, CLASS = "carnivorousplant", "CarnivorousPlant"
# The sheet's palette.
DARK_PURPLE, PURPLE, VIOLET, LIGHT_PURPLE = (66, 30, 58), (110, 52, 96), (150, 76, 136), (186, 116, 170)
DARK_RED, RED, BONE = (156, 40, 44), (222, 72, 72), (234, 214, 176)
DARK_GREEN, GREEN, LIGHT_GREEN, POISON = (66, 82, 30), (112, 138, 40), (166, 188, 60), (214, 238, 68)
DIRT, DARK_DIRT = (120, 82, 50), (84, 56, 36)


def build():
    r = mk.Rig()
    r.part("base", "root", 0, 0, 0)
    r.box("base", -6.5, 6.5, 0, 3, -7, 7, "dirt")                      # clump of dirt
    r.box("base", -3, 3, 3, 5, -3, 3, "stem")                           # root flare
    r.box("base", -5, -3, 3, 4, -1, 2, "stem")                          # roots over the dirt
    r.box("base", 3, 5, 3, 4, -2, 1, "stem")
    # Each stem segment is a bone (carrying the next segment, the leaves) and a skin (its cuboid): the snap stretches
    # the skins only - a stretched bone would stretch everything above it - and lifts the next bone by the stretch.
    r.part("stem_lower", "base", 0, 4, 0)
    r.part("stem_lower_skin", "stem_lower", 0, 4, 0)
    r.box("stem_lower_skin", -2, 2, 4, 9, -2, 2, "stem")
    r.part("right_low_leaf", "stem_lower", -2, 6, 0)
    r.box("right_low_leaf", -6, -2, 5, 7, -2, 2, "leaf")              # small leaf low on the stem
    r.box("right_low_leaf", -8, -6, 4, 6, -1.5, 1.5, "leaf")
    r.mirror("right_low_leaf")
    r.part("stem_middle", "stem_lower", 0, 9, 0)
    r.part("stem_middle_skin", "stem_middle", 0, 9, 0)
    r.box("stem_middle_skin", -2, 2, 9, 13, -2, 2, "stem")
    r.part("right_leaf", "stem_middle", -2, 11, 0)                      # broad leaf arching out and down
    r.box("right_leaf", -5, -2, 10, 12, -2, 2, "leaf")
    r.box("right_leaf", -8, -4, 11, 14, -2.5, 2.5, "leaf")
    r.box("right_leaf", -10, -7, 8, 12, -2, 2, "leaf")
    r.box("right_leaf", -11, -9, 6, 8, -1.5, 1.5, "leaf")
    r.mirror("right_leaf")
    r.part("stem_upper", "stem_middle", 0, 13, 0)
    r.part("stem_upper_skin", "stem_upper", 0, 13, 0)
    r.box("stem_upper_skin", -2, 2, 13, 17, -2.5, 1.5, "stem")
    r.part("head", "stem_upper", 0, 17, -1)
    r.box("head", -6, 6, 25, 30, -10, 3, "petal")                       # upper jaw
    r.box("head", -5, 1, 30, 32, -6, 1, "petal")                        # petal lobes on top
    r.box("head", 1, 5, 30, 32, -5, 2, "petal")
    r.box("head", -5, 5, 19, 25, 0, 2, "throat")                        # back of the mouth
    r.box("head", -5, 5, 17, 19, -2, 3, "petal")                        # chin under the throat (the jaw's hinge)
    r.box("head", -8, -6, 18, 29, -4, 2, "petal")                       # petal lobes beside the mouth
    r.box("head", 6, 8, 18, 29, -4, 2, "petal")
    for x in (-5, -2, 1, 4):                                            # upper teeth at the front
        r.box("head", x, x + 1, 23, 25, -9.5, -8.5, "tooth")
    for z in (-7, -4):                                                  # and along the sides
        r.box("head", -5.5, -4.5, 23, 25, z, z + 1, "tooth")
        r.box("head", 4.5, 5.5, 23, 25, z, z + 1, "tooth")
    r.box("head", -7, -6, 15, 18, -3, -2, "drool")                      # poison drool dripping from the lobes
    r.box("head", 6, 7, 16, 18, -4, -3, "drool")
    r.box("head", 7, 8, 15, 17, -1, 0, "drool")
    r.part("jaw", "head", 0, 19, 1)
    r.box("jaw", -6, 6, 16, 19, -8, 3, "petal")                         # lower jaw
    for x in (-5, -3, 2, 4):                                            # lower teeth beside the tongue
        r.box("jaw", x, x + 1, 19, 21, -7.5, -6.5, "tooth")
    r.box("jaw", -5.5, -4.5, 19, 21, -4, -3, "tooth")
    r.box("jaw", 4.5, 5.5, 19, 21, -4, -3, "tooth")
    r.box("jaw", -1.5, 1.5, 19, 20, -10, -1, "tongue")                  # tongue lolling out of the mouth
    r.box("jaw", -1.5, 1.5, 14, 19, -10, -9, "tongue")
    r.box("jaw", -6, -5, 14, 16, -6, -5, "drool")
    parts = r.parts
    mk.pack(parts, TEX_W, TEX_H)
    return parts


SHEET_SCALE = 24.0
SHEET = "/mnt/user-data/uploads/36889d88-image.png"
_PETALS = tuple(("head", i) for i in range(0, 7))
FRONT = View("front", (255.0, 785.0, 24.0, 24.0))
SIDE = View("side", (800.0, 785.0, 24.0, 24.0))
BACK = View("back", (1285.0, 785.0, 24.0, 24.0))
VIEWS = [FRONT, SIDE, BACK]
CROPS = {"front": (20, 20, 490, 795), "side": (550, 20, 990, 795), "back": (1050, 20, 1510, 795)}
PREVIEW_SCALE, PREVIEW_CENTRE = 11, (0, 8, 0)
CMP_SCALE = 18
COLOURS = 24
OUTLINE = 25
KEEP_DARK = True
REACH = (0, 0)


def is_lava(c):
    return False


def is_rock(c):
    return c[1] > c[0] and c[1] > c[2]          # the green tones


def plate(part, box, face, world, palette, rock, hot):
    pick = lambda tones, *k: tones[int(mk.hash01("plant", face, *k, *[math.floor(v) for v in world]) * len(tones))]  # noqa
    if box.mat == "tooth":
        return BONE if face not in ("bottom",) else (206, 186, 150)
    if box.mat == "tongue":
        return pick([RED, RED, DARK_RED]) if face != "bottom" else DARK_RED
    if box.mat == "drool":
        return pick([POISON, LIGHT_GREEN, POISON])
    if box.mat == "throat":
        return pick([(70, 20, 26), (92, 26, 32), (60, 16, 22)])
    if box.mat == "dirt" and face != "top":
        return pick([DIRT, DARK_DIRT, DIRT])
    if box.mat == "dirt":
        return pick([GREEN, DARK_GREEN, DIRT, LIGHT_GREEN])
    if box.mat == "petal" and face == "bottom":
        return pick([PURPLE, DARK_PURPLE])
    if box.mat == "petal" and face in ("top", "east", "west"):
        # the sheet's side view shows the leaves behind the head: the sides are painted; purple petals with a few poison-green spots, as on the sheet
        return pick([PURPLE, VIOLET, PURPLE, DARK_PURPLE, VIOLET, PURPLE, LIGHT_GREEN, PURPLE, VIOLET, PURPLE])
    if box.mat == "leaf":                               # the leaves (tilted parts the sheet cannot be read onto)
        return pick([GREEN, LIGHT_GREEN, GREEN, DARK_GREEN] if face != "bottom" else [DARK_GREEN, GREEN])
    if box.mat == "stem" and face in ("top", "bottom"):
        return pick([GREEN, DARK_GREEN])
    return None


def prepare(parts, faces, palette):
    """Teeth, tongue and the open mouth read from the sheet land on the wrong cuboids where they overlap the petals:
    the petal cuboids keep only purple and green (spots) texels."""
    boxes = {p.name: p.boxes for p in parts}
    for key, rows in faces.items():
        part, idx, _ = key.split("/")
        if boxes[part][int(idx)].mat != "petal":
            continue
        for row in rows:
            for i, c in enumerate(row):
                if c is None:
                    continue
                purple = c[0] > c[1] + 15 and c[2] > c[1] + 5
                green = c[1] > c[0] and c[1] > c[2] and c[1] > 165       # only the bright spots
                if not (purple or green):
                    row[i] = None


def glows(part, box, face, c):
    return False


def spawn_egg(palette):
    spots = {(x, y): (VIOLET if (x + y) % 3 else LIGHT_PURPLE) for x in range(3, 13) for y in range(1, 7)}
    spots.update({(x, 6): BONE for x in (5, 7, 9)})
    spots.update({(8, y): RED for y in (7, 8, 9)})
    spots.update({(4, 12): LIGHT_GREEN, (11, 11): POISON, (6, 13): DARK_GREEN})
    return mk.egg_from(NAME, [GREEN, DARK_GREEN, LIGHT_GREEN], spots)


def _keys(*rows):
    return [tuple(row) for row in rows]


def animations():
    # Idle: the stem sways slowly like a plant in the wind, the head bobs and the jaw works a little.
    idle = {"stem_lower": {"rot": mk.wave(5.0, (3, 0, 2), 0.0, 10)},
            "stem_middle": {"rot": mk.wave(5.0, (4, 0, 3), 0.15, 10)},
            "stem_upper": {"rot": mk.wave(5.0, (-5, 0, 3), 0.3, 10)},
            "head": {"rot": mk.wave(5.0, (4, 6, -3), 0.45, 10)},
            "jaw": {"rot": mk.wave(2.5, (4, 0, 0), 0.0, 10)},
            "right_leaf": {"rot": mk.wave(5.0, (0, 0, 5), 0.2, 10)},
            "left_leaf": {"rot": mk.wave(5.0, (0, 0, -5), 0.4, 10)},
            "right_low_leaf": {"rot": mk.wave(5.0, (0, 0, 4), 0.5, 10)},
            "left_low_leaf": {"rot": mk.wave(5.0, (0, 0, -4), 0.7, 10)}}
    # Snap: it rears back on its stem and opens its jaw wide (0 - 0.5 s), then whips forward - the stem bends and
    # stretches to 2.5 times its length - and bites shut (0.6 - 0.7 s), then draws back slowly. Stretched, the head
    # reaches about 2.2 blocks out at the height of a player's head (CarnivorousPlant.REACH).
    t = (0, 0.5, 0.65, 0.85, 1.4)

    def lean(*angles):
        return {"rot": _keys(*[(t[i], a, 0, 0) for i, a in enumerate(angles)])}

    def stretch(factor):
        return {"scale": _keys(*[(t[i], 1, f, 1) for i, f in enumerate((1, 0.9, factor, factor, 1))])}

    def lift(px):
        return _keys(*[(t[i], 0, v, 0) for i, v in enumerate((0, -0.1 * px / 1.2, px, px, 0))])

    snap = {"stem_lower": lean(0, -15, 30, 30, 0), "stem_lower_skin": stretch(2.5),
            "stem_middle": dict(lean(0, -25, 30, 30, 0), pos=lift(7.5)), "stem_middle_skin": stretch(2.5),
            "stem_upper": dict(lean(0, -20, 15, 15, 0), pos=lift(6.0)), "stem_upper_skin": stretch(2.5),
            "head": dict(lean(0, 30, -65, -65, 0), pos=lift(6.0)),
            "jaw": {"rot": _keys((0, 0, 0, 0), (0.5, 35, 0, 0), (0.62, 35, 0, 0), (0.68, -22, 0, 0),
                                 (0.9, -22, 0, 0), (1.4, 0, 0, 0))}}
    return [
        {"name": "IDLE", "length": 5.0, "loop": True, "bones": idle,
         "doc": "Standing: the stem sways slowly like a plant in the wind, the head bobs, the jaw works a little."},
        {"name": "SNAP", "length": 1.4, "bones": snap,
         "doc": "Snap: it rears back and opens wide, whips forward on its stretching stem and bites shut, then draws "
                "back."},
    ]


ANIMATION_DOC = """Keyframe animations of the Carnivorous Plant (vanilla animation system, like the warden's and the
camel's). Generated by tools/monsters/carnivorous_plant.py - edit the animations there, not here: the same data drives
the preview renderer. Rotations in degrees, positions in pixels and scales are added to the model's rest pose."""

if __name__ == "__main__":
    mk.run(sys.modules[__name__], sys.argv)
