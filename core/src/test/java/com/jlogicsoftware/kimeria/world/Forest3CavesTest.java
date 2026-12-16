package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import java.util.Random;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The three soft side-room caves of {@code forest-3} built so far (#960; the two dens are #1000, {@code docs/FOREST_CAVES_DRAFTS.md}), through the real shipped map and real Level
 * updates, one frame at a time. The share of "imprecise" heroes is a measurement of the map, not a chance: each hero starts 0 to 59
 * frames late and every timed action is shifted by -12 to +12 frames (-26 to +26 px of running), drawn from a seeded generator; four
 * seeds; the share must meet the cave's aim within D277's band, the aim +-3 points on the mean of the four seeds (the noise of 1000 tries is about 1.5 points a seed). A missed hop is played on, as a player would: only OUT counts.
 */
class Forest3CavesTest {
    private static final float RUTS_X = RoomEdge.x("forest-3", "forest-ruts");
    private static final float THICKET_X = RoomEdge.x("forest-3", "forest-thicket");
    private static final float TUMBLE_X = RoomEdge.x("forest-3", "forest-tumble");
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final String TUMBLE = "forest-tumble-cave";
    private static final String RUTS = "forest-ruts-cave";
    private static final String THICKET = "forest-thicket-cave";
    private static final int[] SEEDS = {77, 4242, 9001, 31337};
    /** D277: an aim is met within 2 points, 3 still accepted. */
    private static final double AIM_TOLERANCE = 3;
    private static final int TRIES = 1000;

    private void assertShareNear(double aim, Level level, Factory route, int timed, String name) {
        double sum = 0;
        for (int seed : SEEDS) sum += share(level, route, timed, seed, TRIES);
        double mean = sum / SEEDS.length;
        assertTrue(Math.abs(mean - aim) <= AIM_TOLERANCE, name + ": mean " + mean + " % against the aim " + aim + " %");
    }
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { Shaders.dispose(); SoftDot.dispose(); h.restoreGlobals(); }

    private Player fresh() { return new Player(h.assets(), h.game(), 0, 0); }

    private Level room(String room) { return h.room("forest-3", room); }

    private Level cave(String room, String side) {
        Level level = room(room);
        enter(level, side);
        assertTrue(level.inSideRoom());
        assertEquals(side, level.sideRoomName());
        return level;
    }

    private void enter(Level level, String side) {
        Rectangle r = level.roomLayout.decoyNamed(side).rect();
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        level.beginLeaving();
        level.enterNextRoom(fresh());
        level.roomRipple().clear();
    }

    private enum End { OUT, HIT, FELL, MISSED, STILL_THERE }

    private End play(Level level, CaveHero hero, int maxFrames) { return play(level, hero, maxFrames, true); }

    private End play(Level level, CaveHero hero, int maxFrames, boolean stopOnMiss) {
        for (int f = 0; f < maxFrames; f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
            if (stopOnMiss && hero.missed()) return End.MISSED;
            if (level.player.isGotHit()) return End.HIT;
            if (level.player.hitboxBounds().y > level.currentRoomBounds().height) return End.FELL;
            if (level.atRoomExit()) return End.OUT;
        }
        return End.STILL_THERE;
    }

    private interface Factory { CaveHero make(Level level, int delay, int[] shifts); }

    private double share(Level level, Factory factory, int timed, long seed, int runs) {
        Random rnd = new Random(seed);
        int out = 0;
        for (int i = 0; i < runs; i++) {
            int[] shifts = new int[timed];
            for (int k = 0; k < timed; k++) shifts[k] = rnd.nextInt(25) - 12;
            int delay = rnd.nextInt(60);
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            if (play(level, factory.make(level, delay, shifts), 60 * 40, false) == End.OUT) out++;
        }
        return 100.0 * out / runs;
    }

    // ---- the portals are a choice (ROOMS.md, "walking never overlaps"; a jump needs a reason) ----

    /** Runs right from body centre {@code from} on a floor at {@code floorY}, jumps at {@code takeOff} with the key held, and says whether he met the portal. */
    private boolean entersThePortal(Level level, float from, float floorY, float takeOff) {
        level.player.position.set(from - HeroBody.CENTRE, floorY - HeroBody.FEET);
        level.player.velocity.set(0, 0);
        boolean jumped = false;
        for (int f = 0; f < 150; f++) {
            h.held.clear();
            h.pressed.clear();
            float c = level.player.position.x + HeroBody.CENTRE;
            h.held.add(Input.Keys.D);
            if (!jumped && c >= takeOff) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); jumped = true; }
            else if (jumped && f < 140) h.held.add(Input.Keys.J);
            level.update(STEP);
            if (level.atDecoy()) return true;
            if (level.player.isGotHit()) {
                assertTrue(jumped, "he died before the take-off at " + takeOff);
                return false;
            }
        }
        return false;
    }

    /** Hops straight up in place, again each time he lands, until the portal takes him or the frames run out: the way in is a climb he chooses. */
    private boolean climbsIntoThePortal(Level level, float centreX, float floorY) {
        level.player.position.set(centreX - HeroBody.CENTRE, floorY - HeroBody.FEET);
        level.player.velocity.set(0, 0);
        for (int f = 0; f < 600; f++) {
            h.held.clear();
            h.pressed.clear();
            if (level.player.isOnGround()) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }
            level.update(STEP);
            if (level.atDecoy()) return true;
            if (level.player.isGotHit()) return false;
        }
        return false;
    }

    private Level tumbleRoom() {
        Level level = room("forest-tumble");
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
        return level;
    }

    @Test void noRunningJumpFromTheTumblesRespawnEntersItsPortal() {
        Level level = tumbleRoom();
        for (float x = TUMBLE_X + 36; x <= TUMBLE_X + 92; x += 2) {
            level.resetCurrentRoom(fresh());
            level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
            assertFalse(entersThePortal(level, TUMBLE_X + 32, 224, x), "a jump from the respawn ledge at " + x);
        }
    }

    @Test void noJumpOverTheTumblesHollowEntersItsPortal() {
        Level level = tumbleRoom();
        for (float x = TUMBLE_X + 82; x <= TUMBLE_X + 172; x += 2) {
            level.resetCurrentRoom(fresh());
            level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
            assertFalse(entersThePortal(level, TUMBLE_X + 88, 304, x), "a jump from the floor at " + x);
        }
    }

    @Test void theTumblesPortalCanBeClimbedToOnPurpose() {
        Level level = tumbleRoom();
        level.resetCurrentRoom(fresh());
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
        assertTrue(climbsIntoThePortal(level, TUMBLE_X + 42, 224), "two hops up the stacked ledges from the entrance ledge");
    }

    @Test void theTumblesPortalIsOnTheHighLedgeAndTakesHimInOnlyThere() {
        Level level = tumbleRoom();
        Rectangle portal = level.roomLayout.decoyNamed(TUMBLE).rect();
        level.resetCurrentRoom(fresh());
        level.player.position.set(portal.x + portal.width / 2 - HeroBody.CENTRE, 80 - HeroBody.FEET);   // the control: on the upper ledge he is in it
        boolean in = false;
        for (int f = 0; f < 10; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); in |= level.atDecoy(); }
        assertTrue(in, "on the upper ledge at " + portal);
    }

    // ---- the tumble cave ----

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
        assertTrue(level.player.position.x + HeroBody.CENTRE - level.currentRoomBounds().x < 300, "in the first gap, at " + level.player.position);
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

    // ---- the ruts cave ----

    private Level rutsRoom() {
        Level level = room("forest-ruts");
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
        return level;
    }

    @Test void noRunningJumpFromTheRutsRespawnLedgeEntersItsPortal() {
        Level level = rutsRoom();
        for (float x = RUTS_X + 34; x <= RUTS_X + 64; x += 2) {
            level.resetCurrentRoom(fresh());
            level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
            assertFalse(entersThePortal(level, RUTS_X + 32, 224, x), "a jump from the respawn bank at " + x);
        }
    }

    @Test void noJumpFromTheRutsFloorEntersItsPortal() {
        Level level = rutsRoom();
        for (float x = RUTS_X + 72; x <= RUTS_X + 168; x += 2) {
            level.resetCurrentRoom(fresh());
            level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
            assertFalse(entersThePortal(level, RUTS_X + 72, 304, x), "a jump from the floor at " + x);
        }
    }

    @Test void theRutsPortalIsOnTheHighLedgeAndTakesHimInOnlyThere() {
        Level level = rutsRoom();
        Rectangle portal = level.roomLayout.decoyNamed(RUTS).rect();
        level.resetCurrentRoom(fresh());
        level.player.position.set(portal.x + portal.width / 2 - HeroBody.CENTRE, 80 - HeroBody.FEET);   // the control: on the upper ledge he is in it
        boolean in = false;
        for (int f = 0; f < 10; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); in |= level.atDecoy(); }
        assertTrue(in, "on the upper ledge at " + portal);
    }

    @Test void theRutsPortalCanBeClimbedToOnPurpose() {
        Level level = rutsRoom();
        level.resetCurrentRoom(fresh());
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
        assertTrue(climbsIntoThePortal(level, RUTS_X + 38, 224), "three hops up the stacked ledges from the entrance bank");
    }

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
        assertTrue(level.player.position.x + HeroBody.CENTRE - level.currentRoomBounds().x < 320, "caught at " + level.player.position);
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
    @Test void aboutSixInTenImpreciseTriesLeaveTheRuts() {
        Level level = cave("forest-ruts", RUTS);
        assertShareNear(65, level, ForestRutsCaveRoute::out, ForestRutsCaveRoute.TIMED, "ruts");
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

    // ---- the thicket cave ----

    private Level thicketRoom() {
        Level level = room("forest-thicket");
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
        return level;
    }

    @Test void noRunningJumpFromTheThicketsFloorEntersItsPortal() {
        Level level = thicketRoom();
        for (float x = THICKET_X + 24; x <= THICKET_X + 148; x += 2) {
            level.resetCurrentRoom(fresh());
            level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
            assertFalse(entersThePortal(level, THICKET_X + 24, 304, x), "a jump from the start floor at " + x);
        }
    }

    @Test void theThicketsPortalIsOnTheTopLedgeAndTakesHimInOnlyThere() {
        Level level = thicketRoom();
        Rectangle portal = level.roomLayout.decoyNamed(THICKET).rect();
        level.resetCurrentRoom(fresh());
        level.player.position.set(portal.x + portal.width / 2 - HeroBody.CENTRE, 88 - HeroBody.FEET);   // the control: on the top ledge he is in it
        boolean in = false;
        for (int f = 0; f < 10; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); in |= level.atDecoy(); }
        assertTrue(in, "on the top ledge at " + portal);
    }

    @Test void theThicketsPortalCanBeClimbedToOnPurpose() {
        Level level = thicketRoom();
        level.resetCurrentRoom(fresh());
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
        assertTrue(climbsIntoThePortal(level, THICKET_X + 33, 304), "three hops up the stacked ledges from the floor");
    }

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
        assertTrue(level.player.position.x + HeroBody.CENTRE - level.currentRoomBounds().x < 200, "no further than the first root, at " + level.player.position);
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

    /** From beside the portal (D205): standing there takes him nowhere. The way back lands him on the room's own ledge, so he is not walked on. */
    private void standClear(Level level, String room) {
        assertEquals(room, level.currentRoomName());
        h.held.clear();
        h.pressed.clear();
        for (int f = 0; f < 60; f++) level.update(STEP);
        assertFalse(level.atDecoy(), "he stands clear of the portal");
        assertFalse(level.player.isGotHit());
    }
}
