"""Draws the Mimic spawn egg (owner request 2026-12-09: a real spawn egg in the style of the vanilla 26.x eggs – an
egg-shaped item showing the creature). Own drawing: an egg in oak-chest colours with the lid seam, teeth and the
latch of the Mimic. No vanilla file is copied.

Usage (repository root): python3 -I tools/accessories/gen_mimic_spawn_egg.py
"""
from pathlib import Path

from PIL import Image

OUT = Path("minecraft/mods/accessories/src/main/resources/assets/true_accessories/textures/item/mimic_spawn_egg.png")

# Egg silhouette, 16x16: o = outline (light side), O = outline (shadow side), w = wood, h = highlight, d = dark wood,
# s = lid seam, t = teeth, m = mouth, l = latch light, L = latch dark, g = grain
SHAPE = [
    "......oooo......",
    ".....ohwwdO.....",
    "....ohhwwwdO....",
    "...ohhwgwwwdO...",
    "...ohwwwwwwdO...",
    "..ohwgwwwwgwdO..",
    "..ohwwwwlwwwdO..",
    ".ossssssLlssssO.",
    ".otmtmtLLLmtmtO.",
    ".ohwwwwwLwwwwdO.",
    ".ohwgwwwwwwgddO.",
    ".owwwwwwwwwwddO.",
    ".owwgwwwwwgwddO.",
    "..owwwwwwwwddO..",
    "...OddddddddO...",
    ".....OOOOOO.....",
]
COLOURS = {
    "o": (59, 40, 19), "O": (36, 24, 10), "w": (156, 113, 56), "h": (190, 146, 84), "d": (112, 79, 38),
    "g": (130, 92, 44), "s": (44, 28, 12), "t": (232, 228, 214), "m": (110, 22, 26),
    "l": (214, 214, 214), "L": (120, 120, 128),
}


def main():
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(SHAPE):
        assert len(row) == 16, (y, row)
        for x, key in enumerate(row):
            if key != ".":
                image.putpixel((x, y), COLOURS[key] + (255,))
    image.save(OUT)
    print(f"wrote {OUT}")


if __name__ == "__main__":
    main()
