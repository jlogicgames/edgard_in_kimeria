"""The web loading screen's art (#824): the shipped atlas and master are what `tools/loading_arms.py` renders, and the piece table
the game reads (`ui.LoadingArms.PIECES`) is the table the script prints."""
import re
import sys
import unittest
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import loading_arms as arms  # noqa: E402

JAVA = arms.ROOT / 'core/src/main/java/com/jlogicsoftware/kimeria/ui/LoadingArms.java'
# The master is not quantized: the only difference between machines is float32 rounding, a channel step or two on a few pixels.
MASTER_STEP_MAX = 2
MASTER_MEAN_MAX = 0.02
ROW = re.compile(r'\{(\d+), (\d+), (\d+), (\d+), (\d+), (\d+)\},')


class LoadingArmsTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        scene = arms.Scene()
        cls.layers = arms.render_layers(scene)
        cls.atlas, cls.table = arms.build_atlas(cls.layers)

    def test_the_java_piece_table_is_the_scripts(self):
        rows = [tuple(int(n) for n in m.groups()) for m in ROW.finditer(JAVA.read_text(encoding='utf-8'))]
        expected = [src + dst for _, src, dst in self.table]
        self.assertEqual(rows, expected)
        gutter = re.search(r'static final int GUTTER = (\d+);', JAVA.read_text(encoding='utf-8'))
        self.assertEqual(int(gutter.group(1)), arms.PIECE_PAD)

    def test_the_atlas_is_the_declared_size(self):
        self.assertEqual(self.atlas.size, (arms.ATLAS_W, arms.CANVAS_H))

    def test_the_shipped_atlas_is_this_render_quantized(self):
        """The shipped file is a faithful quantization of this render, not a byte copy of one machine's: the palette is a
        k-means fit over float32 maths, and another CPU path may pick another near-equal palette entry. So the visible-pixel
        mask must match exactly (geometry cannot move) and the colours must lie within the script's own quality bound of
        the render (`VERIFY_MEAN`, `VERIFY_MAX`), the bound `loading_arms.py` enforces before it writes the file."""
        shipped = Image.open(arms.TARGET)
        self.assertEqual(shipped.size, self.atlas.size)
        got = np.asarray(shipped.convert('RGBA'), np.int16)
        want = np.asarray(self.atlas, np.int16)
        self.assertTrue(np.array_equal(got[..., -1] == 0, want[..., -1] == 0), 'the visible pixels moved: the atlas is stale')
        diff = np.abs(got - want)
        self.assertLessEqual(diff.mean(), arms.VERIFY_MEAN, 'the shipped atlas strays from this render: run tools/loading_arms.py')
        self.assertLessEqual(diff.max(), arms.VERIFY_MAX, 'the shipped atlas strays from this render: run tools/loading_arms.py')

    def test_the_shipped_master_is_the_lit_render(self):
        """The master is plain float32 rendering with no palette; another CPU path may round a channel one step the other way."""
        lit = arms.to_image(arms.compose_lit(self.layers))
        shipped = Image.open(arms.MASTER).convert('RGBA')
        self.assertEqual(shipped.size, lit.size)
        diff = np.abs(np.asarray(shipped, np.int16) - np.asarray(lit, np.int16))
        self.assertLessEqual(diff.mean(), MASTER_MEAN_MAX, 'the master is stale: run tools/loading_arms.py')
        self.assertLessEqual(diff.max(), MASTER_STEP_MAX, 'the master is stale: run tools/loading_arms.py')


if __name__ == '__main__':
    unittest.main()
