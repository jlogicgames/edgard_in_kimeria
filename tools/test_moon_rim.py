#!/usr/bin/env python3
"""The moon rim (D92, #430): what it recolours, what it leaves, and the exporter flags (all off until the night change)."""
import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import check_contrast as gate  # noqa: E402
import enemy_sprites as enemies  # noqa: E402
import forest_trap_sprites as traps  # noqa: E402
import hero_sprites as hero  # noqa: E402
import moon_rim  # noqa: E402
from sprite_layouts import ENEMY_SHEETS  # noqa: E402

INK = (0x0b, 0x08, 0x14, 255)
BONE = (0xef, 0xe6, 0xc4, 255)
RIM = moon_rim.RIM + (255,)
RGB = 3  # the colour channels of an RGBA pixel; the fourth is alpha
SIZE = 6  # a 6x6 cell holding a 4x4 ink square at (1, 1)
SQUARE_START = 1  # the square covers 1..4 in x and y
SQUARE_END = 5
TOP = 1  # the square's edge rows and columns
BOTTOM = 4
LEFT = 1
RIGHT = 4
PAIR = 2  # two frames side by side
MIDDLE = 2
BAND = 2  # half-width of the band across a frame border
NIGHT = (0x2c, 0x3f, 0x66, 255)  # D92's approved night colour
NIGHT_SIZE = 64
EXTRA = (0x12, 0x34, 0x56)  # a 16th opaque colour, for the refusal test
AT = 24  # where a trap frame is measured on the night patch
TRIED_SHEET = 'thorn-tuft'  # an active trap whose ink contour fails on the night (0.189, w6-430 rim notes)


def ink_square(colour=INK, cells=1):
    """A test fixture, not artwork: `cells` side-by-side 6x6 cells, each with a 4x4 square in `colour`."""
    image = Image.new('RGBA', (SIZE * cells, SIZE))
    for n in range(cells):
        image.paste(colour, (SQUARE_START + n * SIZE, SQUARE_START, SQUARE_END + n * SIZE, SQUARE_END))
    return image


def cell_of(name):
    _, _, (size, _) = traps.layout(name)
    return size


class RimTest(unittest.TestCase):
    def test_the_lit_sides_are_rimmed_and_the_underside_keeps_its_ink(self):
        out = moon_rim.rim(ink_square())
        self.assertEqual(out.getpixel((MIDDLE, TOP)), RIM, 'top edge')
        self.assertEqual(out.getpixel((LEFT, MIDDLE)), RIM, 'left edge')
        self.assertEqual(out.getpixel((RIGHT, MIDDLE)), RIM, 'right edge')
        self.assertEqual(out.getpixel((MIDDLE, MIDDLE)), INK, 'inside')
        self.assertEqual(out.getpixel((MIDDLE + 1, BOTTOM)), INK, 'the bottom edge faces the ground')
        self.assertEqual(out.getpixel((0, 0)), (0, 0, 0, 0), 'no pixel is added')

    def test_light_edges_are_left_alone(self):
        self.assertEqual(moon_rim.rim(ink_square(BONE)).tobytes(), ink_square(BONE).tobytes())

    def test_the_silhouette_never_changes(self):
        before, after = ink_square(), moon_rim.rim(ink_square())
        self.assertEqual(before.getchannel('A').tobytes(), after.getchannel('A').tobytes())

    def test_frames_in_a_strip_do_not_shield_each_other(self):
        strip = Image.new('RGBA', (SIZE * PAIR, SIZE))
        strip.paste(INK, (SIZE - BAND, TOP, SIZE + BAND, BOTTOM + 1))  # a band across the border between the two frames
        out = moon_rim.rim(strip, (SIZE, SIZE))
        self.assertEqual(out.getpixel((SIZE - 1, MIDDLE)), RIM, 'the right edge of frame 1 is a frame edge')
        self.assertEqual(out.getpixel((SIZE, MIDDLE)), RIM, 'the left edge of frame 2 is a frame edge')
        self.assertEqual(moon_rim.rim(strip).getpixel((SIZE - 1, MIDDLE)), INK, 'as one cell the band is solid there')

    def test_it_is_idempotent_so_a_hand_softened_rim_survives(self):
        once = moon_rim.rim(ink_square(cells=PAIR), (SIZE, SIZE))
        self.assertEqual(moon_rim.rim(once, (SIZE, SIZE)).tobytes(), once.tobytes())

    def test_a_mirrored_frame_gets_the_mirrored_rim(self):
        image = ink_square()
        image.paste(INK, (SQUARE_END, MIDDLE, SQUARE_END + 1, MIDDLE + 1))  # an asymmetric bump on the right
        flipped = image.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
        self.assertEqual(moon_rim.rim(flipped).tobytes(), moon_rim.rim(image).transpose(Image.Transpose.FLIP_LEFT_RIGHT).tobytes())

    def test_kept_pixels_are_never_repainted(self):
        out = moon_rim.rim(ink_square(), keep={(MIDDLE, TOP)})
        self.assertEqual(out.getpixel((MIDDLE, TOP)), INK)
        self.assertEqual(out.getpixel((MIDDLE + 1, TOP)), RIM)

    def test_a_sheet_must_be_whole_cells(self):
        with self.assertRaises(ValueError):
            moon_rim.rim(ink_square(), (SIZE - 1, SIZE))

    def test_the_cli_writes_the_rimmed_sheet(self):
        with tempfile.TemporaryDirectory() as folder:
            source, target = Path(folder) / 'in.png', Path(folder) / 'out.png'
            ink_square(cells=PAIR).save(source)
            self.assertEqual(moon_rim.main([str(source), '--cell', str(SIZE), str(SIZE), '--out', str(target)]), 0)
            self.assertEqual(Image.open(target).convert('RGBA').tobytes(), moon_rim.rim(ink_square(cells=PAIR), (SIZE, SIZE)).tobytes())
            self.assertEqual(Image.open(source).convert('RGBA').tobytes(), ink_square(cells=PAIR).tobytes(), 'source untouched')

    def test_the_cli_pads_a_sheet_with_a_partial_last_row(self):
        with tempfile.TemporaryDirectory() as folder:
            source = Path(folder) / 'in.png'
            ink_square(cells=PAIR).crop((0, 0, SIZE * PAIR, SIZE - 1)).save(source)  # the last row of cells is cut short
            self.assertEqual(moon_rim.main([str(source), '--cell', str(SIZE), str(SIZE), '--pad']), 0)
            out = Image.open(source).convert('RGBA')
            self.assertEqual(out.size, (SIZE * PAIR, SIZE - 1), 'the sheet keeps its size')
            self.assertEqual(out.getpixel((MIDDLE, TOP)), RIM)

    def test_the_rim_lifts_a_failing_trap_over_the_floor_on_the_night(self):
        frame_size = cell_of(TRIED_SHEET)
        with mock.patch.object(traps, 'RIM_SHEETS', frozenset()):
            sheet, _ = traps.sheet_image(TRIED_SHEET)
        frame = sheet.crop((0, 0) + frame_size)
        night = Image.new('RGBA', (NIGHT_SIZE, NIGHT_SIZE), NIGHT)
        before = gate.measure(frame, night, AT, AT)[0]
        after = gate.measure(moon_rim.rim(frame), night, AT, AT)[0]
        self.assertLess(before, gate.ACTIVE_OUTLINE_MIN)
        self.assertGreaterEqual(after, gate.ACTIVE_OUTLINE_MIN)


class ExporterFlagTest(unittest.TestCase):
    def test_the_night_change_rims_every_hero_sheet_and_only_known_trap_sheets(self):
        # Known sheets: the traps and the Forest monsters (#327), whose layouts the exporter names `monster:<name>`, and the
        # sheets with a rim style of their own (the fairy, #236).
        known = set(traps.FOREST_TRAP_SHEETS) | {traps.MONSTER_PREFIX + n for n in traps.MONSTER_SHEETS} | set(traps.RIM_STYLE)
        self.assertTrue(traps.RIM_SHEETS <= known, traps.RIM_SHEETS - known)
        self.assertIn(TRIED_SHEET, traps.RIM_SHEETS)

    def test_a_flagged_trap_sheet_is_rimmed_with_one_more_colour(self):
        with mock.patch.object(traps, 'RIM_SHEETS', frozenset()):
            plain, colours = traps.sheet_image(TRIED_SHEET)
        with mock.patch.object(traps, 'RIM_SHEETS', frozenset({TRIED_SHEET})):
            rimmed, rimmed_colours = traps.sheet_image(TRIED_SHEET)
        self.assertEqual(rimmed.tobytes(), moon_rim.rim(plain, cell_of(TRIED_SHEET)).tobytes())
        self.assertEqual(rimmed_colours, colours + 1)

    def test_the_fairy_is_lit_from_above_in_her_own_white_and_keeps_her_palette(self):
        for name in ('fairy:body', 'fairy:glint'):
            with mock.patch.object(traps, 'RIM_SHEETS', frozenset()):
                plain, _ = traps.sheet_image(name)
            rimmed, _ = traps.sheet_image(name)
            colour, sides = traps.RIM_STYLE[name]
            self.assertEqual(sides, moon_rim.UP_SIDE)
            self.assertNotEqual(rimmed.tobytes(), plain.tobytes(), name)
            palette = {p[:RGB] for p in plain.get_flattened_data() if p[RGB]}
            self.assertIn(colour, palette, f'{name}: the rim is a colour she already has')
            self.assertEqual({p[:RGB] for p in rimmed.get_flattened_data() if p[RGB]}, palette, name)

    def test_up_only_sides_leave_the_side_contour_in_ink(self):
        out = moon_rim.rim(ink_square(), sides=moon_rim.UP_SIDE)
        self.assertEqual(out.getpixel((MIDDLE, TOP)), RIM)
        self.assertEqual(out.getpixel((LEFT, MIDDLE)), INK)
        self.assertEqual(out.getpixel((RIGHT, MIDDLE)), INK)

    def test_every_monster_sheet_is_rimmed_from_above_only(self):
        # D176: monsters and their bodies take the exporter's rim on edges facing up, never on their sides or underneath.
        monsters = sorted(n for n in traps.RIM_SHEETS if n.startswith(traps.MONSTER_PREFIX))
        self.assertTrue(monsters)
        cases = [(n, lambda n=n: traps.sheet_image(n)[0], cell_of(n)) for n in monsters]
        cases += [(n, lambda n=n: enemies.sheet_image(n), ENEMY_SHEETS[n][1]) for n in ENEMY_SHEETS]
        for name, export, (_, height) in cases:
            with self.subTest(sheet=name):
                with mock.patch.object(moon_rim, 'rim', lambda image, *args, **kwargs: image):
                    plain = export().load()
                sheet = export()
                px = sheet.load()
                rimmed = [(x, y) for y in range(sheet.height) for x in range(sheet.width) if px[x, y] != plain[x, y]]
                self.assertTrue(rimmed, 'no moon rim')
                for x, y in rimmed:
                    self.assertTrue(y % height == 0 or plain[x, y - 1][moon_rim.ALPHA] == 0, f'rim at {x},{y} under a pixel')

    def test_every_hero_sheet_is_rimmed_from_above_only(self):
        # D168: the hero's rim (hero_knight_recolour.finish) lights edges facing up: every rim pixel has nothing above it.
        images, _ = hero.sheet_images()
        for name, sheet in images.items():
            with self.subTest(sheet=name):
                px = sheet.load()
                rim = [(x, y) for y in range(sheet.height) for x in range(sheet.width) if px[x, y][:moon_rim.ALPHA] == moon_rim.RIM and px[x, y][moon_rim.ALPHA]]
                self.assertTrue(rim, 'no moon rim')
                for x, y in rim:
                    self.assertTrue(y % hero.HERO_FRAME_HEIGHT == 0 or px[x, y - 1][moon_rim.ALPHA] == 0, f'rim at {x},{y} under a pixel')

    def test_the_hero_palette_refuses_a_sixteenth_colour(self):
        images, _ = hero.sheet_images()
        hero.palette(images)
        crowded = dict(images)
        crowded['extra'] = Image.new('RGBA', (1, 1), EXTRA + (hero.OPAQUE_ALPHA,))
        with self.assertRaises(ValueError):
            hero.palette(crowded)


if __name__ == '__main__':
    unittest.main()
