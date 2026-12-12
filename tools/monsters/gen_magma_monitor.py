"""Generates the Magma Monitor textures of True Monsters from the owner's concept sheet (colour palette and look):

  magma_monitor.png       base texture (128 x 64, vanilla box UV layout of magma_monitor_model.py)
  magma_monitor_glow.png  emissive layer: lava cracks, eyes and the glow deep in the throat (pulses in game)
  magma_monitor_spawn_egg.png  16 x 16 spawn egg in the egg shape of the repository's other spawn eggs

The lava cracks are the borders of a 3D cell pattern evaluated at each texel's position on the posed model, so the
cracks run on across box edges and from one part into the next. Deterministic (fixed seed).

Usage: python3 tools/monsters/gen_magma_monitor.py [--java]   (--java prints MagmaMonitorModel.createBodyLayer)
"""
import math
import random
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import magma_monitor_model as mm  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "minecraft/mods/monsters/src/main/resources/assets/true_monsters/textures"

# Palette sampled from the concept sheet's colour swatches.
BASALT = [(64, 62, 69), (74, 71, 78), (84, 80, 87), (95, 90, 97), (106, 101, 107)]
CHARCOAL = [(38, 34, 36), (46, 41, 43), (55, 49, 51), (63, 56, 58)]
LAVA = (251, 108, 3)
LAVA_HI = (253, 140, 8)
LAVA_CORE = (255, 186, 40)
EMBER = (199, 37, 39)
EMBER_DARK = (146, 30, 32)
BONE = (232, 214, 177)
BONE_HI = (242, 230, 202)
BONE_DARK = (205, 186, 148)
BONE_DEEP = (176, 156, 120)
EYE = (251, 214, 22)
EYE_HI = (255, 244, 140)
ASH = (216, 178, 141)
ASH_DARK = (196, 154, 121)
ASH_HI = (228, 196, 160)
BLACK = (18, 18, 18)
BLACK_2 = (31, 27, 27)


def mat_mul(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(4)) for j in range(4)] for i in range(4)]


def part_matrix(pivot, rot):
    """ModelPart.translateAndRotate: translate(pivot) * rotationZYX(z, y, x)."""
    x, y, z = rot
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    rx = [[1, 0, 0, 0], [0, cx, -sx, 0], [0, sx, cx, 0], [0, 0, 0, 1]]
    ry = [[cy, 0, sy, 0], [0, 1, 0, 0], [-sy, 0, cy, 0], [0, 0, 0, 1]]
    rz = [[cz, -sz, 0, 0], [sz, cz, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]]
    t = [[1, 0, 0, pivot[0]], [0, 1, 0, pivot[1]], [0, 0, 1, pivot[2]], [0, 0, 0, 1]]
    return mat_mul(t, mat_mul(rz, mat_mul(ry, rx)))


def world_matrices(parts=None, extra=None):
    """Model-space matrix of every part; extra = {name: (dx, dy, dz, rx, ry, rz)} offsets like an animation."""
    parts = parts or mm.PARTS
    extra = extra or {}
    by_name = {p[0]: p for p in parts}
    cache = {"root": [[1, 0, 0, 0], [0, 1, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]]}

    def get(name):
        if name not in cache:
            _, parent, pivot, rot, _ = by_name[name]
            e = extra.get(name, (0, 0, 0, 0, 0, 0))
            m = part_matrix((pivot[0] + e[0], pivot[1] + e[1], pivot[2] + e[2]),
                            (rot[0] + e[3], rot[1] + e[4], rot[2] + e[5]))
            cache[name] = mat_mul(get(parent), m)
        return cache[name]

    return {p[0]: get(p[0]) for p in parts}


def apply(m, p):
    return tuple(m[i][0] * p[0] + m[i][1] * p[1] + m[i][2] * p[2] + m[i][3] for i in range(3))


class Cells:
    """3D cell pattern: cracks are where the two nearest cell seeds are about equally far away."""

    def __init__(self, seed, spacing):
        rnd = random.Random(seed)
        self.spacing = spacing
        self.seeds = {}
        for gx in range(-6, 7):
            for gy in range(-3, 9):
                for gz in range(-8, 14):
                    self.seeds[(gx, gy, gz)] = (
                        (gx + rnd.random()) * spacing, (gy + rnd.random()) * spacing, (gz + rnd.random()) * spacing,
                        rnd.random())

    def cell(self, p):
        """(id, shade) of the cell the point lies in."""
        g = tuple(math.floor(c / self.spacing) for c in p)
        best = None
        for dx in (-1, 0, 1):
            for dy in (-1, 0, 1):
                for dz in (-1, 0, 1):
                    key = (g[0] + dx, g[1] + dy, g[2] + dz)
                    s = self.seeds.get(key)
                    if s:
                        d = math.dist(p, s[:3])
                        if best is None or d < best[0]:
                            best = (d, key, s[3])
        return best[1], best[2]

    def query(self, p):
        """(distance to the nearest cell border, shade of the cell): exact distance to the bisecting plane."""
        g = tuple(math.floor(c / self.spacing) for c in p)
        near = []
        for dx in (-1, 0, 1):
            for dy in (-1, 0, 1):
                for dz in (-1, 0, 1):
                    s = self.seeds.get((g[0] + dx, g[1] + dy, g[2] + dz))
                    if s:
                        near.append((math.dist(p, s[:3]), s))
        near.sort(key=lambda e: e[0])
        d1, s1 = near[0]
        border = min((d * d - d1 * d1) / (2 * math.dist(s[:3], s1[:3])) for d, s in near[1:5])
        return border, s1[3]


def paint():
    rnd = random.Random(187)
    base = Image.new("RGBA", (mm.TEX_W, mm.TEX_H), (0, 0, 0, 0))
    glow = Image.new("RGBA", (mm.TEX_W, mm.TEX_H), (0, 0, 0, 0))
    cells = Cells(26, 17.0)
    mats = world_matrices()
    painted = set()

    def put(img, x, y, c, a=255):
        img.putpixel((x, y), (c[0], c[1], c[2], a))

    for name, _, _, _, boxes in mm.PARTS:
        m = mats[name]
        for box in boxes:
            key = (box[0], box[1])
            if key in painted:
                continue
            painted.add(key)
            material = mm.MATERIAL[key]
            for face, (fu, fv, fw, fh) in mm.face_regions(box).items():
                normal = NORMAL_AXIS[face]
                for b in range(fh):
                    for a in range(fw):
                        x, y = fu + a, fv + b
                        local = mm.texel_point(box, face, a, b)
                        world = apply(m, local)
                        info = quantum(cells, m, local, normal, key, face)
                        color, light = texel(material, face, box, a, b, fw, fh, local, world, info, rnd)
                        if color is None:
                            continue
                        put(base, x, y, color)
                        if light:
                            put(glow, x, y, light)
    return base, glow


NORMAL_AXIS = {"west": 0, "east": 0, "top": 1, "bottom": 1, "north": 2, "south": 2}
QUANTUM = 2  # the concept's chunky pixels: colours and cracks are painted in 2 x 2 texel squares


class Cells2D:
    """Flat cell pattern for the faces that look along one world axis (seeded per axis, so neighbouring coplanar
    faces like the torso's and the tail's flanks continue each other). Only some cell borders crack (open, branching
    cracks like the concept instead of closed tiles)."""

    def __init__(self, seed, spacing, keep):
        rnd = random.Random(seed)
        self.spacing = spacing
        self.keep = keep
        self.seed = seed
        self.seeds = {(gx, gy): ((gx + 0.15 + rnd.random() * 0.7) * spacing,
                                 (gy + 0.15 + rnd.random() * 0.7) * spacing, rnd.random())
                      for gx in range(-8, 12) for gy in range(-8, 12)}

    def cell(self, u, v):
        g = (math.floor(u / self.spacing), math.floor(v / self.spacing))
        best = None
        for dx in (-1, 0, 1):
            for dy in (-1, 0, 1):
                key = (g[0] + dx, g[1] + dy)
                s = self.seeds[key]
                d = (u - s[0]) ** 2 + (v - s[1]) ** 2
                if best is None or d < best[0]:
                    best = (d, key, s[2])
        return best[1], best[2]

    def cracks_between(self, a, b):
        pair = tuple(sorted((a, b)))
        return random.Random(f"{self.seed}{pair}").random() < self.keep


FACE_CELLS = [Cells2D(100 + axis, 11.0, 0.62) for axis in range(3)]


def _project(m, centre, normal):
    """World point of a local point, and the two world axes of the face plane."""
    world = apply(m, centre)
    n = [m[i][normal] for i in range(3)]
    k = max(range(3), key=lambda i: abs(n[i]))
    axes = [i for i in range(3) if i != k]
    return world, k, axes


def quantum(cells, m, local, normal, key, face):
    """Cell, crack flag and a colour random source shared by the 2 x 2 texel square the texel belongs to. A square
    is a crack if the next square along the face lies in another cell and that border cracks."""
    q = [math.floor(c / QUANTUM) for c in local]
    centre = [(q[i] + 0.5) * QUANTUM for i in range(3)]
    centre[normal] = local[normal]
    world, k, axes = _project(m, centre, normal)
    pattern = FACE_CELLS[k]
    cell_id, shade = pattern.cell(world[axes[0]], world[axes[1]])
    crack = False
    rim = False
    for axis in range(3):
        if axis == normal:
            continue
        for step, flag in ((QUANTUM, "crack"), (-QUANTUM, "rim")):
            nb = list(centre)
            nb[axis] += step
            w = apply(m, nb)
            other = pattern.cell(w[axes[0]], w[axes[1]])[0]
            if other != cell_id and pattern.cracks_between(other, cell_id):
                if flag == "crack":
                    crack = True
                else:
                    rim = True
    seed = f"{key}{face}{q[0]},{q[1]},{q[2]}"
    return {"crack": crack, "rim": rim and not crack, "shade": shade, "rq": random.Random(seed)}


def scale_texel(face, world, info, rnd, belly_y=15.8, cracks=True):
    """Basalt scales like the concept: chunky mottled greys in plates (some charcoal), lava cracks with yellow-hot
    spots and ember-red stretches, a dark rim on one side of the cracks, a glowing orange-red band along the lower
    flank and an ash-beige belly with orange scute lines."""
    rq = info["rq"]
    if face == "bottom" and belly_y < 50:
        if int(math.floor(world[2] / QUANTUM)) % 2 == 0:
            return (LAVA_HI if rq.random() < 0.6 else LAVA), None
        return rq.choice([ASH, ASH, ASH_HI, ASH_DARK]), None
    if face != "top" and world[1] > belly_y - 0.4:
        # Lower flank: glowing band, orange with ember red (concept side view).
        c = rq.choice([LAVA, LAVA, LAVA_HI, EMBER])
        return c, c
    if cracks and info["crack"]:
        r = rq.random()
        c = LAVA_CORE if r < 0.12 else (EMBER if r < 0.2 else (LAVA_HI if r < 0.45 else LAVA))
        return c, c
    if cracks and info["rim"] and rq.random() < 0.35:
        return CHARCOAL[0], None
    palette = CHARCOAL if info["shade"] < 0.28 else BASALT
    centre = len(palette) / 2 - 0.5 + (0.6 if face == "top" else 0)
    i = min(len(palette) - 1, max(0, round(rq.gauss(centre, 1.1))))
    return palette[i], None


def bone_texel(face, b, fh, rnd, tip=False):
    if face == "top":
        return BONE_HI, None
    if face == "bottom":
        return BONE_DEEP, None
    rows = [BONE_HI, BONE, BONE, BONE_DARK, BONE_DEEP] if not tip else [BONE_HI, BONE_HI, BONE]
    c = rows[min(len(rows) - 1, int(b * len(rows) / max(1, fh)))]
    if rnd.random() < 0.12:
        c = BONE_DARK
    return c, None


def texel(material, face, box, a, b, fw, fh, local, world, info, rnd):
    _, _, x0, y0, z0, w, h, d = box
    if material == "scales":
        # The tail tip's end cap and segment fronts stay scale coloured; cracks everywhere else.
        return scale_texel(face, world, info, rnd)
    if material in ("leg", "shin"):
        if face == "bottom":
            return CHARCOAL[0], None
        return scale_texel(face, world, info, rnd, belly_y=99, cracks=material == "leg" or info["rq"].random() < 0.6)
    if material == "foot":
        if face == "top":
            return scale_texel(face, world, info, rnd, belly_y=99, cracks=False)
        return rnd.choice(CHARCOAL[:3]), None
    if material == "claw":
        # Three big claws in one box: a dark seam between them, lighter tips.
        lx = local[0] - x0
        if face in ("north", "bottom") and lx in (1.5, 3.5):
            return BONE_DEEP, None
        return bone_texel(face, b, fh, rnd, tip=True)
    if material in ("horn", "spike"):
        return bone_texel(face, b, fh, rnd)
    if material in ("horn_tip", "spike_tip"):
        return bone_texel(face, b, fh, rnd, tip=True)
    if material == "crest":
        c = EMBER if face != "top" else LAVA
        return c, (LAVA if face == "top" else None)
    if material == "throat":
        if face == "bottom":
            return rnd.choice([ASH, ASH_HI, ASH_DARK]), None
        return rnd.choice([LAVA, LAVA_HI, EMBER]), None
    if material == "jaw":
        if face == "top":
            # Mouth floor: teeth along the front and the sides, a hot glow deep in the throat.
            if b == fh - 1 or a == 0 or a == fw - 1:
                return (BONE if (a + b) % 2 == 0 else BONE_DARK), None
            if b < 3 and 1 < a < fw - 2:
                return LAVA_HI, LAVA
            return (BLACK if rnd.random() < 0.7 else BLACK_2), None
        if face == "bottom":
            return rnd.choice([ASH, ASH_HI, ASH_DARK]), None
        # Lower jaw glows orange like the concept, a darker line at the lip, ember red towards the throat.
        if b == 0:
            return EMBER_DARK, None
        c = LAVA if (a + b) % 3 else LAVA_HI
        if face in ("west", "east") and ((fw - 1 - a) if face == "west" else a) > fw - 3:
            c = EMBER
        return c, None
    if material == "snout":
        if face == "bottom":
            if b == 0 or a == 0 or a == fw - 1:
                return (BONE if (a + b) % 2 == 0 else BONE_DARK), None
            return BLACK, None
        if face == "north":
            # Dark snout front with two black nostrils (concept front view).
            if b == 1 and a in (1, 2, fw - 3, fw - 2):
                return BLACK, None
            return (CHARCOAL[2] if b < 2 else CHARCOAL[1]), None
        return scale_texel(face, world, info, rnd, belly_y=99, cracks=face == "top" and info["rq"].random() < 0.5)
    if material == "skull":
        # Big glowing eyes on the front corners (3 x 2), continued on the sides, an orange glow under them.
        front = face == "north"
        side_index = ((fw - 1 - a) if face == "west" else a) if face in ("west", "east") else None
        in_eye_col = (front and (a <= 2 or a >= fw - 3)) or (side_index is not None and side_index <= 2)
        if in_eye_col and b in (1, 2):
            hot = (b == 1 and (a in (1, fw - 2) if front else side_index == 1))
            eye = EYE_HI if hot else EYE
            return eye, eye
        if in_eye_col and b == 3:
            return LAVA, LAVA
        if (front or side_index is not None) and b == 0:
            return CHARCOAL[0], None  # brow
        if front:
            return scale_texel(face, world, info, rnd, belly_y=99, cracks=False)
        return scale_texel(face, world, info, rnd, belly_y=99)
    raise ValueError(material)


def spawn_egg():
    """16 x 16 egg in the shape and shading style of the repository's spawn eggs: basalt shell, lava spots."""
    shape = [
        "......####......",
        ".....######.....",
        "....########....",
        "...##########...",
        "...##########...",
        "..############..",
        "..############..",
        ".##############.",
        ".##############.",
        ".##############.",
        ".##############.",
        ".##############.",
        ".##############.",
        "..############..",
        "...##########...",
        ".....######.....",
    ]
    spots = {(6, 3), (7, 3), (9, 5), (4, 7), (5, 7), (5, 8), (10, 8), (11, 8), (11, 9), (7, 10), (8, 10), (8, 11),
             (3, 11), (12, 12), (6, 13), (7, 13)}
    core = {(7, 3), (5, 7), (11, 8), (8, 10)}
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(shape):
        for x, ch in enumerate(row):
            if ch != "#":
                continue
            left = x == 0 or row[x - 1] != "#"
            right = x == 15 or row[x + 1] != "#"
            top = y == 0 or shape[y - 1][x] != "#"
            bottom = y == 15 or shape[y + 1][x] != "#"
            if right or bottom:
                c = BLACK
            elif left or top:
                c = CHARCOAL[0]
            elif (x, y) in core:
                c = LAVA_CORE
            elif (x, y) in spots:
                c = LAVA
            elif x <= 3 or y <= 3:
                c = BASALT[4]
            elif x >= 12 or y >= 13:
                c = BASALT[0]
            else:
                c = BASALT[2] if (x * 7 + y * 3) % 5 else BASALT[1]
            img.putpixel((x, y), c + (255,))
    return img


def java_layer():
    lines = ["        MeshDefinition mesh = new MeshDefinition();", "        PartDefinition root = mesh.getRoot();"]
    var = {"root": "root"}
    for name, parent, pivot, rot, boxes in mm.PARTS:
        v = "".join(w.capitalize() if i else w for i, w in enumerate(name.split("_")))
        var[name] = v
        cubes = "CubeListBuilder.create()"
        for (u, tv, x, y, z, w, h, d) in boxes:
            cubes += f"\n                .texOffs({u}, {tv}).addBox({f(x)}, {f(y)}, {f(z)}, {w}, {h}, {d})"
        pose = (f"PartPose.offsetAndRotation({f(pivot[0])}, {f(pivot[1])}, {f(pivot[2])}, "
                f"{f(rot[0])}, {f(rot[1])}, {f(rot[2])})") if any(rot) else \
            f"PartPose.offset({f(pivot[0])}, {f(pivot[1])}, {f(pivot[2])})"
        lines.append(f"        PartDefinition {v} = {var[parent]}.addOrReplaceChild(\"{name}\", {cubes},\n"
                     f"                {pose});")
    lines.append(f"        return LayerDefinition.create(mesh, {mm.TEX_W}, {mm.TEX_H});")
    return "\n".join(lines)


def f(x):
    return f"{float(x)}F"


if __name__ == "__main__":
    if "--java" in sys.argv:
        print(java_layer())
        sys.exit(0)
    base, glow = paint()
    out = ASSETS / "entity/magma_monitor"
    out.mkdir(parents=True, exist_ok=True)
    base.save(out / "magma_monitor.png")
    glow.save(out / "magma_monitor_glow.png")
    (ASSETS / "item").mkdir(parents=True, exist_ok=True)
    spawn_egg().save(ASSETS / "item/magma_monitor_spawn_egg.png")
    print("textures written to", out)
