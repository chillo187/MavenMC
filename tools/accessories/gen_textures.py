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


# --- Shaded designs (owner feedback 2026-12-06: Artifacts + vanilla style) -------------------------------------
# Each upper-case letter is a material region; the shading is derived from the shape like vanilla item art:
# edge to transparency = outline, lit from the top left, shadow towards the bottom right.
# Fixed accents: '*' sparkle (white), 'r' red stripe, 'k' near-black.
ACCENTS = {"*": (255, 255, 255), "r": (196, 36, 36), "k": (38, 32, 34)}

SHADED = {
    "golden_circlet": ({"G": "gold", "D": "diamond"}, [
        "................",
        "................",
        "................",
        "................",
        ".....GGGGGG.....",
        "...GGGGGGGGGG...",
        "..GG........GG..",
        ".GG..........GG.",
        ".GGG........GGG.",
        ".GGGGG.DD.GGGGG.",
        "..GGGGD*DDGGGG..",
        "...GGGGDDGGGG...",
        ".....GGGGGG.....",
        "................",
        "................",
        "................",
    ]),
    "diamond_crown": ({"D": "diamond", "G": "gold"}, [
        "................",
        "................",
        "................",
        "..D....DD....D..",
        "..DD..DDDD..DD..",
        "..DDD.D*DD.DDD..",
        "..D*DDDDDDDDDD..",
        "..DDDDDDDDDDDD..",
        "..DDDDDDDDDDDD..",
        "..GGGGGGGGGGGG..",
        "..GG*GGGGGGGGG..",
        "..GGGGGGGGGGGG..",
        "................",
        "................",
        "................",
        "................",
    ]),
    "feather_circlet": ({"L": "leather", "F": "feather"}, [
        "...........FF...",
        "..........FFFF..",
        ".........FFFFF..",
        "........FFFFF...",
        ".......FFFFF....",
        "......FFFF......",
        ".....LFFLLL.....",
        "...LLFLLLLLLL...",
        "..LL........LL..",
        ".LL..........LL.",
        ".LLL........LLL.",
        ".LLLLLLLLLLLLLL.",
        "..LLLLLLLLLLLL..",
        "...LLLLLLLLLL...",
        ".....LLLLLL.....",
        "................",
    ]),
    "diving_goggles": ({"I": "iron", "W": "glass", "P": "prismarine"}, [
        "................",
        "................",
        "................",
        "................",
        "...IIII..IIII...",
        "..IWWWWIIWWWWI..",
        "PPI*WWWIIW*WWIPP",
        "PPIWWWWI.IWWWIPP",
        "..IWWWWI.IWWWWI.",
        "...IIII...IIII..",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
    ]),
    "miners_goggles": ({"C": "copper", "A": "amber", "L": "leather", "I": "iron"}, [
        "................",
        "................",
        "......IIII......",
        ".....IA*AAI.....",
        "......IIII......",
        "...CCCC..CCCC...",
        "..CAAAACCAAAAC..",
        "LLC*AAACCA*AACLL",
        "LLCAAAAC.CAAACLL",
        "..CAAAAC.CAAAAC.",
        "...CCCC...CCCC..",
        "................",
        "................",
        "................",
        "................",
        "................",
    ]),
    "copper_monocle": ({"C": "copper", "W": "glass"}, [
        "................",
        "................",
        "......CCCC......",
        ".....CWWWWC.....",
        "....CW*WWWWC....",
        "....CWWWWWWC....",
        "....CWWWWWWC....",
        "....CWWWWWWC....",
        ".....CWWWWC.....",
        "....C.CCCC......",
        "...C............",
        "..C.............",
        "...C............",
        "....C...........",
        "................",
        "................",
    ]),
}

BELT_LOOP = [
    "................",
    "................",
    "................",
    "....BBBBBBBB....",
    "..BBBBBBBBBBBB..",
    ".BBBBBBBBBBBBBB.",
    "BBBB........BBBB",
    "BBB..........BBB",
    "BBBB..KKKK..BBBB",
    ".BBBBBK..KBBBBB.",
    "..BBBBK..KBBBB..",
    "....BBKKKKBB....",
    "................",
    "................",
    "................",
    "................",
]
GLOVE = [
    "................",
    "....BB.BB.BB....",
    "....BB.BB.BB.BB.",
    "....BB.BB.BB.BB.",
    "....BBBBBBBBBBB.",
    ".BB.BBBBBBBBBBB.",
    ".BBBBBBBBBBBBBB.",
    "..BBBBBBBBBBBBB.",
    "...BBBBBBBBBBB..",
    "....BBBBBBBBBB..",
    ".....BBBBBBBB...",
    ".....KKKKKKKK...",
    ".....KKKKKKKK...",
    "......KKKKKK....",
    "................",
    "................",
]
SHOE_SIDE = [
    "................",
    "................",
    "................",
    "...BBBB.........",
    "...BBBBB........",
    "...BBBBB........",
    "...BBBBBB.......",
    "...BBBBBBB......",
    "...BBBBBBBBB....",
    "..BBBBBBBBBBBB..",
    "..BBBBBBBBBBBBB.",
    "..BBBBBBBBBBBBB.",
    "..KKKKKKKKKKKKKK",
    "...KKKKKKKKKKKK.",
    "................",
    "................",
]


def variant(grid, replacements):
    """Copy of a grid with single pixels replaced: {(x, y): char}."""
    rows = [list(r) for r in grid]
    for (x, y), char in replacements.items():
        rows[y][x] = char
    return ["".join(r) for r in rows]


SHADED.update({
    "leather_belt": ({"B": "leather", "K": "iron"}, BELT_LOOP),
    "rabbit_hide_belt": ({"B": "rabbit", "K": "iron"}, BELT_LOOP),
    "golden_belt": ({"B": "gold", "K": "iron"}, BELT_LOOP),
    "iron_belt": ({"B": "iron", "K": "gold"}, BELT_LOOP),
    "leather_gloves": ({"B": "leather", "K": "rabbit"}, GLOVE),
    "iron_gauntlets": ({"B": "iron", "K": "leather"}, variant(GLOVE, {(6, 6): "*", (9, 6): "*"})),
    "climbers_gloves": ({"B": "rabbit", "K": "copper"}, GLOVE),
    "rabbit_foot_shoes": ({"B": "rabbit", "K": "leather", "F": "feather"},
                          variant(SHOE_SIDE, {(3, 3): "F", (4, 3): "F", (5, 3): "F", (6, 3): "F", (3, 4): "F",
                                              (4, 4): "F"})),
    "running_shoes": ({"B": "feather", "K": "redstone"},
                      variant(SHOE_SIDE, {(6, 9): "r", (7, 9): "r", (8, 10): "r", (9, 10): "r", (10, 10): "r",
                                          (11, 11): "r", (12, 11): "r"})),
    "steadfast_spikes": ({"B": "netherite", "K": "iron"},
                         SHOE_SIDE[:14] + ["...K.K.K.K.K.K..", "................"]),
    "flippers": ({"B": "prismarine", "K": "lapis"}, [
        "................",
        "................",
        "......BBBB......",
        ".....BBBBBB.....",
        ".....BB..BB.....",
        ".....BBBBBB.....",
        "....KKKKKKKK....",
        "...KKKKKKKKKK...",
        "...KKKKKKKKKK...",
        "..KKKKKKKKKKKK..",
        "..KKKKKKKKKKKK..",
        ".KKKKKKKKKKKKKK.",
        ".KKKKKKKKKKKKKK.",
        ".KK.KKK..KKK.KK.",
        "................",
        "................",
    ]),
})


def shade(materials, rows):
    """Vanilla-style pillow shading of a shape grid; returns a 16x16 RGBA image."""
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), [len(r) for r in rows]

    def at(x, y):
        return rows[y][x] if 0 <= x < 16 and 0 <= y < 16 else "."

    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            char = rows[y][x]
            if char == ".":
                continue
            if char in ACCENTS:
                image.putpixel((x, y), ACCENTS[char] + (255,))
                continue
            ramp = RAMPS[materials[char]]
            neighbours = [at(x - 1, y), at(x + 1, y), at(x, y - 1), at(x, y + 1)]
            if "." in neighbours:
                tone = 3                                   # outline against transparency
            elif at(x - 1, y) != char and at(x - 1, y) not in ACCENTS or at(x, y - 1) != char and at(x, y - 1) not in ACCENTS:
                tone = 0                                   # lit edge (top / left)
            elif at(x + 1, y) != char and at(x + 1, y) not in ACCENTS or at(x, y + 1) != char and at(x, y + 1) not in ACCENTS:
                tone = 2                                   # shadow edge (bottom / right)
            elif at(x - 1, y - 1) == "." or at(x + 1, y + 1) == ".":
                tone = 1 if at(x - 1, y - 1) != "." else 0
            else:
                tone = 1 if (x + y) % 7 else 2             # a little texture in large areas
            image.putpixel((x, y), ramp[tone] + (255,))
    return image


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


# Icons imported from other mods (tools/accessories/third_party) – never overwritten here (owner decision 2026-12-07).
THIRD_PARTY = {"diving_goggles", "miners_goggles", "copper_monocle", "leather_gloves", "iron_gauntlets",
               "climbers_gloves", "rabbit_foot_shoes", "flippers", "running_shoes", "steadfast_spikes",
               "shrinking_charm", "feather_circlet", "leather_belt", "rabbit_hide_belt", "golden_belt", "iron_belt",
               "golden_circlet", "diamond_crown"}


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    for name, (rows, main_ramp, second_ramp) in ITEMS.items():
        if name in THIRD_PARTY:
            continue
        assert len(rows) == 16 and all(len(r) == 16 for r in rows), (name, [len(r) for r in rows])
        image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for y, row in enumerate(rows):
            for x, char in enumerate(row):
                if char != ".":
                    image.putpixel((x, y), colour(char, main_ramp, second_ramp) + (255,))
        image.save(OUT / f"{name}.png")
    for name, (materials, rows) in SHADED.items():
        if name not in THIRD_PARTY:
            shade(materials, rows).save(OUT / f"{name}.png")
    print("wrote", len(set(ITEMS) | set(SHADED)), "textures")


if __name__ == "__main__":
    main()
