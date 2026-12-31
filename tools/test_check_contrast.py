#!/usr/bin/env python3
"""Behavioural checks for the contrast tiers gate (tools/check_contrast.py, D76)."""
import contextlib
import json
import os
import math
import unittest
import xml.etree.ElementTree as ET
from unittest import mock
import numpy as np
from PIL import Image
import check_contrast as gate

MAP_ROWS = 23
ROOM_HEIGHT = MAP_ROWS * gate.TILE
BARE_COLUMNS = 40  # a fixture as wide as the view
ROOM_COLUMNS = 60  # a fixture room 320 px wider than the view
FURTHER_ON = 320  # its last camera
FAR_LAYER_FACTOR = 0.5
VIEW_MIDDLE_Y = 100  # a row the far layer fills
FOREST_BLUE = (74, 146, 184, 255)  # the forest maps' background (D92), #4a92b8
NIGHT_HEX = '#2c3f66'  # the night colour approved for #430's last part
NIGHT = (0x2c, 0x3f, 0x66)
NIGHT_GLOW_MIN = 0.80  # FungusTrap.GLOW_MIN since D92 (#430); 0.55 before
AT = 10  # where the test squares are drawn on the 40 px background
LAYER = 4  # a 4 px test tile layer with one ink pixel
INK_AT = (1, 1)
INK_BOX = INK_AT + (INK_AT[0] + 1, INK_AT[1] + 1)
INK = (0x0b, 0x08, 0x14, 255)
MUTED = (0x67, 0x7d, 0x62, 255)  # the recoloured bush body
NEAR_BLACK_GROUND = (4, 5, 9, 255)  # the Forest ground's depth (OKLab L about 0.03 to 0.12 in the game's composite)
DARK_DECOR = (30, 34, 44, 255)  # a dim slate body and its darker edge: quiet over that ground (D108)
DARK_DECOR_EDGE = (22, 26, 34, 255)
FAINT_DECOR = (8, 9, 14, 255)  # almost the ground itself: under the body floor
# Halo fixtures (#345): a 4 px test halo with a lit 2 px centre, drawn at the centre of the 40 px background.
HALO_TEST_SIZE = 4
HALO_LIT_BOX = (1, 1, 3, 3)
HALO_GREY = (100, 100, 100, 255)
HALO_CENTRE = 20
HALO_TEST_ALPHA = 0.5
HALO_ADDED = 50  # 100 * 0.5 added to each channel
LIT_PIXEL = (19, 19)
UNLIT_PIXEL = (18, 18)
FOREST_LIT = tuple(min(255, c + HALO_ADDED) for c in FOREST_BLUE[:gate.RGB]) + FOREST_BLUE[3:]
OUTLINE = 2  # index of the outline in a gate.run() result row
SPRITE_TIER = 0  # the columns of a gate.SPRITES row used below: tier
SPRITE_FRAME_COUNT = 3  # and the frames to check
BRUSH_FRAMES = 4  # idle, brush1, brush2, settle
FLOWER_PLACEMENTS = {  # kind -> {(room, x in the room)} of every flower of the shipped maps (#833 the clump, #840 the three single flowers, #1183 the rest)
    'flowers': {('forest-0-platform', 672.0), ('forest-0-wall', 628.0), ('forest-1-tree', 464.0), ('forest-fork', 1632.0), ('forest-gate', 120.0), ('forest-watch', 328.0), ('forest-watch', 452.0), ('forest-watch', 568.0)},
    'flower-one': {('forest-0-platform', 540.0), ('forest-0-platform', 756.0), ('forest-1-bramble', 112.0), ('forest-1-guard', 324.0), ('forest-1-tree', 420.0), ('forest-1-tree', 544.0), ('forest-fissure', 180.0), ('forest-roots', 580.0), ('forest-watch', 384.0)},
    'flower-tall': {('forest-0-ladder', 656.0), ('forest-0-wall', 720.0), ('forest-1-escalators', 380.0), ('forest-1-tree', 356.0), ('forest-burrow', 1000.0), ('forest-midges', 88.0), ('forest-watch', 628.0)},
    'flower-two': {('forest-0-platform', 608.0), ('forest-0-wall', 536.0), ('forest-1-bramble', 180.0), ('forest-watch', 508.0)},
}
SOIL_BROWN = (0x22, 0x18, 0x0f, 255)  # terrain.grid key 2, the soil body
OLD_BARK = (0x25, 0x1a, 0x10, 255)  # the trunk's bark key m before D130: the soil's own brown
RED_BARK = (0x2e, 0x18, 0x13, 255)  # the bark key m since D130
PROP_CONTOUR = (0x2d, 0x26, 0x21)  # terrain.grid key A, the props' bark contour: decor tier (D120), not ground
WHITE_RIM = (250, 250, 250, 255)
WARM_HALO = (110, 100, 72, 255)
BIG_HALO_SIZE = 16
RIM_AT = 16
BRIGHTEST = 0.9
POOL_BOUNDS = (1.0, 2.0)  # SoftGlowFx.POOL_DIM and POOL_BRIGHT
# The fairy (#338, D82, D124): FairyGuide's SELF_RADIUS, GLOW_PAD and BODY_FRAMES, typed here independently of the Java; an ink edge on a
# dark ground is nearly invisible until her light lifts it.
FAIRY_SELF_RADIUS = 4.0
FAIRY_GLOW_PAD = 6.0
FAIRY_BODY_FRAMES = 14


def first_map(level):
    """The root of the map that holds a shipped level's first room, in whichever layout the level is."""
    return gate.tmx.read(gate.tmx.level_maps(level)[0])


def map_with_the_boss():
    """(name, root) of the shipped map the boss stands in."""
    return next((name, root) for name, root in gate.map_roots().items() if any(o.get('type') == 'Boss' for o in root.iter('object')))


def in_room(roots, name, x):
    """A place of a shipped map as (room, x from the room's left edge)."""
    room = next(o for o in roots[name].iter('object') if o.get('type') in gate.tmx.ROOM_KINDS
                and float(o.get('x')) <= x < float(o.get('x')) + float(o.get('width')))
    return room.get('name'), x - float(room.get('x'))


PLACED_MAP, PLACED_KEY = 'forest-0', 'Collectable:Coin'  # a stubbed placement of an active key
PLACED_SIZE = 16.0  # px, the stubbed placement's box
BODY_OBJECT_INDEX = 7  # the object id of the placed beetle in the stubbed run
FAIRY_MAP = 'forest-1'  # the layered map where her ink contour needs her light
FAIRY_GLINTS = 2  # big and small, each a row of the fairy report
INK_ON_DARK_MAX = 0.1
LIGHT_LIFT_MIN = 0.2
DOT_SPRITE = 3  # a 3 px sprite with one ink pixel in the middle
DOT = (1, 1)
DOT_SIZE = (1, 1)
LIGHT_PATCH = 5  # a light larger than the sprite, offset one pixel up and left
LIGHT_AQUA = (60, 120, 110, 255)
DARK_GROUND = 8
DARK = (20, 20, 30, 255)
# The spider's route fixture (#483, D103): a 96 px wall face at x 400 (frame x 384, tops 224 to 288), a shelf lip at x 160 on
# y 208 whose thread ends at 300 (the last hanging frame every 8 px from 208 is at 296); forest-2's dark left map wall face.
SPIDER_WALL_X = 384.0
SPIDER_WALL_TOP = 224
SPIDER_WALL_LAST = 288
SPIDER_LIP_X = 160
SPIDER_SHELF = 208
SPIDER_LAST_HANG = 296
DARK_FACE_X = 16
OLD_CLIFF = (0x7e, 0x63, 0x39, 255)  # the retired third-party cliff tiles' mean colour beside forest-2's left wall (D112)
CLIFF_WIDTH = 48
# The snail fixture (#329, D106): floor top y 320, a block at x 180..196, the snail's range x 272..384 (frame tops 304).
SNAIL_FLOOR = 320
WOLF_FLOOR_BEYOND = 12  # px of floor past the wolf's authored range end: its lunge widens the body spots by that much and no more
MOB_X = 320  # a bat's or a mob's authored x in the #478 body tests, over a floor from 0 to MOB_FLOOR_END
UNDER_BAT_INSET = 8   # px: the floor under the bat starts this far left of its column
MOB_OFF = 4  # tiles of range either side
MOB_FLOOR_END = 352  # the floor ends inside the range: a pit beyond
PLATFORM_REST = 200  # a running platform's authored place, this far past MOB_X (#960)
PLATFORM_RANGE = 7  # its offNeg, in escalator units: it runs back over MOB_X
MOB_WALL_X = 272  # a wall's left face left of the mob, inside its range
FLOOR_DEPTH = 48.0  # how deep the test floor is
SNAIL_FRAME_TOP = 304
SNAIL_LEFT_END = 272
SNAIL_RIGHT_END = 384
SNAIL_BLOCK_FACE = 196
MAGPIE_FLOOR = 320  # the magpie fixture (#949): the floor,
MAGPIE_SLAB_X = 700  # a slab in its sight,
MAGPIE_SLAB_Y = 260  # 60 px higher
MAGPIE_X = 512  # its perch
MAGPIE_Y = 136
MAGPIE_FRAMES = 11  # the sheet's bird frames
MAGPIE_CONE_FRAMES = 2  # the cone's wobble frames
SWEEP = (1, 0, 5, 1)  # x step, y from, y to, y step over the dark ground
# The synthetic images of VectorizedTest: random colours, and alphas on both sides of ALPHA_MIN.
SEED = 76
SYNTHETIC_SPRITE = (7, 6)  # width, height
SYNTHETIC_GROUND = (12, 10)
SYNTHETIC_ALPHAS = (0, gate.ALPHA_MIN - 1, gate.ALPHA_MIN, gate.CHANNEL_MAX)
SYNTHETIC_SPRITES = 4
PAST_EDGE = 2  # positions this far past every side of the background: some, then none, of the sprite is on it
BRIGHTENING = 1.6  # a glow that clips the light channels at 255
SYNTHETIC_GLOWS = (1.0, gate.GLOW_MIN, BRIGHTENING)
SOLID_SIZE = 8  # an opaque sprite this large, SOLID_AT up and left, hides all of a SMALL_GROUND: body pixels, no edge
SMALL_GROUND = 3
SOLID_AT = -2
SWEEP_GROUND = (24, 20)  # a background wider and taller than the sprite the sweep places on it
SYNTHETIC_SWEEP = (3, 0, 9, 2)  # x step, y from, y to, y step; from 0 a pair above or left of its pixel wraps, as in PIL
SYNTHETIC_LIGHT_AT = (-2, -1)


def square(colour, size=6, contour=None):
    """A test fixture, not artwork: a filled square on a transparent margin, with an optional 1 px contour."""
    image = Image.new('RGBA', (size + 2, size + 2))
    image.paste(contour or colour, (1, 1, size + 1, size + 1))
    image.paste(colour, (2, 2, size, size))
    return image


def background(colour=FOREST_BLUE):
    return Image.new('RGBA', (40, 40), colour)


# Flight fixtures: a bat flying 3 tiles right and 2 left of FLIGHT_AT; a night strip with a pale patch the route ends over.
FLIGHT_AT = 320
FLIGHT_AT_SMALL = 8
FLIGHT_OFF_NEG = 2
FLIGHT_OFF_POS = 3
FLIGHT_GROUND = 40
FLIGHT_WIDTH = 64
PATCH_X = 40
STAND_IN_SIZE = 14  # a pale square in a 16 px frame stands in for the bat: loud on the night sky, lost on its own colour
UNDER_FLOOR = 0.01  # an outline this far under the active floor
TWO_ROUTES = 2
FLYING_MIRROR_SHIFT = 2  # FlyingBeetle mirrored about its body's middle (x 21 in a 40 px frame) starts this far right
BETWEEN_STEPS_X = 24  # a pale patch one frame wide, halfway between two places a 16 px step would measure
BAT_FRAME_WIDE = 16
DROP_PX = 3
BODY_FLOOR = 320  # the synthetic map's ground line, and the ledge above it no monster reaches
BODY_LEDGE = 224
BEETLE_X = 320
BEETLE_OFF_NEG = 2  # tiles left of the spawn
BEETLE_OFF_POS = 3
NEAR_BLOCK = 8  # a dynamic block this far into a monster's range
FAR_BLOCK = 400  # and one out of every reach
DROP_BLOCK_RISE = 64  # a block this far over the floor, in a spider's drop column
WALL_FACE = 400  # left face of the wall a spider climbs in the wall-pose test
WIDE_FLOOR = 640
SPIDER_RANGE_X = 320
SPIDER_OFF_NEG = 2
SPIDER_OFF_POS = 3
BAND_BLOCK_INSET = 8  # a block starting this far inside the pounce band
TWO_PLACEMENTS = 2
SHORT_FLOOR_WIDTH = 400  # a floor ending 10 px past the authored body
WALL_BEYOND = 8  # a wall face this far past the authored body's left edge, inside the pounce and lunge reach
SHELF_LEFT = 96  # the shelf a spider walks, its lip at the right end
SHELF_RIGHT = 160
SHELF_TOP = 208
FLYING_X = 320  # a flying beetle's frame x
FLYING_OFF = 4  # its range either side, in tiles
FLYING_HEIGHT = 48  # its body bottom this far over the floor
LEDGE_X = 200       # a ledge across a flying beetle's line, left of where it is authored
LEDGE_WIDTH = 48
LEDGE_OFF = 20      # a line long enough to leave the ledge's climb behind, in tiles


class MetricTest(unittest.TestCase):
    def test_outline_is_the_lightness_step_at_the_edge(self):
        outline, body = gate.measure(square(INK), background(), AT, AT)
        expected = gate.oklab(FOREST_BLUE)[0] - gate.oklab(INK)[0]
        self.assertAlmostEqual(outline, expected, places=6)
        self.assertGreater(body, outline)  # colour distance includes the lightness step

    def test_a_sprite_the_colour_of_its_background_has_no_contrast(self):
        outline, body = gate.measure(square(FOREST_BLUE), background(), AT, AT)
        self.assertAlmostEqual(outline, 0.0, places=6)
        self.assertAlmostEqual(body, 0.0, places=6)

    def test_dimming_raises_contrast_of_a_light_sprite_against_a_dark_ground(self):
        dark = background((40, 30, 20, 255))
        light = square((230, 200, 120, 255))
        self.assertGreater(gate.measure(light, dark, 10, 10, 1.0)[0], gate.measure(light, dark, 10, 10, gate.GLOW_MIN)[0])

    def test_the_glow_floor_is_read_from_the_java_constant(self):
        self.assertEqual(gate.GLOW_MIN, NIGHT_GLOW_MIN)

    def test_the_pickup_light_bounds_are_read_from_the_java_constants(self):
        # #345, #544: measured at rest and at the top of the 2 px bob, each with the soft light's dimmest and brightest bound
        self.assertEqual(gate.GLOW_LEVELS, ('dim', 'bright'))
        self.assertEqual(gate.BOB_HEIGHT, gate.java_int(gate.COLLECTABLE_JAVA, 'BOB_HEIGHT'))
        self.assertEqual((gate.POOL_DIM, gate.POOL_BRIGHT), POOL_BOUNDS)
        look = gate.java_look('PICKUP')
        self.assertEqual(len(look), len(gate.LOOK_FIELDS))
        dim, bright = (gate.glow_layer(look, gate.GLOW_RADIUS, gate.GLOW_RADIUS, level) for level in gate.GLOW_LEVELS)
        self.assertEqual(dim.size, bright.size)
        centre = dim.width // 2
        self.assertGreater(sum(bright.getpixel((centre, centre))[:gate.RGB]), sum(dim.getpixel((centre, centre))[:gate.RGB]), 'the bright bound is brighter at the centre')

    def test_only_the_coin_goes_without_the_halo_as_in_the_java(self):
        self.assertEqual(gate.NO_HALO, {'Collectable:Coin'})
        self.assertIn('return type != ItemType.COIN;', (gate.ROOT / gate.COLLECTABLE_JAVA).read_text(encoding='utf-8'))

    def test_the_halo_is_added_light_only_where_it_is_drawn(self):
        halo = Image.new('RGBA', (HALO_TEST_SIZE, HALO_TEST_SIZE))
        halo.paste(HALO_GREY, HALO_LIT_BOX)
        lit = gate.with_halo(background(), halo, HALO_CENTRE, HALO_CENTRE, HALO_TEST_ALPHA)
        self.assertEqual(lit.getpixel(LIT_PIXEL), FOREST_LIT)
        self.assertEqual(lit.getpixel(UNLIT_PIXEL), FOREST_BLUE, 'the transparent part of the halo adds nothing')

    def test_a_halo_behind_a_light_rim_lowers_its_outline(self):
        # why the shipped halo's centre is empty: added light right outside a white rim eats the edge contrast
        rim = square(WHITE_RIM)
        halo = Image.new('RGBA', (BIG_HALO_SIZE, BIG_HALO_SIZE), WARM_HALO)
        plain, _ = gate.measure(rim, background(), RIM_AT, RIM_AT)
        lit, _ = gate.measure(rim, gate.with_halo(background(), halo, HALO_CENTRE, HALO_CENTRE, BRIGHTEST), RIM_AT, RIM_AT)
        self.assertLess(lit, plain)


def reference_measure(sprite, ground, x, y, glow=1.0):
    """gate.measure written pixel by pixel."""
    pairs, body = [], []
    for j in range(sprite.height):
        for i in range(sprite.width):
            if not gate.is_opaque(sprite, i, j) or not (0 <= x + i < ground.width and 0 <= y + j < ground.height):
                continue
            s = gate.oklab(sprite.getpixel((i, j)), glow)
            body.append(math.dist(s, gate.oklab(ground.getpixel((x + i, y + j)))))
            for u, v in gate.NEIGHBOURS:
                if not gate.is_opaque(sprite, i + u, j + v) and 0 <= x + i + u < ground.width and 0 <= y + j + v < ground.height:
                    pairs.append(abs(s[0] - gate.oklab(ground.getpixel((x + i + u, y + j + v)))[0]))
    if not body:
        return None, None
    return (sum(pairs) / len(pairs) if pairs else None), sum(body) / len(body)


def reference_chroma_p90(sprite, glow=1.0):
    """gate.chroma_p90 written pixel by pixel."""
    chroma = sorted(math.hypot(*gate.oklab(sprite.getpixel((i, j)), glow)[1:])
                    for j in range(sprite.height) for i in range(sprite.width) if gate.is_opaque(sprite, i, j))
    return chroma[max(0, int(gate.CHROMA_PERCENTILE * len(chroma)) - 1)]


def reference_swept_outline(pairs, ground, step_x, y_from, y_to, step_y, size, xs=None):
    """gate.swept_outline written pair by pair."""
    pixels, worst = ground.load(), (1.0, 0, 0)
    for x in (range(0, ground.width - size, step_x) if xs is None else xs):
        for y in range(y_from, min(y_to, ground.height - size), step_y):
            total = 0.0
            for lightness, dx, dy, added in pairs:
                lit = tuple(min(gate.CHANNEL_MAX, c + a) for c, a in zip(pixels[x + dx, y + dy][:gate.RGB], added))
                total += abs(lightness - gate.oklab(lit)[0])
            outline = total / len(pairs)
            if outline < worst[0]:
                worst = (outline, x, y)
    return worst


class VectorizedTest(unittest.TestCase):
    """The array code gives, to the last bit, what the pixel-by-pixel reference above gives."""

    def setUp(self):
        self.random = np.random.default_rng(SEED)

    def noise(self, size, alphas=SYNTHETIC_ALPHAS):
        """A test fixture, not artwork: random colours, each pixel's alpha drawn from `alphas`."""
        width, height = size
        pixels = self.random.integers(0, gate.CHANNEL_MAX, (height, width, gate.ALPHA + 1), dtype=np.uint8, endpoint=True)
        pixels[..., gate.ALPHA] = self.random.choice(alphas, (height, width))
        return Image.fromarray(pixels, 'RGBA')

    def assert_same(self, sprite, ground, x, y, glow):
        expected = reference_measure(sprite, ground, x, y, glow)
        found = gate.measure(sprite, ground, x, y, glow)
        self.assertEqual(found, expected, f'at ({x}, {y}) glow {glow}')
        self.assertEqual([type(v) for v in found], [type(v) for v in expected])
        return found

    def test_measure_matches_the_reference_wherever_the_sprite_lies(self):
        width, height = SYNTHETIC_SPRITE
        measured, unmeasured = 0, 0
        for _ in range(SYNTHETIC_SPRITES):
            sprite, ground = self.noise(SYNTHETIC_SPRITE), self.noise(SYNTHETIC_GROUND)
            for background_image in (ground, ground.convert('RGB')):
                for x in range(-width - PAST_EDGE, ground.width + PAST_EDGE):
                    for y in range(-height - PAST_EDGE, ground.height + PAST_EDGE):
                        for glow in SYNTHETIC_GLOWS:
                            body = self.assert_same(sprite, background_image, x, y, glow)[1]
                            measured, unmeasured = measured + (body is not None), unmeasured + (body is None)
        self.assertTrue(measured and unmeasured, 'both on the background and wholly off it')

    def test_measure_matches_the_reference_with_nothing_opaque_or_no_edge(self):
        ground = self.noise(SYNTHETIC_GROUND)
        hidden = self.noise(SYNTHETIC_SPRITE, alphas=(0, gate.ALPHA_MIN - 1))
        self.assertEqual(self.assert_same(hidden, ground, 1, 1, 1.0), (None, None))
        solid = self.noise((SOLID_SIZE, SOLID_SIZE), alphas=(gate.CHANNEL_MAX,))
        outline, body = self.assert_same(solid, self.noise((SMALL_GROUND, SMALL_GROUND)), SOLID_AT, SOLID_AT, 1.0)
        self.assertIsNone(outline)
        self.assertIsNotNone(body)
        self.assertIsNotNone(self.assert_same(solid, ground, 1, 1, 1.0)[0], 'the box edge of a solid sprite is an edge')

    def test_chroma_matches_the_reference(self):
        for _ in range(SYNTHETIC_SPRITES):
            sprite = self.noise(SYNTHETIC_SPRITE)
            for glow in SYNTHETIC_GLOWS:
                self.assertEqual(gate.chroma_p90(sprite, glow), reference_chroma_p90(sprite, glow))

    def test_the_sweep_matches_the_reference_with_and_without_light(self):
        size = max(SYNTHETIC_SPRITE)
        for _ in range(SYNTHETIC_SPRITES):
            sprite, light, ground = self.noise(SYNTHETIC_SPRITE), self.noise(SYNTHETIC_SPRITE), self.noise(SWEEP_GROUND)
            flat = Image.new('RGBA', SWEEP_GROUND, FOREST_BLUE)  # every position ties: the first one wins
            for lamp, under in ((None, ground), (light, ground), (None, flat)):
                pairs = gate.edge_pairs(sprite, lamp, *SYNTHETIC_LIGHT_AT, 1.0)
                for xs in (None, (0,), (1, 0)):
                    self.assertEqual(gate.swept_outline(pairs, under, *SYNTHETIC_SWEEP, size, xs=xs),
                                     reference_swept_outline(pairs, under, *SYNTHETIC_SWEEP, size, xs=xs))


BELOW_FLOOR = 0.05   # an outline this far under the active floor
WALL_X = 24896.0     # forest-4's chase wall
OTHER_X = 1.0
BODY = 0.3


class RuleTest(unittest.TestCase):
    def test_an_active_sprite_under_the_floor_fails_and_names_the_place(self):
        errors = gate.check_sprite('Bomb', [('forest-9', 100.0, gate.ACTIVE_OUTLINE_MIN - 0.01, 0.3)])
        self.assertEqual(len(errors), 1)
        self.assertIn('forest-9 x 100', errors[0])

    def test_only_the_bramble_chase_of_forest_4_is_exempt_from_the_outline_floor(self):
        low = gate.ACTIVE_OUTLINE_MIN - BELOW_FLOOR
        for key in ('BrambleChase', 'BrambleChase:pale'):
            self.assertEqual(gate.check_sprite(key, [('forest-4', WALL_X, low, BODY)]), [])
            self.assertEqual(len(gate.check_sprite(key, [('forest-3', OTHER_X, low, BODY)])), 1)
        self.assertEqual(len(gate.check_sprite('Bomb', [('forest-4', OTHER_X, low, BODY)])), 1)

    def test_an_active_sprite_on_the_floor_passes(self):
        self.assertEqual(gate.check_sprite('Bomb', [('forest-9', 1.0, gate.ACTIVE_OUTLINE_MIN, 0.3)]), [])

    def test_loud_decor_with_an_ink_contour_fails_every_decor_rule(self):
        loud = square((0x7a, 0x5a, 0xb0, 255), contour=INK)  # the old bush violet and ink
        with mock.patch.object(gate, 'frames', return_value=[loud]):
            errors = gate.check_sprite('Decor:bush', [('forest-9', 1.0, 0.45, 0.30)])
        text = '\n'.join(errors)
        for word in ('outline', 'body', 'chroma'):
            self.assertIn(word, text)

    def test_dark_decor_on_a_dark_ground_passes_there_is_no_absolute_ink_floor(self):
        # D108: the decor band is relative to the background behind it; a near-black sprite on a near-black ground is quiet.
        dark = square(DARK_DECOR, contour=DARK_DECOR_EDGE)
        ground = background(NEAR_BLACK_GROUND)
        outline, body = gate.measure(dark, ground, AT, AT)
        self.assertLessEqual(outline, gate.DECOR_OUTLINE_MAX)
        self.assertGreaterEqual(body, gate.DECOR_BODY_MIN)
        self.assertLessEqual(body, gate.DECOR_BODY_MAX)
        with mock.patch.object(gate, 'frames', return_value=[dark]):
            self.assertEqual(gate.check_sprite('Decor:bush', [('forest-9', 1.0, outline, body)]), [])

    def test_decor_too_bright_for_its_dark_ground_still_fails(self):
        bright = square(MUTED)
        outline, body = gate.measure(bright, background(NEAR_BLACK_GROUND), AT, AT)
        with mock.patch.object(gate, 'frames', return_value=[bright]):
            errors = gate.check_sprite('Decor:bush', [('forest-9', 1.0, outline, body)])
        self.assertTrue(any('outline' in e for e in errors) and any('body' in e for e in errors), errors)

    def test_decor_too_close_to_a_dark_ground_fails_the_body_floor(self):
        faint = square(FAINT_DECOR)
        outline, body = gate.measure(faint, background(NEAR_BLACK_GROUND), AT, AT)
        self.assertLess(body, gate.DECOR_BODY_MIN)
        with mock.patch.object(gate, 'frames', return_value=[faint]):
            errors = gate.check_sprite('Decor:bush', [('forest-9', 1.0, outline, body)])
        self.assertTrue(any('body' in e for e in errors), errors)

    def test_muted_decor_passes(self):
        with mock.patch.object(gate, 'frames', return_value=[square(MUTED)]):
            self.assertEqual(gate.check_sprite('Decor:bush', [('forest-9', 1.0, 0.15, 0.15)]), [])

    def test_decor_too_close_to_the_background_fails_the_visibility_floor(self):
        with mock.patch.object(gate, 'frames', return_value=[square(MUTED)]):
            errors = gate.check_sprite('Decor:bush', [('forest-9', 1.0, 0.01, gate.DECOR_BODY_MIN - 0.01)])
        self.assertTrue(any('body' in e for e in errors))

# A test bramble placement: the box's width and the x of a left-root and a right-root box.
BRAMBLE_REACH = 64.0
BRAMBLE_LEFT_X = 100.0
BRAMBLE_RIGHT_X = 300.0


# D323: a floor from x 100 at y 304 with a wall standing on it at x 300, and where a stone's object stands: in the open, over the floor's edge, by the wall.
SHADOW_FLOOR = 304.0
SHADOW_EDGE = 100.0
SHADOW_WALL = 300.0
STONE_OPEN = 200
STONE_AT_EDGE = 98
STONE_AT_WALL = 284
STONE_OVER_EDGE = 88
SHADOW_CELLS = 3  # small, medium, large
STONE_HALF = 8.0
FLOOR_COLOURED = (0x8a, 0x84, 0x6a, 255)  # the pale lip's own tone


class GroundShadowTest(unittest.TestCase):
    """D323: the shadow that shows where a thing lands differs from the floor it lies on, and lies on that floor only."""
    MAP = ('<map width="40" height="23"><objectgroup name="Collisions"><object x="100" y="304" width="300" height="64"/><object x="300" y="240" width="16" height="64"/>'
           '</objectgroup><objectgroup name="SpawnPoints">{}</objectgroup></map>')
    STONE = '<object type="FallingStone" x="{}" y="48" width="16" height="16"/>'

    def spots(self, x):
        return gate.shadow_spots(ET.fromstring(self.MAP.format(self.STONE.format(x))), 'forest-9')

    def test_it_is_cut_at_the_floors_edge_and_at_a_wall(self):
        half = gate.SHADOW_FRAME[0] / 2
        whole, edge, wall = (x + STONE_HALF for x in (STONE_OPEN, STONE_AT_EDGE, STONE_AT_WALL))
        self.assertEqual(self.spots(STONE_OPEN), {('Shadow:stone', whole, SHADOW_FLOOR, whole - half, whole + half, 0)}, 'whole on open floor')
        self.assertEqual(self.spots(STONE_AT_EDGE), {('Shadow:stone', edge, SHADOW_FLOOR, SHADOW_EDGE, edge + half, 0)}, 'nothing in the air left of the floor')
        self.assertEqual(self.spots(STONE_AT_WALL), {('Shadow:stone', wall, SHADOW_FLOOR, wall - half, SHADOW_WALL, 0)}, 'nothing on the wall right of it')

    def test_a_stone_past_the_floors_edge_is_measured_whole_and_full_grown(self):
        half, over = gate.SHADOW_FRAME[0] / 2, STONE_OVER_EDGE + STONE_HALF
        self.assertEqual(self.spots(STONE_OVER_EDGE), {('Shadow:stone', over, SHADOW_FLOOR, over - half, over + half, gate.SHADOW_LAST)})

    def test_every_shipped_shadow_passes_and_a_shadow_like_the_floor_fails(self):
        roots = {name: root for name, root in gate.map_roots().items() if name in ('forest-0-platform', 'forest-cones', 'forest-noose-den', 'forest-boss')}
        scenes = {name: gate.Scene(name, root) for name, root in roots.items()}
        errors, rows = gate.check_ground_shadows(scenes, roots)
        self.assertEqual(errors, [])
        self.assertEqual(set(rows), {'Shadow:stone', 'Shadow:cone', 'Shadow:drop', 'Shadow:rock'}, 'every user of the sheet is measured')
        pale = Image.new('RGBA', (gate.SHADOW_FRAME[0] * SHADOW_CELLS, gate.SHADOW_FRAME[1]), FLOOR_COLOURED)
        self.assertTrue(gate.check_ground_shadows(scenes, roots, pale)[0], 'a shadow of the floor\'s own colour does not pass')

    def test_the_renderer_draws_it_over_the_floor_as_the_gate_does(self):
        source = (gate.ROOT / gate.SHADOW_JAVA).read_text(encoding='utf-8')
        self.assertIn('WIDTH, floorY, HEIGHT, from, to)', source, 'its top row on the floor line')
        for user in ('enemy/BossAttacks', 'objects/AimedThrow', 'objects/FallingStone'):
            self.assertIn('GroundShadow.draw(', (gate.ROOT / f'core/src/main/java/com/jlogicsoftware/kimeria/entity/{user}.java').read_text(encoding='utf-8'), user)


class ClassificationTest(unittest.TestCase):
    def roots(self, objects):
        root = ET.fromstring('<map><objectgroup name="SpawnPoints">' + objects + '</objectgroup></map>')
        return {'forest-9': root}

    def test_an_unclassified_object_type_fails(self):
        errors = []
        list(gate.placements(errors, self.roots('<object type="NewTrap" x="0" y="0" width="16" height="16"/>')))
        self.assertEqual(len(errors), 1)
        self.assertIn("'NewTrap'", errors[0])

    def test_types_that_draw_nothing_need_no_tier(self):
        errors = []
        found = list(gate.placements(errors, self.roots('<object type="Checkpoint" x="0" y="0"/>'
                                                        '<object type="Torch" x="0" y="0"/>')))
        self.assertEqual((errors, found), ([], []))

    def test_keys_follow_what_the_game_draws(self):
        objects = ('<object type="Trigger" x="0" y="0"/>'
                   '<object type="Decor" x="0" y="0"><properties><property name="kind" value="lookalike"/></properties></object>'
                   '<object type="Actionable" x="0" y="0"><properties><property name="type" value="Wall"/>'
                   '<property name="movement" value="vertical"/></properties></object>'
                   '<object type="Actionable" x="0" y="0"><properties><property name="type" value="Torch"/></properties></object>')
        errors = []
        keys = [p[1] for p in gate.placements(errors, self.roots(objects))]
        self.assertEqual(errors, [])
        self.assertEqual(keys, ['Trigger', 'Decor:lookalike', 'Actionable:Wall'])

    def test_a_mirrored_decor_is_measured_as_drawn(self):
        # #635: Decor.render flips a `mirror=true` decor, so the gate measures the flipped frame, not the authored one.
        objects = ('<object type="Decor" x="0" y="0" width="208" height="160"><properties>'
                   '<property name="kind" value="crown-droop"/><property name="mirror" type="bool" value="true"/>'
                   '</properties></object>')
        errors = []
        keys = [p[1] for p in gate.placements(errors, self.roots(objects))]
        self.assertEqual((errors, keys), ([], ['Decor:crown-droop-mirror']))
        flipped, = gate.frames('Decor:crown-droop-mirror')
        drawn, = gate.frames('Decor:crown-droop')
        self.assertEqual(flipped.tobytes(), drawn.transpose(Image.Transpose.FLIP_LEFT_RIGHT).tobytes())


    # #363 (D88): a bough at (0, BOUGH_Y) with swing=left, and a mirrored one at RIGHT_X (DeadfallTrap's geometry).
    BOUGH_Y = 237.0
    RIGHT_X = 400.0
    PIVOT_X = 48.0
    RIGHT_PIVOT_X = 64.0
    FLOOR = 320.0
    VINE_CENTRE = 130.0
    VINE_W = 24.0
    VINE_H = 8.0
    LOG_W = 32.0

    def test_a_deadfall_is_measured_as_the_three_parts_it_draws_at_rest(self):
        objects = (f'<object type="Deadfall" x="0" y="{self.BOUGH_Y:g}" width="112" height="24"/>'
                   f'<object type="Deadfall" x="{self.RIGHT_X:g}" y="{self.BOUGH_Y:g}" width="112" height="24"><properties>'
                   '<property name="swing" value="right"/></properties></object>')
        errors = []
        found = list(gate.placements(errors, self.roots(objects)))
        self.assertEqual(errors, [])
        self.assertEqual([p[1] for p in found], ['Deadfall', 'Deadfall:log', 'Deadfall:vine',
                                                  'Deadfall-right', 'Deadfall:log-right', 'Deadfall:vine-right'])
        (_, _, bough_x, bough_y, _, _), (_, _, log_x, _, _, _), (_, _, vine_x, vine_y, _, _) = found[:len(found) // 2]
        _, _, mirrored_log_x, _, _, _ = found[len(found) // 2 + 1]
        self.assertEqual((bough_x, bough_y), (0.0, self.BOUGH_Y))
        self.assertEqual((vine_x, vine_y), (self.PIVOT_X - self.VINE_CENTRE - self.VINE_W / 2, self.FLOOR - self.VINE_H),
                         'the vine sprite stands on the floor before the pivot')
        self.assertGreater(log_x, self.PIVOT_X, 'the tied log hangs on the far side of the pivot')
        self.assertLess(mirrored_log_x + self.LOG_W, self.RIGHT_X + self.RIGHT_PIVOT_X, 'mirrored: the tied log is left of the pivot')
        mirrored, plain = gate.frames('Deadfall:vine-right')[0], gate.frames('Deadfall:vine')[0]
        self.assertEqual(mirrored.tobytes(), plain.transpose(gate.Image.Transpose.FLIP_LEFT_RIGHT).tobytes())

    TRUNK_BOX = 2   # a placement is (map, key, x, y, w, h)
    TRUNK_FRAMES = 4
    STAKE_FRAMES = 3
    TRUNK_ON_BUMP = (584.0, 240.0, 48.0, 48.0)
    STAKE_LEFT = (580.0, 264.0, 8.0, 24.0)
    STAKE_RIGHT = (144.0, 264.0, 8.0, 24.0)

    def test_a_rolling_trunk_is_measured_as_the_trunk_and_its_stake_in_all_their_frames(self):
        """#951 (D221): the trunk on its box (4 turn frames) and the stake on the side it rolls towards (3 frames), flipped when it rolls right."""
        objects = ('<object type="RollingTrunk" x="584" y="240" width="48" height="48"><properties><property name="trigger" value="384"/></properties></object>'
                   '<object type="RollingTrunk" x="100" y="240" width="48" height="48"><properties><property name="trigger" value="300"/></properties></object>')
        errors = []
        found = list(gate.placements(errors, self.roots(objects)))
        self.assertEqual(errors, [])
        self.assertEqual([p[1] for p in found], ['RollingTrunk', 'RollingTrunk:stake', 'RollingTrunk', 'RollingTrunk:stake-right'])
        self.assertEqual(found[0][self.TRUNK_BOX:], self.TRUNK_ON_BUMP)
        self.assertEqual(found[1][self.TRUNK_BOX:], self.STAKE_LEFT, 'the stake straddles the trunk edge it rolls towards, standing on the bump')
        self.assertEqual(found[-1][self.TRUNK_BOX:], self.STAKE_RIGHT)
        self.assertEqual(len(gate.frames('RollingTrunk')), self.TRUNK_FRAMES)
        self.assertEqual(len(gate.frames('RollingTrunk:stake')), self.STAKE_FRAMES)
        mirrored, plain = gate.frames('RollingTrunk:stake-right')[0], gate.frames('RollingTrunk:stake')[0]
        self.assertEqual(mirrored.tobytes(), plain.transpose(gate.Image.Transpose.FLIP_LEFT_RIGHT).tobytes())

    def test_a_bramble_is_measured_at_its_root_end_and_mirrored_for_a_right_root(self):
        """#364 (D89): the game draws the clump at the root end of the box, flipped when root=right."""
        reach, left_x, right_x = BRAMBLE_REACH, BRAMBLE_LEFT_X, BRAMBLE_RIGHT_X
        template = ('<object type="Bramble" x="{x}" y="296" width="{w}" height="24"><properties>'
                    '<property name="root" value="{root}"/></properties></object>')
        objects = template.format(x=left_x, w=reach, root='left') + template.format(x=right_x, w=reach, root='right')
        errors = []
        found = [(key, x, w) for _, key, x, _, w, _ in gate.placements(errors, self.roots(objects))]
        self.assertEqual(errors, [])
        clump = gate.BRAMBLE_CLUMP
        self.assertEqual(found, [('Bramble', left_x, clump), ('Bramble-right', right_x + reach - clump, clump)])
        left, right = gate.frames('Bramble')[0], gate.frames('Bramble-right')[0]
        self.assertEqual(list(right.getdata()), list(left.transpose(gate.Image.Transpose.FLIP_LEFT_RIGHT).getdata()))

    def test_a_snail_is_measured_along_its_range_and_its_gob_along_every_line(self):
        """#329 (D106): the snail at every 16 px of its range, and its gob every 8 px along each firing line up to the first solid."""
        root = ET.fromstring('<map><objectgroup name="Collisions"><object x="0" y="320" width="640" height="48"/>'
                             '<object x="180" y="288" width="16" height="32"/></objectgroup><objectgroup name="SpawnPoints">'
                             '<object type="Snail" x="320" y="304" width="24" height="16"><properties>'
                             '<property name="offNeg" value="3"/><property name="offPos" value="4"/></properties></object>'
                             '</objectgroup></map>')
        errors = []
        found = [(key, x, y) for _, key, x, y, _, _ in gate.placements(errors, {'forest-9': root})]
        self.assertEqual(errors, [])
        snails = [(x, y) for key, x, y in found if key == 'Snail']
        self.assertEqual(snails[0], (SNAIL_LEFT_END, SNAIL_FRAME_TOP), 'from its left end, on the floor')
        self.assertEqual(snails[-1], (SNAIL_RIGHT_END, SNAIL_FRAME_TOP), 'to its right end')
        gobs = [(x, y) for key, x, y in found if key == 'Snail:gob']
        self.assertTrue(all(y == SNAIL_FLOOR - gate.SNAIL_GOB_HEIGHT - gate.SNAIL_GOB / 2 for _, y in gobs), 'the drawn gob centred over the line')
        self.assertGreaterEqual(min(x for x, _ in gobs), SNAIL_BLOCK_FACE, 'the block stops the line going left')
        self.assertLessEqual(max(x for x, _ in gobs), SNAIL_RIGHT_END + gate.SNAIL_MOUTH_X + gate.SNAIL_GOB_RANGE, 'a line going right ends at its range')

    def test_a_hedgehog_is_measured_along_its_range(self):
        """#950 (D221): the hedgehog at every 16 px of its range, on the floor, in the same 24x16 frame as the snail."""
        root = ET.fromstring('<map><objectgroup name="Collisions"><object x="0" y="320" width="640" height="48"/></objectgroup>'
                             '<objectgroup name="SpawnPoints"><object type="Hedgehog" x="320" y="304" width="24" height="16"><properties>'
                             '<property name="offNeg" value="3"/><property name="offPos" value="4"/></properties></object>'
                             '</objectgroup></map>')
        errors = []
        found = [(key, x, y) for _, key, x, y, _, _ in gate.placements(errors, {'forest-9': root})]
        self.assertEqual(errors, [])
        hedgehogs = [(x, y) for key, x, y in found if key == 'Hedgehog']
        self.assertEqual(hedgehogs[0], (SNAIL_LEFT_END, SNAIL_FRAME_TOP), 'from its left end, on the floor')
        self.assertEqual(hedgehogs[-1], (SNAIL_RIGHT_END, SNAIL_FRAME_TOP), 'to its right end')

    def test_a_magpie_is_measured_at_its_perch_its_bough_and_its_cone(self):
        """#949 (D221): the bird and its bough where Magpie draws them, the cone on the floor in its sight, and its
        body on the floor under its perch; a magpie in a map is classified (no unclassified failure), never silenced by a bare row. The cone's
        shadow is the falling stone's own sheet (D245): no tier, but the rule of GroundShadowTest (D323)."""
        root = ET.fromstring(f'<map><objectgroup name="Collisions"><object x="0" y="{MAGPIE_FLOOR}" width="1024" height="{FLOOR_DEPTH}"/>'
                             f'<object x="{MAGPIE_SLAB_X}" y="{MAGPIE_SLAB_Y}" width="64" height="16"/></objectgroup>'
                             f'<objectgroup name="SpawnPoints"><object type="Magpie" x="{MAGPIE_X}" y="{MAGPIE_Y}" width="32" height="24">'
                             '<properties><property name="trunk" value="left"/></properties></object></objectgroup></map>')
        errors = []
        found = [(key, x, y, w, h) for _, key, x, y, w, h in gate.placements(errors, {'forest-9': root})]
        self.assertEqual(errors, [])
        self.assertEqual({key for key, *_ in found}, {'Magpie', 'MagpieBough', 'Magpie:cone'})
        self.assertFalse([row for row in gate.SPRITES.values() if row[1] == 'objects/trap-shadow.png'], 'a ground shadow has its own rule')
        for source in (gate.MAGPIE_JAVA, 'core/src/main/java/com/jlogicsoftware/kimeria/entity/objects/FallingStone.java'):
            self.assertIn('SpriteSheets.TRAP_SHADOW', (gate.ROOT / source).read_text(encoding='utf-8'), 'the two share one shadow sheet')
        n = lambda name: gate.java_number(gate.MAGPIE_JAVA, name)
        bough = lambda name: gate.java_number(gate.MAGPIE_BOUGH_JAVA, name)
        self.assertIn(('Magpie', MAGPIE_X, MAGPIE_Y, n('FRAME_WIDTH'), n('FRAME_HEIGHT')), found, 'the bird at its perch, whatever the Tiled size')
        self.assertIn(('MagpieBough', MAGPIE_X - bough('ROOT_TO_BIRD'), MAGPIE_Y + n('FRAME_HEIGHT') - bough('RISE'), bough('WIDTH'), bough('HEIGHT')),
                      found, 'the bough grows from the trunk side, its top row a RISE over the bird feet')
        cone = gate.java_number(gate.AIMED_JAVA, 'DRAW')
        cones = [(x, y) for key, x, y, _, _ in found if key == 'Magpie:cone']
        self.assertTrue(all(y in (MAGPIE_FLOOR - cone, MAGPIE_SLAB_Y - cone) for _, y in cones), 'each cone lands on the first floor under its column')
        self.assertIn(MAGPIE_SLAB_Y - cone, [y for _, y in cones], 'the high slab in its sight is a floor too')
        centre = MAGPIE_X + n('BODY_X') + n('BODY_WIDTH') / 2
        self.assertGreaterEqual(min(x for x, _ in cones) + cone / 2, centre - n('SIGHT_RANGE'))
        self.assertLessEqual(max(x for x, _ in cones) + cone / 2, centre + n('SIGHT_RANGE'))
        self.assertEqual([('Magpie:body', 'forest-9', MAGPIE_X, MAGPIE_FLOOR)], list(gate.body_spots({'forest-9': root})), 'its body lies on the floor under the perch')
        self.assertIn('Magpie:body', gate.BODY_SWEEP)
        self.assertEqual(MAGPIE_FRAMES, len(gate.frames('Magpie')))
        self.assertEqual(MAGPIE_CONE_FRAMES, len(gate.frames('Magpie:cone')))

    def test_a_spider_route_is_measured_on_its_floors_its_wall_and_its_thread(self):
        """#483 (D103): a polyline spider is measured in every pose along its route, where Spider draws it."""
        root = ET.fromstring('<map><objectgroup name="Collisions"><object x="0" y="320" width="640" height="48"/>'
                             '<object x="400" y="224" width="224" height="96"/><object x="96" y="208" width="64" height="16"/>'
                             '</objectgroup><objectgroup name="SpawnPoints">'
                             '<object type="Spider" x="320" y="320"><polyline points="0,0 80,0 80,-96 208,-96"/></object>'
                             '<object type="Spider" x="112" y="208"><polyline points="0,0 48,0 48,112"/></object>'
                             '</objectgroup></map>')
        errors = []
        found = [(key, x, y) for _, key, x, y, _, _ in gate.placements(errors, {'forest-9': root})]
        self.assertEqual(errors, [])
        keys = {key for key, _, _ in found}
        self.assertEqual(keys, {'Spider', 'Spider:wall', 'Spider:wall-down', 'Spider:hang', 'Spider:silk'})
        walls = [(x, y) for key, x, y in found if key == 'Spider:wall']
        self.assertEqual(walls[0], (SPIDER_WALL_X, SPIDER_WALL_TOP), 'the wall frame on the open side of the face, from the wall top')
        self.assertEqual(walls[-1], (SPIDER_WALL_X, SPIDER_WALL_LAST), 'down to the wall foot')
        hangs = [(x, y) for key, x, y in found if key == 'Spider:hang']
        self.assertEqual(hangs[0], (SPIDER_LIP_X + gate.spider_thread_out(True) - gate.SPIDER_HANG_THREAD_X, SPIDER_SHELF),
                         'hanging 6 px out from the lip')
        self.assertEqual(hangs[-1][1], SPIDER_LAST_HANG, 'down the column every 8 px to the thread end (300)')
        flipped, upright = gate.frames('Spider:wall-down')[0], gate.frames('Spider:wall')[0]
        self.assertEqual(flipped.tobytes(), upright.transpose(gate.Image.Transpose.FLIP_TOP_BOTTOM).tobytes())

    def test_a_newly_placed_beetle_leaves_its_body_only_along_its_range(self):
        """D108: a body is measured where its monster can die, derived from the placement: a new beetle is swept along its range on
        its floor, and a ledge it never reaches is not."""
        root = ET.fromstring(f'<map><objectgroup name="Collisions"><object x="0" y="{BODY_FLOOR}" width="640" height="48"/>'
                             f'<object x="400" y="{BODY_LEDGE}" width="224" height="16"/></objectgroup><objectgroup name="SpawnPoints">'
                             f'<object type="Beetle" x="{BEETLE_X}" y="{BODY_FLOOR - gate.TILE}" width="24" height="16"><properties>'
                             f'<property name="offNeg" value="{BEETLE_OFF_NEG}"/><property name="offPos" value="{BEETLE_OFF_POS}"/>'
                             '</properties></object></objectgroup></map>')
        spots = [(key, x, line) for key, _, x, line in gate.body_spots({'forest-9': root})]
        self.assertEqual({key for key, _, _ in spots}, {'Beetle:body'})
        self.assertEqual({line for _, _, line in spots}, {BODY_FLOOR}, 'on its own floor, never on the ledge')
        xs = [x for _, x, _ in spots]
        self.assertEqual((min(xs), max(xs)), (BEETLE_X - BEETLE_OFF_NEG * gate.TILE, BEETLE_X + BEETLE_OFF_POS * gate.TILE))

    def _beetle_map(self, extra):
        return ET.fromstring(f'<map><objectgroup name="Collisions"><object x="0" y="{BODY_FLOOR}" width="640" height="48"/></objectgroup>'
                             f'<objectgroup name="SpawnPoints"><object type="Beetle" x="{BEETLE_X}" y="{BODY_FLOOR - gate.TILE}" width="24" height="16">'
                             f'<properties><property name="offNeg" value="{BEETLE_OFF_NEG}"/><property name="offPos" value="{BEETLE_OFF_POS}"/>'
                             f'</properties></object>{extra}</objectgroup></map>')

    def test_a_dynamic_block_on_a_monsters_range_fails_the_body_spots(self):
        """body_spots reads static Collisions only: a falling platform, escalator, deadfall or quicksand in a range fails loudly."""
        for kind in gate.DYNAMIC_TYPES:
            root = self._beetle_map(f'<object type="{kind}" x="{BEETLE_X + NEAR_BLOCK}" y="{BODY_FLOOR}" width="32" height="16"/>')
            with self.assertRaises(SystemExit, msg=kind) as caught:
                list(gate.body_spots({'forest-9': root}))
            self.assertIn(kind, str(caught.exception))
        far = self._beetle_map(f'<object type="Escalator" x="{BEETLE_X + FAR_BLOCK}" y="{BODY_FLOOR}" width="32" height="16"/>')
        self.assertTrue(list(gate.body_spots({'forest-9': far})), 'a block out of reach changes nothing')

    def test_a_dynamic_block_in_a_spiders_drop_column_fails_the_body_spots(self):
        root = ET.fromstring(f'<map><objectgroup name="Collisions"><object x="0" y="{BODY_FLOOR}" width="640" height="48"/>'
                             f'<object x="{SHELF_LEFT}" y="{SHELF_TOP}" width="{SHELF_RIGHT - SHELF_LEFT}" height="16"/></objectgroup>'
                             '<objectgroup name="SpawnPoints"><object type="Spider" x="112" y="208"><polyline points="0,0 48,0 48,112"/></object>'
                             f'<object type="FallingPlatform" x="{SHELF_RIGHT + NEAR_BLOCK}" y="{BODY_FLOOR - DROP_BLOCK_RISE}" width="32" height="16"/>'
                             '</objectgroup></map>')
        with self.assertRaises(SystemExit):
            list(gate.body_spots({'forest-9': root}))

    def test_the_shipped_maps_have_no_dynamic_block_in_a_body_spot(self):
        self.assertTrue(list(gate.body_spots(gate.map_roots())))

    def test_a_placed_body_kind_with_no_result_fails_the_run(self):
        """A BODY_SWEEP monster with a placement and no measured body is a gap, not a pass."""
        # Only run()'s own gap check is under test, so every measuring step is stubbed and no map is read.
        quiet = {'map_roots': {}, 'placements': [], 'flight_routes': [], 'body_sweep': iter(()), 'check_fairy': ([], {}),
                 'check_boss_hud': ([], {}), 'check_trunk_soil': ([], {}), 'check_floor': ([], {}), 'check_ground_shadows': ([], {}), 'tile_report': ({}, []),
                 'placed_body_placements': {('Beetle:body', 'forest-0', BODY_OBJECT_INDEX)}}
        with contextlib.ExitStack() as stack:
            for name, value in quiet.items():
                stack.enter_context(mock.patch.object(gate, name, return_value=value))
            _, errors, _ = gate.run()
        self.assertTrue(any(e.startswith('Beetle:body') and 'no body was measured' in e for e in errors), errors)

    def test_run_records_each_placement_measurement_and_fails_a_row_under_the_floor(self):
        """The run's own loop over placements: a measured row lands under its key and an active row under the floor is an error.
        Stubbed so no map is read; serial (CONTRAST_JOBS=1) so the patches are seen where the measuring runs."""
        quiet = {'map_roots': {PLACED_MAP: object()}, 'placements': [(PLACED_MAP, PLACED_KEY, 0.0, 0.0, PLACED_SIZE, PLACED_SIZE)],
                 'measure_placement': [(0.0, 0.0, None)], 'flight_routes': [], 'body_sweep': iter(()), 'check_fairy': ([], {}),
                 'check_boss_hud': ([], {}), 'check_trunk_soil': ([], {}), 'check_floor': ([], {}), 'check_ground_shadows': ([], {}), 'tile_report': ({}, []),
                 'placed_body_placements': set(), 'glow_layer': None, 'Scene': None}
        with contextlib.ExitStack() as stack:
            stack.enter_context(mock.patch.dict(os.environ, {'CONTRAST_JOBS': '1'}))
            for name, value in quiet.items():
                stack.enter_context(mock.patch.object(gate, name, return_value=value))
            results, errors, _ = gate.run()
        self.assertEqual([(PLACED_MAP, 0.0, 0.0, 0.0, None)], results[PLACED_KEY])
        self.assertTrue(any(e.startswith(f'{PLACED_KEY} (active): outline 0.000') for e in errors), errors)

    def test_the_boss_bar_frame_is_measured_over_the_boss_room_and_an_ink_frame_fails(self):
        """#543: the frame sits on the sky and the tree band alike; a near-black outline sank into the sky (0.101), the bone rim does not."""
        import tempfile
        from pathlib import Path
        roots = gate.map_roots()
        name = map_with_the_boss()[0]
        scenes = {name: gate.Scene(name, roots[name])}
        errors, report = gate.check_boss_hud(scenes, roots)
        self.assertEqual([], errors)
        self.assertGreaterEqual(report[gate.BOSS_HUD_NAME], gate.ACTIVE_OUTLINE_MIN)
        with tempfile.TemporaryDirectory() as folder:
            ink = Path(folder) / 'frame.png'
            Image.new('RGBA', Image.open(gate.ROOT / gate.BOSS_HUD_FRAME).size, 'black').save(ink)
            with mock.patch.object(gate, 'BOSS_HUD_FRAME', str(ink)):
                errors, _ = gate.check_boss_hud(scenes, roots)
        self.assertTrue(any(e.startswith(gate.BOSS_HUD_NAME) and '(active)' in e for e in errors), errors)

    def test_a_map_with_two_non_scenery_tile_layers_fails_loudly(self):
        """The game overwrites every non-scenery layer into the play grid, last wins; the gate composites only Background."""
        layer = '<layer name="{}" width="1" height="1"{}><data encoding="csv">0</data></layer>'
        head = '<map width="1" height="1"><tileset firstgid="1" source="ForestTerrain.tsx"/>'
        two = ET.fromstring(head + layer.format('Background', '') + layer.format('Extra', '') + '</map>')
        with self.assertRaises(ValueError):
            gate.tile_layer(two, 'broken')
        for scenery in (' parallaxx="0.5"', ' parallaxy="0.5"'):
            self.assertTrue(gate.is_scenery(ET.fromstring(layer.format('s', scenery))))
        ok = ET.fromstring(head + layer.format('Background', '') + layer.format('sky', ' parallaxx="0.5"')
                           + '<layer name="moon" width="1" height="1"><properties><property name="scenery" value="true"/></properties>'
                           '<data encoding="csv">0</data></layer></map>')
        self.assertTrue(gate.is_scenery(ok.findall('layer')[-1]))
        self.assertEqual([l.get('name') for l in ok.findall('layer') if not gate.is_scenery(l)], ['Background'])

    def test_a_spider_wall_pose_is_swept_on_the_open_side_and_dropped_to_the_floor(self):
        """D108: every wall pose of a route (down the wall every 8 px) is a spot, set on the open side and dropped to the floor below."""
        root = ET.fromstring(f'<map><objectgroup name="Collisions"><object x="0" y="{BODY_FLOOR}" width="{WIDE_FLOOR}" height="48"/>'
                             f'<object x="{WALL_FACE}" y="{BODY_LEDGE}" width="224" height="96"/></objectgroup><objectgroup name="SpawnPoints">'
                             f'<object type="Spider" x="{SPIDER_RANGE_X}" y="{BODY_FLOOR}"><polyline points="0,0 80,0 80,-96 208,-96"/></object>'
                             '</objectgroup></map>')
        spots = list(gate.body_spots({'forest-9': root}))
        right_edge = lambda x: x + gate.SPIDER_BODY_X + gate.SPIDER_BODY_WIDTH
        wall = [x for _, _, x, line in spots if line == BODY_FLOOR and right_edge(x) <= WALL_FACE]
        self.assertTrue(wall, 'a wall pose falls to the ground on the open side of the face')
        self.assertTrue(all(right_edge(x) <= WALL_FACE for x in wall))

    def test_a_range_spider_is_widened_by_the_pounce_reach_while_floor_lasts(self):
        legs = lambda width: ET.fromstring(f'<map><objectgroup name="Collisions"><object x="0" y="{BODY_FLOOR}" width="{width}" height="48"/>'
                                           f'</objectgroup><objectgroup name="SpawnPoints"><object type="Spider" x="{SPIDER_RANGE_X}" '
                                           f'y="{BODY_FLOOR - gate.SPIDER_BODY_FLOOR}"><properties><property name="offNeg" value="{SPIDER_OFF_NEG}"/>'
                                           f'<property name="offPos" value="{SPIDER_OFF_POS}"/></properties></object></objectgroup></map>')
        xs = lambda root: [x for _, _, x, _ in gate.body_spots({'forest-9': root})]
        wide = xs(legs(WIDE_FLOOR))
        self.assertEqual(min(wide), SPIDER_RANGE_X - SPIDER_OFF_NEG * gate.TILE - gate.SPIDER_POUNCE_REACH)
        self.assertEqual(max(wide), SPIDER_RANGE_X + SPIDER_OFF_POS * gate.TILE + gate.SPIDER_POUNCE_REACH)
        authored_hi = SPIDER_RANGE_X + SPIDER_OFF_POS * gate.TILE
        body_end = gate.SPIDER_BODY_X + gate.SPIDER_BODY_WIDTH
        short = xs(legs(authored_hi + body_end))
        self.assertEqual(max(short), authored_hi, 'floor ends under the authored body: no widening to the right')
        partial = xs(legs(SHORT_FLOOR_WIDTH))
        self.assertEqual(max(partial), SHORT_FLOOR_WIDTH - body_end, 'the pounce stops where the body would leave the floor')

    def test_a_solid_stops_the_pounce_and_lunge_widening_but_a_one_way_platform_does_not(self):
        """#594: Spider.solidAt and Wolf.solidAt stop the leap against a solid, so no body is measured inside or past a wall."""
        authored_lo = SPIDER_RANGE_X - SPIDER_OFF_NEG * gate.TILE
        body_x = {'Spider': gate.SPIDER_BODY_X, 'Wolf': gate.WOLF_BODY_X}
        frame_y = {'Spider': BODY_FLOOR - gate.SPIDER_BODY_FLOOR, 'Wolf': BODY_FLOOR - gate.WOLF_FRAME_HEIGHT}
        reach = {'Spider': gate.SPIDER_POUNCE_REACH, 'Wolf': gate.WOLF_LUNGE_REACH}
        for kind in body_x:
            wall_face = authored_lo + body_x[kind] - WALL_BEYOND  # the right face of a block standing on the floor, left of the range

            def lefts(block_type):
                root = ET.fromstring(f'<map><objectgroup name="Collisions"><object x="0" y="{BODY_FLOOR}" width="{WIDE_FLOOR}" height="48"/>'
                                     f'<object{block_type} x="{wall_face - gate.TILE}" y="{BODY_FLOOR - gate.TILE}" width="{gate.TILE}" height="{gate.TILE}"/>'
                                     f'</objectgroup><objectgroup name="SpawnPoints"><object type="{kind}" x="{SPIDER_RANGE_X}" y="{frame_y[kind]}">'
                                     f'<properties><property name="offNeg" value="{SPIDER_OFF_NEG}"/></properties></object></objectgroup></map>')
                return [x for _, _, x, _ in gate.body_spots({'forest-9': root})]
            self.assertEqual(min(lefts('')) + body_x[kind], wall_face, f'{kind}: the body stops against the wall')
            self.assertEqual(min(lefts(' type="Platform"')), authored_lo - reach[kind], f'{kind}: a one-way platform is not in the way')

    def test_a_wolfs_body_is_swept_along_its_range_widened_by_the_lunge_reach_while_floor_lasts(self):
        """#331 (D115): a wolf killed in its lunge slides on to the line's end over floor, so its body is measured out to the reach."""
        legs = lambda width: ET.fromstring(f'<map><objectgroup name="Collisions"><object x="0" y="{BODY_FLOOR}" width="{width}" height="48"/>'
                                           f'</objectgroup><objectgroup name="SpawnPoints"><object type="Wolf" x="{SPIDER_RANGE_X}" '
                                           f'y="{BODY_FLOOR - gate.WOLF_FRAME_HEIGHT}" width="48" height="24"><properties>'
                                           f'<property name="offNeg" value="{SPIDER_OFF_NEG}"/><property name="offPos" value="{SPIDER_OFF_POS}"/>'
                                           '</properties></object></objectgroup></map>')
        spots = lambda root: [(key, x, line) for key, _, x, line in gate.body_spots({'forest-9': root})]
        wide = spots(legs(WIDE_FLOOR))
        self.assertEqual({key for key, _, _ in wide}, {'Wolf:body'})
        self.assertEqual({line for _, _, line in wide}, {BODY_FLOOR})
        xs = [x for _, x, _ in wide]
        self.assertEqual(min(xs), SPIDER_RANGE_X - SPIDER_OFF_NEG * gate.TILE - gate.WOLF_LUNGE_REACH)
        self.assertEqual(max(xs), SPIDER_RANGE_X + SPIDER_OFF_POS * gate.TILE + gate.WOLF_LUNGE_REACH)
        body_end = gate.WOLF_BODY_X + gate.WOLF_BODY_WIDTH
        authored_hi = SPIDER_RANGE_X + SPIDER_OFF_POS * gate.TILE
        self.assertEqual(max(x for _, x, _ in spots(legs(authored_hi + body_end + WOLF_FLOOR_BEYOND))), authored_hi + WOLF_FLOOR_BEYOND, 'the lunge stops where the body would leave the floor')

    def test_a_flying_beetle_is_measured_along_its_line_and_where_it_dives_and_falls(self):
        """#330 (D145): the live frames every step of the line and at every dive end with floor under it; the body wherever it
        can be dropped, out to the commit reach past either end, never over a pit."""
        fw, fh = gate.FLYING_FRAME
        bottom_in_frame = gate.java_number(gate.FLYING_JAVA, 'BODY_Y') + gate.java_number(gate.FLYING_JAVA, 'BODY_HEIGHT')
        reach = gate.java_number(gate.FLYING_JAVA, 'COMMIT_REACH')
        x, y = FLYING_X, BODY_FLOOR - FLYING_HEIGHT - bottom_in_frame
        root = lambda width: ET.fromstring(f'<map><objectgroup name="Collisions"><object x="0" y="{BODY_FLOOR}" width="{width}" height="48"/>'
                                           f'</objectgroup><objectgroup name="SpawnPoints"><object type="FlyingBeetle" x="{x}" y="{y}" '
                                           f'width="{fw}" height="{fh}"><properties><property name="offNeg" value="{FLYING_OFF}"/>'
                                           f'<property name="offPos" value="{FLYING_OFF}"/></properties></object></objectgroup></map>')
        low, high = x - FLYING_OFF * gate.TILE, x + FLYING_OFF * gate.TILE
        props = {'offNeg': str(FLYING_OFF), 'offPos': str(FLYING_OFF)}
        parts = list(gate.flying_beetle_parts(root(WIDE_FLOOR), x, y, props))
        self.assertEqual({(w, h) for _, _, _, w, h in parts}, {(fw, fh)})
        line = [left for _, left, top, _, _ in parts if top == y]
        self.assertEqual((min(line), max(line)), (low, high))
        dives = [left for _, left, top, _, _ in parts if top == BODY_FLOOR - fh]
        self.assertEqual((min(dives), max(dives)), (low - reach, high + reach))
        spots = [(key, left, floor) for key, _, left, floor in gate.body_spots({'forest-9': root(WIDE_FLOOR)})]
        self.assertEqual({key for key, _, _ in spots}, {'FlyingBeetle:body'})
        self.assertEqual({floor for _, _, floor in spots}, {BODY_FLOOR})
        lefts = [left for _, left, _ in spots]
        self.assertEqual((min(lefts), max(lefts)), (low - reach, high + reach))
        over_pit = [left for _, _, left, _ in gate.body_spots({'forest-9': root(low)})]
        body_x = gate.java_number(gate.FLYING_JAVA, 'BODY_X')
        self.assertTrue(over_pit and all(left + body_x < low for left in over_pit), 'nothing lies where there is no floor')

    def test_a_flying_beetle_is_measured_over_a_ledge_its_line_crosses(self):
        """D146: along the route the frame is lifted so the body is CLIMB_HEIGHT over the ledge, sinking beside it one px a px;
        a body dropped there lies on the ledge."""
        bottom_in_frame = gate.java_number(gate.FLYING_JAVA, 'BODY_Y') + gate.java_number(gate.FLYING_JAVA, 'BODY_HEIGHT')
        climb = gate.java_number(gate.FLYING_JAVA, 'CLIMB_HEIGHT')
        x, line = FLYING_X, BODY_FLOOR - FLYING_HEIGHT
        y = line - bottom_in_frame
        root = ET.fromstring(f'<map><objectgroup name="Collisions"><object x="0" y="{BODY_FLOOR}" width="{WIDE_FLOOR}" height="48"/>'
                             f'<object type="Platform" x="{LEDGE_X}" y="{line}" width="{LEDGE_WIDTH}" height="16"/></objectgroup></map>')
        props = {'offNeg': str(LEDGE_OFF), 'offPos': '0'}
        route = gate.flying_route(gate.landings(root), x, y, props)
        self.assertEqual(route(LEDGE_X), line - climb)
        self.assertEqual(route(x - LEDGE_OFF * gate.TILE), line, 'back on its line far from the ledge')
        tops = {left: top for _, left, top, _, _ in gate.flying_beetle_parts(root, x, y, props) if top < y}
        self.assertEqual(min(tops.values()), y - climb)
        spots = gate.flying_beetle_body_spots(gate.landings(root), x, y, props)
        self.assertIn(line, {floor for _, floor in spots}, 'a body over the ledge lies on it')

    def test_a_bat_body_is_dropped_from_its_line_and_none_lies_over_a_pit(self):
        """#478: a bat falls from any point of its line, across or up and down; the body rests a pixel above its frame's bottom."""
        boxes = [(0.0, float(BODY_FLOOR), float(MOB_FLOOR_END), FLOOR_DEPTH)]
        x, y, reach = MOB_X, BODY_LEDGE, MOB_OFF * gate.TILE
        spots = gate.bat_body_spots(boxes, x, y, {'offNeg': str(MOB_OFF), 'offPos': str(MOB_OFF)})
        self.assertEqual({line for _, line in spots}, {BODY_FLOOR + gate.BAT_FRAME - gate.BAT_FLOOR_IN_FRAME})
        lefts = [left for left, _ in spots]
        self.assertEqual(min(lefts), x - reach)
        self.assertLess(max(lefts), MOB_FLOOR_END, 'nothing lies over the pit')
        self.assertGreater(max(lefts) + gate.BAT_FRAME, MOB_FLOOR_END - gate.BODY_STEP)
        upright = gate.bat_body_spots(boxes, x, y, {'offPos': str(MOB_OFF), 'isVertical': 'true'})
        self.assertEqual({left for left, _ in upright}, {x}, 'a bat flying up and down falls in one column')
        step = boxes + [(float(x), float(y + gate.TILE // 2), float(gate.TILE), float(gate.TILE))]
        raised = gate.bat_body_spots(step, x, y, {}, solids=step)
        self.assertEqual({line for _, line in raised}, {y + gate.TILE // 2 + gate.BAT_FRAME - gate.BAT_FLOOR_IN_FRAME},
                         'a solid it overlaps as it dies, top face nearer, takes the body on its top')
        above = boxes + [(float(x), float(y - gate.TILE // 2), float(gate.TILE), float(gate.TILE))]
        under = gate.bat_body_spots(above, x, y, {}, solids=above)
        self.assertEqual({line for _, line in under}, {BODY_FLOOR + gate.BAT_FRAME - gate.BAT_FLOOR_IN_FRAME},
                         'underside nearer: it leaves below and falls on')

    def test_a_bat_over_a_pit_lies_on_the_running_platform_that_passes_under_it(self):
        """#960: the game settles a falling body on a running platform too, so over a pit that is the body's one place."""
        rest, width = MOB_X + PLATFORM_REST, gate.TILE * 2
        root = ET.fromstring(f'<map><objectgroup name="SpawnPoints"><object type="Escalator" x="{rest}" y="{BODY_FLOOR}" width="{width}">'
                             f'<properties><property name="offNeg" value="{PLATFORM_RANGE}"/></properties></object></objectgroup></map>')
        travel = gate.platform_travel(root)
        self.assertEqual(travel, [(rest - PLATFORM_RANGE * gate.ESCALATOR_UNIT, rest + width, float(BODY_FLOOR))])
        upright = {'offPos': str(MOB_OFF), 'isVertical': 'true'}
        on_it = gate.bat_body_spots([], MOB_X, BODY_LEDGE, upright, gate.dynamic_blocks(root), platforms=travel)
        self.assertEqual(on_it, {(MOB_X, BODY_FLOOR + gate.BAT_FRAME - gate.BAT_FLOOR_IN_FRAME)})
        self.assertEqual(gate.bat_body_spots([], MOB_X - PLATFORM_REST, BODY_LEDGE, upright, platforms=travel), set(), 'past its travel')
        self.assertEqual(gate.bat_body_spots([], MOB_X, BODY_FLOOR + gate.TILE, {}, platforms=travel), set(), 'it flies under it')

    def test_a_mob_body_lies_where_it_can_walk_up_to_a_wall(self):
        """#478: a mob runs until its middle is at the hero's, inside the range, and stops at a solid."""
        body_x, _, width, height = gate.hitbox_of('RedMob')
        body_y = gate.hitbox_of('RedMob')[1]
        y = BODY_FLOOR - body_y - height
        root = lambda wall: ET.fromstring(f'<map><objectgroup name="Collisions"><object x="0" y="{BODY_FLOOR}" width="640" height="48"/>{wall}'
                                          f'</objectgroup><objectgroup name="SpawnPoints"><object type="RedMob" x="{MOB_X}" y="{y}" width="48" height="32">'
                                          f'<properties><property name="offNeg" value="{MOB_OFF}"/><property name="offPos" value="{MOB_OFF}"/>'
                                          '</properties></object></objectgroup></map>')
        spots = [(key, x, line) for key, _, x, line in gate.body_spots({'forest-9': root('')})]
        self.assertEqual({(key, line) for key, _, line in spots}, {('RedMob:body', BODY_FLOOR)})
        middle, reach = body_x + width / 2, MOB_OFF * gate.TILE
        self.assertEqual((min(x for _, x, _ in spots), max(x for _, x, _ in spots)), (MOB_X - reach - middle, MOB_X + reach - middle))
        walled = [x for _, _, x, _ in gate.body_spots({'forest-9': root(f'<object type="Wall" x="{MOB_WALL_X}" y="{BODY_LEDGE}" width="16" height="96"/>')})]
        self.assertGreaterEqual(min(walled) + body_x, MOB_WALL_X + gate.TILE, 'it stops at the wall')

    def test_a_dynamic_block_continuing_a_spiders_floor_in_the_pounce_band_fails(self):
        root = lambda kind: ET.fromstring(f'<map><objectgroup name="Collisions"><object x="0" y="{BODY_FLOOR}" width="{WIDE_FLOOR}" height="48"/>'
                                          f'</objectgroup><objectgroup name="SpawnPoints"><object type="Spider" x="{SPIDER_RANGE_X}" '
                                          f'y="{BODY_FLOOR - gate.SPIDER_BODY_FLOOR}"><properties><property name="offPos" value="{SPIDER_OFF_POS}"/>'
                                          '</properties></object><object type="' + kind + f'" x="{SPIDER_RANGE_X + SPIDER_OFF_POS * gate.TILE + gate.SPIDER_POUNCE_REACH - BAND_BLOCK_INSET}" '
                                          f'y="{BODY_FLOOR}" width="32" height="16"/></objectgroup></map>')
        with self.assertRaises(SystemExit):
            list(gate.body_spots({'forest-9': root('FallingPlatform')}))

    def test_each_placed_monster_needs_its_own_measured_body(self):
        two = ET.fromstring('<map><objectgroup name="SpawnPoints"><object type="Beetle" x="0" y="0"/><object type="Beetle" x="64" y="0"/></objectgroup></map>')
        self.assertEqual(len(gate.placed_body_placements({'forest-9': two})), TWO_PLACEMENTS)

    def test_a_bat_over_a_pit_has_no_body_to_measure_and_over_a_floor_it_needs_one(self):
        """#960: a body that falls out of the room is never at rest, so the tumble cave's bats over its gaps need no measured body; a bat
        with a floor needs its body measured."""
        bat = f'<object type="Bat" x="{MOB_X}" y="{BODY_LEDGE}" width="16" height="16"><properties><property name="isVertical" value="true"/></properties></object>'
        floor = f'<object x="0" y="{BODY_FLOOR}" width="{MOB_X - gate.TILE * 2}" height="48"/>'
        pit = lambda solid='': ET.fromstring(f'<map><objectgroup name="Collisions">{floor}{solid}</objectgroup>'
                                                      f'<objectgroup name="SpawnPoints">{bat}</objectgroup></map>')
        self.assertEqual(gate.placed_body_placements({'forest-9': pit()}), set(), 'over an open pit')
        under = f'<object x="{MOB_X - UNDER_BAT_INSET}" y="{BODY_FLOOR}" width="48" height="48"/>'
        self.assertEqual(len(gate.placed_body_placements({'forest-9': pit(under)})), 1, 'a floor under it: its body is measured')

    def test_a_spider_body_lies_on_its_floor_or_drops_from_its_thread(self):
        """D108: a spider's body lies along its floor leg (the pounce never leaves that floor) or falls from its thread to the floor below."""
        root = ET.fromstring(f'<map><objectgroup name="Collisions"><object x="0" y="{BODY_FLOOR}" width="640" height="48"/>'
                             f'<object x="{SHELF_LEFT}" y="{SHELF_TOP}" width="{SHELF_RIGHT - SHELF_LEFT}" height="16"/></objectgroup>'
                             '<objectgroup name="SpawnPoints"><object type="Spider" x="112" y="208"><polyline points="0,0 48,0 48,112"/>'
                             '</object></objectgroup></map>')
        spots = [(x, line) for _, _, x, line in gate.body_spots({'forest-9': root})]
        shelf = [x for x, line in spots if line == SHELF_TOP]
        self.assertTrue(shelf)
        self.assertGreaterEqual(min(shelf) + gate.SPIDER_BODY_X, SHELF_LEFT, 'the pounce stops where the shelf ends')
        self.assertLessEqual(max(shelf) + gate.SPIDER_BODY_X + gate.SPIDER_BODY_WIDTH, SHELF_RIGHT)
        dropped = [x for x, line in spots if line == BODY_FLOOR]
        self.assertTrue(dropped, 'killed on its thread, the body falls to the ground')
        self.assertTrue(all(x + gate.SPIDER_BODY_X >= SHELF_RIGHT for x in dropped), 'on the open side of the lip')
        self.assertEqual({line for _, line in spots}, {SHELF_TOP, BODY_FLOOR})

    def test_the_python_route_matches_the_shared_fixture(self):
        """#483: spider_route re-implements Spider.Route.trace; both are pinned to one fixture, so the two cannot drift."""
        tiles = gate.ROOT / 'core/src/test/resources/tiles'
        fixture = json.loads((tiles / 'spider-routes.json').read_text(encoding='utf-8'))
        maps = [name for name in fixture if not name.startswith('_')]
        self.assertTrue(maps)
        for name in maps:
            root = ET.parse(tiles / f'{name}.tmx').getroot()
            spider = next(o for o in root.iter('object') if o.get('type') == 'Spider')
            route = gate.spider_route(root, float(spider.get('x')), float(spider.get('y')), spider.find('polyline').get('points'))
            self.assertEqual(route, fixture[name], name)

    def test_a_spider_wall_on_a_dark_face_fails_the_placement(self):
        """#483 (D103): the placement rule. A wall face as light as the spider's body fails it: forest-2's left map wall (face x 16)
        stood against the third-party cliff (its mean colour `7e6339`, L 0.52) until #236 retired that sheet (D112)."""
        root = first_map('forest-2')
        image = gate.composite(gate.Image.new('RGBA', gate.tile_layer(root)[0].size), gate.map_background(root, 'forest-2'))
        image.paste(gate.Image.new('RGBA', (CLIFF_WIDTH, SPIDER_WALL_LAST), OLD_CLIFF), (DARK_FACE_X, 0))
        results = [('forest-2', DARK_FACE_X, *gate.measure(frame, image, DARK_FACE_X, top)) for frame in gate.frames('Spider:wall-left')
                   for top in range(DARK_FACE_X, SPIDER_WALL_LAST, gate.SPIDER_STEP)]
        errors = gate.check_sprite('Spider:wall-left', results)
        self.assertEqual(len(errors), 1)
        self.assertIn('forest-2 x 16', errors[0])


class FlightScene:
    """A test fixture, not artwork: a still background image with the two methods of a Scene that a flight is measured through."""

    def __init__(self, image):
        self.image = image

    def cameras(self, x, y, width, step):
        return (None,)

    def clamp(self, box):
        left, top, right, bottom = box
        return max(0, left), max(0, top), min(self.image.width, right), min(self.image.height, bottom)

    def backgrounds(self, box, cam):
        return [self.image.crop(box)]


class FlightTest(unittest.TestCase):
    """A flyer is measured along its whole route (D76): a bat that starts over a dark sky and flies past a pale patch fails."""

    def bat(self, vertical, off_neg, off_pos):
        return {'isVertical': 'true' if vertical else 'false', 'offNeg': str(off_neg), 'offPos': str(off_pos)}

    def test_a_bat_is_placed_at_every_pixel_of_its_line_across_or_up_and_down(self):
        low, high = FLIGHT_AT - FLIGHT_OFF_NEG * gate.TILE, FLIGHT_AT + FLIGHT_OFF_POS * gate.TILE
        across = list(gate.bat_parts(FLIGHT_AT, FLIGHT_AT, self.bat(False, FLIGHT_OFF_NEG, FLIGHT_OFF_POS)))
        self.assertEqual([(x, y) for _, x, y, _, _ in across], [(x, FLIGHT_AT) for x in range(low, high + 1)])
        upright = list(gate.bat_parts(FLIGHT_AT, FLIGHT_AT, self.bat(True, FLIGHT_OFF_NEG, FLIGHT_OFF_POS)))
        self.assertEqual([(x, y) for _, x, y, _, _ in upright], [(FLIGHT_AT, y) for y in range(low, high + 1)])

    def test_flyers_are_measured_by_their_routes_and_not_once_where_they_start(self):
        root = ET.fromstring(f'<map><objectgroup name="SpawnPoints"><object id="7" type="Bat" x="{FLIGHT_AT}" y="{FLIGHT_AT}">'
                             f'<properties><property name="offPos" value="{FLIGHT_OFF_POS}"/></properties></object></objectgroup></map>')
        errors = []
        self.assertEqual(list(gate.placements(errors, {'forest-9': root}, flyers=False)), [])
        self.assertEqual([key for _, key, *_ in gate.placements(errors, {'forest-9': root})], ['Bat'], 'the parallax gate sees it')
        self.assertEqual(errors, [])
        (name, route, parts), = gate.flight_routes({'forest-9': root})
        self.assertEqual((name, route, len(parts)), ('forest-9', '7', FLIGHT_OFF_POS * gate.TILE + 1))

    def flyer_map(self, kind):
        """(map root, frame y) of one flyer of `kind` over a wide floor, with FLYING_OFF tiles of range either side."""
        fw, fh = gate.FLYING_FRAME
        y = BODY_FLOOR - FLYING_HEIGHT - gate.java_number(gate.FLYING_JAVA, 'BODY_Y') - gate.java_number(gate.FLYING_JAVA, 'BODY_HEIGHT')
        root = ET.fromstring(f'<map><objectgroup name="Collisions"><object x="0" y="{BODY_FLOOR}" width="{WIDE_FLOOR}" height="48"/>'
                             f'</objectgroup><objectgroup name="SpawnPoints"><object id="7" type="{kind}" x="{FLYING_X}" y="{y}" '
                             f'width="{fw}" height="{fh}"><properties><property name="offNeg" value="{FLYING_OFF}"/>'
                             f'<property name="offPos" value="{FLYING_OFF}"/></properties></object></objectgroup></map>')
        return root, y

    def test_a_beetle_and_a_swarm_are_measured_at_every_pixel_of_their_routes(self):
        low, high = FLYING_X - FLYING_OFF * gate.TILE, FLYING_X + FLYING_OFF * gate.TILE
        reach = int(gate.java_number(gate.FLYING_JAVA, 'COMMIT_REACH'))
        root, y = self.flyer_map('FlyingBeetle')
        (_, _, parts), = gate.flight_routes({'forest-9': root})
        for facing, shift in (('FlyingBeetle', 0), ('FlyingBeetle-left', FLYING_MIRROR_SHIFT)):
            along = {left - shift for key, left, top, _, _ in parts if key == facing and top == y}
            self.assertEqual(along, set(range(low, high + 1)), facing)
            dives = {left - shift for key, left, top, _, _ in parts if key == facing and top == BODY_FLOOR - gate.FLYING_FRAME[1]}
            self.assertEqual(dives, set(range(low - reach, high + reach + 1)), facing)
        root, _ = self.flyer_map('MosquitoSwarm')
        (_, _, parts), = gate.flight_routes({'forest-9': root})
        self.assertEqual([left for _, left, _, _, _ in parts], list(range(low, high + 1)))

    def test_the_boss_summons_are_measured_at_every_pixel_where_they_hang_facing_either_way(self):
        name, root = map_with_the_boss()
        boss = next(o for o in root.iter('object') if o.get('type') == 'Boss')
        group = next(g for g in root.findall('objectgroup') if boss in g.findall('object'))
        floor = float(boss.get('y')) + float(group.get('offsety', '0')) + gate.BOSS_FEET_BELOW_MARKER
        top = floor - sum(gate.java_number(gate.FLYING_JAVA, name) for name in ('SUMMON_HEIGHT', 'BODY_Y', 'BODY_HEIGHT'))
        room_x, _, room_w, _ = gate.room_of(root, float(boss.get('x')), float(boss.get('y')))
        wall_to_wall = set(range(int(room_x), int(room_x + room_w - gate.FLYING_FRAME[0]) + 1))
        parts = next(parts for _, ident, parts in gate.flight_routes({name: root}) if ident == boss.get('id'))
        for facing, shift in (('FlyingBeetle', 0), ('FlyingBeetle-left', FLYING_MIRROR_SHIFT)):
            hanging = {left - shift for key, left, at, _, _ in parts if key == facing and at == top}
            self.assertLessEqual(wall_to_wall, hanging, facing)
        beetles = lambda **kwargs: [p for p in gate.placements([], {'forest-4': root}, **kwargs) if p[1] == 'FlyingBeetle']
        summoned = [(left, at) for _, left, at, _, _ in
                    gate.summoned_beetle_parts(root, floor - gate.BOSS_FEET_BELOW_MARKER, gate.FLYING_STEP)]
        self.assertLessEqual(set(summoned), {(left, at) for _, _, left, at, _, _ in beetles()}, 'the parallax gate sees them')
        self.assertEqual(beetles(flyers=False), [])

    def test_the_clap_and_the_flying_first_frame_are_measured_where_they_are_drawn(self):
        clap, flap, clap_drop, bob = (int(gate.java_number(gate.FLYING_JAVA, name))
                                      for name in ('CLAP', 'FLY1', 'CLAP_DROP', 'BOB_PX'))
        for key in ('FlyingBeetle', 'FlyingBeetle-left'):
            expected = [0] * len(gate.frames(key))
            expected[clap] = clap_drop
            pictures = gate.flight_pictures(key)
            self.assertEqual([drop for _, drop in pictures], expected + [bob], key)
            self.assertIs(pictures[-1][0], pictures[flap][0], 'the extra picture is the first wingbeat frame, bobbed')
        self.assertEqual({drop for _, drop in gate.flight_pictures('Bat')}, {0})

    def test_a_dropped_frame_is_measured_against_what_lies_under_the_drop(self):
        frame = square(WHITE_RIM, size=STAND_IN_SIZE)
        random = np.random.default_rng(SEED)
        noise = random.integers(0, gate.CHANNEL_MAX, (FLIGHT_GROUND, FLIGHT_GROUND, gate.ALPHA + 1), dtype=np.uint8, endpoint=True)
        noise[..., gate.ALPHA] = gate.CHANNEL_MAX
        ground = Image.fromarray(noise, 'RGBA')
        with mock.patch.object(gate, 'flight_pictures', return_value=[(gate.FlightFrame(frame), DROP_PX)]):
            lowest = gate.measure_flight(FlightScene(ground), [('Bat', 0, FLIGHT_AT_SMALL, *frame.size)])['Bat'][0]
        self.assertEqual(lowest.y, FLIGHT_AT_SMALL + DROP_PX)
        self.assertAlmostEqual(lowest.outline, gate.measure(frame, ground, 0, FLIGHT_AT_SMALL + DROP_PX)[0])

    def test_a_patch_between_the_places_a_16_px_step_measures_fails(self):
        ground = Image.new('RGBA', (FLIGHT_WIDTH, FLIGHT_GROUND), NIGHT + (gate.CHANNEL_MAX,))
        ground.paste(WHITE_RIM, (BETWEEN_STEPS_X, 0, BETWEEN_STEPS_X + BAT_FRAME_WIDE, FLIGHT_GROUND))
        parts = list(gate.bat_parts(0, FLIGHT_AT_SMALL, self.bat(False, 0, FLIGHT_OFF_POS)))
        coarse = [part for part in parts if part[1] % gate.FLYING_STEP == 0]
        with mock.patch.object(gate, 'frames', return_value=[square(WHITE_RIM, size=STAND_IN_SIZE)]):
            errors = [gate.check_sprite('Bat', [('forest-9', r.x, r.outline, r.body, r.camera, r.y, '7') for r in
                                                gate.measure_flight(FlightScene(ground), measured)['Bat']])
                      for measured in (coarse, parts)]
        self.assertEqual(errors[0], [], 'every 16th px reads')
        self.assertEqual(len(errors[1]), 1, 'the place between them does not')

    def test_a_flying_beetle_is_measured_facing_either_way(self):
        part = ('FlyingBeetle', FLIGHT_AT, FLIGHT_AT, *gate.FLYING_FRAME)
        right, left = gate.both_ways([part])
        self.assertEqual(right, part)
        self.assertEqual(left, ('FlyingBeetle-left', FLIGHT_AT + FLYING_MIRROR_SHIFT, FLIGHT_AT, *gate.FLYING_FRAME))

    def test_the_flight_arrays_give_what_measure_gives_at_every_position(self):
        frame, = gate.frames('Bat')[:1]
        random = np.random.default_rng(SEED)
        noise = random.integers(0, gate.CHANNEL_MAX, (FLIGHT_GROUND, FLIGHT_GROUND, gate.ALPHA + 1), dtype=np.uint8, endpoint=True)
        noise[..., gate.ALPHA] = gate.CHANNEL_MAX
        ground = Image.fromarray(noise, 'RGBA')
        spots = [(x, y, frame.width, frame.height) for x in (-PAST_EDGE, FLIGHT_AT_SMALL) for y in (-PAST_EDGE, FLIGHT_AT_SMALL)]
        (left, top, array), = gate.flight_window(FlightScene(ground), None, spots)
        lefts = np.array([x - left for x, _, _, _ in spots])
        tops = np.array([y - top for _, y, _, _ in spots])
        outlines, bodies = gate.FlightFrame(frame).measure(array, lefts, tops)
        for n, (x, y, _, _) in enumerate(spots):
            outline, body = gate.measure(frame, ground, x, y)
            self.assertAlmostEqual(outlines[n], outline)
            self.assertAlmostEqual(bodies[n], body)

    def test_a_patch_far_along_the_route_fails_and_names_the_route_and_the_spot(self):
        night = Image.new('RGBA', (FLIGHT_WIDTH, FLIGHT_GROUND), NIGHT + (gate.CHANNEL_MAX,))
        parts = list(gate.bat_parts(0, FLIGHT_AT_SMALL, self.bat(False, 0, FLIGHT_OFF_POS)))
        patched = night.copy()
        patched.paste(WHITE_RIM, (PATCH_X, 0, FLIGHT_WIDTH, FLIGHT_GROUND))
        self.assertGreater(PATCH_X, gate.TILE, 'the start of the route is clear of the patch')
        errors, lowest = [], []
        with mock.patch.object(gate, 'frames', return_value=[square(WHITE_RIM, size=STAND_IN_SIZE)]):
            for ground in (night, patched):
                rows = gate.measure_flight(FlightScene(ground), parts)['Bat']
                errors.append(gate.check_sprite('Bat', [('forest-9', r.x, r.outline, r.body, r.camera, r.y, '7') for r in rows]))
                lowest.append(min(rows, key=lambda r: r.outline))
        self.assertEqual(errors[0], [], 'it reads over the night sky')
        error, = errors[1]
        self.assertIn('the route of object 7', error)
        self.assertGreater(lowest[1].x, PATCH_X - gate.TILE)

    def test_every_failing_route_is_named(self):
        low = gate.ACTIVE_OUTLINE_MIN - UNDER_FLOOR
        results = [('forest-9', 0, low, 0, None, 0, route) for route in ('7', '7', '8')]
        self.assertEqual(len(gate.check_sprite('Bat', results)), TWO_ROUTES)


class ShippedArtTest(unittest.TestCase):
    """What the shipped maps must hold that the gate's own pass or fail does not say. The pass or fail itself (decor inside the decor
    tier, every flower and collectable active over its halo, every outline at or over its floor) is `validateContrast`, which runs
    the full measure once; these tests read the placements and the tier table only, and never run the measure again."""
    shipped = None

    @classmethod
    def setUpClass(cls):
        errors = []
        cls.shipped = list(gate.placements(errors, flyers=False))  # (map, key, x, y, w, h) of every sprite, nothing measured
        cls.placement_errors = errors

    def test_every_shipped_object_is_classified(self):
        self.assertEqual(self.placement_errors, [])

    def test_shipped_decor_is_placed_inside_the_decor_tier(self):
        # The measured outline, body and chroma limits of a decor key are the gate's (check_sprite); here only that the tier and the placements exist.
        placed = {key for _, key, *_ in self.shipped}
        for key in ('Decor:bush', 'Decor:lookalike', 'HangingVine'):
            with self.subTest(key):
                self.assertEqual('decor', gate.SPRITES[key][SPRITE_TIER])
                self.assertIn(key, placed)

    def test_the_flower_decoys_are_active_and_placed_at_every_shipped_spot_mirrored_too(self):
        # #833 (D202), #840: a deliberate look-alike of an active mushroom, so each of the four kinds is in the active tier (the gate then
        # fails one under ACTIVE_OUTLINE_MIN), not quiet.
        roots = gate.map_roots()
        for kind, expected in FLOWER_PLACEMENTS.items():
            key = f'Decor:{kind}'
            with self.subTest(kind):
                self.assertEqual('active', gate.SPRITES[key][SPRITE_TIER])
                self.assertEqual(BRUSH_FRAMES, gate.SPRITES[key][SPRITE_FRAME_COUNT])  # all four frames of the sheet
                self.assertEqual(gate.SPRITES[key], gate.SPRITES[key + '-mirror'])  # a mirrored placement is measured as drawn
                self.assertEqual(expected, {in_room(roots, name, x) for name, k, x, *_ in self.shipped if k == key})

    def test_shipped_collectables_are_active(self):
        placed = {key for _, key, *_ in self.shipped}
        for key in ('Collectable:Coin', 'Collectable:Bat', 'Collectable:Mushroom'):
            with self.subTest(key):
                self.assertEqual('active', gate.SPRITES[key][SPRITE_TIER])
                self.assertIn(key, placed)


class TrunkSoilTest(unittest.TestCase):
    """D130 (#555): a trunk kind stays TRUNK_SOIL_MIN from the ground's colours, so a tree never reads as a pillar of ground."""
    GROUND = [gate.oklab(SOIL_BROWN)]

    def test_bark_in_the_soils_own_brown_fails(self):
        self.assertLess(gate.soil_distance(square(OLD_BARK), self.GROUND), gate.TRUNK_SOIL_MIN)
        with mock.patch.object(gate, 'frames', return_value=[square(OLD_BARK)]):
            errors, _ = gate.check_trunk_soil(self.GROUND)
        self.assertTrue(errors and all('reads as ground' in e for e in errors), errors)

    def test_red_brown_bark_passes(self):
        with mock.patch.object(gate, 'frames', return_value=[square(RED_BARK)]):
            errors, distances = gate.check_trunk_soil(self.GROUND)
        self.assertEqual(errors, [])
        self.assertTrue(all(d >= gate.TRUNK_SOIL_MIN for d in distances.values()))

    def test_the_ground_leaves_out_the_decor_tier_props(self):
        ground = gate.terrain_colours()
        self.assertIn(gate.oklab(SOIL_BROWN[:gate.RGB]), ground)
        self.assertNotIn(gate.oklab(PROP_CONTOUR), ground)

    def test_shipped_trunks_are_apart_from_the_ground(self):
        errors, distances = gate.check_trunk_soil()
        self.assertEqual(errors, [])
        self.assertEqual(set(distances), {'Decor:trunk', 'Decor:trunk-knot', 'Decor:snag', 'Decor:bog-snag'})


FAIRY_SPRITE = 32
FAIRY_LEVEL = (2000, 368)                              # the width and height of a level
FAIRY_ROOMS = ((0, 640), (656, 736), (1392, 608))      # (start, width) of rooms in it, two of them off the 64 px grid


class SeenTopTest(unittest.TestCase):
    """The highest row the hero can see (FallingTrapLayout.seenTop, #981): the room's top only in a tall cave, the floor camera's top everywhere else."""
    TALL = 544            # room heights: the tall cave,
    ONE_SCREEN = 368      # a cave of one screen,
    SLACK_EDGE = 376      # the highest that is still one screen,
    OVER_THE_SLACK = 377  # the lowest that is tall
    FLOOR_CAMERA = {TALL: 184, ONE_SCREEN: 8, SLACK_EDGE: 16}   # the camera's top on the floor of each: its height less the view (360)
    ANYWHERE = (10, 10)

    @staticmethod
    def map_of(kind, height, cave):
        props = '<properties><property name="cave" value="true"/></properties>' if cave else ''
        return ET.fromstring(f'<map><objectgroup name="Rooms"><object type="{kind}" x="0" y="0" width="960" height="{height}">{props}</object></objectgroup></map>')

    def test_a_tall_cave_is_seen_from_its_top(self):
        self.assertEqual(0, gate.seen_top(self.map_of('SideRoom', self.TALL, True), *self.ANYWHERE))
        self.assertEqual(0, gate.seen_top(self.map_of('SideRoom', self.OVER_THE_SLACK, True), *self.ANYWHERE))
        self.assertEqual(0, gate.lip_top(self.map_of('SideRoom', self.TALL, True), self.ANYWHERE[0], 0))

    def test_a_cave_of_one_screen_and_a_room_that_is_not_a_cave_keep_the_floor_camera(self):
        for height in (self.ONE_SCREEN, self.SLACK_EDGE):
            self.assertEqual(self.FLOOR_CAMERA[height], gate.seen_top(self.map_of('SideRoom', height, True), *self.ANYWHERE), height)
        self.assertEqual(self.FLOOR_CAMERA[self.TALL], gate.seen_top(self.map_of('Room', self.TALL, False), *self.ANYWHERE), 'only a cave is tall')
        self.assertEqual(self.FLOOR_CAMERA[self.TALL], gate.lip_top(self.map_of('Room', self.TALL, False), self.ANYWHERE[0], 0))


class FairyTest(unittest.TestCase):
    """#338 (D82): the fairy has no placement; her frames and glints are swept over every map."""
    def test_the_fairy_constants_are_read_from_the_java(self):
        self.assertEqual(gate.FAIRY_SELF_RADIUS, FAIRY_SELF_RADIUS)
        self.assertEqual(gate.FAIRY_GLOW_PAD, FAIRY_GLOW_PAD)
        self.assertEqual(gate.FAIRY_BODY_FRAMES, FAIRY_BODY_FRAMES)

    def test_added_light_lifts_an_ink_edge_on_a_dark_ground(self):
        sprite = Image.new('RGBA', (DOT_SPRITE, DOT_SPRITE)); sprite.paste(Image.new('RGBA', DOT_SIZE, INK), DOT)
        light = Image.new('RGBA', (LIGHT_PATCH, LIGHT_PATCH), LIGHT_AQUA)
        dark = Image.new('RGBA', (DARK_GROUND, DARK_GROUND), DARK)
        bare = gate.swept_outline(gate.edge_pairs(sprite, None, 0, 0, 0), dark, *SWEEP, DOT_SPRITE)[0]
        lit = gate.swept_outline(gate.edge_pairs(sprite, light, -1, -1, 1.0), dark, *SWEEP, DOT_SPRITE)[0]
        self.assertLess(bare, INK_ON_DARK_MAX)
        self.assertGreater(lit, bare + LIGHT_LIFT_MIN)

    def test_a_room_with_its_own_map_is_swept_at_the_places_it_had_in_the_level(self):
        # #977: splitting a level must not move the grid, or the gate would judge other pixels than it did.
        step, size = gate.FAIRY_SWEEP[0], FAIRY_SPRITE

        def swept(start, width):
            root = ET.fromstring(f'<map><properties><property name="backdropx" type="int" value="{start}"/></properties></map>')
            scene = mock.Mock(root=root, size=(width, FAIRY_LEVEL[1]), strips={})
            scene.windows.return_value = []
            gate.swept_scene([], scene, *gate.FAIRY_SWEEP, size)
            return [start + call.args[1] for call in scene.windows.call_args_list]

        level = swept(0, FAIRY_LEVEL[0])
        self.assertEqual(level, list(range(0, FAIRY_LEVEL[0] - size, step)))
        for start, width in FAIRY_ROOMS:
            with self.subTest(start=start):
                self.assertEqual(swept(start, width), [x for x in level if start <= x < start + width - size])

    def test_the_fairy_without_her_light_would_fail_and_with_it_passes(self):
        # Over what the game draws behind her (#236: the scenery layers too). Her lit top edge (#236) carries her over the flat
        # colour and the tiles alone; over the layered forest-1 her ink half still needs her light (0.269 to 0.278 without it).
        # One map proves it: forest-1 is where her ink half needs her light. Every map with her light on is `validateContrast`'s.
        images = {path.stem: gate.Scene(path.stem, gate.tmx.read(path)) for path in gate.tmx.level_maps(FAIRY_MAP)}
        errors, report = gate.check_fairy(images)
        self.assertEqual(errors, [])
        self.assertEqual(len(report), gate.FAIRY_BODY_FRAMES + FAIRY_GLINTS)
        with mock.patch.object(gate, 'POOL_DIM', 0.0):  # her own light switched off
            errors, _ = gate.check_fairy(images)
        self.assertTrue(any('Fairy frame' in e for e in errors), 'her ink contour needs her light on dark tiles')



class BackgroundTest(unittest.TestCase):
    """D92: the gate measures over each map's own `background` property, the colour the game clears to."""

    def root(self, value=None):
        props = '' if value is None else f'<properties><property name="background" type="color" value="{value}"/></properties>'
        return ET.fromstring(f'<map>{props}</map>')

    def test_tiled_colours_parse_as_the_game_reads_them(self):
        self.assertEqual(gate.map_background(self.root('#ff4a92b8')), FOREST_BLUE[:gate.RGB])
        self.assertEqual(gate.map_background(self.root(NIGHT_HEX)), NIGHT)

    def test_a_missing_or_bad_background_fails(self):
        for value in (None, '#804a92b8', '#4a92b', 'blue', '#gg92b8'):
            with self.assertRaises(ValueError, msg=value):
                gate.map_background(self.root(value))

    def test_every_shipped_map_sets_its_background(self):
        for name in gate.MAPS:
            for path in gate.tmx.level_maps(name):
                gate.map_background(gate.tmx.read(path), name)

    def test_the_composite_is_the_colour_under_the_tiles(self):
        layer = Image.new('RGBA', (LAYER, LAYER)); layer.paste(INK, INK_BOX)
        image = gate.composite(layer, FOREST_BLUE[:gate.RGB])
        self.assertEqual(image.getpixel((0, 0)), FOREST_BLUE)
        self.assertEqual(image.getpixel(INK_AT), INK)


FOREST_1_MAP = 'forest-1'
FAR_FACTOR = 0.15          # the far layer's parallaxx in forest-1
HALF_SHIFT_CAMERA = 10     # 0.15 * 10 = 1.5: half up is 2
LOW_SHIFT_CAMERA = 3       # 0.15 * 3 = 0.45 -> 0
EXPECTED_HIGH_SHIFT = 2
VIEW_TOP = 8               # the steady camera top of a 368 px room
VIEW_BOTTOM = 368
VIEW_BOX = (0, VIEW_TOP, 640, VIEW_BOTTOM)
FAR_ROOM = 'forest-1-deadfall'
SAMPLE_Y = 100
PLAY_TILES = 20
SKIP_BOX = 40              # boxes across forest-1 for the empty-cell skip, off the tile grid
SKIP_STEP_X = 232
SKIP_STEP_Y = 56
SKIP_CELLS = 3             # a 3 x 3 cell test layer with one drawn pixel


class SceneryCompositeTest(unittest.TestCase):
    """#236: a sprite is measured over what the game draws behind it, scenery layers included."""
    def test_a_layer_trails_the_camera_by_its_factor_rounded_half_up(self):
        self.assertEqual(gate.shift(FAR_FACTOR, HALF_SHIFT_CAMERA), EXPECTED_HIGH_SHIFT)
        self.assertEqual(gate.shift(FAR_FACTOR, LOW_SHIFT_CAMERA), 0)

    def test_a_map_without_scenery_is_flat_colour_and_play_layer_only(self):
        root = ET.fromstring('<map width="40" height="23"><properties><property name="background" type="color" value="#ff4a92b8"/></properties>'
                             '<tileset firstgid="1" source="ForestTerrain.tsx"/><layer name="Background" width="40" height="23"><data encoding="csv">'
                             + ','.join(['23'] * BARE_COLUMNS + ['0'] * BARE_COLUMNS * (MAP_ROWS - 1)) + '</data></layer></map>')   # a fixture: every shipped map has scenery since #236
        scene = gate.Scene('bare', root)
        self.assertEqual(scene.layers, [])
        self.assertEqual(scene.cameras(0, 0, 1, gate.SCENERY_CAMERA_STEP), (None,))
        flat = gate.composite(gate.tile_layer(root)[0], gate.map_background(root))
        self.assertEqual(scene.backgrounds(VIEW_BOX, None)[0].tobytes(), flat.crop(VIEW_BOX).tobytes())

    def test_the_camera_range_stays_inside_the_room_and_on_screen(self):
        path = gate.tmx.room_file(FAR_ROOM)
        scene = gate.Scene(path.stem, gate.tmx.read(path))
        room = next(o for o in scene.root.iter('object') if o.get('type') == 'Room' and o.get('name') == FAR_ROOM)
        left, width = float(room.get('x')), float(room.get('width'))
        cameras = scene.cameras(left + SAMPLE_Y, SAMPLE_Y, gate.TILE, gate.SCENERY_CAMERA_STEP)
        self.assertGreaterEqual(min(cameras), left)
        self.assertLessEqual(max(cameras), left + max(width - gate.VIEW_WIDTH, 0))
        self.assertEqual(cameras, sorted(set(cameras)))

    def test_scenery_shows_through_the_play_layer_and_moves_with_the_camera(self):
        scene = gate.Scene(FOREST_1_MAP, first_map(FOREST_1_MAP))
        flat = gate.composite(scene.play, gate.map_background(scene.root, FOREST_1_MAP))
        first, second = (scene.backgrounds((cam, VIEW_TOP, cam + gate.VIEW_WIDTH, VIEW_BOTTOM), cam)[0] for cam in (0, PLAY_TILES * gate.TILE))
        self.assertNotEqual(first.tobytes(), flat.crop(VIEW_BOX).tobytes())
        self.assertNotEqual(first.tobytes(), second.tobytes())

    def test_skipping_empty_layer_cells_draws_the_same_background(self):
        scene = gate.Scene(FOREST_1_MAP, first_map(FOREST_1_MAP))
        boxes = [(x, y, x + SKIP_BOX, y + SKIP_BOX) for x in range(0, scene.size[0] - SKIP_BOX, SKIP_STEP_X)
                 for y in range(0, scene.size[1] - SKIP_BOX, SKIP_STEP_Y)]
        skipping = [image.tobytes() for box in boxes for image in scene.backgrounds(box, box[0])]
        with mock.patch.object(gate, 'draws_in', return_value=True):
            everything = [image.tobytes() for box in boxes for image in scene.backgrounds(box, box[0])]
        self.assertEqual(skipping, everything)

    def test_a_room_with_its_own_map_is_drawn_over_the_shared_backdrop_from_its_place(self):
        """#977: one period of each distant layer, seen from `backdropx`; a cave shows none of it, only the world's flat colour and its own rock."""
        import tempfile
        from pathlib import Path
        far = '<layer name="far" width="2" height="23" parallaxx="{}" parallaxy="0.5">{}<data encoding="csv">' + ',\n'.join(['23,25'] * MAP_ROWS) + '</data></layer>'
        empty = '<layer name="Background" width="60" height="23"><data encoding="csv">' + ','.join(['0'] * ROOM_COLUMNS * MAP_ROWS) + '</data></layer>'
        tileset = f'<tileset firstgid="1" source="{gate.ROOT}/assets/tiles/ForestTerrain.tsx"/>'
        room = ('<map width="60" height="23"><properties><property name="backdropx" type="int" value="{}"/></properties>' + tileset + empty
                + '<objectgroup name="Rooms"><object name="r" type="{}" x="0" y="0" width="960" height="368">{}</object></objectgroup></map>')
        cave = '<properties><property name="cave" type="bool" value="true"/></properties>'
        wrap = '<properties><property name="wrapx" type="float" value="32"/></properties>'
        with tempfile.TemporaryDirectory() as folder:
            def scene(name, text):
                (Path(folder) / f'{name}.tmx').write_text(text, encoding='utf-8')
                return gate.Scene(name, gate.tmx.read(Path(folder) / f'{name}.tmx'))
            (Path(folder) / 'backdrop.tmx').write_text('<map width="2" height="23"><properties><property name="background" type="color" value="#ff4a92b8"/></properties>'
                                                       + tileset + far.format(FAR_LAYER_FACTOR, wrap) + '</map>', encoding='utf-8')
            at_start, further, as_far = scene('a', room.format(0, 'Room', '')), scene('b', room.format(gate.TILE, 'Room', '')), scene('c', room.format(FURTHER_ON, 'Room', ''))
            box = (0, 0, gate.VIEW_WIDTH, ROOM_HEIGHT)
            first = at_start.backgrounds(box, 0)
            self.assertEqual(1, len(first), 'a layer that wraps and does not drift has one picture')
            self.assertEqual(0, sum(first[0].getpixel((x, VIEW_MIDDLE_Y)) == FOREST_BLUE for x in range(gate.VIEW_WIDTH)), 'the copies fill the view')
            self.assertNotEqual(first[0].tobytes(), further.backgrounds(box, 0)[0].tobytes())
            moved = at_start.backgrounds((FURTHER_ON, 0, FURTHER_ON + gate.VIEW_WIDTH, ROOM_HEIGHT), FURTHER_ON)
            self.assertEqual(moved[0].tobytes(), as_far.backgrounds(box, 0)[0].tobytes(), 'what the first room shows 320 px further on')
            self.assertEqual([], scene('d', room.format(0, 'SideRoom', cave)).layers)
            self.assertEqual(FOREST_BLUE, scene('d', room.format(0, 'SideRoom', cave)).flat)

    def test_only_a_box_touching_a_drawn_pixel_is_composited(self):
        image = Image.new('RGBA', (SKIP_CELLS * gate.TILE, SKIP_CELLS * gate.TILE))
        image.paste(INK, (gate.TILE, gate.TILE, gate.TILE + 1, gate.TILE + 1))  # a test fixture: cell (1, 1)'s first pixel
        drawn = gate.drawn_cells(image)
        self.assertTrue(gate.draws_in(drawn, gate.TILE - 1, gate.TILE - 1, gate.TILE + 1, gate.TILE + 1))
        self.assertFalse(gate.draws_in(drawn, 0, 0, gate.TILE, gate.TILE), 'a box ending where the cell starts')
        last, end = (SKIP_CELLS - 1) * gate.TILE, SKIP_CELLS * gate.TILE
        self.assertFalse(gate.draws_in(drawn, last, last, end, end), 'an empty cell')
        self.assertFalse(gate.draws_in(drawn, -end, -end, -gate.TILE, -gate.TILE), 'wholly off the layer')
        self.assertTrue(gate.draws_in(drawn, -gate.TILE, -gate.TILE, end + gate.TILE, end + gate.TILE))

    def test_a_map_without_a_background_layer_fails_loudly(self):
        root = ET.fromstring('<map width="1" height="1"><tileset firstgid="1" source="ForestTerrain.tsx"/>'
                             '<layer name="ground" width="1" height="1"><data encoding="csv">0</data></layer></map>')
        with self.assertRaises(ValueError):
            gate.tile_layer(root, 'broken')

    def test_the_sheet_columns_are_read_from_the_tileset(self):
        sheet, columns = gate.play_tileset(first_map(FOREST_1_MAP))
        self.assertEqual(sheet.name, 'ForestTerrain.png')
        self.assertEqual(columns, PLAY_TILES)

    def test_the_tile_scenery_report_skips_a_map_with_a_different_sheet(self):
        roots = gate.map_roots()
        reported, skipped = gate.tile_report(roots)
        self.assertEqual({name: sheet for name, sheet in skipped.items() if sheet != 'SwampTerrain.png'}, {},
                         'every forest map draws the terrain sheet that carries the props (#236); only the Swamp has a sheet of its own, with no prop on it')
        self.assertTrue(all(name.startswith('swamp-') for name in skipped), 'no forest map draws the sheet of the Swamp')
        self.assertTrue(reported)
        other = ET.fromstring('<map width="1" height="1"><tileset firstgid="1" source="parallax/forest-sky.tsx"/></map>')
        _, skipped = gate.tile_report({'other': other})
        self.assertEqual(skipped, {'other': 'forest-sky.png'})


if __name__ == '__main__':
    unittest.main()
