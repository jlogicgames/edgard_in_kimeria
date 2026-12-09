"""The closed book (#921, #903, D217): the shipped cover is the composed grids pixel for pixel, opaque and indexed, with the
arms at a whole-number scale where `ui.BookCover` and the loading bar expect them, and the double frame inside the leather."""
import sys
import unittest
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import book_cover  # noqa: E402
import forest_trap_sprites as grids  # noqa: E402
import loading_shield as shield  # noqa: E402
from sprite_layouts import (BOOK_COVER_AT, BOOK_COVER_FRAME_INSET, BOOK_COVER_SHIELD_AT, BOOK_COVER_SHIELD_SCALE,  # noqa: E402
                            BOOK_COVER_SIZE, BOOK_INK_FRAME_SIZE, BOOK_INK_LINE_SIZE, HUD_PALETTE_SIZE, INTRO_BOOK_SCREEN, LOADING_SHIELD_SIZE)

RGB = 3  # palette bytes per entry
INNER_STEP = 2  # the inner line lies two pixels inside the outer one
INK_FRAME_PARTS = 3  # corner, side, corner
OPACITY = -1  # index of the alpha channel of an RGBA pixel


class BookCoverTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.shipped = Image.open(book_cover.TARGET)

    def test_the_shipped_png_is_the_composed_grids_opaque_and_indexed(self):
        self.assertEqual('P', self.shipped.mode)
        self.assertEqual(BOOK_COVER_SIZE, self.shipped.size)
        self.assertNotIn('transparency', self.shipped.info)
        self.assertLessEqual(len(self.shipped.getpalette()) // RGB, HUD_PALETTE_SIZE)
        self.assertEqual(book_cover.cover().convert('RGB').tobytes(), self.shipped.convert('RGB').tobytes())

    def test_the_ink_line_is_its_grid(self):
        shipped = Image.open(book_cover.LINE_TARGET)
        self.assertEqual(BOOK_INK_LINE_SIZE, shipped.size)
        self.assertEqual(book_cover.ink_line().convert('RGB').tobytes(), shipped.convert('RGB').tobytes())

    def test_the_ink_frame_is_its_grid_on_a_clear_ground_with_plain_sides(self):
        shipped = Image.open(book_cover.INK_FRAME_TARGET).convert('RGBA')
        self.assertEqual(BOOK_INK_FRAME_SIZE, shipped.size)
        self.assertEqual(book_cover.ink_frame().tobytes(), shipped.tobytes())
        side = BOOK_INK_FRAME_SIZE[0] // INK_FRAME_PARTS
        columns = {shipped.crop((x, 0, x + 1, shipped.height)).tobytes() for x in range(side, shipped.width - side)}
        rows = {shipped.crop((0, y, shipped.width, y + 1)).tobytes() for y in range(side, shipped.height - side)}
        self.assertEqual(1, len(columns), 'the top and bottom may be stretched')
        self.assertEqual(1, len(rows), 'the left and right may be stretched')

    def test_the_cover_is_centred_on_the_screen(self):
        left, top = BOOK_COVER_AT
        self.assertEqual(INTRO_BOOK_SCREEN[0], 2 * left + BOOK_COVER_SIZE[0])
        self.assertLessEqual(top + BOOK_COVER_SIZE[1], INTRO_BOOK_SCREEN[1])

    def test_the_arms_are_the_grid_at_a_whole_number_scale_centred_on_the_cover(self):
        arms = shield.master()
        width, height = (side * BOOK_COVER_SHIELD_SCALE for side in LOADING_SHIELD_SIZE)
        left, top = BOOK_COVER_SHIELD_AT
        self.assertEqual(BOOK_COVER_SIZE[0], 2 * left + width)
        placed = self.shipped.convert('RGB').crop((left, top, left + width, top + height))
        for y in range(height):
            for x in range(width):
                source = arms.getpixel((x // BOOK_COVER_SHIELD_SCALE, y // BOOK_COVER_SHIELD_SCALE))
                if source[OPACITY]:
                    self.assertEqual(source[:RGB], placed.getpixel((x, y)), (x, y))

    def test_the_double_frame_runs_round_the_leather(self):
        picture = self.shipped.convert('RGB')
        colors = grids.parse(book_cover.FRAME_GRID)[1]
        outer_line, inner_line = colors['a'], colors['b']
        near, width, height = BOOK_COVER_FRAME_INSET, *BOOK_COVER_SIZE
        middle_x, middle_y = width // 2, height // 2
        for point in ((middle_x, near), (middle_x, height - 1 - near), (near, middle_y), (width - 1 - near, middle_y)):
            self.assertEqual(outer_line, picture.getpixel(point), point)
        inner = near + INNER_STEP
        for point in ((middle_x, inner), (middle_x, height - 1 - inner), (inner, middle_y), (width - 1 - inner, middle_y)):
            self.assertEqual(inner_line, picture.getpixel(point), point)


if __name__ == '__main__':
    unittest.main()
