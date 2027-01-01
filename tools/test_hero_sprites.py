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
                 'DROWN_GRIP': [g['grip'] for g in self.grips['drown']],
                 'PULL_WRIST_RIGHT': [w['wrist'] for w in self.grips['pull']]}
        for name, pairs in built.items():
            with self.subTest(constant=name):
                self.assertEqual(pairs, java_pairs(name))
        for clip in ('carry_jump', 'carry_fall'):
            self.assertEqual(1, len({tuple(g['grip']) for g in self.grips[clip]}), f'{clip}: one grip for every frame')


FAIRY = hero.ROOT / 'core/src/main/java/com/jlogicsoftware/kimeria/ui/FairyGuide.java'
FAIRY_SHEET = hero.ROOT / 'assets/images/objects/fairy-body.png'
FAIRY_FRAME = 16            # FairyGuide.FRAME
FAIRY_IDLE_FRAMES = 4       # FairyGuide.IDLE_FRAMES, from the sheet's first column
FAIRY_CLEAR = 2             # px of night between her and him in every row (D168)
BOX_TOP = 16                # the box's top in frame rows: the frame is drawn 16 px above it
# The rows the fairy idles beside: idle, run, jump, fall and their carry clips, facing right (the left sheet is the mirror).
FAIRY_ROWS = ('idle', 'run', 'jump', 'fall', 'carry_idle', 'carry_run', 'carry_jump', 'carry_fall')


def java_float(path, name):
    match = re.search(rf'\b{name} = (-?[\d.]+)f?', path.read_text(encoding='utf-8'))
    if not match:
        raise AssertionError(f'{name} not found in {path.name}')
    return float(match.group(1))


def opaque(image):
    px = image.load()
    return {(x, y) for x in range(image.width) for y in range(image.height) if px[x, y][hero.ALPHA]}


class FairyClearanceTest(unittest.TestCase):
    def test_the_idle_fairy_stays_clear_of_the_hero(self):
        """D168: at IDLE_SIDE from his centre, IDLE_DROP under his box top, with her bob, every idle frame of hers keeps
        FAIRY_CLEAR px of night to every pose she idles beside (24 touched the fall frame, 14 to 22 overlapped him)."""
        side, drop, bob = (java_float(FAIRY, n) for n in ('IDLE_SIDE', 'IDLE_DROP', 'BOB'))
        sheet = Image.open(FAIRY_SHEET).convert('RGBA')
        fairies = [opaque(sheet.crop((n * FAIRY_FRAME, 0, (n + 1) * FAIRY_FRAME, FAIRY_FRAME))) for n in range(FAIRY_IDLE_FRAMES)]
        right = Image.open(hero.ROOT / 'assets/images/hero/hero-right.png').convert('RGBA')
        rows = {clip: (row, count) for row, (clip, count) in enumerate(HERO_SHEETS['right'])}
        worst = None
        for clip in FAIRY_ROWS:
            row, count = rows[clip]
            for n in range(count):
                figure = opaque(right.crop((n * HERO_FRAME_WIDTH, row * HERO_FRAME_HEIGHT,
                                            (n + 1) * HERO_FRAME_WIDTH, (row + 1) * HERO_FRAME_HEIGHT)))
                columns = {}
                for x, y in figure:
                    columns.setdefault(y, []).append(x)
                for lift in (-bob, 0, bob):
                    left = round(HERO_FRAME_WIDTH / 2 - side - FAIRY_FRAME / 2)
                    top = round(BOX_TOP + drop + lift - FAIRY_FRAME / 2)
                    for fairy in fairies:
                        for fx, fy in fairy:
                            x, y = fx + left, fy + top
                            gap = min((abs(hx - x) - 1 for hx in columns.get(y, ())), default=None)
                            if gap is not None and (worst is None or gap < worst[0]):
                                worst = (gap, clip, n)
        self.assertIsNotNone(worst)
        gap, clip, frame = worst
        self.assertGreaterEqual(gap, FAIRY_CLEAR, f'the fairy comes within {gap} px of {clip} frame {frame}')

    def test_the_hit_grip_is_the_drawn_back_fist(self):
        (x, y), = java_pairs('HIT_GRIP')
        right = Image.open(hero.ROOT / 'assets/images/hero/hero-right.png').convert('RGBA')
        row = [clip for clip, _ in HERO_SHEETS['right']].index('hit')
        for n in range(dict(HERO_SHEETS['right'])['hit']):
            pixel = right.getpixel((n * HERO_FRAME_WIDTH + x, row * HERO_FRAME_HEIGHT + y))
            self.assertEqual(OPAQUE_ALPHA, pixel[hero.ALPHA], f'hit {n}')

    def test_the_drowned_hero_is_wholly_under_the_water(self):
        """The reaching hand is the last of him: at Drowning.GONE_DEPTH it is under the surface too."""
        depth = int(re.search(r'GONE_DEPTH = (\d+)', (PLAYER.parent / 'Drowning.java').read_text(encoding='utf-8')).group(1))
        right = Image.open(hero.ROOT / 'assets/images/hero/hero-right.png').convert('RGBA')
        rows = [clip for clip, _ in HERO_SHEETS['right']]
        reach = 1
        top = rows.index('drown') * HERO_FRAME_HEIGHT
        _, hand, _, _ = right.crop((reach * HERO_FRAME_WIDTH, top, (reach + 1) * HERO_FRAME_WIDTH, top + HERO_FRAME_HEIGHT)).getbbox()
        self.assertLessEqual(HERO_FRAME_HEIGHT - hand, depth, 'the feet stand on the last row')


if __name__ == '__main__':
    unittest.main()
