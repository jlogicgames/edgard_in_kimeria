package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.RedMob;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The swing's clock (#729, D169), through real Level updates with the keyboard: four wind-up frames in 0.2 s in which the blade
 * harms nothing, then the strike and the follow-through, the blade live, and the whole swing over at 0.5 s. The clock is 0 on the
 * frame the swing starts, so after update {@code n} of a swing it reads {@code (n - 1) / fps}.
 */
class SwordTimingTest {
    /** The author's figures (#729), written here so a change of the constants is a change of this test. */
    private static final float WINDUP_SECONDS = .2f, SWING_SECONDS = .5f;
    private static final int[] RATES = {30, 60, 120, 144};
    private static final int WINDUP_FRAMES = 4, STRIKE_COLUMN = 4, FOLLOW_COLUMN = 5, ATTACK_ROW = 4;
    private static final float FLOOR = 320, HERO_FEET = 48, ROUNDING = 1e-4f;
    /** The hero's x left of a monster's body, from its left edge: his blade, 22 px ahead of his body, reaches 12 px into it. */
    private static final float BESIDE = HeroBody.RIGHT + 10;

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() { harness.setUp(); harness.playSounds = true; }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    private static <E> E first(Level level, Class<E> type) {
        for (int i = 0; i < level.objects.size(); i++) if (type.isInstance(level.objects.get(i))) return type.cast(level.objects.get(i));
        throw new AssertionError("no " + type.getSimpleName());
    }

    private void frame(Level level, float dt) { level.update(dt); harness.pressed.clear(); harness.held.remove(Input.Keys.K); }
    private void frames(Level level, int count) { for (int i = 0; i < count; i++) frame(level, HeadlessLevelHarness.STEP); }
    private void pressSword() { harness.held.add(Input.Keys.K); harness.pressed.add(Input.Keys.K); }

    /** Stands the hero on the floor at {@code x}, still, facing right. */
    private static void stand(Level level, float x) {
        level.player.position.set(x, FLOOR - HERO_FEET);
        level.player.velocity().setZero();
        level.player.setOnGround(true);
        level.player.facingRight = true;
    }

    /**
     * Starts a swing and runs it at {@code fps}: {@code done} stays false through every frame of the wind-up and turns true on the
     * first frame of the strike, the first drawn with the trail.
     */
    private void happensOnTheStrike(Level level, int fps, BooleanSupplier done, String what) {
        assertFalse(done.getAsBoolean(), what + " before the swing");
        pressSword();
        GridPoint2 cell = new GridPoint2();
        for (int n = 0; n < fps; n++) {
            frame(level, 1f / fps);
            level.player.currentCell(cell);
            assertEquals(ATTACK_ROW, cell.y, what + ": the swing is drawn, frame " + n);
            float clock = n / (float) fps;
            if (clock + ROUNDING < WINDUP_SECONDS) {
                assertTrue(cell.x < WINDUP_FRAMES, what + ": a wind-up frame at " + clock + " s, " + fps + " fps");
                assertFalse(level.player.isBladeLive(), what + ": no live blade at " + clock + " s");
                assertFalse(done.getAsBoolean(), what + ": nothing at " + clock + " s of the wind-up, " + fps + " fps");
            } else {
                assertEquals(STRIKE_COLUMN, cell.x, what + ": the strike frame");
                assertTrue(level.player.isBladeLive());
                assertTrue(done.getAsBoolean(), what + " on the strike at " + clock + " s, " + fps + " fps");
                return;
            }
        }
        fail(what + ": the strike never came");
    }

    @Test void theSwingLastsHalfASecondFourWindUpFramesThenTheStrikeAndTheFollowThrough() {
        for (int fps : RATES) {
            Level level = harness.roomOf("redmob-test", 0);
            stand(level, 32);
            frames(level, 2);
            pressSword();
            GridPoint2 cell = new GridPoint2();
            float[] shown = new float[FOLLOW_COLUMN + 1];
            int n = 0, last = -1;
            for (; n < fps; n++) {
                frame(level, 1f / fps);
                if (level.player.getState() != Player.State.ATTACKING) break;
                level.player.currentCell(cell);
                assertTrue(cell.x == last || cell.x == last + 1, "every frame in order: " + cell.x + " after " + last);
                last = cell.x;
                shown[cell.x] += 1f / fps;
            }
            assertEquals(SWING_SECONDS, n / (float) fps, 1f / fps, "the swing's length at " + fps + " fps");
            assertFalse(level.player.isSwinging());
            assertFalse(level.player.isBladeLive());
            float windup = 0;
            for (int f = 0; f < WINDUP_FRAMES; f++) {
                assertTrue(shown[f] > 0, "wind-up frame " + f + " is seen at " + fps + " fps");
                windup += shown[f];
            }
            assertEquals(WINDUP_SECONDS, windup, 1f / fps, "the wind-up's length at " + fps + " fps");
            assertEquals((SWING_SECONDS - WINDUP_SECONDS) / 2, shown[STRIKE_COLUMN], 1f / fps, "the strike");
            assertEquals((SWING_SECONDS - WINDUP_SECONDS) / 2, shown[FOLLOW_COLUMN], 1f / fps, "the follow-through");
        }
    }

    @Test void aMonsterInTheBladesReachDiesOnTheStrikeNotInTheWindUp() {
        for (int fps : RATES) {
            Level level = harness.roomOf("redmob-test", 0);
            RedMob mob = first(level, RedMob.class);
            frames(level, 2);
            stand(level, mob.position.x + mob.hitbox.offsetX - BESIDE);
            harness.sounds.clear();
            assertTrue(level.player.isOnGround());
            happensOnTheStrike(level, fps, mob::isDefeated, "the mob dies");
            assertFalse(level.player.isGotHit());
        }
    }

    @Test void aBodyCrumblesOnTheStrikeNotInTheWindUp() {
        for (int fps : RATES) {
            Level level = harness.roomOf("redmob-test", 0);
            RedMob mob = first(level, RedMob.class);
            level.player.position.x = 32;
            mob.collidedWithActor(true);
            frames(level, 90);
            assertFalse(mob.isRemoved(), "the body lies");
            stand(level, mob.position.x + mob.hitbox.offsetX - BESIDE);
            happensOnTheStrike(level, fps, mob::isRemoved, "the body crumbles");
        }
    }

    @Test void aGobIsCutOnTheStrikeNotInTheWindUp() {
        for (int fps : RATES) {
            Level level = harness.roomOf("snail-test", 0);
            Snail snail = first(level, Snail.class);
            stand(level, 232);
            for (int f = 0; f < 120 && !snail.gobActive(); f++) { stand(level, 232); frames(level, 1); }
            assertTrue(snail.gobActive(), "it spat");
            Rectangle gob = new Rectangle();
            BooleanSupplier cut = () -> !snail.gobActive();
            snail.breakableInto(gob);
            // The gob flies at him: ahead by what it covers in the wind-up and half the blade's reach more.
            stand(level, gob.x - HeroBody.RIGHT - Snail.GOB_SPEED * WINDUP_SECONDS - 10);
            harness.sounds.clear();
            happensOnTheStrike(level, fps, cut, "the gob is cut");
            assertFalse(level.player.isGotHit());
        }
    }

    @Test void theSwarmScattersOnTheStrikeNotInTheWindUp() {
        for (int fps : RATES) {
            Level level = harness.roomOf("mosquito-still", 0);
            MosquitoSwarm swarm = first(level, MosquitoSwarm.class);
            frames(level, 3);
            stand(level, swarm.position.x - HeroBody.RIGHT - 17);
            frames(level, 2);
            harness.sounds.clear();
            happensOnTheStrike(level, fps, () -> harness.sounds.contains("mosquito_scatter"), "the swarm scatters");
            assertFalse(level.player.isGotHit());
        }
    }
}
