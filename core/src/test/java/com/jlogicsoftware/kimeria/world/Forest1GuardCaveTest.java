package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.RangedStock;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.items.FireballRefill;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.GuardStretch;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The first cave (#960, D260): {@code forest-1-guard-cave}, behind the decoy portal over the roof of {@code forest-1-guard}. It is a simple cave:
 * about two in three imprecise tries get out (three in four until #1103 filled it). The figures on its room card come from here.
 * <p>The round of every flyer on the way takes exactly half the platform's, so every ride is alike and a late start costs only time. What an
 * imprecise hero fails on is the first jump, the swarm by the guard and the third bat; the boarding and the leap forgive the whole 0.2 s. That is milder than the dens, so this share is not to be
 * compared with theirs as like for like. The sword is a second accepted answer to the bats ({@link #theSwordIsAnAcceptedAnswerToTheBatsAndTheLeapStaysForTheSwarm}).
 * <p>The sweep is the den's ({@code ForkDenEscapeTest}): {@link ForestGuardCaveRoute}, started up to {@link #DELAYS} frames late, the start of
 * every action he cannot time moved by a whole number of frames in {@code -JITTER..JITTER} (0.2 s), all drawn from {@link #SEED}. A run succeeds
 * at the portal back and fails at the first hit or fall. The share is a measurement of this map, not a chance in the game.
 * <p>World Y grows downward; the floor top is y 304 and x below are map x.
 */
class Forest1GuardCaveTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final String SIDE = "forest-1-guard-cave";
    private static final int SAMPLE = 6000, OTHER_SAMPLE = 2000, DELAYS = 60, JITTER = 12;
    private static final long SEED = 77;
    /** "About 65 %" (D300; 75 % until the cave was filled, #1103), the same 5 points either way as before. */
    private static final double BAND_LOW = 0.60, BAND_HIGH = 0.70;
    /** The learned route from the entrance to the portal back, mostly the platform's own pace. */
    private static final float ROUTE_S = 6.88f;
    /** Frames a hero may stand at the entrance and still make the platform's first ride; a frame more and he waits for it to come back. */
    private static final int FIRST_RIDE_DELAY = 82;
    /** The longest he can stand in front of the swarm at the lip until he is on the platform, s. */
    private static final float LONGEST_WAIT_S = 8.38f;
    /** The frames the first jump may be early or late and still come through. */
    private static final int FIRST_JUMP_EARLY = 8, FIRST_JUMP_LATE = 10;
    /** Frames of the platform's round, out and back. */
    private static final int PLATFORM_ROUND = 464;
    /** The ways out of a rider who swings at the bats and leaps over the swarm, by how often he swings (frames: starting frames that work). */
    private static final String SWORD_RIDER = "12: 1/12, 15: 5/15, 20: 15/20, 25: 6/25, 30: 29/30, 40: 11/40, 50: 15/50, 60: 35/60";
    private static final String FIRST_TAKE_OFFS = "280 284 288 292", SECOND_TAKE_OFFS = "288 292 296 300 304 308 312 316 320 324 328 332 336 340 344";
    /** The roof top of the guard room (map y): the way back from the cave stands him on it. */
    private static final float ROOF_TOP = 192;

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private RangedStock stock;
    /** Frames of the last {@link #play}, and the frames at which that hero reached the lip and stood on the platform. */
    private int frames, atLip, boarded;

    @BeforeEach void setUp() { harness.setUp(); }
    @AfterEach void tearDown() { Shaders.dispose(); SoftDot.dispose(); harness.restoreGlobals(); }

    private Player fresh() { return new Player(harness.assets(), harness.game(), 0, 0); }

    /** The guard room with {@code charges} fireballs held. */
    private Level guardRoom(int charges) {
        stock = new RangedStock();
        stock.restore(charges);
        Level level = new Level(harness.assets(), harness.game(), fresh(), "forest-1", Rectangle::new, stock);
        while (!"forest-1-guard".equals(level.currentRoomName())) level.enterNextRoom(fresh());
        level.roomRipple().clear();
        return level;
    }

    /** The cave, entered through the decoy of the guard room as in the game. */
    private Level cave(int charges) {
        Level level = guardRoom(charges);
        Rectangle r = level.roomLayout.decoyNamed(SIDE).rect();
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        level.beginLeaving();
        level.enterNextRoom(fresh());
        level.roomRipple().clear();
        assertTrue(level.inSideRoom());
        assertEquals(SIDE, level.sideRoomName());
        return level;
    }

    private boolean refillThere(Level level) {
        Rectangle room = level.ground.bounds();
        return level.objects.stream().anyMatch(o -> o instanceof FireballRefill r && !r.isRemoved() && room.contains(r.getX(), r.getY()));
    }

    private enum End { OUT, HIT, FELL, STILL_THERE }

    /** Plays the room as it stands until the portal back, a hit, a fall or 25 s; once on the platform he swings every {@code swingEvery} frames. */
    private End play(Level level, ForestGuardCaveRoute hero, int swingEvery, int swingOffset) {
        for (int f = 0; f < 60 * 25; f++) {
            frames = f + 1;
            harness.held.clear();
            harness.pressed.clear();
            hero.drive(level, harness.held, harness.pressed);
            if (swingEvery > 0 && hero.boardedAt() >= 0 && f % swingEvery == swingOffset) {
                harness.held.add(Input.Keys.K);
                harness.pressed.add(Input.Keys.K);
            }
            level.update(STEP);
            atLip = hero.atLipAt();
            boarded = hero.boardedAt();
            if (level.player.isGotHit()) return End.HIT;
            if (level.player.hitboxBounds().y > level.ground.bounds().height) return End.FELL;
            if (level.atRoomExit()) return End.OUT;
        }
        return End.STILL_THERE;
    }

    /** From the room's entrance, as every retry is. */
    private End replay(Level level, int delay, int[] shifts, float... jumpAt) {
        level.resetCurrentRoom(fresh());
        level.roomRipple().clear();
        return play(level, new ForestGuardCaveRoute(level, delay, shifts, jumpAt), 0, 0);
    }

    private End learned(Level level, int delay, int[] shifts) {
        return replay(level, delay, shifts, ForestGuardCaveRoute.FIRST_JUMP_AT, ForestGuardCaveRoute.SECOND_JUMP_AT);
    }

    private double share(Level level, long seed, int runs, int jitter) {
        Random rnd = new Random(seed);
        int out = 0;
        for (int i = 0; i < runs; i++) {
            int[] shifts = new int[ForestGuardCaveRoute.ACTIONS];
            for (int k = 0; k < shifts.length; k++) shifts[k] = rnd.nextInt(2 * jitter + 1) - jitter;
            if (learned(level, rnd.nextInt(DELAYS), shifts) == End.OUT) out++;
        }
        return out / (double) runs;
    }

    // ---- the route ----

    @Test void theLearnedRouteLeavesWithTheFireballFromAnyStartInTheFirstSecond() {
        Level level = cave(0);
        for (int delay = 0; delay < DELAYS; delay++) {
            assertEquals(End.OUT, learned(level, delay, null), "delay " + delay);
            assertEquals(1, stock.count(), "taken on the way over, delay " + delay);
            assertFalse(refillThere(level));
        }
        learned(level, 0, null);
        System.out.printf(Locale.ROOT, "forest-1 guard cave, the learned route: %.2f s from the entrance to the portal back%n", frames * STEP);
        assertEquals(ROUTE_S, frames * STEP, 0.1f);
    }

    @Test void aRiderWhoDoesNothingIsCaughtAndOneJumpIsNotEnough() {
        Level level = cave(0);
        float x = level.ground.bounds().x;
        assertEquals(End.HIT, replay(level, 0, null), "a rider who never jumps nor swings is caught");
        float first = level.player.hitboxBounds().x - x;
        assertEquals(End.HIT, replay(level, 0, null, ForestGuardCaveRoute.FIRST_JUMP_AT), "and one who jumps only once");
        float second = level.player.hitboxBounds().x - x;
        System.out.printf(Locale.ROOT, "forest-1 guard cave: without a jump the hero is caught at room x %.0f, with one at %.0f%n", first, second);
        assertTrue(first > 270 && first < 300, "by the first bat: " + first);
        assertTrue(second > 325 && second < 355, "by the second bat: " + second);
    }

    /**
     * Standing on the platform and swinging about every half second kills both bats over the pit, nearly whenever he begins, so the first jump is not needed. The swarm
     * behind the pit no blade stops (#1103): who steps off under it is caught, and the leap over it stays.
     */
    @Test void theSwordIsAnAcceptedAnswerToTheBatsAndTheLeapStaysForTheSwarm() {
        Level level = cave(0);
        StringBuilder table = new StringBuilder();
        for (int every : new int[]{12, 15, 20, 25, 30, 40, 50, 60}) {
            int out = 0;
            for (int offset = 0; offset < every; offset++) {
                level.resetCurrentRoom(fresh());
                level.roomRipple().clear();
                if (play(level, new ForestGuardCaveRoute(level, 0, null, ForestGuardCaveRoute.SECOND_JUMP_AT), every, offset) == End.OUT) out++;
            }
            table.append(table.length() == 0 ? "" : ", ").append(every).append(": ").append(out).append('/').append(every);
        }
        System.out.println("forest-1 guard cave, a rider swinging every n frames gets out: " + table);
        assertEquals(SWORD_RIDER, table.toString());
        level.resetCurrentRoom(fresh());
        level.roomRipple().clear();
        assertEquals(End.HIT, play(level, new ForestGuardCaveRoute(level, 0, null), 25, 0), "a rider with a sword who steps off instead of leaping");
        assertTrue(level.player.hitboxBounds().x - level.ground.bounds().x > 370, "past both bats, in the swarm at the far lip: " + level.player.hitboxBounds().x);
    }

    /** The card's take-off points: the platform's centre (room x) at which each jump may be made, the other as learned, an exact hero otherwise. */
    @Test void eachJumpHasItsStretchOfTheRide() {
        Level level = cave(0);
        assertEquals(FIRST_TAKE_OFFS, takeOffs(level, 264, 316, true));
        assertEquals(SECOND_TAKE_OFFS, takeOffs(level, 288, 372, false));
        int early = 0, late = 0;
        while (early < 3 * JITTER && jumpShifted(level, -early - 1)) early++;
        while (late < 3 * JITTER && jumpShifted(level, late + 1)) late++;
        System.out.println("forest-1 guard cave, the first jump may be " + early + " frames early or " + late + " late");
        assertEquals(FIRST_JUMP_EARLY, early);
        assertEquals(FIRST_JUMP_LATE, late);
    }

    private boolean jumpShifted(Level level, int frames) {
        int[] shifts = new int[ForestGuardCaveRoute.ACTIONS];
        shifts[ForestGuardCaveRoute.FIRST_JUMP] = frames;
        level.rangedStock.restore(0);
        return learned(level, 0, shifts) == End.OUT;
    }

    private String takeOffs(Level level, int from, int to, boolean first) {
        StringBuilder works = new StringBuilder();
        for (int at = from; at <= to; at += 4) {
            level.rangedStock.restore(0);
            if (replay(level, 0, null, first ? at : ForestGuardCaveRoute.FIRST_JUMP_AT, first ? ForestGuardCaveRoute.SECOND_JUMP_AT : at) == End.OUT)
                works.append(works.length() == 0 ? "" : " ").append(at);
        }
        return works.toString();
    }

    /** The platform starts 64 px out, coming: a hero has about 1.4 s to make its first ride, and one who misses waits under 8.5 s at the lip: for the
     * platform to come back and then for the swarm to be high. */
    @Test void theFirstRideWaitsAWhileAndAMissedOneComesBack() {
        Level level = cave(0);
        float longest = 0;
        for (int delay = 0; delay <= FIRST_RIDE_DELAY + PLATFORM_ROUND; delay++) {
            level.rangedStock.restore(0);
            assertEquals(End.OUT, learned(level, delay, null), "every ride is alike, delay " + delay);
            longest = Math.max(longest, (boarded - atLip) * STEP);
            if (delay <= FIRST_RIDE_DELAY) assertTrue(frames * STEP <= ROUTE_S + 0.1f, "the first ride, delay " + delay + ": " + frames * STEP);
            if (delay == FIRST_RIDE_DELAY + 1) assertTrue(frames * STEP > ROUTE_S + 5, "a miss, delay " + delay + ": " + frames * STEP);
        }
        System.out.printf(Locale.ROOT, "forest-1 guard cave: the first ride is made up to %.2f s late, the longest wait at the lip is %.2f s%n",
            FIRST_RIDE_DELAY * STEP, longest);
        assertEquals(LONGEST_WAIT_S, longest, 0.1f);
    }

    @Test void aHeroWhoOnlyWalksForwardNeverLeaves() {
        Level level = cave(0);
        for (int start = 0; start < 12 * 60; start += 6) {
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            boolean left = false;
            for (int f = 0; f < start + 60 * 8 && !level.player.isGotHit() && !left; f++) {
                harness.held.clear();
                if (f >= start) harness.held.add(Input.Keys.D);
                level.update(STEP);
                left = level.atRoomExit();
                if (level.player.hitboxBounds().y > level.ground.bounds().height) break;
            }
            assertFalse(left, "started " + start + " frames in");
        }
    }

    // ---- the card's figure ----

    @Sweep
    @Test void aboutTwoImpreciseTriesInThreeGetOut() {
        Level level = cave(0);
        double share = share(level, SEED, SAMPLE, JITTER);
        System.out.printf(Locale.ROOT, "forest-1 guard cave sweep, seed %d: %.1f %% of %d%n", SEED, 100 * share, SAMPLE);
        assertTrue(share >= BAND_LOW && share <= BAND_HIGH, "about 65 % (60 to 70 %) but measured " + share);
        for (long other : new long[]{4242, 9001, 31337}) {
            double s = share(level, other, OTHER_SAMPLE, JITTER);
            System.out.printf(Locale.ROOT, "forest-1 guard cave sweep, seed %d: %.1f %% of %d%n", other, 100 * s, OTHER_SAMPLE);
            assertTrue(s >= BAND_LOW && s <= BAND_HIGH, "on seed " + other + " measured " + s);
        }
        double sharper = share(level, SEED, OTHER_SAMPLE, JITTER / 2), looser = share(level, SEED, OTHER_SAMPLE, JITTER * 3 / 2);
        System.out.printf(Locale.ROOT, "forest-1 guard cave sweep, shifts of 0.1 s: %.1f %%; of 0.3 s: %.1f %%%n", 100 * sharper, 100 * looser);
        assertTrue(sharper > 0.95, "the question is timing: a sharper hero nearly always gets out, " + sharper);
        assertTrue(looser < 0.55, "and a looser one far less often, " + looser);
    }

    // ---- the fireball ----

    @Test void theFireballCarriedOutIsTheHerosAndADeathGivesItBack() {
        Level level = cave(RangedStock.START); // the new game's one (D339): here the fireball is a reward
        assertTrue(refillThere(level));
        assertEquals(End.HIT, replay(level, 0, null, ForestGuardCaveRoute.FIRST_JUMP_AT), "the fireball taken, then the second bat");
        assertEquals(2, stock.count());
        assertFalse(refillThere(level));
        level.resetCurrentRoom(fresh());
        assertEquals(1, stock.count(), "a death gives it back");
        assertTrue(refillThere(level));
        assertEquals(End.OUT, learned(level, 0, null));
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertEquals("forest-1-guard", level.currentRoomName());
        assertEquals(2, stock.count(), "carried out, it is his");
        level.resetCurrentRoom(fresh());
        assertEquals(2, stock.count(), "and a death in the long room keeps it");
    }

    @Test void aFullStockLeavesTheFireballWhereItIs() {
        Level level = cave(RangedStock.CAPACITY);
        assertEquals(End.OUT, learned(level, 0, null));
        assertEquals(RangedStock.CAPACITY, stock.count());
        assertTrue(refillThere(level), "D27");
    }

    // ---- the roof route and Continue ----

    @Test void theWayBackLandsOnTheRoofPastThePortalAndTheRoomIsStillFinished() {
        Level level = cave(0);
        assertEquals(End.OUT, learned(level, 0, null));
        level.beginLeaving();
        level.enterNextRoom(fresh());
        walkOnToTheExit(level);
    }

    @Test void continueFromTheCaveStandsBesideThePortalAndTheRoomIsStillFinished() {
        Level level = guardRoom(0);
        assertTrue(level.startAtDecoy(SIDE, fresh()));
        level.roomRipple().clear();
        assertFalse(level.inSideRoom());
        walkOnToTheExit(level);
    }

    /** The guard room's pit bat, watched by the stretch's script (#973). */
    private final GuardStretch.BatWatch batWatch = new GuardStretch.BatWatch();

    /** From beside the portal (D205): standing there takes him nowhere, and holding right ends at the room's exit, not in the portal again. */
    private void walkOnToTheExit(Level level) {
        assertEquals("forest-1-guard", level.currentRoomName());
        harness.held.clear();
        for (int f = 0; f < 60; f++) level.update(STEP);
        assertFalse(level.atDecoy(), "he stands clear of the portal");
        assertFalse(level.player.isGotHit());
        Rectangle portal = level.roomLayout.decoyNamed(SIDE).rect();
        assertTrue(level.player.hitboxBounds().x >= portal.x + portal.width + 24, "24 px past it");
        assertEquals(ROOF_TOP, level.player.hitboxBounds().y + level.player.hitboxBounds().height, 0.5f, "on the roof, under the portal's ledge");
        for (int f = 0; f < 60 * 12 && !level.atRoomExit(); f++) {
            harness.held.clear();
            harness.held.add(Input.Keys.D);
            // since #973 the pit-and-shelves stretch lies between the roof's drop and the exit
            batWatch.observe(level);
            boolean clear = batWatch.clear();
            if (GuardStretch.holds(level.player.hitboxBounds(), level.player.isOnGround(), clear)) harness.held.remove(Input.Keys.D); // the pit bat's window (#973)
            if (GuardStretch.jump(level.player.hitboxBounds(), level.player.isOnGround(), Float.NaN, false, clear)) { harness.held.add(Input.Keys.J); harness.pressed.add(Input.Keys.J); }
            level.update(STEP);
            harness.pressed.clear();
            assertFalse(level.atDecoy());
            assertFalse(level.player.isGotHit(), "at " + level.player.position);
        }
        assertTrue(level.atRoomExit(), "at " + level.player.position);
    }
}
