"""The foreground of the rooms of forest-2 while the level is one long map (#977): parallax_game.py writes these pieces into it.

A room's own map holds its foreground itself, edited in Tiled, so converting the level deletes this file. Room name -> pieces
(piece, x, top y), x relative to the room; what each table is for stands over `LEVELS` in parallax_game.py.
"""
ROOMS = {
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
NEAR = {
    'forest-entry': (('edge-giant-left', -128, 48), ('edge-giant-low-a', -56, 304), ('edge-giant-low-b', 421, 320),
                     ('edge-giant-low-a', 112, 320), ('edge-giant-low-a', 742, 304)),
    'forest-walls': (('edge-giant-left', -205, 48), ('edge-giant-right', 432, 176), ('edge-giant-low-a', -152, 280),
                     ('edge-giant-low-b', 207, 304), ('edge-giant-low-a', 0, 304), ('edge-giant-low-a', 454, 304)),
    'forest-fissure': (('edge-giant-left', -150, 48), ('edge-giant-low-a', -80, 280), ('edge-giant-low-b', 104, 304)),
    'forest-roost': (('edge-giant-left', -205, 48), ('edge-giant-low-a', -80, 280), ('edge-giant-low-b', 160, 304),
                     ('edge-giant-low-c', 584, 288), ('edge-giant-low-d', 784, 272)),
    'forest-hollow': (('edge-giant-left', -200, 48), ('edge-giant-low-a', -80, 280), ('edge-giant-low-b', 160, 304)),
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
}
MORE_BOTTOM = {
    'forest-entry': (('clump-fern', -96, 304), ('tuft', 53, 296)),
    'forest-walls': (('rise-fern', 440, 112), ('clump-fern', -48, 304), ('clump-leaves', 61, 294), ('clump-grass', 280, 304),
                     ('clump-fern', 402, 304)),
    'forest-fissure': (('clump-mixed', -96, 304), ('tuft', 80, 284), ('clump-fern', 175, 304),
                       ('tuft', 516, 296), ('rise-reeds', 307, 130)),
    'forest-roost': (('clump-mixed', -96, 304), ('clump-fern', -24, 296), ('tuft', 383, 296), ('clump-mixed', 621, 304)),
    'forest-hollow': (('clump-mixed', -96, 304), ('clump-mixed', 443, 304)),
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
}
MIDDLE = {
    'forest-entry': (('near-sprig', 464, 0), ('rise-reeds', -41, 130)),
    'forest-roost': (('near-fern', 336, 0), ('rise-fern', -244, 112), ('rise-fern', 694, 112)),
    'forest-hollow': (('near-sprig', 464, 0), ('rise-fern', 1001, 112)),   # review of #974: the reeds would cover the tuft on step A
    'forest-scree': (('near-sprig', 606, 0), ('near-sprig', 460, 0), ('rise-reeds', 216, 130), ('rise-fern', 1052, 112)),
    'forest-ditch': (('near-sprig', 422, 0), ('rise-reeds', 153, 130), ('rise-fern', 924, 112)),
    'forest-weir': (('near-sprig', 354, 0), ('rise-reeds', 196, 130), ('rise-reeds', 610, 130), ('near-sprig', 675, 0)),   # review of #974: the RedMob walks on step A (x 736-816)
    'forest-sieve': (('near-sprig', 354, 0), ('rise-reeds', 842, 130), ('near-sprig', 619, 0), ('rise-reeds', 207, 130)),
    'forest-burrow': (('near-sprig', 416, 0), ('rise-reeds', 114, 130), ('near-sprig', 770, 0), ('near-sprig', 1247, 0), ('rise-fern', 1359, 112)),
    'forest-swing': (('near-sprig', 398, 0), ('rise-reeds', 167, 130), ('rise-fern', 847, 112)),
    'forest-verge': (('near-sprig', 446, 0), ('near-sprig', 673, 0), ('rise-reeds', 502, 130), ('rise-reeds', -58, 130), ('rise-fern', 1090, 112)),
    'forest-gate': (('near-sprig', 464, 0), ('rise-reeds', -130, 130), ('rise-reeds', 231, 130)),
    'forest-canopy': (('near-sprig', 170, 0), ('near-sprig', 490, 0), ('rise-reeds', -75, 130), ('near-sprig', 720, 0), ('near-sprig', 950, 0)),   # #947: none over the coin of the climb (it hangs high, x 648 to 664)
}
