"""The intro book (#536, D133): the shipped images are the composed grids, the leaves match the geometry the Java code repeats, and the
story ink reads on every colour a text column can sit on."""
import re
import sys
import unittest
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import intro_book_sprites as book  # noqa: E402
from sprite_layouts import (INTRO_BOOK_COVER, INTRO_BOOK_IMAGES, INTRO_BOOK_LEAF_LEFT, INTRO_BOOK_LEAF_RIGHT,  # noqa: E402
                            INTRO_BOOK_LEAF_SIZE, INTRO_BOOK_SCREEN, RGB_CHANNELS)

JAVA = book.ROOT / 'core/src/main/java/com/jlogicsoftware/kimeria/ui/'
STORY_INK = (0x2a, 0x1a, 0x10)
MIN_CONTRAST = 4.5  # WCAG AA for body text
LEFT = 0  # the fields of a box (x0, y0, x1, y1)
TOP = 1
RIGHT = 2
BOTTOM = 3
HEX = 16
CHANNEL_MAX = 255
SRGB_LINEAR_LIMIT = 0.04045
SRGB_LINEAR_SLOPE = 12.92
SRGB_OFFSET = 0.055
SRGB_SCALE = 1.055
SRGB_GAMMA = 2.4
LUMA_RED = 0.2126
LUMA_GREEN = 0.7152
LUMA_BLUE = 0.0722
FLARE = 0.05
# IntroBook.COLUMN_LEFT / COLUMN_RIGHT with COLUMN_WIDTH, and IntroPages.TEXT_TOP / PAGE_BOTTOM, in screen pixels.
COLUMNS = ((56, 292), (348, 584))
TEXT_TOP = 40
TEXT_BOTTOM = 304


def luminance(rgb):
    def channel(value):
        value /= CHANNEL_MAX
        return value / SRGB_LINEAR_SLOPE if value <= SRGB_LINEAR_LIMIT else ((value + SRGB_OFFSET) / SRGB_SCALE) ** SRGB_GAMMA
    r, g, b = (channel(v) for v in rgb)
    return LUMA_RED * r + LUMA_GREEN * g + LUMA_BLUE * b


def contrast(a, b):
    low, high = sorted((luminance(a), luminance(b)))
    return (high + FLARE) / (low + FLARE)


def pixels_of(path):
    with Image.open(path) as image:
        return image.convert('RGBA').tobytes()


class IntroBookSpritesTest(unittest.TestCase):
    def test_the_shipped_images_are_the_composed_grids(self):
        self.assertEqual(pixels_of(book.TARGET_DIR / 'intro-book.png'), book.book().tobytes())
        self.assertEqual(pixels_of(book.TARGET_DIR / 'intro-leaves.png'), book.leaves().tobytes())
        self.assertEqual(pixels_of(book.TARGET_DIR / 'intro-torn-leaves.png'), book.torn_leaves().tobytes())
        self.assertEqual(pixels_of(book.TARGET_DIR / 'intro-torn-last-leaf.png'), book.torn_last_leaf().tobytes())

    def test_sizes_follow_the_layout(self):
        for name, size in INTRO_BOOK_IMAGES.items():
            with Image.open(book.TARGET_DIR / f'{name}.png') as image:
                self.assertEqual(image.size, size)
        self.assertEqual(book.book().size, INTRO_BOOK_SCREEN)

    def test_the_leaves_sit_inside_the_cover_and_meet_at_the_spine(self):
        cover = INTRO_BOOK_COVER
        for box in (INTRO_BOOK_LEAF_LEFT, INTRO_BOOK_LEAF_RIGHT):
            self.assertTrue(cover[LEFT] < box[LEFT] and box[RIGHT] < cover[RIGHT], box)
            self.assertTrue(cover[TOP] < box[TOP] and box[BOTTOM] < cover[BOTTOM], box)
        self.assertEqual(INTRO_BOOK_LEAF_LEFT[RIGHT], INTRO_BOOK_LEAF_RIGHT[LEFT])
        self.assertEqual((INTRO_BOOK_LEAF_LEFT[TOP], INTRO_BOOK_LEAF_LEFT[BOTTOM]), (INTRO_BOOK_LEAF_RIGHT[TOP], INTRO_BOOK_LEAF_RIGHT[BOTTOM]))

    def test_the_java_geometry_is_the_layout(self):
        java = (JAVA / 'IntroBook.java').read_text(encoding='utf-8')

        def number(name):
            return int(re.search(rf'\b{name}\s*=\s*(\d+)', java).group(1))
        self.assertEqual((number('SCREEN_WIDTH'), number('SCREEN_HEIGHT')), INTRO_BOOK_SCREEN)
        self.assertEqual((number('LEAF_WIDTH'), number('LEAF_HEIGHT')), INTRO_BOOK_LEAF_SIZE)
        self.assertEqual(number('COVER_BOTTOM'), INTRO_BOOK_COVER[BOTTOM])
        self.assertEqual(number('LEAF_TOP'), INTRO_BOOK_LEAF_LEFT[TOP])
        self.assertEqual(number('SPINE_X'), INTRO_BOOK_LEAF_LEFT[RIGHT])
        for name, column in (('COLUMN_LEFT', COLUMNS[0]), ('COLUMN_RIGHT', COLUMNS[1])):
            self.assertEqual(int(float(re.search(rf'\b{name}\s*=\s*(\d+)f', java).group(1))), column[0])
        self.assertEqual(int(re.search(r'COLUMN_WIDTH\s*=\s*(\d+)f', java).group(1)), COLUMNS[0][1] - COLUMNS[0][0])
        overlay = (JAVA / 'Overlay.java').read_text(encoding='utf-8')
        ink = re.search(r'STORY_INK = new Color\(0x(\w\w) / 255f, 0x(\w\w) / 255f, 0x(\w\w) / 255f', overlay)
        self.assertEqual(tuple(int(part, HEX) for part in ink.groups()), STORY_INK)

    def test_the_story_ink_reads_on_every_leaf_colour_a_text_column_sits_on(self):
        leaf = book.leaf('left')
        seen = set()
        for column_left, column_right in COLUMNS:
            for x in range(column_left, column_right):
                leaf_x = x - (INTRO_BOOK_LEAF_LEFT[LEFT] if x < INTRO_BOOK_LEAF_LEFT[RIGHT] else INTRO_BOOK_LEAF_RIGHT[LEFT])
                for y in range(TEXT_TOP, TEXT_BOTTOM):
                    seen.add(leaf.getpixel((leaf_x, y - INTRO_BOOK_LEAF_LEFT[TOP]))[:RGB_CHANNELS])
        self.assertTrue(seen)
        for colour in seen:
            self.assertGreaterEqual(contrast(STORY_INK, colour), MIN_CONTRAST, f'ink on {colour}')


class TornLeafTest(unittest.TestCase):
    """The torn-out leaves (D200, #1225, D327): one opaque strip, on each side the darker next leaf and the stub at the spine."""

    def test_it_is_the_size_of_a_leaf_and_opaque(self):
        self.assertEqual(INTRO_BOOK_IMAGES['intro-torn-leaves'], (INTRO_BOOK_LEAF_SIZE[0] * 2, INTRO_BOOK_LEAF_SIZE[1]))
        for name in SIDES:
            leaf = book.torn_leaf(name)
            self.assertEqual(leaf.size, INTRO_BOOK_LEAF_SIZE)
            self.assertEqual({alpha for alpha in leaf.getchannel('A').get_flattened_data()}, {OPAQUE})

    def test_the_stub_is_a_ragged_strip_of_paper_along_the_spine(self):
        for name in SIDES:
            stub = book.piece('stub')[name]
            colours = book.grids.parse(book.GRID_DIR / 'stub.grid')[1]
            shadow = {colours[char] for char in SHADOW}
            widths = []
            for y in range(1, stub.height - 1):  # the first and the last row are the leaf's ink contour
                row = [stub.getpixel((x, y)) for x in range(stub.width)]
                if name == 'right':
                    row.reverse()
                paper = [pixel[ALPHA] != 0 and pixel[:RGB_CHANNELS] not in shadow for pixel in row]
                width = sum(paper)
                self.assertTrue(all(paper[-width:]), f'{name}, row {y}: one piece, joined to the spine')
                self.assertEqual(row[-1][:RGB_CHANNELS], STUB_SPINE_EDGE, 'the leaf\'s own darkest band at the spine')
                self.assertIn(row[-width - 1][:RGB_CHANNELS], shadow, f'{name}, row {y}: its shadow falls on the leaf below')
                widths.append(width)
            self.assertGreaterEqual(min(widths), STUB_NARROWEST)
            self.assertLessEqual(max(widths), STUB_WIDEST)
            self.assertGreaterEqual(max(widths) - min(widths), STUB_RAGGED, 'torn, not cut')

    def test_the_leaf_below_is_plain_and_darker_than_a_held_one(self):
        for name in SIDES:
            torn = book.torn_leaf(name)
            x = INTRO_BOOK_LEAF_SIZE[0] // HALF
            for y in range(book.LEAF_INSET, INTRO_BOOK_LEAF_SIZE[1] - book.LEAF_INSET):
                ratio = sum(torn.getpixel((x, y))[:RGB_CHANNELS]) / sum(LEAF_PAPER)
                self.assertTrue(NEXT_LEAF_SHADE[0] <= ratio <= NEXT_LEAF_SHADE[1], f'{name}, row {y}: {ratio:.2f} of the held leaf')

    def test_the_two_leaves_have_tears_of_their_own(self):
        mirrored = book.torn_leaf('left').transpose(Image.Transpose.FLIP_LEFT_RIGHT)
        self.assertNotEqual(mirrored.tobytes(), book.torn_leaf('right').tobytes())

    def test_under_the_last_leaf_lies_the_bare_board_of_the_binding(self):
        last, other = book.torn_last_leaf(), book.torn_leaf('right')
        self.assertEqual(last.size, INTRO_BOOK_IMAGES['intro-torn-last-leaf'])
        board = book.board().transpose(Image.Transpose.FLIP_LEFT_RIGHT)
        stub, shadow = book.piece('stub')['right'], book.piece('stub-last')['right']
        typed = book.grids.parse(book.GRID_DIR / 'stub.grid')
        rows = dict(typed[FRAMES])['right']
        dips = range(book.GUTTER_HALF)
        for y in range(last.height):
            for x in range(last.width):
                key = rows[y][x] if x < stub.width else '.'
                if x in dips and (y < DIP or y >= last.height - DIP):
                    continue  # the gutter's dips, as on every leaf
                if key == '.':
                    self.assertEqual(last.getpixel((x, y)), board.getpixel((x, y)), f'({x}, {y}): the board alone, no card and no drawing')
                elif key in SHADOW:
                    tone = last.getpixel((x, y))
                    self.assertEqual(tone, shadow.getpixel((x, y)))
                    self.assertLess(luminance(tone[:RGB_CHANNELS]), luminance(BOARD), 'a shadow is darker than the board it falls on')
                else:
                    self.assertEqual(last.getpixel((x, y)), other.getpixel((x, y)), f'({x}, {y}): the same stub as on any torn right leaf')

    def test_the_bookmark_pixels_the_game_puts_back_are_the_cord_of_the_ribbon(self):
        x, y, width, height = book.BOOKMARK
        ribbon = book.piece('ribbon')['ribbon']
        offset_x, offset_y = book.RIBBON_AT
        self.assertEqual(y, offset_y)
        self.assertEqual(y + height, INTRO_BOOK_LEAF_LEFT[BOTTOM])
        for column in range(offset_x, offset_x + ribbon.width):
            opaque = ribbon.getpixel((column - offset_x, 0))[ALPHA] != 0
            self.assertEqual(opaque, x <= column < x + width, f'column {column}')
        java = (JAVA / 'IntroBook.java').read_text(encoding='utf-8')
        found = {name: int(re.search(rf'\b{name}\s*=\s*(\d+)', java).group(1)) for name in ('BOOKMARK_X', 'BOOKMARK_Y', 'BOOKMARK_WIDTH')}
        self.assertEqual((found['BOOKMARK_X'], found['BOOKMARK_Y'], found['BOOKMARK_WIDTH']), (x, y, width))

    def test_the_two_leaves_join_at_the_spine(self):
        preview = book.torn_preview()
        spine = INTRO_BOOK_LEAF_RIGHT[LEFT]
        for y in range(book.INTRO_BOOK_LEAF_ORIGIN_LEFT[1], INTRO_BOOK_LEAF_LEFT[BOTTOM]):
            self.assertEqual(preview.getpixel((spine - 1, y)), preview.getpixel((spine, y)), f'row {y}')


OPAQUE = 255
FRAMES = 2  # of a parsed grid: (size, colours, frames)
DIP = 5  # rows of a gutter piece
BOARD = book.grids.parse(book.GRID_DIR / 'board.grid')[1]['a']
ALPHA = 3  # the channel of an RGBA pixel
SIDES = ('left', 'right')
STUB_SPINE_EDGE = (0x6a, 0x58, 0x39)  # `t` of leaf.grid and stub.grid: the spine column of a leaf
STUB_NARROWEST = 14  # px of paper
STUB_WIDEST = 30
STUB_RAGGED = 8  # px the tear must wander
LEAF_PAPER = book.grids.parse(book.GRID_DIR / 'leaf.grid')[1]['p']
SHADOW = '123456'  # the shadow's keys in stub.grid
NEXT_LEAF_SHADE = (0.74, 0.86)  # about 20 % darker; the fibres differ a little
HALF = 2


if __name__ == '__main__':
    unittest.main()
