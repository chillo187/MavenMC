#!/usr/bin/env python3
"""True Essentials icon: the True ModMenu frame (dark tile, cyan rim) with a pixel gear (cyan) around a purple core,
same style as the other True mods. Writes the 128 px mod icon and the 400 px CurseForge logo.
Usage: python3 tools/essentials/make_icon.py"""
import os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.join(HERE, "..", "..")
ROOT = os.path.join(REPO, "minecraft", "mods")
BG, CYAN, PURPLE, LIGHT = (22, 24, 29, 255), (34, 211, 238, 255), (168, 85, 247, 255), (216, 180, 254, 255)

# 22 x 22 pixel art, drawn 4x: C = cyan, P = purple, L = light purple, . = background
ART = [
    "........CCCCCC........",
    "........CCCCCC........",
    "...CC...CCCCCC...CC...",
    "..CCCC.CCCCCCCC.CCCC..",
    "..CCCCCCCCCCCCCCCCCC..",
    "...CCCCC......CCCCC...",
    "....CCC..PPPP..CCC....",
    "...CCC..PPPPPP..CCC...",
    "CCCCC..PLLPPPPP..CCCCC",
    "CCCCC..PLPPPPPP..CCCCC",
    "CCCC..PPPPPPPPPP..CCCC",
    "CCCC..PPPPPPPPPP..CCCC",
    "CCCCC..PPPPPPPP..CCCCC",
    "CCCCC..PPPPPPPP..CCCCC",
    "...CCC..PPPPPP..CCC...",
    "....CCC..PPPP..CCC....",
    "...CCCCC......CCCCC...",
    "..CCCCCCCCCCCCCCCCCC..",
    "..CCCC.CCCCCCCC.CCCC..",
    "...CC...CCCCCC...CC...",
    "........CCCCCC........",
    "........CCCCCC........",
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
    oy = (128 - len(ART) * scale) // 2
    for row, line in enumerate(ART):
        for col, ch in enumerate(line):
            color = {"C": CYAN, "P": PURPLE, "L": LIGHT}.get(ch)
            if color:
                for dy in range(scale):
                    for dx in range(scale):
                        px[ox + col * scale + dx, oy + row * scale + dy] = color
    out = os.path.join(ROOT, "essentials", "src", "main", "resources", "assets", "true_essentials", "icon.png")
    icon.save(out)
    logo = os.path.join(REPO, "docs", "curseforge", "true_essentials_logo.png")
    icon.resize((400, 400), Image.NEAREST).save(logo)
    print("wrote", out, "and", logo)


if __name__ == "__main__":
    main()
