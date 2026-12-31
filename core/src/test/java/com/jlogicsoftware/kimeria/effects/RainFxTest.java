package com.jlogicsoftware.kimeria.effects;

import com.badlogic.gdx.math.Rectangle;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The Swamp's drizzle (#781) over a floor at y 304 with water beside it: its count, what lands and where, and that it never stops. */
class RainFxTest {
    private static final float STEP = 1 / 60f, FLOOR = 304, WATER = 320, SHORE = 600;
    private static final Rectangle ROOM = new Rectangle(0, 0, 1280, 368);
    private static final RainFx.Ground GROUND = new RainFx.Ground() {
        @Override public float landing(float x, float from, float to) { float top = x < SHORE ? FLOOR : WATER; return top >= from && top <= to ? top : Float.NaN; }
        @Override public boolean wet(float x, float y) { return y == WATER; }
    };

    @Test void aRoomHoldsItsDropsPerScreen() {
        RainFx rain = new RainFx(1);
        rain.start(ROOM, 25);
        assertEquals(50, rain.count());
        rain.start(ROOM, 0);
        assertEquals(0, rain.count());
        rain.start(new Rectangle(0, 0, 100000, 368), 25);
        assertEquals(RainFx.CAPACITY, rain.count(), "never past the arrays");
    }

    @Test void nearDropsLandOnWhatLiesUnderThemAndStartAgain() {
        RainFx rain = new RainFx(7);
        rain.start(ROOM, 25);
        int splashes = 0, rings = 0;
        for (int f = 0; f < 600; f++) {
            rain.update(STEP, GROUND);
            for (int i = 0; i < rain.count(); i++) {
                if (rain.landed(i) < 0) {
                    if (rain.depth(i) == RainFx.NEAR) assertTrue(rain.y(i) <= (rain.x(i) < SHORE ? FLOOR : WATER), "a drop fell through at " + rain.x(i));
                    continue;
                }
                assertEquals(RainFx.NEAR, rain.depth(i), "only near drops land");
                assertEquals(rain.x(i) >= SHORE, rain.ring(i), "a ring on water, a splash on the bank");
                assertEquals(rain.ring(i) ? WATER : FLOOR, rain.y(i));
                if (rain.landed(i) == 0) { if (rain.ring(i)) rings++; else splashes++; }
            }
        }
        assertTrue(splashes > 100 && rings > 100, splashes + " splashes, " + rings + " rings in 10 s");
    }

    /** A long frame does not carry a drop past the floor. */
    @Test void aSlowFrameStillLands() {
        RainFx rain = new RainFx(3);
        rain.start(ROOM, 25);
        for (int f = 0; f < 200; f++) {
            rain.update(.1f, GROUND);
            for (int i = 0; i < rain.count(); i++) if (rain.depth(i) == RainFx.NEAR) assertTrue(rain.y(i) <= WATER);
        }
    }
}
