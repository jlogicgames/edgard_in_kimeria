"""Named native-art/export contracts; map tile dimensions are a separate source of data."""
WORLD_PALETTE_SIZE = 16
HUD_PALETTE_SIZE = 256
WORLD_PALETTE_BITS = 4
HUD_PALETTE_BITS = 8
ALPHA_THRESHOLD = 128
OPAQUE_ALPHA = 255
RGB_CHANNELS = 3
ALPHA_CHANNEL = RGB_CHANNELS
PALETTE_ENTRIES = 256
HUD_ICON_SIZE = (128, 128)
LEVER_FRAME_SIZE = 16
LEVER_FRAME_COUNT = 2
LADDER_FRAME_SIZE = 16
LADDER_FRAME_COUNT = 2
WALL_FRAME_SIZE = (48, 96)
PLATFORM_SIZE = (32, 16)
# The lift (#1221, D325): art/objects/escalator.grid, frame off -> GreyOff.png, on1..on8 -> GreyOn.png (one row); the 64 px lift is
# escalator-wide.grid -> GreyOffWide.png, GreyOnWide.png.
ESCALATOR_FRAME_SIZE = (32, 8)
ESCALATOR_WIDE_FRAME_SIZE = (64, 8)
ESCALATOR_ON_FRAMES = 8
ITEM_FRAME_SIZE = 16
ITEM_FRAME_COUNT = 2
ITEM_STRIP_SIZE = (ITEM_FRAME_SIZE * ITEM_FRAME_COUNT, ITEM_FRAME_SIZE)
ITEM_STRIPS = ('coin', 'bat', 'mushroom')  # the coin (#350) and the healer ingredients: two registered 16x16 frames each
HUD_ICONS = ('coin', 'bat', 'mushroom', 'fireball')
TOUCH_GLYPHS = ('sword', 'fireball', 'throw', 'empty')
# Light high-contrast touch controls (#226, D55): hand-drawn grids in art/hud/touch -> assets/images/HUD/touch.
TOUCH_CONTROL_SIZES = {'disc': (64, 64), 'disc-down': (64, 64), 'base': (64, 64), 'knob': (32, 32), 'knob-down': (32, 32),
                       'jump': (64, 64), 'jump-down': (64, 64), 'pause': (64, 64), 'pause-down': (64, 64),
                       'skip': (64, 64), 'skip-down': (64, 64), 'close': (64, 64), 'close-down': (64, 64), 'book-arrow': (14, 16),
                       # Action and Ranged button pictograms (#492, D138): full-width 64x64 faces, one pair per TouchGlyph.
                       **{f'{glyph}{suffix}': (64, 64) for glyph in TOUCH_GLYPHS for suffix in ('', '-down')},
                       # Touch tutorial art (#496, D139): the hand (idle and pressed), the amber chevron and the amber ring.
                       'hand': (32, 32), 'hand-down': (32, 32), 'chevron': (16, 16), 'ring': (64, 64),
                       # Rotate-the-phone prompt (#493, D140): the portrait phone code turns, and the amber curved arrow beside it.
                       'rotate-phone': (64, 64), 'rotate-arrow': (64, 64)}
TABLET_PIECE_SIZE = (16, 16)  # a piece of the healer's tablet (#994): art/objects/tablet-piece.grid, one frame
DEN_PIT_SIZE = (48, 64)  # the wolf den's pit (#995): art/objects/den-pit.grid, the inside of a 48 px wide, 64 px deep pit
WORLD_FRAMES = {'torch': (8, 16), 'stone': (8, 8), 'fireball': (16, 16)}
# The silver thread on death (#341, D81): art/objects/silver-thread.grid -> assets/images/objects/silver-thread.png,
# the 1x2 strand at (0, 0) and the 5x5 glint at (1, 0); exported exactly by tools/silver_thread_sprites.py.
SILVER_THREAD_SIZE = (6, 5)
WORLD_IMAGES = {**WORLD_FRAMES, 'lever': (LEVER_FRAME_SIZE * LEVER_FRAME_COUNT, LEVER_FRAME_SIZE),
                'ladder': (LADDER_FRAME_SIZE * LADDER_FRAME_COUNT, LADDER_FRAME_SIZE),
                'wall-gate': WALL_FRAME_SIZE, 'wall-gate-light': WALL_FRAME_SIZE, 'platform': PLATFORM_SIZE,
                'den-pit': DEN_PIT_SIZE,
                'tablet-piece': TABLET_PIECE_SIZE,
                'page': ITEM_STRIP_SIZE,  # the lore page (#777, D199): art/objects/page.grid, two registered 16x16 frames
                'GreyOff': ESCALATOR_FRAME_SIZE, 'GreyOn': (ESCALATOR_FRAME_SIZE[0] * ESCALATOR_ON_FRAMES, ESCALATOR_FRAME_SIZE[1]),
                'GreyOffWide': ESCALATOR_WIDE_FRAME_SIZE, 'GreyOnWide': (ESCALATOR_WIDE_FRAME_SIZE[0] * ESCALATOR_ON_FRAMES, ESCALATOR_WIDE_FRAME_SIZE[1]),
                **{name: ITEM_STRIP_SIZE for name in ITEM_STRIPS}}
# World objects retain transparent surroundings; alpha remains binary after export.
OPAQUE_WORLD_IMAGES = set()
# Forest trap sheets (#230): name -> (frame size, ordered frame names); horizontal strips, binary alpha.
FOREST_TRAP_SHEETS = {
    'stump': ((16, 16), ('idle1', 'idle2', 'idle3', 'idle4', 'windup1', 'windup2', 'windup3', 'spent')),
    'root': ((16, 24), ('idle1', 'idle2', 'idle3', 'idle4', 'windup1', 'windup2', 'windup3', 'spent')),
    'bomb': ((16, 16), ('idle1', 'idle2')),
    'blast': ((32, 32), tuple(f'blast{n}' for n in range(1, 13))),
    'thorn-root': ((16, 24), ('hidden', 'peek1', 'peek2', 'rising', 'up')),
    'thorn-tuft': ((16, 16), ('calm', 'bristle', 'spiked')),
    # #364 (D89): the creeping bramble; the clump at rest, its two rustle frames, the arm's two cane segments and its tip.
    'bramble': ((16, 24), ('rest', 'rustle1', 'rustle2', 'cane1', 'cane2', 'tip')),
    'branch': ((32, 16), ('resting', 'rustle', 'sag', 'falling')),
    'stone': ((16, 16), ('stone', 'cracked')),
    'shadow': ((24, 8), ('small', 'medium', 'large')),
    'stone-lip': ((24, 8), ('loose', 'broken')),  # #360: the stone's at-rest cue, the loose overhang over its start point
    # #945 (D220): the stone that strikes ahead: its claw of roots (with the stone, empty), the stone, the shards where it lands.
    'ahead-roots': ((32, 32), ('hung', 'broken')),
    'ahead-stone': ((16, 24), ('falling', 'landed')),
    'ahead-shards': ((32, 8), ('bed',)),
    # #1165 (D311): the watching crystal of the caves and its splinter.
    'crystal': ((32, 32), ('dark', 'kindle', 'rise', 'lit', 'shot', 'broken')),
    'crystal-splinter': ((8, 3), ('splinter', 'glint')),
    'puffball': ((16, 16), ('idle1', 'idle2', 'swell1', 'swell2', 'burst', 'spent')),
    'vine': ((24, 40), ('hang', 'swing-left', 'swing-right')),
    'log': ((32, 16), ('intact', 'crumble1', 'crumble2')),
    # #349 (D80): the branch skins. perch = the sound branch (a one-way Platform), rotten-perch = the rotten branch
    # (a FallingPlatform, frames as the log's); each with its copy for the left side of a trunk.
    'perch': ((32, 16), ('perch', 'perch-left')),
    'rotten-perch': ((32, 16), ('intact', 'crumble1', 'crumble2', 'intact-left', 'crumble1-left', 'crumble2-left')),
    # #295 phase 1: the two look-alike mushrooms; idle1..idle3 is the brightness-pulse idle, swell1/swell2 the D7 telegraph.
    'honey-fungus': ((24, 16), ('idle1', 'idle2', 'idle3', 'swell1', 'swell2', 'spent')),
    'false-honey-fungus': ((24, 16), ('idle1', 'idle2', 'idle3', 'swell1', 'swell2', 'spent')),
    # #363 (D88): the trip-line deadfall. The log (tied, strain and slip carry the lashing; swing; caught), the bough with
    # its knots and snag, the trip vine on the floor, and the rope strip the game stretches from knot to log.
    'deadfall': ((32, 16), ('tied', 'strain', 'slip', 'swing', 'caught')),
    'deadfall-bough': ((112, 24), ('bough',)),
    # #949 (D221): the bough a magpie sits on, its root at the left edge (mirrored for a trunk on the right).
    'magpie-bough': ((48, 10), ('bough',)),
    # #1166 (D313): the dripping stalactite of a cave: the growth (full, swelling, ripe, empty), its drop (running along the groove,
    # falling), the wet groove tiled under the ceiling and the stain on the floor.
    'dripstone': ((16, 24), ('full', 'swell', 'ripe', 'empty')),
    'drip': ((10, 10), ('run', 'fall')),
    'drip-groove': ((16, 4), ('groove',)),
    'drip-stain': ((24, 4), ('stain',)),
    # #956 (D251): the snare. rest: the bent tree, its taut cord and the loop on the floor; the tree frames are 24 wide (the picture is mirrored for a
    # right bend): whip, the tree in the middle of its spring, and up, the sprung tree; ring: the cord's ring round the hero's chest; stub: the cord's end
    # hanging from the sprung tip, loop after a stone and cut after a hero; cord: a one-row tile the game stretches down the cord, and its fray.
    'snare': ((40, 48), ('rest',)),
    'snare-tree': ((24, 120), ('whip', 'up')),
    'snare-ring': ((12, 6), ('ring',)),
    'snare-stub': ((12, 22), ('loop', 'cut')),
    'snare-cord': ((6, 1), ('cord', 'fray')),
    # #957 (D252): the bramble chase. chase-cane: the four canes its front is stacked from the same gone pale for the warning, and the resting canes (`stem` runs back into the wall behind `lash`); chase-inner: the same four in
    # the dark behind the front and the opaque dark tiled under them; chase-earth: the torn ground its resting canes reach, ending in a ridge.
    'chase-cane': ((48, 24), ('arch', 'lunge', 'low', 'fork', 'pale-arch', 'pale-lunge', 'pale-low', 'pale-fork', 'lash', 'stem')),
    'chase-inner': ((48, 24), ('arch', 'lunge', 'low', 'fork', 'fill')),
    'chase-earth': ((48, 10), ('line',)),
    # #955 (D250): the bough an owl sits on, its root at the left edge (mirrored for a trunk on the right).
    'owl-bough': ((48, 10), ('bough',)),
    'deadfall-vine': ((24, 8), ('taut', 'tugged', 'cut')),
    'deadfall-rope': ((1, 8), ('rope',)),
    # #951 (D221): the rolling trunk, seen end on: four frames of its turn (the pattern turns, the contour and the light stay) and its stake.
    'rolling-trunk': ((48, 48), ('turn1', 'turn2', 'turn3', 'turn4')),
    'rolling-trunk-stake': ((8, 24), ('whole', 'strain', 'snapped')),
    'rolling-trunk-lip': ((8, 4), ('left', 'right')),
    # #365 (D90): the hanging hive (bough drawn in) and its stinger curtain, a tile repeated down the lethal band.
    'hive': ((24, 32), ('rest', 'shake1', 'shake2', 'release', 'bare', 'falling', 'fallen')),
    'stingers': ((8, 16), ('fall1', 'fall2')),
    # #366 (D91): the ember fissure (a crust on the floor line with a glowing slit) and its jet, a tile repeated up the column
    # under a tip (top1/top2 use the upper 8 rows).
    'fissure': ((16, 12), ('rest1', 'rest2', 'warn1', 'warn2', 'vent', 'spent')),
    'ember-jet': ((8, 16), ('jet1', 'jet2', 'top1', 'top2')),
    # #561 (D128): the leg-hold trap, open at rest; the warning rattle, the snap, the shut jaws and the jaws lifting again.
    'leghold': ((32, 16), ('open', 'rattle1', 'rattle2', 'snap', 'shut', 'rearm')),
    # #562 (D129): the lance root (a burl on the floor line) and its shaft, a tile repeated up the column under a tip (top1/top2 use the upper 8 rows).
    'lance-root': ((16, 12), ('rest1', 'rest2', 'warn1', 'warn2', 'vent', 'spent')),
    'lance-shaft': ((8, 16), ('shaft1', 'shaft2', 'top1', 'top2')),
    # The Swamp's ground (docs/SWAMP_1.md): a piece of crust, a hummock, and the opaque surface and deep of the black water and the mire.
    'bog-crust': ((16, 16), ('intact', 'crack1', 'crack2')),
    'bog-hummock': ((48, 40), ('post',)),
    # #1267 (D350): the log the fern flower wakes and its wake; the flower, bud, opening and burning; a plank of the old footbridge.
    'bog-log': ((64, 16), ('log',)),
    'bog-wake': ((48, 6), ('wake1', 'wake2', 'wake3')),
    'fern-flower': ((32, 24), ('bud1', 'bud2', 'open1', 'open2', 'lit1', 'lit2')),
    'bog-plank': ((32, 16), ('intact', 'crumble1', 'crumble2')),
    # D348: the falling stone as a rotten bough: at its root (the lip's frames first, then the two halves of the warning), off its tree, and the chips where a leading one lands.
    'bough-joint': ((32, 16), ('rest', 'stub', 'crack', 'sag')),
    'bough': ((32, 16), ('fall', 'broken')),
    'bough-chips': ((32, 8), ('chips',)),
    # D355: the same bough out of the woven roof of a beaver's lodge, hanging straight down.
    'roof-bough-joint': ((32, 32), ('rest', 'stub', 'crack', 'sag')),
    'roof-bough': ((32, 32), ('fall', 'broken')),
    # D355: the rising water of a beaver's lodge: the plug in the back wall, the jet out of it, the line of an old flood.
    'lodge-plug': ((40, 40), ('whole', 'burst')),
    'lodge-jet': ((16, 32), ('jet1', 'jet2')),
    'lodge-tide': ((32, 8), ('dry', 'wet')),
    # The black water takes the hero (docs/SWAMP_1.md, "Drowning card"): the splash, and the rings round him and after him.
    'bog-splash': ((48, 28), ('strike', 'crown', 'burst', 'fall')),
    'bog-rings': ((64, 4), ('lap1', 'lap2', 'ring1', 'ring2', 'ring3', 'ring4')),
    'bog-water': ((16, 16), ('surface1', 'surface2', 'deep')),
    'bog-mire': ((16, 16), ('surface1', 'surface2', 'deep')),
}
FOREST_TRAP_FRAME_COUNTS = {name: len(frames) for name, (_, frames) in FOREST_TRAP_SHEETS.items()}
# Runtime exports are `assets/images/objects/trap-<name>.png`, one horizontal strip each.
WORLD_IMAGES.update({f'trap-{name}': (size[0] * len(frames), size[1])
                     for name, (size, frames) in FOREST_TRAP_SHEETS.items()})
# Decor sheets (#239 step 4): name -> (frame size, ordered frame names); runtime export `decor-<name>.png`, one horizontal strip.
DECOR_SHEETS = {
    'bush': ((32, 24), ('idle', 'brush1', 'brush2', 'settle')),
    'ledum': ((32, 24), ('idle', 'brush1', 'brush2', 'settle')),  # #781: the Swamp's bush, wild rosemary: the Forest's bush in the Swamp's palette, with umbels
    'cattail': ((32, 44), ('idle',)),  # #781: leans by entity.Sway, so one frame each
    'cotton-grass': ((28, 26), ('idle',)),
    'lily-pad': ((20, 4), ('flat',)),  # #781: what lies on the black water and rocks when it is struck
    'lily-pad-small': ((12, 3), ('flat',)),
    'duckweed': ((24, 2), ('flat',)),
    'flowers': ((24, 16), ('idle', 'brush1', 'brush2', 'settle')),  # #833: the harmless flower decoy, a honey-and-bone clump
    'flower-one': ((12, 16), ('idle', 'brush1', 'brush2', 'settle')),  # #840: one honey flower, beside the clump
    'flower-tall': ((12, 24), ('idle', 'brush1', 'brush2', 'settle')),  # #840: one tall bone flower on a long stem
    'flower-two': ((16, 16), ('idle', 'brush1', 'brush2', 'settle')),  # #840: two flowers, one honey and one bone, at different heights
    'vine': ((8, 40), ('hang',)),  # #239 step 5: the stone-linked HangingVine
    'lookalike': ((24, 16), ('static',)),  # #299: the static look-alike, one frame, never animated
    'trunk': ((28, 288), ('trunk',)),  # #349 (D80): the tree trunk behind the branches, one frame; 28 wide since D122
    'bridge-post': ((16, 96), ('bridge-post',)),  # D350: a post of the Swamp's old footbridge
    'lodge-heap': ((96, 64), ('lodge-heap',)),  # D355: the beaver's lodge from outside, the heap its portal stands on
    'bog-snag': ((28, 200), ('bog-snag',)),  # D348: the Swamp's dead tree, the snag in the Swamp's bark, for the rotten boughs
    'snag': ((28, 200), ('snag',)),  # D122: a dead tree's snapped trunk, for a branch whose tree must stop below the moon
    'crown-droop': ((208, 160), ('crown-droop',)),  # #635: the weeping crown, a curtain of strands longest at the sides
    'crown-broad': ((224, 128), ('crown-broad',)),  # #635: the broad dome, the trunk parting into limbs under it
    'crown-round': ((160, 144), ('crown-round',)),  # #635: the tall round crown, one limb showing (replaced #421's 96x40 crown)
    # #635 (D162): the same three crowns in the fine-clump style (round 3), the author keeps both styles
    'crown-droop-fine': ((208, 160), ('crown-droop-fine',)),
    'crown-broad-fine': ((224, 128), ('crown-broad-fine',)),
    'crown-round-fine': ((160, 144), ('crown-round-fine',)),
    'trunk-knot': ((28, 288), ('trunk-knot',)),  # #635: the second trunk, with a hollow and a burl
}
WORLD_IMAGES.update({f'decor-{name}': (size[0] * len(frames), size[1]) for name, (size, frames) in DECOR_SHEETS.items()})
# The shared pickup cue (#345): drawn by every Collectable (its light is the SoftGlowFx effect since #544, not a sheet); runtime export `pickup-<name>.png`, one horizontal strip.
PICKUP_SHEETS = {
    'sparkle': ((5, 5), ('grow', 'star', 'fade')),
}
WORLD_IMAGES.update({f'pickup-{name}': (size[0] * len(frames), size[1]) for name, (size, frames) in PICKUP_SHEETS.items()})
# The fairy helper (#338, D82): runtime export `fairy-<name>.png`, one horizontal strip; the order is FairyGuide's.
FAIRY_SHEETS = {
    'body': ((16, 16), ('idle1', 'idle2', 'idle3', 'idle4', 'fly1', 'fly2', 'point1', 'point2', 'point3',
                        'point1-left', 'point2-left', 'point3-left', 'appear1', 'appear2')),
    'glint': ((5, 5), ('big', 'small')),  # fairy dust at the selected target's corners
}
WORLD_IMAGES.update({f'fairy-{name}': (size[0] * len(frames), size[1]) for name, (size, frames) in FAIRY_SHEETS.items()})
# Forest monsters (#327, D100): runtime export `monster-<name>.png`, one horizontal strip; the order is the entity's.
MONSTER_SHEETS = {
    'beetle': ((24, 16), ('crawl1', 'crawl2', 'look', 'wiggle', 'crouch', 'air', 'brace', 'bright', 'white', 'dead')),
    'beetle-body': ((24, 16), ('body',)),  # D101: the dead frame, the body that stays; live palette and rim (D117)
    'spider': ((32, 16), ('crawl1', 'crawl2', 'rise', 'tap', 'crouch', 'leap', 'bite', 'recover', 'dead', 'hang', 'hangwind',
                       'silk')),  # #328 (D102); hang, hangwind and the thread tile silk #483 (D103)
    'spider-wall': ((16, 32), ('wall1', 'wall2', 'walltap')),  # #483 (D103): on a wall, head up, the wall on the right
    'spider-body': ((32, 16), ('body',)),  # D101: the spider's dead frame; live palette and rim (D117)
    'snail': ((24, 16), ('crawl1', 'crawl2', 'look', 'blink', 'draw', 'spit', 'rest', 'dead', 'gob')),  # #329 (D106); gob: two 8x8 frames
    'snail-body': ((24, 16), ('body',)),  # D101: the snail's dead frame, the empty shell; live palette and rim (D117)
    'hedgehog': ((24, 16), ('walk1', 'walk2', 'look', 'huff', 'curl1', 'curl2', 'ball1', 'ball2', 'open1', 'open2', 'sniff1', 'sniff2',
                         'dead')),  # D221, #950: soft (walk, look, huff, sniff), rolling up (curl), rolled up and lethal (ball), unrolling (open)
    'hedgehog-body': ((24, 16), ('body',)),  # D101: the hedgehog's dead frame, on its back, spines down; live palette and rim (D117)
    # #949 (D221): the magpie. toss1, toss2, catch: the play; cock, call: the notice; rear: the wind-up; throw; empty1, empty2: the reload;
    # fall: dropped; dead: lying with its wings open. Cell 12 is the cone (two 10x10 tumble frames at its top-left); its shadow is
    # the falling stone's `shadow` (D245).
    'magpie': ((32, 24), ('hold', 'toss1', 'toss2', 'catch', 'cock', 'call', 'rear', 'throw', 'empty1', 'empty2', 'fall', 'dead', 'cone')),
    'magpie-body': ((32, 24), ('body',)),  # D101: the magpie's dead frame, wings open; live palette and rim (D117)
    # #955 (D250): the owl. shut, lids, open: the clock (head to the front); look_shut, look_lids, look_open: the same with the head turned
    # to the hero (drawn facing right, mirrored for a hero on the left); dive1, dive2: the dive; fall: dropped; dead: lying with one wing spread.
    'owl': ((32, 32), ('shut', 'lids', 'open', 'look_shut', 'look_lids', 'look_open', 'dive1', 'dive2', 'fall', 'dead')),
    'owl-body': ((32, 32), ('body',)),  # D101: the owl's dead frame; live palette and rim (D117)
    'flying-beetle': ((40, 32), ('fly1', 'fly2', 'fly3', 'clap', 'tip', 'brace', 'bright', 'white', 'dive', 'dead')),  # #330 (D145)
    'flying-beetle-body': ((40, 32), ('body',)),  # D101: the flying beetle's dead frame; live palette and rim (D117)
    'wolf': ((48, 24), ('stand', 'trot1', 'trot2', 'alert', 'hackle', 'scrape', 'run1', 'run2', 'run3', 'run4', 'skid', 'crouch',
                     'lunge', 'bite', 'shake', 'bay', 'dead', 'read', 'coil', 'leap')),  # #331 (D115); read, coil, leap #525 (D158)
    'wolf-body': ((48, 24), ('body',)),  # D101: the wolf's dead frame, on its side; live palette and rim (D117)
    # The Swamp's frog and leech (docs/SWAMP_1.md); tongue: two 8x8 cells, the strap and the tip.
    'frog': ((24, 16), ('sit', 'swell', 'gape', 'lash', 'stun', 'rise', 'fall', 'dead', 'tongue')),
    'frog-body': ((24, 16), ('body',)),
    'leech': ((16, 8), ('crawl1', 'crawl2', 'dead')),
    'leech-body': ((16, 8), ('body',)),
    'mosquito': ((2, 1), ('dark1', 'dark2', 'fed1', 'fed2', 'dead', 'ember')),  # #645 (D151): one mosquito, a 1-2 px dot
}
WORLD_IMAGES.update({f'monster-{name}': (size[0] * len(frames), size[1]) for name, (size, frames) in MONSTER_SHEETS.items()})
# The inherited enemy sheets, redrawn as grids (2026-11-21): art/objects/enemy/<name>.grid -> assets/images/enemy/<sheet>.png,
# each frame in the cells the entity reads them from (Enemy.spriteAnimation -> Assets.animation: frame w x h cells from an
# origin, at most four a row, a fifth on the next row). name -> (sheet, frame size, sheet size, {frame: cells (column, row)}).
# A frame may fill several cells (the bat's RUN row repeats its flap); cells no animation reads stay empty.
ENEMY_SHEETS = {
    # RedMob: IDLE row 5, RUN row 1 (WALK slows it), NOTICE (0, 3)-(1, 3), ATTACK row 2 (two wind-up frames, the strike, the
    # recovery), HIT row 4.
    'red-mob': ('Mobs', (48, 32), (192, 448), {
        'idle1': ((0, 5),), 'idle2': ((1, 5),), 'idle3': ((2, 5),), 'idle4': ((3, 5),),
        'run1': ((0, 1),), 'run2': ((1, 1),), 'run3': ((2, 1),), 'run4': ((3, 1),),
        'windup1': ((0, 2),), 'windup2': ((1, 2),), 'strike': ((2, 2),), 'recover': ((3, 2),),
        'hit': ((0, 4),), 'flash': ((1, 4),), 'fall': ((2, 4),), 'down': ((3, 4),),
        'notice1': ((0, 3),), 'notice2': ((1, 3),)}),
    # Bat: IDLE five frames from (0, 0), RUN five from (0, 32) (the same flap), HIT four from (0, 64). The fifth frame of a
    # five-frame clip wraps to column 0 of the next row; column 4 is read only for `dead` (4, 4), the body (D101).
    'bat': ('Bat', (16, 16), (80, 80), {
        'up': ((0, 0), (0, 2)), 'mid': ((1, 0), (1, 2)), 'level': ((2, 0), (0, 1), (2, 2), (0, 3)), 'down': ((3, 0), (3, 2)),
        'flash': ((0, 4),), 'fold': ((1, 4),), 'tumble': ((2, 4),), 'drop': ((3, 4),), 'dead': ((4, 4),)}),
    # Boss, the treant (docs/BOSS.md, "Sheet inspection", #699, D174): 96x96 frames, eight a row. THRONE row 0, WALK row 1,
    # IDLE and RECOVERY row 2, NORMAL row 3, WARNING (0, 4)-(1, 4), COUNTER (2, 4)-(3, 4) with (3, 4) held through
    # COUNTER_RECOVERY, HURT row 5, DEAD row 6 (0-5), ROCKS (0, 7)-(1, 7), ROOTS (2, 7)-(3, 7), BLOW (4, 7)-(6, 7), LIFT row 8
    # (0-5), SUMMON row 9 (0-2, #713); no other cell is read.
    'boss': ('Boss', (96, 96), (768, 960), {
        'throne1': ((0, 0),), 'throne2': ((1, 0), (3, 0)), 'throne3': ((2, 0),),
        **{f'walk{i}': ((i - 1, 1),) for i in range(1, 9)},
        **{f'idle{i}': ((i - 1, 2),) for i in range(1, 9)},
        'raise': ((0, 3),), 'cock': ((1, 3),), 'sweep': ((2, 3),), 'follow': ((3, 3),),
        'warn1': ((0, 4),), 'warn2': ((1, 4),), 'counter1': ((2, 4),), 'counter2': ((3, 4),),
        'recoil1': ((0, 5),), 'flash1': ((1, 5),), 'recoil2': ((2, 5),), 'flash2': ((3, 5),),
        **{f'death{i}': ((i - 1, 6),) for i in range(1, 7)},
        'rocks1': ((0, 7),), 'rocks2': ((1, 7),), 'roots1': ((2, 7),), 'roots2': ((3, 7),),
        'blow1': ((4, 7),), 'blow2': ((5, 7),), 'blow3': ((6, 7),),
        **{f'lift{i}': ((i - 1, 8),) for i in range(1, 7)},
        'summon1': ((0, 9),), 'summon2': ((1, 9),), 'summon3': ((2, 9),)}),
    # YellowMob: IDLE row 5, RUN row 1 (WALK slows it), NOTICE (0, 3)-(1, 3), HIT row 4; the other cells are never read.
    'yellow-mob': ('yellow_mob', (48, 32), (192, 320), {
        'idle1': ((0, 5),), 'idle2': ((1, 5),), 'idle3': ((2, 5),), 'idle4': ((3, 5),),
        'run1': ((0, 1),), 'run2': ((1, 1),), 'run3': ((2, 1),), 'run4': ((3, 1),),
        'hit': ((0, 4),), 'flash': ((1, 4),), 'knees': ((2, 4),), 'down': ((3, 4),),
        'notice1': ((0, 3),), 'notice2': ((1, 3),)}),
}
ENEMY_IMAGES = {sheet: size for sheet, _, size, _ in ENEMY_SHEETS.values()}
# The dialogue screen (#337, D78): hand-drawn grids in art/ui/dialogue -> assets/images/ui/dialogue-<name>.png, one horizontal
# strip each; name -> (frame size, ordered frame names). The nine-patch insets are in HealerDialogueView.
DIALOGUE_SHEETS = {
    'window': ((32, 32), ('lit', 'dim')),
    'thread': ((188, 16), ('spread',)),
    'glint': ((13, 13), ('glint',)),
}
DIALOGUE_IMAGES = {name: (size[0] * len(frames), size[1]) for name, (size, frames) in DIALOGUE_SHEETS.items()}
# Frames with no transparent pixel (bands with an opaque fill); the rest keep binary alpha.
OPAQUE_DIALOGUE_IMAGES = {'window'}
# The boss health bar (#543): hand-drawn grids in art/ui/boss -> assets/images/ui/boss/<name>.png, one frame each; name -> size.
# BossHud draws the frame at (0, 0) and twelve segments in its well; the sizes are its FRAME_* and SEGMENT_* constants. The elixir
# (#847) is the 16 px icon beside the label (BossHud ELIXIR_SIZE, HealerDialogueView ELIXIR_ART), drawn untinted.
BOSS_HUD_SHEETS = {'frame': (224, 26), 'segment-filled': (14, 16), 'segment-empty': (14, 16), 'elixir': (16, 16)}
# The frame is a plate with an opaque well (no transparent pixel); the segments keep binary alpha.
OPAQUE_BOSS_HUD_IMAGES = {'frame'}
# The bar's layout, BossHud's SEGMENT_*, INSET_* and Boss.MAX_ENERGY: twelve slots at INSET + i * PITCH (width 14 + gap 3).
BOSS_HUD_SLOTS, BOSS_HUD_INSET, BOSS_HUD_PITCH = 12, (12, 5), 17
BOSS_HUD_WELL_MARGIN = 10  # the well starts this far from each side of the frame, past the end cap
# The tolerated gap in mean OKLab L between a filled and an empty segment; the pair it replaced measured 0.205.
BOSS_HUD_FILL_GAP_MIN = 0.2
# The Kimeria arms (#350, #416, D95): hand-drawn grid art/ui/arms/arms.grid -> assets/images/ui/kimeria-arms.png, one strip.
# Frame `lit` is the reference drawing art/heraldry/kimeria-arms.png; the others are the sun lighting up on the ending page.
ARMS_FRAME_SIZE = (24, 36)
ARMS_FRAMES = ('dark', 'ember', 'glow', 'kindle', 'lit', 'flare')
ARMS_IMAGE_SIZE = (ARMS_FRAME_SIZE[0] * len(ARMS_FRAMES), ARMS_FRAME_SIZE[1])
# The detailed arms (#824): the same heraldry as a hand-typed pixel-art shield, art/ui/loading/loading-shield.grid, one static,
# fully lit frame with binary alpha (checked by tools/loading_shield.py). It is not shipped on its own: it lies on the closed book.
# The palette limit counts the transparent entry.
LOADING_SHIELD_SIZE = (58, 92)
LOADING_SHIELD_PALETTE_SIZE = WORLD_PALETTE_SIZE
# The closed book (#921, #903, D217): one opaque picture composed by tools/book_cover.py at the game's own 640x360 scale ->
# assets/images/ui/book-cover.png, drawn at (188, 10) by ui.BookCover. The double frame lies BOOK_COVER_FRAME_INSET px inside the
# leather; the arms are the grid above at a whole-number scale.
BOOK_COVER_SIZE = (264, 316)
BOOK_COVER_AT = (188, 10)  # on the 640x360 screen: centred, above the line of "Play"
BOOK_COVER_FRAME_INSET = 16
BOOK_COVER_FRAME_NINE_INSET = 3
BOOK_COVER_SHIELD_SCALE = 2
BOOK_COVER_SHIELD_AT = (74, 42)
# The ink line under the chosen row of a book page (#903): art/ui/book/ink-line.grid -> assets/images/ui/book-ink-line.png.
BOOK_INK_LINE_SIZE = (8, 1)
# The ink frame round the active hand's table: art/ui/book/ink-frame.grid -> assets/images/ui/book-ink-frame.png, a nine-patch.
BOOK_INK_FRAME_SIZE = (24, 24)
# The little reader (#904, D217): the child's red-pencil drawings, art/ui/book/child/<name>.grid -> assets/images/ui/child-<name>.png,
# copied as typed by tools/child_drawings.py; name -> grid size. `ui.ChildMarks` draws them at whole-number scales.
CHILD_DRAWINGS = {'sun': (25, 25), 'knight': (29, 36), 'knight-small': (25, 26), 'witch': (25, 30), 'dead': (56, 27),
                  'guardian': (37, 37), 'scribbles': (48, 34)}
# The inside of the back cover: one opaque leaf -> assets/images/ui/book-endpaper.png, drawn over the right leaf. Boxes are
# (x0, y0, x1, y1) in the leaf, Y down; `ui.Endpaper` writes the card's words at the same places. The card's foot lies under the
# pocket.
ENDPAPER_CARD = (32, 40, 160, 180)
ENDPAPER_RULE_X = (44, 148)
ENDPAPER_RULES_Y = (112, 134, 156)
ENDPAPER_POCKET = (20, 176, 172, 261)
# The little reader's chalk on the bare board of the binding (#1289), art/ui/book/chalk/<name>.grid: name -> (x, y, scale) in the
# right leaf. Both pictures of the board carry it, under the torn last leaf and under the library card, which covers the sun whole.
BOARD_CHALK = {'brother': (194, 22, 2), 'sister': (208, 110, 2), 'dog': (200, 206, 2), 'sun': (72, 84, 3)}
# The app icon (#785, D187): the Kimeria shield with the sun on every platform. Sources: the hand-drawn 16 px mark in
# art/icon/icon.grid (frame `small`) and the arms' own shield, the rows of art/heraldry/kimeria-arms.png from ICON_SHIELD_TOP down
# (the crown left off). tools/icon_sprites.py exports every icon as a whole-number nearest scale of one of the two.
ICON_SMALL_SIZE = 16
ICON_SHIELD_TOP = 8
# canvas side -> (source, whole-number scale): `small` is the 16 px mark, `shield` the arms' shield. Transparent canvases: favicon, window icons and installers.
ICON_RENDERS = {16: ('small', 1), 32: ('shield', 1), 64: ('shield', 2), 128: ('shield', 4), 256: ('shield', 8),
                512: ('shield', 16), 1024: ('shield', 32)}
# The square tiles (the web icons and the Android launcher art): the dark square the launcher background also has, with the
# shield small enough for Android's round mask (ICON_SAFE_DIAMETER of ICON_ART_DIAMETER of the art stays visible).
ICON_BACKGROUND = (0x14, 0x14, 0x18)
ICON_TILES = {'icon-512.png': (512, 12), 'apple-touch-icon.png': (180, 5)}
ICON_ART_DIAMETER, ICON_SAFE_DIAMETER = 72, 66
ICON_FAVICON_SIZES = (16, 32)
ICON_WINDOW_SIZES = (16, 32, 64, 128, 256)
ICON_ICO_SIZES = (16, 32, 64, 128, 256)
ICON_ICNS_TYPES = {16: b'icp4', 32: b'icp5', 64: b'icp6', 128: b'ic07', 256: b'ic08', 512: b'ic09', 1024: b'ic10'}
ICON_PACKAGING_PNG_SIZE = 512
# The hero (#706, D168): Hero Knight 2 (CC0) recoloured to Edgard and its missing clips built from its parts
# (tools/hero_sprites.py) -> three sheets of 80x64 cells, one clip per row, feet on the last row, the body axis between
# columns 39 and 40. The left sheet is the exact mirror of the right one (Katana Zero style: the sword changes hands).
HERO_FRAME_WIDTH, HERO_FRAME_HEIGHT = 80, 64
HERO_CLIPS = (('idle', 11), ('run', 8), ('jump', 4), ('fall', 4), ('attack', 6), ('hit', 2), ('disappear', 4),
              # drawn over the states by Player: carrying (the object in the free hand), the throw, the landing squat, and
              # #341's thread pull (tug, lift, land)
              ('carry_idle', 11), ('carry_run', 8), ('carry_jump', 4), ('carry_fall', 4), ('throw', 3), ('land', 1),
              ('pull', 3),
              # #956 (D251): hanging in a snare's loop, the pack's fall frames 0 and 2
              ('hang', 2),
              # the Swamp's black water takes him: both arms flung up, then one hand reaching and the other slapping, by turns
              ('drown', 3))
HERO_LADDER_CLIPS = (('up', 4), ('down', 4), ('hold', 1))  # back view, used by both facings
HERO_SHEETS = {'right': HERO_CLIPS, 'left': HERO_CLIPS, 'ladder': HERO_LADDER_CLIPS}
HERO_IMAGES = {name: (HERO_FRAME_WIDTH * max(count for _, count in clips), HERO_FRAME_HEIGHT * len(clips))
               for name, clips in HERO_SHEETS.items()}
# The intro book (#536, D133): hand-drawn grids in art/ui/intro-book composed (placed, tiled, nine-patched, mirrored: no drawing)
# by tools/intro_book_sprites.py into two opaque indexed images: the whole book on black, and the two leaves side by side
# (the leaf in flight). Geometry in screen pixels, Y down; `ui.IntroBook` repeats it.
INTRO_BOOK_SCREEN = (640, 360)
INTRO_BOOK_COVER = (16, 10, 624, 326)  # x0, y0, x1, y1
INTRO_BOOK_LEAF_LEFT = (30, 20, 320, 318)
INTRO_BOOK_LEAF_RIGHT = (320, 20, 610, 318)
INTRO_BOOK_LEAF_SIZE = (INTRO_BOOK_LEAF_LEFT[2] - INTRO_BOOK_LEAF_LEFT[0], INTRO_BOOK_LEAF_LEFT[3] - INTRO_BOOK_LEAF_LEFT[1])
INTRO_BOOK_LEAF_ORIGIN_LEFT = INTRO_BOOK_LEAF_LEFT[:2]
INTRO_BOOK_LEAF_ORIGIN_RIGHT = INTRO_BOOK_LEAF_RIGHT[:2]
INTRO_BOOK_LEAF_CENTER_X = (INTRO_BOOK_LEAF_LEFT[0] + INTRO_BOOK_LEAF_LEFT[2]) // 2, (INTRO_BOOK_LEAF_RIGHT[0] + INTRO_BOOK_LEAF_RIGHT[2]) // 2
INTRO_BOOK_IMAGES = {'intro-book': INTRO_BOOK_SCREEN,
                     'intro-leaves': (INTRO_BOOK_LEAF_SIZE[0] * 2, INTRO_BOOK_LEAF_SIZE[1]),
                     'intro-torn-leaves': (INTRO_BOOK_LEAF_SIZE[0] * 2, INTRO_BOOK_LEAF_SIZE[1]),  # D200 (#821): the torn-out left leaf and right leaf, side by side
                     'intro-torn-last-leaf': INTRO_BOOK_LEAF_SIZE}  # #1288: the book's last leaf, a right one, torn out of the bare binding
# The scenery and foreground sheets of the Forest (D108, D120, D143) and the Swamp (#781): grids in art/parallax/<set>, exported by tools/parallax_sprites.py,
# installed by tools/parallax_game.py -> assets/images/parallax/<set>-<name>.png; name -> sheet size. Every PNG in that folder is
# in one of two categories (docs/ART_DIRECTION.md, "Pixel defocus is a new category"). Neither takes the world palette limit.
PARALLAX_IMAGE_DIR = 'assets/images/parallax'
# Scenery layers: indexed, binary alpha; the dithered gradients use as many colours as they need.
PARALLAX_LAYER_SHEETS = {'forest-sky': (256, 32), 'forest-far': (256, 544), 'forest-grove': (256, 912), 'forest-mid': (256, 1600),
                         'forest-floor': (256, 64),
                         'swamp-plants': (256, 80), 'swamp-floor': (256, 64), 'swamp-haze': (256, 448), 'swamp-far': (256, 1088), 'swamp-mid': (256, 2048), 'swamp-mirror': (256, 448), 'swamp-hills': (256, 640), 'swamp-thicket': (256, 976),
                         'shared-stars': (256, 624), 'shared-clouds': (256, 192),
                         'swamp-clouds-high': (256, 192), 'swamp-clouds-mid': (256, 192), 'swamp-clouds-low': (256, 192)}
# Depth of field and light, not objects: 8-bit RGBA with partial alpha (the foreground's fringe, the moon's glow,
# and the cave's shade and light (#873): flat translucent colours for its grain, cracks, stones and far rock, laid over a gradient
# so that one drawing takes the value of the height it lies at; its pixels stay crisp, nothing is blurred; the Swamp's shade over its sky,
# its mist, and the ripples on its water).
PARALLAX_SOFT_SHEETS = {'forest-fg': (896, 1632), 'swamp-fg': (896, 1408), 'shared-moon': (256, 128), 'forest-cave': (256, 784), 'forest-cave-hive': (256, 832), 'forest-cave-burrow': (256, 800), 'forest-cave-combs': (256, 800), 'forest-cave-copse': (256, 848), 'forest-cave-fork': (256, 800), 'forest-cave-logs': (256, 800), 'forest-cave-noose': (256, 864), 'forest-cave-pale': (256, 800), 'forest-cave-roots': (256, 800), 'forest-cave-ruts': (256, 816), 'forest-cave-scar': (256, 864), 'forest-cave-thicket': (256, 880), 'forest-cave-tree': (256, 864), 'forest-cave-tumble': (256, 800), 'forest-cave-verge': (256, 800), 'forest-cave-weir': (256, 896), 'forest-den': (256, 320), 'forest-den-midges': (256, 512), 'forest-den-teeth': (256, 368),
                        'swamp-sky': (256, 64), 'swamp-moon': (256, 128), 'swamp-water': (256, 240), 'swamp-boughs': (896, 624), 'swamp-lodge': (256, 384)}
PARALLAX_MAX_SIDE = 2048  # a texture the web build can hold

# The map of Kimeria in the book (D318), exported by tools/world_map.py. The spread is the painting multiplied over the book's two
# leaves at twice their size (opaque true colour: washes this wide band in 256 colours); the marks and the figure are soft-alpha
# cut-outs at three times the size they are drawn at. Sizes in screen px of the 640x360 picture unless a scale is named.
MAP_SPREAD_AT = (30, 20)
MAP_SPREAD_SCALE = 2
MAP_SPREAD_IMAGE_SIZE = (580 * MAP_SPREAD_SCALE, 298 * MAP_SPREAD_SCALE)
MAP_MARK_SCALE = 3
# name -> drawn size, in the order of marks-master.png: two rows of three.
MAP_MARK_CELLS = (('stone', (17, 11)), ('stone-glow', (17, 11)), ('cross', (17, 13)), ('dot-red', (5, 4)), ('dot-ink', (5, 4)),
                  ('arms', (24, 36)), ('ribbon', (165, 50)))  # the title's ribbon comes from a master of its own
# Where the clear middle of the ribbon lies in its cell, and how far under the top of its capitals the middle of the title lies, px
# (the dot of an i rises 2 px over the capitals, a descender goes 2 px under them).
MAP_RIBBON_CLEAR_CENTRE = (82, 23)
MAP_TITLE_MIDDLE = 10
MAP_MARK_GAP = 2  # image px of clear ground between two cells, so that Linear filtering takes nothing from a neighbour
MAP_MARKS_IMAGE_SIZE = (sum(w for _, (w, _h) in MAP_MARK_CELLS) * MAP_MARK_SCALE + MAP_MARK_GAP * (len(MAP_MARK_CELLS) - 1),
                        max(h for _, (_w, h) in MAP_MARK_CELLS) * MAP_MARK_SCALE)
MAP_EDGARD_SIZE = (24, 36)
MAP_EDGARD_IMAGE_SIZE = (MAP_EDGARD_SIZE[0] * MAP_MARK_SCALE, MAP_EDGARD_SIZE[1] * MAP_MARK_SCALE)
MAP_BOSS_SIZE = (48, 64)  # a land's boss, a paper figure as Edgard (D319)
MAP_BOSS_IMAGE_SIZE = (MAP_BOSS_SIZE[0] * MAP_MARK_SCALE, MAP_BOSS_SIZE[1] * MAP_MARK_SCALE)
MAP_IMAGE_DIR = 'assets/images/ui/map'
MAP_DOT_STEP = 9  # px between two dots of the road
MAP_DOT_CLEAR = 10  # px of road left without dots round each stop, where its stone lies
# The paper cut-outs of the book (D318): the healer's ingredients and elixir in a row, and his fairy, each centred in a square cell.
# The cell is twice the 48 px the items and the fairy are drawn at.
BOOK_CUTOUT_ITEMS = ('bat', 'mushroom', 'coin', 'elixir')  # in the order of the sheet's cells
BOOK_CUTOUT_CELL, BOOK_CUTOUT_GAP = 96, 2
BOOK_CUTOUT_ITEMS_IMAGE_SIZE = (len(BOOK_CUTOUT_ITEMS) * BOOK_CUTOUT_CELL + (len(BOOK_CUTOUT_ITEMS) - 1) * BOOK_CUTOUT_GAP, BOOK_CUTOUT_CELL)
BOOK_CUTOUT_FAIRY_IMAGE_SIZE = (BOOK_CUTOUT_CELL, BOOK_CUTOUT_CELL)
BOOK_CUTOUT_IMAGE_DIR = 'assets/images/ui/cutouts'
