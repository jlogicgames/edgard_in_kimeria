"""Which maps make a level, for the Python tools (#977).

A tool that needs "the rooms of a level" or "every shipped map" asks here, so converting a level changes the maps and no tool. Reading
inside a map stays with `xml.etree` in each tool; this module reads only what the two layouts make different. Standard library only.

* Today a level is one `assets/tiles/<level>.tmx` with several `Room` and `SideRoom` markers.
* Later it is a list `assets/tiles/<level>.level` (lines `property <name> <value>` and `room <name>`, in play order) with one
  `assets/tiles/<world>/<room>.tmx` per room from x 0. A cave is not listed but named by the `DecoyPortal` of its room, and the distant
  layers of the world are `assets/tiles/<world>/backdrop.tmx`, a map no level lists.

Both layouts can stand side by side, one level each, so levels convert one at a time. Every error names the file and the line or room;
`LayoutError` is a `ValueError`.
"""
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
TILES = ROOT / 'assets' / 'tiles'
ROOM_KINDS = ('Room', 'SideRoom')         # a room marker: a room or, with the decoy portal (D205), a side room
BACKDROP = 'backdrop'                     # the stem of a world's distant layers


class LayoutError(ValueError):
    """A level's files do not make a level: both layouts or neither, a missing map, a room name used twice, a bad list."""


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


def level_names(tiles=TILES):
    """The names of the levels: a `.tmx` or a `.level` beside the tilesets (not a room map in a world folder)."""
    return sorted({p.stem for pattern in ('*.tmx', '*.level') for p in Path(tiles).glob(pattern)})


def level(name, tiles=TILES):
    """[(room name, path of its map)] of a level in play order, a cave after the room whose DecoyPortal names it. Errors: both layouts or
    neither, a bad list line, a listed or portal-named map that is missing, none or two maps for one room, a room name used twice."""
    tiles = Path(tiles)
    long_map, listed = tiles / f'{name}.tmx', tiles / f'{name}.level'
    if long_map.exists() == listed.exists():
        raise LayoutError(f"level '{name}': expected one of {long_map.name} and {listed.name} in {tiles}")
    if long_map.exists():
        found = [(o.get('name'), long_map) for o in ET.parse(long_map).getroot().iter('object') if o.get('type') in ROOM_KINDS]
    else:
        found = []
        for number, line in enumerate(listed.read_text(encoding='utf-8').splitlines(), 1):
            words = line.split()
            if not words or words[0].startswith('#') or (words[0] == 'property' and len(words) > 2):
                continue
            if words[0] != 'room' or len(words) != 2:
                raise LayoutError(f"{listed.name}:{number}: expected 'property <name> <value>' or 'room <name>', found {line!r}")
            paths = sorted(tiles.glob(f'*/{words[1]}.tmx'))
            if len(paths) != 1:
                raise LayoutError(f"{listed.name}:{number}: room '{words[1]}' is listed but {len(paths)} maps of that name exist")
            found.append((words[1], paths[0]))
            found += [(o.get('name'), paths[0].with_name(o.get('name') + '.tmx'))
                      for o in ET.parse(paths[0]).getroot().iter('object') if o.get('type') == 'DecoyPortal']
        for room, path in found:
            if not path.exists():
                raise LayoutError(f"level '{name}': no map {path.name} for '{room}', named by a DecoyPortal")
            if not any(o.get('name') == room and o.get('type') in ROOM_KINDS for o in ET.parse(path).getroot().iter('object')):
                raise LayoutError(f"{path}: no Room or SideRoom named '{room}'")
    names = [room for room, _ in found]
    twice = sorted({room for room in names if names.count(room) > 1})
    if twice:
        raise LayoutError(f"level '{name}': room name {twice[0]!r} is used twice")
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
