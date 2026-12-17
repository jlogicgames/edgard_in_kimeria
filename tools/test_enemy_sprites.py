import re
import unittest
from PIL import Image
import enemy_sprites as enemies
from forest_trap_sprites import parse
from sprite_layouts import ENEMY_SHEETS, ENEMY_IMAGES, WORLD_PALETTE_SIZE

ALPHA = 3
ROOT = enemies.ROOT
ATTACK_BOX_LEFT = 26  # RedMob.attackHitbox rect(26, 4, 6, 28): the whip's reach, x 26..32
LASH_TIP = (31, 14)  # the strike frame's lash tip, inside the attack box
REACH_CLEAR_LEFT = 28  # no frame but the strike and the recovery draws past x 28
BAT_BODY_TOP = 2  # Bat.hitbox rect(0, 2, 16, 13): y 2..15
COLORS_AND_FRAMES = slice(1, None)  # parse() returns (size, colours, frames)
FRAMES = 2
# The cells each entity reads (RedMob.java, Bat.java through Assets.animation: four frames a row, a fifth on the next row).
READ_CELLS = {
    'red-mob': {(c, r) for r in (1, 2, 4, 5) for c in range(4)} | {(0, 3), (1, 3)},  # (0, 3)-(1, 3): the notice (D173)
    'bat': {(c, r) for r in (0, 2) for c in range(4)} | {(0, 1), (0, 3)} | {(c, 4) for c in range(5)},  # (4, 4): the bat's body (D101)
    # Boss.java, the treant (D174): throne row 0 (4), walk and idle rows 1-2 (8 each), sweep, counter, recoil rows 3-5 (4 each),
    # death row 6 (6), rocks, roots and blow row 7 (7), lift row 8 (6), summon row 9 (3).
    'boss': ({(c, r) for r in (0, 3, 4, 5) for c in range(4)} | {(c, r) for r in (1, 2) for c in range(8)}
             | {(c, 6) for c in range(6)} | {(c, 7) for c in range(7)} | {(c, 8) for c in range(6)} | {(c, 9) for c in range(3)}),
    'yellow-mob': {(c, r) for r in (1, 4, 5) for c in range(4)} | {(0, 3), (1, 3)},
}
ENEMY_JAVA = ROOT / 'core/src/main/java/com/jlogicsoftware/kimeria/entity/enemy'
FLOOR_ROW = 31
# D10, measured per frame on the grid: the boxes are read from the Java source, so a changed box fails here too.
# The treant (D174): its trails, T and t, share the core's light colours under their own characters; the antlers and arm twigs
# lie outside the body box on purpose (a sword through the antlers does not hit), so the body test is about the trunk.
BOSS_TRAIL = set('Tt')
BOSS_CORE = set('YHR')  # the bright core (and the hurt core) under the head; the eyes lie above BOSS_HEAD_BOTTOM
BOSS_CORE_INSIDE = 0.9  # this share of it, at least, in the body box: lit leaves and highlights on the arm twigs lie outside
BOSS_HEAD_BOTTOM = 72
BOSS_FLOOR_ROW = 95
BOSS_LIVE = (tuple(f'throne{i}' for i in range(1, 4)) + tuple(f'walk{i}' for i in range(1, 9))
             + tuple(f'idle{i}' for i in range(1, 9)) + ('raise', 'cock', 'sweep', 'follow', 'warn1', 'warn2', 'counter1',
             'counter2', 'recoil1', 'recoil2', 'rocks1', 'rocks2', 'roots1', 'roots2', 'blow1', 'blow2', 'blow3')
             + tuple(f'lift{i}' for i in range(1, 7)) + ('summon1', 'summon2', 'summon3'))
BOSS_ACTIVE = {'sweep': 'NORMAL_BOX', 'counter1': 'COUNTER_BOX', 'counter2': 'COUNTER_BOX'}  # Boss.isAttackActive frames
BOSS_COUNTER_WINDUPS = ('warn1', 'warn2')  # the counter's tell: the eyes flare white (the normal attack's stay in the core's colour)
BOSS_NORMAL_WINDUPS = ('raise', 'cock')
BOSS_TRAIL_FRONT_SLACK = 1  # counter1 draws the arc's upper part, one column short of the full crescent's front
BOSS_BODY_FILL = 4
BOSS_SWEEP_HEIGHT = 12  # the sweep's box starts at most this far over the floor line: a jump clears it
BOSS_COUNTER_HEIGHT = 56  # the counter's box starts at least this far over it: a jump does not
BOSS_BLOW_COLOUR = 'b8bc00'  # the blow's yellow-green (D157), the core's Y  # the body box's rows from its top + this many to the floor each hold trunk pixels inside it
YELLOW_LIVE = ('idle1', 'idle2', 'idle3', 'idle4', 'run1', 'run2', 'run3', 'run4', 'notice1', 'notice2')


def walking_mob_box(name):
    """(x, y, w, h) of a box of both mobs, from the numbers `name`_X, _Y, _WIDTH and _HEIGHT of WalkingMob.java."""
    source = (ENEMY_JAVA / 'WalkingMob.java').read_text(encoding='utf-8')
    return tuple(int(re.search(rf'\b{name}_{side} = (\d+)\b', source).group(1)) for side in ('X', 'Y', 'WIDTH', 'HEIGHT'))


def java_box(java, name):
    """(x, y, w, h) of `name = Hitbox.rect(x, y, w, h)` in an enemy's Java source."""
    source = (ENEMY_JAVA / java).read_text(encoding='utf-8')
    return tuple(int(v) for v in re.search(name + r'\s*=\s*Hitbox\.rect\((\d+), (\d+), (\d+), (\d+)\)', source).groups())


def pixels(rows, chars=None, exclude=frozenset()):
    return [(x, y) for y, row in enumerate(rows) for x, c in enumerate(row)
            if c != '.' and c not in exclude and (chars is None or c in chars)]


def inside(point, box, margin=0):
    x, y = point
    left, top, width, height = box
    return left + margin <= x < left + width - margin and top + margin <= y < top + height


def cell(image, size, column, row):
    return image.crop((column * size[0], row * size[1], (column + 1) * size[0], (row + 1) * size[1]))


def opaque_rows(image):
    return [y for y in range(image.height) if any(image.getpixel((x, y))[ALPHA] for x in range(image.width))]


class EnemySpritesTest(unittest.TestCase):
    def test_the_shipped_sheets_are_the_exported_grids(self):
        for name, (sheet, _, size, _) in ENEMY_SHEETS.items():
            with self.subTest(name=name):
                shipped = Image.open(ROOT / f'assets/images/enemy/{sheet}.png')
                self.assertEqual(ENEMY_IMAGES[sheet], shipped.size)
                self.assertEqual('P', shipped.mode)
                self.assertLessEqual(len(shipped.getcolors()), WORLD_PALETTE_SIZE)
                self.assertEqual(enemies.sheet_image(name).tobytes(), shipped.convert('RGBA').tobytes(),
                                 f'run tools/enemy_sprites.py {name}')

    def test_every_cell_the_entity_reads_has_art_and_no_other_cell_does(self):
        for name, (_, size, sheet_size, cells) in ENEMY_SHEETS.items():
            with self.subTest(name=name):
                image = enemies.sheet_image(name)
                filled = {c for placed in cells.values() for c in placed}
                self.assertEqual(READ_CELLS[name], filled)
                for column in range(sheet_size[0] // size[0]):
                    for row in range(sheet_size[1] // size[1]):
                        has_art = bool(opaque_rows(cell(image, size, column, row)))
                        self.assertEqual((column, row) in filled, has_art, f'{name} cell {column},{row}')

    def test_the_red_mob_stands_on_its_floor_line_and_keeps_inside_its_body_box(self):
        _, size, _, cells = ENEMY_SHEETS['red-mob']
        image = enemies.sheet_image('red-mob')
        for frame, placed in cells.items():
            art = cell(image, size, *placed[0])
            with self.subTest(frame=frame):
                self.assertEqual(size[1] - 1, opaque_rows(art)[-1], 'feet, or the lying body, on the floor line (row 31)')
                body = art.crop((0, 0, ATTACK_BOX_LEFT, size[1]))  # left of the whip's attack box (x 26..32), the body hitbox x 6..26
                self.assertTrue(opaque_rows(body))

    def test_the_red_mob_whip_reaches_the_attack_box_only_in_the_strike(self):
        _, size, _, cells = ENEMY_SHEETS['red-mob']
        image = enemies.sheet_image('red-mob')
        strike = cell(image, size, *cells['strike'][0])
        self.assertTrue(strike.getpixel(LASH_TIP)[ALPHA], 'the lash tip at x 31, inside the attack box x 26..32')
        for frame in ('idle1', 'run1', 'windup1', 'windup2', 'notice1', 'notice2'):
            art = cell(image, size, *cells[frame][0])
            self.assertFalse(any(art.getpixel((x, y))[ALPHA] for x in range(REACH_CLEAR_LEFT, size[0]) for y in range(size[1])), frame)

    def test_the_bat_flaps_symmetrically_inside_its_body_box(self):
        _, size, _, cells = ENEMY_SHEETS['bat']
        image = enemies.sheet_image('bat')
        for frame in ('up', 'mid', 'level', 'down'):
            art = cell(image, size, *cells[frame][0])
            with self.subTest(frame=frame):
                rows = opaque_rows(art)
                self.assertGreaterEqual(rows[0], BAT_BODY_TOP)
                self.assertEqual(art.tobytes(), art.transpose(Image.Transpose.FLIP_LEFT_RIGHT).tobytes())

    def test_the_wind_up_and_death_flash_are_drawn_in_white(self):
        _, frames = parse(enemies.GRID_DIR / 'red-mob.grid')[COLORS_AND_FRAMES]
        drawn = dict(frames)
        self.assertTrue(any('W' in row for row in drawn['windup2']), 'the eyes flare in the wind-up')
        self.assertTrue(any('W' in row for row in drawn['flash']))
        bat = dict(parse(enemies.GRID_DIR / 'bat.grid')[FRAMES])
        self.assertTrue(any('W' in row for row in bat['flash']))


class BossAndYellowMobBoxesTest(unittest.TestCase):
    """D10 for the treant boss (D174) and the redrawn yellow mob: each box measured against the frames that draw it."""

    def setUp(self):
        self.boss = dict(parse(enemies.GRID_DIR / 'boss.grid')[FRAMES])
        self.yellow = dict(parse(enemies.GRID_DIR / 'yellow-mob.grid')[FRAMES])

    def test_the_treant_stands_on_its_floor_line_with_its_trunk_filling_the_body_box(self):
        hitbox = java_box('Boss.java', 'BODY_BOX')
        left, top, width, height = hitbox
        self.assertEqual(BOSS_FLOOR_ROW, top + height - 1, 'the body box ends on the floor line')
        for frame in BOSS_LIVE:
            rows = self.boss[frame]
            with self.subTest(frame=frame):
                self.assertEqual(BOSS_FLOOR_ROW, max(y for _, y in pixels(rows)), 'feet on the floor line')
                inner = {y for x, y in pixels(rows, exclude=BOSS_TRAIL) if inside((x, y), hitbox)}
                self.assertEqual(set(), set(range(top + BOSS_BODY_FILL, BOSS_FLOOR_ROW + 1)) - inner, 'a row of the box without trunk')
                core = [p for p in pixels(rows, BOSS_CORE) if p[1] >= BOSS_HEAD_BOTTOM]
                if core and not frame.startswith('throne'):  # the husk on the throne has no lit core; the glow now lives in the face (D203)
                    share = sum(1 for p in core if inside(p, hitbox)) / len(core)
                    self.assertGreaterEqual(share, BOSS_CORE_INSIDE, 'the core lies in the body box')

    def test_the_trails_lie_in_their_attack_box_and_reach_its_front_on_every_active_frame_only(self):
        hitbox = java_box('Boss.java', 'BODY_BOX')
        for frame, rows in self.boss.items():
            trail = pixels(rows, BOSS_TRAIL)
            with self.subTest(frame=frame):
                if frame not in BOSS_ACTIVE:
                    self.assertEqual([], trail, 'a trail only on a frame that hurts')
                    continue
                box = java_box('Boss.java', BOSS_ACTIVE[frame])
                # the front of the trail is the hit: it lies in the attack box; behind the box's left edge it is the swing's tail,
                # over the boss or trailing behind its legs (D203), and hurts nothing
                self.assertEqual([], [p for p in trail if not inside(p, box) and p[0] >= box[0]],
                                 'the trail lies in the attack box, or behind its left edge over and behind the boss')
                left, top, width, height = box
                self.assertLessEqual(left + width - 1 - max(x for x, _ in trail), BOSS_TRAIL_FRONT_SLACK, 'the trail reaches the box front')
                self.assertGreaterEqual(min(y for x, y in trail if inside((x, y), box)), top)

    def test_the_sweep_is_jumped_and_the_counter_is_not(self):
        sweep, counter = java_box('Boss.java', 'NORMAL_BOX'), java_box('Boss.java', 'COUNTER_BOX')
        self.assertGreaterEqual(sweep[1], BOSS_FLOOR_ROW - BOSS_SWEEP_HEIGHT, 'the sweep stays at the knees')
        self.assertLessEqual(counter[1], BOSS_FLOOR_ROW - BOSS_COUNTER_HEIGHT, 'the counter rises above a jumping hero')

    def test_the_two_boss_attacks_wind_up_apart(self):
        # The counter's wind-up flares the eyes white (the game tints them orange); the sweep's crouch keeps them in the core's colour.
        for frame in BOSS_NORMAL_WINDUPS:
            self.assertFalse(any('W' in row for row in self.boss[frame]), frame)
        for frame in BOSS_COUNTER_WINDUPS:
            self.assertTrue(any('W' in row for row in self.boss[frame][:BOSS_HEAD_BOTTOM]), frame)

    def test_the_boss_flash_is_the_recoil_silhouette(self):
        for recoil, flash in (('recoil1', 'flash1'), ('recoil2', 'flash2')):
            self.assertEqual(pixels(self.boss[recoil]), pixels(self.boss[flash]))
            self.assertEqual(set('W.'), {c for row in self.boss[flash] for c in row})

    def test_the_core_glows_in_the_blows_yellow_green(self):
        _, colors, _ = parse(enemies.GRID_DIR / 'boss.grid')
        self.assertEqual(tuple(bytes.fromhex(BOSS_BLOW_COLOUR)), colors['Y'], 'the blow\'s colour (D157)')

    def test_the_yellow_mob_lies_inside_its_body_hitbox_and_covers_its_hurtbox(self):
        hitbox, hurtbox = walking_mob_box('BODY'), walking_mob_box('HURT')
        for frame in YELLOW_LIVE:
            art = pixels(self.yellow[frame])
            with self.subTest(frame=frame):
                self.assertEqual([], [p for p in art if not inside(p, hitbox, 1) or p[1] < hitbox[1] + 1])
                self.assertEqual(FLOOR_ROW, max(y for _, y in art))
                # The lethal box never lies past the drawing: every row and every column of it holds art.
                left, top, width, height = hurtbox
                lethal = [p for p in art if inside(p, hurtbox)]
                self.assertEqual(set(range(top, top + height)), {y for _, y in lethal})
                self.assertEqual(set(range(left, left + width)), {x for x, _ in lethal})


if __name__ == '__main__':
    unittest.main()
