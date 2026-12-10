"""The dialogue screen art (#337, D78; a spread of the book, #903, D217): the exports match the grids and the frames keep
their contrast tiers.

D76 measures world sprites over the map (`check_contrast.py`); the dialogue screen has no world behind it, so its tiers are
checked here, on the exported art (OKLab lightness L):

- an element's loudness is its loudest colour: the largest |L| difference between any of its opaque colours and the ground
  it sits on (the leaf of the open book around it; the portrait opening for a window's bead). A window is measured without its
  opening, which is the portraits' background and is measured with them (below);
- active (what names the speaker): at least `check_contrast.ACTIVE_OUTLINE_MIN` (0.28);
- decor (the listener's bead): at most `check_contrast.DECOR_OUTLINE_MAX` (0.20) against its opening;
- the listener's window band: no pixel lighter than the speaker's, and at least 0.15 darker on average (D217);
- the thread: its outline (D76's measure) against the composed spread it hangs over, either speaker lit, active;
- the bands (D134, D142): the visible width, counted from the outer edge to the opening along the middle of each side of the
  window stretched to its drawn size, is the same on all four sides (within 1 px), lit and dim, so no side looks thinner;
- the dimmed listener (D142): the portrait keeps an outline of at least 0.15 against its opening and is clearly darker than
  when lit.

Words on the leaves are ink, measured by `BookContrastTest`. The layout (positions and sizes) is read from
`HealerDialogueView.java` and `BookPage.java`, so a layout change there is measured here.
Values are in docs/ART_DIRECTION.md, "Dialogue screen".
"""
import ast
import operator
import re
import sys
import unittest
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import check_contrast as contrast  # noqa: E402
import dialogue_frame_sprites as frames  # noqa: E402
from sprite_layouts import DIALOGUE_SHEETS, OPAQUE_ALPHA  # noqa: E402

ROOT = Path(__file__).resolve().parents[1]
UI = ROOT / 'assets/images/ui'
VIEW = ROOT / 'core/src/main/java/com/jlogicsoftware/kimeria/ui/HealerDialogueView.java'
PAGE = VIEW.with_name('BookPage.java')
BOOK = UI / 'intro-book.png'
ACTIVE_MIN = contrast.ACTIVE_OUTLINE_MIN
DECOR_MAX = contrast.DECOR_OUTLINE_MAX
LISTENER_OUTLINE_MIN = 0.15  # the dimmed portrait's silhouette against its opening
BAND_VISIBLE = 0.05  # |L| from the page fill at which a band pixel counts as visible (the near-black outline sits at 0.022)
BAND_EVEN = 1  # px the four sides may differ by
BAND_MIN = 6  # px the thinnest side must still show (the window band is 7 today)
LISTENER_DROP_MIN = 0.15  # the dimmed portrait is clearly darker than the lit one (mean L); 0.10 before D142
OPENING = (16, 16)  # a pixel of the window's opening
BEAD = (6, 16)  # the bright bead pixel on the window's left band
LEAF = (200, 180)  # a pixel of the open book's left leaf, clear of any ornament
AIR = 6  # px of opening colour around a measured portrait
RGB = slice(0, 3)
LIT = 0  # frame index in a lit/dim strip
DIM = 1


def java_layout(source, known=None):
    """Every `static final float|int NAME = expression` of a Java file, evaluated in declaration order; `known` resolves
    `Class.NAME` references."""
    code = re.sub(r'//[^\n]*|/\*[\s\S]*?\*/', '', source.read_text(encoding='utf-8'))
    values = {}
    operators = {ast.Add: operator.add, ast.Sub: operator.sub, ast.Mult: operator.mul, ast.Div: operator.truediv}

    def evaluate(node):
        if isinstance(node, ast.Constant):
            return node.value
        if isinstance(node, ast.Name):
            return values[node.id]
        if isinstance(node, ast.Attribute) and isinstance(node.value, ast.Name):
            return (known or {})[f'{node.value.id}.{node.attr}']
        if isinstance(node, ast.BinOp) and type(node.op) in operators:
            return operators[type(node.op)](evaluate(node.left), evaluate(node.right))
        if isinstance(node, ast.UnaryOp) and isinstance(node.op, ast.USub):
            return -evaluate(node.operand)
        raise KeyError(ast.dump(node))

    for statement in re.finditer(r'static\s+final\s+(?:float|int)\s+([^;]+);', code):
        for declaration in re.split(r',(?![^(]*\))', statement.group(1)):
            name, _, expression = declaration.partition('=')
            expression = re.sub(r'(\d)[fF]\b', r'\1', expression.strip())
            try:
                values[name.strip()] = evaluate(ast.parse(expression, mode='eval').body)
            except (KeyError, SyntaxError):
                pass  # built from a class this test does not read (FontSizes): not layout it needs
    return values


LAYOUT = java_layout(VIEW, {f'BookPage.{name}': value for name, value in java_layout(PAGE).items()})


def at(name):
    return int(round(LAYOUT[name]))


def lightness(rgb):
    return contrast.oklab(rgb)[0]


def frame(name, index):
    (width, _), _ = DIALOGUE_SHEETS[name]
    sheet = Image.open(UI / f'dialogue-{name}.png').convert('RGBA')
    return sheet.crop((index * width, 0, (index + 1) * width, sheet.height))


def pixel(name, index, point):
    return frame(name, index).getpixel(point)[RGB]


def loudest(image, ground, besides=None):
    """The largest |L| difference between the image's opaque colours (except `besides`) and the ground."""
    return max(abs(lightness(p[RGB]) - lightness(ground)) for p in image.get_flattened_data()
               if p[-1] == OPAQUE_ALPHA and p[RGB] != besides)



def listener():
    text = VIEW.read_text(encoding='utf-8')
    values = re.search(r'LISTENER = new Color\(([.\d]+)f, ([.\d]+)f, ([.\d]+)f', text).groups()
    return tuple(float(v) for v in values)


def visible_band(image, inset, inner, page):
    """The visible px of each side of a stretched frame: from the outer edge towards `inner`, along the side's middle."""
    width, height = image.size
    sides = {'left': [(i, height // 2) for i in range(inset)], 'top': [(width // 2, i) for i in range(inset)],
             'right': [(width - 1 - i, height // 2) for i in range(inset)],
             'bottom': [(width // 2, height - 1 - i) for i in range(inset)]}
    widths = {}
    for side, points in sides.items():  # the band and its inner edge only (the inset), never the opening or beyond
        count = 0
        for point in points:
            if image.getpixel(point) == inner:
                break
            count += abs(lightness(image.getpixel(point)) - lightness(page)) >= BAND_VISIBLE
        widths[side] = count
    return widths


def scaled(image, factors):
    bands = image.split()
    return Image.merge('RGBA', [band.point(lambda v, m=m: int(v * m)) for band, m in zip(bands, factors + (1.0,))])


def nine_patch(source, width, height, inset):
    """A nine-patch frame stretched to (width, height), as HealerDialogueView.Patch draws it."""
    out = Image.new('RGBA', (width, height))
    columns = ((0, inset, 0, inset), (inset, source.width - inset, inset, width - inset),
               (source.width - inset, source.width, width - inset, width))
    rows = ((0, inset, 0, inset), (inset, source.height - inset, inset, height - inset),
            (source.height - inset, source.height, height - inset, height))
    for sx0, sx1, dx0, dx1 in columns:
        for sy0, sy1, dy0, dy1 in rows:
            part = source.crop((sx0, sy0, sx1, sy1)).resize((dx1 - dx0, dy1 - dy0), Image.Resampling.NEAREST)
            out.paste(part, (dx0, dy0))
    return out


def portrait(name, lit):
    size = at('PORTRAIT')
    image = Image.open(ROOT / f'assets/images/portraits/{name}.png').convert('RGBA').resize(
        (size, size), Image.Resampling.BILINEAR)
    return image if lit else scaled(image, listener())


def leaf():
    """The colour of a leaf of the open book."""
    return Image.open(BOOK).convert('RGB').getpixel(LEAF)


def screen(edgard_speaking):
    """The spread behind the thread: the open book, the two windows and their portraits (the speaker lit, the listener dimmed)."""
    image = Image.open(BOOK).convert('RGBA')
    windows = ((at('EDGARD_WINDOW_X'), 'edgard', edgard_speaking), (at('HEALER_WINDOW_X'), 'healer', not edgard_speaking))
    for x, name, lit in windows:
        window = nine_patch(frame('window', LIT if lit else DIM), at('WINDOW'), at('WINDOW'), at('WINDOW_INSET'))
        image.alpha_composite(window, (x, at('WINDOW_Y')))
        image.alpha_composite(portrait(name, lit), (x + at('PORTRAIT_INSET'), at('WINDOW_Y') + at('PORTRAIT_INSET')))
    return image


def strand():
    """The thread as it is drawn under the names: the two ends of the long frame, joined (D217)."""
    art, half, end = frame('thread', 0), at('THREAD_HALF'), at('THREAD_ART_END')
    out = Image.new('RGBA', (half * 2, art.height))
    out.paste(art.crop((0, 0, half, art.height)), (0, 0))
    out.paste(art.crop((end - half, 0, end, art.height)), (half, 0))
    return out


class DialogueFrameTest(unittest.TestCase):
    def test_the_layout_is_read_from_the_view(self):
        for name in ('SCREEN_W', 'SCREEN_H', 'WINDOW', 'WINDOW_Y', 'WINDOW_INSET', 'PORTRAIT', 'PORTRAIT_INSET',
                     'EDGARD_WINDOW_X', 'HEALER_WINDOW_X', 'THREAD_Y', 'THREAD_FROM', 'THREAD_SPAN', 'THREAD_HALF', 'THREAD_ART_END'):
            self.assertIn(name, LAYOUT, f'{name} must stay a plain constant in HealerDialogueView')
        self.assertLess(LAYOUT['EDGARD_WINDOW_X'] + LAYOUT['WINDOW'], LAYOUT['HEALER_WINDOW_X'], 'two windows side by side')
        self.assertLess(LAYOUT['HEALER_WINDOW_X'] + LAYOUT['WINDOW'], LAYOUT['SCREEN_W'] / 2, 'both on the left leaf')

    def test_exports_match_the_grids(self):
        for name in DIALOGUE_SHEETS:
            exported = Image.open(UI / f'dialogue-{name}.png').convert('RGBA')
            self.assertEqual(frames.master(name).tobytes(), exported.tobytes(),
                             f'{name}: run python3 tools/dialogue_frame_sprites.py')

    def test_what_names_the_speaker_is_loud(self):
        opening = pixel('window', LIT, OPENING)
        cases = (('speaker window bead, on its opening', abs(lightness(pixel('window', LIT, BEAD)) - lightness(opening))),
                 ('speaker window band, on the page', loudest(frame('window', LIT), leaf(), besides=opening)))
        for what, value in cases:
            self.assertGreaterEqual(value, ACTIVE_MIN, what)

    def test_the_listener_bead_is_quiet(self):
        opening = pixel('window', DIM, OPENING)
        value = abs(lightness(pixel('window', DIM, BEAD)) - lightness(opening))
        self.assertLessEqual(value, DECOR_MAX, 'listener window bead, on its opening')

    def test_the_listener_window_is_the_speakers_dimmed(self):
        """On the parchment a dim walnut band cannot be quiet (0.58 against the leaf), so it is held to the speaker's own
        window instead (the author, 2026-12-10): nowhere lighter, and on average as much darker as a dimmed portrait."""
        opening = pixel('window', LIT, OPENING)
        pairs = [(lightness(lit[RGB]), lightness(dim[RGB]))
                 for lit, dim in zip(frame('window', LIT).get_flattened_data(), frame('window', DIM).get_flattened_data())
                 if lit[-1] == OPAQUE_ALPHA and lit[RGB] != opening]
        self.assertTrue(all(dim <= lit for lit, dim in pairs), 'a dim band pixel is lighter than the lit one')
        drop = sum(lit - dim for lit, dim in pairs) / len(pairs)
        self.assertGreaterEqual(drop, LISTENER_DROP_MIN, 'listener window band reads as dimmed')

    def assert_even(self, widths, minimum, what):
        self.assertLessEqual(max(widths.values()) - min(widths.values()), BAND_EVEN, f'{what} band: {widths}')
        self.assertGreaterEqual(min(widths.values()), minimum, f'{what} band: {widths}')

    def test_the_band_reads_the_same_on_all_four_sides(self):
        page, size = leaf(), at('WINDOW')
        for index, name in ((LIT, 'lit'), (DIM, 'dim')):
            window = nine_patch(frame('window', index), size, size, at('WINDOW_INSET')).convert('RGB')
            widths = visible_band(window, at('WINDOW_INSET'), pixel('window', index, OPENING), page)
            self.assert_even(widths, BAND_MIN, f'{name} window')

    def test_the_thread_is_loud_on_the_spread_it_hangs_over(self):
        """The thread over what is drawn behind it, either speaker lit."""
        thread = strand()
        self.assertEqual(at('THREAD_SPAN'), thread.width)
        for edgard_speaking in (True, False):
            outline, _ = contrast.measure(thread, screen(edgard_speaking), at('THREAD_FROM'), at('THREAD_Y'))
            self.assertGreaterEqual(outline, ACTIVE_MIN, f'Edgard speaking {edgard_speaking}')

    def test_the_dimmed_listener_still_reads_on_its_opening(self):
        size = at('PORTRAIT') + AIR * 2
        window = Image.new('RGBA', (size, size), pixel('window', DIM, OPENING) + (OPAQUE_ALPHA,))
        factors = listener()
        for name in ('edgard', 'healer'):
            outline, _ = contrast.measure(portrait(name, False), window, AIR, AIR)
            self.assertGreaterEqual(outline, LISTENER_OUTLINE_MIN, f'{name} dimmed outline')
            opaque = [p for p in portrait(name, True).get_flattened_data() if p[-1] >= contrast.ALPHA_MIN]
            lit_l = sum(lightness(p[RGB]) for p in opaque) / len(opaque)
            dim_l = sum(lightness(tuple(int(c * f) for c, f in zip(p[RGB], factors))) for p in opaque) / len(opaque)
            self.assertGreaterEqual(lit_l - dim_l, LISTENER_DROP_MIN, f'{name} reads as dimmed')


if __name__ == '__main__':
    unittest.main()
