#!/usr/bin/env python3
"""Draws the two extra damage-number fonts of True HealthBar (own pixel art, HB6):

  blocky.png   – thick 2-pixel strokes, 6x7 glyphs, flat (owner screenshot 2026-12-10)
  outline.png  – thin classic 5x7 glyphs with a dark 1-pixel outline, readable on any background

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

THIN = {
    '0': ['.###.', '#...#', '#..##', '#.#.#', '##..#', '#...#', '.###.'],
    '1': ['..#..', '.##..', '..#..', '..#..', '..#..', '..#..', '.###.'],
    '2': ['.###.', '#...#', '....#', '...#.', '..#..', '.#...', '#####'],
    '3': ['.###.', '#...#', '....#', '..##.', '....#', '#...#', '.###.'],
    '4': ['...#.', '..##.', '.#.#.', '#..#.', '#####', '...#.', '...#.'],
    '5': ['#####', '#....', '####.', '....#', '....#', '#...#', '.###.'],
    '6': ['..##.', '.#...', '#....', '####.', '#...#', '#...#', '.###.'],
    '7': ['#####', '....#', '...#.', '..#..', '.#...', '.#...', '.#...'],
    '8': ['.###.', '#...#', '#...#', '.###.', '#...#', '#...#', '.###.'],
    '9': ['.###.', '#...#', '#...#', '.####', '....#', '...#.', '.##..'],
    '.': ['.', '.', '.', '.', '.', '.', '#'],
    '+': ['.....', '..#..', '..#..', '#####', '..#..', '..#..', '.....'],
    '-': ['.....', '.....', '.....', '#####', '.....', '.....', '.....'],
    'x': ['.....', '.....', '#...#', '.#.#.', '..#..', '.#.#.', '#...#'],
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


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    sheet(BLOCKY, 8, 8, False).save(os.path.join(OUT, 'blocky.png'))
    sheet(THIN, 8, 10, True).save(os.path.join(OUT, 'outline.png'))
    print('chars:', CHARS)
