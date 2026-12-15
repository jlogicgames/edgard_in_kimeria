"""The one reader of Tiled maps for the Python tools (#977).

Every tool that looks into a `.tmx` (`check_tiled_links`, `check_contrast`, `parallax_game`, `parallax_mock`, `floor_decor`,
`cave_rooms`) goes through this module and parses nothing itself; `test_tmx.NoOwnParsingTest` fails a tool that imports
`xml.etree`. It stays standard library only. Two layers:

* **A map file**: `read` and `parse` give the root element (an `xml.etree` element, so a tool keeps `get`, `find` and `iter`); the
  helpers beside them read what the maps carry: `props` and `prop`, `box`, `groups`, `objects`, `polyline`, tile layers
  (`layers_of`, `gids`, `is_scenery`), tilesets and gid to picture (`tilesets`, `picture`), the foreground groups.
* **The rooms of a level**: `level(name)` serves both layouts, so levels can be converted one at a time.
  Today a level is one `assets/tiles/<level>.tmx` with several `Room` and `SideRoom` markers. Later it is a list
  `assets/tiles/<level>.level` (lines `property <name> <value>` and `room <name>`, in play order) with one
  `assets/tiles/<world>/<room>.tmx` per room from x 0; a cave is not listed but named by the `DecoyPortal` of its room, and the distant
  layers of the world are `assets/tiles/<world>/backdrop.tmx` (a room's `backdropx` map property says where it looks at them).
  A `Room` has its name, `bounds`, `objects()` and `tile_rows()` in coordinates from the room's own edge (`origin`, the x of that edge in
  its file: the marker's x today, 0 later), and `Level.write` puts changed text back into the file the room lives in.

Every error names the file and the line or room; `LayoutError` is a `ValueError`.
"""
import re
import xml.etree.ElementTree as ET
from collections import namedtuple
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
TILES = ROOT / 'assets' / 'tiles'
ROOM_KINDS = ('Room', 'SideRoom')         # a room marker: a long room or, with the decoy portal (D205), a side room
BACKDROP = 'backdrop'                     # the stem of a world's distant layers: a map no level lists
GID_MASK = 0x1FFFFFFF                     # the flip bits of a Tiled gid are above it
SCENERY_ATTRIBUTES = ('parallaxx', 'parallaxy')
SCENERY_PROPERTY = 'scenery'
FOREGROUND = 'foreground'                 # the name prefix of the object groups drawn in front of the world


class LayoutError(ValueError):
    """A level's files do not make a level: both layouts, a missing or unnamed map, a room name used twice, a bad list."""


# ---- elements ------------------------------------------------------------------------------------------------------------------

def read(path):
    """The root element of a `.tmx` or `.tsx` file."""
    return ET.parse(path).getroot()


def parse(text):
    """The root element of the text of a map."""
    return ET.fromstring(text)


def element(tag, **attributes):
    """A new element, for the tool that builds a stand-in object beside the real ones."""
    return ET.Element(tag, {key: str(value) for key, value in attributes.items()})


def add(parent, tag, **attributes):
    """A new element appended to `parent`."""
    return ET.SubElement(parent, tag, {key: str(value) for key, value in attributes.items()})


def copy(el):
    """A deep copy of an element."""
    return ET.fromstring(ET.tostring(el))


def props(el):
    """{name: value} of the custom properties of a map, layer or object (a value is the string of the file)."""
    return {p.get('name'): p.get('value') for p in el.findall('properties/property')}


def prop(el, key, default=''):
    """One custom property, `default` when the element does not carry it."""
    for p in el.findall('properties/property'):
        if p.get('name') == key:
            return p.get('value', '')
    return default


def property_names(el):
    """The names of the custom properties of an element, in file order, a name used twice twice."""
    return [p.get('name') for p in el.iter('property')]


def kind(o):
    """The type of an object: its `type`, else its `class`, else ''."""
    return o.get('type') or o.get('class') or ''


def box(o):
    """[x, y, width, height] of an object as floats (a missing one is 0)."""
    return [float(o.get(k, 0)) for k in ('x', 'y', 'width', 'height')]


def centre(o):
    """(x, y) of an object's centre in its own coordinates: how the game assigns an object to a room (`RoomLayout.owner`)."""
    return float(o.get('x', 0)) + float(o.get('width', 0)) / 2, float(o.get('y', 0)) + float(o.get('height', 0)) / 2


def contains(rect, point):
    """Does `rect` (x, y, width, height) hold `point`, its right and lower edges excluded?"""
    return rect[0] <= point[0] < rect[0] + rect[2] and rect[1] <= point[1] < rect[1] + rect[3]


def polyline(o):
    """The `points` text of an object's polyline ('0,0 40,0 ...'), or None when it has none."""
    line = o.find('polyline')
    return None if line is None else line.get('points', '')


def shapes(o):
    """The `points` texts of every polyline and polygon of an object."""
    return [s.get('points', '') for s in o.findall('polyline') + o.findall('polygon')]


def points(text):
    """[(x, y)] of a `points` text."""
    return [(float(a), float(b)) for a, b in (pair.split(',') for pair in text.split())]


def size(root):
    """(columns, rows, tile width, tile height) of a map."""
    return int(root.get('width')), int(root.get('height')), int(root.get('tilewidth')), int(root.get('tileheight'))


def size_px(root):
    """(width, height) of a map in px, or None when it declares no size."""
    if root.get('width') and root.get('tilewidth'):
        return int(root.get('width')) * int(root.get('tilewidth')), int(root.get('height')) * int(root.get('tileheight'))
    return None


# ---- object groups --------------------------------------------------------------------------------------------------------------

def groups(root, name=None):
    """The object groups of a map in file order, or those named `name`."""
    return [g for g in root.findall('objectgroup') if name is None or g.get('name') == name]


def offset(group):
    """(offsetx, offsety) of an object group."""
    return float(group.get('offsetx', 0)), float(group.get('offsety', 0))


def objects(group):
    """The objects of one group."""
    return group.findall('object')


def all_objects(root):
    """Every object of the map, in file order, whatever its group."""
    return list(root.iter('object'))


def by_layer(root):
    """{group name: its objects}: the shape the gates read (a name used twice keeps the last)."""
    return {g.get('name', ''): objects(g) for g in groups(root)}


def fold_offsets(root):
    """Fold each object group's offsetx/offsety into its objects, in place, as the game's loader does (forest-2's SpawnPoints is offset by -16)."""
    for group in groups(root):
        dx, dy = offset(group)
        if not (dx or dy):
            continue
        for o in objects(group):
            o.set('x', repr(float(o.get('x', 0)) + dx))
            o.set('y', repr(float(o.get('y', 0)) + dy))


def foreground_groups(root):
    """The groups drawn in front of the world: every object group whose name starts with `foreground`."""
    return [g for g in groups(root) if g.get('name', '').startswith(FOREGROUND)]


def markers(root, kinds=ROOM_KINDS):
    """The room markers of a map (type Room or SideRoom) in file order."""
    return [o for o in root.iter('object') if o.get('type') in kinds]


def marker_named(root, name, kinds=ROOM_KINDS):
    """The first room marker called `name`; a ValueError when the map has none."""
    found = next((o for o in markers(root, kinds) if o.get('name') == name), None)
    if found is None:
        raise ValueError(f"no {' or '.join(kinds)} named '{name}'")
    return found


def room_box(root, x, y):
    """(x, y, width, height) of the room marker holding (x, y); a ValueError when none does."""
    for o in markers(root):
        rect = tuple(float(o.get(k)) for k in ('x', 'y', 'width', 'height'))
        if contains(rect, (x, y)):
            return rect
    raise ValueError(f'no Room holds ({x}, {y})')


# ---- tile layers and tilesets ---------------------------------------------------------------------------------------------------

def layers_of(root):
    """The tile layers of a map in file order."""
    return root.findall('layer')


def layer(root, name, data=False):
    """The first tile layer called `name` (any, when `name` is None), or None; with `data` only one that holds a `<data>` element."""
    return next((l for l in layers_of(root) if (name is None or l.get('name') == name) and (not data or l.find('data') is not None)), None)


def is_scenery(tile_layer):
    """TiledMapData.isScenery: a parallax attribute or the property scenery=true."""
    return any(tile_layer.get(a) is not None for a in SCENERY_ATTRIBUTES) or props(tile_layer).get(SCENERY_PROPERTY) == 'true'


def data_text(tile_layer):
    """The text of a tile layer's `<data>` element."""
    return tile_layer.find('data').text


def csv_gids(text):
    """The gids of the text of a CSV `<data>` element, row by row, as one list."""
    return [int(v) for v in text.replace('\n', '').split(',') if v.strip()]


def gids(tile_layer):
    """The gids of a CSV tile layer, row by row, as one list."""
    return csv_gids(data_text(tile_layer))


def rows(tile_layer):
    """The gids of a CSV tile layer as a list of rows."""
    width = int(tile_layer.get('width'))
    flat = gids(tile_layer)
    return [flat[i:i + width] for i in range(0, len(flat), width)]


Tileset = namedtuple('Tileset', 'firstgid source path root columns tilewidth tileheight sheet')   # sheet: the image's path, None for a collection


def tilesets(root, base=TILES, count=None):
    """[Tileset] of a map in file order (the first `count` of them, when given). `base`: the folder the map's `source` paths are relative
    to. The shipped maps do not embed tilesets, so one without a source is an error."""
    found = []
    for first in root.findall('tileset')[:count]:
        if not first.get('source'):
            raise ValueError('a tileset without a source: the tools read tilesets from their .tsx files')
        path = (Path(base) / first.get('source')).resolve()
        tsx = read(path)
        image = tsx.find('image')
        found.append(Tileset(int(first.get('firstgid')), first.get('source'), path, tsx,
                             int(tsx.get('columns', 0)), int(tsx.get('tilewidth')), int(tsx.get('tileheight')),
                             None if image is None else (path.parent / image.get('source')).resolve()))
    return found


def collection(tileset):
    """[(gid, Picture)] of a collection tileset (one image per tile), in file order."""
    return [(tileset.firstgid + int(t.get('id')), picture([tileset], tileset.firstgid + int(t.get('id')))) for t in tileset.root.findall('tile')]


def firstgid(root, source, suffix=False):
    """The firstgid of the tileset whose source is `source` (or ends with it, with `suffix`), or None."""
    for t in root.findall('tileset'):
        have = t.get('source') or ''
        if have == source or (suffix and have.endswith(source)):
            return int(t.get('firstgid'))
    return None


def tileset_of(sets, gid):
    """The tileset a gid belongs to: the last whose firstgid it reaches. Flip bits are ignored."""
    gid &= GID_MASK
    return next((t for t in reversed(sets) if t.firstgid <= gid), None)


Picture = namedtuple('Picture', 'path left top width height')   # a region of an image file


def picture(sets, gid):
    """Where the picture of a tile lives: a `Picture` (image path and pixel region) for a sheet tile or a collection tile, None for gid 0.
    A collection tile's picture is its own image or a sub-rectangle (`x`, `y`, `width`, `height`) of a packed sheet; with no width or height
    given, those are None and mean the whole image."""
    gid &= GID_MASK
    if not gid:
        return None
    t = tileset_of(sets, gid)
    local = gid - t.firstgid
    if t.sheet is not None:
        column, row = local % t.columns, local // t.columns
        return Picture(t.sheet, column * t.tilewidth, row * t.tileheight, t.tilewidth, t.tileheight)
    for tile in t.root.findall('tile'):
        if int(tile.get('id')) == local:
            width, height = tile.get('width'), tile.get('height')
            return Picture((t.path.parent / tile.find('image').get('source')).resolve(), int(tile.get('x', 0)), int(tile.get('y', 0)),
                           None if width is None else int(width), None if height is None else int(height))
    raise ValueError(f'{t.path.name}: no tile {local} for gid {gid}')


# ---- the rooms of a level -------------------------------------------------------------------------------------------------------

Placed = namedtuple('Placed', 'element group id name type x y width height props polyline')   # x and y from the room's own edge


class Room:
    """One room of a level: its name, whether it is a cave, the file it lives in and its marker.

    `origin` is the x of the room's own edge in its file (the marker's x in a long map, 0 in a room map); `x` and `y` of everything
    this class returns count from that edge, the object group offsets folded in. `bounds` is the marker's (x, y, width, height).
    """

    def __init__(self, level, name, cave, path, root, marker, frame):
        self.level, self.name, self.cave, self.path, self.root, self.marker = level, name, cave, path, root, marker
        self.origin, self.frame_width = frame
        self.backdropx = int(float(prop(root, 'backdropx', 0) or 0))

    @property
    def bounds(self):
        return (float(self.marker.get('x')) - self.origin, float(self.marker.get('y')), float(self.marker.get('width')), float(self.marker.get('height')))

    def objects(self, include_foreground=False):
        """[Placed] of the room: in a long map the objects whose centre lies in the marker, in a room map all of them (the foreground groups
        aside; `foreground()` has those, whose x is already the room's)."""
        found = []
        marker = [float(self.marker.get(k)) for k in ('x', 'y', 'width', 'height')]
        whole = self.level.layout == 'rooms'
        for group in groups(self.root):
            if group.get('name', '').startswith(FOREGROUND) and not include_foreground:
                continue
            dx, dy = offset(group)
            for o in objects(group):
                x, y = float(o.get('x', 0)) + dx, float(o.get('y', 0)) + dy
                w, h = float(o.get('width', 0)), float(o.get('height', 0))
                if not whole and not contains(marker, (x + w / 2, y + h / 2)):
                    continue
                found.append(Placed(o, group.get('name', ''), o.get('id'), o.get('name', ''), o.get('type'), x - self.origin, y, w, h, props(o), polyline(o)))
        return found

    def foreground(self):
        """The foreground groups of this room, `foreground-<room>` and `foreground-near-<room>`, in file order."""
        return [g for g in foreground_groups(self.root) if g.get('name', '').endswith('-' + self.name)]

    def tile_rows(self, name='Background'):
        """The gid rows of tile layer `name` over the room's columns, the first column being the room's own edge."""
        tile_layer = layer(self.root, name)
        if tile_layer is None:
            raise ValueError(f'{self.path.name}: no tile layer {name!r}')
        tile = int(self.root.get('tilewidth'))
        first = int(self.origin) // tile
        count = int(self.frame_width) // tile
        return [row[first:first + count] for row in rows(tile_layer)]


class Level:
    """The rooms of one level, in either layout. `rooms` are the rooms of the play in order, `caves` the side rooms, `all_rooms` both."""

    def __init__(self, name, layout, properties, rooms, caves, files, backdrop):
        self.name, self.layout, self.properties = name, layout, properties
        self.rooms, self.caves, self.files, self.backdrop = rooms, caves, files, backdrop
        for room in rooms + caves:
            room.level = self

    @property
    def all_rooms(self):
        return self.rooms + self.caves

    def room(self, name):
        found = next((r for r in self.all_rooms if r.name == name), None)
        if found is None:
            raise LayoutError(f"level '{self.name}' has no room '{name}'")
        return found

    def maps(self):
        """[(path, root)] of every file of the level once, in room order."""
        seen, found = set(), []
        for room in self.all_rooms:
            if room.path not in seen:
                seen.add(room.path)
                found.append((room.path, room.root))
        return found

    def text(self, room):
        """The text of the file a room (or a path of this level) lives in."""
        return (room.path if isinstance(room, Room) else Path(room)).read_text(encoding='utf-8')

    def write(self, room, text):
        """Put changed text into the file `room` lives in (the room's file, whatever the layout) and return its path. The parsed copies of
        this level go stale: ask `level(name)` again."""
        path = room.path if isinstance(room, Room) else Path(room)
        if path not in self.files:
            raise LayoutError(f"{path}: not a file of level '{self.name}'")
        path.write_text(text, encoding='utf-8')
        return path


def _marker(root, path, name, wanted):
    found = [o for o in markers(root, wanted) if o.get('name') == name]
    if len(found) != 1:
        raise LayoutError(f"{path}: expected one {' or '.join(wanted)} named '{name}', found {len(found)}")
    return found[0]


def _list(path):
    """([(name, value)] of the `property` lines, [room names] of the `room` lines) of a `.level` file."""
    properties, names = [], []
    for number, line in enumerate(path.read_text(encoding='utf-8').splitlines(), 1):
        text = line.strip()
        if not text or text.startswith('#'):
            continue
        word, _, rest = text.partition(' ')
        if word == 'room' and rest.strip() and ' ' not in rest.strip():
            names.append((rest.strip(), number))
        elif word == 'property' and len(rest.split(None, 1)) == 2:
            name, value = rest.split(None, 1)
            properties.append((name, value.strip()))
        else:
            raise LayoutError(f"{path.name}:{number}: expected 'property <name> <value>' or 'room <name>', found {text!r}")
    return properties, names


def worlds(tiles=TILES):
    """The folders under `tiles` that hold room maps."""
    tiles = Path(tiles)
    return sorted(p for p in tiles.iterdir() if p.is_dir() and any(p.glob('*.tmx'))) if tiles.is_dir() else []


def level_names(tiles=TILES):
    """The names of the levels: a `.tmx` or a `.level` beside the tilesets (not a room map in a world folder)."""
    tiles = Path(tiles)
    return sorted({p.stem for p in list(tiles.glob('*.tmx')) + list(tiles.glob('*.level'))})


def level(name, tiles=TILES):
    """The rooms of a level, from its one long map or its `.level` list. Errors: both layouts present, no level, a listed map missing,
    a room name used twice, a bad list line, a map without its room marker."""
    tiles = Path(tiles)
    long_map, listed = tiles / f'{name}.tmx', tiles / f'{name}.level'
    if long_map.exists() and listed.exists():
        raise LayoutError(f"level '{name}' has both {long_map.name} and {listed.name}: keep one layout")
    if long_map.exists():
        return _long(name, long_map)
    if listed.exists():
        return _listed(name, listed, tiles)
    raise LayoutError(f"no level '{name}': neither {long_map.name} nor {listed.name} in {tiles}")


def _unique(level_name, rooms):
    seen = {}
    for room in rooms:
        if room.name in seen:
            raise LayoutError(f"level '{level_name}': room name '{room.name}' is used twice ({seen[room.name]} and {room.path.name})")
        seen[room.name] = room.path.name


def _long(name, path):
    root = read(path)
    rooms, caves = [], []
    for marker in markers(root):
        cave = marker.get('type') == 'SideRoom'
        room = Room(None, marker.get('name'), cave, path, root, marker, (float(marker.get('x')), float(marker.get('width'))))
        (caves if cave else rooms).append(room)
    _unique(name, rooms + caves)
    return Level(name, 'map', props(root), rooms, caves, [path], None)


def _listed(name, path, tiles):
    properties, names = _list(path)
    rooms, caves, files = [], [], [path]
    seen = {}
    for room_name, number in names:
        if room_name in seen:
            raise LayoutError(f"{path.name}:{number}: room '{room_name}' is listed twice (first on line {seen[room_name]})")
        seen[room_name] = number
    for room_name, number in names:
        file = _room_file(tiles, room_name)
        if file is None:
            raise LayoutError(f"{path.name}:{number}: room '{room_name}' is listed but no {_world_hint(tiles)}/{room_name}.tmx exists")
        root = read(file)
        rooms.append(Room(None, room_name, False, file, root, _marker(root, file, room_name, ('Room',)), (0, _width(root))))
        files.append(file)
        for portal in (o for o in root.iter('object') if o.get('type') == 'DecoyPortal'):
            cave = portal.get('name')
            cave_file = file.parent / f'{cave}.tmx'
            if not cave_file.exists():
                raise LayoutError(f"{file}: DecoyPortal '{cave}' names a cave, but {cave_file.name} does not exist beside it")
            cave_root = read(cave_file)
            caves.append(Room(None, cave, True, cave_file, cave_root, _marker(cave_root, cave_file, cave, ('SideRoom',)), (0, _width(cave_root))))
            files.append(cave_file)
    _unique(name, rooms + caves)
    backdrops = sorted({f.parent / f'{BACKDROP}.tmx' for f in files[1:] if (f.parent / f'{BACKDROP}.tmx').exists()})
    return Level(name, 'rooms', dict(properties), rooms, caves, files, backdrops[0] if backdrops else None)


def _width(root):
    return int(root.get('width')) * int(root.get('tilewidth'))


def _room_file(tiles, name):
    return next((w / f'{name}.tmx' for w in worlds(tiles) if (w / f'{name}.tmx').exists()), None)


def _world_hint(tiles):
    found = worlds(tiles)
    return found[0].name if len(found) == 1 else '<world>'


def levels(tiles=TILES):
    """[Level] of every level, after `check_layout`."""
    check_layout(tiles)
    return [level(name, tiles) for name in level_names(tiles)]


def check_layout(tiles=TILES):
    """Raise LayoutError for what no single level shows: a room map that no list names and no DecoyPortal names, and a room name used in two
    levels. (One level's own errors come from `level`.)"""
    tiles, named, owner = Path(tiles), set(), {}
    for name in level_names(tiles):
        found = level(name, tiles)
        for room in found.all_rooms:
            if room.name in owner and owner[room.name] != name:
                raise LayoutError(f"room name '{room.name}' is used in levels '{owner[room.name]}' and '{name}'")
            owner[room.name] = name
            if found.layout == 'rooms':
                named.add(room.path)
    for world in worlds(tiles):
        for path in sorted(world.glob('*.tmx')):
            if path.stem != BACKDROP and path not in named:
                raise LayoutError(f"{path.relative_to(tiles)}: no level list names this map and no room's DecoyPortal does")


def map_files(tiles=TILES):
    """Every map that carries rooms, in the order the tools check them: the long maps beside the tilesets, then each world's room maps
    (a world's backdrop is not one)."""
    tiles = Path(tiles)
    found = sorted(tiles.glob('*.tmx'))
    for world in worlds(tiles):
        found += [p for p in sorted(world.glob('*.tmx')) if p.stem != BACKDROP]
    return found


def is_shipped(path, tiles=TILES):
    """Is the map one of the game's (beside the tilesets or in a world folder), not a fixture of a test?"""
    path, tiles = Path(path).resolve(), Path(tiles).resolve()
    return path.parent == tiles or path.parent.parent == tiles
