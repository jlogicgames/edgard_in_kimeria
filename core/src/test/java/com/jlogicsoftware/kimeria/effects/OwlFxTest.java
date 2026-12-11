package com.jlogicsoftware.kimeria.effects;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pool sizes of {@link OwlFx} (#955, D250): the worst case the game can make is a few owls diving at once, each shedding a feather
 * every 12 px and throwing its launch ring, while others are killed. The peak over many seeds and frame rates must leave at least
 * 25 % headroom, since a full pool silently drops the oldest particle.
 */
class OwlFxTest {
    private static final int OWLS = 3, SEEDS = 40;
    private static final float[] RATES = {30, 60, 144};
    private static final float STAGGER = .1f, TAIL = 1f, HEADROOM = 1.25f, SHED_SPACING = 12, PATH = 240, DIVE = .35f, FLOOR = 300;

    private static int[] peaks(long seed, float fps) {
        OwlFx fx = new OwlFx(seed);
        float dt = 1f / fps;
        float[] due = new float[OWLS];
        boolean[] started = new boolean[OWLS], ended = new boolean[OWLS];
        boolean pale = false;
        int soft = 0, hard = 0;
        for (float t = 0; t < DIVE + OWLS * STAGGER + TAIL; t += dt) {
            for (int k = 0; k < OWLS; k++) {
                float local = t - k * STAGGER, x = 300 + k * 60;
                if (local < 0 || ended[k]) continue;
                if (!started[k]) { started[k] = true; fx.launch(x, 100); }
                if (local < DIVE) {
                    due[k] += PATH / DIVE * dt;
                    while (due[k] >= SHED_SPACING) { due[k] -= SHED_SPACING; pale = !pale; fx.shed(x, 100, pale); }
                } else {
                    ended[k] = true;
                    fx.poof(x, FLOOR - 10);
                    fx.poof(x + 30, FLOOR - 10);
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
        System.out.println("OwlFx peaks: soft " + soft + ", hard " + hard);
        assertTrue(soft * HEADROOM <= OwlFx.SOFT_CAPACITY, "soft peak " + soft);
        assertTrue(hard * HEADROOM <= OwlFx.HARD_CAPACITY, "hard peak " + hard);
    }

    @Test void theFeathersAreShedWhereTheOwlIs() {
        OwlFx fx = new OwlFx(7);
        for (int i = 0; i < 20; i++) fx.shed(300 + i, 120, (i & 1) == 0);
        KimeriaParticleSystem hard = fx.hard();
        assertEquals(20, hard.count());
        for (int i = 0; i < hard.count(); i++) {
            assertEquals(300 + i, hard.fromX(i), .01f);
            assertEquals(120, hard.y(i), .01f);
        }
    }

    @Test void thePoofStaysOnOrAboveTheFloorLineForTheFeathers() {
        OwlFx fx = new OwlFx(11);
        fx.poof(400, FLOOR - 10);
        KimeriaParticleSystem hard = fx.hard();
        assertTrue(hard.count() > 0 && fx.soft().count() > 0);
        for (int i = 0; i < hard.count(); i++) assertTrue(hard.y(i) <= FLOOR, "feathers end on the floor, never under it");
    }

    @Test void clearEmptiesBothPools() {
        OwlFx fx = new OwlFx(3);
        fx.launch(10, 10);
        fx.poof(10, 10);
        fx.clear();
        assertEquals(0, fx.soft().count());
        assertEquals(0, fx.hard().count());
    }
}
