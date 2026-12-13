"""monsterkit – shared tooling for True Monsters (one model definition per monster drives everything).

A monster's Python file defines its parts (cuboids, vanilla model space), paints its textures and defines its keyframe
animations. This kit turns that single source into: the packed texture layout, the Java layer definition
(createBodyLayer), the Java animation class, and software previews of any animation frame (same matrices, UV mapping and
interpolation as the game), so model, texture and animations are checked against the concept before a game test.

Model space like every vanilla entity model: 1 unit = 1 pixel = 1/16 block, y points down, the feet stand on y = 24,
the head points to -z; a part's pivot is relative to its parent.
"""
import hashlib
import math
import struct
import textwrap
from dataclasses import dataclass, field

import numpy as np
from PIL import Image

D = math.pi / 180
FACES = ("west", "north", "east", "south", "top", "bottom")
NORMAL_AXIS = {"west": 0, "east": 0, "top": 1, "bottom": 1, "north": 2, "south": 2}
# Unit steps of the texture axes (a, b) in box space for every face (see texel_point).
FACE_AXES = {"north": ((1, 0, 0), (0, 1, 0)), "south": ((-1, 0, 0), (0, 1, 0)), "west": ((0, 0, -1), (0, 1, 0)),
             "east": ((0, 0, 1), (0, 1, 0)), "top": ((1, 0, 0), (0, 0, -1)), "bottom": ((1, 0, 0), (0, 0, -1))}


@dataclass
class Box:
    x: float
    y: float
    z: float
    w: int
    h: int
    d: int
    mat: str
    skin: str = None  # boxes with the same skin share one texture area (same size required)
    grow: tuple = (0.0, 0.0, 0.0)  # CubeDeformation: the cuboid grows by this on each side, the texture stays
    u: int = -1
    v: int = -1


@dataclass
class Part:
    name: str
    parent: str
    pivot: tuple
    rot: tuple = (0.0, 0.0, 0.0)
    boxes: list = field(default_factory=list)


def B(x, y, z, w, h, d, mat, skin=None, grow=(0.0, 0.0, 0.0)):
    return Box(x, y, z, w, h, d, mat, skin, grow)


# ---------------------------------------------------------------- deterministic hashing

def hash01(*key):
    """Deterministic float in [0, 1) for any key (Python's own hash is randomised per run)."""
    digest = hashlib.blake2b(repr(key).encode(), digest_size=8).digest()
    return struct.unpack("<Q", digest)[0] / 2 ** 64


class Voronoi3:
    """3D cell pattern with lazily generated seeds (one jittered seed per grid cell)."""

    def __init__(self, seed, spacing, offset=(0.0, 0.0, 0.0)):
        self.seed, self.spacing, self.offset, self.cache = seed, spacing, offset, {}

    def _seed(self, g):
        s = self.cache.get(g)
        if s is None:
            s = tuple((g[i] + 0.08 + 0.84 * hash01(self.seed, g, i)) * self.spacing for i in range(3))
            self.cache[g] = s
        return s

    def cell(self, p):
        p = (p[0] + self.offset[0], p[1] + self.offset[1], p[2] + self.offset[2])
        g = tuple(math.floor(c / self.spacing) for c in p)
        best, best_d = None, 1e18
        for dx in (-1, 0, 1):
            for dy in (-1, 0, 1):
                for dz in (-1, 0, 1):
                    key = (g[0] + dx, g[1] + dy, g[2] + dz)
                    s = self._seed(key)
                    d = (p[0] - s[0]) ** 2 + (p[1] - s[1]) ** 2 + (p[2] - s[2]) ** 2
                    if d < best_d:
                        best, best_d = key, d
        return best


# ---------------------------------------------------------------- transforms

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


def matrices(parts, pose=None):
    """Model-space matrix of every part; pose = {name: (dx, dy, dz, rx, ry, rz)} offsets like an animation."""
    pose = pose or {}
    by_name = {p.name: p for p in parts}
    cache = {"root": [[1, 0, 0, 0], [0, 1, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]]}

    def get(name):
        if name not in cache:
            p = by_name[name]
            e = pose.get(name, (0, 0, 0, 0, 0, 0))
            m = part_matrix((p.pivot[0] + e[0], p.pivot[1] + e[1], p.pivot[2] + e[2]),
                            (p.rot[0] + e[3], p.rot[1] + e[4], p.rot[2] + e[5]))
            cache[name] = mat_mul(get(p.parent), m)
        return cache[name]

    return {p.name: get(p.name) for p in parts}


def apply(m, p):
    return tuple(m[i][0] * p[0] + m[i][1] * p[1] + m[i][2] * p[2] + m[i][3] for i in range(3))


# ---------------------------------------------------------------- vanilla box UV layout (ModelPart.Cube)

def face_regions(box):
    """Texture rectangle (u, v, width, height) of each face."""
    u, v, w, h, d = box.u, box.v, box.w, box.h, box.d
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "west": (u, v + d, d, h),
            "north": (u + d, v + d, w, h), "east": (u + d + w, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h)}


def texel_point(box, face, a, b):
    """Point (part space) of the centre of texel (a, b) of a face; a, b may lie outside the face."""
    x0, y0, z0 = box.x, box.y, box.z
    x1, y1, z1 = x0 + box.w, y0 + box.h, z0 + box.d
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
    return (x0 + a, y1, z1 - b)


def face_corners(box, face):
    """Corner points (part space) and their texture coordinates."""
    gx, gy, gz = box.grow
    x0, y0, z0 = box.x - gx, box.y - gy, box.z - gz
    x1, y1, z1 = box.x + box.w + gx, box.y + box.h + gy, box.z + box.d + gz
    v = {0: (x0, y0, z0), 1: (x1, y0, z0), 2: (x1, y1, z0), 3: (x0, y1, z0),
         4: (x0, y0, z1), 5: (x1, y0, z1), 6: (x1, y1, z1), 7: (x0, y1, z1)}
    order = {"top": (5, 4, 0, 1), "bottom": (2, 3, 7, 6), "west": (0, 4, 7, 3),
             "north": (1, 0, 3, 2), "east": (5, 1, 2, 6), "south": (4, 5, 6, 7)}[face]
    ru, rv, rw, rh = face_regions(box)[face]
    if face == "bottom":
        uv = [(ru + rw, rv + rh), (ru, rv + rh), (ru, rv), (ru + rw, rv)]
    else:
        uv = [(ru + rw, rv), (ru, rv), (ru, rv + rh), (ru + rw, rv + rh)]
    return [v[i] for i in order], uv


def pack(parts, tex_w, tex_h):
    """Assigns texture offsets: one area per skin (or per box), shelf-packed, tallest first."""
    groups = {}
    for part in parts:
        for i, box in enumerate(part.boxes):
            key = box.skin or (part.name, i)
            size = (2 * (box.w + box.d), box.d + box.h)
            if key in groups:
                first = groups[key][0]
                assert (first.w, first.h, first.d) == (box.w, box.h, box.d), f"skin {key}: sizes differ"
            groups.setdefault(key, []).append(box)
    order = sorted(groups, key=lambda k: (-(groups[k][0].d + groups[k][0].h), -2 * (groups[k][0].w + groups[k][0].d),
                                          str(k)))
    x = y = shelf = 0
    for key in order:
        b = groups[key][0]
        w, h = 2 * (b.w + b.d), b.d + b.h
        if x + w > tex_w:
            x, y, shelf = 0, y + shelf, 0
        assert y + h <= tex_h, "texture too small"
        for box in groups[key]:
            box.u, box.v = x, y
        x += w
        shelf = max(shelf, h)
    return y + shelf


# ---------------------------------------------------------------- Java output

def f(x):
    return f"{round(float(x), 4) + 0.0}F"


def camel(name):
    return "".join(w.capitalize() if i else w for i, w in enumerate(name.split("_")))


def java_layer(parts, tex_w, tex_h):
    lines = ["        MeshDefinition mesh = new MeshDefinition();", "        PartDefinition root = mesh.getRoot();"]
    has_children = {p.parent for p in parts}
    for part in parts:
        cubes = "CubeListBuilder.create()"
        for b in part.boxes:
            grow = f", new CubeDeformation({f(b.grow[0])}, {f(b.grow[1])}, {f(b.grow[2])})" if any(b.grow) else ""
            cubes += (f"\n                .texOffs({b.u}, {b.v})"
                      f".addBox({f(b.x)}, {f(b.y)}, {f(b.z)}, {b.w}, {b.h}, {b.d}{grow})")
        pv, r = part.pivot, part.rot
        pose = (f"PartPose.offsetAndRotation({f(pv[0])}, {f(pv[1])}, {f(pv[2])}, {f(r[0])}, {f(r[1])}, {f(r[2])})"
                if any(r) else f"PartPose.offset({f(pv[0])}, {f(pv[1])}, {f(pv[2])})")
        target = f"PartDefinition {camel(part.name)} = " if part.name in has_children else ""
        lines.append(f"        {target}{camel(part.parent)}.addOrReplaceChild(\"{part.name}\", {cubes},\n"
                     f"                {pose});")
    lines.append(f"        return LayerDefinition.create(mesh, {tex_w}, {tex_h});")
    return "\n".join(lines)


def wave(length, amp, phase=0.0, steps=16, fn=math.sin):
    """Looping keyframes (t, x, y, z): amp (degrees or pixels per axis) * fn(2 pi (t / length - phase))."""
    return [(length * i / steps,) + tuple(a * fn(2 * math.pi * (i / steps - phase)) for a in amp)
            for i in range(steps + 1)]


def java_animations(package, class_name, doc, anims):
    out = [f"package {package};", "", "import net.minecraft.client.animation.AnimationChannel;",
           "import net.minecraft.client.animation.AnimationDefinition;",
           "import net.minecraft.client.animation.Keyframe;",
           "import net.minecraft.client.animation.KeyframeAnimations;", "", "/**"]
    out += [f" * {line}".rstrip() for line in doc.strip().split("\n")]
    out += [" */", f"public final class {class_name} {{"]
    for anim in anims:
        out.append("    /**")
        out += [f"     * {line}" for line in textwrap.wrap(anim["doc"], 108)]
        out.append("     */")
        head = f"    public static final AnimationDefinition {anim['name']} = AnimationDefinition.Builder" \
               f".withLength({f(anim['length'])})"
        out.append(head + (".looping()" if anim.get("loop") else ""))
        for bone, channels in anim["bones"].items():
            for kind, keys in channels.items():
                fn, key_fn = ("rotation", "r") if kind == "rot" else ("position", "p")
                items = [f"{key_fn}({f(k[0])}, {f(k[1])}, {f(k[2])}, {f(k[3])})" for k in keys]
                rows = [", ".join(items[i:i + 3]) for i in range(0, len(items), 3)]
                body = ",\n                    ".join(rows)
                out.append(f"            .addAnimation(\"{bone}\", {fn}(\n                    {body}))")
        out.append("            .build();")
        out.append("")
    out += [f"    private {class_name}() {{", "    }", "",
            "    /** Rotation keyframe in degrees, added to the part's rest pose. */",
            "    private static Keyframe r(float time, float x, float y, float z) {",
            "        return new Keyframe(time, KeyframeAnimations.degreeVec(x, y, z),",
            "                AnimationChannel.Interpolations.CATMULLROM);", "    }", "",
            "    /** Position keyframe in pixels, y up (vanilla posVec flips y into model space). */",
            "    private static Keyframe p(float time, float x, float y, float z) {",
            "        return new Keyframe(time, KeyframeAnimations.posVec(x, y, z), AnimationChannel.Interpolations.LINEAR);",
            "    }", "",
            "    private static AnimationChannel rotation(Keyframe... keyframes) {",
            "        return new AnimationChannel(AnimationChannel.Targets.ROTATION, keyframes);", "    }", "",
            "    private static AnimationChannel position(Keyframe... keyframes) {",
            "        return new AnimationChannel(AnimationChannel.Targets.POSITION, keyframes);", "    }", "}", ""]
    return "\n".join(out)


def _catmullrom(t, p0, p1, p2, p3):
    return 0.5 * (2 * p1 + (p2 - p0) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t * t
                  + (3 * p1 - p0 - 3 * p2 + p3) * t * t * t)


def sample(anim, t, scale=1.0):
    """Pose {bone: (dx, dy, dz, rx, ry, rz)} of an animation at time t, interpolated like the game does."""
    pose = {}
    for bone, channels in anim["bones"].items():
        v = [0.0] * 6
        for kind, keys in channels.items():
            i = max([j for j, k in enumerate(keys) if k[0] <= t] or [0])
            n = min(len(keys) - 1, i + 1)
            delta = 0.0 if n == i else min(1.0, (t - keys[i][0]) / (keys[n][0] - keys[i][0]))
            for axis in range(3):
                if kind == "rot":
                    p0, p3 = keys[max(0, i - 1)], keys[min(len(keys) - 1, n + 1)]
                    value = _catmullrom(delta, p0[axis + 1], keys[i][axis + 1], keys[n][axis + 1], p3[axis + 1])
                    v[3 + axis] += value * D * scale
                else:
                    value = keys[i][axis + 1] + (keys[n][axis + 1] - keys[i][axis + 1]) * delta
                    v[axis] += (-value if axis == 1 else value) * scale
        pose[bone] = tuple(v)
    return pose


def merge(*poses):
    out = {}
    for pose in poses:
        for bone, v in pose.items():
            old = out.get(bone, (0,) * 6)
            out[bone] = tuple(old[i] + v[i] for i in range(6))
    return out


# ---------------------------------------------------------------- software preview

def render(parts, tex, yaw, pitch, pose=None, scale=10, size=(900, 600), glow=None, night=False, centre=(0, 12, 6),
           sky=(150, 190, 230), tex_w=128):
    """Orthographic preview with vanilla-like face shading. night=True: dark base plus the glow layer at full light."""
    texa = np.array(tex.convert("RGBA")).astype(np.float32)
    if night:
        lit = texa.copy()
        lit[..., :3] *= np.array([0.16, 0.17, 0.24], np.float32)
        if glow is not None:
            g = np.array(glow.convert("RGBA")).astype(np.float32)
            mask = g[..., 3] > 0
            lit[mask, :3] = g[mask, :3]
        texa = lit
        sky = (10, 12, 24)
    uv_scale = texa.shape[1] / tex_w    # texture pixels per texel of the layout
    w, h = size
    color = np.zeros((h, w, 3), np.float32)
    color[:] = sky
    zbuf = np.full((h, w), -1e9, np.float32)
    mats = matrices(parts, pose)
    cy, sy, cp, sp = math.cos(yaw), math.sin(yaw), math.cos(pitch), math.sin(pitch)

    def to_view(p):
        x, y, z = -(p[0] - centre[0]), centre[1] + 12 - p[1], p[2] - centre[2]
        x, z = x * cy - z * sy, x * sy + z * cy
        y, z = y * cp - z * sp, y * sp + z * cp
        return x, y, z

    light = np.array([0.25, 1.0, -0.6])
    light /= np.linalg.norm(light)
    for part in parts:
        m = mats[part.name]
        for box in part.boxes:
            for face in FACES:
                corners, uvs = face_corners(box, face)
                pts = [to_view(apply(m, c)) for c in corners]
                p = np.array(pts, np.float32)
                n = np.cross(p[1] - p[0], p[2] - p[0])
                if np.linalg.norm(n) < 1e-6:
                    continue
                n /= np.linalg.norm(n)
                shade = 1.0 if night else 0.78 + 0.22 * abs(float(n @ light))
                for tri in ((0, 1, 2), (0, 2, 3)):
                    _raster(color, zbuf, texa, [pts[i] for i in tri], [(uvs[i][0] * uv_scale, uvs[i][1] * uv_scale) for i in tri],
                            shade, scale, w, h)
    return Image.fromarray(np.clip(color, 0, 255).astype(np.uint8))


def _raster(color, zbuf, texa, pts, uvs, shade, scale, w, h):
    sx = [w / 2 + p[0] * scale for p in pts]
    sy = [h * 0.72 - p[1] * scale for p in pts]
    minx, maxx = int(max(0, math.floor(min(sx)))), int(min(w - 1, math.ceil(max(sx))))
    miny, maxy = int(max(0, math.floor(min(sy)))), int(min(h - 1, math.ceil(max(sy))))
    if minx > maxx or miny > maxy:
        return
    den = (sy[1] - sy[2]) * (sx[0] - sx[2]) + (sx[2] - sx[1]) * (sy[0] - sy[2])
    if abs(den) < 1e-9:
        return
    xs, ys = np.meshgrid(np.arange(minx, maxx + 1) + 0.5, np.arange(miny, maxy + 1) + 0.5)
    l0 = ((sy[1] - sy[2]) * (xs - sx[2]) + (sx[2] - sx[1]) * (ys - sy[2])) / den
    l1 = ((sy[2] - sy[0]) * (xs - sx[2]) + (sx[0] - sx[2]) * (ys - sy[2])) / den
    l2 = 1 - l0 - l1
    inside = (l0 >= -1e-4) & (l1 >= -1e-4) & (l2 >= -1e-4)
    if not inside.any():
        return
    z = l0 * pts[0][2] + l1 * pts[1][2] + l2 * pts[2][2]
    u = l0 * uvs[0][0] + l1 * uvs[1][0] + l2 * uvs[2][0]
    v = l0 * uvs[0][1] + l1 * uvs[1][1] + l2 * uvs[2][1]
    ui = np.clip(np.floor(u).astype(int), 0, texa.shape[1] - 1)
    vi = np.clip(np.floor(v).astype(int), 0, texa.shape[0] - 1)
    texel = texa[vi, ui]
    sub_z = zbuf[miny:maxy + 1, minx:maxx + 1]
    ok = inside & (texel[..., 3] > 0) & (-z > sub_z)
    sub_z[ok] = -z[ok]
    sub_c = color[miny:maxy + 1, minx:maxx + 1]
    sub_c[ok] = texel[..., :3][ok] * shade


def sheet(images, columns, background=(40, 40, 40)):
    w, h = images[0].size
    rows = (len(images) + columns - 1) // columns
    out = Image.new("RGB", (w * columns, h * rows), background)
    for i, im in enumerate(images):
        out.paste(im, ((i % columns) * w, (i // columns) * h))
    return out
