#!/usr/bin/env python3
"""Every shader of assets/shaders compiles as GLSL ES 1.00, the language of the web and Android builds.

A broken shader does not fail the Java tests (their GL reads no source), and a broken video mode only draws nothing. Needs
glslangValidator (Debian and Ubuntu: glslang-tools; Homebrew: glslang): CI must have it, elsewhere the test is skipped without it.
"""
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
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


if __name__ == '__main__':
    unittest.main()
