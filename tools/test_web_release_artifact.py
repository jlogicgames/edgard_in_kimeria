from __future__ import annotations

import hashlib
import tempfile
import unittest
from pathlib import Path

import tmx
from check_web_release_artifact import REQUIRED_RUNTIME_FILES, level_files, validate_release_artifact


MOBILE_HEAD = (
    '<meta name="viewport" content="width=device-width, user-scalable=no">'
    '<meta name="apple-mobile-web-app-capable" content="yes">'
    '<meta name="apple-mobile-web-app-status-bar-style" content="black">'
    '<link rel="manifest" href="manifest.webmanifest"><link rel="apple-touch-icon" href="apple-touch-icon.png">'
    '<style>body { height: 100dvh; }</style>'
    '<title>Edgard in Kimeria</title><meta name="description" content="d">'
    '<meta property="og:title" content="t"><meta property="og:description" content="d">'
    '<meta property="og:image" content="https://example.test/og-image.png">'
    '<meta name="twitter:card" content="summary_large_image">'
)


class WebReleaseArtifactTest(unittest.TestCase):
    def setUp(self) -> None:
        self.temp_dir = tempfile.TemporaryDirectory()
        self.root = Path(self.temp_dir.name)
        for relative in REQUIRED_RUNTIME_FILES:
            path = self.root / relative
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(b"runtime")
        app = "".join(f'"i:b:/{file.removeprefix("assets/")}:1:1"' for file in REQUIRED_RUNTIME_FILES if file.endswith(".tmx"))
        (self.root / "app.js").write_text(app, encoding="utf-8")
        digest = hashlib.sha256(app.encode()).hexdigest()
        (self.root / "index.html").write_text(
            MOBILE_HEAD + f'<link rel="icon" href="favicon.ico"><script src="app.js?v={digest}"></script>', encoding="utf-8")
        (self.root / "scripts/howler.js").write_text("/*! MIT License */\n", encoding="utf-8")

    def tearDown(self) -> None:
        self.temp_dir.cleanup()

    def test_accepts_runtime_assets_and_preserved_license_notice(self) -> None:
        self.assertEqual([], validate_release_artifact(self.root))

    def test_rejects_missing_runtime_map_or_localization(self) -> None:
        maps = [file for file in REQUIRED_RUNTIME_FILES if file.endswith(".tmx")]
        for file in (maps[0], maps[-1]):
            (self.root / file).unlink()
        (self.root / "assets/localization/uk.json").unlink()
        errors = validate_release_artifact(self.root)
        self.assertIn(f"missing required runtime file: {maps[0]}", errors)
        self.assertIn(f"missing required runtime file: {maps[-1]}", errors)
        self.assertIn("missing required runtime file: assets/localization/uk.json", errors)

    def test_a_level_of_room_maps_needs_its_list_rooms_caves_and_backdrop(self) -> None:
        def room(kind, name, first):
            return "".join(f'<object id="{first + i}" type="{marker}" name="{name}"/>' for i, marker in enumerate((kind, *tmx.ROOM_MARKERS[kind])))

        with tempfile.TemporaryDirectory() as folder:
            tiles = Path(folder)
            (tiles / "wood").mkdir()
            (tiles / "wood-1.level").write_text("room glade\n", encoding="utf-8")
            glade = '<map><objectgroup name="Rooms">' + room("Room", "glade", 1) + '<object id="9" type="DecoyPortal" name="den"/></objectgroup></map>'
            (tiles / "wood/glade.tmx").write_text(glade, encoding="utf-8")
            (tiles / "wood/den.tmx").write_text('<map><objectgroup name="Rooms">' + room("SideRoom", "den", 10) + "</objectgroup></map>", encoding="utf-8")
            (tiles / "wood/backdrop.tmx").write_text("<map/>", encoding="utf-8")
            found = level_files(tiles)
        self.assertEqual(tuple(f"assets/tiles/{name}" for name in ("wood-1.level", "wood/backdrop.tmx", "wood/den.tmx", "wood/glade.tmx")), found)

    def test_rejects_debug_editor_os_and_server_payloads(self) -> None:
        forbidden = (
            "app.js.map",
            "app.teavmdbg",
            "assets/tiles/level.tiled-session",
            "assets/tiles/.DS_Store",
            "WEB-INF/web.xml",
            "scripts/devserver/bootstrap.js",
            "assets/images/ui/boss/README.md",
        )
        for relative in forbidden:
            path = self.root / relative
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(b"unexpected")
        errors = validate_release_artifact(self.root)
        for relative in forbidden:
            self.assertTrue(any(relative in error for error in errors), relative)

    def test_preserves_license_and_notice_markdown(self) -> None:
        for relative in ("LICENSE.md", "NOTICE.md", "assets/LICENSE.md", "assets/README.md"):
            path = self.root / relative
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text("third-party license notice", encoding="utf-8")
        self.assertEqual([], validate_release_artifact(self.root))

    def test_rejects_index_without_mobile_metadata(self) -> None:
        (self.root / "index.html").write_text(
            '<link rel="icon" href="favicon.ico"><script src="app.js"></script>', encoding="utf-8")
        errors = validate_release_artifact(self.root)
        for needle in ("apple-mobile-web-app-capable", 'rel="manifest"', "apple-touch-icon", "user-scalable=no", "100dvh",
                       "<title>Edgard in Kimeria</title>", "og:title", "og:description", "og:image", "summary_large_image"):
            self.assertTrue(any(needle in error for error in errors), needle)

    def test_rejects_missing_manifest_asset_and_relative_icon(self) -> None:
        (self.root / "app.js").write_text('"i:b:/tiles/missing.tiled-project:1:1"', encoding="utf-8")
        (self.root / "index.html").write_text("<head></head>", encoding="utf-8")
        errors = validate_release_artifact(self.root)
        self.assertIn("manifest references missing asset: assets/tiles/missing.tiled-project", errors)
        self.assertIn("index.html must reference the relative favicon.ico", errors)

    def test_rejects_stale_script_version(self) -> None:
        (self.root / "app.js").write_text('"i:b:/tiles/forest/forest-entry.tmx:2:1"', encoding="utf-8")
        self.assertIn("index.html must reference app.js with its SHA-256 version", validate_release_artifact(self.root))

    def test_rejects_missing_howler_license_notice(self) -> None:
        (self.root / "scripts/howler.js").write_text("// bundled runtime\n", encoding="utf-8")
        self.assertIn("howler.js MIT license notice is missing", validate_release_artifact(self.root))


if __name__ == "__main__":
    unittest.main()
