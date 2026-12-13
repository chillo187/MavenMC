"""monsterkit – shared tooling for True Monsters (one model definition per monster drives everything).

A monster's Python file defines its parts (cuboids, vanilla model space), paints its textures and defines its keyframe
animations. This kit turns that single source into: the packed texture layout, the Java layer definition
(createBodyLayer), the Java animation class, and software previews of any animation frame (same matrices, UV mapping and
interpolation as the game), so model, texture and animations are checked against the concept before a game test.
Since the second batch of monsters it also builds models from measurements of the concept sheet (Rig) and reads their
textures from the sheet's views (View, read_concept, fill) - see "concept sheet -> texture" below; `run` is the shared
command line of the monster files.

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


class Rig:
    """Builds parts from absolute measurements, which is how a concept sheet is read: x (left of the monster is +x),
    height above the ground and z (front is -z). The rig turns them into pivots relative to the parent and cuboids
    relative to the pivot. A part with a rest rotation must not have children."""

    def __init__(self):
        self.parts, self.pivots, self.by_name = [], {"root": (0.0, 0.0, 0.0)}, {}

    def part(self, name, parent, x, height, z, rot=(0.0, 0.0, 0.0)):
        pivot = (x, 24.0 - height, z)
        base = self.pivots[parent]
        assert parent == "root" or not any(self.by_name[parent].rot), f"{parent} is rotated and cannot have children"
        part = Part(name, parent, tuple(pivot[i] - base[i] for i in range(3)), rot)
        self.parts.append(part)
        self.pivots[name], self.by_name[name] = pivot, part
        return part

    def box(self, part, x0, x1, h0, h1, z0, z1, mat, skin=None, grow=(0.0, 0.0, 0.0)):
        px, py, pz = self.pivots[part]
        box = Box(x0 - px, (24.0 - h1) - py, z0 - pz, round(x1 - x0), round(h1 - h0), round(z1 - z0), mat, skin, grow)
        assert abs(box.w - (x1 - x0)) < 1e-6 and abs(box.h - (h1 - h0)) < 1e-6 and abs(box.d - (z1 - z0)) < 1e-6, part
        self.by_name[part].boxes.append(box)
        return box

    def mirror(self, part, parent=None, name=None):
        """Left-side copy (+x) of a right-side part (-x) with its cuboids; 'right' in names becomes 'left'."""
        src = self.by_name[part]
        name = name or part.replace("right", "left")
        parent = parent or src.parent.replace("right", "left")
        px, py, pz = self.pivots[part]
        copy = self.part(name, parent, -px, 24.0 - py, pz, (src.rot[0], -src.rot[1], -src.rot[2]))
        for b in src.boxes:
            copy.boxes.append(Box(-(b.x + b.w), b.y, b.z, b.w, b.h, b.d, b.mat,
                                  b.skin.replace("right", "left") if b.skin else None, b.grow))
        return copy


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


def part_matrix(pivot, rot, scale=(1.0, 1.0, 1.0)):
    """ModelPart.translateAndRotate: translate(pivot) * rotationZYX(z, y, x) * scale."""
    x, y, z = rot
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    rx = [[1, 0, 0, 0], [0, cx, -sx, 0], [0, sx, cx, 0], [0, 0, 0, 1]]
    ry = [[cy, 0, sy, 0], [0, 1, 0, 0], [-sy, 0, cy, 0], [0, 0, 0, 1]]
    rz = [[cz, -sz, 0, 0], [sz, cz, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]]
    t = [[1, 0, 0, pivot[0]], [0, 1, 0, pivot[1]], [0, 0, 1, pivot[2]], [0, 0, 0, 1]]
    m = mat_mul(t, mat_mul(rz, mat_mul(ry, rx)))
    if scale != (1.0, 1.0, 1.0):
        m = mat_mul(m, [[scale[0], 0, 0, 0], [0, scale[1], 0, 0], [0, 0, scale[2], 0], [0, 0, 0, 1]])
    return m


def matrices(parts, pose=None):
    """Model-space matrix of every part; pose = {name: (dx, dy, dz, rx, ry, rz)} offsets like an animation."""
    pose = pose or {}
    by_name = {p.name: p for p in parts}
    cache = {"root": [[1, 0, 0, 0], [0, 1, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]]}

    def get(name):
        if name not in cache:
            p = by_name[name]
            e = tuple(pose.get(name, ())) + (0,) * 9
            m = part_matrix((p.pivot[0] + e[0], p.pivot[1] + e[1], p.pivot[2] + e[2]),
                            (p.rot[0] + e[3], p.rot[1] + e[4], p.rot[2] + e[5]),
                            (1.0 + e[6], 1.0 + e[7], 1.0 + e[8]))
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
                fn, key_fn = {"rot": ("rotation", "r"), "pos": ("position", "p"), "scale": ("scale", "s")}[kind]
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
    if any("scale" in channels for anim in anims for channels in anim["bones"].values()):
        out[-2:-2] = ["",
                      "    /** Scale keyframe (1 = unchanged), added to the part's rest scale. */",
                      "    private static Keyframe s(float time, float x, float y, float z) {",
                      "        return new Keyframe(time, KeyframeAnimations.scaleVec(x, y, z), "
                      "AnimationChannel.Interpolations.LINEAR);", "    }", "",
                      "    private static AnimationChannel scale(Keyframe... keyframes) {",
                      "        return new AnimationChannel(AnimationChannel.Targets.SCALE, keyframes);", "    }"]
    return "\n".join(out)


def _catmullrom(t, p0, p1, p2, p3):
    return 0.5 * (2 * p1 + (p2 - p0) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t * t
                  + (3 * p1 - p0 - 3 * p2 + p3) * t * t * t)


def sample(anim, t, scale=1.0):
    """Pose {bone: (dx, dy, dz, rx, ry, rz)} of an animation at time t, interpolated like the game does."""
    pose = {}
    for bone, channels in anim["bones"].items():
        v = [0.0] * 9
        for kind, keys in channels.items():
            i = max([j for j, k in enumerate(keys) if k[0] <= t] or [0])
            n = min(len(keys) - 1, i + 1)
            delta = 0.0 if n == i else min(1.0, (t - keys[i][0]) / (keys[n][0] - keys[i][0]))
            for axis in range(3):
                if kind == "rot":
                    p0, p3 = keys[max(0, i - 1)], keys[min(len(keys) - 1, n + 1)]
                    value = _catmullrom(delta, p0[axis + 1], keys[i][axis + 1], keys[n][axis + 1], p3[axis + 1])
                    v[3 + axis] += value * D * scale
                elif kind == "scale":
                    value = keys[i][axis + 1] + (keys[n][axis + 1] - keys[i][axis + 1]) * delta
                    v[6 + axis] += (value - 1.0) * scale
                else:
                    value = keys[i][axis + 1] + (keys[n][axis + 1] - keys[i][axis + 1]) * delta
                    v[axis] += (-value if axis == 1 else value) * scale
        pose[bone] = tuple(v)
    return pose


def merge(*poses):
    out = {}
    for pose in poses:
        for bone, v in pose.items():
            v = tuple(v) + (0,) * (9 - len(v))
            old = out.get(bone, (0,) * 9)
            out[bone] = tuple(old[i] + v[i] for i in range(9))
    return out


# ---------------------------------------------------------------- concept sheet -> texture
#
# The owner's concept sheets are copied, not re-imagined: a monster file describes where the sheet's front, back and
# side views lie (View) and `read_concept` reads a colour for every texel that the view shows. The result is stored as
# JSON next to the monster file (the sheet itself stays with the owner; the generator runs without it). `fill` then
# completes what no view shows: lava that reaches an edge runs on around it, the rest becomes rock in the sheet's own
# dark tones.

FACE_NORMAL = {"north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0), "top": (0, -1, 0),
               "bottom": (0, 1, 0)}


@dataclass
class View:
    """One view of a concept sheet. kind "front" reads north faces, "back" south faces, "side" west and east faces
    (the sheet shows the monster looking to the left). Positions are measured like in the Rig: h (x for the front,
    -x for the back, z for the side) and the height above the ground.
    fit = (ox, oy, sx, sy): image pixel of the ground point under the model's centre, image pixels per model pixel.
    part_fits = {part or (part, box index): [((h, height), (px, py)) x 4]} for parts the sheet draws at another
    scale or in another pose than the model's rest pose."""
    kind: str
    fit: tuple = None
    part_fits: dict = field(default_factory=dict)
    skip: tuple = ()      # parts or (part, box index) this view is not read for
    only: tuple = None    # if set: only these parts or (part, box index)
    open: tuple = ()      # parts read without the hidden-surface test (posed differently in the sheet)


def face_key(part, index, face):
    return f"{part}/{index}/{face}"


def _plane(kind, p):
    return (p[0] if kind == "front" else -p[0] if kind == "back" else p[2]), 24.0 - p[1]


def _view_samples(parts, view):
    """(key, a, b, world point, direction towards the viewer, image point, owner, hidden test) per readable texel."""
    import cv2
    mats = matrices(parts)
    homography = {name: cv2.getPerspectiveTransform(np.float32([q[0] for q in pairs]), np.float32([q[1] for q in pairs]))
                  for name, pairs in view.part_fits.items()}
    for part in parts:
        m = mats[part.name]
        for index, box in enumerate(part.boxes):
            owner = (part.name, index)
            if part.name in view.skip or owner in view.skip:
                continue
            if view.only is not None and part.name not in view.only and owner not in view.only:
                continue
            fit = homography.get(owner, homography.get(part.name))
            if fit is None and view.fit is None:
                continue
            for face, (_, _, fw, fh) in face_regions(box).items():
                n = FACE_NORMAL[face]
                wn = tuple(sum(m[i][k] * n[k] for k in range(3)) for i in range(3))
                if view.kind == "front":
                    facing, direction = -wn[2], (0, 0, -1)
                elif view.kind == "back":
                    facing, direction = wn[2], (0, 0, 1)
                else:
                    facing, direction = abs(wn[0]), (1 if wn[0] > 0 else -1, 0, 0)
                if facing < 0.6:
                    continue
                for b in range(fh):
                    for a in range(fw):
                        world = apply(m, texel_point(box, face, a, b))
                        h, height = _plane(view.kind, world)
                        if fit is not None:
                            q = fit @ np.array([h, height, 1.0])
                            px = (q[0] / q[2], q[1] / q[2])
                        else:
                            ox, oy, sx, sy = view.fit
                            px = (ox + h * sx, oy - height * sy)
                        yield (face_key(part.name, index, face), a, b, world, direction, px, owner,
                               part.name not in view.open)


def _hidden(parts, points, directions, owners):
    """True for every point that another cuboid covers when seen against its direction (rest pose)."""
    mats = matrices(parts)
    p = np.array(points, np.float64)
    d = np.array(directions, np.float64)
    hidden = np.zeros(len(p), bool)
    for part in parts:
        inv = np.linalg.inv(np.array(mats[part.name]))
        lp = p @ inv[:3, :3].T + inv[:3, 3]
        ld = d @ inv[:3, :3].T
        for index, box in enumerate(part.boxes):
            lo = np.array([box.x - box.grow[0], box.y - box.grow[1], box.z - box.grow[2]])
            hi = lo + np.array([box.w + 2 * box.grow[0], box.h + 2 * box.grow[1], box.d + 2 * box.grow[2]])
            with np.errstate(divide="ignore", invalid="ignore"):
                t0 = (lo - lp) / ld
                t1 = (hi - lp) / ld
            parallel = np.abs(ld) < 1e-9
            inside = (lp >= lo - 1e-6) & (lp <= hi + 1e-6)
            tmin = np.where(parallel, np.where(inside, -1e18, 1e18), np.minimum(t0, t1)).max(axis=1)
            tmax = np.where(parallel, np.where(inside, 1e18, -1e18), np.maximum(t0, t1)).min(axis=1)
            hit = (tmax > np.maximum(tmin, 0.05)) & (tmax > 0.05)
            own = np.array([o == (part.name, index) for o in owners])
            hidden |= hit & ~own
    return hidden


def read_concept(sheet_path, parts, views, out_path, colours=20, window=0.3, view_scale=10.0, outline=85):
    """Reads the sheet for every texel its views show and writes the JSON: a palette of `colours` tones clustered from
    the sheet, their share of the surface, and one palette letter per texel ('.' = not shown)."""
    import json

    import cv2
    raw = cv2.cvtColor(cv2.imread(str(sheet_path)), cv2.COLOR_BGR2RGB)
    # Mean shift flattens the sheet's noise and soft shading inside its blocks and keeps the blocks' edges sharp.
    img = cv2.pyrMeanShiftFiltering(raw, 5, 16).astype(np.int32)
    rows, found = {}, []
    for view in views:
        samples = list(_view_samples(parts, view))
        hidden = _hidden(parts, [s[3] for s in samples], [s[4] for s in samples], [s[6] for s in samples])
        half = max(1, int(round(window * abs(view.fit[2] if view.fit else view_scale))))
        by_name = {p.name: p for p in parts}
        for (key, a, b, _, _, px, owner, hidden_test), is_hidden in zip(samples, hidden):
            box = by_name[owner[0]].boxes[owner[1]]
            face = key.rsplit("/", 1)[1]
            fw, fh = face_regions(box)[face][2:]
            grid = rows.setdefault(key, [[None] * fw for _ in range(fh)])
            x, y = int(round(px[0])), int(round(px[1]))
            if (is_hidden and hidden_test) or not (half <= x < img.shape[1] - half and half <= y < img.shape[0] - half):
                continue
            patch = img[y - half:y + half + 1, x - half:x + half + 1].reshape(-1, 3)
            paper = patch.min(axis=1) > 205     # the sheet's white background: the model reaches past the drawing
            ink = patch.sum(axis=1) < outline   # the sheet's dark outlines around its blocks are not texture
            if (paper | ink).mean() > 0.5:
                continue
            c = np.median(patch[~(paper | ink)], axis=0)
            grid[b][a] = len(found)
            found.append(c)
    data = np.float32(found)
    cv2.setRNGSeed(7)
    _, labels, centres = cv2.kmeans(data, colours, None, (cv2.TERM_CRITERIA_EPS + cv2.TERM_CRITERIA_MAX_ITER, 60, 0.2), 8,
                                    cv2.KMEANS_PP_CENTERS)
    order = sorted(range(colours), key=lambda i: tuple(centres[i]))
    rank = {old: new for new, old in enumerate(order)}
    labels = [rank[int(v)] for v in labels.ravel()]
    palette = [[int(round(v)) for v in centres[i]] for i in order]
    share = [labels.count(i) for i in range(colours)]
    letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"
    faces = {key: ["".join("." if v is None else letters[labels[v]] for v in row) for row in grid]
             for key, grid in sorted(rows.items()) if any(v is not None for row in grid for v in row)}
    lines = ["{", f'"palette": {json.dumps(palette)},', f'"share": {json.dumps(share)},', '"faces": {']
    lines.append(",\n".join(f'"{key}": {json.dumps(value)}' for key, value in faces.items()))
    lines += ["}", "}"]
    out_path.write_text("\n".join(lines) + "\n")


def load_concept(path):
    """({face key: rows of colours or None}, palette, share) from the JSON written by read_concept."""
    import json
    data = json.loads(path.read_text())
    palette = [tuple(c) for c in data["palette"]]
    letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"
    faces = {key: [[None if ch == "." else palette[letters.index(ch)] for ch in row] for row in rows]
             for key, rows in data["faces"].items()}
    return faces, palette, data["share"]


def _snap(p):
    return tuple(round(v * 4) / 4 for v in p)


def fill(parts, faces, plate, is_lava, reach=(1, 3), near=1, lava_on=lambda part, box, face: True):
    """Completes the texture: {face key: rows of colours} for every face of every cuboid.
    1. A lava line (at most two texels wide) that the sheet shows at an edge of a cuboid runs on around the edge for
       reach[0]..reach[1] texels, or right across the face when a line arrives on the opposite edge too; broad lava
       along an edge only turns the corner. 2. Small gaps next to texels read from the sheet take their neighbour's
       colour. 3. Everything else is rock: plate(part, box, face, world point)."""
    mats = matrices(parts)
    out = {}
    for part in parts:
        m = mats[part.name]
        for index, box in enumerate(part.boxes):
            known = {}
            grids = {}
            for face, (_, _, fw, fh) in face_regions(box).items():
                rows = faces.get(face_key(part.name, index, face))
                grid = [list(row) for row in rows] if rows else [[None] * fw for _ in range(fh)]
                grids[face] = grid
                for b in range(fh):
                    for a in range(fw):
                        if grid[b][a] is not None:
                            known[_snap(texel_point(box, face, a, b))] = grid[b][a]
            lo, hi = (box.x, box.y, box.z), (box.x + box.w, box.y + box.h, box.z + box.d)

            def hot(q):
                c = known.get(_snap(q))
                return c is not None and is_lava(c)

            for face, grid in grids.items():
                n = FACE_NORMAL[face]
                axes = [i for i in range(3) if n[i] == 0]
                sampled = [[v is not None for v in row] for row in grid]
                for b, row in enumerate(grid):
                    for a, value in enumerate(row):
                        if value is not None or not lava_on(part, box, face):
                            continue
                        p = texel_point(box, face, a, b)
                        best = None
                        for axis in axes:
                            other = [i for i in axes if i != axis][0]
                            ends = []
                            for sign in (1, -1):
                                k = (hi[axis] - p[axis] if sign > 0 else p[axis] - lo[axis]) - 0.5
                                q = list(p)
                                q[axis] += sign * (k + 0.5)
                                q = [q[i] - n[i] * 0.5 for i in range(3)]
                                if not hot(q):
                                    ends.append((k, None, False))
                                    continue
                                run = 1
                                for step in (1, -1):
                                    for d in (1, 2):
                                        shifted = list(q)
                                        shifted[other] += step * d
                                        if not hot(shifted):
                                            break
                                        run += 1
                                ends.append((k, known[_snap(q)], run <= 2))
                            through = all(c is not None and line for _, c, line in ends)
                            for k, c, line in ends:
                                if c is None:
                                    continue
                                span = 1
                                if line:
                                    span = reach[0] + int(hash01("reach", part.name, index, face, axis,
                                                                 int(p[other] // 2)) * (reach[1] - reach[0] + 1))
                                if ((through and line) or k < span) and (best is None or k < best[0]):
                                    best = (k, c)
                        if best:
                            row[a] = best[1]
                for _ in range(near):
                    snapshot = [list(row) for row in grid]
                    for b, row in enumerate(grid):
                        for a, value in enumerate(row):
                            if value is None:
                                around = [snapshot[y][x] for x, y in ((a - 1, b), (a + 1, b), (a, b - 1), (a, b + 1))
                                          if 0 <= y < len(grid) and 0 <= x < len(row) and snapshot[y][x] is not None
                                          and sampled[y][x]]
                                if around:
                                    row[a] = around[0]
                for b, row in enumerate(grid):
                    for a, value in enumerate(row):
                        if value is None:
                            row[a] = plate(part, box, face, apply(m, texel_point(box, face, a, b)))
                out[face_key(part.name, index, face)] = grid
    return out


def paint_rows(filled, part, index, face, a, b, rows):
    """Hand-painted pixels: rows of colours (None = keep) with their top left corner at texel (a, b) of a face."""
    grid = filled[face_key(part, index, face)]
    for j, row in enumerate(rows):
        for i, c in enumerate(row):
            if c is not None:
                grid[b + j][a + i] = c


def make_plate(colours, weights, seed, cell=1.0):
    """Rock filler in the sheet's own tones: square blocks of `cell` texels, tones picked by their share."""
    total = float(sum(weights))

    def plate(part, box, face, world):
        key = tuple(math.floor((v + 1e-4) / cell) for v in world)
        r = hash01(seed, key) * total
        for colour, weight in zip(colours, weights):
            r -= weight
            if r <= 0:
                return colour
        return colours[-1]

    return plate


def rock_tones(palette, share, lava, count=4, accept=lambda c: c[0] - c[1] < 45):
    """The sheet's main rock tones: the most common tones that are neither lava, nor the dark outlines, nor (by
    default) the dark red glow around lava."""
    plain = [(n, c) for c, n in zip(palette, share) if not lava(c) and sum(c) > 120 and accept(c)]
    plain.sort(reverse=True)
    main = sum(plain[0][1])
    plain = [(n, c) for n, c in plain if 0.72 * main <= sum(c) <= 1.35 * main]     # calm: no extremes
    return [c for _, c in plain[:count]], [n for n, _ in plain[:count]]


def bake(parts, filled, tex_w, tex_h, glows):
    """Texture and glow layer from the filled faces; glows(part, box, face, colour) marks the emissive texels."""
    base = Image.new("RGBA", (tex_w, tex_h), (0, 0, 0, 0))
    glow = Image.new("RGBA", (tex_w, tex_h), (0, 0, 0, 0))
    done = set()
    for part in parts:
        for index, box in enumerate(part.boxes):
            if (box.u, box.v) in done:
                continue
            done.add((box.u, box.v))
            for face, (fu, fv, fw, fh) in face_regions(box).items():
                grid = filled[face_key(part.name, index, face)]
                for b in range(fh):
                    for a in range(fw):
                        if grid[b][a] is None:      # transparent texel
                            continue
                        c = tuple(grid[b][a])
                        rgba = c if len(c) == 4 else c + (255,)
                        base.putpixel((fu + a, fv + b), rgba)
                        if glows(part, box, face, c):
                            glow.putpixel((fu + a, fv + b), rgba)
    return base, glow


def overlay(sheet_path, parts, view, out_path, zoom=3, crop=None):
    """Draws the outline of every cuboid face the view reads over the sheet - to fit a model to its concept."""
    from PIL import ImageDraw
    img = Image.open(sheet_path).convert("RGB")
    x0, y0, x1, y1 = crop or (0, 0) + img.size
    img = img.crop((x0, y0, x1, y1)).resize(((x1 - x0) * zoom, (y1 - y0) * zoom), Image.LANCZOS)
    draw = ImageDraw.Draw(img)
    seen = {}
    for key, a, b, _, _, px, owner, _ in _view_samples(parts, view):
        seen.setdefault(key, []).append(px)
    scale = abs(view.fit[2]) / 2 if view.fit else 0
    for key, pts in seen.items():
        xs, ys = [p[0] for p in pts], [p[1] for p in pts]
        if key.split("/")[0] in view.part_fits or (key.split("/")[0], int(key.split("/")[1])) in view.part_fits:
            hull = [min(pts, key=lambda p: p[0] + p[1]), max(pts, key=lambda p: p[0] - p[1]),
                    max(pts, key=lambda p: p[0] + p[1]), min(pts, key=lambda p: p[0] - p[1])]
            draw.polygon([((x - x0) * zoom, (y - y0) * zoom) for x, y in hull], outline=(0, 255, 255))
            continue
        draw.rectangle([(min(xs) - scale - x0) * zoom, (min(ys) - scale - y0) * zoom, (max(xs) + scale - x0) * zoom,
                        (max(ys) + scale - y0) * zoom], outline=(0, 255, 255))
    img.save(out_path)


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
    tris = []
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
                    tris.append(([pts[i] for i in tri], [(uvs[i][0] * uv_scale, uvs[i][1] * uv_scale) for i in tri],
                                 shade))
    for pts, uvs, shade in tris:            # opaque texels first, with the depth buffer
        _raster(color, zbuf, texa, pts, uvs, shade, scale, w, h)
    # Then translucent texels (like the game's translucent layers): far to near, blended, no depth writes.
    for pts, uvs, shade in sorted(tris, key=lambda t: sum(q[2] for q in t[0])):
        _raster(color, zbuf, texa, pts, uvs, shade, scale, w, h, translucent=True)
    return Image.fromarray(np.clip(color, 0, 255).astype(np.uint8))


def _raster(color, zbuf, texa, pts, uvs, shade, scale, w, h, translucent=False):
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
    sub_c = color[miny:maxy + 1, minx:maxx + 1]
    if translucent:
        ok = inside & (texel[..., 3] > 0) & (texel[..., 3] < 255) & (-z > sub_z)
        a = (texel[..., 3:4] / 255.0)
        blended = sub_c * (1 - a) + texel[..., :3] * shade * a
        sub_c[ok] = blended[ok]
        return
    ok = inside & (texel[..., 3] >= 255) & (-z > sub_z)
    sub_z[ok] = -z[ok]
    sub_c[ok] = texel[..., :3][ok] * shade


def sheet(images, columns, background=(40, 40, 40)):
    w, h = images[0].size
    rows = (len(images) + columns - 1) // columns
    out = Image.new("RGB", (w * columns, h * rows), background)
    for i, im in enumerate(images):
        out.paste(im, ((i % columns) * w, (i // columns) * h))
    return out


# ---------------------------------------------------------------- one monster, start to finish

REPO = __import__("pathlib").Path(__file__).resolve().parents[2]
MOD = REPO / "minecraft/mods/monsters/src"
ASSETS = MOD / "main/resources/assets/true_monsters/textures"


def is_lava(c):
    """Glowing tones of the sheets: bright yellow, orange and red-orange (not the dark red rock)."""
    return c[0] >= 180 and c[0] - c[2] >= 110 and c[2] < 110


def textures(monster, parts):
    """(base, glow, palette) of a monster module: sheet colours from its JSON, completed by fill()."""
    here = __import__("pathlib").Path(monster.__file__).resolve().parent
    faces, palette, share = load_concept(here / f"{monster.NAME}_concept.json")
    lava = getattr(monster, "is_lava", is_lava)
    hot = [(c, n) for c, n in zip(palette, share) if lava(c)]
    cell = getattr(monster, "ROCK_CELL", 1.0)
    rock_colours, rock_share = rock_tones(palette, share, lava, getattr(monster, "ROCK_TONES", 4),
                                          getattr(monster, "is_rock", lambda c: c[0] - c[1] < 45))
    rock_plate = make_plate(rock_colours, rock_share, monster.NAME, cell)
    hot_plate = make_plate([c for c, _ in hot], [n for _, n in hot], monster.NAME + "/hot", cell)
    custom = getattr(monster, "plate", None)

    def plate(part, box, face, world):
        if custom:
            c = custom(part, box, face, world, palette, rock_plate, hot_plate)
            if c is not None:
                return c
        return rock_plate(part, box, face, world)

    # The sheet's darkest tones are its outlines and shadows: lift them to the darkest rock tone.
    floor = min(rock_colours, key=sum)
    for rows in ([] if getattr(monster, "KEEP_DARK", False) else faces.values()):   # KEEP_DARK: dark contours stay
        for row in rows:
            for i, c in enumerate(row):
                if c is not None and not lava(c) and sum(c) < sum(floor):
                    row[i] = floor
    if hasattr(monster, "prepare"):
        monster.prepare(parts, faces, palette)
    filled = fill(parts, faces, plate, lava, getattr(monster, "REACH", (1, 3)), getattr(monster, "NEAR", 1),
                  getattr(monster, "lava_on", lambda part, box, face: True))
    if hasattr(monster, "finish"):
        monster.finish(parts, filled, palette)
    glows = getattr(monster, "glows", lambda part, box, face, c: lava(c))
    base, glow = bake(parts, filled, monster.TEX_W, monster.TEX_H, glows)
    return base, glow, palette


def turnaround(monster, parts, base, glow, pose=None, scale=None, size=(560, 520), night=False):
    """Front, three-quarter, side, back, top views of one pose."""
    scale = scale or getattr(monster, "PREVIEW_SCALE", 10)
    centre = getattr(monster, "PREVIEW_CENTRE", (0, 12, 0))
    views = [(0, -4), (-40, -14), (-90, -4), (-140, -14), (180, -4), (-50, -55)]
    return [render(parts, base, yaw * D, pitch * D, pose, scale, size, glow, night, centre, tex_w=monster.TEX_W)
            for yaw, pitch in views]


def run(monster, argv):
    """Command line of a monster file: textures, Java, previews (see the monster files' headers)."""
    from pathlib import Path
    parts = monster.build()
    here = Path(monster.__file__).resolve().parent
    if "read" in argv:
        read_concept(argv[argv.index("read") + 1], parts, monster.VIEWS, here / f"{monster.NAME}_concept.json",
                     getattr(monster, "COLOURS", 20), view_scale=monster.SHEET_SCALE,
                     outline=getattr(monster, "OUTLINE", 85))
    base, glow, palette = textures(monster, parts)
    folder = ASSETS / "entity" / monster.NAME
    folder.mkdir(parents=True, exist_ok=True)
    base.save(folder / f"{monster.NAME}.png")
    glow.save(folder / f"{monster.NAME}_glow.png")
    egg = monster.spawn_egg(palette)
    if egg is not None:                         # a body part (a boss's segment) has no spawn egg
        (ASSETS / "item").mkdir(parents=True, exist_ok=True)
        egg.save(ASSETS / "item" / f"{monster.NAME}_spawn_egg.png")
    if "nojava" not in argv:
        client = MOD / "client/java/net/mavenmc/monsters/client" / monster.PACKAGE
        model = client / f"{monster.CLASS}Model.java"
        s = model.read_text()
        start, end = "        // <generated-layer>\n", "        // </generated-layer>\n"
        a, b = s.index(start) + len(start), s.index(end)
        model.write_text(s[:a] + java_layer(parts, monster.TEX_W, monster.TEX_H) + "\n" + s[b:])
        if hasattr(monster, "animations"):       # a monster animated by a vanilla model has no keyframe file
            (client / f"{monster.CLASS}Animations.java").write_text(java_animations(
                f"net.mavenmc.monsters.client.{monster.PACKAGE}", f"{monster.CLASS}Animations", monster.ANIMATION_DOC,
                monster.animations()))
    if "preview" in argv:
        i = argv.index("preview")
        out = Path(argv[i + 1] if len(argv) > i + 1 and argv[i + 1] not in ("nojava", "read") else "/tmp/monster_preview")
        out.mkdir(parents=True, exist_ok=True)
        sheet(turnaround(monster, parts, base, glow), 3).save(out / f"{monster.NAME}_rest.png")
        if hasattr(monster, "animations"):
            for anim in monster.animations():
                times = [anim["length"] * i / 6 for i in range(6)]
                poses = [sample(anim, t) for t in times]
                scale = getattr(monster, "PREVIEW_SCALE", 10)
                centre = getattr(monster, "PREVIEW_CENTRE", (0, 12, 0))
                frames = [render(parts, base, -60 * D, -12 * D, p, scale, (560, 520), glow, False, centre,
                                 tex_w=monster.TEX_W) for p in poses]
                sheet(frames, 3).save(out / f"{monster.NAME}_{anim['name'].lower()}.png")
        big = Image.new("RGB", (base.width * 2, base.height), (40, 40, 40))
        big.paste(base, (0, 0), base)
        big.paste(glow, (base.width, 0), glow)
        big.resize((big.width * 3, big.height * 3), Image.NEAREST).save(out / f"{monster.NAME}_texture.png")
    print(f"{monster.NAME}: {sum(len(p.boxes) for p in parts)} cuboids in {len(parts)} parts")
    return parts, base, glow


def egg_from(base, colours, spots):
    """Spawn egg icon in the vanilla egg shape: base colour with spots, shaded like the vanilla eggs."""
    rows = ["......####......", ".....######.....", "....########....", "...##########...", "...##########...",
            "..############..", "..############..", "..############..", "..############..", "..############..",
            "..############..", "...##########...", "...##########...", "....########....", ".....######.....",
            "................"]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != "#":
                continue
            c = colours[min(len(colours) - 1, int(hash01("egg", base, x // 2, y // 2) * len(colours)))]
            if (x, y) in spots:
                c = spots[(x, y)]
            edge = (x == 0 or row[x - 1] != "#" or x == 15 or row[x + 1] != "#" or y == 0 or rows[y - 1][x] != "#"
                    or rows[y + 1][x] != "#")
            k = 0.72 if edge and (x > 8 or y > 8) else (0.86 if edge else (1.12 if x < 7 and y < 6 else 1.0))
            img.putpixel((x, y), tuple(min(255, int(v * k)) for v in c) + (255,))
    return img
