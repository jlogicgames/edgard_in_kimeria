package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;

import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code swamp-posts}, room 3 of swamp-1: three waters with hummocks and two swarms (#646). Scripted measurements, not playtests. */
class SwampPostsTest extends SwampRouteHero {
    /** The hero who waits on the bank for each swarm, or for neither, and then crosses without a stop: the hummocks give him no time. */
    private Hero hero(Level start, boolean looks) {
        MosquitoSwarm first = all(start, MosquitoSwarm.class).get(0), second = all(start, MosquitoSwarm.class).get(1);
        return armed(hop(174, 256), hop(270, 350),
            walkTo(412), waitFor(looks ? sinking(first) : l -> true), hop(414, 496), hop(510, 592), hop(606, 690),
            walkTo(746), waitFor(looks ? clearRun(second) : l -> true), hop(750, 832), hop(846, 928), hop(942, 1024), hop(1038, 1120), walkTo(1300));
    }

    /** The first swarm has just turned at its top and goes down: it is low when he leaps the gap. */
    private static Predicate<Level> sinking(MosquitoSwarm swarm) {
        float[] last = {Float.NaN};
        return l -> { float y = swarm.position.y, was = last[0]; last[0] = y; return y > was && y >= 218 && y <= 254; };
    }

    /** The second swarm hangs over a hummock whenever he is in the air beside it: where it must be when he sets off, going away and coming back. */
    private static Predicate<Level> clearRun(MosquitoSwarm swarm) {
        float[] last = {Float.NaN};
        return l -> {
            float x = swarm.position.x, was = last[0];
            last[0] = x;
            return x > was ? x >= 837 && x <= 843 || x >= 907 && x <= 913 || x >= 978 : x < was && x >= 900 && x <= 935;
        };
    }

    @Test void theMasteredRoute() {
        int[] counted = jumpsAndChain("swamp-posts", l -> hero(l, true));
        assertEquals(9, counted[0], "jumps");
        assertEquals(4, counted[1], "chain");
        assertEquals(11.28f, startZero("swamp-posts", l -> hero(l, true), false), PIN_MARGIN);
    }

    /** The longer-warnings assist changes nothing here. */
    @Sweep
    @Test void theRouteFromEveryStart() {
        assertAll(() -> assertEquals(10.82f, everyStart("swamp-posts", l -> hero(l, true), false, 17.1f), PIN_MARGIN), () -> assertEquals(10.82f, everyStart("swamp-posts", l -> hero(l, true), true, 17.1f), PIN_MARGIN));
    }

    /** Who does not look at the swarms dies on three starts of four. */
    @Sweep
    @Test void whoRunsOnMeetsASwarm() { assertEquals(70, goodOfSample("swamp-posts", l -> hero(l, false)), "of " + SAMPLE); }

    @Test void theEntranceIsSafe() { entrancesAreSafe("swamp-posts"); }
}
