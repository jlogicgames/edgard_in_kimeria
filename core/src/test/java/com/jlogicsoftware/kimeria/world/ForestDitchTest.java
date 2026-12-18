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
        assertEquals(6, j[0], "jumps of the mastered route (D271)");
        assertEquals(2, j[1], "the chain of required jumps beside a threat (D271)");
    }

    // -- forest-ditch --

    private static final float DITCH = RoomEdge.x("forest-2", "forest-ditch"), TEETH = DITCH + 400, BAT_TOP = 152, BAT_LOW = 216;

    /** The ditch hero: {@code gob} he hops the gob, {@code jaws} he stands still for the jaws, {@code bat} he waits at the last pit for the bat to be high. */
    private Hero ditchHero(Level start, boolean gob, boolean jaws, boolean bat) {
        Sword sword = new Sword();
        Snail snail = find(start, Snail.class);
        LegHold trap = find(start, LegHold.class);
        Bat flyer = find(start, Bat.class);
        Watch watch = new Watch();
        Step toLip = (l, me) -> {
            if (right(me) >= DITCH + 428) return true;
            if (gob && ScriptedAnswers.gobClose(l, snail)) { jump(); return false; }
            if (jaws && right(me) < TEETH && right(me) > TEETH - 4 && trap.phase() != LegHold.Phase.SHUT) return false;
            walk(true);
            return false;
        };
        Predicate<Level> high = l -> !bat || watch.in(.25f, 50, BAT_TOP, BAT_LOW) <= 170 && watch.in(.5f, 50, BAT_TOP, BAT_LOW) <= 170;
        Hero route = script(
            leap(DITCH + 120, DITCH + 136), hop(DITCH + 236, DITCH + 296), toLip, hop(DITCH + 430, DITCH + 552),
            walkTo(DITCH + 668), hop(DITCH + 670, DITCH + 740, high), leap(DITCH + 800, DITCH + 816), walkTo(DITCH + 912));
        return (l, me) -> { watch.see(flyer.getY()); route.act(l, me); sword.answer(l, me); };
    }

    @Sweep
    @Test void ditchIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(9.47f, everyStart("forest-ditch", l -> ditchHero(l, true, true, true), false, 11.57f), PIN_MARGIN), () -> assertEquals(9.88f, everyStart("forest-ditch", l -> ditchHero(l, true, true, true), true, 11.98f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void ditchPassesFromStartZero() {
        assertAll(() -> assertEquals(9.48f, startZero("forest-ditch", l -> ditchHero(l, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(11.90f, startZero("forest-ditch", l -> ditchHero(l, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theDitchKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-ditch", l -> ditchHero(l, false, true, true)), "the gob not hopped"),
            () -> assertEquals(0, goodOfSample("forest-ditch", l -> ditchHero(l, true, false, true)), "the jaws not waited for"),
            () -> { for (int back = 2; back <= 48; back += 2) { float off = TEETH - back; assertEquals(0, goodOfSample("forest-ditch", l -> script(leap(DITCH + 120, DITCH + 136), hop(DITCH + 236, DITCH + 296), hop(off, DITCH + 792), walkTo(DITCH + 912))), "the jaws jumped from right edge " + off + ": the pit behind them"); } },
            () -> assertTrue(goodOfSample("forest-ditch", l -> ditchHero(l, true, true, false)) < SAMPLE / 3, "the bat not watched"));
    }

    /** The entrance is safe: a hero who stands at the start for 25 s is never hurt. */
    @Test void theEntranceIsSafe() { entrancesAreSafe("forest-ditch"); }

    /** Each thorn group of #1105 not jumped, the rest of the route as it is, in both settings of the longer-warnings assist (D303). */
    @Sweep
    @Test void aDangerLeftOutIsNotWalkedThrough() {
        assertAll(
            () -> unanswered("forest-ditch", DITCH + 120, l -> ditchHero(l, true, true, true), 0, 0),
            () -> unanswered("forest-ditch", DITCH + 800, l -> ditchHero(l, true, true, true), 0, 0));
    }

    /** What a death at the new dangers costs (D105): the route that leaves one of them out dies there this long after setting off, at once and at the latest start. */
    @Sweep
    @Test void aDeathAtTheNewDangersIsPinned() {
        assertAll(
            () -> lateDeath("forest-ditch", DITCH + 120, l -> ditchHero(l, true, true, true), 0.68f, 0.68f),
            () -> lateDeath("forest-ditch", DITCH + 800, l -> ditchHero(l, true, true, true), 8.67f, 10.75f));
    }
}
