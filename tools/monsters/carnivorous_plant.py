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
# The petals as lit on the sheet's views (the palette swatches are the shadowed tones).
P_HI, P_MID, P_LO, P_DARK = (200, 122, 182), (170, 90, 152), (132, 62, 116), (92, 40, 80)


# Petal lobes around the mouth after the sheet's front view (x0, x1, h0, h1, z0, z1): three on top, two on each side
# - set back so the open mouth stays visible from the side.
LOBES = ((-2.5, 2.5, 28, 32, -6, 1), (-6.5, -1.5, 27, 31, -7, 1), (1.5, 6.5, 27, 31, -7, 1),
         (-9, -5, 22, 28, -4, 3), (5, 9, 22, 28, -4, 3), (-9, -5, 18, 23, -3, 3), (5, 9, 18, 23, -3, 3),
         # and four on the back, overlapping like the sheet's back view
         (-6, 0, 24, 31, 4, 7), (0, 6, 24, 31, 4, 7), (-6, 0, 18, 24, 3.5, 6.5), (0, 6, 18, 24, 3.5, 6.5))
BOXES = {}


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
    # The head is a flower (owner 2026-12-13: like a real plant, not a cap): a round bulb behind the jaws, rounded
    # petal lobes framing the mouth and a green calyx on the back where the stem holds it.
    r.part("head", "stem_upper", 0, 17, -1)
    r.box("head", -6, 6, 25, 30, -10, 2, "jaw")                         # upper jaw
    r.box("head", -5.5, 5.5, 18, 31, 1, 5, "bulb")                      # the flower's round back
    r.box("head", -5, 5, 19, 25, 0, 2, "throat")                        # back of the mouth
    r.box("head", -5, 5, 17, 19, -2, 3, "jaw")                          # chin under the throat (the jaw's hinge)
    for i, (x0, x1, h0, h1, z0, z1) in enumerate(LOBES):                # petal lobes, rounded: two crossed cuboids
        r.box("head", x0, x1, h0 + 1, h1 - 1, z0, z1, "lobe")
        if i in (7, 8):
            BOXES.setdefault("back", []).append(len(r.by_name["head"].boxes) - 1)
        r.box("head", x0 + 1, x1 - 1, h0, h1, z0 + 0.5, z1 - 0.5, "lobe")
    r.box("head", -2, 2, 21, 26, 7, 9, "calyx")                         # green calyx on the back: a star of sepals
    r.box("head", -1, 1, 26, 28, 7, 8, "calyx")
    r.box("head", -1, 1, 18, 21, 7, 8, "calyx")
    r.box("head", -5, -2, 22, 24, 7, 8, "calyx")
    r.box("head", 2, 5, 22, 24, 7, 8, "calyx")
    for x in (-5, -2, 1, 4):                                            # upper teeth at the front
        r.box("head", x, x + 1, 23, 25, -9.5, -8.5, "tooth")
    for z in (-7, -4):                                                  # and along the sides
        r.box("head", -5.5, -4.5, 23, 25, z, z + 1, "tooth")
        r.box("head", 4.5, 5.5, 23, 25, z, z + 1, "tooth")
    r.box("head", -7, -6, 15, 18, -3, -2, "drool")                      # poison drool dripping from the lobes
    r.box("head", 6, 7, 16, 18, -4, -3, "drool")
    r.box("head", 7, 8, 15, 17, -1, 0, "drool")
    r.part("jaw", "head", 0, 19, 1)
    r.box("jaw", -6, 6, 16, 19, -8, 3, "jaw")                         # lower jaw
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
    h = 24.0 - world[1]
    # The petals in patches of 2 x 2 texels, mostly the sheet's violet, as smooth as on the sheet.
    soft = lambda tones: tones[int(mk.hash01("petal", face, *[math.floor(v / 2) for v in world]) * len(tones))]  # noqa
    purple = [VIOLET, PURPLE, VIOLET, PURPLE, VIOLET, DARK_PURPLE]
    if box.mat == "jaw":                                # the jaws: lips around the mouth, roof and floor dark red
        upper = part == "head" and h > 24.5
        if face == ("bottom" if upper else "top") and (upper or part == "jaw"):
            return pick([(92, 26, 32), (110, 30, 38), (80, 22, 28)])
        if face == "north" and (h < 26.5 if upper else part == "jaw"):
            return pick([P_HI, LIGHT_PURPLE, P_HI])
        if face == "top":
            return pick([P_MID, LIGHT_GREEN, P_MID, P_LO, LIGHT_GREEN, P_HI])
        return soft([P_MID, P_HI, P_MID]) if face != "bottom" else soft([P_DARK, P_LO])
    if box.mat in ("lobe", "bulb") and _on_rim(box, face, world):
        return soft([P_LO, P_LO, P_DARK])               # dark seams between the petals, as on the sheet
    if box.mat in ("bulb", "jaw") and face in ("east", "west", "top") and pick([0] * 13 + [1]):
        return LIGHT_GREEN                              # poison-green specks on the flower
    if box.mat == "lobe":                               # rounded petals: lit at the front and on top
        if face == "top" and pick([0] * 9 + [1]):
            return LIGHT_GREEN
        return soft({"north": [P_HI, P_MID, P_MID], "top": [P_HI, P_MID, P_HI], "south": [P_MID, P_MID, P_LO],
                     "bottom": [P_LO, P_DARK]}.get(face, [P_MID, P_MID, P_LO]))
    if box.mat == "bulb":
        return soft([P_MID, P_LO, P_MID] if face != "bottom" else [P_DARK, P_LO])
    if box.mat == "calyx":
        return soft([LIGHT_GREEN, GREEN, LIGHT_GREEN] if face != "bottom" else [DARK_GREEN])
    if box.mat == "leaf":                               # the leaves (tilted parts the sheet cannot be read onto)
        return pick([GREEN, LIGHT_GREEN, GREEN, DARK_GREEN] if face != "bottom" else [DARK_GREEN, GREEN])
    if box.mat == "stem" and face in ("top", "bottom"):
        return pick([GREEN, DARK_GREEN])
    return None


HEAD_PIVOT = (0.0, 7.0, -1.0)     # model-space pivot of the head (stem top, h 17, z -1)


def _on_rim(box, face, world):
    """Whether a texel lies on the border of its face (the head's cuboids only)."""
    lo = (HEAD_PIVOT[0] + box.x, HEAD_PIVOT[1] + box.y, HEAD_PIVOT[2] + box.z)
    hi = (lo[0] + box.w, lo[1] + box.h, lo[2] + box.d)
    axes = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "top": (0, 2), "bottom": (0, 2)}[face]
    return any(min(world[i] - lo[i], hi[i] - world[i]) < 0.6 for i in axes)


def prepare(parts, faces, palette):
    """The flower's petals, bulb and calyx and the jaws' sides are painted (the sheet's side view shows leaves behind the
    head, so reading them gives green patches); the mouth, teeth, tongue, stem, leaves and dirt keep the sheet's
    colours (owner 2026-12-13: mouth and teeth are right)."""
    boxes = {p.name: p.boxes for p in parts}
    for key, rows in faces.items():
        part, idx, _ = key.split("/")
        mat, face = boxes[part][int(idx)].mat, key.split("/")[2]
        if mat in ("lobe", "bulb", "calyx") or (mat == "jaw" and face != "north"):
            for row in rows:
                row[:] = [None] * len(row)


def finish(parts, filled, palette):
    """Poison-green spots shaped like little crosses on the flower's back, as on the sheet's back view."""
    for index in BOXES["back"]:                         # one on each upper back petal, beside the calyx
        grid = filled[mk.face_key("head", index, "south")]
        c = len(grid[0]) // 2
        for dc, dr in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
            grid[2 + dr][c + dc] = POISON if (dc, dr) == (0, 0) else LIGHT_GREEN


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
    # stretches to 3.5 times its length - and bites shut (0.6 - 0.7 s), then draws back slowly. Stretched, the head
    # reaches about 3 blocks out at the height of a player's chest (CarnivorousPlant.REACH, owner 2026-12-13: one
    # block more reach).
    t = (0, 0.5, 0.65, 0.85, 1.4)
    factor = 3.5

    def lean(*angles):
        return {"rot": _keys(*[(t[i], a, 0, 0) for i, a in enumerate(angles)])}

    def stretch():
        return {"scale": _keys(*[(t[i], 1, f, 1) for i, f in enumerate((1, 0.9, factor, factor, 1))])}

    def lift(length):            # the next segment sits on the stretched end of the one below
        return _keys(*[(t[i], 0, v * length, 0) for i, v in enumerate((0, -0.1, factor - 1, factor - 1, 0))])

    snap = {"stem_lower": lean(0, -15, 40, 40, 0), "stem_lower_skin": stretch(),
            "stem_middle": dict(lean(0, -25, 30, 30, 0), pos=lift(5)), "stem_middle_skin": stretch(),
            "stem_upper": dict(lean(0, -20, 15, 15, 0), pos=lift(4)), "stem_upper_skin": stretch(),
            "head": dict(lean(0, 30, -80, -80, 0), pos=lift(4)),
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
