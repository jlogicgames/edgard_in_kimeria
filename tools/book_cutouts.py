#!/usr/bin/env python3
"""The paper cut-outs the open book shows (D318): the authored masters -> the pictures the game reads.

    python3 tools/book_cutouts.py      writes assets/images/ui/cutouts/ (items.png, fairy.png)

This module only clears the haze, crops, resizes and places authored pictures: it paints nothing (D21).
Each master of art/ui/book-cutouts/ is cut to its drawn part and fitted, centred, into a square cell, its proportions kept.
"""
from pathlib import Path

from PIL import Image

from sprite_layouts import (BOOK_CUTOUT_CELL, BOOK_CUTOUT_GAP, BOOK_CUTOUT_IMAGE_DIR, BOOK_CUTOUT_ITEMS,
                            BOOK_CUTOUT_ITEMS_IMAGE_SIZE)

ROOT = Path(__file__).resolve().parents[1]
SOURCES = ROOT / 'art/ui/book-cutouts'
ITEM_MASTERS = tuple(SOURCES / 'items' / f'{name}-cutout-master.png' for name in BOOK_CUTOUT_ITEMS)
FAIRY_MASTER = SOURCES / 'fairy' / 'fairy-master.png'
ITEMS_TARGET = ROOT / BOOK_CUTOUT_IMAGE_DIR / 'items.png'
FAIRY_TARGET = ROOT / BOOK_CUTOUT_IMAGE_DIR / 'fairy.png'
HAZE_ALPHA = 10  # alpha under this is the generator's haze: it is cleared before the trim
CLEAR = (0, 0, 0, 0)
HALVES = 2


def cell(master):
    """One master, trimmed and fitted into a square cell, centred; premultiplied while scaling."""
    image = Image.open(master).convert('RGBA')
    alpha = image.getchannel('A').point(lambda value: 0 if value < HAZE_ALPHA else value)
    box = alpha.getbbox()
    if box is None:
        raise ValueError(f'{master.name}: nothing is drawn')
    image.putalpha(alpha)
    image = image.crop(box)
    ratio = BOOK_CUTOUT_CELL / max(image.size)
    small = (max(1, round(image.width * ratio)), max(1, round(image.height * ratio)))
    scaled = image.convert('RGBa').resize(small, Image.Resampling.LANCZOS).convert('RGBA')
    out = Image.new('RGBA', (BOOK_CUTOUT_CELL, BOOK_CUTOUT_CELL), CLEAR)
    out.paste(scaled, ((BOOK_CUTOUT_CELL - small[0]) // HALVES, (BOOK_CUTOUT_CELL - small[1]) // HALVES))
    return out


def items():
    """The ingredients and the elixir in a row."""
    sheet = Image.new('RGBA', BOOK_CUTOUT_ITEMS_IMAGE_SIZE, CLEAR)
    for index, master in enumerate(ITEM_MASTERS):
        sheet.paste(cell(master), (index * (BOOK_CUTOUT_CELL + BOOK_CUTOUT_GAP), 0))
    return sheet


def fairy():
    return cell(FAIRY_MASTER)


def export():
    ITEMS_TARGET.parent.mkdir(parents=True, exist_ok=True)
    for target, build in ((ITEMS_TARGET, items), (FAIRY_TARGET, fairy)):
        build().save(target, optimize=True)
        print(target.relative_to(ROOT))


if __name__ == '__main__':
    export()
