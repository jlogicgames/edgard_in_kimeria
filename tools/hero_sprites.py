#!/usr/bin/env python3
"""Hero sprite sheets (#706, D168): Hero Knight 2 (CC0) recoloured to Edgard -> assets/images/hero/hero-<sheet>.png.

The source is the pack's own sheets in art/hero/knight/source/ (with its License.txt). `hero_knight_recolour` recolours the
clips the pack ships, region by region; `hero_knight_clips` builds the ones it does not (carry, throw, land, pull, disappear,
the ladder's back view) from its parts and records the grips. This module only runs the two, packs their cells into the
sheets of `sprite_layouts.HERO_SHEETS` (the left sheet is the exact mirror of the right one) and writes them as exact 4-bit
indexed PNGs, the pack's licence beside them. It draws nothing itself.
"""
import json
import shutil
import tempfile
from pathlib import Path
from PIL import Image

import hero_knight_clips
import hero_knight_recolour
from sprite_layouts import HERO_SHEETS, HERO_IMAGES, HERO_FRAME_WIDTH, HERO_FRAME_HEIGHT, WORLD_PALETTE_SIZE, WORLD_PALETTE_BITS, \
    OPAQUE_ALPHA

ROOT = Path(__file__).resolve().parents[1]
TARGET = ROOT / 'assets/images/hero'
LICENCE = ROOT / 'art/hero/knight/source/License.txt'
ALPHA = 3  # an RGBA pixel's alpha index (after its colour)
# The built clip that fills each row of a sheet (the ladder sheet's rows are the back-view clips).
CLIP_SOURCE = {'right': {clip: clip for clip, _ in HERO_SHEETS['right']},
               'ladder': {'up': 'ladder_up', 'down': 'ladder_down', 'hold': 'ladder_hold'}}


def build(out):
    """Runs the recolour and the clip builder into `out`; returns the grips they recorded."""
    hero_knight_recolour.OUT = hero_knight_clips.OUT = out
    hero_knight_recolour.export()
    hero_knight_clips.export()
    return json.loads((out / 'grips.json').read_text())


def cells(out, clip):
    image = Image.open(out / f'{clip}.png').convert('RGBA')
    return [image.crop((n * HERO_FRAME_WIDTH, 0, (n + 1) * HERO_FRAME_WIDTH, HERO_FRAME_HEIGHT))
            for n in range(image.width // HERO_FRAME_WIDTH)]


def sheet_images():
    """({sheet: RGBA image}, grips), every row filled by its built clip with exactly its layout's frame count."""
    with tempfile.TemporaryDirectory() as scratch:
        out = Path(scratch)
        grips = build(out)
        images = {}
        for sheet in ('right', 'ladder'):
            image = Image.new('RGBA', HERO_IMAGES[sheet])
            for row, (clip, count) in enumerate(HERO_SHEETS[sheet]):
                frames = cells(out, CLIP_SOURCE[sheet][clip])
                if len(frames) != count:
                    raise ValueError(f'{sheet} {clip}: {len(frames)} frames built, the layout has {count}')
                for n, frame in enumerate(frames):
                    image.paste(frame, (n * HERO_FRAME_WIDTH, row * HERO_FRAME_HEIGHT))
            images[sheet] = image
    images['left'] = mirrored(images['right'])
    return images, grips


def mirrored(sheet):
    """Every cell flipped about its own vertical axis (x -> 79 - x): the other facing."""
    out = Image.new('RGBA', sheet.size)
    for y in range(0, sheet.height, HERO_FRAME_HEIGHT):
        for x in range(0, sheet.width, HERO_FRAME_WIDTH):
            cell = sheet.crop((x, y, x + HERO_FRAME_WIDTH, y + HERO_FRAME_HEIGHT))
            out.paste(cell.transpose(Image.Transpose.FLIP_LEFT_RIGHT), (x, y))
    return out


def palette(images):
    """The opaque colours of every sheet, in a fixed order, so the three sheets share one palette."""
    colours = sorted({p[:ALPHA] for image in images.values() for p in image.get_flattened_data() if p[ALPHA]})
    if len(colours) > WORLD_PALETTE_SIZE - 1:
        raise ValueError(f'{len(colours)} opaque colours, at most {WORLD_PALETTE_SIZE - 1} fit a 4-bit sheet')
    return colours


def indexed(master, colours):
    """`master` as a 4-bit indexed PNG image (index 0 transparent): exact, no quantizing."""
    index = {c + (OPAQUE_ALPHA,): i + 1 for i, c in enumerate(colours)}
    pixels = bytes(index.get(p, 0) for p in master.get_flattened_data())
    image = Image.frombytes('P', master.size, pixels)
    image.putpalette([0, 0, 0] + [v for c in colours for v in c])
    image.info['transparency'] = 0
    if image.convert('RGBA').tobytes() != master.tobytes():
        raise ValueError('indexing changed pixels')
    return image


def export():
    images, grips = sheet_images()
    colours = palette(images)
    for sheet, master in images.items():
        target = TARGET / f'hero-{sheet}.png'
        indexed(master, colours).save(target, bits=WORLD_PALETTE_BITS, transparency=0)
        print(target.relative_to(ROOT))
    shutil.copyfile(LICENCE, TARGET / 'License.txt')
    print((TARGET / 'License.txt').relative_to(ROOT))
    return grips


if __name__ == '__main__':
    print(json.dumps(export()))
