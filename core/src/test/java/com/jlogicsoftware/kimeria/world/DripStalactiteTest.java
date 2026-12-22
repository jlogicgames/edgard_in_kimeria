package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.TrapWarnings;

import com.jlogicsoftware.kimeria.entity.objects.DripStalactite;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.DrawLog;
import com.jlogicsoftware.kimeria.testsupport.ExpectedWarnings;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The dripping stalactite (#1166, D313) through real Level updates with ordinary keys. Fixture drip-test.tmx: a 1024 px room,
 * ceiling underside y 48, floor top y 304, the stalactite at x 512 (its centre 520); it sees a hero within 224 px of it.
 */
class DripStalactiteTest {
    private static final float FLOOR = 304, CENTRE = 520, RUN = Player.MOVE_SPEED;
    private static final float[] RATES = {30, 60, 144};
    /** Frames at 60 fps after the drop leaves the tip on which the swing is pressed, so that the live blade meets it coming down. */
    private static final int SWING_FRAME = 15;

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() { harness.setUp(); harness.playSounds = true; }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    private static DripStalactite drip(Level level) {
        for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof DripStalactite d) return d;
        return null;
    }

    private Level level() { return harness.roomOf("drip-test", 0); }

    private void place(Level level, float cx) {
        level.player.position.set(cx - HeroBody.CENTRE, FLOOR - HeroBody.FEET);
        level.player.velocity().setZero();
        harness.held.clear();
    }

    private void frame(Level level, float dt) { level.update(dt); harness.pressed.clear(); }

    /** Runs right from {@code from} for {@code seconds}; {@code jumpAt}: when the jump goes down (negative: none); {@code stopOnShadow}: he lets go of the key for that long once the bead swells. True when he is hit. */
    private boolean run(Level level, float from, float fps, float seconds, float jumpAt, float stop) {
        float dt = 1 / fps, t = 0, stopped = 0;
        int jumpHold = 0;
        place(level, from);
        DripStalactite drip = drip(level);
        harness.held.add(Input.Keys.D);
        boolean swelled = false;
        while (t < seconds && !level.player.isGotHit()) {
            if (jumpAt >= 0 && t >= jumpAt) { jumpAt = -1; harness.held.add(Input.Keys.J); harness.pressed.add(Input.Keys.J); jumpHold = Math.round(.3f * fps); }
            if (jumpHold > 0 && --jumpHold == 0) harness.held.remove(Input.Keys.J);
            swelled |= drip.swelling();
            if (swelled && stopped < stop) { harness.held.remove(Input.Keys.D); stopped += dt; } else harness.held.add(Input.Keys.D);
            frame(level, dt);
            t += dt;
        }
        return level.player.isGotHit();
    }

    @Test void anEvenRunnerIsHitWhateverHisFrameRateAndWhenHeJumps() {
        for (float fps : RATES) {
            assertTrue(run(level(), 330, fps, 1.6f, -1, 0), "on the floor at " + fps);
            for (float jumpAt = 0; jumpAt < 1.2f; jumpAt += .1f) assertTrue(run(level(), 330, fps, 1.6f, jumpAt, 0), "jumping at " + jumpAt + " s, " + fps + " fps");
        }
    }

    @Test void aStopOfAThirdOfASecondIsMissed() {
        for (float fps : RATES) assertFalse(run(level(), 330, fps, 1.3f, -1, .3f), "at " + fps);
    }

    @Test void aStandingHeroIsNeverDrippedOnAndOneOutOfSightNeither() {
        Level level = level();
        place(level, CENTRE - 100);
        for (int f = 0; f < 600; f++) frame(level, HeadlessLevelHarness.STEP);
        assertFalse(drip(level).swelling());
        assertTrue(harness.sounds.isEmpty(), harness.sounds.toString());
        Level far = level();
        assertFalse(run(far, 100, 60, .5f, -1, 0));
        assertFalse(drip(far).swelling(), "more than 224 px away");
    }

    @Test void itSwellsForTheSharedWarningThenDripsAndGathersAgain() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            var field = TrapWarnings.class.getDeclaredField("longer");
            field.setAccessible(true);
            field.setBoolean(harness.game().trapWarnings(), longer);
            harness.sounds.clear();
            Level level = level();
            DripStalactite drip = drip(level);
            place(level, 330);
            harness.held.add(Input.Keys.D);
            frame(level, HeadlessLevelHarness.STEP);
            int frames = 0;
            while (!drip.swelling() && frames++ < 10) frame(level, HeadlessLevelHarness.STEP);
            assertTrue(drip.swelling());
            assertTrue(drip.drip().shadowOn(), "the shadow shows from the commit");
            assertEquals(FLOOR, drip.drip().spotY(), .01f);
            frames = 0;
            while (drip.swelling()) { frame(level, HeadlessLevelHarness.STEP); frames++; }
            assertEquals(ExpectedWarnings.of(TrapWarnings.DEFAULT_WARNING_SECONDS, longer), frames * HeadlessLevelHarness.STEP, HeadlessLevelHarness.STEP * 1.5f);
            assertEquals(List.of(longer ? "drip_swell_long" : "drip_swell", "drip_run"), harness.sounds);
            assertEquals(DripStalactite.RELOAD_SECONDS, drip.reloadLeft(), .001f);
            harness.held.clear();
            for (int f = 0; f < 90; f++) frame(level, HeadlessLevelHarness.STEP);
            assertEquals("drip_splash", harness.sounds.get(harness.sounds.size() - 1), "heard hit or miss (D93)");
        }
    }

    @Test void aSwordSwingCutsTheFallingDrop() {
        Level level = level();
        DripStalactite drip = drip(level);
        place(level, 330);
        harness.held.add(Input.Keys.D);
        for (int f = 0; f < 60 && !drip.drip().active(); f++) frame(level, HeadlessLevelHarness.STEP);
        harness.held.clear();
        float spot = drip.drip().spotX();
        for (int f = 0; f < 60 && drip.drip().active(); f++) {
            place(level, spot - 20);
            if (f == SWING_FRAME) harness.pressed.add(Input.Keys.K);
            frame(level, HeadlessLevelHarness.STEP);
        }
        assertFalse(level.player.isGotHit());
        assertFalse(drip.drip().busy(), "cut: no splash is left");
        assertTrue(drip.drip().y() < FLOOR - 12, "cut in the air, at " + drip.drip().y());
    }

    /** The stain's draws of one render. */
    private static List<float[]> stains(DripStalactite drip) {
        DrawLog log = new DrawLog();
        drip.render(log);
        return log.drawsOf("trap-drip-stain");
    }

    @Test void aDropStainsTheFloorItLandsOnAndOnlyWhileThatFloorStands() {
        Level level = level();
        DripStalactite drip = drip(level);
        place(level, 330);
        harness.held.add(Input.Keys.D);
        for (int f = 0; f < 60 && !drip.drip().active(); f++) frame(level, HeadlessLevelHarness.STEP);
        harness.held.clear();
        assertTrue(stains(drip).isEmpty(), "nothing before it lands");
        for (int f = 0; f < 60 && drip.drip().active(); f++) frame(level, HeadlessLevelHarness.STEP);
        assertEquals(1, stains(drip).size());
        level.ground.collisionBlocks.clear();
        assertTrue(stains(drip).isEmpty(), "the floor is gone");
    }

    @Test void aDropThatEndsOnTheHeroInTheAirStainsNothing() {
        Level level = level();
        DripStalactite drip = drip(level);
        place(level, 330);
        harness.held.add(Input.Keys.D);
        for (int f = 0; f < 60 && !drip.drip().active(); f++) frame(level, HeadlessLevelHarness.STEP);
        harness.held.clear();
        float spot = drip.drip().spotX();
        for (int f = 0; f < 60 && drip.drip().active(); f++) {
            level.player.position.set(spot - HeroBody.CENTRE, FLOOR - 60 - HeroBody.FEET);
            level.player.velocity().setZero();
            frame(level, HeadlessLevelHarness.STEP);
        }
        assertTrue(level.player.isGotHit());
        assertTrue(stains(drip).isEmpty());
    }

    @Test void aWallBetweenTheTipAndARunnerHidesHim() {
        Level level = harness.roomOf("drip-wall-test", 0);
        assertFalse(run(level, 330, 60, .4f, -1, 0));
        assertFalse(drip(level).swelling());
    }

    @Test void theGroundRulesFailAtLoad() {
        Rectangle room = new Rectangle(0, 0, 1024, 368);
        List<Rectangle> solids = List.of(new Rectangle(0, 0, 1024, 48), new Rectangle(0, 304, 1024, 64));
        assertNull(DripStalactite.problem(512, 48, 16, 24, solids, room, Map.of()));
        assertTrue(DripStalactite.problem(512, 48, 16, 16, solids, room, Map.of()).contains("16x24"));
        assertTrue(DripStalactite.problem(512, 80, 16, 24, solids, room, Map.of()).contains("ceiling"));
        assertTrue(DripStalactite.problem(512, 48, 16, 24, List.of(new Rectangle(0, 0, 1024, 48), new Rectangle(600, 48, 16, 40)), room, Map.of()).contains("solid in"));
        assertTrue(DripStalactite.problem(512, 48, 16, 24, solids, room, Map.of("entrance", new Rectangle(400, 272, 14, 28))).contains("sees the entrance"));
    }

}
