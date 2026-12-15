#!/usr/bin/env python3
"""Installs the Forest parallax layers into the game (D108): assets and the layers of the forest maps.

    python3 tools/parallax_game.py                  # copy the assets and (re)write the parallax layers of every forest map
    python3 tools/parallax_game.py --floor ROOM     # the same, and lay the floor decor of a room with its own map anew

A level is one long map or a list of room maps (#977, tools/tmx.py). In a room's own map (`build_room`) only what is drawn over its
collisions is laid again, and a tile that is right already stays; its foreground and floor decor are the room's, edited in Tiled, and
the distant layers are the world's (`forest/backdrop.tmx`). What it does with a long map, idempotently (a second run changes nothing):
- copies the exported parallax tilesets (`art/parallax/*/out`) to `assets/images/parallax/` and writes their `.tsx` files to
  `assets/tiles/parallax/` (image paths rewritten); the terrain sketch (`art/terrain/forest/out/ForestTerrain.png`, 140 tiles at the tile
  ids of the retired third-party sheet) becomes `assets/images/Tileset/ForestTerrain.png` with its own `ForestTerrain.tsx`, the play
  tileset of every forest map;
- retiles each map's play layer (`retile`: no seam where two rooms' floors meet, block faces, D114);
- gives every cave side room (`SideRoom` with `cave`, #873) its five layers of rock (`cave`, `cave-grain`, `cave-far`, `cave-face`, `cave-rock`, placed by
  `cave_rooms.py`), the bare-stone walk edge, and no foreground;
- writes into each forest map the map-wide scenery layers (sky, stars, moon, clouds, far, grove, mid, each as wide as its
  parallax factor needs: the camera reaches x = map width - 640, a layer of factor f is seen up to f * that + 640), `floor-decor`
  (the still mushrooms and sticks on the floors, placed by `floor_decor.py`, D177), `play-above` (1 row,
  `offsety` -16) and `play-below` (the deep soil, 1 row, `offsety` = the room height; the bleed is what the camera top's 0 to 8 px range and the shake need, D111), turns the Background's bottom ground row into its
  buried variant, and adds one `foreground-<room>` object group per room (tile objects relative to the room, `roomx` its x in the map).
  Layers with a `parallaxx`/`parallaxy` attribute or the property `scenery` are scenery to the game parser (it keeps them out of the
  play layer and of collision); the foreground is every object group whose name starts with `foreground`.
The game draws them with `world/ParallaxRenderer`; `python3 tools/parallax_mock.py --check --game` checks the foreground of every
room that has one against the map's objects (rule B, cover time, the middle of long rooms). The pieces of a long map's rooms are the
lists of its `foreground_<level>.py`.
"""
import argparse
import importlib
import re
import shutil
import sys
import xml.etree.ElementTree as ET
from types import SimpleNamespace
from pathlib import Path
import cave_rooms
import floor_decor
import parallax_mock as pm
import parallax_sprites as sprites
import tmx

ROOT = Path(__file__).resolve().parents[1]
TILES = ROOT / 'assets/tiles'
IMAGES = ROOT / 'assets/images/parallax'
TERRAIN_FROM = ROOT / 'art/terrain/forest/out/ForestTerrain.png'
TERRAIN_TO = ROOT / 'assets/images/Tileset/ForestTerrain.png'
TERRAIN_TSX = TILES / 'ForestTerrain.tsx'   # the play tileset of every forest map: the terrain sketch
FOREST_FIRST_GID, FOREST_TILES = 1, 140          # ForestTerrain.tsx: the play tileset, the first of the map
SHEET_COLUMNS = 20                                # tiles per row of ForestTerrain.png (320 px)
# the ground tiles of the play tileset: (left, middle, right) of its top, body, bottom and buried bottom rows (D111)
GROUND = ((22, 23, 24), (42, 43, 44), (62, 63, 64), (71, 72, 73))
# the boulder (33-35 over 53-55) and the slope (36-38 over 56-58) -> their back-rock variants (terrain.grid `back-*`): the same rock
# with no straw lip and no moss, for the rock that is scenery, not ground (forest-2's ruin and mounds; the boulder's corners slope, #607)
BACK_ROCK = dict(zip((33, 34, 35, 53, 54, 55, 36, 37, 38, 56, 57, 58), (82, 83, 84, 85, 86, 87, 74, 75, 76, 77, 78, 67)))
SLAB = (26, 27, 28)                               # the floating slab (left, middle, right): its underside is open
# Block faces (D114, terrain.grid `Block faces`): the ground piece's left and right columns are the faces (left in shadow, right lit by the
# moon, up and to the right) and its bottom row the underside; these are the extra tiles `retile` picks from the drawn ground around a cell
BODY_VARIANTS = (43, 5, 9, 12)                    # the soil body and three variants that break its 16 px repeat
FACES = ((42, 15), (44, 16))                      # (left face, its variant), (right face, its variant)
INNER_UL, INNER_UR, INNER_ULR = 17, 18, 19        # a body cell under a wall foot: moss against the face above, up-left, up-right or both
ROCK_RIGHT, ROCK_LEFT, ROCK_FOOT = (2, 3, 4), (6, 7, 8), (10, 11)   # the rock edges of a room (#547, terrain.grid `Rock edges`): three variants for a face with air on its right, on its left, and the feet (right, left)
PILLAR_TOP, PILLAR_BODY = 25, 29                  # a ground column one tile wide: both faces
OPEN_LEFT, OPEN_RIGHT = (frozenset([row[side] for row in GROUND] + list(FACES[side // 2]) + [PILLAR_TOP, PILLAR_BODY]) for side in (0, 2))   # the tiles drawn beside air
KIND = {gid: k for k, kind in enumerate(GROUND) for gid in kind}   # tile -> its row: 0 top, 1 body, 2 underside, 3 buried
KIND.update({gid: 1 for gid in BODY_VARIANTS + FACES[0] + FACES[1] + (INNER_UL, INNER_UR, INNER_ULR, PILLAR_BODY)})
KIND.update({gid: 1 for gid in ROCK_RIGHT + ROCK_LEFT + ROCK_FOOT})
KIND[PILLAR_TOP] = 0
# A cave room (#873, terrain.grid `The cave of the side rooms`) shows no grass and no moss: the walk edge is bare stone, the rock
# feet are bare, the two rock faces with a moss speck and the mossed inner corners are swapped for their bare neighbours. The
# stone lip has no end pieces: at the sides of a pit (forest-1-guard-cave) it ends square over the bare stone.
CAVE_LIP, CAVE_FOOT = (39, 52), (59, 68)          # the lip's two variants; the feet, in ROCK_FOOT's order (right, left)
MOSSY_ROCK = {3: (2, 4), 6: (7, 8)}               # a rock face with moss -> the bare faces of its side
CAVE_STONE, CAVE_DEEP = (88, 89, 98), 140          # the floor under the lip: bare stone; the darker course of the room's bottom row and below
KIND.update({gid: 0 for gid in CAVE_LIP})
KIND.update({gid: 1 for gid in CAVE_FOOT + CAVE_STONE})
KIND[CAVE_DEEP] = 3
CEILING_UNDER = (79, 99, 119, 139)                  # the underside of a cave's low ceiling (terrain.grid `ceil-*`)
CAVE_HEAD = (105, 13)                               # a wall's top where it butts into that ceiling, in ROCK_FOOT's order (right, left)
KIND.update({gid: 1 for gid in CAVE_HEAD})
# The hanging root (#727, terrain.grid `Hanging root`): the look of every solid collision block named HANGING_ROOT, one tile wide
# from the room top. Body rows alternate a / b from row 2; a side piece (knot or rootlet, not solid) sits on an `a` row, which then
# is the `a` body open on that side. ROOT_SIDES: row -> (column offset, side piece).
HANGING_ROOT = 'Hanging Root'
ROOT_CROWN = ((106, 107, 108), (126, 127, 128))   # rows 0 and 1, from the column left of the root to the column right of it
ROOT_BODY = (124, 125)                            # the a and b body rows
ROOT_JOINT = {-1: 129, 1: 109}                    # the a body open on the left, on the right
ROOT_FOOT = 118
ROOT_SIDES = {4: (-1, 30), 6: (1, 31), 8: (-1, 32), 10: (1, 104), 12: (-1, 30)}   # knot, knot, rootlet, rootlet, knot
TERRAIN_TSX_TEXT = ('<?xml version="1.0" encoding="UTF-8"?>\n<tileset version="1.10" tiledversion="1.11.2" name="ForestTerrain" '
                    'tilewidth="16" tileheight="16" tilecount="140" columns="20">\n'
                    ' <image source="../images/Tileset/ForestTerrain.png" width="320" height="112"/>\n</tileset>\n')
CAVE_LAYERS = ('cave', 'cave-grain', 'cave-far', 'cave-face', 'cave-rock')
SCENERY = ('sky', 'stars', 'moon', 'clouds', 'far', 'grove', 'mid', *CAVE_LAYERS, 'floor-decor', 'play-above', 'play-below')
EDGE_COLUMNS = 2                                  # spare columns past what a layer's factor needs (the camera is fractional)
# The foreground of the levels that are still one long map (#977), each in its own file, which goes when the level becomes room maps.
# ROOMS: The foreground of every room (#236, D113): room name -> pieces (piece, x, top y), x relative to the room. The near pieces (`near-*`,
# drawn by hand in art/parallax/forest/near/) frame the view from the top edge: a big top mass in the start corner (the canopy and the
# hanging fern in turn) and another in the end corner, right of the moon at the last camera (the sprig where only it fits). Rooms with a
# falling or thrown stone take no canopy: its hanging leaves could read as stones. Each piece was kept only where the room still passes
# rule B and the cover time with everything placed before it, with at least a fifth (canopy, fern) or 0.3 (sprig) of it on screen over
# the room at the first or last camera; one earlier thin piece (a curtain, the reeds) stays where fewer than three near pieces fit, and
# forest-0-lever keeps its broad-leaf clump (the bleed test needs a standing piece in the first room). The boss room keeps its reeds.
# NEAR: The giant near leaves of every room (#597, D143; sharp since #970): in the room's own nearer group `foreground-near-<room>` at
# `parallax_mock.NEAR_FACTOR`. `edge-giant-left` and `-right` are tall masses on the screen's side edges at the first and the last
# camera; `edge-giant-low-*` are clumps under the floor line. A room takes a side mass only where it passes rule B, the cover time,
# the pit rule and the hidden share.
# Since the author asked for more of them (2026-11-25), some `edge-giant-low-*` stand with their tips on the floor line (top y 272 or
# 280 instead of 304); a few sharp low pieces in the lists above and below are raised the same way (y 294 to 296, tufts 284; 294 was 292 until the 2 px blast shake, #448, D156).
# The floor raise (#648) moved every piece standing from the bottom up 16 px with the floor.
# The 14 px body (D166) stood 85.02 % under `rise-reeds` at one place in every room; the reeds stand 2 px lower (84.8 %). By hand where the moved objects or a
# pit came under a piece: seven hanging curtains rise 16 px too (top -16), and two of forest-entry's low leaves stay at y 320.
# forest-glade's entrance moved 32 px left (D167): its left reeds and giant leaf moved 32 px with it.
# The 40 px hero (D168, #706): the pieces whose tips reached his head at a RoomStart or RoomExit moved 1 to 10 px sideways
# (rise-fern, rise-reeds, near-canopy); the roots-curtains of forest-1-bramble and forest-roost (whose top must stay at 0 or -16)
# moved 43 and 75 px left, the least that clears him.
# The lore-page chains (#777, D199) stand in the left 100 px of forest-1-deadfall, -spider and -hive: their giant left leaf moved from -128 to -205,
# and the spider room's roots-curtain 96 to 164 and its reeds 144 to 172, so that no piece covers a step or a page (rule B).
# The lore-page step of forest-canopy (#777, D199) stands at room x 24 to 56 (the page over it at 24 to 40): its reeds moved from -58 to -75 for the same reason.
# The portals of the forest-3 caves (#960) stand on stacked one-way ledges over the entrance of forest-tumble, forest-ruts and forest-thicket, in the
# room's left 150 px and up to 230 px down: the pieces that reached them moved left, the least that clears them (near-fern -88 to -200, and to -330 in
# forest-ruts, whose ledges stand under it; forest-thicket's rise-reeds -58 to -160), so that no piece covers a ledge (rule B).
# MORE_BOTTOM: More low pieces in every room (#597, D143, author 2026-11-25: "add more of the bottom pieces that were there before, then they
# will be visible"): sharp reeds, ferns and clumps in the gaps between and beside the giant leaves, on top of the rooms' lists above.
# MIDDLE: The middle of the long rooms (#664, D153, author 2026-11-27: sample A of forest-1-spider): now and then a hanging piece between
# the ones at the ends, spread along the room with open sky between them, and a tall stem rising from the bottom where one fits.
# Where no stem fits further in, one stands partly out of view at an end of the room.
# `parallax_mock.check_middle` (validateParallax) sets the limits for every room: a long room added later gets its pieces here.
LEVELS = {path.stem.removeprefix('foreground_').replace('_', '-'): importlib.import_module(path.stem)
          for path in sorted(Path(__file__).parent.glob('foreground_*.py'))}
# every long map and its rooms' sharp foreground
MAPS = {name: {room: pieces + level.MIDDLE.get(room, ()) + level.MORE_BOTTOM[room] for room, pieces in level.ROOMS.items()}
        for name, level in LEVELS.items()}


def label(key):
    world, name = key.split('/')
    return f'{world}-{name}'


def install_assets():
    for key in sprites.TILESETS:
        folder, world, name = sprites.split(key)
        text = sprites.tsx_path(key).read_text(encoding='utf-8')
        (TILES / 'parallax').mkdir(parents=True, exist_ok=True)
        (TILES / 'parallax' / f'{label(key)}.tsx').write_text(text.replace('source="out/', 'source="../../images/parallax/'), encoding='utf-8')
        IMAGES.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(folder / 'out' / f'{label(key)}.png', IMAGES / f'{label(key)}.png')
    shutil.copyfile(TERRAIN_FROM, TERRAIN_TO)
    TERRAIN_TSX.write_text(TERRAIN_TSX_TEXT, encoding='utf-8')


def columns_for(factor, map_columns):
    """Columns a layer of `factor` needs over a map `map_columns` wide: the camera reaches x = map width - view width."""
    if factor == 0:
        return pm.VIEW[0] // pm.TILE + 1 + EDGE_COLUMNS - 1
    reach = factor * (map_columns * pm.TILE - pm.VIEW[0]) + pm.VIEW[0]
    return -(-int(reach) // pm.TILE) + EDGE_COLUMNS


def pick(r, c, options, drawn=None):
    """One of `options` for the cell: the tile already `drawn` there when it is one of them, else the one `variant` fixes."""
    return drawn[r][c] if drawn and drawn[r][c] in options else options[variant(r, c, len(options))]


def background_rows(text):
    match = re.search(r'(<layer [^>]*name="Background"[^>]*>\s*<data encoding="csv">\s*)(.*?)(</data>)', text, re.S)
    rows = [[int(v) for v in line.strip().rstrip(',').split(',')] for line in match.group(2).strip().splitlines()]
    return match, rows


def variant(r, c, count):
    """A variant index fixed by the cell's place (D114): the same map always gets the same tiles, so a reinstall changes nothing."""
    x = (r * 0x9E3779B1 + c * 0x85EBCA77) & 0xffffffff   # an integer hash (murmur3's finaliser): neighbours look unrelated
    x = (x ^ x >> 16) * 0x85EBCA6B & 0xffffffff
    x = (x ^ x >> 13) * 0xC2B2AE35 & 0xffffffff
    return (x ^ x >> 16) % count


def retile(rows, solid=frozenset(), edges=None, bare=frozenset(), outside=frozenset(), keep=False):
    """The play rows with the room-edge seams gone (#236) and the blocks given faces (D114), every cell's emptiness
    unchanged (collision and `CollisionVisibilityTest` read it). A slab tile set into a floor (ground tops on both sides) becomes the
    floor's top. The lit walk edge is
    the "stand here" cue, so a drawn cell that is not in `solid` ((row, column) cells of the map's solid collision blocks) never carries
    it: a ground top there shows the soil body, a boulder or slope cell its back-rock variant (D112).
    Then every ground cell takes its tile from the drawn ground around it (past the map's sides and bottom is ground, as are the `outside` columns that belong to no room; above it air): a top with ground above it
    (a wall's foot) is soil, so the walk edge ends at the wall; a body cell with air below is the underside; a cell with air on its left
    shows the left face (shadow), on its right the right face (lit), on both the pillar; a body cell under a wall foot whose top-left or
    top-right neighbour is air carries the inner corner; the faces take a variant from `variant`, and
    other body cells a soil body by `variant` among those unlike their left and upper neighbours. In the `edges` columns ({column: side of the room}) the faces and one-tile pillar cells above the floor (the first row whose inner neighbour is ground)
    become rock (#547): a variant by `variant` unlike the one above, facing the room, the last one a foot. The `bare` columns are
    a cave's (`bare_cave`, last).
    `keep` is for a room's own map (#977): a tile already drawn stays where it is one of the variants its cell may take, the ground
    beyond the map's sides is open where the drawn edge tile shows an open side, and the `outside` columns (the neighbour's rock beside a
    room narrower than the view) stay as they are."""
    edges = edges or {}
    drawn = rows if keep else None
    rows = [list(r) for r in rows]
    height, width = len(rows), len(rows[0])
    for r, row in enumerate(rows):
        for c, gid in enumerate(row):
            if gid in SLAB and 0 < c < width - 1 and KIND.get(row[c - 1]) == 0 and KIND.get(row[c + 1]) == 0:
                row[c] = GROUND[0][1]   # a floating slab's tile set into a floor (forest-2, x 1520): the floor's own top
    if solid:
        for r, row in enumerate(rows):
            for c, gid in enumerate(row):
                if (r, c) in solid:
                    continue
                if gid in BACK_ROCK:
                    row[c] = BACK_ROCK[gid]
                elif KIND.get(gid) == 0:
                    row[c] = GROUND[1][1]
    kinds = [[KIND.get(gid) for gid in row] for row in rows]
    own = [c for c in range(width) if c not in outside]
    inside = own[0], own[-1]   # the room's first and last column

    def ground(r, c):   # past the map's sides and bottom, and in a stretch no room owns, the soil goes on; above its top is open air
        if 0 <= r < height and 0 <= c < width and kinds[r][c] is not None:
            return True
        if keep and 0 <= r < height and not inside[0] <= c <= inside[1]:
            return drawn[r][inside[c > inside[1]]] not in (OPEN_LEFT if c < inside[0] else OPEN_RIGHT)
        return r >= 0 and (not (r < height and 0 <= c < width) or c in outside)

    for r, row in enumerate(rows):
        for c, kind in enumerate(kinds[r]):
            if kind is None:
                continue
            if kind == 0 and ground(r - 1, c):
                kind = 1
            if kind == 1 and not ground(r + 1, c):
                kind = 2
            left, right = not ground(r, c - 1), not ground(r, c + 1)
            if kind == 0:
                row[c] = PILLAR_TOP if left and right else GROUND[0][0 if left else 2 if right else 1]
            elif kind == 1 and left and right:
                row[c] = PILLAR_BODY
            elif kind == 1 and (left or right):
                row[c] = pick(r, c, FACES[0 if left else 1], drawn)
            elif kind == 1:
                above = ground(r - 1, c)
                inner_l, inner_r = above and not ground(r - 1, c - 1), above and not ground(r - 1, c + 1)
                # a soil body unlike the cell on its left and the one above (both already final), so no two alike touch
                bodies = [v for v in BODY_VARIANTS if v != (row[c - 1] if c else 0) and v != (rows[r - 1][c] if r else 0)]
                row[c] = (INNER_ULR if inner_l and inner_r else INNER_UL if inner_l else INNER_UR if inner_r
                          else pick(r, c, bodies, drawn))
            else:
                row[c] = GROUND[kind][1 if left == right else 0 if left else 2]
    for c, inward in sorted(edges.items()):   # inward: +1 where the room lies to the right of the column (its first column), -1 to the left
        faces = ROCK_RIGHT if inward > 0 else ROCK_LEFT
        run = []
        for r, row in enumerate(rows):
            if 0 <= c + inward < width and kinds[r][c + inward] is not None:
                break   # the floor: from the first row whose inner neighbour is ground on, the column is soil, never rock or a foot
            if row[c] in FACES[0] + FACES[1] + (PILLAR_TOP, PILLAR_BODY):
                run.append(r)
        for r in run:
            if keep and drawn[r][c] in faces and (c in bare or drawn[r][c] != (drawn[r - 1][c] if r else 0)):
                rows[r][c] = drawn[r][c]
                continue
            above = rows[r - 1][c] if r else 0
            options = [v for v in faces if v != above]
            rows[r][c] = pick(r, c, options)
        if run:
            rows[run[-1]][c] = ROCK_FOOT[inward < 0]
    bare_cave(rows, bare, drawn)
    if keep:
        for c in outside:
            for r in range(height):
                rows[r][c] = drawn[r][c]
    return rows


def bare_cave(rows, columns, drawn=None):
    """The grass and moss out of a cave's `columns`, in place (#873): no cell changes between empty and drawn."""
    for r, row in enumerate(rows):
        for c in columns:
            gid = row[c]
            if gid in GROUND[0]:
                row[c] = pick(r, c, CAVE_LIP, drawn)
            elif gid in ROCK_FOOT:
                row[c] = CAVE_FOOT[ROCK_FOOT.index(gid)]
            elif gid in MOSSY_ROCK:
                row[c] = next(v for v in MOSSY_ROCK[gid] if not r or v != rows[r - 1][c])
            elif gid in (INNER_UL, INNER_UR, INNER_ULR):
                row[c] = CAVE_STONE[0]


def stone_floor(rows, columns, floors, drawn=None):
    """A cave's floor as bare stone, in place (#873): every drawn cell of `columns` from its floor row down that is not the lip,
    the room's bottom row and the bleed under it in the darker course. `floors` = {column: floor row}; nothing empty is filled."""
    for c in columns:
        for r in range(floors[c], len(rows)):
            if rows[r][c] and rows[r][c] not in CAVE_LIP:
                rows[r][c] = pick(r, c, CAVE_STONE, drawn) if r < pm.ROWS - 1 else CAVE_DEEP


def ceiling_cells(text):
    """{(column, row): depth in rows} of every cell of the solid blocks named `cave_rooms.CEILING`: a cave's low rock."""
    return {(c, r): rows for column, width, rows in cave_rooms.ceiling_blocks(text)
            for c in range(column, column + width) for r in range(rows)}


def lay_ceiling(rows, cells, drawn=None):
    """The ceiling's tiles over its cells, in place, after `retile` (which must not see them: a ceiling beside an end wall would
    turn the wall into soil): the dark course on top, bare stone, and the broken underside on its last row. The ceiling runs the
    whole width of the room, over the end walls, as the floor runs under them: a wall butts into it (`head`) and never crosses
    it, so the last row over a wall is plain stone."""
    for (c, r), depth in cells.items():
        under_wall = r == depth - 1 and (rows[depth][c] in ROCK_RIGHT + ROCK_LEFT + CAVE_HEAD)
        if under_wall:
            rows[depth][c] = CAVE_HEAD[rows[depth][c] in ROCK_LEFT + CAVE_HEAD[1:]]
        if r == depth - 1 and not under_wall:
            rows[r][c] = pick(r, c, CEILING_UNDER, drawn)
        else:
            rows[r][c] = pick(r, c, CAVE_STONE, drawn) if r else CAVE_DEEP


def solid_cells(text):
    """(row, column) of every cell a solid collision block covers (Platform and QuickSand are not ground to stand on)."""
    cells = set()
    for group in ET.fromstring(text).findall('objectgroup'):
        if group.get('name') != 'Collisions':
            continue
        ox, oy = float(group.get('offsetx', 0)), float(group.get('offsety', 0))
        for o in group.findall('object'):
            if o.get('type') in ('Platform', 'QuickSand'):
                continue
            x, y = float(o.get('x')) + ox, float(o.get('y')) + oy
            w, h = float(o.get('width', 0)), float(o.get('height', 0))
            for r in range(int(y // pm.TILE), int((y + h - 1) // pm.TILE) + 1):
                for c in range(int(x // pm.TILE), int((x + w - 1) // pm.TILE) + 1):
                    cells.add((r, c))
    return frozenset(cells)


def hanging_roots(text):
    """(column, rows) of every hanging root: the solid blocks named HANGING_ROOT."""
    return [(int(float(o.get('x'))) // pm.TILE, int(float(o.get('height'))) // pm.TILE)
            for o in ET.fromstring(text).iter('object') if o.get('name') == HANGING_ROOT]


def lay_roots(rows, roots):
    """The play rows with each root's tiles over its column and its side pieces beside it. The body must end on an `a` row, which
    the foot continues, so a root has an even number of rows, at least 4."""
    rows = [list(r) for r in rows]
    for c, height in roots:
        if height % 2 or height < len(ROOT_CROWN) + len(ROOT_BODY):
            raise ValueError(f'{HANGING_ROOT} at column {c}: {height} rows, needs an even number of at least 4')
        for r, crown in enumerate(ROOT_CROWN):
            rows[r][c - 1:c + 2] = crown
        for r in range(len(ROOT_CROWN), height - 1):
            side, piece = ROOT_SIDES.get(r, (0, 0))
            rows[r][c] = ROOT_JOINT[side] if side else ROOT_BODY[r % 2]
            if side:
                rows[r][c + side] = piece
        rows[height - 1][c] = ROOT_FOOT
    return rows


def edge_columns(text):
    """{column: +1 or -1} for the first (+1, the room lies to its right) and last (-1) column of every Room of the map: the end walls, drawn as rock."""
    cols = {}
    for o in ET.fromstring(text).iter('object'):
        if o.get('type') in ('Room', 'SideRoom'):   # a side room is a room (D205)
            first = int(float(o.get('x'))) // pm.TILE
            cols[first] = 1
            cols[first + int(float(o.get('width'))) // pm.TILE - 1] = -1
    return cols


def outside_columns(text):
    """The columns no Room of the map covers: the stretches left free for rooms to come (none in a map without rooms)."""
    root, inside = ET.fromstring(text), set()
    for o in root.iter('object'):
        if o.get('type') in ('Room', 'SideRoom'):
            first = int(float(o.get('x'))) // pm.TILE
            inside.update(range(first, first + int(float(o.get('width'))) // pm.TILE))
    return frozenset(range(int(root.get('width')))) - inside if inside else frozenset()


def play_layer(text, rows, below=None):
    """The play rows as they are drawn (blocks with faces, the roots, a cave's ceiling and stone floor) and under them the deep soil.
    `below`, the deep soil a room's own map has now, is given for such a map only: its valid tiles stay (`retile`, `keep`)."""
    keep, ceiling = below is not None, ceiling_cells(text)
    drawn = [list(r) for r in rows] if keep else None
    for c, r in ceiling:
        rows[r][c] = 0
    rows = lay_roots(retile(rows, solid_cells(text), edge_columns(text), cave_rooms.columns(text), outside_columns(text), keep), hanging_roots(text))
    lay_ceiling(rows, ceiling, drawn)
    bled = pm.play_bleed(rows, FOREST_FIRST_GID, below)    # the Background's buried bottom row and the deep soil rows below
    stone_floor(bled, cave_rooms.columns(text), cave_rooms.floors(text), drawn and drawn + below)
    return bled


def layer_rows(text, name):
    """(match, rows) of one tile layer, the text of its cells as group 2; None when the map has no such layer."""
    match = re.search(r'(<layer [^>]*name="%s"[^>]*>.*?<data encoding="csv">\s*)(.*?)(</data>)' % name, text, re.S)
    return match and (match, [[int(v) for v in line.strip().rstrip(',').split(',')] for line in match.group(2).strip().splitlines()])


def build_room(text, floor=False):
    """The text of a room's own map (#977) with its drawn layers laid again over its collisions: the play layer, `play-above`, `play-below` and a
    cave's rock. The room keeps what it owns as placed: its foreground, edited in Tiled, and its floor decor, which `floor` lays anew from the
    room's left edge (the pattern's start). The tilesets keep their first gids."""
    root = ET.fromstring(text)
    first = {Path(s.get('source')).stem: int(s.get('firstgid')) for s in root.findall('tileset')}
    for key in (k for k in sprites.TILESETS if label(k) in first):
        end = first[label(key)] + sprites.layout(key)[1]
        if any(first[label(key)] < other < end for other in first.values()):
            raise ValueError(f'the tileset {label(key)} has outgrown its room between the first gids of the map')
    bled = play_layer(text, background_rows(text)[1], layer_rows(text, 'play-below')[1])
    rows = bled[:pm.ROWS]
    drawn = {'Background': rows, 'play-above': pm.play_above(rows), 'play-below': bled[pm.ROWS:]}
    if cave_rooms.caves(text):
        key = 'forest/cave'
        info = (first[label(key)], sprites.layout(key)[0], sprites.blank_ids(key))
        drawn.update(zip(CAVE_LAYERS, cave_rooms.layers(text, lambda height: pm.Layer(info, len(rows[0]), height), variant)))
    if floor:
        key = 'forest/floor'
        drawn['floor-decor'] = floor_decor.layer_grid(text, rows, first[label(key)], sprites.layout(key)[0], sprites.blank_ids(key), sprites.SHEET_COLUMNS, len(rows))
    for name, grid in drawn.items():
        found = layer_rows(text, name)
        if found is None:
            raise ValueError(f'the map has no layer {name}: copy it from another room of its kind')
        text = text[:found[0].start(2)] + pm.csv(grid) + '\n' + text[found[0].end(2):]
    return text


def build(text, map_name='forest-1'):
    """The text of `map_name`.tmx with the parallax layers (re)written."""
    text = re.sub(r' ?<layer [^>]*name="(?:%s)"[^>]*>.*?</layer>\n?' % '|'.join(SCENERY), '', text, flags=re.S)
    text = re.sub(r' <objectgroup [^>]*name="foreground[^"]*"[^>]*>.*?</objectgroup>\n?', '', text, flags=re.S)
    text = re.sub(r' <tileset firstgid="\d+" source="parallax/[^"]*"/>\n', '', text)
    match, rows = background_rows(text)
    map_columns = len(rows[0])
    next_layer = max(int(v) for v in re.findall(r'<(?:layer|objectgroup) id="(\d+)"', text)) + 1
    next_object = max(int(v) for v in re.findall(r'<object id="(\d+)"', text)) + 1
    first, info, sets = FOREST_FIRST_GID + FOREST_TILES, {}, []
    for key in sprites.TILESETS:
        spots, count = sprites.layout(key)
        info[key] = (first, spots, sprites.blank_ids(key))
        sets.append(f' <tileset firstgid="{first}" source="parallax/{label(key)}.tsx"/>\n')
        first += count
    bled = play_layer(text, rows)
    rows = bled[:pm.ROWS]
    layers = []
    def layer(name, width, grid, attrs='', props=''):
        nonlocal next_layer
        extra = f'\n  <properties>{props}</properties>' if props else ''
        layers.append(f' <layer id="{next_layer}" name="{name}" width="{width}" height="{len(grid)}"{attrs}>{extra}\n'
                      f'  <data encoding="csv">\n{pm.csv(grid)}\n</data>\n </layer>\n')
        next_layer += 1
    for name, key, px, py, props, offset_y in pm.LAYERS:
        if key is None or key in sprites.COLLECTIONS or key == 'play-above':
            continue
        width = 64 if props.get('wrapx') else columns_for(px, map_columns)
        grid = pm.Layer(info[key], width, pm.layer_rows(key))
        pm.BUILDERS[key](grid)
        attrs = (f' parallaxx="{px}" parallaxy="{py}"' if px else ' parallaxx="0" parallaxy="0"') + (f' offsety="{offset_y}"' if offset_y else '')
        layer(name, width, grid.rows, attrs, ''.join(f'<property name="{k}" type="float" value="{v}"/>' for k, v in props.items()))
    scenery = '<property name="scenery" type="bool" value="true"/>'
    rock = cave_rooms.layers(text, lambda height: pm.Layer(info['forest/cave'], columns_for(1, map_columns), height), variant)
    if rock:   # over the forest layers, which stay in the file for the other rooms
        cave = f'<property name="{cave_rooms.PROPERTY}" type="bool" value="true"/>'
        for name, grid in zip(CAVE_LAYERS, rock):
            layer(name, len(grid[0]), grid, f' offsety="{-cave_rooms.ROWS_ABOVE * pm.TILE}"', scenery + cave)
    level = LEVELS[map_name]
    first_floor, floor_spots, floor_blank = info['forest/floor']   # mushrooms and sticks on the floors (D177)
    layer('floor-decor', map_columns, floor_decor.layer_grid(text, rows, first_floor, floor_spots, floor_blank,
                                                             sprites.SHEET_COLUMNS, len(rows), getattr(level, 'OUT_OF_TIER', frozenset()), getattr(level, 'CAVE_TURNS', None)), props=scenery)
    layer('play-above', map_columns, pm.play_above(rows), f' offsety="{-pm.PLAY_ABOVE * pm.TILE}"', scenery)
    layer('play-below', map_columns, bled[pm.ROWS:], f' offsety="{pm.ROOM_H}"', scenery)
    text = text[:match.start(2)] + pm.csv(rows) + '\n' + text[match.end(2):]
    first_info = info['forest/fg']
    groups = []
    rooms = MAPS[map_name]   # a cave room is in neither list: it has no foreground (#873)
    # every room's sharp group first, then every room's near group: the game draws a room's groups in file order
    for prefix, factor, placed in (('foreground-', pm.FG_FACTOR, rooms), (pm.NEAR_PREFIX, pm.NEAR_FACTOR, {r: LEVELS[map_name].NEAR[r] for r in rooms})):
        for room, pieces in placed.items():
            room_x = int(float(re.search(r'name="%s" type="(?:Room|SideRoom)" x="(\d+)"' % room, text).group(1)))
            objects, after = pm.foreground_xml(SimpleNamespace(foreground=pieces), first_info, next_object)
            next_object = after
            groups.append(f' <objectgroup id="{next_layer}" name="{prefix}{room}" parallaxx="{factor}" parallaxy="{factor}">\n'
                          f'  <properties><property name="roomx" type="float" value="{room_x}"/></properties>\n{objects}\n </objectgroup>\n')
            next_layer += 1
    anchor = '<tileset firstgid="1" source="ForestTerrain.tsx"/>\n'
    text = text.replace(anchor, anchor + ''.join(sets))
    here = text.index(' <layer id="', text.index(anchor))
    text = text[:here] + ''.join(layers) + text[here:]
    text = text.replace('</map>', ''.join(groups) + '</map>')
    text = re.sub(r' nextlayerid="\d+"', f' nextlayerid="{next_layer}"', text, count=1)
    text = re.sub(r' nextobjectid="\d+"', f' nextobjectid="{next_object}"', text, count=1)
    if 'parallaxoriginx' not in text:
        text = text.replace(' nextlayerid=', f' parallaxoriginx="{pm.VIEW[0] // 2}" parallaxoriginy="{pm.ORIGIN_Y + pm.VIEW[1] // 2}" nextlayerid=', 1)
    return text


def installed(path, floors=()):
    """What the installer writes into a shipped map: a long map's layers anew, a room's own map with what is drawn over its collisions laid
    again (`build_room`), its floor decor too when the room is in `floors`."""
    text = path.read_text(encoding='utf-8')
    return build_room(text, path.stem in floors) if tmx.is_room_map(path) else build(text, path.stem)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description='Install the Forest parallax layers into the maps.')
    parser.add_argument('--floor', nargs='+', default=(), metavar='ROOM', help='rooms with their own map whose floor decor is laid anew')
    floors = parser.parse_args().floor
    rooms = {path.stem for path in tmx.map_files() if tmx.is_room_map(path)}
    if set(floors) - rooms:
        parser.error(f'no room map named {", ".join(sorted(set(floors) - rooms))}')
    install_assets()
    for path in tmx.map_files():
        path.write_text(installed(path, floors), encoding='utf-8')
        print(path.relative_to(ROOT))
