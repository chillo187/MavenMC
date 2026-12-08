#!/usr/bin/env python3
"""True Accessories icon: the True ModMenu frame (dark tile, cyan rim) with a pixel ring (cyan band, purple gem),
same style as the other True mods. Usage: python3 tools/accessories/make_icon.py"""
import os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, "..", "..", "minecraft", "mods")
BG, CYAN, PURPLE = (22, 24, 29, 255), (34, 211, 238, 255), (168, 85, 247, 255)

# 20 x 22 pixel art, drawn 4x: C = cyan, P = purple, . = background
ART = [
    "......PPPPPPPP......",
    ".....PPPPPPPPPP.....",
    ".....PP.PPPPPPP.....",
    "......PPPPPPPP......",
    ".......PPPPPP.......",
    ".....CCCCCCCCCC.....",
    "...CCCCC....CCCCC...",
    "..CCCC........CCCC..",
    ".CCC............CCC.",
    ".CCC............CCC.",
    "CCC..............CCC",
    "CCC..............CCC",
    "CCC..............CCC",
    "CCC..............CCC",
    ".CCC............CCC.",
    ".CCC............CCC.",
    "..CCCC........CCCC..",
    "...CCCCC....CCCCC...",
    ".....CCCCCCCCCC.....",
    "....................",
    "....................",
    "....................",
]


def main():
    frame = Image.open(os.path.join(ROOT, "modmenu", "src", "main", "resources", "assets", "true_modmenu", "icon.png")).convert("RGBA")
    icon = frame.copy()
    px = icon.load()
    for y in range(16, 112):
        for x in range(16, 112):
            px[x, y] = BG
    scale = 4
    ox = (128 - len(ART[0]) * scale) // 2
    oy = (128 - len(ART) * scale) // 2 + 8
    for row, line in enumerate(ART):
        for col, ch in enumerate(line):
            color = {"C": CYAN, "P": PURPLE}.get(ch)
            if color:
                for dy in range(scale):
                    for dx in range(scale):
                        px[ox + col * scale + dx, oy + row * scale + dy] = color
    out = os.path.join(ROOT, "accessories", "src", "main", "resources", "assets", "true_accessories", "icon.png")
    icon.save(out)
    print("wrote", out)


if __name__ == "__main__":
    main()
