#!/usr/bin/env python3
"""Validate the exact static web directory uploaded to GitHub Pages."""

from __future__ import annotations

import argparse
import gzip
import hashlib
import re
import sys
from pathlib import Path

import tmx


def level_files(tiles: Path = tmx.TILES) -> tuple[str, ...]:
    """Every file a level is loaded from (#977): its long map, or its list, its room maps and its world's backdrop."""
    files = set()
    for name in tmx.level_names(tiles):
        maps = tmx.level_maps(name, tiles)
        files.update(maps)
        if (tiles / f"{name}.level").exists():
            files.update((tiles / f"{name}.level", maps[0].with_name(f"{tmx.BACKDROP}.tmx")))
    return tuple(sorted(f"assets/tiles/{path.relative_to(tiles).as_posix()}" for path in files))


REQUIRED_RUNTIME_FILES = (
    "index.html",
    "app.js",
    "favicon.ico",
    "manifest.webmanifest",
    "apple-touch-icon.png",
    "icon-512.png",
    "og-image.png",
    "scripts/gdx.wasm.js",
    "scripts/howler.js",
    "assets/audio/main_menu.mp3",
    "assets/fonts/generated/KimeriaChip-12.fnt",
    "assets/fonts/generated/KimeriaChip-12.png",
    "assets/fonts/generated/KimeriaChip-24.fnt",
    "assets/fonts/generated/KimeriaChip-24.png",
    "assets/fonts/LioraChip10x12_261101.ttf",
    "assets/fonts/LioraChip10x12-OFL.md",
    "assets/images/hero/hero-right.png",
    "assets/images/hero/hero-left.png",
    "assets/images/hero/hero-ladder.png",
    "assets/localization/en.json",
    "assets/localization/de.json",
    "assets/localization/pl.json",
    "assets/localization/uk.json",
    "assets/localization/be.json",
    "assets/tiles/ForestTerrain.tsx",
    "assets/wind/forest-spots.txt",
    *level_files(),
)

FORBIDDEN_SUFFIXES = {
    ".class",
    ".java",
    ".map",
    ".tiled-project",
    ".tiled-session",
    ".teavmdbg",
    ".debug",
}


def validate_release_artifact(root: Path) -> list[str]:
    errors: list[str] = []
    if not root.is_dir():
        return [f"release artifact directory does not exist: {root}"]

    files = sorted(path for path in root.rglob("*") if path.is_file())
    relative_paths = {path.relative_to(root).as_posix() for path in files}
    for required in REQUIRED_RUNTIME_FILES:
        if required not in relative_paths:
            errors.append(f"missing required runtime file: {required}")

    for path in files:
        relative = path.relative_to(root)
        parts = relative.parts
        if path.name == ".DS_Store":
            errors.append(f"OS metadata must not be uploaded: {relative}")
        if path.suffix.lower() in FORBIDDEN_SUFFIXES:
            errors.append(f"non-runtime source/debug/editor file must not be uploaded: {relative}")
        if any(part.lower() in {"web-inf", "dev-server", "devserver", "livereload", "live-reload"} for part in parts):
            errors.append(f"server or development payload must not be uploaded: {relative}")
        if relative.as_posix() == "assets/images/ui/boss/README.md":
            errors.append(f"authoring documentation must not be uploaded as a runtime asset: {relative}")

    index = root / "index.html"
    if index.is_file():
        html = index.read_text(encoding="utf-8")
        # #226: the metadata iOS reads from the static page for Add to Home Screen, and the visible-viewport height.
        for needle, why in (
            ('name="apple-mobile-web-app-capable" content="yes"', "standalone home-screen mode"),
            ('name="apple-mobile-web-app-status-bar-style"', "status bar style"),
            ('rel="manifest" href="manifest.webmanifest"', "web app manifest"),
            ('rel="apple-touch-icon" href="apple-touch-icon.png"', "home-screen icon"),
            ("user-scalable=no", "no pinch-zoom"),
            ("height: 100dvh", "visible-viewport height (100vh hides half the game under iOS toolbars)"),
            ("<title>Edgard in Kimeria</title>", "a readable page title (the link preview and the tab show it)"),
            ('name="description"', "a page description"),
            ('property="og:title"', "a link-preview title"),
            ('property="og:description"', "a link-preview description"),
            ('property="og:image" content="https://', "a link-preview image at an absolute URL (LinkedIn ignores a relative one)"),
            ('name="twitter:card" content="summary_large_image"', "a large link-preview card"),
        ):
            if needle not in html:
                errors.append(f"index.html must declare {why}: {needle}")
    if index.is_file() and not re.search(r'<link\s+rel="icon"\s+href="favicon\.ico"', index.read_text(encoding="utf-8")):
        errors.append("index.html must reference the relative favicon.ico")

    app = root / "app.js"
    if app.is_file():
        if index.is_file():
            digest = hashlib.sha256(app.read_bytes()).hexdigest()
            if f'src="app.js?v={digest}"' not in index.read_text(encoding="utf-8"):
                errors.append("index.html must reference app.js with its SHA-256 version")
        entries = re.findall(r'"i:b:/([^"\n:]+):\d+:\d+"', app.read_text(encoding="utf-8"))
        if not entries:
            errors.append("embedded internal asset manifest is missing")
        for entry in entries:
            if f"assets/{entry}" not in relative_paths:
                errors.append(f"manifest references missing asset: assets/{entry}")

    howler = root / "scripts/howler.js"
    if howler.is_file() and "MIT License" not in howler.read_text(encoding="utf-8", errors="replace")[:512]:
        errors.append("howler.js MIT license notice is missing")

    if not errors:
        raw_bytes = sum(path.stat().st_size for path in files)
        gzip_bytes = sum(len(gzip.compress(path.read_bytes(), compresslevel=9, mtime=0)) for path in files)
        print(
            f"Web release artifact passed: {len(files)} files, "
            f"{raw_bytes} raw bytes, {gzip_bytes} per-file gzip bytes."
        )
    return errors


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.parse_args()
    repo_root = Path(__file__).resolve().parents[1]
    upload_directory = repo_root / "web/build/dist/js/release/webapp"
    errors = validate_release_artifact(upload_directory)
    if errors:
        for error in errors:
            print(f"ERROR: {error}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
