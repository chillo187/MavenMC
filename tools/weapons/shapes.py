"""Shapes and material palettes for True Weapons' own sprites (spec docs/specs/TRUE_WEAPONS.md section 5).

Since the owner decision of 2026-12-05 the weapons use Epic Fight's and Basic Weapons' models; only weapons that
neither source has (the battle axe) are drawn from these shapes, as a flat sprite. The material colours also seed
the recolouring of materials the sources lack (copper, amethyst).

Every weapon is built upright in model units (16 = one block): grip at the bottom around y = 0..4, tip at the top,
centred on x = 8, z = 8. The display transforms add -45° around z, so the model lies diagonally in the hand like a
vanilla sword sprite (same grip point, same scale as True Combat's test weapons, so hit boxes and trails match).

A box is (x0, y0, z0, x1, y1, z1, part). The part decides the colour: "metal" parts take the material's palette,
the others are fixed (grip leather, wooden shaft, katana wrap).
"""

# Shared hilt: pommel, grip.
def _hilt(grip_top=4.5, grip_bottom=-1.5, pommel=True):
    boxes = [(7.5, grip_bottom, 7.5, 8.5, grip_top, 8.5, "grip")]
    if pommel:
        boxes.append((7, grip_bottom - 1.5, 7, 9, grip_bottom, 9, "pommel"))
    return boxes


def _blade(segments, z0=7.5, z1=8.5):
    """segments: (y0, y1, x0, x1) from the guard up to the tip."""
    return [(x0, y0, z0, x1, y1, z1, "metal") for y0, y1, x0, x1 in segments]


SHAPES = {
    # Short, broad blade, wide guard.
    "dagger": _hilt(4, -1) + [
        (5, 4, 7, 11, 5, 9, "guard"),
    ] + _blade([(5, 12, 6.5, 9.5), (12, 16, 7, 9), (16, 18.5, 7.5, 8.5)]),
    # Long wrapped grip, square tsuba, thin blade with a slight curve.
    "katana": [(7.5, -3, 7.5, 8.5, 4, 8.5, "wrap"), (7.25, -3.5, 7.25, 8.75, -3, 8.75, "pommel")] + [
        (6, 3.75, 6, 10, 4.75, 10, "guard"),
    ] + _blade([(4.75, 10, 7.25, 8.75), (10, 15, 7.5, 9), (15, 19, 7.75, 9.25), (19, 21, 8.25, 9.25)], 7.6, 8.4),
    # Like the katana, stronger curve, smaller guard, longer reach.
    "tachi": [(7.5, -3, 7.5, 8.5, 4, 8.5, "wrap"), (7.25, -3.5, 7.25, 8.75, -3, 8.75, "pommel")] + [
        (6.5, 4, 6.5, 9.5, 4.75, 9.5, "guard"),
    ] + _blade([(4.75, 9, 7.25, 8.75), (9, 13, 7.5, 9), (13, 17, 8, 9.5), (17, 20, 8.5, 10), (20, 21.5, 9, 10)],
               7.6, 8.4),
    # Long crossguard, long grip, straight blade with a raised fuller.
    "longsword": _hilt(4.5, -3) + [
        (3, 4.5, 7, 13, 5.5, 9, "guard"),
    ] + _blade([(5.5, 19, 7, 9), (19, 20.5, 7.5, 8.5)]) + [
        (7.75, 6.5, 7.3, 8.25, 17.5, 8.7, "fuller"),
    ],
    # Broad, heavy blade with a wide guard.
    "greatsword": _hilt(4, -3) + [
        (4, 4, 6.5, 12, 5.5, 9.5, "guard"),
    ] + _blade([(5.5, 17.5, 6, 10), (17.5, 19.5, 6.5, 9.5), (19.5, 20.5, 7, 9)], 7.4, 8.6) + [
        (7.6, 6.5, 7.2, 8.4, 16.5, 8.8, "fuller"),
    ],
    # Wooden shaft, double-bitted head (owner request 2026-12-05): a crescent blade with a bright edge on both sides.
    "battle_axe": [
        (7.5, -4, 7.5, 8.5, 17, 8.5, "shaft"),
        (7, -5, 7, 9, -4, 9, "pommel"),
        (7, 9.5, 7.4, 9, 16.5, 8.6, "guard"),
        (9, 10.5, 7.6, 11, 15.5, 8.4, "metal"),
        (11, 9.5, 7.6, 12.5, 16.5, 8.4, "metal"),
        (12.5, 8.5, 7.6, 13.5, 17.5, 8.4, "metal"),
        (13.5, 8, 7.6, 14.5, 18, 8.4, "edge"),
        (5, 10.5, 7.6, 7, 15.5, 8.4, "metal"),
        (3.5, 9.5, 7.6, 5, 16.5, 8.4, "metal"),
        (2.5, 8.5, 7.6, 3.5, 17.5, 8.4, "metal"),
        (1.5, 8, 7.6, 2.5, 18, 8.4, "edge"),
        (7.25, 16.5, 7.25, 8.75, 18.5, 8.75, "guard"),
    ],
    # Wooden shaft with a metal band, block head with darker striking faces.
    "hammer": [
        (7.5, -2, 7.5, 8.5, 15, 8.5, "shaft"),
        (7.25, -3, 7.25, 8.75, -2, 8.75, "pommel"),
        (7.25, 12, 7.25, 8.75, 13, 8.75, "metal"),
        (4.5, 15, 6, 11.5, 20, 10, "metal"),
        (3.5, 15.5, 6.5, 4.5, 19.5, 9.5, "edge"),
        (11.5, 15.5, 6.5, 12.5, 19.5, 9.5, "edge"),
    ],
    # Leather grip, body that thickens towards the top, studs.
    "club": _hilt(4, -2) + [
        (7, 4, 7, 9, 9, 9, "metal"),
        (6.5, 9, 6.5, 9.5, 15, 9.5, "metal"),
        (6.25, 15, 6.25, 9.75, 19, 9.75, "metal"),
        (6.75, 19, 6.75, 9.25, 20, 9.25, "metal"),
        (5.5, 11, 7.5, 6.5, 12, 8.5, "edge"),
        (9.5, 13, 7.5, 10.5, 14, 8.5, "edge"),
        (7.5, 16, 5.25, 8.5, 17, 6.25, "edge"),
        (5.25, 17, 7.5, 6.25, 18, 8.5, "edge"),
        (9.75, 17.5, 7.5, 10.75, 18.5, 8.5, "edge"),
        (7.5, 12.5, 9.5, 8.5, 13.5, 10.5, "edge"),
    ],
}

# Material palettes: base colour of the "metal" parts; "edge" is a lighter, "guard" a darker variant.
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
FIXED = {
    "grip": (92, 58, 34),
    "wrap": (40, 40, 56),
    "shaft": (122, 90, 53),
    "pommel": None,  # guard colour
}


def _shade(color, factor):
    return tuple(max(0, min(255, round(c * factor))) for c in color)


def part_color(part, material):
    base = MATERIALS[material]
    if part in ("metal",):
        return base
    if part == "edge":
        return tuple(min(255, round(c + (255 - c) * 0.35)) for c in base)
    if part == "fuller":
        return _shade(base, 0.82)
    if part in ("guard", "pommel"):
        # Wooden and stone weapons get an iron-free look: guard in the weapon's own material, darker.
        return _shade(base, 0.72)
    return FIXED[part]


# Vanilla sword sprites: the hand holds the grip at about (3.5, 3.5) and the tip is about 17 units further along the
# diagonal. True Combat's test weapons (whose transforms we reuse) were sized on that sprite, so every model is
# stretched along y until grip-to-tip is the same; hit boxes and trails then match the blade.
GRIP_TO_TIP = 17.5


def _normalized(boxes):
    grips = [b for b in boxes if b[6] in ("grip", "wrap")]
    centre = (grips[0][1] + grips[0][4]) / 2 if grips else 1.0
    factor = GRIP_TO_TIP / (max(b[4] for b in boxes) - centre)
    return [(x0, round(centre + (y0 - centre) * factor, 3), z0, x1, round(centre + (y1 - centre) * factor, 3), z1, p)
            for x0, y0, z0, x1, y1, z1, p in boxes]


SHAPES = {name: boxes if name == "battle_axe" else _normalized(boxes) for name, boxes in SHAPES.items()}
