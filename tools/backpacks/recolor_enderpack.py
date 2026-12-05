#!/usr/bin/env python3
"""Builds the five True Backpacks tiers from the EnderPack model by Lupin.

The EnderPack model and texture (tools/backpacks/enderpack/) are used, recoloured and modified with the author's
written permission (2026-12-05; credit: Lupin, EnderPack https://modrinth.com/mod/enderpack). They are NOT free
for others to reuse.

Recolour: every body pixel keeps its brightness rank but takes the tier's colour ramp; bright, saturated pixels
(clasps, eyes) take the tier's accent ramp.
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
    "netherite":    {"body": [(22, 18, 20), (38, 33, 36), (58, 52, 56), (82, 74, 78), (114, 104, 108)], "accent": [(170, 92, 40), (240, 150, 80)]},
}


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


def main():
    model = json.load(open(os.path.join(HERE, "enderpack", "ender_pack.json")))
    src = Image.open(os.path.join(HERE, "enderpack", "ender_pack.png")).convert("RGBA")
    for name in os.listdir(os.path.join(OUT, "models", "block")) if os.path.isdir(os.path.join(OUT, "models", "block")) else []:
        if name.endswith("_backpack.json"):
            os.remove(os.path.join(OUT, "models", "block", name))
    for tier in TIERS:
        name = f"{tier}_backpack"
        recolor(src, tier).save(os.path.join(OUT, "textures", "block", name + ".png"))
        m = copy.deepcopy(model)
        m.pop("groups", None)
        m.pop("format_version", None)
        m["credit"] = "Model by Lupin (EnderPack), used and recoloured with permission"
        m["textures"] = {"1": f"true_backpacks:block/{name}", "particle": f"true_backpacks:block/{name}"}
        with open(os.path.join(OUT, "models", "block", name + ".json"), "w") as fh:
            json.dump(m, fh, indent=2)
            fh.write("\n")
        with open(os.path.join(OUT, "items", name + ".json"), "w") as fh:
            json.dump({"model": {"type": "minecraft:model", "model": f"true_backpacks:block/{name}"}}, fh, indent=2)
            fh.write("\n")
    print("recoloured", len(TIERS), "tiers")


if __name__ == "__main__":
    main()
