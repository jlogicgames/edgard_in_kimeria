"""Behavioural checks for the floor decor of the forest (tools/floor_decor.py, D177)."""
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import floor_decor as decor
import parallax_game as game
import parallax_sprites as sprites
import tmx

TILE = decor.TILE
ROWS = 23
COLUMNS = 60
FLOOR = 19                       # tile row of the floor's top (y 304)
SIZES = {name: (spot[2], spot[3]) for key in ('forest/floor', 'forest/den') for name, spot in sprites.layout(key)[0].items()}   # the forest's floor, and the wolf dens' bones (#995)


def room_map(*objects):
    """A one-room map 960 px wide with a floor at y 304 and `objects`: (type, x, y, w, h)."""
    spawn = ''.join(f'<object type="{kind}" x="{x}" y="{y}" width="{w}" height="{h}"/>' for kind, x, y, w, h in objects)
    return ('<map><objectgroup name="SpawnPoints"><object type="Room" x="0" y="0" width="960" height="368"/>'
            f'{spawn}</objectgroup><objectgroup name="Collisions"><object x="0" y="304" width="960" height="64"/>'
            '</objectgroup></map>')


def empty_rows():
    return [[0] * COLUMNS for _ in range(ROWS)]


def spans(placed, piece_family=None):
    """(left px, right px) of every placed piece, of one family when asked."""
    return [(c * TILE, (c + SIZES[p][0]) * TILE) for p, c, _ in placed if piece_family in (None, decor.family(p))]


def gap(span, left, right):
    return max(left - span[1], span[0] - right)


class PlacementTest(unittest.TestCase):
    def test_a_bare_floor_is_dressed_densely_with_both_families(self):
        placed = decor.places(room_map(), empty_rows(), SIZES)
        self.assertGreater(len(placed), 16)
        self.assertTrue(spans(placed, 'mushroom') and spans(placed, 'stick'))
        for piece, column, top in placed:
            self.assertEqual(top + SIZES[piece][1], FLOOR, f'{piece} at column {column} does not stand on the floor')

    def test_no_two_pieces_overlap(self):
        ordered = sorted(spans(decor.places(room_map(), empty_rows(), SIZES)))
        for (_, right), (left, _) in zip(ordered, ordered[1:]):
            self.assertLessEqual(right, left)

    def test_a_trap_keeps_every_piece_at_a_distance(self):
        placed = decor.places(room_map(('Stone', 480, 288, 16, 16)), empty_rows(), SIZES)
        self.assertTrue(all(gap(span, 480, 496) >= decor.CLEAR for span in spans(placed)))

    def test_mushrooms_keep_far_from_a_fungus_and_sticks_from_a_root(self):
        for kind, own in (('HoneyFungus', 'mushroom'), ('Puffball', 'mushroom'), ('ThornRoot', 'stick'), ('LanceRoot', 'stick')):
            with self.subTest(kind):
                placed = decor.places(room_map((kind, 480, 288, 16, 16)), empty_rows(), SIZES)
                self.assertTrue(all(gap(span, 480, 496) >= decor.FAMILY_CLEAR for span in spans(placed, own)))

    def test_a_falling_trap_clears_the_floor_under_it_from_any_height(self):
        placed = decor.places(room_map(('FallingStone', 480, 32, 32, 32)), empty_rows(), SIZES)
        self.assertTrue(all(gap(span, 480, 512) >= decor.CLEAR for span in spans(placed)))

    def test_a_stone_over_a_ledge_leaves_the_floor_under_the_ledge_free(self):
        ledge = '<object type="Platform" x="448" y="{}" width="96" height="16"/></objectgroup></map>'
        under = lambda y: spans(decor.places(room_map(('FallingStone', 480, 48, 16, 16)).replace('</objectgroup></map>', ledge.format(y)), empty_rows(), SIZES))
        self.assertTrue(any(gap(span, 480, 496) < decor.CLEAR for span in under(192)), 'it lands on the ledge')
        self.assertTrue(all(gap(span, 480, 496) >= decor.CLEAR for span in under(16)), 'a ledge over the stone stops nothing')

    def test_nothing_stands_on_a_floor_that_has_the_sky_behind_it(self):
        high = room_map().replace('y="304" width="960" height="64"', 'y="80" width="960" height="16"')
        self.assertEqual(decor.places(high, empty_rows(), SIZES), [])

    def test_no_mushroom_stands_on_a_high_floor(self):
        high = room_map().replace('y="304" width="960" height="64"', f'y="{decor.MUSHROOM_FLOOR_Y - 16}" width="960" height="16"')
        placed = decor.places(high, empty_rows(), SIZES)
        self.assertTrue(placed)
        self.assertEqual({decor.family(piece) for piece, _, _ in placed}, {'stick'})

    def test_a_cell_the_play_layer_uses_is_left_alone(self):
        rows = empty_rows()
        for column in range(COLUMNS):
            rows[FLOOR - 1][column] = 1
        self.assertEqual(decor.places(room_map(), rows, SIZES), [])

    def test_a_bare_tree_keeps_an_empty_column_either_side(self):
        rows = empty_rows()
        rows[FLOOR - 1][30] = min(decor.TREE_TILES)
        placed = decor.places(room_map(), rows, SIZES)
        self.assertGreater(len(placed), 16)
        for piece, column, _ in placed:
            self.assertFalse(column <= 31 and column + SIZES[piece][0] > 29, f'{piece} at column {column} leans on the tree')


class RefusedPlaceTest(unittest.TestCase):
    def test_a_refused_place_gets_the_next_piece_of_the_pattern(self):
        text = room_map()
        first = decor.places(text, empty_rows(), SIZES)[0]
        again = decor.places(text, empty_rows(), SIZES, {first})
        self.assertNotIn(first, again)
        self.assertEqual((decor.PATTERN[1][0], first[1]), again[0][:2])


class BurrowTest(unittest.TestCase):
    """The floor of a wolf den's burrow (#995): bones, far apart, on the lowest floor only."""
    BONES = {piece for piece, _ in decor.BURROW_PATTERN}

    @staticmethod
    def den_map(burrow):
        """A cave side room 960 px wide with a ledge at y 288 over the first 6 columns, a floor at y 304, and `burrow` set or not."""
        flag = '<property name="burrow" type="bool" value="true"/>' if burrow else ''
        return ('<map><objectgroup name="SpawnPoints"><object type="SideRoom" x="0" y="0" width="960" height="368"><properties>'
                f'<property name="cave" type="bool" value="true"/>{flag}</properties></object></objectgroup>'
                '<objectgroup name="Collisions"><object x="0" y="304" width="960" height="64"/><object x="48" y="288" width="96" height="16"/></objectgroup></map>')

    def test_a_burrow_floor_carries_bones_and_a_skull_and_nothing_else(self):
        placed = decor.places(self.den_map(True), empty_rows(), SIZES)
        self.assertGreaterEqual(len(placed), 5)
        self.assertLessEqual({piece for piece, _, _ in placed}, self.BONES, 'no mushroom and no twig in a burrow')
        self.assertIn('skull', {piece for piece, _, _ in placed})

    def test_a_burrow_lays_its_bones_on_the_lowest_floor_only(self):
        on = {top + SIZES[piece][1] for piece, _, top in decor.places(self.den_map(True), empty_rows(), SIZES)}
        self.assertEqual({FLOOR}, on, 'never on the landing ledge')
        ledge = {top + SIZES[piece][1] for piece, _, top in decor.places(self.den_map(False), empty_rows(), SIZES)}
        self.assertIn(288 // TILE, ledge, 'a stone cave still takes its mushrooms on a ledge')

    def test_a_stone_cave_keeps_its_mushrooms(self):
        placed = {piece for piece, _, _ in decor.places(self.den_map(False), empty_rows(), SIZES)}
        self.assertTrue(placed & {name for name, _ in decor.CAVE_PATTERN}, 'the stone cave is untouched')
        self.assertFalse(placed & self.BONES)


class ShippedMapsTest(unittest.TestCase):
    def test_every_forest_room_floor_decor_obeys_the_rules(self):
        for path in tmx.map_files():
            with self.subTest(path.stem):
                text = path.read_text(encoding='utf-8')
                _, rows = game.background_rows(text)
                area, placed = decor.Map(text, rows), decor.places(text, rows, SIZES)
                self.assertTrue(placed)
                for piece, column, top in placed:
                    wide, high = SIZES[piece]
                    self.assertTrue(area.free(piece, column, top + high, wide, high), f'{piece} at column {column}')


if __name__ == '__main__':
    unittest.main()
