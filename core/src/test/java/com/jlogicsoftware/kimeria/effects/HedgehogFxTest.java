package com.jlogicsoftware.kimeria.effects;

import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pool sizes of {@link HedgehogFx} (#950, D221): the worst case the game can make is a few hedgehogs rolling up at once at the
 * assist's longest warning, each clinked twice by a sword, while others die. The peak over many seeds and frame rates must leave at
 * least 25 % headroom, since a full pool silently drops the oldest particle. The test also pins that a speck is born inside the ball's
 * rim, on its upper half, and flies out, and that a clink's sparks fly away from the blade.
 */
class HedgehogFxTest {
    private static final int HEDGEHOGS = 3, SEEDS = 40;
    private static final float[] RATES = {30, 60, 144};
    private static final float STAGGER = .1f, TAIL = 1f, HEADROOM = 1.25f, CENTRE = 193, RADIUS = 10, FLOOR = 200;

    private static int[] peaks(long seed, float fps) {
        HedgehogFx fx = new HedgehogFx(seed);
        float dt = 1f / fps, warning = TrapWarnings.longestDuration(TrapWarnings.DEFAULT_WARNING_SECONDS);
        float[] speckDue = new float[HEDGEHOGS];
        boolean[] clinked = new boolean[HEDGEHOGS];
        int soft = 0, hard = 0;
        for (float t = 0; t < warning + HEDGEHOGS * STAGGER + TAIL; t += dt) {
            for (int k = 0; k < HEDGEHOGS; k++) {
                float local = t - k * STAGGER, x = 300 + k * 60;
                if (local < 0) continue;
                if (local < warning) {
                    speckDue[k] += Hedgehog.SPECKS_PER_SECOND * dt;
                    while (speckDue[k] >= 1) { speckDue[k] -= 1; fx.speck(x, CENTRE, RADIUS); }
                } else if (!clinked[k]) {
                    clinked[k] = true;
                    fx.clink(x + 14, CENTRE, 1);
                    fx.clink(x - 14, CENTRE, -1);          // two swings in a row, from either side
                    fx.poof(500 + k * 30, 194, FLOOR);     // and other hedgehogs dying
                }
            }
            fx.update(dt);
            soft = Math.max(soft, fx.soft().count());
            hard = Math.max(hard, fx.hard().count());
        }
        return new int[]{soft, hard};
    }

    @Test void theWorstCaseLeavesHeadroomInBothPools() {
        int soft = 0, hard = 0;
        for (float fps : RATES) for (long seed = 1; seed <= SEEDS; seed++) {
            int[] p = peaks(seed, fps);
            soft = Math.max(soft, p[0]);
            hard = Math.max(hard, p[1]);
        }
        System.out.println("HedgehogFx peaks: soft " + soft + ", hard " + hard);
        assertTrue(soft * HEADROOM <= HedgehogFx.SOFT_CAPACITY, "soft peak " + soft);
        assertTrue(hard * HEADROOM <= HedgehogFx.HARD_CAPACITY, "hard peak " + hard);
    }

    @Test void theSpecksAreBornInsideTheRimOnTheUpperHalfAndFlyOut() {
        HedgehogFx fx = new HedgehogFx(7);
        for (int i = 0; i < 40; i++) fx.speck(300, CENTRE, RADIUS);
        KimeriaParticleSystem hard = fx.hard();
        assertEquals(40, hard.count());
        for (int i = 0; i < hard.count(); i++) {
            float dx = hard.fromX(i) - 300, dy = hard.y(i) - CENTRE;
            assertTrue(Math.sqrt(dx * dx + dy * dy) <= RADIUS, "born inside the rim");
            assertTrue(dy <= 1e-3f, "on the upper half: the lower half is the ground (world Y grows down)");
        }
    }

    @Test void aClinkThrowsPaleSparksAwayFromTheBladeAndUpward() {
        HedgehogFx fx = new HedgehogFx(9);
        fx.clink(300, CENTRE, 1);
        fx.clink(100, CENTRE, -1);
        KimeriaParticleSystem hard = fx.hard();
        assertTrue(hard.count() >= 2);
        fx.update(.05f);
        for (int i = 0; i < hard.count(); i++) {
            boolean right = hard.fromX(i) > 200;
            assertTrue(right ? hard.x(i) >= hard.fromX(i) : hard.x(i) <= hard.fromX(i), "away from the blade");
            assertTrue(hard.y(i) <= hard.fromY(i) + 4.01f, "up, never down through the ground");
        }
    }
}
