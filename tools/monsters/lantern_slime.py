"""Lantern Slime (working name) - model, textures and animations (single source, see monsterkit.py).

Owner 2026-12-13 (reference picture): small, green, half see-through, flying, glowing lantern plant slimes - a
translucent green shell with small glowing seed cubes inside, a crown of long leaves, a curled stem on top and two
lobes underneath like a flower's calyx. The picture is a night scene with a shader, not a turnaround, so the texture
is painted after it in its colours (measured in the picture); the shell is translucent like the vanilla slime's
outer layer, and shell, seeds and lobes glow.

  python3 tools/monsters/lantern_slime.py                  textures + Java (layer, animations)
  python3 tools/monsters/lantern_slime.py preview [dir]    preview sheets
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import monsterkit as mk  # noqa: E402

NAME = "lantern_slime"
TEX_W, TEX_H = 64, 64
PACKAGE, CLASS = "lanternslime", "LanternSlime"
# Crown of leaves: (index, direction, length, width, rise). Four long leaves spread diagonally like the wings in the
# picture's front view, four short ones between them stand steeper.
Q = math.pi / 4
LEAVES = ((0, Q, 9, 6, 0.5), (1, 3 * Q, 9, 6, 0.5), (2, -3 * Q, 9, 6, 0.5), (3, -Q, 9, 6, 0.5),
          (4, 0.0, 5, 4, 0.95), (5, 2 * Q, 5, 4, 0.95), (6, 4 * Q, 5, 4, 0.95), (7, -2 * Q, 5, 4, 0.95))
TOP = 13                   # top of the shell, height above the ground in pixels


def build():
    r = mk.Rig()
    r.part("body", "root", 0, 8, 0)                           # pivot in the middle of the shell: it bobs and sways
    r.part("shell", "body", 0, 8, 0)
    r.box("shell", -4, 4, 3, TOP, -4, 4, "shell")
    r.part("seeds", "body", 0, 8, 0)                          # glowing seed cubes inside the shell
    r.box("seeds", -2.5, 0.5, 8.5, 11.5, -1.5, 1.5, "seed")
    r.box("seeds", 1, 3, 9, 11, -2, 0, "seed")
    r.box("seeds", -2, 1, 4.5, 7.5, -1, 2, "seed")
    r.box("seeds", 1, 3, 5, 7, 0, 2, "seed")
    r.part("stem", "body", 0, TOP, 0)                         # curled stem on top, like a hook
    r.box("stem", -0.5, 0.5, TOP, TOP + 4, -0.5, 0.5, "stem")
    r.box("stem", 0.5, 2.5, TOP + 3, TOP + 4, -0.5, 0.5, "stem")
    r.box("stem", 1.5, 2.5, TOP + 2, TOP + 3, -0.5, 0.5, "stem")
    for i, yaw, length, width, rise in LEAVES:                # crown of flat leaves, rising outwards
        name = f"leaf{i}"
        r.part(name, "body", 0, TOP, 0)
        r.by_name[name].rot = (-rise, yaw, 0.0)
        r.box(name, -width / 2, width / 2, TOP, TOP, -length - 0.5, -0.5, "leaf", skin=f"leaf{length}")
    for side, sign in (("right", -1), ("left", 1)):           # two lobes under the shell, like a calyx
        name = f"{side}_lobe"
        r.part(name, "body", sign * 1.6, 3.2, 0)
        r.by_name[name].rot = (0.0, 0.0, sign * 0.62)
        r.box(name, sign * 1.6 - 1.5, sign * 1.6 + 1.5, 0.7, 3.7, -1.5, 1.5, "lobe")
    parts = r.parts
    mk.pack(parts, TEX_W, TEX_H)
    return parts


# Colours measured in the reference picture (without its dark background and shader darkening).
SHELL = (98, 196, 22)
SHELL_LIGHT = (128, 214, 40)
SHELL_EDGE = (50, 132, 12)
SEED = [(132, 196, 18), (150, 206, 34), (172, 216, 70), (122, 186, 10)]
SEED_HI = (206, 234, 116)
LEAF = [(60, 132, 24), (72, 150, 28), (50, 116, 20), (84, 162, 32)]
LEAF_RIB = (42, 100, 16)
LEAF_TIP = (104, 180, 38)
STEM = [(52, 116, 20), (44, 102, 18)]
LOBE = [(84, 168, 12), (112, 190, 26), (60, 136, 8), (98, 178, 18)]
SHELL_ALPHA, EDGE_ALPHA = 150, 205


def _shell(face, a, b, fw, fh):
    edge = a in (0, fw - 1) or b in (0, fh - 1)
    if face in ("top", "bottom"):
        edge = a in (0, fw - 1) or b in (0, fh - 1)
    if edge:
        return SHELL_EDGE + (EDGE_ALPHA,)
    near = a in (1, fw - 2) or b in (1, fh - 2)
    c = SHELL if not near else (SHELL_LIGHT if (a + b) % 3 else SHELL)
    if mk.hash01("shell", face, a, b) < 0.18:
        c = SHELL_LIGHT
    return c + (SHELL_ALPHA,)


def _leaf(face, a, b, fw, fh):
    """A long serrated leaf, seen from above (b = 0 at the tip): midrib, lighter tip, jagged edges."""
    from_base = fh - 1 - b
    half = (fw - 1) / 2
    off = abs(a - half)
    # Narrower towards the tip, with notches along the edge like the picture's feathery leaves.
    allowed = half * min(1.0, (from_base + 2) / (fh * 0.75)) + 0.2
    if b == 0:
        allowed = 0.6
    if off > allowed or (off > allowed - 1 and (b + int(a > half)) % 3 == 0):
        return None
    if off < 0.6:
        return LEAF_RIB if face == "top" else LEAF[2]
    if b <= 1:
        return LEAF_TIP
    return LEAF[int(mk.hash01("leaf", face, a, b) * len(LEAF))]


def textures(parts):
    mats = mk.matrices(parts)
    filled = {}
    for part in parts:
        for index, box in enumerate(part.boxes):
            for face, (_, _, fw, fh) in mk.face_regions(box).items():
                grid = [[None] * fw for _ in range(fh)]
                for b in range(fh):
                    for a in range(fw):
                        if box.mat == "shell":
                            c = _shell(face, a, b, fw, fh)
                        elif box.mat == "seed":
                            c = SEED[int(mk.hash01("seed", part.name, index, face, a, b) * len(SEED))]
                            if a == 0 and b == 0 and face != "bottom":
                                c = SEED_HI
                        elif box.mat == "leaf":
                            c = _leaf(face, a, b, fw, fh) if face in ("top", "bottom") else None
                        elif box.mat == "stem":
                            c = STEM[(a + b) % 2]
                        else:   # lobe
                            c = LOBE[int(mk.hash01("lobe", face, a, b) * len(LOBE))]
                            if face == "top":
                                c = LOBE[2]
                        grid[b][a] = c
                filled[mk.face_key(part.name, index, face)] = grid
    del mats
    glows = lambda part, box, face, c: box.mat in ("shell", "seed", "lobe")  # noqa: E731
    return mk.bake(parts, filled, TEX_W, TEX_H, glows)


def spawn_egg(base_palette=None):
    spots = {(x, y): SEED[(x * 3 + y) % 4] for x, y in ((6, 6), (7, 6), (6, 7), (9, 9), (10, 9), (9, 10), (6, 11),
                                                          (7, 11))}
    spots.update({(x, y): LEAF[1] for x, y in ((5, 1), (6, 2), (10, 1), (9, 2), (7, 0), (8, 0))})
    return mk.egg_from(NAME, [SHELL, SHELL_LIGHT, SHELL_EDGE, SHELL], spots)


def _keys(*rows):
    return [tuple(row) for row in rows]


def animations():
    # Hovering: the whole lantern bobs slowly and sways a little; the leaves breathe, the lobes dangle.
    hover = {"body": {"pos": [(4.0 * k / 8, 0, 0.8 * math.sin(2 * math.pi * k / 8), 0) for k in range(9)],
                      "rot": [(4.0 * k / 8, 3 * math.sin(2 * math.pi * (k / 8 - 0.2)), 0,
                               4 * math.sin(2 * math.pi * (k / 8 - 0.1))) for k in range(9)]},
             "shell": {"scale": [(4.0 * k / 8, 1 + 0.04 * math.sin(4 * math.pi * k / 8),
                                  1 - 0.04 * math.sin(4 * math.pi * k / 8), 1 + 0.04 * math.sin(4 * math.pi * k / 8))
                                 for k in range(9)]},
             "stem": {"rot": mk.wave(4.0, (0, 0, 6), 0.3, 8)}}
    for i, *_ in LEAVES:
        hover[f"leaf{i}"] = {"rot": mk.wave(4.0, (-5, 0, 0), 0.1 * i, 8)}
    for side, sign in (("right", -1), ("left", 1)):
        hover[f"{side}_lobe"] = {"rot": mk.wave(4.0, (6, 0, sign * 5), 0.25, 8)}
    # Bump (only when it defends itself): the lantern squashes, lunges and springs back.
    bump = {"body": {"pos": _keys((0, 0, 0, 0), (0.15, 0, 0, 1.5), (0.3, 0, 0, -3.0), (0.6, 0, 0, 0)),
                     "rot": _keys((0, 0, 0, 0), (0.15, -10, 0, 0), (0.3, 14, 0, 0), (0.6, 0, 0, 0))},
            "shell": {"scale": _keys((0, 1, 1, 1), (0.15, 1.12, 0.86, 1.12), (0.3, 0.92, 1.1, 0.92), (0.6, 1, 1, 1))}}
    for i, *_ in LEAVES:
        bump[f"leaf{i}"] = {"rot": _keys((0, 0, 0, 0), (0.15, 12, 0, 0), (0.3, -18, 0, 0), (0.6, 0, 0, 0))}
    return [
        {"name": "HOVER", "length": 4.0, "loop": True, "bones": hover,
         "doc": "Hovering (always running): the lantern bobs and sways slowly, the shell wobbles like a slime, the "
                "leaves breathe and the lobes dangle."},
        {"name": "BUMP", "length": 0.6, "bones": bump,
         "doc": "Bump (when it defends itself): the lantern squashes, lunges forward and springs back."},
    ]


ANIMATION_DOC = """Keyframe animations of the Lantern Slime (vanilla animation system, like the warden's and the camel's).
Generated by tools/monsters/lantern_slime.py - edit the animations there, not here: the same data drives the preview
renderer. Rotations in degrees, positions in pixels and scales are added to the model's rest pose."""
PREVIEW_SCALE, PREVIEW_CENTRE = 18, (0, 6, 0)


def main(argv):
    from PIL import Image
    parts = build()
    base, glow = textures(parts)
    folder = mk.ASSETS / "entity" / NAME
    folder.mkdir(parents=True, exist_ok=True)
    base.save(folder / f"{NAME}.png")
    glow.save(folder / f"{NAME}_glow.png")
    spawn_egg().save(mk.ASSETS / "item" / f"{NAME}_spawn_egg.png")
    if "nojava" not in argv:
        client = mk.MOD / "client/java/net/mavenmc/monsters/client" / PACKAGE
        model = client / f"{CLASS}Model.java"
        s = model.read_text()
        start, end = "        // <generated-layer>\n", "        // </generated-layer>\n"
        a, b = s.index(start) + len(start), s.index(end)
        model.write_text(s[:a] + mk.java_layer(parts, TEX_W, TEX_H) + "\n" + s[b:])
        (client / f"{CLASS}Animations.java").write_text(mk.java_animations(
            f"net.mavenmc.monsters.client.{PACKAGE}", f"{CLASS}Animations", ANIMATION_DOC, animations()))
    if "preview" in argv:
        i = argv.index("preview")
        out = Path(argv[i + 1] if len(argv) > i + 1 and argv[i + 1] != "nojava" else "/tmp/monster_preview")
        out.mkdir(parents=True, exist_ok=True)
        views = [(0, -4), (-40, -14), (-90, -4), (-140, -14), (180, -4), (-50, -55)]
        mk.sheet([mk.render(parts, base, y * mk.D, p * mk.D, None, PREVIEW_SCALE, (480, 480), glow, False, PREVIEW_CENTRE,
                            tex_w=TEX_W) for y, p in views], 3).save(out / f"{NAME}_rest.png")
        mk.sheet([mk.render(parts, base, y * mk.D, p * mk.D, None, PREVIEW_SCALE, (480, 480), glow, True, PREVIEW_CENTRE,
                            tex_w=TEX_W) for y, p in views[:3]], 3).save(out / f"{NAME}_night.png")
        big = Image.new("RGBA", (TEX_W * 2, TEX_H), (40, 40, 40, 255))
        big.alpha_composite(base, (0, 0))
        big.alpha_composite(glow, (TEX_W, 0))
        big.resize((big.width * 6, big.height * 6), Image.NEAREST).save(out / f"{NAME}_texture.png")
    print(f"{NAME}: {sum(len(p.boxes) for p in parts)} cuboids in {len(parts)} parts")


if __name__ == "__main__":
    main(sys.argv)
