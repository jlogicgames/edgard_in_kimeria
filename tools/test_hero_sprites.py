#!/usr/bin/env python3
"""#706, D168: the hero sheets are Hero Knight 2 recoloured and rebuilt exactly, within the world-art contract."""
import re
import unittest
from PIL import Image

import hero_sprites as hero
from sprite_layouts import HERO_SHEETS, HERO_IMAGES, HERO_FRAME_WIDTH, HERO_FRAME_HEIGHT, WORLD_PALETTE_SIZE, OPAQUE_ALPHA

RGB_CHANNELS = 3  # a PNG palette entry is three bytes
PLAYER = hero.ROOT / 'core/src/main/java/com/jlogicsoftware/kimeria/entity/player/Player.java'


def java_pairs(name):
    """The int pairs of a Player constant `name = {{x, y}, ...}` or `name = {x, y}`."""
    source = PLAYER.read_text(encoding='utf-8')
    match = re.search(rf'\b{name} = (\{{(?:\{{[^}}]*}},?\s*)+}}|\{{[^}}]*}})', source)
    if not match:
        raise AssertionError(f'{name} not found in Player.java')
    return [[int(v) for v in pair.split(',')] for pair in re.findall(r'\{\s*(-?\d+\s*,\s*-?\d+)\s*}', match.group(1))]


class HeroSpritesTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.images, cls.grips = hero.sheet_images()

    def test_the_shipped_sheets_are_the_export_exactly(self):
        self.assertEqual(set(HERO_SHEETS), set(self.images))
        for name, master in self.images.items():
            with self.subTest(sheet=name):
                self.assertEqual(HERO_IMAGES[name], master.size)
                shipped = Image.open(hero.ROOT / f'assets/images/hero/hero-{name}.png')
                self.assertEqual('P', shipped.mode)
                self.assertLessEqual(len(shipped.getpalette()) // RGB_CHANNELS, WORLD_PALETTE_SIZE)
                self.assertEqual(master.tobytes(), shipped.convert('RGBA').tobytes(), 'run tools/hero_sprites.py')
                self.assertTrue(set(master.getchannel('A').tobytes()) <= {0, OPAQUE_ALPHA}, 'binary alpha')

    def test_one_world_palette(self):
        self.assertLessEqual(len(hero.palette(self.images)), WORLD_PALETTE_SIZE - 1)

    def test_every_layout_frame_is_drawn(self):
        for name, clips in HERO_SHEETS.items():
            for row, (clip, count) in enumerate(clips):
                for n in range(count):
                    with self.subTest(sheet=name, clip=clip, frame=n):
                        cell = self.images[name].crop((n * HERO_FRAME_WIDTH, row * HERO_FRAME_HEIGHT,
                                                       (n + 1) * HERO_FRAME_WIDTH, (row + 1) * HERO_FRAME_HEIGHT))
                        self.assertIsNotNone(cell.getbbox(), 'empty cell')

    def test_the_left_sheet_mirrors_the_right_one_about_the_body_axis(self):
        # Column c of an 80 px cell mirrors to 79 - c, so the axis between columns 39 and 40 (the hitbox centre) stays put.
        self.assertEqual(hero.mirrored(self.images['right']).tobytes(), self.images['left'].tobytes())

    def test_the_licence_ships_beside_the_sheets(self):
        self.assertEqual(hero.LICENCE.read_bytes(), (hero.TARGET / 'License.txt').read_bytes())
        self.assertIn('CC-0', hero.LICENCE.read_text(encoding='utf-8'))

    def test_player_holds_the_grips_and_wrists_the_export_records(self):
        built = {'CARRY_IDLE_GRIP': [g['grip'] for g in self.grips['carry_idle']],
                 'CARRY_RUN_GRIP': [g['grip'] for g in self.grips['carry_run']],
                 'CARRY_JUMP_GRIP': [self.grips['carry_jump'][0]['grip']],
                 'CARRY_FALL_GRIP': [self.grips['carry_fall'][0]['grip']],
                 'ATTACK_GRIP': [g['grip'] for g in self.grips['attack']],
                 'PULL_WRIST_RIGHT': [w['wrist'] for w in self.grips['pull']]}
        for name, pairs in built.items():
            with self.subTest(constant=name):
                self.assertEqual(pairs, java_pairs(name))
        for clip in ('carry_jump', 'carry_fall'):
            self.assertEqual(1, len({tuple(g['grip']) for g in self.grips[clip]}), f'{clip}: one grip for every frame')


if __name__ == '__main__':
    unittest.main()
