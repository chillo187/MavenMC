"""Generates the True Accessories item textures (16x16, own pixel art in vanilla style).

Each texture is a character grid. Templates use placeholders that are filled per item:
  1 2 3 4  main material ramp (lightest ... outline)
  a b c d  gem / second material ramp (lightest ... outline)
Other letters are fixed colours from FIXED; '.' is transparent.
Run from the repository root:  python3 tools/accessories/gen_textures.py
"""
from pathlib import Path

from PIL import Image

OUT = Path("minecraft/mods/accessories/src/main/resources/assets/true_accessories/textures/item")

# Material ramps (lightest, light, dark, outline), picked to sit next to vanilla item colours.
RAMPS = {
    "gold": [(253, 245, 95), (233, 177, 21), (178, 100, 17), (117, 40, 2)],
    "iron": [(255, 255, 255), (216, 216, 216), (167, 167, 167), (90, 90, 90)],
    "diamond": [(209, 255, 247), (74, 237, 217), (44, 186, 168), (14, 63, 54)],
    "emerald": [(209, 255, 226), (65, 243, 132), (23, 181, 74), (10, 74, 31)],
    "amethyst": [(230, 196, 255), (179, 142, 243), (138, 94, 214), (74, 43, 122)],
    "redstone": [(255, 120, 110), (224, 27, 27), (161, 10, 10), (74, 3, 3)],
    "lapis": [(125, 164, 255), (52, 94, 195), (31, 61, 138), (11, 26, 69)],
    "prismarine": [(166, 227, 214), (107, 181, 165), (67, 135, 122), (31, 74, 66)],
    "blaze": [(255, 246, 160), (255, 194, 26), (224, 122, 0), (122, 56, 0)],
    "netherite": [(125, 116, 118), (85, 76, 79), (52, 44, 46), (22, 17, 18)],
    "leather": [(198, 120, 74), (160, 82, 48), (122, 58, 31), (73, 36, 17)],
    "rabbit": [(226, 196, 160), (186, 150, 108), (140, 106, 72), (77, 58, 37)],
    "copper": [(240, 160, 122), (198, 106, 67), (154, 75, 44), (74, 36, 20)],
    "feather": [(255, 255, 255), (230, 230, 230), (189, 189, 189), (122, 122, 122)],
    "glass": [(214, 240, 250), (127, 196, 228), (63, 143, 191), (30, 70, 105)],
    "amber": [(255, 236, 170), (250, 196, 80), (214, 140, 30), (110, 64, 10)],
    "chorus": [(215, 180, 230), (160, 110, 180), (115, 70, 135), (60, 30, 70)],
}
FIXED = {
    "R": (230, 60, 60), "r": (160, 25, 25),          # heart red
    "J": (90, 90, 90), "j": (167, 167, 167),         # iron chain
}

RING = [
    "................",
    "......dddd......",
    ".....daabdd.....",
    ".....dabbcd.....",
    "......dccd......",
    ".....442244.....",
    "....421..234....",
    "...424....434...",
    "...424....434...",
    "...424....434...",
    "...412....234...",
    "....421..234....",
    ".....443344.....",
    "................",
    "................",
    "................",
]

CHAIN = [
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
]
HEART_PENDANT = [
    ".....44..44.....",
    "....4124422.....",
    "....4222223.....",
    ".....422334.....",
    "......4334......",
    ".......44.......",
]
GEM_PENDANT = [
    "......4444......",
    ".....4abbc4.....",
    ".....4bbcc4.....",
    ".....4bccd4.....",
    "......4dd4......",
    ".......44.......",
]
SHIELD_PENDANT = [
    ".....444444.....",
    ".....411224.....",
    ".....412234.....",
    "......4223......",
    "......4334......",
    ".......44.......",
]

CIRCLET = [
    "................",
    "................",
    "................",
    "................",
    ".......dd.......",
    "......dabd......",
    "...44.dbcd.44...",
    "..4124dddd4214..",
    ".41222222222214.",
    ".42444444444424.",
    ".424........424.",
    "..44........44..",
    "................",
    "................",
    "................",
    "................",
]
CROWN = [
    "................",
    "................",
    "................",
    "................",
    "..4....44....4..",
    ".414..4124..414.",
    ".41244122144214.",
    ".41222222222234.",
    ".422a22aa22a234.",
    ".42222222222334.",
    "..444444444444..",
    "................",
    "................",
    "................",
    "................",
    "................",
]
FEATHER_CIRCLET = [
    ".........dd.....",
    "........dab.....",
    "........abc.....",
    ".......dbcd.....",
    ".......bcd......",
    "......dcd.......",
    "...44.cd...44...",
    "..41244d4444214.",
    ".41222222222214.",
    ".42444444444424.",
    ".424........424.",
    "..44........44..",
    "................",
    "................",
    "................",
    "................",
]

GOGGLES = [
    "................",
    "................",
    "................",
    "................",
    "44..JJJ..JJJ..44",
    "434JaabJJaabJ434",
    ".43JabbcJabbcJ3.",
    "..4JbbccJbbccJ4.",
    "...JbccdJbccdJ..",
    "....JJJ..JJJ....",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
]
MONOCLE = [
    "................",
    "................",
    "................",
    "........4444....",
    ".......4aab4....",
    "......4abbcc4...",
    "......4bbccd4...",
    "......4bccdd4...",
    ".......4ddd4....",
    "......3.444.....",
    ".....2..........",
    "....3...........",
    "...2............",
    "..3.............",
    "................",
    "................",
]

BELT = [
    "................",
    "................",
    "................",
    "................",
    "................",
    "444444dddd444444",
    "111111dabd111122",
    "212222b..d222123",
    "222232b..d322213",
    "33333dcccd333333",
    "444444dddd444444",
    "................",
    "................",
    "................",
    "................",
    "................",
]

GLOVES = [
    "................",
    ".....4.4.4......",
    "....41414144....",
    "....41424244....",
    "....424242444...",
    "....42222241434.",
    "....412222324...",
    "....41222223434.",
    "....4122223434..",
    "....422222344...",
    "....42222234....",
    ".....433334.....",
    ".....4dddd4.....",
    ".....4bccc4.....",
    "......4444......",
    "................",
]


SMALL_PENDANT = [
    "................",
    ".......44.......",
    "......4ab4......",
    "......4bc4......",
    ".......44.......",
    "................",
]

SHOE = [
    "................",
    "................",
    "................",
    "................",
    "................",
    "....4444........",
    "....4114........",
    "....41224.......",
    "....412224......",
    "....4122224.....",
    "...41222222444..",
    "...4122222222234",
    "...4dddddddddddd",
    "....dddddddddddd",
    "................",
    "................",
]
SPIKED_SHOE = SHOE[:13] + [
    "....dddddddddddd",
    "....c.c.c.c.c.c.",
    "................",
]
FLIPPER = [
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    ".....444........",
    "....41124.......",
    "....412224444...",
    "...41222222aaa4.",
    "...4222222abbbc4",
    "...4ddddddddcccd",
    "................",
    "................",
    "................",
    "................",
]


def chain_with(pendant):
    return CHAIN + pendant


# item id -> (grid, main ramp for 1-4, second ramp for a-d)
ITEMS = {
    "diamond_ring": (RING, "gold", "diamond"),
    "emerald_ring": (RING, "gold", "emerald"),
    "amethyst_ring": (RING, "gold", "amethyst"),
    "redstone_ring": (RING, "gold", "redstone"),
    "lapis_ring": (RING, "gold", "lapis"),
    "golden_heart_necklace": (chain_with(HEART_PENDANT), "gold", "gold"),
    "iron_shield_necklace": (chain_with(SHIELD_PENDANT), "iron", "iron"),
    "prismarine_necklace": (chain_with(GEM_PENDANT), "gold", "prismarine"),
    "blaze_necklace": (chain_with(GEM_PENDANT), "gold", "blaze"),
    "netherite_necklace": (chain_with(SHIELD_PENDANT), "netherite", "netherite"),
    "golden_circlet": (CIRCLET, "gold", "diamond"),
    "diamond_crown": (CROWN, "diamond", "gold"),
    "feather_circlet": (FEATHER_CIRCLET, "leather", "feather"),
    "diving_goggles": (GOGGLES, "prismarine", "glass"),
    "miners_goggles": (GOGGLES, "leather", "amber"),
    "copper_monocle": (MONOCLE, "copper", "glass"),
    "leather_belt": (BELT, "leather", "iron"),
    "rabbit_hide_belt": (BELT, "rabbit", "iron"),
    "golden_belt": (BELT, "gold", "gold"),
    "iron_belt": (BELT, "iron", "gold"),
    "leather_gloves": (GLOVES, "leather", "iron"),
    "iron_gauntlets": (GLOVES, "iron", "netherite"),
    "climbers_gloves": (GLOVES, "rabbit", "copper"),
    "shrinking_charm": (chain_with(SMALL_PENDANT), "chorus", "chorus"),
    "rabbit_foot_shoes": (SHOE, "rabbit", "leather"),
    "flippers": (FLIPPER, "prismarine", "lapis"),
    "running_shoes": (SHOE, "feather", "redstone"),
    "steadfast_spikes": (SPIKED_SHOE, "netherite", "iron"),
}


def colour(char, main, second):
    if char in "1234":
        return RAMPS[main]["1234".index(char)]
    if char in "abcd":
        return RAMPS[second]["abcd".index(char)]
    return FIXED[char]


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    for name, (rows, main_ramp, second_ramp) in ITEMS.items():
        assert len(rows) == 16 and all(len(r) == 16 for r in rows), (name, [len(r) for r in rows])
        image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for y, row in enumerate(rows):
            for x, char in enumerate(row):
                if char != ".":
                    image.putpixel((x, y), colour(char, main_ramp, second_ramp) + (255,))
        image.save(OUT / f"{name}.png")
    print("wrote", len(ITEMS), "textures")


if __name__ == "__main__":
    main()
