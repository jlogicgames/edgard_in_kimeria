#!/usr/bin/env python3
"""Cut a level that is one long map into one map per room (#977, D286). Kept until every Forest level is converted.

    python3 tools/split_level.py forest-1 [forest-2 ...] [--tiles <folder>]

`assets/tiles/<level>.tmx` becomes `assets/tiles/<level>.level` (the healer's properties and the rooms in play order) and one
`assets/tiles/<world>/<room>.tmx` per room and cave, from x 0. The world is the level's name without its number (`forest`). The distant layers
go into `<world>/backdrop.tmx`, one period of each; when the backdrop is there already, the level's layers must be the same picture.

Nothing but the x changes: tiles and objects keep their ids, and so do the layers. What the cut decides:
* a map starts at the tile column its room starts in; a room narrower than the view keeps the columns the camera shows beside it, so its `Room`
  does not start at x 0 then;
* an object belongs to the room that holds the x of its middle, and one that reaches over the room's edge is refused;
* the properties in LEVEL_X, the groups' `roomx` and every object move with the room; `backdropx` is where a room's map started in the level;
* every room has a `RoomExit`: the last room's is the level's `Checkpoint`, or the place of the portal that opens when the boss is dead;
* the `Deadline` goes: the loader kills under every room;
* the fireflies are shared out at today's density, and a mob that took its walking rhythm from its id has the id written down as `rhythm`.
"""
import argparse
import copy
import itertools
import math
import shutil
import sys
import tempfile
import xml.etree.ElementTree as ET
from pathlib import Path

import tmx

TILE, VIEW_W = 16, 640
LEVEL_X = ('zoneX', 'trigger', 'start')             # object properties that hold an x of the level
BACKDROP_PROPERTIES = ('background', 'wind')        # what the world owns
RHYTHM_MOBS = ('RedMob', 'YellowMob')               # D173: their rhythm falls back to the object id
DEADLINE_GAP = 16                                   # the loader's strip lies this far under the room
PORTAL_W, PORTAL_H, PORTAL_MARGIN = 24, 48, 16      # the portal a dead boss opens (D59, #605)
BOSS_FEET = 32                                      # px from the boss's marker to its floor
GID_MASK = 0x0FFFFFFF


def number(value):
    """A float in the shortest form Tiled writes: 12, 12.5."""
    return f'{value:.6f}'.rstrip('0').rstrip('.') if value != int(value) else str(int(value))


def prop(element, name, default=None):
    found = element.find(f"properties/property[@name='{name}']")
    return default if found is None else found.get('value')


def set_prop(element, name, kind, value):
    """Add or replace a custom property, the names in order as Tiled keeps them."""
    holder = element.find('properties')
    if holder is None:
        holder = ET.Element('properties')
        element.insert(0, holder)
    for old in holder.findall('property'):
        if old.get('name') == name:
            holder.remove(old)
    holder.append(ET.Element('property', {'name': name, 'type': kind, 'value': value}))
    holder[:] = sorted(holder, key=lambda p: p.get('name').lower())


def drop_props(element, names):
    holder = element.find('properties')
    for p in list(holder if holder is not None else ()):
        if p.get('name') in names:
            holder.remove(p)
    if holder is not None and not len(holder):
        element.remove(holder)


def cells(layer):
    """The rows of a tile layer, as numbers."""
    width = int(layer.get('width'))
    flat = [int(c) for c in layer.find('data').text.replace('\n', '').split(',') if c.strip()]
    return [flat[i:i + width] for i in range(0, len(flat), width)]


def set_cells(layer, rows):
    layer.set('width', str(len(rows[0])))
    layer.find('data').text = '\n' + ',\n'.join(','.join(map(str, row)) for row in rows) + '\n'


def columns(rows, start, count):
    """`count` columns from `start` on, empty where the layer has none."""
    return [[row[c] if 0 <= c < len(row) else 0 for c in range(start, start + count)] for row in rows]


def is_distant(layer):
    return float(layer.get('parallaxx', 1)) < 1


def tilesets(root):
    """[(first gid, source)], the last first, to find the tileset of a gid."""
    return sorted(((int(t.get('firstgid')), t.get('source')) for t in root.findall('tileset')), reverse=True)


def picture(sets, gid):
    """A tile by its tileset's file and its number there, so that maps that number their tilesets apart can be compared."""
    if gid == 0:
        return None
    first, source = next(s for s in sets if s[0] <= gid & GID_MASK)
    return Path(source).name, gid - first


def period(rows):
    """After how many columns the layer repeats; its whole width if it never does."""
    strip = list(zip(*rows))
    return next((p for p in range(1, len(strip)) if all(strip[i] == strip[i + p] for i in range(len(strip) - p))), len(strip))


def write(root, path):
    ET.indent(root, ' ')
    text = ET.tostring(root, encoding='unicode').replace(' />', '/>')
    path.write_text(f'<?xml version="1.0" encoding="UTF-8"?>\n{text}\n', encoding='utf-8')


def move_tilesets(root, keep):
    """A room map lies one folder deeper; it names only the tilesets `keep` says. The others keep their first gid."""
    for t in root.findall('tileset'):
        if t.get('source') in keep:
            t.set('source', '../' + t.get('source'))
        else:
            root.remove(t)


def distant_tilesets(root):
    sets = tilesets(root)
    used = {gid for layer in root.findall('layer') if is_distant(layer) for row in cells(layer) for gid in row if gid}
    return {next(source for first, source in sets if first <= gid & GID_MASK) for gid in used}


def backdrop(root):
    """The world's map: the distant layers, each one period long and wrapped if the camera moves along it."""
    out = copy.deepcopy(root)
    for child in list(out):
        if child.tag == 'objectgroup' or child.tag == 'layer' and not is_distant(child):
            out.remove(child)
    keep = distant_tilesets(root)
    move_tilesets(out, keep)
    drop_props(out, [p.get('name') for p in out.findall('properties/property') if p.get('name') not in BACKDROP_PROPERTIES])
    for layer in out.findall('layer'):
        if float(layer.get('parallaxx')) == 0:
            continue
        rows = cells(layer)
        length = period(rows)
        if length == len(rows[0]):
            raise SystemExit(f"layer {layer.get('name')} does not repeat: it cannot be a backdrop of every room")
        set_cells(layer, columns(rows, 0, length))
        set_prop(layer, 'wrapx', 'float', str(length * TILE))
    out.set('width', str(max(int(layer.get('width')) for layer in out.findall('layer'))))
    out.set('nextobjectid', '1')
    return out


def check_backdrop(root, shared, level):
    """The level's distant layers are the picture the shared backdrop draws, cell by cell, and so are the world's properties."""
    sets, shared_sets = tilesets(root), tilesets(shared)
    ours = [layer for layer in root.findall('layer') if is_distant(layer)]
    theirs = shared.findall('layer')
    if [a.get('name') for a in ours] != [b.get('name') for b in theirs]:
        raise SystemExit(f'{level}: its distant layers are not those of the backdrop')
    for a, b in zip(ours, theirs):
        same = all(a.get(k) == b.get(k) for k in ('parallaxx', 'parallaxy', 'offsetx', 'offsety', 'opacity'))
        wrap = len(cells(b)[0])
        for row, shared_row in zip(cells(a), cells(b), strict=True):
            same &= all(picture(sets, gid) == picture(shared_sets, shared_row[c % wrap]) for c, gid in enumerate(row))
        if not same:
            raise SystemExit(f"{level}: the layer {a.get('name')} differs from the shared backdrop")
    for name in BACKDROP_PROPERTIES:
        if prop(root, name) != prop(shared, name):
            raise SystemExit(f'{level}: its property {name} differs from the shared backdrop')


def middle(o, group):
    return float(o.get('x')) + float(group.get('offsetx', 0)) + float(o.get('width', 0)) / 2


def level_end(root, room, left, right):
    """The last room's exit: its Checkpoint, which goes, or where the portal opens when the boss is dead. (x, y, width, height, id)."""
    spawns = root.find("objectgroup[@name='SpawnPoints']")
    dy = float(spawns.get('offsety', 0))
    inside = [o for o in spawns.findall('object') if left <= middle(o, spawns) < right]
    flags = [o for o in inside if o.get('type') == 'Checkpoint']
    if flags:
        o = flags[0]
        spawns.remove(o)
        return float(o.get('x')), float(o.get('y')) + dy, float(o.get('width')), float(o.get('height')), o.get('id')
    boss = [o for o in inside if o.get('type') == 'Boss']
    if not boss:
        raise SystemExit(f'the last room, {room}, has no RoomExit, no Checkpoint and no Boss')
    free = root.get('nextobjectid')
    root.set('nextobjectid', str(int(free) + 1))
    return right - PORTAL_W - PORTAL_MARGIN, float(boss[0].get('y')) + dy + BOSS_FEET - PORTAL_H, PORTAL_W, PORTAL_H, free


def give_exit(root, room):
    """The last room's RoomExit, in level coordinates."""
    marker = next(o for o in root.iter('object') if o.get('type') == 'Room' and o.get('name') == room)
    left = float(marker.get('x'))
    x, y, width, height, ident = level_end(root, room, left, left + float(marker.get('width')))
    group = root.find("objectgroup[@name='Rooms']")
    group.append(ET.Element('object', {'id': ident, 'name': room, 'type': 'RoomExit', 'x': number(x - float(group.get('offsetx', 0))),
                                       'y': number(y - float(group.get('offsety', 0))), 'width': number(width), 'height': number(height)}))


def check_deadline(root):
    """The one Deadline of a long map is the strip the loader puts under every room."""
    spawns = root.find("objectgroup[@name='SpawnPoints']")
    bottoms = {float(o.get('y')) + float(o.get('height')) for o in root.iter('object') if o.get('type') in tmx.ROOM_KINDS}
    strips = [o for o in spawns.findall('object') if o.get('type') == 'Deadline']
    for o in strips:
        if bottoms != {float(o.get('y')) + float(spawns.get('offsety', 0)) - DEADLINE_GAP} and bottoms != {float(o.get('y')) - DEADLINE_GAP}:
            raise SystemExit(f"the Deadline at y {o.get('y')} is not {DEADLINE_GAP} px under the rooms")
        spawns.remove(o)


def shift_object(o, dx, width_px, where):
    """Move an object and its level x to the room's map; a number that could be another level x is an error, never left behind."""
    o.set('x', number(float(o.get('x')) - dx))
    for p in o.findall('properties/property'):
        if p.get('name') in LEVEL_X:
            p.set('value', number(float(p.get('value')) - dx))
        elif p.get('name') not in ('target', 'rhythm'):
            try:
                value = float(p.get('value', ''))
            except ValueError:
                continue
            if value > width_px:
                raise SystemExit(f"{where}: {o.get('type')} {o.get('id')} has {p.get('name')} = {p.get('value')}, more than the room is wide: is it a level x?")
    if o.get('type') in RHYTHM_MOBS and prop(o, 'rhythm') is None:
        set_prop(o, 'rhythm', 'int', o.get('id'))


def cut(root, marker, fireflies, distant):
    """One room's map. `marker` is its Room or SideRoom in the long map."""
    name, left, width = marker.get('name'), float(marker.get('x')), float(marker.get('width'))
    margin = math.ceil(max(0, VIEW_W - width) / 2 / TILE)
    first = math.floor(left / TILE) - margin
    count = math.ceil((left + width) / TILE) + margin - first
    dx = first * TILE
    out = copy.deepcopy(root)
    out.set('width', str(count))
    move_tilesets(out, {t.get('source') for t in out.findall('tileset')} - distant)
    drop_props(out, [p.get('name') for p in out.findall('properties/property')])
    if marker.get('type') == 'Room':    # a cave sees no distant layer
        set_prop(out, 'backdropx', 'int', str(dx))
    if fireflies:
        set_prop(out, 'fireflies', 'int', str(fireflies))
    for layer in out.findall('layer'):
        if is_distant(layer):
            out.remove(layer)
            continue
        if prop(layer, 'cave') == 'true' and marker.get('type') == 'Room': # only a cave draws its rock; a neighbour's may run on into this room
            out.remove(layer)
            continue
        set_cells(layer, columns(cells(layer), first, count))
    for group in out.findall('objectgroup'):
        if group.get('name').startswith('foreground'):
            if group.get('name') not in (f'foreground-{name}', f'foreground-near-{name}'):
                out.remove(group)
                continue
            at = group.find("properties/property[@name='roomx']")
            at.set('value', number(float(at.get('value')) - dx))
            continue
        for o in group.findall('object'):
            if left <= middle(o, group) < left + width:
                shift_object(o, dx, count * TILE, name)
            else:
                group.remove(o)
    return out


def rooms_of(root):
    """The Room and SideRoom markers, once nothing in the map makes the cut a guess."""
    markers = [o for o in root.iter('object') if o.get('type') in tmx.ROOM_KINDS]
    spans = sorted((float(m.get('x')), float(m.get('x')) + float(m.get('width')), m.get('name')) for m in markers)
    for (_, end, one), (start, _, other) in itertools.pairwise(spans):
        if start < end:
            raise SystemExit(f'the rooms {one} and {other} overlap')
    names = [m.get('name') for m in markers]
    for name in names:
        if names.count(name) > 1:
            raise SystemExit(f'two rooms are named {name}')
    seen = set()
    for group in root.findall('objectgroup'):
        for o in group.findall('object'):
            if o.get('id') in seen:
                raise SystemExit(f"{group.get('name')}: the object id {o.get('id')} is used twice")
            seen.add(o.get('id'))
        if group.get('name').startswith('foreground'):
            if group.get('name').removeprefix('foreground-near-').removeprefix('foreground-') not in names:
                raise SystemExit(f"the foreground group {group.get('name')} is named after no room")
            continue
        for o in group.findall('object'):
            if o.get('type') == 'Deadline':
                continue
            at, what = middle(o, group), f"{group.get('name')}: {o.get('type')} {o.get('id')} at x {o.get('x')}"
            home = next((span for span in spans if span[0] <= at < span[1]), None)
            if home is None:
                raise SystemExit(f'{what} stands in no room')
            left, right = extent(o, group)
            if left < home[0] or right > home[1]:
                raise SystemExit(f'{what} reaches over the edge of {home[2]}')
    for child in root:
        if child.tag not in ('properties', 'tileset', 'layer', 'objectgroup', 'editorsettings'):
            raise SystemExit(f"the {child.tag} {child.get('name', '')} is nothing a room map keeps")
    return markers


def extent(o, group):
    """The left and right end of an object, its polyline or polygon included."""
    x = float(o.get('x')) + float(group.get('offsetx', 0))
    at = [0, float(o.get('width', 0))]
    for line in (*o.findall('polyline'), *o.findall('polygon')):
        at += [float(point.split(',')[0]) for point in line.get('points').split()]
    return x + min(at), x + max(at)


def split(level, tiles):
    """Convert one level in `tiles`. Returns the files written. Everything is cut, written to a trial folder and read back as a
    level there first: a map this tool or `tmx.level` refuses leaves `tiles` as it was."""
    source, folder = tiles / f'{level}.tmx', tiles / tmx.world(level)
    root = ET.parse(source).getroot()
    if any(int(c) & ~GID_MASK for layer in root.findall('layer') for row in cells(layer) for c in row):
        raise SystemExit(f'{level}: a flipped tile: the game draws no flipped tile of a tile layer')
    markers = rooms_of(root)
    shared = folder / f'{tmx.BACKDROP}.tmx'
    maps = {}
    if shared.exists():
        check_backdrop(root, ET.parse(shared).getroot(), level)
    else:
        maps[shared] = backdrop(root)
        check_backdrop(root, maps[shared], level)
    order = [m.get('name') for m in markers if m.get('type') == 'Room']
    fireflies, length = int(prop(root, 'fireflies', 0)), int(root.get('width')) * TILE
    check_deadline(root)
    give_exit(root, order[-1])
    distant = distant_tilesets(root)
    for marker in markers:
        path = folder / f"{marker.get('name')}.tmx"
        if path.exists():
            raise SystemExit(f'{path} exists already')
        maps[path] = cut(root, marker, round(fireflies * float(marker.get('width')) / length), distant)
        for o in maps[path].iter('object'):
            if o.get('type') == 'Checkpoint':
                raise SystemExit(f"the Checkpoint {o.get('id')} in {marker.get('name')}: only the last room ends a level")
    own = [p for p in root.findall('properties/property') if p.get('name') not in (*BACKDROP_PROPERTIES, 'fireflies')]
    listed = tiles / f'{level}.level'
    text = ''.join(f"property {p.get('name')} {p.get('value')}\n" for p in own) + ''.join(f'room {name}\n' for name in order)
    with tempfile.TemporaryDirectory() as trial:
        (Path(trial) / folder.name).mkdir()
        for path, room in maps.items():
            write(room, Path(trial) / folder.name / path.name)
        (Path(trial) / listed.name).write_text(text, encoding='utf-8')
        tmx.level(level, trial)
        folder.mkdir(exist_ok=True)
        for path in maps:
            shutil.copyfile(Path(trial) / folder.name / path.name, path)
    listed.write_text(text, encoding='utf-8')
    source.unlink()
    return [*maps, listed]


def main(arguments=None):
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('levels', nargs='+')
    parser.add_argument('--tiles', type=Path, default=tmx.TILES)
    options = parser.parse_args(arguments)
    for level in options.levels:
        written = split(level, options.tiles)
        print(f'{level}: {len(written)} files in {options.tiles}')
    tmx.check_layout(options.tiles)
    return 0


if __name__ == '__main__':
    sys.exit(main())
