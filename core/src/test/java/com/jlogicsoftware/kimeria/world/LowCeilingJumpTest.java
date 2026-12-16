package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.environment.CollisionBlock;
import com.jlogicsoftware.kimeria.entity.items.Wall;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * D166, D167: the 28 px body in the 48 px passage of {@code forest-1-guard} (roof x 2304-2560, its underside at y 256, floor
 * y 304; 32 px before D167). A jump there bumps the head and nothing else: it never moves the hero sideways faster than he runs,
 * and under such a roof over a one-way platform he falls back to it rather than being put on it in one frame. World Y grows
 * downward.
 */
class LowCeilingJumpTest {
    private static final float GUARD_ROOM_X = RoomEdge.x("forest-1", "forest-1-guard");
    private static final float STEP = HeadlessLevelHarness.STEP, FLOOR = 304, ROOF_UNDERSIDE = 256;
    /** Body centres to start from, far enough inside that 30 frames of running stay under the roof. */
    private static final float FIRST = GUARD_ROOM_X + 280, LAST = GUARD_ROOM_X + 360, SPACING = 8, SLACK = .01f;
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

    /**
     * D167: a jump from a one-way platform under a roof 48 px above it (forest-0-stone's parked platform stands under one) stops
     * about 20 px up and falls back over several frames, at every frame rate; the 24 px catch-up margin, which is for a rider on a
     * sinking platform, put him back on it in one frame.
     */
    @Test void aJumpFromAPlatformUnderALowRoofFallsBackInsteadOfSnapping() {
        float top = FLOOR - 16;
        for (float dt : new float[]{STEP, 1f / 30f, 1f / 144f, .05f}) {
            Level level = h.room("forest-1", "forest-1-guard");
            level.objects.clear();
            Player hero = level.player;
            float left = OPEN_CENTRE - 48;
            level.ground.collisionBlocks.add(0, CollisionBlock.platform(left, top, 96, 16));
            level.ground.collisionBlocks.add(CollisionBlock.plain(left, top - 48 - 16, 96, 16));
            hero.position.set(OPEN_CENTRE - HeroBody.CENTRE, top - HeroBody.FEET);
            hero.velocity.setZero();
            hero.resetJumpInput();
            h.held.clear();
            h.pressed.clear();
            for (int f = 0; f < 3; f++) level.update(dt);
            h.held.add(Input.Keys.J);
            h.pressed.add(Input.Keys.J);
            level.update(dt);
            h.held.clear();
            h.pressed.clear();
            float highest = Float.MAX_VALUE, last = hero.hitboxBounds().y;
            boolean landed = false;
            for (float t = 0; t < 1f && !landed; t += dt) {
                level.update(dt);
                Rectangle body = hero.hitboxBounds();
                float drop = body.y - last;
                // The 20 px fall takes 0.23 s: at most 11 px of it in the longest frame; the margin's snap was all 20 at once.
                assertTrue(drop <= 12f, "step " + dt + ": dropped " + drop + " px in one frame");
                highest = Math.min(highest, body.y);
                last = body.y;
                landed = hero.isOnGround() && Math.abs(body.y + body.height - top) < .5f;
            }
            // Sampled after each update: in the longest frame he is already 1.3 px back down when it is first seen.
            assertEquals(top - 48, highest, 1.5f, "step " + dt + ": the roof stopped his head");
            assertTrue(landed, "step " + dt + ": back on the platform");
        }
    }

    /**
     * #725: at the apex of a jump the vertical speed is near zero, which the catch-up margin read as "resting": a one-way
     * platform whose top lay up to 24 px below the apex pulled the hero down onto it in one frame. He falls to it instead.
     */
    @Test void aJumpTurnsAtItsApexWithoutSnappingOntoAPlatformBelow() {
        for (float dt : new float[]{STEP, 1f / 30f, 1f / 144f}) {
            for (float lift = 40; lift <= 62; lift += 2) {
                Level level = h.room("forest-1", "forest-1-guard");
                level.objects.clear();
                Player hero = level.player;
                float left = OPEN_CENTRE - 48;
                level.ground.collisionBlocks.add(0, CollisionBlock.platform(left, FLOOR - lift, 96, 16));
                hero.position.set(OPEN_CENTRE - HeroBody.CENTRE, FLOOR - HeroBody.FEET);
                hero.velocity.setZero();
                hero.resetJumpInput();
                h.held.clear();
                h.pressed.clear();
                for (int f = 0; f < 3; f++) level.update(dt);
                h.held.add(Input.Keys.J);
                h.pressed.add(Input.Keys.J);
                level.update(dt);
                h.held.clear();
                h.pressed.clear();
                float last = hero.hitboxBounds().y;
                for (float t = 0; t < 1.5f; t += dt) {
                    float fallSpeed = hero.velocity.y;
                    level.update(dt);
                    float y = hero.hitboxBounds().y;
                    // He may drop no more than his own speed carries him in the frame (the landing frame included); the snap was up to 24 px at once.
                    float free = Math.max(0f, fallSpeed + hero.gravityPerSecond() * dt) * dt;
                    assertTrue(y - last <= free + 1.5f, "step " + dt + ", platform " + lift + " px up: dropped " + (y - last) + " px in one frame");
                    last = y;
                }
            }
        }
    }

    /** Open floor left of the roof, where the guard room's floor runs at y 304 with nothing overhead. */
    private static final float OPEN_CENTRE = GUARD_ROOM_X + 128;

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
        level.ground.collisionBlocks.add(new Wall(h.assets(), start.x + w[0], FLOOR - w[1], 16, w[1], "test", true, 1f));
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
        level.ground.collisionBlocks.add(new Wall(h.assets(), start.x - 8, underside - 16, 32, 16, "test", true, 1f));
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
