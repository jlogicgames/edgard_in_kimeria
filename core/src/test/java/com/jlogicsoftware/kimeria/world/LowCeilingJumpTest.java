package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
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
}
