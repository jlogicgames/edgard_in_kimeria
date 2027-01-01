package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.objects.BogSurface;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.Hummock;
import com.jlogicsoftware.kimeria.entity.objects.SunkenLog;
import com.jlogicsoftware.kimeria.entity.player.Drowning;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.AllocationProbe;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.lang.reflect.Proxy;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.*;

/** The black water takes the hero (docs/SWAMP_1.md, "Drowning card"), by every way into it. What a death in it costs is pinned in {@code KimeriaGameDeathTimingTest}. */
class BlackWaterTest {
    private static final float STEP = HeadlessLevelHarness.STEP, SURFACE = 320, BANK = 304, LIFT = 20;
    /** Measured 0.0 B/frame (2027-01-01); the ceiling is the 8 B of the other isolated paths. */
    private static final double CEILING = 8;
    private static final int TRIAL_MIRE = 2, TRIAL_HUMMOCK = 3, TRIAL_CRUST = 4, MOST = 60 * 6, DROWN_ROW = 15;

    /** Every way into it: a jump that is too short, a post that went under, the crust, a plank of the footbridge, and off the log that carries him. */
    private enum Way { JUMP, HUMMOCK, CRUST, FOOTBRIDGE, LOG }

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private Level level;

    @BeforeEach void setUp() { h.setUp(); h.playSounds = true; }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    private void step(int... keys) {
        h.held.clear();
        h.pressed.clear();
        for (int key : keys) { h.held.add(key); h.pressed.add(key); }
        level.update(STEP);
    }

    private void until(BooleanSupplier met, int... keys) {
        for (int i = 0; i < MOST; i++) { if (met.getAsBoolean()) return; step(keys); }
        fail("never came to it");
    }

    private Rectangle body() { return level.player.hitboxBounds(); }
    private float feet() { Rectangle b = body(); return b.y + b.height; }
    private boolean taken() { return level.player.drowning().water() != null; }

    private void stand(float middle, float feet) {
        Rectangle b = body();
        level.player.position.add(middle - b.width / 2 - b.x, feet - b.y - b.height);
        level.player.velocity.setZero();
    }

    private void trial(int index) {
        level = h.roomOf("swamp-trial", index);
        for (int i = 0; i < 30; i++) step();
    }

    /** Runs the way up to the step in which the water has him. */
    private void goIn(Way way) {
        switch (way) {
            case JUMP -> {
                trial(TRIAL_MIRE);
                until(() -> body().x + Player.BODY_WIDTH >= 140, Input.Keys.D);
                step(Input.Keys.D, Input.Keys.J);
                until(() -> body().x > 176, Input.Keys.D);
            }
            case HUMMOCK -> { trial(TRIAL_HUMMOCK); stand(232, level.ground.fallingPlatforms.get(0).getY()); }
            case CRUST -> { trial(TRIAL_CRUST); until(() -> body().x >= 210, Input.Keys.D); }
            case FOOTBRIDGE -> { fern(); stand(192, BANK); }
            case LOG -> {
                fern();
                SunkenLog log = (SunkenLog) level.ground.escalators.get(0);
                log.command();
                log.begin();
                until(log::afloat);
                stand(log.centerX(), log.getY());
                for (int i = 0; i < 30; i++) step();
                assertSame(log, level.player.currentEscalator(), "it carries him");
                until(this::taken, Input.Keys.A);
            }
        }
        h.sounds.clear();
        if (way == Way.LOG) return;
        until(this::taken);
    }

    private void fern() {
        level = h.room("swamp-1", "swamp-fern");
        level.objects.removeIf(o -> o instanceof Enemy<?> || o instanceof FallingStone);
    }

    /** One death by every way, whatever he presses: he comes up once, never out of it, and is gone from sight before the picture is dark. */
    @ParameterizedTest @EnumSource(Way.class)
    void itTakesHimByEveryWayInAndNoKeyFreesHim(Way way) {
        goIn(way);
        Player hero = level.player;
        BogSurface water = hero.drowning().water();
        assertTrue(hero.isGotHit() && water.drowns(), "he is lost at once");
        assertEquals(SURFACE, water.getY());
        assertEquals(Drowning.CAUGHT_DEPTH, feet() - SURFACE, Drowning.CAUGHT_DEPTH + 9, "taken at the surface, a fast fall a frame deeper");
        int[][] keys = {{Input.Keys.J, Input.Keys.D}, {Input.Keys.W}, {Input.Keys.J, Input.Keys.A}, {Input.Keys.K}, {}};
        float highest = Float.MAX_VALUE, deepest = 0;
        for (int i = 1; i <= Drowning.GONE / STEP + 2; i++) {
            step(keys[i % keys.length]);
            if (hero.drowning().clock() > Drowning.STOPPED) highest = Math.min(highest, feet() - SURFACE);
            deepest = Math.max(deepest, feet() - SURFACE);
            Rectangle b = body();
            assertTrue(feet() > SURFACE, "his feet never leave it");
            assertTrue(b.x >= water.getX() && b.x + b.width <= water.getX() + water.getWidth(), "nor does he: " + b);
            assertTrue(level.ground.collisionBlocks.stream().noneMatch(c -> !c.isQuickSand() && b.overlaps(new Rectangle(c.getX(), c.getY(), c.getWidth(), c.getHeight()))), "and he goes through no bank: " + b);
        }
        assertEquals(17, highest, 1, "he comes up to the chest");
        assertEquals(46, deepest, .1f, "the water is over his raised hand");
        assertTrue(hero.drowning().under());
    }

    /** One low sound of its own, and not the blow's. */
    @Test void itIsHeardOnceAndInItsOwnVoice() {
        trial(TRIAL_MIRE);
        stand(192, BANK);
        h.sounds.clear();
        for (int i = 0; i < 90; i++) step();
        assertEquals(1, h.sounds.stream().filter(BlackWater.SOUND::equals).count(), h.sounds.toString());
        assertFalse(h.sounds.contains("hit"), h.sounds.toString());
    }

    /** The splash, and bubbles after he is gone. */
    @Test void itSplashesAndGivesUpBubblesWhereHeWent() {
        trial(TRIAL_MIRE);
        stand(192, BANK);
        int still = level.fx.environment.grit().count();
        until(this::taken);
        assertTrue(level.fx.environment.grit().count() >= still + 8, "drops");
        until(() -> level.player.drowning().under());
        for (int i = 0; i < 2; i++) step();
        int gone = level.fx.environment.grit().count();
        for (int i = 0; i < 12; i++) step();
        assertTrue(level.fx.environment.grit().count() > gone, "bubbles");
    }

    /** What is drawn: he in the drowning row, the splash over the rings as he goes in, rings alone while he struggles and after he is gone. */
    @Test void heIsDrawnDrowningInASplashAndRings() {
        goIn(Way.FOOTBRIDGE);
        int[] draws = {0};
        Batch drawn = (Batch) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Batch.class}, (p, method, args) -> { if (method.getName().equals("draw")) draws[0]++; return null; });
        GridPoint2 cell = new GridPoint2();
        Vector2 grip = new Vector2();
        int splashes = 0, struggling = 0, gone = 0;
        while (level.player.drowning().clock() < Drowning.GONE + .3f) {
            level.player.currentCell(cell);
            assertEquals(DROWN_ROW, cell.y);
            level.player.heldObjectGrip(grip);
            assertTrue(Math.abs(grip.y - body().y) < 20, "a carried thing stays in his hand: " + grip);
            if (level.player.drowning().clock() < Drowning.STOPPED) assertTrue(grip.y < body().y, "and is flung up with it");
            draws[0] = 0;
            level.blackWater.render(drawn);
            if (level.player.drowning().under()) gone += draws[0]; else if (draws[0] == 2) splashes++; else struggling += draws[0];
            step();
        }
        assertTrue(splashes > 10 && struggling > 10 && gone > 10, splashes + ", " + struggling + ", " + gone);
    }

    /** A leap ends in it: at a run's speed he drifts on a little and stops, where the brake's absence would carry him 64 px. */
    @Test void theWaterBrakesHisWayAlongIt() {
        fern();
        stand(560, SURFACE - 2);
        until(this::taken, Input.Keys.D);
        float run = level.player.velocity.x;
        assertTrue(run > 100, "he comes in at a run: " + run);
        float from = body().x;
        while (!level.player.drowning().under()) step();
        assertEquals(run / 12, body().x - from, 3, "his drift");
    }

    /** The lodge's water rises: he drowns at the same depths under a surface that moves. */
    @ParameterizedTest @ValueSource(floats = {-LIFT, LIFT})
    void itTakesHimAtASurfaceThatMoves(float speed) {
        trial(TRIAL_MIRE);
        BogSurface water = level.bogs.stream().filter(BogSurface::drowns).findFirst().orElseThrow();
        stand(192, BANK);
        for (int i = 0; i < MOST && !level.player.drowning().under(); i++) {
            water.position.y += speed * STEP;
            step();
            if (taken() && level.player.drowning().clock() >= Drowning.STOPPED)
                assertTrue(feet() - water.getY() >= 16.9f && feet() - water.getY() <= 46.1f, "depth " + (feet() - water.getY()));
        }
        assertEquals(46, feet() - water.getY(), .1f);
    }

    /** The mire is no black water: it holds him, and lets him go. */
    @Test void theMireDoesNotDrownHimAtItsSurface() {
        trial(TRIAL_MIRE);
        stand(380, BANK);
        for (int i = 0; i < 60; i++) step();
        assertFalse(taken() || level.player.isGotHit());
    }

    /** A post that went under does not lift itself through him. */
    @Test void theHummockStaysUnderWhileHeDrowns() {
        goIn(Way.HUMMOCK);
        Hummock post = (Hummock) level.ground.fallingPlatforms.get(0);
        while (!level.player.drowning().under()) { step(); assertEquals(SURFACE, post.getY(), 1); }
        assertEquals(SURFACE, post.getY());
    }

    @Test void whoCannotDieIsNotTaken() {
        trial(TRIAL_MIRE);
        h.invulnerable = true;
        stand(192, BANK);
        for (int i = 0; i < 20; i++) step();
        assertFalse(taken());
    }

    @Test void drowningAllocatesNothingPerFrame() {
        trial(TRIAL_MIRE);
        stand(192, BANK);
        until(this::taken);
        Player hero = level.player;
        Rectangle scratch = new Rectangle();
        NoopBatch batch = new NoopBatch();
        int[] most = {0};
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % 60 == 0) level.blackWater.clear(); // the next frame is his first in it again
            level.blackWater.update(hero, STEP);
            level.blackWater.taking(hero.hitboxBoundsInto(scratch));
            level.blackWater.render(batch);
            level.fx.environment.update(STEP);
            most[0] = Math.max(most[0], level.fx.environment.grit().count());
        });
        assertTrue(most[0] >= 8, "the scene must splash: " + most[0]);
        System.out.printf("ALLOCATION black water: %.1f B/frame (ceiling %.1f)%n", bytes, CEILING);
        assertTrue(bytes <= CEILING, "the black water allocates " + bytes + " B/frame");
    }
}
