"""Generates the True Accessories item textures (16x16, own pixel art in vanilla style).

Each texture is drawn as a character grid; every character maps to a palette colour ('.' is transparent).
Run from the repository root:  python3 tools/accessories/gen_textures.py
"""
from pathlib import Path

from PIL import Image

OUT = Path("minecraft/mods/accessories/src/main/resources/assets/true_accessories/textures/item")

# Vanilla-like ramps: 1 = lightest ... 4 = outline.
PALETTE = {
    "G": (253, 245, 95), "g": (233, 177, 21), "h": (178, 100, 17), "H": (117, 40, 2),        # gold
    "D": (209, 255, 247), "d": (74, 237, 217), "e": (44, 186, 168), "E": (14, 63, 54),       # diamond
    "L": (198, 120, 74), "l": (160, 82, 48), "m": (122, 58, 31), "M": (73, 36, 17),          # leather
    "I": (255, 255, 255), "i": (216, 216, 216), "j": (167, 167, 167), "J": (90, 90, 90),     # iron
    "W": (214, 240, 250), "w": (127, 196, 228), "v": (63, 143, 191), "V": (30, 70, 105),     # glass
    "R": (230, 60, 60), "r": (160, 25, 25),                                                  # heart red
}

TEXTURES = {
    "diamond_ring": [
        "................",
        "......EEEE......",
        ".....EDDdEE.....",
        ".....EdddeE.....",
        "......EeeE......",
        ".....HHggHH.....",
        "....HgG..ghH....",
        "...HgH....HhH...",
        "...HgH....HhH...",
        "...HgH....HhH...",
        "...HGg....ghH...",
        "....HgG..ghH....",
        ".....HHhhHH.....",
        "................",
        "................",
        "................",
    ],
    "golden_heart_necklace": [
        "................",
        "..jj........jj..",
        "..Jj........jJ..",
        "...j........j...",
        "...jJ......Jj...",
        "....j......j....",
        "....jJ....Jj....",
        ".....j....j.....",
        ".....jJ..Jj.....",
        "......jjjj......",
        ".....HH..HH.....",
        "....HGgHHggH....",
        "....HggggghH....",
        ".....HgghhH.....",
        "......HhhH......",
        ".......HH.......",
    ],
    "golden_circlet": [
        "................",
        "................",
        "................",
        "................",
        ".......EE.......",
        "......EDdE......",
        "...HH.EdeE.HH...",
        "..HGgHHEEHHghH..",
        ".HgGgggggggghhH.",
        ".HggHHHHHHHHghH.",
        ".HgH........HhH.",
        "..HH........HH..",
        "................",
        "................",
        "................",
        "................",
    ],
    "diving_goggles": [
        "................",
        "................",
        "................",
        "................",
        "MM..JJJ..JJJ..MM",
        "MmMJWWwJJWWwJMmM",
        ".MmJWwwvJWwwvJm.",
        "..MJwwvvJwwvvJM.",
        "...JwvvVJwvvVJ..",
        "....JJJ..JJJ....",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
    ],
    "leather_belt": [
        "................",
        "................",
        "................",
        "................",
        "................",
        "MMMMMMJJJJMMMMMM",
        "LLLLLLJIiJLLLLll",
        "lLlllJi..JlllLlm",
        "llllmJi..JmlllLm",
        "mmmmmJjjjJmmmmmm",
        "MMMMMMJJJJMMMMMM",
        "................",
        "................",
        "................",
        "................",
        "................",
    ],
    "leather_gloves": [
        "................",
        ".....M.M.M......",
        "....MLMLMLM.....",
        "....MLMlMlM.....",
        "....MlMlMlMM....",
        "....MlllllMLM...",
        "....MLllllmlM...",
        "....MLlllllmM...",
        "....MLllllmM....",
        "....MlllllmM....",
        "....MlllllmM....",
        ".....MmmmmM.....",
        ".....MJJJJM.....",
        ".....MjjjjM.....",
        "......MMMM......",
        "................",
    ],
}


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    for name, rows in TEXTURES.items():
        assert len(rows) == 16 and all(len(r) == 16 for r in rows), name
        image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for y, row in enumerate(rows):
            for x, char in enumerate(row):
                if char != ".":
                    image.putpixel((x, y), PALETTE[char] + (255,))
        image.save(OUT / f"{name}.png")
        print("wrote", name)


if __name__ == "__main__":
    main()
