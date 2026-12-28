package com.jlogicsoftware.kimeria.effects;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** #552: the room-exit portal: its oval from the exit rectangle, its streams and its fixed pools. */
class PortalFxTest {
    private static final float STEP = 1f / 60f;
    /** A pool may be at most this full at its measured peak: a full pool silently drops its oldest particle. */
    private static final float HEADROOM = .75f;

    @Test void theOvalFollowsTheExitRectangleWithinLimits() {
        PortalFx p = new PortalFx();
        p.place(100, 200, 32, 48);
        assertEquals(116f, p.centreX()); assertEquals(224f, p.centreY());
        assertEquals(24f, p.radiusY()); assertEquals(24f * PortalFx.WIDTH_RATIO, p.radiusX(), 1e-4f);
        p.place(100, 200, 32, 32);
        assertEquals(PortalFx.MIN_HALF_HEIGHT, p.radiusY(), "a 32 px exit gets the minimum half height, which reaches a few pixels over its top");
        assertEquals(232f, p.centreY() + p.radiusY(), "and stands on its bottom edge (#1244), never under it");
        p.placeDormant(100, 200, 16, 8);
        assertEquals(PortalFx.MIN_HALF_HEIGHT, p.radiusY());
        assertEquals(208f, p.centreY() + p.radiusY(), "a flat exit's oval stands on it too, not in the earth below");
        p.place(0, 0, 16, 200);
        assertEquals(PortalFx.MAX_HALF_HEIGHT, p.radiusY());
    }

    @Test void nothingSpawnsUnplacedAndClearRemovesEverything() {
        PortalFx p = new PortalFx();
        p.update(1f);
        assertEquals(0, p.motes().count() + p.light().count());
        p.place(0, 0, 32, 48);
        for (int i = 0; i < 120; i++) p.update(STEP);
        assertTrue(p.motes().count() > 0 && p.light().count() > 0);
        p.clear();
        assertEquals(0, p.motes().count() + p.light().count());
        assertTrue(!p.placed());
    }

    @Test void theParticlesStayRoundTheOvalAndPoolsNeverFill() {
        for (float dt : new float[]{1f / 30, 1f / 60, 1f / 144}) {
            PortalFx p = new PortalFx();
            p.place(500, 300, 32, 48);
            int motes = 0, light = 0;
            for (float t = 0; t < 12; t += dt) {
                p.update(dt);
                motes = Math.max(motes, p.motes().count()); light = Math.max(light, p.light().count());
                for (int i = 0; i < p.motes().count(); i++) {
                    float u = (p.motes().x(i) - 516) / (p.radiusX() * 2.2f), v = (p.motes().y(i) - 324) / (p.radiusY() * 2.2f);
                    assertTrue(u * u + v * v <= 1.001f, "a mote is within 2.2 ovals of the portal");
                }
            }
            System.out.println("PEAK portal motes " + motes + " light " + light + " dt " + dt);
            assertTrue(motes <= PortalFx.MOTE_CAPACITY * HEADROOM, "mote peak " + motes + " at dt " + dt);
            assertTrue(light <= PortalFx.LIGHT_CAPACITY * HEADROOM, "light peak " + light + " at dt " + dt);
        }
    }

    @Test void theSameSeedsGiveTheSameRun() {
        PortalFx a = new PortalFx(), b = new PortalFx();
        a.place(0, 0, 32, 48); b.place(0, 0, 32, 48);
        for (int i = 0; i < 200; i++) { a.update(STEP); b.update(STEP); }
        assertEquals(a.motes().count(), b.motes().count());
        for (int i = 0; i < a.motes().count(); i++) assertEquals(a.motes().x(i), b.motes().x(i), 0f);
    }

    /** #605: the level-end ramp is amber (red above green above blue), the room ramp stays violet (blue above red), and clear goes back to violet. */
    @Test void theLevelEndRampIsAmberAndTheRoomRampStaysViolet() {
        PortalFx p = new PortalFx();
        p.placeLevelEnd(0, 0, 16, 32);
        assertTrue(p.levelEnd());
        for (int i = 0; i < 180; i++) p.update(STEP);
        assertTrue(p.motes().count() > 0 && p.light().count() > 0);
        for (int i = 0; i < p.motes().count(); i++)
            assertTrue(p.motes().red(i) >= p.motes().green(i) && p.motes().green(i) > p.motes().blue(i), "an amber mote: red, then green, then blue");
        for (int i = 0; i < p.light().count(); i++) assertTrue(p.light().red(i) > p.light().blue(i), "amber light");
        p.place(0, 0, 32, 48);
        assertTrue(!p.levelEnd());
        for (int i = 0; i < 180; i++) p.update(STEP);
        for (int i = 0; i < p.motes().count(); i++) assertTrue(p.motes().blue(i) > p.motes().green(i), "a violet mote: blue above green");
        p.placeLevelEnd(0, 0, 16, 32);
        p.clear();
        assertTrue(!p.levelEnd());
    }

    /**
     * D205 (#854, #871): the side-room portal is the room portal in a red ramp with the red halo round it: its two pools and the halo's two peak under the headroom at every
     * frame rate, all stay round the oval, and every particle is red, and redder than the first crimson (#871): red above green and blue (violet has blue above red) and
     * green at most 0.62 of the red (the first crimson's palest step was 0.78: pink).
     */
    @Test void theSideRoomPortalIsRedWithItsHaloAndAllItsPoolsNeverFill() {
        for (float dt : new float[]{1f / 30, 1f / 60, 1f / 144}) {
            PortalFx p = new PortalFx();
            p.placeDecoy(500, 300, 32, 48);
            assertTrue(p.decoy() && !p.levelEnd());
            int motes = 0, light = 0, halo = 0, sparks = 0;
            for (float t = 0; t < 12; t += dt) {
                p.update(dt);
                motes = Math.max(motes, p.motes().count()); light = Math.max(light, p.light().count());
                halo = Math.max(halo, p.halo().count()); sparks = Math.max(sparks, p.sparks().count());
                for (int i = 0; i < p.motes().count(); i++) {
                    float u = (p.motes().x(i) - 516) / (p.radiusX() * 2.2f), v = (p.motes().y(i) - 324) / (p.radiusY() * 2.2f);
                    assertTrue(u * u + v * v <= 1.001f, "a mote is within 2.2 ovals of the portal");
                    assertRed(p.motes(), i, "a mote");
                }
                for (int i = 0; i < p.light().count(); i++) assertRed(p.light(), i, "light");
                for (int i = 0; i < p.halo().count(); i++) {
                    float u = (p.halo().x(i) - 516) / (p.radiusX() * 1.6f), v = (p.halo().y(i) - 324) / (p.radiusY() * 1.6f);
                    assertTrue(u * u + v * v <= 1.001f, "a halo dot is within 1.6 ovals of the portal");
                    assertRed(p.halo(), i, "a halo dot");
                }
                for (int i = 0; i < p.sparks().count(); i++) {
                    float u = (p.sparks().x(i) - 516) / (p.radiusX() * 1.5f), v = (p.sparks().y(i) - 324) / (p.radiusY() * 1.5f);
                    assertTrue(u * u + v * v <= 1.001f, "a halo spark is within 1.5 ovals of the portal (it drifts between 1.30 and 1.46)");
                    assertTrue(u * u + v * v >= (1.29f / 1.5f) * (1.29f / 1.5f) - .001f, "and not inside 1.29 ovals: it keeps clear of the rim");
                    assertRed(p.sparks(), i, "a halo spark");
                }
            }
            System.out.println("PEAK side-room portal motes " + motes + " light " + light + " halo " + halo + " sparks " + sparks + " dt " + dt);
            assertTrue(motes > 0 && light > 0, "the portal shows");
            assertTrue(halo > 0 && sparks > 0, "the halo shows");
            assertTrue(motes <= PortalFx.MOTE_CAPACITY * HEADROOM, "mote peak " + motes + " at dt " + dt);
            assertTrue(light <= PortalFx.LIGHT_CAPACITY * HEADROOM, "light peak " + light + " at dt " + dt);
            assertTrue(halo <= PortalFx.HALO_CAPACITY * HEADROOM, "halo peak " + halo + " at dt " + dt);
            assertTrue(sparks <= PortalFx.SPARK_CAPACITY * HEADROOM, "spark peak " + sparks + " at dt " + dt);
        }
    }

    private static void assertRed(KimeriaParticleSystem s, int i, String what) {
        assertTrue(s.red(i) > s.green(i) && s.red(i) > s.blue(i), what + " is red: red above green and blue");
        assertTrue(s.green(i) <= s.red(i) * .62f + 1e-4f, what + " is redder than the first crimson: green at most 0.62 of red, no pink");
    }

    /** Only a side-room portal has the halo: the room's own portal and the level end's have none, and the halo breathes (a dot takes the strength of the beat it is born on). */
    @Test void onlyASideRoomPortalHasAHaloAndItBreathes() {
        PortalFx plain = new PortalFx(), amber = new PortalFx(), red = new PortalFx();
        plain.place(500, 300, 32, 48);
        amber.placeLevelEnd(500, 300, 16, 32);
        red.placeDecoy(500, 300, 32, 48);
        float lo = Float.MAX_VALUE, hi = 0;
        for (int i = 0; i < 480; i++) {
            plain.update(STEP); amber.update(STEP); red.update(STEP);
            assertEquals(0, plain.halo().count() + plain.sparks().count() + amber.halo().count() + amber.sparks().count(), "no halo on the exit or the level end");
            if (i >= 120) for (int d = 0; d < red.halo().count(); d++) { lo = Math.min(lo, red.halo().red(d)); hi = Math.max(hi, red.halo().red(d)); }
        }
        assertTrue(hi > 1.5f * lo, "the halo breathes: each dot takes the strength of the beat it was born on, between " + lo + " and " + hi);
    }

    /** The side-room portal runs the same streams as the room's portal, only in another ramp: the same count at every frame, the same place for every particle; clear and a new place give the room's violet back. */
    @Test void theSideRoomPortalRunsLikeTheRoomPortalAndClearAndReplaceRestoreViolet() {
        PortalFx red = new PortalFx(), violet = new PortalFx();
        red.placeDecoy(0, 0, 32, 48); violet.place(0, 0, 32, 48);
        for (int i = 0; i < 200; i++) { red.update(STEP); violet.update(STEP); }
        assertEquals(violet.motes().count(), red.motes().count());
        assertEquals(violet.light().count(), red.light().count());
        for (int i = 0; i < red.motes().count(); i++) assertEquals(violet.motes().x(i), red.motes().x(i), 0f);
        assertTrue(red.halo().count() > 0 && red.sparks().count() > 0);
        red.clear();
        assertEquals(0, red.motes().count() + red.light().count() + red.halo().count() + red.sparks().count());
        assertFalse(red.decoy());
        red.placeDecoy(0, 0, 32, 48);
        red.place(0, 0, 32, 48);
        assertFalse(red.decoy());
        for (int i = 0; i < 180; i++) red.update(STEP);
        for (int i = 0; i < red.motes().count(); i++) assertTrue(red.motes().blue(i) > red.motes().green(i), "a portal placed over a side-room portal is violet again");
        assertEquals(0, red.halo().count() + red.sparks().count(), "and it has no halo");
    }

    /** #852 (D206): a dormant portal has its place and does nothing: no light, no sparks, no render, until it is opened. */
    @Test void aDormantPortalIsPlacedButSpawnsAndDrawsNothing() {
        PortalFx p = new PortalFx();
        p.placeDormant(500, 300, 32, 48);
        assertTrue(p.placed() && p.dormant() && !p.growing() && !p.grown());
        assertEquals(516f, p.centreX()); assertEquals(324f, p.centreY());
        for (int i = 0; i < 300; i++) p.update(STEP);
        assertEquals(0, p.motes().count() + p.light().count());
        p.open();
        assertTrue(p.growing() && !p.dormant(), "open() ends the dormancy");
    }

    /** #852 (D206): the grow takes GROW_SECONDS from GROW_FROM to the full size, only ever up, at every frame rate. */
    @Test void anOpenedPortalGrowsFromAPointToFullSizeInASecond() {
        for (float dt : new float[]{1f / 30, 1f / 60, 1f / 144}) {
            PortalFx p = new PortalFx();
            p.placeDormant(500, 300, 32, 48);
            p.open();
            assertEquals(PortalFx.GROW_FROM, p.scale(), 1e-6f);
            float last = p.scale(), t = 0;
            while (t + dt < PortalFx.GROW_SECONDS - 1e-3f) {
                p.update(dt); t += dt;
                assertTrue(p.scale() >= last, "the oval only grows");
                assertTrue(p.growing() && !p.grown(), "still growing at " + t + " s");
                last = p.scale();
            }
            assertTrue(p.scale() < 1f);
            for (int i = 0; i < 4; i++) p.update(dt);
            assertTrue(p.grown() && !p.growing() && p.scale() == 1f, "full size a second after the pull at dt " + dt);
        }
    }

    /** #852 (D206): the live streams follow the growing oval and stay under their headroom; at full size they are the plain portal's. */
    @Test void theGrowingStreamsStayInsideTheScaledOvalAndPoolsNeverFill() {
        PortalFx p = new PortalFx();
        p.placeDormant(500, 300, 32, 48);
        p.open();
        int motes = 0, light = 0;
        for (int i = 0; i < 60 * 4; i++) {
            p.update(STEP);
            motes = Math.max(motes, p.motes().count()); light = Math.max(light, p.light().count());
            float s = p.scale();
            for (int m = 0; m < p.motes().count(); m++) {
                float u = (p.motes().x(m) - 516) / (p.radiusX() * 2.2f * Math.max(s, .5f)), v = (p.motes().y(m) - 324) / (p.radiusY() * 2.2f * Math.max(s, .5f));
                if (s < .5f) continue; // the first half second the particles are tiny and near the centre: only the pools are checked
                assertTrue(u * u + v * v <= 1.001f, "a mote is within 2.2 scaled ovals at scale " + s);
            }
        }
        assertTrue(motes <= PortalFx.MOTE_CAPACITY * HEADROOM && light <= PortalFx.LIGHT_CAPACITY * HEADROOM, "motes " + motes + " light " + light);
        assertTrue(motes > 0 && light > 0);
    }

    @Test void theGrowRunsTheSameEveryTimeAndClearAndReplaceResetIt() {
        PortalFx a = new PortalFx(), b = new PortalFx();
        a.placeDormant(0, 0, 32, 48); b.placeDormant(0, 0, 32, 48);
        a.open(); b.open();
        for (int i = 0; i < 40; i++) { a.update(STEP); b.update(STEP); }
        assertEquals(a.scale(), b.scale(), 0f);
        assertEquals(a.motes().count(), b.motes().count());
        for (int i = 0; i < a.motes().count(); i++) assertEquals(a.motes().x(i), b.motes().x(i), 0f);
        a.clear();
        assertFalse(a.placed() || a.dormant() || a.growing());
        assertEquals(1f, a.scale(), 0f);
        a.open();
        assertFalse(a.growing() || a.dormant(), "open() on a cleared portal does nothing");
        b.placeDormant(0, 0, 32, 48);
        assertTrue(b.dormant() && b.scale() == PortalFx.GROW_FROM, "placed dormant again after growing: shut");
        assertEquals(0, b.motes().count() + b.light().count());
        b.place(0, 0, 32, 48);
        assertTrue(b.grown() && !b.dormant() && b.scale() == 1f, "a plain portal is full size from its first frame");
        b.open();
        assertTrue(b.grown(), "open() on a plain portal does nothing");
    }
}
