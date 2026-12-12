"""Generates the animated portal surface textures (water, lava, end) in every portal colour.

Run from this folder: python3 gen_surface_textures.py
The "vanilla" colour keeps the natural look; the other colours tint it. Output goes to the mod's block textures.
"""
import math
import os
import random

from PIL import Image

N, F = 16, 32
OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "true_portals", "textures", "block")
COLORS = {
    "white": 0xF9FFFE, "orange": 0xF9801D, "magenta": 0xC74EBD, "light_blue": 0x3AB3DA, "yellow": 0xFED83D,
    "lime": 0x80C71F, "pink": 0xF38BAA, "gray": 0x474F52, "light_gray": 0x9D9D97, "cyan": 0x169C9C,
    "blue": 0x3C44AA, "brown": 0x835432, "green": 0x5E7C16, "red": 0xB02E26, "black": 0x1D1D21,
}


def waves(seed, k):
    r = random.Random(seed)
    return [(r.randint(1, 3), r.randint(-3, 3), r.uniform(0, 6.28), r.choice([1, -1, 2, -2])) for _ in range(k)]


def field(ws, x, y, f):
    return sum(math.sin(2 * math.pi * (a * x + b * y) / N + 2 * math.pi * s * f / F + p) for a, b, p, s in ws) / len(ws)


W, L1, L2, E = waves(1, 5), waves(2, 4), waves(3, 3), waves(4, 3)
random.seed(7)
STARS = [(random.randrange(N), random.randrange(N), random.randrange(F),
          random.choice([(170, 220, 210), (120, 170, 230), (220, 230, 255), (90, 200, 160)])) for _ in range(18)]


def rgb(c):
    return ((c >> 16) & 255) / 255, ((c >> 8) & 255) / 255, (c & 255) / 255


def water(x, y, f, tint):
    v = (field(W, x, y, f) + 1) / 2
    a = int(170 + 50 * v)
    if tint is None:
        return int(30 + 60 * v), int(80 + 90 * v), int(190 + 60 * v), a
    r, g, b = rgb(tint)
    k = 0.55 + 0.6 * v
    return tuple(min(255, int(255 * c * k + 25 * v)) for c in (r, g, b)) + (a,)


def lava(x, y, f, tint):
    v = (field(L1, x, y, f) + 1) / 2
    c = (field(L2, x, y, f) + 1) / 2
    t = min(1, v * 0.8 + c * 0.4)
    if tint is None:
        return int(170 + 85 * t), int(40 + 150 * t ** 1.5), int(10 + 40 * t ** 3), 255
    r, g, b = rgb(tint)
    hot = t ** 3 * 0.55
    return tuple(min(255, int(255 * (cc * (0.45 + 0.65 * t) * (1 - hot) + hot))) for cc in (r, g, b)) + (255,)


def end(x, y, f, tint):
    v = (field(E, x, y, f) + 1) / 2
    if tint is None:
        base = (8 + 12 * v, 14 + 22 * v, 22 + 26 * v)
    else:
        r, g, b = rgb(tint)
        base = tuple(10 + (40 + 60 * v) * cc for cc in (r, g, b))
    out = list(base)
    for sx, sy, sp, col in STARS:
        if sx == x and sy == y:
            tw = (math.cos(2 * math.pi * (f - sp) / F) + 1) / 2
            target = col if tint is None else tuple(int(255 * (0.5 + 0.5 * cc)) for cc in rgb(tint))
            out = [c0 + (c1 - c0) * tw for c0, c1 in zip(out, target)]
    return tuple(int(c) for c in out) + (255,)


def make(name, fn, tint):
    img = Image.new("RGBA", (N, N * F))
    for f in range(F):
        for y in range(N):
            for x in range(N):
                img.putpixel((x, f * N + y), fn(x, y, f, tint))
    img.save(os.path.join(OUT, name + ".png"))
    with open(os.path.join(OUT, name + ".png.mcmeta"), "w") as meta:
        meta.write('{\n  "animation": {\n    "frametime": 2\n  }\n}\n')


for surface, fn in (("water", water), ("lava", lava), ("end", end)):
    make("portal_" + surface, fn, None)
    for color, value in COLORS.items():
        make("portal_" + surface + "_" + color, fn, value)
