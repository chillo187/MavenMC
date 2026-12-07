"""Draws the four belt icons (owner examples 2026-12-07: a belt rolled into a ring, seen from above, buckle at the
front). One hand-drawn 16x16 template, coloured per material.

Usage (repository root): python3 -I tools/accessories/gen_belts.py
"""
import sys
from PIL import Image

# Hand-drawn template (16x16). 1 outline, 2..6 strap dark->highlight, H hole, s stitch,
# B/b/d buckle light/mid/dark, p prong.
T = [
    "................",
    "................",
    ".....111111.....",
    "...1166555441...",
    "..16522222222341..",
    ".1652HHHHHH2431.",
    "165HHHHHHHHHH431",
    "165HHHHHHHHHH431",
    "1655HHHHHHHH5431",
    "1556666666655431",
    "1544444444443321",
    "133s3s3s3s3ss221",
    ".14333333333221.",
    "..132222222221..",
    "...1111111111...",
    "................",
]
T[4] = "..165222222341.."
BUCKLE = [  # placed at (BX, BY)
    "BBBBb",
    "BDBDb",
    "BDBDb",
    "BDBDb",
    "bbbbd",
]
BX, BY = 3, 9
for r in T: assert len(r) == 16, r

def belt(pal, metal):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    colours = {'1': pal[0], '2': pal[1], '3': pal[2], '4': pal[3], '5': pal[4], '6': pal[5],
               'H': pal[6], 's': pal[5]}
    for y, row in enumerate(T):
        for x, ch in enumerate(row):
            if ch in colours:
                img.putpixel((x, y), colours[ch] + (255,))
    m = {'B': metal[2], 'b': metal[1], 'd': metal[0], 'p': metal[1], 'D': pal[1]}
    for dy, row in enumerate(BUCKLE):
        for dx, ch in enumerate(row):
            if ch in m:
                img.putpixel((BX + dx, BY + dy), m[ch] + (255,))
    return img

# outline, dark, mid-dark, mid, light, highlight, hole
LEATHER = [(43, 22, 10), (92, 48, 20), (124, 68, 30), (156, 92, 44), (188, 122, 66), (220, 160, 104), (30, 16, 8)]
RABBIT = [(58, 42, 30), (118, 92, 66), (150, 120, 90), (180, 150, 116), (208, 182, 146), (236, 218, 188), (40, 30, 22)]
GOLD = [(74, 44, 6), (150, 98, 16), (190, 136, 24), (224, 176, 44), (246, 212, 84), (255, 242, 160), (52, 32, 6)]
IRON = [(30, 33, 37), (82, 88, 94), (114, 120, 126), (146, 152, 158), (184, 190, 196), (226, 230, 234), (22, 24, 28)]
BRASS = [(96, 64, 14), (176, 130, 34), (248, 216, 104)]
SILVER = [(84, 88, 94), (156, 162, 168), (240, 244, 246)]

out = sys.argv[1] if len(sys.argv) > 1 else 'minecraft/mods/accessories/src/main/resources/assets/true_accessories/textures/item'
for name, pal, metal in (('leather_belt', LEATHER, BRASS), ('rabbit_hide_belt', RABBIT, SILVER),
                         ('golden_belt', GOLD, SILVER), ('iron_belt', IRON, BRASS)):
    belt(pal, metal).save(f'{out}/{name}.png')
