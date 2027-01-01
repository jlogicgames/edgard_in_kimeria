#!/usr/bin/env python3
"""Contrast tiers gate (D76, #344, playtest F15): active sprites must be loud, decor must be quiet.

Every sprite placed in the shipped maps is drawn, in its rest frame, over what the game draws behind it: the map's
flat `background` colour (D92: the map property every shipped map must set, the clear colour behind the world), the map's
scenery layers (parallax layers and factor-1 decor, `world/ParallaxRenderer`, #236) and its `Background` tile layer, in the game's
order. A scenery layer moves with the camera (`x - round(factor * camX)`, vertical shift 0 at the steady camera), so a placement is
measured at every steady camera x (SCENERY_CAMERA_STEP apart) at which it is on screen, inside the camera range of its room, and the
worst case counts; a clouds layer, which also drifts with time, is sampled at DRIFT_PHASES phases wherever it can show through.
A flyer (FLIGHT_TYPES: the bat, the flying beetle and the boss's summoned ones, the mosquito swarm) is measured the same way at every
pixel of its route, a placed beetle at its dive ends too (flight_routes), and a failure names the route's worst spot. The
dive lines, the summons' dives and paths, the wind-up shake and a scattered swarm are not measured (D211). A map
with no scenery layers (none ships since #236 converted forest-0 and forest-2) is measured over the flat colour and its `Background`
layer alone. Metrics (OKLab):

- outline: mean |L(silhouette pixel) - L(background pixel just outside it)| over every pair of an opaque pixel and a
  transparent 4-neighbour. Figure against ground at the edge; independent of scale.
- body: mean OKLab distance between each opaque pixel and the background under it.
- chroma: 90th percentile of the sprite's OKLab chroma.

Rules (the worst placement counts; glowing sprites at full and dimmest glow; the bush, the lever and the stump and root idle loops in every frame;
collectables with their soft pickup light (#345, #544), at rest and at the top of the bob, each with the light's dimmest and brightest bound;
the coin has no light, NO_HALO):
- active (hero, traps, enemies, collectables, mechanisms): outline >= ACTIVE_OUTLINE_MIN;
- decor (`Decor` kinds, `HangingVine`): outline <= DECOR_OUTLINE_MAX, DECOR_BODY_MIN <= body <= DECOR_BODY_MAX,
  chroma <= DECOR_CHROMA_MAX. D108: there is no absolute ink floor; decor is measured relative to the composited background.
- floor decor (D177, the mushrooms and sticks of the `floor-decor` layer): the decor limits, every placed piece over what
  is drawn behind it;
- ground shadows (D323, `trap-shadow.png` under a stone, a rock, a cone or a drop): dark, not outlined, so no tier; their mean
  distance from the floor they cover is at least SHADOW_BODY_MIN;
- trunk kinds (D130, the `Decor` kinds drawn behind the play tiles: trunk, snag): their mean OKLab distance from the nearest
  terrain colour (every colour of the terrain sheet but its decor-tier props) is at least TRUNK_SOIL_MIN, so a tree never reads
  as a pillar of ground.
Every object type in SpawnPoints and Collisions must be classified here as a sprite or as drawing nothing of its own;
an unknown type fails, so a new sprite cannot skip the check. Tile-layer scenery is reported, not gated: it is the
props (bare trees, tuft; redrawn in #831, part of #189) that the terrain sheet carries at their tile ids; the report is made for the maps that draw that
sheet and skips the others.
"""
import argparse
import concurrent.futures
import contextlib
import copy
import functools
import math
import os
import re
from collections import namedtuple
import sys
import xml.etree.ElementTree as ET
from pathlib import Path
import numpy as np
from PIL import Image, ImageChops
import ground_fog
import parallax_sprites as sprites
import tmx
from check_tiled_links import decor_trunk_kinds

ROOT = Path(__file__).resolve().parents[1]
MAPS = tuple(tmx.level_names())   # every level: a new one is measured without being named here
ACTIVE_OUTLINE_MIN = 0.28
# D279 (#957): the bramble chase wall measures 0.229..0.28 over forest-4's backdrop (0.296..0.315 over forest-3's flat colour, D252): the author keeps
# the art; the wall is large and moves, so it is seen without its outline. The one exemption of the active tier: (sprite key, map) pairs.
OUTLINE_EXEMPT = frozenset({('BrambleChase', 'forest-4'), ('BrambleChase:pale', 'forest-4')})
DECOR_OUTLINE_MAX = 0.20
# D323: the shadow that shows where a stone, a boss's rock, a cone or a drop will land must differ this much from the floor it covers (the
# mean OKLab distance, `measure`'s body). Measured on every spot of the shipped maps: the worst is 0.215 (one stone in forest-logs-den that
# lands on a floor's very edge), the median 0.41 to 0.49; the checker of D245, drawn over the floor line, reached 0.146 at its best place, so it fails
# everywhere and the number tells the two apart.
SHADOW_BODY_MIN = 0.16
DECOR_BODY_MIN, DECOR_BODY_MAX = 0.08, 0.20
DECOR_CHROMA_MAX = 0.10
# D130 (#555): a trunk stays one just-noticeable OKLab step (0.02, D76's step) from the ground's colours on average; the bark in
# the soil's own browns measured 0.012 and read as a pillar of ground, the red-brown bark measures 0.026.
TRUNK_SOIL_MIN = 0.02
TERRAIN_GRID = 'art/terrain/forest/terrain.grid'
COLOR_LINE = 3  # `color <key> <RRGGBB>`: the word count of a palette line
COLOR_KEY = 1  # the word of a palette line that holds its key
COLOR_HEX = 2  # the word of a palette line that holds its RRGGBB
TERRAIN_DECOR_KEYS = frozenset('AIJKuvw')  # D120: the props' contour, the tufts and the canopy clump are decor, not ground
CHROMA_PERCENTILE = 0.9
ALPHA_MIN = 128
VIEW_HEIGHT = 360  # KimeriaGame.LOGICAL_H
TILE = 16
VIEW_WIDTH = 640  # KimeriaGame.LOGICAL_W
SCENERY_CAMERA_STEP = 4  # px between the steady camera x values a placement is measured at
SWEEP_CAMERA_STEP = 128  # the same for the fairy and monster-body sweeps, whose positions are already sampled coarsely;
# enough for bodies: a 4 px sweep gave identical results for every kind and map (measured)
DRIFT_PHASES = 8  # samples of a clouds layer's drift along its wrap length
HALF_UP = 0.5
GID_MASK = 0x0FFFFFFF  # Tiled keeps the flip flags in a gid's top bits
PLAY_LAYER = 'Background'  # the play layer: the game draws it after every scenery layer
FOG = 'fog'  # the name of a bank of fog among the scenery layers
SCENERY_ATTRIBUTES = ('parallaxx', 'parallaxy')  # a layer with one, or the property scenery=true, is scenery (TiledMapData.isScenery)
SCENERY_PROPERTY = 'scenery'
BACKGROUND_PROPERTY = 'background'  # D92: a Tiled colour, #RRGGBB or #AARRGGBB with alpha ff (TiledColour.parse)
HEX_RGB = 6  # digits of #RRGGBB
HEX_ARGB = 8  # digits of #AARRGGBB
HEX_PAIR = 2  # digits per channel
HEX_BASE = 16
OPAQUE_HEX = 'ff'
TILESET = 'assets/images/Tileset/ForestTerrain.png'   # the play sheet whose props TILE_SCENERY's tile ids index (#831)
NEIGHBOURS = ((1, 0), (-1, 0), (0, 1), (0, -1))
NEIGHBOUR_COLUMNS, NEIGHBOUR_ROWS = (np.array(offsets) for offsets in zip(*NEIGHBOURS))
MARGIN = 1  # px round a sprite's box that its neighbour pixels reach
SPRITE_MODES = ('RGBA',)  # a sprite needs its alpha
BACKGROUND_MODES = ('RGB', 'RGBA')
CHANNEL_BITS = 8
CHANNEL_MASK = (1 << CHANNEL_BITS) - 1
RED_SHIFT = 2 * CHANNEL_BITS  # a colour code is 0xRRGGBB
COLOUR_AXIS_LAST = -1  # the channel axis of an (..., channel) array
COLOUR_BITS = 3 * CHANNEL_BITS
COLOUR_MASK = (1 << COLOUR_BITS) - 1
PAIR_DX = 1  # the columns of an edge_pairs row after its lightness (column 0)
PAIR_DY = 2
PAIR_ADDED = 3


def java_float(path, name):
    text = (ROOT / path).read_text(encoding='utf-8')
    return float(re.search(rf'\b{name}\s*=\s*([0-9.]+)f', text).group(1))


def java_int(path, name):
    text = (ROOT / path).read_text(encoding='utf-8')
    return int(re.search(rf'\b{name}\s*=\s*([0-9]+)\s*[;,]', text).group(1))  # one of several declared on a line too


GLOW_MIN = java_float('core/src/main/java/com/jlogicsoftware/kimeria/entity/objects/FungusTrap.java', 'GLOW_MIN')
# The pickup cue every Collectable draws (#345, #544): a soft animated light (effects.SoftGlowFx, additive, so it only brightens)
# round the item, bobbing 2 px. The effect is a stream of particles, so the gate measures its bounds, built from the Java constants:
# the DIM layer is the breathing pool at its least (POOL_DIM) and the BRIGHT layer the pool at its most (POOL_BRIGHT) with every rim
# dot on at once. Both are an upper and a lower bound of what the particles can add at any moment (SoftGlowFxTest pins the two
# pool factors against the real particle alphas), so a pass here holds at any moment of the effect, its first frame included (a light that appears is primed inside the bounds at once).
COLLECTABLE_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/entity/items/Collectable.java'
GLOW_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/effects/SoftGlowFx.java'
POOL_DIM, POOL_BRIGHT = java_float(GLOW_JAVA, 'POOL_DIM'), java_float(GLOW_JAVA, 'POOL_BRIGHT')
LOOK_FIELDS = ('red', 'green', 'blue', 'pool_light', 'rim_light', 'pool_scale', 'rim_size', 'life', 'rim_dots', 'speck_rate')
Look = namedtuple('Look', LOOK_FIELDS)
BOB_HEIGHT = java_int(COLLECTABLE_JAVA, 'BOB_HEIGHT')
GLOW_RADIUS = java_float(COLLECTABLE_JAVA, 'GLOW_RADIUS')
GLOW_LEVELS = ('dim', 'bright')
HALO_MARGIN = 8  # px of background around the light kept when compositing it
PIXEL_CENTRE = 0.5  # a pixel's centre, in pixels
DIAMETER_TO_RADIUS = 2  # a SoftDot's size is its diameter
SOFT_DOT_POWER = 2  # SoftDot's falloff: alpha = (1 - d)^2
FULL_TURN = 2 * math.pi
COLOUR_AXIS = 2  # the channel axis of an (h, w, channel) array


def java_look(name):
    """The numbers of `public static final Look NAME = new Look(...)` in SoftGlowFx."""
    text = (ROOT / GLOW_JAVA).read_text(encoding='utf-8')
    args = re.search(rf'\b{name}\s*=\s*new Look\(([^)]*)\)', text).group(1)
    return Look(*(float(a.strip().rstrip('f')) for a in args.split(',')))


def add_dot(canvas, cx, cy, size, light):
    """One SoftDot added to `canvas` (a float RGB array): alpha = min(1, (1 - d)^2) over its radius, `light` an RGB of 0..1 per channel."""
    radius = size / DIAMETER_TO_RADIUS
    for j in range(max(0, int(cy - radius)), min(canvas.shape[0], math.ceil(cy + radius) + 1)):
        for i in range(max(0, int(cx - radius)), min(canvas.shape[1], math.ceil(cx + radius) + 1)):
            d = math.hypot(i + PIXEL_CENTRE - cx, j + PIXEL_CENTRE - cy) / radius
            a = min(1.0, max(0.0, 1 - d) ** SOFT_DOT_POWER)
            canvas[j, i] += a * light


def glow_layer(look, rx, ry, level, canvas_size=None):
    """RGBA image of the light a SoftGlowFx of `look` on an oval of radii rx, ry adds at its centre: DIM or BRIGHT (see above)."""
    pool = look.pool_scale * max(rx, ry)
    size = canvas_size or DIAMETER_TO_RADIUS * (math.ceil(max(pool / DIAMETER_TO_RADIUS, max(rx, ry) + look.rim_size / DIAMETER_TO_RADIUS)) + HALO_MARGIN)
    canvas = np.zeros((size, size, RGB))
    base = np.array((look.red, look.green, look.blue))
    c = size / DIAMETER_TO_RADIUS
    add_dot(canvas, c, c, pool, base * look.pool_light * (POOL_DIM if level == 'dim' else POOL_BRIGHT))
    if level == 'bright' and look.rim_dots:
        for n in range(int(look.rim_dots)):
            turn = FULL_TURN * n / look.rim_dots
            add_dot(canvas, c + math.cos(turn) * rx, c + math.sin(turn) * ry, look.rim_size, base * look.rim_light)
    rgb = (np.clip(canvas, 0, 1) * CHANNEL_MAX_F + PIXEL_CENTRE).astype(np.uint8)
    alpha = np.full((size, size, 1), CHANNEL_MAX, dtype=np.uint8)
    return Image.fromarray(np.concatenate([rgb, alpha], axis=COLOUR_AXIS), 'RGBA')


NO_HALO = {'Collectable:Coin'}
FULL = (1.0,)
# The fairy helper (#338, D82) has no map placement: she flies with the hero. Every body frame is measured over her own
# light at its dimmest, and the glints over the selected target light at its brightest, at a fixed sweep of every map.
FAIRY_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/ui/FairyGuide.java'
FAIRY_FRAME = java_int(FAIRY_JAVA, 'FRAME')
FAIRY_BODY_FRAMES = java_int(FAIRY_JAVA, 'BODY_FRAMES')
FAIRY_SELF_RADIUS = java_float(FAIRY_JAVA, 'SELF_RADIUS')
FAIRY_GLOW_PAD, FAIRY_GLINT_GROW = java_float(FAIRY_JAVA, 'GLOW_PAD'), java_float(FAIRY_JAVA, 'GLINT_GROW')
FAIRY_GLINT_SIZE = java_int(FAIRY_JAVA, 'GLINT_SIZE')
FAIRY_SWEEP = (64, 40, 328, 48)  # x step, y from, y to, y step: one in every 4 x 3 tiles of every level (its x: `fairy_start`)
FAIRY_TARGET = 16  # the glints are measured on a lever-sized target's corners
RGB = 3  # colour channels of a pixel, without alpha
CHANNEL_MAX = 255
CHANNEL_MAX_F = 255.0
ALPHA = 3  # index of the alpha channel in an RGBA pixel
ROW_OUTLINE = 2  # (map, x, outline, body): the indices of a result row
ROW_BODY = 3
SPRITE_ANCHOR = 4  # the columns of a SPRITES row used below
SPRITE_GLOWS = 5
ROW_CAMERA = 4  # the steady camera x of a result (None where no scenery moves)
GLOWS = (1.0, GLOW_MIN)
ESCALATOR_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/entity/objects/Escalator.java'
# key -> px the game draws a 'top' sprite above its object's top edge: the lift's plank lies on that edge, the rider's line.
STONE_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/entity/objects/FallingStone.java'
TOP_LIFT = {'Escalator': java_int(ESCALATOR_JAVA, 'SURFACE_ROW'), 'FallingStone:ahead': int(java_float(STONE_JAVA, 'ROOTS_RISE_PX'))}

# key -> (tier, sheet, frame (x, y, w, h), frame count to check, anchor, glow levels). Anchor 'floor': the frame's
# bottom on the object's bottom edge; 'top': the frame's top on the object's top edge (world Y grows downward); 'view': as
# 'top', but no higher than the camera's top edge while the hero stands on the floor (FallingStone's lip, #360, #792: the stone's own y,
# FallingTrapLayout.floorCameraTop).
SPRITES = {
    'Decor:bush': ('decor', 'objects/decor-bush.png', (0, 0, 32, 24), 4, 'floor', FULL),  # brush frames are seen too (D64)
    # #833 (D202): the flower decoy is a deliberate look-alike of an active mushroom (bright, honey and bone), so it is measured in the
    # active tier on purpose (outline >= ACTIVE_OUTLINE_MIN), not the decor tier a bush is in; all four frames of the sheet (the game draws the first and sways it, D291).
    'Decor:flowers': ('active', 'objects/decor-flowers.png', (0, 0, 24, 16), 4, 'floor', FULL),
    # #840 (D202 update): the three single-flower kinds, measured exactly like the clump (active tier, all four frames).
    'Decor:flower-one': ('active', 'objects/decor-flower-one.png', (0, 0, 12, 16), 4, 'floor', FULL),
    'Decor:flower-tall': ('active', 'objects/decor-flower-tall.png', (0, 0, 12, 24), 4, 'floor', FULL),
    'Decor:flower-two': ('active', 'objects/decor-flower-two.png', (0, 0, 16, 16), 4, 'floor', FULL),
    # D344: the Swamp's living decor, quiet on purpose: the fern flower is the level's one bright flower
    'Decor:ledum': ('decor', 'objects/decor-ledum.png', (0, 0, 32, 24), 4, 'floor', FULL),
    'Decor:cattail': ('decor', 'objects/decor-cattail.png', (0, 0, 32, 44), 1, 'floor', FULL),
    'Decor:cotton-grass': ('decor', 'objects/decor-cotton-grass.png', (0, 0, 28, 26), 1, 'floor', FULL),
    'Decor:lily-pad': ('decor', 'objects/decor-lily-pad.png', (0, 0, 20, 4), 1, 'floor', FULL),
    'Decor:lily-pad-small': ('decor', 'objects/decor-lily-pad-small.png', (0, 0, 12, 3), 1, 'floor', FULL),
    'Decor:duckweed': ('decor', 'objects/decor-duckweed.png', (0, 0, 24, 2), 1, 'floor', FULL),
    'Decor:lookalike': ('decor', 'objects/decor-lookalike.png', (0, 0, 24, 16), 1, 'floor', FULL),
    'HangingVine': ('decor', 'objects/decor-vine.png', (0, 0, 8, 40), 1, 'top', FULL),
    'Decor:trunk': ('decor', 'objects/decor-trunk.png', (0, 0, 28, 288), 1, 'floor', FULL),  # #349: behind the branches
    'Decor:bog-snag': ('decor', 'objects/decor-bog-snag.png', (0, 0, 28, 200), 1, 'floor', FULL),  # D348: the Swamp's dead tree
    'Decor:bridge-post': ('decor', 'objects/decor-bridge-post.png', (0, 0, 16, 96), 1, 'floor', FULL),  # D350: the footbridge's stakes
    'Decor:snag': ('decor', 'objects/decor-snag.png', (0, 0, 28, 200), 1, 'floor', FULL),  # D122: the snapped trunk
    'Decor:trunk-knot': ('decor', 'objects/decor-trunk-knot.png', (0, 0, 28, 288), 1, 'floor', FULL),  # #635: the second trunk
    # #635 (D162): the leaf crowns hung over a trunk from the room top (they replace #421's 96x40 crown)
    'Decor:crown-droop': ('decor', 'objects/decor-crown-droop.png', (0, 0, 208, 160), 1, 'top', FULL),
    'Decor:crown-broad': ('decor', 'objects/decor-crown-broad.png', (0, 0, 224, 128), 1, 'top', FULL),
    'Decor:crown-round': ('decor', 'objects/decor-crown-round.png', (0, 0, 160, 144), 1, 'top', FULL),
    # the same crowns in the fine-clump style (D162: the author keeps both styles)
    'Decor:crown-droop-fine': ('decor', 'objects/decor-crown-droop-fine.png', (0, 0, 208, 160), 1, 'top', FULL),
    'Decor:crown-broad-fine': ('decor', 'objects/decor-crown-broad-fine.png', (0, 0, 224, 128), 1, 'top', FULL),
    'Decor:crown-round-fine': ('decor', 'objects/decor-crown-round-fine.png', (0, 0, 160, 144), 1, 'top', FULL),
    'ThornRoot': ('active', 'objects/trap-thorn-root.png', (0, 0, 16, 24), 1, 'floor', FULL),
    'ThornTuft': ('active', 'objects/trap-thorn-tuft.png', (0, 0, 16, 16), 1, 'floor', FULL),
    # #364 (D89): the bramble's clump at rest, at the root end of its box (`root=right` is the mirrored `Bramble-right`).
    'Bramble': ('active', 'objects/trap-bramble.png', (0, 0, 16, 24), 6, 'floor', FULL),  # all six: rest, the rustle tell, the arm
    'FallingBranch': ('active', 'objects/trap-branch.png', (0, 0, 32, 16), 1, 'top', FULL),
    'FallingStone': ('active', 'objects/trap-stone-lip.png', (0, 0, 24, 8), 1, 'view', FULL),  # the loose overhang at rest (#360)
    # #945 (D220): the stone that strikes ahead: the stone in its roots, and (shard_part) the shards always lying where it lands.
    'FallingStone:ahead': ('active', 'objects/trap-ahead-roots.png', (0, 0, 32, 32), 1, 'view', FULL),
    # D348: the rotten bough at its root (rest, stub, crack, sag), and the chips where a leading one lands
    'FallingStone:bough': ('active', 'objects/trap-bough-joint.png', (0, 0, 32, 16), 4, 'top', FULL),
    'FallingStone:roof-bough': ('active', 'objects/trap-roof-bough-joint.png', (0, 0, 32, 32), 4, 'top', FULL),  # D355: out of a lodge's roof
    'FallingStone:chips': ('active', 'objects/trap-bough-chips.png', (0, 0, 32, 8), 1, 'floor', FULL),
    'FallingStone:shards': ('active', 'objects/trap-ahead-shards.png', (0, 0, 32, 8), 1, 'floor', FULL),
    'ExplosiveStump': ('active', 'objects/trap-stump.png', (0, 0, 16, 16), 4, 'floor', FULL),  # the idle tell loop (#346)
    'ExplosiveRoot': ('active', 'objects/trap-root.png', (0, 0, 16, 24), 4, 'floor', FULL),  # the idle tell loop (#346)
    'Bomb': ('active', 'objects/trap-bomb.png', (0, 0, 16, 16), 1, 'floor', FULL),
    'Puffball': ('active', 'objects/trap-puffball.png', (0, 0, 16, 16), 2, 'floor', FULL),  # the two breaths: the frames it rests in
    'ThornVine': ('active', 'objects/trap-vine.png', (0, 0, 24, 40), 1, 'top', FULL),
    # #365 (D90): every frame the hive can show, each placed by hive_parts where HangingHive.render draws it: rest, shake1,
    # shake2, release and bare at the object; falling halfway down its drop; fallen on the solid; the stinger tile down the band.
    'HangingHive': ('active', 'objects/trap-hive.png', (0, 0, 24, 32), 5, 'top', FULL),
    'HangingHive:falling': ('active', 'objects/trap-hive.png', (120, 0, 24, 32), 1, 'top', FULL),
    # #366 (D91): every frame the fissure can show at the object (rest1, rest2, warn1, warn2, vent, spent), and its jet as
    # EmberFissure.render draws it at full height (fissure_parts): the tip (top1, top2: the upper 8 rows) and the tile below.
    'EmberFissure': ('active', 'objects/trap-fissure.png', (0, 0, 16, 12), 6, 'top', FULL),
    'EmberFissure:jet': ('active', 'objects/trap-ember-jet.png', (0, 0, 8, 16), 2, 'top', FULL),
    'EmberFissure:tip': ('active', 'objects/trap-ember-jet.png', (16, 0, 8, 8), 2, 'top', FULL),
    # #562 (D129): the lance root, the fissure's clock and column in the forest's own look: same frames, same parts (fissure_parts).
    'LanceRoot': ('active', 'objects/trap-lance-root.png', (0, 0, 16, 12), 6, 'top', FULL),
    'LanceRoot:jet': ('active', 'objects/trap-lance-shaft.png', (0, 0, 8, 16), 2, 'top', FULL),
    'LanceRoot:tip': ('active', 'objects/trap-lance-shaft.png', (16, 0, 8, 8), 2, 'top', FULL),
    # #561 (D128): every frame of the leg-hold (open, rattle1, rattle2, snap, shut, rearm), bottom on the object's bottom edge.
    'LegHold': ('active', 'objects/trap-leghold.png', (0, 0, 32, 16), 6, 'floor', FULL),
    # D128, D343: the leg-hold's cue on its own: the first and the last big tooth's top two rows (rows 6-11 of columns 5-7 and 25-27) in the rest frame, placed at the object's top + 6.
    'LegHold:tip': ('active', 'objects/trap-leghold.png', (5, 6, 3, 6), 1, 'top', FULL),
    'LegHold:tip2': ('active', 'objects/trap-leghold.png', (25, 6, 3, 6), 1, 'top', FULL),
    # #956 (D251): the snare's frames as Snare draws them at the object: rest (40x48, the loop in its bottom six rows), the tree whipping and sprung (24x120), the cut and the empty stub, the ring.
    'Snare': ('active', 'objects/trap-snare.png', (0, 0, 40, 48), 1, 'floor', FULL),
    'Snare:whip': ('active', 'objects/trap-snare-tree.png', (0, 0, 24, 120), 1, 'floor', FULL),
    'Snare:up': ('active', 'objects/trap-snare-tree.png', (24, 0, 24, 120), 1, 'floor', FULL),
    'Snare:stub': ('active', 'objects/trap-snare-stub.png', (0, 0, 12, 22), 2, 'top', FULL),
    # #957 (D252): the bramble chase at rest as BrambleChase draws it: the four canes its front is stacked from, the same gone pale in the warning, and the torn earth of its line.
    'BrambleChase': ('active', 'objects/trap-chase-cane.png', (0, 0, 48, 24), 4, 'top', FULL),
    'BrambleChase:pale': ('active', 'objects/trap-chase-cane.png', (192, 0, 48, 24), 4, 'top', FULL),
    'BrambleChase:earth': ('active', 'objects/trap-chase-earth.png', (0, 0, 48, 10), 1, 'top', FULL),
    'HangingHive:fallen': ('active', 'objects/trap-hive.png', (144, 0, 24, 32), 1, 'top', FULL),
    'HangingHive:stingers': ('active', 'objects/trap-stingers.png', (0, 0, 8, 16), 2, 'top', FULL),
    'HoneyFungus': ('active', 'objects/trap-honey-fungus.png', (0, 0, 24, 16), 1, 'floor', GLOWS),
    'FalseHoneyFungus': ('active', 'objects/trap-false-honey-fungus.png', (0, 0, 24, 16), 1, 'floor', GLOWS),
    'FallingPlatform:log': ('active', 'objects/trap-log.png', (0, 0, 32, 16), 1, 'top', FULL),
    'Platform:lodge': ('active', 'objects/decor-lodge-heap.png', (16, 0, 64, 8), 1, 'top', FULL),  # D355: the clay top of a lodge seen from outside; the sticks under it carry nobody
    'Platform': ('active', 'objects/platform.png', (0, 0, 32, 16), 1, 'top', FULL),
    # #349 (D80): the branch skins; `-left` is the copy drawn on the left of a trunk (`mirror`), a later frame of the strip.
    'Platform:branch': ('active', 'objects/trap-perch.png', (0, 0, 32, 16), 1, 'top', FULL),
    'Platform:branch-left': ('active', 'objects/trap-perch.png', (32, 0, 32, 16), 1, 'top', FULL),
    'FallingPlatform:branch': ('active', 'objects/trap-rotten-perch.png', (0, 0, 32, 16), 1, 'top', FULL),
    'FallingPlatform:branch-left': ('active', 'objects/trap-rotten-perch.png', (96, 0, 32, 16), 1, 'top', FULL),
    'Escalator': ('active', 'objects/GreyOff.png', (0, 0, 32, 8), 1, 'top', FULL),
    # #1267 (D350): the log a fern flower wakes, as it floats; the plank of the old footbridge; and the flower, bud, opening and burning.
    'Escalator:sunken': ('active', 'objects/trap-bog-log.png', (0, 0, 64, 16), 1, 'top', FULL),
    'FallingPlatform:plank': ('active', 'objects/trap-bog-plank.png', (0, 0, 32, 16), 1, 'top', FULL),
    'Trigger:flower': ('active', 'objects/trap-fern-flower.png', (0, 0, 32, 24), 6, 'floor', FULL),
    # #699 (D174): the boss's lifted platforms draw the forest tileset's floating earth island (tiles 102-103), as painted before.
    'BossLift': ('active', 'Tileset/ForestTerrain.png', (16, 80, 32, 16), 1, 'top', FULL),
    'Ladder': ('active', 'objects/ladder.png', (0, 0, 16, 16), 1, 'top', FULL),
    'Trigger': ('active', 'objects/lever.png', (0, 0, 16, 16), 2, 'floor', FULL),  # every Trigger draws a Lever: up, and down once pulled
    'Collectable:Coin': ('active', 'objects/coin.png', (0, 0, 16, 16), 2, 'floor', FULL),  # the face and the edge-on turn (#350)
    'Collectable:Bat': ('active', 'objects/bat.png', (0, 0, 16, 16), 1, 'floor', FULL),
    'Collectable:Mushroom': ('active', 'objects/mushroom.png', (0, 0, 16, 16), 1, 'floor', FULL),
    'Collectable:Page': ('active', 'objects/page.png', (0, 0, 16, 16), 2, 'floor', FULL),  # #777 (D199): both frames, the curl at rest and turned out
    'CarryableTorch': ('active', 'objects/torch.png', (0, 0, 8, 16), 1, 'floor', FULL),
    'Stone': ('active', 'objects/stone.png', (0, 0, 8, 8), 1, 'floor', FULL),
    'FireballRefill': ('active', 'objects/fireball.png', (0, 0, 16, 16), 1, 'floor', FULL),
    'Actionable:Wall': ('active', 'objects/wall-gate.png', (0, 0, 48, 96), 1, 'top', FULL),  # only a vertical Wall draws it
    'Bat': ('active', 'enemy/Bat.png', (0, 0, 16, 16), 4, 'top', FULL),  # the four flap frames of IDLE (art/objects/enemy/bat.grid)
    'RedMob': ('active', 'enemy/Mobs.png', (0, 160, 48, 32), 4, 'floor', FULL),  # every IDLE frame (art/objects/enemy/red-mob.grid)
    'YellowMob': ('active', 'enemy/yellow_mob.png', (0, 160, 48, 32), 4, 'floor', FULL),  # every IDLE frame (art/objects/enemy/yellow-mob.grid)
    'Beetle': ('active', 'objects/monster-beetle.png', (0, 0, 24, 16), 10, 'floor', FULL),  # #327 (D100): every frame, the wind-up's white too
    # D101: the body a killed beetle leaves. It has no placement of its own: it lies wherever a beetle dies, so it is measured
    # by BODY_SWEEP at every spot where a beetle can die (body_sweep). D117 (#571): a body keeps its live palette and rim, so it is
    # active like the monster (outline >= ACTIVE_OUTLINE_MIN at every spot); its pose, not its palette, says it is dead.
    'Beetle:body': ('active', 'objects/monster-beetle-body.png', (0, 0, 24, 16), 1, 'floor', FULL),
    # #330 (D145): the flying beetle is measured along its flight line and at the ends of its dives (flying_beetle_parts), in
    # every frame; its body, lying wherever it can be killed, by BODY_SWEEP (D101, D117).
    'FlyingBeetle': ('active', 'objects/monster-flying-beetle.png', (0, 0, 40, 32), 10, 'top', FULL),
    'FlyingBeetle:body': ('active', 'objects/monster-flying-beetle-body.png', (0, 0, 40, 32), 1, 'floor', FULL),
    # The Swamp's peat post (#646): what stands over the water at rest; the water is laid over its foot.
    'Hummock': ('active', 'objects/trap-bog-hummock.png', (0, 0, 48, 32), 1, 'top', FULL),
    # #645 (D151): the swarm is measured as it is seen, its mosquitoes composed where MosquitoSwarm draws them when
    # gathered, both wing frames (swarm_frames), along its line (swarm_parts).
    'MosquitoSwarm': ('active', 'objects/monster-mosquito.png', (0, 0, 22, 18), 2, 'top', FULL),
    'Spider': ('active', 'objects/monster-spider.png', (0, 0, 32, 16), 9, 'floor', FULL),  # #328 (D102): every frame
    'Spider:body': ('active', 'objects/monster-spider-body.png', (0, 0, 32, 16), 1, 'floor', FULL),  # D101, by BODY_SWEEP; D117
    # #483 (D103): a spider authored as a polyline route is measured along it (spider_parts): its floor frames every 16 px of
    # each floor, its wall frames (wall1, wall2, walltap) every 16 px up each wall, head up and head down (`-down`, flipped), on
    # the wall's side (`-left` mirrored for a solid on its left); on a thread its hanging frames every 8 px down the column and
    # the 1x4 silk tile every 4 px. A dark wall face fails the placement here, not in the art (the placement rule of D103).
    'Spider:wall': ('active', 'objects/monster-spider-wall.png', (0, 0, 16, 32), 3, 'top', FULL),
    'Spider:hang': ('active', 'objects/monster-spider.png', (288, 0, 32, 16), 2, 'top', FULL),
    'Spider:silk': ('active', 'objects/monster-spider.png', (352, 0, 1, 4), 1, 'top', FULL),
    # #329 (D106): the snail is measured along its range (snail_parts) in every frame, and its gob, both wobble frames, along
    # every firing line where the snail draws it (the gob's cell is the strip's ninth, its two 8x8 frames at the cell's top-left).
    'Snail': ('active', 'objects/monster-snail.png', (0, 0, 24, 16), 8, 'floor', FULL),
    'Snail:gob': ('active', 'objects/monster-snail.png', (192, 0, 8, 8), 2, 'top', FULL),
    'Snail:body': ('active', 'objects/monster-snail-body.png', (0, 0, 24, 16), 1, 'floor', FULL),  # D101, by BODY_SWEEP; D117
    # #950 (D221): the hedgehog is measured along its range (hedgehog_parts) in every frame, soft and rolled up; its body, lying wherever
    # it can be killed, by BODY_SWEEP (D101, D117).
    'Hedgehog': ('active', 'objects/monster-hedgehog.png', (0, 0, 24, 16), 13, 'floor', FULL),
    'Hedgehog:body': ('active', 'objects/monster-hedgehog-body.png', (0, 0, 24, 16), 1, 'floor', FULL),
    # #949 (D221): the magpie is measured where Magpie draws it (magpie_parts): its eleven frames at its perch, its bough, the cone
    # (both wobble frames, cell 12) along the floor in its sight. A placement in a map is classified here, never silenced. The cone's
    # shadow has no row: it is the falling stone's own `trap-shadow.png` (D245), dark by the author's decision, which the active tier's
    # outline does not fit; it is measured against the floor it lies on by its own rule, check_ground_shadows (D323).
    'Magpie': ('active', 'objects/monster-magpie.png', (0, 0, 32, 24), 11, 'top', FULL),
    'Magpie:cone': ('active', 'objects/monster-magpie.png', (384, 0, 10, 10), 2, 'top', FULL),
    'Magpie:body': ('active', 'objects/monster-magpie-body.png', (0, 0, 32, 24), 1, 'floor', FULL),  # D101, by BODY_SWEEP; D117
    'MagpieBough': ('active', 'objects/trap-magpie-bough.png', (0, 0, 48, 10), 1, 'top', FULL),  # the bough Level adds beside each magpie
    # #1166 (D313): the dripping stalactite (drip_parts): its four frames where it hangs, its groove over its span and its drop along
    # the groove and on the first floor under every column it can fall in.
    'DripStalactite': ('active', 'objects/trap-dripstone.png', (0, 0, 16, 24), 4, 'top', FULL),
    'DripStalactite:drop': ('active', 'objects/trap-drip.png', (0, 0, 10, 10), 2, 'top', FULL),
    'DripStalactite:stain': ('active', 'objects/trap-drip-stain.png', (0, 0, 24, 4), 1, 'top', FULL),
    'DripStalactite:groove': ('active', 'objects/trap-drip-groove.png', (0, 0, 16, 4), 1, 'top', FULL),
    # D250: the owl is measured where it perches (owl_parts): its ten frames at the object's corner and its bough. Its dive and its
    # lying body are not measured yet (the dive is a flight over the hero's line, the body lies where it is killed).
    'Owl': ('active', 'objects/monster-owl.png', (0, 0, 32, 32), 10, 'top', FULL),
    'OwlBough': ('active', 'objects/trap-owl-bough.png', (0, 0, 48, 10), 1, 'top', FULL),
    # #1165 (D311): the watching crystal, every frame where it stands (dark to broken); its splinter is a flight, as the owl's dive.
    'Crystal': ('active', 'objects/trap-crystal.png', (0, 0, 32, 32), 6, 'floor', FULL),
    # #331 (D115): every frame of the wolf, and its body (D101); measured over its range in forest-glade (#331): live frames
    # outline 0.411 to 0.542; its body, active since D117, 0.460 at worst (2026-11-27, #594).
    'Wolf': ('active', 'objects/monster-wolf.png', (0, 0, 48, 24), 20, 'floor', FULL),
    'Wolf:leap': ('active', 'objects/monster-wolf.png', (912, 0, 48, 24), 1, 'floor', FULL),   # #525: the frame drawn off the floor
    'Wolf:body': ('active', 'objects/monster-wolf-body.png', (0, 0, 48, 24), 1, 'floor', FULL),
    # #478 (D101, D117): the bodies of the three inherited monsters, cells of their own sheets, measured by BODY_SWEEP: the
    # bat's cell (4, 4), and the last death frame (row 4, column 3) of each mob.
    'Bat:body': ('active', 'enemy/Bat.png', (64, 64, 16, 16), 1, 'floor', FULL),
    'RedMob:body': ('active', 'enemy/Mobs.png', (144, 128, 48, 32), 1, 'floor', FULL),
    'YellowMob:body': ('active', 'enemy/yellow_mob.png', (144, 128, 48, 32), 1, 'floor', FULL),
    'Boss': ('active', 'enemy/Boss.png', (0, 224, 48, 32), 4, 'floor', FULL),  # every THRONE frame, its rest state (art/objects/enemy/boss.grid)
    'Player': ('active', 'hero/hero-right.png', (0, 0, 80, 64), 11, 'floor', FULL),  # idle facing right (#706, D168)
    # #363 (D88): the deadfall draws three parts at rest, each placed by deadfall_parts as the game draws it: the bough on the
    # object, the tied log hauled up on the far side, the taut trip vine on the floor. `-right` keys are the mirrored copies.
    'Deadfall': ('active', 'objects/trap-deadfall-bough.png', (0, 0, 112, 24), 1, 'top', FULL),
    'Deadfall:log': ('active', 'objects/trap-deadfall.png', (0, 0, 32, 16), 1, 'top', FULL),
    'Deadfall:vine': ('active', 'objects/trap-deadfall-vine.png', (0, 0, 24, 8), 1, 'top', FULL),
    # #951 (D221): the rolling trunk at rest, its first frame on the object's own box (the stake beside it is drawn on the hero's side, 8x24).
    'RollingTrunk': ('active', 'objects/trap-rolling-trunk.png', (0, 0, 48, 48), 4, 'top', FULL),   # all four turn frames
    'RollingTrunk:stake': ('active', 'objects/trap-rolling-trunk-stake.png', (0, 0, 8, 24), 3, 'floor', FULL),   # whole, strain, snapped
}
DECOR_MIRROR = '-mirror'  # the key suffix of a Decor drawn mirrored
MIRRORED = {f'{key}-right': key for key in ('Deadfall', 'Deadfall:log', 'Deadfall:vine', 'Bramble', 'RollingTrunk:stake', 'FallingStone:bough')}
MIRRORED['FlyingBeetle-left'] = 'FlyingBeetle'  # drawn mirrored about its body's middle when it faces left (FlyingBeetle.draw)
MIRRORED.update({'Spider:wall-left': 'Spider:wall', 'Spider:wall-left-down': 'Spider:wall'})
# A Decor with `mirror=true` is drawn flipped (Decor.render), so it is measured flipped: `Decor:<kind>-mirror` (#635).
MIRRORED.update({f'{key}{DECOR_MIRROR}': key for key in SPRITES if key.startswith('Decor:')})
SPRITES.update({mirrored: SPRITES[key] for mirrored, key in MIRRORED.items()})
# Keys drawn upside down (a spider heading down a wall, Spider.renderWall).
FLIPPED = {'Spider:wall-down': 'Spider:wall', 'Spider:wall-left-down': 'Spider:wall'}
SPRITES.update({flipped: SPRITES[key] for flipped, key in FLIPPED.items() if flipped not in SPRITES})
# Types that draw no sprite of their own, with what they are (a new type must be added to one of the two tables).
NO_SPRITE = {
    'Torch': 'a particle light (effects.Torch), no sprite',
    'Actionable': 'a lever target: a Torch is a particle light, a horizontal Wall draws nothing (a vertical one is Actionable:Wall)',
    'Checkpoint': 'an invisible zone',
    'QuickSand': 'collision only; drawn by the tile layer',
    'RisingWater': "the same surface, which climbs; its plug, jet and marks hang on the back wall and hurt nobody (D355)",
    'BlackWater': "no figure but the surface of a pit, as wide as the gap and laid over what sinks in it; a pit is told by the edges of its banks",
    'Wall': 'collision only; drawn by the tile layer',
    None: 'an untyped collision block; drawn by the tile layer',
}
SPRITE_GROUPS = ('SpawnPoints', 'Collisions')
# Tile-layer scenery reported against the map background (report only, #831): (row range, column range) in the tileset.
TILE_SCENERY = {'tuft': ((6, 6), (17, 17)), 'dead tree': ((4, 6), (9, 16))}


def linear(c):
    c /= 255
    return c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4


def oklab(pixel, glow=1.0):
    r, g, b = (linear(min(255, pixel[i] * glow)) for i in range(3))
    l = (0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b) ** (1 / 3)
    m = (0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b) ** (1 / 3)
    s = (0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b) ** (1 / 3)
    return (0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
            1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
            0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s)


def is_opaque(image, x, y):
    return 0 <= x < image.width and 0 <= y < image.height and image.getpixel((x, y))[3] >= ALPHA_MIN


# The hot loops work on arrays: numpy selects the pixels, and the colour maths stays the scalar `oklab` and `math.dist`, run
# once per distinct colour (numpy's own power function may differ from them in the last bit). Sums keep the row-major order of
# the pixels (NEIGHBOURS order within a pixel).


def colour_array(image, modes):
    """`image` as an (height, width, channel) array; only the modes whose first channels are red, green and blue."""
    if image.mode not in modes:
        raise ValueError(f'the gate measures {" or ".join(modes)} images, not {image.mode}')
    return np.asarray(image)


def colour_codes(pixels):
    """One int per pixel of an (..., channel) array: its RGB, alpha dropped."""
    red, green, blue = np.moveaxis(pixels[..., :RGB].astype(np.int64), COLOUR_AXIS_LAST, 0)
    return (red << RED_SHIFT) | (green << CHANNEL_BITS) | blue


@functools.lru_cache(maxsize=None)  # keyed by the colour and the glow alone, which are all that `oklab` reads: never stale
def code_oklab(code, glow=1.0):
    return oklab((code >> RED_SHIFT, (code >> CHANNEL_BITS) & CHANNEL_MASK, code & CHANNEL_MASK), glow)


def per_distinct(codes, value):
    """The array of value(code) for every entry of the 1-D `codes`, computed once per distinct code."""
    distinct, index = np.unique(codes, return_inverse=True)
    return np.array([value(code) for code in distinct.tolist()], dtype=np.float64)[index]


def measure(sprite, background, x, y, glow=1.0):
    """(outline, body) of `sprite` drawn with its top-left at (x, y) over `background`; outline is None with no edge."""
    pixels = colour_array(sprite, SPRITE_MODES)
    # Every array below is the sprite's box grown by the MARGIN its edge pixels' neighbours lie in.
    solid = np.pad(pixels[..., ALPHA] >= ALPHA_MIN, MARGIN)
    inside = np.zeros(solid.shape, dtype=bool)
    inside[max(0, MARGIN - y):max(0, background.height + MARGIN - y), max(0, MARGIN - x):max(0, background.width + MARGIN - x)] = True
    rows, columns = np.nonzero(solid & inside)
    if not rows.size:
        return None, None  # nothing opaque inside the background (an empty tile cell)
    box = (x - MARGIN, y - MARGIN, x + sprite.width + MARGIN, y + sprite.height + MARGIN)
    under = colour_codes(colour_array(background.crop(box), BACKGROUND_MODES))  # zeros past the background, never read
    own = colour_codes(pixels)[rows - MARGIN, columns - MARGIN]
    body = per_distinct((own << COLOUR_BITS) | under[rows, columns],
                        lambda both: math.dist(code_oklab(both >> COLOUR_BITS, glow), code_oklab(both & COLOUR_MASK))).tolist()
    near_rows, near_columns = rows[:, None] + NEIGHBOUR_ROWS, columns[:, None] + NEIGHBOUR_COLUMNS
    edge = ~solid[near_rows, near_columns] & inside[near_rows, near_columns]  # (pixel, neighbour)
    lightness = per_distinct(own, lambda code: code_oklab(code, glow)[0])
    outside = per_distinct(under[near_rows[edge], near_columns[edge]], lambda code: code_oklab(code)[0])
    pairs = np.abs(np.broadcast_to(lightness[:, None], edge.shape)[edge] - outside).tolist()
    return (sum(pairs) / len(pairs) if pairs else None), sum(body) / len(body)


def chroma_p90(sprite, glow=1.0):
    pixels = colour_array(sprite, SPRITE_MODES)
    opaque = colour_codes(pixels)[pixels[..., ALPHA] >= ALPHA_MIN]
    chroma = np.sort(per_distinct(opaque, lambda code: math.hypot(*code_oklab(code, glow)[1:])))
    return chroma[max(0, int(CHROMA_PERCENTILE * len(chroma)) - 1)].item()


# More frames measured under the same key: the hero faces either way at every placement (#706, D168).
EXTRA_FRAMES = {'Player': (('hero/hero-left.png', (0, 0, 80, 64), 11),  # idle facing left
                          ('hero/hero-right.png', (0, 448, 80, 64), 11), ('hero/hero-left.png', (0, 448, 80, 64), 11))}  # carry idle, row 7


BRAMBLE_CLUMP = 16  # the clump frame's width: it is drawn at the root end of the object, not centred on it


def frames(key):
    if key == 'MosquitoSwarm':
        return swarm_frames()
    _, sheet, box, count, _, _ = SPRITES[key]
    result = []
    for sheet, (x, y, w, h), count in ((sheet, box, count), *EXTRA_FRAMES.get(key, ())):
        image = Image.open(ROOT / 'assets/images' / sheet).convert('RGBA')
        result += [image.crop((x + n * w, y, x + n * w + w, y + h)) for n in range(count)]
    if key in MIRRORED:
        result = [frame.transpose(Image.Transpose.FLIP_LEFT_RIGHT) for frame in result]
    if key in FLIPPED:
        result = [frame.transpose(Image.Transpose.FLIP_TOP_BOTTOM) for frame in result]
    return result


# The spider's route (#483, D103), as Spider.Route traces it: the floor frame, the wall frame and the hanging frame.
SPIDER_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/entity/enemy/Spider.java'
SPIDER_FRAME = (32, 16)
SPIDER_WALL = (16, 32)
SPIDER_BODY_X = 2
SPIDER_BODY_WIDTH = 20
SPIDER_HANG_CLEARANCE = java_float(SPIDER_JAVA, 'HANG_CLEARANCE')
SPIDER_HANG_BODY_X = java_float(SPIDER_JAVA, 'HANG_BODY_X')
SPIDER_HANG_BODY_WIDTH = java_float(SPIDER_JAVA, 'HANG_BODY_WIDTH')
SPIDER_HANG_GAP = java_float(SPIDER_JAVA, 'HANG_GAP')
SPIDER_HANG_THREAD_X = java_float(SPIDER_JAVA, 'HANG_THREAD_X')  # the spinnerets' x in the hanging frame
SPIDER_STEP = 16
SPIDER_HANG_STEP = 8
SPIDER_START_FLOOR_FAR = 2  # a start thread's floor runs from point 1 (the lip) to point 2
SPIDER_SILK_TILE = 4


def spider_thread_out(lip_on_right):
    """Spider.threadOut: the hanging body clears the ledge's face by HANG_CLEARANCE on either side of a lip."""
    return SPIDER_HANG_CLEARANCE + (SPIDER_HANG_THREAD_X - SPIDER_HANG_BODY_X if lip_on_right
                                    else SPIDER_HANG_BODY_X + SPIDER_HANG_BODY_WIDTH - SPIDER_HANG_THREAD_X)


def spider_solids(root):
    """The static solids a route's walls run along: untyped and Wall collision boxes, in world px."""
    out = []
    for group in root.findall('objectgroup'):
        if group.get('name') != 'Collisions':
            continue
        offset_y = float(group.get('offsety', '0'))
        for obj in group.findall('object'):
            if obj.get('type') in (None, '', 'Wall'):
                out.append((float(obj.get('x')), float(obj.get('y')) + offset_y, float(obj.get('width', TILE)),
                            float(obj.get('height', TILE))))
    return out


def _covers(solids, x, top, bottom, on_right):
    covered, grew = top, True
    while grew and covered < bottom:
        grew = False
        for sx, sy, sw, sh in solids:
            if (sx == x if on_right else sx + sw == x) and sy <= covered < sy + sh:
                covered, grew = sy + sh, True
    return covered >= bottom


def spider_route(root, x, y, text):
    """The route Spider.Route.trace builds from a polyline (#483, D103), in the same terms: legs as dicts with `kind` ('floor'
    or 'wall'), `lo`, `hi` (position.x on a floor, the wall frame's top on a wall), `line` (the floor line, or the face's x) and,
    on a wall, `solid_right`; threads as dicts with `side` (0 at the route's start, 1 at its end), `thread_x`, `anchor_y` and
    `end_y` (the spinnerets at the thread's end). A polyline that is not a route gives no legs (Spider names it at load).
    The JUnit and Python sides are pinned to the same fixture, core/src/test/resources/tiles/spider-routes.json."""
    points = [(x + float(a), y + float(b)) for a, b in (pair.split(',') for pair in text.split())]
    solids = spider_solids(root)
    _, fh = SPIDER_FRAME
    _, wh = SPIDER_WALL
    segments = len(points) - 1
    pieces = []
    for s, ((ax, ay), (bx, by)) in enumerate(zip(points, points[1:])):
        if ay == by:
            pieces.append(('floor', s))
            continue
        top, bottom = min(ay, by), max(ay, by)
        right, left_side = _covers(solids, ax, top, bottom, True), _covers(solids, ax, top, bottom, False)
        if right != left_side:
            pieces.append(('wall', s, right))  # the third field: the solid is on the face's right
        elif s in (0, segments - 1) and not (right or left_side):
            pieces.append(('thread', s))
        else:
            return {'legs': [], 'threads': []}
    legs, threads = [], []
    for piece in pieces:
        kind, s = piece[0], piece[1]
        (ax, ay), (bx, by) = points[s], points[s + 1]
        if kind == 'floor':
            legs.append({'kind': 'floor', 'lo': min(ax, bx) - SPIDER_BODY_X, 'hi': max(ax, bx) - SPIDER_BODY_X - SPIDER_BODY_WIDTH,
                         'line': ay})
        elif kind == 'wall':
            legs.append({'kind': 'wall', 'lo': min(ay, by), 'hi': max(ay, by) - wh, 'line': ax, 'solid_right': piece[-1]})
    for piece in pieces:
        if piece[0] != 'thread':
            continue
        s = piece[1]
        start = s == 0
        (lip_x, lip_y), floor_y = (points[1], points[0][1]) if start else (points[s], points[s + 1][1])
        floor_far = points[SPIDER_START_FLOOR_FAR][0] if start else points[s - 1][0]  # the other end of the floor it hangs from
        out = 1 if floor_far < lip_x else -1
        threads.append({'side': 0 if start else 1, 'thread_x': lip_x + out * spider_thread_out(out > 0), 'anchor_y': lip_y,
                        'end_y': floor_y - SPIDER_HANG_GAP - fh})
    return {'legs': legs, 'threads': threads}


def spider_parts(root, x, y, text):
    """(key, left, top, w, h) for every pose a spider takes along its polyline route, where Spider draws it."""
    route = spider_route(root, x, y, text)
    fw, fh = SPIDER_FRAME
    ww, wh = SPIDER_WALL
    for leg in route['legs']:
        if leg['kind'] == 'floor':  # position.x from end to end, the frame on the floor line
            for left in range(int(leg['lo']), int(leg['hi']) + 1, SPIDER_STEP):
                yield 'Spider', left, leg['line'] - fh, fw, fh
            continue
        right = leg['solid_right']  # the frame on the open side of the face, head up and head down
        cell_x = leg['line'] - ww if right else leg['line']
        for cell_top in range(int(leg['lo']), int(leg['hi']) + 1, SPIDER_STEP):
            for down in (False, True):
                yield 'Spider:wall' + ('' if right else '-left') + ('-down' if down else ''), cell_x, cell_top, ww, wh
    for thread in route['threads']:
        thread_x, lip_y, end = thread['thread_x'], thread['anchor_y'], thread['end_y']
        for cell_top in range(int(lip_y), int(end) + 1, SPIDER_HANG_STEP):
            yield 'Spider:hang', thread_x - SPIDER_HANG_THREAD_X, cell_top, fw, fh
        for silk_top in range(int(lip_y), int(end), SPIDER_SILK_TILE):
            yield 'Spider:silk', thread_x, silk_top, 1, SPIDER_SILK_TILE


# The flying beetle (#330, D145), as FlyingBeetle draws it: along its flight line, and where its dives end, on the floor
# within its commit reach past either end of the line.
FLYING_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/entity/enemy/FlyingBeetle.java'
BOSS_ARENA_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/entity/enemy/BossArena.java'
BOSS_LIFT_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/entity/objects/BossLift.java'
BOSS_SUMMON_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/entity/enemy/BossSummon.java'
BOSS_FEET_BELOW_MARKER = 32  # RoomChecks.BOSS_FEET_BELOW_MARKER
HERO_FRAME_WIDTH = 48  # the Player's frame
HERO_BODY_WIDTH = 14  # its body box
PORTAL_WIDTH = 24  # Level.VICTORY_PORTAL_WIDTH
PORTAL_MARGIN = 16  # Level.VICTORY_PORTAL_MARGIN
FLYING_FRAME = (40, 32)
FLIGHT_STEP = 1         # px between the measured positions of a flyer: every pixel of its route
FLYING_STEP = 16        # px between the places along a beetle's flight that the parallax gate protects (`placements`)


def flying_route(boxes, x, y, props):
    """FlyingBeetle.routeBottom (D146) for a monster authored at (x, y) over the static `boxes`: left -> the body's bottom
    there, lifted over what the line crosses."""
    n = lambda name: java_number(FLYING_JAVA, name)
    low, high = x - float(props.get('offNeg', 0)) * TILE, x + float(props.get('offPos', 0)) * TILE
    body_x, width, height, climb = n('BODY_X'), n('BODY_WIDTH'), n('BODY_HEIGHT'), n('CLIMB_HEIGHT')
    line = y + n('BODY_Y') + height
    climbed = [(bx, by, bw) for bx, by, bw, bh in boxes
               if bx < high + body_x + width and bx + bw > low + body_x and by <= line and by + bh > line - height
               and line - (by - climb) <= n('MAX_CLIMB')]

    def bottom(left):
        return min([line] + [by - climb + max(0, bx - (left + body_x + width), left + body_x - (bx + bw)) for bx, by, bw in climbed])
    return bottom


def flying_beetle_parts(root, x, y, props, step=FLIGHT_STEP):
    """(key, left, top, w, h) every `step` px of the flight route, and of the dive ends that have a floor under them."""
    fw, fh = FLYING_FRAME
    low, high = x - float(props.get('offNeg', 0)) * TILE, x + float(props.get('offPos', 0)) * TILE
    boxes = landings(root)
    route = flying_route(boxes, x, y, props)
    line = y + java_number(FLYING_JAVA, 'BODY_Y') + java_number(FLYING_JAVA, 'BODY_HEIGHT')
    for left in _steps_every(low, high, step):
        yield 'FlyingBeetle', left, y + route(left) - line, fw, fh
    reach = java_number(FLYING_JAVA, 'COMMIT_REACH')
    middle = java_number(FLYING_JAVA, 'BODY_X') + java_number(FLYING_JAVA, 'BODY_WIDTH') / 2
    deepest = line + java_number(FLYING_JAVA, 'MAX_HEIGHT')   # a dive goes this far under the level line, from any height
    for left in _steps_every(low - reach, high + reach, step):
        floor = drop(boxes, left + middle, left + middle + 1, route(min(max(left, low), high)))
        if floor is not None and floor <= deepest:
            yield 'FlyingBeetle', left, floor - fh, fw, fh


def summoned_beetle_parts(root, y, step=FLIGHT_STEP):
    """(key, left, top, w, h) of the boss's summoned beetles (#713, D175) where they hang: over the arena floor from wall to
    wall and over each lifted platform, at rest and raised, wherever a hero on it draws them (every `step` px), and at the three
    places they come out of. Their dives and the flight between those places are not measured."""
    fw, fh = FLYING_FRAME
    floor = y + BOSS_FEET_BELOW_MARKER
    boss = next(o for o in root.iter('object') if o.get('type') == 'Boss')
    room_x, _, room_w, _ = room_of(root, float(boss.get('x')), float(boss.get('y')))
    middle = java_number(FLYING_JAVA, 'BODY_X') + java_number(FLYING_JAVA, 'BODY_WIDTH') / 2
    bottom = java_number(FLYING_JAVA, 'BODY_Y') + java_number(FLYING_JAVA, 'BODY_HEIGHT')
    height = java_number(FLYING_JAVA, 'SUMMON_HEIGHT')
    rise = java_number(BOSS_LIFT_JAVA, 'RISE_PX')
    beside = java_number(BOSS_SUMMON_JAVA, 'HOVER_SPACING') + HERO_BODY_WIDTH / 2
    lifts = [(float(o.get('x')), float(o.get('y')) + float(g.get('offsety', '0')), float(o.get('width')))
             for g in root.findall('objectgroup') for o in g.findall('object') if o.get('type') == 'BossLift']
    # (surface, leftmost and rightmost frame left over it)
    spans = [(floor, room_x, room_x + room_w - fw)]
    for x, rest, width in lifts:
        spans.extend((surface, x - beside - middle, x + width + beside - middle) for surface in (rest, rest - rise))
    for surface, low, high in spans:
        for left in _steps_every(max(low, room_x), min(high, room_x + room_w - fw), step):
            yield 'FlyingBeetle', left, surface - height - bottom, fw, fh
    ceiling = max(float(c.get('y')) + float(c.get('height')) for c in root.find("objectgroup[@name='Collisions']")
                  if room_x <= float(c.get('x')) < room_x + room_w
                  and float(c.get('y')) + float(c.get('height')) < min(rest for _, rest, _ in lifts) - rise)
    top = ceiling + java_number(BOSS_ARENA_JAVA, 'ENTRY_BELOW_CEILING') - java_number(FLYING_JAVA, 'BODY_Y')
    start = next(o for o in root.iter('object') if o.get('type') == 'RoomStart'
                 and room_x <= float(o.get('x')) < room_x + room_w)
    # BossArena.middle: between the hero's spawn frame at the entrance and the exit portal's place (RoomChecks.bossArena).
    clear_middle = (float(start.get('x')) + HERO_FRAME_WIDTH + room_x + room_w - PORTAL_WIDTH - PORTAL_MARGIN) / 2
    spacing = java_number(BOSS_ARENA_JAVA, 'ENTRY_SPACING')
    for step in (-spacing, 0, spacing):
        yield 'FlyingBeetle', clear_middle + step - middle, top, fw, fh


# The mosquito swarm (#645, D151), as MosquitoSwarm draws it gathered: its mosquitoes at their home places, along its line.
SWARM_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/entity/enemy/MosquitoSwarm.java'
SWARM_MIRRORED_EVERY = 2  # MosquitoSwarm.render draws every second mosquito mirrored
SWARM_STEP = 8  # px between the places along the line that the parallax gate protects (`placements`)


SWARM_CLOCKS = (0.0, 3.7)  # seconds of the swarm's own clock sampled: two shapes of the cloud


def swarm_steps():
    """MosquitoSwarm.STEPS, the irrational steps each mosquito's constants come from."""
    text = (ROOT / SWARM_JAVA).read_text(encoding='utf-8')
    return [float(v.strip().rstrip('f')) for v in re.search(r'float\[\] STEPS = \{([^}]*)\}', text).group(1).split(',')]


@functools.lru_cache(maxsize=None)  # it reads the Java source for every constant: once per mosquito and moment
def swarm_place(i, clock):
    """Mirror of MosquitoSwarm.mosquitoX/Y gathered: the top-left of mosquito i in the cloud's box at `clock`."""
    def number(name):
        text = (ROOT / SWARM_JAVA).read_text(encoding='utf-8')
        return float(re.search(rf'\b{name} = ([0-9.]+)f?\b', text).group(1))
    steps = swarm_steps()

    def share(k):
        turns = (i + 1) * steps[k]
        return turns - int(turns)

    reach, slow_rate, quick_rate, slow_phase, quick_phase, axis_steps = (
        java_int(SWARM_JAVA, n) for n in ('REACH', 'SLOW', 'QUICK', 'SLOW_PHASE', 'QUICK_PHASE', 'AXIS_STEPS'))

    def swing(base, name, rate, phase):
        turns = clock * (number(f'{name}_RATE') + number(f'{name}_SPREAD') * share(base + rate)) + share(base + phase)
        return math.sin(turns * FULL_TURN)

    def stray(axis):
        base = axis * axis_steps
        slow_share = number('SLOW_SHARE')
        swings = slow_share * swing(base, 'SLOW', slow_rate, slow_phase) + (1 - slow_share) * swing(base, 'QUICK', quick_rate, quick_phase)
        return (number('REACH_MIN') + number('REACH_SPREAD') * share(base + reach)) * swings

    u, v = stray(0), stray(1)
    width, height = number('WIDTH'), java_int(SWARM_JAVA, 'HEIGHT')
    middle_x = width / 2 + u * math.sqrt(1 - v * v / 2) * number('PATH_X')
    middle_y = height / 2 + v * math.sqrt(1 - u * u / 2) * number('PATH_Y')
    left = middle_x - number('MOSQUITO_WIDTH') / 2
    left = math.floor(left) if middle_x > width / 2 else math.ceil(left)
    return int(left), math.floor(middle_y - number('MOSQUITO_HEIGHT') / 2 + HALF_UP)


def swarm_frames():
    """The gathered cloud at both wing frames and two moments: mosquito i is fed every FED_EVERY-th, mirrored when i is odd."""
    _, sheet, (_, _, width, height), count, _, _ = SPRITES['MosquitoSwarm']
    image = Image.open(ROOT / 'assets/images' / sheet).convert('RGBA')
    w, h, wings, fed, mosquitoes = (java_int(SWARM_JAVA, n)
                                    for n in ('MOSQUITO_WIDTH', 'MOSQUITO_HEIGHT', 'WING_FRAMES', 'FED_EVERY', 'COUNT'))
    result = []
    for clock in SWARM_CLOCKS:
        for phase in range(count):
            cloud = Image.new('RGBA', (width, height))
            for i in range(mosquitoes):
                cell = (wings if i % fed == 0 else 0) + (phase + i) % wings
                mosquito = image.crop((cell * w, 0, cell * w + w, h))
                if i % SWARM_MIRRORED_EVERY:
                    mosquito = mosquito.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
                cloud.alpha_composite(mosquito, swarm_place(i, clock))
            result.append(cloud)
    return result


def swarm_parts(x, y, props, step=FLIGHT_STEP):
    """(key, left, top, w, h) every `step` px of the swarm's line, both ends included."""
    _, _, (_, _, w, h), _, _, _ = SPRITES['MosquitoSwarm']
    vertical = props.get('isVertical') == 'true'
    at = y if vertical else x
    low, high = at - float(props.get('offNeg', 0)) * TILE, at + float(props.get('offPos', 0)) * TILE
    for place in _steps_every(low, high, step):
        yield ('MosquitoSwarm', x, place, w, h) if vertical else ('MosquitoSwarm', place, y, w, h)


def _steps_every(lo, hi, step):
    lefts = list(range(int(lo), int(hi) + 1, step))
    if not lefts or lefts[-1] != int(hi):
        lefts.append(int(hi))
    return lefts


# The snail (#329, D106), as Snail draws it: its frame along its range, and its gob along every firing line.
SNAIL_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/entity/enemy/Snail.java'
SNAIL_FRAME = (24, 16)
SNAIL_GOB = 8           # the drawn gob, an 8x8 cell centred on its core
SNAIL_STEP = 16         # px between measured snail positions along its range
SNAIL_GOB_STEP = 8      # px between measured gob positions along a line
SNAIL_MOUTH_X = java_float(SNAIL_JAVA, 'MOUTH_X')  # the mouth in the frame facing right
SNAIL_PIVOT_X = java_float(SNAIL_JAVA, 'BODY_X') + java_float(SNAIL_JAVA, 'BODY_WIDTH') / 2  # the body's centre: the mirror's axis
SNAIL_GOB_HEIGHT = java_float(SNAIL_JAVA, 'GOB_HEIGHT')
SNAIL_GOB_RANGE = java_float(SNAIL_JAVA, 'GOB_RANGE')
SNAIL_GOB_CORE = java_float(SNAIL_JAVA, 'GOB_CORE')


def hedgehog_parts(x, y, w, h, props):
    """(key, left, top, w, h) for the hedgehog at every SNAIL_STEP of its range (the same 24x16 frame on the floor line)."""
    fw, fh = SNAIL_FRAME
    low, high = x - float(props.get('offNeg', 0)) * TILE, x + float(props.get('offPos', 0)) * TILE
    lefts = list(range(int(low), int(high) + 1, SNAIL_STEP))
    if lefts[-1] != int(high):
        lefts.append(int(high))
    for left in lefts:
        yield 'Hedgehog', left, y + h - fh, fw, fh


def snail_parts(root, x, y, w, h, props):
    """(key, left, top, w, h) for the snail at every SNAIL_STEP of its range and its gob every SNAIL_GOB_STEP along the
    firing line from each end of the range, facing either way, up to its range or the first solid (Snail.lineEnd)."""
    fw, fh = SNAIL_FRAME
    low, high = x - float(props.get('offNeg', 0)) * TILE, x + float(props.get('offPos', 0)) * TILE
    floor = y + h
    lefts = list(range(int(low), int(high) + 1, SNAIL_STEP))
    if lefts[-1] != int(high):
        lefts.append(int(high))
    for left in lefts:
        yield 'Snail', left, floor - fh, fw, fh
    solids = spider_solids(root)
    line_y = floor - SNAIL_GOB_HEIGHT
    core_top, core = line_y - SNAIL_GOB_CORE / 2, SNAIL_GOB_CORE
    for left in (low, high):
        for right in (True, False):
            mouth = left + SNAIL_MOUTH_X if right else left + 2 * SNAIL_PIVOT_X - SNAIL_MOUTH_X
            d = 0
            while d <= SNAIL_GOB_RANGE:
                cx = mouth + (d if right else -d)
                box_x = cx if right else cx - core
                if any(sx < box_x + core and box_x < sx + sw and sy < core_top + core and core_top < sy + sh for sx, sy, sw, sh in solids):
                    break
                yield 'Snail:gob', cx - SNAIL_GOB / 2, line_y - SNAIL_GOB / 2, SNAIL_GOB, SNAIL_GOB
                d += SNAIL_GOB_STEP


DEADFALL_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/entity/objects/DeadfallTrap.java'
DRIP_JAVA = ROOT / 'core/src/main/java/com/jlogicsoftware/kimeria/entity/objects/DripStalactite.java'
AIMED_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/entity/objects/AimedThrow.java'
MAGPIE_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/entity/enemy/Magpie.java'
MAGPIE_BOUGH_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/entity/objects/PerchBough.java'  # both boughs' shared constants
OWL_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/entity/enemy/Owl.java'
OWL_BOUGH_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/entity/objects/PerchBough.java'
MAGPIE_COLUMN_STEP = 16  # px between measured cone landings along the floor in its sight


def java_number(path, name):
    """A numeric constant with or without the `f` suffix, one of several declared on a line too."""
    text = (ROOT / path).read_text(encoding='utf-8')
    return float(re.search(rf'\b{name}\s*=\s*(-?[0-9.]+)f?\s*[;,]', text).group(1))


def owl_parts(x, y, props):
    """(key, left, top, w, h) for the owl at its perch (the 32x32 frame at the object's corner) and its bough (OwlBough: ROOT_TO_BIRD from the bird, a RISE above its feet line)."""
    fw, fh = java_number(OWL_JAVA, 'FRAME_WIDTH'), java_number(OWL_JAVA, 'FRAME_HEIGHT')
    b = lambda name: java_number(OWL_BOUGH_JAVA, name)
    yield 'Owl', x, y, fw, fh
    left = x - b('ROOT_TO_BIRD') if props.get('trunk') == 'left' else x + fw + b('ROOT_TO_BIRD') - b('WIDTH')
    yield 'OwlBough', left, y + fh - b('RISE'), b('WIDTH'), b('HEIGHT')


def drip_parts(root, x, y):
    """(key, left, top, w, h) for a dripping stalactite (DripStalactite): the growth, the groove across its span and, every
    MAGPIE_COLUMN_STEP across the groove's reach, the drop in the groove and where it lands on the first floor under that column."""
    n = lambda name: java_number(DRIP_JAVA, name)
    width, height, drop = n('WIDTH'), n('HEIGHT'), java_number(AIMED_JAVA, 'DRAW')
    tile, rise = n('GROOVE_TILE'), n('GROOVE_RISE')
    _, _, (_, _, stain_w, stain_h), *_ = SPRITES['DripStalactite:stain']
    yield 'DripStalactite', x, y, width, height
    centre, reach, boxes = x + width / 2, n('GROOVE_REACH'), landings(root)
    left = max(TILE, centre - reach)
    right = min(float(root.get('width')) * TILE - TILE, centre + reach)
    column = left
    while column + drop < right:
        yield 'DripStalactite:groove', column, y, tile, rise
        yield 'DripStalactite:drop', column, y, drop, drop
        floors = [by for bx, by, bw, bh in boxes if bx <= column + drop / 2 < bx + bw and by > y + height]
        if floors:
            yield 'DripStalactite:drop', column, min(floors) - drop, drop, drop
            yield 'DripStalactite:stain', column, min(floors) - stain_h, stain_w, stain_h
        column += MAGPIE_COLUMN_STEP


def magpie_parts(root, x, y, props):
    """(key, left, top, w, h) for the magpie at its perch (the 32x24 frame at the object's corner, whatever its Tiled size), its bough
    (MagpieBough: ROOT_TO_BIRD from the bird, a RISE above its feet line), and, every MAGPIE_COLUMN_STEP across its sight
    (Magpie.SIGHT_RANGE either way), the cone where it lands on the first floor under that column. Its shadow is the falling stone's (check_ground_shadows, D323)."""
    n = lambda name: java_number(MAGPIE_JAVA, name)
    b = lambda name: java_number(MAGPIE_BOUGH_JAVA, name)
    fw, fh = n('FRAME_WIDTH'), n('FRAME_HEIGHT')
    yield 'Magpie', x, y, fw, fh
    left = x - b('ROOT_TO_BIRD') if props.get('trunk') == 'left' else x + fw + b('ROOT_TO_BIRD') - b('WIDTH')
    yield 'MagpieBough', left, y + fh - b('RISE'), b('WIDTH'), b('HEIGHT')
    feet, cone = y + fh, java_number(AIMED_JAVA, 'DRAW')
    boxes = landings(root)
    centre = x + n('BODY_X') + n('BODY_WIDTH') / 2
    reach = int(n('SIGHT_RANGE'))
    for dx in range(-reach, reach + 1, MAGPIE_COLUMN_STEP):
        column = centre + dx
        tops = [by for bx, by, bw, _ in boxes if bx <= column < bx + bw and by >= feet - 1]
        if not tops:
            continue
        floor = min(tops)
        yield 'Magpie:cone', column - cone / 2, floor - cone, cone, cone


def deadfall_parts(x, y, swing_right):
    """(key, left, top, width, height) of the three parts DeadfallTrap.render draws at rest, for a bough object at (x, y)."""
    n = lambda name: java_number(DEADFALL_JAVA, name)
    width, pivot_x, pivot_y = n('BOUGH_WIDTH'), n('PIVOT_X'), n('PIVOT_Y')
    toward, suffix = (1.0, '-right') if swing_right else (-1.0, '')
    px, py = x + (width - pivot_x if swing_right else pivot_x), y + pivot_y
    floor = py + n('FLOOR_BELOW_PIVOT')
    tied = math.radians(n('TIED_DEGREES'))
    cx, cy = px - toward * n('ROPE_LENGTH') * math.sin(tied), py + n('ROPE_LENGTH') * math.cos(tied)
    _, _, (_, _, log_w, log_h), *_ = SPRITES['Deadfall:log']
    _, _, (_, _, vine_w, vine_h), *_ = SPRITES['Deadfall:vine']
    vine_left = px + toward * n('VINE_SPRITE_CENTRE') - vine_w / 2
    return [('Deadfall' + suffix, x, y, width, n('BOUGH_HEIGHT')),
            ('Deadfall:log' + suffix, cx - n('FRAME_CENTRE_X'), cy - n('FRAME_CENTRE_Y'), log_w, log_h),
            ('Deadfall:vine' + suffix, vine_left, floor - n('VINE_SPRITE_DROP'), vine_w, vine_h)]


TRUNK_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/entity/objects/RollingTrunk.java'
TRUNK_HALF = 0.5   # half a size
TRUNK_RECT = 2   # the sprite rectangle is the third field of a SPRITES row


def trunk_parts(x, y, trigger):
    """(key, left, top, width, height) of the two parts RollingTrunk.render draws at rest, for a trunk object at (x, y) rolling towards the line at `trigger`:
    the trunk on its box and the stake straddling the trunk's edge on the side it rolls towards, standing on the bump (`-right` when it is drawn flipped)."""
    size = java_number(TRUNK_JAVA, 'SIZE')
    right = trigger > x + size * TRUNK_HALF
    _, _, stake_w, stake_h = SPRITES['RollingTrunk:stake'][TRUNK_RECT]
    left = (x + size if right else x) - stake_w * TRUNK_HALF
    return [('RollingTrunk', x, y, size, size), ('RollingTrunk:stake' + ('-right' if right else ''), left, y + size - stake_h, stake_w, stake_h)]


HIVE_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/entity/objects/HangingHive.java'


def hive_parts(root, x, y):
    """(key, left, top, width, height) of what HangingHive.render draws for a hive at (x, y): the hive's frames at the object,
    the knocked hive halfway down and lying on the solid, and the stinger tile at every 16 px of the band (mirror of floorBelow)."""
    n = lambda name: java_number(HIVE_JAVA, name)
    width, height, band, mouth = n('WIDTH'), n('HEIGHT'), n('BAND_WIDTH'), y + n('MOUTH_OFFSET')
    left = x + (width - band) / 2
    floor = None
    for group in root.findall('objectgroup'):
        if group.get('name') != 'Collisions':
            continue
        for c in group.findall('object'):
            cx, cy, cw = float(c.get('x')), float(c.get('y')), float(c.get('width', 0))
            if c.get('type') == 'QuickSand' or cy < mouth - n('SIZE_TOLERANCE') or cx >= left + band or cx + cw <= left:
                continue
            floor = cy if floor is None else min(floor, cy)
    parts = [('HangingHive', x, y, width, height)]
    if floor is None:
        return parts  # the game refuses such a map; check_tiled_links says why
    drop = floor - (y + n('FALLING_BOTTOM'))
    parts += [('HangingHive:falling', x, y + drop / 2, width, height),
              ('HangingHive:fallen', x, floor - n('FALLEN_BOTTOM'), width, height)]
    _, _, (_, _, _, tile), *_ = SPRITES['HangingHive:stingers']
    top = mouth
    while top + tile <= floor:
        parts.append(('HangingHive:stingers', left, top, band, tile))
        top += tile
    return parts


def shard_part(root, x, y, width, height, key='FallingStone:shards'):
    """[(key, left, top, width, height)] of the shards (#945), or of a bough's chips (D348), where the stone at (x, y) lands: the first solid below it."""
    floors = [float(c.get('y')) for group in root.findall('objectgroup') if group.get('name') == 'Collisions' for c in group.findall('object')
              if c.get('type') != 'QuickSand' and float(c.get('y')) >= y + height
              and float(c.get('x')) < x + width and float(c.get('x')) + float(c.get('width', 0)) > x]
    if not floors:
        return []  # the game refuses such a map; check_tiled_links says why
    _, _, (*_, shards), *_ = SPRITES[key]
    return [(key, x, min(floors) - shards, width, shards)]


FISSURE_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/entity/objects/EmberFissure.java'


LEGHOLD_FRAME = (32, 16)         # LegHold.WIDTH, LegHold.HEIGHT: the sprite's frame, drawn at the object
LEGHOLD_TIP_BOX = (3, 6)         # width and height of the crop of one tooth's top two rows
LEGHOLD_TIPS = (('LegHold:tip', 5, 6), ('LegHold:tip2', 25, 6))   # key, column and row of each tip's crop in the frame


SNARE_REST = (40, 48)   # Snare.REST_WIDTH, REST_HEIGHT: the rest picture, centred on the 24 px loop (8 px outside it on each side)
SNARE_TREE = (24, 120)  # Snare.TREE_WIDTH, TREE_HEIGHT: the sprung and the whipping tree, on the side of the bend
SNARE_LOOP = (24, 6)    # Snare.WIDTH, HEIGHT
SNARE_PAD = 8           # Snare.PAD


CHASE_CANE = (48, 24)  # BrambleChase.CANE_WIDTH, CANE_HEIGHT
CHASE_ROW_PITCH = 15   # BrambleChase.ROW_PITCH
CHASE_EARTH = (48, 10)  # BrambleChase.EARTH_WIDTH, EARTH_HEIGHT
CHASE_EARTH_RISE = 4   # BrambleChase.EARTH_RISE


def chase_parts(root, x, y, width, height):
    """(key, left, top, width, height) of what BrambleChase draws at rest for a wall at (x, y): a cane on every row of its front, also in the warning's pale
    colours, and the torn earth on every floor in front of it (the highest solid top is the one drawn; the others only cost a measurement)."""
    front = x + width
    for row in range(int((height - CHASE_CANE[1]) // CHASE_ROW_PITCH) + 1):
        for key in ('BrambleChase', 'BrambleChase:pale'):
            yield key, front - CHASE_CANE[0], y + row * CHASE_ROW_PITCH, *CHASE_CANE
    tops = {float(c.get('y')) for g in root.findall('objectgroup') if g.get('name') == 'Collisions' for c in g.findall('object')
            if float(c.get('x')) <= front < float(c.get('x')) + float(c.get('width')) and y < float(c.get('y')) < y + height}
    for top in tops:
        yield 'BrambleChase:earth', front, top - CHASE_EARTH_RISE, *CHASE_EARTH


def snare_parts(x, y, bend):
    """(key, left, top, width, height) of what Snare.render draws for a loop at (x, y): the rest picture, the whipping and the sprung tree
    on the bend's side. A right bend draws them mirrored, which these unmirrored crops stand in for."""
    floor = y + SNARE_LOOP[1]
    tree_left = x - SNARE_PAD if bend == 'left' else x + SNARE_LOOP[0] + SNARE_PAD - SNARE_TREE[0]
    return [('Snare', x - SNARE_PAD, floor - SNARE_REST[1], *SNARE_REST), ('Snare:whip', tree_left, floor - SNARE_TREE[1], *SNARE_TREE),
            ('Snare:up', tree_left, floor - SNARE_TREE[1], *SNARE_TREE)]


def leghold_parts(x, y):
    """(key, left, top, width, height) of the leg-hold's frame at the object and of each cue tip where the rest frame draws it."""
    return [('LegHold', x, y, *LEGHOLD_FRAME)] + [(key, x + dx, y + dy, *LEGHOLD_TIP_BOX) for key, dx, dy in LEGHOLD_TIPS]


def fissure_parts(root, obj, x, y, key='EmberFissure'):
    """(key, left, top, width, height) of what EmberFissure.render draws for a fissure at (x, y): its frames at the object,
    and the full jet (the tip on top, every whole 16 px tile up from the floor line), cut by a solid above as
    EmberFissure.ceilingAbove cuts it (a one-way Platform and quicksand do not)."""
    n = lambda name: java_number(FISSURE_JAVA, name)
    props = {p.get('name'): p.get('value') for p in obj.findall('properties/property')}
    width, jet_width, floor = n('WIDTH'), n('JET_WIDTH'), y + n('FLOOR_OFFSET')
    height, left = float(props.get('height') or n('DEFAULT_HEIGHT')), x + (width - jet_width) / 2
    for group in root.findall('objectgroup'):
        if group.get('name') != 'Collisions':
            continue
        for c in group.findall('object'):
            cx, cy, cw, ch = (float(c.get(k, 0)) for k in ('x', 'y', 'width', 'height'))
            if c.get('type') in ('Platform', 'QuickSand') or cx >= left + jet_width or cx + cw <= left:
                continue
            if floor - height < cy + ch <= floor - n('SIZE_TOLERANCE'):
                height = floor - (cy + ch)
    parts = [(key, x, y, width, n('HEIGHT'))]
    _, _, (_, _, _, tile), *_ = SPRITES[f'{key}:jet']
    _, _, (_, _, _, tip), *_ = SPRITES[f'{key}:tip']
    top = floor - height
    parts.append((f'{key}:tip', left, top, jet_width, tip))
    row = floor - tile  # the tile rows are anchored on the floor line (render: floorMod(y - floor, 16)); a partial top row is left out
    while row >= top + tip:
        parts.append((f'{key}:jet', left, row, jet_width, tile))
        row -= tile
    return parts


def with_halo(background, halo, centre_x, centre_y, alpha):
    """`background` with `halo` added on top (GL_SRC_ALPHA, GL_ONE) at `alpha`, centred on (centre_x, centre_y)."""
    layer = Image.new('RGB', background.size)
    scaled = Image.eval(halo.convert('RGB'), lambda channel: int(channel * alpha))
    layer.paste(scaled, (centre_x - halo.width // 2, centre_y - halo.height // 2), halo.getchannel('A'))
    return Image.merge('RGBA', (*ImageChops.add(background.convert('RGB'), layer).split(), background.getchannel('A')))


def tsx_of(root, first):
    """The root element and the path of the `.tsx` a map's `<tileset>` points at, relative to the map's own folder (a room map lies in a
    world folder; the shipped maps do not embed tilesets)."""
    if not first.get('source'):
        raise ValueError('a tileset without a source: the gate reads tilesets from their .tsx files')
    path = (tmx.folder(root) / first.get('source')).resolve()
    return ET.parse(path).getroot(), path


def play_tileset(root):
    """(sheet path, columns) of the map's first tileset, the play layer's (gid 1 on): forest-1 draws the terrain sketch through
    its own `ForestTerrain.tsx`, as forest-0 and forest-2 do since #236. Read from the `.tsx`."""
    first = root.find('tileset')
    if first is None:
        raise ValueError('the map has no tileset')
    tsx, path = tsx_of(root, first)
    image = tsx.find('image')
    if image is None:
        raise ValueError(f'{path.name}: the play tileset must be a sheet')
    return (path.parent / image.get('source')).resolve(), int(tsx.get('columns'))


def sheet_tilesets(root):
    """[(firstgid, columns, sheet)] of every sheet tileset of the map, in file order; a collection of images (the foreground
    pieces) has no sheet and holds no layer tile."""
    sets = []
    for first in root.findall('tileset'):
        tsx, path = tsx_of(root, first)
        image = tsx.find('image')
        if image is None:
            continue
        if int(tsx.get('tilewidth')) != TILE or int(tsx.get('tileheight')) != TILE:
            raise ValueError(f'{path.name}: tiles must be {TILE} px')
        sets.append((int(first.get('firstgid')), int(tsx.get('columns')), sheet_image((path.parent / image.get('source')).resolve())))
    return sets


_SHEETS = {}


def sheet_image(path):
    if path not in _SHEETS:
        _SHEETS[path] = Image.open(path).convert('RGBA')
    return _SHEETS[path]


def render_cells(layer, sets, name):
    """(image, gids, width) of a tile layer drawn from the map's tilesets; a flipped cell is refused (the game refuses it too)."""
    width, height = int(layer.get('width')), int(layer.get('height'))
    gids = [int(v) for v in layer.find('data').text.replace('\n', '').split(',') if v.strip()]
    image = Image.new('RGBA', (width * TILE, height * TILE))
    for index, gid in enumerate(gids):
        if gid & ~GID_MASK:
            raise ValueError(f'{name}: layer {layer.get("name")} has a flipped cell, which the gate does not draw')
        if gid:
            first, columns, sheet = next(entry for entry in reversed(sets) if entry[0] <= gid)
            column, row = (gid - first) % columns, (gid - first) // columns
            image.paste(sheet.crop((column * TILE, row * TILE, column * TILE + TILE, row * TILE + TILE)),
                        ((index % width) * TILE, (index // width) * TILE))
    return image, gids, width


def tile_layer(root, name='map'):
    """The map's play layer: the layer named Background. A map without it fails: the gate never guesses which layer is the play layer."""
    flat = [l.get('name') for l in root.findall('layer') if not is_scenery(l)]
    if len(flat) > 1:  # TiledMapData overwrites every non-scenery tile layer into one play grid, last wins; this gate composites only one
        raise ValueError(f'{name}: more than one non-scenery tile layer {flat} (the game overwrites layer by layer, last wins; the gate composites only {PLAY_LAYER!r})')
    play = next((l for l in root.findall('layer') if l.get('name') == PLAY_LAYER), None)
    if play is None:
        raise ValueError(f'{name}: no layer named {PLAY_LAYER!r} (the play layer; scenery layers come before it)')
    return render_cells(play, sheet_tilesets(root), name)


# wrap: the length of one period, 0 for a layer drawn once; drifts: a clouds layer; drawn: drawn_cells(image); origin: where its x 0 lies in the map
Scenery = namedtuple('Scenery', 'name image factor offset_x offset_y wrap drifts drawn origin')
CELL_PIXEL_AXES = (1, 3)   # of (cell row, pixel row, cell column, pixel column)


def drawn_cells(image):
    """Which TILE x TILE cells of `image` (whole tiles, as render_cells makes it) have any pixel with alpha above 0."""
    alpha = np.asarray(image)[..., ALPHA]
    return alpha.reshape(alpha.shape[0] // TILE, TILE, alpha.shape[1] // TILE, TILE).any(axis=CELL_PIXEL_AXES)


def draws_in(drawn, left, top, right, bottom):
    """False when the box (image px, any part may lie outside) is certainly transparent: it touches no drawn cell."""
    return drawn[max(0, top // TILE):max(0, -(-bottom // TILE)), max(0, left // TILE):max(0, -(-right // TILE))].any()


def is_scenery(layer):
    """TiledMapData.isScenery: a parallax attribute or the property scenery=true."""
    props = {p.get('name'): p.get('value') for p in layer.findall('properties/property')}
    return any(layer.get(a) is not None for a in SCENERY_ATTRIBUTES) or props.get(SCENERY_PROPERTY) == 'true'


def scenery_layers(root, name='map'):
    """What is drawn behind the play layer, in draw order: the map's own scenery layers, and before them, for a room that is
    no cave, the world's distant layers from where the room sees them (#977)."""
    world = None if tmx.is_cave(root) else tmx.backdrop(root)
    behind = [] if world is None else [layer._replace(origin=-tmx.backdrop_x(root)) for layer in world_layers(world)]
    return behind + own_layers(root, name)


@functools.lru_cache(maxsize=None)
def world_layers(world):
    """The layers of a backdrop, rendered once for all its rooms."""
    return own_layers(world, tmx.BACKDROP)


def own_layers(root, name):
    """The map's scenery layers in file order, each as its image and parallax data (opacity folded into alpha)."""
    sets, result = sheet_tilesets(root), []
    for layer in root.findall('layer'):
        if not is_scenery(layer):
            continue
        image = render_cells(layer, sets, name)[0]
        opacity = float(layer.get('opacity', 1))
        if opacity != 1:
            image.putalpha(image.getchannel('A').point(lambda a: int(a * opacity)))
        props = {p.get('name'): p.get('value') for p in layer.findall('properties/property')}
        result.append(Scenery(layer.get('name'), image, float(layer.get('parallaxx', 1)), int(float(layer.get('offsetx', 0))),
                              int(float(layer.get('offsety', 0))), int(float(props.get('wrapx', 0))), float(props.get('driftx', 0)) != 0, drawn_cells(image), 0))
        if 'fogtop' in props:   # the bank of fog over it (world/GroundFog, D353), sampled at DRIFT_PHASES places, two in each of four states of its two readings
            alpha = Image.fromarray(ground_fog.banks(props))
            bank = Image.new('RGBA', alpha.size, tuple(parse_colour(props['fogcolor'])))
            bank.putalpha(alpha)
            result.append(Scenery(FOG, bank, float(layer.get('parallaxx', 1)), 0, int(props['fogtop']), bank.width, True, drawn_cells(bank), 0))
    return result


def shift(factor, cam):
    """ParallaxRenderer.shift: how far a layer of `factor` trails the camera, round(factor * cam), half up."""
    return math.floor(factor * cam + HALF_UP)


def room_of(root, x, y):
    """(x, y, width, height) of the Room holding (x, y)."""
    for group in root.findall('objectgroup'):
        for obj in group.findall('object'):
            if obj.get('type') not in ('Room', 'SideRoom'):   # a side room is a room (D205)
                continue
            rx, ry, rw, rh = (float(obj.get(k)) for k in ('x', 'y', 'width', 'height'))
            if rx <= x < rx + rw and ry <= y < ry + rh:
                return rx, ry, rw, rh
    raise ValueError(f'no Room holds ({x}, {y})')


class Scene:
    """What the game draws behind the sprites of one map: the flat colour, the scenery layers and the play layer."""

    def __init__(self, name, root):
        self.name, self.root = name, root
        self.flat = tuple(map_background(root, name)) + (CHANNEL_MAX,)
        self.play = tile_layer(root, name)[0]
        self.layers = scenery_layers(root, name)
        self.strips = {}

    @property
    def size(self):
        return self.play.size

    def cameras(self, x, y, width, step):
        """The steady camera x values, `step` apart, at which x .. x + width is on screen, inside the camera range of the room
        holding (x, y) (the camera is clamped to its room); (None,) for a map with no scenery layer, where the camera changes nothing."""
        if not self.layers:
            return (None,)
        try:
            room_x, _, room_width, _ = room_of(self.root, x, y)
        except ValueError:   # a position between rooms (the fairy sweep): the whole map
            room_x, room_width = 0, self.size[0]
        low, high = room_x, room_x + max(room_width - VIEW_WIDTH, 0)
        if room_width < VIEW_WIDTH:   # a room narrower than the view is centred in it (Player.cameraTarget)
            return (int(room_x + (room_width - VIEW_WIDTH) // 2),)
        low, high = max(low, math.floor(x) - VIEW_WIDTH), min(high, math.ceil(x + width))
        low, high = min(low, high), max(low, high)
        return sorted({*range(int(low), int(high) + 1, step), int(high)})

    def clamp(self, box):
        left, top, right, bottom = box
        return max(0, int(left)), max(0, int(top)), min(self.size[0], int(right)), min(self.size[1], int(bottom))

    def draw(self, canvas, layers, box, cam, phase):
        left, top, right, bottom = box
        for layer in layers:
            seen_from = cam - layer.origin   # the camera in the layer's own coordinates
            base = layer.offset_x + cam - shift(layer.factor, seen_from)
            if layer.drifts:   # a clouds layer: drifted by `phase` of its wrap length
                base += layer.wrap * phase // DRIFT_PHASES
            # a layer that wraps is one period: as many copies as the box needs, so the seam never shows
            for origin in (range(base + (left - base) // layer.wrap * layer.wrap, right, layer.wrap) if layer.wrap else (base,)):
                part = (left - origin, top - layer.offset_y, right - origin, bottom - layer.offset_y)
                if draws_in(layer.drawn, *part):   # compositing a transparent crop changes nothing, and most are
                    canvas.alpha_composite(layer.image.crop(part))

    def backgrounds(self, box, cam):
        """The RGBA images of `box` (world px, inside the map) that the game draws behind it at steady camera x `cam`: flat colour,
        scenery in file order, the play layer. One image, or one per drift phase when a clouds layer can show through."""
        left, top, right, bottom = box
        phases = (0,)
        drifting = [i for i, layer in enumerate(self.layers) if layer.drifts]
        if cam is not None and drifting:
            over = Image.new('RGBA', (right - left, bottom - top))   # everything drawn after the first clouds layer
            self.draw(over, self.layers[drifting[0] + 1:], box, cam, 0)
            over.alpha_composite(self.play.crop(box))
            if over.getchannel('A').getextrema()[0] != CHANNEL_MAX or any(layer.name == FOG for layer in self.layers):   # fog moves before trunks too
                phases = range(DRIFT_PHASES)
        images = []
        for phase in phases:
            canvas = Image.new('RGBA', (right - left, bottom - top), self.flat)
            if cam is not None:
                self.draw(canvas, self.layers, box, cam, phase)
            canvas.alpha_composite(self.play.crop(box))
            images.append(canvas)
        return images

    def windows(self, box, x, y, width, step=SCENERY_CAMERA_STEP):
        """[(camera, origin x, origin y, image)] for `box`: every distinct background over the cameras of `cameras`."""
        box = self.clamp(box)
        seen, result = set(), []
        for cam in self.cameras(x, y, width, step):
            for image in self.backgrounds(box, cam):
                key = image.tobytes()
                if key not in seen:
                    seen.add(key)
                    result.append((cam, box[0], box[1], image))
        return result


def parse_colour(value):
    """(r, g, b) of a Tiled colour as TiledColour.parse reads it: #RRGGBB, or #AARRGGBB with alpha ff."""
    digits = value[1:] if value.startswith('#') else value
    if len(digits) not in (HEX_RGB, HEX_ARGB) or any(c not in '0123456789abcdefABCDEF' for c in digits):
        raise ValueError(f'{BACKGROUND_PROPERTY}: expected #RRGGBB or #AARRGGBB, got {value!r}')
    if len(digits) == HEX_ARGB:
        if digits[:HEX_PAIR].lower() != OPAQUE_HEX:
            raise ValueError(f'{BACKGROUND_PROPERTY}: must be opaque (alpha ff), got {value!r}')
        digits = digits[HEX_PAIR:]
    return tuple(int(digits[i:i + HEX_PAIR], HEX_BASE) for i in range(0, HEX_RGB, HEX_PAIR))


def map_background(root, name='map'):
    """The map's flat background colour (D92), or its world's behind a room. A shipped map without one fails: the gate never guesses."""
    world = tmx.backdrop(root)
    for prop in (root if world is None else world).findall('properties/property'):
        if prop.get('name') == BACKGROUND_PROPERTY:
            return parse_colour(prop.get('value', ''))
    raise ValueError(f'{name}: set the map property {BACKGROUND_PROPERTY!r} (D92), the colour behind the world')


def composite(layer, colour):
    """The flat background colour, then one tile layer: a map with no scenery layers, and the test fixtures."""
    image = Image.new('RGBA', layer.size, tuple(colour) + (CHANNEL_MAX,))
    image.alpha_composite(layer)
    return image


def key_of(group, obj, props):
    kind = obj.get('type')
    side = '-left' if props.get('mirror') == 'true' else ''
    if group == 'Collisions':
        if kind == 'Platform' and props.get('skin') == 'branch':
            return 'Platform:branch' + side, kind
        if kind == 'Platform' and props.get('skin') == 'lodge':
            return 'Platform:lodge', kind
        return kind if kind == 'Platform' else None, kind
    if kind == 'Decor':
        return 'Decor:' + props.get('kind', 'bush') + (DECOR_MIRROR if side else ''), kind
    if kind == 'Collectable':
        return 'Collectable:' + (props.get('item') or obj.get('name') or 'Coin').title(), kind
    if kind == 'Bramble':
        return ('Bramble-right' if props.get('root') == 'right' else 'Bramble'), kind  # -right: drawn mirrored (Bramble.java)
    if kind == 'FallingStone' and props.get('skin') == 'bough':
        return 'FallingStone:bough' + ('-right' if props.get('trunk') == 'right' else ''), kind  # -right: its tree stands on the right (FallingStone.fromTrunk)
    if kind == 'FallingStone' and props.get('skin') == 'roof-bough':
        return 'FallingStone:roof-bough', kind
    if kind == 'FallingStone' and props.get('ahead') == 'true':
        return 'FallingStone:ahead', kind
    if kind == 'FallingPlatform' and props.get('skin', 'log') == 'log':
        return 'FallingPlatform:log', kind
    if (kind, props.get('skin')) in (('FallingPlatform', 'plank'), ('Escalator', 'sunken'), ('Trigger', 'flower')):
        return f"{kind}:{props['skin']}", kind
    if kind == 'FallingPlatform' and props.get('skin') == 'branch':
        return 'FallingPlatform:branch' + side, kind
    if kind == 'Actionable' and props.get('type') == 'Wall' and props.get('movement') == 'vertical':
        return 'Actionable:Wall', kind
    return (kind if kind in SPRITES else None), kind


def map_roots():
    """{map name: root} of every map of the levels in MAPS: each room and cave."""
    return {path.stem: tmx.read(path) for name in MAPS for path in tmx.level_maps(name)}


@functools.lru_cache(maxsize=None)
def level_of(map_name):
    """The level that lists a measured map (the name itself when none does: a map of a test)."""
    try:
        return tmx.level_name(tmx.room_file(map_name))
    except tmx.LayoutError:
        return map_name


def placements(errors, roots=None, flyers=True):
    """Yields (map, key, x, y, w, h) for every sprite; records unclassified types in `errors`. A flyer comes at places sampled
    over its route and dive ends: the areas the parallax gate keeps the foreground off (parallax_mock, rule B). With `flyers`
    false it is left out, for `run`, which measures it at every pixel instead (`flight_routes`)."""
    for name, root in (roots or map_roots()).items():
        for group in root.findall('objectgroup'):
            if group.get('name') not in SPRITE_GROUPS:
                continue
            offset_y = float(group.get('offsety', '0'))
            for obj in group.findall('object'):
                props = {p.get('name'): p.get('value') for p in obj.findall('properties/property')}
                if group.get('name') == 'SpawnPoints' and obj.get('type') in FLIGHT_TYPES and not flyers:
                    continue
                if group.get('name') == 'SpawnPoints' and obj.get('type') == 'FlyingBeetle':
                    for part in flying_beetle_parts(root, float(obj.get('x')), float(obj.get('y')) + offset_y, props, FLYING_STEP):
                        yield (name, *part)
                    continue
                if group.get('name') == 'SpawnPoints' and obj.get('type') == 'Boss' and flyers:  # no continue: he is a sprite too
                    for part in summoned_beetle_parts(root, float(obj.get('y')) + offset_y, FLYING_STEP):
                        yield (name, *part)
                if group.get('name') == 'SpawnPoints' and obj.get('type') == 'MosquitoSwarm':
                    yield from ((name, *part) for part in swarm_parts(float(obj.get('x')), float(obj.get('y')) + offset_y, props,
                                                                      SWARM_STEP))
                    continue
                if group.get('name') == 'SpawnPoints' and obj.get('type') == 'Wolf':
                    polyline = obj.find('polyline')
                    for part in wolf_parts(float(obj.get('x')), float(obj.get('y')) + offset_y, props,
                                           None if polyline is None else polyline.get('points', '')):
                        yield (name, *part)
                    continue
                if group.get('name') == 'SpawnPoints' and obj.get('type') in ('EmberFissure', 'LanceRoot'):
                    yield from ((name, *part) for part in fissure_parts(root, obj, float(obj.get('x')), float(obj.get('y')) + offset_y, obj.get('type')))
                    continue
                if group.get('name') == 'SpawnPoints' and obj.get('type') == 'LegHold':
                    lx, ly = float(obj.get('x')), float(obj.get('y')) + offset_y
                    yield from ((name, *part) for part in leghold_parts(lx, ly))
                    continue
                if group.get('name') == 'SpawnPoints' and obj.get('type') == 'Snare':
                    yield from ((name, *part) for part in snare_parts(float(obj.get('x')), float(obj.get('y')) + offset_y, props.get('bend', 'left')))
                    continue
                if group.get('name') == 'SpawnPoints' and obj.get('type') == 'BrambleChase':
                    yield from ((name, *part) for part in chase_parts(root, float(obj.get('x')), float(obj.get('y')) + offset_y, float(obj.get('width')), float(obj.get('height'))))
                    continue
                if group.get('name') == 'SpawnPoints' and obj.get('type') == 'HangingHive':
                    yield from ((name, *part) for part in hive_parts(root, float(obj.get('x')), float(obj.get('y')) + offset_y))
                    continue
                if group.get('name') == 'SpawnPoints' and obj.get('type') == 'Spider' and obj.find('polyline') is not None:
                    for key, left, top, w, h in spider_parts(root, float(obj.get('x')), float(obj.get('y')) + offset_y,
                                                             obj.find('polyline').get('points', '')):
                        yield name, key, left, top, w, h
                    continue
                if group.get('name') == 'SpawnPoints' and obj.get('type') == 'Hedgehog':
                    for key, left, top, w, h in hedgehog_parts(float(obj.get('x')), float(obj.get('y')) + offset_y,
                                                               float(obj.get('width', TILE)), float(obj.get('height', TILE)), props):
                        yield name, key, left, top, w, h
                    continue
                if group.get('name') == 'SpawnPoints' and obj.get('type') == 'Snail':
                    for key, left, top, w, h in snail_parts(root, float(obj.get('x')), float(obj.get('y')) + offset_y,
                                                            float(obj.get('width', TILE)), float(obj.get('height', TILE)), props):
                        yield name, key, left, top, w, h
                    continue
                if group.get('name') == 'SpawnPoints' and obj.get('type') == 'RollingTrunk':
                    for key, left, top, w, h in trunk_parts(float(obj.get('x')), float(obj.get('y')) + offset_y, float(props.get('trigger', 0))):
                        yield name, key, left, top, w, h
                    continue
                if group.get('name') == 'SpawnPoints' and obj.get('type') == 'Owl':
                    for key, left, top, w, h in owl_parts(float(obj.get('x')), float(obj.get('y')) + offset_y, props):
                        yield name, key, left, top, w, h
                    continue
                if group.get('name') == 'SpawnPoints' and obj.get('type') == 'DripStalactite':
                    for key, left, top, w, h in drip_parts(root, float(obj.get('x')), float(obj.get('y')) + offset_y):
                        yield name, key, left, top, w, h
                    continue
                if group.get('name') == 'SpawnPoints' and obj.get('type') == 'Magpie':
                    for key, left, top, w, h in magpie_parts(root, float(obj.get('x')), float(obj.get('y')) + offset_y, props):
                        yield name, key, left, top, w, h
                    continue
                if group.get('name') == 'SpawnPoints' and obj.get('type') == 'Deadfall':
                    for key, left, top, w, h in deadfall_parts(float(obj.get('x')), float(obj.get('y')) + offset_y,
                                                               props.get('swing') == 'right'):
                        yield name, key, left, top, w, h
                    continue
                key, kind = key_of(group.get('name'), obj, props)
                if key is None:
                    if kind not in NO_SPRITE and kind != 'Platform':
                        errors.append(f'{name}: object type {kind!r} is not classified in tools/check_contrast.py '
                                      f'(add it to SPRITES with its tier, or to NO_SPRITE saying why it draws nothing)')
                    continue
                if key not in SPRITES:
                    errors.append(f'{name}: sprite {key!r} is not classified in tools/check_contrast.py')
                    continue
                x, w = float(obj.get('x')), float(obj.get('width', TILE))
                if kind == 'Bramble':  # measure the clump where the game draws it, at the root end of the box
                    x, w = (x + w - BRAMBLE_CLUMP if key in MIRRORED else x), BRAMBLE_CLUMP
                yield (name, key, x, float(obj.get('y')) + offset_y, w, float(obj.get('height', TILE)))
                if kind == 'FallingStone' and props.get('ahead') == 'true':
                    yield from ((name, *part) for part in shard_part(root, x, float(obj.get('y')) + offset_y, w, float(obj.get('height', TILE)),
                                                                         'FallingStone:shards' if key == 'FallingStone:ahead' else 'FallingStone:chips'))


FLIGHT_TYPES = ('Bat', 'FlyingBeetle', 'MosquitoSwarm')  # placed monsters that move through the air; the Boss summons beetles too
# A flight result row is a result row (map, x, outline, body, camera) plus the y it was measured at and the object id of its route.
ROW_Y = 5
ROW_ROUTE = 6
Flight = namedtuple('Flight', 'x y outline body camera')  # one measured position of a flyer
FLIGHT_BAND = 32  # px: positions whose tops share a band are measured over one composited strip


def bat_parts(x, y, props):
    """(key, left, top, w, h) at every pixel of the bat's line, across or up and down (Bat.updateEnemy), both ends included."""
    _, _, (_, _, w, h), _, _, _ = SPRITES['Bat']
    vertical = props.get('isVertical') == 'true'
    at_start = y if vertical else x
    low, high = at_start - float(props.get('offNeg', 0)) * TILE, at_start + float(props.get('offPos', 0)) * TILE
    for step in _steps_every(low, high, FLIGHT_STEP):
        yield ('Bat', x, step, w, h) if vertical else ('Bat', step, y, w, h)


def both_ways(parts):
    """The flying beetle's parts facing right, as given, and facing left: mirrored about the middle of its body."""
    middle = java_number(FLYING_JAVA, 'BODY_X') + java_number(FLYING_JAVA, 'BODY_WIDTH') / 2
    for key, left, top, w, h in parts:
        yield key, left, top, w, h
        yield 'FlyingBeetle-left', left + 2 * middle - w, top, w, h


def flight_routes(roots):
    """(map, object id, [(key, left, top, w, h)]) of every flyer of the shipped maps: all the places it is drawn along its route."""
    for name, root in roots.items():
        for group in root.findall('objectgroup'):
            if group.get('name') != 'SpawnPoints':
                continue
            offset_y = float(group.get('offsety', '0'))
            for obj in group.findall('object'):
                kind = obj.get('type')
                if kind not in FLIGHT_TYPES and kind != 'Boss':
                    continue
                props = {p.get('name'): p.get('value') for p in obj.findall('properties/property')}
                x, y = float(obj.get('x')), float(obj.get('y')) + offset_y
                if kind == 'Bat':
                    parts = bat_parts(x, y, props)
                elif kind == 'MosquitoSwarm':
                    parts = swarm_parts(x, y, props)
                elif kind == 'FlyingBeetle':
                    parts = both_ways(flying_beetle_parts(root, x, y, props))
                else:
                    parts = both_ways(summoned_beetle_parts(root, y))
                yield name, obj.get('id'), list(parts)


def lightness_and_colour(image):
    """The (height, width, 3) OKLab array of an image, by the same scalar `oklab` the rest of the gate uses."""
    codes = colour_codes(colour_array(image, BACKGROUND_MODES))
    distinct, index = np.unique(codes.ravel(), return_inverse=True)
    return np.array([code_oklab(code) for code in distinct.tolist()], dtype=np.float64)[index].reshape(*codes.shape, RGB)


class FlightFrame:
    """One frame as arrays: its opaque pixels with their OKLab colour, and its edge pairs (pixel, transparent neighbour)."""

    def __init__(self, frame):
        pixels = colour_array(frame, SPRITE_MODES)
        solid = np.pad(pixels[..., ALPHA] >= ALPHA_MIN, MARGIN)
        rows, columns = np.nonzero(solid)
        codes = colour_codes(pixels)[rows - MARGIN, columns - MARGIN]
        self.width, self.height = frame.size
        self.lab = np.array([code_oklab(code) for code in codes.tolist()], dtype=np.float64).reshape(len(codes), RGB)
        self.rows, self.columns = rows - MARGIN, columns - MARGIN
        near_rows, near_columns = rows[:, None] + NEIGHBOUR_ROWS, columns[:, None] + NEIGHBOUR_COLUMNS
        pixel, side = np.nonzero(~solid[near_rows, near_columns])
        self.pixel = pixel  # the index of each pair's own pixel
        self.near_rows, self.near_columns = near_rows[pixel, side] - MARGIN, near_columns[pixel, side] - MARGIN

    def measure(self, ground, lefts, tops):
        """(outline, body) arrays of this frame drawn at every (lefts[i], tops[i]) of `ground`, an OKLab array that is NaN where
        the map has no pixel: such a pixel is left out, as `measure` leaves it out."""
        under = ground[tops[:, None] + self.rows, lefts[:, None] + self.columns]  # (position, pixel, lab)
        distance = np.sqrt(np.square(self.lab - under).sum(axis=-1))
        near = ground[tops[:, None] + self.near_rows, lefts[:, None] + self.near_columns, 0]
        step = np.abs(self.lab[self.pixel, 0] - near)
        step[np.isnan(under[:, self.pixel, 0])] = np.nan
        with np.errstate(invalid='ignore'):
            return (np.nansum(step, axis=1) / np.isfinite(step).sum(axis=1),
                    np.nansum(distance, axis=1) / np.isfinite(distance).sum(axis=1))


def flight_window(scene, cam, spots):
    """[(origin x, origin y, OKLab array)] of the strip behind `spots` (left, top, w, h) at steady camera `cam`, one per drift
    phase; NaN where the strip leaves the map."""
    lefts, tops, rights, bottoms = zip(*((x, y, x + w, y + h) for x, y, w, h in spots))
    box = (min(lefts) - MARGIN, min(tops) - MARGIN, max(rights) + MARGIN, max(bottoms) + MARGIN)
    left, top, right, bottom = box
    inside = scene.clamp(box)
    in_left, in_top, in_right, in_bottom = inside
    for image in scene.backgrounds(inside, cam):
        ground = np.full((bottom - top, right - left, RGB), np.nan)
        ground[in_top - top:in_bottom - top, in_left - left:in_right - left] = lightness_and_colour(image)
        yield left, top, ground


def flight_pictures(key):
    """[(FlightFrame, px it is drawn below its place)] of a flyer's frames. FlyingBeetle.drawnDrop lowers the clap of its notice,
    and the first wingbeat frame while it flies (it holds that frame in place when it notices)."""
    pictures = [FlightFrame(frame) for frame in frames(key)]
    drawn = [(picture, 0) for picture in pictures]
    if MIRRORED.get(key, key) == 'FlyingBeetle':
        clap, flap = (int(java_number(FLYING_JAVA, name)) for name in ('CLAP', 'FLY1'))
        drawn[clap] = (pictures[clap], int(java_number(FLYING_JAVA, 'CLAP_DROP')))
        drawn.append((pictures[flap], int(java_number(FLYING_JAVA, 'BOB_PX'))))
    return drawn


def measure_flight(scene, parts):
    """{key: [Flight]} for one flyer's route: every frame at every position over every steady camera at which that position is on
    screen and every drift phase, as measure_placement does for a thing that stands still. Only the rows that can decide anything
    are returned: the lowest and the highest outline and the highest body."""
    result = {}
    for key in dict.fromkeys(part[0] for part in parts):
        pictures = flight_pictures(key)
        width, height = pictures[0][0].width, pictures[0][0].height
        deepest = max(drop for _, drop in pictures)
        spots = list(dict.fromkeys((int(x), int(y), width, height + deepest) for k, x, y, _, _ in parts if k == key))
        groups = {}  # (camera, height band) -> the positions on screen there
        for spot in spots:
            x, y, w, _ = spot
            for cam in scene.cameras(x, y, w, SCENERY_CAMERA_STEP):
                groups.setdefault((cam, y // FLIGHT_BAND), []).append(spot)
        low, high, solid = None, None, None
        seen = set()
        for (cam, _), here in groups.items():
            lefts, tops, _, _ = (np.array(values) for values in zip(*here))
            for origin_x, origin_y, ground in flight_window(scene, cam, here):
                signature = (tuple(here), ground.tobytes())
                if signature in seen:
                    continue
                seen.add(signature)
                for picture, drop in pictures:
                    outline, body = picture.measure(ground, lefts - origin_x, tops - origin_y + drop)
                    valid = np.nonzero(np.isfinite(outline))[0]
                    if not valid.size:
                        continue
                    row = lambda i: Flight(here[i][0], here[i][1] + drop, outline[i].item(), body[i].item(), cam)
                    least, most, full = (valid[np.argmin(outline[valid])], valid[np.argmax(outline[valid])],
                                         valid[np.argmax(body[valid])])
                    if low is None or outline[least] < low.outline:
                        low = row(least)
                    if high is None or outline[most] > high.outline:
                        high = row(most)
                    if solid is None or body[full] > solid.body:
                        solid = row(full)
        if low is not None:
            result[key] = [low, high, solid]
    return result


def floor_camera_top(root, x, y):
    """Level.floorCameraTop for the room holding (x, y): a room taller than the view shows its bottom, hiding its top rows."""
    _, ry, _, rh = room_of(root, x, y)
    return ry + (rh - VIEW_HEIGHT) / 2 if rh <= VIEW_HEIGHT else ry + rh - VIEW_HEIGHT


ONE_SCREEN_SLACK = 16  # FallingTrapLayout.ONE_SCREEN_SLACK: a room this much taller than the view or less keeps one floor camera


def seen_top(root, x, y):
    """FallingTrapLayout.seenTop for the room holding (x, y): the highest row the hero can see. In a room of one screen it is the floor camera's top; in a
    taller cave (a tall cave, #981, D309) the camera follows him and every row can be seen, so it is the room's top; no room that is not a cave is tall."""
    _, ry, _, rh = room_of(root, x, y)
    return ry if tmx.is_cave(root) and rh > VIEW_HEIGHT + ONE_SCREEN_SLACK else floor_camera_top(root, x, y)


def lip_top(root, x, y):
    """Where FallingTrapLayout puts a stone's lip (#792): the stone's own y, lowered to the highest row the hero can see when it starts above it."""
    return max(y, seen_top(root, x, y))


def terrain_colours():
    """The OKLab colours of the ground: every `color` line of the terrain grid but its decor-tier keys (TERRAIN_DECOR_KEYS)."""
    colours = []
    for line in (ROOT / TERRAIN_GRID).read_text().splitlines():
        parts = line.split()
        if len(parts) >= COLOR_LINE and parts[0] == 'color' and parts[COLOR_KEY] not in TERRAIN_DECOR_KEYS:
            colours.append(oklab(tuple(int(parts[COLOR_HEX][i:i + HEX_PAIR], HEX_BASE) for i in range(0, HEX_RGB, HEX_PAIR))))
    return colours


def soil_distance(sprite, ground):
    """Mean, over the opaque pixels of `sprite`, of the OKLab distance to the nearest colour of `ground`."""
    pixels = np.asarray(sprite.convert('RGBA'))
    opaque = colour_codes(pixels)[pixels[..., ALPHA] >= ALPHA_MIN]
    distances = per_distinct(opaque, lambda code: min(math.dist(code_oklab(code), g) for g in ground)).tolist()
    return sum(distances) / len(distances)


def check_trunk_soil(ground=None):
    """(errors, {key: distance}) for every trunk kind (D130): a tree's bark stays TRUNK_SOIL_MIN from the ground's colours."""
    ground = terrain_colours() if ground is None else ground
    errors, distances = [], {}
    for kind in decor_trunk_kinds():
        key = f'Decor:{kind}'
        if key not in SPRITES:
            errors.append(f'{key}: a trunk kind (Decor.behindTiles) with no SPRITES row')
            continue
        distances[key] = min(soil_distance(frame, ground) for frame in frames(key))
        if distances[key] < TRUNK_SOIL_MIN:
            errors.append(f'{key} (decor trunk): {distances[key]:.3f} from the terrain colours < {TRUNK_SOIL_MIN}: it reads as ground')
    return errors, distances


def at(row):
    """Where a result row was measured: map, x, and the steady camera x when scenery moved behind it."""
    camera = row[ROW_CAMERA] if len(row) > ROW_CAMERA and row[ROW_CAMERA] is not None else None
    y = f' y {row[ROW_Y]:.0f}' if len(row) > ROW_Y else ''
    route = f' (the route of object {row[ROW_ROUTE]})' if len(row) > ROW_ROUTE else ''
    return f'{row[0]} x {row[1]:.0f}' + y + (f' camera {camera}' if camera is not None else '') + route


def check_sprite(key, results):
    """Errors for one sprite key from its measured (map, x, outline, body) results."""
    tier = SPRITES[key][0]
    worst_high = max(results, key=lambda r: r[2])
    errors = []
    if tier == 'active':
        worst = {}  # every failing flyer route is named, everything else once
        for row in results:
            if (key, level_of(row[0])) in OUTLINE_EXEMPT:
                continue
            route = (row[0], row[ROW_ROUTE]) if len(row) > ROW_ROUTE else None
            if row[ROW_OUTLINE] < ACTIVE_OUTLINE_MIN and (route not in worst or row[ROW_OUTLINE] < worst[route][ROW_OUTLINE]):
                worst[route] = row
        errors.extend(f'{key} (active): outline {row[ROW_OUTLINE]:.3f} < {ACTIVE_OUTLINE_MIN} at {at(row)}' for row in worst.values())
    if tier == 'decor':
        if worst_high[2] > DECOR_OUTLINE_MAX:
            errors.append(f'{key} (decor): outline {worst_high[ROW_OUTLINE]:.3f} > {DECOR_OUTLINE_MAX} at {at(worst_high)}')
        bodies = [r[3] for r in results]
        if max(bodies) > DECOR_BODY_MAX or min(bodies) < DECOR_BODY_MIN:
            errors.append(f'{key} (decor): body {min(bodies):.3f}..{max(bodies):.3f} outside {DECOR_BODY_MIN}..{DECOR_BODY_MAX}')
        for n, frame in enumerate(frames(key)):
            chroma = chroma_p90(frame)
            if chroma > DECOR_CHROMA_MAX:
                errors.append(f'{key} (decor) frame {n}: chroma {chroma:.3f} > {DECOR_CHROMA_MAX}')
    return errors


def edge_pairs(sprite, light, lx, ly, alpha):
    """(sprite L, dx, dy, added RGB) for every outline pair of `sprite`; the light's top-left sits at (lx, ly) in sprite space."""
    pairs = []
    for j in range(sprite.height):
        for i in range(sprite.width):
            if not is_opaque(sprite, i, j):
                continue
            lightness = oklab(sprite.getpixel((i, j)))[0]
            for u, v in NEIGHBOURS:
                if is_opaque(sprite, i + u, j + v):
                    continue
                gx, gy = i + u - lx, j + v - ly
                added = (0, 0, 0)
                if light and 0 <= gx < light.width and 0 <= gy < light.height and light.getpixel((gx, gy))[ALPHA]:
                    added = tuple(int(c * alpha) for c in light.getpixel((gx, gy))[:RGB])
                pairs.append((lightness, i + u, j + v, added))
    return pairs


def swept_outline(pairs, background, step_x, y_from, y_to, step_y, size, xs=None):
    """Worst mean outline of the pairs over a grid of positions in `background` (x from `xs`, else every step_x): (outline, x, y)."""
    pixels, worst = colour_array(background, BACKGROUND_MODES), (1.0, 0, 0)
    ys = range(y_from, min(y_to, background.height - size), step_y)
    if not ys:
        return worst
    lightness = np.array([pair[0] for pair in pairs], dtype=np.float64)
    dx, dy = (np.array([pair[n] for pair in pairs], dtype=np.int64) for n in (PAIR_DX, PAIR_DY))
    added = np.array([pair[PAIR_ADDED] for pair in pairs], dtype=np.int64).reshape(len(pairs), RGB)
    rows = np.array(ys)[:, None] + dy  # (position, pair)
    for x in (range(0, background.width - size, step_x) if xs is None else xs):
        lit = np.minimum(CHANNEL_MAX, pixels[rows, x + dx, :RGB] + added)  # a negative index wraps, past the end raises
        under = per_distinct(colour_codes(lit).ravel(), lambda code: code_oklab(code)[0]).reshape(rows.shape)
        steps = np.zeros((len(ys), len(pairs) + 1))  # a zero first: each position's total is added up pair by pair
        steps[:, 1:] = np.abs(lightness - under)
        for y, total in zip(ys, np.cumsum(steps, axis=1)[:, -1].tolist()):  # cumsum adds in order; np.sum would not
            outline = total / len(pairs)
            if outline < worst[0]:
                worst = (outline, x, y)
    return worst


def fairy_cases():
    """(name, sprite, light, light x, light y, alpha) for every fairy body frame and both glints. Her body is lit by her own light at its
    DIM bound (her ink contour needs it); a glint sits on the light of a 16 px target at its BRIGHT bound (light behind a pale glint hurts)."""
    body = Image.open(ROOT / 'assets/images/objects/fairy-body.png').convert('RGBA')
    glint = Image.open(ROOT / 'assets/images/objects/fairy-glint.png').convert('RGBA')
    self_look, target_look = java_look('FAIRY_SELF'), java_look('FAIRY_TARGET')
    light = glow_layer(self_look, FAIRY_SELF_RADIUS, FAIRY_SELF_RADIUS, 'dim')
    offset = (FAIRY_FRAME - light.width) // 2
    cases = [(f'Fairy frame {n}', body.crop((n * FAIRY_FRAME, 0, (n + 1) * FAIRY_FRAME, FAIRY_FRAME)), light, offset, offset, 1.0)
             for n in range(FAIRY_BODY_FRAMES)]
    pad = int(FAIRY_GLOW_PAD)
    radius = FAIRY_TARGET / 2 + pad
    target_glow = glow_layer(target_look, radius, radius, 'bright')
    # The top-left glint: centred on the target's corner grown by GLINT_GROW; the light's centre is the target's centre.
    gx = gy = round(-FAIRY_GLINT_GROW - FAIRY_GLINT_SIZE / 2) + FAIRY_TARGET // 2
    for n, name in enumerate(('big', 'small')):
        sprite = glint.crop((n * FAIRY_GLINT_SIZE, 0, (n + 1) * FAIRY_GLINT_SIZE, FAIRY_GLINT_SIZE))
        cases.append((f'Fairy glint {name}', sprite, target_glow, -gx - (target_glow.width // 2 - FAIRY_TARGET // 2), -gy - (target_glow.height // 2 - FAIRY_TARGET // 2), 1.0))
    return cases


def fairy_start(root, step):
    """The first sweep x of a map. The grid is the backdrop's, not the map's: the room starts `backdropx` into it."""
    return -tmx.backdrop_x(root) % step


def swept_scene(pairs, scene, step_x, y_from, y_to, step_y, size):
    """swept_outline over a Scene: at every sweep x, every steady camera at which x is on screen (SWEEP_CAMERA_STEP apart) and
    every drift phase; the strip of background around x is composited as the game draws it. (outline, x, y, camera)."""
    worst = (1.0, 0, 0, None)
    for x in range(fairy_start(scene.root, step_x), scene.size[0] - size, step_x):
        key = (x, size)
        if key not in scene.strips:
            box = (x - 1, 0, x + size + 1, scene.size[1])
            scene.strips[key] = [(cam, ox, image) for cam, ox, _, image in scene.windows(box, x, y_from, size, SWEEP_CAMERA_STEP)]
        for cam, origin, image in scene.strips[key]:
            outline, _, y = swept_outline(pairs, image, step_x, y_from, y_to, step_y, size, xs=(x - origin,))
            if outline < worst[0]:
                worst = (outline, x, y, cam)
    return worst


SWEEP_FIELDS = 3  # (outline, x, y) of a sweep; a Scene sweep adds its camera


def fairy_sweep(pairs, sprite, background):
    """The worst (outline, x, y) of one fairy case over one map's Scene, or one flat image."""
    step_x, y_from, y_to, step_y = FAIRY_SWEEP
    if isinstance(background, Scene):
        return swept_scene(pairs, background, step_x, y_from, y_to, step_y, sprite.width)[:SWEEP_FIELDS]
    return swept_outline(pairs, background, step_x, y_from, y_to, step_y, sprite.width)


def check_fairy(images, pmap=None):
    """Errors for the fairy and her glints (active tier), and the worst outline of each case for the report. `images` maps a map
    name to a Scene (the game's composite) or to one flat image. With `pmap` (see `workers`) every (case, map) sweep runs through it
    over the worker state's scenes (`_fairy_task`); the worst is then picked in the serial order, so the result is the same."""
    errors, report = [], {}
    cases = fairy_cases()
    names = list(images)
    if pmap is None:
        sweeps = []
        for _, sprite, light, lx, ly, alpha in cases:
            pairs = edge_pairs(sprite, light, lx, ly, alpha)
            sweeps.append([fairy_sweep(pairs, sprite, images[n]) for n in names])
    else:
        per_map = pmap(_fairy_task, names)   # one task per map, all cases: the strips it composites are shared, then freed
        sweeps = [[found[i] for found in per_map] for i in range(len(cases))]
    for (name, *_), case_sweeps in zip(cases, sweeps):
        worst = (1.0, None, 0, 0)
        for map_name, (outline, x, y) in zip(names, case_sweeps):
            if outline < worst[0]:
                worst = (outline, map_name, x, y)
        outline, place, x, y = worst
        report[name] = outline
        if outline < ACTIVE_OUTLINE_MIN:
            errors.append(f'{name} (active): outline {outline:.3f} < {ACTIVE_OUTLINE_MIN} at {place} x {x} y {y}')
    return errors, report


BOSS_HUD_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/ui/BossHud.java'
BOSS_HUD_FRAME = 'assets/images/ui/boss/frame.png'
BOSS_HUD_NAME = 'BossHud:frame'


def check_boss_hud(scenes, roots):
    """Errors for the boss health bar's frame (#543, active tier) and its worst outline for the report. The bar is drawn at a fixed
    screen place (x centred, y BossHud.TOP) over the boss room, so the frame is measured over the background the game draws there at
    every steady camera x of that room and at the room's highest and lowest camera y; the segments' own contrast is the test of
    tools/test_boss_hud_sprites.py (a lit gem against a dark socket inside the frame's well)."""
    name = next((n for n, root in roots.items() if any(o.get('type') == 'Boss' for o in root.iter('object'))), None)
    if name is None:
        return [f'{BOSS_HUD_NAME}: no map places a Boss, so the frame was never measured'], {}
    root, scene = roots[name], scenes[name]
    boss = next(o for o in root.iter('object') if o.get('type') == 'Boss')
    room_x, room_y, room_w, room_h = room_of(root, float(boss.get('x')), float(boss.get('y')))
    frame = Image.open(ROOT / BOSS_HUD_FRAME).convert('RGBA')
    hud_x, hud_y = (VIEW_WIDTH - frame.width) // 2, int(float(re.search(r'\bTOP\s*=\s*([0-9.]+)', (ROOT / BOSS_HUD_JAVA).read_text(encoding='utf-8')).group(1)))
    worst = (1.0, None, None)
    for cam in scene.cameras(room_x + 1, room_y + 1, 1, SCENERY_CAMERA_STEP):
        left = (0 if cam is None else cam) + hud_x
        for top in sorted({int(room_y), int(room_y + max(room_h - VIEW_HEIGHT, 0))}):
            box = scene.clamp((left - 1, top + hud_y - 1, left + frame.width + 1, top + hud_y + frame.height + 1))
            for image in scene.backgrounds(box, cam):
                outline, _ = measure(frame, image, left - box[0], top + hud_y - box[1])
                if outline is not None and outline < worst[0]:
                    worst = (outline, cam, top)
    outline, cam, top = worst
    if cam is None and outline == 1.0:
        return [f'{BOSS_HUD_NAME}: the frame was never measured'], {}
    errors = [f'{BOSS_HUD_NAME} (active): outline {outline:.3f} < {ACTIVE_OUTLINE_MIN} in {name} at camera x {cam} y {top}'] \
        if outline < ACTIVE_OUTLINE_MIN else []
    return errors, {BOSS_HUD_NAME: outline}


SHADOW_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/entity/objects/GroundShadow.java'
SHADOW_SHEET = 'objects/trap-shadow.png'
SHADOW_STONE = 'Shadow:stone'
SHADOW_ROWS = {'FallingStone': SHADOW_STONE, 'FallingStone:bough': SHADOW_STONE, 'FallingStone:bough-right': SHADOW_STONE, 'FallingStone:roof-bough': SHADOW_STONE, 'FallingStone:ahead': SHADOW_STONE, 'Magpie:cone': 'Shadow:cone', 'DripStalactite:drop': 'Shadow:drop'}
SHADOW_ROCK = 'Shadow:rock'
SHADOW_FRAME = (24, 8)
SHADOW_LAST = 2  # the full-grown frame
SHADOW_ROCK_STEP = 8   # px between the measured places of the boss's rocks


def shadow_spots(root, name):
    """{(row, centre x, floor y, left end, right end, first frame)} of every ground shadow the map can show, cut to its floor as the game cuts it: under
    each falling stone (FallingTrapLayout; one whose centre hangs past the floor's edge is whole and full-grown from the start), at each measured landing of a cone and a drop (AimedThrow.fitShadow; the spot stands LIP_INSET px onto its
    floor) and along the boss's floor (BossArena)."""
    boxes, half = landings(root), SHADOW_FRAME[0] / 2
    spots = set()

    def add(row, left, right, floor, inset=0.0):
        centre = (left + right) / 2
        ends = [(max(bx, centre - half), min(bx + bw, centre + half)) for bx, by, bw, _ in boxes if by == floor and bx < centre + half and bx + bw > centre - half]
        if not ends:
            return
        walls = [(bx, bx + bw) for bx, by, bw, bh in boxes if by < floor <= by + bh]
        start = max([min(a for a, _ in ends), *(b for _, b in walls if b <= left)])
        end = min([max(b for _, b in ends), *(a for a, _ in walls if a >= right)])
        if row == SHADOW_STONE and not start < centre < end:
            spots.add((row, centre, floor, centre - half, centre + half, SHADOW_LAST))
        elif min(centre - start, end - centre) >= inset:   # a cone or a drop is never aimed nearer to an edge
            spots.add((row, centre, floor, start, end, 0))

    for _, key, x, y, w, h in placements([], {name: root}):
        row = SHADOW_ROWS.get(key)
        if key.startswith('FallingStone') and row:
            floors = [by for bx, by, bw, _ in boxes if bx < x + w and bx + bw > x and by >= y + h]
            add(row, x, x + w, min(floors))
        elif row:
            add(row, x + w / 2, x + w / 2, y + h, java_number(AIMED_JAVA, 'LIP_INSET'))
    for boss, offset_y in ((o, float(g.get('offsety', '0'))) for g in root.findall('objectgroup') for o in g.findall('object') if o.get('type') == 'Boss'):
        _, _, (_, _, rock, _), *_ = SPRITES['FallingStone']
        floor = float(boss.get('y')) + offset_y + BOSS_FEET_BELOW_MARKER
        room_x, _, room_w, _ = room_of(root, float(boss.get('x')), float(boss.get('y')))
        walls = [(bx, bx + bw) for bx, by, bw, bh in boxes if by < floor <= by + bh]
        left = max([room_x, *(b for _, b in walls if b < float(boss.get('x')))])
        right = min([room_x + room_w, *(a for a, _ in walls if a > float(boss.get('x')))])
        for at in _steps_every(left, right - rock, SHADOW_ROCK_STEP):
            add(SHADOW_ROCK, at, at + rock, floor)
    return spots


def with_platforms(scene, root):
    """The map's play layer with its one-way platforms on it, tiled over their width as StaticPlatform.render draws them."""
    image = scene.play.copy()
    for group in root.findall('objectgroup'):
        for obj in group.findall('object') if group.get('name') == 'Collisions' else ():
            key, kind = key_of('Collisions', obj, {p.get('name'): p.get('value') for p in obj.findall('properties/property')})
            if kind != 'Platform':
                continue
            frame, left = frames(key)[0], int(float(obj.get('x')))
            for step in range(int(float(obj.get('width')) // frame.width)):
                image.alpha_composite(frame, (left + step * frame.width, int(float(obj.get('y')))))
    return image


def measure_shadows(scene, root, name, sheet, alpha):
    """[(row, map, x, body)] of every frame of the ground shadow at every spot, as GroundShadow draws it: its top row on the floor line, `alpha`
    of it over the ground, cut at the ends of its floor."""
    spots = shadow_spots(root, name)
    if not spots:
        return []
    ground = Image.new('RGBA', scene.size, scene.flat)
    ground.alpha_composite(with_platforms(scene, root))
    width, height = SHADOW_FRAME
    rows = []
    for row, centre, floor, start, end, first_frame in sorted(spots):
        left, first, last = int(centre - width / 2), math.floor(start), math.ceil(end)
        for index in range(first_frame, sheet.width // width):
            cell = sheet.crop((index * width + first - left, 0, index * width + last - left, height))
            under = ground.crop((first, int(floor), last, int(floor) + height))
            drawn = Image.blend(under, Image.composite(cell, under, cell.getchannel('A')), alpha)
            drawn.putalpha(cell.getchannel('A'))
            body = measure(drawn, under, 0, 0)[1]
            rows.append((row, name, centre, 0.0 if body is None else body))   # a frame of which nothing is drawn is not seen at all
    return rows


def check_ground_shadows(scenes, roots, sheet=None):
    """(errors, {row: [(map, x, 0, body, None)]}): D323, every ground shadow differs from the floor it lies on by SHADOW_BODY_MIN or more."""
    sheet = sheet or Image.open(ROOT / 'assets/images' / SHADOW_SHEET).convert('RGBA')
    alpha, results = java_float(SHADOW_JAVA, 'ALPHA'), {}
    for name, root in roots.items():
        for row, where, x, body in measure_shadows(scenes[name], root, name, sheet, alpha):
            results.setdefault(row, []).append((where, x, 0.0, body, None))
    errors = [f'{row}: no spot was measured' for row in sorted({*SHADOW_ROWS.values(), SHADOW_ROCK} - set(results))]
    for name, root in roots.items():   # a stone left out is a gap, not a pass
        placed = sum(o.get('type') == 'FallingStone' for o in root.iter('object'))
        found = len({x for where, x, *_ in results.get(SHADOW_STONE, ()) if where == name})
        if found != placed:
            errors.append(f'{SHADOW_STONE}: {name} places {placed} falling stones and {found} shadows were measured')
    for row, rows in results.items():
        where, x, _, body, _ = min(rows, key=lambda r: r[ROW_BODY])
        if body < SHADOW_BODY_MIN:
            errors.append(f'{row} (ground shadow): {body:.3f} from its floor < {SHADOW_BODY_MIN} in {where} x {x:g}')
    return errors, results


def tile_report(roots):
    """Report only (#831): mean outline and body of the tile scenery against each map's background colour. The categories are tile
    ids of the props in the play sheet (TILESET), so only the maps that draw that sheet are reported; the others are returned in `skipped`
    with the sheet they draw."""
    sums = {name: [[], []] for name in TILE_SCENERY}
    skipped = {}
    for name, root in roots.items():
        sheet, columns = play_tileset(root)
        if sheet != (ROOT / TILESET).resolve():
            skipped[name] = sheet.name
            continue
        layer, gids, width = tile_layer(root, name)
        background = composite(Image.new('RGBA', layer.size), map_background(root, name))
        for index, gid in enumerate(gids):
            category = next((c for c, ((r0, r1), (c0, c1)) in TILE_SCENERY.items()
                             if gid and r0 <= (gid - 1) // columns <= r1 and c0 <= (gid - 1) % columns <= c1), None)
            if category is None:
                continue
            x, y = (index % width) * TILE, (index // width) * TILE
            if y + TILE > VIEW_HEIGHT:
                continue
            tile = layer.crop((x - 1, y - 1, x + TILE + 1, y + TILE + 1))
            pad = background.crop((x - 1, y - 1, x + TILE + 1, y + TILE + 1))
            outline, body = measure(tile, pad, 0, 0)
            if outline is not None:
                sums[category][0].append(outline)
            if body is not None:
                sums[category][1].append(body)
    return {c: (sum(o) / len(o), sum(b) / len(b)) for c, (o, b) in sums.items() if o}, skipped


# D101, D108: monster bodies have no map placement of their own. A body lies only where its monster can be killed, dropped
# straight down to the first floor under it (velocity.x = 0 in Beetle/Spider/Snail.fall; one that falls out of the room is
# gone), so each body is measured at those spots, derived from the monster's placements in the shipped maps (a new placement
# is covered with no edit here):
# - flying beetle (#330, D145): every position.x of its line, widened by FlyingBeetle.COMMIT_REACH (a kill in a dive), on
#   the floor under it;
# - beetle, snail and hedgehog: every position.x of the authored range, on the range's floor (the load checks keep the whole range on
#   floor without gaps; the beetle's notice hop and the body's flip hop land on the same floor);
# - wolf (#331, D115): every position.x of its range, widened by Wolf.LUNGE_REACH while authored floor stays under the whole body at
#   its floor line and no solid is in the body's way (the body of a wolf killed in its lunge slides on to the line's end, over
#   floor only and never into a wall);
# - spider: every position.x of each floor leg, widened by Spider.POUNCE_REACH while authored floor stays under the whole
#   body at that floor line and no solid is in the body's way (#497: the leap never leaves that floor and a solid stops it,
#   #594); every wall pose and every thread pose, set on the open side as Spider.setDefeated does and dropped to the floor below;
# - magpie (#949, D221): its perch's position.x, on the first floor under its body column (it never moves; the load check keeps
#   a free column to a floor 120 to 200 px under its feet);
# - bat (#478): every position of its line (across, or up and down), dropped to the surface below; none over a pit but on a
#   running platform that passes under it (#960);
# - red and yellow mob (#478): every position.x it can walk to, from its authored place and over its range (it runs until its
#   middle is at the hero's, who is inside the range), up to a solid in its way, dropped from its floor line.
# Floor tops elsewhere (other rooms, ledges no monster of that kind reaches) carry nothing for this gate: no body can lie there.
BODY_SWEEP = ('Beetle:body', 'FlyingBeetle:body', 'Spider:body', 'Snail:body', 'Hedgehog:body', 'Magpie:body', 'Wolf:body', 'Bat:body', 'RedMob:body',
              'YellowMob:body')
BODY_STEP = 8  # px between measured body positions along a range or a route
LANDING_TYPES = (None, 'Wall', 'Platform')  # every collision box a falling body settles on (not quicksand)
SPIDER_POUNCE_REACH = java_number(SPIDER_JAVA, 'POUNCE_REACH')
SPIDER_FLOOR_PROBE = java_number(SPIDER_JAVA, 'FLOOR_PROBE')
SPIDER_REACH_STEP = java_number(SPIDER_JAVA, 'REACH_STEP')  # the leap's reach is tested in these steps
SPIDER_BODY_HEIGHT = java_number(SPIDER_JAVA, 'BODY_HEIGHT')
SPIDER_WALL_BODY_X = java_number(SPIDER_JAVA, 'WALL_BODY_X')  # the turned body in the wall frame
SPIDER_WALL_BODY_WIDTH = java_number(SPIDER_JAVA, 'WALL_BODY_WIDTH')
HALF = 0.5
SPIDER_START_LIP = 1  # a thread's lip: the route's second vertex, or its last but one (spider_route)
SPIDER_END_LIP = -2
SPIDER_BODY_FLOOR = java_number(SPIDER_JAVA, 'BODY_Y') + java_number(SPIDER_JAVA, 'BODY_HEIGHT')


def landings(root):
    """The collision boxes a falling body settles on, in world px."""
    out = []
    for group in root.findall('objectgroup'):
        if group.get('name') != 'Collisions':
            continue
        offset_y = float(group.get('offsety', '0'))
        for obj in group.findall('object'):
            if obj.get('type') in LANDING_TYPES:
                out.append((float(obj.get('x')), float(obj.get('y')) + offset_y, float(obj.get('width', TILE)),
                            float(obj.get('height', TILE))))
    return out


DYNAMIC_TYPES = ('FallingPlatform', 'Escalator', 'Deadfall', 'QuickSand')  # solids that move, fall or swallow: landings() is static


def dynamic_blocks(root):
    """(type, x, y, width, height) of every object whose collision changes in play, in world px (any object group)."""
    out = []
    for group in root.findall('objectgroup'):
        offset_y = float(group.get('offsety', '0'))
        out += [(o.get('type'), float(o.get('x')), float(o.get('y')) + offset_y, float(o.get('width', TILE)), float(o.get('height', TILE)))
                for o in group.findall('object') if o.get('type') in DYNAMIC_TYPES]
    return out


ESCALATOR_UNIT = java_number('core/src/main/java/com/jlogicsoftware/kimeria/entity/objects/Escalator.java', 'TILE_SIZE')  # px per offNeg / offPos


def platform_travel(root):
    """(left, right, top) of every level running platform (a horizontal Escalator): the whole stretch it passes, in world px. A
    body that nothing static catches can lie on it (CollideBody.checkVerticalCollisions reads the escalators)."""
    out = []
    for group in root.findall('objectgroup'):
        offset_y = float(group.get('offsety', '0'))
        for obj in group.findall('object'):
            props = {p.get('name'): p.get('value') for p in obj.findall('properties/property')}
            if obj.get('type') != 'Escalator' or props.get('isVertical') == 'true':
                continue
            x = float(obj.get('x'))
            out.append((x - float(props.get('offNeg', 0)) * ESCALATOR_UNIT,
                        x + float(obj.get('width', TILE)) + float(props.get('offPos', 0)) * ESCALATOR_UNIT,
                        float(obj.get('y')) + offset_y))
    return out


def check_static_column(blocks, name, kind, left, right, top, line):
    """A body spot is derived from static Collisions only: fail when a dynamic block sits in the column it falls through (top to
    `line`, unbounded below when nothing catches it) or at its floor line."""
    for block, x, y, w, h in blocks:
        if x < right and left < x + w and y + h > top - 1 and (line is None or y <= line + 1):
            raise SystemExit(f'check_contrast: {name}: a {kind} body at x {left:g} (column {left:g}..{right:g}, y {top:g} to '
                             f'{"open" if line is None else format(line, "g")}) crosses a {block} at ({x:g}, {y:g}); '
                             'body_spots reads static Collisions only, so model the block before the gate can vouch for this spot')


def drop(boxes, body_left, body_right, bottom):
    """The floor line a body with this horizontal extent settles on, falling from `bottom`; None when nothing catches it."""
    tops = [y for x, y, w, _ in boxes if x < body_right and body_left < x + w and y >= bottom - 1]
    return min(tops) if tops else None


def floor_under(boxes, left, right, line):
    """True when authored floor at `line` lies under every SPIDER_FLOOR_PROBE px of left..right (Spider.floorAt)."""
    column = left
    while column <= right + SPIDER_FLOOR_PROBE - 1:
        probe = min(column, right - 1)
        if not any(x <= probe < x + w and abs(y - line) < 1 for x, y, w, _ in boxes):
            return False
        column += SPIDER_FLOOR_PROBE
    return True


def solid_in_way(solids, left, right, line, height):
    """Spider.solidAt and Wolf.solidAt: a solid box overlaps the body spanning left..right, `height` px up from its floor
    `line`, raised a pixel off it."""
    return any(x < right and left < x + w and y < line - 1 and line - height < y + h for x, y, w, h in solids)


def _steps(lo, hi):
    lefts = list(range(int(lo), int(hi) + 1, BODY_STEP))
    if not lefts or lefts[-1] != int(hi):
        lefts.append(int(hi))
    return lefts


def spider_body_spots(root, boxes, x, y, props, polyline, blocks=(), name='map'):
    """(position.x, floor line) of every place a spider's body can lie."""
    if polyline is None:  # a range spider: one floor leg
        legs = [{'kind': 'floor', 'lo': x - float(props.get('offNeg', 0)) * TILE, 'hi': x + float(props.get('offPos', 0)) * TILE,
                 'line': y + SPIDER_BODY_FLOOR}]  # Spider.Route.floor: the line under the authored body
        threads = []
    else:
        route = spider_route(root, x, y, polyline)
        legs, threads = route['legs'], route['threads']
        points = [x + float(pair.split(',')[0]) for pair in polyline.split()]
        lips = (points[SPIDER_START_LIP], points[SPIDER_END_LIP])
    spots = set()
    for leg in legs:
        if leg['kind'] == 'floor':
            line = leg['line']
            # RoomGround.spiderFloorAt counts active falling platforms, escalators and deadfalls as floor; the widening reads static
            # floor only, so fail when such a block continues the floor anywhere in the pounce band.
            band = [b for b in blocks if b[0] != 'QuickSand']
            check_static_column(band, name, 'Spider', leg['lo'] - SPIDER_POUNCE_REACH,
                                leg['hi'] + SPIDER_POUNCE_REACH + SPIDER_BODY_X + SPIDER_BODY_WIDTH, line, line)
            solids = spider_solids(root)

            def fits(left):
                body = left + SPIDER_BODY_X, left + SPIDER_BODY_X + SPIDER_BODY_WIDTH
                return floor_under(boxes, *body, line) and not solid_in_way(solids, *body, line, SPIDER_BODY_HEIGHT)
            lo, hi = leg['lo'], leg['hi']
            while lo - SPIDER_REACH_STEP >= leg['lo'] - SPIDER_POUNCE_REACH and fits(lo - SPIDER_REACH_STEP):
                lo -= SPIDER_REACH_STEP
            while hi + SPIDER_REACH_STEP <= leg['hi'] + SPIDER_POUNCE_REACH and fits(hi + SPIDER_REACH_STEP):
                hi += SPIDER_REACH_STEP
            spots.update((left, line) for left in _steps(lo, hi))
            continue
        ww, _ = SPIDER_WALL
        right = leg['solid_right']
        cell_x = leg['line'] - ww if right else leg['line']
        centre = cell_x + (SPIDER_WALL_BODY_X + SPIDER_WALL_BODY_WIDTH * HALF if right else ww - SPIDER_WALL_BODY_X - SPIDER_WALL_BODY_WIDTH * HALF)
        left = centre - SPIDER_BODY_X - SPIDER_BODY_WIDTH * HALF
        left = min(left, leg['line'] - SPIDER_BODY_X - SPIDER_BODY_WIDTH) if right else max(left, leg['line'] - SPIDER_BODY_X)
        for cell_top in _steps(leg['lo'], leg['hi']):
            spots.add((left, cell_top))
    for thread in threads:
        centre = thread['thread_x'] - SPIDER_HANG_THREAD_X + SPIDER_HANG_BODY_X + SPIDER_HANG_BODY_WIDTH * HALF
        left = centre - SPIDER_BODY_X - SPIDER_BODY_WIDTH * HALF
        # Spider.setDefeated: the body is kept off the ledge, on the open side of its lip (the route's first or last vertex but one).
        lip = lips[thread['side']]
        left = max(left, lip - SPIDER_BODY_X) if thread['thread_x'] > lip else min(left, lip - SPIDER_BODY_X - SPIDER_BODY_WIDTH)
        for top in _steps(thread['anchor_y'], thread['end_y']):
            spots.add((left, top))
    out = set()
    for left, top in spots:
        line = drop(boxes, left + SPIDER_BODY_X, left + SPIDER_BODY_X + SPIDER_BODY_WIDTH, top)
        check_static_column(blocks, name, 'Spider', left + SPIDER_BODY_X, left + SPIDER_BODY_X + SPIDER_BODY_WIDTH, top, line)
        if line is not None:
            out.add((left, line))
    return out


WOLF_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/entity/enemy/Wolf.java'
WOLF_BODY_X = java_number(WOLF_JAVA, 'BODY_X')
WOLF_BODY_WIDTH = java_number(WOLF_JAVA, 'BODY_WIDTH')
WOLF_BODY_HEIGHT = java_number(WOLF_JAVA, 'BODY_HEIGHT')
WOLF_FRAME_HEIGHT = java_number(WOLF_JAVA, 'FRAME_HEIGHT')  # the floor line is the frame's bottom: Wolf.problem's y + FRAME_HEIGHT
WOLF_LUNGE_REACH = java_number(WOLF_JAVA, 'LUNGE_REACH')
WOLF_REACH_STEP = java_number(WOLF_JAVA, 'REACH_STEP')


WOLF_FRAME_WIDTH = java_number(WOLF_JAVA, 'FRAME_WIDTH')
WOLF_LEAP_LIFT = java_number(WOLF_JAVA, 'LEAP_LIFT')
WOLF_POUNCE_HIGH = java_number(WOLF_JAVA, 'POUNCE_HIGH')
WOLF_STEP = 16                  # px between measured positions
WOLF_LEAP_SAMPLES = 4           # pieces a leap's arc is measured in
WOLF_ROUTE_LEG_POINTS = 2
WOLF_PARABOLA = 4               # Wolf.PARABOLA: the leap's arc peaks at LEAP_LIFT


def wolf_legs(x, y, props, polyline):
    """[(lowest position.x, highest, floor line)] of a wolf authored at (x, y): its range, or the floor legs of its polyline
    route, from the left, as Wolf.Route builds them (D158)."""
    if polyline is None:
        return [(x - float(props.get('offNeg', 0)) * TILE, x + float(props.get('offPos', 0)) * TILE, y + WOLF_FRAME_HEIGHT)]
    points = [(x + float(a), y + float(b)) for a, b in (pair.split(',') for pair in polyline.split())]
    if points[1][0] < points[0][0]:
        points.reverse()
    return [(ax - WOLF_BODY_X, bx - WOLF_BODY_X - WOLF_BODY_WIDTH, ay)
            for (ax, ay), (bx, _) in zip(points[::WOLF_ROUTE_LEG_POINTS], points[1::WOLF_ROUTE_LEG_POINTS])]


def wolf_parts(x, y, props, polyline):
    """(key, left, top, w, h) for every place a live wolf is drawn: every frame along each leg on its floor; its leap frame as high
    as its jump bite flies from a leg, which it keeps while it falls (D158, D165); and its leap frame along the arc between two legs."""
    legs = wolf_legs(x, y, props, polyline)
    jaw_rise = WOLF_POUNCE_HIGH - WOLF_FRAME_HEIGHT / 2   # the body's rise when the jaws reach the pounce box's top
    for lo, hi, line in legs:
        for left in _steps_every(lo, hi, WOLF_STEP):
            top = line - WOLF_FRAME_HEIGHT
            yield 'Wolf', left, top, WOLF_FRAME_WIDTH, WOLF_FRAME_HEIGHT
            for up in (jaw_rise / 2, jaw_rise):
                yield 'Wolf:leap', left, top - up, WOLF_FRAME_WIDTH, WOLF_FRAME_HEIGHT
    for (_, low_x, low_line), (high_x, _, high_line) in zip(legs, legs[1:]):
        for from_x, from_line, to_x, to_line in ((low_x, low_line, high_x, high_line), (high_x, high_line, low_x, low_line)):
            for i in range(1, WOLF_LEAP_SAMPLES):
                s = i / WOLF_LEAP_SAMPLES
                # Wolf.leap: up a step it rises before it travels, off one it travels before it drops
                along = s * s if to_line < from_line else 1 - (1 - s) * (1 - s) if to_line > from_line else s
                top = from_line + (to_line - from_line) * s - WOLF_FRAME_HEIGHT - WOLF_LEAP_LIFT * WOLF_PARABOLA * s * (1 - s)
                yield 'Wolf:leap', from_x + (to_x - from_x) * along, top, WOLF_FRAME_WIDTH, WOLF_FRAME_HEIGHT


def wolf_body_spots(boxes, solids, x, y, props, blocks=(), name='map', polyline=None):
    """(position.x, floor line) of every place a wolf's body can lie: its range or each leg of its route, widened by the
    lunge's reach over floor and up to the first solid."""
    spots = set()
    for low, high, line in wolf_legs(x, y, props, polyline):
        band = [b for b in blocks if b[0] != 'QuickSand']
        check_static_column(band, name, 'Wolf', low - WOLF_LUNGE_REACH, high + WOLF_LUNGE_REACH + WOLF_BODY_X + WOLF_BODY_WIDTH, line, line)

        def fits(left, line=line):
            body = left + WOLF_BODY_X, left + WOLF_BODY_X + WOLF_BODY_WIDTH
            return floor_under(boxes, *body, line) and not solid_in_way(solids, *body, line, WOLF_BODY_HEIGHT)
        lo, hi = low, high
        while lo - WOLF_REACH_STEP >= low - WOLF_LUNGE_REACH and fits(lo - WOLF_REACH_STEP):
            lo -= WOLF_REACH_STEP
        while hi + WOLF_REACH_STEP <= high + WOLF_LUNGE_REACH and fits(hi + WOLF_REACH_STEP):
            hi += WOLF_REACH_STEP
        spots.update((left, line) for left in _steps(lo, hi))
    return spots


def flying_beetle_body_spots(boxes, x, y, props, blocks=(), name='map'):
    """(position.x, floor line) of every place a flying beetle's body can lie: dropped from its flight route, or from a dive
    that reaches its commit reach past either end; none over a pit."""
    reach = java_number(FLYING_JAVA, 'COMMIT_REACH')
    low, high = x - float(props.get('offNeg', 0)) * TILE, x + float(props.get('offPos', 0)) * TILE
    body_x, width = java_number(FLYING_JAVA, 'BODY_X'), java_number(FLYING_JAVA, 'BODY_WIDTH')
    flat = y + java_number(FLYING_JAVA, 'BODY_Y') + java_number(FLYING_JAVA, 'BODY_HEIGHT')
    route = flying_route(boxes, x, y, props)
    spots = set()
    for left in _steps(low - reach, high + reach):
        bottom = route(min(max(left, low), high))
        line = drop(boxes, left + body_x, left + body_x + width, bottom)
        check_static_column(blocks, name, 'FlyingBeetle', left + body_x, left + body_x + width, y + bottom - flat, line)
        if line is not None:
            spots.add((left, line))
    return spots


BAT_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/entity/enemy/Bat.java'
BAT_FRAME = java_number(BAT_JAVA, 'FRAME_SIZE')
BAT_FLOOR_IN_FRAME = java_number(BAT_JAVA, 'BODY_Y') + java_number(BAT_JAVA, 'BODY_HEIGHT')  # the lying body's floor line


WALKING_MOB_JAVA = 'core/src/main/java/com/jlogicsoftware/kimeria/entity/enemy/WalkingMob.java'
HITBOX = r'\bhitbox = Hitbox\.rect\((\d+), (\d+), (\d+), (\d+)\)'


def hitbox_of(kind):
    """(x, y, width, height) of a monster's live body box, read from its Java source."""
    if kind in ('RedMob', 'YellowMob'):  # one body for both mobs, by its named numbers
        return tuple(int(java_number(WALKING_MOB_JAVA, name)) for name in ('BODY_X', 'BODY_Y', 'BODY_WIDTH', 'BODY_HEIGHT'))
    text = (ROOT / f'core/src/main/java/com/jlogicsoftware/kimeria/entity/enemy/{kind}.java').read_text(encoding='utf-8')
    return tuple(int(v) for v in re.search(HITBOX, text).groups())


def bat_body_spots(boxes, x, y, props, blocks=(), name='map', solids=(), platforms=()):
    """(position.x, frame bottom) of every place a bat's body can lie: dropped from every point of its line, across or up and
    down; none over a pit, except on a running platform that passes under it (`platforms`, platform_travel). The body rests on
    row BAT_FLOOR_IN_FRAME - 1, so the frame's bottom is below its floor line."""
    low, high = -float(props.get('offNeg', 0)) * TILE, float(props.get('offPos', 0)) * TILE
    vertical = props.get('isVertical') == 'true'
    lefts = [int(x)] if vertical else _steps(x + low, x + high)
    tops = _steps(y + low, y + high) if vertical else [y]
    spots = set()
    body_top = hitbox_of('Bat')[1]
    for left in lefts:
        for top in tops:
            feet = top + BAT_FLOOR_IN_FRAME
            # A box the bat overlaps as it dies sets the body on its top; a solid only when its top is the nearer face, else the
            # body leaves underneath and falls on (CollideBody.checkVerticalCollisions, leaveSolid, #600).
            overlapped = [by for bx, by, bw, bh in boxes if bx < left + BAT_FRAME and left < bx + bw and by < feet and by + bh > top + body_top
                          and ((bx, by, bw, bh) not in solids or feet - by <= by + bh - (top + body_top))]
            line = min(overlapped) if overlapped else drop(boxes, left, left + BAT_FRAME, feet)
            if line is None:  # over a pit: the platform that passes there is the only thing that can catch it
                line = min((at for x0, x1, at in platforms if x0 < left + BAT_FRAME and left < x1 and at >= feet - 1), default=None)
                crossed = [(kind, bx, by, bw, bh) for kind, bx, by, bw, bh in blocks if not (kind == 'Escalator' and by == line)]
            else:
                crossed = blocks
            check_static_column(crossed, name, 'Bat', left, left + BAT_FRAME, top, line)
            if line is not None:
                spots.add((left, line + BAT_FRAME - BAT_FLOOR_IN_FRAME))
    return spots


def mob_body_spots(root, boxes, kind, x, y, props, blocks=(), name='map'):
    """(position.x, floor line) of every place a red or yellow mob's body can lie: it runs until its middle is at the hero's,
    who is inside the authored range, up to a solid in its way, and falls from its floor line."""
    body_x, body_y, width, height = hitbox_of(kind)
    middle = body_x + width * HALF
    low, high = x - float(props.get('offNeg', 0)) * TILE - middle, x + float(props.get('offPos', 0)) * TILE - middle
    low, high = min(low, x), max(high, x)
    walls, feet = spider_solids(root), y + body_y + height

    def blocked(left):
        return solid_in_way(walls, left + body_x, left + body_x + width, feet, height)

    lo, hi = x, x
    while lo > low and not blocked(max(low, lo - BODY_STEP)):
        lo = max(low, lo - BODY_STEP)
    while hi < high and not blocked(min(high, hi + BODY_STEP)):
        hi = min(high, hi + BODY_STEP)
    spots = set()
    for left in _steps(lo, hi):
        line = drop(boxes, left + body_x, left + body_x + width, feet)
        check_static_column(blocks, name, kind, left + body_x, left + body_x + width, y + body_y, line)
        if line is not None:
            spots.add((left, line))
    return spots


def placed_body_placements(roots):
    """(BODY_SWEEP key, map, object index) of every monster placed in `roots`: each must yield a measured body, but a bat that falls out
    of the map (see `bodiless_bats`)."""
    placed = {(obj.get('type') + ':body', name, index) for name, root in roots.items() for group in root.findall('objectgroup')
              if group.get('name') == 'SpawnPoints' for index, obj in enumerate(group.findall('object')) if obj.get('type') + ':body' in BODY_SWEEP}
    return placed - bodiless_bats(roots)


def bodiless_bats(roots):
    """(key, map, index) of every bat whose body has no place to lie in any column it can die in: each lies over an open pit with no solid,
    running platform or rotten log under it, and the map kills under its floor (#960, the tumble cave's bats over its gaps). Its body falls out of
    the room and is never at rest on the screen, so there is nothing to measure; it carries no pixels, which is what separates it from a
    body the gate has merely not found a place for (a bat over a floor it cannot read still fails)."""
    placed = {(key, name, index) for key, name, index, _, _ in body_spot_placements(roots)}
    out = set()
    for name, root in roots.items():
        for group in root.findall('objectgroup'):
            if group.get('name') == 'SpawnPoints':
                out |= {('Bat:body', name, index) for index, obj in enumerate(group.findall('object'))
                        if obj.get('type') == 'Bat' and ('Bat:body', name, index) not in placed}
    return out


def body_spots(roots):
    """(key, map, position.x, floor line) of every place a monster body can lie in the shipped maps (see above)."""
    for key, name, _, left, line in body_spot_placements(roots):
        yield key, name, left, line


def body_spot_placements(roots):
    """(key, map, object index, position.x, floor line): body_spots with the placement each spot belongs to."""
    for name, root in roots.items():
        boxes, blocks = landings(root), dynamic_blocks(root)
        for group in root.findall('objectgroup'):
            if group.get('name') != 'SpawnPoints':
                continue
            offset_y = float(group.get('offsety', '0'))
            for index, obj in enumerate(group.findall('object')):
                kind = obj.get('type')
                if kind + ':body' not in BODY_SWEEP:
                    continue
                props = {p.get('name'): p.get('value') for p in obj.findall('properties/property')}
                x, y = float(obj.get('x')), float(obj.get('y')) + offset_y
                h = float(obj.get('height', TILE))
                if kind == 'Spider':
                    polyline = obj.find('polyline')
                    spots = spider_body_spots(root, boxes, x, y, props, None if polyline is None else polyline.get('points', ''), blocks, name)
                elif kind == 'Wolf':
                    polyline = obj.find('polyline')
                    spots = wolf_body_spots(boxes, spider_solids(root), x, y, props, blocks, name,
                                            None if polyline is None else polyline.get('points', ''))
                elif kind == 'FlyingBeetle':
                    spots = flying_beetle_body_spots(boxes, x, y, props, blocks, name)
                elif kind == 'Magpie':
                    left_edge = x + java_number(MAGPIE_JAVA, 'BODY_X')
                    feet = y + java_number(MAGPIE_JAVA, 'FRAME_HEIGHT')
                    line = drop(boxes, left_edge, left_edge + java_number(MAGPIE_JAVA, 'BODY_WIDTH'), feet)
                    spots = set() if line is None else {(x, line)}
                    if line is not None:
                        check_static_column(blocks, name, kind, left_edge, left_edge + java_number(MAGPIE_JAVA, 'BODY_WIDTH'), feet, line)
                elif kind == 'Bat':
                    spots = bat_body_spots(boxes, x, y, props, blocks, name, spider_solids(root), platform_travel(root))
                elif kind in ('RedMob', 'YellowMob'):
                    spots = mob_body_spots(root, boxes, kind, x, y, props, blocks, name)
                else:
                    low, high = x - float(props.get('offNeg', 0)) * TILE, x + float(props.get('offPos', 0)) * TILE
                    spots = {(left, y + h) for left in _steps(low, high)}
                    for left, line in spots:
                        check_static_column(blocks, name, kind, left, left + float(obj.get('width', TILE)), line, line)
                for left, line in sorted(spots):
                    yield kind + ':body', name, index, left, line


def body_rows(scene, key, name, index, left, line):
    """[(key, map, x, outline, body, camera, placement)] of one body spot: every frame over every steady camera at which it is on screen."""
    rows = []
    for frame in frames(key):
        left_px, at_top = int(left), int(line) - frame.height
        box = (left_px - 1, at_top - 1, left_px + frame.width + 1, at_top + frame.height + 1)
        for cam, ox, oy, image in scene.windows(box, left_px, line, frame.width, SWEEP_CAMERA_STEP):
            outline, body = measure(frame, image, left_px - ox, at_top - oy)
            if outline is not None:
                rows.append((key, name, left_px, outline, body, cam, index))
    return rows


def body_sweep(roots, scenes, pmap=None):
    """(key, map, x, outline, body, camera, placement) for every monster body at every spot of body_spots, over every steady
    camera (SWEEP_CAMERA_STEP apart) at which it is on screen. With `pmap` (see `workers`) the spots are measured through it, in order."""
    spots = list(body_spot_placements(roots))
    if pmap is None:
        for key, name, index, left, line in spots:
            yield from body_rows(scenes[name], key, name, index, left, line)
    else:
        for rows in pmap(_body_task, spots):
            yield from rows


def sprite_spots(key, x, y, w, h, root):
    """[(frame, left, top)] of every frame of `key` for the placement (x, y, w, h), where the game draws it."""
    anchor = SPRITES[key][SPRITE_ANCHOR]
    spots = []
    for frame in frames(key):
        left = int(x + w / 2 - frame.width / 2)
        top = int(y) if anchor == 'top' else int(lip_top(root, x, y)) if anchor == 'view' else int(y + h - frame.height)
        spots.append((frame, left, top - TOP_LIFT.get(key, 0)))
    return spots


def measure_placement(scene, root, key, x, y, w, h, halos):
    """[(outline, body, camera)] of every frame, glow level and halo state of one placement over every background the game draws
    behind it (every steady camera at which it is on screen, every drift phase)."""
    spots, glows = sprite_spots(key, x, y, w, h, root), SPRITES[key][SPRITE_GLOWS]
    collectable = key.startswith('Collectable:')
    rects = [(left, top, left + frame.width, top + frame.height) for frame, left, top in spots]
    reach = halos['bright'].width // 2 + HALO_MARGIN
    cx, cy = int(x + w / 2), int(y + h / 2)
    if collectable:   # the halo's box at rest and at the bob's top, as the game draws it behind the bobbing item
        rects += [(cx - reach, cy - lift - reach, cx + reach, cy - lift + reach) for lift in (0, BOB_HEIGHT)]
    lefts, tops, rights, bottoms = zip(*rects)
    box = (min(lefts) - 1, min(tops) - 1, max(rights) + 1, max(bottoms) + 1)
    rows = []
    for cam, ox, oy, window in scene.windows(box, x, y, w):
        for frame, left, top in spots:
            for glow in glows:
                if not collectable:
                    rows.append((*measure(frame, window, left - ox, top - oy, glow), cam))
                    continue
                for lift, level in ((lift, level) for lift in (0, BOB_HEIGHT) for level in GLOW_LEVELS):
                    area = (max(0, cx - reach), max(0, cy - lift - reach), min(scene.size[0], cx + reach), min(scene.size[1], cy - lift + reach))
                    area_left, area_top, area_right, area_bottom = area
                    local = window.crop((area_left - ox, area_top - oy, area_right - ox, area_bottom - oy))   # never past the map
                    if key not in NO_HALO:
                        local = with_halo(local, halos[level], cx - area_left, cy - lift - area_top, 1.0)
                    rows.append((*measure(frame, local, left - area_left, top - lift - area_top, glow), cam))
    return rows


FLOOR_LAYER = 'floor-decor'   # D177: the mushrooms and sticks on the floors, a scenery tile layer, held to the decor tier
FLOOR_TSX = 'parallax/forest-floor.tsx'
FLOOR_SHEET = 'assets/images/parallax/forest-floor.png'
FLOOR_PREFIX = 'Floor:'
# The tilesets a floor-decor layer takes its pieces from: each world's floor, and the wolf dens' burrow, whose floor is bones (#995): (tsx, sheet, tileset key)
FLOOR_SETS = ((FLOOR_TSX, FLOOR_SHEET, 'forest/floor'), ('parallax/forest-den.tsx', 'assets/images/parallax/forest-den.png', 'forest/den'),
              ('parallax/swamp-floor.tsx', 'assets/images/parallax/swamp-floor.png', 'swamp/floor'),
              *((f'parallax/forest-den-{den}.tsx', f'assets/images/parallax/forest-den-{den}.png', f'forest/den-{den}') for den in ('teeth', 'midges')))


def floor_name(key, piece):
    """What the gate calls a piece of the tileset `key`: the Swamp's floor has the Forest's piece names in its own colours."""
    return piece if key.startswith('forest/') else f'{key}:{piece}'


def floor_placements(root):
    """{(piece, x, y)} of every piece of the map's floor-decor layer (`floor_name`), in world px (any one of its tiles places it)."""
    layer = next((e for e in root.findall('layer') if e.get('name') == FLOOR_LAYER), None)
    if layer is None:
        return set()
    gids = [int(v) for v in layer.find('data').text.replace('\n', '').split(',') if v.strip()]
    named = {Path(e.get('source', '')).name: e for e in root.findall('tileset')}   # a room map names it `../parallax/...`
    sets = [(named[Path(tsx).name], key) for tsx, _, key in FLOOR_SETS if Path(tsx).name in named]
    if not sets:
        if any(gids):
            raise ValueError(f'the map has a {FLOOR_LAYER} layer with tiles but no tileset {FLOOR_TSX}: its pieces cannot be placed')
        return set()
    columns, width = sprites.SHEET_COLUMNS, int(layer.get('width'))
    placed = set()
    for tileset, key in sets:
        spots, count = sprites.layout(key)
        first = int(tileset.get('firstgid'))
        cells = {row * columns + column: (piece, column - left, row - top) for piece, (left, top, wide, high) in spots.items()
                 for column in range(left, left + wide) for row in range(top, top + high)}
        for index, gid in enumerate(gids):
            if gid and first <= gid < first + count:
                piece, dx, dy = cells[gid - first]
                placed.add((floor_name(key, piece), (index % width - dx) * TILE, (index // width - dy) * TILE))
    return placed


def floor_measures(scene, root, images):
    """Yields (piece, x, y, outline, body, cam) of one map's floor decor, over what the game draws behind each piece (its own layer left out)."""
    under = copy.copy(scene)
    under.layers = [layer for layer in under.layers if layer.name != FLOOR_LAYER]
    for piece, x, y in sorted(floor_placements(root)):
        image = images[piece]
        box = (x - 1, y - 1, x + image.width + 1, y + image.height + 1)
        for cam, ox, oy, window in under.windows(box, x, y, image.width):
            yield (piece, x, y, *measure(image, window, x - ox, y - oy), cam)


def floor_rows(scene, root, images):
    """{key: [(map, x, outline, body, cam)]} of one map's floor decor."""
    results = {}
    for piece, x, _, outline, body, cam in floor_measures(scene, root, images):
        results.setdefault(FLOOR_PREFIX + piece.removesuffix('-m'), []).append((scene.name, x, outline, body, cam))
    return results


def floor_out_of_tier(name, root):
    """{(piece, x, y)} of the map's floor decor that `check_floor` refuses where it stands: what tools/parallax_game.py lays elsewhere."""
    return {(piece.split(':')[-1], x, y) for piece, x, y, outline, body, _ in floor_measures(Scene(name, root), root, floor_images())
            if outline > DECOR_OUTLINE_MAX or not DECOR_BODY_MIN <= body <= DECOR_BODY_MAX}


def floor_images():
    images = {}
    for _, path, key in FLOOR_SETS:
        sheet = Image.open(ROOT / path).convert('RGBA')
        images.update({floor_name(key, piece): sheet.crop((x * TILE, y * TILE, (x + w) * TILE, (y + h) * TILE)) for piece, (x, y, w, h) in sprites.layout(key)[0].items()})
    return images


def check_floor(scenes, roots, pmap=None):
    """Errors and {key: results} of the floor decor: every placed piece over what the game draws behind it (its own layer left
    out), at every steady camera, inside the decor tier. A piece and its mirrored twin share a key. With `pmap` (see `workers`) each
    map is measured through it (`_floor_task`), merged in map order."""
    images = floor_images()
    names = list(roots)
    per_map = [floor_rows(scenes[n], roots[n], images) for n in names] if pmap is None else pmap(_floor_task, names)
    results = {}
    for rows in per_map:
        for key, found in rows.items():
            results.setdefault(key, []).extend(found)
    errors = []
    for key, rows in sorted(results.items()):
        high = max(rows, key=lambda r: r[ROW_OUTLINE])
        if high[ROW_OUTLINE] > DECOR_OUTLINE_MAX:
            errors.append(f'{key} (decor): outline {high[ROW_OUTLINE]:.3f} > {DECOR_OUTLINE_MAX} at {at(high)}')
        low, top = min(r[ROW_BODY] for r in rows), max(r[ROW_BODY] for r in rows)
        if low < DECOR_BODY_MIN or top > DECOR_BODY_MAX:
            errors.append(f'{key} (decor): body {low:.3f}..{top:.3f} outside {DECOR_BODY_MIN}..{DECOR_BODY_MAX}')
        chroma = chroma_p90(images[key.removeprefix(FLOOR_PREFIX)])
        if chroma > DECOR_CHROMA_MAX:
            errors.append(f'{key} (decor): chroma {chroma:.3f} > {DECOR_CHROMA_MAX}')
    return errors, results


# Parallel run. The placements, flight routes, body spots, fairy sweeps and floor maps are independent, so `run` hands them to
# worker processes. Every worker builds the same state once (`_init_worker`: maps, scenes, halos); results come back in the order
# the items were given (`Executor.map`), so the messages, the report and the exit code are the serial run's, byte for byte.
JOBS_ENV = 'CONTRAST_JOBS'
CHUNKS_PER_JOB = 16  # placement chunks per worker: small enough to balance uneven placements, big enough to keep the pickling cheap
_STATE = {}


def resolve_jobs(jobs=None):
    """Worker count: `jobs`, else the environment variable CONTRAST_JOBS, else every core. 1 runs everything in this process."""
    value = jobs if jobs is not None else os.environ.get(JOBS_ENV) or os.cpu_count() or 1
    try:
        count = int(value)
    except ValueError:
        raise SystemExit(f'{JOBS_ENV}/--jobs must be a whole number, got {value!r}') from None
    if count < 1:
        raise SystemExit(f'{JOBS_ENV}/--jobs must be at least 1, got {count}')
    return count


def _build_state():
    roots = map_roots()
    return {'roots': roots, 'scenes': {name: Scene(name, root) for name, root in roots.items()},
            'halos': {level: glow_layer(java_look('PICKUP'), GLOW_RADIUS, GLOW_RADIUS, level) for level in GLOW_LEVELS}}


def _init_worker():
    _STATE.clear()
    _STATE.update(_build_state())


@contextlib.contextmanager
def workers(jobs, initializer=None):
    """Yields `pmap(func, items, chunksize=1)`: a list of func(item) in item order. jobs 1 runs it here; more, in that many processes
    (default start method: fork on Linux, spawn on macOS), `initializer` run once in each. A worker's exception is raised here.
    Module values patched in the parent reach forked workers but not spawned ones: patch worker-side values only with jobs=1."""
    if jobs <= 1:
        yield lambda func, items, chunksize=1: [func(item) for item in items]
        return
    with concurrent.futures.ProcessPoolExecutor(max_workers=jobs, initializer=initializer) as pool:
        yield lambda func, items, chunksize=1: list(pool.map(func, items, chunksize=chunksize))


def _placement_task(item):
    name, key, x, y, w, h = item
    return [(name, x, outline, body, cam) for outline, body, cam in
            measure_placement(_STATE['scenes'][name], _STATE['roots'][name], key, x, y, w, h, _STATE['halos'])]


def _flight_task(item):
    name, parts = item
    return measure_flight(_STATE['scenes'][name], parts)


def _body_task(spot):
    key, name, index, left, line = spot
    return body_rows(_STATE['scenes'][name], key, name, index, left, line)


def _fairy_task(name):
    scene = _STATE['scenes'][name]
    found = [fairy_sweep(edge_pairs(sprite, light, lx, ly, alpha), sprite, scene) for _, sprite, light, lx, ly, alpha in fairy_cases()]
    scene.strips.clear()   # a worker keeps one scene's strips at a time, not those of every map it has swept
    return found


def _floor_task(name):
    return floor_rows(_STATE['scenes'][name], _STATE['roots'][name], floor_images())


def run(jobs=None):
    jobs = resolve_jobs(jobs)
    errors = []
    _STATE.clear()
    _STATE.update(_build_state())   # this process always holds it; the workers build their own copies
    roots, scenes, halos = _STATE['roots'], _STATE['scenes'], _STATE['halos']
    results = {}
    with workers(jobs, _init_worker) as pmap:
        items = list(placements(errors, roots, flyers=False))
        for item, rows in zip(items, pmap(_placement_task, items, max(1, len(items) // (jobs * CHUNKS_PER_JOB)))):
            results.setdefault(item[1], []).extend(rows)
        routes = [(name, route, parts) for name, route, parts in flight_routes(roots)]
        for (name, route, _), found in zip(routes, pmap(_flight_task, [(name, parts) for name, _, parts in routes])):
            for key, rows in found.items():
                results.setdefault(key, []).extend((name, x, outline, body, cam, y, route) for x, y, outline, body, cam in rows)
        measured = set()
        for key, name, x, outline, body, cam, index in body_sweep(roots, scenes, pmap):
            results.setdefault(key, []).append((name, x, outline, body, cam))
            measured.add((key, name, index))
        for key in SPRITES:
            if key in results:
                errors.extend(check_sprite(key, results[key]))
        for key, name, index in sorted(placed_body_placements(roots) - measured):  # a placed monster never measured is a gap, not a pass
            errors.append(f'{key}: no body was measured for the monster placed in {name} (object {index}; no spot, or never on screen)')
        fairy_errors, fairy = check_fairy(scenes, pmap)
        errors.extend(fairy_errors)
        hud_errors, hud = check_boss_hud(scenes, roots)
        errors.extend(hud_errors)
        for name, outline in hud.items():
            results[name] = [('boss room', 0, outline, 0.0, None)]
        for name, outline in fairy.items():
            results[name] = [('sweep', 0, outline, 0.0, None)]
        trunk_errors, _ = check_trunk_soil()
        errors.extend(trunk_errors)
        shadow_errors, shadows = check_ground_shadows(scenes, roots)
        errors.extend(shadow_errors)
        results.update(shadows)
        floor_errors, floor = check_floor(scenes, roots, pmap)
        errors.extend(floor_errors)
    results.update(floor)
    return results, errors, tile_report(roots)


def main(argv=None):
    args = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    args.add_argument('--jobs', '-j', type=int, help=f'worker processes (default: ${JOBS_ENV}, else every core; 1 = in this process)')
    results, errors, (tiles, skipped) = run(args.parse_args(argv).jobs)
    print(f'{"sprite":24} {"tier":7} {"outline min":>11} {"outline max":>11} {"body max":>8}')
    for key, rows in results.items():
        tier = 'decor' if key.startswith(FLOOR_PREFIX) else 'shadow' if key.startswith('Shadow:') else SPRITES[key][0] if key in SPRITES else 'active'  # the fairy rows (#338) are active
        print(f'{key:24} {tier:7} {min(r[ROW_OUTLINE] for r in rows):11.3f} {max(r[ROW_OUTLINE] for r in rows):11.3f} '
              f'{(min if tier == 'shadow' else max)(r[ROW_BODY] for r in rows):8.3f}')   # a ground shadow's rule is a minimum
    for key, distance in check_trunk_soil()[1].items():
        print(f'{key:24} trunk   from the terrain colours {distance:.3f} (min {TRUNK_SOIL_MIN})')
    print('tile scenery, report only (#831, background tier ceiling = decor ceiling):')
    for category, (outline, body) in tiles.items():
        print(f'  {category:16} outline {outline:.3f} body {body:.3f}')
    for name, sheet in skipped.items():
        print(f'  {name}: skipped, it draws {sheet}, not the sheet the categories index')
    if errors:
        print('Contrast tiers (D76) failed:\n  ' + '\n  '.join(errors))
        return 1
    print('Contrast tiers (D76) passed.')
    return 0


if __name__ == '__main__':
    sys.exit(main())
