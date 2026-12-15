"""The foreground of the rooms of forest-3 while the level is one long map (#977): parallax_game.py writes these pieces into it.

A room's own map holds its foreground itself, edited in Tiled, so converting the level deletes this file. Room name -> pieces
(piece, x, top y), x relative to the room; what each table is for stands over `LEVELS` in parallax_game.py.
"""
ROOMS = {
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
NEAR = {
    'forest-glade': (('edge-giant-left', -160, 48), ('edge-giant-low-a', -56, 304), ('edge-giant-low-b', 680, 304), ('edge-giant-low-c', 948, 288), ('edge-giant-low-d', 1215, 304), ('edge-giant-low-a', 48, 304), ('edge-giant-low-a', 819, 304), ('edge-giant-low-a', 1305, 304), ('edge-giant-low-d', 1485, 272)),
    'forest-ridge': (('edge-giant-left', -144, 48), ('edge-giant-low-a', -80, 280), ('edge-giant-low-b', 952, 304)),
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
}
MORE_BOTTOM = {
    'forest-glade': (('rise-fern', 1220, 112), ('clump-fern', -96, 304), ('clump-grass', 574, 304), ('clump-mixed', 888, 304), ('clump-fern', 1064, 304), ('tuft', 1213, 284)),
    'forest-ridge': (('clump-mixed', -96, 304), ('clump-fern', 736, 304), ('clump-mixed', 1197, 304)),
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
}
MIDDLE = {
    'forest-glade': (('near-sprig', 810, 0), ('near-sprig', 1015, 0), ('rise-reeds', -73, 130), ('near-sprig', 491, 0), ('rise-reeds', 279, 130)),
    'forest-ridge': (('near-sprig', 1016, 0), ('rise-fern', -231, 112), ('rise-fern', 1474, 112), ('near-sprig', 512, 0), ('near-sprig', 260, 0), ('near-sprig', 764, 0), ('rise-reeds', 375, 130)),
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
}
# The turns each den's floor took while it was a forest room (measured on the maps before #873): the rooms beyond keep their
# decor. A cave built as a cave is not listed and takes none.
CAVE_TURNS = {'forest-copse-den': 14, 'forest-fork-den': 5}
