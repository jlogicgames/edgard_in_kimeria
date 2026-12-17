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
 * {@code forest-thicket-cave}, the side room of {@code forest-thicket} (#960, {@code docs/FOREST_CAVES_DRAFTS.md}): the brambles, the swarms and the stones, through the real shipped map and real
 * Level updates, one frame at a time.
 */
class ForestThicketCaveTest extends Forest3CaveRoom {

    private static final String THICKET = "forest-thicket-cave";

    @Test void theThicketsLearnedRouteLeavesFromAnyStart() {
        Level level = cave("forest-thicket", THICKET);
        for (int delay = 0; delay < 60; delay += 6) {
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            assertEquals(End.OUT, play(level, ForestThicketCaveRoute.out(level, delay, null), 60 * 60), "delay " + delay);
        }
    }

    @Test void aHeroWhoWalksOnIsCaughtByTheFirstBramble() {
        Level level = cave("forest-thicket", THICKET);
        End end = play(level, ForestThicketCaveRoute.walker(level), 60 * 20);
        assertTrue(end == End.HIT || end == End.STILL_THERE, "the first pillar stops him or the arm catches him: " + end);
        assertTrue(level.player.position.x + HeroBody.CENTRE - level.ground.bounds().x < 200, "no further than the first root, at " + level.player.position);
    }

    @Test void aHeroWhoJumpsEverythingOnTheRunIsCaughtInTheThicket() {
        Level level = cave("forest-thicket", THICKET);
        CaveHero hero = new CaveHero(level, 0, null);
        for (float x = 100; x < 1250; x += 60) hero.jump(x, x + 50);
        hero.walkTo(1262);
        End end = play(level, hero, 60 * 60);
        assertEquals(End.HIT, end, "an arm, a swarm or a stone catches him: " + end);
    }

    @Sweep
    @Test void aboutFourInTenImpreciseTriesLeaveTheThicket() {
        Level level = cave("forest-thicket", THICKET);
        assertShareNear(40, level, ForestThicketCaveRoute::out, ForestThicketCaveRoute.TIMED, "thicket");
    }

    @Test void theThicketHoldsNothingToTake() {
        Level level = cave("forest-thicket", THICKET);
        for (var e : level.objects)
            assertFalse(e instanceof com.jlogicsoftware.kimeria.entity.items.Collectable, "no coin, page or fireball: " + e);
    }

    @Test void theThicketsWayBackAndContinueLeaveTheRoomFinishable() {
        Level level = cave("forest-thicket", THICKET);
        assertEquals(End.OUT, play(level, ForestThicketCaveRoute.out(level, 0, null), 60 * 60));
        level.beginLeaving();
        level.enterNextRoom(fresh());
        standClear(level, "forest-thicket");
        Level again = room("forest-thicket");
        assertTrue(again.startAtDecoy(THICKET, fresh()));
        again.roomRipple().clear();
        assertFalse(again.inSideRoom());
        standClear(again, "forest-thicket");
    }
}
