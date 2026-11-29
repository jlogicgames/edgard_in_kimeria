#!/usr/bin/env python3
"""Edgard from Hero Knight 2 (#706, D168): recolour the pack's sheets into Edgard's colours, region by region.

Source: art/hero/knight/source/Sprites/*.png, Hero Knight 2 by LuizMelo (CC0, art/hero/knight/source/License.txt), one clip
per sheet, 140x140 frames in a row, the figure facing right with its feet on row 82 and its body axis on x 70.

The pack shares colours between parts (the helmet's lavender is also the pauldrons and knee pads, the purple cloth is the
arms, the torso and the legs, the red tabard covers the chest and hangs between the legs), so a colour cannot be mapped once.
Each frame is split into regions first, then each region takes its own map:
  head   the helmet (flood fill from its top): hair, a red headband on the row over the visor, the face behind the visor;
         a hair tail is painted down the back of the neck (the one place the shape changes);
  upper  everything above the belt: the cloth, the tabard, the pauldrons and the collar become bare skin;
  lower  everything below the belt: the cloth and the tabard become blue breeches, the knee pads too;
  leather (gloves, belt, boots) and the blade keep their roles in Edgard's browns and steel.
The attack crescent (frame 4) is rebuilt smaller so its reach matches the sword box, and the legs the pack hid under it are
taken from frame 5, the same crouch (see `trim_crescent`).

Output: OUT/<clip>.png in cells of CELL_W x CELL_H, feet on the last row, body axis between columns PIVOT_X - 1 and PIVOT_X,
with the moon rim on top edges (D92, `finish`); <clip>-norim.png is the same sheet before the rim. `tools/hero_sprites.py` runs
it into a scratch directory and packs the game's sheets; run alone (OUT defaults to art/hero/knight/out, not tracked) it is a
preview. Usage: python3 tools/hero_knight_recolour.py [--palette-only]
"""
import sys
from collections import deque
from pathlib import Path
from PIL import Image
import moon_rim

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / 'art/hero/knight/source/Sprites'
OUT = ROOT / 'art/hero/knight/out'
SRC_FRAME = 140
SRC_AXIS = 70
SRC_FLOOR = 82
CELL_W = 80
CELL_H = 64
PIVOT_X = 40
RGBA = 4  # bytes per pixel
RGB = 3  # the colour channels of a pixel, alpha after them
ALPHA = 3  # the alpha channel's index
CHANNEL = 8  # bits per channel
CHANNEL_MAX = 0xff
OPAQUE = 255
DX = PIVOT_X - SRC_AXIS
DY = CELL_H - 1 - SRC_FLOOR
# The pack draws its run 10 px ahead of the idle (the tabard's centre is at x 80 in the run, 69 in the idle): shifted back here,
# so idle -> run does not jump. Shifts inside a clip (the attack's lunge, the hit's recoil) are the pack's motion and stay.
CLIP_SHIFT = {'run': -10}
# take_hit is the pack's whole clip, written only as the source of `hit` (its flash and recoil, frames 1 and 2) and of the
# thread pull's tug and lift (frames 2 and 3) in tools/hero_knight_clips.py.
CLIPS = {'idle': 'Idle', 'run': 'Run', 'jump': 'Jump', 'fall': 'Fall', 'attack': 'Attack', 'take_hit': 'Take Hit'}

# The pack's 15 colours by role.
HELM_LIGHT = 0xc3cbdb
HELM = 0xa096d1
HELM_SHADE = 0x81709a
CLOTH = 0x62507e
CLOTH_SHADE = 0x442b61
TABARD = 0xce2038
TABARD_SHADE = 0x8a0b41
LEATHER = 0x915816
LEATHER_SHADE = 0x79390a
GOLD = 0xceaf47
NECK = 0x32222e
DARK = 0x252a32
DARKEST = 0x14161f
BLADE = 0xfcfcfc
BLADE_HI = 0xffffff
HELM_SET = {HELM_LIGHT, HELM, HELM_SHADE, DARK}
CLOTHES = {CLOTH, CLOTH_SHADE, TABARD, TABARD_SHADE}

# Edgard (docs/ART_DIRECTION.md, "The hero"): the D79 colours, plus two hair tones for the helmet's three.
INK = 0x0b0814
HAIR_HI = 0x3a2f45   # the hair's shade is the ink: frees a palette slot
HAIR = 0x241a26
HAIR_SHADE = 0x0b0814
HAIR_MOON = 0x9aa6b4  # the moon rim on the hair: the steel's shade, darker than the pale rim (no cap over the band)
SIDE_RIM = 0x5a6383  # the back view's left and right rim (ladder): a dim moon blue, so the figure is not outlined
BAND = 0xc22a24
SKIN_LIGHT = 0xe6a86c
SKIN = 0xc27a45
SKIN_SHADE = 0x8c4f2b
PANTS = 0x2f4a8a
PANTS_SHADE = 0x1f2f5c
BOOT = 0x7a4a26
BOOT_SHADE = 0x4e2c16
STEEL = 0xd4dce4
STEEL_SHADE = 0x9aa6b4

LEATHER_MAP = {LEATHER: BOOT, LEATHER_SHADE: BOOT_SHADE}
UPPER_MAP = {CLOTH: SKIN, CLOTH_SHADE: SKIN_SHADE, TABARD: SKIN_LIGHT, TABARD_SHADE: SKIN,
             HELM_LIGHT: SKIN_LIGHT, HELM: SKIN, HELM_SHADE: SKIN_SHADE, GOLD: SKIN_LIGHT, NECK: SKIN_SHADE}
LOWER_MAP = {CLOTH: PANTS, CLOTH_SHADE: PANTS_SHADE, TABARD: PANTS, TABARD_SHADE: PANTS_SHADE,
             HELM_LIGHT: PANTS, HELM: PANTS, HELM_SHADE: PANTS_SHADE, GOLD: PANTS, NECK: PANTS_SHADE}
HAIR_MAP = {HELM_LIGHT: HAIR_HI, HELM: HAIR, HELM_SHADE: HAIR_SHADE, DARK: HAIR_SHADE}
BLADE_MAP = {BLADE: STEEL, BLADE_HI: STEEL, DARK: INK, DARKEST: INK}
# The palette-only variant: one colour for one colour, the knight's costume kept (helmet as hair, tabard red, cloth blue).
PALETTE_ONLY = {HELM_LIGHT: HAIR_HI, HELM: HAIR, HELM_SHADE: HAIR_SHADE, DARK: INK, DARKEST: INK,
                CLOTH: PANTS, CLOTH_SHADE: PANTS_SHADE, TABARD: BAND, TABARD_SHADE: 0x7a1a1a,
                LEATHER: BOOT, LEATHER_SHADE: BOOT_SHADE, GOLD: SKIN, NECK: SKIN_SHADE, BLADE: STEEL, BLADE_HI: STEEL}

# The sword box of #705 (PR 708) in cell terms: 22 px ahead of a 14x28 body, 12 behind, 18 above; the body's centre is the axis.
BODY_HALF = 7
BODY_H = 28
REACH_AHEAD = BODY_HALF + 22
REACH_BEHIND = BODY_HALF + 12
REACH_ABOVE = BODY_H + 18
CRESCENT_FRAME = 4
LEGS_FROM = 66  # source row: the crescent frame's legs are taken from the next frame from here down (its blade lies above)
TAIL_ROWS = 6
TAIL_OUT = 2  # the hair falls this far behind the head's back edge
TAIL_STRAIGHT = 3  # ... straight for these rows under the head, then tapering in a column a row
LEGS_SLACK = 4  # the crescent frame's legs: columns from this far behind the body's back edge
HAND_CLEAR = 3  # a trail seed lies this far from any figure pixel (the sword touches the hand)
TRAIL_MIN = 200  # fewer white pixels than this is a blade, not the crescent
SUBSAMPLES = 4  # per side of a pixel, when the crescent is resampled
HALF = .5  # a subsample's centre
HEAD_ROWS = 8  # the helmet's height
HEAD_BEHIND = 3  # columns of the head behind the helmet's top-left light pixel
HEAD_AHEAD = 6  # ... and ahead of it
FACE_COLUMNS = 4  # a turned head without a visor: its face is the front columns
BELT_FROM = 7  # the belt is searched from this many rows under the helmet
BELT_TO = 14  # ... to this many
BELT_SLACK = 4  # columns behind the head the belt may start
BELT_PIXELS = 2  # leather pixels in a row that make it the belt
BELT_DEFAULT = 10  # the belt's row under the helmet when none is found


def code(pixel):
    red, green, blue = pixel[:RGB]
    return (red << 2 * CHANNEL) | (green << CHANNEL) | blue


def rgba(value):
    return (value >> 2 * CHANNEL, (value >> CHANNEL) & CHANNEL_MAX, value & CHANNEL_MAX, OPAQUE)


def frame_codes(sheet, n):
    """{(x, y): colour} of frame n's opaque pixels, in source frame coordinates."""
    px = sheet.load()
    return {(x, y): code(px[n * SRC_FRAME + x, y]) for x in range(SRC_FRAME) for y in range(sheet.height)
            if px[n * SRC_FRAME + x, y][ALPHA]}


def crescent_pixels(pix):
    """The white trail: blade-white pixels not within 2 px of the figure (the sword itself touches the figure's hand)."""
    white = {p for p, c in pix.items() if c in (BLADE, BLADE_HI)}
    figure = {p for p, c in pix.items() if c not in (BLADE, BLADE_HI)}
    near = range(-HAND_CLEAR, HAND_CLEAR + 1)
    seeds = [p for p in white if all((p[0] + dx, p[1] + dy) not in figure for dx in near for dy in near)]
    # the trail is the big white component away from the hand: flood from the seeds through white
    seen, todo = set(seeds), deque(seeds)
    while todo:
        x, y = todo.popleft()
        for q in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if q in white and q not in seen:
                seen.add(q)
                todo.append(q)
    return seen


def trim_crescent(pix, legs):
    """Rebuild the attack trail inside the sword box: the pack's crescent scaled about a fixed point so it ends REACH_AHEAD in
    front of the axis and REACH_BEHIND behind it, sampled by area (a target pixel is trail when half its source area is)."""
    trail = crescent_pixels(pix)
    if len(trail) < TRAIL_MIN:
        return pix, set()
    xs, ys = [p[0] for p in trail], [p[1] for p in trail]
    left, right, top, bottom = min(xs), max(xs) + 1, min(ys), max(ys) + 1
    front, back = SRC_AXIS + REACH_AHEAD, SRC_AXIS - REACH_BEHIND
    scale = (front - back) / (right - left)
    cx = (back * right - front * left) / ((right - left) - (front - back)) if scale != 1 else left
    floor = SRC_FLOOR + 1
    new_bottom = floor - 1   # keep the trail's lowest row just over the floor line, as the pack does
    cy = (new_bottom - scale * bottom) / (1 - scale)
    if floor - (cy + scale * (top - cy)) > REACH_ABOVE:
        raise SystemExit('trimmed crescent rises over the sword box')
    out = {p: c for p, c in pix.items() if p not in trail}
    # the pack draws no legs under its crescent: the crouch of the next frame (same head height) fills them in
    pasted = set()
    for p, c in legs.items():
        if p not in out:
            out[p] = c
            pasted.add(p)
    new = set()
    sub = SUBSAMPLES
    for ty in range(int(cy + scale * (top - cy)) - 1, new_bottom + 1):
        for tx in range(back - 1, front + 1):
            hits = 0
            for sy in range(sub):
                for sx in range(sub):
                    ox = cx + (tx + (sx + HALF) / sub - cx) / scale
                    oy = cy + (ty + (sy + HALF) / sub - cy) / scale
                    hits += (int(ox), int(oy)) in trail
            # the trail is in front of the legs, as the pack draws it (author, 2026-11-29), and behind the rest of him
            if hits * 2 >= sub * sub and ((tx, ty) not in out or (tx, ty) in pasted):
                out[(tx, ty)] = BLADE
                new.add((tx, ty))
    return out, new


def flood(pix, start, allowed, limit_y):
    seen, todo = {start}, deque([start])
    while todo:
        x, y = todo.popleft()
        for q in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if q not in seen and q[1] <= limit_y and pix.get(q) in allowed:
                seen.add(q)
                todo.append(q)
    return seen


def head_region(pix, blade):
    """The helmet: flooded from its topmost light pixel that has the helmet's mid tone under it, at most 8 rows tall."""
    tops = sorted((p for p, c in pix.items() if c == HELM_LIGHT and p not in blade and pix.get((p[0], p[1] + 1)) == HELM),
                  key=lambda p: (p[1], p[0]))
    top = tops[0]
    # at most 10 columns round the top: a pauldron raised beside the helmet (the fall) is not head
    return {p for p in flood(pix, top, HELM_SET, top[1] + HEAD_ROWS - 1) if top[0] - HEAD_BEHIND <= p[0] <= top[0] + HEAD_AHEAD}


def waist(pix, head):
    """The belt's top row: the first row from 7 rows under the helmet with two leather pixels under the head's span (4 px of
    slack behind it), which is where the pack draws the belt in every pose (the forearms and the hilt hand lie outside it)."""
    hx0, hx1 = min(p[0] for p in head), max(p[0] for p in head)
    hy1 = max(p[1] for p in head)
    for y in range(hy1 + BELT_FROM, hy1 + BELT_TO):
        if sum(1 for x in range(hx0 - BELT_SLACK, hx1 + 1) if pix.get((x, y)) in LEATHER_MAP) >= BELT_PIXELS:
            return y
    return hy1 + BELT_DEFAULT


def blade_pixels(pix):
    """The sword: white pixels and the steel shading and dark hilt pixels touching them (flooded over blade colours)."""
    white = [p for p, c in pix.items() if c in (BLADE, BLADE_HI)]
    seen, todo = set(white), deque(white)
    while todo:
        x, y = todo.popleft()
        for q in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1), (x + 1, y + 1), (x - 1, y - 1), (x + 1, y - 1), (x - 1, y + 1)):
            if q not in seen and pix.get(q) in (BLADE, BLADE_HI, HELM_LIGHT, DARK, DARKEST):
                c = pix[q]
                # steel shading (lavender light) only right beside white; dark only as the hilt (darkest, or dark next to darkest)
                near = [pix.get((q[0] + a, q[1] + b)) for a in (-1, 0, 1) for b in (-1, 0, 1)]
                if c == HELM_LIGHT and (HELM in near or HELM_SHADE in near):
                    continue   # a helmet or knee-pad highlight, not the blade's
                seen.add(q)
                todo.append(q)
    return seen


def recolour(pix, palette_only=False):
    if palette_only:
        return {p: PALETTE_ONLY[c] for p, c in pix.items()}
    if all(c in (BLADE, BLADE_HI) for c in pix.values()):
        return {p: STEEL for p in pix}   # the take-hit flash: the whole silhouette in one light colour
    blade = blade_pixels(pix)
    head = head_region(pix, blade)
    belt_lo = waist(pix, head)
    visor = [p for p in head if pix[p] == DARK]
    hx0 = min(p[0] for p in head)
    out = {}
    if visor:
        vx0, vy0 = min(p[0] for p in visor), min(p[1] for p in visor)
    else:   # no visor drawn (a turned head): the face is the front 4 columns of the lower half
        vx0, vy0 = max(p[0] for p in head) - FACE_COLUMNS + 1, min(p[1] for p in head) + HEAD_ROWS // 2
    for p, c in pix.items():
        x, y = p
        if p in blade:
            out[p] = STEEL_SHADE if c == HELM_LIGHT else BLADE_MAP[c]
        elif p in head:
            if y == vy0 - 1:
                out[p] = BAND
            elif x >= vx0 - 1 and y >= vy0:
                out[p] = SKIN_SHADE if c == HELM_SHADE else SKIN
            else:
                out[p] = HAIR_MAP[c]
        elif c in LEATHER_MAP:
            out[p] = LEATHER_MAP[c]
        elif c in (DARK, DARKEST):
            out[p] = INK
        elif y < belt_lo:
            out[p] = UPPER_MAP[c]
        else:
            out[p] = LOWER_MAP[c]
    if visor:   # the eye: one ink pixel in the face, two columns behind its front edge
        fx = max(p[0] for p in head if p[1] == vy0)
        out[(fx - 1, vy0 + 1)] = INK
    # the hair: long hair falls behind the face and down the back of the neck to the shoulder blades, 4 px wide and
    # tapering, over whatever is drawn there (the one place the pack's shape changes)
    hy1 = max(p[1] for p in head)
    for y in range(vy0, hy1 + TAIL_ROWS + 1):
        below = y - hy1
        left = hx0 - TAIL_OUT + max(0, below - TAIL_STRAIGHT)
        right = hx0 + 1 if below < TAIL_ROWS - 1 else hx0
        for x in range(left, right + 1):
            if (x, y) in head and x >= vx0 - 1:
                continue
            out[(x, y)] = HAIR_SHADE if x == left else HAIR
    return out


def image(pixels, size):
    """An RGBA image of `size` from {(x, y): colour}: the cell's recoloured pack pixels, written as one buffer."""
    width, height = size
    data = bytearray(width * height * RGBA)
    for (x, y), c in pixels.items():
        at = (y * width + x) * RGBA
        data[at:at + RGBA] = bytes(rgba(c))
    return Image.frombytes('RGBA', size, bytes(data))


def to_cell(pix, shift=0):
    moved = {}
    for (x, y), c in pix.items():
        tx, ty = x + DX + shift, y + DY
        if not (0 <= tx < CELL_W and 0 <= ty < CELL_H):
            raise SystemExit(f'pixel ({x}, {y}) falls outside the {CELL_W}x{CELL_H} cell')
        moved[(tx, ty)] = c
    return image(moved, (CELL_W, CELL_H))


def finish(sheet):
    """The moon rim of a sheet of cells (D92), light from above only:
    - up (as the fairy, #338): the pale rim on every edge with nothing above it. Never on the sides or underneath: the pack
      draws no ink contour, so a side rim outlines the figure in pale blue (author, 2026-11-29: light falls from above, and
      nothing lights the contour from below);
    - on the hair the up rim takes HAIR_MOON, darker than the pale rim, so the crown does not read as a cap over the band
      (author's remark, 2026-11-29); the hair's left and right edges take the dim SIDE_RIM.
    The hair's shade is the ink, so an ink edge (the hilt) is rimmed as hair."""
    up = moon_rim.rim(sheet, (CELL_W, CELL_H), sides=moon_rim.UP_SIDE)
    side = moon_rim.rim(sheet, (CELL_W, CELL_H), colour=rgba(SIDE_RIM)[:RGB]).load()
    src, out = sheet.load(), up.load()
    hair = {rgba(c) for c in (HAIR_HI, HAIR, HAIR_SHADE)}
    for y in range(sheet.height):
        for x in range(sheet.width):
            if out[x, y] != src[x, y]:
                if src[x, y] in hair:
                    out[x, y] = rgba(HAIR_MOON)
            elif side[x, y] != src[x, y] and src[x, y] in hair:
                out[x, y] = side[x, y]
    return up


def export(palette_only=False):
    OUT.mkdir(parents=True, exist_ok=True)
    sheets = {}
    for clip, name in CLIPS.items():
        if palette_only and clip != 'idle':
            continue   # the variant is shown on the idle only
        sheet = Image.open(SOURCE / f'{name}.png').convert('RGBA')
        count = sheet.width // SRC_FRAME
        out = Image.new('RGBA', (CELL_W * count, CELL_H))
        for n in range(count):
            pix = frame_codes(sheet, n)
            if clip == 'attack' and n == CRESCENT_FRAME and not palette_only:
                legs = {p: c for p, c in frame_codes(sheet, n + 1).items() if p[1] >= LEGS_FROM and p[0] >= SRC_AXIS - BODY_HALF - LEGS_SLACK}
                pix, _ = trim_crescent(pix, legs)
            out.paste(to_cell(recolour(pix, palette_only), CLIP_SHIFT.get(clip, 0)), (n * CELL_W, 0))
        suffix = '-palette-only' if palette_only else ''
        out.save(OUT / f'{clip}{suffix}-norim.png')
        # D92: the dark edges facing up turn moon blue. Up only (as the fairy, #338): the pack draws no ink contour, so the
        # full rim (up, left, right) outlines the figure in pale blue; up alone passes the active tier (worst 0.288, run).
        if clip == 'take_hit':
            continue
        out = finish(out)
        out.save(OUT / f'{clip}{suffix}.png')
        sheets[clip] = out
    return sheets


if __name__ == '__main__':
    export('--palette-only' in sys.argv)
