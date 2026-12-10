#!/usr/bin/env python3
"""The detailed Kimeria arms: the hand-drawn grid, validated.

`art/ui/loading/loading-shield.grid` is the drawing, 58x92 pixel art typed by hand (cropped to its outline) (the grid format of the forest traps, see
`forest_trap_sprites.parse`); this module only validates it against `sprite_layouts.LOADING_SHIELD_SIZE` and the palette limit.
Since #921 it ships only as part of the closed book (`tools/book_cover.py`). It contains no drawing logic.
"""
from PIL import Image
import forest_trap_sprites as grids
from sprite_layouts import LOADING_SHIELD_SIZE, LOADING_SHIELD_PALETTE_SIZE, OPAQUE_ALPHA

ROOT = grids.ROOT
GRID = ROOT / 'art/ui/loading/loading-shield.grid'
FRAME = 'lit'
TRANSPARENT = (0, 0, 0, 0)


def master():
    """The one frame of the grid as RGBA."""
    size, colors, frames = grids.parse(GRID)
    if size != LOADING_SHIELD_SIZE or tuple(name for name, _ in frames) != (FRAME,):
        raise ValueError(f'loading-shield.grid: expected one frame {FRAME!r} of {LOADING_SHIELD_SIZE}')
    opaque = [name for name, color in colors.items() if color]
    if len(opaque) >= LOADING_SHIELD_PALETTE_SIZE:
        raise ValueError(f'loading-shield.grid: more than {LOADING_SHIELD_PALETTE_SIZE - 1} opaque colours')
    data = bytearray()
    for row in frames[0][1]:
        for char in row:
            data += bytes(colors[char] + (OPAQUE_ALPHA,)) if colors[char] else bytes(TRANSPARENT)
    return Image.frombytes('RGBA', size, bytes(data))

