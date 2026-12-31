package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.RedMob;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code swamp-shore}, room 1 of swamp-1: islets in black water, two reeds, rotten boughs, a swarm and two drowned men (#1267). Scripted measurements, not playtests. */
class SwampShoreTest extends SwampRouteHero {
    private Hero hero(Level start) { return hero(start, true); }

    /** Who looks sets off for the narrow islets when the swarm leaves him room; who does not runs on. */
    private Hero hero(Level start, boolean looks) {
        MosquitoSwarm swarm = all(start, MosquitoSwarm.class).get(0);
        RedMob first = all(start, RedMob.class).get(0);
        return armed(hop(148, 200), hop(238, 356, l -> first.position.x > 368), hop(446, 562), fallen(600), hop(596, 650), hop(686, 802, looks ? when(swarm, (x, on) -> on ? x >= 809 && x <= 829 || x >= 886 : x >= 868) : l -> true), hop(814, 914), hop(926, 1026), walkTo(1300));
    }

    @Test void theMasteredRoute() {
        int[] counted = jumpsAndChain("swamp-shore", this::hero);
        assertEquals(7, counted[0], "jumps");
        assertEquals(3, counted[1], "chain");
        assertEquals(12.5f, startZero("swamp-shore", this::hero, false), PIN_MARGIN);
    }

    /** The longer-warnings assist: he waits longer before a leading bough. */
    @Sweep
    @Test void theRoomIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(11.25f, everyStart("swamp-shore", this::hero, false, 15.7f), PIN_MARGIN), () -> assertEquals(11.67f, everyStart("swamp-shore", this::hero, true, 16.12f), PIN_MARGIN));
    }

    @Sweep
    @Test void whoRunsOnMeetsTheSwarmOnOneStartOfTwo() { assertEquals(150, goodOfSample("swamp-shore", l -> hero(l, false)), "of " + SAMPLE); }

    @Test void theEntranceIsSafe() { entrancesAreSafe("swamp-shore"); }
}
