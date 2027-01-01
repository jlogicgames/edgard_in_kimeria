package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.enemy.RedMob;
import com.jlogicsoftware.kimeria.entity.objects.Bramble;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.testsupport.Watch;

import java.util.List;
import java.util.Locale;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code forest-thicket} of forest-3: the hedgehog, the two brambles, the lift and the RedMob (#954, #975, #977), and the portal of its cave (#960) on the
 * shoulder of the hung rock, reached from the lift (#1278).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestThicketTest extends Forest3RouteHero {

    private static final float THICKET = RoomEdge.x("forest-3", "forest-thicket"), LIFT_LOW = 244, LIFT_HIGH = 192, LIFT_OFF = 232;

    /** The moving platform of the thicket, as a hero who watches it knows it: where it will be. */
    private static final class Lift {
        private final Escalator plank;
        private final Watch watch = new Watch();
        Lift(Level level) { plank = level.ground.escalators.get(0); }
        void look() { watch.see(plank.getY()); }
        float in(float seconds) { return watch.in(seconds, plank.moveSpeed(), LIFT_HIGH, LIFT_LOW); }
        boolean known() { return watch.way() != 0; }
    }

    /** True when the arm lies at rest for the next {@code seconds}, {@code from} seconds from now. */
    private static boolean rests(Bramble arm, float from, float seconds) {
        float t = (arm.cycleTime() + from) % arm.period();
        return t + seconds < arm.period() - Bramble.RETRACT_SECONDS - arm.hold() - Bramble.GROW_SECONDS;
    }

    /** The thicket hero: {@code plans} he wakes the hedgehog at the moment that leaves the arm at rest while it is soft; {@code pig}, {@code arm} which of the two he waits for at the trench; {@code second} he leaves the lift in the second arm's rest. */
    private Hero thicketHero(Level start, boolean plans, boolean pig, boolean arm, boolean second) {
        return thicketHero(start, plans, pig, arm, second, null);
    }

    /** {@code aside}: what he does from the lift instead of the route's way on, or null. */
    private Hero thicketHero(Level start, boolean plans, boolean pig, boolean arm, boolean second, BiFunction<Lift, Bramble, Step[]> aside) {
        Sword sword = new Sword();
        List<Bramble> arms = all(start, Bramble.class);
        Bramble a = arms.get(0), b = arms.get(1);
        Hedgehog ball = find(start, Hedgehog.class);
        Lift lift = new Lift(start);
        float warn = h.game().trapWarnings().duration(TrapWarnings.DEFAULT_WARNING_SECONDS);
        float wake = .1f + Hedgehog.NOTICE_TOTAL + warn + Hedgehog.ROLLED_SECONDS;   // from the step into its hearing to its unrolling
        Predicate<Level> due = l -> { float t = (a.cycleTime() + wake) % a.period(); return !plans || t < .3f || t > a.period() - .6f; };
        Predicate<Level> in = l -> (!pig || ball.state() == Hedgehog.State.UNROLL || ball.state() == Hedgehog.State.SNIFF) && (!arm || rests(a, .1f, .95f));
        Step strike = (l, me) -> {
            if (ball.isDefeated()) return !l.player.isSwinging();
            if (ball.hitboxBounds().x - right(me) > 14) walk(true); else if (!l.player.isSwinging()) h.pressed.add(Input.Keys.K);
            return false;
        };
        Step[] toTheTrenchEnd = {walkTo(THICKET + 96), waitFor(pig ? due : l -> !arm || rests(a, .5f, .95f)), pig ? walkTo(THICKET + 154) : (l, me) -> true, pig ? waitFor(in) : (l, me) -> true, strike,
            walkTo(THICKET + 400), hop(THICKET + 406, THICKET + 470)};
        Step[] on = aside == null ? fromTheFloorBeforeTheLift(lift, b, second, (l, me) -> true) : Stream.concat(Stream.of(toTheLift(lift, b, second)), Stream.of(aside.apply(lift, b))).toArray(Step[]::new);
        Hero route = script(Stream.concat(Stream.of(toTheTrenchEnd), Stream.of(on)).toArray(Step[]::new));
        return (l, me) -> {
            lift.look();
            route.act(l, me);
            if (right(me) > THICKET + 760) sword.answer(l, me);
        };
    }

    /** From the floor before the lift on to it. */
    private Step[] toTheLift(Lift lift, Bramble b, boolean second) {
        Predicate<Level> board = l -> {
            if (!lift.known() || lift.in(.68f) < 234) return false;
            if (!second) return true;
            for (float t = .7f; t < 4; t += STEP) {
                if (lift.in(t) <= LIFT_OFF && rests(b, t, .35f)) return true;
                if (lift.in(t) < 222 && !rests(b, t, 0)) return false;
            }
            return false;
        };
        return new Step[]{hop(THICKET + 550, THICKET + 606, board)};
    }

    /** The route from the floor before the lift to the exit; {@code atTheFarCliff} is done there before he leaves it. */
    private Step[] fromTheFloorBeforeTheLift(Lift lift, Bramble b, boolean second, Step atTheFarCliff) {
        Predicate<Level> off = l -> second ? lift.in(0) <= LIFT_OFF && rests(b, 0, .35f) : lift.in(0) <= LIFT_HIGH + 2;
        return Stream.concat(Stream.of(toTheLift(lift, b, second)), Stream.of(walkTo(THICKET + 606), out(THICKET + 690, off), hop(THICKET + 696, THICKET + 764), atTheFarCliff, walkTo(THICKET + 916),
            hop(THICKET + 938, THICKET + 1000), hop(THICKET + 1004, THICKET + 1066), walkTo(THICKET + 1200))).toArray(Step[]::new);
    }

    @Test void theThicketAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-thicket", l -> thicketHero(l, true, true, true, true));
        assertEquals(6, jumpsAndChain[0], "jumps");
        assertEquals(3, jumpsAndChain[1], "chain");
    }

    /** The mob between the leg-hold and the last pit walks its ground to the floor's edge and never over it: it once started over the pit and was gone before the hero came (#975, #977). */
    @Test void theThicketsMobStaysOnItsFloor() {
        Level level = h.room("forest-3", "forest-thicket");
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        RedMob mob = find(level, RedMob.class);
        float left = Float.MAX_VALUE, right = 0;
        for (int f = 0; f < 60 * 60; f++) {
            level.update(STEP);
            Rectangle body = mob.hitboxBounds();
            assertFalse(mob.isDefeated(), "gone at frame " + f);
            assertEquals(304, feet(body), .01f, "its feet at frame " + f);
            left = Math.min(left, body.x - THICKET);
            right = Math.max(right, right(body) - THICKET);
        }
        assertEquals(862, left, 1, "the left end of its walk");
        assertEquals(914, right, 1, "the right end: past the mouth of the passage");
    }

    @Sweep
    @Test void thicketIsPassedFromEveryStart() {
        assertAll(
            () -> assertEquals(12.77f, everyStart("forest-thicket", l -> thicketHero(l, true, true, true, true), false, 19.40f), PIN_MARGIN),
            () -> assertEquals(13.18f, everyStart("forest-thicket", l -> thicketHero(l, true, true, true, true), true, 19.80f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void thicketPassesFromStartZero() {
        assertAll(() -> assertEquals(16.57f, startZero("forest-thicket", l -> thicketHero(l, true, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(16.57f, startZero("forest-thicket", l -> thicketHero(l, true, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theThicketKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-thicket", l -> thicketHero(l, false, false, false, true)), "runs on into the trench"),
            () -> assertEquals(0, goodOfSample("forest-thicket", l -> thicketHero(l, false, false, true, true)), "no wait for the hedgehog"),
            () -> assertTrue(goodOfSample("forest-thicket", l -> thicketHero(l, false, true, false, true)) < SAMPLE * 3 / 10, "no wait for the arm: the arm's clock lets him by when he happens to meet its rest"),
            () -> assertTrue(goodOfSample("forest-thicket", l -> thicketHero(l, true, true, true, false)) < SAMPLE / 5, "rides the lift to its top with no look at the arm"));
    }

    // ---- the portal of forest-thicket-cave (#960, #1278): on the right shoulder of the hung rock, reached from the lift ----

    private static final String THICKET_CAVE = "forest-thicket-cave";
    /** The tops of the trench's floor, of the floor and of the ledge beside the lift. */
    private static final float TRENCH = 336, FLOOR = 304, LEDGE = 192;
    /**
     * The last jump enters when it is pressed with the body's left edge (room x) in this span: from the ledge (its left end is at x 496, so he stands down to
     * 483), and on past it while he can still jump. A jump asked for past {@link #WINDOW_LEFT} - {@link #SLACK_LEFT} or short of {@link #WINDOW_RIGHT} +
     * {@link #SLACK_RIGHT} may go either way: he moves 2 px a frame, and the grace after the ledge ends between two frames.
     */
    private static final int WINDOW_LEFT = 452, WINDOW_RIGHT = 504, SLACK_LEFT = 7, SLACK_RIGHT = 3;

    private Rectangle portal(Level level) { return level.roomLayout.decoyNamed(THICKET_CAVE).rect(); }

    /** The room with nothing that kills: what is left is its shape and the lift. */
    private Level bare() {
        Level level = room("forest-thicket");
        level.resetCurrentRoom(fresh());
        unarm(level);
        return level;
    }

    private void unarm(Level level) { level.objects.removeIf(o -> o instanceof Enemy || o instanceof Bramble); }

    /**
     * The way in: on the lift, when its top is at {@link #LIFT_OFF} or higher and the second arm rests (when the route leaves it to the right), a jump
     * left on to the ledge; on the ledge to the left, and the last jump when the body's left
     * edge is at {@code at} (room x) or less.
     */
    private Hero shoulderHero(Level start, float at) {
        return thicketHero(start, true, true, true, true, (lift, b) -> {
            boolean[] jumped = {false, false};
            Step offTheLift = (l, me) -> {
                if (!jumped[0]) {
                    if (!l.player.isOnGround()) return false;
                    if (right(me) < THICKET + 625) { walk(true); return false; }
                    if (lift.in(0) > LIFT_OFF || !rests(b, 0, .35f)) return false;
                    jumped[0] = true;
                    walk(false);
                    jump();
                    return false;
                }
                if (me.x > THICKET + 555) walk(false);
                return feet(me) == LEDGE && l.player.isOnGround() && me.x <= THICKET + 560;
            };
            Step ontoTheShoulder = (l, me) -> {
                walk(false);
                if (!jumped[1] && me.x <= THICKET + at) { jump(); jumped[1] = true; }
                return false;
            };
            return new Step[]{offTheLift, ontoTheShoulder};
        });
    }

    /** Plays {@code hero} from a start after {@code delay} frames; the frames until the portal takes him, or -1 (a death, or never). */
    private int intoThePortal(Level level, int delay, Function<Level, Hero> hero) {
        level.resetCurrentRoom(fresh());
        h.held.clear(); h.pressed.clear();
        for (int f = 0; f < delay; f++) level.update(STEP);
        Hero route = hero.apply(level);
        for (int f = 1; f <= 60 * 30; f++) {
            frame(level, route);
            if (dead(level)) return -1;
            if (level.atDecoy()) return f;
        }
        return -1;
    }

    /** He sees it from where he sets off, and from the floor he comes back to: the whole portal is in the camera. */
    @Test void theThicketsPortalIsInViewFromTheEntrance() {
        Level level = room("forest-thicket");
        level.resetCurrentRoom(fresh());
        assertInView(level);
        assertTrue(level.startAtDecoy(THICKET_CAVE, fresh()));
        assertInView(level);
    }

    private void assertInView(Level level) {
        Vector2 camera = level.player.roomCameraTarget();
        assertTrue(new Rectangle(camera.x, camera.y, 640, 360).contains(portal(level)), "the portal " + portal(level) + " from the camera at " + camera);
    }

    /** The way in from a few starts, in both settings of the longer-warnings assist: by the lift, the ledge and the last jump. */
    @Test void theThicketsPortalIsReachedFromTheLift() {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            Level level = room("forest-thicket");
            for (int d = 0; d < STARTS; d += 200) {
                int frames = intoThePortal(level, d, l -> shoulderHero(l, 496));
                assertTrue(frames > 0, "start " + d + ", longer=" + longer + ": " + level.player.hitboxBounds());
            }
        }
        setLonger(false);
    }

    /** The same from every fourth of all the starts, with the last jump at each end of its span and in its middle. */
    @Sweep
    @Test void theThicketsPortalIsReachedFromEveryStart() {
        Level level = room("forest-thicket");
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            for (float at : new float[]{WINDOW_RIGHT, 496, WINDOW_LEFT}) {
                int in = 0, quickest = Integer.MAX_VALUE, slowest = 0;
                for (int d = 0; d < STARTS; d += STRIDE) {
                    int frames = intoThePortal(level, d, l -> shoulderHero(l, at));
                    if (frames < 0) continue;
                    in++;
                    quickest = Math.min(quickest, frames);
                    slowest = Math.max(slowest, frames);
                }
                System.out.printf(Locale.ROOT, "NEW forest-thicket portal: last jump at %.0f: in %d of %d, %.2f to %.2f s (longer=%s)%n", at, in, SAMPLE, quickest * STEP, slowest * STEP, longer);
                assertEquals(SAMPLE, in, "last jump at " + at + ", longer=" + longer);
            }
        }
        setLonger(false);
    }

    /** Going back from the cliff is a way in too: a jump left on to the ledge in the arm's rest, then the same last jump. */
    @Test void theShoulderIsReachedByGoingBackFromTheCliffToo() {
        Level level = bare();
        place(level, THICKET + 660, 160);
        level.player.facingRight = false;
        boolean[] jumped = {false, false};
        boolean in = false;
        for (int f = 0; f < 240 && !in; f++) {
            h.held.clear(); h.pressed.clear();
            walk(false);
            Rectangle me = level.player.hitboxBounds();
            if (!jumped[0] && level.player.isOnGround()) { jump(); jumped[0] = true; }
            else if (!jumped[1] && level.player.isOnGround() && feet(me) == LEDGE && me.x <= THICKET + 496) { jump(); jumped[1] = true; }
            level.update(STEP);
            in = level.atDecoy();
        }
        assertTrue(in && jumped[1], "in the portal by the ledge: " + level.player.hitboxBounds());
    }

    /** A jump left off the lift while the arm is fully out kills, at every such moment at which he stands on the lift clear of the arm. */
    @Test void aJumpOffTheLiftWhileTheArmIsOutDies() {
        Level level = room("forest-thicket");
        int pressed = 0;
        for (int d = 0; d < 200; d++) for (float left : new float[]{594, 612, 640}) {   // 200 frames: one period of the arm and of the lift
            level.resetCurrentRoom(fresh());
            h.held.clear(); h.pressed.clear();
            for (int f = 0; f < d; f++) level.update(STEP);
            Bramble arm = all(level, Bramble.class).get(1);
            if (arm.currentPhase() != Bramble.Phase.HOLD) continue;
            place(level, THICKET + left, level.ground.escalators.get(0).getY());
            if (arm.lethalTo(level.player.hitboxBounds())) continue;
            level.player.facingRight = false;
            level.update(STEP);   // he stands before he can jump
            if (dead(level)) continue;
            for (int f = 0; f < 60 && !dead(level); f++) {
                h.held.clear(); h.pressed.clear();
                walk(false);
                if (f == 0) jump();
                level.update(STEP);
                if (f == 0) assertTrue(level.player.velocity.y < 0 || dead(level), "he left the lift, frame " + d);
            }
            assertTrue(dead(level), "from " + left + " in frame " + d + ": " + level.player.hitboxBounds());
            pressed++;
        }
        assertTrue(pressed > 0, "there is such a moment");
        System.out.println("NEW forest-thicket: jumps off the lift into the arm: " + pressed);
    }

    /**
     * From the ledge, to the left: the last jump enters from {@link #WINDOW_LEFT} to {@link #WINDOW_RIGHT}, and short of it or past it he comes
     * down unharmed. He lets go of the key once he is down: held on, it walks him into the first arm, or into the hedgehog if it lives.
     */
    @Test void theLastJumpHasItsSpanAndAMissIsHarmless() {
        Level level = room("forest-thicket");
        for (float at = 400; at <= 560; at++) {
            level.resetCurrentRoom(fresh());
            level.objects.removeIf(Enemy.class::isInstance);
            place(level, THICKET + 562, LEDGE);   // left of the second arm's reach
            level.player.facingRight = false;
            boolean jumped = false, in = false;
            for (int f = 0; f < 200 && !in; f++) {
                h.held.clear(); h.pressed.clear();
                if (!(level.player.isOnGround() && feet(level.player.hitboxBounds()) >= FLOOR)) walk(false);   // down, he stops
                if (!jumped && level.player.hitboxBounds().x <= THICKET + at) { jump(); jumped = true; }
                level.update(STEP);
                assertFalse(dead(level), "last jump at " + at + ", frame " + f);
                in = level.atDecoy();
            }
            boolean edge = at > WINDOW_LEFT - SLACK_LEFT && at < WINDOW_LEFT || at > WINDOW_RIGHT && at < WINDOW_RIGHT + SLACK_RIGHT;
            if (!edge) assertEquals(at >= WINDOW_LEFT && at <= WINDOW_RIGHT, in, "last jump at " + at + ": " + level.player.hitboxBounds());
            if (in) continue;
            float feet = feet(level.player.hitboxBounds());
            assertTrue(level.player.isOnGround() && (feet == FLOOR || feet == TRENCH), "last jump at " + at + ": down unharmed, " + level.player.hitboxBounds());
        }
    }

    /**
     * Walks or runs from {@code left} on {@code surface} (room x) with one direction held from frame {@code from} and jumps in frame {@code press} (never
     * when it is -1, at every landing when it is -2): the portal never takes him.
     */
    private void neverEnters(Level level, float left, float surface, boolean right, int from, int press) {
        level.resetCurrentRoom(fresh());
        unarm(level);
        place(level, THICKET + left, surface);
        level.player.facingRight = right;
        for (int f = 0; f < 200; f++) {
            h.held.clear(); h.pressed.clear();
            if (f >= from) walk(right);
            if (f == press || press == -2 && f > 0 && level.player.isOnGround()) jump();
            level.update(STEP);
            assertFalse(level.atDecoy(), "from " + left + " at " + surface + (right ? " right" : " left") + " from frame " + from + ", jump in frame " + press + ", frame " + f);
            if (dead(level)) return;
        }
    }

    /** From the trench, the floor at the start and the floor before the lift, where he comes back, either way: no jump ends in the portal. */
    @Test void noJumpFromBelowEntersTheThicketsPortal() {
        Level level = bare();
        float[][] floors = {{160, 402, TRENCH}, {16, 146, FLOOR}, {416, 546, FLOOR}};
        for (float[] floor : floors) for (float left = floor[0]; left <= floor[1]; left += 4) for (int from : new int[]{0, 12}) for (int press = -2; press <= 60; press += 2) {
            neverEnters(level, left, floor[2], false, from, press);
            neverEnters(level, left, floor[2], true, from, press);
        }
        float back = level.roomLayout.decoyNamed(THICKET_CAVE).start().x + HeroBody.LEFT - THICKET;
        for (int press = -2; press <= 60; press++) for (int from : new int[]{0, 6, 12, 18}) {
            neverEnters(level, back, FLOOR, false, from, press);
            neverEnters(level, back, FLOOR, true, from, press);
        }
    }

    /**
     * From the lift to the left with the key held, at every height of the lift: one jump in the first half second, or none, never ends in the portal.
     * The way in takes a second jump.
     */
    @Test void aLeapOffTheLiftDoesNotReachTheShoulderByItself() {
        Level level = bare();
        for (int phase = 0; phase < 130; phase += 5) for (float left = 592; left <= 642; left += 10) for (int press = -1; press <= 32; press++) {
            level.resetCurrentRoom(fresh());
            unarm(level);
            for (int d = 0; d < phase; d++) level.update(STEP);
            neverEntersFrom(level, THICKET + left, level.ground.escalators.get(0).getY(), press, "off the lift, phase " + phase);
        }
    }

    /** From the cliff and from its far end, back to the left with the key held: no one jump carries him into the portal. */
    @Test void noLeapFromTheCliffReachesTheShoulderByItself() {
        Level level = bare();
        for (int phase = 0; phase < 130; phase += 10) for (float[] stand : new float[][]{{656, 690}, {752, 786}}) for (float left = stand[0]; left <= stand[1]; left += 4)
            for (int press = -1; press <= 60; press += 2) {
                level.resetCurrentRoom(fresh());
                unarm(level);
                for (int d = 0; d < phase; d++) level.update(STEP);
                neverEntersFrom(level, THICKET + left, 160, press, "from the cliff at " + left + ", phase " + phase);
            }
    }

    /** Walks left from {@code left} (map x) on {@code surface}, one jump in frame {@code press} + 1 (none when -1): never in the portal. */
    private void neverEntersFrom(Level level, float left, float surface, int press, String where) {
        place(level, left, surface);
        level.player.facingRight = false;
        for (int f = 0; f < 200; f++) {
            h.held.clear(); h.pressed.clear();
            walk(false);
            if (press >= 0 && f == press + 1) jump();
            level.update(STEP);
            assertFalse(level.atDecoy(), where + ", from " + (left - THICKET) + ", jump " + press + ", frame " + f);
            if (dead(level)) return;
        }
    }

    /** The mastered route never touches the portal, in either setting of the longer-warnings assist. */
    @Test void theMasteredRouteNeverTouchesTheThicketsPortal() {
        for (boolean longer : new boolean[]{false, true}) {
            int[] touched = {0};
            startZero("forest-thicket", l -> {
                Hero route = thicketHero(l, true, true, true, true);
                Rectangle door = portal(l);
                return (level, me) -> { route.act(level, me); if (door.overlaps(me)) touched[0]++; };
            }, longer);
            assertEquals(0, touched[0], "frames in the portal, longer=" + longer);
        }
    }

    /** Where he comes back from the cave he may stand as long as he likes. */
    @Test void theWayBackIsSafeToStandIn() {
        Level level = room("forest-thicket");
        assertTrue(level.startAtDecoy(THICKET_CAVE, fresh()));
        level.roomRipple().clear();
        h.held.clear(); h.pressed.clear();
        for (int f = 0; f < 60 * 25; f++) {
            level.update(STEP);
            assertFalse(dead(level) || level.atDecoy(), "frame " + f);
        }
        assertEquals(FLOOR, feet(level.player.hitboxBounds()), .01f);
    }

    /**
     * From where he comes back the lift takes him on, and the rest of the route runs to the exit, whenever he sets off. He waits on the far cliff for
     * the RedMob to be at the right end of its walk: from here he reaches it at other moments than from the entrance.
     */
    @Test void theRoomIsFinishableFromTheWayBack() {
        Level level = room("forest-thicket");
        for (int delay = 0; delay < 1200; delay += 40) {
            assertTrue(level.startAtDecoy(THICKET_CAVE, fresh()));
            level.roomRipple().clear();
            h.held.clear(); h.pressed.clear();
            for (int f = 0; f < delay; f++) level.update(STEP);
            Lift lift = new Lift(level);
            RedMob mob = find(level, RedMob.class);
            Hero route = script(fromTheFloorBeforeTheLift(lift, all(level, Bramble.class).get(1), true, waitFor(l -> mob.hitboxBounds().x >= THICKET + 893)));
            Sword sword = new Sword();
            boolean out = false;
            for (int f = 0; f < 60 * 30 && !out; f++) {
                frame(level, (l, me) -> {
                    lift.look();
                    route.act(l, me);
                    if (right(me) > THICKET + 760) sword.answer(l, me);
                });
                assertFalse(dead(level), "after " + delay + " frames, frame " + f + " at " + level.player.hitboxBounds());
                out = level.atRoomExit() || level.player.getState() == Player.State.DISAPPEARING;
            }
            assertTrue(out, "after " + delay + " frames: " + level.player.hitboxBounds());
        }
    }

    @Test void theEntrancesAreSafe() { entrancesAreSafe("forest-thicket"); }
}
