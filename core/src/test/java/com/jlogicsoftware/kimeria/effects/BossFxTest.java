package com.jlogicsoftware.kimeria.effects;

import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.enemy.BossAttacks;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The forest boss's particles (#625, D157; D204): the pools hold the measured peaks, the blow stays inside the dome that kills and
 * the head-stomp blast inside its zone.
 */
class BossFxTest {
    private static final float RADIUS_X = BossAttacks.BLOW_WIDTH / 2, RADIUS_Y = BossAttacks.BLOW_HEIGHT;
    private static final float FLOOR = 304, CENTRE = 2860, MIDDLE = FLOOR - 14;
    private static final int SEEDS = 40;
    /** The head-stomp blast: the zone's radii round the body centre, the body centre's height and the clear ground it is cut off at. */
    private static final float STOMP_RX = BossAttacks.STOMP_BLAST_WIDTH / 2, STOMP_RY = BossAttacks.STOMP_BLAST_HEIGHT;
    private static final float BODY_CENTRE_Y = FLOOR - 23, GROUND_FROM = 2688, GROUND_TO = 2968;

    /** The blow's specks at their quickening rate through {@code warning} seconds, then the burst; returns the peaks. */
    private static int[] blow(BossFx fx, int fps, float warning) {
        float dt = 1f / fps, due = 0;
        int soft = 0, hard = 0;
        for (float clock = 0; clock < warning; clock += dt) {
            due += (50 + 100 * clock / warning) * dt;
            while (due >= 1) { due -= 1; fx.speck(CENTRE, MIDDLE, FLOOR); }
            hard = Math.max(hard, fx.hard().count());
            fx.update(dt);
        }
        fx.burst(CENTRE, FLOOR);
        return new int[]{Math.max(soft, fx.soft().count()), Math.max(hard, fx.hard().count())};
    }

    /**
     * The head-stomp tell's specks at their quickening rate through {@code warning} seconds, then the blast on top of the specks still
     * alive; returns the peaks. The hero is dead in the worst case: nothing else clears the pools.
     */
    private static int[] stomp(BossFx fx, int fps, float warning, float centre, float from, float to) {
        float dt = 1f / fps, due = 0;
        int soft = 0, hard = 0;
        for (float clock = 0; clock < warning; clock += dt) {
            due += (60 + 120 * Math.min(1f, clock / TrapWarnings.BOSS_STOMP_BLAST_WARNING_SECONDS)) * dt;
            while (due >= 1) { due -= 1; fx.stompSpeck(centre, BODY_CENTRE_Y, FLOOR, from, to); }
            hard = Math.max(hard, fx.hard().count());
            fx.update(dt);
        }
        fx.stompBlast(centre, BODY_CENTRE_Y, FLOOR, from, to);
        soft = Math.max(soft, fx.soft().count());
        hard = Math.max(hard, fx.hard().count());
        for (float clock = 0; clock < .3f; clock += dt) { // the next stomp series can not come sooner, but the burst's first frames hold the peak
            fx.update(dt);
            soft = Math.max(soft, fx.soft().count());
            hard = Math.max(hard, fx.hard().count());
        }
        return new int[]{soft, hard};
    }

    /** Five roots hopping soil through the warning, then shedding their chips; returns the peak. */
    private static int roots(BossFx fx, int fps, float warning) {
        float dt = 1f / fps, due = 0;
        int hard = 0;
        for (float clock = 0; clock < warning + .4f; clock += dt) {
            due += dt;
            while (clock < warning && due >= LanceRoot.HOP_PERIOD) {
                due -= LanceRoot.HOP_PERIOD;
                for (int i = 0; i < BossAttacks.ROOTS; i++) fx.soil(CENTRE + i * BossAttacks.ROOT_SPACING, FLOOR - 2);
            }
            hard = Math.max(hard, fx.hard().count());
            fx.update(dt);
        }
        for (int i = 0; i < BossAttacks.ROOTS; i++)
            fx.bark(CENTRE + i * BossAttacks.ROOT_SPACING, FLOOR, BossAttacks.ROOT_HEIGHT, 8, LanceRoot.CHIPS);
        return Math.max(hard, fx.hard().count());
    }

    @Test void thePoolsHoldTheMeasuredPeaks() {
        int soft = 0, hard = 0;
        for (long seed = 1; seed <= SEEDS; seed++)
            for (int fps : new int[]{30, 60, 144})
                for (float assist : new float[]{1f, 1.5f}) {
                    int[] peaks = blow(new BossFx(seed), fps, TrapWarnings.BOSS_BLOW_WARNING_SECONDS * assist);
                    soft = Math.max(soft, peaks[0]);
                    hard = Math.max(hard, peaks[1]);
                    hard = Math.max(hard, roots(new BossFx(seed), fps, TrapWarnings.BOSS_ROOTS_WARNING_SECONDS * assist));
                    int[] stomp = stomp(new BossFx(seed), fps, TrapWarnings.BOSS_STOMP_BLAST_WARNING_SECONDS * (assist > 1 ? 2 : 1),
                        CENTRE, GROUND_FROM, GROUND_TO);
                    soft = Math.max(soft, stomp[0]);
                    hard = Math.max(hard, stomp[1]);
                }
        System.out.println("BossFx peaks: soft " + soft + ", hard " + hard);
        assertTrue(soft * 1.25f <= BossFx.SOFT_CAPACITY, "soft " + soft);
        assertTrue(hard * 1.25f <= BossFx.HARD_CAPACITY, "hard " + hard);
    }

    @Test void everySpeckIsBornOnTheDomeRimAndDrawnIn() {
        BossFx fx = new BossFx(7);
        for (int i = 0; i < 100; i++) {
            fx.speck(CENTRE, MIDDLE, FLOOR);
            int last = fx.hard().count() - 1;
            float x = (fx.hard().x(last) - CENTRE) / RADIUS_X, y = (fx.hard().y(last) - FLOOR) / RADIUS_Y;
            assertEquals(1, x * x + y * y, .001f);
            assertTrue(fx.hard().y(last) <= FLOOR, "over the floor line");
        }
    }

    @Test void everyParticleOfTheBurstStaysInsideTheDomeAndIsYellowGreen() {
        for (long seed = 1; seed <= SEEDS; seed++) {
            BossFx fx = new BossFx(seed);
            fx.burst(CENTRE, FLOOR);
            for (int frame = 0; frame < 60; frame++) {
                for (int i = 0; i < fx.hard().count(); i++) {
                    float x = (fx.hard().x(i) - CENTRE) / RADIUS_X, y = (fx.hard().y(i) - FLOOR) / RADIUS_Y;
                    assertTrue(x * x + y * y <= 1.001f, "seed " + seed + " frame " + frame + ": " + fx.hard().x(i) + " " + fx.hard().y(i));
                    assertTrue(fx.hard().y(i) <= FLOOR);
                    assertEquals(BossFx.BLOW_R, fx.hard().red(i), .001f);
                    assertEquals(BossFx.BLOW_G, fx.hard().green(i), .001f);
                    assertEquals(BossFx.BLOW_B, fx.hard().blue(i), .001f);
                }
                fx.update(1f / 60f);
            }
            assertEquals(0, fx.hard().count(), "nothing outlives a second");
        }
    }

    @Test void everyStompSpeckIsBornOnTheZoneRimAndDrawnIn() {
        BossFx fx = new BossFx(7);
        for (int i = 0; i < 200; i++) {
            fx.stompSpeck(CENTRE, BODY_CENTRE_Y, FLOOR, GROUND_FROM, GROUND_TO);
            int last = fx.hard().count() - 1;
            float x = (fx.hard().x(last) - CENTRE) / STOMP_RX, y = (fx.hard().y(last) - BODY_CENTRE_Y) / STOMP_RY;
            assertEquals(1, x * x + y * y, .001f);
            assertTrue(fx.hard().y(last) <= FLOOR + .01f, "over the floor line");
        }
    }

    private static boolean inColours(BossFx fx, int i) {
        float r = fx.hard().red(i), g = fx.hard().green(i), b = fx.hard().blue(i);
        boolean blow = Math.abs(r - BossFx.BLOW_R) < .001f && Math.abs(g - BossFx.BLOW_G) < .001f && Math.abs(b - BossFx.BLOW_B) < .001f;
        boolean white = r == 1f && g == 1f && b == 1f;
        boolean bark = (Math.abs(r - .541f) < .001f && Math.abs(g - .353f) < .001f) || (Math.abs(r - .290f) < .001f && Math.abs(g - .180f) < .001f)
            || (Math.abs(r - .937f) < .001f && Math.abs(g - .902f) < .001f);
        return blow || white || bark;
    }

    @Test void everyParticleOfTheStompBlastStaysInsideTheZoneOverTheFloorAndOnlyUsesTheReservedColours() {
        for (long seed = 1; seed <= SEEDS; seed++)
            for (float[] ground : new float[][]{{GROUND_FROM, GROUND_TO}, {CENTRE - 20, CENTRE + 20}, {CENTRE - 60, 3500}}) {
                BossFx fx = new BossFx(seed);
                fx.stompBlast(CENTRE, BODY_CENTRE_Y, FLOOR, ground[0], ground[1]);
                for (int frame = 0; frame < 90; frame++) {
                    for (int i = 0; i < fx.hard().count(); i++) {
                        float x = (fx.hard().x(i) - CENTRE) / STOMP_RX, y = (fx.hard().y(i) - BODY_CENTRE_Y) / STOMP_RY;
                        String at = "seed " + seed + " frame " + frame + ": " + fx.hard().x(i) + " " + fx.hard().y(i);
                        assertTrue(x * x + y * y <= 1.001f, at);
                        assertTrue(fx.hard().y(i) <= FLOOR, at);
                        assertTrue(fx.hard().x(i) >= ground[0] && fx.hard().x(i) <= ground[1], "outside the clear ground, " + at);
                        assertTrue(inColours(fx, i), "a colour that is not reserved, " + at);
                    }
                    fx.update(1f / 60f);
                }
                assertEquals(0, fx.hard().count(), "nothing outlives a second and a half");
            }
    }

    @Test void theStompBlastIsTwoToThreeTimesTheBlowsBurst() {
        BossFx blow = new BossFx(3), stomp = new BossFx(3);
        blow.burst(CENTRE, FLOOR);
        stomp.stompBlast(CENTRE, BODY_CENTRE_Y, FLOOR, GROUND_FROM, GROUND_TO);
        float widest = 0, flash = 0, blowWidest = 0;
        for (int i = 0; i < stomp.hard().count(); i++) widest = Math.max(widest, Math.abs(stomp.hard().x(i) - CENTRE));
        for (int i = 0; i < blow.hard().count(); i++) blowWidest = Math.max(blowWidest, Math.abs(blow.hard().x(i) - CENTRE));
        for (int i = 0; i < stomp.soft().count(); i++) flash = Math.max(flash, stomp.soft().drawWidth(i));
        assertTrue(flash >= 2 * 56 && flash <= 3 * 56, "the flash is 2 to 3 times the blow's 56 px: " + flash);
        assertTrue(stomp.hard().count() >= 2 * blow.hard().count() && stomp.hard().count() <= 8 * blow.hard().count(),
            blow.hard().count() + " -> " + stomp.hard().count());
        assertTrue(widest > 0 && widest <= STOMP_RX);
    }

    @Test void clearEmptiesBothPools() {
        BossFx fx = new BossFx(3);
        fx.burst(CENTRE, FLOOR);
        fx.clear();
        assertEquals(0, fx.soft().count() + fx.hard().count());
    }
}
