package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.player.Player;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-walls} after the wall jump (#545, D116), through the real map and real Level updates with ordinary controls: the
 * way over the two walls is the tree in front of the first wall and a leap from its top branch, and the way out of the gap
 * between the walls is the second tree. World Y grows downward: the floor top is y 304, wall 1 (x 880-896) top y 128 (80 px over
 * the second branch, out of its 77 px jump, #705; 144 before D167), wall 2 (x 976-992) top y 192. Positions are the body's centre x and feet y.
 *
 * <p>Its knot (#947, D220), one spot where the floor and the air are both dangerous and only a short window lets the hero through: a
 * scripted hero who looks before he acts passes with no charge whenever he sets off, with and without the longer-warnings assist. He stands
 * at the entrance for 0 to {@link #WAIT_STARTS} frames first; a start on which the script is caught is a start on which he waits for the
 * next good one, and that wait counts. Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestWallsTest extends Forest2RouteHero {
    ForestWallsTest() { super(WAIT_RUN_FRAMES); }

    /** The room's left edge (#977): every x below is it plus the distance inside the room. */
    private static final float ROOM = RoomEdge.x("forest-2", "forest-walls");

    private static final float FLOOR = 304, WALL2_TOP = 192, A3_TOP = 144;

    /** The strip of A3's top (body centre x) from which the leap lands on the second wall's top, measured (the card). */
    private static final float LEAP_FROM_MIN = ROOM + 106, LEAP_FROM_MAX = ROOM + 131;

    /** Wall 1: its left face and its top (16 px over the top branch since the D166 review, 32 px under it before). */
    private static final float WALL1_X = ROOM + 144, WALL1_TOP = 128;

    /** A late take-off from the top branch (body centre x): it overshoots the second wall and lands in the YellowMob's range. */
    private static final float LATE_LEAP = ROOM + 137;

    /** Pinned: that leap's death for a hero who does not swing (3.90 s with the old wall, from a take-off at x 857 that came down on the bite; 3.83 s before the room was lengthened 16 px, #794, D193; 4.00 s before he waited on the branch for the bat, #947). */
    private static final float LATE_LEAP_DEATH_S = 4.83f;

    private float redMobAt;

    /** How each mob died in the last drive: its class name to {@code stomp} (the bounce, the hero in the air) or {@code sword}. */
    private final java.util.Map<String, String> killedBy = new java.util.HashMap<>();

    private Level level() { return h.room("forest-2", "forest-walls"); }

    /** Frames of one whole flight of the bat between the walls, down and up (#947: y 48 to 144 and back at 50 px/s), and the step its moments are tried at. */
    private static final int BAT_CYCLE = 230, BAT_STEP = 4;

    private static float cx(Level level) { Rectangle b = level.player.hitboxBounds(); return b.x + b.width / 2; }

    private static float feet(Level level) { Rectangle b = level.player.hitboxBounds(); return b.y + b.height; }

    /** Stands the hero with the body centre at {@code x} on a surface whose top is {@code top}, still, facing right. */
    private void standAt(Level level, float x, float top) {
        level.player.position.set(x - HeroBody.CENTRE, top - 48);
        level.player.velocity().setZero();
        level.player.facingRight = true;
        h.held.clear();
    }

    /** Drives the whole room; returns the seconds to the exit, and records in {@code out[1]} whether he stood on the second wall. */
    private float drive(ForestWallsRoute route, Level level, boolean[] out) {
        boolean sword = false;
        redMobAt = -1;
        killedBy.clear();
        java.util.Set<Enemy<?>> dead = new java.util.HashSet<>();
        for (int f = 0; f < 60 * 30; f++) {
            h.held.clear(); h.pressed.clear();
            route.drive(level, h.held, h.pressed);
            assertTrue(!h.pressed.contains(Input.Keys.J) || level.player.isOnGround(), "J is pressed only while grounded at frame " + f);
            Rectangle me = level.player.hitboxBounds();
            boolean action = false;
            for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof Enemy<?> e) {
                Rectangle r = e.hitboxBounds();
                if (level.player.isOnGround() && r.x >= me.x && r.x - (me.x + me.width) < 18 && r.y < me.y + me.height && r.y + r.height > me.y) action = true;
            }
            if (action && !sword) h.pressed.add(Input.Keys.K);
            sword = action;
            level.update(STEP);
            for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof Enemy<?> e && e.isDefeated() && dead.add(e))
                killedBy.put(e.getClass().getSimpleName(), !level.player.isOnGround() && level.player.velocity().y < 0 ? "stomp" : "sword");
            if (redMobAt < 0 && cx(level) >= ROOM + 416) redMobAt = (f + 1) * STEP;
            if (level.player.isGotHit()) return -(f + 1) * STEP;
            if (level.player.isOnGround() && feet(level) == WALL2_TOP && cx(level) > ROOM + 237 && cx(level) < ROOM + 262) out[1] = true;
            if (level.atRoomExit()) return (f + 1) * STEP;
        }
        fail("never reached the exit at " + level.player.position + " step " + route.step());
        return 0;
    }

    @Test void theMasteredRouteClimbsTheTreeLeapsOnToTheSecondWallAndReachesTheExitWithoutAWallGrab() {
        Level level = level();
        boolean[] out = new boolean[2];
        float seconds = drive(new ForestWallsRoute(false), level, out);
        System.out.printf("walls mastered route: %.2f s, the RedMob's standAt passed at %.2f s%n", seconds, redMobAt);
        assertTrue(seconds > 0 && seconds <= 20, "reached the exit alive within D19's 20 s: " + seconds);
        assertEquals(6.90f, seconds, .1f, "the card's beat time (RoomReplayTest pins the same)");
        assertEquals(5.70f, redMobAt, .1f, "the RedMob's standAt (x 1152) is passed this far into the route");
        assertEquals(java.util.Map.of("YellowMob", "stomp", "RedMob", "sword"), killedBy, "what kills each mob on the route"); // #947: he lands 1.1 s later, the RedMob no longer comes under his bounce
        assertTrue(out[1], "the leap lands on the second wall's top");
    }

    /** Leaps from A3's top branch at body centre x {@code x} (settled first, D held, one jump); returns the first landing "x/feet", or "hit". */
    private String leap(float x) {
        Level level = level();
        standAt(level, x, A3_TOP);
        for (int f = 0; f < 10; f++) level.update(STEP);
        assertTrue(level.player.isOnGround(), "settled on A3 at " + level.player.position);
        boolean up = false;
        for (int f = 0; f < 150; f++) {
            h.held.clear(); h.pressed.clear();
            h.held.add(Input.Keys.D);
            if (f == 0) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }
            level.update(STEP);
            if (level.player.isGotHit()) return "hit";
            if (!level.player.isOnGround()) up = true;
            if (up && level.player.isOnGround()) return String.format("%.0f/%.0f", cx(level), feet(level));
        }
        return "none";
    }

    /** Tree A's second branch (A2, x 800-832) and its top: 80 px under wall 1's top (D166 review; the climb rose 16 px with D167). */
    private static final float A2_X = ROOM + 64, A2_TOP = 208;

    /**
     * D166 review: the top branch is required. From anywhere on the second branch, a standing or running jump at any frame, early or
     * late in the coyote time, with the key held or let go, never lands on wall 1's top or anywhere past it without standing on the
     * top branch first (wall 1's top is 80 px over the second branch, the jump 77). At every frame rate the game steps at.
     */
    @Sweep
    @Test void noJumpFromTheSecondBranchSkipsTheTopBranch() {
        int jumps = 0;
        for (float dt : new float[]{STEP, 1f / 30f, 1f / 144f, .05f})
            for (float cx = A2_X - 6; cx <= A2_X + 38; cx += dt == STEP ? 2 : 4)
                for (float release : new float[]{3f, .3f, .15f})
                    for (float jumpAt = -.2f; jumpAt <= .14f; jumpAt += .033f) { // below zero: that long after he has left the branch
                        Level l = level();
                        l.objects.removeIf(o -> o instanceof Enemy<?>);
                        standAt(l, cx, A2_TOP);
                        float left = -1;
                        boolean jumped = false, top = false;
                        for (float t = 0; t < 2.5f; t += dt) {
                            h.held.clear(); h.pressed.clear();
                            if (t < release) h.held.add(Input.Keys.D);
                            Rectangle was = l.player.hitboxBounds();
                            if (left < 0 && (was.x >= A2_X + 32 || was.y + was.height > A2_TOP + .5f)) left = t;
                            boolean go = jumpAt >= 0 ? t >= jumpAt : left >= 0 && t >= left - jumpAt;
                            if (!jumped && go) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); jumped = true; jumps++; }
                            l.update(dt);
                            Rectangle me = l.player.hitboxBounds();
                            float feet = me.y + me.height;
                            if (l.player.isOnGround() && Math.abs(feet - A3_TOP) < 1 && me.x < ROOM + 144 && me.x + me.width > ROOM + 112) top = true;
                            assertFalse(!top && l.player.isOnGround() && (feet <= WALL1_TOP + 1 && me.x + me.width > WALL1_X || me.x >= WALL1_X + 16),
                                "from the second branch at " + cx + " (release " + release + ", jump " + jumpAt + ", step " + dt + ") to " + me);
                            if (l.player.isOnGround() && t > .1f && feet >= FLOOR - 1) break;
                        }
                    }
        assertTrue(jumps > 1000, "jumps tried: " + jumps);
    }

    @Test void theLeapFromTheTopBranchLandsOnTheSecondWallFromA26PxStripOfTheBranch() {
        for (float x = ROOM + 106; x <= ROOM + 150; x++) {
            String r = leap(x);
            System.out.printf("leap from %.0f: %s%n", x, r);
            boolean onWall2 = r.endsWith("/" + (int) WALL2_TOP);
            assertEquals(x >= LEAP_FROM_MIN && x <= LEAP_FROM_MAX, onWall2, "take-off at " + x + " lands " + r);
        }
        // The mastered take-off (ForestWallsRoute.LEAP, x 856) is inside the strip, 14 px from its low end and 11 px from its high end (12 before D166: the strip lost one take-off pixel, 27 to 26).
        assertEquals(14f, ForestWallsRoute.LEAP - LEAP_FROM_MIN, 0f);
        assertEquals(11f, LEAP_FROM_MAX - ForestWallsRoute.LEAP, 0f);
    }

    /**
     * Since the review of D166 wall 1's top (y 128 since D167, 144 before) stands 16 px over the top branch, so a walker on the branch stops at the wall's
     * face (a take-off from there, x 873, is the latest), and the latest leap from the branch overshoots the second wall on to the floor in the YellowMob's range.
     */
    @Test void aWalkerOnTheTopBranchStopsAtWallOneAndTheLatestLeapOvershootsToTheYellowMob() {
        Level onBranch = level();
        standAt(onBranch, ROOM + 130, A3_TOP);
        for (int f = 0; f < 60; f++) { h.held.clear(); h.held.add(Input.Keys.D); onBranch.update(STEP); }
        assertEquals(A3_TOP, feet(onBranch), 0.6f, "the walker stays on the branch");
        assertEquals(WALL1_X - HeroBody.HALF, cx(onBranch), 0.6f, "stopped at wall 1's face");
        String late = leap(LATE_LEAP);
        assertTrue(late.equals("hit") || late.endsWith("/" + (int) FLOOR) && Float.parseFloat(late.split("/")[0]) >= ROOM + 280,
            "the latest leap overshoots the second wall into the YellowMob's range: " + late);
    }

    /**
     * The cheapest death: the latest leap overshoots the second wall and lands on the floor in the YellowMob's range; a hero who does
     * not answer it (no swing, the route's keys only) is bitten. Since the D166 review he lands beside it rather than on its bite
     * (the latest take-off is now at wall 1's face, x 873).
     */
    @Test void aLateLeapOvershootsTheSecondWallAndIsBittenByTheYellowMobUnlessHeSwings() {
        Level level = level();
        ForestWallsRoute route = new ForestWallsRoute(false, LATE_LEAP);
        int f = 0;
        for (; f < 60 * 30 && !level.player.isGotHit(); f++) {
            h.held.clear(); h.pressed.clear();
            route.drive(level, h.held, h.pressed);
            level.update(STEP);
        }
        float seconds = f * STEP;
        System.out.printf("late leap death: %.2f s%n", seconds);
        assertTrue(level.player.isGotHit(), "hit by the YellowMob");
        assertEquals(LATE_LEAP_DEATH_S, seconds, .1f, "the card's cheapest death: the climb, the late leap and the bite");
    }

    /** Walks off wall 1's top after standing there for {@code wait} frames: 'x' the bat takes him on the way down, 's' he lands on the bat, kills it and bounces on, 'o' he stands on the gap's floor. */
    private char walkOff(Level level, int wait) {
        level.resetCurrentRoom(new com.jlogicsoftware.kimeria.entity.player.Player(h.assets(), h.game(), 0, 0));
        standAt(level, WALL1_X + 8, WALL1_TOP);
        for (int f = 0; f < wait; f++) { level.update(STEP); assertFalse(level.player.isGotHit(), "the wall's top is out of the bat's reach, frame " + f); }
        assertTrue(level.player.isOnGround() && feet(level) <= WALL1_TOP + 0.6f, "he waits on the wall's top at " + level.player.position);
        for (int f = 0; f < 150; f++) {
            h.held.clear(); h.held.add(Input.Keys.D);
            level.update(STEP);
            if (level.player.isGotHit()) return 'x';
            if (feet(level) > 180 && level.player.isOnGround() || level.player.hitboxBounds().x > ROOM + 264) {
                if (level.objects.stream().noneMatch(o -> o instanceof com.jlogicsoftware.kimeria.entity.enemy.Bat bat && !bat.isDefeated())) return 's';
                assertEquals(FLOOR, feet(level), 0.6f, "on the gap's floor");
                assertTrue(cx(level) > ROOM + 160 && cx(level) < ROOM + 240, "between the walls");
                return 'o';
            }
        }
        throw new AssertionError("never landed: " + level.player.position);
    }

    /** One who walks off wall 1's top drops into the gap. The bat catches some of the moments; he can wait on the wall, and in every flight of it a second and more is safe. */
    @Test void aHeroOnWallOneCanWaitForASafeMomentToDropIntoTheGap() {
        Level level = level();
        for (int cycle = 0; cycle < 3; cycle++) {
            StringBuilder moments = new StringBuilder();
            for (int wait = 10 + cycle * BAT_CYCLE; wait < 10 + (cycle + 1) * BAT_CYCLE; wait += BAT_STEP) moments.append(walkOff(level, wait));
            System.out.println("walls walk off wall 1 by the bat's phase, 0.07 s steps: " + moments);
            assertTrue(moments.toString().contains("o".repeat(Math.round(1f / (BAT_STEP * STEP)))), "a second of safe moments in a row: " + moments);
            assertTrue(moments.indexOf("x") >= 0, "the bat is a threat to him: " + moments);
        }
    }

    /** The way out of the gap by the second tree; the bat is there, and the climb does not meet it at whatever moment of its flight the hero sets off. */
    @Test void aHeroWhoDropsIntoTheGapClimbsOutByTheSecondTreeToTheTopOfTheSecondWall() {
        Level level = level();
        StringBuilder moments = new StringBuilder();
        for (int wait = 0; wait < BAT_CYCLE; wait += BAT_STEP) {
            level.resetCurrentRoom(new com.jlogicsoftware.kimeria.entity.player.Player(h.assets(), h.game(), 0, 0));
            standAt(level, ROOM + 182, FLOOR);
            for (int f = 0; f < wait; f++) { level.update(STEP); assertFalse(level.player.isGotHit(), "the gap's floor is out of the bat's reach"); }
            ForestWallsRoute route = new ForestWallsRoute(true);
            for (int f = 0; f < 60 * 10 && !route.onWall2() && !level.player.isGotHit(); f++) {
                h.held.clear(); h.pressed.clear();
                route.drive(level, h.held, h.pressed);
                assertTrue(!h.pressed.contains(Input.Keys.J) || level.player.isOnGround(), "J is pressed only while grounded");
                level.update(STEP);
            }
            moments.append(route.onWall2() && !level.player.isGotHit() ? 'o' : 'x');
            if (route.onWall2()) assertEquals(WALL2_TOP, feet(level), 0.6f);
        }
        System.out.println("walls gap climb by the bat's phase, 0.07 s steps: " + moments);
        assertFalse(moments.toString().contains("x"), "out of the gap by branch B1 at any moment: " + moments);
    }

    // -- forest-walls: the bat between the walls --

    private Hero wallsHero() {
        ForestWallsRoute route = new ForestWallsRoute(false);
        Sword sword = new Sword(true);
        return (level, me) -> { route.drive(level, h.held, h.pressed); sword.answer(level, me); };
    }

    @Sweep
    @Test void theWallsRoomIsPassedFromEveryStart() { everyStartWaiting("forest-walls", level -> wallsHero(), 8.70f, 8.70f, WAIT_STARTS, ROOM + 240, 3f); }

    private static Bat bat(Level level) {
        return level.objects.stream().filter(Bat.class::isInstance).map(Bat.class::cast).findFirst().orElse(null);
    }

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
            place(level, ROOM + 175, FLOOR);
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
}
