package com.jlogicsoftware.kimeria.effects;

import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pool sizes of {@link MagpieFx} (#949, D221): the worst case the game can make is a few magpies at once, their cones flying their
 * whole path shedding a spark every 10 px, then bursting on the floor, being cut or burnt in the air, while others die. The peak
 * over many seeds and frame rates must leave at least 25 % headroom, since a full pool silently drops the oldest particle.
 * The test also pins that the sparks are shed along the cone's path and that the burst stays on the floor line.
 */
class MagpieFxTest {
    private static final int MAGPIES = 3, SEEDS = 40;
    private static final float[] RATES = {30, 60, 144};
    private static final float STAGGER = .1f, TAIL = 1f, HEADROOM = 1.25f, SPARK_SPACING = 10, FLOOR = 300, CONE_Y = 200;
    /** As long a way as a cone flies: 340 px along, landing 210 px under the beak of a bird at the greatest height (#1287). */
    private static final float FAR = 340, DROP = 215, PATH = pathLength();

    private static float pathLength() {
        float[] from = new float[2], to = new float[2];
        float length = 0, step = Magpie.FLIGHT_SECONDS / 600;
        for (int i = 0; i < 600; i++) {
            Magpie.conePath(0, 0, FAR, DROP, i * step, from);
            Magpie.conePath(0, 0, FAR, DROP, (i + 1) * step, to);
            length += (float) Math.hypot(to[0] - from[0], to[1] - from[1]);
        }
        return length;
    }

    private static int[] peaks(long seed, float fps) {
        MagpieFx fx = new MagpieFx(seed);
        float dt = 1f / fps, flight = Magpie.FLIGHT_SECONDS;
        float[] sparkDue = new float[MAGPIES];
        boolean[] ended = new boolean[MAGPIES];
        boolean tip = false;
        int soft = 0, hard = 0;
        for (float t = 0; t < flight + MAGPIES * STAGGER + TAIL; t += dt) {
            for (int k = 0; k < MAGPIES; k++) {
                float local = t - k * STAGGER, x = 300 + k * 60;
                if (local < 0 || ended[k]) continue;
                if (local < flight) {
                    sparkDue[k] += PATH / flight * dt;
                    while (sparkDue[k] >= SPARK_SPACING) { sparkDue[k] -= SPARK_SPACING; tip = !tip; fx.spark(x, CONE_Y, tip); }
                } else {
                    ended[k] = true;
                    fx.burst(x, FLOOR);
                    fx.steam(x - 40, CONE_Y);          // another cone burnt by a fireball at the same moment
                    fx.cut(x + 40, CONE_Y);            // and another cut by the blade
                    fx.poof(500 + k * 30, FLOOR - 10);   // and other magpies dying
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
        System.out.println("MagpieFx peaks: soft " + soft + ", hard " + hard);
        assertTrue(soft * HEADROOM <= MagpieFx.SOFT_CAPACITY, "soft peak " + soft);
        assertTrue(hard * HEADROOM <= MagpieFx.HARD_CAPACITY, "hard peak " + hard);
    }

    @Test void theSparksAreShedWhereTheConeIs() {
        MagpieFx fx = new MagpieFx(7);
        for (int i = 0; i < 20; i++) fx.spark(300 + i, CONE_Y, (i & 1) == 0);
        KimeriaParticleSystem hard = fx.hard();
        assertEquals(20, hard.count());
        for (int i = 0; i < hard.count(); i++) {
            assertEquals(300 + i, hard.fromX(i), .01f, "born at the cone");
            assertEquals(CONE_Y, hard.y(i), .01f, "at the cone's height");
        }
    }

    @Test void theBurstStaysOnTheFloorLine() {
        MagpieFx fx = new MagpieFx(11);
        fx.burst(400, FLOOR);
        KimeriaParticleSystem hard = fx.hard(), soft = fx.soft();
        assertTrue(hard.count() > 0 && soft.count() > 0, "scales and dust");
        for (int i = 0; i < hard.count(); i++) assertTrue(hard.y(i) <= FLOOR, "born on or above the floor, never under it");
        for (int i = 0; i < soft.count(); i++) assertTrue(soft.y(i) <= FLOOR, "the dust too");
    }
}
