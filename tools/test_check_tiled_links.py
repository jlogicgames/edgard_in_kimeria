#!/usr/bin/env python3
"""Behavioral checks for the Tiled link validator."""
from pathlib import Path
import itertools
import re
import tempfile
import unittest
import unittest.mock
import xml.etree.ElementTree as ET
import check_tiled_links as links

ROOT = links.ROOT


def tmx(spawn='', collisions=''):
    return ('<?xml version="1.0"?><map><objectgroup name="SpawnPoints">' + spawn + '</objectgroup>'
            '<objectgroup name="Collisions">' + collisions + '</objectgroup></map>')


def check(text, name='m.tmx'):
    with tempfile.TemporaryDirectory() as d:
        path = Path(d) / name
        path.write_text(text, encoding='utf-8')
        return links.check_map(path)


def check_whole(texts, name='level-1'):
    """The problems of the maps of a level in play order: what each shows alone and what they show together."""
    return [e for text in texts for e in check(text)] + links.level_problems(name, [links.layers(ET.fromstring(text)) for text in texts])


def check_fixture(name):
    """The problems of a level of the Java tests."""
    tiles = ROOT / 'core/src/test/resources/tiles'
    return [e for path in links.tmx.level_maps(name, tiles) for e in links.check_map(path)] + links.check_level(name, tiles)


def shipped_map_of(level, ident):
    """The map of a shipped level that holds the object of that id."""
    return next(p for p in links.tmx.level_maps(level) if ET.parse(p).getroot().find(f".//object[@id='{ident}']") is not None)


def lever(target, id=1):
    return (f'<object id="{id}" name="Lever" type="Trigger" x="8" y="9"><properties>'
            f'<property name="target" type="object" value="{target}"/></properties></object>')


ESCALATOR = '<object id="2" name="Lift" type="Escalator" x="1" y="2"/>'


class TiledLinksTest(unittest.TestCase):
    def test_a_layer_offset_is_folded_into_its_objects_like_the_game_loader_does(self):
        import xml.etree.ElementTree as ET
        root = ET.fromstring('<map><objectgroup name="SpawnPoints" offsetx="4" offsety="-16"><object id="1" x="10" y="312"/></objectgroup>'
                             '<objectgroup name="Collisions"><object id="2" x="0" y="320"/></objectgroup></map>')
        links.apply_layer_offsets(root)
        spawn, floor = root.findall('objectgroup')
        self.assertEqual((14.0, 296.0), (float(spawn[0].get('x')), float(spawn[0].get('y'))))
        self.assertEqual((0.0, 320.0), (float(floor[0].get('x')), float(floor[0].get('y'))), "a group without offset is untouched")

    def test_reference_to_a_spawnpoint_mechanism_is_valid(self):
        self.assertEqual([], check(tmx(lever(2) + ESCALATOR)))

    def test_missing_target_names_trigger_and_id(self):
        errors = check(tmx(lever(99)))
        self.assertEqual(1, len(errors)); self.assertIn('[1]', errors[0]); self.assertIn('99 does not exist', errors[0])

    def test_mechanism_in_collisions_layer_is_called_out(self):
        errors = check(tmx(lever(2), collisions=ESCALATOR))
        self.assertTrue(any('Collisions layer' in e and '[2]' in e for e in errors))

    def test_reference_to_a_non_mechanism_is_rejected(self):
        errors = check(tmx(lever(2) + '<object id="2" name="x" type="Checkpoint" x="0" y="0"/>'))
        self.assertIn('expected Actionable', errors[0])

    def test_actionable_needs_a_kind(self):
        errors = check(tmx(lever(2) + '<object id="2" name="d" type="Actionable" x="0" y="0"/>'))
        self.assertIn('needs property type', errors[0])

    def test_legacy_name_link_still_works_and_ambiguity_fails(self):
        trigger = '<object id="1" name="a" type="Trigger" x="0" y="0"/>'
        torch = '<object id="2" name="a" type="Ladder" x="200" y="0"/>'  # a ladder 200 px away (D126 keeps levers clear)
        self.assertEqual([], check(tmx(trigger + torch)))
        self.assertIn('0 mechanisms', check(tmx(trigger))[0])
        self.assertIn('2 mechanisms', check(tmx(trigger + torch + torch.replace('id="2"', 'id="3"')))[0])

    def test_rhythm_traps_with_defaults_and_valid_properties_pass(self):
        valid = ('<object id="1" type="Puffball" x="0" y="0"/>'
                 '<object id="2" type="Puffball" x="0" y="0"><properties><property name="period" value="3"/>'
                 '<property name="phase" value="1.5"/></properties></object>'
                 '<object id="3" type="ThornVine" x="0" y="0"/>'
                 '<object id="4" type="FallingPlatform" x="0" y="0"><properties><property name="skin" value="log"/></properties></object>')
        self.assertEqual([], check(tmx(valid)))

    def test_rhythm_traps_reject_an_unfair_or_malformed_rhythm(self):
        def prop_obj(kind_, name, value, id=1):
            return (f'<object id="{id}" type="{kind_}" x="1" y="2"><properties>'
                    f'<property name="{name}" value="{value}"/></properties></object>')
        self.assertIn('minimum calm', check(tmx(prop_obj('Puffball', 'period', 2.5)))[0])
        self.assertIn('not a number', check(tmx(prop_obj('Puffball', 'phase', 'soon')))[0])
        self.assertIn('below the minimum', check(tmx(prop_obj('ThornVine', 'period', 3)))[0])
        self.assertIn('amplitude', check(tmx(prop_obj('ThornVine', 'amplitude', 75)))[0])
        self.assertIn("unknown skin 'oak'", check(tmx(prop_obj('FallingPlatform', 'skin', 'oak')))[0])

    def test_rhythm_traps_reject_non_finite_numbers(self):
        def prop_obj(kind_, name, value):
            return (f'<object id="1" type="{kind_}" x="1" y="2"><properties>'
                    f'<property name="{name}" value="{value}"/></properties></object>')
        for value in ('NaN', 'nan', 'inf', '-inf', '1,5'):
            for kind_ in ('Puffball', 'ThornVine'):
                for key in ('period', 'phase'):
                    self.assertTrue(check(tmx(prop_obj(kind_, key, value))), f'{kind_} {key}={value}')

    def test_rhythm_traps_must_not_cover_the_entrance_or_the_exit(self):
        rooms = ('<objectgroup name="Rooms"><object name="a" type="Room" x="0" y="0" width="320" height="368"/>'
                 '<object name="a" type="RoomStart" x="32" y="272"><point/></object>'
                 '<object name="b" type="Room" x="320" y="0" width="320" height="368"/>'
                 '<object name="a" type="RoomExit" x="272" y="272" width="32" height="48"/>'
                 '<object name="b" type="RoomStart" x="352" y="272"><point/></object></objectgroup>')

        def run(trap):
            text = tmx(trap).replace('<map>', '<map>' + rooms)
            return check(text)
        self.assertEqual([], run('<object id="2" type="Puffball" x="200" y="304" width="16" height="16"/>'))
        self.assertEqual([], run('<object id="2" type="ThornVine" x="200" y="256" width="24" height="40"/>'))
        self.assertIn('entrance', run('<object id="2" type="Puffball" x="40" y="304" width="16" height="16"/>')[0])
        self.assertIn('exit', run('<object id="2" type="Puffball" x="280" y="304" width="16" height="16"/>')[0])
        self.assertIn('entrance', run('<object id="2" type="ThornVine" x="40" y="256" width="24" height="40"/>')[0])
        self.assertIn('exit', run('<object id="2" type="ThornVine" x="258" y="256" width="24" height="40"/>')[0])

    def test_bramble_fixtures_agree_with_the_game(self):
        """#364 (D89): the Java loader accepts bramble-test and refuses the three broken fixtures for the same reasons."""
        tiles = ROOT / 'core' / 'src' / 'test' / 'resources' / 'tiles'
        self.assertEqual([], check_fixture('bramble-test'))
        for name, reason in (('bramble-bad-period-test', 'shorter than'), ('bramble-no-face-test', 'solid face'),
                             ('bramble-covers-exit-test', 'covers the room exit')):
            errors = check_fixture(name) if (tiles / f'{name}.level').exists() else links.check_map(tiles / f'{name}.tmx')
            self.assertEqual(1, len(errors), name)
            self.assertIn(reason, errors[0], name)

    def test_bramble_properties_are_strict(self):
        wall = '<object id="8" type="Wall" x="0" y="0" width="16" height="320"/><object id="7" x="0" y="320" width="640" height="48"/>'

        def bramble(props, width=64, height=24):
            body = ''.join(f'<property name="{k}" value="{v}"/>' for k, v in props.items())
            return check(tmx(f'<object id="2" type="Bramble" x="16" y="296" width="{width}" height="{height}">'
                             f'<properties>{body}</properties></object>', collisions=wall))
        self.assertEqual([], bramble({'root': 'left'}))
        self.assertEqual([], bramble({'root': 'left', 'period': 4.5, 'phase': 1, 'hold': 1.5}))
        self.assertIn('root must be', bramble({})[0])
        self.assertIn('root must be', bramble({'root': 'up'})[0])
        self.assertIn('unknown property', bramble({'root': 'left', 'speed': 2})[0])
        self.assertIn('not a number', bramble({'root': 'left', 'hold': 'long'})[0])
        self.assertIn('hold must be', bramble({'root': 'left', 'hold': 2})[0])
        self.assertIn('width', bramble({'root': 'left'}, width=112)[0])
        self.assertIn('height', bramble({'root': 'left'}, height=16)[0])
        self.assertIn('root edge', bramble({'root': 'right'})[0])

    def test_the_shortest_period_of_a_bramble_and_a_puffball_passes_whichever_way_the_sum_rounds(self):
        # #977 (LoadMargin): each sum below comes out a hair over the decimal it stands for, so without the margin the shortest period is refused.
        wall = '<object id="8" type="Wall" x="0" y="0" width="16" height="320"/><object id="7" x="0" y="320" width="640" height="48"/>'

        def trap(kind_, box_, **props):
            body = ''.join(f'<property name="{k}" value="{v}"/>' for k, v in props.items())
            return check(tmx(f'<object id="2" type="{kind_}" {box_}><properties>{body}</properties></object>', collisions=wall))
        bramble, puffball = 'x="16" y="296" width="64" height="24"', 'x="200" y="304" width="16" height="16"'
        for hold, period, short in (('0.8', '3.15', '3.14'), ('1.3', '3.65', '3.64')):   # 0.8 + 0.25 + hold + 0.5 + 0.8
            self.assertEqual([], trap('Bramble', bramble, root='left', hold=hold, period=period))
            self.assertIn('shorter than', trap('Bramble', bramble, root='left', hold=hold, period=short)[0])
        for cloud, period, short in (('0.3', '1.9', '1.89'), ('1.3', '2.9', '2.89')):   # cloud + 0.8 + 0.8
            self.assertEqual([], trap('Puffball', puffball, cloud=cloud, period=period))
            self.assertIn('must be at least', trap('Puffball', puffball, cloud=cloud, period=short)[0])

    def test_bramble_accepts_a_split_face_a_split_floor_and_a_half_pixel_offset(self):
        """Bramble.placementProblem merges spans within FLOOR_TOLERANCE, as DeadfallTrap does (review of #364)."""
        def bramble(collisions):
            return check(tmx('<object id="2" type="Bramble" x="16" y="296" width="64" height="24">'
                             '<properties><property name="root" value="left"/></properties></object>', collisions=collisions))
        split_face = ('<object id="8" type="Wall" x="0" y="0" width="16" height="306"/>'
                      '<object id="9" type="Wall" x="0" y="306" width="16" height="14"/>')
        split_floor = '<object id="7" x="0" y="320" width="72" height="48"/><object id="6" x="72" y="320" width="568" height="48"/>'
        self.assertEqual([], bramble(split_face + split_floor))
        self.assertEqual([], bramble('<object id="8" type="Wall" x="0.4" y="0" width="16" height="320"/>'
                                     '<object id="7" x="0" y="320.3" width="640" height="48"/>'))
        gap = '<object id="7" x="0" y="320" width="72" height="48"/><object id="6" x="80" y="320" width="560" height="48"/>'
        self.assertIn('needs floor', bramble(split_face + gap)[0])
        short_face = '<object id="8" type="Wall" x="0" y="0" width="16" height="306"/>'
        self.assertIn('root edge', bramble(short_face + split_floor)[0])

    def test_rhythm_test_fixtures_agree_with_the_game(self):
        tiles = ROOT / 'core' / 'src' / 'test' / 'resources' / 'tiles'
        self.assertEqual([], check_fixture('rhythm-test'))
        self.assertTrue(links.check_map(tiles / 'rhythm-bad-period-test.tmx'))

    ROOT = '<object id="3" type="ThornRoot" x="288" y="296" width="16" height="24">%s</object>'
    FLOOR = '<object id="9" x="0" y="320" width="640" height="48"/>'
    ROOM = ('<objectgroup name="Rooms"><object name="one" type="Room" x="0" y="0" width="640" height="368"/>'
            '</objectgroup>')

    def thorn(self, props='', spawn='', collisions=FLOOR, root=ROOT, rooms=''):
        body = root % (f'<properties>{props}</properties>' if props else '')
        return check(tmx(body + spawn, collisions=collisions).replace('<objectgroup name="Spawn', rooms + '<objectgroup name="Spawn', 1))

    def prop_xml(self, name, value):
        return f'<property name="{name}" value="{value}"/>'

    def test_a_well_placed_thorn_trap_passes(self):
        self.assertEqual([], self.thorn())
        self.assertEqual([], self.thorn(self.prop_xml('zone', '64')))
        self.assertEqual([], self.thorn(self.prop_xml('zoneLeft', '0') + self.prop_xml('zoneRight', '64'), rooms=self.ROOM))

    def test_floor_pit_and_ledge_edge_beside_the_trap_are_rejected(self):
        self.assertIn('open floor', self.thorn(collisions='')[0])
        self.assertIn('open floor', self.thorn(root=self.ROOT.replace('y="296"', 'y="280"'))[0])
        pit = '<object id="9" x="0" y="320" width="340" height="48"/><object id="8" x="400" y="320" width="240" height="48"/>'
        self.assertIn('open floor', self.thorn(collisions=pit)[0])
        joined = '<object id="9" x="0" y="320" width="330" height="48"/><object id="8" x="330" y="320" width="310" height="48"/>'
        self.assertEqual([], self.thorn(collisions=joined))

    def test_anything_solid_in_the_jump_envelope_is_rejected_including_moving_things(self):
        pillar = '<object id="8" x="360" y="240" width="16" height="80"/>'
        self.assertIn('free height', self.thorn(collisions=self.FLOOR + pillar)[0])
        platform = '<object id="8" type="Platform" x="320" y="256" width="64" height="16"/>'
        self.assertIn('free height', self.thorn(collisions=self.FLOOR + platform)[0])
        lift = ('<object id="6" type="Escalator" x="240" y="150" width="32" height="16"><properties>'
                '<property name="isVertical" value="true"/><property name="offPos" value="3"/></properties></object>')
        self.assertIn('free height', self.thorn(spawn=lift)[0])
        lift_far = lift.replace('y="150"', 'y="100"')
        self.assertEqual([], self.thorn(spawn=lift_far.replace('value="3"', 'value="1"')))
        ladder = '<object id="6" type="Ladder" x="300" y="200" width="16" height="48"/>'
        self.assertIn('free height', self.thorn(spawn=ladder)[0])
        wall = '<object id="6" type="Actionable" x="352" y="240" width="16" height="48"><properties><property name="type" value="Wall"/></properties></object>'
        self.assertIn('free height', self.thorn(spawn=wall)[0])
        falling = '<object id="6" type="FallingPlatform" x="288" y="300" width="32" height="16"/>'
        self.assertIn('own column', self.thorn(spawn=falling)[0])

    def test_zone_sides_need_a_minimum_and_bad_numbers_are_rejected(self):
        self.assertIn('at least 64 px', self.thorn(self.prop_xml('zone', '32'))[0])
        self.assertIn('at least 64 px', self.thorn(self.prop_xml('zoneRight', '10'))[0])
        for bad in ('far', 'NaN', 'inf', 'Infinity', '1e2', '1_0', '0x10'):
            self.assertIn('not a plain number', self.thorn(self.prop_xml('zone', bad))[0], bad)
        self.assertIn('not negative', self.thorn(self.prop_xml('zone', '-5'))[0])
        self.assertIn('not negative', self.thorn(self.prop_xml('zoneLeft', '0') + self.prop_xml('zoneRight', '0'))[0])

    def test_envelope_must_fit_in_the_room_and_size_is_required(self):
        near_wall = self.ROOT.replace('x="288"', 'x="40"')
        self.assertIn('inside its room', self.thorn(root=near_wall, rooms=self.ROOM)[0])
        self.assertIn('positive bounds', self.thorn(root=self.ROOT.replace('width="16"', 'width="0"'))[0])
        self.assertTrue(any('Collisions layer' in e for e in check(tmx(collisions=self.FLOOR + self.ROOT % ''))))


    def test_shipped_maps_pass(self):
        self.assertEqual(0, links.main([]))


TILES = links.ROOT / 'core' / 'src' / 'test' / 'resources' / 'tiles'


def fmap(spawn, collisions='<object id="7" x="0" y="320" width="640" height="48"/>'):
    return ('<?xml version="1.0"?><map width="40" height="23" tilewidth="16" tileheight="16">'
            '<objectgroup name="SpawnPoints"><object id="1" type="Player" x="32" y="272" width="48" height="48"/>'
            + spawn + '</objectgroup><objectgroup name="Collisions">' + collisions + '</objectgroup></map>')


def falling(kind, zone='zoneX=144 zoneY=224 zoneWidth=48 zoneHeight=96', extra='', box='x="160" y="224" width="32" height="16"'):
    props = ''.join(f'<property name="{k}" value="{v}"/>' for k, v in (z.split('=') for z in zone.split()))
    return f'<object id="5" name="t" type="{kind}" {box}><properties>{props}{extra}</properties></object>'


SOIL_GID = 43  # the terrain's soil body (ForestTerrain.tsx, firstgid 1)


def with_tiles(tmx_text, row, column, width=40, height=23, gid=SOIL_GID):
    """The map with a tile layer whose only drawn cell is (row, column) (#360: a lip hangs under a drawn tile row)."""
    cells = ['0'] * (width * height)
    cells[row * width + column] = str(gid)
    layer = f'<layer name="Background" width="{width}" height="{height}"><data encoding="csv">{",".join(cells)}</data></layer>'
    return tmx_text.replace('<objectgroup name="SpawnPoints">', layer + '<objectgroup name="SpawnPoints">', 1)


STONE_BOX = 'x="400" y="0" width="16" height="16"'
STONE_ZONE = 'zoneX=352 zoneY=16 zoneWidth=64 zoneHeight=304'


class FloorCoverTest(unittest.TestCase):
    """links.floor_cover mirrors FloorCover.covers (#977): one rule for the eight traps that stand on a floor."""

    def covers(self, *blocks, floor=100.0, start=0.0, end=10.0):
        return links.floor_cover([(x, y, w, 16.0) for x, y, w in blocks], floor, start, end)

    def test_covers_to_the_very_end_with_a_top_nearer_than_half_a_pixel(self):
        self.assertTrue(self.covers((0, 100, 10)))
        self.assertTrue(self.covers((0.5, 100.25, 20)))
        self.assertFalse(self.covers((0, 100, 9.5)))
        self.assertFalse(self.covers((0, 100.5, 10)))
        self.assertFalse(self.covers((0, 99.5, 10)))
        self.assertFalse(self.covers((0.75, 100, 20)))

    def test_a_floor_without_a_gap_is_accepted_in_every_order(self):
        import itertools
        for blocks, end, expected in (([(0, 100, 31.7), (0, 100, 32)], 32.0, True), ([(0, 100, 5), (5.5, 100, 5), (0, 100, 5.2)], 10.0, True),
                                      ([(0, 100, 50), (49.9, 100, 0.5), (50.8, 100, 50)], 100.0, False), ([(0, 100, 9.5), (0, 100, 4)], 10.0, False)):
            for order in itertools.permutations(blocks):
                self.assertEqual(expected, self.covers(*order, end=end), order)

    def test_blocks_merge_in_any_order_but_a_sliver_carries_nothing_on(self):
        self.assertTrue(self.covers((5, 100, 5), (0, 100, 5.5)))
        self.assertFalse(self.covers((0, 100, 5), (5.75, 100, 5)))
        self.assertFalse(self.covers((0, 100, 50), (49.9, 100, 0.5), (50.8, 100, 50), end=100.0))


class FallingTrapLinksTest(unittest.TestCase):
    def test_complete_traps_pass(self):
        self.assertEqual([], check(fmap(falling('FallingBranch'))))
        self.assertEqual([], check(fmap(falling('FallingStone', STONE_ZONE, box=STONE_BOX))))
        self.assertEqual([], check(fmap(falling('FallingStone', STONE_ZONE, '<property name="skin" value="Forest"/>', STONE_BOX))))

    def test_a_rotten_bough_hangs_from_a_tree_out_of_reach_and_not_under_rock(self):
        def bough(trunk='left', y=150, skin='bough'):
            side = f'<property name="trunk" value="{trunk}"/>' if trunk else ''
            return check(fmap(falling('FallingStone', STONE_ZONE, f'<property name="skin" value="{skin}"/>' + side, f'x="400" y="{y}" width="32" height="16"')))
        self.assertEqual([], bough())
        self.assertEqual([], bough('right'))
        self.assertIn('needs property trunk', bough('')[0])
        self.assertIn('needs property trunk', bough('up')[0])
        self.assertIn('only a bough', bough(skin='forest')[0])
        self.assertIn("out of a full jump's reach", bough(y=200)[0])

    def test_a_stone_that_strikes_ahead_says_so_and_no_other_does(self):
        """#945: 96 px or more from the zone's start to the column needs `ahead`, and `ahead` needs them."""
        far, near = ('zoneX=304 zoneY=16 zoneWidth=112 zoneHeight=304', 'zoneX=305 zoneY=16 zoneWidth=111 zoneHeight=304')
        flag = lambda value: f'<property name="ahead" type="bool" value="{value}"/>'
        stone = lambda zone, extra='': check(fmap(falling('FallingStone', zone, extra, STONE_BOX)))
        self.assertEqual([], stone(far, flag('true')))
        self.assertEqual([], stone(near, flag('false')))
        self.assertIn('must say so', stone(far)[0])
        self.assertIn('must say so', stone(far, flag('false'))[0])
        self.assertIn("cannot carry 'ahead'", stone(near, flag('true'))[0])
        self.assertIn('not true or false', stone(far, flag('yes'))[0])
        self.assertIn('only a stone', check(fmap(falling('FallingBranch', extra=flag('true'))))[0])
        self.assertIn('unknown property', stone(far, '<property name="Ahead" value="true"/>')[0])

    def test_missing_zone_property_is_named(self):
        errors = check(fmap(falling('FallingBranch', zone='zoneX=1 zoneY=2')))
        self.assertIn('zoneWidth, zoneHeight', errors[0])

    def test_bad_numbers_sizes_and_skins_fail(self):
        self.assertIn('numbers', check(fmap(falling('FallingBranch', zone='zoneX=a zoneY=2 zoneWidth=3 zoneHeight=4')))[0])
        self.assertIn('finite', check(fmap(falling('FallingBranch', zone='zoneX=NaN zoneY=2 zoneWidth=3 zoneHeight=4')))[0])
        self.assertIn('finite', check(fmap(falling('FallingBranch', zone='zoneX=Infinity zoneY=2 zoneWidth=3 zoneHeight=4')))[0])
        self.assertIn('positive', check(fmap(falling('FallingStone', 'zoneX=1 zoneY=2 zoneWidth=0 zoneHeight=4', box=STONE_BOX)))[0])
        self.assertIn('unknown skin', check(fmap(falling('FallingStone', STONE_ZONE, '<property name="skin" value="castle"/>', STONE_BOX)))[0])

    def test_the_shortest_fall_passes_whichever_way_the_drop_rounds(self):
        # #977 (LoadMargin): the drop is 40.5 px, 0.3 s exactly, but 256.4 - (199.9 + 16) is a hair less in Python.
        floor = '<object id="7" x="0" y="256.4" width="640" height="48"/>'

        def branch(y):
            return check(fmap(falling('FallingBranch', 'zoneX=144 zoneY=160 zoneWidth=48 zoneHeight=96', box=f'x="160" y="{y}" width="32" height="16"'), floor))
        self.assertEqual([], branch('199.9'))
        self.assertIn('too short', branch('200.4')[0])

    def test_geometry_gaps_are_rejected(self):
        self.assertIn('no solid floor', check(fmap(falling('FallingBranch'), collisions=''))[0])
        self.assertIn('too short', check(fmap(falling('FallingBranch', box='x="160" y="280" width="32" height="16"')))[0])
        self.assertIn('never trigger', ' '.join(check(fmap(falling('FallingBranch', 'zoneX=144 zoneY=224 zoneWidth=48 zoneHeight=66')))))
        self.assertIn('lethal column', ' '.join(check(fmap(falling('FallingBranch', 'zoneX=96 zoneY=224 zoneWidth=48 zoneHeight=96')))))
        self.assertIn('mid-air', check(fmap(falling('FallingStone', STONE_ZONE, box='x="400" y="32" width="16" height="16"')))[0])

    def test_the_stone_leaves_from_its_lip_at_the_room_top_or_under_a_drawn_row(self):
        """#792: the stone's y is the lip's top; at the room top it is lowered to the camera (the fixture level is 368 px, the view 360)."""
        box = lambda y: f'x="400" y="{y}" width="16" height="16"'
        self.assertEqual([], check(fmap(falling('FallingStone', STONE_ZONE, box=STONE_BOX))))
        self.assertEqual([], check(with_tiles(fmap(falling('FallingStone', STONE_ZONE, box=box(48))), row=2, column=25)),
                         'directly under a drawn tile row, no collision')
        self.assertEqual([], check(fmap(falling('FallingStone', STONE_ZONE, box=box(48)), collisions='<object id="7" x="0" y="320" width="640" height="48"/>'
                                         '<object id="8" x="384" y="0" width="64" height="48"/>')), 'directly under a solid block')
        self.assertIn('mid-air', check(fmap(falling('FallingStone', STONE_ZONE, box=box(48))))[0], 'under nothing')
        self.assertIn('mid-air', check(with_tiles(fmap(falling('FallingStone', STONE_ZONE, box=box(32))), row=2, column=25))[0],
                      'inside the drawn row, not under it')
        self.assertIn('mid-air', check(with_tiles(fmap(falling('FallingStone', STONE_ZONE, box=box(48))), row=2, column=30))[0],
                      'a tile row beside the column')
        for gid in sorted(links.CANOPY_GIDS):   # D112: the canopy clump is foliage for the vines, not a row a stone hangs from
            self.assertIn('mid-air', check(with_tiles(fmap(falling('FallingStone', STONE_ZONE, box=box(48))), row=2, column=25, gid=gid))[0],
                          f'canopy gid {gid}')

    def test_a_stone_at_the_top_of_a_tall_room_would_fall_from_out_of_view_and_is_refused(self):
        """#792: in a room taller than view + 8 the camera's top edge lies below the room top; a stone there starts out of view, away from its lip."""
        tall = fmap(falling('FallingStone', STONE_ZONE, box=STONE_BOX), collisions='<object id="7" x="0" y="480" width="640" height="48"/>')
        tall = tall.replace('height="23"', 'height="33"').replace('y="272" width="48" height="48"', 'y="432" width="48" height="48"')
        self.assertTrue(any('above its lip' in e for e in check(tall)), check(tall))

    def test_a_stone_in_a_tall_cave_hangs_within_eight_pixels_of_the_pictures_top_for_a_hero_in_its_zone(self):
        """#981, D309: the burrow cave is 544 px high and its camera follows the hero, so seen_top is the room's top and the 8 px rule would pass any lip; the rule is
        that the lip lies within 8 px of the picture's top for a hero on the floor of the zone, the rise slack included. Mutation of the shipped map: its ceiling step
        over ledge B back at y 96 (the first build) puts the lip of stone 9742 38.96 px (the steady camera with the full rise slack; 30 px with the real camera) over the picture's top, and only that stone is refused; the stones over C stand."""
        text = (ROOT / 'assets/tiles/forest/forest-burrow-cave.tmx').read_text(encoding='utf-8')
        self.assertEqual([], [e for e in check(text, 'forest-burrow-cave.tmx') if 'picture' in e])
        mutated = text.replace('<object id="9713" name="cave-ceiling" x="480" y="48" width="240" height="80"/>', '<object id="9713" name="cave-ceiling" x="480" y="48" width="240" height="48"/>')
        for stone in ('9742', '9743', '9744'):
            mutated = re.sub(rf'(<object id="{stone}" [^>]*y=")144"', r'\g<1>112"', mutated)
        errors = [e for e in check(mutated, 'forest-burrow-cave.tmx') if 'picture' in e]
        self.assertEqual(1, len(errors), errors)
        self.assertIn('[9742]', errors[0])
        self.assertIn("hangs 38.96 px over the picture's top", errors[0])

    def test_the_lip_rule_reads_the_cameras_numbers_from_the_game(self):
        room = (0.0, 0.0, 960.0, 544.0)
        self.assertAlmostEqual(304 + 24 * 1.29 - 200, links.tall_camera_top(room, 360.0, 352.0), 2)
        self.assertEqual(0.0, links.tall_camera_top(room, 360.0, 144.0))
        self.assertEqual(184.0, links.tall_camera_top(room, 360.0, 480.0))
        self.assertFalse(links.lip_in_view(room, True, 360.0, 96.0, (496.0, 320.0, 48.0, 32.0)))
        self.assertTrue(links.lip_in_view(room, True, 360.0, 128.0, (496.0, 320.0, 48.0, 32.0)))
        self.assertTrue(links.lip_in_view(room, False, 360.0, 0.0, (496.0, 320.0, 48.0, 32.0)), 'a room that is not a cave is never tall')

    def test_the_camera_numbers_are_the_games(self):
        """The tool reads the follow's slack, the camera's reach and the one-screen slack from the Java sources, so a change there moves the rule here; the numbers of the day are pinned."""
        self.assertAlmostEqual(24 * 1.29, links.rise_slack(), 4)
        self.assertEqual(16.0, links.ONE_SCREEN_SLACK)
        self.assertEqual(200.0, links.java_constant(links.PLAYER_JAVA, 'UP_FOLLOW'))
        with unittest.mock.patch.object(links, "VERTICAL_CAMERA_FOLLOW_JAVA", ROOT / 'tools' / 'test_check_tiled_links.py'):
            with self.assertRaises(ValueError):
                links.rise_slack()

    def test_seen_top_is_the_rooms_top_only_in_a_tall_cave(self):
        self.assertEqual(0.0, links.seen_top((0.0, 0.0, 960.0, 544.0), True, 360.0))
        self.assertEqual(184.0, links.floor_camera_top((0.0, 0.0, 960.0, 544.0), 360.0))
        self.assertEqual(184.0, links.seen_top((0.0, 0.0, 960.0, 544.0), False, 360.0), 'no other room is tall')
        self.assertEqual(8.0, links.seen_top((0.0, 0.0, 960.0, 368.0), True, 360.0))
        self.assertEqual(16.0, links.seen_top((0.0, 0.0, 960.0, 376.0), True, 360.0), '376 px is still one screen')
        self.assertEqual(0.0, links.seen_top((0.0, 0.0, 960.0, 377.0), True, 360.0))

    def test_a_stone_still_carrying_lip_top_is_refused(self):
        lip = '<property name="lipTop" value="48"/>'
        self.assertIn('removed (#792)', check(fmap(falling('FallingStone', STONE_ZONE, lip, STONE_BOX)))[0])

    def test_forest_2s_stone_would_float_under_a_canopy_instead_of_its_block(self):
        """Mutation of the shipped map: the soil block over forest-2's stone (4 columns, rows 0 to 2) swapped for canopy, its collision block (id 5497, #947) gone, fails."""
        import re
        shipped = shipped_map_of('forest-2', 5497)
        text = shipped.read_text(encoding='utf-8')
        first = int(float(ET.fromstring(text.encode()).find(".//object[@id='5497']").get('x'))) // 16
        match = re.search(r'(<layer [^>]*name="Background"[^>]*>\s*<data encoding="csv">\s*)(.*?)(</data>)', text, re.S)
        rows = [line.rstrip(',').split(',') for line in match.group(2).strip().splitlines()]
        for r in range(3):
            for c in range(first, first + 4):
                rows[r][c] = '61'
        mutated = text[:match.start(2)] + ',\n'.join(','.join(row) for row in rows) + '\n' + text[match.end(2):]
        mutated, removed = re.subn(r'<object id="5497"[^>]*/>', '', mutated)
        self.assertEqual(1, removed)
        import tempfile
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / shipped.name
            path.write_text(mutated, encoding='utf-8')
            self.assertTrue(any('mid-air' in e for e in links.check_map(path)))

    def test_a_misspelled_falling_trap_property_is_refused(self):
        errors = check(fmap(falling('FallingStone', STONE_ZONE, '<property name="liptop" value="48"/>', STONE_BOX)))
        self.assertIn("unknown property liptop", errors[0])
        self.assertIn('unknown property', check(fmap(falling('FallingBranch', extra='<property name="zonex" value="1"/>')))[0])
        self.assertIn('removed (#792)', check(fmap(falling('FallingBranch', extra='<property name="lipTop" value="240"/>')))[0])

    def test_skin_names_are_read_from_the_java_class(self):
        self.assertEqual(('forest', 'bough', 'roof-bough'), links.falling_stone_skins())

    def test_every_java_fixture_agrees_with_the_checker(self):
        self.assertEqual([], links.check_map(TILES / 'falling-traps-test.tmx'))
        bad = sorted(TILES.glob('falling-bad-*-test.tmx'))
        self.assertGreaterEqual(len(bad), 13)
        for path in bad:
            self.assertTrue(links.check_map(path), f'{path.name} must fail like the Java loader does')


class ExplosiveTrapLinksTest(unittest.TestCase):
    """D47: mirror of ExplosiveTrap.problem (bypass = open floor and headroom; blast square clear of standing places)."""
    FLOOR = '<object id="9" x="0" y="320" width="640" height="48"/>'
    STUMP = '<object id="3" type="ExplosiveStump" x="288" y="304" width="16" height="16"/>'
    ROOT = '<object id="3" type="ExplosiveRoot" x="288" y="296" width="16" height="24"/>'
    ROOM = ('<objectgroup name="Rooms"><object name="one" type="Room" x="0" y="0" width="640" height="368"/>'
            '<object name="one" type="RoomStart" x="32" y="272"><point/></object>'
            '<object name="one" type="RoomExit" x="600" y="272" width="32" height="48"/></objectgroup>')

    def explosive(self, trap=STUMP, spawn='', collisions=FLOOR, rooms=ROOM):
        return check(tmx(trap + spawn, collisions=collisions).replace('<objectgroup name="Spawn', rooms + '<objectgroup name="Spawn', 1))

    def test_a_stump_and_a_root_on_open_floor_pass(self):
        self.assertEqual([], self.explosive())
        self.assertEqual([], self.explosive(self.ROOT))
        self.assertEqual([], self.explosive(rooms=''))

    def test_no_bypass_without_floor_or_run_up(self):
        self.assertIn('open floor', self.explosive(collisions='')[0])
        pit = '<object id="9" x="0" y="320" width="330" height="48"/><object id="8" x="400" y="320" width="240" height="48"/>'
        self.assertIn('open floor', self.explosive(collisions=pit)[0])
        ledge = self.STUMP.replace('y="304"', 'y="288"')
        self.assertIn('open floor', self.explosive(ledge)[0])

    def test_no_bypass_under_a_low_ceiling_in_a_corridor_or_behind_a_pillar(self):
        ceiling = '<object id="8" x="200" y="240" width="200" height="16"/>'
        self.assertIn('free height', self.explosive(collisions=self.FLOOR + ceiling)[0])
        pillar = '<object id="8" x="340" y="240" width="16" height="80"/>'
        self.assertIn('free height', self.explosive(collisions=self.FLOOR + pillar)[0])
        far = '<object id="8" x="372" y="240" width="16" height="80"/>'  # beyond the 64 px landing: not in the way
        self.assertEqual([], self.explosive(collisions=self.FLOOR + far))
        high = '<object id="8" x="200" y="200" width="200" height="16"/>'  # 104 px of headroom
        self.assertEqual([], self.explosive(collisions=self.FLOOR + high))
        wall = ('<object id="6" type="Actionable" x="352" y="240" width="16" height="48"><properties>'
                '<property name="type" value="Wall"/></properties></object>')
        self.assertIn('free height', self.explosive(spawn=wall)[0])
        falling = '<object id="6" type="FallingPlatform" x="288" y="300" width="32" height="16"/>'
        self.assertIn('own column', self.explosive(spawn=falling)[0])

    def test_the_blast_square_may_not_cover_the_entrance_or_the_exit(self):
        self.assertIn('entrance', self.explosive(self.STUMP.replace('x="288"', 'x="64"'))[0])
        self.assertIn('exit', self.explosive(rooms=self.ROOM.replace('x="600" y="272"', 'x="320" y="272"'))[0])
        self.assertEqual([], self.explosive(rooms=self.ROOM.replace('x="600" y="272"', 'x="336" y="272"')))

    def test_the_blast_square_must_stay_inside_the_room_and_size_is_required(self):
        low_room = self.ROOM.replace('height="368"', 'height="330"')
        self.assertIn('blast square leaving the room', self.explosive(rooms=low_room)[0])
        self.assertIn('positive bounds', self.explosive(self.STUMP.replace('width="16"', 'width="0"'))[0])
        self.assertTrue(any('Collisions layer' in e for e in check(tmx(collisions=self.FLOOR + self.STUMP))))

    def test_every_java_explosive_fixture_agrees_with_the_checker(self):
        self.assertEqual([], links.check_map(TILES / 'explosive-test.tmx'))
        self.assertEqual([], links.check_map(TILES / 'explosive-shield.tmx'))
        for name in ('corridor', 'pit', 'pillar', 'entrance'):
            self.assertTrue(links.check_map(TILES / f'explosive-{name}.tmx'), f'explosive-{name}.tmx must fail like the Java loader does')


class RollingTrunkLinksTest(unittest.TestCase):
    """D221: mirror of RollingTrunk.problem and RollingTrunk.course, run on the fixture maps of RollingTrunkTest."""
    TILES = links.ROOT / 'core' / 'src' / 'test' / 'resources' / 'tiles'

    def fixture(self, name, edit=lambda text: text):
        return check(edit((self.TILES / f'rolling-trunk-{name}.tmx').read_text(encoding='utf-8')))

    def test_the_fixture_rooms_pass_in_both_directions(self):
        for name in ('test', 'mirror', 'pit', 'steps', 'two', 'lance', 'puffball'):
            self.assertEqual([], [e for e in self.fixture(name) if 'RollingTrunk' in e], name)

    def test_a_room_without_a_hollow_fails_like_the_java_check(self):
        errors = self.fixture('bad')
        self.assertTrue(any('RollingTrunk' in e and 'needs a hollow' in e for e in errors), errors)

    def test_the_rules_of_the_load_check_fire(self):
        def trunk(edit):
            return [e for e in self.fixture('test', edit) if 'RollingTrunk' in e]
        self.assertIn('numeric trigger', trunk(lambda t: t.replace('name="trigger" type="float" value="384"', 'name="trigger" type="float" value="soon"'))[0])
        self.assertIn('at least 160', trunk(lambda t: t.replace('value="384"', 'value="500"'))[0])
        self.assertIn('needs a hollow', trunk(lambda t: t.replace('value="384"', 'value="330"'))[0])
        self.assertEqual([], trunk(lambda t: t.replace('value="384"', 'value="352"')))
        self.assertIn('solid floor', trunk(lambda t: t.replace('x="584" y="240"', 'x="584" y="200"'))[0])
        self.assertIn('box', trunk(lambda t: t.replace('x="584" y="240" width="48" height="48"', 'x="584" y="240" width="48" height="32"'))[0])

    def test_the_course_is_the_floor_it_rolls_on(self):
        solids = [(0, 304, 256, 368), (256, 352, 288, 368), (288, 304, 1024, 368), (560, 288, 656, 304), (144, 288, 160, 304)]
        last, wall, open_ended, hollows, lowest, highest = links.trunk_course(608, 288, -1, solids, 0)
        self.assertEqual((last, wall, open_ended), (427, True, False))
        self.assertEqual(hollows, [(256.0, 288.0, 48.0)])
        self.assertEqual((lowest, highest), (288.0, 304.0))
        pit = [(0, 304, 100, 368), (132, 304, 400, 368)]
        self.assertEqual(links.trunk_course(300, 304, -1, pit, 0)[3], [(100.0, 132.0, float('inf'))], 'a bottomless 32 px gap is bridged; problem() rejects its depth')
        wide = [(0, 304, 100, 368), (133, 304, 400, 368)]
        self.assertEqual(links.trunk_course(300, 304, -1, wide, 0)[3], [], 'a 33 px gap is a pit')

    # trunk_problems on hand-built elements, the same cases as RollingTrunkTest.theFixtureRoomPassesAndEveryRuleOfTheLoadCheckFires
    ROOM_BOX = [0.0, 0.0, 1024.0, 368.0]

    @staticmethod
    def element(kind_, x, y, w, h, **props):
        o = ET.Element('object', {'type': kind_, 'x': str(x), 'y': str(y), 'width': str(w), 'height': str(h)})
        if props:
            holder = ET.SubElement(o, 'properties')
            for key, value in props.items():
                ET.SubElement(holder, 'property', {'name': key, 'value': str(value)})
        return o

    def floor(self, hollow_at=256, hollow_width=32, bottom=352, extra=()):
        e = self.element
        return [e('', 0, 304, hollow_at, 64), e('', hollow_at, bottom, hollow_width, 16), e('', hollow_at + hollow_width, 304, 1024 - hollow_at - hollow_width, 64),
                e('', 560, 288, 96, 16), e('', 144, 288, 16, 16), e('Wall', 0, 0, 16, 304), e('Wall', 1008, 0, 16, 304), *extra]

    def trunk(self, trigger='384', collisions=None, **kw):
        o = self.element('RollingTrunk', 584, 240, 48, 48, **({'trigger': trigger} if trigger is not None else {}), **kw)
        return links.trunk_problems(o, self.floor() if collisions is None else collisions, [], self.ROOM_BOX, [])

    def test_a_platform_is_no_floor_and_the_48_px_are_covered_from_end_to_end(self):
        """The trunk stands over x 584 to 632 on a block at y 288; floors elsewhere stay as the fixture has them."""
        e = self.element
        rest = [c for c in self.floor() if c.get('x') != '560']
        self.assertEqual([], self.trunk(collisions=rest + [e('', 560, 288, 96, 16)]))
        self.assertIn('solid floor', self.trunk(collisions=rest + [e('Platform', 560, 288, 96, 16)])[0])
        self.assertIn('solid floor', self.trunk(collisions=rest + [e('', 560, 288, 60, 16)])[0])
        self.assertIn('solid floor', self.trunk(collisions=rest + [e('', 590, 288, 66, 16)])[0])

    def test_every_rule_of_the_java_check_fires_here_too(self):
        self.assertEqual([], self.trunk())
        self.assertIn('at least 160', self.trunk('500')[0])
        self.assertIn('at most 288', self.trunk('319')[0])
        self.assertIn('at most 288', self.trunk('100')[0])
        self.assertEqual([], self.trunk('448'))
        self.assertIn('finite', self.trunk('NaN')[0])
        self.assertIn('finite', self.trunk('inf')[0])
        self.assertIn('numeric trigger', self.trunk(None)[0])
        self.assertIn("unknown property 'speed'", self.trunk(speed='9')[0])
        self.assertIn('needs a hollow', self.trunk('330')[0])
        self.assertEqual([], self.trunk('352'))
        self.assertIn('needs a hollow', self.trunk('351')[0])

    def test_a_shelter_hollow_is_exactly_32_wide_and_48_deep(self):
        self.assertIn('needs a hollow', self.trunk(collisions=self.floor(hollow_width=16))[0])
        self.assertIn('needs a hollow', self.trunk(collisions=self.floor(bottom=336))[0], '32 deep does not shelter')
        self.assertIn('deeper than 48', self.trunk(collisions=self.floor(bottom=368))[0])

    def test_a_bottomless_gap_is_refused_in_plain_words_not_a_crash(self):
        gap = [o for o in self.floor() if o.get('y') != '352']
        self.assertIn('no floor', self.trunk(collisions=gap)[0])

    def test_a_hollow_between_the_line_and_the_trunk_is_refused(self):
        e = self.element
        between = [o for o in self.floor() if o.get('x') != '288'] + [e('', 288, 304, 200, 64), e('', 488, 352, 32, 16), e('', 520, 304, 504, 64)]
        self.assertIn('between its trigger line and the trunk', self.trunk(collisions=between)[0])

    def test_a_step_at_the_hollows_far_lip_stops_the_trunk_inside_it(self):
        lip = self.floor(extra=[self.element('', 240, 288, 16, 16)])
        self.assertIn('needs a hollow', self.trunk(collisions=lip)[0])
        solids = [(0, 304, 256, 368), (256, 352, 288, 368), (288, 304, 1024, 368), (240, 288, 256, 304)]
        last, wall, open_ended, hollows, *_ = links.trunk_course(608, 304, -1, solids, 0)
        self.assertEqual((last, wall, open_ended, len(hollows)), (331, True, False, 1))

    def test_the_whole_roll_is_swept_for_flowers_decoys_and_the_foreground(self):
        o = self.element('RollingTrunk', 584, 240, 48, 48, trigger=384)
        room = self.element('Room', 0, 0, 1024, 368)
        sweep = links.trunk_sweep(o, self.floor(), [room])
        self.assertEqual(sweep[0], 181 - 22)
        self.assertEqual(sweep[0] + sweep[2], 608 + 22)
        self.assertEqual(sweep[1], 288 - 24 - 22)
        self.assertEqual(links.trunk_sweep(o, self.floor(), []), [584.0, 240.0, 48.0, 48.0], 'no room read: its own box')

    def test_the_constants_are_read_from_the_java_class(self):
        self.assertEqual((links.TRUNK_SIZE, links.TRUNK_RADIUS, links.TRUNK_DEPTH), (48.0, 22.0, 48.0))
        with self.assertRaises(ValueError):
            links.trunk_constant('NO_SUCH_CONSTANT')


class DeadfallLinksTest(unittest.TestCase):
    """D88: mirror of DeadfallTrap.problem (the bough's size, swing, floor run, free swing and approach, standing places)."""
    FLOOR = '<object id="9" x="0" y="320" width="640" height="48"/>'
    TRAP = '<object id="3" type="Deadfall" x="288" y="237" width="112" height="24"/>'  # pivot x 336, floor 320, vine x 196-212
    ROOM = ('<objectgroup name="Rooms"><object name="one" type="Room" x="0" y="0" width="640" height="368"/>'
            '<object name="one" type="RoomStart" x="32" y="272"><point/></object>'
            '<object name="one" type="RoomExit" x="576" y="272" width="32" height="48"/></objectgroup>')

    def deadfall(self, trap=TRAP, spawn='', collisions=FLOOR, rooms=ROOM):
        return check(tmx(trap + spawn, collisions=collisions).replace('<objectgroup name="Spawn', rooms + '<objectgroup name="Spawn', 1))

    def test_a_deadfall_on_open_floor_passes_either_way(self):
        self.assertEqual([], self.deadfall())
        right = self.TRAP.replace('/>', '><properties><property name="swing" value="right"/></properties></object>')
        self.assertEqual([], self.deadfall(right.replace('x="288"', 'x="160"')))

    def test_size_and_swing_are_checked(self):
        self.assertIn('112x24', self.deadfall(self.TRAP.replace('width="112"', 'width="96"'))[0])
        up = self.TRAP.replace('/>', '><properties><property name="swing" value="up"/></properties></object>')
        self.assertIn("swing 'up'", self.deadfall(up)[0])

    def test_a_platform_is_floor_and_the_run_is_covered_from_end_to_end(self):
        """The run is x 132 to 392 here; a one-way platform counts as floor, a floor late by 4 px or short by 4 px does not."""
        def floor(x, w, kind_=''):
            return f'<object id="9" type="{kind_}" x="{x}" y="320" width="{w}" height="48"/>'
        self.assertEqual([], self.deadfall(collisions=floor(132, 260, 'Platform')))
        self.assertIn('solid floor', self.deadfall(collisions=floor(136, 256))[0])
        self.assertIn('solid floor', self.deadfall(collisions=floor(132, 256))[0])
        self.assertIn('solid floor', self.deadfall(collisions=floor(132, 260, 'QuickSand'))[0])

    def test_a_pit_a_pillar_in_the_swing_and_a_low_ceiling_over_the_vine_fail(self):
        pit = '<object id="9" x="0" y="320" width="300" height="48"/><object id="8" x="340" y="320" width="300" height="48"/>'
        self.assertIn('solid floor', self.deadfall(collisions=pit)[0])
        self.assertIn("log's swing", self.deadfall(collisions=self.FLOOR + '<object id="8" x="390" y="280" width="16" height="40"/>')[0])
        self.assertIn('free height', self.deadfall(collisions=self.FLOOR + '<object id="8" x="180" y="240" width="48" height="16"/>')[0])
        wall = ('<object id="6" type="Actionable" x="300" y="200" width="16" height="48"><properties>'
                '<property name="type" value="Wall"/></properties></object>')
        self.assertIn("log's swing", self.deadfall(spawn=wall)[0])

    def test_the_entrance_may_not_be_on_the_vine_and_no_standing_place_in_the_band(self):
        self.assertIn('trip vine under the room entrance', self.deadfall(rooms=self.ROOM.replace('x="32" y="272"', 'x="182" y="272"'))[0])
        self.assertIn('through the room exit', self.deadfall(rooms=self.ROOM.replace('x="576" y="272"', 'x="330" y="272"'))[0])

    def test_the_geometry_is_read_from_the_java_class(self):
        self.assertEqual(links.DEADFALL_BOUGH, (112.0, 24.0))
        self.assertEqual(links.DEADFALL_VINE, (124.0, 140.0, 5.0))
        self.assertEqual(links.DEADFALL_SWEEP_HALF, 68.0)
        self.assertEqual(links.DEADFALL_BAND, (62.0, 33.0))
        with self.assertRaises(ValueError):
            links.deadfall_constant('NO_SUCH_CONSTANT')

    def test_it_must_fit_in_its_room_and_stay_out_of_collisions(self):
        self.assertIn('inside its room', self.deadfall(self.TRAP.replace('x="288"', 'x="120"'))[0])
        self.assertTrue(any('Collisions layer' in e for e in check(tmx(collisions=self.FLOOR + self.TRAP))))


class HoneyFungusLinksTest(unittest.TestCase):
    """D63: mirror of FungusTrap.problem (thorn jump envelope, zone off the entrance, the lethal cloud kept 48 px clear)."""
    FLOOR = '<object id="9" x="0" y="320" width="640" height="48"/>'
    ROOM = ('<objectgroup name="Rooms"><object name="one" type="Room" x="0" y="0" width="640" height="368"/>'
            '<object name="one" type="RoomStart" x="32" y="272"><point/></object>'
            '<object name="one" type="RoomExit" x="600" y="272" width="32" height="48"/></objectgroup>')

    @staticmethod
    def fungus(kind_='FalseHoneyFungus', x=288, props=''):
        body = f'<properties>{props}</properties>' if props else ''
        return f'<object id="3" type="{kind_}" x="{x}" y="304" width="24" height="16">{body}</object>'

    def run_map(self, trap, spawn='', collisions=FLOOR, rooms=ROOM):
        return check(tmx(trap + spawn, collisions=collisions).replace('<objectgroup name="Spawn', rooms + '<objectgroup name="Spawn', 1))

    def test_both_types_on_open_floor_pass(self):
        self.assertEqual([], self.run_map(self.fungus()))
        self.assertEqual([], self.run_map(self.fungus('HoneyFungus')))
        self.assertEqual([], self.run_map(self.fungus(), rooms=''))

    def test_no_bypass_without_floor_run_up_or_headroom(self):
        self.assertIn('open floor', self.run_map(self.fungus(), collisions='')[0])
        pit = '<object id="9" x="0" y="320" width="300" height="48"/><object id="8" x="400" y="320" width="240" height="48"/>'
        self.assertIn('open floor', self.run_map(self.fungus(), collisions=pit)[0])
        ceiling = '<object id="8" x="200" y="240" width="200" height="16"/>'
        self.assertIn('free height', self.run_map(self.fungus(), collisions=self.FLOOR + ceiling)[0])
        self.assertIn('free height', self.run_map(self.fungus('HoneyFungus'), collisions=self.FLOOR + ceiling)[0])

    def test_the_lethal_one_needs_zone_sides_of_64_and_the_harmless_one_only_24(self):
        small = '<property name="zone" value="40"/>'
        self.assertIn('at least 64', self.run_map(self.fungus(props=small))[0])
        self.assertEqual([], self.run_map(self.fungus('HoneyFungus', props=small)))
        tiny = '<property name="zone" value="16"/>'
        self.assertIn('at least 24', self.run_map(self.fungus('HoneyFungus', props=tiny))[0])
        self.assertIn('plain number', self.run_map(self.fungus(props='<property name="zone" value="NaN"/>'))[0])
        self.assertIn('needs a zone', self.run_map(self.fungus(props='<property name="zone" value="-5"/>'))[0])

    def test_the_zone_may_not_cover_the_entrance_and_the_cloud_keeps_48_px_from_standing_places(self):
        self.assertIn('entrance', self.run_map(self.fungus(x=100))[0])
        # Harmless with a short zone: 24 px of zone clears the entrance body (x 50..61) at x 100, the lethal one never would.
        self.assertEqual([], self.run_map(self.fungus('HoneyFungus', x=100, props='<property name="zone" value="30"/>')))
        self.assertIn('exit', self.run_map(self.fungus(x=540, props='<property name="zoneRight" value="0"/><property name="zoneLeft" value="64"/>'))[0])
        for x, named in ((350, True), (372, False)):
            errors = self.run_map(self.fungus(), rooms=self.ROOM.replace('x="600" y="272"', f'x="{x}" y="272"'))
            self.assertEqual(named, any('exit' in e for e in errors), (x, errors))

    def test_the_envelope_stays_inside_the_room_and_size_is_required(self):
        self.assertIn('inside its room', self.run_map(self.fungus(x=10))[0])
        self.assertIn('positive bounds', self.run_map(self.fungus().replace('width="24"', 'width="0"'))[0])
        self.assertTrue(any('Collisions layer' in e for e in check(tmx(collisions=self.FLOOR + self.fungus()))))


FLOOR = '<object id="9" x="0" y="320" width="400" height="48"/>'


def decor(kind_='bush', box='x="64" y="296" width="32" height="24"'):
    return f'<object id="7" name="Bush" type="Decor" {box}><properties><property name="kind" value="{kind_}"/></properties></object>'


def spawn_of(objects):
    return list(ET.fromstring('<objectgroup>' + objects + '</objectgroup>'))


class DecorLinksTest(unittest.TestCase):
    def test_a_bush_standing_on_the_floor_passes(self):
        self.assertEqual([], check(tmx(decor(), FLOOR)))

    def test_unknown_kind_missing_kind_and_bad_size_fail(self):
        self.assertIn("unknown kind 'tree'", check(tmx(decor('tree'), FLOOR))[0])
        self.assertIn("unknown kind ''", check(tmx(decor(''), FLOOR))[0])
        self.assertIn('positive size', check(tmx(decor(box='x="64" y="320" width="0" height="0"'), FLOOR))[0])

    def test_a_floating_or_sunken_bush_is_named(self):
        self.assertIn('not on the top of a solid block', check(tmx(decor(box='x="64" y="290" width="32" height="24"'), FLOOR))[0])
        self.assertIn('not on the top of a solid block', check(tmx(decor(box='x="64" y="300" width="32" height="24"'), FLOOR))[0])
        self.assertIn('not on the top of a solid block', check(tmx(decor(box='x="500" y="296" width="32" height="24"'), FLOOR))[0])

    def test_the_kinds_are_read_from_the_java_table(self):
        # trunk: #349 (D80), snag: D122, the second trunk and the three crowns: #635 (D162; they replaced #421's crown)
        # flowers: #833 (D202), the harmless flower decoy: brushes like the bush, never still; flower-one, flower-tall, flower-two: #840
        # the Swamp's six: D344
        self.assertEqual({'bog-snag', 'bridge-post', 'bush', 'ledum', 'cattail', 'cotton-grass', 'lily-pad', 'lily-pad-small', 'duckweed', 'flowers', 'flower-one', 'flower-tall', 'flower-two', 'lookalike', 'trunk', 'trunk-knot', 'snag', 'crown-droop', 'crown-broad', 'crown-round',
                          'crown-droop-fine', 'crown-broad-fine', 'crown-round-fine'}, set(links.decor_kinds()))
        self.assertEqual(('lookalike',), links.decor_still_kinds())  # the flowers are not still
        self.assertEqual({'crown-droop', 'crown-broad', 'crown-round', 'crown-droop-fine', 'crown-broad-fine', 'crown-round-fine'},
                         set(links.decor_hanging_kinds()))
        self.assertEqual({'trunk', 'trunk-knot', 'snag', 'bog-snag'}, set(links.decor_trunk_kinds()))

    def test_what_floats_lies_whole_on_black_water_and_never_over_a_hummock(self):
        self.assertEqual({'lily-pad', 'lily-pad-small', 'duckweed'}, set(links.decor_floating_kinds()))
        water = '<object id="8" name="Water" type="BlackWater" x="64" y="320" width="96" height="48"/>'
        pad = lambda x, y=316: decor('lily-pad', f'x="{x}" y="{y}" width="20" height="4"')
        self.assertEqual([], check(tmx(pad(80) + water, FLOOR)))
        for wrong in (pad(150), pad(80, 312), pad(200)):  # over its edge, above it, on dry ground
            self.assertIn('not on the surface of black water', check(tmx(wrong + water, FLOOR))[0])
        post = '<object id="9" name="Post" type="Hummock" x="90" y="288" width="48" height="16"/>'
        self.assertIn('floats over the Hummock', links.check_bog_decor(spawn_of(pad(80) + water + post))[0])

    def test_a_swamp_plant_keeps_clear_of_the_trap_it_could_be_taken_for(self):
        cattail = decor('cattail', 'x="64" y="276" width="32" height="44"')
        reed = lambda x: f'<object id="9" name="Reed" type="ThornRoot" x="{x}" y="296" width="16" height="24"/>'
        self.assertIn('within 48 px of the ThornRoot', links.check_bog_decor(spawn_of(cattail + reed(143)))[0])
        self.assertEqual([], links.check_bog_decor(spawn_of(cattail + reed(144))))
        self.assertEqual([], links.check_bog_decor(spawn_of(decor('ledum', 'x="64" y="296" width="32" height="24"') + reed(100))))

    def test_a_crown_hangs_from_the_room_top_or_a_solid_underside_not_from_the_floor(self):
        crown = lambda y: decor('crown-round', f'x="64" y="{y}" width="160" height="144"')
        room = '<objectgroup name="Rooms"><object name="one" type="Room" x="0" y="0" width="400" height="368"/></objectgroup>'
        self.assertEqual([], check(tmx(crown(0), FLOOR).replace('<objectgroup name="Spawn', room + '<objectgroup name="Spawn', 1)))
        self.assertEqual([], check(tmx(crown(16), CEILING + FLOOR)))  # under a solid block
        self.assertIn("neither the room's top nor the bottom of a solid block", check(tmx(crown(20), CEILING + FLOOR))[0])
        self.assertIn("neither the room's top", check(tmx(crown(280), FLOOR))[0])  # standing on the floor is not hanging


CEILING = '<object id="8" x="0" y="0" width="400" height="16"/>'
STONE = '<object id="5" name="Stone" type="FallingStone" x="120" y="16" width="16" height="16"/>'


def vine(box='x="100" y="16" width="8" height="40"'):
    return f'<object id="6" name="Vine" type="HangingVine" {box}/>'


def vine_errors(text):
    return [e for e in check(text) if 'HangingVine' in e]


class HangingVineLinksTest(unittest.TestCase):
    def test_a_vine_hanging_from_a_ceiling_block_near_a_stone_passes(self):
        self.assertEqual([], vine_errors(tmx(vine() + STONE, CEILING + FLOOR)))

    def test_a_vine_that_does_not_hang_from_anything_is_named(self):
        self.assertIn("neither the room's top nor the bottom of a solid block",
                      vine_errors(tmx(vine('x="100" y="20" width="8" height="40"') + STONE, CEILING + FLOOR))[0])
        self.assertIn('neither', vine_errors(tmx(vine('x="100" y="10" width="8" height="40"') + STONE, CEILING + FLOOR))[0])

    def test_a_bad_size_fails(self):
        self.assertIn('positive size', vine_errors(tmx(vine('x="100" y="16" width="0" height="0"') + STONE, CEILING))[0])

    def test_a_vine_with_no_stone_in_reach_is_dead_art(self):
        self.assertIn('no FallingStone', vine_errors(tmx(vine(), CEILING + FLOOR))[0])
        far = '<object id="5" name="Stone" type="FallingStone" x="300" y="16" width="16" height="16"/>'
        self.assertIn('no FallingStone', vine_errors(tmx(vine() + far, CEILING + FLOOR))[0])

    def test_the_reach_is_read_from_the_java_class(self):
        self.assertEqual(160.0, links.vine_reach())

    def test_the_shipped_vines_pass_in_every_map(self):
        levels = links.tmx.level_names()
        self.assertEqual(6, len(levels))  # forest-0 to forest-4 and swamp-1: the count of built levels, so one that vanishes (or arrives unchecked) is seen
        for path in (path for level in levels for path in links.tmx.level_maps(level)):
            self.assertEqual([], [e for e in links.check_map(path) if 'HangingVine' in e], path.name)


class BranchPlacementTest(unittest.TestCase):
    """#349 (D80): the rotten branch's D69 side margin and fall depth, the same boundary FallingPlatform.branchProblem pins in Forest1TreeTest."""

    @staticmethod
    def obj(kind, x, y, w=32, h=16, skin='branch'):
        import xml.etree.ElementTree as ET
        props = f'<properties><property name="skin" value="{skin}"/></properties>' if skin else ''
        return ET.fromstring(f'<object id="9" type="{kind}" x="{x}" y="{y}" width="{w}" height="{h}">{props}</object>')

    def problems(self, platform_x, platform_y):
        branch = self.obj('FallingPlatform', 300, 80)
        floor = self.obj('', 0, 320, 640, 48, skin=None)
        collisions = [floor, self.obj('Platform', platform_x, platform_y)]
        return links.branch_problems(branch, collisions, [0, 0, 640, 368], (0, 272), [(0, 288, 16, 32)])

    def test_sixteen_pixels_beside_passes_and_fifteen_fails_on_either_side(self):
        margin = links.platform_constant('BRANCH_SIDE_MARGIN')
        self.assertEqual(16.0, margin)
        self.assertEqual([], self.problems(300 + 32 + 16, 128))
        self.assertIn('D69', self.problems(300 + 32 + 15, 128)[0])
        self.assertEqual([], self.problems(300 - 16 - 32, 128))
        self.assertIn('D69', self.problems(300 - 15 - 32, 128)[0])

    def test_within_the_two_hundred_pixel_fall_fails_and_below_it_or_level_passes(self):
        self.assertIn('D69', self.problems(300, 80 + 200)[0])
        self.assertEqual([], self.problems(300, 80 + 201))
        self.assertEqual([], self.problems(300, 80))


class LadderClearanceTest(unittest.TestCase):
    """D126: nothing the hero operates by hand stands within 32 px of a ladder zone, raised or lowered."""
    LADDER = ('<object id="9" name="Ladder" type="Ladder" x="100" y="96" width="16" height="112"><properties>'
              '<property name="dropDistance" type="float" value="112"/></properties></object>')

    def lever_at(self, x, y=304, extra=''):
        return (f'<object id="7" name="Lever" type="Trigger" x="{x}" y="{y}" width="16" height="16">'
                f'<properties>{extra}</properties></object>')

    def errors(self, spawn):
        return [e for e in check(tmx(spawn)) if 'D126' in e]

    def test_a_lever_32_px_from_the_ladder_passes_and_16_px_fails(self):
        self.assertEqual([], self.errors(self.LADDER + self.lever_at(52)))     # gap 32
        self.assertEqual(1, len(self.errors(self.LADDER + self.lever_at(68)))) # gap 16

    def test_the_lowered_span_counts_too(self):
        # The raised ladder spans y 96-208 and the lowered one y 208-320: a lever at the foot is near only when lowered.
        self.assertEqual(1, len(self.errors(self.LADDER + self.lever_at(84, y=304))))

    def test_a_stone_counts_and_a_thrown_at_lever_does_not(self):
        stone = '<object id="8" name="Stone" type="Stone" x="108" y="308" width="12" height="12"/>'
        self.assertEqual(1, len(self.errors(self.LADDER + stone)))
        thrown = self.lever_at(108, extra='<property name="throwActivated" type="bool" value="true"/>')
        self.assertEqual([], self.errors(self.LADDER + thrown))



class PlatformTravelTest(unittest.TestCase):
    """D331: a moving platform's way never runs into a solid block."""

    FLOORS = '<object id="1" x="0" y="304" width="576" height="64"/><object id="2" x="752" y="304" width="80" height="64"/>'

    def travel(self, spawn, collisions=''):
        with tempfile.TemporaryDirectory() as d:
            path = Path(d) / 'm.tmx'
            path.write_text(tmx(spawn, self.FLOORS + collisions), encoding='utf-8')
            return links.check_platform_travel(path)

    @staticmethod
    def platform(x, y, **values):
        return (f'<object id="64" name="belt" type="Escalator" x="{x}" y="{y}" width="64" height="16"><properties>'
                + ''.join(f'<property name="{k}" value="{v}"/>' for k, v in values.items()) + '</properties></object>')

    def test_a_belt_from_lip_to_lip_of_a_pit_only_touches_the_floors(self):
        self.assertEqual([], self.travel(self.platform(576, 304, offPos=3.5)))

    def test_a_platform_parked_in_the_floor_or_running_into_it_at_either_end_fails(self):
        self.assertIn("runs into the solid", self.travel(self.platform(512, 304))[0])
        self.assertIn('x 576-753', self.travel(self.platform(576, 304, offPos=3.53125))[0])
        self.assertIn('x 575-640', self.travel(self.platform(576, 304, offNeg=0.03125))[0])

    def test_a_lift_may_rest_on_the_floor_but_not_sink_into_it(self):
        self.assertEqual([], self.travel(self.platform(100, 192, isVertical='true', offPos=3)))
        self.assertEqual(1, len(self.travel(self.platform(100, 192, isVertical='true', offPos=3.5))))

    def test_quicksand_and_a_one_way_platform_are_no_solids(self):
        for kind in ('QuickSand', 'Platform'):
            self.assertEqual([], self.travel(self.platform(576, 304), f'<object id="3" type="{kind}" x="576" y="304" width="64" height="16"/>'))

    def test_every_shipped_map_passes(self):
        self.assertEqual([], [e for m in links.tmx.map_files() for e in links.check_platform_travel(m)])


class PassageHeightTest(unittest.TestCase):
    """D167: every walkable passage is at least MIN_PASSAGE px high."""

    ROOM = '<objectgroup name="Rooms"><object name="a" type="Room" x="0" y="0" width="640" height="368"/></objectgroup>'
    FLOOR = '<object id="1" x="0" y="304" width="640" height="64"/>'

    def passages(self, collisions='', spawn=''):
        text = tmx(spawn, self.FLOOR + collisions).replace('</map>', self.ROOM + '</map>')
        with tempfile.TemporaryDirectory() as d:
            path = Path(d) / 'm.tmx'
            path.write_text(text, encoding='utf-8')
            return links.check_passages(path)

    @staticmethod
    def box(y, kind='', id=2, height=16, x=100, extra=''):
        type_ = f' type="{kind}"' if kind else ''
        return f'<object id="{id}"{type_} x="{x}" y="{y}" width="32" height="{height}">{extra}</object>'

    @staticmethod
    def props(**values):
        return '<properties>' + ''.join(f'<property name="{k}" value="{v}"/>' for k, v in values.items()) + '</properties>'

    def test_a_one_way_platform_leaves_exactly_the_minimum_or_more(self):
        self.assertEqual([], self.passages(self.box(240, 'Platform')))
        errors = self.passages(self.box(241, 'Platform'))
        self.assertEqual(1, len(errors))
        self.assertIn('47 px high at x 100-132', errors[0])
        self.assertIn('room a', errors[0])

    def test_a_solid_roof_is_judged_and_a_box_resting_on_the_floor_is_not_a_passage(self):
        self.assertIn('32 px high', self.passages(self.box(192, height=80))[0])
        self.assertEqual([], self.passages(self.box(288, 'Platform')), 'a step on the floor leaves nothing to walk under')
        self.assertEqual([], self.passages(self.box(272, height=32)), 'a block standing on the floor')

    def test_two_platforms_over_each_other_and_the_room_ceiling_are_judged(self):
        stack = self.box(240, 'Platform') + self.box(192, 'Platform', id=3)
        self.assertIn('32 px high', self.passages(stack)[0])
        self.assertEqual([], self.passages(self.box(240, 'Platform') + self.box(176, 'Platform', id=3)))
        self.assertIn('the room ceiling', self.passages(self.box(47, 'Platform'))[0])
        self.assertEqual([], self.passages(self.box(48, 'Platform')))

    def test_platforms_side_by_side_make_no_passage(self):
        self.assertEqual([], self.passages(self.box(240, 'Platform') + self.box(224, 'Platform', id=3, x=132)))

    def test_a_solid_that_fills_the_span_hides_it(self):
        filled = self.box(256, height=48) + self.box(272, 'Platform', id=3)
        self.assertEqual([], self.passages(filled))

    def test_quicksand_is_neither_floor_nor_roof(self):
        self.assertEqual([], self.passages(self.box(272, 'QuickSand')))

    def test_a_lift_is_judged_at_both_ends_of_its_travel_and_where_it_starts(self):
        lift = lambda y, neg, pos: self.box(y, 'Escalator', extra=self.props(isVertical='true', offNeg=neg, offPos=pos))
        self.assertEqual([], self.passages(spawn=lift(240, 2, 0)))
        self.assertEqual([], self.passages(spawn=lift(240, 2, 1.5)), 'its lower end rests on the floor')
        self.assertIn('16 px high', self.passages(spawn=lift(240, 2, 1))[0])
        self.assertIn('32 px high', self.passages(spawn=lift(256, 2, 1))[0], 'where it starts')

    def test_a_belt_is_judged_over_its_whole_span(self):
        belt = self.box(256, 'Escalator', x=300, extra=self.props(offNeg=3, offPos=0))
        errors = self.passages(spawn=belt)
        self.assertIn('x 204-332', errors[0])

    def test_falling_platforms_lever_walls_and_ladder_tops_are_judged_where_they_rest(self):
        self.assertIn('32 px high', self.passages(spawn=self.box(256, 'FallingPlatform'))[0])
        wall = self.box(240, 'Actionable', height=32, extra=self.props(type='Wall', movement='vertical'))
        self.assertIn('32 px high', self.passages(spawn=wall)[0], 'a wall standing in the air')
        door = self.box(272, 'Actionable', height=32, extra=self.props(type='Wall', movement='vertical'))
        self.assertIn('32 px high', self.passages(spawn=door)[0], 'raised, 32 px over the floor')
        ladder = self.box(192, 'Ladder', height=64, extra=self.props(dropDistance=64))
        self.assertIn('32 px high', self.passages(spawn=ladder)[0], 'its top, dropped')

    def test_a_piece_belongs_to_the_room_holding_its_centre_as_the_game_loads_it(self):
        rooms = self.ROOM.replace('</objectgroup>', '<object name="b" type="Room" x="640" y="0" width="640" height="368"/></objectgroup>')

        def belt(spawn):
            text = tmx(spawn, self.FLOOR).replace('</map>', rooms + '</map>')
            with tempfile.TemporaryDirectory() as d:
                path = Path(d) / 'm.tmx'
                path.write_text(text, encoding='utf-8')
                return links.check_passages(path)

        travel = self.props(offNeg=0, offPos=3)
        errors = belt(self.box(256, 'Escalator', x=620, extra=travel))
        self.assertEqual(1, len(errors), 'its centre is in room a, though most of its span is past it')
        self.assertIn('room a', errors[0])
        self.assertEqual([], belt(self.box(256, 'Escalator', x=630, extra=travel)),
                         'its centre is in room b: the game never loads it with the floor of room a')


class PitLinksTest(unittest.TestCase):
    """#975 (PR 996 review): a pit of a room kills: no floor in it lies under the room, where the game's strip cannot reach the hero."""

    @staticmethod
    def pit(*blocks, room='Room'):
        floor = ''.join(f'<object id="{i}" x="{x}" y="{y}" width="{w}" height="64" {extra}/>' for i, (x, y, w, extra) in enumerate(((0, 304, 96, ''), (160, 304, 96, ''), *blocks), 1))
        return check(tmx(collisions=floor).replace('</map>', f'<objectgroup name="Rooms"><object id="30" name="r" type="{room}" x="0" y="0" width="256" height="368"/></objectgroup></map>'))

    def test_an_open_pit_is_clean_and_a_hollow_with_its_floor_in_the_room_is_none(self):
        self.assertEqual([], self.pit())
        self.assertEqual([], self.pit((96, 336, 64, '')))
        self.assertEqual([], self.pit((96, 368, 64, '')), 'the hero stands in sight on the bottom edge')
        self.assertEqual([], self.pit((96, 376, 64, 'type="Platform"')), 'a one-way platform is no floor')

    def test_a_floor_under_the_room_is_named(self):
        for room in ('Room', 'SideRoom'):
            errors = self.pit((112, 376, 32, ''), room=room)
            self.assertEqual(1, len(errors), errors)
            self.assertIn('the pit at x 112 has a floor at y 376', errors[0])


class BranchRootLinksTest(unittest.TestCase):
    """D122: a branch always grows from a trunk; its root lies at least MIN_ROOT_OVERLAP px over a trunk's bark."""

    @staticmethod
    def roots(spawn, collisions=''):
        with tempfile.TemporaryDirectory() as d:
            path = Path(d) / 'm.tmx'
            path.write_text(tmx(spawn, collisions), encoding='utf-8')
            return links.check_branch_roots(path)

    @staticmethod
    def trunk(x, kind='trunk', y=32, h=288):
        return (f'<object id="20" name="Trunk" type="Decor" x="{x}" y="{y}" width="16" height="{h}">'
                f'<properties><property name="kind" value="{kind}"/></properties></object>')

    @staticmethod
    def perch(x, mirror=False, y=128):
        flip = '<property name="mirror" type="bool" value="true"/>' if mirror else ''
        return (f'<object id="21" name="Branch" type="Platform" x="{x}" y="{y}" width="32" height="16">'
                f'<properties><property name="skin" value="branch"/>{flip}</properties></object>')

    def test_the_trunk_kinds_are_read_from_the_java_table(self):
        self.assertEqual({'trunk', 'trunk-knot', 'snag', 'bog-snag'}, set(links.decor_trunk_kinds()))  # trunk-knot: #635

    def test_a_branch_beside_a_trunk_passes_on_either_side_and_one_px_further_fails(self):
        # a trunk at x 100 is drawn from x 94; its bark runs from x 97 to 119
        self.assertEqual([], self.roots(self.trunk(100), self.perch(116)))  # root x 116: 4 px over the bark
        self.assertEqual([], self.roots(self.trunk(100), self.perch(117)))  # 3 px passes
        self.assertIn('lies 2 px', self.roots(self.trunk(100), self.perch(118))[0])
        self.assertEqual([], self.roots(self.trunk(100), self.perch(68, mirror=True)))  # root x 99: 3 px
        self.assertIn('lies 2 px', self.roots(self.trunk(101), self.perch(68, mirror=True))[0])  # bark from x 98

    def test_a_branch_with_no_trunk_or_with_the_trunk_on_the_wrong_side_is_named(self):
        self.assertIn('lies 0 px', self.roots('', self.perch(116))[0])
        self.assertIn('on its right', self.roots(self.trunk(100), self.perch(116, mirror=True))[0])
        hive = '<object id="22" name="Hive" type="HangingHive" x="116" y="96" width="24" height="32"/>'
        self.assertEqual([], self.roots(self.trunk(100) + hive))
        self.assertIn('HangingHive', self.roots(self.trunk(80) + hive)[0])

    def test_a_magpie_bough_grows_from_the_trunk_on_its_side(self):
        # #949 (D221): the bird's 32x24 frame at x 130, y 100; its bough starts 16 px before it (left) or ends 16 px after it (right)
        def magpie(side):
            return (f'<object id="23" name="Magpie" type="Magpie" x="130" y="100" width="32" height="24">'
                    f'<properties><property name="trunk" value="{side}"/></properties></object>')
        self.assertEqual([], self.roots(self.trunk(100) + magpie('left')))  # root x 114, 6 px over the bark (97 to 119)
        self.assertIn('lies 0 px', self.roots(self.trunk(60) + magpie('left'))[0])
        self.assertIn('on its left', self.roots(self.trunk(60) + magpie('left'))[0])
        self.assertEqual([], self.roots(self.trunk(170) + magpie('right')))  # root x 177, over the bark (167 to 189)
        self.assertIn('on its right', self.roots(self.trunk(100) + magpie('right'))[0])

    def test_an_owl_bough_grows_from_the_trunk_on_its_side(self):
        # #955 (D250): the bird's 32x32 frame at x 130, y 100; its bough starts 16 px before it (left) or ends 16 px after it (right)
        def owl(side):
            return (f'<object id="24" name="Owl" type="Owl" x="130" y="100" width="32" height="32">'
                    f'<properties><property name="trunk" value="{side}"/></properties></object>')
        self.assertEqual([], self.roots(self.trunk(100) + owl('left')))
        self.assertIn('on its left', self.roots(self.trunk(60) + owl('left'))[0])
        self.assertEqual([], self.roots(self.trunk(170) + owl('right')))
        self.assertIn('on its right', self.roots(self.trunk(100) + owl('right'))[0])

    def test_the_root_must_meet_bark_not_the_cap_or_below_the_trunk(self):
        self.assertIn('lies 0 px', self.roots(self.trunk(100, 'snag', 200, 120), self.perch(116, y=192))[0])  # joint y 198, cap to 206
        self.assertEqual([], self.roots(self.trunk(100, 'snag', 200, 120), self.perch(116, y=208)))
        self.assertIn('lies 0 px', self.roots(self.trunk(100, 'bush', 296, 24), self.perch(116, y=300))[0])  # a bush is no trunk

    def test_the_shipped_maps_pass(self):
        for path in links.tmx.map_files():
            self.assertEqual([], links.check_branch_roots(path), path.name)


class MagpieLinksTest(unittest.TestCase):
    """#949 (D221): mirror of Magpie.problem (trunk side, room, free air and column, 120 to 200 px over its floor, no standing place in sight)."""
    ROOM = (0.0, 0.0, 1024.0, 368.0)
    FLOOR = ET.fromstring('<object x="0" y="320" width="1024" height="48"/>')

    @staticmethod
    def bird(x=512, y=136, trunk='left'):
        props = f'<properties><property name="trunk" value="{trunk}"/></properties>' if trunk else ''
        return ET.fromstring(f'<object id="10" type="Magpie" x="{x}" y="{y}" width="32" height="24">{props}</object>')

    def problems(self, bird, extra=(), standing=()):
        return links.magpie_problems(bird, [self.FLOOR, *extra], self.ROOM, list(standing))

    def test_a_bird_160_px_over_its_floor_with_free_air_is_fine(self):
        self.assertEqual([], self.problems(self.bird()))

    def test_the_trunk_side_is_required(self):
        self.assertIn('trunk property', self.problems(self.bird(trunk=''))[0])
        self.assertIn('trunk property', self.problems(self.bird(trunk='up'))[0])

    def test_the_height_over_the_floor_is_120_to_200(self):
        self.assertIn('not 100', self.problems(self.bird(y=196))[0])   # feet 220, floor 320
        self.assertEqual([], self.problems(self.bird(y=176)))          # 120
        taller = (0.0, -32.0, 1024.0, 400.0)                           # room for the lob over them
        self.assertEqual([], links.magpie_problems(self.bird(y=96), [self.FLOOR], taller, []))   # 200
        self.assertIn('not 208', links.magpie_problems(self.bird(y=88), [self.FLOOR], taller, [])[0])

    def test_the_bird_bough_and_toss_stay_in_the_room_and_clear_of_solids(self):
        self.assertIn('leaving the room', self.problems(self.bird(x=8))[0])      # the bough, 16 px before it, leaves the room
        self.assertIn('leaving the room', self.problems(self.bird(y=20))[0])     # no air for the lob
        self.assertIn('leaving the room', self.problems(self.bird(y=100))[0])
        self.assertEqual([], self.problems(self.bird(y=104)))                    # 104 px is enough
        roof = ET.fromstring('<object x="500" y="96" width="64" height="24"/>')
        self.assertIn('in the way of its throw', self.problems(self.bird(), [roof])[0])
        high, higher = (ET.fromstring(f'<object x="500" y="{y}" width="64" height="8"/>') for y in (26, 20))
        self.assertIn('in the way of its throw', self.problems(self.bird(), [high])[0])   # 102 px over it: in the lob's way (#1287)
        self.assertEqual([], self.problems(self.bird(), [higher]))                        # 108 px: clear of it

    def test_no_magpie_lives_in_a_cave_and_none_has_a_perch_property(self):
        self.assertIn('does not live in a cave', links.magpie_problems(self.bird(), [self.FLOOR], self.ROOM, [], cave=True)[0])
        rock = self.bird()
        ET.SubElement(rock.find('properties'), 'property', name='perch', value='rock')
        self.assertIn('perch property', links.magpie_problems(rock, [self.FLOOR], self.ROOM, [])[0])

    def test_a_dripping_stalactite_wants_a_ceiling_and_keeps_clear_of_a_stone_lip(self):
        drip = ET.fromstring('<object id="30" type="DripStalactite" x="512" y="48" width="16" height="24"/>')
        roof = ET.fromstring('<object x="0" y="0" width="1024" height="48"/>')
        room = (0.0, 0.0, 1024.0, 368.0)
        self.assertEqual([], links.drip_problems(drip, [self.FLOOR, roof], room, []))
        self.assertIn('ceiling', links.drip_problems(drip, [self.FLOOR], room, [])[0])
        self.assertIn('sees the entrance', links.drip_problems(drip, [roof], room, [('entrance', (400.0, 272.0, 14.0, 28.0))])[0])
        stone = ET.fromstring('<object id="31" type="FallingStone" x="520" y="48" width="16" height="16"/>')
        self.assertIn('stone lip', links.drip_problems(drip, [roof], room, [], [stone])[0])

    def test_a_standing_place_in_its_sight_fails_but_the_exit_does_not(self):
        near = ('return portal', (600.0, 292.0, 16.0, 28.0))
        self.assertIn('sees the return portal', self.problems(self.bird(), standing=[near])[0])
        self.assertEqual([], self.problems(self.bird(), standing=[('return portal', (900.0, 292.0, 16.0, 28.0))]))
        self.assertEqual([], self.problems(self.bird(), standing=[('exit', (600.0, 292.0, 16.0, 28.0))]))


class OwlLinksTest(unittest.TestCase):
    """#955 (D250): mirror of Owl.problem (trunk side, phase, room, free of solids, 64 px over its floor, no standing place in its sight)."""
    ROOM = (0.0, 0.0, 1024.0, 368.0)
    FLOOR = ET.fromstring('<object x="0" y="320" width="1024" height="48"/>')

    @staticmethod
    def bird(x=496, y=64, trunk='left', phase=None):
        props = ''
        if trunk:
            props += f'<property name="trunk" value="{trunk}"/>'
        if phase is not None:
            props += f'<property name="phase" value="{phase}"/>'
        return ET.fromstring(f'<object id="10" type="Owl" x="{x}" y="{y}" width="32" height="32"><properties>{props}</properties></object>')

    def problems(self, bird, extra=(), standing=()):
        return links.owl_problems(bird, [self.FLOOR, *extra], self.ROOM, list(standing))

    def test_a_bird_on_a_high_bough_with_free_air_is_fine(self):
        self.assertEqual([], self.problems(self.bird()))
        self.assertEqual([], self.problems(self.bird(trunk='right', phase='1.6')))

    def test_the_cycle_is_read_from_the_java_constants(self):
        self.assertAlmostEqual(4.0, links.watch_cycle(), places=4)

    def test_the_trunk_side_is_required(self):
        self.assertIn('trunk property', self.problems(self.bird(trunk=''))[0])
        self.assertIn('trunk property', self.problems(self.bird(trunk='up'))[0])

    def test_the_phase_is_read_strictly(self):
        for good in ('0', '3.9', ' 1.5 '):
            self.assertEqual([], self.problems(self.bird(phase=good)), good)
        for bad in ('4', '4.0', '-0.1', 'soon', 'nan', 'inf', '1,5'):
            self.assertIn('phase property', self.problems(self.bird(phase=bad))[0], bad)

    def test_the_floor_is_at_least_64_px_under_its_feet(self):
        self.assertIn('at least 64 px', self.problems(self.bird(y=230))[0])   # feet 262, floor 320: 58
        self.assertEqual([], self.problems(self.bird(y=224)))                # 64
        self.assertIn('no floor', links.owl_problems(self.bird(), [], self.ROOM, [])[0])

    def test_the_bird_and_bough_stay_in_the_room_and_clear_of_solids(self):
        self.assertIn('leaving the room', self.problems(self.bird(x=8))[0])
        self.assertIn('leaving the room', self.problems(self.bird(y=-4))[0])
        block = ET.fromstring('<object x="500" y="70" width="16" height="16"/>')
        self.assertIn('inside a solid', self.problems(self.bird(), [block])[0])

    def test_a_standing_place_in_its_sight_fails_unless_a_solid_hides_it_and_the_exit_never_does(self):
        near = ('return portal', (600.0, 292.0, 14.0, 28.0))
        self.assertIn('sees the return portal', self.problems(self.bird(), standing=[near])[0])
        self.assertEqual([], self.problems(self.bird(), standing=[('return portal', (900.0, 292.0, 14.0, 28.0))]))
        self.assertEqual([], self.problems(self.bird(), standing=[('exit', (600.0, 292.0, 14.0, 28.0))]))
        wall = ET.fromstring('<object x="560" y="96" width="16" height="224"/>')
        self.assertEqual([], self.problems(self.bird(), [wall], standing=[near]))
        low = ET.fromstring('<object x="560" y="270" width="16" height="50"/>')
        self.assertIn('sees the return portal', self.problems(self.bird(), [low], standing=[near])[0])

    def test_no_owl_lives_in_a_cave(self):
        self.assertIn('no place in a cave', links.owl_problems(self.bird(), [self.FLOOR], self.ROOM, [], cave=True)[0])

    def test_a_crystal_stands_on_a_ledge_of_rock_and_only_in_a_cave(self):
        o = self.bird()
        ledge = ET.fromstring('<object type="Platform" x="480" y="96" width="64" height="16"/>')
        self.assertEqual([], links.crystal_problems(o, [self.FLOOR, ledge], self.ROOM, [], cave=True))
        self.assertIn('only in a cave', links.crystal_problems(o, [self.FLOOR, ledge], self.ROOM, [])[0])
        self.assertIn('no ledge', links.crystal_problems(o, [self.FLOOR], self.ROOM, [], cave=True)[0])
        short = ET.fromstring('<object x="480" y="96" width="24" height="16"/>')
        self.assertIn('no ledge', links.crystal_problems(o, [self.FLOOR, short], self.ROOM, [], cave=True)[0])
        near = ('return portal', (600.0, 292.0, 14.0, 28.0))
        self.assertIn('sees the return portal', links.crystal_problems(o, [self.FLOOR, ledge], self.ROOM, [near], cave=True)[0])



class StillDecorLinksTest(unittest.TestCase):
    """#299: a static look-alike mushroom never lies on an active mushroom's zone, a hint zone, a trap or a pickup."""
    FLOOR = '<object id="9" x="0" y="320" width="1200" height="48"/>'
    LOOKALIKE_BOX = 'x="400" y="304" width="24" height="16"'  # 24x16 standing on the floor at y 320

    def lookalike(self, box=LOOKALIKE_BOX, id_=7):
        return decor('lookalike', box).replace('id="7"', f'id="{id_}"')

    def fungus(self, x, kind_='FalseHoneyFungus', extra=''):
        return (f'<object id="20" name="F" type="{kind_}" x="{x}" y="304" width="24" height="16">'
                f'<properties>{extra}</properties></object>')

    def run_map(self, spawn, hints=''):
        return check('<?xml version="1.0"?><map><objectgroup name="SpawnPoints">' + spawn + '</objectgroup>'
                     '<objectgroup name="Collisions">' + self.FLOOR + '</objectgroup>'
                     '<objectgroup name="Hints">' + hints + '</objectgroup></map>')

    def test_a_lookalike_away_from_everything_passes(self):
        self.assertEqual([], self.run_map(self.lookalike() + self.fungus(100)))

    def test_a_lookalike_on_an_active_mushrooms_zone_is_named(self):
        # Zone of a mushroom at x 330: 266..420 (default 64 each side) overlaps the look-alike at 400..424.
        errors = self.run_map(self.lookalike() + self.fungus(330))
        self.assertTrue(any('zone of the active FalseHoneyFungus' in e for e in errors), errors)
        errors = self.run_map(self.lookalike() + self.fungus(330, 'HoneyFungus'))
        self.assertTrue(any('zone of the active HoneyFungus' in e for e in errors), errors)

    def test_the_mushrooms_own_zone_sides_are_honoured(self):
        near = self.fungus(330, 'HoneyFungus', extra='<property name="zone" type="float" value="24"/>')  # zone 306..378: clear of 400
        self.assertEqual([], self.run_map(self.lookalike() + near))
        wide = self.fungus(100, extra='<property name="zoneRight" type="float" value="400"/>')  # 100..524 reaches 400
        self.assertTrue(any('zone of the active' in e for e in self.run_map(self.lookalike() + wide)))

    def test_a_lookalike_in_a_hint_zone_is_named(self):
        hint = '<object id="30" name="walk" type="Hint" x="380" y="0" width="100" height="368"/>'
        self.assertTrue(any('hint zone' in e for e in self.run_map(self.lookalike(), hint)))
        far = '<object id="30" name="walk" type="Hint" x="500" y="0" width="100" height="368"/>'
        self.assertEqual([], self.run_map(self.lookalike(), far))

    def test_a_lookalike_over_a_trap_or_pickup_is_named(self):
        coin = '<object id="31" name="Coin" type="Collectable" x="410" y="290" width="16" height="16"/>'
        self.assertTrue(any('hides Collectable' in e for e in self.run_map(self.lookalike() + coin)))

    def test_more_than_two_lookalikes_are_named(self):
        three = ''.join(self.lookalike(f'x="{400 + 100 * i}" y="304" width="24" height="16"', 50 + i) for i in range(3))
        self.assertTrue(any('at most 2 per level' in e for e in check_whole([tmx(three)])))
        two = ''.join(self.lookalike(f'x="{400 + 100 * i}" y="304" width="24" height="16"', 50 + i) for i in range(2))
        self.assertEqual([], self.run_map(two) + links.level_problems('level-1', [links.layers(ET.fromstring(tmx(two)))]))

    def test_a_bush_is_not_held_to_the_look_alike_rules(self):
        self.assertEqual([], self.run_map(decor(box='x="330" y="296" width="32" height="24"') + self.fungus(330)))


class FlowersDecorLinksTest(unittest.TestCase):
    """#833 (D202): the flower decoy is rare, never crowds a mushroom, hides nothing, stands on unbroken floor, keeps 48 px from every
    lethal area and every monster's reach, keeps clear of hint zones outside the tutorial and comes after the first honey fungus."""
    FLOOR = '<object id="9" x="0" y="320" width="2000" height="48"/>'
    BOX = 'x="800" y="304" width="24" height="16"'  # 24x16 standing on the floor at y 320

    SIZES = {'flowers': (24, 16), 'flower-one': (12, 16), 'flower-tall': (12, 24), 'flower-two': (16, 16)}  # the sheets' sizes (#840)

    def flowers(self, box=BOX, id_=7, kind_='flowers'):
        return decor(kind_, box).replace('id="7"', f'id="{id_}"')

    def one(self, kind_, x, id_=7):
        """A flower of `kind_` at x, standing on the floor at y 320 with its own width and height."""
        w, h = self.SIZES[kind_]
        return self.flowers(f'x="{x}" y="{320 - h}" width="{w}" height="{h}"', id_, kind_)

    def trap(self, kind_, x, y=304, w=24, h=16, extra='', id_=20):
        return f'<object id="{id_}" name="T" type="{kind_}" x="{x}" y="{y}" width="{w}" height="{h}"><properties>{extra}</properties></object>'

    def run_map(self, spawn, hints='', floor=FLOOR, rooms='', name='m.tmx'):
        """The problems of a level whose one room this is."""
        text = self.room(spawn, hints, floor, rooms)
        return check(text, name) + links.level_problems('level-1', [links.layers(ET.fromstring(text))])

    def room(self, spawn, hints='', floor=FLOOR, rooms=''):
        return ('<?xml version="1.0"?><map><objectgroup name="SpawnPoints">' + spawn + '</objectgroup>'
                '<objectgroup name="Collisions">' + floor + '</objectgroup>'
                '<objectgroup name="Hints">' + hints + '</objectgroup>'
                '<objectgroup name="Rooms">' + rooms + '</objectgroup></map>')

    def test_flowers_stand_on_the_floor_like_every_decor_and_are_not_a_look_alike(self):
        self.assertEqual([], self.run_map(self.flowers()))
        self.assertTrue(any('not on the top of a solid block' in e for e in self.run_map(
            self.flowers('x="800" y="296" width="24" height="16"'))))
        self.assertNotIn('flowers', links.decor_still_kinds())

    def test_more_than_eight_flowers_are_named(self):
        kinds = sorted(self.SIZES)
        make = lambda n: ''.join(self.one(kinds[i % 4], 200 + 150 * i, 50 + i) for i in range(n))
        self.assertEqual(8, links.FLOWERS_MAX_PER_LEVEL)  # about six a map (6x the first three, D202 update)
        self.assertEqual([], self.run_map(make(8)))
        self.assertTrue(any('at most 8 per level' in e for e in self.run_map(make(9))))

    def test_the_four_flower_kinds_are_all_held_to_the_rules(self):
        self.assertEqual({'flowers', 'flower-one', 'flower-tall', 'flower-two'}, set(links.FLOWER_KINDS))
        self.assertTrue(links.FLOWER_KINDS <= set(links.decor_kinds()))
        for kind_, (w, h) in self.SIZES.items():
            with self.subTest(kind_):
                self.assertEqual([], self.run_map(self.one(kind_, 800)))                       # on the floor, nothing near
                self.assertNotIn(kind_, links.decor_still_kinds())
                # not on the floor: named like any decor
                floating = self.flowers(f'x="800" y="{318 - h}" width="{w}" height="{h}"', kind_=kind_)
                self.assertTrue(any('not on the top of a solid block' in e for e in self.run_map(floating)))
                # a honey fungus 64 px away: the zone is the fungus's own 24 px plus its zone; named at 63 px, clear at 64 px
                for gap, named in ((63, True), (64, False)):
                    fungus_x = 800 - gap - 24 - 64  # the fungus's zone (default 64 px each side) ends `gap` px left of the flower
                    errors = self.run_map(self.one(kind_, 800) + self.trap('HoneyFungus', fungus_x))
                    self.assertEqual(named, any('within 64 px of the zone of HoneyFungus' in e for e in errors), (gap, errors))
                # a lethal area (a thorn root, zone 24 each side) 48 px from the flower's own right edge: clear at 48, named at 47
                for gap, named in ((48, False), (47, True)):
                    root_x = 800 + w + gap + 24
                    errors = self.run_map(self.one(kind_, 800) + self.trap('ThornRoot', root_x, w=16, extra='<property name="zone" value="24"/>', id_=21))
                    self.assertEqual(named, any('of the lethal area of ThornRoot' in e for e in errors), (gap, errors))
                # the floor must run 48 px either side of the flower's own width: a block 752..(800 + w + 48) holds it exactly
                block = lambda left, right: f'<object id="9" x="{left}" y="320" width="{right - left}" height="48"/>'
                exact = block(752, 800 + w + 48)
                self.assertEqual([], [e for e in self.run_map(self.one(kind_, 800), floor=exact) if 'must stand on solid floor' in e])
                for tight in (block(753, 800 + w + 48), block(752, 800 + w + 47)):  # one pixel short on the left, on the right
                    self.assertTrue(any('must stand on solid floor' in e for e in self.run_map(self.one(kind_, 800), floor=tight)), tight)
                # a fungus to the right of it: the flower comes before the first harmless honey fungus
                fungus = self.trap('HoneyFungus', 1000, extra='<property name="zone" value="24"/>', id_=22)
                self.assertTrue(any('before the first harmless HoneyFungus' in e for e in self.run_map(self.one(kind_, 800) + fungus)))

    def test_flowers_keep_32_px_from_each_other_edge_to_edge(self):
        self.assertEqual(32.0, links.FLOWERS_APART)
        for a, b in (('flowers', 'flower-tall'), ('flower-one', 'flower-two'), ('flower-two', 'flower-one')):
            with self.subTest((a, b)):
                wa = self.SIZES[a][0]
                self.assertEqual([], self.run_map(self.one(a, 800) + self.one(b, 800 + wa + 32, 8)))  # exactly 32 px apart
                errors = self.run_map(self.one(a, 800) + self.one(b, 800 + wa + 31, 8))
                self.assertTrue(any('within 32 px of the flowers' in e for e in errors), errors)
                self.assertTrue(any('within 32 px of the flowers' in e for e in self.run_map(self.one(a, 800) + self.one(b, 800 + wa - 4, 8))))  # overlapping
        # a taller flower over a shorter one still counts by its own rectangle, and a flower on another floor 200 px higher is far
        high = '<object id="9" x="0" y="320" width="2000" height="48"/><object id="11" x="0" y="120" width="2000" height="16"/>'
        up = self.flowers('x="800" y="104" width="12" height="16"', 8, 'flower-one')
        self.assertEqual([], [e for e in self.run_map(self.one('flowers', 800) + up, floor=high) if 'within 32 px of the flowers' in e])

    def test_flowers_near_an_active_mushroom_or_the_healers_mushroom_are_named(self):
        # A honey fungus at x 700 (24 wide, default zone 64): its zone ends at 788; 64 px more reaches 852, over the flowers at 800.
        near = self.run_map(self.flowers() + self.trap('HoneyFungus', 700))
        self.assertTrue(any('within 64 px of the zone of HoneyFungus' in e for e in near), near)
        self.assertTrue(any('within 64 px of the zone of FalseHoneyFungus' in e for e in
                            self.run_map(self.flowers() + self.trap('FalseHoneyFungus', 700))))
        self.assertTrue(any('within 64 px of the zone of Puffball' in e for e in self.run_map(self.flowers() + self.trap('Puffball', 850, w=16))))
        healer = self.trap('Collectable', 850, y=304, w=16, extra='<property name="item" value="Mushroom"/>')
        self.assertTrue(any('within 64 px of the zone of Collectable' in e for e in self.run_map(self.flowers() + healer)))
        # 64 px clear of the zone passes (zone 24 each side: 676..748 of a fungus at 700; 748 + 64 = 812 > 800, so move the fungus left)
        far = self.trap('HoneyFungus', 600, extra='<property name="zone" value="24"/>')
        self.assertEqual([], [e for e in self.run_map(self.flowers() + far) if 'flowers' in e.lower()])

    def test_flowers_over_a_trap_a_pickup_or_a_mechanism_are_named(self):
        coin = '<object id="31" name="Coin" type="Collectable" x="810" y="290" width="16" height="16"/>'
        self.assertTrue(any('hide Collectable' in e for e in self.run_map(self.flowers() + coin)))
        lever = '<object id="32" name="Lever" type="Trigger" x="808" y="304" width="16" height="16"/>'
        self.assertTrue(any('hide Trigger' in e for e in self.run_map(self.flowers() + lever)))

    def test_flowers_within_48_px_of_a_lethal_area_are_named(self):
        # a thorn root at x 900 (16 wide) with zone 24 each side: its area is 876..940, 52 px from the flowers' right edge at 824
        root = lambda x: self.trap('ThornRoot', x, y=296, w=16, h=24, extra='<property name="zone" value="64"/>')
        self.assertEqual([], [e for e in self.run_map(self.flowers() + root(940)) if 'lethal' in e])  # area 876..1020: 52 px away (a jump is tested below)
        errors = self.run_map(self.flowers() + root(930))  # area 866..1010: 42 px away
        self.assertTrue(any('within 48 px of the lethal area of ThornRoot' in e for e in errors), errors)
        # a patrolling monster counts along its whole patrol (offNeg tiles to the left)
        mob = lambda x, neg: self.trap('RedMob', x, y=288, w=48, h=32, extra=f'<property name="offNeg" value="{neg}"/>')
        self.assertTrue(any('RedMob' in e for e in self.run_map(self.flowers() + mob(900, 3))))   # patrol 852..948: 28 px away
        self.assertEqual([], [e for e in self.run_map(self.flowers() + mob(960, 0)) if 'RedMob' in e])  # at rest 960: 136 px away, clear of a jump too
        # a falling trap counts by its drop zone
        stone = self.trap('FallingStone', 850, y=0, w=16, h=16, extra='<property name="zoneX" value="840"/><property name="zoneY" value="288"/>'
                          '<property name="zoneWidth" value="48"/><property name="zoneHeight" value="32"/>')
        self.assertTrue(any('FallingStone' in e for e in self.run_map(self.flowers() + stone)))

    def test_flowers_need_48_px_of_unbroken_floor_either_side(self):
        # the first shipped forest-2 flowers stood 8 px from a lethal pit: a hesitant or shortened jump there killed (review of #833)
        pit = '<object id="9" x="700" y="320" width="1300" height="48"/>'  # the floor starts at x 700 (a pit to its left)
        step = lambda errors: [e for e in errors if 'must stand on solid floor' in e]  # the 48 px rule; the jump's floor has its own test
        self.assertEqual([], step(self.run_map(self.flowers('x="748" y="304" width="24" height="16"'), floor=pit)))  # exactly 48 px left
        errors = self.run_map(self.flowers('x="747" y="304" width="24" height="16"'), floor=pit)
        self.assertTrue(any('must stand on solid floor' in e for e in errors), errors)
        edge = '<object id="9" x="0" y="320" width="900" height="48"/>'  # the floor ends at x 900 (a pit to its right)
        self.assertEqual([], step(self.run_map(self.flowers('x="828" y="304" width="24" height="16"'), floor=edge)))
        errors = self.run_map(self.flowers('x="829" y="304" width="24" height="16"'), floor=edge)
        self.assertTrue(any('must stand on solid floor' in e for e in errors), errors)
        # a pit between two floor blocks, 8 px from the flowers (the shipped case), is named
        split = '<object id="9" x="0" y="320" width="800" height="48"/><object id="10" x="808" y="320" width="1192" height="48"/>'
        self.assertTrue(any('must stand on solid floor' in e for e in self.run_map(self.flowers(), floor=split)))
        # two blocks that touch are one floor
        joined = '<object id="9" x="0" y="320" width="808" height="48"/><object id="10" x="808" y="320" width="1192" height="48"/>'
        self.assertEqual([], step(self.run_map(self.flowers(), floor=joined)))

    def test_flowers_do_not_sink_into_a_solid_block(self):
        wall = '<object id="11" name="W" type="Wall" x="820" y="0" width="16" height="320"/>'
        errors = self.run_map(self.flowers(), floor=self.FLOOR + wall)
        self.assertTrue(any('sink into the solid block' in e for e in errors), errors)

    def test_the_monster_reach_constants_are_read_from_the_java_classes(self):
        for kind_ in ('Snail', 'Magpie', 'Wolf', 'Spider', 'Beetle', 'FlyingBeetle', 'Boss'):
            file, names, band = links.MONSTER_REACH[kind_]
            for name in names + ((band,) if band else ()):
                self.assertGreater(links.java_constant(links.ENEMY_JAVA / file, name), 0, (kind_, name))
        self.assertEqual(227.0, links.java_constant(links.ENEMY_JAVA / 'Snail.java', 'SIGHT_RANGE'))
        self.assertEqual(227.0, links.java_constant(links.ENEMY_JAVA / 'Snail.java', 'GOB_RANGE'))
        self.assertEqual(144.0, links.java_constant(links.ENEMY_JAVA / 'Spider.java', 'HEAR_RADIUS'))

    def test_flowers_in_the_sight_of_a_magpie_are_named_down_to_the_floor(self):
        # Magpie.SIGHT_RANGE (224 px each way) from Magpie.SIGHT_ABOVE over its feet line down to the floor: the band hangs from the bough
        flower = self.flowers()  # x 800..824 on the floor at y 320, 160 px under the bird's feet
        mag = lambda x: self.trap('Magpie', x, y=136, w=32, h=24, id_=24)
        reach = lambda errors: [e for e in errors if 'reach (sight, spit or hearing) of Magpie' in e]
        self.assertTrue(reach(self.run_map(flower + mag(512))))     # the sight ends at 768: 32 px short of the flowers, inside the 48 px margin
        self.assertEqual([], reach(self.run_map(flower + mag(300))))  # the sight ends at 556
        strike = lambda errors: [e for e in errors if 'strike reach (spit or lunge)' in e]
        self.assertTrue(strike(self.run_map(flower + mag(420))), 'a running jump from the flowers lands in the sight (671.92 to 676)')
        self.assertEqual([], strike(self.run_map(flower + mag(400))))

    def test_flowers_in_front_of_a_snail_are_named_whatever_the_patrol(self):
        # the snail at x 1000 sees and spits 227 px ahead along its floor (Snail.SIGHT_RANGE, GOB_RANGE); its patrol area is 1000..1024
        snail = lambda x: self.trap('Snail', x, y=304, w=24, h=16)
        for gap in (100, 200):  # 100 px and 200 px in front of the snail (to its left)
            errors = self.run_map(self.flowers(f'x="{1000 - gap - 24}" y="304" width="24" height="16"') + snail(1000))
            self.assertTrue(any('reach (sight, spit or hearing) of Snail' in e for e in errors), (gap, errors))
        # the snail turns, so a flower behind it is named too
        behind = self.run_map(self.flowers('x="1100" y="304" width="24" height="16"') + snail(1000))
        self.assertTrue(any('reach (sight, spit or hearing) of Snail' in e for e in behind), behind)
        # past the reach and the 48 px gap (227 + 48 = 275 px from the patrol's edge) it passes
        far = self.run_map(self.flowers('x="400" y="304" width="24" height="16"') + snail(1000))
        self.assertEqual([], [e for e in far if 'Snail' in e])
        # the sight is a band along the floor (Snail.SIGHT_BAND, 80 px): flowers on a floor 200 px higher are not in it
        high_floor = '<object id="9" x="0" y="320" width="2000" height="48"/><object id="12" x="700" y="104" width="200" height="16"/>'
        up = self.run_map(self.flowers('x="780" y="88" width="24" height="16"') + snail(1000), floor=high_floor)
        self.assertEqual([], [e for e in up if 'Snail' in e], up)

    def test_flowers_inside_a_spiders_hearing_circle_are_named_but_not_across_a_room_wall(self):
        spider = self.trap('Spider', 1000, y=288, w=32, h=16, extra='<property name="offPos" value="4"/>')  # patrol 1000..1096
        # 104 px past the patrol's end: inside Spider.HEAR_RADIUS (144)
        errors = self.run_map(self.flowers('x="1200" y="304" width="24" height="16"') + spider)
        self.assertTrue(any('reach (sight, spit or hearing) of Spider' in e for e in errors), errors)
        self.assertEqual([], [e for e in self.run_map(self.flowers('x="1400" y="304" width="24" height="16"') + spider) if 'Spider' in e])
        # the spider hears only in its own room: the same flowers one room over are clear, those in its room are not
        rooms = ('<object id="40" name="a" type="Room" x="0" y="0" width="1150" height="368"/>'
                 '<object id="41" name="b" type="Room" x="1150" y="0" width="850" height="368"/>')
        self.assertEqual([], [e for e in self.run_map(self.flowers('x="1200" y="304" width="24" height="16"') + spider, rooms=rooms) if 'Spider' in e])
        self.assertTrue(any('Spider' in e for e in self.run_map(self.flowers('x="1100" y="304" width="24" height="16"') + spider, rooms=rooms)))

    def test_a_walking_mob_has_no_reach_beyond_its_patrol_and_the_gap(self):
        self.assertIsNone(links.monster_reach(ET.fromstring('<object id="1" type="RedMob" x="0" y="0" width="48" height="32"/>')))

    def test_a_flower_is_not_in_the_travel_area_of_anything_that_moves(self):
        # RoomChecks.movingAreas: a ladder's drop, an escalator's range, a vertical wall's raised stop and travel box, a falling platform's fall
        flower = self.one('flower-one', 800)  # x 800..812, y 304..320
        ladder = lambda x: self.trap('Ladder', x, y=100, w=16, h=128, extra='<property name="dropDistance" value="112"/>', id_=21)
        wall = lambda x: self.trap('Actionable', x, y=336, w=16, h=64, extra='<property name="type" value="Wall"/><property name="movement" value="vertical"/>', id_=22)
        belt = lambda x: self.trap('Escalator', x, y=240, w=32, h=16, extra='<property name="isVertical" value="true"/><property name="offNeg" value="2"/><property name="offPos" value="2"/>', id_=23)
        falls = lambda x: self.trap('FallingPlatform', x, y=100, w=32, h=16, id_=24)
        # (builder, x just clear of the 16 px margin, x one pixel inside it): the margin is FLOWERS_MOVING_GAP on each side of the area
        cases = {'Ladder': (ladder, 812 + 16, 812 + 15), 'Actionable': (wall, 812 + 16, 812 + 15),
                 'Escalator': (belt, 812 + 16, 812 + 15),  # a vertical belt: its range runs from 2 tiles above to 2 tiles below, down to y 320
                 'FallingPlatform': (falls, 812 + 16, 812 + 15)}
        self.assertEqual(16.0, links.FLOWERS_MOVING_GAP)
        for name, (build, clear, inside) in cases.items():
            with self.subTest(name):
                self.assertEqual([], [e for e in self.run_map(flower + build(clear + 0)) if 'travel area' in e], 'clear')
                errors = self.run_map(flower + build(inside))
                self.assertTrue(any('travel area of ' + name in e for e in errors), errors)
        # a horizontal belt's range runs to the left of its x as well (offNeg tiles of 32 px), here along the flower's own floor level
        along = self.trap('Escalator', 900, y=304, w=32, h=16, extra='<property name="offNeg" value="3"/><property name="offPos" value="0"/>', id_=27)
        self.assertTrue(any('travel area of Escalator' in e for e in self.run_map(flower + along)))
        along_far = self.trap('Escalator', 940, y=304, w=32, h=16, extra='<property name="offNeg" value="3"/><property name="offPos" value="0"/>', id_=27)
        self.assertEqual([], [e for e in self.run_map(flower + along_far) if 'travel area' in e])  # range 844..: 32 px clear
        self.assertTrue(any('travel area of Actionable' in e for e in self.run_map(flower + self.trap('Actionable', 790, y=368, w=16, h=64, id_=25,
            extra='<property name="type" value="Wall"/><property name="movement" value="vertical"/>'))))  # lowered at y 368, raised stop y 304..368
        # a wall that does not move vertically has no travel area
        still = self.trap('Actionable', 812 + 16, y=240, w=16, h=64, extra='<property name="type" value="Wall"/><property name="movement" value="horizontal"/>', id_=26)
        self.assertEqual([], [e for e in self.run_map(flower + still) if 'travel area' in e])

    def test_flowers_keep_48_px_from_room_entrances_and_room_exits(self):
        self.assertEqual(48.0, links.FLOWERS_STANDING_GAP)
        flower = self.one('flower-one', 800)  # x 800..812
        gate = lambda errors: [e for e in errors if ' px of the room e' in e]
        # a room's entrance is the hero's start body (box x + 17 .. +31, y + 20 .. +48), not the RoomStart point
        start = lambda x: f'<object id="30" name="r" type="RoomStart" x="{x}" y="256" width="0" height="0"/>'
        self.assertEqual([], gate(self.run_map(flower, rooms=start(812 + 48 - 17))))
        self.assertTrue(any('room entrance' in e for e in self.run_map(flower, rooms=start(812 + 47 - 17))))
        self.assertEqual([], gate(self.run_map(flower, rooms=start(800 - 48 - 31))))
        self.assertTrue(any('room entrance' in e for e in self.run_map(flower, rooms=start(800 - 47 - 31))))
        # a room's exit box
        leave = lambda x: f'<object id="31" name="r" type="RoomExit" x="{x}" y="256" width="24" height="48"/>'
        self.assertEqual([], gate(self.run_map(flower, rooms=leave(812 + 48))))
        self.assertTrue(any('room exit' in e for e in self.run_map(flower, rooms=leave(812 + 47))))
        self.assertEqual([], gate(self.run_map(flower, rooms=leave(800 - 48 - 24))))
        self.assertTrue(any('room exit' in e for e in self.run_map(flower, rooms=leave(800 - 47 - 24))))
        # the old forest-2 clump ended exactly where the exit began: no gap at all
        self.assertTrue(any('room exit' in e for e in self.run_map(self.one('flowers', 680), rooms=f'<object id="32" name="r" type="RoomExit" x="704" y="256" width="16" height="48"/>')))

    def test_flowers_keep_16_px_from_every_other_gameplay_object(self):
        self.assertEqual(16.0, links.FLOWERS_OBJECT_GAP)
        flower = self.one('flower-one', 800)  # x 800..812
        for name in ('Trigger', 'Ladder'):
            with self.subTest(name):
                other = lambda x: self.trap(name, x, y=288, w=16, h=32, id_=21)
                near = lambda errors: [e for e in errors if f'px of {name}' in e]
                self.assertEqual([], near(self.run_map(flower + other(812 + 16))))
                self.assertTrue(near(self.run_map(flower + other(812 + 15))))
                self.assertTrue(near(self.run_map(flower + other(800 - 15 - 16))))
                self.assertEqual([], near(self.run_map(flower + other(800 - 16 - 16))))

    def test_flowers_keep_64_px_from_every_pickup(self):
        self.assertEqual(64.0, links.FLOWERS_PICKUP_GAP)
        flower = self.one('flower-one', 800)
        for name in ('Collectable', 'Stone', 'FireballRefill'):
            with self.subTest(name):
                item = lambda x: self.trap(name, x, y=288, w=16, h=16, id_=21)
                self.assertEqual([], [e for e in self.run_map(flower + item(812 + 64)) if 'pickup' in e])
                self.assertTrue(any('of the pickup ' + name in e for e in self.run_map(flower + item(812 + 63))))
                self.assertTrue(any('of the pickup ' + name in e for e in self.run_map(flower + item(800 - 63 - 16))))

    def test_flowers_keep_16_px_from_other_floor_decor_and_never_overlap_it(self):
        self.assertEqual(16.0, links.FLOWERS_DECOR_GAP)
        flower = self.one('flower-tall', 800)  # x 800..812
        for kind_, w, h in (('bush', 32, 24), ('trunk', 28, 288)):
            with self.subTest(kind_):
                other = lambda x: decor(kind_, f'x="{x}" y="{320 - h}" width="{w}" height="{h}"').replace('id="7"', 'id="40"')
                self.assertEqual([], [e for e in self.run_map(flower + other(812 + 16)) if 'decor' in e.lower() and 'flowers' in e])
                self.assertTrue(any('within 16 px of the decor' in e for e in self.run_map(flower + other(812 + 15))))
                self.assertTrue(any('within 16 px of the decor' in e for e in self.run_map(flower + other(800 - 15 - w))))
                self.assertTrue(any('overlap the decor' in e for e in self.run_map(flower + other(808))))  # a bush or trunk across it
        # a flower is not held to this rule by another flower (they keep FLOWERS_APART from each other instead)
        self.assertEqual([], [e for e in self.run_map(flower + self.one('flower-two', 812 + 32, 8)) if 'the decor' in e])

    def test_two_flowers_of_one_kind_never_meet_back_to_back_in_play_order(self):
        two_flowers = lambda a, b: self.one(a, 300, 7) + self.one(b, 700, 8)
        same = [e for e in self.run_map(two_flowers('flower-one', 'flower-one')) if 'back to back' in e]
        self.assertTrue(same, 'two of one kind next to each other are named')
        self.assertEqual([], [e for e in self.run_map(two_flowers('flower-one', 'flower-two')) if 'back to back' in e])
        # the maps come in play order, whatever the x: room "right" (two at x 100, one at x 500) is played before room "left" (one at x 300)
        right, left = self.room(self.one('flower-two', 100, 8) + self.one('flower-one', 500, 9)), self.room(self.one('flower-one', 300, 7))
        errors = check_whole([right, left])
        self.assertTrue(any('back to back' in e for e in errors), errors)
        self.assertEqual([], [e for e in check_whole([left, right]) if 'back to back' in e])   # one, two, one

    def test_a_flower_is_not_within_one_running_jump_of_a_lethal_area(self):
        # the reach is read from Player.java, never a literal here: JUMP_SPEED, GRAVITY_PER_STEP, MOVE_SPEED and the body width
        self.assertAlmostEqual(114.1, links.JUMP_LENGTH, delta=0.1)
        self.assertAlmostEqual(74.2, links.JUMP_RISE, delta=0.1)
        self.assertAlmostEqual(links.JUMP_LENGTH + links.HERO_BODY[2], links.FLOWERS_JUMP_REACH)
        reach = links.FLOWERS_JUMP_REACH  # 128.08
        flower = self.flowers()  # x 800..824, floor y 320
        # a thorn root (16 wide, zone 64 each side, so its area is x-64 .. x+80), 48 px clear of the flower but inside a jump
        root = lambda x: self.trap('ThornRoot', x, y=296, w=16, h=24, extra='<property name="zone" value="64"/>', id_=21)
        jump = lambda errors: [e for e in errors if 'of the danger area' in e]
        self.assertTrue(jump(self.run_map(flower + root(960))))  # area 896..1040: 72 px away, one jump lands on it
        self.assertTrue(jump(self.run_map(flower + root(1016))))  # area left 952 < 824 + 128.08
        self.assertEqual([], jump(self.run_map(flower + root(1017))))  # area left 953 > 952.08: clear
        self.assertTrue(jump(self.run_map(flower + root(592))))  # to the left: area right 672 > 800 - 128.08
        self.assertEqual([], jump(self.run_map(flower + root(591))))  # 671 < 671.92
        # a jump needs floor to land on: with the floor ending at 900 a danger area beyond it is no landing place
        short = '<object id="9" x="0" y="320" width="900" height="48"/>'
        self.assertEqual([], jump(self.run_map(flower + root(1000), floor=short)))
        self.assertTrue(jump(self.run_map(flower + root(960), floor=short)))  # area 896..: floor under 896..900
        # high up it is out of the arc: a bat flying 220 px over the floor is not met by a hero who jumps (rise 74 px + body 28 px)
        bat = lambda y: self.trap('Bat', 900, y=y, w=24, h=16, id_=22)
        self.assertEqual([], jump(self.run_map(flower + bat(80))))
        self.assertTrue(jump(self.run_map(flower + bat(230))))  # 320 - 102 = 218: the band's top
        # only the same room: the same root across a room boundary is another room's danger
        mine = '<object id="40" name="a" type="Room" x="0" y="0" width="900" height="368"/>'
        other = '<object id="41" name="b" type="Room" x="900" y="0" width="1100" height="368"/>'
        self.assertEqual([], jump(self.run_map(flower + root(1000), rooms=mine + other)))
        self.assertTrue(jump(self.run_map(flower + root(1000), rooms=other.replace('x="900"', 'x="0"').replace('width="1100"', 'width="2000"'))))

    def test_a_flower_is_not_within_one_running_jump_of_a_monsters_strike_reach(self):
        # #842: the spit and the lunge are inside the jump's landing zone too, not only the 48 px rule's margin
        self.assertEqual({'Snail', 'Magpie', 'Wolf', 'Frog'}, set(links.MONSTER_STRIKE))
        flower = self.flowers()  # x 800..824, floor y 320: the jump lands up to 671.92 to the left and 952.08 to the right
        strike = lambda errors: [e for e in errors if 'strike reach (spit or lunge)' in e]
        snail_reach = links.java_constant(links.ENEMY_JAVA / 'Snail.java', 'GOB_RANGE')  # 227 px each side of the patrol (24 px wide)
        snail = lambda right_edge: self.trap('Snail', right_edge - 24 - snail_reach, y=304, w=24, h=16, id_=21)  # the spit's right end at `right_edge`
        errors = self.run_map(flower + snail(700))  # the spit ends 100 px left of the flower: past the 48 px rule, inside one jump
        self.assertEqual([], [e for e in errors if 'within 48 px' in e], errors)
        self.assertTrue(strike(errors), errors)
        self.assertTrue(strike(self.run_map(flower + snail(672))))  # 672 > 671.92: a jump to the left still lands in it
        self.assertEqual([], strike(self.run_map(flower + snail(671))))  # clear
        wolf_reach = links.java_constant(links.ENEMY_JAVA / 'Wolf.java', 'LUNGE_REACH')
        wolf = lambda right_edge: self.trap('Wolf', right_edge - 32 - wolf_reach, y=288, w=32, h=32, id_=22)
        self.assertTrue(strike(self.run_map(flower + wolf(700))), self.run_map(flower + wolf(700)))
        self.assertEqual([], strike(self.run_map(flower + wolf(660))))
        # a monster that only notices, never strikes beyond its patrol, adds nothing to the jump rule: the spider's hearing circle
        spider = self.trap('Spider', 900 + 144, y=288, w=32, h=32, id_=23)
        self.assertEqual([], strike(self.run_map(flower + spider)))
        self.assertIsNone(links.monster_strike(ET.fromstring(spider)))
        # the strike band lies along the monster's floor: on a floor 200 px higher the same snail is out of the jump
        high = '<object id="9" x="0" y="320" width="2000" height="48"/><object id="12" x="600" y="104" width="400" height="16"/>'
        up = self.run_map(self.flowers('x="800" y="88" width="24" height="16"') + snail(700), floor=high)
        self.assertEqual([], strike(up), up)
        # the monster's own room closes its reach, as it closes the jump
        mine = '<object id="40" name="a" type="Room" x="0" y="0" width="1500" height="368"/>'
        wall_room = '<object id="40" name="a" type="Room" x="0" y="0" width="600" height="368"/><object id="41" name="b" type="Room" x="600" y="0" width="1400" height="368"/>'
        self.assertTrue(strike(self.run_map(flower + snail(700), rooms=mine)))
        self.assertEqual([], strike(self.run_map(flower + snail(700), rooms=wall_room)))

    def test_a_jump_that_clears_a_step_and_lands_off_the_ledge_is_named(self):
        # #842: a low block (a step) does not stop the hero, only a wall he cannot get over does; past it the floor must go on
        flower = self.flowers()  # x 800..824, floor y 320, the jump lands up to 952.08
        pitfall = lambda errors: [e for e in errors if 'solid floor for one running jump' in e]
        ledge = '<object id="9" x="0" y="320" width="900" height="48"/>'  # the ledge ends at 900, 76 px right of the flower
        lower = '<object id="10" x="900" y="480" width="1100" height="48"/>'  # the floor below, with a trap on it (never needed: the drop is the fault)
        step = lambda height: f'<object id="11" x="880" y="{320 - height}" width="20" height="{height + 48}"/>'  # a block standing on the ledge's end
        self.assertEqual([], pitfall(self.run_map(flower, floor=ledge + lower + step(80))))  # 80 > rise 74.15: a wall, the jump ends there
        errors = self.run_map(flower, floor=ledge + lower + step(48))  # 48 < rise: the hero clears it and lands off the ledge
        self.assertTrue(any('on the right' in e for e in pitfall(errors)), errors)
        errors = self.run_map(flower, floor=ledge + lower + step(16))
        self.assertTrue(any('on the right' in e for e in pitfall(errors)), errors)
        # floor that goes on beyond the step is a landing place: nothing to name
        beyond = '<object id="9" x="0" y="320" width="2000" height="48"/>'
        self.assertEqual([], pitfall(self.run_map(flower, floor=beyond + step(48))))
        # a step to the left of the flower is cleared the same way
        left_ledge = '<object id="9" x="740" y="320" width="1260" height="48"/>'
        left_step = '<object id="11" x="740" y="272" width="20" height="96"/>'
        errors = self.run_map(flower, floor=left_ledge + left_step + '<object id="10" x="0" y="480" width="740" height="48"/>')
        self.assertTrue(any('on the left' in e for e in pitfall(errors)), errors)

    def test_the_48_px_rule_sees_the_whole_map_not_only_the_flowers_room(self):
        # HEAD (#837) checked every lethal object of the map; only the jump is closed by a room wall
        flower = self.flowers()  # x 800..824: the 48 px margin ends at 872
        root = lambda x: self.trap('ThornRoot', x, y=296, w=16, h=24, extra='<property name="zone" value="64"/>', id_=21)
        mine = '<object id="40" name="a" type="Room" x="0" y="0" width="900" height="368"/>'
        other = '<object id="41" name="b" type="Room" x="900" y="0" width="1100" height="368"/>'
        near = lambda errors: [e for e in errors if 'within 48 px of the lethal area of ThornRoot' in e]
        self.assertEqual([], near(self.run_map(flower + root(940), rooms=mine + other)))  # area 876..1020, in the next room, 52 px: clear
        self.assertTrue(near(self.run_map(flower + root(930), rooms=mine + other)))  # area 866..: 42 px, named although it is the next room's
        self.assertEqual([], near(self.run_map(flower + root(940))))
        # an object outside every room is in no room: the jump rule skips it, the 48 px rule does not
        small = '<object id="40" name="a" type="Room" x="0" y="0" width="850" height="368"/>'
        self.assertTrue(near(self.run_map(flower + root(930), rooms=small)))
        self.assertEqual([], [e for e in self.run_map(flower + root(1000), rooms=small) if 'of the danger area' in e])
        # a flower outside every room has no room either: no jump rule for it, the 48 px rule still holds
        far = '<object id="40" name="a" type="Room" x="3000" y="0" width="500" height="368"/>'
        self.assertEqual([], [e for e in self.run_map(flower + root(1000), rooms=far) if 'of the danger area' in e])
        self.assertTrue(near(self.run_map(flower + root(930), rooms=far)))

    def test_flowers_need_solid_floor_for_one_running_jump_either_side_to_a_wall_at_most(self):
        flower = self.flowers()  # x 800..824, floor y 320: a jump from the right edge lands up to 824 + 128.08, from the left edge down to 671.92
        pitfall = lambda errors: [e for e in errors if 'solid floor for one running jump' in e]
        block = lambda left, right, id_=9, extra='': f'<object id="{id_}" {extra}x="{left}" y="320" width="{right - left}" height="48"/>'
        self.assertEqual([], pitfall(self.run_map(flower)))
        self.assertEqual([], pitfall(self.run_map(flower, floor=block(0, 953))))  # 953 > 952.08
        errors = self.run_map(flower, floor=block(0, 952))  # a pit starts 0.08 px short of the landing
        self.assertTrue(any('on the right' in e for e in pitfall(errors)), errors)
        self.assertEqual([], pitfall(self.run_map(flower, floor=block(671, 2000))))  # 671 < 671.92
        self.assertTrue(any('on the left' in e for e in pitfall(self.run_map(flower, floor=block(673, 2000)))))  # the gate's own 0.5 px floor tolerance: 672 still joins
        # floor that ends 76 px right of the flower (past the 48 px rule): the jump lands in the pit
        errors = self.run_map(flower, floor=block(0, 900))
        self.assertEqual([], [e for e in errors if 'must stand on solid floor' in e])
        self.assertTrue(pitfall(errors), errors)
        # a pit between two blocks, beyond the 48 px rule
        self.assertTrue(pitfall(self.run_map(flower, floor=block(0, 880) + block(920, 2000, 10))))
        self.assertEqual([], pitfall(self.run_map(flower, floor=block(0, 880) + block(880, 2000, 10))))  # touching: one floor
        # quicksand is no floor
        sand = block(900, 2000, 10, 'type="QuickSand" ')
        self.assertTrue(pitfall(self.run_map(flower, floor=block(0, 900) + sand)))
        # a solid wall stops the jump first, a one-way platform does not
        wall = '<object id="11" name="W" type="Wall" x="900" y="0" width="16" height="320"/>'
        self.assertEqual([], pitfall(self.run_map(flower, floor=block(0, 900) + wall)))
        shelf = '<object id="11" name="W" type="Platform" x="900" y="0" width="16" height="320"/>'
        self.assertTrue(pitfall(self.run_map(flower, floor=block(0, 900) + shelf)))
        left_wall = '<object id="11" name="W" type="Wall" x="700" y="0" width="16" height="320"/>'
        self.assertEqual([], pitfall(self.run_map(flower, floor=block(716, 2000) + left_wall)))

    def test_a_swarms_scatter_reach_counts_as_its_lethal_area(self):
        # MosquitoSwarm.problem sweeps SCATTER_REACH (12 px) beyond the cloud on either side after a sword swing
        self.assertEqual(12.0, links.SWARM_REACH)
        flower = self.flowers()  # right edge 824: the 48 px margin ends at 872
        swarm = lambda x: self.trap('MosquitoSwarm', x, y=228, w=22, h=66, id_=21)
        self.assertEqual([], [e for e in self.run_map(flower + swarm(884)) if 'within 48 px of the lethal area of MosquitoSwarm' in e])  # area from 872
        self.assertTrue(any('within 48 px of the lethal area of MosquitoSwarm' in e for e in self.run_map(flower + swarm(883))))  # without the reach 883 > 872 would pass
        self.assertEqual(links.lethal_area(ET.fromstring(swarm(900))), (888.0, 228.0, 46.0, 66.0))

    def test_a_falling_stones_column_counts_as_its_lethal_area_for_the_jump(self):
        stone = self.trap('FallingStone', 900, y=0, w=16, h=16, id_=21)  # drops from y 0 to the floor at 320 in a 16 px column
        self.assertTrue(any('running jump' in e or 'lethal area of FallingStone' in e for e in self.run_map(self.flowers() + stone)))

    def test_flowers_must_come_after_the_first_harmless_honey_fungus(self):
        fungus = lambda x: self.trap('HoneyFungus', x, extra='<property name="zone" value="24"/>')
        self.assertEqual([], self.run_map(self.flowers() + fungus(300)))  # a fungus well to the left: the flowers come after it
        errors = self.run_map(self.flowers() + fungus(1000))  # a fungus to the right: the flowers come before it
        self.assertTrue(any('before the first harmless HoneyFungus' in e for e in errors), errors)
        # of two fungi the left one is the first; flowers between them are after it
        self.assertEqual([], self.run_map(self.flowers() + fungus(300) + self.trap('HoneyFungus', 1200, id_=21,
                                                                                    extra='<property name="zone" value="24"/>')))
        # a map with none (forest-1) has no such rule
        self.assertEqual([], self.run_map(self.flowers()))

    def test_the_first_harmless_honey_fungus_is_the_first_in_play_order_not_in_x(self):
        early = self.room(self.trap('HoneyFungus', 400, extra='<property name="zone" value="24"/>'))
        late = self.room(self.flowers('x="300" y="304" width="24" height="16"'))   # left of the fungus, but played after it
        self.assertEqual([], check_whole([early, late]))
        errors = check_whole([late, early])
        self.assertTrue(any('before the first harmless HoneyFungus' in e for e in errors), errors)
        # in the same room it is the x order
        same = '<object id="40" name="a" type="Room" x="0" y="0" width="2000" height="368"/>'
        self.assertEqual([], self.run_map(self.flowers() + self.trap('HoneyFungus', 300, extra='<property name="zone" value="24"/>'), rooms=same))
        self.assertTrue(any('before the first' in e for e in self.run_map(
            self.flowers() + self.trap('HoneyFungus', 1000, extra='<property name="zone" value="24"/>'), rooms=same)))

    def test_a_hint_zone_is_kept_clear_except_in_the_tutorial_map(self):
        # forest-0's message zones tile every standing place, so only that map is exempt (FLOWERS_HINT_EXEMPT_MAPS); forest-1 and
        # forest-2 keep the rule: their hints cover x 4320 to 4960 only
        hint = '<object id="30" name="walk" type="Hint" x="780" y="0" width="100" height="368"/>'
        self.assertEqual(('forest-0',), links.FLOWERS_HINT_EXEMPT_MAPS)
        self.assertEqual([], self.run_map(self.flowers(), hint, name='forest-0.tmx'))
        for name in ('forest-1.tmx', 'forest-2.tmx', 'm.tmx'):
            errors = self.run_map(self.flowers(), hint, name=name)
            self.assertTrue(any('lie in the hint zone' in e for e in errors), (name, errors))
        clear = '<object id="30" name="walk" type="Hint" x="900" y="0" width="100" height="368"/>'
        self.assertEqual([], self.run_map(self.flowers(), clear, name='forest-1.tmx'))

    def test_a_bush_is_not_held_to_the_flowers_rules(self):
        self.assertEqual([], self.run_map(decor(box='x="800" y="296" width="32" height="24"') + self.trap('ThornRoot', 830, y=296, w=16, h=24)))

    def test_the_shipped_maps_hold_the_flowers_of_four_kinds_and_pass_every_flower_rule(self):
        sizes = FlowersDecorLinksTest.SIZES
        found = {}
        for name in ('forest-0', 'forest-1', 'forest-2', 'forest-3', 'forest-4'):
            found[name] = [o for path in links.tmx.level_maps(name) for o in ET.parse(path).getroot().iter('object') if o.get('type') == 'Decor' and links.prop(o, 'kind') in links.FLOWER_KINDS]
        self.assertEqual({'forest-0': 8, 'forest-1': 8, 'forest-2': 3, 'forest-3': 1, 'forest-4': 8}, {name: len(objs) for name, objs in found.items()})
        self.assertTrue(all(len(objs) <= links.FLOWERS_MAX_PER_LEVEL for objs in found.values()))
        kinds = {links.prop(o, 'kind') for objs in found.values() for o in objs}
        self.assertEqual(set(links.FLOWER_KINDS), kinds)  # all four kinds are met in the shipped forest
        for objs in found.values():
            for o in objs:
                self.assertEqual(sizes[links.prop(o, 'kind')], (int(o.get('width')), int(o.get('height'))), links.describe(o))


class HangingHiveLinksTest(unittest.TestCase):
    """#365 (D90): mirror of HangingHive.fromMap / floorBelow / movingSolidProblem / validate and RoomChecks.hive."""
    FLOOR = '<object id="9" x="0" y="320" width="640" height="48"/>'
    ROOM = HoneyFungusLinksTest.ROOM

    @staticmethod
    def hive(x=288, y=200, props='', w=24, h=32):
        body = f'<properties>{props}</properties>' if props else ''
        return f'<object id="3" type="HangingHive" x="{x}" y="{y}" width="{w}" height="{h}">{body}</object>'

    def run_map(self, trap, spawn='', collisions=FLOOR, rooms=ROOM):
        return check(tmx(trap + spawn, collisions=collisions).replace('<objectgroup name="Spawn', rooms + '<objectgroup name="Spawn', 1))

    def test_a_hive_over_open_floor_passes(self):
        self.assertEqual([], self.run_map(self.hive()))

    def test_properties_size_and_floor(self):
        self.assertIn("unknown property 'perod'", self.run_map(self.hive(props='<property name="perod" value="4"/>'))[0])
        self.assertIn('not a number', self.run_map(self.hive(props='<property name="period" value="4,5"/>'))[0])
        self.assertIn('must be 24x32', self.run_map(self.hive(w=16))[0])
        self.assertIn('no solid under its mouth', self.run_map(self.hive(), collisions='')[0])
        self.assertIn('minimum is 32', self.run_map(self.hive(y=280))[0])

    def test_period_leaves_calm_at_the_floor(self):
        # band 94 px: 1.0 + 0.392 + 0.8 + 0.8 = 2.99 s at least
        self.assertEqual([], self.run_map(self.hive(props='<property name="period" value="3.0"/>')))
        self.assertIn('shorter than curtain', self.run_map(self.hive(props='<property name="period" value="2.9"/>'))[0])

    def test_the_shortest_period_passes_whichever_way_the_sum_rounds(self):
        # #977 (LoadMargin): y 222 leaves a band of 72 px, 0.3 s of fall; 1.0 + 0.3 + 0.8 + 0.8 is 2.9000000000000004 in Python.
        for curtain, period, short in (('1.0', '2.9', '2.89'), ('1.5', '3.4', '3.39')):
            props = f'<property name="curtain" value="{curtain}"/><property name="period" value="%s"/>'
            self.assertEqual([], self.run_map(self.hive(y=222, props=props % period)), curtain)
            self.assertIn('shorter than curtain', self.run_map(self.hive(y=222, props=props % short))[0])

    def test_band_stops_on_the_first_solid_and_never_covers_a_standing_place(self):
        ledge = self.FLOOR + '<object id="10" x="280" y="260" width="40" height="16"/>'
        self.assertEqual([], self.run_map(self.hive(), collisions=ledge))  # band ends on the ledge, 34 px deep
        self.assertIn('covers the room entrance', self.run_map(self.hive(x=40))[0])
        self.assertIn('covers the room exit', self.run_map(self.hive(x=600))[0])
        lift = '<object id="11" type="Escalator" x="290" y="280" width="32" height="16"/>'
        self.assertIn('moving or switchable Escalator [11]', self.run_map(self.hive(), spawn=lift)[0])


class EmberFissureLinksTest(unittest.TestCase):
    """#366 (D91): mirror of EmberFissure.fromMap / validate / ceilingAbove / floorProblem / movingSolidProblem and RoomChecks.fissure."""
    FLOOR = HangingHiveLinksTest.FLOOR
    ROOM = HoneyFungusLinksTest.ROOM

    @staticmethod
    def fissure(x=288, y=316, props='', w=16, h=12):
        body = f'<properties>{props}</properties>' if props else ''
        return f'<object id="3" type="EmberFissure" x="{x}" y="{y}" width="{w}" height="{h}">{body}</object>'

    def run_map(self, trap, spawn='', collisions=FLOOR, rooms=ROOM):
        return check(tmx(trap + spawn, collisions=collisions).replace('<objectgroup name="Spawn', rooms + '<objectgroup name="Spawn', 1))

    def test_a_fissure_on_open_floor_passes(self):
        self.assertEqual([], self.run_map(self.fissure()))

    def test_properties_size_and_rhythm(self):
        self.assertIn("unknown property 'perod'", self.run_map(self.fissure(props='<property name="perod" value="4"/>'))[0])
        self.assertIn('not a number', self.run_map(self.fissure(props='<property name="period" value="3,5"/>'))[0])
        self.assertIn('must be 16x12', self.run_map(self.fissure(w=24))[0])
        self.assertEqual([], self.run_map(self.fissure(props='<property name="period" value="2.6"/>')))  # 1.0 + 0.8 + 0.8
        self.assertIn('shorter than jet', self.run_map(self.fissure(props='<property name="period" value="2.5"/>'))[0])
        self.assertIn('jet 0.5', self.run_map(self.fissure(props='<property name="jet" value="0.5"/>'))[0])
        self.assertIn('multiple of 16', self.run_map(self.fissure(props='<property name="height" value="100"/>'))[0])

    def test_the_shortest_period_passes_whichever_way_the_sum_rounds(self):
        # #977: 1.3 + 0.8 + 0.8 is 2.9000000000000004 in Python and 1.2 + 0.8 + 0.8 is 2.80000007 in the browser.
        for jet, period, short in (('1.3', '2.9', '2.89'), ('1.2', '2.8', '2.79'), ('1.5', '3.1', '3.09')):
            props = f'<property name="jet" value="{jet}"/><property name="period" value="%s"/>'
            self.assertEqual([], self.run_map(self.fissure(props=props % period)), jet)
            self.assertIn('shorter than jet', self.run_map(self.fissure(props=props % short))[0])

    def test_floor_ceiling_and_platforms(self):
        self.assertIn('needs a solid floor', self.run_map(self.fissure(y=300))[0])
        half = '<object id="9" x="0" y="320" width="296" height="48"/>'
        self.assertIn('needs a solid floor', self.run_map(self.fissure(), collisions=half)[0])
        split = '<object id="9" x="0" y="320" width="296" height="48"/><object id="10" x="296" y="320.3" width="344" height="48"/>'
        self.assertEqual([], self.run_map(self.fissure(), collisions=split))
        branch = self.FLOOR + '<object id="11" type="Platform" x="280" y="272" width="32" height="16"/>'
        self.assertEqual([], self.run_map(self.fissure(), collisions=branch))  # embers pass through a one-way branch
        low = self.FLOOR + '<object id="12" x="280" y="260" width="32" height="40"/>'
        self.assertIn('cuts its jet to 20.0 px', self.run_map(self.fissure(), collisions=low)[0])
        high = self.FLOOR + '<object id="12" x="280" y="200" width="32" height="40"/>'
        self.assertEqual([], self.run_map(self.fissure(), collisions=high))  # cut to 80 px, still a column

    def test_only_a_solid_block_is_floor_not_a_platform_and_all_16_px_are_covered(self):
        self.assertIn('needs a solid floor', self.run_map(self.fissure(), collisions='<object id="9" type="Platform" x="0" y="320" width="640" height="48"/>')[0])
        self.assertIn('needs a solid floor', self.run_map(self.fissure(), collisions='<object id="9" x="300" y="320" width="340" height="48"/>')[0])
        self.assertIn('needs a solid floor', self.run_map(self.fissure(), collisions='<object id="9" x="295" y="320" width="345" height="48"/>')[0])

    def test_never_over_a_standing_place_and_no_moving_solid_in_the_jet(self):
        self.assertIn('covers the room entrance', self.run_map(self.fissure(x=40))[0])
        self.assertIn('covers the room exit', self.run_map(self.fissure(x=604))[0])
        lift = '<object id="11" type="Escalator" x="280" y="250" width="32" height="16"/>'
        self.assertIn('moving or switchable Escalator [11]', self.run_map(self.fissure(), spawn=lift)[0])

    def test_the_java_fixture_passes_the_mirror(self):
        self.assertEqual([], check_fixture('fissure-test'))


class MosquitoSwarmLinksTest(unittest.TestCase):
    """#645 (D151): mirror of MosquitoSwarm.problem and RoomChecks.swarm."""
    FLOOR = HangingHiveLinksTest.FLOOR
    ROOM = HoneyFungusLinksTest.ROOM

    @staticmethod
    def swarm(x=309, y=298, neg=4, pos=4, vertical=False):
        v = '<property name="isVertical" type="bool" value="true"/>' if vertical else ''
        return (f'<object id="3" type="MosquitoSwarm" x="{x}" y="{y}" width="22" height="18"><properties>{v}'
                f'<property name="offNeg" value="{neg}"/><property name="offPos" value="{pos}"/></properties></object>')

    def run_map(self, swarm, collisions=FLOOR, rooms=ROOM):
        return check(tmx(swarm, collisions=collisions).replace('<objectgroup name="Spawn', rooms + '<objectgroup name="Spawn', 1))

    def test_low_high_and_vertical_lines_pass(self):
        for swarm in (self.swarm(), self.swarm(y=302), self.swarm(y=272), self.swarm(y=298, neg=3, pos=0, vertical=True)):
            self.assertEqual([], self.run_map(swarm), swarm)

    def test_no_free_way_past(self):
        self.assertIn('no way past', self.run_map(self.swarm(y=284))[0])
        ceiling = self.FLOOR + '<object id="12" x="200" y="220" width="240" height="24"/>'
        self.assertIn('no way past', self.run_map(self.swarm(), collisions=ceiling)[0])
        self.assertEqual([], self.run_map(self.swarm(y=270), collisions=ceiling))
        self.assertIn('no way past open', self.run_map(self.swarm(y=268, neg=0, pos=0.625, vertical=True))[0])

    def test_numbers_room_solids_standing_places_and_floor(self):
        self.assertIn('offNeg', self.run_map(self.swarm(neg=-1))[0])
        self.assertIn('leaving the room', self.run_map(self.swarm(x=20, pos=0))[0])
        self.assertIn('camera', self.run_map(self.swarm(y=4, neg=0, pos=0))[0])
        post = self.FLOOR + '<object id="12" x="390" y="290" width="16" height="30"/>'
        self.assertIn('solid', self.run_map(self.swarm(), collisions=post)[0])
        self.assertIn('entrance', self.run_map(self.swarm(x=72, neg=0))[0])
        broken = '<object id="9" x="0" y="320" width="300" height="48"/><object id="10" x="340" y="320" width="300" height="48"/>'
        self.assertIn('needs a floor', self.run_map(self.swarm(), collisions=broken)[0])

    def test_a_post_of_the_footbridge_stands_in_black_water(self):
        water = '<object id="8" type="BlackWater" x="64" y="320" width="96" height="48"/>'
        post = lambda x: decor('bridge-post', f'x="{x}" y="250" width="16" height="96"')
        self.assertEqual([], check(tmx(post(100) + water, FLOOR)))
        self.assertIn('stands in no black water', check(tmx(post(200) + water, FLOOR))[0])

    def test_a_flower_wakes_a_log_that_sleeps_on_its_water(self):
        water = '<object id="8" type="BlackWater" x="240" y="320" width="160" height="48"/>'
        thing = lambda ident, type_, box, **props: f'<object id="{ident}" type="{type_}" {box}><properties>' + ''.join(
            f'<property name="{k}" value="{v}"/>' for k, v in props.items()) + '</properties></object>'
        bud = lambda **p: thing(2, 'Trigger', 'x="200" y="296" width="16" height="24"', **{'skin': 'flower', 'target': '4', **p})
        log = lambda width=64, **p: thing(4, 'Escalator', f'x="240" y="304" width="{width}" height="16"', **{'skin': 'sunken', 'running': 'false', **p})
        wall = thing(4, 'Actionable', 'x="400" y="208" width="16" height="112"', type='Wall')
        ladder = thing(4, 'Ladder', 'x="400" y="208" width="16" height="112"')
        says = lambda objects: links.check_fern_flowers(spawn_of(objects))
        self.assertEqual([], says(bud() + log() + water))
        self.assertEqual([], says(bud() + wall))
        for wrong, why in ((bud(skin='rose') + wall, "unknown skin 'rose'"), (bud() + ladder, 'a flower wakes'), (bud(throwActivated='true') + wall, "hero's hand only"),
                           (log() + water, 'no fern flower'), (thing(2, 'Trigger', 'x="200" y="304" width="16" height="16"', target='4') + log() + water, 'no fern flower'),
                           (bud(target='99'), 'names neither'), (bud() + log(running='true') + water, 'running = false'), (bud() + log(isVertical='true') + water, 'never up'),
                           (bud() + log(48) + water, '64 x 16'), (bud() + log(offPos='5') + water, 'one BlackWater all its way'), (bud() + log(skin='oak') + water, "unknown skin 'oak'")):
            self.assertTrue(any(why in e for e in says(wrong)), why)

    def test_the_swamps_open_water_between_level_banks_and_its_mire_are_ways_past(self):
        def banks(right=320, gap=''):
            return f'<object id="9" x="0" y="320" width="300" height="48"/><object id="10" x="380" y="{right}" width="260" height="48"/>' + gap
        water = '<object id="4" type="BlackWater" x="300" y="336" width="80" height="32"/>'
        mire = '<object id="12" type="QuickSand" x="300" y="320" width="80" height="48"/>'
        says = lambda swarm, collisions: [e for e in self.run_map(swarm, collisions=collisions) if 'MosquitoSwarm' in e]
        high = self.swarm(y=266)
        self.assertEqual([], says(high + water, banks()))
        self.assertEqual([], says(high, banks(gap=mire)))
        self.assertIn('needs a floor', says(high, banks())[0])
        self.assertIn('needs a floor', says(high + water, banks(right=304))[0])   # banks of two heights
        self.assertIn('no way past', says(self.swarm(y=284) + water, banks())[0])

    def test_the_java_fixtures_pass_or_fail_as_in_the_game(self):
        tiles = Path(__file__).resolve().parents[1] / 'core/src/test/resources/tiles'
        for name in ('mosquito-test', 'mosquito-still', 'mosquito-run', 'mosquito-high', 'mosquito-vertical'):
            self.assertEqual([], check((tiles / f'{name}.tmx').read_text(encoding='utf-8')), name)
        self.assertIn('entrance', check((tiles / 'mosquito-entrance.tmx').read_text(encoding='utf-8'))[0])
        self.assertIn('moving on its line', check((tiles / 'mosquito-stone.tmx').read_text(encoding='utf-8'))[0])

    def test_a_falling_trap_over_the_line_fails_through_its_whole_fall(self):
        for trap, box in (('FallingStone', 'x="300" y="0" width="16" height="16"'),
                          ('FallingBranch', 'x="296" y="200" width="32" height="16"')):
            over = falling(trap, 'zoneX=292 zoneY=280 zoneWidth=40 zoneHeight=40', box=box)
            errors = self.run_map(self.swarm() + over)
            self.assertTrue(any('moving on its line' in e for e in errors), (trap, errors))
            clear = falling(trap, 'zoneX=492 zoneY=280 zoneWidth=40 zoneHeight=40', box=box.replace('x="3', 'x="5').replace('x="2', 'x="5'))
            errors = self.run_map(self.swarm() + clear)
            self.assertFalse(any('MosquitoSwarm' in e for e in errors), (trap, errors))


class LegHoldLinksTest(unittest.TestCase):
    """#561 (D128): mirror of LegHold.fromMap / validate / problem and RoomChecks.legHold."""
    FLOOR = HangingHiveLinksTest.FLOOR
    ROOM = HoneyFungusLinksTest.ROOM

    @staticmethod
    def hold(x=288, y=304, props='', w=32, h=16):
        body = f'<properties>{props}</properties>' if props else ''
        return f'<object id="3" type="LegHold" x="{x}" y="{y}" width="{w}" height="{h}">{body}</object>'

    def run_map(self, trap, spawn='', collisions=FLOOR, rooms=ROOM):
        return check(tmx(trap + spawn, collisions=collisions).replace('<objectgroup name="Spawn', rooms + '<objectgroup name="Spawn', 1))

    def test_a_leghold_on_open_floor_passes(self):
        self.assertEqual([], self.run_map(self.hold()))

    def test_properties_size_and_ranges(self):
        self.assertIn("unknown property 'zon'", self.run_map(self.hold(props='<property name="zon" value="24"/>'))[0])
        self.assertIn('not a number', self.run_map(self.hold(props='<property name="zone" value="2,4"/>'))[0])
        self.assertIn('must be 32x16', self.run_map(self.hold(w=16))[0])
        self.assertIn('zone 8.0', self.run_map(self.hold(props='<property name="zone" value="8"/>'))[0])
        self.assertIn('window 0.5', self.run_map(self.hold(props='<property name="window" value="0.5"/>'))[0])
        self.assertEqual([], self.run_map(self.hold(props='<property name="zone" value="16"/><property name="window" value="3"/>')))

    def test_floor_headroom_and_platforms(self):
        self.assertIn('needs a floor', self.run_map(self.hold(y=290))[0])
        half = '<object id="9" x="0" y="320" width="300" height="48"/>'
        self.assertIn('needs a floor', self.run_map(self.hold(), collisions=half)[0])
        platform = '<object id="9" type="Platform" x="256" y="320" width="96" height="16"/>'
        self.assertEqual([], self.run_map(self.hold(), collisions=platform))  # a one-way platform is a floor
        roof = self.FLOOR + '<object id="12" x="280" y="250" width="64" height="16"/>'
        self.assertIn('free height', self.run_map(self.hold(), collisions=roof)[0])
        overhead = self.FLOOR + '<object id="12" type="Platform" x="280" y="240" width="64" height="16"/>'
        self.assertEqual([], self.run_map(self.hold(), collisions=overhead))  # forest-entry's ledge is overhead

    def test_never_over_a_standing_place(self):
        self.assertIn('covers the room entrance', self.run_map(self.hold(x=40))[0])
        self.assertIn('covers the room exit', self.run_map(self.hold(x=590))[0])

    def test_the_lance_root_has_the_fissures_rules(self):
        root = '<object id="3" type="LanceRoot" x="288" y="316" width="16" height="12"/>'
        self.assertEqual([], self.run_map(root))
        bad = '<object id="3" type="LanceRoot" x="288" y="316" width="24" height="12"/>'
        self.assertIn('LanceRoot', self.run_map(bad)[0])

    def test_the_java_fixtures_pass_the_mirror(self):
        self.assertEqual([], links.check_map(ROOT / 'core/src/test/resources/tiles/leghold-test.tmx'))
        self.assertEqual([], check_fixture('lance-test'))


class SnareLinksTest(unittest.TestCase):
    """#956 (D251): mirror of Snare.fromMap / problem and RoomChecks.snare."""
    FLOOR = HangingHiveLinksTest.FLOOR
    ROOM = HoneyFungusLinksTest.ROOM

    @staticmethod
    def snare(x=288, y=314, props='<property name="bend" value="left"/>', w=24, h=6):
        body = f'<properties>{props}</properties>' if props else ''
        return f'<object id="3" type="Snare" x="{x}" y="{y}" width="{w}" height="{h}">{body}</object>'

    def run_map(self, trap, collisions=FLOOR):
        return check(tmx(trap, collisions=collisions).replace('<objectgroup name="Spawn', self.ROOM + '<objectgroup name="Spawn', 1))

    def test_a_snare_on_open_floor_passes_either_way(self):
        self.assertEqual([], self.run_map(self.snare()))
        self.assertEqual([], self.run_map(self.snare(props='<property name="bend" value="right"/>')))

    def test_properties_and_size_are_strict(self):
        self.assertIn('bend must be', self.run_map(self.snare(props=''))[0])
        self.assertIn('bend must be', self.run_map(self.snare(props='<property name="bend" value="up"/>'))[0])
        self.assertIn("unknown property 'zone'", self.run_map(self.snare(props='<property name="bend" value="left"/><property name="zone" value="2"/>'))[0])
        self.assertIn('must be 24x6', self.run_map(self.snare(w=32))[0])

    def test_floor_root_headroom_and_room(self):
        self.assertIn('needs a floor', self.run_map(self.snare(y=290))[0])
        self.assertIn('needs a floor', self.run_map(self.snare(), collisions='<object id="9" x="0" y="320" width="300" height="48"/>')[0])
        self.assertIn('root of its tree', self.run_map(self.snare(), collisions='<object id="9" x="288" y="320" width="352" height="48"/>')[0])
        platform = '<object id="9" type="Platform" x="200" y="320" width="200" height="16"/>'
        self.assertEqual([], self.run_map(self.snare(), collisions=platform))
        roof = self.FLOOR + '<object id="12" x="280" y="250" width="64" height="16"/>'
        self.assertIn('free height', self.run_map(self.snare(), collisions=roof)[0])
        overhead = self.FLOOR + '<object id="12" type="Platform" x="280" y="240" width="64" height="16"/>'
        self.assertEqual([], self.run_map(self.snare(), collisions=overhead))
        wide = '<object id="9" x="0" y="320" width="700" height="48"/>'
        self.assertIn('inside the room', self.run_map(self.snare(x=612, props='<property name="bend" value="right"/>'), collisions=wide)[0])

    def test_never_over_a_standing_place(self):
        self.assertIn('covers the room entrance', self.run_map(self.snare(x=40))[0])
        self.assertIn('covers the room exit', self.run_map(self.snare(x=590, props='<property name="bend" value="left"/>'))[0])

    def test_the_java_fixtures_pass_the_mirror(self):
        base = Path(__file__).resolve().parents[1] / 'core/src/test/resources/tiles'
        for name in ('snare-test.tmx', 'snare-bat.tmx', 'snare-owl.tmx'):
            self.assertEqual([], check((base / name).read_text(encoding='utf-8')), name)
        for name in ('snare-bad-bend.tmx', 'snare-no-floor.tmx', 'snare-on-entrance.tmx'):
            self.assertNotEqual([], check((base / name).read_text(encoding='utf-8')), name)


class BrambleChaseLinksTest(unittest.TestCase):
    """#957 (D252): mirror of BrambleChase.startOf / problem and RoomChecks.chase."""
    FLOOR = HangingHiveLinksTest.FLOOR
    START = '<property name="start" value="240"/>'

    @staticmethod
    def chase(x=0, y=0, w=56, h=368, props=START, object_id=3):
        body = f'<properties>{props}</properties>' if props else ''
        return f'<object id="{object_id}" type="BrambleChase" x="{x}" y="{y}" width="{w}" height="{h}">{body}</object>'

    def run_map(self, spawn, collisions=FLOOR, entrance=128, room='Room', room_exit='<object name="one" type="RoomExit" x="600" y="272" width="32" height="48"/>'):
        rooms = (f'<objectgroup name="Rooms"><object name="one" type="{room}" x="0" y="0" width="640" height="368"/>'
                 f'<object name="one" type="RoomStart" x="{entrance}" y="272"><point/></object>{room_exit}</objectgroup>')
        return check(tmx(spawn, collisions=collisions).replace('<objectgroup name="Spawn', rooms + '<objectgroup name="Spawn', 1))

    def fails(self, text, *args, **kwargs):
        found = self.run_map(*args, **kwargs)
        self.assertTrue(any('BrambleChase' in e and text in e for e in found), (text, found))

    def test_a_chase_at_the_rooms_left_end_passes(self):
        self.assertEqual([], self.run_map(self.chase()))
        floors = ''.join(f'<object id="{9 + i}" x="{x}" y="{y}" width="{w}" height="48"/>' for i, (x, y, w) in enumerate(((0, 320, 180), (244, 320, 32), (276, 368, 32), (308, 320, 332))))
        trunk = '<object id="5" type="RollingTrunk" x="540" y="272" width="48" height="48"><properties><property name="trigger" type="float" value="380"/></properties></object>'
        self.assertEqual([], self.run_map(self.chase() + trunk, collisions=floors))

    def test_the_property_is_strict(self):
        self.fails('needs the property start', self.chase(props=''))
        self.fails("unknown property 'speed'", self.chase(props=self.START + '<property name="speed" value="90"/>'))
        for bad in ('far', 'NaN', '1e400'):
            self.fails('not a number', self.chase(props=f'<property name="start" value="{bad}"/>'))

    def test_the_wall_fills_the_rooms_left_end(self):
        for wall in (self.chase(x=16), self.chase(y=16), self.chase(h=320)):
            self.fails('left end', wall)
        self.fails('48 px wide', self.chase(w=40))

    def test_the_line_the_exit_and_the_entrance(self):
        self.fails('96 px past its front', self.chase(props='<property name="start" value="151"/>'))
        self.fails('before the room exit', self.chase(props='<property name="start" value="600"/>'))
        self.fails('needs an exit', self.chase(), room_exit='')
        self.fails('reach the room entrance', self.chase(), entrance=80)
        self.fails('before its start line', self.chase(), entrance=220)

    def test_a_platform_is_floor_and_the_48_px_are_covered_from_end_to_end(self):
        """The torn earth lies x 56 to 104."""
        def floor(x, w, kind_=''):
            return f'<object id="9" type="{kind_}" x="{x}" y="320" width="{w}" height="48"/>'
        self.assertEqual([], self.run_map(self.chase(), collisions=floor(0, 640, 'Platform')))
        self.fails('flat floor', self.chase(), collisions=floor(60, 580))
        self.fails('flat floor', self.chase(), collisions=floor(0, 100) + floor(300, 340))

    def test_the_torn_earth_needs_floor(self):
        self.fails('flat floor', self.chase(), collisions='<object id="9" x="90" y="320" width="550" height="48"/>')
        self.assertEqual([], self.run_map(self.chase(), collisions='<object id="9" x="0" y="320" width="80" height="48"/><object id="10" x="80" y="320" width="560" height="48"/>'))

    def test_alone_and_nothing_on_a_clock(self):
        self.fails('not the only one', self.chase() + self.chase(object_id=4))
        for clocked in links.CHASE_CLOCKED:
            self.fails(f'a {clocked} [5] on a clock', self.chase() + f'<object id="5" type="{clocked}" x="400" y="250" width="16" height="16"/>')

    def test_not_in_a_side_room(self):
        self.fails('side room', self.chase(), room='SideRoom')

    def test_the_lists_are_read_from_the_java(self):
        self.assertEqual({'HangingHive', 'EmberFissure', 'LanceRoot', 'Bramble', 'Puffball', 'ThornVine', 'MosquitoSwarm', 'Bat', 'Owl', 'Crystal', 'Escalator', 'BossLift'}, set(links.CHASE_CLOCKED))
        self.assertEqual(('start',), links.CHASE_PROPERTIES)

    def test_the_java_fixtures_pass_the_mirror(self):
        self.assertEqual([], check_fixture('chase-test'))


def decoy_level(side_width=640, side_height=368, start='<object name="side" type="DecoyStart" x="400" y="208"><point/></object>',
                back='<object name="side" type="ReturnPortal" x="16" y="272" width="16" height="48"/>', long_extra='', long_spawn='', side_spawn='', more=()):
    """The maps of a long room with a decoy on a ledge, a room after it and the cave (D205), as core/src/test/resources/tiles/decoy-test has them."""
    def room(markers, spawn=''):
        return ('<?xml version="1.0"?><map width="100" height="23" tilewidth="16" tileheight="16"><objectgroup name="Rooms">' + markers + '</objectgroup>'
                '<objectgroup name="SpawnPoints">' + spawn + '</objectgroup><objectgroup name="Collisions"></objectgroup></map>')
    return [room('<object name="long" type="Room" x="0" y="0" width="960" height="368"/>'
                 '<object name="long" type="RoomStart" x="64" y="272"><point/></object>'
                 '<object name="long" type="RoomExit" x="880" y="272" width="32" height="48"/>'
                 '<object name="side" type="DecoyPortal" x="480" y="208" width="32" height="48"/>' + start + long_extra, long_spawn),
            room('<object name="after" type="Room" x="0" y="0" width="640" height="368"/>'
                 '<object name="after" type="RoomStart" x="32" y="272"><point/></object>'),
            room(f'<object name="side" type="SideRoom" x="0" y="0" width="{side_width}" height="{side_height}"/>'
                 '<object name="side" type="RoomStart" x="64" y="272"><point/></object>'
                 '<object name="side" type="RoomExit" x="544" y="272" width="32" height="48"/>' + back, side_spawn), *(room(text) for text in more)]


class DecoyLinksTest(unittest.TestCase):
    """D205 (#854): the decoy portal's markers, mirrored from RoomLayout, and what only a map can show."""

    def test_a_consistent_decoy_passes(self):
        self.assertEqual([], check_whole(decoy_level()))

    def test_the_shipped_fixture_passes(self):
        self.assertEqual([], check_fixture('decoy-test'))

    def test_a_side_room_without_a_decoy_start_fails(self):
        errors = check_whole(decoy_level(start=''))
        self.assertTrue(any("expects exactly one DecoyStart" in e for e in errors), errors)

    def test_a_marker_that_names_no_side_room_fails(self):
        errors = check_whole(decoy_level(long_extra='<object name="nowhere" type="DecoyPortal" x="480" y="208" width="32" height="48"/>'))
        self.assertTrue(any("names no SideRoom" in e for e in errors), errors)

    def test_the_hero_must_stand_clear_of_the_decoy_at_its_start(self):
        errors = check_whole(decoy_level(start='<object name="side" type="DecoyStart" x="470" y="208"><point/></object>'))
        self.assertTrue(any("would send him back at once" in e for e in errors), errors)
        self.assertEqual([], check_whole(decoy_level(start='<object name="side" type="DecoyStart" x="420" y="208"><point/></object>')),
                         "the body 24 px or more from the decoy is clear")

    def test_nothing_lethal_stands_within_96_px_of_the_start(self):
        near = '<object id="5" name="spikes" type="ThornRoot" x="440" y="304" width="16" height="24"/>'
        errors = [e for e in check_whole(decoy_level(long_spawn=near)) if "DecoyStart" in e]
        self.assertTrue(any("ThornRoot" in e for e in errors), errors)
        far = '<object id="5" name="spikes" type="ThornRoot" x="800" y="304" width="16" height="24"/>'
        self.assertEqual([], [e for e in check_whole(decoy_level(long_spawn=far)) if "DecoyStart" in e])

    def test_a_side_room_without_a_return_portal_fails(self):
        errors = check_whole(decoy_level(back=''))
        self.assertTrue(any("expects exactly one ReturnPortal" in e for e in errors), errors)

    def test_a_return_portal_must_lie_inside_the_side_room_and_clear_of_the_start(self):
        outside = '<object name="side" type="ReturnPortal" x="-8" y="272" width="16" height="48"/>'
        self.assertTrue(any("ReturnPortal" in e and "outside" in e for e in check_whole(decoy_level(back=outside))))
        near = '<object name="side" type="ReturnPortal" x="48" y="272" width="16" height="48"/>'
        self.assertTrue(any("ReturnPortal" in e and "back at once" in e for e in check_whole(decoy_level(back=near))))
        edge = '<object name="side" type="ReturnPortal" x="16" y="272" width="40" height="48"/>'   # the hero's body starts at x 81: a gap of 24 allows the right edge at 57
        self.assertEqual([], check_whole(decoy_level(back=edge)))
        too_close = '<object name="side" type="ReturnPortal" x="16" y="272" width="42" height="48"/>'
        self.assertTrue(any("back at once" in e for e in check_whole(decoy_level(back=too_close))))

    def test_nothing_lethal_stands_within_96_px_of_the_return_portal(self):
        near = '<object id="5" name="spikes" type="ThornRoot" x="100" y="296" width="16" height="24"/>'
        errors = [e for e in check_whole(decoy_level(side_spawn=near)) if "ReturnPortal" in e]
        self.assertTrue(any("ThornRoot" in e for e in errors), errors)
        far = '<object id="5" name="spikes" type="ThornRoot" x="160" y="296" width="16" height="24"/>'
        self.assertEqual([], [e for e in check_whole(decoy_level(side_spawn=far)) if "ReturnPortal" in e])

    def test_a_side_room_is_one_screen_unless_its_level_has_wider_caves(self):
        errors = check_whole(decoy_level(side_width=700))
        self.assertTrue(any("640 px at most" in e for e in errors), errors)
        self.assertFalse(any("px at most" in e for e in check_whole(decoy_level(side_width=700), 'forest-2')))
        for stem, width in (('forest-1', 640), ('forest-2', 960), ('forest-3', 1280), ('forest-4', 1280)):
            self.assertEqual(width, links.SIDE_ROOM_WIDTHS.get(stem, links.SIDE_ROOM_WIDTH))

    def test_a_side_room_is_one_screen_high_unless_its_level_has_taller_caves(self):
        def high(height, name='level-1'):
            return [e for e in check_whole(decoy_level(side_height=height), name) if 'high at most' in e]
        self.assertEqual([], high(368), 'one screen passes')
        self.assertEqual([], high(320), 'a shorter cave passes: the height is an upper limit')
        self.assertTrue(any('384 px high' in e and '368 px high at most' in e for e in high(384)), high(384))
        self.assertTrue(high(544), 'a map of another name keeps one screen')
        self.assertTrue(high(384, 'forest-1'))
        self.assertEqual([], high(544, 'forest-2'), 'forest-2 allows one and a half screens')
        self.assertTrue(any('560 px high' in e and '544 px high at most' in e for e in high(560, 'forest-2')), high(560, 'forest-2'))
        for stem in ('forest-3', 'forest-4'):
            self.assertEqual([], high(736, stem), stem + ' allows two screens')
            self.assertTrue(any('752 px high' in e and '736 px high at most' in e for e in high(752, stem)), high(752, stem))
        for stem, height in (('forest-1', 368), ('forest-2', 544), ('forest-3', 736), ('forest-4', 736), ('level-1', 368)):
            self.assertEqual(height, links.SIDE_ROOM_HEIGHTS.get(stem, links.SIDE_ROOM_HEIGHT))

    def test_a_decoy_outside_every_long_room_fails(self):
        errors = check_whole([text.replace('x="480" y="208" width="32" height="48"', 'x="480" y="500" width="32" height="48"') for text in decoy_level()])
        self.assertTrue(any("inside one long room" in e for e in errors), errors)

    def test_a_long_room_holds_one_decoy(self):
        second = ('<object name="two" type="DecoyPortal" x="240" y="208" width="32" height="48"/>'
                  '<object name="two" type="DecoyStart" x="160" y="208"><point/></object>')
        cave = ('<object name="two" type="SideRoom" x="0" y="0" width="320" height="368"/>'
                '<object name="two" type="RoomStart" x="32" y="272"><point/></object>'
                '<object name="two" type="RoomExit" x="256" y="272" width="32" height="48"/>'
                '<object name="two" type="ReturnPortal" x="16" y="272" width="16" height="48"/>')
        errors = check_whole(decoy_level(long_extra=second, more=(cave,)))
        self.assertTrue(any("already holds the decoy" in e for e in errors), errors)


class DenLandingTest(unittest.TestCase):
    """#995: no place a falling hero can land on in a den is a pocket he cannot climb out of (the forest-teeth-den playtest of 2026-12-18)."""

    @staticmethod
    def groups(ledge_x, ledge_w=128):
        def block(x, y, w, h, name='', type_=''):
            return ET.fromstring(f'<object name="{name}" type="{type_}" x="{x}" y="{y}" width="{w}" height="{h}"/>')
        collisions = [block(0, 0, 80, 48, 'cave-ceiling'), block(128, 0, 1152, 48, 'cave-ceiling'), block(0, 48, 16, 256, 'Wall', 'Wall'),
                      block(1264, 48, 16, 256, 'Wall', 'Wall'), block(0, 304, 1280, 64), block(ledge_x, 208, ledge_w, 96)]
        group = ET.Element('objectgroup', {'name': 'Collisions'})
        group.extend(collisions)
        return {'Collisions': list(group)}

    EXIT = ET.fromstring('<object type="RoomExit" x="1224" y="256" width="16" height="48"/>')

    def test_a_ledge_beside_a_pocket_96_px_deep_is_refused(self):
        errors = links.den_landing_problems(self.groups(48), self.EXIT)
        self.assertEqual(1, len(errors), errors)
        self.assertIn('x 16-48 at y 304', errors[0])

    def test_a_ledge_that_reaches_the_wall_leaves_no_pocket(self):
        self.assertEqual([], links.den_landing_problems(self.groups(16, 160), self.EXIT))

    def test_a_step_of_64_px_or_less_leads_out_of_the_pocket(self):
        groups = self.groups(48)
        groups['Collisions'].append(ET.fromstring('<object x="16" y="256" width="32" height="48"/>'))
        # the pocket's own floor is now a step 48 px up, then the ledge 48 px more: each within a jump
        self.assertEqual([], links.den_landing_problems(groups, self.EXIT))


class StandingPlacesTest(unittest.TestCase):
    """#1010: where the game puts the hero he stands in the room, in no solid and no door, on a floor; in a door he can stand. Mirrors StandingPlacesTest.java."""
    BLOCKS = ('<object id="1" type="Wall" x="0" y="0" width="16" height="304"/><object id="2" type="Wall" x="912" y="0" width="16" height="304"/>'
              '<object id="3" x="0" y="304" width="928" height="64"/><object id="4" type="Platform" x="816" y="240" width="64" height="16"/>')

    @staticmethod
    def text(back=(856, 256), start=(8, 256), exit_='x="896" y="256" width="16" height="48"', blocks=BLOCKS, spawn='', side=''):
        """The room forest-verge as it is now, its cave's return point 9 px from its exit."""
        return ('<map width="58" height="23" tilewidth="16" tileheight="16"><objectgroup name="Rooms">'
                '<object id="10" name="verge" type="Room" x="0" y="0" width="928" height="368"/>'
                f'<object id="11" name="verge" type="RoomStart" x="{start[0]}" y="{start[1]}"/><object id="12" name="verge" type="RoomExit" {exit_}/>'
                '<object id="13" name="den" type="DecoyPortal" x="832" y="192" width="32" height="48"/>'
                f'<object id="14" name="den" type="DecoyStart" x="{back[0]}" y="{back[1]}"/>{side}</objectgroup>'
                f'<objectgroup name="SpawnPoints">{spawn}</objectgroup><objectgroup name="Collisions">{blocks}</objectgroup></map>')

    def problems(self, **changes):
        return links.check_standing_places(links.layers(ET.fromstring(self.text(**changes))))

    def one(self, words, **changes):
        errors = self.problems(**changes)
        self.assertEqual(1, len(errors), errors)
        self.assertIn(words, errors[0])

    def test_the_verge_as_it_is_passes(self):
        self.assertEqual([], self.problems())

    def test_the_return_point_of_issue_1010_is_named(self):
        self.one("room 'verge': the hero at DecoyStart", back=(908, 256))
        self.one('leaves the room', back=(908, 256))

    def test_a_start_in_a_wall_or_in_the_ground_fails(self):
        self.one('stands in the solid', back=(882, 256))    # his body 1 px in the right wall
        self.one('stands in the RoomExit', back=(881, 256))
        self.one('lies in no room', start=(-2, 256))
        self.one('stands in the solid', start=(8, 257))
        wall = '<object id="20" type="Actionable" x="40" y="240" width="16" height="64"><properties><property name="type" value="Wall"/></properties></object>'
        self.one('stands in the solid', start=(16, 256), spawn=wall)
        self.assertEqual([], self.problems(start=(16, 256), spawn=wall.replace('"Wall"', '"Torch"')))

    def test_a_start_over_the_floor_or_past_a_ledges_end_fails(self):
        self.one('no floor under its feet', start=(8, 240))
        self.assertEqual([], self.problems(back=(800, 192)), 'one px on a one-way ledge holds him')
        self.one('no floor under its feet', back=(785, 192))
        sand = self.BLOCKS.replace('<object id="3" x="0"', '<object id="3" type="QuickSand" x="0"')
        self.assertTrue(any('no floor under its feet' in e for e in self.problems(blocks=sand)))

    def test_a_lift_or_a_falling_platform_is_no_floor_for_a_start(self):
        for carrier in ('Escalator', 'BossLift', 'FallingPlatform'):
            spawn = f'<object id="20" type="{carrier}" x="400" y="200" width="32" height="16"/>'
            self.one('no floor under its feet', start=(392, 152), spawn=spawn)
            self.one('no floor under its feet', back=(392, 152), spawn=spawn)

    def test_a_start_in_a_door_fails(self):
        self.one('stands in the RoomExit', back=(866, 256))
        self.assertEqual([], self.problems(back=(865, 256)))
        self.one('stands in the DecoyPortal', back=(820, 192))

    def test_a_door_the_hero_cannot_stand_in_fails(self):
        self.one('no floor lets the hero stand in RoomExit', exit_='x="896" y="100" width="16" height="48"')
        self.one('no floor lets the hero stand in RoomExit', exit_='x="916" y="256" width="8" height="48"')    # inside the right wall
        self.one('no floor lets the hero stand in RoomExit', exit_='x="904" y="256" width="32" height="48"')    # past the room's edge
        self.one('lies in no room', exit_='x="920" y="256" width="16" height="48"')

    def test_a_cave_is_read_like_a_room(self):
        cave = ('<object id="15" name="den" type="SideRoom" x="0" y="0" width="928" height="368"/><object id="16" name="den" type="RoomStart" x="32" y="{}"/>'
                '<object id="17" name="den" type="ReturnPortal" x="{}" y="256" width="8" height="48"/>')
        text = ('<map><objectgroup name="Rooms">{}</objectgroup><objectgroup name="Collisions">' + self.BLOCKS + '</objectgroup></map>')

        def problems(*at):
            return links.check_standing_places(links.layers(ET.fromstring(text.format(cave.format(*at)))))
        self.assertEqual([], problems(256, 16))
        self.assertIn('no floor under its feet', problems(250, 16)[0])
        self.assertIn('stand in ReturnPortal', problems(256, 4)[0])
        self.assertIn('stands in the ReturnPortal', problems(256, 50)[0])

    def test_the_gate_runs_the_rule_on_every_shipped_map(self):
        """check_map calls it for a shipped map; the fixtures of the tests are bare rooms."""
        def named(path):
            return [e for e in links.check_map(path) if '#1010' in e]
        for shipped in links.tmx.map_files():
            self.assertEqual([], named(shipped))
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / 'forest-verge.tmx'
            path.write_text(self.text(back=(908, 256)), encoding='utf-8')
            self.assertEqual([], named(path))
            with unittest.mock.patch.object(links.tmx, 'is_shipped', return_value=True):
                self.assertEqual(1, len(named(path)))


class LevelOfRoomMapsTest(unittest.TestCase):
    """#977: what a level must hold as a whole; no single map shows it."""

    ROOM = '<object name="{0}" type="Room" x="0" y="0" width="960" height="368"/><object name="{0}" type="RoomStart" x="64" y="272"/><object name="{0}" type="RoomExit" x="880" y="272" width="32" height="48"/>'
    DECOY = ('<object name="cave" type="DecoyPortal" x="480" y="208" width="32" height="48"/>', '<object name="cave" type="DecoyStart" x="400" y="208"/>')
    CAVE = ('<object name="cave" type="SideRoom" x="0" y="0" width="640" height="368"/><object name="cave" type="RoomStart" x="64" y="272"/>'
            '<object name="cave" type="RoomExit" x="544" y="272" width="32" height="48"/>')
    BACK = '<object name="cave" type="ReturnPortal" x="16" y="272" width="16" height="48"/>'

    def problems(self, spawn=None, decoy=DECOY, cave=CAVE + BACK):
        """check_level of the rooms `one` and `two` and the cave of `one`; `spawn` is {map: objects}."""
        maps = {'one': self.ROOM.format('one') + ''.join(decoy), 'two': self.ROOM.format('two'), 'cave': cave}
        ids = itertools.count(1)
        numbered = {name: [re.sub(r'<object (?:id="\d+" )?', lambda _: f'<object id="{next(ids)}" ', part) for part in (markers, (spawn or {}).get(name, ''))]
                    for name, markers in maps.items()}
        with tempfile.TemporaryDirectory() as folder:
            tiles = Path(folder)
            (tiles / 'forest').mkdir()
            for name, (markers, spawns) in numbered.items():
                (tiles / 'forest' / f'{name}.tmx').write_text(
                    f'<map width="60" height="23" tilewidth="16" tileheight="16"><objectgroup name="Rooms">{markers}</objectgroup>'
                    f'<objectgroup name="SpawnPoints">{spawns}</objectgroup></map>', encoding='utf-8')
            (tiles / 'forest-1.level').write_text('room one\nroom two\n', encoding='utf-8')
            return links.check_level('forest-1', tiles)

    @staticmethod
    def flowers(ident, kind_, x=500):
        return f'<object id="{ident}" type="Decor" x="{x}" y="296" width="24" height="24"><properties><property name="kind" value="{kind_}"/></properties></object>'

    def test_a_decoy_in_its_room_and_the_cave_in_another_map_pass(self):
        self.assertEqual([], self.problems())

    def test_the_decoy_and_its_cave_are_read_together(self):
        self.assertIn('expects exactly one DecoyStart', self.problems(decoy=self.DECOY[:1])[0])
        with self.assertRaisesRegex(links.tmx.LayoutError, "cave.tmx needs one ReturnPortal named 'cave', found 0"):
            self.problems(cave=self.CAVE)
        self.assertIn('its markers lie in the wrong map', self.problems(decoy=(self.DECOY[0],), cave=self.CAVE + self.BACK + self.DECOY[1])[0])
        self.assertIn('the hero at its DecoyStart stands', self.problems(decoy=(self.DECOY[0], self.DECOY[1].replace('400', '470')))[0])

    def test_a_thorn_counts_only_in_the_map_it_stands_in(self):
        thorn = '<object id="5" name="spikes" type="ThornRoot" x="{}" y="{}" width="16" height="24"/>'
        by_start, by_back = thorn.format(440, 232), thorn.format(100, 296)
        self.assertIn('px of its DecoyStart', self.problems({'one': by_start})[0])
        self.assertIn('px of its ReturnPortal', self.problems({'cave': by_back})[0])
        self.assertEqual([], self.problems({'one': by_back, 'two': by_start + by_back, 'cave': by_start}), 'the same x and y in another map is another place')

    def test_a_cave_wider_than_its_level_allows_fails(self):
        self.assertIn('640 px at most', self.problems(cave=self.CAVE.replace('width="640"', 'width="700"') + self.BACK)[0])

    def test_flowers_and_look_alikes_are_counted_over_the_level(self):
        kinds = sorted(links.FLOWER_KINDS)
        five = [self.flowers(10 + i, kinds[i % 2], 40 * i) for i in range(5)]
        self.assertEqual([], self.problems({'one': ''.join(five[:4]), 'two': ''.join(five[:4])}))
        self.assertIn('9 flowers decor objects, at most 8 per level', self.problems({'one': ''.join(five[:4]), 'two': ''.join(five)})[0])
        still = self.flowers(30, sorted(links.decor_still_kinds())[0])
        self.assertEqual([], self.problems({'one': still, 'cave': still}))
        self.assertIn('3 static look-alike decor objects, at most 2 per level', self.problems({'one': still, 'two': still, 'cave': still})[0])

    def test_the_last_flower_of_a_room_and_the_first_of_the_next_differ(self):
        same, other = self.flowers(1, 'flowers'), self.flowers(2, 'flower-one', 100)
        self.assertIn('meet back to back', self.problems({'one': same, 'two': same})[0])
        self.assertEqual([], self.problems({'one': same, 'two': other + self.flowers(3, 'flowers')}))

    def test_no_flower_comes_in_a_room_before_the_first_harmless_fungus(self):
        fungus = '<object id="7" type="HoneyFungus" x="600" y="304" width="24" height="16"/>'
        self.assertEqual([], self.problems({'one': fungus, 'two': self.flowers(1, 'flowers', 100)}), 'met a room earlier')
        self.assertIn('come before the first harmless HoneyFungus', self.problems({'one': self.flowers(1, 'flowers', 900), 'two': fungus})[0])
        self.assertIn('come before the first harmless HoneyFungus', self.problems({'two': self.flowers(1, 'flowers', 900), 'cave': fungus})[0],
                      'a cave may be passed by, so its fungus comes last')

    def test_a_checkpoint_or_a_deadline_is_no_object_of_a_room(self):
        left = '<object id="9" type="{}" x="400" y="256" width="32" height="48"/>'
        self.assertIn("Checkpoint '' [9] at (400, 256) is no object of a room: the RoomExit of the list's last room ends the level", check(tmx(left.format('Checkpoint')))[0])
        self.assertIn("is no object of a room: the game kills 16 px under every room", check(tmx(left.format('Deadline')))[0])


class CaveStandingPlaceTest(unittest.TestCase):
    """#872, #1053: where a cave's way back grows the hero must be able to stand, as at an entrance and an exit (RoomChecks.standingPlaces)."""

    def test_a_fissure_under_the_return_portal_fails(self):
        fissure = '<object id="5" type="EmberFissure" x="%d" y="316" width="16" height="12"/>'
        floor = '<objectgroup name="Collisions"><object id="6" x="0" y="320" width="640" height="48"/>'

        def covered(x):
            return [e for e in check(decoy_level(side_spawn=fissure % x)[2].replace('<objectgroup name="Collisions">', floor)) if 'covers the room return portal' in e]
        self.assertEqual(1, len(covered(16)))
        self.assertEqual([], covered(300))


class CaveLinksTest(unittest.TestCase):
    """#873: only a side room can be a cave."""

    CAVE = '<properties><property name="cave" type="bool" value="true"/></properties>'

    def test_a_side_room_may_be_a_cave(self):
        side = '<object name="side" type="SideRoom" x="0" y="0" width="640" height="368"'
        cave = decoy_level()[2].replace(side + '/>', f'{side}>{self.CAVE}</object>')
        self.assertIn(self.CAVE, cave)
        self.assertEqual([], check(cave))

    def test_a_room_of_the_route_may_not(self):
        room = '<object name="after" type="Room" x="0" y="0" width="640" height="368"'
        errors = check(decoy_level()[1].replace(room + '/>', f'{room}>{self.CAVE}</object>'))
        self.assertTrue(any("only a SideRoom takes the property 'cave'" in e for e in errors), errors)


class HeroBodyTest(unittest.TestCase):
    PLAYER = ROOT / 'core/src/main/java/com/jlogicsoftware/kimeria/entity/player/Player.java'

    def test_the_body_mirrors_player_java(self):
        import re
        text = self.PLAYER.read_text(encoding='utf-8')
        box = float(re.search(r'BOX_SIZE = (\d+);', text).group(1))
        w, h = (float(v) for v in re.search(r'BODY_WIDTH = ([\d.]+)f?, BODY_HEIGHT = ([\d.]+)f?;', text).groups())
        self.assertEqual(((box - w) / 2, box - h, w, h), links.HERO_BODY)

    def test_the_entrance_is_the_body_in_the_start_box(self):
        root = links.ET.fromstring(
            '<map><objectgroup name="Rooms">'
            '<object id="1" name="r" type="Room" x="0" y="0" width="640" height="360"/>'
            '<object id="2" name="r" type="RoomStart" x="100" y="200" width="48" height="48"/>'
            '</objectgroup><objectgroup name="SpawnPoints"/></map>')
        thing = links.ET.fromstring('<object id="3" x="300" y="300" width="16" height="16"/>')
        places = links.standing_places(root, [], thing)
        self.assertEqual([('entrance', (117.0, 220.0, 14.0, 28.0))], places)
        x, y, w, h = places[0][1]
        self.assertEqual(248.0, y + h, 'the body stands on the box bottom, the floor line (world Y grows down)')


class WalkingMobProblemsTest(unittest.TestCase):
    """walking_mob_problems mirrors WalkingMob.problem (#977): the body x + 6 to x + 26, its feet 32 px under the object's y."""
    FLOOR = '<object x="752" y="304" width="128" height="64"/>'
    FAR = '<object x="928" y="304" width="64" height="64"/>'

    def problems(self, x, y=272, *solids):
        mob = ET.fromstring(f'<object type="RedMob" x="{x}" y="{y}" width="48" height="32"/>')
        return links.walking_mob_problems(mob, [ET.fromstring(s) for s in solids or (self.FLOOR, self.FAR)])

    def test_a_mob_over_a_pit_is_refused(self):
        self.assertEqual(['has no floor under its feet where it starts'], self.problems(880))   # the mob of forest-thicket, 886..906 over 880..928

    def test_a_mob_on_its_floor_or_half_over_an_edge_stands(self):
        for x in (848, 864, 873, 903):   # whole, half, its last pixel on the near floor, its first on the far one
            self.assertEqual([], self.problems(x), x)
        self.assertNotEqual([], self.problems(874))
        self.assertNotEqual([], self.problems(902))

    def test_the_floor_is_the_one_its_feet_are_on(self):
        self.assertNotEqual([], self.problems(800, 256), 'in the air over its floor')
        self.assertEqual([], self.problems(800, 272, '<object type="Platform" x="752" y="304" width="128" height="16"/>'))
        self.assertNotEqual([], self.problems(800, 272, '<object type="QuickSand" x="752" y="304" width="128" height="16"/>'))

    def test_a_solid_in_its_range_is_at_most_one_hop_high(self):
        """D336: the hero's centre is noticed from x 768 to 848; a wall past that cuts nothing."""
        def ranged(solid):
            mob = ET.fromstring('<object type="RedMob" x="800" y="272" width="48" height="32"><properties><property name="offNeg" value="2"/>'
                                '<property name="offPos" value="3"/></properties></object>')
            return links.walking_mob_problems(mob, [ET.fromstring(s) for s in (self.FLOOR, solid)])
        high = ['has a solid in its range that is higher than the 16 px it can hop']
        self.assertEqual([], ranged('<object x="840" y="288" width="16" height="16"/>'), 'one tile is hopped')
        self.assertEqual(high, ranged('<object x="840" y="272" width="16" height="32"/>'))
        self.assertEqual(high, ranged('<object type="Wall" x="752" y="0" width="17" height="304"/>'))
        self.assertEqual([], ranged('<object type="Wall" x="752" y="0" width="16" height="304"/>'), 'it ends where the range starts')
        self.assertEqual([], ranged('<object x="752" y="240" width="128" height="16"/>'), 'over its head')
        self.assertEqual([], ranged('<object type="Platform" x="840" y="272" width="16" height="16"/>'), 'a one-way platform stops nobody')

    def test_a_map_with_one_fails_the_whole_check(self):
        errors = check(f'<map><objectgroup name="Collisions">{self.FLOOR}</objectgroup><objectgroup name="SpawnPoints">'
                       '<object id="7" type="YellowMob" x="880" y="272" width="48" height="32"/></objectgroup></map>')
        self.assertTrue(any('YellowMob' in e and 'no floor under its feet' in e for e in errors))


class HedgehogProblemsTest(unittest.TestCase):
    """hedgehog_problems mirrors Hedgehog.problem (#950, D221): the same reasons, from the same Java constants."""
    ROOM = (0.0, 0.0, 640.0, 368.0)
    FLOOR = ET.fromstring('<object x="0" y="320" width="640" height="48"/>')

    def hedgehog(self, x=320, neg=3, pos=4):
        return ET.fromstring(f'<object type="Hedgehog" x="{x}" y="304" width="24" height="16"><properties>'
                             f'<property name="offNeg" value="{neg}"/><property name="offPos" value="{pos}"/></properties></object>')

    def problems(self, o, collisions=None, standing=()):
        return links.hedgehog_problems(o, collisions or [self.FLOOR], self.ROOM, list(standing))

    def test_a_hedgehog_on_whole_floor_passes(self):
        self.assertEqual([], self.problems(self.hedgehog()))

    def test_the_range_stays_in_the_room_on_whole_floor_clear_of_solids(self):
        self.assertIn('leaving the room', self.problems(self.hedgehog(x=620, neg=0, pos=4))[0])
        gap = [ET.fromstring('<object x="0" y="320" width="300" height="48"/>'), ET.fromstring('<object x="316" y="320" width="324" height="48"/>')]
        self.assertIn('without gaps', self.problems(self.hedgehog(), gap)[0])
        wall = ET.fromstring('<object x="340" y="288" width="16" height="32"/>')
        self.assertIn('solid', self.problems(self.hedgehog(), [self.FLOOR, wall])[0])
        self.assertIn('finite, non-negative', self.problems(self.hedgehog(neg=-1))[0])

    def test_a_standing_place_within_hearing_of_its_range_is_named_but_the_exit_is_not(self):
        # range body x 275..405 (x 320, 3 tiles left and 4 right, body 3 px in, 18 wide): hearing 160 px either side, 115..565
        near = ('entrance', (550.0, 292.0, 14.0, 28.0))
        self.assertIn('entrance', self.problems(self.hedgehog(), standing=[near])[0])
        self.assertIn('within hearing', self.problems(self.hedgehog(), standing=[('checkpoint [3]', (110.0, 100.0, 14.0, 28.0))])[0])  # at another height: hearing is horizontal here
        self.assertEqual([], self.problems(self.hedgehog(), standing=[('exit', near[1])]))
        self.assertEqual([], self.problems(self.hedgehog(), standing=[('entrance', (566.0, 292.0, 14.0, 28.0))]))
        self.assertEqual([], self.problems(self.hedgehog(), standing=[('entrance', (80.0, 292.0, 14.0, 28.0))]))   # right edge 94, short of 115

    def test_a_one_way_platform_is_floor_but_no_solid_and_quicksand_is_neither(self):
        platform = [ET.fromstring('<object type="Platform" x="0" y="320" width="640" height="16"/>')]
        self.assertEqual([], self.problems(self.hedgehog(), platform), 'RoomMap.floors counts a one-way platform as floor')
        sand = [ET.fromstring('<object type="QuickSand" x="0" y="320" width="640" height="48"/>')]
        self.assertIn('without gaps', self.problems(self.hedgehog(), sand)[0])
        shelf = ET.fromstring('<object type="Platform" x="330" y="296" width="32" height="16"/>')
        self.assertEqual([], self.problems(self.hedgehog(), [self.FLOOR, shelf]), 'a one-way platform over its body is no solid')

    def test_its_hearing_is_a_reach_of_the_flowers_gate(self):
        self.assertEqual(160.0, links.java_constant(links.ENEMY_JAVA / 'Hedgehog.java', 'HEAR_RANGE'))
        self.assertIn('Hedgehog', links.MONSTER_REACH)



class RisingWaterTest(unittest.TestCase):
    """The mirrors of the lodge's load checks (D355), on the shipped `swamp-fern-lodge` with one thing wrong at a time."""
    def problems(self, **props):
        root = ET.parse(links.ROOT / 'assets/tiles/swamp/swamp-fern-lodge.tmx').getroot()
        spawn, collisions = links.layers(root)['SpawnPoints'], links.layers(root)['Collisions']
        water = next(o for o in spawn if links.kind(o) == 'RisingWater')
        swarm = next(o for o in spawn if links.kind(o) == 'MosquitoSwarm')
        swarm.set('y', props.pop('y', swarm.get('y')))
        for name, value in props.items():
            for p in (swarm if name in ('isVertical', 'offNeg', 'offPos') else water).iter('property'):
                if p.get('name') == name:
                    p.set('value', value)
        room = links.thorn_room(root, water)
        places = (collisions, spawn, room, links.standing_places(root, spawn, swarm), links.view_height(), True)
        return links.rising_water_problems(root, water, spawn, collisions, room) + links.riding_swarm_problems(swarm, water, *places)

    def test_the_shipped_lodge_passes(self):
        self.assertEqual([], self.problems())

    def test_a_wrong_mark_bank_or_plug_fails(self):
        for props, said in (({'marks': '192,256,128'}, ''), ({'marks': '250,192'}, ''), ({'marks': '256,192,112'}, 'its last mark'), ({'bankEnd': '150'}, 'no dry bank'), ({'plugY': '340'}, 'plug')):
            errors = self.problems(**props)
            self.assertTrue(errors and said in ' '.join(errors), (props, errors))

    def test_a_swarm_that_flies_level_cannot_ride(self):
        self.assertIn('a swarm over rising water flies up and down', self.problems(isVertical='false'))

    def test_a_swarm_that_stays_in_the_way_fails(self):
        self.assertIn('leaves no way past', ' '.join(self.problems(y='200', offNeg='0.25', offPos='0.5')))

    def test_a_bough_in_a_low_roof_needs_a_zone_up_to_its_tip(self):
        root = ET.parse(links.ROOT / 'assets/tiles/swamp/swamp-fern-lodge.tmx').getroot()
        next(p for p in root.iter('property') if p.get('name') == 'zoneY' and p.get('value') == '72.0').set('value', '100.0')
        errors = links.check_falling_traps(root, links.layers(root))
        self.assertIn('a bough in a roof this low (96 px', ' '.join(errors))


if __name__ == '__main__':
    unittest.main()
