#!/usr/bin/env python3
"""Validate Trigger -> mechanism links in every Tiled map, with errors that name the object.

A Trigger links to a mechanism (Actionable, Escalator or Ladder, in SpawnPoints) through its
`target` object property. A Trigger with no `target` is a legacy name link and must match by name.
The rules mirror RoomChecks.trigger, so a map that passes here loads in the game.
"""
import argparse
import math
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET
import tmx

ROOT = Path(__file__).resolve().parents[1]
MAPS = ROOT / 'assets' / 'tiles'
MECHANISMS = ('Actionable', 'Escalator', 'Ladder')
# A room marker: a long room or, with the decoy portal (D205, #854), a side room; both own the objects inside them.
ROOM_KINDS = ('Room', 'SideRoom')
BOSS_LIFT_RISE = 32.0  # BossLift.RISE_PX: how far the forest boss lifts its platforms (#699, D174)
ACTIONABLE_KINDS = ('Torch', 'Wall')
# Proximity traps (D44): mirror ThornTrap.problem for what a map can say; the game also checks the hero entrance.
THORNS = ('ThornRoot', 'ThornTuft')
# Explosive traps (D47): mirror ExplosiveTrap.problem (bypass = the thorn jump envelope, blast square clear of standing places).
EXPLOSIVES = ('ExplosiveStump', 'ExplosiveRoot')
BLAST_SIZE = 64.0
# Honey fungus pair (D63, #295): mirror FungusTrap.problem (thorn jump envelope, zone off the entrance, lethal cloud kept clear).
FUNGI = ('HoneyFungus', 'FalseHoneyFungus')
FUNGUS_ZONE_ABOVE, FUNGUS_MIN_HARMLESS_ZONE, FUNGUS_CLEARANCE, FUNGUS_CLOUD = 32.0, 24.0, 48.0, 24.0
# Rhythmic forest traps (D46). Mirrors Puffball.validate / ThornVine.validate / FallingPlatform.Skin in Java.
PUFFBALL_MIN_CALM = 0.8
VINE_MIN_PERIOD, VINE_AMPLITUDE = 3.5, (35.0, 60.0)

SKINS = ('', 'log', 'branch', 'plank', 'crust')
PLATFORM_SKINS = ('', 'branch', 'lodge')  # StaticPlatform.Skin (#349, D80, D355)
LODGE_TOP = 64  # StaticPlatform.LODGE_WIDTH
VINE_HALF_WIDTH = 4.0
PUFFBALL_CLOUD, PUFFBALL_INSET = 24.0, 2.0
# Player hitbox in its 48x48 box (D166): offset x, offset y, width, height. Mirrors Player.BODY_* (pinned by
# test_check_tiled_links.HeroBodyTest) and is the one copy every check below reads.
HERO_BODY = (17.0, 20.0, 14.0, 28.0)


def hero_body_at(x, y):
    """The hero's body when his 48x48 box stands at (x, y), as RoomChecks.standingPlaces builds the entrance."""
    return (x + HERO_BODY[0], y + HERO_BODY[1], HERO_BODY[2], HERO_BODY[3])


def rhythm_number(o, key, default, errors):
    raw = prop(o, key).strip()
    if not raw:
        return default
    try:
        value = float(raw)
    except ValueError:
        errors.append(f"{kind(o)} {describe(o)}: property {key} = '{raw}' is not a number")
        return None
    if not math.isfinite(value):
        errors.append(f"{kind(o)} {describe(o)}: property {key} = '{raw}' is not finite")
        return None
    return value


def box(o):
    return (float(o.get('x', 0)), float(o.get('y', 0)), float(o.get('width', 0)), float(o.get('height', 0)))


def overlaps(a, b):
    return a[0] < b[0] + b[2] and b[0] < a[0] + a[2] and a[1] < b[1] + b[3] and b[1] < a[1] + a[3]


def segment_hits(seg, rect):
    """Slab test of a segment against a box (mirror of ThornVine.segmentHitsBox)."""
    (x0, y0, x1, y1), (minx, miny, maxx, maxy) = seg, rect
    t0, t1, dx, dy = 0.0, 1.0, x1 - x0, y1 - y0
    for p, q in ((-dx, x0 - minx), (dx, maxx - x0), (-dy, y0 - miny), (dy, maxy - y0)):
        if p == 0:
            if q < 0:
                return False
        else:
            t = q / p
            if p < 0:
                if t > t1:
                    return False
                t0 = max(t0, t)
            else:
                if t < t0:
                    return False
                t1 = min(t1, t)
    return True


def vine_ever_lethal(o, amplitude, area):
    x, y, w, h = box(o)
    ax = x + w / 2
    grown = (area[0] - VINE_HALF_WIDTH, area[1] - VINE_HALF_WIDTH,
             area[0] + area[2] + VINE_HALF_WIDTH, area[1] + area[3] + VINE_HALF_WIDTH)
    steps = int(amplitude * 2 / 0.5) + 1
    for i in range(steps + 1):
        a = math.radians(-amplitude + min(i * 0.5, amplitude * 2))
        sin, cos = math.sin(a), math.cos(a)
        if segment_hits((ax + h * 0.5 * sin, y + h * 0.5 * cos, ax + h * sin, y + h * cos), grown):
            return True
    return False


def puffball_ever_lethal(o, area):
    x, y, w, h = box(o)
    cloud = (x + w / 2 - PUFFBALL_CLOUD / 2 + PUFFBALL_INSET, y + h - PUFFBALL_CLOUD + PUFFBALL_INSET,
             PUFFBALL_CLOUD - 2 * PUFFBALL_INSET, PUFFBALL_CLOUD - 2 * PUFFBALL_INSET)
    return overlaps(cloud, area)


def bramble_band(o):
    """The full-reach lethal band (x, y, w, h) of a bramble: floor - 18 down to floor - 2 (world Y grows downward)."""
    x, y, w, h = box(o)
    floor = y + h
    return (x, floor - BRAMBLE_BAND_TOP, w, BRAMBLE_BAND_TOP - BRAMBLE_BAND_BOTTOM)


def spans_cover(spans, start, end, tolerance):
    """Bramble.covers: merged spans (gaps up to the tolerance allowed) cover start..end."""
    covered = start
    for a, b in sorted(spans):
        if a <= covered + tolerance:
            covered = max(covered, b)
    return covered >= end - tolerance


FLOOR_COVER_TOLERANCE = 0.5


def floor_cover(blocks, floor, start, end):
    """FloorCover.covers (#977): boxes (x, y, w, h) with their top nearer than 0.5 to `floor`, side by side, cover `start`..`end` to the very end;
    a block may start 0.5 past the covered end and counts only if it reaches more than 0.5 beyond it or the end of the stretch."""
    covered, progress = start, True
    while covered < end and progress:
        progress = False
        for bx, by, bw, bh in blocks:
            if abs(by - floor) < FLOOR_COVER_TOLERANCE and bx <= covered + FLOOR_COVER_TOLERANCE and (bx + bw > covered + FLOOR_COVER_TOLERANCE or bx + bw >= end):
                covered, progress = bx + bw, True
    return covered >= end


def bramble_placement(root, o, right):
    """Bramble.placementProblem: the root edge against a solid face over the band, floor under the tip end and beyond."""
    x, y, w, h = box(o)
    floor, root_x = y + h, x + w if right else x
    collisions = [c for c in layers(root).get('Collisions', []) if kind(c) != 'QuickSand']
    face = [(box(c)[1], box(c)[1] + box(c)[3]) for c in collisions if kind(c) != 'Platform'
            and abs((box(c)[0] if right else box(c)[0] + box(c)[2]) - root_x) < BRAMBLE_TOLERANCE]
    if not spans_cover(face, floor - BRAMBLE_BAND_TOP, floor - BRAMBLE_BAND_BOTTOM, BRAMBLE_TOLERANCE):
        return f"its root edge (x {root_x}) is not against a solid face over the band"
    tip = x if right else x + w
    if not floor_cover([box(c) for c in collisions], floor, tip - BRAMBLE_CLEAR, tip + BRAMBLE_CLEAR):
        return f"needs floor at y {floor} under the tip end and {BRAMBLE_CLEAR} px beyond it"
    return None


def check_bramble(root, spawn, o):
    errors = []
    unknown = [p.get('name') for p in o.findall('properties/property') if p.get('name') not in BRAMBLE_PROPERTIES]
    if unknown:
        return [f"Bramble {describe(o)}: unknown property {unknown[0]}"]
    if prop(o, 'root') not in ('left', 'right'):
        return [f"Bramble {describe(o)}: property root must be left or right"]
    period, phase = rhythm_number(o, 'period', BRAMBLE_DEFAULT_PERIOD, errors), rhythm_number(o, 'phase', 0.0, errors)
    hold = rhythm_number(o, 'hold', BRAMBLE_DEFAULT_HOLD, errors)
    if None in (period, phase, hold):
        return errors
    _, _, w, h = box(o)
    needed = TRAP_WARNING_ASSISTED + BRAMBLE_GROW + hold + BRAMBLE_RETRACT + BRAMBLE_MIN_REST
    if h != BRAMBLE_HEIGHT:
        return [f"Bramble {describe(o)}: height must be {BRAMBLE_HEIGHT}"]
    if not BRAMBLE_REACH[0] <= w <= BRAMBLE_REACH[1]:
        return [f"Bramble {describe(o)}: width (the reach) must be {BRAMBLE_REACH[0]} to {BRAMBLE_REACH[1]}"]
    if not BRAMBLE_HOLD[0] <= hold <= BRAMBLE_HOLD[1]:
        return [f"Bramble {describe(o)}: hold must be {BRAMBLE_HOLD[0]} to {BRAMBLE_HOLD[1]}"]
    if shorter(period, needed):
        return [f"Bramble {describe(o)}: period {period} is shorter than assisted warning + grow + hold + retract + minimum rest = {needed}"]
    problem = bramble_placement(root, o, prop(o, 'root') == 'right')
    if problem:
        return [f"Bramble {describe(o)}: {problem}"]
    return [f"Bramble {describe(o)}: its danger area covers the room {name}"
            for name, area in standing_places(root, spawn, o) if overlaps(bramble_band(o), area)]


def standing_places(root, spawn, o):
    """Where the hero must be able to stand in the room owning o: entrance body, exit and return portal (RoomChecks.standingPlaces)."""
    rooms = [r for r in layers(root).get('Rooms', []) if kind(r) in ROOM_KINDS]
    cx, cy = box(o)[0] + box(o)[2] / 2, box(o)[1] + box(o)[3] / 2
    places = []
    owner = None
    for r in rooms:
        rx, ry, rw, rh = box(r)
        if rx <= cx < rx + rw and ry <= cy < ry + rh:
            owner = r
    if owner is None:
        start = next((p for p in spawn if kind(p) == 'Player'), None)
        if start is not None:
            places.append(('entrance', hero_body_at(box(start)[0], box(start)[1])))
    else:
        for m in layers(root).get('Rooms', []):
            if m.get('name') != owner.get('name'):
                continue
            if kind(m) == 'RoomStart':
                places.append(('entrance', hero_body_at(box(m)[0], box(m)[1])))
            elif kind(m) == 'RoomExit':
                places.append(('exit', box(m)))
            elif kind(m) == 'ReturnPortal':
                places.append(('return portal', box(m)))
    return places


def check_rhythm_traps(root, spawn):
    errors = []
    for o in spawn:
        if kind(o) == 'HangingHive':
            errors.extend(f"HangingHive {describe(o)}: {e}" for e in hive_problems(root, spawn, o))
            continue
        if kind(o) in ('EmberFissure', 'LanceRoot'):  # D129: the lance root has the fissure's clock, column and rules
            errors.extend(f"{kind(o)} {describe(o)}: {e}" for e in fissure_problems(root, spawn, o))
            continue
        if kind(o) == 'LegHold':
            errors.extend(f"LegHold {describe(o)}: {e}" for e in leghold_problems(root, spawn, o))
            continue
        if kind(o) == 'Snare':
            errors.extend(f"Snare {describe(o)}: {e}" for e in snare_problems(root, spawn, o))
            continue
        if kind(o) == 'BrambleChase':
            errors.extend(f"BrambleChase {describe(o)}: {e}" for e in chase_problems(root, spawn, o))
            continue
        if kind(o) == 'Puffball':
            period, cloud = rhythm_number(o, 'period', 4.0, errors), rhythm_number(o, 'cloud', 1.0, errors)
            phase = rhythm_number(o, 'phase', 0.0, errors)
            if period is not None and cloud is not None and (
                    cloud <= 0 or shorter(period, cloud + TRAP_WARNING_ASSISTED + PUFFBALL_MIN_CALM)):
                errors.append(f"Puffball {describe(o)}: period {period} must be at least cloud {cloud} + assisted swell "
                              f"{TRAP_WARNING_ASSISTED} + minimum calm {PUFFBALL_MIN_CALM}")
            elif None not in (period, cloud, phase):
                errors.extend(f"Puffball {describe(o)}: its danger area covers the room {name}"
                              for name, area in standing_places(root, spawn, o) if puffball_ever_lethal(o, area))
        elif kind(o) == 'ThornVine':
            period, amplitude = rhythm_number(o, 'period', 4.5, errors), rhythm_number(o, 'amplitude', 50.0, errors)
            phase = rhythm_number(o, 'phase', 0.0, errors)
            if period is not None and period < VINE_MIN_PERIOD:
                errors.append(f"ThornVine {describe(o)}: period {period} is below the minimum {VINE_MIN_PERIOD}")
            if amplitude is not None and not VINE_AMPLITUDE[0] <= amplitude <= VINE_AMPLITUDE[1]:
                errors.append(f"ThornVine {describe(o)}: amplitude {amplitude} is outside {VINE_AMPLITUDE[0]}..{VINE_AMPLITUDE[1]}")
            elif None not in (period, amplitude, phase) and period >= VINE_MIN_PERIOD:
                errors.extend(f"ThornVine {describe(o)}: its danger area covers the room {name}"
                              for name, area in standing_places(root, spawn, o) if vine_ever_lethal(o, amplitude, area))
        elif kind(o) == 'Bramble':
            errors.extend(check_bramble(root, spawn, o))
        elif kind(o) == 'FallingPlatform' and prop(o, 'skin') not in SKINS:
            errors.append(f"FallingPlatform {describe(o)}: unknown skin '{prop(o, 'skin')}' (expected log, branch, plank or crust)")
    return errors


def hive_problems(root, spawn, o):
    """The hive's load checks (HangingHive.fromMap, RoomChecks.hive): properties, size, the solid under the band, the period."""
    errors = []
    unknown = sorted(k for k in props_of(o) if k not in HIVE_PROPERTIES)
    if unknown:
        return [f"unknown property '{unknown[0]}' (a hive reads {sorted(HIVE_PROPERTIES)})"]
    period, curtain = rhythm_number(o, 'period', HIVE_DEFAULT_PERIOD, errors), rhythm_number(o, 'curtain', HIVE_DEFAULT_CURTAIN, errors)
    phase = rhythm_number(o, 'phase', 0.0, errors)
    if errors:
        return [e.split(': ', 1)[1] for e in errors]
    x, y, w, h = box(o)
    if abs(w - HIVE_SIZE[0]) > HIVE_TOLERANCE or abs(h - HIVE_SIZE[1]) > HIVE_TOLERANCE:
        return [f"must be {int(HIVE_SIZE[0])}x{int(HIVE_SIZE[1])} (the sprite's frame)"]
    room = thorn_room(root, o)
    mouth, left = y + HIVE_MOUTH, x + (w - HIVE_BAND) / 2
    floor = None
    for c in layers(root).get('Collisions', []):
        cx, cy, cw, ch = box(c)
        if kind(c) == 'QuickSand' or cy < mouth - HIVE_TOLERANCE or cx >= left + HIVE_BAND or cx + cw <= left:
            continue
        if room is not None and (cx + cw <= room[0] or cx >= room[0] + room[2] or cy >= room[1] + room[3]):
            continue
        floor = cy if floor is None else min(floor, cy)
    if floor is None:
        return ["has no solid under its mouth in its room"]
    depth = floor - mouth
    if curtain <= 0:
        return ["curtain must be positive"]
    if depth < HIVE_MIN_DEPTH:
        return [f"its band is {depth} px deep, the minimum is {HIVE_MIN_DEPTH}"]
    if shorter(period, curtain + depth / HIVE_FALL_SPEED + TRAP_WARNING_ASSISTED + HIVE_MIN_CALM):
        return [f"period {period} is shorter than curtain {curtain} + fall {depth / HIVE_FALL_SPEED} + assisted warning "
                f"{TRAP_WARNING_ASSISTED} + minimum calm {HIVE_MIN_CALM}"]
    for m in spawn:
        mx, my, mw, mh = box(m)
        if kind(m) in HIVE_MOVING and mx < left + HIVE_BAND and mx + mw > left and my < floor and my + mh > mouth:
            return [f"a moving or switchable {kind(m)} [{m.get('id')}] stands in its stinger band"]
    column = (left, mouth, HIVE_BAND, depth)
    if room is not None and not (room[0] <= left and left + HIVE_BAND <= room[0] + room[2] and room[1] <= mouth
                                 and floor <= room[1] + room[3]):
        return ["its danger area leaves the room"]
    return [f"its danger area covers the room {name}" for name, area in standing_places(root, spawn, o) if overlaps(column, area)]


def fissure_problems(root, spawn, o):
    """The fissure's load checks (EmberFissure.fromMap / validate / ceilingAbove / floorProblem / movingSolidProblem,
    RoomChecks.fissure): properties, size, the rhythm rule, the column under a ceiling, the floor, moving solids, the room."""
    errors = []
    unknown = sorted(k for k in props_of(o) if k not in FISSURE_PROPERTIES)
    if unknown:
        return [f"unknown property '{unknown[0]}' (a fissure reads {sorted(FISSURE_PROPERTIES)})"]
    period, jet = rhythm_number(o, 'period', FISSURE_DEFAULT_PERIOD, errors), rhythm_number(o, 'jet', FISSURE_DEFAULT_JET, errors)
    phase, height = rhythm_number(o, 'phase', 0.0, errors), rhythm_number(o, 'height', FISSURE_DEFAULT_HEIGHT, errors)
    if errors:
        return [e.split(': ', 1)[1] for e in errors]
    x, y, w, h = box(o)
    if abs(w - FISSURE_SIZE[0]) > FISSURE_TOLERANCE or abs(h - FISSURE_SIZE[1]) > FISSURE_TOLERANCE:
        return [f"must be {int(FISSURE_SIZE[0])}x{int(FISSURE_SIZE[1])} (the sprite's frame)"]
    if not FISSURE_JET_RANGE[0] <= jet <= FISSURE_JET_RANGE[1]:
        return [f"jet {jet} is outside {FISSURE_JET_RANGE[0]}-{FISSURE_JET_RANGE[1]} s"]
    if not FISSURE_HEIGHT_RANGE[0] <= height <= FISSURE_HEIGHT_RANGE[1] or height % FISSURE_HEIGHT_STEP:
        return [f"height {height} must be a multiple of {int(FISSURE_HEIGHT_STEP)} from {int(FISSURE_HEIGHT_RANGE[0])} "
                f"to {int(FISSURE_HEIGHT_RANGE[1])}"]
    if shorter(period, jet + TRAP_WARNING_ASSISTED + FISSURE_MIN_CALM):
        return [f"period {period} is shorter than jet {jet} + assisted warning {TRAP_WARNING_ASSISTED} + minimum calm {FISSURE_MIN_CALM}"]
    room = thorn_room(root, o)
    floor, left = y + FISSURE_FLOOR_OFFSET, x + (FISSURE_SIZE[0] - FISSURE_JET_WIDTH) / 2
    collisions = [c for c in layers(root).get('Collisions', [])
                  if room is None or not (box(c)[0] + box(c)[2] <= room[0] or box(c)[0] >= room[0] + room[2])]
    ceiling = None
    for c in collisions:
        cx, cy, cw, ch = box(c)
        if kind(c) in ('Platform', 'QuickSand') or cx >= left + FISSURE_JET_WIDTH or cx + cw <= left:
            continue
        bottom = cy + ch
        if bottom > floor - FISSURE_TOLERANCE or bottom <= floor - height:
            continue
        ceiling = bottom if ceiling is None else max(ceiling, bottom)
    column_height = height if ceiling is None else min(height, floor - ceiling)
    if column_height < FISSURE_MIN_COLUMN:
        return [f"a solid block cuts its jet to {column_height} px, the minimum is {FISSURE_MIN_COLUMN}"]
    solids = [box(c) for c in collisions if kind(c) not in ('Platform', 'QuickSand')]
    if not floor_cover(solids, floor, x, x + FISSURE_SIZE[0]):
        return [f"needs a solid floor whose top is its floor line (object top + {int(FISSURE_FLOOR_OFFSET)}) under all of its "
                f"{int(FISSURE_SIZE[0])} px"]
    for m in spawn:
        mx, my, mw, mh = box(m)
        if kind(m) in HIVE_MOVING and mx < left + FISSURE_JET_WIDTH and mx + mw > left and my < floor and my + mh > floor - column_height:
            return [f"a moving or switchable {kind(m)} [{m.get('id')}] stands in its jet"]
    column = (left, floor - column_height, FISSURE_JET_WIDTH, column_height)
    if room is not None and not (room[0] <= left and left + FISSURE_JET_WIDTH <= room[0] + room[2]
                                 and room[1] <= column[1] and floor <= room[1] + room[3]):
        return ["its danger area leaves the room"]
    return [f"its danger area covers the room {name}" for name, area in standing_places(root, spawn, o) if overlaps(column, area)]


def leghold_problems(root, spawn, o):
    """The leg-hold's load checks (LegHold.fromMap / validate / problem, RoomChecks.legHold): properties, size, zone and window
    ranges, the floor under its width, the headroom, and its snapped arch inside the room and clear of the entrance and the exit."""
    errors = []
    unknown = sorted(k for k in props_of(o) if k not in LEGHOLD_PROPERTIES)
    if unknown:
        return [f"unknown property '{unknown[0]}' (a leg-hold reads {sorted(LEGHOLD_PROPERTIES)})"]
    zone, window = rhythm_number(o, 'zone', LEGHOLD_DEFAULT_ZONE, errors), rhythm_number(o, 'window', LEGHOLD_DEFAULT_WINDOW, errors)
    if errors:
        return [e.split(': ', 1)[1] for e in errors]
    x, y, w, h = box(o)
    if abs(w - LEGHOLD_SIZE[0]) > LEGHOLD_TOLERANCE or abs(h - LEGHOLD_SIZE[1]) > LEGHOLD_TOLERANCE:
        return [f"must be {int(LEGHOLD_SIZE[0])}x{int(LEGHOLD_SIZE[1])} (the sprite's frame)"]
    if not LEGHOLD_ZONE_RANGE[0] <= zone <= LEGHOLD_ZONE_RANGE[1]:
        return [f"zone {zone} is outside {int(LEGHOLD_ZONE_RANGE[0])}-{int(LEGHOLD_ZONE_RANGE[1])} px"]
    if not LEGHOLD_WINDOW_RANGE[0] <= window <= LEGHOLD_WINDOW_RANGE[1]:
        return [f"window {window} is outside {LEGHOLD_WINDOW_RANGE[0]}-{LEGHOLD_WINDOW_RANGE[1]} s"]
    room = thorn_room(root, o)
    floor = y + LEGHOLD_SIZE[1]
    collisions = [c for c in layers(root).get('Collisions', [])
                  if room is None or not (box(c)[0] + box(c)[2] <= room[0] or box(c)[0] >= room[0] + room[2])]
    floors = [box(c) for c in collisions if kind(c) != 'QuickSand']
    if not floor_cover(floors, floor, x, x + LEGHOLD_SIZE[0]):
        return [f"needs a floor whose top is its bottom edge under all of its {int(LEGHOLD_SIZE[0])} px"]
    for c in collisions:
        cx, cy, cw, ch = box(c)
        if kind(c) not in ('Platform', 'QuickSand') and cx < x + LEGHOLD_SIZE[0] and cx + cw > x \
                and cy < floor - LEGHOLD_TOLERANCE and cy + ch > floor - LEGHOLD_HEADROOM:
            return [f"needs {int(LEGHOLD_HEADROOM)} px of free height over its jaws (a solid block stands in it)"]
    arch = (x + LEGHOLD_INSET, floor - LEGHOLD_SNAP_HEIGHT, LEGHOLD_OPEN_WIDTH, LEGHOLD_SNAP_HEIGHT)
    if room is not None and not (room[0] <= arch[0] and arch[0] + arch[2] <= room[0] + room[2]
                                 and room[1] <= arch[1] and floor <= room[1] + room[3]):
        return ["its danger area leaves the room"]
    return [f"its danger area covers the room {name}" for name, area in standing_places(root, spawn, o) if overlaps(arch, area)]


def snare_problems(root, spawn, o):
    """The snare's load checks (Snare.fromMap / problem, RoomChecks.snare): the `bend` property (left or right) and nothing else, the size, the
    floor under the loop and under its tree's root, the headroom, the tree inside the room, the loop clear of the entrance and the exit."""
    unknown = sorted(k for k in props_of(o) if k not in SNARE_PROPERTIES)
    if unknown:
        return [f"unknown property '{unknown[0]}' (a snare reads {sorted(SNARE_PROPERTIES)})"]
    bend = prop(o, 'bend')
    if bend not in ('left', 'right'):
        return [f"property bend must be 'left' or 'right', got {'none' if bend == '' else repr(bend)}"]
    x, y, w, h = box(o)
    if abs(w - SNARE_SIZE[0]) > SNARE_TOLERANCE or abs(h - SNARE_SIZE[1]) > SNARE_TOLERANCE:
        return [f"must be {int(SNARE_SIZE[0])}x{int(SNARE_SIZE[1])} (the loop)"]
    room = thorn_room(root, o)
    floor = y + SNARE_SIZE[1]
    collisions = [c for c in layers(root).get('Collisions', [])
                  if room is None or not (box(c)[0] + box(c)[2] <= room[0] or box(c)[0] >= room[0] + room[2])]
    floors = [box(c) for c in collisions if kind(c) != 'QuickSand']

    if not floor_cover(floors, floor, x, x + SNARE_SIZE[0]):
        return [f"needs a floor whose top is its bottom edge under all of its {int(SNARE_SIZE[0])} px"]
    left = bend == 'left'
    root_from = x - SNARE_ROOT_FROM if left else x + SNARE_SIZE[0] + SNARE_ROOT_TO
    root_to = x - SNARE_ROOT_TO if left else x + SNARE_SIZE[0] + SNARE_ROOT_FROM
    if not floor_cover(floors, floor, root_from, root_to):
        return [f"needs a floor under the root of its tree, on the {bend} ({int(SNARE_ROOT_FROM)} px out)"]
    for c in collisions:
        cx, cy, cw, ch = box(c)
        if kind(c) not in ('Platform', 'QuickSand') and cx < x + SNARE_SIZE[0] and cx + cw > x \
                and cy < floor - SNARE_TOLERANCE and cy + ch > floor - SNARE_HEADROOM:
            return [f"needs {int(SNARE_HEADROOM)} px of free height over its loop (a solid block stands in it)"]
    tree_left = x - SNARE_PAD if left else x
    tree_right = x + SNARE_SIZE[0] if left else x + SNARE_SIZE[0] + SNARE_PAD
    if room is not None and not (room[0] <= tree_left and tree_right <= room[0] + room[2]):
        return ["its tree must lie inside the room"]
    loop = (x, y, SNARE_SIZE[0], SNARE_SIZE[1])
    return [f"its loop covers the room {name}" for name, area in standing_places(root, spawn, o) if overlaps(loop, area)]


def chase_problems(root, spawn, o):
    """The bramble chase's load checks (BrambleChase.startOf / problem, RoomChecks.chase, D252): the `start` property and nothing else, the wall over its room's
    whole left end, the start line, the entrance between the torn earth and the line, its floor, and alone in its room with nothing on a clock."""
    unknown = sorted(k for k in props_of(o) if k not in CHASE_PROPERTIES)
    if unknown:
        return [f"unknown property '{unknown[0]}' (a bramble chase reads {sorted(CHASE_PROPERTIES)})"]
    if prop(o, 'start').strip() == '':
        return ["needs the property start, the world x of its start line"]
    try:
        start = number(o, 'start', 0.0)
    except ValueError:
        return [f"property start = '{prop(o, 'start')}' is not a number"]
    x, y, w, h = box(o)
    bounds = thorn_room(root, o)
    if any(kind(r) == 'SideRoom' and list(box(r)) == list(bounds) for r in layers(root).get('Rooms', [])):
        return ["may not stand in a side room"]
    if any(abs(a - b) > CHASE_TOLERANCE for a, b in ((x, bounds[0]), (y, bounds[1]), (h, bounds[3]))):
        return [f"must fill its room's left end from ceiling to floor (x {bounds[0]}, y {bounds[1]}, height {bounds[3]})"]
    if w < CHASE_MIN_WIDTH:
        return [f"must be at least {int(CHASE_MIN_WIDTH)} px wide"]
    front = x + w
    if start < front + CHASE_MIN_START_GAP:
        return [f"its start line must stand at least {int(CHASE_MIN_START_GAP)} px past its front (x {front}), not at x {start}"]
    places = standing_places(root, spawn, o)
    exits = [area for name, area in places if name == 'exit']
    if not exits:
        return ["its room needs an exit to run to"]
    if start >= exits[0][0]:
        return ["its start line must stand before the room exit"]
    entrance = next((area for name, area in places if name == 'entrance'), None)
    if entrance is None:
        return ["its room needs an entrance"]
    if entrance[0] < front + CHASE_LASH_REACH:
        return ["its resting canes reach the room entrance"]
    if entrance[0] + entrance[2] > start:
        return ["the room entrance must stand before its start line"]
    solids = [box(c) for c in layers(root).get('Collisions', []) if kind(c) != 'QuickSand']
    feet = entrance[1] + entrance[3]
    if not any(top >= feet - CHASE_TOLERANCE and floor_cover(solids, top, front, front + CHASE_LASH_REACH)
               for top in {s[1] for s in solids}):
        return [f"needs flat floor under its {int(CHASE_LASH_REACH)} px of torn earth, at the entrance's height or lower"]
    for other in spawn:
        if other is o or kind(other) not in ('BrambleChase',) + CHASE_CLOCKED or thorn_room(root, other) != bounds:
            continue
        if kind(other) == 'BrambleChase':
            return ["is not the only one in its room"]
        return [f"a {kind(other)} [{other.get('id')}] on a clock stands in its room"]
    return []


def props_of(o):
    return [p.get('name') for p in o.iter('property')]


def describe(o):
    return f"'{o.get('name', '')}' [{o.get('id')}] at ({int(float(o.get('x', 0)))}, {int(float(o.get('y', 0)))})"


def kind(o):
    return o.get('type') or o.get('class') or ''


def prop(o, key):
    for p in o.findall('properties/property'):
        if p.get('name') == key:
            return p.get('value', '')
    return ''


def layers(root):
    return {g.get('name', ''): g.findall('object') for g in root.findall('objectgroup')}


NUMBER = re.compile(r'[+-]?(\d+(\.\d*)?|\.\d+)')
DEFAULT_ZONE, MIN_ZONE, HEADROOM, FLOOR_TOLERANCE, ESCALATOR_TILE = 80.0, 64.0, 96.0, 0.5, 32.0


def number(o, key, fallback):
    raw = prop(o, key).strip()
    if raw == '':
        return fallback
    if not NUMBER.fullmatch(raw):
        raise ValueError(f"{key} '{raw}' is not a plain number")
    return float(raw)


def box(o):
    return [float(o.get(k, 0)) for k in ('x', 'y', 'width', 'height')]


def overlaps(a, b):
    return a[0] < b[0] + b[2] and b[0] < a[0] + a[2] and a[1] < b[1] + b[3] and b[1] < a[1] + a[3]


def swept(o):
    """Everything a mechanism can occupy while it moves (mirrors ThornTrap.sweptBounds), or None."""
    x, y, w, h = box(o)
    def lenient(key):
        raw = prop(o, key).strip()
        return float(raw) if NUMBER.fullmatch(raw) else 0.0
    t = kind(o)
    if t == 'FallingPlatform':
        return [x, y, w, h]
    if t == 'BossLift':
        return [x, y - BOSS_LIFT_RISE, w, h + BOSS_LIFT_RISE]
    if t == 'Ladder':
        return [x, y, w, h + max(0.0, lenient('dropDistance'))]
    if t == 'Escalator':
        neg, pos = max(0.0, lenient('offNeg')) * ESCALATOR_TILE, max(0.0, lenient('offPos')) * ESCALATOR_TILE
        if prop(o, 'isVertical').lower() == 'true':
            return [x, y - neg, w, h + neg + pos]
        return [x - neg, y, w + neg + pos, h]
    if t == 'Actionable' and prop(o, 'type') == 'Wall':
        return [x - w, y - h, 3 * w, 3 * h]
    return None


def thorn_problems(o, collisions, spawn=(), room=None):
    """Mirror of ThornTrap.problem for what a map can say. `room` is the (x, y, w, h) of the owning room, if known."""
    x, y, w, h = box(o)
    if w <= 0 or h <= 0:
        return ['needs positive bounds']
    try:
        zone = number(o, 'zone', DEFAULT_ZONE)
        left, right = number(o, 'zoneLeft', zone), number(o, 'zoneRight', zone)
    except ValueError as e:
        return [str(e)]
    if left < 0 or right < 0 or left + right <= 0:
        return ['needs a zone (zone, zoneLeft, zoneRight): not negative, at least one side used']
    if (0 < left < MIN_ZONE) or (0 < right < MIN_ZONE):
        return [f'needs each used zone side to be at least {int(MIN_ZONE)} px (zone, zoneLeft, zoneRight; 0 leaves a side unused)']
    return open_floor_problems(o, left, right, collisions, spawn, room)


def floor_covers(collisions, floor, left, right):
    """Whether solid floor with its top on `floor` runs without a gap over the whole span `left`..`right` (quicksand is no floor)."""
    return floor_cover([box(c) for c in collisions if kind(c) != 'QuickSand'], floor, left, right)


def open_floor_problems(o, left, right, collisions, spawn, room):
    """Mirror of ThornTrap.openFloorProblem: the shared jump envelope (floor, headroom, inside the room)."""
    x, y, w, h = box(o)
    floor = y + h
    env_left, env_right = x - max(left, MIN_ZONE), x + w + max(right, MIN_ZONE)
    if room and (env_left < room[0] or env_right > room[0] + room[2] or floor - HEADROOM < room[1]
                 or floor > room[1] + room[3]):
        return [f'needs its whole jump envelope ({int(MIN_ZONE)} px of floor either side, {int(HEADROOM)} px above) inside its room']
    if not floor_covers(collisions, floor, env_left, env_right):
        return [f'must stand on open floor: floor under its whole footprint and {int(MIN_ZONE)} px either side '
                '(no pit, pillar or ledge edge beside it)']
    footprint = [x, y, w, h]
    air = [env_left, floor - HEADROOM, env_right - env_left, HEADROOM - 1.0]
    things = [box(c) for c in collisions if kind(c) != 'QuickSand'] + [s for s in map(swept, spawn) if s]
    for thing in things:
        if overlaps(thing, footprint):
            return ['has another solid object standing in its own column']
        if overlaps(thing, air):
            return [f'needs {int(HEADROOM)} px of free height over it and {int(MIN_ZONE)} px either side '
                    '(jumpable, not a one-tile corridor)']
    return []


def explosive_problems(o, collisions, spawn, room, standing):
    """Mirror of ExplosiveTrap.problem. `standing` is a list of (name, (x, y, w, h)) places the hero must be able to stand."""
    x, y, w, h = box(o)
    if not (w > 0 and h > 0):
        return ['needs positive bounds']
    open_floor = open_floor_problems(o, 0.0, 0.0, collisions, spawn, room)
    if open_floor:
        return open_floor
    blast = [x + w / 2 - BLAST_SIZE / 2, y + h / 2 - BLAST_SIZE / 2, BLAST_SIZE, BLAST_SIZE]
    if room and (blast[0] < room[0] or blast[1] < room[1] or blast[0] + blast[2] > room[0] + room[2]
                 or blast[1] + blast[3] > room[1] + room[3]):
        return ['has its blast square leaving the room']
    for name, area in standing:
        if overlaps(blast, area):
            return [f'has its blast square over the room {name}']
    return []


def fungus_problems(o, collisions, spawn, room, standing):
    """Mirror of FungusTrap.problem. `standing` is a list of (name, (x, y, w, h)) places the hero must be able to stand."""
    x, y, w, h = box(o)
    if not (w > 0 and h > 0):
        return ['needs positive bounds']
    lethal = kind(o) == 'FalseHoneyFungus'
    try:
        zone = number(o, 'zone', MIN_ZONE)
        left, right = number(o, 'zoneLeft', zone), number(o, 'zoneRight', zone)
    except ValueError as e:
        return [str(e)]
    if left < 0 or right < 0 or left + right <= 0:
        return ['needs a zone (zone, zoneLeft, zoneRight): not negative, at least one side used']
    smallest = MIN_ZONE if lethal else FUNGUS_MIN_HARMLESS_ZONE
    if (0 < left < smallest) or (0 < right < smallest):
        return [f'needs each used zone side to be at least {int(smallest)} px (zone, zoneLeft, zoneRight; 0 leaves a side unused)']
    open_floor = open_floor_problems(o, left, right, collisions, spawn, room)
    if open_floor:
        return open_floor
    zone_box = [x - left, y - FUNGUS_ZONE_ABOVE, w + left + right, h + FUNGUS_ZONE_ABOVE]
    if any(name == 'entrance' and overlaps(zone_box, area) for name, area in standing):
        return ['has its trigger zone over the room entrance (the hero would start triggered)']
    if lethal:
        cloud = [x + w / 2 - FUNGUS_CLOUD / 2, y + h - FUNGUS_CLOUD, FUNGUS_CLOUD, FUNGUS_CLOUD]
        wide = [cloud[0] - FUNGUS_CLEARANCE, cloud[1] - FUNGUS_CLEARANCE, cloud[2] + 2 * FUNGUS_CLEARANCE, cloud[3] + 2 * FUNGUS_CLEARANCE]
        for name, area in standing:
            if overlaps(wide, area):
                return [f'has its spore cloud within {int(FUNGUS_CLEARANCE)} px of the room {name}']
    return []


# Trip-line deadfall (#363, D88): mirrors DeadfallTrap.problem. The object is the bough's 112x24 rectangle. The geometry is
# read from the Java constants (as check_contrast.py does), so the two cannot drift apart.
DEADFALL_JAVA = ROOT / 'core' / 'src' / 'main' / 'java' / 'com' / 'jlogicsoftware' / 'kimeria' / 'entity' / 'objects' / 'DeadfallTrap.java'


def java_constant(path, name):
    """A numeric constant of a Java source, with or without the `f` suffix, one of several declared on a line too."""
    found = re.search(rf'\b{name}\s*=\s*(-?[0-9.]+)f?\s*[;,]', path.read_text(encoding='utf-8'))
    if found is None:
        raise ValueError(f'{path.name} has no numeric constant {name}')
    return float(found.group(1))


def deadfall_constant(name):
    return java_constant(DEADFALL_JAVA, name)


OBJECTS_JAVA = DEADFALL_JAVA.parent
# LoadMargin.shorter: the one margin of every check that adds up times, so the tool, the desktop and the web build agree (#977).
LOAD_MARGIN = java_constant(OBJECTS_JAVA.parent.parent / 'LoadMargin.java', 'SECONDS')


def shorter(seconds, needed):
    """True when `seconds` is less than the sum `needed` by more than rounding can make."""
    return seconds < needed - LOAD_MARGIN


# Creeping bramble (#364, D89): mirrors Bramble.fromMap and Bramble.placementProblem, its numbers read from Bramble.java and
# TrapWarnings.java so the two cannot drift apart.
BRAMBLE_JAVA = OBJECTS_JAVA / 'Bramble.java'
TRAP_WARNINGS_JAVA = OBJECTS_JAVA.parent.parent / 'TrapWarnings.java'
BRAMBLE_PROPERTIES = tuple(re.findall(r'"(\w+)"', re.search(r'PROPERTIES = List\.of\(([^)]*)\)',
                                                              BRAMBLE_JAVA.read_text(encoding='utf-8')).group(1)))
BRAMBLE_DEFAULT_PERIOD = java_constant(BRAMBLE_JAVA, 'DEFAULT_PERIOD_SECONDS')
BRAMBLE_DEFAULT_HOLD = java_constant(BRAMBLE_JAVA, 'DEFAULT_HOLD_SECONDS')
BRAMBLE_HOLD = (java_constant(BRAMBLE_JAVA, 'MIN_HOLD_SECONDS'), java_constant(BRAMBLE_JAVA, 'MAX_HOLD_SECONDS'))
BRAMBLE_GROW = java_constant(BRAMBLE_JAVA, 'GROW_SECONDS')
BRAMBLE_RETRACT = java_constant(BRAMBLE_JAVA, 'RETRACT_SECONDS')
BRAMBLE_MIN_REST = java_constant(BRAMBLE_JAVA, 'MIN_REST_SECONDS')
TRAP_WARNING_ASSISTED = (java_constant(TRAP_WARNINGS_JAVA, 'DEFAULT_WARNING_SECONDS')
                         * java_constant(TRAP_WARNINGS_JAVA, 'ASSIST_MULTIPLIER'))  # TrapWarnings.longestDuration
# Hanging hive (#365, D90): mirror of HangingHive.fromMap / floorBelow / movingSolidProblem / validate and RoomChecks.hive,
# its numbers read from HangingHive.java.
HIVE_JAVA = OBJECTS_JAVA / 'HangingHive.java'
HIVE_SIZE = (java_constant(HIVE_JAVA, 'WIDTH'), java_constant(HIVE_JAVA, 'HEIGHT'))
HIVE_MOUTH, HIVE_BAND = java_constant(HIVE_JAVA, 'MOUTH_OFFSET'), java_constant(HIVE_JAVA, 'BAND_WIDTH')
HIVE_MIN_DEPTH, HIVE_FALL_SPEED = java_constant(HIVE_JAVA, 'MIN_DEPTH'), java_constant(HIVE_JAVA, 'FALL_SPEED')
HIVE_DEFAULT_PERIOD = java_constant(HIVE_JAVA, 'DEFAULT_PERIOD_SECONDS')
HIVE_DEFAULT_CURTAIN = java_constant(HIVE_JAVA, 'DEFAULT_CURTAIN_SECONDS')
HIVE_MIN_CALM, HIVE_TOLERANCE = java_constant(HIVE_JAVA, 'MIN_CALM_SECONDS'), java_constant(HIVE_JAVA, 'SIZE_TOLERANCE')
HIVE_PROPERTIES = tuple(re.findall(r'"(\w+)"', re.search(r'PROPERTIES = Set\.of\(([^)]*)\)',
                                                          HIVE_JAVA.read_text(encoding='utf-8')).group(1)))  # HangingHive.PROPERTIES
HIVE_MOVING = ('Actionable', 'Escalator', 'FallingPlatform')  # HangingHive.movingSolidProblem
# Ember fissure (#366, D91): mirror of EmberFissure.fromMap / validate / ceilingAbove / floorProblem / movingSolidProblem
# and RoomChecks.fissure, its numbers read from EmberFissure.java.
FISSURE_JAVA = OBJECTS_JAVA / 'EmberFissure.java'
FISSURE_SIZE = (java_constant(FISSURE_JAVA, 'WIDTH'), java_constant(FISSURE_JAVA, 'HEIGHT'))
FISSURE_FLOOR_OFFSET, FISSURE_JET_WIDTH = java_constant(FISSURE_JAVA, 'FLOOR_OFFSET'), java_constant(FISSURE_JAVA, 'JET_WIDTH')
FISSURE_DEFAULT_PERIOD = java_constant(FISSURE_JAVA, 'DEFAULT_PERIOD_SECONDS')
FISSURE_DEFAULT_JET, FISSURE_DEFAULT_HEIGHT = java_constant(FISSURE_JAVA, 'DEFAULT_JET_SECONDS'), java_constant(FISSURE_JAVA, 'DEFAULT_HEIGHT')
FISSURE_JET_RANGE = (java_constant(FISSURE_JAVA, 'MIN_JET_SECONDS'), java_constant(FISSURE_JAVA, 'MAX_JET_SECONDS'))
FISSURE_HEIGHT_RANGE = (java_constant(FISSURE_JAVA, 'MIN_HEIGHT'), java_constant(FISSURE_JAVA, 'MAX_HEIGHT'))
FISSURE_HEIGHT_STEP, FISSURE_MIN_COLUMN = java_constant(FISSURE_JAVA, 'HEIGHT_STEP'), java_constant(FISSURE_JAVA, 'MIN_COLUMN')
FISSURE_MIN_CALM, FISSURE_TOLERANCE = java_constant(FISSURE_JAVA, 'MIN_CALM_SECONDS'), java_constant(FISSURE_JAVA, 'SIZE_TOLERANCE')
FISSURE_PROPERTIES = tuple(re.findall(r'"(\w+)"', re.search(r'PROPERTIES = Set\.of\(([^)]*)\)',
                                                             FISSURE_JAVA.read_text(encoding='utf-8')).group(1)))  # EmberFissure.PROPERTIES
# Snare (#956, D251): mirror of Snare.fromMap / problem and RoomChecks.snare, its numbers read from Snare.java.
SNARE_JAVA = OBJECTS_JAVA / 'Snare.java'
SNARE_SIZE = (java_constant(SNARE_JAVA, 'WIDTH'), java_constant(SNARE_JAVA, 'HEIGHT'))
SNARE_HEADROOM, SNARE_TOLERANCE, SNARE_PAD = (java_constant(SNARE_JAVA, name) for name in ('HEADROOM', 'SIZE_TOLERANCE', 'PAD'))
SNARE_ROOT_FROM, SNARE_ROOT_TO = java_constant(SNARE_JAVA, 'ROOT_FROM'), java_constant(SNARE_JAVA, 'ROOT_TO')
SNARE_PROPERTIES = tuple(re.findall(r'"(\w+)"', re.search(r'PROPERTIES = Set\.of\(([^)]*)\)', SNARE_JAVA.read_text(encoding='utf-8')).group(1)))
# Bramble chase (#957, D252): mirror of BrambleChase.startOf / problem, its numbers and its list of clocked types read from BrambleChase.java.
CHASE_JAVA = OBJECTS_JAVA / 'BrambleChase.java'
CHASE_MIN_WIDTH, CHASE_MIN_START_GAP, CHASE_LASH_REACH, CHASE_TOLERANCE = (
    java_constant(CHASE_JAVA, name) for name in ('MIN_WIDTH', 'MIN_START_GAP', 'LASH_REACH', 'TOLERANCE'))
CHASE_PROPERTIES, CHASE_CLOCKED = (
    tuple(re.findall(r'"(\w+)"', re.search(name + r' = Set\.of\(([^)]*)\)', CHASE_JAVA.read_text(encoding='utf-8')).group(1))) for name in ('PROPERTIES', 'CLOCKED_TYPES'))
# Leg-hold trap (#561, D128): mirror of LegHold.fromMap / validate / problem and RoomChecks.legHold, its numbers read from LegHold.java.
LEGHOLD_JAVA = OBJECTS_JAVA / 'LegHold.java'
LEGHOLD_SIZE = (java_constant(LEGHOLD_JAVA, 'WIDTH'), java_constant(LEGHOLD_JAVA, 'HEIGHT'))
LEGHOLD_INSET, LEGHOLD_OPEN_WIDTH = java_constant(LEGHOLD_JAVA, 'OPEN_INSET'), java_constant(LEGHOLD_JAVA, 'OPEN_WIDTH')
LEGHOLD_SNAP_HEIGHT, LEGHOLD_HEADROOM = java_constant(LEGHOLD_JAVA, 'SNAP_HEIGHT'), java_constant(LEGHOLD_JAVA, 'HEADROOM')
LEGHOLD_DEFAULT_ZONE, LEGHOLD_DEFAULT_WINDOW = java_constant(LEGHOLD_JAVA, 'DEFAULT_ZONE'), java_constant(LEGHOLD_JAVA, 'DEFAULT_WINDOW_SECONDS')
LEGHOLD_ZONE_RANGE = (java_constant(LEGHOLD_JAVA, 'MIN_ZONE'), java_constant(LEGHOLD_JAVA, 'MAX_ZONE'))
LEGHOLD_WINDOW_RANGE = (java_constant(LEGHOLD_JAVA, 'MIN_WINDOW_SECONDS'), java_constant(LEGHOLD_JAVA, 'MAX_WINDOW_SECONDS'))
LEGHOLD_TOLERANCE = java_constant(LEGHOLD_JAVA, 'SIZE_TOLERANCE')
LEGHOLD_PROPERTIES = tuple(re.findall(r'"(\w+)"', re.search(r'PROPERTIES = Set\.of\(([^)]*)\)', LEGHOLD_JAVA.read_text(encoding='utf-8')).group(1)))
BRAMBLE_HEIGHT = java_constant(BRAMBLE_JAVA, 'HEIGHT')
BRAMBLE_REACH = (java_constant(BRAMBLE_JAVA, 'MIN_REACH'), java_constant(BRAMBLE_JAVA, 'MAX_REACH'))
BRAMBLE_BAND_TOP = java_constant(BRAMBLE_JAVA, 'BAND_TOP')
BRAMBLE_BAND_BOTTOM = java_constant(BRAMBLE_JAVA, 'BAND_BOTTOM')
BRAMBLE_CLEAR = java_constant(BRAMBLE_JAVA, 'CLEAR_STANDING')
BRAMBLE_TOLERANCE = java_constant(BRAMBLE_JAVA, 'FLOOR_TOLERANCE')


DEADFALL_BOUGH = (deadfall_constant('BOUGH_WIDTH'), deadfall_constant('BOUGH_HEIGHT'))
DEADFALL_PIVOT = (deadfall_constant('PIVOT_X'), deadfall_constant('PIVOT_Y'))  # swing=left; swing=right mirrors x
DEADFALL_FLOOR_BELOW_PIVOT = deadfall_constant('FLOOR_BELOW_PIVOT')
DEADFALL_VINE = (deadfall_constant('VINE_NEAR'), deadfall_constant('VINE_FAR'), deadfall_constant('VINE_HEIGHT'))
DEADFALL_APPROACH_FLOOR = deadfall_constant('APPROACH_FLOOR')
DEADFALL_FAR_FLOOR = deadfall_constant('FAR_FLOOR')
DEADFALL_HEADROOM = deadfall_constant('HEADROOM')
DEADFALL_SWEEP_HALF = deadfall_constant('ROPE_LENGTH') + deadfall_constant('LOG_WIDTH') / 2  # DeadfallTrap.SWEEP_HALF_WIDTH
DEADFALL_BAND = (deadfall_constant('BAND_HALF_WIDTH'), deadfall_constant('BAND_ABOVE_FLOOR'))
DEADFALL_SIZE_TOLERANCE = deadfall_constant('SIZE_TOLERANCE')


def deadfall_problems(o, collisions, spawn, room, standing):
    """Mirror of DeadfallTrap.problem. `standing` is a list of (name, (x, y, w, h)) places the hero must be able to stand."""
    x, y, w, h = box(o)
    if abs(w - DEADFALL_BOUGH[0]) > DEADFALL_SIZE_TOLERANCE or abs(h - DEADFALL_BOUGH[1]) > DEADFALL_SIZE_TOLERANCE:
        return [f"must be the bough's own {int(DEADFALL_BOUGH[0])}x{int(DEADFALL_BOUGH[1])} rectangle"]
    swing = prop(o, 'swing')
    if swing not in ('', 'left', 'right'):
        return [f"has swing '{swing}' (left or right)"]
    toward = 1.0 if swing == 'right' else -1.0
    px = x + (DEADFALL_BOUGH[0] - DEADFALL_PIVOT[0] if swing == 'right' else DEADFALL_PIVOT[0])
    floor = y + DEADFALL_PIVOT[1] + DEADFALL_FLOOR_BELOW_PIVOT
    run_start = px + toward * (DEADFALL_VINE[1] + DEADFALL_APPROACH_FLOOR)
    run_end = px - toward * DEADFALL_FAR_FLOOR
    run_left, run_right = min(run_start, run_end), max(run_start, run_end)
    sweep = [px - DEADFALL_SWEEP_HALF, y, 2 * DEADFALL_SWEEP_HALF, floor - y - 1.0]
    near = px + toward * DEADFALL_SWEEP_HALF
    approach = [min(run_start, near), floor - DEADFALL_HEADROOM, abs(near - run_start), DEADFALL_HEADROOM - 1.0]
    if room and (run_left < room[0] or run_right > room[0] + room[2] or y < room[1] or approach[1] < room[1]
                 or floor > room[1] + room[3]):
        return [f'needs its bough, its swing and its floor run ({int(run_left)} to {int(run_right)}) inside its room']
    if not floor_cover([box(c) for c in collisions if kind(c) != 'QuickSand'], floor, run_left, run_right):
        return [f'needs solid floor at y {int(floor)} ({int(DEADFALL_FLOOR_BELOW_PIVOT)} px under the knots) from x {int(run_left)} '
                f'to {int(run_right)}: room to stop before the swing and to land past the vine']
    things = [box(c) for c in collisions if kind(c) != 'QuickSand'] + [s for s in map(swept, spawn) if s]
    for thing in things:
        if overlaps(thing, sweep):
            return [f"has something solid in the log's swing (from the bough to the floor, {int(DEADFALL_SWEEP_HALF)} px "
                    'either side of the knots)']
        if overlaps(thing, approach):
            return [f'needs {int(DEADFALL_HEADROOM)} px of free height over the floor before the swing (jump the vine, stop and wait)']
    vine = [min(px + toward * DEADFALL_VINE[0], px + toward * DEADFALL_VINE[1]), floor - DEADFALL_VINE[2],
            DEADFALL_VINE[1] - DEADFALL_VINE[0], DEADFALL_VINE[2]]
    band = [px - DEADFALL_BAND[0], floor - DEADFALL_BAND[1], 2 * DEADFALL_BAND[0], DEADFALL_BAND[1]]
    for name, area in standing:
        if name == 'entrance' and overlaps(area, vine):
            return ['has its trip vine under the room entrance (the hero would start tripping it)']
        if overlaps(area, band):
            return [f'swings its log through the room {name}']
    return []


# Rolling trunk (#951, D221): mirrors RollingTrunk.course and RollingTrunk.problem, its numbers read from RollingTrunk.java.
TRUNK_JAVA = OBJECTS_JAVA / 'RollingTrunk.java'


def trunk_constant(name):
    return java_constant(TRUNK_JAVA, name)


TRUNK_SIZE, TRUNK_RADIUS, TRUNK_CENTRE_ABOVE = trunk_constant('SIZE'), trunk_constant('LETHAL_DIAMETER') / 2, trunk_constant('CENTRE_ABOVE_FLOOR')
TRUNK_STEP, TRUNK_MAX_HOLLOW, TRUNK_DEPTH = trunk_constant('STEP'), trunk_constant('MAX_HOLLOW_WIDTH'), trunk_constant('HOLLOW_DEPTH')
TRUNK_MIN_SHELTER, TRUNK_LINE_PAST = trunk_constant('MIN_SHELTER_WIDTH'), trunk_constant('MIN_LINE_PAST_HOLLOW')
TRUNK_PAST_LINE, TRUNK_TIP, TRUNK_EPS = trunk_constant('MIN_TRUNK_PAST_LINE'), trunk_constant('TIP_PX'), trunk_constant('EPS')
TRUNK_MAX_PAST_LINE = trunk_constant('MAX_TRUNK_PAST_LINE')
TRUNK_PROPERTIES = ('trigger',)  # RollingTrunk.PROPERTIES
TRUNK_SIZE_TOLERANCE = trunk_constant('SIZE_TOLERANCE')


def trunk_solids(collisions):
    """RollingTrunk.solidsOf: every Collisions box but one-way platforms and quicksand, as (x0, y0, x1, y1)."""
    out = []
    for c in collisions:
        if kind(c) not in ('Platform', 'QuickSand'):
            x, y, w, h = box(c)
            out.append((x, y, x + w, y + h))
    return out


def trunk_course(centre, floor, direction, solids, room_edge):
    """RollingTrunk.course: (last, wall, open_ended, hollows [(lo, hi, depth)], min_level, max_level)."""
    top_of = lambda x, cur: min((r[1] for r in solids if r[0] <= x < r[2] and r[1] >= cur - TRUNK_EPS), default=float('inf'))
    top = TRUNK_CENTRE_ABOVE + TRUNK_RADIUS

    def blocked(cx, cur):
        f0, f1 = (cx, cx + TRUNK_RADIUS) if direction > 0 else (cx - TRUNK_RADIUS, cx)
        return any(r[0] < f1 and r[2] > f0 and r[1] < cur - TRUNK_EPS and r[3] > cur - top for r in solids)

    limit = int(max(0.0, math.ceil(room_edge - centre if direction > 0 else centre - room_edge)))
    cur, i, last, wall, open_ended, hollows, levels = floor, 0, limit, False, True, [], [floor]
    while i <= limit:
        cx = centre + direction * i
        if blocked(cx, cur):
            last, wall, open_ended = i, True, False
            break
        raw = top_of(cx, cur)
        if raw - cur <= TRUNK_EPS:
            i += 1
            continue
        k = i
        while k <= limit and top_of(centre + direction * k, cur) - cur > TRUNK_EPS and k - i <= TRUNK_MAX_HOLLOW:
            k += 1
        if k <= limit and k - i <= TRUNK_MAX_HOLLOW:
            depth = max(top_of(centre + direction * j, cur) - cur for j in range(i, k))
            a, b = centre + direction * i, centre + direction * k
            hollows.append((a, b, depth) if direction > 0 else (b + 1.0, a + 1.0, depth))
            stop = next((j for j in range(i, k) if blocked(centre + direction * j, cur)), -1)
            if stop >= 0:  # a step at the hollow's far lip stops it at its face, before the hollow is crossed
                last, wall, open_ended = stop, True, False
                break
            i = k
        elif raw - cur <= TRUNK_STEP + TRUNK_EPS:
            cur = raw
            levels.append(cur)
            i += 1
        else:
            last = min(limit, i + int(TRUNK_TIP))
            open_ended = last == limit and limit < i + int(TRUNK_TIP)
            break
    return last, wall, open_ended, hollows, min(levels), max(levels)


def trunk_sweep(o, collisions, rooms):
    """The area the whole roll of a RollingTrunk covers (RollingTrunk.sweptOf), or its own box when its trigger or its room cannot be read:
    what a flower, a decoy start or a foreground piece must keep clear of, as the bat's patrol range is kept (D221)."""
    x, y, w, h = box(o)
    try:
        trigger = float(prop(o, 'trigger').strip())
    except ValueError:
        return [x, y, w, h]
    cx, cy = x + w / 2, y + h / 2
    room = next((box(r) for r in rooms if kind(r) in ROOM_KINDS and box(r)[0] <= cx < box(r)[0] + box(r)[2] and box(r)[1] <= cy < box(r)[1] + box(r)[3]), None)
    if room is None or not math.isfinite(trigger):
        return [x, y, w, h]
    direction = -1 if trigger < cx else 1
    last, _, _, _, lowest, highest = trunk_course(cx, y + h, direction, trunk_solids(collisions), room[0] + room[2] if direction > 0 else room[0])
    lo_x, hi_x = min(cx, cx + direction * last) - TRUNK_RADIUS, max(cx, cx + direction * last) + TRUNK_RADIUS
    top = lowest - TRUNK_CENTRE_ABOVE - TRUNK_RADIUS
    return [lo_x, top, hi_x - lo_x, highest + TRUNK_STEP - top]


def trunk_problems(o, collisions, spawn, room, standing):
    """Mirror of RollingTrunk.problem. `standing` is a list of (name, (x, y, w, h)) places the hero must be able to stand."""
    for key in props_of(o):
        if key not in TRUNK_PROPERTIES:
            return [f"has unknown property '{key}' (a rolling trunk reads {list(TRUNK_PROPERTIES)})"]
    x, y, w, h = box(o)
    if abs(w - TRUNK_SIZE) > TRUNK_SIZE_TOLERANCE or abs(h - TRUNK_SIZE) > TRUNK_SIZE_TOLERANCE:
        return [f"must be the trunk's own {int(TRUNK_SIZE)}x{int(TRUNK_SIZE)} box"]
    raw = prop(o, 'trigger')
    try:
        trigger = float(raw.strip())
    except ValueError:
        return [f"needs a numeric trigger property (the x of its trigger line), has '{raw}'"]
    if not math.isfinite(trigger):
        return ['needs a finite trigger line x']
    cx, floor = x + TRUNK_SIZE / 2, y + TRUNK_SIZE
    if abs(trigger - cx) > TRUNK_MAX_PAST_LINE:
        return [f'needs its trigger line at most {int(TRUNK_MAX_PAST_LINE)} px from its centre, so the trunk is in view when the line is crossed '
                f'(the line is at {int(trigger)}, the centre at {int(cx)})']
    if abs(trigger - cx) < TRUNK_PAST_LINE:
        return [f'needs its trigger line at least {int(TRUNK_PAST_LINE)} px from its centre (the line is at {int(trigger)}, the centre at {int(cx)})']
    if room and (x < room[0] or x + TRUNK_SIZE > room[0] + room[2] or y < room[1] or floor > room[1] + room[3]
                 or trigger < room[0] or trigger > room[0] + room[2]):
        return ['needs the trunk and its trigger line inside its room']
    solids = trunk_solids(collisions)
    if not floor_cover([(r[0], r[1], r[2] - r[0], 0) for r in solids], floor, x, x + TRUNK_SIZE):
        return [f'needs solid floor whose top is its bottom edge under all of its {int(TRUNK_SIZE)} px (a bump to stand on)']
    direction = -1 if trigger < cx else 1
    edge = (room[0] + room[2] if direction > 0 else room[0]) if room else (1e9 if direction > 0 else -1e9)
    last, _, open_ended, hollows, lowest, highest = trunk_course(cx, floor, direction, solids, edge)
    if open_ended:
        return ["rolls to the room's edge: the floor must end in a wall or a pit inside the room"]
    shelter, break_x = False, cx + direction * last
    for lo, hi, depth in hollows:
        if (hi > trigger) if direction < 0 else (lo < trigger):
            return [f'has a hollow at x {int(lo)} to {int(hi)} between its trigger line and the trunk: every hollow must lie behind the line']
        if depth > TRUNK_DEPTH + TRUNK_EPS:
            shown = 'no floor' if math.isinf(depth) else int(depth)
            return [f'has a hollow at x {int(lo)} to {int(hi)} deeper than {int(TRUNK_DEPTH)} px ({shown}): the hero must climb out of it']
        gap = trigger - hi if direction < 0 else lo - trigger
        if (hi - lo >= TRUNK_MIN_SHELTER and abs(depth - TRUNK_DEPTH) <= TRUNK_EPS and gap >= TRUNK_LINE_PAST
                and (break_x <= lo if direction < 0 else break_x >= hi)):
            shelter = True
    if not shelter:
        return [f'needs a hollow {int(TRUNK_MAX_HOLLOW)} px wide and {int(TRUNK_DEPTH)} px deep behind its trigger line '
                f'(at least {int(TRUNK_LINE_PAST)} px from it) that the roll passes over']
    lo_x, hi_x = min(cx, cx + direction * last) - TRUNK_RADIUS, max(cx, cx + direction * last) + TRUNK_RADIUS
    top = lowest - TRUNK_CENTRE_ABOVE - TRUNK_RADIUS
    sweep = [lo_x, top, hi_x - lo_x, highest + TRUNK_STEP - top]
    if any(t and overlaps(t, sweep) for t in map(swept, spawn)):
        return ['has a moving solid in its roll (a platform, wall, ladder or escalator)']
    if room and (sweep[0] < room[0] or sweep[0] + sweep[2] > room[0] + room[2]):
        return ['rolls out of its room']
    for name, area in standing:
        if overlaps(area, sweep):
            return [f'rolls through the room {name}']
    return []


# The magpie (#949, D221): mirrors Magpie.problem. The bird is its own 32x24 frame whatever the object's size; the bough is 48 px wide
# and starts 16 px before it (trunk=left) or ends 16 px after it (trunk=right).
MAGPIE_JAVA = OBJECTS_JAVA.parent / 'enemy' / 'Magpie.java'
MAGPIE_BOUGH_JAVA = OBJECTS_JAVA / 'PerchBough.java'  # both boughs' shared constants


def magpie_constant(name):
    return java_constant(MAGPIE_JAVA, name)


def magpie_problems(o, collisions, room, standing, cave=False):
    """Mirror of Magpie.perchProblem and Magpie.problem; `standing` is a list of (name, (x, y, w, h)); `cave` says the room is a cave (no magpie lives there, D311)."""
    if cave:
        return ['does not live in a cave (D311); a cave has the dripping stalactite']
    if prop(o, 'perch'):
        return ['has a perch property (it sits on a bough on a trunk only)']
    x, y, w, h = box(o)
    if not (w > 0 and h > 0):
        return ['needs positive bounds']
    trunk = prop(o, 'trunk')
    if trunk not in ('left', 'right'):
        return ['needs a trunk property, left or right (the side its bough grows from)']
    fw, fh = magpie_constant('FRAME_WIDTH'), magpie_constant('FRAME_HEIGHT')
    bw, root = java_constant(MAGPIE_BOUGH_JAVA, 'WIDTH'), java_constant(MAGPIE_BOUGH_JAVA, 'ROOT_TO_BIRD')
    lob = magpie_constant('LOB_HEADROOM')
    feet = y + fh
    bough = x - root if trunk == 'left' else x + fw + root - bw
    if room and (x < room[0] or x + fw > room[0] + room[2] or bough < room[0] or bough + bw > room[0] + room[2]
                 or y - lob < room[1] or feet > room[1] + room[3]):
        return ['has its bird, bough or throw leaving the room']
    solids = [box(c) for c in collisions if kind(c) not in ('Platform', 'QuickSand')]
    if any(overlaps(s, [x, y, fw, fh]) for s in solids):
        return ['stands inside a solid']
    if any(overlaps(s, [x, y - lob, fw, lob]) for s in solids):
        return [f'has a solid within {int(lob)} px over it, in the way of its throw']
    body_x, body_w = magpie_constant('BODY_X'), magpie_constant('BODY_WIDTH')
    left, right = x + body_x, x + body_x + body_w
    tops = [box(c)[1] for c in collisions if kind(c) != 'QuickSand' and box(c)[0] < right and box(c)[0] + box(c)[2] > left
            and box(c)[1] >= feet - 1.0]
    if not tops:
        return ['has no floor under its bough']
    low, high = magpie_constant('MIN_HEIGHT'), magpie_constant('MAX_HEIGHT')
    if not low <= min(tops) - feet <= high:
        return [f'must sit {int(low)} to {int(high)} px over its floor, not {int(min(tops) - feet)}']
    reach = magpie_constant('SIGHT_RANGE') + magpie_constant('SPAWN_CLEARANCE')
    centre = left + body_w / 2
    for name, (px, py, pw, ph) in standing:
        if name != 'exit' and abs(px + pw / 2 - centre) <= reach and py + ph >= feet - magpie_constant('SIGHT_ABOVE'):
            return [f'sees the {name} (within {int(reach)} px)']
    return []


# The dripping stalactite (#1166, D313): mirrors DripStalactite.problem and the lip clearance of RoomChecks.dripStalactite.
DRIP_JAVA = OBJECTS_JAVA / 'DripStalactite.java'
AIMED_JAVA = OBJECTS_JAVA / 'AimedThrow.java'
DRIP_LIP_CLEARANCE = 24.0


def drip_problems(o, collisions, room, standing, stones=()):
    n = lambda name: java_constant(DRIP_JAVA, name)
    x, y, w, h = box(o)
    width, height = n('WIDTH'), n('HEIGHT')
    if (w, h) != (width, height):
        return [f'must be {int(width)}x{int(height)}']
    inset, reach = n('GROOVE_INSET'), n('GROOVE_REACH')
    left, top, rw, rh = room if room else (x - reach, y, 2 * reach + width, height)
    start, end = max(left + inset, x + width / 2 - reach), min(left + rw - inset, x + width / 2 + reach)
    if x < start or x + width > end or y + height > top + rh:
        return ['leaves its room']
    solids = [box(c) for c in collisions if kind(c) not in ('Platform', 'QuickSand')]
    covered, grown = start, True
    while grown and covered < end:
        grown = False
        for sx, sy, sw, sh in solids:
            if abs(sy + sh - y) < .5 and sx <= covered < sx + sw:
                covered, grown = sx + sw, True
    if covered < end:
        return [f'needs a flat solid ceiling over its whole groove, x {int(start)} to {int(end)}']
    strip = [start, y, end - start, java_constant(AIMED_JAVA, 'DRAW')]
    if any(overlaps(s, strip) or overlaps(s, [x, y, width, height]) for s in solids):
        return ['has a solid in its growth or its groove']
    sight = n('SIGHT_RANGE') + n('SPAWN_CLEARANCE')
    for name, (px, py, pw, ph) in standing:
        if name != 'exit' and abs(px + pw / 2 - (x + width / 2)) <= sight:
            return [f'sees the {name} (within {int(sight)} px)']
    return [f'stands within {int(DRIP_LIP_CLEARANCE)} px of the stone lip {describe(s)}' for s in stones
            if abs(box(s)[0] + box(s)[2] / 2 - (x + width / 2)) < DRIP_LIP_CLEARANCE]


# The watchers: the forest's owl (#955, D250, mirrors Owl.problem) and the caves' crystal (#1165, D311, mirrors Crystal.problem), which
# share their clock, sight and place checks (mirrors Watch). Each is its own 32x32 frame whatever the object's size. The owl's bough is
# 48 px wide and starts 16 px before it (trunk=left) or ends 16 px after it (trunk=right).
OWL_JAVA = OBJECTS_JAVA.parent / 'enemy' / 'Owl.java'
CRYSTAL_JAVA = OBJECTS_JAVA / 'Crystal.java'
WATCH_JAVA = OBJECTS_JAVA.parent / 'Watch.java'
OWL_BOUGH_JAVA = OBJECTS_JAVA / 'PerchBough.java'
TRAP_WARNINGS_JAVA = OBJECTS_JAVA.parent.parent / 'TrapWarnings.java'


def owl_constant(name):
    return java_constant(OWL_JAVA, name)


def watch_constant(name):
    return java_constant(WATCH_JAVA, name)


def watch_cycle():
    """Watch.CYCLE_SECONDS: shut, the shared default warning and open (where `phase` wraps)."""
    return watch_constant('SHUT_SECONDS') + java_constant(TRAP_WARNINGS_JAVA, 'DEFAULT_WARNING_SECONDS') + watch_constant('OPEN_SECONDS')


def watch_phase_problems(text):
    """Mirror of Watch.phaseProblem: empty is 0, else a finite number of seconds from 0 up to (not including) the cycle."""
    if not text:
        return []
    try:
        value = float(text.strip())
    except ValueError:
        value = math.nan
    if math.isfinite(value) and 0 <= value < watch_cycle():
        return []
    return [f'has a phase property that is not a number of seconds from 0 to under {watch_cycle():g}']


def watch_clear(frm, to, solids):
    """Mirror of Watch.clear: no solid on the line, traced in steps of SIGHT_STEP with a 2 px probe."""
    dx, dy = to[0] - frm[0], to[1] - frm[1]
    steps = max(1, math.ceil(max(abs(dx), abs(dy)) / watch_constant('SIGHT_STEP')))
    for i in range(1, steps):
        px, py = frm[0] + dx * i / steps, frm[1] + dy * i / steps
        if any(overlaps(sol, [px - 1, py - 1, 2, 2]) for sol in solids):
            return False
    return True


def watch_place_problems(frame, body_x, body_w, eye, ledge, collisions, standing):
    """Mirror of Watch.placeProblem; `standing` is a list of (name, (x, y, w, h)); `ledge` says it stands on a ledge of rock."""
    x, y, fw, fh = frame
    solids = [box(c) for c in collisions if kind(c) not in ('Platform', 'QuickSand')]
    if any(overlaps(s, [x, y, fw, fh]) for s in solids):
        return ['stands inside a solid']
    feet, left, right = y + fh, x + body_x, x + body_x + body_w
    under = [box(c) for c in collisions if kind(c) != 'QuickSand' and box(c)[0] < right and box(c)[0] + box(c)[2] > left
             and box(c)[1] >= feet - 1.0]
    if ledge:  # boxes whose top lies on the feet line; together they must carry the whole body
        rock = [b for b in under if b[1] <= feet + 1.0]
        if not rock or min(b[0] for b in rock) > left or max(b[0] + b[2] for b in rock) < right:
            return ['has no ledge of rock under its feet for its whole body to stand on']
        under = [b for b in under if b[1] > feet + 1.0]
    tops = [b[1] for b in under]
    if not tops:
        return ['has no floor under it, lower than its feet']
    low = watch_constant('MIN_HEIGHT')
    if min(tops) - feet < low:
        return [f'must sit at least {int(low)} px over its floor, not {int(min(tops) - feet)}']
    reach = watch_constant('SIGHT_RANGE') + watch_constant('SPAWN_CLEARANCE')
    head, foot = watch_constant('HEAD_INSET'), watch_constant('FEET_INSET')
    for name, (px, py, pw, ph) in standing:
        if name == 'exit' or abs(px + pw / 2 - eye[0]) > reach:
            continue
        hx = px + pw / 2
        if (watch_clear(eye, (hx, py + ph / 2), solids) or watch_clear(eye, (hx, py + head), solids)
                or watch_clear(eye, (hx, py + ph - foot), solids)):
            return [f'sees the {name} (within {int(reach)} px, in the open)']
    return []


def owl_problems(o, collisions, room, standing, cave=False):
    """Mirror of Owl.problem; `cave` says the room is a cave (no owl lives there, D311)."""
    x, y, w, h = box(o)
    if not (w > 0 and h > 0):
        return ['needs positive bounds']
    if cave:
        return ['has no place in a cave (no owl lives there: a Crystal watches in a cave, D311)']
    trunk = prop(o, 'trunk')
    if trunk not in ('left', 'right'):
        return ['needs a trunk property, left or right (the side its bough grows from)']
    problems = watch_phase_problems(prop(o, 'phase'))
    if problems:
        return problems
    fw, fh = owl_constant('FRAME_WIDTH'), owl_constant('FRAME_HEIGHT')
    bw, root = java_constant(OWL_BOUGH_JAVA, 'WIDTH'), java_constant(OWL_BOUGH_JAVA, 'ROOT_TO_BIRD')
    bough = x - root if trunk == 'left' else x + fw + root - bw
    if room and (x < room[0] or x + fw > room[0] + room[2] or bough < room[0] or bough + bw > room[0] + room[2]
                 or y < room[1] or y + fh > room[1] + room[3]):
        return ['has its bird, eyes or bough leaving the room']
    return watch_place_problems((x, y, fw, fh), owl_constant('BODY_X'), owl_constant('BODY_WIDTH'),
                                (x + owl_constant('EYE_X'), y + owl_constant('EYE_Y')), False, collisions, standing)


def crystal_problems(o, collisions, room, standing, cave=False):
    """Mirror of Crystal.problem: the watcher of a cave, on a ledge of rock."""
    x, y, w, h = box(o)
    if not (w > 0 and h > 0):
        return ['needs positive bounds']
    if not cave:
        return ["watches only in a cave (the forest's watcher is the Owl)"]
    problems = watch_phase_problems(prop(o, 'phase'))
    if problems:
        return problems
    size = java_constant(CRYSTAL_JAVA, 'SIZE')
    if room and (x < room[0] or x + size > room[0] + room[2] or y < room[1] or y + size > room[1] + room[3]):
        return ['leaves the room']
    return watch_place_problems((x, y, size, size), java_constant(CRYSTAL_JAVA, 'BASE_X'), java_constant(CRYSTAL_JAVA, 'BASE_WIDTH'),
                                (x + java_constant(CRYSTAL_JAVA, 'HEART_X'), y + java_constant(CRYSTAL_JAVA, 'HEART_Y')), True, collisions, standing)


SWARM_JAVA = OBJECTS_JAVA.parent / 'enemy' / 'MosquitoSwarm.java'
SWARM_SIZE = (java_constant(SWARM_JAVA, 'WIDTH'), java_constant(SWARM_JAVA, 'HEIGHT'))
SWARM_SPEED, SWARM_REACH = java_constant(SWARM_JAVA, 'SPEED'), java_constant(SWARM_JAVA, 'SCATTER_REACH')
SWARM_UNDER, SWARM_OVER = java_constant(SWARM_JAVA, 'UNDER_CLEARANCE'), java_constant(SWARM_JAVA, 'OVER_TOP')
SWARM_HEADROOM, SWARM_MIN_OPEN = java_constant(SWARM_JAVA, 'OVER_HEADROOM'), java_constant(SWARM_JAVA, 'MIN_OPEN_SECONDS')
SWARM_TILE = 16.0  # Enemy.TILE_SIZE
FALL_DISTANCE = java_constant(OBJECTS_JAVA / 'FallingPlatform.java', 'FALL_DISTANCE')
# RoomChecks.SPIDER_BLOCKER_TYPES: hanging and moving objects a swarm may not meet, as they are placed.
SWARM_BLOCKER_TYPES = tuple(re.findall(r'"(\w+)"', re.search(r'SPIDER_BLOCKER_TYPES = Set\.of\(([^)]*)\)',
                                                             (OBJECTS_JAVA.parent.parent / 'world' / 'RoomChecks.java').read_text(encoding='utf-8')).group(1)))


def fall_columns(spawn, collisions, room):
    """RoomChecks.fallColumns: the columns the room's falling branches and stones drop through, to the first solid below each."""
    def in_room(o):
        x, y, w, h = box(o)
        return room is None or (room[0] <= x + w / 2 < room[0] + room[2] and room[1] <= y + h / 2 < room[1] + room[3])
    columns = []
    for o in spawn:
        if kind(o) not in ('FallingBranch', 'FallingStone') or not in_room(o):
            continue
        x, y, w, h = box(o)
        floors = [box(c)[1] for c in collisions if kind(c) != 'QuickSand' and in_room(c)
                  and box(c)[0] < x + w and box(c)[0] + box(c)[2] > x and box(c)[1] >= y + h]
        if floors:  # a trap with no floor below fails in check_falling_traps
            columns.append((x, y, w, min(floors) - y))
    return columns


def swarm_blockers(spawn, collisions, room):
    """RoomChecks.swarm's blockers: solids and platforms, hanging objects, everything a moving one passes through or falls through."""
    blockers = [box(c) for c in collisions if kind(c) != 'QuickSand'] + fall_columns(spawn, collisions, room)
    for o in spawn:
        x, y, w, h = box(o)
        t = kind(o)
        if t in SWARM_BLOCKER_TYPES:
            blockers.append((x, y, w, h))
        if t == 'FallingPlatform':
            blockers.append((x, y, w, h + FALL_DISTANCE))
        elif t in ('Escalator', 'Ladder'):
            blockers.append(tuple(swept(o)))
        elif t == 'Actionable' and prop(o, 'type') == 'Wall' and prop(o, 'movement') == 'vertical':
            blockers.append((x, y - h, w, 2 * h))
    return blockers


def swarm_open_long_enough(start, end, highest, lowest):
    if start > end:
        return False
    return (start <= highest and end >= lowest) or 2 * (end - start) / SWARM_SPEED >= SWARM_MIN_OPEN


def swarm_problems(o, collisions, spawn, room, standing, view, cave=False, line=None, water=None):
    """Mirror of MosquitoSwarm.problem (D151). `room` is the (x, y, w, h) of the owning room. A swarm that rides on rising water (D355) is judged on the `line`
    (highest, lowest y) it flies with the water at one mark, over the box `water` as its only floor."""
    x, y, w, h = box(o)
    if w <= 0 or h <= 0:
        return ['needs positive bounds']
    errors = []
    neg, pos = rhythm_number(o, 'offNeg', 0.0, errors), rhythm_number(o, 'offPos', 0.0, errors)
    if errors:
        return ['needs finite, non-negative offNeg and offPos']
    if neg < 0 or pos < 0:
        return ['needs finite, non-negative offNeg and offPos']
    vertical = prop(o, 'isVertical').lower() == 'true'
    width, height = SWARM_SIZE
    left = x - (0 if vertical else neg * SWARM_TILE) - SWARM_REACH
    right = x + (0 if vertical else pos * SWARM_TILE) + width + SWARM_REACH
    highest, lowest = y - (neg * SWARM_TILE if vertical else 0), y + (pos * SWARM_TILE if vertical else 0)
    if line:
        highest, lowest = line
    sweep = (left, highest, right - left, lowest + height - highest)
    if room and (left < room[0] or right > room[0] + room[2] or highest < room[1] or lowest + height > room[1] + room[3]):
        return ['has its sweep leaving the room']
    if room and highest < seen_top(room, cave, view):
        return ["flies above the camera's view of its room"]
    blockers = swarm_blockers(spawn, collisions, room)
    if any(overlaps(sweep, b) for b in blockers):
        return ['has something solid, one-way or moving on its line']
    for name, area in standing:
        if overlaps(sweep, area):
            return [f'flies over the room {name}']
    # RoomChecks.swarmWays: the Swamp's crust and mire are ground to pass on; water with hummocks is crossed from one to the next, so the way past is measured
    # from their tops, and open water between two banks of one height by a jump, so from the banks
    ground = [box(c) for c in collisions if kind(c) != 'QuickSand']
    floors = [box(c) for c in collisions] + [box(s) for s in spawn if kind(s) == 'FallingPlatform' and prop(s, 'skin') == 'crust']
    floors += [moving_areas(s) for s in spawn if kind(s) == 'Escalator' and prop(s, 'skin') == 'sunken']  # a sunken log's way is a way to pass on
    posts, waters = [box(s) for s in spawn if kind(s) == 'Hummock'], [box(s) for s in spawn if kind(s) == 'BlackWater']
    floors += [(wx, py, ww, ph) for px, py, pw, ph in posts for wx, _, ww, _ in waters if px < wx + ww and wx < px + pw]
    floors += [(wx, ly, ww, wh) for wx, _, ww, wh in waters for lx, ly, lw, _ in ground for rx, ry, _, _ in ground if lx + lw == wx and rx == wx + ww and ly == ry]
    floors = [water] if water else floors
    near, far = math.inf, -math.inf
    column = left + 0.5
    while column < right:
        surface = min((f[1] for f in floors if f[0] <= column <= f[0] + f[2] and f[1] >= lowest + height), default=None)
        if surface is None:
            return [f'needs a floor under x {int(column)}']
        near, far = min(near, surface), max(far, surface)
        column += 1.0
    headroom = not any(overlaps((left, near - SWARM_HEADROOM, right - left, SWARM_HEADROOM), b) for b in blockers)
    if not vertical:
        if y + height <= near - SWARM_UNDER or (headroom and y >= far - SWARM_OVER):
            return []
        return [f'leaves no way past: pass at least {int(SWARM_UNDER)} px above the floor, or at most {int(SWARM_OVER)} px high '
                f'with {int(SWARM_HEADROOM)} px of clear height']
    under = swarm_open_long_enough(highest, min(lowest, near - SWARM_UNDER - height), highest, lowest)
    over = headroom and swarm_open_long_enough(max(highest, far - SWARM_OVER), lowest, highest, lowest)
    return [] if under or over else [f'leaves no way past open for {SWARM_MIN_OPEN} s of a cycle']


WATER_JAVA = ROOT / 'core/src/main/java/com/jlogicsoftware/kimeria/entity/objects/RisingWater.java'
WATER_ROOF_GAP, WATER_DRY, WATER_GRID = java_constant(WATER_JAVA, 'ROOF_GAP'), java_constant(WATER_JAVA, 'DRY'), 16


def rising_water(o, collisions, room):
    """((box, marks, bankEnd, plugX, plugY, roof), None) of a RisingWater as RisingWaterLayout.of reads it, or (None, what is wrong)."""
    x, y, w, h = box(o)
    if y + h != room[1] + room[3]:
        return None, "reaches down to the room's lower edge"
    try:
        marks = [float(part) for part in prop(o, 'marks').split(',')]
        numbers = [float(prop(o, key)) for key in ('bankEnd', 'plugX', 'plugY')]
    except ValueError:
        return None, 'needs marks (the y of each stop), bankEnd, plugX and plugY'
    if any(not mark < below or mark % WATER_GRID or mark <= room[1] for below, mark in zip([y] + marks, marks)):
        return None, 'its marks rise one over the other, in the room and on the 16 px grid'
    solids = [box(c) for c in collisions if kind(c) not in ('Platform', 'QuickSand')]
    roof = max([room[1]] + [sy + sh for sx, sy, sw, sh in solids if sy <= room[1] and sx <= x + w / 2 <= sx + sw])
    return ((x, y, w, h), marks, *numbers, roof), None


def rising_water_problems(root, o, spawn, collisions, room):
    """Mirror of RoomChecks.risingWater and RisingWaterLayout.problem (D355)."""
    found, wrong = rising_water(o, collisions, room)
    if wrong:
        return [wrong]
    (x, y, w, _), marks, bank_end, plug_x, plug_y, roof = found
    places = standing_places(root, spawn, o)
    at_start = [(n, b) for n, b in places if n != 'exit'] + [('hint ' + describe(h), box(h)) for h in layers(root).get('Hints', [])]
    goals = [(n, b) for n, b in places if n == 'exit'] + [('pickup ' + describe(c), box(c)) for c in spawn if kind(c) == 'Collectable']
    errors = []
    if sum(kind(c) == 'RisingWater' for c in spawn) > 1:
        errors.append('a room has one rising water')
    if not any(fx + fw == bank_end and fy < y <= fy + fh for fx, fy, fw, fh in (box(c) for c in collisions if kind(c) != 'QuickSand')):
        errors.append(f'no dry bank ends at its bankEnd {bank_end:g}')
    if not (x < plug_x < x + w and roof < plug_y < y):
        errors.append('its plug (plugX, plugY) hangs on the back wall, over the water')
    errors += [f'covers the room {n} at the start' for n, b in at_start if b[1] + b[3] > y]
    errors += [f'its last mark is less than {WATER_DRY:g} px under the room {n}' for n, b in goals if b[1] + b[3] > marks[-1] - WATER_DRY]
    return errors


def riding_swarm_problems(o, water, collisions, spawn, room, standing, view, cave):
    """Mirror of RoomChecks.ridingSwarm (D355): judged at every mark, its line cut off under the roof; it leaves the way from bank to bank open at either's height."""
    found, _ = rising_water(water, collisions, room)
    if found is None:
        return []   # the water itself is refused
    if prop(o, 'isVertical').lower() != 'true':
        return ['a swarm over rising water flies up and down']
    (wx, wy, ww, wh), marks, *_, roof = found
    ceiling, (x, y, w, _), errors = roof + WATER_ROOF_GAP, box(o), []
    banks = [f for f in (box(c) for c in collisions if kind(c) != 'QuickSand') if roof < f[1] < wy <= f[1] + f[3]]
    for level in [wy] + marks:
        highest = max(ceiling, y - float(prop(o, 'offNeg') or 0) * SWARM_TILE - (wy - level))
        lowest = max(ceiling, y + float(prop(o, 'offPos') or 0) * SWARM_TILE - (wy - level))
        said = swarm_problems(o, collisions, spawn, room, standing, view, cave, (highest, lowest), (wx, level, ww, wh))
        for bank in banks:
            end = bank[0] + bank[2]
            to = min((f for f in banks if f[0] >= end), default=None)
            if to is None or to[0] == end or bank[1] >= level or to[1] >= level or not (x < to[0] and x + w > end):
                continue
            said += [f'leaves no way past open for {SWARM_MIN_OPEN} s of a cycle' for way in (bank[1], to[1])
                     if not (swarm_open_long_enough(highest, min(lowest, way - SWARM_UNDER - SWARM_SIZE[1]), highest, lowest)
                             or swarm_open_long_enough(max(highest, way - SWARM_OVER), lowest, highest, lowest))]
        errors += [f'{e} (with the water at {level:g})' for e in said]
    return errors


HEDGEHOG_SPAN_SLACK = 1.0  # Enemy.FLOOR_SLACK: floor blocks that meet within this are one floor


def hedgehog_problems(o, collisions, room, standing):
    """Mirror of Hedgehog.problem (#950, D221). `room` is the (x, y, w, h) of the owning room, `standing` the (name, area) of every
    place the hero stands (the entrance, the return portal, the exit). Its numbers are read from Hedgehog.java."""
    java = ENEMY_JAVA / 'Hedgehog.java'
    c = {n: java_constant(java, n) for n in ('FRAME_WIDTH', 'FRAME_HEIGHT', 'BODY_X', 'BODY_WIDTH', 'BODY_HEIGHT', 'HEAR_BAND', 'HEAR_RANGE')}
    x, y, w, h = box(o)
    if w <= 0 or h <= 0:
        return ['needs positive bounds']
    errors = []
    neg, pos = rhythm_number(o, 'offNeg', 0.0, errors), rhythm_number(o, 'offPos', 0.0, errors)
    if errors or neg < 0 or pos < 0:
        return ['needs finite, non-negative offNeg and offPos']
    floor, low, high = y + h, x - neg * PATROL_TILE, x + pos * PATROL_TILE
    if room and (low < room[0] or high + c['FRAME_WIDTH'] > room[0] + room[2] or floor - c['FRAME_HEIGHT'] < room[1] or floor > room[1] + room[3]):
        return ['has its range leaving the room']
    left, right = low + c['BODY_X'], high + c['BODY_X'] + c['BODY_WIDTH']
    floors = [box(b) for b in collisions if kind(b) != 'QuickSand']   # RoomMap.floors: a one-way platform is a floor
    blocks = [box(b) for b in collisions if kind(b) not in ('Platform', 'QuickSand')]   # the solids
    covered = left
    for f in sorted((b for b in floors if abs(b[1] - floor) < 1.0), key=lambda b: b[0]):
        if f[0] <= covered + HEDGEHOG_SPAN_SLACK:
            covered = max(covered, f[0] + f[2])
    if covered < right:
        return ['must shuffle on floor without gaps under its whole range']
    path = (left, floor - c['BODY_HEIGHT'], right - left, c['BODY_HEIGHT'])
    for b in blocks:
        if overlaps(path, b):
            return [f'has a solid in its body\'s way at x {int(b[0])}']
    for name, area in standing:
        if name != 'exit' and area[0] < right + c['HEAR_RANGE'] and area[0] + area[2] > left - c['HEAR_RANGE']:
            return [f"has the room {name} within hearing, {int(c['HEAR_RANGE'])} px, of its range"]
    return []


def walking_mob_problems(o, collisions):
    """Mirror of WalkingMob.problem (#977, D336), for the red and the yellow mob: some floor under the feet where it starts, and no
    solid in its range that is higher than it can hop."""
    java = ENEMY_JAVA / 'WalkingMob.java'
    left, top, width, height = (java_constant(java, n) for n in ('BODY_X', 'BODY_Y', 'BODY_WIDTH', 'BODY_HEIGHT'))
    x, y, _, _ = box(o)
    left, feet = x + left, y + top + height
    if not any(abs(fy - feet) < 1.0 and fx < left + width and fx + fw > left
               for fx, fy, fw, _ in (box(b) for b in collisions if kind(b) != 'QuickSand')):   # RoomMap.floors: a one-way platform is a floor
        return ['has no floor under its feet where it starts']
    step = java_constant(java, 'STEP_HEIGHT')
    start, end = x - 16 * float(prop(o, 'offNeg') or 0), x + 16 * float(prop(o, 'offPos') or 0)   # where the hero's centre is noticed
    if any(sx < end and sx + sw > start and sy < feet - step - 1.0 and sy + sh > feet - height
           for sx, sy, sw, sh in (box(b) for b in collisions if kind(b) not in ('QuickSand', 'Platform'))):   # RoomMap.solids
        return [f'has a solid in its range that is higher than the {int(step)} px it can hop']
    return []


def thorn_room(root, o):
    """The (x, y, w, h) of the room holding the object's centre, or the whole map, or None when the map has no size."""
    cx, cy = float(o.get('x', 0)) + float(o.get('width', 0)) / 2, float(o.get('y', 0)) + float(o.get('height', 0)) / 2
    for r in layers(root).get('Rooms', []):
        if kind(r) in ROOM_KINDS:
            rx, ry, rw, rh = box(r)
            if rx <= cx < rx + rw and ry <= cy < ry + rh:
                return [rx, ry, rw, rh]
    if root.get('width') and root.get('tilewidth'):
        return [0.0, 0.0, int(root.get('width')) * int(root.get('tilewidth')), int(root.get('height')) * int(root.get('tileheight'))]
    return None


def in_cave(root, o):
    """True when the object lies in a SideRoom marked cave (the property RoomLayout.CAVE)."""
    cx, cy = float(o.get('x', 0)) + float(o.get('width', 0)) / 2, float(o.get('y', 0)) + float(o.get('height', 0)) / 2
    for r in layers(root).get('Rooms', []):
        if kind(r) == 'SideRoom' and prop(r, 'cave') == 'true':
            rx, ry, rw, rh = box(r)
            if rx <= cx < rx + rw and ry <= cy < ry + rh:
                return True
    return False


def apply_layer_offsets(root):
    """Fold each object group's offsetx/offsety into its objects, as the game's loader does (forest-2's SpawnPoints is offset by -16)."""
    for group in root.findall('objectgroup'):
        dx, dy = float(group.get('offsetx', 0)), float(group.get('offsety', 0))
        if not (dx or dy):
            continue
        for o in group.findall('object'):
            o.set('x', repr(float(o.get('x', 0)) + dx)); o.set('y', repr(float(o.get('y', 0)) + dy))


def check_gated_exits(groups):
    """#852, D206: a RoomExit with dormant = true is opened by exactly one Trigger of its room whose `target` is it, and is no side room's way back.
    Mirrors RoomChecks.gatedExit and RoomLayout."""
    errors = []
    spawn, rooms = groups.get('SpawnPoints', []), groups.get('Rooms', [])
    side_names = {r.get('name') for r in rooms if kind(r) == 'SideRoom'}
    for gate in (r for r in rooms if kind(r) == 'RoomExit' and prop(r, 'dormant') == 'true'):
        if gate.get('name') in side_names:
            errors.append(f"{describe(gate)}: a side room's portal back cannot be dormant")
        levers = [t for t in spawn if kind(t) == 'Trigger' and prop(t, 'target').strip() == gate.get('id')]
        if len(levers) != 1:
            errors.append(f"{describe(gate)}: a dormant exit needs exactly one Trigger whose target is it, found {len(levers)}")
            continue
        room = next((r for r in rooms if kind(r) == 'Room' and r.get('name') == gate.get('name')), None)
        lever = levers[0]
        if room is not None:
            rx, ry, rw, rh = (float(room.get(k, 0)) for k in ('x', 'y', 'width', 'height'))
            cx, cy = float(lever.get('x')) + float(lever.get('width', 0)) / 2, float(lever.get('y')) + float(lever.get('height', 0)) / 2
            if not (rx <= cx < rx + rw and ry <= cy < ry + rh):
                errors.append(f"{describe(gate)}: its lever {describe(lever)} stands outside the room")
    return errors


def check_map(path):
    root = ET.parse(path).getroot()
    apply_layer_offsets(root)
    groups = layers(root)
    spawn, collisions = groups.get('SpawnPoints', []), groups.get('Collisions', [])
    by_id = {o.get('id'): o for o in spawn}
    errors = []
    for o in collisions:
        if kind(o) in MECHANISMS:
            errors.append(f"{describe(o)}: {kind(o)} is in the Collisions layer; mechanisms must be in SpawnPoints")
    for o in spawn:
        if kind(o) == 'Actionable' and prop(o, 'type') not in ACTIONABLE_KINDS:
            errors.append(f"{describe(o)}: Actionable needs property type = {' or '.join(ACTIONABLE_KINDS)}")
    errors.extend(check_rhythm_traps(root, spawn))
    for o in collisions:
        if kind(o) in THORNS:
            errors.append(f"{describe(o)}: {kind(o)} is in the Collisions layer; traps must be in SpawnPoints")
    for o in (o for o in spawn if kind(o) in THORNS):
        errors.extend(f"{kind(o)} {describe(o)} {e}" for e in thorn_problems(o, collisions, spawn, thorn_room(root, o)))
    for o in collisions:
        if kind(o) in EXPLOSIVES:
            errors.append(f"{describe(o)}: {kind(o)} is in the Collisions layer; traps must be in SpawnPoints")
    for o in (o for o in spawn if kind(o) in EXPLOSIVES):
        errors.extend(f"{kind(o)} {describe(o)} {e}"
                      for e in explosive_problems(o, collisions, spawn, thorn_room(root, o), standing_places(root, spawn, o)))
    for o in collisions:
        if kind(o) in FUNGI:
            errors.append(f"{describe(o)}: {kind(o)} is in the Collisions layer; traps must be in SpawnPoints")
    for o in (o for o in spawn if kind(o) in FUNGI):
        errors.extend(f"{kind(o)} {describe(o)} {e}"
                      for e in fungus_problems(o, collisions, spawn, thorn_room(root, o), standing_places(root, spawn, o)))
    for o in collisions:
        if kind(o) == 'Deadfall':
            errors.append(f"{describe(o)}: Deadfall is in the Collisions layer; traps must be in SpawnPoints")
    for o in (o for o in spawn if kind(o) == 'Deadfall'):
        errors.extend(f"Deadfall {describe(o)} {e}"
                      for e in deadfall_problems(o, collisions, spawn, thorn_room(root, o), standing_places(root, spawn, o)))
    for o in collisions:
        if kind(o) == 'RollingTrunk':
            errors.append(f"{describe(o)}: RollingTrunk is in the Collisions layer; traps must be in SpawnPoints")
    for o in (o for o in spawn if kind(o) == 'RollingTrunk'):
        errors.extend(f"RollingTrunk {describe(o)} {e}"
                      for e in trunk_problems(o, collisions, spawn, thorn_room(root, o), standing_places(root, spawn, o)))
    for o in collisions:
        if kind(o) == 'MosquitoSwarm':
            errors.append(f"{describe(o)}: MosquitoSwarm is in the Collisions layer; monsters must be in SpawnPoints")
    for o in (o for o in spawn if kind(o) == 'MosquitoSwarm'):
        place = (collisions, spawn, thorn_room(root, o), standing_places(root, spawn, o), view_height(), in_cave(root, o))
        flood = next((w for w in spawn if kind(w) == 'RisingWater'), None)
        errors.extend(f"MosquitoSwarm {describe(o)} {e}" for e in (swarm_problems(o, *place) if flood is None else riding_swarm_problems(o, flood, *place)))
    for o in (o for o in spawn if kind(o) == 'RisingWater'):
        errors.extend(f"RisingWater {describe(o)} {e}" for e in rising_water_problems(root, o, spawn, collisions, thorn_room(root, o)))
    for o in (o for o in spawn if kind(o) in ('RedMob', 'YellowMob')):
        errors.extend(f"{kind(o)} {describe(o)} {e}" for e in walking_mob_problems(o, collisions))
    for o in (o for o in spawn if kind(o) == 'Hedgehog'):
        errors.extend(f"Hedgehog {describe(o)} {e}" for e in
                      hedgehog_problems(o, collisions, thorn_room(root, o), standing_places(root, spawn, o)))
    for o in (o for o in spawn if kind(o) == 'Magpie'):
        errors.extend(f"Magpie {describe(o)} {e}"
                      for e in magpie_problems(o, collisions, thorn_room(root, o), standing_places(root, spawn, o), in_cave(root, o)))
    for o in (o for o in spawn if kind(o) == 'DripStalactite'):
        errors.extend(f"DripStalactite {describe(o)} {e}" for e in
                      drip_problems(o, collisions, thorn_room(root, o), standing_places(root, spawn, o),
                                    [t for t in spawn if kind(t) == 'FallingStone' and thorn_room(root, t) == thorn_room(root, o)]))
    for name, problems in (('Owl', owl_problems), ('Crystal', crystal_problems)):
        for o in (o for o in spawn if kind(o) == name):
            errors.extend(f"{name} {describe(o)} {e}"
                          for e in problems(o, collisions, thorn_room(root, o), standing_places(root, spawn, o), in_cave(root, o)))
    for trigger in (o for o in spawn if kind(o) == 'Trigger'):
        target = prop(trigger, 'target').strip()
        if target:
            mechanism = by_id.get(target)
            gate = next((r for r in groups.get('Rooms', []) if r.get('id') == target), None)
            if mechanism is None and gate is not None:  # #852, D206: the lever of a dormant exit
                if kind(gate) != 'RoomExit' or prop(gate, 'dormant') != 'true':
                    errors.append(f"Trigger {describe(trigger)}: target {describe(gate)} is in the Rooms layer; "
                                  "only a RoomExit with dormant = true may be a lever's target")
            elif mechanism is None:
                where = 'is in the Collisions layer' if any(c.get('id') == target for c in collisions) \
                    else 'does not exist'
                errors.append(f"Trigger {describe(trigger)}: target {target} {where}")
            elif kind(mechanism) not in MECHANISMS:
                errors.append(f"Trigger {describe(trigger)}: target {describe(mechanism)} has type "
                              f"'{kind(mechanism)}', expected {', '.join(MECHANISMS)}")
            continue
        same_name = [o for o in spawn if o.get('name') == trigger.get('name') and kind(o) in MECHANISMS]
        solid = [o for o in same_name if kind(o) != 'Escalator'] or same_name
        if len(solid) != 1:
            errors.append(f"Trigger {describe(trigger)}: no 'target' set and {len(solid)} mechanisms share its name "
                          "(set the 'target' property, or give it exactly one same-named mechanism)")
    errors += check_fern_flowers(spawn)
    errors += check_gated_exits(groups)
    errors += check_falling_traps(root, groups)
    errors += check_caves(groups)
    errors += [f"{kind(o)} {describe(o)} is no object of a room: {NOT_IN_A_ROOM[kind(o)]}" for o in spawn if kind(o) in NOT_IN_A_ROOM]
    errors += check_pits(groups)
    if tmx.is_shipped(path):   # the fixtures of the tests are bare rooms
        errors += check_standing_places(groups)
    errors += check_decor(root, spawn, collisions)
    errors += check_bog_decor(spawn)
    errors += check_still_decor(spawn, groups.get('Hints', []))
    errors += check_flowers_decor(spawn, groups.get('Hints', []), collisions, tmx.level_name(path),
                                 [r for r in groups.get('Rooms', []) if kind(r) == 'Room'], groups.get('Rooms', []))
    errors += check_hanging_vines(root, spawn, collisions)
    errors += check_branches(root, spawn, collisions)
    errors += check_ladder_clearance(spawn)
    errors += check_hint_text(groups)
    return [f"{path.name}: {e}" for e in errors]


SUNKEN_LOG = (64.0, 16.0)  # SunkenLog.WIDTH, HEIGHT


def check_fern_flowers(spawn):
    """RoomChecks.trigger and sunkenLog (D350): a flower wakes a sunken log or a wall and answers the hero's hand only; a sunken log sleeps, goes level, floats on one BlackWater
    all its way and is woken by a flower, never by a lever, which could stop it."""
    errors, woken = [], {}
    for t in (o for o in spawn if kind(o) == 'Trigger'):
        skin, target = prop(t, 'skin').strip(), prop(t, 'target').strip()
        things = [o for o in spawn if kind(o) in MECHANISMS and (o.get('id') == target if target else o.get('name') == t.get('name'))]
        if skin and skin != 'flower':
            errors.append(f"Trigger {describe(t)}: unknown skin '{skin}' (expected flower)")
        if skin != 'flower':
            continue
        woken.update({o.get('id'): True for o in things})
        if not things:
            errors.append(f"Trigger {describe(t)}: a flower wakes a sunken log or a wall of its room, and names neither")
        if prop(t, 'throwActivated') == 'true':
            errors.append(f"Trigger {describe(t)}: a flower answers the hero's hand only")
        errors += [f"Trigger {describe(t)}: a flower wakes a sunken log or a wall, not {describe(o)}" for o in things
                   if not (kind(o) == 'Escalator' and prop(o, 'skin') == 'sunken' or kind(o) == 'Actionable' and prop(o, 'type') == 'Wall')]
    for o in (o for o in spawn if kind(o) == 'Escalator' and prop(o, 'skin').strip()):
        x, y, w, h = _rect(o)
        left, _, wide, _ = moving_areas(o)
        if prop(o, 'skin') != 'sunken':
            errors.append(f"Escalator {describe(o)}: unknown skin '{prop(o, 'skin')}' (expected sunken)")
            continue
        if (w, h) != SUNKEN_LOG:
            errors.append(f"Escalator {describe(o)}: a sunken log is 64 x 16 px")
        if prop(o, 'isVertical') == 'true' or prop(o, 'running') != 'false':
            errors.append(f"Escalator {describe(o)}: a sunken log needs running = false and goes to the side, never up")
        if not any(kind(b) == 'BlackWater' and _rect(b)[1] == y + h and _rect(b)[0] <= left and _rect(b)[0] + _rect(b)[2] >= left + wide for b in spawn):
            errors.append(f"Escalator {describe(o)}: its foot must lie on the surface of one BlackWater all its way")
        if o.get('id') not in woken:
            errors.append(f"Escalator {describe(o)}: no fern flower of its room wakes it")
    return errors


# #726: a zone message is drawn from its anchor (45 % down the zone, or the zone's own `textY`) and hides nothing the hero must
# read. Mirrors Hud.ZONE_WIDTH (400 px, centred on the zone) and two lines of the larger font tier (D137), 48 px.
HINT_TEXT_WIDTH, HINT_TEXT_HEIGHT, HINT_ANCHOR_FRACTION, HINT_POST_WIDTH, HINT_CLEARABLE_TOP = 400.0, 48.0, 0.45, 16.0, 96.0


def check_hint_text(groups):
    """Every message zone's text box clears the gameplay objects and the ledges, walls and platforms around it. Room-edge
    walls and 16 px posts (the hanging roots) carry no lesson and are not read; the floor lies below every text. Only objects
    whose top lies at or below HINT_CLEARABLE_TOP are measured: those are cleared by lifting the text (`textY`). A ladder or a
    pillar that reaches the room's ceiling cannot be cleared that way (it needs the text moved sideways: author's decision, #726)."""
    spawn, collisions = groups.get('SpawnPoints', []), groups.get('Collisions', [])
    things = [(o, _rect(o)) for o in spawn if kind(o) in MECHANISMS or kind(o) == 'Trigger']
    things += [(o, _rect(o)) for o in collisions
               if kind(o) in ('', 'Platform') and _num(o, 'width') > HINT_POST_WIDTH and _num(o, 'y') < 256]
    things = [(o, r) for o, r in things if r[1] >= HINT_CLEARABLE_TOP]
    errors = []
    for zone in groups.get('Hints', []):
        if not prop(zone, 'message'):
            continue
        top = float(prop(zone, 'textY') or _num(zone, 'y') + _num(zone, 'height') * HINT_ANCHOR_FRACTION)
        text = (_num(zone, 'x') + _num(zone, 'width') / 2 - HINT_TEXT_WIDTH / 2, top, HINT_TEXT_WIDTH, HINT_TEXT_HEIGHT)
        errors += [f"Hint {describe(zone)}: its message covers {kind(o) or 'solid'} {describe(o)}; set the zone's textY above it (#726)"
                   for o, r in things if _overlap(text, r)]
    return errors


# D126: Up picks up, uses and climbs, so nothing the hero operates by hand stands near a ladder. Mirrors
# RoomChecks.ladderClearance; the ladder zone is the union of its raised and lowered spans.
LADDER_CLEARANCE = 32


def is_hand_operated(o):
    return kind(o) in ('Stone', 'CarryableTorch') or (kind(o) == 'Trigger' and prop(o, 'throwActivated') != 'true')


def check_ladder_clearance(spawn):
    errors = []
    for ladder in (o for o in spawn if kind(o) == 'Ladder'):
        x, y, w, h = (float(ladder.get(k) or 0) for k in ('x', 'y', 'width', 'height'))
        bottom = y + h + float(prop(ladder, 'dropDistance') or 0)
        for o in (o for o in spawn if is_hand_operated(o)):
            ox, oy, ow, oh = (float(o.get(k) or 0) for k in ('x', 'y', 'width', 'height'))
            gap = math.hypot(max(x - (ox + ow), ox - (x + w), 0), max(y - (oy + oh), oy - bottom, 0))
            if gap < LADDER_CLEARANCE:
                errors.append(f"{describe(o)}: stands {gap:g} px from ladder {describe(ladder)}; "
                              f"keep hand-operated objects {LADDER_CLEARANCE} px away (D126)")
    return errors


# FallingBranch / FallingStone (D45, #232): mirrors core/.../world/FallingTrapLayout.java for maps.
FALLING_ZONE = ('zoneX', 'zoneY', 'zoneWidth', 'zoneHeight')
FALLING_JAVA = ROOT / 'core' / 'src' / 'main' / 'java' / 'com' / 'jlogicsoftware' / 'kimeria' / 'entity' / 'objects' / 'FallingStone.java'
GRAVITY, MIN_FLIGHT = 900.0, 0.3  # FallingTrap.GRAVITY / MIN_FLIGHT_SECONDS
LIP_TOP = 'lipTop'  # FallingTrapLayout.LIP_TOP: removed (#792), the stone's y is where its lip hangs; a map carrying it fails
MAX_START_ABOVE_LIP = 8.0  # FallingTrapLayout.MAX_START_ABOVE_LIP (#792): the off-screen band of a room 8 px taller than the view
AHEAD, AHEAD_LEAD = 'ahead', 96.0  # FallingTrapLayout.AHEAD / AHEAD_LEAD (#945): a zone this far before the column strikes ahead of a runner
ROOTS_RISE = 4.0  # FallingStone.ROOTS_RISE_PX: the top of the ahead-roots frame that lies in the rock above the lip's top
BOUGH, TRUNK, BOUGH_CLEARANCE = 'bough', 'trunk', 112.0  # FallingTrapLayout.TRUNK / BOUGH_CLEARANCE (D348): the skin that hangs from a tree, its side, and its height over the floor
ROOF_BOUGH = 'roof-bough'  # FallingStone.Hang.ROOF (D355): a bough that grows out of a lodge's roof and, like a stone, hangs under a solid block
FALLING_PROPERTIES = (*FALLING_ZONE, 'skin', AHEAD, TRUNK)  # FallingTrapLayout.PROPERTIES: any other key fails (a misspelling)
GAME_JAVA = ROOT / 'core' / 'src' / 'main' / 'java' / 'com' / 'jlogicsoftware' / 'kimeria' / 'KimeriaGame.java'


def view_height():
    """KimeriaGame.LOGICAL_H, read from the Java class: the camera height the stone's lip must fit under."""
    return float(re.search(r'LOGICAL_H\s*=\s*([0-9.]+)f', GAME_JAVA.read_text(encoding='utf-8')).group(1))


def stone_lip_height(ahead=False):
    """FallingStone.Skin.lipReach: how far the at-rest cue hangs, from sprite_layouts (the source of FallingStone's sheets)."""
    from sprite_layouts import FOREST_TRAP_SHEETS
    if ahead:
        return FOREST_TRAP_SHEETS['ahead-roots'][0][1] - ROOTS_RISE
    return float(FOREST_TRAP_SHEETS['stone-lip'][0][1])


def background_grid(root):
    """The gids of the map's play layer as rows (FallingTrapLayout reads TiledMapData.backgroundGrid), or None without one. The
    play layer is the one named Background: a forest map's scenery layers (#236) come before it in the file."""
    data = root.find("layer[@name='Background']/data")
    if data is None:
        data = root.find('layer/data')   # a test map's single, unnamed tile layer
    if data is None or not (data.text or '').strip():
        return None
    width = int(root.get('width', 0))
    cells = [int(v) for v in data.text.replace('\n', '').split(',') if v.strip()]
    return [cells[i:i + width] for i in range(0, len(cells), width)]


# Cells a stone's lip cannot hang from: empty, or the dark canopy clump of the play layer (terrain.grid `canopy-*`, gids 1, 21, 41,
# 61, 81, 101, 80, 100, 120, 20, 40, 60 of ForestTerrain.tsx, firstgid 1): foliage drawn for the hanging vines, no rock or soil (D112).
CANOPY_GIDS = frozenset((1, 21, 41, 61, 81, 101, 80, 100, 120, 20, 40, 60))
HANGS_FROM_NOTHING = CANOPY_GIDS | {0}


def under_tiles(top, body, root):
    """FallingTrapLayout.underTiles: `top` is the bottom face of a drawn tile row over the column, open air below it; a canopy cell
    is not a row to hang from (stricter than the game, which only asks for a drawn cell)."""
    grid = background_grid(root)
    tw, th = int(root.get('tilewidth', 16)), int(root.get('tileheight', 16))
    if grid is None or top % th != 0:
        return False
    below, first, last = int(top // th), int(body[0] // tw), int((body[0] + body[2] - 1) // tw)
    above = below - 1
    if above < 0 or below >= len(grid) or first < 0 or last >= len(grid[0]):
        return False
    nothing = HANGS_FROM_NOTHING if tmx.play_sheet(root) != 'SwampTerrain' else {0}   # peat on these ids there
    return all(grid[above][c] not in nothing and grid[below][c] == 0 for c in range(first, last + 1))


def floor_camera_top(room, view):
    """FallingTrapLayout.floorCameraTop: the camera's top edge while the hero stands on the floor of the room."""
    return room[1] + (room[3] - view) / 2 if room[3] <= view else room[1] + room[3] - view


FALLING_TRAP_LAYOUT_JAVA = OBJECTS_JAVA.parent.parent / 'world' / 'FallingTrapLayout.java'
VERTICAL_CAMERA_FOLLOW_JAVA = OBJECTS_JAVA.parent / 'player' / 'VerticalCameraFollow.java'
ONE_SCREEN_SLACK = java_constant(FALLING_TRAP_LAYOUT_JAVA, 'ONE_SCREEN_SLACK')   # a cave this much taller than the view or less keeps one floor camera


def seen_top(room, cave, view):
    """FallingTrapLayout.seenTop: the highest row the picture can show; a tall cave (#981) is followed up and down, so its top row; any other room, its floor camera."""
    return room[1] if cave and room[3] > view + ONE_SCREEN_SLACK else floor_camera_top(room, view)


def tall_cave(room, cave, view):
    """FallingTrapLayout.tall: a cave more than ONE_SCREEN_SLACK taller than the view (#981)."""
    return bool(cave) and room[3] > view + ONE_SCREEN_SLACK


def rise_slack():
    """VerticalCameraFollow.RISE_SLACK, declared as `<factor>f * Player.PROPORTION`: the factor read from the source, so the tool cannot drift from it."""
    found = re.search(r'\bRISE_SLACK\s*=\s*([0-9.]+)f\s*\*\s*Player\.PROPORTION\s*;', VERTICAL_CAMERA_FOLLOW_JAVA.read_text(encoding='utf-8'))
    if found is None:
        raise ValueError('VerticalCameraFollow.java no longer declares RISE_SLACK as a factor of Player.PROPORTION')
    return float(found.group(1)) * java_constant(PLAYER_JAVA, 'PROPORTION')


def tall_camera_top(room, view, feet):
    """FallingTrapLayout.tallCameraTop: the lowest the camera's top can lie (the largest y) while the hero's feet stand at `feet` in a tall cave: the steady target
    (Player.UP_FOLLOW over the focus), with the follow's rise slack (VerticalCameraFollow.RISE_SLACK = 24 x Player.PROPORTION) added."""
    hero_y = feet - HERO_BODY[1] - HERO_BODY[3]
    slack = rise_slack()
    return max(room[1], min(room[1] + room[3] - view, hero_y + slack - java_constant(PLAYER_JAVA, 'UP_FOLLOW')))


def lip_in_view(room, cave, view, lip, zone):
    """FallingTrapLayout.lipInView: in a tall cave the lip lies within MAX_START_ABOVE_LIP px of the picture's top for a hero standing on the floor of the zone (its
    bottom), the rise slack included. Any other room has one floor camera, which stone_lip_top already lowers the lip to."""
    return not tall_cave(room, cave, view) or lip >= tall_camera_top(room, view, zone[1] + zone[3]) - MAX_START_ABOVE_LIP


def stone_lip_top(body, room, cave=False):
    """FallingTrapLayout: the lip's top is the stone's y, lowered to the camera's top edge when it starts in the off-screen band."""
    return max(body[1], seen_top(room, cave, view_height()))


def falling_stone_skins():
    """The skin names are the string keys of FallingStone.SKINS: one source of truth, read from the Java class."""
    text = FALLING_JAVA.read_text(encoding='utf-8')
    block = re.search(r'SKINS\s*=\s*java\.util\.Map\.of\((.*?)\);', text, re.S)
    return tuple(re.findall(r'"([^"]+)"\s*,\s*new Skin\(', block.group(1))) if block else ()


DECOR_JAVA = FALLING_JAVA.with_name('Decor.java')


def decor_kinds():
    """The kind names are the string keys of Decor.KINDS: one source of truth, read from the Java class."""
    block = re.search(r'KINDS\s*=\s*java\.util\.Map\.of(?:Entries)?\((.*?)\);', DECOR_JAVA.read_text(encoding='utf-8'), re.S)
    return tuple(re.findall(r'"([^"]+)"\s*,\s*new Kind\(', block.group(1))) if block else ()


DECOR_STILL_ARG, DECOR_HANGS_ARG, DECOR_FLOATS_ARG = 3, 4, 11  # positions in `new Kind(sheet, frames, brushes, still, hangs, ..., leans, floats)`


def _decor_kinds_with(arg):
    """The kinds whose boolean argument at position `arg` of their Kind(...) in Decor.KINDS is true."""
    block = re.search(r'KINDS\s*=\s*java\.util\.Map\.of(?:Entries)?\((.*?)\);', DECOR_JAVA.read_text(encoding='utf-8'), re.S)
    if not block:
        return ()
    return tuple(name for name, args in re.findall(r'"([^"]+)"\s*,\s*new Kind\(([^)]*)\)', block.group(1))
                 if [a.strip() for a in args.split(',')][arg:arg + 1] == ['true'])


def decor_still_kinds():
    """The kinds with the `still` flag in Decor.KINDS (#299): never animated, so they must not pose as an active mushroom."""
    return _decor_kinds_with(DECOR_STILL_ARG)


def decor_hanging_kinds():
    """The kinds with the `hangs` flag in Decor.KINDS (#421): attached by their top edge, like a HangingVine."""
    return _decor_kinds_with(DECOR_HANGS_ARG)


def decor_floating_kinds():
    """The kinds with the `floats` flag in Decor.KINDS (D344): they lie on black water, not on the ground."""
    return _decor_kinds_with(DECOR_FLOATS_ARG)


def _hangs(root, o, collisions):
    """Whether `o`'s top edge is its room's top or the bottom of a solid block it overlaps (world Y grows downward)."""
    body, room = _rect(o), thorn_room(root, o)
    return (room is not None and body[1] == room[1]) or any(
        kind(c) != 'QuickSand' and _x_overlap(_rect(c), body) and _num(c, 'y') + _num(c, 'height') == body[1] for c in collisions)


def check_decor(root, spawn, collisions):
    """Decor (#239): a known kind, a positive size, and the bottom edge on the top of a solid block (world Y grows downward);
    a floating kind (D344) instead lies whole on the surface of a BlackWater; a hanging kind (#421) instead has its top edge on its room's top or under a solid block, as a HangingVine."""
    kinds, hanging, floating, errors = decor_kinds(), decor_hanging_kinds(), decor_floating_kinds(), []
    for o in (o for o in spawn if kind(o) == 'Decor'):
        label = f"Decor {describe(o)}"
        if (prop(o, 'kind') or '').lower() not in kinds:
            errors.append(f"{label}: unknown kind '{prop(o, 'kind')}', known: {', '.join(kinds)}"); continue
        body = _rect(o)
        if not (body[2] > 0 and body[3] > 0):
            errors.append(f"{label}: needs a positive size"); continue
        if (prop(o, 'kind') or '').lower() in hanging:
            if not _hangs(root, o, collisions):
                errors.append(f"{label}: its top edge ({body[1]:g}) is neither the room's top nor the bottom of a solid block")
            continue
        bottom = body[1] + body[3]
        if (prop(o, 'kind') or '').lower() in floating:
            if not any(_num(w, 'y') == bottom and _num(w, 'x') <= body[0] and body[0] + body[2] <= _num(w, 'x') + _num(w, 'width')
                       for w in spawn if kind(w) == 'BlackWater'):
                errors.append(f"{label}: its bottom edge ({bottom:g}) is not on the surface of black water, whole within it")
            continue
        if (prop(o, 'kind') or '').lower() == 'bridge-post':  # D350: a stake of the old footbridge stands in the water, its foot out of sight
            if not any(_rect(w)[0] <= body[0] and body[0] + body[2] <= _rect(w)[0] + _rect(w)[2] and _rect(w)[1] <= bottom for w in spawn if kind(w) in ('BlackWater', 'RisingWater')) \
                    and not any(kind(p) == 'Decor' and prop(p, 'kind') == 'bridge-post' and p is not o and _num(p, 'x') == body[0] and body[1] < _num(p, 'y') <= bottom for p in spawn):   # or on a stake under it
                errors.append(f"{label}: it stands in no black water")
            continue
        if not any(kind(c) != 'QuickSand' and _x_overlap(_rect(c), body) and _num(c, 'y') == bottom for c in collisions):
            errors.append(f"{label}: its bottom edge ({bottom:g}) is not on the top of a solid block")
    return errors


FUNGI = ('HoneyFungus', 'FalseHoneyFungus')
FUNGUS_ZONE_ABOVE = 32.0  # FungusTrap.ZONE_ABOVE: the trigger zone starts this far above the footprint (world Y grows downward)
FUNGUS_DEFAULT_ZONE = 64.0  # FungusTrap.DEFAULT_ZONE
# D344: the traps the Swamp's harmless plants could be taken for, and how far they keep from one (px, edge to edge).
BOG_LOOKALIKES = {'cattail': ('ThornRoot', 'ThornTuft'), 'cotton-grass': ('ThornRoot', 'ThornTuft'), 'lily-pad': ('LegHold',), 'lily-pad-small': ('LegHold',)}
BOG_LOOKALIKE_GAP = 48.0


def check_bog_decor(spawn):
    """The Swamp's living decor (D344): BOG_LOOKALIKE_GAP px from the trap it could be taken for, and nothing afloat over a hummock."""
    errors, floating = [], decor_floating_kinds()
    for o in (o for o in spawn if kind(o) == 'Decor'):
        name = (prop(o, 'kind') or '').lower()
        for t in (t for t in spawn if kind(t) in BOG_LOOKALIKES.get(name, ()) and _overlaps(_grown(_rect(o), BOG_LOOKALIKE_GAP), _rect(t))):
            errors.append(f"Decor {describe(o)}: a harmless {name} within {BOG_LOOKALIKE_GAP:g} px of the {kind(t)} {describe(t)} it could be taken for")
        for t in (t for t in spawn if name in floating and kind(t) == 'Hummock' and _x_overlap(_rect(o), _rect(t))):
            errors.append(f"Decor {describe(o)}: floats over the Hummock {describe(t)}")
    return errors


STILL_MAX_PER_LEVEL = 2  # #299: one or two static look-alikes per level, or the player learns to ignore every mushroom
SCENERY = ('Decor', 'HangingVine', 'Player')  # spawn objects that are not traps, pickups or mechanisms


def _overlaps(a, b):
    return a[0] < b[0] + b[2] and b[0] < a[0] + a[2] and a[1] < b[1] + b[3] and b[1] < a[1] + a[3]


def _number(o, key, default):
    try:
        return float(prop(o, key)) if prop(o, key) != '' else default
    except ValueError:
        return default


def fungus_zone(o):
    """The trigger zone of an active mushroom, as FungusTrap.triggerZone: the footprint widened by zone (or zoneLeft/zoneRight)."""
    zone = _number(o, 'zone', FUNGUS_DEFAULT_ZONE)
    left, right = _number(o, 'zoneLeft', zone), _number(o, 'zoneRight', zone)
    x, y, w, h = _rect(o)
    return (x - left, y - FUNGUS_ZONE_ABOVE, w + left + right, h + FUNGUS_ZONE_ABOVE)


def decor_of(spawn, kinds):
    """The Decor objects of one of these kinds."""
    return [o for o in spawn if kind(o) == 'Decor' and (prop(o, 'kind') or '').lower() in kinds]


def still_count_problems(maps):
    """At most STILL_MAX_PER_LEVEL static look-alikes in a level; `maps` is the layers of each of its maps."""
    count = sum(len(decor_of(groups.get('SpawnPoints', []), decor_still_kinds())) for groups in maps)
    return [f"{count} static look-alike decor objects, at most {STILL_MAX_PER_LEVEL} per level"] if count > STILL_MAX_PER_LEVEL else []


def check_still_decor(spawn, hints):
    """Static look-alike mushrooms (#299): never over an active mushroom's zone (which holds its swell), a hint zone, or any trap,
    pickup or mechanism, so scenery can never hide a warning, a hint or a pickup. How many a level holds: still_count_problems."""
    mine = decor_of(spawn, decor_still_kinds())
    errors = []
    others = [o for o in spawn if kind(o) not in SCENERY and kind(o) not in FUNGI]
    for o in mine:
        box, label = _rect(o), f"Decor {describe(o)}"
        for f in (f for f in spawn if kind(f) in FUNGI and _overlaps(box, fungus_zone(f))):
            errors.append(f"{label}: static look-alike lies on the zone of the active {kind(f)} {describe(f)}")
        for h in (h for h in hints if _overlaps(box, _rect(h))):
            errors.append(f"{label}: static look-alike lies in the hint zone {describe(h)}")
        for t in (t for t in others if _overlaps(box, _rect(t))):
            errors.append(f"{label}: static look-alike hides {kind(t)} {describe(t)}")
    return errors


FLOWER_KINDS = frozenset(('flowers', 'flower-one', 'flower-tall', 'flower-two'))  # #833 the clump, #840 the three single-flower kinds: one rule set for all four
FLOWERS_MAX_PER_LEVEL = 8  # about six a level (6x the first three, D202 update): more would make the decoys noise
FLOWERS_APART = 32.0  # flowers keep this far from each other, edge to edge, so a room does not clump them (#840)
FLOWERS_STANDING_GAP = 48.0  # and this far from a room's entrance (the hero's start body) and its exit: nobody walks through a decoy to start or leave
FLOWERS_MOVING_GAP = 16.0  # and this far from the travel area of anything that moves (an escalator's range, a ladder's drop, a vertical wall's stops, a falling platform's fall)
FLOWERS_PICKUP_GAP = 64.0  # and this far from a pickup (Collectable, Stone, FireballRefill): a bright decoy beside a pickup competes with it
FLOWERS_OBJECT_GAP = 16.0  # and this far from every other gameplay object (a lever, a trap, a monster's body, a pickup): a flower beside one is clutter
FLOWERS_DECOR_GAP = 16.0  # and this far from any other decor that stands on the floor (a bush, a trunk): never inside one
FLOWERS_PICKUPS = ('Collectable', 'Stone', 'FireballRefill')
PLAYER_JAVA = OBJECTS_JAVA.parent / 'player' / 'Player.java'
GRAVITY_JAVA = OBJECTS_JAVA.parent.parent / 'physics' / 'GravityBody.java'


def java_scaled(path, name):
    """A constant written `<number>f * PROPORTION` in a Java source, as its value in px (the hero grew in proportion, D166)."""
    text = path.read_text(encoding='utf-8')
    factor = float(re.search(r'\bPROPORTION\s*=\s*([0-9.]+)f\s*;', text).group(1))
    found = re.search(rf'\b{name}\s*=\s*([0-9.]+)f\s*\*\s*PROPORTION\s*;', text)
    if found is None:
        raise ValueError(f'{path.name} has no constant {name} = <number>f * PROPORTION')
    return float(found.group(1)) * factor


def running_jump():
    """(length, rise) in px of the hero's ordinary running jump on the flat, read from Player.java and GravityBody.java: launch speed
    JUMP_SPEED, gravity GRAVITY_PER_STEP per REFERENCE_STEP, speed MOVE_SPEED. The hero's body width is added by the caller."""
    steps_per_second = float(re.search(r'REFERENCE_STEP\s*=\s*1f\s*/\s*([0-9.]+)f\s*;', GRAVITY_JAVA.read_text(encoding='utf-8')).group(1))
    gravity = java_scaled(PLAYER_JAVA, 'GRAVITY_PER_STEP') * steps_per_second  # px/s^2: GRAVITY_PER_STEP per REFERENCE_STEP
    launch = java_scaled(PLAYER_JAVA, 'JUMP_SPEED')
    return java_scaled(PLAYER_JAVA, 'MOVE_SPEED') * 2 * launch / gravity, launch * launch / (2 * gravity)


JUMP_LENGTH, JUMP_RISE = running_jump()  # about 114 and 74 px
FLOWERS_JUMP_REACH = JUMP_LENGTH + HERO_BODY[2]  # take off at the flower's edge, land this far on: the hero's body covers the last HERO_BODY width
FLOWERS_JUMP_BAND = JUMP_RISE + HERO_BODY[3]  # and the body fills this height above the floor along the arc


def moving_areas(o):
    """RoomChecks.movingAreas for one spawn object: the whole area it passes through (escalator range, falling platform's fall, a vertical
    wall from its lowered to its raised stop, a ladder's drop), or None for an object that stays."""
    x, y, w, h = _rect(o)
    t = kind(o)
    if t == 'Escalator':
        neg, pos = _number(o, 'offNeg', 0.0) * ESCALATOR_TILE, _number(o, 'offPos', 0.0) * ESCALATOR_TILE
        return (x, y - neg, w, h + neg + pos) if (prop(o, 'isVertical') or '').lower() == 'true' else (x - neg, y, w + neg + pos, h)
    if t == 'FallingPlatform':
        return (x, y, w, h + FALL_DISTANCE)
    if t == 'Actionable' and prop(o, 'type') == 'Wall' and prop(o, 'movement') == 'vertical':
        return (x, y - h, w, 2 * h)
    if t == 'Ladder':
        return (x, y, w, h + max(0.0, _number(o, 'dropDistance', 0.0)))
    return None


def check_platform_travel(path):
    """D331: a moving platform's whole way stays out of every solid block (RoomChecks.escalator); to touch one is no fault. A one-way
    platform and quicksand are no solids. A map keeps its rooms apart, so every block of the map is compared."""
    root = ET.parse(path).getroot()
    apply_layer_offsets(root)
    groups = layers(root)
    solids = [c for c in groups.get('Collisions', []) if kind(c) not in ('QuickSand', 'Platform')]
    errors = []
    for o in groups.get('SpawnPoints', []):
        if kind(o) != 'Escalator':
            continue
        x, y, w, h = moving_areas(o)
        for c in solids:
            cx, cy, cw, ch = _rect(c)
            if x < cx + cw and x + w > cx and y < cy + ch and y + h > cy:
                errors.append(f"{path.name}: Escalator {describe(o)}: its travel x {x:g}-{x + w:g}, y {y:g}-{y + h:g} runs into the solid {describe(c)} (D331)")
    return errors


def fall_column(o, collisions):
    """The column a FallingBranch or FallingStone drops through, from its top to the first solid below (RoomChecks.fallColumns), or None."""
    if kind(o) not in ('FallingBranch', 'FallingStone'):
        return None
    x, y, w, h = _rect(o)
    below = [_num(c, 'y') for c in collisions if kind(c) != 'QuickSand' and _num(c, 'x') < x + w and _num(c, 'x') + _num(c, 'width') > x and _num(c, 'y') >= y + h]
    return (x, y, w, min(below) - y) if below else None
FLOWERS_MUSHROOM_GAP = 64.0  # the flowers keep this far from an active mushroom's zone and the healer's Mushroom pickup (#833)
FLOWERS_LETHAL_GAP = 48.0  # and this far from any lethal area: the clearance every placement rule of D44 to D47 and D63 uses
FLOWERS_HINT_EXEMPT_MAPS = ('forest-0',)  # the tutorial's message zones tile every standing place of forest-0, so no flowers could stand clear of one; every other map keeps the rule
ENEMY_JAVA = FALLING_JAVA.parent.parent / 'enemy'
# What a monster notices or shoots beyond its patrol, read from its Java class so the gate and the game cannot drift apart:
# kind -> (class file, the constants whose largest value is the reach in px, the constant of the sight band's height or None for a
# hearing circle). A sight line (a band that high from the floor up) is taken on both sides of the patrol, since the monster turns;
# a circle is taken on all sides. Walking mobs (RedMob, YellowMob) notice only inside their patrol plus
# WalkingMob.BUMP_REACH (16 px, under FLOWERS_LETHAL_GAP), the bat and the swarm only fly their route: their patrol is their reach.
MONSTER_REACH = {
    'Snail': ('Snail.java', ('SIGHT_RANGE', 'GOB_RANGE'), 'SIGHT_BAND'),    # sees and spits ahead along its floor
    'Hedgehog': ('Hedgehog.java', ('HEAR_RANGE',), 'HEAR_BAND'),             # hears either side of its body, up to the band, through walls
    'Wolf': ('Wolf.java', ('SIGHT_RANGE', 'LUNGE_REACH', 'HEAR_RADIUS'), 'SIGHT_BAND'),
    'Magpie': ('Magpie.java', ('SIGHT_RANGE',), 'SIGHT_ABOVE'),            # sees ahead and behind from SIGHT_ABOVE over its feet line down to its floor
    'Spider': ('Spider.java', ('HEAR_RADIUS',), None),                       # hears all round, nothing blocks it
    'Beetle': ('Beetle.java', ('HEAR_RADIUS',), None),
    'FlyingBeetle': ('FlyingBeetle.java', ('HEAR_RADIUS',), None),
    'Boss': ('Boss.java', ('WAKE_DISTANCE', 'ROCKS_DISTANCE'), None),
    'Frog': ('Frog.java', ('SIGHT_RANGE', 'TONGUE_RANGE'), 'SIGHT_BAND'),   # sees and lashes along its floor, from every landing
}
MUSHROOMS = ('HoneyFungus', 'FalseHoneyFungus', 'Puffball')  # what the flowers must not crowd: the mushrooms a player reads
FLOWERS_LETHAL = THORNS + EXPLOSIVES + (
    'FalseHoneyFungus', 'Puffball', 'Bomb', 'FallingBranch', 'FallingStone', 'ThornVine', 'HangingHive', 'EmberFissure', 'LanceRoot',
    'LegHold', 'Bramble', 'Deadfall', 'RollingTrunk', 'DripStalactite', 'MosquitoSwarm', 'Bat', 'RedMob', 'YellowMob', 'Beetle', 'FlyingBeetle', 'Spider', 'Snail', 'Hedgehog', 'Magpie', 'Owl', 'Crystal', 'Wolf', 'Boss', 'Frog', 'Leech')
PATROL_TILE = 16.0  # Enemy.TILE_SIZE: offNeg and offPos are in tiles
THORN_DEFAULT_ZONE = 80.0  # ThornTrap.DEFAULT_ZONE


def _union(a, b):
    left, top = min(a[0], b[0]), min(a[1], b[1])
    return (left, top, max(a[0] + a[2], b[0] + b[2]) - left, max(a[1] + a[3], b[1] + b[3]) - top)


def lethal_area(o):
    """The area where a trap or monster can hurt: its rectangle, its route (a polyline or polygon), its patrol (`offNeg`,
    `offPos`, in tiles, along y when `isVertical`), the zone that fires it (`zone`, `zoneLeft`, `zoneRight` for the thorns and the
    false fungus, `zoneX`, `zoneY`, `zoneWidth`, `zoneHeight` for the falling traps) and the blast square of an explosive."""
    x, y, w, h = _rect(o)
    area = (x, y, w, h)
    for shape in o.findall('polyline') + o.findall('polygon'):
        points = [tuple(float(v) for v in p.split(',')) for p in shape.get('points', '').split()]
        if points:
            xs, ys = [x + px for px, _ in points], [y + py for _, py in points]
            area = _union(area, (min(xs), min(ys), max(xs) - min(xs), max(ys) - min(ys)))
    off_neg, off_pos = _number(o, 'offNeg', 0.0) * PATROL_TILE, _number(o, 'offPos', 0.0) * PATROL_TILE
    if (off_neg or off_pos) and prop(o, 'isVertical') == 'true':
        area = _union(area, (x, y - off_neg, w, h + off_neg + off_pos))
    elif off_neg or off_pos:
        area = _union(area, (x - off_neg, y, w + off_neg + off_pos, h))
    if kind(o) == 'DripStalactite':  # its drop can fall anywhere it sees a runner, down to the floor
        reach = java_constant(DRIP_JAVA, 'GROOVE_REACH')
        area = (x + w / 2 - reach, y, 2 * reach, HANGING_DEPTH)
    if kind(o) == 'MosquitoSwarm':  # the cloud stretches SCATTER_REACH px on either side after a sword swing (MosquitoSwarm.problem's sweep)
        area = _union(area, (area[0] - SWARM_REACH, area[1], area[2] + 2 * SWARM_REACH, area[3]))
    if kind(o) == 'FalseHoneyFungus':
        area = _union(area, fungus_zone(o))
    elif kind(o) in THORNS:  # ThornTrap.zoneInto: the footprint widened by the zone, from ZONE_ABOVE above it
        zone = _number(o, 'zone', THORN_DEFAULT_ZONE)
        left, right = _number(o, 'zoneLeft', zone), _number(o, 'zoneRight', zone)
        area = _union(area, (x - left, y - FUNGUS_ZONE_ABOVE, w + left + right, h + FUNGUS_ZONE_ABOVE))
    if prop(o, 'zoneWidth'):
        area = _union(area, (_number(o, 'zoneX', x), _number(o, 'zoneY', y), _number(o, 'zoneWidth', w), _number(o, 'zoneHeight', h)))
    if kind(o) in EXPLOSIVES:
        area = _union(area, (x + w / 2 - BLAST_SIZE / 2, y + h / 2 - BLAST_SIZE / 2, BLAST_SIZE, BLAST_SIZE))
    return area


def _grown(area, gap):
    return (area[0] - gap, area[1] - gap, area[2] + 2 * gap, area[3] + 2 * gap)


HANGING_DEPTH = 4096.0  # px below the feet line on a map that lists no room: the room's own bottom cuts it on every real map
HANGING_SIGHT = ('Magpie',)  # kinds whose sight constant is the height ABOVE the feet line the band starts at and which reaches down to the room's floor
MONSTER_STRIKE = {'Snail': ('GOB_RANGE',), 'Frog': ('TONGUE_RANGE',), 'Magpie': ('SIGHT_RANGE',), 'Wolf': ('LUNGE_REACH',)}  # the part of MONSTER_REACH that hurts a hero who is there (#842): the spit and the lunge, not the noticing


def monster_reach(o, rooms=()):
    """The area a monster senses or shoots into beyond its patrol, or None for a kind without one (MONSTER_REACH): its lethal area
    widened by the largest of its reach constants, as a band along the floor for a sight line or on all sides for hearing. It never
    leaves the monster's room (`rooms`, the `Room` objects of the map): the walls close it, the spider hears only in its room
    (Spider.HEAR_RADIUS) and the boss wakes only in its arena."""
    row = MONSTER_REACH.get(kind(o))
    return None if row is None else _monster_area(o, rooms, row[0], row[1], row[2])


def monster_strike(o, rooms=()):
    """The area where a monster strikes beyond its patrol (MONSTER_STRIKE: the snail's spit range, the wolf's lunge), as `monster_reach`
    shapes it, or None for a kind that only notices, flies or walks its route. A hero who lands in it is hit (#842)."""
    names = MONSTER_STRIKE.get(kind(o))
    return None if names is None else _monster_area(o, rooms, MONSTER_REACH[kind(o)][0], names, MONSTER_REACH[kind(o)][2])


def _monster_area(o, rooms, file, names, band_name):
    reach = max(java_constant(ENEMY_JAVA / file, n) for n in names)
    x, y, w, h = lethal_area(o)
    if band_name is None:
        area = (x - reach, y - reach, w + 2 * reach, h + 2 * reach)
    elif kind(o) in HANGING_SIGHT:  # from the constant over the feet line down: to the room's floor, or far down on a bare map
        above = java_constant(ENEMY_JAVA / file, band_name)
        area = (x - reach, y + h - above, w + 2 * reach, above + HANGING_DEPTH)
    else:
        band = java_constant(ENEMY_JAVA / file, band_name)
        area = (x - reach, y + h - band, w + 2 * reach, band)
    for r in rooms:
        rx, ry, rw, rh = box(r)
        if rx <= x + w / 2 < rx + rw and ry <= y + h / 2 < ry + rh:
            left, top = max(area[0], rx), max(area[1], ry)
            return (left, top, max(0.0, min(area[0] + area[2], rx + rw) - left), max(0.0, min(area[1] + area[3], ry + rh) - top))
    return area


def _room_place(rooms, o):
    """The place in `rooms` of the room holding the object's centre, or None when the map lists no room around it."""
    cx, cy = _num(o, 'x') + _num(o, 'width') / 2, _num(o, 'y') + _num(o, 'height') / 2
    for i, r in enumerate(rooms):
        rx, ry, rw, rh = box(r)
        if rx <= cx < rx + rw and ry <= cy < ry + rh:
            return i
    return None


def _same_room(rooms, a, b):
    """Whether both objects stand in one listed room; an object outside every room is in no room, so in none the same. A map that lists
    no rooms (a bare test map) is one room."""
    if not rooms:
        return True
    place = _room_place(rooms, a)
    return place is not None and place == _room_place(rooms, b)


def _jump_floor_problem(collisions, box_):
    """None when solid floor of the flower's own level runs FLOWERS_JUMP_REACH px from each of its edges (a hero who jumps it from its
    edge lands on floor), or the side and the x where it ends. The run stops short at a wall the hero cannot get over (a block whose top is
    at least JUMP_RISE above the floor; a one-way platform is no wall, quicksand is no floor): the jump ends at the wall. A lower block
    (a step) does not stop the jump: the hero clears it, so its span counts as covered and the floor must go on beyond it, or the jump
    clears the step and lands off the ledge (#842)."""
    floor = box_[1] + box_[3]
    lane = [c for c in collisions if kind(c) not in ('QuickSand', 'Platform') and _num(c, 'y') < floor - FLOOR_TOLERANCE < _num(c, 'y') + _num(c, 'height') + HERO_BODY[3]]
    walls = [_rect(c) for c in lane if _num(c, 'y') <= floor - JUMP_RISE]
    steps = [ET.Element('object', {'x': str(_num(c, 'x')), 'y': str(floor), 'width': str(_num(c, 'width')), 'height': '1'}) for c in lane if _num(c, 'y') > floor - JUMP_RISE]
    ground = list(collisions) + steps
    for side, edge in (('left', box_[0]), ('right', box_[0] + box_[2])):
        if side == 'right':
            stops = [w[0] for w in walls if w[0] >= edge]
            end = min([edge + FLOWERS_JUMP_REACH] + stops)
            if not floor_covers(ground, floor, edge, end):
                return side, end
        else:
            stops = [w[0] + w[2] for w in walls if w[0] + w[2] <= edge]
            end = max([edge - FLOWERS_JUMP_REACH] + stops)
            if not floor_covers(ground, floor, end, edge):
                return side, end
    return None


def _floor_under(collisions, floor, left, right):
    """Whether some solid block with its top on `floor` lies under any part of `left`..`right`: a stretch the hero could land on."""
    return any(kind(c) != 'QuickSand' and abs(_num(c, 'y') - floor) < FLOOR_TOLERANCE and _num(c, 'x') < right and _num(c, 'x') + _num(c, 'width') > left
               for c in collisions)


def flower_order_problems(maps):
    """What the flower decoys (#833, #840, D202) keep to over a whole level: at most FLOWERS_MAX_PER_LEVEL; two neighbours in
    play order are never of one kind; none comes before the level's first harmless honey fungus (a level with none has no
    such rule). `maps` is the layers of each map of the level in play order, the rooms and after them the caves; in a map x is the order."""
    def place(at):
        index, o = at
        return (index, _num(o, 'x'))

    def of(choose):
        return sorted(((i, o) for i, groups in enumerate(maps) for o in choose(groups.get('SpawnPoints', []))), key=place)
    mine = of(lambda spawn: decor_of(spawn, FLOWER_KINDS))
    errors = []
    if len(mine) > FLOWERS_MAX_PER_LEVEL:
        errors.append(f"{len(mine)} flowers decor objects, at most {FLOWERS_MAX_PER_LEVEL} per level")
    for (_, a), (_, b) in zip(mine, mine[1:]):
        if prop(a, 'kind').lower() == prop(b, 'kind').lower():
            errors.append(f"Decor {describe(b)}: flowers of the same kind '{prop(b, 'kind')}' meet back to back ({describe(a)}); give neighbours different kinds")
    harmless = of(lambda spawn: [o for o in spawn if kind(o) == 'HoneyFungus'])
    if harmless:
        first = harmless[0]
        edge = (first[0], _num(first[1], 'x') + _num(first[1], 'width'))
        errors += [f"Decor {describe(o)}: flowers come before the first harmless HoneyFungus {describe(first[1])}; the player meets a real one first"
                   for i, o in mine if place((i, o)) < edge]
    return errors


def check_flowers_decor(spawn, hints=(), collisions=(), map_name='', rooms=(), markers=()):
    """The flower decoys (#833, #840, D202): bright, harmless, brushing decor of the FLOWER_KINDS that may read for a moment as a trap
    mushroom, so it is rare and kept clear of what a player must read, and doubting it must never cost a life. Every rule holds for
    each flower with its own rectangle (the kinds differ in size); what they keep to over the whole level is flower_order_problems.
    Flowers keep FLOWERS_APART px from each other; not on the zone of, or within
    FLOWERS_MUSHROOM_GAP px of, an active mushroom, a puffball or the healer's Mushroom pickup; FLOWERS_PICKUP_GAP px from every pickup;
    not over any trap, pickup or mechanism and FLOWERS_OBJECT_GAP px from each, nor within FLOWERS_MOVING_GAP px of the travel area of anything that moves
    (`moving_areas`, RoomChecks.movingAreas); FLOWERS_DECOR_GAP px from other floor decor (a bush, a trunk); FLOWERS_STANDING_GAP px from a
    room's entrance (the hero's start body) and its exit (`markers`, the Rooms layer's RoomStart and RoomExit objects);
    not in a hint zone (except in FLOWERS_HINT_EXEMPT_MAPS); standing on solid floor that runs FLOWERS_LETHAL_GAP px either side of
    them, so no pit edge or floor end lies within a hesitant step; at least FLOWERS_LETHAL_GAP px from every lethal area (a trap's
    zone, a monster's patrol, a swarm's scatter reach, a falling trap's column) and from every monster's reach (`monster_reach`: the
    sight line, the spit, the hearing circle); no lethal area of the same room within one running jump of the flower in either
    direction (FLOWERS_JUMP_REACH, read from Player.java: a hero who jumps the flower must not land in danger) where there is floor of
    the flower's own level to land on."""
    mine = decor_of(spawn, FLOWER_KINDS)
    errors = []
    for i, a in enumerate(mine):
        for b in mine[i + 1:]:
            if _overlaps(_grown(_rect(a), FLOWERS_APART / 2), _grown(_rect(b), FLOWERS_APART / 2)):
                errors.append(f"Decor {describe(a)}: flowers lie within {FLOWERS_APART:g} px of the flowers {describe(b)}")
    mushrooms = [o for o in spawn if kind(o) in MUSHROOMS or (kind(o) == 'Collectable' and (prop(o, 'item') or o.get('name') or '').lower() == 'mushroom')]
    others = [o for o in spawn if kind(o) not in SCENERY and kind(o) not in FUNGI]
    pickups = [o for o in spawn if kind(o) in FLOWERS_PICKUPS]
    movers = [(o, moving_areas(o)) for o in spawn if moving_areas(o) is not None]
    decors = [o for o in spawn if kind(o) == 'Decor' and (prop(o, 'kind') or '').lower() not in FLOWER_KINDS]
    standing = []
    for m in markers:
        if kind(m) == 'RoomStart':
            standing.append(('room entrance', hero_body_at(*_rect(m)[:2])))
        elif kind(m) == 'RoomExit':
            standing.append(('room exit', _rect(m)))
    lethal = [o for o in spawn if kind(o) in FLOWERS_LETHAL]
    areas = {id(t): [lethal_area(t)] + ([fall_column(t, collisions)] if fall_column(t, collisions) else [])
             + ([tuple(trunk_sweep(t, collisions, rooms))] if kind(t) == 'RollingTrunk' else []) for t in lethal}
    for o in mine:
        box_, label = _rect(o), f"Decor {describe(o)}"
        for f in mushrooms:
            reach = _union(_rect(f), fungus_zone(f)) if kind(f) in FUNGI else _rect(f)
            if _overlaps(_grown(box_, FLOWERS_MUSHROOM_GAP), reach):
                errors.append(f"{label}: flowers lie within {FLOWERS_MUSHROOM_GAP:g} px of the zone of {kind(f)} {describe(f)}")
        for t in (t for t in pickups if _overlaps(_grown(box_, FLOWERS_PICKUP_GAP), _rect(t))):
            errors.append(f"{label}: flowers lie within {FLOWERS_PICKUP_GAP:g} px of the pickup {kind(t)} {describe(t)}")
        for t in (t for t in others if _overlaps(box_, _rect(t))):
            errors.append(f"{label}: flowers hide {kind(t)} {describe(t)}")
        for t in (t for t in others if not _overlaps(box_, _rect(t)) and _overlaps(_grown(box_, FLOWERS_OBJECT_GAP), _rect(t))):
            errors.append(f"{label}: flowers lie within {FLOWERS_OBJECT_GAP:g} px of {kind(t)} {describe(t)}")
        for t, area in movers:
            if _overlaps(_grown(box_, FLOWERS_MOVING_GAP), area):
                errors.append(f"{label}: flowers lie within {FLOWERS_MOVING_GAP:g} px of the travel area of {kind(t)} {describe(t)}")
        for d in decors:
            if _overlaps(box_, _rect(d)):
                errors.append(f"{label}: flowers overlap the decor {prop(d, 'kind')} {describe(d)}")
            elif _overlaps(_grown(box_, FLOWERS_DECOR_GAP), _rect(d)):
                errors.append(f"{label}: flowers lie within {FLOWERS_DECOR_GAP:g} px of the decor {prop(d, 'kind')} {describe(d)}")
        for what, area in standing:
            if _overlaps(_grown(box_, FLOWERS_STANDING_GAP), area):
                errors.append(f"{label}: flowers lie within {FLOWERS_STANDING_GAP:g} px of the {what} at ({area[0]:g}, {area[1]:g})")
        for c in (c for c in collisions if kind(c) != 'QuickSand' and _overlaps(box_, _rect(c))):
            errors.append(f"{label}: flowers sink into the solid block {describe(c)}")
        if map_name not in FLOWERS_HINT_EXEMPT_MAPS:
            for h in (h for h in hints if _overlaps(box_, _rect(h))):
                errors.append(f"{label}: flowers lie in the hint zone {describe(h)}")
        if not floor_covers(collisions, box_[1] + box_[3], box_[0] - FLOWERS_LETHAL_GAP, box_[0] + box_[2] + FLOWERS_LETHAL_GAP):
            errors.append(f"{label}: flowers must stand on solid floor with {FLOWERS_LETHAL_GAP:g} px more of it either side "
                          "(no pit, floor end or ledge edge within a hesitant step)")
        # A running jump over the flower, either way, from its edge: the body then covers FLOWERS_JUMP_REACH px beyond it and, along the
        # arc, FLOWERS_JUMP_BAND px above the floor.
        jump = (box_[0] - FLOWERS_JUMP_REACH, box_[1] + box_[3] - FLOWERS_JUMP_BAND, box_[2] + 2 * FLOWERS_JUMP_REACH, FLOWERS_JUMP_BAND)
        problem = _jump_floor_problem(collisions, box_)
        if problem is not None:
            errors.append(f"{label}: flowers need solid floor for one running jump ({FLOWERS_JUMP_REACH:.0f} px) on each side, to a wall at most: "
                          f"the floor ends or breaks on the {problem[0]} near x {problem[1]:g} (a pit or quicksand there is a landing place that kills)")
        for t in lethal:  # the 48 px rule sees the whole map; only the jump needs the same room (a wall closes the jump)
            if any(_overlaps(_grown(box_, FLOWERS_LETHAL_GAP), a) for a in areas[id(t)]):
                errors.append(f"{label}: flowers lie within {FLOWERS_LETHAL_GAP:g} px of the lethal area of {kind(t)} {describe(t)}")
            elif _same_room(rooms, o, t):
                strike = monster_strike(t, rooms)  # a landing inside the spit line or the lunge is hit too (#842)
                for a, what in [(a, 'danger area') for a in areas[id(t)]] + ([(strike, 'strike reach (spit or lunge)')] if strike else []):
                    if _overlaps(jump, a) and _floor_under(collisions, box_[1] + box_[3], max(jump[0], a[0]), min(jump[0] + jump[2], a[0] + a[2])):
                        errors.append(f"{label}: flowers lie within one running jump ({FLOWERS_JUMP_REACH:.0f} px) of the {what} of {kind(t)} {describe(t)}")
                        break
        for t in (t for t in lethal if monster_reach(t, rooms) and _overlaps(_grown(box_, FLOWERS_LETHAL_GAP), monster_reach(t, rooms))):
            errors.append(f"{label}: flowers lie within {FLOWERS_LETHAL_GAP:g} px of the reach (sight, spit or hearing) of {kind(t)} {describe(t)}")
    return errors


VINE_JAVA = FALLING_JAVA.with_name('HangingVine.java')


def vine_reach():
    """HangingVine.REACH, read from the Java class so the check and the game cannot drift apart."""
    m = re.search(r'REACH\s*=\s*([0-9.]+)f', VINE_JAVA.read_text(encoding='utf-8'))
    return float(m.group(1)) if m else 0.0


def check_hanging_vines(root, spawn, collisions):
    """HangingVine (#239 step 5): a positive size, the top edge on the room's ceiling line or under a solid block (world Y
    grows downward, so the top edge is `y`), and a FallingStone in the same room within reach: a vine nothing can move is dead art."""
    errors, reach = [], vine_reach()
    stones = [o for o in spawn if kind(o) == 'FallingStone']
    for o in (o for o in spawn if kind(o) == 'HangingVine'):
        label = f"HangingVine {describe(o)}"
        body = _rect(o)
        if not (body[2] > 0 and body[3] > 0):
            errors.append(f"{label}: needs a positive size"); continue
        room = thorn_room(root, o)
        if not _hangs(root, o, collisions):
            errors.append(f"{label}: its top edge ({body[1]:g}) is neither the room's top nor the bottom of a solid block"); continue
        anchor = body[0] + body[2] / 2
        near = [s for s in stones if thorn_room(root, s) == room and abs(_num(s, 'x') + _num(s, 'width') / 2 - anchor) < reach]
        if not near:
            errors.append(f"{label}: no FallingStone in its room within {reach:g} px of its anchor, so nothing can move it")
    return errors


def _num(o, key):
    return float(o.get(key, 0))


def _rect(o):
    return (_num(o, 'x'), _num(o, 'y'), _num(o, 'width'), _num(o, 'height'))


def _x_overlap(a, b):
    return a[0] < b[0] + b[2] and a[0] + a[2] > b[0]


def _overlap(a, b):
    return _x_overlap(a, b) and a[1] < b[1] + b[3] and a[1] + a[3] > b[1]


def _inside(inner, outer):
    return (inner[0] >= outer[0] and inner[1] >= outer[1]
            and inner[0] + inner[2] <= outer[0] + outer[2] and inner[1] + inner[3] <= outer[1] + outer[3])


def check_falling_traps(root, groups):
    spawn, collisions = groups.get('SpawnPoints', []), groups.get('Collisions', [])
    traps = [o for o in spawn if kind(o) in ('FallingBranch', 'FallingStone')]
    if not traps:
        return []
    markers = groups.get('Rooms', [])
    rooms = [(m.get('name'), _rect(m)) for m in markers if kind(m) in ROOM_KINDS]
    starts = {m.get('name'): (_num(m, 'x'), _num(m, 'y')) for m in markers if kind(m) == 'RoomStart'}
    if not rooms:
        tw, th = int(root.get('tilewidth', 16)), int(root.get('tileheight', 16))
        player = next((o for o in spawn if kind(o) == 'Player'), None)
        rooms = [('level', (0.0, 0.0, int(root.get('width', 0)) * tw, int(root.get('height', 0)) * th))]
        starts = {'level': (_num(player, 'x'), _num(player, 'y')) if player is not None else (0.0, 0.0)}

    def owner(o):
        r = _rect(o)
        cx, cy = r[0] + r[2] / 2, r[1] + r[3] / 2
        for name, b in rooms:
            if b[0] <= cx < b[0] + b[2] and b[1] <= cy < b[1] + b[3]:
                return name, b
        return None, None

    skins = falling_stone_skins()
    errors = []
    for o in traps:
        label = f"{kind(o)} {describe(o)}"
        stone = kind(o) == 'FallingStone'
        if any(p.get('name') == LIP_TOP for p in o.findall('properties/property')):
            errors.append(f"{label}: {LIP_TOP} was removed (#792): the stone's y is where its lip hangs"); continue
        unknown = sorted(p.get('name') for p in o.findall('properties/property') if p.get('name') not in FALLING_PROPERTIES)
        if unknown:
            errors.append(f"{label}: unknown propert{'y' if len(unknown) == 1 else 'ies'} {', '.join(unknown)} "
                          f"(a falling trap reads {', '.join(sorted(FALLING_PROPERTIES))})"); continue
        body = _rect(o)
        if not (body[2] > 0 and body[3] > 0):
            errors.append(f"{label}: needs a positive size"); continue
        name, room = owner(o)
        if room is None:
            errors.append(f"{label}: object outside rooms"); continue
        if not _inside(body, room):
            errors.append(f"{label}: must start inside its room (never in the D38 ceiling slab)"); continue
        missing = [k for k in FALLING_ZONE if not prop(o, k).strip()]
        if missing:
            errors.append(f"{label}: missing zone propert{'y' if len(missing) == 1 else 'ies'} {', '.join(missing)}"); continue
        try:
            zone = tuple(float(prop(o, k)) for k in FALLING_ZONE)
        except ValueError:
            errors.append(f"{label}: zone properties must be numbers"); continue
        if not all(math.isfinite(v) for v in zone):
            errors.append(f"{label}: zone properties must be finite numbers"); continue
        if zone[2] <= 0 or zone[3] <= 0:
            errors.append(f"{label}: zone needs a positive width and height"); continue
        if not _inside(zone, room):
            errors.append(f"{label}: zone must lie inside its room"); continue
        if prop(o, AHEAD) not in ('', 'true', 'false'):
            errors.append(f"{label}: property {AHEAD} '{prop(o, AHEAD)}' is not true or false"); continue
        ahead, lead = prop(o, AHEAD) == 'true', body[0] - zone[0]
        if ahead and not stone:
            errors.append(f"{label}: only a stone can strike {AHEAD}"); continue
        if stone and ahead != (lead >= AHEAD_LEAD):
            why = (f"it cannot carry '{AHEAD}': a stone that strikes ahead starts {AHEAD_LEAD:g} px before it or more" if ahead
                   else f"it strikes ahead of a runner and must say so and look so: '{AHEAD}' (from {AHEAD_LEAD:g} px, #945)")
            errors.append(f"{label}: its zone starts {lead:g} px before its column, so {why}"); continue
        if stone and (prop(o, 'skin') or 'forest').lower() not in skins:
            errors.append(f"{label}: unknown skin '{prop(o, 'skin')}', known: {', '.join(skins)}"); continue
        bough = stone and prop(o, 'skin').lower() == BOUGH
        if bough and prop(o, TRUNK) not in ('left', 'right'):
            errors.append(f"{label}: a bough needs property {TRUNK}, left or right (the side its tree stands on)"); continue
        if not bough and prop(o, TRUNK):
            errors.append(f"{label}: only a bough has a {TRUNK}"); continue
        bottom = body[1] + body[3]
        same_room = [c for c in collisions if owner(c)[0] == name and kind(c) != 'QuickSand']
        floors = [_num(c, 'y') for c in same_room if _x_overlap(_rect(c), body) and _num(c, 'y') >= bottom]
        if not floors:
            errors.append(f"{label}: has no solid floor below it in its room"); continue
        landing = min(floors)
        flight = math.sqrt(2 * (landing - bottom) / GRAVITY)
        if shorter(flight, MIN_FLIGHT):
            errors.append(f"{label}: drop is too short (flight {flight:.2f} s, minimum {MIN_FLIGHT} s)"); continue
        mover = next((m for m in spawn if kind(m) in ('Actionable', 'Escalator', 'FallingPlatform')
                      and _x_overlap(_rect(m), body) and _num(m, 'y') < landing and _num(m, 'y') + _num(m, 'height') > bottom), None)
        if mover is not None:
            errors.append(f"{label}: a moving or switchable {kind(mover)} [{mover.get('id')}] stands in its fall; its landing could not be fixed")
            continue
        if not _x_overlap(zone, body):
            errors.append(f"{label}: zone must overlap the lethal column (the trap's x-range)")
        if zone[1] + zone[3] <= landing - HERO_BODY[3] or zone[1] >= landing:
            errors.append(f"{label}: zone must overlap the hero's body standing on the floor, or a walking hero can never trigger it")
        sx, sy = starts.get(name, (0.0, 0.0))
        hero = hero_body_at(sx, sy)
        if _overlap(hero, zone) and _x_overlap(hero, body):
            errors.append(f"{label}: the room entrance starts the hero inside the zone and the lethal column")
        if bough and landing - bottom < BOUGH_CLEARANCE:
            errors.append(f"{label}: a bough hangs {BOUGH_CLEARANCE:g} px over the floor or more (now {landing - bottom:g}), out of a full jump's reach")
        elif stone and prop(o, 'skin').lower() == ROOF_BOUGH and landing - bottom < BOUGH_CLEARANCE and not (
                zone[0] <= body[0] and zone[0] + zone[2] >= body[0] + body[2] and zone[1] <= bottom):
            errors.append(f"{label}: a bough in a roof this low ({landing - bottom:g} px over the floor, {BOUGH_CLEARANCE:g} or more is out of reach) needs a zone over its whole column, up to its tip")
        elif stone and not bough:   # a bough hangs from its tree (check_branch_roots), in plain view
            cave = in_cave(root, o)
            # The stone leaves from where its trap is drawn (#792): its y is the lip's top (FallingTrapLayout.validate).
            under = any(_num(c, 'y') + _num(c, 'height') == body[1] and _x_overlap(_rect(c), body) and kind(c) != 'Platform'
                        for c in same_room)
            if body[1] != room[1] and not under and not under_tiles(body[1], body, root):
                errors.append(f"{label}: a stone must start at the room top, directly under a solid block or under a drawn tile row, or it pops into view in mid-air")
            elif stone_lip_top(body, room, cave) - body[1] > MAX_START_ABOVE_LIP:
                errors.append(f"{label}: starts {stone_lip_top(body, room, cave) - body[1]:g} px above its lip (y {stone_lip_top(body, room, cave):g}): the stone would fall out of view, not from its lip; start it at the lip")
            elif not lip_in_view(room, cave, view_height(), stone_lip_top(body, room, cave), zone):
                errors.append(f"{label}: its lip (y {stone_lip_top(body, room, cave):g}) hangs {tall_camera_top(room, view_height(), zone[1] + zone[3]) - stone_lip_top(body, room, cave):g} px over the picture's top for a hero who stands in its zone (more than {MAX_START_ABOVE_LIP:g} px): lower the rock it hangs from")
            elif stone_lip_top(body, room, cave) + stone_lip_height(ahead) > landing:
                errors.append(f"{label}: the lip (y {stone_lip_top(body, room, cave):g}) reaches below the floor it lands on (y {landing:g})")
    return errors


# Tree branches (#349, D80): mirrors FallingPlatform.branchProblem for maps; the numbers are read from the Java class.
PLATFORM_JAVA = FALLING_JAVA.with_name('FallingPlatform.java')
HERO_FRAME = 48.0  # the 48x48 hero frame a RoomStart places


def platform_constant(name):
    found = re.search(rf'\b{name}\s*=\s*([0-9.]+)f', PLATFORM_JAVA.read_text(encoding='utf-8'))
    return float(found.group(1))


def _inside_room(room, c):
    cx, cy = _num(c, 'x') + _num(c, 'width') / 2, _num(c, 'y') + _num(c, 'height') / 2
    return room[0] <= cx < room[0] + room[2] and room[1] <= cy < room[1] + room[3]


def branch_problems(o, collisions, room, entrance, goals):
    """Why a rotten branch may not stand where it is: D69 (no one-way platform under its fall) and D26 (not the only way up).

    Mirrors FallingPlatform.branchProblem; change both together. The D26 part is a coarse reachability over top edges: every
    plain block is a step and no ceiling, wall or block stops a jump, so it can pass a room the hero cannot climb. It only
    catches a rotten branch that is the sole support in reach; a route test must prove the climb (D80).
    """
    fall, rise, gap, margin = (platform_constant(n) for n in
                               ('FALL_DISTANCE', 'BRANCH_JUMP_RISE', 'BRANCH_JUMP_GAP', 'BRANCH_SIDE_MARGIN'))
    x, y, w, _ = _rect(o)
    for c in collisions:
        if kind(c) != 'Platform' or not _inside_room(room, c):
            continue
        cx, cy, cw, _ = _rect(c)
        if 0 < cy - y <= fall and cx < x + w + margin and cx + cw > x - margin:
            return [f"falls past the one-way platform {describe(c)} (D69: no rotten branch above a sound one)"]
    supports = [(_num(c, 'x'), _num(c, 'x') + _num(c, 'width'), _num(c, 'y')) for c in collisions
                if kind(c) in ('', 'Platform') and _inside_room(room, c)]
    feet, left = entrance[1] + HERO_FRAME, entrance[0] + HERO_BODY[0]
    right = left + HERO_BODY[2]
    reached = {i for i, s in enumerate(supports) if abs(s[2] - feet) <= 1 and s[0] < right and s[1] > left}
    if not reached:
        return ["has no support under the room entrance to start the D26 check from"]
    todo = list(reached)
    while todo:
        a = supports[todo.pop()]
        for j, b in enumerate(supports):
            if j not in reached and b[2] >= a[2] - rise and max(0.0, b[0] - a[1], a[0] - b[1]) <= gap:
                reached.add(j); todo.append(j)
    for gx, gy, gw, gh in goals:
        if any(gy <= supports[i][2] <= gy + gh + 1 and supports[i][0] < gx + gw and supports[i][1] > gx for i in reached):
            return []
    return ["is the only way up: the room's goal cannot be reached with every rotten branch fallen (D26)"]


def check_branches(root, spawn, collisions):
    errors = []
    for c in collisions:
        if kind(c) == 'Platform' and prop(c, 'skin') not in PLATFORM_SKINS:
            errors.append(f"Platform {describe(c)}: unknown skin '{prop(c, 'skin')}' (expected branch or lodge)")
        elif kind(c) == 'Platform' and prop(c, 'skin') == 'lodge' and _num(c, 'width') != LODGE_TOP:
            errors.append(f"Platform {describe(c)}: a lodge is {LODGE_TOP} px wide")
        elif kind(c) == 'Platform' and prop(c, 'skin') == 'branch' and _num(c, 'width') != 32:
            errors.append(f"Platform {describe(c)}: a branch is one 32x16 segment")
    for o in spawn + collisions:
        if prop(o, 'mirror') == 'true' and kind(o) in ('Platform', 'FallingPlatform') and prop(o, 'skin') != 'branch':
            errors.append(f"{kind(o)} {describe(o)}: mirror applies to the branch skin only")
    for o in (o for o in spawn if kind(o) == 'FallingPlatform' and prop(o, 'skin') == 'branch'):
        room = thorn_room(root, o)
        places = standing_places(root, spawn, o)
        entrance = next(((b[0] - HERO_BODY[0], b[1] - HERO_BODY[1]) for name, b in places if name == 'entrance'), None)
        goals = [b for name, b in places if name == 'exit']
        if room is None or entrance is None:
            errors.append(f"FallingPlatform {describe(o)}: a rotten branch needs a room with an entrance"); continue
        errors.extend(f"FallingPlatform {describe(o)} {e}" for e in branch_problems(o, collisions, room, entrance, goals))
    return errors


# D122: a branch always grows from a trunk. Every object drawn as a branch or hanging from a bough lays its root over the bark
# of a trunk kind (a Decor kind drawn behind the play tiles: trunk, snag). The trunk frames are 28 px wide (sprite_layouts
# DECOR_SHEETS), centred on the object; their bark runs over frame columns 3 to 25 below the cap (rows 0 to 5), trunk.grid and
# snag.grid. Root edges, from each sprite's grid: (column of the root's outermost pixel, joint row, side the trunk is on).
TRUNK_FRAME_WIDTH, TRUNK_BARK_COLUMNS, TRUNK_CAP_ROWS = 28, (3, 25), 6
MIN_ROOT_OVERLAP = 3  # px of the root drawn over the bark, measured 3 to 9 on the shipped maps (2026-11-21)
DECOR_BEHIND_ARG = 5  # position of `behindTiles` in `new Kind(sheet, frames, brushes, still, hangs, behindTiles)`


def decor_trunk_kinds():
    """The kinds drawn behind the play tiles in Decor.KINDS (D122): the trunks a branch can grow from."""
    return _decor_kinds_with(DECOR_BEHIND_ARG)


def branch_root(o):
    """(root x, joint y, side of the trunk) of a branch object, or None for any other object. World Y grows downward."""
    x, y, t, mirror = _num(o, 'x'), _num(o, 'y'), kind(o), prop(o, 'mirror') == 'true'
    if t == 'FallingBranch':  # branch.grid: the root's collar at column 1, rows 2-12
        return x + 1, y + 7, 'left'
    if t == 'FallingStone' and prop(o, 'skin') == BOUGH:  # bough-joint.grid: the root's collar at column 0 (31 mirrored), rows 2-12
        return (x + 31, y + 7, 'right') if prop(o, TRUNK) == 'right' else (x, y + 7, 'left')
    if t == 'HangingHive':  # hive.grid: the bough's collar at column 0, rows 0-5
        return x, y + 2, 'left'
    if t in ('Platform', 'FallingPlatform') and prop(o, 'skin') == 'branch':  # perch.grid / rotten-perch.grid: column 0 (31 mirrored)
        return (x + 31, y + 6, 'right') if mirror else (x, y + 6, 'left')
    if t == 'Deadfall':  # deadfall-bough.grid: the collar at column 111 (0 for swing=right), rows 1-10
        return (x, y + 6, 'left') if prop(o, 'swing') == 'right' else (x + 111, y + 6, 'right')
    if t == 'Magpie':  # magpie-bough.grid (48x10, joint row 3): the bough starts 16 px before the bird's 32 px frame (left) or ends 16 px after it, its feet line is the frame's bottom, the top row one above
        return (x - 16, y + 26, 'left') if prop(o, 'trunk') == 'left' else (x + 47, y + 26, 'right')
    if t == 'Owl':  # owl-bough.grid (48x10, joint row 3): the bough starts 16 px before the bird's 32 px frame (left) or ends 16 px after it, its top row is the frame's bottom (y + 32) less the 1 px rise
        return (x - 16, y + 34, 'left') if prop(o, 'trunk') == 'left' else (x + 47, y + 34, 'right')
    return None


def check_branch_roots(path):
    """D122: every branch's root lies at least MIN_ROOT_OVERLAP px over a trunk's bark at its joint row."""
    root = ET.parse(path).getroot()
    apply_layer_offsets(root)
    groups = layers(root)
    spawn, collisions = groups.get('SpawnPoints', []), groups.get('Collisions', [])
    trunk_kinds = decor_trunk_kinds()
    barks = []
    for t in spawn:
        if kind(t) == 'Decor' and (prop(t, 'kind') or '').lower() in trunk_kinds:
            left = _num(t, 'x') + (_num(t, 'width') - TRUNK_FRAME_WIDTH) / 2
            barks.append((t, left + TRUNK_BARK_COLUMNS[0], left + TRUNK_BARK_COLUMNS[1], _num(t, 'y') + TRUNK_CAP_ROWS,
                          _num(t, 'y') + _num(t, 'height')))
    errors = []
    for o in spawn + collisions:
        at = branch_root(o)
        if at is None:
            continue
        rx, ry, side = at
        overlaps = [(rx - left + 1) if side == 'right' else (right - rx + 1) for _, left, right, top, bottom in barks
                    if top <= ry < bottom and (left < rx if side == 'left' else right > rx) and left <= rx <= right]
        best = max(overlaps, default=0)
        if best < MIN_ROOT_OVERLAP:
            errors.append(f"{path.name}: {kind(o)} {describe(o)}: its root (x {rx:g}, y {ry:g}) lies {best:g} px over a trunk's bark, "
                          f"needs {MIN_ROOT_OVERLAP} (D122: a branch always grows from a trunk; place a Decor trunk or snag on its {side})")
    return errors


# D167: every walkable passage is at least this high (px): the 28 px body with room to spare, for a 40 px figure (#702).
MIN_PASSAGE = 48.0


def passage_pieces(root):
    """Every box of a map that can be stood on or walked under, at each place it rests: (object, name, boxes, one_way, static).

    A mechanism rests at its start and at the ends of its travel (an escalator's two ends and its start, a belt's whole span at
    its height, a vertical lever wall lowered and raised, a ladder's top raised and dropped, a falling platform where it hangs);
    the places in between are transient and not judged, and neither is a place where the player stops a lift with its lever
    (the author's exception, D167). Quicksand is no support and no roof. A trap is not solid.
    """
    groups = layers(root)
    out = []
    for o in groups.get('Collisions', []):
        if kind(o) != 'QuickSand':
            way = kind(o) == 'Platform'
            out.append((o, kind(o) or 'solid', [_rect(o)], way, True))
    for o in groups.get('SpawnPoints', []):
        t, (x, y, w, h) = kind(o), _rect(o)
        if t == 'Escalator':
            back, forth = (max(0.0, _escalator_tiles(o, k)) * ESCALATOR_TILE for k in ('offNeg', 'offPos'))
            if prop(o, 'isVertical').lower() == 'true':
                boxes = [(x, y - back, w, h), (x, y, w, h), (x, y + forth, w, h)]
            else:
                boxes = [(x - back, y, w + back + forth, h)]
            out.append((o, t, boxes, True, False))
        elif t == 'FallingPlatform':
            out.append((o, t, [(x, y, w, h)], True, False))
        elif t == 'BossLift':  # the forest boss lifts it BOSS_LIFT_RISE px and lets it down (D174): both stops are surfaces
            out.append((o, t, [(x, y, w, h), (x, y - BOSS_LIFT_RISE, w, h)], True, False))
        elif t == 'Actionable' and prop(o, 'type') == 'Wall':
            raised = [(x, y - h, w, h)] if prop(o, 'movement') == 'vertical' else []
            out.append((o, 'lever wall', [(x, y, w, h)] + raised, False, False))
        elif t == 'Ladder':
            drop = max(0.0, _escalator_tiles(o, 'dropDistance'))
            out.append((o, 'ladder top', [(x, y, w, LADDER_TOP_HEIGHT)] + ([(x, y + drop, w, LADDER_TOP_HEIGHT)] if drop else []), True, False))
    return out


LADDER_TOP_HEIGHT = 16.0


def _escalator_tiles(o, key):
    raw = prop(o, key).strip()
    return float(raw) if NUMBER.fullmatch(raw) else 0.0


def _without(spans, left, right):
    out = []
    for a, b in spans:
        if right <= a or left >= b:
            out.append((a, b))
            continue
        if a < left:
            out.append((a, left))
        if right < b:
            out.append((right, b))
    return out


def _centre_in(rect, rx, ry, rw, rh):
    x, y, w, h = rect
    return rx <= x + w / 2 < rx + rw and ry <= y + h / 2 < ry + rh


def check_passages(path):
    """D167: no surface has a roof less than MIN_PASSAGE px above it, anywhere the two overlap.

    A surface is the top of a solid block, a one-way platform or a mechanism at rest; a roof is the underside of any of them,
    and the room's top edge. A box that rests on the surface under it (0 px: a step, a lift at the floor) leaves nothing to
    walk through; a span a static solid block fills is no passage. A passage is where the two overlap in x. Pieces are
    compared inside one room only, as the game loads them (RoomLayout.owner: the room holding the object's centre), so
    pieces of two rooms never meet.
    """
    root = ET.parse(path).getroot()
    apply_layer_offsets(root)
    rooms = [(r.get('name'), _rect(r)) for r in layers(root).get('Rooms', []) if kind(r) in ROOM_KINDS]
    if not rooms:
        size = [int(root.get(a, 0)) * int(root.get(b, 16)) for a, b in (('width', 'tilewidth'), ('height', 'tileheight'))]
        rooms = [('level', (0.0, 0.0, float(size[0]), float(size[1])))]
    pieces = passage_pieces(root)
    errors = []
    for name, (rx, ry, rw, rh) in rooms:
        inside = [p for p in pieces if _centre_in(_rect(p[0]), rx, ry, rw, rh)]
        ceiling = (None, 'room ceiling', [(rx, ry - 64, rw, 64)], False, True)
        walls = [box for p in inside if p[4] and not p[3] for box in p[2]]
        for floor in inside:
            for roof in inside + [ceiling]:
                if floor is roof:
                    continue
                for fx, fy, fw, _ in floor[2]:
                    for cx, cy, cw, ch in roof[2]:
                        gap = fy - (cy + ch)
                        if not (cy < fy and 0 < gap < MIN_PASSAGE):
                            continue
                        left, right = max(fx, cx), min(fx + fw, cx + cw)
                        if left >= right:
                            continue
                        open_spans = [(left, right)]
                        for wx, wy, ww, wh in walls:
                            if wy < fy and wy + wh > cy + ch and (wx, wy, ww, wh) not in (floor[2][0], roof[2][0]):
                                open_spans = _without(open_spans, wx, wx + ww)
                        for a, b in open_spans:
                            over = 'the room ceiling' if roof[0] is None else f'{roof[1]} {describe(roof[0])}'
                            message = (f"{path.name}: room {name}: a passage {gap:g} px high at x {a:g}-{b:g}, on {floor[1]} "
                                       f"{describe(floor[0])} (top y {fy:g}) under {over}: needs {MIN_PASSAGE:g} (D167)")
                            if message not in errors:
                                errors.append(message)
    return errors


# The decoy portal (D205, #854): mirrors RoomLayout (the markers and their names) and adds what only a map can show. The hero stands at DecoyStart on return
# and on Continue, so his body there is clear of the decoy by DECOY_START_CLEAR (or the decoy would send him back at once), and no lethal object stands within
# DECOY_LETHAL_CLEAR of him; the side room is no wider and no taller than its level's caves (D261, #981).
# Its ReturnPortal (#872), where the way back grows after 15 deaths in a row, lies inside it, clear of the room's start body by DECOY_START_CLEAR (a respawn must not
# send the hero back at once) and of every lethal object by DECOY_LETHAL_CLEAR.
DECOY_START_CLEAR, DECOY_LETHAL_CLEAR, SIDE_ROOM_WIDTH, DEN_PIT_WIDTH = 24.0, 96.0, 640.0, 48.0
SIDE_ROOM_WIDTHS = {'forest-2': 960.0, 'forest-3': 1280.0, 'forest-4': 1280.0, 'swamp-1': 960.0}   # D261, D355; every other map: one screen
SIDE_ROOM_HEIGHT = 368.0   # #981: one screen high; the upper limit, a shorter cave passes
SIDE_ROOM_HEIGHTS = {'forest-2': 544.0, 'forest-3': 736.0, 'forest-4': 736.0}   # #981: one and a half screens, then two (the 16 px grid); every other map: one screen
LETHAL_KINDS = frozenset(THORNS + EXPLOSIVES + FUNGI + (
    'Deadfall', 'RollingTrunk', 'DripStalactite', 'Puffball', 'ThornVine', 'Bramble', 'HangingHive', 'LegHold', 'LanceRoot', 'EmberFissure', 'FallingStone', 'FallingBranch',
    'RedMob', 'YellowMob', 'Bat', 'Beetle', 'FlyingBeetle', 'MosquitoSwarm', 'Spider', 'Snail', 'Hedgehog', 'Magpie', 'Owl', 'Crystal', 'Wolf', 'Boss', 'Frog', 'Leech'))


def _gap(a, b):
    """The distance between two (x, y, w, h) boxes: 0 when they touch or overlap."""
    dx = max(a[0] - (b[0] + b[2]), b[0] - (a[0] + a[2]), 0.0)
    dy = max(a[1] - (b[1] + b[3]), b[1] - (a[1] + a[3]), 0.0)
    return math.hypot(dx, dy)


def check_caves(groups):
    """Only a side room can be a cave (#873): the main route stays a forest."""
    return [f"{kind(m)} {describe(m)}: only a SideRoom takes the property 'cave'"
            for m in groups.get('Rooms', []) if kind(m) != 'SideRoom' and prop(m, 'cave') == 'true']


PIT_PROBE_Y, PIT_COLUMN = 312.0, 16.0


def check_pits(groups):
    """Every pit of a room kills (#975, PR 996 review). The game's strip lies 16 px under the room (RoomMap.deadline), so a pit, a column with no solid
    block (a one-way Platform is no floor) 8 px under the floor line (y 312), has no floor below the room's bottom edge: a hero standing on one
    is out of the picture and above the strip, and never dies. A hollow with its own floor inside the room is no pit."""
    solids = [box(o) for o in groups.get('Collisions', []) if kind(o) != 'Platform']
    errors = []
    for room in (m for m in groups.get('Rooms', []) if kind(m) in ('Room', 'SideRoom')):
        left, top, width, height = box(room)
        for column in range(int(width // PIT_COLUMN)):
            x = left + (column + 0.5) * PIT_COLUMN
            under = [s for s in solids if s[0] <= x < s[0] + s[2]]
            if any(s[1] <= top + PIT_PROBE_Y < s[1] + s[3] for s in under):
                continue
            floor = next((s for s in under if s[1] > top + height), None)
            if floor:
                errors.append(f"{kind(room)} {describe(room)}: the pit at x {x - PIT_COLUMN / 2:g} has a floor at y {floor[1]:g}, under the room's bottom edge "
                              f"({top + height:g}): a hero who falls in it never dies")
                break
    return errors


def _reach_rect(o, groups):
    """The rectangle a lethal object keeps clear: its own box, or for a rolling trunk its whole roll."""
    return tuple(trunk_sweep(o, groups.get('Collisions', []), groups.get('Rooms', []))) if kind(o) == 'RollingTrunk' else _rect(o)


DEN_STEP_UP, DEN_GAP, DEN_DRIFT = 64.0, 48.0, 64.0   # #995: what a jump may ask of a hero in a den (the hero rises 74 px and clears 114), the sideways drift of his fall


def den_surfaces(solids, platforms):
    """[(top y, left x, right x)] of every stretch of a den's floor, ledge and platform tops a hero can stand on: the top of a block less what another block that
    reaches into his height or covers it blocks. A one-way platform blocks nothing."""
    found = []
    for r in solids + platforms:
        x0, top, x1 = r[0], r[1], r[0] + r[2]
        free = [[x0, x1]]
        for b in solids:
            if b is r or not (b[1] < top and b[1] + b[3] > top - HERO_BODY[3]) and not (b[1] <= top < b[1] + b[3]):
                continue
            free = [piece for a in free for piece in (([a[0], min(a[1], b[0])], [max(a[0], b[0] + b[2]), a[1]]) if b[0] < a[1] and b[0] + b[2] > a[0] else (a,))]
        found += [(top, a, c) for a, c in free if c - a >= HERO_BODY[2]]
    merged = []
    for top, a, c in sorted(set(found)):
        if merged and merged[-1][0] == top and a <= merged[-1][2]:
            merged[-1] = (top, merged[-1][1], max(c, merged[-1][2]))
        else:
            merged.append((top, a, c))
    return merged


def den_landing_problems(groups, exit_):
    """#995: in a den no place the falling hero can land on is a pocket: from every stretch of floor, ledge or platform under or beside its shaft (the opening in the
    ceiling blocks, and DEN_DRIFT px each side of it for the way he falls) a chain of jumps (each at most DEN_STEP_UP px up across at most DEN_GAP px of gap, any drop)
    reaches the stretch the den's RoomExit stands on. A hero who comes to rest on the wrong side of a ledge too high to climb is held there until he dies (a playtest of
    2026-12-18, forest-teeth-den). `DenLandingReachTest` plays the same on the real maps."""
    collisions = groups.get('Collisions', [])
    solids = [_rect(o) for o in collisions if kind(o) not in ('Platform', 'QuickSand')]
    platforms = [_rect(o) for o in collisions if kind(o) == 'Platform']
    ceiling = sorted(r for r in solids if r[1] == 0)
    gaps = [(a[0] + a[2], b[0]) for a, b in zip(ceiling, ceiling[1:]) if b[0] > a[0] + a[2]]
    if len(gaps) != 1:
        return []   # the layout check reads the shaft; there is nothing to land through here
    left, right = gaps[0][0] - DEN_DRIFT, gaps[0][1] + DEN_DRIFT
    surfaces = den_surfaces(solids, platforms)
    ex, ey, ew, eh = _rect(exit_)
    goal = [i for i, (top, a, c) in enumerate(surfaces) if abs(top - (ey + eh)) < FLOOR_COVER_TOLERANCE and a < ex + ew and c > ex]
    if not goal:
        return ["its RoomExit stands on no floor or platform a hero can stand on"]

    def moves(i, j):
        (ta, a0, a1), (tb, b0, b1) = surfaces[i], surfaces[j]
        gap = max(b0 - a1, a0 - b1, 0.0)
        if gap > DEN_GAP or ta - tb > DEN_STEP_UP:
            return False
        low = min(ta, tb) - DEN_STEP_UP - HERO_BODY[3]
        span = (min(a1, b1), max(a0, b0)) if gap else None
        return not (span and any(r[0] < span[1] and r[0] + r[2] > span[0] and r[1] < min(ta, tb) and r[1] + r[3] > low and r[1] < min(ta, tb) - DEN_STEP_UP for r in solids))

    errors = []
    for i in (i for i, (top, a, c) in enumerate(surfaces) if a < right and c > left):
        seen, queue = {i}, [i]
        while queue:
            k = queue.pop()
            for j in range(len(surfaces)):
                if j not in seen and moves(k, j):
                    seen.add(j)
                    queue.append(j)
        if not seen & set(goal):
            top, a, c = surfaces[i]
            errors.append(f"a hero who lands on the stretch x {a:g}-{c:g} at y {top:g} cannot get out of it by jumps of {DEN_STEP_UP:g} px or less (a pocket: lower its walls or join it to the ledge)")
    return errors


def check_decoys(maps, width=SIDE_ROOM_WIDTH, height=SIDE_ROOM_HEIGHT):
    """Every SideRoom has a RoomStart, a RoomExit, one DecoyPortal, one DecoyStart and one ReturnPortal of its name; the decoy and its start lie in one long room.
    `maps` is the layers of every room's and every cave's map of the level: the decoy lies in one and the rest in another."""
    map_of = {id(m): groups for groups in maps for m in groups.get('Rooms', [])}
    markers = [m for groups in maps for m in groups.get('Rooms', [])]
    sides = [m for m in markers if kind(m) == 'SideRoom']
    decoy_markers = [m for m in markers if kind(m) in ('DecoyPortal', 'DecoyStart', 'ReturnPortal', 'DenPit', 'DenReturn')]
    if not sides and not decoy_markers:
        return []
    names = [m.get('name') for m in markers if kind(m) in ('Room', 'SideRoom')]
    errors = []
    side_names = {m.get('name') for m in sides}
    for d in decoy_markers:
        if d.get('name') not in side_names:
            errors.append(f"{kind(d)} {describe(d)} names no SideRoom")
    holders = {}
    for side in sides:
        name = side.get('name')
        where = f"SideRoom '{name}'"
        if not name or names.count(name) != 1:
            errors.append(f"{where}: needs a name no other room has")
            continue
        sx, sy, sw, sh = _rect(side)
        mine = {k: [m for m in markers if kind(m) == k and m.get('name') == name] for k in ('RoomStart', 'RoomExit', 'DecoyPortal', 'DecoyStart', 'ReturnPortal', 'DenPit', 'DenReturn')}
        den = bool(mine['DenPit'] or mine['DenReturn'])   # #995: a den's pit and its return point take the place of a decoy portal and its start
        if den:
            mine['DecoyPortal'], mine['DecoyStart'] = mine.pop('DenPit'), mine.pop('DenReturn')
        else:
            del mine['DenPit'], mine['DenReturn']
        for k, found in mine.items():
            if len(found) != 1:
                errors.append(f"{where}: expects exactly one {'DenPit' if den and k == 'DecoyPortal' else 'DenReturn' if den and k == 'DecoyStart' else k} of its name, found {len(found)}")
        if any(len(found) != 1 for found in mine.values()):
            continue
        if sw > width:
            errors.append(f"{where}: is {sw:g} px wide, its level's caves are {width:g} px at most (D261)")
        if sh > height:
            errors.append(f"{where}: is {sh:g} px high, its level's caves are {height:g} px high at most (#981)")
        start, exit_, decoy, decoy_start, back = (mine[k][0] for k in ('RoomStart', 'RoomExit', 'DecoyPortal', 'DecoyStart', 'ReturnPortal'))
        if not (sx <= _num(start, 'x') <= sx + sw and sy <= _num(start, 'y') <= sy + sh):
            errors.append(f"{where}: its RoomStart lies outside it")
        ex, ey, ew, eh = _rect(exit_)
        if ew <= 0 or eh <= 0 or not (sx <= ex and sy <= ey and ex + ew <= sx + sw and ey + eh <= sy + sh):
            errors.append(f"{where}: its RoomExit (the portal back) lies outside it or has no size")
        bx, by, bw, bh = _rect(back)
        if bw <= 0 or bh <= 0 or not (sx <= bx and sy <= by and bx + bw <= sx + sw and by + bh <= sy + sh):
            errors.append(f"{where}: its ReturnPortal (the way back after 15 deaths) lies outside it or has no size")
        else:
            hero = hero_body_at(_num(start, 'x'), _num(start, 'y'))
            if _gap(hero, (bx, by, bw, bh)) < DECOY_START_CLEAR:
                errors.append(f"{where}: its ReturnPortal stands {_gap(hero, (bx, by, bw, bh)):g} px from the hero's start, less than {DECOY_START_CLEAR:g}: it would send him back at once")
            inside = map_of[id(back)]
            for o in inside.get('SpawnPoints', []):
                if kind(o) in LETHAL_KINDS and _gap((bx, by, bw, bh), _reach_rect(o, inside)) < DECOY_LETHAL_CLEAR:
                    errors.append(f"{where}: {kind(o)} {describe(o)} lies within {DECOY_LETHAL_CLEAR:g} px of its ReturnPortal")
        dx, dy, dw, dh = _rect(decoy)
        outside = map_of[id(decoy)]
        if map_of[id(decoy_start)] is not outside or any(map_of[id(m)] is not map_of[id(side)] for m in (start, exit_, back)):
            errors.append(f"{where}: its markers lie in the wrong map: the DecoyPortal and DecoyStart in its room's, the others in its own")
            continue
        longs = [(m.get('name'), _rect(m)) for m in outside.get('Rooms', []) if kind(m) == 'Room']
        holder = next(((n, r) for n, r in longs if r[0] <= dx and r[1] <= dy and dx + dw <= r[0] + r[2] and dy + dh <= r[1] + r[3]), None)
        if dw <= 0 or dh <= 0 or holder is None:
            errors.append(f"{where}: its DecoyPortal must have a size and lie inside one long room")
            continue
        if holder[0] in holders:
            errors.append(f"{where}: room '{holder[0]}' already holds the decoy of '{holders[holder[0]]}'")
        holders[holder[0]] = name
        px, py = _num(decoy_start, 'x'), _num(decoy_start, 'y')
        if not (holder[1][0] <= px <= holder[1][0] + holder[1][2] and holder[1][1] <= py <= holder[1][1] + holder[1][3]):
            errors.append(f"{where}: its DecoyStart lies outside the long room '{holder[0]}' of its decoy")
            continue
        body = hero_body_at(px, py)
        if den:
            if dw != DEN_PIT_WIDTH or dy + dh != holder[1][1] + holder[1][3]:
                errors.append(f"{where}: its DenPit must be {DEN_PIT_WIDTH:g} px wide and run down to the room's lower edge")
            if body[0] < dx + dw:
                errors.append(f"{where}: its DenReturn must lie on the far side of its pit, the hero's body clear of it")
            landing = hero_body_at(_num(start, 'x'), _num(start, 'y'))
            errors += [f"{where}: {problem}" for problem in den_landing_problems(map_of[id(side)], exit_)]
            for o in map_of[id(start)].get('SpawnPoints', []):
                if kind(o) in LETHAL_KINDS and _gap(landing, _reach_rect(o, map_of[id(start)])) < DECOY_LETHAL_CLEAR:
                    errors.append(f"{where}: {kind(o)} {describe(o)} lies within {DECOY_LETHAL_CLEAR:g} px of the landing (its RoomStart)")
        elif _gap(body, _rect(decoy)) < DECOY_START_CLEAR:
            errors.append(f"{where}: the hero at its DecoyStart stands {_gap(body, _rect(decoy)):g} px from the decoy, less than {DECOY_START_CLEAR:g}: it would send him back at once")
        for o in outside.get('SpawnPoints', []):
            if kind(o) in LETHAL_KINDS and _gap(body, _reach_rect(o, outside)) < DECOY_LETHAL_CLEAR:
                errors.append(f"{where}: {kind(o)} {describe(o)} lies within {DECOY_LETHAL_CLEAR:g} px of its DecoyStart (the hero lands there on return and on Continue)")
    return errors


def standing_problem(body, room, solids, floors, doors):
    """Why the hero cannot stand with that body (x, y, w, h), or None (StandingPlacesTest.Ground.problem)."""
    if not _inside(body, room):
        return 'leaves the room'
    solid = next((o for o in solids if _overlap(body, _rect(o))), None)
    if solid is not None:
        return f'stands in the solid {describe(solid)}'
    if not any(abs(_num(o, 'y') - (body[1] + body[3])) < FLOOR_COVER_TOLERANCE and _x_overlap(_rect(o), body) for o in floors):
        return 'has no floor under its feet'
    door = next((o for o in doors if _overlap(body, _rect(o))), None)
    return None if door is None else f'stands in the {kind(door)} {describe(door)}: he would leave at once'


def check_standing_places(groups):
    """#1010: where the game puts the hero (RoomStart, DecoyStart) his body lies in the room, in no solid and no door, with his feet on the top of a block or a
    one-way platform; in a door (RoomExit, ReturnPortal) he can stand on some floor. A lift or a falling platform is no floor here: on a return the room is as he
    left it, the lift moved, the platform gone. Mirrors StandingPlacesTest."""
    markers = groups.get('Rooms', [])
    owner = next((m for m in markers if kind(m) in ROOM_KINDS), None)
    if owner is None:
        return []   # its own error
    room, where = _rect(owner), f"room '{owner.get('name')}'"

    def mine(group):
        return [o for o in groups.get(group, []) for x, y, w, h in [_rect(o)]
                if room[0] <= x + w / 2 < room[0] + room[2] and room[1] <= y + h / 2 < room[1] + room[3]]

    here = mine('Rooms')
    errors = [f"{kind(m)} {describe(m)} lies in no room (#1010)" for m in markers if m not in here]
    floors = [o for o in mine('Collisions') if kind(o) != 'QuickSand']
    solids = [o for o in floors if kind(o) != 'Platform'] + [o for o in mine('SpawnPoints') if kind(o) == 'Actionable' and prop(o, 'type') == 'Wall']
    doors = [o for o in here if kind(o) in ('RoomExit', 'ReturnPortal')]
    for start in (o for o in here if kind(o) in ('RoomStart', 'DecoyStart', 'DenReturn')):
        problem = standing_problem(hero_body_at(_num(start, 'x'), _num(start, 'y')), room, solids, floors, doors + [o for o in here if kind(o) in ('DecoyPortal', 'DenPit')])
        if problem:
            errors.append(f"{where}: the hero at {kind(start)} {describe(start)} (x {_num(start, 'x'):g}, y {_num(start, 'y'):g}) {problem} (#1010)")
    for door in doors:
        x, _, w, _ = _rect(door)
        bodies = ((x - HERO_BODY[2] + step, _num(f, 'y') - HERO_BODY[3], HERO_BODY[2], HERO_BODY[3])
                  for f in floors for step in range(1, int(w + HERO_BODY[2])))
        if not _inside(_rect(door), room) or not any(_overlap(b, _rect(door)) and standing_problem(b, room, solids, floors, ()) is None for b in bodies):
            errors.append(f"{where}: no floor lets the hero stand in {kind(door)} {describe(door)} (#1010)")
    return errors


# SpawnPoints objects a room must not hold, and what does their work (the game refuses them too, RoomChecks).
NOT_IN_A_ROOM = {'Checkpoint': "the RoomExit of the list's last room ends the level", 'Deadline': 'the game kills 16 px under every room'}


def check_level(name, tiles=tmx.TILES):
    """What a level must hold as a whole, and no single map shows: the decoys and their caves, how many look-alikes and flowers there are, and
    their order."""
    maps = []
    for path in tmx.level_maps(name, tiles):
        root = ET.parse(path).getroot()
        apply_layer_offsets(root)
        maps.append(layers(root))
    return [f"{name}.level: {e}" for e in level_problems(name, maps)]


def level_problems(name, maps):
    """`check_level` on the layers of the level's maps in play order; a cave may be passed by, so it is read after the rooms."""
    caves = [m for m in maps if any(kind(r) == 'SideRoom' for r in m.get('Rooms', []))]
    maps = [m for m in maps if m not in caves] + caves
    return check_decoys(maps, SIDE_ROOM_WIDTHS.get(name, SIDE_ROOM_WIDTH), SIDE_ROOM_HEIGHTS.get(name, SIDE_ROOM_HEIGHT)) + flower_order_problems(maps) + still_count_problems(maps)


def layout_errors():
    """What the levels' files get wrong together: a missing or unnamed room map, a room name used twice."""
    try:
        tmx.check_layout()
    except tmx.LayoutError as e:
        return [str(e)]
    return []


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('maps', nargs='*', type=Path, help='maps to check (default: every shipped map)')
    args = parser.parse_args(argv)
    errors = [] if args.maps else layout_errors()
    errors += [e for name in ([] if args.maps or errors else tmx.level_names()) for e in check_level(name)]
    errors += [e for m in (args.maps or tmx.map_files()) for e in check_map(m) + check_branch_roots(m) + check_passages(m) + check_platform_travel(m)]
    for e in errors:
        print(e, file=sys.stderr)
    return 1 if errors else 0


if __name__ == '__main__':
    sys.exit(main())
