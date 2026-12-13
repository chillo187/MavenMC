"""Frill Lizard - model, textures and animations (single source, see monsterkit.py).

Owner concept sheet (2026-12-13, a lizard with a crest, shown with saddle and harness): a long, low teal lizard
with a pale greenish-beige belly, a tan head with the eyes on its sides, a fan of blue-green spikes around the back
of its head, dark spines along back and tail, sprawling legs with pale claws. A mount: about 1 block to its back,
2 blocks to the top of its fan, 4 blocks long with the tail. One model pixel is 14 sheet pixels.

The neck stands straight in the model; its lean (up when it stands or strolls, flat forward when it runs) and the
fan's spread are set in code from how fast it moves (FrillLizardModel). Saddle and harness are cuboids of their own
that are only drawn while it wears a saddle. Textures are painted in the sheet's palette.

  python3 tools/monsters/frill_lizard.py                  textures + Java (layer + animations)
  python3 tools/monsters/frill_lizard.py preview [dir]    preview sheets
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import monsterkit as mk  # noqa: E402
from monsterkit import View  # noqa: E402

NAME = "frill_lizard"
TEX_W, TEX_H = 128, 128
PACKAGE, CLASS = "frilllizard", "FrillLizard"
# The sheet's palette (its swatches) and lit tones read from its views.
BODY_DARK, BODY, BODY_LIGHT = (43, 77, 57), (60, 115, 92), (78, 136, 106)
BELLY, BELLY_LIGHT, SPINE = (139, 161, 121), (162, 182, 140), (26, 57, 35)
CREST_DARK, CREST, CREST_GREEN = (58, 95, 104), (67, 140, 136), (78, 161, 79)
FACE, FACE_DETAIL, FACE_SHADE = (207, 174, 132), (189, 150, 118), (168, 138, 107)
STRAP, SADDLE, METAL = (81, 47, 33), (128, 70, 42), (161, 158, 171)
EYE, EYE_LOW, PUPIL, LID = (236, 196, 46), (214, 140, 30), (20, 16, 12), (70, 48, 32)
TOOTH, MOUTH = (238, 232, 210), (96, 62, 44)

# The fan of spikes around the back of the head: (angle from straight up towards its left in degrees, length, tilt
# back in degrees, ring radius). An outer ring of long spikes and an inner ring of shorter ones between them.
FAN_CENTRE = (0.0, 25.0, -6.5)
# The spikes are longest on top and short below, where they would hide the neck (the sheet's side view).
def _length(angle, top):
    return top if abs(angle) <= 55 else top - 2 if abs(angle) <= 105 else top - 5


OUTER = [(a, _length(a, 11), 45 if abs(a) <= 105 else 60, 3.2) for a in range(-150, 151, 25)]
INNER = [(a + 12.5, _length(a + 12.5, 8), 60, 2.4) for a in range(-150, 150, 25)]
SPIKES = OUTER + INNER
SPIKE_PIVOTS = {}


def build():
    r = mk.Rig()
    r.part("body", "root", 0, 11, 0)
    r.box("body", -4, 4, 6, 16, -10, 12, "hide")                        # torso
    r.box("body", -3.5, 3.5, 7, 15, -12, -10, "hide")                   # chest
    for z in (-9, -6, 7, 10):                                           # spines along the back
        r.box("body", -1, 1, 16, 18, z, z + 2, "spine")
    # Saddle and harness (sheet): seat with pommel and cantle, flaps with buckles, girth, chest strap, side straps.
    r.part("saddle", "body", 0, 11, 0)
    r.box("saddle", -4.5, 4.5, 16, 17, -3, 6, "saddle")
    r.box("saddle", -3, 3, 17, 19, 4, 6, "saddle")
    r.box("saddle", -1, 1, 17, 18, -3, -2, "saddle")
    r.box("saddle", -5, -4, 10, 16, -2, 5, "flap")
    r.box("saddle", 4, 5, 10, 16, -2, 5, "flap")
    r.box("saddle", -4.5, 4.5, 5, 6, 1, 2, "strap")                     # girth under the belly
    r.box("saddle", -5, -4, 6, 10, 1, 2, "strap")
    r.box("saddle", 4, 5, 6, 10, 1, 2, "strap")
    r.box("saddle", -4, 4, 10, 11, -13, -12, "strap")                   # chest strap
    r.box("saddle", -5, -4, 10, 11, -12, -2, "strap")                   # side straps to the saddle
    r.box("saddle", 4, 5, 10, 11, -12, -2, "strap")
    r.part("neck", "body", 0, 13, -9)
    r.box("neck", -2.5, 2.5, 12, 25, -11.5, -6.5, "hide")
    r.part("head", "neck", 0, 24, -9)
    r.box("head", -3, 3, 22, 28, -13, -7, "face")                       # skull
    r.box("head", -2.5, 2.5, 22, 25, -18, -13, "face")                  # snout
    r.box("head", -2, 2, 25, 26, -17, -13, "face")                      # bridge of the snout
    # Teeth (owner 2026-12-13: more detail in the face): two at the front of the upper jaw, three along each side
    # showing over the lower jaw.
    for x in (-1.5, 0.5):
        r.box("head", x, x + 1, 21, 22, -18, -17, "tooth")
    for z in (-17, -15, -13):
        r.box("head", -3, -2, 21, 22, z, z + 1, "tooth")
        r.box("head", 2, 3, 21, 22, z, z + 1, "tooth")
    r.part("jaw", "head", 0, 22, -8)
    r.box("jaw", -2.5, 2.5, 20, 22, -17, -8, "face")
    for x in (-1.5, 0.5):                                               # lower front teeth (seen when it opens)
        r.box("jaw", x, x + 1, 22, 23, -17, -16, "tooth")
    r.part("bridle", "head", 0, 24, -9)
    r.box("bridle", -3, 3, 21.5, 25.5, -15, -14, "strap")               # noseband
    r.box("bridle", -3.5, -2.5, 22, 28, -10, -9, "strap")               # cheek straps
    r.box("bridle", 2.5, 3.5, 22, 28, -10, -9, "strap")
    for i, (angle, length, tilt, radius) in enumerate(SPIKES):
        a = math.radians(angle)
        px = FAN_CENTRE[0] + radius * math.sin(a)
        ph = FAN_CENTRE[1] + radius * math.cos(a)
        pz = FAN_CENTRE[2] - (0.5 if radius < 3.0 else 0.0)
        name = f"spike{i}"
        r.part(name, "head", px, ph, pz, (-math.radians(tilt), 0.0, a))
        r.box(name, px - 1, px + 1, ph, ph + length, pz - 1, pz + 1, "crest")
        SPIKE_PIVOTS[name] = (px, 24.0 - ph, pz)
    r.part("tail1", "body", 0, 11, 12)
    r.box("tail1", -3.5, 3.5, 7, 15, 12, 21, "hide")
    r.box("tail1", -1, 1, 15, 17, 14, 16, "spine")
    r.box("tail1", -1, 1, 15, 16, 18, 20, "spine")
    r.part("tail2", "tail1", 0, 10, 21)
    r.box("tail2", -2.5, 2.5, 7, 13, 21, 30, "hide")
    r.box("tail2", -1, 1, 13, 15, 23, 25, "spine")
    r.box("tail2", -1, 1, 13, 14, 27, 29, "spine")
    r.part("tail3", "tail2", 0, 9, 30)
    r.box("tail3", -2, 2, 7, 11, 30, 38, "hide")
    r.box("tail3", -0.5, 0.5, 11, 13, 32, 33, "spine")
    r.box("tail3", -0.5, 0.5, 11, 12, 35, 36, "spine")
    r.part("tail4", "tail3", 0, 8, 38)
    r.box("tail4", -1, 1, 7, 9, 38, 45, "hide")
    r.box("tail4", -0.5, 0.5, 9, 10, 40, 41, "spine")
    # Sprawling legs as on the sheet: the upper leg goes out and down from the body, the lower leg and the foot reach
    # forward (front) or back (hind), claws pointing forward at the front and outward at the back.
    r.part("right_front_leg", "root", -4, 11, -6)
    r.box("right_front_leg", -8, -4, 6, 12, -9, -5, "hide")             # upper arm
    r.box("right_front_leg", -9, -6, 1, 6, -12, -8, "hide")             # forearm
    r.box("right_front_leg", -10, -5, 0, 2, -14, -8, "hide")            # foot
    for x in (-10, -8, -6):
        r.box("right_front_leg", x, x + 1, 0, 1, -15, -14, "claw")
    r.mirror("right_front_leg")
    r.part("right_back_leg", "root", -4, 11, 9)
    r.box("right_back_leg", -9, -4, 6, 13, 6, 13, "hide")               # thigh
    r.box("right_back_leg", -9, -6, 1, 6, 11, 15, "hide")               # shin
    r.box("right_back_leg", -10, -5, 0, 2, 10, 17, "hide")              # foot
    for z in (11, 13, 15):
        r.box("right_back_leg", -11, -10, 0, 1, z, z + 1, "claw")
    r.mirror("right_back_leg")
    parts = r.parts
    mk.pack(parts, TEX_W, TEX_H)
    return parts


SHEET_SCALE = 14.0
SHEET = "/mnt/user-data/uploads/b139a235-image.png"
FRONT = View("front", (140.0, 630.0, 14.0, 14.0), only=(("body", 0),))
SIDE = View("side", (615.0, 630.0, 14.0, 14.0), only=(("body", 0),))
BACK = View("back", (1290.0, 630.0, 14.0, 14.0), only=(("body", 0),))
VIEWS = [FRONT, SIDE, BACK]
CROPS = {"front": (0, 170, 290, 650), "side": (270, 170, 1160, 650), "back": (1150, 170, 1448, 660)}
PREVIEW_SCALE, PREVIEW_CENTRE = 7, (0, 4, 8)
CMP_SCALE = 12
COLOURS = 20
OUTLINE = 25
KEEP_DARK = True
REACH = (0, 0)


def is_lava(c):
    return False


def is_rock(c):
    return True


def _tone(face, world, tones, cell=1.0, seed="lizard"):
    return tones[int(mk.hash01(seed, face, *[math.floor(v / cell) for v in world]) * len(tones))]


def plate(part, box, face, world, palette, rock, hot):
    part = part.name
    h = 24.0 - world[1]
    if box.mat == "hide":
        if face == "bottom" or (face == "north" and part in ("neck", "body") and abs(world[0]) < 2.6):
            return _tone(face, world, [BELLY, BELLY_LIGHT, BELLY])          # pale belly, throat and chest
        if face == "top":
            return _tone(face, world, [BODY_DARK, BODY, BODY_DARK, SPINE])
        if h < 8.0 and part in ("body", "tail1", "tail2", "tail3", "tail4") and face in ("east", "west"):
            return _tone(face, world, [BELLY, BODY, BELLY])                 # belly line along the flanks
        return _tone(face, world, [BODY, BODY_DARK, BODY_LIGHT, BODY, BODY], 2.0)
    if box.mat == "spine":
        return _tone(face, world, [SPINE, BODY_DARK, SPINE])
    if box.mat == "tooth":
        return TOOTH if face != "bottom" else (214, 206, 180)
    if box.mat == "claw":
        return _tone(face, world, [BELLY, BELLY_LIGHT])
    if box.mat == "face":
        if face == "bottom":
            return FACE_SHADE
        return _tone(face, world, [FACE, FACE_DETAIL, FACE, FACE, FACE_SHADE])
    if box.mat == "crest":                          # dark blue-green at the root, teal, a green tip
        p = SPIKE_PIVOTS[part]
        d = math.dist(p, world)
        tones = [CREST_DARK, CREST_DARK] if d < 2.5 else [CREST, CREST_DARK] if d < 5.0 else [CREST, CREST_GREEN]
        return _tone(face, world, tones)
    if box.mat in ("saddle", "flap"):
        return _tone(face, world, [SADDLE, SADDLE, (110, 58, 34)])
    if box.mat == "strap":
        return _tone(face, world, [STRAP, (96, 56, 38)])
    return None


def prepare(parts, faces, palette):
    """Everything is painted in the sheet's palette (the neck and the fan move, a reading would not fit them)."""
    for rows in faces.values():
        for row in rows:
            row[:] = [None] * len(row)


def finish(parts, filled, palette):
    """Eyes on the sides of the skull only (owner: two eyes), yellow with a black slit, as on the sheet; a buckle on
    each saddle flap and on the chest strap."""
    for face in ("east", "west"):
        grid = filled[mk.face_key("head", 0, face)]          # skull side: 6 wide (z), 6 high
        front = 0 if face == "west" else len(grid[0]) - 1    # the column at the front edge
        col = lambda i: front + (i if front == 0 else -i)   # noqa: E731 - i columns back from the front edge
        # The eye as on the sheet: a yellow iris (orange below) with a black slit pupil, a dark lid at the front corner
        # and a shadowed brow above it.
        for i, (top, bottom) in enumerate(((LID, LID), (EYE, EYE_LOW), (PUPIL, PUPIL), (EYE, EYE_LOW))):
            grid[2][col(i)] = top
            grid[3][col(i)] = bottom
        for i in range(4):
            grid[1][col(i)] = FACE_SHADE
    # The mouth: a dark line along the bottom of the snout, where it meets the lower jaw, on both sides and in front.
    head_boxes = [p for p in parts if p.name == "head"][0].boxes
    jaw_boxes = [p for p in parts if p.name == "jaw"][0].boxes
    for face in ("east", "west", "north"):
        grid = filled[mk.face_key("head", 1, face)]          # snout: its bottom row
        grid[-1] = [MOUTH] * len(grid[-1])
    del head_boxes, jaw_boxes
    saddle = [p for p in parts if p.name == "saddle"][0]
    for index, box in enumerate(saddle.boxes):
        if box.mat == "flap":
            for face in ("east", "west"):
                grid = filled[mk.face_key("saddle", index, face)]
                mid = len(grid[0]) // 2
                for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
                    grid[3 + dy][mid + dx] = METAL


def glows(part, box, face, c):
    return False


def spawn_egg(palette):
    spots = {(x, y): (CREST if (x + y) % 2 else CREST_GREEN) for x in range(4, 12) for y in range(0, 3)}
    spots.update({(x, y): FACE for x in range(6, 10) for y in range(3, 6)})
    spots.update({(x, 11): BELLY for x in range(4, 12)})
    spots.update({(x, 12): BELLY for x in range(5, 11)})
    return mk.egg_from(NAME, [BODY, BODY_DARK, BODY_LIGHT], spots)


def _keys(*rows):
    return [tuple(row) for row in rows]


def animations():
    # Walk / run (one cycle, the speed sets how fast it plays): diagonal legs swing together, the body sways, the
    # tail swings from side to side (owner 2026-12-13).
    def leg(phase):
        return {"rot": mk.wave(0.6, (40, 0, 0), phase, 8)}
    walk = {"right_front_leg": leg(0.0), "left_back_leg": leg(0.0), "left_front_leg": leg(0.5),
            "right_back_leg": leg(0.5),
            "body": {"rot": mk.wave(0.6, (0, 6, 0), 0.25, 8)},
            "tail1": {"rot": mk.wave(0.6, (0, 12, 0), 0.0, 8)},
            "tail2": {"rot": mk.wave(0.6, (0, 14, 0), 0.12, 8)},
            "tail3": {"rot": mk.wave(0.6, (0, 16, 0), 0.24, 8)},
            "tail4": {"rot": mk.wave(0.6, (0, 18, 0), 0.36, 8)}}
    # Standing: the tail swings slowly from side to side, the head looks about a little.
    idle = {"tail1": {"rot": mk.wave(3.0, (0, 6, 0), 0.0, 12)},
            "tail2": {"rot": mk.wave(3.0, (0, 8, 0), 0.1, 12)},
            "tail3": {"rot": mk.wave(3.0, (0, 10, 0), 0.2, 12)},
            "tail4": {"rot": mk.wave(3.0, (0, 12, 0), 0.3, 12)},
            "head": {"rot": mk.wave(6.0, (0, 10, 0), 0.0, 12)}}
    # Spit: the head draws back, then thrusts forward with the jaw wide open.
    spit = {"head": {"rot": _keys((0, 0, 0, 0), (0.2, -20, 0, 0), (0.35, 15, 0, 0), (0.7, 0, 0, 0))},
            "jaw": {"rot": _keys((0, 0, 0, 0), (0.25, 10, 0, 0), (0.35, 40, 0, 0), (0.55, 40, 0, 0), (0.7, 0, 0, 0))}}
    return [
        {"name": "WALK", "length": 0.6, "loop": True, "bones": walk,
         "doc": "Walk and run: diagonal legs swing together, the body sways, the tail swings from side to side."},
        {"name": "IDLE", "length": 6.0, "loop": True, "bones": idle,
         "doc": "Standing: the tail swings slowly from side to side, the head looks about a little."},
        {"name": "SPIT", "length": 0.7, "bones": spit,
         "doc": "Spit: the head draws back, then thrusts forward with the jaw wide open."},
    ]


ANIMATION_DOC = """Keyframe animations of the Frill Lizard (vanilla animation system, like the warden's and the camel's).
Generated by tools/monsters/frill_lizard.py - edit the animations there, not here: the same data drives the preview
renderer. Rotations in degrees are added to the model's rest pose; the neck's lean and the fan are set in code."""

if __name__ == "__main__":
    mk.run(sys.modules[__name__], sys.argv)
