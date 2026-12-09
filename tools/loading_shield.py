#!/usr/bin/env python3
"""The Kimeria arms on the web loading screen: the hand-drawn grid -> one native indexed PNG.

`art/ui/loading/loading-shield.grid` is the drawing, 58x92 pixel art typed by hand (cropped to its outline) (the grid format of the forest traps, see
`forest_trap_sprites.parse`); this module only validates it against `sprite_layouts.LOADING_SHIELD_SIZE` and the palette limit
and exports `assets/images/ui/loading-shield.png` (indexed, binary alpha, the exact pixels). It contains no drawing logic.

    python3 tools/loading_shield.py
"""
from PIL import Image
import forest_trap_sprites as grids
from dialogue_frame_sprites import indexed
from sprite_layouts import LOADING_SHIELD_SIZE, LOADING_SHIELD_PALETTE_SIZE, WORLD_PALETTE_BITS, OPAQUE_ALPHA

ROOT = grids.ROOT
GRID = ROOT / 'art/ui/loading/loading-shield.grid'
TARGET = ROOT / 'assets/images/ui/loading-shield.png'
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


def export():
    image = master()
    TARGET.parent.mkdir(parents=True, exist_ok=True)
    indexed(image, False).save(TARGET, bits=WORLD_PALETTE_BITS, transparency=0)
    if Image.open(TARGET).convert('RGBA').tobytes() != image.tobytes():
        raise ValueError('loading shield: the export changed pixels')
    return image


if __name__ == '__main__':
    export()
    print(f'{GRID.relative_to(ROOT)} -> {TARGET.relative_to(ROOT)}')
