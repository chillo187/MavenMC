"""Own pixel art of True Weapons and the material colours used for recolouring (spec docs/specs/TRUE_WEAPONS.md).

The battle axe exists in neither Epic Fight nor Basic Weapons, so it is drawn here: a double-bitted axe after the
owner's reference (2026-12-05) – one bit to the upper left, one to the lower right of the shaft. Characters:
E edge, L light, M mid, D dark, O outline (material shades), P pommel, W/w shaft wood. Drawn by MavenMC.
"""

MATERIALS = {
    "wooden": (156, 127, 78),
    "stone": (128, 128, 128),
    "copper": (196, 108, 72),
    "iron": (214, 214, 214),
    "golden": (246, 208, 70),
    "amethyst": (154, 92, 198),
    "diamond": (74, 220, 205),
    "netherite": (76, 66, 72),
}

BATTLE_AXE = [
    "................",
    ".....OO.........",
    "....OEEOOO......",
    "....OELLMDOOO...",
    "....OELMMDDWwO..",
    "....OELMDDWwO...",
    "....OELDDWwDOOO.",
    "....OEEOWwDMLEEO",
    ".....OOWwODMMLEO",
    "......WwO.DMMLEO",
    ".....WwO..ODMLEO",
    "....WwO...ODDEEO",
    "...WwO.....OOOO.",
    "..WwO...........",
    "PWwO............",
    "PPO.............",
]


def palette(material):
    base = MATERIALS[material]

    def light(t):
        return tuple(round(v + (255 - v) * t) for v in base)

    def dark(f):
        return tuple(round(v * f) for v in base)

    return {"E": light(0.5), "L": light(0.22), "M": base, "D": dark(0.68), "O": dark(0.25), "P": dark(0.85),
            "W": (137, 103, 61), "w": (92, 66, 37)}


def battle_axe(material):
    from PIL import Image
    colours = palette(material)
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(BATTLE_AXE):
        for x, ch in enumerate(row):
            if ch != ".":
                image.putpixel((x, y), colours[ch] + (255,))
    return image
