package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.environment.CollisionBlock;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.effects.CrownGlintFx;
import com.jlogicsoftware.kimeria.effects.FlightFx;
import com.jlogicsoftware.kimeria.effects.KimeriaBloodSystem;
import com.jlogicsoftware.kimeria.effects.PortalFx;
import com.jlogicsoftware.kimeria.effects.FogNoise;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.effects.Torch;
import com.jlogicsoftware.kimeria.effects.VideoFilter;
import com.jlogicsoftware.kimeria.effects.VideoPalette;
import com.jlogicsoftware.kimeria.effects.VideoText;
import com.jlogicsoftware.kimeria.testsupport.StubGL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.jlogicsoftware.kimeria.entity.objects.FalseHoneyFungus;
import com.jlogicsoftware.kimeria.entity.objects.FungusTrap;
import com.jlogicsoftware.kimeria.entity.objects.HoneyFungus;
import com.jlogicsoftware.kimeria.entity.objects.Puffball;
import com.jlogicsoftware.kimeria.testsupport.AllocationProbe;
import com.jlogicsoftware.kimeria.entity.objects.FallingPlatform;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.MetricsFont;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.entity.objects.HangingHive;
import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.entity.objects.Snare;
import com.jlogicsoftware.kimeria.entity.items.Carryable;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.items.Fireball;
import com.jlogicsoftware.kimeria.entity.objects.DeadfallTrap;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import com.jlogicsoftware.kimeria.entity.objects.ExplosiveTrap;
import com.jlogicsoftware.kimeria.entity.enemy.Leech;
import com.jlogicsoftware.kimeria.entity.enemy.Frog;
import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.Boss;
import com.jlogicsoftware.kimeria.entity.enemy.BossSummon;
import com.jlogicsoftware.kimeria.entity.enemy.YellowMob;
import com.jlogicsoftware.kimeria.entity.enemy.RedMob;
import com.jlogicsoftware.kimeria.entity.enemy.WalkingMob;
import com.jlogicsoftware.kimeria.entity.enemy.FallenEnemy;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.FlyingBeetle;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.objects.FallingBranch;
import com.jlogicsoftware.kimeria.entity.objects.ThornTrap;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.FallingTrap;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.input.GamepadInput;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Msg;
import com.jlogicsoftware.kimeria.ui.BossHud;
import com.jlogicsoftware.kimeria.ui.FontSizes;
import com.jlogicsoftware.kimeria.ui.FpsLabel;
import com.jlogicsoftware.kimeria.ui.RoomLabel;
import com.jlogicsoftware.kimeria.ui.HealerDialogue;
import com.jlogicsoftware.kimeria.ui.HealerDialogueView;
import com.jlogicsoftware.kimeria.ui.IntroBook;
import com.jlogicsoftware.kimeria.ui.IntroPages;
import com.jlogicsoftware.kimeria.ui.IntroScreen;
import com.jlogicsoftware.kimeria.ui.KimeriaArms;
import com.jlogicsoftware.kimeria.ui.BookCover;
import com.jlogicsoftware.kimeria.ui.BookPage;
import com.jlogicsoftware.kimeria.ui.LoadingScene;
import com.jlogicsoftware.kimeria.ui.Overlay;
import com.jlogicsoftware.kimeria.ui.PauseBook;
import com.jlogicsoftware.kimeria.ui.TouchCoach;
import com.jlogicsoftware.kimeria.ui.TouchControls;
import com.jlogicsoftware.kimeria.ui.TouchLayout;
import com.jlogicsoftware.kimeria.ui.TouchGlyph;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.jlogicsoftware.kimeria.ui.DevKeyList;
import com.jlogicsoftware.kimeria.ui.Hud;
import com.jlogicsoftware.kimeria.ui.LevelEndFinds;
import com.jlogicsoftware.kimeria.ui.MenuBackdrop;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.controllers.ControllerMapping;
import com.jlogicsoftware.kimeria.world.ForkDenRoute;
import com.jlogicsoftware.kimeria.world.Level;
import com.jlogicsoftware.kimeria.world.TrapCues;
import com.jlogicsoftware.kimeria.world.RoomFx;
import com.jlogicsoftware.kimeria.world.SideRoomReturn;
import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.mock.graphics.MockGraphics;
import com.badlogic.gdx.backends.headless.mock.input.MockInput;
import com.badlogic.gdx.utils.IntMap;
import com.jlogicsoftware.kimeria.ui.ControlsView;
import com.jlogicsoftware.kimeria.ui.Menu;
import com.jlogicsoftware.kimeria.ui.PlayfieldViewport;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import com.jlogicsoftware.kimeria.world.ParallaxRenderer;
import com.jlogicsoftware.kimeria.world.Wind;
import com.jlogicsoftware.kimeria.world.WindSpots;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Per-frame allocation budget (#285, docs/DEVELOPMENT.md "Particles and the allocation guard"). Each scenario runs
 * {@value AllocationProbe#WARMUP_FRAMES} warm-up and {@value AllocationProbe#MEASURED_FRAMES} measured frames of
 * {@code update(1/60)} plus {@code render} through a {@link NoopBatch} and compares the bytes the thread allocated
 * per frame with a ceiling.
 *
 * <p>Step 0 sets every ceiling to today's measured value plus headroom for run-to-run variation (a few percent), so the
 * old code passes and a regression fails. Steps 1 to 4 of the plan lower the ceilings they earn; a ceiling that is
 * raised is reported and recorded in docs/DECISIONS.md with the measured value and why (AGENTS.md, tolerance rule).
 *
 * <p>The room scenes run through {@link HeadlessLevelHarness}, whose proxied {@code Gdx} and {@code GameContext} objects
 * allocate on every call (argument arrays, boxing, a {@code Vector2} per {@code logicalResolution()}), so their numbers
 * include that harness cost; the ceilings guard the trend and a regression, they are not the cost in the real game.
 * HotSpot only: nothing here speaks for TeaVM, GC pauses or frame time, and escape analysis hides some allocations.
 */
class AllocationBudgetTest {
    private static final float BOSS_ROOM_X = RoomEdge.x("forest-4", "forest-boss");
    private static final float GUARD_ROOM_X = RoomEdge.x("forest-1", "forest-1-guard");
    private static final float LEVER_ROOM_X = RoomEdge.x("forest-1", "forest-1-lever");
    private static final float ESCALATORS_ROOM_X = RoomEdge.x("forest-1", "forest-1-escalators");
    private static final float PLATFORM_ROOM_X = RoomEdge.x("forest-0", "forest-0-platform");
    private static final float STONE_ROOM_X = RoomEdge.x("forest-0", "forest-0-stone");
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final int BURST_CYCLE_FRAMES = 60;
    private static final float TORCH_X = 100, TORCH_Y = 100, TORCH_SIZE = 16;
    private static final int TORCH_INTENSITY = 200;
    private static final float BLOOD_X = 100, BLOOD_Y = 90, BLOOD_FLOOR = 110;
    private static final long BLOOD_SEED = 7264;

    // Measured 2026-11-11 on HotSpot (GraalVM CE 25), update + render, 3 runs each. Each ceiling is the highest run plus about 8 %.
    // Step 1 (cached regions) and step 2 (Torch on KimeriaParticleSystem) lowered the ceilings; earlier values are in the comments. The remaining room cost is the harness and level/entity code (plan, section 12).
    /** Measured 0.1 B/frame in 3 runs (step 1: 149.4 to 151.3; step 0: 190.9 to 195.1): step 2 put the torch on the allocation-free KimeriaParticleSystem. */
    static final double TORCH_CEILING = 8;
    /** Measured 0.0 B/frame (2026-12-01, #623): the touch areas (D178, {@link #touchAreasFrame}); the same 8 B ceiling as the other isolated paths. */
    static final double TOUCH_AREAS_CEILING = 8;
    /** The list of the debug keys (#1291), open and nothing switched: measured 0.0 B/frame (2027-01-01). */
    static final double DEV_KEY_LIST_CEILING = 8;
    /** Measured 0.0 B/frame in 3 runs, a 32-drop spray every 60 frames with spawn, update and render (step 1: 32.8, step 0: 97.6 for the old {@code BloodBurst}); step 3 put blood on the allocation-free KimeriaBloodSystem. */
    static final double BLOOD_SPRAY_CEILING = 8;
    /** Measured 0.0 B/frame in 3 runs, a 48-drop empowered spray every 60 frames (old {@code BloodBurst}: 2,928 B constructor, about 49 B/frame over the cycle, read from the plan's section 1). */
    static final double BLOOD_EMPOWERED_SPRAY_CEILING = 8;
    /**
     * Measured 290.3 to 602.3 B/frame in 3 isolated runs (#375, D85, 2026-11-17: 601.8, 602.3, 290.3; 602.2 in the full suite): the trap course,
     * now room 2, after #375 moved its first RedMob and its refill to forest-1-mob and removed its lever and torch, then with the
     * level-wide rain and sky that #430 later removed. Ceiling = highest run + about 10 %. #430 (D92, 2026-11-17) removed the rain and the sky: 328.0 to 544.3 in 3 isolated runs of the class
     * after, 328.1 to 544.3 before on the same machine, so they cost nothing measurable and the ceiling stays; every forest-1 room scene below
     * measured the same before and after (D92 has the table). History: 1,322.0 to 1,322.2 B/frame with that torch (#303, ceiling 1450); before #303 2,441.8 to 2,441.9;
     * step 1: 2,530.2 to 2,564.4; step 0: 4,491.8 to 4,525.5.
     */
    static final double FOREST_1_CEILING = 665;
    /**
     * The escalator room, split off the trap course by #500 (D110, 2026-11-20): measured 320.0 to 536.0 B/frame in 3 isolated runs of the class (JIT-dependent, the
     * same band as every other forest-1 room scene). Ceiling 620 = the highest run (536.0) + about 16 %, the same as the other forest-1 room ceilings (mob, lever, deadfall, bramble: 620 over the same 536.0 band). The trap course (FOREST_1_CEILING
     * above, now only the puffball, the second RedMob and the log) measured 544.3, 328.3, 328.3 in the same runs, the same as before the split, so its ceiling stays;
     * the guard room measured 544.0, 232.0, 232.0 (guard awake 544.0, 328.0, 328.0) after its start moved 32 px, under its unchanged ceiling.
     */
    static final double FOREST_1_ESCALATORS_CEILING = 620;
    /** Measured 1,025.6 to 1,026.3 B/frame in isolated and full-suite runs, bat alive (#187, D67, 2026-11-15), the same with the hero riding the lift (forest1RouteRoomRidingTheLift): the forest-1 route room (a running lift, a lever, a raised ladder, a refill), update + render. Ceiling = highest run + about 10 %. */
    static final double FOREST_1_ROUTE_CEILING = 1130;
    /**
     * Measured 345.8 to 561.8 B/frame in 3 isolated runs (#375, D85, 2026-11-17: 561.8, 561.8, 345.8; 561.8 in the full suite): forest-1's first
     * room at rest (the RedMob asleep, the refill), update + render. Ceiling = highest run + about 10 %.
     */
    static final double FOREST_1_MOB_CEILING = 620;
    /** The two mobs on their own (#240, D173), as the other monsters' ceiling. */
    static final double WALKING_MOB_CEILING = 8;
    private static final int MOB_CYCLE_FRAMES = 240, MOB_NEAR_FRAMES = 60;
    /** Measured 1,162.1 to 1,162.2 B/frame (guard asleep, 3 isolated runs and the full class) and 849.7 to 1,017.8 B/frame (guard awake: JIT-dependent, always below the asleep scene) (#104, D68, 2026-11-15; the guard's attack adds nothing measurable): the forest-1 guard room (a lever, a raised ladder, the tunnel with its guard and spore puffball, the roof, the refill), update + render. Ceiling = highest run + about 10 %. Since #327 the room holds a beetle past the tunnel: 544.5 B/frame in 3 isolated runs (2026-11-18), the beetle crawling (the hero at the entrance is out of its hearing); its other states are {@link #beetleThroughTheRealLevel}. */
    static final double FOREST_1_GUARD_CEILING = 1280;
    /**
     * Measured 513.8 to 564.5 B/frame in 10 isolated runs of the class (#418, D86, 2026-11-17): at rest 513.8 to 561.9, riding the lift 561.6 to 562.3, pulling the lever 564.3 to 564.5
     * (one earlier run of the rest scene: 345.8; JIT state, D83; the mob, route and tree scenes moved together with it): the forest-1 lever lesson room (a running lift, a lever, a raised ladder; no enemy or hazard),
     * update + render. Ceiling = the highest run (564.5, pulling the lever) + about 10 %, the rule D85 (#375) set for the other forest-1 rooms; the riding scene
     * measures the same as the route room's here (561.8), as it should: the cost is the harness and level code (D83).
     */
    static final double FOREST_1_LEVER_CEILING = 620;
    /** The forest-1 deadfall room at rest (#363): measured 357.7 to 536.7 B/frame in 4 isolated runs and 536.0 in the full :core:check (2026-11-17), the mob room 224.0 to 536.0 in the same runs: the harness and level code dominate, as in the other forest-1 rooms (D83; #430 showed the sky and rain cost nothing measurable), so it takes the mob and lever rooms' ceiling (highest run + about 15 %). */
    static final double FOREST_1_DEADFALL_CEILING = 620;
    /** The forest-1 bramble room (#364, D89): measured 536.1 to 536.3 B/frame in 3 isolated runs (2026-11-17), the deadfall room 536.0 in the same runs, so the bramble adds nothing measurable; it takes the other forest-1 one-screen rooms' ceiling. */
    static final double FOREST_1_BRAMBLE_CEILING = 620;
    /** The forest-1 hive room (#365, D90): measured 536.7 B/frame in 3 isolated runs (2026-11-17), the same as the deadfall and bramble rooms: the two hives add nothing measurable over the rest of the room. Ceiling = the highest run + about 10 %. */
    static final double FOREST_1_HIVE_CEILING = 590;
    /** The forest-2 fissure room (#366, D91): measured 536.8 B/frame in 3 isolated runs and 328.0 to 472.0 in 3 full-suite runs (2026-11-17), the hive room 536.6 to 536.7 in the same isolated runs: the two fissures add nothing measurable over the rest of the room, so it takes the hive room's ceiling (highest run + about 10 %). */
    static final double FOREST_2_FISSURE_CEILING = 590;
    /**
     * Measured 537.8 to 897.8 B/frame in 5 full-suite runs of {@code :core:test} and {@code :core:check} (#349, D80, 2026-11-16, with the CollideBody
     * index loops: 801.8, 801.8, 537.8, 897.8, 897.8; before them 713.9 isolated and 881.7 in the full suite): the forest-1 tree room at rest (two
     * trunks, five rotten and six sound branches), update + render. The value moves with JIT state
     * together with the other room scenes (the 897.8 runs had the route room at 897.9 and the guard room at 906.2). The cost is the harness and
     * level code, as the other room scenarios; the ceiling is the highest full-suite run plus about 10 %, the whole-room convention of
     * FOREST_1_ROUTE_CEILING (1130) and FOREST_1_GUARD_CEILING (1280). A first ceiling of 880, set from the first 3 runs, failed the next 2.
     * Between #327 and #500 the room held a beetle at the sound tree's foot (224.0 B/frame in 3 isolated runs, 2026-11-18); it left the room
     * under #500 (D105), so the scene is the trees alone again and the ceiling is kept as it was, not re-derived; the beetle's states are
     * {@link #beetleThroughTheRealLevel}.
     */
    static final double FOREST_1_TREE_CEILING = 990;
    /**
     * Measured 611.3 to 923.3 B/frame in the same 5 full-suite runs (#349, D80, 2026-11-16; before the CollideBody index loops 1,050.8 to 1,050.9
     * isolated): the tree room with the hero riding a rotten branch down every 4 s. A control run before the loops change, with the same teleport
     * onto a sound branch and nothing falling, measured 1,025.8 against 1,050.9, so the warning, the crumble frames, the fall with the hero and
     * the D69 floor guard add about 25 B/frame: the shared warning light ({@code Torch}) spawned at each trigger, as the log's is. The rest is
     * the harness and level code, as the other room scenarios. Ceiling = highest full-suite run + about 10 %.
     */
    static final double FOREST_1_TREE_RIDE_CEILING = 1020;
    /** The rider path alone (see {@link #ridingARunningEscalatorCostsNoMoreThanStandingStill}); the same 8 B ceiling as the other isolated paths. */
    static final double RIDER_PATH_CEILING = 8;
    private static final int RIDER_PATH_PAIRS = 15, RIDER_PATH_WINDOW_FRAMES = 300;
    /** Measured 992.1 to 1,068.3 B/frame in 3 isolated runs and 1,416.0 in the full suite (#303; the ceiling follows the full-suite run, whose JIT state differs; before: 8,920.6 to 9,000.0; step 1: 9,370.7 to 9,430.5; step 0: 10,243.0 to 10,317.4); two torches. The large drop is the for-each iterators over {@code Level.objects} and the per-object {@code Rectangle}s, not attributed object by object. Ceiling = highest run + about 10 %. */
    static final double FOREST_2_ROOM_0_CEILING = 1560;
    /** Measured 816.0 B/frame in 3 isolated runs and 1,128.0 in the full suite (#303; the ceiling follows the full-suite run; before: 2,184.0; step 1: 2,549.6 to 2,605.0; step 0: 3,374.5 to 3,451.0); three torches. Ceiling = highest run + about 10 %. */
    static final double FOREST_2_ROOM_1_CEILING = 1250;
    /** Measured 816.0 B/frame in 3 isolated runs and 1,128.0 in the full suite (#303; the ceiling follows the full-suite run; before: 1,960.0 to 1,960.6; step 3: 1,992.0; step 1: 2,651.3 to 2,656.8; step 0: 3,583.2 to 3,587.8); five torches, the boss room. An earlier run of this scene moved by more than 200 B with JIT state (1,512 to 1,712 against 1,960), so the ceiling keeps about 10 % over the full-suite measurement. */
    static final double FOREST_2_ROOM_2_CEILING = 1250;
    /** Measured 704.0 to 912.0 B/frame in 3 isolated runs and 824.0 to 902.1 in the full suite (#303; before: 1,991.9 to 1,992.6): the boss room plus an empowered spray through {@code Level.blood} every 60 frames, so blood adds nothing measurable to FOREST_2_ROOM_2_CEILING's scene. From #331 the room index of these scenarios had slid to forest-canopy; found by name again, the boss room measured 464.0 to 464.1 (blood) and 464.1 to 466.9 (mob kill blood) in 3 isolated runs (2026-11-27). */
    static final double FOREST_2_ROOM_2_BLOOD_CEILING = 1250;
    /** Measured 568.0 to 568.5 B/frame in isolated runs and 481.8 in the full class run (2026-11-18, #472): the whole room, its objects and its 24 fireflies together. Ceiling = highest isolated run + about 10 %. */
    static final double FOREST_2_FIREFLIES_CEILING = 625;

    /** Measured 0.0 B/frame in 3 runs (before step 4: 24.0, the returned {@code Vector2}; the 32 B {@code Rectangle} of {@code KimeriaGame.render} is not in this scenario, which already reuses its view). */
    static final double CAMERA_SHAKE_CEILING = 8;
    /** Measured 0.0 B/frame in 3 runs: a 6-particle jump puff every 60 frames through {@code Level.fx.environment} (spawn, update, render). */
    static final double JUMP_DUST_CEILING = 8;

    /** Measured in 3 runs (#347): a 24-particle stone landing every 60 frames, spawn, update and render, like JUMP_DUST_CEILING. */
    static final double STONE_IMPACT_CEILING = 8;
    /** A 21-particle branch landing every 60 frames (#443, branchImpactThroughTheRealLevel): measured 0.0 B/frame in the full suite and 0.1 in 3 isolated runs (2026-11-28). The same 8 B ceiling as the stone's. */
    static final double BRANCH_IMPACT_CEILING = 8;
    /** Measured 2.8, 2.8, 2.8, 2.8, 2.8 and 0.0 B/frame in 6 runs (2026-11-18, #397 rework; the same 8 B ceiling as the other isolated paths); the 2.8 is a one-time ~3.4 KB in the first measurement of a fresh JVM, not a per-frame cost: a probe (2026-11-18) read 2.8 or 0.3 on its first run and 0.0 on every repeat in the same JVM, and 0.0 to 0.1 with either the ball's or the effect's render left out, so it is a one-time cost of the first run of that combined path whose source was not identified (JIT warm-up or a one-time lazy initialisation); no ball stops within the measured frames, so {@code playSounds()} is never reached here: a fireball flying through the real level, its halo drawn, its trail spawned, updated and drawn every frame, a new ball every 60 frames. */
    static final double FIREBALL_TRAIL_CEILING = 8;
    /** The cast's extra over the same room with no cast, B/frame (#503): one {@code new Fireball} per 60-frame cycle. Measured 5.6 B/frame (about 340 B per cast; median of 9 paired windows, full suite {@code --rerun-tasks}, 2026-11-19, 99 casts); 16 is about three times that, headroom for JIT variation. */
    static final double FIREBALL_CAST_EXTRA_CEILING = 16;
    private static final int FIREBALL_CAST_PAIRS = 9, FIREBALL_CAST_WINDOW_FRAMES = 600;
    /** Measured 0.0 B/frame in 6 runs (2026-11-18, #397), and 0.0 in 3 more runs with the impact ring, 0.2 and 0.3 in two full-suite runs; headless there is no GL context, so the ring's shader draw is skipped ({@code Shaders.tryLoad} returns null) and the number is the particles and the ring slots: a fireball burst every 60 frames through the real {@code Level.fx.fireball} (light, heavy, burn-out in turn), updated and drawn each frame. */
    static final double FIREBALL_IMPACT_CEILING = 8;
    private static final int FIREBALL_ROOM = 3, FIREBALL_SHOTS = 30, FIREBALL_BURST_KINDS = 3;
    /** Measured 0.0 B/frame in 3 runs (2026-11-18, #402); headless there is no GL context, so the ring's shader draw is skipped ({@code Shaders.tryLoad} returns null) and the number is the sparks and the ring slots: a pickup burst (12 sparks and a ring) every 60 frames through the real {@code Level.pickupSparks()}, spawn, update and render. */
    static final double PICKUP_SPARKS_CEILING = 8;
    /** Measured 0.1, 0.1 and 0.1 B/frame in 3 runs (2026-11-18, #327 and D101; 0.2 before the body; the same 8 B ceiling as the other isolated paths; the harness does not play sounds, so {@code playSound} is not reached): beetles crawling, noticing, committing, winding up with specks, bursting or dying under a kill, their bodies rocking, crumbling and burning, through the real {@code Level} of beetle-test.tmx, update and render every frame. */
    static final double BEETLE_CEILING = 8;
    /** Measured 0.1, 0.1 and 0.1 B/frame in 3 runs (2026-11-26, #330, D145, the chase included; the same 8 B ceiling as the ground beetle's; the harness does not play sounds): see {@link #flyingBeetleThroughTheRealLevel}. */
    static final double FLYING_BEETLE_CEILING = 8;
    /** Measured in 3 runs (#645, D151; the same 8 B ceiling as the other monsters; the harness does not play sounds): see {@link #mosquitoSwarmThroughTheRealLevel}; the numbers are in D151. */
    static final double MOSQUITO_SWARM_CEILING = 8;
    /** Measured 0.0, 0.0 and 0.0 B/frame in 3 runs (2026-11-19, #328, D102; the same 8 B ceiling as the beetle's; the harness does not play sounds): spiders skittering, noticing, chasing, winding up with their silk, leaping, biting and recovering, or killed and leaving a body that rocks, crumbles and burns, through the real {@code Level} of spider-test.tmx, update and render every frame. */
    static final double SPIDER_CEILING = 8;
    /** Measured in 3 runs (2026-11-19, #483, D103; the same 8 B ceiling as the floor spider's): see {@code spiderDropThroughTheRealLevel} and {@code spiderClimbThroughTheRealLevel}; the numbers are in D103. */
    static final double SPIDER_ROUTE_CEILING = 8;
    /** The Swamp's frog and leech on trial (docs/SWAMP_1.md): the same 8 B ceiling as the other monsters. */
    static final double FROG_CEILING = 8, LEECH_CEILING = 8;
    /** Measured in 3 runs (2026-11-19, #329, D106; the same 8 B ceiling as the other monsters; the harness does not play sounds): snails crawling, noticing, winding up with their specks and swelling gob, spitting, their gobs flying with drips and ending (dropping and splatting past their range, cut by the blade or burnt), reloading, or killed with their gob still in the air and leaving a body that rocks, crumbles and burns, through the real {@code Level} of snail-test.tmx, update and render every frame; the numbers are in D106. */
    static final double SNAIL_CEILING = 8;
    static final double HEDGEHOG_CEILING = 8;
    /** Measured 0.0 B/frame (2026-12-11, #949, D221; the same 8 B ceiling as the other monsters; the harness does not play sounds): see {@code magpieThroughTheRealLevel}. */
    static final double MAGPIE_CEILING = 8;
    /** Measured in 3 runs (2026-12-11, #955, D250; the same 8 B ceiling as the other monsters; the harness does not play sounds): see {@code owlThroughTheRealLevel}. */
    static final double OWL_CEILING = 8;
    /** Measured 0.2, 0.6 and 0.6 B/frame in 3 runs before the floor re-check, and 0.0 in the one run after it (2026-11-21, #331, D115; the same 8 B ceiling as the other monsters; the harness does not play sounds): wolves trotting, sniffing, noticing, sprinting, skidding on a turn, winding up with their breath streaks, lunging, biting, recovering and baying under a hero out of reach, or killed in the lunge and leaving a body that crumbles and burns, through the real {@code Level} of wolf-test.tmx, update and render every frame; the numbers are in D115. */
    static final double WOLF_CEILING = 8;
    /** Measured 0.2, 0.2 and 0.2 B/frame in 3 runs (2026-11-27, #478, D101; the same 8 B ceiling as the other monsters; the harness does not play sounds): the bat, the red mob and the yellow mob alive, killed, falling, their bodies lying (soft since D291: still; they rocked or twitched at that measurement), crumbling and burning; see {@link #inheritedMonsterBodiesThroughTheRealLevel}. */
    static final double INHERITED_BODIES_CEILING = 8;
    /** The leaves' own cost, {@code leafFx().update} and {@code render} of forest-1's deadfall room (its `leaves` property and trap columns are the game's own): measured 0.0 B/frame in 3 runs (2026-11-18, #473); the whole level in that room, leaves running, is {@link #FOREST_1_DEADFALL_CEILING}'s scenario: 320.0 and 536.0 B/frame in two runs (the harness and level code dominate, as the existing deadfall room row says), so only the isolated number can show the leaves are free. */
    static final double FALLING_LEAVES_CEILING = 8;
    private static final int LEAF_ROOM = 1;

    /** Measured 0.0, 0.0 and 0.0 B/frame in 3 runs (2026-11-22, #552, D123; the same 8 B ceiling as the other isolated effects): the portal of forest-1's bramble room, its rim, arm, infall and light streams spawning and drawing 256 motes and 48 lights at most, update and render every frame. */
    static final double PORTAL_CEILING = 8;
    /** Measured 0.0, 0.0 and 0.0 B/frame in 3 runs (2026-11-22, #553, D123; 3.2 to 3.5 while each change still created its own {@code RippleEffect}, which {@code RoomRippleFx} now reuses): the ripple of a room change, a leave and an enter every 60 frames, its rings, motes and screen ripple, update and render every frame. */
    static final double ROOM_CHANGE_CEILING = 8;
    /** The tablet piece scene (#994): its repeat in frames, and where the hero starts it, px left of the piece. */
    static final int PIECE_SCENE_FRAMES = 270, PIECE_SCENE_RUN_UP = 40;
    private static final int PORTAL_ROOM = 6;
    /** The lever-gated portal's cycle (#852, D206): dormant, opened, growing for a second, full size, then placed dormant again. Measured 0.0, 0.0 and 0.0 B/frame in 3 runs (2026-12-06, ThreadMXBean, the same 8 B ceiling as the portal), with a peak of 184 motes (of 256) and 27 lights: the grow rescales the live orbits in place ({@code KimeriaParticleSystem.scaleOrbits}) and spawns at the current size, nothing is built. */
    static final double GATE_PORTAL_CEILING = 8;
    private static final int GATE_CYCLE_FRAMES = 240, GATE_OPEN_FRAME = 30;
    /** The forest-gate room at rest (#852, D206): the dormant exit, the thorn root, the RedMob, the leg-hold and the lever, update and render. Measured 416.0, 416.1 and 416.0 B/frame in 3 isolated runs and 400.0 in the full :core:check (2026-12-06), the same as the forest-1 lever room and the fissure room in the same runs (416.0, 416.0): the harness's own cost, so the gate adds nothing measurable; the ceiling is that of the forest-1 lever room (620). */
    static final double FOREST_2_GATE_CEILING = 620;
    /** Measured 0.0, 0.0 and 0.0 B/frame in 3 runs (2026-12-06, #871, D205; the same 8 B ceiling as the portal): the side-room portal in red with its red halo and halo sparks (the first look's, 2026-12-05, had them too and measured the same; plain red without, 2026-12-06 earlier, 0.0 as well), update and render every frame, in the decoy fixture's long room. */
    static final double DECOY_PORTAL_CEILING = 8;
    /** Measured 0.0, 0.0 and 0.0 B/frame in 3 runs (2026-12-06, #854, D205; the same 8 B ceiling): the per-frame door test ({@code Level.atDoor}) in a room with a decoy; the first version looped over the decoys with for-each and measured 53.3 B/frame (an iterator a frame), found by the review of #858. */
    static final double DOOR_TEST_CEILING = 8;
    /** Measured 0.0, 0.0 and 0.0 B/frame in 3 runs (2026-12-06, #872; the median of {@link #RETURN_PORTAL_PAIRS} paired windows, open side room minus the same side room with no deaths, through the real {@code Level.update}; the same 8 B ceiling as the portal): the side room's return portal grown, updated and drawn, with the door test beside it. */
    static final double RETURN_PORTAL_CEILING = 8;
    private static final int RETURN_PORTAL_PAIRS = 9, RETURN_PORTAL_WINDOW_FRAMES = 120;
    /** Measured 0.0, 0.0 and 0.0 B/frame in 3 runs (2026-12-06, #871, the red portal with its halo; 0.0, 0.0 and 0.2 for the plain red portal of #866 and 0.6, 0.5 and 0.6 for the first look's halo on 2026-12-05, #854, D205; the same 8 B ceiling): the side trip's per-frame cost, a red leave at the decoy every 60 frames with the red entry ripple 30 frames later, the whole room and both portals drawn each frame; the room switch itself is a load-time event, not measured. */
    static final double SIDE_TRIP_CEILING = 8;
    /** Measured 381.0, 381.4, 381.4, 381.0, 383.2 and 383.2 B/frame in 6 isolated runs (2026-12-06, #855; ThreadMXBean through {@code AllocationProbe}): the first decoy's side room with its whole crowd alive (two beetles, two flying beetles, two spiders, two bats, three thorn roots, two stones, the prize), the hero walking it to and fro (invulnerable, so the crowd keeps acting), update and render through the real {@code Level}. The crowd adds nothing measurable: the same room with every enemy removed measured 380.1, with only the beetles, flying beetles, spiders, bats, roots or stones removed 380.1 to 381.7, and the long room beside it 380.1 walking and 416.8 standing still; the 380 B is the forest-2 rooms' common harness cost (fireflies and the test's batch; the fissure room is 536.8, the room with fireflies 568.0, the boss room 464.0). Ceiling = highest run + about 10 %. */
    static final double COPSE_DEN_CEILING = 420;
    /** The crowd's own cost in the den: the whole den minus the same den with every enemy removed (the common harness cost and the reset cancel), the median of paired windows (D210); the same 8 B ceiling as every other monster. */
    static final double COPSE_DEN_CROWD_CEILING = 8;

    /** Measured 0.0 B/frame in 3 runs (#303: the projection copy is a held {@code Matrix4}; before: 96.0 from {@code getProjectionMatrix().cpy()}, step 4: 160.0 with two {@code Color} copies). */
    static final double BOSS_HUD_CEILING = 8;

    /** Measured 0.0, 0.0 and 0.0 B/frame in 3 runs (2026-11-28, #625, D157; the same 8 B ceiling as the monsters; the harness does not play sounds): see {@link #bossSpecialsThroughTheRealLevel}. */
    static final double BOSS_SPECIALS_CEILING = 8;
    private static final int BOSS_CYCLE_FRAMES = 240, BOSS_KINDS = 4;
    /**
     * The boss's frame and the hero's, per kind of special, so that rocks, roots, the blow and the platform lift come in turn;
     * the treant's body centre (37 px into its frame, D174) stays at x 2900, where the old boss's stood.
     */
    private static final float BOSS_PLACE_X = BOSS_ROOM_X + 303, BOSS_HERO_Y = 256;
    private static final float[] BOSS_HERO_X = {BOSS_ROOM_X + 90, BOSS_ROOM_X + 210, BOSS_ROOM_X + 270, BOSS_ROOM_X + 210};

    /**
     * The boss's three special attacks in turn through the real {@code Level} (#625): every {@value #BOSS_CYCLE_FRAMES} frames
     * the boss is put back, the special made ready and the hero placed so the next kind is chosen. Update, combat and render of
     * the boss with {@code Level.fx.boss} and the level's grit every frame.
     */
    @Test void bossSpecialsThroughTheRealLevel() throws Exception {
        harness.invulnerable = true;
        Level level = bossRoom();
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);   // the hero finishes appearing
        Boss boss = level.boss();
        var clock = Boss.class.getDeclaredField("specialClock");
        var liftClock = Boss.class.getDeclaredField("liftClock");
        liftClock.setAccessible(true);
        var awakened = Boss.class.getDeclaredField("awakened");
        var change = Boss.class.getDeclaredMethod("change", Boss.State.class);
        clock.setAccessible(true);
        awakened.setAccessible(true);
        change.setAccessible(true);
        var sinceSummon = Boss.class.getDeclaredField("placeSinceSummon");
        sinceSummon.setAccessible(true);
        awakened.setBoolean(boss, true);
        boolean[] seen = new boolean[Boss.State.values().length];
        int[] peak = new int[1];
        Runnable[] rearm = new Runnable[BOSS_KINDS];
        for (int k = 0; k < BOSS_KINDS; k++) {
            float heroX = BOSS_HERO_X[k];
            boolean lift = k == BOSS_KINDS - 1;
            rearm[k] = () -> {
                try {
                    change.invoke(boss, Boss.State.WALK);
                    clock.setFloat(boss, Boss.SPECIAL_COOLDOWN);
                    sinceSummon.setInt(boss, 0); // the summon has its own scenario
                    liftClock.setFloat(boss, lift ? Boss.LIFT_COOLDOWN : 0);
                } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
                for (int i = 0; i < level.bossLifts().size(); i++) level.bossLifts().get(i).settle();
                boss.position.x = BOSS_PLACE_X;
                level.player.position.set(heroX, BOSS_HERO_Y);
                level.player.setOnGround(true);
            };
        }
        // The reflective re-arm allocates, so it runs on its own frame outside the measured paths' cost: its bytes are measured and taken off.
        double rearmBytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % BOSS_CYCLE_FRAMES == 0) rearm[i / BOSS_CYCLE_FRAMES % BOSS_KINDS].run();
        });
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % BOSS_CYCLE_FRAMES == 0) rearm[i / BOSS_CYCLE_FRAMES % BOSS_KINDS].run();
            boss.update(STEP);
            boss.resolveCombat();
            boss.render(batch);
            for (int l = 0; l < level.bossLifts().size(); l++) {
                level.bossLifts().get(l).update(STEP);
                level.bossLifts().get(l).render(batch);
            }
            level.fx.boss.update(STEP);
            level.fx.boss.render(batch);
            level.fx.environment.update(STEP);
            level.fx.environment.render(batch);
            seen[boss.getState().ordinal()] = true;
            peak[0] = Math.max(peak[0], level.fx.boss.hard().count());
        });
        for (Boss.State state : new Boss.State[]{Boss.State.ROCKS, Boss.State.ROOTS, Boss.State.BLOW, Boss.State.LIFT})
            assertTrue(seen[state.ordinal()], "the scenario must reach " + state);
        assertTrue(peak[0] > 0, "the specials must throw particles");
        assertWithinBudget("boss rocks, roots, blow and lift", BOSS_SPECIALS_CEILING, bytes - rearmBytes);
    }

    /** Measured 0.1 to 0.2 B/frame locally and 0.2 in a Linux container with 2 CPUs once the reflected rearm is warmed (2026-12-05, D204; 9.1 on CI before that, the reflection's accessor swap; the same 8 B ceiling as the other boss attacks; the harness does not play sounds): see {@link #bossStompBlastThroughTheRealLevel}. */
    static final double BOSS_STOMP_BLAST_CEILING = 8;
    private static final int STOMP_CYCLE_FRAMES = 300, REFLECTION_INFLATION_CALLS = 20;
    /** Mid-arena, off the lifts at rest (x 2896 on), with all of the blast's zone on clear ground. */
    private static final float STOMP_BOSS_CENTRE = BOSS_ROOM_X + 320;

    /**
     * The boss's head-stomp blast through the real {@code Level} (D204): every {@value #STOMP_CYCLE_FRAMES} frames the boss is put back
     * and the hero dropped over its head; he stomps it three times, the boss tells (specks drawn in from the zone's rim) and on the
     * fall after the third stomp it goes off (flash, ring, spray, chips and debris, the shake), the hero invulnerable so the cycle
     * repeats. The boss's update, combat and render and the hero's fall, with {@code Level.fx.boss} and the level's grit every frame.
     */
    @Test void bossStompBlastThroughTheRealLevel() throws Exception {
        harness.invulnerable = true;
        Level level = bossRoom();
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);   // the hero finishes appearing
        Boss boss = level.boss();
        var clock = Boss.class.getDeclaredField("specialClock");
        var awakened = Boss.class.getDeclaredField("awakened");
        var change = Boss.class.getDeclaredMethod("change", Boss.State.class);
        var previousFeet = com.jlogicsoftware.kimeria.entity.player.Player.class.getDeclaredField("previousFeetY");
        clock.setAccessible(true);
        awakened.setAccessible(true);
        change.setAccessible(true);
        previousFeet.setAccessible(true);
        awakened.setBoolean(boss, true);
        boolean[] seen = new boolean[Boss.State.values().length];
        int[] peak = new int[1];
        Runnable rearm = () -> {
            try {
                change.invoke(boss, Boss.State.WALK);
                clock.setFloat(boss, 0); // no special comes in the middle of the series
            } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
            boss.position.x = STOMP_BOSS_CENTRE - 37;   // the body centre is 37 px into the frame (D174)
            level.player.position.set(STOMP_BOSS_CENTRE - HeroBody.CENTRE, 258 - 60 - HeroBody.FEET); // 60 px over the head's top (y 258)
            level.player.velocity.setZero();
            level.player.setOnGround(false);
        };
        // Method.invoke swaps its native accessor for a generated class after 15 calls, and the root Method is shared by every test that
        // reflects Boss.change, so the swap (a few KB) lands in whichever probe window happens to be running (9.1 B/frame on CI, 0.2
        // locally): do it before anything is measured.
        for (int i = 0; i < REFLECTION_INFLATION_CALLS; i++) rearm.run();
        double rearmBytes = AllocationProbe.bytesPerFrame(i -> { if (i % STOMP_CYCLE_FRAMES == 0) rearm.run(); });
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % STOMP_CYCLE_FRAMES == 0) rearm.run();
            boss.update(STEP);
            // The hero's own update allocates about 400 B/frame in the harness, on its own (measured apart from the boss), so his fall is
            // stepped here with the shared gravity and the boss's contact is called as Player.update calls it.
            try { previousFeet.setFloat(level.player, level.player.position.y + HeroBody.FEET); } catch (IllegalAccessException e) { throw new AssertionError(e); }
            level.player.applyGravity(STEP);
            boss.collidedWithActor(false);
            boss.resolveCombat();
            boss.render(batch);
            level.fx.boss.update(STEP);
            level.fx.boss.render(batch);
            level.fx.environment.update(STEP);
            level.fx.environment.render(batch);
            seen[boss.getState().ordinal()] = true;
            peak[0] = Math.max(peak[0], level.fx.boss.hard().count());
        });
        assertTrue(seen[Boss.State.STOMP_TELL.ordinal()], "the scenario must reach the tell");
        assertTrue(seen[Boss.State.RECOVERY.ordinal()], "and the blast, after which the boss recovers");
        assertTrue(peak[0] > 250, "the burst must throw its particles: " + peak[0]);
        assertWithinBudget("boss head-stomp tell and blast", BOSS_STOMP_BLAST_CEILING, bytes - rearmBytes);
    }

    /** Measured TODO_MEASURE (2026-12-01, #713, D175; the same 8 B ceiling as the monsters; the harness does not play sounds): see {@link #bossSummonThroughTheRealLevel}. */
    static final double BOSS_SUMMON_CEILING = 8;
    private static final int SUMMON_CYCLE_FRAMES = 480, SUMMON_KILL_FRAME = 90;
    private static final float SUMMON_HERO_X = BOSS_ROOM_X + 236;

    /**
     * The boss's beetle summon through the real {@code Level} (#713): every {@value #SUMMON_CYCLE_FRAMES} frames the summon is
     * made due; it winds up, the three come out into the level's objects, fly in, notice, hover and dive in turn, one killed at
     * frame {@value #SUMMON_KILL_FRAME} so a body lies and crumbles at the next summon. Update, combat and render of the boss
     * and its beetles with {@code Level.fx.beetle} and {@code Level.fx.remains} every frame.
     */
    @Test void bossSummonThroughTheRealLevel() throws Exception {
        harness.invulnerable = true;
        Level level = bossRoom();
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);   // the hero finishes appearing
        Boss boss = level.boss();
        var clock = Boss.class.getDeclaredField("specialClock");
        var since = Boss.class.getDeclaredField("placeSinceSummon");
        var awakened = Boss.class.getDeclaredField("awakened");
        var change = Boss.class.getDeclaredMethod("change", Boss.State.class);
        clock.setAccessible(true);
        since.setAccessible(true);
        awakened.setAccessible(true);
        change.setAccessible(true);
        awakened.setBoolean(boss, true);
        boolean[] seen = new boolean[FlyingBeetle.State.values().length];
        Runnable rearm = () -> {
            try {
                change.invoke(boss, Boss.State.WALK);
                clock.setFloat(boss, Boss.SPECIAL_COOLDOWN);
                since.setInt(boss, Boss.PLACE_SPECIALS_PER_SUMMON);
            } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
            level.player.position.set(SUMMON_HERO_X, BOSS_HERO_Y);
            level.player.setOnGround(true);
        };
        double rearmBytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % SUMMON_CYCLE_FRAMES == 0) rearm.run();
        });
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int f = i % SUMMON_CYCLE_FRAMES;
            if (f == 0) rearm.run();
            if (f < SUMMON_KILL_FRAME) boss.position.x = BOSS_PLACE_X + 60;
            if (f == SUMMON_KILL_FRAME) boss.summon().beetle(0).collidedWithActor(true);
            for (int b = 0; b < BossSummon.BEETLES; b++) {
                FlyingBeetle beetle = boss.summon().beetle(b);
                if (beetle.isLiveSummon() || beetle.isRemains()) {
                    beetle.update(STEP);
                    beetle.render(batch);
                    seen[beetle.getState().ordinal()] = true;
                }
            }
            boss.update(STEP);
            boss.resolveCombat();
            boss.render(batch);
            level.fx.beetle.update(STEP);
            level.fx.beetle.render(batch);
            level.fx.remains.update(STEP);
            level.fx.remains.render(batch);
        });
        for (FlyingBeetle.State state : new FlyingBeetle.State[]{FlyingBeetle.State.ARRIVE, FlyingBeetle.State.NOTICE,
            FlyingBeetle.State.CHASE, FlyingBeetle.State.WINDUP, FlyingBeetle.State.DIVE, FlyingBeetle.State.DEAD})
            assertTrue(seen[state.ordinal()], "the scenario must reach " + state);
        assertWithinBudget("boss beetle summon, hover, dive, death and body", BOSS_SUMMON_CEILING, bytes - rearmBytes);
    }

    /** Escapes the deliberate allocation of {@link #theProbeCanReadAllocatedBytes()} so escape analysis keeps it. */
    private static volatile byte[] sink;

    /** Measured 0.0 B/frame in 3 runs (#239 step 4): one {@code batch.draw} per bush, frame regions held in the object. */
    static final double DECOR_BRUSH_CEILING = 8;
    /** Measured 0.0 B/frame in 3 runs (#345); 0.0, 0.1 and 0.1 after the soft light replaced the halo (2026-11-22, #544, D124): a coin, a Bat wing and a Mushroom with the whole pickup cue (frame animation, the 2 px bob, the soft light, the sparkle), update and render through the batch. */
    static final double COLLECTABLE_CUE_CEILING = 8;
    /** Measured 0.0 B/frame in 3 runs (#239 step 5): one rotated {@code batch.draw} per vine, the frame region held in the object. */
    static final double HANGING_VINE_CEILING = 8;
    /** Measured 0.0 B/frame in 3 runs (#295 phase 2): ten fungi idling, swelling and bursting 16 golden spores on a {@code KimeriaParticleSystem}, update and render through the batch. */
    static final double HONEY_FUNGUS_CEILING = 8;
    /** Measured 0.0 B/frame in 3 runs (#295 phase 2): ten fungi swelling, the live cloud tested against the hero every frame and drawn. D152 (#608): the same scenario now draws the {@code SporeCloud} (36 sparks and a ring each), 0.0 B/frame (2026-11-27). Headless there is no GL context, so the ring's shader draw is skipped ({@code Shaders.tryLoad} returns null) and the number is the sparks and the ring slot. */
    static final double FALSE_HONEY_FUNGUS_CEILING = 8;
    /** Spore puffballs (#558, puffballsLeakReleaseAndCloud): measured 0.0, 0.3 and 0.3 B/frame in 3 isolated runs (2026-11-22): ten puffballs swelling, releasing and tested against a hero every frame, update and render. The same 8 B ceiling as the other isolated trap paths. */
    static final double PUFFBALL_CEILING = 8;
    /** Measured 0.0 B/frame (#343, D79): the hero's draw path, every state in both facings, the three ladder clips and #341's three pull frames with the wrist, with the held-object grip, through the batch. */
    static final double HERO_DRAW_CEILING = 8;
    /**
     * Measured in 3 runs (#341, D81): the silver thread beat through the real Player, every stage drawn each cycle
     * (drawing out, tightening with the glint, the pull, the landing with the slack thread under the fade-in, the pit
     * arrival dissolving it) with #343's pull frames drawn through showPull, 0.6 to 0.7 B/frame (2026-11-17; the hero's
     * own draw path measures 0.6 in heroDrawPathInBothFacingsAndOnTheLadder; 0.0 before #343's frame selection); one
     * dying hero updated every frame, 0.0 to 0.1 B/frame once the 40.0 B/frame of the harness's Proxy stubs (a boxed
     * frame time, the pause key's argument array) are taken off.
     */
    static final double SILVER_THREAD_CEILING = 8;
    private static final float THREAD_DEATH_X = 300, THREAD_START_X = 32, THREAD_FLOOR_TOP = 272;
    private static final int THREAD_STAGES = 12, THREAD_STAGE_FRAMES = 4;
    private static final Player.State[] HERO_STATES = Player.State.values();
    private static final int HERO_STATE_FRAMES = 12, HERO_FACING_FRAMES = 5, HERO_PULL_FRAMES = 7;
    private static final int FUNGUS_CYCLES = 10, FUNGUS_CYCLE_FRAMES = 150, FUNGUS_ENTER_FRAME = 40, FUNGUS_SPACING = 200, FUNGUS_FAR_X = 5000;
    private static final float FUNGUS_FLOOR = 320, FUNGUS_WIDTH = 24, FUNGUS_HEIGHT = 16, FUNGUS_ZONE = 64, TRAP_TILE = 16, ROOT_HEIGHT = 24;
    private static final float HERO_WIDTH = HeroBody.W, HERO_HEIGHT = HeroBody.H;
    /** #361: the hero walks under a new branch every 90 frames (a 0.4 s warning, then about 0.3 s of fall); 17 cover warm-up and measure. */
    private static final int BRANCH_CYCLES = 17, BRANCH_CYCLE_FRAMES = 90;
    private static final float BRANCH_Y = 240, BRANCH_WIDTH = 32, BRANCH_HEIGHT = 16;
    /** Measured 0.0 to 0.1 B/frame in 7 of 8 runs and 6.0 in one (#361; 736.6 before the branch cached its four frames and the fall reused its two contact boxes). */
    static final double FALLING_BRANCH_CEILING = 8;
    /** #364 (D89): two brambles (a left and a right root) through whole cycles, the lethal test against the hero and the draw every frame. Measured 0.0 to 0.7 B/frame in 3 isolated runs (2026-11-17; the 0.7 is the probe noise the other trap scenes show). */
    static final double BRAMBLE_CEILING = 8;
    private static final float BRAMBLE_REACH = 64, BRAMBLE_HEIGHT = 24;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final NoopBatch batch = new NoopBatch();

    @BeforeEach void setUp() { harness.setUp(); harness.visualEffects(true); }
    @AfterEach void tearDown() {
        // The cached GPU textures were made under the stubbed GL; drop them so no other test inherits them.
        SoftDot.dispose();
        Shaders.dispose();
        harness.restoreGlobals();
    }

    private static void assertWithinBudget(String scene, double ceiling, double measured) {
        System.out.printf("ALLOCATION %s: %.1f B/frame (ceiling %.1f)%n", scene, measured, ceiling);
        assertTrue(measured <= ceiling, scene + " allocates " + measured + " B/frame, above its ceiling of " + ceiling
            + " B/frame. Lower it only by removing allocation; raising it needs a report and a docs/DECISIONS.md entry.");
    }

    @Test void theProbeCanReadAllocatedBytes() {
        // Fails, never skips, when the JVM cannot report per-thread allocation: the whole guard would be decoration.
        double bytes = AllocationProbe.bytesPerFrame(i -> sink = new byte[1024]);
        assertTrue(bytes >= 1024, "the probe must see a deliberate 1 KB allocation per frame, saw " + bytes);
    }

    @Test void oneBurningTorch() {
        Torch torch = new Torch(TORCH_X, TORCH_Y, TORCH_SIZE, TORCH_SIZE, TORCH_INTENSITY, "");
        double bytes = AllocationProbe.bytesPerFrame(i -> { torch.update(STEP); torch.render(batch); });
        assertWithinBudget("one Torch", TORCH_CEILING, bytes);
    }

    private double blood(boolean empowered) {
        KimeriaBloodSystem blood = new KimeriaBloodSystem(RoomFx.BLOOD_CAPACITY, BLOOD_SEED);
        // A burst lives .9 s (54 frames): a new spray every 60 frames, so the spawn is part of the average.
        return AllocationProbe.bytesPerFrame(i -> {
            if (i % BURST_CYCLE_FRAMES == 0) blood.spray(BLOOD_X, BLOOD_Y, 1, BLOOD_FLOOR, empowered);
            blood.update(STEP);
            blood.render(batch);
        });
    }

    @Test void oneBloodSprayOverItsWholeLife() { assertWithinBudget("one blood spray", BLOOD_SPRAY_CEILING, blood(false)); }
    @Test void oneEmpoweredBloodSprayOverItsWholeLife() {
        assertWithinBudget("one empowered blood spray", BLOOD_EMPOWERED_SPRAY_CEILING, blood(true));
    }

    /** forest-4's boss room, by name so a room inserted before it cannot move these scenarios elsewhere; fails without a boss. */
    private Level bossRoom() {
        Level level = harness.room("forest-4", "forest-boss");
        assertNotNull(level.boss(), "the boss room holds the boss: without it the boss bar draws nothing");
        return level;
    }

    private double room(String map, int index) { return roomBytes(harness.roomOf(map, index)); }

    private double roomBytes(Level level) {
        Rectangle view = new Rectangle(level.ground.bounds());
        return AllocationProbe.bytesPerFrame(i -> { level.update(STEP); level.render(batch, view); });
    }

    /** The forest-2 room with its 24 gameplay fireflies (#472): their update and the additive blend switch around their render, through the real {@code Level.update} and {@code Level.render}. */
    @Test void forest2RoomWithFireflies() {
        Level level = withTorches(harness.roomOf("forest-2", 0), 192, 192, 5, 32, 224, 300);
        assertWithinBudget("forest-2 room 0 with fireflies", FOREST_2_FIREFLIES_CEILING, roomBytes(level));
        assertBurning(level, 2);
    }

    /** The measured room still held its torches, alight: a ceiling alone would pass without them. */
    private static void assertBurning(Level level, int torches) {
        int burning = 0;
        for (Object o : level.objects) if (o instanceof Torch torch && torch.isBurning() && !torch.isRemoved()) burning++;
        assertEquals(torches, burning, "burning torches in the measured room");
    }

    /** {@link #bossRoom} with the arena's five torches as they stood until #1180. */
    private Level torchlitBossRoom() {
        return withTorches(bossRoom(), 160, 224, 300, 240, 176, 300, 336, 128, 300, 416, 176, 300, 496, 224, 300);
    }

    /**
     * Burning torches added to a loaded room: each entry is x, top, intensity. No Forest map stands one since #1180; these are the places
     * the measured scenes had, so their ceilings still cover a room with torches.
     */
    private Level withTorches(Level level, int... torches) {
        for (int i = 0; i < torches.length; i += 3)
            level.objects.add(new Torch(harness.assets(), torches[i] + 8, torches[i + 1] + 8, TORCH_SIZE, TORCH_SIZE, torches[i + 2], ""));
        return level;
    }

    /** The boss room with an empowered spray every {@link #BURST_CYCLE_FRAMES} frames through {@code Level.blood}: the level path, not just the system. */
    @Test void forest2Room3WithBlood() {
        Level level = torchlitBossRoom();
        Rectangle view = new Rectangle(level.ground.bounds());
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % BURST_CYCLE_FRAMES == 0) level.fx.blood.spray(BLOOD_X, BLOOD_Y, 1, BLOOD_FLOOR, true);
            level.update(STEP); level.render(batch, view);
        });
        assertWithinBudget("forest-2 room 2 with blood", FOREST_2_ROOM_2_BLOOD_CEILING, bytes);
        assertBurning(level, 5);
    }

    /** A sword kill sprays a light burst through {@code Level.fx.blood} every {@link #BURST_CYCLE_FRAMES} frames in the boss room (the level path of #319). */
    @Test void forest2Room3WithMobKillBlood() {
        Level level = torchlitBossRoom();
        Rectangle view = new Rectangle(level.ground.bounds());
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % BURST_CYCLE_FRAMES == 0) level.fx.blood.sprayLight(BLOOD_X, BLOOD_Y, 1, BLOOD_FLOOR);
            level.update(STEP); level.render(batch, view);
        });
        assertWithinBudget("forest-2 room 2 with mob kill blood", FOREST_2_ROOM_2_BLOOD_CEILING, bytes);
        assertBurning(level, 5);
    }

    /**
     * The parallax layers and the room's foreground of forest-1's mob room (#236), update, {@code renderBack} and {@code renderFront}
     * through the {@link NoopBatch} with a real 640x360 view: the camera sweeps the room's 160 px and back every
     * {@value #PARALLAX_SWEEP_FRAMES} frames while its top swings between the room top and the floor camera top (8 px apart), so every layer, the
     * cloud drift, the culling and the per-room foreground origin all run. Measured 0.0 B/frame in 3 runs (2026-11-19): index loops,
     * cached regions, no object per frame. Every forest-1 room scene below also draws these layers (its view is the room's rect).
     */
    static final double PARALLAX_CEILING = 8;
    private static final int PARALLAX_SWEEP_FRAMES = 320;
    private static final float PARALLAX_CAMERA_SPAN = 160, PARALLAX_TOP_HIGH = 0, PARALLAX_TOP_FLOOR = 8;
    @Test void forest1ParallaxLayersAndForeground() {
        Rectangle view = new Rectangle(0, 0, 640, 360);
        Level level = harness.room("forest-1", "forest-1-mob", () -> view);
        assertTrue(level.map().foregroundGroups.stream().anyMatch(g -> g.name.equals("foreground-near-forest-1-mob")), "the measured room draws its near group too (D143)");
        Rectangle room = new Rectangle(level.ground.bounds());
        com.jlogicsoftware.kimeria.world.ParallaxRenderer parallax = new com.jlogicsoftware.kimeria.world.ParallaxRenderer(level.worldMap());
        parallax.enter(level.roomMaps().get(level.currentRoomIndex())); // the room's own layers and foreground (#977)
        float originY = com.jlogicsoftware.kimeria.world.ParallaxRenderer.originY(room, view.height);
        batch.record(1 << 16); // the log is allocated once here, then only written: the probe sees no allocation
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            float t = (i % PARALLAX_SWEEP_FRAMES) / (float) PARALLAX_SWEEP_FRAMES;
            float sweep = t < 0.5f ? t * 2 : 2 - t * 2;
            view.x = room.x + PARALLAX_CAMERA_SPAN * sweep;
            view.y = PARALLAX_TOP_HIGH + (PARALLAX_TOP_FLOOR - PARALLAX_TOP_HIGH) * sweep;
            parallax.update(STEP);
            parallax.renderBack(batch, view, originY);
            parallax.renderFront(batch, view, originY);
        });
        assertTrue(batch.drawnCount() > 0, "the scenario must actually draw layers");
        assertWithinBudget("forest-1 parallax layers and foreground", PARALLAX_CEILING, bytes);
    }

    /** The Swamp's back pass with its fog (D353) through a GL that only counts, so the shader path runs: the clock, the uniforms and the three quads, every frame. */
    @Test void swampParallaxLayersWithTheirFog() {
        Application previousApp = Gdx.app;
        try {
            Gdx.app = (Application) Proxy.newProxyInstance(Application.class.getClassLoader(), new Class<?>[]{Application.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getType" -> Application.ApplicationType.Desktop;
                    case "hashCode" -> System.identityHashCode(proxy); // libGDX keys its managed textures by the application
                    case "equals" -> proxy == args[0];
                    default -> null;
                });
            Gdx.gl = Gdx.gl20 = new StubGL20();
            Shaders.dispose();
            FogNoise.dispose();
            Rectangle view = new Rectangle(0, PARALLAX_TOP_FLOOR, 640, 360);
            Level level = harness.roomOf("swamp-1", 0);
            ParallaxRenderer parallax = new ParallaxRenderer(level.worldMap());
            parallax.enter(level.roomMaps().get(level.currentRoomIndex()));
            batch.resetCounts();
            double bytes = AllocationProbe.bytesPerFrame(i -> {
                view.x = i % PARALLAX_SWEEP_FRAMES;
                parallax.update(STEP);
                parallax.renderBack(batch, view, PARALLAX_TOP_FLOOR);
            });
            assertTrue(batch.croppedCount() > 0, "the fog must actually be drawn in this scenario");
            assertWithinBudget("swamp parallax layers and fog", PARALLAX_CEILING, bytes);
        } finally {
            Shaders.dispose();
            FogNoise.dispose();
            Gdx.app = previousApp;
        }
    }

    /** A cave side room's back pass (#873): the two rock layers and the factor-1 layers over them, under the same ceiling as the forest's. */
    @Test void caveSideRoomLayers() {
        Rectangle view = new Rectangle(0, 8, 640, 360);
        Level level = harness.room("forest-3", "forest-copse", () -> view);
        Rectangle decoy = level.roomLayout.decoyNamed("forest-copse-den").rect();
        level.player.position.set(decoy.x + decoy.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, decoy.y + decoy.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        level.beginLeaving();
        level.enterNextRoom(new Player(harness.assets(), harness.game(), 0, 0)); // the den has a map of its own (#977): its rock layers are the ones entered below
        assertEquals("forest-copse-den", level.currentRoomName());
        com.jlogicsoftware.kimeria.world.ParallaxRenderer parallax = new com.jlogicsoftware.kimeria.world.ParallaxRenderer(level.worldMap());
        parallax.enter(level.roomMaps().get(level.currentRoomIndex())); // without it the renderer draws the shared backdrop (sky to mid), never the den's rock
        view.x = level.ground.bounds().x;
        batch.record(1 << 16); // the log is allocated once here, then only written: the probe sees no allocation
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            parallax.update(STEP);
            parallax.renderBack(batch, view, PARALLAX_TOP_FLOOR, null, true);
        });
        assertTrue(batch.drawnCount() > 0, "the scenario must actually draw layers");
        assertWithinBudget("cave side room layers", PARALLAX_CEILING, bytes);
    }

    /**
     * The first tall cave (#981, D309): {@code forest-burrow-cave}, 544 px high, with its crowd, through the real {@code Level.update} and {@code Level.render}
     * while the camera sweeps its whole 184 px, and its back pass (the rock layers over the added rows) drawn at every camera. Nothing per frame changed with the height (the
     * camera, the layers and the crowd were already allocation free), so this is a cheap scene under the usual ceilings: the layers under {@code PARALLAX_CEILING}, the
     * room with its crowd under {@link #TALL_CAVE_CEILING} (the harness's own cost, about 430 B a frame, as the other room scenes), and no more than the flat {@code forest-weir-den}
     * run through the same code, plus {@link #TALL_CAVE_MARGIN}.
     */
    @Test void theTallCaveAtEveryCamera() {
        Level level = sideRoom("forest-2", "forest-burrow-cave");
        harness.invulnerable = true;
        Rectangle room = level.ground.bounds();
        assertEquals(544, room.height, 0f);
        Rectangle view = new Rectangle(room.x, 0, 640, 360);
        com.jlogicsoftware.kimeria.world.ParallaxRenderer parallax = new com.jlogicsoftware.kimeria.world.ParallaxRenderer(level.worldMap());
        parallax.enter(level.roomMaps().get(level.currentRoomIndex()));
        batch.record(1 << 16);
        double layers = AllocationProbe.bytesPerFrame(i -> {
            view.y = 184 * (1 + (float) Math.sin(i / 40.0)) / 2;
            parallax.update(STEP);
            parallax.renderBack(batch, view, 184, null, true);
        });
        assertTrue(batch.drawnCount() > 0, "the scenario must actually draw layers");
        assertWithinBudget("tall cave layers at every camera", PARALLAX_CEILING, layers);
        double crowd = wholeCave(level, 184), flat = wholeCave(sideRoom("forest-2", "forest-weir-den"), 0);
        System.out.printf(java.util.Locale.ROOT, "ALLOCATION forest-burrow-cave: layers %.1f B/frame, the room with its crowd %.1f B/frame (the flat forest-weir-den, the same code: %.1f)%n", layers, crowd, flat);
        assertWithinBudget("the tall cave with its crowd", TALL_CAVE_CEILING, crowd);
        assertTrue(crowd <= flat + TALL_CAVE_MARGIN, "the tall cave costs " + crowd + " B/frame, the flat den " + flat + ": its height must add nothing");
    }

    /** What the tall cave's room costs a frame: {@code Level.update} and {@code Level.render} with its crowd, the hero invulnerable, the camera sweeping {@code span} px. The harness's own cost is about 430 B/frame (see {@link #FOREST_1_LEVER_CEILING}). */
    private double wholeCave(Level level, float span) {
        Rectangle room = level.ground.bounds();
        Rectangle whole = new Rectangle(room.x, 0, 640, 360);
        return AllocationProbe.bytesPerFrame(i -> {
            if (i % 600 == 0) level.resetCurrentRoom(new Player(harness.assets(), harness.game(), 0, 0));
            whole.y = span * (1 + (float) Math.sin(i / 40.0)) / 2;
            level.update(STEP);
            level.render(batch, whole);
        });
    }

    /** The tall cave with its crowd, the camera sweeping its 184 px: the harness's own cost (about 430 B/frame) and the crowd's drawing; measured against the flat cave with the same code, see {@link #theTallCaveAtEveryCamera}. */
    static final double TALL_CAVE_CEILING = 620;
    /** What the tall cave may cost over the flat den run through the same code: the two have different crowds, 531.0 against 539.0 measured. */
    static final double TALL_CAVE_MARGIN = 40;

    /**
     * The wind's own cost (#593, D163) in forest-0's wall room (crown, mid and grove spots, the room's real trap columns and protected
     * boxes): {@code Wind.update}, the layer bases, {@code CrownGlintFx.update}, the parallax back pass with the glints drawn between
     * its layers and the crown glints, every frame, while the camera sweeps the room, over more than two gusts and their calm. Measured
     * 0.0, 0.0 and 0.1 B/frame in 3 runs (2026-11-28, leaf patches drawn run by run); the same 8 B ceiling as the other isolated effects.
     */
    static final double WIND_GLINTS_CEILING = 8;
    private static final int WIND_SWEEP_FRAMES = 600;

    /** 0 to 1 and back over one cycle {@code t} of 0 to 1. */
    private static float sweep(float t) { return t < 0.5f ? t * 2 : 2 - t * 2; }

    @Test void windGustsAndCrownGlintsOverWholeGusts() {
        Rectangle view = new Rectangle(0, 8, 640, 360);
        Level level = harness.room("forest-0", "forest-0-wall", () -> view);
        Rectangle room = new Rectangle(level.ground.bounds());
        Wind wind = level.wind();
        CrownGlintFx glints = level.glints();
        ParallaxRenderer parallax = new ParallaxRenderer(level.worldMap());
        parallax.enter(level.roomMaps().get(level.currentRoomIndex()));
        int mid = WindSpots.layerIndex(level.worldMap(), CrownGlintFx.MID), grove = WindSpots.layerIndex(level.worldMap(), CrownGlintFx.GROVE);
        ParallaxRenderer.LayerOverlay overlay = new ParallaxRenderer.LayerOverlay() {
            @Override public void afterLayer(com.badlogic.gdx.graphics.g2d.Batch b, int layer, float baseX, float baseY) {
                if (layer == grove) glints.render(b, CrownGlintFx.GROVE, baseX, baseY);
                else if (layer == mid) glints.render(b, CrownGlintFx.MID, baseX, baseY);
            }
        };
        float originY = ParallaxRenderer.originY(room, view.height);
        int[] peak = new int[CrownGlintFx.DEPTHS];
        batch.record(1 << 16); // the log is allocated once here, then only written: the probe sees no allocation
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            float t = (i % WIND_SWEEP_FRAMES) / (float) WIND_SWEEP_FRAMES;
            view.x = room.x + Math.max(0, room.width - view.width) * sweep(t);
            wind.update(STEP);
            view.y = originY * sweep(t); // the camera eases between the room top and the floor camera top (D154), never snapped
            glints.setLayerBase(CrownGlintFx.MID, parallax.sharedBaseX(mid, view.x),
                ParallaxRenderer.layerBaseY(level.worldMap().sceneryLayers.get(mid), view.y, originY));
            glints.setLayerBase(CrownGlintFx.GROVE, parallax.sharedBaseX(grove, view.x),
                ParallaxRenderer.layerBaseY(level.worldMap().sceneryLayers.get(grove), view.y, originY));
            glints.update(STEP, wind, view);
            parallax.renderBack(batch, view, originY, overlay);
            glints.render(batch, CrownGlintFx.CROWN, 0, 0);
            for (int d = 0; d < CrownGlintFx.DEPTHS; d++) peak[d] = Math.max(peak[d], glints.particles(d).count());
        });
        assertTrue(wind.gust() >= 2, "the scenario must run over whole gusts: " + wind.gust());
        for (int d = 0; d < CrownGlintFx.DEPTHS; d++) assertTrue(peak[d] > 0, "depth " + d + " must light in this scenario");
        assertWithinBudget("wind gusts and crown glints", WIND_GLINTS_CEILING, bytes);
    }

    /** The first-RedMob room (#375): the mob asleep, the refill. */
    @Test void forest1MobRoom() { assertWithinBudget("forest-1 mob room", FOREST_1_MOB_CEILING, room("forest-1", 0)); }
    /** The trap course (the puffball, the second RedMob, the rotten log over the pit), room 4 since #500 (D110) split the escalators off it. */
    @Test void forest1() { assertWithinBudget("forest-1", FOREST_1_CEILING, room("forest-1", 3)); }
    /** The escalator room (the falling platforms, two running escalators, the lever and its wall), room 3 since #500 (D110). */
    @Test void forest1EscalatorsRoom() { assertWithinBudget("forest-1 escalators room", FOREST_1_ESCALATORS_CEILING, room("forest-1", 2)); }
    @Test void forest1RouteRoom() { assertWithinBudget("forest-1 route room", FOREST_1_ROUTE_CEILING, room("forest-1", 8)); }
    /** The guard room (#104, D68): the RedMob asleep in its tunnel, the puffball cycling (swell and cloud included), a lever, a raised ladder, the roof and its refill. */
    @Test void forest1GuardRoom() { assertWithinBudget("forest-1 guard room", FOREST_1_GUARD_CEILING, room("forest-1", 9)); }

    /** The tree room (#349, D80): two trunks, five rotten branches at rest, six sound branches. */
    @Test void forest1TreeRoom() { assertWithinBudget("forest-1 tree room", FOREST_1_TREE_CEILING, room("forest-1", 11)); } // the tree room is room 12 (index 11) since #500 (D110), index 10 since the spider rooms (#484)
    /** The lever lesson room (#418, D86): a running lift, a lever, a raised ladder. */
    @Test void forest1LeverRoom() { assertWithinBudget("forest-1 lever room", FOREST_1_LEVER_CEILING, room("forest-1", 4)); }
    /** The deadfall room at rest (#363): the tied log, the bough, the vine, the trunk. */
    @Test void forest1DeadfallRoom() { assertWithinBudget("forest-1 deadfall room", FOREST_1_DEADFALL_CEILING, room("forest-1", 1)); }
    /** The bramble room (#364): the bramble cycling (its arm grows and retracts during the measurement), the static ladder. */
    @Test void forest1BrambleRoom() { assertWithinBudget("forest-1 bramble room", FOREST_1_BRAMBLE_CEILING, room("forest-1", 6)); }
    @Test void forest1HiveRoom() { assertWithinBudget("forest-1 hive room", FOREST_1_HIVE_CEILING, room("forest-1", 10)); }
    /** The fissure room (#366, D91): two ember fissures out of step, cycling through warnings, jets and sparks, one under a branch. */
    @Test void forest2FissureRoom() { assertWithinBudget("forest-2 fissure room", FOREST_2_FISSURE_CEILING, room("forest-2", 2)); }

    /**
     * #856 (D205): the side room {@code forest-fork-den} with its whole crowd alive (two screens since #1000: 6 beetles, 6 flying beetles, 5 spiders, 13 bats, 12 mosquito swarms, 6 thorn roots; 4 stones to throw and 20 that fall),
     * through the real {@code Level.update} and {@code Level.render}, the way the first decoy's den is measured: the invulnerable hero walks the room right and
     * left (150 frames each way, on the floor as far as the first platform), so the monsters notice, chase, wind up and strike on the measured frames. The beetles
     * burst on him, which is their one act, so every {@value #DEN_CYCLE_FRAMES} frames the room is reset (the crowd is rebuilt whole, the hero goes back to the
     * entrance). The same den with every enemy and thorn root removed after each reset, driven by the same frame code, is the baseline: the difference is the
     * crowd's own cost, held to the 8 B of every other monster ({@link #FOREST_FORK_DEN_CROWD_CEILING}). The harness's cost and the reset, the same in both,
     * cancel; the reset's own bytes are printed with the run, not asserted. The two dens are measured as the median of paired one-cycle windows (D210).
     */
    @Test void forestForkDenWithItsWholeCrowdAlive() {
        Level[] dens = {den(), den()};   // 0: the whole crowd; 1: the comparison, without it
        harness.invulnerable = true;
        Rectangle[] views = new Rectangle[2];
        Runnable[] resets = new Runnable[2];
        double[] resetBytes = new double[2];
        for (int d = 0; d < 2; d++) {
            Level level = dens[d];
            boolean crowd = d == 0;
            views[d] = new Rectangle(level.ground.bounds());
            Runnable reset = () -> {
                level.resetCurrentRoom(new Player(harness.assets(), harness.game(), 0, 0));
                if (!crowd) level.objects.removeIf(o -> o instanceof com.jlogicsoftware.kimeria.entity.enemy.Enemy<?> || o instanceof com.jlogicsoftware.kimeria.entity.objects.ThornTrap);
            };
            resets[d] = reset;
            reset.run();
            resetBytes[d] = AllocationProbe.bytesPerFrame(i -> { if (i % DEN_CYCLE_FRAMES == 0) reset.run(); });
        }
        int[] den = new int[1];
        // Per den: least alive at a cycle's start, least alive at a cycle's end, frames at the exit or outside it, farthest x into the room, frames the hero was hit.
        double[][] seen = {{Double.MAX_VALUE, Double.MAX_VALUE, 0, 0, 0}, {Double.MAX_VALUE, Double.MAX_VALUE, 0, 0, 0}};
        AllocationProbe.Frame frame = i -> {
            Level level = dens[den[0]];
            double[] saw = seen[den[0]];
            if (i % DEN_CYCLE_FRAMES == 0) resets[den[0]].run();
            if (i % 150 == 0) { harness.held.clear(); harness.held.add((i / 150) % 2 == 0 ? com.badlogic.gdx.Input.Keys.D : com.badlogic.gdx.Input.Keys.A); } // the harness's HashSet allocates per change: the key flips every 150 frames
            if (i % DEN_CYCLE_FRAMES == 0) saw[0] = Math.min(saw[0], crowdAlive(level));
            level.update(STEP); level.render(batch, views[den[0]]);
            if (level.atRoomExit() || !level.inSideRoom()) saw[2]++;
            saw[3] = Math.max(saw[3], level.player.position.x - level.ground.bounds().x);
            if (level.player.isGotHit()) saw[4]++;
            if (i % DEN_CYCLE_FRAMES == DEN_CYCLE_FRAMES - 1) saw[1] = Math.min(saw[1], crowdAlive(level));
        };
        double crowd = AllocationProbe.medianPairedDifference(DEN_PAIRS, DEN_CYCLE_FRAMES, () -> den[0] = 0, frame, () -> den[0] = 1, frame);
        harness.held.clear();
        assertEquals(48, seen[0][0], "the den's whole crowd is alive when each cycle starts");
        assertEquals(0, seen[1][0], "no enemy or thorn root is left in the comparison run");
        assertEquals(0, seen[0][2], "the hero never reached the den's exit or left it");
        assertEquals(0, seen[1][2], "the comparison hero never reached the den's exit or left it");
        assertTrue(seen[0][3] > 200, "the hero walked the den: farthest x " + seen[0][3] + " px into it");
        assertTrue(seen[0][1] < 48, "the crowd acted: in the worst cycle " + seen[0][1] + " of its 48 were still there at its end (the beetles burst on the hero)");
        System.out.printf(java.util.Locale.ROOT, "ALLOCATION forest-fork-den: median crowd %.1f B/frame over %d pairs (reset %.1f with the crowd, %.1f without); alive at a cycle's start (least) %.0f, end (least) %.0f; hero hit %.0f frames%n",
            crowd, DEN_PAIRS, resetBytes[0], resetBytes[1], seen[0][0], seen[0][1], seen[0][4]);
        assertWithinBudget("forest-fork-den, the crowd's own cost", FOREST_FORK_DEN_CROWD_CEILING, crowd);
    }

    private static final int DEN_CYCLE_FRAMES = 300, DEN_PAIRS = 15;
    /**
     * The crowd's own cost in the second decoy's den: the den with its whole crowd minus the same den with every enemy and thorn root removed after each reset,
     * the median of {@value #DEN_PAIRS} paired one-cycle windows (D210), the hero never hit. Measured 0.3 B/frame in 500 runs of the class (2026-12-07).
     * The first version of this scene (94 B/frame) was not like for like: its hero was hit at frame 275 and stood still for the rest of the window, and the baseline ran
     * another code path (the hero left by the exit).
     */
    static final double FOREST_FORK_DEN_CROWD_CEILING = 8;

    /** The den of the second decoy room (#856), entered through its decoy. */
    private Level den() { return sideRoom("forest-3", "forest-fork-den"); }

    /** Side room {@code side} of a level, entered through its decoy as in the game. */
    private Level sideRoom(String map, String side) {
        Level level = harness.roomOf(map, 0);
        com.jlogicsoftware.kimeria.world.RoomLayout.Decoy decoy = level.roomLayout.decoyNamed(side);
        level = harness.room(map, level.roomLayout.rooms.get(decoy.longRoom()).id());
        Rectangle portal = level.roomLayout.decoyNamed(side).rect();
        level.player.position.set(portal.x + portal.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, portal.y + portal.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        level.beginLeaving();
        level.enterNextRoom(new Player(harness.assets(), harness.game(), 0, 0));
        assertTrue(level.inSideRoom());
        assertEquals(side, level.currentRoomName());
        return level;
    }

    /** What the flyers of #1103's largest cave cost of their own; see {@link #theLargestCavesFlyersAtOnce}. The same 8 B ceiling as every other monster. */
    static final double CAVE_FLYERS_CEILING = 8;
    private static final int CAVE_BATS = 19, CAVE_SWARMS = 19, CAVE_WINDOW_FRAMES = 300, CAVE_PAIRS = 15;

    /**
     * Nineteen bats and nineteen mosquito swarms at once (#1103: the last cave of the Forest has as many) in the widest cave, {@code forest-pale-cave} (1280 px),
     * all flying, updated, tested against the hero and drawn every frame, against the same cave without them: the median of paired windows (D210). The time of a
     * frame of each is printed, not asserted: it depends on the machine.
     */
    @Test void theLargestCavesFlyersAtOnce() {
        Level[] caves = {paleCave(), paleCave()};   // 0: with the flyers; 1: the comparison
        harness.invulnerable = true;
        Level full = caves[0];
        Rectangle room = full.ground.bounds();
        Rectangle[] views = {new Rectangle(room), new Rectangle(caves[1].ground.bounds())};
        for (Level cave : caves) cave.objects.removeIf(o -> o instanceof com.jlogicsoftware.kimeria.entity.enemy.Bat || o instanceof MosquitoSwarm);
        for (int i = 0; i < CAVE_BATS + CAVE_SWARMS; i++) {
            boolean vertical = i % 4 < 2;
            float x = room.x + 120 + 30 * i, y = room.y + 60 + 35 * (i % 6);
            com.jlogicsoftware.kimeria.entity.enemy.Enemy<?> flyer = i % 2 == 0
                ? new com.jlogicsoftware.kimeria.entity.enemy.Bat(harness.assets(), harness.game(), x, y, 16, 16, vertical, i % 3, 3)
                : new MosquitoSwarm(harness.assets(), harness.game(), x, y, vertical, i % 3, 3);
            flyer.setPlayer(full.player);
            flyer.setRoom(full.ground, full.fx);
            full.objects.add(flyer);
        }
        int[] cave = new int[1], flying = {Integer.MAX_VALUE, 0};
        long[] nanos = new long[2], frames = new long[2];
        AllocationProbe.Frame frame = i -> {
            int c = cave[0];
            long from = System.nanoTime();
            caves[c].update(STEP);
            caves[c].render(batch, views[c]);
            nanos[c] += System.nanoTime() - from;
            frames[c]++;
            if (i % CAVE_WINDOW_FRAMES == 0) { int n = flyersAlive(caves[c]); flying[c] = c == 0 ? Math.min(flying[c], n) : Math.max(flying[c], n); }
        };
        double bytes = AllocationProbe.medianPairedDifference(CAVE_PAIRS, CAVE_WINDOW_FRAMES, () -> cave[0] = 0, frame, () -> cave[0] = 1, frame);
        assertEquals(CAVE_BATS + CAVE_SWARMS, flying[0], "all of them fly all the time");
        assertEquals(0, flying[1], "and none in the comparison");
        System.out.printf(java.util.Locale.ROOT, "ALLOCATION the largest cave's %d flyers: %.1f B/frame; update and render %.1f us a frame with them, %.1f us without%n",
            CAVE_BATS + CAVE_SWARMS, bytes, nanos[0] / 1e3 / frames[0], nanos[1] / 1e3 / frames[1]);
        assertWithinBudget("nineteen bats and nineteen swarms in one cave", CAVE_FLYERS_CEILING, bytes);
    }

    private static int flyersAlive(Level level) {
        int alive = 0;
        for (int i = 0; i < level.objects.size(); i++) {
            Object o = level.objects.get(i);
            if (o instanceof com.jlogicsoftware.kimeria.entity.enemy.Bat b && !b.isDefeated() || o instanceof MosquitoSwarm s && !s.isDefeated()) alive++;
        }
        return alive;
    }

    /** The widest cave, entered through its decoy. */
    private Level paleCave() { return sideRoom("forest-4", "forest-pale-cave"); }

    private static int crowdAlive(Level level) {
        int alive = 0;
        for (int i = 0; i < level.objects.size(); i++) {
            Object o = level.objects.get(i);
            if ((o instanceof com.jlogicsoftware.kimeria.entity.enemy.Enemy<?> e && !e.isDefeated()) || o instanceof com.jlogicsoftware.kimeria.entity.objects.ThornTrap) alive++;
        }
        return alive;
    }

    /**
     * Deadfalls tripped in turn (#363): one stays tied (the hero far), and the hero's box steps onto the vine of the next one
     * every {@value #DEADFALL_CYCLE_FRAMES} frames, so the measured window holds the warning (strain, slip), the swing with its
     * kill test, the catch with the listener and the caught state; {@code update} and {@code render} (ropes, log, bough, vine)
     * every frame. The traps are built before the probe and the hero box is moved, never rebuilt.
     */
    @Test void deadfallTripAndSwing() {
        Rectangle far = new Rectangle(FUNGUS_FAR_X, FUNGUS_FLOOR - HERO_HEIGHT, HERO_WIDTH, HERO_HEIGHT);
        Rectangle hero = new Rectangle(-FUNGUS_FAR_X, FUNGUS_FLOOR - HERO_HEIGHT, HERO_WIDTH, HERO_HEIGHT);
        int[] caught = new int[1];
        DeadfallTrap.Listener listener = new DeadfallTrap.Listener() {
            @Override public void tripped(DeadfallTrap trap) { }
            @Override public void caught(DeadfallTrap trap) { caught[0]++; }
        };
        Runnable none = () -> { };
        float y = FUNGUS_FLOOR - DeadfallTrap.FLOOR_BELOW_PIVOT - DeadfallTrap.PIVOT_Y;
        DeadfallTrap tied = new DeadfallTrap(harness.assets(), harness.game().trapWarnings(), -DEADFALL_SPACING, y, false, () -> far, none, listener);
        DeadfallTrap[] traps = new DeadfallTrap[DEADFALL_CYCLES];
        for (int k = 0; k < traps.length; k++)
            traps[k] = new DeadfallTrap(harness.assets(), harness.game().trapWarnings(), k * DEADFALL_SPACING, y, k % 2 == 1, () -> hero, none, listener);
        float[] vineX = new float[traps.length];
        for (int k = 0; k < traps.length; k++) vineX[k] = traps[k].vineBox().x;
        boolean[] seen = new boolean[DeadfallTrap.Phase.values().length];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = Math.min(i / DEADFALL_CYCLE_FRAMES, traps.length - 1);
            hero.x = vineX[k];
            tied.update(STEP); tied.render(batch);
            for (DeadfallTrap trap : traps) { trap.update(STEP); trap.render(batch); }
            if (i >= AllocationProbe.WARMUP_FRAMES) seen[traps[k].phase().ordinal()] = true;
        });
        for (DeadfallTrap.Phase phase : DeadfallTrap.Phase.values())
            assertTrue(seen[phase.ordinal()] || phase == DeadfallTrap.Phase.TIED, "the measured window must hold a deadfall in " + phase);
        assertEquals(DeadfallTrap.Phase.TIED, tied.phase(), "the far deadfall stays tied");
        assertTrue(caught[0] >= DEADFALL_CYCLES - 2, "the swings ran to the catch: " + caught[0]);
        assertWithinBudget("deadfalls tripped in turn", DEADFALL_CEILING, bytes);
    }

    /**
     * Rolling trunks released in turn (#951, D221): the hero of each stands left of its trigger line until its cycle, then steps over it, so the measured window
     * holds the warning (rocking, the stake's strain), the roll (a hop down a step, the hollow, the lethal circle against the hero's box and the rumble beat),
     * the break (bark chips, the listener) and the broken state with its specks; {@code update} and {@code render} every frame. The trunks are built before the
     * probe and the heroes are moved, never rebuilt.
     */
    @Test void rollingTrunksReleasedInTurn() {
        java.util.List<float[]> solids = java.util.List.of(new float[] {-400, 320, 800, 720}, new float[] {380, 304, 480, 320}, new float[] {60, 304, 76, 320}); // x0, y0, x1, y1
        RollingTrunk.Course course = RollingTrunk.course(424, 304, -1, solids, -400);
        assertTrue(course.wall && course.last < 400, "the course ends on the wall: " + course.last);
        int[] events = new int[4];
        RollingTrunk.Listener listener = new RollingTrunk.Listener() {
            @Override public void warned(RollingTrunk trunk) { events[0]++; }
            @Override public void released(RollingTrunk trunk) { events[1]++; }
            @Override public void rumbled(RollingTrunk trunk) { events[2]++; }
            @Override public void broke(RollingTrunk trunk) { events[3]++; }
        };
        Rectangle[] heroes = new Rectangle[ROLLING_CYCLES];
        RollingTrunk[] trunks = new RollingTrunk[ROLLING_CYCLES];
        for (int k = 0; k < trunks.length; k++) {
            Rectangle hero = heroes[k] = new Rectangle(ROLLING_LINE - 60, 320 - HERO_HEIGHT, HERO_WIDTH, HERO_HEIGHT);
            trunks[k] = new RollingTrunk(harness.assets(), harness.game().trapWarnings(), 400, 256, ROLLING_LINE, course, () -> hero, listener);
        }
        boolean[] seen = new boolean[RollingTrunk.Phase.values().length];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = Math.min(i / ROLLING_CYCLE_FRAMES, trunks.length - 1);
            if (i % ROLLING_CYCLE_FRAMES == 0) heroes[k].x = ROLLING_LINE + 4;
            for (RollingTrunk trunk : trunks) { trunk.update(STEP); trunk.render(batch); }
            if (i >= AllocationProbe.WARMUP_FRAMES) seen[trunks[k].phase().ordinal()] = true;
        });
        for (RollingTrunk.Phase phase : RollingTrunk.Phase.values()) assertTrue(seen[phase.ordinal()] || phase == RollingTrunk.Phase.REST, "the measured window must hold a trunk in " + phase);
        assertTrue(events[0] >= ROLLING_CYCLES - 1 && events[1] >= ROLLING_CYCLES - 1 && events[2] > events[1] && events[3] >= ROLLING_CYCLES - 2, "every cycle ran: " + java.util.Arrays.toString(events));
        assertWithinBudget("rolling trunks released in turn", ROLLING_TRUNK_CEILING, bytes);
    }

    /**
     * The tree room with the hero riding a rotten branch down (D69 path: the snap to a sinking platform, the solid-floor guard, then the floor):
     * every {@value #RIDE_CYCLE_FRAMES} frames the top branch is restored intact and the hero is stood on it, so its warning, its crumble frames,
     * its fall with the hero and its removal all run inside the measured window. Each trigger spawns the shared warning light (a Torch), as the log's does.
     */
    @Test void forest1TreeRoomRidingARottenBranchDown() {
        Level level = harness.roomOf("forest-1", 11); // the tree room (#365 put the hive room before it, #484 the two spider rooms)
        Rectangle view = new Rectangle(level.ground.bounds());
        FallingPlatform top = level.ground.fallingPlatforms.get(level.ground.fallingPlatforms.size() - 1);
        FallingPlatform.Snapshot intact = top.snapshot();
        boolean[] rode = new boolean[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % RIDE_CYCLE_FRAMES == 0) {
                if (!level.ground.fallingPlatforms.contains(top)) level.ground.fallingPlatforms.add(top);
                top.restore(intact);
                level.player.position.set(top.getX() + top.getWidth() / 2 - HERO_CENTRE_OFFSET_X, top.getY() - HERO_FRAME_SIZE);
                level.player.velocity.setZero();
            }
            level.update(STEP); level.render(batch, view);
            if (level.player.isGotHit()) throw new AssertionError("the hero was hit at frame " + i);
            rode[0] |= top.isFalling() && top.getY() > intact.y() + RIDE_CHECK_DROP;
        });
        assertTrue(rode[0], "the scene must have the branch fall");
        assertWithinBudget("forest-1 tree room, riding a rotten branch down", FOREST_1_TREE_RIDE_CEILING, bytes);
    }
    /** A rotten branch warns 1 s, then falls 200 px in 1.5 s; 4 s also lets the hero land on the floor and stand. */
    private static final int RIDE_CYCLE_FRAMES = 240;
    private static final float HERO_FRAME_SIZE = 48, RIDE_CHECK_DROP = 32;

    /**
     * The guard room with the RedMob awake: every {@value #GUARD_CYCLE_FRAMES} frames, in the calm half of the puffball's cycle, the hero is put for one
     * frame within the guard's whip and then back at the entrance, so the guard's attack (wind-up, strike, recovery: 48 frames) runs over and over
     * against nobody: the hero is never hurt and nothing dies. The puffball's swell and cloud run in the other half of every cycle.
     */
    @Test void forest1GuardRoomWithTheGuardAwake() {
        Level level = harness.roomOf("forest-1", 9);
        Rectangle view = new Rectangle(level.ground.bounds());
        var guard = level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.enemy.RedMob.class::isInstance)
            .map(com.jlogicsoftware.kimeria.entity.enemy.RedMob.class::cast).findFirst().orElseThrow();
        boolean[] attacked = new boolean[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int phase = i % GUARD_CYCLE_FRAMES;
            if (phase == CALM_FRAME) {          // the whip's reach: the guard begins its attack
                level.player.position.set(HERO_AT_WHIP_X - HERO_CENTRE_OFFSET_X, ENTRANCE_Y);
                level.player.velocity.setZero();
            } else if (phase == CALM_FRAME + 1) {   // gone: the attack finishes on its own, hitting air
                level.player.position.set(ENTRANCE_X, ENTRANCE_Y);
                level.player.velocity.setZero();
            }
            level.update(STEP); level.render(batch, view);
            if (level.player.isGotHit()) throw new AssertionError("the hero was hit at frame " + i);
            attacked[0] |= guard.getState() == com.jlogicsoftware.kimeria.entity.enemy.RedMob.State.ATTACK;
        });
        assertTrue(attacked[0], "the scene must have the guard attack");
        assertWithinBudget("forest-1 guard room, guard awake", FOREST_1_GUARD_CEILING, bytes);
    }
    /** The puffball cycles every 4 s (240 frames) from phase 2.52 s (since #500, D110): the swell has 29 frames left, cloud 29-89, calm 89-221, the next swell from 221; the attack starts at frame 120 and takes 48 frames, so it ends at 168, before that swell. */
    private static final int GUARD_CYCLE_FRAMES = 240, CALM_FRAME = 120;
    /** forest-1-guard: the hero's hitbox centre sits {@code HeroBody.CENTRE} px right of {@code position.x}; the guard's whip reaches x 2394-2400 on the floor, so a hero centred at x 2390 is in it; the entrance is (2208, 272) since #500 (D110). */
    private static final float HERO_CENTRE_OFFSET_X = HeroBody.CENTRE, HERO_AT_WHIP_X = GUARD_ROOM_X + 278, ENTRANCE_X = GUARD_ROOM_X + 96, ENTRANCE_Y = 272;

    /** The route room with the hero standing on the lift the whole time, so the rider path of {@code Player} runs every frame (it allocated a {@code Vector2} each frame before the #187 review). */
    @Test void forest1RouteRoomRidingTheLift() {
        Level level = harness.roomOf("forest-1", 8);
        Rectangle view = new Rectangle(level.ground.bounds());
        var lift = level.ground.escalators.get(0);
        level.player.position.set(lift.getX() + lift.getWidth() / 2 - HeroBody.CENTRE, lift.getY() - 48); // centred: clear of the exit ledge beside it
        level.player.setOnGround(true); // standing on it (the catch-up margin is for a hero who stood, #725)
        for (int i = 0; i < 5; i++) level.update(STEP);
        org.junit.jupiter.api.Assertions.assertSame(lift, level.player.currentEscalator(), "the scene must have the hero riding");
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            level.update(STEP); level.render(batch, view);
            if (level.player.currentEscalator() != lift) throw new AssertionError("fell off the lift at frame " + i);
        });
        assertWithinBudget("forest-1 route room riding the lift", FOREST_1_ROUTE_CEILING, bytes);
    }

    /** The lever room with the hero standing on the lift the whole time (the rider path of {@code Player} runs every frame), as the route room's riding scene. */
    @Test void forest1LeverRoomRidingTheLift() {
        Level level = harness.roomOf("forest-1", 4);
        Rectangle view = new Rectangle(level.ground.bounds());
        var lift = level.ground.escalators.get(0);
        level.player.position.set(lift.getX() + 3, lift.getY() - 48);
        for (int i = 0; i < 5; i++) level.update(STEP);
        org.junit.jupiter.api.Assertions.assertSame(lift, level.player.currentEscalator(), "the scene must have the hero riding");
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            level.update(STEP); level.render(batch, view);
            if (level.player.currentEscalator() != lift) throw new AssertionError("fell off the lift at frame " + i);
        });
        assertWithinBudget("forest-1 lever room riding the lift", FOREST_1_LEVER_CEILING, bytes);
    }

    /** The lever room with the hero on the slab pulling the lever (a fresh Up) every {@value #PULL_CYCLE_FRAMES} frames: the ladder moves, the lift starts and stops, the lever animates. */
    @Test void forest1LeverRoomPullingTheLever() {
        Level level = harness.roomOf("forest-1", 4);
        Rectangle view = new Rectangle(level.ground.bounds());
        level.player.position.set(LEVER_ROOM_X + 208 + 8 - HERO_CENTRE_OFFSET_X, 208 - HERO_FRAME_SIZE); // the lever's centre (x 4528 + 8), standing on the slab
        for (int i = 0; i < 5; i++) level.update(STEP);
        org.junit.jupiter.api.Assertions.assertTrue(level.player.canInteract(), "the scene must have the lever in reach");
        boolean[] changed = new boolean[1];
        boolean lowered = level.ground.ladders.get(0).isLowered();
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int phase = i % PULL_CYCLE_FRAMES;
            harness.held.clear(); harness.pressed.clear();
            if (phase == 0 || phase == 1) harness.held.add(com.badlogic.gdx.Input.Keys.W);
            if (phase == 1) { harness.held.add(com.badlogic.gdx.Input.Keys.K); harness.pressed.add(com.badlogic.gdx.Input.Keys.K); }
            level.update(STEP); level.render(batch, view);
            if (level.ground.ladders.get(0).isLowered() != lowered) changed[0] = true;
        });
        harness.held.clear(); harness.pressed.clear();
        assertTrue(changed[0], "the scene must have the lever pulled");
        assertWithinBudget("forest-1 lever room, pulling the lever", FOREST_1_LEVER_CEILING, bytes);
    }
    private static final int PULL_CYCLE_FRAMES = 60;

    /** Measured 0.1, 0.1 and 0.1 B/frame in 3 runs (2026-11-22, #544, D124; the same 8 B ceiling as the other isolated effects): the fairy's own soft light and the lever's selected mark with its passive marks, {@code FairyGuide.update} and both render passes every frame. */
    static final double FAIRY_MARKS_CEILING = 8;

    /**
     * The fairy (#544, D124) isolated: her own soft light, the lever's selected mark and the passive marks (SoftGlowFx slots), updated and drawn each frame with the
     * hero on the lever slab holding Up, as the whole room's scenario above does; the hero's own update is not in the number, only {@code FairyGuide}'s.
     */
    @Test void fairyLightAndTargetMarksThroughTheRealLevel() {
        Level level = harness.roomOf("forest-1", 4);
        level.player.position.set(LEVER_ROOM_X + 208 + 8 - HERO_CENTRE_OFFSET_X, 208 - HERO_FRAME_SIZE);
        level.fairy().arrive();
        for (int i = 0; i < 5; i++) level.update(STEP);
        harness.held.add(com.badlogic.gdx.Input.Keys.W);
        level.update(STEP);
        assertTrue(level.fairy().selected() != null, "the lever must be the fairy's selected target");
        int[] live = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            level.fairy().update(STEP, level.player);
            level.fairy().renderBehind(batch);
            level.fairy().renderFront(batch);
            live[0] = Math.max(live[0], level.fairy().marksLit());
        });
        harness.held.clear();
        assertTrue(live[0] > 0, "the marks must be lit in this scenario");
        assertWithinBudget("fairy light and target marks", FAIRY_MARKS_CEILING, bytes);
    }

    /**
     * The rider path alone: {@code Player.update} costs about 560 B/frame in this harness whatever it stands on (D83: the stubbed input and graphics
     * proxies), which hides a 24-byte {@code Vector2}, so the test measures the <b>difference</b> between a hero riding a running horizontal
     * escalator and the same hero standing on the floor, with the same calls. The difference must stay within the 8 B of the other isolated
     * paths. The test takes the median of 15 paired 300-frame windows (riding then standing, then the reverse) after 2 warm-up rounds, because a
     * single window pair can straddle a JIT change that removes some of that 560 B (#391, D83). (Before the #187 review fix {@code Player} built a {@code Vector2} per frame while riding; the JIT may remove such a short-lived
     * object, so this guard is as strong as the JIT allows, and the fix itself is the allocation-free {@code Escalator.riderVelocityX()}.)
     */
    @Test void ridingARunningEscalatorCostsNoMoreThanStandingStill() {
        Level level = harness.roomOf("forest-1", 2);
        var escalator = level.ground.escalators.stream().filter(e -> !e.isVertical && e.isRunning()).findFirst().orElseThrow();
        Runnable ride = () -> {
            level.player.position.set(escalator.getX() + 3, escalator.getY() - 48);
            for (int i = 0; i < 5; i++) { escalator.update(STEP); level.player.update(STEP); }
            org.junit.jupiter.api.Assertions.assertSame(escalator, level.player.currentEscalator(), "the hero rides");
        };
        Runnable stand = () -> {
            level.player.position.set(ESCALATORS_ROOM_X + 600, 256); // plain floor between ledge 1 and the RedMob (the room lies at x 12928 since #973), no escalator
            for (int i = 0; i < 5; i++) { escalator.update(STEP); level.player.update(STEP); }
            org.junit.jupiter.api.Assertions.assertNull(level.player.currentEscalator(), "the baseline stands on the floor");
        };
        double difference = AllocationProbe.medianPairedDifference(RIDER_PATH_PAIRS, RIDER_PATH_WINDOW_FRAMES, ride,
            i -> {
                escalator.update(STEP); level.player.update(STEP);
                if (level.player.currentEscalator() != escalator) throw new AssertionError("left the escalator at frame " + i);
            }, stand, i -> { escalator.update(STEP); level.player.update(STEP); });
        System.out.printf("ALLOCATION rider path: median riding minus standing %.1f B/frame over %d pairs%n", difference, RIDER_PATH_PAIRS);
        assertWithinBudget("rider path on a horizontal escalator (riding minus standing)", RIDER_PATH_CEILING, difference);
    }

    /** #343: the hero picks a facing sheet (no mirrored draw) and, on a ladder, the up, down or hold clip; nothing of it may allocate. */
    @Test void heroDrawPathInBothFacingsAndOnTheLadder() {
        Level level = harness.roomOf("forest-0", 1);
        Player hero = level.player;
        Vector2 grip = new Vector2();
        float[] sum = new float[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            hero.setState(HERO_STATES[(i / HERO_STATE_FRAMES) % HERO_STATES.length]);
            hero.facingRight = (i / HERO_FACING_FRAMES) % 2 == 0;
            hero.restoreAnimationTime(i * STEP);
            hero.showPull((i / HERO_PULL_FRAMES) % (Player.PULL_FRAMES + 1) - 1); // #341's pull: none, tug, lift, land
            hero.render(batch);
            hero.pullWrist(Player.PULL_TUG, grip);
            hero.heldObjectGrip(grip);
            sum[0] += grip.x + hero.frameX() + hero.frameY();
        });
        assertWithinBudget("hero draw path", HERO_DRAW_CEILING, bytes);
    }

    /** A hero at the room start of forest-1's first room, then moved to where he dies; {@code spawned} fixes the anchor there. */
    private Player threadHero(Level level, float x) {
        Player hero = new Player(harness.assets(), harness.game(), THREAD_START_X, THREAD_FLOOR_TOP);
        hero.setLevel(level);
        hero.spawned();
        hero.position.x = x;
        return hero;
    }

    @Test void silverThreadBeat() {
        Level level = harness.roomOf("forest-1", 3);
        // Built before the probe (allocation allowed): dying heroes at every stage of the beat, landing and arriving ones.
        Player[] stages = new Player[THREAD_STAGES];
        for (int k = 0; k < THREAD_STAGES; k++) {
            Player hero = threadHero(level, THREAD_DEATH_X);
            int age = k * THREAD_STAGE_FRAMES;
            if (k < THREAD_STAGES / 2) {
                hero.collidedWithActor(true);
                for (int f = 0; f < age * 2; f++) hero.update(STEP); // 0 .. 0.73 s: draw-out, tighten, pull
            } else if (k < THREAD_STAGES * 3 / 4) {
                hero.arriveUnderThread();
                hero.advanceLanding(age * STEP);
            } else {
                hero.arriveAfterReset();
                for (int f = 0; f < age; f++) hero.update(STEP);
            }
            stages[k] = hero;
        }
        Player dying = threadHero(level, THREAD_DEATH_X);
        dying.collidedWithActor(true);
        float[] sum = new float[1];
        double draw = AllocationProbe.bytesPerFrame(i -> {
            dying.render(batch);
            Player stage = stages[i % THREAD_STAGES];
            stage.render(batch);
            sum[0] += stage.frameX() + dying.frameY();
        });
        assertWithinBudget("silver thread beat, draw", SILVER_THREAD_CEILING, draw);
        // The dying update reads the real frame time and the pause key through the harness's java.lang.reflect.Proxy
        // stubs, which box the returned float and allocate the call's argument array; the real backends do neither.
        // Those two calls alone are measured and taken off, so the number is the update's own code. In pairs: see PROXY_PAIRS.
        double extra = AllocationProbe.medianPairedDifference(PROXY_PAIRS, PROXY_WINDOW_FRAMES, () -> { }, i -> dying.update(STEP), () -> { }, i -> {
            sum[0] += com.badlogic.gdx.Gdx.graphics.getDeltaTime();
            if (com.badlogic.gdx.Gdx.input.isKeyJustPressed(com.badlogic.gdx.Input.Keys.ESCAPE)) sum[0]++;
        });
        assertWithinBudget("silver thread beat, dying update less the test proxies", SILVER_THREAD_CEILING, extra);
    }

    /** The camera shake query as {@code KimeriaGame.render} makes it every frame: a reused view rectangle, the offset read at once. A shake is re-armed every 10 frames so the sine path runs. */
    @Test void cameraShakeQuery() {
        Level level = bossRoom();
        Rectangle view = new Rectangle();
        Rectangle room = level.ground.bounds();
        float[] sum = new float[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % 10 == 0) level.shakeAfterBossAttack();
            view.set(room.x, room.y, 640, 360);
            Vector2 shake = level.cameraShakeOffset(view);
            sum[0] += shake.x + shake.y;
        });
        assertWithinBudget("camera shake query", CAMERA_SHAKE_CEILING, bytes);
    }

    /** A jump puff every {@link #BURST_CYCLE_FRAMES} frames through the real {@code Level.fx.environment} (a puff lives at most 0.4 s), with {@code fx.update} and {@code fx.render} each frame. */
    @Test void jumpDustThroughTheRealLevel() {
        Level level = harness.roomOf("forest-0", 2);
        int[] peak = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % BURST_CYCLE_FRAMES == 0) level.fx.environment.dustPuff(100, 200);
            level.fx.environment.update(STEP);
            level.fx.environment.render(batch);
            peak[0] = Math.max(peak[0], level.fx.environment.dust().count());
        });
        assertTrue(peak[0] > 0, "dust must actually rise in this scenario");
        assertWithinBudget("jump dust", JUMP_DUST_CEILING, bytes);
    }

    /** A landing puff every {@link #BURST_CYCLE_FRAMES} frames through the real {@code Level.fx.environment}, updated and drawn each frame. */
    @Test void landingDustThroughTheRealLevel() {
        Level level = harness.roomOf("forest-0", 2);
        int[] peak = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % BURST_CYCLE_FRAMES == 0) level.fx.environment.landingPuff(100, 200);
            level.fx.environment.update(STEP);
            level.fx.environment.render(batch);
            peak[0] = Math.max(peak[0], level.fx.environment.dust().count());
        });
        assertTrue(peak[0] > 0, "dust must actually rise in this scenario");
        assertWithinBudget("landing dust", JUMP_DUST_CEILING, bytes);
    }

    /**
     * A stump going off every {@link #BURST_CYCLE_FRAMES} frames in the real stone room, the hero clear of it (#448): the
     * detonation frame ({@code ExplosiveTrap.update} with its kill test, {@code TrapCues.explosiveBlast} and the shake), the
     * blast frames drawn, and the camera shake query.
     */
    @Test void blastShakeThroughTheRealLevel() {
        Level level = harness.roomOf("forest-0", STONE_ROOM);
        ExplosiveTrap stump = level.objects.stream().filter(ExplosiveTrap.class::isInstance).map(ExplosiveTrap.class::cast).findFirst().orElseThrow();
        float warning = TrapWarnings.DEFAULT_WARNING_SECONDS;
        ExplosiveTrap.Snapshot lastFrame = new ExplosiveTrap.Snapshot(ExplosiveTrap.Phase.WINDUP, warning, warning);
        Rectangle view = new Rectangle(level.ground.bounds().x, level.ground.bounds().y, 320, 180);
        int[] shaken = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % BURST_CYCLE_FRAMES == 0) stump.restore(lastFrame);
            level.fx.environment.update(STEP);
            stump.update(STEP);
            stump.render(batch);
            if (level.cameraShakeOffset(view).len2() > 0) shaken[0]++;
        });
        assertFalse(level.player.isGotHit(), "the hero is clear of the blast");
        assertTrue(shaken[0] > 0, "the blast must shake the camera in this scenario");
        assertWithinBudget("blast shake", BLAST_SHAKE_CEILING, bytes);
    }

    /** A falling stone landing every {@link #BURST_CYCLE_FRAMES} frames through the real {@code Level.fx.environment} (#347: dust, chips and debris, plus the shake), updated and drawn each frame. */
    @Test void stoneImpactThroughTheRealLevel() {
        Level level = harness.roomOf("forest-0", 2);
        int[] peak = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % BURST_CYCLE_FRAMES == 0) { level.fx.environment.stoneImpact(100, 200, 16); level.fx.environment.shake().start(1.5f, .15f); }
            level.fx.environment.update(STEP);
            level.fx.environment.render(batch);
            peak[0] = Math.max(peak[0], level.fx.environment.grit().count() + level.fx.environment.dust().count());
        });
        assertTrue(peak[0] > 0, "the impact must actually throw particles in this scenario");
        assertWithinBudget("stone impact", STONE_IMPACT_CEILING, bytes);
    }

    /** A falling branch landing every {@link #BURST_CYCLE_FRAMES} frames through the real {@code Level.fx.environment} (#443, D155: dust, bark chips, leaves and debris), updated and drawn each frame. */
    @Test void branchImpactThroughTheRealLevel() {
        Level level = harness.roomOf("forest-0", 2);
        int[] peak = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % BURST_CYCLE_FRAMES == 0) level.fx.environment.branchImpact(100, 200, 32);
            level.fx.environment.update(STEP);
            level.fx.environment.render(batch);
            peak[0] = Math.max(peak[0], level.fx.environment.grit().count() + level.fx.environment.dust().count());
        });
        assertTrue(peak[0] > 0, "the impact must actually throw particles in this scenario");
        assertWithinBudget("branch impact", BRANCH_IMPACT_CEILING, bytes);
    }

    /**
     * A fireball shot every {@link #BURST_CYCLE_FRAMES} frames along a free line of forest-1 room 2 (#397): {@code Fireball.update}
     * sheds its trail into {@code Level.fx.fireball}, which is updated and drawn each frame. The balls are built before the probe.
     */
    @Test void fireballTrailThroughTheRealLevel() {
        Level level = harness.roomOf("forest-1", FIREBALL_ROOM);
        Rectangle line = new Rectangle(), room = level.ground.bounds();
        float reach = STEP * BURST_CYCLE_FRAMES * 280 + Fireball.BODY_SIZE;
        float startX = Float.NaN, startY = 0;
        for (float y = room.y + Fireball.BODY_SIZE; Float.isNaN(startX) && y < room.y + room.height - Fireball.BODY_SIZE; y += Fireball.BODY_SIZE)
            for (float x = room.x; x < room.x + room.width - reach; x += Fireball.BODY_SIZE)
                if (!level.ground.blocksObject(line.set(x, y, reach, Fireball.BODY_SIZE), false)) { startX = x; startY = y; break; }
        assertFalse(Float.isNaN(startX), "the room must have a free line for this scenario");
        Fireball[] shots = new Fireball[FIREBALL_SHOTS];
        for (int k = 0; k < shots.length; k++) shots[k] = harness.fireball(level, startX, startY, true);
        int[] peak = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            Fireball shot = shots[Math.min(i / BURST_CYCLE_FRAMES, shots.length - 1)];
            if (!shot.isRemoved()) { shot.update(STEP); shot.render(batch); }
            level.fx.fireball.update(STEP);
            level.fx.fireball.render(batch);
            peak[0] = Math.max(peak[0], level.fx.fireball.hard().count());
        });
        assertTrue(peak[0] > 0, "the trail must actually burn in this scenario");
        assertWithinBudget("fireball trail", FIREBALL_TRAIL_CEILING, bytes);
    }

    /**
     * The cast of #503 through the real {@code Level.update}, key to ball: a real press every {@link #BURST_CYCLE_FRAMES} frames
     * ({@code Player.shoot} builds the ball and queues it, {@code stepNewFireballs} flies its first step, {@code finishUpdate} joins it)
     * against the same room with no press. A whole forest-1 room allocates 220 to 540 B/frame by itself in this probe, and which
     * figure a window reads depends on the JIT state, so two single windows cannot be subtracted: the paired probe alternates
     * the two scenes and takes the median of the differences. The scene proves it cast: every press spends a charge, and a ball is
     * seen in the object list after a press. The extra is one {@code new Fireball} per cast.
     */
    @Test void fireballCastWithTheRealKeyPress() {
        Level cast = harness.roomOf("forest-1", FIREBALL_ROOM), quiet = harness.roomOf("forest-1", FIREBALL_ROOM);
        Rectangle view = new Rectangle(cast.ground.bounds());
        int[] presses = new int[1], spent = new int[1], seen = new int[1];
        double extra = AllocationProbe.medianPairedDifference(FIREBALL_CAST_PAIRS, FIREBALL_CAST_WINDOW_FRAMES, () -> { },
            i -> {
                harness.pressed.clear(); harness.held.clear();
                boolean press = i > 0 && i % BURST_CYCLE_FRAMES == 0;   // not on the level's very first frame
                if (press) { cast.rangedStock.restore(3); harness.held.add(com.badlogic.gdx.Input.Keys.L); harness.pressed.add(com.badlogic.gdx.Input.Keys.L); presses[0]++; }
                cast.update(STEP); cast.render(batch, view);
                if (press) {
                    if (cast.rangedStock.count() == 2) spent[0]++;
                    boolean ball = false;
                    for (int o = 0; o < cast.objects.size(); o++) ball |= cast.objects.get(o) instanceof Fireball f && !f.isRemoved();
                    if (ball) seen[0]++;
                }
            },
            () -> { }, i -> { harness.pressed.clear(); harness.held.clear(); quiet.update(STEP); quiet.render(batch, view); });
        System.out.printf("ALLOCATION fireball cast: median cast minus no cast %.1f B/frame over %d pairs (%d presses, %d spent a charge, %d saw a ball)%n",
            extra, FIREBALL_CAST_PAIRS, presses[0], spent[0], seen[0]);
        assertTrue(presses[0] > 0, "the scene must press");
        assertEquals(presses[0], spent[0], "every press cast a ball: a charge was spent");
        assertEquals(presses[0], seen[0], "and the ball was in the level after its cast frame");
        assertWithinBudget("fireball cast over the same room with no cast", FIREBALL_CAST_EXTRA_CEILING, extra);
    }

    /** A fireball burst every {@link #BURST_CYCLE_FRAMES} frames through the real {@code Level.fx.fireball} (#397): a light hit, the boss's heavy hit and a burn-out in turn, each over its whole life. */
    @Test void fireballImpactThroughTheRealLevel() {
        Level level = harness.roomOf("forest-1", FIREBALL_ROOM);
        int[] peak = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % BURST_CYCLE_FRAMES == 0) {
                int kind = i / BURST_CYCLE_FRAMES % FIREBALL_BURST_KINDS;
                if (kind == 0) level.fx.fireball.hit(100, 200, -1);
                else if (kind == 1) level.fx.fireball.heavyHit(100, 200, 1);
                else level.fx.fireball.fizzle(100, 200);
            }
            level.fx.fireball.update(STEP);
            level.fx.fireball.render(batch);
            peak[0] = Math.max(peak[0], level.fx.fireball.soft().count() + level.fx.fireball.hard().count());
        });
        assertTrue(peak[0] > 0, "the bursts must actually throw particles in this scenario");
        assertWithinBudget("fireball impact", FIREBALL_IMPACT_CEILING, bytes);
    }

    private static final int BEETLE_CYCLE_FRAMES = 120, BEETLE_HEARD_FRAME = 5, BEETLE_ESCAPE_FRAME = 45, BEETLE_KILL_FRAME = 55, BEETLE_SETTLE_FRAMES = 60;
    /** D101: the hero walks up to an odd beetle's body (it rocks), then the body is crumbled or burnt. */
    private static final int BEETLE_PUSH_FRAME = 70, BEETLE_FINISH_FRAME = 95, BEETLE_KINDS = 4, BEETLE_BURNT = 3;
    private static final float HERO_AT_BODY_X = 254 - HeroBody.RIGHT;
    private static final float BEETLE_LEFT_END = 256, BEETLE_Y = 304, BEETLE_W = 24, BEETLE_H = 16, BEETLE_RANGE_TILES = 8;
    private static final float HERO_TOUCHING_X = 250 - HeroBody.RIGHT, HERO_CLEAR_X = 200 - HeroBody.RIGHT, HERO_FAR_X = 600 - HeroBody.RIGHT, HERO_Y = 272;

    /**
     * Beetles in turn through the real {@code Level} of beetle-test.tmx (#327, D100): each crawls a few frames, then hears the hero, notices (0.5 s), finds
     * him touching and commits, winds up with its specks; the hero steps out of its reach at frame {@value #BEETLE_ESCAPE_FRAME}
     * of the cycle; even beetles burst, odd ones are killed at frame {@value #BEETLE_KILL_FRAME} as a fireball would (the poof)
     * and leave their body (D101): the hero walks up to it at frame {@value #BEETLE_PUSH_FRAME} (it rocks, fading into the body
     * sheet), and at frame {@value #BEETLE_FINISH_FRAME} it crumbles or, one beetle in four, burns.
     * {@code update} and {@code render} of the beetle and {@code Level.fx.beetle} every frame. Beetles are built before the probe.
     */
    @Test void beetleThroughTheRealLevel() {
        Level level = harness.roomOf("beetle-test", 0);
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);   // the hero finishes appearing
        int cycles = (AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES) / BEETLE_CYCLE_FRAMES + 1;
        Beetle[] beetles = new Beetle[cycles];
        for (int k = 0; k < cycles; k++) {
            beetles[k] = new Beetle(harness.assets(), harness.game(), BEETLE_LEFT_END, BEETLE_Y, BEETLE_W, BEETLE_H, 0, BEETLE_RANGE_TILES);
            beetles[k].setPlayer(level.player);
            beetles[k].setRoom(level.ground, level.fx);
        }
        boolean[] seen = new boolean[Beetle.State.values().length];
        int[] peak = new int[1];
        float[] maxRock = new float[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = i / BEETLE_CYCLE_FRAMES, f = i % BEETLE_CYCLE_FRAMES;
            Beetle b = beetles[k];
            if (f == 0) level.player.position.set(HERO_FAR_X, HERO_Y);
            if (f == BEETLE_HEARD_FRAME) level.player.position.set(HERO_TOUCHING_X, HERO_Y);
            if (f == BEETLE_ESCAPE_FRAME) level.player.position.set(HERO_CLEAR_X, HERO_Y);
            if (f == BEETLE_KILL_FRAME && k % 2 == 1) b.collidedWithActor(true);
            if (f == BEETLE_PUSH_FRAME && k % 2 == 1) level.player.position.set(HERO_AT_BODY_X, HERO_Y);
            if (f == BEETLE_FINISH_FRAME && k % 2 == 1) { if (k % BEETLE_KINDS == BEETLE_BURNT) b.burnUp(); else b.crumble(); }
            if (!b.isRemoved()) { b.update(STEP); b.render(batch); seen[b.getState().ordinal()] = true; maxRock[0] = Math.max(maxRock[0], Math.abs(b.rockAngle())); }
            level.fx.beetle.update(STEP);
            level.fx.beetle.render(batch);
            level.fx.remains.update(STEP);
            level.fx.remains.render(batch);
            peak[0] = Math.max(peak[0], level.fx.beetle.soft().count() + level.fx.beetle.hard().count());
        });
        for (Beetle.State state : Beetle.State.values()) if (state != Beetle.State.CHASE) assertTrue(seen[state.ordinal()], "the scenario must reach " + state); // CHASE commits within its first frame here
        assertTrue(peak[0] > 0, "the beetles must actually throw particles");
        assertFalse(level.player.isGotHit(), "the hero stepped clear of every burst");
        assertTrue(maxRock[0] > 0, "an odd beetle's body must rock when the hero walks up to it");
        assertWithinBudget("beetle notice, wind-up, burst, death and body", BEETLE_CEILING, bytes);
    }

    private static final int BODY_PASS_FRAME = 60;
    private static final float PASSER_AWAY_X = 900, PASSER_SPEED = 50;
    private static final int BODY_CYCLE_FRAMES = 130, BODY_KILL_FRAME = 20, BODY_PUSH_FRAME = 90, BODY_FINISH_FRAME = 108, BODY_MONSTERS = 3;
    /** Where the three monsters of #478 start (the bat in the air over the floor), and the hero beside the place their bodies come to lie. */
    private static final float BODY_X_PLACE = 400, BAT_Y_PLACE = 240, MOB_Y_PLACE = 288, HERO_BESIDE_OFFSET = HeroBody.RIGHT - 2;

    /** The Forest mobs alive (#240, D173): walking and standing, noticing a hero who steps in, running and staying alert. */
    @Test void walkingMobsThroughTheRealLevel() {
        Level level = harness.roomOf("bat-test", 0);
        level.objects.clear();
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);   // the hero finishes appearing
        RedMob red = new RedMob(harness.assets(), harness.game(), BODY_X_PLACE, MOB_Y_PLACE, 48, 32, 2, 2);
        YellowMob yellow = new YellowMob(harness.assets(), harness.game(), BODY_X_PLACE, MOB_Y_PLACE, 48, 32, 2, 2);
        for (FallenEnemy<?> mob : new FallenEnemy<?>[]{red, yellow}) {
            mob.setPlayer(level.player);
            mob.setRoom(level.ground, level.fx);
        }
        java.util.EnumSet<WalkingMob.Mood> seen = java.util.EnumSet.noneOf(WalkingMob.Mood.class);
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            // Far away for most of the cycle, then in the range but out of the whip's reach, then away again.
            boolean near = i % MOB_CYCLE_FRAMES < MOB_NEAR_FRAMES;
            level.player.position.set(near ? BODY_X_PLACE - HERO_BESIDE_OFFSET : HERO_FAR_X, HERO_Y);
            red.update(STEP);
            yellow.update(STEP);
            red.render(batch);
            yellow.render(batch);
            seen.add(yellow.mood());
        });
        assertEquals(java.util.EnumSet.allOf(WalkingMob.Mood.class), seen, "every mood ran");
        assertWithinBudget("walking mobs", WALKING_MOB_CEILING, bytes);
    }

    /** D336: the YellowMob of forest-entry hops over the block after the hero and comes home over it when he is gone. */
    @Test void aMobHoppingOverABlockAndHome() {
        Level level = harness.room("forest-2", "forest-entry");
        YellowMob mob = level.objects.stream().filter(YellowMob.class::isInstance).map(YellowMob.class::cast).findFirst().orElseThrow();
        float past = mob.rangeLeft() + 1 - (level.player.centerX() - level.player.position.x), floor = mob.position.y, start = mob.spawnX();
        int[] seen = new int[2];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            boolean near = i % HOP_CYCLE_FRAMES < HOP_NEAR_FRAMES;
            level.player.position.set(near ? past : start + HERO_FAR_X, floor - 16);
            mob.update(STEP);
            mob.render(batch);
            if (mob.position.y < floor - 16) seen[near ? 0 : 1]++;
        });
        assertTrue(seen[0] > 0 && seen[1] > 0, "it hopped out and home: " + seen[0] + ", " + seen[1]);
        assertWithinBudget("a hopping mob", WALKING_MOB_CEILING, bytes);
    }

    private static final int HOP_CYCLE_FRAMES = 1200, HOP_NEAR_FRAMES = 200;

    /**
     * The three inherited monsters in turn through the real {@code Level} of bat-test.tmx (#478, D101): the bat, the red mob and
     * the yellow mob, each alive for a moment, killed as a fireball would at frame {@value #BODY_KILL_FRAME}, falling while the
     * death clip plays, lying; a bat passes the body and the hero walks up to it at frame {@value #BODY_PUSH_FRAME} (soft: it lies still, D291),
     * and at frame {@value #BODY_FINISH_FRAME} it crumbles or, every other round, burns. Update and render of the monster and
     * {@code Level.fx.remains} every frame. All are built before the probe.
     */
    @Test void inheritedMonsterBodiesThroughTheRealLevel() {
        Level level = harness.roomOf("bat-test", 0);
        level.objects.clear();
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);   // the hero finishes appearing
        int cycles = (AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES) / BODY_CYCLE_FRAMES + 1;
        FallenEnemy<?>[] monsters = new FallenEnemy<?>[cycles];
        for (int k = 0; k < cycles; k++) {
            monsters[k] = switch (k % BODY_MONSTERS) {
                case 0 -> new Bat(harness.assets(), harness.game(), BODY_X_PLACE, BAT_Y_PLACE, 16, 16, false, 1, 1);
                case 1 -> new RedMob(harness.assets(), harness.game(), BODY_X_PLACE, MOB_Y_PLACE, 48, 32, 1, 1);
                default -> new YellowMob(harness.assets(), harness.game(), BODY_X_PLACE, MOB_Y_PLACE, 48, 32, 1, 1);
            };
            monsters[k].setPlayer(level.player);
            monsters[k].setRoom(level.ground, level.fx);
        }
        // A bat that passes each lying body once: a hard one searches for another mover and finds it (D119), a soft one does not ask (D291).
        Bat passer = new Bat(harness.assets(), harness.game(), BODY_X_PLACE, MOB_Y_PLACE, 16, 16, false, 1, 1);
        level.objects.add(passer);
        Rectangle box = new Rectangle();
        boolean[] swayed = new boolean[1], finished = new boolean[2];
        int[] peak = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = i / BODY_CYCLE_FRAMES, f = i % BODY_CYCLE_FRAMES;
            FallenEnemy<?> m = monsters[k];
            if (f == 0) { level.player.position.set(HERO_FAR_X, HERO_Y); passer.position.set(PASSER_AWAY_X, MOB_Y_PLACE); }
            if (f == BODY_KILL_FRAME) m.collidedWithActor(true);
            if (f == BODY_PASS_FRAME) {
                m.remainsInto(box);
                passer.position.set(box.x, box.y + box.height - 16);
                passer.velocity.x = PASSER_SPEED;
            }
            if (f == BODY_PUSH_FRAME) {
                passer.position.set(PASSER_AWAY_X, MOB_Y_PLACE);
                level.player.position.set(m.remainsInto(box).x - HERO_BESIDE_OFFSET, HERO_Y);
            }
            if (f == BODY_FINISH_FRAME && m.isRemains()) {
                int burnt = k / BODY_MONSTERS % 2;
                finished[burnt] = true;
                if (burnt == 1) m.burnUp(); else m.crumble();
            }
            if (!m.isRemoved()) {
                m.update(STEP);
                m.render(batch);
                swayed[0] |= m.rockAngle() != 0;
            }
            level.fx.remains.update(STEP);
            level.fx.remains.render(batch);
            peak[0] = Math.max(peak[0], level.fx.remains.soft().count() + level.fx.remains.hard().count());
        });
        assertFalse(swayed[0], "a soft body lies still, whoever passes (D291)");
        assertTrue(finished[0] && finished[1], "bodies must both crumble and burn");
        assertTrue(peak[0] > 0, "the bodies must actually throw particles");
        assertFalse(level.player.isGotHit(), "nothing here hurts the hero");
        assertWithinBudget("bat, red mob and yellow mob death and body", INHERITED_BODIES_CEILING, bytes);
    }

    private static final int FLYING_CYCLE_FRAMES = 200, FLYING_HEARD_FRAME = 5, FLYING_OUT_FRAME = 90, FLYING_ESCAPE_FRAME = 96,
        FLYING_KILL_FRAME = 121;
    private static final int FLYING_PUSH_FRAME = 175, FLYING_FINISH_FRAME = 190, FLYING_MIN_CHASE_FRAMES = 40;
    /** Built 48 px along its line, so it travels in the chase: x 300, 3 tiles back and 5 on. */
    private static final float FLYING_X = 300, FLYING_Y = 248, FLYING_W = 40, FLYING_H = 32, FLYING_BACK_TILES = 3, FLYING_ON_TILES = 5;
    /** A ledge past the places this scene flies to, so every frame reads a route with something to fly over (D146). */
    private static final float FLYING_LEDGE_X = 400, FLYING_LEDGE_W = 16;
    /** Hero positions (entity x): under the platform beside the line's end, in the open beside it, far to the left of its blast. */
    private static final float HERO_UNDER_ROOF_X = 230 - HeroBody.CENTRE, HERO_IN_THE_OPEN_X = 300 - HeroBody.CENTRE, HERO_LEFT_X = 80 - HeroBody.CENTRE,
        HERO_FROM_BODY = HeroBody.RIGHT - 3;

    /**
     * Flying beetles in turn through the real {@code Level} of flying-beetle-roof.tmx (#330, D145): each flies a few frames,
     * then hears the hero under the platform, notices (0.5 s) and follows along its line, its beat quickening, trying every
     * frame to commit and finding the platform in the line (the surface search and the line test, its dearest path), until the
     * hero steps out at frame {@value #FLYING_OUT_FRAME} of the cycle; then it commits, winds up with specks gathering into it
     * and running down the dive line, and dives; the hero steps away at frame {@value #FLYING_ESCAPE_FRAME}; even ones burst, odd ones are
     * killed at frame {@value #FLYING_KILL_FRAME}, in the dive, as a fireball would, fall and leave their body: the hero walks up
     * to it at frame {@value #FLYING_PUSH_FRAME} (it rocks) and at frame {@value #FLYING_FINISH_FRAME} it crumbles or, one in four,
     * burns. {@code update} and {@code render} of the monster, {@code Level.fx.beetle} and {@code Level.fx.remains} every frame.
     * Monsters are built before the probe.
     */
    @Test void flyingBeetleThroughTheRealLevel() {
        Level level = harness.roomOf("flying-beetle-roof", 0);
        for (int i = level.objects.size() - 1; i >= 0; i--) if (level.objects.get(i) instanceof FlyingBeetle) level.objects.remove(i);
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);   // the hero finishes appearing
        int cycles = (AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES) / FLYING_CYCLE_FRAMES + 1;
        FlyingBeetle[] flyers = new FlyingBeetle[cycles];
        for (int k = 0; k < cycles; k++) {
            flyers[k] = new FlyingBeetle(harness.assets(), harness.game(), FLYING_X, FLYING_Y, FLYING_W, FLYING_H, FLYING_BACK_TILES,
                FLYING_ON_TILES);
            flyers[k].setPlayer(level.player);
            flyers[k].setRoom(level.ground, level.fx);
            flyers[k].flyOver(java.util.List.of(new Rectangle(FLYING_LEDGE_X, FLYING_Y + FLYING_H, FLYING_LEDGE_W, FLYING_LEDGE_W)));
        }
        boolean[] seen = new boolean[FlyingBeetle.State.values().length];
        int[] peak = new int[1], chased = new int[1], bodies = new int[1];
        float[] maxRock = new float[1];
        Rectangle body = new Rectangle();
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = i / FLYING_CYCLE_FRAMES, f = i % FLYING_CYCLE_FRAMES;
            FlyingBeetle b = flyers[k];
            if (f == 0) level.player.position.set(HERO_FAR_X, HERO_Y);
            if (f == FLYING_HEARD_FRAME) level.player.position.set(HERO_UNDER_ROOF_X, HERO_Y);
            if (f == FLYING_OUT_FRAME) level.player.position.set(HERO_IN_THE_OPEN_X, HERO_Y);
            if (f == FLYING_ESCAPE_FRAME) level.player.position.set(HERO_LEFT_X, HERO_Y);
            if (f == FLYING_KILL_FRAME && k % 2 == 1) b.collidedWithActor(true);
            if (f == FLYING_PUSH_FRAME && k % 2 == 1) level.player.position.set(b.remainsInto(body).x - HERO_FROM_BODY, HERO_Y);
            if (f == FLYING_FINISH_FRAME && k % 2 == 1) { if (b.isRemains()) bodies[0]++; if (k % BEETLE_KINDS == BEETLE_BURNT) b.burnUp(); else b.crumble(); }
            if (!b.isRemoved()) { b.update(STEP); b.render(batch); seen[b.getState().ordinal()] = true; maxRock[0] = Math.max(maxRock[0], Math.abs(b.rockAngle())); }
            if (b.getState() == FlyingBeetle.State.CHASE) chased[0]++;
            level.fx.beetle.update(STEP);
            level.fx.beetle.render(batch);
            level.fx.remains.update(STEP);
            level.fx.remains.render(batch);
            peak[0] = Math.max(peak[0], level.fx.beetle.soft().count() + level.fx.beetle.hard().count());
        });
        for (FlyingBeetle.State state : FlyingBeetle.State.values())
            if (state != FlyingBeetle.State.ARRIVE) // only a summoned one flies in: bossSummonThroughTheRealLevel
                assertTrue(seen[state.ordinal()], "the scenario must reach " + state);
        assertTrue(chased[0] >= (cycles - 1) * FLYING_MIN_CHASE_FRAMES, "the chase must be measured: " + chased[0] + " frames");
        assertTrue(bodies[0] > 0, "odd ones must leave a body");
        assertTrue(peak[0] > 0, "they must actually throw particles");
        assertFalse(level.player.isGotHit(), "the hero stepped clear of every burst");
        assertTrue(maxRock[0] > 0, "a body must rock when the hero walks up to it");
        assertWithinBudget("flying beetle notice, chase, wind-up, dive, burst, death and body", FLYING_BEETLE_CEILING, bytes);
    }

    private static final int SWARM_CYCLE_FRAMES = 120, SWARM_SWING_FRAME = 20, SWARM_KILL_FRAME = 75;
    private static final float SWARM_X = 309, SWARM_Y = 298, SWARM_BACK_TILES = 12, SWARM_ON_TILES = 12;

    /**
     * Mosquito swarms in turn through the real {@code Level} of mosquito-run.tmx (#645, D151): each flies, its twenty-eight
     * mosquitoes wandering and flickering, tested against the hero's body every frame; the
     * blade reaches it at frame {@value #SWARM_SWING_FRAME} of the cycle, so it scatters and gathers; at frame
     * {@value #SWARM_KILL_FRAME} it is killed, odd ones by fire, and its mosquitoes drop and fade. {@code update} and
     * {@code render} of the swarm every frame. Swarms are built before the probe.
     */
    @Test void mosquitoSwarmThroughTheRealLevel() {
        Rectangle view = new Rectangle(0, 0, 640, 360);
        Level level = harness.roomOf("mosquito-run", 0, () -> view);
        for (int i = level.objects.size() - 1; i >= 0; i--) if (level.objects.get(i) instanceof MosquitoSwarm) level.objects.remove(i);
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);   // the hero finishes appearing
        int cycles = (AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES) / SWARM_CYCLE_FRAMES + 1;
        MosquitoSwarm[] swarms = new MosquitoSwarm[cycles];
        for (int k = 0; k < cycles; k++) {
            swarms[k] = new MosquitoSwarm(harness.assets(), harness.game(), SWARM_X, SWARM_Y, k % 4 == 3, SWARM_BACK_TILES, SWARM_ON_TILES);
            swarms[k].setPlayer(level.player);
            swarms[k].setRoom(level.ground, level.fx);
        }
        Rectangle hero = new Rectangle();
        int[] scattered = new int[1], falling = new int[1], touched = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = i / SWARM_CYCLE_FRAMES, f = i % SWARM_CYCLE_FRAMES;
            MosquitoSwarm s = swarms[k];
            if (f == SWARM_SWING_FRAME) s.hitBySword();
            if (f == SWARM_KILL_FRAME) { if (k % 2 == 1) s.hitByFire(); else s.collidedWithActor(true); }
            if (!s.isRemoved()) {
                s.update(STEP);
                s.render(batch);
                if (s.hitboxOverlaps(level.player.hitboxBoundsInto(hero))) touched[0]++;
                if (s.scatterAmount() > 0) scattered[0]++;
                if (s.deadSeconds() > 0) falling[0]++;
            }
        });
        assertTrue(scattered[0] > cycles * 20, "the scatter and the gather must be measured: " + scattered[0] + " frames");
        assertTrue(falling[0] > cycles * 20, "the death must be measured: " + falling[0] + " frames");
        assertFalse(level.player.isGotHit(), "the hero stands clear");
        assertWithinBudget("mosquito swarm flight, scatter, gather and death", MOSQUITO_SWARM_CEILING, bytes);
    }

    private static final int SWORD_CYCLE_FRAMES = 60, SWORD_PAIRS = 15, SWORD_WINDOW_FRAMES = 5 * SWORD_CYCLE_FRAMES;
    /** The hero's body middle this far left of the still swarm's box: the blade reaches it, its contact does not reach him. */
    private static final float SWORD_STAND_BACK = HeroBody.HALF + 17;
    /**
     * The 8 B ceiling of the other isolated effects (#729, D169): a swing's clock, its drawn frame and the live blade's passes
     * over the level, against the same scene with the sword at rest, as the median of paired windows of five swings (D210; a
     * whole scene allocates 270 to 420 B/frame, mostly the scripted keyboard's proxy, and which figure a window reads depends
     * on the JIT state). The difference also holds what that keyboard allocates for a press, so it is an upper bound for the
     * swing's own code.
     */
    static final double SWORD_SWING_CEILING = 8;

    /**
     * The hero swinging through the real {@code Level} of mosquito-still.tmx (#729, D169), a swing every
     * {@value #SWORD_CYCLE_FRAMES} frames: wind-up, the live blade scattering the swarm, follow-through; his own
     * {@code update} and {@code render} every frame. The number is the swinging scene less the same scene without a press,
     * both run by one frame code.
     */
    @Test void heroSwingingThroughTheRealLevel() {
        Level[] scenes = {swordScene(), swordScene()};   // 0: swinging; 1: the sword at rest
        int[] scene = new int[1], live = new int[2], windup = new int[2];
        Integer key = com.badlogic.gdx.Input.Keys.K;
        AllocationProbe.Frame frame = i -> {
            Level level = scenes[scene[0]];
            harness.held.clear(); harness.pressed.clear();
            if (scene[0] == 0 && i % SWORD_CYCLE_FRAMES == 0) { harness.held.add(key); harness.pressed.add(key); }
            level.player.update(STEP);
            level.player.render(batch);
            if (level.player.isBladeLive()) live[scene[0]]++;
            else if (level.player.isSwinging()) windup[scene[0]]++;
        };
        double swing = AllocationProbe.medianPairedDifference(SWORD_PAIRS, SWORD_WINDOW_FRAMES, () -> scene[0] = 0, frame, () -> scene[0] = 1, frame);
        harness.held.clear(); harness.pressed.clear();
        assertFalse(scenes[0].player.isGotHit() || scenes[1].player.isGotHit(), "the hero stands clear");
        assertTrue(live[0] > 0 && windup[0] > 0, "both parts of the swing must be measured: " + windup[0] + ", " + live[0]);
        assertEquals(0, live[1] + windup[1], "the sword at rest");
        System.out.printf("ALLOCATION sword scene: median swinging minus at rest %.1f B/frame over %d pairs%n", swing, SWORD_PAIRS);
        assertWithinBudget("hero swinging: wind-up, live blade, follow-through", SWORD_SWING_CEILING, swing);
    }

    private Level swordScene() {
        Level level = harness.roomOf("mosquito-still", 0);
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);
        level.player.position.set(SWARM_X - SWORD_STAND_BACK - HeroBody.CENTRE, level.player.position.y);
        level.player.facingRight = true;
        for (int i = 0; i < 3; i++) level.update(STEP);
        return level;
    }

    private static final int SPIDER_CYCLE_FRAMES = 150, SPIDER_HEARD_FRAME = 5, SPIDER_ESCAPE_FRAME = 42, SPIDER_KILL_FRAME = 110;
    /** When a spider left alive winds up again (D170: inside the cycle since the bite wind-up was halved), the hero gets away. */
    private static final int SPIDER_AWAY_FRAME = 115;
    private static final int SPIDER_PUSH_FRAME = 125, SPIDER_FINISH_FRAME = 140, SPIDER_KINDS = 4, SPIDER_BURNT = 3;
    private static final float SPIDER_LEFT_END = 256, SPIDER_Y = 304, SPIDER_W = 32, SPIDER_H = 16, SPIDER_RANGE_TILES = 8;
    /** Hero positions (x of the 64 px frame): in its hearing and pounce box; clear of the locked bite; beside the body. */
    private static final float HERO_POUNCED_X = 330 - HeroBody.RIGHT, HERO_STEPPED_X = 360 - HeroBody.RIGHT, HERO_BESIDE_SPIDER_X = 310 - HeroBody.RIGHT;

    /**
     * Spiders in turn through the real {@code Level} of spider-test.tmx (#328, D102): each skitters a few frames, hears the hero,
     * notices (0.5 s), chases and commits at once with the hero in its pounce box, winds up with its silk; the hero steps clear
     * of the locked bite at frame {@value #SPIDER_ESCAPE_FRAME}, so the leap and the bite miss and it recovers, then chases and
     * winds up again (an even one at a hero who gets away at frame {@value #SPIDER_AWAY_FRAME}); odd spiders are killed at frame {@value #SPIDER_KILL_FRAME} as a fireball would and leave their body
     * (D101): the hero walks up to it at frame {@value #SPIDER_PUSH_FRAME} (it rocks), and at frame {@value #SPIDER_FINISH_FRAME}
     * it crumbles or, one spider in four, burns. {@code update} and {@code render} of the spider, {@code Level.fx.spider} and
     * {@code Level.fx.remains} every frame. Spiders are built before the probe.
     */
    @Test void spiderThroughTheRealLevel() {
        Level level = harness.roomOf("spider-test", 0);
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);   // the hero finishes appearing
        int cycles = (AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES) / SPIDER_CYCLE_FRAMES + 1;
        Spider[] spiders = new Spider[cycles];
        for (int k = 0; k < cycles; k++) {
            spiders[k] = new Spider(harness.assets(), harness.game(), SPIDER_LEFT_END, SPIDER_Y, SPIDER_W, SPIDER_H, 0, SPIDER_RANGE_TILES);
            spiders[k].setPlayer(level.player);
            spiders[k].setRoom(level.ground, level.fx);
        }
        boolean[] seen = new boolean[Spider.State.values().length];
        int[] peak = new int[1];
        float[] maxRock = new float[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = i / SPIDER_CYCLE_FRAMES, f = i % SPIDER_CYCLE_FRAMES;
            Spider s = spiders[k];
            if (f == 0) level.player.position.set(HERO_FAR_X, HERO_Y);
            if (f == SPIDER_HEARD_FRAME) level.player.position.set(HERO_POUNCED_X, HERO_Y);
            if (f == SPIDER_ESCAPE_FRAME) level.player.position.set(HERO_STEPPED_X, HERO_Y);
            if (f == SPIDER_AWAY_FRAME && k % 2 == 0) level.player.position.set(HERO_FAR_X, HERO_Y);
            if (f == SPIDER_KILL_FRAME && k % 2 == 1) s.collidedWithActor(true);
            if (f == SPIDER_PUSH_FRAME && k % 2 == 1) level.player.position.set(HERO_BESIDE_SPIDER_X, HERO_Y);
            if (f == SPIDER_FINISH_FRAME && k % 2 == 1) { if (k % SPIDER_KINDS == SPIDER_BURNT) s.burnUp(); else s.crumble(); }
            if (!s.isRemoved()) { s.update(STEP); s.render(batch); seen[s.getState().ordinal()] = true; maxRock[0] = Math.max(maxRock[0], Math.abs(s.rockAngle())); }
            level.fx.spider.update(STEP);
            level.fx.spider.render(batch);
            level.fx.remains.update(STEP);
            level.fx.remains.render(batch);
            peak[0] = Math.max(peak[0], level.fx.spider.soft().count() + level.fx.spider.hard().count());
        });
        for (Spider.State state : FLOOR_STATES) assertTrue(seen[state.ordinal()], "the scenario must reach " + state);
        assertTrue(peak[0] > 0, "the spiders must actually throw particles");
        assertFalse(level.player.isGotHit(), "the hero stepped clear of every bite");
        assertTrue(maxRock[0] > 0, "an odd spider's body must rock when the hero walks up to it");
        assertWithinBudget("spider notice, wind-up, leap, bite, recovery, death and body", SPIDER_CEILING, bytes);
    }

    private static final int SNAIL_CYCLE_FRAMES = 300, SNAIL_SEEN_FRAME = 5, SNAIL_LIFT_FROM = 86, SNAIL_LIFT_TO = 200, SNAIL_BREAK_FRAME = 110;
    private static final int SNAIL_KILL_FRAME = 100, SNAIL_PUSH_FRAME = 220, SNAIL_FINISH_FRAME = 260, SNAIL_KINDS = 4, SNAIL_ODD = 3, SNAIL_AT_END = 3;
    private static final float SNAIL_X = 320, SNAIL_Y = 304, SNAIL_W = 24, SNAIL_H = 16, SNAIL_OFF_NEG = 3, SNAIL_OFF_POS = 4;
    /** Hero positions (x of the 64 px frame): ahead in the snail's line; the feet 12 px up, above the line; beside the body. */
    private static final float HERO_IN_LINE_X = 250 - HeroBody.RIGHT, HERO_LIFT = 12, HERO_BESIDE_SNAIL_X = 318 - HeroBody.RIGHT;

    /**
     * Snails in turn through the real {@code Level} of snail-test.tmx (#329, D106): each crawls a few frames, sees the hero ahead
     * at frame {@value #SNAIL_SEEN_FRAME} (one in three has paused at its range's end first), notices (0.5 s), winds up with its specks and swelling gob and spits; the hero is held
     * above the line from frame {@value #SNAIL_LIFT_FROM} to {@value #SNAIL_LIFT_TO}, so the gob flies its range shedding drips,
     * drops and splats on the floor, while the snail reloads, then loses the hero and crawls on. One even snail in two has its
     * gob cut by the blade, the other burnt, at frame {@value #SNAIL_BREAK_FRAME}. Odd snails are killed at frame
     * {@value #SNAIL_KILL_FRAME} with their gob in the air (it flies on), leave their body, are walked up to at frame
     * {@value #SNAIL_PUSH_FRAME} (it rocks) and crumble or, one in four, burn at frame {@value #SNAIL_FINISH_FRAME}.
     * {@code update} and {@code render} of the snail, {@code Level.fx.snail} and {@code Level.fx.remains} every frame. Snails are
     * built before the probe.
     */
    @Test void snailThroughTheRealLevel() {
        Level level = harness.roomOf("snail-test", 0);
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);   // the hero finishes appearing
        int cycles = (AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES) / SNAIL_CYCLE_FRAMES + 1;
        Snail[] snails = new Snail[cycles];
        for (int k = 0; k < cycles; k++) {
            // One snail in three starts at its range's left end, so it pauses there before the hero comes into view.
            snails[k] = new Snail(harness.assets(), harness.game(), SNAIL_X, SNAIL_Y, SNAIL_W, SNAIL_H, k % SNAIL_AT_END == SNAIL_AT_END - 1 ? 0 : SNAIL_OFF_NEG,
                SNAIL_OFF_POS);
            snails[k].setPlayer(level.player);
            snails[k].setRoom(level.ground, level.fx);
        }
        boolean[] seen = new boolean[Snail.State.values().length];
        int[] peak = new int[1], gobs = new int[1];
        float[] maxRock = new float[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = i / SNAIL_CYCLE_FRAMES, f = i % SNAIL_CYCLE_FRAMES;
            Snail s = snails[k];
            if (f == 0) level.player.position.set(HERO_FAR_X, HERO_Y);
            if (f == SNAIL_SEEN_FRAME) level.player.position.set(HERO_IN_LINE_X, HERO_Y);
            if (f >= SNAIL_LIFT_FROM && f < SNAIL_LIFT_TO) { level.player.position.set(HERO_IN_LINE_X, HERO_Y - HERO_LIFT); level.player.velocity().setZero(); }
            if (f == SNAIL_LIFT_TO) level.player.position.set(HERO_FAR_X, HERO_Y);
            if (f == SNAIL_BREAK_FRAME && k % 2 == 0) s.breakApart(k % SNAIL_KINDS == 0);
            if (f == SNAIL_KILL_FRAME && k % 2 == 1) s.collidedWithActor(true);
            if (f == SNAIL_PUSH_FRAME && k % 2 == 1) level.player.position.set(HERO_BESIDE_SNAIL_X, HERO_Y);
            if (f == SNAIL_FINISH_FRAME && k % 2 == 1) { if (k % SNAIL_KINDS == SNAIL_ODD) s.burnUp(); else s.crumble(); }
            if (!s.isRemoved()) {
                s.update(STEP); s.render(batch); seen[s.state().ordinal()] = true;
                if (s.gobActive()) gobs[0]++;
                maxRock[0] = Math.max(maxRock[0], Math.abs(s.rockAngle()));
            }
            level.fx.snail.update(STEP);
            level.fx.snail.render(batch);
            level.fx.remains.update(STEP);
            level.fx.remains.render(batch);
            peak[0] = Math.max(peak[0], level.fx.snail.soft().count() + level.fx.snail.hard().count());
        });
        for (Snail.State state : Snail.State.values()) assertTrue(seen[state.ordinal()], "the scenario must reach " + state);
        assertTrue(gobs[0] > 0, "the gobs must actually fly");
        assertTrue(peak[0] > 0, "the snails must actually throw particles");
        assertFalse(level.player.isGotHit(), "every gob passed under the hero or was broken");
        assertTrue(maxRock[0] > 0, "an odd snail's body must rock when the hero walks up to it");
        assertWithinBudget("snail notice, wind-up, spit, gob, reload, death and body", SNAIL_CEILING, bytes);
    }

    private static final int FROG_CYCLE_FRAMES = 240, FROG_SEEN_FRAME = 5, FROG_CUT_FRAME = 70, FROG_KILL_FRAME = 140, FROG_FINISH_FRAME = 200;
    private static final float[] FROG_ROUTE = {536, 320, 440, 320, 344, 320};

    /**
     * Frogs in turn through the real {@code Level} of frog-test.tmx: each sees the hero, croaks, gapes with its specks and lashes under the hero, who is held over the line. One
     * in two has its tongue cut (or burnt) and sits stunned; the other is killed in its next hop, leaves its body and crumbles or burns.
     */
    @Test void frogThroughTheRealLevel() {
        Level level = harness.roomOf("frog-test", 0);
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);
        Frog[] frogs = new Frog[(AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES) / FROG_CYCLE_FRAMES + 1];
        for (int k = 0; k < frogs.length; k++) {
            frogs[k] = new Frog(harness.assets(), harness.game(), FROG_ROUTE);
            frogs[k].setPlayer(level.player);
            frogs[k].setRoom(level.ground, level.fx);
        }
        boolean[] seen = new boolean[Frog.State.values().length];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = i / FROG_CYCLE_FRAMES, f = i % FROG_CYCLE_FRAMES;
            Frog frog = frogs[k];
            if (f < FROG_SEEN_FRAME || f > FROG_KILL_FRAME) level.player.position.set(HERO_FAR_X, HERO_Y);
            else level.player.position.set(480 - HeroBody.RIGHT, HERO_Y - HERO_LIFT);
            level.player.velocity().setZero();
            if (f == FROG_CUT_FRAME && k % 2 == 0) frog.breakApart(k % 4 == 0);
            if (f == FROG_KILL_FRAME && k % 2 == 1) frog.collidedWithActor(true);
            if (f == FROG_FINISH_FRAME && k % 2 == 1) { if (k % 4 == 1) frog.burnUp(); else frog.crumble(); }
            if (!frog.isRemoved()) { frog.update(STEP); frog.render(batch); seen[frog.state().ordinal()] = true; }
            level.fx.snail.update(STEP);
            level.fx.snail.render(batch);
        });
        for (Frog.State state : Frog.State.values()) assertTrue(seen[state.ordinal()], "the scenario must reach " + state);
        assertFalse(level.player.isGotHit(), "every tongue passed under the hero or was cut");
        assertWithinBudget("frog notice, wind-up, lash, stun, hop, death and body", FROG_CEILING, bytes);
    }

    private static final int LEECH_CYCLE_FRAMES = 400, LEECH_KILL_FRAME = 330, LEECH_FINISH_FRAME = 370;

    /** Leeches in turn through the real {@code Level} of leech-test.tmx: a round of the post each, then killed there, the body crumbled or burnt. */
    @Test void leechThroughTheRealLevel() {
        Level level = harness.roomOf("leech-test", 0);
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);
        Leech[] leeches = new Leech[(AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES) / LEECH_CYCLE_FRAMES + 1];
        for (int k = 0; k < leeches.length; k++) {
            leeches[k] = new Leech(harness.assets(), harness.game(), 336, 288, .5f);
            leeches[k].setPlayer(level.player);
            leeches[k].setRoom(level.ground, level.fx);
        }
        boolean[] seen = new boolean[Leech.State.values().length];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = i / LEECH_CYCLE_FRAMES, f = i % LEECH_CYCLE_FRAMES;
            Leech leech = leeches[k];
            if (f == LEECH_KILL_FRAME) leech.collidedWithActor(true);
            if (f == LEECH_FINISH_FRAME) { if (k % 2 == 1) leech.burnUp(); else leech.crumble(); }
            if (!leech.isRemoved()) { leech.update(STEP); leech.render(batch); seen[leech.state().ordinal()] = true; }
            level.fx.snail.update(STEP);
            level.fx.snail.render(batch);
        });
        for (Leech.State state : Leech.State.values()) assertTrue(seen[state.ordinal()], "the scenario must reach " + state);
        assertWithinBudget("leech round its post, death and body", LEECH_CEILING, bytes);
    }

    private static final int HEDGEHOG_CYCLE_FRAMES = 320, HEDGEHOG_HEARD_FRAME = 5, HEDGEHOG_SWING_FRAME = 70, HEDGEHOG_FAR_FRAME = 100;
    private static final int HEDGEHOG_KILL_FRAME = 245, HEDGEHOG_PUSH_FRAME = 265, HEDGEHOG_FINISH_FRAME = 290, HEDGEHOG_KINDS = 4, HEDGEHOG_BURNT = 3;
    private static final float HEDGEHOG_X = 320, HEDGEHOG_Y = 304, HEDGEHOG_W = 24, HEDGEHOG_H = 16, HEDGEHOG_OFF_NEG = 3, HEDGEHOG_OFF_POS = 4;
    /** Hero positions (body left edge): in its hearing and out of reach; beside the sword's reach of the ball; beside its body. */
    private static final float HERO_HEARD_X = 480 - HeroBody.RIGHT, HERO_SWORD_X = 365 - HeroBody.RIGHT, HERO_BESIDE_HEDGEHOG_X = 350 - HeroBody.RIGHT;

    /**
     * Hedgehogs in turn through the real {@code Level} of hedgehog-test.tmx (#950, D221): each shuffles to a pause, hears the hero at
     * frame {@value #HEDGEHOG_HEARD_FRAME}, notices (0.5 s), rolls up with its specks, sits rolled up, unrolls, sniffs and rolls up
     * again; at frame {@value #HEDGEHOG_SWING_FRAME} the hero is held beside its spines, out of its touch, and 10 frames on the blade meets them (the
     * clink and its sparks); at frame {@value #HEDGEHOG_FAR_FRAME} he leaves its hearing and the hedgehog loses him and shuffles on. Odd ones are
     * killed at frame {@value #HEDGEHOG_KILL_FRAME} (the blast), leave their body, are walked up to at frame
     * {@value #HEDGEHOG_PUSH_FRAME} (it rocks) and crumble or, one in four, burn at frame {@value #HEDGEHOG_FINISH_FRAME}.
     * {@code update} and {@code render} of the hedgehog, {@code Level.fx.hedgehog} and {@code Level.fx.remains} every frame.
     * Hedgehogs are built before the probe.
     */
    @Test void hedgehogThroughTheRealLevel() {
        Level level = harness.roomOf("hedgehog-test", 0);
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);   // the hero finishes appearing
        int cycles = (AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES) / HEDGEHOG_CYCLE_FRAMES + 1;
        Hedgehog[] hedgehogs = new Hedgehog[cycles];
        for (int k = 0; k < cycles; k++) {
            hedgehogs[k] = new Hedgehog(harness.assets(), harness.game(), HEDGEHOG_X, HEDGEHOG_Y, HEDGEHOG_W, HEDGEHOG_H,
                k % 3 == 2 ? 0 : HEDGEHOG_OFF_NEG, HEDGEHOG_OFF_POS);   // one in three starts at its range's left end, so it pauses there first
            hedgehogs[k].setPlayer(level.player);
            hedgehogs[k].setRoom(level.ground, level.fx);
        }
        boolean[] seen = new boolean[Hedgehog.State.values().length];
        int[] peak = new int[1];
        float[] maxRock = new float[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = i / HEDGEHOG_CYCLE_FRAMES, f = i % HEDGEHOG_CYCLE_FRAMES;
            Hedgehog h = hedgehogs[k];
            if (f == 0) level.player.position.set(HERO_FAR_X, HERO_Y);
            if (f == HEDGEHOG_HEARD_FRAME) level.player.position.set(HERO_HEARD_X, HERO_Y);
            if (f == HEDGEHOG_SWING_FRAME) { level.player.position.set(HERO_SWORD_X, HERO_Y); level.player.velocity().setZero(); level.player.facingRight = false; }
            if (f == HEDGEHOG_SWING_FRAME + 10) h.hitBySword();   // the blade meets the spines: the clink
            if (f == HEDGEHOG_FAR_FRAME) level.player.position.set(HERO_FAR_X, HERO_Y);
            if (f == HEDGEHOG_KILL_FRAME && k % 2 == 1) h.collidedWithActor(true);
            if (f == HEDGEHOG_PUSH_FRAME && k % 2 == 1) level.player.position.set(HERO_BESIDE_HEDGEHOG_X, HERO_Y);
            if (f == HEDGEHOG_FINISH_FRAME && k % 2 == 1) { if (k % HEDGEHOG_KINDS == HEDGEHOG_BURNT) h.burnUp(); else h.crumble(); }
            if (!h.isRemoved()) {
                h.update(STEP); h.render(batch); seen[h.state().ordinal()] = true;
                maxRock[0] = Math.max(maxRock[0], Math.abs(h.rockAngle()));
            }
            level.fx.hedgehog.update(STEP);
            level.fx.hedgehog.render(batch);
            level.fx.remains.update(STEP);
            level.fx.remains.render(batch);
            peak[0] = Math.max(peak[0], level.fx.hedgehog.soft().count() + level.fx.hedgehog.hard().count());
        });
        for (Hedgehog.State state : Hedgehog.State.values()) assertTrue(seen[state.ordinal()], "the scenario must reach " + state);
        assertTrue(peak[0] > 0, "the hedgehogs must actually throw particles");
        assertTrue(maxRock[0] > 0, "an odd hedgehog's body must rock when the hero walks up to it");
        assertWithinBudget("hedgehog notice, roll-up, rolled, unroll, sniff, clink, death and body", HEDGEHOG_CEILING, bytes);
    }

    private static final int MAGPIE_CYCLE_FRAMES = 300, MAGPIE_FAR_FRAMES = 8, MAGPIE_RUN_FRAMES = 68, MAGPIE_BREAK_FRAME = 80, MAGPIE_KILL_FRAME = 115;
    private static final int MAGPIE_PUSH_FRAME = 200, MAGPIE_FINISH_FRAME = 260, MAGPIE_KINDS = 4, MAGPIE_FIRE = 2, MAGPIE_BURNT = 3;
    private static final float MAGPIE_X = 512, MAGPIE_Y = 136, MAGPIE_SIZE_W = 32, MAGPIE_SIZE_H = 24, MAGPIE_RUN_FROM = 330, MAGPIE_SPEED = 129;
    private static final float MAGPIE_BESIDE_X = 531 - HeroBody.CENTRE, MAGPIE_FAR_X = 3;

    /**
     * Magpies in turn through the real {@code Level} of magpie-test.tmx (#949, D221): each perches, tosses its cone, sees the hero
     * run in from the left, notices (0.5 s), aims, throws and reloads; the hero is held still after frame {@value #MAGPIE_RUN_FRAMES},
     * short of the spot, so every cone lands on the floor in a burst. Kinds in turn: the cone cut by the blade in the air, a bird
     * killed after the landing (it lies, is walked up to and crumbles), the cone burnt in the air, and a bird killed and burnt.
     * {@code update} and {@code render} of the magpie, {@code Level.fx.magpie} and {@code Level.fx.remains} every frame.
     */
    @Test void magpieThroughTheRealLevel() {
        Level level = harness.roomOf("magpie-test", 0);
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);   // the hero finishes appearing
        int cycles = (AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES) / MAGPIE_CYCLE_FRAMES + 1;
        Magpie[] magpies = new Magpie[cycles];
        for (int k = 0; k < cycles; k++) {
            magpies[k] = new Magpie(harness.assets(), harness.game(), MAGPIE_X, MAGPIE_Y, MAGPIE_SIZE_W, MAGPIE_SIZE_H, true);
            magpies[k].setPlayer(level.player);
            magpies[k].setRoom(level.ground, level.fx);
        }
        boolean[] seen = new boolean[Magpie.State.values().length];
        int[] peak = new int[1], cones = new int[1];
        float[] maxRock = new float[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = i / MAGPIE_CYCLE_FRAMES, f = i % MAGPIE_CYCLE_FRAMES;
            Magpie m = magpies[k];
            if (f < MAGPIE_FAR_FRAMES) {   // out of sight first, so it perches
                level.player.position.set(MAGPIE_FAR_X, HERO_Y);
                level.player.velocity().setZero();
            } else if (f < MAGPIE_RUN_FRAMES) {
                level.player.position.set(MAGPIE_RUN_FROM + MAGPIE_SPEED * STEP * (f - MAGPIE_FAR_FRAMES) - HeroBody.CENTRE, HERO_Y);
                level.player.velocity().set(MAGPIE_SPEED, 0);
            } else if (f == MAGPIE_RUN_FRAMES) level.player.velocity().setZero();
            if (f == MAGPIE_BREAK_FRAME && k % 2 == 0) m.breakApart(k % MAGPIE_KINDS == MAGPIE_FIRE);
            if (f == MAGPIE_KILL_FRAME && k % 2 == 1) m.collidedWithActor(true);
            if (f == MAGPIE_PUSH_FRAME && k % 2 == 1) level.player.position.set(MAGPIE_BESIDE_X, HERO_Y);
            if (f == MAGPIE_FINISH_FRAME && k % 2 == 1) { if (k % MAGPIE_KINDS == MAGPIE_BURNT) m.burnUp(); else m.crumble(); }
            if (!m.isRemoved()) {
                m.update(STEP); m.render(batch); seen[m.state().ordinal()] = true;
                if (m.coneActive()) cones[0]++;
                maxRock[0] = Math.max(maxRock[0], Math.abs(m.rockAngle()));
            }
            level.fx.magpie.update(STEP);
            level.fx.magpie.render(batch);
            level.fx.remains.update(STEP);
            level.fx.remains.render(batch);
            peak[0] = Math.max(peak[0], level.fx.magpie.soft().count() + level.fx.magpie.hard().count());
        });
        for (Magpie.State state : Magpie.State.values()) assertTrue(seen[state.ordinal()], "the scenario must reach " + state);
        assertTrue(cones[0] > 0, "the cones must actually fly");
        assertTrue(peak[0] > 0, "the magpies must actually throw particles");
        assertFalse(level.player.isGotHit(), "every cone landed short of the hero or was broken");
        assertEquals(0, maxRock[0], 0f, "a magpie's body is soft: it lies still when the hero walks up to it");
        assertWithinBudget("magpie toss, notice, wind-up, throw, cone, reload, death and body", MAGPIE_CEILING, bytes);
    }

    private static final int OWL_CYCLE_FRAMES = 420, OWL_KINDS = 3, OWL_KILL_FRAME = 230, OWL_PUSH_FRAME = 330, OWL_FINISH_FRAME = 380;
    private static final float OWL_X = 512, OWL_Y = 64, OWL_FLOOR = 320, OWL_HERO_X = 560;

    /**
     * Owls in turn through the real {@code Level} of owl-test.tmx (#955, D250): each runs its clock (shut, lids, open), turns to the
     * hero when he stands in range, and dives when he steps with the eyes open; the hero is invulnerable so the dive ends and the
     * owl flies home. Then a bird killed (or burnt) while diving falls, lies, is walked up to and crumbles or burns.
     * {@code update} and {@code render} of the owl, {@code Level.fx.owl} and {@code Level.fx.remains} every frame.
     */
    @Test void owlThroughTheRealLevel() {
        Level level = harness.roomOf("owl-test", 0);
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);
        int cycles = (AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES) / OWL_CYCLE_FRAMES + 1;
        Owl[] owls = new Owl[cycles];
        for (int k = 0; k < cycles; k++) {
            owls[k] = new Owl(harness.assets(), harness.game(), OWL_X, OWL_Y, 32, 32, true, 0);
            owls[k].setPlayer(level.player);
            owls[k].setRoom(level.ground, level.fx);
        }
        harness.invulnerable = true;
        boolean[] seen = new boolean[Owl.State.values().length];
        int[] peak = new int[1];
        float[] maxRock = new float[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = i / OWL_CYCLE_FRAMES, f = i % OWL_CYCLE_FRAMES;
            Owl o = owls[k];
            // He stands in range, still, then steps back and forth through the open eyes.
            if (f == 0) { level.player.position.set(OWL_HERO_X - HeroBody.CENTRE, OWL_FLOOR - 48); level.player.velocity().setZero(); }
            // his own movement is what the owl reads: in the air on some frames through the open eyes (the hero is not updated, as in the other scenarios)
            level.player.setOnGround(!(f > 150 && f < 215 && (f / 8) % 2 == 0));
            if (f == OWL_KILL_FRAME && k % OWL_KINDS != 0) o.collidedWithActor(true);
            if (f == OWL_PUSH_FRAME && k % OWL_KINDS != 0) level.player.position.set(o.centreX() + 18 - HeroBody.CENTRE, OWL_FLOOR - 48);
            if (f == OWL_FINISH_FRAME && k % OWL_KINDS == 1) o.crumble();
            if (f == OWL_FINISH_FRAME && k % OWL_KINDS == 2) o.burnUp();
            if (!o.isRemoved()) {
                o.update(STEP); o.render(batch); seen[o.state().ordinal()] = true;
                maxRock[0] = Math.max(maxRock[0], Math.abs(o.rockAngle()));
            }
            level.fx.owl.update(STEP);
            level.fx.owl.render(batch);
            level.fx.remains.update(STEP);
            level.fx.remains.render(batch);
            peak[0] = Math.max(peak[0], level.fx.owl.soft().count() + level.fx.owl.hard().count());
        });
        for (Owl.State state : Owl.State.values()) assertTrue(seen[state.ordinal()], "the scenario must reach " + state);
        assertTrue(peak[0] > 0, "the owls must actually throw particles");
        assertWithinBudget("owl clock, look, dive, return, death and body", OWL_CEILING, bytes);
    }

    /**
     * The crystal (#1165) in the owl's test room: its clock, sight and glint, a shot at a hero in the air, the splinter in flight, its
     * burst, and every second crystal broken by a ball. {@code update} and {@code render} every frame.
     */
    @Test void crystalThroughTheRealLevel() {
        Level level = harness.roomOf("owl-test", 0);
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);
        int cycles = (AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES) / OWL_CYCLE_FRAMES + 1;
        com.jlogicsoftware.kimeria.entity.objects.Crystal[] crystals = new com.jlogicsoftware.kimeria.entity.objects.Crystal[cycles];
        for (int k = 0; k < cycles; k++)
            crystals[k] = new com.jlogicsoftware.kimeria.entity.objects.Crystal(harness.assets(), level.player, level.ground, harness.game().trapWarnings(), OWL_X, OWL_Y, 0);
        harness.invulnerable = true;
        boolean[] seen = new boolean[2];
        com.badlogic.gdx.math.Rectangle ball = new com.badlogic.gdx.math.Rectangle(), scratch = new com.badlogic.gdx.math.Rectangle();
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = i / OWL_CYCLE_FRAMES, f = i % OWL_CYCLE_FRAMES;
            var c = crystals[k];
            if (f == 0) { level.player.position.set(OWL_HERO_X - HeroBody.CENTRE, OWL_FLOOR - 48); level.player.velocity().setZero(); }
            level.player.setOnGround(!(f > 150 && f < 215 && (f / 8) % 2 == 0));
            if (f == OWL_KILL_FRAME + 60 && k % 2 == 1) c.hitByFireball(ball.set(c.heartX(), c.heartY(), 8, 8), scratch);
            c.update(STEP);
            c.render(batch);
            if (c.isShooting()) seen[0] = true;
            if (c.isBroken()) seen[1] = true;
        });
        assertTrue(seen[0], "a shot must fly");
        assertTrue(seen[1], "a crystal must break");
        assertWithinBudget("crystal clock, sight, shot, burst and break", OWL_CEILING, bytes);
    }

    /** Measured 0.0 B/frame in 3 runs (2026-12-16, #977). The look-up runs at a body's landing and at every push, so nothing in it may allocate. */
    static final double FLOOR_LOOK_UP_CEILING = 4;

    /** {@code RoomGround.floorInto} over a floor of a block, a wall, a stopped lift and a falling platform, several times a frame. */
    @Test void theFloorUnderABodyIsLookedUp() {
        Level level = harness.roomOf("beetle-test", 0);
        level.ground.collisionBlocks.clear();
        level.ground.escalators.clear();
        level.ground.fallingPlatforms.clear();
        level.ground.collisionBlocks.add(CollisionBlock.plain(0, OWL_Y, 100, 16));
        level.ground.collisionBlocks.add(CollisionBlock.plain(100, OWL_Y - 32, 16, 64));
        level.ground.escalators.add(new Escalator(harness.assets(), 116, OWL_Y, 32, 16, true, 2, 2, "", false));
        level.ground.fallingPlatforms.add(new FallingPlatform(harness.assets(), 148, OWL_Y, 32, 16, o -> { }, null));
        Rectangle floor = new Rectangle();
        float[] width = new float[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            for (int k = 0; k < 8; k++) {
                level.ground.floorInto(OWL_Y, 80 + k, 110 + k, floor);
                width[0] = floor.width;
            }
        });
        assertEquals(180, width[0], 0f, "all four join");
        assertWithinBudget("the floor under a body", FLOOR_LOOK_UP_CEILING, bytes);
    }

    private static final int AIR_CYCLE_FRAMES = 60, AIR_KILL_FRAME = 1, AIR_PUSH_FRAME = 4, AIR_FINISH_FRAME = 20, AIR_ENDS = 3;

    /**
     * The owl and the magpie in turn killed on their boughs of owl-test.tmx's room (#1055, D291), the hero passing them while they fall (soft, D291:
     * no sway), and finished in the air: crumbled, burnt, or stomped by the hero coming down on them. {@code update} and {@code render} of the bird and
     * {@code Level.fx.remains} every frame. Birds are built before the probe.
     */
    @Test void fallingBirdsPassedAndFinishedInTheAirThroughTheRealLevel() {
        Level level = harness.roomOf("owl-test", 0);
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);
        int cycles = (AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES) / AIR_CYCLE_FRAMES + 1;
        com.jlogicsoftware.kimeria.entity.enemy.RemainsEnemy<?>[] birds = new com.jlogicsoftware.kimeria.entity.enemy.RemainsEnemy<?>[cycles];
        for (int k = 0; k < cycles; k++) {
            birds[k] = k % 2 == 0 ? new Owl(harness.assets(), harness.game(), OWL_X, OWL_Y, 32, 32, true, 0)
                : new Magpie(harness.assets(), harness.game(), OWL_X, OWL_Y, MAGPIE_SIZE_W, MAGPIE_SIZE_H, true);
            birds[k].setPlayer(level.player);
            birds[k].setRoom(level.ground, level.fx);
        }
        Rectangle box = new Rectangle();
        int[] swayed = new int[1];
        int[] ended = new int[AIR_ENDS];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = i / AIR_CYCLE_FRAMES, f = i % AIR_CYCLE_FRAMES, end = k / 2 % AIR_ENDS;
            var bird = birds[k];
            if (f == 0) { level.player.position.set(HERO_FAR_X, HERO_Y); level.player.velocity.setZero(); }
            if (f == AIR_KILL_FRAME) bird.collidedWithActor(true);
            if (f == AIR_PUSH_FRAME) {
                bird.remainsInto(box);
                level.player.position.set(box.x + box.width / 2 - HeroBody.CENTRE, box.y);
                level.player.velocity.set(PASSER_SPEED, 0);
            }
            if (f == AIR_FINISH_FRAME && bird.isRemains()) {
                ended[end]++;
                if (end == 0) bird.crumble();
                else if (end == 1) bird.burnUp();
                else { bird.remainsInto(box); level.player.position.set(box.x + box.width / 2 - HeroBody.CENTRE, box.y - 47); level.player.velocity.set(0, 300); }
            }
            if (!bird.isRemoved()) { bird.update(STEP); bird.render(batch); if (bird.rockAngle() != 0) swayed[0]++; }
            level.fx.remains.update(STEP);
            level.fx.remains.render(batch);
        });
        assertEquals(0, swayed[0], "the falling birds are soft: no sway");
        for (int e = 0; e < AIR_ENDS; e++) assertTrue(ended[e] > 0, "end " + e + " must be reached in the air");
        assertWithinBudget("owl and magpie passed and finished while they fall", OWL_CEILING, bytes);
    }

    /** Measured 416.2 B/frame in 3 runs (2026-12-11, #956, D251): the hero's own {@code Player.update} in the harness, a flat cost that the snare does not move. The same loop with the hero standing out of every loop measured 176.1 to 416.2 (the harness's jitter, as the 380 B of the forest-2 rooms), and a frame-by-frame trace of the cycle (catch, lift, 3 s hanging, a cut, the fall) stayed at 416 B on every frame, 420 on the swing's press and 440 on the one frame the cut lands (a rim and a state change in the hero's own code, one frame in 300). Ceiling = highest run + about 10 %. */
    static final double SNARE_CEILING = 460;
    private static final int SNARE_CYCLE_FRAMES = 300, SNARE_CUT_FRAME = 90;
    private static final float SNARE_X = 224, SNARE_FLOOR = 320;

    /**
     * Snares in turn through the real {@code Level} of snare-test.tmx (#956, D251; its own snares removed, ours built before the probe; the hero's own {@code update} runs, not the level's, whose common cost is the room's, as in the owl scenario): the hero
     * steps into the loop, is lifted, hangs, and on even cycles swings and cuts the cord (he falls), on odd ones the cord frays and he is let
     * down at 3 s. {@code update} and {@code render} of the snare and the hero (cord, ring, fibres) every frame.
     */
    @Test void snareThroughTheRealLevel() {
        Level level = harness.roomOf("snare-test", 0);
        level.objects.removeIf(o -> o instanceof Snare);
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);
        int cycles = (AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES) / SNARE_CYCLE_FRAMES + 1;
        Snare[] snares = new Snare[cycles];
        for (int k = 0; k < cycles; k++) { snares[k] = new Snare(harness.assets(), SNARE_X, SNARE_FLOOR - Snare.HEIGHT, k % 4 < 2); snares[k].setPlayer(level.player); }
        boolean[] seen = new boolean[Snare.Phase.values().length];
        int[] caught = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = i / SNARE_CYCLE_FRAMES, f = i % SNARE_CYCLE_FRAMES;
            Snare s = snares[k];
            if (f == 0) { level.player.position.set(SNARE_X + Snare.WIDTH / 2 - HeroBody.CENTRE, SNARE_FLOOR - 48); level.player.velocity().setZero(); level.player.setOnGround(true); }
            harness.held.clear(); harness.pressed.clear();
            if (f == SNARE_CUT_FRAME && k % 2 == 0) { harness.held.add(com.badlogic.gdx.Input.Keys.K); harness.pressed.add(com.badlogic.gdx.Input.Keys.K); }
            seen[s.phase().ordinal()] = true;
            s.update(STEP);
            level.player.update(STEP);
            if (level.player.isSnared()) caught[0]++;
            seen[s.phase().ordinal()] = true;
            s.render(batch);
            level.player.render(batch);
        });
        for (Snare.Phase phase : Snare.Phase.values()) assertTrue(seen[phase.ordinal()], "the scenario must reach " + phase);
        assertTrue(caught[0] > 100, "the hero must actually hang (" + caught[0] + " frames)");
        assertWithinBudget("snare catch, lift, hang, fray, cut and fall", SNARE_CEILING, bytes);
    }

    /** The trap's own update, lethal check, particles and drawing (#957, D252): the same 8 B ceiling as the monsters. */
    static final double CHASE_CEILING = 8;
    private static final int CHASE_CYCLE_FRAMES = 420, CHASE_LINE_FRAME = 60;

    /**
     * The dripping stalactite (#1166, D313) through the real level: a hero held running under it, so that it swells, drips and
     * gathers again for the whole run, every second drop cut in the air. {@code update}, {@code render} and {@code Level.fx.drip}.
     */
    @Test void drippingStalactite() {
        Level level = harness.roomOf("drip-test", 0);
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);   // the hero finishes appearing
        com.jlogicsoftware.kimeria.entity.objects.DripStalactite drip = null;
        for (int i = 0; i < level.objects.size(); i++)
            if (level.objects.get(i) instanceof com.jlogicsoftware.kimeria.entity.objects.DripStalactite d) drip = d;
        var stalactite = drip;
        var batch = new com.jlogicsoftware.kimeria.testsupport.NoopBatch();
        int[] drops = new int[1];
        boolean[] was = new boolean[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            level.player.position.set(400, 276 - 20);
            level.player.velocity().set(129, 0);
            stalactite.update(STEP);
            level.fx.drip.update(STEP);
            if (stalactite.drip().active() && !was[0] && ++drops[0] % 2 == 0) stalactite.breakApart(drops[0] % 4 == 0);
            was[0] = stalactite.drip().active();
            stalactite.render(batch);
        });
        assertTrue(drops[0] >= 4, "drops " + drops[0]);
        assertTrue(bytes <= 8, "dripping stalactite: " + bytes + " B/frame");
        System.out.println("ALLOC drippingStalactite " + bytes);
    }

    /**
     * Bramble chases in turn (#957, D252), built before the probe: each rests with its canes going out and back, warns when the hero passes the line,
     * and comes across a 640 px view, its thicket filling the screen behind it. {@code update}, {@code lethalTo}, {@code render} and {@code renderWall} every frame.
     */
    @Test void brambleChase() {
        com.jlogicsoftware.kimeria.tiled.TiledObject o = new com.jlogicsoftware.kimeria.tiled.TiledObject();
        o.type = "BrambleChase"; o.width = 56; o.height = 368;
        Rectangle room = new Rectangle(0, 0, 1700, 368), view = new Rectangle(0, 4, 640, 360), hero = new Rectangle(100, 276, HERO_WIDTH, HERO_HEIGHT);
        int[] heard = new int[2], peak = new int[1];
        com.jlogicsoftware.kimeria.entity.objects.BrambleChase.Listener listener = new com.jlogicsoftware.kimeria.entity.objects.BrambleChase.Listener() {
            @Override public void warned(boolean assisted) { heard[0]++; }
            @Override public void crept(float volume) { heard[1]++; }
            @Override public void lashed() { }
        };
        var chases = new com.jlogicsoftware.kimeria.entity.objects.BrambleChase[(AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES) / CHASE_CYCLE_FRAMES + 1];
        for (int k = 0; k < chases.length; k++) chases[k] = new com.jlogicsoftware.kimeria.entity.objects.BrambleChase(harness.assets(), o, 220, 304, room, harness.game().trapWarnings(), () -> hero, listener);
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            var c = chases[i / CHASE_CYCLE_FRAMES];
            hero.x = i % CHASE_CYCLE_FRAMES < CHASE_LINE_FRAME ? 100 : 260;
            c.update(STEP);
            c.lethalTo(hero);
            c.render(batch);
            c.renderWall(batch, view);
            peak[0] = Math.max(peak[0], c.specks().count());
        });
        assertTrue(heard[0] > 0 && heard[1] > 0 && peak[0] > 0, "the wall must warn, come and throw earth");
        assertWithinBudget("bramble chase", CHASE_CEILING, bytes);
    }

    private static final int WOLF_CYCLE_FRAMES = 420, WOLF_SEEN_FRAME = 10, WOLF_PUSH_AFTER_KILL = 30, WOLF_FINISH_AFTER_KILL = 90;
    private static final int WOLF_KINDS = 4, WOLF_BURNT = 3;
    private static final float WOLF_X = 640, WOLF_Y = 296, WOLF_W = 48, WOLF_H = 24, WOLF_OFF = 6, WOLF_LIFT = 40;
    /** Hero positions (x of the 64 px frame): 150 px ahead of the muzzle, in its sight; far, out of sight and hearing. */
    private static final float WOLF_HERO_AHEAD_X = 489 - 29, WOLF_HERO_FAR_X = 3;

    /**
     * Wolves in turn through the real {@code Level} of wolf-test.tmx (#331, D115). Each cycle the hero appears 150 px ahead (frame
     * {@value #WOLF_SEEN_FRAME}; every even wolf spawns at its range's left end, so it sniffs there first); the wolf notices
     * (0.5 s) and sprints; the hero jumps behind it as it runs, so it skids and turns; it commits, winds up with its breath streaks
     * and lunges, and the hero is gone when the jaws leave (a miss). Even wolves bite, recover, chase a hero lifted 40 px (out of
     * reach: it runs to its range end and bays), give up and trot on. Odd wolves are killed in the lunge (the body slides on),
     * lie, are walked up to ({@value #WOLF_PUSH_AFTER_KILL} frames later: they lie still, D291) and crumble or, one in {@value #WOLF_KINDS}, burn.
     * {@code update} and {@code render} of the wolf, {@code Level.fx.wolf} and {@code Level.fx.remains} every frame. Wolves are
     * built before the probe.
     */
    @Test void wolfThroughTheRealLevel() {
        Level level = harness.roomOf("wolf-test", 0);
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);   // the hero finishes appearing
        int cycles = (AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES) / WOLF_CYCLE_FRAMES + 1;
        Wolf[] wolves = new Wolf[cycles];
        for (int k = 0; k < cycles; k++) {
            // Even wolves spawn at the left end of the same range (x 544..736), so they sniff there before the hero comes into view.
            wolves[k] = k % 2 == 0 ? new Wolf(harness.assets(), harness.game(), WOLF_X - WOLF_OFF * 16, WOLF_Y, WOLF_W, WOLF_H, 0, 2 * WOLF_OFF)
                : new Wolf(harness.assets(), harness.game(), WOLF_X, WOLF_Y, WOLF_W, WOLF_H, WOLF_OFF, WOLF_OFF);
            wolves[k].setPlayer(level.player);
            wolves[k].setRoom(level.ground, level.fx);
        }
        boolean[] seen = new boolean[Wolf.State.values().length];
        boolean[] turned = new boolean[cycles], missed = new boolean[cycles], recovered = new boolean[cycles], lifted = new boolean[cycles], done = new boolean[cycles];
        int[] killedAt = new int[cycles], peak = new int[1];
        float[] maxRock = new float[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = i / WOLF_CYCLE_FRAMES, f = i % WOLF_CYCLE_FRAMES;
            Wolf wolf = wolves[k];
            if (f == 0) level.player.position.set(WOLF_HERO_FAR_X, HERO_Y);
            if (f == WOLF_SEEN_FRAME) level.player.position.set(WOLF_HERO_AHEAD_X, HERO_Y);
            Wolf.State st = wolf.state();
            if (st == Wolf.State.CHASE && !turned[k] && wolf.speed() > 100) {   // he jumps behind it as it runs: it must skid and turn
                level.player.position.set(wolf.position.x + 148 - HeroBody.RIGHT, HERO_Y);
                turned[k] = true;
            }
            if (st == Wolf.State.LUNGE && !missed[k]) {
                level.player.position.set(WOLF_HERO_FAR_X, HERO_Y);   // gone as the jaws leave: a miss
                missed[k] = true;
                if (k % 2 == 1) { wolf.collidedWithActor(true); killedAt[k] = f; }   // odd wolves are killed in the lunge
            }
            if (st == Wolf.State.RECOVER) recovered[k] = true;
            if (recovered[k] && st == Wolf.State.CHASE && !lifted[k]) lifted[k] = true;   // then he stands 40 px up, out of its reach
            if (lifted[k] && !done[k]) {
                if (wolf.state() == Wolf.State.TROT) { done[k] = true; level.player.position.set(WOLF_HERO_FAR_X, HERO_Y); }
                else { level.player.position.set(WOLF_HERO_AHEAD_X, HERO_Y - WOLF_LIFT); level.player.velocity().setZero(); }
            }
            if (killedAt[k] > 0 && f == killedAt[k] + WOLF_PUSH_AFTER_KILL) level.player.position.set(wolf.position.x + 8 - HeroBody.RIGHT, HERO_Y);
            if (killedAt[k] > 0 && f == killedAt[k] + WOLF_FINISH_AFTER_KILL) { if (k % WOLF_KINDS == WOLF_BURNT) wolf.burnUp(); else wolf.crumble(); }
            if (!wolf.isRemoved()) {
                wolf.update(STEP); wolf.render(batch); seen[wolf.state().ordinal()] = true;
                maxRock[0] = Math.max(maxRock[0], Math.abs(wolf.rockAngle()));
            }
            level.fx.wolf.update(STEP);
            level.fx.wolf.render(batch);
            level.fx.remains.update(STEP);
            level.fx.remains.render(batch);
            peak[0] = Math.max(peak[0], level.fx.wolf.soft().count() + level.fx.wolf.hard().count());
        });
        for (Wolf.State state : new Wolf.State[]{Wolf.State.TROT, Wolf.State.SNIFF, Wolf.State.NOTICE, Wolf.State.CHASE, Wolf.State.SKID,
            Wolf.State.WINDUP, Wolf.State.LUNGE, Wolf.State.BITE, Wolf.State.RECOVER, Wolf.State.BAY, Wolf.State.DEAD, Wolf.State.BURN})
            assertTrue(seen[state.ordinal()], "the scenario must reach " + state);
        assertTrue(peak[0] > 0, "the wolves must actually throw particles");
        assertFalse(level.player.isGotHit(), "the hero was gone before every bite");
        assertEquals(0, maxRock[0], 0f, "a wolf's body lies still when the hero walks up to it");
        assertWithinBudget("wolf notice, sprint, skid, wind-up, lunge, bite, recovery, bay, death and body", WOLF_CEILING, bytes);
    }

    private static final int DEVELOP_CYCLE_FRAMES = 540, DEVELOP_KILL_FRAME = 500, DEVELOP_SEEN_FRAME = 5;
    private static final float DEVELOP_HERO_X = 590, DEVELOP_READ_AWAY = 140, DEVELOP_POUNCE_AWAY = 36, DEVELOP_UP = 40, DEVELOP_RISE = -150,
        DEVELOP_SWING_GAP = 55;

    /**
     * Wolves in turn answering a hero's habits (#525, D158) in the real {@code Level} of wolf-long.tmx: each notices and chases,
     * reads a jump far from it, bites a jump near it in the air, then at its next wind-ups meets a swing with a hop and the one
     * after by waiting it out, and is killed at frame {@value #DEVELOP_KILL_FRAME}. The hero's pose, jump and swing are set by
     * hand (the swing through his fields, as the player's own update would). Update, render and {@code wolfFx} every frame.
     */
    @Test void wolfDevelopThroughTheRealLevel() throws Exception {
        Level level = harness.roomOf("wolf-long", 0);
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);
        int cycles = (AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES) / DEVELOP_CYCLE_FRAMES + 1;
        Wolf[] wolves = new Wolf[cycles];
        for (int k = 0; k < cycles; k++) {
            wolves[k] = new Wolf(harness.assets(), harness.game(), 800, WOLF_Y, WOLF_W, WOLF_H, 20, 6);
            wolves[k].setPlayer(level.player);
            wolves[k].setRoom(level.ground, level.fx);
        }
        var attacking = com.jlogicsoftware.kimeria.entity.player.Player.class.getDeclaredField("isAttacking");
        var swings = com.jlogicsoftware.kimeria.entity.player.Player.class.getDeclaredField("swingNumber");
        attacking.setAccessible(true);
        swings.setAccessible(true);
        boolean[] seen = new boolean[Wolf.State.values().length];
        int[] step = new int[1], held = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = i / DEVELOP_CYCLE_FRAMES, f = i % DEVELOP_CYCLE_FRAMES;
            Wolf wolf = wolves[k];
            var hero = level.player;
            try {
                if (f == 0) { step[0] = 0; held[0] = 0; attacking.setBoolean(hero, false); hero.position.set(WOLF_HERO_FAR_X, HERO_Y); hero.setOnGround(true); }
                if (f == DEVELOP_SEEN_FRAME) { hero.position.set(DEVELOP_HERO_X - HeroBody.CENTRE, HERO_Y); hero.velocity().setZero(); hero.setOnGround(true); }
                Wolf.State st = wolf.state();
                if (st == Wolf.State.CHASE && step[0] == 0 && wolf.speed() > 100) {          // a jump far from it: read
                    hero.position.set(wolf.centreX() - DEVELOP_READ_AWAY - HeroBody.CENTRE, HERO_Y - DEVELOP_UP);
                    hero.velocity().set(0, DEVELOP_RISE); hero.setOnGround(false); step[0] = 1;
                } else if (step[0] == 1 && st == Wolf.State.CHASE) {                          // he lands, then jumps right by it: the jump bite
                    hero.position.set(WOLF_HERO_FAR_X, HERO_Y); hero.velocity().setZero(); hero.setOnGround(true); step[0] = 2;
                } else if (step[0] == 2 && st == Wolf.State.CHASE) {
                    hero.position.set(wolf.centreX() - DEVELOP_POUNCE_AWAY - HeroBody.CENTRE, HERO_Y - DEVELOP_UP);
                    hero.velocity().set(0, DEVELOP_RISE); hero.setOnGround(false); step[0] = 3;
                } else if (step[0] == 3 && st == Wolf.State.POUNCE) {                         // gone as it leaps: a miss
                    hero.position.set(WOLF_HERO_FAR_X, HERO_Y); hero.velocity().setZero(); hero.setOnGround(true); step[0] = 4;
                } else if (step[0] >= 4 && st == Wolf.State.CHASE) {                           // in reach again
                    attacking.setBoolean(hero, false);
                    hero.position.set(wolf.jawFrontX() - DEVELOP_SWING_GAP - HeroBody.RIGHT, HERO_Y); hero.velocity().setZero(); hero.setOnGround(true);
                    hero.facingRight = true;
                } else if (step[0] >= 4 && st == Wolf.State.WINDUP && !attacking.getBoolean(hero) && step[0] < 6) { // a swing at it
                    attacking.setBoolean(hero, true);
                    swings.setInt(hero, swings.getInt(hero) + 1);
                    step[0]++;
                } else if (st == Wolf.State.RECOVER) {
                    attacking.setBoolean(hero, false);
                } else if (st == Wolf.State.HOLD && ++held[0] > 10) {
                    attacking.setBoolean(hero, false);
                }
            } catch (IllegalAccessException e) {
                throw new AssertionError(e);
            }
            if (f == DEVELOP_KILL_FRAME) wolf.collidedWithActor(true);
            if (!wolf.isRemoved()) { wolf.update(STEP); wolf.render(batch); seen[wolf.state().ordinal()] = true; }
            level.fx.wolf.update(STEP);
            level.fx.wolf.render(batch);
        });
        for (Wolf.State state : new Wolf.State[]{Wolf.State.READ, Wolf.State.POUNCE_COIL, Wolf.State.POUNCE, Wolf.State.FLINCH, Wolf.State.HOP, Wolf.State.HOLD})
            assertTrue(seen[state.ordinal()], "the scenario must reach " + state);
        assertWithinBudget("wolf landing read, jump bite, jump back and held lunge", WOLF_CEILING, bytes);
    }

    private static final int BAY_CYCLE_FRAMES = 360, BAY_SEEN_FRAME = 5, BAY_STEPS = 40, BAY_KILL_FRAME = 340;
    /** wolf-long's floor line and the height of the wolf's body. */
    private static final float BAY_FLOOR = 320, BAY_BODY_HIGH = 18;
    /** The hero's frame this far above the floor-standing one: on the perch, then dropping within the wolf's 30 px strike height (D167). */
    private static final float BAY_PERCH_AWAY = 120, BAY_PERCH_UP = 40, BAY_DROP_UP = 28, BAY_DROP_VX = 100, BAY_DROP_VY = 60, BAY_STOMP_VY = 200;

    /**
     * Wolves in turn at a perched hero (D165) in the real {@code Level} of wolf-long.tmx: each notices him, comes up and bays, steps
     * after him as he moves along his perch, leaps at him as he comes down, is bounced off while it gathers (it locks the spot of
     * his fall) and bites, then is killed at frame {@value #BAY_KILL_FRAME}. The hero's pose is set by hand. Update, render and
     * {@code wolfFx} every frame.
     */
    @Test void wolfBayAndItsBiteThroughTheRealLevel() throws Exception {
        Level level = harness.roomOf("wolf-long", 0);
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);
        int cycles = (AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES) / BAY_CYCLE_FRAMES + 1;
        Wolf[] wolves = new Wolf[cycles];
        for (int k = 0; k < cycles; k++) {
            wolves[k] = new Wolf(harness.assets(), harness.game(), 800, WOLF_Y, WOLF_W, WOLF_H, 20, 6);
            wolves[k].setPlayer(level.player);
            wolves[k].setRoom(level.ground, level.fx);
        }
        var previousFeet = com.jlogicsoftware.kimeria.entity.player.Player.class.getDeclaredField("previousFeetY");
        previousFeet.setAccessible(true);
        // Set once, outside the measured frames (reflection allocates): the hero is never updated here, so a drop on to the wolf's back counts as a stomp.
        previousFeet.setFloat(level.player, BAY_FLOOR - BAY_BODY_HIGH - 1);
        boolean[] seen = new boolean[Wolf.State.values().length], bounced = new boolean[cycles];
        int[] bayed = new int[1], coil = new int[1], longestCoil = new int[1], stepped = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = i / BAY_CYCLE_FRAMES, f = i % BAY_CYCLE_FRAMES;
            Wolf wolf = wolves[k];
            var hero = level.player;
            if (f == 0) { bayed[0] = 0; coil[0] = 0; hero.position.set(WOLF_HERO_FAR_X, HERO_Y); hero.velocity().setZero(); hero.setOnGround(true); }
            if (f == BAY_SEEN_FRAME) hero.position.set(wolf.centreX() - BAY_PERCH_AWAY - 23.5f, HERO_Y - BAY_PERCH_UP);
            Wolf.State st = wolf.state();
            if (st == Wolf.State.BAY && bayed[0] < BAY_STEPS) { hero.position.x += 1; bayed[0]++; }       // along his perch: it steps back
            else if (st == Wolf.State.BAY && bayed[0] == BAY_STEPS) {                                       // he comes down off it
                hero.position.y = HERO_Y - BAY_DROP_UP; hero.velocity().set(BAY_DROP_VX, BAY_DROP_VY); hero.setOnGround(false); bayed[0]++;
            } else if (st == Wolf.State.POUNCE_COIL && !bounced[k]) {                                       // and bounces off its back
                bounced[k] = true;
                hero.position.set(wolf.centreX() - 23.5f, BAY_FLOOR - BAY_BODY_HIGH - 1 - 48);
                hero.velocity().set(BAY_DROP_VX, BAY_STOMP_VY);
                wolf.collidedWithActor(false);
            } else if (st == Wolf.State.POUNCE) { hero.position.set(WOLF_HERO_FAR_X, HERO_Y); hero.velocity().setZero(); hero.setOnGround(true); }
            if (f == BAY_KILL_FRAME) wolf.collidedWithActor(true);
            if (!wolf.isRemoved()) {
                float was = wolf.position.x;
                wolf.update(STEP); wolf.render(batch); seen[wolf.state().ordinal()] = true;
                if (wolf.state() == Wolf.State.BAY && wolf.position.x != was) stepped[0]++;
                coil[0] = wolf.state() == Wolf.State.POUNCE_COIL ? coil[0] + 1 : 0;
                longestCoil[0] = Math.max(longestCoil[0], coil[0]);
            }
            level.fx.wolf.update(STEP);
            level.fx.wolf.render(batch);
        });
        for (Wolf.State state : new Wolf.State[]{Wolf.State.BAY, Wolf.State.POUNCE_COIL, Wolf.State.POUNCE, Wolf.State.BITE})
            assertTrue(seen[state.ordinal()], "the scenario must reach " + state);
        assertTrue(stepped[0] > 0, "it must step after him while bayed");
        assertTrue(longestCoil[0] * STEP > com.jlogicsoftware.kimeria.TrapWarnings.WOLF_POUNCE_SECONDS * 1.5f, "the bounce must lock the spot of his fall");
        assertWithinBudget("wolf bay, steps, bite off the perch and its re-aim", WOLF_CEILING, bytes);
    }

    private static final int LEAP_CYCLE_FRAMES = 300;
    private static final float LEAP_HERO_X = 650;

    /**
     * Wolves in turn on the route of wolf-route.tmx (#525, D158): each notices a hero across the gap, coils, leaps over to him and
     * winds up there; update, render and {@code wolfFx} every frame.
     */
    @Test void wolfLeapsThroughTheRealLevel() {
        Level level = harness.roomOf("wolf-route", 0);
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);
        int cycles = (AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES) / LEAP_CYCLE_FRAMES + 1;
        Wolf[] wolves = new Wolf[cycles];
        for (int k = 0; k < cycles; k++) {
            wolves[k] = new Wolf(harness.assets(), harness.game(), Wolf.Route.trace(new float[]{400, 320, 640, 320, 672, 320, 880, 320, 880, 304, 1104, 304}));
            wolves[k].setPlayer(level.player);
            wolves[k].setRoom(level.ground, level.fx);
        }
        boolean[] seen = new boolean[Wolf.State.values().length];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = i / LEAP_CYCLE_FRAMES, f = i % LEAP_CYCLE_FRAMES;
            Wolf wolf = wolves[k];
            if (f == 0) level.player.position.set(LEAP_HERO_X + 110 - HeroBody.CENTRE, HERO_Y);
            level.player.velocity().setZero();
            level.player.setOnGround(true);
            if (!wolf.isRemoved()) { wolf.update(STEP); wolf.render(batch); seen[wolf.state().ordinal()] = true; }
            level.fx.wolf.update(STEP);
            level.fx.wolf.render(batch);
        });
        for (Wolf.State state : new Wolf.State[]{Wolf.State.LEAP_COIL, Wolf.State.LEAP})
            assertTrue(seen[state.ordinal()], "the scenario must reach " + state);
        assertWithinBudget("wolf route leaps", WOLF_CEILING, bytes);
    }

    /** The floor spider's states (D102); the climb and the drop (D103) have their own scenarios below. */
    private static final Spider.State[] FLOOR_STATES = {Spider.State.CRAWL, Spider.State.NOTICE, Spider.State.CHASE, Spider.State.WINDUP,
        Spider.State.LEAP, Spider.State.BITE, Spider.State.RECOVER, Spider.State.DEAD, Spider.State.BURN};
    private static final int ROUTE_CYCLE_FRAMES = 300, ROUTE_HEARD_FRAME = 5, ROUTE_KILL_FRAME = 140, ROUTE_FINISH_FRAME = 220;
    private static final int DROP_ASIDE_FRAME = 80, DROP_AGAIN_FRAME = 250, CLIMB_DOWN_FRAME = 110, CLIMB_KILL_FRAME = 120;
    private static final float ROUTE_HERO_FAR_X = 3, DROP_UNDER_X = 460 - HeroBody.RIGHT, DROP_ASIDE_X = 480 - HeroBody.RIGHT;
    private static final float CLIMB_LEDGE_X = 430 - HeroBody.RIGHT, CLIMB_LEDGE_Y = 224 - 48, CLIMB_BELOW_X = 250 - HeroBody.RIGHT;

    /** The route of a fixture's spider, traced over its solids as {@code Level} does (built before the probe). */
    private static Spider.Route route(float[] points, Rectangle... solids) { return Spider.Route.trace(points, java.util.List.of(solids)); }

    /**
     * Spiders in turn on their silk thread through the real {@code Level} of spider-drop.tmx (#483, D103): each hears the hero
     * under its shelf, notices, runs to the lip and winds up hanging over it with glints down the column; the hero steps aside at
     * frame {@value #DROP_ASIDE_FRAME}, so the drop and the bite at the thread's end miss, it hangs and reels back up, the thread
     * drawn every frame; odd spiders are killed hanging at frame {@value #ROUTE_KILL_FRAME} (the thread snaps, the body falls) and
     * crumble or, one in four, burn at frame {@value #ROUTE_FINISH_FRAME}; even ones see the hero back under them at frame
     * {@value #DROP_AGAIN_FRAME} and wind up again. Update and render of the spider, {@code spiderFx} and {@code remainsFx}.
     */
    @Test void spiderDropThroughTheRealLevel() {
        Level level = harness.roomOf("spider-drop", 0);
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);
        int cycles = (AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES) / ROUTE_CYCLE_FRAMES + 1;
        Spider[] spiders = new Spider[cycles];
        for (int k = 0; k < cycles; k++) {
            spiders[k] = new Spider(harness.assets(), harness.game(), route(new float[]{384, 208, 448, 208, 448, 320},
                new Rectangle(0, 320, 640, 48), new Rectangle(320, 208, 128, 16)));
            spiders[k].setPlayer(level.player);
            spiders[k].setRoom(level.ground, level.fx);
        }
        boolean[] seen = new boolean[Spider.State.values().length];
        int[] peak = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = i / ROUTE_CYCLE_FRAMES, f = i % ROUTE_CYCLE_FRAMES;
            Spider s = spiders[k];
            if (f == 0) level.player.position.set(ROUTE_HERO_FAR_X, HERO_Y);
            if (f == ROUTE_HEARD_FRAME) level.player.position.set(DROP_UNDER_X, HERO_Y);
            if (f == DROP_ASIDE_FRAME) level.player.position.set(DROP_ASIDE_X, HERO_Y);
            if (f == ROUTE_KILL_FRAME && k % 2 == 1) s.collidedWithActor(true);
            if (f == ROUTE_FINISH_FRAME && k % 2 == 1) { if (k % SPIDER_KINDS == SPIDER_BURNT) s.burnUp(); else s.crumble(); }
            if (f == DROP_AGAIN_FRAME && k % 2 == 0) level.player.position.set(DROP_ASIDE_X, HERO_Y);
            if (!s.isRemoved()) { s.update(STEP); s.render(batch); seen[s.getState().ordinal()] = true; }
            level.fx.spider.update(STEP);
            level.fx.spider.render(batch);
            level.fx.remains.update(STEP);
            level.fx.remains.render(batch);
            peak[0] = Math.max(peak[0], level.fx.spider.soft().count() + level.fx.spider.hard().count());
        });
        for (Spider.State state : new Spider.State[]{Spider.State.NOTICE, Spider.State.CHASE, Spider.State.SET, Spider.State.DROP,
            Spider.State.DANGLE, Spider.State.HANG, Spider.State.REEL, Spider.State.DEAD, Spider.State.BURN})
            assertTrue(seen[state.ordinal()], "the scenario must reach " + state);
        assertTrue(peak[0] > 0, "the spiders must actually throw particles");
        assertFalse(level.player.isGotHit(), "the hero stepped out of every drop");
        assertWithinBudget("spider drop wind-up, drop, bite, hang, reel, thread, snap and body", SPIDER_ROUTE_CEILING, bytes);
    }

    /**
     * Spiders in turn on a wall through the real {@code Level} of spider-climb.tmx (#483, D103): each hears the hero on the ledge
     * above, notices, runs to the wall's foot and climbs it head up; at frame {@value #CLIMB_DOWN_FRAME} the hero is back on the
     * floor below, out of the pounce's reach, and it comes down head first; odd spiders (the first after the warm-up: the shared
     * soft-dot texture is built at level load, so kill order does not matter) are killed at frame
     * {@value #CLIMB_KILL_FRAME}, on the wall, and their bodies fall to its foot and crumble or burn at frame
     * {@value #ROUTE_FINISH_FRAME}. Update and render of the spider, {@code spiderFx} and {@code remainsFx}.
     */
    @Test void spiderClimbThroughTheRealLevel() {
        Level level = harness.roomOf("spider-climb", 0);
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);
        int cycles = (AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES) / ROUTE_CYCLE_FRAMES + 1;
        Spider[] spiders = new Spider[cycles];
        for (int k = 0; k < cycles; k++) {
            spiders[k] = new Spider(harness.assets(), harness.game(), route(new float[]{320, 320, 400, 320, 400, 224, 528, 224},
                new Rectangle(0, 320, 640, 48), new Rectangle(400, 224, 224, 96)));
            spiders[k].setPlayer(level.player);
            spiders[k].setRoom(level.ground, level.fx);
        }
        boolean[] seen = new boolean[Spider.State.values().length], wall = new boolean[2];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = i / ROUTE_CYCLE_FRAMES, f = i % ROUTE_CYCLE_FRAMES;
            Spider s = spiders[k];
            if (f == 0) level.player.position.set(ROUTE_HERO_FAR_X, HERO_Y);
            if (f == ROUTE_HEARD_FRAME) level.player.position.set(CLIMB_LEDGE_X, CLIMB_LEDGE_Y);
            if (f == CLIMB_DOWN_FRAME) level.player.position.set(CLIMB_BELOW_X, HERO_Y);
            if (f == CLIMB_KILL_FRAME && k % 2 == 1) s.collidedWithActor(true);
            if (f == ROUTE_FINISH_FRAME && k % 2 == 1) { if (k % SPIDER_KINDS == SPIDER_BURNT) s.burnUp(); else s.crumble(); }
            if (!s.isRemoved()) {
                s.update(STEP);
                s.render(batch);
                seen[s.getState().ordinal()] = true;
                if (s.onWall()) wall[s.headUp() ? 0 : 1] = true;
            }
            level.fx.spider.update(STEP);
            level.fx.spider.render(batch);
            level.fx.remains.update(STEP);
            level.fx.remains.render(batch);
        });
        assertTrue(wall[0] && wall[1], "it climbs the wall head up and comes down head first");
        for (Spider.State state : new Spider.State[]{Spider.State.NOTICE, Spider.State.CHASE, Spider.State.DEAD, Spider.State.BURN})
            assertTrue(seen[state.ordinal()], "the scenario must reach " + state);
        assertFalse(level.player.isGotHit(), "it never struck from the wall");
        assertWithinBudget("spider wall climb, its body falling from the wall", SPIDER_ROUTE_CEILING, bytes);
    }

    /** A pickup spark burst every {@link #BURST_CYCLE_FRAMES} frames through the real {@code Level.pickupSparks()} (#402), updated and drawn each frame. */
    @Test void pickupSparksThroughTheRealLevel() {
        Level level = harness.roomOf("forest-1", FIREBALL_ROOM);
        int[] peak = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % BURST_CYCLE_FRAMES == 0) level.pickupSparks().burst(100, 200);
            level.pickupSparks().update(STEP);
            level.pickupSparks().render(batch);
            peak[0] = Math.max(peak[0], level.pickupSparks().sparks().count());
        });
        assertTrue(peak[0] > 0, "the bursts must actually throw sparks in this scenario");
        assertWithinBudget("pickup sparks", PICKUP_SPARKS_CEILING, bytes);
    }

    /** Measured 0.0, 0.0 and 0.0 B/frame in 3 runs (2026-11-24, D132, #557; the same 8 B ceiling as the other isolated effects): the HUD's {@code FlightFx}, a pickup's pop and flight started every 6 frames (faster than any coin row; six to eight flights live at once), their trails and landing twinkles, update and render every frame. */
    static final double PICKUP_FLIGHT_CEILING = 8;
    /** Measured 0.2, 0.2 and 0.0 B/frame in 3 runs (2026-12-25, D318; the same 8 B ceiling as the other isolated effects): the tale at the fairy's line, her light and her cut-out, update and render every frame through the real view. */
    static final double DIALOGUE_FLIGHT_CEILING = 8;

    @Test void pickupFlights() {
        FlightFx fx = new FlightFx(1);
        TextureRegion sprite = new TextureRegion();
        int[] peak = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % 6 == 0) {
                fx.start(sprite, 300, 200, 300, 194, 0, 16, 20, 0, .12f, FlightFx.EASE_OUT, 1f, 1, .957f, .667f, false, false);
                fx.start(sprite, 300, 194, 26, 26, 24, 20, 10, .12f, .40f, FlightFx.EASE_IN, .65f, 1, .957f, .667f, true, true);
            }
            fx.update(STEP);
            fx.render(batch);
            peak[0] = Math.max(peak[0], fx.count());
        });
        assertTrue(peak[0] >= 6, "the scenario must keep several flights live: " + peak[0]);
        assertWithinBudget("pickup flights", PICKUP_FLIGHT_CEILING, bytes);
    }

    @Test void dialogueFlightsAndTheFairy() {
        harness.font = new MetricsFont(FontSizes.DIALOGUE);
        Level level = harness.roomOf("forest-1", 3);
        ArtifactInventory inventory = new ArtifactInventory();
        Overlay overlay = new Overlay(harness.assets(), 640, 360, null);
        HealerDialogueView view = new HealerDialogueView(harness.assets());
        HealerDialogue tale = HealerDialogue.taleFairy(true);
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            tale.update(STEP);
            view.update(STEP, tale);
            overlay.beginFrame();
            view.render(batch, overlay, tale, Language.ENGLISH, level, inventory);
            overlay.flushText(batch);
        });
        assertTrue(view.fairyShown(), "the fairy must be on screen");
        assertWithinBudget("dialogue fairy", DIALOGUE_FLIGHT_CEILING, bytes);
    }

    /** The paid screen's hand-over through a real paid {@code HealerDialogue}: its four carried cut-outs (D318), the arrival glint and the elixir's light; a new paid dialogue every {@value #PAID_CYCLE_FRAMES} frames, so the event (a new dialogue and its text blocks) is in the number. */
    @Test void paidScreenHandOver() {
        harness.font = new MetricsFont(FontSizes.DIALOGUE);
        Level level = harness.roomOf("forest-1", 3);
        ArtifactInventory inventory = new ArtifactInventory();
        Overlay overlay = new Overlay(harness.assets(), 640, 360, null);
        HealerDialogueView view = new HealerDialogueView(harness.assets());
        HealerDialogue[] paid = {null};
        int[] peak = new int[1], done = new int[1], melted = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % PAID_CYCLE_FRAMES == 0) paid[0] = new HealerDialogue(false, false, false, false, true, false, true);
            paid[0].update(STEP);
            view.update(STEP, paid[0]);
            overlay.beginFrame();
            view.render(batch, overlay, paid[0], Language.ENGLISH, level, inventory);
            overlay.flushText(batch);
            int moving = 0, finished = 0;
            for (int move = 0; move < view.moves().count(); move++) {
                if (view.moves().moving(move)) moving++;
                if (view.moves().progress(move) == 1f) finished++;
            }
            peak[0] = Math.max(peak[0], moving);
            done[0] = Math.max(done[0], finished);
            melted[0] = Math.max(melted[0], view.meltSparks());
        });
        assertEquals(1, peak[0], "the scenario must see the cut-outs moved, one at a time");
        assertEquals(4, done[0], "and all four put down");
        assertEquals(com.jlogicsoftware.kimeria.effects.MeltFx.CAPACITY, melted[0], "and the three melt");
        assertWithinBudget("paid screen hand-over, a new dialogue every " + PAID_CYCLE_FRAMES + " frames", PAID_HANDOVER_CEILING, bytes);
    }
    static final int PAID_CYCLE_FRAMES = 300;
    /** Measured 2.6, 2.6 and 2.6 B/frame in 3 runs (2026-12-25, D318, with the melting sparks of {@code MeltFx}), the new dialogue and its text blocks every 300 frames included; the same 8 B ceiling. */
    static final double PAID_HANDOVER_CEILING = 8;

    /** The portal on the exit of forest-1's bramble room (#552): its streams spawn, update and draw every frame, placed on the map's own exit by the real {@code Level}; the isolated number, as for the other effects (the whole room, portal included, is {@link #FOREST_1_BRAMBLE_CEILING}'s scenario). */
    @Test void portalThroughTheRealLevel() {
        Level level = harness.roomOf("forest-1", PORTAL_ROOM);
        int[] peak = new int[2];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            level.portal().update(STEP);
            level.portal().render(batch);
            peak[0] = Math.max(peak[0], level.portal().motes().count());
            peak[1] = Math.max(peak[1], level.portal().light().count());
        });
        assertTrue(level.portal().placed() && peak[0] > 0 && peak[1] > 0, "the portal must be live in this scenario");
        assertWithinBudget("forest-1 bramble room with its portal", PORTAL_CEILING, bytes);
    }

    /**
     * The lever-gated portal (#852, D206) through the real {@code Level}: placed dormant on the forest-gate room's own exit, drawn and updated every frame (it does and
     * shows nothing while dormant), opened {@value #GATE_OPEN_FRAME} frames in, grown from a point to full size in a second, and placed dormant again every
     * {@value #GATE_CYCLE_FRAMES} frames so the measured window holds the whole cycle many times: the grow rescales the live orbits in place.
     */
    @Test void gatedPortalGrowsThroughTheRealLevel() {
        Level level = harness.room("forest-2", "forest-gate");
        PortalFx portal = level.portal();
        Rectangle exit = level.roomLayout.rooms.get(level.currentRoomNumber() - 1).exit();
        boolean[] seen = new boolean[3];
        int[] peak = new int[2];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int phase = i % GATE_CYCLE_FRAMES;
            if (phase == 0) portal.placeDormant(exit.x, exit.y, exit.width, exit.height);
            if (phase == GATE_OPEN_FRAME) portal.open();
            portal.update(STEP);
            portal.render(batch);
            seen[0] |= portal.dormant(); seen[1] |= portal.growing(); seen[2] |= portal.grown();
            peak[0] = Math.max(peak[0], portal.motes().count());
            peak[1] = Math.max(peak[1], portal.light().count());
        });
        assertTrue(seen[0] && seen[1] && seen[2], "the cycle must show the dormant, growing and grown portal");
        assertTrue(peak[0] > 0 && peak[1] > 0);
        System.out.println("GATE PORTAL peak motes " + peak[0] + " light " + peak[1]);
        assertWithinBudget("forest-gate portal, dormant, growing and grown", GATE_PORTAL_CEILING, bytes);
    }

    /** The forest-gate room (#852, D206) at rest, the exit dormant: the whole-room convention of the other forest-2 rooms. */
    @Test void forest2GateRoom() { assertWithinBudget("forest-2 gate room", FOREST_2_GATE_CEILING, roomBytes(harness.room("forest-2", "forest-gate"))); }

    /** The side-room portal (D205, #854, #871): its red motes, light, halo and halo sparks spawn, update and draw every frame, placed on the fixture map's own decoy by the real {@code Level}; the real exit's portal beside it is violet. */
    @Test void sideRoomPortalThroughTheRealLevel() {
        Level level = harness.roomOf("decoy-test", 0);
        Rectangle view = new Rectangle(level.ground.bounds());
        int[] peak = new int[4];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            level.updateRoomChange(STEP); level.render(batch, view);
            peak[0] = Math.max(peak[0], level.decoyPortal().motes().count());
            peak[1] = Math.max(peak[1], level.decoyPortal().light().count());
            peak[2] = Math.max(peak[2], level.decoyPortal().halo().count());
            peak[3] = Math.max(peak[3], level.decoyPortal().sparks().count());
        });
        assertTrue(level.decoyPortal().decoy() && peak[0] > 0 && peak[1] > 0 && peak[2] > 0 && peak[3] > 0, "the red portal and its halo must be live in this scenario");
        assertFalse(level.portal().decoy(), "and the real exit is not red");
        assertWithinBudget("decoy fixture room with its red portal", DECOY_PORTAL_CEILING, bytes);
    }

    /**
     * The side room's way back (#872) through the real {@code Level.update} and {@code render}: the hero has died {@link com.jlogicsoftware.kimeria.world.SideRoomReturn#DEATHS} times in the
     * side room, the violet return portal has grown (the due check and the grow clock of {@code updateWorld}, its motes and light, and the door test with its
     * {@code atReturnPortal}), and the hero is on it and off it in turn. A whole level update allocates its harness cost by itself (the same side room with no
     * deaths measured 416 B/frame), so the portal's own cost is the median paired difference against that quiet side room, as the fireball's is.
     */
    @Test void sideRoomReturnPortalThroughTheRealLevel() {
        Level open = sideRoom(SideRoomReturn.DEATHS), quiet = sideRoom(0);
        for (int i = 0; i < 90; i++) { open.update(STEP); quiet.update(STEP); } // the open one opens and grows for a second
        assertTrue(open.returnPortalLive() && !quiet.returnPortal().placed(), "the way back must be open in one scene and absent in the other");
        Rectangle view = new Rectangle(open.ground.bounds());
        Rectangle back = open.roomLayout.decoyTo(open.roomLayout.linearCount).back();
        int[] peak = new int[2];
        boolean[] seen = new boolean[1];
        double extra = AllocationProbe.medianPairedDifference(RETURN_PORTAL_PAIRS, RETURN_PORTAL_WINDOW_FRAMES, () -> { },
            i -> {
                if (i % 2 == 0) open.player.position.set(back.x + back.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, back.y + back.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
                else open.player.position.set(200, 272);
                open.update(STEP); open.render(batch, view);
                seen[0] |= open.atRoomExit();
                peak[0] = Math.max(peak[0], open.returnPortal().motes().count());
                peak[1] = Math.max(peak[1], open.returnPortal().light().count());
            }, () -> { },
            i -> {
                quiet.player.position.set(i % 2 == 0 ? 40 : 200, 272);
                quiet.update(STEP); quiet.render(batch, view);
                quiet.atRoomExit();
            });
        System.out.printf("ALLOCATION side room return portal: median open minus quiet %.1f B/frame over %d pairs%n", extra, RETURN_PORTAL_PAIRS);
        assertTrue(seen[0] && peak[0] > 0 && peak[1] > 0, "the return portal must be live and met in this scenario");
        assertWithinBudget("decoy fixture side room with its return portal (open minus quiet)", RETURN_PORTAL_CEILING, extra);
    }

    /** The decoy fixture's side room, entered through its decoy, after {@code deaths} deaths in it. */
    private Level sideRoom(int deaths) {
        Level level = harness.roomOf("decoy-test", 0);
        Rectangle decoy = level.roomLayout.decoyIn(0).rect();
        level.player.position.set(decoy.x + decoy.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, decoy.y + decoy.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        level.beginLeaving();
        level.enterNextRoom(new Player(harness.assets(), harness.game(), 0, 0));
        for (int i = 0; i < deaths; i++) { level.playerDied(); level.resetCurrentRoom(new Player(harness.assets(), harness.game(), 0, 0)); }
        return level;
    }

    /**
     * A den's pit (#995) through the real {@code Level}: the fall test {@code Level.update} and {@code Player} run every frame ({@code fallsIntoDen}, over the pit, beside it and
     * below the room's edge, with the door test beside it) and the pit's picture drawn with the room, on the {@code den-test} fixture. The drop itself builds a room and allocates
     * as every room change does; it is not per frame. Measured 0.1 B/frame for the test and 0.0 for the render (2026-12-18, ThreadMXBean).
     */
    @Test void denPitFallTestAndPictureThroughTheRealLevel() {
        Level level = harness.roomOf("den-test", 0);
        Rectangle view = new Rectangle(level.ground.bounds()), pit = level.roomLayout.decoyIn(0).rect(), body = new Rectangle();
        boolean[] seen = new boolean[2];
        double test = AllocationProbe.bytesPerFrame(i -> {
            float x = i % 3 == 0 ? pit.x + pit.width / 2 : i % 3 == 1 ? pit.x - 60 : pit.x + pit.width / 2 + 3;
            level.player.position.set(x - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, i % 2 == 0 ? 330 : 250);
            level.player.hitboxBoundsInto(body);
            seen[0] |= level.fallsIntoDen(body); seen[1] |= !level.fallsIntoDen(body);
            level.denDropDue(); level.atDoor();
        });
        assertTrue(seen[0] && seen[1], "the hero must be met in the pit and out of it in this scenario");
        assertWithinBudget("the den pit's fall test", DEN_PIT_CEILING, test);
        assertTrue(level.denPitPlaced(), "the pit's picture is placed");
        level.player.position.set(64, 256);
        assertWithinBudget("the den pit's picture with its room", DEN_PIT_RENDER_CEILING, AllocationProbe.bytesPerFrame(i -> level.render(batch, view)));
    }

    /** The den pit's fall test (#995): no iterator, no new object (the same 8 B ceiling as the door test). */
    static final double DEN_PIT_CEILING = 8;
    /** The den room drawn with the pit's picture (#995): the room's own render cost, measured as in the other whole-room scenes. */
    static final double DEN_PIT_RENDER_CEILING = 8;

    /** The door test the game runs every frame of play ({@code KimeriaGame.updatePlay}: {@code Level.atDoor}, so {@code atRoomExit}, {@code atDecoy} and {@code RoomLayout.decoyIn}), with the hero off the doors, on the exit and on the decoy in turn. */
    @Test void theDoorTestThroughTheRealLevel() {
        Level level = harness.roomOf("decoy-test", 0);
        Rectangle decoy = level.roomLayout.decoyIn(0).rect(), exit = level.roomLayout.rooms.get(0).exit();
        boolean[] seen = new boolean[2];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            Rectangle at = i % 3 == 0 ? decoy : i % 3 == 1 ? exit : null;
            if (at != null) level.player.position.set(at.x + at.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, at.y + at.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
            else level.player.position.set(64, 272);
            seen[0] |= level.atDecoy(); seen[1] |= level.atRoomExit();
            level.atDoor();
        });
        assertTrue(seen[0] && seen[1], "both doors must be met in this scenario");
        assertWithinBudget("the door test with a decoy", DOOR_TEST_CEILING, bytes);
    }

    /** The side trip (D205, #854) through the real {@code Level}: every 60 frames the hero leaves through the decoy (the red ripple and its sound call), 30 frames later the red entry ripple plays; the red portal and the room are drawn each frame. */
    @Test void sideTripEffectsThroughTheRealLevel() {
        Level level = harness.roomOf("decoy-test", 0);
        Rectangle view = new Rectangle(level.ground.bounds());
        Rectangle decoy = level.roomLayout.decoyIn(0).rect();
        level.player.position.set(decoy.x + decoy.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, decoy.y + decoy.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        int[] peak = new int[2];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % BURST_CYCLE_FRAMES == 0) { level.cancelLeaving(); level.beginLeaving(); }
            if (i % BURST_CYCLE_FRAMES == BURST_CYCLE_FRAMES / 2) level.roomRipple().enter(100, 200, true);
            level.updateRoomChange(STEP); level.render(batch, view);
            peak[0] = Math.max(peak[0], level.roomRipple().ringCount());
            peak[1] = Math.max(peak[1], level.roomRipple().motes().count());
        });
        assertTrue(level.decoyLeaving() && level.roomRipple().red(), "the red leave must be the one measured");
        assertTrue(peak[0] > 0 && peak[1] > 0, "the ripple must act in this scenario");
        assertWithinBudget("side trip ripple and red portal", SIDE_TRIP_CEILING, bytes);
    }

    /** The den of the first decoy room (#855), entered through its decoy. */
    private Level copseDen() {
        Level level = harness.room("forest-3", "forest-copse");
        Rectangle decoy = level.roomLayout.decoyNamed("forest-copse-den").rect();
        level.player.position.set(decoy.x + decoy.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, decoy.y + decoy.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        level.beginLeaving();
        level.enterNextRoom(new Player(harness.assets(), harness.game(), 0, 0));
        assertEquals("forest-copse-den", level.currentRoomName());
        return level;
    }

    private static final int COPSE_DEN_LEG_FRAMES = 300, COPSE_DEN_CYCLE_FRAMES = 2 * COPSE_DEN_LEG_FRAMES, COPSE_DEN_PAIRS = 15;

    /** The hero walks the den right and left; the harness's HashSet allocates per change: the key flips every leg. */
    private void walkCopseDen(int i) {
        if (i % COPSE_DEN_LEG_FRAMES != 0) return;
        harness.held.clear();
        harness.held.add((i / COPSE_DEN_LEG_FRAMES) % 2 == 0 ? com.badlogic.gdx.Input.Keys.D : com.badlogic.gdx.Input.Keys.A);
    }

    private static int enemiesAlive(Level level) {
        int alive = 0;
        for (int i = 0; i < level.objects.size(); i++)
            if (level.objects.get(i) instanceof com.jlogicsoftware.kimeria.entity.enemy.Enemy<?> e && !e.isDefeated()) alive++;
        return alive;
    }

    /**
     * #855: the den of the first decoy room with its whole crowd alive: the invulnerable hero walks it right and left ({@value #COPSE_DEN_LEG_FRAMES}
     * frames each way) so every monster notices, winds up and strikes. The total of one such run keeps the loose {@link #COPSE_DEN_CEILING}. The crowd's
     * own cost is the difference with the same den without its enemies, held to the 8 B of every other monster ({@link #COPSE_DEN_CROWD_CEILING}): the
     * median of paired windows of one walk there and back, each starting from a reset room, both dens run by one frame code (D210).
     */
    @Test void copseDenWithItsWholeCrowdThroughTheRealLevel() {
        Level whole = copseDen();
        harness.invulnerable = true;
        Rectangle wholeView = new Rectangle(whole.ground.bounds());
        int atStart = enemiesAlive(whole);
        double total = AllocationProbe.bytesPerFrame(i -> {
            walkCopseDen(i);
            whole.update(STEP); whole.render(batch, wholeView);
        });
        assertTrue(atStart >= 8, "the whole crowd is alive: " + atStart);
        assertWithinBudget("first decoy's den with its whole crowd", COPSE_DEN_CEILING, total);

        Level[] dens = {copseDen(), copseDen()};   // 0: the whole crowd; 1: the comparison, without its enemies
        Rectangle[] views = new Rectangle[2];
        Runnable[] resets = new Runnable[2];
        for (int d = 0; d < 2; d++) {
            Level level = dens[d];
            boolean crowd = d == 0;
            views[d] = new Rectangle(level.ground.bounds());
            resets[d] = () -> {
                level.resetCurrentRoom(new Player(harness.assets(), harness.game(), 0, 0));
                if (!crowd) level.objects.removeIf(o -> o instanceof com.jlogicsoftware.kimeria.entity.enemy.Enemy<?>);
            };
            resets[d].run();
        }
        int[] den = new int[1];
        int[] leastAlive = {Integer.MAX_VALUE, Integer.MAX_VALUE};   // at a cycle's start, per den
        AllocationProbe.Frame frame = i -> {
            Level level = dens[den[0]];
            if (i % COPSE_DEN_CYCLE_FRAMES == 0) { resets[den[0]].run(); leastAlive[den[0]] = Math.min(leastAlive[den[0]], enemiesAlive(level)); }
            walkCopseDen(i);
            level.update(STEP); level.render(batch, views[den[0]]);
        };
        double crowd = AllocationProbe.medianPairedDifference(COPSE_DEN_PAIRS, COPSE_DEN_CYCLE_FRAMES, () -> den[0] = 0, frame, () -> den[0] = 1, frame);
        harness.held.clear();
        assertTrue(leastAlive[0] >= 8, "the whole crowd is alive in every measured cycle: " + leastAlive[0]);
        assertEquals(0, leastAlive[1], "no enemy is left in the comparison run");
        System.out.printf(java.util.Locale.ROOT, "COPSE_DEN %.1f B/frame with the crowd, median crowd %.1f B/frame over %d pairs%n", total, crowd, COPSE_DEN_PAIRS);
        assertWithinBudget("first decoy's den, the crowd's own cost", COPSE_DEN_CROWD_CEILING, crowd);
    }

    /** The room change (#553) through the real {@code Level}: every 60 frames the hero leaves, 30 frames later the next room's ripple plays (the room switch itself is a load-time event, not measured); the portal and the whole room are drawn each frame. The two {@code RippleEffect}s a change creates are an event cost and are counted. */
    @Test void roomChangeThroughTheRealLevel() {
        Level level = harness.roomOf("forest-1", PORTAL_ROOM);
        Rectangle view = new Rectangle(level.ground.bounds());
        int[] peak = new int[2];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % BURST_CYCLE_FRAMES == 0) level.beginLeaving();
            if (i % BURST_CYCLE_FRAMES == BURST_CYCLE_FRAMES / 2) level.roomRipple().enter(100, 200);
            level.updateRoomChange(STEP); level.render(batch, view);
            peak[0] = Math.max(peak[0], level.roomRipple().ringCount());
            peak[1] = Math.max(peak[1], level.roomRipple().motes().count());
        });
        assertTrue(peak[0] > 0 && peak[1] > 0, "the ripple must act in this scenario");
        assertWithinBudget("room change ripple and portal", ROOM_CHANGE_CEILING, bytes);
    }

    /** Repeats the real walk into the portal through disappearance, rewinding before the one-off dialogue load. */
    @Test void bossVictoryWalkAndLeave() throws Exception {
        Level level = bossRoom();
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);
        Boss boss = level.boss();
        var energy = Boss.class.getDeclaredField("energy");
        energy.setAccessible(true);
        energy.setInt(boss, 2);
        boss.hitByFireball();
        assertTrue(boss.isDefeated());
        for (int i = 0; i < 50; i++) level.update(STEP);
        assertTrue(boss.deathFinished());
        Gdx.input = new MockInput(); // The harness proxy allocates an argument array on each pause poll.
        for (int i = 0; i < 600 && !level.tabletPieceTaken(); i++) level.update(STEP); // the piece of the tablet comes first (#994): its scene is measured below
        for (int i = 0; i < Math.round(Level.PIECE_RIPPLE_SECONDS / STEP) + 2; i++) level.update(STEP);
        assertTrue(level.tabletPieceTaken());

        Rectangle view = new Rectangle(level.ground.bounds());
        Rectangle body = level.player.hitboxBounds();
        float start = level.player.position.x + level.portal().centreX() - (body.x + body.width / 2f) - 4;
        boolean[] observed = new boolean[2];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % 10 == 0) {
                level.cancelLeaving();
                level.player.position.x = start;
            }
            level.update(STEP);
            level.render(batch, view);
            observed[0] |= level.roomRipple().distortion() != null;
            observed[1] |= level.heroLeft();
        });
        assertTrue(observed[0] && observed[1], "the measured path starts the ripple and hides the hero");
        assertFalse(level.victoryExitComplete());
        assertWithinBudget("boss victory walk and leave", ROOM_CHANGE_CEILING, bytes);
    }

    /**
     * The victory scene's piece of the tablet (#994, D308): it fades in where the guardian stood, the hero walks to it, takes it (the
     * {@code RippleEffect} wave, its sound) and holds. The scene repeats every {@link #PIECE_SCENE_FRAMES} frames, its state set back by
     * reflection and the portal's leave cut short; the {@code TabletPiece} made each time is an event cost and is counted. Measured on 2026-12-22 with the stop and the 2.7 s wave (#1167), a 270-frame cycle: 0.7 to 1.8 B/frame in 3 runs (the walk and leave after it, 0.0 to 1.1), ceiling {@link #ROOM_CHANGE_CEILING}.
     */
    @Test void bossVictoryTabletPieceScene() throws Exception {
        Level level = bossRoom();
        for (int i = 0; i < BEETLE_SETTLE_FRAMES; i++) level.update(STEP);
        Boss boss = level.boss();
        var energy = Boss.class.getDeclaredField("energy");
        energy.setAccessible(true);
        energy.setInt(boss, 2);
        boss.hitByFireball();
        for (int i = 0; i < 50; i++) level.update(STEP);
        assertNotNull(level.tabletPiece(), "the piece lies where the guardian stood");
        Gdx.input = new MockInput(); // The harness proxy allocates an argument array on each pause poll.
        var piece = Level.class.getDeclaredField("piece"); piece.setAccessible(true);
        var taken = Level.class.getDeclaredField("pieceTaken"); taken.setAccessible(true);
        var rippling = Level.class.getDeclaredField("pieceRippling"); rippling.setAccessible(true);
        float pieceX = level.tabletPiece().centerX();
        Rectangle view = new Rectangle(level.ground.bounds());
        boolean[] observed = new boolean[2];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % PIECE_SCENE_FRAMES == 0) {
                try {
                    level.objects.remove(level.tabletPiece());
                    piece.set(level, null); taken.setBoolean(level, false); rippling.setBoolean(level, false);
                } catch (IllegalAccessException e) { throw new AssertionError(e); }
                level.cancelLeaving();
                Rectangle hero = level.player.hitboxBounds();
                level.player.position.x += pieceX - PIECE_SCENE_RUN_UP - (hero.x + hero.width / 2f);
            }
            if (i % 10 == 0) level.cancelLeaving(); // the walk to the portal after the scene is not measured here
            level.update(STEP);
            level.render(batch, view);
            observed[0] |= level.activeRipple() != null;
            observed[1] |= level.tabletPieceTaken();
        });
        assertTrue(observed[0] && observed[1], "the measured path takes the piece and plays its wave");
        assertWithinBudget("boss victory tablet piece scene", ROOM_CHANGE_CEILING, bytes);
    }

    /** The leaves of a Forest room (#473) through the real {@code Level}: the room's ten leaves come from its map, so the scenario is the game's own. */
    @Test void fallingLeavesThroughTheRealLevel() {
        Level whole = harness.roomOf("forest-1", LEAF_ROOM);
        Rectangle view = new Rectangle(whole.ground.bounds());
        int[] alive = new int[1];
        double room = AllocationProbe.bytesPerFrame(i -> {
            whole.update(STEP); whole.render(batch, view);
            alive[0] = Math.max(alive[0], whole.leafFx().particles().count());
        });
        assertTrue(alive[0] > 0, "the whole-level scenario must have leaves");
        assertWithinBudget("forest-1 deadfall room with leaves, whole level", FOREST_1_DEADFALL_CEILING, room);
        Level level = harness.roomOf("forest-1", LEAF_ROOM);
        int[] peak = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            level.leafFx().update(STEP); level.leafFx().render(batch);
            peak[0] = Math.max(peak[0], level.leafFx().particles().count());
        });
        assertTrue(peak[0] > 0, "the room must have leaves in this scenario");
        assertWithinBudget("falling leaves", FALLING_LEAVES_CEILING, bytes);
    }

    /** The Swamp's drizzle (#781) through the real {@code Level}: its drops fall on the room's own ground, water and hero, land, and are drawn, every frame. */
    @Test void drizzleOverARoomOfTheSwamp() {
        Level level = harness.roomOf("swamp-1", 0);
        assertTrue(level.rain().count() > 0, "it rains in the Swamp");
        double bytes = AllocationProbe.bytesPerFrame(i -> { level.updateRain(STEP); level.rain().render(batch); level.rain().renderFront(batch); });
        assertWithinBudget("drizzle", FALLING_LEAVES_CEILING, bytes);
    }

    /** A bush brushed by a walking hero every {@link #BURST_CYCLE_FRAMES} frames (its animation lasts 0.75 s): {@code notice}, {@code update} and {@code render} through the batch. */
    @Test void decorBrushThroughTheRealLevel() {
        Level level = harness.roomOf("forest-0", 0);
        com.jlogicsoftware.kimeria.entity.objects.Decor bush = level.decor.get(0);
        Rectangle hero = new Rectangle(bush.getX(), bush.getY(), HeroBody.W, HeroBody.H);
        boolean[] played = new boolean[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % BURST_CYCLE_FRAMES == 0) bush.notice(hero, 100);
            bush.update(STEP);
            bush.render(batch);
            played[0] |= bush.playing();
        });
        assertTrue(played[0], "the brush must actually play in this scenario");
        assertWithinBudget("decor brush", DECOR_BRUSH_CEILING, bytes);
    }

    /** The flower decoy (#833) of forest-0's platform room, brushed by a walking hero every {@link #BURST_CYCLE_FRAMES} frames: {@code notice}, {@code update} and {@code render} through the batch. */
    @Test void decorFlowersBrushThroughTheRealLevel() {
        Level level = harness.roomOf("forest-0", 3);
        com.jlogicsoftware.kimeria.entity.objects.Decor flowers = level.decor.stream().filter(d -> "flowers".equals(d.kind())).findFirst().orElseThrow();
        Rectangle hero = new Rectangle(flowers.getX(), flowers.getY(), HeroBody.W, HeroBody.H);
        boolean[] played = new boolean[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % BURST_CYCLE_FRAMES == 0) flowers.notice(hero, 100);
            flowers.update(STEP);
            flowers.render(batch);
            played[0] |= flowers.playing();
        });
        assertTrue(played[0], "the brush must actually play in this scenario");
        assertWithinBudget("decor flowers brush", DECOR_BRUSH_CEILING, bytes);
    }

    /** The beaver's lodge (D355): the hero on the dry nest, the plug bursting, the water climbing to its last mark with bubbles, drowning banks and planks and lifting both swarms, all drawn. */
    @Test void risingWaterThroughTheRealLevel() {
        Level level = sideRoom("swamp-1", "swamp-fern-lodge");
        level.player.position.set(885 - HeroBody.LEFT, 112 - HeroBody.FEET);
        com.jlogicsoftware.kimeria.entity.objects.RisingWater water = null;
        for (var o : level.objects) if (o instanceof com.jlogicsoftware.kimeria.entity.objects.RisingWater w) water = w;
        var flood = water;
        var drops = level.fx.environment;
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            flood.update(STEP);
            flood.surface().update(STEP);
            drops.update(STEP);
            flood.render(batch);
            drops.render(batch);
            flood.surface().render(batch);
        });
        assertEquals(com.jlogicsoftware.kimeria.entity.objects.RisingWater.State.FULL, water.state(), "it must climb all the way in this scenario");
        assertWithinBudget("rising water", DECOR_BRUSH_CEILING, bytes);
    }

    /** The Swamp's living decor (D344), one of each kind in the trial's hummock room: the plants brushed and the hummock loaded or left every {@link #BURST_CYCLE_FRAMES} frames, the wave, the down and the drawing with them. */
    @Test void swampDecorThroughTheRealLevel() {
        Level level = harness.roomOf("swamp-trial", 3);
        var post = level.ground.fallingPlatforms.stream().filter(com.jlogicsoftware.kimeria.entity.objects.Hummock.class::isInstance).findFirst().orElseThrow();
        String[] kinds = {"ledum", "cattail", "cotton-grass", "lily-pad", "lily-pad-small", "duckweed"};
        for (String kind : kinds) level.decor.add(new com.jlogicsoftware.kimeria.entity.objects.Decor(harness.assets(), kind, post.position.x - 24, 300, 20, 20, false));
        Rectangle hero = new Rectangle(post.position.x - 20, 290, HeroBody.W, HeroBody.H);
        var stir = new com.jlogicsoftware.kimeria.world.WaterStirProbe(level);
        int plants = level.decor.size() - kinds.length;
        boolean[] rocked = new boolean[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i / BURST_CYCLE_FRAMES % 2 == 0) post.collideWithActor();
            post.update(STEP);
            stir.update(STEP);
            for (int d = plants; d < level.decor.size(); d++) {
                var decor = level.decor.get(d);
                if (i % BURST_CYCLE_FRAMES == 0) decor.notice(hero, 100);
                decor.update(STEP);
                float way = decor.takeDown();
                if (way != 0) stir.down(decor.centerX(), decor.getY(), way);
                decor.render(batch);
                rocked[0] |= decor.floats() && decor.playing();
            }
            stir.effects(batch, STEP);
        });
        assertTrue(rocked[0], "the leaves must actually rock in this scenario");
        assertWithinBudget("the Swamp's living decor", DECOR_BRUSH_CEILING, bytes);
    }

    /** One flower of each of the four kinds (#840) from the rooms of forest-0 and forest-1, brushed together every {@link #BURST_CYCLE_FRAMES} frames: {@code notice}, {@code update} and {@code render} through the batch. */
    @Test void everyFlowerKindBrushesThroughTheRealLevel() {
        java.util.Map<String, com.jlogicsoftware.kimeria.entity.objects.Decor> byKind = new java.util.TreeMap<>();
        for (String map : new String[] {"forest-0", "forest-1"}) {
            for (int room = 0; ; room++) {
                Level level = harness.roomOf(map, room);
                for (var d : level.decor) if (d.kind().startsWith("flower")) byKind.putIfAbsent(d.kind(), d);
                if (!level.hasNextRoom()) break;
            }
        }
        assertEquals(java.util.Set.of("flowers", "flower-one", "flower-tall", "flower-two"), byKind.keySet());
        var all = byKind.values().toArray(new com.jlogicsoftware.kimeria.entity.objects.Decor[0]);
        Rectangle[] heroes = new Rectangle[all.length];
        for (int k = 0; k < all.length; k++) heroes[k] = new Rectangle(all[k].getX(), all[k].getY(), HeroBody.W, HeroBody.H);
        boolean[] played = new boolean[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            for (int k = 0; k < all.length; k++) {
                if (i % BURST_CYCLE_FRAMES == 0) all[k].notice(heroes[k], 100);
                all[k].update(STEP);
                all[k].render(batch);
                played[0] |= all[k].playing();
            }
        });
        assertTrue(played[0], "the brush must actually play in this scenario");
        assertWithinBudget("decor flower kinds brush (all four per frame)", DECOR_BRUSH_CEILING, bytes);
    }

    /** The three vines of forest-0's stone room shaken by a stone every {@link #BURST_CYCLE_FRAMES} frames (a swing lasts 1.6 s, so one is always running): {@code shake}, {@code update} and {@code render} through the batch. */
    @Test void hangingVinesSwayingThroughTheRealLevel() {
        Level level = harness.roomOf("forest-0", 3);
        var vines = level.vines;
        assertEquals(3, vines.size());
        boolean[] swayed = new boolean[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % BURST_CYCLE_FRAMES == 0) for (int v = 0; v < vines.size(); v++) vines.get(v).shake(PLATFORM_ROOM_X + 344, 1f);
            for (int v = 0; v < vines.size(); v++) { vines.get(v).update(STEP); vines.get(v).render(batch); }
            swayed[0] |= vines.get(0).swaying();
        });
        assertTrue(swayed[0], "the vines must actually sway in this scenario");
        assertWithinBudget("hanging vines", HANGING_VINE_CEILING, bytes);
    }

    /** The shared pickup cue (#345): every collectable type, update and render, over many whole bobs and sparkles. */
    @Test void collectablesWithThePickupCue() {
        ItemType[] types = ItemType.values();
        Collectable[] items = new Collectable[types.length];
        for (int n = 0; n < types.length; n++)
            items[n] = new Collectable(harness.assets(), harness.game(), types[n].name(), n * TRAP_TILE * 2, FUNGUS_FLOOR, TRAP_TILE, TRAP_TILE);
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            for (int n = 0; n < items.length; n++) { items[n].update(STEP); items[n].render(batch); }
        });
        assertWithinBudget("collectables with the pickup cue", COLLECTABLE_CUE_CEILING, bytes);
    }

    /** {@code BossHud.render} with an empowered boss; the font's {@code draw} is a no-op so only the HUD's own allocation is counted (a real {@code font.draw} allocates a {@code GlyphLayout}, out of scope here). */
    @Test void bossHud() {
        BitmapFont font = new BitmapFont() {
            @Override public com.badlogic.gdx.graphics.g2d.GlyphLayout draw(com.badlogic.gdx.graphics.g2d.Batch b, CharSequence s, float x, float y) { return null; }
        };
        harness.font = font;
        BossHud hud = new BossHud(harness.assets(), harness.game(), new Matrix4(), 640, 360);
        Level level = bossRoom();
        double bytes = AllocationProbe.bytesPerFrame(i -> hud.render(batch, level.boss(), true));
        font.dispose();
        assertWithinBudget("BossHud.render", BOSS_HUD_CEILING, bytes);
    }

    /**
     * Ten honey fungi, each entered by the hero in turn every {@value #FUNGUS_CYCLE_FRAMES} frames (one swell of 48 frames, a burst of
     * 16 golden spores that live up to 1 s, then spent): idle, trigger, swell, burst, particle update and the particle render through the
     * batch. Every object is built before the measurement: a fungus fires once, so the scene needs one per cycle.
     */
    @Test void honeyFungusBurstsInTurn() {
        HoneyFungus[] fungi = new HoneyFungus[FUNGUS_CYCLES];
        Rectangle hero = new Rectangle(0, FUNGUS_FLOOR - HERO_HEIGHT, HERO_WIDTH, HERO_HEIGHT);
        for (int k = 0; k < fungi.length; k++)
            fungi[k] = new HoneyFungus(harness.assets(), harness.game().trapWarnings(), k * FUNGUS_SPACING, FUNGUS_FLOOR - FUNGUS_HEIGHT,
                FUNGUS_WIDTH, FUNGUS_HEIGHT, FUNGUS_ZONE, FUNGUS_ZONE, () -> hero);
        int[] peak = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = Math.min(i / FUNGUS_CYCLE_FRAMES, fungi.length - 1);
            hero.x = i % FUNGUS_CYCLE_FRAMES < FUNGUS_ENTER_FRAME ? -FUNGUS_SPACING / 2f : k * FUNGUS_SPACING;
            for (HoneyFungus f : fungi) { f.update(STEP); f.render(batch); }
            peak[0] = Math.max(peak[0], fungi[k].spores().count());
        });
        assertTrue(peak[0] >= HoneyFungus.SPORES_PER_BURST, "the spores must actually burst in this scenario: " + peak[0]);
        assertTrue(fungi[0].isSpent() && fungi[FUNGUS_CYCLES - 1].state() != FungusTrap.State.IDLE, "the cycle must run to the end");
        assertWithinBudget("honey fungus bursts", HONEY_FUNGUS_CEILING, bytes);
    }

    /** #364: two brambles grow, hold and retract (rustle frames, cane segments, tip, the mirrored draw) while the hero is tested against them. */
    @Test void brambleCycles() {
        com.jlogicsoftware.kimeria.entity.objects.Bramble left = new com.jlogicsoftware.kimeria.entity.objects.Bramble(harness.assets(),
            0, FUNGUS_FLOOR - BRAMBLE_HEIGHT, BRAMBLE_REACH, BRAMBLE_HEIGHT, harness.game().trapWarnings(), false, 4f, 0f, 1f);
        com.jlogicsoftware.kimeria.entity.objects.Bramble right = new com.jlogicsoftware.kimeria.entity.objects.Bramble(harness.assets(),
            FUNGUS_SPACING, FUNGUS_FLOOR - BRAMBLE_HEIGHT, BRAMBLE_REACH, BRAMBLE_HEIGHT, harness.game().trapWarnings(), true, 4f, 1.3f, 1f);
        Rectangle hero = new Rectangle(BRAMBLE_REACH / 2f, FUNGUS_FLOOR - HERO_HEIGHT, HERO_WIDTH, HERO_HEIGHT);
        int[] hits = new int[1];
        int[] cues = new int[1];
        left.onCues(() -> cues[0]++, () -> cues[0]++);
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            left.update(STEP); right.update(STEP);
            if (left.lethalTo(hero) || right.lethalTo(hero)) hits[0]++;
            left.render(batch); right.render(batch);
        });
        assertTrue(hits[0] > 0 && cues[0] > 0, "the arm must actually grow over the hero in this scenario");
        assertWithinBudget("bramble cycles", BRAMBLE_CEILING, bytes);
    }

    /** Two fungi that never get triggered: only the idle glow (tint set, draw, tint restored) runs every frame. */
    @Test void idleFungusGlow() {
        Rectangle far = new Rectangle(FUNGUS_FAR_X, FUNGUS_FLOOR - HERO_HEIGHT, HERO_WIDTH, HERO_HEIGHT);
        HoneyFungus honey = new HoneyFungus(harness.assets(), harness.game().trapWarnings(), 0, FUNGUS_FLOOR - FUNGUS_HEIGHT,
            FUNGUS_WIDTH, FUNGUS_HEIGHT, FUNGUS_ZONE, FUNGUS_ZONE, () -> far);
        FalseHoneyFungus fake = new FalseHoneyFungus(harness.assets(), harness.game().trapWarnings(), FUNGUS_SPACING, FUNGUS_FLOOR - FUNGUS_HEIGHT,
            FUNGUS_WIDTH, FUNGUS_HEIGHT, FUNGUS_ZONE, FUNGUS_ZONE, () -> far);
        double bytes = AllocationProbe.bytesPerFrame(i -> { honey.update(STEP); fake.update(STEP); honey.render(batch); fake.render(batch); });
        assertEquals(FungusTrap.State.IDLE, honey.state());
        assertWithinBudget("idle fungus glow", HONEY_FUNGUS_CEILING, bytes);
    }

    /** An untouched stump and root (#346): the idle tell loop's {@code update} and frame choice, and {@code render}, each frame. */
    @Test void explosiveIdleTell() {
        Rectangle far = new Rectangle(FUNGUS_FAR_X, FUNGUS_FLOOR - HERO_HEIGHT, HERO_WIDTH, HERO_HEIGHT);
        Runnable none = () -> { };
        ExplosiveTrap stump = new ExplosiveTrap(harness.assets(), harness.game().trapWarnings(), ExplosiveTrap.Kind.STUMP,
            0, FUNGUS_FLOOR - TRAP_TILE, TRAP_TILE, TRAP_TILE, () -> far, none, none);
        ExplosiveTrap root = new ExplosiveTrap(harness.assets(), harness.game().trapWarnings(), ExplosiveTrap.Kind.ROOT,
            FUNGUS_SPACING, FUNGUS_FLOOR - ROOT_HEIGHT, TRAP_TILE, ROOT_HEIGHT, () -> far, none, none);
        double bytes = AllocationProbe.bytesPerFrame(i -> { stump.update(STEP); root.update(STEP); stump.render(batch); root.render(batch); });
        assertEquals(ExplosiveTrap.Phase.IDLE, stump.phase(), "the hero is far: the tell only");
        assertWithinBudget("explosive idle tell", EXPLOSIVE_IDLE_TELL_CEILING, bytes);
    }

    /**
     * Thorn roots (#359) in turn, as {@link #honeyFungusBurstsInTurn}: every {@code FUNGUS_CYCLE_FRAMES} the hero steps beside
     * the next root's column (inside its zone, clear of the 6 px column), so the measured window holds roots at rest (the cue
     * frame), warning with the wobble, rising and up; {@code update} (zone and column tests) and {@code render} of all of them each frame.
     */
    @Test void thornRootsRiseInTurn() {
        ThornTrap[] roots = new ThornTrap[FUNGUS_CYCLES];
        Rectangle hero = new Rectangle(0, FUNGUS_FLOOR - HERO_HEIGHT, HERO_WIDTH, HERO_HEIGHT);
        Runnable none = () -> { };
        for (int k = 0; k < roots.length; k++)
            roots[k] = new ThornTrap(harness.assets(), harness.game().trapWarnings(), ThornTrap.Kind.ROOT, k * FUNGUS_SPACING,
                FUNGUS_FLOOR - ROOT_HEIGHT, TRAP_TILE, ROOT_HEIGHT, FUNGUS_ZONE, FUNGUS_ZONE, () -> hero, none);
        boolean[] seen = new boolean[ThornTrap.Phase.values().length];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = Math.min(i / FUNGUS_CYCLE_FRAMES, roots.length - 1);
            hero.x = i % FUNGUS_CYCLE_FRAMES < FUNGUS_ENTER_FRAME ? k * FUNGUS_SPACING - FUNGUS_SPACING / 2f : k * FUNGUS_SPACING + THORN_BESIDE;
            for (ThornTrap root : roots) { root.update(STEP); root.render(batch); }
            if (i >= AllocationProbe.WARMUP_FRAMES) seen[roots[k].phase().ordinal()] = true;
        });
        for (ThornTrap.Phase phase : ThornTrap.Phase.values())
            assertTrue(seen[phase.ordinal()], "the measured window must hold a root in " + phase);
        assertEquals(ThornTrap.Phase.ARMED, roots[roots.length - 1].phase(), "the last root must rise in the window");
        assertWithinBudget("thorn roots rise in turn", THORN_ROOT_CEILING, bytes);
    }

    /**
     * The thorn root's spring in the real {@code Level} of thorn-test.tmx (#446): {@code TrapCues.thornSprung} (the cue, its
     * {@code playSounds()} test; the harness plays no sound) and {@code EnvironmentFx.thornSpecks} every {@value #BURST_CYCLE_FRAMES} frames,
     * with {@code fx.update} and {@code fx.render} each frame, the specks living at most 0.4 s.
     */
    @Test void thornSpringThroughTheRealLevel() {
        Level level = harness.roomOf("thorn-test", 0);
        ThornTrap root = level.objects.stream().filter(ThornTrap.class::isInstance).map(ThornTrap.class::cast)
            .filter(t -> t.kind() == ThornTrap.Kind.ROOT).findFirst().orElseThrow();
        TrapCues cues = new TrapCues(harness.game(), level.fx, level.vines);
        int[] peak = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % BURST_CYCLE_FRAMES == 0) cues.thornSprung(root);
            level.fx.environment.update(STEP);
            level.fx.environment.render(batch);
            peak[0] = Math.max(peak[0], level.fx.environment.grit().count());
        });
        assertTrue(peak[0] > 0, "the specks must actually fly in this scenario");
        assertWithinBudget("thorn spring", THORN_SPRING_CEILING, bytes);
    }

    /**
     * Rotten logs giving way in turn (#444), one every {@value #BURST_CYCLE_FRAMES} frames: each platform's {@code update} and
     * {@code render}, the drop listener to {@code TrapCues.platformGaveWay} (the cue, its {@code playSounds()} test; the harness
     * plays no sound) and {@code EnvironmentFx.splinters}, with the fx's {@code update} and {@code render}. {@code Level.update}
     * itself is not on the path. Fresh platforms for every window: one unmeasured, so the JIT settles, then the median of
     * {@value #PLATFORM_WINDOWS} measured ones (see the ceiling).
     */
    @Test void fallingPlatformsGiveWayThroughTheRealLevel() { assertPlatformsBreakWithinBudget("falling platforms give way", FallingPlatform.Skin.LOG); }

    /** The same with the Swamp's crust (#1267): {@code TrapCues.crustGaveWay}, its question where the hero stands (the pieces break in pairs, two frames apart) and {@code EnvironmentFx.crumbs}. A break is too rare for one small
     * object in it to pass the ceiling: {@code tools/check_allocations.py} guards these methods by name. */
    @Test void theCrustBreaksThroughTheRealLevel() { assertPlatformsBreakWithinBudget("crust breaks", FallingPlatform.Skin.CRUST); }

    private void assertPlatformsBreakWithinBudget(String what, FallingPlatform.Skin skin) {
        Level level = harness.roomOf("thorn-test", 0);
        int[] peak = new int[1];
        AllocationProbe.bytesPerFrame(breakingFrame(level, platformsAboutToBreak(level, skin), peak));
        double[] bytes = new double[PLATFORM_WINDOWS];
        for (int w = 0; w < bytes.length; w++) {
            level.fx.environment.clear();
            peak[0] = 0;
            FallingPlatform[] platforms = platformsAboutToBreak(level, skin);
            bytes[w] = AllocationProbe.bytesPerFrame(breakingFrame(level, platforms, peak));
            assertTrue(peak[0] > 0, "the splinters or crumbs must actually fly in this scenario");
            assertTrue(platforms[platforms.length - 1].getY() > FUNGUS_FLOOR, "the last platform must give way in the window");
        }
        java.util.Arrays.sort(bytes);
        assertWithinBudget(what, PLATFORM_BREAK_CEILING, bytes[bytes.length / 2]);
    }

    /** {@value #PLATFORM_BREAKS} logs or pieces of crust mid-warning, built before the probe, the k-th to give way in the probe's frame k seconds. */
    private FallingPlatform[] platformsAboutToBreak(Level level, FallingPlatform.Skin skin) {
        TrapCues cues = new TrapCues(harness.game(), level.fx, level.vines);
        FallingPlatform[] platforms = new FallingPlatform[PLATFORM_BREAKS];
        for (int k = 0; k < platforms.length; k++) {
            FallingPlatform platform = new FallingPlatform(harness.assets(), k * FUNGUS_SPACING, FUNGUS_FLOOR, 2 * TRAP_TILE, TRAP_TILE, o -> { },
                harness.game().trapWarnings(), skin);
            platform.onGiveWay(skin == FallingPlatform.Skin.CRUST ? () -> cues.crustGaveWay(platform, level.player) : () -> cues.platformGaveWay(platform));
            platform.restore(new FallingPlatform.Snapshot(k * FUNGUS_SPACING, FUNGUS_FLOOR, true, breakFrame(k, skin) * STEP, 0f, true, 0f, false));
            platforms[k] = platform;
        }
        return platforms;
    }

    /** A second apart; the crust two frames after another, then two seconds on. */
    private static int breakFrame(int k, FallingPlatform.Skin skin) {
        return skin == FallingPlatform.Skin.CRUST ? k / 2 * 2 * BURST_CYCLE_FRAMES + k % 2 * 2 + 1 : k * BURST_CYCLE_FRAMES + 1;
    }

    private AllocationProbe.Frame breakingFrame(Level level, FallingPlatform[] platforms, int[] peak) {
        return i -> {
            level.fx.environment.update(STEP);
            for (int k = 0; k < platforms.length; k++) { platforms[k].update(STEP); platforms[k].render(batch); }
            level.fx.environment.render(batch);
            peak[0] = Math.max(peak[0], level.fx.environment.grit().count());
        };
    }

    /** The falling branch (#361): one at rest with its cracked-joint cue (the hero far), and a row of branches that the hero
     * walks under in turn, one every {@value #BRANCH_CYCLE_FRAMES} frames: rustle, sag, fall and land, {@code update} and
     * {@code render} each frame. The branches are built before the probe; the hero box is moved, never rebuilt. */
    @Test void fallingBranchAtRestAndThroughItsWarning() {
        Rectangle far = new Rectangle(FUNGUS_FAR_X, FUNGUS_FLOOR - HERO_HEIGHT, HERO_WIDTH, HERO_HEIGHT);
        Rectangle hero = new Rectangle(-FUNGUS_FAR_X, FUNGUS_FLOOR - HERO_HEIGHT, HERO_WIDTH, HERO_HEIGHT);
        Runnable none = () -> { };
        FallingBranch resting = branch(-FUNGUS_SPACING, far, none);
        FallingBranch[] branches = new FallingBranch[BRANCH_CYCLES];
        for (int k = 0; k < branches.length; k++) branches[k] = branch(k * FUNGUS_SPACING, hero, none);
        boolean[] warned = new boolean[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = Math.min(i / BRANCH_CYCLE_FRAMES, branches.length - 1);
            hero.x = k * FUNGUS_SPACING + BRANCH_WIDTH / 2;
            resting.update(STEP); resting.render(batch);
            for (int b = 0; b < branches.length; b++) {
                branches[b].update(STEP); branches[b].render(batch);
                warned[0] |= branches[b].frame() == FallingBranch.SAG;
            }
        });
        assertEquals(FallingBranch.State.ARMED, resting.state(), "the far branch must stay at rest");
        assertTrue(warned[0] && branches[branches.length - 1].state() != FallingBranch.State.ARMED, "the warning must actually run");
        assertWithinBudget("falling branch", FALLING_BRANCH_CEILING, bytes);
    }

    private FallingBranch branch(float x, Rectangle hero, Runnable kill) {
        return new FallingBranch(harness.assets(), new Rectangle(x, BRANCH_Y, BRANCH_WIDTH, BRANCH_HEIGHT),
            new Rectangle(x, BRANCH_Y, BRANCH_WIDTH, FUNGUS_FLOOR - BRANCH_Y), FUNGUS_FLOOR, harness.game().trapWarnings(),
            () -> hero, () -> true, kill);
    }

    /** Ten falling platforms at rest (the rotten log, D46): {@code update} and {@code render}, each frame. */
    @Test void fallingPlatformAtRest() {
        FallingPlatform[] platforms = new FallingPlatform[FUNGUS_CYCLES];
        for (int i = 0; i < platforms.length; i++)
            platforms[i] = new FallingPlatform(harness.assets(), i * FUNGUS_SPACING, FUNGUS_FLOOR, 2 * TRAP_TILE, TRAP_TILE, o -> { },
                harness.game().trapWarnings());
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            for (int n = 0; n < platforms.length; n++) { platforms[n].update(STEP); platforms[n].render(batch); }
        });
        assertFalse(platforms[0].isFalling(), "nobody landed");
        assertWithinBudget("falling platform at rest", FALLING_PLATFORM_REST_CEILING, bytes);
    }

    /**
     * An armed falling stone (#360): the loose-overhang lip drawn every frame and the grit trickle (four specks every 1.5 s on the
     * stone's own {@code KimeriaParticleSystem}), spawn, update and render through the batch; measured 0.0 to 0.1 B/frame in 4 runs, over the probe's 300 warm-up and 1,200 measured frames (16 trickles).
     */
    @Test void fallingStoneLooseOverhang() { assertStoneCueWithinBudget(false, "falling stone loose overhang"); }

    /** The stone that strikes ahead (#945): its roots and its shards drawn every frame with the same trickle; measured 0.0 B/frame. */
    @Test void fallingStoneThatStrikesAhead() { assertStoneCueWithinBudget(true, "falling stone that strikes ahead"); }

    /** And the same stone through its warning, its fall and lying spent: the shadow, the broken roots, the drawn top. */
    @Test void fallingStoneThatStrikesAheadThroughItsFall() {
        assertFallsWithinBudget(() -> cueStone(true, HERO_IN), "falling stone that strikes ahead, falling");
    }

    private void assertFallsWithinBudget(java.util.function.Supplier<FallingStone> make, String what) {
        FallingStone[] stones = new FallingStone[AHEAD_STONES];
        for (int i = 0; i < stones.length; i++) stones[i] = make.get();
        int[] spent = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int index = i / AHEAD_FRAMES;
            if (index >= stones.length) return;
            FallingStone stone = stones[index];
            stone.update(STEP);
            stone.render(batch);
            if (i % AHEAD_FRAMES == AHEAD_FRAMES - 1 && stone.isSpent()) spent[0]++;
        });
        assertTrue(spent[0] >= AHEAD_STONES / 2, "the falls must be measured: " + spent[0]);
        assertWithinBudget(what, FALLING_STONE_CUE_CEILING, bytes);
    }

    /** The rotten bough (D348) through its crack, its shed moss, its fall and lying spent. */
    @Test void rottenBoughThroughItsFall() { assertFallsWithinBudget(() -> new FallingStone(harness.assets(), FallingStone.skin("bough"), true,
        new Rectangle(0, 0, 2 * TRAP_TILE, TRAP_TILE), new Rectangle(0, FUNGUS_FLOOR - FUNGUS_ZONE, FUNGUS_ZONE, FUNGUS_ZONE), FUNGUS_FLOOR, 0,
        harness.game().trapWarnings(), () -> HERO_IN, () -> true, () -> { }).fromTrunk(true), "rotten bough, falling"); }

    private static final Rectangle HERO_IN = new Rectangle(0, FUNGUS_FLOOR - HERO_HEIGHT, HERO_WIDTH, HERO_HEIGHT);

    /** Frames one stone is run (its 0.4 s warning and its fall, then spent), and enough stones for the probe's frames. */
    private static final int AHEAD_FRAMES = 100, AHEAD_STONES = 15;

    private FallingStone cueStone(boolean ahead, Rectangle hero) {
        return new FallingStone(harness.assets(), FallingStone.skin(FallingStone.DEFAULT_SKIN), ahead,
            new Rectangle(0, 0, TRAP_TILE, TRAP_TILE), new Rectangle(0, FUNGUS_FLOOR - FUNGUS_ZONE, FUNGUS_ZONE, FUNGUS_ZONE), FUNGUS_FLOOR, 0,
            harness.game().trapWarnings(), () -> hero, () -> true, () -> { });
    }

    private void assertStoneCueWithinBudget(boolean ahead, String what) {
        Rectangle far = new Rectangle(FUNGUS_FAR_X, FUNGUS_FLOOR - HERO_HEIGHT, HERO_WIDTH, HERO_HEIGHT);
        FallingStone stone = cueStone(ahead, far);
        int[] peak = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> { stone.update(STEP); stone.render(batch); peak[0] = Math.max(peak[0], stone.grit().count()); });
        assertEquals(FallingTrap.State.ARMED, stone.state(), "the hero is far: the cue only");
        assertEquals(FallingStone.TRICKLE_SPECKS, peak[0], "the trickle must actually run in this scenario");
        assertWithinBudget(what, FALLING_STONE_CUE_CEILING, bytes);
    }

    /**
     * Hanging hives (#365, D90) through calm (drifting specks), warning (shake, gathering specks), release (the stinger band drawn
     * a row at a time, its {@code lethalTo} against a hero under it every frame) and one knock-down inside the measured window
     * (the scatter burst, the fall, the in-flight band finishing); update and render through the batch.
     */
    @Test void hangingHivesCycleAndOneIsKnockedDown() {
        HangingHive[] hives = new HangingHive[HIVE_COUNT];
        for (int k = 0; k < hives.length; k++)
            hives[k] = new HangingHive(harness.assets(), k * FUNGUS_SPACING, HIVE_TOP, harness.game().trapWarnings(), HangingHive.DEFAULT_PERIOD_SECONDS,
                k * HIVE_PHASE_STEP, HangingHive.DEFAULT_CURTAIN_SECONDS, FUNGUS_FLOOR);
        Rectangle hero = new Rectangle(hives[0].centerX() - HERO_WIDTH / 2f, FUNGUS_FLOOR - HERO_HEIGHT, HERO_WIDTH, HERO_HEIGHT);
        boolean[] lethal = new boolean[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i == HIVE_KNOCK_FRAME) hives[1].knockDown();
            for (int k = 0; k < hives.length; k++) { hives[k].update(STEP); hives[k].render(batch); lethal[0] |= hives[k].lethalTo(hero); }
        });
        assertTrue(lethal[0], "the band must actually reach the hero under it in this scenario");
        assertTrue(hives[1].isKnocked(), "the knock-down must happen inside the scenario");
        assertWithinBudget("hanging hives", HANGING_HIVE_CEILING, bytes);
    }

    /**
     * Ember fissures (#366, D91): four fissures half a second apart cycle through the rest pulse, the warning with rising
     * sparks, the jet drawn a row at a time with its {@code lethalTo} against a hero standing over one crack every frame, the
     * falling sparks and the spent frame; update and render through the batch.
     */
    @Test void emberFissuresCycle() {
        EmberFissure[] fissures = new EmberFissure[FISSURE_COUNT];
        for (int k = 0; k < fissures.length; k++)
            fissures[k] = new EmberFissure(harness.assets(), k * FUNGUS_SPACING, FUNGUS_FLOOR - EmberFissure.FLOOR_OFFSET, harness.game().trapWarnings(),
                EmberFissure.DEFAULT_PERIOD_SECONDS, k * FISSURE_PHASE_STEP, EmberFissure.DEFAULT_JET_SECONDS, EmberFissure.DEFAULT_HEIGHT);
        Rectangle hero = new Rectangle(fissures[0].centerX() - HERO_WIDTH / 2f, FUNGUS_FLOOR - HERO_HEIGHT, HERO_WIDTH, HERO_HEIGHT);
        boolean[] lethal = new boolean[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            for (EmberFissure f : fissures) { f.update(STEP); f.render(batch); lethal[0] |= f.lethalTo(hero); }
        });
        assertTrue(lethal[0], "the jet must actually reach the hero over the crack in this scenario");
        assertWithinBudget("ember fissures", EMBER_FISSURE_CEILING, bytes);
    }

    /**
     * The lance root (#562, D129) and the leg-hold (#561, D128) cycle: four lance roots a half period apart thrust and sink under the
     * hero's crack, and four leg-holds, the hero standing in the first one's zone so it rattles, snaps, shuts and re-arms over and over.
     * The ceiling is the ember fissure's ({@link #EMBER_FISSURE_CEILING}), unchanged; the measurements are in the report of D128 and D129.
     */
    @Test void lanceRootsCycle() {
        LanceRoot[] roots = new LanceRoot[FISSURE_COUNT];
        for (int k = 0; k < roots.length; k++)
            roots[k] = new LanceRoot(harness.assets(), k * FUNGUS_SPACING, FUNGUS_FLOOR - EmberFissure.FLOOR_OFFSET, harness.game().trapWarnings(),
                EmberFissure.DEFAULT_PERIOD_SECONDS, k * FISSURE_PHASE_STEP, EmberFissure.DEFAULT_JET_SECONDS, EmberFissure.DEFAULT_HEIGHT);
        Rectangle hero = new Rectangle(roots[0].centerX() - HERO_WIDTH / 2f, FUNGUS_FLOOR - HERO_HEIGHT, HERO_WIDTH, HERO_HEIGHT);
        boolean[] lethal = new boolean[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            for (LanceRoot f : roots) { f.update(STEP); f.render(batch); lethal[0] |= f.lethalTo(hero); }
        });
        assertTrue(lethal[0], "the lance must actually reach the hero over the burl in this scenario");
        assertWithinBudget("lance roots", EMBER_FISSURE_CEILING, bytes);
    }

    @Test void legHoldsRattleAndSnap() {
        LegHold[] holds = new LegHold[FISSURE_COUNT];
        Rectangle[] hero = {new Rectangle()};
        for (int k = 0; k < holds.length; k++)
            holds[k] = new LegHold(harness.assets(), harness.game().trapWarnings(), k * FUNGUS_SPACING, FUNGUS_FLOOR - LegHold.HEIGHT, LegHold.DEFAULT_ZONE,
                LegHold.DEFAULT_WINDOW_SECONDS, () -> hero[0]);
        hero[0].set(holds[0].getX() + LegHold.OPEN_INSET - HERO_WIDTH - 4f, FUNGUS_FLOOR - HERO_HEIGHT, HERO_WIDTH, HERO_HEIGHT); // in the zone, clear of the teeth
        boolean[] seen = new boolean[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            for (LegHold h : holds) { h.update(STEP); h.render(batch); seen[0] |= h.phase() == LegHold.Phase.SNAP; }
        });
        assertTrue(seen[0], "the leg-hold must actually snap in this scenario");
        assertWithinBudget("leg-holds", EMBER_FISSURE_CEILING, bytes);
    }

    /**
     * Where {@link #emberFissuresCycle}'s bytes come from: the same four fissures against an empty frame (the probe, the lambda
     * and the harness, nothing of the trap), measured in alternating windows so a JIT change lands in one pair only. The median
     * difference is the trap's own cost per frame; with the empty frame alone also printed, the cycle's figure splits into the
     * probe's share and the trap's.
     */
    @Test void emberFissuresCostNothingOverAnEmptyFrame() {
        EmberFissure[] fissures = new EmberFissure[FISSURE_COUNT];
        for (int k = 0; k < fissures.length; k++)
            fissures[k] = new EmberFissure(harness.assets(), k * FUNGUS_SPACING, FUNGUS_FLOOR - EmberFissure.FLOOR_OFFSET, harness.game().trapWarnings(),
                EmberFissure.DEFAULT_PERIOD_SECONDS, k * FISSURE_PHASE_STEP, EmberFissure.DEFAULT_JET_SECONDS, EmberFissure.DEFAULT_HEIGHT);
        Rectangle hero = new Rectangle(fissures[0].centerX() - HERO_WIDTH / 2f, FUNGUS_FLOOR - HERO_HEIGHT, HERO_WIDTH, HERO_HEIGHT);
        boolean[] lethal = new boolean[1];
        double empty = AllocationProbe.bytesPerFrame(i -> lethal[0] |= hero.width < 0);
        double difference = AllocationProbe.medianPairedDifference(FISSURE_PAIRS, FISSURE_WINDOW_FRAMES, () -> { },
            i -> { for (EmberFissure f : fissures) { f.update(STEP); f.render(batch); lethal[0] |= f.lethalTo(hero); } },
            () -> { }, i -> lethal[0] |= hero.width < 0);
        System.out.printf("ALLOCATION ember fissures: empty frame %.1f B/frame; median fissures minus empty %.1f B/frame over %d pairs%n",
            empty, difference, FISSURE_PAIRS);
        assertTrue(lethal[0], "the jet must actually reach the hero over the crack in this scenario");
        assertWithinBudget("ember fissures (minus an empty frame)", EMBER_FISSURE_CEILING, difference);
    }

    /**
     * Ten spore puffballs on their clocks (#558): the swell with its leak, the release (flash, jet, 40 spores, haze), the live cloud kept up
     * and tested against a hero standing in it every frame, the sac and every particle drawn through the batch, then the clearing. Every cycle
     * is 4 s, so the 25 s of warm-up and measure hold several releases of each.
     */
    @Test void puffballsLeakReleaseAndCloud() {
        Puffball[] balls = new Puffball[FUNGUS_CYCLES];
        Rectangle hero = new Rectangle(0, FUNGUS_FLOOR - HERO_HEIGHT, HERO_WIDTH, HERO_HEIGHT);
        for (int k = 0; k < balls.length; k++)
            balls[k] = new Puffball(harness.assets(), k * FUNGUS_SPACING, FUNGUS_FLOOR - FUNGUS_HEIGHT, 16, 16, harness.game().trapWarnings(),
                Puffball.DEFAULT_PERIOD_SECONDS, k * 0.37f, Puffball.DEFAULT_CLOUD_SECONDS);
        boolean[] lethal = new boolean[1];
        int[] peak = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            hero.x = balls[i % balls.length].getX() + 2;
            for (Puffball b : balls) {
                b.update(STEP);
                b.render(batch);
                lethal[0] |= b.lethalTo(hero);
                peak[0] = Math.max(peak[0], b.fx().count());
            }
        });
        assertTrue(lethal[0], "a cloud must actually be lethal to the standing hero in this scenario");
        assertTrue(peak[0] >= com.jlogicsoftware.kimeria.effects.PuffballFx.SPORE_BURST, "the spores must actually release: " + peak[0]);
        assertWithinBudget("puffballs", PUFFBALL_CEILING, bytes);
    }

    /** The same cycle for the false honey fungus: swell, the live cloud's {@code lethalTo} against the hero every frame, the cloud draw, spent. */
    @Test void falseHoneyFungusCloudsInTurn() {
        FalseHoneyFungus[] fungi = new FalseHoneyFungus[FUNGUS_CYCLES];
        Rectangle hero = new Rectangle(0, FUNGUS_FLOOR - HERO_HEIGHT, HERO_WIDTH, HERO_HEIGHT);
        for (int k = 0; k < fungi.length; k++)
            fungi[k] = new FalseHoneyFungus(harness.assets(), harness.game().trapWarnings(), k * FUNGUS_SPACING, FUNGUS_FLOOR - FUNGUS_HEIGHT,
                FUNGUS_WIDTH, FUNGUS_HEIGHT, FUNGUS_ZONE, FUNGUS_ZONE, () -> hero);
        boolean[] lethal = new boolean[1];
        int[] peak = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int k = Math.min(i / FUNGUS_CYCLE_FRAMES, fungi.length - 1);
            hero.x = i % FUNGUS_CYCLE_FRAMES < FUNGUS_ENTER_FRAME ? -FUNGUS_SPACING / 2f : k * FUNGUS_SPACING;
            for (FalseHoneyFungus f : fungi) {
                f.update(STEP); f.render(batch); lethal[0] |= f.lethalTo(hero);
                peak[0] = Math.max(peak[0], f.sporeCloud().particles().count());
            }
        });
        assertTrue(lethal[0], "the cloud must actually be lethal to the standing hero in this scenario");
        assertEquals(com.jlogicsoftware.kimeria.effects.SporeCloud.SPARK_COUNT, peak[0], "the sparks must actually burst");
        assertWithinBudget("false honey fungus clouds", FALSE_HONEY_FUNGUS_CEILING, bytes);
    }

    // #303: the per-frame sites outside the particle code. Measured in 3 runs each: every scenario is 0.0 to 1.6 B/frame (the FPS label 1.6, the hint 0.9, the outlines 0.1 to 0.7), so the ceiling is the same 8 B as the particle scenarios.
    /** Measured 0.0 B/frame in 3 runs, instant text off and on (#336): the held turn button, reveal, turn fade, cue and flush of a 50-page-plus story, instant text off and on. */
    static final double PAGED_INTRO_CEILING = 8;
    /** The tale so far (#775, D191, D200): the pause menu's reader turning through its eight spreads of held and torn leaves, text fade, arrows and the skip button, instant text off and on. Measured 0.0 to 0.7 B/frame (2026-12-16, eight spreads) in the four books (every leaf held, all but the chapters, some pages held, the opening alone), instant text off and on, after subtracting the harness input proxy (up to 120 B/frame). */
    static final double TALE_READER_CEILING = 8;
    private static final int MAP_WALKS = 16, MAP_LEGS = 5, MAP_WALK_FRAMES = 300, MAP_WAIT_FRAMES = 20;
    /** The walks measured first: to the boss's stop and from it, with its figure put down and taken off (D319). */
    private static final int MAP_FIRST_LEG = 3, MAP_BOSS_STOP = 4;
    static final int TALE_TURN_FRAMES = 20;
    /** The dialogue screen (D78, #337): measured in the tale (instant text off and on) and the pre-boss cases; see healerDialogueScreen. */
    static final double DIALOGUE_SCREEN_CEILING = 8;
    static final int DIALOGUE_SELECT_FRAMES = 60;
    /** #492 (D138): the touch cluster with a pictogram on each of its two buttons; the measurement is in the report. */
    static final double TOUCH_BUTTONS_CEILING = 8;
    static final int GLYPH_FRAMES = 20;
    /** #496 (D139): the touch tutorial's three steps, each measured by itself, fed and drawn every frame: 0.0 B/frame at every step (2026-12-31). */
    static final double TOUCH_COACH_CEILING = 8;
    /**
     * Pairs and window of the scenes that take the harness's proxies off by measuring them beside the scene. What the JIT leaves of the proxies' boxing and
     * argument arrays changes in steps of 16 to 32 B/frame at a moment that moves from run to run; two single windows on either side of a step differed by
     * 8 to 13 B/frame that no game code allocates (CI, 2026-12-29 to 31: the coach 9.7 to 12.6, the dying hero 8.1). The median drops the pair a step falls in.
     */
    static final int PROXY_PAIRS = 9, PROXY_WINDOW_FRAMES = 300;
    /** #493 (D140): the portrait rotate prompt (pictogram turning, text) drawn every frame, in the menu pass and in play; the measurement is in the report. */
    static final double ROTATE_PROMPT_CEILING = 8;
    static final float COACH_HERO_X = 64;
    static final int INTRO_BOOK_COPIES = 40, TOUCH_POINTERS = 5; // TouchControls.MAX_POINTERS
    /** Enough endings for the warm-up and the measured window: the last one must still be running at its end (asserted, #416, D217). */
    static final int ENDING_COPIES = 12;
    /** Thorn roots at rest, warning, rising and up inside the measured window (#359, thornRootsRiseInTurn): measured 0.0 B/frame in 2 full-suite runs and 1.5 in 2 isolated runs (2026-11-17). Before #359: 64.0 B/frame (a new {@code Rectangle} per zone or column test). */
    static final double THORN_ROOT_CEILING = 8;
    /** Thorn spring cue and specks (#446, thornSpringThroughTheRealLevel): measured 0.0 B/frame in 3 isolated runs (2026-11-20): the cue and 3 specks every 60 frames, update and render. The same 8 B ceiling as the other isolated paths. */
    static final double THORN_SPRING_CEILING = 8;
    /** Deadfalls tripped in turn (#363, deadfallTripAndSwing): measured 0.0 B/frame in 3 isolated runs and 0.6 in the full :core:check (2026-11-17). The vine and log boxes are scratch rectangles and the frames are cached; the same 8 B ceiling as the other isolated trap paths. */
    static final double DEADFALL_CEILING = 8;
    /** A trip every 100 frames: 0.4 s of warning and 0.5 s of swing are 54 frames, then the catch. 16 cycles cover warm-up and measure. */
    private static final int DEADFALL_CYCLES = 16, DEADFALL_CYCLE_FRAMES = 100;
    private static final float DEADFALL_SPACING = 400;
    /** Rolling trunks released in turn (#951, rollingTrunksReleasedInTurn): measured 1.3 and 1.6 B/frame in 2 isolated runs (2026-12-11), the same 8 B ceiling as the other isolated trap paths. */
    static final double ROLLING_TRUNK_CEILING = 8;
    /** A release every 190 frames: 0.4 s of warning and about 2 s of roll are 146 frames, then the broken trunk's chips. 8 cycles cover warm-up and measure. */
    private static final int ROLLING_CYCLES = 8, ROLLING_CYCLE_FRAMES = 190;
    private static final float ROLLING_LINE = 300;
    /** Hanging hives (#365, hangingHivesCycleAndOneIsKnockedDown): measured 0.1 to 0.9 B/frame in 3 isolated runs and 0.0 to 0.1 in 2 full-suite runs (2026-11-17); the same 8 B ceiling as the other isolated paths. */
    static final double HANGING_HIVE_CEILING = 8;
    /**
     * Ember fissures (#366, D91), 2026-11-17: emberFissuresCycle measured 1.1 B/frame in 2 isolated runs of it alone (a fresh JVM: about
     * 1.3 KB once over the 1200 measured frames, the first-use and JIT cost of the scene), 0.3 in 3 runs after the paired test had
     * warmed the same code, and 0.0 in the full check. The trap's own share is emberFissuresCostNothingOverAnEmptyFrame: the median of
     * 15 paired windows, fissures minus an empty frame, 0.0 B/frame in 3 isolated runs, the empty frame alone 0.0. The same 8 B
     * ceiling as the other isolated trap paths, for both tests.
     */
    static final double EMBER_FISSURE_CEILING = 8;
    private static final int FISSURE_COUNT = 4;
    /** Paired windows for emberFissuresCostNothingOverAnEmptyFrame: 15 pairs of 350 frames (one full 3.5 s cycle at 60 fps each, so every window holds a jet). */
    private static final int FISSURE_PAIRS = 15, FISSURE_WINDOW_FRAMES = 350;
    private static final float FISSURE_PHASE_STEP = 0.5f;
    /** Four hives a quarter period apart, 64 px up from the floor; the knock-down lands in the measured window (after the 300 warm-up frames). */
    private static final int HIVE_COUNT = 4, HIVE_KNOCK_FRAME = 900;
    private static final float HIVE_TOP = 232, HIVE_PHASE_STEP = 1f;
    /** The hero's left edge this far right of a thorn root's left edge: inside its zone, clear of the 6 px column (5 to 11). */
    private static final float THORN_BESIDE = 12;
    /** Measured 0.0 to 0.5 B/frame in 3 runs (#362, 2026-11-17, for the plank removed 2026-11-21; the rotten log has no animation): ten falling platforms at rest, update and render; the same 8 B ceiling as the other isolated paths. */
    static final double FALLING_PLATFORM_REST_CEILING = 8;
    /** Measured 0.0 B/frame in 3 runs (#448, 2026-11-28): a stump detonating every 60 frames, its blast frames drawn and the shake queried. */
    static final double BLAST_SHAKE_CEILING = 8;
    /** One break every second over the probe's 1,500 frames, the last 2 s before its end. */
    private static final int PLATFORM_BREAKS = 24, PLATFORM_WINDOWS = 3;
    /**
     * #444, 2026-11-28: logs giving way. A single window run alone (GraalVM 25, its compiler and C2) measured 18.6 to 19.1
     * B/frame, and one in nine still did after an unmeasured first window; with other tests before it, 0.0 to 0.5. A JFR recording
     * put those {@code String} and {@code byte[]} objects on the back-edge of the compiled frame loop, in no game method, and
     * {@code -Xint} measured 0.0. Hence the median of three windows, which an allocation in the game code cannot pass: it shows
     * in all three. Measured 0.0 B/frame in 10 isolated runs. The same 8 B ceiling as the other isolated paths.
     */
    static final double PLATFORM_BREAK_CEILING = 8;
    /** The level-end count of finds over a 3 s salute (D274): same 8 B ceiling as the other isolated HUD paths; the measurement is in the test's output and the report. */
    static final double LEVEL_END_FINDS_CEILING = 8;
    static final double EXPLOSIVE_IDLE_TELL_CEILING = 8, FALLING_STONE_CUE_CEILING = 8, STONE_FIREBALL_CEILING = 8, FAIRY_GUIDE_CEILING = 8, HUD_CEILING = 8, HUD_HINT_CEILING = 8,
        CHECKLIST_CEILING = 8, FPS_LABEL_CEILING = 8, GAMEPAD_CEILING = 8, MENU_BACKDROP_CEILING = 8;
    /**
     * #921, D217: the whole web loading screen as {@code KimeriaPreloader} draws it every frame ({@code LoadingScene.draw}: the
     * closed book with its title and the bevelled progress bar), the progress sweeping from 0 to 1 and back (so every fill width is
     * drawn). The rest of the preloader's {@code render} is the backend's asset queue and the screen clear, which need a browser.
     * The same 8 B ceiling as the other isolated paths.
     */
    static final double LOADING_SCENE_CEILING = 8;
    /**
     * A whole menu frame (#464, {@code menuFrame}): measured 0.0 to 1.0 B/frame per screen in 3 runs (2026-11-27); the same scene on the
     * code before #464 measured 872 (loading) to 20,464 (About) B/frame. The same 8 B ceiling as the other isolated paths.
     */
    static final double MENU_FRAME_CEILING = 8;
    /** The video modes' own passes (#905); the measured figure is in the Javadoc of {@code videoModes}. */
    static final double VIDEO_MODES_CEILING = 8;
    /** The menu scene's cursor: down the middle of the screen over every button row, a new row each frame. */
    private static final int MENU_CURSOR_X = 320, MENU_CURSOR_TOP = 40, MENU_CURSOR_STEP = 41, MENU_CURSOR_STEPS = 7;
    private static final float THROW_X = STONE_ROOM_X + 320, THROW_Y = 300, THROW_VX = 220, THROW_VY = -110;
    private static final int STONE_ROOM = 4, THROW_CYCLES = 30;
    private static final float REACH_SCAN = 40, REACH_SCAN_STEP = 2;
    /** The throw's extra over the same room with no throw, B/frame (#505): pick up, throw, fly, first step on the release frame. Measured 3.5 B/frame (median of 9 paired windows, 100 cycles, all threw; 2026-11-20); 16 leaves headroom for JIT variation, as for the fireball cast. The 3.5 B includes the harness's own {@code snapshot()} record (the scene's proof that it threw); the cost inside {@code stepNewThrows} (an index loop and a flag test) is the same with or without a throw, so it cancels in the pair and is guarded by {@code HOT_METHODS}. */
    static final double STONE_THROW_EXTRA_CEILING = 16;
    private static final int STONE_THROW_PAIRS = 9, STONE_THROW_WINDOW_FRAMES = 600;
    private static final String HINT_TEXT = "W: turn the lever on", ZONE_TEXT = "Light the torch with the lever to open the way forward";
    private static final float HINT_X = 200, HINT_Y = 220, ZONE_X = 320, ZONE_Y = 120;
    private static final int FPS_SHOWN = 60, FPS_CHANGE_FRAMES = 30;
    private static final float LEVER_ROOM_FIRST_X = 24, LEVER_ROOM_LAST_X = 544, LEVER_ROOM_STEP_X = 8, LEVER_ROOM_FLOOR_Y = 272;
    private static final int GAMEPAD_BUTTONS = 20, GAMEPAD_SWAP_FRAMES = 60;

    /** A stone thrown every {@link #BURST_CYCLE_FRAMES} frames and a fireball shot at the same moment, in the stone room with its stump: {@code Carryable.update}, {@code Fireball.update}, {@code Level.blocksObject}, {@code Carryable.bounds}, {@code triggerBoxInto}. */
    @Test void thrownStoneAndFireballInTheStoneRoom() {
        Level level = harness.roomOf("forest-0", STONE_ROOM);
        Carryable stone = level.objects.stream().filter(Carryable.class::isInstance).map(Carryable.class::cast).findFirst().orElseThrow();
        assertTrue(level.objects.stream().anyMatch(ExplosiveTrap.class::isInstance), "the stump must be in this scenario");
        Fireball[] shots = new Fireball[THROW_CYCLES];
        for (int k = 0; k < shots.length; k++) shots[k] = harness.fireball(level, THROW_X, THROW_Y, true);
        Carryable.Snapshot thrown = new Carryable.Snapshot(THROW_X, THROW_Y, THROW_VX, THROW_VY, true, false);
        int[] flights = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            Fireball shot = shots[Math.min(i / BURST_CYCLE_FRAMES, shots.length - 1)];
            if (i % BURST_CYCLE_FRAMES == 0) { stone.restore(thrown); flights[0]++; }
            stone.update(STEP);
            shot.update(STEP);
        });
        assertTrue(flights[0] > 1, "stones must actually fly in this scenario");
        assertWithinBudget("thrown stone and fireball", STONE_FIREBALL_CEILING, bytes);
    }

    /**
     * A real throw through {@code Level.update} (#505): the hero beside the stone picks it up (a fresh Up) and throws it (the cast key) every
     * {@link #BURST_CYCLE_FRAMES} frames, so {@code Carryable.release}, {@code stepNewThrows} (the first step on the release frame) and the flight
     * run, against the same room with no input (a paired probe, as {@link #fireballCastWithTheRealKeyPress}). The scene proves it threw: every
     * cycle's throw is seen as a stone in flight after its release frame, with the hero's hands empty.
     */
    @Test void stoneThrowWithTheRealKeyPress() {
        Level throwing = harness.roomOf("forest-0", STONE_ROOM), quiet = harness.roomOf("forest-0", STONE_ROOM);
        Rectangle view = new Rectangle(throwing.ground.bounds());
        Carryable stone = throwing.objects.stream().filter(Carryable.class::isInstance).map(Carryable.class::cast).findFirst().orElseThrow();
        Carryable.Snapshot rest = stone.snapshot();
        for (float dy = -REACH_SCAN; dy <= REACH_SCAN && throwing.player.selectedCarryable() == null; dy += REACH_SCAN_STEP)
            throwing.player.position.set(stone.getX() - HERO_WIDTH, stone.getY() + dy);
        assertNotNull(throwing.player.selectedCarryable(), "the stone must be in reach in this scenario");
        float heroX = throwing.player.getX(), heroY = throwing.player.getY();
        int[] cycles = new int[1], thrownSeen = new int[1];
        int pickUp = 1, throwAt = 20;
        double extra = AllocationProbe.medianPairedDifference(STONE_THROW_PAIRS, STONE_THROW_WINDOW_FRAMES, () -> { },
            i -> {
                int phase = i % BURST_CYCLE_FRAMES;
                harness.pressed.clear(); harness.held.clear();
                if (phase == 0) {
                    throwing.player.position.set(heroX, heroY); throwing.player.velocity().setZero(); throwing.player.facingRight = true;
                    stone.restore(rest); cycles[0]++;
                }
                if (phase == pickUp) { harness.held.add(com.badlogic.gdx.Input.Keys.W); harness.held.add(com.badlogic.gdx.Input.Keys.K); harness.pressed.add(com.badlogic.gdx.Input.Keys.K); }
                if (phase == throwAt) { harness.held.add(com.badlogic.gdx.Input.Keys.L); harness.pressed.add(com.badlogic.gdx.Input.Keys.L); }
                throwing.update(STEP); throwing.render(batch, view);
                if (phase == throwAt && throwing.player.carriedObject() == null && stone.snapshot().thrown()) thrownSeen[0]++;
            },
            () -> { }, i -> { harness.pressed.clear(); harness.held.clear(); quiet.update(STEP); quiet.render(batch, view); });
        harness.pressed.clear(); harness.held.clear();
        System.out.printf("ALLOCATION stone throw: median throw minus no throw %.1f B/frame over %d pairs (%d cycles, %d threw)%n",
            extra, STONE_THROW_PAIRS, cycles[0], thrownSeen[0]);
        assertTrue(cycles[0] > 0, "the scene must run cycles");
        assertEquals(cycles[0], thrownSeen[0], "every cycle picked the stone up and threw it, in flight on its release frame");
        assertWithinBudget("stone throw over the same room with no throw", STONE_THROW_EXTRA_CEILING, extra);
    }

    /**
     * The hero beside the stone and a lever: the fairy guide (D82, was the passive corner outlines of
     * {@code Player.renderInteractionTarget}) updated and drawn each frame: passive glows, her light and her frame.
     */
    @Test void fairyGuideWithPassiveGlows() {
        Level level = harness.roomOf("forest-0", STONE_ROOM);
        Carryable stone = level.objects.stream().filter(Carryable.class::isInstance).map(Carryable.class::cast).findFirst().orElseThrow();
        for (float dy = -REACH_SCAN; dy <= REACH_SCAN && level.player.selectedCarryable() == null; dy += REACH_SCAN_STEP)
            level.player.position.set(stone.getX() - HERO_WIDTH, stone.getY() + dy);
        assertNotNull(level.player.selectedCarryable(), "the stone must be in reach in this scenario");
        var fairy = level.fairy();
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            fairy.update(1f / 60f, level.player); fairy.renderBehind(batch); fairy.renderFront(batch);
        });
        assertTrue(fairy.passiveTargets().size > 0, "the stone must be marked passive in this scenario");
        assertWithinBudget("fairy guide with passive glows", FAIRY_GUIDE_CEILING, bytes);
    }

    /** #973: the route room moved to x 11744, so its lever (x 1440) stands 10464 px on. */
    private static final float ROUTE_LEVER_X = RoomEdge.x("forest-1", "forest-1-route") + 160, ROUTE_FLOOR_Y = 272;
    private static final int PULL_CUE_FRAMES = 60, SELECT_FRAMES = 30;

    /**
     * D87 (#419): the hero at the forest-1 route room's lever with Up held, the lift outside the 640x360 view, so the fairy flies to the
     * screen edge and twinkles there; the pulled lever's marks are renewed every {@link #PULL_CUE_FRAMES} frames, so the clear glow, its
     * fade and the glints on the in-view ladder run inside the window. Update and both render passes of the fairy only.
     * Measured 0.6 B/frame in 3 isolated runs after the merge of main (0.6 to 2.0 in 3 runs before it), under the same 8 B ceiling
     * as the other isolated fairy scenes ({@link #FAIRY_GUIDE_CEILING}). The scene found 24.6 B/frame before the fix: {@code Player.selectedInteraction}
     * made a record each frame any target was selected.
     */
    @Test void fairyGuidePointingOffScreenWithAPostPullGlow() {
        Rectangle view = new Rectangle();
        Level level = harness.roomOf("forest-1", 8, () -> view);
        var t = level.player.roomCameraTarget();
        level.player.position.set(ROUTE_LEVER_X - HERO_CENTRE_OFFSET_X, ROUTE_FLOOR_Y);
        harness.held.add(com.badlogic.gdx.Input.Keys.W);
        for (int i = 0; i < SELECT_FRAMES; i++) { t = level.player.roomCameraTarget(); view.set(t.x, t.y, 640, 360); level.update(STEP); }
        var fairy = level.fairy();
        var trigger = level.triggers.get(0);
        int[] markedFrames = new int[1], twinkleFrames = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % PULL_CUE_FRAMES == 0) level.linkedMechanismsInto(trigger, fairy.beginChanged());
            fairy.update(1f / 60f, level.player); fairy.renderBehind(batch); fairy.renderFront(batch);
            if (fairy.changedSecondsLeft() > 0 && fairy.changedTargets().size > 0) markedFrames[0]++;
            if (fairy.mode() == com.jlogicsoftware.kimeria.ui.FairyGuide.Mode.TWINKLE) twinkleFrames[0]++;
        });
        harness.held.clear();
        assertNotNull(fairy.offscreenTarget(), "the lift must be off screen in this scenario");
        assertEquals(com.jlogicsoftware.kimeria.ui.FairyGuide.Mode.TWINKLE, fairy.mode(), "she must be twinkling at the edge");
        assertTrue(markedFrames[0] > PULL_CUE_FRAMES, "the post-pull marks must be active inside the measured window: " + markedFrames[0]);
        assertTrue(twinkleFrames[0] > PULL_CUE_FRAMES, "she must twinkle at the edge inside the measured window: " + twinkleFrames[0]);
        assertWithinBudget("fairy guide pointing off screen with a post-pull glow", FAIRY_GUIDE_CEILING, bytes);
    }

    /**
     * D87 update (#434): the route lever selected (Up held) with a view that puts both its mechanisms, the ladder and the lift, off screen, so the
     * fairy cycles between two edge points (dwell 0.8 s, flight, wrap) for the whole window; update and both render passes. The test counts
     * the hops inside the measured window. Ceiling: the shared isolated fairy-scene ceiling ({@link #FAIRY_GUIDE_CEILING}), as D87.
     */
    @Test void fairyGuideCyclingBetweenTwoOffScreenTargets() {
        Rectangle view = new Rectangle();
        Level level = harness.roomOf("forest-1", 8, () -> view);
        level.player.position.set(ROUTE_LEVER_X - HERO_CENTRE_OFFSET_X, ROUTE_FLOOR_Y);
        harness.held.add(com.badlogic.gdx.Input.Keys.W);
        view.set(ROUTE_LEVER_X - 1440, 0, 640, 360); // far left of the room (1280 px left of its edge, as the old map's x 0 was): the ladder and the lift are both off screen, to the right
        for (int i = 0; i < SELECT_FRAMES; i++) level.update(STEP);
        var fairy = level.fairy();
        com.jlogicsoftware.kimeria.entity.Entity[] last = {null};
        int[] hops = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            fairy.update(1f / 60f, level.player); fairy.renderBehind(batch); fairy.renderFront(batch);
            if (fairy.offscreenTarget() != last[0]) { last[0] = fairy.offscreenTarget(); hops[0]++; }
        });
        harness.held.clear();
        assertTrue(hops[0] >= 10, "she must hop between the two targets inside the measured window: " + hops[0]);
        assertWithinBudget("fairy guide cycling between two off-screen targets", FAIRY_GUIDE_CEILING, bytes);
    }

    /**
     * D87 update (#434): the post-pull cue with the ladder and the lift both off screen and nothing selected (Up not held), the pull renewed
     * every 150 frames: {@code sizeCue} (the copy into {@code cue}, the count) and the scans of the {@code cue} array run inside the window,
     * and she hops between the two points. Same ceiling as {@link #fairyGuideCyclingBetweenTwoOffScreenTargets}.
     */
    @Test void fairyGuidePostPullCueCyclingBetweenTwoOffScreenTargets() {
        Rectangle view = new Rectangle();
        Level level = harness.roomOf("forest-1", 8, () -> view);
        level.player.position.set(ROUTE_LEVER_X - HERO_CENTRE_OFFSET_X, ROUTE_FLOOR_Y);
        view.set(ROUTE_LEVER_X - 1440, 0, 640, 360);   // far left of the route room, as the old x 0 was
        for (int i = 0; i < SELECT_FRAMES; i++) level.update(STEP);
        var fairy = level.fairy();
        var trigger = level.triggers.get(0);
        com.jlogicsoftware.kimeria.entity.Entity[] last = {null};
        int[] hops = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % 150 == 0) level.linkedMechanismsInto(trigger, fairy.beginChanged());
            fairy.update(1f / 60f, level.player); fairy.renderBehind(batch); fairy.renderFront(batch);
            if (fairy.offscreenTarget() != last[0]) { last[0] = fairy.offscreenTarget(); hops[0]++; }
        });
        assertTrue(hops[0] >= 20, "hops between the targets and the ends of the cue inside the window: " + hops[0]);
        assertWithinBudget("fairy guide post-pull cue cycling between two off-screen targets", FAIRY_GUIDE_CEILING, bytes);
    }

    /** A selected lever marks the mechanisms it drives every frame (D82): filled into a reused array, no list per call. */
    @Test void linkedMechanismsOfASelectedLever() {
        Level level = harness.roomOf("forest-0", 0);
        var trigger = level.triggers.get(0);
        var linked = new com.badlogic.gdx.utils.Array<com.jlogicsoftware.kimeria.entity.Entity>(false, 8);
        double bytes = AllocationProbe.bytesPerFrame(i -> { linked.clear(); level.linkedMechanismsInto(trigger, linked); });
        assertTrue(linked.size > 0, "forest-0's first lever drives its torch");
        assertWithinBudget("linked mechanisms of a selected lever", FAIRY_GUIDE_CEILING, bytes);
    }

    private Hud hudWithMetricsFont() {
        harness.font = new MetricsFont(FontSizes.LABEL);
        return new Hud(harness.assets(), harness.game(), 640, 360);
    }

    /** The coin count, the FPS counter and the fireball stock of {@code Hud.render} with the boss bar, each frame. */
    @Test void hudCoinCountAndFps() {
        Hud hud = hudWithMetricsFont();
        Level level = bossRoom();
        double bytes = AllocationProbe.bytesPerFrame(i -> hud.render(batch, level.boss(), true, level.player, "60 FPS"));
        assertWithinBudget("Hud.render", HUD_CEILING, bytes);
    }

    /** The fourth fireball icon (D304): the stock of four, the coin count and the FPS counter drawn each frame allocate no more than three did. */
    @Test void hudWithTheHealersFourthFireball() {
        Hud hud = hudWithMetricsFont();
        Level level = bossRoom();
        level.rangedStock.buyBonus();
        assertEquals(4, level.player.ammunitionCapacity());
        double bytes = AllocationProbe.bytesPerFrame(i -> hud.render(batch, level.boss(), true, level.player, "60 FPS"));
        assertWithinBudget("Hud.render with four fireballs", HUD_CEILING, bytes);
    }

    /**
     * The level-end count of finds (D274, #980): the whole 3 s salute drawn again and again at 60 frames a second (the invisible 0.3 s, the fade in,
     * the hold, the fade out), with both rows (a page and a coin) and the 24 px digits. The counts are taken once per salute (an event), so the same
     * {@code LevelFinds} is drawn on every cycle, as it is during one salute; the text is laid out again only while the opacity moves.
     */
    @Test void levelEndFindsDuringTheSalute() {
        harness.font = new MetricsFont(FontSizes.FINDS);
        LevelEndFinds block = new LevelEndFinds(harness.assets(), new Matrix4(), 640, 360);
        com.jlogicsoftware.kimeria.world.LevelFinds finds = new com.jlogicsoftware.kimeria.world.LevelFinds(2, 4, 1, 2);
        int cycle = Math.round(com.jlogicsoftware.kimeria.entity.player.Player.SALUTE_SECONDS / STEP);
        int[] seen = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            float elapsed = (i % cycle) * STEP;
            if (LevelEndFinds.alpha(elapsed, com.jlogicsoftware.kimeria.entity.player.Player.SALUTE_SECONDS) > 0) seen[0]++;
            block.render(batch, elapsed, finds);
        });
        assertTrue(seen[0] > 0.7 * (AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES), "most frames of the cycle draw the block: " + seen[0]);
        assertEquals(2, block.rows());
        System.out.printf("ALLOCATION level-end finds: %.1f B/frame over the whole salute%n", bytes);
        assertWithinBudget("LevelEndFinds.render over a salute", LEVEL_END_FINDS_CEILING, bytes);
    }

    /** A hero whose two hint channels are fixed texts, so the scenario measures the HUD's own layout and drawing, not the hero's hint derivation. */
    private static final class FixedHintPlayer extends Player {
        FixedHintPlayer(HeadlessLevelHarness harness) { super(harness.assets(), harness.game(), 0, 0); }
        @Override public String contextHint() { return HINT_TEXT; }
        @Override public String zoneHint() { return ZONE_TEXT; }
        @Override public void contextHintPosition(Vector2 out) { out.set(HINT_X, HINT_Y); }
        @Override public void zoneHintPosition(Vector2 out) { out.set(ZONE_X, ZONE_Y); }
    }

    /** The zone message and the contextual label together, each frame: layout, placement, shadow and text draw (the hint texts are fixed, see {@link FixedHintPlayer}). */
    @Test void hudHintAndZoneMessage() {
        Hud hud = hudWithMetricsFont();
        Player player = new FixedHintPlayer(harness);
        OrthographicCamera camera = new OrthographicCamera();
        camera.setToOrtho(true, 640, 360);
        camera.update();
        double bytes = AllocationProbe.bytesPerFrame(i -> hud.renderInteractionHint(batch, player, camera, STEP));
        assertWithinBudget("Hud.renderInteractionHint", HUD_HINT_CEILING, bytes);
    }

    /**
     * One healer dialogue line revealing frame after frame (update, the visible-letter count the renderer asks for, the
     * "fully revealed" check), with instant text off and on. {@code text()} builds a substring and is for tests and
     * events, not for the frame; the view uses {@code visibleCharacters}.
     */
    @Test void healerDialogueReveal() {
        for (boolean instant : new boolean[]{false, true}) {
            HealerDialogue dialogue = HealerDialogue.tutorialEnd(false);
            dialogue.setInstantText(instant);
            int[] sum = new int[1];
            double bytes = AllocationProbe.bytesPerFrame(i -> {
                dialogue.update(STEP);
                sum[0] += dialogue.visibleCharacters(Language.ENGLISH) + (dialogue.fullyRevealed(Language.ENGLISH) ? 1 : 0);
            });
            assertTrue(sum[0] > 0);
            assertWithinBudget("HealerDialogue reveal, instant text " + (instant ? "on" : "off"), CHECKLIST_CEILING, bytes);
        }
    }

    /**
     * The silver thread being tied (#495, #773): the first-death line, which ties it, with the frames' time step shortened so the whole
     * warm-up and measured window stay in the draw-in (the cropped thread and the glint on its end).
     */
    @Test void healerDialogueThreadTying() {
        harness.font = new MetricsFont(FontSizes.DIALOGUE);
        Level level = harness.roomOf("forest-1", 3);
        ArtifactInventory inventory = new ArtifactInventory();
        Overlay overlay = new Overlay(harness.assets(), 640, 360, null);
        HealerDialogueView view = new HealerDialogueView(harness.assets());
        HealerDialogue tale = HealerDialogue.firstDeath();
        tale.update(HealerDialogue.OPEN_SECONDS);
        float step = HealerDialogue.THREAD_TIE_SECONDS / (2f * (AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES));
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            tale.update(step);
            overlay.beginFrame();
            view.render(batch, overlay, tale, Language.ENGLISH, level, inventory);
            overlay.flushText(batch);
        });
        assertTrue(tale.threadTied() > 0f && tale.threadTied() < 1f, "the whole run must be the draw-in: " + tale.threadTied());
        System.out.printf("ALLOCATION dialogue screen, the thread being tied: %.1f B/frame%n", bytes);
        assertWithinBudget("dialogue screen, the thread being tied", DIALOGUE_SCREEN_CEILING, bytes);
    }

    /**
     * The dialogue screen (D78, #337) frame after frame through a no-op batch with the real 18 px font metrics:
     * {@code HealerDialogue.update}, {@code HealerDialogueView.render} and {@code Overlay.flushText}. The tale case runs
     * a short piece (the fire gift) from its first letter to whole, with the
     * continue prompt, instant text off and on; the pre-boss case shows the checklist and both choices with the selection
     * moving every {@value #DIALOGUE_SELECT_FRAMES} frames. A new line rebuilds its text block, an event measured apart.
     */
    @Test void healerDialogueScreen() {
        harness.font = new MetricsFont(FontSizes.DIALOGUE);
        Level level = harness.roomOf("forest-1", 3);
        ArtifactInventory inventory = new ArtifactInventory();
        for (boolean instant : new boolean[]{false, true}) {
            Overlay overlay = new Overlay(harness.assets(), 640, 360, null);
            HealerDialogueView view = new HealerDialogueView(harness.assets());
            HealerDialogue tale = HealerDialogue.taleFire(true);
            tale.setInstantText(instant);
            double bytes = AllocationProbe.bytesPerFrame(i -> {
                tale.update(STEP);
                overlay.beginFrame();
                view.render(batch, overlay, tale, Language.ENGLISH, level, inventory);
                overlay.flushText(batch);
            });
            assertTrue(tale.fullyRevealed(Language.ENGLISH) && tale.openProgress() >= 1f, "the line must be whole by the end");
            System.out.printf("ALLOCATION dialogue screen, tale line, instant text %s: %.1f B/frame%n", instant ? "on" : "off", bytes);
            assertWithinBudget("dialogue screen, tale line, instant text " + (instant ? "on" : "off"), DIALOGUE_SCREEN_CEILING, bytes);
        }
        Overlay overlay = new Overlay(harness.assets(), 640, 360, null);
        HealerDialogueView view = new HealerDialogueView(harness.assets());
        HealerDialogue stop = new HealerDialogue(false, true, false, false, false, false, true);
        stop.setInstantText(true);
        for (int i = 0; i < 10 && !stop.choosing(); i++) stop.advance(Language.ENGLISH);
        assertTrue(stop.choosing() && stop.choices().size() == 2, "the stop must offer its two choices");
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % DIALOGUE_SELECT_FRAMES == 0) stop.move(1);
            stop.update(STEP);
            overlay.beginFrame();
            view.render(batch, overlay, stop, Language.ENGLISH, level, inventory);
            overlay.flushText(batch);
        });
        System.out.printf("ALLOCATION dialogue screen, pre-boss checklist and choices: %.1f B/frame%n", bytes);
        assertWithinBudget("dialogue screen, pre-boss checklist and choices", DIALOGUE_SCREEN_CEILING, bytes);
        // The event: one line change (a new text block). Printed for the record, not a frame cost.
        HealerDialogue[] lines = {HealerDialogue.tutorialEnd(true)};
        lines[0].setInstantText(true);
        double perChange = AllocationProbe.bytesPerFrame(i -> {
            if (lines[0].advance(Language.ENGLISH) == HealerDialogue.Choice.CONTINUE) {
                lines[0] = HealerDialogue.tutorialEnd(true);
                lines[0].setInstantText(true);
            }
            overlay.beginFrame();
            view.render(batch, overlay, lines[0], Language.ENGLISH, level, inventory);
            overlay.flushText(batch);
        });
        System.out.printf("ALLOCATION dialogue screen, a new line every frame (the event, not gated): %.1f B/frame%n", perChange);
    }

    /**
     * The paged intro (#336) frame after frame: {@code IntroScreen.update}, the held page-turn button (every frame, so the
     * lock, the reveal, the turn fade and the cue all run), {@code render} and {@code Overlay.flushText} through a no-op
     * batch with the real body font's metrics. The story is the English opening repeated 100 times (50 or more pages), which
     * keeps pages turning through the whole measured window. Layout, measuring and the text blocks are built at load,
     * outside the measurement.
     */
    /**
     * The ending (#416, D95, #904) frame after frame: the real English ending read to its end, the arms dark, the sun lighting up,
     * lit, the last page with the child's drawings and the library card, the closed book and the fade out, with instant text off
     * and on. Endings are opened at load (outside the measurement) and played one after another, so every step runs several times
     * in the window.
     */
    @Test void endingArms() {
        harness.font = new MetricsFont(FontSizes.BODY);
        com.jlogicsoftware.kimeria.localization.Language english = com.jlogicsoftware.kimeria.localization.Language.ENGLISH;
        KimeriaArms arms = new KimeriaArms(harness.assets());
        for (boolean instant : new boolean[]{false, true}) {
            Overlay overlay = new Overlay(harness.assets(), 640, 360, null);
            IntroScreen[] endings = new IntroScreen[ENDING_COPIES];
            for (int i = 0; i < endings.length; i++) endings[i] = IntroScreen.openEnding(english, overlay, harness.assets(), instant, arms);
            // One whole ending first, outside the measurement, so every state change (lit, last page, closed, done) has run once.
            IntroScreen first = IntroScreen.openEnding(english, overlay, harness.assets(), instant, arms);
            while (!first.done()) {
                first.update(STEP);
                // the lock paces the leaves; a press on the arms' leaf before the sun is lit would cut the lighting short
                if (!first.armsShown() || first.armsFrame() == KimeriaArms.LIT) first.turn();
                overlay.beginFrame();
                first.render(batch, overlay);
                overlay.flushText(batch);
            }
            int[] at = new int[1], closed = new int[1], last = new int[1];
            boolean[] counted = new boolean[1];
            double bytes = AllocationProbe.bytesPerFrame(i -> {
                IntroScreen intro = endings[at[0]];
                if (intro.done() && at[0] < endings.length - 1) { intro = endings[++at[0]]; counted[0] = false; }
                intro.update(STEP);
                if (!intro.armsShown() || intro.armsFrame() == KimeriaArms.LIT) intro.turn();
                if (intro.endpaperShown()) last[0]++;
                if (intro.bookClosed() && !counted[0]) { counted[0] = true; closed[0]++; }
                overlay.beginFrame();
                intro.render(batch, overlay);
                overlay.flushText(batch);
            });
            assertTrue(closed[0] >= 2, "the book must close several times during the measurement: " + closed[0]);
            assertTrue(last[0] > 0, "the last page must be drawn during the measurement");
            assertTrue(!endings[at[0]].done(), "the last ending must still be running: raise ENDING_COPIES");
            System.out.printf("ALLOCATION ending, instant text %s: %.1f B/frame, %d endings closed%n", instant ? "on" : "off", bytes, closed[0]);
            assertWithinBudget("ending arms, instant text " + (instant ? "on" : "off"), PAGED_INTRO_CEILING, bytes);
        }
    }

    /**
     * The child's page over the fifth death (#904) frame after frame, as {@code KimeriaGame.render} draws it: the book, the drawing,
     * the words read from the catalog and queued, and the leaf turning back; started again each time it is gone.
     */
    @Test void fifthDeathPage() {
        harness.font = new MetricsFont(FontSizes.STORY);
        Overlay overlay = new Overlay(harness.assets(), 640, 360, null);
        com.jlogicsoftware.kimeria.ui.FifthDeathPage page = new com.jlogicsoftware.kimeria.ui.FifthDeathPage();
        page.load(harness.assets());
        int[] turns = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (!page.active()) page.start();
            if (page.update(STEP)) turns[0]++;
            page.render(batch);
            overlay.beginFrame();
            if (page.wordsShown()) overlay.pageHeading(com.jlogicsoftware.kimeria.localization.Msg.FIFTH_DEATH.t(com.jlogicsoftware.kimeria.localization.Language.ENGLISH),
                com.jlogicsoftware.kimeria.ui.IntroBook.COLUMN_LEFT, com.jlogicsoftware.kimeria.ui.FifthDeathPage.WORDS_TOP,
                com.jlogicsoftware.kimeria.ui.IntroBook.COLUMN_WIDTH, com.jlogicsoftware.kimeria.ui.BookPage.CHILD_INK);
            overlay.flushText(batch);
        });
        assertTrue(turns[0] >= 3, "the page must turn several times during the measurement: " + turns[0]);
        System.out.printf("ALLOCATION fifth death page: %.1f B/frame, %d turns%n", bytes, turns[0]);
        assertWithinBudget("fifth death page", PAGED_INTRO_CEILING, bytes);
    }

    /** The opening on its book (D133): leaves, spreads, the leaf in flight, in the story font; under the paged story's budget. */
    @Test void introBook() {
        harness.font = new MetricsFont(FontSizes.STORY);
        java.util.Map<String, String> english = com.jlogicsoftware.kimeria.localization.Catalog.parse("en",
            new com.badlogic.gdx.backends.headless.HeadlessFiles().internal("localization/en.json").readString("UTF-8"));
        String[] leaves = new String[INTRO_BOOK_COPIES * 12];
        for (int i = 0; i < leaves.length; i++) leaves[i] = english.get("INTRO_LEAF_" + (i % 4 + 1));
        for (boolean instant : new boolean[]{false, true}) {
            Overlay overlay = new Overlay(harness.assets(), 640, 360, null);
            IntroScreen intro = IntroScreen.openBook(leaves, 0, overlay, harness.assets(), instant);
            assertEquals(leaves.length, intro.pages().pageCount(), "one page per leaf");
            measurePagedStory("intro book", overlay, intro, instant);
        }
    }

    /**
     * The tale so far (#775, D191, D200): the whole book of seventeen spreads drawn with its arrows and the skip button, turned forward to the last
     * spread (the tablet) and back again, with every leaf held, with the chapters told and some pages held and some torn out, with
     * everything held but the chapters torn out, and with nothing but the opening (fifteen torn spreads).
     */
    @Test void taleReader() {
        harness.font = new MetricsFont(FontSizes.STORY);
        int opening = com.jlogicsoftware.kimeria.ui.TaleSpreads.OPENING_MASK;
        int chapter = com.jlogicsoftware.kimeria.ui.TaleSpreads.CHAPTERS_MASK;
        int[] masks = {com.jlogicsoftware.kimeria.ui.TaleSpreads.ALL_MASK, com.jlogicsoftware.kimeria.ui.TaleSpreads.ALL_MASK & ~chapter,
            opening | chapter | com.jlogicsoftware.kimeria.ui.TaleSpreads.spreadsOfPages(1 << 0 | 1 << 3 | 1 << 6), opening};
        for (int mask : masks) for (boolean instant : new boolean[]{false, true}) {
            Overlay overlay = new Overlay(harness.assets(), 640, 360, null);
            com.jlogicsoftware.kimeria.ui.TaleReader reader = com.jlogicsoftware.kimeria.ui.TaleReader.open(mask, com.jlogicsoftware.kimeria.ui.TaleSpreads.ALL_PAGES, 0, 0,
                com.jlogicsoftware.kimeria.localization.Language.ENGLISH, overlay, harness.assets(), instant);
            double harnessInput = AllocationProbe.bytesPerFrame(i -> {
                for (int pointer = 0; pointer < TOUCH_POINTERS; pointer++) com.badlogic.gdx.Gdx.input.isTouched(pointer);
            });
            TouchControls touch = new TouchControls(harness.assets(), harness.game(), new Viewport() { }, 640, 360, true);
            int[] turned = new int[1], backwards = new int[1];
            boolean[] back = new boolean[1];
            double bytes = AllocationProbe.bytesPerFrame(i -> {
                touch.updateSkip();
                touch.renderExitButton(batch, true);
                reader.update(STEP);
                if (i % TALE_TURN_FRAMES == 0) { // to the last spread and back, again and again
                    if (back[0] ? reader.previous() : reader.next()) { turned[0]++; if (back[0]) backwards[0]++; }
                    else back[0] = !back[0];
                }
                overlay.beginFrame();
                reader.render(batch, overlay);
                overlay.flushText(batch);
            });
            assertTrue(turned[0] > 10 && backwards[0] > 2, "the reader must keep turning both ways during the measurement: " + turned[0] + " / " + backwards[0]);
            System.out.printf("ALLOCATION tale reader, mask %s, instant text %s: %.1f B/frame in all, %.1f of it the harness's input proxy, %d turns%n",
                Integer.toBinaryString(mask), instant ? "on" : "off", bytes, harnessInput, turned[0]);
            assertWithinBudget("tale reader, mask " + Integer.toBinaryString(mask) + ", instant text " + (instant ? "on" : "off") + ", without the harness input proxy", TALE_READER_CEILING, Math.max(0, bytes - harnessInput));
        }
    }

    /**
     * The map between two levels (D318): the walk from start to end and again, its names and the square that closes on the stop.
     * Measured 2026-12-26, with the boss figure (D319): 0.1 B/frame, with and without instant text, under the tale reader's ceiling of 8.
     */
    @Test void worldMapWalk() {
        harness.font = new MetricsFont(FontSizes.BODY);
        for (boolean instant : new boolean[]{false, true}) {
            Overlay overlay = new Overlay(harness.assets(), 640, 360, null);
            com.jlogicsoftware.kimeria.ui.WorldMap map = com.jlogicsoftware.kimeria.ui.WorldMap.open(
                com.jlogicsoftware.kimeria.localization.Language.ENGLISH, overlay, harness.assets());
            com.jlogicsoftware.kimeria.ui.WorldMapWalk[] walks = new com.jlogicsoftware.kimeria.ui.WorldMapWalk[MAP_WALKS];
            for (int i = 0; i < walks.length; i++) walks[i] = new com.jlogicsoftware.kimeria.ui.WorldMapWalk((i + MAP_FIRST_LEG) % MAP_LEGS, (i + MAP_FIRST_LEG) % MAP_LEGS + 1, instant);
            int[] frames = new int[1], closing = new int[1], waited = new int[1];
            double bytes = AllocationProbe.bytesPerFrame(i -> {
                com.jlogicsoftware.kimeria.ui.WorldMapWalk walk = walks[Math.min(walks.length - 1, frames[0]++ / MAP_WALK_FRAMES)];
                walk.update(STEP);
                if (walk.waiting() && ++waited[0] % MAP_WAIT_FRAMES == 0) walk.press(); // it waits, then closes
                overlay.beginFrame();
                map.draw(batch, walk);
                if (walk.from() == MAP_BOSS_STOP) map.drawStill(batch, MAP_BOSS_STOP, 1f); // the reader's map with the boss's figure
                map.queueNames(overlay);
                overlay.flushText(batch);
                map.drawCurtain(batch, overlay, walk);
                if (walk.close() > 0f) closing[0]++;
            });
            assertTrue(instant || closing[0] > 0, "the walk must reach its end during the measurement");
            assertWithinBudget("world map, instant text " + (instant ? "on" : "off"), TALE_READER_CEILING, bytes);
        }
    }

    private void measurePagedStory(String name, Overlay overlay, IntroScreen intro, boolean instant) {
        // The harness's proxied Gdx.input allocates an argument array on every call (24 B), and the skip button polls
        // TOUCH_POINTERS pointers a frame; that is the harness, not the button, so it is measured alone and subtracted.
        double harnessInput = AllocationProbe.bytesPerFrame(i -> {
            for (int pointer = 0; pointer < TOUCH_POINTERS; pointer++) com.badlogic.gdx.Gdx.input.isTouched(pointer);
        });
        System.out.printf("ALLOCATION harness input polling alone: %.1f B/frame%n", harnessInput);
        // The skip hint (D118): both layouts cached at load and the mode set once here; render queues the keyboard block every frame.
        intro.setSkipHints(overlay.textBlock("Esc", 528f, 18f, 60f, Align.right, Color.WHITE), overlay.textBlock("Start", 528f, 18f, 60f, Align.right, Color.WHITE),
            overlay.textBlock("Esc", 528f, 18f, 60f, Align.right, Color.WHITE), overlay.textBlock("Start", 528f, 18f, 60f, Align.right, Color.WHITE));
        intro.skipHint(IntroScreen.SkipHint.KEYBOARD);
        // The touch skip button runs every story frame on a touch device: its pointer poll and its draw.
        TouchControls touch = new TouchControls(harness.assets(), harness.game(), new Viewport() { }, 640, 360, true);
        int[] turned = new int[1];
        float[] flown = new float[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            touch.updateSkip();
            touch.renderExitButton(batch, false);
            intro.update(STEP);
            if (intro.turn()) turned[0]++;
            if (intro.flight() > 0f) flown[0]++;
            overlay.beginFrame();
            intro.render(batch, overlay);
            overlay.flushText(batch);
        });
        assertTrue(turned[0] > 10, "pages must keep turning during the measurement: " + turned[0]);
        assertTrue(intro.state() != IntroScreen.State.DONE, "the story must still be running at the end");
        System.out.printf("ALLOCATION %s with the skip button, instant text %s: %.1f B/frame in all, %.1f of it the harness's input proxy, %d frames with a leaf in flight%n",
            name, instant ? "on" : "off", bytes, harnessInput, (int) flown[0]);
        assertWithinBudget(name + ", instant text " + (instant ? "on" : "off") + ", without the harness input proxy", PAGED_INTRO_CEILING, Math.max(0, bytes - harnessInput));
    }

    /**
     * #492 (D138): the touch cluster drawn every frame with a pictogram on the Action and the Ranged button, the Ranged one cycling
     * through its three states (and pressed and idle art) every {@value #GLYPH_FRAMES} frames. No text is built or drawn for the buttons any more
     * (the label's GlyphLayout was a new object per button per frame). The game is the harness's proxy, which returns the glyph without allocating.
     */
    @Test void touchButtonsWithPictograms() {
        TouchControls touch = new TouchControls(harness.assets(), harness.game(), new Viewport() { }, 640, 360, true);
        TouchGlyph[] ranged = {TouchGlyph.THROW, TouchGlyph.FIREBALL, TouchGlyph.EMPTY};
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            harness.rangedGlyph = ranged[i / GLYPH_FRAMES % ranged.length];
            touch.render(batch);
        });
        assertWithinBudget("TouchControls.render with pictograms", TOUCH_BUTTONS_CEILING, bytes);
    }

    /**
     * #496 (D139): the touch tutorial fed and drawn every frame, through its three steps in turn (the stick hand dragging right, the hand pushing up, the pulsing ring),
     * with the cluster itself. The harness's proxies allocate on every call (the argument arrays of {@code isTouched} and {@code coachSignals}, the boxed delta time),
     * so those calls are measured beside it in pairs of windows and subtracted ({@link #PROXY_PAIRS}).
     */
    @Test void touchCoachFedAndDrawnEveryFrame() {
        TouchControls[] touch = new TouchControls[1];
        TouchCoach.Signals scratch = new TouchCoach.Signals();
        for (TouchCoach.Step step : TouchCoach.Step.values()) {   // each on its own, so what one step allocates is not spread over three
            int[] shown = new int[1];
            harness.coachSignals = out -> {
                out.zone(step);
                out.heroX = COACH_HERO_X;
                out.leverInReach = step == TouchCoach.Step.STICK_UP;
                out.carrying = step == TouchCoach.Step.RANGED;
            };
            double extra = AllocationProbe.medianPairedDifference(PROXY_PAIRS, PROXY_WINDOW_FRAMES,
                () -> touch[0] = new TouchControls(harness.assets(), harness.game(), new Viewport() { }, 640, 360, true), i -> {
                    touch[0].update(true);
                    touch[0].render(batch);
                    if (touch[0].coach().step() == step) shown[0]++;
                }, () -> { }, i -> {
                    for (int pointer = 0; pointer < TOUCH_POINTERS; pointer++) com.badlogic.gdx.Gdx.input.isTouched(pointer);
                    com.badlogic.gdx.Gdx.graphics.getDeltaTime();
                    harness.game().coachSignals(scratch);
                    harness.game().leftHanded();
                });
            assertTrue(shown[0] > PROXY_PAIRS * PROXY_WINDOW_FRAMES / 2, step + " must be on screen during the measurement: " + shown[0]);
            assertWithinBudget("TouchControls.update and render with the touch coach at " + step + ", without the harness proxies", TOUCH_COACH_CEILING, extra);
        }
    }

    /**
     * #493 (D140): the portrait rotate prompt drawn every frame, alternating the menu pass ({@code renderStrip}) and play ({@code render}, with the cluster), with the
     * loop clock swept through the whole turn (phone rotated, arrow mirrored on the way back). The two viewport applications each pass makes go through the harness's GL and
     * graphics proxies, which allocate on every call (argument arrays, boxed ints), so those calls are measured alone and subtracted.
     */
    @Test void rotatePromptDrawnEveryFrame() {
        Assets stub = new Assets() {
            @Override public BitmapFont font(int size) { return new MetricsFont(size); }
            @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new TextureRegion(); }
        };
        com.jlogicsoftware.kimeria.ui.TouchLayout layout = new com.jlogicsoftware.kimeria.ui.TouchLayout(640, 360);
        layout.update(390, 844, true);
        assertTrue(layout.portrait());
        com.badlogic.gdx.utils.viewport.ScreenViewport view = new com.badlogic.gdx.utils.viewport.ScreenViewport();
        TouchControls touch = new TouchControls(stub, harness.game(), view, 640, 360, true);
        touch.setLayout(layout);
        double harnessCalls = AllocationProbe.bytesPerFrame(i -> {
            layout.controlsViewport().apply();
            view.apply();
            harness.game().language();
            harness.game().leftHanded();
        });
        int[] drawn = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            touch.setPromptClock(i / 60f % com.jlogicsoftware.kimeria.ui.RotatePrompt.CYCLE);
            if (i % 2 == 0) touch.renderStrip(batch, false); else touch.render(batch);
            if (batch.rotatedCount() >= 2) drawn[0]++;
            batch.resetCounts();
        });
        System.out.printf("ALLOCATION rotate prompt drawn: %.1f B/frame in all, %.1f of it the harness's proxies, drawn in %d of %d frames%n", bytes, harnessCalls, drawn[0],
            AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES);
        assertEquals(AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES, drawn[0], "the pictogram's two parts are drawn in every frame");
        assertWithinBudget("TouchControls.renderStrip and render with the rotate prompt, without the harness proxies", ROTATE_PROMPT_CEILING, Math.max(0, bytes - harnessCalls));
    }

    /** The debug FPS text asked for every frame while the rate changes every {@value #FPS_CHANGE_FRAMES} frames. */
    @Test void fpsLabelText() {
        FpsLabel label = new FpsLabel();
        int[] length = new int[1];
        double bytes = AllocationProbe.bytesPerFrame(i -> length[0] += label.text(FPS_SHOWN + i / FPS_CHANGE_FRAMES % 3).length());
        assertTrue(length[0] > 0);
        assertWithinBudget("FpsLabel", FPS_LABEL_CEILING, bytes);
    }

    /** The level and room label (#869, D208): its text asked for every frame while the room changes every {@value #ROOM_LABEL_CHANGE_FRAMES} frames (10 s: no room is crossed faster, D19), and drawn through the overlay each frame. Measured 0.2 B/frame with two room changes in the window (2026-12-06); both text forms and their layouts are used once before the window, as the JVM links a string-concatenation call site and grows the glyph pools on first use. */
    @Test void roomLabelTextAndDraw() {
        harness.font = new MetricsFont(FontSizes.LABEL);
        RoomLabel label = new RoomLabel();
        Overlay overlay = new Overlay(harness.assets(), 640, 360, null);
        int[] length = new int[1];
        // The JVM links each string-concatenation call site on its first use, a one-off of tens of kilobytes: use both forms (a room, a side room) first.
        for (int room = 0; room < 3; room++) {
            String text = label.text("forest-2", room + 1, room == 2);
            length[0] += text.length();
            overlay.beginFrame(); overlay.topCenter(text, 320f, Hud.ROOM_LABEL_TOP); overlay.flushText(batch);
            overlay.beginFrame(); overlay.topCenter(label.scene(text, RoomLabel.CHAPTER), 320f, Hud.ROOM_LABEL_TOP); overlay.flushText(batch);
        }
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int room = i / ROOM_LABEL_CHANGE_FRAMES % 3;
            String text = label.text("forest-2", room + 1, room == 2);
            length[0] += text.length();
            overlay.beginFrame();
            overlay.topCenter(text, 320f, Hud.ROOM_LABEL_TOP);
            overlay.flushText(batch);
        });
        assertTrue(length[0] > 0);
        assertWithinBudget("RoomLabel text and Overlay.topCenter", FPS_LABEL_CEILING, bytes);
        double scene = AllocationProbe.bytesPerFrame(i -> { // a scene's code (#1222): a scene lasts longer than a room is crossed in
            int room = i / ROOM_LABEL_CHANGE_FRAMES % 3;
            overlay.beginFrame();
            overlay.topCenter(label.scene(label.text("forest-2", room + 1, room == 2), RoomLabel.CHAPTER), 320f, Hud.ROOM_LABEL_TOP);
            overlay.flushText(batch);
        });
        assertWithinBudget("RoomLabel scene code and Overlay.topCenter", FPS_LABEL_CEILING, scene);
    }
    static final int ROOM_LABEL_CHANGE_FRAMES = 600;

    /** A pad that is connected and disconnected every {@value #GAMEPAD_SWAP_FRAMES} frames, polled each frame (the button array is sized on each swap). */
    @Test void gamepadPollingAcrossReconnects() {
        ControllerMapping mapping = new ControllerMapping(0, 1, 2, 3, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15) { };
        Controller pad = new FakePad(mapping);
        boolean[] connected = new boolean[1];
        GamepadInput input = new GamepadInput() {
            @Override protected Controller controller() { return connected[0] ? pad : null; }
        };
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            connected[0] = i / GAMEPAD_SWAP_FRAMES % 2 == 0;
            input.update(false);
        });
        assertWithinBudget("GamepadInput.update", GAMEPAD_CEILING, bytes);
    }

    /** A pad as a plain class (a {@link Proxy} would allocate argument arrays on every call and drown the measurement). */
    private static final class FakePad implements Controller {
        private final ControllerMapping mapping;
        FakePad(ControllerMapping mapping) { this.mapping = mapping; }
        @Override public boolean getButton(int buttonCode) { return false; }
        @Override public float getAxis(int axisCode) { return 0; }
        @Override public String getName() { return "fake"; }
        @Override public String getUniqueId() { return "fake"; }
        @Override public int getMinButtonIndex() { return 0; }
        @Override public int getMaxButtonIndex() { return GAMEPAD_BUTTONS - 1; }
        @Override public int getAxisCount() { return 4; }
        @Override public boolean isConnected() { return true; }
        @Override public boolean canVibrate() { return false; }
        @Override public boolean isVibrating() { return false; }
        @Override public void startVibration(int duration, float strength) { }
        @Override public void cancelVibration() { }
        @Override public boolean supportsPlayerIndex() { return false; }
        @Override public int getPlayerIndex() { return 0; }
        @Override public void setPlayerIndex(int index) { }
        @Override public ControllerMapping getMapping() { return mapping; }
        @Override public com.badlogic.gdx.controllers.ControllerPowerLevel getPowerLevel() { return null; }
        @Override public void addListener(com.badlogic.gdx.controllers.ControllerListener listener) { }
        @Override public void removeListener(com.badlogic.gdx.controllers.ControllerListener listener) { }
    }

    /** The menu fireflies: the loops of {@code MenuBackdrop.update} (its fog needs a GPU shader, so only the update is measured). */
    @Test void menuBackdropUpdate() {
        MenuBackdrop backdrop = new MenuBackdrop();
        double bytes = AllocationProbe.bytesPerFrame(i -> backdrop.update(STEP));
        assertWithinBudget("MenuBackdrop.update", MENU_BACKDROP_CEILING, bytes);
    }

    @Test void loadingScene() {
        // The noop batch never reads the texture: only the scene hands it on.
        LoadingScene scene = new LoadingScene(null, new BookCover(new TextureRegion()));
        scene.setTitle(LoadingScene.titleBlock(new MetricsFont(FontSizes.TITLE), "Edgard in Kimeria"));
        double bytes = AllocationProbe.bytesPerFrame(i -> scene.draw(batch, Math.abs(((i % 240) - 120) / 120f)));
        assertWithinBudget("loading scene", LOADING_SCENE_CEILING, bytes);
    }

    /** #903: the leaf that turns when a menu page opens another or is returned to, drawn over the page; a new turn starts as one ends. */
    @Test void menuPageTurn() {
        BookPage page = new BookPage(harness.assets());
        boolean[] back = {false};
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (!page.turning()) {
                if (back[0] = !back[0]) page.startTurnBack(); else page.startTurn();
            }
            page.draw(batch);
            page.drawTurn(batch);
            page.update(STEP);
        });
        assertWithinBudget("menu page turn", MENU_FRAME_CEILING, bytes);
    }

    /**
     * A whole menu frame (#464) as {@code KimeriaGame.render} makes it on every screen drawn by {@code Overlay}: the real
     * menus of a desktop build, {@code beginFrame}, {@code renderOverlay} (input read, mouse unprojected through a real
     * viewport, the book with its title, text and rows (the pause menu's too), the arms, the hint, the Controls table, the
     * closed book of the web start screen), the FPS counter and
     * {@code flushText} with the shipped font metrics. The cursor moves to another row and the selection steps down every
     * frame. The first frame of a screen lays its text out (an event, in the warm-up). The fog and the fireflies are not in
     * the number: {@link #menuBackdropUpdate} measures the fireflies' update; the fog needs a GPU shader.
     */
    /** D178: what a running level's touch areas cost a frame on a host that takes them (the Android app), nothing changing. */
    @Test void touchAreasFrame() throws Exception {
        int[] reports = {0};
        DisplayControl host = new DisplayControl() {
            @Override public boolean available() { return false; }
            @Override public boolean active() { return true; }
            @Override public void toggle() { }
            @Override public void setTouchAreas(int[] rects, int count) { reports[0]++; }
        };
        KimeriaGame game = new KimeriaGame(true, false, host);
        TouchControls controls = new TouchControls(harness.assets(), game, null, 640, 360, true);
        TouchLayout layout = new TouchLayout(640, 360);
        layout.update(2424, 1080, true);
        controls.setLayout(layout);
        set(game, "touchControls", controls);
        Field state = KimeriaGame.class.getDeclaredField("uiState");
        state.setAccessible(true);
        for (Object value : state.getType().getEnumConstants()) if (value.toString().equals("PLAYING")) state.set(game, value);
        double bytes = AllocationProbe.bytesPerFrame(i -> game.updateTouchAreas());
        assertWithinBudget("touch areas", TOUCH_AREAS_CEILING, bytes);
        assertEquals(1, reports[0], "the host hears of the areas once");
    }

    /**
     * The video modes (#905) with a palette, the CRT look and the fullest text treatment on: the real scene pass of
     * {@code KimeriaGame} (buffer, the picture behind a menu: book, cover or fog and fireflies, {@code screen_effects.frag}) and the text
     * pass with {@code ui_filter.frag}, through a real {@code SpriteBatch} on a GL that does nothing and allocates nothing. The palette
     * changes every frame, so both the four- and the sixteen-colour upload are in the figure. The world itself is the level scenes' cost.
     * Measured 0.1, 0.1 and 0.1 B/frame in 3 isolated runs (2026-12-09, #905).
     */
    @Test void videoModes() throws Exception {
        Gdx.graphics = new MockGraphics() { // 3 backbuffer pixels per logical pixel: the CRT mask is on
            @Override public int getWidth() { return 1920; }
            @Override public int getHeight() { return 1080; }
            @Override public int getBackBufferWidth() { return 1920; }
            @Override public int getBackBufferHeight() { return 1080; }
        };
        Gdx.app = (Application) Proxy.newProxyInstance(Application.class.getClassLoader(), new Class<?>[]{Application.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "getType" -> Application.ApplicationType.Desktop;
                case "hashCode" -> System.identityHashCode(proxy); // libGDX keys its managed textures by the application
                case "equals" -> proxy == args[0];
                default -> null;
            });
        Gdx.gl = Gdx.gl20 = new StubGL20();
        Shaders.dispose();
        SoftDot.dispose();
        KimeriaGame game = new KimeriaGame();
        SpriteBatch sprites = new SpriteBatch();
        OrthographicCamera camera = new OrthographicCamera();
        camera.setToOrtho(true, 640, 360);
        PlayfieldViewport viewport = new PlayfieldViewport(640, 360, camera);
        viewport.update(1920, 1080, true);
        set(game, "batch", sprites);
        set(game, "screenCamera", camera);
        set(game, "camera", camera);
        set(game, "uiViewport", viewport);
        set(game, "menuBackdrop", new MenuBackdrop());
        // The picture behind a menu: the open book, the closed one of the web start screen, or the fog of the loading screen (#903).
        TextureRegion art = new TextureRegion(Shaders.whiteQuad());
        Assets pages = new Assets() {
            @Override public TextureRegion region(String path, float x, float y, float w, float h) { return art; }
        };
        set(game, "bookPage", new BookPage(pages));
        set(game, "bookCover", new BookCover(pages));
        Field screen = KimeriaGame.class.getDeclaredField("uiState");
        screen.setAccessible(true);
        Object[] screens = new Object[3];
        String[] names = {"MAIN_MENU", "WEB_START", "LOADING"};
        for (Object value : screen.getType().getEnumConstants())
            for (int i = 0; i < names.length; i++) if (value.toString().equals(names[i])) screens[i] = value;
        VideoPalette[] palettes = {VideoPalette.CGA_1, VideoPalette.CGA_2, VideoPalette.CGA_3, VideoPalette.COLOURS_16,
            VideoPalette.ZX_SPECTRUM};
        try {
            int[] filtered = {0};
            double bytes = AllocationProbe.bytesPerFrame(i -> {
                VideoFilter.set(palettes[i % palettes.length], true, VideoText.FULL);
                if (!game.videoScene()) return;
                try {
                    screen.set(game, screens[i % screens.length]);
                } catch (IllegalAccessException impossible) {
                    throw new AssertionError(impossible);
                }
                game.renderPostProcessedScene(null, true);
                sprites.begin();
                ShaderProgram text = game.beginVideoUi(viewport.getScreenX(), viewport.getScreenY());
                sprites.draw(Shaders.whiteQuad(), 0, 0, 12, 12);
                if (text != null) {
                    filtered[0]++;
                    sprites.setShader(null);
                }
                sprites.end();
            });
            assertWithinBudget("video modes", VIDEO_MODES_CEILING, bytes);
            assertEquals(AllocationProbe.WARMUP_FRAMES + AllocationProbe.MEASURED_FRAMES, filtered[0], "every frame took both passes");
            // The pause (D326): the drawing going to its leaf and back, with the page filtered and not; the room in it is the level scenes' cost.
            PauseBook pause = new PauseBook();
            set(game, "pauseBook", pause);
            pause.open(false);
            double paused = AllocationProbe.bytesPerFrame(i -> {
                VideoFilter.set(palettes[i % palettes.length], true, VideoText.FULL);
                if (i % 2 == 0) VideoFilter.set(VideoPalette.OFF, false, VideoText.OFF);
                if (pause.still()) pause.close();
                else if (pause.update(STEP)) pause.open(false);
                game.renderPausePage();
            });
            assertWithinBudget("pause page", VIDEO_MODES_CEILING, paused);
        } finally {
            VideoFilter.set(VideoPalette.OFF, false, VideoText.OFF);
            sprites.dispose();
        }
    }

    @Test void menuFrame() throws Exception {
        MenuCursor cursor = new MenuCursor();
        Gdx.input = cursor;
        Gdx.graphics = new MockGraphics() { // the camera flips the cursor's y about the window height; the mock's own is 0
            @Override public int getWidth() { return 640; }
            @Override public int getHeight() { return 360; }
        };
        Gdx.app = (Application) Proxy.newProxyInstance(Application.class.getClassLoader(), new Class<?>[]{Application.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "getType" -> Application.ApplicationType.Desktop;
                case "hashCode" -> System.identityHashCode(proxy); // libGDX keys its managed textures by the application
                case "equals" -> proxy == args[0];
                default -> null;
            });
        KimeriaGame game = new KimeriaGame();
        Assets assets = new Assets() {
            private final IntMap<BitmapFont> fonts = new IntMap<>();
            @Override public BitmapFont font(int size) {
                if (!fonts.containsKey(size)) fonts.put(size, new MetricsFont(size));
                return fonts.get(size);
            }
            @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new TextureRegion(); }
        };
        OrthographicCamera camera = new OrthographicCamera();
        camera.setToOrtho(true, 640, 360);
        PlayfieldViewport viewport = new PlayfieldViewport(640, 360, camera);
        viewport.setScreenBounds(0, 0, 640, 360);
        Overlay overlay = new Overlay(assets, 640, 360, new KimeriaArms(assets));
        SavedProgress progress = new SavedProgress(null, 3);
        progress.save(1); // Continue is shown
        set(game, "assets", assets);
        set(game, "uiViewport", viewport);
        set(game, "touchControls", new TouchControls(assets, game, viewport, 640, 360, false));
        set(game, "overlay", overlay);
        set(game, "controlsView", new ControlsView(assets, overlay));
        set(game, "bookPage", new BookPage(assets));
        set(game, "bookCover", new BookCover(assets));
        set(game, "arms", new KimeriaArms(assets));
        set(game, "gamepad", new GamepadInput() {
            @Override protected Controller controller() { return null; }
        });
        set(game, "settings", new Settings(null));
        set(game, "savedProgress", progress);
        set(game, "playSounds", false);
        set(game, "language", Language.UKRAINIAN);
        Method build = KimeriaGame.class.getDeclaredMethod("buildMenus");
        build.setAccessible(true);
        build.invoke(game);
        int[] hovers = {0};
        set(game, "hoverSound", (Runnable) () -> hovers[0]++); // counts the cursor pulling the selection onto a button
        Vector2 unprojected = new Vector2();
        Field state = KimeriaGame.class.getDeclaredField("uiState");
        state.setAccessible(true);

        String[][] screens = {{"WEB_START", "webStartMenu"}, {"MAIN_MENU", "mainMenu"}, {"CONFIRM_NEW_GAME", "confirmNewGameMenu"},
            {"ABOUT", "aboutMenu"}, {"OPTIONS", "optionsMenu"}, {"VIDEO", "videoMenu"}, {"AUDIO", "audioMenu"}, {"CONTROLS", "controlsMenu"}, {"ASSIST", "assistMenu"},
            {"PAUSED", "pauseMenu"}, {"LOADING", null}};
        for (String[] screen : screens) {
            for (Object value : state.getType().getEnumConstants()) if (value.toString().equals(screen[0])) state.set(game, value);
            Menu menu = null;
            if (screen[1] != null) {
                Field field = KimeriaGame.class.getDeclaredField(screen[1]);
                field.setAccessible(true);
                menu = (Menu) field.get(game);
            }
            Menu shown = menu;
            String name = "menu frame " + screen[0];
            hovers[0] = 0;
            double bytes = AllocationProbe.bytesPerFrame(i -> {
                cursor.y = MENU_CURSOR_TOP + (i % MENU_CURSOR_STEPS) * MENU_CURSOR_STEP;
                if (shown != null) shown.moveSelection(1);
                overlay.beginFrame();
                game.renderOverlay(batch, true);
                overlay.topRight("60 FPS", 630, 4);
                overlay.flushText(batch);
            });
            assertWithinBudget(name, MENU_FRAME_CEILING, bytes);
            // The web start screen and About (#901) have one button and no hover blip (it is always the selected one); loading has no buttons.
            if (shown != null && !screen[0].equals("WEB_START") && !screen[0].equals("ABOUT")) assertTrue(hovers[0] > 0, name + ": the cursor never reached a button");
            assertEquals(cursor.y, viewport.unproject(unprojected.set(cursor.getX(), cursor.getY())).y, 0.5f, name + ": cursor mapping");
        }
        // D217: a leaf turning between Options and Controls, the words of both pages on it and under it.
        Gdx.graphics = new MockGraphics() {
            @Override public int getWidth() { return 640; }
            @Override public int getHeight() { return 360; }
            @Override public int getBackBufferWidth() { return 640; }
            @Override public int getBackBufferHeight() { return 360; }
        };
        Gdx.gl = Gdx.gl20 = new StubGL20();
        overlay.setViewport(viewport);
        BookPage book = new BookPage(assets);
        set(game, "bookPage", book);
        Method open = KimeriaGame.class.getDeclaredMethod("turnTo", state.getType(), boolean.class);
        open.setAccessible(true);
        for (String page : new String[]{"OPTIONS", "CONTROLS"})
            for (Object value : state.getType().getEnumConstants()) if (value.toString().equals(page)) open.invoke(game, value, false);
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (!book.turning()) book.startTurn();
            overlay.beginFrame();
            game.renderOverlay(batch, true);
            overlay.flushText(batch);
            book.update(STEP);
        });
        assertWithinBudget("menu frame with a turning leaf", MENU_FRAME_CEILING, bytes);
        harness.font = assets.font(12);
        set(game, "hud", new Hud(harness.assets(), harness.game(), 640, 360));
        set(game, "devKeysShown", true); // #1291: the list of the debug keys, as the last thing a frame draws
        bytes = AllocationProbe.bytesPerFrame(i -> game.renderDevKeys(batch));
        assertWithinBudget("debug key list", DEV_KEY_LIST_CEILING, bytes);
        DevKeyList list = new DevKeyList(640); // under a zone message, whose place on the screen moves with the camera
        bytes = AllocationProbe.bytesPerFrame(i -> list.render(batch, overlay, DevKeyList.TOP + i % 60, false, false));
        assertWithinBudget("debug key list moving", DEV_KEY_LIST_CEILING, bytes);
    }

    /** A mouse resting at the middle of the screen at height {@link #y}; every other input is idle. Allocates nothing. */
    private static final class MenuCursor extends MockInput {
        int y;
        /** Left and Right pressed in turn, so that the pages on both leaves cross between them every frame (D217). */
        private boolean right;
        @Override public boolean isKeyJustPressed(int key) {
            if (key == com.badlogic.gdx.Input.Keys.LEFT) return !(right = !right); // asked first, once a frame
            return key == com.badlogic.gdx.Input.Keys.RIGHT && right;
        }
        @Override public int getX() { return MENU_CURSOR_X; }
        @Override public int getY() { return y; }
    }

    private static void set(KimeriaGame game, String name, Object value) throws Exception {
        Field field = KimeriaGame.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(game, value);
    }
}
