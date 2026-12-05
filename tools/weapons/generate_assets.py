#!/usr/bin/env python3
"""Writes True Weapons' resources: textures, item models, item model definitions, language files and tags.

Models and textures (owner decision 2026-12-05):
- dagger, katana, tachi, longsword, greatsword: Epic Fight's item models and textures (used and modified with the
  Epic Fight team's written permission; katana = Epic Fight's uchigatana, recoloured per material);
- hammer, club: Basic Weapons by Khazoda (GPL-3.0);
- battle axe: none of both has one, so it is our own sprite, drawn from tools/weapons/shapes.py;
- materials a source does not have (copper, amethyst, ...) are recoloured from its iron texture.
The inventory shows the source's GUI texture where it has one (Epic Fight's *_gui), the hand its held texture.

Run from the repository root with both sources checked out:

    EF_ASSETS=<epicfight checkout>/src/main/resources/assets/epicfight \\
    BW_ASSETS=<basic-weapons checkout>/common/src/main/resources/assets/basicweapons \\
    python3 tools/weapons/generate_assets.py
"""
import colorsys
import json
import math
import os
import shutil
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from shapes import SHAPES, MATERIALS as MATERIAL_COLORS, part_color  # noqa: E402

ROOT = "minecraft/mods/weapons/src/main/resources"
NS = "true_weapons"
EF = os.environ.get("EF_ASSETS")
BW = os.environ.get("BW_ASSETS")

# id, English, German
MATERIALS = [
    ("wooden", "Wooden", "Holz"),
    ("stone", "Stone", "Stein"),
    ("copper", "Copper", "Kupfer"),
    ("iron", "Iron", "Eisen"),
    ("golden", "Golden", "Gold"),
    ("amethyst", "Amethyst", "Amethyst"),
    ("diamond", "Diamond", "Diamant"),
    ("netherite", "Netherite", "Netherit"),
]
# id, English, German, source
TYPES = [
    ("dagger", "Dagger", "Dolch", "ef"),
    ("katana", "Katana", "Katana", "ef_katana"),
    ("tachi", "Tachi", "Tachi", "ef"),
    ("longsword", "Longsword", "Langschwert", "ef"),
    ("greatsword", "Greatsword", "Großschwert", "ef"),
    ("battle_axe", "Battle Axe", "Streitaxt", "own"),
    ("hammer", "Hammer", "Hammer", "bw"),
    ("club", "Club", "Keule", "bw"),
]
EF_MATERIALS = {"wooden", "stone", "iron", "golden", "diamond", "netherite"}
ENCHANTABLE_TAGS = ["sword", "sharp_weapon", "weapon", "fire_aspect", "durability", "vanishing"]

# Vanilla item/handheld hand transforms (Basic Weapons' models use that parent; our battle axe too).
HANDHELD = {
    "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4.0, 0.5], "scale": [0.85, 0.85, 0.85]},
    "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 4.0, 0.5], "scale": [0.85, 0.85, 0.85]},
    "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
}


def scaled(display, factor):
    """Hand transforms with a larger scale (owner: club about 30 %, battle axe 10-20 % larger than handheld)."""
    return {k: {**v, "scale": [round(c * factor, 3) for c in v["scale"]]} for k, v in display.items()}


# Vanilla item/handheld_mace hand transforms (owner: the hammer is as large as the mace).
HANDHELD_MACE = {
    "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4.0, 1], "scale": [1, 1, 1]},
    "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 4.0, 1], "scale": [1, 1, 1]},
    "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [0, 3, 0.8], "scale": [0.9, 0.9, 0.9]},
    "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [0, 3, 0.8], "scale": [0.9, 0.9, 0.9]},
}
HAND_DISPLAY = {
    "hammer": HANDHELD_MACE,
    "club": scaled(HANDHELD_MACE, 1.1),  # mace size (+18 % / +32 %) and a bit more: about 30 % larger
    "battle_axe": scaled(HANDHELD, 1.15),
}


def write(path, data):
    path = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def save_png(image, path):
    path = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    image.save(path)


def lum(c):
    return (0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]) / 255


# --- recolouring ----------------------------------------------------------------------------------------------

def material_mask(iron, other):
    """Pixels that belong to the material: they differ between the iron and another material's texture."""
    w, h = iron.size
    return {(x, y) for y in range(h) for x in range(w)
            if iron.getpixel((x, y))[3] > 0 and iron.getpixel((x, y)) != other.getpixel((x, y))}


def blade_mask(image):
    """For a single texture (uchigatana): light, unsaturated pixels are the blade."""
    out = set()
    w, h = image.size
    for y in range(h):
        for x in range(w):
            r, g, b, a = image.getpixel((x, y))
            if a == 0:
                continue
            _, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            if s < 0.12 and v > 0.3:
                out.add((x, y))
    return out


def ramp_from(image, mask):
    """Colours of the masked pixels sorted by brightness: the material's palette as Epic Fight drew it."""
    return sorted((image.getpixel(p)[:3] for p in mask), key=lum)


def synthetic_ramp(base):
    """A dark-to-light palette around a base colour (for materials no source has)."""
    out = []
    for i in range(24):
        t = i / 23
        f = 0.45 + 0.75 * t
        c = tuple(min(255, round(v * f + (255 - v) * max(0.0, t - 0.8) * 1.5)) for v in base)
        out.append(c)
    return out


def recolor(image, mask, ramp):
    """Every masked pixel takes the ramp colour at the same brightness rank as in the source."""
    out = image.copy()
    pixels = sorted(mask, key=lambda p: lum(image.getpixel(p)))
    lums = sorted({round(lum(image.getpixel(p)), 4) for p in pixels})
    for p in pixels:
        rank = lums.index(round(lum(image.getpixel(p)), 4)) / max(1, len(lums) - 1)
        c = ramp[min(len(ramp) - 1, round(rank * (len(ramp) - 1)))]
        out.putpixel(p, tuple(c) + (image.getpixel(p)[3],))
    return out


# Reference palettes: Epic Fight's longsword in each of its materials, synthetic ones for the others.
def reference_ramps():
    iron = Image.open(f"{EF}/textures/item/iron_longsword.png").convert("RGBA")
    diamond = Image.open(f"{EF}/textures/item/diamond_longsword.png").convert("RGBA")
    mask = material_mask(iron, diamond)
    ramps = {}
    for mat in EF_MATERIALS:
        ramps[mat] = ramp_from(Image.open(f"{EF}/textures/item/{mat}_longsword.png").convert("RGBA"), mask)
    for mat in ("copper", "amethyst"):
        ramps[mat] = synthetic_ramp(MATERIAL_COLORS[mat])
    return ramps


# --- sources --------------------------------------------------------------------------------------------------

def ef_model_display(name):
    model = json.load(open(f"{EF}/models/item/{name}.json"))
    return model["base"]["display"] if "base" in model else model["display"]


def ef_textures(type_id, mat, ramps):
    """(hand texture, gui texture or None) of an Epic Fight weapon in one material."""
    ef_name = type_id

    def load(m, suffix=""):
        path = f"{EF}/textures/item/{m}_{ef_name}{suffix}.png"
        return Image.open(path).convert("RGBA") if os.path.exists(path) else None

    if mat in EF_MATERIALS:
        return load(mat), load(mat, "_gui")
    out = []
    for suffix in ("", "_gui"):
        iron, diamond = load("iron", suffix), load("diamond", suffix)
        if iron is None:
            out.append(None)
            continue
        out.append(recolor(iron, material_mask(iron, diamond), ramps[mat]))
    return tuple(out)


def katana_textures(mat, ramps):
    hand = Image.open(f"{EF}/textures/item/uchigatana.png").convert("RGBA")
    gui = Image.open(f"{EF}/textures/item/uchigatana_gui.png").convert("RGBA")
    if mat == "iron":
        return hand, gui
    return recolor(hand, blade_mask(hand), ramps[mat]), recolor(gui, blade_mask(gui), ramps[mat])


def bw_texture(type_id, mat, ramps):
    def load(m):
        path = f"{BW}/textures/item/{type_id}/{m}_{type_id}.png"
        return Image.open(path).convert("RGBA") if os.path.exists(path) else None

    own = load(mat)
    if own is not None:
        return own
    iron, diamond = load("iron"), load("diamond")
    return recolor(iron, material_mask(iron, diamond), ramps[mat])


def render_icon(type_id, material):
    """Our own 16×16 sprite for weapons no source has (battle axe): the shape seen from the front, diagonal like a
    vanilla sword sprite, with a dark outline."""
    boxes = SHAPES[type_id]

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
        lit = 1.1 if (px + 0.5 - 8) - (8 - py - 0.5) < 0 else 0.95
        icon.putpixel((px, py), tuple(max(0, min(255, round(c * lit))) for c in part_color(part, material)) + (255,))
    for py in range(16):
        for px in range(16):
            if (px, py) in parts:
                continue
            near = [parts[(px + ox, py + oy)] for ox, oy in ((1, 0), (-1, 0), (0, 1), (0, -1)) if (px + ox, py + oy) in parts]
            if near:
                icon.putpixel((px, py), tuple(round(c * 0.38) for c in part_color(near[0], material)) + (255,))
    return icon


# --- output ---------------------------------------------------------------------------------------------------

def model(texture, display=None, parent="minecraft:item/generated"):
    out = {"parent": parent, "textures": {"layer0": texture}}
    if display:
        out["display"] = display
    return out


def model_ref(path):
    return {"type": "minecraft:model", "model": path}


def main():
    if not EF or not BW:
        raise SystemExit("set EF_ASSETS and BW_ASSETS (see the docstring)")
    for folder in ("models/item", "textures/item", "items"):
        shutil.rmtree(os.path.join(ROOT, f"assets/{NS}/{folder}"), ignore_errors=True)
    ramps = reference_ramps()
    ids = []
    en = {"itemGroup.true_weapons": "True Weapons"}
    de = {"itemGroup.true_weapons": "True Weapons"}
    displays = {
        "dagger": ef_model_display("dagger"), "tachi": ef_model_display("tachi"),
        "longsword": ef_model_display("longsword"), "greatsword": ef_model_display("greatsword"),
        "katana": ef_model_display("uchigatana"),
    }
    for type_id, type_en, type_de, source in TYPES:
        for mat_id, mat_en, mat_de in MATERIALS:
            item = f"{mat_id}_{type_id}"
            ids.append(item)
            en[f"item.{NS}.{item}"] = f"{mat_en} {type_en}"
            de[f"item.{NS}.{item}"] = f"{mat_de}-{type_de}"
            hand_tex = f"{NS}:item/{item}"
            gui_tex = None
            if source == "ef":
                hand, gui = ef_textures(type_id, mat_id, ramps)
            elif source == "ef_katana":
                hand, gui = katana_textures(mat_id, ramps)
            elif source == "bw":
                hand, gui = bw_texture(type_id, mat_id, ramps), None
            else:
                hand, gui = render_icon(type_id, mat_id), None
            save_png(hand, f"assets/{NS}/textures/item/{item}.png")
            if gui is not None:
                save_png(gui, f"assets/{NS}/textures/item/{item}_gui.png")
                gui_tex = f"{NS}:item/{item}_gui"
            if source in ("ef", "ef_katana"):
                write(f"assets/{NS}/models/item/{item}.json", model(hand_tex, displays[type_id]))
            else:
                write(f"assets/{NS}/models/item/{item}.json",
                      model(hand_tex, HAND_DISPLAY.get(type_id), "minecraft:item/handheld"))
            if gui_tex:
                # Epic Fight shows a separate small texture in the inventory, item frames and on the ground.
                gui_display = None
                if type_id == "katana":
                    gui_display = {"gui": {"rotation": [0, 0, 0], "translation": [0, 0.5, 0], "scale": [1, 1, 1]}}
                write(f"assets/{NS}/models/item/{item}_gui.json", model(gui_tex, gui_display))
                write(f"assets/{NS}/items/{item}.json", {"model": {
                    "type": "minecraft:select", "property": "minecraft:display_context",
                    "cases": [{"when": ["gui", "fixed", "ground"], "model": model_ref(f"{NS}:item/{item}_gui")}],
                    "fallback": model_ref(f"{NS}:item/{item}")}})
            else:
                write(f"assets/{NS}/items/{item}.json", {"model": model_ref(f"{NS}:item/{item}")})
    write(f"assets/{NS}/lang/en_us.json", en)
    write(f"assets/{NS}/lang/de_de.json", de)
    for tag in ENCHANTABLE_TAGS:
        write(f"data/minecraft/tags/item/enchantable/{tag}.json", {"values": [f"{NS}:{i}" for i in ids]})
    write(f"data/{NS}/tags/item/amethyst_tool_materials.json", {"values": ["minecraft:amethyst_shard"]})
    print(f"wrote resources for {len(ids)} weapons")


if __name__ == "__main__":
    main()
