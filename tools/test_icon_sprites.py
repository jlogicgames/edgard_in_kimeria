"""The app icon (#785, D187): every platform's icon is made from the one source, the shield with the sun."""
import json
import math
import re
import sys
import unittest
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import icon_sprites as icons  # noqa: E402
import forest_trap_sprites as grids  # noqa: E402
from sprite_layouts import (ICON_ART_DIAMETER, ICON_BACKGROUND, ICON_FAVICON_SIZES, ICON_ICO_SIZES, ICON_ICNS_TYPES,  # noqa: E402
                            ICON_RENDERS, ICON_SAFE_DIAMETER, ICON_SMALL_SIZE, ICON_TILES, ICON_WINDOW_SIZES)

ROOT = icons.ROOT
HALF = 2
HALF_PIXEL = 0.5  # a pixel's centre
RGB = 3  # the colour channels of an RGBA pixel
ALPHA = 3  # the index of its alpha
SHIELD_AT_NATIVE_SCALE = 32  # the canvas that holds the arms' shield at scale 1


def text(path):
    return (ROOT / path).read_text(encoding='utf-8')


class IconSpritesTest(unittest.TestCase):
    def test_every_shipped_icon_is_what_the_sources_make(self):
        self.assertEqual([], icons.problems())

    def test_the_large_icons_carry_the_arms_shield_unchanged(self):
        arms = Image.open(icons.ARMS).convert('RGBA')
        shield = icons.shield()
        self.assertEqual(arms.width, shield.width)
        self.assertEqual(shield.tobytes(), arms.crop((0, icons.ICON_SHIELD_TOP, arms.width, arms.height)).tobytes())
        # no crown pixel above the shield's top edge: its first row is the ink contour across the whole width
        self.assertTrue(all(shield.getpixel((x, 0))[ALPHA] for x in range(shield.width)))
        native = icons.render(SHIELD_AT_NATIVE_SCALE)
        left, top = (native.width - shield.width) // HALF, (native.height - shield.height) // HALF
        self.assertEqual(native.crop((left, top, left + shield.width, top + shield.height)).tobytes(), shield.tobytes())

    def test_the_small_mark_uses_only_the_arms_colours(self):
        _, colors, _ = grids.parse(icons.GRID)
        arms = {pixel[:RGB] for pixel in Image.open(icons.ARMS).convert('RGBA').getdata() if pixel[ALPHA]}
        self.assertLessEqual({rgb for rgb in colors.values() if rgb}, arms)
        mark = icons.small()
        self.assertEqual(mark.size, (ICON_SMALL_SIZE, ICON_SMALL_SIZE))
        self.assertEqual(icons.render(ICON_SMALL_SIZE).tobytes(), mark.tobytes())  # drawn at 16 px, never shrunk

    def test_every_scale_is_a_whole_number_of_the_source(self):
        for side, (source, scale) in ICON_RENDERS.items():
            mark = icons.small() if source == 'small' else icons.shield()
            self.assertEqual(side, ICON_SMALL_SIZE if source == 'small' else side)
            self.assertLessEqual(mark.width * scale, side, f'{side}: the picture must fit')
            self.assertLessEqual(mark.height * scale, side, f'{side}: the picture must fit')
            image = icons.render(side)
            if source == 'shield':
                for x, y in ((0, 0), (side - 1, side - 1)):
                    self.assertEqual(image.getpixel((x, y))[ALPHA], 0, f'{side}: the canvas corner stays transparent')

    def test_the_launcher_art_stays_inside_the_round_masks_safe_zone(self):
        art = icons.tile('icon-512.png')
        side = art.width
        limit = side / HALF * ICON_SAFE_DIAMETER / ICON_ART_DIAMETER
        farthest = 0
        for y in range(side):
            for x in range(side):
                if art.getpixel((x, y)) != ICON_BACKGROUND:
                    farthest = max(farthest, math.hypot(x + HALF_PIXEL - side / HALF, y + HALF_PIXEL - side / HALF))
        self.assertGreater(farthest, 0)
        self.assertLessEqual(farthest, limit)

    def test_web_tiles_are_opaque_squares_the_manifest_names(self):
        manifest = json.loads(text('web/src/main/webapp/manifest.webmanifest'))
        named = {icon['src']: icon['sizes'] for icon in manifest['icons']}
        for name, (side, _) in ICON_TILES.items():
            with Image.open(icons.WEB_DIR / name) as image:
                self.assertEqual(image.size, (side, side))
                self.assertEqual(image.mode, 'RGB')
            self.assertEqual(named[name], f'{side}x{side}')
        self.assertEqual(sorted(icons.read_ico((icons.FAVICON).read_bytes())), sorted(ICON_FAVICON_SIZES))

    def test_the_icon_containers_hold_every_size(self):
        self.assertEqual(sorted(icons.read_ico(icons.ICO.read_bytes())), sorted(ICON_ICO_SIZES))
        self.assertEqual(sorted(icons.read_icns(icons.ICNS.read_bytes())), sorted(ICON_ICNS_TYPES))
        with Image.open(icons.PACKAGING_PNG) as image:
            self.assertEqual(image.size, (icons.ICON_PACKAGING_PNG_SIZE,) * HALF)

    def test_the_android_launcher_takes_the_web_icon_on_the_same_background(self):
        self.assertIn('web/src/main/webapp/icon-512.png', text('android/build.gradle.kts'))
        colors = text('android/src/main/res/values/colors.xml')
        self.assertIn('#%02X%02X%02X' % ICON_BACKGROUND, colors.upper().replace('#', '#'))

    def test_the_desktop_names_every_window_icon_and_each_installer_icon(self):
        launcher = text('lwjgl3/src/main/java/com/jlogicsoftware/kimeria/lwjgl3/Lwjgl3Launcher.java')
        self.assertEqual(sorted(re.findall(r'"icons/icon-(\d+)\.png"', launcher), key=int), [str(s) for s in ICON_WINDOW_SIZES])
        build = text('lwjgl3/build.gradle.kts')
        for name in (icons.ICO.name, icons.ICNS.name, icons.PACKAGING_PNG.name):
            self.assertIn(f'"{name}"', build)
        for size in ICON_WINDOW_SIZES:
            self.assertTrue(icons.window_path(size).is_file())


if __name__ == '__main__':
    unittest.main()
