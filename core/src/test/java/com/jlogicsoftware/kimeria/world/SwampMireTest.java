package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code swamp-mire}, room 2 of swamp-1: three pools of mire, a sunken log, rotten boughs, a swarm and two slimes (#782). Scripted measurements, not playtests. */
class SwampMireTest extends SwampRouteHero {
    private Hero hero(Level start) { return hero(start, true); }

    /** Who looks sets off over the wide pool when the swarm leaves him room; who does not runs on. */
    private Hero hero(Level start, boolean looks) {
        MosquitoSwarm swarm = all(start, MosquitoSwarm.class).get(0);
        return armed(hop(190, 300), hop(478, 620, looks ? when(swarm, (x, on) -> on ? x >= 588 || x <= 514 : x >= 641 || x <= 552) : l -> true), hop(590, 712), fallen(700), walkTo(800), hop(826, 916), hop(926, 1050), hop(1036, 1140), walkTo(1300));
    }

    @Test void theMasteredRoute() {
        int[] counted = jumpsAndChain("swamp-mire", this::hero);
        assertEquals(6, counted[0], "jumps");
        assertEquals(3, counted[1], "chain");
        assertEquals(10.7f, startZero("swamp-mire", this::hero, false), PIN_MARGIN);
    }

    /** The longer-warnings assist: he waits longer before a leading bough. */
    @Sweep
    @Test void theRoomIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(10.18f, everyStart("swamp-mire", this::hero, false, 15.47f), PIN_MARGIN), () -> assertEquals(10.6f, everyStart("swamp-mire", this::hero, true, 15.88f), PIN_MARGIN));
    }

    @Sweep
    @Test void whoRunsOnMeetsTheSwarmOnNearlyOneStartOfTwo() { assertEquals(161, goodOfSample("swamp-mire", l -> hero(l, false)), "of " + SAMPLE); }

    @Test void theEntranceIsSafe() { entrancesAreSafe("swamp-mire"); }
}
