package com.jlogicsoftware.kimeria.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;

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
 * {@code forest-roots-cave}, in step (#960): five lance roots in two waves with three pits (one before the first wave, two between the waves), plain falling stones between the roots and page 5 on a high ledge, through the real
 * shipped map and real Level updates, one frame at a time. The share of "imprecise" heroes is a measurement of the map, not a chance: each hero starts 0 to 59
 * frames late and every timed action is shifted by -12 to +12 frames, drawn from a seeded generator; four seeds; the mean must meet the cave's aim
 * within D277's band (the aim +-3 points). Every window the route must hit is at least {@link #MIN_WINDOW} frames (the author's decision of 2026-12-13): the waits are
 * windows of lateness (the next root fires 29 frames or more after the hero has passed it) and only the three pit jumps are two-sided, so the share comes from them.
 */
class Forest4RootsCaveTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final String ROOTS = "forest-roots-cave";
    /** The room forest-roots starts at this x of the map. */
    private static final float ROOM_X = RoomEdge.x("forest-4", "forest-roots");
    private static final int[] SEEDS = {77, 4242, 9001, 31337};
    private static final double AIM = 35, AIM_TOLERANCE = 3;
    private static final int TRIES = 1000;
    /** The narrowest window, frames, that any wait or jump of the learned route may leave (a person's reaction is about 15 frames, 250 ms). */
    private static final int MIN_WINDOW = 16;
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { Shaders.dispose(); SoftDot.dispose(); h.restoreGlobals(); }

    private Player fresh() { return new Player(h.assets(), h.game(), 0, 0); }

    private Level room() { return h.room("forest-4", "forest-roots"); }

    private Level cave() {
        Level level = room();
        Rectangle r = level.roomLayout.decoyNamed(ROOTS).rect();
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        level.beginLeaving();
        level.enterNextRoom(fresh());
        level.roomRipple().clear();
        assertTrue(level.inSideRoom());
        assertEquals(ROOTS, level.sideRoomName());
        return level;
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
            if (play(level, factory.make(level, delay, shifts), 60 * 60, false) == End.OUT) out++;
        }
        return 100.0 * out / runs;
    }

    // ---- the portal is a choice (ROOMS.md, "walking never overlaps"; a jump needs a reason) ----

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

    private Level portalRoom() {
        Level level = room();
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
        return level;
    }

    @Test void noRunningJumpFromTheRootsFloorEntersItsPortal() {
        Level level = portalRoom();
        for (float x = ROOM_X + 26; x <= ROOM_X + 200; x += 2) {
            level.resetCurrentRoom(fresh());
            level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
            assertFalse(entersThePortal(level, ROOM_X + 24, 304, x), "a jump from the start floor at " + x);
        }
    }

    @Test void theRootsPortalIsOnTheTopLedgeAndTakesHimInOnlyThere() {
        Level level = portalRoom();
        Rectangle portal = level.roomLayout.decoyNamed(ROOTS).rect();
        level.resetCurrentRoom(fresh());
        level.player.position.set(portal.x + portal.width / 2 - HeroBody.CENTRE, 88 - HeroBody.FEET);   // the control: on the top ledge he is in it
        boolean in = false;
        for (int f = 0; f < 10; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); in |= level.atDecoy(); }
        assertTrue(in, "on the top ledge at " + portal);
    }

    @Test void theRootsPortalCanBeClimbedToOnPurpose() {
        Level level = portalRoom();
        level.resetCurrentRoom(fresh());
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
        assertTrue(climbsIntoThePortal(level, ROOM_X + 30, 304), "three hops up the stacked ledges from the floor");
    }

    // ---- the cave ----

    @Test void theLearnedRouteLeavesFromAnyStart() {
        Level level = cave();
        for (int delay = 0; delay < 60; delay += 6) {
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            assertEquals(End.OUT, play(level, Forest4RootsCaveRoute.out(level, delay, null), 60 * 60), "delay " + delay);
        }
    }

    @Test void theLearnedRouteTakesUnderTwentySeconds() {
        Level level = cave();
        CaveHero hero = Forest4RootsCaveRoute.out(level, 0, null);
        int frames = 0;
        while (frames < 60 * 60 && !level.atRoomExit()) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
            frames++;
        }
        System.out.println("roots cave learned route: " + frames + " frames, " + frames / 60f + " s");
        assertTrue(frames > 60 * 8 && frames < 60 * 20, "the route takes " + frames + " frames");
    }

    @Test void aHeroWhoWalksOnIsCaughtByTheFirstWave() {
        Level level = cave();
        End end = play(level, Forest4RootsCaveRoute.walker(level), 60 * 20);
        assertEquals(End.HIT, end, "a root or a stone catches him in the first wave");
        assertTrue(level.player.position.x + HeroBody.CENTRE - level.currentRoomBounds().x < 450, "caught at " + level.player.position);
    }

    @Test void aHeroWhoJumpsEverythingOnTheRunIsCaught() {
        Level level = cave();
        CaveHero hero = new CaveHero(level, 0, null).jump(Forest4RootsCaveRoute.PIT_A_AT, Forest4RootsCaveRoute.PIT_A_TARGET);
        for (float x = 270; x < 450; x += 60) hero.jump(x, x + 50);
        hero.walkTo(1262);
        End end = play(level, hero, 60 * 60);
        assertEquals(End.HIT, end, "a root or a stone catches him: " + end);
    }

    /**
     * The width, in frames, of the window of timed action {@code k} of the learned route, the others exact: a wait is a window of lateness (he cannot go
     * before he sees the root sink), so it counts the late frames he survives; a jump is two-sided, so it counts the early frames, the late ones and the exact one.
     */
    private int window(Level level, Factory factory, int timed, int k, boolean jump) {
        int late = 0, early = 0;
        for (int s = 0; s < 80; s++, late++) if (!outWithShift(level, factory, timed, k, s)) break;
        if (jump) for (int s = -1; s > -80; s--, early++) if (!outWithShift(level, factory, timed, k, s)) break;
        lastSplit = early + " early, " + late + " late";
        return late + early;
    }

    private String lastSplit = "";

    private boolean outWithShift(Level level, Factory factory, int timed, int k, int shift) {
        int[] shifts = new int[timed];
        shifts[k] = shift;
        level.resetCurrentRoom(fresh());
        level.roomRipple().clear();
        return play(level, factory.make(level, 0, shifts), 60 * 60, false) == End.OUT;
    }

    private String windows(Level level, Factory factory, int timed, boolean[] jumps) {
        StringBuilder all = new StringBuilder();
        for (int k = 0; k < timed; k++) {
            int w = window(level, factory, timed, k, jumps[k]);
            all.append(jumps[k] ? " jump " : " wait ").append(w).append(" (").append(lastSplit).append(")");
            assertTrue(w >= MIN_WINDOW, "timed action " + k + " leaves a window of " + w + " frames, under " + MIN_WINDOW);
        }
        return all.toString();
    }

    @Test void everyWindowTheLearnedRouteMustHitIsAtLeastSixteenFrames() {
        System.out.println("roots cave windows (frames):" + windows(cave(), Forest4RootsCaveRoute::out, Forest4RootsCaveRoute.TIMED, Forest4RootsCaveRoute.JUMP));
    }

    @Test void theRouteThatTakesThePageKeepsEveryWindowAtLeastSixteenFramesToo() {
        System.out.println("roots cave page route windows (frames):" + windows(cave(), Forest4RootsCaveRoute::withThePage, Forest4RootsCaveRoute.PAGE_TIMED, Forest4RootsCaveRoute.PAGE_JUMP));
    }

    @Sweep
    @Test void aboutThreeInTenImpreciseTriesLeaveTheCave() {
        Level level = cave();
        double sum = 0;
        for (int seed : SEEDS) {
            double s = share(level, Forest4RootsCaveRoute::out, Forest4RootsCaveRoute.TIMED, seed, TRIES);
            System.out.println("roots cave seed " + seed + ": " + s + " % of " + TRIES + " imprecise tries get out");
            sum += s;
        }
        double mean = sum / SEEDS.length;
        System.out.println("roots cave mean " + mean + " % (aim " + AIM + " %)");
        assertTrue(Math.abs(mean - AIM) <= AIM_TOLERANCE, "mean " + mean + " % against the aim " + AIM + " %");
    }

    @Test void thePageOnTheHighLedgeIsTakenAndKeptWhenCarriedOut() {
        Level level = cave();
        assertEquals(0, h.game().artifacts().pagesMask());
        assertEquals(End.OUT, play(level, Forest4RootsCaveRoute.withThePage(level, 0, null), 60 * 60));
        assertEquals(1 << 4, h.game().artifacts().pagesMask(), "page 5");
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertEquals("forest-roots", level.currentRoomName());
        level.resetCurrentRoom(fresh());
        assertEquals(1 << 4, h.game().artifacts().pagesMask(), "carried out, it is his");
    }

    @Test void aDeathInTheCaveLosesThePageAgain() {
        Level level = cave();
        CaveHero hero = Forest4RootsCaveRoute.withThePage(level, 0, null);
        for (int f = 0; f < 60 * 60 && h.game().artifacts().pagesMask() == 0; f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
        }
        assertEquals(1 << 4, h.game().artifacts().pagesMask(), "taken");
        level.resetCurrentRoom(fresh());
        assertEquals(0, h.game().artifacts().pagesMask(), "D26: lost with the room");
    }

    @Test void thePageIsTheOnlyThingToTake() {
        Level level = cave();
        int taken = 0;
        for (var e : level.objects)
            if (e instanceof com.jlogicsoftware.kimeria.entity.items.Collectable) taken++;
        assertEquals(1, taken, "one treasure: the page, no coin and no other pickup");
    }

    @Test void theWayBackAndContinueLeaveTheRoomFinishable() {
        Level level = cave();
        assertEquals(End.OUT, play(level, Forest4RootsCaveRoute.out(level, 0, null), 60 * 60));
        level.beginLeaving();
        level.enterNextRoom(fresh());
        standClear(level, "forest-roots");
        Level again = room();
        assertTrue(again.startAtDecoy(ROOTS, fresh()));
        again.roomRipple().clear();
        assertFalse(again.inSideRoom());
        standClear(again, "forest-roots");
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
