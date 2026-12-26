"""The map of the book (D318): the shipped pictures and table are what tools/world_map.py makes of art/ui/map/, the masters are
there, and the hand-typed road joins its stops in play order."""
import sys
import unittest
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import world_map  # noqa: E402

STOPS = 17  # the camp and four levels in each of four lands
LANDS = 4
ALPHA = 'A'


class WorldMapTest(unittest.TestCase):
    def assert_shipped(self, target, made):
        shipped = Image.open(target)
        self.assertEqual(made.mode, shipped.mode, target.name)
        self.assertEqual(made.size, shipped.size, target.name)
        self.assertEqual(made.tobytes(), shipped.tobytes(), f'{target.name} is stale: run python3 tools/world_map.py')

    @staticmethod
    def bosses():
        return [(stop, name) for stop, name, _, _ in world_map.parse_route(world_map.ROUTE.read_text(encoding='utf-8'))[-1]]

    def test_the_forest_guardian_is_a_figure_at_its_level(self):
        self.assertEqual([('forest-4', 'imp-tree')], self.bosses())

    def test_a_boss_off_the_road_is_refused(self):
        with self.assertRaises(ValueError):
            world_map.parse_route('stop a 1 1\nboss b x 1 1\ntitle 1 1\narms 1 1\n')

    def test_every_master_is_there(self):
        for master in (world_map.PAINTING, world_map.MARKS, world_map.RIBBON, world_map.FIGURE, world_map.ROUTE,
                       *(world_map.boss_master(name) for _, name in self.bosses())):
            self.assertTrue(master.is_file(), str(master))

    def test_the_shipped_pictures_are_the_masters_placed(self):
        self.assert_shipped(world_map.SPREAD_TARGET, world_map.spread())
        self.assert_shipped(world_map.MARKS_TARGET, world_map.marks())
        self.assert_shipped(world_map.FIGURE_TARGET, world_map.figure())
        for _, name in self.bosses():
            self.assert_shipped(world_map.boss_target(name), world_map.boss(name))

    def test_the_shipped_table_is_the_typed_road(self):
        made = world_map.road(world_map.ROUTE.read_text(encoding='utf-8'))
        self.assertEqual(made, world_map.ROAD_TARGET.read_text(encoding='utf-8'), 'run python3 tools/world_map.py')

    def test_the_road_has_seventeen_stops_and_a_name_for_each_land(self):
        stops, legs, names, _, _, _ = world_map.parse_route(world_map.ROUTE.read_text(encoding='utf-8'))
        self.assertEqual(STOPS, len(stops))
        self.assertEqual(STOPS - 1, len(legs))
        self.assertEqual(LANDS, len(names))

    def test_a_leg_out_of_order_is_refused(self):
        with self.assertRaises(ValueError):
            world_map.parse_route('stop a 1 1\nstop b 2 2\nleg b a:\ntitle 1 1\narms 1 1\n')

    def test_the_marks_and_the_figure_are_drawn_with_soft_alpha(self):
        for image in (world_map.marks(), world_map.figure(), *(world_map.boss(name) for _, name in self.bosses())):
            alpha = image.getchannel(ALPHA)
            self.assertEqual(0, alpha.getextrema()[0])
            self.assertIsNotNone(alpha.getbbox())


if __name__ == '__main__':
    unittest.main()
