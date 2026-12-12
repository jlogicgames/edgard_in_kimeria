package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.RedMob;
import com.jlogicsoftware.kimeria.entity.objects.ExplosiveTrap;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.EscalatorStretch;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.RouteJumps;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static com.jlogicsoftware.kimeria.testsupport.EscalatorStretch.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * The escalators room after #973 (D271, D272): room x 12928, 1072 px wide. Behind the lever's wall (room x 480) the floor is level, with three 32 px ledges (room x
 * 544-592, 768-928 and 976-1024, tops y 272), a RedMob on the floor between the first two (x 656) and the exploding stump on the middle ledge (x 848). The old
 * 64 px pit is gone (shape {@code ledges} has no pit); the RedMob took over its work against blind runs (#946, {@link BlindRunnerTest}). One scripted hero,
 * {@link EscalatorStretch#JUMPS}, drives the beat time ({@code RoomReplayTest}) and the counted jumps here. Scripted measurements, not playtests. World Y grows
 * downward: the floor top is y 304 and a ledge top y 272.
 */
class Forest1EscalatorsTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    /** The retry cost on the card: a hero who walks on without the stump's hop is killed this long after he sets off. */
    private static final float STUMP_DEATH_S = 7.42f;
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    /** What one scripted run found. */
    private record Run(float seconds, boolean hit, boolean stumpFired, boolean exited, RouteJumps watch, Level level) {}

    private Level room() {
        Level level = h.room("forest-1", "forest-1-escalators");
        level.rangedStock.restore(0);
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        return level;
    }

    /** The scripted hero: holds D, jumps with a fresh press from {@code jumps[i]} (box x) once on the ground, pulls the lever, swings at a mob within 18 px ahead. */
    private Run run(float[] jumps, int maxFrames) {
        Level level = room();
        Player p = level.player;
        RouteJumps watch = new RouteJumps();
        int next = 0, lastJump = -2;
        boolean actionDown = false, wasLever = false, fired = false;
        for (int frame = 0; frame < maxFrames; frame++) {
            h.held.clear(); h.pressed.clear();
            h.held.add(Input.Keys.D);
            if (next < jumps.length && p.position.x >= jumps[next] && p.isOnGround() && frame - lastJump > 1) { h.held.add(Input.Keys.J); next++; lastJump = frame; }
            boolean lever = p.canInteract(), swing = false;
            for (var o : level.objects) if (o instanceof Enemy<?> e && !e.isDefeated()) {
                Rectangle b = e.hitboxBounds(), me = p.hitboxBounds();
                if (p.isOnGround() && b.x >= me.x && b.x - (me.x + me.width) < 18 && b.y < me.y + me.height && b.y + b.height > me.y) { swing = true; lever = false; }
            }
            if (lever) h.held.add(Input.Keys.W);
            if (swing && (!actionDown || wasLever != lever)) h.pressed.add(Input.Keys.K);
            wasLever = lever; actionDown = swing;
            level.update(STEP);
            watch.observe(p);
            for (var o : level.objects) if (o instanceof ExplosiveTrap t && t.phase() != ExplosiveTrap.Phase.IDLE) fired = true;
            if (p.isGotHit()) return new Run((frame + 1) * STEP, true, fired, false, watch, level);
            if (level.atRoomExit()) return new Run((frame + 1) * STEP, false, fired, true, landed(level, watch), level);
        }
        return new Run(maxFrames * STEP, false, fired, false, watch, level);
    }

    /**
     * The climb of ledge 3 is a jump the hero is still making when his body touches the exit (x 1046, 22 px past the ledge's end): the watch goes on, with the same
     * keys held, until he lands, so that the jump is counted where it ends. Nothing else about the run changes: the beat time is read before this.
     */
    private RouteJumps landed(Level level, RouteJumps watch) {
        Player p = level.player;
        for (int i = 0; i < 120 && !(p.isOnGround() && watch.jumps().size() > 0 && i > 0); i++) {
            h.held.clear(); h.pressed.clear();
            h.held.add(Input.Keys.D);
            level.update(STEP);
            watch.observe(p);
        }
        return watch;
    }

    private static float[] with(int index, float takeOff) {
        float[] j = EscalatorStretch.JUMPS.clone();
        j[index] = takeOff;
        return j;
    }

    /** The take-off for a jump before a face, as the box x of a body whose right edge is {@code before} px short of it. */
    private static float boxX(float face, float before) { return face - before - BODY_RIGHT; }

    private List<Rectangle> solids(Level level) {
        List<Rectangle> solids = new ArrayList<>();
        for (var b : level.collisionBlocks) if (!b.isWall()) solids.add(new Rectangle(b.getX(), b.getY(), b.getWidth(), b.getHeight()));
        return solids;
    }

    /**
     * D271: the falling platforms, the step block, the three ledges and the hop over the stump on the middle ledge are the jumps the room asks for; the exit is
     * reached with no further one. Counted by {@link RouteJumps} watching the scripted hero, never read off the map.
     */
    @Test void theMasteredRouteMakesSixCountedRequiredJumps() {
        Run r = run(EscalatorStretch.JUMPS, 60 * 20);
        assertTrue(r.exited && !r.hit, "the scripted hero reaches the exit unhurt, at " + r.seconds);
        assertFalse(r.stumpFired, "the stump is never lit by the mastered route");
        List<Rectangle> floorTraps = new ArrayList<>();
        floorTraps.add(new Rectangle(STUMP, 256, 16, 16));
        System.out.println("escalators jumps: " + r.watch.jumps());
        assertEquals(6, r.watch.required(solids(r.level), floorTraps), "jumps");
    }

    /** The room's route fits D105 and the 20 s budget: the beat time is pinned in {@code RoomReplayTest}; this is the same hero, three attempts, no hit. */
    @Test void theMasteredRouteIsSteadyAndShort() {
        float first = run(EscalatorStretch.JUMPS, 60 * 20).seconds;
        for (int i = 0; i < 2; i++) assertEquals(first, run(EscalatorStretch.JUMPS, 60 * 20).seconds, 0f, "identical attempts");
        assertEquals(8.67f, first, 0.1f, "the card's beat time");
        assertTrue(first < 20f);
    }

    /**
     * Ledge 1 is jumped from a window of the floor, body right edge 18 to 58 px short of its face (measured, 2 px apart): closer, the jump flies over the ledge to the floor
     * past it and the RedMob's wake meets him in the air; 60 px short or more he is stopped at the face.
     */
    @Test void ledgeOneIsJumpedFromAWindowOfTheFloor() {
        int lo = -1, hi = -1;
        for (int t = 0; t <= 80; t += 2) {
            Run r = run(with(2, boxX(LEDGE_1, t)), 60 * 20);
            if (r.exited && !r.hit) { if (lo < 0) lo = t; hi = t; }
        }
        System.out.println("ESC ledge 1 window " + lo + ".." + hi);
        assertTrue(hi - lo >= 30, "the window of ledge 1 is 30 px or wider: " + lo + ".." + hi);
        assertTrue(lo <= EscalatorStretch.LEDGE_1_TAKE_OFF && hi >= EscalatorStretch.LEDGE_1_TAKE_OFF, "the script's take-off is inside it");
        assertTrue(hi < 80, "a jump from far short of ledge 1 does not clear its face: " + hi);
    }

    /**
     * The jump to ledge 2 lands on its top within 8 to 52 px of the face, and the stump stands 80 px in: from {@code 24 to 69 px} short of the face the hero lands
     * on the ledge with the stump idle and 4 px or more clear of it; from closer than that he lands on the stump itself and lights it.
     */
    @Test void ledgeTwoIsJumpedFromAWindowThatLeavesTheStumpUnlit() {
        int lo = -1, hi = -1;
        for (int t = 0; t <= 80; t += 3) {
            Run r = run(with(3, boxX(LEDGE_2, t)), 60 * 20);
            if (r.exited && !r.hit && !r.stumpFired) { if (lo < 0) lo = t; hi = t; }
        }
        System.out.println("ESC ledge 2 window " + lo + ".." + hi);
        assertTrue(lo > 0 && lo <= 27, "closer to the face the hero lands on the stump: " + lo);
        assertTrue(hi - lo >= 30, "the window of ledge 2 is 30 px or more wide: " + lo + ".." + hi);
    }

    /** The hop over the stump is jumped from a window of the ledge; walking on without it lights the stump and the blast kills. */
    @Test void theStumpIsHoppedFromAWindowAndWalkingIntoItIsItsDeath() {
        int lo = -1, hi = -1;
        for (int t = 3; t <= 69; t += 3) {
            Run r = run(with(4, boxX(STUMP, t)), 60 * 20);
            if (r.exited && !r.hit && !r.stumpFired) { if (lo < 0) lo = t; hi = t; }
        }
        System.out.println("ESC stump window " + lo + ".." + hi);
        assertTrue(hi - lo >= 30, "the window of the stump hop: " + lo + ".." + hi);
        float[] never = EscalatorStretch.JUMPS.clone();
        never[4] = Float.MAX_VALUE;
        never[5] = Float.MAX_VALUE;
        Run walked = run(never, 60 * 20);
        System.out.println("ESC stump death " + walked.seconds);
        assertTrue(walked.stumpFired && walked.hit, "walking into the stump lights it and the blast kills");
        assertEquals(STUMP_DEATH_S, walked.seconds, 0.1f, "the card's retry cost: the replay from the entrance to the blast");
    }

    /** Ledge 3 is climbed from the 48 px of floor between it and ledge 2's end, from 0 to 18 px short of its face: the hero walks off ledge 2, drops in and jumps up. */
    @Test void ledgeThreeIsClimbedFromTheGapOfTheFloor() {
        for (int t = 0; t <= 18; t += 3) {
            Run r = run(with(5, boxX(LEDGE_3, t)), 60 * 20);
            assertTrue(r.exited && !r.hit && !r.stumpFired, "from " + t + " px short of ledge 3: " + r.seconds);
            List<Rectangle> floorTraps = new ArrayList<>();
            floorTraps.add(new Rectangle(STUMP, 256, 16, 16));
            assertEquals(6, r.watch.required(solids(r.level), floorTraps), "jumps from " + t);
        }
    }

    /** A hero who never jumps the ledges stops at the first one: there is no way along the floor (D26). */
    @Test void aHeroWhoNeverJumpsTheLedgesStopsAtTheFirst() {
        float[] logsOnly = {EscalatorStretch.JUMPS[0], EscalatorStretch.JUMPS[1]};
        Run r = run(logsOnly, 60 * 40);
        assertFalse(r.exited, "he does not pass");
        Rectangle me = r.level.player.hitboxBounds();
        assertTrue(me.x + me.width <= LEDGE_1 + 1 || me.y + me.height < FLOOR - 16, "he stands short of the first ledge or above it: " + me);
    }

    /** The room's census: one RedMob (x 656, reach to x 704), one stump on the middle ledge, no pit (the floor is whole from the wall to the exit). */
    @Test void theRoomHoldsOneRedMobOneStumpOnTheMiddleLedgeAndNoPit() {
        Level level = room();
        List<RedMob> mobs = level.objects.stream().filter(RedMob.class::isInstance).map(RedMob.class::cast).toList();
        assertEquals(1, mobs.size());
        assertEquals(MOB, mobs.get(0).hitboxBounds().x, 24f, "the mob stands between the ledges");
        List<ExplosiveTrap> stumps = level.objects.stream().filter(ExplosiveTrap.class::isInstance).map(ExplosiveTrap.class::cast).toList();
        assertEquals(1, stumps.size());
        assertEquals(STUMP, stumps.get(0).getX(), 0.5f);
        float from = ROOM_X + 480;
        for (float x = from; x < ROOM_X + 1040; x += 8) {
            boolean floor = false;
            for (Rectangle s : solids(level)) if (x >= s.x && x < s.x + s.width && s.y <= FLOOR + 1 && s.y + s.height > FLOOR) floor = true;
            assertTrue(floor, "floor under x " + x);
        }
    }
}
