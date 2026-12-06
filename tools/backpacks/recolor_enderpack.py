#!/usr/bin/env python3
"""Builds the five True Backpacks tiers from the EnderPack model by Lupin.

The EnderPack model and texture (tools/backpacks/enderpack/) are used, recoloured and modified with the author's
written permission (2026-12-05; credit: Lupin, EnderPack https://modrinth.com/mod/enderpack). They are NOT free
for others to reuse.

Recolour: every body pixel keeps its brightness rank but takes the tier's colour ramp; bright, saturated pixels
(clasps, eyes) take the tier's accent ramp. Owner decisions 2026-12-05: leather stays a recolour; bamboo uses the
vanilla bamboo block (stripes); turtle shell uses the shell of the vanilla turtle texture (added to the block atlas by
assets/minecraft/atlases/blocks.json); diamond is made of the vanilla diamond block, darkened by an item tint; netherite keeps its recolour with more
contrast and netherite-block fittings. Vanilla textures are only referenced by id, never copied.
Usage: python3 tools/backpacks/recolor_enderpack.py
"""
import colorsys, copy, json, os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "..", "minecraft", "mods", "backpacks", "src", "main", "resources", "assets", "true_backpacks")

# dark -> light
TIERS = {
    "leather":      {"body": [(46, 26, 14), (74, 44, 24), (104, 66, 38), (136, 92, 56), (172, 126, 80)], "accent": [(150, 110, 30), (236, 196, 64)]},
    "bamboo":       {"body": [(46, 58, 18), (74, 92, 30), (106, 128, 46), (142, 164, 68), (186, 200, 108)], "accent": [(150, 110, 30), (236, 196, 64)]},
    "turtle_shell": {"body": [(20, 48, 24), (32, 74, 36), (50, 106, 48), (76, 140, 64), (128, 178, 98)], "accent": [(170, 150, 80), (240, 228, 150)]},
    "diamond":      {"body": [(12, 56, 62), (22, 90, 98), (38, 136, 144), (76, 190, 196), (156, 236, 232)], "accent": [(150, 230, 226), (230, 255, 252)]},
    "netherite":    {"body": [(24, 20, 23), (42, 36, 40), (64, 56, 60), (92, 82, 86), (130, 118, 122)], "accent": [(166, 98, 52), (238, 160, 96)]},
}
TIERS["diamond"]["accent"] = [(200, 240, 255), (255, 255, 255)]

# Element roles in the EnderPack model (index -> role): main body parts, fittings (handle, pocket straps), eyes.
DETAIL = {1, 2, 4, 10, 11}
EYES = {6, 7}
# Per tier: texture for "body" and "detail" faces (None = the recoloured atlas).
FACE_TEXTURES = {
    "leather": (None, None),
    "bamboo": ("minecraft:block/bamboo_block", "minecraft:block/stripped_bamboo_block"),
    "turtle_shell": ("minecraft:entity/turtle/turtle", None),
    "diamond": ("minecraft:block/diamond_block", "minecraft:block/diamond_block"),
    "netherite": (None, "minecraft:block/netherite_block"),
}


# Diamond is made of the vanilla diamond block, darkened by a constant item tint (owner 2026-12-05: "not so bright").
# (body tint, pocket tint): pockets are tinted less so they stand out lighter (owner 2026-12-05, like EnderPack).
TINTS = {
    "diamond": (0xFF989898, 0xFFBCBCBC),
    "bamboo": (0xFFD4D4D4, 0xFFFFFFFF),
    "turtle_shell": (0xFFD0D0D0, 0xFFFFFFFF),
}
TINTED = set(TINTS)
# Pockets and the band under the lid (front pocket 12/13, side pockets 8/9, band 5).
POCKETS = {5, 8, 9, 12, 13}
EDGE_COLOR = {"bamboo": (52, 64, 22), "turtle_shell": (24, 56, 28), "diamond": (18, 70, 78)}

# Diamond and netherite also get the band under the lid (element 5) as a fitting.
FITTING_BAND = {"diamond", "netherite"}


def retexture(element, index, tier):
    body, detail = FACE_TEXTURES[tier]
    is_detail = index in DETAIL or (index == 5 and tier in FITTING_BAND)
    texture = None if index in EYES else (detail if is_detail else body)
    if texture is None:
        return element
    f, t = element["from"], element["to"]
    dx, dy, dz = t[0] - f[0], t[1] - f[1], t[2] - f[2]
    size = {"north": (dx, dy), "south": (dx, dy), "east": (dz, dy), "west": (dz, dy), "up": (dx, dz), "down": (dx, dz)}
    for face, data in element["faces"].items():
        w, h = size[face]
        if texture == "minecraft:entity/turtle/turtle":
            # The shell top of the vanilla turtle texture (128x64): pixels x 38..57, y 43..63, sampled 1:1 around
            # its centre so every face shows real scutes.
            cx, cy = 47.5, 53.0
            data["uv"] = [(cx - w / 2) * 16 / 128, (cy - h / 2) * 16 / 64, (cx + w / 2) * 16 / 128, (cy + h / 2) * 16 / 64]
        else:
            data["uv"] = [0, 0, min(w, 16), min(h, 16)]
        data["texture"] = "#detail" if is_detail else "#body"
        if tier in TINTED and not (index in EYES):
            data["tintindex"] = 1 if index in POCKETS else 0
    return element


def shade_mask(src, tier):
    """The two darkest body tones of the EnderPack texture are its outlines; they become opaque tier-dark pixels,
    everything else transparent (cut-out)."""
    img = Image.new("RGBA", src.size, (0, 0, 0, 0))
    spx, px = src.load(), img.load()
    dark = EDGE_COLOR[tier]
    lighter = tuple(min(255, c + 22) for c in dark)
    for y in range(src.height):
        for x in range(src.width):
            r, g, b, a = spx[x, y]
            if not a:
                continue
            luminance = round(0.3 * r + 0.59 * g + 0.11 * b)
            if luminance <= 11:
                px[x, y] = dark + (255,)
            elif luminance <= 15:
                px[x, y] = lighter + (255,)
    return img


def shade_overlay(element):
    """A copy of an element, a hair larger, that draws the outline mask over the vanilla texture."""
    e = 0.01
    overlay = copy.deepcopy(element)
    overlay["from"] = [round(v - e, 3) for v in element["from"]]
    overlay["to"] = [round(v + e, 3) for v in element["to"]]
    for data in overlay["faces"].values():
        data["texture"] = "#shade"
        data.pop("tintindex", None)
    overlay.pop("name", None)
    return overlay


def lerp_ramp(ramp, t):
    t = max(0.0, min(1.0, t))
    pos = t * (len(ramp) - 1)
    i = min(int(pos), len(ramp) - 2)
    f = pos - i
    return tuple(round(ramp[i][k] + (ramp[i + 1][k] - ramp[i][k]) * f) for k in range(3))


def recolor(src, tier):
    img = src.copy()
    px = img.load()
    body_l = []
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = px[x, y]
            if a:
                h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
                if not (s > 0.45 and v > 0.55):
                    body_l.append(0.3 * r + 0.59 * g + 0.11 * b)
    lo, hi = min(body_l), max(body_l)
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = px[x, y]
            if not a:
                continue
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            if s > 0.45 and v > 0.55:
                c = lerp_ramp(TIERS[tier]["accent"], (v - 0.55) / 0.45)
            else:
                l = 0.3 * r + 0.59 * g + 0.11 * b
                c = lerp_ramp(TIERS[tier]["body"], ((l - lo) / (hi - lo)) ** 0.5)
            px[x, y] = c + (a,)
    return img


def brighten_pockets(img, model, amount=1.18):
    """Pockets and the band stand out lighter on the recoloured EnderPack texture."""
    px = img.load()
    done = set()
    for i in POCKETS:
        for face, data in model["elements"][i]["faces"].items():
            u0, v0, u1, v1 = [c * img.width / 16 for c in data["uv"]]
            for y in range(int(min(v0, v1)), int(max(v0, v1))):
                for x in range(int(min(u0, u1)), int(max(u0, u1))):
                    if (x, y) in done:
                        continue
                    done.add((x, y))
                    r, g, b, a = px[x, y]
                    px[x, y] = (min(255, int(r * amount)), min(255, int(g * amount)), min(255, int(b * amount)), a)
    return img


def main():
    model = json.load(open(os.path.join(HERE, "enderpack", "ender_pack.json")))
    src = Image.open(os.path.join(HERE, "enderpack", "ender_pack.png")).convert("RGBA")
    for name in os.listdir(os.path.join(OUT, "models", "block")) if os.path.isdir(os.path.join(OUT, "models", "block")) else []:
        if name.endswith("_backpack.json"):
            os.remove(os.path.join(OUT, "models", "block", name))
    for tier in TIERS:
        name = f"{tier}_backpack"
        brighten_pockets(recolor(src, tier), model).save(os.path.join(OUT, "textures", "block", name + ".png"))
        m = copy.deepcopy(model)
        m.pop("groups", None)
        m.pop("format_version", None)
        m["credit"] = "Model by Lupin (EnderPack), used and recoloured with permission"
        original = copy.deepcopy(m["elements"])
        m["elements"] = [retexture(e, i, tier) for i, e in enumerate(m["elements"])]
        if tier in EDGE_COLOR:
            # Owner 2026-12-06: the outlines exactly where the EnderPack texture has them, as a cut-out overlay.
            shade_mask(src, tier).save(os.path.join(OUT, "textures", "block", f"{tier}_shade.png"))
            for i, element in enumerate(original):
                if i not in EYES:
                    m["elements"].append(shade_overlay(element))
        m["textures"] = {"1": f"true_backpacks:block/{name}", "particle": f"true_backpacks:block/{name}"}
        body, detail = FACE_TEXTURES[tier]
        if body:
            m["textures"]["body"] = body
        if detail:
            m["textures"]["detail"] = detail
        if tier in EDGE_COLOR:
            m["textures"]["shade"] = f"true_backpacks:block/{tier}_shade"
        with open(os.path.join(OUT, "models", "block", name + ".json"), "w") as fh:
            json.dump(m, fh, indent=2)
            fh.write("\n")
        item_model = {"type": "minecraft:model", "model": f"true_backpacks:block/{name}"}
        if tier in TINTS:
            item_model["tints"] = [{"type": "minecraft:constant", "value": v - 2**32} for v in TINTS[tier]]
        with open(os.path.join(OUT, "items", name + ".json"), "w") as fh:
            json.dump({"model": item_model}, fh, indent=2)
            fh.write("\n")
    print("recoloured", len(TIERS), "tiers")


if __name__ == "__main__":
    main()
