"""Draws the 20x18 ring button next to the recipe book (owner request 2026-12-09): the same bevelled frame style and
colours as the vanilla recipe book button (own drawing, no vanilla file copied), with the Emerald Ring icon inside.

Usage (repository root): python3 -I tools/accessories/gen_ring_button.py
"""
from pathlib import Path

from PIL import Image

ASSETS = Path("minecraft/mods/accessories/src/main/resources/assets/true_accessories/textures")
OUT = ASSETS / "gui/sprites/sidebar"
W, H = 20, 18

# outline, top-left light edge, fill, bottom-right shadow
NORMAL = ((0, 0, 0), (255, 255, 255), (198, 198, 198), (85, 85, 85))
HIGHLIGHTED = ((0, 7, 62), (255, 255, 255), (136, 146, 201), (52, 62, 117))


def frame(colours):
    outline, light, fill, shadow = (c + (255,) for c in colours)
    image = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    for y in range(H):
        for x in range(W):
            corner = (x in (0, W - 1) and y in (0, 1, H - 2, H - 1)) or (y in (0, H - 1) and x in (0, 1, W - 2, W - 1))
            if corner and not ((x, y) in ((1, 1), (W - 2, 1), (1, H - 2), (W - 2, H - 2))):
                if (x in (0, W - 1) and y in (1, H - 2)) or (y in (0, H - 1) and x in (1, W - 2)):
                    image.putpixel((x, y), outline)
                continue
            if x in (0, W - 1) or y in (0, H - 1):
                image.putpixel((x, y), outline)
            elif x == 1 or y == 1:
                image.putpixel((x, y), shadow if (x == W - 2 or y == H - 2) else light)
            elif x == W - 2 or y == H - 2:
                image.putpixel((x, y), shadow)
            else:
                image.putpixel((x, y), fill)
    # the two rounded inner corners are plain outline in the vanilla style
    image.putpixel((1, 1), outline)
    image.putpixel((W - 2, 1), outline)
    image.putpixel((1, H - 2), outline)
    image.putpixel((W - 2, H - 2), outline)
    return image


def main():
    ring = Image.open(ASSETS / "item/emerald_ring.png").convert("RGBA")
    ring = ring.crop(ring.getbbox())
    for name, colours in (("ring_button", NORMAL), ("ring_button_highlighted", HIGHLIGHTED)):
        image = frame(colours)
        image.alpha_composite(ring, ((W - ring.width) // 2, (H - ring.height) // 2))
        image.save(OUT / f"{name}.png")
    print("wrote ring button sprites")


if __name__ == "__main__":
    main()
