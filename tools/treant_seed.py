#!/usr/bin/env python3
"""One-shot seed of the forest boss's grid from the Root Imp pack (#699, D174): `art/objects/enemy/boss.grid`.

The base art is colingx's Root Imp (pixel version), read from the author's local copy; no pack file is ever committed,
attached or linked (THIRD_PARTY_NOTICES.md). This script seeds the grid once; from then on the grid is the hand-edited
source and `tools/enemy_sprites.py` exports `assets/images/enemy/Boss.png` from it. It refuses to overwrite an existing
grid without `--force`, so retouching in the grid is never lost by accident.

    python3 -I tools/treant_seed.py PACK_DIR [--force]

PACK_DIR is the folder holding `idle pixel`, `walk pixel`, `attack pixel`, `hit pixel`, `jump pixel` and `dead pixel`, each
with its 128 x 128 frames in `sq/`. Run it with `-I` (the pack is untrusted data); the script adds its own folder to the path.

What it does to each pack frame, in order:
1. Mirror: the pack faces left, the game's sheets face right.
2. Classify every opaque pixel (alpha > 128) by OKLab into the boss's palette roles: ink, five bark steps, four core steps
   (the blow's yellow-green family, D157) and two hurt reds. The pack's soft alpha and its ~34,500 colours end here.
3. Reduce to 0.8 (docs/BOSS.md, size C) by area: each game pixel takes the role covering most of its 1.25 px footprint,
   ink weighted up so one-pixel contours and twigs survive; a pixel is opaque when at least 45 % of it is covered.
4. Place it in the 96 x 96 frame with one offset for every frame: the idle's feet on row 95, its body centre on x 40.

Then a few frames are derived, each by a named step below (`derive`): the low sweep's trail, the white flash of the
recoil, the counter's white eyes, the blow's flaring core, the roots' lowered arm twigs and the throne's faint core.
"""
import sys
from pathlib import Path

TOOLS = Path(__file__).resolve().parent
sys.path.insert(0, str(TOOLS))
from PIL import Image  # noqa: E402
from check_contrast import oklab  # noqa: E402

ROOT = TOOLS.parent
GRID = ROOT / 'art/objects/enemy/boss.grid'
SCALE = 0.8
FRAME = 96
FEET_ROW = 95
BODY_CENTRE_X = 40
OPAQUE_SOURCE = 128
COVERED = 0.45
INK_WEIGHT = 1.6
THRONE_SHIFT = -6  # the husk's trunk moved onto the living one's (columns 32-53 to 26-47)
REDDENED_DEATH = 4  # the death frames whose core still glows red; from the fifth the husk is bark only
ALPHA = 3  # the alpha channel of an RGBA pixel, and the length of its colour
FULL_CRESCENT = 7  # the pack's attack frame with the whole crescent (counter2), whose upper part counter1 draws
HALF = 0.5
QUARTER_INVERSE = 4  # (t - 1/2)^SQUARE * 4 runs from 1 at the ends to 0 in the middle
SQUARE = 2
# The palette roles by OKLab (role()): warm highlights redden, greenish or very light pixels are the core, the rest is bark.
WARM_A = 0.035
WARM_FROM_L = 0.25
DARK_RED_BELOW_L = 0.5
GREEN_A = -0.003
GREEN_FROM_L = 0.36
LIGHT_FROM_L = 0.6
CORE_STEP_LIMITS = (0.55, 0.72, 0.86)  # g below the first, G, Y, then H
BARK_STEP_LIMITS = ((0.175, 'k'), (0.235, 'a'), (0.29, 'b'), (0.36, 'c'), (0.46, 'd'))  # then e
# Where things lie in the 96 x 96 frame.
CORE_ROWS_ABOVE_FEET = 40  # the core (the body's centre for the offset) lies in the lowest 40 rows
HEAD_ROWS = (30, 56)  # the eyes
HUSK_EYE_ROWS = (60, 71)
HUSK_EYE_COLUMNS = (34, 51)
TWIG_BODY_COLUMNS = (28, 52)  # the roots' plunge moves what lies outside these
TWIG_BELOW_ROW = 50
TRAIL_BODY_COLUMNS = (25, 49)  # the body box's columns: core colour outside them is a trail
BODY_BOX_TOP = 50
CRESCENT_TOP_ROWS = 66  # counter1 draws the crescent's rows above this
# The sweep's flat trail: its band of rows, from the body's front to its reach (the sweep box, Boss.NORMAL_BOX).
SWEEP_TRAIL_TOP = 82
SWEEP_TRAIL_BOTTOM = 93
SWEEP_TRAIL_FRONT = 48
SWEEP_TRAIL_REACH = 65
TRAIL_DEPTH = 0.55  # the trail's bow inside its band
TRAIL_BOW = 0.35
TRAIL_SCALE = 1.2
TRAIL_THICK = 3  # its thickness from the arm, then past TRAIL_THIN_FROM, then past TRAIL_TIP_FROM
TRAIL_MID = 2
TRAIL_TIP = 1
TRAIL_THIN_FROM = 0.7
TRAIL_TIP_FROM = 0.9
TRAIL_LIGHT_TO = 0.6  # the lighter half of the trail, from the arm
CLIPS = {'idle': 'idle pixel', 'walk': 'walk pixel', 'attack': 'attack pixel', 'hit': 'hit pixel', 'jump': 'jump pixel',
         'dead': 'dead pixel'}

# The palette (docs/ART_DIRECTION.md, the boss's own hue, D174): wine-umber bark apart from the decor trunks' orange-brown,
# a core and eyes in the blow's yellow-green, two hurt reds of the danger family, white for the flash and the counter eyes.
# T and t are the trails (the sweep's and the counter's), sharing the core's two light colours so tests can tell them apart.
COLOURS = {
    'k': '0b0814', 'a': '1e0e12', 'b': '33171a', 'c': '4e2422', 'd': '70362c', 'e': '965238',
    'g': '4e5200', 'G': '8a8e00', 'Y': 'b8bc00', 'H': 'e6ea7a',
    'r': '86101f', 'R': 'ff6b57', 'W': 'ffffff', 'T': 'e6ea7a', 't': 'b8bc00',
}
INK, CORE_STEPS, TRAIL = 'k', 'gGYH', {'Y': 't', 'H': 'T'}


def role(rgb, reds):
    """The palette role of one opaque pack pixel, by OKLab lightness and hue; `reds` false turns the pack's warm
    highlights into light bark (only the recoil and the first death frames redden the core)."""
    lightness, a, b = oklab(rgb)
    if a > WARM_A and lightness > WARM_FROM_L:
        if not reds:
            return 'd' if lightness < DARK_RED_BELOW_L else 'e'
        return 'r' if lightness < DARK_RED_BELOW_L else 'R'
    if (a < GREEN_A and lightness > GREEN_FROM_L) or (lightness > LIGHT_FROM_L and a < WARM_A):
        for limit, char in zip(CORE_STEP_LIMITS, CORE_STEPS):
            if lightness < limit:
                return char
        return CORE_STEPS[-1]
    for limit, char in BARK_STEP_LIMITS:
        if lightness < limit:
            return char
    return 'e'


def classify(path, reds):
    image = Image.open(path).convert('RGBA').transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    w, h = image.size
    px = image.load()
    return [[role(px[x, y][:ALPHA], reds) if px[x, y][ALPHA] > OPAQUE_SOURCE else '.' for x in range(w)] for y in range(h)], (w, h)


def reduce(chars, size, offset):
    """The 96 x 96 rows of `chars` reduced to SCALE by area and moved by `offset` (in game pixels)."""
    w, h = size
    step = 1 / SCALE
    ox, oy = offset
    rows = []
    for ty in range(FRAME):
        row = []
        y0, y1 = (ty - oy) * step, (ty - oy + 1) * step
        for tx in range(FRAME):
            x0, x1 = (tx - ox) * step, (tx - ox + 1) * step
            weights = {}
            covered = 0.0
            for sy in range(max(0, int(y0)), min(h, int(y1) + 1)):
                dy = min(y1, sy + 1) - max(y0, sy)
                if dy <= 0:
                    continue
                for sx in range(max(0, int(x0)), min(w, int(x1) + 1)):
                    dx = min(x1, sx + 1) - max(x0, sx)
                    c = chars[sy][sx]
                    if dx <= 0 or c == '.':
                        continue
                    area = dx * dy
                    covered += area
                    weights[c] = weights.get(c, 0) + area * (INK_WEIGHT if c == INK else 1)
            row.append(max(weights, key=weights.get) if covered >= COVERED * step * step else '.')
        rows.append(row)
    return rows


def frame_path(pack, clip, number):
    return sorted((pack / CLIPS[clip] / 'sq').glob('*.png'))[number - 1]


def body_offset(pack):
    """One offset for every frame: the first idle frame's feet on FEET_ROW and its body centre on BODY_CENTRE_X."""
    chars, size = classify(frame_path(pack, 'idle', 1), False)
    rows = reduce(chars, size, (0, 0))
    opaque = [(x, y) for y, r in enumerate(rows) for x, c in enumerate(r) if c != '.']
    bottom = max(y for _, y in opaque)
    # The body (core and head) is the widest run of non-ink, non-twig columns low in the figure: take the core's columns.
    core = [x for x, y in opaque if rows[y][x] in CORE_STEPS and y > bottom - CORE_ROWS_ABOVE_FEET]
    centre = (min(core) + max(core)) / 2
    return round(BODY_CENTRE_X - centre), FEET_ROW - bottom


# --- derived frames -------------------------------------------------------------------------------------------------

def copy(rows):
    return [list(r) for r in rows]


def white_flash(rows):
    """The recoil's alternate frame: the same silhouette in white (as the old boss's flash)."""
    return [[c if c == '.' else 'W' for c in r] for r in rows]


def head_lights(rows):
    """The two eyes: the lightest core pixels above the core, in the head (rows 30 to 55 of the frame)."""
    return [(x, y) for y in range(*HEAD_ROWS) for x, c in enumerate(rows[y]) if c == 'H']


def white_eyes(rows):
    out = copy(rows)
    for x, y in head_lights(rows):
        out[y][x] = 'W'
    return out


def brighten(rows, shift):
    """The core one or two steps brighter (the blow's charge); H turns white past the top."""
    out = copy(rows)
    ramp = CORE_STEPS + 'W'
    for y, r in enumerate(out):
        for x, c in enumerate(r):
            if c in CORE_STEPS:
                out[y][x] = ramp[min(len(ramp) - 1, ramp.index(c) + shift)]
    return out


def husk_eyes(rows, colour):
    """The throne's breathing: the husk's two eye hollows (the ink pixels of the head, rows 60 to 70, x 34 to 50, with ink on
    both sides) lit faintly in a core step."""
    out = copy(rows)
    for y in range(*HUSK_EYE_ROWS):
        for x in range(*HUSK_EYE_COLUMNS):
            if rows[y][x] == INK and rows[y][x - 1] == INK and rows[y][x + 1] == INK:
                out[y][x] = colour
    return out


def lower_twigs(rows, drop, body=TWIG_BODY_COLUMNS):
    """The roots' plunge: every pixel outside the body's columns moved `drop` rows down (the arm twigs into the soil)."""
    out = [['.'] * FRAME for _ in range(FRAME)]
    for y, r in enumerate(rows):
        for x, c in enumerate(r):
            if c == '.':
                continue
            ty = y + drop if not body[0] <= x < body[1] and y > TWIG_BELOW_ROW else y
            if ty <= FEET_ROW:
                out[ty][x] = c
    return out


def low_trail(rows, top=SWEEP_TRAIL_TOP, bottom=SWEEP_TRAIL_BOTTOM, front=SWEEP_TRAIL_FRONT, reach=SWEEP_TRAIL_REACH):
    """The sweep's flat trail at the knees: a thin crescent from the body's front to `reach`, inside the sweep box."""
    out = copy(rows)
    for x in range(front, reach):
        t = (x - front) / (reach - front)
        # A shallow bow: the trail dips toward the middle of the band and rises at both ends, thinning toward its tip.
        mid = round(top + (bottom - top) * (TRAIL_DEPTH + TRAIL_BOW * (t - HALF) ** SQUARE * QUARTER_INVERSE) / TRAIL_SCALE)
        thick = TRAIL_THICK if t < TRAIL_THIN_FROM else TRAIL_MID if t < TRAIL_TIP_FROM else TRAIL_TIP
        for y in range(mid - thick // 2, mid - thick // 2 + thick):
            if top <= y <= bottom and out[y][x] == '.':
                out[y][x] = 'T' if t < TRAIL_LIGHT_TO else 't'
    return out


def shift(rows, dx):
    """The frame moved `dx` columns (the husk stands 6 px right of the living trunk in the pack's death clip)."""
    return [[r[x - dx] if 0 <= x - dx < FRAME else '.' for x in range(FRAME)] for r in rows]


def ground(rows):
    """The frame moved down until its lowest pixel stands on FEET_ROW (the pack's rearing frames lift the feet 1-2 px)."""
    bottom = max(y for y, r in enumerate(rows) for c in r if c != '.')
    drop = FEET_ROW - bottom
    return [['.'] * FRAME for _ in range(drop)] + [list(r) for r in rows[:FRAME - drop]]


def counter_start(swing, crescent, below=CRESCENT_TOP_ROWS):
    """counter1: the swing's arm with its trail behind the head removed, and the crescent's upper front part drawn in, so
    both counter frames show the trail where the counter box kills (in front, from the chest up on the first frame)."""
    out = [[c if c not in 'Tt' else '.' for c in r] for r in swing]
    for y in range(below):
        for x, c in enumerate(crescent[y]):
            if c in 'Tt' and out[y][x] == '.':
                out[y][x] = c
    return out


def mark_trail(rows, body=TRAIL_BODY_COLUMNS, box_left=TRAIL_BODY_COLUMNS[0], box_top=BODY_BOX_TOP):
    """The counter's crescent: the core-coloured pixels outside the body's columns are the trail (T/t); its few tip pixels
    behind the head (left of the body box, above it) are erased, so no trail lies where the counter does not kill."""
    out = copy(rows)
    for y, r in enumerate(out):
        for x, c in enumerate(r):
            if c in TRAIL and not body[0] <= x < body[1]:
                out[y][x] = '.' if x < box_left and y < box_top else TRAIL[c]
    return out


# name, clip, pack frame number, derived step
FRAMES = [
    ('throne1', 'dead', 7, lambda r: shift(r, THRONE_SHIFT)), ('throne2', 'dead', 7, lambda r: shift(husk_eyes(r, 'g'), THRONE_SHIFT)),
    ('throne3', 'dead', 7, lambda r: shift(husk_eyes(r, 'G'), THRONE_SHIFT)),
    *[(f'walk{i}', 'walk', i, None) for i in range(1, 9)],
    *[(f'idle{i}', 'idle', i, None) for i in range(1, 9)],
    ('raise', 'jump', 2, None), ('cock', 'jump', 3, None), ('sweep', 'attack', 8, low_trail), ('follow', 'attack', 9, None),
    ('warn1', 'attack', 3, white_eyes), ('warn2', 'attack', 5, white_eyes),
    ('counter1', 'attack', 6, mark_trail), ('counter2', 'attack', 7, mark_trail),
    ('recoil1', 'hit', 2, None), ('flash1', 'hit', 2, white_flash), ('recoil2', 'hit', 3, None), ('flash2', 'hit', 3, white_flash),
    *[(f'death{i}', 'dead', i + 1, None) for i in range(1, 7)],
    ('rocks1', 'jump', 10, None), ('rocks2', 'jump', 11, None),
    ('roots1', 'jump', 12, None), ('roots2', 'jump', 12, lambda r: lower_twigs(r, 3)),
    ('blow1', 'idle', 1, lambda r: brighten(r, 1)), ('blow2', 'idle', 1, lambda r: brighten(r, 2)),
    ('blow3', 'idle', 1, lambda r: white_eyes(brighten(r, 3))),
    *[(f'lift{i}', 'jump', i + 3, ground) for i in range(1, 7)],
]

HEADER = """# Forest boss: the ancient treant (#699, D174). Native 96x96 frames, facing right, feet on row 95, the trunk in columns
# 25-48 (the body box rect(25, 50, 24, 46), Boss.java).
# Seeded once by tools/treant_seed.py from colingx's Root Imp (pixel version, the author's local copy; credited in
# THIRD_PARTY_NOTICES.md, no pack file in the repository), reduced to 0.8 and to this palette; from then on retouched here by
# hand. Exported by tools/enemy_sprites.py into assets/images/enemy/Boss.png in the cells sprite_layouts.ENEMY_SHEETS names.
# Palette (the boss's own hue, docs/ART_DIRECTION.md): ink k; wine-umber bark a b c d e (apart from the decor trunks'
# orange-brown); core and eyes in the blow's yellow-green g G Y H (D157); hurt reds r R (the recoil and the dying core);
# white W (the recoil's flash, the counter's and the blow's eyes). The trails share the core's light colours under their own
# characters, T (the sweep's flat trail, x 49..64 at the knees) and t, so tools/test_enemy_sprites.py can tell them from the
# body. The antlers and arm twigs lie outside the body box.
# Rows of the sheet: throne (the husk, its core breathing faintly), walk, idle, sweep (raise and cock low in a crouch, the
# flat trail, follow), counter (warn1 and warn2 with the arm drawn back and the eyes white; the game tints them orange; the
# tall crescent on counter1 and counter2), recoil (alternating with its white flash), death (the glow goes out, the husk
# stands), the specials (rocks: two stamps; roots: the arm twigs plunged into the soil; blow: the core flaring white),
# the lift (rearing up, the arm twigs raised), and an empty row kept for #713's summon.
"""


def main(argv):
    args = [a for a in argv if a != '--force']
    if len(args) != 1:
        sys.exit('usage: python3 -I tools/treant_seed.py PACK_DIR [--force]')
    if GRID.exists() and '--force' not in argv and 'Root Imp' in GRID.read_text(encoding='utf-8'):
        sys.exit(f'{GRID.relative_to(ROOT)} is already seeded and may hold retouching; pass --force to overwrite it')
    pack = Path(args[0])
    offset = body_offset(pack)
    lines = [HEADER.rstrip('\n'), f'size {FRAME} {FRAME}']
    lines += [f'color {c} {h}' for c, h in COLOURS.items()]
    cache = {}
    for name, clip, number, step in FRAMES:
        key = (clip, number)
        if key not in cache:
            chars, size = classify(frame_path(pack, clip, number), clip == 'hit' or (clip == 'dead' and number <= REDDENED_DEATH))
            cache[key] = reduce(chars, size, offset)
        rows = step(cache[key]) if step else cache[key]
        if name == 'counter1':
            full = ('attack', FULL_CRESCENT)
            rows = counter_start(rows, mark_trail(cache[full] if full in cache else
                                                 reduce(*classify(frame_path(pack, *full), False), offset)))
        lines.append(f'frame {name}')
        lines += [''.join(r) for r in rows]
    GRID.write_text('\n'.join(lines) + '\n', encoding='utf-8')
    print(f'{GRID.relative_to(ROOT)}: {len(FRAMES)} frames, offset {offset}')
    return 0


if __name__ == '__main__':
    sys.exit(main(sys.argv[1:]))
