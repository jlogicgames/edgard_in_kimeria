#!/usr/bin/env python3
"""The installed cave sheet keeps to the alpha values typed for it (#873, docs/ART_DIRECTION.md "The cave sheet's shade and
light"): the soft-sheet gate (tools/check_sprite_art.py) reads only the PNG header."""
from pathlib import Path
import unittest

from PIL import Image

SHEET = Path(__file__).resolve().parents[1] / 'assets/images/parallax/forest-cave.png'
# clear, the four steps of shade and light, opaque: every alpha of art/parallax/forest/cave.grid
CAVE_SHEET_ALPHAS = frozenset((0, 24, 36, 48, 85, 255))


class CaveSheetTest(unittest.TestCase):
    def test_the_cave_sheet_keeps_to_its_typed_alpha_values(self):
        with Image.open(SHEET) as image:
            alphas = {value for _, value in image.convert('RGBA').getchannel('A').getcolors()}
        self.assertEqual(CAVE_SHEET_ALPHAS, alphas)


if __name__ == '__main__':
    unittest.main()
