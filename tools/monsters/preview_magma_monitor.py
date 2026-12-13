"""Software preview of the Magma Monitor model with its textures (orthographic, vanilla-like face shading), used to
check model and texture before an in-game test. Writes PNGs to the given folder (default /tmp/monster_preview).

Usage: python3 tools/monsters/preview_magma_monitor.py [out_dir] [pose]   pose: rest | bite | breath | walk
"""
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import magma_monitor_model as mm  # noqa: E402
from gen_magma_monitor import ASSETS, apply, world_matrices  # noqa: E402

D = math.pi / 180
POSES = {
    "rest": {},
    # peak frames of the keyframe animations (degrees converted to radians, offsets in pixels, model space)
    "bite": {"head": (0, 0, -1.5, -14 * D, 0, 0), "jaw": (0, 0, 0, 32 * D, 0, 0), "body": (0, 0, 1, -3 * D, 0, 0)},
    "breath": {"head": (0, -0.5, -1, -8 * D, 0, 0), "jaw": (0, 0, 0, 35 * D, 0, 0), "body": (0, 1, 1, -3 * D, 0, 0),
               "tail": (0, 0, 0, 10 * D, 0, 0)},
    # WALK at 0.375 s: right front + left hind travel forward lifted, the other pair pushes back on the ground
    "walk": {"right_front_leg": (0, 0, 0, 0, 15.6 * D, 9.9 * D), "left_hind_leg": (0, 0, 0, 0, -15.6 * D, -9.9 * D),
             "left_front_leg": (0, 0, 0, 0, 15.6 * D, 0), "right_hind_leg": (0, 0, 0, 0, -15.6 * D, 0),
             "body": (0, 0, 0, 0, 3.5 * D, 0), "tail": (0, 0, 0, 0, -8 * D, 0), "tail_mid": (0, 0, 0, 0, -10 * D, 0)},
}


def render(tex, view_yaw, view_pitch, scale=10, size=(900, 600), pose=None):
    texa = np.array(tex)
    w, h = size
    color = np.zeros((h, w, 3), np.float32)
    color[:] = (150, 190, 230)
    zbuf = np.full((h, w), -1e9, np.float32)
    mats = world_matrices(extra=pose)
    cy, sy, cp, sp = math.cos(view_yaw), math.sin(view_yaw), math.cos(view_pitch), math.sin(view_pitch)

    def to_view(p):
        # model space -> world (y up, x mirrored like LivingEntityRenderer's scale(-1, -1, 1)) -> camera
        x, y, z = -p[0], 24 - p[1], p[2] - 6
        x, z = x * cy - z * sy, x * sy + z * cy
        y, z = y * cp - z * sp, y * cp * 0 + y * sp + z * cp
        return x, y, z

    light = np.array([0.2, 1.0, -0.7])
    light /= np.linalg.norm(light)
    for name, _, _, _, boxes in mm.PARTS:
        m = mats[name]
        for box in boxes:
            for face in mm.FACES:
                corners, uvs = mm.face_corners(box, face)
                pts = [to_view(apply(m, c)) for c in corners]
                p = np.array(pts, np.float32)
                n = np.cross(p[1] - p[0], p[2] - p[0])
                if np.linalg.norm(n) < 1e-6:
                    continue
                n /= np.linalg.norm(n)
                shade = 0.55 + 0.45 * abs(float(n @ light))
                for tri in ((0, 1, 2), (0, 2, 3)):
                    raster(color, zbuf, texa, [pts[i] for i in tri], [uvs[i] for i in tri], shade, scale, w, h)
    return Image.fromarray(np.clip(color, 0, 255).astype(np.uint8))


def raster(color, zbuf, texa, pts, uvs, shade, scale, w, h):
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


def main():
    out = Path(sys.argv[1] if len(sys.argv) > 1 else "/tmp/monster_preview")
    pose_name = sys.argv[2] if len(sys.argv) > 2 else "rest"
    out.mkdir(parents=True, exist_ok=True)
    base = Image.open(ASSETS / "entity/magma_monitor/magma_monitor.png").convert("RGBA")
    views = {"side": (90 * D, 0), "front": (180 * D, 0), "back": (0, 0), "three_quarter": (140 * D, 20 * D),
             "top": (90 * D, -70 * D)}
    images = [render(base, yaw, pitch, pose=POSES[pose_name]) for yaw, pitch in views.values()]
    sheet = Image.new("RGB", (900 * 2, 600 * 3), (40, 40, 40))
    for i, im in enumerate(images):
        sheet.paste(im, ((i % 2) * 900, (i // 2) * 600))
    sheet.paste(base.resize((128 * 7, 64 * 7), Image.NEAREST), (900, 1200 + 70), base.resize((128 * 7, 64 * 7), Image.NEAREST))
    sheet.save(out / f"magma_monitor_{pose_name}.png")
    for (view, im) in zip(views, images):
        im.crop((100, 80, 800, 520)).save(out / f"{pose_name}_{view}.png")
    print(out / f"magma_monitor_{pose_name}.png")


if __name__ == "__main__":
    main()
