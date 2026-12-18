#!/usr/bin/env python3
"""The cave side rooms as shipped (#873, docs/ART_DIRECTION.md "Cave side rooms"): the rock stays out of reach, the back wall is
whole, no grass or moss is left on the floor and walls, and the map is what the installer builds."""
import functools
import re
import unittest
import xml.etree.ElementTree as ET

import cave_rooms
import floor_decor
import parallax_game as game
import parallax_mock as pm
import parallax_sprites as sprites
import tmx


def cave_first_gid(root):
    return next(int(t.get('firstgid')) for t in root.findall('tileset') if t.get('source').endswith('forest-cave.tsx'))


def on_every_map(test):
    """Runs the test for each map of the class's LEVEL that is a cave."""
    @functools.wraps(test)
    def run(self):
        paths = [path for path in tmx.level_maps(self.LEVEL) if cave_rooms.caves(path.read_text(encoding='utf-8'))]
        self.assertTrue(paths, f'{self.LEVEL} has no cave')
        for self.path in paths:
            self.TEXT = self.path.read_text(encoding='utf-8')
            self.CAVES, self.ROOT = cave_rooms.caves(self.TEXT), ET.fromstring(self.TEXT)
            self.FIRST = cave_first_gid(self.ROOT)
            self.PIT = {x // pm.TILE + c for name, x, *_ in self.CAVES for c in self.PITS.get(name, ())}
            with self.subTest(map=self.path.name):
                test(self)
    return run


def cave_names(level):
    return sorted(cave[0] for path in tmx.level_maps(level) for cave in cave_rooms.caves(path.read_text(encoding='utf-8')))


SPOTS = sprites.layout('forest/cave')[0]
SHEET = sprites.sheet('forest/cave')[2].convert('RGBA')
SHEET_COLUMNS = SHEET.width // pm.TILE
CEILING_ROWS = 3   # the solid ceiling of a cave (the author, 2026-12-07)


def layer_of(text, name):
    layer = next(l for l in ET.fromstring(text).findall('layer') if l.get('name') == name)
    return [[int(v) for v in line.strip().rstrip(',').split(',')] for line in layer.find('data').text.strip().splitlines()]


def piece_ids(prefix):
    """The tile ids of the cave sheet's pieces whose name starts with `prefix`."""
    return {(r0 + j) * SHEET_COLUMNS + c0 + i for name, (c0, r0, w, h) in SPOTS.items() if name.startswith(prefix)
            for j in range(h) for i in range(w)}


def terrain_cave_gids():
    """The map gids of the cave's pieces in the terrain sheet (ForestTerrain.tsx, the first tileset of every map)."""
    typed = (game.ROOT / 'art/terrain/forest/terrain.grid').read_text(encoding='utf-8')
    pieces = re.findall(r'^piece (?:cave|stone|ceil)-\S+ (\d+) (\d+) at (\d+) (\d+)$', typed, re.M)
    return {(int(row) + j) * game.SHEET_COLUMNS + int(column) + i + game.FOREST_FIRST_GID
            for width, height, column, row in pieces for j in range(int(height)) for i in range(int(width))}


def lowest_opaque(tile_id):
    """[the row after the lowest opaque pixel of each column of the tile], 0 for a clear column."""
    left, top = tile_id % SHEET_COLUMNS * pm.TILE, tile_id // SHEET_COLUMNS * pm.TILE
    alpha = SHEET.crop((left, top, left + pm.TILE, top + pm.TILE)).getchannel('A')
    return [max((y + 1 for y in range(pm.TILE) if alpha.getpixel((x, y))), default=0) for x in range(pm.TILE)]


class CaveRoomsTest(unittest.TestCase):
    LEVEL = 'forest-3'
    # the columns of a cave with no floor, from its left edge: the tumble cave's gaps (room x 128-288, 352-512, 704-880 and 960-1136)
    PITS = {'forest-tumble-cave': (*range(8, 18), *range(22, 32), *range(44, 55), *range(60, 71))}

    def grid(self, name):
        return layer_of(self.TEXT, name)

    def test_both_dens_are_caves(self):
        """forest-3's caves (#960): the two dens and the new caves, one more with every step of the build."""
        self.assertEqual(['forest-copse-den', 'forest-fork-den', 'forest-ruts-cave', 'forest-thicket-cave', 'forest-tumble-cave'], cave_names(self.LEVEL))

    def test_no_two_caves_share_a_wall(self):
        """Each cave has a wall of its own: no four typed face or far pieces in common (#960)."""
        walls = {name: (set(cave_rooms.ROOMS[name]['face']), set(cave_rooms.ROOMS[name]['far'])) for name in cave_rooms.ROOMS}
        names = sorted(walls)
        for i, a in enumerate(names):
            for b in names[i + 1:]:
                for kind, label in ((0, 'face'), (1, 'far')):
                    self.assertLess(len(walls[a][kind] & walls[b][kind]), 4, f'{a} and {b} share their {label} pieces')

    def test_the_binding_figures_of_the_card(self):
        def reach(name):
            text = tmx.room_file(name).read_text(encoding='utf-8')
            return cave_rooms.reach(text, next(c for c in cave_rooms.caves(text) if c[0] == name))
        copse, fork = reach('forest-copse-den'), reach('forest-fork-den')
        self.assertEqual(240 - 28 - 77 - 12, min(copse[860:920]), 'a copse platform (the one with no flyer over it, #1104)')
        self.assertEqual(48, min(fork[432:496]), "the fork's high ledge: the rock stops at the solid ceiling, where the hero's head does")
        self.assertEqual(192 - 28 - 77 - 12, min(fork[330:346]), 'a spider platform (beside its end: flyers pass over it, #1104)')

    @on_every_map
    def test_no_roof_side_or_horn_pixel_comes_within_reach(self):
        rock, mounds = self.grid('cave-rock'), piece_ids('mound-')
        for cave in self.CAVES:
            name, x, _, width, _ = cave
            limit = cave_rooms.reach(self.TEXT, cave)
            seen = 0
            for r, row in enumerate(rock):
                for c in range(x // pm.TILE, (x + width) // pm.TILE):
                    if not row[c] or row[c] - self.FIRST in mounds:
                        continue   # the mounds stand on the floor in the back plane, the hero walks in front of them
                    for dx, low in enumerate(lowest_opaque(row[c] - self.FIRST)):
                        if low:
                            seen += 1
                            bottom = (r - cave_rooms.ROWS_ABOVE) * pm.TILE + low
                            self.assertLessEqual(bottom, limit[c * pm.TILE - x + dx], f'{name}: row {r} column {c} px {dx}')
            self.assertGreater(seen, 0, name)

    @on_every_map
    def test_every_side_of_a_cave_has_rock(self):
        rock = self.grid('cave-rock')
        for name, x, _, width, _ in self.CAVES:
            first, last = x // pm.TILE, (x + width) // pm.TILE - 1
            self.assertTrue(all(rock[cave_rooms.ROWS_ABOVE - 1][c] for c in range(first, last + 1)), f'{name}: the roof over its whole width')
            self.assertTrue(all(rock[cave_rooms.ROWS_ABOVE][c] for c in range(first, last + 1)), f'{name}: and on screen')
            under = cave_rooms.ROWS_ABOVE + CEILING_ROWS   # the reach rule leaves the fork den's right side one row of it
            self.assertTrue(rock[under][first + 1] and rock[under][last - 1], f'{name}: both buttresses, under the ceiling')

    @on_every_map
    def test_the_ceiling_is_solid_over_the_whole_width_and_the_walls_butt_into_it(self):
        rows = game.background_rows(self.TEXT)[1]
        floors = cave_rooms.floors(self.TEXT)
        for name, x, _, width, _ in self.CAVES:
            first, last = x // pm.TILE, (x + width) // pm.TILE - 1
            self.assertIn((first, width // pm.TILE, CEILING_ROWS), cave_rooms.ceiling_blocks(self.TEXT), name)
            walls = [o for o in self.ROOT.find("objectgroup[@name='Collisions']") if o.get('type') == 'Wall' and x <= float(o.get('x')) < x + width]
            self.assertEqual(2, len(walls), name)
            for wall in walls:
                top, bottom = float(wall.get('y')), float(wall.get('y')) + float(wall.get('height'))
                self.assertEqual((CEILING_ROWS * pm.TILE, floors[first] * pm.TILE), (top, bottom), f'{name}: from the ceiling to the floor')
            lowest = CEILING_ROWS - 1
            for c in range(first, last + 1):
                self.assertTrue(all(rows[r][c] for r in range(CEILING_ROWS)), f'{name}: column {c} of the ceiling')
                wall = c in (first, last)
                self.assertIn(rows[lowest][c], game.CAVE_STONE if wall else game.CEILING_UNDER, f'{name}: column {c}')
                self.assertEqual(wall, bool(rows[CEILING_ROWS][c]), f'{name}: open under the ceiling but for the walls, column {c}')
            self.assertEqual(game.CAVE_HEAD, (rows[CEILING_ROWS][first], rows[CEILING_ROWS][last]), f'{name}: each wall has its head')

    @on_every_map
    def test_the_back_wall_is_whole_and_nothing_of_the_cave_is_elsewhere(self):
        wall, rock, face = self.grid('cave'), self.grid('cave-rock'), self.grid('cave-face') + self.grid('cave-far') + self.grid('cave-grain')
        columns = {c for _, x, _, width, _ in self.CAVES
                   for c in range(x // pm.TILE - cave_rooms.BLEED, (x + width) // pm.TILE + cave_rooms.BLEED)}
        for r, row in enumerate(wall):
            for c, gid in enumerate(row):
                self.assertEqual(c in columns, bool(gid), f'cave row {r} column {c}')
        self.assertFalse([c for row in rock + face for c, gid in enumerate(row) if gid and c not in columns])
        opaque = SHEET.getchannel('A')
        for gid in {gid for row in wall for gid in row if gid}:
            tile = gid - self.FIRST
            left, top = tile % SHEET_COLUMNS * pm.TILE, tile // SHEET_COLUMNS * pm.TILE
            self.assertEqual((255, 255), opaque.crop((left, top, left + pm.TILE, top + pm.TILE)).getextrema(), f'tile {tile}')

    @on_every_map
    def test_no_grass_moss_or_soil_in_a_cave(self):
        rows = game.background_rows(self.TEXT)[1]
        mossy = set(game.GROUND[0]) | set(game.SLAB) | {game.PILLAR_TOP} | set(game.ROCK_FOOT) | set(game.MOSSY_ROCK) | game.EARTH
        found = {(r, c, row[c]) for r, row in enumerate(rows) for c in cave_rooms.columns(self.TEXT) if row[c] in mossy}
        self.assertEqual(set(), found)

    @on_every_map
    def test_the_floor_of_a_cave_is_bare_stone_all_the_way_down(self):
        rows = game.background_rows(self.TEXT)[1] + self.grid('play-below')
        floors = cave_rooms.floors(self.TEXT)
        stone = set(game.CAVE_LIP) | set(game.CAVE_STONE) | {game.CAVE_DEEP}
        for c, floor in floors.items():
            if c in self.PIT:
                self.assertEqual(set(), {rows[r][c] for r in range(floor, pm.ROWS) if rows[r][c]}, f'column {c}: an open pit')
                self.assertEqual({game.CAVE_DEEP}, {rows[r][c] for r in range(pm.ROWS, len(rows))}, f'column {c}: dark under the room')
                continue
            self.assertIn(rows[floor][c], set(game.CAVE_LIP) | set(game.CAVE_STONE), f'column {c}: the walk edge')
            self.assertEqual(set(), {rows[r][c] for r in range(floor, len(rows))} - stone, f'column {c}')

    @on_every_map
    def test_the_shipped_map_is_what_the_installer_builds(self):
        self.assertEqual(self.TEXT, game.installed(self.path))

    def test_the_grid_reader_only_copies_what_is_typed(self):
        head = 'tile 4\ncolor a 000000\ncolor b 111111\n'
        runs = sprites.parse_text(head + 'piece one 1 1\n| 3a 1b\n| 4b\n| 4a\n| 1a 2b 1a\n', 'runs')[2]
        self.assertEqual(['aaab', 'bbbb', 'aaaa', 'abba'], runs[0][sprites.PIECE_ROWS], 'a run is the typed letters, repeated')
        with self.assertRaises(ValueError):
            sprites.parse_text(head + 'piece one 1 1\n| 5a\n', 'runs')

    @on_every_map
    def test_the_wall_has_no_step(self):
        wall = self.grid('cave')
        for name, x, _, width, _ in self.CAVES:
            for r, row in enumerate(wall):
                self.assertEqual(1, len(set(row[x // pm.TILE:(x + width) // pm.TILE])), f'{name}: row {r} is one band across the room')

    @on_every_map
    def test_the_wall_is_full_of_small_things_and_no_two_alike_stand_together(self):
        veins, pebbles = ({piece for piece, _ in pool} for pool in (cave_rooms.VEINS, cave_rooms.PEBBLES))
        for cave in self.CAVES:
            name, width = cave[0], cave[3]
            typed = cave_rooms.ROOMS[name]['face']
            cells = [cell for feature in typed for cell in cave_rooms._cells(*feature)]
            self.assertEqual(len(set(cells)), len(cells), f'{name}: no typed feature lies on another')
            behind = [(row + j, col + i) for piece, col, row in cave_rooms.ROOMS[name]['far']
                      for j in range(cave_rooms.FAR[piece][1]) for i in range(cave_rooms.FAR[piece][0])]
            self.assertEqual(len(set(behind)), len(behind), f'{name}: no far silhouette lies on another')
            self.assertEqual([], [(piece, row) for piece, _, row in cave_rooms.ROOMS[name]['far']
                                  if row > CEILING_ROWS and piece.startswith(('column', 'drop'))], f'{name}: what hangs starts behind the ceiling')
            lane = cave_rooms.lanes(self.TEXT, cave)
            strewn = cave_rooms.strew(name, width // pm.TILE, set(cells), game.variant, lane)
            more = [cell for feature in strewn for cell in cave_rooms._cells(*feature)]
            self.assertEqual(len(set(cells + more)), len(cells + more), f'{name}: no medium thing lies on another')
            self.assertEqual([], [f for f in strewn if f[0] in cave_rooms.STONES and cave_rooms._cells(*f) & lane], f'{name}: no stone behind a flier')
            medium = [*typed, *strewn]
            stones = sum(piece in cave_rooms.STONES for piece, _, _ in medium)
            splits = sum(not piece.startswith('rock') for piece, _, _ in medium)
            self.assertGreaterEqual(stones, 18, f'{name}: three times the six medium stones (the author, 2026-12-07)')
            self.assertGreaterEqual(splits, 18, f'{name}: and three times the six cracks')
            small = cave_rooms.scatter(name, width // pm.TILE, set(cells + more), game.variant)
            tiny_cracks, tiny_stones = (sum(piece in kind for piece, _, _ in small) for kind in (veins, pebbles))
            self.assertGreaterEqual(tiny_cracks, 1.5 * splits, f'{name}: more small cracks than medium ({tiny_cracks} against {splits})')
            self.assertGreaterEqual(tiny_stones, 1.5 * stones, f'{name}: more small stones than medium ({tiny_stones} against {stones})')
            for pieces, apart in ((small, (cave_rooms.SCATTER_APART,) * 2), (strewn, cave_rooms.STREW_APART)):
                for piece, col, row in pieces:
                    near = [1 for p, c, r in pieces if p == piece and abs(c - col) < apart[0] and abs(r - row) < apart[1]]
                    self.assertEqual(1, len(near), f'{name}: {piece} stands twice near column {col}, row {row}')

    @on_every_map
    def test_the_rock_has_a_fine_grain_everywhere(self):
        grain = self.grid('cave-grain')
        for name, x, _, width, _ in self.CAVES:
            columns = range(x // pm.TILE, (x + width) // pm.TILE)
            for r, row in enumerate(grain):
                for c in columns:
                    self.assertTrue(row[c], f'{name}: no grain at row {r} column {c}')
                    self.assertFalse(c and row[c] == row[c - 1], f'{name}: the same grain side by side at row {r} column {c}')
                    if r:
                        self.assertNotEqual(row[c], grain[r - 1][c], f'{name}: the same grain one over the other at row {r} column {c}')

    @on_every_map
    def test_a_cave_floor_is_thick_with_mushrooms(self):
        shrooms = {name for name, _ in floor_decor.CAVE_PATTERN if floor_decor.family(name) == 'mushroom'}
        sizes = {name: (spot[2], spot[3]) for name, spot in sprites.layout('forest/floor')[0].items()}
        placed = floor_decor.places(self.TEXT, game.background_rows(self.TEXT)[1], sizes)
        for name, x, _, width, _ in self.CAVES:
            inside = [piece for piece, column, _ in placed if x // pm.TILE <= column < (x + width) // pm.TILE]
            self.assertGreaterEqual(sum(piece in shrooms for piece in inside), 9, f'{name}: {inside}')

    def test_a_cave_nobody_typed_is_refused(self):
        text = tmx.room_file('forest-copse-den').read_text(encoding='utf-8')
        with self.assertRaises(ValueError):
            cave_rooms.layers(text.replace('forest-copse-den', 'forest-new-den'), lambda rows: None, game.variant)

    def test_a_cave_terrain_piece_takes_an_id_no_map_draws_outside_a_cave(self):
        # A blank cell of the sheet is not a free id: the bare tree picture's clear cells are drawn by forest-boss.
        taken = terrain_cave_gids()
        self.assertEqual({*game.CAVE_LIP, *game.CAVE_FOOT, *game.CAVE_STONE, game.CAVE_DEEP, *game.CEILING_UNDER, *game.CAVE_HEAD},
                         taken, 'the installer and terrain.grid name the same cave tiles')
        for path in tmx.map_files():
            text = path.read_text(encoding='utf-8')
            inside = cave_rooms.columns(text)
            for layer in ET.fromstring(text).findall('layer'):
                for r, row in enumerate(layer_of(text, layer.get('name'))):
                    for c, gid in enumerate(row):
                        self.assertFalse(gid & pm.GID_MASK in taken and c not in inside,
                                         f'{path.name} {layer.get("name")} row {r} column {c}: cave tile {gid} outside a cave')
            for obj in ET.fromstring(text).iter('object'):
                self.assertNotIn(int(obj.get('gid', 0)) & pm.GID_MASK, taken, f'{path.name}: object {obj.get("id")}')


class GuardCaveRoomsTest(CaveRoomsTest):
    """forest-1-guard-cave (#960): every rule above, for the first cave with a pit and a running platform over it."""
    LEVEL = 'forest-1'
    PITS = {'forest-1-guard-cave': range(10, 24)}   # room x 160-384
    test_both_dens_are_caves = test_the_binding_figures_of_the_card = None   # the dens' own figures
    test_what_stands_in_a_cave_never_moves_the_floor_decor_beyond_it = None   # the copse den's stones
    test_a_cave_nobody_typed_is_refused = None
    test_the_grid_reader_only_copies_what_is_typed = test_a_cave_terrain_piece_takes_an_id_no_map_draws_outside_a_cave = None

    def test_forest_1_has_its_caves(self):
        self.assertEqual(['forest-1-guard-cave', 'forest-1-hive-cave', 'forest-1-tree-cave'], cave_names(self.LEVEL))

    @on_every_map
    def test_no_mound_and_no_floor_decor_stands_over_the_pit(self):
        rock, decor, mounds = self.grid('cave-rock'), self.grid('floor-decor'), piece_ids('mound-')
        for c in self.PIT:
            self.assertEqual([], [r for r, row in enumerate(rock) if row[c] and row[c] - self.FIRST in mounds], f'column {c}')
            self.assertEqual([], [r for r, row in enumerate(decor) if row[c]], f'column {c}')


class Forest2CaveRoomsTest(CaveRoomsTest):
    """forest-weir-den, forest-burrow-cave and forest-verge-den (#960, #1008): every rule above, each cave with a wall of its own."""
    LEVEL = 'forest-2'
    test_both_dens_are_caves = test_the_binding_figures_of_the_card = None   # the forest-3 dens' own figures
    test_what_stands_in_a_cave_never_moves_the_floor_decor_beyond_it = None   # the copse den's stones
    test_a_cave_nobody_typed_is_refused = None
    test_the_grid_reader_only_copies_what_is_typed = test_a_cave_terrain_piece_takes_an_id_no_map_draws_outside_a_cave = None

    def test_forest_2_has_three_caves(self):
        self.assertEqual(['forest-burrow-cave', 'forest-verge-den', 'forest-weir-den'], cave_names(self.LEVEL))

    def test_no_two_caves_share_a_wall(self):
        """The first 40 columns of the burrow's face and far pieces were once the guard cave's, and the den's the burrow's mirrored."""
        walls = {name: (set(cave_rooms.ROOMS[name]['face']), set(cave_rooms.ROOMS[name]['far'])) for name in cave_rooms.ROOMS}
        names = sorted(walls)
        for i, a in enumerate(names):
            for b in names[i + 1:]:
                for kind, label in ((0, 'face'), (1, 'far')):
                    self.assertLess(len(walls[a][kind] & walls[b][kind]), 4, f'{a} and {b} share their {label} pieces')


class OpenPitsTest(unittest.TestCase):
    """Every pit of every cave (D297): the columns with no solid from the floor down, read off the collisions and not typed."""

    def test_a_pit_is_open_and_nothing_stands_over_it(self):
        mounds, pits = piece_ids('mound-'), {}
        for path in tmx.map_files():
            text = path.read_text(encoding='utf-8')
            if not cave_rooms.caves(text):
                continue
            first, solid = cave_first_gid(ET.fromstring(text)), game.solid_cells(text)
            play, rock, decor = (layer_of(text, name) for name in ('Background', 'cave-rock', 'floor-decor'))
            floor = min(r for r, c in solid if r > CEILING_ROWS and c == 1)
            for c in range(len(play[0])):
                if any((r, c) in solid for r in range(floor, pm.ROWS)):
                    continue
                pits[path.stem] = pits.get(path.stem, 0) + 1
                with self.subTest(room=path.stem, column=c):
                    self.assertEqual([], [r for r in range(floor, pm.ROWS) if play[r][c]], 'ground drawn in the pit')
                    self.assertEqual([], [r for r, row in enumerate(rock) if row[c] and row[c] - first in mounds], 'a mound over the pit')
                    self.assertEqual([], [r for r, row in enumerate(decor) if row[c]], 'floor decor over the pit')
        self.assertEqual(23, pits.get('forest-roots-cave'), 'its three pits, 8 and 8 and 7 whole columns')
        self.assertGreaterEqual(len(pits), 4, f'{pits}')


class PlatformReachTest(unittest.TestCase):
    """The roof rule reads a running platform's whole travel (#960): its surface is one the hero jumps off anywhere along it."""

    ROOM = ('r', 0, 0, 640, 368)

    def reach(self, platform, kind='Escalator'):
        props = ''.join(f'<property name="{k}" value="{v}"/>' for k, v in platform.get('props', {}).items())
        text = ('<map><objectgroup name="Collisions"><object x="0" y="304" width="640" height="64"/></objectgroup>'
                f'<objectgroup name="SpawnPoints"><object type="{kind}" x="{platform["x"]}" y="{platform["y"]}" width="32" height="16">'
                f'<properties>{props}</properties></object></objectgroup></map>')
        return cave_rooms.reach(text, self.ROOM)

    def at(self, top):
        return top - cave_rooms.BODY - cave_rooms.APEX - cave_rooms.HEADROOM

    def test_a_horizontal_platform_binds_the_rock_over_all_it_passes(self):
        limit = self.reach({'x': 192, 'y': 168, 'props': {'offNeg': 1, 'offPos': 6}})   # 160 .. 416
        low = self.at(168)
        for px in (160 - cave_rooms.STEP_OUT, 192, 300, 416, 416 + cave_rooms.STEP_OUT - 1):
            self.assertEqual(low, limit[px], f'x {px}')
        floor = self.at(304)
        self.assertEqual(floor, limit[0], 'far from the travel only the floor binds')
        self.assertEqual(floor, limit[639])

    def test_a_vertical_platform_binds_from_the_highest_place_it_reaches(self):
        limit = self.reach({'x': 192, 'y': 200, 'props': {'isVertical': 'true', 'offNeg': 1.5, 'offPos': 1}})
        self.assertEqual(self.at(200 - 48), limit[200])
        self.assertEqual(self.at(304), limit[500])

    def test_the_unit_of_travel_is_the_games(self):
        source = (game.ROOT / 'core/src/main/java/com/jlogicsoftware/kimeria/entity/objects/Escalator.java').read_text(encoding='utf-8')
        self.assertIn(f'TILE_SIZE = {cave_rooms.PLATFORM_UNIT}f', source)

    def test_a_rotten_log_binds_the_rock_at_its_resting_top(self):
        """A FallingPlatform only drops from where it is authored (#960): the hero jumps off it before it gives way, so its top is the surface."""
        limit = self.reach({'x': 192, 'y': 208}, cave_rooms.FALLING)
        for px in (192 - cave_rooms.STEP_OUT, 192, 223, 224 + cave_rooms.STEP_OUT - 1):
            self.assertEqual(self.at(208), limit[px], f'x {px}')
        self.assertEqual(self.at(304), limit[500], 'far from the log only the floor binds')
        self.assertNotIn(cave_rooms.FALLING, cave_rooms.CARRIERS)

    def test_other_moving_surfaces_are_still_refused(self):
        for kind in sorted(cave_rooms.CARRIERS):
            with self.assertRaises(ValueError):
                self.reach({'x': 192, 'y': 168}, kind)


if __name__ == '__main__':
    unittest.main()
