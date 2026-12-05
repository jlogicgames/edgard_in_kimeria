#!/usr/bin/env python3
"""The intro book (#536, D133): hand-drawn grids in `art/ui/intro-book` -> two opaque indexed images.

`cover`, `leaf`, `gutter`, `fibres`, `fleuron` and `ribbon` are the drawings (the grid format of the forest traps, see
`forest_trap_sprites.parse`). This module only places them: it stretches the nine-patches (cover, leaf), tiles the fibres,
mirrors the right leaf and lays the pieces at the geometry of `sprite_layouts.INTRO_BOOK_*`. It contains no drawing logic.

    assets/images/ui/intro-book.png     640 x 360, the open book on black, both leaves blank
    assets/images/ui/intro-leaves.png   580 x 298, the left and the right leaf side by side (the leaf in flight)
    assets/images/ui/intro-torn-leaves.png 580 x 298, the torn-out left leaf and the torn-out right leaf side by side (D200, #821): the
                                        board, the stub at the spine and the ghost of the lore page. The right leaf's board is the left one
                                        mirrored; the ghost is NOT mirrored, both leaves carry it the same way round. `board`, `grain`,
                                        `stub` and `ghost` are grids (`ghost` is the page sprite redrawn at the book's 1 px grid).

    python3 tools/intro_book_sprites.py
"""
from pathlib import Path
from PIL import Image
import forest_trap_sprites as grids
from sprite_layouts import (INTRO_BOOK_SCREEN, INTRO_BOOK_COVER, INTRO_BOOK_LEAF_SIZE, INTRO_BOOK_LEAF_ORIGIN_LEFT,
                            INTRO_BOOK_LEAF_ORIGIN_RIGHT, INTRO_BOOK_LEAF_CENTER_X, INTRO_BOOK_IMAGES,
                            HUD_PALETTE_SIZE, HUD_PALETTE_BITS, OPAQUE_ALPHA, RGB_CHANNELS)

ROOT = grids.ROOT
GRID_DIR = ROOT / 'art/ui/intro-book'
TARGET_DIR = ROOT / 'assets/images/ui'
PREVIEW = ROOT / 'docs/references/intro-book.png'
COVER_INSET = 10  # nine-patch inset of cover.grid
LEAF_INSET = 8    # and of leaf.grid
GUTTER_X = 304       # the gutter pieces are 32 px wide, centred on the spine
GUTTER_TOP_Y = 20
GUTTER_BOTTOM_Y = 313
FLEURON_Y = 306
FLEURON_HALF_WIDTH = 20
RIBBON_AT = (60, 312)
BLACK = (0, 0, 0)
# The torn leaf (D200, #821). The ghost of the lore page (art/ui/intro-book/ghost.grid) lies on the board where the page was, the same rolled sheet
# that lies in the rooms, drawn at the book's own pixel grid and dimmed into the board by hand (its palette is in the grid).
GHOST_CENTER_X = 138  # in the left leaf: the middle of the board left of the stub
GHOST_CENTER_Y = 149  # and of its height; the right leaf takes the mirrored x, the ghost itself is not mirrored
GUTTER_HALF = 16                # the left half of the 32 px gutter pieces lies in the left leaf
BOOKMARK = (62, 312, 3, 6)      # x, y, width, height of the cord's pixels inside the left leaf (ribbon.grid at RIBBON_AT, columns 2 to 4)
PREVIEW_TORN = ROOT / 'docs/references/intro-torn-leaf.png'


def piece(name):
    """Every frame of `name.grid` as an RGBA image, by frame name."""
    return piece_at(GRID_DIR / f'{name}.grid')


def piece_at(path):
    size, colors, frames = grids.parse(path)
    out = {}
    for frame, rows in frames:
        image = Image.new('RGBA', size)
        pixels = image.load()
        for y, row in enumerate(rows):
            for x, char in enumerate(row):
                if colors[char]:
                    pixels[x, y] = colors[char] + (OPAQUE_ALPHA,)
        out[frame] = image
    return out


def tile(target, source, box):
    x0, y0, x1, y1 = box
    for y in range(y0, y1, source.height):
        for x in range(x0, x1, source.width):
            target.alpha_composite(source.crop((0, 0, min(source.width, x1 - x), min(source.height, y1 - y))), (x, y))


def nine(target, source, box, inset):
    x0, y0, x1, y1 = box
    width, height = source.size
    columns = [(0, inset, x0, x0 + inset), (inset, width - inset, x0 + inset, x1 - inset), (width - inset, width, x1 - inset, x1)]
    rows = [(0, inset, y0, y0 + inset), (inset, height - inset, y0 + inset, y1 - inset), (height - inset, height, y1 - inset, y1)]
    for sy0, sy1, dy0, dy1 in rows:
        for sx0, sx1, dx0, dx1 in columns:
            tile(target, source.crop((sx0, sy0, sx1, sy1)), (dx0, dy0, dx1, dy1))


def leaf(name):
    """One blank leaf: the nine-patch with the fibres laid over its middle."""
    size = INTRO_BOOK_LEAF_SIZE
    image = Image.new('RGBA', size)
    nine(image, piece('leaf')[name], (0, 0) + size, LEAF_INSET)
    tile(image, piece('fibres')['fibres'], (LEAF_INSET, LEAF_INSET, size[0] - LEAF_INSET, size[1] - LEAF_INSET))
    return image


def torn_board():
    """A leaf from which the page was torn out, without the ghost: the board, its grain, the stub at the spine and the left half of the gutter dips."""
    size = INTRO_BOOK_LEAF_SIZE
    image = Image.new('RGBA', size)
    nine(image, piece('board')['left'], (0, 0) + size, LEAF_INSET)
    tile(image, piece('grain')['grain'], (LEAF_INSET, LEAF_INSET, size[0] - LEAF_INSET, size[1] - LEAF_INSET))
    stub = piece('stub')['stub']
    image.alpha_composite(stub, (size[0] - stub.width, 0))
    gutter = piece('gutter')
    for name, y in (('top', GUTTER_TOP_Y), ('bottom', GUTTER_BOTTOM_Y)):
        image.alpha_composite(gutter[name].crop((0, 0, GUTTER_HALF, gutter[name].height)), (GUTTER_X - INTRO_BOOK_LEAF_ORIGIN_LEFT[0], y - INTRO_BOOK_LEAF_ORIGIN_LEFT[1]))
    return image


def lay_ghost(image, centre_x):
    ghost = piece('ghost')['ghost']
    image.alpha_composite(ghost, (centre_x - ghost.width // 2, GHOST_CENTER_Y - ghost.height // 2))
    return image


def torn_leaf():
    """The torn-out left leaf: the board and the ghost of the page."""
    return lay_ghost(torn_board(), GHOST_CENTER_X)


def torn_right_leaf():
    """The torn-out right leaf: the board mirrored, the ghost laid on it the same way round as on the left."""
    board = torn_board().transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    return lay_ghost(board, INTRO_BOOK_LEAF_SIZE[0] - GHOST_CENTER_X)


def torn_leaves():
    left, right = torn_leaf(), torn_right_leaf()
    strip = Image.new('RGBA', (left.width * 2, left.height))
    strip.alpha_composite(left, (0, 0))
    strip.alpha_composite(right, (left.width, 0))
    return strip


def torn_preview():
    """The open book as the game draws it with both leaves torn: the left leaf, the right one and the bookmark's cord put back."""
    image = book()
    image.alpha_composite(torn_leaf(), INTRO_BOOK_LEAF_ORIGIN_LEFT)
    image.alpha_composite(torn_right_leaf(), INTRO_BOOK_LEAF_ORIGIN_RIGHT)
    x, y, width, height = BOOKMARK
    cord = book().crop((x, y, x + width, y + height))
    image.alpha_composite(cord, (x, y))
    return image


def book():
    image = Image.new('RGBA', INTRO_BOOK_SCREEN, BLACK + (OPAQUE_ALPHA,))
    nine(image, piece('cover')['cover'], INTRO_BOOK_COVER, COVER_INSET)
    for origin, centre, name in ((INTRO_BOOK_LEAF_ORIGIN_LEFT, INTRO_BOOK_LEAF_CENTER_X[0], 'left'),
                                 (INTRO_BOOK_LEAF_ORIGIN_RIGHT, INTRO_BOOK_LEAF_CENTER_X[1], 'right')):
        image.alpha_composite(leaf(name), origin)
        image.alpha_composite(piece('fleuron')['fleuron'], (centre - FLEURON_HALF_WIDTH, FLEURON_Y))
    gutter = piece('gutter')
    image.alpha_composite(gutter['top'], (GUTTER_X, GUTTER_TOP_Y))
    image.alpha_composite(gutter['bottom'], (GUTTER_X, GUTTER_BOTTOM_Y))
    image.alpha_composite(piece('ribbon')['ribbon'], RIBBON_AT)
    return image


def leaves():
    left, right = leaf('left'), leaf('right')
    strip = Image.new('RGBA', (left.width * 2, left.height))
    strip.alpha_composite(left, (0, 0))
    strip.alpha_composite(right, (left.width, 0))
    return strip


def indexed(image):
    """An exact indexed copy: one palette entry per colour, nothing merged, no transparency."""
    colours = []
    for pixel in image.get_flattened_data():
        if pixel not in colours:
            colours.append(pixel)
    if len(colours) > HUD_PALETTE_SIZE:
        raise ValueError(f'{len(colours)} palette entries')
    index = {colour: number for number, colour in enumerate(colours)}
    result = Image.frombytes('P', image.size, bytes(index[pixel] for pixel in image.get_flattened_data()))
    result.putpalette([channel for colour in colours for channel in colour[:RGB_CHANNELS]])
    return result


def export(name, image):
    if image.size != INTRO_BOOK_IMAGES[name]:
        raise ValueError(f'{name}: {image.size} differs from sprite_layouts.INTRO_BOOK_IMAGES')
    if any(alpha != OPAQUE_ALPHA for alpha in image.getchannel('A').get_flattened_data()):
        raise ValueError(f'{name}: the image must be opaque')
    TARGET_DIR.mkdir(parents=True, exist_ok=True)
    target = TARGET_DIR / f'{name}.png'
    indexed(image).save(target, bits=HUD_PALETTE_BITS)
    if Image.open(target).convert('RGBA').tobytes() != image.tobytes():
        raise ValueError(f'{name}: the export changed pixels')


if __name__ == '__main__':
    whole = book()
    export('intro-book', whole)
    export('intro-leaves', leaves())
    export('intro-torn-leaves', torn_leaves())
    PREVIEW_TORN.parent.mkdir(parents=True, exist_ok=True)
    preview = torn_preview().convert('RGB')
    preview.resize((preview.width * 2, preview.height * 2), Image.Resampling.NEAREST).save(PREVIEW_TORN)
    whole.convert('RGB').resize((whole.width * 2, whole.height * 2), Image.Resampling.NEAREST).save(PREVIEW)
    print(f'{len(INTRO_BOOK_IMAGES)} images -> {TARGET_DIR.relative_to(ROOT)}')
