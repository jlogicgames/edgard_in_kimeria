package com.jlogicsoftware.kimeria.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import java.util.Random;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The hell den of {@code forest-logs}, {@code forest-logs-den} (#960; the draft is {@code docs/FOREST_CAVES_DRAFTS.md}), through the real shipped map and real Level
 * updates, one frame at a time. One rolling trunk with its hollows (the safe one is the far one, the near ones hold hedgehogs) and a coin in the middle
 * hollow, where a hedgehog lives. The share of "imprecise" heroes is a measurement of the map, not a chance: each hero starts 0 to 59 frames late and every timed
 * action is shifted by -12 to +12 frames (-26 to +26 px of running), drawn from a seeded generator; four seeds; the mean must meet the aim within D277's band. A hero who
 * falls into a harmless hollow is stuck there for the script, and counts as one who did not leave. The trunk is the one race: the hero looks at it before each jump back
 * and is late by his own beats (never early), so the learned route, which has none, is not slowed.
 */
class Forest4LogsDenTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final String DEN = "forest-logs-den";
    private static final String ROOM = "forest-logs";
    private static final float ROOM_X = RoomEdge.x("forest-4", "forest-logs");
    private static final int[] SEEDS = {77, 4242, 9001, 31337};
    /** The aim of the den, in percent of imprecise tries that leave, and D277's band around it (the aim +-3 points on the mean of four seeds). */
    private static final double AIM = 7, AIM_TOLERANCE = 3;
    private static final int TRIES = 1000;
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { Shaders.dispose(); SoftDot.dispose(); h.restoreGlobals(); }

    private Player fresh() { return new Player(h.assets(), h.game(), 0, 0); }
    private Level room() { return h.room("forest-4", ROOM); }

    private Level cave() {
        Level level = room();
        enter(level);
        assertTrue(level.inSideRoom());
        assertEquals(DEN, level.sideRoomName());
        return level;
    }

    private void enter(Level level) {
        Rectangle r = level.roomLayout.decoyNamed(DEN).rect();
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        level.beginLeaving();
        level.enterNextRoom(fresh());
        level.roomRipple().clear();
    }

    private enum End { OUT, HIT, FELL, STILL_THERE }

    private End play(Level level, CaveHero hero, int maxFrames) {
        for (int f = 0; f < maxFrames; f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
            if (level.player.isGotHit()) return End.HIT;
            if (level.player.hitboxBounds().y > level.currentRoomBounds().height) return End.FELL;
            if (level.atRoomExit()) return End.OUT;
        }
        return End.STILL_THERE;
    }

    /** The frames the hero needs to leave, or -1. */
    private int framesToLeave(Level level, CaveHero hero) {
        for (int f = 1; f <= 60 * 60; f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
            if (level.player.isGotHit()) return -1;
            if (level.atRoomExit()) return f;
        }
        return -1;
    }

    private interface Factory { CaveHero make(Level level, int delay, int[] shifts); }

    private double share(Level level, Factory factory, long seed) {
        Random rnd = new Random(seed);
        int out = 0;
        for (int i = 0; i < TRIES; i++) {
            int[] shifts = new int[Forest4LogsDenRoute.TIMED];
            for (int k = 0; k < shifts.length; k++) shifts[k] = rnd.nextInt(25) - 12;
            int delay = rnd.nextInt(60);
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            CaveHero hero = factory.make(level, delay, shifts);
            for (int f = 0; f < 60 * 60; f++) {
                h.held.clear();
                h.pressed.clear();
                hero.drive(h.held, h.pressed);
                level.update(STEP);
                if (level.player.isGotHit() || level.player.hitboxBounds().y > level.currentRoomBounds().height) break;
                if (level.atRoomExit()) { out++; break; }
                if (hero.stepFrames() > 60 * 15) break;   // stuck in a hollow, waiting for a step that will not come
            }
        }
        return 100.0 * out / TRIES;
    }

    // ---- the portal is a choice (ROOMS.md, "walking never overlaps"; a jump needs a reason) ----

    private Level logsRoom() {
        Level level = room();
        level.objects.removeIf(Enemy.class::isInstance);
        return level;
    }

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

    @Test void noRunningJumpFromTheLogsEntranceBankEntersItsPortal() {
        Level level = logsRoom();
        for (float x = ROOM_X + 28; x <= ROOM_X + 56; x += 2) {
            level.resetCurrentRoom(fresh());
            level.objects.removeIf(Enemy.class::isInstance);
            assertFalse(entersThePortal(level, ROOM_X + 24, 224, x), "a jump from the entrance bank at " + x);
        }
    }

    @Test void theLogsPortalCanBeClimbedToOnPurpose() {
        Level level = logsRoom();
        level.resetCurrentRoom(fresh());
        level.objects.removeIf(Enemy.class::isInstance);
        assertTrue(climbsIntoThePortal(level, ROOM_X + 48, 224), "two hops up the stacked ledges from the entrance bank");
    }

    @Test void theLogsPortalIsOnTheHighLedgeAndTakesHimInOnlyThere() {
        Level level = logsRoom();
        Rectangle portal = level.roomLayout.decoyNamed(DEN).rect();
        level.resetCurrentRoom(fresh());
        level.player.position.set(portal.x + portal.width / 2 - HeroBody.CENTRE, 80 - HeroBody.FEET);   // the control: on the upper ledge he is in it
        boolean in = false;
        for (int f = 0; f < 10; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); in |= level.atDecoy(); }
        assertTrue(in, "on the upper ledge at " + portal);
    }

    // ---- the den ----

    @Test void theDenHoldsOneTrunkTwoHedgehogsOneJawAndOneCoin() {
        Level level = cave();
        assertEquals(1, ForestVergeDenRoute.all(level, RollingTrunk.class).size());
        assertEquals(2, ForestVergeDenRoute.all(level, Hedgehog.class).size());
        assertEquals(1, ForestVergeDenRoute.all(level, LegHold.class).size());
        assertEquals(1, ForestVergeDenRoute.all(level, Collectable.class).size(), "one treasure per cave (D209)");
    }

    @Test void theLearnedRouteLeavesFromAnyStartInTheFirstSecond() {
        Level level = cave();
        for (int delay = 0; delay < 60; delay += 6) {
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            assertEquals(End.OUT, play(level, Forest4LogsDenRoute.out(level, delay, null), 60 * 60), "delay " + delay);
        }
    }

    /** The author's decision of 2026-12-13: the mastered route of a den is replayed again and again, so it stays under 20 s, 17 s at most. */
    @Test void theLearnedRouteTakesSeventeenSecondsAtMost() {
        Level level = cave();
        int frames = framesToLeave(level, Forest4LogsDenRoute.out(level, 0, null));
        System.out.println("LOGS learned route: " + frames + " frames, " + frames / 60.0 + " s");
        assertTrue(frames > 0 && frames <= 17 * 60, "left in " + frames + " frames");
    }

    @Test void aHeroWhoWalksOnFallsIntoTheFirstHollow() {
        Level level = cave();
        End end = play(level, Forest4LogsDenRoute.walker(level), 60 * 20);
        assertNotEquals(End.OUT, end);
        assertTrue(level.player.position.x + HeroBody.CENTRE - level.currentRoomBounds().x < 400, "no further than the first row, at " + level.player.position);
    }

    @Test void aHeroWhoJumpsEverythingOnTheRunNeverLeavesTheDen() {
        Level level = cave();
        CaveHero hero = new CaveHero(level, 0, null);
        for (float x = 100; x < 1250; x += 60) hero.jump(x, x + 50);
        hero.walkTo(1262);
        End end = play(level, hero, 60 * 60);
        assertNotEquals(End.OUT, end, "a trunk or a hedgehog stops him: " + end);
    }

    @Sweep
    @Test void aboutOneInFourteenImpreciseTriesLeaveTheDen() {
        Level level = cave();
        double sum = 0;
        for (int seed : SEEDS) {
            double p = share(level, Forest4LogsDenRoute::out, seed);
            System.out.println("LOGS share seed " + seed + ": " + p + " %");
            sum += p;
        }
        double mean = sum / SEEDS.length;
        System.out.println("LOGS share mean: " + mean + " % against the aim " + AIM + " %");
        assertTrue(Math.abs(mean - AIM) <= AIM_TOLERANCE, "mean " + mean + " % against the aim " + AIM + " %");
    }

    // ---- the coin ----

    private static java.util.List<Collectable> coins(Level level) {
        java.util.List<Collectable> found = new java.util.ArrayList<>();
        for (var o : level.objects) if (o instanceof Collectable c && c.type() == ItemType.COIN) found.add(c);
        return found;
    }

    @Test void theCoinLiesInTheMiddleHollowWithAHedgehog() {
        Level level = cave();
        assertEquals(1, coins(level).size());
        Collectable coin = coins(level).get(0);
        Hedgehog near = null;
        for (Hedgehog hog : ForestVergeDenRoute.all(level, Hedgehog.class))
            if (near == null || Math.abs(hog.position.x - coin.position.x) < Math.abs(near.position.x - coin.position.x)) near = hog;
        assertTrue(Math.abs(near.position.x - coin.position.x) <= 16, "a hedgehog lives in the coin's hollow: " + near.position + " " + coin.position);
    }

    @Test void theLearnedEscapeTakesNoCoin() {
        Level level = cave();
        Collectable coin = coins(level).get(0);
        assertEquals(End.OUT, play(level, Forest4LogsDenRoute.out(level, 0, null), 60 * 60));
        assertFalse(coin.isCollected(), "one has to leave the way to be rid of it, the coin is a detour");
    }

    @Test void theCoinIsTakenAndKeptWhenCarriedOut() {
        Level level = cave();
        Collectable coin = coins(level).get(0);
        assertEquals(End.OUT, play(level, Forest4LogsDenRoute.withTheCoin(level, 0, null), 60 * 60));
        assertTrue(coin.isCollected(), "taken");
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertEquals(ROOM, level.currentRoomName());
        enter(level);
        assertEquals(0, coins(level).size(), "carried out, it is his: the next visit finds no coin");
    }

    @Test void aDeathInTheDenGivesTheCoinBackToItsPlace() {
        Level level = cave();
        Collectable coin = coins(level).get(0);
        CaveHero hero = Forest4LogsDenRoute.withTheCoin(level, 0, null);
        for (int f = 0; f < 60 * 60 && !coin.isCollected(); f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
        }
        assertTrue(coin.isCollected(), "taken");
        level.resetCurrentRoom(fresh());
        assertEquals(1, coins(level).size());
        assertFalse(coins(level).get(0).isCollected(), "D26: lost with the room");
    }

    @Test void theWayBackAndContinueLeaveTheRoomFinishable() {
        Level level = cave();
        assertEquals(End.OUT, play(level, Forest4LogsDenRoute.out(level, 0, null), 60 * 60));
        level.beginLeaving();
        level.enterNextRoom(fresh());
        standClear(level);
        Level again = room();
        assertTrue(again.startAtDecoy(DEN, fresh()));
        again.roomRipple().clear();
        assertFalse(again.inSideRoom());
        standClear(again);
    }

    /** From beside the portal (D205): standing there takes him nowhere. The way back lands him on the room's own ledge, so he is not walked on. */
    private void standClear(Level level) {
        assertEquals(ROOM, level.currentRoomName());
        h.held.clear();
        h.pressed.clear();
        for (int f = 0; f < 60; f++) level.update(STEP);
        assertFalse(level.atDecoy(), "he stands clear of the portal");
        assertFalse(level.player.isGotHit());
    }
}
