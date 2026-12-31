package com.jlogicsoftware.kimeria.world;

import org.junit.jupiter.api.Nested;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.testsupport.RouteHero;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.RangedStock;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.RedMob;
import com.jlogicsoftware.kimeria.entity.items.FireballRefill;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.RouteJumps;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * forest-1's first room (#375, D72, reworked under #500 for D105 and under #973 for D271): the first RedMob behind a fallen log it hops over (D336), a
 * pit, a second pit with a falling branch over its landing, a 32 px ledge and an exploding stump (both met in forest-0), then the refill.
 * The room starts at x {@link #ROOM_X}, is 1184 px wide (#973) and is
 * first in the Rooms list, which sets the play order. Y grows downward: floor top y 304.
 */
class Forest1MobTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    static final float ROOM_X = RoomEdge.x("forest-1", "forest-1-mob"), ROOM_END = ROOM_X + 1216, START_X = ROOM_X + 32, MOB_X = ROOM_X + 256, REFILL_X = ROOM_X + 1104, EXIT_X = ROOM_X + 1152, FLOOR = 304;
    /** The hero's centre wakes the mob in x ROOM_X + 208..304 (offNeg/offPos 3 tiles around its x). */
    private static final float WAKE_LEFT = ROOM_X + 208, WAKE_RIGHT = ROOM_X + 304, VIEW_W = 640;

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private final Set<Integer> held = h.held, pressed = h.pressed;

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void restoreGlobals() { h.restoreGlobals(); }

    private Player player() { return new Player(h.assets(), h.game(), 0, 0); }
    private Level room(int charges) {
        RangedStock stock = new RangedStock();
        stock.restore(charges);
        return new Level(h.assets(), h.game(), player(), "forest-1", Rectangle::new, stock);
    }
    private RedMob mob(Level l) { return l.objects.stream().filter(RedMob.class::isInstance).map(RedMob.class::cast).findFirst().orElse(null); }
    private FireballRefill refill(Level l) { return l.objects.stream().filter(FireballRefill.class::isInstance).map(FireballRefill.class::cast).findFirst().orElse(null); }
    /**
     * Take-off x (hero frame position) for the log (room x 208-240), pit one (512-560, #946), pit two (736-800), the ledge (864-912, 32 px) and the
     * stump (1008); the mastered route jumps all five (D105, D271).
     */
    static final float[] JUMPS = {ROOM_X + 140, ROOM_X + 376, ROOM_X + 472, ROOM_X + 716, ROOM_X + 835, ROOM_X + 976};
    private int nextJump;
    private void jumpAt(Level l) {
        if (nextJump < JUMPS.length && l.player.position.x >= JUMPS[nextJump] && l.player.isOnGround()) { held.add(Input.Keys.J); nextJump++; }
    }
    /** Walks (jumping the log) to hero frame position {@code stopX}, stands still, and returns the seconds until he is hit, or -1 after 20 s. */
    private float standAt(float stopX) {
        Level l = room(0);
        nextJump = 0;
        for (int f = 0; f < 60 * 20; f++) {
            held.clear(); pressed.clear();
            if (l.player.position.x < stopX) { held.add(Input.Keys.D); if (nextJump < 5) jumpAt(l); }
            l.update(STEP);
            if (l.player.isGotHit()) return (f + 1) * STEP;
        }
        return -1;
    }
    /**
     * The card's retry costs: standing on the near end of the log inside the whip's reach (2.08 s), and standing beside the stump
     * when it blows. Since D173 the walking mob is under the jump on to the middle of the log and is stomped (a death there at
     * 2.07 s before).
     */
    @Test void theRetryCostsTheCardStates() {
        assertEquals(2.08f, standAt(ROOM_X + 210), 0.1f, "on the log, inside the whip");
        assertEquals(-1f, standAt(ROOM_X + 225), 0.0f, "on the middle of the log: he comes down on the mob");
        assertEquals(8.00f, standAt(ROOM_X + 1024), 0.1f, "beside the stump when it blows");
        assertEquals(3.02f, standAt(ROOM_X + 180), 0.1f, "short of the log but inside the range: the mob hops over the log (D336)");
        assertEquals(-1f, standAt(ROOM_X + 160), 0.0f, "short of the range nothing reaches him");
    }
    /** The card's "same 8.45 s for a hero who never swings": he jumps the log and the stump and is never hit. */
    @Test void aHeroWhoNeverSwingsStillReachesTheExitInTheMasteredTime() {
        Level l = room(0);
        nextJump = 0;
        int f = 0;
        while (!l.atRoomExit() && f++ < 60 * 20) {
            held.clear(); pressed.clear();
            held.add(Input.Keys.D);
            jumpAt(l);
            l.update(STEP);
            assertFalse(l.player.isGotHit(), "never hit at " + f * STEP + " s");
        }
        assertTrue(l.atRoomExit());
        assertEquals(8.45f, f * STEP, 0.1f);
        assertTrue(mob(l) == null || mob(l).isDefeated(), "he came down on the mob");
    }
    /**
     * D271 (#973): the log, the two thorn roots (#1105), pit one, pit two, the 32 px ledge and the exploding stump are the six jumps the room asks for; the exit is
     * reached without a seventh. The counts come from {@link RouteJumps} watching the same scripted hero as the beat time.
     */
    @Test void theMasteredRouteMakesSixCountedRequiredJumps() {
        Level l = room(0);
        RouteJumps watch = new RouteJumps();
        nextJump = 0;
        int f = 0;
        while (!l.atRoomExit() && f++ < 60 * 20) {
            held.clear(); pressed.clear();
            held.add(Input.Keys.D);
            jumpAt(l);
            l.update(STEP);
            watch.observe(l.player);
        }
        assertTrue(l.atRoomExit());
        List<Rectangle> solids = new ArrayList<>(), floorTraps = new ArrayList<>();
        for (var b : l.ground.collisionBlocks) if (!b.isWall()) solids.add(new Rectangle(b.getX(), b.getY(), b.getWidth(), b.getHeight()));
        floorTraps.add(new Rectangle(ROOM_X + 448, 280, 32, 24));   // the two thorn roots (#1105, D303)
        floorTraps.add(new Rectangle(ROOM_X + 1040, 288, 16, 16));
        assertEquals(6, watch.required(solids, floorTraps), "jumps");
    }

    /** From any spot on the floor short of the mob's range the sword stops short of it and it does not come (D336: inside the range it hops over the log). */
    @Test void fromTheFloorShortOfTheRangeTheSwordNeverReachesTheMob() {
        for (float stopX = ROOM_X + 120; stopX <= ROOM_X + 164; stopX += 2) {
            Level l = room(0);
            for (int f = 0; f < 60 * 8; f++) {
                held.clear(); pressed.clear();
                if (l.player.position.x < stopX) held.add(Input.Keys.D);
                else if (f % 30 == 0) pressed.add(Input.Keys.K);
                l.update(STEP);
            }
            Rectangle me = l.player.hitboxBounds();
            assertTrue(me.x + me.width <= ROOM_X + 208, "short of the log at " + stopX);
            assertFalse(l.player.isGotHit(), "the whip does not reach him at " + stopX);
            assertFalse(mob(l).isDefeated(), "the sword reached the mob from outside its range at " + stopX);
        }
    }
    private float centerX(Level l) { Rectangle b = l.player.hitboxBounds(); return b.x + b.width / 2; }

    @Test void theLevelStartsHereAndTheRoomHoldsOneRedMobTheRefillTheExitAndTheLogBranchAndStump() {
        Level l = room(0);
        assertEquals("forest-1-mob", l.currentRoomName());
        assertEquals(new Rectangle(ROOM_X, 0, ROOM_END - ROOM_X, 368), l.ground.bounds());
        assertEquals(START_X, l.player.position.x, 0.01f);
        RedMob m = mob(l);
        assertNotNull(m);
        assertEquals(MOB_X, m.getX(), 0.01f);
        assertEquals(1, l.objects.stream().filter(Enemy.class::isInstance).count(), "one enemy");
        FireballRefill r = refill(l);
        assertNotNull(r);
        assertEquals(REFILL_X, r.getX(), 0.01f);
        assertEquals(FLOOR - 16, r.getY() + r.getHeight(), 0.01f, "the refill floats one tile over the floor, in reach of a walking hero");
        assertTrue(l.ground.escalators.isEmpty(), "no machinery");
        assertTrue(l.ground.fallingPlatforms.isEmpty(), "no supports");
        assertEquals("", l.player.zoneHint(), "no hints (forest-1 has none, D33)");
        assertEquals("forest-1-deadfall", nextRoomName(l), "the deadfall room (#363) follows");
    }

    private String nextRoomName(Level l) { l.enterNextRoom(player()); return l.currentRoomName(); }

    /** The mob is in view from the entrance; the refill is out of view for as long as the mob is alive and the hero is in its range. */
    @Test void theRefillComesIntoViewOnlyAfterTheMob() {
        Level l = room(0);
        Vector2 cam = l.player.roomCameraTarget();
        assertTrue(cam.x <= MOB_X && MOB_X + 48 <= cam.x + VIEW_W, "the mob is on screen from the entrance");
        assertFalse(REFILL_X < cam.x + VIEW_W, "the refill is not");
        boolean actionWasDown = false, sawRefill = false, wokeMob = false;
        for (int f = 0; f < 60 * 20 && !l.atRoomExit(); f++) {
            held.clear(); pressed.clear();
            held.add(Input.Keys.D);
            jumpAt(l);
            boolean action = false;
            RedMob m = mob(l);
            if (m != null && !m.isDefeated()) {
                Rectangle e = m.hitboxBounds(), me = l.player.hitboxBounds();
                action = l.player.isOnGround() && e.x >= me.x && e.x - (me.x + me.width) < 18;
            }
            if (action && !actionWasDown) pressed.add(Input.Keys.K);
            actionWasDown = action;
            l.update(STEP);
            assertFalse(l.player.isGotHit(), "the sword takes the mob without a hit");
            float c = centerX(l);
            Vector2 view = l.player.roomCameraTarget();
            boolean refillInView = REFILL_X < view.x + VIEW_W;
            boolean mobAlive = mob(l) != null && !mob(l).isDefeated();
            if (c >= WAKE_LEFT && c <= WAKE_RIGHT) wokeMob = true;
            if (mobAlive && c <= WAKE_RIGHT) assertFalse(refillInView, "refill in view while the mob is met, hero centre " + c);
            if (refillInView) sawRefill = true;
        }
        assertTrue(wokeMob && sawRefill, "the walk woke the mob and then saw the refill");
        assertTrue(l.atRoomExit(), "reached the exit");
        assertTrue(mob(l) == null || mob(l).isDefeated());
        assertTrue(l.player.position.x + 48 >= EXIT_X, "at the exit");
    }

    /**
     * A hero short of a full stock takes the refill on the walk to the exit: the one with the new game's single charge (D339) leaves with two, one who
     * spent a charge of three gets it back. The mob is taken as a secured kill would be.
     */
    @Test void theRefillAddsAChargeOnTheWalkToTheExit() {
        for (int charges : new int[]{RangedStock.START, RangedStock.CAPACITY - 1}) walkOverTheRefill(charges);
    }

    private void walkOverTheRefill(int charges) {
        nextJump = 0;
        Level l = room(charges);
        mob(l).collidedWithActor(true);
        for (int f = 0; f < 60 * 20 && !l.atRoomExit(); f++) {
            held.clear(); pressed.clear();
            held.add(Input.Keys.D);
            jumpAt(l);
            l.update(STEP);
            assertFalse(l.player.isGotHit());
        }
        assertTrue(l.atRoomExit());
        assertEquals(charges + 1, l.rangedStock.count(), "the refill added its charge");
        assertTrue(refill(l) == null || refill(l).isRemoved(), "the refill is taken");
    }

    /** A blind runner passed this room too often (#946, {@link BlindRunnerTest}): a scripted hero who looks before he acts still passes it from every start, with and without the longer-warnings assist. */
    @Nested class EveryStart extends ThornRouteHero {
        EveryStart() { super("forest-1", WAIT_RUN_FRAMES); }

        /** The slowest start, pinned within 0.1 s. */
        private static final float SLOWEST_MOB_S = 9.25f;

        /** Walks right, jumping once from each of {@code takeOffs} (the body's right edge, rising), and swings at what he meets. */
        private Hero walker(float... takeOffs) {
            Sword sword = new Sword(true);
            int[] next = {0};
            return (level, me) -> {
                walk(true);
                if (next[0] < takeOffs.length && right(me) >= takeOffs[next[0]] && level.player.isOnGround()) { jump(); next[0]++; }
                sword.answer(level, me);
            };
        }

        // -- forest-1-mob (#973: room x 0 at Forest1MobTest.ROOM_X): the log, pit one (512-560), pit two (736-800), the ledge (864-912), the stump (1008) --

        @Sweep
        @Test void theMobRoomIsPassedFromEveryStart() { everyStartWaiting("forest-1-mob", level -> walker(Forest1MobTest.ROOM_X + 171, Forest1MobTest.ROOM_X + 407, Forest1MobTest.ROOM_X + 503, Forest1MobTest.ROOM_X + 747, Forest1MobTest.ROOM_X + 866, Forest1MobTest.ROOM_X + 1007), SLOWEST_MOB_S, SLOWEST_MOB_S, 690); }

        /** The route without the leap over the two thorn roots (#1105, D303), every other jump as it is. */
        private Hero noLeap() { return walker(Forest1MobTest.ROOM_X + 171, Forest1MobTest.ROOM_X + 503, Forest1MobTest.ROOM_X + 747, Forest1MobTest.ROOM_X + 866, Forest1MobTest.ROOM_X + 1007); }

        /** A hero who walks on at the two thorn roots dies there from every sampled start, with and without the longer-warnings assist (#1105, D303). */
        @Sweep
        @Test void theRootsLeftOutAreNotWalkedThrough() { passesFrom("forest-1-mob", "no jump over the roots at 448", level -> noLeap(), 0, 0); }

        /** What a death at the roots costs (D105): this long after setting off, at once and at the latest start. */
        @Sweep
        @Test void aDeathAtTheRootsIsPinned() { lateDeath("forest-1-mob", level -> noLeap(), 3.05f, 3.55f); }

        /** Pit one has a take-off strip (the mob's floor) and a landing strip of flat floor before pit two: both are at least 60 px. */
        @Test void theMobRoomsPitLeavesATakeOffStripOfAtLeastSixtyPixels() {
            float lo = Float.NaN, hi = Float.NaN;
            Level level = h.room("forest-1", "forest-1-mob");
            for (float x = Forest1MobTest.ROOM_X + 430; x <= Forest1MobTest.ROOM_X + 572; x += 2) {
                float takeOff = x;
                if (run(level, 0, l -> walker(Forest1MobTest.ROOM_X + 171, Forest1MobTest.ROOM_X + 407, takeOff, Forest1MobTest.ROOM_X + 747, Forest1MobTest.ROOM_X + 866, Forest1MobTest.ROOM_X + 1007)) > 0) { if (Float.isNaN(lo)) lo = x; hi = x; }
            }
            assertTrue(hi - lo >= 60, "the take-off strip of the pit: " + lo + " to " + hi);
        }
    }
}
