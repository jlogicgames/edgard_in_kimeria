package com.jlogicsoftware.kimeria.world;

import org.junit.jupiter.api.Nested;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.testsupport.RouteHero;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.objects.DeadfallTrap;
import com.jlogicsoftware.kimeria.entity.objects.ExplosiveTrap;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.ExpectedWarnings;
import com.jlogicsoftware.kimeria.testsupport.DrawLog;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.RouteJumps;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The trip-line deadfall (#363, D88) and its teaching room {@code forest-1-deadfall} (room 2 of forest-1, x 9312-10336, 1024 px wide since #973).
 * World Y grows downward: the floor's top is y 304, the rope knot P is at (9584, 230), 74 px above it; the log swings
 * left, at a hero coming from the entrance; the trip vine's box is x 9444-9460, y 299-304.
 */
class Forest1DeadfallTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final float ROOM_X = RoomEdge.x("forest-1", "forest-1-deadfall"), ROOM_END = ROOM_X + 1104, START_X = ROOM_X + 32, EXIT_X = ROOM_X + 1048, FLOOR = 304;
    private static final float P_X = ROOM_X + 272, P_Y = 230, VINE_LEFT = ROOM_X + 132, VINE_RIGHT = ROOM_X + 148;
    /** Player hitbox offset and size (Player.hitbox): body left = position.x + 18, body bottom = position.y + 48. */
    private static final float BODY_OFFSET_X = HeroBody.LEFT, BODY_W = HeroBody.W, BODY_H = HeroBody.H, BODY_BOTTOM = 48, VIEW_W = 640;
    private static final float HEAD = FLOOR - BODY_H;

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private final Set<Integer> held = h.held, pressed = h.pressed;

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void restore() throws Exception { setLonger(false); h.restoreGlobals(); }

    private Player player() { return new Player(h.assets(), h.game(), 0, 0); }
    private Level room() { return h.roomOf("forest-1", 1); }
    private DeadfallTrap trap(Level l) {
        return l.objects.stream().filter(DeadfallTrap.class::isInstance).map(DeadfallTrap.class::cast).findFirst().orElseThrow();
    }
    private void frame(Level l) { l.update(STEP); pressed.clear(); }
    private void step(Level l, boolean right, boolean jump) {
        held.clear();
        if (right) held.add(Input.Keys.D);
        if (jump) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }
        frame(l);
    }
    /** The first pit past the trunk (#946), x 9680-9728: the hero jumps it from its lip. */
    private static final float PIT_LEFT = ROOM_X + 368, PIT_RIGHT = ROOM_X + 416, PIT_TAKE_OFF = 12;
    private boolean atThePit(Level l) { return l.player.isOnGround() && bodyRight(l) >= PIT_LEFT - PIT_TAKE_OFF && l.player.hitboxBounds().x < PIT_LEFT; }
    /** The exploding stump (#973), 16 px wide at x 9824, 96 px past the pit: the hero jumps it from a few px before it (a window, swept below). */
    private static final float STUMP_X = ROOM_X + 512;
    private float stumpTakeOff = 24;
    private boolean atTheStump(Level l) { return l.player.isOnGround() && bodyRight(l) >= STUMP_X - stumpTakeOff && l.player.hitboxBounds().x < STUMP_X; }
    /**
     * The second pit (x 9936-10112, 176 px, more than a jump, D166) is crossed by two stacked one-way shelves (#973, D271), 64 px apart: tops y 240 and 176,
     * x 9976-10008 and 10000-10032. The hero jumps from the floor to the first, from it to the second and from the second out to the far floor.
     */
    private static final float PIT2_LEFT = ROOM_X + 624, PIT2_RIGHT = ROOM_X + 880, SHELF1_TOP = 240, SHELF2_TOP = 176;
    /** Body centre x from which the hero leaves the second shelf (a drop of 128 px to the far floor). */
    private float shelf2LeaveTakeOff = ROOM_X + 758;
    /** Body centre x from which the hero jumps from the floor to the first shelf, and from the first to the second (the sweep below moves the first). */
    private float shelf1TakeOff = ROOM_X + 588, shelf2TakeOff = ROOM_X + 684, leaveFirst = Float.NaN;
    private boolean atTheShelves(Level l) {
        if (!l.player.isOnGround()) return false;
        Rectangle b = l.player.hitboxBounds();
        float feet = b.y + b.height, c = b.x + b.width / 2f;
        if (feet > FLOOR - 1) return c >= shelf1TakeOff && c < PIT2_RIGHT;
        if (Math.abs(feet - SHELF1_TOP) < 1) return !Float.isNaN(leaveFirst) ? c >= leaveFirst : c >= shelf2TakeOff;
        if (Math.abs(feet - SHELF2_TOP) < 1) return c >= shelf2LeaveTakeOff;
        return false;
    }
    private void walkTowardsTheExit() { held.add(Input.Keys.D); }
    private boolean swinging;
    /** The sword for the RedMob at the exit: one fresh press when a live one is just ahead of the grounded hero (as RoomReplayTest does). */
    private boolean answerMob(Level l) {
        boolean action = false;
        for (var o : l.objects) if (o instanceof Enemy<?> e && !e.isDefeated()) {
            Rectangle b = e.hitboxBounds(), me = l.player.hitboxBounds();
            if (l.player.isOnGround() && b.x >= me.x && b.x - (me.x + me.width) < 18 && b.y < me.y + me.height && b.y + b.height > me.y) action = true;
        }
        if (action && !swinging) pressed.add(Input.Keys.K);
        swinging = action;
        return action;
    }
    private boolean alive(Level l) { return !l.player.isGotHit(); }
    private float bodyRight(Level l) { Rectangle b = l.player.hitboxBounds(); return b.x + b.width; }
    private float centre(Level l) { Rectangle b = l.player.hitboxBounds(); return b.x + b.width / 2f; }
    /** Stands the hero still on the floor with the body's left edge at {@code bodyLeft}. */
    private void place(Level l, float bodyLeft) { l.player.position.set(bodyLeft - BODY_OFFSET_X, FLOOR - BODY_BOTTOM); l.player.velocity().setZero(); held.clear(); }

    private void setLonger(boolean longer) throws Exception {
        var field = TrapWarnings.class.getDeclaredField("longer");
        field.setAccessible(true);
        field.setBoolean(h.game().trapWarnings(), longer);
    }

    // -- the room --

    @Test void theRoomHoldsOneTiedDeadfallAStoneAndARedMobBeforeTheExit() {
        Level l = room();
        assertEquals("forest-1-deadfall", l.currentRoomName());
        assertEquals(new Rectangle(ROOM_X, 0, ROOM_END - ROOM_X, 368), l.ground.bounds());
        assertEquals(START_X, l.player.position.x, 0.01f);
        assertEquals(1, l.objects.stream().filter(DeadfallTrap.class::isInstance).count());
        assertEquals(1, l.objects.stream().filter(Enemy.class::isInstance).count(), "the RedMob at the exit, a known enemy (D105)");
        assertTrue(l.ground.escalators.isEmpty() && l.ground.fallingPlatforms.isEmpty() && l.ground.ladders.isEmpty(), "no machinery");
        assertEquals("", l.player.zoneHint(), "no hints (forest-1 has none, D33)");
        DeadfallTrap t = trap(l);
        assertEquals(DeadfallTrap.Phase.TIED, t.phase());
        assertEquals(P_X, t.pivotX(), 0.01f);
        assertEquals(P_Y, t.pivotY(), 0.01f);
        assertEquals(FLOOR, t.floor(), 0.01f, "the floor line is 74 px under the knots");
        assertEquals(new Rectangle(VINE_LEFT, FLOOR - 5, 16, 5), t.vineBox());
        assertEquals(-1f, t.toward(), "swing=left: the log comes at a hero from the entrance");
        l.enterNextRoom(player());
        assertEquals("forest-1-escalators", l.currentRoomName(), "the escalator room follows (#500, D110)");
        l.enterNextRoom(player());
        assertEquals("forest-1-traps", l.currentRoomName(), "the trap course follows");
    }

    /**
     * One screen: the vine and the tied log, the trap this room teaches, are both in the camera's view from the entrance (D84). Since #973 the room is
     * 1024 px wide (a second pit, two shelves and the stump follow the trap), so the exit is no longer in that first view: the player walks on to it.
     */
    @Test void theTrapIsInViewFromTheEntrance() {
        Level l = room();
        Vector2 cam = l.player.roomCameraTarget();
        Rectangle tied = trap(l).logBoxAt(DeadfallTrap.TIED_DEGREES, new Rectangle());
        assertTrue(cam.x <= VINE_LEFT && tied.x + tied.width <= cam.x + VIEW_W,
            "camera x " + cam.x + " shows the vine and the tied log");
    }

    // -- trigger and warning --

    @Test void theVineTripsOnTheFirstPixelOfOverlapAndNotBefore() {
        Level l = room();
        place(l, VINE_LEFT - BODY_W);
        for (int i = 0; i < 60; i++) frame(l);
        assertEquals(DeadfallTrap.Phase.TIED, trap(l).phase(), "touching the vine's edge is not a trip");
        place(l, VINE_LEFT - BODY_W + 1);
        frame(l);
        assertEquals(DeadfallTrap.Phase.WARNING, trap(l).phase(), "one pixel of overlap trips it");
    }

    @Test void theWarningIsExactlyTheSharedD7LengthNormallyAndWithTheAssist() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            Level l = room();
            place(l, VINE_LEFT);
            frame(l);
            DeadfallTrap t = trap(l);
            assertEquals(DeadfallTrap.Phase.WARNING, t.phase());
            assertEquals(ExpectedWarnings.standard(longer), t.warningTotal(), 1e-6f, "the shared value, longer=" + longer);
            assertEquals(TrapWarnings.DEFAULT_WARNING_SECONDS * (longer ? 2f : 1f), t.warningTotal(), 1e-6f);
            int frames = 0;
            while (t.phase() == DeadfallTrap.Phase.WARNING && frames++ < 60 * 5) {
                assertEquals(frames * STEP < t.warningTotal() / 2f ? DeadfallTrap.FRAME_STRAIN : DeadfallTrap.FRAME_SLIP, t.logFrame(), 1,
                    "strain, then slip");
                frame(l);
            }
            assertEquals(t.warningTotal() * 60, frames, 2, "warning frames, longer=" + longer);
            assertEquals(DeadfallTrap.Phase.SWING, t.phase());
        }
    }

    // -- the swing: window and band --

    @Test void theLogIsAtBodyHeightOnlyFrom016To034SecondsAndWithin50PxOfTheKnots() {
        Level l = room();
        DeadfallTrap t = trap(l);
        Rectangle box = new Rectangle();
        float first = -1, last = -1, minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE;
        for (int i = 0; i <= 500; i++) {
            float time = i / 1000f;
            t.logBoxAt(DeadfallTrap.angleAt(time), box);
            if (box.y + box.height > HEAD) {
                if (first < 0) first = time;
                last = time;
                minX = Math.min(minX, box.x);
                maxX = Math.max(maxX, box.x + box.width);
            }
        }
        System.out.printf(java.util.Locale.ROOT, "deadfall body-height window %.3f-%.3f s, x %.1f..%.1f (P %.0f)%n", first, last, minX, maxX, P_X);
        assertEquals(0.16f, first, 0.005f);
        assertEquals(0.34f, last, 0.005f);
        assertTrue(minX >= P_X - 50.5f && maxX <= P_X + 50.5f, "band " + minX + ".." + maxX);
        t.logBoxAt(DeadfallTrap.TIED_DEGREES, box);
        assertTrue(box.y + box.height <= HEAD - 30, "tied, the log hangs 31 px over the head: underside " + (box.y + box.height));
        assertEquals(DeadfallTrap.SNAG_DEGREES, DeadfallTrap.angleAt(DeadfallTrap.SWING_SECONDS), 1e-4f);
    }

    /** A hero standing in the band is safe before the release and after the catch; only the swinging log kills. */
    @Test void nothingKillsBeforeTheReleaseOrAfterTheCatch() {
        Rectangle hero = new Rectangle(VINE_LEFT, FLOOR - BODY_H, BODY_W, BODY_H);
        float[] killedAt = {-1};
        float[] clock = {0};
        DeadfallTrap t = new DeadfallTrap(h.assets(), h.game().trapWarnings(), P_X - DeadfallTrap.PIVOT_X, P_Y - DeadfallTrap.PIVOT_Y, false,
            () -> hero, () -> { if (killedAt[0] < 0) killedAt[0] = clock[0]; }, quiet());
        t.update(STEP);
        assertEquals(DeadfallTrap.Phase.WARNING, t.phase());
        hero.x = P_X - BODY_W / 2f; // under the knots, in the middle of the band
        while (t.phase() == DeadfallTrap.Phase.WARNING) { assertFalse(t.isLethal()); t.update(STEP); clock[0] += STEP; }
        assertEquals(-1, killedAt[0], 0f, "no kill during the warning");
        while (t.phase() == DeadfallTrap.Phase.SWING) { t.update(STEP); clock[0] += STEP; }
        float swingStart = TrapWarnings.DEFAULT_WARNING_SECONDS;
        assertTrue(killedAt[0] > swingStart + 0.15f && killedAt[0] < swingStart + 0.35f, "killed in the window, at " + killedAt[0]);
        killedAt[0] = -1;
        hero.set(t.snagX() - BODY_W / 2f, FLOOR - BODY_H, BODY_W, BODY_H);
        for (int i = 0; i < 600; i++) t.update(STEP);
        assertEquals(DeadfallTrap.Phase.CAUGHT, t.phase());
        assertEquals(-1, killedAt[0], 0f, "the caught log hangs over the head: harmless");
        assertEquals(0f, t.lethalBounds().width, 0f);
    }

    /**
     * Review of #363: the log must not jump at the catch. The swing ends at rest (eased) with the ropes across the snag's tip,
     * then the log eases in under the snag; the drawn centre moves less than {@value #CATCH_STEP_MAX} px per frame from three
     * frames before the catch until it hangs still, and the caught pose is reached and kept.
     */
    @Test void theLogDoesNotJumpAtTheCatch() {
        Rectangle hero = new Rectangle(VINE_LEFT, FLOOR - BODY_H, BODY_W, BODY_H);
        DeadfallTrap t = new DeadfallTrap(h.assets(), h.game().trapWarnings(), P_X - DeadfallTrap.PIVOT_X, P_Y - DeadfallTrap.PIVOT_Y, false,
            () -> hero, () -> { }, quiet());
        t.update(STEP);
        hero.x = -10_000; // out of the way after the trip
        while (t.phase() != DeadfallTrap.Phase.SWING) t.update(STEP);
        while (t.swingTime() < DeadfallTrap.SWING_SECONDS - CATCH_WINDOW_FRAMES * STEP) t.update(STEP);
        float x = t.logCentreX(), y = t.logCentreY(), largest = 0;
        int frames = CATCH_WINDOW_FRAMES + (int) Math.ceil(DeadfallTrap.SETTLE_SECONDS / STEP) + CATCH_WINDOW_FRAMES;
        for (int i = 0; i < frames; i++) {
            t.update(STEP);
            float nx = t.logCentreX(), ny = t.logCentreY();
            largest = Math.max(largest, (float) Math.hypot(nx - x, ny - y));
            x = nx; y = ny;
        }
        System.out.printf(java.util.Locale.ROOT, "deadfall catch: largest drawn step %.2f px/frame%n", largest);
        assertEquals(DeadfallTrap.Phase.CAUGHT, t.phase());
        assertTrue(largest < CATCH_STEP_MAX, "the log moved " + largest + " px in one frame across the catch");
        assertEquals(t.snagX(), t.logCentreX(), 1e-3f, "it hangs under the snag");
        assertEquals(t.snagY() + DeadfallTrap.CAUGHT_BELOW_SNAG, t.logCentreY(), 1e-3f);
        assertTrue(t.logCentreY() + DeadfallTrap.LOG_HEIGHT / 2f <= HEAD - 13, "above head height once caught");
    }
    private static final int CATCH_WINDOW_FRAMES = 3;
    private static final float CATCH_STEP_MAX = 3f;

    // -- the counters, played through the room --

    /** When set, {@link #jumpRun} hands every frame to D271's jump counter (the route test below). */
    private RouteJumps watch;

    /** Walks right from the entrance, jumping once when the body's right edge is {@code gap} px before the vine; frames to the exit, or -1 on death. */
    private int jumpRun(Level l, float gap) {
        boolean jumped = false;
        for (int f = 0; f < 60 * 20; f++) {
            boolean jump = !jumped && bodyRight(l) >= VINE_LEFT - gap && l.player.isOnGround();
            jumped |= jump;
            jump |= atThePit(l) || atTheStump(l) || atTheShelves(l);
            held.clear();
            if (jump) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }
            walkTowardsTheExit();
            answerMob(l);
            frame(l);
            if (watch != null) watch.observe(l.player);
            if (!alive(l)) return -1;
            if (l.atRoomExit()) return f + 1;
        }
        return -1;
    }

    /** The mastered route, jumping the vine, from the entrance to the exit: the room card's beat time (D105). */
    static final float MASTERED_S = 8.15f;

    @Test void jumpingTheVineFiresNothingAndReachesTheExitFromAWideTakeOffWindow() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            float lo = Float.MAX_VALUE, hi = -1;
            int best = Integer.MAX_VALUE;
            for (int gap = 0; gap <= 60; gap += 2) {
                Level l = room();
                int frames = jumpRun(l, gap);
                if (frames > 0 && trap(l).phase() == DeadfallTrap.Phase.TIED) { lo = Math.min(lo, gap); hi = Math.max(hi, gap); best = Math.min(best, frames); }
            }
            System.out.printf(java.util.Locale.ROOT, "deadfall jump take-offs %.0f-%.0f px before the vine, route %.2f s (longer=%s)%n", lo, hi, best * STEP, longer);
            assertTrue(lo <= 10 && hi >= 30, "a take-off window of at least 20 px: " + lo + ".." + hi);
            assertTrue(best * STEP < 20f, "the mastered route fits D19");
            if (!longer) assertEquals(MASTERED_S, best * STEP, 0.1f, "the mastered route (D105's beat time), pinned within 0.1 s");
        }
    }

    /**
     * D271 (#973): the mastered route asks for five counted jumps, seen by {@link RouteJumps}: the 48 px pit (x 9680-9728), the exploding stump (x 9824, listed
     * as a floor trap), the two stacked shelves (x 9976 and 10048, tops y 240 and 176, 64 px apart) and the leap from the upper shelf over the rest of the
     * 256 px pit (x 9936-10192). The vine is jumped too, but a hero may trip it and wait, so it is no required jump and no floor trap is listed for it.
     */
    @Test void theMasteredRouteMakesFiveCountedRequiredJumps() {
        watch = new RouteJumps();
        Level l = room();
        int frames = jumpRun(l, 30);
        assertTrue(frames > 0, "the route reaches the exit");
        assertEquals(MASTERED_S, frames * STEP, 0.1f, "the same route as the beat time");
        List<Rectangle> solids = new ArrayList<>(), floorTraps = new ArrayList<>();
        for (var b : l.ground.collisionBlocks) if (!b.isWall()) solids.add(new Rectangle(b.getX(), b.getY(), b.getWidth(), b.getHeight()));
        floorTraps.add(new Rectangle(STUMP_X, FLOOR - 16, 16, 16));
        assertEquals(5, watch.required(solids, floorTraps), "jumps");
        watch = null;
    }

    /**
     * Both shelves are needed: the pit is 256 px, and no jump from the first shelf (64 px up) crosses it, so every hero who gets over it has stood on the
     * second shelf. Swept over every take-off along the first shelf.
     */
    @Test void noJumpFromTheFirstShelfCrossesThePitWithoutTheSecond() {
        for (float leave = ROOM_X + 668; leave <= ROOM_X + 708; leave += 2) {
            Level l = room();
            leaveFirst = leave;
            boolean crossed = false, onSecond = false;
            for (int f = 0; f < 60 * 14 && alive(l) && !crossed; f++) {
                held.clear();
                if (atThePit(l) || atTheStump(l) || atTheShelves(l) || f < 400 && bodyRight(l) >= VINE_LEFT - 30 && l.player.isOnGround() && centre(l) < VINE_LEFT) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }
                walkTowardsTheExit(); answerMob(l); frame(l);
                Rectangle b = l.player.hitboxBounds();
                if (l.player.isOnGround() && Math.abs(b.y + b.height - SHELF2_TOP) < 1) onSecond = true;
                crossed = l.player.isOnGround() && centre(l) > PIT2_RIGHT;
            }
            assertTrue(!crossed || onSecond, "crossed the pit without the second shelf, leaving the first at " + leave);
        }
        leaveFirst = Float.NaN;
    }

    /** The first step is not a knife edge: jumping from the floor at any body-centre x of the window reaches the exit, with the longer-warnings assist too. */
    @Test void theFirstShelfIsReachedFromAWindowOfTheFloor() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            float lo = Float.NaN, hi = Float.NaN;
            for (float x = ROOM_X + 528; x <= ROOM_X + 628; x += 1) {
                shelf1TakeOff = x;
                if (jumpRun(room(), 30) > 0) { if (Float.isNaN(lo)) lo = x; hi = x; }
            }
            System.out.printf(java.util.Locale.ROOT, "deadfall: the first shelf is reached from body centre x %.0f to %.0f (longer=%s)%n", lo, hi, longer);
            assertTrue(hi - lo >= 30, "a take-off window of at least 30 px for the first shelf: " + lo + " to " + hi);
        }
    }

    /** The stump is not a knife edge either: from {@code stumpTakeOff} 0 to the window's end px before it the jump clears it, never touching the trigger, with either warning. */
    @Test void theStumpIsJumpedFromAWindowAndNeverTouched() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            float lo = Float.NaN, hi = Float.NaN;
            for (float t = 0; t <= 80; t += 1) {
                stumpTakeOff = t;
                Level l = room();
                int frames = jumpRun(l, 30);
                boolean clean = frames > 0 && stump(l).isIntact();
                if (clean) { if (Float.isNaN(lo)) lo = t; hi = t; }
            }
            System.out.printf(java.util.Locale.ROOT, "deadfall: the stump is jumped from %.0f to %.0f px before it (longer=%s)%n", lo, hi, longer);
            assertTrue(hi - lo >= 20, "a take-off window of at least 20 px for the stump: " + lo + " to " + hi);
        }
    }
    private ExplosiveTrap stump(Level l) { return l.objects.stream().filter(ExplosiveTrap.class::isInstance).map(ExplosiveTrap.class::cast).findFirst().orElseThrow(); }

    /**
     * Walks the mastered route without the sword (the vine, the pit, the stump and the shelves jumped) until the hero frame's x reaches {@code stopX}
     * and stands; with {@code stumpJumped} false he does not jump the stump. Seconds until he is hit, or -1 after 20 s.
     */
    private float swordlessDeath(float stopX, boolean stumpJumped) {
        Level l = room();
        boolean jumped = false;
        for (int f = 0; f < 60 * 20; f++) {
            boolean jump = !jumped && bodyRight(l) >= VINE_LEFT - 30 && l.player.isOnGround();
            jumped |= jump;
            jump |= atThePit(l) || stumpJumped && atTheStump(l) || atTheShelves(l);
            held.clear();
            if (jump) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }
            if (l.player.position.x < stopX) held.add(Input.Keys.D);
            frame(l);
            if (!alive(l)) return (f + 1) * STEP;
        }
        return -1;
    }

    /**
     * The card's retry costs: standing against the stump when it blows, standing under the stone past the second pit, walking on past the mob without a
     * swing, and walking into the swing at the entrance.
     */
    @Test void theRetryCostsTheCardStates() throws Exception {
        float stump = swordlessDeath(STUMP_X - BODY_OFFSET_X - BODY_W + 6, false);
        float stone = swordlessDeath(PIT2_RIGHT + 30 - BODY_OFFSET_X, true);
        float mob = swordlessDeath(Float.MAX_VALUE, true);
        System.out.printf(java.util.Locale.ROOT, "deadfall retry costs: stump %.2f s, stone %.2f s, mob %.2f s%n", stump, stone, mob);
        assertEquals(RETRY_STUMP, stump, 0.1f, "standing against the stump when it blows");
        assertEquals(RETRY_STONE, stone, 0.1f, "standing under the stone");
        assertEquals(RETRY_MOB, mob, 0.1f, "walking on past the mob without a swing");
        Level l = room();
        int f = 0;
        while (alive(l) && !l.atRoomExit() && f++ < 60 * 20) step(l, true, false);
        assertFalse(alive(l));
        assertEquals(1.30f, f * STEP, 0.1f, "walking into the swing");
    }
    private static final float RETRY_STUMP = 3.92f, RETRY_STONE = 7.85f, RETRY_MOB = 6.95f;

    @Test void aWalkerWhoTripsTheVineAndKeepsGoingIsHitWithEitherWarning() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            Level l = room();
            int f = 0;
            while (alive(l) && !l.atRoomExit() && f++ < 60 * 20) step(l, true, false);
            assertFalse(alive(l), "walking straight through is a hit, longer=" + longer);
            assertEquals(DeadfallTrap.Phase.SWING, trap(l).phase(), "the swinging log is what hit him");
            assertTrue(trap(l).swingTime() > 0.15f && trap(l).swingTime() < 0.35f, "hit in the body-height window: " + trap(l).swingTime());
            assertEquals(longer ? 1.62f : 1.30f, f * STEP, 0.1f, "the card's walk-in death, longer=" + longer);
            System.out.printf(java.util.Locale.ROOT, "deadfall walk-in death %.2f s after the entrance, %.2f s into the swing (longer=%s)%n",
                f * STEP, trap(l).swingTime(), longer);
        }
    }

    /** Trip, let go of the keys after {@code reactFrames}, wait for the catch, then walk to the exit; frames to the exit or -1. */
    private int tripAndStop(Level l, int reactFrames) {
        DeadfallTrap t = trap(l);
        int f = 0;
        while (t.phase() == DeadfallTrap.Phase.TIED && f++ < 60 * 10) step(l, true, false);
        for (int i = 0; i < reactFrames; i++, f++) step(l, true, false);
        while (t.phase() != DeadfallTrap.Phase.CAUGHT && f++ < 60 * 10) { step(l, false, false); if (!alive(l)) return -1; }
        while (!l.atRoomExit() && f++ < 60 * 30) { held.clear(); if (atThePit(l) || atTheStump(l) || atTheShelves(l)) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); } walkTowardsTheExit(); answerMob(l); frame(l); if (!alive(l)) return -1; }
        return l.atRoomExit() ? f : -1;
    }

    @Test void trippingTheVineThenStoppingWithinTwoThirdsOfASecondIsSafeWithEitherWarning() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            int lastSafe = -1;
            for (int react = 0; react <= 60; react++) { if (tripAndStop(room(), react) > 0) lastSafe = react; else break; }
            System.out.printf(java.util.Locale.ROOT, "deadfall: stopping up to %.2f s after the trip is safe (longer=%s)%n", lastSafe * STEP, longer);
            assertTrue(lastSafe * STEP >= 0.65f, "measured 0.68 s with either warning (#363): the stop must stay a generous answer");
            for (int react : new int[]{0, 18, 36}) {
                Level l = room();
                int frames = tripAndStop(l, react);
                assertTrue(frames > 0, "stopping " + react * STEP + " s after the trip must live and reach the exit, longer=" + longer);
                assertEquals(DeadfallTrap.Phase.CAUGHT, trap(l).phase());
                if (react == 0) {
                    System.out.printf(java.util.Locale.ROOT, "deadfall trip-and-stop route %.2f s (longer=%s)%n", frames * STEP, longer);
                    assertEquals(longer ? 9.45f : 9.05f, frames * STEP, 0.1f, "the card's trip-and-stop route, longer=" + longer);
                }
            }
        }
    }

    @Test void walkingBackFromTheTripIsAlsoSafe() {
        Level l = room();
        DeadfallTrap t = trap(l);
        while (t.phase() == DeadfallTrap.Phase.TIED) step(l, true, false);
        held.clear(); held.add(Input.Keys.A);
        while (t.phase() != DeadfallTrap.Phase.CAUGHT) { frame(l); assertTrue(alive(l)); }
        assertTrue(centre(l) < P_X - 56, "stepped back out of the band");
    }

    /** A hero who cannot be hurt yet (arriving, dying, resetting) is not seen: the vine does not trip. */
    @Test void aHeroWhoCannotBeHurtIsNotSeen() {
        DeadfallTrap t = new DeadfallTrap(h.assets(), h.game().trapWarnings(), P_X - DeadfallTrap.PIVOT_X, P_Y - DeadfallTrap.PIVOT_Y, false,
            () -> null, () -> fail("no kill"), quiet());
        for (int i = 0; i < 120; i++) t.update(STEP);
        assertEquals(DeadfallTrap.Phase.TIED, t.phase());
    }

    @Test void swingRightMirrorsTheVineTheTiedLogAndTheSnag() {
        float x = 1000, y = 100;
        DeadfallTrap t = new DeadfallTrap(h.assets(), h.game().trapWarnings(), x, y, true, () -> null, () -> { }, quiet());
        float p = x + DeadfallTrap.BOUGH_WIDTH - DeadfallTrap.PIVOT_X;
        assertEquals(p, t.pivotX(), 0f);
        assertEquals(new Rectangle(p + DeadfallTrap.VINE_NEAR, t.floor() - 5, 16, 5), t.vineBox());
        Rectangle tied = t.logBoxAt(DeadfallTrap.TIED_DEGREES, new Rectangle());
        assertTrue(tied.x + tied.width < p, "tied on the left, the far side for a hero coming from the right");
        assertEquals(p + DeadfallTrap.SNAG_REACH, t.snagX(), 0f);
    }

    /** No map has a log that swings right; the vine is drawn 24 px wide round its middle 130 px from P, mirrored on that side in its own width, not the log's. */
    @Test void theVineIsDrawnOverItsBoxOnEitherSide() {
        for (boolean right : new boolean[]{false, true}) {
            DeadfallTrap t = new DeadfallTrap(h.assets(), h.game().trapWarnings(), 1000, 100, right, () -> null, () -> { }, quiet());
            DrawLog log = new DrawLog();
            t.render(log);
            List<float[]> vine = log.drawsOf("trap-deadfall-vine");
            assertEquals(1, vine.size());
            float x = vine.get(0)[0], w = vine.get(0)[2];
            assertEquals(right ? -24 : 24, w);
            assertEquals(t.pivotX() + (right ? 130 : -130), x + w / 2);
            Rectangle box = t.vineBox();
            assertTrue(Math.min(x, x + w) <= box.x && Math.max(x, x + w) >= box.x + box.width, "the drawn vine covers its box");
        }
    }

    // -- reset and pause --

    @Test void retryAndRestartLevelRebuildItTied() {
        Level l = room();
        while (alive(l)) step(l, true, false);
        assertNotEquals(DeadfallTrap.Phase.TIED, trap(l).phase());
        l.resetCurrentRoom(player());
        frame(l);
        assertEquals(DeadfallTrap.Phase.TIED, trap(l).phase(), "retry rebuilds the room: tied, the vine whole");
        assertEquals(DeadfallTrap.Phase.TIED, trap(room()).phase(), "Restart Level builds the room again");
    }

    @Test void pausingStopsTheWarningAndResumingContinuesFromTheSameState() {
        // KimeriaGame stops calling Level.update while paused, so a pause is a run of frames with no update.
        Level paused = room(), straight = room();
        place(paused, VINE_LEFT); place(straight, VINE_LEFT);
        for (int i = 0; i < 20; i++) { frame(paused); frame(straight); }
        float before = trap(paused).warningRemaining();
        assertEquals(DeadfallTrap.Phase.WARNING, trap(paused).phase());
        assertEquals(before, trap(paused).warningRemaining(), 0f, "nothing advanced while paused");
        for (int i = 0; i < 20; i++) { frame(paused); frame(straight); }
        assertEquals(trap(straight).warningRemaining(), trap(paused).warningRemaining(), 1e-6f, "resumed exactly where it stopped");
    }

    // -- the load check --

    private static TiledObject obj(String type, float x, float y, float w, float h) {
        TiledObject o = new TiledObject();
        o.type = type; o.x = x; o.y = y; o.width = w; o.height = h;
        return o;
    }

    private String problem(TiledObject deadfall, List<TiledObject> collisions, Map<String, Rectangle> standing) {
        return DeadfallTrap.problem(deadfall, collisions, new ArrayList<>(), new Rectangle(0, 0, 640, 368), standing);
    }

    @Test void theLoadCheckRefusesABadSizeSwingFloorObstacleOrStandingPlace() {
        TiledObject ok = obj("Deadfall", 288, 237, 112, 24); // P.x 336, floor 320; the vine is x 196-212
        List<TiledObject> floor = new ArrayList<>(List.of(obj("", 0, 320, 640, 48)));
        Map<String, Rectangle> standing = new LinkedHashMap<>();
        standing.put("entrance", new Rectangle(50, 298, BODY_W, BODY_H));
        standing.put("exit", new Rectangle(576, 272, 32, 48));
        assertNull(problem(ok, floor, standing));
        assertTrue(problem(obj("Deadfall", 288, 243, 96, 24), floor, standing).contains("112x24"));
        ok.properties.put("swing", "up");
        assertTrue(problem(ok, floor, standing).contains("swing 'up'"));
        ok.properties.put("swing", "left");
        assertNull(problem(ok, floor, standing));
        List<TiledObject> pit = List.of(obj("", 0, 320, 300, 48), obj("", 340, 320, 300, 48));
        assertTrue(problem(ok, pit, standing).contains("solid floor"), "a pit under the swing");
        List<TiledObject> sand = List.of(obj("", 0, 320, 640, 48), obj("QuickSand", 150, 320, 40, 48));
        assertNull(problem(ok, sand, standing), "quicksand is neither floor nor an obstacle here; the block under it is the floor");
        List<TiledObject> pillar = new ArrayList<>(floor); pillar.add(obj("", 390, 280, 16, 40));
        assertTrue(problem(ok, pillar, standing).contains("swing"), "a pillar in the swing");
        List<TiledObject> low = new ArrayList<>(floor); low.add(obj("", 180, 240, 48, 16));
        assertTrue(problem(ok, low, standing).contains("free height"), "a low ceiling over the vine");
        Map<String, Rectangle> onVine = new LinkedHashMap<>(standing);
        onVine.put("entrance", new Rectangle(200, 292, BODY_W, BODY_H));
        assertTrue(problem(ok, floor, onVine).contains("trip vine under the room entrance"));
        Map<String, Rectangle> exitInBand = new LinkedHashMap<>(standing);
        exitInBand.put("exit", new Rectangle(330, 272, 32, 48));
        assertTrue(problem(ok, floor, exitInBand).contains("through the room exit"));
        assertTrue(DeadfallTrap.problem(ok, floor, new ArrayList<>(), new Rectangle(200, 0, 440, 368), standing).contains("inside its room"));
    }

    private static DeadfallTrap.Listener quiet() {
        return new DeadfallTrap.Listener() {
            @Override public void tripped(DeadfallTrap trap) { }
            @Override public void caught(DeadfallTrap trap) { }
        };
    }

    /**
     * The one lore page of {@code forest-1} left on its ledges (#777, D199; page 3 moved into {@code forest-burrow-cave}, #960), on an optional ledge at the end of a two-jump chain of one-way steps
     * (the plain 32x16 {@code Platform}, one jump of 64 px each, the 77 px jump of the ladder rooms): page 1 in {@code forest-1-deadfall}. Through the real shipped map and real Level updates with
     * ordinary controls, one frame at a time. World Y grows downward: the floor top is y 304, step A's top y 240, step B's top y 176, and
     * a page stands 16 px over B (box y 160-176). The required routes, their beats and their times are pinned where they always were
     * (the outer class); a page is a pickup, never a beat (D105).
     */
    @Nested class LorePage {
        private static final float DEADFALL_ROOM_X = ROOM_X;
        private static final float A_TOP = 240, B_TOP = 176, MIN_CLEAR = 96;
        /** DeadfallTrap.SWEEP_HALF_WIDTH (private): the log's swept band either side of the knots. */
        private static final float DEADFALL_SWEEP_HALF = 68;

        /** Each room's chain: {take-off x, steered landing x (body centres), top of the step it ends on}. */
        private static final float[][] DEADFALL_CHAIN = {{DEADFALL_ROOM_X + 35, DEADFALL_ROOM_X + 32, A_TOP}, {DEADFALL_ROOM_X + 38, DEADFALL_ROOM_X + 54, B_TOP}};
        /** The narrowest take-off strip a hop may have, in px: the hero's body is 14 wide and the walk 2.15 px a frame. */
        private static final float MIN_STRIP = 14;

        private final List<Rectangle> path = new ArrayList<>();

        private static float cx(Level level) { Rectangle b = level.player.hitboxBounds(); return b.x + b.width / 2; }
        private static float feet(Level level) { Rectangle b = level.player.hitboxBounds(); return b.y + b.height; }

        private static Collectable page(Level level) {
            Collectable found = null;
            for (int i = 0; i < level.objects.size(); i++)
                if (level.objects.get(i) instanceof Collectable c && c.type() == ItemType.PAGE) {
                    assertNull(found, "one page in the room");
                    found = c;
                }
            assertNotNull(found, "the room has its page");
            return found;
        }

        private void frame(Level level) {
            level.update(STEP);
            h.pressed.clear();
            assertFalse(level.player.isGotHit(), "the hero is never hit on the way to a page or off it");
            path.add(new Rectangle(level.player.hitboxBounds()));
        }

        /**
         * One hop with the ordinary controls: walk to {@code jumpX} (body centre), press jump there, steer to {@code landX} in the air and
         * finish standing on {@code top}.
         */
        private void hop(Level level, float jumpX, float landX, float top) {
            assertTrue(tryHop(level, jumpX, landX, top, 60 * 6), "the hop from x " + jumpX + " did not end standing on y " + top + ": at x " + cx(level) + ", feet " + feet(level));
        }

        private boolean tryHop(Level level, float jumpX, float landX, float top, int frames) {
            boolean airborne = false;
            for (int f = 0; f < frames; f++) {
                h.held.clear();
                boolean ground = level.player.isOnGround();
                float x = cx(level);
                if (!airborne) {
                    if (ground && Math.abs(x - jumpX) <= 1.2f) {
                        h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); airborne = true;
                        steer(x, landX);
                    } else h.held.add(x < jumpX ? Input.Keys.D : Input.Keys.A);
                } else {
                    if (ground && Math.abs(feet(level) - top) <= 0.5f) { h.held.clear(); return true; }
                    steer(x, landX);
                }
                frame(level);
            }
            return false;
        }

        /**
         * The take-off positions (body centre x, 1 px steps) from which hop {@code index} of {@code hops} lands on its step with the earlier hops
         * done as authored: the width of the strip is how forgiving the chain is. Every miss ends on the floor, unhurt (frame() asserts it).
         */
        private float[] takeOffStrip(String room, float[][] hops, int index) {
            float lo = Float.NaN, hi = Float.NaN;
            for (float x = hops[index][0] - 40; x <= hops[index][0] + 40; x += 1) {
                Level level = h.room("forest-1", room);
                for (int i = 0; i < index; i++) hop(level, hops[i][0], hops[i][1], hops[i][2]);
                if (tryHop(level, x, hops[index][1], hops[index][2], 60 * 2)) { if (Float.isNaN(lo)) lo = x; hi = x; }
            }
            return new float[]{lo, hi};
        }

        private void steer(float x, float landX) {
            if (Math.abs(x - landX) > 1.2f) h.held.add(x < landX ? Input.Keys.D : Input.Keys.A);
        }

        /** Walks off the ledge's edge towards {@code right} and lets go: he must land on the floor, unhurt, and stay unhurt while he stands. */
        private void fallOffTo(Level level, boolean right) {
            for (int f = 0; f < 60 * 3 && !(level.player.isOnGround() && Math.abs(feet(level) - FLOOR) <= 0.5f); f++) {
                h.held.clear();
                h.held.add(right ? Input.Keys.D : Input.Keys.A);
                frame(level);
            }
            assertEquals(FLOOR, feet(level), 0.5f, "the fall lands on the floor");
            h.held.clear();
            for (int f = 0; f < 60 * 6; f++) frame(level);
            assertEquals(FLOOR, feet(level), 0.5f, "and he stands there, unhurt");
        }

        private void place(Level level, float centre, float top) {
            level.player.position.set(centre - com.jlogicsoftware.kimeria.testsupport.HeroBody.CENTRE, top - 48);
            level.player.velocity().setZero();
            level.player.facingRight = true;
            h.held.clear();
        }

        private static float gap(Rectangle a, Rectangle b) {
            float dx = Math.max(0, Math.max(a.x - (b.x + b.width), b.x - (a.x + a.width)));
            float dy = Math.max(0, Math.max(a.y - (b.y + b.height), b.y - (a.y + a.height)));
            return (float) Math.hypot(dx, dy);
        }

        private void assertPathClearOf(Rectangle lethal, String what) {
            for (Rectangle p : path) assertTrue(gap(p, lethal) >= MIN_CLEAR, "the chain stays " + MIN_CLEAR + " px from " + what + ": " + p + " vs " + lethal);
        }

        private static Rectangle pageBox(Collectable page) { return new Rectangle(page.getX(), page.getY(), page.getWidth(), page.getHeight()); }

        private static boolean overlapsAnyStep(Level level, Rectangle page, float top) {
            return level.staticPlatforms().stream().anyMatch(p -> p.getY() == top && p.getX() < page.x + page.width && p.getX() + p.getWidth() > page.x);
        }

        // -- forest-1-deadfall: page 1 --

        @Test void theDeadfallPageIsReachedByTwoHopsFromTheEntranceAndNothingLethalIsNear() {
            Level level = h.room("forest-1", "forest-1-deadfall");
            Collectable page = page(level);
            assertEquals(new Rectangle(DEADFALL_ROOM_X + 48, 160, 16, 16), pageBox(page), "page 1 stands on step B (x 9352-9384, top y 176)");
            assertTrue(overlapsAnyStep(level, pageBox(page), B_TOP) && !page.isCollected());
            DeadfallTrap trap = level.objects.stream().filter(DeadfallTrap.class::isInstance).map(DeadfallTrap.class::cast).findFirst().orElseThrow();
            Rectangle lethal = new Rectangle(trap.pivotX() - DEADFALL_SWEEP_HALF, trap.pivotY(), 2 * DEADFALL_SWEEP_HALF, FLOOR - trap.pivotY());
            assertTrue(gap(pageBox(page), lethal) >= MIN_CLEAR, "the page is " + gap(pageBox(page), lethal) + " px from the log's swing");
            for (float[] hop : DEADFALL_CHAIN) hop(level, hop[0], hop[1], hop[2]);
            assertTrue(page.isCollected(), "standing on step B takes the page");
            assertEquals(0b000001, h.game().artifacts().pagesMask(), "page 1");
            assertPathClearOf(lethal, "the swing");
            for (Rectangle p : path) assertTrue(p.x + p.width < DeadfallVineLeft, "the chain never reaches the trip vine");
            fallOffTo(level, true);
        }

        private static final float DeadfallVineLeft = DEADFALL_ROOM_X + 132;

        @Test void theDeadfallPageIsLostWithTheRoomOnADeathAndComesBack() {
            Level level = h.room("forest-1", "forest-1-deadfall");
            for (float[] hop : DEADFALL_CHAIN) hop(level, hop[0], hop[1], hop[2]);
            assertEquals(0b000001, h.game().artifacts().pagesMask());
            level.resetCurrentRoom(new com.jlogicsoftware.kimeria.entity.player.Player(h.assets(), h.game(), 0, 0));
            assertEquals(0, h.game().artifacts().pagesMask(), "D26: a page taken before a checkpoint is lost with the room on a death");
            assertFalse(page(level).isCollected(), "and the retry puts it back");
        }

        @Test void everyHopHasATakeOffStripAPlayerCanHit() {
            for (var chain : new Object[][]{{"forest-1-deadfall", DEADFALL_CHAIN}})
                for (int i = 0; i < 2; i++) {
                    float[][] hops = (float[][]) chain[1];
                    float[] strip = takeOffStrip((String) chain[0], hops, i);
                    assertTrue(strip[1] - strip[0] >= MIN_STRIP, chain[0] + " hop " + i + " take-off strip " + strip[0] + " to " + strip[1]);
                }
        }
    }

    /** A blind runner passed this room too often (#946, {@link BlindRunnerTest}): a scripted hero who looks before he acts still passes it from every start, with and without the longer-warnings assist. */
    @Nested class EveryStart extends RouteHero {
        EveryStart() { super("forest-1", WAIT_RUN_FRAMES); }

        /** The slowest start, pinned within 0.1 s. */
        private static final float SLOWEST_DEADFALL_S = 8.65f;

        /**
         * The deadfall's hero (#973): jumps the vine, the first pit and the stump, swings at the mob, and crosses the 256 px second pit by its two stacked
         * shelves: the floor to the first shelf (body centre x 9900 on), the first to the second (x 9996 on) and from the second out to the far floor (x 10070 on).
         */
        private Hero deadfallWalker() {
            Sword sword = new Sword(true);
            float[] takeOffs = {ROOM_X + 102, ROOM_X + 358, ROOM_X + 488};
            int[] next = {0};
            return (level, me) -> {
                boolean ground = level.player.isOnGround(), jump = false;
                float c = me.x + me.width / 2f, f = feet(me);
                if (next[0] < takeOffs.length) { if (right(me) >= takeOffs[next[0]] && ground) { jump = true; next[0]++; } }
                else if (ground) {
                    if (f > FLOOR - 1) jump = c >= ROOM_X + 588 && c < ROOM_X + 880;
                    else if (Math.abs(f - 240) < 1) jump = c >= ROOM_X + 684;
                    else if (Math.abs(f - 176) < 1) jump = c >= ROOM_X + 758;
                }
                walk(true);
                if (jump) jump();
                sword.answer(level, me);
            };
        }

        // -- forest-1-deadfall (x 9312-10416): the vine, the pit (x 9680-9728), the stump (9824), the shelves over the 256 px pit (9936-10192), the stone, the mob --

        @Sweep
        @Test void theDeadfallRoomIsPassedFromEveryStart() { everyStartWaiting("forest-1-deadfall", level -> deadfallWalker(), SLOWEST_DEADFALL_S, SLOWEST_DEADFALL_S, 660); }
    }
}
