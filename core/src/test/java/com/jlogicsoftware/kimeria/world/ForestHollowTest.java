package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.items.Carryable;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import com.jlogicsoftware.kimeria.entity.player.Player;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The mosquito swarm's room, {@code forest-hollow} (#645, D151), through the real map and real Level updates with ordinary
 * keyboard controls: the mastered route at every phase of both swarms, with and without the longer-warnings assist; the stone and
 * the fireball; the deaths a careless hero meets, at the card's times; and that the exit stays reachable once the swarms are gone.
 * World Y grows downward.
 *
 * <p>Its knot (#947, D220), one spot where the floor and the air are both dangerous and only a short window lets the hero through: a
 * scripted hero who looks before he acts passes with no charge whenever he sets off, with and without the longer-warnings assist. He stands
 * at the entrance for 0 to {@link #WAIT_STARTS} frames first; a start on which the script is caught is a start on which he waits for the
 * next good one, and that wait counts. Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestHollowTest extends Forest2RouteHero {
    ForestHollowTest() { super(WAIT_RUN_FRAMES); }

    private static final float FLOOR = 304;

    /** The room's left edge (#977): every x below is it plus the distance inside the room. */
    private static final float ROOM = RoomEdge.x("forest-2", "forest-hollow");

    private static final float POCKET_X = ROOM + 134, STONE_X = ROOM + 100;

    /** The hero's frame x from its middle, and its frame's y on the floor (top 304). */
    private static final float HERO_MIDDLE = HeroBody.CENTRE, FLOOR_Y = 256;

    private static final int LIMIT = 60 * 30;

    /** The low swarm's period in frames: 80 px there and back at 25 px/s. */
    private static final int LOW_PERIOD = 384;

    private Level level() { return h.room("forest-2", "forest-hollow"); }

    private static List<MosquitoSwarm> swarms(Level level) {
        List<MosquitoSwarm> found = new ArrayList<>();
        for (var o : level.objects) if (o instanceof MosquitoSwarm s) found.add(s);
        found.sort(java.util.Comparator.comparingDouble(s -> s.position.x));
        return found;
    }

    private void frame(Level level) { level.update(STEP); h.pressed.clear(); }

    private static boolean alive(Level level) { return !level.player.isGotHit(); }

    /** Seconds to the exit by the route after waiting {@code delay} frames at the entrance; fails on a hit. */
    private float route(Level level, int delay) {
        ForestHollowRoute route = new ForestHollowRoute(level);
        for (int f = 0; f < LIMIT; f++) {
            h.held.clear(); h.pressed.clear();
            if (f >= delay) route.drive(level, h.held, h.pressed);
            level.update(STEP);
            assertTrue(alive(level), "died at frame " + f + " (delay " + delay + ") at " + level.player.position);
            if (level.atRoomExit()) { h.held.clear(); return (f + 1 - delay) * STEP; }
        }
        fail("never reached the exit, delay " + delay + ", at " + level.player.position);
        return 0;
    }

    @Test void theRoomHoldsItsTwoSwarmsTheThornAndTheStone() {
        Level level = level();
        List<MosquitoSwarm> swarms = swarms(level);
        assertEquals(4, swarms.size(), "two low swarms after the knot (#1105, D303)");
        assertFalse(swarms.get(0).isVertical);
        assertEquals(new Vector2(ROOM + 192, 282), swarms.get(0).position, "its bottom 4 px over the floor");
        assertEquals(ROOM + 272, swarms.get(0).rangePos(), 0);
        assertTrue(swarms.get(1).isVertical);
        assertEquals(228, swarms.get(1).rangeNeg(), 0, "its bottom 58 px up");
        assertEquals(276, swarms.get(1).rangePos(), 0, "and 10 px up");
        for (int i = 2; i < 4; i++) {
            assertFalse(swarms.get(i).isVertical);
            assertEquals(282, swarms.get(i).position.y, 0, "its bottom 4 px over the floor");
            assertEquals(48, swarms.get(i).rangePos() - swarms.get(i).rangeNeg(), 0, "a 48 px line: the rising swarm's period, 3.84 s");
        }
        assertEquals(ForestHollowRoute.MID_A, swarms.get(2).rangeNeg(), 0);
        assertEquals(ForestHollowRoute.MID_A + 48, swarms.get(2).position.x, 0, "it sets out from its line's right end");
        assertEquals(ForestHollowRoute.MID_B, swarms.get(3).rangeNeg(), 0);
        assertEquals(ForestHollowRoute.MID_B + 16, swarms.get(3).position.x, 0, "it sets out 16 px into its line");
        var roots = level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.objects.ThornTrap.class::isInstance)
            .map(o -> ((com.jlogicsoftware.kimeria.entity.objects.ThornTrap) o).getX()).sorted().toList();
        assertEquals(List.of(ROOM + 416, ROOM + 432, ROOM + 604, ROOM + 620, ROOM + 1168, ROOM + 1184), roots, "the second pair of roots stands just before the rising swarm (#947), the tufts on step A (the review of #974; #1105)");
        assertEquals(new Vector2(ROOM + 32, 256), level.player.position);
    }

    /** D7, D26: the route works whenever the hero sets out: every 5 frames through 12 s, both swarms' periods covered. */
    @Sweep
    @Test void theRouteWorksAtEveryPhaseOfBothSwarmsWithAndWithoutTheAssist() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            float shortest = Float.MAX_VALUE, longest = 0;
            for (int delay = 0; delay <= 720; delay += 5) {
                float seconds = route(level(), delay);
                shortest = Math.min(shortest, seconds);
                longest = Math.max(longest, seconds);
            }
            System.out.printf(java.util.Locale.ROOT, "HOLLOW route over start delays (assist %b): %.2f to %.2f s%n", longer, shortest, longest);
            assertEquals(10.10f, shortest, .1f, "the shortest start");
            assertEquals(16.80f, longest, .1f, "the longest wait");
        }
        setLonger(false);
    }

    /**
     * The card's jump in the room (the swarm turns at its line's ends): frames of the swarm's 6.4 s period from which a running
     * jump taken standing with the body's right edge at {@code front} clears it.
     */
    private int takeOffFrames(float front) {
        int clearing = 0;
        for (int wait = 0; wait < LOW_PERIOD; wait++) {
            Level level = level();
            MosquitoSwarm low = swarms(level).get(0);
            for (int f = 0; f < wait + 3; f++) {
                level.player.position.set(front - HeroBody.RIGHT, FLOOR_Y);
                level.player.velocity().setZero();
                frame(level);
            }
            assertTrue(alive(level), "the take-off spot is safe at frame " + wait);
            h.held.add(Input.Keys.D); h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J);
            for (int f = 0; f < 54 && alive(level); f++) frame(level);
            h.held.clear();
            if (alive(level) && level.player.hitboxBounds().x > low.position.x + MosquitoSwarm.WIDTH) clearing++;
        }
        return clearing;
    }

    @Sweep
    @Test void theJumpOverTheLowSwarmHasAWideWindowCloseToItsLine() {
        int near = takeOffFrames(ROOM + 174), farther = takeOffFrames(ROOM + 156);
        System.out.printf("HOLLOW take-off frames of %d: %d at 18 px short of the line, %d at 36 px%n", LOW_PERIOD, near, farther);
        assertEquals(271, near, 8);
        assertEquals(184, farther, 8);
    }

    /** The camera at the first meeting's pocket does not show the second swarm: one new thing at a time (D105). */
    @Test void theSecondSwarmIsOutOfViewFromThePocket() {
        Level level = level();
        MosquitoSwarm far = swarms(level).get(1);
        level.player.position.x = POCKET_X - level.player.getWidth() / 2;
        Vector2 camera = level.player.roomCameraTarget();
        Vector2 view = h.game().logicalResolution();
        assertTrue(camera.x + view.x <= far.position.x - MosquitoSwarm.SCATTER_REACH, "view to x " + (camera.x + view.x));
    }

    private void pickUpStone(Level level) {
        level.player.position.set(STONE_X + 12 - HeroBody.RIGHT, FLOOR_Y);
        for (int f = 0; f < 3; f++) frame(level);
        h.held.add(Input.Keys.W); h.pressed.add(Input.Keys.W); frame(level);
        h.held.clear(); frame(level);
        assertNotNull(level.player.carriedObject(), "picked the stone up in the pocket");
    }

    private void standAtThePocket(Level level) {
        level.player.position.set(POCKET_X - HERO_MIDDLE, FLOOR_Y);
        level.player.velocity().setZero();
        level.player.facingRight = true;
        for (int f = 0; f < 3; f++) frame(level);
    }

    /** One throw or cast from the pocket {@code delay} frames in; true when the low swarm dies. */
    private boolean shotKills(boolean stone, int delay) {
        Level level = level();
        MosquitoSwarm low = swarms(level).get(0);
        if (stone) pickUpStone(level);
        standAtThePocket(level);
        for (int f = 0; f < delay; f++) frame(level);
        h.held.add(Input.Keys.L); h.pressed.add(Input.Keys.L); frame(level);
        h.held.clear();
        for (int f = 0; f < 60 && !low.isDefeated(); f++) frame(level);
        assertTrue(alive(level), "the pocket stays safe");
        return low.isDefeated();
    }

    @Test void theStoneAndAFireballReachTheFirstSwarmFromThePocket() {
        int throwsThatKill = 0, castsThatKill = 0, tries = 0;
        for (int delay = 0; delay < LOW_PERIOD; delay += 12) {
            tries++;
            if (shotKills(true, delay)) throwsThatKill++;
            if (shotKills(false, delay)) castsThatKill++;
        }
        System.out.printf("HOLLOW from the pocket: %d of %d throws and %d casts kill the low swarm%n", throwsThatKill, tries, castsThatKill);
        assertTrue(throwsThatKill >= tries / 3, "a throw reaches it often: " + throwsThatKill + " of " + tries);
        assertEquals(tries, castsThatKill, "a ball flies the whole room");
    }

    @Test void aMissedStoneStaysWhereItCanBePickedUpAgain() {
        Level level = level();
        pickUpStone(level);
        Carryable stone = level.player.carriedObject();
        level.player.facingRight = false;
        h.held.add(Input.Keys.L); h.pressed.add(Input.Keys.L); frame(level);
        h.held.clear();
        for (int f = 0; f < 120; f++) frame(level);
        assertFalse(stone.isRemoved());
        assertTrue(stone.available());
        assertTrue(stone.getX() >= ROOM + 16 && stone.getX() < ROOM + 1296, "still in the room");
    }

    /** Seconds until a hero who only holds right from the entrance dies; fails if he lives. */
    private float blindWalk(boolean withoutLow) {
        Level level = level();
        if (withoutLow) swarms(level).get(0).collidedWithActor(true);
        for (int f = 0; f < LIMIT; f++) {
            h.held.clear(); h.pressed.clear();
            h.held.add(Input.Keys.D);
            level.update(STEP);
            if (!alive(level)) { h.held.clear(); return (f + 1) * STEP; }
            assertFalse(level.atRoomExit(), "reached the exit alive");
        }
        fail("never died");
        return 0;
    }

    /** The card's retry times: walking into the low swarm and into the thorn root. */
    @Test void carelessWalksDieAtTheCardsTimes() {
        float low = blindWalk(false);
        float thorn = blindWalk(true);
        System.out.printf(java.util.Locale.ROOT, "HOLLOW deaths: low swarm %.2f s, thorn root %.2f s%n", low, thorn);
        assertEquals(1.28f, low, .1f);
        assertEquals(2.80f, thorn, .1f);
    }

    /**
     * The knot asks for the timing (#947): with the low swarm gone, a hero who jumps both roots and never looks at the rising swarm
     * jumps into it at 64 of 145 starts (the swarm at half the Bat's speed, its lethal core inside the cloud).
     */
    @Test void jumpingTheSecondRootBlindMeetsTheRisingSwarmAtNearlyHalfOfAllMoments() {
        int died = 0, starts = 0;
        float soonest = Float.MAX_VALUE;
        for (int delay = 0; delay <= 720; delay += 5) {
            Level level = level();
            swarms(level).get(0).collidedWithActor(true);
            boolean jumped = false, knot = false;
            starts++;
            for (int f = 0; f < LIMIT; f++) {
                h.held.clear(); h.pressed.clear();
                if (f >= delay) {
                    h.held.add(Input.Keys.D);
                    if (!jumped && level.player.position.x >= ForestHollowRoute.ROOT_JUMP && level.player.isOnGround()) {
                        h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); jumped = true;
                    }
                    if (!knot && level.player.position.x >= ForestHollowRoute.KNOT_JUMP && level.player.isOnGround()) {
                        h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); knot = true;
                    }
                }
                level.update(STEP);
                if (level.player.hitboxBounds().x > SWARM_RIGHT + 16 && level.player.isOnGround()) break;   // past the swarm: the low swarms after it (#1105) and the tuft on step A are not what this measures
                if (!alive(level)) { died++; soonest = Math.min(soonest, (f + 1 - delay) * STEP); break; }
                if (level.atRoomExit()) break;
            }
            h.held.clear();
        }
        System.out.printf(java.util.Locale.ROOT, "HOLLOW blind over the second root: %d of %d starts die, the soonest after %.2f s%n", died, starts, soonest);
        assertEquals(64, died, 8, "of " + starts);
    }

    @Test void standingOnTheLineAndSwingingDoesNotClearTheWay() {
        Level level = level();
        MosquitoSwarm low = swarms(level).get(0);
        for (int f = 0; f < 60 * 4 && low.position.x < ROOM + 254; f++) frame(level);
        level.player.position.set(ROOM + 199 - HERO_MIDDLE, FLOOR_Y);
        for (int f = 0; f < 60 * 8 && alive(level); f++) {
            h.held.clear(); h.pressed.clear();
            if (f % 45 == 0) { h.held.add(Input.Keys.K); h.pressed.add(Input.Keys.K); }
            level.update(STEP);
        }
        assertFalse(alive(level), "it comes on through the swings");
        assertFalse(low.isDefeated());
        Rectangle shape = low.shapeInto(new Rectangle());
        assertTrue(shape.width >= MosquitoSwarm.WIDTH - 2 * MosquitoSwarm.CORE_INSET);
    }

    // -- forest-hollow: the second root (x 17580) and the rising swarm behind it (x 17616-17638), one jump over both --

    private static final float KNOT_LEFT = ROOM + 620, SWARM_RIGHT = ROOM + 678;

    private Hero hollowHero(Level start) {
        ForestHollowRoute route = new ForestHollowRoute(start);
        return (level, me) -> route.drive(level, h.held, h.pressed);
    }

    @Sweep
    @Test void theHollowRoomIsPassedFromEveryStart() { everyStartWaiting("forest-hollow", this::hollowHero, 16.80f, 16.80f, WAIT_STARTS, SWARM_RIGHT, 5.5f); }

    /** The jump over the second root, standing before it, {@code wait} frames in: 'o' he lives to the exit, 'x' he does not; {@code walk}: he runs at the root without a jump. */
    private char overTheSecondRoot(Level level, int wait, boolean walk) {
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        place(level, ROOM + 584, FLOOR);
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

    /** Each thorn group not jumped, and each of the two low swarms after the knot walked into, kept as shipped (#1105, D303), the rest of the route as it is, in both
     * settings of the longer-warnings assist. Leaving out the jump over the second pair of roots leaves out the jump over the rising swarm too. */
    @Sweep
    @Test void aDangerLeftOutIsNotWalkedThrough() {
        for (float skip : new float[]{ForestHollowRoute.ROOTS, ForestHollowRoute.KNOT_ROOTS, ForestHollowRoute.MID_A, ForestHollowRoute.MID_B, ForestHollowRoute.TUFT}) {
            int[] good = new int[2];
            for (int i = 0; i < 2; i++) { setLonger(i == 1); good[i] = goodOfSample("forest-hollow", start -> { ForestHollowRoute route = new ForestHollowRoute(start, skip); return (level, me) -> route.drive(level, h.held, h.pressed); }); }
            setLonger(false);
            System.out.println("LEFT forest-hollow, no jump over the group at " + skip + ": " + good[0] + ", " + good[1]);
            assertArrayEquals(new int[]{0, 0}, good, "no jump over the group at " + skip + "; {without, with longer warnings}");
        }
    }

    /** What a death at the new thorns and swarms costs (D105): the route that leaves out one group or swarm dies there this long after setting off, at once and at the latest start. */
    @Sweep
    @Test void aDeathAtTheNewThornsIsPinned() {
        assertAll(
            () -> lateDeath("forest-hollow", l -> { ForestHollowRoute route = new ForestHollowRoute(l, ForestHollowRoute.ROOTS); return (level, me) -> route.drive(level, h.held, h.pressed); }, 6.70f, 7.97f),
            () -> lateDeath("forest-hollow", l -> { ForestHollowRoute route = new ForestHollowRoute(l, ForestHollowRoute.KNOT_ROOTS); return (level, me) -> route.drive(level, h.held, h.pressed); }, 8.15f, 9.42f),
            () -> lateDeath("forest-hollow", l -> { ForestHollowRoute route = new ForestHollowRoute(l, ForestHollowRoute.MID_A); return (level, me) -> route.drive(level, h.held, h.pressed); }, 12.07f, 13.47f),
            () -> lateDeath("forest-hollow", l -> { ForestHollowRoute route = new ForestHollowRoute(l, ForestHollowRoute.MID_B); return (level, me) -> route.drive(level, h.held, h.pressed); }, 13.58f, 14.98f),
            () -> lateDeath("forest-hollow", l -> { ForestHollowRoute route = new ForestHollowRoute(l, ForestHollowRoute.TUFT); return (level, me) -> route.drive(level, h.held, h.pressed); }, 15.20f, 16.60f));
    }
}
