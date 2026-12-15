"""The foreground of the rooms of forest-4 while the level is one long map (#977): parallax_game.py writes these pieces into it.

Placed per room by a search that kept rule B, the cover time and the pits (#958), then kept by hand.
A room's own map holds its foreground itself, edited in Tiled, so converting the level deletes this file. Room name -> pieces
(piece, x, top y), x relative to the room; what each table is for stands over `LEVELS` in parallax_game.py.
"""
ROOMS = {
    'forest-hush': (),
    'forest-eaves': (),
    'forest-noose': (),
    'forest-pebble': (),
    'forest-roots': (),
    'forest-gorge': (),
    'forest-midges': (),
    'forest-warren': (),
    'forest-pack': (),
    'forest-logs': (),
    'forest-hook': (),
    'forest-combs': (),
    'forest-scar': (),
    'forest-spines': (),
    'forest-wake': (),
    'forest-pale': (),
    'forest-watch': (),
    'forest-flight': (),
    'forest-boss': (('rise-reeds', 426, 130),),
}
MIDDLE = {
    'forest-hush': (('near-fern', -88, 0), ('near-fern', 276, 0), ('rise-reeds', 293, 130), ('near-fern', 695, 0), ('near-sprig', 1063, 0), ('rise-reeds', 1085, 130), ('near-sprig', 1379, 0)),
    'forest-eaves': (('near-fern', -88, 0), ('rise-reeds', 233, 130), ('near-sprig', 322, 0), ('near-fern', 678, 0), ('near-fern', 1094, 0), ('rise-reeds', 1310, 130)),
    'forest-noose': (('near-fern', -200, 0), ('rise-reeds', -160, 130), ('near-fern', 308, 0), ('near-fern', 809, 0), ('near-fern', 1225, 0), ('rise-fern', 1516, 112)),
    'forest-pebble': (('near-fern', -88, 0), ('near-sprig', 254, 0), ('rise-reeds', 352, 130), ('near-sprig', 718, 0), ('rise-reeds', 942, 130), ('near-sprig', 1174, 0)),
    'forest-roots': (('near-fern', -200, 0), ('near-fern', 286, 0), ('rise-reeds', 303, 130), ('near-fern', 705, 0), ('near-fern', 1121, 0), ('rise-fern', 1372, 112)),
    'forest-gorge': (('near-fern', -88, 0), ('rise-reeds', 211, 130), ('near-fern', 308, 0), ('near-fern', 715, 0), ('near-fern', 1131, 0)),
    'forest-midges': (('near-fern', -88, 0), ('rise-reeds', 179, 130), ('near-fern', 308, 0), ('near-fern', 727, 0), ('near-fern', 1143, 0), ('rise-reeds', 1472, 130), ('near-sprig', 1555, 0)),
    'forest-warren': (('near-fern', -88, 0), ('rise-reeds', 218, 130), ('near-fern', 308, 0), ('near-fern', 727, 0), ('near-fern', 1143, 0), ('rise-reeds', 1311, 130), ('near-sprig', 1555, 0)),
    'forest-pack': (('near-fern', -88, 0), ('rise-reeds', -58, 130), ('near-fern', 293, 0), ('near-fern', 755, 0), ('rise-reeds', 818, 130)),
    'forest-logs': (('near-fern', -208, 0), ('near-fern', 308, 0), ('near-fern', 724, 0), ('rise-reeds', 879, 130)),
    'forest-hook': (('near-fern', -88, 0), ('rise-reeds', 183, 130), ('near-fern', 271, 0), ('rise-reeds', 698, 130), ('near-sprig', 723, 0), ('near-fern', 1061, 0)),
    'forest-combs': (('near-fern', -200, 0), ('rise-reeds', -160, 130), ('near-sprig', 322, 0), ('near-fern', 676, 0), ('rise-fern', 1036, 112)),
    'forest-scar': (('near-fern', -230, 0), ('rise-reeds', 221, 130), ('near-fern', 308, 0), ('rise-reeds', 567, 130), ('near-fern', 802, 0)),
    'forest-spines': (('near-fern', -88, 0), ('rise-reeds', 208, 130), ('near-fern', 308, 0), ('near-fern', 727, 0), ('rise-fern', 743, 112), ('near-fern', 1143, 0)),
    'forest-wake': (('near-fern', -88, 0), ('rise-reeds', -58, 130), ('near-fern', 261, 0), ('near-fern', 680, 0), ('near-fern', 1096, 0), ('rise-fern', 1260, 112)),
    'forest-pale': (('near-fern', -88, 0), ('rise-reeds', 163, 130), ('near-fern', 308, 0), ('near-fern', 1143, 0)),
    'forest-watch': (('near-fern', -88, 0), ('rise-reeds', -58, 130), ('near-fern', 261, 0), ('near-sprig', 713, 0), ('rise-fern', 1005, 112), ('near-fern', 1033, 0)),
    'forest-flight': (('near-fern', 172, 0), ('rise-fern', 379, 112), ('near-fern', 591, 0), ('near-sprig', 1158, 0), ('rise-fern', 1338, 112), ('near-sprig', 1495, 0)),
}
NEAR = {
    'forest-boss': (('edge-giant-left', -323, 48), ('edge-giant-right', 269, 368), ('edge-giant-low-a', -80, 304),
                    ('edge-giant-low-b', 138, 304), ('edge-giant-low-d', 368, 272)),
    'forest-hush': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-eaves': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-noose': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-pebble': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-roots': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-gorge': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-midges': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-warren': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-pack': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-logs': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -100, 280)),
    'forest-hook': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-combs': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-scar': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -100, 280)),
    'forest-spines': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-wake': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-pale': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-watch': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280)),
    'forest-flight': (('edge-giant-left', -205, 48), ('edge-giant-low-a', 260, 280)),
}
MORE_BOTTOM = {
    'forest-boss': (('clump-fern', -96, 304), ('clump-leaves', 53, 304), ('clump-mixed', 216, 304), ('clump-fern', 392, 296)),
    'forest-hush': (('clump-mixed', -96, 304),),
    'forest-eaves': (('clump-mixed', -96, 304),),
    'forest-noose': (('clump-mixed', -96, 304),),
    'forest-pebble': (('clump-mixed', -96, 304),),
    'forest-roots': (('clump-mixed', -96, 304),),
    'forest-gorge': (('clump-mixed', -96, 304),),
    'forest-midges': (('clump-mixed', -96, 304),),
    'forest-warren': (('clump-mixed', -96, 304),),
    'forest-pack': (('clump-mixed', -96, 304),),
    'forest-logs': (('clump-mixed', -96, 304),),
    'forest-hook': (('clump-mixed', -96, 304),),
    'forest-combs': (('clump-mixed', -96, 304),),
    'forest-scar': (('clump-mixed', -96, 304),),
    'forest-spines': (('clump-mixed', -96, 304),),
    'forest-wake': (('clump-mixed', -96, 304),),
    'forest-pale': (('clump-mixed', -96, 304),),
    'forest-watch': (('clump-mixed', -96, 304),),
    'forest-flight': (),
}
# Places the contrast gate measured out of the decor tier against the backdrop behind them (a twig whose body falls under 0.08 at
# some camera, a lit cluster over 0.2 on the low floor): the walk leaves the place for the next piece of the pattern. A piece here
# carries nothing a hero reads (D177: scenery only), so leaving it out loses nothing and the gate's limits stay as they are.
# {(piece without its mirror mark, column)}; re-measure with `check_contrast.py` after a room moves.
OUT_OF_TIER = frozenset((('twig-curl', 238), ('twig-low', 238), ('twig-curl', 239), ('twig-low', 239), ('twig-curl', 252), ('twig-low', 252), ('twig-snag', 252), ('twig-curl', 659), ('twig-low', 659), ('twig-snag', 659), ('twig-curl', 660), ('twig-snag', 660), ('twig-curl', 661), ('twig-low', 660), ('twig-curl', 940), ('twig-low', 680), ('shroom-cluster', 747), ('twig-low', 679), ('twig-low', 678), ('twig-snag', 941), ('shroom-cluster', 739), ('shroom-cluster', 743), ('twig-curl', 941), ('twig-low', 661), ('twig-snag', 940), ('shroom-cluster', 738), ('shroom-cluster', 740), ('twig-curl', 678), ('twig-snag', 678), ('twig-curl', 679), ('twig-snag', 679), ('twig-curl', 680), ('twig-snag', 680), ('shroom-cluster', 733), ('shroom-cluster', 744), ('shroom-cluster', 745), ('shroom-cluster', 746), ('shroom-cluster', 753), ('shroom-cluster', 769), ('shroom-cluster', 770), ('shroom-cluster', 771), ('shroom-cluster', 760), ('shroom-cluster', 762), ('shroom-cluster', 763), ('shroom-cluster', 761)))
