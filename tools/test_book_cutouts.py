"""The book's paper cut-outs (D318): the shipped pictures are what tools/book_cutouts.py makes of the masters."""
import re
import sys
import unittest
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import book_cutouts  # noqa: E402
from sprite_layouts import BOOK_CUTOUT_CELL, BOOK_CUTOUT_GAP, BOOK_CUTOUT_ITEMS  # noqa: E402

ALPHA = 'A'
VIEW = book_cutouts.ROOT / 'core/src/main/java/com/jlogicsoftware/kimeria/ui/HealerDialogueView.java'
SLACK = 2  # px a rounded size or an odd margin may differ by


class BookCutoutsTest(unittest.TestCase):
    def test_every_master_is_there(self):
        for master in (*book_cutouts.ITEM_MASTERS, book_cutouts.FAIRY_MASTER):
            self.assertTrue(master.is_file(), str(master))

    def test_the_shipped_pictures_are_the_masters_placed(self):
        for target, build in ((book_cutouts.ITEMS_TARGET, book_cutouts.items), (book_cutouts.FAIRY_TARGET, book_cutouts.fairy)):
            made, shipped = build(), Image.open(target)
            self.assertEqual((made.mode, made.size), (shipped.mode, shipped.size), target.name)
            self.assertEqual(made.tobytes(), shipped.tobytes(), f'{target.name} is stale: run python3 tools/book_cutouts.py')

    def test_each_cut_out_is_centred_and_fills_one_side_of_its_cell(self):
        for master in (*book_cutouts.ITEM_MASTERS, book_cutouts.FAIRY_MASTER):
            left, top, right, bottom = book_cutouts.cell(master).getchannel(ALPHA).getbbox()
            self.assertLessEqual(abs(left - (BOOK_CUTOUT_CELL - right)), SLACK, master.name)
            self.assertLessEqual(abs(top - (BOOK_CUTOUT_CELL - bottom)), SLACK, master.name)
            self.assertGreaterEqual(max(right - left, bottom - top), BOOK_CUTOUT_CELL - SLACK, master.name)

    def test_the_healer_view_cuts_the_cells_the_tool_writes(self):
        source = VIEW.read_text(encoding='utf-8')

        def number(name):
            return int(re.search(rf'\b{name}\s*=\s*(\d+)', source).group(1))

        self.assertEqual(BOOK_CUTOUT_CELL, number('CUTOUT_CELL'))
        step = re.search(r'\bCUTOUT_STEP\s*=\s*CUTOUT_CELL\s*\+\s*(\d+)', source)
        self.assertEqual(BOOK_CUTOUT_GAP, int(step.group(1)))
        for index, (name, constant) in enumerate(zip(BOOK_CUTOUT_ITEMS, ('ROW_BAT', 'ROW_MUSHROOM', 'ROW_COINS', 'ELIXIR_MOVE'), strict=True)):
            self.assertEqual(index, number(constant), name)
        for constant, target in (('ITEMS_ART', book_cutouts.ITEMS_TARGET), ('FAIRY_ART', book_cutouts.FAIRY_TARGET)):
            self.assertIn(f'{constant} = "{target.relative_to(book_cutouts.ROOT / "assets").as_posix()}"', source)

    def test_there_is_a_master_for_each_cell(self):
        self.assertEqual(len(BOOK_CUTOUT_ITEMS), len(book_cutouts.ITEM_MASTERS))


if __name__ == '__main__':
    unittest.main()
