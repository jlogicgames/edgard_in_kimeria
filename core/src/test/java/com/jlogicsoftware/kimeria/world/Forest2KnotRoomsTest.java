package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.FallingTrap;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The knots of forest-2 (#947, D220): in each of these rooms one spot where the floor and the air are both dangerous and only a short
 * window lets the hero through. {@link BlindRunnerTest} checks that a hero who runs blind does not pass; here a scripted hero who looks
 * before he acts passes with no charge, whenever he sets off, with and without the longer-warnings assist. He stands at the entrance for
 * 0 to {@link #STARTS} frames first; a start on which the script is caught is a start on which he waits for the next good one, and that
 * wait counts. World Y grows downward: the floor top is y 304. Scripted measurements, not playtests.
 */
class Forest2KnotRoomsTest {
    private static final float STEP = HeadlessLevelHarness.STEP, FLOOR = 304, LIMIT_SECONDS = 20f, PIN_MARGIN = 0.1f;
    /** Frames of waiting at the entrance that are tried: longer than one cycle of every bat, root, crawl and patrol here. */
    private static final int STARTS = 720;
    private static final int RUN_FRAMES = 60 * 30;

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    /** What the hero presses in a frame: the keys go into {@code h.held} and {@code h.pressed}. */
    private interface Hero { void act(Level level, Rectangle body); }

    /** The room-relative x of the body's left edge past which the knot lies behind him, and the frame the last run passed it. */
    private float knotX = Float.NaN;
    private int knotFrame;

    private void setLonger(boolean longer) {
        try {
            var field = TrapWarnings.class.getDeclaredField("longer");
            field.setAccessible(true);
            field.setBoolean(h.game().trapWarnings(), longer);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    /** Frames from setting off to the exit after {@code delay} frames at the entrance, or -1 for a death or a stuck hero. */
    private int run(Level level, int delay, Function<Level, Hero> hero) {
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        h.held.clear(); h.pressed.clear();
        knotFrame = 0;
        for (int f = 0; f < delay; f++) { level.update(STEP); if (dead(level)) return -1; }
        Hero script = hero.apply(level);
        for (int f = 1; f <= RUN_FRAMES; f++) {
            frame(level, script);
            if (dead(level)) return -1;
            if (knotFrame == 0 && level.player.hitboxBounds().x >= knotX) knotFrame = f;
            if (level.atRoomExit()) return f;
        }
        return -1;
    }

    private void frame(Level level, Hero script) {
        h.held.clear(); h.pressed.clear();
        script.act(level, level.player.hitboxBounds());
        level.update(STEP);
    }

    private static boolean dead(Level level) { return level.player.isGotHit() || level.ground.touchesDeadline(level.player.hitboxBounds()); }

    /**
     * Runs every start, normally and with the assist: the slowest time, its wait for a good start included, is pinned, and the way from
     * the knot (left edge past {@code knot}) to the exit is at most {@code finish} seconds.
     */
    private void everyStart(String room, float slowest, float slowestLonger, int minimumGoodStarts, float knot, float finish, Function<Level, Hero> hero) {
        knotX = knot;
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            Level level = h.room("forest-2", room);
            level.rangedStock.restore(0);
            int[] frames = new int[STARTS];
            int good = 0, next = -1, worst = 0, worstStart = 0, after = 0;
            for (int d = 0; d < STARTS; d++) {
                frames[d] = run(level, d, hero);
                if (frames[d] > 0) { good++; after = Math.max(after, frames[d] - knotFrame); }
            }
            for (int d = STARTS - 1; d >= 0; d--) {
                if (frames[d] > 0) next = d;
                if (next >= 0 && next - d + frames[next] > worst) { worst = next - d + frames[next]; worstStart = d; }
            }
            System.out.printf(Locale.ROOT, "KNOT %s: first %.2f s, slowest %.2f s (start %d), %d of %d starts at once, knot to exit %.2f s (longer=%s)%n",
                room, frames[0] * STEP, worst * STEP, worstStart, good, STARTS, after * STEP, longer);
            assertTrue(good >= minimumGoodStarts, room + ": " + good + " of " + STARTS + " starts pass at once, longer=" + longer);
            assertEquals(longer ? slowestLonger : slowest, worst * STEP, PIN_MARGIN, room + ": the slowest start, longer=" + longer);
            assertTrue(worst * STEP <= LIMIT_SECONDS, room + ": the slowest start keeps to 20 s");
            assertTrue(after * STEP <= finish, room + ": the knot is " + after * STEP + " s before the exit, longer=" + longer);
        }
        setLonger(false);
    }

    private void walk(boolean right) { h.held.add(right ? Input.Keys.D : Input.Keys.A); }
    private void jump() { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }
    private static float right(Rectangle body) { return body.x + body.width; }
    private static float feet(Rectangle body) { return body.y + body.height; }

    private void place(Level level, float left, float surface) {
        level.player.position.set(left - HeroBody.LEFT, surface - HeroBody.FEET);
        level.player.velocity().setZero();
        level.player.facingRight = true;
        h.held.clear(); h.pressed.clear();
    }

    /** One fresh press of the sword at a live monster just ahead of the grounded hero. */
    private final class Sword {
        private boolean swinging;
        void answer(Level level, Rectangle me) {
            boolean ahead = false;
            for (var o : level.objects) if (o instanceof Enemy<?> e && !e.isDefeated()) {
                Rectangle b = e.hitboxBounds();
                if (level.player.isOnGround() && b.x >= me.x && b.x - right(me) < 18 && b.y < feet(me) && b.y + b.height > me.y) ahead = true;
            }
            if (ahead && !swinging) h.pressed.add(Input.Keys.K);
            swinging = ahead;
        }
    }

    /** The left edges of the rooms this class plays (#977): every x below is one of them plus the distance inside the room. */
    private static final float ENTRY = RoomEdge.x("forest-2", "forest-entry"), WALLS = RoomEdge.x("forest-2", "forest-walls"), FISSURE = RoomEdge.x("forest-2", "forest-fissure"), ROOST = RoomEdge.x("forest-2", "forest-roost"),
        HOLLOW = RoomEdge.x("forest-2", "forest-hollow"), CANOPY = RoomEdge.x("forest-2", "forest-canopy"), GATE = RoomEdge.x("forest-2", "forest-gate");

    // -- forest-entry: the last pit (x 560-608) with a leg-hold on its far lip (x 624-656, its teeth x 628-652) --

    private static final float LIP = ENTRY + 560, TEETH_RIGHT = ENTRY + 652, STRIP_LEFT = ENTRY + 542, STRIP_RIGHT = ENTRY + 558;

    /** Jumps the cover, the stair's first step and the last pit (from the pit's lip), and stands short of the first leg-hold until it snaps empty. */
    private Hero entryHero(Level start) {
        Sword sword = new Sword();
        LegHold first = start.objects.stream().filter(LegHold.class::isInstance).map(LegHold.class::cast)
            .min(java.util.Comparator.comparingDouble(LegHold::getX)).orElseThrow();
        float[] takeOffs = {ENTRY + 97, ENTRY + 242, ENTRY + 552, ENTRY + 662};
        int[] next = {0};
        return (level, me) -> {
            float teeth = first.openBoxInto(new Rectangle()).x;
            boolean waits = feet(me) > FLOOR - 20 && right(me) < teeth && right(me) > teeth - 16 && first.phase() != LegHold.Phase.SHUT;
            if (!waits) walk(true);
            if (next[0] < takeOffs.length && me.x >= takeOffs[next[0]] && level.player.isOnGround()) { jump(); next[0]++; }
            sword.answer(level, me);
        };
    }

    @Sweep
    @Test void theEntryRoomIsPassedFromEveryStart() { everyStart("forest-entry", 5.95f, 6.37f, 600, TEETH_RIGHT, 1f, this::entryHero); }

    /** A running jump over the last pit from the body's left edge at {@code x}: true when he lives to reach the exit. */
    private boolean pitJumpLives(Level level, float x) {
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        // The first leg-hold stands just before the strip (its teeth x 500-524): it is snapped, so he may leave from its shut jaws too.
        for (var o : level.objects) if (o instanceof LegHold trap && trap.getX() < x) trap.snapFromAfar();
        for (int f = 0; f < 12; f++) level.update(STEP);
        place(level, x, FLOOR);
        boolean jumped = false, terraced = false;
        for (int f = 0; f < 120; f++) {
            h.held.clear(); h.pressed.clear();
            if (f > 5) walk(true);
            if (f > 5 && !jumped) { jump(); jumped = true; }
            else if (jumped && !terraced && level.player.isOnGround() && level.player.hitboxBounds().x >= ENTRY + 662) { jump(); terraced = true; } // the terrace at the exit (#974)
            level.update(STEP);
            if (dead(level)) return false;
            if (level.atRoomExit()) return true;
        }
        return false;
    }

    /** A short jump over the last pit lands in the second leg-hold's teeth; the strip by the lip from which the jump clears them is at least 16 px. */
    @Test void aShortJumpOverTheEntryRoomsLastPitLandsInTheTeeth() {
        Level level = h.room("forest-2", "forest-entry");
        float first = Float.NaN, last = Float.NaN;
        StringBuilder strip = new StringBuilder();
        for (float x = ENTRY + 500; x < LIP; x += 2) {
            boolean lives = pitJumpLives(level, x);
            strip.append(lives ? 'o' : 'x');
            if (lives) { if (Float.isNaN(first)) first = x; last = x; }
        }
        System.out.println("KNOT entry take-offs from x 500 in 2 px steps: " + strip);
        assertTrue(strip.toString().matches("x+o+x*"), "too early is the teeth, then every take-off to the lip clears them: " + strip);
        assertTrue(first <= STRIP_LEFT && last >= STRIP_RIGHT, "the strip: " + first + " to " + last);
    }

    // -- forest-walls: the bat between the walls --

    private Hero wallsHero() {
        ForestWallsRoute route = new ForestWallsRoute(false);
        Sword sword = new Sword();
        return (level, me) -> { route.drive(level, h.held, h.pressed); sword.answer(level, me); };
    }

    @Sweep
    @Test void theWallsRoomIsPassedFromEveryStart() { everyStart("forest-walls", 8.70f, 8.70f, STARTS, WALLS + 240, 3f, level -> wallsHero()); }

    private static Bat bat(Level level) {
        return level.objects.stream().filter(Bat.class::isInstance).map(Bat.class::cast).findFirst().orElse(null);
    }

    /** Frames of one whole flight of the bat down and up (y 48 to 144 and back at 50 px/s, 3.84 s). */
    private static final int BAT_CYCLE = 230;
    /** The leap is clear of the bat whenever it is sinking between these y at the take-off. */
    private static final float BAT_CLEAR_Y = 75, BAT_CLEAR_LOW_Y = 135;

    /** Stands on the top branch at the mastered take-off for {@code wait} frames and leaps: 'x' hit by the bat, 's' he stomps it and bounces on, 'o' clear of it. */
    private char leap(Level level, int wait) {
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        place(level, ForestWallsRoute.LEAP - HeroBody.HALF, ForestWallsRoute.A3_TOP);
        for (int f = 0; f < wait; f++) { level.update(STEP); assertFalse(dead(level), "the branch is out of the bat's reach, frame " + f); }
        for (int f = 0; f < 60; f++) {
            h.held.clear(); h.pressed.clear();
            walk(true);
            if (f == 0) jump();
            level.update(STEP);
            if (dead(level)) return 'x';
        }
        return bat(level) == null || bat(level).isDefeated() ? 's' : 'o';
    }

    /** In every cycle of the bat a leap at the wrong moment meets it, and the leap is clear all the while it sinks through the middle of its flight: over a second. */
    @Test void theLeapBetweenTheWallsIsClearWhileTheBatSinksInEveryCycle() {
        Level level = h.room("forest-2", "forest-walls");
        for (int cycle = 0; cycle < 3; cycle++) {
            StringBuilder moments = new StringBuilder();
            int clear = 0;
            for (int wait = 10 + cycle * BAT_CYCLE; wait < 10 + (cycle + 1) * BAT_CYCLE; wait += 4) {
                char leap = leap(level, wait);
                moments.append(leap);
                level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
                float was = 0;
                for (int f = 0; f < wait; f++) { was = bat(level).getY(); level.update(STEP); }
                if (bat(level).getY() > was && was >= BAT_CLEAR_Y && was <= BAT_CLEAR_LOW_Y) { assertEquals('o', leap, "the bat sinks past y " + was + " at frame " + wait); clear++; }
            }
            System.out.println("KNOT walls leaps by the bat's phase, 0.07 s steps: " + moments);
            assertTrue(clear * 4 * STEP >= 1.1f, "a readable window of 1.1 s: " + moments);
            assertTrue(moments.chars().filter(c -> c == 'x').count() * 4 * STEP >= 0.5f, "the bat catches a leap under it for half a second: " + moments);
        }
    }

    /** The way out of the gap (branch B1 and a jump to the second wall) passes the bat too: the hero waits on the gap's floor for a good moment, and every cycle has one. */
    @Test void theGapIsClimbedOutOfInEveryCycleOfTheBat() {
        Level level = h.room("forest-2", "forest-walls");
        StringBuilder moments = new StringBuilder();
        for (int wait = 0; wait < BAT_CYCLE; wait += 6) {
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            place(level, WALLS + 175, FLOOR);
            for (int f = 0; f < wait; f++) { level.update(STEP); assertFalse(dead(level), "the gap's floor is out of the bat's reach"); }
            ForestWallsRoute out = new ForestWallsRoute(true);
            boolean lives = true;
            for (int f = 0; f < 60 * 6 && lives && !out.onWall2(); f++) {
                frame(level, (l, me) -> out.drive(l, h.held, h.pressed));
                lives = !dead(level);
            }
            moments.append(lives && out.onWall2() ? 'o' : 'x');
        }
        System.out.println("KNOT walls climbs out of the gap by the bat's phase, 0.1 s steps: " + moments);
        assertTrue(moments.toString().contains("ooooo"), "half a second of good starts in a row: " + moments);
    }

    // -- forest-fissure: the first root, the pit (x 15424-15488), the branch the second root pierces --

    private Hero fissureHero(Level start) {
        ForestFissureRoute route = new ForestFissureRoute(start);
        return (level, me) -> route.drive(level, h.held, h.pressed);
    }

    @Sweep
    @Test void theFissureRoomIsPassedFromEveryStart() { everyStart("forest-fissure", 8.97f, 9.38f, STARTS, FISSURE + 540, 6f, this::fissureHero); }

    /** One unbroken run from beside the first root, setting off {@code wait} frames after it has sunk: lives on to the ledge. */
    private boolean rushLives(Level level, int wait) {
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        EmberFissure root = ForestFissureRoute.fissures(level).get(0);
        place(level, FISSURE + 384, FLOOR);
        boolean jetted = false;
        for (int f = 0; f < 60 * 8 && !(jetted && !root.jetActive()); f++) { jetted |= root.jetActive(); level.update(STEP); }
        for (int f = 0; f < wait; f++) level.update(STEP);
        for (int f = 0; f < 120; f++) {
            h.held.clear(); h.pressed.clear();
            Rectangle me = level.player.hitboxBounds();
            boolean ground = level.player.isOnGround();
            walk(true);
            if (ground && (right(me) >= ForestFissureRoute.PIT_JUMP && feet(me) > 300 || right(me) >= ForestFissureRoute.LEDGE_JUMP)) jump();
            level.update(STEP);
            if (dead(level)) return false;
            if (level.player.isOnGround() && feet(level.player.hitboxBounds()) <= ForestFissureRoute.LEDGE_TOP + 0.5f) return true;
        }
        return false;
    }

    /** He who goes as the first root sinks runs through in one go; he who dawdles meets the second root in the branch (or the first one's next thrust). */
    @Test void theFissureRoomsRushIsOpenOnlyRightAfterTheFirstRootSinks() {
        Level level = h.room("forest-2", "forest-fissure");
        StringBuilder waits = new StringBuilder();
        for (int wait = 0; wait <= 150; wait += 6) waits.append(rushLives(level, wait) ? 'o' : 'x');
        System.out.println("KNOT fissure rush, 0.1 s steps after the first root sinks: " + waits);
        assertTrue(waits.toString().startsWith("ooo"), "at least 0.2 s of grace: " + waits);
        int window = waits.indexOf("x");
        assertTrue(window > 0 && window <= 12, "and closed within 1.2 s: " + waits);
    }

    /** The second root's column never reaches a hero who stands on the branch's left end, where he lands: a missed window costs a wait, not the room. */
    @Test void theBranchHasAPlaceToWait() {
        Level level = h.room("forest-2", "forest-fissure");
        place(level, FISSURE + 524 - HeroBody.W, ForestFissureRoute.BRANCH_TOP);
        for (int f = 0; f < 60 * 10; f++) { level.update(STEP); assertFalse(dead(level), "frame " + f); }
        assertEquals(ForestFissureRoute.BRANCH_TOP, feet(level.player.hitboxBounds()), 0.5f);
    }

    // -- forest-roost: the flying beetle, then the stone that strikes ahead (x 5096) --

    private static final float ROOT_TAKE_OFF = ROOST + 91, STONE_LEFT = ROOST + 616, STONE_RIGHT = ROOST + 632;

    /** Jumps the thorn root, runs out of the beetle's blast and stands short of the shards until the stone has landed. */
    private Hero roostHero(boolean looks) {
        boolean[] jumped = {false};
        return (level, me) -> {
            if (!looks || !ScriptedAnswers.shardsAhead(level)) walk(true);
            if (!jumped[0] && me.x >= ROOT_TAKE_OFF && level.player.isOnGround()) { jump(); jumped[0] = true; }
        };
    }

    @Sweep
    @Test void theRoostRoomIsPassedFromEveryStart() { everyStart("forest-roost", 5.45f, 5.87f, STARTS, STONE_RIGHT, 1.5f, level -> roostHero(true)); }

    private static FallingStone stone(Level level) {
        return level.objects.stream().filter(FallingStone.class::isInstance).map(FallingStone.class::cast).findFirst().orElseThrow();
    }

    /** The same hero without looking: wherever the beetle is, the stone comes down on him. */
    @Test void anEvenRunThroughTheRoostIsHitByTheStone() {
        Level level = h.room("forest-2", "forest-roost");
        for (int delay = 0; delay < STARTS; delay += 5) {
            assertEquals(-1, run(level, delay, l -> roostHero(false)), "start " + delay);
            Rectangle me = level.player.hitboxBounds();
            assertTrue(right(me) > STONE_LEFT && me.x < STONE_RIGHT, "under the column, start " + delay + ": " + me);
            assertNotEquals(FallingTrap.State.ARMED, stone(level).state());
        }
    }

    /** A stop of {@code stop} frames, {@code after} frames past the stone's trigger. */
    private Hero stopper(int after, int stop) {
        Hero runner = roostHero(false);
        int[] since = {0};
        return (level, me) -> {
            if (stone(level).state() != FallingTrap.State.ARMED) since[0]++;
            if (since[0] <= after || since[0] > after + stop) runner.act(level, me);
        };
    }

    @Test void aStopOfThreeTenthsOfASecondPassesTheRoostsStone() {
        Level level = h.room("forest-2", "forest-roost");
        for (int delay = 0; delay < STARTS; delay += 15)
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
        for (int delay = 0; delay < STARTS; delay += 30) {
            starts++;
            if (standDies(level, ROOST + 390, delay)) behindLedge++;
            if (standDies(level, ROOST + 510, delay)) inZone++;
        }
        System.out.println("KNOT roost stands: " + behindLedge + " of " + starts + " die behind the ledge, " + inZone + " in the zone");
        assertTrue(behindLedge * 2 > starts, "most stands behind the ledge die: " + behindLedge + " of " + starts);
        assertEquals(0, inZone);
    }

    // -- forest-hollow: the second root (x 17580) and the rising swarm behind it (x 17616-17638), one jump over both --

    private static final float KNOT_LEFT = HOLLOW + 620, SWARM_RIGHT = HOLLOW + 678;

    private Hero hollowHero(Level start) {
        ForestHollowRoute route = new ForestHollowRoute(start);
        return (level, me) -> route.drive(level, h.held, h.pressed);
    }

    @Sweep
    @Test void theHollowRoomIsPassedFromEveryStart() { everyStart("forest-hollow", 13.57f, 13.57f, STARTS, SWARM_RIGHT, 2.9f, this::hollowHero); }

    /** The jump over the second root, standing before it, {@code wait} frames in: 'o' he lives to the exit, 'x' he does not; {@code walk}: he runs at the root without a jump. */
    private char overTheSecondRoot(Level level, int wait, boolean walk) {
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        place(level, HOLLOW + 584, FLOOR);
        for (int f = 0; f < wait; f++) { level.update(STEP); assertFalse(dead(level), "the place before the root is safe, frame " + f); }
        for (int f = 0; f < 120; f++) {
            h.held.clear(); h.pressed.clear();
            walk(true);
            if (f == 0 && !walk) jump();
            level.update(STEP);
            if (dead(level)) return 'x';
            if (level.player.hitboxBounds().x > SWARM_RIGHT + 16 && level.player.isOnGround()) return 'o'; // past the root and the swarm, on the floor before the steps (#974)
        }
        return 'x';
    }

    /** The reverse of the walk under the swarm it was before #947: the root stops a walker at every moment, and the jump clears the swarm only while it hangs low. */
    @Test void theSecondRootTurnsTheHollowsSwarmIntoAJumpWhileItIsLow() {
        Level level = h.room("forest-2", "forest-hollow");
        StringBuilder moments = new StringBuilder();
        for (int wait = 30; wait < 30 + 232; wait += 4) {
            moments.append(overTheSecondRoot(level, wait, false));
            assertEquals('x', overTheSecondRoot(level, wait, true), "nobody walks through, frame " + wait);
        }
        System.out.println("KNOT hollow jumps by the swarm's phase, 0.07 s steps: " + moments);
        int longest = 0;
        for (String open : moments.toString().split("x+")) longest = Math.max(longest, open.length());
        assertTrue(longest * 4 * STEP >= 0.8f, "a readable window: " + moments);
        assertTrue(moments.chars().filter(c -> c == 'x').count() * 4 * STEP >= 1f, "and it is shut while the swarm hangs high: " + moments);
    }

    // -- forest-canopy: the exploding root (x 2144-2160), then the stone that strikes ahead (x 2304) --

    private static final float CANOPY_STONE_LEFT = CANOPY + 1008, CANOPY_STONE_RIGHT = CANOPY + 1024;

    private Hero canopyHero(boolean coin) {
        ForestCanopyRoute route = new ForestCanopyRoute(coin);
        return (level, me) -> route.drive(level, h.held, h.pressed);
    }

    @Sweep
    @Test void theCanopyRoomIsPassedFromEveryStart() { everyStart("forest-canopy", 9.62f, 10.03f, 360, CANOPY_STONE_RIGHT, 1f, level -> canopyHero(false)); }

    /** The optional climb to the coin (#947): from every start, and back down and out alive. */
    @Sweep
    @Test void theCanopysCoinIsReachedFromEveryStart() { everyStart("forest-canopy", 12.40f, 12.82f, STARTS, CANOPY_STONE_RIGHT, 1.5f, level -> canopyHero(true)); }

    /** The same hero without looking: the stone comes down on him, on the floor or in a jump. */
    @Test void anEvenRunThroughTheCanopysEndIsHitByTheStone() {
        Level level = h.room("forest-2", "forest-canopy");
        for (boolean hops : new boolean[]{false, true}) for (float from = hops ? CANOPY + 874 : CANOPY + 944; from <= CANOPY + 944; from += 10) {
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            place(level, CANOPY + 870, FLOOR);
            boolean died = false, hopped = false;
            for (int f = 0; f < 120 && !died && !level.atRoomExit(); f++) {
                h.held.clear(); h.pressed.clear();
                walk(true);
                if (hops && !hopped && level.player.hitboxBounds().x >= from) { jump(); hopped = true; }
                level.update(STEP);
                died = dead(level);
            }
            assertTrue(died, (hops ? "a hop at x " + from : "a run from behind the root"));
        }
    }

    /** Between the root's blast (to x 2184) and the shards there is room to stand: the stone never reaches him there, and the wait is short. */
    @Test void theCanopysStoneLeavesAPlaceToWait() {
        Level level = h.room("forest-2", "forest-canopy");
        FallingStone stone = stone(level);
        float shards = stone.shardBounds().x;
        assertTrue(shards - (CANOPY + 888) >= 3 * HeroBody.W, "standing room between the blast and the shards: " + (shards - (CANOPY + 888)));
        for (float left = CANOPY + 890; left + HeroBody.W <= shards - 2; left += 10) {
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            place(level, left, FLOOR);
            for (int f = 0; f < 180; f++) { level.update(STEP); assertFalse(dead(level), "standing at x " + left + ", frame " + f); }
        }
    }

    // -- forest-gate: the leg-hold (teeth x 9876-9900), then the stone that strikes ahead (x 10004) --

    private static final float GATE_STONE_RIGHT = GATE + 644;

    /** Jumps the thorn root, strikes the RedMob, lets the leg-hold snap empty, stands short of the shards, holds Up by the lever and walks to the portal. */
    private Hero gateHero(boolean looks) {
        Sword sword = new Sword();
        float[] takeOffs = {GATE + 61, GATE + 136, GATE + 536, GATE + 711}; // the two blocks before the RedMob, the block after the jaws, the terrace at the portal (#974)
        int[] next = {0};
        return (level, me) -> {
            LegHold trap = level.objects.stream().filter(LegHold.class::isInstance).map(LegHold.class::cast).findFirst().orElseThrow();
            float teeth = trap.openBoxInto(new Rectangle()).x;
            boolean waits = right(me) < teeth && right(me) > teeth - 16 && trap.phase() != LegHold.Phase.SHUT;
            if (!waits && !(looks && ScriptedAnswers.shardsAhead(level))) walk(true);
            if (next[0] < takeOffs.length && me.x >= takeOffs[next[0]] && level.player.isOnGround()) { jump(); next[0]++; }
            if (level.player.canInteract()) h.held.add(Input.Keys.W);
            sword.answer(level, me);
        };
    }

    @Sweep
    @Test void theGateRoomIsPassedFromEveryStart() { everyStart("forest-gate", 8.40f, 9.23f, STARTS, GATE_STONE_RIGHT, 3f, level -> gateHero(true)); }

    @Test void anEvenRunOverTheGatesShutJawsIsHitByTheStone() {
        Level level = h.room("forest-2", "forest-gate");
        for (int delay = 0; delay < STARTS; delay += 15) {
            assertEquals(-1, run(level, delay, l -> gateHero(false)), "start " + delay);
            Rectangle me = level.player.hitboxBounds();
            assertTrue(right(me) > GATE + 628 - 16 && me.x < GATE_STONE_RIGHT + 16 || me.x < GATE + 524, "under the column (or caught before it), start " + delay + ": " + me);
        }
    }

    /** He may stop between the snapped jaws and the shards (room for one hero), also on the shut jaws, which never open under a foot; the open jaws kill him. */
    @Test void theGatesSecondStopIsPastTheJaws() {
        Level level = h.room("forest-2", "forest-gate");
        for (float at : new float[]{GATE + 502, GATE + 510, GATE + 554, GATE + 574}) {
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            for (var o : level.objects) if (o instanceof LegHold trap) trap.snapFromAfar();
            for (int f = 0; f < 12; f++) level.update(STEP);
            place(level, at, FLOOR);
            boolean stoneFell = false;
            for (int f = 0; f < 60 * 5; f++) { level.update(STEP); assertFalse(dead(level), "stopping with the left edge at x " + at + ", frame " + f); stoneFell |= stone(level).isSpent(); }
            assertTrue(stoneFell, "the stone he waited for has come down, from x " + at);
        }
        for (float at : new float[]{GATE + 502, GATE + 510}) {
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            place(level, at, FLOOR);
            level.update(STEP);
            assertTrue(dead(level), "on the open jaws, x " + at);
        }
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        FallingStone stone = stone(level);
        assertTrue(stone.shardBounds().x - (GATE + 524) >= 2 * HeroBody.W, "room for one between the jaws and the shards");
    }
}
