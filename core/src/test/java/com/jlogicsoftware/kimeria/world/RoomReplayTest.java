package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.ArtifactInventory;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.effects.RoomRippleFx;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.items.Bomb;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.input.GamepadInput;
import com.jlogicsoftware.kimeria.ui.TouchControls;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import com.jlogicsoftware.kimeria.testsupport.EscalatorStretch;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Executable route measurements for #70; the protocol and routes live in docs/ROOMS.md. */
class RoomReplayTest {
    private static final float REAL_STEP = 1f / 60f;
    /** Hero x (frame position) of the take-off over the false honey fungus (D63, cloud x 1688..1712) for a route that walks the floor: body right edge 43 px short of the cloud. A route that flies over it on the falling platform (first pass) needs none. */
    private static final float FUNGUS_JUMP = 1616;
    /**
     * Hero x of the take-off over the exploding root (x 2144): body right edge about 31 px short of it. Since D170 (accepted by the
     * author on 2026-11-30) walking through the lit root is a death, so every canopy route jumps it.
     */
    private static final float ROOT_JUMP = 2082;
    private static final float REQUIRED_LIMIT = 20f;
    private static final float COLLECTION_LIMIT = 30f;
    /**
     * #553, #606, D123: the pauses of a room change (before the fade, where the leaving ripple plays, and after it, where the entering one
     * does) are part of the replay of a room, so every route is measured to the exit plus both. They are the constants the game uses, so a
     * longer pause fails here first.
     */
    private static final float PAUSE = RoomRippleFx.LEAVE_HOLD_SECONDS + RoomRippleFx.ARRIVE_HOLD_SECONDS;

    /** Records the measured time (printed as {@code REPLAY}, copied into D123) and asserts it with the pause added against the budget. */
    private static void within(String route, float seconds, float limit) {
        System.out.printf(java.util.Locale.ROOT, "REPLAY %s: %.2f s to the exit, %.2f s with the ripple pauses, limit %.0f s%n", route, seconds, seconds + PAUSE, limit);
        assertTrue(seconds + PAUSE <= limit, route + " replay budget exceeded with the ripple pauses");
    }

    private final Set<Integer> held = new HashSet<>(), pressed = new HashSet<>();
    private float timeScale = 1f;
    private int coins;
    private final ArtifactInventory artifacts = new ArtifactInventory();
    private TouchControls touch;
    private final GamepadInput pad = new GamepadInput();
    private final TrapWarnings warnings = new TrapWarnings(); // assist stays off
    private final Assets assets = new Assets() {
        @Override public TextureRegion region(String path, float x, float y, float w, float h) {
            return new TextureRegion();
        }
        @Override public BitmapFont font(int size) { return null; } // no rendering
    };
    private final GameContext game = (GameContext) Proxy.newProxyInstance(
        GameContext.class.getClassLoader(), new Class<?>[]{GameContext.class}, (proxy, method, args) -> switch (method.getName()) {
            case "logicalResolution" -> new Vector2(640, 360);
            case "trapWarnings" -> warnings;
            case "gamepad" -> pad;
            case "touch" -> touch;
            case "isGameStarted" -> true;
            case "setNormalTime" -> { timeScale = 1f; yield null; }
            case "setTimeScale" -> { timeScale = (float) args[0]; yield null; }
            case "spendCoins" -> { coins -= (int) args[0]; yield null; }
            case "addCoin" -> { coins++; yield null; }
            case "coinsCollected" -> coins;
            case "artifacts" -> artifacts;
            // Invulnerability and sound are off; camera callbacks do not affect physics.
            default -> method.getReturnType() == boolean.class ? false : null;
        });

    private Application previousApp;
    private Graphics previousGraphics;
    private Input previousInput;
    private Files previousFiles;

    @BeforeEach void setUp() {
        previousApp = Gdx.app; previousGraphics = Gdx.graphics;
        previousInput = Gdx.input; previousFiles = Gdx.files;
        GdxNativesLoader.load();
        Gdx.files = new HeadlessFiles();
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[]{Input.class}, (proxy, method, args) -> switch (method.getName()) {
            case "isKeyPressed" -> held.contains((int) args[0]);
            case "isKeyJustPressed" -> pressed.contains((int) args[0]);
            default -> method.getReturnType() == boolean.class ? false : method.getReturnType() == int.class ? 0 : null;
        });
        Gdx.graphics = (Graphics) Proxy.newProxyInstance(Graphics.class.getClassLoader(), new Class<?>[]{Graphics.class},
            (proxy, method, args) -> method.getName().equals("getDeltaTime") ? REAL_STEP : null);
        Gdx.app = (Application) Proxy.newProxyInstance(Application.class.getClassLoader(), new Class<?>[]{Application.class},
            (proxy, method, args) -> method.getName().equals("getType") ? Application.ApplicationType.HeadlessDesktop : null);
        touch = new TouchControls(assets, game, null, 640, 360);
    }

    @AfterEach void restoreGlobals() {
        Gdx.app = previousApp; Gdx.graphics = previousGraphics;
        Gdx.input = previousInput; Gdx.files = previousFiles;
    }

    /**
     * #260 (D58), split under #500 (D110), widened to 1120 px under #973 (D271): the trap course, x 640-1760. The hero's x (box left) at each take-off: 823, 943 and 1183 over the three
     * bumps (body right 852, 972, 1212), 1473 leaves the pit lip for the log, 1585 leaves the log.
     */
    @Test void singleRoomSecondLevelRequiredRouteFitsTwentySeconds() {
        assertEquals(TRAPS_S, measure("forest-1-traps", 3, new float[]{823, 943, 1183, 1473, 1585}), PIN_MARGIN, "the card's beat time (D105)");
    }
    /** #500 (D110), widened to 1072 px at the end of the map under #973 (D271): the room's x 125 and 260 hop the falling platforms and the step block, then the three ledges and the stump's hop (`EscalatorStretch.JUMPS`, absolute x); the lever and the wall are worked by the shared route. */
    @Test void forestOneEscalatorsRoomRequiredRouteFitsTwentySeconds() {
        assertEquals(ESCALATORS_S, measure("forest-1-escalators", 2, EscalatorStretch.JUMPS), PIN_MARGIN, "the card's beat time (D105)");
    }
    /** #375, reworked under #500 (D105): the RedMob held behind a log, a falling branch, an exploding stump, then the refill; the route jumps the log, coming down on the mob, pit one (#946), pit two, the ledge and the stump (D271, #973: `Forest1MobTest.JUMPS`). */
    @Test void forestOneMobRoomRequiredRouteFitsTwentySeconds() {
        assertEquals(MOB_S, measure("forest-1-mob", 0, Forest1MobTest.JUMPS), PIN_MARGIN, "the card's beat time (D105)");
    }
    /** D128: the leg-hold is beat 3 and a death at its teeth replays about 3.3 s, well inside D105's 6 s for a first meeting that is not among the first two beats. */
    @Test void theLegHoldRetryIsAboutThreeSeconds() {
        legHoldArrival = -1;
        measure("forest-entry", 0, ENTRY_JUMPS);
        assertEquals(3.25f, legHoldArrival, 0.1f, "the card's retry (first reached at " + legHoldArrival + " s)");
    }

    /** #852: the leg-hold is beat 3 of the gate room, the most expensive death on its route: it replays from the room's start to where the mastered hero stands short of the teeth. */
    @Test void theGateRoomLegHoldRetryIsPinned() {
        legHoldArrival = -1;
        measure("forest-gate", 11, GATE_JUMPS);
        assertEquals(GATE_LEGHOLD_ARRIVAL_S, legHoldArrival, 0.1f, "the card's retry (first reached at " + legHoldArrival + " s)");
    }

    /**
     * D180 (#716): no jump over pit 2 (x 560-608) can meet a monster. Bat 43 is gone, and over 40 s no monster of the room comes as far
     * as the last beat's side of the room: all of them stay short of x 496, where the leg-hold and then the pit begin.
     */
    @Test void noMonsterReachesTheSecondPitOrTheFloorBehindIt() {
        Level level = new Level(assets, game, player(), "forest-2", Rectangle::new);
        var room = level.roomLayout.rooms.get(0).bounds();
        for (int frame = 0; frame < 60 * 40; frame++) {
            level.update(REAL_STEP);
            for (var object : level.objects) if (object instanceof Enemy<?> enemy) {
                Rectangle b = enemy.hitboxBounds();
                if (b.x < room.x + room.width) assertTrue(b.x + b.width <= 496f, enemy.getClass().getSimpleName() + " reaches x " + (b.x + b.width));
            }
        }
    }

    @Test void forestEntryAsksForItsJumps() {
        measure("forest-entry", 0, ENTRY_JUMPS);
        assertEquals(4, jumpCounts("forest-entry")[0], "jumps of the mastered route (D271)");
        assertEquals(2, jumpCounts("forest-entry")[1], "the chain of required jumps beside a threat (D271)");
    }

    @Test void forestEntryRequiredRouteFitsTwentySeconds() {
        assertEquals(ENTRY_S, measure("forest-entry", 0, ENTRY_JUMPS), PIN_MARGIN, "the card's beat time (D105)");
    }
    /** #376, #545 (D116): the wall room split off forest-entry at x 736; the route climbs the tree and leaps on to the second wall (ForestWallsRoute), no wall jump. */
    @Test void forestWallsRequiredRouteFitsTwentySeconds() {
        assertEquals(WALLS_S, measure("forest-walls", 1, WALLS_JUMPS), PIN_MARGIN, "the card's beat time (D105)");
    }
    /** #366: wait short of each fissure until a jet ends; jump on to the branch through the second jet and on to the ledge. */
    @Test void forestWallsAsksForItsJumps() {
        measure("forest-walls", 1, WALLS_JUMPS);
        assertEquals(4, jumpCounts("forest-walls")[0], "jumps of the mastered route (D271)");
        assertEquals(4, jumpCounts("forest-walls")[1], "the chain of required jumps beside a threat (D271)");
    }

    @Test void forestFissureAsksForItsJumps() {
        measure("forest-fissure", 2, new float[]{});
        assertEquals(4, jumpCounts("forest-fissure")[0], "jumps of the mastered route (D271)");
        assertEquals(2, jumpCounts("forest-fissure")[1], "the chain of required jumps beside a threat (D271)");
    }

    @Test void forestHollowAsksForItsJumps() {
        measure("forest-hollow", 6, new float[]{});
        assertEquals(4, jumpCounts("forest-hollow")[0], "jumps of the mastered route (D271)");
        assertEquals(2, jumpCounts("forest-hollow")[1], "the chain of required jumps beside a threat (D271)");
    }

    @Test void forestFissureRequiredRouteFitsTwentySeconds() {
        assertEquals(FISSURE_S, measure("forest-fissure", 2, new float[]{}), PIN_MARGIN, "the card's beat time (D105)");
    }
    /** #331 (D115, D165): jump the thorn root and the trunk, wait on the branch until the wolf bays, step off, dodge its bite, strike it, jump the second thorn root to the exit. */
    @Test void forestGladeRequiredRouteFitsTwentySeconds() {
        assertEquals(GLADE_S, measure("forest-glade", 1, new float[]{}), PIN_MARGIN, "the card's beat time (D105)");
    }
    /** #330: jump the thorn root, walk under the ledge the flying beetle flies over and out of its blast's reach, past the falling stone. */
    @Test void forestRoostRequiredRouteFitsTwentySeconds() {
        assertEquals(ROOST_S, measure("forest-roost", 4, ROOST_JUMPS), PIN_MARGIN, "the card's beat time (D105)");
    }
    @Test void forestHollowRequiredRouteFitsTwentySeconds() {
        assertEquals(HOLLOW_S, measure("forest-hollow", 6, new float[]{}), PIN_MARGIN, "the card's beat time (D105)");
    }
    /** #525 (D158, D165): watch the wolf leap its mounds from the ledge, step off as it bays, dodge and strike it, cross the mounds and both thorns. */
    @Test void forestRidgeRequiredRouteFitsTwentySeconds() {
        assertEquals(RIDGE_S, measure("forest-ridge", 4, new float[]{}), PIN_MARGIN, "the card's beat time (D105)");
    }
    /** #855 (D205): the thorn roots jumped, the burls and the swarm waited for, the snail's gob and the leg-hold jumped, the wolf and the spider answered; the decoy is never touched (ForestCopseRoute). */
    @Test void forestCopseRequiredRouteFitsTwentySeconds() {
        assertEquals(COPSE_S, measure("forest-copse", 7, new float[]{}), PIN_MARGIN, "the card's beat time (D105)");
    }

    /** #852 (D206): jump the thorn root, beat the RedMob, stand short of the leg-hold until it snaps empty and walk over it shut, pull the lever (the shared route holds Up beside it) and walk to the portal, which is live a second after the pull. */
    @Test void forestGateAsksForItsJumps() {
        measure("forest-gate", 11, GATE_JUMPS);
        assertEquals(4, jumpCounts("forest-gate")[0], "jumps of the mastered route (D271)");
        assertEquals(2, jumpCounts("forest-gate")[1], "the chain of required jumps beside a threat (D271)");
    }

    @Test void forestGateRequiredRouteFitsTwentySeconds() {
        assertEquals(GATE_S, measure("forest-gate", 11, GATE_JUMPS), PIN_MARGIN, "the card's beat time (D105)");
    }
    @Test void forestCanopyAsksForItsJumps() {
        measure("forest-canopy", 8, new float[]{1290, 1416, FUNGUS_JUMP, ROOT_JUMP});
        assertEquals(4, jumpCounts("forest-canopy")[0], "jumps of the mastered route (D271)");
        assertEquals(2, jumpCounts("forest-canopy")[1], "the chain of required jumps beside a threat (D271)");
    }

    @Test void forestCanopyRequiredRouteFitsTwentySeconds() {
        assertEquals(CANOPY_S, measure("forest-canopy", 8, new float[]{1290, 1416, FUNGUS_JUMP, ROOT_JUMP}), PIN_MARGIN, "the card's beat time (D105)");
    }
    @Test void forestForkRequiredRouteFitsTwentySeconds() {
        assertEquals(FORK_S, measure("forest-fork", 11, new float[]{}), PIN_MARGIN, "the card's beat time (D105)");
    }
    /** The author moved the coins off the linear rooms (#947): six of the forest's seven lie on optional, dangerous ways, the seventh in forest-1-tree. */
    @Test void ofTheLinearRoomsOnlyTheCanopyHoldsACoin() {
        for (String map : java.util.List.of("forest-2", "forest-3")) {
            Level level = new Level(assets, game, player(), map, Rectangle::new);
            for (;;) {
                assertEquals(level.currentRoomName().equals("forest-canopy") ? 1 : 0, coinsIn(level).size(), level.currentRoomName());
                if (!level.hasNextRoom()) break;
                level.enterNextRoom(player());
            }
        }
    }

    private static java.util.List<Collectable> coinsIn(Level level) {
        return level.objects.stream().filter(Collectable.class::isInstance).map(Collectable.class::cast).filter(c -> c.type() == ItemType.COIN).toList();
    }

    /** The mastered hero stops this far short of the leg-hold's teeth when they are not shut (D128). */
    private static final float LEGHOLD_WAIT_PX = 16;
    /** The wait is for a hero on the floor: one on the ledge above (feet at y 240) cannot be seen by the trap and walks on, off the ledge's end. */
    private static final float LEGHOLD_FLOOR_BELOW = 284;
    /** Seconds from the room's start at which the mastered route first stands short of the leg-hold's open teeth: the soonest a death at them can replay from (D105's retry), -1 before it. */
    private float legHoldArrival = -1;
    private static final float[] ENTRY_JUMPS = {80, 225, 540, 645}, WALLS_JUMPS = {}, ROOST_JUMPS = {4554};
    /** #947: the gate room's thorn root is gone, so nothing in it is jumped. */
    private static final float[] GATE_JUMPS = {9420, 9495, 9895, 10070};
    /** #852: seconds from the gate room's start at which the mastered route first stands short of the leg-hold (the card's most expensive retry). */
    private static final float GATE_LEGHOLD_ARRIVAL_S = 4.28f;
    /** Required routes with zero charges, pinned within {@link #PIN_MARGIN}: the room cards' beat times (D105). */
    static final float TRAPS_S = 8.58f, ESCALATORS_S = 8.67f, MOB_S = 8.20f, ENTRY_S = 5.50f, WALLS_S = 6.90f, FISSURE_S = 7.15f, GLADE_S = 10.82f, ROOST_S = 5.45f, HOLLOW_S = 13.52f, RIDGE_S = 10.02f, COPSE_S = 17.25f, GATE_S = 7.50f, CANOPY_S = 8.57f, FORK_S = 16.50f;
    private static final float PIN_MARGIN = 0.1f;
    /** #331: the glade on a collection return, the wolf gone with its body (D101). */
    private static final float GLADE_RETURN_S = 9.13f;
    /** #525: the ridge on a collection return, the wolf gone with its body. */
    private static final float RIDGE_RETURN_S = 8.95f;
    /** #855, #890: the copse on a collection return, its monsters (flying beetle, snail, wolf, swarm, spider) gone; the pit, the step and the leg-hold are still jumped and the stone waited for (pinned, D68). */
    private static final float COPSE_RETURN_S = 15.23f;



    @Test void repeatedCollectionReturnsReachMissedArtifactsWithRealMovementAndCannotFarm() {
        Level level = new Level(assets, game, player(), "forest-3", Rectangle::new);
        while (true) {
            secureCombatAndCoins(level);
            if (level.healerAhead()) break;
            level.enterNextRoom(player());
        }
        level.prepareHealer();
        assertEquals(0, coins, "the linear rooms of forest-3 hold no coin (#947)");
        assertTrue(artifacts.items().isEmpty());
        for (int trip = 0; trip < 3; trip++) {
            level.returnForCollection(player());
            to(level, "forest-glade"); // the rooms of #954 on the way: Forest3NewRoomsTest
            held.clear(); pressed.clear(); timeScale = 1;
            float glade = replay(level, "forest-glade", new float[]{}, true);
            within("glade", glade, COLLECTION_LIMIT);
            assertEquals(GLADE_RETURN_S, glade, 0.1f, "#331: the collection return walks past the wolf's body (pinned, D68)");
            to(level, "forest-ridge"); held.clear(); pressed.clear(); timeScale = 1;
            if (trip == 0) { // D243: the Bat hangs over the ledge, above every jump from the floor; a return takes it with the real controls
                float bat = takeTheBat(level);
                within("bat", bat, COLLECTION_LIMIT);
                level.resetCurrentRoom(player()); // a retry gives it back: it is secured only at the exit
                assertTrue(artifacts.items().isEmpty());
                takeTheBat(level);
                stand(level, level.roomLayout.rooms.get(4).exit());
            } else {
                float ridge = replay(level, "forest-ridge", new float[]{}, true);
                within("ridge", ridge, COLLECTION_LIMIT);
                assertEquals(RIDGE_RETURN_S, ridge, 0.1f, "#525: the collection return walks past the wolf's body (pinned, D68)");
            }
            to(level, "forest-copse"); held.clear(); pressed.clear(); timeScale = 1;
            assertTrue(artifacts.items().stream().anyMatch(p -> p.type() == ItemType.BAT));
            float copse = replay(level, "forest-copse", new float[]{}, true);
            within("copse", copse, COLLECTION_LIMIT);
            assertEquals(COPSE_RETURN_S, copse, 0.1f, "#855, #890: the monsters are gone on a collection return; the burls are waited for and the leg-hold jumped (pinned, D68)");
            takeTheCoinsOfTheSideRoom(level, "forest-copse-den", trip == 0 ? 3 : 0);
            to(level, "forest-fork"); held.clear(); pressed.clear(); timeScale = 1; // the rooms of #954 on the way: Forest3NewRoomsTest
            float fork = replay(level, "forest-fork", new float[]{}, true);
            within("fork", fork, COLLECTION_LIMIT);
            // The Mushroom lies in the side room (D205): the trip is made once, by the den's scripted route (#856); the later trips find it taken.
            if (trip == 0) takeTheMushroomFromTheDen(level);
            takeTheCoinsOfTheSideRoom(level, "forest-fork-den", trip == 0 ? 2 : 0);
            to(level, "forest-brow"); held.clear(); pressed.clear(); timeScale = 1; // the healer stands at its exit
            assertTrue(artifacts.items().stream().anyMatch(p -> p.type() == ItemType.MUSHROOM));
            level.prepareHealer();
            assertEquals(5, coins);
            assertEquals(5, level.forestCoinsSecured());
            assertEquals(2, artifacts.items().size());
            assertFalse(level.canBrew(), "the sixth coin of the price lies in an earlier level (D230, D243)");
        }
        coins++;
        assertTrue(level.canBrew());
        assertTrue(level.brewElixir());
        assertEquals(0, coins);
        assertTrue(artifacts.items().isEmpty());
        assertTrue(artifacts.hasFullSet("forest-3"));
    }

    /** From the ridge's entrance to the Bat over its ledge (D243): the first root jumped, on to the ledge, a jump from its middle; returns the seconds. */
    private float takeTheBat(Level level) {
        Collectable bat = level.objects.stream().filter(Collectable.class::isInstance).map(Collectable.class::cast).filter(c -> c.type() == ItemType.BAT).findFirst().orElseThrow();
        Player hero = level.player;
        boolean rooted = false, ledged = false, hopped = false;
        float[] hurdle = {-340, -234, -124};   // #975: the log, the leg-hold and the log of the entrance, jumped from x relative to ROOM_X
        int hurdled = 0;
        for (int frame = 1; frame <= 60 * COLLECTION_LIMIT; frame++) {
            held.clear(); pressed.clear();
            float x = hero.position.x - ForestRidgeRoute.ROOM_X;
            Rectangle body = hero.hitboxBounds();
            boolean onLedge = hero.isOnGround() && Math.abs(body.y + body.height - ForestRidgeRoute.LEDGE_TOP) < 1;
            hopped |= onLedge && Math.abs(body.x + body.width / 2 - bat.centerX()) <= 4;
            if (hopped) held.add(Input.Keys.J);
            else if (body.x + body.width / 2 < bat.centerX()) held.add(Input.Keys.D);
            else held.add(Input.Keys.A);
            if (hurdled < 3 && hero.isOnGround() && x >= hurdle[hurdled]) { hurdled++; held.add(Input.Keys.J); }
            else if (hurdled == 3 && !rooted && x >= 41) { rooted = true; held.add(Input.Keys.J); }
            else if (rooted && !ledged && hero.isOnGround() && x >= 133) { ledged = true; held.add(Input.Keys.J); }
            level.update(REAL_STEP);
            assertFalse(hero.isGotHit(), "died on the way to the Bat at " + hero.position);
            if (bat.isCollected()) return frame * REAL_STEP;
        }
        return fail("the Bat was never reached, at " + hero.position);
    }

    /** D243: nothing but the ledge reaches the Bat: a jump from any spot of the floor passes under it. */
    @Test void theBatIsOutOfReachOfEveryJumpFromTheRidgesFloor() {
        Level level = new Level(assets, game, player(), "forest-3", Rectangle::new);
        to(level, "forest-ridge");
        for (var o : new java.util.ArrayList<>(level.objects)) if (o instanceof Enemy<?> enemy) enemy.collidedWithActor(true);
        Collectable bat = level.objects.stream().filter(Collectable.class::isInstance).map(Collectable.class::cast).filter(c -> c.type() == ItemType.BAT).findFirst().orElseThrow();
        Player hero = level.player;
        int jumps = 0;
        for (float x = ForestRidgeRoute.LEDGE_LEFT - 76; x <= ForestRidgeRoute.LEDGE_RIGHT + 60; x += 4) for (int key : new int[]{0, Input.Keys.A, Input.Keys.D}) {
            held.clear(); pressed.clear();
            if (hero.isGotHit()) { // the thorn root left of the ledge caught the last jump
                level.resetCurrentRoom(player());
                hero = level.player;
                for (var o : new java.util.ArrayList<>(level.objects)) if (o instanceof Enemy<?> enemy) enemy.collidedWithActor(true);
                bat = level.objects.stream().filter(Collectable.class::isInstance).map(Collectable.class::cast).filter(c -> c.type() == ItemType.BAT).findFirst().orElseThrow();
            }
            hero.position.set(x - Player.BODY_OFFSET_X, 304 - 48);
            hero.velocity().setZero();
            for (int frame = 0; frame < 3; frame++) level.update(REAL_STEP);
            assertTrue(hero.isOnGround(), "on the floor at x " + x);
            boolean landed = false;
            for (int frame = 0; frame < 90 && !landed; frame++) {
                held.clear();
                if (key != 0) held.add(key);
                held.add(Input.Keys.J);
                level.update(REAL_STEP);
                landed = frame > 3 && (hero.isOnGround() || hero.isGotHit());
                assertFalse(bat.isCollected(), "reached from the floor at x " + x + ", key " + key);
            }
            if (!landed) fail("never landed from x " + x);
            jumps++;
        }
        assertEquals(3 * 51, jumps);
    }

    @Test void realCanopyRouteTakesTheOneShotSupportAndAFreshLevelRestoresIt() throws Exception {
        Level level = new Level(assets, game, player(), "forest-2", Rectangle::new);
        while (!level.currentRoomName().equals("forest-canopy")) { secureCombatAndCoins(level); level.enterNextRoom(player()); }
        secureCombatAndCoins(level);
        float firstPass = canopyCoinRoute(level); // the climb over block, branch and the rotten logs (D271 put a hurdle block before the RedMob, so the fixed jump list no longer reaches log 115)
        within("firstPass", firstPass, COLLECTION_LIMIT);
        var firstPlatform = (com.jlogicsoftware.kimeria.entity.objects.FallingPlatform) roomOwner(level, 115);
        assertTrue(firstPlatform.isFalling(), "Real movement and jumps must touch platform 115");
        for (int frame = 0; frame < 300 && !firstPlatform.isRemoved(); frame++) {
            held.clear(); pressed.clear();
            level.update(REAL_STEP);
        }
        assertTrue(firstPlatform.isRemoved(), "The real-input warning must finish");
        level.enterNextRoom(player());
        assertTrue(firstPlatform.isRemoved(), "Securing the main exit retains the collapsed platform");

        Level freshLevel = new Level(assets, game, player(), "forest-2", Rectangle::new);
        while (!freshLevel.currentRoomName().equals("forest-canopy")) { secureCombatAndCoins(freshLevel); freshLevel.enterNextRoom(player()); }
        var authoredPlatform = (com.jlogicsoftware.kimeria.entity.objects.FallingPlatform) roomOwner(freshLevel, 115);
        assertFalse(authoredPlatform.isRemoved());
        assertFalse(authoredPlatform.isFalling(), "A fresh Level restores the authored one-shot support");
        int coinsBefore = coins;
        float freshCoinRoute = canopyCoinRoute(freshLevel);
        within("freshCoinRoute", freshCoinRoute, COLLECTION_LIMIT);
        assertEquals(coinsBefore + 1, coins, "the coin on the perch past the two logs (#947)");
    }


    /** The canopy from its entrance to its exit by way of the coin on the perch (#947): {@link ForestCanopyRoute}. */
    private float canopyCoinRoute(Level level) {
        ForestCanopyRoute hero = new ForestCanopyRoute(true);
        for (int frame = 1; frame <= 60 * COLLECTION_LIMIT; frame++) {
            held.clear(); pressed.clear();
            hero.drive(level, held, pressed);
            level.update(REAL_STEP);
            assertFalse(level.player.isGotHit(), "the coin route died at frame " + frame + " at " + level.player.position);
            if (level.atRoomExit()) { held.clear(); pressed.clear(); return frame * REAL_STEP; }
        }
        return fail("the coin route never reached the exit, at " + level.player.position);
    }

    /**
     * The side trip for the Mushroom (D205, #856): in through the decoy, then the den's own route with the ordinary controls (up the platforms to the
     * detour ledge past the spiders, the Mushroom, down and along the floor past the crowd), out by the side room's portal; what the den won is secured on
     * return. The route is {@link ForkDenRoute#DETOUR} from the first frame; its time counts against the collection budget like any room.
     */
    private void takeTheMushroomFromTheDen(Level level) {
        stand(level, level.roomLayout.decoyNamed("forest-fork-den").rect());
        assertTrue(level.atDecoy(), "the hero stands in the decoy");
        level.beginLeaving();
        level.enterNextRoom(player());
        assertTrue(level.inSideRoom());
        Collectable mushroom = level.objects.stream().filter(Collectable.class::isInstance).map(Collectable.class::cast)
            .filter(c -> c.type() == ItemType.MUSHROOM).findFirst().orElseThrow();
        ForkDenRoute hero = new ForkDenRoute(ForkDenRoute.DETOUR, 0, null);
        int frame = 0;
        while (frame < hero.frames() && !(level.atRoomExit() && mushroom.isCollected())) {
            held.clear(); pressed.clear();
            hero.drive(frame, held, pressed);
            level.update(REAL_STEP);
            assertFalse(level.player.isGotHit(), "the scripted hero is not hit in the den at frame " + frame);
            frame++;
        }
        within("den", frame * REAL_STEP, COLLECTION_LIMIT);
        held.clear(); pressed.clear();
        assertTrue(mushroom.isCollected(), "the route takes the Mushroom on its ledge");
        assertTrue(level.atRoomExit(), "and leaves by the side room's own portal");
        level.beginLeaving();
        level.enterNextRoom(player());
        assertFalse(level.inSideRoom());
    }

    /**
     * A trip through the decoy for the coins of a side room (#947), {@code expected} of them still there; what is taken counts only on the return (D205). The
     * ways to each coin are played with the real controls in {@code DenCoinsTest}; this test only counts.
     */
    private void takeTheCoinsOfTheSideRoom(Level level, String den, int expected) {
        stand(level, level.roomLayout.decoyNamed(den).rect());
        assertTrue(level.atDecoy(), "the hero stands in the decoy");
        level.beginLeaving();
        level.enterNextRoom(player());
        assertEquals(den, level.sideRoomName());
        var found = coinsIn(level);
        assertEquals(expected, found.size(), den + ": a coin brought back is never there again");
        for (Collectable c : found) c.collideWithPlayer();
        stand(level, level.roomLayout.rooms.stream().filter(r -> r.id().equals(den)).findFirst().orElseThrow().exit());
        assertTrue(level.atRoomExit(), "at the side room's own portal");
        level.beginLeaving();
        level.enterNextRoom(player());
        assertFalse(level.inSideRoom());
    }

    private static void stand(Level level, Rectangle r) {
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
    }

    private void secureCombatAndCoins(Level level) {
        for (var object : new java.util.ArrayList<>(level.objects)) {
            if (object instanceof Enemy<?> enemy) enemy.collidedWithActor(true);
            if (object instanceof Collectable item && item.type() == ItemType.COIN) item.collideWithPlayer();
            if (object instanceof Bomb bomb) { bomb.collideWithPlayer(); bomb.update(.81f); }
        }
    }

    private com.jlogicsoftware.kimeria.entity.WorldObject roomOwner(Level level, int id) throws Exception {
        var owners = Level.class.getDeclaredField("roomStateOwners");
        owners.setAccessible(true);
        return ((java.util.Map<Integer, com.jlogicsoftware.kimeria.entity.WorldObject>) owners.get(level)).get(id);
    }

    private void to(Level level, String room) { while (!level.currentRoomName().equals(room)) level.enterNextRoom(player()); }

    private Player player() { return new Player(assets, game, 0, 0); }

    @Test void gameplayContactCollectsTheBatAndRoomRetryRestoresIt() {
        Level level = new Level(assets, game, player(), "forest-3", Rectangle::new);
        to(level, "forest-ridge"); // the Bat is there (D243)
        Collectable bat = level.objects.stream().filter(Collectable.class::isInstance)
            .map(Collectable.class::cast).filter(item -> item.type() == ItemType.BAT).findFirst().orElseThrow();
        Rectangle hitbox = level.player.hitboxBounds();
        level.player.position.add(bat.centerX() - hitbox.x, bat.centerY() - hitbox.y);
        level.player.update(0f);
        assertTrue(bat.isCollected());
        assertEquals(1, artifacts.items().size());
        assertEquals(0, coins);
        level.resetCurrentRoom(player());
        assertTrue(artifacts.items().isEmpty());
        assertTrue(level.objects.stream().anyMatch(o -> o instanceof Collectable c
            && c.type() == ItemType.BAT && !c.isCollected()));
    }

    /** The teaching order of #73: each mechanic first appears alone, and the room-one threats do not overlap. */
    @Test void forestIntroducesStompTheLegHoldAndFallingPlatformOneAtATime() {
        Level level = new Level(assets, game, player(), "forest-2", Rectangle::new);
        assertTrue(level.objects.stream().noneMatch(Bomb.class::isInstance), "the Bomb left the forest for the Fortress (D128)");
        var mobs = level.objects.stream().filter(o -> o instanceof Enemy<?> e && !e.getClass().getSimpleName().equals("Bat"))
            .map(o -> (Enemy<?>) o).sorted(java.util.Comparator.comparingDouble(e -> e.hitboxBounds().x)).toList();
        assertFalse(mobs.isEmpty());
        assertEquals("YellowMob", mobs.get(0).getClass().getSimpleName(), "stomp is the first mechanic met");
        var legHold = level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.objects.LegHold.class::isInstance)
            .map(com.jlogicsoftware.kimeria.entity.objects.LegHold.class::cast).findFirst().orElseThrow();
        assertTrue(mobs.get(0).hitboxBounds().x < legHold.getX(), "the first mob comes before the leg-hold");
        for (Enemy<?> mob : mobs) {
            float gap = Math.abs(mob.hitboxBounds().x + mob.hitboxBounds().width / 2f - legHold.centerX());
            assertTrue(gap >= 150f, "a walking enemy starts too close to the leg-hold: " + gap + " px");
        }
        assertTrue(level.fallingPlatforms.isEmpty(), "falling platforms are not introduced in the entry room");
        level.enterNextRoom(player());
        assertTrue(level.fallingPlatforms.isEmpty(), "nor in the wall room");
        assertTrue(level.objects.stream().noneMatch(com.jlogicsoftware.kimeria.entity.objects.LegHold.class::isInstance), "the leg-hold stays in the entry room");
        level.enterNextRoom(player());
        assertTrue(level.fallingPlatforms.isEmpty(), "nor in the fissure room (#366)");
        level.enterNextRoom(player());
        assertEquals(2, level.fallingPlatforms.size(), "the scree's two rotten logs over the pit are the first met in the forest's second level, a known element by now (#952)");
        level.enterNextRoom(player());
        assertTrue(level.fallingPlatforms.isEmpty(), "nor in the roost (#330)");
        level.enterNextRoom(player());
        assertTrue(level.fallingPlatforms.isEmpty(), "nor in the ditch (#952)");
        level.enterNextRoom(player());
        assertTrue(level.fallingPlatforms.isEmpty(), "nor in the hollow (#645)");
        level.enterNextRoom(player());
        assertTrue(level.fallingPlatforms.isEmpty(), "nor in the weir (#952)");
        level.enterNextRoom(player());
        assertEquals(3, level.fallingPlatforms.size(), "three optional falling platforms in the canopy, two of them on the way to the coin (#947)");
        assertTrue(level.objects.stream().noneMatch(Bomb.class::isInstance), "no bomb shares the canopy room");
        for (var fallingPlatform : level.fallingPlatforms)
            assertTrue(level.objects.stream().noneMatch(o -> o instanceof Enemy<?> e
                && !e.getClass().getSimpleName().equals("Bat")
                && Math.abs(e.hitboxBounds().x - fallingPlatform.getX()) < 64f), "no walking enemy right at a falling platform");
    }

    /** The Bomb is kept for the Fortress (D128); these two tests run on the one-room fixture {@code bomb-test.tmx}. */
    @Test void touchingABombThroughGameplayStartsAWarningInsteadOfImmediateDeath() {
        Level level = new Level(assets, game, player(), "bomb-test", Rectangle::new);
        Bomb bomb = level.objects.stream().filter(Bomb.class::isInstance).map(Bomb.class::cast).findFirst().orElseThrow();
        Rectangle hitbox = level.player.hitboxBounds();
        level.player.position.add(bomb.centerX() - hitbox.x, bomb.centerY() - hitbox.y);
        level.player.update(0f); // Use the real gameplay overlap path to activate it.
        assertFalse(level.player.isGotHit());
        bomb.update(TrapWarnings.DEFAULT_WARNING_SECONDS * 0.6f);
        level.player.update(0f); // A continued overlap must not restart the warning.
        assertFalse(level.player.isGotHit());
        bomb.update(TrapWarnings.DEFAULT_WARNING_SECONDS * 0.41f);
        assertTrue(level.player.isGotHit());
    }

    @Test void playerCanEscapeAnActivatedBombAndReturnDuringItsCosmeticEffect() {
        Level level = new Level(assets, game, player(), "bomb-test", Rectangle::new);
        Bomb bomb = level.objects.stream().filter(Bomb.class::isInstance).map(Bomb.class::cast).findFirst().orElseThrow();
        Rectangle hitbox = level.player.hitboxBounds();
        level.player.position.add(bomb.centerX() - hitbox.x, bomb.centerY() - hitbox.y);
        Vector2 contactPosition = new Vector2(level.player.position);
        level.player.update(0f);
        level.player.position.x += 80f;
        bomb.update(TrapWarnings.DEFAULT_WARNING_SECONDS * 1.01f);
        assertTrue(bomb.isRemoved());
        assertFalse(level.player.isGotHit());
        level.player.position.set(contactPosition);
        level.update(0f); // Drain the explosion effect into the room.
        level.update(0f); // Real gameplay updates that effect without applying more damage.
        assertFalse(level.player.isGotHit());
    }

    @Test void secondLevelRefillIsCollectedAfterTheFirstRedMob() {
        var stock = new com.jlogicsoftware.kimeria.RangedStock();
        stock.restore(2);
        Level level = new Level(assets, game, player(), "forest-1", Rectangle::new, stock);
        for (int attempt = 0; attempt < 3; attempt++) {
            held.clear(); pressed.clear(); timeScale = 1;
            if (attempt > 0) level.resetCurrentRoom(player());
            float seconds = replay(level, "forest-1-mob", Forest1MobTest.JUMPS, true);
            assertEquals(3, level.rangedStock.count());
            assertTrue(level.objects.stream().noneMatch(o -> o instanceof com.jlogicsoftware.kimeria.entity.items.FireballRefill && !o.isRemoved()));
            within("second-level required route", seconds, REQUIRED_LIMIT);
            System.out.printf(java.util.Locale.ROOT, "forest-1 refill attempt %d: %.2f s%n", attempt + 1, seconds);
        }
    }

    /** Replays the route three times from a fresh room and returns its time, the same on every attempt. */
    private float measure(String route, int roomIndex, float[] jumps) {
        String mapName = route.startsWith("forest-1") ? "forest-1" : Set.of("forest-glade", "forest-ridge", "forest-copse", "forest-fork").contains(route) ? "forest-3" : "forest-2";
        var stock = new com.jlogicsoftware.kimeria.RangedStock();
        stock.restore(0);
        Level level = new Level(assets, game, player(), mapName, Rectangle::new, stock);
        // forest-1's escalator room is room 2 (0-based) since #375 put the first RedMob in a room of its own before it and #363 the deadfall room after it; the trap course (D110, #500) is room 3.
        for (int room = 0; room < roomIndex; room++) level.enterNextRoom(player());
        float firstTime = 0;
        for (int attempt = 0; attempt < 3; attempt++) {
            coins = 0; timeScale = 1; held.clear(); pressed.clear();
            if (attempt > 0) level.resetCurrentRoom(player());
            assertEquals(0, level.rangedStock.count(), "The replay starts with no charges, including retries");
            float seconds = replay(level, route, jumps);
            assertTrue(level.objects.stream().noneMatch(com.jlogicsoftware.kimeria.entity.items.Fireball.class::isInstance),
                "Required routes never fire a projectile");
            within(route, seconds, REQUIRED_LIMIT);
            if (attempt == 0) firstTime = seconds;
            else assertEquals(firstTime, seconds, REAL_STEP, "A reset must reproduce the same route time");
        }
        System.out.printf(java.util.Locale.ROOT, "%s required: %.2f s (three identical attempts)%n", route, firstTime);
        return firstTime;
    }

    private float replay(Level level, String route, float[] jumps) {
        return replay(level, route, jumps, false);
    }

    private float replay(Level level, String route, float[] jumps, boolean artifactsRoute) {
        Player player = level.player;
        com.jlogicsoftware.kimeria.testsupport.RouteJumps meter = new com.jlogicsoftware.kimeria.testsupport.RouteJumps();
        lastMeter = meter;
        int jump = 0, lastJumpFrame = -2;
        boolean actionWasDown = false, wasMechanism = false;
        // #366: the fissure room is passed by timing, not at fixed x: the shared route waits for each jet to end.
        ForestFissureRoute fissureRoute = route.equals("forest-fissure") ? new ForestFissureRoute(level) : null;
        // #331, D165: the glade is passed by watching the wolf: wait on the branch until it bays, step off, dodge its bite, strike it.
        ForestGladeRoute gladeRoute = route.equals("forest-glade") ? new ForestGladeRoute(level) : null;
        // #545: the wall room is passed by the tree in front of the first wall and a leap from its top branch, never by a wall jump.
        ForestWallsRoute wallsRoute = route.equals("forest-walls") ? new ForestWallsRoute(false) : null;
        // #645: the hollow is passed by watching the swarms: jump the low one head on, and the rising one with the root before it while it hangs low (#947).
        ForestHollowRoute hollowRoute = route.equals("forest-hollow") ? new ForestHollowRoute(level) : null;
        // #525, D165: the ridge is passed by watching the wolf leap, waiting on its ledge until it bays, stepping off, dodging and striking.
        ForestRidgeRoute ridgeRoute = route.equals("forest-ridge") ? new ForestRidgeRoute(level) : null;
        // #855: the copse is passed by its own route, which times its waits and does its own sword work (ForestCopseRoute).
        ForestCopseRoute copseRoute = route.equals("forest-copse") ? new ForestCopseRoute(level) : null;
        // #856: the long room is walked on the floor by its own route, sword work included; it never climbs to the decoy (ForestForkRoute).
        ForestForkRoute forkRoute = route.equals("forest-fork") ? new ForestForkRoute(level) : null;
        for (int frame = 0; frame < 60 * COLLECTION_LIMIT; frame++) {
            // #486: forest-entry has two pits (x 240-320 and x 560-608); every route crosses them, none falls (the floor is y 320).
            if (route.equals("forest-entry")) assertTrue(player.position.y < 284, "the route fell into a pit at x " + player.position.x);
            held.clear(); pressed.clear();
            if (fissureRoute != null) fissureRoute.drive(level, held, pressed);
            else if (gladeRoute != null) gladeRoute.drive(level, held, pressed);
            else if (wallsRoute != null) wallsRoute.drive(level, held, pressed);
            else if (hollowRoute != null) hollowRoute.drive(level, held, pressed);
            else if (ridgeRoute != null) ridgeRoute.drive(level, held, pressed);
            else if (copseRoute != null) copseRoute.drive(level, held, pressed);
            else if (forkRoute != null) forkRoute.drive(level, held, pressed);
            else held.add(Input.Keys.D);
            // D128: the leg-hold's mastered answer needs no jump: stand short of the open jaws, let them snap empty, walk over them shut.
            if ((route.equals("forest-entry") || route.equals("forest-gate")) && held.contains(Input.Keys.D)) {
                com.jlogicsoftware.kimeria.entity.objects.LegHold legHold = level.objects.stream()
                    .filter(com.jlogicsoftware.kimeria.entity.objects.LegHold.class::isInstance)
                    .map(com.jlogicsoftware.kimeria.entity.objects.LegHold.class::cast).findFirst().orElse(null);
                Rectangle me = player.hitboxBounds();
                float teeth = legHold == null ? 0 : legHold.openBoxInto(new Rectangle()).x, right = me.x + me.width;
                if (legHold != null && me.y + me.height > LEGHOLD_FLOOR_BELOW && right < teeth && right > teeth - LEGHOLD_WAIT_PX && legHold.phase() != com.jlogicsoftware.kimeria.entity.objects.LegHold.Phase.SHUT)
                { held.remove(Input.Keys.D); if (legHoldArrival < 0) legHoldArrival = frame * REAL_STEP; }
            }
            // #947: a stone that strikes ahead of a runner: stand short of its shards until it has landed.
            if (Set.of("forest-roost", "forest-gate", "forest-canopy").contains(route) && ScriptedAnswers.shardsAhead(level)) held.remove(Input.Keys.D);
            if (jump < jumps.length && player.position.x >= jumps[jump] && player.isOnGround()
                && frame - lastJumpFrame > 1) {
                held.add(Input.Keys.J); jump++; lastJumpFrame = frame;
            }
            if (artifactsRoute && route.startsWith("forest-1")) {
                var refill = level.objects.stream().filter(o -> o instanceof com.jlogicsoftware.kimeria.entity.items.FireballRefill
                    && !o.isRemoved()).map(com.jlogicsoftware.kimeria.entity.items.FireballRefill.class::cast).findFirst().orElse(null);
                float stop = refill == null ? -1 : refill.getX() - player.hitbox.offsetX;
                if (refill != null && player.position.x >= stop && player.position.x < stop + 20) {
                    held.remove(Input.Keys.D);
                    if (player.isOnGround() && frame - lastJumpFrame > 1) {
                        held.add(Input.Keys.J); lastJumpFrame = frame;
                    }
                }
            }
            boolean mechanism = player.canInteract();
            boolean action = false; // Up alone operates a mechanism (D126); the sword is for monsters only
            // The sword bursts a beetle on the hero (D100): in the fissure room the shared route answers it, by the lure (#327).
            for (var object : level.objects) if (copseRoute == null && forkRoute == null && object instanceof Enemy<?> enemy
                && !(fissureRoute != null && enemy instanceof com.jlogicsoftware.kimeria.entity.enemy.Beetle)
                && !((gladeRoute != null || ridgeRoute != null) && enemy instanceof com.jlogicsoftware.kimeria.entity.enemy.Wolf)
                && !(enemy instanceof com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm)) { // the sword cannot kill it (D151)
                Rectangle e = enemy.hitboxBounds(), me = player.hitboxBounds();
                if (player.isOnGround() && e.x >= me.x && e.x - (me.x + me.width) < 18
                    && e.y < me.y + me.height && e.y + e.height > me.y) { action = true; mechanism = false; }
            }
            if (mechanism) held.add(Input.Keys.W);
            if (action && (!actionWasDown || wasMechanism != mechanism)) pressed.add(Input.Keys.K);
            wasMechanism = mechanism;
            actionWasDown = action;
            // Match KimeriaGame.render: scale the world step, but keep keyboard buffering on real time.
            level.update(REAL_STEP * timeScale);
            meter.observe(player);
            assertFalse(player.isGotHit(), route + " died at frame " + frame + " at " + player.position);
            // Stop this pickup exercise before Checkpoint secures it, so retries test rollback.
            if (artifactsRoute && route.startsWith("forest-1") && level.rangedStock.count() == 3)
                return (frame + 1) * REAL_STEP;
            if (level.atRoomExit() || player.getState() == Player.State.DISAPPEARING) {
                // the exit may be reached in the air (a jump onto a terrace): let the jump land so the meter counts it, the time stays the frame of the exit
                held.clear(); pressed.clear();
                for (int settle = 0; settle < 120 && !player.isOnGround(); settle++) { level.update(REAL_STEP * timeScale); meter.observe(player); }
                return (frame + 1) * REAL_STEP;
            }
        }
        fail(route + " failed to reach its actual exit within 30 seconds; position=" + player.position);
        return 0;
    }

    /** The route test's jump meter of the last {@link #measure}. */
    private com.jlogicsoftware.kimeria.testsupport.RouteJumps lastMeter;

    /**
     * D271: {required jumps, longest chain} of the last measured route, by the definitions of {@code RouteJumps}: floor traps are the
     * hero's own ground hazards, threats every monster and falling hazard of the map (the chain needs one within 96 px).
     */
    private int[] jumpCounts(String route) {
        String mapName = route.startsWith("forest-1") ? "forest-1" : Set.of("forest-glade", "forest-ridge", "forest-copse", "forest-fork").contains(route) ? "forest-3" : "forest-2";
        var map = com.jlogicsoftware.kimeria.tiled.TiledMapData.load("tiles/" + mapName + ".tmx", assets);
        java.util.List<Rectangle> solids = new java.util.ArrayList<>(), traps = new java.util.ArrayList<>(), threats = new java.util.ArrayList<>();
        Set<String> trapTypes = Set.of("LegHold", "ThornRoot", "ThornTuft", "LanceRoot", "Deadfall", "ExplosiveRoot", "ExplosiveStump", "FalseHoneyFungus", "Puffball", "Snare");
        Set<String> threatTypes = Set.of("Bat", "RedMob", "YellowMob", "Beetle", "FlyingBeetle", "MosquitoSwarm", "Snail", "Spider", "Wolf", "Hedgehog", "Owl", "FallingStone", "ThornVine", "HangingHive", "Magpie");
        for (var o : map.layer("Collisions")) if (!"Wall".equals(o.type)) solids.add(new Rectangle(o.x, o.y, o.width, o.height));
        for (var o : map.layer("SpawnPoints")) {
            if (trapTypes.contains(o.type)) traps.add(new Rectangle(o.x, o.y, o.width, o.height));
            if (threatTypes.contains(o.type)) threats.add(new Rectangle(o.x, o.y, o.width, o.height));
        }
        return new int[]{lastMeter.required(solids, traps), lastMeter.longestChain(solids, traps, threats)};
    }
}
