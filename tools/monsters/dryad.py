"""Dryad - model, textures and animations (single source, see monsterkit.py).

Owner concept sheet "Dryade" (2026-12-13): a human / skeleton figure whose bones are branches - thin limbs with twig
knots at shoulders, elbows and knees, a narrow chest over a spine, a pelvis - a wooden face with two glowing eyes,
hair of red petals falling to the shoulders and down the back, moss, leaves and vines on the body. Built on the
vanilla humanoid part layout (head with hat, body, arms, legs), so the vanilla skeleton model animates it - walking,
drawing a bow, swinging a sword. About 2 blocks tall with the hair: one model pixel is 22.8 sheet pixels.

  python3 tools/monsters/dryad.py                  textures + Java (layer)
  python3 tools/monsters/dryad.py read <sheet>     read the texture from the concept sheet again
  python3 tools/monsters/dryad.py preview [dir]    preview sheets
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import monsterkit as mk  # noqa: E402
from monsterkit import View  # noqa: E402

NAME = "dryad"
TEX_W, TEX_H = 128, 64
PACKAGE, CLASS = "dryad", "Dryad"
# The sheet's palette.
DARK_WOOD, WOOD, LIGHT_WOOD, BARK = (92, 64, 44), (126, 86, 52), (166, 120, 78), (196, 160, 118)
RED, LIGHT_RED, LEAF, LIGHT_LEAF, EYE = (148, 48, 48), (178, 64, 64), (108, 134, 44), (160, 190, 64), (255, 228, 140)
HAIR_DARK, HAIR_LIGHT = (112, 32, 36), (200, 84, 80)
# Hair of red petals (owner 2026-12-13: it has to look like hair, not like a helmet): a rounded crown, a fringe of
# strands of different lengths that leaves the eyes free, locks of different lengths falling past the face to the
# shoulders (the left ones a little shorter, as on the sheet) and a full back of hair whose strands end unevenly.
# The head sits forward of the spine like the sheet's (its face 4 px in front of the legs' middle).
HAIR = ((-4, 4, 29, 31, -4.5, 4.5),                                                                # crown
        (-3, -1, 31, 32, -3, 1), (-1, 2, 31, 33, -2, 2), (2, 4, 31, 32, -1, 3), (-4, -2, 31, 32, 1, 4),  # petal tufts
        (0, 3, 31, 32, -4, -2), (-2, 1, 31, 32, 2, 5),
        (-3.5, -2.5, 27, 29, -5, -4), (-2.5, -0.5, 28, 29, -5, -4), (-0.5, 0.5, 27, 29, -5, -4),     # fringe
        (0.5, 2.5, 28, 29, -5, -4), (2.5, 3.5, 26, 29, -5, -4), (-1.5, 1.5, 29, 30, -5.5, -4.5),
        (-4.5, -3.5, 21, 29, -4.5, -3.5), (-5, -4, 23, 29, -1.5, 0.5), (-5.5, -4.5, 24, 28, -1, 1),  # right locks
        (-5.5, -4.5, 20, 27, 1, 3), (-4.5, -3.5, 18, 21, -4, -3),
        (3.5, 4.5, 23, 29, -4.5, -3.5), (4, 5, 21, 29, -1.5, 0.5), (4.5, 5.5, 25, 28, -1, 1),        # left locks
        (4.5, 5.5, 22, 27, 1, 3),
        (-4.5, -2.5, 20, 29, 1, 5), (-2.5, -0.5, 18, 30, 1, 6), (-0.5, 1.5, 21, 30, 1.5, 6.5),       # back: clumps
        (1.5, 3.5, 19, 29, 0.5, 5.5), (3.5, 4.5, 21, 29, 1, 5),                                      # of strands
        (-3.5, -2.5, 17, 20, 2, 4), (0, 1, 19, 21, 3, 5), (2.5, 3.5, 17, 19, 2, 4),                 # loose ends
        (-5.5, -4.5, 23, 26, 3, 4), (4.5, 5.5, 24, 26, 3.5, 4.5))


def build():
    r = mk.Rig()
    # Vanilla humanoid layout: head (with an empty "hat"), body, arms and legs on the root; the skeleton model
    # animates them.
    r.part("head", "root", 0, 24, 0)
    r.box("head", -3, 3, 24, 30, -4, 1, "face")
    for x0, x1, h0, h1, z0, z1 in HAIR:
        r.box("head", x0, x1, h0, h1, z0, z1, "hair")
    r.box("head", -0.5, 0.5, 33, 35, -0.5, 0.5, "leaf")                      # sprouts in the hair
    r.box("head", 4, 6, 30, 31, -2, -1, "leaf")
    r.box("head", -7, -5, 27, 29, -2, -1, "leaf")
    r.part("hat", "head", 0, 24, 0)
    r.part("body", "root", 0, 24, 0)
    r.box("body", -1, 1, 22, 24, -1, 1, "wood")                        # neck
    r.box("body", -3.5, 3.5, 19, 22, -1.5, 1.5, "wood")                # chest
    r.box("body", -2, 2, 16, 19, -1, 1, "wood")                        # spine and waist
    r.box("body", -3, 3, 14, 16, -1, 1, "wood")                        # pelvis
    r.box("body", 1, 3, 19, 21, -2.5, -1.5, "leaf")                    # moss on the chest
    r.part("right_arm", "root", -4.5, 22, 0)
    r.box("right_arm", -5.5, -3.5, 10, 22, -1, 1, "wood")
    r.box("right_arm", -6.5, -5.5, 22, 24, -0.5, 0.5, "twig")          # twig at the shoulder
    r.box("right_arm", -3.5, -2.5, 15, 16, -0.5, 0.5, "twig")          # knot at the elbow
    r.box("right_arm", -6.5, -5.5, 16, 18, -1, 1, "leaf")              # leaves on the arm
    r.box("right_arm", -5, -4, 8, 10, -1, 0, "twig")                   # twig fingers
    r.mirror("right_arm")
    r.part("right_leg", "root", -2, 14, 0)
    r.box("right_leg", -3, -1, 0, 14, -1, 1, "wood")
    r.box("right_leg", -4, -3, 6, 8, -0.5, 0.5, "twig")                # knot at the knee
    r.box("right_leg", -4, -3, 3, 5, -1.5, -0.5, "leaf")               # moss at the shin
    r.mirror("right_leg")
    parts = r.parts
    mk.pack(parts, TEX_W, TEX_H)
    global _PARTS
    _PARTS = parts
    return parts


SHEET_SCALE = 22.8
SHEET = "/mnt/user-data/uploads/2a81ccd1-image.png"
_READ = (("head", 0), ("body", 1), ("body", 2), ("body", 3), ("right_arm", 0), ("left_arm", 0), ("right_leg", 0), ("left_leg", 0))
FRONT = View("front", (352.5, 780.0, 22.8, 22.8), only=_READ)
SIDE = View("side", (768.5, 780.0, 22.8, 22.8), only=_READ)
BACK = View("back", (1179.0, 780.0, 22.8, 22.8), only=_READ)
VIEWS = [FRONT, SIDE, BACK]
CROPS = {"front": (180, 10, 530, 790), "side": (630, 10, 930, 790), "back": (1000, 10, 1360, 790)}
PREVIEW_SCALE, PREVIEW_CENTRE = 12, (0, 8, 0)
CMP_SCALE = 18
COLOURS = 20
OUTLINE = 25
KEEP_DARK = True
REACH = (0, 0)


def is_lava(c):
    return False


def is_rock(c):
    return c[0] > c[1] and c[0] - c[1] < 60 and not c[0] > 140 + c[2]       # the wood tones


def plate(part, box, face, world, palette, rock, hot):
    pick = lambda tones, *k: tones[int(mk.hash01("dryad", face, *k, *[math.floor(v) for v in world]) * len(tones))]  # noqa
    if box.mat == "leaf":
        return pick([LEAF, LIGHT_LEAF, LEAF])
    if box.mat == "twig":
        return pick([WOOD, LIGHT_WOOD, DARK_WOOD])
    if box.mat == "hair":
        return _hair(box, face, world)
    if box.mat in ("wood", "face") and face in ("top", "bottom"):
        return pick([WOOD, DARK_WOOD, LIGHT_WOOD])
    return None


def _hair(box, face, world):
    """Strands: every texel column keeps one tone along its length (streaks of petals), lighter at the top, darker at
    the tip; the top of the hair has single petals."""
    if face in ("top", "bottom"):
        tones = [RED, LIGHT_RED, RED, HAIR_LIGHT] if face == "top" else [HAIR_DARK, RED]
        return tones[int(mk.hash01("hair", face, *[math.floor(v) for v in world]) * len(tones))]
    column = math.floor(world[2] if face in ("east", "west") else world[0])
    # one strand in three lies deeper and shows dark: the hair reads as separate strands
    tone = [RED, LIGHT_RED, HAIR_DARK][int(mk.hash01("strand", face, box.x, box.z, column) * 3)]
    if mk.hash01("petal", face, *[math.floor(v) for v in world]) < 0.16:
        return [HAIR_LIGHT, LIGHT_RED][int(mk.hash01("petal2", *world) * 2)]   # single petals catching the light
    bottom = box.y + box.h                 # model y grows downwards: the strand's tip
    if bottom - world[1] < 1.0:
        return HAIR_DARK if tone != HAIR_DARK else (90, 26, 30)
    if world[1] - box.y < 1.0 and mk.hash01("shine", face, box.x, column) < 0.4:
        return HAIR_LIGHT
    return tone


def prepare(parts, faces, palette):
    """The eyes are painted on the face's front only (owner 2026-12-13: two eyes): bright texels read elsewhere go."""
    for key, rows in faces.items():
        for row in rows:
            for i, c in enumerate(row):
                if c is not None and c[0] > 220 and c[1] > 190:
                    row[i] = None


def finish(parts, filled, palette):
    grid = filled[mk.face_key("head", 0, "north")]
    for a in (1, 4):
        grid[2][a] = EYE                 # face top at h 30: rows 2-3 are h 28 to 26
        grid[3][a] = EYE


def glows(part, box, face, c):
    return tuple(c[:3]) == EYE


def spawn_egg(palette):
    spots = {(x, y): (RED if (x + y) % 2 else LIGHT_RED) for x in range(3, 13) for y in (0, 1, 2, 3)}
    spots.update({(6, 6): EYE, (9, 6): EYE, (4, 9): LEAF, (11, 11): LEAF, (8, 12): LIGHT_LEAF})
    return mk.egg_from(NAME, [WOOD, DARK_WOOD, LIGHT_WOOD], spots)


if __name__ == "__main__":
    mk.run(sys.modules[__name__], sys.argv)
