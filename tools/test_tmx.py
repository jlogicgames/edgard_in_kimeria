"""Tests of tools/tmx.py: which maps make a level, in both layouts, on small fixtures and on the maps the game ships (whatever mix of the
two layouts the levels are in)."""
import tempfile
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

import tmx


def room_map(name, cave=False, extra=''):
    kind = 'SideRoom' if cave else 'Room'
    return (f'<map width="10" height="4" tilewidth="16" tileheight="16"><tileset firstgid="1" source="../T.tsx"/><objectgroup name="Rooms">'
            f'<object id="1" name="{name}" type="{kind}" x="0" y="0" width="160" height="64"/>{extra}</objectgroup></map>')


def long_map(rooms):
    """One map with several rooms side by side: [(name, cave)]."""
    markers = ''.join(f'<object id="{i + 1}" name="{n}" type="{"SideRoom" if c else "Room"}" x="{i * 160}" y="0" width="160" height="64"/>'
                      for i, (n, c) in enumerate(rooms))
    return f'<map width="{10 * len(rooms)}" height="4" tilewidth="16" tileheight="16"><objectgroup name="Rooms">{markers}</objectgroup></map>'


def portal(cave):
    return f'<object id="5" name="{cave}" type="DecoyPortal" x="48" y="0" width="32" height="48"/>'


class Fixture(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.tiles = Path(folder.name)

    def put(self, relative, text):
        path = self.tiles / relative
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text, encoding='utf-8')
        return path

    def rooms_level(self, name='forest-1', rooms=('r-one', 'r-two'), cave='r-one-cave'):
        """A level in the later layout: a list, a map per room, a cave named by the portal of the first room, a backdrop."""
        self.put(f'{name}.level', '# a level\nproperty coinPrice 6\nproperty ingredients BAT,MUSHROOM\n\n' + ''.join(f'room {r}\n' for r in rooms))
        for i, room in enumerate(rooms):
            self.put(f'forest/{room}.tmx', room_map(room, extra=portal(cave) if cave and i == 0 else ''))
        if cave:
            self.put(f'forest/{cave}.tmx', room_map(cave, cave=True))
        self.put('forest/backdrop.tmx', room_map('backdrop-room'))

    def level(self, name='forest-1'):
        return [(room, path.name) for room, path in tmx.level(name, self.tiles)]


class LongMapTest(Fixture):
    def test_the_rooms_of_one_map_in_file_order_caves_included(self):
        self.put('forest-1.tmx', long_map([('a', False), ('b', False), ('c', True)]))
        self.assertEqual([('a', 'forest-1.tmx'), ('b', 'forest-1.tmx'), ('c', 'forest-1.tmx')], self.level())
        self.assertEqual([self.tiles / 'forest-1.tmx'], tmx.level_maps('forest-1', self.tiles))

    def test_a_room_name_twice_is_an_error(self):
        self.put('forest-1.tmx', long_map([('a', False), ('a', False)]))
        with self.assertRaisesRegex(tmx.LayoutError, "room name 'a' is used twice"):
            tmx.level('forest-1', self.tiles)

    def test_a_room_name_in_two_levels_is_an_error(self):
        self.put('forest-1.tmx', long_map([('a', False)]))
        self.put('forest-2.tmx', long_map([('a', False)]))
        with self.assertRaisesRegex(tmx.LayoutError, "room name 'a' is used in levels 'forest-1' and 'forest-2'"):
            tmx.check_layout(self.tiles)


class RoomMapsTest(Fixture):
    def test_the_list_gives_the_rooms_in_order_and_a_cave_follows_its_portal(self):
        self.rooms_level(rooms=('r-one', 'r-two', 'r-three'))
        self.assertEqual([('r-one', 'r-one.tmx'), ('r-one-cave', 'r-one-cave.tmx'), ('r-two', 'r-two.tmx'), ('r-three', 'r-three.tmx')], self.level())
        self.assertEqual(4, len(tmx.level_maps('forest-1', self.tiles)))

    def test_the_tools_see_every_map_but_the_backdrop(self):
        self.rooms_level()
        self.assertEqual(['r-one-cave.tmx', 'r-one.tmx', 'r-two.tmx'], [p.name for p in tmx.map_files(self.tiles)])
        self.assertEqual(['forest-1'], tmx.level_names(self.tiles))
        tmx.check_layout(self.tiles)

    def test_both_layouts_live_side_by_side_in_different_levels(self):
        self.rooms_level()
        self.put('old.tmx', long_map([('o1', False), ('o2', False)]))
        self.assertEqual(['forest-1', 'old'], tmx.level_names(self.tiles))
        self.assertEqual(['old.tmx', 'r-one-cave.tmx', 'r-one.tmx', 'r-two.tmx'], [p.name for p in tmx.map_files(self.tiles)])
        tmx.check_layout(self.tiles)

    def test_a_room_and_its_level_are_found_in_either_layout(self):
        self.rooms_level()
        self.put('old.tmx', long_map([('o1', False)]))
        self.assertEqual(self.tiles / 'forest/r-two.tmx', tmx.room_file('r-two', self.tiles))
        self.assertEqual(self.tiles / 'forest/r-one-cave.tmx', tmx.room_file('r-one-cave', self.tiles))
        self.assertEqual(self.tiles / 'old.tmx', tmx.room_file('o1', self.tiles))
        self.assertEqual('forest-1', tmx.level_name(self.tiles / 'forest/r-two.tmx', self.tiles))
        self.assertEqual('forest-1', tmx.level_name(self.tiles / 'forest/r-one-cave.tmx', self.tiles))
        self.assertEqual('old', tmx.level_name(self.tiles / 'old.tmx', self.tiles))
        self.assertEqual('fixture', tmx.level_name(self.tiles / 'a/b/fixture.tmx', self.tiles))
        with self.assertRaisesRegex(tmx.LayoutError, "no level has a room 'zzz'"):
            tmx.room_file('zzz', self.tiles)

    def test_shipped_means_beside_the_tilesets_or_in_a_world_folder(self):
        self.assertTrue(tmx.is_shipped(self.tiles / 'forest/r-one.tmx', self.tiles))
        self.assertTrue(tmx.is_shipped(self.tiles / 'forest-1.tmx', self.tiles))
        self.assertFalse(tmx.is_shipped(self.tiles / 'a/b/x.tmx', self.tiles))

    def test_a_map_keeps_the_folder_its_tilesets_are_relative_to(self):
        self.rooms_level()
        root = tmx.read(self.tiles / 'forest/r-one.tmx')
        self.assertEqual((self.tiles / 'forest').resolve(), tmx.folder(root))
        self.assertEqual(tmx.TILES, tmx.folder(ET.fromstring('<map/>')))
        self.assertEqual('1', root.find('tileset').get('firstgid'))


class LayoutErrorTest(Fixture):
    def error(self, pattern, call, *args):
        with self.assertRaisesRegex(tmx.LayoutError, pattern):
            call(*args, self.tiles)

    def test_both_layouts_or_neither_for_one_level(self):
        self.rooms_level()
        self.put('forest-1.tmx', long_map([('z', False)]))
        self.error('level .forest-1.: expected one of forest-1.tmx and forest-1.level', tmx.level, 'forest-1')
        self.error('level .ghost.: expected one of', tmx.level, 'ghost')

    def test_a_listed_map_that_is_missing(self):
        self.rooms_level()
        (self.tiles / 'forest/r-two.tmx').unlink()
        self.error(r"forest-1\.level:\d+: room 'r-two' is listed but forest/r-two.tmx does not exist", tmx.level, 'forest-1')

    def test_a_room_of_another_world_is_missing_in_this_one(self):
        self.rooms_level(name='forest-1')
        (self.tiles / 'forest/r-two.tmx').rename(self.put('steppe/other.tmx', room_map('other')).with_name('r-two.tmx'))
        self.error(r"forest-1\.level:\d+: room 'r-two' is listed but forest/r-two.tmx does not exist", tmx.level, 'forest-1')

    def test_a_tool_that_does_not_catch_it_ends_with_the_message(self):
        with self.assertRaises(SystemExit) as ended:
            tmx.level('ghost', self.tiles)
        self.assertIn("level 'ghost': expected one of", str(ended.exception.code))

    def test_a_map_changed_since_it_was_read_is_read_again(self):
        self.put('forest-1.tmx', long_map([('a', False)]))
        self.assertEqual([('a', 'forest-1.tmx')], self.level())
        self.put('forest-1.tmx', long_map([('a', False), ('b', False)]))
        self.assertEqual([('a', 'forest-1.tmx'), ('b', 'forest-1.tmx')], self.level())

    def test_a_map_that_nothing_names(self):
        self.rooms_level()
        self.put('forest/stray.tmx', room_map('stray'))
        self.error(r'stray\.tmx: no level list names this map', tmx.check_layout)

    def test_a_cave_that_no_portal_names(self):
        self.rooms_level(cave=None)
        self.put('forest/lonely-cave.tmx', room_map('lonely-cave', cave=True))
        self.error('lonely-cave.tmx', tmx.check_layout)

    def test_a_portal_naming_a_missing_cave(self):
        self.rooms_level()
        (self.tiles / 'forest/r-one-cave.tmx').unlink()
        self.error("no map r-one-cave.tmx for 'r-one-cave', named by a DecoyPortal", tmx.level, 'forest-1')

    def test_a_room_listed_twice_or_a_cave_named_twice(self):
        self.rooms_level(rooms=('r-one', 'r-two', 'r-one'))
        self.error("room name 'r-one' is used twice", tmx.level, 'forest-1')
        self.rooms_level()
        self.put('forest/r-two.tmx', room_map('r-two', extra=portal('r-one-cave')))
        self.error("room name 'r-one-cave' is used twice", tmx.level, 'forest-1')

    def test_a_room_name_used_in_two_levels(self):
        self.rooms_level()
        self.put('forest-2.level', 'room r-two\n')
        self.error("room name 'r-two' is used in levels 'forest-1' and 'forest-2'", tmx.check_layout)

    def test_a_bad_list_line(self):
        self.put('forest-1.level', '# a level\nrooms b\n')
        self.error(r"forest-1\.level:2: expected 'property <name> <value>' or 'room <name>'", tmx.level, 'forest-1')

    def test_a_map_without_the_marker_of_its_name(self):
        self.put('forest-1.level', 'room r-one\n')
        self.put('forest/r-one.tmx', room_map('another'))
        self.error("no Room or SideRoom named 'r-one'", tmx.level, 'forest-1')


class ShippedMapsTest(unittest.TestCase):
    """The maps of the game, whichever levels are converted: no test here names a level or a map file."""

    def test_the_layout_of_the_game_passes(self):
        tmx.check_layout()

    def test_every_level_has_its_rooms_in_files_that_exist(self):
        self.assertTrue(tmx.level_names())
        for name in tmx.level_names():
            rooms = tmx.level(name)
            self.assertTrue(rooms, name)
            for room, path in rooms:
                self.assertTrue(path.exists(), f'{name}: {room}')
                self.assertIn(path, tmx.map_files(), f'{name}: {room}')
                self.assertEqual(path, tmx.room_file(room))
                self.assertEqual(name, tmx.level_name(path))

    def test_every_shipped_map_belongs_to_a_level(self):
        listed = {path for name in tmx.level_names() for path in tmx.level_maps(name)}
        self.assertEqual(listed, set(tmx.map_files()))
        for path in tmx.map_files():
            self.assertTrue(tmx.is_shipped(path), path)


if __name__ == '__main__':
    unittest.main()
