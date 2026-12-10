#!/usr/bin/env python3
"""The little reader (#904, D217): the child's red-pencil drawings and the inside of the back cover, from hand-typed grids.

The drawings (`art/ui/book/child/*.grid`) are copied as typed, one PNG each with a clear ground; `ui.ChildMarks` lays them on the
leaves at whole-number scales. The inside of the back cover is the board of a torn-out leaf (`art/ui/intro-book/board.grid` and
`grain.grid`) with the library card, its ruled lines, the pocket and the pocket's flap (`art/ui/book/card*.grid`,
`pocket*.grid`) placed at the geometry of `sprite_layouts.ENDPAPER_*`. This module only places them: it contains no drawing logic
(D21).

    python3 tools/child_drawings.py   writes assets/images/ui/child-*.png and book-endpaper.png
"""
from PIL import Image
import book_cover
import forest_trap_sprites as grids
import intro_book_sprites as book
from sprite_layouts import (CHILD_DRAWINGS, ENDPAPER_CARD, ENDPAPER_POCKET, ENDPAPER_RULE_X, ENDPAPER_RULES_Y, INTRO_BOOK_LEAF_SIZE,
                            WORLD_PALETTE_BITS)

ROOT = book.ROOT
GRID_DIR = ROOT / 'art/ui/book'
DRAWING_DIR = GRID_DIR / 'child'
TARGET_DIR = ROOT / 'assets/images/ui'
ENDPAPER_TARGET = TARGET_DIR / 'book-endpaper.png'
PATCH_INSET = 1  # of card.grid and pocket.grid


def drawing(name):
    return book.piece_at(DRAWING_DIR / f'{name}.grid')[name]


def drawing_target(name):
    return TARGET_DIR / f'child-{name}.png'


def save_drawing(name):
    """One drawing indexed on a clear ground, on the world art's small palette."""
    target = drawing_target(name)
    grids.exact_indexed(target.stem, drawing(name)).save(target, bits=WORLD_PALETTE_BITS, transparency=0)
    if Image.open(target).convert('RGBA').tobytes() != drawing(name).tobytes():
        raise ValueError(f'{target.name}: the export changed pixels')


def endpaper():
    """The inside of the back cover as one opaque leaf: the board, the card with its lines, and the pocket over the card's foot."""
    size = INTRO_BOOK_LEAF_SIZE
    image = Image.new('RGBA', size)
    book.nine(image, book.piece('board')['left'], (0, 0) + size, book.LEAF_INSET)
    book.tile(image, book.piece('grain')['grain'], (book.LEAF_INSET, book.LEAF_INSET, size[0] - book.LEAF_INSET, size[1] - book.LEAF_INSET))
    book.nine(image, book.piece_at(GRID_DIR / 'card.grid')['card'], ENDPAPER_CARD, PATCH_INSET)
    rule = book.piece_at(GRID_DIR / 'card-rule.grid')['rule']
    for y in ENDPAPER_RULES_Y:
        book.tile(image, rule, (ENDPAPER_RULE_X[0], y, ENDPAPER_RULE_X[1], y + rule.height))
    book.nine(image, book.piece_at(GRID_DIR / 'pocket.grid')['pocket'], ENDPAPER_POCKET, PATCH_INSET)
    left, top = ENDPAPER_POCKET[0], ENDPAPER_POCKET[1]
    image.alpha_composite(book.piece_at(GRID_DIR / 'pocket-mouth.grid')['mouth'], (left, top))
    return image


def export():
    TARGET_DIR.mkdir(parents=True, exist_ok=True)
    for name in CHILD_DRAWINGS:
        save_drawing(name)
    book_cover.save(endpaper(), ENDPAPER_TARGET)


if __name__ == '__main__':
    export()
    for target in [drawing_target(name) for name in CHILD_DRAWINGS] + [ENDPAPER_TARGET]:
        print(f'{target.relative_to(ROOT)}')
