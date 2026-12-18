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
        assertEquals(6, j[0], "jumps of the mastered route (D271)");
        assertEquals(3, j[1], "the chain of required jumps beside a threat (D271)");
    }

    // -- forest-scree --

    private static final float SCREE = RoomEdge.x("forest-2", "forest-scree");

    /** The scree hero who stands still for the first stone when {@code first}, for the second, on the pit's lip, when {@code second}. */
    private Hero screeHero(boolean first, boolean second) {
        Sword sword = new Sword();
        Predicate<Level> halt = l -> first && shards(l, SCREE, SCREE + 446) || second && shards(l, SCREE + 446, SCREE + 1096);
        Hero route = script(
            leap(SCREE + 128, SCREE + 160), walkTo(SCREE + 490, halt), hop(SCREE + 490, second ? SCREE + 504 : SCREE + 542), walkTo(SCREE + 542, halt),
            hop(SCREE + 542, SCREE + 624), hop(SCREE + 630, SCREE + 704), hop(SCREE + 710, SCREE + 786),
            leap(SCREE + 856, SCREE + 888), walkTo(SCREE + 1056));
        return (l, me) -> { route.act(l, me); sword.answer(l, me); };
    }

    @Sweep
    @Test void screeIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(10.25f, everyStart("forest-scree", l -> screeHero(true, true), false, 10.75f), PIN_MARGIN), () -> assertEquals(10.67f, everyStart("forest-scree", l -> screeHero(true, true), true, 11.17f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void screePassesFromStartZero() {
        assertAll(() -> assertEquals(10.27f, startZero("forest-scree", l -> screeHero(true, true), false), PIN_MARGIN),
            () -> assertEquals(10.68f, startZero("forest-scree", l -> screeHero(true, true), true), PIN_MARGIN));
    }

    /** Neither stone may be run under: a hero who stops for the first only, for the second only, or for neither dies at every start. */
    @Test void screesStonesStrikeAheadOfARunner() {
        assertEquals(0, goodOfSample("forest-scree", l -> screeHero(false, false)), "no stop at all");
        assertEquals(0, goodOfSample("forest-scree", l -> screeHero(true, false)), "a stop for the first stone only");
        assertEquals(0, goodOfSample("forest-scree", l -> screeHero(false, true)), "a stop for the second stone only");
    }

    /** The entrance is safe: a hero who stands at the start for 25 s is never hurt. */
    @Test void theEntranceIsSafe() { entrancesAreSafe("forest-scree"); }

    /** Each thorn group of #1105 not jumped, the rest of the route as it is, in both settings of the longer-warnings assist (D303). */
    @Sweep
    @Test void aDangerLeftOutIsNotWalkedThrough() {
        assertAll(
            () -> unanswered("forest-scree", SCREE + 128, l -> screeHero(true, true), 0, 0),
            () -> unanswered("forest-scree", SCREE + 856, l -> screeHero(true, true), 0, 0));
    }

    /** What a death at the new dangers costs (D105): the route that leaves one of them out dies there this long after setting off, at once and at the latest start. */
    @Sweep
    @Test void aDeathAtTheNewDangersIsPinned() {
        assertAll(
            () -> lateDeath("forest-scree", SCREE + 128, l -> screeHero(true, true), 0.75f, 0.75f),
            () -> lateDeath("forest-scree", SCREE + 856, l -> screeHero(true, true), 8.43f, 8.43f));
    }
}
