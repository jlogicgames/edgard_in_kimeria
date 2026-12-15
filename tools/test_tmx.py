"""Tests of tools/tmx.py: the map reader and "the rooms of a level" in both layouts, on small fixtures and on the shipped maps."""
import re
import tempfile
import unittest
from pathlib import Path

import tmx

HERE = Path(__file__).resolve().parent
TOOLS = ('check_tiled_links', 'check_contrast', 'parallax_game', 'parallax_mock', 'floor_decor', 'cave_rooms')


def room_map(name, width=10, cave=False, extra='', marker_x=0, marker_width=None, props=''):
    """A map of one room, from x 0: a Room (or SideRoom) marker, its start, two collision blocks and `extra` objects."""
    marker_width = (width * 16 - marker_x) if marker_width is None else marker_width
    kind = 'SideRoom' if cave else 'Room'
    row = ','.join(['1'] * width)
    data = ',\n'.join([row] * 4)
    return f'''<?xml version="1.0" encoding="UTF-8"?>
<map version="1.10" orientation="orthogonal" width="{width}" height="4" tilewidth="16" tileheight="16">
 {props}
 <layer id="1" name="Background" width="{width}" height="4"><data encoding="csv">
{data}
</data></layer>
 <objectgroup id="2" name="Rooms" offsetx="0" offsety="0">
  <object id="1" name="{name}" type="{kind}" x="{marker_x}" y="0" width="{marker_width}" height="64"/>
  <object id="2" name="{name}" type="RoomStart" x="{marker_x + 16}" y="32"><point/></object>
  {extra}
 </objectgroup>
 <objectgroup id="3" name="Collisions" offsetx="8" offsety="0">
  <object id="10" x="0" y="48" width="{width * 16}" height="16"/>
 </objectgroup>
</map>
'''


def long_map(rooms):
    """One map with several rooms side by side: [(name, x, width, cave)]."""
    total = sum(w for _, _, w, _ in rooms) // 16
    row = ','.join(str(n % 7 + 1) for n in range(total))
    data = ',\n'.join([row] * 4)
    markers = ''.join(f'<object id="{i * 3 + 1}" name="{n}" type="{"SideRoom" if c else "Room"}" x="{x}" y="0" width="{w}" height="64"/>'
                      f'<object id="{i * 3 + 2}" name="{n}" type="RoomStart" x="{x + 16}" y="32"><point/></object>'
                      for i, (n, x, w, c) in enumerate(rooms))
    things = ''.join(f'<object id="{100 + i}" name="thing-{n}" type="Bat" x="{x + 40}" y="20" width="16" height="16">'
                     f'<properties><property name="offPos" value="2"/></properties><polyline points="0,0 30,10"/></object>'
                     for i, (n, x, w, c) in enumerate(rooms))
    return f'''<?xml version="1.0" encoding="UTF-8"?>
<map version="1.10" orientation="orthogonal" width="{total}" height="4" tilewidth="16" tileheight="16">
 <properties><property name="fireflies" type="int" value="12"/></properties>
 <layer id="1" name="Background" width="{total}" height="4"><data encoding="csv">
{data}
</data></layer>
 <objectgroup id="2" name="Rooms">{markers}</objectgroup>
 <objectgroup id="3" name="SpawnPoints" offsetx="4" offsety="0">{things}</objectgroup>
 <objectgroup id="4" name="Deadline"><object id="200" type="Deadline" x="0" y="400" width="{total * 16}" height="16"/></objectgroup>
</map>
'''


class Fixture(unittest.TestCase):
    def setUp(self):
        self.folder = tempfile.TemporaryDirectory()
        self.addCleanup(self.folder.cleanup)
        self.tiles = Path(self.folder.name)

    def put(self, relative, text):
        path = self.tiles / relative
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text, encoding='utf-8')
        return path

    def rooms_layout(self, *, names=('r-one', 'r-two'), cave='r-one-cave'):
        """The later layout: a list, one map per room from x 0, a cave named by a DecoyPortal, a backdrop."""
        self.put('lv.level', '# a level\nproperty coinPrice 6\nproperty ingredients BAT,MUSHROOM\n\n' + ''.join(f'room {n}\n' for n in names))
        for i, name in enumerate(names):
            portal = f'<object id="5" name="{cave}" type="DecoyPortal" x="48" y="0" width="32" height="48"/>' if cave and i == 0 else ''
            self.put(f'forest/{name}.tmx', room_map(name, width=10 + i * 4, extra=portal, marker_x=8 if i else 0, props=f'<properties><property name="backdropx" type="int" value="{500 * i}"/></properties>'))
        if cave:
            self.put(f'forest/{cave}.tmx', room_map(cave, cave=True))
        self.put('forest/backdrop.tmx', room_map('backdrop-room'))


class ElementTest(unittest.TestCase):
    def test_props_prop_kind_box(self):
        o = tmx.parse('<object id="1" type="Bat" x="10" y="20" width="4"><properties><property name="a" value="1"/><property name="b" value="x"/></properties></object>')
        self.assertEqual({'a': '1', 'b': 'x'}, tmx.props(o))
        self.assertEqual('x', tmx.prop(o, 'b'))
        self.assertEqual('', tmx.prop(o, 'nope'))
        self.assertIsNone(tmx.prop(o, 'nope', None))
        self.assertEqual(['a', 'b'], tmx.property_names(o))
        self.assertEqual('Bat', tmx.kind(o))
        self.assertEqual('Cls', tmx.kind(tmx.parse('<object class="Cls"/>')))
        self.assertEqual([10.0, 20.0, 4.0, 0.0], tmx.box(o))
        self.assertEqual((12.0, 20.0), tmx.centre(o))

    def test_polyline_and_shapes(self):
        o = tmx.parse('<object x="0" y="0"><polyline points="0,0 10,5.5"/></object>')
        self.assertEqual('0,0 10,5.5', tmx.polyline(o))
        self.assertEqual([(0.0, 0.0), (10.0, 5.5)], tmx.points(tmx.polyline(o)))
        self.assertIsNone(tmx.polyline(tmx.parse('<object/>')))
        self.assertEqual(['0,0 10,5.5'], tmx.shapes(o))

    def test_contains_excludes_the_far_edges(self):
        self.assertTrue(tmx.contains((0, 0, 10, 10), (0, 0)))
        self.assertFalse(tmx.contains((0, 0, 10, 10), (10, 5)))

    def test_fold_offsets_moves_objects_by_their_group_offset(self):
        root = tmx.parse('<map><objectgroup name="S" offsetx="4" offsety="-16"><object id="1" x="10" y="312"/></objectgroup></map>')
        tmx.fold_offsets(root)
        o = tmx.all_objects(root)[0]
        self.assertEqual((14.0, 296.0), (float(o.get('x')), float(o.get('y'))))

    def test_groups_by_layer_and_foreground(self):
        root = tmx.parse('<map><objectgroup name="A"><object id="1"/></objectgroup><objectgroup name="foreground-x"/><objectgroup name="foreground-near-x"/></map>')
        self.assertEqual(['A', 'foreground-x', 'foreground-near-x'], [g.get('name') for g in tmx.groups(root)])
        self.assertEqual(['foreground-x', 'foreground-near-x'], [g.get('name') for g in tmx.foreground_groups(root)])
        self.assertEqual(['1'], [o.get('id') for o in tmx.by_layer(root)['A']])
        self.assertEqual((0.0, 0.0), tmx.offset(tmx.groups(root, 'A')[0]))

    def test_tile_layers(self):
        root = tmx.parse('<map width="3" height="2"><layer name="a" width="3" height="2" parallaxx="0.5"><data encoding="csv">1,2,3,\n4,5,6</data></layer>'
                         '<layer name="b" width="3" height="2"><properties><property name="scenery" value="true"/></properties><data encoding="csv">0,0,0,0,0,0</data></layer>'
                         '<layer name="Background" width="3" height="2"><data encoding="csv">0,0,0,0,0,0</data></layer></map>')
        a, b, play = tmx.layers_of(root)
        self.assertEqual([[1, 2, 3], [4, 5, 6]], tmx.rows(a))
        self.assertEqual([1, 2, 3, 4, 5, 6], tmx.gids(a))
        self.assertTrue(tmx.is_scenery(a) and tmx.is_scenery(b) and not tmx.is_scenery(play))
        self.assertIs(play, tmx.layer(root, 'Background'))
        self.assertIs(a, tmx.layer(root, None, data=True))

    def test_room_box_and_marker_named(self):
        root = tmx.parse('<map><objectgroup name="Rooms"><object name="a" type="Room" x="0" y="0" width="100" height="50"/>'
                         '<object name="b" type="SideRoom" x="100" y="0" width="100" height="50"/></objectgroup></map>')
        self.assertEqual((100.0, 0.0, 100.0, 50.0), tmx.room_box(root, 100, 10))
        self.assertEqual('b', tmx.marker_named(root, 'b').get('name'))
        with self.assertRaises(ValueError):
            tmx.room_box(root, 500, 0)
        with self.assertRaises(ValueError):
            tmx.marker_named(root, 'zzz')


class TilesetTest(Fixture):
    def test_gid_to_picture_for_a_sheet_and_a_collection(self):
        self.put('sheet.tsx', '<tileset name="s" tilewidth="16" tileheight="16" tilecount="8" columns="4"><image source="img/s.png" width="64" height="32"/></tileset>')
        self.put('pieces.tsx', '<tileset name="p" tilewidth="16" tileheight="16" tilecount="2" columns="0"><tile id="0"><image source="img/a.png" width="40" height="48"/></tile>'
                               '<tile id="1" x="8" y="4" width="10" height="12"><image source="img/packed.png" width="64" height="64"/></tile></tileset>')
        root = tmx.parse('<map><tileset firstgid="1" source="sheet.tsx"/><tileset firstgid="9" source="pieces.tsx"/></map>')
        sets = tmx.tilesets(root, self.tiles)
        self.assertEqual([1, 9], [t.firstgid for t in sets])
        self.assertEqual(4, sets[0].columns)
        self.assertIsNone(sets[1].sheet)
        sheet = (self.tiles / 'img/s.png').resolve()
        self.assertEqual(tmx.Picture(sheet, 16, 16, 16, 16), tmx.picture(sets, 6))          # local id 5: column 1, row 1
        self.assertEqual(tmx.Picture(sheet, 0, 0, 16, 16), tmx.picture(sets, 1 | 0x80000000))   # the flip bit is ignored
        self.assertIsNone(tmx.picture(sets, 0))
        self.assertEqual(tmx.Picture((self.tiles / 'img/a.png').resolve(), 0, 0, None, None), tmx.picture(sets, 9))
        self.assertEqual(tmx.Picture((self.tiles / 'img/packed.png').resolve(), 8, 4, 10, 12), tmx.picture(sets, 10))
        self.assertEqual([9, 10], [gid for gid, _ in tmx.collection(sets[1])])
        self.assertEqual(9, tmx.firstgid(root, 'pieces.tsx'))
        self.assertEqual(9, tmx.firstgid(root, 'ces.tsx', suffix=True))
        self.assertIsNone(tmx.firstgid(root, 'ces.tsx'))
        self.assertEqual(1, len(tmx.tilesets(root, self.tiles, count=1)))

    def test_a_tileset_without_a_source_is_an_error(self):
        with self.assertRaisesRegex(ValueError, 'without a source'):
            tmx.tilesets(tmx.parse('<map><tileset firstgid="1" name="embedded"/></map>'), self.tiles)


class LongMapLayoutTest(Fixture):
    """Today's layout: one `<level>.tmx` with several Room and SideRoom markers."""

    def setUp(self):
        super().setUp()
        self.put('lv.tmx', long_map([('a', 0, 160, False), ('b', 160, 240, False), ('c', 400, 160, True)]))
        self.level = tmx.level('lv', self.tiles)

    def test_rooms_in_play_order_and_caves_apart(self):
        self.assertEqual('map', self.level.layout)
        self.assertEqual(['a', 'b'], [r.name for r in self.level.rooms])
        self.assertEqual(['c'], [r.name for r in self.level.caves])
        self.assertEqual(['a', 'b', 'c'], [r.name for r in self.level.all_rooms])
        self.assertEqual({'fireflies': '12'}, self.level.properties)
        self.assertEqual([self.tiles / 'lv.tmx'], self.level.files)

    def test_bounds_and_objects_count_from_the_room_edge(self):
        b = self.level.room('b')
        self.assertEqual((0.0, 0.0, 240.0, 64.0), b.bounds)
        self.assertEqual(160, b.origin)
        thing, = [o for o in b.objects() if o.type == 'Bat']
        self.assertEqual((40 + 4, 20.0), (thing.x, thing.y))   # the group's offsetx 4 is folded in, the room's 160 taken off
        self.assertEqual('0,0 30,10', thing.polyline)
        self.assertEqual({'offPos': '2'}, thing.props)
        self.assertEqual('SpawnPoints', thing.group)
        self.assertEqual('thing-b', thing.name)
        self.assertEqual([('RoomStart', 16.0)], [(o.type, o.x) for o in b.objects() if o.type == 'RoomStart'])

    def test_every_object_lies_in_exactly_one_room(self):
        seen = [o.id for room in self.level.all_rooms for o in room.objects()]
        self.assertEqual(len(seen), len(set(seen)))
        self.assertNotIn('200', seen)   # the Deadline strip lies under the rooms, in none

    def test_tiles_start_at_the_room_edge(self):
        rows = self.level.room('b').tile_rows()
        self.assertEqual(4, len(rows))
        self.assertEqual(15, len(rows[0]))
        whole = tmx.rows(tmx.layer(self.level.rooms[0].root, 'Background'))
        self.assertEqual(whole[0][10:25], rows[0])

    def test_write_goes_to_the_one_file_and_levels_reload(self):
        a = self.level.room('a')
        before = self.level.text(a)
        self.level.write(a, before.replace('fireflies', 'flies'))
        self.assertIn('flies', (self.tiles / 'lv.tmx').read_text(encoding='utf-8'))
        self.assertEqual({'flies': '12'}, tmx.level('lv', self.tiles).properties)

    def test_write_refuses_a_file_of_another_level(self):
        with self.assertRaisesRegex(tmx.LayoutError, 'not a file of level'):
            self.level.write(self.tiles / 'other.tmx', 'x')

    def test_the_same_room_name_twice_is_an_error(self):
        self.put('dup.tmx', long_map([('a', 0, 160, False), ('a', 160, 160, False)]))
        with self.assertRaisesRegex(tmx.LayoutError, "room name 'a' is used twice"):
            tmx.level('dup', self.tiles)

    def test_one_room_name_in_two_levels_is_an_error(self):
        self.put('other.tmx', long_map([('a', 0, 160, False)]))
        with self.assertRaisesRegex(tmx.LayoutError, "room name 'a' is used in levels"):
            tmx.check_layout(self.tiles)


class RoomMapLayoutTest(Fixture):
    """The later layout: `<level>.level` and one map per room from x 0."""

    def setUp(self):
        super().setUp()
        self.rooms_layout()
        self.level = tmx.level('lv', self.tiles)

    def test_the_list_gives_the_rooms_in_order_and_the_properties(self):
        self.assertEqual('rooms', self.level.layout)
        self.assertEqual(['r-one', 'r-two'], [r.name for r in self.level.rooms])
        self.assertEqual({'coinPrice': '6', 'ingredients': 'BAT,MUSHROOM'}, self.level.properties)

    def test_a_cave_is_named_by_the_decoy_portal_of_its_room(self):
        self.assertEqual(['r-one-cave'], [r.name for r in self.level.caves])
        self.assertTrue(self.level.room('r-one-cave').cave)
        self.assertEqual(self.tiles / 'forest/r-one-cave.tmx', self.level.room('r-one-cave').path)

    def test_files_are_the_list_then_each_map_once(self):
        self.assertEqual(['lv.level', 'r-one.tmx', 'r-one-cave.tmx', 'r-two.tmx'], [p.name for p in self.level.files])
        self.assertEqual(['r-one.tmx', 'r-two.tmx', 'r-one-cave.tmx'], [p.name for p, _ in self.level.maps()])

    def test_coordinates_are_the_files_own_and_bounds_the_markers(self):
        one, two = self.level.rooms
        self.assertEqual(0, one.origin)
        self.assertEqual((0.0, 0.0, 160.0, 64.0), one.bounds)
        self.assertEqual((8.0, 0.0, 216.0, 64.0), two.bounds)   # a marker may start at x 8
        start, = [o for o in two.objects() if o.type == 'RoomStart']
        self.assertEqual(8 + 16, start.x)
        floor, = [o for o in two.objects() if o.group == 'Collisions']
        self.assertEqual(8.0, floor.x)   # the group offset is folded in
        self.assertEqual(14, len(two.tile_rows()[0]))

    def test_the_backdrop_position_is_the_rooms_map_property(self):
        self.assertEqual([0, 500], [r.backdropx for r in self.level.rooms])
        self.assertEqual(self.tiles / 'forest/backdrop.tmx', self.level.backdrop)

    def test_write_goes_to_the_room_file_only(self):
        two = self.level.room('r-two')
        other = (self.tiles / 'forest/r-one.tmx').read_text(encoding='utf-8')
        self.level.write(two, self.level.text(two).replace('id="10"', 'id="11"'))
        self.assertIn('id="11"', (self.tiles / 'forest/r-two.tmx').read_text(encoding='utf-8'))
        self.assertEqual(other, (self.tiles / 'forest/r-one.tmx').read_text(encoding='utf-8'))

    def test_the_tools_see_every_map_but_the_backdrop(self):
        self.assertEqual(['r-one-cave.tmx', 'r-one.tmx', 'r-two.tmx'], [p.name for p in tmx.map_files(self.tiles)])
        self.assertEqual(['lv'], tmx.level_names(self.tiles))
        self.assertEqual(['lv'], [lv.name for lv in tmx.levels(self.tiles)])

    def test_both_layouts_can_live_side_by_side_in_different_levels(self):
        self.put('old.tmx', long_map([('o1', 0, 160, False), ('o2', 160, 160, False)]))
        self.assertEqual(['lv', 'old'], [lv.name for lv in tmx.levels(self.tiles)])
        self.assertEqual(['old.tmx', 'r-one-cave.tmx', 'r-one.tmx', 'r-two.tmx'], [p.name for p in tmx.map_files(self.tiles)])

    def test_shipped_means_beside_the_tilesets_or_in_a_world_folder(self):
        self.assertTrue(tmx.is_shipped(self.tiles / 'forest/r-one.tmx', self.tiles))
        self.assertTrue(tmx.is_shipped(self.tiles / 'lv.tmx', self.tiles))
        self.assertFalse(tmx.is_shipped(self.tiles / 'a/b/x.tmx', self.tiles))


class LayoutErrorTest(Fixture):
    def test_both_layouts_for_one_level(self):
        self.rooms_layout()
        self.put('lv.tmx', long_map([('z', 0, 160, False)]))
        with self.assertRaisesRegex(tmx.LayoutError, "level 'lv' has both lv.tmx and lv.level"):
            tmx.level('lv', self.tiles)

    def test_a_listed_map_that_is_missing(self):
        self.rooms_layout()
        (self.tiles / 'forest/r-two.tmx').unlink()
        with self.assertRaisesRegex(tmx.LayoutError, r'lv\.level:\d+: room .r-two. is listed but no forest/r-two\.tmx exists'):
            tmx.level('lv', self.tiles)

    def test_a_map_that_nothing_names(self):
        self.rooms_layout()
        self.put('forest/stray.tmx', room_map('stray'))
        with self.assertRaisesRegex(tmx.LayoutError, r'forest/stray\.tmx: no level list names this map and no room.s DecoyPortal does'):
            tmx.check_layout(self.tiles)
        with self.assertRaises(tmx.LayoutError):
            tmx.levels(self.tiles)

    def test_a_cave_that_no_portal_names_is_unnamed(self):
        self.rooms_layout(cave=None)
        self.put('forest/lonely-cave.tmx', room_map('lonely-cave', cave=True))
        with self.assertRaisesRegex(tmx.LayoutError, 'lonely-cave.tmx'):
            tmx.check_layout(self.tiles)

    def test_a_portal_naming_a_missing_cave(self):
        self.rooms_layout()
        (self.tiles / 'forest/r-one-cave.tmx').unlink()
        with self.assertRaisesRegex(tmx.LayoutError, "DecoyPortal 'r-one-cave' names a cave"):
            tmx.level('lv', self.tiles)

    def test_a_room_listed_twice(self):
        self.rooms_layout(names=('r-one', 'r-two', 'r-one'))
        with self.assertRaisesRegex(tmx.LayoutError, r"lv\.level:\d+: room 'r-one' is listed twice"):
            tmx.level('lv', self.tiles)

    def test_a_room_name_used_in_two_levels(self):
        self.rooms_layout()
        self.put('lw.level', 'room r-two\n')
        with self.assertRaisesRegex(tmx.LayoutError, "room name 'r-two' is used in levels 'lv' and 'lw'"):
            tmx.check_layout(self.tiles)

    def test_a_cave_named_by_two_portals(self):
        self.rooms_layout()
        portal = '<object id="6" name="r-one-cave" type="DecoyPortal" x="48" y="0" width="32" height="48"/>'
        self.put('forest/r-two.tmx', room_map('r-two', extra=portal))
        with self.assertRaisesRegex(tmx.LayoutError, "room name 'r-one-cave' is used twice"):
            tmx.level('lv', self.tiles)

    def test_a_bad_list_line(self):
        self.put('lv.level', 'room a\nrooms b\n')
        with self.assertRaisesRegex(tmx.LayoutError, r"lv\.level:2: expected 'property <name> <value>' or 'room <name>'"):
            tmx.level('lv', self.tiles)

    def test_a_map_without_the_marker_of_its_name(self):
        self.put('lv.level', 'room r-one\n')
        self.put('forest/r-one.tmx', room_map('another'))
        with self.assertRaisesRegex(tmx.LayoutError, "expected one Room named 'r-one', found 0"):
            tmx.level('lv', self.tiles)

    def test_no_such_level(self):
        with self.assertRaisesRegex(tmx.LayoutError, "no level 'ghost'"):
            tmx.level('ghost', self.tiles)

    def test_no_such_room(self):
        self.rooms_layout()
        with self.assertRaisesRegex(tmx.LayoutError, "no room 'zzz'"):
            tmx.level('lv', self.tiles).room('zzz')


class ShippedMapsTest(unittest.TestCase):
    def test_every_shipped_level_reads_and_loses_no_object(self):
        for name in tmx.level_names():
            level = tmx.level(name)
            self.assertEqual('map', level.layout, name)
            root = level.rooms[0].root
            owned = {o.id for room in level.all_rooms for o in room.objects()}
            loose = [(o.get('type'), o.get('id')) for g in tmx.groups(root) if not g.get('name', '').startswith('foreground')
                     for o in tmx.objects(g) if o.get('id') not in owned]
            self.assertEqual(['Deadline'], sorted({t for t, _ in loose}), name)   # the strip under the level is in no room
            markers = tmx.markers(root)
            self.assertEqual(len(markers), len(level.all_rooms), name)
            self.assertEqual(sum(1 for m in markers if m.get('type') == 'SideRoom'), len(level.caves), name)

    def test_the_layout_of_the_game_passes(self):
        tmx.check_layout()
        self.assertEqual(['forest-0', 'forest-1', 'forest-2', 'forest-3', 'forest-4'], tmx.level_names())
        self.assertEqual(['forest-0.tmx', 'forest-1.tmx', 'forest-2.tmx', 'forest-3.tmx', 'forest-4.tmx'], [p.name for p in tmx.map_files()])

    def test_a_rooms_foreground_is_found_by_its_name(self):
        room = tmx.level('forest-1').rooms[0]
        self.assertEqual(['foreground-' + room.name, 'foreground-near-' + room.name], [g.get('name') for g in room.foreground()])


class NoOwnParsingTest(unittest.TestCase):
    """The tools read maps through tmx.py and parse nothing themselves: a tool that imports xml.etree has grown its own reader."""

    def test_the_map_tools_do_not_import_the_xml_parser(self):
        for name in TOOLS:
            text = (HERE / f'{name}.py').read_text(encoding='utf-8')
            self.assertIsNone(re.search(r'^\s*(import xml|from xml)', text, re.M), f'{name}.py imports xml: read the map through tmx.py')
            self.assertIn('import tmx', text, name)


if __name__ == '__main__':
    unittest.main()
