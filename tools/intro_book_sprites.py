#!/usr/bin/env python3
"""The intro book (#536, D133): hand-drawn grids in `art/ui/intro-book` -> opaque indexed images.

`cover`, `leaf`, `gutter`, `fibres`, `fleuron` and `ribbon` are the drawings (the grid format of the forest traps, see
`forest_trap_sprites.parse`). This module only places them: it stretches the nine-patches (cover, leaf), tiles the fibres,
mirrors the right leaf and lays the pieces at the geometry of `sprite_layouts.INTRO_BOOK_*`. It contains no drawing logic.

    assets/images/ui/intro-book.png     640 x 360, the open book on black, both leaves blank
    assets/images/ui/intro-leaves.png   580 x 298, the left and the right leaf side by side (the leaf in flight)
    assets/images/ui/intro-torn-leaves.png 580 x 298, the left and the right leaf where a page was torn out, side by side (#1225, D327): the
                                        next leaf of the book (`next-leaf`, `next-fibres`: the leaf in a darker palette) and over it the stub
                                        at the spine with its shadow (`stub`, a drawing of its own for each leaf).
    assets/images/ui/intro-torn-last-leaf.png 290 x 298, the same where the book's last leaf, a right one, was torn out (#1288): no leaf is left
                                        under it, so the stub (`stub-last`) stands over the bare board of the binding with
                                        the little reader's chalk on it (`art/ui/book/chalk`, #1289).

    python3 tools/intro_book_sprites.py
"""
from pathlib import Path
from PIL import Image
import forest_trap_sprites as grids
from sprite_layouts import (INTRO_BOOK_SCREEN, INTRO_BOOK_COVER, INTRO_BOOK_LEAF_SIZE, INTRO_BOOK_LEAF_ORIGIN_LEFT,
                            INTRO_BOOK_LEAF_ORIGIN_RIGHT, INTRO_BOOK_LEAF_CENTER_X, INTRO_BOOK_IMAGES, BOARD_CHALK,
                            HUD_PALETTE_SIZE, HUD_PALETTE_BITS, OPAQUE_ALPHA, RGB_CHANNELS)

ROOT = grids.ROOT
GRID_DIR = ROOT / 'art/ui/intro-book'
CHALK_DIR = ROOT / 'art/ui/book/chalk'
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
GUTTER_HALF = 16                # half of the 32 px gutter pieces lies in each leaf
BOOKMARK = (62, 312, 3, 6)      # x, y, width, height of the cord's pixels inside the left leaf (ribbon.grid at RIBBON_AT, columns 2 to 4)
PREVIEW_TORN = ROOT / 'docs/references/intro-torn-leaf.png'
PREVIEW_TORN_LAST = ROOT / 'docs/references/intro-torn-last-leaf.png'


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


def sheet(patch, fibres):
    """One whole leaf: the nine-patch with its 48 px tile laid over the middle."""
    size = INTRO_BOOK_LEAF_SIZE
    image = Image.new('RGBA', size)
    nine(image, patch, (0, 0) + size, LEAF_INSET)
    tile(image, fibres, (LEAF_INSET, LEAF_INSET, size[0] - LEAF_INSET, size[1] - LEAF_INSET))
    return image


def leaf(name):
    """One blank leaf of the open spread."""
    return sheet(piece('leaf')[name], piece('fibres')['fibres'])


def board():
    """The bare board of the binding with its grain: the inside of the back cover (tools/child_drawings.py)."""
    return sheet(piece('board')['left'], piece('grain')['grain'])


def chalked(image):
    """The board `image` with the little reader's chalk drawings on it (#1289), copied as typed at whole-number scales."""
    for name, (x, y, scale) in BOARD_CHALK.items():
        drawing = piece_at(CHALK_DIR / f'{name}.grid')[name]
        image.alpha_composite(drawing.resize((drawing.width * scale, drawing.height * scale), Image.Resampling.NEAREST), (x, y))
    return image


def mirrored(image):
    return image.transpose(Image.Transpose.FLIP_LEFT_RIGHT)


def torn_leaf(name):
    """The `left` or `right` leaf where a page was torn out: the next leaf and the stub over it."""
    below = sheet(piece('next-leaf')['left'], piece('next-fibres')['fibres'])
    return torn_over(mirrored(below) if name == 'right' else below, piece('stub')[name], name)


def torn_last_leaf():
    """The last leaf of the book, a right one, torn out: the stub over the chalked board, for no leaf is left under it. No library card: it belongs to the ending."""
    return torn_over(chalked(mirrored(board())), piece('stub-last')['right'], 'right')


def torn_over(image, stub, name):
    """What lies under a torn page (`image`, as it lies on that side), with the stub at the spine, its shadow and the gutter dips."""
    gutter = piece('gutter')
    if name == 'right':
        image.alpha_composite(stub, (0, 0))
    else:
        image.alpha_composite(stub, (image.width - stub.width, 0))
    dip, at = (GUTTER_HALF, 0) if name == 'right' else (0, image.width - GUTTER_HALF)
    for part, y in (('top', GUTTER_TOP_Y), ('bottom', GUTTER_BOTTOM_Y)):
        image.alpha_composite(gutter[part].crop((dip, 0, dip + GUTTER_HALF, gutter[part].height)), (at, y - INTRO_BOOK_LEAF_ORIGIN_LEFT[1]))
    return image


def torn_leaves():
    left, right = torn_leaf('left'), torn_leaf('right')
    strip = Image.new('RGBA', (left.width * 2, left.height))
    strip.alpha_composite(left, (0, 0))
    strip.alpha_composite(right, (left.width, 0))
    return strip


def torn_preview(right=None):
    """The open book as the game draws it with both leaves torn: the left leaf, the right one (or the picture given) and the bookmark's cord put back."""
    image = book()
    image.alpha_composite(torn_leaf('left'), INTRO_BOOK_LEAF_ORIGIN_LEFT)
    image.alpha_composite(right or torn_leaf('right'), INTRO_BOOK_LEAF_ORIGIN_RIGHT)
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
    export('intro-torn-last-leaf', torn_last_leaf())
    PREVIEW.parent.mkdir(parents=True, exist_ok=True)
    for picture, target in ((whole, PREVIEW), (torn_preview(), PREVIEW_TORN), (torn_preview(torn_last_leaf()), PREVIEW_TORN_LAST)):
        picture.convert('RGB').resize((picture.width * 2, picture.height * 2), Image.Resampling.NEAREST).save(target)
    print(f'{len(INTRO_BOOK_IMAGES)} images -> {TARGET_DIR.relative_to(ROOT)}')
