#!/usr/bin/env python3
"""The map of Kimeria in the book (D318): the authored pictures and the hand-typed road -> the pictures and the table the game reads.

    python3 tools/world_map.py      writes assets/images/ui/map/ (map-spread.png, map-marks.png, map-edgard.png,
                               one map-<name>.png a boss, map-road.txt)

This module only crops, keys, scales, places and multiplies authored pictures: it paints nothing (D21).
- map-spread.png: the middle band of art/ui/map/map-master.png, scaled to the two leaves at 2x and multiplied over the book's own
  leaves (art of the intro book), so white stays the page as it is and the leaf's edges and fold run through the painting.
- map-marks.png and map-edgard.png: the drawings of art/ui/map/marks-master.png, ribbon-master.png (the title's ribbon, the last
  cell of the marks) and edgard-figure-master.png, cut to their drawn part and fitted into their cells at 3x, with soft alpha.
- map-<name>.png: the paper figure of a land's boss (D319), art/ui/map/<name>-figure-master.png placed the same way; route.txt's
  `boss <stop> <name> x y` types the level it is put down at and where its feet stand.
- map-road.txt: the stops, the dots of every leg (spaced evenly along a smooth curve through the typed points), the places of the
  names, of the arms and of the ribbon under the title, the bosses' figures and the cells of map-marks.png.
"""
from pathlib import Path
import math
import sys

from PIL import Image, ImageChops

from sprite_layouts import (MAP_BOSS_IMAGE_SIZE, MAP_DOT_STEP, MAP_DOT_CLEAR, MAP_EDGARD_IMAGE_SIZE, MAP_MARK_CELLS, MAP_MARK_GAP, MAP_MARK_SCALE,
                            MAP_MARKS_IMAGE_SIZE, MAP_RIBBON_CLEAR_CENTRE, MAP_SPREAD_AT, MAP_SPREAD_IMAGE_SIZE, MAP_SPREAD_SCALE,
                            MAP_TITLE_MIDDLE)

ROOT = Path(__file__).resolve().parents[1]
SOURCES = ROOT / 'art/ui/map'
TARGETS = ROOT / 'assets/images/ui/map'
BOOK = ROOT / 'assets/images/ui/intro-book.png'
PAINTING, MARKS, FIGURE = SOURCES / 'map-master.png', SOURCES / 'marks-master.png', SOURCES / 'edgard-figure-master.png'
RIBBON = SOURCES / 'ribbon-master.png'
RIBBON_CELL = 'ribbon'
ROUTE = SOURCES / 'route.txt'
SPREAD_TARGET, MARKS_TARGET, FIGURE_TARGET, ROAD_TARGET = (TARGETS / name for name in
                                                          ('map-spread.png', 'map-marks.png', 'map-edgard.png', 'map-road.txt'))
MARKS_COLUMNS = 3
MARKS_ROWS = 2
CURVE_STEPS = 40  # points sampled on each piece of the curve before the dots are spaced along it
KEY_ALPHA = 240  # alpha under this is the generator's haze round a drawing, not the drawing: it is keyed out
WHITE_FLOOR = 244  # a master without transparency is keyed on its white ground: every channel over this is clear
# The Catmull-Rom curve: the weights of its four neighbouring points at t^0, t^1, t^2 and t^3, all of them halved.
CURVE_WEIGHTS = ((0, 2, 0, 0), (-1, 0, 1, 0), (2, -5, 4, -1), (-1, 3, -3, 1))
CURVE_SCALE = 0.5
CURVE_POINTS = len(CURVE_WEIGHTS)
XY = (0, 1)
OPAQUE = 255
MIDDLE = 0.5
HALVES = 2
TO_WORD = 2  # words of a leg line: 'leg', from, to:, then its points
LEG_POINTS = 3
X_WORD = 2  # words of a stop or name line: its kind, its name, x, y
Y_WORD = 3
BOSS_X_WORD = 3  # words of a boss line: 'boss', its stop, its name, x, y
BOSS_Y_WORD = 4


def spread():
    """The painted spread as it lies on the book's leaves, opaque RGB."""
    painting = Image.open(PAINTING).convert('RGB')
    width, height = painting.size
    band = round(width * MAP_SPREAD_IMAGE_SIZE[1] / MAP_SPREAD_IMAGE_SIZE[0])
    top = (height - band) // HALVES
    painting = painting.crop((0, top, width, top + band)).resize(MAP_SPREAD_IMAGE_SIZE, Image.Resampling.LANCZOS)
    x, y = MAP_SPREAD_AT
    w, h = MAP_SPREAD_IMAGE_SIZE[0] // MAP_SPREAD_SCALE, MAP_SPREAD_IMAGE_SIZE[1] // MAP_SPREAD_SCALE
    leaves = Image.open(BOOK).convert('RGB').crop((x, y, x + w, y + h)).resize(MAP_SPREAD_IMAGE_SIZE, Image.Resampling.NEAREST)
    return ImageChops.multiply(leaves, painting)


def keyed(path):
    """A master as RGBA. One that came without transparency has its white ground keyed out."""
    image = Image.open(path).convert('RGBA')
    if image.getchannel('A').getextrema()[0] == 0:
        return image
    red, green, blue = image.convert('RGB').split()
    darkest = ImageChops.darker(ImageChops.darker(red, green), blue)
    image.putalpha(darkest.point(lambda value: 0 if value >= WHITE_FLOOR else OPAQUE))
    return image


def drawn(image, what):
    """The drawn part of a keyed picture, its haze cleared and the rest as it was."""
    alpha = image.getchannel('A').point(lambda value: 0 if value < KEY_ALPHA else value)
    box = alpha.getbbox()
    if box is None:
        raise ValueError(f'{what}: nothing is drawn')
    image = image.copy()
    image.putalpha(alpha)
    return image.crop(box)


def fitted(image, size):
    """The picture scaled into ``size`` with its proportions kept, standing on the bottom edge, centred; premultiplied while scaling."""
    ratio = min(size[0] / image.width, size[1] / image.height)
    small = (max(1, round(image.width * ratio)), max(1, round(image.height * ratio)))
    scaled = image.convert('RGBa').resize(small, Image.Resampling.LANCZOS).convert('RGBA')
    cell = Image.new('RGBA', size, (0, 0, 0, 0))
    cell.paste(scaled, ((size[0] - small[0]) // HALVES, size[1] - small[1]))
    return cell


def mark_cells():
    """Name, left edge and size of every cell of map-marks.png."""
    left = 0
    for name, (width, height) in MAP_MARK_CELLS:
        size = (width * MAP_MARK_SCALE, height * MAP_MARK_SCALE)
        yield name, left, size
        left += size[0] + MAP_MARK_GAP


def marks():
    sheet = keyed(MARKS)
    cell_w, cell_h = sheet.width // MARKS_COLUMNS, sheet.height // MARKS_ROWS
    out = Image.new('RGBA', MAP_MARKS_IMAGE_SIZE, (0, 0, 0, 0))
    for index, (name, left, size) in enumerate(mark_cells()):
        column, row = index % MARKS_COLUMNS, index // MARKS_COLUMNS
        if name == RIBBON_CELL:
            piece = keyed(RIBBON)
        else:
            piece = sheet.crop((column * cell_w, row * cell_h, (column + 1) * cell_w, (row + 1) * cell_h))
        out.paste(fitted(drawn(piece, name), size), (left, 0))
    return out


def figure():
    return fitted(drawn(keyed(FIGURE), 'edgard'), MAP_EDGARD_IMAGE_SIZE)


def boss_master(name):
    return SOURCES / f'{name}-figure-master.png'


def boss_target(name):
    return TARGETS / f'map-{name}.png'


def boss(name):
    return fitted(drawn(keyed(boss_master(name)), name), MAP_BOSS_IMAGE_SIZE)


def parse_route(text):
    stops, legs, names, title, arms, bosses = [], [], [], None, None, []
    for line in text.splitlines():
        words = line.split()
        if not words or words[0].startswith('#'):
            continue
        if words[0] == 'stop':
            stops.append((words[1], int(words[X_WORD]), int(words[Y_WORD])))
        elif words[0] == 'leg':
            legs.append((words[1], words[TO_WORD].rstrip(':'), [tuple(map(int, point.split(','))) for point in words[LEG_POINTS:]]))
        elif words[0] == 'name':
            names.append((words[1], int(words[X_WORD]), int(words[Y_WORD])))
        elif words[0] == 'boss':
            bosses.append((words[1], words[TO_WORD], int(words[BOSS_X_WORD]), int(words[BOSS_Y_WORD])))
        elif words[0] == 'title':
            title = (int(words[1]), int(words[TO_WORD]))
        elif words[0] == 'arms':
            arms = (int(words[1]), int(words[TO_WORD]))
        else:
            raise ValueError(f'route.txt: unknown line {line!r}')
    if [(a, b) for a, b, _ in legs] != [(stops[i][0], stops[i + 1][0]) for i in range(len(stops) - 1)]:
        raise ValueError('route.txt: the legs must join the stops in their order')
    if title is None or arms is None:
        raise ValueError('route.txt: the title and the arms need a place')
    if any(stop not in [s for s, _, _ in stops] for stop, _, _, _ in bosses):
        raise ValueError('route.txt: a boss stands at a stop of the road')
    return stops, legs, names, title, arms, bosses


def curve(points):
    """A Catmull-Rom curve through ``points`` as many short straight pieces."""
    pts = [points[0], *points, points[-1]]
    out = []
    for first in range(len(pts) - CURVE_POINTS + 1):
        near = pts[first:first + CURVE_POINTS]
        for s in range(CURVE_STEPS):
            t = s / CURVE_STEPS
            out.append(tuple(CURVE_SCALE * sum(t ** power * sum(f * p[k] for f, p in zip(weights, near))
                                               for power, weights in enumerate(CURVE_WEIGHTS)) for k in XY))
    out.append(points[-1])
    return out


def dots(path):
    """Points MAP_DOT_STEP apart along ``path``, spread evenly between the clearings round its two stops."""
    lengths = [0.0]
    for start, end in zip(path, path[1:]):
        lengths.append(lengths[-1] + math.dist(start, end))
    span = lengths[-1] - HALVES * MAP_DOT_CLEAR
    count = max(1, round(span / MAP_DOT_STEP) + 1)
    out, at = [], 0
    for i in range(count):
        want = MAP_DOT_CLEAR + (span * i / (count - 1) if count > 1 else span * MIDDLE)
        while lengths[at + 1] < want:
            at += 1
        t = (want - lengths[at]) / (lengths[at + 1] - lengths[at])
        out.append(tuple(round(path[at][k] + (path[at + 1][k] - path[at][k]) * t) for k in XY))
    return out


def road(text):
    """The table the game reads, one record a line."""
    stops, legs, names, title, arms, bosses = parse_route(text)
    at = {name: (x, y) for name, x, y in stops}
    lines = ['# Generated by tools/world_map.py from art/ui/map/route.txt; do not edit. Screen px of 640x360, Y down.']
    lines += [f'stop {x} {y}' for _, x, y in stops]
    for a, b, between in legs:
        lines.append('leg ' + ' '.join(f'{x} {y}' for x, y in dots(curve([at[a], *between, at[b]]))))
    lines += [f'name {key} {cx} {top}' for key, cx, top in names]
    order = [name for name, _, _ in stops]
    lines += [f'boss {order.index(stop)} {name} {x} {y}' for stop, name, x, y in bosses]
    lines += [f'title {title[0]} {title[1]}', f'arms {arms[0]} {arms[1]}']
    ribbon = (title[0] - MAP_RIBBON_CLEAR_CENTRE[0], title[1] + MAP_TITLE_MIDDLE - MAP_RIBBON_CLEAR_CENTRE[1])
    lines.append(f'ribbon {ribbon[0]} {ribbon[1]}')
    lines += [f'mark {name} {left} {size[0]} {size[1]}' for name, left, size in mark_cells()]
    return '\n'.join(lines) + '\n'


def export():
    TARGETS.mkdir(parents=True, exist_ok=True)
    spread().save(SPREAD_TARGET, optimize=True)
    route = ROUTE.read_text(encoding='utf-8')
    ROAD_TARGET.write_text(road(route), encoding='utf-8')
    written, waiting = [SPREAD_TARGET, ROAD_TARGET], []
    pictures = [((MARKS, RIBBON), MARKS_TARGET, marks), ((FIGURE,), FIGURE_TARGET, figure)]
    pictures += [((boss_master(name),), boss_target(name), lambda name=name: boss(name)) for _, name, _, _ in parse_route(route)[-1]]
    for sources, target, build in pictures:
        absent = [source for source in sources if not source.is_file()]
        if absent:
            waiting += absent
        else:
            build().save(target, optimize=True)
            written.append(target)
    for target in written:
        print(target.relative_to(ROOT))
    for source in waiting:
        print(f'missing master: {source.relative_to(ROOT)}', file=sys.stderr)
    return 1 if waiting else 0


if __name__ == '__main__':
    sys.exit(export())
