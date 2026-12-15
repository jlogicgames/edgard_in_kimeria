"""The foreground of the rooms of forest-1 while the level is one long map (#977): parallax_game.py writes these pieces into it.

A room's own map holds its foreground itself, edited in Tiled, so converting the level deletes this file. Room name -> pieces
(piece, x, top y), x relative to the room; what each table is for stands over `LEVELS` in parallax_game.py.
"""
ROOMS = {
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
}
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
}
MIDDLE = {
    'forest-1-mob': (('near-sprig', 536, 0), ('rise-reeds', -43, 130), ('rise-reeds', 804, 130)),
    # forest-1-climb (#973): the 880 px room's middle: hanging pieces at 292 and 777, a tall stem at 758
    'forest-1-climb': (('rise-reeds', 758, 130), ('rise-reeds', -42, 130), ('near-sprig', 512, 0), ('near-sprig', 292, 0), ('near-sprig', 768, 0)),
    'forest-1-spider': (('vine-curtain', 500, -16), ('near-sprig', 888, 0), ('near-sprig', 1405, 0), ('near-sprig', 1663, 0), ('rise-reeds', 1523, 130)),
    # forest-1-route (#973): the 1184 px room's middle: hanging pieces at 160, 700 and 1108 (none fits between, over the snail, the ladder and the stretch's tuft); no stem fits but the one out of view at -58
    'forest-1-route': (('near-sprig', 160, 0), ('near-canopy', 700, 0), ('near-sprig', 1108, 0), ('rise-reeds', -58, 130)),
    # forest-1-guard (#973): the wide room's middle: two hanging pieces (640, 940) and a stem out of view at 1546; no stem or right giant fits (their sweep, 1.6 and 2.2 times the camera, covers the shelves, the beetle or the exit)
    'forest-1-guard': (('near-sprig', 640, 0), ('near-sprig', 940, 0), ('near-sprig', 1220, 0), ('rise-reeds', 1546, 130)),
    # forest-1-traps (#973): the wide room's middle: two hanging pieces (420, 760), a stem at 416 and one out of view at 1340 (none fits over the pit)
    'forest-1-traps': (('near-sprig', 420, 0), ('near-sprig', 760, 0), ('rise-reeds', 416, 130), ('rise-fern', 1340, 112)),
    # forest-1-deadfall (#973): the wide room's middle: a hanging piece at 640 and one out of view at 1166, a stem out of view at 1274 (none fits over the far bank)
    'forest-1-deadfall': (('near-sprig', 640, 0), ('near-sprig', 1166, 0), ('rise-fern', 1274, 112)),
    'forest-1-hive': (('near-sprig', 491, 0), ('near-sprig', 249, 0), ('near-sprig', 715, 0), ('near-sprig', 1056, 0), ('rise-reeds', 184, 130)),
    # forest-1-escalators (#973): the wide room's middle
    'forest-1-escalators': (('near-sprig', 360, 0), ('near-sprig', 770, 0), ('near-sprig', 820, 0)),
}
