"""Training dummy look (owner 2026-12-06: own look, not the MmmMmmMmmMmm one): a burlap sack with a sewn face and a
target on the chest on a wooden post with a crossbar for arms, standing on a wooden base. Drawn here in code, so the
textures are reproducible; called by generate_assets.py.

Entity texture 64×64, laid out for TrainingDummyModel (vanilla box UV layout):
  base 12×1×12 at (0,0), post 2×13×2 at (48,0), body 8×12×4 at (0,16), head 8×8×8 at (24,16), bar 20×2×2 at (0,32).
"""
import random

from PIL import Image

WOOD = [(74, 50, 28), (92, 63, 36), (107, 74, 43), (120, 84, 50)]
BURLAP = [(150, 120, 74), (166, 135, 86), (181, 150, 98), (194, 164, 110)]
STITCH = (88, 62, 36)
RED = (178, 34, 34)
WHITE = (232, 224, 205)


def _box_faces(u, v, w, h, d):
    """Vanilla cube UV layout: name -> (x, y, width, height)."""
    return {
        "top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h),
    }


def _fill(image, rect, palette, rng, grain):
    x0, y0, w, h = rect
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            if grain == "wood":  # streaks along the length
                shade = (x * 7 + (y // 3) * 3 + rng.randint(0, 2)) % len(palette)
            else:  # burlap weave
                shade = ((x + y) % 2) * 2 + rng.randint(0, 1)
            image.putpixel((x, y), palette[min(shade, len(palette) - 1)] + (255,))


def _box(image, uvwhd, palette, rng, grain):
    faces = _box_faces(*uvwhd)
    for rect in faces.values():
        _fill(image, rect, palette, rng, grain)
    return faces


def entity_texture():
    rng = random.Random(1206)
    image = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    _box(image, (0, 0, 12, 1, 12), WOOD, rng, "wood")
    _box(image, (48, 0, 2, 13, 2), WOOD, rng, "wood")
    _box(image, (0, 32, 20, 2, 2), WOOD, rng, "wood")
    body = _box(image, (0, 16, 8, 12, 4), BURLAP, rng, "burlap")
    head = _box(image, (24, 16, 8, 8, 8), BURLAP, rng, "burlap")
    # Seams: a stitched line around the waist and the neck.
    for name in ("front", "back", "left", "right"):
        x0, y0, w, h = body[name]
        for x in range(x0, x0 + w, 2):
            image.putpixel((x, y0 + 8), STITCH + (255,))
        x0, y0, w, h = head[name]
        for x in range(x0, x0 + w, 2):
            image.putpixel((x, y0 + h - 1), STITCH + (255,))
    # Target on the chest (front face of the body, 8×12).
    x0, y0, _, _ = body["front"]
    cx, cy = x0 + 4, y0 + 4
    for y in range(y0, y0 + 8):
        for x in range(x0, x0 + 8):
            dist = ((x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2) ** 0.5
            if dist <= 1.2:
                image.putpixel((x, y), RED + (255,))
            elif dist <= 2.3:
                image.putpixel((x, y), WHITE + (255,))
            elif dist <= 3.4:
                image.putpixel((x, y), RED + (255,))
    # Sewn face: two stitched crosses as eyes and a stitched mouth (front face of the head, 8×8).
    x0, y0, _, _ = head["front"]
    for ex in (x0 + 1, x0 + 4):
        for dx, dy in ((0, 0), (2, 0), (1, 1), (0, 2), (2, 2)):
            image.putpixel((ex + dx, y0 + 1 + dy), STITCH + (255,))
    for x in range(x0 + 2, x0 + 6):
        image.putpixel((x, y0 + 5 + (x % 2)), STITCH + (255,))
    return image


def item_texture():
    """16×16 inventory icon: the dummy seen from the front."""
    rng = random.Random(612)
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    _fill(image, (5, 15, 6, 1), WOOD, rng, "wood")         # base
    _fill(image, (7, 11, 2, 4), WOOD, rng, "wood")         # post
    _fill(image, (2, 6, 12, 1), WOOD, rng, "wood")         # crossbar (arms)
    _fill(image, (5, 5, 6, 6), BURLAP, rng, "burlap")      # body
    _fill(image, (5, 0, 6, 5), BURLAP, rng, "burlap")      # head
    for x, y in ((6, 2), (9, 2), (7, 3), (8, 3)):         # eyes and mouth
        image.putpixel((x, y), STITCH + (255,))
    for x, y in ((7, 7), (8, 7), (7, 8), (8, 8)):         # target
        image.putpixel((x, y), RED + (255,))
    for x, y in ((6, 7), (9, 8), (7, 9), (8, 6)):
        image.putpixel((x, y), WHITE + (255,))
    return image
