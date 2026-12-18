package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.Sweep;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code forest-ruts-cave}, the side room of {@code forest-ruts} (#960, {@code docs/FOREST_CAVES_DRAFTS.md}): the bats and the puffballs, through the real shipped map and real
 * Level updates, one frame at a time.
 */
class ForestRutsCaveTest extends Forest3CaveRoom {

    private static final String RUTS = "forest-ruts-cave";

    @Test void theRutsLearnedRouteLeavesFromAnyStartInTheFirstSecond() {
        Level level = cave("forest-ruts", RUTS);
        for (int delay = 0; delay < 60; delay += 6) {
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            assertEquals(End.OUT, play(level, ForestRutsCaveRoute.out(level, delay, null), 60 * 40), "delay " + delay);
        }
    }

    @Test void aHeroWhoWalksOnIsCaughtByTheFirstBat() {
        Level level = cave("forest-ruts", RUTS);
        End end = play(level, ForestRutsCaveRoute.walker(level), 60 * 20);
        assertEquals(End.HIT, end, "the first bat or the first puffball");
        assertTrue(level.player.position.x + HeroBody.CENTRE - level.ground.bounds().x < 320, "caught at " + level.player.position);
    }

    @Test void aHeroWhoJumpsEverythingOnTheRunIsCaughtInTheRuts() {
        Level level = cave("forest-ruts", RUTS);
        CaveHero hero = new CaveHero(level, 0, null);
        for (float x = 100; x < 1250; x += 60) hero.jump(x, x + 50);
        hero.walkTo(1262);
        End end = play(level, hero, 60 * 40);
        assertEquals(End.HIT, end, "a bat or a cloud catches him: " + end);
    }

    @Sweep
    @Test void aboutFourOrFiveInTenImpreciseTriesLeaveTheRuts() {
        Level level = cave("forest-ruts", RUTS);
        assertShareNear(45, level, ForestRutsCaveRoute::out, ForestRutsCaveRoute.TIMED, "ruts");
    }

    @Test void theRutsHoldsNothingToTakeAndItsLedgeIsEmpty() {
        Level level = cave("forest-ruts", RUTS);
        for (var e : level.objects)
            assertFalse(e instanceof com.jlogicsoftware.kimeria.entity.items.Collectable, "no coin, page or fireball: " + e);
    }

    @Test void theRutsWayBackAndContinueLeaveTheRoomFinishable() {
        Level level = cave("forest-ruts", RUTS);
        assertEquals(End.OUT, play(level, ForestRutsCaveRoute.out(level, 0, null), 60 * 40));
        level.beginLeaving();
        level.enterNextRoom(fresh());
        standClear(level, "forest-ruts");
        Level again = room("forest-ruts");
        assertTrue(again.startAtDecoy(RUTS, fresh()));
        again.roomRipple().clear();
        assertFalse(again.inSideRoom());
        standClear(again, "forest-ruts");
    }
}
