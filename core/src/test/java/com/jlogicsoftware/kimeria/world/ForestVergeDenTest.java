package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-verge-den}, a side-room cave (#960, {@code docs/FOREST_CAVES_DRAFTS.md}), through the real shipped map and real Level updates, one
 * frame at a time: the jaws (one coin on the far ledge, about one in eight gets out: 12.6 to
 * 15.4 % of 2000, 1000 run here, band 11 to 17 %), and the way back from it on to the floor of {@code forest-verge}.
 *
 * <p>The share of "imprecise" heroes is a measurement of the map, not a chance: each hero starts 0 to 59 frames late and every
 * timed action (a take-off, a wait that ends on something he sees) is shifted by -12 to +12 frames (-26 to +26 px of running), drawn
 * from a seeded generator; four seeds, the band is the tolerance of the measurement.
 */
class ForestVergeDenTest extends Forest2CaveRouteHero {
    @Test void comingBackOutOfTheDenStandsClearOfTheLevelsEnd() {
        Level level = cave("forest-verge", DEN);
        int before = level.keptPickups().size();
        assertEquals(End.OUT, play(level, ForestVergeDenRoute.withTheCoin(level, 0, null), 60 * 40));
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertEquals("forest-verge", level.currentRoomName());
        assertEquals(before + 1, level.keptPickups().size(), "the coin is kept once he is out");
        level.resetCurrentRoom(fresh());
        assertEquals(before + 1, level.keptPickups().size(), "and a death in the verge keeps it");
        level.startAtDecoy(DEN, fresh());   // Continue: stands where he came out
        level.roomRipple().clear();
        h.held.clear();
        h.pressed.clear();
        for (int f = 0; f < 60; f++) level.update(STEP);
        assertFalse(level.player.isGotHit());
        assertTrue(level.player.canFight(), "the Checkpoint (the level's end) has not caught him: he stands beside it and plays on");
        assertFalse(level.atRoomExit(), "he does not come back into the level's end (the amber portal at the Checkpoint)");
    }

    /** #1010: he came back inside the room's right wall, was pushed up over the view and fell to his death with the first step. */
    private void standsOnTheVergesFloor(Level level, String how) {
        Rectangle room = level.ground.bounds();
        assertEquals("forest-verge", level.currentRoomName(), how);
        for (int f = 0; f <= 60; f++) {
            Rectangle body = level.player.hitboxBounds();
            assertTrue(room.contains(body), how + ": in the room in frame " + f + ", body " + body);
            assertTrue(level.ground.collisionBlocks.stream().noneMatch(b -> !b.isPlatform() && b.isActive() && body.overlaps(new Rectangle(b.getX(), b.getY(), b.getWidth(), b.getHeight()))), how + ": in no solid in frame " + f + ", body " + body);
            assertEquals(304, body.y + body.height, .01f, how + ": feet on the floor in frame " + f);
            assertFalse(level.atDoor() || level.player.isGotHit(), how + ": in no door, unhurt in frame " + f);
            level.update(STEP);
        }
        assertTrue(level.player.canFight(), how + ": the level's end has not caught him");
    }

    /** The cave left by its own exit and by the portal that grows after 15 deaths (#872), each time with a step left or right; then the same from a save made in it. */
    @Test void theWayBackFromTheDenStandsOnTheVergesFloorByTheCheckpoint() {
        for (boolean byReturnPortal : new boolean[]{false, true}) for (int key : new int[]{Input.Keys.A, Input.Keys.D}) {
            String how = (byReturnPortal ? "return portal" : "exit") + ", then " + Input.Keys.toString(key);
            Level level = cave("forest-verge", DEN);
            if (byReturnPortal) {
                for (int i = 0; i < SideRoomReturn.DEATHS; i++) { level.playerDied(); level.resetCurrentRoom(fresh()); }
                for (int f = 0; f < 120; f++) level.update(STEP);
                assertTrue(level.returnPortalLive(), how);
            }
            RoomLayout.Decoy den = level.roomLayout.decoyNamed(DEN);
            Rectangle out = byReturnPortal ? den.back() : level.roomLayout.rooms.get(den.sideRoom()).exit();
            level.player.position.set(out.x + 1 - HeroBody.LEFT, 304 - HeroBody.FEET);   // in the door, beside its wall
            assertTrue(level.atRoomExit(), how);
            level.beginLeaving();
            level.enterNextRoom(fresh());
            level.roomRipple().clear();
            standsOnTheVergesFloor(level, how);
            stepFromTheWayBack(level, key, how);
        }
        for (int key : new int[]{Input.Keys.A, Input.Keys.D}) {
            Level level = h.roomOf("forest-2", 0);
            assertTrue(level.startAtDecoy(DEN, fresh()));
            level.roomRipple().clear();
            standsOnTheVergesFloor(level, "Continue");
            stepFromTheWayBack(level, key, "Continue, then " + Input.Keys.toString(key));
        }
    }

    /** A third of a second of walking: left along the floor, right into the level's end. */
    private void stepFromTheWayBack(Level level, int key, String how) {
        float from = level.player.position.x;
        h.held.add(key);
        for (int f = 0; f < 20; f++) {
            level.update(STEP);
            Rectangle body = level.player.hitboxBounds();
            assertFalse(level.player.isGotHit(), how + ": unhurt");
            assertEquals(304, body.y + body.height, .01f, how + ": still on the floor");
        }
        h.held.clear();
        assertEquals(key == Input.Keys.A, level.player.position.x < from - 8, how + ": x " + level.player.position.x);
        assertEquals(key == Input.Keys.D, level.player.position.x > from + 4, how + ": x " + level.player.position.x);
    }

    // ---- the verge den ----

    @Test void theDensLearnedRouteLeavesFromAnyStartInTheFirstSecond() {
        Level level = cave("forest-verge", DEN);
        for (int delay = 0; delay < 60; delay += 6) {
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            assertEquals(End.OUT, play(level, ForestVergeDenRoute.hero(level, delay, null), 60 * 30), "delay " + delay);
        }
    }

    @Test void aHeroWhoJumpsEverythingOnTheRunNeverLeavesTheDen() {
        Level level = cave("forest-verge", DEN);
        CaveHero hero = new CaveHero(level, 0, null);
        for (float x = 90; x < 930; x += 70) hero.jump(x, x + 60);
        hero.walkTo(930);
        assertEquals(End.HIT, play(level, hero, 60 * 30), "a leg-hold, a swarm or a stone catches him");
    }

    @Test void theDensHopsHaveNarrowWindows() {
        Level level = cave("forest-verge", DEN);
        int[] stepsAfter = {2, 4, 11, 13, 18};
        int[] low = {30, 30, 48, 48, 21};
        int[] high = {42, 42, 60, 60, 33};
        for (int k = 0; k < 5; k++) {
            int px = 3 * windowSteps(level, ForestVergeDenRoute::hero, ForestVergeDenRoute.AT, k, stepsAfter[k]);
            assertTrue(px >= low[k] && px <= high[k], "hop " + k + ": " + px + " px (measured 36, 36, 54, 54, 27)");
        }
    }

    @Sweep
    @Test void aboutOneInEightImpreciseTriesLeaveTheDen() {
        Level level = cave("forest-verge", DEN);
        for (int seed : SEEDS) {
            double pct = share(level, ForestVergeDenRoute::hero, ForestVergeDenRoute.TIMED, seed, 1000);
            assertTrue(pct >= 11 && pct <= 17, "seed " + seed + ": " + pct + " %");
        }
    }

    @Test void theCoinOnTheFarLedgeIsTakenAndKeptWhenCarriedOut() {
        Level level = cave("forest-verge", DEN);
        Collectable coin = null;
        for (var o : level.objects) if (o instanceof Collectable c && c.type() == ItemType.COIN && level.ground.bounds().contains(c.getX(), c.getY())) coin = c;
        assertTrue(coin != null && !coin.isRemoved(), "a coin in the den");
        Collectable theCoin = coin;
        CaveHero hero = ForestVergeDenRoute.withTheCoin(level, 0, null);
        End end = play(level, hero, 60 * 40);
        assertTrue(theCoin.isRemoved(), "taken (" + end + ")");
        assertEquals(End.OUT, end);
    }

    @Test void theDensWayBackAndContinueLeaveTheRoomFinishable() {
        Level level = cave("forest-verge", DEN);
        assertEquals(End.OUT, play(level, ForestVergeDenRoute.hero(level, 0, null), 60 * 30));
        level.beginLeaving();
        level.enterNextRoom(fresh());
        walkOnToTheExit(level, "forest-verge", false);
        Level again = room("forest-verge");
        assertTrue(again.startAtDecoy(DEN, fresh()));
        again.roomRipple().clear();
        assertFalse(again.inSideRoom());
        walkOnToTheExit(again, "forest-verge", false);
    }
}
