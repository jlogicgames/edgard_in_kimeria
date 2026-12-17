package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Watch;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-ditch}: a scripted hero who looks before he acts passes it with no charge from every start, with and without the longer-warnings assist, and the wrong answers to its knot die (#952, D220, D271). Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestDitchTest extends Forest2RouteHero {
    @Test void ditchAsksForItsJumps() {
        int[] j = jumpsAndChain("forest-ditch", l -> ditchHero(l, true, true, true));
        assertEquals(4, j[0], "jumps of the mastered route (D271)");
        assertEquals(2, j[1], "the chain of required jumps beside a threat (D271)");
    }

    // -- forest-ditch --

    private static final float DITCH = RoomEdge.x("forest-2", "forest-ditch"), TEETH = DITCH + 368, BAT_TOP = 152, BAT_LOW = 216;

    /** The ditch hero: {@code gob} he hops the gob, {@code jaws} he stands still for the jaws, {@code bat} he waits at the last pit for the bat to be high. */
    private Hero ditchHero(Level start, boolean gob, boolean jaws, boolean bat) {
        Sword sword = new Sword();
        Snail snail = find(start, Snail.class);
        LegHold trap = find(start, LegHold.class);
        Bat flyer = find(start, Bat.class);
        Watch watch = new Watch();
        Step toLip = (l, me) -> {
            if (right(me) >= DITCH + 396) return true;
            if (gob && ScriptedAnswers.gobClose(l, snail)) { jump(); return false; }
            if (jaws && right(me) < TEETH && right(me) > TEETH - 4 && trap.phase() != LegHold.Phase.SHUT) return false;
            walk(true);
            return false;
        };
        Predicate<Level> high = l -> !bat || watch.in(.25f, 50, BAT_TOP, BAT_LOW) <= 170 && watch.in(.5f, 50, BAT_TOP, BAT_LOW) <= 170;
        Hero route = script(
            hop(DITCH + 204, DITCH + 264), toLip, hop(DITCH + 398, DITCH + 520),
            walkTo(DITCH + 636), hop(DITCH + 638, DITCH + 760, high), walkTo(DITCH + 880));
        return (l, me) -> { watch.see(flyer.getY()); route.act(l, me); sword.answer(l, me); };
    }

    @Sweep
    @Test void ditchIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(8.40f, everyStart("forest-ditch", l -> ditchHero(l, true, true, true), false, 10.50f), PIN_MARGIN), () -> assertEquals(8.82f, everyStart("forest-ditch", l -> ditchHero(l, true, true, true), true, 10.92f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void ditchPassesFromStartZero() {
        assertAll(() -> assertEquals(8.73f, startZero("forest-ditch", l -> ditchHero(l, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(8.83f, startZero("forest-ditch", l -> ditchHero(l, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theDitchKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-ditch", l -> ditchHero(l, false, true, true)), "the gob not hopped"),
            () -> assertEquals(0, goodOfSample("forest-ditch", l -> ditchHero(l, true, false, true)), "the jaws not waited for"),
            () -> { for (int back = 2; back <= 48; back += 2) { float off = TEETH - back; assertEquals(0, goodOfSample("forest-ditch", l -> script(hop(DITCH + 204, DITCH + 264), hop(off, DITCH + 760), walkTo(DITCH + 880))), "the jaws jumped from right edge " + off + ": the pit behind them"); } },
            () -> assertTrue(goodOfSample("forest-ditch", l -> ditchHero(l, true, true, false)) < SAMPLE / 3, "the bat not watched"));
    }

    /** The entrance is safe: a hero who stands at the start for 25 s is never hurt. */
    @Test void theEntranceIsSafe() { entrancesAreSafe("forest-ditch"); }
}
