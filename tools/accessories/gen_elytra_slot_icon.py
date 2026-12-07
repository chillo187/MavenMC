"""Slot icon for the Elytra slot (owner feedback 2026-12-07: "Cape" does not fit an elytra slot): the outline of the
vanilla elytra item in the style of the Trinkets slot icons (1 px outline, their outline colour).

Usage: python3 -I tools/accessories/gen_elytra_slot_icon.py <vanilla elytra.png> <trinkets cape slot icon .png>
"""
import sys
from PIL import Image

elytra = Image.open(sys.argv[1]).convert('RGBA')
cape = Image.open(sys.argv[2]).convert('RGBA')
colour = next(cape.getpixel((x, y)) for y in range(16) for x in range(16) if cape.getpixel((x, y))[3] > 0)
mask = {(x, y) for y in range(16) for x in range(16) if elytra.getpixel((x, y))[3] > 0}
icon = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
for (x, y) in mask:
    if any((x + dx, y + dy) not in mask for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
        icon.putpixel((x, y), colour)
icon.save('minecraft/mods/accessories/src/main/resources/assets/true_accessories/textures/gui/sprites/container/slots/elytra.png')
