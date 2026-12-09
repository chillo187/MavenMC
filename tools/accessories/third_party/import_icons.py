"""Imports the accessory icons taken from other mods (owner decision 2026-12-07: "icons from other mods may be
copied"; only permissive licences used – see NOTICE.md). Some icons are recoloured with a gradient map.

Usage (repository root), with shallow clones of the source repositories:
  python3 -I tools/accessories/third_party/import_icons.py <artifacts> <ToolBelt> <MythicMetalsDecorations>
"""
import sys
from pathlib import Path

from PIL import Image

OUT = Path("minecraft/mods/accessories/src/main/resources/assets/true_accessories/textures/item")
ART = "common/src/main/resources/assets/artifacts/textures/item"
BELT = "src/main/resources/assets/toolbelt/textures/item"
MMD = "src/main/resources/assets/mythicmetals_decorations/textures/item/armor"

# Gradient maps (dark -> light) for recoloured icons.
IRON = [(40, 40, 44), (90, 90, 96), (150, 150, 156), (205, 205, 210), (245, 245, 248)]
COPPER = [(60, 28, 16), (120, 56, 32), (176, 92, 56), (224, 140, 98), (250, 196, 160)]
RABBIT = [(60, 42, 26), (110, 82, 54), (160, 126, 90), (205, 175, 135), (236, 214, 182)]
GOLD = [(90, 40, 4), (160, 96, 14), (222, 160, 22), (247, 214, 66), (255, 246, 150)]


def gradient(image, ramp):
    result = Image.new("RGBA", image.size)
    for y in range(image.height):
        for x in range(image.width):
            r, g, b, a = image.getpixel((x, y))
            if a == 0:
                result.putpixel((x, y), (0, 0, 0, 0))
                continue
            lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255 * (len(ramp) - 1)
            i = min(int(lum), len(ramp) - 2)
            t = lum - i
            c = tuple(round(ramp[i][k] * (1 - t) + ramp[i + 1][k] * t) for k in range(3))
            result.putpixel((x, y), c + (a,))
    return result


def recolour_where(image, ramp, predicate):
    """Gradient-maps only the pixels matching predicate (e.g. the gold parts of a glove)."""
    mapped = gradient(image, ramp)
    result = image.copy()
    for y in range(image.height):
        for x in range(image.width):
            if image.getpixel((x, y))[3] and predicate(image.getpixel((x, y))):
                result.putpixel((x, y), mapped.getpixel((x, y)))
    return result


def load(root, folder, name):
    return Image.open(Path(root) / folder / f"{name}.png").convert("RGBA")


def main():
    artifacts, toolbelt, mythic = sys.argv[1:4]
    brownish = lambda p: p[0] >= p[1] >= p[2] and p[0] - p[2] > 25     # leather pixels, not the cyan studs
    goldish = lambda p: p[0] > 120 and p[0] > p[2] + 40     # yellow/orange pixels
    icons = {
        # Artifacts (MIT)
        "diving_goggles": load(artifacts, ART, "snorkel"),
        "miners_goggles": load(artifacts, ART, "night_vision_goggles"),
        "copper_monocle": recolour_where(load(artifacts, ART, "night_vision_goggles"), COPPER,
                                         lambda p: p[1] > p[0]),
        "leather_gloves": load(artifacts, ART, "vampiric_glove"),
        "iron_gauntlets": recolour_where(load(artifacts, ART, "power_glove"), IRON, goldish),
        "digging_claws": load(artifacts, ART, "digging_claws"),
        "panic_necklace": load(artifacts, ART, "panic_necklace"),
        # S2 (2026-12-08): Artifacts pieces, unchanged
        **{name: load(artifacts, ART, name) for name in (
            "novelty_drinking_hat", "plastic_drinking_hat", "cowboy_hat", "thorn_pendant", "charm_of_sinking",
            "obsidian_skull", "antidote_vessel", "universal_attractor", "fire_gauntlet", "golden_hook", "pickaxe_heater",
            "withered_bracelet", "kitty_slippers", "rooted_boots", "strider_shoes",
            # S3 (2026-12-09): food that is never used up
            "everlasting_beef", "eternal_steak",
            # S5 (2026-12-09)
            "snowshoes")},
        "rabbit_foot_shoes": load(artifacts, ART, "bunny_hoppers"),
        "flippers": load(artifacts, ART, "flippers"),
        "running_shoes": load(artifacts, ART, "running_shoes"),
        "steadfast_spikes": load(artifacts, ART, "steadfast_spikes"),
        "shrinking_charm": load(artifacts, ART, "charm_of_shrinking"),
        "anglers_hat": load(artifacts, ART, "anglers_hat"),
        # belts: own drawings, tools/accessories/gen_belts.py (owner examples 2026-12-07)
        # Mythic Metals Decorations (MIT)
        "golden_circlet": load(mythic, MMD, "hallowed_crown"),
        "diamond_crown": load(mythic, MMD, "hydrargym_crown"),
    }
    for name, image in icons.items():
        image.save(OUT / f"{name}.png")
    print("imported", len(icons), "icons")


if __name__ == "__main__":
    main()
