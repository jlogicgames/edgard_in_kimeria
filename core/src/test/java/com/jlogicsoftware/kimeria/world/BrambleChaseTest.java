package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Settings;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.objects.BrambleChase;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The bramble chase (#957, D252) on chase-test.level: a room of 1700 px with its floor at y 304, the wall's front at x 56, its start line at x 220,
 * a pit at x 900 to 948, a red mob at x 1200 and the exit at x 1640; then an empty room. chase-boss.level puts the boss in the second room.
 */
class BrambleChaseTest {
    private static final float STEP = HeadlessLevelHarness.STEP, FLOOR = 304, FRONT = 56, START = 220, ROOM_END = 1700, EXIT = 1640, PIT = 900, PIT_END = 948;
    private static final float START_RUN = 206;
    @TempDir Path directory;
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private final Rectangle view = new Rectangle(0, 0, 640, 368);

    @BeforeEach void setUp() { h.setUp(); h.playSounds = true; }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    private Level room() { return h.room("chase-test", "run", () -> view); }
    private void frame(Level level) { level.update(STEP); h.pressed.clear(); }
    private void frames(Level level, float seconds) { for (int i = 0, n = Math.round(seconds / STEP); i < n; i++) frame(level); }
    private static BrambleChase chase(Level level) {
        return level.objects.stream().filter(BrambleChase.class::isInstance).map(BrambleChase.class::cast).findFirst().orElseThrow();
    }
    private static float centre(Level level) { return level.player.position.x + HeroBody.CENTRE; }
    private static boolean alive(Level level) { return !level.player.isGotHit(); }
    private Player hero() { return new Player(h.assets(), h.game(), 0, 0); }
    private void place(Level level, float bodyCentre) {
        level.player.position.set(bodyCentre - HeroBody.CENTRE, FLOOR - HeroBody.FEET);
        level.player.velocity().setZero();
        h.held.clear();
    }
    private void assist(boolean on) {
        Preferences prefs = new HeadlessPreferences(new FileHandle(directory.resolve("settings" + on + ".xml").toFile()));
        prefs.putBoolean(Settings.KEY_LONGER_TRAP_WARNINGS, on);
        h.game().trapWarnings().load(new Settings(prefs));
    }
    /** The wall on its way, the hero safely ahead of it. */
    private Level coming() {
        Level level = room();
        place(level, START + 60);
        for (int i = 0; i < 120 && chase(level).phase() != BrambleChase.Phase.CHASE; i++) frame(level);
        assertEquals(BrambleChase.Phase.CHASE, chase(level).phase());
        return level;
    }
    private static void removeMonsters(Level level) { level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance); }

    // ---- at rest ----

    @Test void standingShortOfTheLineForLongNeverStartsItAndNeverKills() {
        Level level = room();
        for (float x : new float[]{FRONT + BrambleChase.LASH_REACH + HeroBody.HALF, START - 2}) {
            place(level, x);
            for (int i = 0; i < 60 * 30; i++) {
                frame(level);
                assertTrue(alive(level), "past the torn line no cane reaches him");
            }
            assertEquals(BrambleChase.Phase.REST, chase(level).phase());
        }
        assertEquals(FRONT, chase(level).front());
        assertFalse(h.sounds.contains("chase_rustle"));
    }

    @Test void theRestingCanesComeOutAgainAndAgainNeverPastTheTornEarthAndKillNoFartherThanTheyAreDrawn() {
        Level level = room();
        BrambleChase c = chase(level);
        place(level, START - 2);
        float[] peak = new float[c.lashes()];
        Rectangle body = new Rectangle(0, 0, HeroBody.W, HeroBody.H);
        for (int i = 0; i < 60 * 6; i++) {
            frame(level);
            float longest = 0;
            for (int n = 0; n < c.lashes(); n++) {
                peak[n] = Math.max(peak[n], c.lashReach(n));
                longest = Math.max(longest, c.lashReach(n));
                assertTrue(c.lashReach(n) <= BrambleChase.LASH_REACH);
            }
            for (int y = 0; y < 340; y += 5) assertFalse(c.lethalTo(body.setPosition(FRONT + longest - BrambleChase.TIP_INSET, y)), "never ahead of the drawn cane (D10)");
        }
        for (float p : peak) assertTrue(p > 20, "every cane comes out");
        assertTrue(peak[0] > BrambleChase.LASH_REACH - 3, "the longest comes up to the torn line");
    }

    @Test void theRestingWallAndItsCanesKill() {
        Level level = room();
        place(level, FRONT - 4);
        frame(level);
        assertFalse(alive(level), "the wall itself, resting");
        assertTrue(h.sounds.contains("chase_lash"), "heard (D93)");
        Level other = room();
        place(other, FRONT + 20 + HeroBody.HALF);
        frames(other, 2 * BrambleChase.LASH_CYCLE);
        assertFalse(alive(other), "a cane over him comes out within a cycle");
    }

    // ---- the trigger and the warning ----

    @Test void theWarningLastsWhatTrapWarningsSaysAndIsHeardOnce() {
        for (boolean on : new boolean[]{false, true}) {
            assist(on);
            h.sounds.clear();
            Level level = room();
            place(level, START + 1);
            frame(level);
            BrambleChase c = chase(level);
            assertEquals(BrambleChase.Phase.WARNING, c.phase());
            float t = 0;
            while (c.phase() == BrambleChase.Phase.WARNING) {
                frame(level);
                t += STEP;
                if (c.phase() == BrambleChase.Phase.WARNING) assertTrue(c.front() <= FRONT, "it draws in");
            }
            assertEquals(TrapWarnings.DEFAULT_WARNING_SECONDS * (on ? 2 : 1), t, 2 * STEP);
            assertEquals(on ? 1 : 0, h.sounds.stream().filter("chase_rustle_long"::equals).count());
            assertEquals(on ? 0 : 1, h.sounds.stream().filter("chase_rustle"::equals).count());
        }
    }

    @Test void theLineCountsInTheAirToo() {
        Level level = room();
        level.player.position.set(START + 4 - HeroBody.CENTRE, 100);
        frame(level);
        assertEquals(BrambleChase.Phase.WARNING, chase(level).phase(), "a jump over the line does not cheat it");
    }

    @Test void aDeadHeroNeverStartsIt() {
        Level level = room();
        place(level, START - 30);
        level.player.collidedWithActor(false);
        assertFalse(alive(level));
        level.player.position.x = START + 10;
        frame(level);
        assertEquals(BrambleChase.Phase.REST, chase(level).phase());
    }

    // ---- the run ----

    @Test void itComesAtItsOwnSpeedToTheRoomsEndAndNothingStopsIt() {
        Level level = coming();
        BrambleChase c = chase(level);
        h.invulnerable = true;
        place(level, START + 60);
        float from = c.front(), t = 0;
        int objects = level.objects.size();
        while (c.front() < ROOM_END - 5) {
            h.held.add(Input.Keys.K); // he swings at it all the way
            if ((int) (t * 60) % 20 == 0) h.pressed.add(Input.Keys.K);
            place(level, START + 60);
            frame(level);
            t += STEP;
        }
        assertEquals((c.front() - from) / BrambleChase.SPEED, t, .05f, "104 px/s over the pit, the blocks, the mob, the hero and his sword");
        frames(level, 1f);
        assertEquals(ROOM_END, c.front(), .01f, "the far end");
        assertEquals(BrambleChase.Phase.CHASE, c.phase());
        assertEquals(objects, level.objects.size(), "it passes the mob and the stone and leaves them");
        h.invulnerable = false;
    }

    @Test void itKillsAtAnyHeightAndOnlyBehindItsDrawnTips() {
        Level level = coming();
        BrambleChase c = chase(level);
        Rectangle body = new Rectangle(0, 0, HeroBody.W, HeroBody.H);
        for (int y = 0; y <= 340; y += 10) {
            assertTrue(c.lethalTo(body.setPosition(c.lethalEdge() - 1, y)), "y " + y);
            assertFalse(c.lethalTo(body.setPosition(c.lethalEdge(), y)), "y " + y);
        }
        assertTrue(c.lethalEdge() < c.front());
        // and the hero himself, in the air
        level.player.position.set(c.front() - 30, 60);
        frame(level);
        assertFalse(alive(level));
        assertEquals(BrambleChase.Phase.CAUGHT, c.phase());
    }

    @Test void itStopsWhereItCaughtHimAndLashesOnce() {
        Level level = coming();
        h.sounds.clear();
        place(level, chase(level).front() + 30);
        for (int i = 0; i < 120 && alive(level); i++) { place(level, centre(level)); frame(level); }
        assertFalse(alive(level), "a hero who stands is taken");
        float at = chase(level).front();
        frames(level, .5f);
        assertEquals(at, chase(level).front(), "it stands where it caught him");
        assertEquals(1, h.sounds.stream().filter("chase_lash"::equals).count());
    }

    @Test void itWaitsWhileAnotherThingKillsHim() {
        Level level = coming();
        float at = chase(level).front();
        level.player.collidedWithActor(false);
        frames(level, .3f);
        assertEquals(at, chase(level).front(), 2 * BrambleChase.SPEED * STEP, "his death beat holds it");
        assertFalse(h.sounds.contains("chase_lash"));
    }

    @Test void theCreepIsHeardOftenerTheNearerItIs() {
        assertEquals(0, BrambleChase.creepStep(321));
        assertEquals(1, BrambleChase.creepStep(320));
        assertEquals(2, BrambleChase.creepStep(150));
        assertEquals(3, BrambleChase.creepStep(0));
        for (int i = 1; i < BrambleChase.CREEP_SECONDS.length; i++) {
            assertTrue(BrambleChase.CREEP_SECONDS[i] < BrambleChase.CREEP_SECONDS[i - 1]);
            assertTrue(BrambleChase.CREEP_VOLUMES[i] > BrambleChase.CREEP_VOLUMES[i - 1]);
        }
        int[] heard = new int[2];
        for (int n = 0; n < 2; n++) {
            Level level = coming();
            h.sounds.clear();
            for (int i = 0; i < 120; i++) { place(level, chase(level).front() + (n == 0 ? 400 : 60)); frame(level); }
            assertTrue(alive(level));
            heard[n] = (int) h.sounds.stream().filter("chase_creep"::equals).count();
            assertTrue(h.loudness.contains("chase_creep " + BrambleChase.CREEP_VOLUMES[n == 0 ? 0 : 3]), "louder the nearer it is");
        }
        assertTrue(heard[1] > heard[0], heard[0] + " far, " + heard[1] + " near");
    }

    @Test void itThrowsEarthAndLeavesAsItComesAndNoneAtRest() {
        Level resting = room();
        place(resting, START - 2);
        frames(resting, 2);
        assertEquals(0, chase(resting).specks().count());
        Level level = coming();
        frames(level, .3f);
        assertTrue(chase(level).specks().count() > 4);
        assertTrue(chase(level).specks().count() < BrambleChase.SPECK_CAPACITY, "the pool never fills");
    }

    @Test void aPausedGameDoesNotMoveIt() {
        Level level = coming();
        float at = chase(level).front();
        level.update(0f);
        assertEquals(at, chase(level).front(), "no time, no step");
    }

    // ---- the run against the hero's ----

    /** Runs right from {@code START_RUN}, jumping the pit, and stands still for {@code stop} s at x {@code stopAt}; whether he reached the exit. */
    private boolean run(float stop, float stopAt) {
        Level level = room();
        removeMonsters(level); // the wall alone: the mob is not what is measured
        place(level, START_RUN);
        float stopped = 0;
        for (int i = 0; i < 60 * 40; i++) {
            float x = centre(level);
            if (x >= EXIT) return true;
            h.held.clear();
            boolean standing = x >= stopAt && stopped < stop;
            if (standing) { stopped += STEP; level.player.velocity().x = 0; }
            else h.held.add(Input.Keys.D);
            if (x > PIT - 45 && x < PIT_END) { if (level.player.isOnGround()) h.pressed.add(Input.Keys.J); h.held.add(Input.Keys.J); }
            frame(level);
            if (!alive(level)) return false;
        }
        return false;
    }

    /** The longest stop that still reaches the exit, to 0.05 s. */
    private float budget(float stopAt) {
        float best = -1;
        for (float s = 0; s < 8; s += .05f) { if (!run(s, stopAt)) break; best = s; }
        return best;
    }

    @Test void anEvenRunReachesTheExitAndStaysAhead() {
        Level level = room();
        removeMonsters(level);
        place(level, START_RUN);
        float least = Float.MAX_VALUE;
        for (int i = 0; i < 60 * 20 && centre(level) < EXIT; i++) {
            h.held.clear();
            h.held.add(Input.Keys.D);
            float x = centre(level);
            if (x > PIT - 45 && x < PIT_END) { if (level.player.isOnGround()) h.pressed.add(Input.Keys.J); h.held.add(Input.Keys.J); }
            frame(level);
            assertTrue(alive(level), "at x " + x);
            least = Math.min(least, x - HeroBody.HALF - chase(level).front());
        }
        assertTrue(centre(level) >= EXIT);
        assertTrue(least > START_RUN - HeroBody.HALF - FRONT - 5, "never nearer than at the start: " + least);
    }

    /** The designer's number (docs/TRAPS.md, the card's stop budget): what a run of this room may stand still in all, at its end and right at its start. */
    @Test void theStopBudgetOfARoomOf1700Px() {
        float late = budget(EXIT - 60), early = budget(START + 20);
        assertEquals(LATE_BUDGET, late, .1f);
        assertEquals(EARLY_BUDGET, early, .1f);
        assertFalse(run(late + .3f, EXIT - 60), "a longer stop dies");
    }
    private static final float LATE_BUDGET = 4.6f, EARLY_BUDGET = 2.05f;

    // ---- resets (D221: every entry) ----

    private void assertFresh(Level level, BrambleChase old, String what) {
        BrambleChase c = chase(level);
        assertNotSame(old, c, what);
        assertEquals(BrambleChase.Phase.REST, c.phase(), what);
        assertEquals(FRONT, c.front(), what);
    }

    @Test void everyWayBackIntoTheRoomPutsItBehindItsLine() {
        Level level = coming();
        frames(level, .5f);
        BrambleChase first = chase(level);
        level.resetCurrentRoom(hero());
        assertFresh(level, first, "a retry");

        Level boss = h.room("chase-boss", "run", () -> view);
        place(boss, START + 60);
        frames(boss, 1f);
        BrambleChase ran = chase(boss);
        assertEquals(BrambleChase.Phase.CHASE, ran.phase());
        boss.prepareHealer();
        boss.returnForCollection(hero());
        assertFresh(boss, ran, "the way back for a collection, and a revisit");

        level.enterNextRoom(hero());
        assertTrue(level.objects.stream().noneMatch(BrambleChase.class::isInstance));
        assertFresh(room(), first, "Continue and Restart Level build a new level");
    }

    // ---- the load rules ----

    private static TiledObject object(String type, float x, float y, float w, float height, String... props) {
        TiledObject o = new TiledObject();
        o.type = type; o.x = x; o.y = y; o.width = w; o.height = height;
        for (int i = 0; i + 1 < props.length; i += 2) o.properties.put(props[i], props[i + 1]);
        return o;
    }
    private static TiledObject wall() { return object("BrambleChase", 0, 0, 56, 368, "start", "220"); }
    private static String problem(TiledObject o, float start, float entranceX, Rectangle exit, boolean side, TiledObject... others) {
        List<TiledObject> floor = List.of(object(null, 0, 304, 640, 64));
        return BrambleChase.problem(o, start, new Rectangle(0, 0, 640, 368), side, new Rectangle(entranceX, 276, HeroBody.W, HeroBody.H), exit, List.of(others), floor);
    }
    private static final Rectangle OUT = new Rectangle(600, 256, 32, 48);

    @Test void aGoodPlacementPassesAndEveryBadOneSaysWhy() {
        assertNull(problem(wall(), 220, 120, OUT, false));
        assertTrue(problem(object("BrambleChase", 16, 0, 56, 368), 220, 120, OUT, false).contains("left end"));
        assertTrue(problem(object("BrambleChase", 0, 16, 56, 352), 220, 120, OUT, false).contains("left end"));
        assertTrue(problem(object("BrambleChase", 0, 0, 56, 300), 220, 120, OUT, false).contains("left end"));
        assertTrue(problem(object("BrambleChase", 0, 0, 40, 368), 220, 120, OUT, false).contains("wide"));
        assertTrue(problem(wall(), 151, 120, OUT, false).contains("start line must stand at least"));
        assertNull(problem(wall(), 152, 110, OUT, false));
        assertTrue(problem(wall(), 220, 120, null, false).contains("exit"));
        assertTrue(problem(wall(), 600, 120, OUT, false).contains("before the room exit"));
        assertTrue(problem(wall(), 220, 103, OUT, false).contains("reach the room entrance"));
        assertTrue(problem(wall(), 220, 210, OUT, false).contains("before its start line"));
        assertTrue(problem(wall(), 220, 120, OUT, true).contains("side room"));
        assertTrue(problem(wall(), 220, 120, OUT, false, wall()).contains("not the only one"));
        assertNull(problem(wall(), 220, 120, OUT, false, object("RollingTrunk", 300, 256, 48, 48), object("Hedgehog", 400, 288, 16, 16), object("FallingStone", 300, 0, 16, 16)));
        for (String clocked : BrambleChase.CLOCKED_TYPES)
            assertTrue(problem(wall(), 220, 120, OUT, false, object(clocked, 300, 200, 16, 16)).contains("on a clock"), clocked);
    }

    @Test void theTornEarthNeedsFlatFloorAndTakesTheHighestOneNotOverTheEntrance() {
        Rectangle entrance = new Rectangle(120, 276, HeroBody.W, HeroBody.H);
        List<TiledObject> floor = new ArrayList<>(List.of(object(null, 0, 304, 80, 64), object(null, 80, 304, 500, 64), object(null, 0, 200, 500, 16)));
        assertEquals(304, BrambleChase.tornFloor(56, entrance, floor), "two blocks of one height join; a platform overhead is not the floor");
        assertTrue(Float.isNaN(BrambleChase.tornFloor(56, entrance, List.of(object(null, 90, 304, 500, 64)))));
        assertTrue(Float.isNaN(BrambleChase.tornFloor(56, entrance, List.of(object("QuickSand", 0, 304, 500, 64)))));
    }

    @Test void thePropertyIsReadStrictly() {
        assertEquals(220, BrambleChase.startOf(wall(), "x"));
        for (TiledObject bad : List.of(object("BrambleChase", 0, 0, 56, 368), object("BrambleChase", 0, 0, 56, 368, "start", "far"), object("BrambleChase", 0, 0, 56, 368, "start", "NaN"),
                object("BrambleChase", 0, 0, 56, 368, "start", "220", "speed", "90")))
            assertThrows(IllegalArgumentException.class, () -> BrambleChase.startOf(bad, "x"));
    }

    @Test void aBadMapFailsAtLoad() {
        assertTrue(assertThrows(IllegalArgumentException.class, () -> h.room("chase-clocked", "after", () -> view)).getMessage().contains("on a clock"));
    }
}
