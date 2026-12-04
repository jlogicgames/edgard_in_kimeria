#!/usr/bin/env python3
"""The app icon (#785, D186): one source, every platform's icon exported from it.

The picture is the Kimeria shield with the sun. Its sources are the hand-drawn 16 px mark in `art/icon/icon.grid` and the arms' own
shield (the rows of `art/heraldry/kimeria-arms.png` under the crown); every icon is a whole-number nearest-neighbour scale of one of them,
so this module contains no drawing logic. It writes the web icons (`favicon.ico`, `apple-touch-icon.png`, `icon-512.png`, which the
Android launcher also takes), the desktop window icons and the installers' `.ico`, `.icns` and `.png`:

    python3 tools/icon_sprites.py          # export
    python3 tools/icon_sprites.py --check  # fail when a shipped icon is not what the sources make
"""
import io
import struct
import sys
from PIL import Image
import forest_trap_sprites as grids
from sprite_layouts import (ICON_SMALL_SIZE, ICON_SHIELD_TOP, ICON_RENDERS, ICON_BACKGROUND, ICON_TILES, ICON_FAVICON_SIZES,
    ICON_WINDOW_SIZES, ICON_ICO_SIZES, ICON_ICNS_TYPES, ICON_PACKAGING_PNG_SIZE, OPAQUE_ALPHA)

ROOT = grids.ROOT
GRID = ROOT / 'art/icon/icon.grid'
ARMS = ROOT / 'art/heraldry/kimeria-arms.png'
WEB_DIR = ROOT / 'web/src/main/webapp'
WINDOW_DIR = ROOT / 'lwjgl3/src/main/resources/icons'
PACKAGING_DIR = ROOT / 'lwjgl3/packaging'
FAVICON = WEB_DIR / 'favicon.ico'
ICO = PACKAGING_DIR / 'kimeria.ico'
ICNS = PACKAGING_DIR / 'kimeria.icns'
PACKAGING_PNG = PACKAGING_DIR / 'kimeria.png'
TRANSPARENT = (0, 0, 0, 0)
ICO_HEADER, ICO_ENTRY = '<HHH', '<BBBBHHII'
ICO_TYPE = 1
ICO_PLANES = 1
ICO_BITS = 32
ICO_MAX_SIDE = 256  # a side of 256 is stored as 0
ICNS_MAGIC = b'icns'
ICNS_ENTRY = '>4sI'
ICNS_LENGTH = '>I'
ICNS_LENGTH_SIZE = 4


def window_path(size):
    return WINDOW_DIR / f'icon-{size}.png'


def small():
    """The 16 px mark, as RGBA, from the hand-drawn grid."""
    size, colors, frames = grids.parse(GRID)
    if size != (ICON_SMALL_SIZE, ICON_SMALL_SIZE) or [name for name, _ in frames] != ['small']:
        raise ValueError('icon.grid: expected one frame, small, of 16x16')
    data = bytearray()
    for row in frames[0][1]:
        for char in row:
            data += bytes(colors[char] + (OPAQUE_ALPHA,)) if colors[char] else bytes(TRANSPARENT)
    return Image.frombytes('RGBA', size, bytes(data))


def shield():
    """The arms' shield under the crown, copied from the accepted drawing."""
    with Image.open(ARMS) as arms:
        arms = arms.convert('RGBA')
    return arms.crop((0, ICON_SHIELD_TOP, arms.width, arms.height))


def place(canvas, mark, scale):
    scaled = mark.resize((mark.width * scale, mark.height * scale), Image.NEAREST)
    canvas.alpha_composite(scaled, ((canvas.width - scaled.width) // 2, (canvas.height - scaled.height) // 2))
    return canvas


def render(side):
    """A transparent icon of `side` px: the mark at its whole-number scale, centred."""
    source, scale = ICON_RENDERS[side]
    return place(Image.new('RGBA', (side, side), TRANSPARENT), small() if source == 'small' else shield(), scale)


def tile(name):
    """A web or launcher square: the shield on the dark background, opaque."""
    side, scale = ICON_TILES[name]
    return place(Image.new('RGBA', (side, side), ICON_BACKGROUND + (OPAQUE_ALPHA,)), shield(), scale).convert('RGB')


def png(image):
    out = io.BytesIO()
    image.save(out, 'PNG', optimize=True)
    return out.getvalue()


def ico(sizes):
    blobs = [png(render(size)) for size in sizes]
    head = struct.calcsize(ICO_HEADER) + len(sizes) * struct.calcsize(ICO_ENTRY)
    entries, offset = b'', head
    for size, blob in zip(sizes, blobs):
        side = size if size < ICO_MAX_SIDE else 0
        entries += struct.pack(ICO_ENTRY, side, side, 0, 0, ICO_PLANES, ICO_BITS, len(blob), offset)
        offset += len(blob)
    return struct.pack(ICO_HEADER, 0, ICO_TYPE, len(sizes)) + entries + b''.join(blobs)


def icns():
    body = b''
    for size, kind in ICON_ICNS_TYPES.items():
        blob = png(render(size))
        body += struct.pack(ICNS_ENTRY, kind, len(blob) + struct.calcsize(ICNS_ENTRY)) + blob
    return ICNS_MAGIC + struct.pack(ICNS_LENGTH, len(body) + len(ICNS_MAGIC) + ICNS_LENGTH_SIZE) + body


def read_ico(data):
    """size -> RGBA image of every entry of an .ico made of PNG entries."""
    _, kind, count = struct.unpack_from(ICO_HEADER, data)
    if kind != ICO_TYPE:
        raise ValueError('not an icon file')
    result, at = {}, struct.calcsize(ICO_HEADER)
    for _ in range(count):
        width, _, _, _, _, _, length, offset = struct.unpack_from(ICO_ENTRY, data, at)
        at += struct.calcsize(ICO_ENTRY)
        image = Image.open(io.BytesIO(data[offset:offset + length])).convert('RGBA')
        if (width or ICO_MAX_SIDE) != image.width:
            raise ValueError('icon entry size differs from its picture')
        result[image.width] = image
    return result


def read_icns(data):
    """size -> RGBA image of every entry of an .icns made of PNG entries."""
    if data[:len(ICNS_MAGIC)] != ICNS_MAGIC:
        raise ValueError('not an icns file')
    total = struct.unpack_from(ICNS_LENGTH, data, len(ICNS_MAGIC))[0]
    result, at = {}, len(ICNS_MAGIC) + ICNS_LENGTH_SIZE
    while at < total:
        kind, length = struct.unpack_from(ICNS_ENTRY, data, at)
        image = Image.open(io.BytesIO(data[at + struct.calcsize(ICNS_ENTRY):at + length])).convert('RGBA')
        if ICON_ICNS_TYPES.get(image.width) != kind:
            raise ValueError(f'icns entry {kind!r} does not match its {image.width} px picture')
        result[image.width] = image
        at += length
    return result


def same(a, b):
    return a.size == b.size and a.convert('RGBA').tobytes() == b.convert('RGBA').tobytes()


def export():
    PACKAGING_DIR.mkdir(parents=True, exist_ok=True)
    WINDOW_DIR.mkdir(parents=True, exist_ok=True)
    for name in ICON_TILES:
        tile(name).save(WEB_DIR / name, optimize=True)
    FAVICON.write_bytes(ico(ICON_FAVICON_SIZES))
    for size in ICON_WINDOW_SIZES:
        render(size).save(window_path(size), optimize=True)
    ICO.write_bytes(ico(ICON_ICO_SIZES))
    ICNS.write_bytes(icns())
    render(ICON_PACKAGING_PNG_SIZE).save(PACKAGING_PNG, optimize=True)


def problems():
    """Every shipped icon that differs from what the sources make (decoded pixels, not file bytes)."""
    found = []

    def expect(path, image):
        if not path.is_file():
            found.append(f'{path.relative_to(ROOT)} is missing')
        else:
            with Image.open(path) as shipped:
                if not same(shipped, image):
                    found.append(f'{path.relative_to(ROOT)} is not made from the icon sources')

    def expect_set(path, reader, sizes):
        if not path.is_file():
            found.append(f'{path.relative_to(ROOT)} is missing')
            return
        entries = reader(path.read_bytes())
        if sorted(entries) != sorted(sizes):
            found.append(f'{path.relative_to(ROOT)} holds sizes {sorted(entries)}, expected {sorted(sizes)}')
        for size, image in entries.items():
            if size in sizes and not same(image, render(size)):
                found.append(f'{path.relative_to(ROOT)} {size} px is not made from the icon sources')

    for name in ICON_TILES:
        expect(WEB_DIR / name, tile(name))
    expect_set(FAVICON, read_ico, ICON_FAVICON_SIZES)
    for size in ICON_WINDOW_SIZES:
        expect(window_path(size), render(size))
    expect_set(ICO, read_ico, ICON_ICO_SIZES)
    expect_set(ICNS, read_icns, tuple(ICON_ICNS_TYPES))
    expect(PACKAGING_PNG, render(ICON_PACKAGING_PNG_SIZE))
    return found


if __name__ == '__main__':
    if sys.argv[1:] == ['--check']:
        issues = problems()
        print('\n'.join(issues) if issues else 'app icons: made from art/icon/icon.grid and the arms')
        sys.exit(1 if issues else 0)
    export()
    print(f'app icons exported: web, {len(ICON_WINDOW_SIZES)} window sizes, installers')
