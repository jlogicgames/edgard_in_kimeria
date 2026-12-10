"""The little reader (#904, D217): every shipped drawing is its grid pixel for pixel on a clear ground and in the one red pencil,
and the inside of the back cover is the composed grids, opaque, with the card, its lines and the pocket where `ui.Endpaper`
writes on them."""
import sys
import unittest
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import child_drawings  # noqa: E402
import intro_book_sprites as book  # noqa: E402
from sprite_layouts import (CHILD_DRAWINGS, ENDPAPER_CARD, ENDPAPER_POCKET, ENDPAPER_RULE_X, ENDPAPER_RULES_Y,  # noqa: E402
                            INTRO_BOOK_LEAF_SIZE)

RED_PENCIL = (0x9c, 0x2a, 0x1c, 255)
CARD_PAPER = (0xe0, 0xd0, 0xa2)
POCKET_PAPER = (0xb8, 0xa4, 0x7c)
RULE_INK = (0xa8, 0x84, 0x4a)
INSIDE = 2  # a pixel well inside a box, past its one-pixel line


class ChildDrawingsTest(unittest.TestCase):
    def test_every_drawing_is_its_grid_in_one_red_on_a_clear_ground(self):
        for name, size in CHILD_DRAWINGS.items():
            with self.subTest(name):
                shipped = Image.open(child_drawings.drawing_target(name)).convert('RGBA')
                self.assertEqual(size, shipped.size)
                self.assertEqual(child_drawings.drawing(name).tobytes(), shipped.tobytes())
                opaque = {pixel for pixel in shipped.get_flattened_data() if pixel[-1]}
                self.assertEqual({RED_PENCIL}, opaque)

    def test_every_grid_in_the_folder_ships(self):
        self.assertEqual(set(CHILD_DRAWINGS), {path.stem for path in child_drawings.DRAWING_DIR.glob('*.grid')})

    def test_the_endpaper_is_the_composed_grids_opaque_and_indexed(self):
        shipped = Image.open(child_drawings.ENDPAPER_TARGET)
        self.assertEqual('P', shipped.mode)
        self.assertEqual(INTRO_BOOK_LEAF_SIZE, shipped.size)
        self.assertNotIn('transparency', shipped.info)
        self.assertEqual(child_drawings.endpaper().convert('RGB').tobytes(), shipped.convert('RGB').tobytes())

    def test_the_card_stands_in_its_pocket_with_its_lines_in_sight(self):
        shipped = Image.open(child_drawings.ENDPAPER_TARGET).convert('RGB')
        left, top, right, bottom = ENDPAPER_CARD
        pocket_left, pocket_top, pocket_right, _ = ENDPAPER_POCKET
        self.assertEqual(CARD_PAPER, shipped.getpixel((left + INSIDE, top + INSIDE)))
        self.assertGreater(bottom, pocket_top, 'the foot of the card is inside the pocket')
        self.assertLess(pocket_left, left)
        self.assertGreater(pocket_right, right)
        self.assertEqual(POCKET_PAPER, shipped.getpixel((left + INSIDE, bottom - 1)), 'the pocket lies over it')
        for y in ENDPAPER_RULES_Y:
            self.assertLess(y, pocket_top)
            self.assertEqual(RULE_INK, shipped.getpixel((ENDPAPER_RULE_X[0], y)))
            self.assertEqual(RULE_INK, shipped.getpixel((ENDPAPER_RULE_X[1] - 1, y)))

    def test_the_endpaper_keeps_the_board_of_the_binding(self):
        shipped = Image.open(child_drawings.ENDPAPER_TARGET).convert('RGB')
        board = book.torn_board().convert('RGB')
        left, top, _, bottom = (0, 0, ENDPAPER_POCKET[0], INTRO_BOOK_LEAF_SIZE[1])
        self.assertEqual(board.crop((left, top, ENDPAPER_POCKET[0], bottom)).tobytes(),
                         shipped.crop((left, top, ENDPAPER_POCKET[0], bottom)).tobytes())


if __name__ == '__main__':
    unittest.main()
