#!/usr/bin/env python3
"""Draws the bar textures of True HealthBar (own pixel art, spec section 13.2).

Every bar type has three images of the same kind as the YDM reference types: a frame, a fill and an empty part.
Fill and empty have the same size and sit at the same place inside the frame; the game draws the empty part in full
and the fill cropped to the health fraction. Coordinates must match BarType.java.

Run: python3 tools/healthbar/make_bars.py  (writes the PNG into the mod's resources)
"""
from pathlib import Path
from PIL import Image

OUT = Path(__file__).resolve().parents[2] / "minecraft/mods/healthbar/src/main/resources/assets/true_healthbar/textures/gui/bars.png"
img = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
px = img.load()


def hexc(c, a=255):
    c = c.lstrip("#")
    return (int(c[0:2], 16), int(c[2:4], 16), int(c[4:6], 16), a)


def put(x, y, c):
    px[x, y] = hexc(c) if isinstance(c, str) else c


def rect(x, y, w, h, c):
    for i in range(x, x + w):
        for j in range(y, y + h):
            put(i, j, c)


def rows(x, y, w, colors, round_ends=False):
    """Horizontal strip, one colour per row; round_ends leaves the corner pixels transparent."""
    h = len(colors)
    for j, c in enumerate(colors):
        for i in range(w):
            if round_ends and (j == 0 or j == h - 1) and (i == 0 or i == w - 1):
                continue
            put(x + i, y + j, c)


# ---- Frames with pointed ends (types 1 and 2): 126 x 11, inner 120 x 7 at (3, 2) ----
def pointed_frame(ox, oy, dark, mid, light):
    w, h = 126, 11
    for j in range(h):
        inset = abs(j - 5)  # 0 in the middle row, 5 at top/bottom
        inset = max(0, inset - 2)  # flat part over the middle, points at the ends
        for i in range(inset, w - inset):
            edge = i in (inset, w - inset - 1) or j in (0, h - 1)
            put(ox + i, oy + j, dark if edge else mid)
    # highlight along the top inner edge
    for i in range(4, w - 4):
        put(ox + i, oy + 1, light)
    # hole for the bar
    for j in range(2, 9):
        for i in range(3, 123):
            px[ox + i, oy + j] = (0, 0, 0, 0)


def boxed_frame(ox, oy, w, h, border, outer, rim, light, inner_dark=None):
    """Rectangular frame of `border` px around a transparent hole."""
    for j in range(h):
        for i in range(w):
            if i < border or i >= w - border or j < border or j >= h - border:
                c = rim
                if i == 0 or i == w - 1 or j == 0 or j == h - 1:
                    c = outer
                elif j == 1 and light:
                    c = light
                put(ox + i, oy + j, c)
    # rounded outer corners
    for (i, j) in ((0, 0), (w - 1, 0), (0, h - 1), (w - 1, h - 1)):
        px[ox + i, oy + j] = (0, 0, 0, 0)
    if inner_dark:
        for i in range(border - 1, w - border + 1):
            put(ox + i, oy + border - 1, inner_dark)
            put(ox + i, oy + h - border, inner_dark)
        for j in range(border - 1, h - border + 1):
            put(ox + border - 1, oy + j, inner_dark)
            put(ox + w - border, oy + j, inner_dark)


# Type 1: red bar, grey pointed frame
pointed_frame(0, 0, "#2e2e2e", "#8a8a8a", "#c8c8c8")
rows(0, 12, 120, ["#ff6b6b", "#e83030", "#d42222", "#c41a1a", "#a81414", "#8c1010", "#6e0b0b"], True)
rows(0, 20, 120, ["#3d0d0d", "#300909", "#2b0808", "#280707", "#250606", "#220606", "#1d0505"], True)

# Type 2: light green bar, same frame
pointed_frame(0, 28, "#2e2e2e", "#8a8a8a", "#c8c8c8")
rows(0, 40, 120, ["#b8f07a", "#8fd84a", "#7ccc3c", "#72c236", "#62ae2c", "#4f9422", "#3c7a18"], True)
rows(0, 48, 120, ["#22301a", "#1d2a15", "#1a2613", "#182311", "#162010", "#141d0e", "#11190c"], True)

# Type 3: dark red tube, olive-gold frame: 126 x 12, inner 120 x 6 at (3, 3)
boxed_frame(0, 56, 126, 12, 3, "#2a230e", "#7d6c2c", "#b9a458", "#3a3012")
rows(0, 69, 120, ["#4e0a0a", "#a52a24", "#e07a6c", "#b8352c", "#8c2018", "#5c0e0c"])
rows(0, 76, 120, ["#1e0f08", "#2a160c", "#2e180d", "#2a160c", "#24130a", "#1c0e07"])

# Type 5: blue glossy bar, gold frame: 126 x 12, inner 120 x 6 at (3, 3)
boxed_frame(0, 83, 126, 12, 3, "#3a2706", "#efb030", "#ffdc72", "#3a2706")
rows(0, 96, 120, ["#1b64a6", "#86ccf8", "#52aeea", "#3e9ce0", "#2c84c8", "#1d5f9c"])
rows(0, 103, 120, ["#2a1a0d", "#33200f", "#352211", "#33200f", "#2d1c0e", "#26170b"])


# Type 6: ornate gold rod with three gem nodes: 126 x 9; fill/empty 126 x 9 at (0, 0)
def node(cx, oy, colors, fill_only=False):
    """Diamond node, 15 wide and 9 high, centred at cx."""
    shape = [3, 5, 6, 7, 7, 7, 6, 5, 3]
    for j, half in enumerate(shape):
        for i in range(cx - half, cx + half + 1):
            edge = i in (cx - half, cx + half) or j in (0, 8)
            c = colors[0] if edge else colors[1] if j < 4 else colors[2]
            if fill_only and edge:
                continue
            put(i, oy + j, c)


NODES = (9, 62, 116)
# frame: gold rod
# rod: 4 rows (outline, gold, gold, outline) so the blue line can be 2 px thick
for i in range(126):
    put(i, 110 + 3, "#5a3a06")
    put(i, 110 + 4, "#f2c24c")
    put(i, 110 + 5, "#d99a24")
    put(i, 110 + 6, "#5a3a06")
for i in (0, 125):
    for j in (3, 4, 5, 6):
        put(i, 110 + j, "#5a3a06")
for cx in NODES:
    node(cx, 110, ("#5a3a06", "#ffd86a", "#d99a24"))
    # hole in the node for the gem
    for j, half in enumerate([0, 2, 3, 4, 4, 4, 3, 2, 0]):
        for i in range(cx - half + 1, cx + half):
            if half:
                px[i, 110 + j] = (0, 0, 0, 0)
# fill: blue line (2 px) on the rod + gems
for i in range(1, 125):
    put(i, 120 + 4, "#6cc0f4")
    put(i, 120 + 5, "#2f86d6")
for cx in NODES:
    for j, half in enumerate([0, 2, 3, 4, 4, 4, 3, 2, 0]):
        for i in range(cx - half + 1, cx + half):
            if half:
                put(i, 120 + j, "#8fd6ff" if j < 4 else "#2f86d6")
# empty: dark line (2 px) + dark gems
for i in range(1, 125):
    put(i, 130 + 4, "#3a2412")
    put(i, 130 + 5, "#2e1c0e")
for cx in NODES:
    for j, half in enumerate([0, 2, 3, 4, 4, 4, 3, 2, 0]):
        for i in range(cx - half + 1, cx + half):
            if half:
                put(i, 130 + j, "#3a2412")

# Type 7: flat red bar, thick dark brown frame: 126 x 12, inner 122 x 8 at (2, 2)
boxed_frame(0, 140, 126, 12, 2, "#24160b", "#45301c", None)
rows(0, 153, 122, ["#df4a4a"] + ["#d43c3c"] * 6 + ["#b83030"])
rows(0, 162, 122, ["#1a3d44"] + ["#204a52"] * 6 + ["#1a3d44"])


# Types 10–13: segmented bars with tick marks
def segmented(ox, oy, w, seg, fill_rows, tick, empty):
    """Frame (w+6) x 12 at (ox, oy); fill and empty (w x 6) below it."""
    boxed_frame(ox, oy, w + 6, 12, 3, "#262626", "#6a6a6a", "#9c9c9c", "#1c1c1c")
    rows(ox, oy + 13, w, fill_rows)
    for i in range(w):
        if i % seg == seg - 1 and i != w - 1:
            for j in range(6):
                put(ox + i, oy + 13 + j, tick)
        elif i % 5 == 4:
            put(ox + i, oy + 13, tick)
            put(ox + i, oy + 14, tick)
    rows(ox, oy + 20, w, [empty] * 6)


GREEN = ["#2f7a3a", "#48b25a", "#43a653", "#3e9b4d", "#368a44", "#2c7238"]
GREY = ["#6e6e6e", "#a8a8a8", "#9e9e9e", "#949494", "#868686", "#727272"]
segmented(128, 0, 100, 25, GREEN, "#163d1c", "#2a2430")   # type 10
segmented(128, 27, 105, 15, GREEN, "#163d1c", "#2a2430")  # type 11
segmented(128, 54, 100, 25, GREY, "#3e3e3e", "#2a2430")   # type 12
segmented(128, 81, 105, 15, GREY, "#3e3e3e", "#2a2430")   # type 13

OUT.parent.mkdir(parents=True, exist_ok=True)
img.save(OUT)
print("wrote", OUT)
