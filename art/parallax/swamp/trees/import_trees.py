#!/usr/bin/env python3
"""The Swamp's trees and boughs (#781): image generator masters -> the grids `hills`, `haze`, `thicket`, `far`, `mid`, `mirror` and `boughs` of this world.

The drawing is in `masters/*.png` (untouched, prompts in `generation-prompts.md`); `trees.spec` is the typed table of what goes where. This script
only copies (and lights the edge that faces the moon, by the rule of tools/moon_rim.py: existing edge pixels change colour, none is added): it keys out the faint halo, takes one tree of the picture, crops it, scales it to its native height, quantizes its lightness to the
flat shades of its layer's ramp and writes them as grid rows. It draws no shape, adds no pixel and drops what the scaling left unjoined.

    python3 art/parallax/swamp/trees/import_trees.py      # writes ../<grid>.grid; then python3 tools/parallax_sprites.py swamp/hills swamp/haze swamp/thicket swamp/far swamp/mid swamp/mirror swamp/boughs

The seven sheets are named on that command line, not in its TILESETS: whatever stands there is installed into assets/ by tools/parallax_game.py, and these
sheets join it with their entries in tools/sprite_layouts.py when the Swamp's layers are put together (#781).

SPEC lines:
    note GRID TEXT                               a comment line at the head of that grid
    ramp GRID NAME L0 L1 C H SHADES              OKLab lightness from dark to light, chroma, hue in degrees, how many flat shades
    rim GRID NAME L THIN C H                     the moon's edge of that ramp: OKLab lightness, its lightness on a twig one pixel thick, chroma, hue
    tree GRID PIECE MASTER NTH HEIGHT RAMP [flip] [cut=N] [water=N]  the NTH tree from the left (trees stand apart by empty columns), HEIGHT px high at native size
`flip` mirrors it; `cut=N` leaves out the master's lowest N rows (the generated waterline under the fallen trunk);
`water=N` keeps the native tree's lowest N rows and turns them upside down: its reflection, which hangs from its piece's top row. A tree wider than a
sheet (16 tiles) becomes two pieces, `<name>-a` and `<name>-b`, laid side by side. A piece is as many whole tiles as it needs, centred. `stand` pieces lie on their bottom row, `hang` pieces (grid `boughs`) on their top row.
"""
from pathlib import Path
import math

import numpy as np
from PIL import Image

HERE = Path(__file__).resolve().parent
TILE = 16
HALO_ALPHA = 200        # a master pixel fainter than this is the generator's halo, not wood
SOLID = 255
COVER = 0.38            # a native pixel is wood when this share of it is: thin twigs stay whole
GAP = 6                 # empty master columns between two trees of a row
DARKEST = 3             # percentiles of a tree's lightness that take the ends of the ramp
LIGHTEST = 97
HANGING = ('boughs',)
RGB = 3
RAY = 4                 # steps the moon's ray, from the upper right, must run clear of wood to light an edge
LOW = 2                 # px the ray to an edge open on the right alone runs aside for each px up: a flank that leans over to the right is lit too
SHEET_TILES = 16        # the width of a tileset sheet (tools/parallax_sprites.SHEET_COLUMNS)
TRIM = 4                # a tree this many px wider than a sheet loses the tips of its bank instead of being halved
COLLECTIONS = ('boughs',)   # placed as tile objects: a piece may be of any width
CUT = 'cut='
WATER = 'water='
KEYS = '0123456789abcdefghijklmnopqrstuvwxyz'
# OKLab (Ottosson), as tools/check_contrast.py measures it
TO_LMS = np.array([[.4122214708, .5363325363, .0514459929], [.2119034982, .6806995451, .1073969566], [.0883024619, .2817188376, .6299787005]])
TO_LAB = np.array([[.2104542553, .7936177850, -.0040720468], [1.9779984951, -2.4285922050, .4505937099], [.0259040371, .7827717662, -.8086757660]])
CUBE = 3
# The sRGB transfer curve
KNEE = .04045
KNEE_LINEAR = .0031308
SLOPE = 12.92
OFFSET = .055
GAMMA = 2.4


def lightness(rgb):
    c = rgb / SOLID
    linear = np.where(c <= KNEE, c / SLOPE, ((c + OFFSET) / (1 + OFFSET)) ** GAMMA)
    return (np.cbrt(linear @ TO_LMS.T) @ TO_LAB.T)[..., 0]


def hex_of(light, chroma, hue):
    angle = math.radians(hue)
    linear = np.linalg.inv(TO_LMS) @ (np.linalg.inv(TO_LAB) @ np.array([light, chroma * math.cos(angle), chroma * math.sin(angle)])) ** CUBE
    linear = np.clip(linear, 0, 1)
    c = np.where(linear <= KNEE_LINEAR, linear * SLOPE, (1 + OFFSET) * linear ** (1 / GAMMA) - OFFSET)
    return bytes(int(v) for v in np.round(c * SOLID)).hex()


def nth_tree(master, nth):
    """The nth tree from the left, cropped, without the halo."""
    pixels = np.array(Image.open(HERE / 'masters' / master).convert('RGBA'))
    pixels[pixels[..., RGB] < HALO_ALPHA] = 0
    pixels[pixels[..., RGB] > 0, RGB] = SOLID
    used = np.flatnonzero(pixels[..., RGB].any(axis=0))
    trees = [t for t in np.split(used, np.flatnonzero(np.diff(used) > GAP) + 1) if len(t) > TILE]
    columns = trees[nth - 1]
    image = Image.fromarray(pixels[:, columns[0]:columns[-1] + 1])
    return image.crop(image.getbbox())


def joined(wood):
    """The largest set of pixels that touch, corners included."""
    left, best = {(int(y), int(x)) for y, x in zip(*np.nonzero(wood))}, set()
    while left:
        group = {left.pop()}
        edge = list(group)
        while edge:
            y, x = edge.pop()
            for near in ((y + dy, x + dx) for dy in (-1, 0, 1) for dx in (-1, 0, 1)):
                if near in left:
                    left.remove(near)
                    group.add(near)
                    edge.append(near)
        best = max(best, group, key=len)
    return best


def native(master, nth, height, shades, flip, cut):
    """Rows of shade numbers (None is empty) at native size."""
    image = nth_tree(master, nth)
    if cut:
        image = image.crop((0, 0, image.width, image.height - cut))
        image = image.crop(image.getbbox())
    if flip:
        image = image.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    width = round(image.width * height / image.height)
    small = np.array(image.convert('RGBa').resize((width, height), Image.Resampling.BOX)).astype(float)
    cover = small[..., RGB] / SOLID
    keep = joined(cover >= COVER)
    light = lightness(np.clip(small[..., :RGB] / np.maximum(cover, COVER)[..., None], 0, SOLID))
    low, high = np.percentile([light[at] for at in keep], (DARKEST, LIGHTEST))
    shade = np.round(np.clip((light - low) / (high - low), 0, 1) * (shades - 1)).astype(int)
    lost = int((cover >= COVER).sum()) - len(keep)
    return [[int(shade[y, x]) if (y, x) in keep else None for x in range(width)] for y in range(height)], lost


def moonlit(rows, rim, thin):
    """The rows with the edge that faces the moon (up and right, as in the Forest) in the keys `rim` and `thin`. The top row is left: the picture cuts the tree there.

    An edge is open above or on the right, and the moon's ray reaches it: a slope that faces left is a stair whose every step is open above, but the next step
    stands in the ray. At 45 degrees and steeper it stays dark; a gentler one faces up more than left and keeps a broken line. An edge open on the right alone is a right flank, and takes a lower ray."""
    def wood(y, x):
        return 0 <= y < len(rows) and 0 <= x < len(rows[0]) and rows[y][x] is not None
    out = [row[:] for row in rows]
    for y in range(1, len(rows)):
        for x in range(len(rows[0])):
            up, right = not wood(y - 1, x), x + 1 < len(rows[0]) and not wood(y, x + 1)
            clear = not any(wood(y - step, x + step * (1 if up else LOW)) for step in range(1, RAY + 1))
            if wood(y, x) and (up or right) and clear:
                out[y][x] = rim if (up and wood(y + 1, x)) or (right and wood(y, x - 1)) else thin
    return out


def runs(row):
    """A grid row as runs, `| 3a 2b`."""
    out, start = [], 0
    for end in range(1, len(row) + 1):
        if end == len(row) or row[end] != row[start]:
            out.append(f'{end - start}{row[start]}')
            start = end
    return '| ' + ' '.join(out)


def pieces(name, rows, keys, hangs, whole):
    """The grid text of one tree: one piece, or two halves when it is wider than a sheet and must not stay whole."""
    over = len(rows[0]) - SHEET_TILES * TILE
    if not whole and 0 < over <= TRIM:
        rows = [row[over // 2:over // 2 + SHEET_TILES * TILE] for row in rows]
    across, down = math.ceil(len(rows[0]) / TILE), math.ceil(len(rows) / TILE)
    left = (across * TILE - len(rows[0])) // 2
    right = across * TILE - len(rows[0]) - left
    drawn = ['.' * left + ''.join('.' if s is None else keys[s] for s in row) + '.' * right for row in rows]
    empty = ['.' * across * TILE] * (down * TILE - len(rows))
    drawn = drawn + empty if hangs else empty + drawn
    if whole or across <= SHEET_TILES:
        return ['', f'piece {name} {across} {down}'] + [runs(row) for row in drawn]
    half = across // 2
    parts = (('a', 0, half), ('b', half, across))
    return [line for part, start, end in parts for line in
            ['', f'piece {name}-{part} {end - start} {down}'] + [runs(row[start * TILE:end * TILE]) for row in drawn]]


def main():
    grids, ramps, rims = {}, {}, {}
    for line in (HERE / 'trees.spec').read_text(encoding='utf-8').splitlines():
        word, *args = line.split() or ['#']
        if word.startswith('#'):
            continue
        grid = grids.setdefault(args[0], dict(notes=[], colors=[], pieces=[]))
        if word == 'note':
            grid['notes'].append('# ' + ' '.join(args[1:]))
        elif word == 'ramp':
            _, name, dark, light, chroma, hue, shades = args
            first, count = len(grid['colors']), int(shades)
            keys = KEYS[first:first + count]
            steps = np.linspace(float(dark), float(light), count)
            grid['colors'] += [f'color {key} {hex_of(step, float(chroma), float(hue))}' for key, step in zip(keys, steps)]
            ramps[args[0], name] = keys
        elif word == 'rim':
            _, name, light, thin, chroma, hue = args
            first = len(grid['colors'])
            grid['colors'] += [f'color {KEYS[first + n]} {hex_of(float(step), float(chroma), float(hue))}' for n, step in enumerate((light, thin))]
            rims[args[0], name] = first, first + 1
        elif word == 'tree':
            where, name, master, nth, height, ramp, *options = args
            keys = ramps[where, ramp]
            cut = sum(int(o.removeprefix(CUT)) for o in options if o.startswith(CUT))
            rows, lost = native(master, int(nth), int(height), len(keys), 'flip' in options, cut)
            deep = sum(int(o.removeprefix(WATER)) for o in options if o.startswith(WATER))
            if deep:
                rows = rows[::-1][:deep]
            if (where, ramp) in rims:
                rows = [[None if s is None else KEYS.index(keys[s]) for s in row] for row in rows]
                rows, keys = moonlit(rows, *rims[where, ramp]), KEYS
            grid['pieces'] += pieces(name, rows, keys, where in HANGING or deep > 0, where in COLLECTIONS)
            print(f'{where:7} {name:14} {len(rows[0])} x {len(rows)} px, unjoined pixels dropped: {lost}')
        else:
            raise ValueError(f'trees.spec: unknown line {line}')
    for name, grid in grids.items():
        text = '\n'.join(grid['notes'] + [f'tile {TILE}'] + grid['colors'] + grid['pieces']) + '\n'
        (HERE.parent / f'{name}.grid').write_text(text, encoding='utf-8')


if __name__ == '__main__':
    main()
