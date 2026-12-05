#!/usr/bin/env python3
"""Check that a jpackage macOS .app carries the shield icon its Info.plist names (D187, #820).

A bundle's Dock icon comes from Info.plist CFBundleIconFile, resolved in Contents/Resources. This gate fails when the
key is missing, the named file is absent, it is not an .icns, or it is not byte-for-byte lwjgl3/packaging/kimeria.icns
(the one icon that tools/icon_sprites.py exports). It cannot see the Dock itself; a bare process (run from source, the
jar) has no bundle and gets its icon from lwjgl3's MacDockIcon at runtime instead.

Usage: python3 tools/check_mac_app_icon.py <path to the .app>
"""

from __future__ import annotations

import plistlib
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SOURCE_ICNS = ROOT / "lwjgl3" / "packaging" / "kimeria.icns"
ICNS_MAGIC = b"icns"


def check_app(app: Path, source: Path = SOURCE_ICNS) -> list[str]:
    """Return the problems of the .app's icon, empty when it carries the shield its Info.plist names."""
    plist_path = app / "Contents" / "Info.plist"
    if not plist_path.is_file():
        return [f"{plist_path} is missing: not a macOS .app bundle"]
    with plist_path.open("rb") as handle:
        info = plistlib.load(handle)
    name = info.get("CFBundleIconFile")
    if not name:
        return [f"{plist_path} has no CFBundleIconFile, so the Dock shows the generic tile"]
    # Launch Services adds the extension when the key has none.
    file = app / "Contents" / "Resources" / (name if name.endswith(".icns") else name + ".icns")
    if not file.is_file():
        return [f"Info.plist names {name!r} but {file} does not exist"]
    data = file.read_bytes()
    if data[:4] != ICNS_MAGIC:
        return [f"{file} is not an .icns file"]
    if data != source.read_bytes():
        return [f"{file} differs from {source.relative_to(ROOT)}: the .app carries another icon than the shield with the sun"]
    return []


def main(argv: list[str]) -> int:
    if len(argv) != 2:
        print(__doc__, file=sys.stderr)
        return 2
    problems = check_app(Path(argv[1]))
    for problem in problems:
        print(f"mac app icon: {problem}", file=sys.stderr)
    if problems:
        return 1
    print(f"mac app icon: {argv[1]} carries kimeria.icns and Info.plist names it")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
