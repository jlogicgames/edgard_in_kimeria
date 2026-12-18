package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.HangingHive;
import com.jlogicsoftware.kimeria.entity.objects.ThornVine;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-swing}: a scripted hero who looks before he acts passes it with no charge from every start, with and without the longer-warnings assist, and the wrong answers to its knot die (#952, D220, D271). Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestSwingTest extends Forest2RouteHero {
    @Test void swingAsksForItsJumps() {
        int[] j = jumpsAndChain("forest-swing", l -> swingHero(l, true, true));
        assertEquals(4, j[0], "jumps of the mastered route (D271)");
        assertEquals(2, j[1], "the chain of required jumps beside a threat (D271)");
    }

    // -- forest-swing --

    private static final float SWING = RoomEdge.x("forest-2", "forest-swing");

    /** The swing hero: {@code against} he walks against the platform to its near end until the vine has passed, {@code calm} he lands on the islet's edge and waits for the rain to end. */
    private Hero swingHero(Level start, boolean against, boolean calm) {
        Escalator raft = start.ground.escalators.get(0);
        ThornVine vine = find(start, ThornVine.class);
        HangingHive hive = find(start, HangingHive.class);
        float[] last = {raft.getX(), 0};
        Predicate<Level> comes = l -> raft.getX() < SWING + 256 && (last[1] < 0 && raft.getX() < SWING + 250 || last[1] > 0);
        Step board = new Step() {
            private int state, air;
            @Override public boolean act(Level l, Rectangle me) {
                if (state == 0) {
                    if (right(me) < SWING + 216) { walk(true); return false; }
                    if (!comes.test(l)) return false;
                    state = 1; jump(); walk(true); return false;
                }
                if (++air > 4 && l.player.isOnGround()) return true;
                if (right(me) < raft.getX() + (against ? 14 : 34)) walk(true);
                return false;
            }
        };
        float[] swung = {vine.angle(), 0};
        Step hold = (l, me) -> {
            if (!against) return right(me) >= SWING + 440;
            if (swung[1] < 0 && vine.angle() < Math.toRadians(-30) && raft.getX() > SWING + 330) return true;
            if (right(me) > raft.getX() + 10) walk(false);
            return false;
        };
        Predicate<Level> dry = l -> { float c = hive.cycleTime(); return c > .62f && c < 2.3f; };
        Hero route = script(board, hold, hop(SWING + 440, calm ? SWING + 526 : SWING + 1192), waitFor(l -> !calm || dry.test(l)),
            hop(SWING + 548, SWING + 660), over(SWING + 712, SWING + 690, SWING + 790, l -> true), overLow(swarm(start, SWING + 872)), walkTo(SWING + 1024)); // the leap off the islet follows the landing at once, held to the far floor (D271, #974)
        return (l, me) -> {
            float d = raft.getX() - last[0]; if (d != 0) last[1] = d; last[0] = raft.getX();
            float a = vine.angle() - swung[0]; if (a != 0) swung[1] = a; swung[0] = vine.angle();
            route.act(l, me);
        };
    }

    @Sweep
    @Test void swingIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(9.63f, everyStart("forest-swing", l -> swingHero(l, true, true), false, 19.82f), PIN_MARGIN), () -> assertEquals(9.63f, everyStart("forest-swing", l -> swingHero(l, true, true), true, 19.82f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void swingPassesFromStartZero() {
        assertAll(() -> assertEquals(18.70f, startZero("forest-swing", l -> swingHero(l, true, true), false), PIN_MARGIN),
            () -> assertEquals(18.70f, startZero("forest-swing", l -> swingHero(l, true, true), true), PIN_MARGIN));
    }

    @Test void theSwingKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-swing", l -> swingHero(l, false, true)), "the platform ridden standing"),
            () -> assertEquals(0, goodOfSample("forest-swing", l -> swingHero(l, true, false)), "a jump through the rain"));
    }

    /** Each new answer of #1105 (D303) left out, the rest of the route as it is: the leap over the two roots, the jump over the low swarm;
     *  in both settings of the longer-warnings assist, the swarms flying as shipped. */
    @Sweep
    @Test void aDangerLeftOutIsNotWalkedThrough() {
        assertAll(
            () -> unanswered("forest-swing", SWING + 712, l -> swingHero(l, true, true), 0, 0),
            () -> unanswered("forest-swing", SWING + 872, l -> swingHero(l, true, true), 0, 0));
    }

    /** What a death at the new dangers costs (D105): the route that leaves one of them out dies there this long after setting off. */
    @Sweep
    @Test void aDeathAtTheNewDangersIsPinned() {
        assertAll(
            () -> lateDeath("forest-swing", SWING + 712, l -> swingHero(l, true, true), 13.87f, 14.90f),
            () -> lateDeath("forest-swing", SWING + 872, l -> swingHero(l, true, true), 15.27f, 16.30f));
    }

    /** The entrance is safe: a hero who stands at the start for 25 s is never hurt. */
    @Test void theEntranceIsSafe() { entrancesAreSafe("forest-swing"); }
}
