"""The little reader (#904, D217): every shipped drawing is its grid pixel for pixel on a clear ground and in the one red pencil,
and the inside of the back cover is the composed grids, opaque, with the card, its lines and the pocket where `ui.Endpaper`
writes on them, and the child's chalk beside them (#1289)."""
import sys
import unittest
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import child_drawings  # noqa: E402
import intro_book_sprites as book  # noqa: E402
from sprite_layouts import (BOARD_CHALK, CHILD_DRAWINGS, ENDPAPER_CARD, ENDPAPER_POCKET, ENDPAPER_RULE_X, ENDPAPER_RULES_Y,  # noqa: E402
                            INTRO_BOOK_LEAF_SIZE)

RED_PENCIL = (0x9c, 0x2a, 0x1c, 255)
CARD_PAPER = (0xe0, 0xd0, 0xa2)
POCKET_PAPER = (0xb8, 0xa4, 0x7c)
RULE_INK = (0xa8, 0x84, 0x4a)
CHALK = (0xc6, 0xb8, 0x96, 255)
COVERED = 'sun'  # the one chalk drawing that lies under the library card
CLEAR = 4  # px between a chalk drawing and anything else on the leaf
STUB_REACH = 40  # the torn stub and its shadow end left of this
NUMBER_BOX = (242, 277, 280, 286)  # "36/36" and the exit key's name on the leaf, as in `BookContrastTest`
KEY_BOX = (248, 3, 268, 13)
EXIT_SIGN = (273, -11, 299, 15)  # the round exit sign (`BookNav`), 13 px round (606, 22) on the screen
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
        board = book.chalked(book.board()).convert('RGB')
        left, top, _, bottom = (0, 0, ENDPAPER_POCKET[0], INTRO_BOOK_LEAF_SIZE[1])
        self.assertEqual(board.crop((left, top, ENDPAPER_POCKET[0], bottom)).tobytes(),
                         shipped.crop((left, top, ENDPAPER_POCKET[0], bottom)).tobytes())


def chalk_box(name):
    x, y, scale = BOARD_CHALK[name]
    drawing = book.piece_at(book.CHALK_DIR / f'{name}.grid')[name]
    return x, y, x + drawing.width * scale, y + drawing.height * scale


def apart(a, b, gap):
    left, top, right, bottom = a
    other_left, other_top, other_right, other_bottom = b
    return right + gap <= other_left or other_right + gap <= left or bottom + gap <= other_top or other_bottom + gap <= top


class BoardChalkTest(unittest.TestCase):
    """The child's chalk on the binding (#1289): the same on both pictures of the board, whole and clear of all that lies on it."""

    def test_every_chalk_grid_is_placed_and_in_the_one_chalk(self):
        self.assertEqual(set(BOARD_CHALK), {path.stem for path in book.CHALK_DIR.glob('*.grid')})
        for name in BOARD_CHALK:
            drawing = book.piece_at(book.CHALK_DIR / f'{name}.grid')[name]
            self.assertEqual({CHALK}, {pixel for pixel in drawing.get_flattened_data() if pixel[-1]}, name)

    def test_the_figures_are_clear_of_the_card_the_stub_and_the_words(self):
        boxes = {name: chalk_box(name) for name in BOARD_CHALK}
        for name, box in boxes.items():
            left, _, right, _ = box
            self.assertGreaterEqual(left, STUB_REACH + CLEAR, name)
            self.assertLessEqual(right, INTRO_BOOK_LEAF_SIZE[0] - book.LEAF_INSET, name)
            others = [NUMBER_BOX, KEY_BOX, EXIT_SIGN] + [other for key, other in boxes.items() if key != name]
            if name != COVERED:
                others += [ENDPAPER_CARD, ENDPAPER_POCKET]
            for other in others:
                self.assertTrue(apart(box, other, CLEAR), f'{name} {box} beside {other}')

    def test_the_card_covers_the_sun_whole(self):
        left, top, right, bottom = chalk_box(COVERED)
        card_left, card_top, card_right, card_bottom = ENDPAPER_CARD
        self.assertTrue(card_left <= left and card_top <= top and right <= card_right and bottom <= card_bottom)

    def test_both_boards_show_the_figures_in_the_same_place(self):
        last, ending = book.torn_last_leaf(), child_drawings.endpaper()
        for name in BOARD_CHALK:
            if name == COVERED:
                continue
            box = chalk_box(name)
            chalk = [[pixel == CHALK for pixel in image.crop(box).get_flattened_data()] for image in (last, ending)]
            self.assertTrue(any(chalk[0]), name)
            self.assertEqual(chalk[0], chalk[1], name)


if __name__ == '__main__':
    unittest.main()
