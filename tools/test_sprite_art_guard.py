#!/usr/bin/env python3
import contextlib
import io
import json
from pathlib import Path
import subprocess
import sys
import struct
import tempfile
import unittest
from unittest import mock

import check_sprite_art as guard
import check_named_parameters as named_parameters


class SpriteArtGuardTest(unittest.TestCase):
    def test_source_guards_read_utf8_under_windows_legacy_default(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            java_dir = root / guard.BASE
            java_dir.mkdir(parents=True)
            tools_dir = root / 'tools'
            tools_dir.mkdir()

            # U+0141 encodes to C5 81; 0x81 is undefined in Windows cp1252.
            (java_dir / 'Unicode.java').write_bytes(
                'public class Unicode { // Ł\n int area = 5; }\n'.encode('utf-8'))
            (tools_dir / 'unicode.py').write_bytes('# Ł\nfrom PIL import Image\nvalue = 5\n'.encode('utf-8'))
            (tools_dir / 'Unicode.java').write_bytes('// Ł\nclass UnicodeTool {}\n'.encode('utf-8'))

            real_read_text = Path.read_text

            def windows_default(path, encoding=None, errors=None):
                if encoding is None:
                    encoding = 'cp1252'
                return real_read_text(path, encoding=encoding, errors=errors)

            with mock.patch.object(Path, 'read_text', windows_default):
                self.assertEqual([], guard.check(root))

                (java_dir / 'Unicode.java').write_bytes(
                    'public class Unicode { int area = 5; public void render(Batch batch) { SoftDot.region(); } // Ł\n}'.encode('utf-8'))
                issues = guard.check(root)
                self.assertTrue(any('procedural particle' in issue for issue in issues))

                with mock.patch.object(named_parameters, 'changed_lines', return_value={
                    f'{guard.BASE}Unicode.java': None,
                    'tools/unicode.py': None,
                }):
                    issues = named_parameters.check(root)

            self.assertEqual(2, len(issues))
            self.assertTrue(any('name parameter 5' in issue for issue in issues))
            self.assertTrue(any('name artwork/export parameter 5' in issue for issue in issues))

    def test_source_guard_rejects_malformed_utf8(self):
        with tempfile.TemporaryDirectory() as directory:
            java_dir = Path(directory) / guard.BASE
            java_dir.mkdir(parents=True)
            (java_dir / 'Invalid.java').write_bytes(b'public class Invalid { // \xff\n}')
            with mock.patch.object(sys, 'argv', [guard.__file__, '--root', directory]):
                with contextlib.redirect_stderr(io.StringIO()) as errors:
                    self.assertEqual(2, guard.main())
            self.assertIn('Sprite art guard could not run', errors.getvalue())

    def test_world_and_hud_are_different_png_contracts(self):
        def metadata(size, mode=3, alpha=b'\x00\xff', colors=16):
            # Metadata-only fixture, not an artwork generator.
            def chunk(name, value):
                return struct.pack('>I', len(value)) + name + value + b'\x00' * 4
            return (b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', *size, 4, mode, 0, 0, 0))
                    + chunk(b'PLTE', b'\x00' * (3 * colors)) + chunk(b'tRNS', alpha))
        self.assertFalse(guard.png_contract('torch.png', metadata((8, 16)), (8, 16), 16, 'binary'))
        self.assertTrue(guard.png_contract('torch.png', metadata((32, 32)), (8, 16), 16, 'binary'))
        self.assertTrue(guard.png_contract('torch.png', metadata((8, 16), colors=256), (8, 16), 16, 'binary'))
        self.assertTrue(guard.png_contract('torch.png', metadata((8, 16), alpha=b'\x00\x80'), (8, 16), 16, 'binary'))
        self.assertFalse(guard.png_contract('bat.png', metadata((128, 128), colors=256, alpha=b'\x00\x80'),
                                            (128, 128), 256, 'soft'))
        self.assertTrue(guard.png_contract('torch.png', metadata((8, 16), mode=6), (8, 16), 16, 'binary'))

    def test_the_map_spread_is_true_colour_without_alpha(self):
        def header(size, depth, mode):
            # Metadata-only fixture, not an artwork generator.
            ihdr = struct.pack('>IIBBBBB', *size, depth, mode, 0, 0, 0)
            return b'\x89PNG\r\n\x1a\n' + struct.pack('>I', len(ihdr)) + b'IHDR' + ihdr + b'\x00' * 4
        size = guard.MAP_SPREAD_IMAGE_SIZE
        self.assertEqual([], guard.rgb_contract('map.png', header(size, 8, 2), size))
        for data, words in ((header(size, 8, 6), 'RGB'), (header(size, 8, 3), 'RGB'), (header(size, 16, 2), 'RGB'),
                            (header((16, 16), 8, 2), 'expected native'), (b'not a picture', 'not a PNG')):
            self.assertTrue(any(words in issue for issue in guard.rgb_contract('map.png', data, size)), words)

    def test_the_map_pictures_are_registered_and_keep_their_category(self):
        def header(size, depth, mode):
            # Metadata-only fixture, not an artwork generator.
            ihdr = struct.pack('>IIBBBBB', *size, depth, mode, 0, 0, 0)
            return b'\x89PNG\r\n\x1a\n' + struct.pack('>I', len(ihdr)) + b'IHDR' + ihdr + b'\x00' * 4
        self.assertEqual([], guard.map_contracts(guard.ROOT))
        shipped = Path(guard.ROOT) / guard.MAP_IMAGE_DIR
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            target = root / guard.MAP_IMAGE_DIR
            target.mkdir(parents=True)
            for path in shipped.glob('*.png'):
                (target / path.name).write_bytes(path.read_bytes())
            self.assertEqual([], guard.map_contracts(root))
            (target / 'map-spread.png').write_bytes(header(guard.MAP_SPREAD_IMAGE_SIZE, 8, 6))   # alpha on the painting
            (target / 'map-marks.png').write_bytes(header(guard.MAP_MARKS_IMAGE_SIZE, 8, 3))     # marks without soft alpha
            (target / 'map-edgard.png').unlink()
            (target / 'map-new.png').write_bytes(header((16, 16), 8, 6))
            issues = guard.map_contracts(root)
            for name, words in (('map-spread', 'RGB'), ('map-marks', 'RGBA'), ('map-edgard', 'missing'), ('map-new', 'unregistered')):
                self.assertTrue(any(f'{name}.png' in issue and words in issue for issue in issues), (name, issues))

    def test_the_book_cut_outs_are_registered(self):
        self.assertEqual([], guard.cutout_contracts(guard.ROOT))
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            (root / guard.BOOK_CUTOUT_IMAGE_DIR).mkdir(parents=True)
            (root / guard.BOOK_CUTOUT_IMAGE_DIR / 'new.png').write_bytes(b'x')
            issues = guard.cutout_contracts(root)
            for name, words in (('items', 'missing'), ('fairy', 'missing'), ('new', 'unregistered')):
                self.assertTrue(any(f'{name}.png' in issue and words in issue for issue in issues), (name, issues))

    def test_parallax_sheets_are_registered_and_keep_their_category(self):
        def header(size, depth, mode):
            # Metadata-only fixture, not an artwork generator.
            ihdr = struct.pack('>IIBBBBB', *size, depth, mode, 0, 0, 0)
            return b'\x89PNG\r\n\x1a\n' + struct.pack('>I', len(ihdr)) + b'IHDR' + ihdr + b'\x00' * 4
        shipped = Path(guard.ROOT) / guard.PARALLAX_IMAGE_DIR
        names = {*guard.PARALLAX_LAYER_SHEETS, *guard.PARALLAX_SOFT_SHEETS}
        self.assertEqual(names, {path.stem for path in shipped.glob('*.png')})
        self.assertEqual([], guard.parallax_contracts(guard.ROOT))
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            target = root / guard.PARALLAX_IMAGE_DIR
            target.mkdir(parents=True)
            for name in names:
                (target / f'{name}.png').write_bytes((shipped / f'{name}.png').read_bytes())
            self.assertEqual([], guard.parallax_contracts(root))
            (target / 'forest-new.png').write_bytes(header((16, 16), 8, 6))
            (target / 'forest-fg.png').write_bytes(header((896, 1584), 8, 6))       # resized
            (target / 'shared-moon.png').write_bytes(header((256, 128), 8, 3))      # a soft sheet without its alpha
            (target / 'forest-far.png').write_bytes(header((256, 544), 8, 6))       # a layer sheet that is not indexed
            (target / 'forest-sky.png').unlink()
            issues = guard.parallax_contracts(root)
            for name, words in (('forest-new', 'unregistered'), ('forest-fg', 'expected native'), ('shared-moon', 'RGBA'),
                                ('forest-far', 'indexed'), ('forest-sky', 'missing')):
                self.assertTrue(any(f'{name}.png' in issue and words in issue for issue in issues), (name, issues))
            too_tall = (256, guard.PARALLAX_MAX_SIDE + 16)   # registered and exported alike, still too big a texture
            (target / 'forest-mid.png').write_bytes(header(too_tall, 8, 3))
            with mock.patch.dict(guard.PARALLAX_LAYER_SHEETS, {'forest-mid': too_tall}):
                issues = guard.parallax_contracts(root)
            self.assertTrue(any('forest-mid.png' in issue and 'texture side limit' in issue for issue in issues), issues)

    def test_rejects_original_holder_and_renamed_or_relocated_art(self):
        for path in ['entity/items/Carryable.java', 'effects/Torch.java', 'ui/NewTorch.java']:
            for name in ['renderHolder', 'render', 'paintThing']:
                code = f'public void {name}(Batch batch) {{ var p = Shaders.whiteQuad(); batch.draw(p, 0, 0, 8, 12); }}'
                self.assertTrue(guard.violations(path, code), (path, name))

    def test_particle_permission_does_not_authorize_torch_body_quads(self):
        self.assertFalse(guard.violations('effects/Torch.java', 'public void render(Batch batch) { var p = SoftDot.region(); }'))
        self.assertTrue(guard.violations('effects/Torch.java', 'public void render(Batch batch) { var p = Shaders.whiteQuad(); }'))

    def test_sprite_rendering_and_comment_text_pass(self):
        code = '''public void render(Batch batch) {
            // old renderHolder used Shaders.whiteQuad()
            String example = "new Pixmap(10, 10)";
            batch.draw(sprite, x, y, w, h);
        }'''
        self.assertFalse(guard.violations('entity/items/Torch.java', code))

    def test_sprite_guard_cannot_be_evaded_by_new_helper_names_or_shapes(self):
        for primitive in ['SoftDot.glowRegion()', 'SoftDot.discRegion()', 'new Pixmap(8, 8, format)', 'new ShapeRenderer()', 'renderer.triangle(0,0,1,1,2,2)']:
            self.assertTrue(guard.violations('entity/NewItem.java', f'private void helper() {{ {primitive}; }}'))

    def test_legitimate_gpu_storage_and_selection_ui_are_distinct(self):
        self.assertFalse(guard.violations('effects/Shaders.java', 'public static TextureRegion whiteQuad() { return new Pixmap(1, 1); }'))
        # The corner brackets (InteractionHighlight) were replaced by the fairy's authored sprites (D82); the menu
        # panel is the remaining UI-geometry permission and keeps the same distinction.
        self.assertFalse(guard.violations('ui/Overlay.java', 'private void panel() { Shaders.whiteQuad(); }'))
        self.assertTrue(guard.violations('ui/Overlay.java', 'private void objectArtwork() { Shaders.whiteQuad(); }'))
        self.assertTrue(guard.violations('ui/InteractionHighlight.java', 'private static void corners() { Shaders.whiteQuad(); }'))

    def test_offline_export_may_resize_art_but_not_paint_it(self):
        self.assertFalse(guard.python_art_violations('tools/export.py', "from PIL import Image\nim=Image.open('master.png')\nim.resize((32,32)).save('torch.png')"))
        self.assertTrue(guard.python_art_violations('tools/torch.py', "from PIL import ImageDraw as D\nD.Draw(canvas).rectangle((0,0,4,8))"))
        self.assertTrue(guard.python_art_violations('tools/torch.py', "im.putpixel((0,0), (255,0,0))"))

    def test_art_sources_may_not_paint_either(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            (root / guard.BASE).mkdir(parents=True)
            source = root / 'art/parallax/near/stamp.py'
            source.parent.mkdir(parents=True)
            source.write_text('canvas = [row for row in rows]\n')
            self.assertEqual([], guard.check(root))
            source.write_text('canvas.putpixel((0, 0), colour)\n')
            (source.parent / 'Paint.java').write_text('class Paint { void run() { g.fillRect(0, 0, 4, 8); } }')
            result = subprocess.run([sys.executable, guard.__file__, '--root', directory, '--hook'],
                input='{}', text=True, capture_output=True)
            self.assertEqual(2, result.returncode, result.stderr)
            self.assertIn('art/parallax/near/stamp.py:1', result.stderr)
            self.assertIn('art/parallax/near/Paint.java:1', result.stderr)

    PROCEDURAL = ("import numpy as np\nfrom PIL import Image\n"
                  "x, y = np.meshgrid(np.arange(8), np.arange(8))\nImage.fromarray((x * y).astype('uint8')).save('shield.png')\n")
    EXPORT_ONLY = "import numpy as np\nfrom PIL import Image\nim = Image.open('master.png')\nim.resize((32, 32)).save('torch.png')\n"

    def test_a_numeric_render_is_procedural_art_even_without_imagedraw_or_putpixel(self):
        self.assertTrue(guard.is_procedural_render(self.PROCEDURAL))
        self.assertTrue(guard.is_procedural_render("import numpy\nfrom PIL import Image\ny, x = numpy.mgrid[0:8, 0:8]\n"))
        self.assertFalse(guard.is_procedural_render(self.EXPORT_ONLY), 'a resize or quantize of authored art is not a render')
        self.assertFalse(guard.is_procedural_render("import numpy as np\nx, y = np.meshgrid(np.arange(8), np.arange(8))\n"),
                         'a grid with no picture library is a measurement')
        self.assertFalse(guard.python_art_violations('tools/new_shield.py', self.PROCEDURAL), 'the old ban does not see it')

    def test_the_numpy_broadcast_grid_and_other_picture_writers_are_procedural_too(self):
        broadcast = "import numpy as np\nfrom PIL import Image\nx = np.arange(8)[None, :]\ny = np.arange(8)[:, None]\n"
        self.assertTrue(guard.is_procedural_render(broadcast), 'np.arange(n)[None, :] is a grid')
        self.assertTrue(guard.is_procedural_render(broadcast.replace('[None, :]', '[np.newaxis, :]')))
        self.assertTrue(guard.is_procedural_render(broadcast.replace('np.arange(8)[:, None]', 'np.linspace(0, 1, 8)[:, None]')))
        self.assertTrue(guard.is_procedural_render("import numpy as np\nfrom numpy import indices\nimport imageio\ny, x = indices((8, 8))\n"),
                        'a grid with imageio as the writer')
        self.assertTrue(guard.is_procedural_render("import numpy as np\nimport cv2\ny, x = np.indices((8, 8))\n"))
        self.assertTrue(guard.is_procedural_render("import numpy as np\nfrom numpy import meshgrid as grid\nfrom PIL import Image\ngrid(1, 2)\n"))
        self.assertFalse(guard.is_procedural_render("import numpy as np\nimport imageio\nx = np.arange(8)\nrows = x[:, :3]\n"),
                         'a plain range, or a slice with no None axis, is no grid')
        self.assertFalse(guard.is_procedural_render("import numpy as np\nfrom PIL import Image\nm = np.zeros((4, 4))\nn = m[None, :]\n"),
                         'a new axis on an array that is not a numpy range is no grid')

    def test_a_pixel_write_computed_from_loop_counters_is_procedural_without_numpy(self):
        computed = ("from PIL import Image\nim = Image.new('RGB', (8, 8))\npx = im.load()\n"
                    "for y in range(8):\n    for x in range(8):\n        px[x, y] = (x * 32, y * 32, 0)\n")
        self.assertTrue(guard.is_procedural_render(computed))
        self.assertTrue(guard.is_procedural_render(computed.replace('px[x, y] = (x', 'px[x, y] += (x')))
        copy = computed.replace('(x * 32, y * 32, 0)', 'src[x, y]')
        self.assertFalse(guard.is_procedural_render(copy), 'copying a pixel of authored art is an export')
        authored = ("from PIL import Image\nim = Image.new('RGB', (8, 8))\npixels = im.load()\nfor y, row in enumerate(rows):\n"
                    "    for x, char in enumerate(row):\n        pixels[x, y] = colors[char] + (255,)\n")
        self.assertFalse(guard.is_procedural_render(authored), 'a character grid of authored art is an export')
        self.assertFalse(guard.is_procedural_render(computed.replace('px = im.load()', 'px = {}')), 'only a loaded pixel-access object counts')

    def test_a_name_or_variable_called_indices_is_not_a_grid(self):
        harmless = ("import numpy as np\nfrom PIL import Image\nindices = np.argmin(palette, axis=1)\nim = Image.fromarray(indices)\n"
                    "ids = result.indices\nnp.take(palette, indices)\n")
        self.assertFalse(guard.is_procedural_render(harmless), 'the exporter an imagegen master would need')
        self.assertFalse(guard.is_procedural_render("import numpy as np\nfrom PIL import Image\nimg = np.asarray(Image.open('m.png'))\n"
                                                    "out = np.asarray(frame)[::2, ::2]\n"))

    def test_the_whole_repository_has_no_procedural_script(self):
        found = [path.relative_to(guard.ROOT).as_posix() for name in guard.EXPORT_DIRS for path in sorted((guard.ROOT / name).rglob('*.py'))
                 if guard.is_procedural_render(path.read_text(encoding='utf-8'), str(path))]
        self.assertEqual([], found, 'the loading screen arms are hand-typed pixel art now; no script paints')

    # A scratch registry entry: the mechanism stays although the shipped registry is empty.
    SCRATCH = 'tools/scratch_render.py'

    def scratch_registry(self):
        return {self.SCRATCH: {'decision': 'D1', 'outputs': ('art/scratch-master.png', 'assets/images/ui/scratch.png'),
                               'native_excluded': ('images/ui/scratch.png',), 'reason': 'x' * guard.MIN_REASON_CHARS}}

    def test_a_new_procedural_art_script_fails_unless_it_is_listed(self):
        self.assertEqual({}, guard.ART_SCRIPT_EXCEPTIONS, 'no procedural script is allowed today')
        self.assertTrue(guard.procedural_script_violations('tools/new_shield.py', self.PROCEDURAL))
        self.assertTrue(guard.procedural_script_violations('tools/loading_arms.py', self.PROCEDURAL), 'the old exception is gone')
        self.assertFalse(guard.procedural_script_violations('tools/new_shield.py', self.EXPORT_ONLY))
        registry = self.scratch_registry()
        self.assertFalse(guard.procedural_script_violations(self.SCRATCH, self.PROCEDURAL, registry))
        self.assertTrue(guard.procedural_script_violations('tools/scratch_render2.py', self.PROCEDURAL, registry),
                        'an exception is one exact path')
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            (root / guard.BASE).mkdir(parents=True)
            script = root / 'tools/new_shield.py'
            script.parent.mkdir()
            script.write_text(self.PROCEDURAL)
            issues = guard.check(root)
            self.assertTrue(any('tools/new_shield.py' in issue and 'pixel grid' in issue for issue in issues), issues)
            script.write_text(self.EXPORT_ONLY)
            self.assertEqual([], guard.check(root))
            nested = root / 'art/loading/other.py'
            nested.parent.mkdir(parents=True)
            nested.write_text(self.PROCEDURAL)
            self.assertTrue(any('art/loading/other.py' in issue for issue in guard.check(root)))

    def test_the_shipped_registry_is_empty_and_true(self):
        self.assertEqual({}, guard.ART_SCRIPT_EXCEPTIONS)
        self.assertEqual([], guard.exception_registry_issues(guard.ROOT))
        self.assertFalse((guard.ROOT / 'tools/loading_arms.py').exists(), 'the procedural loading arms script is retired')

    def test_an_unlisted_two_pool_subclass_fails(self):
        rat = 'public final class RatFx extends TwoPoolFx { }'
        self.assertTrue(guard.violations('effects/RatFx.java', rat))
        self.assertFalse(guard.violations('effects/OwlFx.java', 'public final class OwlFx extends TwoPoolFx { }'))
        self.assertFalse(guard.violations('effects/RatFx.java', '// extends TwoPoolFx in a comment\nclass RatFx { }'))

    def test_a_nested_qualified_or_anonymous_two_pool_subclass_fails(self):
        owl = 'effects/OwlFx.java'
        self.assertTrue(guard.violations(owl, 'public final class OwlFx extends TwoPoolFx { static class Inner extends TwoPoolFx { } }'))
        self.assertTrue(guard.violations(owl, 'public final class OwlFx extends TwoPoolFx { static class Inner { } }'))
        self.assertTrue(guard.violations('effects/RatFx.java', 'class RatFx extends com.jlogicsoftware.kimeria.effects.TwoPoolFx { }'))
        self.assertTrue(guard.violations('effects/Other.java', 'class Other { Object o = new TwoPoolFx(1, 2, 3L, 4L) { }; }'))
        self.assertTrue(guard.violations(owl, 'public final class OwlFx extends TwoPoolFx { Object o = new TwoPoolFx(1, 2, 3L, 4L) { }; }'))

    def test_the_shipped_two_pool_registry_is_true(self):
        self.assertEqual([], guard.two_pool_registry_issues(guard.ROOT))
        self.assertEqual(11, len(guard.TWO_POOL_SUBCLASSES))

    def test_a_stale_or_unargued_two_pool_entry_fails(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            (root / guard.BASE / 'effects').mkdir(parents=True)
            (root / guard.BASE / 'effects/RatFx.java').write_text('class RatFx { }')
            issues = guard.two_pool_registry_issues(root, {'effects/RatFx.java': 'short', 'effects/GoneFx.java': 'x' * guard.MIN_REASON_CHARS})
            self.assertEqual(3, len(issues), issues)

    def test_a_stale_or_unargued_exception_entry_fails(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            (root / 'tools').mkdir()
            (root / 'tools/gone.py').write_text(self.EXPORT_ONLY)
            (root / 'tools/fresh.py').write_text(self.PROCEDURAL.replace("'shield.png'", "'fresh.png'"))
            (root / 'fresh.png').write_bytes(b'')
            argument = 'x' * guard.MIN_REASON_CHARS
            registry = {
                'tools/missing.py': {'decision': 'D1', 'outputs': (), 'reason': argument},
                'tools/gone.py': {'decision': 'D1', 'outputs': (), 'reason': argument},        # no longer a render
                'tools/fresh.py': {'decision': '', 'outputs': ('fresh.png', 'absent.png'), 'reason': 'web only'},
            }
            issues = guard.exception_registry_issues(root, registry)
            for path, words in (('tools/missing.py', 'missing'), ('tools/gone.py', 'no longer'), ('tools/fresh.py', 'what the picture carries'),
                                ('tools/fresh.py', 'absent.png is missing')):
                self.assertTrue(any(path in issue and words in issue for issue in issues), (path, words, issues))

    def test_a_listed_picture_must_stay_out_of_the_native_builds(self):
        registry = self.scratch_registry()
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            for build in guard.NATIVE_BUILD_FILES:
                (root / build).parent.mkdir(parents=True, exist_ok=True)
                (root / build).write_text('resources.exclude("images/ui/scratch.png")')
            (root / 'tools').mkdir()
            for output in registry[self.SCRATCH]['outputs']:
                (root / output).parent.mkdir(parents=True, exist_ok=True)
                (root / output).write_bytes(b'')
            (root / self.SCRATCH).write_text(self.PROCEDURAL + "# scratch-master.png scratch.png\n")
            self.assertEqual([], guard.exception_registry_issues(root, registry))
            (root / 'android/build.gradle.kts').write_text('exclude("**/.DS_Store")')
            issues = guard.exception_registry_issues(root, registry)
            self.assertTrue(any('android/build.gradle.kts' in issue and 'native build' in issue for issue in issues), issues)

    # No shipped picture is web only since #921; the guard itself is checked with a registered scratch picture.
    WEB_ASSET = 'images/ui/web-only-scratch.png'
    WEB_ASSETS = {WEB_ASSET: 'a scratch picture'}

    def native_root(self, directory, builds=None):
        """A scratch root holding the three build files (`builds` overrides a file's text), each leaving the web-only shield out."""
        root = Path(directory)
        for build in guard.NATIVE_BUILD_FILES:
            (root / build).parent.mkdir(parents=True, exist_ok=True)
            (root / build).write_text((builds or {}).get(build, f'resources.exclude("{self.WEB_ASSET}")'))
        return root

    def test_a_web_only_picture_every_build_leaves_out_passes(self):
        with tempfile.TemporaryDirectory() as directory:
            self.assertEqual([], guard.web_only_asset_issues(self.native_root(directory), self.WEB_ASSETS))

    def test_a_comment_that_names_the_picture_is_not_an_exclude(self):
        asset = f'"{self.WEB_ASSET}"'
        for comment in (f'// {self.WEB_ASSET} is web only\nexclude("**/.DS_Store")', f'/* resources.exclude({asset}) */',
                        f'// resources.exclude({asset})\nexclude("**/*.tiled-session", "**/*.tiled-project")',
                        f'val kept = {asset}\nexclude("**/.DS_Store")'):
            with tempfile.TemporaryDirectory() as directory:
                root = self.native_root(directory, {'android/build.gradle.kts': comment})
                issues = guard.web_only_asset_issues(root, self.WEB_ASSETS)
                self.assertTrue(any('android/build.gradle.kts' in issue and 'exclude' in issue for issue in issues), (comment, issues))

    def test_removing_the_picture_from_an_exclude_call_fails_and_real_calls_pass(self):
        listed = f'exclude("**/.DS_Store", "**/*.tiled-session", "**/*.tiled-project", "{self.WEB_ASSET}")  // the web screen'
        with tempfile.TemporaryDirectory() as directory:
            root = self.native_root(directory, {'android/build.gradle.kts': listed, 'core/build.gradle.kts':
                                                f'// web only\nresources.exclude("{self.WEB_ASSET}")\n'})
            self.assertEqual([], guard.web_only_asset_issues(root, self.WEB_ASSETS), 'a glob with /* inside a string is not a comment')
            (root / 'android/build.gradle.kts').write_text(listed.replace(f', "{self.WEB_ASSET}"', '') + f'\n// {self.WEB_ASSET}\n')
            issues = guard.web_only_asset_issues(root, self.WEB_ASSETS)
            self.assertTrue(any('android/build.gradle.kts' in issue and 'exclude' in issue for issue in issues), issues)

    def test_a_missing_build_file_is_reported_not_a_crash(self):
        with tempfile.TemporaryDirectory() as directory:
            root = self.native_root(directory)
            (root / 'lwjgl3/build.gradle.kts').unlink()
            issues = guard.web_only_asset_issues(root, self.WEB_ASSETS)
            self.assertTrue(any('lwjgl3/build.gradle.kts' in issue and 'missing' in issue for issue in issues), issues)

    def test_the_real_build_files_leave_the_picture_out_with_a_call(self):
        for asset in guard.WEB_ONLY_ASSETS:
            for build in guard.NATIVE_BUILD_FILES:
                code = guard.code_without_comments((guard.ROOT / build).read_text(encoding='utf-8'))
                self.assertTrue(guard.build_excludes(code, asset), (build, asset))
        self.assertEqual([], guard.web_only_asset_issues(guard.ROOT))

    def drawing_root(self, directory, source, exclude):
        """A scratch root with one picture, one note, one core source and three build files holding `exclude`."""
        root = self.native_root(directory, {build: exclude for build in guard.NATIVE_BUILD_FILES})
        for relative, text in (('assets/images/ui/closed-book.png', ''), ('assets/images/ui/README.md', ''),
                               (guard.CORE_SOURCES + '/Screen.java', source)):
            (root / relative).parent.mkdir(parents=True, exist_ok=True)
            (root / relative).write_text(text)
        return root

    def test_a_picture_the_shared_code_names_must_be_in_every_native_build(self):
        for source in ('String ART = "images/ui/closed-book.png";', 'String art = "images/ui/closed-" + name + ".png";',
                       'String art = folder + "closed-book.png";'):
            for exclude in ('resources.exclude("images/ui/closed-book.png")', 'exclude("**/.DS_Store", "**/closed-*.png")',
                            'exclude("images/ui/**")'):
                with tempfile.TemporaryDirectory() as directory:
                    issues = guard.native_missing_asset_issues(self.drawing_root(directory, source, exclude))
                    self.assertEqual(len(guard.NATIVE_BUILD_FILES), len(issues), (source, exclude, issues))
                    self.assertIn('images/ui/closed-book.png', issues[0])

    def test_leaving_out_what_no_shared_code_names_passes(self):
        for source, exclude in (('// "images/ui/closed-book.png" is the web screen\n', 'exclude("images/ui/closed-book.png")'),
                                ('String ART = "images/ui/open-book.png";', 'exclude("images/ui/closed-book.png")'),
                                ('String ART = "images/ui/closed-book.png";', 'exclude("**/.DS_Store", "images/ui/README.md")'),
                                ('String ART = "images/ui/closed-book.png";', '// exclude("images/ui/closed-book.png")')):
            with tempfile.TemporaryDirectory() as directory:
                self.assertEqual([], guard.native_missing_asset_issues(self.drawing_root(directory, source, exclude)), (source, exclude))

    def test_the_real_native_builds_carry_every_picture_the_shared_code_names(self):
        self.assertEqual([], guard.native_missing_asset_issues(guard.ROOT))

    def test_hook_checks_real_files_written_by_any_tool_and_blocks_finish(self):
        with tempfile.TemporaryDirectory() as directory:
            source = Path(directory) / guard.BASE / 'entity/items/Bad.java'
            source.parent.mkdir(parents=True)
            source.write_text('public void render(Batch b) { b.draw(SoftDot.region(), 0, 0, 5, 5); }')
            for event in ['Stop', 'PostToolUse']:
                result = subprocess.run([sys.executable, guard.__file__, '--root', directory, '--hook'],
                    input=json.dumps({'hook_event_name': event, 'tool_name': 'Bash'}), text=True, capture_output=True)
                self.assertEqual(2, result.returncode)
                self.assertIn('entity/items/Bad.java', result.stderr)
            source.write_text('public void render(Batch b) { b.draw(sprite, 0, 0, 5, 5); }')
            result = subprocess.run([sys.executable, guard.__file__, '--root', directory, '--hook'],
                input='{"hook_event_name":"Stop"}', text=True, capture_output=True)
            self.assertEqual(0, result.returncode)
            self.assertEqual({}, json.loads(result.stdout))


if __name__ == '__main__':
    unittest.main()
