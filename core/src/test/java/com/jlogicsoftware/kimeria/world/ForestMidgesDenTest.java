package com.jlogicsoftware.kimeria.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import java.util.Random;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@code forest-midges-den}, the wolves' pit of {@code forest-midges} (#995, D304, a hell den: eight wolves under a course of four perches, the page on the second), through the
 * real shipped maps and real Level updates, one frame at a time: the hero falls in from the host room's den pit, as in the game. The share of "imprecise" heroes is a measurement
 * of the map, not a chance: each hero starts 0 to 59 frames late and every timed action is shifted by -12 to +12 frames, from a seeded generator; four seeds of 1000 tries each; the
 * mean must meet the aim of 12 % within D277's band (+-3 points). A missed hop is played on: only OUT counts.
 */
class ForestMidgesDenTest {
    static final String DEN = "forest-midges-den", ROOM = "forest-midges";
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final int[] SEEDS = {77, 4242, 9001, 31337};
    /** D277: an aim is met within 2 points, 3 still accepted. */
    private static final double AIM = 12, AIM_TOLERANCE = 3;
    private static final int TRIES = 1000;
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { Shaders.dispose(); SoftDot.dispose(); h.restoreGlobals(); }

    private Player fresh() { return new Player(h.assets(), h.game(), 0, 0); }

    /** The hero falls into the den from the host room's pit, as in the game, and lands on the landing plateau. */
    private Level den() {
        Level level = h.room("forest-4", ROOM);
        RoomTraces.enterSide(level, h, level.roomLayout.decoyNamed(DEN));
        return level;
    }

    private enum End { OUT, HIT, FELL, STILL_THERE }

    private End play(Level level, CaveHero hero, int maxFrames) {
        for (int f = 0; f < maxFrames; f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
            if (level.player.isGotHit()) return End.HIT;
            if (level.player.hitboxBounds().y > level.ground.bounds().height) return End.FELL;
            if (level.atRoomExit()) return End.OUT;
        }
        return End.STILL_THERE;
    }

    /** Frames from the first frame on the landing plateau to the portal, with no start delay. */
    private int frames(Level level, int delay) {
        level.resetCurrentRoom(fresh());
        level.roomRipple().clear();
        CaveHero hero = ForestMidgesDenRoute.out(level, delay, null);
        for (int f = 1; f < 60 * 40; f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
            if (level.atRoomExit()) return f;
        }
        return -1;
    }

    private double share(Level level, long seed) {
        Random rnd = new Random(seed);
        int out = 0;
        for (int i = 0; i < TRIES; i++) {
            int[] shifts = new int[ForestMidgesDenRoute.TIMED];
            for (int k = 0; k < shifts.length; k++) shifts[k] = rnd.nextInt(25) - 12;
            int delay = rnd.nextInt(60);
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            if (play(level, ForestMidgesDenRoute.out(level, delay, shifts), 60 * 40) == End.OUT) out++;
        }
        return 100.0 * out / TRIES;
    }

    // ---- the way in: the pit of the host room ----

    @Test void thePitDropsHimOntoTheLandingPlateauUnderTheShaft() {
        Level level = den();
        assertTrue(level.inSideRoom());
        assertEquals(DEN, level.sideRoomName());
        Rectangle b = level.player.hitboxBounds();
        assertEquals(240, b.y + b.height, 0.01f, "on the landing plateau");
        assertTrue(b.x + b.width / 2 > 64 && b.x + b.width / 2 < 128, "under the shaft: " + b);
        assertFalse(level.player.isGotHit(), "the fall does not kill");
    }

    /** The hero walks right until the den kills him, as a player who dies on the run does; the game then builds the room again. Returns the frames it took (0: he lived). */
    private int dieOnTheRun(Level level) {
        for (int f = 1; f <= 60 * 60; f++) {
            h.held.clear();
            h.pressed.clear();
            h.held.add(com.badlogic.gdx.Input.Keys.D);
            level.update(STEP);
            if (level.player.isGotHit()) { h.held.clear(); level.resetCurrentRoom(fresh()); return f; }
        }
        h.held.clear();
        return 0;
    }

    @Test void theWayBackOpensAfterExactlyTenRealDeathsInARowAndNotBefore() {
        Level level = den();
        for (int death = 1; death <= 10; death++) {
            assertTrue(dieOnTheRun(level) > 0, "death " + death + ": the den killed him");
            assertEquals(death, level.sideRoomReturn().deaths(), "one death counted for each, none for the fall in or the retry");
            assertEquals(death == 10, level.sideRoomReturn().due(), "due only with the tenth: after " + death);
            assertEquals(death == 10, level.returnPortal().placed(), "the portal is placed only with the tenth: after " + death);
        }
        for (int f = 0; f < 120; f++) level.update(STEP);
        assertTrue(level.returnPortal().growing() || level.returnPortal().grown(), "it opens as play resumes");
    }

    @Test void theDenIsAHellDenWithItsOwnWayBackAfterTenDeaths() {
        Level level = den();
        RoomLayout.Decoy d = h.room("forest-4", ROOM).roomLayout.decoyNamed(DEN);
        assertTrue(d.den());
        assertEquals(10, d.deaths(), "the way back grows after ten deaths in a row, not fifteen");
        int wolves = 0, bats = 0, swarms = 0, stones = 0, roots = 0, coins = 0, pages = 0;
        for (var o : level.objects) {
            if (o instanceof Wolf) wolves++;
            if (o instanceof Bat) bats++;
            if (o instanceof MosquitoSwarm) swarms++;
            if (o instanceof FallingStone) stones++;
            if (o instanceof com.jlogicsoftware.kimeria.entity.objects.ThornTrap) roots++;
            if (o instanceof Collectable c) { if (c.type() == ItemType.COIN) coins++; else pages++; }
        }
        assertEquals(java.util.List.of(8, 16, 16, 19, 1, 0, 1), java.util.List.of(wolves, bats, swarms, stones, roots, coins, pages), "wolves, bats, swarms, stones, thorn roots, coins, pages");
    }

    // ---- the den ----

    @Test void theDensLearnedRouteLeavesFromAnyStart() {
        Level level = den();
        for (int delay = 0; delay < 60; delay++) {
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            assertEquals(End.OUT, play(level, ForestMidgesDenRoute.out(level, delay, null), 60 * 40), "delay " + delay);
        }
    }

    @Test void theLearnedRouteTakesAboutTenSecondsAndNeverOverSeventeen() {
        Level level = den();
        int frames = frames(level, 0);
        assertTrue(frames > 0 && frames <= 17 * 60, "the learned route leaves in at most 17 s: " + frames / 60.0);
    }

    @Test void aHeroWhoWalksOnFallsIntoTheWolvesYardAndDiesThere() {
        Level level = den();
        CaveHero hero = new CaveHero(level, 0, null).walkTo(1250);
        End end = play(level, hero, 60 * 20);
        assertTrue(end == End.HIT || end == End.FELL, "the yard takes him: " + end);
        assertTrue(level.player.hitboxBounds().x - level.ground.bounds().x < 500, "in the first stretch of the yard, at " + level.player.position);
    }

    @Test void aHeroWhoJumpsEverythingOnTheRunIsCaughtInTheDen() {
        Level level = den();
        CaveHero hero = new CaveHero(level, 0, null);
        for (float x = 100; x < 1250; x += 60) hero.jump(x, x + 50);
        hero.walkTo(1262);
        End end = play(level, hero, 60 * 60);
        assertTrue(end == End.HIT || end == End.FELL, "a gap, a wolf, a swarm, a stone or the thorn root takes him: " + end);
    }

    @Sweep
    @Test void aboutOneInEightImpreciseTriesLeaveTheDen() {
        Level level = den();
        double sum = 0;
        for (int seed : SEEDS) {
            double v = share(level, seed);
            System.out.println("SHARE midges den seed " + seed + ": " + v + " %");
            sum += v;
        }
        double mean = sum / SEEDS.length;
        System.out.println("SHARE midges den mean: " + mean + " %");
        assertTrue(Math.abs(mean - AIM) <= AIM_TOLERANCE, "mean " + mean + " % against the aim " + AIM + " %");
    }

    // ---- the page ----

    @Test void page8LiesOnTheSecondPerchTheWayPassesAndIsKeptWhenCarriedOut() {
        Level level = den();
        Collectable page = null;
        for (var o : level.objects) if (o instanceof Collectable c) page = c;
        assertTrue(page != null && !page.isRemoved(), "a page in the den");
        float x = page.getX() - level.ground.bounds().x;
        var places = ForestMidgesDenRoute.places(level);
        assertTrue(x > places.get(2)[0] && x + 16 < places.get(2)[1], "on the second perch (x " + places.get(2)[0] + " to " + places.get(2)[1] + "), not on the landing plateau: " + x);
        assertEquals(0, h.game().artifacts().pagesMask());
        assertEquals(End.OUT, play(level, ForestMidgesDenRoute.out(level, 0, null), 60 * 40));
        assertEquals(1 << 7, h.game().artifacts().pagesMask(), "page 8");
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertEquals(ROOM, level.currentRoomName());
        level.resetCurrentRoom(fresh());
        assertEquals(1 << 7, h.game().artifacts().pagesMask(), "carried out, it is his");
    }

    @Test void aDeathInTheDenLosesThePageAgainAndPutsHimBackOnTheLandingPlateau() {
        Level level = den();
        CaveHero hero = ForestMidgesDenRoute.out(level, 0, null);
        for (int f = 0; f < 60 * 40 && h.game().artifacts().pagesMask() == 0; f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
        }
        assertEquals(1 << 7, h.game().artifacts().pagesMask(), "taken");
        level.playerDied();
        level.resetCurrentRoom(fresh());
        assertEquals(0, h.game().artifacts().pagesMask(), "D26: lost with the room");
        assertEquals(DEN, level.currentRoomName());
        assertFalse(level.denDropDue(), "no second fall");
        Rectangle b = level.player.hitboxBounds();
        assertEquals(240, b.y + b.height, 0.01f, "on the landing plateau at once");
    }

    @Test void thePageIsTheOnlyThingToTake() {
        Level level = den();
        int taken = 0;
        for (var o : level.objects) if (o instanceof Collectable) taken++;
        assertEquals(1, taken, "one treasure: the page, no coin and no other pickup");
    }

    // ---- the way out ----

    @Test void thePortalAtTheFarEndPutsHimOnTheFloorBehindThePit() {
        Level level = den();
        assertEquals(End.OUT, play(level, ForestMidgesDenRoute.out(level, 0, null), 60 * 40));
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertFalse(level.inSideRoom());
        Rectangle pit = level.roomLayout.decoyNamed(DEN).rect();
        Rectangle b = level.player.hitboxBounds();
        assertTrue(b.x >= pit.x + pit.width, "on the far side of the pit: x " + b.x);
        h.held.clear();
        h.pressed.clear();
        for (int i = 0; i < 60; i++) level.update(STEP);
        assertFalse(level.denDropDue(), "he does not fall in again");
        assertFalse(level.player.isGotHit());
    }

    @Test void aHeroWhoStandsAtTheEntranceIsNeitherSeenNorReachedByAWolf() {
        Level level = den();
        for (int i = 0; i < 60 * 20; i++) level.update(STEP);
        assertFalse(level.player.isGotHit(), "the landing plateau is safe to stand on");
        assertEquals(HeroBody.FEET, level.player.hitboxBounds().y + level.player.hitboxBounds().height - level.player.position.y, 0.5f);
    }
}
