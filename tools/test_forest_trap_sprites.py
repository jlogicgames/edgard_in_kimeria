#!/usr/bin/env python3
import tempfile
import unittest
from pathlib import Path
from PIL import Image

import forest_trap_sprites as traps
from check_contrast import java_int
from sprite_layouts import FOREST_TRAP_SHEETS, DECOR_SHEETS, PICKUP_SHEETS, FAIRY_SHEETS, MONSTER_SHEETS, WORLD_IMAGES, WORLD_PALETTE_SIZE, OPAQUE_ALPHA

BBOX_BOTTOM = 3  # (left, top, right, bottom)
HONEY_FUNGUS_FRAMES = 6
MAX_SILHOUETTE_DIFFERENCE_PX = 12
VINE_SIZE = (8, 40)
FLOWERS_SIZE = (24, 16)  # decor-flowers (#833): the honey fungus's 24x16 footprint, four frames
FLOWER_VARIANTS = {'flower-one': (12, 16), 'flower-tall': (12, 24), 'flower-two': (16, 16)}  # #840: one, one tall, two
LOOKALIKE_SIZE = (24, 16)  # decor-lookalike: the same 24x16 tuft footprint as the active pair
DULL_SPREAD = 0x30  # largest channel spread (max - min) of a look-alike colour: pale grey-lilac or bone, never saturated
VINE_STEM_COLUMNS = (3, 4)  # the olive stem of decor-vine.grid, under the ceiling
CROWN_SIZES = {'crown-droop': (208, 160), 'crown-broad': (224, 128), 'crown-round': (160, 144),  # #635 (D162)
               'crown-droop-fine': (208, 160), 'crown-broad-fine': (224, 128), 'crown-round-fine': (160, 144)}
CROWN_BARK = (-11, 12)  # the trunk's 23 px bark (its object x - 3 to x + 19), around the crown frame's middle column
CROWN_CAP_ROWS = (16, 21)  # the trunk's top (room y 16) and its rounded cap rows 1-4, in crown rows (the crown hangs from y 0)
BRANCH_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/entity/objects/FallingBranch.java'
BASE_COLOURS = ('102030', '405060')  # a typed grid of two colours, for the `base` line
RETYPED_COLOUR = '010203'
BUNCH_TOP = 12  # trap-branch: the rows under the limb where only the cue's leaf bunch hangs in the two rest frames


class ForestTrapSpritesTest(unittest.TestCase):
    def test_a_grid_on_a_base_keeps_its_drawing_and_retypes_its_colours(self):
        with tempfile.TemporaryDirectory() as folder:
            whole, recoloured, broken = (Path(folder) / f'{name}.grid' for name in ('whole', 'recoloured', 'broken'))
            first, second = BASE_COLOURS
            whole.write_text(f'size 2 1\ncolor a {first}\ncolor b {second}\nframe one\nab\n', encoding='utf-8')
            recoloured.write_text(f'# its own line first\nbase whole\ncolor b {RETYPED_COLOUR}\n', encoding='utf-8')
            size, colours, frames = traps.parse(recoloured)
            self.assertEqual((size, frames), (traps.parse(whole)[0], traps.parse(whole)[-1]))
            self.assertEqual((colours['a'], colours['b']), (tuple(bytes.fromhex(first)), tuple(bytes.fromhex(RETYPED_COLOUR))))
            broken.write_text('base whole\nabc\n', encoding='utf-8')
            with self.assertRaisesRegex(ValueError, r'broken\.grid:2: unexpected line'):  # the line of its own file, not of the expanded text
                traps.parse(broken)

    def test_every_layout_has_a_grid_and_export_of_the_declared_size(self):
        for name, (size, frames) in FOREST_TRAP_SHEETS.items():
            with self.subTest(sheet=name):
                master, colors = traps.sheet_image(name)
                self.assertEqual((size[0] * len(frames), size[1]), master.size)
                self.assertLessEqual(colors, WORLD_PALETTE_SIZE - 1)
                self.assertEqual(WORLD_IMAGES[f'trap-{name}'], master.size)
                shipped = Image.open(traps.ROOT / f'assets/images/objects/trap-{name}.png')
                self.assertEqual(master.tobytes(), shipped.convert('RGBA').tobytes(),
                    'shipped export differs from the grid; run tools/export_object_sprites.py')

    def test_the_pickup_cue_sheets_match_their_layout_and_shipped_exports(self):
        # #345: the glow and sparkle every Collectable draws; the glow is a halo (no ink), the sparkle a light glint.
        for name, (size, frames) in PICKUP_SHEETS.items():
            master, colors = traps.sheet_image(f'pickup:{name}')
            self.assertEqual(WORLD_IMAGES[f'pickup-{name}'], master.size)
            self.assertEqual((size[0] * len(frames), size[1]), master.size)
            self.assertLessEqual(colors, WORLD_PALETTE_SIZE - 1)
            shipped = Image.open(traps.ROOT / f'assets/images/objects/pickup-{name}.png')
            self.assertEqual(master.tobytes(), shipped.convert('RGBA').tobytes(), f'run tools/forest_trap_sprites.py pickup:{name}')
            self.assertTrue(set(master.getchannel('A').tobytes()) <= {0, OPAQUE_ALPHA})

    def test_the_fairy_sheets_match_their_layout_and_shipped_exports(self):
        # #338 (D82): the fairy, her glow (target glow and her own light) and the dust glints.
        for name, (size, frames) in FAIRY_SHEETS.items():
            with self.subTest(sheet=name):
                master, colors = traps.sheet_image(f'fairy:{name}')
                self.assertEqual(WORLD_IMAGES[f'fairy-{name}'], master.size)
                self.assertEqual((size[0] * len(frames), size[1]), master.size)
                self.assertLessEqual(colors, WORLD_PALETTE_SIZE - 1)
                shipped = Image.open(traps.ROOT / f'assets/images/objects/fairy-{name}.png')
                self.assertEqual(master.tobytes(), shipped.convert('RGBA').tobytes(), f'run tools/forest_trap_sprites.py fairy:{name}')
                self.assertTrue(set(master.getchannel('A').tobytes()) <= {0, OPAQUE_ALPHA})

    def test_the_monster_sheets_match_their_layout_and_shipped_exports(self):
        # #327 (D100): the beetle's ten frames, exported with the moon rim, 16 palette entries at most.
        for name, (size, frames) in MONSTER_SHEETS.items():
            with self.subTest(sheet=name):
                master, colors = traps.sheet_image(f'monster:{name}')
                self.assertEqual(WORLD_IMAGES[f'monster-{name}'], master.size)
                self.assertEqual((size[0] * len(frames), size[1]), master.size)
                self.assertLessEqual(colors, WORLD_PALETTE_SIZE - 1)
                shipped = Image.open(traps.ROOT / f'assets/images/objects/monster-{name}.png')
                self.assertEqual(master.tobytes(), shipped.convert('RGBA').tobytes(), f'run tools/forest_trap_sprites.py monster:{name}')
                self.assertTrue(set(master.getchannel('A').tobytes()) <= {0, OPAQUE_ALPHA})

    def test_the_fairy_point_frames_are_the_flipped_left_copies(self):
        master, _ = traps.sheet_image('fairy:body')
        (width, height), names = FAIRY_SHEETS['body']
        frame = lambda name: master.crop((names.index(name) * width, 0, names.index(name) * width + width, height))
        for name in ('point1', 'point2', 'point3'):
            right, left = frame(name), frame(f'{name}-left')
            self.assertEqual(right.transpose(Image.Transpose.FLIP_LEFT_RIGHT).tobytes(), left.tobytes())

    def test_the_decor_bush_matches_its_layout_and_shipped_export(self):
        size, frames = DECOR_SHEETS['bush']
        master, colors = traps.sheet_image('decor:bush')
        self.assertEqual((size[0] * len(frames), size[1]), master.size)
        self.assertEqual(WORLD_IMAGES['decor-bush'], master.size)
        self.assertLessEqual(colors, WORLD_PALETTE_SIZE - 1)
        shipped = Image.open(traps.ROOT / 'assets/images/objects/decor-bush.png')
        self.assertEqual(master.tobytes(), shipped.convert('RGBA').tobytes(), 'run tools/forest_trap_sprites.py decor:bush')
        for index in range(len(frames)):
            cell = master.crop((index * size[0], 0, (index + 1) * size[0], size[1]))
            self.assertEqual(size[1], cell.getchannel('A').getbbox()[BBOX_BOTTOM], 'the bush must rest on its bottom row')
            self.assertTrue(set(cell.getchannel('A').tobytes()) <= {0, OPAQUE_ALPHA})

    def test_the_decor_flowers_match_their_layout_and_shipped_export(self):
        size, frames = DECOR_SHEETS['flowers']
        self.assertEqual((FLOWERS_SIZE, ('idle', 'brush1', 'brush2', 'settle')), (size, frames))
        master, colors = traps.sheet_image('decor:flowers')
        self.assertEqual((size[0] * len(frames), size[1]), master.size)
        self.assertEqual(WORLD_IMAGES['decor-flowers'], master.size)
        self.assertLessEqual(colors, WORLD_PALETTE_SIZE - 1)
        shipped = Image.open(traps.ROOT / 'assets/images/objects/decor-flowers.png')
        self.assertEqual(master.tobytes(), shipped.convert('RGBA').tobytes(), 'run tools/forest_trap_sprites.py decor:flowers')
        for index in range(len(frames)):
            cell = master.crop((index * size[0], 0, (index + 1) * size[0], size[1]))
            self.assertEqual(size[1], cell.getchannel('A').getbbox()[BBOX_BOTTOM], 'the flowers must rest on their bottom row')
            self.assertTrue(set(cell.getchannel('A').tobytes()) <= {0, OPAQUE_ALPHA})

    def test_the_decor_flower_variants_match_their_layout_and_shipped_export(self):
        for name, expected in FLOWER_VARIANTS.items():
            with self.subTest(name):
                size, frames = DECOR_SHEETS[name]
                self.assertEqual((expected, ('idle', 'brush1', 'brush2', 'settle')), (size, frames))
                master, colors = traps.sheet_image(f'decor:{name}')
                self.assertEqual((size[0] * len(frames), size[1]), master.size)
                self.assertEqual(WORLD_IMAGES[f'decor-{name}'], master.size)
                self.assertLessEqual(colors, WORLD_PALETTE_SIZE - 1)
                shipped = Image.open(traps.ROOT / f'assets/images/objects/decor-{name}.png')
                self.assertEqual(master.tobytes(), shipped.convert('RGBA').tobytes(), f'run tools/forest_trap_sprites.py decor:{name}')
                for index in range(len(frames)):
                    cell = master.crop((index * size[0], 0, (index + 1) * size[0], size[1]))
                    self.assertEqual(size[1], cell.getchannel('A').getbbox()[BBOX_BOTTOM], f'{name} must rest on its bottom row')
                    self.assertTrue(set(cell.getchannel('A').tobytes()) <= {0, OPAQUE_ALPHA})

    def test_the_decor_vine_matches_its_layout_hangs_from_the_top_and_keeps_to_the_palette(self):
        size, frames = DECOR_SHEETS['vine']
        self.assertEqual((VINE_SIZE, ('hang',)), (size, frames))
        master, colors = traps.sheet_image('decor:vine')
        self.assertEqual(WORLD_IMAGES['decor-vine'], master.size)
        self.assertLessEqual(colors, WORLD_PALETTE_SIZE - 1)
        shipped = Image.open(traps.ROOT / 'assets/images/objects/decor-vine.png')
        self.assertEqual(master.tobytes(), shipped.convert('RGBA').tobytes(), 'run tools/forest_trap_sprites.py decor:vine')
        alpha = master.getchannel('A')
        self.assertEqual(0, alpha.getbbox()[1], 'the vine is anchored at its top row (world Y grows downward)')
        self.assertEqual(size[1], alpha.getbbox()[BBOX_BOTTOM], 'and hangs the full 40 px')
        self.assertTrue(set(alpha.tobytes()) <= {0, OPAQUE_ALPHA})
        top = master.crop((0, 0, size[0], 1))
        self.assertTrue(all(top.getchannel('A').getpixel((x, 0)) == OPAQUE_ALPHA for x in VINE_STEM_COLUMNS), 'the stem touches the ceiling')

    def test_each_decor_crown_is_one_frame_hung_from_its_top_row_over_its_trunk_cap(self):
        for name, size in CROWN_SIZES.items():
            with self.subTest(name):
                self.assertEqual((size, (name,)), DECOR_SHEETS[name])
                master, colors = traps.sheet_image(f'decor:{name}')
                self.assertEqual(WORLD_IMAGES[f'decor-{name}'], master.size)
                self.assertLessEqual(colors, WORLD_PALETTE_SIZE - 1)
                shipped = Image.open(traps.ROOT / f'assets/images/objects/decor-{name}.png')
                self.assertEqual(master.tobytes(), shipped.convert('RGBA').tobytes(), f'run tools/forest_trap_sprites.py decor:{name}')
                alpha = master.getchannel('A')
                self.assertEqual(0, alpha.getbbox()[1], 'hung from its top row (world Y grows downward)')
                self.assertTrue(set(alpha.tobytes()) <= {0, OPAQUE_ALPHA})
                middle = size[0] // 2
                for x in range(middle + CROWN_BARK[0], middle + CROWN_BARK[1]):  # the trunk's cap must be covered
                    self.assertTrue(all(alpha.getpixel((x, y)) == OPAQUE_ALPHA for y in range(*CROWN_CAP_ROWS)), f'column {x}')

    def test_the_second_trunk_matches_the_trunk_frame(self):
        self.assertEqual(DECOR_SHEETS['trunk'][0], DECOR_SHEETS['trunk-knot'][0])  # #635: the same 28x288 frame and bark columns
        master, _ = traps.sheet_image('decor:trunk-knot')
        shipped = Image.open(traps.ROOT / 'assets/images/objects/decor-trunk-knot.png')
        self.assertEqual(master.tobytes(), shipped.convert('RGBA').tobytes(), 'run tools/forest_trap_sprites.py decor:trunk-knot')

    def test_the_static_lookalike_is_one_pale_frame_resting_on_the_floor(self):
        size, frames = DECOR_SHEETS['lookalike']
        self.assertEqual((LOOKALIKE_SIZE, ('static',)), (size, frames), 'one frame: a static look-alike has no animation at all (#299)')
        master, colors = traps.sheet_image('decor:lookalike')
        self.assertEqual(WORLD_IMAGES['decor-lookalike'], master.size)
        self.assertLessEqual(colors, WORLD_PALETTE_SIZE - 1)
        shipped = Image.open(traps.ROOT / 'assets/images/objects/decor-lookalike.png')
        self.assertEqual(master.tobytes(), shipped.convert('RGBA').tobytes(), 'run tools/forest_trap_sprites.py decor:lookalike')
        alpha = master.getchannel('A')
        self.assertEqual(size[1], alpha.getbbox()[BBOX_BOTTOM], 'the tuft rests on its bottom row (world Y grows downward)')
        self.assertTrue(set(alpha.tobytes()) <= {0, OPAQUE_ALPHA})
        for red, green, blue, a in set(master.getdata()):
            if a == OPAQUE_ALPHA:
                self.assertLessEqual(max(red, green, blue) - min(red, green, blue), DULL_SPREAD,
                                     'pale and dull only: no golden glow, no honey brown, no lime (those mark the active mushrooms)')

    def test_the_falling_branchs_cue_is_on_the_stub_that_stays_and_not_on_the_piece_that_falls(self):
        # #556: FallingBranch leaves the leftmost STUB_WIDTH columns of the resting frame on the trunk.
        _, _, frames = traps.parse(traps.GRID_DIR / 'branch.grid')
        rows = dict(frames)
        stub = java_int(BRANCH_JAVA, 'STUB_WIDTH')
        for name in ('resting', 'rustle'):
            with self.subTest(frame=name):
                self.assertTrue(any('h' in row[:stub] for row in rows[name]), 'the pale split is on the trunk side')
                bunch = [x for row in rows[name][BUNCH_TOP:] for x, char in enumerate(row) if char != '.']
                self.assertTrue(bunch, 'leaves hang under the joint')
                self.assertLess(max(bunch), stub, 'the whole bunch stays with the stub')
        self.assertFalse(any('h' in row for row in rows['falling']), 'no pale break falls with the branch')

    def test_every_frame_has_artwork_and_binary_alpha(self):
        for name, (size, frames) in FOREST_TRAP_SHEETS.items():
            master, _ = traps.sheet_image(name)
            for index, frame in enumerate(frames):
                with self.subTest(sheet=name, frame=frame):
                    cell = master.crop((index * size[0], 0, (index + 1) * size[0], size[1]))
                    alpha = cell.getchannel('A')
                    self.assertIsNotNone(alpha.getbbox(), 'empty frame')
                    self.assertTrue(set(alpha.tobytes()) <= {0, OPAQUE_ALPHA})

    def test_every_blast_frame_rests_on_its_bottom_row(self):
        # #255: the blast is drawn standing on the stump's base, so the lowest opaque row is the frame's last row.
        size, frames = FOREST_TRAP_SHEETS['blast']
        master, _ = traps.sheet_image('blast')
        for index, frame in enumerate(frames):
            with self.subTest(frame=frame):
                cell = master.crop((index * size[0], 0, (index + 1) * size[0], size[1]))
                self.assertEqual(size[1], cell.getchannel('A').getbbox()[BBOX_BOTTOM], 'blast sinks or floats above its base')

    def test_the_two_honey_fungi_are_twins_in_size_and_silhouette_but_not_in_colour(self):
        # #295: the pair must differ only slightly; each frame stands on the floor line and keeps to a 24x16 cell.
        size, _ = FOREST_TRAP_SHEETS['honey-fungus']
        self.assertEqual(size, FOREST_TRAP_SHEETS['false-honey-fungus'][0])
        honey, _ = traps.sheet_image('honey-fungus')
        false, _ = traps.sheet_image('false-honey-fungus')
        differing = sum(a != b for a, b in zip(honey.getdata(), false.getdata()))
        self.assertGreater(differing, 0)
        for index in range(HONEY_FUNGUS_FRAMES):
            cell = (index * size[0], 0, (index + 1) * size[0], size[1])
            alpha_honey, alpha_false = honey.crop(cell).getchannel('A'), false.crop(cell).getchannel('A')
            self.assertEqual(size[1], alpha_honey.getbbox()[BBOX_BOTTOM], 'honey fungus floats above the floor')
            self.assertEqual(size[1], alpha_false.getbbox()[BBOX_BOTTOM], 'false honey fungus floats above the floor')
            changed = sum(a != b for a, b in zip(alpha_honey.getdata(), alpha_false.getdata()))
            self.assertLessEqual(changed, MAX_SILHOUETTE_DIFFERENCE_PX, f'frame {index}: the silhouettes differ by more than a few pixels')


if __name__ == '__main__':
    unittest.main()
