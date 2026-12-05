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
    # Compact v2 (own design 2026-12-05): rounded body, layered lid with emblem clasp, carry handle, front pocket
    # with flap and two strap buckles, side pockets with flaps, base, shoulder straps. Back side faces +z (player).
    "compact": [
        ((3, 1, 6), (13, 11, 11), "main"),       # body core
        ((4, 1, 5), (12, 11, 6), "main"),        # rounded front panel
        ((4, 0, 6), (12, 1, 11), "strap"),       # base
        ((3, 11, 6), (13, 13, 11), "lid"),       # lid
        ((4, 11, 4), (12, 13, 6), "lid"),        # lid front lip
        ((4, 13, 7), (12, 14, 10), "lid"),       # lid top bevel
        ((6, 14, 8), (7, 15, 9), "strap"),       # handle post
        ((9, 14, 8), (10, 15, 9), "strap"),      # handle post
        ((6, 15, 8), (10, 16, 9), "strap"),      # handle grip
        ((7, 11, 3), (9, 13, 4), "accent"),      # emblem clasp on the lid
        ((4, 2, 4), (12, 7, 5), "main"),         # front pocket
        ((4, 7, 3), (12, 9, 5), "lid"),          # pocket flap
        ((5, 3, 3), (7, 8, 4), "strap"),         # pocket strap
        ((9, 3, 3), (11, 8, 4), "strap"),        # pocket strap
        ((5, 4, 2), (7, 5, 3), "accent"),        # buckle
        ((9, 4, 2), (11, 5, 3), "accent"),       # buckle
        ((2, 2, 7), (3, 7, 10), "main"),         # side pocket
        ((1, 7, 7), (3, 9, 10), "lid"),          # side pocket flap
        ((13, 2, 7), (14, 7, 10), "main"),       # side pocket
        ((13, 7, 7), (15, 9, 10), "lid"),        # side pocket flap
        ((2, 9, 8), (3, 11, 9), "strap"),        # side strap loop
        ((13, 9, 8), (14, 11, 9), "strap"),      # side strap loop
        ((4, 2, 11), (6, 12, 12), "strap"),      # shoulder strap
        ((10, 2, 11), (12, 12, 12), "strap"),    # shoulder strap
        ((4, 12, 10), (6, 13, 12), "strap"),     # shoulder strap top
        ((10, 12, 10), (12, 13, 12), "strap"),   # shoulder strap top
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
}

TIERS = {
    "leather":      {"main": (124, 80, 46),  "dark": (78, 48, 27),  "trim": (196, 176, 136), "metal": (196, 198, 204), "accent": (232, 182, 44), "lid": (98, 60, 34), "strap": (62, 40, 24), "pattern": "grain"},
    "bamboo":       {"main": (150, 168, 64), "dark": (96, 112, 40), "trim": (214, 206, 132), "metal": (196, 198, 204), "accent": (232, 182, 44), "lid": (118, 140, 50), "strap": (84, 70, 40), "pattern": "stripes"},
    "turtle_shell": {"main": (70, 142, 60),  "dark": (44, 92, 40),  "trim": (198, 186, 124), "metal": (196, 198, 204), "accent": (232, 182, 44), "lid": (52, 112, 48), "strap": (82, 64, 40), "pattern": "plates"},
    "diamond":      {"main": (52, 176, 186), "dark": (28, 108, 118), "trim": (124, 80, 46),  "metal": (214, 250, 250), "accent": (120, 236, 228), "lid": (36, 140, 150), "strap": (62, 40, 24), "pattern": "facets"},
    "netherite":    {"main": (68, 60, 64),   "dark": (40, 35, 38),  "trim": (98, 88, 92),    "metal": (124, 112, 118), "accent": (214, 126, 64), "lid": (50, 44, 48), "strap": (30, 26, 28), "pattern": "bricks"},
}

# Which texture sets to build: (texture name, style, tier)
BUILDS = [(f"{tier}_backpack", "compact", tier) for tier in TIERS] + [
    ("preview_vintage", "vintage", "leather"),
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
            c = shade(base, rnd.randint(-4, 4))
            if mat in ("main", "dark", "lid", "strap"):
                p = pal["pattern"] if mat in ("main", "lid") else "grain"
                if p == "stripes" and x % 3 == 0:
                    c = shade(c, -18)
                elif p == "plates" and (x % 4 == 0 or y % 4 == 0):
                    c = shade(c, -22)
                elif p == "facets" and (x + y) % 4 == 0:
                    c = shade(c, 22)
                elif p == "bricks" and (y % 3 == 0 or (x + (y // 3) * 2) % 5 == 0):
                    c = shade(c, -14)
                if mat == "strap" and min(w, h) == 1 and max(w, h) >= 4 and (x + y) % 3 == 1:
                    c = shade(c, -30)  # strap holes
                if (x in (0, w - 1) or y in (0, h - 1)) and w > 2 and h > 2:
                    c = shade(c, -26)
                elif mat in ("main", "lid") and w >= 6 and h >= 5 and (x in (1, w - 2) or y in (1, h - 2)) and (x + y) % 2 == 0:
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
    for size in (64, 128):
        try:
            return _build(name, style, pal, rnd, size)
        except OverflowError:
            continue
    raise SystemExit(f"atlas too small for {name}")


def _build(name, style, pal, rnd, size):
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
                raise OverflowError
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
