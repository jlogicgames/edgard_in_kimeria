#!/usr/bin/env python3
"""The cave side rooms as shipped (#873, docs/ART_DIRECTION.md "Cave side rooms"): the rock stays out of reach, the back wall is
whole, no grass or moss is left on the floor and walls, and the map is what the installer builds."""
import unittest
import xml.etree.ElementTree as ET

import cave_rooms
import parallax_game as game
import parallax_mock as pm
import parallax_sprites as sprites

TEXT = (game.TILES / 'forest-2.tmx').read_text(encoding='utf-8')
CAVES = cave_rooms.caves(TEXT)
ROOT = ET.fromstring(TEXT)
FIRST = next(int(t.get('firstgid')) for t in ROOT.findall('tileset') if t.get('source').endswith('forest-cave.tsx'))
SPOTS = sprites.layout('forest/cave')[0]
SHEET = sprites.sheet('forest/cave')[2].convert('RGBA')
SHEET_COLUMNS = SHEET.width // pm.TILE


def grid(name):
    layer = next(l for l in ROOT.findall('layer') if l.get('name') == name)
    return [[int(v) for v in line.strip().rstrip(',').split(',')] for line in layer.find('data').text.strip().splitlines()]


def piece_ids(prefix):
    """The tile ids of the cave sheet's pieces whose name starts with `prefix`."""
    return {(r0 + j) * SHEET_COLUMNS + c0 + i for name, (c0, r0, w, h) in SPOTS.items() if name.startswith(prefix)
            for j in range(h) for i in range(w)}


def lowest_opaque(tile_id):
    """[the row after the lowest opaque pixel of each column of the tile], 0 for a clear column."""
    left, top = tile_id % SHEET_COLUMNS * pm.TILE, tile_id // SHEET_COLUMNS * pm.TILE
    alpha = SHEET.crop((left, top, left + pm.TILE, top + pm.TILE)).getchannel('A')
    return [max((y + 1 for y in range(pm.TILE) if alpha.getpixel((x, y))), default=0) for x in range(pm.TILE)]


class CaveRoomsTest(unittest.TestCase):
    def test_both_dens_are_caves(self):
        self.assertEqual(['forest-copse-den', 'forest-fork-den'], sorted(cave[0] for cave in CAVES))

    def test_the_binding_figures_of_the_card(self):
        copse, fork = (cave_rooms.reach(TEXT, next(c for c in CAVES if c[0] == name)) for name in ('forest-copse-den', 'forest-fork-den'))
        self.assertEqual(240 - 28 - 77 - 12, min(copse[240:304]), 'the copse platforms')
        self.assertEqual(128 - 28 - 77 - 12, min(fork[432:496]), "the fork's high ledge")
        self.assertEqual(192 - 28 - 77 - 12, min(fork[240:336]), 'a spider platform')

    def test_no_roof_side_or_horn_pixel_comes_within_reach(self):
        rock, mounds = grid('cave-rock'), piece_ids('mound-')
        for cave in CAVES:
            name, x, _, width, _ = cave
            limit = cave_rooms.reach(TEXT, cave)
            seen = 0
            for r, row in enumerate(rock):
                for c in range(x // pm.TILE, (x + width) // pm.TILE):
                    if not row[c] or row[c] - FIRST in mounds:
                        continue   # the mounds stand on the floor in the back plane, the hero walks in front of them
                    for dx, low in enumerate(lowest_opaque(row[c] - FIRST)):
                        if low:
                            seen += 1
                            bottom = (r - cave_rooms.ROWS_ABOVE) * pm.TILE + low
                            self.assertLessEqual(bottom, limit[c * pm.TILE - x + dx], f'{name}: row {r} column {c} px {dx}')
            self.assertGreater(seen, 0, name)

    def test_every_side_of_a_cave_has_rock(self):
        rock = grid('cave-rock')
        for name, x, _, width, _ in CAVES:
            first, last = x // pm.TILE, (x + width) // pm.TILE - 1
            self.assertTrue(all(rock[cave_rooms.ROWS_ABOVE - 1][c] for c in range(first, last + 1)), f'{name}: the roof over its whole width')
            self.assertTrue(all(rock[cave_rooms.ROWS_ABOVE][c] for c in range(first, last + 1)), f'{name}: and on screen')
            self.assertTrue(rock[cave_rooms.ROWS_ABOVE + 2][first + 1] and rock[cave_rooms.ROWS_ABOVE + 2][last - 1], f'{name}: both buttresses')

    def test_the_back_wall_is_whole_and_nothing_of_the_cave_is_elsewhere(self):
        wall, rock = grid('cave'), grid('cave-rock')
        columns = {c for _, x, _, width, _ in CAVES
                   for c in range(x // pm.TILE - cave_rooms.BLEED, (x + width) // pm.TILE + cave_rooms.BLEED)}
        for r, row in enumerate(wall):
            for c, gid in enumerate(row):
                self.assertEqual(c in columns, bool(gid), f'cave row {r} column {c}')
        self.assertFalse([c for row in rock for c, gid in enumerate(row) if gid and c not in columns])
        opaque = SHEET.getchannel('A')
        for gid in {gid for row in wall for gid in row if gid}:
            tile = gid - FIRST
            left, top = tile % SHEET_COLUMNS * pm.TILE, tile // SHEET_COLUMNS * pm.TILE
            self.assertEqual((255, 255), opaque.crop((left, top, left + pm.TILE, top + pm.TILE)).getextrema(), f'tile {tile}')

    def test_no_grass_or_moss_in_a_cave(self):
        rows = game.background_rows(TEXT)[1]
        mossy = set(game.GROUND[0]) | set(game.ROCK_FOOT) | set(game.MOSSY_ROCK) | {game.INNER_UL, game.INNER_UR, game.INNER_ULR}
        found = {(r, c, row[c]) for r, row in enumerate(rows) for c in cave_rooms.columns(TEXT) if row[c] in mossy}
        self.assertEqual(set(), found)

    def test_the_floor_of_a_cave_is_bare_stone_all_the_way_down(self):
        rows = game.background_rows(TEXT)[1] + grid('play-below')
        floors = cave_rooms.floors(TEXT)
        stone = set(game.CAVE_LIP) | set(game.CAVE_STONE) | {game.CAVE_DEEP}
        for c, floor in floors.items():
            self.assertIn(rows[floor][c], set(game.CAVE_LIP) | set(game.CAVE_STONE), f'column {c}: the walk edge')
            self.assertEqual(set(), {rows[r][c] for r in range(floor, len(rows))} - stone, f'column {c}')

    def test_the_shipped_map_is_what_the_installer_builds(self):
        self.assertEqual(TEXT, game.build(TEXT, 'forest-2'))

    def test_a_cave_nobody_typed_is_refused(self):
        with self.assertRaises(ValueError):
            cave_rooms.layers(TEXT.replace('forest-copse-den', 'forest-new-den'), lambda rows: None, game.variant)


if __name__ == '__main__':
    unittest.main()
