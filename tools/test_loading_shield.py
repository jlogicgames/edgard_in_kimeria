"""The web loading screen's arms (#824, D212): the hand-typed 58x92 grid cropped to its outline, its export pixel for pixel, binary
alpha, the palette limit, a symmetric silhouette and contour, the band's unbroken highlight under the centre jewel, and the moon's
light from the upper right on the shield's outer border, down its straight sides and its diagonal sides alike."""
import sys
import unittest
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import forest_trap_sprites as grids  # noqa: E402
import loading_shield as shield  # noqa: E402
from sprite_layouts import LOADING_SHIELD_SIZE, LOADING_SHIELD_PALETTE_SIZE, OPAQUE_ALPHA  # noqa: E402

INK = 'A'
TRANSPARENT = '.'
# The shield's straight sides, below the crown band and above the curve (rows), the outer ink columns and the gold just inside them.
SIDE_ROWS = range(30, 62)
LEFT_INK = 0
LEFT_GOLD = LEFT_INK + 1
RIGHT_INK = LOADING_SHIELD_SIZE[0] - 1
RIGHT_GOLD = RIGHT_INK - 1
# The shield's diagonal sides, from the end of the straight sides to the tip.
DIAGONAL_ROWS = range(62, 90)
# The crown band's top ink row and its highlight row under it, across the band's inside columns.
BAND_INK_ROW = 17
BAND_LIGHT_ROW = BAND_INK_ROW + 1
BAND_INSIDE = range(7, 51)
LIGHT = 'W'
GOLDS = 'WYBDO'

RGB = 3  # palette bytes per entry
ALPHA = 3  # RGBA channel index


class LoadingShieldTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.size, cls.colors, frames = grids.parse(shield.GRID)
        cls.rows = frames[0][1]

    def test_the_grid_is_one_frame_of_the_registered_size_and_palette(self):
        self.assertEqual(LOADING_SHIELD_SIZE, self.size)
        opaque = [name for name, color in self.colors.items() if color]
        self.assertLess(len(opaque), LOADING_SHIELD_PALETTE_SIZE, 'opaque colours plus the transparent entry')
        used = {char for row in self.rows for char in row}
        self.assertEqual(set(self.colors), used, 'every declared colour is used and nothing else')

    def test_the_shipped_png_is_the_grid_with_binary_alpha(self):
        shipped = Image.open(shield.TARGET)
        self.assertEqual('P', shipped.mode)
        self.assertLessEqual(len(shipped.getpalette()) // RGB, LOADING_SHIELD_PALETTE_SIZE)
        rgba = shipped.convert('RGBA')
        self.assertEqual(rgba.tobytes(), shield.master().tobytes())
        self.assertEqual({0, OPAQUE_ALPHA}, {pixel[ALPHA] for pixel in rgba.getdata()})

    def test_the_silhouette_and_the_contour_are_left_right_symmetric(self):
        width = self.size[0]
        for y, row in enumerate(self.rows):
            for x in range(width // 2):
                left, right = row[x], row[width - 1 - x]
                self.assertEqual(left == TRANSPARENT, right == TRANSPARENT, f'silhouette at row {y}, columns {x} and {width - 1 - x}')
                self.assertEqual(left == INK, right == INK, f'ink at row {y}, columns {x} and {width - 1 - x}')

    def test_every_opaque_edge_pixel_is_ink(self):
        """A 1 px ink contour all round: no coloured pixel touches the transparent outside."""
        width, height = self.size
        for y, row in enumerate(self.rows):
            for x, char in enumerate(row):
                if char in (TRANSPARENT, INK):
                    continue
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    outside = not (0 <= nx < width and 0 <= ny < height) or self.rows[ny][nx] == TRANSPARENT
                    self.assertFalse(outside, f'{char!r} at {x},{y} has no ink between it and the outside')

    def test_the_grid_is_cropped_to_its_outline(self):
        """No blank row or column at the edges, so the layout is exact: the crown ball on row 0, the tip on the last row."""
        self.assertTrue(self.rows[0].strip(TRANSPARENT) and self.rows[-1].strip(TRANSPARENT))
        self.assertTrue(any(row[0] != TRANSPARENT for row in self.rows) and any(row[-1] != TRANSPARENT for row in self.rows))

    def test_the_border_outline_is_the_widest_column_with_gold_inside(self):
        """The progress bar lines up with these columns (ui.LoadingShield.OUTLINE_LEFT and OUTLINE_RIGHT)."""
        for y in SIDE_ROWS:
            row = self.rows[y]
            self.assertEqual((INK, INK), (row[LEFT_INK], row[RIGHT_INK]), f'row {y}')
            self.assertIn(row[LEFT_GOLD], GOLDS, f'row {y}')
            self.assertIn(row[RIGHT_GOLD], GOLDS, f'row {y}')

    def test_the_band_highlight_is_unbroken_under_the_centre_jewel(self):
        """The jewel sits on the band's top ink line; it cuts no notch into the highlight row below it."""
        for x in BAND_INSIDE:
            self.assertEqual(INK, self.rows[BAND_INK_ROW][x], f'band ink at column {x}')
            self.assertEqual(LIGHT, self.rows[BAND_LIGHT_ROW][x], f'band highlight at column {x}')

    def test_the_moon_lights_the_right_diagonal_and_shades_the_left(self):
        """Down the diagonal sides too: the gold just inside the right outer ink is lighter than the gold inside the left one."""
        def lightness(char):
            return sum(self.colors[char])
        for y in DIAGONAL_ROWS:
            row = self.rows[y]
            left, right = row.index(INK), row.rindex(INK)
            self.assertGreater(lightness(row[right - 1]), lightness(row[left + 1]), f'row {y}')

    def test_the_moon_lights_the_right_side_of_the_border_and_shades_the_left(self):
        """Light from the upper right: the gold just inside the right outer ink is lighter than the gold inside the left one."""
        def lightness(char):
            return sum(self.colors[char])
        for y in SIDE_ROWS:
            self.assertGreater(lightness(self.rows[y][RIGHT_GOLD]), lightness(self.rows[y][LEFT_GOLD]), f'row {y}')


if __name__ == '__main__':
    unittest.main()
