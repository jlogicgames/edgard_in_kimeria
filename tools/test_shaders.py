#!/usr/bin/env python3
"""Every shader of assets/shaders compiles as GLSL ES 1.00, the language of the web and Android builds.

A broken shader does not fail the Java tests (their GL reads no source), and a broken video mode only draws nothing. Needs
glslangValidator (Debian and Ubuntu: glslang-tools; Homebrew: glslang): CI must have it, elsewhere the test is skipped without it.
The scanline formula of the CRT mode (D214) is read out of both video shaders and evaluated, with no compiler needed.
"""
import math
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
from types import SimpleNamespace
import unittest

SHADERS = Path(__file__).resolve().parent.parent / 'assets' / 'shaders'
COMPILER = shutil.which('glslangValidator')


@unittest.skipUnless(COMPILER or os.environ.get('CI'), 'glslangValidator is not installed')
class ShaderTest(unittest.TestCase):
    def compile(self, name, source):
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / name
            path.write_text('#version 100\n' + source, encoding='utf-8')
            return subprocess.run([COMPILER, str(path)], capture_output=True, text=True)

    def test_every_shader_compiles(self):
        self.assertTrue(COMPILER, 'CI has no glslangValidator: install glslang-tools')
        shaders = sorted([*SHADERS.glob('*.vert'), *SHADERS.glob('*.frag')])
        self.assertTrue(shaders)
        for shader in shaders:
            with self.subTest(shader=shader.name):
                result = self.compile(shader.name, shader.read_text(encoding='utf-8'))
                self.assertEqual(0, result.returncode, result.stdout + result.stderr)

    def test_a_broken_shader_fails(self):
        self.assertTrue(COMPILER, 'CI has no glslangValidator: install glslang-tools')
        self.assertNotEqual(0, self.compile('broken.frag', 'void main() { gl_FragColor = nothing; }').returncode)


class ScanlineTest(unittest.TestCase):
    """The brightness of each pixel row, from the GLSL itself: its arithmetic is also valid Python."""
    DEPTH = 0.25
    # Rows per line and shift, as VideoFilter.scanRows and scanShift give them, to the brightness of the rows of one line.
    LINES = {(2, 0.0): [0.75, 1.0], (3, 0.5): [0.875, 1.0, 0.875], (4, 0.5): [0.8457, 0.9810, 0.9810, 0.8457]}
    ORIGIN = 7  # of a letterboxed picture, in pixels: the text pass counts from the window's edge

    @staticmethod
    def read(name, pattern):
        found = re.findall(pattern, (SHADERS / name).read_text(encoding='utf-8'))
        if len(found) != 1:
            raise AssertionError(f'{name}: the scanline code changed, so this test no longer finds it: {pattern}')
        return found[0]

    @staticmethod
    def evaluate(expression, names):
        functions = {'mod': lambda x, y: x - y * math.floor(x / y), 'floor': math.floor, 'sin': math.sin, 'fract': lambda x: x % 1}
        return eval(expression, {'__builtins__': {}}, {**functions, **names})

    def scene(self, row, height, uniforms):
        argument = self.read('screen_effects.frag', r'c \*= scanline\((.+)\);')
        name, body = self.read('screen_effects.frag', r'float scanline\(float (\w+)\) \{\s*return (.+);')
        pixel = {'uv': SimpleNamespace(y=(row + 0.5) / height), 'uPx': SimpleNamespace(y=height), 'uRes': SimpleNamespace(y=360)}
        return self.evaluate(body, {**uniforms, name: self.evaluate(argument, pixel)})

    def text(self, row, uniforms):
        argument, body = self.read('ui_filter.frag', r'float row = (.+);\s*c \*= (.+);')
        pixel = {'gl_FragCoord': SimpleNamespace(y=self.ORIGIN + row + 0.5), 'uViewOrigin': SimpleNamespace(y=self.ORIGIN)}
        return self.evaluate(body, {**uniforms, 'row': self.evaluate(argument, {**pixel, **uniforms})})

    def test_the_scene_and_the_text_draw_the_same_lines(self):
        for (rows, shift), line in self.LINES.items():
            uniforms = {'uScan': self.DEPTH, 'uScanRows': float(rows), 'uScanShift': shift}
            height = 100 * rows + 1  # not a whole number of lines
            for row in range(height):
                with self.subTest(rows=rows, row=row):
                    self.assertAlmostEqual(line[row % rows], self.scene(row, height, uniforms), places=4)
                    self.assertAlmostEqual(line[row % rows], self.text(row, uniforms), places=4)


if __name__ == '__main__':
    unittest.main()
