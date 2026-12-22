package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.FlyingBeetle;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import org.junit.jupiter.api.Test;
import java.util.EnumSet;
import java.util.Set;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.FallingTrap;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.Sweep;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The flying beetle's first room, {@code forest-roost} (#330, D145, D146), through the real map and real Level updates with
 * ordinary controls. World Y grows downward: the floor top is y 304, the one-way ledge (x 4800-4864) top y 240 (256 before D167, which raised the beetle's line with it),
 * level with the bottom of the beetle's body on its line, which crosses the ledge: the beetle flies over it, 48 px above its top. The thorn
 * root stands at x 4612, the falling stone at x 5096, the exit at x 5184. Hero positions are the frame's x unless a test says
 * "centre".
 *
 * <p>Its knot (#947, D220), one spot where the floor and the air are both dangerous and only a short window lets the hero through: a
 * scripted hero who looks before he acts passes with no charge whenever he sets off, with and without the longer-warnings assist. He stands
 * at the entrance for 0 to {@link #WAIT_STARTS} frames first; a start on which the script is caught is a start on which he waits for the
 * next good one, and that wait counts. Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestRoostTest extends Forest2RouteHero {
    ForestRoostTest() { super(WAIT_RUN_FRAMES); settlesAfterExit = true; } // the knot-room constructor does not settle: the last log is jumped into the exit and its landing is counted (D271)

    /** The room's left edge (#977): every x below is it plus the distance inside the room. */
    private static final float ROOM = RoomEdge.x("forest-2", "forest-roost");

    private static final float FLOOR = 304, LEDGE_TOP = 240, HERO_HEIGHT = 48;

    /** The start floor #1004 added (D310): the room is 192 px wider than it was, and everything of the old room lies this far right. */
    private static final float ADDED = 192;

    private static final float LEDGE_LEFT = ROOM + ADDED + 320, LEDGE_WIDTH = 64, LEDGE_HEIGHT = 16;

    /** The hero's centres under the ledge that no dive reaches (measured: 4799 to 4846; the ledge is 16 px higher since D167). */
    private static final float SAFE_LEFT = ROOM + ADDED + 320, SAFE_RIGHT = ROOM + ADDED + 364;

    /** A hero leaving a blast's reach runs this far from where he stood. */
    private static final float CLEAR_RUN = 90;

    private static final int SECOND = 60;

    /** The take-offs of the mastered route (the hero's frame x), as in {@code RoomReplayTest.ROOST_JUMPS}: the two logs, the thorn root, the log after the stone. */
    private static final float[] JUMPS = {ROOM + 10, ROOM + 126, ROOM + 266, ROOM + 801};

    /** Where a hero on the mastered pace who stops walking dies: in the beetle's reach, and under the stone. */
    private static final float STOP_AT_BEETLE = ROOM + ADDED + 390, STOP_AT_STONE = ROOM + ADDED + 596;

    /** Measured, pinned within 0.1 s: the mastered route and the two deaths (the card's times). */
    private static final float ROUTE_S = 7.13f, ROUTE_ASSIST_S = 7.55f, BEETLE_DEATH_S = 5.02f, STONE_DEATH_S = 6.1f; // #947: the stone strikes ahead of a runner (5.17 and 5.37 before)

    /** Past one whole patrol to and fro (224 px at 40 px/s each way, 11.2 s), so a start delayed this long meets every phase. */
    private static final int ALL_PHASES = 12 * SECOND;

    private Level level() { return h.room("forest-2", "forest-roost"); }

    private static FlyingBeetle beetle(Level level) {
        for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof FlyingBeetle b) return b;
        return null;
    }

    /**
     * Runs right after waiting {@code delay} frames at the entrance, jumps the thorn root, and stops for good at {@code stopX}
     * (never: NaN). Returns the seconds to the exit, the negative seconds to the hit, or 0 when neither came in 20 s.
     */
    private float run(int delay, float stopX) {
        Level level = level();
        int jumped = 0;
        for (int f = 0; f < SECOND * 20; f++) {
            h.held.clear(); h.pressed.clear();
            float x = level.player.position.x;
            if (f >= delay && !(x >= stopX) && !(Float.isNaN(stopX) && ScriptedAnswers.shardsAhead(level))) h.held.add(Input.Keys.D);
            if (jumped < JUMPS.length && x >= JUMPS[jumped] && level.player.isOnGround()) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); jumped++; }
            level.update(STEP);
            if (level.player.isGotHit()) return -(f + 1) * STEP;
            if (level.atRoomExit()) return (f + 1) * STEP;
        }
        return 0;
    }

    @Test void runningThroughClearsTheRoomAtEveryPhaseOfThePatrolWithAndWithoutTheAssist() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            float route = longer ? ROUTE_ASSIST_S : ROUTE_S; // the stone he waits for falls later with the assist
            assertEquals(route, run(0, Float.NaN), .1f, "the card's mastered time (assist " + longer + ")");
            for (int delay = 5; delay <= ALL_PHASES; delay += 5)
                assertEquals(route + delay * STEP, run(delay, Float.NaN), .1f, "walked out of every blast, started " + delay + " frames late, assist " + longer);
        }
    }

    /** #705: at 129 px/s a hero must still be caught by the root he walks into (the zone grew from 64 to 80 px with his speed); he jumps the two logs before it (#1004) and not the root. */
    @Test void aWalkerWhoDoesNotJumpTheThornRootIsHit() {
        Level level = level();
        int jumped = 0;
        for (int f = 0; f < SECOND * 8 && !level.player.isGotHit(); f++) {
            h.held.clear(); h.pressed.clear();
            h.held.add(Input.Keys.D);
            if (jumped < 2 && level.player.position.x >= JUMPS[jumped] && level.player.isOnGround()) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); jumped++; }
            level.update(STEP);
        }
        assertTrue(level.player.isGotHit(), "walked through the thorn root to " + level.player.position);
        assertTrue(level.player.position.x < ROOM + ADDED + 204, "hit at the root, not later: " + level.player.position);
        h.held.clear();
    }

    /** #1004 (D310): a hero who walks into the first log stands against it, and the room asks for four jumps, three in a row beside the root (D271, counted by {@code JumpRules}). */
    @Test void aLogStopsAWalkerAndTheRouteAsksForFourJumpsAndAChainOfThree() {
        Level level = level();
        h.held.add(Input.Keys.D);
        for (int f = 0; f < SECOND * 3; f++) level.update(STEP);
        assertTrue(level.player.position.x < ROOM + 64, "stands against the first log: " + level.player.position);
        h.held.clear();
        int[] jumpsAndChain = jumpsAndChain("forest-roost", l -> roostHero(true));
        assertEquals(4, jumpsAndChain[0], "jumps");
        assertEquals(3, jumpsAndChain[1], "chain");
    }

    @Test void theBeetleCommitsOnTheMasteredRouteAtEveryPhaseSoItsDiveIsSeen() {
        for (int delay = 0; delay <= ALL_PHASES; delay += 5) {
            Level level = level();
            FlyingBeetle b = beetle(level);
            Set<FlyingBeetle.State> seen = EnumSet.noneOf(FlyingBeetle.State.class);
            int jumped = 0;
            for (int f = 0; f < SECOND * 20 && !level.atRoomExit(); f++) {
                h.held.clear(); h.pressed.clear();
                if (f >= delay && !ScriptedAnswers.shardsAhead(level)) h.held.add(Input.Keys.D);
                if (jumped < JUMPS.length && level.player.position.x >= JUMPS[jumped] && level.player.isOnGround()) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); jumped++; }
                level.update(STEP);
                seen.add(b.state());
            }
            assertTrue(seen.containsAll(EnumSet.of(FlyingBeetle.State.NOTICE, FlyingBeetle.State.WINDUP, FlyingBeetle.State.DIVE)),
                "the beetle is a beat of the route: it notices, draws its dive and dives behind him, started " + delay + " frames late: " + seen);
        }
    }

    @Test void stoppingUnderTheBeetleOrTheStoneDiesAtTheCardsTimes() {
        assertEquals(-BEETLE_DEATH_S, run(0, STOP_AT_BEETLE), .1f, "stopped under the beetle");
        assertEquals(-STONE_DEATH_S, run(0, STOP_AT_STONE), .1f, "ran on under the stone");
    }

    /** Stands the hero with his centre at {@code centre} on {@code surface} and updates; with {@code leaves} he runs once it winds up. */
    private boolean survivesAt(float centre, float surface, int leaves, Set<FlyingBeetle.State> seen) {
        Level level = level();
        FlyingBeetle b = beetle(level);
        level.player.position.set(centre - level.player.getWidth() / 2, surface - HERO_HEIGHT);
        level.player.velocity().setZero();
        boolean leaving = false;
        for (int f = 0; f < SECOND * 14; f++) {
            h.held.clear();
            leaving |= leaves != 0 && b.state() == FlyingBeetle.State.WINDUP;
            if (leaving && Math.abs(level.player.centerX() - centre) < CLEAR_RUN) h.held.add(leaves < 0 ? Input.Keys.A : Input.Keys.D);
            level.update(STEP);
            seen.add(b.state());
            if (level.player.isGotHit()) return false;
        }
        return true;
    }

    @Test void itFliesOverTheLedgeAndSinksBehindIt() {
        Level level = level();
        FlyingBeetle b = beetle(level);
        float line = b.floorY(), highest = line, left = b.position.x;
        for (int f = 0; f < SECOND * 12; f++) {
            level.update(STEP);
            highest = Math.min(highest, b.floorY());
            left = Math.min(left, b.position.x);
            Rectangle body = b.hitboxBoundsInto(new Rectangle());
            assertFalse(body.overlaps(new Rectangle(LEDGE_LEFT, LEDGE_TOP, LEDGE_WIDTH, LEDGE_HEIGHT)), "never through the ledge: " + body);
            if (body.x < LEDGE_LEFT + LEDGE_WIDTH && body.x + body.width > LEDGE_LEFT)
                assertEquals(LEDGE_TOP - FlyingBeetle.CLIMB_HEIGHT, b.floorY(), .01f, "this high over the ledge");
        }
        assertEquals(LEDGE_TOP - FlyingBeetle.CLIMB_HEIGHT, highest, .01f);
        assertEquals(b.rangeNeg(), left, 1f, "past the ledge to its range end");
        assertTrue(b.routeBottom(left) > highest, "and down again behind it");
    }

    @Test void theFloorUnderTheLedgeIsSafeAndTheFloorOnEitherSideIsNot() {
        for (float centre = SAFE_LEFT; centre <= SAFE_RIGHT; centre += 4) {
            Set<FlyingBeetle.State> seen = EnumSet.noneOf(FlyingBeetle.State.class);
            assertTrue(survivesAt(centre, FLOOR, 0, seen), "safe under the ledge at centre " + centre);
            assertFalse(seen.contains(FlyingBeetle.State.WINDUP), "never committed to at centre " + centre);
        }
        for (float centre : new float[]{ROOM + ADDED + 224, ROOM + ADDED + 256, ROOM + ADDED + 292, ROOM + ADDED + 312, ROOM + ADDED + 376, ROOM + ADDED + 408})
            assertFalse(survivesAt(centre, FLOOR, 0, EnumSet.noneOf(FlyingBeetle.State.class)), "beside the ledge it dives at him, centre " + centre);
    }

    @Test void noDiveItCommitsToStopsShortOnTheLedgesCorners() {
        for (float centre = SAFE_LEFT - 32; centre <= SAFE_RIGHT + 32; centre++) {
            Set<FlyingBeetle.State> seen = EnumSet.noneOf(FlyingBeetle.State.class);
            boolean safe = survivesAt(centre, FLOOR, 0, seen);
            assertFalse(safe && seen.contains(FlyingBeetle.State.WINDUP), "a committed dive reaches a hero who stays, centre " + centre);
        }
    }

    @Test void aBlastBesideTheLedgeCanBeLeft() {
        for (float centre : new float[]{ROOM + ADDED + 270, ROOM + ADDED + 310, ROOM + ADDED + 400})
            for (int way : new int[]{-1, 1})
                assertTrue(survivesAt(centre, FLOOR, way, EnumSet.noneOf(FlyingBeetle.State.class)), "left from centre " + centre + ", way " + way);
    }

    @Test void onTheLedgeItDivesFromAboveAndTheBoxCanBeLeft() {
        for (float centre = LEDGE_LEFT + 4; centre < LEDGE_LEFT + LEDGE_WIDTH; centre += 8) {
            Set<FlyingBeetle.State> seen = EnumSet.noneOf(FlyingBeetle.State.class);
            assertFalse(survivesAt(centre, LEDGE_TOP, 0, seen), "dived at on the ledge, centre " + centre);
            assertTrue(seen.contains(FlyingBeetle.State.DIVE), "by a dive: " + seen);
            for (int way : new int[]{-1, 1})
                assertTrue(survivesAt(centre, LEDGE_TOP, way, EnumSet.noneOf(FlyingBeetle.State.class)), "left from centre " + centre + ", way " + way);
        }
    }

    // -- forest-roost: the flying beetle, then the stone that strikes ahead (x 5096) --

    private static final float STONE_LEFT = ROOM + ADDED + 616, STONE_RIGHT = ROOM + ADDED + 632;

    /** Jumps the thorn root, runs out of the beetle's blast and stands short of the shards until the stone has landed. */
    private Hero roostHero(boolean looks) {
        int[] jumped = {0};
        return (level, me) -> {
            if (!looks || !ScriptedAnswers.shardsAhead(level)) walk(true);
            if (jumped[0] < JUMPS.length && level.player.position.x >= JUMPS[jumped[0]] && level.player.isOnGround()) { jump(); jumped[0]++; }
        };
    }

    @Sweep
    @Test void theRoostRoomIsPassedFromEveryStart() { everyStartWaiting("forest-roost", level -> roostHero(true), 7.13f, 7.55f, WAIT_STARTS, STONE_RIGHT, 1.5f); }

    /** The same hero without looking: wherever the beetle is, the stone comes down on him. */
    @Test void anEvenRunThroughTheRoostIsHitByTheStone() {
        Level level = h.room("forest-2", "forest-roost");
        for (int delay = 0; delay < WAIT_STARTS; delay += 5) {
            assertEquals(-1, run(level, delay, l -> roostHero(false)), "start " + delay);
            Rectangle me = level.player.hitboxBounds();
            assertTrue(right(me) > STONE_LEFT && me.x < STONE_RIGHT, "under the column, start " + delay + ": " + me);
            assertNotEquals(FallingTrap.State.ARMED, find(level, FallingStone.class).state());
        }
    }

    /** A stop of {@code stop} frames, {@code after} frames past the stone's trigger. */
    private Hero stopper(int after, int stop) {
        Hero runner = roostHero(false);
        int[] since = {0};
        return (level, me) -> {
            if (find(level, FallingStone.class).state() != FallingTrap.State.ARMED) since[0]++;
            if (since[0] <= after || since[0] > after + stop) runner.act(level, me);
        };
    }

    @Test void aStopOfThreeTenthsOfASecondPassesTheRoostsStone() {
        Level level = h.room("forest-2", "forest-roost");
        for (int delay = 0; delay < WAIT_STARTS; delay += 15)
            for (int after : new int[]{0, 15, 30})
                assertTrue(run(level, delay, l -> stopper(after, 18)) > 0, "start " + delay + ", a stop " + after + " frames after the trigger");
    }

    /** Whether a hero who stops for good with his left edge at {@code at} dies in 8 s, for one start in {@code delay} frames. */
    private boolean standDies(Level level, float at, int delay) {
        Hero runner = roostHero(true);
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        h.held.clear(); h.pressed.clear();
        for (int f = 0; f < delay; f++) level.update(STEP);
        for (int f = 0; f < 60 * 8; f++) {
            frame(level, (l, me) -> { if (me.x < at) runner.act(l, me); });
            if (dead(level)) return true;
        }
        return false;
    }

    /** The beetle punishes a long stand right behind the ledge; from the stone's zone on it has burst behind him, so a stop there is free. */
    @Test void aLongStandIsPunishedBehindTheLedgeButNotInTheStonesZone() {
        Level level = h.room("forest-2", "forest-roost");
        int behindLedge = 0, inZone = 0, starts = 0;
        for (int delay = 0; delay < WAIT_STARTS; delay += 30) {
            starts++;
            if (standDies(level, ROOM + ADDED + 390, delay)) behindLedge++;
            if (standDies(level, ROOM + ADDED + 510, delay)) inZone++;
        }
        System.out.println("KNOT roost stands: " + behindLedge + " of " + starts + " die behind the ledge, " + inZone + " in the zone");
        assertTrue(behindLedge * 2 > starts, "most stands behind the ledge die: " + behindLedge + " of " + starts);
        assertEquals(0, inZone);
    }
}
