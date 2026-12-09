#!/usr/bin/env python3
"""Draws the True HealthBar boss bar frames (own pixel art, HB3c).

Every style is one 256x64 PNG in minecraft/mods/healthbar/src/main/resources/assets/true_healthbar/textures/gui/boss/:

  rows  0..4   bar background, 182x5 (drawn at x = -91, y = 0)
  rows  5..9   bar fill,       182x5 (cut to the boss progress)
  rows 16..47  frame overlay,  200x32 (drawn at x = -100, y = -13: the bar lies at x 9..190, y 13..17 of it)

The Cataclysm-inspired styles follow the build of L_Ender's Cataclysm boss bars (a dark housing around a 5-pixel bar,
coloured rims, rounded end caps, ornaments) without any boss-specific parts; the last five styles are own designs.

Usage: python3 tools/healthbar/make_boss_frames.py [--sheet out.png]
Prints the bounding boxes the Java side needs (BossStyle constants).
"""
import math
import os
import random
import sys

from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), '..', '..', 'minecraft', 'mods', 'healthbar', 'src', 'main',
                   'resources', 'assets', 'true_healthbar', 'textures', 'gui', 'boss')
W, H = 200, 32
BX0, BX1 = 9, 190          # bar columns inside the frame canvas
BY0, BY1 = 13, 17          # bar rows inside the frame canvas
CX = 99.5                  # mirror axis


def rgb(h):
    h = h.lstrip('#')
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


def mix(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)


class Frame:
    def __init__(self):
        self.px = {}
        self.window = set()

    # -- primitives -------------------------------------------------------------------------------------------
    def set(self, x, y, c, mirror=True):
        if c is None:
            return
        if 0 <= x < W and 0 <= y < H:
            self.px[(x, y)] = c
        if mirror:
            mx = W - 1 - x
            if 0 <= mx < W and 0 <= y < H:
                self.px[(mx, y)] = c

    def hline(self, x0, x1, y, c, mirror=True):
        for x in range(x0, x1 + 1):
            self.set(x, y, c, mirror)

    def vline(self, x, y0, y1, c, mirror=True):
        for y in range(y0, y1 + 1):
            self.set(x, y, c, mirror)

    def rect(self, x0, y0, x1, y1, c, mirror=True):
        for y in range(y0, y1 + 1):
            self.hline(x0, x1, y, c, mirror)

    def clear(self, x0, y0, x1, y1, mirror=True):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.px.pop((x, y), None)
                if mirror:
                    self.px.pop((W - 1 - x, y), None)

    def sprite(self, x, y, rows, pal, mirror=True, flip=False):
        """Draws an ASCII sprite; '.' and ' ' are transparent. flip mirrors the sprite itself."""
        for dy, row in enumerate(rows):
            if flip:
                row = row[::-1]
            for dx, ch in enumerate(row):
                if ch in '. ':
                    continue
                self.set(x + dx, y + dy, pal[ch], mirror)

    def center_sprite(self, y, rows, pal):
        """Draws a sprite centred on the mirror axis (rows must have an even width)."""
        w = len(rows[0])
        self.sprite(100 - w // 2, y, rows, pal, mirror=False)

    def socket(self, back, rim, gem, half=8):
        """Fills the middle ornament over the bar with a dark backing and sets a gem in it (the head goes there)."""
        for y in range(BY0 - 1, BY1 + 2):
            xs = [x for x in range(100 - half - 2, 100) if (x, y) in self.px]
            if not xs:
                continue
            for x in range(max(xs) + 1, 100):
                self.set(x, y, back)
        g0, g1, g2 = gem
        diamond = ['..ab..', '.abbc.', 'abbbcc', 'bbbccc'[:0] + 'abbccc', '.bccc.', '..cc..']
        diamond = ['..ab..', '.abbc.', 'abbbcc', 'bbbccc', '.bccc.', '..cc..']
        self.sprite(97, BY0 - 1, diamond, {'a': g0, 'b': g1, 'c': g2}, mirror=False)
        self.set(98, BY0, rim, mirror=False)

    def medallion(self, o, h, m, d, back, gem, inner=None):
        """Head socket in the middle: rounded 20x20 ring (4 layers, lit from above) around a 12x12 window at x 94..105,
        y 9..20. The window holds a dark backing and a gem; in the game the boss head replaces both, and the ring
        (stored separately as the rim layer) is drawn again on top of the head."""
        inner = inner or o
        size, layers, cut = 20, 4, 3
        x0, y0 = 90, 5
        for yy in range(size):
            for xx in range(size):
                dx, dy = min(xx, size - 1 - xx), min(yy, size - 1 - yy)
                if dx + dy < cut:
                    continue
                layer = min(dx, dy, dx + dy - cut)
                top = yy < size // 2
                if layer >= layers:
                    self.window.add((x0 + xx, y0 + yy))
                    c = back
                elif layer == 0:
                    c = o
                elif layer == 1:
                    c = h if top else m
                elif layer == 2:
                    c = m if top else d
                else:
                    c = inner
                self.set(x0 + xx, y0 + yy, c, mirror=False)
        g0, g1, g2 = gem
        self.sprite(96, 11, [
            '...ab...',
            '..aabc..',
            '.aabbcc.',
            'aabbbbcc',
            'bbbbbccc',
            '.bbbccc.',
            '..bccc..',
            '...cc...',
        ], {'a': g0, 'b': g1, 'c': g2}, mirror=False)

    def outline(self, c, keep_bar=True):
        add = []
        for (x, y) in list(self.px):
            for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                if (nx, ny) in self.px or not (0 <= nx < W and 0 <= ny < H):
                    continue
                if keep_bar and BX0 <= nx <= BX1 and BY0 <= ny <= BY1:
                    continue
                add.append((nx, ny))
        for p in add:
            self.px[p] = c

    def image(self):
        im = Image.new('RGBA', (W, H), (0, 0, 0, 0))
        for (x, y), c in self.px.items():
            im.putpixel((x, y), c)
        return im


def housing(f, rim_top, rim_bot, body, dark, inset=1):
    """Dark capsule around the bar: rows 11..19, rims on 11/12 and 18/19, rounded at the ends."""
    x0 = BX0 - 3
    f.ol = dark
    f.hline(x0 + 2, 99, 11, dark)
    f.hline(x0 + 1, 99, 12, rim_top)
    f.hline(x0 + 1, 99, 18, rim_bot)
    f.hline(x0 + 2, 99, 19, dark)
    f.vline(x0, 13, 17, dark)
    f.vline(x0 + 1, 13, 17, body)
    f.vline(x0 + 2, 13, 17, body)
    f.set(x0 + 1, 12, dark)
    f.set(x0 + 1, 18, dark)


def sym(half):
    """Mirrors left-half sprite rows into full symmetric rows."""
    return [row + row[::-1] for row in half]


def bar_rows(top, mid, low, n=5):
    """Five fill rows from three tones (highlight, colour, shadow)."""
    return [top, mid, mid, mix(mid, low, 0.5), low][:n]


def make_bar(fill, back, pattern=None, seed=1):
    """Background in the style colours; the fill is stored as grey (normalised luminance) so the game can tint it
    with the colour of the boss bar."""
    im = Image.new('RGBA', (256, 96), (0, 0, 0, 0))
    rnd = random.Random(seed)
    cells = {}
    for y in range(5):
        for x in range(182):
            im.putpixel((x, y), back[y])
            c = fill[y]
            if pattern:
                c = pattern(x, y, c, rnd) or c
            cells[(x, y)] = 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]
    top = max(cells.values())
    for (x, y), lum in cells.items():
        v = max(0, min(255, round((lum / top) ** 0.6 * 255)))
        im.putpixel((x, y + 5), (v, v, v, 255))
    return im


# ---------------------------------------------------------------------------------------------------------------
# Cataclysm-inspired, universal
# ---------------------------------------------------------------------------------------------------------------

def ender():
    """Thin violet rail with capsule ends and clasps (after the Ender Guardian bar, no boss parts)."""
    f = Frame()
    o, d, m, l, g = rgb('140a1c'), rgb('3b1f4f'), rgb('8a5aa8'), rgb('c9a0e0'), rgb('f2e9ff')
    housing(f, l, m, d, o)
    # end capsule with gem
    f.sprite(1, 10, [
        '..oooooo',
        '.oddmmdo',
        'odmlggmd',
        'odmgllmd',
        'odmlggmd',
        'odmgllmd',
        'odmlggmd',
        '.oddmmdo',
        '..oooooo',
    ], {'o': o, 'd': d, 'm': m, 'l': rgb('b46be0'), 'g': rgb('e9c7ff')})
    # clasps at 1/4 and the middle
    clasp = ['oooo', 'olmo', 'omdo', 'o..o', 'o..o', 'o..o', 'o..o', 'o..o', 'omdo', 'olmo', 'oooo']
    for x in (52,):
        f.sprite(x, 10, clasp, {'o': o, 'l': l, 'm': m, 'd': d})
    f.center_sprite(0, ['..oo..', '.olgo.', '.olgo.', 'olggmo', 'olgmmo', '.olmo.'],
                    {'o': o, 'l': rgb('f2d0ff'), 'g': g, 'm': m})
    f.sprite(84, 8, ['..o', '.lo', 'lmo', '.o.'], {'o': o, 'l': l, 'm': m})
    f.medallion(o, l, m, d, rgb('120818'), (rgb('f2e9ff'), rgb('c46cf0'), rgb('6a2a8f')))
    crystal = ['..o..', '.olo.', '.olmo', 'olgmo', 'olgmo', '.olmo', '..o..']
    f.sprite(2, 2, crystal, {'o': o, 'l': rgb('f2d0ff'), 'g': g, 'm': m})
    f.sprite(2, 22, crystal, {'o': o, 'l': rgb('f2d0ff'), 'g': g, 'm': m})
    for x, y in ((14, 8), (24, 6), (36, 9), (44, 7), (60, 8), (70, 5), (82, 8), (20, 22), (40, 23), (66, 21),
                 (86, 23)):
        f.set(x, y, rgb('e9c7ff') if (x + y) % 3 else m)
    fill = bar_rows(rgb('f6c8ff'), rgb('c35ee8'), rgb('6a2a8f'))
    back = [rgb('2a1838'), rgb('1e1029'), rgb('1e1029'), rgb('170c20'), rgb('120818')]

    def sparkle(x, y, c, rnd):
        if y in (1, 2) and rnd.random() < 0.05:
            return rgb('ffe8ff')
        return None
    return f, make_bar(fill, back, sparkle), 'light_purple', 12


def inferno():
    """Gold-rimmed tech housing with bracket pillars and flames (after the Ignis bar)."""
    f = Frame()
    o, d, b, r, g, h = rgb('1a0805'), rgb('3d1410'), rgb('5c2318'), rgb('b8641a'), rgb('f0b030'), rgb('ffe680')
    fill = bar_rows(rgb('fff08a'), rgb('ff9a1f'), rgb('c4380e'))
    back = [rgb('4a1a10'), rgb('3a130c'), rgb('3a130c'), rgb('2e0f0a'), rgb('240b07')]
    color = 'yellow'
    housing(f, g, r, b, o)
    f.hline(8, 99, 11, o)
    f.hline(8, 99, 10, None)
    # square end block with tick marks
    f.sprite(1, 9, [
        '.ooooooooooo',
        'oggggggggggo',
        'ogbbbbbbbbgo',
        'ogbhbhbbbbgo',
        'ogbbbbbbbbgo',
        'ogbhbhbbbbgo',
        'ogbbbbbbbbgo',
        'ogbhbhbbbbgo',
        'ogbbbbbbbbgo',
        'oggggggggggo',
        '.ooooooooooo',
    ], {'o': o, 'g': g, 'b': b, 'h': h})
    # circuit ticks on the rims
    for x in range(14, 46, 4):
        f.set(x, 11, g)
        f.set(x + 1, 19, r)
    # bracket pillars
    pillar = ['ooooo', 'ohggo', '.og..', '.og..', '.og..', '.og..', '.og..', '.og..', '.og..', 'ohggo', 'ooooo']
    pal = {'o': o, 'h': h, 'g': g}
    f.sprite(46, 10, pillar, pal)
    f.sprite(72, 10, pillar, pal)
    f.center_sprite(0, ['..hh..', '.hggh.', '.hggh.', 'hgrrgh', 'grbbrg', '.rbbr.'],
                    {'h': h, 'g': g, 'r': r, 'b': b})
    f.sprite(85, 7, ['oo.', 'ogo', '.og'], pal)
    f.sprite(85, 21, ['.og', 'ogo', 'oo.'], pal)
    f.medallion(o, g, r, b, rgb('1a0805'), (h, g, r), inner=d)

    flame = ['...h..', '..hg..', '..hgg.', '.hgrg.', '.grrgh', 'grbbrg', '.rbbr.']
    fpal = {'h': h, 'g': g, 'r': r, 'b': b}
    f.sprite(3, 2, flame, fpal)
    f.sprite(43, 4, flame[1:], fpal)
    f.sprite(69, 4, flame[1:], fpal)
    for x in (9, 30, 58, 86):
        f.set(x, 21, r)
        f.set(x + 1, 22, g)

    def flicker(x, y, c, rnd):
        if y == 0 and (x * 7) % 11 < 3:
            return mix(c, (255, 255, 255, 255), 0.4)
        if y == 4 and rnd.random() < 0.15:
            return mix(c, (0, 0, 0, 255), 0.25)
        return None
    return f, make_bar(fill, back, flicker, 3), color, 12


def abyss():
    """Black-violet housing with curling tendrils and glowing dots (after the Leviathan bar, without its face)."""
    f = Frame()
    o, d, b, v, l, g = rgb('07030d'), rgb('170a26'), rgb('241238'), rgb('6a2bd9'), rgb('9d5cff'), rgb('d9b8ff')
    housing(f, v, d, b, o)
    hook_up = ['..ll', '.l..', 'l...', 'l...', '.v..']
    hook_dn = ['.v..', 'l...', 'l...', '.l..', '..ll']
    for i, x in enumerate(range(16, 92, 13)):
        if i % 2 == 0:
            f.sprite(x, 6, hook_up, {'l': l, 'v': v})
        else:
            f.sprite(x, 20, hook_dn, {'l': l, 'v': v})
        f.set(x + 6, 11 if i % 2 else 19, g)
    # thorny spikes on top
    for x in range(20, 96, 9):
        f.set(x, 10, d)
        f.set(x, 9, b)
    f.sprite(0, 10, [
        '..oooo..',
        '.obbbbo.',
        'obvllvbo',
        'obl..lbo',
        'obl.glbo',
        'obl..lbo',
        'obvllvbo',
        '.obbbbo.',
        '..oooo..',
    ], {'o': o, 'b': b, 'v': v, 'l': l, 'g': g})
    f.sprite(84, 1, ['.ll.', 'l..l', 'l...', '.l..', '.lv.', '..vv'], {'l': l, 'v': v})
    f.sprite(84, 24, ['..vv', '.lv.', '.l..', 'l...', 'l..l', '.ll.'], {'l': l, 'v': v})
    f.medallion(o, l, v, b, rgb('07030d'), (g, l, v), inner=d)
    fill = bar_rows(rgb('e3c4ff'), rgb('8a3cf0'), rgb('3b1385'))
    back = [rgb('1c0d30'), rgb('140924'), rgb('140924'), rgb('0e061a'), rgb('0a0413')]

    def ripple(x, y, c, rnd):
        if (x + y * 3) % 17 == 0:
            return mix(c, (255, 255, 255, 255), 0.35)
        return None
    return f, make_bar(fill, back, ripple, 5), 'dark_purple', 14


def netherite():
    """Charcoal steel housing with a glowing inner seam and clamps (after the Netherite Monstrosity bar)."""
    f = Frame()
    o, d, s, m, l, e, y = (rgb('0d0b0c'), rgb('241f22'), rgb('3a3236'), rgb('574c52'), rgb('7a6d72'),
                           rgb('e0561a'), rgb('ffb347'))
    housing(f, m, s, d, o)
    f.hline(10, 99, 11, d)
    f.hline(10, 99, 19, d)
    for x in range(12, 98, 3):
        f.set(x, 12, e if x % 2 else y)
    for x in range(13, 98, 5):
        f.set(x, 18, e)
    clamp = ['oooooooooooo', 'ollllllllllo', 'osmmmmmmmmso', 'o..........o', 'o..........o', 'o..........o',
             'o..........o', 'o..........o', 'osmmmmmmmmso', 'ollllllllllo', 'oooooooooooo']
    pal = {'o': o, 'l': l, 'm': m, 's': s, 'e': e, 'y': y, 'd': d}
    f.sprite(1, 10, ['.ooooooo', 'olllllll', 'omyesmmm', 'om.....d', 'om.....d', 'om.....d', 'om.....d',
                     'om.....d', 'omyesmmm', 'olllllll', '.ooooooo'], pal)
    f.sprite(32, 10, clamp, pal)
    f.sprite(88, 0, ['o....', 'mo...', 'lmo..', '.lmo.', '..lmo', '...lm'], pal)
    f.medallion(o, l, m, s, rgb('0d0b0c'), (y, e, rgb('8a2a0c')), inner=d)
    for x, yy in ((93, 7), (106, 7), (93, 22), (106, 22)):
        f.set(x, yy, y, mirror=False)
    for x in (36, 39):
        f.set(x, 11, y)
    fill = bar_rows(rgb('fff1a8'), rgb('ff7a1a'), rgb('a3200c'))
    back = [rgb('3a1a12'), rgb('2a120d'), rgb('2a120d'), rgb('1f0d09'), rgb('170906')]

    def lava(x, y, c, rnd):
        v = math.sin(x * 0.35) + math.sin(x * 0.13 + y)
        if v > 1.3:
            return mix(c, (255, 240, 170, 255), 0.45)
        if v < -1.4:
            return mix(c, (90, 10, 0, 255), 0.4)
        return None
    return f, make_bar(fill, back, lava, 7), 'red', 12


def ancient():
    """Sandstone and gold relic frame with scrolls (after the Remnant/Harbinger bars, without skull and weapons)."""
    f = Frame()
    o, b, s, t, g, h, gem = (rgb('2a1608'), rgb('5e3a1c'), rgb('a07a4a'), rgb('d8bd86'), rgb('e8b33a'),
                             rgb('fff0b0'), rgb('2fb8a8'))
    housing(f, t, s, b, o)
    pal = {'o': o, 'b': b, 's': s, 't': t, 'g': g, 'h': h, 'c': gem, 'C': rgb('a8fff0')}
    f.sprite(0, 6, [
        '...ooo.....',
        '..ohgto....',
        '.ogto.o....',
        '.ogo..oo...',
        'oggoooggo..',
        'ohtttttgo..',
        'ogs.....o..',
        'ogs.....o..',
        'ogs.....o..',
        'ogs.....o..',
        'ogs.....o..',
        'ohtttttgo..',
        'oggoooggo..',
        '.ogo..oo...',
        '.ogto.o....',
        '..ohgto....',
        '...ooo.....',
    ], pal)
    scroll_up = ['.ooo.', 'oghgo', 'og.oo', '.og..']
    scroll_dn = ['.og..', 'og.oo', 'oghgo', '.ooo.']
    for x in (30, 66):
        f.sprite(x, 7, scroll_up, pal)
        f.sprite(x, 20, scroll_dn, pal)
        f.sprite(x + 6, 7, scroll_up, pal, flip=True)
        f.sprite(x + 6, 20, scroll_dn, pal, flip=True)
    for x in range(14, 98, 6):
        f.set(x, 11, g)
    f.center_sprite(0, ['...oooo...', '..ohggto..', '..ogo.ogo.'[:-1] + '.', '..ogoogo..', '...oggo...',
                        '..oggggo..'], pal)
    f.sprite(83, 9, ['...ooo', '.oohgo', 'ohgt..', 'og....', '.o....'], pal)
    f.sprite(83, 18, ['.o....', 'og....', 'ohgt..', '.oohgo', '...ooo'], pal)
    f.medallion(o, h, g, s, rgb('2a1608'), (rgb('d0fff4'), gem, rgb('146a62')), inner=b)
    fill = bar_rows(rgb('fff3c0'), rgb('e8b33a'), rgb('9a5e14'))
    back = [rgb('4a3218'), rgb('3a2712'), rgb('3a2712'), rgb('2e1e0e'), rgb('24170a')]

    def sand(x, y, c, rnd):
        if rnd.random() < 0.08:
            return mix(c, (120, 70, 20, 255), 0.3)
        return None
    return f, make_bar(fill, back, sand, 11), 'gold', 14


def tempest():
    """Pale gold rail with storm-teal accents and lightning at the ends (after the Scylla bar, no creature)."""
    f = Frame()
    o, d, b, t, a, g, w = (rgb('0a1a22'), rgb('183a48'), rgb('2a6070'), rgb('5fd4e0'), rgb('b8f6ff'),
                           rgb('e0c070'), rgb('fff6d0'))
    housing(f, g, t, d, o)
    pal = {'o': o, 'd': d, 'b': b, 't': t, 'a': a, 'g': g, 'w': w}
    bolt = ['....oo', '...ota', '..ota.', '.otaao', 'otaaao', '..oat.', '..ota.', '.ota..', '.ot...', 'oo....']
    f.sprite(2, 1, bolt, pal)
    f.sprite(2, 20, list(reversed(bolt)), pal, flip=True)
    f.sprite(0, 10, ['..oooo', '.oggwo', 'ogtaao', 'ogt...', 'ogt...', 'ogt...', 'ogtaao', '.oggwo',
                     '..oooo'], pal)
    # wave crests along the rail
    crest = ['..aa..', '.a..t.', 't....b']
    for x in range(18, 96, 14):
        f.sprite(x, 8, crest, pal)
        f.sprite(x + 7, 20, list(reversed(crest)), pal)
    f.sprite(83, 2, ['...oo', '..ota', '.otao', 'otaao', '..oa.', '.oa..', '.o...'], pal)
    f.sprite(83, 22, ['...o.', '..oa.', '.oa..', 'oaato', 'oato.', 'ato..', 'oo...'], pal)
    f.medallion(o, w, g, t, rgb('0a1a22'), (w, a, t), inner=d)
    fill = bar_rows(rgb('e8ffff'), rgb('3cc8e8'), rgb('15648a'))
    back = [rgb('123848'), rgb('0d2a38'), rgb('0d2a38'), rgb('09202b'), rgb('061821')]

    def spark(x, y, c, rnd):
        if y in (1, 2, 3) and (x // 6) % 5 == 0 and (x + y) % 3 == 0:
            return rgb('ffffff')
        return None
    return f, make_bar(fill, back, spark, 13), 'aqua', 14


# ---------------------------------------------------------------------------------------------------------------
# Own designs
# ---------------------------------------------------------------------------------------------------------------

def royal():
    """Gold filigree on crimson velvet with a crown above the middle and fleur-de-lis ends."""
    f = Frame()
    o, v, V, g, G, h, r = (rgb('2a0a0e'), rgb('7a1424'), rgb('a8243a'), rgb('d49a28'), rgb('f2c94c'),
                           rgb('fff3b0'), rgb('e0334a'))
    housing(f, G, g, v, o)
    pal = {'o': o, 'v': v, 'V': V, 'g': g, 'G': G, 'h': h, 'r': r, 'b': rgb('4aa8ff')}
    f.sprite(0, 7, [
        '....o.....',
        '...oho....',
        '..oGGGo...',
        'o.oGgGo.o.',
        'oGoGgGoGo.',
        'oGGGgGGGoo',
        '.ogGGGgo..',
        '..ogggo...',
        '.oGGgGGo..',
        'oGg.o.gGo.',
        '.o.....o..',
    ], pal)
    f.sprite(0, 18, ['..ogggo...', '...oGo....', '....o.....'], pal)
    # filigree scrolls
    curl = ['.GGG.', 'G...G', 'G.G.G', 'G..G.', '.G...']
    for x in (22, 46, 70):
        f.sprite(x, 6, curl, pal)
        f.sprite(x, 20, list(reversed(curl)), pal)
        f.set(x + 2, 11, h)
    for x in range(14, 98, 4):
        f.set(x, 19, G)
    f.center_sprite(0, [
        '.o.....oo.....o.',
        'oho...oGGo...oho',
        'oGo..oGbbGo..oGo',
        'oGGooGGbbGGooGGo',
        'oGrGGGGGGGGGGrGo',
        'ohGGGGGGGGGGGGho',
        'oggggggggggggggo',
    ], pal)
    f.medallion(o, G, g, v, rgb('2a0a0e'), (rgb('d8ecff'), rgb('4aa8ff'), rgb('1a4aa0')), inner=rgb('5a0f1a'))
    fill = bar_rows(rgb('ffb0b8'), rgb('d61f3c'), rgb('6e0a1c'))
    back = [rgb('3a0c14'), rgb('2c080f'), rgb('2c080f'), rgb('22060b'), rgb('1a0408')]

    def sheen(x, y, c, rnd):
        if y == 1 and x % 24 < 6:
            return mix(c, (255, 230, 150, 255), 0.5)
        return None
    return f, make_bar(fill, back, sheen, 17), 'gold', 12


def bloodmoon():
    """Dark iron housing with spikes, hanging chains at the ends and a blood moon in the middle."""
    f = Frame()
    o, d, m, l, r, R, h = (rgb('0a0606'), rgb('231a1c'), rgb('3e3236'), rgb('6a5a60'), rgb('8a0f14'),
                           rgb('d42a2a'), rgb('ff8a7a'))
    housing(f, l, m, d, o)
    pal = {'o': o, 'd': d, 'm': m, 'l': l, 'r': r, 'R': R, 'h': h}
    for x in range(14, 96, 8):
        f.sprite(x, 7, ['..l..', '..m..', '.lmd.', '.lmd.'], pal)
        f.sprite(x + 4, 20, ['.lmd.', '.lmd.', '..m..', '..d..'], pal)
    # chain hanging from the end caps
    for k, yy in enumerate(range(20, 31, 3)):
        f.sprite(4 + (k % 2), yy, ['ol', 'lo'] if k % 2 else ['lo', 'ol'], pal)
    f.sprite(0, 9, [
        '.ooooooo..',
        'ollllllmo.',
        'olmmmmmmdo',
        'olmRro....',
        'olmrro....',
        'olmRro....',
        'olmrro....',
        'olmRro....',
        'olmmmmmmdo',
        'ollllllmo.',
        '.ooooooo..',
    ], pal)
    f.center_sprite(0, [
        '....oooooooo....',
        '..ooRRRRRRrroo..',
        '.oRhRRRRRRRrrro.',
        'oRhRRRRRRRRRrrro',
        'oRRRRRRRRRRRrrro',
        'oRRRRRRRRRRrrrro',
        'oRRRRRRRRRRrrrro',
    ], pal)
    f.sprite(86, 25, ['.l.', 'l.l', '.l.', 'l.l', '.d.'], pal)
    f.medallion(o, l, m, d, rgb('0a0606'), (h, R, r), inner=rgb('3a0a0e'))
    fill = bar_rows(rgb('ff9a8a'), rgb('c81424'), rgb('5a040c'))
    back = [rgb('2e0a0e'), rgb('22070a'), rgb('22070a'), rgb('190507'), rgb('120304')]

    def drip(x, y, c, rnd):
        if y >= 3 and (x % 13 in (0, 1)):
            return rgb('7a0410')
        if y == 0 and x % 11 == 5:
            return rgb('ffd0c8')
        return None
    return f, make_bar(fill, back, drip, 29), 'dark_red', 12


def arcane():
    """Runestone housing with glowing runes, floating crystals at the ends and a star sigil in the middle."""
    f = Frame()
    o, s, S, l, b, B, c = (rgb('0e0f1a'), rgb('2e3148'), rgb('474b6a'), rgb('6a7098'), rgb('3a6aff'),
                           rgb('8ab4ff'), rgb('e0ecff'))
    housing(f, l, S, s, o)
    pal = {'o': o, 's': s, 'S': S, 'l': l, 'b': b, 'B': B, 'c': c, 'p': rgb('b070ff')}
    runes = [['B.B', '.B.', 'B.B'], ['BBB', 'B..', 'BB.'], ['.B.', 'BBB', '.B.'], ['B..', 'BBB', '..B'],
             ['BB.', '.BB', 'B..']]
    for n, x in enumerate(range(16, 92, 12)):
        f.rect(x - 1, 7, x + 3, 11, o)
        f.rect(x, 8, x + 2, 10, s)
        f.sprite(x, 8, runes[n % len(runes)], pal, mirror=False)
        f.sprite(W - 3 - x, 8, runes[(n + 2) % len(runes)], pal, mirror=False)
        f.set(x + 1, 19, b)
    f.sprite(0, 2, [
        '...o...',
        '..oBo..',
        '.oBcBo.',
        '.oBBbo.',
        '..obo..',
        '...o...',
    ], pal)
    f.sprite(1, 23, ['...o..', '..oBo.', '.oBcbo', '..obo.', '...o..'], pal)
    f.sprite(0, 10, [
        '.ooooooo',
        'olSSSSSS',
        'olsbBbs.',
        'olsBcB..',
        'olsbBb..',
        'olsBcB..',
        'olsbBbs.',
        'olSSSSSS',
        'olSSSSSS'[:0] + '.ooooooo',
    ], pal)
    f.center_sprite(0, ['....oo....', '...oBBo...', '.ooBccBoo.', 'oBBccccBBo', '.ooBccBoo.', '...oBBo...'], pal)
    f.sprite(84, 8, ['.B.', 'BcB', '.B.'], pal)
    f.sprite(84, 19, ['.B.', 'BcB', '.B.'], pal)
    f.medallion(o, l, S, s, rgb('0e0f1a'), (c, B, b), inner=b)
    fill = bar_rows(rgb('dce8ff'), rgb('4a78ff'), rgb('2a1a9a'))
    back = [rgb('1a1c40'), rgb('131532'), rgb('131532'), rgb('0e1026'), rgb('0a0b1c')]

    def flow(x, y, c, rnd):
        v = math.sin(x * 0.25 - y * 0.9)
        if v > 0.85:
            return mix(c, (200, 140, 255, 255), 0.5)
        return None
    return f, make_bar(fill, back, flow, 31), 'blue', 14


STYLES = [
    ('ender', ender), ('inferno', inferno),
    ('abyss', abyss), ('netherite', netherite), ('ancient', ancient), ('tempest', tempest),
    ('royal', royal), ('bloodmoon', bloodmoon), ('arcane', arcane),
]


def rim_layer(frame, x0=80, width=40):
    """The frame around the head window (window pixels transparent), drawn again on top of the head."""
    im = frame.image().crop((x0, 0, x0 + width, H))
    for (x, y) in frame.window:
        if x0 <= x < x0 + width:
            im.putpixel((x - x0, y), (0, 0, 0, 0))
    return im


def build(name, fn):
    frame, bar, color, head = fn()
    frame.outline(frame.ol)
    im = bar
    im.alpha_composite(frame.image(), (0, 16))
    im.alpha_composite(rim_layer(frame), (0, 48))
    os.makedirs(OUT, exist_ok=True)
    im.save(os.path.join(OUT, name + '.png'))
    mid = frame.image().crop((50, 0, 150, H)).getbbox()
    return name, color, head, mid


def vanilla_socket():
    """Head socket for the vanilla and Barebones bars in vanilla greys: 16x16 at u 0, its rim alone at u 16."""
    f = Frame()
    o, h, m, d, inner, back = (rgb('101010'), rgb('b0b0b0'), rgb('6e6e6e'), rgb('3a3a3a'), rgb('1c1c1c'),
                               rgb('0a0a0a'))
    size, layers, cut = 16, 3, 2
    for yy in range(size):
        for xx in range(size):
            dx, dy = min(xx, size - 1 - xx), min(yy, size - 1 - yy)
            if dx + dy < cut:
                continue
            layer = min(dx, dy, dx + dy - cut)
            top = yy < size // 2
            if layer >= layers:
                f.window.add((xx, yy))
                c = back
            else:
                c = (o, h if top else m, inner)[layer]
            f.set(xx, yy, c, mirror=False)
    full = f.image().crop((0, 0, 16, 16))
    im = Image.new('RGBA', (32, 16), (0, 0, 0, 0))
    im.alpha_composite(full, (0, 0))
    im.alpha_composite(rim_layer(f, 0, 16).crop((0, 0, 16, 16)), (16, 0))
    im.save(os.path.join(OUT, 'socket.png'))


def sheet(path, results):
    rows = []
    for name, color, head, box in results:
        im = Image.open(os.path.join(OUT, name + '.png')).convert('RGBA')
        c = Image.new('RGBA', (220, 40), (54, 63, 99, 255))
        bar = Image.new('RGBA', (182, 5))
        width = 127
        bar.alpha_composite(im.crop((0, 0, 182, 5)), (0, 0))
        tinted = im.crop((0, 5, width, 10))
        tinted = Image.merge('RGBA', [b.point(lambda v, k=k: v * k // 255) for b, k in
                                      zip(tinted.split()[:3], (0xA2, 0x4F, 0xE8))] + [tinted.split()[3]])
        bar.alpha_composite(tinted, (0, 0))
        c.alpha_composite(bar, (10 + 9, 4 + 13))
        c.alpha_composite(im.crop((0, 16, 200, 48)), (10, 4))
        rows.append(c)
    out = Image.new('RGBA', (220, 40 * len(rows)))
    for i, r in enumerate(rows):
        out.paste(r, (0, i * 40))
    out.resize((out.width * 3, out.height * 3), Image.NEAREST).save(path)


if __name__ == '__main__':
    results = [build(n, fn) for n, fn in STYLES]
    vanilla_socket()
    for name, color, head, box in results:
        top, bottom = box[1] - BY0, box[3] - BY0
        # Name 3 px above the highest ornament; the next name starts 2 px below the lowest one.
        print(f'{name.upper()}(Kind.SHEET, -13, 200, 32, {bottom + 2 - (top - 12)}, {top - 12}, '
              f'{color}, {bottom + 1}, 2, {head}),')
    if '--sheet' in sys.argv:
        sheet(sys.argv[sys.argv.index('--sheet') + 1], results)
