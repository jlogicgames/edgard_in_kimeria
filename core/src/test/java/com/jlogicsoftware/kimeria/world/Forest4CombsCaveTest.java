package com.jlogicsoftware.kimeria.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import java.util.Random;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@code forest-combs-cave} of {@code forest-4} (#960, D261, D277): the empty hard cave, "which way do I look", through the real shipped map
 * and real Level updates, one frame at a time. The share of "imprecise" heroes is a measurement of the map: each hero starts 0 to 59 frames
 * late and every timed action is shifted by -12 to +12 frames, drawn from a seeded generator; four seeds of 1000 tries; the mean must meet
 * the aim (30 %) within D277's band, +-3 points. The four values are printed. No scripted cheat (a beetle bait, a careful bait, a hop over the beetle
 * with a wait where he lands, a run without waiting, a wait on the shelf) may get out more often than 35 %: the comb of lance roots leaves no ground
 * to wait on between the stand and the last root.
 */
class Forest4CombsCaveTest {
    private static final float COMBS_X = RoomEdge.x("forest-4", "forest-combs");
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final String CAVE = "forest-combs-cave";
    private static final int[] SEEDS = {77, 4242, 9001, 31337};
    private static final double AIM = 30, AIM_TOLERANCE = 3;
    private static final int TRIES = 1000;
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { Shaders.dispose(); SoftDot.dispose(); h.restoreGlobals(); }

    private Player fresh() { return new Player(h.assets(), h.game(), 0, 0); }

    private Level room() { return h.room("forest-4", "forest-combs"); }

    private Level cave() {
        Level level = room();
        enter(level);
        assertTrue(level.inSideRoom());
        assertEquals(CAVE, level.sideRoomName());
        return level;
    }

    private void enter(Level level) {
        Rectangle r = level.roomLayout.decoyNamed(CAVE).rect();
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

    /** Frames the learned route takes from the first update to the exit, or -1. */
    private int framesOut(Level level, CaveHero hero, int maxFrames) {
        for (int f = 0; f < maxFrames; f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
            if (level.player.isGotHit()) return -1;
            if (level.atRoomExit()) return f + 1;
        }
        return -1;
    }

    private double share(Level level, long seed, int runs) {
        Random rnd = new Random(seed);
        int out = 0;
        for (int i = 0; i < runs; i++) {
            int[] shifts = new int[Forest4CombsCaveRoute.TIMED];
            for (int k = 0; k < shifts.length; k++) shifts[k] = rnd.nextInt(25) - 12;
            int delay = rnd.nextInt(60);
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            if (play(level, Forest4CombsCaveRoute.out(level, delay, shifts), 60 * 40) == End.OUT) out++;
        }
        return 100.0 * out / runs;
    }

    // ---- the portal is a choice (ROOMS.md, "walking never overlaps"; a jump needs a reason) ----

    private Level combsRoom() {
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
            if (level.player.isGotHit()) return false;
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

    @Test void noRunningJumpFromTheCombsEntranceFloorEntersItsPortal() {
        Level level = combsRoom();
        for (float x = COMBS_X + 10; x <= COMBS_X + 70; x += 2) {
            level.resetCurrentRoom(fresh());
            level.objects.removeIf(Enemy.class::isInstance);
            assertFalse(entersThePortal(level, COMBS_X + 10, 304, x), "a jump from the start floor at " + x);
        }
    }

    @Test void noRunningJumpFromTheStepEntersItsPortal() {
        Level level = combsRoom();
        for (float x = COMBS_X + 70; x <= COMBS_X + 90; x += 2) {
            level.resetCurrentRoom(fresh());
            level.objects.removeIf(Enemy.class::isInstance);
            assertFalse(entersThePortal(level, COMBS_X + 70, 280, x), "a jump from the step at " + x);
        }
    }

    @Test void theCombsPortalIsOnTheTopLedgeAndTakesHimInOnlyThere() {
        Level level = combsRoom();
        Rectangle portal = level.roomLayout.decoyNamed(CAVE).rect();
        level.resetCurrentRoom(fresh());
        level.player.position.set(portal.x + portal.width / 2 - HeroBody.CENTRE, 88 - HeroBody.FEET);   // the control: on the top ledge he is in it
        boolean in = false;
        for (int f = 0; f < 10; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); in |= level.atDecoy(); }
        assertTrue(in, "on the top ledge at " + portal);
    }

    @Test void theCombsPortalCanBeClimbedToOnPurpose() {
        Level level = combsRoom();
        level.resetCurrentRoom(fresh());
        level.objects.removeIf(Enemy.class::isInstance);
        assertTrue(climbsIntoThePortal(level, COMBS_X + 28, 304), "three hops up the stacked ledges from the floor");
    }

    // ---- the cave ----

    @Test void theCaveHoldsThreeSpidersThreeBeetlesThirtyRootsAndNothingToTake() {
        Level level = cave();
        int spiders = 0, beetles = 0, roots = 0;
        for (var e : level.objects) {
            assertFalse(e instanceof Collectable, "no coin, page or fireball: " + e);
            if (e instanceof Spider) spiders++;
            if (e instanceof Beetle) beetles++;
            if (e instanceof LanceRoot) roots++;
        }
        assertEquals(3, spiders);
        assertEquals(3, beetles);
        assertEquals(30, roots);
    }

    @Test void theLearnedRouteLeavesFromAnyStart() {
        Level level = cave();
        for (int delay = 0; delay < 60; delay += 6) {
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            assertEquals(End.OUT, play(level, Forest4CombsCaveRoute.out(level, delay, null), 60 * 40), "delay " + delay);
        }
    }

    @Test void theLearnedRouteTakesAboutSixteenSeconds() {
        Level level = cave();
        int frames = framesOut(level, Forest4CombsCaveRoute.out(level, 0, null), 60 * 40);
        System.out.println("COMBS learned route: " + frames + " frames = " + frames / 60.0 + " s");
        assertTrue(frames > 60 * 12 && frames < 60 * 20, "frames " + frames);
    }

    @Test void aHeroWhoWalksOnIsCaughtByTheFirstRoot() {
        Level level = cave();
        End end = play(level, Forest4CombsCaveRoute.walker(level), 60 * 20);
        assertTrue(end == End.HIT, "the beetle's burst or the first root catches him: " + end);
        assertTrue(level.player.position.x + HeroBody.CENTRE - level.currentRoomBounds().x < 500, "no further than the first root, at " + level.player.position);
    }

    @Test void aHeroWhoJumpsEverythingOnTheRunIsCaught() {
        Level level = cave();
        CaveHero hero = new CaveHero(level, 0, null);
        for (float x = 100; x < 1250; x += 60) hero.jump(x, x + 50);
        hero.walkTo(Forest4CombsCaveRoute.EXIT);
        assertEquals(End.HIT, play(level, hero, 60 * 40), "a root or a beetle catches him");
    }

    @Sweep
    @Test void aboutThreeInTenImpreciseTriesLeaveTheCombsCave() {
        Level level = cave();
        double sum = 0;
        for (int seed : SEEDS) {
            double s = share(level, seed, TRIES);
            System.out.println("COMBS share seed " + seed + ": " + s + " %");
            sum += s;
        }
        double mean = sum / SEEDS.length;
        System.out.println("COMBS share mean: " + mean + " % (aim " + AIM + ")");
        assertTrue(Math.abs(mean - AIM) <= AIM_TOLERANCE, "mean " + mean + " % against the aim " + AIM + " %");
    }

    /** The most a cheat may get out of the comb: the aim plus five points (the learned route itself gets the aim). */
    private static final double CHEAT_LIMIT = 35;

    /**
     * The share of the four seeds ({@code perSeed} tries each, the same imprecision as the learned route's) that get out when they play the
     * stations in {@code at} (all when null) as {@code cheat} and the others as the learned route; {@code landing} steers a HOP_WAIT hero.
     * A RUN hero starts anywhere in the root's whole period, not only in the first second.
     */
    private double cheatShare(Level level, Forest4CombsCaveRoute.Cheat cheat, boolean[] at, float landing, int perSeed) {
        double sum = 0;
        for (int seed : SEEDS) {
            Random rnd = new Random(seed);
            int out = 0;
            for (int i = 0; i < perSeed; i++) {
                int[] shifts = new int[Forest4CombsCaveRoute.TIMED];
                for (int k = 0; k < shifts.length; k++) shifts[k] = rnd.nextInt(25) - 12;
                int delay = rnd.nextInt(cheat == Forest4CombsCaveRoute.Cheat.RUN ? 186 : 60);
                level.resetCurrentRoom(fresh());
                level.roomRipple().clear();
                if (cheat == Forest4CombsCaveRoute.Cheat.PERCH) level.objects.removeIf(e -> e instanceof Spider || e instanceof Beetle);   // the strongest perch: every spider and beetle already dead
                if (play(level, Forest4CombsCaveRoute.cheater(level, delay, shifts, cheat, at, landing), 60 * 80) == End.OUT) out++;
            }
            sum += 100.0 * out / perSeed;
        }
        return sum / SEEDS.length;
    }

    private static boolean[] only(int station) {
        boolean[] at = new boolean[3];
        at[station] = true;
        return at;
    }

    /** One cheat at each station alone and at all three: none gets out more often than the learned route (limit {@link #CHEAT_LIMIT}). */
    private void holdsCheat(Forest4CombsCaveRoute.Cheat cheat, float landing, int perSeed) {
        Level level = cave();
        for (int k = 0; k < 3; k++) {
            double share = cheatShare(level, cheat, only(k), landing, perSeed);
            System.out.println("COMBS " + cheat + "" + " at station " + (k + 1) + " alone: " + share + " %");
            assertTrue(share <= CHEAT_LIMIT, cheat + " at station " + (k + 1) + " lets " + share + " % through");
        }
        double all = cheatShare(level, cheat, null, landing, perSeed);
        System.out.println("COMBS " + cheat + "" + " at all three: " + all + " %");
        assertTrue(all <= CHEAT_LIMIT, cheat + " at all three lets " + all + " % through");
    }

    @Sweep
    @Test void aHeroWhoBaitsABeetleToWaitCloserGetsOutNoMoreOftenThanTheLearnedRoute() {
        holdsCheat(Forest4CombsCaveRoute.Cheat.BAIT, 0, TRIES / 4);
    }

    @Test void aCarefulBaitThatSetsTheSpidersOffFirstGetsOutNoMoreOftenThanTheLearnedRoute() {
        holdsCheat(Forest4CombsCaveRoute.Cheat.CAREFUL_BAIT, 0, TRIES / 10);
    }

    @Sweep
    @Test void aHeroWhoRunsThroughWithoutWaitingGetsOutNoMoreOftenThanTheLearnedRoute() {
        holdsCheat(Forest4CombsCaveRoute.Cheat.RUN, 0, TRIES / 4);
    }

    @Sweep
    @Test void aHeroWhoClimbsTheShelvesToWaitCloserGetsOutNoMoreOftenThanTheLearnedRoute() {
        holdsCheat(Forest4CombsCaveRoute.Cheat.PERCH, 0, TRIES);
    }

    /** Hops the beetle and waits where he lands, for every landing from just past the beetle to past the last root in steps of 20 px, at each station and at all three. */
    @Sweep
    @Test void aHeroWhoHopsTheBeetleAndWaitsWhereHeLandsGetsOutNoMoreOftenThanTheLearnedRoute() {
        Level level = cave();
        double worst = 0;
        for (float land = 14; land <= 154; land += 20) {
            for (int k = 0; k < 4; k++) {
                double share = cheatShare(level, Forest4CombsCaveRoute.Cheat.HOP_WAIT, k < 3 ? only(k) : null, land, TRIES / 10);
                System.out.println("COMBS hop-then-wait, landing " + land + " px past the take-off, " + (k < 3 ? "station " + (k + 1) + " alone" : "all three") + ": " + share + " %");
                worst = Math.max(worst, share);
                assertTrue(share <= CHEAT_LIMIT, "landing " + land + (k < 3 ? " at station " + (k + 1) : " at all three") + " lets " + share + " % through");
            }
        }
        System.out.println("COMBS hop-then-wait worst: " + worst + " %");
    }

    @Test void theWayBackAndContinueLeaveTheRoomFinishable() {
        Level level = cave();
        assertEquals(End.OUT, play(level, Forest4CombsCaveRoute.out(level, 0, null), 60 * 40));
        level.beginLeaving();
        level.enterNextRoom(fresh());
        standClear(level, "forest-combs");
        Level again = room();
        assertTrue(again.startAtDecoy(CAVE, fresh()));
        again.roomRipple().clear();
        assertFalse(again.inSideRoom());
        standClear(again, "forest-combs");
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
