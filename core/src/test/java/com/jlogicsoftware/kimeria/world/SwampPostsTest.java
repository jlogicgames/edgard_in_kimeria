package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code swamp-posts}, room 3 of swamp-1: three waters with hummocks, two swarms and rotten boughs over the banks (#646). Scripted measurements, not playtests. */
class SwampPostsTest extends SwampRouteHero {
    /** First down: it has just turned at its top and is low when he leaps the gap. The hero who waits on the bank for each swarm, or for neither, and then crosses without a stop: the hummocks give him no time. */
    private Hero hero(Level start, boolean looks) {
        MosquitoSwarm first = all(start, MosquitoSwarm.class).get(0), second = all(start, MosquitoSwarm.class).get(1);
        return armed(hop(174, 256), hop(270, 350),
            walkTo(415), fallen(410), walkTo(460), waitFor(looks ? when(first, (y, down) -> down && y >= 218 && y <= 254) : l -> true), hop(462, 544), hop(558, 640), hop(654, 738),
            walkTo(759), fallen(754), walkTo(794), waitFor(looks ? when(second, SwampPostsTest::clearRun) : l -> true), hop(798, 880), hop(894, 976), hop(990, 1072), hop(1086, 1168), walkTo(1300));
    }

    /** The second swarm hangs over a hummock whenever he is in the air beside it: where it must be when he sets off, going away and coming back. */
    private static boolean clearRun(float x, boolean on) { return on ? x >= 885 && x <= 891 || x >= 955 && x <= 961 || x >= 1026 : x >= 948 && x <= 983; }

    @Test void theMasteredRoute() {
        int[] counted = jumpsAndChain("swamp-posts", l -> hero(l, true));
        assertEquals(9, counted[0], "jumps");
        assertEquals(4, counted[1], "chain");
        assertEquals(11.28f, startZero("swamp-posts", l -> hero(l, true), false), PIN_MARGIN);
    }

    /** The longer-warnings assist: he waits longer before a leading bough. */
    @Sweep
    @Test void theRoomIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(11.18f, everyStart("swamp-posts", l -> hero(l, true), false, 17.47f), PIN_MARGIN), () -> assertEquals(11.88f, everyStart("swamp-posts", l -> hero(l, true), true, 17.8f), PIN_MARGIN));
    }

    /** Who does not look at the swarms dies on three starts of four. */
    @Sweep
    @Test void whoRunsOnMeetsASwarm() { assertEquals(71, goodOfSample("swamp-posts", l -> hero(l, false)), "of " + SAMPLE); }

    @Test void theEntranceIsSafe() { entrancesAreSafe("swamp-posts"); }
}
