"""The foreground of the rooms of forest-0 while the level is one long map (#977): parallax_game.py writes these pieces into it.

A room's own map holds its foreground itself, edited in Tiled, so converting the level deletes this file. Room name -> pieces
(piece, x, top y), x relative to the room; what each table is for stands over `LEVELS` in parallax_game.py.
"""
ROOMS = {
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
NEAR = {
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
}
MORE_BOTTOM = {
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
}
MIDDLE = {
    'forest-0-ladder': (('near-sprig', 729, 0),),
    'forest-0-wall': (('near-sprig', 498, 0), ('near-sprig', 760, 0)),
    'forest-0-platform': (('near-sprig', 240, 0), ('near-fern', 557, 0), ('rise-fern', 1048, 112)),   # fronds, not leaf blobs or vines, by the falling stone and its swaying vines
    'forest-0-stone': (('near-sprig', 643, 0), ('rise-reeds', 197, 130)),
    'forest-0-traps': (('near-sprig', 540, 0), ('rise-reeds', 532, 130)),
}
