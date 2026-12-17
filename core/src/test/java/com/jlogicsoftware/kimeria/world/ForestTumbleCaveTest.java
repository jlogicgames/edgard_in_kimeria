package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.Sweep;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code forest-tumble-cave}, the side room of {@code forest-tumble} (#960, {@code docs/FOREST_CAVES_DRAFTS.md}): the gaps, the bats, the stones and lore page 4, through the real shipped map and real
 * Level updates, one frame at a time.
 */
class ForestTumbleCaveTest extends Forest3CaveRoom {

    private static final String TUMBLE = "forest-tumble-cave";

    @Test void theTumblesLearnedRouteLeavesFromAnyStartInTheFirstSecond() {
        Level level = cave("forest-tumble", TUMBLE);
        for (int delay = 0; delay < 60; delay += 6) {
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            assertEquals(End.OUT, play(level, ForestTumbleCaveRoute.out(level, delay, null), 60 * 40), "delay " + delay);
        }
    }

    @Test void aHeroWhoWalksOnFallsIntoTheFirstGap() {
        Level level = cave("forest-tumble", TUMBLE);
        End end = play(level, ForestTumbleCaveRoute.walker(level), 60 * 20);
        assertTrue(end == End.FELL || end == End.HIT, "the first gap takes him (the kill strip under it): " + end);
        assertTrue(level.player.position.x + HeroBody.CENTRE - level.ground.bounds().x < 300, "in the first gap, at " + level.player.position);
    }

    @Test void aHeroWhoJumpsEverythingOnTheRunNeverLeavesTheTumble() {
        Level level = cave("forest-tumble", TUMBLE);
        CaveHero hero = new CaveHero(level, 0, null);
        for (float x = 100; x < 1250; x += 60) hero.jump(x, x + 50);
        hero.walkTo(1262);
        End end = play(level, hero, 60 * 40);
        assertTrue(end == End.FELL || end == End.HIT, "the logs, the bats or the stones catch him: " + end);
    }

    @Sweep
    @Test void aboutSevenInTenImpreciseTriesLeaveTheTumble() {
        Level level = cave("forest-tumble", TUMBLE);
        assertShareNear(70, level, ForestTumbleCaveRoute::out, ForestTumbleCaveRoute.TIMED, "tumble");
    }

    @Test void thePageOnTheSecondGapsHighLogIsTakenAndKeptWhenCarriedOut() {
        Level level = cave("forest-tumble", TUMBLE);
        assertEquals(0, h.game().artifacts().pagesMask());
        assertEquals(End.OUT, play(level, ForestTumbleCaveRoute.withThePage(level, 0, null), 60 * 40));
        assertEquals(1 << 3, h.game().artifacts().pagesMask(), "page 4");
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertEquals("forest-tumble", level.currentRoomName());
        level.resetCurrentRoom(fresh());
        assertEquals(1 << 3, h.game().artifacts().pagesMask(), "carried out, it is his");
    }

    @Test void aDeathInTheTumbleLosesThePageAgain() {
        Level level = cave("forest-tumble", TUMBLE);
        CaveHero hero = ForestTumbleCaveRoute.withThePage(level, 0, null);
        for (int f = 0; f < 60 * 40 && h.game().artifacts().pagesMask() == 0; f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
        }
        assertEquals(1 << 3, h.game().artifacts().pagesMask(), "taken");
        level.resetCurrentRoom(fresh());
        assertEquals(0, h.game().artifacts().pagesMask(), "D26: lost with the room");
    }

    @Test void theTumblesWayBackAndContinueLeaveTheRoomFinishable() {
        Level level = cave("forest-tumble", TUMBLE);
        assertEquals(End.OUT, play(level, ForestTumbleCaveRoute.out(level, 0, null), 60 * 40));
        level.beginLeaving();
        level.enterNextRoom(fresh());
        standClear(level, "forest-tumble");
        Level again = room("forest-tumble");
        assertTrue(again.startAtDecoy(TUMBLE, fresh()));
        again.roomRipple().clear();
        assertFalse(again.inSideRoom());
        standClear(again, "forest-tumble");
    }
}
