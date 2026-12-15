"""Tests of tools/compare_pictures.py."""
import tempfile
import unittest
from pathlib import Path

from PIL import Image

import compare_pictures

SIZE = (8, 6)
CHANGED_BOX = (3, 2, 4, 3)
NAVY_AND_ONE = (0, 0, 129)  # navy is (0, 0, 128)


class ComparePicturesTest(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.before, self.after = (Path(folder.name) / side for side in ('before', 'after'))
        for side in (self.before, self.after):
            side.mkdir()
            Image.new('RGB', SIZE, 'navy').save(side / 'room.png')

    def test_equal_pictures_pass(self):
        self.assertEqual(([], 1), compare_pictures.compare(self.before, self.after))

    def test_one_changed_pixel_is_found_and_placed(self):
        image = Image.new('RGB', SIZE, 'navy')
        image.paste(NAVY_AND_ONE, CHANGED_BOX)
        image.save(self.after / 'room.png')
        (found,), _ = compare_pictures.compare(self.before, self.after)
        self.assertEqual(('room.png', '1 pixels in (3, 2, 4, 3), by up to 1'), found)

    def test_a_picture_of_one_side_only_and_an_empty_folder_are_no_pass(self):
        Image.new('RGB', SIZE).save(self.after / 'cave.png')
        self.assertEqual([('cave.png', f'not in {self.before}')], compare_pictures.compare(self.before, self.after)[0])
        for picture in self.before.glob('*.png'):
            picture.unlink()
        with self.assertRaises(SystemExit):
            compare_pictures.compare(self.before, self.after)


if __name__ == '__main__':
    unittest.main()
