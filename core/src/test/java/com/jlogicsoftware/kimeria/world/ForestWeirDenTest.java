package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-weir-den}, a side-room cave (#960, #1008, {@code docs/FOREST_CAVES_DRAFTS.md}), through the real shipped map and real Level updates, one
 * frame at a time: the narrows, the first hell den of the game and the mildest (one coin on a ledge, about one in five imprecise tries gets out:
 * 18.9 to 21.6 % of 2000, 1000 run here, band 16 to 25 %), and the way back from it on to the top ledge over the entrance of {@code forest-weir}.
 *
 * <p>The share of "imprecise" heroes is a measurement of the map, not a chance: each hero starts 0 to 59 frames late and every
 * timed action (a take-off, a wait that ends on something he sees) is shifted by -12 to +12 frames (-26 to +26 px of running), drawn
 * from a seeded generator; four seeds, the band is the tolerance of the measurement.
 */
class ForestWeirDenTest extends Forest2CaveRouteHero {
    static final String WEIR_DEN = "forest-weir-den";

    private Level den() { return cave("forest-weir", WEIR_DEN); }

    @Test void comingBackOutOfTheDenKeepsTheCoinAndStandsOnTheWeirsTopLedge() {
        Level level = den();
        int before = level.keptPickups().size();
        assertEquals(End.OUT, play(level, ForestWeirDenRoute.withTheCoin(level, 0, null), 60 * 40));
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertEquals("forest-weir", level.currentRoomName());
        assertEquals(before + 1, level.keptPickups().size(), "the coin is kept once he is out");
        level.resetCurrentRoom(fresh());
        assertEquals(before + 1, level.keptPickups().size(), "and a death in the weir keeps it");
        level.startAtDecoy(WEIR_DEN, fresh());   // Continue: stands where he came out
        level.roomRipple().clear();
        standsOnTheTopLedge(level, "Continue");
    }

    /** He comes out on the top of the three stacked ledges, unhurt, in no door, and the weir's first swarm is a long drop below him. */
    private void standsOnTheTopLedge(Level level, String how) {
        h.held.clear();
        h.pressed.clear();
        assertEquals("forest-weir", level.currentRoomName(), how);
        for (int f = 0; f <= 60; f++) {
            Rectangle body = level.player.hitboxBounds();
            assertTrue(level.ground.bounds().contains(body), how + ": in the room in frame " + f + ", body " + body);
            assertEquals(88, body.y + body.height, .01f, how + ": feet on the top ledge in frame " + f);
            assertFalse(level.atDecoy() || level.atRoomExit() || level.player.isGotHit(), how + ": in no door, unhurt in frame " + f);
            level.update(STEP);
        }
        assertTrue(level.player.canFight(), how);
    }

    /** The cave left by its own exit and by the portal that grows after 15 deaths in a row (#872). */
    @Test void theWayBackFromTheDenStandsOnTheWeirsTopLedge() {
        for (boolean byReturnPortal : new boolean[]{false, true}) {
            String how = byReturnPortal ? "return portal" : "exit";
            Level level = den();
            if (byReturnPortal) {
                for (int i = 0; i < SideRoomReturn.DEATHS; i++) { level.playerDied(); level.resetCurrentRoom(fresh()); }
                for (int f = 0; f < 120; f++) level.update(STEP);
                assertTrue(level.returnPortalLive(), how);
            }
            RoomLayout.Decoy decoy = level.roomLayout.decoyNamed(WEIR_DEN);
            Rectangle out = byReturnPortal ? decoy.back() : level.roomLayout.rooms.get(decoy.sideRoom()).exit();
            level.player.position.set(out.x + 1 - HeroBody.LEFT, 304 - HeroBody.FEET);
            assertTrue(level.atRoomExit(), how);
            level.beginLeaving();
            level.enterNextRoom(fresh());
            level.roomRipple().clear();
            standsOnTheTopLedge(level, how);
        }
        Level level = h.roomOf("forest-2", 0);
        assertTrue(level.startAtDecoy(WEIR_DEN, fresh()));
        level.roomRipple().clear();
        standsOnTheTopLedge(level, "Continue from a save");
    }

    // ---- the weir den ----

    @Test void theDensLearnedRouteLeavesFromAnyStartInTheFirstSecond() {
        Level level = den();
        for (int delay = 0; delay < 60; delay += 6) {
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            assertEquals(End.OUT, play(level, ForestWeirDenRoute.hero(level, delay, null), 60 * 30), "delay " + delay);
        }
    }

    @Test void aHeroWhoJumpsEverythingOnTheRunNeverLeavesTheDen() {
        Level level = den();
        CaveHero hero = new CaveHero(level, 0, null);
        for (float x = 90; x < 930; x += 70) hero.jump(x, x + 60);
        hero.walkTo(930);
        assertEquals(End.HIT, play(level, hero, 60 * 30), "a leg-hold, a swarm, a root or a stone catches him");
    }

    @Test void theDensHopsHaveNarrowWindows() {
        Level level = den();
        int[] stepsAfter = {2, 4, 8, 17};
        int[] low = {30, 30, 72, 27};
        int[] high = {42, 42, 93, 39};
        for (int k = 0; k < 4; k++) {
            int px = 3 * windowSteps(level, ForestWeirDenRoute::hero, ForestWeirDenRoute.AT, k, stepsAfter[k]);
            assertTrue(px >= low[k] && px <= high[k], "hop " + k + ": " + px + " px (measured 36, 36, 84, 33; the hop over the low swarm is searched over 90 px)");
        }
    }

    @Sweep
    @Test void aboutOneInFiveImpreciseTriesLeaveTheDen() {
        Level level = den();
        for (int seed : SEEDS) {
            double pct = share(level, ForestWeirDenRoute::hero, ForestWeirDenRoute.TIMED, seed, 1000);
            assertTrue(pct >= 16 && pct <= 24, "seed " + seed + ": " + pct + " %");
        }
    }

    @Test void theCoinOnTheFarLedgeIsTakenAndKeptWhenCarriedOut() {
        Level level = den();
        Collectable coin = null;
        for (var o : level.objects) if (o instanceof Collectable c && c.type() == ItemType.COIN && level.ground.bounds().contains(c.getX(), c.getY())) coin = c;
        assertTrue(coin != null && !coin.isRemoved(), "a coin in the den");
        Collectable theCoin = coin;
        End end = play(level, ForestWeirDenRoute.withTheCoin(level, 0, null), 60 * 40);
        assertTrue(theCoin.isRemoved(), "taken (" + end + ")");
        assertEquals(End.OUT, end);
    }

    @Test void theNarrowsPunishAHeroWhoStandsInTheLowSwarmsLineOrRunsOnUnderTheStone() {
        Level level = den();
        for (int delay = 0; delay < 60; delay += 10) {
            for (ForestWeirDenRoute.Wrong wrong : new ForestWeirDenRoute.Wrong[]{ForestWeirDenRoute.Wrong.STANDS_IN_THE_LINE, ForestWeirDenRoute.Wrong.RUNS_ON_UNDER_THE_STONE}) {
                level.resetCurrentRoom(fresh());
                level.roomRipple().clear();
                assertEquals(End.HIT, play(level, ForestWeirDenRoute.wrong(level, delay, wrong), 60 * 30), wrong + ", delay " + delay);
                assertTrue(level.player.position.x - level.ground.bounds().x < 650, wrong + ": he dies in the narrows, before the roots (x " + level.player.position.x + ")");
            }
        }
    }

    @Test void theRootPairKillsMostOfTheHeroesWhoDoNotWaitForItsCalm() {
        Level level = den();
        int out = 0, runs = 0;
        for (int delay = 0; delay < 168; delay += 4) {
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            runs++;
            if (play(level, ForestWeirDenRoute.wrong(level, delay, ForestWeirDenRoute.Wrong.SKIPS_THE_ROOT_WAIT), 60 * 30) == End.OUT) out++;
        }
        assertTrue(out < runs / 5, "of " + runs + " starts " + out + " cross the pair with no wait: it is a calm of its own");
    }

    @Test void theDensWayBackAndContinueLeaveTheRoomFinishable() {
        Level level = den();
        assertEquals(End.OUT, play(level, ForestWeirDenRoute.hero(level, 0, null), 60 * 30));
        level.beginLeaving();
        level.enterNextRoom(fresh());
        walkOnToTheExit(level, "forest-weir", false);
        Level again = room("forest-weir");
        assertTrue(again.startAtDecoy(WEIR_DEN, fresh()));
        again.roomRipple().clear();
        assertFalse(again.inSideRoom());
        walkOnToTheExit(again, "forest-weir", false);
    }
}
