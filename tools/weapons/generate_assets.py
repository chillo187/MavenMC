#!/usr/bin/env python3
"""Writes True Weapons' data-driven resources: item model definitions, models, language files and tags.

The weapon list (types x materials) must match WeaponKind and WeaponMaterial in the Java code; the game test
checks that every registered item has its model and names. Run from the repository root:

    python3 tools/weapons/generate_assets.py

W2: every weapon has an own 3D model (shapes.py) with a pixel texture painted per material, and a flat
inventory icon rendered from the same shape (spec section 5: flat in the inventory, 3D in the hand). The hand
transforms are True Combat's test-weapon transforms plus -45° around z, so the upright model lies like a vanilla
sword sprite and hit boxes and trails keep matching.
"""
import json
import math
import os
import random
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from shapes import SHAPES, part_color  # noqa: E402

ROOT = "minecraft/mods/weapons/src/main/resources"
NS = "true_weapons"
COMBAT_TEST_MODELS = "minecraft/mods/combat/src/main/resources/assets/true_combat/models/item/test"

# id, English, German, placeholder texture prefix (vanilla item/<prefix>_<suffix>)
MATERIALS = [
    ("wooden", "Wooden", "Holz", "wooden"),
    ("stone", "Stone", "Stein", "stone"),
    ("copper", "Copper", "Kupfer", "copper"),
    ("iron", "Iron", "Eisen", "iron"),
    ("golden", "Golden", "Gold", "golden"),
    ("amethyst", "Amethyst", "Amethyst", "diamond"),
    ("diamond", "Diamond", "Diamant", "diamond"),
    ("netherite", "Netherite", "Netherit", "netherite"),
]
# id, English, German, placeholder (unused since W2), test model whose display is reused
TYPES = [
    ("dagger", "Dagger", "Dolch", "sword", "dagger"),
    ("katana", "Katana", "Katana", "sword", "katana"),
    ("tachi", "Tachi", "Tachi", "sword", "tachi"),
    ("longsword", "Longsword", "Langschwert", "sword", "longsword"),
    ("greatsword", "Greatsword", "Großschwert", "sword", "greatsword"),
    ("battle_axe", "Battle Axe", "Streitaxt", "axe", None),
    ("hammer", "Hammer", "Hammer", "minecraft:item/mace", None),
    ("club", "Club", "Keule", "shovel", None),
]
ENCHANTABLE_TAGS = ["sword", "sharp_weapon", "weapon", "fire_aspect", "durability", "vanishing"]


def save_png(image, path):
    path = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    image.save(path)


def write(path, data):
    path = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


# Vanilla "item/handheld" hand transforms (used where True Combat has no test weapon).
HANDHELD = {
    "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4.0, 0.5], "scale": [0.85, 0.85, 0.85]},
    "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 4.0, 0.5], "scale": [0.85, 0.85, 0.85]},
    "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
}
OTHER_DISPLAY = {
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "head": {"rotation": [0, 180, 0], "translation": [0, 13, 7], "scale": [1, 1, 1]},
    "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
    "gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.625, 0.625, 0.625]},
}
FACES = {  # face: (texture width axis, height axis, shade)
    "north": ("x", "y", 0.92), "south": ("x", "y", 1.0), "east": ("z", "y", 0.82), "west": ("z", "y", 0.82),
    "up": ("x", "z", 1.12), "down": ("x", "z", 0.6),
}
ATLAS = 64  # texture size in pixels; one model unit = one pixel


def display_for(test_model):
    """Hand transforms of the test weapon (or vanilla handheld) with -45° around z (rotationXYZ applies z first)."""
    hands = HANDHELD
    if test_model:
        hands = json.load(open(os.path.join(COMBAT_TEST_MODELS, test_model + ".json")))["display"]
    out = {}
    for name, t in list(hands.items()) + list(OTHER_DISPLAY.items()):
        if name == "gui":
            continue  # the inventory shows the flat icon
        rot = list(t.get("rotation", [0, 0, 0]))
        rot[2] = rot[2] - 45
        out[name] = {"rotation": rot, "translation": t.get("translation", [0, 0, 0]), "scale": t.get("scale", [1, 1, 1])}
    return out


def paint(color, w, h, shade, rng):
    """One face: base colour, face shade, a little pixel noise and a darker rim, like vanilla textures."""
    pixels = []
    for y in range(h):
        row = []
        for x in range(w):
            f = shade * (1 + rng.uniform(-0.06, 0.06))
            if w > 2 and h > 2 and (x in (0, w - 1) or y in (0, h - 1)):
                f *= 0.86
            row.append(tuple(max(0, min(255, round(c * f))) for c in color) + (255,))
        pixels.append(row)
    return pixels


def build_model(type_id, material):
    """Model elements with per-face UVs packed into one ATLAS×ATLAS texture (box UV, one pixel per unit)."""
    rng = random.Random(f"{type_id}/{material}")
    image = Image.new("RGBA", (ATLAS, ATLAS), (0, 0, 0, 0))
    cursor_x, cursor_y, row_h = 0, 0, 0
    elements = []
    for x0, y0, z0, x1, y1, z1, part in SHAPES[type_id]:
        size = {"x": x1 - x0, "y": y1 - y0, "z": z1 - z0}
        faces = {}
        for face, (u_axis, v_axis, shade) in FACES.items():
            w, h = max(1, math.ceil(size[u_axis])), max(1, math.ceil(size[v_axis]))
            if cursor_x + w > ATLAS:
                cursor_x, cursor_y, row_h = 0, cursor_y + row_h, 0
            if cursor_y + h > ATLAS:
                raise SystemExit(f"atlas full for {type_id}")
            pixels = paint(part_color(part, material), w, h, shade, rng)
            for py, row in enumerate(pixels):
                for px, c in enumerate(row):
                    image.putpixel((cursor_x + px, cursor_y + py), c)
            k = 16 / ATLAS
            faces[face] = {"uv": [cursor_x * k, cursor_y * k, (cursor_x + w) * k, (cursor_y + h) * k], "texture": "#0"}
            cursor_x += w
            row_h = max(row_h, h)
        elements.append({"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": faces})
    return elements, image


def render_icon(type_id, material):
    """Flat 16×16 inventory icon: the model seen from the front, laid diagonally like a vanilla sword sprite, with a
    dark outline around it."""
    boxes = SHAPES[type_id]
    # model -> icon: rotate by -45° around (8, 8), so upright becomes bottom-left -> top-right
    def to_icon(x, y):
        return ((x - 8) + (y - 8)) / math.sqrt(2), ((y - 8) - (x - 8)) / math.sqrt(2)

    points = [to_icon(x, y) for b in boxes for x in (b[0], b[3]) for y in (b[1], b[4])]
    min_x, max_x = min(p[0] for p in points), max(p[0] for p in points)
    min_y, max_y = min(p[1] for p in points), max(p[1] for p in points)
    scale = 15.0 / max(max_x - min_x, max_y - min_y)
    cx, cy = (min_x + max_x) / 2, (min_y + max_y) / 2

    def sample(px, py):
        ix = (px - 8) / scale + cx
        iy = (8 - py) / scale + cy
        mx, my = 8 + (ix - iy) / math.sqrt(2), 8 + (ix + iy) / math.sqrt(2)
        best = None
        for x0, y0, z0, x1, y1, z1, part in boxes:
            if x0 <= mx <= x1 and y0 <= my <= y1 and (best is None or z1 > best[0]):
                best = (z1, part)
        return best[1] if best else None

    icon = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    parts = {}
    for py in range(16):
        for px in range(16):
            part = sample(px + 0.5, py + 0.5)
            if part:
                parts[(px, py)] = part
    for (px, py), part in parts.items():
        color = part_color(part, material)
        # light from the top left, like vanilla sprites
        lit = 1.1 if (px + 0.5 - 8) - (8 - py - 0.5) < 0 else 0.95
        icon.putpixel((px, py), tuple(max(0, min(255, round(c * lit))) for c in color) + (255,))
    for py in range(16):
        for px in range(16):
            if (px, py) in parts:
                continue
            near = [parts[(px + ox, py + oy)] for ox, oy in ((1, 0), (-1, 0), (0, 1), (0, -1)) if (px + ox, py + oy) in parts]
            if near:
                color = part_color(near[0], material)
                icon.putpixel((px, py), tuple(round(c * 0.38) for c in color) + (255,))
    return icon


def main():
    ids = []
    en = {"itemGroup.true_weapons": "True Weapons"}
    de = {"itemGroup.true_weapons": "True Weapons"}
    for type_id, type_en, type_de, placeholder, test_model in TYPES:
        display = display_for(test_model)
        for mat_id, mat_en, mat_de, mat_tex in MATERIALS:
            item = f"{mat_id}_{type_id}"
            ids.append(item)
            elements, atlas = build_model(type_id, mat_id)
            save_png(atlas, f"assets/{NS}/textures/item/model/{item}.png")
            save_png(render_icon(type_id, mat_id), f"assets/{NS}/textures/item/{item}.png")
            texture = f"{NS}:item/model/{item}"
            write(f"assets/{NS}/models/item/{item}_3d.json", {
                "textures": {"0": texture, "particle": texture}, "elements": elements, "display": display})
            write(f"assets/{NS}/models/item/{item}.json",
                  {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{item}"}})
            write(f"assets/{NS}/items/{item}.json", {"model": {
                "type": "minecraft:select", "property": "minecraft:display_context",
                "cases": [{"when": "gui", "model": {"type": "minecraft:model", "model": f"{NS}:item/{item}"}}],
                "fallback": {"type": "minecraft:model", "model": f"{NS}:item/{item}_3d"}}})
            en[f"item.{NS}.{item}"] = f"{mat_en} {type_en}"
            de[f"item.{NS}.{item}"] = f"{mat_de}-{type_de}"
    write(f"assets/{NS}/lang/en_us.json", en)
    write(f"assets/{NS}/lang/de_de.json", de)
    for tag in ENCHANTABLE_TAGS:
        write(f"data/minecraft/tags/item/enchantable/{tag}.json", {"values": [f"{NS}:{i}" for i in ids]})
    write(f"data/{NS}/tags/item/amethyst_tool_materials.json", {"values": ["minecraft:amethyst_shard"]})
    print(f"wrote resources for {len(ids)} weapons")


if __name__ == "__main__":
    main()
