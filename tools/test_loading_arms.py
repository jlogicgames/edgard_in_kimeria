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
# The 2x atlas (#824, D201): the dim arms in texels, and the least clear margin a lit piece keeps.
DIM_ARMS_TEXELS = (512, 768)
GUTTER_MIN = 2
MARGIN_LIMIT = 8  # the widest margin measured round a piece, in texels


def clear_margin(alpha, sx, sy, w, h):
    """The widest margin m (at most MARGIN_LIMIT) so that every texel within m of the box (sx, sy, w, h) but outside it is
    transparent and lies inside the atlas: what the linear filter can read past a piece, measured from the atlas itself."""
    margin = 0
    while margin < MARGIN_LIMIT:
        m = margin + 1
        if sx - m < 0 or sy - m < 0 or sx + w + m > alpha.shape[1] or sy + h + m > alpha.shape[0]:
            break
        window = alpha[sy - m:sy + h + m, sx - m:sx + w + m].copy()
        window[m:m + h, m:m + w] = 0
        if window.any():
            break
        margin = m
    return margin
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
        texels = re.search(r'TEXELS = (\d+);', JAVA.read_text(encoding='utf-8'))
        self.assertEqual(int(texels.group(1)), arms.EXPORT)
        atlas = re.search(r'ATLAS_WIDTH = (\d+), ATLAS_HEIGHT = (\d+);', JAVA.read_text(encoding='utf-8'))
        self.assertEqual(tuple(int(n) for n in atlas.groups()), self.atlas.size)

    def test_the_atlas_is_the_declared_size(self):
        self.assertEqual(self.atlas.size, (arms.ATLAS_W, arms.TEX_H))
        self.assertEqual((arms.TEX_W, arms.TEX_H), DIM_ARMS_TEXELS, 'the dim arms are 2x the 256x384 layout')

    def test_every_piece_keeps_its_clear_gutter(self):
        """A lit piece is drawn over its exact box with linear filtering, so the texels just outside it must all be clear."""
        alpha = np.asarray(self.atlas)[..., -1]
        for name, (sx, sy, w, h), _ in self.table:
            margin = clear_margin(alpha, sx, sy, w, h)
            self.assertGreaterEqual(margin, GUTTER_MIN, f'{name}: measured from the atlas, the clear gutter is at least 2 texels')
            self.assertGreaterEqual(margin, arms.PIECE_PAD, f'{name}: the gutter is not clear to the declared PIECE_PAD')
            self.assertGreaterEqual(sx - margin, arms.TEX_W, f'{name}: the gutter reaches the dim arms')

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
