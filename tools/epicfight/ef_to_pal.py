#!/usr/bin/env python3
"""Converts Epic Fight biped animations (armature JSON + animation JSON) into Player Animation Library (PAL)
Bedrock animations for the vanilla Minecraft player model.

Epic Fight animations are used with the Epic Fight team's written permission (kept privately by the owner).

How it works
- Epic Fight stores, per joint and keyframe, the joint's local 4x4 matrix (row-major, Blender space: X = right,
  Y = forward, Z = up). The joint "Coord" carries root motion and the Blender axis rotation; "Root" hangs below it.
- For every sampled frame the global joint matrices are computed and compared with the rest pose of
  entity/biped.json (both in Blender space, so the axis convention cancels out).
- The vanilla player model has straight limbs, so each limb points from its pivot to the grip/foot of the Epic Fight
  limb, and its twist follows the hand/tool (arms) or thigh (legs; walk/run cycles keep the legs facing forward).
  Torso and head take the joint's rotation. Head and arms stay attached to the vanilla torso box; when a straight
  leg would reach into the ground, the whole body is lifted.
- Output angles are vanilla ModelPart rotations in degrees (PAL assigns Bedrock rotations 1:1 to xRot/yRot/zRot,
  order Z*Y*X); positions are pivot offsets in pixels (PAL negates y).

Usage: ef_to_pal.py <armature.json> <output.json> <prefix> <animation.json>...
"""
import json
import math
import os
import sys

import numpy as np

FPS = 40  # two keyframes per game tick: PAL interpolates Euler angles linearly, fast swings need dense keys
PX = 16.0  # pixels per block

# Blender armature space -> vanilla model space (x = left, y = down, z = back).
B2M = np.array([[-1.0, 0.0, 0.0], [0.0, 0.0, -1.0], [0.0, -1.0, 0.0]])

# Vanilla player model pivots (model space: x = left, y = down, z = back) and leg length in pixels.
VANILLA_PIVOTS = {"right_arm": np.array([-5.0, 2.0, 0.0]), "left_arm": np.array([5.0, 2.0, 0.0]),
                  "right_leg": np.array([-1.9, 12.0, 0.0]), "left_leg": np.array([1.9, 12.0, 0.0])}
LEG_SEGMENT = 6.0  # thigh and shin each half of the 12 px leg (Bendable Cuboids bends a limb in its middle)
# Natural bend direction (Bendable Cuboids bends like rotX of the lower half): elbows forward (-z), knees back (+z).
ARM_BEND_SIGN = -1.0
LEG_BEND_SIGN = 1.0
GROUND_Y = 24.0
# Left-hand items: Epic Fight (1.21.1) and vanilla 26.3 both draw them with the model's left-hand display, whose
# rotation the renderer negates once more, so no correction is needed: the left item bone follows Tool_L like the
# right one. Checked on the animation bench 2026-12-05 (close-ups: grip in the hand, both blades hang outwards).
# The earlier corrections ("rz180", "A" = half turn plus grip offset) rested on a wrong premise and made the second
# dagger and sword float; they stay selectable for comparison only. The wrong-looking test dagger came from its item
# model, which lacked a left-hand display (fixed in models/item/test).
LEFT_ITEM_FIX = os.environ.get("LEFT_ITEM_FIX", "none")
# Vanilla handheld item display (third person): rotation [0, -90, 55] (right) / [0, 90, -55] (left), JOML rotationXYZ.
HANDHELD_TRANSLATION = np.array([0.0, 4.0, 0.5])


def _rot_xyz(x, y, z):
    rx, ry, rz = (math.radians(v) for v in (x, y, z))
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    mx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    my = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    mz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return mx @ my @ mz


LEFT_K = _rot_xyz(0, 90, -55) @ _rot_xyz(0, -90, 55).T
# Blender (x right, y forward, z up) -> player frame (x left, y up, z forward): Epic Fight's Blender-to-Minecraft
# rotation followed by diag(-1, 1, -1).
SWING_FRAME = np.diag([-1.0, 1.0, -1.0]) @ np.array([[1.0, 0, 0], [0, 0, 1.0], [0, -1.0, 0]])
ELBOW_Y = 4.0  # Bendable Cuboids bends the arm 0.25 block below its pivot (middle of the 12 px arm)
MAX_ARM_SHIFT = 3.0
GRIP_STATS = []
DEBUG_JOINTS = os.environ.get("EF_DEBUG_JOINTS") == "1"

LOOPING_HINTS = ("idle", "walk", "run", "hold_", "sneak", "swim", "fly", "float", "climb", "sit", "kneel")


def mat(values):
    return np.array(values, dtype=float).reshape(4, 4)


# ---------- quaternion helpers (w, x, y, z) ----------
def quat_from_matrix(m):
    r = m[:3, :3]
    t = np.trace(r)
    if t > 0:
        s = math.sqrt(t + 1.0) * 2
        return np.array([0.25 * s, (r[2, 1] - r[1, 2]) / s, (r[0, 2] - r[2, 0]) / s, (r[1, 0] - r[0, 1]) / s])
    if r[0, 0] > r[1, 1] and r[0, 0] > r[2, 2]:
        s = math.sqrt(1.0 + r[0, 0] - r[1, 1] - r[2, 2]) * 2
        return np.array([(r[2, 1] - r[1, 2]) / s, 0.25 * s, (r[0, 1] + r[1, 0]) / s, (r[0, 2] + r[2, 0]) / s])
    if r[1, 1] > r[2, 2]:
        s = math.sqrt(1.0 + r[1, 1] - r[0, 0] - r[2, 2]) * 2
        return np.array([(r[0, 2] - r[2, 0]) / s, (r[0, 1] + r[1, 0]) / s, 0.25 * s, (r[1, 2] + r[2, 1]) / s])
    s = math.sqrt(1.0 + r[2, 2] - r[0, 0] - r[1, 1]) * 2
    return np.array([(r[1, 0] - r[0, 1]) / s, (r[0, 2] + r[2, 0]) / s, (r[1, 2] + r[2, 1]) / s, 0.25 * s])


def quat_to_matrix(q):
    w, x, y, z = q / np.linalg.norm(q)
    return np.array([
        [1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)],
        [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)],
        [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)],
    ])


def slerp(a, b, t):
    dot = float(np.dot(a, b))
    if dot < 0:
        b = -b
        dot = -dot
    if dot > 0.9995:
        q = a + t * (b - a)
        return q / np.linalg.norm(q)
    theta = math.acos(dot)
    return (math.sin((1 - t) * theta) * a + math.sin(t * theta) * b) / math.sin(theta)


# ---------- armature ----------
def load_armature(path):
    hierarchy = json.load(open(path))["armature"]["hierarchy"]
    parents, local = {}, {}

    def walk(node, parent):
        parents[node["name"]] = parent
        local[node["name"]] = mat(node["transform"])
        for child in node.get("children", []):
            walk(child, node["name"])

    for root in hierarchy:
        walk(root, None)
    return parents, local


def globals_from(parents, local):
    out = {}

    def g(name):
        if name not in out:
            p = parents[name]
            out[name] = local[name] if p is None else g(p) @ local[name]
        return out[name]

    for name in parents:
        g(name)
    return out


# ---------- animation sampling ----------
def sampler(entry):
    times = entry["time"]
    mats = [mat(t) for t in entry["transform"]]
    quats = [quat_from_matrix(m) for m in mats]
    for i in range(1, len(quats)):  # keep quaternions in one hemisphere for smooth slerp
        if np.dot(quats[i - 1], quats[i]) < 0:
            quats[i] = -quats[i]
    trans = [m[:3, 3] for m in mats]

    def at(t):
        if t <= times[0]:
            i, f = 0, 0.0
        elif t >= times[-1]:
            i, f = len(times) - 1, 0.0
        else:
            i = max(k for k in range(len(times)) if times[k] <= t)
            f = (t - times[i]) / (times[i + 1] - times[i])
        if f == 0.0 or i + 1 >= len(times):
            q, p = quats[i], trans[i]
        else:
            q = slerp(quats[i], quats[i + 1], f)
            p = trans[i] + f * (trans[i + 1] - trans[i])
        m = np.eye(4)
        m[:3, :3] = quat_to_matrix(q)
        m[:3, 3] = p
        return m

    return at, times[-1]


def euler_zyx_deg(r):
    """Angles (x, y, z) with r = Rz(z) * Ry(y) * Rx(x), as vanilla ModelPart applies them."""
    y = math.asin(max(-1.0, min(1.0, -r[2, 0])))
    x = math.atan2(r[2, 1], r[2, 2])
    z = math.atan2(r[1, 0], r[0, 0])
    return [math.degrees(x), math.degrees(y), math.degrees(z)]


MAX_KEY_STEP = 12.0  # degrees per key step at most (else extra keys, up to MAX_SUBDIVISION per base frame)
MAX_SUBDIVISION = 12


WRAP_LIMIT = 190.0
WRAP_GAP = 0.0002


def wrap_channel(keys):
    """Keeps the angles of one rotation channel (time key -> [x, y, z] degrees) within +-WRAP_LIMIT; see convert."""
    items = sorted(keys.items(), key=lambda kv: float(kv[0]))
    out = {}
    offset = [0.0, 0.0, 0.0]
    previous_time = None
    for key, value in items:
        t = float(key)
        shifted = [v + o for v, o in zip(value, offset)]
        if any(abs(v) > WRAP_LIMIT for v in shifted) and previous_time is not None and t - previous_time > 2 * WRAP_GAP:
            # Keep the old offset just before this key, then jump to the wrapped angles.
            before = f"{t - WRAP_GAP:.5f}".rstrip("0").rstrip(".")
            out[before] = [round(v, 2) for v in shifted]
        for i in range(3):
            while value[i] + offset[i] > WRAP_LIMIT:
                offset[i] -= 360.0
            while value[i] + offset[i] < -WRAP_LIMIT:
                offset[i] += 360.0
        out[key] = [round(v + o, 2) for v, o in zip(value, offset)]
        previous_time = t
    return out


def euler_near(r, previous):
    """Euler angles of r closest to the previous keyframe. Every rotation has two Euler solutions; PAL interpolates
    the angles linearly, so jumping between the solutions (near y = +-90 degrees) spins a limb wildly in between."""
    x, y, z = euler_zyx_deg(r)
    candidates = [[x, y, z], [x + 180.0, 180.0 - y, z + 180.0]]
    if previous is None:
        # First key: the solution closest to the rest pose (all angles small), the same for every animation, so
        # blends between animations and from the vanilla pose stay short.
        wrap = lambda v: (v + 180.0) % 360.0 - 180.0
        candidates = [[wrap(v) for v in c] for c in candidates]
        return min(candidates, key=lambda c: sum(abs(v) for v in c))
    candidates = [unwrap(previous, c) for c in candidates]
    return min(candidates, key=lambda c: sum(abs(a - b) for a, b in zip(c, previous)))


def unwrap(previous, current):
    if previous is None:
        return current
    return [c + 360.0 * round((p - c) / 360.0) for p, c in zip(previous, current)]


def limb_rotation(direction, frame, previous_z):
    """Rotation that turns the vanilla limb (pointing down, front towards -z) to `direction`; its twist follows the
    rotation `frame` of the Epic Fight hand/thigh (all in model space).

    The twist is taken from the frame's front and side axes, each weighted by how far it stands off the limb, so it
    stays continuous when one axis swings close to the limb direction (a single reference flips the limb by 180
    degrees there)."""
    y_axis = direction / np.linalg.norm(direction)
    front = frame @ np.array([0, 0, -1.0])
    side = frame @ np.array([1.0, 0, 0])
    f = front - np.dot(front, y_axis) * y_axis
    sd = side - np.dot(side, y_axis) * y_axis
    z_from_front = -f
    z_from_side = np.cross(sd, y_axis)  # x = y cross z  =>  z = x cross y
    z_axis = z_from_front * np.linalg.norm(f) + z_from_side * np.linalg.norm(sd)
    if np.linalg.norm(z_axis) < 1e-4:
        z_axis = previous_z
    z_axis = z_axis - np.dot(z_axis, y_axis) * y_axis
    z_axis /= np.linalg.norm(z_axis)
    x_axis = np.cross(y_axis, z_axis)
    return np.column_stack([x_axis, y_axis, z_axis]), z_axis


def bent_limb(upper, lower, reference, natural_sign):
    """Upper limb rotation and bend angle (radians) for a limb bent in its middle (Bendable Cuboids): the upper half
    points along `upper`, the lower half along `lower`. The bend plane fixes the limb's twist; for an almost
    straight limb the twist of `reference` takes over smoothly."""
    y_axis = upper / np.linalg.norm(upper)
    lower_dir = lower / np.linalg.norm(lower)
    cross = np.cross(y_axis, lower_dir)
    straightness = np.linalg.norm(cross)
    x_ref = reference[:, 0]
    if straightness > 1e-4:
        x_bend = cross / straightness
        z_bend = np.cross(x_bend, y_axis)
        if math.copysign(1.0, float(np.dot(lower_dir, z_bend))) != natural_sign:
            x_bend = -x_bend
        weight = min(1.0, straightness / math.sin(math.radians(25)))
        x_axis = weight * x_bend + (1.0 - weight) * x_ref
    else:
        x_axis = x_ref
    x_axis = x_axis - np.dot(x_axis, y_axis) * y_axis
    if np.linalg.norm(x_axis) < 1e-6:
        x_axis = x_ref
    x_axis /= np.linalg.norm(x_axis)
    z_axis = np.cross(x_axis, y_axis)
    bend = math.atan2(float(np.dot(lower_dir, z_axis)), float(np.dot(lower_dir, y_axis)))
    return np.column_stack([x_axis, y_axis, z_axis]), bend


def rot_x(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[1.0, 0, 0], [0, c, -s], [0, s, c]])


def rot_z(angle):
    c, s = math.cos(angle), math.sin(angle)
    return np.array([[c, -s, 0.0], [s, c, 0.0], [0.0, 0.0, 1.0]])


def rot_y(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[c, 0, s], [0, 1.0, 0], [-s, 0, c]])


def limb_end(rotation, bend, segment):
    """End of a limb bent in its middle, relative to its pivot (model space)."""
    lower = np.array([0.0, math.cos(bend), math.sin(bend)]) * segment
    return rotation @ (np.array([0.0, segment, 0.0]) + lower)


def convert(armature, animation_path):
    parents, local = armature
    rest = globals_from(parents, local)
    data = json.load(open(animation_path))["animation"]
    samplers = {}
    length = 0.0
    for entry in data:
        at, end = sampler(entry)
        samplers[entry["name"]] = at
        length = max(length, end)
    coord_at = samplers.get("Coord")
    coord0 = coord_at(0.0) if coord_at else None

    def frame_globals(t):
        anim_local = dict(local)
        for name, at in samplers.items():
            if name in anim_local:
                anim_local[name] = at(t)
        out = {}

        def g(name):
            if name not in out:
                p = parents[name]
                if p is None:
                    base = anim_local[name]
                    if coord_at is not None and "Coord" in samplers:
                        # Root hangs below Coord in animations; keep Coord's rotation, drop root motion (moved later
                        # by the attack engine itself, not by the model).
                        c = coord_at(t).copy()
                        c[:3, 3] = coord0[:3, 3]
                        base = c @ anim_local[name]
                    out[name] = base
                else:
                    out[name] = g(p) @ anim_local[name]
            return out[name]

        for name in parents:
            g(name)
        return out

    # The first frame of the clip defines the root offset (animations are authored around the clip's root).
    def to_model(v):
        return B2M @ v

    def delta_rot(g_now, g_rest):
        return B2M @ (g_now[:3, :3] @ g_rest[:3, :3].T) @ B2M.T

    frames = max(2, int(math.ceil(length * FPS)) + 1)
    base_times = [min(length, i / FPS) for i in range(frames)]

    def run(times):
        bones = {b: {"rotation": {}, "position": {}} for b in ("head", "torso", "right_arm", "left_arm", "right_leg", "left_leg")}
        for limb in ("right_arm", "left_arm", "right_leg", "left_leg"):
            bones[limb]["bend"] = {}
        bones["right_item"] = {"rotation": {}}
        bones["left_item"] = {"rotation": {}}
        previous = {b: None for b in bones}
        previous_local = {"right_arm": None, "left_arm": None}
        local_arms = {"right_arm": {}, "left_arm": {}}
        cycle = os.path.basename(animation_path).startswith(("walk", "run"))
        debug_joints = {}
        previous_item = {"right_item": None, "left_item": None}
        prev_z = {"right_arm": np.array([0, 0, 1.0]), "left_arm": np.array([0, 0, 1.0]),
                  "right_leg": np.array([0, 0, 1.0]), "left_leg": np.array([0, 0, 1.0])}
        root_rest = rest["Root"][:3, 3]
        neck_rest = rest["Head"][:3, 3]
        swing = {"fps": FPS, "length": round(length, 4), "root": [], "tool_r": [], "tool_l": [], "torso": [], "shoulder_r": []}

        for t in times:
            on_base = any(abs(t - b) < 1e-9 for b in base_times)
            g = frame_globals(t)
            # Horizontal root motion stays out of the model (the attack engine moves the player instead); height
            # changes (crouching, jumping attacks) are kept.
            root_now = g["Root"][:3, 3]
            shift = np.array([root_now[0] - root_rest[0], root_now[1] - root_rest[1], 0.0])

            def pos(name, rest_point=None, g_name=None):
                point = rest_point if rest_point is not None else rest[name][:3, 3]
                gm = g[g_name or name]
                rm = rest[g_name or name]
                moved = gm[:3, :3] @ (rm[:3, :3].T @ (point - rm[:3, 3])) + gm[:3, 3]
                return to_model(moved - shift - point) * PX

            # Server data (hit detection, root motion): joints in the player's frame L = (left, up, forward), blocks,
            # feet at the origin, relative to the moving root; root = horizontal root motion since the start.
            motion = shift.copy()
            if coord_at is not None:
                coord_delta = coord_at(t)[:3, 3] - coord0[:3, 3]
                motion += np.array([coord_delta[0], coord_delta[1], 0.0])  # Epic Fight keeps most root motion in Coord
            if on_base:  # the server reads the swing at fixed FPS
                swing["root"].append([round(float(v), 4) for v in SWING_FRAME @ motion])
                for joint, out in (("Tool_R", "tool_r"), ("Tool_L", "tool_l"), ("Torso", "torso"), ("Shoulder_R", "shoulder_r")):
                    rot = SWING_FRAME @ g[joint][:3, :3]
                    org = SWING_FRAME @ (g[joint][:3, 3] - shift)
                    swing[out].append([round(float(v), 4) for v in list(rot.flatten()) + list(org)])

            key = f"{t:.5f}".rstrip("0").rstrip(".") if t else "0.0"
            torso_r = delta_rot(g["Chest"], rest["Chest"])
            rotations = {"head": delta_rot(g["Head"], rest["Head"]), "torso": torso_r}
            torso_off = pos(None, neck_rest, "Chest")
            positions = {
                # Head and arms hang on the vanilla torso box (pivot at the neck), so they never come off the body:
                # head pivot = neck, arm pivots = the torso's shoulder points.
                "head": torso_off,
                "torso": torso_off,
                "right_leg": pos("Thigh_R"),
                "left_leg": pos("Thigh_L"),
            }
            for side in ("right_arm", "left_arm"):
                positions[side] = torso_off + torso_r @ VANILLA_PIVOTS[side] - VANILLA_PIVOTS[side]
            bends = {}
            for side, arm, hand, tool in (("right_arm", "Arm_R", "Hand_R", "Tool_R"), ("left_arm", "Arm_L", "Hand_L", "Tool_L")):
                upper = to_model(g[hand][:3, 3] - g[arm][:3, 3])  # shoulder -> elbow (Hand_* sits at the elbow)
                lower = to_model(g[tool][:3, 3] - g[hand][:3, 3])  # elbow -> grip
                reference, _ = limb_rotation(upper, delta_rot(g[tool], rest[tool]), prev_z[side])
                rotations[side], bends[side] = bent_limb(upper, lower, reference, ARM_BEND_SIGN)
                prev_z[side] = rotations[side][:, 2]
            for side, thigh, leg in (("right_leg", "Thigh_R", "Leg_R"), ("left_leg", "Thigh_L", "Leg_L")):
                foot = g[leg][:3, 3] + g[leg][:3, 1] * 0.375
                upper = to_model(g[leg][:3, 3] - g[thigh][:3, 3])  # hip -> knee
                lower = to_model(foot - g[leg][:3, 3])  # knee -> foot
                # Walk/run cycles: the legs keep facing forward (a twisted leg box looks like scissors).
                frame = np.eye(3) if cycle else delta_rot(g[thigh], rest[thigh])
                reference, _ = limb_rotation(upper, frame, prev_z[side])
                rotations[side], bends[side] = bent_limb(upper, lower, reference, LEG_BEND_SIGN)
                prev_z[side] = rotations[side][:, 2]

            # When a foot would sink into the ground, lift the whole body.
            lowest = max(VANILLA_PIVOTS[s][1] + positions[s][1] + limb_end(rotations[s], bends[s], LEG_SEGMENT)[1]
                         for s in ("right_leg", "left_leg"))
            if lowest > GROUND_Y:
                for b in positions:
                    positions[b] = positions[b] + np.array([0.0, GROUND_Y - lowest, 0.0])

            if DEBUG_JOINTS:
                lift = positions["torso"] - torso_off
                debug_joints[key] = {j: (to_model(g[j][:3, 3] - shift) * PX + np.array([0.0, 24.0, 0.0]) + lift).round(2).tolist()
                                     for j in ("Head", "Chest", "Arm_R", "Hand_R", "Tool_R", "Arm_L", "Hand_L", "Tool_L",
                                               "Thigh_R", "Leg_R", "Thigh_L", "Leg_L")}

            # Wrist: turn the held item like Epic Fight's Tool joint. Epic Fight draws the item at
            # Tool * translate(0, 0, -0.13) * rotX(-90); vanilla at arm * bend * rotX(-90) * rotY(180), then PAL applies
            # the item bone as rotZ(-y) * rotY(-z) * rotX(-x).
            for side, item, tool in (("right_arm", "right_item", "Tool_R"), ("left_arm", "left_item", "Tool_L")):
                vanilla = rotations[side] @ rot_x(bends[side]) @ rot_x(-math.pi / 2) @ rot_y(math.pi)
                epic = B2M @ g[tool][:3, :3] @ rot_x(-math.pi / 2)
                fix = LEFT_ITEM_FIX if side == "left_arm" else None
                if fix == "rz180":
                    vanilla = vanilla @ rot_z(math.pi)
                target = epic
                if fix in ("A", "B"):
                    k = LEFT_K if fix == "A" else LEFT_K.T
                    target = epic @ k
                    arm = rotations[side] @ rot_x(bends[side])
                    offset = arm.T @ epic @ (np.eye(3) - k) @ HANDHELD_TRANSLATION
                    bones[item].setdefault("position", {})[key] = [round(float(offset[0]), 3), round(float(-offset[1]), 3),
                                                                   round(float(offset[2]), 3)]
                q = euler_near(vanilla.T @ target, previous_item[item])
                previous_item[item] = q
                bones[item]["rotation"][key] = [round(-q[0], 2), round(-q[2], 2), round(-q[1], 2)]

            # Grip: the vanilla hand ends where the arm's direction and length put it, Epic Fight's hand also follows the
            # shoulder joint (it rises when the arm goes over the head). Move the arm so the held item sits where Epic
            # Fight holds it, at most MAX_ARM_SHIFT pixels so the arm stays on the shoulder.
            lift = positions["torso"] - torso_off
            for side, tool, sign in (("right_arm", "Tool_R", 1.0), ("left_arm", "Tool_L", -1.0)):
                epic_grip = to_model((g[tool] @ np.array([0.0, 0.0, -0.13, 1.0]))[:3] - shift) * PX + np.array([0.0, 24.0, 0.0]) + lift
                pivot = VANILLA_PIVOTS[side] + positions[side]
                elbow = np.array([0.0, ELBOW_Y, 0.0])
                hand = rot_x(-math.pi / 2) @ rot_y(math.pi) @ np.array([sign, 2.0, -10.0])
                our_grip = pivot + rotations[side] @ (elbow + rot_x(bends[side]) @ (hand - elbow))
                delta = epic_grip - our_grip
                norm = float(np.linalg.norm(delta))
                if on_base:
                    GRIP_STATS.append(norm)
                if norm > MAX_ARM_SHIFT:
                    delta *= MAX_ARM_SHIFT / norm
                positions[side] = positions[side] + delta

            # Arms relative to the torso, for arm-only layers on top of another body pose (Epic Fight joint masks).
            for side in ("right_arm", "left_arm"):
                rot = euler_near(torso_r.T @ rotations[side], previous_local[side])
                previous_local[side] = rot
                local_arms[side][key] = [round(v, 2) for v in rot]
            for side in bends:
                bones[side]["bend"][key] = [round(math.degrees(bends[side]), 2), 0.0, 0.0]

            for bone in ("head", "torso", "right_arm", "left_arm", "right_leg", "left_leg"):
                rot = euler_near(rotations[bone], previous[bone])
                previous[bone] = rot
                bones[bone]["rotation"][key] = [round(v, 2) for v in rot]
                p = positions[bone]
                bones[bone]["position"][key] = [round(float(p[0]), 3), round(float(-p[1]), 3), round(float(p[2]), 3)]
        return bones, local_arms, swing, debug_joints

    # PAL interpolates Euler angles linearly between keys. Where a bone turns far between two keys (fast swings,
    # or near the Euler singularity), the straight line between the angles leaves the real path and the limb or the
    # held item spins through the body for a moment. Such intervals get extra keys until every step is small.
    bones, local_arms, swing, debug_joints = run(base_times)
    extra = []
    for a, b in zip(base_times, base_times[1:]):
        ka = f"{a:.5f}".rstrip("0").rstrip(".") if a else "0.0"
        kb = f"{b:.5f}".rstrip("0").rstrip(".") if b else "0.0"
        step = 0.0
        for bone in bones.values():
            rot = bone.get("rotation", {})
            if ka in rot and kb in rot:
                step = max(step, max(abs(x - y) for x, y in zip(rot[ka], rot[kb])))
        parts = min(MAX_SUBDIVISION, int(math.ceil(step / MAX_KEY_STEP)))
        extra += [a + (b - a) * k / parts for k in range(1, parts)]
    if extra:
        bones, local_arms, swing, debug_joints = run(sorted(base_times + extra))
    # PAL also blends linearly between animations (combo transitions, fades to the stance). Angles that wound up
    # past +-180 degrees during a swing would spin the limb or item the long way round in such a blend, so every
    # channel is kept within +-WRAP_LIMIT: where an angle leaves it, it jumps by 360 degrees within WRAP_GAP seconds
    # (the same rotation, too short to be seen).
    for bone in bones.values():
        if "rotation" in bone:
            bone["rotation"] = wrap_channel(bone["rotation"])
    for side in local_arms:
        local_arms[side] = wrap_channel(local_arms[side])
    name = os.path.splitext(os.path.basename(animation_path))[0]
    anim = {"animation_length": round(length, 4), "bones": bones, "_local_arms": local_arms, "_swing": swing}
    if DEBUG_JOINTS:
        anim["_joints"] = debug_joints  # Epic Fight joint positions for the preview tool, not used by PAL
    guard_hold = name.startswith("guard_") and not name.startswith("guard_break") and "_hit" not in name
    if name.startswith(LOOPING_HINTS) or "_idle" in name or "_walk" in name or "_run" in name or guard_hold:
        anim["loop"] = True
    return name, anim


# Epic Fight joint masks (animmodels/joint_mask/biped): a weapon's hold pose is layered over the walk/run cycle with
# only the arms. The masked variant keeps only these bones' rotations; the arms stay on the vanilla shoulders.
MASKS = {"arms": ("right_arm", "left_arm"), "right_arm": ("right_arm",)}
MASK_ITEMS = {"arms": ("right_item", "left_item"), "right_arm": ("right_item",)}


def masked(anim, mask):
    if mask == "upper":
        # Upper body over the walking legs (Epic Fight's "root_upper_joints" mask, e.g. the guard poses): torso, arms
        # and items as in the animation, the head only moves with the neck (it keeps following the view).
        bones = {bone: anim["bones"][bone] for bone in ("torso", "right_arm", "left_arm", "right_item", "left_item")}
        bones["head"] = {"position": anim["bones"]["head"]["position"]}
        return {**anim, "bones": bones}
    bones = {bone: {"rotation": anim["_local_arms"][bone], "bend": anim["bones"][bone]["bend"]} for bone in MASKS[mask]}
    bones.update({item: anim["bones"][item] for item in MASK_ITEMS[mask]})
    return {**anim, "bones": bones, "loop": True}


def trail_effects(animation_path):
    """Epic Fight's weapon trails of an animation (data/<name>.json next to it): animation time window, joint and
    optional lifetime/interpolation overrides of the weapon's own trail."""
    data = os.path.join(os.path.dirname(animation_path), "data", os.path.basename(animation_path))
    if not os.path.exists(data):
        return []
    trails = []
    for effect in json.load(open(data)).get("trail_effects", []):
        trail = {"start": effect["start_time"], "end": effect["end_time"],
                 "joint": {"Tool_R": "tool_r", "Tool_L": "tool_l"}[effect["joint"]]}
        for key in ("lifetime", "interpolations"):
            if key in effect:
                trail[key] = effect[key]
        trails.append(trail)
    return trails


def main():
    """Usage: ef_to_pal.py <armature.json> <output.json> <prefix> <animation.json>[:<mask>]...

    With ``:arms`` or ``:right_arm`` an additional animation ``<name>_<mask>`` with only those bones is written."""
    args = [a for a in sys.argv[1:] if not a.startswith("--swings=")]
    swings_out = next((a.split("=", 1)[1] for a in sys.argv[1:] if a.startswith("--swings=")), None)
    armature_path, output, prefix = args[:3]
    armature = load_armature(armature_path)
    animations = {}
    swings = {}
    for arg in args[3:]:
        path, _, mask = arg.partition(":")
        name, anim = convert(armature, path)
        if name.startswith(("hold_", "walk_", "run_")) or name in ("idle", "walk", "run") or name == "run_dual":
            # Stances last while the player looks around: the head keeps following the view (vanilla), only its
            # pivot moves with the neck.
            anim["bones"]["head"].pop("rotation")
        animations[prefix + name] = anim
        if not name.startswith("guard_"):
            anim["_swing"]["trails"] = trail_effects(path)
            swings[prefix + name] = anim["_swing"]
        if mask:
            animations[f"{prefix}{name}_{mask}"] = masked(anim, mask)
    for anim in animations.values():
        anim.pop("_local_arms", None)
        anim.pop("_swing", None)
    if swings_out:
        with open(swings_out, "w") as f:
            json.dump(swings, f, separators=(",", ":"))
        print(f"wrote swing data of {len(swings)} animations to {swings_out}")
    if GRIP_STATS:
        stats = sorted(GRIP_STATS)
        print(f"grip distance before the shift (px): median {stats[len(stats) // 2]:.2f}, "
              f"p90 {stats[int(len(stats) * 0.9)]:.2f}, max {stats[-1]:.2f}")
    with open(output, "w") as f:
        json.dump({"format_version": "1.8.0", "animations": animations}, f, separators=(",", ":"))
    print(f"wrote {len(animations)} animations to {output}")


if __name__ == "__main__":
    main()
