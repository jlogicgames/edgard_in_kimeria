package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code swamp-mire}, room 2 of swamp-1: three pools of mire, a sunken log, a reed and two slimes (#782). Scripted measurements, not playtests. */
class SwampMireTest extends SwampRouteHero {
    private Hero hero(Level start) {
        return armed(hop(190, 300), hop(478, 620), hop(590, 720), hop(740, 800), hop(826, 916), hop(926, 1040), walkTo(1300));
    }

    @Test void theMasteredRoute() {
        int[] counted = jumpsAndChain("swamp-mire", this::hero);
        assertEquals(6, counted[0], "jumps");
        assertEquals(3, counted[1], "chain");
        assertEquals(9.97f, startZero("swamp-mire", this::hero, false), PIN_MARGIN);
    }

    /** The longer-warnings assist changes nothing here. */
    @Sweep
    @Test void theRouteFromEveryStart() {
        assertAll(() -> assertEquals(9.95f, everyStart("swamp-mire", this::hero, false, 11.18f), PIN_MARGIN), () -> assertEquals(9.95f, everyStart("swamp-mire", this::hero, true, 11.18f), PIN_MARGIN));
    }

    @Test void theEntranceIsSafe() { entrancesAreSafe("swamp-mire"); }
}
