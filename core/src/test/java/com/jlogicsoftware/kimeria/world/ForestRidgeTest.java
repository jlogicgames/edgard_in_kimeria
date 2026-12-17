package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.entity.objects.ThornTrap;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The room that develops the wolf, {@code forest-ridge} (#525, D158, D165): its route leaps a step and a trench, through the real map
 * and real Level updates with ordinary controls. The room is x 5952-6816; the floor top is y 304, the mounds (x 6400-6448 and
 * 6480-6528) y 288, the ledge (x 6176-6240) y 240 (272 before D167).
 */
class ForestRidgeTest extends Forest3RouteHero {
    private static final float RIDGE_X = RoomEdge.x("forest-3", "forest-ridge");
    private static final int SECOND = 60;
    /** Measured, pinned (D165): the mastered route without and with the assist, and the slowest of its start moments. */
    private static final float MASTERED_S = 16.65f, ASSIST_MASTERED_S = 16.17f, SLOWEST_START_S = 18.57f;



    private Level level() { return h.room("forest-3", "forest-ridge"); }

    private static Wolf wolf(Level level) {
        for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof Wolf w) return w;
        return null;
    }

    /**
     * The wolf with no magpie over it: the sweeps of a hero who only walks on measure the wolf's answers (D158, D165). With the bird
     * none of those heroes gets out ({@link #theRidgeKillsAHeroWhoLeavesOutAnyAnswer}).
     */
    private static Level alone(Level level) {
        level.objects.removeIf(Magpie.class::isInstance);
        return level;
    }


    /**
     * The seconds from the start to the exit, or the negative seconds to the hit, on the mastered route; from the room-relative x
     * {@code noJumpFrom} on he jumps no more (NaN: always); {@code states} collects what the wolf showed.
     */
    private float drive(float noJumpFrom, List<String> states) {
        Level level = level();
        Wolf w = wolf(level);
        ForestRidgeRoute route = new ForestRidgeRoute(level);
        for (int f = 0; f < SECOND * 40; f++) {
            h.held.clear(); h.pressed.clear();
            route.drive(level, h.held, h.pressed);
            if (level.player.position.x - (level.ground.bounds().x + ForestRidgeRoute.ORIGIN) >= noJumpFrom) { h.held.remove(Input.Keys.J); h.pressed.remove(Input.Keys.J); }
            level.update(STEP);
            if (states != null) states.add(w.state() + " " + w.leg());
            if (level.player.isGotHit()) return -(f + 1) * STEP;
            if (level.atRoomExit()) return (f + 1) * STEP;
        }
        fail("the route never reached the exit");
        return 0;
    }

    private WolfRoomRuns.Run run(ForestRidgeRoute route, Level level, int delay, int afterBay) {
        return WolfRoomRuns.run(h, level, route, delay, afterBay);
    }

    @Test void theMasteredRouteDodgesTheBayedWolfsBiteAndReachesTheExitWithinTwentySecondsWithAndWithoutTheAssist() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            List<String> states = new ArrayList<>();
            float seconds = drive(Float.NaN, states);
            assertTrue(seconds > 0 && seconds <= 20, "reached the exit alive (assist " + longer + "): " + seconds);
            assertEquals(longer ? ASSIST_MASTERED_S : MASTERED_S, seconds, .1f, "the card's mastered time (assist " + longer + ")");
            assertTrue(states.contains("DEAD 0"), "the sword killed it on its lower leg");
            assertEquals(!longer, states.contains("POUNCE_COIL 0"), "without the assist it leaps at him as he comes down; with it, never");
            for (String seen : new String[]{"LEAP_COIL 2", "LEAP 2", "LEAP_COIL 1", "LEAP 1", "BAY 0"}) assertTrue(states.contains(seen), "shown: " + seen);
        }
    }

    private static final int START_STEP = 6, LAST_START = 720;

    @Sweep
    @Test void theMasteredRoutePassesFromEveryStartMomentThroughTwoPatrolsWithAndWithoutTheAssist() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            for (int delay = 0; delay <= LAST_START; delay += START_STEP) {
                Level level = level();
                WolfRoomRuns.Run run = run(new ForestRidgeRoute(level), level, delay, -1);
                assertTrue(run.out() && run.seconds() <= SLOWEST_START_S, "safe whenever he starts: " + delay / 60f + " s, assist " + longer + ": " + run);
                assertNotNull(run.killedIn(), "he finishes it");
            }
        }
    }

    /**
     * A hero who only walks forward and stops on the ledge for 0 to 8 s. Without the assist 25 of the 41 pauses up to 4 s are
     * bitten, and 3 of the 40 longer ones: after a long wait it has given up and walked off past him. With the assist 4 and
     * 9 (D302; 19 before #719 moved the entrance; none before D170, accepted by the author on 2026-11-30; 20 and 19 without it before
     * D170).
     */
    @Test void aHeroWhoWalksForwardAndPausesOnTheLedgeStompsItOnlyInItsRecoveryAndIsMostlySafeAfterALongWait() throws Exception {
        int[][] pins = {{25, 16, 3, 37}, {4, 37, 9, 31}};   // {bitten, out} up to 4 s, then {bitten, out} past it: without the assist, with it
        for (int assist = 0; assist < 2; assist++) {
            setLonger(assist == 1);
            assertArrayEquals(pins[assist], WolfRoomRuns.sweepWaits(h, "forest-ridge", (level, wait) -> ForestRidgeRoute.careless(alone(level), wait), -1), "assist " + (assist == 1));
        }
    }

    /**
     * The ledge's back (left) end, walked off after 0 to 8 s on it: forward at once ({@code backWay(pause, 0)}), or off at once and
     * a stand on the floor for 0 to 8 s ({@code backWay(0, wait)}).
     */
    @Sweep
    @Test void aHeroWhoLeavesTheLedgeByItsBackEndIsBittenAsMeasured() throws Exception {
        int[][] walks = {{35, 6, 3, 37}, {28, 13, 9, 31}}, stands = {{30, 11, 3, 37}, {28, 13, 9, 31}};
        for (int assist = 0; assist < 2; assist++) {
            setLonger(assist == 1);
            assertArrayEquals(walks[assist], WolfRoomRuns.sweepWaits(h, "forest-ridge", (level, wait) -> ForestRidgeRoute.backWay(alone(level), wait, 0), -1),
                "walks on at once, assist " + (assist == 1));
            assertArrayEquals(stands[assist], WolfRoomRuns.sweepWaits(h, "forest-ridge", (level, wait) -> ForestRidgeRoute.backWay(alone(level), 0, wait), -1),
                "stands on the floor first, assist " + (assist == 1));
        }
    }

    /**
     * He waits on the ledge until it bays, leaves by the back end, lets go as he clears it, then walks forward after 0 to 8 s.
     * Without the assist its leap takes him there in all 81 runs. With it 35 are bitten since D302
     * (44 since D170, accepted by the author on 2026-11-30; none before it: its bite now arrives after the 0.5 s wind-up of before D170).
     */
    @Test void aHeroWhoLeavesTheBackEndAsItBaysAndWaitsOnTheFloorIsBittenAsMeasured() throws Exception {
        int[][] pins = {{41, 0, 40, 0}, {13, 28, 22, 18}};
        for (int assist = 0; assist < 2; assist++) {
            setLonger(assist == 1);
            assertArrayEquals(pins[assist], WolfRoomRuns.sweepWaits(h, "forest-ridge", (level, wait) -> ForestRidgeRoute.backWay(alone(level), 0, wait), 0),
                "assist " + (assist == 1));
        }
    }

    /**
     * The same walk begun at any moment, without a stop: 80 of 121 are bitten without the assist and 41 with it (D302; 96 before #719
     * moved the entrance; 88 and none before D170; 69 before D167).
     */
    @Sweep
    @Test void aHeroWhoDoesNotWaitIsMostlyBittenAndNeverStompsItOutsideItsRecovery() throws Exception {
        int[][] pins = {{80, 41}, {41, 80}};   // {bitten, out}: without the assist, with it
        for (int assist = 0; assist < 2; assist++) {
            setLonger(assist == 1);
            int bitten = 0, out = 0;
            for (int delay = 0; delay <= LAST_START; delay += START_STEP) {
                Level level = level();
                WolfRoomRuns.Run run = run(ForestRidgeRoute.careless(alone(level), 0), level, delay, -1);
                assertTrue(run.killedIn() == null || run.killedIn() == Wolf.State.RECOVER, "no stomp outside its recovery: " + run);
                // 8 s before #975 lengthened the entrance by 360 px; every start that got out measured 8.95 s (D270); #1105 put 304 px before the first root, with a swarm to wait for, and 64 px before the exit
                if (run.out()) { out++; assertTrue(run.seconds() <= 13.4f, "out in " + run.seconds()); } else bitten++;
            }
            assertArrayEquals(pins[assist], new int[]{bitten, out}, "assist " + (assist == 1));
        }
    }

    /**
     * He watches until it bays under the ledge, then walks on within a second. Without the assist all 610 such walks over two
     * patrols are bitten; with it, whose wolf does not leap at him, none.
     */
    @Sweep
    @Test void aHeroWhoWalksOnAsSoonAsItBaysIsMostlyBitten() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            int bitten = 0;
            for (int delay = 0; delay <= LAST_START; delay += 12)
                for (int after = 0; after < 60; after += 6) {
                    Level level = level();
                    WolfRoomRuns.Run run = run(ForestRidgeRoute.careless(alone(level), 0), level, delay, after);
                    if (!run.out()) bitten++;
                    assertNull(run.killedIn(), "walking forward never kills it");
                }
            assertEquals(longer ? 0 : 610, bitten, "assist " + longer);
        }
    }

    private enum Answer { STAY, WALK_AWAY, JUMP }

    /**
     * Off the back end after {@code ledgeWait} frames on the ledge (negative: as soon as it bays), letting go as he clears it; from
     * {@code delay} frames after it gathers he answers. Null when it never gathers, else whether he is unhurt when it has landed.
     */
    private Boolean escapesTheBackEndLeap(int ledgeWait, int delay, Answer answer) {
        Level level = level();
        Wolf w = wolf(level);
        ForestRidgeRoute route = ForestRidgeRoute.backWay(level, Math.max(0, ledgeWait), SECOND * 30);
        boolean bayed = false;
        int gathered = -1;
        for (int f = 0; f < SECOND * 20; f++) {
            h.held.clear(); h.pressed.clear();
            bayed |= route.onPerch(level) && w.state() == Wolf.State.BAY;
            if (ledgeWait >= 0 || bayed || !route.onPerch(level)) route.drive(level, h.held, h.pressed);
            if (gathered >= 0 && f > gathered + delay && answer != Answer.STAY) {
                h.held.clear();
                if (answer == Answer.WALK_AWAY) h.held.add(Input.Keys.A);
                else if (f == gathered + delay + 1) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }
            }
            level.update(STEP);
            if (gathered < 0 && w.state() == Wolf.State.POUNCE_COIL) { gathered = f; assertTheBackEndGather(level, w); }
            if (level.player.isGotHit()) return gathered < 0 ? null : false;
            if (gathered >= 0 && w.state() == Wolf.State.RECOVER) return true;
        }
        assertEquals(-1, gathered, "a gathered leap lands");
        return null;
    }

    /** Where the two are when it gathers off the back end (D165): the hero just past the ledge, the wolf whole on the screen. */
    private void assertTheBackEndGather(Level level, Wolf w) {
        Rectangle hero = level.player.hitboxBounds(), body = w.hitboxBounds();
        assertEquals(RIDGE_X + 873, hero.x, 1f);
        assertTrue(hero.y + hero.height >= 276 && hero.y + hero.height <= 295, "his feet: " + (hero.y + hero.height));
        assertEquals(RIDGE_X + 1016, body.x, 1f);
        assertTrue(body.x >= h.camera.x && body.x + body.width <= h.camera.x + 640 && body.y >= h.camera.y && body.y + body.height <= h.camera.y + 360,
            "the wolf is on the screen: " + body + " in the view at " + h.camera);
    }

    /**
     * The back end's answers (D165): the hero who has let go is the spot the leap locks, so staying there is bitten; walking on away
     * from it or jumping, begun 0 to 0.25 s after it gathers, gets him out of every such leap.
     */
    @Sweep
    @Test void offTheBackEndWalkingOnOrJumpingEscapesTheBaysBiteAndStayingDoesNot() {
        int gathers = 0;
        for (int ledgeWait = -1; ledgeWait <= WolfRoomRuns.WAIT_CAP; ledgeWait = ledgeWait < 0 ? 0 : ledgeWait + WolfRoomRuns.WAIT_STEP) {
            if (escapesTheBackEndLeap(ledgeWait, 0, Answer.STAY) == null) continue;
            gathers++;
            for (int delay = 0; delay <= SECOND / 4; delay += 3) {
                assertEquals(Boolean.FALSE, escapesTheBackEndLeap(ledgeWait, delay, Answer.STAY), "stays: wait " + ledgeWait);
                assertEquals(Boolean.TRUE, escapesTheBackEndLeap(ledgeWait, delay, Answer.WALK_AWAY), "walks on: wait " + ledgeWait + ", delay " + delay);
                assertEquals(Boolean.TRUE, escapesTheBackEndLeap(ledgeWait, delay, Answer.JUMP), "jumps: wait " + ledgeWait + ", delay " + delay);
            }
        }
        assertEquals(16, gathers, "as it bays, and the ledge waits from which it gathers (18 before D167)");
    }

    @Sweep
    @Test void aHeroWhoJumpsOnTheLedgeAndLandsBackOnItIsNeverBitten() {
        WolfRoomRuns.assertAJumpingPerchedHeroIsNeverBitten(h, "forest-ridge", RIDGE_X + ForestRidgeRoute.LEDGE_LEFT, RIDGE_X + ForestRidgeRoute.LEDGE_RIGHT,
            ForestRidgeRoute.LEDGE_TOP);
    }

    /** The retry figures of the card: no jump over the first root, over the tuft, or over the second root. */
    @Test void aHeroWhoMissesAThornJumpIsHitAtTheCardsTimes() {
        assertEquals(6.70f, -drive(0f, null), .1f, "the first root, the cheapest death (after the hurdles of the entrance, #975)");
        assertEquals(14.82f, -drive(575f, null), .1f, "the tuft");
        assertEquals(15.58f, -drive(650f, null), .1f, "the second root, the most expensive: the whole room, the waits for the swarm and the wolf in it (#1105)");
    }

    /**
     * #719: the first root takes the 88 px zone of the other roots, so with the longer-warnings assist a hero who holds Right from
     * the entrance is over the root's 6 px lethal column when it rises, at least 0.05 s after he enters the column's reach and at
     * least 0.05 s before he leaves it, at every frame rate (0.01 s with the former 80 px zone).
     */
    @Test void aStraightWalkerFromTheEntranceMeetsTheFirstRootsRiseWithAMarginOnBothSides() throws Exception {
        setLonger(true);
        for (float dt : new float[]{1f / 60f, 1f / 30f, 1f / 144f, .05f}) {
            Level level = level();
            level.objects.removeIf(o -> o instanceof ThornTrap early && early.getX() < RIDGE_X + 750);   // the three roots of #1105 before it: he has jumped them
            level.player.position.x = RIDGE_X + 641f;   // past the row of hurdles: he walks on from there
            ThornTrap root = firstRoot(level);
            float columnLeft = root.position.x + 5, columnRight = root.position.x + root.size.x - 5;
            float t = 0, entered = -1, risen = -1;
            for (; t < 4 && !level.player.isGotHit(); t += dt) {
                h.held.clear(); h.pressed.clear(); h.held.add(Input.Keys.D);
                level.update(dt);
                Rectangle body = level.player.hitboxBounds();
                if (entered < 0 && body.x + body.width > columnLeft && body.x < columnRight) entered = t;
                if (risen < 0 && root.isLethal()) risen = t;
            }
            assertTrue(level.player.isGotHit(), "hit at step " + dt);
            assertTrue(entered >= 0 && risen >= 0, "entered " + entered + ", risen " + risen + " at step " + dt);
            assertTrue(risen - entered >= .05f - dt, "rises after he is over it: " + (risen - entered) + " s at step " + dt);
            float leaves = entered + (columnRight - columnLeft + HeroBody.W) / Player.MOVE_SPEED;
            assertTrue(leaves - risen >= .05f - dt, "and well before he would be past it: " + (leaves - risen) + " s at step " + dt);
        }
    }

    private static ThornTrap firstRoot(Level level) {
        return level.objects.stream().filter(ThornTrap.class::isInstance).map(ThornTrap.class::cast).min((a, b) -> Float.compare(a.getX(), b.getX())).orElseThrow();
    }

    @Test void everyOpenTopOfItsSolidsIsDrawnWithAGroundTopTile() {
        WolfRoomRuns.assertOpenGroundHasTopTiles(h, "forest-ridge", 40);
    }

    /** A mound a hero could once wait on is no refuge: the wolf leaps to him and bites. */
    @Test void aHeroWhoStopsOnAMoundIsReachedAndBitten() {
        Level level = level();
        Wolf w = wolf(level);
        boolean reached = false;
        for (int f = 0; f < SECOND * 20 && !level.player.isGotHit(); f++) {
            level.player.position.set(RIDGE_X + ForestRidgeRoute.MOUND_LEFT + 32 - HeroBody.CENTRE, ForestRidgeRoute.MOUND_TOP - 48);
            level.player.velocity().setZero();
            level.player.setOnGround(true);
            level.update(STEP);
            reached |= w.leg() == 1 && w.state() == Wolf.State.WINDUP;
        }
        assertTrue(reached, "it came on to his mound");
        assertTrue(level.player.isGotHit());
    }

    // -- the scripted hero who looks before he acts, from every start (D271, D272) --

    /** Of {@link #SAMPLE} starts, how many let a hero run past the live wolf. */
    private static final int RIDGE_PAST_THE_WOLF = 118;

    @Test void theRidgeIsPassedInItsBeatTime() {
        assertAll(() -> assertEquals(16.65f, startZero("forest-ridge", l -> walker(new ForestRidgeRoute(l)), false), PIN_MARGIN), () -> assertEquals(16.17f, startZero("forest-ridge", l -> walker(new ForestRidgeRoute(l)), true), PIN_MARGIN));
    }

    @Sweep
    @Test void ridgeIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(12.87f, everyStart("forest-ridge", l -> walker(new ForestRidgeRoute(l)), false, 18.57f), PIN_MARGIN), () -> assertEquals(12.37f, everyStart("forest-ridge", l -> walker(new ForestRidgeRoute(l)), true, 18.08f), PIN_MARGIN));
    }

    @Test void theRidgeAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-ridge", l -> walker(new ForestRidgeRoute(l)));
        assertEquals(10, jumpsAndChain[0], "jumps");
        assertEquals(4, jumpsAndChain[1], "chain");
    }

    @Sweep
    @Test void theRidgeKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-ridge", l -> walker(ForestRidgeRoute.unhurdled(l, 0))), "no jump over the first log: he stands against it"),
            () -> assertEquals(0, goodOfSample("forest-ridge", l -> walker(ForestRidgeRoute.unhurdled(l, 1))), "no jump over the leg-hold"),
            () -> assertEquals(0, goodOfSample("forest-ridge", l -> walker(ForestRidgeRoute.unhurdled(l, 2))), "no jump over the second log: he stands against it"),
            () -> assertEquals(RIDGE_PAST_THE_WOLF, goodOfSample("forest-ridge", l -> walker(ForestRidgeRoute.careless(l, 0))), 3, "the wolf run past alive"));
    }

    @Test void theEntrancesAreSafe() { entrancesAreSafe("forest-ridge"); }

    /** Each danger of #1105 not answered, the rest of the route as it is: he walks on through it, in both settings of the longer-warnings assist. */
    @Sweep
    @Test void aDangerLeftOutIsNotWalkedThrough() {
        assertAll(
            () -> passesFrom("forest-ridge", "no leap over the fungus", l -> walker(new ForestRidgeRoute(l).leavesOut(0)), 0, 0),
            () -> passesFrom("forest-ridge", "no leap over the new roots behind it", l -> walker(new ForestRidgeRoute(l).leavesOut(1)), 0, 0),
            () -> passesFrom("forest-ridge", "no look at the swarm", l -> walker(new ForestRidgeRoute(l).blindToSwarms()), 251, 251));
    }
}
