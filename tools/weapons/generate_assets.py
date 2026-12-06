#!/usr/bin/env python3
"""Writes True Weapons' resources: textures, item models, item model definitions, language files and tags.

Models and textures (owner decision 2026-12-05):
- dagger, katana, tachi, longsword, greatsword: Epic Fight's item models and textures (used and modified with the
  Epic Fight team's written permission; katana = Epic Fight's uchigatana, recoloured per material);
- hammer, club: Basic Weapons by Khazoda (GPL-3.0);
- battle axe: Simple Battleaxes by CodenameAwesome (used with permission); gold, copper, amethyst and netherite
  recoloured from its iron texture with fixed palettes (netherite = the vanilla netherite axe's colours);
- materials a source does not have (copper, amethyst, ...) are recoloured from its iron texture.
The inventory shows the source's GUI texture where it has one (Epic Fight's *_gui), the hand its held texture.

Run from the repository root with both sources checked out:

    EF_ASSETS=<epicfight checkout>/src/main/resources/assets/epicfight \\
    BW_ASSETS=<basic-weapons checkout>/common/src/main/resources/assets/basicweapons \\
    SBA_ASSETS=<SimpleBattleaxes-1.0.jar extracted>/assets/simplebattleaxes \\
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
from sprites import MATERIALS as MATERIAL_COLORS  # noqa: E402

ROOT = "minecraft/mods/weapons/src/main/resources"
NS = "true_weapons"
EF = os.environ.get("EF_ASSETS")
BW = os.environ.get("BW_ASSETS")
SBA = os.environ.get("SBA_ASSETS")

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
    ("battle_axe", "Battle Axe", "Streitaxt", "sba"),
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


def doubled(display):
    """Hand transforms for the 32×32 canvas of extend_handle: x and y twice as large, depth unchanged."""
    return {k: {**v, "scale": [round(v["scale"][0] * 2, 3), round(v["scale"][1] * 2, 3), v["scale"][2]]}
            for k, v in display.items()}


def shifted(display, units):
    """Moves the item along its handle (towards the head) so the hand holds it further back (owner 2026-12-06: club).

    The model point p ends up at T + R·S·p, so moving the content by v gives T' = T + R·S·v; v runs along the
    sprite's diagonal (1, 1) in model units. Rotation as Minecraft's ItemTransform: rotationXYZ (z first); for the
    left hand ItemTransform mirrors the stored values (x translation, y and z rotation negated).
    """
    out = {}
    for name, t in display.items():
        left = "lefthand" in name
        rx, ry, rz = (math.radians(a) for a in t["rotation"])
        if left:
            ry, rz = -ry, -rz
        x, y, z = units * t["scale"][0], units * t["scale"][1], 0.0
        # rotate around z, then y, then x (v' = Rx·Ry·Rz·v)
        x, y = x * math.cos(rz) - y * math.sin(rz), x * math.sin(rz) + y * math.cos(rz)
        x, z = x * math.cos(ry) + z * math.sin(ry), -x * math.sin(ry) + z * math.cos(ry)
        y, z = y * math.cos(rx) - z * math.sin(rx), y * math.sin(rx) + z * math.cos(rx)
        tr = t["translation"]
        if left:
            x = -x
        out[name] = {**t, "translation": [round(tr[0] + x, 3), round(tr[1] + y, 3), round(tr[2] + z, 3)]}
    return out


# Vanilla item/handheld_mace hand transforms (owner: the hammer is as large as the mace).
HANDHELD_MACE = {
    "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4.0, 1], "scale": [1, 1, 1]},
    "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 4.0, 1], "scale": [1, 1, 1]},
    "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [0, 3, 0.8], "scale": [0.9, 0.9, 0.9]},
    "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [0, 3, 0.8], "scale": [0.9, 0.9, 0.9]},
}
LONG_HANDLE = {"club": 2}  # extra handle pixels (about 15 % of the shaft)
CLUB_GRIP_SHIFT = 3.5  # model units the club moves forward, so the hand sits near the handle end
HAND_DISPLAY = {
    "hammer": HANDHELD_MACE,
    # mace size (+18 % / +32 %) and a bit more: about 30 % larger; 32×32 canvas with a longer handle (doubled)
    "club": doubled(shifted(scaled(HANDHELD_MACE, 1.1), CLUB_GRIP_SHIFT)),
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


# Simple Battleaxes: wooden, stone, iron, diamond 1:1. The others are recoloured from the iron texture, level by
# level (owner 2026-12-05: gold more golden than the mod's yellow, netherite like the vanilla netherite tools).
SBA_OWN = {"wooden", "stone", "iron", "diamond"}
SBA_HEAD = [(68, 68, 68), (150, 150, 150), (193, 193, 193), (216, 216, 216), (255, 255, 255)]
SBA_PALETTES = {
    "golden": [(116, 72, 0), (222, 156, 21), (240, 196, 40), (252, 232, 90), (255, 252, 200)],
    "copper": [(96, 48, 30), (173, 92, 58), (204, 118, 82), (228, 148, 108), (250, 206, 180)],
    "amethyst": [(64, 36, 96), (126, 78, 180), (154, 104, 214), (184, 140, 232), (232, 214, 252)],
    # The vanilla iron axe -> netherite axe colour mapping, head and handle.
    "netherite": [(74, 41, 64), (93, 86, 93), (79, 60, 62), (112, 103, 112), (134, 123, 134)],
}
SBA_NETHERITE_HANDLE = {(40, 30, 11): (35, 16, 18), (73, 54, 21): (47, 33, 34), (104, 78, 30): (96, 52, 50),
                        (137, 103, 39): (115, 69, 67)}


def sba_texture(mat):
    if mat in SBA_OWN:
        return Image.open(f"{SBA}/textures/items/{mat}_battleaxe.png").convert("RGBA")
    iron = Image.open(f"{SBA}/textures/items/iron_battleaxe.png").convert("RGBA")
    head = dict(zip(SBA_HEAD, SBA_PALETTES[mat]))
    out = iron.copy()
    for y in range(iron.height):
        for x in range(iron.width):
            r, g, b, a = iron.getpixel((x, y))
            if a == 0:
                continue
            c = (r, g, b)
            if c in head:
                out.putpixel((x, y), head[c] + (a,))
            elif mat == "netherite" and c in SBA_NETHERITE_HANDLE:
                out.putpixel((x, y), SBA_NETHERITE_HANDLE[c] + (a,))
    return out


def extend_handle(sprite, pixels):
    """Hand texture with a longer handle (owner 2026-12-05: club and battle axe handles about 15 % longer).

    The 16×16 sprite is put in the middle of a 32×32 canvas (the model then shows it at half size, so the hand
    transforms double x and y), and the handle end at the bottom left is moved `pixels` further out; the gap is
    filled with copies of the shaft. The sprite's other pixels stay exactly where they were.
    """
    canvas = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    filled = {(x, y): sprite.getpixel((x, y)) for y in range(16) for x in range(16) if sprite.getpixel((x, y))[3] > 0}
    t_min = min(x - y for x, y in filled)  # position along the shaft (bottom left = smallest)
    end = {p: c for p, c in filled.items() if p[0] - p[1] <= t_min + 2}
    shaft = {p: c for p, c in filled.items() if t_min + 3 <= p[0] - p[1] <= t_min + 4}
    for (x, y), c in filled.items():
        if (x, y) not in end:
            canvas.putpixel((x + 8, y + 8), c)
    for k in range(1, pixels + 1):
        for (x, y), c in shaft.items():
            canvas.putpixel((x + 8 - k, y + 8 + k), c)
    for (x, y), c in end.items():
        canvas.putpixel((x + 8 - pixels, y + 8 + pixels), c)
    return canvas


# --- output ---------------------------------------------------------------------------------------------------

def model(texture, display=None, parent="minecraft:item/generated"):
    out = {"parent": parent, "textures": {"layer0": texture}}
    if display:
        out["display"] = display
    return out


def model_ref(path):
    return {"type": "minecraft:model", "model": path}


# Ranged weapons (W3): placeholders that reuse the vanilla bow/crossbow models, tinted per handle tier, until the
# owner picks texture sources. Longbows use the bow models with larger hand transforms and a 1.5× draw time.
RANGED_TIERS = [  # id prefix, English, German, tint
    ("", "", "", None),
    ("bamboo_", "Bamboo ", "Bambus-", 0xB8CC5A),
    ("blaze_", "Blaze ", "Lohen-", 0xFFB43C),
    ("breeze_", "Breeze ", "Böen-", 0x96C8FF),
]
LONGBOW_SCALE = 1.3


def tinted(model_path, tint):
    out = {"type": "minecraft:model", "model": model_path}
    if tint is not None:
        out["tints"] = [{"type": "minecraft:constant", "value": tint}]
    return out


def bow_definition(prefix, tint, scale):
    def m(name):
        return tinted(f"{prefix}{name}", tint)
    return {"model": {
        "type": "minecraft:condition", "property": "minecraft:using_item",
        "on_false": m("bow"),
        "on_true": {"type": "minecraft:range_dispatch", "property": "minecraft:use_duration", "scale": scale,
                    "entries": [{"threshold": 0.65, "model": m("bow_pulling_1")},
                                {"threshold": 0.9, "model": m("bow_pulling_2")}],
                    "fallback": m("bow_pulling_0")}}}


def crossbow_definition(tint):
    def m(name):
        return tinted(f"minecraft:item/{name}", tint)
    return {"model": {
        "type": "minecraft:select", "property": "minecraft:charge_type",
        "cases": [{"when": "arrow", "model": m("crossbow_arrow")}, {"when": "rocket", "model": m("crossbow_firework")}],
        "fallback": {"type": "minecraft:condition", "property": "minecraft:using_item",
                     "on_false": m("crossbow"),
                     "on_true": {"type": "minecraft:range_dispatch", "property": "minecraft:crossbow/pull",
                                 "entries": [{"threshold": 0.58, "model": m("crossbow_pulling_1")},
                                             {"threshold": 1.0, "model": m("crossbow_pulling_2")}],
                                 "fallback": m("crossbow_pulling_0")}}}}


def ranged(en, de):
    """Writes the ranged weapons; returns (bows incl. longbows, crossbows) item ids."""
    bows, crossbows = [], []
    # Vanilla bow hand transforms, larger for the longbow.
    bow_display = {
        "thirdperson_righthand": {"rotation": [-80, 260, -40], "translation": [-1, -2, 2.5], "scale": [0.9, 0.9, 0.9]},
        "thirdperson_lefthand": {"rotation": [-80, -280, 40], "translation": [-1, -2, 2.5], "scale": [0.9, 0.9, 0.9]},
        "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
        "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    }
    longbow_display = scaled(bow_display, LONGBOW_SCALE)
    for state in ("bow", "bow_pulling_0", "bow_pulling_1", "bow_pulling_2"):
        write(f"assets/{NS}/models/item/longbow/{state}.json",
              {"parent": "minecraft:item/generated", "textures": {"layer0": f"minecraft:item/{state}"},
               "display": longbow_display})
    for prefix, t_en, t_de, tint in RANGED_TIERS:
        if prefix:
            bow = f"{prefix}bow"
            bows.append(bow)
            write(f"assets/{NS}/items/{bow}.json", bow_definition("minecraft:item/", tint, 0.05))
            en[f"item.{NS}.{bow}"] = f"{t_en}Bow"
            de[f"item.{NS}.{bow}"] = f"{t_de}Bogen"
    for prefix, t_en, t_de, tint in RANGED_TIERS:
        longbow = f"{prefix}longbow"
        bows.append(longbow)
        # use_duration is in seconds × scale: the longbow needs 1.5× as long for each pull stage.
        write(f"assets/{NS}/items/{longbow}.json", bow_definition(f"{NS}:item/longbow/", tint, round(0.05 / 1.5, 5)))
        en[f"item.{NS}.{longbow}"] = f"{t_en}Longbow"
        de[f"item.{NS}.{longbow}"] = f"{t_de}Langbogen" if prefix else "Langbogen"
    for prefix, t_en, t_de, tint in RANGED_TIERS:
        if prefix:
            crossbow = f"{prefix}crossbow"
            crossbows.append(crossbow)
            write(f"assets/{NS}/items/{crossbow}.json", crossbow_definition(tint))
            en[f"item.{NS}.{crossbow}"] = f"{t_en}Crossbow"
            de[f"item.{NS}.{crossbow}"] = f"{t_de}Armbrust"
    return bows, crossbows


def main():
    if not EF or not BW or not SBA:
        raise SystemExit("set EF_ASSETS, BW_ASSETS and SBA_ASSETS (see the docstring)")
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
                hand, gui = sba_texture(mat_id), None
            if type_id in LONG_HANDLE:
                # The inventory keeps the 16×16 sprite; the hand gets the longer handle.
                gui = hand
                hand = extend_handle(hand, LONG_HANDLE[type_id])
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
    bows, crossbows = ranged(en, de)
    write(f"assets/{NS}/lang/en_us.json", en)
    write(f"assets/{NS}/lang/de_de.json", de)
    tags = {tag: list(ids) for tag in ENCHANTABLE_TAGS}
    tags["bow"] = bows
    tags["crossbow"] = crossbows
    tags["durability"] = tags["durability"] + bows + crossbows
    tags["vanishing"] = tags["vanishing"] + bows + crossbows
    for tag, values in tags.items():
        write(f"data/minecraft/tags/item/enchantable/{tag}.json", {"values": [f"{NS}:{i}" for i in values]})
    write(f"data/{NS}/tags/item/amethyst_tool_materials.json", {"values": ["minecraft:amethyst_shard"]})
    print(f"wrote resources for {len(ids)} weapons")


if __name__ == "__main__":
    main()
