"""Which maps make a level, for the Python tools (#977).

A tool that needs "the rooms of a level" or "every shipped map" asks here, so converting a level changes the maps and no tool. Reading
inside a map stays with `xml.etree` in each tool; this module reads only what the two layouts make different. Standard library only.

* Today a level is one `assets/tiles/<level>.tmx` with several `Room` and `SideRoom` markers.
* Later it is a list `assets/tiles/<level>.level` (lines `property <name> <value>` and `room <name>`, in play order) with one
  `assets/tiles/<world>/<room>.tmx` per room from x 0. A cave is not listed but named by the `DecoyPortal` of its room, and the distant
  layers of the world are `assets/tiles/<world>/backdrop.tmx`, a map no level lists (`backdrop`).

Both layouts can stand side by side, one level each, so levels convert one at a time. Every error names the file and the line or room;
`LayoutError` ends a tool with that message.
"""
import functools
import re
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
TILES = ROOT / 'assets' / 'tiles'
ROOM_KINDS = ('Room', 'SideRoom')         # a room marker: a room or, with the decoy portal (D205), a side room
BACKDROP = 'backdrop'                     # the stem of a world's distant layers


# What a room map holds once under its room's name, besides the marker itself (RoomLayout.java).
ROOM_MARKERS = {'Room': ('RoomStart', 'RoomExit'), 'SideRoom': ('RoomStart', 'RoomExit', 'ReturnPortal')}
COLLECTABLES = ('coin', 'bat', 'mushroom', 'page')   # ItemType.fromMapName
# What a level may set (LevelFacts.java): the values each property takes, and how an error says so.
PROPERTIES = {'healerBeforeBoss': (re.compile('true|false'), 'is true or false'),
              'coinPrice': (re.compile(r'\+?\d+'), 'is a number of coins'),
              'ingredients': (re.compile(rf"\s*(?:(?:{'|'.join(COLLECTABLES)})?\s*(?:,\s*|$))*", re.IGNORECASE), f"names {', '.join(COLLECTABLES)}")}


class LayoutError(SystemExit):
    """A level's files do not make a level: both layouts or neither, a missing map, a room name used twice, a bad list. A tool that does not
    catch it ends with the message and exit code 1, without a traceback."""


class Map(ET.Element):
    """An element of a map read from a file; the root also has `folder`, where its tileset sources are relative to."""


def read(path):
    """The root element of a `.tmx` file, remembering its folder (see `folder`)."""
    root = ET.parse(path, ET.XMLParser(target=ET.TreeBuilder(element_factory=Map))).getroot()
    root.folder = Path(path).resolve().parent
    return root


def folder(root):
    """The folder a map's `<tileset source>` is relative to: its file's (a room map lies in a world folder), `assets/tiles` for parsed text."""
    return getattr(root, 'folder', TILES)


def markers(path):
    """((type, name), ...) of the objects that name rooms in a map: its Room and SideRoom markers and its DecoyPortals, in file order."""
    stat = Path(path).stat()
    return _markers(Path(path), stat.st_mtime_ns, stat.st_size)


@functools.lru_cache(maxsize=None)
def _markers(path, _changed, _size):
    """`markers` of one state of a file: a tool asks for the same maps again for every room it checks."""
    return tuple((o.get('type'), o.get('name')) for o in ET.parse(path).getroot().iter('object') if o.get('type') in (*ROOM_KINDS, 'DecoyPortal'))


def _room_file(path):
    """([(type, name)] of the markers, [object id, the foreground's apart]) of a room map, once per state of the file."""
    stat = Path(path).stat()
    return _read_room_file(Path(path), stat.st_mtime_ns, stat.st_size)


@functools.lru_cache(maxsize=None)
def _read_room_file(path, _changed, _size):
    groups = [g for g in ET.parse(path).getroot().findall('objectgroup') if not g.get('name', '').startswith('foreground')]
    return ([(o.get('type'), o.get('name')) for g in groups if g.get('name') == 'Rooms' for o in g.findall('object')],
            [int(o.get('id', 0)) for g in groups for o in g.findall('object')])


@functools.lru_cache(maxsize=None)
def _map_properties(path, _changed, _size):
    return tuple((p.get('name'), p.get('value', '')) for p in ET.parse(path).getroot().findall('properties/property'))


def check_property(name, value, where):
    """LayoutError, as the game refuses the level, for a property a level has not or a value it cannot have."""
    if name not in PROPERTIES:
        raise LayoutError(f'{where}: a level has no property {name}')
    values, says = PROPERTIES[name]
    if not values.fullmatch(value):
        raise LayoutError(f"{where}: {name} {says}, not '{value}'")


def _check_room(path, room, kind, where):
    """The map holds the one room or cave it is named after, with each of its markers once."""
    found, _ = _room_file(path)
    if [m for m in found if m[0] in ROOM_KINDS] != [(kind, room)]:
        raise LayoutError(f"{where}: {path.name} must hold one {kind} named '{room}' and no other room")
    for marker in ROOM_MARKERS[kind]:
        if found.count((marker, room)) != 1:
            raise LayoutError(f"{where}: {path.name} needs one {marker} named '{room}', found {found.count((marker, room))}")


def _check_ids(rooms, name):
    """No two rooms of a listed level share an object id: a save names an object by its id alone until it names the room too (#977)."""
    owner = {}
    for _, path in rooms:
        for ident in _room_file(path)[1]:
            if ident in owner:
                raise LayoutError(f"level '{name}': the object id {ident} of {path.name} is " + ('used twice in it' if owner[ident] == path else f'also in {owner[ident].name}')
                                  + '; give one of the two an id no room of the level uses')
            owner[ident] = path


def backdrop(root):
    """The root of the world's distant layers behind a room with its own map, its `background` and `wind`; None for a long map, which holds
    them itself. The room sees it from its `backdropx`."""
    path = folder(root) / f'{BACKDROP}.tmx'
    if not path.exists():
        return None
    stat = path.stat()
    return _backdrop(path, stat.st_mtime_ns, stat.st_size)


@functools.lru_cache(maxsize=None)
def _backdrop(path, _changed, _size):
    return read(path)


def backdrop_x(root):
    """Where in the backdrop a room's map starts (0 for a long map)."""
    found = root.find("properties/property[@name='backdropx']")
    return 0 if found is None else int(found.get('value'))


def is_cave(root):
    """Is the map a cave's own (#873)? It shows its rock and nothing of the backdrop."""
    return any(o.get('type') == 'SideRoom' and o.find("properties/property[@name='cave'][@value='true']") is not None for o in root.iter('object')) \
        and not any(o.get('type') == 'Room' for o in root.iter('object'))


def level_names(tiles=TILES):
    """The names of the levels: a `.tmx` or a `.level` beside the tilesets (not a room map in a world folder)."""
    return sorted({p.stem for pattern in ('*.tmx', '*.level') for p in Path(tiles).glob(pattern)})


def world(name):
    """The folder of a level's room maps: its name without the number (`forest-1` is in `forest`). The game, which cannot list folders, looks there."""
    return name.rpartition('-')[0] or name


def level(name, tiles=TILES):
    """[(room name, path of its map)] of a level in play order, a cave after the room whose DecoyPortal names it. Errors: both layouts or
    neither, a bad list line or property, a list without a room, a listed or portal-named map that is missing, a room map without its
    markers, a room name used twice, an object id in two room maps: what the game refuses (LevelPlan.java)."""
    tiles = Path(tiles)
    long_map, listed = tiles / f'{name}.tmx', tiles / f'{name}.level'
    if long_map.exists() == listed.exists():
        raise LayoutError(f"level '{name}': expected one of {long_map.name} and {listed.name} in {tiles}")
    if long_map.exists():
        found = [(room, long_map) for kind, room in markers(long_map) if kind in ROOM_KINDS]
        stat = long_map.stat()
        for key, value in _map_properties(long_map, stat.st_mtime_ns, stat.st_size):
            if key in PROPERTIES:
                check_property(key, value, long_map.name)
    else:
        found, kinds, properties = [], [], set()
        for number, line in enumerate(listed.read_text(encoding='utf-8').splitlines(), 1):
            words = line.split()
            where = f'{listed.name}:{number}'
            if not words or words[0].startswith('#'):
                continue
            if words[0] == 'property' and len(words) > 2:
                check_property(words[1], line.split(None, 2)[2].strip(), where)
                if words[1] in properties:
                    raise LayoutError(f'{where}: the property {words[1]} is set twice')
                properties.add(words[1])
                continue
            if words[0] != 'room' or len(words) != 2:
                raise LayoutError(f"{listed.name}:{number}: expected 'property <name> <value>' or 'room <name>', found {line!r}")
            path = tiles / world(name) / f'{words[1]}.tmx'
            if not path.exists():
                raise LayoutError(f"{listed.name}:{number}: room '{words[1]}' is listed but {world(name)}/{path.name} does not exist")
            found.append((words[1], path))
            kinds.append('Room')
            for kind, cave in markers(path):
                if kind == 'DecoyPortal':
                    found.append((cave, path.with_name(cave + '.tmx')))
                    kinds.append('SideRoom')
        if not found:
            raise LayoutError(f'{listed.name} lists no room')
    names = [room for room, _ in found]
    twice = sorted({room for room in names if names.count(room) > 1})
    if twice:
        raise LayoutError(f"level '{name}': room name {twice[0]!r} is used twice")
    if not long_map.exists():
        for (room, path), kind in zip(found, kinds, strict=True):
            if not path.exists():
                raise LayoutError(f"level '{name}': no map {path.name} for '{room}', named by a DecoyPortal")
            _check_room(path, room, kind, f"level '{name}'")
        _check_ids(found, name)
    return found


def level_maps(name, tiles=TILES):
    """The files of a level's rooms and caves, each once, in play order."""
    return list(dict.fromkeys(path for _, path in level(name, tiles)))


def room_file(room, tiles=TILES):
    """The map a room (or a cave) lives in, whichever level lists it."""
    for name in level_names(tiles):
        for found, path in level(name, tiles):
            if found == room:
                return path
    raise LayoutError(f"no level has a room '{room}'")


def level_name(path, tiles=TILES):
    """The level a map belongs to: its own name beside the tilesets, the level that lists it in a world folder, and for a map that is
    neither (a fixture of a test) its stem."""
    path, tiles = Path(path).resolve(), Path(tiles).resolve()
    if path.parent.parent == tiles:
        for name in level_names(tiles):
            if path in [p.resolve() for p in level_maps(name, tiles)]:
                return name
    return path.stem


def map_files(tiles=TILES):
    """Every map that carries rooms: the long maps beside the tilesets, then each world's room maps (its backdrop is not one)."""
    return sorted(Path(tiles).glob('*.tmx')) + sorted(p for p in Path(tiles).glob('*/*.tmx') if p.stem != BACKDROP)


def is_shipped(path, tiles=TILES):
    """Is the map one of the game's (beside the tilesets or in a world folder), not a fixture of a test?"""
    path, tiles = Path(path).resolve(), Path(tiles).resolve()
    return path.parent == tiles or path.parent.parent == tiles


def is_room_map(path, tiles=None):
    """Is the map one room or cave of a level that is a list of rooms? Such a map lies in a world folder; any other holds a whole level."""
    return Path(path).resolve().parent.parent == Path(tiles or TILES).resolve()


def check_layout(tiles=TILES):
    """LayoutError for what no single level shows: a room map that nothing names, and a room name used in two levels."""
    owner, named = {}, set()
    for name in level_names(tiles):
        for room, path in level(name, tiles):
            if owner.setdefault(room, name) != name:
                raise LayoutError(f"room name '{room}' is used in levels '{owner[room]}' and '{name}'")
            named.add(path)
    for path in map_files(tiles):
        if path not in named:
            raise LayoutError(f"{path}: no level list names this map and no room's DecoyPortal does")
