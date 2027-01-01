#!/usr/bin/env python3
"""Edgard's clips that Hero Knight 2 does not ship (#706, D168), built from the recoloured pack frames.

Run `tools/hero_knight_recolour.py` first: this reads its `out/<clip>-norim.png` sheets (cells of 80x64, feet on row 63,
body axis between columns 39 and 40), edits them and writes `out/<clip>.png` (with the moon rim of `finish`) and
`out/grips.json` (the carried object's grip and the thread wrist, cell pixels facing right; the left facing is the mirror,
x -> 79 - x).

Every edit is one of three kinds:
- copy: a pack frame as it is (land, tug, lift, disappear);
- arm: the free arm erased from a pack frame and drawn again as two segments of fixed length (upper arm UPPER, forearm
  FOREARM) and a fist, in the pack's own skin and leather tones (carry, throw, land's lowered sword arm, the drowning hero's arms);
- ladder: the back view, built symmetric from the pack's leg and the arm sizes, with drawn parts (head, back, belt) and the
  idle's sword on the back (see the ladder section).
No rotation, scaling or filtering: every pixel is a palette colour placed on the grid.
"""
import json
import math
import sys
from pathlib import Path
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import hero_knight_recolour as hk  # noqa: E402

OUT = hk.OUT
CW, CH = hk.CELL_W, hk.CELL_H
K, HAIR_HI, HAIR, HAIR_SH = hk.INK, hk.HAIR_HI, hk.HAIR, hk.HAIR_SHADE   # HAIR_SHADE is the ink
BAND = hk.BAND
L, S, s = hk.SKIN_LIGHT, hk.SKIN, hk.SKIN_SHADE
B, b = hk.PANTS, hk.PANTS_SHADE
T, t = hk.BOOT, hk.BOOT_SHADE
G, g = hk.STEEL, hk.STEEL_SHADE
SKIN = {L, S, s}
LEATHER = {T, t}
STEEL = {G, g}

UPPER = 7  # px from joint to joint, the same in every drawn arm (the pack's arms measure 7..8 and 7)
FOREARM = 7
LIMB_WIDTH = 3  # a drawn arm's thickness (carry, throw, land)
EDGE = .01  # a pixel this close to a limb's edge is outside it
FIST_REACH = 2  # the fist's centre past the wrist


# ---------------------------------------------------------------- cells

def load(clip):
    """[{(x, y): colour}] of the cells of out/<clip>-norim.png."""
    im = Image.open(OUT / f'{clip}-norim.png').convert('RGBA')
    px = im.load()
    cells = []
    for n in range(im.width // CW):
        cells.append({(x, y): hk.code(px[n * CW + x, y]) for x in range(CW) for y in range(CH) if px[n * CW + x, y][hk.ALPHA]})
    return cells


def save(clip, cells):
    placed = {}
    for n, cell in enumerate(cells):
        for (x, y), c in cell.items():
            if not (0 <= x < CW and 0 <= y < CH):
                raise SystemExit(f'{clip} {n}: pixel ({x}, {y}) outside the cell')
            placed[(n * CW + x, y)] = c
    sheet = hk.image(placed, (CW * len(cells), CH))
    sheet.save(OUT / f'{clip}-norim.png')
    hk.finish(sheet).save(OUT / f'{clip}.png')


def band_anchor(cell):
    """(front x, row) of the headband: the head's reference point in every facing-right frame."""
    band = [p for p, c in cell.items() if c == BAND]
    row = min(p[1] for p in band)
    return max(p[0] for p in band if p[1] == row), row


def erase(cell, rows, x_from=None, x_to=None, only=None):
    """Remove the pixels of rows (lo, hi) between x_from and x_to (inclusive, None = open), of the colours in `only`."""
    lo, hi = rows
    for p in [p for p, c in cell.items() if lo <= p[1] <= hi and (x_from is None or p[0] >= x_from)
              and (x_to is None or p[0] <= x_to) and (only is None or c in only)]:
        del cell[p]


# ---------------------------------------------------------------- limbs

def point(origin, angle, length):
    """The joint `length` px from `origin` at `angle` degrees (0 = forward, +x; 90 = down, +y: world Y grows down)."""
    a = math.radians(angle)
    return round(origin[0] + length * math.cos(a)), round(origin[1] + length * math.sin(a))


def line(a, b):
    """The pixels of the segment a..b (Bresenham), both ends included."""
    (x0, y0), (x1, y1) = a, b
    dx, dy = abs(x1 - x0), -abs(y1 - y0)
    sx, sy = (1 if x0 < x1 else -1), (1 if y0 < y1 else -1)
    err, pts = dx + dy, []
    while True:
        pts.append((x0, y0))
        if (x0, y0) == (x1, y1):
            return pts
        e2 = 2 * err
        if e2 >= dy:
            err += dy
            x0 += sx
        if e2 <= dx:
            err += dx
            y0 += sy


def segment(cell, a, b, tones, width=LIMB_WIDTH, behind=False):
    """A limb segment `width` px thick from a to b, rasterised by distance (no holes on a diagonal). tones = (lit, mid,
    dark): the side facing up (or forward on a vertical segment) takes the lit tone, the far side the dark one.
    behind=True paints only empty pixels (a far limb)."""
    (x0, y0), (x1, y1) = a, b
    dx, dy = x1 - x0, y1 - y0
    length2 = dx * dx + dy * dy or 1
    length = math.sqrt(length2)
    nx, ny = -dy / length, dx / length
    if ny > 0 or (ny == 0 and nx < 0):                     # the normal points up (or backward): that side is lit
        nx, ny = -nx, -ny
    half = width / 2
    for y in range(min(y0, y1) - width, max(y0, y1) + width + 1):
        for x in range(min(x0, x1) - width, max(x0, x1) + width + 1):
            along = ((x - x0) * dx + (y - y0) * dy) / length2
            if not 0 <= along <= 1:
                continue
            across = (x - x0) * nx + (y - y0) * ny
            if abs(across) > half - EDGE:
                continue
            q = (x, y)
            if behind and q in cell:
                continue
            band = across + half                            # 0 .. width, dark side first
            lit, mid, dark = tones
            cell[q] = dark if band < 1 else lit if band >= width - 1 and width > LIMB_WIDTH - 1 else mid


def fist(cell, w, angle, behind=False):
    """A 3x3 leather fist past the wrist w along the forearm's angle; returns its centre (the grip)."""
    c = point(w, angle, FIST_REACH)
    for dx in (-1, 0, 1):
        for dy in (-1, 0, 1):
            q = (c[0] + dx, c[1] + dy)
            if behind and q in cell:
                continue
            cell[q] = t if dy == 1 or (dx == -1 and dy == 0) else T
    return c


def arm(cell, shoulder, upper_angle, fore_angle, behind=False, upper=UPPER, fore=FOREARM):
    """Upper arm (skin) and forearm (the pack's leather bracer) from the shoulder; returns (elbow, wrist, grip)."""
    elbow = point(shoulder, upper_angle, upper)
    wrist = point(elbow, fore_angle, fore)
    segment(cell, shoulder, elbow, (L, S, s), behind=behind)
    segment(cell, elbow, wrist, (T, T, t), behind=behind)
    grip = fist(cell, wrist, fore_angle, behind=behind)
    return elbow, wrist, grip


# ---------------------------------------------------------------- carry: the object held forward in the free hand

# The held arm: the upper arm hangs a little behind the vertical, the forearm points forward and a little up, so the fist
# is in front of the belly, clear of the body, in every pose (the game draws the object at the grip).
CARRY_UPPER = 95
CARRY_FORE = -8

# Per base clip: the free arm to erase (rows relative to the band row, columns relative to the band's front x) and the
# shoulder (relative to the same anchor). The free arm is the front one in the idle, jump and fall, and the swinging one
# in the run (behind the body in run 1..3, in front in run 4..7).
CARRY_BASE = {
    'idle': {'erase': [((9, 12), 2, None, None), ((13, 21), 4, None, None)], 'shoulder': (3, 6)},
    'jump': {'erase': [((7, 14), 6, None, None), ((15, 17), 11, None, LEATHER)], 'shoulder': (5, 7)},
    'fall': {'erase': [((4, 4), 2, None, None), ((5, 16), 1, None, None)], 'shoulder': (-1, 6)},
}
RUN_ERASE = {   # run frame -> [(rows rel. band, x_from, x_to (rel. band front), colours)]
    0: [],
    1: [((-2, 7), None, -12, None)],
    2: [((3, 14), None, -13, None)],
    3: [((4, 15), None, -10, None)],
    4: [((11, 14), -3, None, SKIN), ((15, 21), -2, None, LEATHER)],
    5: [((2, 4), 5, None, None), ((5, 9), 0, None, None)],
    6: [((8, 16), -1, None, None)],
    7: [((13, 17), -5, None, LEATHER)],
}
RUN_SHOULDER = (-3, 6)


def carry(base, cells):
    out, grips = [], []
    for n, src in enumerate(cells):
        cell = dict(src)
        fx, row = band_anchor(cell)
        if base == 'run':
            spec, shoulder = [(r, a, z, o) for r, a, z, o in RUN_ERASE[n]], RUN_SHOULDER
        else:
            spec, shoulder = CARRY_BASE[base]['erase'], CARRY_BASE[base]['shoulder']
        for (r0, r1), a, z, only in spec:
            erase(cell, (row + r0, row + r1), None if a is None else fx + a, None if z is None else fx + z, only)
        sh = (fx + shoulder[0], row + shoulder[1])
        _, wrist, grip = arm(cell, sh, CARRY_UPPER, CARRY_FORE)
        out.append(cell)
        grips.append({'grip': grip, 'wrist': wrist})
    return out, grips


# ---------------------------------------------------------------- throw, land, pull, disappear

THROW_POSES = ((-60, -120), (-25, -15), (40, 35))   # (upper arm, forearm) angles: cocked, released, followed through


def throw(idle):
    """Three frames on the idle's body: wound up (the elbow raised in front, the hand cocked over the head's front), released (the arm reaching
    forward and up), followed through (forward and down). The free arm is erased as in carry idle."""
    out, grips = [], []
    for upper, fore in THROW_POSES:
        cell = dict(idle[0])
        fx, row = band_anchor(cell)
        for (r0, r1), a, z, only in CARRY_BASE['idle']['erase']:
            erase(cell, (row + r0, row + r1), fx + a, None, only)
        dx, dy = CARRY_BASE['idle']['shoulder']
        _, wrist, grip = arm(cell, (fx + dx, row + dy), upper, fore)
        out.append(cell)
        grips.append({'grip': grip, 'wrist': wrist})
    return out, grips


LAND_FROM = 5  # the attack frame whose crouch the landing takes
LAND_ERASE = ((-1, 15), -13)  # rows under the band and the last column behind its front: the extended arm and blade
LAND_SHOULDER = (-11, 4)  # the back shoulder from the band's front end
LAND_ARM = (115, 95)  # upper arm and forearm angles: hanging back and down
GUARD_BACK = 2  # the crossguard behind the fist
LAND_BLADE = (168, 15)  # the blade's angle (back, nearly level) and length


def land(attack):
    """The attack's last crouch (head 32 px up, knees bent) with its sword arm lowered: the arm hangs back and down from the
    back shoulder and the blade points back, low and nearly level, its tip clear of the floor."""
    cell = dict(attack[LAND_FROM])
    fx, row = band_anchor(cell)
    (r0, r1), back = LAND_ERASE
    erase(cell, (row + r0, row + r1), None, fx + back)   # the extended arm, the hilt and the blade (behind the shoulder)
    dx, dy = LAND_SHOULDER
    elbow, wrist, grip = arm(cell, (fx + dx, row + dy), *LAND_ARM)
    for dy in (-1, 0, 1):
        cell[(grip[0] - GUARD_BACK, grip[1] + dy)] = K   # the crossguard behind the fist
    start = (grip[0] - GUARD_BACK - 1, grip[1])
    tip = point(start, *LAND_BLADE)
    for q in line(start, tip):
        cell[q] = G
        cell[(q[0], q[1] + 1)] = g
    return cell, {'grip': grip, 'wrist': wrist}


PULL_FROM_HIT = (2, 3)  # the take-hit frames of the tug and the lift
BACK_HAND = (10, 2, 12)  # the thrown-back hand: columns behind the band's front, rows under it (top, bottom)


def pull(hit, land_cell, land_grip):
    """Tug and lift: the hit's recoil frames, the free hand thrown back at shoulder height (the thread pulls it); land: the
    land frame. The wrist is the hand's back-most pixel, where the thread starts."""
    out, wrists = [], []
    behind, top, bottom = BACK_HAND
    for n in PULL_FROM_HIT:
        cell = dict(hit[n])
        fx, row = band_anchor(cell)
        hand = [p for p, c in cell.items() if c in LEATHER | SKIN and p[0] < fx - behind and row + top <= p[1] <= row + bottom]
        wrist = min(hand, key=lambda p: (p[0], p[1]))   # the back-most pixel of the hand: where the thread pulls
        out.append(cell)
        wrists.append({'wrist': wrist})
    out.append(dict(land_cell))
    wrists.append({'wrist': land_grip['wrist']})
    return out, wrists


GLINT_FRAMES = 4  # the salute's frames, a quarter of the blade each
GLINT_MIN = 2  # pixels of the glint at least


def disappear(attack):
    """The salute of the level end: the attack's raised sword (frame 0) held for 4 frames while a glint runs up the blade:
    the shaded steel of a quarter of the blade turns light, a quarter further each frame."""
    base = attack[0]
    blade = sorted((p for p, c in base.items() if c in STEEL), key=lambda p: -p[1])   # hilt end first
    step = max(GLINT_MIN, len(blade) // GLINT_FRAMES)
    out = []
    for n in range(GLINT_FRAMES):
        cell = dict(base)
        for p in blade[n * step:(n + 1) * step]:
            cell[p] = G
        out.append(cell)
    return out


# ---------------------------------------------------------------- drown: the Swamp's black water takes him

DROWN_HILT_ROW = 24  # the raised sword's steel and hilt lie over this row of attack frame 0; the hand that held it is under it
DROWN_FREE_ARM = ((11, 19), 1)  # the lowered free arm: rows under the band, columns from the band's front on
DROWN_RAISED_ARM = (((-10, 0), 1), ((1, 2), 2), ((3, 5), 1))  # the raised arm, row by row clear of the face
DROWN_GRIP = (-10, -7)  # the raised hand's rows under the band: closed on the hilt, it is drawn again open and empty
DROWN_HAND = ((50, 23), -90)  # the raised wrist and the forearm's angle
DROWN_FRONT = (1, 9)  # the front shoulder from the band's front end
DROWN_BACK = (-8, 6)  # the back one
DROWN_THROWN = (-150, -110)  # (upper arm, forearm): the back arm flung up as he goes in
DROWN_UP = (-115, -80)  # the back arm reaching
DROWN_SLAP = (5, 25)  # the front arm laid on the water


def drown(attack):
    """He goes under without the sword: both arms flung up as he strikes the water, then one hand reaching over him and the other slapping the
    water, by turns. The body and the first raised arm are attack frame 0's; only what is over the water is ever seen."""
    raised = {p: c for p, c in attack[0].items() if c not in STEEL and not (c == K and p[1] < DROWN_HILT_ROW)}
    fx, row = band_anchor(raised)
    (r0, r1), x0 = DROWN_FREE_ARM
    erase(raised, (row + r0, row + r1), fx + x0, None)
    lowered = dict(raised)
    for (r0, r1), x0 in DROWN_RAISED_ARM:
        erase(lowered, (row + r0, row + r1), fx + x0, None)
    erase(raised, (row + DROWN_GRIP[0], row + DROWN_GRIP[1]))
    fist(raised, *DROWN_HAND)
    front, back = ((fx + dx, row + dy) for dx, dy in (DROWN_FRONT, DROWN_BACK))
    out, grips = [], []
    for base, behind, before in ((raised, DROWN_THROWN, None), (raised, None, DROWN_SLAP), (lowered, DROWN_UP, DROWN_SLAP)):
        cell = dict(base)
        grip = None
        if behind:
            _, _, grip = arm(cell, back, *behind, behind=True)
        if before:
            _, _, grip = arm(cell, front, *before)
        out.append(cell)
        grips.append({'grip': grip, 'wrist': None})
    return out, grips


# ---------------------------------------------------------------- ladder: the back view, from the pack's parts

# The pack has no back view. The ladder frames are built symmetric about the body axis (between columns 39 and 40, the
# ladder's centre) at the pack's volume, and only the sword on the back breaks the symmetry:
# - legs: ONE leg, attack frame 0's left leg (loose breeches with their folds, the pack's boot), moved 4 px in so its boot
#   stands on the left rail, and its mirror as the right leg. A raised leg is the same leg with its shin and boot lifted a
#   rung (8 px): the thigh, pointing into the ladder, is foreshortened to nothing and hides under the shin.
# - arms: drawn by `bent_arm` at the pack's sizes (upper arm 5 px of skin, bracer 4 px, fist 4x4); the upper arm rises
#   from the shoulder beside the head, the elbow points out to the side (author, 2026-11-29), the fist is on the rail. The
#   left arm is the mirror of the right one.
# - sword on the back: the idle's blade and hilt, mirrored, laid from the right shoulder to the left hip.
# - drawn in the pack's tones: the back of the head (the band across, its knot), the long hair to the shoulder blades, the
#   bare back (16 px at the shoulders, 12 at the belt, lit shoulder blades, shaded spine) and the belt.
# Hands and feet travel the same: a rung (8 px). Opposite hand and foot go up together.
KEYS = {'H': HAIR, 'h': HAIR_HI, 'z': HAIR_SH, 'R': BAND, 'L': L, 'S': S, 's': s, 'B': B, 'b': b, 'T': T, 't': t,
        'G': G, 'g': g, 'K': K}
HEAD = (34, 25, [          # the head from behind: 10 px (columns 35..44), the band right across and its knot on the right
    '...hhhhhh....',
    '..hHHhHHHh...',
    '.zHHHhHHHHz..',
    '.RRRRRRRRRRR.',
    '.zHHhHHHhHzR.',
    '.zHHhHHHhHz..',
    '.zHHhHHHhHz..',
    '..zHHHHHHz...',
])
HAIR_BACK = (35, 33, [     # the long hair down the back to the shoulder blades, tapering, two lit strands
    '.zHHhHHhz',
    '.zHHhHHhz',
    '..zHhHhz.',
    '..zHhHHz.',
    '...zHHz..',
    '...zHz...',
])
BACK = (32, 33, [          # bare back, 16 px at the shoulders, 12 at the belt; shoulder blades lit, spine shaded
    '..sSSSSSSSSSSs..',
    '.sSSLLSSSSLLSSs.',
    'sSSLLLSSSSLLLSSs',
    'sSSLLLSSSSLLLSSs',
    'sSSSLLSSSSLLSSSs',
    'ssSSSSSssSSSSSss',
    '.sSSSSSssSSSSSs.',
    '.sSSSSSssSSSSSs.',
    '.ssSSSSssSSSSss.',
    '..sSSSSssSSSSs..',
    '..ssSSSssSSSss..',
    '..TTTTTTTTTTTT..',
    '..tTTtTTTTtTTt..',
    '..BBBBBbbBBBBB..',
    '..BBBBbbbbBBBB..',
])
PANTS_TOP = 48            # the leg piece starts at this row (attack frame 0)
LEG_IN = 4                # the leg moves this many px in toward the ladder: its boot on the left rail
RUNG = 8                  # hands and feet climb a rung at a time (the ladder's rungs are 8 px apart)
KNEE_FROM = 53            # the shin's first row in the leg piece
SHOULDER_R = (45, 34)
# the right arm by the hand's height: (elbow, fist top row). High and low are a rung apart, as the feet.
ARM = {'high': ((50, 27), 18), 'mid': ((52, 31), 22), 'low': ((52, 34), 26)}
FIST_COLS = (43, 46)      # the fist on the right rail (the ladder: columns 32..47, rails 34..37 and 42..45)
SWORD_HILT = (48, 28)     # the hilt's top, over the right shoulder beside the hair


def mirror(piece):
    return {(CW - 1 - x, y): c for (x, y), c in piece.items()}


def shifted(piece, dx, dy):
    return {(x + dx, y + dy): c for (x, y), c in piece.items()}


def leg_piece(attack0):
    """Attack frame 0's left leg from PANTS_TOP down, moved LEG_IN toward the axis and cut at it (the right leg is its
    mirror, so the two meet at the crotch)."""
    leg = {p: c for p, c in attack0.items() if p[1] >= PANTS_TOP and p[0] < CW // 2 and c not in STEEL}
    return {p: c for p, c in shifted(leg, LEG_IN, 0).items() if p[0] < CW // 2}


def raised(leg):
    """The leg stepping up a rung: the shin and boot lifted RUNG px over the thigh, which points into the ladder and is
    foreshortened to nothing; a fold of shade where the knee bends."""
    out = {p: c for p, c in leg.items() if p[1] < KNEE_FROM}
    out.update(shifted({p: c for p, c in leg.items() if p[1] >= KNEE_FROM}, 0, -RUNG))
    fold = KNEE_FROM - RUNG
    for (x, y), c in list(out.items()):
        if y == fold and c == B:
            out[(x, y)] = b
    return out


HILT_BOX = (32, 40)  # the idle's hilt: its ink left of this column and under this row


def sword_piece(idle0):
    """The idle's sword (blade and hilt, facing down and forward from the hand), mirrored and laid on the back: the hilt over
    the right shoulder, the blade down to the left hip."""
    blade = {p: c for p, c in idle0.items() if c in STEEL or (c == K and p[0] < HILT_BOX[0] and p[1] > HILT_BOX[1])}
    top = min((p for p in blade if blade[p] == K), key=lambda p: (p[1], -p[0]))   # the hilt's top
    m = mirror(blade)
    hx, hy = CW - 1 - top[0], top[1]
    return shifted(m, SWORD_HILT[0] - hx, SWORD_HILT[1] - hy)


def place(cell, part):
    x0, y0, rows = part
    for dy, row in enumerate(rows):
        for dx, ch in enumerate(row):
            if ch != '.':
                cell[(x0 + dx, y0 + dy)] = KEYS[ch]


TURNED_HEAD = {(35, 29): S, (36, 29): S, (34, 30): S, (35, 30): K, (36, 30): S, (34, 31): S, (35, 31): S, (36, 31): s,
               (35, 32): s}  # the cheek, the eye and the nose at the head's left edge


def turned_head(cell):
    """Climbing down: the head turned to look down over the left shoulder: the cheek, an eye and the nose show at the left
    edge of the hair, under the band."""
    cell.update(TURNED_HEAD)


UPPER_ARM_WIDTH = 5  # the ladder arm's sizes, the pack's: skin upper arm, leather bracer, square fist
BRACER_WIDTH = 4
FIST = 4


def bent_arm(level):
    """The right arm with its hand at `level` (ARM): a 5 px skin upper arm from the shoulder out to the elbow, a 4 px
    leather forearm up and in to the wrist, a 4x4 fist on the rail; the pack's arm sizes (attack frame 0: upper arm 4..5,
    bracer 4). The upper arm is lit on its top side, the forearm on its outer side."""
    elbow, top = ARM[level]
    cell = {}
    wrist = ((FIST_COLS[0] + FIST_COLS[1]) // 2 + 1, top + FIST)
    segment(cell, SHOULDER_R, elbow, (L, S, s), width=UPPER_ARM_WIDTH)
    segment(cell, elbow, wrist, (T, T, t), width=BRACER_WIDTH)
    for y in range(top, top + FIST):
        for x in range(FIST_COLS[0], FIST_COLS[1] + 1):
            cell[(x, y)] = t if y == top + FIST - 1 or x == FIST_COLS[0] else T
    return cell


# (left hand, right hand, left foot up, right foot up): opposite hand and foot climb together
LADDER_POSES = {
    'left_up':  ('high', 'low', False, True),
    'pass':     ('mid', 'mid', False, False),
    'right_up': ('low', 'high', True, False),
    'hold':     ('mid', 'mid', False, False),
}


def ladder_frame(parts, pose, down=False):
    leg = parts
    lh, rh, lf, rf = LADDER_POSES[pose]
    cell = {}
    cell.update(raised(leg) if lf else leg)
    cell.update(mirror(raised(leg) if rf else leg))
    place(cell, BACK)
    for p, c in SWORD.items():
        cell[p] = c
    # the hands hold the ladder in front of him: the head and the hair are drawn over the arms
    cell.update(mirror(bent_arm(lh)))
    cell.update(bent_arm(rh))
    place(cell, HAIR_BACK)
    place(cell, HEAD)
    if down:
        turned_head(cell)
    drop = CH - 1 - max(p[1] for p in cell)    # stand on the last row
    return {(x, y + drop): c for (x, y), c in cell.items()}


SWORD = {}


def ladder(attack, idle):
    SWORD.update(sword_piece(idle[0]))
    leg = leg_piece(attack[0])
    up = [ladder_frame(leg, p) for p in ('left_up', 'pass', 'right_up', 'pass')]
    down = [ladder_frame(leg, p, down=True) for p in ('right_up', 'pass', 'left_up', 'pass')]
    return up, down, [ladder_frame(leg, 'hold')]


# ---------------------------------------------------------------- export

FREE_HAND = (4, 8, 20)  # the attack's free fist: columns ahead of the band's front, rows under it (exclusive)
LUNGE_FROM = 4  # the attack's lunge frames start here
CHEST_ROWS = 9  # the chest's row under the band in them
HIT_FRAMES = slice(1, 3)  # the take-hit flash and recoil


def chest(cell, y):
    """The front-most skin pixel of row y: where an object held to the chest is drawn."""
    return max((p for p, c in cell.items() if p[1] == y and c in SKIN), key=lambda p: p[0])


def export():
    idle, run, jump, fall = load('idle'), load('run'), load('jump'), load('fall')
    attack, hit = load('attack'), load('take_hit')
    save('hit', hit[HIT_FRAMES])   # the flash, then the recoil (0.2 s)
    grips = {}
    for base, cells in (('idle', idle), ('run', run), ('jump', jump), ('fall', fall)):
        out, g_ = carry(base, cells)
        save(f'carry_{base}', out)
        grips[f'carry_{base}'] = g_
    out, g_ = throw(idle)
    save('throw', out)
    grips['throw'] = g_
    land_cell, land_grip = land(attack)
    save('land', [land_cell])
    grips['land'] = [land_grip]
    out, w = pull(hit, land_cell, land_grip)
    save('pull', out)
    grips['pull'] = w
    save('disappear', disappear(attack))
    save('hang', [fall[0], fall[-1]])   # #956 (D251): the pack's fall frames, legs dangling, for a hero hanging in a snare
    out, g_ = drown(attack)
    save('drown', out)
    grips['drown'] = g_
    up, down, hold = ladder(attack, idle)
    save('ladder_up', up)
    save('ladder_down', down)
    save('ladder_hold', hold)
    # an attack while carrying plays the plain attack: the object stays in the free hand, which hangs in front in frames
    # 0..3 (its lowest leather pixel 5 px or more ahead of the face) and is hidden behind the lunging body in 4..5
    attack_grips = []
    for n, cell in enumerate(attack):
        fx, row = band_anchor(cell)
        ahead, top, bottom = FREE_HAND
        hand = [p for p, c in cell.items() if c in LEATHER and p[0] > fx + ahead and row + top < p[1] < row + bottom]
        # in the lunge the hand is hidden: the object is held against the chest, its front edge 9 rows under the band
        grip = max(hand, key=lambda p: (p[1], p[0])) if n < LUNGE_FROM and hand else chest(cell, row + CHEST_ROWS)
        attack_grips.append({'grip': grip, 'wrist': None})
    grips['attack'] = attack_grips
    (OUT / 'grips.json').write_text(json.dumps(grips, indent=1) + '\n')


if __name__ == '__main__':
    export()
