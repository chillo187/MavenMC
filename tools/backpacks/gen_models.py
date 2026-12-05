#!/usr/bin/env python3
"""Generates the True Backpacks block/item models and textures (own designs, no third-party assets).

Usage: python3 tools/backpacks/gen_models.py  (writes into minecraft/mods/backpacks/src/main/resources)
Each style is a list of boxes in model pixels (0..16). Every face gets its own area in a texture atlas that is
painted procedurally per tier palette, so tiers are recolours of the same shape (owner decision 2026-12-05).
"""
import json, os, random
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "minecraft", "mods", "backpacks", "src", "main", "resources", "assets", "true_backpacks")

# (from, to, material)
STYLES = {
    "compact": [
        ((3, 0, 5), (13, 10, 11), "main"),
        ((3, 10, 4), (13, 13, 11), "main"),
        ((6, 13, 7), (7, 14, 8), "dark"),
        ((9, 13, 7), (10, 14, 8), "dark"),
        ((6, 14, 7), (10, 15, 8), "dark"),
        ((4, 1, 4), (12, 7, 5), "main"),
        ((5, 10, 3), (7, 12, 4), "accent"),
        ((9, 10, 3), (11, 12, 4), "accent"),
        ((2, 1, 6), (3, 7, 10), "dark"),
        ((13, 1, 6), (14, 7, 10), "dark"),
        ((4, 1, 11), (6, 10, 12), "dark"),
        ((10, 1, 11), (12, 10, 12), "dark"),
    ],
    "vintage": [
        ((3, 0, 6), (13, 10, 11), "main"),
        ((2, 10, 7), (14, 13, 10), "trim"),
        ((4, 10, 6), (5, 13, 11), "dark"),
        ((11, 10, 6), (12, 13, 11), "dark"),
        ((3, 5, 5), (13, 10, 6), "main"),
        ((4, 1, 5), (12, 5, 6), "main"),
        ((7, 2, 4), (9, 8, 5), "dark"),
        ((7, 2, 3), (9, 4, 4), "metal"),
        ((2, 1, 7), (3, 9, 8), "dark"),
        ((13, 1, 7), (14, 9, 8), "dark"),
        ((4, 0, 11), (6, 10, 12), "dark"),
        ((10, 0, 11), (12, 10, 12), "dark"),
    ],
    "trekking": [
        ((4, 0, 6), (12, 13, 11), "main"),
        ((4, 13, 5), (12, 15, 11), "dark"),
        ((5, 2, 5), (11, 9, 6), "main"),
        ((4, 10, 5), (12, 11, 6), "dark"),
        ((3, 0, 7), (4, 5, 10), "trim"),
        ((12, 0, 7), (13, 5, 10), "trim"),
        ((7, 12, 4), (9, 14, 5), "metal"),
        ((5, 1, 11), (7, 13, 12), "dark"),
        ((9, 1, 11), (11, 13, 12), "dark"),
    ],
}

TIERS = {
    "leather":      {"main": (124, 80, 46),  "dark": (78, 48, 27),  "trim": (196, 176, 136), "metal": (196, 198, 204), "accent": (232, 182, 44), "pattern": "grain"},
    "bamboo":       {"main": (150, 168, 64), "dark": (96, 112, 40), "trim": (214, 206, 132), "metal": (196, 198, 204), "accent": (232, 182, 44), "pattern": "stripes"},
    "turtle_shell": {"main": (70, 142, 60),  "dark": (44, 92, 40),  "trim": (198, 186, 124), "metal": (196, 198, 204), "accent": (232, 182, 44), "pattern": "plates"},
    "diamond":      {"main": (52, 176, 186), "dark": (28, 108, 118), "trim": (124, 80, 46),  "metal": (214, 250, 250), "accent": (120, 236, 228), "pattern": "facets"},
    "netherite":    {"main": (68, 60, 64),   "dark": (40, 35, 38),  "trim": (98, 88, 92),    "metal": (124, 112, 118), "accent": (214, 126, 64), "pattern": "bricks"},
}

# Which texture sets to build: (texture name, style, tier)
BUILDS = [(f"{tier}_backpack", "compact", tier) for tier in TIERS] + [
    ("preview_vintage", "vintage", "leather"),
    ("preview_trekking", "trekking", "leather"),
]

FACES = ("north", "south", "east", "west", "up", "down")


def face_size(f, t, face):
    dx, dy, dz = t[0] - f[0], t[1] - f[1], t[2] - f[2]
    return {"north": (dx, dy), "south": (dx, dy), "east": (dz, dy), "west": (dz, dy), "up": (dx, dz), "down": (dx, dz)}[face]


def shade(c, d):
    return tuple(max(0, min(255, v + d)) for v in c)


def paint(img, x0, y0, w, h, mat, pal, rnd):
    base = pal[mat]
    for y in range(h):
        for x in range(w):
            c = shade(base, rnd.randint(-7, 7))
            if mat in ("main", "dark"):
                p = pal["pattern"] if mat == "main" else "grain"
                if p == "stripes" and x % 3 == 0:
                    c = shade(c, -18)
                elif p == "plates" and (x % 4 == 0 or y % 4 == 0):
                    c = shade(c, -22)
                elif p == "facets" and (x + y) % 4 == 0:
                    c = shade(c, 22)
                elif p == "bricks" and (y % 3 == 0 or (x + (y // 3) * 2) % 5 == 0):
                    c = shade(c, -14)
                if (x in (0, w - 1) or y in (0, h - 1)) and w > 2 and h > 2:
                    c = shade(c, -26)
                elif mat == "main" and w >= 6 and h >= 5 and (x in (1, w - 2) or y in (1, h - 2)) and (x + y) % 2 == 0:
                    c = shade(base, 30)  # stitching
            elif mat in ("metal", "accent"):
                if x == 0 or y == 0:
                    c = shade(c, 28)
                elif x == w - 1 or y == h - 1:
                    c = shade(c, -40)
            img.putpixel((x0 + x, y0 + y), c + (255,))


def build(name, style, tier):
    pal = TIERS[tier]
    rnd = random.Random(name)
    size = 64
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    cx = cy = 0
    row_h = 0
    elements = []
    for f, t, mat in STYLES[style]:
        faces = {}
        for face in FACES:
            w, h = face_size(f, t, face)
            if cx + w > size:
                cx, cy, row_h = 0, cy + row_h, 0
            if cy + h > size:
                raise SystemExit(f"atlas too small for {name}")
            paint(img, cx, cy, w, h, mat, pal, rnd)
            k = 16 / size
            faces[face] = {"uv": [cx * k, cy * k, (cx + w) * k, (cy + h) * k], "texture": "#0"}
            cx += w
            row_h = max(row_h, h)
        elements.append({"from": list(f), "to": list(t), "faces": faces})
    tex_dir = os.path.join(ROOT, "textures", "block")
    os.makedirs(tex_dir, exist_ok=True)
    img.save(os.path.join(tex_dir, name + ".png"))
    model = {
        "parent": "minecraft:block/block",
        "textures": {"0": f"true_backpacks:block/{name}", "particle": f"true_backpacks:block/{name}"},
        "elements": elements,
    }
    model_dir = os.path.join(ROOT, "models", "block")
    os.makedirs(model_dir, exist_ok=True)
    with open(os.path.join(model_dir, name + ".json"), "w") as fh:
        json.dump(model, fh, indent=2)
        fh.write("\n")
    items_dir = os.path.join(ROOT, "items")
    os.makedirs(items_dir, exist_ok=True)
    with open(os.path.join(items_dir, name + ".json"), "w") as fh:
        json.dump({"model": {"type": "minecraft:model", "model": f"true_backpacks:block/{name}"}}, fh, indent=2)
        fh.write("\n")


if __name__ == "__main__":
    for name, style, tier in BUILDS:
        build(name, style, tier)
    print("generated", len(BUILDS), "models")
