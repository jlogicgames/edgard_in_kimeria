"""Which maps make a level, for the Python tools (D286).

A tool that needs "the rooms of a level" or "every shipped map" asks here. Reading inside a map stays with `xml.etree` in each tool. Standard
library only.

A level is the list `assets/tiles/<level>.level` (lines `property <name> <value>` and `room <name>`, in play order) with one
`assets/tiles/<world>/<room>.tmx` per room from x 0. A cave is not listed but named by the `DecoyPortal` of its room, and the distant layers
of the world are `assets/tiles/<world>/backdrop.tmx`, a map no level lists (`backdrop`).

Every error names the file and the line or room; `LayoutError` ends a tool with that message.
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
# What a long room holds that names a cave: a decoy portal, or a den's pit (#995).
CAVE_DOORS = ('DecoyPortal', 'DenPit')
ROOM_MARKERS = {'Room': ('RoomStart', 'RoomExit'), 'SideRoom': ('RoomStart', 'RoomExit', 'ReturnPortal')}
COLLECTABLES = ('coin', 'bat', 'mushroom', 'page')   # ItemType.fromMapName
# What a level may set (LevelFacts.java): the values each property takes, and how an error says so.
PROPERTIES = {'healerBeforeBoss': (re.compile('true|false'), 'is true or false'),
              'coinPrice': (re.compile(r'\+?\d+'), 'is a number of coins'),
              'fireballPrice': (re.compile(r'\+?\d+'), 'is a number of coins'),
              'ingredients': (re.compile(rf"\s*(?:(?:{'|'.join(COLLECTABLES)})?\s*(?:,\s*|$))*", re.IGNORECASE), f"names {', '.join(COLLECTABLES)}")}


class LayoutError(SystemExit):
    """A level's files do not make a level: no list, a missing map, a room name used twice, a bad list. A tool that does not
    catch it ends with the message and exit code 1, without a traceback."""


class Map(ET.Element):
    """An element of a map read from a file; the root also has `folder`, where its tileset sources are relative to."""


def read(path):
    """The root element of a `.tmx` file, remembering its folder (see `folder`)."""
    return parse(Path(path).read_bytes(), Path(path).resolve().parent)


def parse(text, at):
    """The root element of a map's text, as if its file lay in the folder `at`."""
    root = ET.fromstring(text, ET.XMLParser(target=ET.TreeBuilder(element_factory=Map)))
    root.folder = at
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
    return tuple((o.get('type'), o.get('name')) for o in ET.parse(path).getroot().iter('object') if o.get('type') in (*ROOM_KINDS, *CAVE_DOORS))


def _room_file(path):
    """([(type, name)] of the markers, [object id, the foreground's apart]) of a room map, once per state of the file."""
    stat = Path(path).stat()
    return _read_room_file(Path(path), stat.st_mtime_ns, stat.st_size)


@functools.lru_cache(maxsize=None)
def _read_room_file(path, _changed, _size):
    groups = [g for g in ET.parse(path).getroot().findall('objectgroup') if not g.get('name', '').startswith('foreground')]
    return ([(o.get('type'), o.get('name')) for g in groups if g.get('name') == 'Rooms' for o in g.findall('object')],
            [int(o.get('id', 0)) for g in groups for o in g.findall('object')])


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


def _check_ids(path, where):
    """No object id is used twice in a room: a save names an object by its room and its id. Two rooms may share one."""
    ids = _room_file(path)[1]
    twice = sorted({ident for ident in ids if ids.count(ident) > 1})
    if twice:
        raise LayoutError(f'{where}: {path.name} uses the object id {twice[0]} twice')


def backdrop(root):
    """The root of the world's distant layers behind a room, with their `background` and `wind`; None beside a fixture that has none. The room
    sees it from its `backdropx`."""
    path = folder(root) / f'{BACKDROP}.tmx'
    if not path.exists():
        return None
    stat = path.stat()
    return _backdrop(path, stat.st_mtime_ns, stat.st_size)


@functools.lru_cache(maxsize=None)
def _backdrop(path, _changed, _size):
    return read(path)


def play_sheet(root):
    """The name of the tileset a map's play layer is drawn from, its first (`ForestTerrain`): the same tile id is another picture on another world's sheet."""
    first = root.find('tileset')
    return None if first is None or not first.get('source') else Path(first.get('source')).stem


def backdrop_x(root):
    """Where in the backdrop a room's map starts."""
    found = root.find("properties/property[@name='backdropx']")
    return 0 if found is None else int(found.get('value'))


def is_cave(root):
    """Is the map a cave's own (#873)? It shows its rock and nothing of the backdrop."""
    return any(o.get('type') == 'SideRoom' and o.find("properties/property[@name='cave'][@value='true']") is not None for o in root.iter('object')) \
        and not any(o.get('type') == 'Room' for o in root.iter('object'))


def level_names(tiles=TILES):
    """The names of the levels: the lists beside the tilesets."""
    return sorted(p.stem for p in Path(tiles).glob('*.level'))


def world(name):
    """The folder of a level's room maps: its name without the number (`forest-1` is in `forest`). The game, which cannot list folders, looks there."""
    return re.sub(r'-\d+$', '', name)


def level(name, tiles=TILES):
    """[(room name, path of its map)] of a level in play order, a cave after the room whose DecoyPortal names it. Errors, as the game refuses
    them (LevelPlan.java): no list, a bad list line or property, a list without a room, a listed or portal-named map that is missing, a room map
    without its markers, a room name used twice, an object id used twice in a map."""
    tiles = Path(tiles)
    listed = tiles / f'{name}.level'
    if not listed.exists():
        raise LayoutError(f"level '{name}': there is no {listed.name} in {tiles}")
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
            raise LayoutError(f"{where}: expected 'property <name> <value>' or 'room <name>', found {line!r}")
        path = tiles / world(name) / f'{words[1]}.tmx'
        if not path.exists():
            raise LayoutError(f"{where}: room '{words[1]}' is listed but {world(name)}/{path.name} does not exist")
        found.append((words[1], path))
        kinds.append('Room')
        for kind, cave in markers(path):
            if kind in CAVE_DOORS:
                found.append((cave, path.with_name(cave + '.tmx')))
                kinds.append('SideRoom')
    if not found:
        raise LayoutError(f'{listed.name} lists no room')
    names = [room for room, _ in found]
    twice = sorted({room for room in names if names.count(room) > 1})
    if twice:
        raise LayoutError(f"level '{name}': room name {twice[0]!r} is used twice")
    for (room, path), kind in zip(found, kinds, strict=True):
        if not path.exists():
            raise LayoutError(f"level '{name}': no map {path.name} for '{room}', named by a DecoyPortal or a DenPit")
        _check_room(path, room, kind, f"level '{name}'")
        _check_ids(path, f"level '{name}'")
    return found


def level_maps(name, tiles=TILES):
    """The files of a level's rooms and caves, in play order."""
    return [path for _, path in level(name, tiles)]


def room_file(room, tiles=TILES):
    """The map a room (or a cave) lives in, whichever level lists it."""
    for name in level_names(tiles):
        for found, path in level(name, tiles):
            if found == room:
                return path
    raise LayoutError(f"no level has a room '{room}'")


def level_name(path, tiles=TILES):
    """The level a map belongs to: the one that lists it or its portal's room, and for any other map (a fixture of a test) its stem."""
    path, tiles = Path(path).resolve(), Path(tiles).resolve()
    if path.parent.parent == tiles:
        for name in level_names(tiles):
            if path in [p.resolve() for p in level_maps(name, tiles)]:
                return name
    return path.stem


def map_files(tiles=TILES):
    """Every room and cave map of the worlds (a backdrop is not one)."""
    return sorted(p for p in Path(tiles).glob('*/*.tmx') if p.stem != BACKDROP)


def is_shipped(path, tiles=TILES):
    """Is the map one of the game's (in a world folder), not a fixture of a test?"""
    return Path(path).resolve().parent.parent == Path(tiles).resolve()


def check_layout(tiles=TILES):
    """LayoutError for what no single level shows: a map beside the lists, a room map that nothing names, and a room name used in two levels."""
    for path in Path(tiles).glob('*.tmx'):
        raise LayoutError(f'{path}: a map lies in the folder of its world, beside the lists the game never looks for one')
    owner, named = {}, set()
    for name in level_names(tiles):
        for room, path in level(name, tiles):
            if owner.setdefault(room, name) != name:
                raise LayoutError(f"room name '{room}' is used in levels '{owner[room]}' and '{name}'")
            named.add(path)
    for path in map_files(tiles):
        if path not in named:
            raise LayoutError(f"{path}: no level list names this map and no room's DecoyPortal does")
