package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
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
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code forest-thicket} of forest-3: the hedgehog, the two brambles, the lift and the RedMob (#954, #975, #977), and the portal of its cave (#960).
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
        Sword sword = new Sword();
        List<Bramble> arms = all(start, Bramble.class);
        Bramble a = arms.get(0), b = arms.get(1);
        Hedgehog ball = find(start, Hedgehog.class);
        RedMob mob = find(start, RedMob.class);
        Lift lift = new Lift(start);
        Step pit = hop(THICKET + 878, THICKET + 932);
        float warn = h.game().trapWarnings().duration(TrapWarnings.DEFAULT_WARNING_SECONDS);
        float wake = .1f + Hedgehog.NOTICE_TOTAL + warn + Hedgehog.ROLLED_SECONDS;   // from the step into its hearing to its unrolling
        Predicate<Level> due = l -> { float t = (a.cycleTime() + wake) % a.period(); return !plans || t < .3f || t > a.period() - .6f; };
        Predicate<Level> in = l -> (!pig || ball.state() == Hedgehog.State.UNROLL || ball.state() == Hedgehog.State.SNIFF) && (!arm || rests(a, .1f, .95f));
        Step strike = (l, me) -> {
            if (ball.isDefeated()) return !l.player.isSwinging();
            if (ball.hitboxBounds().x - right(me) > 14) walk(true); else if (!l.player.isSwinging()) h.pressed.add(Input.Keys.K);
            return false;
        };
        Predicate<Level> off = l -> second ? lift.in(0) <= LIFT_OFF && rests(b, 0, .35f) : lift.in(0) <= LIFT_HIGH + 2;
        Predicate<Level> board = l -> {
            if (!lift.known() || lift.in(.68f) < 234) return false;
            if (!second) return true;
            for (float t = .7f; t < 4; t += STEP) {
                if (lift.in(t) <= LIFT_OFF && rests(b, t, .35f)) return true;
                if (lift.in(t) < 222 && !rests(b, t, 0)) return false;
            }
            return false;
        };
        Hero route = script(walkTo(THICKET + 96), waitFor(pig ? due : l -> !arm || rests(a, .5f, .95f)), pig ? walkTo(THICKET + 154) : (l, me) -> true, pig ? waitFor(in) : (l, me) -> true, strike, walkTo(THICKET + 400), hop(THICKET + 406, THICKET + 470),
            hop(THICKET + 550, THICKET + 606, board), walkTo(THICKET + 606), out(THICKET + 690, off), hop(THICKET + 696, THICKET + 764), walkTo(THICKET + 808), hop(THICKET + 812, THICKET + 880), (l, me) -> right(me) >= THICKET + 930 || pit.act(l, me), walkTo(THICKET + 1100));
        return (l, me) -> {
            lift.look();
            route.act(l, me);
            if (right(me) > THICKET + 760) sword.answer(l, me);
            if (mob.isDefeated() && !l.player.isOnGround() && right(me) < THICKET + 932) walk(true);   // he came down on the mob: the stomp's bounce carries him over the pit
        };
    }

    @Test void theThicketAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-thicket", l -> thicketHero(l, true, true, true, true));
        assertEquals(5, jumpsAndChain[0], "jumps");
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
        assertEquals(838, left, 1, "the left end of its walk");
        assertEquals(880, right, 1, "the right end: the edge of the pit");
    }

    @Sweep
    @Test void thicketIsPassedFromEveryStart() {
        assertAll(
            () -> assertEquals(11.33f, everyStart("forest-thicket", l -> thicketHero(l, true, true, true, true), false, 17.93f), PIN_MARGIN),
            () -> assertEquals(11.75f, everyStart("forest-thicket", l -> thicketHero(l, true, true, true, true), true, 18.33f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void thicketPassesFromStartZero() {
        assertAll(() -> assertEquals(15.10f, startZero("forest-thicket", l -> thicketHero(l, true, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(15.10f, startZero("forest-thicket", l -> thicketHero(l, true, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theThicketKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-thicket", l -> thicketHero(l, false, false, false, true)), "runs on into the trench"),
            () -> assertEquals(0, goodOfSample("forest-thicket", l -> thicketHero(l, false, false, true, true)), "no wait for the hedgehog"),
            () -> assertTrue(goodOfSample("forest-thicket", l -> thicketHero(l, false, true, false, true)) < SAMPLE * 3 / 10, "no wait for the arm: the arm's clock lets him by when he happens to meet its rest"),
            () -> assertTrue(goodOfSample("forest-thicket", l -> thicketHero(l, true, true, true, false)) < SAMPLE / 5, "rides the lift to its top with no look at the arm"));
    }

    private Level thicketRoom() {
        Level level = room("forest-thicket");
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
        return level;
    }

    @Test void noRunningJumpFromTheThicketsFloorEntersItsPortal() {
        Level level = thicketRoom();
        for (float x = THICKET + 24; x <= THICKET + 148; x += 2) {
            level.resetCurrentRoom(fresh());
            level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
            assertFalse(entersThePortal(level, THICKET + 24, 304, x), "a jump from the start floor at " + x);
        }
    }

    @Test void theThicketsPortalIsOnTheTopLedgeAndTakesHimInOnlyThere() {
        Level level = thicketRoom();
        Rectangle portal = level.roomLayout.decoyNamed("forest-thicket-cave").rect();
        level.resetCurrentRoom(fresh());
        level.player.position.set(portal.x + portal.width / 2 - HeroBody.CENTRE, 88 - HeroBody.FEET);   // the control: on the top ledge he is in it
        boolean in = false;
        for (int f = 0; f < 10; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); in |= level.atDecoy(); }
        assertTrue(in, "on the top ledge at " + portal);
    }

    @Test void theThicketsPortalCanBeClimbedToOnPurpose() {
        Level level = thicketRoom();
        level.resetCurrentRoom(fresh());
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
        assertTrue(climbsIntoThePortal(level, THICKET + 33, 304), "three hops up the stacked ledges from the floor");
    }

    @Test void theEntrancesAreSafe() { entrancesAreSafe("forest-thicket"); }
}
