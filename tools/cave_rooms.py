#!/usr/bin/env python3
"""Where the rock of a cave side room goes (#873): the `cave` and `cave-rock` tile layers of a forest map.

A room is a cave when its `SideRoom` object carries the bool property `cave`. The pieces are typed in
art/parallax/forest/cave.grid; this module only decides their places and copies tile ids, and tools/parallax_game.py writes the
two layers into the maps (docs/ART_DIRECTION.md, "Cave side rooms").

`cave` is the back wall: opaque, over the room's columns and one more on each side (the screen shake), three value tiers from the
floor up. `cave-rock` is the fourth side: the roof mass and its horns, the buttress down each side wall and the stalagmite mounds.
Nothing is solid, and the roof and the sides stay out of reach by a rule read from the map: at every x their lower edge is at
least HEADROOM px above the hero's head at the top of a jump from any surface within STEP_OUT px, and FLIER_CLEAR px above the top
of any flier's route there, sloping away from such a spot at SLOPE px per px. The mounds stand on the floor in the back plane, the
hero walks in front of them.
"""
import xml.etree.ElementTree as ET

TILE = 16
PROPERTY = 'cave'          # the SideRoom property, and the property of the two layers
ROWS_ABOVE = 1             # layer rows over the room's top: the camera's top moves 0 to 8 px, plus the shake
BLEED = 1                  # back-wall columns past each side of the room: the shake
BODY = 28                  # the hero's body (D166)
APEX = 77                  # how high a jump rises (JumpFrameRateTest: 76.97 px)
HEADROOM = 12              # rock over the hero's highest head
STEP_OUT = 28              # a surface's reach, grown on each side
FLIER_CLEAR = 24           # rock over a flier's route
SLOPE = 1.1                # px of height the rock may regain per px away from what binds it
DEEPEST = 104              # the roof's lowest edge where nothing binds it (a buttress runs lower, to its `sides` depth)
FLIERS = frozenset(('Bat', 'FlyingBeetle', 'MosquitoSwarm'))
CARRIERS = frozenset(('Escalator', 'FallingPlatform', 'BossLift'))   # surfaces that move: the rule does not read their travel, so no cave takes one yet
LINTEL_PX = 11             # the opaque depth of the `lintel` piece
SIDE_PX, SIDE_POWER = 78, 1.2   # a buttress is SIDE_PX thick at the top and thins to nothing at its room's `sides` depth
RAMPS = (('high-mid', 5), ('mid-low', 13))               # the back wall's dithered ramps: (name, first room tile row)
RAMP_ROWS = 3
RAMP_FACES = (('face-a', 2), ('face-b', 3))   # facets that cross a ramp: (piece, columns), all RAMP_ROWS tall
TIERS = (('high', 0, 5), ('mid', 8, 13), ('low', 16, None))   # (tier, first room tile row, the row after its last): between, a ramp
FACES = (('face-a', 2, 2), ('face-b', 3, 2), ('face-c', 2, 1), ('face-d', 1, 2))
PLAINS = ('plain-a', 'plain-a', 'plain-a', 'plain-b', 'plain-b', 'crack')
FACE_ONE_IN = 2            # one free cell in this many starts a facet
HORNS = {'horn-s': (1, 1), 'horn-m': (1, 2), 'horn-l': (2, 3)}   # tiles
SMALLER = {'horn-l': 'horn-m', 'horn-m': 'horn-s', 'horn-s': None}
MOUNDS = {'mound-s': (1, 2), 'mound-m': (2, 4), 'mound-l': (3, 5)}
# What is typed for each cave room, in room tile columns: the roof's thickness in tiles per column (before the rule cuts it), the
# horns under it, the mounds on the floor, and the depth in px at which the left and right buttress end.
ROOMS = {
    'forest-copse-den': {
        'roof': (3, 3, 3, 3, 3, 2, 2, 3, 3, 3, 2, 2, 2, 3, 3, 2, 2, 3, 3, 3, 2, 2, 2, 3, 3, 3, 2, 2, 3, 3, 3, 2, 2, 3, 3, 2, 3, 3, 3, 3),
        'horns': ((6, 'horn-l'), (11, 'horn-s'), (15, 'horn-m'), (17, 'horn-s'), (21, 'horn-l'), (26, 'horn-m'), (31, 'horn-l'), (35, 'horn-s')),
        'mounds': (('mound-l', 6), ('mound-m', 14), ('mound-m', 24), ('mound-l', 31), ('mound-s', 36)),
        'sides': (150, 150),
    },
    'forest-fork-den': {
        'roof': (3, 3, 3, 3, 2, 2, 3, 3, 3, 2, 2, 3, 3, 3, 2, 2, 3, 3, 3, 2, 2, 3, 3, 2, 2, 2, 2, 2, 2, 2, 2, 2, 3, 3, 3, 2, 2, 3, 3, 3),
        'horns': ((4, 'horn-l'), (9, 'horn-m'), (13, 'horn-s'), (17, 'horn-l'), (21, 'horn-s'), (35, 'horn-m'), (37, 'horn-s')),
        'mounds': (('mound-m', 3), ('mound-l', 11), ('mound-m', 20), ('mound-s', 27), ('mound-m', 36)),
        'sides': (150, 62),   # the fork's last platform stands 32 px off the right wall
    },
}


def _props(obj):
    return {p.get('name'): p.get('value') for p in obj.findall('properties/property')}


def caves(text):
    """[(name, x, y, width, height)] of every cave side room of the map, in px."""
    found = []
    for obj in ET.fromstring(text).iter('object'):
        if obj.get('type') == 'SideRoom' and _props(obj).get(PROPERTY) == 'true':
            found.append((obj.get('name'),) + tuple(int(float(obj.get(k))) for k in ('x', 'y', 'width', 'height')))
    return found


def columns(text):
    """The play-layer columns of every cave room."""
    return frozenset(c for _, x, _, width, _ in caves(text) for c in range(x // TILE, (x + width) // TILE))


def reach(text, room):
    """[limit] per room px column: how low the rock may come there (room y). The floor is a surface, so every column has one."""
    _, room_x, room_y, width, _ = room
    bounds = []   # (x0, x1, lowest the rock may be), room px
    for group in ET.fromstring(text).findall('objectgroup'):
        if group.get('name', '').startswith('foreground'):
            continue
        ox, oy = float(group.get('offsetx', 0)), float(group.get('offsety', 0))
        for obj in group.findall('object'):
            x, y = float(obj.get('x', 0)) + ox - room_x, float(obj.get('y', 0)) + oy - room_y
            w, h = float(obj.get('width', 0)), float(obj.get('height', 0))
            kind = obj.get('type')
            if group.get('name') == 'Collisions':
                if kind != 'Wall' and 0 <= x < width:   # a floor or a platform: the hero jumps off its top
                    bounds.append((x - STEP_OUT, x + w + STEP_OUT, y - BODY - APEX - HEADROOM))
            elif kind in CARRIERS and 0 <= x < width:
                raise ValueError(f'cave room {room[0]}: a {kind} moves the hero, and the reach rule does not read its travel yet')
            elif kind in FLIERS and 0 <= x < width:
                props = _props(obj)
                back, ahead = float(props.get('offNeg', 0)) * TILE, float(props.get('offPos', 0)) * TILE
                if props.get('isVertical') == 'true':
                    bounds.append((x, x + w, y - back - FLIER_CLEAR))
                else:
                    bounds.append((x - back, x + w + ahead, y - FLIER_CLEAR))
    return [min(low + SLOPE * max(x0 - px, 0, px - x1) for x0, x1, low in bounds) for px in range(width)]


def _rock_cells(room, limits):
    """(cells, horns): the (row, column) room tiles the roof and the buttresses fill, and [(piece, column, row)] of the horns."""
    name, _, _, width, _ = room
    spec, count = ROOMS[name], width // TILE
    cap = [min(limits[c * TILE:(c + 1) * TILE]) for c in range(count)]
    roof = [min(cap[c], DEEPEST) for c in range(count)]
    depth = [min(spec['roof'][c], max(int(roof[c] // TILE), 0)) for c in range(count)]
    cells = {(r, c) for c in range(count) for r in range(-ROWS_ABOVE, depth[c])}
    for left, ends in zip((True, False), spec['sides']):
        for r in range(0, ends // TILE + 1):
            middle = r * TILE + TILE / 2
            if middle >= ends:
                break
            thick = round(SIDE_PX * (1 - middle / ends) ** SIDE_POWER / TILE)
            for k in range(1, thick + 1):
                c = k if left else count - 1 - k   # column 0 and count-1 are the game's own rock walls
                if (r + 1) * TILE <= cap[c]:
                    cells.add((r, c))
        cells |= {(r, 0 if left else count - 1) for r in range(-ROWS_ABOVE, 1)}
    horns, taken = [], set()
    for col, piece in spec['horns']:
        while piece:
            w, h = HORNS[piece]
            span = range(col, col + w)
            top = depth[col]
            if col + w <= count and all(depth[c] == top and (top + h) * TILE <= roof[c] for c in span) \
                    and not any((r, c) in cells or (r, c) in taken for c in span for r in range(top, top + h)):
                horns.append((piece, col, top))
                taken |= {(r, c) for c in span for r in range(top, top + h)}
                break
            piece = SMALLER[piece]
    return cells, horns


def _back_wall(layer, first_col, count, room_rows, variant):
    for tier, top, bottom in TIERS:
        rows = range(-ROWS_ABOVE if top == 0 else top, room_rows if bottom is None else bottom)
        free = {(r, c) for r in rows for c in range(first_col - BLEED, first_col + count + BLEED)}
        for r, c in sorted(free):
            if (r, c) not in free:
                continue
            if variant(r, c, FACE_ONE_IN) == 0:
                face, w, h = FACES[variant(r + 7, c + 3, len(FACES))]   # offset, so the shape does not follow from the choice above
                spot = {(r + j, c + i) for j in range(h) for i in range(w)}
                if spot <= free:
                    layer.stamp(f'{tier}-{face}', c, r + ROWS_ABOVE)
                    free -= spot
                    continue
            layer.stamp(f'{tier}-{PLAINS[variant(r, c, len(PLAINS))]}', c, r + ROWS_ABOVE)
            free.discard((r, c))
    for ramp, row in RAMPS:
        c, end = first_col - BLEED, first_col + count + BLEED
        while c < end:
            face, wide = RAMP_FACES[variant(row, c, len(RAMP_FACES))]
            if variant(row + 5, c, FACE_ONE_IN) == 0 and c + wide <= end:
                layer.stamp(f'ramp-{ramp}-{face}', c, row + ROWS_ABOVE)
                c += wide
                continue
            for k in range(RAMP_ROWS):
                layer.stamp(f'ramp-{ramp}-{k + 1}', c, row + k + ROWS_ABOVE)
            c += 1


def floor_row(text, room):
    """The room tile row whose top the hero walks on: the top of the room's lowest solid block."""
    _, room_x, room_y, width, _ = room
    tops = [float(o.get('y')) - room_y for group in ET.fromstring(text).findall('objectgroup') if group.get('name') == 'Collisions'
            for o in group.findall('object') if o.get('type') is None and room_x <= float(o.get('x')) < room_x + width]
    return int(max(tops)) // TILE


def floors(text):
    """{play-layer column: the floor row of its cave}."""
    return {c: floor_row(text, room) for room in caves(text)
            for c in range(room[1] // TILE, (room[1] + room[3]) // TILE)}


def _rock(layer, first_col, room, limits, floor, variant):
    count = room[3] // TILE
    cells, horns = _rock_cells(room, limits)
    hung = {(row - 1, col + i) for piece, col, row in horns for i in range(HORNS[piece][0])}
    for r, c in sorted(cells):
        under = (r + 1, c) not in cells and (r, c) not in hung
        left = c > 0 and (r, c - 1) not in cells
        right = c < count - 1 and (r, c + 1) not in cells
        if under:
            piece = ('mass-under-both' if left and right else 'mass-under-left' if left else 'mass-under-right' if right
                     else ('mass-under-a', 'mass-under-b')[variant(r, c, 2)])
        else:
            piece = 'mass-left' if left else 'mass-right' if right else ('mass-a', 'mass-b')[variant(r, c, 2)]
        layer.stamp(piece, first_col + c, r + ROWS_ABOVE)
    for c in range(count):   # over a high ledge the roof thins to a lintel along the top edge, never to nothing
        if (0, c) not in cells and min(limits[c * TILE:(c + 1) * TILE]) >= LINTEL_PX:
            layer.stamp('lintel', first_col + c, ROWS_ABOVE)
    for piece, col, row in horns:
        layer.stamp(piece, first_col + col, row + ROWS_ABOVE)
    for piece, col in ROOMS[room[0]]['mounds']:
        layer.stamp(piece, first_col + col, floor - MOUNDS[piece][1] + ROWS_ABOVE)


def layers(text, new_layer, variant):
    """(wall, rock): the two grids of a map with caves, or None. `new_layer(rows)` gives an empty map-wide stamp grid of that many
    rows, `variant(r, c, n)` the installer's cell hash."""
    rooms = caves(text)
    if not rooms:
        return None
    room_rows = rooms[0][4] // TILE
    wall, rock = new_layer(room_rows + ROWS_ABOVE), new_layer(room_rows + ROWS_ABOVE)
    for room in rooms:
        name, x, y, width, height = room
        if name not in ROOMS:
            raise ValueError(f'cave room {name}: type its roof, horns, mounds and sides in tools/cave_rooms.py ROOMS')
        if y or height // TILE != room_rows or x % TILE or width % TILE or len(ROOMS[name]['roof']) != width // TILE:
            raise ValueError(f'cave room {name}: it must sit at y 0 on the tile grid and its roof row must have one entry per column')
        first_col = x // TILE
        _back_wall(wall, first_col, width // TILE, room_rows, variant)
        _rock(rock, first_col, room, reach(text, room), floor_row(text, room), variant)
    return wall.rows, rock.rows
