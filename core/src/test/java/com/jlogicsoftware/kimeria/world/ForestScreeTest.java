package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-scree}: a scripted hero who looks before he acts passes it with no charge from every start, with and without the longer-warnings assist, and the wrong answers to its knot die (#952, D220, D271). Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestScreeTest extends Forest2RouteHero {
    // -- D271: the jumps each room asks of the mastered route (#974) --

    @Test void screeAsksForItsJumps() {
        int[] j = jumpsAndChain("forest-scree", l -> screeHero(true, true));
        assertEquals(5, j[0], "jumps of the mastered route (D271)");
        assertEquals(3, j[1], "the chain of required jumps beside a threat (D271)");
    }

    // -- forest-scree --

    private static final float SCREE = RoomEdge.x("forest-2", "forest-scree");

    /** The scree hero who stands still for the first stone when {@code first}, for the second, on the pit's lip, when {@code second}. */
    private Hero screeHero(boolean first, boolean second) {
        Sword sword = new Sword();
        Predicate<Level> halt = l -> first && shards(l, SCREE, SCREE + 350) || second && shards(l, SCREE + 350, SCREE + 1000);
        Hero route = script(
            walkTo(SCREE + 394, halt), hop(SCREE + 394, second ? SCREE + 408 : SCREE + 446), walkTo(SCREE + 446, halt),
            hop(SCREE + 446, SCREE + 528), hop(SCREE + 534, SCREE + 608), hop(SCREE + 614, SCREE + 690),
            hop(SCREE + 730, SCREE + 830), walkTo(SCREE + 960));
        return (l, me) -> { route.act(l, me); sword.answer(l, me); };
    }

    @Sweep
    @Test void screeIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(9.47f, everyStart("forest-scree", l -> screeHero(true, true), false, 9.97f), PIN_MARGIN), () -> assertEquals(9.88f, everyStart("forest-scree", l -> screeHero(true, true), true, 10.38f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void screePassesFromStartZero() {
        assertAll(() -> assertEquals(9.47f, startZero("forest-scree", l -> screeHero(true, true), false), PIN_MARGIN),
            () -> assertEquals(9.88f, startZero("forest-scree", l -> screeHero(true, true), true), PIN_MARGIN));
    }

    /** Neither stone may be run under: a hero who stops for the first only, for the second only, or for neither dies at every start. */
    @Test void screesStonesStrikeAheadOfARunner() {
        assertEquals(0, goodOfSample("forest-scree", l -> screeHero(false, false)), "no stop at all");
        assertEquals(0, goodOfSample("forest-scree", l -> screeHero(true, false)), "a stop for the first stone only");
        assertEquals(0, goodOfSample("forest-scree", l -> screeHero(false, true)), "a stop for the second stone only");
    }

    /** The entrance is safe: a hero who stands at the start for 25 s is never hurt. */
    @Test void theEntranceIsSafe() { entrancesAreSafe("forest-scree"); }
}
