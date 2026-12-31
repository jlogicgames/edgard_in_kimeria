package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.RedMob;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code swamp-shore}, room 1 of swamp-1: islets in black water, two reeds and two drowned men (#1267). Scripted measurements, not playtests. */
class SwampShoreTest extends SwampRouteHero {
    private Hero hero(Level start) {
        RedMob first = all(start, RedMob.class).get(0);
        return armed(hop(148, 200), hop(238, 356, l -> first.position.x > 368), hop(446, 562), hop(596, 650), hop(686, 802), hop(814, 914), hop(926, 1026), walkTo(1300));
    }

    @Test void theMasteredRoute() {
        int[] counted = jumpsAndChain("swamp-shore", this::hero);
        assertEquals(7, counted[0], "jumps");
        assertEquals(3, counted[1], "chain");
        assertEquals(11.37f, startZero("swamp-shore", this::hero, false), PIN_MARGIN);
    }

    /** The longer-warnings assist changes nothing here. */
    @Sweep
    @Test void theRouteFromEveryStart() {
        assertAll(() -> assertEquals(10.52f, everyStart("swamp-shore", this::hero, false, 14.97f), PIN_MARGIN), () -> assertEquals(10.52f, everyStart("swamp-shore", this::hero, true, 14.97f), PIN_MARGIN));
    }

    @Test void theEntranceIsSafe() { entrancesAreSafe("swamp-shore"); }
}
