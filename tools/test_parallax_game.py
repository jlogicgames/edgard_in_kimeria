"""Unit tests of tools/parallax_game.py and of both check modes of tools/parallax_mock.py, game maps and sketches (#236)."""
import contextlib
import importlib.util
import io
import itertools
import math
import re
import subprocess
import sys
import tempfile
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path
from unittest import mock
import numpy
from PIL import Image
import cave_rooms
import check_contrast
import floor_decor
import parallax_game as game
import parallax_mock as pm
import parallax_sprites as sprites
import terrain_sprites
import tmx


def canonical(rows):
    """The rows with every face and soil variant shown as the ground piece's own tile (D114): the variants are looks, not shapes."""
    base = {gid: 43 for gid in game.BODY_VARIANTS}
    base.update({game.FACES[0][1]: game.FACES[0][0], game.FACES[1][1]: game.FACES[1][0]})
    return [[base.get(v, v) for v in row] for row in rows]


def silent(*_):
    """The checks print their verdict; a test that expects a failure must not leave a FAIL line in the build log."""


class InstalledMapTest(unittest.TestCase):
    def test_the_installed_layers_are_what_the_installer_writes(self):
        for path in tmx.map_files():
            with self.subTest(map=path.stem):
                self.assertEqual(path.read_text(encoding='utf-8'), game.installed(path), 'run python3 tools/parallax_game.py: the map differs from the sketch pieces')

    def test_every_hanging_root_is_drawn_over_its_collision(self):
        """#727: a solid column over open air is a root from the room top to its foot, with its upper roots in `play-above`; one that hangs
        from a soil overhang (#1009) starts under it, its upper roots entering the soil."""
        for room, column, top, rows_down in (('forest-1-escalators', 30, 0, 14), ('forest-1-lever', 23, 0, 16), ('forest-1-climb', 10, 2, 10)):
            path = tmx.room_file(room)
            text = path.read_text(encoding='utf-8')
            _, rows = game.background_rows(text)
            scene = pm.GameScene(path, room)
            c, height = scene.x // pm.TILE + column, top + rows_down
            above = [int(v) for v in ET.fromstring(text).find("layer[@name='play-above']/data").text.replace('\n', '').split(',')]
            with self.subTest(room=room):
                self.assertIn((c, top, rows_down), game.hanging_roots(text))
                for r, crown in enumerate(game.ROOT_CROWN):
                    self.assertEqual(list(crown), rows[top + r][c - 1:c + 2])
                if top:
                    self.assertTrue(all(rows[r][c] for r in range(top)), 'the overhang is drawn over the root')
                    self.assertEqual(rows[0][c - 1:c + 2], above[c - 1:c + 2], 'the overhang\'s soil goes on over the room top, never the root\'s body')
                else:
                    self.assertEqual([pm.ROOT_ABOVE[gid] for gid in game.ROOT_CROWN[0]], above[c - 1:c + 2])
                body = set(game.ROOT_BODY) | set(game.ROOT_JOINT.values())
                self.assertTrue(all(rows[r][c] in body for r in range(top + len(game.ROOT_CROWN), height - 1)))
                self.assertEqual(game.ROOT_FOOT, rows[height - 1][c])
                self.assertEqual(0, rows[height][c], 'nothing hangs below the collision')
        self.assertEqual(3, sum(len(game.hanging_roots(path.read_text(encoding='utf-8'))) for path in tmx.map_files()), 'a new root joins this test')

    def test_a_root_that_would_break_its_twist_is_refused(self):
        rows = [[0] * 3 for _ in range(16)]
        for height in (2, 11):
            with self.subTest(height=height), self.assertRaises(ValueError):
                game.lay_roots(rows, [(1, 0, height)])

    def test_every_room_of_every_forest_map_has_a_foreground_unless_it_is_a_cave(self):
        for path in tmx.map_files():
            text = path.read_text(encoding='utf-8')
            root = ET.fromstring(text)
            rooms = {o.get('name') for o in root.iter('object') if o.get('type') in ('Room', 'SideRoom')}   # a side room is a room for the scenery (D205)
            caves = {cave[0] for cave in cave_rooms.caves(text)}   # a cave has no leaf, so no foreground (#873)
            groups = {g.get('name') for g in root.findall('objectgroup') if g.get('name').startswith('foreground')}
            self.assertEqual({prefix + room for room in rooms - caves for prefix in ('foreground-', pm.NEAR_PREFIX)}, groups, path.name)

    def test_the_installer_lays_a_room_map_again_and_keeps_what_is_right(self):
        """#977: A wrong tile is replaced, a valid variant stays, the foreground and the floor decor are the room's own."""
        text, cave = (tmx.room_file(room).read_text(encoding='utf-8') for room in ('forest-1-traps', 'forest-1-guard-cave'))
        self.assertEqual(text, game.build_room(text))
        self.assertEqual(cave, game.build_room(cave))
        match, rows = game.background_rows(text)

        def with_tile(row, column, gid):
            changed = [list(r) for r in rows]
            changed[row][column] = gid
            return text[:match.start(2)] + pm.csv(changed) + '\n' + text[match.end(2):]
        body = next((r, c) for r in range(1, len(rows) - 2) for c in range(1, len(rows[0]) - 1) if rows[r][c] in game.BODY_VARIANTS)
        self.assertEqual(text, game.build_room(with_tile(*body, game.FACES[0][0])).replace(pm.csv(game.background_rows(game.build_room(with_tile(*body, game.FACES[0][0])))[1]), pm.csv(rows)),
                         'only the play layer changes')
        self.assertIn(game.background_rows(game.build_room(with_tile(*body, game.FACES[0][0])))[1][body[0]][body[1]], game.BODY_VARIANTS)
        other = next(v for v in game.BODY_VARIANTS if v not in (rows[body[0]][body[1]], rows[body[0]][body[1] - 1], rows[body[0] - 1][body[1]],
                                                               rows[body[0]][body[1] + 1], rows[body[0] + 1][body[1]]))
        self.assertEqual(with_tile(*body, other), game.build_room(with_tile(*body, other)), 'a valid variant stays')
        bare = re.sub(r'(<layer [^>]*name="floor-decor".*?<data encoding="csv">\s*)(.*?)(</data>)', lambda m: m[1] + re.sub(r'\d+', '0', m[2]) + m[3], text, flags=re.S)
        self.assertEqual(bare, game.build_room(bare), 'the floor decor is laid only when asked for')
        self.assertTrue(any(v for row in game.layer_rows(game.build_room(bare, floor=True), 'floor-decor')[1] for v in row))

    def test_floor_decor_laid_anew_stays_in_the_decor_tier(self):
        """#977: by its rule alone the walk lays twigs in the gorge that leave the tier; the installer tries the next piece there (D281)."""
        path = tmx.room_file('forest-gorge')
        text = path.read_text(encoding='utf-8')

        def refused(text):
            return check_contrast.floor_out_of_tier(path.stem, tmx.parse(text, path.parent))
        rows = game.background_rows(text)[1]
        sizes = {name: (spot[2], spot[3]) for name, spot in pm.sprites.layout('forest/floor')[0].items()}
        ruled = {(piece, c * pm.TILE, r * pm.TILE) for piece, c, r in floor_decor.places(text, rows, sizes)}
        laid = game.build_room(text, floor=True)
        placed = check_contrast.floor_placements(tmx.parse(laid, path.parent))
        self.assertTrue(ruled - placed, 'the rule alone lays what the gate refuses')
        self.assertTrue(placed)
        self.assertEqual(set(), refused(laid))

    def test_retile_closes_the_seam_where_two_floors_meet(self):
        rows = [[43, 0, 0, 43], [43, 0, 0, 43], [23, 24, 22, 23], [43, 44, 42, 43]]
        self.assertEqual([[44, 0, 0, 42], [44, 0, 0, 42], [game.INNER_UR, 23, 23, game.INNER_UL], [43, 43, 43, 43]],
                         canonical(game.retile(rows)), "the map edge counts as soil; the floor under a wall is its foot (D114)")
        self.assertEqual(game.retile(rows), game.retile(game.retile(rows)), 'idempotent')
        pit = [[23, 24, 0, 22, 23]]
        self.assertEqual(pit, game.retile(pit), 'a real edge at a pit stays')
        short = [[0, 0, 0], [0, 23, 0], [0, 43, 0]]
        self.assertEqual([[0, 0, 0], [0, game.PILLAR_TOP, 0], [0, game.PILLAR_BODY, 0]], game.retile(short),
                         "a short wall's top is the lit walk edge (a one-tile pillar: both faces, D114)")

    def test_scenery_never_carries_the_walk_edge(self):
        """D112: the lit lip means "stand here": a drawn cell with no collision shows the soil body or the back rock."""
        rows = [[33, 34, 35, 0, 22, 23, 23], [53, 54, 55, 0, 42, 43, 43]]   # the ground goes on past the map's edge
        self.assertEqual([[82, 83, 84, 0, 42, 43, 43], [85, 86, 87, 0, 42, 43, 43]], canonical(game.retile(rows, frozenset({(9, 9)}))))
        solid = frozenset((r, c) for r in range(2) for c in range(7))
        self.assertEqual([[33, 34, 35, 0, 22, 23, 23], [53, 54, 55, 0, 42, 43, 43]], canonical(game.retile(rows, solid)), 'solid ground keeps its lip')

    def test_open_earth_takes_the_grass(self):
        """D295: solid earth with air above it is a top, whatever tile was painted; scenery, rock, a cave and what lies under a solid are not."""
        def all_solid(rows):
            return frozenset((r, c) for r, row in enumerate(rows) for c, gid in enumerate(row) if gid)
        step = [[0] * 6, [0, 15, 44, 0, 29, 0], [43, 9, 5, 12, 43, 9], [43] * 6]
        out = game.retile(step, all_solid(step))
        self.assertEqual([[0, 22, 24, 0, 25, 0], [23, game.INNER_UL, game.INNER_UR, 23, game.INNER_ULR, 23]], out[1:3], 'edges, inner corners, a pillar')
        self.assertEqual(out, game.retile(out, all_solid(out)), 'idempotent')
        self.assertNotIn(23, sum(game.retile(step, frozenset({(9, 9)})), []), 'earth nobody can stand on stays bare (D112)')
        self.assertFalse(set(game.GROUND[0]) & set(sum(game.retile(step, all_solid(step), bare=frozenset(range(6))), [])), 'a cave has no grass (D209)')
        trunk = [[0, 0, 0], [0, game.ROOT_BODY[0], 0], [43, 43, 43]]
        self.assertEqual(trunk[1], game.retile(trunk, all_solid(trunk))[1], 'wood stays wood')
        under = [[0, 0, 0, 0], [0, 26, 28, 0], [0, 15, 16, 0], [43, 43, 43, 43]]
        self.assertEqual(under[1:3], [[0, 26, 28, 0], [{42: 15, 44: 16}.get(v, v) for v in game.retile(under, all_solid(under))[2]]], 'no second grass under a slab')
        top = [[43, 0, 0], [43, 0, 0], [43, 43, 43]]
        self.assertNotIn(game.retile(top, all_solid(top))[0][0], game.GROUND[0], 'a wall goes on over the room top')

    def test_one_run_settles_what_a_hand_painted(self):
        """Review of #1094: a bridge over a gap of one tile, rock painted in mid-room, a hollow in soil of tile 43 only: the second run changes nothing."""
        def laid(rows, **cave):
            solid = frozenset((r, c) for r, row in enumerate(rows) for c, gid in enumerate(row) if gid)
            out = game.retile(rows, solid, **cave)
            self.assertEqual(out, game.retile(out, solid, **cave), 'settled')
            return out
        bridge = [[0] * 5, [43] * 5, [43, 43, 0, 43, 43], [43] * 5]
        self.assertEqual([23] * 5, laid(bridge)[1])
        for gid in (10, 6):
            step = [[0] * 4, [0, gid, gid, 0], [43] * 4]
            with self.subTest(gid=gid):
                self.assertEqual([0, 22, 24, 0], laid(step)[1])
                self.assertTrue(set(laid(step, bare=frozenset(range(4)))[1][1:3]) <= set(game.CAVE_LIP), 'in a cave the lip')
        wall = [[0] * 4, [10, 0, 0, 6], [43] * 4]
        self.assertFalse(set(game.GROUND[0]) & {laid(wall, edges={0: 1, 3: -1})[1][c] for c in (0, 3)}, 'an end wall is rock, not earth')
        hollow = [[0] * 4, [43, 0, 0, 43], [43] * 4]
        self.assertEqual([23, 23], laid(hollow)[2][1:3], 'light soil beside it: the usual top, 27 only between dark buried soil')

    def test_every_open_top_of_a_cave_takes_the_stone_lip(self):
        """D296: painted as soil or as stone, a solid with air above it wears the lip, and all under it is bare stone; the end wall goes on as rock under a ledge."""
        rows = [[0] * 6, [43, 0, 0, 0, 0, 43], [43, 43, 43, 0, 29, 43], [43, 0, 0, 0, 43, 43], [43, 89, 88, 98, 43, 43], [72] * 6]
        solid = frozenset((r, c) for r, row in enumerate(rows) for c, gid in enumerate(row) if gid)
        cave = {'edges': {0: 1, 5: -1}, 'bare': frozenset(range(6))}
        out = game.retile(rows, solid, **cave)
        lip, stone = set(game.CAVE_LIP), set(game.CAVE_STONE)
        self.assertTrue({out[2][1], out[2][2], out[2][4], out[4][1], out[4][2], out[4][3]} <= lip, 'a ledge, a pillar, the floor')
        self.assertTrue({out[2][0], out[3][4], out[4][0], out[4][4], *out[5]} <= stone, 'a joint, a pillar, what lies under them')
        self.assertIn(out[3][0], game.CAVE_FOOT, 'the wall is rock again under the ledge, down to its foot')
        self.assertEqual(out, game.retile(out, solid, **cave), 'idempotent')
        self.assertIn(game.retile(rows, solid - {(2, 2)}, **cave)[2][2], stone, 'where nobody can stand there is no lip')

    def test_no_ground_is_drawn_behind_a_spiders_thread(self):
        """D299: the silk is the drop's warning and as pale as the lip. The ledges end inside a tile and are drawn by layers beside the columns, so the silk hangs in open air."""
        text = tmx.room_file('forest-combs-cave').read_text(encoding='utf-8')
        row = game.background_rows(text)[1][15]
        self.assertEqual([0, 0, 0], [row[c] for c in (17, 40, 61)])
        self.assertEqual(3, sum(f'name="{name}"' in text for name in ('play-aside-12', 'play-half', 'play-aside-3')))

    def test_a_layer_beside_the_columns_is_ground_for_its_neighbours_and_is_not_drawn_twice(self):
        """D299: what `aside_cells` finds is empty in the Background, stays empty there, and the tile next to it gets no open face."""
        text = tmx.room_file('forest-pale').read_text(encoding='utf-8')
        aside, rows = game.aside_cells(text), game.background_rows(text)[1]
        self.assertTrue(aside)
        self.assertFalse([cell for cell in aside if rows[cell[0]][cell[1]]])
        block = [[0, 0, 0, 0], [0, 22, 23, 24], [0, 42, 43, 44], [23, 23, 23, 23]]
        solid = frozenset((r, c) for r in (1, 2) for c in (1, 2, 3))
        plain, beside = game.retile(block, solid), game.retile(block, solid, aside=frozenset({(1, 0), (2, 0)}))
        self.assertIn(plain[2][1], game.FACES[0])
        self.assertNotIn(beside[2][1], game.FACES[0])
        self.assertEqual([0, 0], [beside[1][0], beside[2][0]])

    def test_a_ledge_one_tile_high_is_the_slab_and_a_hollow_keeps_its_dark_soil(self):
        ledge = [[0] * 5, [0, 62, 63, 64, 0], [0] * 5]
        cells = frozenset((1, c) for c in range(1, 4))
        self.assertEqual([0, *game.SLAB, 0], game.retile(ledge, cells)[1])
        beside = [[43, 0, 0, 0], [43, 63, 64, 0], [43, 0, 0, 0]]
        solid = frozenset({(0, 0), (1, 0), (2, 0), (1, 1), (1, 2)})
        self.assertEqual([27, 28], game.retile(beside, solid)[1][1:3], 'beside a wall the slab has no corner')
        for floor in ([72, 72], [23, 23], [27, 27]):
            hollow = [[43, 0, 0, 43], [72, *floor, 72]]
            solid = frozenset((r, c) for r in range(2) for c in range(4) if hollow[r][c])
            with self.subTest(floor=floor):
                self.assertEqual([72, 27, 27, 72], game.retile(hollow, solid)[1])

    def test_a_top_runs_into_the_slab_beside_it(self):
        """#1271: a cap over a burrow grows out of its mound: the last top over the ground has no end against the slab piece, on either side."""
        for rows, drawn in (([[0, 0, 0, 0, 0], [0, 43, 43, 43, 0], [43, 43, 0, 0, 0]], [0, 22, 27, 28, 0]),
                            ([[0, 0, 0, 0, 0], [0, 43, 43, 43, 0], [0, 0, 0, 43, 43]], [0, 26, 27, 24, 0])):
            solid = frozenset((r, c) for r in range(3) for c in range(5) if rows[r][c])
            with self.subTest(rows=rows):
                out = game.retile(rows, solid)
                self.assertEqual(drawn, out[1])
                self.assertEqual(out, game.retile(out, solid), 'idempotent')
        apart = [[0] * 7, [23, 24, 26, 28, 0, 0, 0], [43, 44, 0, 0, 0, 0, 0]]
        solid = frozenset((r, c) for r in range(3) for c in range(7) if apart[r][c])
        self.assertEqual(apart[1], game.retile(apart, solid)[1], 'a slab that shows its end to the floor stays apart (forest-pale)')

    def test_only_a_slab_set_into_a_floor_becomes_floor(self):
        self.assertEqual([[23, 23, 23]], game.retile([[23, 27, 23]]))
        slab = [[26, 27, 28, 27], [43, 43, 43, 0]]
        self.assertEqual(slab[0], game.retile(slab)[0], 'a slab lip over a block keeps its caps (forest-1, row 13)')

    def test_a_block_with_air_below_gets_the_underside(self):
        """D114: a raised block's lowest row is the underside (soil darkening to a lip over a dark underside), its corners included."""
        block = [[0, 0, 0, 0, 0], [0, 22, 23, 24, 0], [0, 42, 43, 44, 0], [0, 42, 43, 44, 0], [0, 0, 0, 0, 0], [23, 23, 23, 23, 23]]
        out = game.retile(block)
        self.assertEqual([0, 62, 63, 64, 0], out[3], 'air below: the underside row')
        self.assertEqual([0, 22, 23, 24, 0], out[1], 'the top keeps its lit walk edge and its caps')
        self.assertEqual([0, 42, 43, 44, 0], canonical(out)[2], 'ground below: the faces and the body')
        self.assertEqual([23] * 5, out[5], 'the floor under the gap keeps its top')

    def test_a_left_edge_gets_the_left_face_and_a_right_edge_the_lit_face(self):
        """D114: the moon is up and to the right: air on a cell's left shows the shadow face, on its right the lit face."""
        wall = [[0, 43, 43, 43, 0] for _ in range(8)] + [[43] * 5]
        out = game.retile(wall)
        for r in range(8):
            self.assertIn(out[r][1], game.FACES[0], f'row {r}: the left face')
            self.assertIn(out[r][3], game.FACES[1], f'row {r}: the right face')
            self.assertIn(out[r][2], game.BODY_VARIANTS, f'row {r}: the soil body between them')
        self.assertEqual({2}, {len({row[1] for row in out[:8]}), len({row[3] for row in out[:8]})}, 'both face variants are used')

    def test_a_wall_foot_carries_the_inner_corner_and_never_the_walk_edge(self):
        """D114: where a wall stands on a floor the walk edge ends at the wall; the cell under the wall is soil with moss in the corner."""
        rows = [[0, 0, 43, 43, 0, 0], [0, 0, 43, 43, 0, 0], [23, 23, 23, 23, 23, 23], [43] * 6]
        out = game.retile(rows)
        self.assertEqual([23, 23, game.INNER_UL, game.INNER_UR, 23, 23], out[2])
        self.assertEqual([0, 0, 15, 16, 0, 0], [{42: 15, 44: 16}.get(v, v) for v in canonical(out)[1]], 'the wall shows both faces')
        lone = [[0, 43, 0], [23, 23, 23], [43, 43, 43]]
        self.assertEqual([23, game.INNER_ULR, 23], game.retile(lone)[1], 'a one-tile column: moss on both sides')

    def test_the_new_tiles_never_carry_the_walk_edge(self):
        """The pale line (the Forest's straw `e1cfa5`, the Swamp's `c1d293`, #781) means "stand here" (D112): only a top (its caps and the pillar's) may show it."""
        columns, tile = game.SHEET_COLUMNS, pm.TILE
        tops = set(game.GROUND[0]) | {game.PILLAR_TOP}
        for world in terrain_sprites.WORLDS:
            sheet = terrain_sprites.sheet(world)
            walk_edge = terrain_sprites.parse(terrain_sprites.TERRAIN / world / 'terrain.grid')[1]['S']
            swamp = world == 'swamp'
            for gid in [g for g, kind in game.KIND.items() if kind] + list(tops) + (sorted(game.SWAMP_PLAIN) if swamp else []):
                x, y = (gid - 1) % columns * tile, (gid - 1) // columns * tile
                straw = sum(1 for p in sheet.crop((x, y, x + tile, y + tile)).getdata() if p[3] and p[:3] == walk_edge[:3])
                with self.subTest(world=world, gid=gid):
                    self.assertEqual(gid in tops or swamp and gid in game.SWAMP_TOPS, straw > 0)

    def test_variants_break_the_repeat_and_are_fixed_by_place(self):
        field = [[43] * 24 for _ in range(10)]
        out = game.retile(field)
        self.assertEqual(set(game.BODY_VARIANTS), {v for row in out for v in row}, 'every soil body is used')
        runs = max(sum(1 for _ in g) for row in out for _, g in itertools.groupby(row))
        self.assertEqual(1, runs, 'no two alike side by side')
        self.assertFalse(any(out[r][c] == out[r + 1][c] for r in range(9) for c in range(24)), 'nor one above the other')
        self.assertEqual(out, game.retile(out), 'a reinstall picks the same tiles')
        others = [[game.BODY_VARIANTS[(r + c) % 4] for c in range(24)] for r in range(10)]
        self.assertEqual(others, game.retile(others), 'variants that are right already stay')

    def test_the_swamps_moss_and_peat_run_across_the_tiles_and_come_back(self):
        """#781: `swamp_rows` lays the Swamp's moss strips and its peat bank by the cell's place; a root starts at the moss and ends; a reinstall changes nothing."""
        out = game.swamp_rows(game.retile([[0] * 60] + [[23] * 60] + [[43] * 60 for _ in range(8)]))
        on, end = game.SWAMP_ROOT_ON, game.SWAMP_ROOT_END
        self.assertEqual({gid for strip in game.SWAMP_MOSS for gid in strip}, set(out[1]), 'both strips are used')
        for r, row in enumerate(out[2:], 2):
            for c, gid in enumerate(row):
                self.assertIn(gid, [bank[r % 3][c % 4] for bank in (game.SWAMP_PEAT,) + game.SWAMP_DETAILS] + [on[r % 3], end[r % 3]], f'the peat of row {r}, column {c}')
                self.assertEqual(gid in on + end, out[r - 1][c] in on + (game.SWAMP_MOSS[0][game.SWAMP_ROOT_COLUMN],), f'a root at row {r}, column {c}')
        self.assertFalse(set(on) & set(out[-1]), 'no root is cut by the map')
        self.assertLessEqual({gid for bank in game.SWAMP_DETAILS for row in bank for gid in row}, {gid for row in out for gid in row}, 'every detail is used')
        roots = [''.join('+' if row[c] in on else '.' if row[c] in end else ' ' for row in out).split() for c in range(60)]
        self.assertEqual({1, 2, game.SWAMP_ROOT_TILES}, {len(root) for column in roots for root in column}, 'the length of a root')
        wall = [[0] * 60] + [[0] * 20 + [43] * 12 + [0] * 28 for _ in range(3)] + [[23] * 60] + [[43] * 60 for _ in range(4)]
        out = game.swamp_rows(game.retile(wall))
        self.assertEqual(out, game.swamp_rows(game.retile(game.swamp_plain(out))), 'a reinstall picks the same tiles')

    def test_a_swamp_wall_is_the_floors_peat(self):
        """#781: an end wall and a high step wear the wall tiles, a pit's bank its faces; a wall ends in moss on a floor and on a ledge; no Forest rock, whose ids the wall takes."""
        height, last, foot = 40, 29, game.ROCK_FOOT
        rows = [[43] + [0] * (last - 1) + [43] for _ in range(height)]
        for top, bottom, left, right in ((10, 12, 1, 5), (20, 36, 12, 18), (36, height, 1, 22), (36, height, 25, last)):   # a ledge, a high step, the floor and a pit in it
            for r in range(top, bottom):
                rows[r][left:right] = [43] * (right - left)
        solid, edges = frozenset((r, c) for r, row in enumerate(rows) for c, gid in enumerate(row) if gid), {0: 1, last: -1}
        out = game.swamp_rows(game.retile(rows, solid, edges))
        for column, side, spans in ((0, 0, ((0, 9), (12, 35))), (17, 0, ((21, 35),)), (12, 1, ((21, 35),)), (last, 1, ((0, 35),))):
            for start, end in spans:
                with self.subTest(column=column, start=start):
                    self.assertEqual([game.swamp_wall(r, column, side) for r in range(start, end)], [out[r][column] for r in range(start, end)])
                    self.assertEqual(foot[side], out[end][column], 'the foot')
        for column, side in ((21, 1), (25, 0)):   # FACES: left, right
            self.assertLessEqual({out[r][column] for r in range(37, height)}, set(game.FACES[side]), 'the bank of a pit')
        self.assertEqual({gid for wall in game.SWAMP_WALL for gid in wall}, {row[c] for row in out for c in (0, last)} & {gid for wall in game.SWAMP_WALL for gid in wall}, 'every wall tile is used')
        for order in game.SWAMP_ORDERS:   # the folds that cross a joint
            self.assertEqual((0, 5, 2), (order[0], order[-1], order[order.index(1) + 1]))
        self.assertEqual(out, game.swamp_rows(game.retile(game.swamp_plain(out), solid, edges)), 'a reinstall picks the same tiles')
        above = game.swamp_above([[2] * (last + 1)], out)[0]
        self.assertEqual([game.SWAMP_WALL[0][5], game.SWAMP_WALL[1][5]], [above[0], above[last]], 'the wall goes on over the room')

    def test_retile_never_changes_which_cells_are_drawn(self):
        for path in tmx.map_files():
            text = path.read_text(encoding='utf-8')
            _, rows = game.background_rows(text)
            out = game.retile(rows, game.solid_cells(text))
            with self.subTest(map=path.stem):
                self.assertEqual([[bool(v) for v in row] for row in rows], [[bool(v) for v in row] for row in out])

    def test_a_narrow_room_has_the_one_centred_camera(self):
        scene = next(s for s in pm.game_scenes() if s.room == 'forest-boss')
        self.assertEqual([(448 - pm.VIEW[0]) // 2], list(scene.cameras))
        self.assertEqual(scene.cameras[0], pm.hero_camera(scene, 100))

    def test_a_foreground_group_named_after_no_room_is_a_message(self):
        path = tmx.room_file('forest-0-wall')
        text = path.read_text(encoding='utf-8')
        for prefix in ('foreground-', pm.NEAR_PREFIX):
            with self.subTest(prefix), tempfile.TemporaryDirectory() as folder:
                bad = Path(folder) / path.name
                bad.write_text(re.sub('name="foreground-forest-0-wall"', f'name="{prefix}forest-0-wal"', text), encoding='utf-8')
                with mock.patch.object(tmx, 'map_files', return_value=[bad]), self.assertRaisesRegex(SystemExit, f"'{prefix}forest-0-wal' is named after no room of its map"):
                    pm.game_scenes()

    def test_every_foreground_room_is_found_in_the_map(self):
        scenes = pm.game_scenes()
        rooms = [room for name in tmx.level_names() for room, _ in tmx.level(name)]
        caves = {cave[0] for path in tmx.map_files() for cave in cave_rooms.caves(path.read_text(encoding='utf-8'))}
        self.assertEqual(sorted(set(rooms) - caves), sorted(scene.room for scene in scenes))
        for scene in scenes:
            self.assertTrue(scene.game)
            self.assertEqual(scene.x, scene.origin)

    def test_rounding_is_half_up_as_javas_math_round(self):
        self.assertEqual([1, 0, 3, -1], [pm.jround(v) for v in (0.5, -0.5, 2.5, -1.5)])


class SwampBackdropTest(unittest.TestCase):
    """The Swamp's wood stands on one water (#781): what stands lower in the picture is nearer, so it is drawn later. The two fallen trunks were first drawn
    behind the giants they lie in front of."""
    FLAT = ('sky', 'moon', 'clouds-low', 'clouds-mid', 'clouds-high', 'shade', 'water', 'glimmer', 'ripples', 'mirror')

    def test_what_stands_nearer_is_drawn_over_what_stands_farther(self):
        root, sets, _ = pm.tile_images(game.ROOT / 'assets/tiles/swamp/backdrop.tmx')
        standing = []
        for layer in root.findall('layer'):
            if layer.get('name') in self.FLAT:
                continue
            foot = pm.render_layer(layer, sets).getbbox()[-1] + int(float(layer.get('offsety', 0)))
            standing.append((layer.get('name'), foot, float(layer.get('parallaxx'))))
        self.assertIn('fallen', [name for name, *_ in standing])
        for (back, far_foot, far_factor), (front, foot, factor) in itertools.pairwise(standing):
            self.assertLessEqual(far_foot, foot, f'{back} stands nearer than {front} and is drawn behind it')
            self.assertLessEqual(far_factor, factor, f'{back} moves faster than {front} and is drawn behind it')


class TwinTreesTest(unittest.TestCase):
    """The same tree never stands twice close together in the Swamp (D346)."""
    def setUp(self):
        self.scene = next(s for s in pm.game_scenes() if s.room == 'swamp-mire')

    def said(self, trees):
        lines = []
        with mock.patch.object(pm, 'standing_trees', return_value=trees):
            ok = pm.check_twins(self.scene, lambda *words: lines.append(' '.join(map(str, words))))
        return ok, lines

    def test_every_tree_of_the_rows_is_read_back(self):
        trees = pm.standing_trees(ET.parse(self.scene.backdrop).getroot())
        self.assertEqual({('swamp-mid', 12), ('swamp-far', 32)}, {(sheet, sum(t[0] == sheet for t in trees)) for sheet in pm.TWIN_MIN})

    def test_a_mirrored_piece_is_the_same_tree_and_another_of_its_master_is_not(self):
        trees = pm.swamp_trees()
        self.assertEqual(trees['crooked'], trees['crooked-r'])
        self.assertNotEqual(trees['snapped-a'], trees['snapped-b'])

    def test_two_rows_that_bring_one_tree_together_fail(self):
        """The author, 2026-12-31: the crooked tree stood in two rows side by side."""
        x = 0.4 * self.scene.backdrop_x + 200
        near = x - 0.1 * self.scene.backdrop_x + 100
        ok, lines = self.said([('swamp-mid', ('crooked.png', '1'), x, 128, 0.4, 1664), ('swamp-mid', ('crooked.png', '1'), near, 128, 0.3, 1664)])
        self.assertFalse(ok)
        self.assertIn('FAIL', lines[0])

    def test_two_different_trees_may_stand_together(self):
        x = 0.4 * self.scene.backdrop_x + 200
        self.assertTrue(self.said([('swamp-mid', (name, '1'), x, 128, 0.4, 1664) for name in ('crooked.png', 'giant.png')])[0])

    def test_two_masters_that_look_alike_are_one_tree(self):
        """The author, 2026-12-31, on the giants of swamp-mire and swamp-posts: the picture cuts their tops, so the eye cannot tell them apart."""
        x = 0.4 * self.scene.backdrop_x + 200
        for one, other in itertools.combinations(pm.LOOK_ALIKE['thick trunk'], pm.PAIR):
            ok, lines = self.said([('swamp-mid', (name, '1'), x, 256, 0.4, 1664) for name in (one, other)])
            self.assertFalse(ok, (one, other))
            self.assertIn('thick trunk', lines[0])

    def test_a_leaning_tree_is_measured_at_its_trunk(self):
        x, trunk = 0.4 * self.scene.backdrop_x + 400, pm.LOOK_ALIKE['thick trunk']['leaning.png']
        for apart, good in ((pm.TWIN_MIN['swamp-mid'] + 1, True), (pm.TWIN_MIN['swamp-mid'] - 1, False)):
            trees = [('swamp-mid', ('leaning.png', '1'), x, 320, 0.4, 1664), ('swamp-mid', ('giant.png', '1'), x + trunk - apart, 256, 0.4, 1664)]
            self.assertEqual(good, self.said(trees)[0], apart)


DIM_MOON = '#334731'   # the moon of 2026-12-31, in the tone of its sky


class SwampMoonTest(unittest.TestCase):
    """The Swamp's moon is found at a glance (D354). It was darkened to the sky's tone and hidden by the hills, and no check said so."""
    def setUp(self):
        self.scene = next(s for s in pm.game_scenes() if s.room == 'swamp-shore')
        self.layers = pm.Layers(self.scene)

    def said(self, layers):
        self.layers.layers, lines = layers, []
        with mock.patch.object(pm, 'Layers', return_value=self.layers):
            ok = pm.check_moon(self.scene, lines.append)
        return ok, lines[0]

    def moon(self, change):
        return [change(layer) if layer.element.get('name') == 'moon' else layer for layer in self.layers.layers]

    def test_the_moon_of_the_map_passes(self):
        self.assertTrue(self.said(self.layers.layers)[0])

    def test_a_moon_in_the_tone_of_the_sky_fails(self):
        def dim(layer):
            image = Image.new('RGBA', layer.image.size, DIM_MOON)
            image.putalpha(layer.image.getchannel('A'))
            return layer._replace(image=image)
        ok, line = self.said(self.moon(dim))
        self.assertFalse(ok)
        self.assertIn('0.59 of it open', line)

    def test_a_moon_behind_what_covers_it_fails(self):
        cover = next(layer for layer in self.layers.layers if layer.element.get('name') == 'sky')
        ok, line = self.said(self.layers.layers + [cover])
        self.assertFalse(ok)
        self.assertIn('0.00 of it open', line)

    def test_clouds_before_the_moon_fail(self):
        layers = self.moon(lambda layer: layer)
        layers.insert(1, layers.pop(next(i for i, layer in enumerate(layers) if layer.element.get('name') == 'moon')))   # before the clouds, as in the Forest
        self.assertFalse(self.said(layers)[0])

    def test_a_cloud_that_drifts_over_the_moon_later_fails(self):
        """A cloud left of the disc at first and over it half a loop later."""
        sky = next(layer for layer in self.layers.layers if layer.element.get('name') == 'sky')
        wrap = pm.VIEW[0] * pm.PAIR
        element = ET.fromstring('<layer name="cloud"><properties><property name="driftx" type="float" value="1"/></properties></layer>')
        image = Image.new('RGBA', (wrap, sky.image.height))
        image.paste('black', (0, 0, pm.MOON_AT[0] // pm.PAIR, image.height))
        layers = [*self.layers.layers, sky._replace(element=element, image=image, px=0.0, wrap=wrap)]
        with mock.patch.object(pm, 'MOON_TIMES', 1):
            self.assertTrue(self.said(layers)[0])
        ok, line = self.said(layers)
        self.assertFalse(ok)
        self.assertIn('0.00 of it open', line)

    def test_a_moon_elsewhere_fails(self):
        ok, line = self.said(self.moon(lambda layer: layer._replace(oy=layer.oy + pm.TILE)))
        self.assertFalse(ok)
        self.assertIn('middle at 480, 80', line)


class SwampMoonEdgeTest(unittest.TestCase):
    """The moon's edge of the Swamp's trees and boughs lies on what faces up and right, never on a slope of 45 degrees or steeper that faces left."""
    WOOD, LIT, EMPTY = '#', 'o', '.'

    @classmethod
    def setUpClass(cls):
        path = sprites.PARALLAX / 'swamp/trees/import_trees.py'
        spec = importlib.util.spec_from_file_location('import_trees', path)
        cls.trees = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(cls.trees)

    def check(self, *expected):
        """`expected` shows the lit wood as `o`; the tree before it is the same picture with plain wood. Its first row is never lit: the picture cuts the tree there."""
        rows = [[None if c == self.EMPTY else self.WOOD for c in row] for row in expected]
        lit = self.trees.moonlit(rows, self.LIT, self.LIT)
        self.assertEqual(list(expected), [''.join(c or self.EMPTY for c in row) for row in lit])

    def test_a_trunk_leaning_to_the_right_is_dark_on_its_left_and_lit_on_its_right(self):
        self.check('.........#####..',
                   '........#####o..',
                   '.......#####o...',
                   '.......#####o...',
                   '......#####o....',
                   '.....#####o.....',
                   '....#####o......',
                   '....#####o......',
                   '...#####o.......')

    def test_a_flat_top_and_an_upright_right_side_are_lit_and_the_left_side_is_not(self):
        self.check('......',
                   '.oooo.',
                   '.###o.',
                   '.###o.')

    def test_what_stands_up_to_four_steps_toward_the_moon_shades_an_edge(self):
        self.check('......##.',
                   '......#o.',
                   '......#o.',
                   '......#o.',
                   '......#o.',
                   'oo#####o.')


class SketchCheckTest(unittest.TestCase):
    def test_the_check_of_the_sketches_exits_0(self):
        """`--check` without `--game` reads mock.tmx and mock-calm.tmx against their rooms in the game map (#599)."""
        run = subprocess.run([sys.executable, pm.__file__, '--check'], capture_output=True, text=True, check=False)
        self.assertEqual(0, run.returncode, run.stdout + run.stderr)
        for scene in pm.SCENES.values():
            self.assertIn(f'{scene.mock.name} foreground: 0 covered objects', run.stdout)

    def test_the_terrain_sketch_is_mock_tmx_over_the_terrain_tileset(self):
        """mock-terrain.tmx is generated from mock.tmx and no check reads it, so a hand edit of one must reach the other."""
        self.assertEqual(pm.terrain_text(pm.MOCK.read_text(encoding='utf-8')), pm.TERRAIN_MOCK.read_text(encoding='utf-8'),
                         'run python3 tools/parallax_mock.py --terrain: mock-terrain.tmx differs from mock.tmx')


class PackedSheetTest(unittest.TestCase):
    MAX_TEXTURE = 2048   # the smallest texture side a phone browser is sure to take

    def test_the_foreground_is_one_sheet_with_a_sub_rectangle_per_piece(self):
        tsx = ET.parse(game.TILES / 'parallax/forest-fg.tsx').getroot()
        sources = {tile.find('image').get('source') for tile in tsx.findall('tile')}
        self.assertEqual({'../../images/parallax/forest-fg.png'}, sources)
        _, spots, image, _ = sprites.sheet('forest/fg')
        self.assertLessEqual(max(image.size), self.MAX_TEXTURE)
        for tile, (col, row, w, h) in zip(tsx.findall('tile'), spots.values()):
            self.assertEqual((col * pm.TILE, row * pm.TILE, w * pm.TILE, h * pm.TILE),
                             tuple(int(tile.get(k)) for k in ('x', 'y', 'width', 'height')))

    def test_fully_transparent_tiles_are_not_cells(self):
        blank = sprites.blank_ids('forest/far')
        self.assertTrue(blank)
        layer = pm.Layer((1, sprites.layout('forest/far')[0], blank), 8, 8)
        layer.strip(['ridge-a'], 0)
        used = {(gid - 1) for row in layer.rows for gid in row if gid}
        self.assertFalse(used & blank)


class GameCheckTest(unittest.TestCase):
    def test_the_negative_check_prints_nothing(self):
        scene = next(s for s in pm.game_scenes() if s.room == 'forest-1-mob')
        root, _, pieces = pm.tile_images(scene.mock)
        group = next(g for g in root.findall('objectgroup') if g.get('name') == 'foreground-forest-1-mob')
        noise = io.StringIO()
        with contextlib.redirect_stdout(noise):
            pm.check_layer(scene, group, pieces, silent)
        self.assertEqual('', noise.getvalue())

    def test_a_foreground_over_a_protected_object_fails_the_check(self):
        scene = next(s for s in pm.game_scenes() if s.room == 'forest-1-mob')
        root, _, pieces = pm.tile_images(scene.mock)
        group = next(g for g in root.findall('objectgroup') if g.get('name') == 'foreground-forest-1-mob')
        self.assertTrue(pm.check_layer(scene, group, pieces, silent))
        # the near canopy lowered over the red mob (room x 192) must be caught
        broken = pm.ET.fromstring(pm.ET.tostring(group))
        canopy = next(o for o in broken.findall('object') if o.get('name') == 'near-canopy')
        canopy.set('x', '150')
        canopy.set('y', '330')
        self.assertFalse(pm.check_layer(scene, broken, pieces, silent))

    def test_a_dens_pit_with_its_lips_and_its_return_box_are_protected_places(self):
        scene = next(s for s in pm.game_scenes() if s.room == 'forest-midges')
        places = pm.den_places(scene)
        # Literal numbers of forest-midges' map (DenPit x 1056 y 304 48x64; DenReturn x 1107 y 288): a lip of 16 px and a 48 px box are
        # pinned here by value, never against the constants under test.
        self.assertEqual(16, pm.DEN_LIP, 'the lip of a den pit')
        lipped = next(p for p in places if p[0].startswith('DenPit'))
        self.assertEqual((1040, 304, 1120, 368), lipped[1:], 'the pit with a lip of 16 px on each side, down to the room edge')
        box = next(p for p in places if p[0].startswith('DenReturn'))
        self.assertEqual((1107, 296, 1155, 321), box[1:], 'the return box: 48 px wide, the hero above the waist (40 px figure, 15 px waist)')
        names = [p[0] for p in pm.protected(scene)]
        self.assertTrue(any(n.startswith('DenPit') for n in names) and any(n.startswith('DenReturn') for n in names))

    def test_a_foreground_over_a_dens_pit_or_return_spot_fails_the_check(self):
        scene = next(s for s in pm.game_scenes() if s.room == 'forest-midges')
        root, _, pieces = pm.tile_images(scene.mock)
        groups = pm.room_groups(scene, root)
        group = next(g for g in groups if g.get('name') == 'foreground-forest-midges')
        others = [g for g in groups if g is not group]
        self.assertTrue(pm.check_layer(scene, [group] + others, pieces, silent), 'the shipped room clears its den')
        dens = [r for r in pm.protected(scene) if r[0].startswith('Den')]   # what the real check protects of the den, and nothing else
        self.assertEqual({'DenPit', 'DenReturn'}, {r[0].split(' ')[0] for r in dens}, 'protected() holds both places of the den')
        real = pm.protected
        try:
            for key in ('DenPit', 'DenReturn'):
                pm.protected = lambda scene, unique=False, key=key: [r for r in dens if r[0].startswith(key)]
                caught = []
                for reed_x in range(900, 2000, 20):   # the reeds are at factor 1.6: slide them along until one camera puts them over the den
                    broken = pm.ET.fromstring(pm.ET.tostring(group))
                    for o in broken.findall('object'):
                        if o.get('name') in ('rise-reeds', 'rise-reeds-foot'):
                            o.set('x', str(reed_x - (48 if o.get('name') == 'rise-reeds' else 80)))
                            o.set('y', '300' if o.get('name') == 'rise-reeds' else '330')
                    messages = []
                    if not pm.check_layer(scene, [broken] + others, pieces, lambda *a: messages.append(' '.join(map(str, a)))):
                        caught += [m for m in messages if ' covers ' in m]
                self.assertTrue(caught and all(key in m for m in caught), f'a reed over the {key} rectangle is caught by it alone: {caught[:3]}')
        finally:
            pm.protected = real

    @staticmethod
    def scene_groups(room):
        scene = next(s for s in pm.game_scenes() if s.room == room)
        root, _, pieces = pm.tile_images(scene.mock)
        return scene, pm.room_groups(scene, root), pieces

    @staticmethod
    def copy(groups):
        return [pm.ET.fromstring(pm.ET.tostring(g)) for g in groups]

    def test_a_giant_leaf_over_a_pit_or_a_room_without_one_fails_the_check(self):
        scene, groups, pieces = self.scene_groups('forest-0-traps')
        self.assertTrue(pm.check_giant(scene, groups, pieces, silent))
        pit_x, _ = pm.pits(scene)[0]
        # a floor clump slid over the pit, as the camera there carries it
        broken = self.copy(groups)
        leaf = next(o for o in broken[-1].findall('object') if o.get('name') == 'edge-giant-low-a')
        leaf.set('x', str(pit_x))
        leaf.set('y', '400')
        self.assertFalse(pm.check_giant(scene, broken, pieces, silent))
        self.assertFalse(pm.check_giant(scene, groups[:-1], pieces, silent), 'a room without its near group')

    def test_the_near_group_keeps_its_factor_its_pieces_and_its_place_in_the_draw_order(self):
        scene, groups, pieces = self.scene_groups('forest-0-traps')
        slow = self.copy(groups)
        slow[-1].set('parallaxx', str(pm.FG_FACTOR))
        self.assertFalse(pm.check_giant(scene, slow, pieces, silent))
        self.assertFalse(pm.check_giant(scene, groups[::-1], pieces, silent), 'drawn under the sharp pieces')
        mixed = self.copy(groups)
        mixed[0].append(mixed[-1].find('object'))
        self.assertFalse(pm.check_giant(scene, mixed, pieces, silent), 'a giant leaf among the sharp pieces')

    def test_a_giant_leaf_that_hides_a_sharp_piece_fails_the_check(self):
        scene, groups, pieces = self.scene_groups('forest-1-traps')   # one camera: both layers stand where they are authored
        self.assertTrue(pm.check_share(scene, groups, pieces, silent))
        clump = next(o for o in groups[0].findall('object') if o.get('name').startswith('clump-') and 0 <= int(o.get('x')) < 400)
        broken = self.copy(groups)
        leaf = next(o for o in broken[-1].findall('object') if o.get('name') == 'edge-giant-low-a')
        leaf.set('x', clump.get('x'))
        leaf.set('y', '400')
        self.assertFalse(pm.check_share(scene, broken, pieces, silent))
        hidden = {(s.piece, s.x): s.pooled for s in pm.hidden_shares(scene, broken, pieces)}
        self.assertGreater(hidden[clump.get('name'), int(clump.get('x'))], pm.SHARE_POOLED)

    def test_the_hero_cover_counts_both_layers_together(self):
        scene, groups, pieces = self.scene_groups('forest-1-traps')
        both = pm.hero_layers(scene, groups, pieces)
        x = pm.hero_route(scene)[0]
        for layer in both:
            self.assertLessEqual(pm.hero_cover(scene, [layer], x), pm.hero_cover(scene, both, x))
        solid = numpy.zeros_like(both[0][0])
        left, right = solid.copy(), solid.copy()
        column = x + pm.HERO_FIGURE_DX - pm.hero_camera(scene, x) + pm.FG_PAD
        floor = int(scene.floor)
        left[floor - pm.HERO_H:floor, column:column + 6] = True
        right[floor - pm.HERO_H:floor, column + 6:column + pm.HERO_FIGURE_W] = True
        split = [(left, 1.0, 0), (right, 1.0, 0)]
        self.assertEqual(1.0, pm.hero_cover(scene, split, x), 'two layers each hiding half hide the whole figure')


class FlyerAreaTest(unittest.TestCase):
    """Rule B (D108) keeps the foreground off everywhere a flyer goes, not only off the line it is authored on (#893)."""

    def test_a_room_excludes_its_flyers_along_their_routes_and_at_their_dive_ends(self):
        seen = set()
        for scene in pm.game_scenes():
            rects = {tuple(rect) for rect in pm.exclusions(scene)}
            for group in scene.root.findall("objectgroup[@name='SpawnPoints']"):
                offset_y = float(group.get('offsety', '0'))
                for obj in group.findall('object'):
                    x, y = float(obj.get('x')), float(obj.get('y')) + offset_y
                    props = {p.get('name'): p.get('value') for p in obj.findall('properties/property')}
                    if obj.get('type') == 'FlyingBeetle':
                        parts = pm.contrast.flying_beetle_parts(scene.root, x, y, props, pm.contrast.FLYING_STEP)
                    elif obj.get('type') == 'MosquitoSwarm':
                        parts = pm.contrast.swarm_parts(x, y, props, pm.contrast.SWARM_STEP)
                    else:
                        continue
                    for key, left, top, w, h in parts:
                        if 0 <= left - scene.x < scene.width:
                            self.assertIn((key, left - scene.x, top, left - scene.x + w, top + h), rects, scene.room)
                            seen.add(obj.get('type'))
        self.assertEqual(seen, {'FlyingBeetle', 'MosquitoSwarm'}, 'the shipped rooms have both')


class MiddleCheckTest(unittest.TestCase):
    """D153: `check_middle` passes the shipped rooms (validateParallax) and fails a room whose middle breaks a rule (not vacuous)."""

    @staticmethod
    def middle(room, drop=(), add=()):
        """(passed, report) of `check_middle` for `room` without the sharp pieces `drop` ((piece, x)) and with `add`
        ((piece, x, top y)) among them."""
        scene, groups, pieces = GameCheckTest.scene_groups(room)
        groups = GameCheckTest.copy(groups)
        for obj in list(groups[0].findall('object')):
            if (obj.get('name'), int(obj.get('x'))) in drop:
                groups[0].remove(obj)
        for obj in pm.placed_group(groups[0], scene.root, add).findall('object'):
            groups[0].append(obj)
        lines = []
        passed = pm.check_middle(scene, groups, pieces, lambda *parts: lines.append(' '.join(str(p) for p in parts)))
        return passed, '\n'.join(lines)

    def test_every_hanging_and_rising_piece_of_the_sheet_is_counted_or_set_aside(self):
        """A new variant must join a list, or the gate would not see it."""
        spots, boughs = sprites.layout('forest/fg')[0], sprites.layout('swamp/boughs')[0]   # the Swamp's boughs are cut by their top row and have no `-top` piece
        own = [n for n in spots if not n.endswith(('-top', '-foot')) and not n.startswith(pm.GIANT)]
        self.assertEqual({n for n in own if f'{n}-top' in spots} | set(boughs), set(pm.HANGING) | set(pm.SKETCH_ONLY))
        self.assertEqual({n for n in own if n.startswith('rise-')}, set(pm.RISING) | set(pm.RISING_UNASKED))

    def test_a_filled_room_passes(self):
        passed, report = self.middle('forest-1-spider')   # validateParallax holds every other room to the same check
        self.assertTrue(passed, report)

    def test_a_swamp_room_takes_low_clumps_and_a_tall_piece_in_its_corners_or_over_a_quiet_run(self):
        """D345: the fern covered half the screen."""
        passed, report = self.middle('swamp-mire')
        self.assertTrue(passed, report)
        width, span = 20 * pm.TILE, pm.fg_span(GameCheckTest.scene_groups('swamp-mire')[0])   # the fern's, and the foreground the room's cameras show
        for x, fits in ((125, False), (pm.CORNER - width, True), (pm.CORNER - width + 1, False), (span - pm.CORNER, True), (span - pm.CORNER - 1, False)):
            with self.subTest(x=x):
                passed, report = self.middle('swamp-mire', add=(('rise-fern', x, 112),))
                self.assertEqual(fits, passed, report)
                self.assertEqual(not fits, f'rise-fern at x {x} comes over 160 px into the view' in report)
        scene = GameCheckTest.scene_groups('swamp-mire')[0]
        events = pm.happenings(scene)
        self.assertIn((832, 896), events, 'a mire')
        original = pm.happenings
        self.addCleanup(setattr, pm, 'happenings', original)
        # the fern at x 600 is more than a corner of the view at cameras 76 to 474: behind it x 316 to 874, the hero's half of the view x 236 to 954
        for calm, fits in (((236, 954), True), ((237, 954), False), ((236, 953), False)):
            pm.happenings = lambda _, calm=calm: [(0, calm[0]), (calm[1], scene.width)]
            with self.subTest(calm=calm):
                self.assertEqual(fits, pm.over_a_quiet_run(scene, 600, width))
        pm.happenings = original
        passed, report = self.middle('swamp-mire', drop=(('clump-leaves', 697), ('clump-mixed', 244), ('clump-fern', 1150)))
        self.assertFalse(passed)
        self.assertIn('without a low rising piece (limit 480): clump-', report)

    def test_the_limits_are_those_of_the_decision(self):
        """D153: a changed limit is a changed decision, never a quiet way to make a room pass."""
        self.assertEqual((736, 320, 480, 96, 64, 0.3),
                         (pm.LONG_ROOM, pm.HANG_BARE_MAX, pm.RISE_BARE_MAX, pm.SKY_MIN, pm.FIT_CLEAR, pm.END_SEEN))

    def test_a_stretch_of_the_limit_passes_and_one_pixel_more_fails(self):
        for room, piece, x, edge, limit, top in (('forest-1-spider', 'near-sprig', 888, 788, pm.HANG_BARE_MAX, 0),
                                                 ('forest-0-traps', 'rise-reeds', 532, 264, pm.RISE_BARE_MAX, 130)):
            with self.subTest(room=room):
                passed, report = self.middle(room, drop=((piece, x),), add=((piece, edge + limit, top),))
                self.assertTrue(passed, report)
                passed, report = self.middle(room, drop=((piece, x),), add=((piece, edge + limit + 1, top),))
                self.assertFalse(passed)
                self.assertIn(f'{limit + 1} px from x {edge} without', report)

    def test_a_piece_keeps_clear_of_its_neighbours_and_may_overhang_only_an_end_of_the_span(self):
        for stretch, low, high in (((100, 400), 164, 308), ((0, 500), -89, 308), ((500, 400), 564, 861)):
            with self.subTest(stretch=stretch):
                xs = pm.candidate_xs(900, stretch, 128)
                self.assertEqual((low, high), (min(xs), max(xs)))
                self.assertLessEqual(abs(2 * xs[0] + 128 - 2 * stretch[0] - stretch[1]), 1, 'the most central x comes first')

    def test_a_stem_partly_out_of_view_at_a_room_end_is_asked_for(self):
        # forest-roost's own stem stands at x 1056, 128 px past the room's right end (928 px since #1004, D310; the 40 px hero, D168): the
        # check asks for a stem back at the room's end (its left stem, at x -244, was the fixture before the room grew: with the room's
        # new pieces its middle no longer needs it; forest-hollow's, at x -215, left its end when its lore-page plank came into that corner, #777, D199;
        # forest-ridge's, at x -231, stopped being needed when the room grew 360 px to the left for #975 and its middle came to hold other pieces)
        passed, report = self.middle('forest-roost', drop=(('rise-fern', 1056),))
        self.assertFalse(passed)
        self.assertIn('770 px from x 331 without a tall rising piece (limit 480): rise-fern fits at x 1001', report)

    def test_a_suggested_piece_passes_the_other_rules_and_each_of_them_can_refuse_it(self):
        scene, groups, pieces = GameCheckTest.scene_groups('forest-1-spider')
        groups = GameCheckTest.copy(groups)
        for obj in list(groups[0].findall('object')):
            if (obj.get('name'), int(obj.get('x'))) in (('vine-curtain', 500), ('near-sprig', 888)):
                groups[0].remove(obj)
        mask = pm.keep_clear(scene)
        found = pm.fitting_piece(scene, groups, pieces, pm.HANGING, (404, 904), mask, True)
        self.assertIsNotNone(found)
        piece, x, top = found
        width = pm.foreground_gids(scene.root)[1][piece][pm.SPOT_W] * pm.TILE
        only = {piece: (top,)}, (x - pm.FIT_CLEAR, width + 2 * pm.FIT_CLEAR)   # a stretch with room for that one x

        def fit():
            return pm.fitting_piece(scene, groups, pieces, *only, mask, True)

        self.assertEqual(found, fit())
        added = groups[:1] + [pm.placed_group(groups[0], scene.root, [found])] + groups[1:]
        self.assertTrue(pm.check_layer(scene, added, pieces, silent), found)
        self.assertTrue(pm.check_share(scene, added, pieces, silent), found)
        for name, refuse in (('hero_standing', lambda *_: [0]), ('hero_hidden', lambda *_, **__: (pm.HIDDEN_MAX + 1, 0)),
                             ('hidden_shares', lambda *_: [pm.Share('piece', 0, 1.0, 1.0, 1.0)]),
                             ('open_sky', lambda *_: (pm.SKY_MIN - 1, 0))):
            with self.subTest(refused_by=name):
                original = getattr(pm, name)
                setattr(pm, name, refuse)
                try:
                    self.assertIsNone(fit())
                finally:
                    setattr(pm, name, original)

    def test_a_piece_at_a_top_its_table_does_not_allow_fails_and_does_not_count(self):
        passed, report = self.middle('forest-1-spider', drop=(('near-sprig', 888),), add=(('near-sprig', 888, -300),))
        self.assertFalse(passed)
        self.assertIn('near-sprig at x 888 has its top at y -300, not at 0', report)
        self.assertIn('without a hanging piece', report)
        passed, report = self.middle('forest-0-traps', drop=(('rise-reeds', 532),), add=(('rise-reeds', 532, 380),))
        self.assertFalse(passed)
        self.assertIn('rise-reeds at x 532 has its top at y 380, not at 130', report)
        self.assertIn('without a tall rising piece', report)

    def test_a_long_room_without_its_middle_hanging_pieces_fails_where_one_fits(self):
        passed, report = self.middle('forest-1-spider', drop=(('vine-curtain', 500), ('near-sprig', 888)))
        self.assertFalse(passed)
        self.assertIn('1001 px from x 404 without a hanging piece', report)   # #973: 904 px before the spider room grew to 1504 px
        self.assertIn('fits at x', report)
        self.assertNotIn('near-canopy fits', report, 'a room with a falling stone is never asked for a canopy')

    def test_a_missing_rising_stem_fails_where_one_fits(self):
        passed, report = self.middle('forest-0-traps', drop=(('rise-reeds', 532),))
        self.assertFalse(passed)
        self.assertIn('without a tall rising piece (limit 480): rise-reeds fits', report)

    def test_a_long_stretch_where_nothing_fits_passes_and_says_so(self):
        passed, report = self.middle('forest-roost')   # its traps leave a tall stem no x in the middle
        self.assertTrue(passed, report)
        self.assertIn('no piece fits in 1 longer', report)

    def test_a_continuous_band_of_hanging_pieces_fails(self):
        passed, report = self.middle('forest-glade', add=tuple(('near-sprig', x, 0) for x in range(130, 750, 128)))
        self.assertFalse(passed)
        self.assertIn('a continuous band', report)

    def test_a_canopy_in_a_room_with_a_stone_fails_long_or_short(self):
        for room in ('forest-hollow', 'forest-1-climb'):   # a thrown stone in a long room, a falling one in a short room
            with self.subTest(room=room):
                passed, report = self.middle(room, add=(('near-canopy', 300, 0),))
                self.assertFalse(passed)
                self.assertIn('in a room with a stone (D113)', report)

    def test_a_short_room_has_no_limit_on_its_bare_stretches(self):
        # #973: forest-1-traps was the short room here until it grew to 1120 px (it is a long room now, with its own pieces); forest-1-bramble has the same two pieces at 640 px
        passed, report = self.middle('forest-1-bramble', drop=(('near-fern', -88), ('near-canopy', 540)))
        self.assertTrue(passed, report)

    def test_open_sky_is_the_widest_gap_of_the_worst_view(self):
        scene = next(s for s in pm.game_scenes() if s.room == 'forest-1-spider')
        self.assertEqual((pm.VIEW[0], 0), pm.open_sky(scene, []))
        self.assertEqual(0, pm.open_sky(scene, [(0, pm.fg_span(scene))])[0])
        self.assertEqual([(0, 10), (20, 5)], pm.bare_stretches(25, [(10, 20)]))


if __name__ == '__main__':
    unittest.main()


class BleedCheckTest(unittest.TestCase):
    """D111: `check_bleed` passes the shipped rooms and fails when a bleed piece or layer is removed (not vacuous)."""

    def test_the_offset_is_the_games_unsnapped_one(self):
        """D154: the game does not snap the vertical offset, so the bleed is checked where the game draws, not a rounded pixel off."""
        self.assertAlmostEqual(pm.game_screen_y(0, 1.6, 0), -pm.ORIGIN_Y + 12.8)
        self.assertEqual(pm.screen_y(0, 1.6, 0), -pm.ORIGIN_Y + 13)

    def test_the_shake_margin_stops_at_the_room(self):
        """D156: the shake is clamped to the room, so the margin is what the camera can still travel, never more than SHAKE."""
        self.assertEqual(pm.bleed_margin(1.6, 0), 0)
        self.assertEqual(pm.bleed_margin(1.6, 3), 8)
        self.assertEqual(pm.bleed_margin(1.6, pm.ORIGIN_Y), 13)
        self.assertEqual(pm.bleed_margin(1.6, pm.ORIGIN_Y), math.ceil(pm.SHAKE * 2.6))
        self.assertEqual(pm.bleed_margin(1.0, pm.SHAKE), 10)

    def test_the_checked_shake_is_the_games_largest(self):
        java = (Path(pm.__file__).parent.parent / 'core/src/main/java/com/jlogicsoftware/kimeria/effects/ScreenShake.java').read_text()
        largest = max(float(v) for v in re.findall(r'_AMPLITUDE_PX = (\d*\.?\d+)f', java))
        self.assertEqual(pm.SHAKE, largest)

    def run_bleed(self, scene, mutate):
        original = pm.tile_images
        def patched(mock=None):
            root, sets, pieces = original(mock)
            mutate(root)
            return root, sets, pieces
        pm.tile_images = patched
        try:
            return pm.check_bleed(scene, out=silent)
        finally:
            pm.tile_images = original

    @staticmethod
    def drop_objects(suffix):
        def mutate(root):
            for group in root.findall('objectgroup'):
                for obj in list(group.findall('object')):
                    if obj.get('name', '').endswith(suffix):
                        group.remove(obj)
        return mutate

    @staticmethod
    def drop_layer(name):
        def mutate(root):
            for layer in list(root):
                if layer.get('name') == name:
                    root.remove(layer)
        return mutate

    def test_the_shipped_rooms_pass(self):
        for scene in pm.game_scenes() + list(pm.SCENES.values()):
            with self.subTest(scene=scene.room):
                self.assertTrue(self.run_bleed(scene, lambda root: None))

    def test_a_removed_top_foot_or_layer_fails(self):
        scene = pm.game_scenes()[0]
        for label, mutate in (('a -top', self.drop_objects('-top')), ('a -foot', self.drop_objects('-foot')),
                              ('play-above', self.drop_layer('play-above')), ('play-below', self.drop_layer('play-below')),
                              ('mid', self.drop_layer('mid')), ('sky', self.drop_layer('sky'))):
            with self.subTest(removed=label):
                self.assertFalse(self.run_bleed(scene, mutate))

    def test_every_single_top_and_foot_is_needed(self):
        for scene in pm.game_scenes() + list(pm.SCENES.values()):
            names = {o.get('name') for d in pm.Layers(scene).layers if d.element.tag == 'objectgroup'   # this room's own group
                     for o in d.element.findall('object') if o.get('name', '').endswith(('-top', '-foot'))}
            self.assertTrue(names)
            for name in sorted(names):
                with self.subTest(scene=scene.room, removed=name):
                    def mutate(root, name=name):
                        for group in root.findall('objectgroup'):
                            for obj in list(group.findall('object')):
                                if obj.get('name') == name:
                                    group.remove(obj)
                    self.assertFalse(self.run_bleed(scene, mutate))
