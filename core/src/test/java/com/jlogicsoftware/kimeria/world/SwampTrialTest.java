package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Frog;
import com.jlogicsoftware.kimeria.entity.enemy.Leech;
import com.jlogicsoftware.kimeria.entity.objects.FallingPlatform;
import com.jlogicsoftware.kimeria.entity.objects.Hummock;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The Swamp's ground, frog and leech on trial (docs/SWAMP_1.md) through the real {@link Level}: the mire, the hummock, the crust and the two monsters, right and wrong answers, and a way through each trial room. */
class SwampTrialTest {
    private static final String LEVEL = "swamp-trial";
    private static final int FROG = 0, LEECH = 1, MIRE = 2, HUMMOCK = 3, CRUST = 4, ALL = 5;
    private static final float STEP = HeadlessLevelHarness.STEP, FLOOR = 304, END_OF_ALL = 1104; // the last room's exit ends the level
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private Level level;

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    private void room(int index) {
        level = new Level(h.assets(), h.game(), new Player(h.assets(), h.game(), 0, 0), LEVEL, Rectangle::new);
        for (int i = 0; i < index; i++) level.enterNextRoom(new Player(h.assets(), h.game(), 0, 0));
        level.roomRipple().clear();
        for (int i = 0; i < 30; i++) step(false, false);
    }

    private void step(boolean right, boolean jump) {
        h.held.clear();
        h.pressed.clear();
        if (right) h.held.add(Input.Keys.D);
        if (jump) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }
        level.update(STEP);
    }

    private float feet() { Rectangle b = level.player.hitboxBounds(); return b.y + b.height; }
    private float left() { return level.player.hitboxBounds().x; }
    private float right() { return left() + Player.BODY_WIDTH; }
    private boolean dead() { return level.player.isGotHit(); }

    /** Puts him at rest with his middle over {@code x} and his feet at {@code y}. */
    private void stand(float x, float y) {
        Rectangle b = level.player.hitboxBounds();
        level.player.position.add(x - b.width / 2 - b.x, y - b.y - b.height);
        level.player.velocity.setZero();
    }

    private float secondsToDeath(boolean right, float most) {
        for (int i = 1; i <= most / STEP; i++) { step(right, false); if (dead()) return i * STEP; }
        return Float.POSITIVE_INFINITY;
    }

    @Test void whoStandsInTheMireIsUnderInAboutOneAndThreeQuarterSeconds() {
        room(MIRE);
        stand(400, FLOOR);
        assertEquals(1.75f, secondsToDeath(false, 4), .05f);
    }

    @Test void theMireIsTooWideToWalk() {
        room(MIRE);
        stand(312, FLOOR);
        assertTrue(secondsToDeath(true, 4) < 3, "he walks 112 px and the pool is 128 px wide");
    }

    @Test void aJumpFromTheMireStartsHimAtItsSurfaceAgain() {
        room(MIRE);
        stand(380, FLOOR);
        for (int i = 0; i < 60; i++) step(false, false);
        assertEquals(16, level.player.sunk(), 1f, "a second in it");
        step(false, true);
        float top = feet();
        for (int i = 0; i < 60 && (i < 3 || !level.player.isOnGround()); i++) { step(false, false); top = Math.min(top, feet()); }
        assertTrue(top < FLOOR, "his feet leave the mire: " + top);
        assertTrue(level.player.sunk() < 2, "and he lands on its surface: " + level.player.sunk());
    }

    @Test void nearlyUnderNoJumpFreesHim() {
        room(MIRE);
        stand(380, FLOOR);
        while (level.player.sunk() <= Player.QUICKSAND_FREE_DEPTH) step(false, false);
        float before = feet();
        step(false, true);
        for (int i = 0; i < 5; i++) step(false, false);
        assertTrue(feet() > before, "he still goes down");
    }

    /** At the surface since D359, no longer at the deadline under the picture; {@code BlackWaterTest} has how. */
    @Test void theBlackWaterTakesHimAtItsSurface() {
        room(MIRE);
        stand(192, FLOOR);
        assertTrue(secondsToDeath(false, 2) < 1);
        assertTrue(feet() > 320 && feet() < 336, "his feet are just under the surface when it has him: " + feet());
    }

    private Hummock hummock() { return (Hummock) level.ground.fallingPlatforms.get(0); }

    @Test void aHummockSinksUnderHimAndComesUpEmpty() {
        room(HUMMOCK);
        Hummock post = hummock();
        float rest = post.getY();
        for (int i = 0; i < 120; i++) step(false, false);
        assertEquals(rest, post.getY(), "it never sets off by itself");
        stand(232, rest);
        for (int i = 0; i < 60; i++) step(false, false);
        assertEquals(Hummock.SINK_SPEED, post.getY() - rest, 1.5f, "a second on it");
        assertEquals(post.getY(), feet(), 1f, "he rides it");
        assertFalse(dead());
        stand(80, FLOOR);
        for (int i = 0; i < 60; i++) step(false, false);
        assertEquals(Hummock.SINK_SPEED - Hummock.RISE_SPEED, post.getY() - rest, 1.5f, "a second empty");
    }

    @Test void aSunkenHummockDropsHimIntoTheWater() {
        room(HUMMOCK);
        stand(232, hummock().getY());
        assertEquals(1.33f + .12f, secondsToDeath(false, 4), .05f); // it sinks, then his feet go 4 px under (D359; 0.4 s to the deadline before)
    }

    @Test void theCrustHoldsARunnerAndDropsWhoeverStops() {
        room(CRUST);
        for (int i = 0; i < 300 && left() < 288; i++) step(true, false);
        assertEquals(FLOOR, feet(), .5f, "over 128 px of it at a run");
        assertFalse(dead());
        assertTrue(level.ground.fallingPlatforms.stream().filter(p -> p.getX() < 288).anyMatch(FallingPlatform::hasDropped), "it broke behind him");
        room(CRUST);
        for (int i = 0; i < 300 && left() < 210; i++) step(true, false);
        assertTrue(secondsToDeath(false, 3) < 1.5f, "he stopped in the middle");
    }

    @Test void theCrustDoesNotHoldASecondCrossing() {
        room(CRUST);
        for (int i = 0; i < 300 && left() < 290; i++) step(true, false);
        for (int i = 0; i < 120; i++) step(false, false);
        stand(224, FLOOR - 2);
        assertTrue(secondsToDeath(false, 2) < 1.2f);
    }

    /** Runs right and jumps where his front foot reaches one of {@code jumps}, once each, waiting {@code wait} s first. */
    private String play(int index, float wait, float... jumps) {
        room(index);
        for (int i = 0; i < wait / STEP; i++) step(false, false);
        int next = 0;
        for (int i = 0; i < 60 * 25; i++) {
            boolean jump = next < jumps.length && right() >= jumps[next] && level.player.isOnGround();
            if (jump) next++;
            step(true, jump);
            if (dead()) return "died at x " + (int) right() + " after " + next + " jumps";
            if (level.atRoomExit() || index == ALL && right() >= END_OF_ALL) return "through in " + Math.round(i * STEP * 100) / 100f;
        }
        return "stuck at x " + (int) right();
    }

    @Test void everyTrialRoomHasAWayThrough() {
        String mire = play(MIRE, 0, 158, 350, 420, 550, 620, 700);
        String posts = play(HUMMOCK, 0, 150, 262, 403, 516, 630);
        String all = "", crust = "";
        for (float wait = 0; wait < 4 && !crust.startsWith("through"); wait += .1f) crust = play(CRUST, wait);
        for (float wait = 0; wait < 4 && !all.startsWith("through"); wait += .1f) all = play(ALL, wait, 200, 260, 318, 690, 802, 915);
        // What the rooms are for: each asks for its answer, and holding right alone passes none of them.
        for (int room : new int[]{FROG, LEECH, MIRE, HUMMOCK, CRUST, ALL}) assertFalse(play(room, 0).startsWith("through"), "holding right passes trial room " + room);
        String report = "mire " + mire + "; hummocks " + posts + "; crust " + crust + "; all " + all;
        System.out.println(report);
        assertTrue(mire.startsWith("through") && posts.startsWith("through") && crust.startsWith("through") && all.startsWith("through"), report);
    }

    // ---- the frog ----

    private <T> T find(Class<T> type) { return level.objects.stream().filter(type::isInstance).map(type::cast).findFirst().orElseThrow(); }

    /** The frog on the bank, looking left along its route, and the hero {@code gap} px before its mouth, out on the bank too. */
    private Frog frogBefore(float gap) {
        room(FROG);
        Frog frog = find(Frog.class);
        while (frog.state() != Frog.State.SIT || frog.facingRight || frog.centreX() < 560) step(false, false);
        stand(frog.mouthX() - gap - Player.BODY_WIDTH / 2, FLOOR);
        return frog;
    }

    @Test void theFrogLeapsItsRouteThereAndBackAndSinksTheHummocks() {
        room(FROG);
        Frog frog = find(Frog.class);
        Hummock near = hummock();
        float rest = near.getY(), deepest = rest, least = 9999, most = 0;
        for (int i = 0; i < 60 * 20; i++) {
            step(false, false);
            deepest = Math.max(deepest, near.getY());
            least = Math.min(least, frog.centreX());
            most = Math.max(most, frog.centreX());
            assertTrue(frog.floorY() <= 320, "it never goes under the water: " + frog.floorY());
        }
        assertEquals(256, least, 1);
        assertEquals(580, most, 1);
        assertEquals(Frog.SIT_SECONDS * Hummock.SINK_SPEED, deepest - rest, 2, "a rest on the post");
        assertFalse(dead(), "out of its sight nothing happens");
    }

    @Test void theTongueKillsWhoStandsBeforeItAfterACroakAndAWarning() {
        frogBefore(60);
        assertEquals(.5f + .4f + Frog.OUT_SECONDS * 60 / Frog.TONGUE_RANGE, secondsToDeath(false, 3), .06f);
    }

    @Test void theTongueIsJumped() {
        Frog frog = frogBefore(60);
        while (frog.warningTotal() == 0 || frog.warningTotal() - .1f > sinceWindup(frog)) step(false, false);
        step(false, true);
        boolean lashed = false;
        for (int i = 0; i < 50; i++) { step(false, false); lashed |= frog.tongueReach() > 90; }
        assertTrue(lashed, "the tongue went out");
        assertFalse(dead(), "under his feet");
    }

    private float windupClock;
    private float sinceWindup(Frog frog) { return windupClock = frog.state() == Frog.State.WINDUP ? windupClock + STEP : 0; }

    @Test void theSwordCutsTheTongueAndTheFrogSitsStunned() {
        Frog frog = frogBefore(60);
        level.player.facingRight = true;
        while (sinceWindup(frog) < .2f) step(false, false);
        h.held.clear();
        h.pressed.add(Input.Keys.K);
        level.update(STEP);
        for (int i = 0; i < 60 && frog.state() != Frog.State.STUN; i++) step(false, false);
        assertEquals(Frog.State.STUN, frog.state());
        for (int i = 0; i < 30; i++) step(false, false);
        assertFalse(dead());
        assertFalse(frog.isDefeated(), "the blade met the tongue, not the frog");
    }

    @Test void touchingTheFrogIsHarmlessAndAStompKillsIt() {
        room(FROG);
        Frog frog = find(Frog.class);
        stand(frog.centreX() + 12, FLOOR); // behind it: it looks the other way
        for (int i = 0; i < 20; i++) step(false, false);
        assertFalse(dead());
        assertFalse(frog.isDefeated());
        while (frog.state() != Frog.State.SIT) step(false, false);
        stand(frog.centreX(), frog.hitboxBounds().y - 8);
        for (int i = 0; i < 20 && !frog.isDefeated(); i++) step(false, false);
        assertTrue(frog.isDefeated());
        assertFalse(dead());
    }

    // ---- the leech ----

    /** The first leech once its middle on the top is past {@code x} px from the post's left edge. */
    private Leech leechOnTop(float x) {
        room(LEECH);
        Leech leech = find(Leech.class);
        for (int i = 0; i < 60 * 8 && !(leech.isOut() && leech.floorY() == hummock().getY() && leech.centreX() >= hummock().getX() + x); i++) step(false, false);
        return leech;
    }

    @Test void theLeechBitesWhoLandsOnIt() {
        Leech leech = leechOnTop(20);
        stand(leech.centreX(), leech.hitboxBounds().y - 4);
        assertTrue(secondsToDeath(false, .5f) < .3f);
        assertFalse(leech.isDefeated(), "no stomp");
    }

    @Test void theHummockIsFreeWhileTheLeechIsUnderTheWater() {
        Leech leech = leechOnTop(40);
        while (leech.isOut()) step(false, false);
        stand(232, hummock().getY());
        for (int i = 0; i < 60; i++) step(false, false);
        assertFalse(dead(), "a second on the post");
    }

    @Test void theSwordKillsTheLeechOnTheTop() {
        Leech leech = leechOnTop(30);
        stand(hummock().getX() + 4, hummock().getY());
        level.player.facingRight = true;
        h.held.clear();
        h.pressed.clear();
        h.pressed.add(Input.Keys.K);
        level.update(STEP);
        for (int i = 0; i < 25; i++) step(false, false);
        assertTrue(leech.isDefeated());
        assertFalse(dead());
    }

    @Test void aLeechPutBackStartsItsRoundAgain() {
        room(LEECH);
        Leech leech = find(Leech.class);
        leech.revisit(level.player);
        float[] x = new float[400], y = new float[400];
        for (int i = 0; i < x.length; i++) { step(false, false); x[i] = leech.position.x; y[i] = leech.position.y; }
        leech.revisit(level.player);
        for (int i = 0; i < x.length; i++) { step(false, false); assertEquals(x[i], leech.position.x, "x at frame " + i); assertEquals(y[i], leech.position.y, "y at frame " + i); }
    }

    /** Runs right with {@code jumps} as {@link #play}, but stands still for {@code first} s at the start and {@code second} s where his front foot reaches {@code stopAt}. */
    private String playWaiting(int index, float first, float stopAt, float second, float... jumps) {
        room(index);
        int next = 0;
        float left = first;
        boolean stopped = false;
        for (int i = 0; i < 60 * 30; i++) {
            if (!stopped && right() >= stopAt && level.player.isOnGround()) { stopped = true; left = second; }
            boolean go = (left -= STEP) <= 0, jump = go && next < jumps.length && right() >= jumps[next] && level.player.isOnGround();
            if (jump) next++;
            step(go, jump);
            if (dead()) return "died at x " + (int) right();
            if (level.atRoomExit()) return "through in " + Math.round(i * STEP * 100) / 100f;
        }
        return "stuck at x " + (int) right();
    }

    private String search(int index, float stopAt, float... jumps) {
        String last = "";
        for (float first = 0; first < 9; first += .25f)
            for (float second = 0; second < (stopAt > 1000 ? .1f : 7); second += .25f) {
                last = playWaiting(index, first, stopAt, second, jumps);
                if (last.startsWith("through")) return last + " after " + first + " and " + second + " s";
                if (!last.startsWith("died") || Integer.parseInt(last.substring(10)) < stopAt) break; // the first wait is wrong already
            }
        return last;
    }

    @Test void theFrogsAndTheLeechesRoomHaveAWayThrough() {
        String frog = search(FROG, 9999, 166, 284, 400), leech = search(LEECH, 400, 150, 262, 403, 516, 630);
        System.out.println("frog " + frog + "; leeches " + leech);
        assertTrue(playWaiting(LEECH, 0, 9999, 0, 150, 262, 403, 516, 630).startsWith("died"), "who does not wait lands on the first leech");
        assertTrue(frog.startsWith("through") && leech.startsWith("through"), frog + "; " + leech);
    }
}
