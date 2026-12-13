"""Naga Queen body segment - model and texture (see monsterkit.py and naga_queen.py).

Her body follows her head as a chain of these segments on the ground (owner 2026-12-13: like the Twilight Forest
Naga): an olive block of scales with a cream belly and a dark ridge on the back. Drawn twice the model's size (and
smaller towards the tail); one segment is about 0.9 blocks thick and 1.1 blocks long.

  python3 tools/monsters/naga_segment.py                  textures + Java (layer)
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import monsterkit as mk  # noqa: E402
import naga_queen as naga  # noqa: E402
from monsterkit import View  # noqa: E402

NAME = "naga_segment"
TEX_W, TEX_H = 64, 64
PACKAGE, CLASS = "nagaqueen", "NagaSegment"


def build():
    r = mk.Rig()
    r.part("segment", "root", 0, 0, 0)
    r.box("segment", -3.5, 3.5, 0, 7, -4.5, 4.5, "scales")
    r.box("segment", -1, 1, 7, 8, -3, 3, "ridge")
    parts = r.parts
    mk.pack(parts, TEX_W, TEX_H)
    return parts


SHEET_SCALE = 1.0
SHEET = naga.SHEET
VIEWS = [View("front", (72.0, 200.0, 3.1, 3.1), only=(("segment", 0),))]
CROPS = {"front": (0, 10, 150, 210)}
PREVIEW_SCALE, PREVIEW_CENTRE = 12, (0, 4, 0)
COLOURS = 20
OUTLINE = 25
KEEP_DARK = True
REACH = (0, 0)


def is_lava(c):
    return False


def is_rock(c):
    return True


def plate(part, box, face, world, palette, rock, hot):
    if box.mat == "ridge":
        return naga._tone(face, world, [naga.DARK, naga.GREEN])
    if face in ("east", "west") and 24.0 - world[1] < 1.5:
        return naga._tone(face, world, [naga.BELLY, naga.TAN])      # the belly shows along the bottom of the sides
    return naga.scales(face, world, False)


def prepare(parts, faces, palette):
    naga.prepare(parts, faces, palette)


def glows(part, box, face, c):
    return False


def spawn_egg(palette):
    return None


if __name__ == "__main__":
    mk.run(sys.modules[__name__], sys.argv)
