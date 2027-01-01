"""The Swamp's fog as the game draws it (D353), for the gates: `effects/FogNoise.java` and `assets/shaders/ground_fog.frag` in numpy.

It gives numbers only, the fog's alpha, and writes no picture. The shader's and the noise's numbers are read from their files. `tools/test_ground_fog.py` holds this noise to the values `FogNoiseTest` pins in Java.
"""
import functools
import math
import re
from pathlib import Path
import numpy as np

ROOT = Path(__file__).resolve().parents[1]
SHADER = ROOT / 'assets/shaders/ground_fog.frag'
JAVA = ROOT / 'core/src/main/java/com/jlogicsoftware/kimeria'
MULTIPLIER = 0x5DEECE66D   # java.util.Random's generator, down to FLOAT_BITS
INCREMENT = 0xB
STATE_BITS = 48
FLOAT_BITS = 24
CUBIC_A = 3   # the smooth step t * t * (3 - 2t), GLSL's and the noise's
CUBIC_B = 2
HALF = 0.5
CHANNEL_MAX = 255
PARTED = ((0, 0), (97, 13), (180, 41), (41, 29))   # texels between the two readings, across and up: four places far apart


def java_numbers(path, *names):
    text = (JAVA / path).read_text(encoding='utf-8')
    return [float(re.search(rf'\b{name} = (-?[0-9.]+)f?\b', text).group(1)) for name in names]


def smooth(low, high, value):
    t = np.clip((value - low) / (high - low), 0, 1)
    return t * t * (CUBIC_A - CUBIC_B * t)


@functools.lru_cache(maxsize=None)
def noise():
    """FogNoise.values as an array of rows."""
    columns, rows, knots, octaves, seed = map(int, java_numbers('effects/FogNoise.java', 'COLUMNS', 'ROWS', 'KNOTS', 'OCTAVES', 'SEED'))
    state, mask = (seed ^ MULTIPLIER) & ((1 << STATE_BITS) - 1), (1 << STATE_BITS) - 1
    total, x, y = np.zeros((rows, columns)), np.arange(columns), np.arange(rows)[:, None]
    for octave in range(octaves):
        step = knots >> octave
        across, down = columns // step, rows // step
        grid = np.empty(across * down)
        for i in range(grid.size):
            state = (state * MULTIPLIER + INCREMENT) & mask
            grid[i] = (state >> (STATE_BITS - FLOAT_BITS)) / (1 << FLOAT_BITS)
        grid = grid.reshape(down, across)
        fx, fy = smooth(0, 1, x % step / step), smooth(0, 1, y % step / step)
        column, row = x // step, y // step
        right, below = (column + 1) % across, (row + 1) % down
        top = grid[row, column] * (1 - fx) + grid[row, right] * fx
        foot = grid[below, column] * (1 - fx) + grid[below, right] * fx
        total += (top * (1 - fy) + foot * fy) / (1 << octave)
    return (total - total.min()) / (total.max() - total.min())


def read(x, y):
    """The noise at texels (x, y), filtered and repeated as the texture is."""
    values = noise()
    x, y = x - HALF, y - HALF
    left, top = np.floor(x).astype(int), np.floor(y).astype(int)
    fx, fy = x - left, y - top
    def at(row, column):
        return values[row % values.shape[0], column % values.shape[1]]
    return (at(top, left) * (1 - fx) + at(top, left + 1) * fx) * (1 - fy) + (at(top + 1, left) * (1 - fx) + at(top + 1, left + 1) * fx) * fy


def bank(props, across=0, rise=0):
    """The alpha of one bank of fog, 0 to 255 by row and column, with the small reading `across` texels aside and `rise` texels up: a whole common period of its two readings, so it repeats without a seam.
    `fogheight` is a multiple of a tile, or the gate that reads it by tiles fails."""
    source = SHADER.read_text(encoding='utf-8')
    shader = {name: float(value) for name, value in re.findall(r'const float (\w+) = ([0-9.]+);', source)}
    broad_x, broad_y, fine_x, fine_y = java_numbers('world/GroundFog.java', 'BROAD_X', 'BROAD_Y', 'FINE_X', 'FINE_Y')
    width, height = math.lcm(int(broad_x), int(fine_x)) * noise().shape[1], int(props['fogheight'])
    x, y = np.arange(width) + HALF, np.arange(height)[:, None] + HALF
    mixed = shader['BROAD'] * read(x / broad_x, y / broad_y) + (1 - shader['BROAD']) * read(x / fine_x + across, y / fine_y + rise)
    down = y / height
    body = smooth(0, shader['RISEN'], down) * (1 - smooth(shader['SINKS'], 1, down))
    density = np.clip((mixed - (1 + (shader['THICKEST'] - 1) * body)) / shader['SPREAD'], 0, 1)
    return np.round(float(props['fogalpha']) * np.floor(density * shader['STEPS'] + HALF) / shader['STEPS'] * CHANNEL_MAX).astype(np.uint8)


def banks(props):
    """`bank` at each of PARTED, side by side: in the game the two readings part as they go, so one picture is not all the fog there is."""
    return np.concatenate([bank(props, across, rise) for across, rise in PARTED], axis=1)
