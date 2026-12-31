#!/usr/bin/env python3
"""Terrain tilesets (#189, #236, #781): a world's hand-authored grid -> the play tileset of its maps, the Forest's and the Swamp's.

`art/terrain/forest/terrain.grid` is the drawing, one character per pixel. This module only parses it, places the pieces on a
320x128 sheet (20x8 tiles: the first 140 are at the tile ids of the retired third-party sheet, which the maps keep, the last row is the dens' burrow, #995), and writes `out/ForestTerrain.png`
and `Forest-new.tsx`; it contains no drawing logic. `art/terrain/swamp/terrain.grid` is the Swamp's, on a sheet of the same size: its plain ground, faces, slab, boulder and slope have the Forest's tile ids, its moss, peat and walls take ids of Forest pieces it has none of. Grid format: `tile N`, `color <char> <RRGGBB>`, then
`piece <name> <wtiles> <htiles> at <col> <row>` plus rows. The third-party props the maps still use (`prop-<id>`) are pieces too.
"""
from pathlib import Path
from PIL import Image
import parallax_sprites as sprites

ROOT = Path(__file__).resolve().parents[1]
TERRAIN = ROOT / 'art/terrain'
WORLDS = {'forest': 'Forest', 'swamp': 'Swamp'}   # folder under art/terrain -> the name its tileset and image carry
SHEET = (320, 128)
AT_ROW = 2   # `at <col> <row>`: the row follows the column, two words after `at`


def parse(path):
    return sprites.parse_text(path.read_text(encoding='utf-8'), path.name)


def sheet(world='forest'):
    tile, colors, pieces = parse(TERRAIN / world / 'terrain.grid')
    image = Image.new('RGBA', SHEET)
    for piece in pieces:
        at = piece[sprites.PIECE_OPTIONS]
        col, row = int(at[at.index('at') + 1]), int(at[at.index('at') + AT_ROW])
        # `at <col> <row>` is consumed here; piece_image refuses any option left over
        image.paste(sprites.piece_image(tile, colors, piece[:sprites.PIECE_OPTIONS] + [[]] + piece[sprites.PIECE_ROWS:]), (col * tile, row * tile))
    return image


def export(world):
    folder, name = TERRAIN / world, WORLDS[world]
    out = folder / 'out'
    out.mkdir(parents=True, exist_ok=True)
    sheet(world).save(out / f'{name}Terrain.png')
    (folder / f'{name}-new.tsx').write_text(
        f'<?xml version="1.0" encoding="UTF-8"?>\n<tileset version="1.10" tiledversion="1.12.1" name="{name}" tilewidth="16" '
        f'tileheight="16" tilecount="160" columns="20">\n <image source="out/{name}Terrain.png" width="320" height="128"/>\n</tileset>\n',
        encoding='utf-8')
    print((out / f'{name}Terrain.png').relative_to(ROOT))


if __name__ == '__main__':
    for terrain in WORLDS:
        export(terrain)
