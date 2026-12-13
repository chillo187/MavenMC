"""Mud Blaze (working name) - texture of a blaze made of earth (single source, see monsterkit.py).

Owner 2026-12-13: use the original blaze model and change only the texture; earth/mud attacks instead of fire; a
vanilla poppy on its head. The owner's reference picture shows a blaze of grass-topped dirt with white eyes. So the
game renders the vanilla blaze model (vanilla BlazeModel and model layer) with this texture, and the vanilla poppy
or dandelion block on the head (MudBlazeFlowerLayer, like the iron golem's flower). This file only paints the texture, at the
vanilla texture offsets (head 8 x 8 x 8 at 0/0, the twelve rods 2 x 8 x 2 share 0/16), and previews the blaze.

The reference is one front view at about 12 picture pixels per model pixel, so its colours are read per texel:
the head's front and four rods (median) (`read`), stored in mud_blaze_concept.json.

  python3 tools/monsters/mud_blaze.py                  texture
  python3 tools/monsters/mud_blaze.py read <picture>   read the colours from the reference picture again
  python3 tools/monsters/mud_blaze.py preview [dir]    preview sheets
"""
import json
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import monsterkit as mk  # noqa: E402
from monsterkit import B, Part  # noqa: E402
from PIL import Image  # noqa: E402

NAME = "mud_blaze"
TEX_W, TEX_H = 64, 32
PACKAGE, CLASS = "mudblaze", "MudBlaze"
HERE = Path(__file__).resolve().parent
CONCEPT = HERE / "mud_blaze_concept.json"


def rod_positions(age=0.0):
    """Rest positions of the twelve rods exactly like the vanilla BlazeModel.setupAnim (three rotating rings)."""
    out = []
    f = age * math.pi * -0.1
    for i in range(4):
        out.append((math.cos(f) * 9.0, -2.0 + math.cos((i * 2 + age) * 0.25), math.sin(f) * 9.0))
        f += 1.0
    f = math.pi / 4 + age * math.pi * 0.03
    for i in range(4, 8):
        out.append((math.cos(f) * 7.0, 2.0 + math.cos((i * 2 + age) * 0.25), math.sin(f) * 7.0))
        f += 1.0
    f = 0.47123894 + age * math.pi * -0.05
    for i in range(8, 12):
        out.append((math.cos(f) * 5.0, 11.0 + math.cos((i * 1.5 + age) * 0.5), math.sin(f) * 5.0))
        f += 1.0
    return out


def build(age=0.0):
    """The vanilla blaze mesh with its texture offsets (for the preview)."""
    head = Part("head", "root", (0, 0, 0), boxes=[B(-4, -4, -4, 8, 8, 8, "head")])
    head.boxes[0].u, head.boxes[0].v = 0, 0
    parts = [head]
    for i, (x, y, z) in enumerate(rod_positions(age)):
        rod = Part(f"part{i}", "root", (x, y, z), boxes=[B(0, 0, 0, 2, 8, 2, "rod")])
        rod.boxes[0].u, rod.boxes[0].v = 0, 16
        parts.append(rod)
    return parts


# ---------------------------------------------------------------- reading the reference picture

HEAD_FRONT = (135.5, 134.0, 232.5, 230.0)            # picture box of the head's front face (8 x 8 texels)
RODS = [(70.7, 185.0, 96.0, 279.0), (96.7, 237.7, 121.7, 331.0), (127.7, 328.0, 150.7, 421.0),
        (206.7, 339.0, 230.0, 420.0)]                 # front faces of four rods that nothing covers (2 x 8 texels)
COVERED = {(c, r) for c in (6, 7) for r in (5, 6, 7)}  # head texels hidden behind a rod in the picture
BACKGROUND = 40                                        # the picture's dark background: every channel below this


def _cells(img, box, cols, rows):
    import numpy as np
    x0, y0, x1, y1 = box
    out = []
    for r in range(rows):
        row = []
        for c in range(cols):
            a, b = x0 + (x1 - x0) * c / cols, y0 + (y1 - y0) * r / rows
            e, f = x0 + (x1 - x0) * (c + 1) / cols, y0 + (y1 - y0) * (r + 1) / rows
            m = 0.22   # skip the cell's border: the picture's block edges are shaded
            patch = img[int(b + (f - b) * m):int(f - (f - b) * m) + 1, int(a + (e - a) * m):int(e - (e - a) * m) + 1]
            px = patch.reshape(-1, 3)
            dark = (px.max(axis=1) < BACKGROUND)
            row.append(None if dark.mean() > 0.5 else [int(v) for v in np.median(px[~dark], axis=0)])
        out.append(row)
    return out


def read(path):
    import numpy as np
    img = np.array(Image.open(path).convert("RGB")).astype(int)
    head = _cells(img, HEAD_FRONT, 8, 8)
    for c, r in COVERED:                       # the face is symmetric: take the hidden texels from the other side
        head[r][c] = head[r][7 - c]
    rods = [_cells(img, box, 2, 8) for box in RODS]
    rod = [[[int(v) for v in np.median([g[r][c] for g in rods], axis=0)] for c in range(2)] for r in range(8)]
    CONCEPT.write_text(json.dumps({"head_front": head, "rod_front": rod}) + "\n")


# ---------------------------------------------------------------- texture

def _lift(c, k):
    return tuple(max(0, min(255, int(round(v * k)))) for v in c)


def paint():
    data = json.loads(CONCEPT.read_text())
    head = [[tuple(c) for c in row] for row in data["head_front"]]
    rod = [[tuple(c) for c in row] for row in data["rod_front"]]
    # The picture's light comes from the front: lift the colours a little so the game's own face shading does not
    # make the blaze darker than the picture.
    head = [[_lift(c, 1.08) for c in row] for row in head]
    rod = [[_lift(c, 1.08) for c in row] for row in rod]
    greens = [c for row in head[:2] for c in row]       # the top face: grass only
    dirt = [c for row in head[5:] for c in row]
    img = Image.new("RGBA", (TEX_W, TEX_H), (0, 0, 0, 0))

    def put(x, y, c, a=255):
        img.putpixel((x, y), tuple(c) + (a,))

    eyes = {(1, 3), (2, 3), (5, 3), (6, 3)}       # white and pupil of both eyes (row 3 of the picture)
    regions = mk.face_regions(_box(0, 0, 8, 8, 8))
    for face, (u, v, w, h) in regions.items():
        for b in range(h):
            for a in range(w):
                if face == "north":
                    c = head[b][a]
                elif face in ("west", "east", "south"):
                    # Sides and back: the front's grass edge, then dirt - like a grass block's side.
                    src = a if face != "south" else 7 - a
                    c = head[b][src]
                    if (src, b) in eyes:
                        c = dirt[int(mk.hash01("eye", face, a, b) * len(dirt))]
                    c = _lift(c, 0.97 if face == "south" else 1.0)
                elif face == "top":
                    c = greens[int(mk.hash01("top", a, b) * len(greens))]
                else:
                    c = dirt[int(mk.hash01("bottom", a, b) * len(dirt))]
                put(u + a, v + b, c)
    for face, (u, v, w, h) in mk.face_regions(_box(0, 16, 2, 8, 2)).items():
        for b in range(h):
            for a in range(w):
                if face == "top":
                    c = rod[0][a % 2]
                elif face == "bottom":
                    c = rod[7][a % 2]
                else:
                    c = rod[b][(a + (1 if face in ("east", "south") else 0)) % 2]
                put(u + a, v + b, c)
    return img


def _box(u, v, w, h, d):
    box = B(0, 0, 0, w, h, d, "x")
    box.u, box.v = u, v
    return box


def spawn_egg():
    data = json.loads(CONCEPT.read_text())
    green = [tuple(c) for row in data["head_front"][:3] for c in row]
    dirt = [tuple(c) for row in data["head_front"][5:] for c in row]
    red = (190, 30, 30)
    spots = {(x, y): green[(x + y) % len(green)] for x in range(16) for y in range(16) if y < 4 + (x * 7) % 3}
    spots.update({(7, 1): red, (8, 1): red, (7, 2): (60, 120, 40)})
    return mk.egg_from(NAME, dirt, spots)


def main(argv):
    if "read" in argv:
        read(argv[argv.index("read") + 1])
    parts = build()
    tex = paint()
    folder = mk.ASSETS / "entity" / NAME
    folder.mkdir(parents=True, exist_ok=True)
    tex.save(folder / f"{NAME}.png")
    spawn_egg().save(mk.ASSETS / "item" / f"{NAME}_spawn_egg.png")
    if "preview" in argv:
        i = argv.index("preview")
        out = Path(argv[i + 1] if len(argv) > i + 1 and argv[i + 1] not in ("nojava", "read") else "/tmp/monster_preview")
        out.mkdir(parents=True, exist_ok=True)
        views = [(0, -4), (-40, -14), (-90, -4), (-140, -14), (180, -4), (-50, -55)]
        mk.sheet([mk.render(parts, tex, y * mk.D, p * mk.D, None, 14, (520, 560), None, False, (0, 0, 0), tex_w=TEX_W)
                  for y, p in views], 3).save(out / f"{NAME}_rest.png")
        tex.resize((TEX_W * 8, TEX_H * 8), Image.NEAREST).save(out / f"{NAME}_texture.png")
    print(f"{NAME}: texture for the vanilla blaze model")


if __name__ == "__main__":
    main(sys.argv)
