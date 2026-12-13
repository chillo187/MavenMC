"""Grasping roots of the Elder Ent - model and texture (see monsterkit.py and elder_ent.py).

Owner 2026-12-13: the Elder Ent's roots break out of the ground next to the player and bind them: five gnarled
roots rising around the player and bending inwards over them, bark with moss as on the tree. About 1.7 blocks tall.

  python3 tools/monsters/grasping_roots.py                  textures + Java (layer)
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import monsterkit as mk  # noqa: E402
import elder_ent as ent  # noqa: E402
from monsterkit import View  # noqa: E402

NAME = "grasping_roots"
TEX_W, TEX_H = 64, 64
PACKAGE, CLASS = "elderent", "GraspingRoots"
ANGLES = (0, 72, 144, 216, 288)


def build():
    r = mk.Rig()
    r.part("roots", "root", 0, 0, 0)
    for i, angle in enumerate(ANGLES):
        a = math.radians(angle)
        px, pz = 8 * math.sin(a), 8 * math.cos(a)
        name = f"tendril{i}"
        # Each root rises from the ground and leans in towards the middle (its own rest rotation).
        r.part(name, "roots", px, 0, pz, (math.radians(18), a, 0.0))
        r.box(name, px - 1.5, px + 1.5, 0, 12, pz - 1.5, pz + 1.5, "root")
        r.box(name, px - 1, px + 1, 12, 20, pz - 1, pz + 1, "root")
        r.box(name, px - 0.5, px + 0.5, 20, 26, pz - 0.5, pz + 0.5, "root")
        r.box(name, px - 2.5, px + 2.5, 0, 3, pz - 2.5, pz + 2.5, "root")
    parts = r.parts
    mk.pack(parts, TEX_W, TEX_H)
    return parts


SHEET_SCALE = 1.0
SHEET = ent.SHEET
VIEWS = [View("front", (690.0, 202.0, 2.0, 2.0), only=(("tendril0", 0),))]
CROPS = {"front": (585, 10, 800, 210)}
PREVIEW_SCALE, PREVIEW_CENTRE = 10, (0, 12, 0)
COLOURS = 20
OUTLINE = 25
KEEP_DARK = True
REACH = (0, 0)


def is_lava(c):
    return False


def is_rock(c):
    return True


def plate(part, box, face, world, palette, rock, hot):
    return ent.plate(part, box, face, world, palette, rock, hot)


def prepare(parts, faces, palette):
    ent.prepare(parts, faces, palette)


def glows(part, box, face, c):
    return False


def spawn_egg(palette):
    return None


if __name__ == "__main__":
    mk.run(sys.modules[__name__], sys.argv)
