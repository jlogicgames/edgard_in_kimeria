#!/usr/bin/env python3
"""Installs the parallax and terrain assets into the game (D108, #781) and lays the drawn layers of the forest's room maps.

    python3 tools/parallax_game.py                  # copy the assets and lay the drawn layers of every room map again
    python3 tools/parallax_game.py --floor ROOM     # the same, and lay the floor decor of that room anew

Idempotent (a second run changes nothing). It
- copies the exported parallax tilesets (`art/parallax/*/out`) to `assets/images/parallax/` and writes their `.tsx` files to
  `assets/tiles/parallax/` (image paths rewritten); each world's terrain sketch (`art/terrain/<world>/out/<World>Terrain.png`, `TERRAINS`)
  becomes `assets/images/Tileset/<World>Terrain.png` with its own `<World>Terrain.tsx`: `ForestTerrain` (its first 140 tiles at the tile
  ids of the retired third-party sheet), the play tileset of every forest map, and `SwampTerrain` (#781), whose
  moss and peat `swamp_rows` lays over the same plain ground;
- lays again what is drawn over a room's collisions (`build_room`), where a tile that is right already stays: the play layer (`retile`: block
  faces, D114), `play-above` (1 row, `offsety` -16) and `play-below` (the deep soil, 1 row, `offsety` = the room height; the bleed is what the
  camera top's 0 to 8 px range and the shake need, D111);
- gives every cave (`SideRoom` with `cave`, #873) its five layers of rock (`cave`, `cave-grain`, `cave-far`, `cave-face`, `cave-rock`, placed by
  `cave_rooms.py`) and the bare-stone walk edge;
- with `--floor`, lays `floor-decor` (the still mushrooms and sticks on the floors, placed by `floor_decor.py`, D177),
  and measures it as the contrast gate does: where a piece would leave the decor tier, the next one of the pattern is tried.
The room's foreground (`foreground-<room>`, `foreground-near-<room>`: tile objects relative to the room, edited in Tiled) and the world's distant
layers (`forest/backdrop.tmx`, D286) are never touched. Layers with a `parallaxx`/`parallaxy` attribute or the property `scenery` are scenery to the
game parser (it keeps them out of the play layer and of collision).
The game draws them with `world/ParallaxRenderer`; `python3 tools/parallax_mock.py --check --game` checks the foreground of every
room that has one against the map's objects (rule B, cover time, the middle of long rooms).
"""
import argparse
import re
import shutil
import xml.etree.ElementTree as ET
from pathlib import Path
from typing import NamedTuple
import cave_rooms
import check_contrast
import floor_decor
import parallax_mock as pm
import parallax_sprites as sprites
import terrain_sprites
import tmx

ROOT = Path(__file__).resolve().parents[1]
TILES = ROOT / 'assets/tiles'
IMAGES = ROOT / 'assets/images/parallax'
TERRAIN_IMAGES = ROOT / 'assets/images/Tileset'
TERRAINS = {world: f'{name}Terrain' for world, name in terrain_sprites.WORLDS.items()}   # world -> the play tileset of its maps, the terrain sketch: `<name>.tsx`, `<name>.png`
FOREST_FIRST_GID, FOREST_TILES = 1, 160          # ForestTerrain.tsx: the play tileset, the first of the map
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
EARTH = frozenset(GROUND[1] + GROUND[2] + GROUND[3] + BODY_VARIANTS + FACES[0] + FACES[1] + (INNER_UL, INNER_UR, INNER_ULR, PILLAR_BODY))   # soil without the grass: what takes the cap where it lies open (D295)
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
# The burrow of the two wolf dens (#995, terrain.grid `den-*`, docs/ART_DIRECTION.md "Den burrows"): packed earth where the stone cave has rock, in the
# sheet's eighth row. The walk edge is trodden clay with a root fringe, lit as the stone lip it replaces; there is no grass, as under the stone
# lip (D296), for a den has no sky. A `Kit` names the tiles a cave is built of, one for the stone and one for the burrow.
DEN_LIP, DEN_FOOT, DEN_EARTH, DEN_DEEP = (141, 142), (143, 144), (145, 146, 147), 148   # the feet in ROCK_FOOT's order (right, left)
DEN_CEILING, DEN_HEAD = (149, 150, 151, 152), (153, 154)                                # the underside of the ceiling; a wall's head, in CAVE_HEAD's order
DEN_WALL_RIGHT, DEN_WALL_LEFT = (155, 156), (157, 158)                                  # the faces of an end wall: air on the right (lit), air on the left (dark)
KIND.update({gid: 0 for gid in DEN_LIP})
KIND.update({gid: 1 for gid in DEN_FOOT + DEN_EARTH + DEN_HEAD + DEN_WALL_RIGHT + DEN_WALL_LEFT})
KIND[DEN_DEEP] = 3


# The Swamp's own ground (#781, art/terrain/swamp/terrain.grid): the ids of the plain ground, the faces, the slab, the boulder and the slope are the Forest's; its floor is one of two
# moss strips four tiles long and its earth a peat bank of 4 by 3 tiles, laid by the cell's place so the drawing runs across the tiles; details break its repeat. A root leaves the moss in the strip's second column.
# These tiles stand on ids that carry props, the ruin, the hanging root and the cave and den ceilings on the Forest's sheet: a Swamp map has none of those yet.
SWAMP_MOSS = ((113, 114, 115, 116), (121, 122, 123, 124))
SWAMP_PEAT = ((109, 110, 111, 112), (129, 130, 131, 132), (149, 150, 151, 152))
SWAMP_DETAILS = (((45, 46, 47, 48), (49, 50, 51, 91), (92, 93, 94, 95)), ((96, 99, 100, 117), (118, 119, 120, 125), (126, 127, 128, 97)))   # the same tiles with a pit, a rootlet, stones
SWAMP_PLAIN_IN = 4   # of this many peat tiles two stay plain and one takes each of the two details
SWAMP_ROOT_ON, SWAMP_ROOT_END, SWAMP_ROOT_COLUMN = (133, 134, 135), (136, 137, 138), 1   # by the peat's row
SWAMP_ROOT_TILES = 3   # the longest root
# A wall is the side of the same bank: a face taller than SWAMP_FACE_ROWS (an end wall, a high step) takes six tiles in one of four orders, and one that stands on a floor
# ends in the floor's moss climbing it. In the Forest the ids of the first three are the rock of the end walls, which a Swamp room has none of.
SWAMP_WALL = ((2, 3, 4, 30, 31, 32), (6, 7, 8, 40, 41, 60))   # air on the right, air on the left
SWAMP_ORDERS = ((0, 1, 2, 3, 4, 5), (0, 4, 1, 2, 3, 5), (0, 3, 1, 2, 4, 5), (0, 3, 4, 1, 2, 5))   # 1 runs on into 2 and 5 into 0
SWAMP_FACE_ROWS = 3
SWAMP_FACE = tuple({*wall, foot, *faces} for wall, foot, faces in zip(SWAMP_WALL, ROCK_FOOT, FACES[::-1]))   # every tile of a face, by its side
SWAMP_TOPS = {GROUND[0][1]} | {gid for strip in SWAMP_MOSS for gid in strip}
SWAMP_BODIES = {GROUND[1][1], *BODY_VARIANTS, *SWAMP_ROOT_ON, *SWAMP_ROOT_END} | {gid for bank in (SWAMP_PEAT,) + SWAMP_DETAILS for row in bank for gid in row}
SWAMP_PLAIN = {gid: GROUND[0][1] for gid in SWAMP_TOPS} | {gid: GROUND[1][1] for gid in SWAMP_BODIES}
SWAMP_PLAIN |= {gid: faces[0] for wall, foot, faces in zip(SWAMP_WALL, ROCK_FOOT, FACES[::-1]) for gid in (*wall, foot)}


class Kit(NamedTuple):
    """The tiles a cave room is built of: the lip, the feet, the floor body, the course below it, the ceiling's underside, the wall heads, all wall faces and those
    with air on the left."""
    lip: tuple
    foot: tuple
    stone: tuple
    deep: int
    ceiling: tuple
    head: tuple
    wall: tuple
    left: tuple
    roof: tuple = ()   # a woven ceiling: the row over its underside, which with the underside is laid by the column, so the weave runs on over walls too


STONE_KIT = Kit(CAVE_LIP, CAVE_FOOT, CAVE_STONE, CAVE_DEEP, CEILING_UNDER, CAVE_HEAD, ROCK_RIGHT + ROCK_LEFT + CAVE_HEAD, ROCK_LEFT + CAVE_HEAD[1:])
EARTH_KIT = Kit(DEN_LIP, DEN_FOOT, DEN_EARTH, DEN_DEEP, DEN_CEILING, DEN_HEAD, DEN_WALL_RIGHT + DEN_WALL_LEFT + DEN_HEAD, DEN_WALL_LEFT + DEN_HEAD[1:])
# A beaver's lodge (D355, art/terrain/swamp/terrain.grid `lodge-*`) on the Swamp's sheet: a lip of trodden clay, clay with sticks and now and then a cobble, a roof of laid sticks.
# The lip, the feet, the heads and the walls stand on the burrow's ids, the clay and the deep course on the stone cave's.
LODGE_EARTH, LODGE_COBBLES = (59, 68, 98), (88, 89)
LODGE_KIT = Kit(DEN_LIP, DEN_FOOT, LODGE_EARTH * 3 + LODGE_COBBLES, CAVE_DEEP, (105, 106, 107, 108), DEN_HEAD, EARTH_KIT.wall, EARTH_KIT.left, (145, 146, 147, 148))
TERRAIN_TSX_TEXT = ('<?xml version="1.0" encoding="UTF-8"?>\n<tileset version="1.10" tiledversion="1.11.2" name="{name}" '
                    'tilewidth="16" tileheight="16" tilecount="160" columns="20">\n'
                    ' <image source="../images/Tileset/{name}.png" width="320" height="128"/>\n</tileset>\n')
CAVE_LAYERS = ('cave', 'cave-grain', 'cave-far', 'cave-face', 'cave-rock')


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
    for world, name in TERRAINS.items():
        shutil.copyfile(terrain_sprites.TERRAIN / world / 'out' / f'{name}.png', TERRAIN_IMAGES / f'{name}.png')
        (TILES / f'{name}.tsx').write_text(TERRAIN_TSX_TEXT.format(name=name), encoding='utf-8')


def pick(r, c, options, drawn):
    """One of `options` for the cell: the tile already `drawn` there when it is one of them, else the one `variant` fixes."""
    return drawn[r][c] if drawn[r][c] in options else options[variant(r, c, len(options))]


def swamp_rows(rows):
    """The rows `retile` laid, with the Swamp's moss and peat for each floor top and soil body, fixed by the cell's place. Under every second strip of moss
    or so a root runs down, one to `SWAMP_ROOT_TILES` tiles long. `swamp_plain` takes them back before `retile` lays a map again."""
    plain, rows = [[SWAMP_PLAIN.get(gid) for gid in row] for row in rows], [list(row) for row in rows]
    top, body = GROUND[0][1], GROUND[1][1]
    length = [0] * len(rows[0])   # of the root in each column so far
    for r, row in enumerate(rows):
        for c in range(len(row)):
            if plain[r][c] == top:
                row[c] = SWAMP_MOSS[variant(r, c // 4, 2)][c % 4]
            elif plain[r][c] == body:
                detail = variant(r, c, SWAMP_PLAIN_IN)
                row[c] = (SWAMP_DETAILS[detail] if detail < len(SWAMP_DETAILS) else SWAMP_PEAT)[r % 3][c % 4]
                above = rows[r - 1][c] if r else 0
                if above in SWAMP_ROOT_ON or above == SWAMP_MOSS[0][SWAMP_ROOT_COLUMN]:   # the longest tuft, where a root may come out
                    room = r + 1 < len(rows) and plain[r + 1][c] == body
                    length[c] = length[c] + 1 if above in SWAMP_ROOT_ON else 1
                    row[c] = (SWAMP_ROOT_ON if room and length[c] < SWAMP_ROOT_TILES and variant(r, c, 3) else SWAMP_ROOT_END)[r % 3]
    swamp_walls(rows)
    return rows


def swamp_wall(r, c, side):
    """The wall tile of the cell, row -1 (over the room's top) too: the six tiles in the order of the cell's place."""
    length = len(SWAMP_WALL[side])
    return SWAMP_WALL[side][SWAMP_ORDERS[variant(r // length, c, len(SWAMP_ORDERS))][r % length]]


def swamp_walls(rows):
    """The faces of `rows`, in place: the foot where one stands on a floor (an inner corner under it), the wall's tiles where it is tall."""
    corners = {INNER_UR, INNER_ULR}, {INNER_UL, INNER_ULR}
    for side, faces in enumerate(SWAMP_FACE):
        for c in range(len(rows[0])):
            run = []
            for r in range(len(rows) + 1):
                if r < len(rows) and rows[r][c] in faces:
                    run.append(r)
                    continue
                if len(run) > SWAMP_FACE_ROWS:
                    for k in run:
                        rows[k][c] = swamp_wall(k, c, side)
                if run and r < len(rows) and rows[r][c] in corners[side]:
                    rows[run[-1]][c] = ROCK_FOOT[side]
                run = []


def swamp_above(above, rows):
    """`play-above` with each wall of the Swamp going on over the room's top in its own order."""
    return [[next((swamp_wall(k - len(above), c, side) for side, wall in enumerate(SWAMP_WALL) if rows[0][c] in wall), gid) for c, gid in enumerate(row)]
            for k, row in enumerate(above)]


def swamp_plain(rows):
    """The rows with every Swamp variant back to the plain top or body `retile` knows."""
    return [[SWAMP_PLAIN.get(gid, gid) for gid in row] for row in rows]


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


def retile(rows, solid=frozenset(), edges=None, bare=frozenset(), outside=frozenset(), aside=frozenset(), burrow=frozenset(), kit=EARTH_KIT):
    """The play rows with the room-edge seams gone (#236) and the blocks given faces (D114), every cell's emptiness
    unchanged (collision and `CollisionVisibilityTest` read it). A slab tile set into a floor (ground tops on both sides) becomes the
    floor's top. The lit walk edge is
    the "stand here" cue, so a drawn cell that is not in `solid` ((row, column) cells of the map's solid collision blocks) never carries
    it: a ground top there shows the soil body, a boulder or slope cell its back-rock variant (D112).
    Then every ground cell takes its tile from the drawn ground around it (past the map's sides and bottom is ground, as are the `outside` columns that belong to no room; above it air): a top with ground above it
    (a wall's foot) is soil, so the walk edge ends at the wall; a body cell with air below is the underside; a cell with air on its left
    shows the left face (shadow), on its right the right face (lit), on both the pillar; a top beside a slab piece with no end towards it runs on into it (#1271); a body cell under a wall foot whose top-left or
    top-right neighbour is air carries the inner corner; the faces take a variant from `variant`, and
    other body cells a soil body by `variant` among those unlike their left and upper neighbours. In the `edges` columns ({column: side of the room}) the faces and one-tile pillar cells above the floor (the first row whose inner neighbour is ground)
    become rock (#547): a variant by `variant` unlike the one above, facing the room, the last one a foot. The `bare` columns are
    a cave's (`bare_cave`, last; a wolf den's `burrow` columns, a subset of them, take `burrow_cave` instead). The `aside` cells are drawn by a layer of play tiles beside the columns (`aside_cells`): ground for their neighbours, and they stay empty here.
    A tile already drawn stays where it is one of the variants its cell may take, the ground beyond the map's sides is open where the drawn
    edge tile shows an open side, and the `outside` columns (the rock beside a room narrower than the view) stay as they are."""
    edges = edges or {}
    drawn, rows = rows, [list(r) for r in rows]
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
        if (r, c) in aside or 0 <= r < height and 0 <= c < width and kinds[r][c] is not None:
            return True
        if 0 <= r < height and not inside[0] <= c <= inside[1]:
            return drawn[r][inside[c > inside[1]]] not in (OPEN_LEFT if c < inside[0] else OPEN_RIGHT)
        return r >= 0 and (not (r < height and 0 <= c < width) or c in outside)

    tops = [(r, c) for r, c in solid if (r - 1, c) not in solid and c not in outside and 0 <= r < height and 0 <= c < width]
    hollow = hollows(rows, kinds, [(r, c) for r, c in tops if c not in bare])
    # rock painted in mid-room turns to soil below, so it is earth too; an end wall stays rock
    earth = [(r, c) for r, c in tops if rows[r][c] in EARTH or kinds[r][c] and c not in edges]
    grass(rows, kinds, [(r, c) for r, c in earth if c not in bare and (r < height - 1 or c not in hollow)], ground)
    for r, c in earth:   # a cave's open top, painted as soil or as stone, is a top like any other: `bare_cave` gives it the lip (D296)
        if c in bare and r and not ground(r - 1, c):
            kinds[r][c] = 0
    for r, row in enumerate(rows):
        for c, kind in enumerate(kinds[r]):
            if kind is None:
                continue
            if kind == 0 and ground(r - 1, c):
                kind = 1
            if kind == 1 and not ground(r + 1, c):
                kind = 2
            left, right = not ground(r, c - 1), not ground(r, c + 1)
            if kind == 0:   # a top beside a slab piece with no end towards it runs into it (#1271); a slab that shows an end there stays apart
                left, right = left and not (c and row[c - 1] in SLAB[:2]), right and not (c + 1 < width and row[c + 1] in SLAB[1:])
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
                row[c] = SLAB[1] if r == height - 1 and c in hollow else GROUND[kind][1 if left == right else 0 if left else 2]
    for c, inward in sorted(edges.items()):   # inward: +1 where the room lies to the right of the column (its first column), -1 to the left
        faces = ROCK_RIGHT if inward > 0 else ROCK_LEFT
        run = []
        for r, row in enumerate(rows):
            if 0 <= c + inward < width and kinds[r][c + inward] is not None:
                if c in bare:
                    continue   # a ledge of a cave may meet its end wall, which is rock again under it (D296)
                break   # the floor: from the first row whose inner neighbour is ground on, the column is soil, never rock or a foot
            if row[c] in FACES[0] + FACES[1] + (PILLAR_TOP, PILLAR_BODY):
                run.append(r)
        for r in run:
            if drawn[r][c] in faces and (c in bare or drawn[r][c] != (drawn[r - 1][c] if r else 0)):
                rows[r][c] = drawn[r][c]
                continue
            above = rows[r - 1][c] if r else 0
            options = [v for v in faces if v != above]
            rows[r][c] = options[variant(r, c, len(options))]
        if run:
            rows[run[-1]][c] = ROCK_FOOT[inward < 0]
    bare_cave(rows, bare - burrow, drawn)
    burrow_cave(rows, burrow, drawn, kit)
    for c in outside:
        for r in range(height):
            rows[r][c] = drawn[r][c]
    return rows


def grass(rows, kinds, cells, ground):
    """Grass on every open top (D295), in place: each of `cells` (solid earth, nothing solid on it) with air above it becomes a top, and one with air
    below it too a piece of the floating slab, whose end beside a wall has no corner. One tile over a gap between two tops is the floor going on.
    The room's top row is no top: what is drawn there goes on upward."""
    open_tops = [(r, c) for r, c in cells if r and not ground(r - 1, c)]
    hanging = {(r, c) for r, c in open_tops if not ground(r + 1, c)}
    slab = [(r, c, SLAB[0 if not ground(r, c - 1) else 2 if not ground(r, c + 1) else 1]) for r, c in hanging]
    for r, c in open_tops:
        kinds[r][c] = 0
    floor = {(r, c) for r, c in open_tops if (r, c) not in hanging}
    for r, c, gid in slab:
        if not {(r, c - 1), (r, c + 1)} <= floor:
            rows[r][c], kinds[r][c] = gid, None


def hollows(rows, kinds, cells):
    """The columns of the last row whose solid `cells` are the floor of a hollow between buried soil, marked as buried too: the dark underside of the
    slab's middle goes on in the soil beside it, where a top's light soil would show as a patch (D295)."""
    last, found = len(rows) - 1, set()
    for c in sorted(c for r, c in cells if r == last and 0 < c < len(rows[0]) and kinds[last - 1][c] is None and rows[last][c]):
        if c - 1 in found or kinds[last][c - 1] == 3:
            found.add(c)
            kinds[last][c] = 3
    return found


def bare_cave(rows, columns, drawn):
    """The grass, the moss and the soil out of a cave's `columns`, in place (#873, D296): every top is the lip and what lies under it bare stone, its
    sides square as at a pit. No cell changes between empty and drawn."""
    for r, row in enumerate(rows):
        for c in columns:
            gid = row[c]
            if gid in GROUND[0] + (PILLAR_TOP,):
                row[c] = pick(r, c, CAVE_LIP, drawn)
            elif gid in ROCK_FOOT:
                row[c] = CAVE_FOOT[ROCK_FOOT.index(gid)]
            elif gid in MOSSY_ROCK:
                row[c] = next(v for v in MOSSY_ROCK[gid] if not r or v != rows[r - 1][c])
            elif gid in EARTH:
                row[c] = pick(r, c, CAVE_STONE, drawn)


def burrow_cave(rows, columns, drawn, kit=EARTH_KIT):
    """The grass, the moss and the soil out of a wolf den's `columns`, in place (#995): every top is the lip of trodden clay, the end walls are earth, their feet
    and the soil under the lip packed earth, all of `kit` (a beaver's lodge has its own, D355). No cell changes between empty and drawn (the same walk as `bare_cave`)."""
    for r, row in enumerate(rows):
        for c in columns:
            gid = row[c]
            if gid in GROUND[0] + (PILLAR_TOP,):
                row[c] = pick(r, c, kit.lip, drawn)
            elif gid in ROCK_FOOT:
                row[c] = kit.foot[ROCK_FOOT.index(gid)]
            elif gid in ROCK_RIGHT + ROCK_LEFT:
                faces = [v for v in kit.wall if v not in kit.head and (v in kit.left) == (gid in ROCK_LEFT)]
                row[c] = next(v for v in faces if not r or v != rows[r - 1][c])
            elif gid in EARTH:
                row[c] = pick(r, c, kit.stone, drawn)


def stone_floor(rows, columns, floors, drawn, burrow=frozenset(), earth=EARTH_KIT):
    """A cave's floor as bare stone (a wolf den's `burrow` columns as packed earth), in place (#873, #995): every drawn cell of `columns` from its floor row down that is
    not the lip, the room's bottom row and the bleed under it in the darker course. `floors` = {column: floor row}; nothing empty is filled."""
    for c in columns:
        kit = earth if c in burrow else STONE_KIT
        for r in range(floors[c], len(rows)):
            if rows[r][c] and rows[r][c] not in kit.lip:
                rows[r][c] = pick(r, c, kit.stone, drawn) if r < len(rows) - pm.BLEED_ROWS - 1 else kit.deep


def ceiling_cells(text):
    """{(column, row): depth in rows} of every cell of the solid blocks named `cave_rooms.CEILING`: a cave's low rock. Under a step of a tall cave's
    ceiling (#981) the depth is the step's: the column is drawn as one block down to its underside."""
    cells = {}
    for column, width, rows in cave_rooms.ceiling_blocks(text):
        for c in range(column, column + width):
            for r in range(rows):
                cells[c, r] = max(cells.get((c, r), 0), rows)
    return cells


def lay_ceiling(rows, cells, drawn, burrow=frozenset(), earth=EARTH_KIT):
    """The ceiling's tiles over its cells, in place, after `retile` (which must not see them: a ceiling beside an end wall would
    turn the wall into soil): the dark course on top, bare stone, and the broken underside on its last row. The ceiling runs the
    whole width of the room, over the end walls, as the floor runs under them: a wall butts into it (`head`) and never crosses
    it, so the last row over a wall is plain stone. The ceiling of a wolf den's `burrow` columns is packed earth with a fringe of root hairs (#995)."""
    for (c, r), depth in cells.items():
        kit = earth if c in burrow else STONE_KIT
        under_wall = r == depth - 1 and (rows[depth][c] in kit.wall)
        if under_wall:
            rows[depth][c] = kit.head[rows[depth][c] in kit.left]
        under_partition = r == depth - 1 and rows[depth][c] in kit.stone   # a partition inside a maze hangs from the ceiling: no broken underside crosses it (#1097)
        if kit.roof and r:
            rows[r][c] = (kit.ceiling if r == depth - 1 else kit.roof)[c % len(kit.roof)]
        elif r == depth - 1 and not under_wall and not under_partition:
            rows[r][c] = pick(r, c, kit.ceiling, drawn)
        else:
            rows[r][c] = pick(r, c, kit.stone, drawn) if r else kit.deep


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


def aside_cells(text):
    """(row, column) of every empty play cell that a layer of play tiles beside the columns reaches into: a `play-*` layer with an `offsetx`, which draws
    blocks off the 16 px columns where they are (D297, D299). Its tiles are typed in the map; the installer only reads them."""
    cells = set()
    for layer in ET.fromstring(text).findall('layer'):
        ox, oy = int(layer.get('offsetx', 0)), int(layer.get('offsety', 0))
        if not layer.get('name').startswith('play-') or not ox:
            continue
        for r, row in enumerate(layer_rows(text, layer.get('name'))[1]):
            for c, gid in enumerate(row):
                x, y = c * pm.TILE + ox, r * pm.TILE + oy
                if gid:
                    cells.update((y // pm.TILE, at // pm.TILE) for at in (x, x + pm.TILE - 1))
    drawn = background_rows(text)[1]
    return frozenset((r, c) for r, c in cells if not drawn[r][c])


def hanging_roots(text):
    """(column, top row, rows) of every hanging root: the solid blocks named HANGING_ROOT. A root hangs from the room top (top row 0) or
    from the soil overhang that ends at its top row (#1009)."""
    return [(int(float(o.get('x'))) // pm.TILE, int(float(o.get('y'))) // pm.TILE, int(float(o.get('height'))) // pm.TILE)
            for o in ET.fromstring(text).iter('object') if o.get('name') == HANGING_ROOT]


def lay_roots(rows, roots):
    """The play rows with each root's tiles over its column and its side pieces beside it. The body must end on an `a` row, which
    the foot continues, so a root has an even number of rows, at least 4. A root under an overhang (top row over 0) starts its three upper roots at the overhang's
    underside, where they enter the soil."""
    rows = [list(r) for r in rows]
    for c, top, height in roots:
        if height % 2 or height < len(ROOT_CROWN) + len(ROOT_BODY):
            raise ValueError(f'{HANGING_ROOT} at column {c}: {height} rows, needs an even number of at least 4')
        for r, crown in enumerate(ROOT_CROWN):
            rows[top + r][c - 1:c + 2] = crown
        for r in range(len(ROOT_CROWN), height - 1):
            side, piece = ROOT_SIDES.get(r, (0, 0))
            rows[top + r][c] = ROOT_JOINT[side] if side else ROOT_BODY[r % 2]
            if side:
                rows[top + r][c + side] = piece
        rows[top + height - 1][c] = ROOT_FOOT
    return rows


def lay_overhangs(above, rows, roots):
    """`play-above` with the soil of each overhang a root hangs from (top row over 0) going on over the room top, as a wall's does (#1009):
    the overhang's top row repeats, never the root's body, which the column's own period would pick."""
    above = [list(r) for r in above]
    for c, top, _ in roots:
        if top:
            for k in range(len(above)):
                above[k][c - 1:c + 2] = rows[0][c - 1:c + 2]
    return above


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


def swamp(text):
    """Is the map drawn from the Swamp's sheet?"""
    return tmx.play_sheet(ET.fromstring(text)) == TERRAINS['swamp']


def play_layer(text, rows, below):
    """The play rows as they are drawn (blocks with faces, the roots, a cave's ceiling and stone floor) and under them the deep soil.
    `below` is the deep soil the map has now: its valid tiles stay."""
    wet = swamp(text)
    rows = swamp_plain(rows) if wet else rows
    ceiling, drawn = ceiling_cells(text), [list(r) for r in rows]
    for c, r in ceiling:
        rows[r][c] = 0
    cave, burrow = cave_rooms.columns(text), cave_rooms.packed_columns(text)
    kit = LODGE_KIT if cave_rooms.lodges(text) else EARTH_KIT
    rows = lay_roots(retile(rows, solid_cells(text), edge_columns(text), cave, outside_columns(text), aside_cells(text), burrow, kit), hanging_roots(text))
    lay_ceiling(rows, ceiling, drawn, burrow, kit)
    rows = swamp_rows(rows) if wet else rows
    bled = pm.play_bleed(rows, FOREST_FIRST_GID, below)    # the Background's buried bottom row and the deep soil rows below
    stone_floor(bled, cave, cave_rooms.floors(text), drawn + below, burrow, kit)
    return bled


def layer_rows(text, name):
    """(match, rows) of one tile layer, the text of its cells as group 2; None when the map has no such layer."""
    match = re.search(r'(<layer [^>]*name="%s"[^>]*>.*?<data encoding="csv">\s*)(.*?)(</data>)' % name, text, re.S)
    return match and (match, [[int(v) for v in line.strip().rstrip(',').split(',')] for line in match.group(2).strip().splitlines()])


def build_room(text, floor=False, folder=TILES / 'forest'):
    """The text of a room map with its drawn layers laid again over its collisions: the play layer, `play-above`, `play-below` and a
    cave's rock. The room keeps what it owns as placed: its foreground, edited in Tiled, and its floor decor, which `floor` lays anew from the
    room's left edge (the pattern's start), over the backdrop of the world's `folder`. The tilesets keep their first gids."""
    root = ET.fromstring(text)
    first = {Path(s.get('source')).stem: int(s.get('firstgid')) for s in root.findall('tileset')}
    for key in (k for k in sprites.TILESETS if label(k) in first):
        end = first[label(key)] + sprites.layout(key)[1]
        if any(first[label(key)] < other < end for other in first.values()):
            raise ValueError(f'the tileset {label(key)} has outgrown its room between the first gids of the map')
    bled = play_layer(text, background_rows(text)[1], layer_rows(text, 'play-below')[1])
    rows = bled[:len(bled) - pm.BLEED_ROWS]   # the room's rows (23 for every room but a tall cave, #981) and the deep soil under them
    above = lay_overhangs(pm.play_above(rows), rows, hanging_roots(text))
    drawn = {'Background': rows, 'play-above': swamp_above(above, rows) if f'{TERRAINS["swamp"]}.tsx' in text else above, 'play-below': bled[len(rows):]}
    look = cave_rooms.look_of(text)
    if cave_rooms.caves(text):
        key = look.tileset
        info = (first[label(key)], sprites.layout(key)[0], sprites.blank_ids(key))
        drawn.update(zip(CAVE_LAYERS, cave_rooms.layers(text, lambda height: pm.Layer(info, len(rows[0]), height), variant)))
    for name, grid in drawn.items():
        text = with_layer(text, name, grid)
    return lay_floor(text, rows, look.tileset if cave_rooms.family(look) is cave_rooms.BURROW else f'{folder.name}/floor', first, folder) if floor else text


def with_layer(text, name, grid):
    found = layer_rows(text, name)
    if found is None:
        raise ValueError(f'the map has no layer {name}: copy it from another room of its kind')
    return text[:found[0].start(2)] + pm.csv(grid) + '\n' + text[found[0].end(2):]


def lay_floor(text, rows, key, first, folder):
    """The room map with its floor decor laid anew (the pieces of tileset `key`: the forest's floor, or the wolf dens' bones), once more as long as the
    contrast gate refuses a piece where it stands."""
    refused = set()
    rows = swamp_plain(rows) if swamp(text) else rows   # the Forest's ids of trees and fungi are peat here
    while True:
        text = with_layer(text, 'floor-decor', floor_decor.layer_grid(text, rows, first[label(key)], sprites.layout(key)[0], sprites.blank_ids(key),
                                                                     sprites.SHEET_COLUMNS, len(rows), refused))
        found = check_contrast.floor_out_of_tier('floor-decor', tmx.parse(text, folder))
        if not found:
            return text
        refused |= {(piece, x // pm.TILE, y // pm.TILE) for piece, x, y in found}


def installed(path, floors=()):
    """What the installer writes into a shipped map: what is drawn over its collisions laid again, its floor decor too when the room is in `floors`."""
    return build_room(path.read_text(encoding='utf-8'), path.stem in floors, path.parent)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description='Install the Forest parallax layers into the maps.')
    parser.add_argument('--floor', nargs='+', default=(), metavar='ROOM', help='rooms whose floor decor is laid anew')
    floors = parser.parse_args().floor
    rooms = {path.stem for path in tmx.map_files()}
    if set(floors) - rooms:
        parser.error(f'no room map named {", ".join(sorted(set(floors) - rooms))}')
    install_assets()
    for path in tmx.map_files():
        path.write_text(installed(path, floors), encoding='utf-8')
        print(path.relative_to(ROOT))
