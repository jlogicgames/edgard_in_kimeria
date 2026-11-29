package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.items.Wall;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * D166: the 28 px body in the 32 px passage of {@code forest-1-guard} (roof x 2304-2560, its underside at y 272, floor y 304).
 * A jump there bumps the head and nothing else: it never moves the hero sideways faster than he runs. World Y grows downward.
 */
class LowCeilingJumpTest {
    private static final float STEP = HeadlessLevelHarness.STEP, FLOOR = 304, ROOF_UNDERSIDE = 272;
    /** Body centres to start from, far enough inside that 30 frames of running stay under the roof. */
    private static final float FIRST = 2392, LAST = 2472, SPACING = 8, SLACK = .01f;
    private static final int FRAMES = 30, PRESS_EVERY = 10;

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    @Test void aJumpUnderTheLowRoofBumpsTheHeadAndNeverThrowsTheHeroSideways() {
        Level level = h.room("forest-1", "forest-1-guard");
        level.objects.clear(); // the passage alone: no guard and no cloud
        Player hero = level.player;
        for (int key : new int[]{Input.Keys.A, Input.Keys.D, Input.Keys.UNKNOWN}) {
            for (float centre = FIRST; centre <= LAST; centre += SPACING) {
                h.held.clear();
                h.pressed.clear();
                hero.position.set(centre - HeroBody.CENTRE, FLOOR - HeroBody.FEET);
                hero.velocity.setZero();
                hero.resetJumpInput();
                for (int f = 0; f < 3; f++) level.update(STEP);
                int jumps = 0;
                for (int f = 0; f < FRAMES; f++) {
                    h.held.clear();
                    h.pressed.clear();
                    if (key != Input.Keys.UNKNOWN) h.held.add(key);
                    if (f % PRESS_EVERY == 0) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }
                    float before = hero.position.x;
                    level.update(STEP);
                    String where = "key " + key + " from " + centre + " frame " + f + ": " + hero.position;
                    assertTrue(Math.abs(hero.position.x - before) <= Player.MOVE_SPEED * STEP + SLACK, where);
                    Rectangle body = hero.hitboxBounds();
                    assertTrue(body.y >= ROOF_UNDERSIDE - SLACK && body.y + body.height <= FLOOR + SLACK, where);
                    if (body.y + body.height < FLOOR - 1) jumps++;
                }
                assertTrue(jumps > 0, "the jump really left the floor, from " + centre);
            }
        }
    }

    /** Open floor left of the roof, where the guard room's floor runs at y 304 with nothing overhead. */
    private static final float OPEN_CENTRE = 2240;

    /**
     * A lever wall (D86: walls move by lever) that already overlaps the body when he jumps (one coming down beside him that
     * clips his side, or one that closed over him) is not a ceiling the launch lift entered: pressing jump changes nothing
     * sideways against the same frame without it, and never puts him lower. Before the fix the lift snapped the body under
     * the wall's underside, into the floor, and the sideways pass then threw him to the floor block's end (about 650 px away).
     */
    @Test void aJumpInsideAWallHeAlreadyOverlapsNeverMovesHimDownOrSideways() {
        float[][] walls = { // x offset from the body's left edge and height above the floor of a 16 px wide wall
            {HeroBody.W - 1, 120}, {-15, 120}, {-1, 120}, {4, 64}, {-1, 34}, {HeroBody.W - 1, 34}, {-15, 20}};
        for (int key : new int[]{Input.Keys.A, Input.Keys.D, Input.Keys.UNKNOWN}) for (float[] w : walls) {
            float[] still = frameBeside(w, key, false), jumped = frameBeside(w, key, true);
            String where = "key " + key + ", wall at +" + w[0] + ", " + w[1] + " px tall: still " + still[0] + ", " + still[1]
                + "; jumped " + jumped[0] + ", " + jumped[1];
            assertEquals(still[0], jumped[0], SLACK, "never thrown sideways: " + where);
            assertTrue(jumped[1] <= still[1] + SLACK, "never moved down: " + where);
        }
    }

    /** One frame with the wall placed against the standing hero, with or without the jump pressed: his position after it. */
    private float[] frameBeside(float[] w, int key, boolean jump) {
        Level level = h.room("forest-1", "forest-1-guard");
        level.objects.clear();
        Player hero = level.player;
        h.held.clear();
        h.pressed.clear();
        hero.position.set(OPEN_CENTRE - HeroBody.CENTRE, FLOOR - HeroBody.FEET);
        hero.velocity.setZero();
        hero.resetJumpInput();
        for (int f = 0; f < 3; f++) level.update(STEP);
        Rectangle start = hero.hitboxBounds();
        assertEquals(FLOOR, start.y + start.height, .01f, "he stands on the open floor");
        level.collisionBlocks.add(new Wall(h.assets(), start.x + w[0], FLOOR - w[1], 16, w[1], "test", true, 1f));
        if (key != Input.Keys.UNKNOWN) h.held.add(key);
        if (jump) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }
        level.update(STEP);
        return new float[]{hero.position.x, hero.position.y};
    }

    /** The lift's own ceiling still stops him: a low beam whose underside the lift crosses keeps the head under it. */
    @Test void theLaunchLiftStillStopsAtABeamItRunsInto() {
        Level level = h.room("forest-1", "forest-1-guard");
        level.objects.clear();
        Player hero = level.player;
        hero.position.set(OPEN_CENTRE - HeroBody.CENTRE, FLOOR - HeroBody.FEET);
        hero.velocity.setZero();
        hero.resetJumpInput();
        for (int f = 0; f < 3; f++) level.update(STEP);
        Rectangle start = hero.hitboxBounds();
        float underside = start.y - 3; // 3 px over the head, less than the 5.6 px lift
        level.collisionBlocks.add(new Wall(h.assets(), start.x - 8, underside - 16, 32, 16, "test", true, 1f));
        h.held.clear();
        h.pressed.clear();
        h.held.add(Input.Keys.J);
        h.pressed.add(Input.Keys.J);
        level.update(STEP);
        Rectangle body = hero.hitboxBounds();
        assertTrue(body.y >= underside - SLACK, "the head stays under the beam: " + body);
        assertEquals(start.x, body.x, SLACK, "and he does not move sideways");
    }
}
