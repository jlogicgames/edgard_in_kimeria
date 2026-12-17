package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-burrow-cave}, a side-room cave (#960, {@code docs/FOREST_CAVES_DRAFTS.md}), through the real shipped map and real Level updates, one
 * frame at a time: the snails' stair (page 3 on the far ledge, about half of the imprecise
 * tries get out: measured 49.0 to 53.0 % of 2000 over the four seeds, 46.7 to 54.0 % of the 1000 run here, band 45 to 55 %;
 * before #1103 filled it 88 %: the 49 % written here then came from a script that stood for ever at the rock step when it took off late).
 *
 * <p>The share of "imprecise" heroes is a measurement of the map, not a chance: each hero starts 0 to 59 frames late and every
 * timed action (a take-off, a wait that ends on something he sees) is shifted by -12 to +12 frames (-26 to +26 px of running), drawn
 * from a seeded generator; four seeds, the band is the tolerance of the measurement.
 */
class ForestBurrowCaveTest extends Forest2CaveRouteHero {
    // ---- the burrow cave ----

    @Test void theBurrowsLearnedRouteLeavesFromAnyStartInTheFirstSecond() {
        Level level = cave("forest-burrow", CAVE);
        for (int delay = 0; delay < 60; delay += 3) {
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            CaveHero hero = ForestBurrowCaveRoute.out(level, delay, null);
            assertEquals(End.OUT, play(level, hero, 60 * 15), "delay " + delay);
        }
    }

    @Test void aHeroWhoOnlyWalksOnIsShotByTheFloorSnail() {
        Level level = cave("forest-burrow", CAVE);
        assertEquals(End.HIT, play(level, ForestBurrowCaveRoute.walker(level), 60 * 15));
    }

    @Test void theBurrowsMiddleHopsHaveAWindowOfAboutFiftyFivePixels() {
        Level level = cave("forest-burrow", CAVE);
        for (int k = 1; k <= 2; k++) {
            int steps = windowSteps(level, ForestBurrowCaveRoute::out, ForestBurrowCaveRoute.AT, k, 3 * k + 2);
            assertTrue(steps >= 16 && steps <= 22, "hop " + k + ": " + steps * 3 + " px (measured 54 and 51)");
        }
    }

    @Sweep
    @Test void aboutHalfOfTheImpreciseTriesLeaveTheBurrow() {
        Level level = cave("forest-burrow", CAVE);
        for (int seed : SEEDS) {
            double pct = share(level, ForestBurrowCaveRoute::out, ForestBurrowCaveRoute.TIMED, seed, 1000);
            assertTrue(pct >= 45 && pct <= 55, "seed " + seed + ": " + pct + " %");
        }
    }

    @Test void thePageIsTakenOverTheFarLedgesAndKeptWhenCarriedOut() {
        Level level = cave("forest-burrow", CAVE);
        assertEquals(0, h.game().artifacts().pagesMask());
        assertEquals(End.OUT, play(level, ForestBurrowCaveRoute.withThePage(level, 0, null), 60 * 25));
        assertEquals(1 << 2, h.game().artifacts().pagesMask(), "page 3");
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertEquals("forest-burrow", level.currentRoomName());
        level.resetCurrentRoom(fresh());
        assertEquals(1 << 2, h.game().artifacts().pagesMask(), "carried out, it is his");
    }

    @Test void aDeathInTheBurrowLosesThePageAgain() {
        Level level = cave("forest-burrow", CAVE);
        CaveHero hero = ForestBurrowCaveRoute.withThePage(level, 0, null);
        for (int f = 0; f < 60 * 25 && h.game().artifacts().pagesMask() == 0; f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
        }
        assertEquals(1 << 2, h.game().artifacts().pagesMask(), "taken");
        level.resetCurrentRoom(fresh());
        assertEquals(0, h.game().artifacts().pagesMask(), "D26: lost with the room");
    }

    @Test void theBurrowsWayBackAndContinueLeaveTheRoomFinishable() {
        Level level = cave("forest-burrow", CAVE);
        assertEquals(End.OUT, play(level, ForestBurrowCaveRoute.out(level, 0, null), 60 * 15));
        level.beginLeaving();
        level.enterNextRoom(fresh());
        walkOnToTheExit(level, "forest-burrow", true);
        Level again = room("forest-burrow");
        assertTrue(again.startAtDecoy(CAVE, fresh()));
        again.roomRipple().clear();
        assertFalse(again.inSideRoom());
        walkOnToTheExit(again, "forest-burrow", true);
    }
}
