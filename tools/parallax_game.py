#!/usr/bin/env python3
"""Installs the Forest parallax layers into the game (D108): assets and the layers of `assets/tiles/forest-{0,1,2,3}.tmx`.

    python3 tools/parallax_game.py            # copy the assets and (re)write the parallax layers of every forest map

What it does, idempotently (a second run changes nothing):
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
room that has one against the map's objects (rule B, cover time, the middle of long rooms). The pieces of each room are the lists
below.
"""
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
# The foreground of every room (#236, D113): room name -> pieces (piece, x, top y), x relative to the room. The near pieces (`near-*`,
# drawn by hand in art/parallax/forest/near/) frame the view from the top edge: a big top mass in the start corner (the canopy and the
# hanging fern in turn) and another in the end corner, right of the moon at the last camera (the sprig where only it fits). Rooms with a
# falling or thrown stone take no canopy: its hanging leaves could read as stones. Each piece was kept only where the room still passes
# rule B and the cover time with everything placed before it, with at least a fifth (canopy, fern) or 0.3 (sprig) of it on screen over
# the room at the first or last camera; one earlier thin piece (a curtain, the reeds) stays where fewer than three near pieces fit, and
# forest-0-lever keeps its broad-leaf clump (the bleed test needs a standing piece in the first room). The boss room keeps its reeds.
FOREST_1 = {
    # forest-1-escalators (#973): the room is 1072 px wide (three ledges, a RedMob and a stump after the wall, D271): the far-end fern moved +432
    'forest-1-escalators': (('near-canopy', -88, 0), ('near-fern', 972, 0)),
    # forest-1-traps (#973): the room is 1120 px wide (three bumps and a second puffball, D271): the far-end canopy moved +480
    'forest-1-traps': (('near-fern', -88, 0), ('near-canopy', 1020, 0)),
    # forest-1-mob (#973): the room grew to 1184 px (pits at room x 512 and 736, D271), so the far end carries the fern, the sprig and the curtain
    'forest-1-mob': (('near-canopy', -88, 0), ('near-fern', 1180, 0), ('vine-curtain', 120, 0), ('near-sprig', 1201, 0), ('near-canopy', 700, 0)),
    'forest-1-lever': (('near-fern', -88, 0), ('near-canopy', 540, 0), ('vine-curtain', 56, 0)),
    'forest-1-spider': (('near-fern', -88, 0), ('near-sprig', 1922, 0), ('roots-curtain', 164, -16)),
    # forest-1-bramble (#973): the entrance moved 128 px left (x 32 of the room), so the roots-curtain, the tall reeds and the clump of broad leaves left the start and the second thorn root clear
    'forest-1-bramble': (('near-fern', -88, 0), ('near-canopy', 540, 0)),
    'forest-1-climb': (('near-fern', -116, 0), ('near-sprig', 1060, 0)),
    # forest-1-route (#973): the room is 1184 px wide since a 352 px stretch (three steps and a tuft) lies between the bat and the lift; a foreground piece moves 1.6 times
    # the camera, so the pieces over the lift and the exit moved 1.6 x 352 = 563 px (the giants 2.2 x 352 = 774 px), which keeps them where the last camera saw them
    'forest-1-route': (('near-fern', -88, 0), ('near-canopy', 1421, 0)),
    # forest-1-guard (#973): the room is 1248 px wide (a 48 px pit, a floor and a 256 px pit crossed by two shelves after the beetle, D271): the far-end fern moved +480 (the fern moved a further +276, 1224 to 1500, and a hanging sprig stands at 1220: the pit bat's trip, room x 1123-1133 at y 140-283, is crossed by a piece of the 1.6 foreground whose extent meets x 1120 to 1485 and whose y meets that band, `parallax_mock.py` rule B)
    'forest-1-guard': (('near-canopy', -88, 0), ('near-fern', 1500, 0), ('near-sprig', 344, 0)),
    # forest-1-hive (#973): the room is 960 px wide (a pit, the stump and 320 px more floor before the rock): the end sprig moved 540 -> 1052 (1.6 x 320), the stem over the old floor is gone (it stood over the stump)
    'forest-1-hive': (('near-fern', -88, 0), ('near-sprig', 1257, 0)),
    'forest-1-tree': (('near-canopy', -88, 0), ('near-fern', 540, 0), ('roots-curtain', 40, -16)),
    # forest-1-deadfall (#973): the room is 1104 px wide (the stump, a second 256 px pit and two shelves): the end sprig stands at x 900, clear of the stone, the mob and the exit on the far bank
    'forest-1-deadfall': (('near-fern', -88, 0), ('near-sprig', 900, 0), ('vine-curtain', 120, 0)),
}
FOREST_0 = {
    'forest-0-lever': (('near-canopy', -128, 0), ('near-fern', 616, 0), ('clump-leaves', 592, 304),
                       ('vine-curtain', 76, 0)),
    # the #597 sample room: more stems and clumps than the others, so the giant leaves are not the only shapes
    'forest-0-ladder': (('near-fern', -88, 0), ('near-canopy', 1153, 0), ('roots-curtain', 172, 0),
                        ('rise-reeds', -32, 130), ('rise-reeds', 310, 130), ('rise-fern', 1157, 112),
                        ('clump-grass', 96, 294), ('clump-fern', 515, 304), ('clump-mixed', 820, 304),
                        ('tuft', 820, 296), ('tuft', 150, 296)),
    'forest-0-wall': (('near-canopy', -88, 0), ('near-fern', 1028, 0), ('vine-curtain', 76, 0)),
    'forest-0-platform': (('near-fern', -88, 0), ('near-sprig', 1052, 0), ('rise-reeds', -50, 130)),
    'forest-0-stone': (('near-fern', -88, 0), ('near-sprig', 871, 0), ('vine-curtain', 76, 0)),
    'forest-0-traps': (('near-fern', -88, 0), ('near-canopy', 796, 0), ('roots-curtain', 172, 0)),
}
FOREST_2 = {
    'forest-entry': (('near-canopy', -88, 0), ('near-fern', 692, 0), ('vine-curtain', 76, -16)),
    'forest-walls': (('near-fern', -128, 0), ('near-canopy', 468, 0), ('roots-curtain', 306, -16)),
    'forest-fissure': (('near-canopy', -88, 0), ('near-fern', 732, 0), ('vine-curtain', 76, 0), ('near-sprig', 484, 0)),
    'forest-roost': (('near-fern', -88, 0), ('near-sprig', 694, 0), ('roots-curtain', -115, -16)),
    'forest-hollow': (('near-fern', -88, 0), ('near-fern', 884, 0), ('vine-curtain', 76, 0)),   # a stone: no canopy (D113)
    'forest-gate': (('near-fern', -88, 0), ('vine-curtain', 76, 0)),   # #852: the lever-gated exit; since #947 a stone falls late in it: no canopy (D113) and no hanging piece by its column
    'forest-canopy': (('near-fern', -88, 0), ('near-sprig', 1410, 0), ('rise-fern', 1378, 112)),
    'forest-scree': (('near-fern', -88, 0), ('near-fern', 916, 0)),
    'forest-ditch': (('near-fern', -88, 0), ('near-canopy', 836, 0)),
    'forest-weir': (('near-fern', -88, 0), ('near-fern', 836, 0)),
    'forest-sieve': (('near-fern', -88, 0), ('near-canopy', 884, 0)),
    'forest-burrow': (('near-fern', -88, 0), ('near-canopy', 1124, 0)),
    'forest-swing': (('near-fern', -88, 0), ('near-canopy', 788, 0)),
    'forest-verge': (('near-fern', -88, 0),),   # two stones: no canopy (D113)
}
FOREST_3 = {
    'forest-nest': (('near-fern', -88, 0),),   # a thrower, rotten logs or a stone: no canopy (D113)
    'forest-perch': (('near-fern', -88, 0),),   # a thrower, rotten logs or a stone: no canopy (D113)
    'forest-burr': (('near-fern', -88, 0),),   # a thrower, rotten logs or a stone: no canopy (D113)
    'forest-quill': (('near-fern', -88, 0),),
    'forest-tumble': (('near-fern', -200, 0),),
    'forest-ruts': (('near-fern', -330, 0),),
    'forest-cones': (('near-fern', -88, 0),),   # a thrower: no canopy (D113)
    # a stone: no canopy (D113)
    'forest-glade': (('near-fern', -88, 0), ('roots-curtain', 60, -16)),
    # none over the Bat above the ledge (x 248 to 264, D243); a thrower: no canopy (D113)
    'forest-ridge': (('near-fern', -88, 0), ('near-sprig', 1398, 0)),
    'forest-copse': (('near-fern', -88, 0), ('near-sprig', 1878, 0)),
    'forest-teeth': (('near-fern', -88, 0),),   # a stone or a thrower: no canopy (D113)
    'forest-chimes': (('near-fern', -88, 0),),
    'forest-wolfrun': (('near-fern', -88, 0),),   # a stone or a thrower: no canopy (D113)
    'forest-thicket': (('near-fern', -200, 0),),
    'forest-brow': (('near-fern', -88, 0),),   # a thrower: no canopy (D113)
    'forest-fork': (('near-fern', -88, 0), ('vine-curtain', 76, 0)),   # a stone: no canopy (D113), and no hanging piece right of it in this list (it would sweep over the stone's column; MIDDLE's are measured)
}
# The giant near leaves of every room (#597, D143; sharp since #970): in the room's own nearer group `foreground-near-<room>` at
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
NEAR = {
    # forest-1-escalators (#973): the room is 1072 px wide; the low giant that stood at x 560 left (it hid 37 % of the stump's ledge, the gate allows 35 %)
    'forest-1-escalators': (('edge-giant-left', -160, 48), ('edge-giant-low-a', -80, 280), ('edge-giant-low-b', 160, 304)),
    # forest-1-traps (#973): the room is 1120 px wide with a 176 px pit at room x 864 (D271): the low giant that stood at its far end is gone (validateParallax: no leaf over a pit, wherever it fits)
    'forest-1-traps': (('edge-giant-low-a', -80, 280), ('edge-giant-low-b', 180, 304), ('edge-giant-low-a', 64, 304)),
    # forest-1-mob (#973): pits at room x 512 and 736 and a camera that runs 544 px, so a low giant sweeps 650 px: only the three left of the first pit stay, the two that stood near the exit are gone (validateParallax: no leaf over a pit)
    'forest-1-mob': (('edge-giant-left', -128, 48), ('edge-giant-low-a', -56, 304), ('edge-giant-low-b', 170, 304)),
    'forest-1-lever': (('edge-giant-left', -128, 48), ('edge-giant-right', 416, 176), ('edge-giant-low-a', -80, 280),
                       ('edge-giant-low-b', 160, 304), ('edge-giant-low-c', 376, 272)),
    # forest-1-spider (#973): two pits at room x 416 and 640 (D271); a low giant sweeps over a pit unless it stands left of x 400 or right of x 1296 in this list, so the mid-room clumps moved to those two sides
    'forest-1-spider': (('edge-giant-left', -205, 48), ('edge-giant-right', 2445, 176), ('edge-giant-low-a', -56, 304),
                        ('edge-giant-low-b', 204, 304), ('edge-giant-low-c', 120, 304), ('edge-giant-low-b', 2265, 304),
                        ('edge-giant-low-a', 48, 304), ('edge-giant-low-c', 2461, 272), ('edge-giant-low-a', 2221, 304)),
    # forest-1-bramble (#973): the left giant moved from -112 to -205 (the entrance is now at room x 32, as the hive's and the spider's)
    'forest-1-bramble': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280), ('edge-giant-low-b', 160, 304),
                         ('edge-giant-low-c', 352, 272)),
    # forest-1-climb (#973): the room is 880 px wide (a deck of two rocks and a tuft after the lift), so the camera runs 240 px and a low giant sweeps 288 px: only the one left of the pit stays, the one at the far end moved 1.6 x 240 further
    'forest-1-climb': (('edge-giant-left', -128, 48), ('edge-giant-low-a', -96, 280),
                       ('edge-giant-low-d', 960, 272)),
    'forest-1-route': (('edge-giant-left', -170, 48), ('edge-giant-right', 1676, 112), ('edge-giant-low-a', -80, 280),
                       ('edge-giant-low-b', 1386, 304), ('edge-giant-low-c', 1647, 272), ('edge-giant-low-a', 64, 304)),
    'forest-1-guard': (('edge-giant-left', -112, 48), ('edge-giant-low-a', -80, 280),
                       ('edge-giant-low-b', 176, 304), ('edge-giant-low-c', 409, 288),
                       ('edge-giant-low-a', 64, 304)),
    # forest-1-hive (#973): the pit at room x 256-304 (D271); low-b moved left of it (160 -> 96), so no giant leaf sweeps over the pit
    'forest-1-hive': (('edge-giant-left', -205, 48), ('edge-giant-right', 1386, 208), ('edge-giant-low-a', -80, 280)),
    'forest-1-tree': (('edge-giant-left', -128, 48), ('edge-giant-low-a', -80, 280), ('edge-giant-low-b', 160, 304),
                      ('edge-giant-low-c', 376, 288), ('edge-giant-low-d', 272, 272), ('edge-giant-low-d', 582, 272)),
    # forest-1-deadfall (#973): no low giant fits in the wide room's middle (every x sweeps over one of its two pits), so low-c is gone
    'forest-1-deadfall': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280), ('edge-giant-low-b', 160, 304)),
    'forest-0-lever': (('edge-giant-left', -179, 48), ('edge-giant-right', 602, 368), ('edge-giant-low-a', -128, 280),
                       ('edge-giant-low-b', 136, 304), ('edge-giant-low-c', 489, 288), ('edge-giant-low-d', 352, 272)),
    'forest-0-ladder': (('edge-giant-left', -128, 48), ('edge-giant-right', 1331, 112), ('edge-giant-low-a', 40, 280),
                        ('edge-giant-low-b', 363, 304), ('edge-giant-low-c', 543, 304),
                        ('edge-giant-low-d', 1134, 272), ('edge-giant-low-a', 731, 304),
                        ('edge-giant-low-a', 926, 304), ('edge-giant-low-d', 1302, 272)),
    'forest-0-wall': (('edge-giant-left', -112, 48), ('edge-giant-low-a', -80, 280), ('edge-giant-low-b', 161, 304),
                      ('edge-giant-low-c', 578, 288), ('edge-giant-low-d', 1019, 304), ('edge-giant-low-a', 1104, 304),
                      ('edge-giant-low-a', 1254, 280)),
    'forest-0-platform': (('edge-giant-left', -144, 48), ('edge-giant-right', 1160, 176),
                          ('edge-giant-low-a', -56, 304), ('edge-giant-low-b', 170, 304),
                          ('edge-giant-low-c', 597, 288), ('edge-giant-low-d', 1046, 304),
                          ('edge-giant-low-d', 487, 272), ('edge-giant-low-a', 1126, 304),
                          ('edge-giant-low-d', 1276, 272)),
    'forest-0-stone': (('edge-giant-left', -112, 48), ('edge-giant-low-a', -80, 280), ('edge-giant-low-b', 474, 304),
                       ('edge-giant-low-a', 64, 304)),
    'forest-0-traps': (('edge-giant-left', -128, 48), ('edge-giant-low-a', -56, 304), ('edge-giant-low-b', 652, 304),
                       ('edge-giant-low-a', 96, 304), ('edge-giant-low-a', 758, 304), ('edge-giant-low-b', 928, 272)),
    'forest-entry': (('edge-giant-left', -128, 48), ('edge-giant-low-a', -56, 304), ('edge-giant-low-b', 421, 320),
                     ('edge-giant-low-a', 112, 320), ('edge-giant-low-a', 742, 304)),
    'forest-walls': (('edge-giant-left', -205, 48), ('edge-giant-right', 432, 176), ('edge-giant-low-a', -152, 280),
                     ('edge-giant-low-b', 207, 304), ('edge-giant-low-a', 0, 304), ('edge-giant-low-a', 454, 304)),
    'forest-fissure': (('edge-giant-left', -150, 48), ('edge-giant-low-a', -80, 280), ('edge-giant-low-b', 104, 304)),
    'forest-glade': (('edge-giant-left', -160, 48), ('edge-giant-low-a', -56, 304), ('edge-giant-low-b', 680, 304), ('edge-giant-low-c', 948, 288), ('edge-giant-low-d', 1215, 304), ('edge-giant-low-a', 48, 304), ('edge-giant-low-a', 819, 304), ('edge-giant-low-a', 1305, 304), ('edge-giant-low-d', 1485, 272)),
    'forest-roost': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280), ('edge-giant-low-b', 160, 304),
                     ('edge-giant-low-c', 584, 288), ('edge-giant-low-d', 784, 272)),
    'forest-hollow': (('edge-giant-left', -200, 48), ('edge-giant-low-a', -80, 280), ('edge-giant-low-b', 160, 304)),
    'forest-ridge': (('edge-giant-left', -144, 48), ('edge-giant-low-a', -80, 280), ('edge-giant-low-b', 952, 304)),
    'forest-gate': (('edge-giant-left', -144, 48), ('edge-giant-low-a', -80, 280), ('edge-giant-low-b', 160, 304)),
    'forest-canopy': (('edge-giant-left', -205, 48), ('edge-giant-right', 1709, 176), ('edge-giant-low-a', -80, 280),
                      ('edge-giant-low-b', 204, 304), ('edge-giant-low-c', 488, 288), ('edge-giant-low-d', 772, 304),
                      ('edge-giant-low-a', 1197, 304), ('edge-giant-low-b', 1481, 304), ('edge-giant-low-a', 64, 304),
                      ('edge-giant-low-a', 310, 304), ('edge-giant-low-a', 860, 304), ('edge-giant-low-a', 1327, 304)),
    'forest-scree': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280), ('edge-giant-low-b', 160, 304)),
    'forest-ditch': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-weir': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280), ('edge-giant-low-b', 160, 304)),
    'forest-sieve': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-burrow': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-swing': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-verge': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-nest': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-perch': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-burr': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -140, 280)),
    'forest-quill': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-tumble': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-ruts': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-cones': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-copse': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280), ('edge-giant-low-b', 160, 304)),
    'forest-teeth': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-chimes': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -152, 280)),
    'forest-wolfrun': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-thicket': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-brow': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -152, 280)),
    'forest-fork': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280), ('edge-giant-low-b', 160, 304)),
    'forest-boss': (('edge-giant-left', -323, 48), ('edge-giant-right', 269, 368), ('edge-giant-low-a', -80, 304),
                    ('edge-giant-low-b', 138, 304), ('edge-giant-low-d', 368, 272)),
}
# More low pieces in every room (#597, D143, author 2026-11-25: "add more of the bottom pieces that were there before, then they
# will be visible"): sharp reeds, ferns and clumps in the gaps between and beside the giant leaves, on top of the rooms' lists above.
MORE_BOTTOM = {
    # forest-1-escalators (#973): the tall rising pieces stand at both ends of the wide room (room x -58 and 1122); every spot between them covers a platform, the wall, the mob, the lever or the stump
    'forest-1-escalators': (('rise-reeds', -58, 130), ('rise-reeds', 1122, 130), ('clump-mixed', -96, 304), ('clump-fern', 80, 296),
                            ('tuft', 229, 296), ('clump-mixed', 443, 304)),
    # forest-1-traps (#973): the reeds moved 168 -> 330 (at the wide room's cameras they covered the first puffball) and the far clump 516 -> 900 (it covered the log)
    'forest-1-traps': (('rise-reeds', 330, 130), ('clump-mixed', -96, 304), ('clump-fern', 80, 304), ('tuft', 229, 296),
                       ('clump-mixed', 900, 304)),
    'forest-1-mob': (('rise-reeds', 569, 130), ('clump-fern', -96, 304), ('clump-leaves', 53, 304), ('tuft', 216, 296),
                     ('clump-mixed', 1000, 304), ('rise-reeds', 1475, 130)),
    'forest-1-lever': (('rise-reeds', 240, 130), ('clump-mixed', -96, 304), ('clump-fern', 80, 296), ('tuft', 229, 296),
                       ('tuft', 324, 296), ('clump-grass', 539, 304)),
    'forest-1-spider': (('rise-reeds', 172, 130), ('rise-fern', 1922, 112), ('clump-fern', -96, 304),
                        ('clump-leaves', 53, 294), ('clump-grass', 216, 304), ('clump-mixed', 338, 304),
                        ('clump-fern', 1809, 304)),
    'forest-1-bramble': (('clump-fern', -48, 304), ('tuft', 264, 296), ('clump-mixed', 431, 304)),
    'forest-1-climb': (('clump-mixed', -96, 304), ('clump-fern', 40, 296), ('tuft', 229, 296),
                       ('clump-mixed', 800, 304)),
    'forest-1-route': (('rise-fern', 1379, 112), ('clump-mixed', -96, 304), ('clump-fern', 1251, 304)),
    'forest-1-guard': (('rise-reeds', 0, 130), ('clump-mixed', -96, 304), ('clump-fern', 80, 304),
                       ('tuft', 229, 296), ('clump-fern', 444, 304), ('clump-leaves', 593, 304)),
    'forest-1-hive': (('rise-fern', 1269, 112), ('clump-mixed', -96, 304), ('clump-fern', 80, 304), ('tuft', 150, 284),
                      ('clump-mixed', 1305, 304)),
    'forest-1-tree': (('rise-reeds', 192, 130), ('clump-mixed', -96, 304), ('clump-fern', 80, 304), ('tuft', 229, 284),
                      ('tuft', 324, 296), ('clump-mixed', 443, 304)),
    # forest-1-deadfall (#973): the tuft moved 229 -> 300 (at the wide room's cameras it covered the trip vine)
    'forest-1-deadfall': (('clump-mixed', -96, 304), ('clump-fern', 80, 304), ('tuft', 300, 284), ('clump-mixed', 443, 304)),
    'forest-0-lever': (('rise-reeds', 192, 130), ('clump-fern', -48, 304), ('clump-leaves', 101, 304),
                       ('tuft', 320, 284)),
    'forest-0-ladder': (('clump-fern', -96, 304), ('clump-leaves', 323, 304), ('clump-mixed', 973, 304)),
    'forest-0-wall': (('rise-reeds', 168, 130), ('rise-reeds', 1096, 130), ('clump-mixed', -96, 304),
                      ('clump-fern', 80, 296), ('tuft', 327, 296), ('clump-fern', 595, 304),
                      ('clump-leaves', 849, 304), ('tuft', 1012, 284)),
    'forest-0-platform': (('rise-reeds', 168, 130), ('clump-fern', -96, 304),
                          ('clump-leaves', 53, 294), ('tuft', 308, 296), ('clump-mixed', 608, 304),
                          ('clump-fern', 887, 304)),
    'forest-0-stone': (('rise-fern', 865, 112), ('clump-mixed', -96, 304), ('clump-fern', 80, 296),
                       ('tuft', 329, 296), ('clump-leaves', 892, 294)),
    'forest-0-traps': (('rise-reeds', 168, 130), ('clump-fern', -96, 304), ('tuft', 53, 284),
                       ('clump-mixed', 540, 304), ('clump-fern', 716, 304)),
    'forest-entry': (('clump-fern', -96, 304), ('tuft', 53, 296)),
    'forest-walls': (('rise-fern', 440, 112), ('clump-fern', -48, 304), ('clump-leaves', 61, 294), ('clump-grass', 280, 304),
                     ('clump-fern', 402, 304)),
    'forest-fissure': (('clump-mixed', -96, 304), ('tuft', 80, 284), ('clump-fern', 175, 304),
                       ('tuft', 516, 296), ('rise-reeds', 307, 130)),
    'forest-glade': (('rise-fern', 1220, 112), ('clump-fern', -96, 304), ('clump-grass', 574, 304), ('clump-mixed', 888, 304), ('clump-fern', 1064, 304), ('tuft', 1213, 284)),
    'forest-roost': (('clump-mixed', -96, 304), ('clump-fern', -24, 296), ('tuft', 383, 296), ('clump-mixed', 621, 304)),
    'forest-hollow': (('clump-mixed', -96, 304), ('clump-mixed', 443, 304)),
    'forest-ridge': (('clump-mixed', -96, 304), ('clump-fern', 736, 304), ('clump-mixed', 1197, 304)),
    'forest-gate': (('clump-mixed', -96, 304), ('clump-fern', 160, 304), ('clump-mixed', 621, 304)),
    'forest-canopy': (('clump-mixed', -96, 304), ('clump-fern', 80, 304), ('clump-fern', 229, 304),
                      ('clump-fern', 450, 304), ('tuft', 599, 296), ('clump-fern', 694, 296), ('clump-leaves', 843, 304),
                      ('tuft', 1116, 296), ('clump-grass', 1203, 304), ('clump-mixed', 1325, 304)),
    'forest-scree': (('clump-mixed', -96, 304),),
    'forest-ditch': (('clump-mixed', -96, 304),),
    'forest-weir': (('clump-mixed', -96, 304),),
    'forest-sieve': (('clump-mixed', -96, 304),),
    'forest-burrow': (('clump-mixed', -96, 304),),
    'forest-swing': (('clump-mixed', -96, 304),),
    'forest-verge': (('clump-mixed', -96, 304),),
    'forest-nest': (('clump-mixed', -96, 304),),
    'forest-perch': (('clump-mixed', -96, 304),),
    'forest-burr': (('clump-mixed', -96, 304),),
    'forest-quill': (('clump-mixed', -96, 304),),
    'forest-tumble': (('clump-mixed', -96, 304),),
    'forest-ruts': (('clump-mixed', -96, 304),),
    'forest-cones': (('clump-mixed', -96, 304),),
    'forest-copse': (('clump-mixed', -96, 304),),   # a floor piece sweeps 768 px of objects to its left (factor 1.6), so only the start takes one
    'forest-teeth': (('clump-mixed', -96, 304),),
    'forest-chimes': (('clump-mixed', -200, 304),),
    'forest-wolfrun': (('clump-mixed', -96, 304),),
    'forest-thicket': (('clump-mixed', -96, 304),),
    'forest-brow': (('clump-mixed', -96, 304),),
    'forest-fork': (('clump-mixed', -96, 304), ('clump-fern', 80, 304)),
    'forest-boss': (('clump-fern', -96, 304), ('clump-leaves', 53, 304), ('clump-mixed', 216, 304), ('clump-fern', 392, 296)),
}
# The middle of the long rooms (#664, D153, author 2026-11-27: sample A of forest-1-spider): now and then a hanging piece between
# the ones at the ends, spread along the room with open sky between them, and a tall stem rising from the bottom where one fits.
# Where no stem fits further in, one stands partly out of view at an end of the room.
# `parallax_mock.check_middle` (validateParallax) sets the limits for every room: a long room added later gets its pieces here.
MIDDLE = {
    'forest-0-ladder': (('near-sprig', 729, 0),),
    'forest-0-wall': (('near-sprig', 498, 0), ('near-sprig', 760, 0)),
    'forest-0-platform': (('near-sprig', 240, 0), ('near-fern', 557, 0), ('rise-fern', 1048, 112)),   # fronds, not leaf blobs or vines, by the falling stone and its swaying vines
    'forest-0-stone': (('near-sprig', 643, 0), ('rise-reeds', 197, 130)),
    'forest-0-traps': (('near-sprig', 540, 0), ('rise-reeds', 532, 130)),
    'forest-1-mob': (('near-sprig', 536, 0), ('rise-reeds', -43, 130), ('rise-reeds', 804, 130)),
    # forest-1-climb (#973): the 880 px room's middle: hanging pieces at 292 and 777, a tall stem at 758
    'forest-1-climb': (('near-sprig', 292, 0), ('near-sprig', 534, 0), ('near-sprig', 700, 0), ('rise-reeds', -42, 130), ('rise-reeds', 600, 130)),
    'forest-1-climb': (('rise-reeds', 758, 130), ('rise-reeds', -42, 130), ('near-sprig', 512, 0), ('near-sprig', 292, 0), ('near-sprig', 768, 0)),
    'forest-1-spider': (('vine-curtain', 500, -16), ('near-sprig', 888, 0), ('near-sprig', 1405, 0), ('near-sprig', 1663, 0), ('rise-reeds', 1523, 130)),
    # forest-1-route (#973): the 1184 px room's middle: hanging pieces at 160, 700 and 1108 (none fits between, over the snail, the ladder and the stretch's tuft); no stem fits but the one out of view at -58
    'forest-1-route': (('near-sprig', 160, 0), ('near-canopy', 700, 0), ('near-sprig', 1108, 0), ('rise-reeds', -58, 130)),
    'forest-entry': (('near-sprig', 464, 0), ('rise-reeds', -41, 130)),
    'forest-glade': (('near-sprig', 810, 0), ('near-sprig', 1015, 0), ('rise-reeds', -73, 130), ('near-sprig', 491, 0), ('rise-reeds', 279, 130)),
    'forest-roost': (('near-fern', 336, 0), ('rise-fern', -244, 112), ('rise-fern', 694, 112)),
    'forest-hollow': (('near-sprig', 464, 0), ('rise-fern', 1001, 112)),   # review of #974: the reeds would cover the tuft on step A
    'forest-scree': (('near-sprig', 606, 0), ('near-sprig', 460, 0), ('rise-reeds', 216, 130), ('rise-fern', 1052, 112)),
    'forest-ditch': (('near-sprig', 422, 0), ('rise-reeds', 153, 130), ('rise-fern', 924, 112)),
    'forest-weir': (('near-sprig', 354, 0), ('rise-reeds', 196, 130), ('rise-reeds', 610, 130), ('near-sprig', 675, 0)),   # review of #974: the RedMob walks on step A (x 736-816)
    'forest-sieve': (('near-sprig', 354, 0), ('rise-reeds', 842, 130), ('near-sprig', 619, 0), ('rise-reeds', 207, 130)),
    'forest-burrow': (('near-sprig', 416, 0), ('rise-reeds', 114, 130), ('near-sprig', 770, 0), ('near-sprig', 1247, 0), ('rise-fern', 1359, 112)),
    'forest-swing': (('near-sprig', 398, 0), ('rise-reeds', 167, 130), ('rise-fern', 847, 112)),
    'forest-verge': (('near-sprig', 446, 0), ('near-sprig', 673, 0), ('rise-reeds', 502, 130), ('rise-reeds', -58, 130), ('rise-fern', 1090, 112)),
    'forest-ridge': (('near-sprig', 1016, 0), ('rise-fern', -231, 112), ('rise-fern', 1474, 112), ('near-sprig', 512, 0), ('near-sprig', 260, 0), ('near-sprig', 764, 0), ('rise-reeds', 375, 130)),
    'forest-gate': (('near-sprig', 464, 0), ('rise-reeds', -130, 130), ('rise-reeds', 231, 130)),
    'forest-canopy': (('near-sprig', 170, 0), ('near-sprig', 490, 0), ('rise-reeds', -75, 130), ('near-sprig', 720, 0), ('near-sprig', 950, 0)),   # #947: none over the coin of the climb (it hangs high, x 648 to 664)
    'forest-nest': (('near-sprig', 644, 0), ('near-sprig', 326, 0), ('near-sprig', 962, 0), ('near-sprig', 1230, 0), ('near-sprig', 1524, 0), ('rise-reeds', -58, 130), ('rise-fern', 1359, 112)),
    'forest-perch': (('near-sprig', 644, 0), ('near-sprig', 326, 0), ('near-sprig', 962, 0), ('near-sprig', 1262, 0), ('rise-reeds', 167, 130), ('rise-reeds', 1533, 130)),
    'forest-burr': (('near-sprig', 671, 0), ('near-sprig', 440, 0), ('rise-reeds', 190, 130), ('near-sprig', 1116, 0), ('rise-fern', 1346, 112), ('rise-fern', 1218, 112)),
    'forest-quill': (('near-sprig', 541, 0), ('near-sprig', 274, 0), ('near-sprig', 808, 0), ('near-sprig', 1069, 0), ('rise-reeds', 1015, 130), ('rise-reeds', 127, 130)),
    'forest-tumble': (('near-sprig', 631, 0), ('near-sprig', 319, 0), ('near-sprig', 942, 0), ('rise-reeds', 200, 130), ('rise-reeds', 914, 130),),
    'forest-ruts': (('near-sprig', 580, 0), ('near-sprig', 290, 0), ('near-sprig', 860, 0), ('rise-reeds', 177, 130), ('rise-reeds', 805, 130),),
    'forest-cones': (('near-sprig', 772, 0), ('near-sprig', 450, 0), ('near-sprig', 1094, 0), ('rise-reeds', -58, 130), ('near-sprig', 1392, 0), ('rise-reeds', 1655, 130)),
    'forest-copse': (('near-sprig', 517, 0), ('near-sprig', 985, 0), ('rise-reeds', -50, 130), ('near-sprig', 751, 0), ('near-sprig', 1548, 0), ('rise-fern', 2588, 112), ('near-sprig', 284, 0), ('near-sprig', 1219, 0), ('near-sprig', 2193, 0), ('near-sprig', 2440, 0)),
    'forest-teeth': (('near-sprig', 664, 0), ('near-sprig', 336, 0), ('rise-reeds', 190, 130), ('near-sprig', 1471, 0), ('near-sprig', 1114, 0), ('rise-reeds', 1525, 130)),
    'forest-chimes': (('near-sprig', 503, 0), ('near-sprig', 255, 0), ('near-sprig', 750, 0), ('rise-reeds', 610, 130)),
    'forest-wolfrun': (('rise-reeds', -58, 130), ('near-sprig', 580, 0), ('near-sprig', 294, 0), ('near-sprig', 930, 0), ('near-sprig', 1169, 0)),
    'forest-thicket': (('near-sprig', 605, 0), ('near-sprig', 306, 0), ('near-sprig', 904, 0), ('rise-reeds', -160, 130), ('rise-fern', 1103, 112)),
    'forest-brow': (('near-sprig', 554, 0), ('near-sprig', 281, 0), ('near-sprig', 789, 0), ('rise-reeds', 184, 130)),
    'forest-fork': (('near-sprig', 1359, 0), ('near-sprig', 797, 0), ('near-sprig', 516, 0), ('near-sprig', 1078, 0), ('near-sprig', 1921, 0), ('near-sprig', 1640, 0), ('near-sprig', 2202, 0), ('rise-reeds', 107, 130), ('rise-reeds', 2468, 130)),
    # forest-1-deadfall (#973): the wide room's middle: a hanging piece at 640 and one out of view at 1166, a stem out of view at 1274 (none fits over the far bank)
    # forest-1-guard (#973): the wide room's middle: two hanging pieces (640, 940) and a stem out of view at 1546; no stem or right giant fits (their sweep, 1.6 and 2.2 times the camera, covers the shelves, the beetle or the exit)
    'forest-1-guard': (('near-sprig', 640, 0), ('near-sprig', 940, 0), ('near-sprig', 1220, 0), ('rise-reeds', 1546, 130)),
    # forest-1-traps (#973): the wide room's middle: two hanging pieces (420, 760), a stem at 416 and one out of view at 1340 (none fits over the pit)
    'forest-1-traps': (('near-sprig', 420, 0), ('near-sprig', 760, 0), ('rise-reeds', 416, 130), ('rise-fern', 1340, 112)),
    'forest-1-deadfall': (('near-sprig', 640, 0), ('near-sprig', 1166, 0), ('rise-fern', 1274, 112)),
    'forest-1-hive': (('near-sprig', 491, 0), ('near-sprig', 249, 0), ('near-sprig', 715, 0), ('near-sprig', 1056, 0), ('rise-reeds', 184, 130)),
    # forest-1-escalators (#973): the wide room's middle
    'forest-1-escalators': (('near-sprig', 360, 0), ('near-sprig', 770, 0), ('near-sprig', 820, 0)),
}
# forest-4's rooms (#958): written by hand from a first rule, in their own module
from forest4_foreground import FOREST_4, MIDDLE_4, NEAR_4, MORE_BOTTOM_4
MIDDLE.update(MIDDLE_4)
NEAR.update({room: pieces for room, pieces in NEAR_4.items()})
MORE_BOTTOM.update(MORE_BOTTOM_4)
# every forest map and its rooms' sharp foreground
MAPS = {name: {room: pieces + MIDDLE.get(room, ()) + MORE_BOTTOM[room] for room, pieces in rooms.items()}
        for name, rooms in (('forest-0', FOREST_0), ('forest-1', FOREST_1), ('forest-2', FOREST_2), ('forest-3', FOREST_3), ('forest-4', FOREST_4))}
GAME_FOREGROUND = {room: pieces for rooms in MAPS.values() for room, pieces in rooms.items()}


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


def variant_from(column):
    """`variant` for a map whose column 0 was `column` of the level it was cut from, so its tiles stay the ones it came with."""
    return lambda r, c, count: variant(r, c + column, count)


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


def retile(rows, solid=frozenset(), edges=None, bare=frozenset(), outside=frozenset(), variant=variant):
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
    a cave's (`bare_cave`, last)."""
    edges = edges or {}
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

    def ground(r, c):   # past the map's sides and bottom, and in a stretch no room owns, the soil goes on; above its top is open air
        return r >= 0 and (not (r < height and 0 <= c < width) or c in outside or kinds[r][c] is not None)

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
                row[c] = FACES[0 if left else 1][variant(r, c, 2)]
            elif kind == 1:
                above = ground(r - 1, c)
                inner_l, inner_r = above and not ground(r - 1, c - 1), above and not ground(r - 1, c + 1)
                # a soil body unlike the cell on its left and the one above (both already final), so no two alike touch
                bodies = [v for v in BODY_VARIANTS if v != (row[c - 1] if c else 0) and v != (rows[r - 1][c] if r else 0)]
                row[c] = (INNER_ULR if inner_l and inner_r else INNER_UL if inner_l else INNER_UR if inner_r
                          else bodies[variant(r, c, len(bodies))])
            else:
                row[c] = GROUND[kind][1 if left == right else 0 if left else 2]
    for c, inside in sorted(edges.items()):   # inside: +1 where the room lies to the right of the column (its first column), -1 to the left
        faces = ROCK_RIGHT if inside > 0 else ROCK_LEFT
        run = []
        for r, row in enumerate(rows):
            if 0 <= c + inside < width and kinds[r][c + inside] is not None:
                break   # the floor: from the first row whose inner neighbour is ground on, the column is soil, never rock or a foot
            if row[c] in FACES[0] + FACES[1] + (PILLAR_TOP, PILLAR_BODY):
                run.append(r)
        for r in run:
            above = rows[r - 1][c] if r else 0
            options = [v for v in faces if v != above]
            rows[r][c] = options[variant(r, c, len(options))]
        if run:
            rows[run[-1]][c] = ROCK_FOOT[inside < 0]
    bare_cave(rows, bare, variant)
    return rows


def bare_cave(rows, columns, variant=variant):
    """The grass and moss out of a cave's `columns`, in place (#873): no cell changes between empty and drawn."""
    for r, row in enumerate(rows):
        for c in columns:
            gid = row[c]
            if gid in GROUND[0]:
                row[c] = CAVE_LIP[variant(r, c, len(CAVE_LIP))]
            elif gid in ROCK_FOOT:
                row[c] = CAVE_FOOT[ROCK_FOOT.index(gid)]
            elif gid in MOSSY_ROCK:
                row[c] = next(v for v in MOSSY_ROCK[gid] if not r or v != rows[r - 1][c])
            elif gid in (INNER_UL, INNER_UR, INNER_ULR):
                row[c] = CAVE_STONE[0]


def stone_floor(rows, columns, floors, variant=variant):
    """A cave's floor as bare stone, in place (#873): every drawn cell of `columns` from its floor row down that is not the lip,
    the room's bottom row and the bleed under it in the darker course. `floors` = {column: floor row}; nothing empty is filled."""
    for c in columns:
        for r in range(floors[c], len(rows)):
            if rows[r][c] and rows[r][c] not in CAVE_LIP:
                rows[r][c] = CAVE_STONE[variant(r, c, len(CAVE_STONE))] if r < pm.ROWS - 1 else CAVE_DEEP


def ceiling_cells(text):
    """{(column, row): depth in rows} of every cell of the solid blocks named `cave_rooms.CEILING`: a cave's low rock."""
    return {(c, r): rows for column, width, rows in cave_rooms.ceiling_blocks(text)
            for c in range(column, column + width) for r in range(rows)}


def lay_ceiling(rows, cells, variant=variant):
    """The ceiling's tiles over its cells, in place, after `retile` (which must not see them: a ceiling beside an end wall would
    turn the wall into soil): the dark course on top, bare stone, and the broken underside on its last row. The ceiling runs the
    whole width of the room, over the end walls, as the floor runs under them: a wall butts into it (`head`) and never crosses
    it, so the last row over a wall is plain stone."""
    for (c, r), depth in cells.items():
        under_wall = r == depth - 1 and (rows[depth][c] in ROCK_RIGHT + ROCK_LEFT + CAVE_HEAD)
        if under_wall:
            rows[depth][c] = CAVE_HEAD[rows[depth][c] in ROCK_LEFT + CAVE_HEAD[1:]]
        if r == depth - 1 and not under_wall:
            rows[r][c] = CEILING_UNDER[variant(r, c, len(CEILING_UNDER))]
        else:
            rows[r][c] = CAVE_STONE[variant(r, c, len(CAVE_STONE))] if r else CAVE_DEEP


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


def play_layer(text, rows, column=0):
    """The play rows as they are drawn (blocks with faces, the roots, a cave's ceiling and stone floor) and under them the deep soil. `column`
    is where the map's column 0 was in its level (`variant_from`)."""
    own, ceiling = variant_from(column), ceiling_cells(text)
    for c, r in ceiling:
        rows[r][c] = 0
    rows = lay_roots(retile(rows, solid_cells(text), edge_columns(text), cave_rooms.columns(text), outside_columns(text), own), hanging_roots(text))
    lay_ceiling(rows, ceiling, own)
    bled = pm.play_bleed(rows, FOREST_FIRST_GID, column)    # the Background's buried bottom row and the deep soil rows below
    stone_floor(bled, cave_rooms.columns(text), cave_rooms.floors(text), own)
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
    column = tmx.backdrop_x(root) // pm.TILE
    bled = play_layer(text, background_rows(text)[1], column)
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
    first_floor, floor_spots, floor_blank = info['forest/floor']   # mushrooms and sticks on the floors (D177)
    layer('floor-decor', map_columns, floor_decor.layer_grid(text, rows, first_floor, floor_spots, floor_blank,
                                                             sprites.SHEET_COLUMNS, len(rows), floor_decor.OUT_OF_TIER.get(map_name, frozenset())), props=scenery)
    layer('play-above', map_columns, pm.play_above(rows), f' offsety="{-pm.PLAY_ABOVE * pm.TILE}"', scenery)
    layer('play-below', map_columns, bled[pm.ROWS:], f' offsety="{pm.ROOM_H}"', scenery)
    text = text[:match.start(2)] + pm.csv(rows) + '\n' + text[match.end(2):]
    first_info = info['forest/fg']
    groups = []
    rooms = MAPS[map_name]   # a cave room is in neither list: it has no foreground (#873)
    # every room's sharp group first, then every room's near group: the game draws a room's groups in file order
    for prefix, factor, placed in (('foreground-', pm.FG_FACTOR, rooms), (pm.NEAR_PREFIX, pm.NEAR_FACTOR, {r: NEAR[r] for r in rooms})):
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


if __name__ == '__main__':
    install_assets()
    for name in MAPS:
        path = TILES / f'{name}.tmx'
        path.write_text(build(path.read_text(encoding='utf-8'), name), encoding='utf-8')
        print(path.relative_to(ROOT))
