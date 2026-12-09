"""Draws the S5 textures (owner decision 2026-12-09) in the style of the existing pieces:
- vampire_fangs: own icon and worn texture (teeth with two fangs, worn at the mouth),
- lucky_charm: the heart necklace chain (Artifacts panic necklace, MIT) with a four-leaf clover instead of the heart,
- crystal_heart: the same necklace recoloured – gold chain and a bright crystal heart in the colours of Artifacts'
  crystal heart (MIT).

Usage (repository root): python3 -I tools/accessories/gen_s5_textures.py
"""
from pathlib import Path

from PIL import Image

TEX = Path("minecraft/mods/accessories/src/main/resources/assets/true_accessories/textures")

# heart necklace: panic necklace colours -> crystal heart colours (Artifacts crystal_heart.png palette), gold chain
CRYSTAL = {
    (252, 185, 156): (255, 219, 219), (255, 176, 151): (255, 219, 219), (255, 115, 91): (255, 130, 130),
    (223, 42, 27): (237, 23, 23), (190, 0, 4): (175, 0, 0), (144, 0, 9): (154, 0, 0), (88, 0, 13): (100, 0, 0),
    (204, 204, 204): (232, 184, 54), (247, 247, 247): (255, 236, 140), (219, 219, 219): (232, 184, 54),
    (46, 68, 70): (122, 82, 16),
}
HEART_REDS = {(252, 185, 156), (255, 176, 151), (255, 115, 91), (223, 42, 27), (190, 0, 4), (144, 0, 9), (88, 0, 13)}

GREEN = {"G": (74, 158, 56), "L": (134, 206, 92), "D": (36, 96, 30), "S": (52, 120, 40)}
CLOVER = ["GG.GG", "GLGLG", ".GDG.", "GLGLG", "GG.GG"]

TEETH = {"W": (240, 236, 224), "w": (204, 198, 186), "F": (255, 255, 250), "R": (150, 28, 40), "r": (200, 60, 70)}
FANGS_ICON = [
    "................",
    "................",
    "................",
    "....RRRRRRRR....",
    "..RRrrrrrrrrRR..",
    ".RrrWWwWWwWWrrR.",
    ".RWWWWwWWwWWWWR.",
    ".RFWWWwWWwWWWFR.",
    "..FFWWwWWwWWFF..",
    "..FFw......wFF..",
    "...FF......FF...",
    "...wF......Fw...",
    "....F......F....",
    "................",
    "................",
    "................",
]


def recolour(image, mapping):
    out = image.copy()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = out.getpixel((x, y))
            if a and (r, g, b) in mapping:
                out.putpixel((x, y), mapping[(r, g, b)] + (a,))
    return out


def clear(image, box, colours):
    for y in range(box[1], box[3]):
        for x in range(box[0], box[2]):
            p = image.getpixel((x, y))
            if p[3] and p[:3] in colours:
                image.putpixel((x, y), (0, 0, 0, 0))


def paint(image, rows, x0, y0, palette):
    for dy, row in enumerate(rows):
        for dx, key in enumerate(row):
            if key != ".":
                image.putpixel((x0 + dx, y0 + dy), palette[key] + (255,))


def clover_box(image, u, v):
    """Texture of a 5x5x1 box at texOffs(u, v): clover on front and back, green edges."""
    paint(image, CLOVER, u + 1, v + 1, GREEN)                       # front
    paint(image, [row[::-1] for row in CLOVER], u + 7, v + 1, GREEN)  # back
    paint(image, [CLOVER[0]], u + 1, v, GREEN)                      # top
    paint(image, [CLOVER[-1]], u + 6, v, GREEN)                     # bottom
    for dy, row in enumerate(CLOVER):                               # sides
        if row[0] != ".":
            image.putpixel((u, v + 1 + dy), GREEN["G"] + (255,))
        if row[-1] != ".":
            image.putpixel((u + 6, v + 1 + dy), GREEN["G"] + (255,))


def main():
    entity = Image.open(TEX / "entity/accessory/panic_necklace.png").convert("RGBA")
    icon = Image.open(TEX / "item/panic_necklace.png").convert("RGBA")

    recolour(entity, CRYSTAL).save(TEX / "entity/accessory/crystal_heart.png")
    crystal_icon = recolour(icon, CRYSTAL)
    for x, y in ((5, 10), (4, 11)):   # crystal sparkle
        crystal_icon.putpixel((x, y), (255, 255, 255, 255))
    crystal_icon.save(TEX / "item/crystal_heart.png")

    lucky = entity.copy()
    clear(lucky, (0, 13, 44, 48), HEART_REDS)        # heart drawn on the chain
    clear(lucky, (44, 0, 64, 16), HEART_REDS)        # heart boxes
    clover_box(lucky, 52, 0)
    lucky.save(TEX / "entity/accessory/lucky_charm.png")
    lucky_icon = icon.copy()
    clear(lucky_icon, (0, 9, 16, 16), HEART_REDS)
    paint(lucky_icon, CLOVER, 4, 9, GREEN)
    lucky_icon.putpixel((7, 14), GREEN["S"] + (255,))
    lucky_icon.save(TEX / "item/lucky_charm.png")

    fangs = Image.new("RGBA", (32, 16), (0, 0, 0, 0))
    paint(fangs, ["rrrrrrrrrr", "wWWWWwWWWW"], 0, 0, TEETH)   # teeth row 4x1x1 at (0, 0)
    fangs.putpixel((2, 1), TEETH["w"] + (255,))
    paint(fangs, ["FFFF", "FFFF"], 0, 4, TEETH)                # fangs 1x1x1 at (0, 4) and (4, 4)
    paint(fangs, ["FFFF", "FFFF"], 4, 4, TEETH)
    fangs.save(TEX / "entity/accessory/vampire_fangs.png")
    fangs_icon = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    paint(fangs_icon, FANGS_ICON, 0, 0, TEETH)
    fangs_icon.save(TEX / "item/vampire_fangs.png")
    print("wrote S5 textures")


if __name__ == "__main__":
    main()
