package com.jlogicsoftware.kimeria.effects;

import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.enemy.BossAttacks;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The forest boss's particles (#625, D157; D204): the pools hold the measured peaks, the blow stays inside the dome that kills and
 * the head-stomp blast inside its zone. Both are the same explosion (D204), the blow's at the size of its dome.
 */
class BossFxTest {
    private static final float RADIUS_X = BossAttacks.BLOW_WIDTH / 2, RADIUS_Y = BossAttacks.BLOW_HEIGHT;
    private static final float FLOOR = 304, CENTRE = 2860, MIDDLE = FLOOR - 14;
    private static final int SEEDS = 40;
    /** The head-stomp blast: the zone's radii round the body centre, the body centre's height and the clear ground it is cut off at. */
    private static final float STOMP_RX = BossAttacks.STOMP_BLAST_WIDTH / 2, STOMP_RY = BossAttacks.STOMP_BLAST_HEIGHT;
    private static final float BODY_CENTRE_Y = FLOOR - 23, GROUND_FROM = 2688, GROUND_TO = 2968;

    /** The blow's specks at their quickening rate through {@code warning} seconds, then the burst on top of the specks still alive; returns the peaks. */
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
        soft = Math.max(soft, fx.soft().count());
        hard = Math.max(hard, fx.hard().count());
        for (float clock = 0; clock < .3f; clock += dt) { // the burst's first frames hold the peak
            fx.update(dt);
            soft = Math.max(soft, fx.soft().count());
            hard = Math.max(hard, fx.hard().count());
        }
        return new int[]{soft, hard};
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
        int soft = 0, hard = 0, blowSoft = 0, blowHard = 0;
        for (long seed = 1; seed <= SEEDS; seed++)
            for (int fps : new int[]{30, 60, 144})
                for (float assist : new float[]{1f, 1.5f}) {
                    int[] peaks = blow(new BossFx(seed), fps, TrapWarnings.BOSS_BLOW_WARNING_SECONDS * assist);
                    blowSoft = Math.max(blowSoft, peaks[0]);
                    blowHard = Math.max(blowHard, peaks[1]);
                    soft = Math.max(soft, peaks[0]);
                    hard = Math.max(hard, peaks[1]);
                    hard = Math.max(hard, roots(new BossFx(seed), fps, TrapWarnings.BOSS_ROOTS_WARNING_SECONDS * assist));
                    int[] stomp = stomp(new BossFx(seed), fps, TrapWarnings.BOSS_STOMP_BLAST_WARNING_SECONDS * (assist > 1 ? 2 : 1),
                        CENTRE, GROUND_FROM, GROUND_TO);
                    soft = Math.max(soft, stomp[0]);
                    hard = Math.max(hard, stomp[1]);
                }
        System.out.println("BossFx peaks: soft " + soft + ", hard " + hard + " (blow alone: soft " + blowSoft + ", hard " + blowHard + ")");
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

    @Test void everyParticleOfTheBlowStaysInsideTheDomeOverTheFloorAndOnlyUsesTheReservedColours() {
        for (long seed = 1; seed <= SEEDS; seed++) {
            BossFx fx = new BossFx(seed);
            fx.burst(CENTRE, FLOOR);
            for (int frame = 0; frame < 90; frame++) {
                for (int i = 0; i < fx.hard().count(); i++) {
                    float x = (fx.hard().x(i) - CENTRE) / RADIUS_X, y = (fx.hard().y(i) - FLOOR) / RADIUS_Y;
                    String at = "seed " + seed + " frame " + frame + ": " + fx.hard().x(i) + " " + fx.hard().y(i) + " kind " + fx.hard().kind(i);
                    assertTrue(x * x + y * y <= 1.001f, at);
                    assertTrue(fx.hard().y(i) <= FLOOR, at);
                    assertTrue(inColours(fx, i), "a colour that is not reserved, " + at);
                }
                fx.update(1f / 60f);
            }
            assertEquals(0, fx.hard().count(), "nothing outlives a second and a half");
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
        boolean pale = Math.abs(r - .902f) < .001f && Math.abs(g - .918f) < .001f && Math.abs(b - .478f) < .001f; // e6ea7a, the eyes' light tint
        boolean bark = (Math.abs(r - .541f) < .001f && Math.abs(g - .353f) < .001f) || (Math.abs(r - .290f) < .001f && Math.abs(g - .180f) < .001f)
            || (Math.abs(r - .937f) < .001f && Math.abs(g - .902f) < .001f);
        return blow || white || pale || bark;
    }

    @Test void everyParticleOfTheStompBlastStaysInsideTheZoneOverTheFloorAndOnlyUsesTheReservedColours() {
        for (long seed = 1; seed <= SEEDS; seed++)
            for (float[] ground : new float[][]{{GROUND_FROM, GROUND_TO}, {CENTRE - 20, CENTRE + 20}, {CENTRE - 60, 3500},
                {CENTRE - 150, CENTRE + 12}, {CENTRE - 12, CENTRE + 150}}) {
                BossFx fx = new BossFx(seed);
                fx.stompBlast(CENTRE, BODY_CENTRE_Y, FLOOR, ground[0], ground[1]);
                for (int frame = 0; frame < 90; frame++) {
                    for (int i = 0; i < fx.hard().count(); i++) {
                        float x = (fx.hard().x(i) - CENTRE) / STOMP_RX, y = (fx.hard().y(i) - BODY_CENTRE_Y) / STOMP_RY;
                        String at = "seed " + seed + " frame " + frame + ": " + fx.hard().x(i) + " " + fx.hard().y(i) + " kind " + fx.hard().kind(i) + " from " + fx.hard().fromX(i) + " " + fx.hard().fromY(i) + " life " + fx.hard().maxLife(i);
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

    /** The soft blobs wear the burst's colours (white, the tints of {@code b8bc00}) or a neutral grey for smoke and dust, and nothing else. */
    /** A chunk that lands on the zone's rim: near x 200, where the boss's room lies once it has its own map (#977), its share of the radius rounds to over 1. */
    @Test void aChunkOnTheRimLandsSomewhereAtEveryPlaceOfTheBoss() {
        for (int seed = 0; seed < SEEDS * 10; seed++) {
            float centre = 200 + seed * .0137f;
            BossFx fx = new BossFx(seed);
            fx.stompBlast(centre, BODY_CENTRE_Y, FLOOR, centre - 200, centre + 200);
            for (int frame = 0; frame < 10; frame++) {
                for (int i = 0; i < fx.hard().count(); i++)
                    assertTrue(Float.isFinite(fx.hard().x(i)) && Float.isFinite(fx.hard().y(i)), "seed " + seed + " frame " + frame + " particle " + i + ": " + fx.hard().x(i) + ", " + fx.hard().y(i));
                fx.update(1 / 60f);
            }
        }
    }

    private static boolean softInColours(BossFx fx, int i) {
        float r = fx.soft().red(i), g = fx.soft().green(i), b = fx.soft().blue(i);
        boolean white = r == 1f && g == 1f && b == 1f;
        boolean pale = Math.abs(r - .902f) < .001f && Math.abs(g - .918f) < .001f && Math.abs(b - .478f) < .001f; // e6ea7a
        boolean deep = Math.abs(r - .541f) < .001f && Math.abs(g - .557f) < .001f && b == 0f; // 8a8e00
        boolean grey = Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) < .12f && r < .6f && b < .6f;
        return white || pale || deep || grey;
    }

    @Test void everySoftBlobOfTheStompBlastLiesInsideTheZonesBoxWhileItIsSeenAndKeepsToTheReservedColours() {
        for (long seed = 1; seed <= SEEDS; seed++)
            for (float[] ground : new float[][]{{GROUND_FROM, GROUND_TO}, {CENTRE - 20, CENTRE + 20}, {CENTRE - 60, 3500},
                {CENTRE - 150, CENTRE + 12}, {CENTRE - 12, CENTRE + 150}}) {
                BossFx fx = new BossFx(seed);
                fx.stompBlast(CENTRE, BODY_CENTRE_Y, FLOOR, ground[0], ground[1]);
                for (int frame = 0; frame < 90; frame++) {
                    for (int i = 0; i < fx.soft().count(); i++) {
                        String at = "seed " + seed + " frame " + frame + " blob " + i;
                        assertTrue(softInColours(fx, i), "a colour that is not reserved, " + at);
                        if (fx.soft().alpha(i) < .2f) continue; // the soft edge of a fading puff is not the place it is seen at
                        float w = fx.soft().drawWidth(i) / 2, h = fx.soft().drawHeight(i);
                        boolean dome = fx.soft().kind(i) == KimeriaParticleSystem.KIND_DOME;
                        float x = fx.soft().x(i), y = fx.soft().y(i), top = dome ? y - h : y - h / 2, bottom = dome ? y : y + h / 2;
                        assertTrue(x - w >= ground[0] - .01f && x + w <= ground[1] + .01f, "the box leaves the clear ground, " + at);
                        assertTrue(top >= BODY_CENTRE_Y - STOMP_RY - .01f && bottom <= FLOOR + .01f, "the box leaves the zone's height, " + at);
                    }
                    fx.update(1f / 60f);
                }
                assertEquals(0, fx.soft().count(), "nothing outlives a second and a half");
            }
    }

    /** The shockwave ring's streaks are born on a ring 30 % of the zone's radii round the body centre; every other spark within a few px of it. */
    private static boolean ringStreak(BossFx fx, int i) {
        float across = (fx.hard().fromX(i) - CENTRE) / STOMP_RX, up = (fx.hard().fromY(i) - BODY_CENTRE_Y) / STOMP_RY;
        return fx.hard().kind(i) == KimeriaParticleSystem.KIND_SPARK && across * across + up * up > .08f;
    }

    @Test void theBlastIsAnExplosionNotARing() {
        BossFx fx = new BossFx(11);
        fx.stompBlast(CENTRE, BODY_CENTRE_Y, FLOOR, GROUND_FROM, GROUND_TO);
        float bigGlow = 0, lifeMin = 9, lifeMax = 0, sizeMax = 0;
        int rising = 0, falling = 0, left = 0, right = 0;
        for (int i = 0; i < fx.soft().count(); i++)
            if (fx.soft().kind(i) == KimeriaParticleSystem.KIND_GLOW) bigGlow = Math.max(bigGlow, fx.soft().drawWidth(i));
        for (int i = 0; i < fx.hard().count(); i++) {
            if (fx.hard().kind(i) == KimeriaParticleSystem.KIND_SPARK && !ringStreak(fx, i)) {
                lifeMin = Math.min(lifeMin, fx.hard().maxLife(i));
                lifeMax = Math.max(lifeMax, fx.hard().maxLife(i));
                if (fx.hard().x(i) < CENTRE - 1) left++; else right++;
            }
            sizeMax = Math.max(sizeMax, fx.hard().drawSize(i));
        }
        assertTrue(bigGlow >= 90, "a fireball of 90 px or more: " + bigGlow);
        assertTrue(sizeMax >= 4, "debris of 4 px or more reads on the dark forest: " + sizeMax);
        assertTrue(lifeMax - lifeMin >= .15f, "sparks live at very different paces: " + lifeMin + " to " + lifeMax);
        // After the first frames the chunks have flown up and fall back: a gravity arc, higher than both its ends.
        float highest = 0;
        for (int frame = 0; frame < 20; frame++) {
            for (int i = 0; i < fx.hard().count(); i++)
                if (fx.hard().kind(i) == KimeriaParticleSystem.KIND_FLAME && fx.hard().maxLife(i) > .45f)
                    highest = Math.max(highest, Math.min(fx.hard().fromY(i), FLOOR) - fx.hard().y(i));
            fx.update(1f / 60f);
        }
        assertTrue(highest >= 20, "chunks are thrown up: " + highest);
        assertTrue(left > 0 && right > 0);
    }

    @Test void theRingReachesTheRimAndThePopsGoOffLaterEachAtItsOwnMoment() {
        BossFx fx = new BossFx(5);
        fx.stompBlast(CENTRE, BODY_CENTRE_Y, FLOOR, GROUND_FROM, GROUND_TO);
        float widest = 0;
        int born = 0;
        float firstPop = -1, lastPop = -1;
        for (int frame = 1; frame <= 40; frame++) {
            fx.update(1f / 120f);
            float clock = frame / 120f;
            int fresh = 0;
            for (int i = 0; i < fx.soft().count(); i++) if (fx.soft().maxLife(i) - fx.soft().life(i) < 1.5f / 120f && frame > 1) fresh++;
            if (fresh > 0) { if (firstPop < 0) firstPop = clock; lastPop = clock; born += fresh; }
            for (int i = 0; i < fx.hard().count(); i++)
                if (ringStreak(fx, i)) widest = Math.max(widest, Math.abs(fx.hard().x(i) - CENTRE));
        }
        assertTrue(widest >= STOMP_RX - 6, "the ring reaches the rim: " + widest);
        assertEquals(3, born, "three pops");
        assertTrue(firstPop >= .03f && lastPop <= .13f && lastPop > firstPop, "40 to 120 ms after the first: " + firstPop + " to " + lastPop);
    }

    @Test void aSeedRepeatsTheBlastToTheFloatAndTwoSeedsDiffer() {
        BossFx a = new BossFx(21), b = new BossFx(21), c = new BossFx(22);
        for (BossFx fx : new BossFx[]{a, b, c}) {
            fx.stompBlast(CENTRE, BODY_CENTRE_Y, FLOOR, GROUND_FROM, GROUND_TO);
            for (int i = 0; i < 12; i++) fx.update(1f / 60f);
        }
        assertEquals(a.hard().count(), b.hard().count());
        assertEquals(a.soft().count(), b.soft().count());
        boolean differs = false;
        for (int i = 0; i < a.hard().count(); i++) {
            assertEquals(a.hard().x(i), b.hard().x(i));
            assertEquals(a.hard().y(i), b.hard().y(i));
            if (i < c.hard().count() && a.hard().x(i) != c.hard().x(i)) differs = true;
        }
        assertTrue(differs);
    }

    @Test void everySoftBlobOfTheBlowLiesInsideTheDomesBoxWhileItIsSeenAndKeepsToTheReservedColours() {
        for (long seed = 1; seed <= SEEDS; seed++) {
            BossFx fx = new BossFx(seed);
            fx.burst(CENTRE, FLOOR);
            for (int frame = 0; frame < 90; frame++) {
                for (int i = 0; i < fx.soft().count(); i++) {
                    String at = "seed " + seed + " frame " + frame + " blob " + i;
                    assertTrue(softInColours(fx, i), "a colour that is not reserved, " + at);
                    if (fx.soft().alpha(i) < .2f) continue;
                    float w = fx.soft().drawWidth(i) / 2, h = fx.soft().drawHeight(i);
                    boolean dome = fx.soft().kind(i) == KimeriaParticleSystem.KIND_DOME;
                    float x = fx.soft().x(i), y = fx.soft().y(i), top = dome ? y - h : y - h / 2, bottom = dome ? y : y + h / 2;
                    assertTrue(x - w >= CENTRE - RADIUS_X - .01f && x + w <= CENTRE + RADIUS_X + .01f, "the box leaves the dome's width, " + at);
                    assertTrue(top >= FLOOR - RADIUS_Y - .01f && bottom <= FLOOR + .01f, "the box leaves the dome's height, " + at);
                }
                fx.update(1f / 60f);
            }
            assertEquals(0, fx.soft().count(), "nothing outlives a second and a half");
        }
    }

    @Test void theBlowIsAnExplosionNotADomeOfEvenDots() {
        BossFx fx = new BossFx(11);
        fx.burst(CENTRE, FLOOR);
        float bigGlow = 0, domeFlash = 0, lifeMin = 9, lifeMax = 0, sizeMax = 0, widest = 0;
        int left = 0, right = 0;
        for (int i = 0; i < fx.soft().count(); i++) {
            if (fx.soft().kind(i) == KimeriaParticleSystem.KIND_GLOW) bigGlow = Math.max(bigGlow, fx.soft().drawWidth(i));
            else if (fx.soft().kind(i) == KimeriaParticleSystem.KIND_DOME) domeFlash = Math.max(domeFlash, fx.soft().drawWidth(i));
        }
        for (int i = 0; i < fx.hard().count(); i++) {
            if (fx.hard().kind(i) == KimeriaParticleSystem.KIND_SPARK) {
                lifeMin = Math.min(lifeMin, fx.hard().maxLife(i));
                lifeMax = Math.max(lifeMax, fx.hard().maxLife(i));
                if (fx.hard().x(i) < CENTRE - 1) left++; else right++;
            }
            sizeMax = Math.max(sizeMax, fx.hard().drawSize(i));
        }
        assertTrue(bigGlow >= 30, "a fireball blob of 30 px or more (the old flash's core was 28): " + bigGlow);
        assertTrue(domeFlash >= 70, "a flash on the floor that spans most of the dome (the old one was 56): " + domeFlash);
        assertTrue(sizeMax >= 4, "debris of 4 px or more reads on the dark forest: " + sizeMax);
        assertTrue(lifeMax - lifeMin >= .15f, "sparks live at very different paces: " + lifeMin + " to " + lifeMax);
        assertTrue(fx.hard().count() >= 72, "at least the old burst's 72 particles: " + fx.hard().count());
        assertTrue(left > 0 && right > 0);
        float highest = 0;
        for (int frame = 0; frame < 20; frame++) {
            for (int i = 0; i < fx.hard().count(); i++) {
                widest = Math.max(widest, Math.abs(fx.hard().x(i) - CENTRE));
                if (fx.hard().kind(i) == KimeriaParticleSystem.KIND_FLAME && fx.hard().maxLife(i) > .45f)
                    highest = Math.max(highest, Math.min(fx.hard().fromY(i), FLOOR) - fx.hard().y(i));
            }
            fx.update(1f / 60f);
        }
        assertTrue(widest >= RADIUS_X - 8, "it reaches the dome's rim: " + widest);
        assertTrue(highest >= 10, "chunks are thrown up and fall back: " + highest);
    }

    @Test void theBlowsPopsGoOffLaterEachAtItsOwnMoment() {
        BossFx fx = new BossFx(5);
        fx.burst(CENTRE, FLOOR);
        int born = 0;
        float firstPop = -1, lastPop = -1;
        for (int frame = 1; frame <= 40; frame++) {
            fx.update(1f / 120f);
            float clock = frame / 120f;
            int fresh = 0;
            for (int i = 0; i < fx.soft().count(); i++) if (fx.soft().maxLife(i) - fx.soft().life(i) < 1.5f / 120f && frame > 1) fresh++;
            if (fresh > 0) { if (firstPop < 0) firstPop = clock; lastPop = clock; born += fresh; }
        }
        assertEquals(3, born, "three pops");
        assertTrue(firstPop >= .03f && lastPop <= .13f && lastPop > firstPop, "40 to 120 ms after the first: " + firstPop + " to " + lastPop);
    }

    @Test void aSeedRepeatsTheBlowToTheFloat() {
        BossFx a = new BossFx(21), b = new BossFx(21), c = new BossFx(22);
        for (BossFx fx : new BossFx[]{a, b, c}) {
            fx.burst(CENTRE, FLOOR);
            for (int i = 0; i < 12; i++) fx.update(1f / 60f);
        }
        assertEquals(a.hard().count(), b.hard().count());
        assertEquals(a.soft().count(), b.soft().count());
        boolean differs = false;
        for (int i = 0; i < a.hard().count(); i++) {
            assertEquals(a.hard().x(i), b.hard().x(i));
            assertEquals(a.hard().y(i), b.hard().y(i));
            if (i < c.hard().count() && a.hard().x(i) != c.hard().x(i)) differs = true;
        }
        assertTrue(differs);
    }

    @Test void theStompBlastIsBiggerThanTheBlowsBurstAndTheSameEffect() {
        BossFx blow = new BossFx(3), stomp = new BossFx(3);
        blow.burst(CENTRE, FLOOR);
        stomp.stompBlast(CENTRE, BODY_CENTRE_Y, FLOOR, GROUND_FROM, GROUND_TO);
        float widest = 0, flash = 0, blowFlash = 0;
        for (int i = 0; i < stomp.hard().count(); i++) widest = Math.max(widest, Math.abs(stomp.hard().x(i) - CENTRE));
        for (int i = 0; i < blow.soft().count(); i++) blowFlash = Math.max(blowFlash, blow.soft().drawWidth(i));
        for (int i = 0; i < stomp.soft().count(); i++) flash = Math.max(flash, stomp.soft().drawWidth(i));
        assertTrue(flash >= 1.5f * blowFlash && flash <= 3 * blowFlash, "the stomp's flash is 1.5 to 3 times the blow's: " + blowFlash + " -> " + flash);
        assertTrue(stomp.hard().count() >= 1.5f * blow.hard().count() && stomp.hard().count() <= 8 * blow.hard().count(),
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
