#!/usr/bin/env python3
"""Builds the five True Backpacks tiers from the EnderPack model by Lupin.

The EnderPack model and texture (tools/backpacks/enderpack/) are used, recoloured and modified with the author's
written permission (2026-12-05; credit: Lupin, EnderPack https://modrinth.com/mod/enderpack). They are NOT free
for others to reuse.

Recolour: every body pixel keeps its brightness rank but takes the tier's colour ramp; bright, saturated pixels
(clasps, eyes) take the tier's accent ramp. Owner decisions 2026-12-05: leather stays a recolour; bamboo uses the
vanilla bamboo block (stripes); turtle shell gets a scute-plate texture; diamond is the leather backpack with diamond
accents (handle and straps from the vanilla diamond block, diamond clasps); netherite keeps its recolour with more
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
TIERS["diamond"]["body"] = TIERS["leather"]["body"]
TIERS["diamond"]["accent"] = [(90, 220, 214), (210, 255, 250)]

# Element roles in the EnderPack model (index -> role): main body parts, fittings (handle, pocket straps), eyes.
DETAIL = {1, 2, 4, 10, 11}
EYES = {6, 7}
# Per tier: texture for "body" and "detail" faces (None = the recoloured atlas).
FACE_TEXTURES = {
    "leather": (None, None),
    "bamboo": ("minecraft:block/bamboo_block", "minecraft:block/stripped_bamboo_block"),
    "turtle_shell": ("true_backpacks:block/turtle_shell_plates", None),
    "diamond": (None, "minecraft:block/diamond_block"),
    "netherite": (None, "minecraft:block/netherite_block"),
}


def turtle_plates():
    """Own 16x16 scute-plate texture: green plates with dark seams and lighter centres."""
    import random
    rnd = random.Random(7)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            row = y // 5
            xo = (x + (3 if row % 2 else 0)) % 16
            seam = (y % 5 == 0) or (xo % 6 == 0)
            edge = (y % 5 == 1) or (xo % 6 == 1)
            if seam:
                c = (34, 74, 32)
            elif edge:
                c = (98, 160, 72)
            else:
                c = (70, 136, 58)
            c = tuple(max(0, min(255, v + rnd.randint(-4, 4))) for v in c)
            img.putpixel((x, y), c + (255,))
    return img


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
        data["uv"] = [0, 0, min(w, 16), min(h, 16)]
        data["texture"] = "#detail" if is_detail else "#body"
    return element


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
        m["elements"] = [retexture(e, i, tier) for i, e in enumerate(m["elements"])]
        m["textures"] = {"1": f"true_backpacks:block/{name}", "particle": f"true_backpacks:block/{name}"}
        body, detail = FACE_TEXTURES[tier]
        if body:
            m["textures"]["body"] = body
        if detail:
            m["textures"]["detail"] = detail
        with open(os.path.join(OUT, "models", "block", name + ".json"), "w") as fh:
            json.dump(m, fh, indent=2)
            fh.write("\n")
        with open(os.path.join(OUT, "items", name + ".json"), "w") as fh:
            json.dump({"model": {"type": "minecraft:model", "model": f"true_backpacks:block/{name}"}}, fh, indent=2)
            fh.write("\n")
    turtle_plates().save(os.path.join(OUT, "textures", "block", "turtle_shell_plates.png"))
    print("recoloured", len(TIERS), "tiers")


if __name__ == "__main__":
    main()
