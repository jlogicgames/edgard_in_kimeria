package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-burrow-cave}, the first tall cave (#981, D309, {@code docs/FOREST_CAVES_DRAFTS.md}), 544 px high and entered at its top, through the real
 * shipped map and real Level updates, one frame at a time: down the left side by three hops, along the floor over the snails, the bat and the swarms,
 * and out by the right wall; or up the right side by four ledges for page 3 and a drop to the exit. About 55 % of the imprecise tries get out: measured
 * 53.8 to 57.0 % of 1000 on each of the four seeds, band 52 to 58 % (D277: the aim 55 %, three points either way).
 *
 * <p>The share of "imprecise" heroes is a measurement of the map, not a chance: each hero starts 0 to 59 frames late and every
 * timed action (a take-off, a wait that ends on something he sees) is shifted by -12 to +12 frames (-26 to +26 px of running), drawn
 * from a seeded generator; four seeds, the band is the tolerance of the measurement. The flyers of the way go round every 154 frames (a bat over 64 px,
 * a swarm over 32), and a wait ends when the one he watches is at a phase of its round ({@link Flyer#phaseIn}).
 */
class ForestBurrowCaveTest extends Forest2CaveRouteHero {
    // ---- the burrow cave ----

    @Test void theBurrowsLearnedRouteLeavesFromAnyStartInTheFirstSecond() {
        Level level = cave("forest-burrow", CAVE);
        for (int delay = 0; delay < 60; delay += 3) {
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            CaveHero hero = ForestBurrowCaveRoute.out(level, delay, null);
            assertEquals(End.OUT, play(level, hero, 60 * 30), "delay " + delay);
        }
    }

    /** A hero who only holds right is hit on the stairs down by the swarm over the second hop (frame 73 of the first try), long before the floor and its snails. */
    @Test void aHeroWhoOnlyWalksOnIsHitByTheSwarmOverTheStairsDown() {
        Level level = cave("forest-burrow", CAVE);
        assertEquals(End.HIT, play(level, ForestBurrowCaveRoute.walker(level), 120));
    }

    @Test void theBurrowsHopsHaveTheirWindows() {
        Level level = cave("forest-burrow", CAVE);
        int[] after = {0, 3, 6, 12, 15};   // the step of the hop that is over once he is past it
        int[] measured = {0, 20, 23, 8, 24}, tolerance = {0, 2, 2, 2, 2};   // in 3 px steps: the second ledge, the third, the floor jump over the bat, the swarm and the snail, the rock step
        for (int k = 1; k <= 4; k++) {
            int steps = windowSteps(level, ForestBurrowCaveRoute::out, ForestBurrowCaveRoute.AT, k, after[k]);
            assertTrue(Math.abs(steps - measured[k]) <= tolerance[k], "hop " + k + ": " + steps * 3 + " px (measured " + measured[k] * 3 + ")");
        }
    }

    @Sweep
    @Test void aboutFiftyFivePercentOfTheImpreciseTriesLeaveTheBurrow() {
        Level level = cave("forest-burrow", CAVE);
        for (int seed : SEEDS) {
            double pct = share(level, ForestBurrowCaveRoute::out, ForestBurrowCaveRoute.TIMED, seed, 1000);
            assertTrue(pct >= 52 && pct <= 58, "seed " + seed + ": " + pct + " %");
        }
    }

    @Test void thePageIsTakenOverTheFarLedgesAndKeptWhenCarriedOut() {
        Level level = cave("forest-burrow", CAVE);
        assertEquals(0, h.game().artifacts().pagesMask());
        assertEquals(End.OUT, play(level, ForestBurrowCaveRoute.withThePage(level, 0, null), 60 * 40));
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
        for (int f = 0; f < 60 * 40 && h.game().artifacts().pagesMask() == 0; f++) {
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
        assertEquals(End.OUT, play(level, ForestBurrowCaveRoute.out(level, 0, null), 60 * 30));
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
