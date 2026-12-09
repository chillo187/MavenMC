"""Imports the textures of the accessory models worn on the player (owner decision 2026-12-07: "take the Artifacts
models"). Models and textures come from Artifacts (MIT); the crowns from Mythic Metals Decorations (MIT). Pieces
whose icon was recoloured get the same recolouring; the heart necklaces take the gem colours of their icons.

Usage (repository root), with shallow clones of the source repositories:
  python3 -I tools/accessories/third_party/import_models.py <artifacts> <MythicMetalsDecorations>
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from import_icons import COPPER, IRON, gradient, recolour_where  # noqa: E402

from PIL import Image  # noqa: E402

OUT = Path("minecraft/mods/accessories/src/main/resources/assets/true_accessories/textures/entity/accessory")
ICONS = Path("minecraft/mods/accessories/src/main/resources/assets/true_accessories/textures/item")
WEAR = "common/src/main/resources/assets/artifacts/textures/entity/wearable"
CROWN = "src/main/resources/assets/mythicmetals_decorations/textures/models/armor"

goldish = lambda p: p[0] > 120 and p[0] > p[2] + 40       # gold parts of the power glove
greenish = lambda p: p[1] > p[0]                            # green lenses of the night vision goggles
reddish = lambda p: p[0] > p[1] + 40 and p[0] > p[2] + 40   # the heart of the panic necklace


def load(root, folder, name):
    return Image.open(Path(root) / folder / f"{name}.png").convert("RGBA")


def gem_ramp(icon_name):
    """Five colours (dark -> light) from the gem of a necklace icon (the lower part below the chain)."""
    icon = Image.open(ICONS / f"{icon_name}.png").convert("RGBA")
    pixels = [icon.getpixel((x, y))[:3] for y in range(9, icon.height) for x in range(icon.width)
              if icon.getpixel((x, y))[3] > 0]
    pixels.sort(key=lambda c: 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2])
    return [pixels[round(i * (len(pixels) - 1) / 4)] for i in range(5)]


def recolour_heart(image, ramp):
    """Maps the red heart onto the icon's gem colours, stretched over the heart's own brightness range."""
    lum = lambda c: 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]
    heart = [(x, y) for y in range(image.height) for x in range(image.width)
             if image.getpixel((x, y))[3] and reddish(image.getpixel((x, y)))]
    low = min(lum(image.getpixel(p)) for p in heart)
    high = max(lum(image.getpixel(p)) for p in heart)
    result = image.copy()
    for x, y in heart:
        r, g, b, a = image.getpixel((x, y))
        t = (lum((r, g, b)) - low) / max(high - low, 1) * (len(ramp) - 1)
        i = min(int(t), len(ramp) - 2)
        f = t - i
        colour = tuple(round(ramp[i][k] * (1 - f) + ramp[i + 1][k] * f) for k in range(3))
        result.putpixel((x, y), colour + (a,))
    return result


def main():
    artifacts, mythic = sys.argv[1:3]
    panic = load(artifacts, WEAR, "panic_necklace")
    textures = {
        # necklaces: heart necklace model, heart in the colours of our icons
        **{name: recolour_heart(panic, gem_ramp(name)) for name in (
            "iron_shield_necklace", "prismarine_necklace", "blaze_necklace",
            "netherite_necklace")},
        "panic_necklace": panic,
        "shrinking_charm": load(artifacts, WEAR, "charm_of_shrinking"),
        # head pieces
        "anglers_hat": load(artifacts, WEAR, "anglers_hat"),
        "golden_circlet": load(mythic, CROWN, "hallowed_crown_layer_1"),
        "diamond_crown": gradient(load(mythic, CROWN, "runite_crown_layer_1"), gem_ramp("diamond_crown")),
        # glasses
        "diving_goggles": load(artifacts, WEAR, "snorkel"),
        "miners_goggles": load(artifacts, WEAR + "/night_vision_goggles", "night_vision_goggles"),
        "miners_goggles_overlay": load(artifacts, WEAR + "/night_vision_goggles", "night_vision_goggles_overlay"),
        "copper_monocle": recolour_where(load(artifacts, WEAR + "/night_vision_goggles", "night_vision_goggles"),
                                         COPPER, greenish),
        "copper_monocle_overlay": recolour_where(
            load(artifacts, WEAR + "/night_vision_goggles", "night_vision_goggles_overlay"), COPPER, greenish),
        # gloves (wide and slim arms)
        "leather_gloves_wide": load(artifacts, WEAR + "/vampiric_glove", "vampiric_glove_wide"),
        "leather_gloves_slim": load(artifacts, WEAR + "/vampiric_glove", "vampiric_glove_slim"),
        "iron_gauntlets_wide": recolour_where(load(artifacts, WEAR + "/power_glove", "power_glove_wide"), IRON, goldish),
        "iron_gauntlets_slim": recolour_where(load(artifacts, WEAR + "/power_glove", "power_glove_slim"), IRON, goldish),
        "digging_claws": load(artifacts, WEAR, "digging_claws"),
        # S2 (2026-12-08): Artifacts pieces, unchanged
        **{name: load(artifacts, WEAR, name) for name in (
            "novelty_drinking_hat", "plastic_drinking_hat", "cowboy_hat", "thorn_pendant", "charm_of_sinking",
            "obsidian_skull", "antidote_vessel", "universal_attractor", "kitty_slippers", "rooted_boots", "strider_shoes",
            # S5 (2026-12-09)
            "snowshoes")},
        **{f"{name}_{arms}{overlay}": load(artifacts, f"{WEAR}/{name}", f"{name}_{arms}{overlay}")
           for name, overlays in (("fire_gauntlet", ("", "_overlay")), ("golden_hook", ("",)),
                                  ("pickaxe_heater", ("", "_overlay")), ("withered_bracelet", ("",)))
           for arms in ("wide", "slim") for overlay in overlays},
        # shoes
        "rabbit_foot_shoes": load(artifacts, WEAR, "bunny_hoppers"),
        "flippers": load(artifacts, WEAR, "flippers"),
        "running_shoes": load(artifacts, WEAR, "running_shoes"),
        "steadfast_spikes": load(artifacts, WEAR, "steadfast_spikes"),
    }
    OUT.mkdir(parents=True, exist_ok=True)
    for name, image in textures.items():
        image.save(OUT / f"{name}.png")
    print(f"{len(textures)} model textures written to {OUT}")


if __name__ == "__main__":
    main()
