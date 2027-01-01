#!/usr/bin/env python3
"""Where the rock of a cave side room goes (#873): the `cave`, `cave-grain`, `cave-far`, `cave-face` and `cave-rock` tile layers of a forest map.

A room is a cave when its `SideRoom` object carries the bool property `cave`. The pieces are typed in
art/parallax/forest/cave.grid; this module only decides their places and copies tile ids, and tools/parallax_game.py writes the
five layers into the maps (docs/ART_DIRECTION.md, "Cave side rooms").

`cave` is the back wall: opaque, over the room's columns and one more on each side (the screen shake), a gradient from near black
at the floor to a lighter top. `cave-grain` is the rock's fine grain. `cave-far` is the far columns and stalactites. `cave-face` is the rock's features on the wall: the large and medium ones typed per room, small cracks and stones scattered between. `cave-rock` is the fourth side: the roof mass and its horns, the buttress down each side wall and the stalagmite mounds.
Nothing is solid, and the roof and the sides stay out of reach by a rule read from the map: at every x their lower edge is at
least HEADROOM px above the hero's head at the top of a jump from any surface within STEP_OUT px (a running platform's surface
along its whole travel, at its highest), and FLIER_CLEAR px above the top
of any flier's route there, sloping away from such a spot at SLOPE px per px. The mounds stand on the floor in the back plane, the
hero walks in front of them.
"""
import xml.etree.ElementTree as ET
from typing import NamedTuple

TILE = 16
PROPERTY = 'cave'          # the SideRoom property, and the property of the five layers
BURROW_PROPERTY = 'burrow'   # the SideRoom property of a wolf den (#995): its cave is an earthen burrow, not stone (docs/ART_DIRECTION.md, "Den burrows")
LODGE_PROPERTY = 'lodge'     # the SideRoom property of a beaver's lodge (D355): a wall of sticks and clay (docs/ART_DIRECTION.md, "Beaver's lodges (D355)")
ROWS_ABOVE = 1             # layer rows over the room's top: the camera's top moves 0 to 8 px, plus the shake
BLEED = 1                  # back-wall columns past each side of the room: the shake
BODY = 28                  # the hero's body (D166)
APEX = 77                  # how high a jump rises (JumpFrameRateTest: 76.97 px)
HEADROOM = 12              # rock over the hero's highest head
STEP_OUT = 28              # a surface's reach, grown on each side
FLIER_CLEAR = 24           # rock over a flier's route
SLOPE = 1.1                # px of height the rock may regain per px away from what binds it
DEEPEST = 104              # the back roof's lowest edge under the ceiling where nothing binds it (a buttress runs lower, to its `sides` depth)
CEILING = 'cave-ceiling'   # the name of the solid block that lowers a cave's roof (the author, 2026-12-07); a second one may hang under the first, a step (#981)
ONE_SCREEN_ROWS = 23       # the room tile rows of a cave one screen high (368 px); a taller one (#981) stretches what is typed for them (`extra_rows`)
FLIERS = frozenset(('Bat', 'FlyingBeetle', 'MosquitoSwarm'))
PLATFORM = 'Escalator'     # a running platform: a surface the hero jumps off anywhere along its travel
PLATFORM_UNIT = 32         # px of travel per unit of its offNeg / offPos (Escalator.java; a flier's unit is TILE)
FALLING = 'FallingPlatform'  # a rotten log or branch: it only ever drops from where it is authored, so its resting top is the highest it reaches
CARRIERS = frozenset(('BossLift',))   # other surfaces that move: the rule does not read their travel, so no cave takes one yet
LINTEL_PX = 11             # the opaque depth of the `lintel` piece
SIDE_PX, SIDE_POWER = 78, 1.2   # a buttress is SIDE_PX thick at the top and thins to nothing at its room's `sides` depth
BANDS = 18                 # the wall's gradient has a piece for each of this many room tile rows; deeper rows take `band-deep`
FACES = {'seam-a': (6, 1), 'seam-b': (5, 2), 'seam-c': (4, 1), 'fissure-a': (2, 4), 'fissure-b': (2, 3), 'crack-l': (3, 5),
         'rock-m1': (2, 2), 'rock-m2': (3, 2), 'rock-m3': (2, 1), 'rock-m4': (2, 2), 'rock-m5': (2, 2), 'rock-m6': (2, 1), 'rock-m7': (2, 1),
         'rock-m8': (2, 2), 'crack-m1': (1, 2), 'crack-m2': (2, 2), 'crack-m3': (1, 2), 'rock-l1': (4, 3), 'rock-l2': (5, 3)}   # tiles
# The medium things strewn over the wall around the typed ones; stones and cracks take turns.
STONES = tuple(f'rock-m{k}' for k in range(1, 9))
CRACKS = ('fissure-a', 'crack-m1', 'fissure-b', 'crack-m2', 'seam-c', 'crack-m3')
STREW_COLUMNS, STREW_ROWS = 4, 4       # one medium thing is tried in every block of this many cells
STREW_TOP, STREW_BOTTOM = 6, 18        # room tile rows they stand in (under the roof, over the floor); a taller cave's go on by its extra rows (`extra_rows`)
STREW_APART = (9, 5)                   # columns and rows within which the same medium piece never stands twice
FAR = {'column': (3, 19), 'drop-long': (3, 9), 'drop-a': (2, 5), 'drop-b': (1, 4), 'spire-a': (2, 6), 'spire-b': (3, 4), 'spire-c': (1, 4)}
GRAINS = 16                # the pieces of the rock's fine grain, `grain-00` on: one to every wall cell
# The small things, scattered over the wall between the typed ones: (piece, rows), all one column wide. Cracks and stones take turns.
VEINS = (('vein-a', 1), ('vein-b', 1), ('vein-c', 1), ('vein-d', 1), ('vein-e', 1), ('vein-f', 1), ('vein-g', 2), ('vein-h', 2), ('vein-i', 2))
PEBBLES = tuple((f'pebble-{k}', 1) for k in 'abcdefgh')
SCATTER_COLUMNS, SCATTER_ROWS = 2, 2   # one small thing is tried in every block of this many cells
SCATTER_TOP, SCATTER_BOTTOM = 4, 17    # room tile rows the blocks cover (under the roof, over the dark of the floor); likewise
SCATTER_APART = 4                      # tiles within which the same small piece never stands twice
HORNS = {'horn-s': (1, 1), 'horn-m': (1, 2), 'horn-l': (2, 3)}   # tiles
SMALLER = {'horn-l': 'horn-m', 'horn-m': 'horn-s', 'horn-s': None}
MOUNDS = {'mound-s': (1, 2), 'mound-m': (2, 4), 'mound-l': (3, 5)}


class Look(NamedTuple):
    """The pieces a cave is drawn with: the tileset (art/parallax/forest/<name>.grid) and its tables of what each piece is in tiles, which pool the
    placed ones are drawn from. The two looks share the placing rules below; only what is stamped differs."""
    tileset: str
    faces: dict      # the wall's features, piece -> (wide, high)
    stones: tuple    # the medium lumps strewn over the wall (a flier's lane is kept clear of them)
    cracks: tuple    # the medium cracks, roots or seams strewn between them
    far: dict        # the silhouettes of the far plane
    veins: tuple     # the small cracks, (piece, rows), one column wide
    pebbles: tuple   # the small stones
    horns: dict      # what hangs from the roof, piece -> (wide, high)
    smaller: dict    # the piece that takes the place of one that does not fit
    mounds: dict     # what stands on the floor in the back plane
    grains: int      # the pieces of the fine grain


STONE = Look('forest/cave', FACES, STONES, CRACKS, FAR, VEINS, PEBBLES, HORNS, SMALLER, MOUNDS, GRAINS)
# The burrow of a wolf den (#995, art/parallax/forest/den.grid): packed earth with roots in it, claw scratches near the floor and gnawed bones heaped in
# the corners. The same slots as the stone cave (a wall, a roof with things hanging from it, a far plane, mounds on the floor) under their own names.
BURROW = Look('forest/den',
              {'clod-a': (2, 2), 'clod-b': (3, 2), 'clod-c': (2, 1), 'clod-d': (2, 2), 'rootrun-a': (2, 3), 'rootrun-b': (2, 2), 'rootrun-c': (3, 1),
               'rootrun-d': (1, 2), 'lump-l': (4, 3), 'claws-a': (2, 2), 'claws-b': (3, 2)},
              ('clod-a', 'clod-b', 'clod-c', 'clod-d'), ('rootrun-a', 'rootrun-b', 'rootrun-c', 'rootrun-d'),
              {'rootfall-a': (2, 9), 'rootfall-b': (1, 6), 'rootfall-c': (2, 5), 'rootfall-d': (1, 4)},
              (('rootlet-a', 1), ('rootlet-b', 1), ('rootlet-c', 2)), tuple((f'grit-{k}', 1) for k in 'abc'),
              {'root-s': (1, 1), 'root-m': (1, 2), 'root-l': (2, 3)}, {'root-l': 'root-m', 'root-m': 'root-s', 'root-s': None},
              {'heap-s': (1, 1), 'heap-m': (2, 2), 'heap-l': (3, 2)}, 6)
# A beaver's lodge (D355, art/parallax/swamp/lodge.grid): the burrow's slots over clay, its roots retyped as gnawed sticks. Each lodge has a motif of its own typed
# for it (D352): the first, `butts-*`, fans of gnawed log ends stacked on the banks, and the nest's `nest` of pale shavings. No claw scratches and no bones.
LODGE = BURROW._replace(tileset='swamp/lodge', faces={**{piece: size for piece, size in BURROW.faces.items() if not piece.startswith('claws')},
                                                      'butts-a': (3, 3), 'butts-b': (2, 3), 'nest': (4, 1)}, mounds={})
# What is typed for each cave room, in room tile columns: the roof's thickness in tiles per column (before the rule cuts it), the
# horns under it, the mounds on the floor, the depth in px at which the left and right buttress end, and the large and medium
# features on the wall (piece, column, row): the two rooms arrange them differently.
ROOMS = {
    'forest-copse-den': {
        'roof': (2, 2, 2, 3, 3, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 2, 2, 3, 3, 3, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2, 3, 3, 3, 2, 2, 2, 3, 3, 3, 3, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3),
        'horns': ((3, 'horn-m'), (9, 'horn-l'), (16, 'horn-s'), (22, 'horn-m'), (29, 'horn-s'), (33, 'horn-m'), (39, 'horn-s'), (46, 'horn-m'), (50, 'horn-m'), (55, 'horn-m'), (59, 'horn-s'), (66, 'horn-m'), (71, 'horn-s')),
        'mounds': (('mound-s', 7), ('mound-m', 27), ('mound-m', 47), ('mound-m', 71)),
        'sides': (150, 150),
        'face': (('seam-a', 23, 6), ('rock-m2', 10, 7), ('seam-c', 46, 7), ('fissure-a', 28, 10), ('fissure-a', 3, 8), ('fissure-a', 13, 10), ('seam-b', 61, 10), ('rock-m3', 68, 8), ('rock-m4', 5, 7), ('seam-c', 27, 9), ('rock-l2', 54, 9), ('rock-m3', 33, 9), ('rock-l2', 30, 6), ('rock-m2', 35, 6), ('seam-b', 21, 7), ('rock-l1', 41, 6), ('crack-l', 6, 9), ('rock-m1', 1, 7), ('crack-l', 18, 8), ('rock-m4', 49, 10), ('rock-m1', 14, 7), ('crack-l', 71, 8), ('seam-a', 36, 10), ('rock-m4', 66, 9), ('rock-m4', 25, 9), ('rock-m2', 68, 12), ('fissure-b', 1, 10), ('rock-m3', 15, 6), ('rock-l1', 42, 11), ('rock-m1', 66, 11), ('rock-m3', 42, 10), ('seam-b', 31, 10), ('seam-a', 18, 13), ('rock-l1', 59, 6), ('fissure-b', 21, 10), ('rock-m2', 51, 9), ('seam-c', 9, 6), ('rock-m1', 66, 6), ('rock-l2', 37, 11), ('fissure-b', 9, 11)),
        'far': (('column', 31, 0), ('column', 42, 0), ('column', 53, 0), ('column', 74, 0), ('drop-a', 28, 2), ('drop-a', 20, 2), ('drop-a', 9, 2), ('drop-a', 7, 2), ('drop-b', 15, 2), ('drop-long', 1, 2), ('drop-long', 63, 2), ('drop-a', 66, 2), ('drop-a', 23, 2), ('drop-b', 34, 2), ('drop-a', 11, 2), ('spire-a', 70, 13), ('spire-c', 30, 15), ('spire-b', 36, 15), ('spire-c', 6, 15), ('spire-a', 4, 13), ('spire-c', 67, 15), ('spire-b', 50, 15), ('spire-a', 46, 13), ('spire-a', 64, 13), ('spire-b', 13, 15)),
    },
    'forest-fork-den': {
        # 1280 px since #1000 (D261): the first screen (columns 0-39) as typed in #873, the second (40-79) typed again, not copied: other horns, mounds and features
        'roof': (3, 3, 3, 3, 2, 2, 3, 3, 3, 2, 2, 3, 3, 3, 2, 2, 3, 3, 3, 2, 2, 3, 3, 2, 2, 2, 2, 2, 2, 2, 2, 2, 3, 3, 3, 2, 2, 3, 3, 3,
                 3, 3, 2, 2, 2, 3, 3, 3, 3, 2, 2, 3, 3, 3, 2, 2, 2, 3, 3, 2, 2, 3, 3, 3, 3, 2, 2, 2, 3, 3, 2, 2, 3, 3, 3, 2, 2, 3, 3, 3),
        'horns': ((4, 'horn-l'), (9, 'horn-m'), (13, 'horn-s'), (17, 'horn-l'), (21, 'horn-s'), (35, 'horn-m'), (37, 'horn-s'),
                  (44, 'horn-m'), (50, 'horn-l'), (55, 'horn-s'), (60, 'horn-m'), (64, 'horn-l'), (68, 'horn-s'), (73, 'horn-m'), (77, 'horn-s')),
        'mounds': (('mound-m', 3), ('mound-l', 11), ('mound-m', 20), ('mound-s', 27), ('mound-m', 36), ('mound-l', 46), ('mound-s', 54), ('mound-m', 62), ('mound-l', 70), ('mound-s', 76)),
        'sides': (150, 62),   # the fork's last platform stands 32 px off the right wall
        'face': (('seam-b', 13, 6), ('rock-m1', 19, 7), ('crack-l', 3, 7), ('fissure-a', 29, 7), ('rock-l1', 9, 7), ('rock-m2', 23, 8),
                 ('rock-m3', 33, 7), ('rock-m4', 35, 9), ('seam-a', 17, 10), ('fissure-b', 6, 11), ('rock-l2', 14, 12),
                 ('rock-m3', 26, 12), ('rock-m1', 2, 12),
                 ('rock-l2', 44, 8), ('seam-a', 52, 7), ('rock-m2', 51, 10), ('fissure-b', 58, 7), ('rock-m4', 41, 7), ('crack-l', 62, 9), ('rock-l1', 66, 11),
                 ('seam-c', 72, 8), ('rock-m3', 56, 12), ('fissure-a', 74, 10), ('rock-m1', 49, 12), ('rock-m2', 77, 8), ('seam-b', 67, 6), ('rock-m4', 60, 12)),
        'far': (('column', 7, 0), ('drop-long', 14, 2), ('drop-b', 22, 2), ('drop-a', 28, 2), ('drop-long', 36, 2),
                ('spire-c', 5, 15), ('spire-a', 22, 13), ('spire-b', 30, 15), ('spire-c', 36, 15),
                ('column', 51, 0), ('column', 69, 0), ('drop-a', 44, 2), ('drop-long', 57, 2), ('drop-b', 63, 2), ('drop-a', 74, 2),
                ('spire-b', 45, 15), ('spire-a', 55, 13), ('spire-c', 61, 15), ('spire-b', 64, 15), ('spire-a', 75, 13)),
    },
    'forest-1-guard-cave': {
        'roof': (3, 3, 3, 2, 2, 3, 3, 3, 2, 2, 3, 3, 2, 2, 2, 3, 3, 3, 2, 2, 3, 3, 3, 2, 2, 2, 3, 3, 2, 2, 3, 3, 3, 2, 2, 3, 3, 3, 3, 3),
        'horns': ((3, 'horn-m'), (8, 'horn-l'), (14, 'horn-s'), (18, 'horn-l'), (24, 'horn-s'), (29, 'horn-m'), (33, 'horn-l'), (37, 'horn-s')),
        'mounds': (('mound-m', 5), ('mound-s', 8), ('mound-s', 26), ('mound-m', 31), ('mound-l', 35)),   # on the two floors only: the pit has none
        'sides': (150, 150),
        'face': (('rock-l1', 3, 8), ('rock-m1', 12, 7), ('seam-a', 5, 7), ('fissure-a', 16, 9), ('rock-m2', 19, 8), ('seam-b', 23, 7),
                 ('crack-l', 28, 9), ('rock-m3', 32, 7), ('rock-l2', 22, 13), ('rock-m4', 13, 12), ('fissure-b', 34, 9),
                 ('rock-m1', 36, 12), ('seam-c', 8, 13), ('rock-m3', 2, 13)),
        'far': (('column', 8, 0), ('drop-long', 13, 2), ('drop-b', 18, 2), ('drop-long', 28, 2), ('drop-a', 35, 2),
                ('spire-b', 3, 15), ('spire-c', 14, 15), ('spire-a', 24, 13), ('spire-c', 33, 15)),
    },
    'forest-burrow-cave': {
        'roof': (3, 3, 3, 2, 2, 3, 3, 3, 2, 2, 3, 3, 2, 2, 2, 3, 3, 3, 2, 2, 3, 3, 3, 2, 2, 2, 3, 3, 2, 2, 3, 3, 3, 2, 2, 3, 3, 3, 3, 3, 3, 3, 2, 2, 3, 3, 3, 2, 2, 2, 3, 3, 2, 2, 3, 3, 3, 2, 3, 3),
        'horns': ((3, 'horn-m'), (8, 'horn-l'), (14, 'horn-s'), (18, 'horn-l'), (24, 'horn-s'), (29, 'horn-m'), (33, 'horn-l'), (37, 'horn-s'), (43, 'horn-m'), (48, 'horn-l'), (53, 'horn-s'), (57, 'horn-m')),
        'mounds': (('mound-m', 5), ('mound-s', 8), ('mound-s', 26), ('mound-m', 31), ('mound-l', 35), ('mound-m', 44), ('mound-s', 49), ('mound-l', 53)),
        'sides': (150, 150),
        'face': (('rock-l1', 29, 8), ('rock-l2', 29, 13), ('rock-m1', 12, 7), ('rock-m1', 41, 12), ('rock-m2', 7, 8), ('rock-m3', 20, 7), ('rock-m3', 6, 12), ('rock-m4', 54, 11), ('seam-a', 4, 6), ('seam-b', 39, 6), ('seam-c', 21, 13), ('crack-l', 46, 10), ('fissure-a', 2, 8), ('fissure-b', 37, 10), ('rock-l1', 20, 9), ('rock-l2', 9, 13), ('rock-m1', 46, 6), ('rock-m1', 1, 13), ('rock-m2', 55, 7), ('rock-m3', 17, 6), ('rock-m3', 50, 14), ('rock-m4', 16, 12), ('seam-a', 31, 6), ('seam-b', 23, 6), ('seam-c', 35, 14), ('crack-l', 50, 8), ('fissure-a', 26, 9),
                 # 544 px high since #981 (D309): the lower storeys of the wall typed again, the upper ones as they were
                 ('rock-l1', 11, 20), ('rock-l2', 34, 24), ('rock-l2', 52, 19), ('rock-m1', 4, 21), ('rock-m2', 43, 22), ('rock-m3', 25, 20), ('rock-m4', 57, 24),
                 ('seam-a', 8, 17), ('seam-b', 48, 17), ('seam-c', 39, 20), ('crack-l', 15, 23), ('crack-l', 28, 22), ('fissure-a', 22, 18), ('fissure-b', 55, 27),
                 ('fissure-a', 46, 27), ('rock-m1', 31, 27), ('crack-m3', 2, 25), ('crack-m2', 10, 28)),
        'far': (('column', 5, 0), ('drop-long', 41, 2), ('drop-b', 18, 2), ('drop-a', 28, 2), ('drop-long', 24, 2), ('column', 53, 0), ('drop-b', 40, 2), ('spire-b', 27, 26), ('spire-c', 18, 26), ('spire-a', 30, 24), ('spire-c', 9, 26), ('spire-b', 33, 26), ('spire-a', 23, 24),
                ('drop-long', 47, 2), ('drop-a', 12, 2), ('spire-a', 49, 24), ('spire-b', 5, 26), ('spire-c', 55, 26)),
    },
    'forest-verge-den': {
        'roof': (3, 3, 2, 3, 3, 3, 2, 2, 3, 3, 2, 2, 2, 3, 3, 3, 2, 2, 3, 3, 3, 3, 3, 3, 3, 2, 2, 3, 3, 3, 2, 2, 3, 3, 2, 2, 2, 3, 3, 3, 2, 2, 3, 3, 3, 2, 2, 2, 3, 3, 2, 2, 3, 3, 3, 2, 2, 3, 3, 3),
        'horns': ((2, 'horn-m'), (6, 'horn-s'), (10, 'horn-l'), (16, 'horn-m'), (22, 'horn-s'), (25, 'horn-l'), (30, 'horn-m'), (35, 'horn-s'), (40, 'horn-l'), (45, 'horn-s'), (50, 'horn-l'), (56, 'horn-m')),
        'mounds': (('mound-l', 4), ('mound-s', 10), ('mound-m', 14), ('mound-l', 22), ('mound-m', 27), ('mound-s', 33), ('mound-s', 51), ('mound-m', 53)),
        'sides': (150, 150),
        'face': (('rock-l1', 50, 9), ('rock-l2', 2, 14), ('rock-m1', 28, 7), ('rock-m1', 34, 13), ('rock-m2', 9, 8), ('rock-m3', 18, 7), ('rock-m3', 40, 13), ('rock-m4', 2, 11), ('seam-a', 33, 7), ('seam-b', 43, 7), ('seam-c', 48, 14), ('crack-l', 43, 10), ('fissure-a', 6, 8), ('fissure-b', 28, 10), ('rock-l1', 37, 9), ('rock-l2', 53, 14), ('rock-m1', 25, 7), ('rock-m1', 11, 12), ('rock-m2', 1, 8), ('rock-m3', 53, 7), ('rock-m3', 20, 12), ('rock-m4', 16, 12), ('seam-a', 1, 6), ('seam-c', 55, 12), ('crack-l', 24, 10), ('fissure-a', 31, 9)),
        'far': (('column', 31, 0), ('drop-long', 36, 2), ('drop-b', 10, 2), ('drop-a', 12, 2), ('drop-long', 21, 2), ('column', 50, 0), ('drop-b', 34, 2), ('spire-b', 8, 15), ('spire-c', 55, 15), ('spire-a', 53, 13), ('spire-c', 21, 15), ('spire-b', 18, 15), ('spire-a', 46, 13)),
    },
    'forest-weir-den': {
        'roof': (3, 2, 2, 2, 3, 3, 3, 2, 2, 3, 3, 3, 2, 2, 2, 3, 3, 2, 2, 3, 3, 3, 2, 2, 3, 3, 3, 3, 3, 2, 3, 3, 3, 2, 2, 3, 3, 2, 2, 2, 3, 3, 3, 2, 2, 3, 3, 3, 3, 3, 3, 3, 2, 2, 3, 3, 3, 2, 2, 3),
        'horns': ((2, 'horn-s'), (7, 'horn-l'), (12, 'horn-s'), (17, 'horn-l'), (23, 'horn-m'), (29, 'horn-m'), (33, 'horn-s'), (37, 'horn-l'), (43, 'horn-m'), (49, 'horn-s'), (52, 'horn-l'), (57, 'horn-m')),
        'mounds': (('mound-s', 1), ('mound-s', 18), ('mound-m', 20), ('mound-l', 31), ('mound-s', 37), ('mound-m', 41), ('mound-l', 49), ('mound-m', 54)),
        'sides': (150, 150),
        'face': (('rock-l1', 17, 9), ('rock-l2', 29, 14), ('rock-m1', 55, 7), ('rock-m1', 1, 13), ('rock-m2', 36, 8), ('rock-m3', 45, 7), ('rock-m3', 7, 13), ('rock-m4', 29, 11), ('seam-a', 1, 7), ('seam-b', 10, 7), ('seam-c', 15, 14), ('crack-l', 10, 10), ('fissure-a', 33, 8), ('fissure-b', 55, 10), ('rock-l1', 4, 9), ('rock-l2', 20, 14), ('rock-m1', 52, 7), ('rock-m1', 38, 12), ('rock-m2', 28, 8), ('rock-m3', 20, 7), ('rock-m3', 47, 12), ('rock-m4', 43, 12), ('seam-a', 28, 6), ('seam-c', 22, 12), ('crack-l', 51, 10)),
        'far': (('column', 8, 0), ('drop-long', 3, 2), ('drop-b', 37, 2), ('drop-a', 39, 2), ('drop-long', 48, 2), ('column', 17, 0), ('drop-b', 1, 2), ('spire-b', 35, 15), ('spire-c', 22, 15), ('spire-a', 20, 13), ('spire-c', 48, 15), ('spire-b', 45, 15), ('spire-a', 13, 13)),
    },
    'forest-1-hive-cave': {
        # the wall of its own (#997, tools/parallax_sprites.py `base`): the amber-brown palette and the honeycomb pieces of art/parallax/forest/cave-hive.grid
        'tileset': 'forest/cave-hive',
        'faces': {'comb-a': (2, 2), 'comb-b': (3, 2), 'comb-l': (4, 3)},
        'cracks': ('comb-a', 'comb-l', 'comb-b', 'crack-m1', 'comb-b', 'comb-a'),
        'roof': (3, 3, 2, 2, 3, 3, 3, 2, 2, 2, 3, 3, 3, 2, 2, 3, 3, 2, 2, 2, 3, 3, 3, 2, 2, 3, 3, 3, 3, 2, 2, 2, 3, 3, 2, 2, 3, 3, 3, 3),
        'horns': ((2, 'horn-s'), (7, 'horn-m'), (13, 'horn-l'), (19, 'horn-s'), (23, 'horn-m'), (28, 'horn-l'), (33, 'horn-s'), (37, 'horn-m')),
        'mounds': (('mound-s', 4), ('mound-m', 12), ('mound-s', 20), ('mound-l', 24), ('mound-m', 31), ('mound-s', 37)),
        'sides': (150, 150),
        'face': (('comb-l', 33, 14), ('comb-l', 30, 9), ('rock-m1', 27, 10), ('rock-l2', 4, 8), ('rock-m2', 14, 7), ('seam-b', 9, 7), ('fissure-b', 21, 9), ('rock-m1', 25, 8), ('seam-a', 29, 7),
                 ('crack-l', 34, 9), ('rock-m3', 18, 7), ('rock-l1', 26, 13), ('rock-m4', 11, 12), ('fissure-a', 6, 12),
                 ('rock-m1', 30, 12), ('seam-c', 20, 13), ('rock-m3', 2, 13)),
        'far': (('column', 10, 0), ('drop-long', 5, 2), ('drop-b', 16, 2), ('drop-long', 25, 2), ('drop-a', 32, 2),
                ('spire-c', 3, 15), ('spire-b', 13, 15), ('spire-a', 22, 13), ('spire-c', 30, 15)),
    },
    'forest-tumble-cave': {
        'roof': (3, 3, 3, 3, 2, 2, 2, 2, 3, 3, 3, 2, 2, 2, 2, 2, 3, 3, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 2, 2, 2, 2, 2, 2, 2, 2, 2, 3, 3, 3, 2, 2, 3, 3, 3, 3, 2, 2, 2, 2, 3, 3),
        'horns': ((2, 'horn-l'), (6, 'horn-s'), (10, 'horn-m'), (14, 'horn-l'), (21, 'horn-s'), (25, 'horn-s'), (30, 'horn-m'), (34, 'horn-m'), (41, 'horn-m'), (48, 'horn-s'), (53, 'horn-l'), (59, 'horn-s'), (65, 'horn-l'), (69, 'horn-m'), (73, 'horn-m')),
        'mounds': (('mound-m', 3), ('mound-s', 34), ('mound-m', 73)),
        'sides': (150, 150),
        'face': (('rock-l1', 48, 10), ('rock-m2', 59, 7), ('rock-m3', 62, 8), ('rock-m4', 50, 7), ('rock-m3', 20, 10), ('seam-a', 30, 9), ('rock-m3', 71, 9), ('rock-m2', 11, 9), ('rock-m4', 7, 6), ('fissure-a', 14, 6), ('rock-m4', 66, 8), ('crack-l', 36, 7), ('fissure-b', 27, 11), ('rock-m1', 3, 6), ('fissure-b', 74, 7), ('seam-a', 12, 11), ('rock-l1', 67, 10), ('rock-l2', 40, 6), ('rock-l2', 3, 10), ('fissure-b', 9, 11), ('rock-m1', 18, 6), ('rock-m4', 17, 12), ('crack-l', 54, 8), ('rock-l2', 59, 9), ('rock-l1', 40, 10), ('seam-b', 2, 8), ('rock-m2', 22, 12), ('rock-m3', 44, 13), ('fissure-a', 64, 7), ('crack-l', 45, 6), ('seam-c', 22, 7), ('rock-l1', 10, 6), ('rock-m2', 36, 12), ('seam-b', 26, 7), ('seam-b', 71, 10), ('rock-l2', 69, 6), ('seam-a', 69, 13), ('seam-c', 61, 13), ('rock-m1', 64, 11), ('rock-m1', 33, 11), ('seam-c', 41, 9), ('fissure-a', 48, 6)),
        'far': (('column', 8, 0), ('column', 26, 0), ('column', 55, 0), ('drop-long', 47, 2), ('drop-b', 52, 2), ('drop-a', 22, 2), ('drop-long', 66, 2), ('drop-long', 42, 2), ('drop-b', 34, 2), ('drop-b', 15, 2), ('drop-a', 24, 2), ('drop-b', 61, 2), ('spire-a', 2, 13), ('spire-c', 7, 15), ('spire-b', 35, 15), ('spire-c', 44, 15), ('spire-b', 52, 15), ('spire-b', 69, 15), ('spire-a', 50, 13), ('spire-a', 15, 13), ('spire-a', 31, 13), ('spire-b', 65, 15)),
    },
    'forest-ruts-cave': {
        'roof': (3, 3, 3, 3, 2, 2, 2, 3, 3, 3, 3, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 2, 2, 2, 3, 3, 3, 2, 2, 2, 2, 2, 2, 2, 2, 3, 3, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 3, 3, 3),
        'horns': ((2, 'horn-s'), (6, 'horn-m'), (10, 'horn-m'), (17, 'horn-m'), (21, 'horn-s'), (26, 'horn-s'), (33, 'horn-m'), (40, 'horn-l'), (44, 'horn-s'), (51, 'horn-l'), (56, 'horn-m'), (60, 'horn-s'), (64, 'horn-m'), (71, 'horn-s')),
        'mounds': (('mound-m', 15), ('mound-m', 31), ('mound-m', 38), ('mound-m', 49), ('mound-m', 55)),
        'sides': (150, 150),
        'face': (('crack-l', 20, 7), ('rock-l1', 66, 10), ('rock-l1', 23, 9), ('crack-l', 10, 6), ('fissure-b', 46, 7), ('seam-b', 52, 8), ('rock-m3', 37, 8), ('seam-c', 34, 12), ('rock-m1', 30, 12), ('rock-m4', 16, 12), ('rock-m2', 36, 10), ('rock-m1', 52, 12), ('seam-b', 31, 6), ('rock-m4', 57, 7), ('rock-m3', 62, 8), ('rock-m1', 64, 9), ('seam-c', 73, 12), ('rock-l2', 69, 6), ('crack-l', 40, 6), ('seam-a', 39, 12), ('rock-l1', 57, 11), ('rock-m4', 48, 10), ('seam-b', 23, 6), ('fissure-b', 3, 7), ('seam-c', 7, 12), ('rock-l1', 48, 6), ('seam-a', 23, 13), ('rock-m2', 54, 11), ('rock-m4', 73, 10), ('fissure-b', 61, 10), ('rock-l2', 15, 8), ('rock-l2', 28, 8), ('fissure-a', 13, 6), ('rock-m3', 61, 13), ('rock-m2', 28, 6), ('fissure-a', 43, 6), ('rock-m3', 71, 10), ('fissure-a', 3, 10), ('rock-m1', 14, 11), ('seam-a', 67, 9), ('rock-m2', 5, 9)),
        'far': (('column', 25, 0), ('column', 41, 0), ('column', 45, 0), ('column', 59, 0), ('drop-long', 7, 2), ('drop-long', 55, 2), ('drop-a', 71, 2), ('drop-b', 2, 2), ('drop-b', 3, 2), ('drop-b', 66, 2), ('drop-long', 17, 2), ('drop-a', 51, 2), ('spire-b', 51, 15), ('spire-a', 38, 13), ('spire-b', 63, 15), ('spire-c', 3, 15), ('spire-b', 6, 15), ('spire-c', 68, 15), ('spire-a', 57, 13), ('spire-a', 72, 13), ('spire-a', 14, 13), ('spire-c', 9, 15), ('spire-b', 11, 15)),
    },
    'forest-thicket-cave': {
        'roof': (2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 3, 2, 2, 2, 2, 3, 3, 3, 3, 2, 2, 2, 3, 3, 3, 2, 2, 2, 3, 3, 3, 3, 3, 3, 3, 2, 2, 2, 2, 3, 3, 3, 3, 3),
        'horns': ((4, 'horn-s'), (10, 'horn-m'), (14, 'horn-m'), (18, 'horn-l'), (24, 'horn-m'), (31, 'horn-s'), (37, 'horn-l'), (41, 'horn-m'), (45, 'horn-m'), (49, 'horn-m'), (53, 'horn-m'), (58, 'horn-s'), (64, 'horn-s'), (70, 'horn-s'), (74, 'horn-m')),
        'mounds': (('mound-l', 10), ('mound-m', 25), ('mound-m', 45), ('mound-l', 64)),
        'sides': (150, 150),
        'face': (('rock-m4', 30, 10), ('rock-m2', 47, 10), ('rock-m2', 15, 8), ('rock-l2', 42, 9), ('rock-m3', 19, 6), ('seam-a', 11, 12), ('rock-l1', 52, 9), ('rock-m2', 74, 11), ('rock-l2', 65, 9), ('rock-l2', 29, 7), ('fissure-a', 21, 7), ('fissure-a', 1, 8), ('rock-m4', 40, 6), ('rock-l1', 25, 10), ('rock-l2', 3, 6), ('rock-m3', 51, 6), ('seam-a', 40, 12), ('crack-l', 37, 6), ('fissure-b', 10, 7), ('rock-m1', 72, 6), ('seam-c', 21, 12), ('seam-b', 48, 7), ('rock-m4', 75, 8), ('seam-c', 34, 12), ('rock-m1', 23, 9), ('rock-m3', 58, 13), ('rock-l1', 61, 8), ('fissure-b', 56, 6), ('rock-m2', 64, 6), ('seam-a', 44, 6), ('crack-l', 70, 8), ('rock-m1', 58, 7), ('rock-m1', 3, 12), ('rock-l1', 6, 9), ('fissure-b', 34, 6), ('seam-c', 17, 7), ('seam-b', 57, 11), ('rock-m4', 19, 8), ('seam-b', 13, 10), ('rock-m3', 38, 12)),
        'far': (('column', 7, 0), ('column', 19, 0), ('column', 53, 0), ('column', 58, 0), ('drop-a', 48, 2), ('drop-long', 3, 2), ('drop-b', 6, 2), ('drop-long', 16, 2), ('drop-b', 35, 2), ('drop-a', 37, 2), ('drop-b', 40, 2), ('drop-long', 30, 2), ('drop-a', 14, 2), ('spire-b', 14, 15), ('spire-c', 32, 15), ('spire-a', 37, 13), ('spire-b', 75, 15), ('spire-c', 25, 15), ('spire-b', 22, 15), ('spire-b', 29, 15), ('spire-a', 65, 13), ('spire-a', 39, 13), ('spire-c', 1, 15)),
    },
    # The two wolf dens are burrows (#995, the `burrow` property of their SideRoom, docs/ART_DIRECTION.md "Den burrows"): the same slots, the pieces of
    # art/parallax/forest/den.grid. The roof is the solid ceiling and, where the reach rule leaves room under it, a few roots hanging from it; the
    # rest of the roots hang in the far plane and run through the wall. Each den arranges its own: no piece stands in both.
    'forest-teeth-den': {
        'roof': (0,) * 80,
        'horns': ((10, 'root-m'), (12, 'root-m'), (14, 'root-m'), (16, 'root-s'), (22, 'root-s'), (24, 'root-s'),
                  (25, 'root-m'), (26, 'root-s'), (36, 'root-s'), (42, 'root-s'), (44, 'root-s'), (46, 'root-s'), (67, 'root-s'), (68, 'root-s')),
        'mounds': (('heap-m', 1), ('heap-s', 13), ('heap-l', 36), ('heap-s', 52), ('heap-l', 60), ('heap-m', 73), ('heap-l', 76)),   # none over the landing ledge (x 48-176)
        'sides': (150, 150),
        'shaft': (5, 8),   # the den's open shaft, x 80-128 (#995): roots frame it
        'face': (('rootrun-a', 5, 0), ('rootrun-d', 7, 0), ('claws-b', 13, 15), ('claws-a', 19, 15), ('claws-b', 27, 14), ('claws-a', 34, 15), ('claws-b', 41, 15),
                 ('claws-a', 50, 14), ('claws-b', 57, 15), ('claws-a', 64, 15), ('claws-b', 71, 14), ('claws-a', 76, 15), ('lump-l', 17, 8), ('lump-l', 47, 7),
                 ('lump-l', 66, 8), ('clod-a', 24, 11), ('clod-b', 31, 6), ('clod-c', 40, 11), ('clod-d', 55, 10), ('clod-a', 61, 6), ('clod-b', 73, 7),
                 ('clod-d', 12, 6), ('clod-c', 21, 6), ('rootrun-d', 11, 3), ('rootrun-d', 15, 3), ('rootrun-d', 20, 3), ('rootrun-d', 26, 3), ('rootrun-d', 30, 3),
                 ('rootrun-a', 28, 3), ('rootrun-a', 45, 3), ('rootrun-a', 62, 3), ('rootrun-a', 70, 3), ('rootrun-b', 34, 9), ('rootrun-b', 52, 5),
                 ('rootrun-c', 22, 15), ('rootrun-c', 59, 12), ('rootrun-d', 38, 3), ('rootrun-d', 54, 3), ('rootrun-d', 66, 3)),
        'far': (('rootfall-b', 3, 2), ('rootfall-a', 10, 2), ('rootfall-b', 14, 2), ('rootfall-c', 17, 2), ('rootfall-d', 21, 2), ('rootfall-a', 24, 2), ('rootfall-b', 28, 2),
                ('rootfall-d', 31, 2), ('rootfall-c', 34, 2), ('rootfall-a', 38, 2), ('rootfall-b', 42, 2), ('rootfall-d', 45, 2), ('rootfall-a', 49, 2), ('rootfall-c', 53, 2),
                ('rootfall-b', 57, 2), ('rootfall-d', 60, 2), ('rootfall-a', 63, 2), ('rootfall-b', 67, 2), ('rootfall-c', 70, 2), ('rootfall-d', 74, 2), ('rootfall-a', 76, 2)),
    },
    'forest-midges-den': {
        'roof': (1,) * 4 + (0,) * 64 + (1,) * 12,
        'horns': ((50, 'root-s'), (51, 'root-s'), (52, 'root-m'), (53, 'root-s'), (54, 'root-s'), (55, 'root-s'), (65, 'root-s'), (66, 'root-m'), (67, 'root-m'),
                  (70, 'root-m'), (71, 'root-l'), (73, 'root-m'), (74, 'root-l')),
        'mounds': (('heap-s', 12), ('heap-l', 18), ('heap-m', 31), ('heap-l', 44), ('heap-s', 57), ('heap-m', 62), ('heap-l', 70), ('heap-m', 76)),   # none over the landing ledge (x 0-176)
        'sides': (150, 150),
        'shaft': (4, 8),   # the den's open shaft, x 64-128 (#995): roots frame it
        'face': (('rootrun-b', 4, 0), ('rootrun-a', 6, 0), ('claws-a', 14, 15), ('claws-b', 22, 15), ('claws-a', 30, 14), ('claws-b', 38, 15), ('claws-a', 46, 15),
                 ('claws-b', 54, 14), ('claws-a', 61, 15), ('claws-b', 69, 15), ('claws-a', 77, 15), ('lump-l', 12, 7), ('lump-l', 41, 9), ('lump-l', 58, 7),
                 ('lump-l', 72, 10), ('clod-b', 18, 8), ('clod-a', 26, 12), ('clod-d', 34, 7), ('clod-c', 47, 12), ('clod-a', 52, 9), ('clod-d', 65, 11),
                 ('clod-b', 74, 7), ('rootrun-d', 13, 3), ('rootrun-a', 19, 3), ('rootrun-d', 24, 3), ('rootrun-a', 32, 3), ('rootrun-d', 37, 3), ('rootrun-a', 44, 3),
                 ('rootrun-d', 49, 3), ('rootrun-a', 56, 3), ('rootrun-d', 63, 3), ('rootrun-b', 29, 10), ('rootrun-b', 60, 12), ('rootrun-c', 9, 13),
                 ('rootrun-c', 36, 13), ('rootrun-c', 67, 14), ('rootrun-d', 68, 3)),
        'far': (('rootfall-d', 9, 2), ('rootfall-a', 12, 2), ('rootfall-c', 16, 2), ('rootfall-b', 20, 2), ('rootfall-d', 23, 2), ('rootfall-a', 27, 2), ('rootfall-b', 30, 2),
                ('rootfall-c', 33, 2), ('rootfall-d', 37, 2), ('rootfall-a', 40, 2), ('rootfall-b', 43, 2), ('rootfall-c', 47, 2), ('rootfall-b', 51, 2), ('rootfall-a', 54, 2),
                ('rootfall-d', 58, 2), ('rootfall-c', 61, 2), ('rootfall-a', 65, 2), ('rootfall-b', 69, 2), ('rootfall-d', 72, 2), ('rootfall-c', 75, 2)),
    },
    # The first beaver's lodge (D355): three chambers under one roof. A fan of log ends stands on the back of each bank; what hangs from the roof keeps clear of the
    # rotten boughs (columns 13-15, 35-37, 42-44), which must not be taken for it.
    'swamp-fern-lodge': {
        'roof': (1, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1,
                 1, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1),
        'horns': ((4, 'root-s'), (7, 'root-m'), (10, 'root-s'), (24, 'root-m'), (28, 'root-s'), (31, 'root-m'), (47, 'root-s'), (50, 'root-m')),
        'mounds': (),
        'sides': (90, 60),
        'face': (('butts-a', 4, 16), ('butts-a', 22, 12), ('butts-b', 34, 12), ('butts-b', 41, 8), ('nest', 55, 6), ('lump-l', 3, 9), ('lump-l', 26, 7), ('lump-l', 47, 9),
                 ('rootrun-c', 5, 7), ('rootrun-a', 13, 6), ('rootrun-d', 16, 10), ('rootrun-b', 23, 5), ('rootrun-c', 30, 10), ('rootrun-a', 33, 6), ('rootrun-b', 38, 9),
                 ('rootrun-a', 45, 5), ('rootrun-d', 49, 7), ('rootrun-c', 52, 10), ('clod-a', 14, 12), ('clod-b', 29, 13), ('clod-d', 46, 13), ('clod-c', 50, 12)),
        'far': (('rootfall-c', 2, 2), ('rootfall-d', 8, 2), ('rootfall-b', 27, 2), ('rootfall-d', 32, 2), ('rootfall-c', 48, 2), ('rootfall-d', 53, 2)),
    },
    'forest-noose-den': {
        'roof': (3, 3, 3, 3, 3, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 3, 2, 2, 2, 3, 3, 3, 2, 2, 2, 3, 3, 3, 3, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 2, 2, 2, 2),
        'horns': ((4, 'horn-s'), (10, 'horn-m'), (14, 'horn-m'), (18, 'horn-l'), (24, 'horn-m'), (31, 'horn-s'), (37, 'horn-l'), (41, 'horn-m'), (45, 'horn-m'), (49, 'horn-m'), (53, 'horn-m'), (58, 'horn-s'), (64, 'horn-s'), (70, 'horn-s'), (74, 'horn-m')),
        'mounds': (('mound-l', 4), ('mound-m', 25), ('mound-m', 45), ('mound-l', 75)),   # none over the two pits (x 136-346 and 888-1184)
        'sides': (150, 150),
        'face': (('rock-m4', 28, 10), ('rock-m2', 45, 10), ('rock-m2', 13, 8), ('rock-l2', 40, 9), ('rock-m3', 17, 6), ('seam-a', 9, 12), ('rock-l1', 50, 9), ('rock-m2', 72, 11), ('rock-l2', 63, 9), ('rock-l2', 27, 7), ('fissure-a', 19, 7), ('fissure-a', 2, 8), ('rock-m4', 38, 6), ('rock-l1', 23, 10), ('rock-l2', 5, 6), ('rock-m3', 49, 6), ('seam-a', 38, 12), ('crack-l', 35, 6), ('fissure-b', 10, 7), ('rock-m1', 70, 6), ('seam-c', 19, 12), ('seam-b', 46, 7), ('rock-m4', 73, 8), ('seam-c', 32, 12), ('rock-m1', 21, 9), ('rock-m3', 56, 13), ('rock-l1', 59, 8), ('fissure-b', 54, 6), ('rock-m2', 62, 6), ('seam-a', 42, 6), ('crack-l', 68, 8), ('rock-m1', 56, 7), ('rock-m1', 5, 12), ('rock-l1', 4, 9), ('fissure-b', 32, 6), ('seam-c', 15, 7), ('seam-b', 55, 11), ('rock-m4', 17, 8), ('seam-b', 11, 10), ('rock-m3', 36, 12)),
        'far': (('column', 5, 0), ('column', 17, 0), ('column', 30, 0), ('column', 51, 0), ('column', 56, 0), ('column', 74, 0), ('drop-a', 46, 2), ('drop-long', 8, 2), ('drop-b', 4, 2), ('drop-long', 14, 2), ('drop-b', 33, 2), ('drop-a', 35, 2), ('drop-b', 38, 2), ('drop-long', 27, 2), ('drop-a', 12, 2), ('spire-b', 12, 15), ('spire-c', 33, 15), ('spire-a', 35, 13), ('spire-b', 71, 15), ('spire-c', 23, 15), ('spire-b', 20, 15), ('spire-b', 27, 15), ('spire-a', 63, 13), ('spire-a', 37, 13), ('spire-c', 3, 15)),
    },
    'forest-roots-cave': {
        'roof': (2, 2, 2, 3, 3, 3, 3, 3, 3, 2, 2, 2, 3, 3, 2, 2, 2, 2, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 2, 2, 2, 2, 3, 3, 3, 2, 2, 2, 2, 2, 2, 3, 3, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 3, 3, 2),
        'horns': ((3, 'horn-s'), (9, 'horn-m'), (13, 'horn-l'), (19, 'horn-l'), (25, 'horn-s'), (28, 'horn-m'), (31, 'horn-s'), (36, 'horn-m'), (43, 'horn-l'), (48, 'horn-s'), (55, 'horn-s'), (58, 'horn-s'), (66, 'horn-s'), (74, 'horn-s')),
        'mounds': (('mound-m', 3), ('mound-m', 22), ('mound-s', 39), ('mound-s', 56), ('mound-s', 77)),   # none over the three pits (x 96-226, 496-626 and 650-770)
        'sides': (150, 150),
        'face': (('seam-c', 21, 6), ('rock-m1', 23, 8), ('rock-m4', 63, 11), ('rock-m3', 15, 13), ('rock-l2', 31, 6), ('seam-b', 58, 9), ('rock-l2', 36, 12), ('seam-b', 53, 8), ('rock-m2', 13, 10), ('rock-m3', 53, 10), ('rock-m3', 46, 12), ('fissure-b', 29, 12), ('rock-m2', 52, 12), ('fissure-b', 21, 7), ('seam-c', 73, 12), ('seam-c', 65, 9), ('rock-l2', 28, 9), ('rock-l2', 74, 6), ('rock-l2', 39, 9), ('seam-b', 55, 13), ('seam-c', 6, 7), ('rock-m2', 45, 8), ('fissure-b', 9, 12), ('seam-c', 59, 11), ('rock-l2', 26, 6), ('fissure-b', 44, 12), ('rock-m4', 8, 10), ('fissure-b', 19, 10), ('crack-l', 11, 13), ('seam-c', 11, 12), ('rock-m2', 48, 7), ('rock-m3', 41, 6), ('rock-l1', 48, 11), ('seam-b', 37, 7), ('fissure-a', 63, 7), ('seam-b', 65, 13), ('rock-m2', 21, 10), ('rock-l1', 24, 10)),
        'far': (('column', 61, 0), ('column', 10, 0), ('column', 64, 0), ('drop-a', 25, 2), ('drop-b', 19, 2), ('drop-a', 29, 2), ('drop-b', 20, 2), ('drop-b', 45, 2), ('drop-a', 68, 2), ('drop-a', 1, 2), ('drop-long', 3, 2), ('drop-b', 58, 2), ('drop-long', 7, 2), ('spire-c', 5, 15), ('spire-a', 59, 13), ('spire-c', 15, 15), ('spire-c', 29, 15), ('spire-c', 16, 15), ('spire-b', 56, 15), ('spire-b', 7, 15), ('spire-b', 67, 15), ('spire-a', 26, 13)),
    },
    'forest-logs-den': {
        'roof': (2, 3, 2, 2, 2, 2, 2, 2, 2, 2, 3, 2, 3, 2, 2, 2, 2, 2, 2, 3, 2, 2, 3, 2, 2, 3, 2, 2, 3, 2, 2, 2, 2, 2, 2, 3, 2, 2, 2, 3, 2, 3, 3, 3, 2, 2, 2, 3, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 3, 3, 2, 2, 3, 2, 2, 2, 2, 2, 3, 2, 2, 3, 2, 2, 2, 2, 2, 2, 2),
        'horns': ((3, 'horn-s'), (10, 'horn-l'), (16, 'horn-m'), (20, 'horn-l'), (23, 'horn-m'), (27, 'horn-l'), (44, 'horn-l'), (49, 'horn-m'), (52, 'horn-l'), (57, 'horn-m'), (58, 'horn-s'), (60, 'horn-l'), (72, 'horn-l'), (73, 'horn-l'), (74, 'horn-m')),
        'mounds': (('mound-s', 4), ('mound-m', 46), ('mound-l', 75)),
        'sides': (150, 150),
        'face': (('rock-l2', 74, 12), ('rock-m4', 62, 8), ('seam-c', 64, 7), ('seam-c', 36, 10), ('seam-a', 29, 11), ('rock-m3', 3, 12), ('rock-l2', 65, 13), ('seam-b', 52, 10), ('seam-a', 60, 10), ('seam-c', 57, 8), ('rock-l2', 12, 10), ('seam-b', 47, 6), ('crack-l', 23, 8), ('rock-m3', 21, 9), ('rock-m2', 59, 6), ('rock-l1', 61, 12), ('rock-m4', 3, 13), ('fissure-a', 66, 9), ('rock-m4', 57, 11), ('rock-m3', 44, 10), ('seam-c', 18, 10), ('seam-c', 41, 6), ('rock-m3', 17, 11), ('rock-m2', 57, 9), ('rock-l1', 8, 10), ('rock-l1', 39, 13), ('rock-m4', 38, 11), ('crack-l', 74, 6), ('rock-l1', 57, 13), ('fissure-a', 50, 8), ('rock-m4', 13, 13), ('rock-m4', 8, 6), ('rock-l2', 36, 6), ('rock-m1', 26, 10), ('crack-l', 68, 7), ('rock-l2', 3, 7), ('rock-l1', 52, 7), ('rock-l1', 70, 12), ('seam-c', 26, 9), ('rock-m2', 71, 7), ('fissure-b', 1, 11)),
        'far': (('column', 65, 0), ('column', 69, 0), ('column', 3, 0), ('column', 56, 0), ('drop-a', 26, 2), ('drop-b', 42, 2), ('drop-long', 60, 2), ('drop-a', 47, 2), ('drop-b', 29, 2), ('drop-a', 1, 2), ('drop-long', 73, 2), ('drop-b', 28, 2), ('drop-long', 15, 2), ('drop-long', 43, 2), ('drop-b', 63, 2), ('spire-a', 31, 13), ('spire-a', 61, 13), ('spire-a', 12, 13), ('spire-a', 26, 13), ('spire-c', 8, 15), ('spire-c', 59, 15), ('spire-c', 20, 15), ('spire-c', 54, 15), ('spire-a', 10, 13), ('spire-a', 75, 13), ('spire-b', 51, 15)),
    },
    'forest-combs-cave': {
        'roof': (3, 3, 3, 3, 3, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 3, 2, 2, 2, 3, 3, 3, 2, 2, 2, 3, 3, 3, 3, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 2, 2, 2, 2),
        'horns': ((5, 'horn-m'), (9, 'horn-s'), (15, 'horn-s'), (21, 'horn-s'), (26, 'horn-m'), (30, 'horn-m'), (34, 'horn-m'), (38, 'horn-m'), (41, 'horn-l'), (48, 'horn-s'), (55, 'horn-m'), (60, 'horn-l'), (65, 'horn-m'), (69, 'horn-m'), (75, 'horn-s')),
        'mounds': (('mound-l', 13), ('mound-m', 33), ('mound-m', 53), ('mound-l', 67)),
        'sides': (150, 150),
        'face': (('rock-m4', 48, 10), ('rock-m2', 30, 10), ('rock-m2', 62, 8), ('rock-l2', 33, 9), ('rock-m3', 59, 6), ('seam-a', 63, 12), ('rock-l1', 24, 9), ('rock-m2', 3, 11), ('rock-l2', 10, 9), ('fissure-a', 57, 7), ('fissure-a', 77, 8), ('rock-m4', 38, 6), ('rock-l1', 51, 10), ('rock-l2', 72, 6), ('rock-m3', 27, 6), ('seam-a', 34, 12), ('crack-l', 40, 6), ('fissure-b', 68, 7), ('rock-m1', 6, 6), ('seam-c', 55, 12), ('seam-b', 27, 7), ('rock-m4', 3, 8), ('seam-c', 42, 12), ('rock-m1', 55, 9), ('rock-m3', 20, 13), ('rock-l1', 15, 8), ('fissure-b', 22, 6), ('rock-m2', 13, 6), ('seam-a', 30, 6), ('crack-l', 7, 8), ('rock-m1', 20, 7), ('rock-m1', 75, 12), ('rock-l1', 70, 9), ('fissure-b', 44, 6), ('seam-c', 59, 7), ('seam-b', 18, 11), ('rock-m4', 59, 8), ('seam-b', 62, 10), ('rock-m3', 40, 12)),
        'far': (('column', 70, 0), ('column', 58, 0), ('column', 24, 0), ('column', 19, 0), ('drop-a', 30, 2), ('drop-long', 74, 2), ('drop-b', 73, 2), ('drop-long', 61, 2), ('drop-b', 44, 2), ('drop-a', 41, 2), ('drop-b', 39, 2), ('drop-long', 47, 2), ('drop-a', 64, 2), ('spire-b', 63, 15), ('spire-c', 47, 15), ('spire-a', 41, 13), ('spire-b', 2, 15), ('spire-c', 54, 15), ('spire-b', 55, 15), ('spire-b', 48, 15), ('spire-a', 13, 13), ('spire-a', 39, 13), ('spire-c', 78, 15)),
    },
    'forest-scar-den': {
        'roof': (2, 2, 2, 2, 3, 3, 3, 2, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 2, 2, 2, 3, 3, 3, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 3, 3, 3, 2, 2, 2, 3, 3, 3, 2, 2, 2, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2, 2, 2),
        'horns': ((2, 'horn-m'), (7, 'horn-s'), (15, 'horn-l'), (22, 'horn-m'), (26, 'horn-s'), (32, 'horn-m'), (37, 'horn-m'), (41, 'horn-m'), (48, 'horn-m'), (54, 'horn-m'), (61, 'horn-m'), (67, 'horn-l'), (73, 'horn-s')),
        'mounds': (('mound-s', 5), ('mound-m', 24), ('mound-s', 44), ('mound-s', 60)),
        'sides': (150, 150),
        'face': (('rock-l2', 3, 9), ('rock-l2', 10, 12), ('rock-l1', 55, 10), ('rock-l2', 72, 8), ('rock-l1', 34, 7), ('rock-l2', 59, 7), ('rock-l2', 24, 6), ('crack-l', 27, 10), ('rock-m7', 61, 12), ('crack-l', 40, 8), ('fissure-b', 21, 9), ('fissure-a', 1, 6), ('rock-m6', 51, 7), ('rock-m1', 33, 12), ('rock-m2', 23, 11), ('rock-m4', 44, 9), ('fissure-b', 5, 12), ('rock-m1', 35, 10), ('crack-m2', 65, 12), ('rock-m6', 46, 11), ('crack-m2', 49, 10), ('rock-m5', 20, 6), ('seam-c', 56, 14), ('rock-m3', 39, 6), ('crack-l', 68, 7), ('seam-c', 11, 7), ('seam-a', 17, 12), ('seam-b', 9, 10), ('rock-m5', 36, 13), ('rock-m8', 48, 13), ('rock-m1', 74, 6), ('rock-m8', 77, 8), ('crack-m1', 29, 8), ('rock-m6', 11, 6), ('crack-m3', 53, 12), ('crack-m2', 30, 13), ('rock-m6', 31, 11), ('rock-m8', 57, 6), ('fissure-b', 76, 12), ('rock-m5', 70, 12), ('crack-m3', 78, 12), ('seam-c', 43, 7), ('rock-m8', 25, 13)),
        'far': (('column', 53, 0), ('column', 28, 0), ('column', 41, 0), ('column', 5, 0), ('drop-long', 66, 2), ('drop-long', 2, 2), ('drop-long', 74, 2), ('drop-a', 33, 2), ('drop-a', 23, 2), ('drop-a', 51, 2), ('drop-b', 10, 2), ('drop-b', 16, 2), ('drop-b', 56, 2), ('spire-a', 9, 13), ('spire-a', 32, 13), ('spire-a', 61, 13), ('spire-b', 50, 15), ('spire-b', 44, 15), ('spire-b', 2, 15), ('spire-c', 20, 15), ('spire-c', 23, 15), ('spire-c', 77, 15)),
    },
    'forest-pale-cave': {
        'roof': (2, 2, 2, 3, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2, 3, 3, 3, 2, 2, 2, 2, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 3),
        'horns': ((2, 'horn-l'), (6, 'horn-s'), (11, 'horn-m'), (17, 'horn-l'), (22, 'horn-s'), (29, 'horn-l'), (33, 'horn-l'), (38, 'horn-m'), (45, 'horn-m'), (50, 'horn-m'), (58, 'horn-s'), (62, 'horn-m'), (66, 'horn-s'), (73, 'horn-s')),
        'mounds': (('mound-s', 5), ('mound-s', 33), ('mound-s', 61), ('mound-s', 76)),
        'sides': (150, 150),
        'face': (('crack-l', 17, 9), ('rock-l2', 33, 13), ('rock-m4', 37, 7), ('fissure-b', 57, 13), ('crack-l', 23, 7), ('rock-m1', 8, 11), ('seam-b', 65, 6), ('seam-c', 50, 11), ('rock-m1', 14, 6), ('fissure-a', 55, 7), ('rock-m1', 35, 6), ('seam-c', 51, 8), ('rock-l1', 61, 6), ('rock-m1', 59, 7), ('crack-l', 65, 13), ('rock-m4', 13, 13), ('rock-m3', 13, 12), ('rock-m4', 53, 9), ('seam-c', 66, 9), ('crack-l', 69, 12), ('fissure-b', 67, 10), ('rock-l2', 34, 10), ('fissure-a', 21, 6), ('fissure-b', 11, 6), ('rock-l1', 39, 7), ('rock-l2', 57, 9), ('fissure-b', 20, 10), ('crack-l', 59, 13), ('fissure-a', 29, 6), ('seam-c', 20, 13), ('rock-m2', 30, 13), ('seam-a', 55, 12), ('rock-l1', 63, 10), ('rock-m4', 2, 11), ('seam-c', 31, 6), ('fissure-b', 72, 9), ('seam-a', 42, 13), ('rock-m2', 39, 12), ('rock-l1', 12, 9), ('rock-m1', 51, 9), ('rock-m1', 33, 7)),
        'far': (('column', 74, 0), ('column', 48, 0), ('column', 16, 0), ('drop-a', 14, 2), ('drop-b', 31, 2), ('drop-long', 71, 2), ('drop-b', 22, 2), ('drop-long', 67, 2), ('drop-a', 46, 2), ('drop-long', 36, 2), ('drop-long', 4, 2), ('drop-b', 43, 2), ('drop-long', 19, 2), ('spire-c', 60, 15), ('spire-b', 3, 15), ('spire-b', 39, 15), ('spire-a', 42, 13), ('spire-a', 72, 13), ('spire-a', 28, 13), ('spire-c', 36, 15), ('spire-b', 44, 15), ('spire-b', 7, 15)),
    },
    'forest-1-tree-cave': {
        'roof': (2, 3, 3, 3, 2, 2, 3, 3, 2, 2, 2, 3, 3, 3, 2, 2, 3, 3, 3, 3, 2, 2, 2, 3, 3, 2, 2, 3, 3, 3, 2, 2, 3, 3, 3, 2, 2, 3, 3, 3),
        'horns': ((4, 'horn-s'), (9, 'horn-l'), (15, 'horn-m'), (20, 'horn-s'), (26, 'horn-l'), (31, 'horn-m'), (36, 'horn-s')),
        'mounds': (('mound-s', 6), ('mound-m', 13), ('mound-m', 24), ('mound-s', 30), ('mound-l', 36)),
        'sides': (150, 150),
        'face': (('rock-l1', 8, 8), ('rock-m2', 17, 7), ('seam-b', 2, 7), ('fissure-b', 13, 9), ('rock-m1', 24, 8), ('seam-a', 29, 7),
                 ('crack-l', 20, 10), ('rock-m4', 33, 8), ('rock-l2', 27, 13), ('rock-m3', 10, 12), ('fissure-a', 37, 10),
                 ('rock-m2', 2, 12), ('seam-c', 14, 13), ('rock-m3', 35, 13)),
        'far': (('column', 6, 0), ('drop-long', 11, 2), ('drop-a', 17, 2), ('drop-long', 25, 2), ('drop-b', 33, 2),
                ('spire-a', 4, 13), ('spire-c', 16, 15), ('spire-b', 22, 15), ('spire-c', 31, 15)),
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


def lodges(text):
    """The names of the cave rooms whose `SideRoom` carries `lodge`: the beaver's lodges of the Swamp (D355)."""
    return frozenset(obj.get('name') for obj in ET.fromstring(text).iter('object')
                     if obj.get('type') == 'SideRoom' and _props(obj).get(LODGE_PROPERTY) == 'true' and _props(obj).get(PROPERTY) == 'true')


def burrows(text):
    """The names of the cave rooms whose `SideRoom` carries `burrow`: the wolf dens (#995), drawn as an earthen burrow."""
    return frozenset(obj.get('name') for obj in ET.fromstring(text).iter('object')
                     if obj.get('type') == 'SideRoom' and _props(obj).get(BURROW_PROPERTY) == 'true' and _props(obj).get(PROPERTY) == 'true')


def burrow_columns(text):
    """The play-layer columns of every burrow room (a subset of `columns`)."""
    return frozenset(c for name, x, _, width, _ in caves(text) if name in burrows(text) for c in range(x // TILE, (x + width) // TILE))


def packed_columns(text):
    """The play-layer columns of every cave that is not of stone: the burrows' and the lodges'."""
    packed = burrows(text) | lodges(text)
    return frozenset(c for name, x, _, width, _ in caves(text) if name in packed for c in range(x // TILE, (x + width) // TILE))


def look_of(text):
    """The `Look` of the caves of a map: one for all of them, since a map holds one room (a stone cave and a burrow never share a map). A stone cave
    whose entry in ROOMS types a `tileset` has a wall of its own (#997): that tileset, and the `faces` and `cracks` its own pieces add to the shared ones."""
    rooms, dens = caves(text), burrows(text)
    if dens and len(dens) != len(rooms):
        raise ValueError('a map cannot hold both a stone cave and a burrow: every room is its own map')
    if dens:
        return den_look(rooms[0][0])
    if lodges(text):
        return LODGE
    return stone_look(rooms[0][0] if rooms else None)


# The caves with a wall of their own besides the hive's (#997): room -> id. Each has art/parallax/forest/cave-<id>.grid (its palette over the shared rock and its two
# typed motif pieces). A wall not in ANCHORED_FACES types `<id>-a`, 2 x 2 tiles, and `<id>-l`, 4 x 3, strewn in place of the shared cracks. The guard cave keeps
# the shared rock.
WALLS = {'forest-1-tree-cave': 'tree', 'forest-combs-cave': 'combs', 'forest-pale-cave': 'pale', 'forest-roots-cave': 'roots', 'forest-ruts-cave': 'ruts',
         'forest-thicket-cave': 'thicket', 'forest-tumble-cave': 'tumble', 'forest-burrow-cave': 'burrow', 'forest-copse-den': 'copse', 'forest-fork-den': 'fork',
         'forest-logs-den': 'logs', 'forest-noose-den': 'noose', 'forest-scar-den': 'scar', 'forest-verge-den': 'verge', 'forest-weir-den': 'weir'}


# The two wolf dens' own earth (#997): room -> (id, the faces its pieces add, the medium things strewn in place of the burrow's roots). Each has
# art/parallax/forest/<id>.grid: its palette over the shared burrow and its typed pieces.
DEN_WALLS = {
    'forest-teeth-den': ('den-teeth', {'bones-a': (3, 2), 'bones-l': (4, 3)}, ('bones-a', 'bones-l', 'bones-a', 'rootrun-c', 'bones-a', 'bones-l')),
    'forest-midges-den': ('den-midges', {'curtain': (3, 8), 'curtain-b': (2, 6)}, ('claws-a', 'claws-b', 'claws-a', 'claws-b', 'rootrun-d', 'claws-a')),
}


def den_look(name):
    """The look of the burrow `name`: the shared earth, or its own (#997)."""
    if name not in DEN_WALLS:
        return BURROW
    wall, faces, cracks = DEN_WALLS[name]
    return BURROW._replace(tileset=f'forest/{wall}', faces={**BURROW.faces, **faces}, cracks=cracks)


# Motifs that grow out of the cave (#997): anchored to the roof or the floor, never strewn mid-wall. The pieces of each wall in
# `ANCHORED_FACES` are typed in its grid; `ANCHORS` types where they stand: (kind, piece, column). 'hang' starts behind the roof's
# lowest row, 'stand' ends on the floor, 'trunk' runs from the roof to the floor (piece-top, piece-mid, piece-foot), 'cleft' is one
# diagonal crack from the roof down to the floor (piece-top, then piece-seg stepping CLEFT_STEP columns left, then piece-foot).
ANCHORED_FACES = {
    'tree': {'tree-hang': (3, 7), 'tree-hang-b': (2, 5)},
    'weir': {'weir-run': (2, 9), 'weir-run-b': (2, 6)},
    'noose': {'noose-hang': (2, 7), 'noose-hang-b': (2, 5)},
    'thicket': {'thicket-stand': (3, 8), 'thicket-hang': (3, 8)},
    'copse': {'copse-top': (3, 3), 'copse-mid': (3, 2), 'copse-foot': (3, 3)},
    'scar': {'scar-top': (3, 3), 'scar-seg': (3, 4), 'scar-foot': (3, 3)},
    'ruts': {'ruts-stand': (2, 3), 'ruts-stand-b': (3, 4)},
}
CLEFT_STEP = 2
ANCHORS = {
    'forest-1-tree-cave': (('hang', 'tree-hang', 5), ('hang', 'tree-hang-b', 12), ('hang', 'tree-hang', 21), ('hang', 'tree-hang-b', 29), ('hang', 'tree-hang', 34)),
    'forest-weir-den': (('hang', 'weir-run', 4), ('hang', 'weir-run-b', 9), ('hang', 'weir-run-b', 18), ('hang', 'weir-run', 26), ('hang', 'weir-run-b', 33),
                        ('hang', 'weir-run', 41), ('hang', 'weir-run-b', 47), ('hang', 'weir-run', 54)),
    'forest-noose-den': (('hang', 'noose-hang', 5), ('hang', 'noose-hang-b', 13), ('hang', 'noose-hang-b', 22), ('hang', 'noose-hang', 31), ('hang', 'noose-hang-b', 40),
                         ('hang', 'noose-hang', 49), ('hang', 'noose-hang-b', 57), ('hang', 'noose-hang', 67), ('hang', 'noose-hang-b', 74)),
    'forest-thicket-cave': (('stand', 'thicket-stand', 4), ('hang', 'thicket-hang', 11), ('stand', 'thicket-stand', 19), ('hang', 'thicket-hang', 28),
                            ('stand', 'thicket-stand', 37), ('hang', 'thicket-hang', 45), ('stand', 'thicket-stand', 54), ('hang', 'thicket-hang', 62),
                            ('stand', 'thicket-stand', 71)),
    'forest-copse-den': (('trunk', 'copse', 6), ('trunk', 'copse', 19), ('trunk', 'copse', 34), ('trunk', 'copse', 45), ('trunk', 'copse', 62), ('trunk', 'copse', 73)),
    'forest-scar-den': (('cleft', 'scar', 48),),
    'forest-ruts-cave': (('stand', 'ruts-stand-b', 9), ('stand', 'ruts-stand', 17), ('stand', 'ruts-stand', 28), ('stand', 'ruts-stand-b', 35),
                         ('stand', 'ruts-stand', 49), ('stand', 'ruts-stand-b', 59), ('stand', 'ruts-stand', 71)),
    'forest-midges-den': (('hang', 'curtain', 11), ('hang', 'curtain-b', 20), ('hang', 'curtain', 31), ('hang', 'curtain-b', 43), ('hang', 'curtain', 52),
                          ('hang', 'curtain-b', 63), ('hang', 'curtain', 72)),
}


def anchored(room, count, cells, floor, look):
    """[(piece, column, row)] of the anchored motifs of `room`: `cells` are the rock's, their lowest row in a column is the roof's edge."""
    def roof(col, wide):
        return max(0, min(max((r for r, c in cells if c == col + i and r < floor // 2), default=0) for i in range(wide)))

    placed = []
    for kind, name, col in ANCHORS.get(room, ()):
        if kind == 'hang':
            placed.append((name, col, roof(col, look.faces[name][0])))
        elif kind == 'stand':
            placed.append((name, col, floor - look.faces[name][1]))
        else:
            top, foot = f'{name}-top', f'{name}-foot'
            body = f'{name}-mid' if kind == 'trunk' else f'{name}-seg'
            step = 0 if kind == 'trunk' else CLEFT_STEP
            top_h, body_h = look.faces[top][1], look.faces[body][1]
            end = floor - look.faces[foot][1]
            # counted up from the floor, so the foot stands on it: what is over the roof's edge lies behind the rock
            count_body = max(0, -(-(end - top_h - roof(col, look.faces[top][0])) // body_h))
            row = end - top_h - count_body * body_h
            placed.append((top, col, row))
            for k in range(1, count_body + 1):
                placed.append((body, col - k * step, row + top_h + (k - 1) * body_h))
            placed.append((foot, col - (count_body + 1) * step, end))
    for name, col, row in placed:
        if col < 1 or col + look.faces[name][0] > count - 1:
            raise ValueError(f'cave room {room}: the anchored {name} at column {col} leaves the room')
    return placed


def stone_look(name):
    """The look of the stone cave room `name`: the shared rock, or its own wall when its entry in ROOMS types a `tileset` (#997)."""
    own = ROOMS.get(name, {})
    if name in WALLS:
        wall = WALLS[name]
        small, large = f'{wall}-a', f'{wall}-l'
        own = {'tileset': f'forest/cave-{wall}', 'faces': {small: (2, 2), large: (4, 3)}, 'cracks': (small, large, small, 'crack-m1', small, large)}
        if wall in ANCHORED_FACES:   # its motifs are anchored: only plain cracks are strewn
            own = {'tileset': f'forest/cave-{wall}', 'faces': ANCHORED_FACES[wall], 'cracks': ('crack-m1', 'crack-m2', 'crack-m3')}
    if 'tileset' not in own:
        return STONE
    return STONE._replace(tileset=own['tileset'], faces={**STONE.faces, **own.get('faces', {})}, cracks=own.get('cracks', STONE.cracks))


def family(look):
    """The look a look is one of: BURROW, LODGE, or STONE for the shared rock and every cave with a wall of its own (#997)."""
    if look.tileset.startswith(LODGE.tileset):
        return LODGE
    return BURROW if look.tileset.startswith(BURROW.tileset) else STONE


def _ceiling_stack(text):
    """[(top row, column, columns, underside row)] of every solid block named CEILING, in tiles. A block hangs from the top of the map, or from the underside of
    other blocks that cover all its columns (a step of a tall cave's ceiling, #981)."""
    blocks = []
    for obj in ET.fromstring(text).iter('object'):
        if obj.get('name') == CEILING:
            x, y, width, height = (int(float(obj.get(k))) for k in ('x', 'y', 'width', 'height'))
            if y % TILE or x % TILE or width % TILE or height % TILE:
                raise ValueError(f'{CEILING} at x {x}: it must lie on the tile grid')
            blocks.append((y // TILE, x // TILE, width // TILE, height // TILE))
    bottoms, found = {}, []   # column -> the lowest underside laid so far
    for top, column, width, height in sorted(blocks):
        if top and any(bottoms.get(c, 0) != top for c in range(column, column + width)):
            raise ValueError(f'{CEILING} at x {column * TILE}, y {top * TILE}: it must hang from y 0 or from the underside of other {CEILING} blocks')
        bottoms.update({c: max(bottoms.get(c, 0), top + height) for c in range(column, column + width)})
        found.append((top, column, width, top + height))
    return found


def ceiling_blocks(text):
    """[(column, columns, rows)] of every solid block named CEILING, in tiles: `rows` is how far its underside lies from the top of the map."""
    return [(column, columns, rows) for _, column, columns, rows in _ceiling_stack(text)]


def ceiling_profile(text, room):
    """[depth] per room px column: how many px the solid ceiling of `room` comes down from its top there, 0 without one. A column under no block (a den's
    open shaft) has the depth of the blocks that hang from the top; a step of a tall cave's ceiling (#981) makes it deeper under itself."""
    _, room_x, _, width, _ = room
    stack = _ceiling_stack(text)
    base = max((rows * TILE for top, column, _, rows in stack if not top and room_x <= column * TILE < room_x + width), default=0)
    profile = [base] * width
    for _, column, columns, rows in stack:
        for px in range(max(column * TILE - room_x, 0), min((column + columns) * TILE - room_x, width)):
            profile[px] = max(profile[px], rows * TILE)
    return profile


def ceiling(text, room):
    """How many px the solid ceiling of `room` comes down from its top at the lowest, 0 without one."""
    return max(ceiling_profile(text, room), default=0)


def extra_rows(room):
    """The room tile rows of `room` over a cave of one screen: what was typed for one screen stretches over them (#981)."""
    return max(room[4] // TILE - ONE_SCREEN_ROWS, 0)


def platform_travel(x, y, width, props):
    """(left, right, highest top) of everything a running platform authored at x, y passes over."""
    back, ahead = float(props.get('offNeg', 0)) * PLATFORM_UNIT, float(props.get('offPos', 0)) * PLATFORM_UNIT
    if props.get('isVertical') == 'true':
        return x, x + width, y - back
    return x - back, x + width + ahead, y


def reach(text, room):
    """[limit] per room px column: how low the rock may come there (room y). The floor is a surface, so every column has one.
    Never higher than the solid ceiling: where the hero's head stops, the rock behind may reach."""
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
                if kind != 'Wall' and obj.get('name') != CEILING and 0 <= x < width:   # a floor or a platform: the hero jumps off its top
                    bounds.append((x - STEP_OUT, x + w + STEP_OUT, y - BODY - APEX - HEADROOM))
            elif kind == PLATFORM and 0 <= x < width:
                x0, x1, top = platform_travel(x, y, w, _props(obj))
                bounds.append((x0 - STEP_OUT, x1 + STEP_OUT, top - BODY - APEX - HEADROOM))
            elif kind == FALLING and 0 <= x < width:   # the hero jumps off it at its resting top, before it drops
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
    low_rock = ceiling_profile(text, room)
    return [max(low_rock[px], min(low + SLOPE * max(x0 - px, 0, px - x1) for x0, x1, low in bounds)) for px in range(width)]


def _hung(hung_from, count):
    """The depth in px of the solid ceiling of each of `count` columns: `hung_from` is one depth for all, or the profile per px (`ceiling_profile`)."""
    if isinstance(hung_from, (list, tuple)):
        return [hung_from[c * TILE] for c in range(count)]
    return [hung_from] * count


def _rock_cells(room, limits, hung_from=0, look=STONE):
    """(cells, horns): the (row, column) room tiles the roof and the buttresses fill, and [(piece, column, row)] of the horns.
    `hung_from` is the depth in px of the solid ceiling, or its profile per px: the back roof and the buttresses hang from its underside."""
    name, _, _, width, _ = room
    spec, count = ROOMS[name], width // TILE
    cap = [min(limits[c * TILE:(c + 1) * TILE]) for c in range(count)]
    hung = _hung(hung_from, count)
    low = [h // TILE for h in hung]
    tall = extra_rows(room) > 0
    roof = [min(cap[c], hung[c] + DEEPEST) for c in range(count)]
    depth = [min(low[c] + spec['roof'][c], max(int(roof[c] // TILE), 0)) for c in range(count)]
    shaft = range(*spec.get('shaft', (0, 0)))   # a den's open shaft (#995): the columns the hero falls through hold no roof, horn or lintel
    cells = {(r, c) for c in range(count) for r in range(-ROWS_ABOVE, depth[c]) if c not in shaft}
    for left, ends in zip((True, False), spec['sides']):
        wall = low[0 if left else count - 1]   # a buttress hangs from the ceiling at its wall
        for r in range(wall, wall + ends // TILE + 1):
            middle = (r - wall) * TILE + TILE / 2
            if middle >= ends:
                break
            thick = round(SIDE_PX * (1 - middle / ends) ** SIDE_POWER / TILE)
            for k in range(1, thick + 1):
                c = k if left else count - 1 - k   # column 0 and count-1 are the game's own rock walls
                if (r + 1) * TILE <= cap[c] and c not in shaft:   # no ceiling over a den's shaft: a buttress there would end in a flat cut
                    cells.add((r, c))
        edge = 0 if left else count - 1
        cells |= {(r, edge) for r in range(-ROWS_ABOVE, wall + 1) if r < 0 or (r + 1) * TILE <= cap[edge] or (not tall and cap[edge] > hung[edge])}   # no wall head where the reach rule leaves a tall cave's start ledge (#981) too little room, or a flier beside the wall none at all (#1097)
    if family(look) is not STONE:
        cells = _sloped(cells, low, count)
    horns, taken = [], set()
    for col, piece in spec['horns']:
        while piece:
            w, h = look.horns[piece]
            span = range(col, col + w)
            top = depth[col]
            if col + w <= count and not any(c in shaft for c in span) and all(depth[c] == top and (top + h) * TILE <= roof[c] for c in span) \
                    and not any((r, c) in cells or (r, c) in taken for c in span for r in range(top, top + h)) \
                    and not (family(look) is not STONE and any((top - 1, c) in cells and not {(top - 1, c - 1), (top - 1, c + 1)} <= cells for c in span)):   # no root under a slant
                horns.append((piece, col, top))
                taken |= {(r, c) for c in span for r in range(top, top + h)}
                break
            piece = look.smaller[piece]
    return cells, horns


def _sloped(cells, low, count):
    """`cells` without what would give packed earth a straight side: below the ceiling a column goes at most one row deeper than the column beside it, so
    every side is a run of one-tile steps, which the burrow's `mass-under-*` pieces draw as one slant. The wall columns are the room's edges and keep their depth."""
    deep = [0] * count
    for c in range(count):
        while (low[c] + deep[c], c) in cells:
            deep[c] += 1
    inner = range(1, count - 1)
    for c in (*inner, *reversed(inner)):
        deep[c] = min(deep[c], deep[c - 1] + 1, deep[c + 1] + 1)
    return {(r, c) for r, c in cells if not 0 < c < count - 1 or r < low[c] + deep[c]}


def _back_wall(layer, first_col, count, room_rows):
    """The gradient: one band per room tile row, the same across the room, so no seam and no step runs along the wall. A taller cave (#981) spreads the same
    bands over its height, so it is light at the top and near black at the floor as a cave of one screen is."""
    spread = BANDS + max(room_rows - ONE_SCREEN_ROWS, 0)
    for r in range(-ROWS_ABOVE, room_rows):
        index = max(r, 0) * BANDS // spread
        piece = f'band-{index:02d}' if index < BANDS else 'band-deep'
        for c in range(first_col - BLEED, first_col + count + BLEED):
            layer.stamp(piece, c, r + ROWS_ABOVE)


def grains(count, rows, variant, kinds=GRAINS):
    """{(row, column): piece index} of the grain over `count` columns and `rows` rows: by the cell hash, never the piece of the
    cell on its left or above it."""
    found = {}
    for r in range(rows):
        for c in range(count):
            pick = variant(r, c, kinds)
            while pick in (found.get((r - 1, c)), found.get((r, c - 1))):
                pick = (pick + 1) % kinds
            found[r, c] = pick
    return found


def _grain(layer, first_col, count, room_rows, variant, kinds=GRAINS):
    for (r, c), pick in grains(count + 2 * BLEED, room_rows + ROWS_ABOVE, variant, kinds).items():
        layer.stamp(f'grain-{pick:02d}', first_col - BLEED + c, r)


def _far(layer, first_col, room):
    """The far silhouettes, as typed for the room: columns and stalactites start behind the ceiling and the roof, none in the open."""
    for piece, col, row in ROOMS[room]['far']:
        layer.stamp(piece, first_col + col, row + ROWS_ABOVE)


def _cells(piece, col, row, look=STONE):
    wide, high = look.faces[piece]
    return {(row + j, col + i) for j in range(high) for i in range(wide)}


def lanes(text, room):
    """The (row, column) room cells a flier's body passes over: no medium stone is strewn there, its pale face would take the
    flier's edge away (D76)."""
    _, room_x, room_y, width, _ = room
    cells = set()
    for group in ET.fromstring(text).findall('objectgroup'):
        ox, oy = float(group.get('offsetx', 0)), float(group.get('offsety', 0))
        for obj in group.findall('object'):
            x, y = float(obj.get('x', 0)) + ox - room_x, float(obj.get('y', 0)) + oy - room_y
            if obj.get('type') not in FLIERS or not 0 <= x < width:
                continue
            props = _props(obj)
            back, ahead = float(props.get('offNeg', 0)) * TILE, float(props.get('offPos', 0)) * TILE
            w, h = float(obj.get('width')), float(obj.get('height'))
            if props.get('isVertical') == 'true':
                y, h = y - back, h + back + ahead
            else:
                x, w = x - back, w + back + ahead
            cells |= {(r, c) for r in range(int(y // TILE), int((y + h - 1) // TILE) + 1)
                      for c in range(int(x // TILE), int((x + w - 1) // TILE) + 1)}
    return cells


def strew(room, count, taken, variant, lane=frozenset(), look=STONE, extra=0):
    """[(piece, column, row)] of the medium things of a room `count` columns wide, off the `taken` (row, column) cells: in every
    block the first piece and place that fit, both starting where the cell hash says. No stone over a `lane` cell. A room `extra` rows taller than one screen
    has them `extra` rows farther down."""
    seed, placed, used, bottom = len(room), [], set(taken), STREW_BOTTOM + extra
    for index, top in enumerate(range(STREW_TOP, bottom, STREW_ROWS)):
        for left in range(1 + index * STREW_COLUMNS // 2 % STREW_COLUMNS, count - 1, STREW_COLUMNS):
            pool = (look.stones, look.cracks)[(left // STREW_COLUMNS + index) % 2]
            start, shift = variant(top + seed, left, len(pool)), variant(left, top + seed, STREW_COLUMNS * STREW_ROWS)
            tries = ((pool[(start + turn) % len(pool)], (shift + step) % (STREW_COLUMNS * STREW_ROWS))
                     for step in range(STREW_COLUMNS * STREW_ROWS) for turn in range(len(pool)))
            for piece, place in tries:
                col, row = left + place % STREW_COLUMNS, top + place // STREW_COLUMNS
                wide, high = look.faces[piece]
                cells = _cells(piece, col, row, look)
                near = any(p == piece and abs(c - col) < STREW_APART[0] and abs(r - row) < STREW_APART[1] for p, c, r in placed)
                pale = piece in look.stones and cells & lane
                if col + wide <= count - 1 and row + high <= bottom and not near and not pale and not cells & used:
                    placed.append((piece, col, row))
                    used |= cells
                    break
    return placed


def _face(layer, first_col, room, count, variant, lane, look=STONE, extra=0, grown=()):
    """The wall's features: the large and medium ones where they are typed for the room, more medium ones strewn around them
    (`strew`), then a small crack or stone in every block between, picked and shifted by the cell hash, never the same piece
    twice within SCATTER_APART tiles."""
    typed_ones = ROOMS[room]['face']
    taken = set().union(*(_cells(*feature, look) for feature in (*typed_ones, *grown)))
    typed_ones = [f for f in typed_ones if not any(_cells(*f, look) & _cells(*g, look) for g in grown)]   # a motif wins over a stone
    medium = strew(room, count, taken, variant, lane, look, extra)
    taken = taken.union(*(_cells(*feature, look) for feature in medium))
    for piece, col, row in (*typed_ones, *grown, *medium, *scatter(room, count, taken, variant, look, extra)):
        layer.stamp(piece, first_col + col, row + ROWS_ABOVE)


def scatter(room, count, taken, variant, look=STONE, extra=0):
    """[(piece, column, row)] of the small things of a room `count` columns wide, off the `taken` (row, column) cells, `extra` rows farther down in a taller room."""
    seed, placed, used = len(room), [], set(taken)
    for index, top in enumerate(range(SCATTER_TOP, SCATTER_BOTTOM + extra, SCATTER_ROWS)):
        for left in range(1 + index % SCATTER_COLUMNS, count - 1, SCATTER_COLUMNS):
            pool = (look.veins, look.pebbles)[(left // SCATTER_COLUMNS + index) % 2]
            start = variant(top + seed, left, len(pool))
            for turn in range(len(pool)):
                piece, high = pool[(start + turn) % len(pool)]
                col = left + variant(left, top + seed, SCATTER_COLUMNS)
                row = top + variant(top * 3, left + seed, SCATTER_ROWS)
                cells = {(row + j, col) for j in range(high)}
                near = any(p == piece and abs(c - col) < SCATTER_APART and abs(r - row) < SCATTER_APART for p, c, r in placed)
                if col < count - 1 and not near and not cells & used:
                    placed.append((piece, col, row))
                    used |= cells
                    break
    return placed


def floor_row(text, room):
    """The room tile row whose top the hero walks on: of the solid blocks that reach the room's bottom, the top with the most width. A pit's own
    bottom reaches it too and is narrow (the logs den, #1097)."""
    _, room_x, room_y, width, height = room
    widths = {}
    for group in ET.fromstring(text).findall('objectgroup'):
        if group.get('name') != 'Collisions':
            continue
        for o in group.findall('object'):
            x, top = float(o.get('x')), float(o.get('y')) - room_y
            if o.get('type') is None and room_x <= x < room_x + width and top + float(o.get('height')) == height:
                widths[top] = widths.get(top, 0) + float(o.get('width'))
    return int(max(widths, key=widths.get)) // TILE


def floors(text):
    """{play-layer column: the floor row of its cave}."""
    return {c: floor_row(text, room) for room in caves(text)
            for c in range(room[1] // TILE, (room[1] + room[3]) // TILE)}


def _rock(layer, first_col, room, limits, floor, variant, hung_from, look=STONE):
    count = room[3] // TILE
    depths = _hung(hung_from, count)
    cells, horns = _rock_cells(room, limits, hung_from, look)
    hung = {(row - 1, col + i) for piece, col, row in horns for i in range(look.horns[piece][0])}
    shaft = range(*ROOMS[room[0]].get('shaft', (0, 0)))
    lintels = {c for c in range(count)   # over a high ledge the roof thins to a lintel along the top edge, never to nothing
               if (depths[c] // TILE, c) not in cells and c not in shaft and min(limits[c * TILE:(c + 1) * TILE]) >= depths[c] + LINTEL_PX}
    taken = {(row, col + i) for piece, col, row in horns for i in range(look.horns[piece][0])}
    lintels = {c for c in lintels if (depths[c] // TILE, c) not in taken}   # a horn stands there instead
    filled = cells | {(depths[c] // TILE, c) for c in lintels}   # the mass runs into a lintel without a rim or a ragged edge: no gap between them
    for r, c in sorted(cells):
        under = (r + 1, c) not in filled and (r, c) not in hung
        left = c > 0 and (r, c - 1) not in filled
        right = c < count - 1 and (r, c + 1) not in filled
        if under:
            piece = ('mass-under-both' if left and right else 'mass-under-left' if left else 'mass-under-right' if right
                     else ('mass-under-a', 'mass-under-b')[variant(r, c, 2)])
        else:
            piece = 'mass-left' if left else 'mass-right' if right else ('mass-a', 'mass-b')[variant(r, c, 2)]
        layer.stamp(piece, first_col + c, r + ROWS_ABOVE)
    for c in sorted(lintels):   # an open end of a run slants, never a square side (the wall columns are the room's edges)
        low = depths[c] // TILE
        left = c > 0 and (low, c - 1) not in filled
        right = c < count - 1 and (low, c + 1) not in filled
        piece = 'lintel-both' if left and right else 'lintel-left' if left else 'lintel-right' if right else 'lintel'
        layer.stamp(piece, first_col + c, low + ROWS_ABOVE)
    for piece, col, row in horns:
        layer.stamp(piece, first_col + col, row + ROWS_ABOVE)
    for piece, col in ROOMS[room[0]]['mounds']:
        layer.stamp(piece, first_col + col, floor - look.mounds[piece][1] + ROWS_ABOVE)


def layers(text, new_layer, variant):
    """(wall, grain, far, face, rock): the five grids of a map with caves, or None. `new_layer(rows)` gives an empty map-wide stamp grid of that many
    rows, `variant(r, c, n)` the installer's cell hash."""
    rooms = caves(text)
    if not rooms:
        return None
    look = look_of(text)
    room_rows = rooms[0][4] // TILE
    wall, grain, far, face, rock = (new_layer(room_rows + ROWS_ABOVE) for _ in range(5))
    for room in rooms:
        name, x, y, width, height = room
        if name not in ROOMS:
            raise ValueError(f'cave room {name}: type its roof, horns, mounds, sides, face and far in tools/cave_rooms.py ROOMS')
        if y or height // TILE != room_rows or x % TILE or width % TILE or len(ROOMS[name]['roof']) != width // TILE:
            raise ValueError(f'cave room {name}: it must sit at y 0 on the tile grid and its roof row must have one entry per column')
        first_col = x // TILE
        _back_wall(wall, first_col, width // TILE, room_rows)
        _grain(grain, first_col, width // TILE, room_rows, variant, look.grains)
        _far(far, first_col, name)
        limits, floor, hung = reach(text, room), floor_row(text, room), ceiling_profile(text, room)
        grown = anchored(name, width // TILE, _rock_cells(room, limits, hung, look)[0], floor, look)
        _face(face, first_col, name, width // TILE, variant, lanes(text, room), look, extra_rows(room), grown)
        _rock(rock, first_col, room, limits, floor, variant, hung, look)
    return wall.rows, grain.rows, far.rows, face.rows, rock.rows
