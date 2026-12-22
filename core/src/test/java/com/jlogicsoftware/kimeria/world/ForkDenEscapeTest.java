package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The side room's escape (#856, D205, D173): {@code forest-fork-den} is left by one learned route of ordinary controls, never by a rolled chance, and the
 * hero who takes the coin pays for it. The den is two screens wide since #1000: its first screen as it was, its second the same crowd 640 px on, the one coin
 * (D305) on a ledge over the second screen's second platform. The numbers on the den's card come from here.
 * <p>The sweep is a scripted run of a route by an imprecise hero: he starts {@link #DELAYS} frames late at most (one second at the entrance) and the start of
 * every action he cannot time (the end of a first wait, each jump, each sword press) is moved by a whole number of frames in {@code -JITTER..JITTER}
 * (0.2 s, about a human's reaction), all drawn from {@link #SEED}. A run succeeds at the portal back (with the Mushroom in hand when it is the detour) and fails
 * at the first hit. Every monster of the den reacts to the hero at its own pace; the share below is a measurement of this map, not a chance in the game.
 */
class ForkDenEscapeTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    /** The runs of one sweep, the longest wait at the entrance in frames, the largest shift of an action in frames, and the sweep's seed. */
    static final int SAMPLE = 6000, DELAYS = 60, JITTER = 12;
    static final long SEED = 77;
    /**
     * The success share of the sweep of the one learned route. It was "about 1 in 20", the band 3 % to 7 % (D205, 2026-12-06); with the den's solid
     * ceiling (#873) the route is escaped by about 1 run in 10, which the author took with the flat ceiling on 2026-12-07: the copse den's band, 7 % to 13 %.
     */
    private static final double BAND_LOW = 0.07, BAND_HIGH = 0.13;
    /**
     * The same route's share with shifts of 3 and of 6 frames, pinned in bands (the room of one screen: 0.28 to 0.39 and 0.09 to 0.16). They moved with the second screen (#1000):
     * the first screen alone no longer asks for the portal's rectangle at the end of the route, so a hero of small shifts gets through it and the second screen filters; measured 63.50 % and 30.88 %
     * (D305). The share of the band, with shifts of 12 frames, is the aim and did not move.
     */
    private static final double THREE_LOW = 0.58, THREE_HIGH = 0.69, SIX_LOW = 0.27, SIX_HIGH = 0.35;
    /**
     * What the sweeps of the searched routes must reach once {@link ForkDenRoute} plays every shifted press (#1103; it dropped the late moves of one-frame presses and the early moves
     * past a short segment): {@code PATIENT} 77.15 % (seed 77) was 95.37 %, so its floor 0.9 is 0.70; the detour's band 15 to 30 % has its lower end at 10 % (14.97 % measured, was 19.95 %);
     * {@code DETOUR_PATIENT}'s floor 0.47 stands (55.62 %, was 80.58 %). Measured, not tuned to pass; the reasons are in D300 (amended) and D305.
     */
    private static final double PATIENT_FLOOR = 0.70, DETOUR_LOW = 0.10;

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() { harness.setUp(); }
    @AfterEach void tearDown() { Shaders.dispose(); SoftDot.dispose(); harness.restoreGlobals(); }

    private Player fresh() { return new Player(harness.assets(), harness.game(), 0, 0); }

    /** The den, entered through the decoy of {@code forest-fork} as in the game. */
    private Level den() {
        Level level = harness.room("forest-3", "forest-fork");
        Rectangle r = level.roomLayout.decoyNamed("forest-fork-den").rect();
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertTrue(level.inSideRoom());
        return level;
    }

    private static Collectable mushroom(Level level) {
        return level.objects.stream().filter(Collectable.class::isInstance).map(Collectable.class::cast).filter(c -> c.type() == ItemType.COIN && c.position.y < 128).findFirst().orElseThrow(); // the detour's coin: the den's treasure since the Mushroom left for forest-4 (#959)
    }

    /** How a run ended, and the frames the hero played (the entrance wait included). */
    record Outcome(boolean exited, boolean died, boolean tookMushroom, int frames) { }

    /** Replays the room from its entrance: the hero plays {@code hero} until the portal back (the Mushroom taken when {@code needMushroom}), a hit or the last frame of the route (the hero who has run out of route has failed). */
    private Outcome run(Level level, ForkDenRoute hero, boolean needMushroom) {
        level.resetCurrentRoom(fresh());
        level.roomRipple().clear();
        Collectable mushroom = mushroom(level);
        Set<Integer> held = harness.held, pressed = harness.pressed;
        for (int f = 0; f < hero.frames(); f++) {
            held.clear();
            pressed.clear();
            hero.drive(f, held, pressed);
            level.update(STEP);
            if (level.player.isGotHit()) return new Outcome(false, true, mushroom.isCollected(), f + 1);
            if (level.atRoomExit() && (!needMushroom || mushroom.isCollected())) return new Outcome(true, false, mushroom.isCollected(), f + 1);
        }
        return new Outcome(false, false, mushroom.isCollected(), hero.frames());
    }

    /** The shifts of one imprecise hero, one per action of {@code route}: {@code -JITTER..JITTER}. */
    private static int[] shifts(Random rnd, int[][] route) { return shifts(rnd, route, JITTER); }

    private static int[] shifts(Random rnd, int[][] route, int jitter) {
        int[] s = new int[ForkDenRoute.actions(route).size()];
        for (int k = 0; k < s.length; k++) s[k] = rnd.nextInt(2 * jitter + 1) - jitter;
        return s;
    }

    /** The sweep of {@code route}: {@link #SAMPLE} imprecise runs, drawn from {@link #SEED}; returns the successes. */
    private int sweep(Level level, int[][] route, boolean needMushroom) { return sweep(level, route, needMushroom, JITTER); }

    private int sweep(Level level, int[][] route, boolean needMushroom, int jitter) { return sweep(level, route, needMushroom, jitter, SEED); }

    private int sweep(Level level, int[][] route, boolean needMushroom, int jitter, long seed) {
        Random rnd = new Random(seed);
        int ok = 0;
        for (int i = 0; i < SAMPLE; i++) {
            int[] s = shifts(rnd, route, jitter);
            int delay = rnd.nextInt(DELAYS);
            if (run(level, new ForkDenRoute(route, delay, s), needMushroom).exited()) ok++;
        }
        return ok;
    }

    // ---- the routes themselves ----

    @Test void theLearnedRouteLeavesTheDenWithoutTheMushroom() {
        Level level = den();
        // a hero who starts at the first frame of the other routes' rhythm: the delays at which the unshifted route works are the ones the sweep can win
        int[] works = new int[DELAYS];
        int n = 0;
        for (int delay = 0; delay < DELAYS; delay++) {
            Outcome o = run(level, new ForkDenRoute(ForkDenRoute.ESCAPE, delay, null), false);
            if (o.exited()) works[n++] = delay;
        }
        assertTrue(n > 0, "the learned route escapes at some entrance delay");
        Outcome o = run(level, new ForkDenRoute(ForkDenRoute.ESCAPE, works[0], null), false);
        assertTrue(o.exited());
        assertFalse(o.tookMushroom(), "the escape is the floor and needs no Mushroom (the author, 2026-12-05)");
        System.out.printf(Locale.ROOT, "DEN escape route: %d of %d entrance delays work unshifted, the first at %d frames; %.2f s from the first move to the portal%n",
            n, DELAYS, works[0], (o.frames() - works[0]) * STEP);
        assertTrue((o.frames() - works[0]) * STEP < 13f, "the escape is some seconds of play, not a time budget (D173); two screens since #1000 (4.6 s on one, the limit was 6 s)");
    }

    // ---- the sweeps (the card's figures) ----

    @Sweep
    @Test void theLearnedRouteIsEscapedByAboutOneImpreciseRunInTen() {
        Level level = den();
        // the seed-77 share in the band (7 % to 13 %, 2026-12-07) is asserted as `twelve` in theShareOfTheFastestRouteDependsOnTheSizeOfTheShift (same sweep, same band)
        // the share is a measurement, not a number tuned to one seed: other draws of the same imprecise hero land in the band too (10.45, 10.17 and 10.98 % when measured, 10.27 % on seed 77; the sampling error of 6,000 runs is about 0.4 points)
        for (long other : new long[]{4242, 9001, 31337}) {
            double otherShare = sweep(level, ForkDenRoute.ESCAPE, false, JITTER, other) / (double) SAMPLE;
            System.out.printf(Locale.ROOT, "DEN sweep, learned route, seed %d: %.2f %%%n", other, 100 * otherShare);
            assertTrue(otherShare >= BAND_LOW && otherShare <= BAND_HIGH, "on seed " + other + " measured " + otherShare);
        }
    }

    /**
     * The share is set by the size of the imprecision the model gives the hero, and that size is the model's choice (D205): the same fastest route is
     * escaped by 63.50 % of the runs shifted by 3 frames, 30.88 % by 6 and 10.27 % by 12 (the {@link #JITTER} the card uses, 0.2 s; 29.55, 13.52 and 9.75 % on the one screen). The three are pinned in
     * bands, so a change of the model or of the den that moves any of them fails here and reopens the author's call (the share is a measurement, never a
     * constant to re-tune: {@link #JITTER} is not to be moved to make {@link #theLearnedRouteIsEscapedByAboutOneImpreciseRunInTen} pass).
     */
    @Sweep
    @Test void theShareOfTheFastestRouteDependsOnTheSizeOfTheShift() {
        Level level = den();
        double three = sweep(level, ForkDenRoute.ESCAPE, false, 3) / (double) SAMPLE, six = sweep(level, ForkDenRoute.ESCAPE, false, 6) / (double) SAMPLE;
        double twelve = sweep(level, ForkDenRoute.ESCAPE, false, JITTER) / (double) SAMPLE;
        System.out.printf(Locale.ROOT, "DEN sweep, learned route, shifts of 3 / 6 / 12 frames: %.2f %% / %.2f %% / %.2f %%%n", 100 * three, 100 * six, 100 * twelve);
        assertAll(
            () -> assertTrue(three > THREE_LOW && three < THREE_HIGH, "shifts of 3 frames: measured " + three),
            () -> assertTrue(six > SIX_LOW && six < SIX_HIGH, "shifts of 6 frames: measured " + six),
            () -> assertTrue(twelve >= BAND_LOW && twelve <= BAND_HIGH, "the author-accepted band for 'about 1 in 10' (7 % to 13 %, 2026-12-07), shifts of 12 frames: measured " + twelve));
    }

    /**
     * What this shows: a forgiving route out of the den EXISTS (waits, jumps and sword, ordinary controls, no pickup and no bypass), so the room is
     * learned, not luck (D173). What it does not show: that a human can learn it. {@link ForkDenRoute#PATIENT} was hill-climbed against the sweep of seed
     * {@link #SEED} (and before #1103 against a sweep that dropped the late moves of one-frame presses), so on that seed it is overfitted by construction; the pin on another seed
     * (4242, 9001, 31337: 78.4, 78.2 and 77.9 % when measured, 77.15 % on seed 77) is the honest one. The floor was 0.9 while the sweep dropped those moves (95.4, 95.3, 94.6 and 95.0 %);
     * with them played it is {@link #PATIENT_FLOOR} (D300, #1103). Either way the room's escape rate for a practised player is unknown and may be far above one in ten; only the fastest learned route is
     * about one in ten (about one in twenty before the den's ceiling: the author's calls, #856 and #873).
     */
    @Sweep
    @Test void aSearchedRouteThatForgivesImprecisionExistsAndIsNotTheLearnedOne() {
        Level level = den();
        int ok = sweep(level, ForkDenRoute.PATIENT, false);
        double share = ok / (double) SAMPLE;
        System.out.printf(Locale.ROOT, "DEN sweep, searched forgiving route, no Mushroom (seed %d, the one it was climbed against): %d of %d runs escape = %.2f %%%n", SEED, ok, SAMPLE, 100 * share);
        assertTrue(share > PATIENT_FLOOR, "a route climbed against the sweep itself escapes most runs, but measured " + share);
        for (long other : new long[]{4242, 9001, 31337}) {
            double otherShare = sweep(level, ForkDenRoute.PATIENT, false, JITTER, other) / (double) SAMPLE;
            System.out.printf(Locale.ROOT, "DEN sweep, searched forgiving route, seed %d (not the one it was climbed against): %.2f %%%n", other, 100 * otherShare);
            assertTrue(otherShare > PATIENT_FLOOR, "on seed " + other + " (never seen by the search) measured " + otherShare);
        }
    }

    @Sweep
    @Test void theDetourCostsTheMushroomRunsOnTheSameSweep() {
        Level level = den();
        int ok = sweep(level, ForkDenRoute.DETOUR, true);
        double share = ok / (double) SAMPLE;
        Outcome clean = bestRun(level, ForkDenRoute.DETOUR);
        System.out.printf(Locale.ROOT, "DEN sweep, detour (Mushroom, then out): %d of %d runs = %.2f %%; the first working entrance delay plays %.2f s to the Mushroom's portal%n",
            ok, SAMPLE, 100 * share, clean.frames() * STEP);
        assertTrue(share > DETOUR_LOW && share < 0.30, "measured " + share);
        assertTrue(clean.tookMushroom() && clean.exited());
    }

    /** The Mushroom stays within reach under the low ceiling: more than half the imprecise runs of this route bring it out (5,018 of 6,000 before #873, 3,009 with the ceiling, 3,337 of 6,000 on the two screens with every press played, #1103). */
    @Sweep
    @Test void aSearchedDetourThatForgivesImprecisionExistsToo() {
        int ok = sweep(den(), ForkDenRoute.DETOUR_PATIENT, true);
        double share = ok / (double) SAMPLE;
        System.out.printf(Locale.ROOT, "DEN sweep, searched forgiving detour: %d of %d runs = %.2f %%%n", ok, SAMPLE, 100 * share);
        assertTrue(share > 0.47, "measured " + share);
    }

    /** The shortest run of the unshifted route over every entrance delay: the route's own time (the delay is not counted). */
    private Outcome bestRun(Level level, int[][] route) {
        Outcome best = null;
        int bestDelay = 0;
        for (int delay = 0; delay < DELAYS; delay++) {
            Outcome o = run(level, new ForkDenRoute(route, delay, null), true);
            if (o.exited() && (best == null || o.frames() - delay < best.frames() - bestDelay)) { best = o; bestDelay = delay; }
        }
        assertNotNull(best, "the detour works unshifted at some entrance delay");
        System.out.println("DEN detour: the first entrance delay that works unshifted is " + bestDelay + " frames");
        return new Outcome(true, false, true, best.frames() - bestDelay);
    }

    // ---- the Mushroom and the death rule (D3, D26, D205) ----

    @Test void aDeathInTheDenRollsTheMushroomBackAndTheRoomReplays() {
        Level level = den();
        int crowd = (int) level.objects.stream().filter(Enemy.class::isInstance).count();
        assertTrue(crowd > 0);
        // the coin lies 200 px from the portal since #1000 and no sampled detour is hit after it, so the hero who has the coin turns back into the second screen's crowd
        boolean found = false;
        for (int delay = 0; delay < DELAYS && !found; delay++) {
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            Collectable coin = mushroom(level);
            ForkDenRoute hero = new ForkDenRoute(ForkDenRoute.DETOUR_PATIENT, delay, null);
            Set<Integer> held = harness.held, pressed = harness.pressed;
            boolean died = false;
            ForkDenRoute back = new ForkDenRoute(new int[][]{{400, ForkDenRoute.LEFT}}, 0, null);
            int takenAt = -1;
            for (int f = 0; f < hero.frames() + 400 && !died; f++) {
                held.clear();
                pressed.clear();
                if (takenAt < 0) hero.drive(f, held, pressed);
                else back.drive(f - takenAt, held, pressed);
                level.update(STEP);
                if (takenAt < 0 && coin.isCollected()) takenAt = f;
                died = level.player.isGotHit();
                if (takenAt < 0 && (died || level.atRoomExit())) break;
            }
            if (!(died && takenAt >= 0)) continue;
            found = true;
            int securedBefore = level.forestCoinsSecured();
            assertTrue(level.objects.stream().noneMatch(c -> c instanceof Collectable item && item.type() == ItemType.COIN && item.position.y < 128), "the coin was taken (a taken coin leaves the room's objects), provisionally");
            level.resetCurrentRoom(fresh());
            assertTrue(level.inSideRoom(), "the death replays the side room (D3), the hero stays in it");
            assertEquals(securedBefore, level.forestCoinsSecured(), "the coin is rolled back with the room");
            assertFalse(mushroom(level).isCollected(), "and lies on its ledge again");
            assertEquals(crowd, level.objects.stream().filter(Enemy.class::isInstance).count(), "the whole crowd stands again, calm");
        }
        assertTrue(found, "some hero takes the coin and dies after it");
    }

    @Test void theReturnThroughThePortalKeepsTheMushroom() {
        Level level = den();
        Random rnd = new Random(SEED);
        for (int i = 0; i < SAMPLE; i++) {
            Outcome o = run(level, new ForkDenRoute(ForkDenRoute.DETOUR, rnd.nextInt(DELAYS), shifts(rnd, ForkDenRoute.DETOUR)), true);
            if (!o.exited()) continue;
            int securedBefore = level.forestCoinsSecured();
            level.beginLeaving();
            level.enterNextRoom(fresh());
            assertFalse(level.inSideRoom(), "back in forest-fork");
            assertEquals(securedBefore + 1, level.forestCoinsSecured(), "the return secures what the den gave (D205)");
            return;
        }
        fail("no imprecise detour got out with the Mushroom");
    }
}
