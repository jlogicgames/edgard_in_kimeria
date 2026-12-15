"""Tests of tools/split_level.py on a small long map: two rooms and a cave, the last room narrower than the view."""
import contextlib
import io
import tempfile
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

import split_level
import tmx

WIDTH = 140                 # columns: a room of 50, one of 30 and a cave of 60
LEFT = {'r-one': 0, 'r-two': 800, 'r-cave': 1280}


def layer(ident, name, rows, attributes='', properties=''):
    data = ',\n'.join(','.join(map(str, row)) for row in rows)
    return (f'<layer id="{ident}" name="{name}" width="{len(rows[0])}" height="{len(rows)}" {attributes}>'
            f'<properties>{properties}</properties><data encoding="csv">\n{data}\n</data></layer>')


def obj(ident, kind, x, y=304, w=16, h=16, name='', **properties):
    inner = ''.join(f'<property name="{k}" value="{v}"/>' for k, v in properties.items())
    return (f'<object id="{ident}" name="{name}" type="{kind}" x="{x}" y="{y}" width="{w}" height="{h}">'
            + (f'<properties>{inner}</properties>' if inner else '') + '</object>')


def marker(ident, kind, name, x, width):
    return obj(ident, kind, x, 0, width, 368, name)


SPAWNS = [obj(1, 'Player', 16, 256), obj(2, 'Trigger', 100, target=3), obj(3, 'FallingStone', 400, zoneX=380, zoneWidth=64),
          obj(4, 'RedMob', 840), obj(5, 'YellowMob', 860, rhythm=2), obj(6, 'Checkpoint', 1240, 256, 16, 32), obj(7, 'Deadline', 0, 400, 2240, 16),
          obj(8, 'LanceRoot', 800, w=24), obj(9, 'Collectable', 1400, name='COIN')]
ROOMS = [marker(20, 'Room', 'r-one', 0, 800), marker(21, 'Room', 'r-two', 800, 480), marker(22, 'SideRoom', 'r-cave', 1280, 960),
         obj(23, 'RoomExit', 760, 256, 16, 32, 'r-one'), obj(24, 'DecoyPortal', 300, 256, 16, 32, 'r-cave'), obj(25, 'RoomExit', 2200, 256, 16, 32, 'r-cave'),
         obj(26, 'RoomStart', 16, 256, 0, 0, 'r-one'), obj(27, 'RoomStart', 816, 256, 0, 0, 'r-two'), obj(29, 'RoomStart', 1400, 256, 0, 0, 'r-cave'),
         obj(31, 'ReturnPortal', 1296, 256, 32, 48, 'r-cave')]


def long_map(spawns=SPAWNS, rooms=ROOMS, far=(10, 11), ground=None):
    """The level's map: a wrapping far layer, a still sky, a cave's rock and the play layer."""
    ground = ground or [[c + 1 if c < 9 else 1 for c in range(WIDTH)]]
    return (f'<map width="{WIDTH}" height="23" tilewidth="16" tileheight="16" nextlayerid="9" nextobjectid="32"><properties>'
            '<property name="background" type="color" value="#ff102030"/><property name="coinPrice" type="int" value="4"/>'
            '<property name="fireflies" type="int" value="28"/><property name="ingredients" value="BAT"/><property name="wind" type="bool" value="true"/></properties>'
            '<tileset firstgid="1" source="Play.tsx"/><tileset firstgid="10" source="parallax/far.tsx"/><tileset firstgid="20" source="parallax/rock.tsx"/>'
            + layer(2, 'sky', [[10] * 40], 'parallaxx="0" parallaxy="0"') + layer(3, 'far', [[far[c % 2] for c in range(WIDTH)]], 'parallaxx="0.5" parallaxy="0.5"')
            + layer(4, 'cave', [[20] * WIDTH], '', '<property name="cave" type="bool" value="true"/><property name="scenery" type="bool" value="true"/>')
            + layer(1, 'Background', ground)
            + f'<objectgroup id="5" name="SpawnPoints" offsety="-16">{"".join(spawns)}</objectgroup><objectgroup id="6" name="Rooms">{"".join(rooms)}</objectgroup>'
            + '<objectgroup id="7" name="foreground-r-two"><properties><property name="roomx" type="float" value="800"/></properties>' + obj(28, 'Piece', 50) + '</objectgroup></map>')


class SplitTest(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.tiles = Path(folder.name)

    def split(self, text=None, name='forest-1'):
        (self.tiles / f'{name}.tmx').write_text(text or long_map(), encoding='utf-8')
        split_level.split(name, self.tiles)

    def room(self, name):
        return ET.parse(self.tiles / 'forest' / f'{name}.tmx').getroot()

    def objects(self, name):
        return {int(o.get('id')): o for group in self.room(name).findall('objectgroup') if not group.get('name').startswith('foreground') for o in group}

    def refused(self, message, text, name='forest-1'):
        with self.assertRaisesRegex(SystemExit, message):
            self.split(text, name)

    def test_the_list_the_rooms_the_cave_and_the_backdrop_replace_the_long_map(self):
        self.split()
        self.assertEqual('property coinPrice 4\nproperty ingredients BAT\nroom r-one\nroom r-two\n', (self.tiles / 'forest-1.level').read_text(encoding='utf-8'))
        self.assertEqual(['backdrop.tmx', 'r-cave.tmx', 'r-one.tmx', 'r-two.tmx'], sorted(p.name for p in (self.tiles / 'forest').iterdir()))
        self.assertFalse((self.tiles / 'forest-1.tmx').exists())
        tmx.check_layout(self.tiles)

    def test_objects_keep_their_id_and_move_with_every_x_of_the_level_they_hold(self):
        self.split()
        one, two, cave = self.objects('r-one'), self.objects('r-two'), self.objects('r-cave')
        self.assertEqual({1, 2, 3, 20, 23, 24, 26}, set(one))
        self.assertEqual({4, 5, 6, 8, 21, 27}, set(two), 'the checkpoint is the last room\'s exit now')
        self.assertEqual({9, 22, 25, 29, 31}, set(cave))
        self.assertEqual('380', split_level.prop(one[3], 'zoneX'))
        self.assertEqual('3', split_level.prop(one[2], 'target'))
        self.assertEqual(('RoomExit', 'r-two', '520', '240'), tuple(two[6].get(k) for k in ('type', 'name', 'x', 'y')), '1240 - 720, and the 16 px the group was drawn higher')
        self.assertEqual('120', cave[9].get('x'))

    def test_a_level_x_of_a_later_room_moves_too(self):
        stone = obj(10, 'FallingStone', 900, zoneX=880, zoneWidth=64)
        self.split(long_map([*SPAWNS, stone]))
        self.assertEqual('160', split_level.prop(self.objects('r-two')[10], 'zoneX'))

    def test_a_room_narrower_than_the_view_keeps_what_the_camera_shows_beside_it(self):
        self.split()
        self.assertEqual('40', self.room('r-two').get('width'), '30 columns and 5 on each side')
        self.assertEqual('80', self.objects('r-two')[21].get('x'))
        self.assertEqual('720', split_level.prop(self.room('r-two'), 'backdropx'))
        self.assertEqual('80', self.room('r-two').find("objectgroup[@name='foreground-r-two']/properties/property").get('value'))
        self.assertIsNone(self.room('r-one').find("objectgroup[@name='foreground-r-two']"))

    def test_the_rock_goes_to_the_cave_and_the_distant_layers_to_the_backdrop(self):
        self.split()
        self.assertEqual(['Background'], [a.get('name') for a in self.room('r-one').findall('layer')])
        self.assertEqual(['cave', 'Background'], [a.get('name') for a in self.room('r-cave').findall('layer')])
        self.assertIsNone(split_level.prop(self.room('r-cave'), 'backdropx'))
        self.assertEqual({'../Play.tsx': '1', '../parallax/rock.tsx': '20'}, {t.get('source'): t.get('firstgid') for t in self.room('r-one').findall('tileset')})
        far = self.room('backdrop').find("layer[@name='far']")
        self.assertEqual(([[10, 11]], '32'), (split_level.cells(far), split_level.prop(far, 'wrapx')))
        self.assertEqual({'background': '#ff102030', 'wind': 'true'}, {p.get('name'): p.get('value') for p in self.room('backdrop').findall('properties/property')})

    def test_ids_stay_free_fireflies_are_shared_and_a_mobs_rhythm_is_written_down(self):
        self.split()
        self.assertEqual(('9', '32'), (self.room('r-one').get('nextlayerid'), self.room('r-one').get('nextobjectid')))
        self.assertEqual(['10', '6', '12'], [split_level.prop(self.room(r), 'fireflies') for r in ('r-one', 'r-two', 'r-cave')])
        two = self.objects('r-two')
        self.assertEqual(('4', '2'), (split_level.prop(two[4], 'rhythm'), split_level.prop(two[5], 'rhythm')))

    def test_the_boss_room_ends_where_the_portal_opens(self):
        self.split(long_map([o for o in SPAWNS if 'Checkpoint' not in o] + [obj(11, 'Boss', 1100, 288)]))
        end = self.objects('r-two')[32]
        self.assertEqual(('RoomExit', '520', '256', '24', '48'), tuple(end.get(k) for k in ('type', 'x', 'y', 'width', 'height')))
        self.assertEqual('33', self.room('r-two').get('nextobjectid'))

    def test_a_second_level_uses_the_backdrop_that_is_there_if_it_is_the_same_picture(self):
        self.split()
        other = long_map().replace('r-', 's-')
        self.split(other, 'forest-2')
        self.assertTrue((self.tiles / 'forest/s-one.tmx').exists())
        self.refused('forest-3: the layer far differs from the shared backdrop', long_map(far=(11, 10)).replace('r-', 't-'), 'forest-3')
        self.refused('forest-3: its property wind differs', long_map().replace('r-', 't-').replace('<property name="wind" type="bool" value="true"/>', ''), 'forest-3')

    def test_what_the_cut_cannot_decide_is_refused_and_the_long_map_stays(self):
        for message, text in (
                ('a flipped tile', long_map(ground=[[0x80000001] * WIDTH])),
                ('Collectable 12 at x 3000 stands in no room', long_map([*SPAWNS, obj(12, 'Collectable', 3000)])),
                ('FallingStone 12 has laneX = 990, more than the room is wide', long_map([*SPAWNS, obj(12, 'FallingStone', 900, laneX=990)])),
                ('the Deadline at y 500 is not 16 px under the rooms', long_map([o.replace('y="400"', 'y="500"') for o in SPAWNS])),
                ('has no RoomExit, no Checkpoint and no Boss', long_map([o for o in SPAWNS if 'Checkpoint' not in o])),
                ('SpawnPoints: LanceRoot 12 at x 790 reaches over the edge of r-two', long_map([*SPAWNS, obj(12, 'LanceRoot', 790, w=24)])),
                ('SpawnPoints: Rail 12 at x 700 reaches over the edge of r-one', long_map([*SPAWNS, obj(12, 'Rail', 700).replace('</object>', '<polyline points="0,0 120,0"/></object>')])),
                ('SpawnPoints: the object id 9 is used twice', long_map([*SPAWNS, obj(9, 'Collectable', 1500)])),
                ('the rooms r-two and r-cave overlap', long_map(rooms=[o.replace('width="480"', 'width="496"') for o in ROOMS])),
                ('two rooms are named r-one', long_map(rooms=[o.replace('name="r-two" type="Room"', 'name="r-one" type="Room"') for o in ROOMS]).replace('foreground-r-two', 'foreground-r-one')),
                ('the foreground group foreground-r-tow is named after no room', long_map().replace('foreground-r-two', 'foreground-r-tow')),
                ('the foreground group foreground-near-r-tow is named after no room', long_map().replace('foreground-r-two', 'foreground-near-r-tow')),
                ('the Checkpoint 12 in r-one: only the last room ends a level', long_map([*SPAWNS, obj(12, 'Checkpoint', 300)])),
                ('the imagelayer fog is nothing a room map keeps', long_map().replace('</map>', '<imagelayer name="fog"/></map>')),
                ("room name 'r-cave' is used twice", long_map(rooms=[*ROOMS, obj(12, 'DecoyPortal', 900, 256, 16, 32, 'r-cave')])),
                ("needs one RoomStart named 'r-two', found 0", long_map(rooms=[o for o in ROOMS if 'id="27"' not in o])),
                ("coinPrice is a number of coins, not 'four'", long_map().replace('value="4"', 'value="four"')),
                ('a level has no property music', long_map().replace('name="coinPrice" type="int"', 'name="music"'))):
            with self.subTest(message):
                self.refused(message, text)
                self.assertEqual(['forest-1.tmx'], [p.name for p in self.tiles.rglob('*')], 'nothing is written, nothing is lost')

    def test_the_command_converts_and_checks_the_layout(self):
        (self.tiles / 'forest-1.tmx').write_text(long_map(), encoding='utf-8')
        import sys
        saved, sys.argv = sys.argv, ['split_level.py', 'forest-1', '--tiles', str(self.tiles)]
        try:
            with contextlib.redirect_stdout(io.StringIO()) as said:
                self.assertEqual(0, split_level.main())
        finally:
            sys.argv = saved
        self.assertIn('forest-1: 5 files', said.getvalue())


if __name__ == '__main__':
    unittest.main()
