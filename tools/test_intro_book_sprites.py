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
    """The torn-out leaves (D200, #821): one opaque strip, the left leaf and the right one, the board mirrored and the ghost of the page not."""

    def test_it_is_the_size_of_a_leaf_and_opaque(self):
        leaf = book.torn_leaf()
        self.assertEqual(leaf.size, INTRO_BOOK_LEAF_SIZE)
        self.assertEqual(book.torn_right_leaf().size, INTRO_BOOK_LEAF_SIZE)
        self.assertEqual(INTRO_BOOK_IMAGES['intro-torn-leaves'], (INTRO_BOOK_LEAF_SIZE[0] * 2, INTRO_BOOK_LEAF_SIZE[1]))
        self.assertEqual({alpha for alpha in leaf.getchannel('A').get_flattened_data()}, {OPAQUE})

    def test_the_stub_lies_along_the_spine_and_never_reaches_the_outer_side(self):
        leaf = book.torn_leaf()
        width = leaf.width
        spine_pixels = [leaf.getpixel((width - 1, y))[:RGB_CHANNELS] for y in range(book.GUTTER_BOTTOM_Y - book.INTRO_BOOK_LEAF_ORIGIN_LEFT[1])
                        if y >= STUB_FROM_TOP]
        parchment = {STUB_SPINE_EDGE}
        self.assertTrue(all(pixel in parchment for pixel in spine_pixels), 'the spine column is the leaf\'s own darkest band, all down the leaf')
        for y in range(STUB_FROM_TOP, leaf.height - STUB_FROM_TOP):
            self.assertNotEqual(leaf.getpixel((0, y))[:RGB_CHANNELS], STUB_SPINE_EDGE, 'the outer side is board, never paper')

    def test_the_ghost_is_the_page_sprite_redrawn_on_the_books_own_grid(self):
        """The same object as the lore page lying in the rooms: its shape cell by cell, never a generic scroll."""
        page = book.piece_at(PAGE_GRID)['a']
        page = page.crop((0, page.getbbox()[BBOX_TOP], page.width, page.height))  # from the roll's top down: the empty rows above are not drawn
        ghost = book.piece('ghost')['ghost']
        scale = ghost.width // page.width
        self.assertEqual((ghost.width, ghost.height), (page.width * scale, page.height * scale))
        self.assertGreaterEqual(scale, GHOST_MIN_SCALE, 'finer than the sprite, big enough to be seen on a phone')
        differing = 0
        for y in range(ghost.height):
            for x in range(ghost.width):
                differing += (ghost.getpixel((x, y))[ALPHA] != 0) != (page.getpixel((x // scale, y // scale))[ALPHA] != 0)
        self.assertLessEqual(differing, ghost.width * ghost.height * GHOST_MAX_OFF_SHARE, f'{differing} pixels off the sprite\'s shape')
        self.assertNotEqual(ghost.tobytes(), page.resize(ghost.size, Image.Resampling.NEAREST).tobytes(), 'authored, not the sprite scaled')

    def test_the_ghost_keeps_the_sprites_colour_roles_dimmed_into_the_board_and_never_grey_blue(self):
        page_colours = book.grids.parse(PAGE_GRID)[1]
        ghost_colours = book.grids.parse(book.GRID_DIR / 'ghost.grid')[1]
        for char in 'HPMSDIC':
            self.assertIn(char, ghost_colours, f'the sprite\'s role {char}')
            ghost, own = ghost_colours[char], page_colours[char]
            self.assertLess(luminance(ghost), luminance(own), f'{char}: dimmed into the board')
            if char in 'HPM':
                self.assertGreaterEqual(ghost[RED], ghost[BLUE], f'{char}: the cream stays warm, never blue')
            if char in 'HPMSD':
                self.assertGreater(luminance(ghost), luminance(BOARD_COLOR), f'{char}: light on the dark board')
            else:
                self.assertLess(luminance(ghost), luminance(BOARD_COLOR), f'{char}: the eye and the cord are the darkest marks')
        for char in 'SD':
            self.assertGreater(ghost_colours[char][BLUE], ghost_colours[char][GREEN], f'{char}: the lilac underside')

    def test_the_ghost_lies_on_the_open_board_the_same_way_round_on_both_leaves(self):
        ghost = book.piece('ghost')['ghost']
        top = book.GHOST_CENTER_Y - ghost.height // HALF
        for leaf, centre in ((book.torn_leaf(), book.GHOST_CENTER_X), (book.torn_right_leaf(), INTRO_BOOK_LEAF_SIZE[0] - book.GHOST_CENTER_X)):
            left = centre - ghost.width // HALF
            for y in range(ghost.height):
                for x in range(ghost.width):
                    if ghost.getpixel((x, y))[ALPHA]:
                        self.assertEqual(leaf.getpixel((left + x, top + y)), ghost.getpixel((x, y)), f'not mirrored, at {x},{y}')
        left_edge = book.GHOST_CENTER_X - ghost.width // HALF
        self.assertGreater(left_edge, book.LEAF_INSET)
        self.assertLess(left_edge + ghost.width, INTRO_BOOK_LEAF_SIZE[0] - STUB_WIDEST, 'clear of the stub')
        mirrored_left = INTRO_BOOK_LEAF_SIZE[0] - book.GHOST_CENTER_X - ghost.width // HALF
        self.assertGreater(mirrored_left, STUB_WIDEST, 'clear of the stub on the right leaf')
        self.assertLess(mirrored_left + ghost.width, INTRO_BOOK_LEAF_SIZE[0] - book.LEAF_INSET)

    def test_the_board_of_the_right_leaf_is_the_left_one_mirrored_without_the_ghost(self):
        ghost = book.piece('ghost')['ghost']
        mirrored = book.torn_board().transpose(Image.Transpose.FLIP_LEFT_RIGHT)
        right = book.torn_right_leaf()
        left = INTRO_BOOK_LEAF_SIZE[0] - book.GHOST_CENTER_X - ghost.width // HALF
        top = book.GHOST_CENTER_Y - ghost.height // HALF
        for y in range(right.height):
            for x in range(right.width):
                under_ghost = left <= x < left + ghost.width and top <= y < top + ghost.height and ghost.getpixel((x - left, y - top))[ALPHA]
                if not under_ghost:
                    self.assertEqual(right.getpixel((x, y)), mirrored.getpixel((x, y)), f'{x},{y}')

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

    def test_the_gutter_dips_carry_over_the_stub_and_the_mirror_joins_at_the_spine(self):
        preview = book.torn_preview()
        spine = INTRO_BOOK_LEAF_RIGHT[LEFT]
        for y in range(book.INTRO_BOOK_LEAF_ORIGIN_LEFT[1], INTRO_BOOK_LEAF_LEFT[BOTTOM]):
            self.assertEqual(preview.getpixel((spine - 1, y)), preview.getpixel((spine, y)), f'row {y}: the two leaves are mirror images')


OPAQUE = 255
ALPHA = 3  # the channel of an RGBA pixel
STUB_FROM_TOP = 6  # below the gutter dip
STUB_SPINE_EDGE = (0x6a, 0x58, 0x39)  # `t` of leaf.grid and stub.grid: the spine column of a leaf
STUB_WIDEST = 16  # stub.grid is 16 px wide
HALF = 2
RED = 0  # the channels of an RGB colour
GREEN = 1
BLUE = 2
BBOX_TOP = 1  # the fields of Image.getbbox(): left, top, right, bottom
PAGE_GRID = book.ROOT / 'art/objects/page.grid'  # the sprite of the lore page lying in the rooms; its frame `a` is the one the ghost follows
BOARD_COLOR = book.grids.parse(book.GRID_DIR / 'board.grid')[1]['a']  # the field of the board the ghost lies on
GHOST_MIN_SCALE = 3  # the ghost is at least three of the book's pixels for each pixel of the 16 px sprite
GHOST_MAX_OFF_SHARE = 0.05  # corners are cut and the spiral is a ring, so a few pixels differ; the shape does not


if __name__ == '__main__':
    unittest.main()
