#!/usr/bin/env python3
"""The closed book (#921, #903, D214): hand-typed grids -> one opaque indexed picture, the cover of the web loading screen and of
the web start screen (`ui.BookCover`).

The pieces are the leather nine-patch of the intro book (`art/ui/intro-book/cover.grid`), the double gilt frame
(`art/ui/book/cover-frame.grid`) and the arms (`art/ui/loading/loading-shield.grid`, drawn at twice its size, a whole-number
Nearest resize). This module only places and resizes them at the geometry of `sprite_layouts.BOOK_COVER_*`: it contains no
drawing logic (D21).

The same module ships the book's ink: the line under the chosen row of a page (`art/ui/book/ink-line.grid`) and the frame round
the active hand's table on the Controls page (`art/ui/book/ink-frame.grid`), both copied as typed.

    python3 tools/book_cover.py      writes assets/images/ui/book-cover.png, book-ink-line.png and book-ink-frame.png
"""
from PIL import Image
import forest_trap_sprites as grids
import intro_book_sprites as book
import loading_shield as shield
from sprite_layouts import (BOOK_COVER_FRAME_INSET, BOOK_COVER_FRAME_NINE_INSET, BOOK_COVER_SHIELD_AT, BOOK_COVER_SHIELD_SCALE,
                            BOOK_COVER_SIZE, HUD_PALETTE_BITS, HUD_PALETTE_SIZE)

ROOT = grids.ROOT
FRAME_GRID = ROOT / 'art/ui/book/cover-frame.grid'
TARGET = ROOT / 'assets/images/ui/book-cover.png'
LINE_GRID = ROOT / 'art/ui/book/ink-line.grid'
LINE_TARGET = ROOT / 'assets/images/ui/book-ink-line.png'
INK_FRAME_GRID = ROOT / 'art/ui/book/ink-frame.grid'
INK_FRAME_TARGET = ROOT / 'assets/images/ui/book-ink-frame.png'
BLACK = (0, 0, 0, 255)


def cover():
    """The whole cover as RGBA, opaque: the leather, the frame inside it and the arms."""
    image = Image.new('RGBA', BOOK_COVER_SIZE, BLACK)
    width, height = BOOK_COVER_SIZE
    book.nine(image, book.piece('cover')['cover'], (0, 0, width, height), book.COVER_INSET)
    inset = BOOK_COVER_FRAME_INSET
    book.nine(image, book.piece_at(FRAME_GRID)['frame'], (inset, inset, width - inset, height - inset), BOOK_COVER_FRAME_NINE_INSET)
    arms = shield.master()
    arms = arms.resize((arms.width * BOOK_COVER_SHIELD_SCALE, arms.height * BOOK_COVER_SHIELD_SCALE), Image.Resampling.NEAREST)
    image.alpha_composite(arms, BOOK_COVER_SHIELD_AT)
    return image


def ink_line():
    return book.piece_at(LINE_GRID)['line']


def ink_frame():
    return book.piece_at(INK_FRAME_GRID)['frame']


def save_cut(image, target):
    """Writes one picture with a clear ground indexed (binary alpha), and proves that indexing changed no pixel."""
    indexed = grids.exact_indexed(target.stem, image)
    indexed.save(target, bits=HUD_PALETTE_BITS, transparency=0)
    if Image.open(target).convert('RGBA').tobytes() != image.tobytes():
        raise ValueError(f'{target.name}: the export changed pixels')


def save(image, target):
    """Writes one opaque picture indexed, and proves that indexing changed no pixel."""
    rgb = image.convert('RGB')
    count = len(rgb.getcolors(HUD_PALETTE_SIZE) or ())
    if not count:
        raise ValueError(f'{target.name}: more than {HUD_PALETTE_SIZE} colours')
    indexed = rgb.convert('P', palette=Image.Palette.ADAPTIVE, colors=count, dither=Image.Dither.NONE)
    target.parent.mkdir(parents=True, exist_ok=True)
    indexed.save(target, bits=HUD_PALETTE_BITS)
    if Image.open(target).convert('RGB').tobytes() != rgb.tobytes():
        raise ValueError(f'{target.name}: the export changed pixels')


def export():
    save(cover(), TARGET)
    save(ink_line(), LINE_TARGET)
    save_cut(ink_frame(), INK_FRAME_TARGET)


if __name__ == '__main__':
    export()
    for target in (TARGET, LINE_TARGET, INK_FRAME_TARGET):
        print(f'{target.relative_to(ROOT)}')
