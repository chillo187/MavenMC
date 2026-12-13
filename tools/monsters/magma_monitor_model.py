"""Geometry of the Magma Monitor (True Monsters), single source for the texture generator, the preview renderer and
the Java layer definition (MagmaMonitorModel.createBodyLayer is generated from this file: gen_magma_monitor.py --java).

Model space like every vanilla entity model: 1 unit = 1 pixel = 1/16 block, y points down, the feet stand on y = 24,
the head points to -z. Parts: (name, parent, pivot, rotation in radians (x, y, z), boxes). A box is
(texU, texV, x, y, z, width, height, depth) relative to the part's pivot, with the vanilla box UV layout.
"""

TEX_W, TEX_H = 128, 64

# Sprawling lizard legs: a thick upper leg leaves the body sideways and slopes down to the knee/elbow, a slimmer
# shin stands upright, a flat foot carries three bone claws. KNEE = atan(3/4): the knee sits 4 px out, 3 px down.
KNEE = 0.6435


def _leg(side, prefix, z):
    """Three parts of one leg; side -1 = right (model -x), +1 = left."""
    upper_box = (0, 30, -6, -2.5, -2.5, 6, 5, 5) if side < 0 else (0, 30, 0, -2.5, -2.5, 6, 5, 5)
    return [
        (prefix + "_leg", "root", (5 * side, 14, z), (0, 0, KNEE * side), [upper_box]),
        (prefix + "_shin", prefix + "_leg", (5 * side, 0, 0), (0, 0, -KNEE * side), [
            (22, 30, -2, -1, -2, 4, 6, 4),
        ]),
        (prefix + "_foot", prefix + "_shin", (0, 5, 0), (0, 0, 0), [
            (108, 45, -2.5, 0, -3, 5, 2, 5),          # foot
            (108, 52, -3, 0.5, -5, 6, 2, 2),         # three big claws
        ]),
    ]


PARTS = [
    # name, parent, pivot (x, y, z), rotation (x, y, z), boxes
    ("body", "root", (0, 12, 3), (0, 0, 0), [
        (0, 0, -6, -5, -10, 12, 10, 20),         # torso
        (68, 45, -2, -8, -7, 4, 3, 4),           # dorsal spike 1
        (104, 5, -1, -10, -6, 2, 2, 2),
        (68, 45, -2, -8, -0.5, 4, 3, 4),         # dorsal spike 2
        (104, 5, -1, -10, 0.5, 2, 2, 2),
        (94, 18, -1.5, -7, 6, 3, 2, 3),          # dorsal spike 3
    ]),
    ("head", "body", (0, -1, -10), (0, 0, 0), [
        (64, 0, -5.5, -6, -9, 11, 9, 9),         # skull
        (0, 45, -5, 3, -6, 10, 2, 6),            # throat
        (64, 18, -4.5, -2, -15, 9, 4, 6),        # upper snout
        (114, 0, -1, -8, -8, 2, 2, 3),           # crest
        (84, 45, -4.5, -3.5, 0.5, 9, 7, 3),      # neck, reaches into the torso (no gap when the head moves)
    ]),
    ("jaw", "head", (0, 2, -6), (0, 0, 0), [
        (32, 45, -4.5, 0, -9, 9, 3, 9),
    ]),
    ("right_horn", "head", (-4, -6, -3), (-0.75, 0, -0.35), [
        (114, 18, -1.5, -4, -1.5, 3, 4, 3),
        (106, 18, -1, -7, -1, 2, 3, 2),
    ]),
    ("left_horn", "head", (4, -6, -3), (-0.75, 0, 0.35), [
        (114, 18, -1.5, -4, -1.5, 3, 4, 3),
        (106, 18, -1, -7, -1, 2, 3, 2),
    ]),
    ("tail", "body", (0, -1, 10), (-0.15, 0, 0), [
        (38, 30, -4, -3, 0, 8, 7, 8),
        (112, 5, -1, -5, 2, 2, 2, 3),            # tail spike
    ]),
    ("tail_mid", "tail", (0, 0.5, 8), (-0.12, 0, 0), [
        (70, 30, -3, -2.5, 0, 6, 5, 8),
        (104, 5, -1, -4.5, 2, 2, 2, 2),          # tail spike
    ]),
    ("tail_tip", "tail_mid", (0, 0.5, 8), (-0.1, 0, 0), [
        (98, 30, -2, -1.5, 0, 4, 3, 7),
        (104, 0, -1, -1, 7, 2, 2, 3),
    ]),
]
PARTS += _leg(-1, "right_front", -2) + _leg(1, "left_front", -2) + _leg(-1, "right_hind", 9) + _leg(1, "left_hind", 9)

# What each texture region shows (for painting): key = (texU, texV).
MATERIAL = {
    (0, 0): "scales", (64, 0): "skull", (0, 45): "throat", (64, 18): "snout", (114, 0): "crest", (32, 45): "jaw",
    (114, 18): "horn", (106, 18): "horn_tip", (38, 30): "scales", (70, 30): "scales", (98, 30): "scales",
    (104, 0): "scales", (0, 30): "leg", (22, 30): "shin", (108, 45): "foot", (108, 52): "claw", (68, 45): "spike", (104, 5): "spike_tip",
    (94, 18): "spike", (112, 5): "spike", (84, 45): "scales",
}

FACES = ("west", "north", "east", "south", "top", "bottom")


def face_regions(box):
    """Texture rectangle (u, v, width, height) of each face, vanilla box UV layout (ModelPart.Cube)."""
    u, v, _, _, _, w, h, d = box
    return {
        "top": (u + d, v, w, d),            # min y (model space) = visible top
        "bottom": (u + d + w, v, w, d),
        "west": (u, v + d, d, h),           # min x
        "north": (u + d, v + d, w, h),      # min z = front
        "east": (u + d + w, v + d, d, h),   # max x
        "south": (u + 2 * d + w, v + d, w, h),
    }


def texel_point(box, face, a, b):
    """Local 3D point (part space) of texel (a, b) inside the face's texture rectangle (centre of the texel)."""
    _, _, x0, y0, z0, w, h, d = box
    x1, y1, z1 = x0 + w, y0 + h, z0 + d
    a, b = a + 0.5, b + 0.5
    if face == "north":
        return (x0 + a, y0 + b, z0)
    if face == "south":
        return (x1 - a, y0 + b, z1)
    if face == "west":
        return (x0, y0 + b, z1 - a)
    if face == "east":
        return (x1, y0 + b, z0 + a)
    if face == "top":
        return (x0 + a, y0, z1 - b)
    return (x0 + a, y1, z1 - b)  # bottom


def face_corners(box, face):
    """Corner points (part space) and their texture coordinates, in the order (u_max,v0),(u0,v0),(u0,v1),(u_max,v1)."""
    _, _, x0, y0, z0, w, h, d = box
    x1, y1, z1 = x0 + w, y0 + h, z0 + d
    v = {
        0: (x0, y0, z0), 1: (x1, y0, z0), 2: (x1, y1, z0), 3: (x0, y1, z0),
        4: (x0, y0, z1), 5: (x1, y0, z1), 6: (x1, y1, z1), 7: (x0, y1, z1),
    }
    order = {
        "top": (5, 4, 0, 1), "bottom": (2, 3, 7, 6), "west": (0, 4, 7, 3),
        "north": (1, 0, 3, 2), "east": (5, 1, 2, 6), "south": (4, 5, 6, 7),
    }[face]
    ru, rv, rw, rh = face_regions(box)[face]
    if face == "bottom":
        # vanilla: polygon(v2, v3, v7, v6) with u0 = left, v0 = v + d, v1 = v
        uv = [(ru + rw, rv + rh), (ru, rv + rh), (ru, rv), (ru + rw, rv)]
    else:
        uv = [(ru + rw, rv), (ru, rv), (ru, rv + rh), (ru + rw, rv + rh)]
    return [v[i] for i in order], uv
