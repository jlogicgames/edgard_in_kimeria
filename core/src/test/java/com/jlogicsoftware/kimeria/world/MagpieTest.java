package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.objects.GroundShadow;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.items.Fireball;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.ExpectedWarnings;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The forest magpie (#949, D221), driven headlessly through real Level updates with ordinary keyboard controls.
 *
 * <p>Fixture magpie-test.tmx: room 1024 wide, floor top y 320, the hero enters at x 64 (body x 81..95, far out of sight); the magpie
 * sits at x 512, y 136 (frame 32x24, so its feet line is y 160, 160 px over the floor), trunk on the left, body x 521..541, its
 * centre x 531 and its beak, facing right, at x 542, y 145. It sees a hero whose centre is within 224 px of x 531, that is x 307 to
 * 755. magpie-pit.tmx has a 64 px pit at x 640..704; magpie-wall.tmx a wall at x 600..616 from y 200 to the floor. The hero's body
 * is 14x28 (D166) and runs at 129 px/s.
 */
class MagpieTest {
    private static final float FLOOR = 320, PERCH_FEET = 160, CENTRE = 531, SIGHT = 224, RUN = Player.MOVE_SPEED;
    private static final float[] RATES = {30, 60, 144};

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() { harness.setUp(); harness.playSounds = true; }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    private Level level(String map) { return harness.roomOf(map, 0); }

    private static Magpie magpie(Level level) {
        for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof Magpie m) return m;
        return null;
    }

    private static boolean alive(Level level) { return !level.player.isGotHit(); }

    private void setLonger(boolean longer) throws Exception {
        var field = TrapWarnings.class.getDeclaredField("longer");
        field.setAccessible(true);
        field.setBoolean(harness.game().trapWarnings(), longer);
    }

    /** Stands the hero, body centre at {@code cx}, on the floor, still. */
    private void place(Level level, float cx) {
        level.player.position.set(cx - HeroBody.CENTRE, FLOOR - 48);
        level.player.velocity().setZero();
        harness.held.clear();
    }

    private void frame(Level level, float dt) { level.update(dt); harness.pressed.clear(); }
    private void frame(Level level) { frame(level, HeadlessLevelHarness.STEP); }

    private float heroCx(Level level) { return level.player.position.x + HeroBody.CENTRE; }

    /** A scripted run: the hero starts on the floor at {@code startCx} and holds a direction; {@code jumpAt} is the second the jump key goes down (negative: no jump). */
    private final class Run {
        final Level level;
        final Magpie magpie;
        final float dt;
        final boolean right;
        float t, jumpAt = -1;
        int jumpHold;
        boolean hit, commitSeen;
        float commitTime = -1, spotX, spotY, heroAtLanding = Float.NaN, landingTime = -1;
        boolean shadowSeen, shadowGoneAfterLanding;

        Run(String map, float startCx, boolean right, float fps, float jumpAt) {
            level = level(map);
            magpie = magpie(level);
            dt = 1f / fps;
            this.right = right;
            this.jumpAt = jumpAt;
            place(level, startCx);
            level.player.facingRight = right;
            harness.held.add(right ? Input.Keys.D : Input.Keys.A);
        }

        /** One step; the hero's keys are the caller's. */
        void step() {
            if (jumpAt >= 0 && jumpHold == 0 && t >= jumpAt) { jumpAt = -1; harness.held.add(Input.Keys.J); harness.pressed.add(Input.Keys.J); jumpHold = Math.round(.3f / dt); }
            if (jumpHold > 0 && --jumpHold == 0) harness.held.remove(Input.Keys.J);
            boolean coneBefore = magpie.coneActive();
            frame(level, dt);
            t += dt;
            if (!commitSeen && magpie.state() == Magpie.State.WINDUP) { commitSeen = true; commitTime = t; spotX = magpie.spotX(); spotY = magpie.spotY(); }
            if (magpie.shadowOn()) shadowSeen = true;
            if (coneBefore && !magpie.coneActive() && landingTime < 0) { landingTime = t; heroAtLanding = heroCx(level); }
            if (level.player.isGotHit()) hit = true;
        }

        void until(float seconds) { while (t < seconds && !hit) step(); }
    }

    // ---- the perch, the sight, the notice -------------------------------------------------------------------------------

    @Test void noMagpieLivesInACaveAndNoneHasAPerchProperty() {
        assertNull(Magpie.perchProblem("", false));
        assertTrue(Magpie.perchProblem("", true).contains("does not live in a cave"));
        assertTrue(Magpie.perchProblem("rock", false).contains("perch property"));
    }

    @Test void itPlaysWithItsConeOnItsBoughSilentlyAndNeverLeavesIt() {
        Level level = level("magpie-test");
        Magpie m = magpie(level);
        place(level, 100);
        float x = m.position.x, y = m.position.y;
        for (int f = 0; f < 60 * 12; f++) {
            frame(level);
            assertEquals(Magpie.State.PLAY, m.state());
        }
        assertEquals(x, m.position.x, 0);
        assertEquals(y, m.position.y, 0, "gravity is ignored while it perches");
        assertEquals(PERCH_FEET, m.floorY(), .01f);
        assertTrue(harness.sounds.isEmpty(), "a calm magpie is silent");
        assertTrue(alive(level));
    }

    @Test void itSeesTheHeroWithinItsRangeEitherWayAndNoticesInBodyLanguage() {
        for (float side : new float[]{-1, 1}) {
            for (float d : new float[]{SIGHT - 2, SIGHT + 2}) {
                Level level = level("magpie-test");
                Magpie m = magpie(level);
                place(level, CENTRE + side * d);
                for (int f = 0; f < 10; f++) frame(level);
                boolean seen = d < SIGHT;
                assertEquals(seen ? Magpie.State.NOTICE : Magpie.State.PLAY, m.state(), "distance " + side * d);
                assertEquals(seen ? List.of("magpie_notice") : List.of(), harness.sounds, "its own call, no shared alert sound");
                harness.sounds.clear();
            }
        }
        Level level = level("magpie-test");
        Magpie m = magpie(level);
        place(level, CENTRE - 100);
        frame(level);
        assertEquals(Magpie.State.NOTICE, m.state());
        assertFalse(m.facingRight, "it turns to face the hero, who is on its left");
        int frames = 1;
        while (m.state() == Magpie.State.NOTICE && frames < 60) { frame(level); frames++; }
        assertEquals(Magpie.NOTICE_TOTAL, frames * HeadlessLevelHarness.STEP, HeadlessLevelHarness.STEP * 1.5f, "the notice lasts 0.5 s");
        assertEquals(Magpie.State.AIM, m.state());
    }

    @Test void aHeroAboveItsBandOrBehindAWallIsNotSeen() {
        Level level = level("magpie-test");
        Magpie m = magpie(level);
        place(level, CENTRE - 100);
        level.player.position.y = PERCH_FEET - Magpie.SIGHT_ABOVE - 8 - 48;   // feet 32 px over the bird's feet line: above the band
        for (int f = 0; f < 5; f++) { level.player.position.y = PERCH_FEET - Magpie.SIGHT_ABOVE - 8 - 48; level.player.velocity().setZero(); frame(level); }
        assertEquals(Magpie.State.PLAY, m.state(), "above the band");
        Level wall = level("magpie-wall");
        Magpie w = magpie(wall);
        place(wall, 700);
        for (int f = 0; f < 30; f++) frame(wall);
        assertEquals(Magpie.State.PLAY, w.state(), "the wall cuts the line from its beak");
        place(wall, 560);
        for (int f = 0; f < 5; f++) frame(wall);
        assertEquals(Magpie.State.NOTICE, w.state(), "the same distance on its own side of the wall is seen");
    }

    @Test void standingStillItNeverThrowsAndLosesTheHeroOnceHeIsGone() {
        Level level = level("magpie-test");
        Magpie m = magpie(level);
        place(level, CENTRE - 120);
        for (int f = 0; f < 60 * 20; f++) {
            frame(level);
            assertTrue(m.state() == Magpie.State.NOTICE || m.state() == Magpie.State.AIM, m.state().toString());
        }
        assertFalse(m.coneActive());
        assertFalse(m.shadowOn());
        assertEquals(List.of("magpie_notice"), harness.sounds, "it only plays with its cone");
        assertTrue(alive(level));
        place(level, 100);
        int frames = 0;
        while (m.state() != Magpie.State.PLAY && frames < 60 * 3) { frame(level); frames++; }
        assertEquals(Magpie.LOSE_SECONDS, frames * HeadlessLevelHarness.STEP, HeadlessLevelHarness.STEP * 2, "lost after 1.5 s out of sight");
    }

    @Test void touchingTheBirdIsHarmlessAndAHeroOnItsBoughSideIsNotKilled() {
        Level level = level("magpie-test");
        Magpie m = magpie(level);
        Rectangle body = m.hitboxBounds();
        level.player.position.set(body.x - HeroBody.RIGHT + 4, body.y + body.height - 48);   // the hero's body overlaps the bird's
        level.player.velocity().setZero();
        for (int f = 0; f < 60; f++) { level.player.position.y = body.y + body.height - 48; level.player.velocity().setZero(); frame(level); }
        assertTrue(alive(level), "touch is harmless: only the cone kills");
        assertFalse(m.isDefeated());
    }

    // ---- the wind-up, the spot, the shadow -------------------------------------------------------------------------------

    @Test void itWindsUpForTheSharedWarningShowsTheShadowAtTheSpotAndThrows() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            harness.sounds.clear();
            Run run = new Run("magpie-test", 330, true, 60, -1);
            Magpie m = run.magpie;
            run.until(.9f);
            assertTrue(run.commitSeen, "a hero moving along is committed to");
            assertEquals(ExpectedWarnings.of(TrapWarnings.DEFAULT_WARNING_SECONDS, longer), m.warningTotal(), 1e-6f);
            assertTrue(harness.sounds.contains(longer ? "magpie_windup_long" : "magpie_windup"), harness.sounds.toString());
            assertTrue(run.shadowSeen, "the shadow grows on the floor from the commit");
            assertEquals(FLOOR, run.spotY, .01f, "on the floor");
            assertFalse(m.facingRight, "facing the hero, who runs in from its left");
            // the spot: his centre at the commit plus his speed times the base warning and the flight, a little short of it
            float expected = run.spotX;
            assertEquals(heroAtCommit(run) + RUN * (TrapWarnings.DEFAULT_WARNING_SECONDS + Magpie.FLIGHT_SECONDS) + Magpie.SPOT_LEAD, expected, .5f,
                "the spot is worked out from his speed with the base warning, assist or not (D220)");
        }
    }

    /** The hero's centre on the commit frame, replayed: the runner is at an even 129 px/s from his start. */
    private float heroAtCommit(Run run) { return 330 + RUN * (run.commitTime - run.dt); }

    @Test void theConeLandsOnTheSpotTheWarningPlusTheFlightAfterTheCommitAndBurstsHitOrMiss() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            harness.sounds.clear();
            Run run = new Run("magpie-test", 330, true, 60, -1);
            Magpie m = run.magpie;
            boolean stopped = false;
            while (run.t < 4 && !run.hit && run.landingTime < 0) {
                run.step();
                if (run.shadowSeen && !stopped) { stopped = true; harness.held.clear(); }   // he stops once the shadow shows
            }
            assertTrue(alive(run.level), "a hero who stops when the shadow shows is missed");
            float warning = ExpectedWarnings.of(TrapWarnings.DEFAULT_WARNING_SECONDS, longer);
            assertEquals(warning + Magpie.FLIGHT_SECONDS, run.landingTime - run.commitTime, 2 * run.dt, "the cone lands the warning plus 0.6 s after the commit");
            assertTrue(harness.sounds.contains("magpie_throw"));
            assertTrue(harness.sounds.contains("magpie_burst"), "seen and heard on a miss (D93)");
            assertTrue(run.level.fx.magpie.hard().count() > 0, "scales and sparks");
            assertFalse(m.shadowOn(), "the shadow is gone with the cone");
            assertTrue(m.burstActive() || run.level.fx.magpie.soft().count() > 0);
        }
    }

    /** The cone's flight is one parabola (#1287): even along x, a steady fall, from the beak to the spot in {@link Magpie#FLIGHT_SECONDS}, whatever the distance and the drop. */
    @Test void theConeFliesOneParabolaFromTheBeakToTheSpot() {
        float fromX = 100, fromY = 145, dt = Magpie.FLIGHT_SECONDS / 24;
        float[] a = new float[2], b = new float[2], c = new float[2];
        for (float throwBy : new float[]{-340, -60, 0, 60, 340}) for (float surface : new float[]{256, 320, 360}) {
            float spot = fromX + throwBy;
            Magpie.conePath(fromX, fromY, spot, surface, 0, a);
            assertEquals(fromX, a[0], .01f);
            assertEquals(fromY, a[1], .01f);
            Magpie.conePath(fromX, fromY, spot, surface, Magpie.FLIGHT_SECONDS, a);
            assertEquals(spot, a[0], .01f, "on the spot");
            assertEquals(surface - Magpie.CONE_DRAW / 2, a[1], .01f, "lying on the surface");
            for (int i = 1; i < 24; i++) {
                Magpie.conePath(fromX, fromY, spot, surface, (i - 1) * dt, a);
                Magpie.conePath(fromX, fromY, spot, surface, i * dt, b);
                Magpie.conePath(fromX, fromY, spot, surface, (i + 1) * dt, c);
                assertEquals(throwBy / 24, c[0] - b[0], .01f, "even along x");
                assertEquals(Magpie.CONE_GRAVITY * dt * dt, c[1] - 2 * b[1] + a[1], .01f, "a steady fall");
            }
        }
        float top = fromY;
        for (float t = 0; t <= Magpie.FLIGHT_SECONDS; t += .001f) { Magpie.conePath(fromX, fromY, fromX, FLOOR, t, a); top = Math.min(top, a[1]); }
        assertEquals(LOB_RISE, fromY - top, .5f, "how high it is lobbed over the beak, the floor 160 px under the bird");
    }

    private static final float LOB_RISE = 88.2f;

    /** The same in the real level: frame after frame the flying cone lies on that parabola, thrown near and far. */
    @Test void theConeInTheLevelFollowsTheParabola() {
        for (float start : new float[]{330, 600}) {
            Run run = new Run("magpie-test", start, true, 60, -1);
            while (!run.magpie.coneActive()) run.step();
            harness.held.clear();
            float fromX = run.magpie.beakX(), fromY = run.magpie.beakY();
            float[] at = new float[2];
            int frames = 0;
            while (run.magpie.coneActive()) {
                float t = (run.magpie.coneX() - fromX) / (run.spotX - fromX) * Magpie.FLIGHT_SECONDS;
                Magpie.conePath(fromX, fromY, run.spotX, run.spotY, t, at);
                assertEquals(at[1], run.magpie.coneY(), .5f, "start " + start + ", at " + t + " s");
                frames++;
                run.step();
            }
            assertTrue(frames > 30, "seen all the way: " + frames + " frames");
        }
    }

    // ---- the answers -----------------------------------------------------------------------------------------------------

    /** Every start offset, both ways, three frame rates and a jump at every phase: an even runner thrown at from close by is hit, however he moves (from far off a jump can save him, #1287). */
    @Test void anEvenRunnerIsHitWhateverHeDoes() {
        int runs = 0;
        for (boolean right : new boolean[]{true, false}) {
            for (float fps : RATES) {
                for (float offset = 0; offset < 6; offset += 1.5f) {
                    float start = right ? 330 + offset : 732 - offset;
                    for (float jump = -1; jump < 1.6f; jump += jump < 0 ? 1 : 1 / 60f) {
                        Run run = new Run("magpie-test", start, right, fps, jump < 0 ? -1 : jump);
                        run.until(3);
                        assertTrue(run.hit, "right " + right + ", " + fps + " fps, start " + start + ", jump at " + jump + " s: an even runner is hit");
                        assertTrue(run.commitSeen);
                        runs++;
                    }
                }
            }
        }
        System.out.println("Magpie even runner: " + runs + " runs, all hit");
    }

    @Test void aHeroWhoStopsOnceTheShadowShowsIsNeverHit() {
        for (boolean right : new boolean[]{true, false}) for (float fps : RATES) for (float wait = 0; wait <= 0.7f; wait += .1f) {
            Run run = new Run("magpie-test", right ? 330 : 732, right, fps, -1);
            float shown = -1;
            while (run.t < 6 && !run.hit) {
                run.step();
                if (run.shadowSeen && shown < 0) shown = run.t;
                if (shown >= 0 && run.t >= shown + wait) harness.held.clear();
            }
            assertFalse(run.hit, "stops " + wait + " s after the shadow showed (right " + right + ", " + fps + " fps)");
            assertTrue(run.landingTime > 0, "the cone fell and burst");
        }
    }

    /** The bird ahead of him and behind him, near and up to 340 px away (#1287): whoever stops or turns back within 0.7 s of the shadow is missed by the slanting cone. */
    @Test void aHeroWhoStopsOrTurnsBackIsMissedFromNearAndFar() {
        float farthestAhead = 0, farthestBehind = 0;
        for (boolean right : new boolean[]{true, false}) for (float fps : RATES) for (boolean turns : new boolean[]{false, true}) {
            for (float start = 320; start <= 740; start += 30) for (float wait = 0; wait < .75f; wait += .1f) {
                Run run = awareRun(start, right, fps);
                float shown = -1;
                while (run.t < 4 && !run.hit && run.landingTime < 0) {
                    run.step();
                    if (run.shadowSeen && shown < 0) shown = run.t;
                    if (shown >= 0 && run.t >= shown + wait) { harness.held.clear(); if (turns) harness.held.add(right ? Input.Keys.A : Input.Keys.D); }
                }
                for (float after = 0; after < .2f; after += run.dt) run.step();   // the burst
                assertFalse(run.hit, (turns ? "turns" : "stops") + " " + wait + " s after the shadow showed, start " + start + ", right " + right + ", " + fps + " fps");
                assertTrue(run.landingTime > 0, "the cone fell");
                float way = (run.spotX - run.magpie.beakX()) * (right ? 1 : -1);
                farthestBehind = Math.max(farthestBehind, way);
                farthestAhead = Math.max(farthestAhead, -way);
            }
        }
        assertTrue(farthestBehind > 300, "thrown after him from far behind: " + farthestBehind);
        assertTrue(farthestAhead > 60, "and from in front of him: " + farthestAhead);
    }

    /** The bird has noticed him standing; then he sets off, and it throws at once, wherever he is in its sight. */
    private Run awareRun(float start, boolean right, float fps) {
        Run run = new Run("magpie-test", start, right, fps, -1);
        harness.held.clear();
        while (run.magpie.state() != Magpie.State.AIM) run.step();
        harness.held.add(right ? Input.Keys.D : Input.Keys.A);
        return run;
    }

    /** A hero in the air lets go of his direction within 0.4 s of the shadow: he is missed too (#1287). Later than that a cone from far off may meet him up there. */
    @Test void aHeroWhoStopsInTheAirInTimeIsMissed() {
        for (boolean right : new boolean[]{true, false}) for (float start = 330; start <= 730; start += 40) {
            Run first = new Run("magpie-test", start, right, 60, -1);
            while (!first.commitSeen) first.step();
            for (float jump = -.3f; jump < .9f; jump += .1f) for (float wait = 0; wait < .45f; wait += .1f) {
                Run run = new Run("magpie-test", start, right, 60, Math.max(0, first.commitTime + jump));
                while (run.t < 4 && !run.hit && run.landingTime < 0) {
                    run.step();
                    if (run.t >= first.commitTime + wait) { harness.held.remove(Input.Keys.D); harness.held.remove(Input.Keys.A); }
                }
                for (int f = 0; f < 12 && !run.hit; f++) run.step();
                assertFalse(run.hit, "start " + start + ", right " + right + ", jumps " + jump + " s and lets go " + wait + " s after the shadow showed");
            }
        }
    }

    /** A runner who keeps to the floor is hit from any distance (#1287); only a jump can carry him over a cone that comes from far. */
    @Test void anEvenRunnerOnTheFloorIsHitFromAnyDistance() {
        for (boolean right : new boolean[]{true, false}) for (float fps : RATES) for (float start = 320; start <= 730; start += 10) {
            Run run = new Run("magpie-test", right ? start : 1062 - start, right, fps, -1);
            run.until(3);
            assertTrue(run.hit, "right " + right + ", " + fps + " fps, start " + start);
        }
    }

    /** Thrown at from less than {@link #SLANT} px along, a jump saves nobody (#1287): the lob comes down steeply enough. */
    @Test void aJumpDoesNotSaveAnEvenRunnerFromANearThrow() {
        int near = 0;
        for (boolean right : new boolean[]{true, false}) for (float start = 320; start <= 520; start += 20) for (float jump = 0; jump < 1.6f; jump += .05f) {
            Run run = new Run("magpie-test", right ? start : 1062 - start, right, 60, jump);
            while (!run.commitSeen) run.step();
            if (Math.abs(run.spotX - run.magpie.beakX()) >= SLANT) continue;
            near++;
            run.until(3);
            assertTrue(run.hit, "right " + right + ", start " + start + ", jump at " + jump + " s, thrown " + (run.spotX - run.magpie.beakX()) + " px");
        }
        assertTrue(near > 400, "throws looked at: " + near);
    }

    private static final float SLANT = 140;

    /** The window: the burst reaches 16 px from the spot, and the spot is 3 px short of where an even runner will be. */
    @Test void aHeroWhoStopsTooLateIsCaughtByTheBurst() {
        Run run = new Run("magpie-test", 330, true, 60, -1);
        float shown = -1;
        while (run.t < 6 && !run.hit) {
            run.step();
            if (run.shadowSeen && shown < 0) shown = run.t;
            if (shown >= 0 && run.t >= shown + .9f) harness.held.clear();
        }
        assertTrue(run.hit, "stopping 0.9 s after the shadow showed leaves him about 10 px short of its middle: the burst reaches 16");
    }

    @Test void aHeroWhoTurnsBackOnceTheShadowShowsIsNeverHit() {
        for (boolean right : new boolean[]{true, false}) for (float fps : RATES) {
            Run run = new Run("magpie-test", right ? 330 : 732, right, fps, -1);
            boolean turned = false;
            while (run.t < 2.4f && !run.hit) {
                run.step();
                if (run.shadowSeen && !turned) { turned = true; harness.held.clear(); harness.held.add(right ? Input.Keys.A : Input.Keys.D); }
                if (run.landingTime > 0 && run.t > run.landingTime + .5f) harness.held.clear();   // out of its reload's way
            }
            assertFalse(run.hit, "turns back (right " + right + ", " + fps + " fps)");
            assertTrue(run.landingTime > 0);
        }
    }

    @Test void withTheLongerWarningsAssistTheConeLandsBehindAnEvenRunner() throws Exception {
        setLonger(true);
        for (boolean right : new boolean[]{true, false}) for (float fps : RATES) {
            Run run = new Run("magpie-test", right ? 330 : 732, right, fps, -1);
            while (run.t < 4 && run.landingTime < 0 && !run.hit) run.step();
            assertFalse(run.hit, "right " + right + ", " + fps + " fps");
            float ahead = (heroAtLandingOf(run) - run.spotX) * (right ? 1 : -1);
            assertEquals(RUN * (TrapWarnings.longestDuration(TrapWarnings.DEFAULT_WARNING_SECONDS) - TrapWarnings.DEFAULT_WARNING_SECONDS) - Magpie.SPOT_LEAD, ahead, 2 * RUN * run.dt + 2f,
                "he is 0.4 s of running past the spot when the cone lands");
        }
    }

    private float heroAtLandingOf(Run run) { return run.heroAtLanding; }

    @Test void theBurstIsLethalOnlyNearTheSpot() {
        float[][] cases = {{0, 1}, {8, 1}, {14, 1}, {-14, 1}, {19, 0}, {-19, 0}, {40, 0}};
        for (float[] c : cases) {
            Run run = new Run("magpie-test", 330, true, 60, -1);
            while (!run.commitSeen) run.step();
            harness.held.clear();
            float at = run.spotX + c[0];
            for (int f = 0; f < 60 * 3 && !run.hit && run.landingTime < 0; f++) { place(run.level, at); run.step(); }
            for (int f = 0; f < 30 && !run.hit; f++) { place(run.level, at); run.step(); }
            assertEquals(c[1] == 1, run.hit, "standing " + c[0] + " px from the spot");
        }
    }

    @Test void afterTheThrowItReloadsForTwoSecondsHarmlesslyThenWindsUpAgain() {
        Run run = new Run("magpie-test", 330, true, 60, -1);
        Magpie m = run.magpie;
        boolean stopped = false;
        float throwAt = -1, nextCommit = -1;
        while (run.t < 8 && !run.hit && nextCommit < 0) {
            run.step();
            if (run.shadowSeen && !stopped) { stopped = true; harness.held.clear(); }
            if (m.coneActive() && throwAt < 0) throwAt = run.t;
            if (run.landingTime > 0 && run.t > run.landingTime + .2f && stopped && harness.held.isEmpty()) harness.held.add(Input.Keys.D);   // he runs on again
            if (throwAt >= 0 && run.t > throwAt + .3f && m.state() == Magpie.State.WINDUP) nextCommit = run.t;
        }
        assertFalse(run.hit);
        assertTrue(nextCommit > 0, "it throws again");
        assertEquals(Magpie.RELOAD_SECONDS, nextCommit - throwAt, .25f, "no second wind-up inside the reload");
    }

    // ---- the pit ----------------------------------------------------------------------------------------------------------

    @Test void aSpotOverAPitMovesToTheNearestLipAFewPxOntoTheFloor() {
        Run run = new Run("magpie-pit", 470, true, 60, -1);
        while (!run.commitSeen) run.step();
        // the runner's centre at the commit is about 534: he would land at about 657, inside the pit x 640..704, nearer its left lip
        assertTrue(470 + RUN * (run.commitTime + TrapWarnings.DEFAULT_WARNING_SECONDS + Magpie.FLIGHT_SECONDS) > 640, "the plain spot is over the pit");
        assertTrue(run.spotX < 640 && run.spotX >= 640 - 2 * Magpie.LIP_INSET, "the nearest lip is the left one, " + run.spotX + " px");
        assertEquals(FLOOR, run.spotY, .01f);
        harness.held.clear();
        Run far = new Run("magpie-pit", 496, true, 60, -1);
        while (!far.commitSeen) far.step();
        // from about 560 he would land near 683: nearer the right lip
        assertTrue(far.spotX >= 704 && far.spotX <= 704 + 2 * Magpie.LIP_INSET + Magpie.LIP_STEP, "the nearest lip is the right one, " + far.spotX);
        assertEquals(FLOOR, far.spotY, .01f);
    }

    /** The shadow lies on floor only: at a lip it is cut at the edge, and on open floor it is whole; the spot does not move for it. */
    @Test void theShadowIsCutWhereTheFloorEnds() {
        Run left = new Run("magpie-pit", 470, true, 60, -1);
        while (!left.commitSeen) left.step();
        assertEquals(640, left.magpie.shadowTo(), 1f, "cut at the pit's left lip");
        assertEquals(left.spotX - Magpie.SHADOW_WIDTH / 2, left.magpie.shadowFrom(), .01f, "whole on the floor's side");
        NoopBatch batch = new NoopBatch();
        while (left.magpie.warningRemaining() > 0 || left.magpie.coneY() < FLOOR - 60) left.step();   // grown to nearly its full width
        left.magpie.render(batch);
        float drawn = batch.lastCroppedWidth(), part = left.magpie.shadowTo() - left.magpie.shadowFrom();
        assertTrue(drawn > part - 2 && drawn <= part, "only the part on the floor is drawn: " + drawn + " of " + part);
        harness.held.clear();
        Run right = new Run("magpie-pit", 496, true, 60, -1);
        while (!right.commitSeen) right.step();
        assertEquals(704, right.magpie.shadowFrom(), 1f, "cut at the pit's right lip");
        assertTrue(right.magpie.shadowFrom() >= 704);
        assertEquals(right.spotX + Magpie.SHADOW_WIDTH / 2, right.magpie.shadowTo(), .01f);
        harness.held.clear();
        Run open = new Run("magpie-test", 330, true, 60, -1);
        while (!open.commitSeen) open.step();
        assertEquals(Magpie.SHADOW_WIDTH, open.magpie.shadowTo() - open.magpie.shadowFrom(), .01f, "whole on open floor");
    }

    @Test void aSpotIsClampedInsideTheRoom() {
        Run run = new Run("magpie-test", 740, true, 60, -1);
        while (!run.commitSeen) run.step();
        assertTrue(run.spotX <= 1024 - Magpie.SPOT_MARGIN, "inside the room: " + run.spotX);
        assertEquals(FLOOR, run.spotY, .01f);
    }

    // ---- the weapons -------------------------------------------------------------------------------------------------------

    private void press(Level level, int key) { harness.held.add(key); harness.pressed.add(key); frame(level); harness.held.remove(key); }

    /** The hero stands on the floor 18 px short of the spot after the throw and swings; scans the swing's timing. */
    @Test void theBladeCutsTheConeInTheAirAndTheHeroLives() {
        boolean cut = false;
        for (int swing = 20; swing < 70 && !cut; swing++) {
            Run run = new Run("magpie-test", 330, true, 60, -1);
            while (!run.magpie.coneActive()) run.step();
            harness.held.clear();
            float at = run.spotX - 18;
            harness.sounds.clear();
            int f = 0;
            while (run.magpie.coneActive() && !run.hit && f < 200) {
                place(run.level, at);
                run.level.player.facingRight = true;
                if (f == swing) { harness.held.add(Input.Keys.K); harness.pressed.add(Input.Keys.K); }
                run.step();
                harness.held.remove(Input.Keys.K);
                f++;
            }
            if (!run.hit && run.magpie.coneY() < FLOOR - 12 && harness.sounds.contains("magpie_burst") && !run.magpie.burstActive()) cut = true;
        }
        assertTrue(cut, "some swing cuts the cone before it lands, and the hero lives");
    }

    @Test void theConeIsBreakableOnlyWhileItFliesAndItsBoxIsTheDrawnCone() {
        Run run = new Run("magpie-test", 330, true, 60, -1);
        assertFalse(run.magpie.isBreakable(), "nothing to break before the throw");
        while (!run.magpie.coneActive()) run.step();
        assertTrue(run.magpie.isBreakable());
        Rectangle box = run.magpie.breakableInto(new Rectangle());
        assertEquals(Magpie.CONE_BREAK, box.width, 0);
        assertEquals(Magpie.CONE_BREAK, box.height, 0);
        assertEquals(run.magpie.coneX(), box.x + box.width / 2f, .01f);
        assertEquals(run.magpie.coneY(), box.y + box.height / 2f, .01f);
    }

    /**
     * The weapons really thrown, not {@code breakApart} called by hand: the hero stands well short of the spot, still, and uses the
     * weapon at every moment of the cone's flight in turn; some moment cuts the cone before it lands, the hero lives, the bird is
     * untouched and the weapon flies on (the fireball is still in the air, the stone and the torch still moving).
     */
    private static final float HOVER = 80;

    private void aRealWeaponBreaksTheCone(String weapon, float standBack) {
        boolean broke = false;
        for (int at = 0; at < 70 && !broke; at++) {
            Run run = new Run("magpie-arms", 330, true, 60, -1);
            Object carried = null;
            if (!weapon.equals("fireball")) {
                float pickup = weapon.equals("stone") ? 108 : 172;
                place(run.level, pickup);
                frame(run.level);
                harness.held.add(Input.Keys.W); frame(run.level); harness.held.clear(); frame(run.level);
                carried = run.level.player.carriedObject();
                assertNotNull(carried, "picked up the " + weapon);
                place(run.level, 330);
                harness.held.add(Input.Keys.D);
            }
            while (!run.magpie.coneActive()) run.step();
            harness.held.clear();
            float from = run.spotX - standBack;
            harness.sounds.clear();
            int f = 0;
            boolean used = false;
            while (run.magpie.coneActive() && !run.hit && f < 200) {
                place(run.level, from);
                run.level.player.position.y -= HOVER;   // hovering, so the weapon crosses the cone high in its fall, not in its last frame
                run.level.player.facingRight = true;
                if (f == at) { harness.held.add(Input.Keys.L); harness.pressed.add(Input.Keys.L); used = true; }
                run.step();
                harness.held.remove(Input.Keys.L);
                f++;
            }
            if (!used || run.hit || !harness.sounds.contains("magpie_burst") || run.magpie.coneY() >= FLOOR - 12) continue;
            assertFalse(run.magpie.shadowOn(), "the shadow goes with the cone");
            assertFalse(run.magpie.isDefeated(), "a weapon breaks the cone and never the bird");
            if (weapon.equals("fireball")) {
                Fireball ball = null;
                for (int i = 0; i < run.level.objects.size(); i++) if (run.level.objects.get(i) instanceof Fireball fb && !fb.isRemoved()) ball = fb;
                assertNotNull(ball, "the fireball flies on");
                float x = ball.getX();
                run.step();
                assertTrue(ball.getX() > x, "and keeps flying");
            } else {
                var thrown = run.level.player.carriedObject();
                assertNull(thrown, "thrown");
                for (int i = 0; i < run.level.objects.size(); i++) if (run.level.objects.get(i) instanceof com.jlogicsoftware.kimeria.entity.items.Carryable c && c == carried)
                    assertTrue(c.snapshot().velocityX() != 0 || c.snapshot().velocityY() != 0, "the " + weapon + " flies on");
            }
            for (int k = 0; k < 120; k++) { place(run.level, from); run.step(); }
            assertTrue(alive(run.level));
            broke = true;
        }
        assertTrue(broke, "a thrown " + weapon + " cuts the cone before it lands, and the hero lives");
    }

    @Test void aFireballBreaksTheConeAndFliesOn() { aRealWeaponBreaksTheCone("fireball", 50); }

    @Test void aThrownStoneBreaksTheConeAndFliesOn() { aRealWeaponBreaksTheCone("stone", 50); }

    @Test void aThrownTorchBurnsTheConeAndFliesOn() { aRealWeaponBreaksTheCone("torch", 50); }

    /** The hero stands at the spot; the frame on which the cone's way first crosses his body is returned (the step has been made), or -1. */
    private int stepToContact(Run run) {
        Magpie m = run.magpie;
        while (!m.coneActive()) run.step();
        harness.held.clear();
        for (int f = 0; f < 200 && !run.hit; f++) {
            place(run.level, run.spotX);
            float fromX = m.coneX(), fromY = m.coneY();
            run.step();
            if (!m.coneActive()) continue;
            Rectangle swept = new Rectangle(Math.min(fromX, m.coneX()) - Magpie.CONE_CORE / 2, Math.min(fromY, m.coneY()) - Magpie.CONE_CORE / 2,
                Math.abs(fromX - m.coneX()) + Magpie.CONE_CORE, Math.abs(fromY - m.coneY()) + Magpie.CONE_CORE);
            Rectangle body = new Rectangle(run.level.player.position.x + HeroBody.LEFT, run.level.player.position.y + HeroBody.TOP, HeroBody.W, HeroBody.H);
            if (fromY > 0 && swept.overlaps(body) && m.coneY() > swept.y) return f;
        }
        return -1;
    }

    /** D93, the tie rule: the contact found on a frame lands on the magpie's next frame, so a break on the contact frame wins. */
    @Test void theHitLandsOnTheNextFrameSoABreakOnTheContactFrameWins() {
        Run run = new Run("magpie-test", 330, true, 60, -1);
        assertTrue(stepToContact(run) >= 0, "the cone reaches the hero");
        assertTrue(alive(run.level), "the contact frame itself does not hit: the hit is pending");
        assertTrue(run.magpie.coneActive(), "the cone is still there on the contact frame");
        place(run.level, run.spotX);
        run.magpie.breakApart(false);   // the blade on the same frame the contact was found
        for (int f = 0; f < 30; f++) { place(run.level, run.spotX); run.step(); }
        assertTrue(alive(run.level), "the blade wins the tie");

        Run late = new Run("magpie-test", 330, true, 60, -1);
        assertTrue(stepToContact(late) >= 0);
        assertTrue(alive(late.level));
        place(late.level, late.spotX);
        late.step();
        assertTrue(late.hit, "and with no break the hit lands on the very next frame");
        assertFalse(late.magpie.coneActive(), "the cone ends on the hero (D93)");
    }

    // ---- death -------------------------------------------------------------------------------------------------------------

    @Test void aKilledMagpieFallsToTheFloorAndLiesThereAsABodyThatFlyingWeaponsFinish() {
        Level level = level("magpie-test");
        Magpie m = magpie(level);
        place(level, 100);
        m.collidedWithActor(true);
        assertTrue(m.isDefeated());
        for (int f = 0; f < 120; f++) frame(level);
        assertTrue(m.isRemains(), "it landed and lies there");
        assertEquals(FLOOR, m.floorY(), .5f);
        Rectangle lying = m.remainsInto(new Rectangle());
        assertTrue(lying.width > lying.height, "wings open: wider than tall");
        assertEquals(FLOOR, lying.y + lying.height, .5f);
        m.crumble();
        assertTrue(m.isRemoved());
    }

    @Test void killedWhileWindingUpItThrowsNothingAndTheShadowGoes() {
        Run run = new Run("magpie-test", 330, true, 60, -1);
        while (!run.commitSeen) run.step();
        assertTrue(run.magpie.shadowOn());
        run.magpie.collidedWithActor(true);
        for (int f = 0; f < 200; f++) run.step();
        assertFalse(run.magpie.coneActive());
        assertFalse(run.magpie.shadowOn());
        assertFalse(harness.sounds.contains("magpie_throw"));
        assertTrue(alive(run.level), "a hero running on is never hit");
    }

    @Test void aConeInFlightFliesOnWhenItsMagpieIsKilledAndOutlivesItsCrumbledBody() {
        Run run = new Run("magpie-test", 330, true, 60, -1);
        Magpie m = run.magpie;
        while (!m.coneActive()) run.step();
        m.collidedWithActor(true);
        run.step();
        assertTrue(m.coneActive(), "the cone flies on");
        run.until(4);
        assertTrue(run.hit, "and still kills a runner");
    }

    @Test void aStompFromALedgeAboveTheBoughKillsItWithTheBounce() {
        Level level = level("magpie-test");
        Magpie m = magpie(level);
        Rectangle body = m.hitboxBounds();
        float centre = body.x + body.width / 2f;
        level.player.position.set(centre - HeroBody.CENTRE, body.y - 48 - 6);   // feet 6 px over the bird's head
        level.player.velocity().set(0, 240);
        harness.held.clear();
        for (int f = 0; f < 10 && !m.isDefeated(); f++) frame(level);
        assertTrue(m.isDefeated(), "stomped from above");
        assertTrue(level.player.velocity().y < 0, "with the bounce");
        assertTrue(alive(level));
    }

    // ---- rock, steps and platforms (review of #949) ---------------------------------------------------------------------------

    private static Rectangle core(Magpie m) { return new Rectangle(m.coneX() - Magpie.CONE_CORE / 2, m.coneY() - Magpie.CONE_CORE / 2, Magpie.CONE_CORE, Magpie.CONE_CORE); }

    /** magpie-slab.tmx: a slab at x 700..900, y 220..236 over the floor. The plain spot (x 791) is under it; the cone cannot fall there. */
    @Test void aSlabOverTheFloorShieldsTheHeroAndTheSpotNeverLiesUnderIt() {
        Rectangle slab = new Rectangle(700, 220, 200, 16);
        Run run = new Run("magpie-slab", 600, true, 60, -1);
        while (run.t < 4 && !run.hit && run.landingTime < 0) {
            run.step();
            if (run.magpie.coneActive()) assertFalse(slab.overlaps(core(run.magpie)), "the cone never flies through rock, at t " + run.t);
        }
        for (int f = 0; f < 30; f++) run.step();   // the burst, and a moment after
        assertTrue(run.commitSeen, "it threw");
        assertTrue(run.landingTime > 0, "and the cone ended");
        assertTrue(run.spotX + Magpie.CONE_CORE / 2 <= slab.x, "the spot is moved out from under the slab: " + run.spotX);
        assertEquals(FLOOR, run.spotY, .01f);
        assertFalse(run.hit, "a hero running on under the slab is not hit through it");
        assertTrue(heroUnderSlab(run, slab), "and he was under it when the cone fell");
    }

    private boolean heroUnderSlab(Run run, Rectangle slab) { return run.heroAtLanding > slab.x && run.heroAtLanding < slab.x + slab.width; }

    /** magpie-stub.tmx: a stub hanging at x 640..670, y 20..110, in the way of a cone thrown at a runner far to the right (the same run hits on the open map). */
    @Test void aSolidInTheConesWayEndsItThereWithABurstAndTheHeroLives() {
        Run open = new Run("magpie-test", 600, true, 60, -1);
        open.until(4);
        assertTrue(open.hit, "on the open map this runner is hit");

        Run run = new Run("magpie-stub", 600, true, 60, -1);
        Magpie m = run.magpie;
        float lastX = Float.NaN;
        while (run.t < 4 && !run.hit && run.landingTime < 0) {
            run.step();
            if (m.coneActive()) lastX = m.coneX();
        }
        for (int f = 0; f < 30; f++) run.step();   // the burst, and a moment after
        assertFalse(run.hit, "the stub shelters him");
        assertTrue(run.landingTime > 0, "the cone ended");
        assertTrue(lastX > 560 && lastX + Magpie.CONE_CORE / 2 <= 640, "it ended in front of the stub, at " + lastX);
        assertTrue(harness.sounds.contains("magpie_burst"), "with its burst, seen and heard (D93)");
        assertFalse(m.shadowOn());
        assertFalse(m.burstActive(), "a burst on rock is not lethal on the floor");
    }

    /** magpie-wall.tmx: a wall at x 600..616. A runner whose plain spot would lie in it gets the cone beside it, on the floor. */
    @Test void aSpotInsideAWallMovesBesideItOnTheFloor() {
        Run run = new Run("magpie-wall", 415, true, 60, -1);
        while (!run.commitSeen) run.step();
        float plain = heroAtCommitFrom(415, run) + RUN * (TrapWarnings.DEFAULT_WARNING_SECONDS + Magpie.FLIGHT_SECONDS) + Magpie.SPOT_LEAD;
        assertTrue(plain > 600 && plain < 616, "the plain spot lies in the wall: " + plain);
        assertTrue(run.spotX + Magpie.CONE_CORE / 2 <= 600 || run.spotX - Magpie.CONE_CORE / 2 >= 616, "not in the wall: " + run.spotX);
        assertEquals(FLOOR, run.spotY, .01f);
    }

    private float heroAtCommitFrom(float start, Run run) { return start + RUN * (run.commitTime - run.dt); }

    /**
     * magpie-step.tmx: the floor steps up 16 px at x 540. A runner whose jump clears the step is thrown at on top of it: the surface is
     * looked for from a jump's height over his feet. Three frame rates and a jump at every sixtieth of a second between the two below:
     * every run is hit, on the step or still in the air. A jump outside them leaves him standing against the step: he has stopped.
     */
    @Test void aRunnerWhoJumpsOntoA16PxStepIsStillHit() {
        for (float fps : RATES) {
            for (float jump = STEP_JUMP_FROM; jump < STEP_JUMP_TO; jump += 1 / 60f) {
                Run run = new Run("magpie-step", 400, true, fps, jump);
                run.until(3);
                assertTrue(run.commitSeen);
                assertTrue(run.hit, "spot " + run.spotX + " (" + run.spotY + "), hero " + run.heroAtLanding + ", jump at " + jump + " s, " + fps + " fps");
            }
        }
    }

    private static final float STEP_JUMP_FROM = .2f, STEP_JUMP_TO = 1.01f;

    // ---- a carrier (D221: the riders are hunted too) ------------------------------------------------------------------------------

    /** The hero stands on a platform top (feet on {@code top}), centre at {@code cx}, still. */
    private Run rideRun(String map, float cx, float top) {
        Run run = new Run(map, cx, true, 60, -1);
        harness.held.clear();
        run.level.player.position.y = top - 48;
        return run;
    }

    /** magpie-lift.tmx: a platform 32 px over the floor, running right at 50 px/s for 8 tiles; its carried rider counts as moving. */
    @Test void aHeroCarriedStillByAnEscalatorIsThrownAtOnItsPlatformWhereItWillBe() {
        Run run = rideRun("magpie-lift", 340, 288);
        run.until(4);
        assertTrue(run.commitSeen, "a hero carried along counts as moving");
        assertEquals(288, run.spotY, .01f, "on the platform's top (not the floor under it, nor a pit lip)");
        assertTrue(run.hit, "standing still on it gets him hit: the platform carries him to the spot");
    }

    @Test void walkingAgainstTheEscalatorOrOffItOnceTheShadowShowsSavesHim() {
        for (boolean against : new boolean[]{true, false}) {
            Run run = rideRun("magpie-lift", 340, 288);
            boolean moved = false;
            while (run.t < 4 && !run.hit && !(run.landingTime > 0 && run.t > run.landingTime + .3f)) {
                run.step();
                if (run.shadowSeen && !moved) { moved = true; harness.held.add(against ? Input.Keys.A : Input.Keys.D); }
            }
            assertFalse(run.hit, against ? "walking against it" : "walking off it");
            assertTrue(run.landingTime > 0, "the cone fell and burst");
        }
    }

    /** A platform that turns round at its stop before the cone lands: it is followed no further than its present run, and nothing breaks. */
    @Test void anEscalatorThatTurnsRoundAtItsStopThrowsAndLandsWithoutAnError() {
        Run run = new Run("magpie-lift", 64, true, 60, -1);   // out of sight while the platform runs out to its stop
        harness.held.clear();
        for (int f = 0; f < 60 * 4.6f; f++) run.step();
        float x = run.level.ground.escalators.get(0).getX();
        assertTrue(x > 520 && x < 576, "near its stop at 576: " + x);
        run.level.player.position.set(x + 32 - HeroBody.CENTRE, 288 - 48);
        run.level.player.velocity().setZero();
        run.until(run.t + 4);
        assertTrue(run.commitSeen);
        assertTrue(run.landingTime > 0, "the cone ended");
        assertEquals(288, run.spotY, .01f);
        assertTrue(run.spotX >= Magpie.SPOT_MARGIN && run.spotX <= 1024 - Magpie.SPOT_MARGIN);
    }

    /** magpie-lift-up.tmx: a vertical lift carries nothing sideways: a hero standing on it is not thrown at, one walking off it is, and nothing breaks. */
    @Test void aVerticalCarrierDoesNotMakeAStillHeroAWalkerAndNothingBreaks() {
        Run still = rideRun("magpie-lift-up", 430, 304);
        still.until(6);
        assertFalse(still.commitSeen, "carried up, standing still: not moving along");
        assertFalse(still.hit);
        Run walking = rideRun("magpie-lift-up", 430, 304);
        harness.held.add(Input.Keys.D);
        walking.until(4);
        assertTrue(walking.commitSeen, "walking off the lift he is thrown at as any runner");
        assertTrue(walking.spotX >= Magpie.SPOT_MARGIN && walking.spotX <= 1024 - Magpie.SPOT_MARGIN);
    }

    // ---- the body outlives nothing it should not -----------------------------------------------------------------------------

    /**
     * A bird killed the moment it has thrown, whose body is gone (it fell out of the room) while its cone still flies: the magpie
     * stays until the cone has ended and burst, so the cone is never lost with its owner (D221).
     */
    @Test void aBodyGoneWhileItsConeStillFliesLeavesTheConeToLand() {
        Run run = new Run("magpie-test", 330, true, 60, -1);
        Magpie m = run.magpie;
        while (!m.coneActive()) run.step();
        harness.held.clear();
        m.collidedWithActor(true);
        harness.sounds.clear();
        m.position.y = run.level.ground.bounds().y + run.level.ground.bounds().height + 40;   // the body is out of the room
        run.step();
        assertFalse(m.isRemoved(), "not removed while its cone flies");
        assertTrue(m.coneActive(), "the cone flies on");
        for (int f = 0; f < 120 && !m.isRemoved(); f++) { place(run.level, 100); run.step(); }
        assertTrue(harness.sounds.contains("magpie_burst"), "the cone flew on and burst");
        assertTrue(m.isRemoved(), "and then it is gone");
        assertTrue(alive(run.level));
    }

    /** The same when the cone has landed and its burst still burns: the body that fell out of the room waits for the burst to end (D221). */
    @Test void aBodyGoneWhileItsBurstStillBurnsLeavesTheBurstToEnd() {
        Run run = new Run("magpie-test", 330, true, 60, -1);
        Magpie m = run.magpie;
        while (!m.coneActive()) run.step();
        harness.held.clear();
        for (int f = 0; f < 300 && !m.burstActive(); f++) { place(run.level, 100); run.step(); }
        assertTrue(m.burstActive(), "the cone burst");
        assertFalse(m.coneActive(), "the cone has landed");
        m.collidedWithActor(true);
        m.position.y = run.level.ground.bounds().y + run.level.ground.bounds().height + 40;   // the body is out of the room
        place(run.level, 100);
        run.step();
        assertTrue(m.burstActive(), "the burst still burns");
        assertFalse(m.isRemoved(), "not removed while its burst burns");
        for (int f = 0; f < 120 && !m.isRemoved(); f++) { place(run.level, 100); run.step(); }
        assertTrue(m.isRemoved(), "and then it is gone");
        assertFalse(m.burstActive());
    }

    /** magpie-fall.tmx: a log 32 px over the floor. It is a surface while it holds; once it has given way it is not, though it has not yet fallen away. */
    @Test void aFallingPlatformThatHasGivenWayIsNoSurfaceForTheSpot() {
        Level level = level("magpie-fall");
        assertEquals(288, level.ground.surfaceUnder(730, 200, 400), .01f, "the log holds: its top is the surface");
        place(level, 732);
        level.player.position.y = 288 - 48;
        for (int f = 0; f < 240 && !level.ground.fallingPlatforms.get(0).hasDropped(); f++) { level.player.velocity().setZero(); level.player.position.y = 288 - 48; frame(level); }
        assertTrue(level.ground.fallingPlatforms.get(0).hasDropped(), "the log gave way under him");
        assertEquals(320, level.ground.surfaceUnder(730, 200, 400), .01f, "a log on its way down is no place to throw at: the floor under it is");
    }

    // ---- the room retry and the load checks ------------------------------------------------------------------------------

    @Test void aRoomRetryRestoresItCalmOnItsBoughWithNoConeAndNoShadow() {
        Run run = new Run("magpie-test", 330, true, 60, -1);
        while (!run.magpie.coneActive()) run.step();
        run.level.resetCurrentRoom(new Player(harness.assets(), harness.game(), 0, 0));
        Magpie fresh = magpie(run.level);
        assertNotNull(fresh);
        assertEquals(Magpie.State.PLAY, fresh.state());
        assertFalse(fresh.coneActive());
        assertFalse(fresh.shadowOn());
        assertEquals(512, fresh.position.x, 0);
        assertEquals(136, fresh.position.y, 0);
    }

    /** A room left behind with its magpie mid-throw and walked back into: calm on its bough again, no cone, no shadow, no burst (D3, D6). */
    @Test void revisitingARoomWithAConeUpRestoresItCalm() {
        Run run = new Run("magpie-test", 330, true, 60, -1);
        Magpie m = run.magpie;
        while (!m.coneActive()) run.step();
        assertTrue(m.shadowOn() || m.coneActive());
        m.position.x += 5;   // it has moved: the revisit puts it back
        m.revisit(run.level.player);
        assertFalse(m.coneActive(), "no cone in the air");
        assertFalse(m.isBreakable());
        assertFalse(m.shadowOn(), "no shadow on the floor");
        assertFalse(m.burstActive());
        assertEquals(0, m.reloadLeft(), 0);
        assertEquals(Magpie.State.PLAY, m.state());
        assertEquals(512, m.position.x, 0);
        assertEquals(136, m.position.y, 0);
        for (int f = 0; f < 120; f++) { place(run.level, 100); run.step(); }
        assertTrue(alive(run.level), "and it throws nothing from the old throw");
    }

    /**
     * The shadow is the falling stone's own, dark (D245), lying on the floor at the spot: its top edge on the surface line (world Y grows
     * downward, D323), centred on the spot, from the commit until the cone lands. Its growth is GroundShadowTest's.
     */
    @Test void theShadowIsTheFallingStonesAndLiesOnTheFloorAtTheSpotWhileItShows() {
        assertEquals(SpriteSheets.TRAP_SHADOW.width(), Magpie.SHADOW_WIDTH);
        Run run = new Run("magpie-test", 330, true, 60, -1);
        NoopBatch batch = new NoopBatch();
        batch.record(16);
        run.magpie.render(batch);
        assertEquals(1, batch.drawnCount(), "before the commit only the bird is drawn");
        while (!run.commitSeen) run.step();
        while (run.magpie.shadowOn()) {
            batch.record(16);
            run.magpie.render(batch);
            int shadow = shadowDraw(batch);
            assertTrue(shadow >= 0, "the shadow is drawn from the commit");
            assertEquals(run.spotX, batch.drawnX(shadow) + batch.drawnWidth(shadow) / 2, .01f, "centred on the spot");
            assertEquals(FLOOR, batch.drawnY(shadow), .01f, "its top edge on the floor line, not over it");
            assertEquals(GroundShadow.ALPHA, batch.drawnAlpha(shadow), .01f);
            run.step();
        }
        batch.record(16);
        run.magpie.render(batch);
        assertEquals(-1, shadowDraw(batch), "no shadow once the cone is gone");
    }

    /** The index of the recorded draw that is the cone's shadow, or -1. */
    private static int shadowDraw(NoopBatch batch) {
        for (int i = 0; i < batch.drawnCount(); i++) if (batch.drawnHeight(i) == GroundShadow.HEIGHT && batch.drawnY(i) == FLOOR) return i;
        return -1;
    }

    private static List<Rectangle> floors() { return List.of(new Rectangle(0, 320, 1024, 48)); }

    private static Map<String, Rectangle> standing(float entranceX) {
        Map<String, Rectangle> standing = new LinkedHashMap<>();
        standing.put("entrance", new Rectangle(entranceX, 292, 14, 28));
        standing.put("exit", new Rectangle(520, 272, 48, 48));
        return standing;
    }

    private static String problem(float x, float y, String trunk, List<Rectangle> solids, Map<String, Rectangle> standing) {
        return Magpie.problem(x, y, 32, 24, trunk, floors(), solids, new Rectangle(0, 0, 1024, 368), standing);
    }

    @Test void theLoadChecksHoldAndNameWhatIsWrong() {
        List<Rectangle> solids = floors();
        assertNull(problem(512, 136, "left", solids, standing(81)));
        assertNull(problem(512, 136, "right", solids, standing(81)));
        assertTrue(problem(512, 136, "up", solids, standing(81)).contains("trunk"));
        assertTrue(problem(512, 136, "", solids, standing(81)).contains("trunk"));
        assertTrue(problem(2, 136, "left", solids, standing(81)).contains("room"), "the bough would leave the room");
        assertTrue(problem(512, 20, "left", solids, standing(81)).contains("room"), "no room for the lob");
        assertTrue(problem(512, 100, "left", solids, standing(81)).contains("leaving the room"), "a lob from 100 px under the room's top would burst on it");
        assertNull(problem(512, 104, "left", solids, standing(81)), "104 px is enough");
        assertTrue(problem(512, 240, "left", solids, standing(81)).contains("120 to 200"), "too low");
        assertTrue(Magpie.problem(512, 80, 32, 24, "left", floors(), solids, new Rectangle(0, -32, 1024, 400), standing(81)).contains("120 to 200"), "too high, in a taller room");
        assertTrue(problem(512, 136, "left", List.of(new Rectangle(520, 140, 16, 16), floors().get(0)), standing(81)).contains("solid"), "inside a solid");
        assertTrue(problem(512, 136, "left", List.of(new Rectangle(500, 110, 60, 8), floors().get(0)), standing(81)).contains("in the way of its throw"), "a solid close over it");
        assertTrue(problem(512, 136, "left", List.of(new Rectangle(500, 26, 60, 8), floors().get(0)), standing(81)).contains("in the way of its throw"), "a solid 102 px over it is in the lob's way");
        assertNull(problem(512, 136, "left", List.of(new Rectangle(500, 20, 60, 8), floors().get(0)), standing(81)), "one 108 px over it is not");
        assertTrue(problem(512, 136, "left", solids, standing(400)).contains("entrance"), "the hero is seen the moment he appears");
        assertNull(problem(512, 136, "left", solids, standing(531 + 224 + 32 + 4)), "a spawn just beyond its sight and the clearance");
        Map<String, Rectangle> checkpoint = standing(81);
        checkpoint.put("checkpoint [7]", new Rectangle(700, 288, 32, 32));
        assertTrue(problem(512, 136, "left", solids, checkpoint).contains("checkpoint"));
        assertNull(problem(512, 136, "left", solids, new LinkedHashMap<>(Map.of("exit", new Rectangle(520, 272, 48, 48)))), "an exit in sight is not a spawn");
        assertTrue(Magpie.problem(512, 136, 0, 24, "left", floors(), solids, new Rectangle(0, 0, 1024, 368), standing(81)).contains("positive"));
        List<Rectangle> none = new ArrayList<>();
        assertTrue(Magpie.problem(512, 136, 32, 24, "left", none, none, new Rectangle(0, 0, 1024, 368), standing(81)).contains("no floor"));
    }

    @Test void theLoadChecksRunAtLoadForEveryRoom() {
        // magpie-test places it 446 px from the entrance: fine
        for (String map : new String[]{"magpie-test", "magpie-pit", "magpie-wall", "magpie-step", "magpie-slab", "magpie-stub", "magpie-lift", "magpie-lift-up"})
            assertNotNull(magpie(level(map)), map);
        IllegalArgumentException noTrunk = assertThrows(IllegalArgumentException.class, () -> level("magpie-bad"));
        assertTrue(noTrunk.getMessage().contains("trunk"), noTrunk.getMessage());
        IllegalArgumentException seen = assertThrows(IllegalArgumentException.class, () -> level("magpie-seen"));
        assertTrue(seen.getMessage().contains("entrance"), seen.getMessage());
    }
}
