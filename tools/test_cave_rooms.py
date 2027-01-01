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


WALL_SHEETS = ('forest-cave', 'forest-den', 'swamp-lodge')   # how the sheet of a cave's rock begins


def cave_first_gid(root):
    """The first gid of the tileset a cave map's rock is drawn from: the stone cave's, the wolf dens' burrow or a beaver's lodge."""
    return next(int(t.get('firstgid')) for t in root.findall('tileset') if t.get('source').rsplit('/', 1)[-1].startswith(WALL_SHEETS))


def on_every_map(test):
    """Runs the test for each map of the class's LEVELS that is a cave of the class's LOOK (stone, or the burrow of the wolf dens, #995)."""
    @functools.wraps(test)
    def run(self):
        paths = [path for level in self.LEVELS or (self.LEVEL,) for path in tmx.level_maps(level)
                 if cave_rooms.caves(path.read_text(encoding='utf-8')) and cave_rooms.family(cave_rooms.look_of(path.read_text(encoding='utf-8'))) is self.LOOK]
        self.assertTrue(paths, f'{self.LEVELS or self.LEVEL} has no cave')
        for self.path in paths:
            self.TEXT = self.path.read_text(encoding='utf-8')
            self.CAVES, self.ROOT = cave_rooms.caves(self.TEXT), ET.fromstring(self.TEXT)
            self.FIRST = cave_first_gid(self.ROOT)
            self.KIT = game.EARTH_KIT if self.LOOK is cave_rooms.BURROW else game.LODGE_KIT if self.LOOK is cave_rooms.LODGE else game.STONE_KIT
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
BURROW_SPOTS = sprites.layout('forest/den')[0]
BURROW_SHEET = sprites.sheet('forest/den')[2].convert('RGBA')
LODGE_SPOTS = sprites.layout('swamp/lodge')[0]
LODGE_SHEET = sprites.sheet('swamp/lodge')[2].convert('RGBA')


def drawn(look):
    """The pieces and the sheet of `look`."""
    return (BURROW_SPOTS, BURROW_SHEET) if look is cave_rooms.BURROW else (LODGE_SPOTS, LODGE_SHEET) if look is cave_rooms.LODGE else (SPOTS, SHEET)


def layer_of(text, name):
    layer = next(l for l in ET.fromstring(text).findall('layer') if l.get('name') == name)
    return [[int(v) for v in line.strip().rstrip(',').split(',')] for line in layer.find('data').text.strip().splitlines()]


def piece_ids(prefix, look=cave_rooms.STONE):
    """The tile ids of the sheet of `look` whose piece name starts with `prefix`."""
    spots = drawn(look)[0]
    return {(r0 + j) * SHEET_COLUMNS + c0 + i for name, (c0, r0, w, h) in spots.items() if name.startswith(prefix)
            for j in range(h) for i in range(w)}


def mound_ids(look):
    """The tile ids of the pieces a cave stands on its floor in the back plane (its mounds, or a burrow's heaps)."""
    return {tile for name in look.mounds for tile in piece_ids(name, look)} if look in (cave_rooms.BURROW, cave_rooms.LODGE) else piece_ids('mound-')


def terrain_cave_gids():
    """The map gids of the cave's pieces in the terrain sheet (ForestTerrain.tsx, the first tileset of every map)."""
    typed = (game.ROOT / 'art/terrain/forest/terrain.grid').read_text(encoding='utf-8')
    pieces = re.findall(r'^piece (?:cave|stone|ceil)-\S+ (\d+) (\d+) at (\d+) (\d+)$', typed, re.M)
    return {(int(row) + j) * game.SHEET_COLUMNS + int(column) + i + game.FOREST_FIRST_GID
            for width, height, column, row in pieces for j in range(int(height)) for i in range(int(width))}


def lowest_opaque(tile_id, sheet=SHEET):
    """[the row after the lowest opaque pixel of each column of the tile], 0 for a clear column."""
    left, top = tile_id % SHEET_COLUMNS * pm.TILE, tile_id // SHEET_COLUMNS * pm.TILE
    alpha = sheet.crop((left, top, left + pm.TILE, top + pm.TILE)).getchannel('A')
    return [max((y + 1 for y in range(pm.TILE) if alpha.getpixel((x, y))), default=0) for x in range(pm.TILE)]


class CaveRoomsTest(unittest.TestCase):
    LEVEL = 'forest-3'
    LEVELS = None        # the levels whose caves of the LOOK are read, the LEVEL when None
    LOOK = cave_rooms.STONE   # the look of the caves the class judges: the two wolf dens are burrows (#995) and have their own class below
    HANGING = ('column', 'drop')   # the far pieces that hang from the roof and start behind the ceiling
    SPLIT = staticmethod(lambda piece: not piece.startswith('rock'))   # a medium thing that is a crack, a fissure or a seam and not a stone
    MEDIUM = (18, 18)    # at least this many medium stones and medium cracks on the wall: three times the six of each (the author, 2026-12-07)
    # the columns of a cave with no floor, from its left edge: the tumble cave's gaps (room x 128-288, 352-512, 704-880 and 960-1136)
    PITS = {'forest-tumble-cave': (*range(8, 18), *range(22, 32), *range(44, 55), *range(60, 71))}

    PARTITIONS = {'forest-pale-cave': 4}   # the walls inside a maze cave, beside its two side walls

    def grid(self, name):
        return layer_of(self.TEXT, name)

    def test_both_dens_are_caves(self):
        """forest-3's caves (#960): the two dens and the new caves, one more with every step of the build."""
        self.assertEqual(['forest-copse-den', 'forest-fork-den', 'forest-ruts-cave', 'forest-teeth-den', 'forest-thicket-cave', 'forest-tumble-cave'], cave_names(self.LEVEL))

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
        rock, mounds = self.grid('cave-rock'), mound_ids(self.LOOK)
        sheet = drawn(self.LOOK)[1]
        for cave in self.CAVES:
            name, x, _, width, _ = cave
            limit = cave_rooms.reach(self.TEXT, cave)
            seen = 0
            for r, row in enumerate(rock):
                for c in range(x // pm.TILE, (x + width) // pm.TILE):
                    if not row[c] or row[c] - self.FIRST in mounds:
                        continue   # the mounds stand on the floor in the back plane, the hero walks in front of them
                    for dx, low in enumerate(lowest_opaque(row[c] - self.FIRST, sheet)):
                        if low:
                            seen += 1
                            bottom = (r - cave_rooms.ROWS_ABOVE) * pm.TILE + low
                            self.assertLessEqual(bottom, limit[c * pm.TILE - x + dx], f'{name}: row {r} column {c} px {dx}')
            self.assertGreater(seen, 0, name)

    @on_every_map
    def test_a_lintel_has_no_square_end_and_no_gap(self):
        rock, spots = self.grid('cave-rock'), drawn(self.LOOK)[0]
        ids = {name: spots[name][1] * SHEET_COLUMNS + spots[name][0] for name in spots if name.startswith(('lintel', 'mass-'))}
        for name, x, _, width, _ in self.CAVES:
            first, last = x // pm.TILE, (x + width) // pm.TILE - 1
            names = {(r, c): next((n for n, i in ids.items() if row[c] and row[c] - self.FIRST == i), None)
                     for r, row in enumerate(rock) for c in range(first, last + 1)}
            for (r, c), piece in names.items():
                if not piece or not piece.startswith('lintel'):
                    continue
                left, right = c > first and not names[r, c - 1], c < last and not names[r, c + 1]
                end = 'lintel-both' if left and right else 'lintel-left' if left else 'lintel-right' if right else 'lintel'
                self.assertEqual(end, piece, f'{name}: row {r} column {c}')
                self.assertFalse((names[r - 1, c] or '').startswith('mass-under'), f'{name}: row {r} column {c}: the wall shows over the lintel')

    @on_every_map
    def test_every_side_of_a_cave_has_rock(self):
        rock = self.grid('cave-rock')
        for name, x, _, width, _ in self.CAVES:
            first, last = x // pm.TILE, (x + width) // pm.TILE - 1
            shaft = range(first + cave_rooms.ROOMS[name].get('shaft', (0, 0))[0], first + cave_rooms.ROOMS[name].get('shaft', (0, 0))[1])   # a den's open shaft (#995) holds no roof
            self.assertTrue(all(rock[cave_rooms.ROWS_ABOVE - 1][c] for c in range(first, last + 1) if c not in shaft), f'{name}: the roof over its whole width')
            self.assertTrue(all(rock[cave_rooms.ROWS_ABOVE][c] for c in range(first, last + 1) if c not in shaft), f'{name}: and on screen')
            under = cave_rooms.ROWS_ABOVE + CEILING_ROWS   # the reach rule leaves the fork den's right side one row of it
            limit = cave_rooms.reach(self.TEXT, (name, x, 0, width, 0))
            for column, side in ((first + 1, 'left'), (last - 1, 'right')):
                room = (column - first) * pm.TILE   # the tall burrow cave's start ledge stands 96 px under the ceiling: its reach takes the buttress (#981)
                if min(limit[room:room + pm.TILE]) >= (CEILING_ROWS + 1) * pm.TILE:
                    self.assertTrue(rock[under][column], f'{name}: the {side} buttress, under the ceiling')

    @on_every_map
    def test_the_ceiling_is_solid_over_the_whole_width_and_the_walls_butt_into_it(self):
        rows = game.background_rows(self.TEXT)[1]
        floors = cave_rooms.floors(self.TEXT)
        for name, x, _, width, _ in self.CAVES:
            first, last = x // pm.TILE, (x + width) // pm.TILE - 1
            shaft = cave_rooms.ROOMS[name].get('shaft')   # a den's open shaft (#995): two blocks, with the shaft between them
            blocks = [(first, width // pm.TILE, CEILING_ROWS)] if not shaft else [(first, shaft[0], CEILING_ROWS), (first + shaft[1], width // pm.TILE - shaft[1], CEILING_ROWS)]
            for block in blocks:
                self.assertIn(block, cave_rooms.ceiling_blocks(self.TEXT), name)
            inner = [o for o in self.ROOT.find("objectgroup[@name='Collisions']") if o.get('type') == 'Wall' and x <= float(o.get('x')) < x + width]
            walls = [o for o in inner if float(o.get('x')) in (x, x + width - pm.TILE)]   # the side walls; a partition inside a maze (#1097) is a wall too, but stands where it is drawn
            hung = {c for o in self.ROOT.find("objectgroup[@name='Collisions']") if o.get('name') != cave_rooms.CEILING and float(o.get('y')) == CEILING_ROWS * pm.TILE   # a lodge's partitions are plain blocks
                    for c in range(int(float(o.get('x'))) // pm.TILE, (int(float(o.get('x')) + float(o.get('width'))) - 1) // pm.TILE + 1)}
            self.assertEqual(2, len(walls), name)
            self.assertEqual(self.PARTITIONS.get(name, 0), len(inner) - len(walls), f'{name}: the partitions')
            blocks = [o for o in self.ROOT.find("objectgroup[@name='Collisions']") if o.get('type') is None and o.get('name') != cave_rooms.CEILING]
            for wall in walls:
                top, bottom = float(wall.get('y')), float(wall.get('y')) + float(wall.get('height'))
                column = float(wall.get('x'))
                stands = (min(float(o.get('y')) for o in blocks if float(o.get('x')) <= column < float(o.get('x')) + float(o.get('width')) and float(o.get('y')) >= top)) if not (bottom == float(self.ROOT.get('height')) * pm.TILE) else bottom   # what the wall stands on: the floor, the ledge beside it, or nothing: it goes down to the room's edge
                self.assertEqual((CEILING_ROWS * pm.TILE, stands), (top, bottom), f'{name}: from the ceiling to the floor or the ledge it stands on')
                self.assertEqual(floors[first] * pm.TILE if column == first * pm.TILE and floors[first] * pm.TILE == stands else stands, stands)
            profile = cave_rooms.ceiling_profile(self.TEXT, (name, x, 0, width, 0))   # a step of a tall cave's ceiling (#981) comes down further in its columns
            for c in range(first, last + 1):
                if shaft and first + shaft[0] <= c < first + shaft[1]:
                    self.assertFalse(any(rows[r][c] in self.KIT.ceiling or rows[r][c] in self.KIT.stone for r in range(CEILING_ROWS)), f'{name}: column {c} is the open shaft, the back wall only')
                    continue
                depth = profile[(c - first) * pm.TILE] // pm.TILE
                self.assertGreaterEqual(depth, CEILING_ROWS, f'{name}: column {c}')
                self.assertTrue(all(rows[r][c] for r in range(depth)), f'{name}: column {c} of the ceiling')
                wall = c in (first, last) or c in hung
                self.assertIn(rows[depth - 1][c], self.KIT.stone if wall and not self.KIT.roof else self.KIT.ceiling, f'{name}: column {c}')   # a woven roof runs on over the walls
                self.assertEqual(wall, bool(rows[depth][c]), f'{name}: open under the ceiling but for the walls, column {c}')
            self.assertEqual(self.KIT.head, (rows[CEILING_ROWS][first], rows[CEILING_ROWS][last]), f'{name}: each wall has its head')

    @on_every_map
    def test_the_back_wall_is_whole_and_nothing_of_the_cave_is_elsewhere(self):
        wall, rock, face = self.grid('cave'), self.grid('cave-rock'), self.grid('cave-face') + self.grid('cave-far') + self.grid('cave-grain')
        columns = {c for _, x, _, width, _ in self.CAVES
                   for c in range(x // pm.TILE - cave_rooms.BLEED, (x + width) // pm.TILE + cave_rooms.BLEED)}
        for r, row in enumerate(wall):
            for c, gid in enumerate(row):
                self.assertEqual(c in columns, bool(gid), f'cave row {r} column {c}')
        self.assertFalse([c for row in rock + face for c, gid in enumerate(row) if gid and c not in columns])
        opaque = drawn(self.LOOK)[1].getchannel('A')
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
        room_rows = len(rows) - pm.BLEED_ROWS   # 23, or more in a tall cave (#981)
        floors = cave_rooms.floors(self.TEXT)
        stone = set(game.CAVE_LIP) | set(game.CAVE_STONE) | {game.CAVE_DEEP}
        aside = game.aside_cells(self.TEXT)   # a block off the 16 px columns is drawn by a layer of its own beside them (D297, D299)
        for c, floor in floors.items():
            if c in self.PIT:
                self.assertEqual(set(), {rows[r][c] for r in range(floor, room_rows) if rows[r][c]}, f'column {c}: an open pit')
                self.assertEqual({game.CAVE_DEEP}, {rows[r][c] for r in range(room_rows, len(rows))}, f'column {c}: dark under the room')
                continue
            if (floor, c) not in aside:
                self.assertIn(rows[floor][c], set(game.CAVE_LIP) | set(game.CAVE_STONE), f'column {c}: the walk edge')
            self.assertEqual(set(), {rows[r][c] for r in range(floor, len(rows)) if (r, c) not in aside} - stone, f'column {c}')
        beside = {int(v) for layer in self.ROOT.findall('layer') if layer.get('name').startswith('play-') and layer.get('offsetx')
                  for v in layer.find('data').text.replace('\n', '').split(',') if v}
        self.assertEqual(set(), beside - stone - {0}, 'what a layer beside the columns draws is bare stone too')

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
        for cave in self.CAVES:
            name, width = cave[0], cave[3]
            look = cave_rooms.stone_look(name) if self.LOOK is cave_rooms.STONE else self.LOOK   # a cave with a wall of its own has its own pieces (#997)
            veins, pebbles = ({piece for piece, _ in pool} for pool in (look.veins, look.pebbles))
            typed = cave_rooms.ROOMS[name]['face']
            cells = [cell for feature in typed for cell in cave_rooms._cells(*feature, look)]
            self.assertEqual(len(set(cells)), len(cells), f'{name}: no typed feature lies on another')
            behind = [(row + j, col + i) for piece, col, row in cave_rooms.ROOMS[name]['far']
                      for j in range(look.far[piece][1]) for i in range(look.far[piece][0])]
            self.assertEqual(len(set(behind)), len(behind), f'{name}: no far silhouette lies on another')
            self.assertEqual([], [(piece, row) for piece, _, row in cave_rooms.ROOMS[name]['far']
                                  if row >= CEILING_ROWS and piece.startswith(self.HANGING)], f'{name}: what hangs starts behind the ceiling, no strip of wall over it')
            lane = cave_rooms.lanes(self.TEXT, cave)
            strewn = cave_rooms.strew(name, width // pm.TILE, set(cells), game.variant, lane, look, cave_rooms.extra_rows(cave))
            more = [cell for feature in strewn for cell in cave_rooms._cells(*feature, look)]
            self.assertEqual(len(set(cells + more)), len(cells + more), f'{name}: no medium thing lies on another')
            self.assertEqual([], [f for f in strewn if f[0] in look.stones and cave_rooms._cells(*f, look) & lane], f'{name}: no stone behind a flier')
            medium = [*typed, *strewn]
            stones = sum(piece in look.stones for piece, _, _ in medium)
            splits = sum(self.SPLIT(piece) for piece, _, _ in medium)
            self.assertGreaterEqual(stones, self.MEDIUM[0], f'{name}: the medium stones')
            self.assertGreaterEqual(splits, self.MEDIUM[1], f'{name}: and the medium cracks')
            small = cave_rooms.scatter(name, width // pm.TILE, set(cells + more), game.variant, look, cave_rooms.extra_rows(cave))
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
            if tmx.play_sheet(ET.fromstring(text)) != 'ForestTerrain':
                continue   # the ids are cells of the Forest's sheet; on another world's they are other pictures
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


class Forest4CaveRoomsTest(CaveRoomsTest):
    """The six stone caves of forest-4 (#1097): every rule above; its burrow is under BurrowRoomsTest."""
    LEVEL = 'forest-4'
    # room x 144-336 and 896-1184; 96-224, 496-624 and 656-768; 224-368
    PITS = {'forest-noose-den': (*range(9, 21), *range(56, 74)), 'forest-roots-cave': (*range(6, 14), *range(31, 39), *range(41, 48)),
            'forest-logs-den': range(14, 23)}
    test_both_dens_are_caves = test_the_binding_figures_of_the_card = None   # the forest-3 dens' own figures
    test_what_stands_in_a_cave_never_moves_the_floor_decor_beyond_it = None   # the copse den's stones
    test_a_cave_nobody_typed_is_refused = None
    test_the_grid_reader_only_copies_what_is_typed = test_a_cave_terrain_piece_takes_an_id_no_map_draws_outside_a_cave = None

    def test_forest_4_has_its_caves(self):
        self.assertEqual(['forest-combs-cave', 'forest-logs-den', 'forest-midges-den', 'forest-noose-den', 'forest-pale-cave', 'forest-roots-cave',
                          'forest-scar-den'], cave_names(self.LEVEL))


def terrain_burrow_gids():
    """The map gids of the burrow's pieces in the terrain sheet (`den-*`, the sheet's eighth row)."""
    typed = (game.ROOT / 'art/terrain/forest/terrain.grid').read_text(encoding='utf-8')
    pieces = re.findall(r'^piece den-\S+ (\d+) (\d+) at (\d+) (\d+)$', typed, re.M)
    return {(int(row) + j) * game.SHEET_COLUMNS + int(column) + i + game.FOREST_FIRST_GID
            for width, height, column, row in pieces for j in range(int(height)) for i in range(int(width))}


class BurrowRoomsTest(CaveRoomsTest):
    """The two wolf dens, forest-teeth-den and forest-midges-den (#995, docs/ART_DIRECTION.md "Den burrows"): a burrow of packed earth. Every rule of the cave that is
    about reach, the ceiling, the shaft, the wall and the map holds for them as it does for the stone caves; what is about stone is judged here as earth."""
    LEVELS = ('forest-3', 'forest-4')
    LOOK = cave_rooms.BURROW
    HANGING = ('rootfall',)
    SPLIT = staticmethod(lambda piece: piece.startswith('rootrun'))   # a root through the wall (a claw scratch is not one)
    MEDIUM = (30, 40)   # the dens' wall has fewer kinds of lump and root than the stone's (4 and 4, not 8 and 6) and as many things: measured 34 stones and 28 roots at the least
    DENS = ('forest-midges-den', 'forest-teeth-den')
    BONES = {piece for piece, _ in floor_decor.BURROW_PATTERN}
    test_both_dens_are_caves = test_the_binding_figures_of_the_card = test_no_two_caves_share_a_wall = None   # the stone caves' own lists and figures
    test_no_grass_moss_or_soil_in_a_cave = test_the_floor_of_a_cave_is_bare_stone_all_the_way_down = test_a_cave_floor_is_thick_with_mushrooms = None   # judged as earth below
    test_a_cave_nobody_typed_is_refused = test_the_grid_reader_only_copies_what_is_typed = test_a_cave_terrain_piece_takes_an_id_no_map_draws_outside_a_cave = None

    @on_every_map
    def test_the_burrows_are_the_two_wolf_dens(self):
        self.assertEqual({self.path.stem}, {name for name, *_ in self.CAVES}, 'one room to a map')
        self.assertIn(self.path.stem, self.DENS)
        self.assertEqual({self.path.stem}, cave_rooms.burrows(self.TEXT))

    def test_both_wolf_dens_are_burrows_and_no_other_cave_is(self):
        burrows = {name for path in tmx.map_files() for name in cave_rooms.burrows(path.read_text(encoding='utf-8'))}
        self.assertEqual(set(self.DENS), burrows)
        self.assertEqual(set(self.DENS), {name for name, room in cave_rooms.ROOMS.items() if room.get('shaft')}, 'the den is the room with an open shaft, and the shaft is the den')

    @on_every_map
    def test_no_grass_moss_stone_or_soil_in_a_burrow(self):
        rows = game.background_rows(self.TEXT)[1]
        stone = {*game.CAVE_LIP, *game.CAVE_FOOT, *game.CAVE_STONE, game.CAVE_DEEP, *game.CEILING_UNDER, *game.CAVE_HEAD}
        mossy = set(game.GROUND[0]) | set(game.SLAB) | {game.PILLAR_TOP} | set(game.ROCK_RIGHT) | set(game.ROCK_LEFT) | set(game.ROCK_FOOT) | game.EARTH
        found = {(r, c, row[c]) for r, row in enumerate(rows) for c in cave_rooms.burrow_columns(self.TEXT) if row[c] in mossy | stone}
        self.assertEqual(set(), found, 'the burrow draws its own tiles only (terrain.grid den-*)')

    @on_every_map
    def test_the_floor_of_a_burrow_is_packed_earth_all_the_way_down(self):
        rows = game.background_rows(self.TEXT)[1] + self.grid('play-below')
        earth = set(game.DEN_LIP) | set(game.DEN_EARTH) | {game.DEN_DEEP}
        for c, floor in cave_rooms.floors(self.TEXT).items():
            self.assertIn(rows[floor][c], set(game.DEN_LIP) | set(game.DEN_EARTH), f'column {c}: the walk edge, trodden clay')
            self.assertEqual(set(), {rows[r][c] for r in range(floor, len(rows))} - earth, f'column {c}')

    def test_a_burrow_tile_takes_an_id_no_map_draws_outside_a_burrow(self):
        taken = terrain_burrow_gids()
        self.assertEqual({*game.DEN_LIP, *game.DEN_FOOT, *game.DEN_EARTH, game.DEN_DEEP, *game.DEN_CEILING, *game.DEN_HEAD, *game.DEN_WALL_RIGHT, *game.DEN_WALL_LEFT},
                         taken, 'the installer and terrain.grid name the same burrow tiles')
        self.assertEqual(set(range(141, 159)), taken, 'the eighth row of the sheet, ids 141 to 158')
        for path in tmx.map_files():
            text = path.read_text(encoding='utf-8')
            if tmx.play_sheet(ET.fromstring(text)) != 'ForestTerrain':
                continue   # the ids are cells of the Forest's sheet; on another world's they are other pictures
            inside = cave_rooms.burrow_columns(text)
            for layer in ET.fromstring(text).findall('layer'):
                for r, row in enumerate(layer_of(text, layer.get('name'))):
                    for c, gid in enumerate(row):
                        self.assertFalse(gid & pm.GID_MASK in taken and c not in inside, f'{path.name} {layer.get("name")} row {r} column {c}: burrow tile {gid} outside a burrow')
            for obj in ET.fromstring(text).iter('object'):
                self.assertNotIn(int(obj.get('gid', 0)) & pm.GID_MASK, taken, f'{path.name}: object {obj.get("id")}')

    @on_every_map
    def test_a_burrow_has_no_sky_no_forest_and_no_foreground(self):
        names = {layer.get('name') for layer in self.ROOT.findall('layer')} | {group.get('name') for group in self.ROOT.findall('objectgroup')}
        self.assertFalse([n for n in names if n.startswith(('sky', 'forest', 'foreground', 'far', 'mid', 'grove', 'moon'))], f'{self.path.stem}: {sorted(names)}')
        self.assertEqual({'cave', 'cave-grain', 'cave-far', 'cave-face', 'cave-rock'}, {n for n in names if n.startswith('cave')})
        for layer in self.ROOT.findall('layer'):
            self.assertIsNone(layer.get('parallaxx'), f'{layer.get("name")}: a burrow layer moves with the camera')

    @on_every_map
    def test_no_rock_mass_stands_under_the_open_shaft(self):
        name, rock = self.path.stem, self.grid('cave-rock')
        mass = {r0 * SHEET_COLUMNS + c0 for piece, (c0, r0, *_) in BURROW_SPOTS.items() if piece.startswith(('mass-', 'lintel'))}
        first, last = cave_rooms.ROOMS[name]['shaft']
        found = [(r, c) for r, row in enumerate(rock) for c in range(first, last) if row[c] and row[c] - self.FIRST in mass]
        self.assertEqual([], found, f'{name}: with no ceiling over it, rock there ends in a flat cut')

    @on_every_map
    def test_no_rock_mass_has_a_straight_side(self):
        rock = self.grid('cave-rock')
        sides = {r0 * SHEET_COLUMNS + c0 for piece, (c0, r0, *_) in BURROW_SPOTS.items() if piece in ('mass-left', 'mass-right')}
        found = [(r, c) for r, row in enumerate(rock) if r >= cave_rooms.ROWS_ABOVE + CEILING_ROWS for c in range(1, len(row) - 1) if row[c] and row[c] - self.FIRST in sides]
        self.assertEqual([], found, f'{self.path.stem}: packed earth ends in a slant, never in an upright side')

    @on_every_map
    def test_the_shaft_is_framed_by_roots(self):
        name = self.path.stem
        first, last = cave_rooms.ROOMS[name]['shaft']
        roots = [(piece, col, row) for piece, col, row in cave_rooms.ROOMS[name]['face'] if piece.startswith('rootrun') and first <= col < last and row < CEILING_ROWS]
        self.assertTrue(any(col == first for _, col, _ in roots), f'{name}: a root hangs down the shaft on its left side')
        self.assertTrue(any(col + self.LOOK.faces[piece][0] == last for piece, col, _ in roots), f'{name}: and one on its right side')
        placed = cave_rooms._rock_cells(self.CAVES[0], cave_rooms.reach(self.TEXT, self.CAVES[0]), 48, self.LOOK)[1]
        self.assertEqual([], [piece for piece, col, _ in placed if first <= col < last], f'{name}: the shaft holds no roof')

    @on_every_map
    def test_the_burrow_has_more_roots_than_a_stone_cave_has_horns(self):
        name, room = self.path.stem, self.CAVES[0]
        placed = cave_rooms._rock_cells(room, cave_rooms.reach(self.TEXT, room), 48, self.LOOK)[1]
        spec = cave_rooms.ROOMS[name]
        stone = max(len(cave_rooms._rock_cells(cave, cave_rooms.reach(tmx.room_file(other).read_text(encoding='utf-8'), cave), 48)[1])
                    for other, cave in ((n, cave_rooms.caves(tmx.room_file(n).read_text(encoding='utf-8'))[0]) for n in ('forest-copse-den', 'forest-ruts-cave', 'forest-thicket-cave')))
        self.assertGreater(len(placed), stone - 2, f'{name}: roots under the roof, as many as the most horns of a stone cave')
        self.assertGreaterEqual(sum(piece.startswith('rootfall') for piece, _, _ in spec['far']), 20, f'{name}: far roots')
        self.assertGreaterEqual(sum(piece.startswith('rootrun') for piece, _, _ in spec['face']), 12, f'{name}: roots through the wall')
        self.assertGreaterEqual(sum(piece.startswith('claws') for piece, _, _ in spec['face']), 8, f'{name}: claw scratches near the floor')
        self.assertTrue(all(row >= 13 for piece, _, row in spec['face'] if piece.startswith('claws')), f'{name}: and they are low on the wall')
        self.assertGreaterEqual(len(spec['mounds']), 7, f'{name}: heaps of bones in the corners and between')

    @on_every_map
    def test_a_burrow_floor_carries_bones_and_a_skull_on_the_low_floor_only(self):
        decor, name = self.grid('floor-decor'), self.path.stem
        first = next(int(t.get('firstgid')) for t in self.ROOT.findall('tileset') if t.get('source').rsplit('/', 1)[-1].startswith('forest-den'))
        pieces = {(r0 + j) * SHEET_COLUMNS + c0 + i: piece for piece, (c0, r0, w, h) in BURROW_SPOTS.items() if piece in self.BONES for j in range(h) for i in range(w)}
        floor = max(cave_rooms.floors(self.TEXT).values())
        found = {}
        for r, row in enumerate(decor):
            for c, gid in enumerate(row):
                if gid:
                    self.assertIn(gid - first, pieces, f'{name}: row {r} column {c} holds a tile that is not a bone')
                    found.setdefault(pieces[gid - first], []).append((r, c))
                    self.assertLess(r, floor, f'{name}: a bone stands in the earth')
        low = {r for cells in found.values() for r, _ in cells}
        self.assertEqual({floor - 1}, low, f'{name}: bones one tile high on the low floor, never on the landing ledge')
        self.assertGreaterEqual(sum(len(cells) for cells in found.values()), 5, f'{name}: bones here and there')
        self.assertIn('skull', found, f'{name}: a skull')

    def test_the_two_dens_do_not_share_a_placed_piece(self):
        a, b = (cave_rooms.ROOMS[name] for name in self.DENS)
        for kind in ('face', 'far', 'horns', 'mounds'):
            self.assertLess(len(set(a[kind]) & set(b[kind])), 4, f'the dens place the same {kind}')
        self.assertNotEqual(a['roof'], b['roof'])


class LodgeRoomsTest(CaveRoomsTest):
    """A beaver's lodge (D355, docs/ART_DIRECTION.md "Beaver's lodges (D355)"): a cave by every rule above that is about reach, the ceiling, the walls and the map; its floor is clay and its roof woven."""
    LEVELS = ('swamp-1',)
    LOOK = cave_rooms.LODGE
    HANGING = ('rootfall',)
    SPLIT = staticmethod(lambda piece: piece.startswith('rootrun'))   # a stick through the clay
    MEDIUM = (20, 18)    # set by what the first lodge has under its nests and fans
    PITS = {'swamp-fern-lodge': (*range(9, 13), *range(25, 34), *range(45, 53))}   # the open water: room x 144-208, 400-544 and 720-848
    PARTITIONS = {'swamp-fern-lodge': 0}   # its two hang from the roof as blocks without a type
    test_both_dens_are_caves = test_the_binding_figures_of_the_card = test_no_two_caves_share_a_wall = None   # the stone caves' own lists and figures
    test_no_grass_moss_or_soil_in_a_cave = test_the_floor_of_a_cave_is_bare_stone_all_the_way_down = test_a_cave_floor_is_thick_with_mushrooms = None   # judged as clay below
    test_a_cave_nobody_typed_is_refused = test_the_grid_reader_only_copies_what_is_typed = test_a_cave_terrain_piece_takes_an_id_no_map_draws_outside_a_cave = None

    def test_the_lodges_of_the_swamp(self):
        self.assertEqual(['swamp-fern-lodge'], cave_names('swamp-1'))

    @on_every_map
    def test_a_lodge_draws_its_own_tiles_only(self):
        kit = self.KIT
        own = {*kit.lip, *kit.foot, *kit.stone, kit.deep, *kit.ceiling, *kit.head, *kit.wall, *kit.roof, 0}
        for r, row in enumerate(game.background_rows(self.TEXT)[1] + self.grid('play-below')):
            self.assertEqual(set(), set(row) - own, f'row {r}')

    @on_every_map
    def test_every_bank_wears_the_lip_of_clay(self):
        rows = game.background_rows(self.TEXT)[1]
        for c, floor in cave_rooms.floors(self.TEXT).items():
            if c not in self.PIT:
                self.assertIn(rows[floor][c], (*self.KIT.lip, *self.KIT.stone), f'column {c}')

    @on_every_map
    def test_its_floor_is_bare_and_its_motif_is_on_the_wall(self):
        self.assertFalse([v for row in self.grid('floor-decor') for v in row if v], 'the banks go under: nothing lies on them')
        face = [piece for piece, *_ in cave_rooms.ROOMS[self.path.stem]['face']]
        self.assertGreaterEqual(sum(piece.startswith('butts-') for piece in face), 3, 'fans of gnawed log ends (D352)')
        self.assertIn('nest', face)


class TallCaveTest(unittest.TestCase):
    """The first tall cave (#981, D309): `forest-burrow-cave` is 544 px high and the only cave that is; every other cave is laid as before."""

    def caves_of(self, level):
        return {cave[0]: cave for path in tmx.level_maps(level) for cave in cave_rooms.caves(path.read_text(encoding='utf-8'))}

    def test_only_the_burrow_cave_is_tall(self):
        tall = {name for level in ('forest-1', 'forest-2', 'forest-3', 'forest-4') for name, cave in self.caves_of(level).items() if cave_rooms.extra_rows(cave)}
        self.assertEqual({'forest-burrow-cave'}, tall)

    def test_the_burrow_cave_is_one_and_a_half_screens_high_on_the_grid(self):
        cave = self.caves_of('forest-2')['forest-burrow-cave']
        self.assertEqual(544, cave[4])
        self.assertEqual(11, cave_rooms.extra_rows(cave), 'rows over the 23 of one screen')

    def test_its_ceiling_steps_down_over_the_climb_and_nowhere_else(self):
        path = next(p for p in tmx.level_maps('forest-2') if p.name == 'forest-burrow-cave.tmx')
        text = path.read_text(encoding='utf-8')
        cave = cave_rooms.caves(text)[0]
        profile = cave_rooms.ceiling_profile(text, cave)
        self.assertEqual({48, 128}, set(profile))
        self.assertEqual([480, 720], [profile.index(128), len(profile) - profile[::-1].index(128)], 'the step lies over x 480-720')

    def test_a_cave_of_one_screen_has_no_extra_rows(self):
        for level in ('forest-1', 'forest-3', 'forest-4'):
            for name, cave in self.caves_of(level).items():
                self.assertEqual(0, cave_rooms.extra_rows(cave), name)


class OpenPitsTest(unittest.TestCase):
    """Every pit of every cave (D297): the columns with no solid from the floor down, read off the collisions and not typed."""

    def test_a_pit_is_open_and_nothing_stands_over_it(self):
        pits = {}
        for path in tmx.map_files():
            text = path.read_text(encoding='utf-8')
            if not cave_rooms.caves(text):
                continue
            first, solid = cave_first_gid(ET.fromstring(text)), game.solid_cells(text)
            mounds = mound_ids(cave_rooms.look_of(text))
            play, rock, decor = (layer_of(text, name) for name in ('Background', 'cave-rock', 'floor-decor'))
            floor = min(r for r, c in solid if r > CEILING_ROWS and c == 1)
            for c in range(len(play[0])):
                if any((r, c) in solid for r in range(floor, len(play))):
                    continue
                pits[path.stem] = pits.get(path.stem, 0) + 1
                with self.subTest(room=path.stem, column=c):
                    self.assertEqual([], [r for r in range(floor, len(play)) if play[r][c]], 'ground drawn in the pit')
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



class EveryCaveHasItsOwnWallTest(unittest.TestCase):
    """#997: no two caves share one back wall, and a new cave comes with its own look."""
    ROOMS = [path for path in tmx.map_files() if cave_rooms.caves(path.read_text(encoding='utf-8'))]   # stone caves and burrows

    def test_no_two_caves_draw_their_wall_from_one_tileset(self):
        sources = {}
        for path in self.ROOMS:
            source = next(t.get('source') for t in ET.fromstring(path.read_text(encoding='utf-8')).findall('tileset') if t.get('source').rsplit('/', 1)[-1].startswith(WALL_SHEETS))
            sources.setdefault(source, []).append(path.stem)
        shared = {source: rooms for source, rooms in sources.items() if len(rooms) > 1}
        self.assertEqual({}, shared, 'two caves draw one wall')

    def test_every_cave_but_the_guards_has_a_look_of_its_own_and_its_map_uses_it(self):
        for path in self.ROOMS:
            name = path.stem
            look = cave_rooms.look_of(path.read_text(encoding='utf-8'))
            if name == 'forest-1-guard-cave':
                self.assertEqual('forest/cave', look.tileset, 'the guard cave keeps the shared rock as the reference')
                continue
            self.assertNotIn(look.tileset, ('forest/cave', 'forest/den'), f'{name} has no wall of its own: type it in cave_rooms.WALLS or DEN_WALLS')
            self.assertIn(f"parallax/{look.tileset.replace('/', '-')}.tsx", path.read_text(encoding='utf-8'), f'{name}: its map must use its tileset')

    def test_no_two_caves_have_the_same_back_wall_colours(self):
        walls = {}
        for path in self.ROOMS:
            look = cave_rooms.look_of(path.read_text(encoding='utf-8'))
            _, colors, _ = sprites.parse(sprites.DIR.parent / f'{look.tileset}.grid')
            walls.setdefault(tuple(colors[c] for c in 'aijnqs'), []).append(path.stem)
        self.assertEqual([], [rooms for rooms in walls.values() if len(rooms) > 1])


class AnchoredMotifTest(unittest.TestCase):
    def test_a_trunk_and_a_cleft_stand_on_the_floor(self):
        # #997: whatever the roof's depth, the foot ends on the floor row and every part joins the one above
        for room, wall in (('forest-copse-den', 'copse'), ('forest-scar-den', 'scar')):
            look = cave_rooms.stone_look(room)
            for floor in (17, 18, 19, 20):
                placed = cave_rooms.anchored(room, 80, set(), floor, look)
                feet = [(c, r) for name, c, r in placed if name == f'{wall}-foot']
                self.assertTrue(feet)
                self.assertTrue(all(r + look.faces[f'{wall}-foot'][1] == floor for _, r in feet))
                rows = [r for name, _, r in placed[:placed.index((f'{wall}-foot', *feet[0])) + 1]]
                heights = [look.faces[name][1] for name, _, _ in placed[:len(rows)]]
                self.assertEqual([r + h for r, h in zip(rows, heights)][:-1], rows[1:])


class FlippedPieceTest(unittest.TestCase):
    def test_a_flipped_piece_is_its_source_upside_down(self):
        rows = ['a' * 16] + ['.' * 16] * 15
        _, _, pieces = sprites.parse_text('\n'.join(['tile 16', 'color a 000000', 'piece up 1 1', *rows, 'flip down up']), 'x')
        self.assertEqual(rows[::-1], pieces[1][4])


if __name__ == '__main__':
    unittest.main()
