#!/usr/bin/env python3
"""Where the floor decor of the forest stands (D177): the `floor-decor` tile layer of every forest map.

The pieces (mushrooms and sticks, art/parallax/forest/floor.grid) are static scenery: one frame, drawn with the factor-1
scenery behind the play tiles, every object and the hero, so they can never cover a trap. This module decides their places from
the map alone: it walks every static floor from left to right and lays the typed PATTERN along it, skipping each place that is
not free. A place is free when the whole piece stands on one floor inside one room, its cells are empty, and it keeps its
distance from everything the player must read:
- CLEAR px from any gameplay object near that floor, or anywhere over it when the object falls from above;
- FAMILY_CLEAR px from the traps a piece could be taken for: mushrooms from the fungi and the healer's mushroom, sticks from
  the root traps;
- not over a trunk, a bush or a flower kind (they are drawn in front and would cut it);
- one empty column from every bare tree of the play layer (TREE_TILES), so no mushroom or stick leans on a tree's foot.
The pattern's turn runs on from one floor to the next across the whole map, except through a cave side room (#873): what is
placed there never moves the decor of the rooms beyond it, the walk leaves a cave CAVE_TURNS turns further on than it came in.
Inside a cave the walk lays CAVE_PATTERN instead, mostly mushrooms, closely: a piece there keeps CAVE_CLEAR px (not CLEAR) from
traps, pickups and portals, and nothing from the walls, the start mark or the monsters' spawn spots, which are nothing to read.
It copies tile ids only; tools/parallax_game.py writes the layer into the maps.
"""
import xml.etree.ElementTree as ET

TILE = 16
CLEAR = 16            # px between a piece and a gameplay object
FAMILY_CLEAR = 64     # px between a piece and a trap of the family it could be taken for
CAVE_CLEAR = 8        # CLEAR inside a cave (the author, 2026-12-07: more mushrooms)
CAVE_UNREAD = frozenset(('Wall', 'RoomStart', 'Beetle', 'FlyingBeetle', 'Bat', 'Spider'))   # no clearance from these in a cave
NEAR_FLOOR = 48       # px over a floor within which an object's lower edge makes it part of that floor
# (piece, empty columns after it): typed so that mushrooms and sticks take turns unevenly and no twin stands beside itself
PATTERN = (('shroom-cluster', 1), ('twig-low', 0), ('shroom-toad', 0), ('twig-curl-m', 1), ('shroom-pair', 0), ('twig-snag', 1),
           ('shroom-tall', 0), ('shroom-toad-m', 1), ('twig-long', 0), ('shroom-cluster-m', 1), ('twig-low-m', 0),
           ('shroom-pair-m', 1), ('twig-curl', 0), ('shroom-toad', 0), ('twig-snag-m', 1), ('shroom-tall-m', 0),
           ('shroom-pair', 1), ('twig-long-m', 0), ('shroom-cluster', 1), ('twig-low', 0))
# A cave's floor (the author, 2026-12-07: a bare one read as empty): mushrooms in uneven clumps, a low twig now and then
CAVE_PATTERN = (('shroom-cluster', 0), ('shroom-toad', 0), ('shroom-tall', 1), ('shroom-pair-m', 0), ('shroom-toad-m', 1),
                ('shroom-cluster-m', 0), ('shroom-pair', 0), ('twig-low', 0), ('shroom-tall-m', 0), ('shroom-toad', 1),
                ('shroom-cluster', 0), ('shroom-pair-m', 1), ('shroom-toad-m', 0), ('twig-low-m', 1))
MIN_FLOOR_Y = 240     # px: floors above this have the lit sky or the moon behind them, where no dark piece stays in the decor tier
MUSHROOM_FLOOR_Y = 272   # px: on floors above this (a hill, a bank) the crowns of mid lie behind a mushroom's cap, in its own tone: only sticks stand there
MAX_FLOOR_Y = 320     # px: floors below this (the trunk's hollows, a trench) have the dark foot of the scenery behind them, where the lit pieces leave the decor tier
TRIES = 4             # pattern entries tried at one column before it is left empty
# The turns each den's floor took while it was a forest room (measured on the maps before #873): the rooms beyond keep their
# decor. A cave built as a cave is not listed and takes none.
CAVE_TURNS = {'forest-copse-den': 14, 'forest-fork-den': 5}
# Places the contrast gate measured out of the decor tier against the backdrop behind them (a twig whose body falls under 0.08 at
# some camera, a lit cluster over 0.2 on the low floor): the walk leaves the place for the next piece of the pattern. A piece here
# carries nothing a hero reads (D177: scenery only), so leaving it out loses nothing and the gate's limits stay as they are.
# {map: {(piece without its mirror mark, column)}}; re-measure with `check_contrast.py` after a room moves.
OUT_OF_TIER = {'forest-4': frozenset((('twig-curl', 238), ('twig-low', 238), ('twig-curl', 239), ('twig-low', 239), ('twig-curl', 252), ('twig-low', 252), ('twig-snag', 252), ('twig-curl', 659), ('twig-low', 659), ('twig-snag', 659), ('twig-curl', 660), ('twig-snag', 660), ('twig-curl', 661), ('twig-low', 660), ('twig-curl', 940), ('twig-low', 680), ('shroom-cluster', 747), ('twig-low', 679), ('twig-low', 678), ('twig-snag', 941), ('shroom-cluster', 739), ('shroom-cluster', 743), ('twig-curl', 941), ('twig-low', 661), ('twig-snag', 940), ('shroom-cluster', 738), ('shroom-cluster', 740), ('twig-curl', 678), ('twig-snag', 678), ('twig-curl', 679), ('twig-snag', 679), ('twig-curl', 680), ('twig-snag', 680), ('shroom-cluster', 733), ('shroom-cluster', 744), ('shroom-cluster', 745), ('shroom-cluster', 746), ('shroom-cluster', 753), ('shroom-cluster', 769), ('shroom-cluster', 770), ('shroom-cluster', 771), ('shroom-cluster', 760), ('shroom-cluster', 762), ('shroom-cluster', 763), ('shroom-cluster', 761)))}
FALLING = frozenset(('FallingStone', 'FallingBranch', 'HangingHive', 'Deadfall', 'FallingPlatform'))
UNREAD = frozenset(('Decor', 'HangingVine', 'Room', 'SideRoom', 'Hint', 'Deadline'))     # spawn objects the clearance ignores
FUNGI = frozenset(('HoneyFungus', 'FalseHoneyFungus', 'Puffball'))
ROOTS = frozenset(('ThornRoot', 'LanceRoot', 'ExplosiveRoot', 'ExplosiveStump', 'ThornTuft', 'ThornVine', 'LegHold', 'Snare', 'Bramble', 'BrambleChase'))
FUNGUS_GIDS = frozenset((127, 128, 129))   # the honey fungus drawn by play-layer tiles
TREE_TILES = frozenset((91, 92, 95, 96, 110, 111, 112, 113, 115, 116, 117, 131, 132, 133, 135, 136))   # gids of the bare tile trees (D177 scenery, ART_DIRECTION)
TREE_HEIGHT = 3       # rows a bare tree stands tall
STANDING_DECOR = frozenset(('trunk', 'trunk-knot', 'snag', 'bush', 'flowers', 'flower-one', 'flower-tall', 'flower-two', 'lookalike'))  # the flowers: the #833 decoy and its #840 variants stand like a bush


def family(piece):
    return 'mushroom' if piece.startswith('shroom') else 'stick'


def _box(obj, offset_x, offset_y):
    x, y = float(obj.get('x', 0)) + offset_x, float(obj.get('y', 0)) + offset_y
    return x, y, float(obj.get('width', TILE)), float(obj.get('height', TILE))


def _props(obj):
    return {p.get('name'): p.get('value') for p in obj.findall('properties/property')}


class Map:
    """What the placement reads of one map: its solid floors, rooms, and the boxes pieces keep away from."""

    def __init__(self, text, rows):
        root = ET.fromstring(text)
        self.rows = rows
        self.solids, self.rooms, self.objects, self.caves = [], [], [], []
        for group in root.findall('objectgroup'):
            offset = float(group.get('offsetx', 0)), float(group.get('offsety', 0))
            for obj in group.findall('object'):
                kind, box = obj.get('type'), _box(obj, *offset)
                if group.get('name') == 'Collisions' and kind is None:
                    self.solids.append(box)
                    continue
                if kind in ('Room', 'SideRoom'):   # a side room is a room (D205)
                    self.rooms.append(box)
                    if _props(obj).get('cave') == 'true':
                        self.caves.append((obj.get('name'), box))
                if kind == 'Decor':
                    decor = _props(obj).get('kind', '').lower()
                    if decor in STANDING_DECOR:
                        self.objects.append(('Lookalike' if decor == 'lookalike' else 'Standing', box))
                    continue
                if kind is None or kind in UNREAD:
                    continue
                if kind == 'Collectable' and _props(obj).get('kind', obj.get('name', '')).lower() == 'mushroom':
                    kind = 'Mushroom'
                self.objects.append((kind, box))
        for r, row in enumerate(rows):
            self.objects += [('HoneyFungus', (c * TILE, r * TILE, TILE, TILE)) for c, gid in enumerate(row) if gid in FUNGUS_GIDS]

    def floors(self):
        """{floor row: sorted columns} of every column a static solid covers whole, with its top on a tile row."""
        found = {}
        for x, y, w, h in self.solids:
            if y % TILE or y < TILE:
                continue
            for column in range(int(-(-x // TILE)), int((x + w) // TILE)):
                if not self._solid_at(column * TILE, y - TILE):
                    found.setdefault(int(y // TILE), set()).add(column)
        return {row: sorted(columns) for row, columns in sorted(found.items())}

    def cave_at(self, column):
        """The name of the cave room over the tile column, or None."""
        return next((name for name, (x, _, w, _) in self.caves if x <= column * TILE < x + w), None)

    def _solid_at(self, x, y):
        return any(sx < x + TILE and x < sx + sw and sy < y + TILE and y < sy + sh for sx, sy, sw, sh in self.solids)

    def room_of(self, left, right, bottom):
        return next((box for box in self.rooms
                     if box[0] + TILE <= left and right <= box[0] + box[2] - TILE and box[1] < bottom <= box[1] + box[3]), None)

    def free(self, piece, column, row, wide, high):
        """May `piece`, `wide` x `high` tiles, stand with its left column at `column` on the floor of tile row `row`?"""
        left, right, floor, top = column * TILE, (column + wide) * TILE, row * TILE, (row - high) * TILE
        if top < 0 or self.room_of(left, right, floor) is None:
            return False
        for r in range(row - high, row):
            for c in range(column, column + wide):
                if self.rows[r][c] or self._solid_at(c * TILE, r * TILE):
                    return False
        if any(self.rows[r][c] in TREE_TILES for r in range(max(0, row - TREE_HEIGHT), row) for c in (column - 1, column + wide)
               if 0 <= c < len(self.rows[r])):
            return False
        cave = self.cave_at(column) is not None
        return all(not self._too_near(piece, kind, box, left, right, top, floor, CAVE_CLEAR if cave else CLEAR)
                   for kind, box in self.objects if not (cave and kind in CAVE_UNREAD))

    @staticmethod
    def _too_near(piece, kind, box, left, right, top, floor, clear):
        x, y, w, h = box
        if kind == 'Standing':
            return x < right and left < x + w and y < floor and top < y + h
        own = FUNGI | {'Lookalike', 'Mushroom'} if family(piece) == 'mushroom' else ROOTS
        reach = FAMILY_CLEAR if kind in own else clear
        if x - reach >= right or left >= x + w + reach:
            return False
        return kind in FALLING or floor - NEAR_FLOOR < y + h and y < floor + TILE


def places(text, rows, sizes, out=frozenset()):
    """[(piece, column, top row)] of the map; `sizes` maps a piece to its (wide, high) in tiles. Deterministic."""
    area, result, at = Map(text, rows), [], 0
    for row, columns in area.floors().items():
        if not MIN_FLOOR_Y <= row * TILE <= MAX_FLOOR_Y:
            continue
        have, after = set(columns), 0
        cave, came_in, in_cave = None, 0, 0
        for column in columns + [None]:   # the last, no column: a floor that ends inside a cave leaves it too
            here = None if column is None else area.cave_at(column)
            if here != cave:
                if cave is not None:
                    at = came_in + CAVE_TURNS.get(cave, 0)
                cave, came_in, in_cave = here, at, 0
            if column is None or column < after:
                continue
            pattern, turn = (PATTERN, at) if cave is None else (CAVE_PATTERN, in_cave)
            for skip in range(TRIES):
                piece, gap = pattern[(turn + skip) % len(pattern)]
                wide, high = sizes[piece]
                if (piece.removesuffix('-m'), column) in out or family(piece) == 'mushroom' and row * TILE < MUSHROOM_FLOOR_Y:
                    continue
                if all(c in have for c in range(column, column + wide)) and area.free(piece, column, row, wide, high) \
                        and not _overlaps(result, sizes, column, row - high, wide, high):
                    result.append((piece, column, row - high))
                    if cave is None:
                        at += skip + 1
                    else:
                        in_cave += skip + 1
                    after = column + wide + gap
                    break
    return result


def _overlaps(result, sizes, column, top, wide, high):
    return any(c < column + wide and column < c + sizes[p][0] and t < top + high and top < t + sizes[p][1]
               for p, c, t in result)


def layer_grid(text, rows, first_gid, spots, blank, sheet_columns, height, out=frozenset()):
    """The gid rows of the `floor-decor` layer: `height` x the play layer's width. `spots`: piece -> (col, row, w, h); `blank`: the sheet's empty tile ids."""
    sizes = {name: (spot[2], spot[3]) for name, spot in spots.items()}
    grid = [[0] * len(rows[0]) for _ in range(height)]
    for piece, column, top in places(text, rows, sizes, out):
        sheet_column, sheet_row, wide, high = spots[piece]
        for dy in range(high):
            for dx in range(wide):
                local = (sheet_row + dy) * sheet_columns + sheet_column + dx
                if local not in blank:
                    grid[top + dy][column + dx] = first_gid + local
    return grid
