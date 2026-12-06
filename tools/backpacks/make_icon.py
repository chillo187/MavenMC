#!/usr/bin/env python3
"""True Backpacks icon: the True ModMenu frame (dark tile, cyan rim) with a pixel backpack in cyan and purple.
Usage: python3 tools/backpacks/make_icon.py"""
import os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, "..", "..", "minecraft", "mods")
BG, CYAN, PURPLE = (22, 24, 29, 255), (34, 211, 238, 255), (168, 85, 247, 255)

# 20 x 22 pixel art, drawn 4x: C = cyan, P = purple, . = background
ART = [
    "......CCCCCCCC......",
    "......C......C......",
    "......C......C......",
    "...CCCCCCCCCCCCCC...",
    "..C..............C..",
    "..C..PP......PP..C..",
    "..C..PP......PP..C..",
    "..C..............C..",
    "..CCCCCCCCCCCCCCCC..",
    "CCC..............CCC",
    "C.C..CCCCCCCCCC..C.C",
    "C.C..C........C..C.C",
    "C.C..C..PPPP..C..C.C",
    "C.C..C..PPPP..C..C.C",
    "C.C..C........C..C.C",
    "C.C..CCCCCCCCCC..C.C",
    "C.C..............C.C",
    "CCC..............CCC",
    "..C..............C..",
    "..CCCCCCCCCCCCCCCC..",
    "....................",
    "....................",
]


def main():
    frame = Image.open(os.path.join(ROOT, "modmenu", "src", "main", "resources", "assets", "true_modmenu", "icon.png")).convert("RGBA")
    icon = frame.copy()
    px = icon.load()
    # Clear the inside of the frame (keep rim and corners).
    for y in range(16, 112):
        for x in range(16, 112):
            px[x, y] = BG
    scale = 4
    ox = (128 - len(ART[0]) * scale) // 2
    oy = (128 - len(ART) * scale) // 2 + 4
    for row, line in enumerate(ART):
        for col, ch in enumerate(line):
            color = {"C": CYAN, "P": PURPLE}.get(ch)
            if color:
                for dy in range(scale):
                    for dx in range(scale):
                        px[ox + col * scale + dx, oy + row * scale + dy] = color
    out = os.path.join(ROOT, "backpacks", "src", "main", "resources", "assets", "true_backpacks", "icon.png")
    icon.save(out)
    print("wrote", out)


if __name__ == "__main__":
    main()
