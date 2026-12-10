#!/usr/bin/env python3
"""Draws the two extra damage-number fonts of True HealthBar (own pixel art, HB6):

  blocky.png   – thick 2-pixel strokes, 6x7 glyphs, flat (owner screenshot 2026-12-10)
  impact.png   – bold italic 6x9 glyphs with a top-to-bottom shade, dark outline and drop shadow (RPG style)

White glyphs, tinted by the number colour in the game. Characters missing here fall back to the vanilla font
(see assets/true_healthbar/font/*.json).
Usage: python3 tools/healthbar/make_number_fonts.py
"""
import os

from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), '..', '..', 'minecraft', 'mods', 'healthbar', 'src', 'main',
                   'resources', 'assets', 'true_healthbar', 'textures', 'font')
CHARS = '0123456789.+-x'

BLOCKY = {
    '0': ['.####.', '##..##', '##..##', '##..##', '##..##', '##..##', '.####.'],
    '1': ['..##..', '.###..', '..##..', '..##..', '..##..', '..##..', '.####.'],
    '2': ['.####.', '##..##', '....##', '..###.', '.##...', '##....', '######'],
    '3': ['.####.', '##..##', '....##', '..###.', '....##', '##..##', '.####.'],
    '4': ['...###', '..####', '.##.##', '##..##', '######', '....##', '....##'],
    '5': ['######', '##....', '#####.', '....##', '....##', '##..##', '.####.'],
    '6': ['..###.', '.##...', '##....', '#####.', '##..##', '##..##', '.####.'],
    '7': ['######', '....##', '...##.', '..##..', '..##..', '..##..', '..##..'],
    '8': ['.####.', '##..##', '##..##', '.####.', '##..##', '##..##', '.####.'],
    '9': ['.####.', '##..##', '##..##', '.#####', '....##', '...##.', '.###..'],
    '.': ['..', '..', '..', '..', '..', '##', '##'],
    '+': ['......', '..##..', '..##..', '######', '######', '..##..', '..##..'],
    '-': ['......', '......', '......', '######', '######', '......', '......'],
    'x': ['......', '......', '##..##', '.####.', '..##..', '.####.', '##..##'],
}

IMPACT = {
    '0': ['.####.', '######', '##..##', '##..##', '##..##', '##..##', '##..##', '######', '.####.'],
    '1': ['..##..', '.###..', '####..', '..##..', '..##..', '..##..', '..##..', '######', '######'],
    '2': ['.####.', '######', '##..##', '...###', '..###.', '.###..', '###...', '######', '######'],
    '3': ['.####.', '######', '....##', '..####', '..####', '....##', '##..##', '######', '.####.'],
    '4': ['...###', '..####', '.#####', '###.##', '##..##', '######', '######', '....##', '....##'],
    '5': ['######', '######', '##....', '#####.', '######', '....##', '##..##', '######', '.####.'],
    '6': ['.####.', '######', '##....', '#####.', '######', '##..##', '##..##', '######', '.####.'],
    '7': ['######', '######', '....##', '...###', '..###.', '..##..', '.###..', '.##...', '.##...'],
    '8': ['.####.', '######', '##..##', '######', '.####.', '##..##', '##..##', '######', '.####.'],
    '9': ['.####.', '######', '##..##', '##..##', '######', '.#####', '....##', '######', '.####.'],
    '.': ['..', '..', '..', '..', '..', '..', '..', '##', '##'],
    '+': ['......', '......', '..##..', '..##..', '######', '######', '..##..', '..##..', '......'],
    '-': ['......', '......', '......', '......', '######', '######', '......', '......', '......'],
    'x': ['......', '......', '......', '##..##', '.####.', '..##..', '.####.', '##..##', '......'],
}

WHITE = (255, 255, 255, 255)
DARK = (34, 30, 30, 255)


def sheet(glyphs, cell_w, cell_h, outline):
    im = Image.new('RGBA', (cell_w * 16, cell_h), (0, 0, 0, 0))
    for i, ch in enumerate(CHARS):
        rows = glyphs[ch]
        ox, oy = i * cell_w + (1 if outline else 0), (1 if outline else 0)
        pixels = {(x, y) for y, row in enumerate(rows) for x, c in enumerate(row) if c == '#'}
        if outline:
            for (x, y) in pixels:
                for dx in (-1, 0, 1):
                    for dy in (-1, 0, 1):
                        if (x + dx, y + dy) not in pixels:
                            im.putpixel((ox + x + dx, oy + y + dy), DARK)
        for (x, y) in pixels:
            im.putpixel((ox + x, oy + y), WHITE)
    return im


def impact():
    """Bold italic digits with a top-to-bottom shade, a dark outline and a drop shadow (16x12 cells)."""
    cell_w, cell_h = 16, 12
    im = Image.new('RGBA', (cell_w * 16, cell_h), (0, 0, 0, 0))
    shade = [255, 255, 250, 240, 228, 212, 196, 180, 166]
    shadow = (16, 12, 12, 255)
    for i, ch in enumerate(CHARS):
        rows = IMPACT[ch]
        n = len(rows)
        # Italic: upper rows lean right (one pixel every three rows).
        fill = {}
        for y, row in enumerate(rows):
            lean = 0 if ch in '+-' else (n - 1 - y) // 3
            for x, c in enumerate(row):
                if c == '#':
                    fill[(x + lean, y)] = shade[y]
        ox, oy = i * cell_w + 1, 1
        edge = set()
        for (x, y) in fill:
            for dx in (-1, 0, 1):
                for dy in (-1, 0, 1):
                    if (x + dx, y + dy) not in fill:
                        edge.add((x + dx, y + dy))
        # Drop shadow one pixel right and down of the outlined shape.
        for (x, y) in set(fill) | edge:
            p = (x + 1, y + 1)
            if p not in fill and p not in edge:
                im.putpixel((ox + p[0], oy + p[1]), shadow)
        for (x, y) in edge:
            im.putpixel((ox + x, oy + y), DARK)
        for (x, y), v in fill.items():
            im.putpixel((ox + x, oy + y), (v, v, v, 255))
    return im


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    sheet(BLOCKY, 8, 8, False).save(os.path.join(OUT, 'blocky.png'))
    impact().save(os.path.join(OUT, 'impact.png'))
    print('chars:', CHARS)
