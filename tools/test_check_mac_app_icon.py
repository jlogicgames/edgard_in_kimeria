import plistlib
import tempfile
import unittest
from pathlib import Path

import check_mac_app_icon as gate


class CheckMacAppIconTest(unittest.TestCase):
    def make_app(self, root: Path, icon_key=gate.SOURCE_ICNS.name, icon_bytes=None) -> Path:
        app = root / "Kimeria.app"
        (app / "Contents" / "Resources").mkdir(parents=True)
        info = {"CFBundleExecutable": "kimeria"}
        if icon_key is not None:
            info["CFBundleIconFile"] = icon_key
        with (app / "Contents" / "Info.plist").open("wb") as handle:
            plistlib.dump(info, handle)
        if icon_bytes is not False:
            (app / "Contents" / "Resources" / gate.SOURCE_ICNS.name).write_bytes(
                gate.SOURCE_ICNS.read_bytes() if icon_bytes is None else icon_bytes)
        return app

    def test_the_shipped_icns_is_an_icns(self):
        self.assertEqual(gate.ICNS_MAGIC, gate.SOURCE_ICNS.read_bytes()[:4])

    def test_an_app_with_the_shield_passes(self):
        with tempfile.TemporaryDirectory() as tmp:
            self.assertEqual([], gate.check_app(self.make_app(Path(tmp))))

    def test_a_key_without_the_extension_resolves_like_launch_services(self):
        with tempfile.TemporaryDirectory() as tmp:
            self.assertEqual([], gate.check_app(self.make_app(Path(tmp), icon_key="kimeria")))

    def test_a_missing_key_fails(self):
        with tempfile.TemporaryDirectory() as tmp:
            problems = gate.check_app(self.make_app(Path(tmp), icon_key=None))
            self.assertEqual(1, len(problems))
            self.assertIn("CFBundleIconFile", problems[0])

    def test_a_named_file_that_is_absent_fails(self):
        with tempfile.TemporaryDirectory() as tmp:
            problems = gate.check_app(self.make_app(Path(tmp), icon_bytes=False))
            self.assertEqual(1, len(problems))
            self.assertIn("does not exist", problems[0])

    def test_a_file_that_is_not_an_icns_fails(self):
        with tempfile.TemporaryDirectory() as tmp:
            problems = gate.check_app(self.make_app(Path(tmp), icon_bytes=b"\x89PNG not an icns"))
            self.assertEqual(1, len(problems))
            self.assertIn("not an .icns", problems[0])

    def test_another_icon_than_the_shield_fails(self):
        with tempfile.TemporaryDirectory() as tmp:
            problems = gate.check_app(self.make_app(Path(tmp), icon_bytes=b"icns" + b"\x00" * 16))
            self.assertEqual(1, len(problems))
            self.assertIn("another icon", problems[0])

    def test_a_directory_that_is_not_an_app_fails(self):
        with tempfile.TemporaryDirectory() as tmp:
            self.assertEqual(1, len(gate.check_app(Path(tmp) / "Nope.app")))


if __name__ == "__main__":
    unittest.main()
