package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** Native artwork formats. These frame dimensions are independent of TMX tile dimensions. */
public final class SpriteSheets {
    public static final Sheet STONE = new Sheet("images/objects/stone.png", 8, 8);
    public static final Sheet TORCH = new Sheet("images/objects/torch.png", 8, 16);
    public static final Sheet FIREBALL = new Sheet("images/objects/fireball.png", 16, 16);
    public static final Sheet LEVER = new Sheet("images/objects/lever.png", 16, 16);
    public static final Sheet LADDER = new Sheet("images/objects/ladder.png", 16, 16);
    public static final Sheet PLATFORM = new Sheet("images/objects/platform.png", 32, 16);
    public static final Sheet WALL = new Sheet("images/objects/wall-gate.png", 48, 96);
    /** The grooves of {@link #WALL}, alight while it moves (D332). */
    public static final Sheet WALL_LIGHT = new Sheet("images/objects/wall-gate-light.png", 48, 96);
    // Forest trap sprites (#230): authored and validated, not drawn by any code yet. Frame order: tools/sprite_layouts.py FOREST_TRAP_SHEETS.
    public static final Sheet TRAP_STUMP = new Sheet("images/objects/trap-stump.png", 16, 16);
    public static final Sheet TRAP_ROOT = new Sheet("images/objects/trap-root.png", 16, 24);
    public static final Sheet TRAP_BOMB = new Sheet("images/objects/trap-bomb.png", 16, 16);
    public static final Sheet TRAP_BLAST = new Sheet("images/objects/trap-blast.png", 32, 32);
    public static final Sheet TRAP_THORN_ROOT = new Sheet("images/objects/trap-thorn-root.png", 16, 24);
    public static final Sheet TRAP_THORN_TUFT = new Sheet("images/objects/trap-thorn-tuft.png", 16, 16);
    public static final Sheet TRAP_BRANCH = new Sheet("images/objects/trap-branch.png", 32, 16);
    public static final Sheet TRAP_STONE = new Sheet("images/objects/trap-stone.png", 16, 16);
    public static final Sheet TRAP_SHADOW = new Sheet("images/objects/trap-shadow.png", 24, 8);
    // The watching crystal (#1165): dark, kindle, rise, lit, shot, broken; its splinter and its glint.
    public static final Sheet TRAP_CRYSTAL = new Sheet("images/objects/trap-crystal.png", 32, 32);
    public static final Sheet TRAP_CRYSTAL_SPLINTER = new Sheet("images/objects/trap-crystal-splinter.png", 8, 3);
    // The falling stone's at-rest cue (#360): loose, broken.
    public static final Sheet TRAP_STONE_LIP = new Sheet("images/objects/trap-stone-lip.png", 24, 8);
    // The stone that strikes ahead (#945): its roots (hung, broken), the stone (falling, landed), the shards where it lands.
    public static final Sheet TRAP_AHEAD_ROOTS = new Sheet("images/objects/trap-ahead-roots.png", 32, 32);
    public static final Sheet TRAP_AHEAD_STONE = new Sheet("images/objects/trap-ahead-stone.png", 16, 24);
    public static final Sheet TRAP_AHEAD_SHARDS = new Sheet("images/objects/trap-ahead-shards.png", 32, 8);
    public static final Sheet TRAP_BRAMBLE = new Sheet("images/objects/trap-bramble.png", 16, 24);
    public static final Sheet TRAP_PUFFBALL = new Sheet("images/objects/trap-puffball.png", 16, 16);
    // The hanging hive (#365, D90): rest, shake1, shake2, release, bare, falling, fallen; its stinger curtain tile (fall1, fall2).
    public static final Sheet TRAP_HIVE = new Sheet("images/objects/trap-hive.png", 24, 32);
    public static final Sheet TRAP_STINGERS = new Sheet("images/objects/trap-stingers.png", 8, 16);
    // The ember fissure (#366, D91): rest1, rest2, warn1, warn2, vent, spent; its jet column tile (jet1, jet2) and tip (top1, top2).
    public static final Sheet TRAP_FISSURE = new Sheet("images/objects/trap-fissure.png", 16, 12);
    public static final Sheet TRAP_EMBER_JET = new Sheet("images/objects/trap-ember-jet.png", 8, 16);
    // The leg-hold trap (#561, D128): open, rattle1, rattle2, snap, shut, rearm. The lance root (#562, D129): the fissure's frames, its shaft tile and tip.
    public static final Sheet TRAP_LEGHOLD = new Sheet("images/objects/trap-leghold.png", 32, 16);
    public static final Sheet TRAP_LANCE_ROOT = new Sheet("images/objects/trap-lance-root.png", 16, 12);
    public static final Sheet TRAP_LANCE_SHAFT = new Sheet("images/objects/trap-lance-shaft.png", 8, 16);
    public static final Sheet TRAP_VINE = new Sheet("images/objects/trap-vine.png", 24, 40);
    // The rotten bough (D348), the falling stone's Swamp skin: at its root, off its tree, and the chips where a leading one lands.
    public static final Sheet TRAP_BOUGH_JOINT = new Sheet("images/objects/trap-bough-joint.png", 32, 16);
    public static final Sheet TRAP_BOUGH = new Sheet("images/objects/trap-bough.png", 32, 16);
    public static final Sheet TRAP_BOUGH_CHIPS = new Sheet("images/objects/trap-bough-chips.png", 32, 8);
    // A beaver's lodge (D355): the bough in its roof (rest, stub, crack, sag), the same off it (fall, broken), the plug of its rising water (whole, burst), the jet, the mark (dry, wet).
    public static final Sheet TRAP_ROOF_BOUGH_JOINT = new Sheet("images/objects/trap-roof-bough-joint.png", 32, 32);
    public static final Sheet TRAP_ROOF_BOUGH = new Sheet("images/objects/trap-roof-bough.png", 32, 32);
    public static final Sheet LODGE_PLUG = new Sheet("images/objects/trap-lodge-plug.png", 40, 40);
    public static final Sheet LODGE_JET = new Sheet("images/objects/trap-lodge-jet.png", 16, 32);
    public static final Sheet LODGE_TIDE = new Sheet("images/objects/trap-lodge-tide.png", 32, 8);
    // The log a fern flower wakes, its wake, the footbridge's plank, and the flower: two buds, two opening, two burning (D350).
    public static final Sheet BOG_LOG = new Sheet("images/objects/trap-bog-log.png", 64, 16);
    public static final Sheet BOG_WAKE = new Sheet("images/objects/trap-bog-wake.png", 48, 6);
    public static final int BOG_WAKE_FRAMES = 3;
    public static final Sheet BOG_PLANK = new Sheet("images/objects/trap-bog-plank.png", 32, 16);
    public static final Sheet FERN_FLOWER = new Sheet("images/objects/trap-fern-flower.png", 32, 24);
    // The Swamp's ground (docs/SWAMP_1.md): intact, crack1, crack2; the post; surface1, surface2, deep, twice.
    public static final Sheet BOG_CRUST = new Sheet("images/objects/trap-bog-crust.png", 16, 16);
    public static final Sheet BOG_HUMMOCK = new Sheet("images/objects/trap-bog-hummock.png", 48, 40);
    public static final Sheet BOG_WATER = new Sheet("images/objects/trap-bog-water.png", 16, 16);
    public static final Sheet BOG_MIRE = new Sheet("images/objects/trap-bog-mire.png", 16, 16);
    // The black water takes the hero: strike, crown, burst, fall; lap1, lap2, ring1 to ring4 (docs/SWAMP_1.md, "Drowning card").
    public static final Sheet BOG_SPLASH = new Sheet("images/objects/trap-bog-splash.png", 48, 28);
    public static final Sheet BOG_RINGS = new Sheet("images/objects/trap-bog-rings.png", 64, 4);
    public static final Sheet TRAP_LOG = new Sheet("images/objects/trap-log.png", 32, 16);
    // Tree branches (#349, D80): perch, perch-left (the sound branch); intact, crumble1, crumble2 and their -left copies (the rotten branch).
    public static final Sheet TRAP_PERCH = new Sheet("images/objects/trap-perch.png", 32, 16);
    public static final Sheet TRAP_ROTTEN_PERCH = new Sheet("images/objects/trap-rotten-perch.png", 32, 16);
    // The trip-line deadfall (#363, D88): the log (tied, strain, slip, swing, caught), the bough, the trip vine (taut, tugged, cut), the rope strip.
    public static final Sheet TRAP_DEADFALL = new Sheet("images/objects/trap-deadfall.png", 32, 16);
    public static final Sheet TRAP_DEADFALL_BOUGH = new Sheet("images/objects/trap-deadfall-bough.png", 112, 24);
    public static final Sheet TRAP_DEADFALL_VINE = new Sheet("images/objects/trap-deadfall-vine.png", 24, 8);
    public static final Sheet TRAP_DEADFALL_ROPE = new Sheet("images/objects/trap-deadfall-rope.png", 1, 8);
    // The rolling trunk (#951, D221): the trunk seen end on, four frames of its turn with the light kept in place (48x48), and its stake (whole, strained, snapped; 8x24).
    public static final Sheet TRAP_ROLLING_TRUNK = new Sheet("images/objects/trap-rolling-trunk.png", 48, 48);
    public static final Sheet TRAP_ROLLING_TRUNK_STAKE = new Sheet("images/objects/trap-rolling-trunk-stake.png", 8, 24);
    public static final Sheet TRAP_ROLLING_TRUNK_LIP = new Sheet("images/objects/trap-rolling-trunk-lip.png", 8, 4);
    // #295 phase 1 (art only, no code draws them yet): idle1..idle3, swell1, swell2, spent; tools/sprite_layouts.py FOREST_TRAP_SHEETS.
    public static final Sheet TRAP_HONEY_FUNGUS = new Sheet("images/objects/trap-honey-fungus.png", 24, 16);
    public static final Sheet TRAP_FALSE_HONEY_FUNGUS = new Sheet("images/objects/trap-false-honey-fungus.png", 24, 16);
    // Decor (#239 step 4): frame order idle, brush1, brush2, settle; tools/sprite_layouts.py DECOR_SHEETS.
    public static final Sheet DECOR_BUSH = new Sheet("images/objects/decor-bush.png", 32, 24);
    // The flower decoy (#833, D202): the same four frames in a 24x16 clump, harmless and rare; tools/sprite_layouts.py DECOR_SHEETS.
    public static final Sheet DECOR_FLOWERS = new Sheet("images/objects/decor-flowers.png", 24, 16);
    // Three single-flower decoys beside the clump (#840): one honey flower 12x16, one tall bone flower 12x24, two flowers 16x16, four frames each.
    public static final Sheet DECOR_FLOWER_ONE = new Sheet("images/objects/decor-flower-one.png", 12, 16);
    public static final Sheet DECOR_FLOWER_TALL = new Sheet("images/objects/decor-flower-tall.png", 12, 24);
    public static final Sheet DECOR_FLOWER_TWO = new Sheet("images/objects/decor-flower-two.png", 16, 16);
    // The Swamp's plants (#781): wild rosemary with the bush's four frames, cattail and cotton grass of one; and what lies on its black water.
    public static final Sheet DECOR_LEDUM = new Sheet("images/objects/decor-ledum.png", 32, 24);
    public static final Sheet DECOR_CATTAIL = new Sheet("images/objects/decor-cattail.png", 32, 44);
    public static final Sheet DECOR_COTTON_GRASS = new Sheet("images/objects/decor-cotton-grass.png", 28, 26);
    public static final Sheet DECOR_LILY_PAD = new Sheet("images/objects/decor-lily-pad.png", 20, 4);
    public static final Sheet DECOR_LILY_PAD_SMALL = new Sheet("images/objects/decor-lily-pad-small.png", 12, 3);
    public static final Sheet DECOR_DUCKWEED = new Sheet("images/objects/decor-duckweed.png", 24, 2);
    // Hanging scenery vine (#239 step 5): one frame; tools/sprite_layouts.py DECOR_SHEETS.
    public static final Sheet DECOR_VINE = new Sheet("images/objects/decor-vine.png", 8, 40);
    // Static look-alike mushroom scenery (#299): one frame, never animated; tools/sprite_layouts.py DECOR_SHEETS.
    public static final Sheet DECOR_LOOKALIKE = new Sheet("images/objects/decor-lookalike.png", 24, 16);
    // Tree trunk behind the branches (#349, D80): one frame; tools/sprite_layouts.py DECOR_SHEETS. 28 wide since D122 (the
    // branches' roots lie over its bark), centred on its 16 px object.
    public static final Sheet DECOR_TRUNK = new Sheet("images/objects/decor-trunk.png", 28, 288);
    // A dead tree's snapped trunk (D122): one frame, 200 px tall, for a branch whose tree must stop below the moon.
    public static final Sheet DECOR_SNAG = new Sheet("images/objects/decor-snag.png", 28, 200);
    // A post of the Swamp's old footbridge (D350).
    public static final Sheet DECOR_BRIDGE_POST = new Sheet("images/objects/decor-bridge-post.png", 16, 96);
    /** The lodge from outside (D355), drawn by the {@code lodge} skin of a {@code Platform}. */
    public static final Sheet DECOR_LODGE_HEAP = new Sheet("images/objects/decor-lodge-heap.png", 96, 64);
    // The Swamp's dead tree (D348): the snag in the Swamp's bark, for the rotten boughs.
    public static final Sheet DECOR_BOG_SNAG = new Sheet("images/objects/decor-bog-snag.png", 28, 200);
    // The second trunk (#635): the trunk's bark with a hollow and a burl, so a row of trees does not repeat one shape.
    public static final Sheet DECOR_TRUNK_KNOT = new Sheet("images/objects/decor-trunk-knot.png", 28, 288);
    // Leaf crowns hung from the room top over a trunk (#635, D162; they replace the 96x40 crown of #421): one frame each,
    // centred on their object, which is centred on the trunk; tools/sprite_layouts.py DECOR_SHEETS.
    public static final Sheet DECOR_CROWN_DROOP = new Sheet("images/objects/decor-crown-droop.png", 208, 160);
    public static final Sheet DECOR_CROWN_BROAD = new Sheet("images/objects/decor-crown-broad.png", 224, 128);
    public static final Sheet DECOR_CROWN_ROUND = new Sheet("images/objects/decor-crown-round.png", 160, 144);
    // The same crowns in the fine-clump style (D162): the author keeps both styles.
    public static final Sheet DECOR_CROWN_DROOP_FINE = new Sheet("images/objects/decor-crown-droop-fine.png", 208, 160);
    public static final Sheet DECOR_CROWN_BROAD_FINE = new Sheet("images/objects/decor-crown-broad-fine.png", 224, 128);
    public static final Sheet DECOR_CROWN_ROUND_FINE = new Sheet("images/objects/decor-crown-round-fine.png", 160, 144);
    // The hero (#706, D168): 80x64 cells, one clip per row; tools/sprite_layouts.py HERO_SHEETS, exported by tools/hero_sprites.py
    // from Hero Knight 2 (CC0, its License.txt beside the sheets). The left sheet is the right one mirrored.
    public static final Sheet HERO_RIGHT = new Sheet("images/hero/hero-right.png", 80, 64);
    public static final Sheet HERO_LEFT = new Sheet("images/hero/hero-left.png", 80, 64);
    public static final Sheet HERO_LADDER = new Sheet("images/hero/hero-ladder.png", 80, 64);
    // The silver thread on death (#341, D81): the 1x2 strand at (0, 0) and the 5x5 glint at (1, 0); tools/silver_thread_sprites.py.
    public static final Sheet SILVER_THREAD = new Sheet("images/objects/silver-thread.png", 6, 5);

    // The forest beetle (#327, D100): ten 24x16 frames, one strip; tools/sprite_layouts.py MONSTER_SHEETS, art/objects/monster/beetle.grid.
    public static final Sheet MONSTER_BEETLE = new Sheet("images/objects/monster-beetle.png", 24, 16);
    /** D101: the beetle's body, its dead frame in its live palette and rim (D117; art/objects/monster/beetle-body.grid). */
    public static final Sheet MONSTER_BEETLE_BODY = new Sheet("images/objects/monster-beetle-body.png", 24, 16);
    // The forest flying beetle (#330, D145): ten 40x32 frames, one strip; art/objects/monster/flying-beetle.grid.
    public static final Sheet MONSTER_FLYING_BEETLE = new Sheet("images/objects/monster-flying-beetle.png", 40, 32);
    /** D101: the flying beetle's body, its dead frame in its live palette and rim (D117). */
    public static final Sheet MONSTER_FLYING_BEETLE_BODY = new Sheet("images/objects/monster-flying-beetle-body.png", 40, 32);
    // The forest spider (#328, D102): nine 32x16 frames, one strip; tools/sprite_layouts.py MONSTER_SHEETS, art/objects/monster/spider.grid.
    public static final Sheet MONSTER_SPIDER = new Sheet("images/objects/monster-spider.png", 32, 16);
    /** D101: the spider's body, its dead frame in its live palette and rim (D117; art/objects/monster/spider-body.grid). */
    // The forest snail (#329, D106): eight 24x16 frames and the gob's cell (two 8x8 frames at its top-left), one strip;
    // tools/sprite_layouts.py MONSTER_SHEETS, art/objects/monster/snail.grid.
    public static final Sheet MONSTER_SNAIL = new Sheet("images/objects/monster-snail.png", 24, 16);
    /** D101: the snail's body, the empty shell (its dead frame) in its live palette and rim (D117; art/objects/monster/snail-body.grid). */
    public static final Sheet MONSTER_SNAIL_BODY = new Sheet("images/objects/monster-snail-body.png", 24, 16);
    // The forest hedgehog (#950, D221): thirteen 24x16 frames, one strip; tools/sprite_layouts.py MONSTER_SHEETS, art/objects/monster/hedgehog.grid.
    public static final Sheet MONSTER_HEDGEHOG = new Sheet("images/objects/monster-hedgehog.png", 24, 16);
    /** D101: the hedgehog's body, its dead frame (on its back, spines down) in its live palette and rim (D117; art/objects/monster/hedgehog-body.grid). */
    public static final Sheet MONSTER_HEDGEHOG_BODY = new Sheet("images/objects/monster-hedgehog-body.png", 24, 16);
    // The forest magpie (#949, D221): twelve 32x24 frames and the cone's cell (two 10x10 tumble frames at its top-left), one strip;
    // the cone's shadow is TRAP_SHADOW (D245); tools/sprite_layouts.py MONSTER_SHEETS, art/objects/monster/magpie.grid.
    public static final Sheet MONSTER_MAGPIE = new Sheet("images/objects/monster-magpie.png", 32, 24);
    /** D101: the magpie's body, lying with its wings open (its dead frame) in its live palette and rim (D117; art/objects/monster/magpie-body.grid). */
    public static final Sheet MONSTER_MAGPIE_BODY = new Sheet("images/objects/monster-magpie-body.png", 32, 24);
    /** The bough a magpie sits on (D221, D122): one 48x10 frame, its root on a trunk (art/objects/forest-traps/magpie-bough.grid). */
    public static final Sheet TRAP_MAGPIE_BOUGH = new Sheet("images/objects/trap-magpie-bough.png", 48, 10);
    // The forest owl (#955, D250): ten 32x32 frames (the clock's three, the same three with the head turned to the hero, two dive frames, the
    // fall and the dead one), one strip; tools/sprite_layouts.py MONSTER_SHEETS, art/objects/monster/owl.grid.
    public static final Sheet MONSTER_OWL = new Sheet("images/objects/monster-owl.png", 32, 32);
    /** D101: the owl's body, lying with one wing spread (its dead frame) in its live palette and rim (D117; art/objects/monster/owl-body.grid). */
    public static final Sheet MONSTER_OWL_BODY = new Sheet("images/objects/monster-owl-body.png", 32, 32);
    /** The bough an owl sits on (D250, D122): one 48x10 frame, its root on a trunk (art/objects/forest-traps/owl-bough.grid). */
    public static final Sheet TRAP_OWL_BOUGH = new Sheet("images/objects/trap-owl-bough.png", 48, 10);
    // The snare (#956, D251): the bent tree, its cord and loop at rest (40x48), the whipping and the sprung tree (24x120 x 2), the ring round his chest (12x6),
    // the empty or cut cord's end (12x22 x 2) and the cord's one-row tile and its fray (6x1 x 2); art/objects/forest-traps/snare*.grid.
    public static final Sheet TRAP_SNARE = new Sheet("images/objects/trap-snare.png", 40, 48);
    public static final Sheet TRAP_SNARE_TREE = new Sheet("images/objects/trap-snare-tree.png", 24, 120);
    public static final Sheet TRAP_SNARE_RING = new Sheet("images/objects/trap-snare-ring.png", 12, 6);
    public static final Sheet TRAP_SNARE_STUB = new Sheet("images/objects/trap-snare-stub.png", 12, 22);
    public static final Sheet TRAP_SNARE_CORD = new Sheet("images/objects/trap-snare-cord.png", 6, 1);
    // The bramble chase (#957, D252): its front's four canes, the same gone pale and the resting cane's two parts (48x24 x 10), the dark canes and the fill behind them (48x24 x 5),
    // and the torn earth of its line (48x10); art/objects/forest-traps/chase-*.grid.
    public static final Sheet TRAP_CHASE_CANE = new Sheet("images/objects/trap-chase-cane.png", 48, 24);
    public static final Sheet TRAP_CHASE_INNER = new Sheet("images/objects/trap-chase-inner.png", 48, 24);
    public static final Sheet TRAP_CHASE_EARTH = new Sheet("images/objects/trap-chase-earth.png", 48, 10);
    // The forest wolf (#331, D115): seventeen 48x24 frames, one strip; tools/sprite_layouts.py MONSTER_SHEETS, art/objects/monster/wolf.grid.
    public static final Sheet MONSTER_WOLF = new Sheet("images/objects/monster-wolf.png", 48, 24);
    /** D101: the wolf's body, its dead frame (lying on its side) in its live palette and rim (D117; art/objects/monster/wolf-body.grid). */
    public static final Sheet MONSTER_WOLF_BODY = new Sheet("images/objects/monster-wolf-body.png", 48, 24);
    /** The Swamp's frog and leech (docs/SWAMP_1.md); the frog's last cell holds its tongue. */
    public static final Sheet MONSTER_FROG = new Sheet("images/objects/monster-frog.png", 24, 16);
    public static final Sheet MONSTER_FROG_BODY = new Sheet("images/objects/monster-frog-body.png", 24, 16);
    public static final Sheet MONSTER_LEECH = new Sheet("images/objects/monster-leech.png", 16, 8);
    public static final Sheet MONSTER_LEECH_BODY = new Sheet("images/objects/monster-leech-body.png", 16, 8);
    // The forest mosquito swarm (#645, D151): one mosquito, a 1-2 px dot in 2x1, two wing frames dark and two fed, a dead and a burning one; art/objects/monster/mosquito.grid.
    public static final Sheet MONSTER_MOSQUITO = new Sheet("images/objects/monster-mosquito.png", 2, 1);
    public static final Sheet MONSTER_SPIDER_BODY = new Sheet("images/objects/monster-spider-body.png", 32, 16);
    /** D103 (#483): the spider on a wall, three 16x32 frames (wall1, wall2, walltap), head up, the wall on the right (spider-wall.grid). */
    public static final Sheet MONSTER_SPIDER_WALL = new Sheet("images/objects/monster-spider-wall.png", 16, 32);

    // #1166 (D313): the dripping stalactite; art/objects/forest-traps/dripstone.grid, drip*.grid.
    public static final Sheet TRAP_DRIPSTONE = new Sheet("images/objects/trap-dripstone.png", 16, 24);
    public static final Sheet TRAP_DRIP = new Sheet("images/objects/trap-drip.png", 10, 10);
    public static final Sheet TRAP_DRIP_GROOVE = new Sheet("images/objects/trap-drip-groove.png", 16, 4);
    public static final Sheet TRAP_DRIP_STAIN = new Sheet("images/objects/trap-drip-stain.png", 24, 4);

    private SpriteSheets() { }

    public record Sheet(String path, int width, int height) {
        public TextureRegion frame(Assets assets) { return frame(assets, 0, 0); }
        public TextureRegion frame(Assets assets, int column, int row) {
            return assets.region(path, column * width, row * height, width, height);
        }
        /** The first {@code count} frames of the top row. */
        public TextureRegion[] row(Assets assets, int count) {
            TextureRegion[] frames = new TextureRegion[count];
            for (int i = 0; i < count; i++) frames[i] = frame(assets, i, 0);
            return frames;
        }
        /** {@code count} square cells of {@code size} px side by side at the top of the frame in {@code column}: a thrown thing's frames. */
        public TextureRegion[] cells(Assets assets, int column, int count, int size) {
            TextureRegion[] cells = new TextureRegion[count];
            for (int i = 0; i < count; i++) cells[i] = assets.region(path, column * width + i * size, 0, size, size);
            return cells;
        }
    }
}
