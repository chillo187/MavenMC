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
    im = Image.new('RGBA', (256, 64), (0, 0, 0, 0))
    rnd = random.Random(seed)
    for y in range(5):
        for x in range(182):
            im.putpixel((x, y), back[y])
            c = fill[y]
            if pattern:
                c = pattern(x, y, c, rnd) or c
            im.putpixel((x, y + 5), c)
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
    f.center_sprite(9, [
        '..oooooooooo..',
        '.odmmllllmmdo.',
        'odmllggggllmdo',
        'om..........mo',
        'om..........mo',
        'om..........mo',
        'om..........mo',
        'om..........mo',
        'odmllggggllmdo',
        '.odmmllllmmdo.',
        '..oooooooooo..',
    ], {'o': o, 'd': d, 'm': m, 'l': l, 'g': g})
    f.socket(o, g, (rgb('f2e9ff'), rgb('c46cf0'), rgb('6a2a8f')), 7)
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


def inferno(palette='fire'):
    """Gold-rimmed tech housing with bracket pillars (after the Ignis bar, both flame colours)."""
    f = Frame()
    if palette == 'fire':
        o, d, b, r, g, h = rgb('1a0805'), rgb('3d1410'), rgb('5c2318'), rgb('b8641a'), rgb('f0b030'), rgb('ffe680')
        fill = bar_rows(rgb('fff08a'), rgb('ff9a1f'), rgb('c4380e'))
        back = [rgb('4a1a10'), rgb('3a130c'), rgb('3a130c'), rgb('2e0f0a'), rgb('240b07')]
        color = 'yellow'
    else:
        o, d, b, r, g, h = rgb('04141a'), rgb('0c2a33'), rgb('12404d'), rgb('1a8a9e'), rgb('3fe0f0'), rgb('c8fbff')
        fill = bar_rows(rgb('d0ffff'), rgb('35d6ea'), rgb('11708a'))
        back = [rgb('0f3640'), rgb('0b2a33'), rgb('0b2a33'), rgb('081f26'), rgb('06171d')]
        color = 'dark_aqua'
    housing(f, g, r, b, o)
    f.hline(8, 99, 11, o)
    f.hline(8, 99, 10, None)
    # square end block with tick marks
    f.sprite(1, 9, [
        '.ooooooooooo',
        'oggggggggggo',
        'ogbbbbbbbbgo',
        'ogbhbhb.....',
        'ogbbbbb.....',
        'ogbhbhb.....',
        'ogbbbbb.....',
        'ogbhbhb.....',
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
    f.center_sprite(8, [
        'oooo....oooo',
        'ohgo....oghO'.replace('O', 'o'),
        'ogoooooooogo',
        'og.og..go.go',
        'og.og..go.go',
        'og.og..go.go',
        'og.og..go.go',
        'og.og..go.go',
        'og.og..go.go',
        'ogoooooooogo',
        'ohgo....oghO'.replace('O', 'o'),
        'oooo....oooo',
    ], pal)

    f.socket(o, h, (h, g, r), 6)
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
    f.center_sprite(7, [
        '....oooooo....',
        '..oobbbbbboo..',
        '.obbvvllvvbbo.',
        'obv........vbo',
        'obl........lbo',
        'obl........lbo',
        'obl........lbo',
        'obl........lbo',
        'obl........lbo',
        'obv........vbo',
        '.obbvvllvvbbo.',
        '..oobbbbbboo..',
        '....oooooo....',
    ], {'o': o, 'b': b, 'v': v, 'l': l})
    f.socket(o, g, (g, l, v), 7)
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
    f.center_sprite(9, ['oooooooooooooooooo', 'olllllllllllllllll'[:-1] + 'o', 'osmymsmmmmmmsmymso',
                        'o................o', 'o................o', 'o................o', 'o................o',
                        'o................o', 'osmymsmmmmmmsmymso', 'olllllllllllllllll'[:-1] + 'o',
                        'oooooooooooooooooo'], pal)
    for x in (36, 39):
        f.set(x, 11, y)
    f.socket(o, y, (y, e, rgb('8a2a0c')), 9)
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
    f.center_sprite(5, [
        '......oooooo......',
        '.....ohgggggo.....'[:-1] + '.',
        '....oggooooggo....',
        '...ogo......ogo...',
        '..ogo........ogo..',
        '.oto..........oto.',
        'otso..........osto',
        'ogs............sgo',
        'ogs............sgo',
        'ogs............sgo',
        'ogs............sgo',
        'ogs............sgo',
        'otso..........osto',
        '.oto..........oto.',
        '..ogo........ogo..',
        '...ogo......ogo...',
        '....oggooooggo....',
        '.....oggccggo.....'[:-1] + '.',
        '......oooooo......',
    ], pal)
    f.socket(b, h, (rgb('d0fff4'), gem, rgb('146a62')), 9)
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
    f.center_sprite(6, [
        '.....oooooooo.....'[:-2] + '..',
        '...oowggggggwoo...',
        '..ogaat....taago..',
        '.oat..........tao.',
        '.ot............to.',
        'ogt............tgo',
        'ogt............tgo',
        'ogt............tgo',
        'ogt............tgo',
        'ogt............tgo',
        '.ot............to.',
        '.oat..........tao.',
        '..ogaat....taago..',
        '...oowggggggwoo...',
        '.....oooooooo.....'[:-2] + '..',
    ], pal)
    f.socket(d, w, (w, a, t), 8)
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
        '........oo........',
        '...o...oGGo...o...',
        '..oho..oGgo..oho..',
        '..oGo...oo...oGo..',
        '..oGGo.oGGo.oGGo..',
        '..oGrGoGbbGoGrGo..',
        '..oGGGGGbbGGGGGo..',
        '..ohGGGGGGGGGGho..',
        '..oggggggggggggo..',
        '..oooooooooooooo..',
        '.oGGo........oGGo.',
        'oGgo..........ogGo',
        'oGo............oGo',
        'oGo............oGo',
        'oGo............oGo',
        'oGo............oGo',
        'oGo............oGo',
        'oGgo..........ogGo',
        '.oGGo........oGGo.',
        '..oGGoooooooGGo...'[:-1] + '.',
        '....oooooooooo....',
    ], pal)
    f.socket(v, h, (rgb('d8ecff'), rgb('4aa8ff'), rgb('1a4aa0')), 9)
    fill = bar_rows(rgb('ffb0b8'), rgb('d61f3c'), rgb('6e0a1c'))
    back = [rgb('3a0c14'), rgb('2c080f'), rgb('2c080f'), rgb('22060b'), rgb('1a0408')]

    def sheen(x, y, c, rnd):
        if y == 1 and x % 24 < 6:
            return mix(c, (255, 230, 150, 255), 0.5)
        return None
    return f, make_bar(fill, back, sheen, 17), 'gold', 12


def frost():
    """Ice crystal housing with snow caps on top and icicles of different lengths below."""
    f = Frame()
    o, d, i, l, w, s = rgb('0b2238'), rgb('245a80'), rgb('5aa8d8'), rgb('a8e0ff'), rgb('f0fbff'), rgb('ffffff')
    housing(f, l, i, d, o)
    pal = {'o': o, 'd': d, 'i': i, 'l': l, 'w': w, 's': s}
    # snow caps
    rnd = random.Random(21)
    for x in range(8, 100):
        hgt = 1 + (1 if math.sin(x * 0.7) + math.sin(x * 0.31) > 0.6 else 0)
        for k in range(hgt):
            f.set(x, 10 - k, s if k == hgt - 1 else w)
    # icicles
    lengths = [3, 6, 2, 4, 8, 3, 5, 2, 7, 4, 3, 6]
    for n, x in enumerate(range(12, 98, 7)):
        ln = lengths[n % len(lengths)]
        for k in range(ln):
            f.set(x, 20 + k, w if k == 0 else (l if k < ln - 1 else i))
            if k < ln // 2:
                f.set(x + 1, 20 + k, i)
    f.sprite(0, 6, [
        '....oo....',
        '...owlo...',
        '..owllio..',
        '.owlliiio.',
        'owlllliiio',
        '.olw.iiio.',
        '.olw...o..',
        '.olw......',
        '.olw......',
        '.olw......',
        '.olw......',
        '.olw.iiio.',
        'owlllliiio',
        '.owlliiio.',
        '..owllio..',
        '...owio...',
        '....oo....',
    ], pal)
    f.center_sprite(4, sym([
        '........o',
        '.......ow',
        '....o..ow',
        '...owo.ow',
        '....owoow',
        '.....owwl',
        '..ooooowl',
        '.owwwlllw',
        'owl......',
        'oli......',
        'oli......',
        'oli......',
        'oli......',
        'oli......',
        'owl......',
        '.oiiiiiii',
        '..ooooooo',
    ]), pal)
    f.socket(d, s, (s, l, i), 8)
    fill = bar_rows(rgb('ffffff'), rgb('8fd8ff'), rgb('2f7fc0'))
    back = [rgb('183c58'), rgb('112e45'), rgb('112e45'), rgb('0c2336'), rgb('081a29')]

    def glint(x, y, c, rnd):
        if (x * 13 + y * 7) % 29 == 0:
            return rgb('ffffff')
        return None
    return f, make_bar(fill, back, glint, 19), 'aqua', 14


def verdant():
    """Oak housing wrapped in a vine with leaves and small flowers, mossy ends."""
    f = Frame()
    o, wd, w, wl, gd, g, gl, p, y = (rgb('1c1008'), rgb('4a2e14'), rgb('7a5030'), rgb('a07444'),
                                     rgb('1e5a1c'), rgb('3e9a2c'), rgb('8ad65a'), rgb('ff8ac8'), rgb('ffe14a'))
    housing(f, wl, w, wd, o)
    pal = {'o': o, 'd': wd, 'w': w, 'l': wl, 'G': gd, 'g': g, 'L': gl, 'p': p, 'y': y}
    # vine weaving over and under the rails
    for x in range(8, 100):
        yy = 15 + round(5.5 * math.sin((x - 8) * 0.22))
        if not (BY0 <= yy <= BY1):
            f.set(x, yy, g)
            f.set(x, yy + 1, gd)
    leaf_up = ['.Lg', 'LgG', 'gG.']
    leaf_dn = ['gG.', 'LgG', '.Lg']
    for x in range(12, 98, 9):
        yy = 15 + round(5.5 * math.sin((x - 8) * 0.22))
        if yy < BY0:
            f.sprite(x, yy - 3, leaf_up, pal)
        elif yy > BY1:
            f.sprite(x, yy + 1, leaf_dn, pal)
    for x in (27, 63, 88):
        yy = 15 + round(5.5 * math.sin((x - 8) * 0.22))
        if yy < BY0:
            f.sprite(x - 1, yy - 2, ['.p.', 'pyp', '.p.'], pal)
        elif yy > BY1:
            f.sprite(x - 1, yy, ['.p.', 'pyp', '.p.'], pal)
    f.sprite(0, 8, [
        '..GgLg..',
        '.oGggGo.',
        'oldwwdlo',
        'old..dlo',
        'old.....',
        'old.....',
        'old.....',
        'old.....',
        'old.....',
        'old..dlo',
        'oldwwdlo',
        '.oGgGgo.',
        '..gLGg..',
    ], pal)
    f.center_sprite(4, [
        '.......LgLg.......'[:-1] + '.',
        '.....LgGggGgL.....',
        '....gGoooooooGg...'[:-1] + '.',
        '...LGowllllwoGL...',
        '..gGowd....dwoGg..',
        '..Gowd......dwoG..',
        '..owd........dwo..',
        '.owd..........dwo.',
        '.owd..........dwo.',
        '.owd..........dwo.',
        '.owd..........dwo.',
        '.owd..........dwo.',
        '..owd........dwo..',
        '..Gowd......dwoG..',
        '..gGowdllllldwoGg.'[:-1] + '.',
        '...LGoooooooooGL..'[:-1] + '.',
        '....gGg.pp..gGg...'[:-1] + '.',
        '......L.py..L.....',
    ], pal)
    f.socket(wd, gl, (rgb('ffd0ec'), p, rgb('b0306a')), 8)
    fill = bar_rows(rgb('d8ff9a'), rgb('4cc232'), rgb('1a6a1a'))
    back = [rgb('2a3a14'), rgb('1f2c0f'), rgb('1f2c0f'), rgb('17220b'), rgb('111a08')]

    def blades(x, y, c, rnd):
        if y >= 3 and (x * 5) % 7 == 0:
            return mix(c, (10, 60, 10, 255), 0.35)
        if y == 0 and x % 9 == 0:
            return rgb('f4ffd0')
        return None
    return f, make_bar(fill, back, blades, 23), 'green', 14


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
    f.center_sprite(3, [
        '......oooooo......',
        '....ooRRRRrroo....',
        '...oRhRRRRRrrro...',
        '..oRhRRRRRRRrrro..',
        '.oRRRRRRRRRRRrrro.',
        '.oRRRRrRRRRRrrrro.',
        'olllllllllllllllmo',
        'olm............mdo',
        'olm............mdo',
        'olm............mdo',
        'olm............mdo',
        'olm............mdo',
        'olm............mdo',
        'olm............mdo',
        'olmmmmmmmmmmmmmmdo',
        '.o.ll.o.mm.o.ll.o.',
        '...l....m.....l...',
        '...l..........l...',
        '...d..........d...',
    ], pal)
    f.socket(d, h, (h, R, r), 9)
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
    f.center_sprite(1, [
        '........oo........',
        '.......oBBo.......',
        '.......oBco.......',
        '..o....oBBo....o..',
        '.oBoo.oBccBo.ooBo.',
        '..oBBoBcccBoBBBo..'[:-1] + '.',
        '...oBBccccccBBo...',
        '....oBccccccBo....',
        '...oolllllllloo...',
        '..olS........Slo..',
        '.olS..........Slo.',
        'olS............Slo',
        'olS............Slo',
        'olS............Slo',
        'olS............Slo',
        'olS............Slo',
        '.olS..........Slo.',
        '..olS........Slo..',
        '...oollllllllo....'[:-1] + '.',
        '.....oooooooo.....',
    ], pal)
    f.socket(s, c, (c, B, b), 9)
    fill = bar_rows(rgb('dce8ff'), rgb('4a78ff'), rgb('2a1a9a'))
    back = [rgb('1a1c40'), rgb('131532'), rgb('131532'), rgb('0e1026'), rgb('0a0b1c')]

    def flow(x, y, c, rnd):
        v = math.sin(x * 0.25 - y * 0.9)
        if v > 0.85:
            return mix(c, (200, 140, 255, 255), 0.5)
        return None
    return f, make_bar(fill, back, flow, 31), 'blue', 14


STYLES = [
    ('ender', ender), ('inferno', lambda: inferno('fire')), ('soulfire', lambda: inferno('soul')),
    ('abyss', abyss), ('netherite', netherite), ('ancient', ancient), ('tempest', tempest),
    ('royal', royal), ('frost', frost), ('verdant', verdant), ('bloodmoon', bloodmoon), ('arcane', arcane),
]


def build(name, fn):
    frame, bar, color, head = fn()
    frame.outline(frame.ol)
    im = bar
    im.alpha_composite(frame.image(), (0, 16))
    os.makedirs(OUT, exist_ok=True)
    im.save(os.path.join(OUT, name + '.png'))
    mid = frame.image().crop((50, 0, 150, H)).getbbox()
    return name, color, head, mid


def sheet(path, results):
    rows = []
    for name, color, head, box in results:
        im = Image.open(os.path.join(OUT, name + '.png')).convert('RGBA')
        c = Image.new('RGBA', (220, 40), (54, 63, 99, 255))
        bar = Image.new('RGBA', (182, 5))
        width = 127
        bar.alpha_composite(im.crop((0, 0, 182, 5)), (0, 0))
        bar.alpha_composite(im.crop((0, 5, width, 10)), (0, 0))
        c.alpha_composite(bar, (10 + 9, 4 + 13))
        c.alpha_composite(im.crop((0, 16, 200, 48)), (10, 4))
        rows.append(c)
    out = Image.new('RGBA', (220, 40 * len(rows)))
    for i, r in enumerate(rows):
        out.paste(r, (0, i * 40))
    out.resize((out.width * 3, out.height * 3), Image.NEAREST).save(path)


if __name__ == '__main__':
    results = [build(n, fn) for n, fn in STYLES]
    for name, color, head, box in results:
        top, bottom = box[1] - BY0, box[3] - BY0
        print(f'{name.upper()}(Kind.SHEET, -13, 200, 32, {bottom + 1 + 10 - (top - 10)}, {top - 10}, '
              f'{color}, {bottom + 1}, 2, {head}),')
    if '--sheet' in sys.argv:
        sheet(sys.argv[sys.argv.index('--sheet') + 1], results)
