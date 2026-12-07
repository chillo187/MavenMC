"""Builds the True Accessories ruby textures from the RUBY! resource pack by MoonPlay Team (owner decision
2026-12-06, see NOTICE.md).

- item/ruby.png: the pack's ruby gem, unchanged.
- block/*_ruby_ore_overlay.png: only the ruby pixels of the pack's ore textures. The stone and deepslate underneath
  are vanilla textures that the block models reference by id; they are never copied into the repository.
- block/ruby_block.png: the pack's block (emerald block in red), owner decision 2026-12-07.

Usage: python3 -I tools/accessories/ruby/extract_ruby.py <unpacked RUBY! pack folder>
"""
import sys
from pathlib import Path

from PIL import Image

OUT = Path("minecraft/mods/accessories/src/main/resources/assets/true_accessories/textures")


def is_ruby(pixel):
    r, g, b, a = pixel
    return a > 0 and r > g + 25 and r > b + 20


def overlay(source: Path, target: Path) -> None:
    image = Image.open(source).convert("RGBA")
    result = Image.new("RGBA", image.size, (0, 0, 0, 0))
    for y in range(image.height):
        for x in range(image.width):
            if is_ruby(image.getpixel((x, y))):
                result.putpixel((x, y), image.getpixel((x, y)))
    result.save(target)


def ruby_block(gem: Image.Image, target: Path) -> None:
    """Faceted block: light rim top/left, dark rim bottom/right, a cut gem face in the middle."""
    colours = sorted({p[:3] for p in gem.getdata() if p[3] > 0 and is_ruby(p)}, key=sum)
    dark, mid, light = colours[len(colours) // 6], colours[len(colours) // 2], colours[-max(1, len(colours) // 8)]
    deep = colours[0]
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            if edge == 0:
                c = light if (x == 0 or y == 0) and x + y < 30 else deep
            elif edge == 1:
                c = light if x == 1 or y == 1 else dark
            else:
                # cut face: diagonal facets around the centre
                dx, dy = x - 7.5, y - 7.5
                if abs(dx) + abs(dy) < 4:
                    c = light if dx + dy < 0 else mid
                elif dx < -abs(dy) or dy < -abs(dx):
                    c = mid
                else:
                    c = dark
            image.putpixel((x, y), c + (255,))
    image.save(target)


def main() -> None:
    pack = Path(sys.argv[1])
    (OUT / "item").mkdir(parents=True, exist_ok=True)
    (OUT / "block").mkdir(parents=True, exist_ok=True)
    gem = Image.open(pack / "assets/minecraft/textures/item/emerald.png").convert("RGBA")
    gem.save(OUT / "item/ruby.png")
    overlay(pack / "assets/minecraft/textures/block/emerald_ore.png", OUT / "block/ruby_ore_overlay.png")
    overlay(pack / "assets/minecraft/textures/block/deepslate_emerald_ore.png",
            OUT / "block/deepslate_ruby_ore_overlay.png")
    # Owner decision 2026-12-07: the block of ruby looks like the emerald block in red – the pack's block, unchanged.
    Image.open(pack / "assets/minecraft/textures/block/emerald_block.png").convert("RGBA").save(
        OUT / "block/ruby_block.png")
    print("ruby textures written")


if __name__ == "__main__":
    main()
