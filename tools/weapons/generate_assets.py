#!/usr/bin/env python3
"""Writes True Weapons' resources: textures, item models, item model definitions, language files and tags.

Models and textures (owner decision 2026-12-05):
- dagger, katana, tachi, longsword, greatsword: Epic Fight's item models and textures (used and modified with the
  Epic Fight team's written permission; katana = Epic Fight's uchigatana, recoloured per material);
- hammer: Basic Weapons by Khazoda (GPL-3.0);
- 3D hammer and vanilla mace in the hands: Awesome 3D Mace by Lupin and luavixen (used with permission);
- battle axe: Simple Battleaxes by CodenameAwesome (used with permission); gold, copper, amethyst and netherite
  recoloured from its iron texture with fixed palettes (netherite = the vanilla netherite axe's colours);
- materials a source does not have (copper, amethyst, ...) are recoloured from its iron texture.
The inventory shows the source's GUI texture where it has one (Epic Fight's *_gui), the hand its held texture.

Run from the repository root with both sources checked out:

    EF_ASSETS=<epicfight checkout>/src/main/resources/assets/epicfight \\
    BW_ASSETS=<basic-weapons checkout>/common/src/main/resources/assets/basicweapons \\
    SBA_ASSETS=<SimpleBattleaxes-1.0.jar extracted>/assets/simplebattleaxes \\
    EB_ASSETS=<extra-bows-fabric jar extracted>/assets/bows E3D_ASSETS=<Extra_Bows_3D.zip extracted>/assets \\
    LB_ASSETS=<Longbow jar extracted>/assets/lb BBP_ASSETS=<Better_Bows.zip extracted>/assets/minecraft \\
    python3 tools/weapons/generate_assets.py
"""
import colorsys
import json
import os
import shutil
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import dummy  # noqa: E402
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
    """Hand transforms with a larger scale (owner: battle axe 10-20 % larger than handheld)."""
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


# --- output ---------------------------------------------------------------------------------------------------

def model(texture, display=None, parent="minecraft:item/generated"):
    out = {"parent": parent, "textures": {"layer0": texture}}
    if display:
        out["display"] = display
    return out


def model_ref(path):
    return {"type": "minecraft:model", "model": path}


# Ranged weapons (W3, owner decisions 2026-12-06):
# - bows and crossbows: Extra Bows (MIT) layer textures and Extra Bows 3D item definitions (composite models, 3D
#   arrow in the hand by Ewan Howell, loaded-ammo overlays incl. multishot); the frames are recoloured per tier:
#   bamboo from iron, blaze from golden, breeze from diamond; blaze and breeze use the "restrung" (red) string;
# - longbows: the Longbow mod's design, wood recoloured per tier, red string for blaze and breeze.
# The 3D arrows on crossbows (single and multishot, every ammo type) come from Ewan Howell's "Better Bows".
EB = os.environ.get("EB_ASSETS")      # extra-bows jar: assets/bows
E3D = os.environ.get("E3D_ASSETS")    # Extra_Bows_3D.zip: assets
MACE3D = os.environ.get("MACE3D_ASSETS")  # mace3d-fabric jar: assets/mace3d
LB = os.environ.get("LB_ASSETS")      # Longbow jar: assets/lb
BBP = os.environ.get("BBP_ASSETS")    # Better_Bows.zip (Ewan Howell): assets/minecraft
RANGED_TIERS = [  # id prefix, English, German, source material, restrung
    ("", "", "", None, False),
    ("bamboo_", "Bamboo ", "Bambus-", "iron", False),
    ("blaze_", "Blaze ", "Lohen-", "golden", True),
    ("breeze_", "Breeze ", "Böen-", "diamond", True),
]
TIER_PALETTES = {
    "bamboo_": [(46, 62, 16), (82, 108, 30), (122, 150, 46), (166, 190, 76), (210, 226, 130)],
    "blaze_": [(110, 40, 0), (186, 84, 8), (236, 142, 18), (255, 196, 52), (255, 238, 140)],
    "breeze_": [(56, 62, 112), (104, 122, 184), (146, 170, 226), (192, 212, 248), (236, 244, 255)],
}
LONGBOW_SCALE = 1.3
RANGED = "item/ranged"


def rank_recolor(image, palette, pixels=None):
    """Recolours pixels (all opaque ones by default) by brightness rank onto a dark-to-light palette."""
    out = image.copy()
    w, h = image.size
    pts = pixels if pixels is not None else [(x, y) for y in range(h) for x in range(w) if image.getpixel((x, y))[3]]
    colours = sorted({image.getpixel(p)[:3] for p in pts}, key=lum)
    for p in pts:
        r, g, b, a = image.getpixel(p)
        rank = colours.index((r, g, b)) / max(1, len(colours) - 1)
        pos = rank * (len(palette) - 1)
        i = min(int(pos), len(palette) - 2)
        t = pos - i
        c = tuple(round(palette[i][k] * (1 - t) + palette[i + 1][k] * t) for k in range(3))
        out.putpixel(p, c + (a,))
    return out


def rewrite(value):
    """Extra Bows / Extra Bows 3D resource ids -> ours."""
    if not isinstance(value, str):
        return value
    if value.startswith("bows:item/"):
        return f"{NS}:{RANGED}/" + value[len("bows:item/"):]
    if value.startswith("better_bows:item/"):
        return f"{NS}:{RANGED}/bb_" + value[len("better_bows:item/"):]
    for prefix in ("minecraft:item/better_bows/", "item/better_bows/"):
        if value.startswith(prefix):
            return f"{NS}:{RANGED}/bbp_" + value[len(prefix):]
    if value == "entity/projectiles/arrow":
        return "minecraft:entity/projectiles/arrow"
    if value in ("entity/projectiles/spectral_arrow", "entity/projectiles/arrow_spectral"):
        return "minecraft:entity/projectiles/arrow_spectral"  # 26.x name
    return value


def copy_better_bows(path, seen=set()):
    """Copies a Better Bows model (and its parents and textures) into our namespace."""
    if path in seen:
        return
    seen.add(path)
    model = json.load(open(f"{BBP}/models/item/better_bows/{path}.json"))
    model.pop("credit", None)
    model.pop("format_version", None)
    if "parent" in model:
        if "better_bows/" in model["parent"]:
            copy_better_bows(model["parent"].split("better_bows/")[1])
        model["parent"] = rewrite(model["parent"])
    textures = {}
    for key, value in model.get("textures", {}).items():
        if not value.startswith("#") and "better_bows/" in value:
            copy_texture(f"{BBP}/textures/item/better_bows/{value.split('better_bows/')[1]}.png",
                         "bbp_" + value.split("better_bows/")[1])
        textures[key] = rewrite(value)
    model["textures"] = textures
    write(f"assets/{NS}/models/{RANGED}/bbp_{path}.json", model)


def rewrite_tree(node, names):
    if isinstance(node, dict):
        out = {}
        for k, v in node.items():
            if k == "model" and isinstance(v, str):
                if "better_bows/" in v and not v.startswith("better_bows:"):
                    copy_better_bows(v.split("better_bows/")[1])
                out[k] = names.get(v, rewrite(v))
            else:
                out[k] = rewrite_tree(v, names)
        return out
    if isinstance(node, list):
        return [rewrite_tree(v, names) for v in node]
    return node


def copy_model(src, name, textures=None):
    model = json.load(open(src))
    model.pop("credit", None)
    model.pop("format_version", None)
    if "parent" in model:
        model["parent"] = rewrite(model["parent"])
    model["textures"] = {k: rewrite(v) for k, v in (textures or model.get("textures", {})).items()}
    if "elements" in model and "particle" not in model["textures"] and model["textures"]:
        model["textures"]["particle"] = next(iter(model["textures"].values()))  # avoids a missing-texture warning
    write(f"assets/{NS}/models/{RANGED}/{name}.json", model)
    return model


def copy_texture(src, name, image=None):
    save_png(image if image is not None else Image.open(src).convert("RGBA"), f"assets/{NS}/textures/{RANGED}/{name}.png")


def vanilla_crossbow(tree):
    """The vanilla crossbow (stick tier) looks like ours in the hands (owner 2026-12-06): the Extra Bows 3D crossbow
    with Better Bows' vanilla-coloured frame and stock, flat string, 3D ammo. The inventory keeps the vanilla look."""

    def hand(node):
        if isinstance(node, dict):
            if node.get("type") in ("select", "minecraft:select") and "display_context" in node.get("property", ""):
                return hand(node["fallback"])
            return {k: hand(v) for k, v in node.items()}
        if isinstance(node, list):
            return [hand(v) for v in node]
        return node

    gui = {"type": "minecraft:select", "property": "minecraft:charge_type",
           "cases": [{"when": "arrow", "model": {"type": "minecraft:model", "model": "minecraft:item/crossbow_arrow"}},
                     {"when": "rocket", "model": {"type": "minecraft:model", "model": "minecraft:item/crossbow_firework"}}],
           "fallback": {"type": "minecraft:condition", "property": "minecraft:using_item",
                        "on_false": {"type": "minecraft:model", "model": "minecraft:item/crossbow"},
                        "on_true": {"type": "minecraft:range_dispatch", "property": "minecraft:crossbow/pull",
                                    "entries": [{"threshold": 0.58, "model": {"type": "minecraft:model",
                                                 "model": "minecraft:item/crossbow_pulling_1"}},
                                                {"threshold": 1.0, "model": {"type": "minecraft:model",
                                                 "model": "minecraft:item/crossbow_pulling_2"}}],
                                    "fallback": {"type": "minecraft:model", "model": "minecraft:item/crossbow_pulling_0"}}}}
    write("assets/minecraft/items/crossbow.json", {"model": {
        "type": "minecraft:select", "property": "minecraft:display_context",
        "cases": [{"when": "gui", "model": gui}], "fallback": hand(tree)}})


def ranged(en, de):
    """Writes the ranged weapons; returns (bows incl. longbows, crossbows) item ids."""
    eb_tex, e3d_models = f"{EB}/textures/item", f"{E3D}/bows/models/item"
    # Shared parts: strings, 2D arrows, crossbow ammo overlays, 3D arrows.
    for state in ("standby", "pulling_0", "pulling_1", "pulling_2"):
        for kind in ("bow", "crossbow"):
            for alt in ("", "_alt"):
                copy_texture(f"{eb_tex}/{kind}{alt}_{state}.png", f"{kind}{alt}_{state}")
                copy_model(f"{e3d_models}/{kind}_string{alt}_{state}.json", f"{kind}_string{alt}_{state}")
        if state != "standby":
            copy_texture(f"{eb_tex}/arrow_{state}.png", f"arrow_{state}")
            copy_model(f"{e3d_models}/arrow_{state}.json", f"arrow_{state}")
            copy_model(f"{E3D}/better_bows/models/item/arrow_{state}.json", f"bb_arrow_{state}",
                       {"arrow": "entity/projectiles/arrow", "particle": "entity/projectiles/arrow"})
    # The 3D arrow uses the vanilla arrow entity texture; item models can only use the items atlas, so the texture
    # is added to it by reference (no file is copied).
    write("assets/minecraft/atlases/items.json",
          {"sources": [{"type": "minecraft:single", "resource": "minecraft:entity/projectiles/arrow"},
                       {"type": "minecraft:single", "resource": "minecraft:entity/projectiles/arrow_spectral"}]})
    # Extra Bows 3D's 3D crossbow ammo (better_bows namespace), and its 2D tipped-arrow tip layer.
    for name in ("crossbow_arrow", "crossbow_firework", "crossbow_spectral_arrow", "crossbow_tipped_arrow"):
        model = copy_model(f"{E3D}/better_bows/models/item/{name}.json", f"bb_{name}")
        for value in model["textures"].values():
            if "bbp_" in value:
                src = value.split("bbp_")[1]
                copy_texture(f"{BBP}/textures/item/better_bows/{src}.png", f"bbp_{src}")
    for ammo in ("arrow", "firework"):
        copy_texture(f"{eb_tex}/crossbow_{ammo}.png", f"crossbow_{ammo}")
    for name in ("crossbow_arrow_multishot", "crossbow_firework_multishot", "crossbow_spectral_arrow",
                 "crossbow_spectral_arrow_multishot", "crossbow_tipped_arrow", "crossbow_tipped_arrow_multishot"):
        copy_texture(f"{E3D}/better_bows/textures/item/{name}.png", f"bb_{name}")
    for name in ("crossbow_arrow", "crossbow_arrow_multishot", "crossbow_firework", "crossbow_firework_multishot",
                 "crossbow_spectral_arrow", "crossbow_spectral_arrow_multishot", "crossbow_tipped_arrow",
                 "crossbow_tipped_arrow_multishot"):
        model = json.load(open(f"{e3d_models}/{name}.json"))
        for value in model["textures"].values():
            if "better_bows/" in value and not value.startswith("better_bows:"):
                src = value.split("better_bows/")[1]
                copy_texture(f"{BBP}/textures/item/better_bows/{src}.png", f"bbp_{src}")
        copy_model(f"{e3d_models}/{name}.json", name)

    bows, crossbows = [], []
    for prefix, t_en, t_de, src, restrung in RANGED_TIERS:
        if not prefix:
            continue
        palette = TIER_PALETTES[prefix]
        tier = prefix.rstrip("_")
        # Bow: frame textures and models of the source material, recoloured.
        for state in ("standby", "pulling"):
            frame = Image.open(f"{eb_tex}/{src}_bow_{state}.png").convert("RGBA")
            copy_texture(None, f"{tier}_bow_{state}", rank_recolor(frame, palette))
            model = copy_model(f"{e3d_models}/{src}_bow_{state}.json", f"{tier}_bow_{state}",
                               {"layer0": f"bows:item/{tier}_bow_{state}"})
            if model.get("parent", "").endswith(f"/{src}_bow_standby"):
                model["parent"] = f"{NS}:{RANGED}/{tier}_bow_standby"
                write(f"assets/{NS}/models/{RANGED}/{tier}_bow_{state}.json", model)
        names = {f"bows:item/{src}_bow_standby": f"{NS}:{RANGED}/{tier}_bow_standby",
                 f"bows:item/{src}_bow_pulling": f"{NS}:{RANGED}/{tier}_bow_pulling"}
        if restrung:
            for state in ("standby", "pulling_0", "pulling_1", "pulling_2"):
                names[f"bows:item/bow_string_{state}"] = f"{NS}:{RANGED}/bow_string_alt_{state}"
        bow = f"{prefix}bow"
        write(f"assets/{NS}/items/{bow}.json", rewrite_tree(json.load(open(f"{E3D}/bows/items/{src}_bow.json")), names))
        bows.append(bow)
        en[f"item.{NS}.{bow}"] = f"{t_en}Bow"
        de[f"item.{NS}.{bow}"] = f"{t_de}Bogen"
        # Crossbow: stock (base) and frame, recoloured.
        for part in ("crossbow_base", "crossbow"):
            image = Image.open(f"{E3D}/bows/textures/item/{src}_{part}.png").convert("RGBA")
            copy_texture(None, f"{tier}_{part}", rank_recolor(image, palette))
            copy_model(f"{e3d_models}/{src}_{part}.json", f"{tier}_{part}", {"layer0": f"bows:item/{tier}_{part}"})
        names = {f"bows:item/{src}_crossbow_base": f"{NS}:{RANGED}/{tier}_crossbow_base",
                 f"bows:item/{src}_crossbow": f"{NS}:{RANGED}/{tier}_crossbow"}
        if restrung:
            for state in ("standby", "pulling_0", "pulling_1", "pulling_2"):
                names[f"bows:item/crossbow_string_{state}"] = f"{NS}:{RANGED}/crossbow_string_alt_{state}"
        crossbow = f"{prefix}crossbow"
        # Extra Bows 3D as designed: crossbow layers with depth, a flat string (owner 2026-12-06: the string is a
        # thin thread), 3D ammo in the hands (Better Bows' arrows), 2D ammo overlays in the inventory.
        tree = rewrite_tree(json.load(open(f"{E3D}/bows/items/{src}_crossbow.json")), names)
        write(f"assets/{NS}/items/{crossbow}.json", tree)
        if src == "iron":
            for part in ("crossbow_base", "crossbow"):
                copy_texture(f"{BBP}/textures/item/better_bows/{part}.png", f"vanilla_{part}")
                copy_model(f"{e3d_models}/{src}_{part}.json", f"vanilla_{part}", {"layer0": f"bows:item/vanilla_{part}"})
            vanilla_crossbow(rewrite_tree(json.load(open(f"{E3D}/bows/items/{src}_crossbow.json")), {
                f"bows:item/{src}_crossbow_base": f"{NS}:{RANGED}/vanilla_crossbow_base",
                f"bows:item/{src}_crossbow": f"{NS}:{RANGED}/vanilla_crossbow"})["model"])
        crossbows.append(crossbow)
        en[f"item.{NS}.{crossbow}"] = f"{t_en}Crossbow"
        de[f"item.{NS}.{crossbow}"] = f"{t_de}Armbrust"

    # Longbows: the Longbow mod's four textures; wood recoloured per tier, red string for blaze and breeze. In the
    # hands the drawn 2D arrow is removed and the 3D arrow (as on the bows) is shown instead (owner 2026-12-06);
    # larger than a bow in third person, vanilla bow size in first person (it filled the screen at 1.3×).
    # Extra Bows 3D: the frame has depth, the string is flat (its z scale is 0) – the longbow gets the same split.
    bow_display = json.load(open(f"{e3d_models}/iron_bow_standby.json"))["display"]
    string_display = json.load(open(f"{e3d_models}/bow_string_standby.json"))["display"]
    arrow_model = json.load(open(f"{E3D}/better_bows/models/item/arrow_pulling_0.json"))

    def longbow_scale(display):
        return {k: {**v, "scale": [round(c * (LONGBOW_SCALE if "thirdperson" in k else 1.0), 3) for c in v["scale"]]}
                for k, v in display.items() if "person" in k}

    longbow_display = longbow_scale(bow_display)
    longbow_string_display = longbow_scale(string_display)
    vanilla_arrow = Image.open(f"{eb_tex}/arrow_pulling_0.png").convert("RGBA")
    arrow_pixels = [(x, y) for y in range(16) for x in range(16) if vanilla_arrow.getpixel((x, y))[3]]

    def find_arrow(image):
        """The Longbow mod draws the vanilla arrow sprite, shifted: returns (dx, dy) and the arrow's pixels."""
        best = max(((sum(1 for x, y in arrow_pixels if 0 <= x + dx < 16 and 0 <= y + dy < 16
                         and image.getpixel((x + dx, y + dy)) == vanilla_arrow.getpixel((x, y))), dx, dy)
                    for dx in range(-4, 5) for dy in range(-4, 5)))
        _, dx, dy = best
        return dx, dy, [(x + dx, y + dy) for x, y in arrow_pixels if 0 <= x + dx < 16 and 0 <= y + dy < 16
                        and image.getpixel((x + dx, y + dy)) == vanilla_arrow.getpixel((x, y))]

    # One 3D arrow per pull state: Extra Bows 3D's arrow for the vanilla arrow sprite, moved like the Longbow mod's.
    arrow_shift = {}
    for state in ("pulling_0", "pulling_1", "pulling_2"):
        dx, dy, _ = find_arrow(Image.open(f"{LB}/textures/item/longbow_{state}.png").convert("RGBA"))
        arrow_shift[state] = (dx, dy)
        model = json.loads(json.dumps(arrow_model))
        model.pop("credit", None)
        model.pop("format_version", None)
        model["textures"] = {"arrow": "minecraft:entity/projectiles/arrow", "particle": "minecraft:entity/projectiles/arrow"}
        for element in model["elements"]:
            for key in ("from", "to"):
                element[key] = [element[key][0] + dx, element[key][1] - dy, element[key][2]]
            if "rotation" in element:
                o = element["rotation"]["origin"]
                element["rotation"]["origin"] = [o[0] + dx, o[1] - dy, o[2]]
        model["display"] = {**model.get("display", {}), **longbow_scale(model.get("display", {}))}
        write(f"assets/{NS}/models/{RANGED}/longbow_arrow_{state}.json", model)

    def fill_arrow_gaps(image, arrow):
        """Where the drawn arrow crosses the bow, the bow (wood, grip, string) continues on both sides: those arrow
        pixels get the nearer bow pixel's colour, so the bow has no gap once the 2D arrow is removed."""
        filled = image.copy()
        gaps = {}
        for x, y in arrow:
            best = None
            for dx, dy in ((1, 0), (0, 1), (1, -1), (1, 1)):
                ends = []
                for sign in (1, -1):
                    for step in range(1, 4):
                        px, py = x + sign * step * dx, y + sign * step * dy
                        if not (0 <= px < 16 and 0 <= py < 16):
                            break
                        if (px, py) not in arrow:
                            if image.getpixel((px, py))[3]:
                                ends.append((step, (px, py)))
                            break
                if len(ends) == 2:
                    near = min(ends)
                    if best is None or near[0] < best[0]:
                        best = near
            if best:
                gaps[(x, y)] = image.getpixel(best[1])
        for pixel, colour in gaps.items():
            filled.putpixel(pixel, colour)
        return filled, arrow - gaps.keys()

    alt = Image.open(f"{eb_tex}/bow_alt_standby.png").convert("RGBA")
    base = Image.open(f"{eb_tex}/bow_standby.png").convert("RGBA")
    red = sorted({alt.getpixel((x, y))[:3] for y in range(16) for x in range(16)
                  if alt.getpixel((x, y))[3] and alt.getpixel((x, y)) != base.getpixel((x, y))}, key=lum)
    red_set = set(red)

    def is_red(r, g, b):
        return (r, g, b) in red_set

    for prefix, t_en, t_de, src, restrung in RANGED_TIERS:
        tier = prefix.rstrip("_") or "wooden"
        states = {}
        for state, file in (("standby", "longbow"), ("pulling_0", "longbow_pulling_0"),
                            ("pulling_1", "longbow_pulling_1"), ("pulling_2", "longbow_pulling_2")):
            image = Image.open(f"{LB}/textures/item/{file}.png").convert("RGBA")
            arrow = set(find_arrow(image)[2]) if state != "standby" else set()
            if prefix:
                wood, string = [], []
                for y in range(16):
                    for x in range(16):
                        r, g, b, a = image.getpixel((x, y))
                        if not a or (x, y) in arrow:
                            continue  # the drawn arrow keeps its colours
                        h, sat, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
                        if sat < 0.1:
                            string.append((x, y))  # grey string
                        elif 0.08 < h < 0.14 and sat > 0.25:  # wood (the red-brown grip wrap stays)
                            wood.append((x, y))
                image = rank_recolor(image, TIER_PALETTES[prefix], wood)
                if restrung and string:
                    image = rank_recolor(image, list(red), string)
            name = f"{tier}_longbow_{state}"
            copy_texture(None, name, image)  # inventory: the original sprite with its 2D arrow
            write(f"assets/{NS}/models/{RANGED}/{name}.json", {"parent": "minecraft:item/generated",
                  "textures": {"layer0": f"{NS}:{RANGED}/{name}"}, "display": longbow_display})
            gui = {"type": "minecraft:model", "model": f"{NS}:{RANGED}/{name}"}
            # Hands: frame with depth, flat string, 3D arrow; the bow is closed where the 2D arrow crossed it.
            hand_image, arrow_only = fill_arrow_gaps(image, arrow) if arrow else (image, set())
            frame_image, string_image = hand_image.copy(), Image.new("RGBA", (16, 16), (0, 0, 0, 0))
            for y in range(16):
                for x in range(16):
                    r, g, b, a = hand_image.getpixel((x, y))
                    if not a:
                        continue
                    if (x, y) in arrow_only:
                        frame_image.putpixel((x, y), (0, 0, 0, 0))
                    elif colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)[1] < 0.1 or (restrung and is_red(r, g, b)):
                        string_image.putpixel((x, y), (r, g, b, a))
                        frame_image.putpixel((x, y), (0, 0, 0, 0))
            parts = []
            for part, part_image, display in (("frame", frame_image, longbow_display),
                                              ("string", string_image, longbow_string_display)):
                copy_texture(None, f"{name}_{part}", part_image)
                write(f"assets/{NS}/models/{RANGED}/{name}_{part}.json", {"parent": "minecraft:item/generated",
                      "textures": {"layer0": f"{NS}:{RANGED}/{name}_{part}"}, "display": display})
                parts.append({"type": "minecraft:model", "model": f"{NS}:{RANGED}/{name}_{part}"})
            if arrow:
                parts.append({"type": "minecraft:model", "model": f"{NS}:{RANGED}/longbow_arrow_{state}"})
            states[state] = {"type": "minecraft:select", "property": "minecraft:display_context",
                             "cases": [{"when": "gui", "model": gui}],
                             "fallback": {"type": "minecraft:composite", "models": parts}}
        longbow = f"{prefix}longbow"
        # use_duration in seconds × scale: the longbow needs 2.25× as long (Longbow mod thresholds 0.45 / 0.9).
        write(f"assets/{NS}/items/{longbow}.json", {"model": {
            "type": "minecraft:condition", "property": "minecraft:using_item", "on_false": states["standby"],
            "on_true": {"type": "minecraft:range_dispatch", "property": "minecraft:use_duration",
                        "scale": round(0.05 / 2.25, 5),
                        "entries": [{"threshold": 0.45, "model": states["pulling_1"]},
                                    {"threshold": 0.9, "model": states["pulling_2"]}],
                        "fallback": states["pulling_0"]}}})
        bows.append(longbow)
        en[f"item.{NS}.{longbow}"] = f"{t_en}Longbow"
        de[f"item.{NS}.{longbow}"] = f"{t_de}Langbogen" if prefix else "Langbogen"
    return bows, crossbows


# Awesome 3D Mace by Lupin and luavixen (used with permission, owner 2026-12-07): the vanilla mace gets its 3D model
# in the hands; the hammer gets the same build – the mace's handle with the hammer sprite's colours (Basic Weapons'
# hammer has the vanilla mace's handle pixels) and a thick 3D head, the heavy-core texture in the material's colours.
IN_HAND = ["firstperson_lefthand", "firstperson_righthand", "thirdperson_lefthand", "thirdperson_righthand"]
HAMMER_HEAD = {"from": [3.5, 10, 5], "to": [12.5, 16, 11]}  # 9 long across the handle, 6 high, 6 deep
# Owner 2026-12-07: the 3D mace and hammer were far too large next to the player – the head at 75 % of the mod's
# size (owner: "perfect"), the handle 20 % longer than that (90 % of the mod's). The whole model is drawn at 90 %;
# the head elements are shrunk back to 75 % around the point where they sit on the handle, and the display
# translation grows with the scale, so the hand keeps holding the same point of the (longer) handle.
HEAD_SCALE = 0.75
HANDLE_SCALE = 0.75 * 1.2
HEAD_BASE = (8.0, 10.0, 8.0)  # where the head sits on the handle (model units)


def in_hand_display(display):
    out = {}
    for k, v in display.items():
        if k in IN_HAND:
            v = {**v, "scale": [round(c * HANDLE_SCALE, 3) for c in v.get("scale", [1, 1, 1])],
                 "translation": [round(c * HANDLE_SCALE / HEAD_SCALE, 3) for c in v.get("translation", [0, 0, 0])]}
        out[k] = v
    return out


def head_element(element):
    """Shrinks a head element (head block or the mace's spike) so it keeps the head size at the larger model scale."""
    f = HEAD_SCALE / HANDLE_SCALE
    at = lambda p: [round(HEAD_BASE[i] + (p[i] - HEAD_BASE[i]) * f, 4) for i in range(3)]  # noqa: E731
    out = {**element, "from": at(element["from"]), "to": at(element["to"])}
    if "rotation" in element:
        out["rotation"] = {**element["rotation"], "origin": at(element["rotation"]["origin"])}
    return out


def is_head(element):
    return element["from"][1] >= 10 and not (element["to"][1] <= 11.01)


def mace3d_model():
    return json.load(open(f"{MACE3D}/models/item/mace_in_hand.json"))


def mace_3d():
    for name in ("mace_model_mesh", "mace_model_heavy_core"):
        save_png(Image.open(f"{MACE3D}/textures/item/{name}.png").convert("RGBA"), f"assets/{NS}/textures/item/{name}.png")
    data = mace3d_model()
    data["display"] = in_hand_display(data["display"])
    data["elements"] = [head_element(e) if is_head(e) else e for e in data["elements"]]
    data["textures"] = {"0": f"{NS}:item/mace_model_mesh", "1": f"{NS}:item/mace_model_heavy_core",
                        "particle": f"{NS}:item/mace_model_mesh"}
    write(f"assets/{NS}/models/item/mace_in_hand.json", data)
    write("assets/minecraft/items/mace.json", {"model": {
        "type": "minecraft:select", "property": "minecraft:display_context",
        "cases": [{"when": IN_HAND, "model": model_ref(f"{NS}:item/mace_in_hand")}],
        "fallback": model_ref("minecraft:item/mace")}})


def hammer_3d(mat, sprite):
    """3D hammer for the hands from the hammer sprite (handle) and a recoloured heavy-core head texture."""
    core = Image.open(f"{MACE3D}/textures/item/mace_model_heavy_core.png").convert("RGBA")
    handle = {sprite.getpixel((x, y))[:3] for y in range(11, 16) for x in range(16) if sprite.getpixel((x, y))[3]}
    head = {sprite.getpixel((x, y))[:3] for y in range(9) for x in range(16) if sprite.getpixel((x, y))[3]}
    head = sorted(head - handle or head, key=lum)  # the handle runs into the head: keep only the head's colours
    shades = sorted({core.getpixel((x, y))[:3] for y in range(16) for x in range(16) if core.getpixel((x, y))[3]},
                    key=lum)
    recoloured = Image.new("RGBA", core.size, (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            r, g, b, a = core.getpixel((x, y))
            if a:
                rank = shades.index((r, g, b)) / max(1, len(shades) - 1)
                recoloured.putpixel((x, y), head[round(rank * (len(head) - 1))] + (a,))
    save_png(recoloured, f"assets/{NS}/textures/item/{mat}_hammer_head.png")
    data = mace3d_model()
    data["display"] = in_hand_display(data["display"])
    data.pop("groups", None)
    data["textures"] = {"0": f"{NS}:item/{mat}_hammer", "1": f"{NS}:item/{mat}_hammer_head",
                        "particle": f"{NS}:item/{mat}_hammer"}
    handle = [e for e in data["elements"] if all(f["texture"] == "#0" for f in e["faces"].values())
              and e["from"][1] < 17]  # without the mace's top spike
    side, face = [0, 8, 8, 16], [8, 0, 16, 8]
    data["elements"] = [head_element({**HAMMER_HEAD, "faces": {
        "north": {"uv": side, "texture": "#1"}, "south": {"uv": side, "texture": "#1"},
        "up": {"uv": side, "texture": "#1"}, "down": {"uv": side, "texture": "#1"},
        "east": {"uv": face, "texture": "#1"}, "west": {"uv": face, "texture": "#1"}}})] + handle
    write(f"assets/{NS}/models/item/{mat}_hammer_in_hand.json", data)


def training_dummy(en, de):
    """Training dummy (owner 2026-12-06): own look from tools/weapons/dummy.py, creative tab only, no recipe."""
    save_png(dummy.entity_texture(), f"assets/{NS}/textures/entity/training_dummy.png")
    save_png(dummy.item_texture(), f"assets/{NS}/textures/item/training_dummy.png")
    write(f"assets/{NS}/models/item/training_dummy.json", model(f"{NS}:item/training_dummy"))
    write(f"assets/{NS}/items/training_dummy.json", {"model": model_ref(f"{NS}:item/training_dummy")})
    en[f"item.{NS}.training_dummy"] = "Training Dummy"
    de[f"item.{NS}.training_dummy"] = "Trainingspuppe"
    en[f"entity.{NS}.training_dummy"] = "Training Dummy"
    de[f"entity.{NS}.training_dummy"] = "Trainingspuppe"
    en[f"entity.{NS}.training_dummy.dps"] = "DPS %s"
    de[f"entity.{NS}.training_dummy.dps"] = "DPS %s"


def main():
    if not all((EF, BW, SBA, EB, E3D, LB, BBP, MACE3D)):
        raise SystemExit("set EF_ASSETS, BW_ASSETS, SBA_ASSETS, EB_ASSETS, E3D_ASSETS, LB_ASSETS, BBP_ASSETS and "
                         "MACE3D_ASSETS")
    for folder in ("models/item", "textures/item", "items"):
        shutil.rmtree(os.path.join(ROOT, f"assets/{NS}/{folder}"), ignore_errors=True)
    ramps = reference_ramps()
    ids = []
    en = {"itemGroup.true_weapons": "True Weapons", "subtitles.true_weapons.hitmarker": "Projectile hits"}
    de = {"itemGroup.true_weapons": "True Weapons", "subtitles.true_weapons.hitmarker": "Geschoss trifft"}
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
            elif type_id == "hammer":
                # In the hands: 3D hammer built like Awesome 3D Mace (owner 2026-12-07); inventory, frame and ground
                # keep the flat sprite.
                hammer_3d(mat_id, hand)
                write(f"assets/{NS}/items/{item}.json", {"model": {
                    "type": "minecraft:select", "property": "minecraft:display_context",
                    "cases": [{"when": IN_HAND, "model": model_ref(f"{NS}:item/{item}_in_hand")}],
                    "fallback": model_ref(f"{NS}:item/{item}")}})
            else:
                write(f"assets/{NS}/items/{item}.json", {"model": model_ref(f"{NS}:item/{item}")})
    mace_3d()
    bows, crossbows = ranged(en, de)
    training_dummy(en, de)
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
