package com.jlogicsoftware.kimeria.effects;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The noise under the Swamp's fog (D353). */
class FogNoiseTest {
    private static final int COLUMNS = FogNoise.COLUMNS, ROWS = FogNoise.ROWS;

    @Test void itTilesWithoutASeamAndUsesItsWholeRange() {
        float[] values = FogNoise.values();
        float inside = 0, seam = 0, low = 1, high = 0;
        for (int i = 0; i < values.length; i++) {
            int x = i % COLUMNS, y = i / COLUMNS;
            low = Math.min(low, values[i]);
            high = Math.max(high, values[i]);
            float across = Math.abs(values[y * COLUMNS + (x + 1) % COLUMNS] - values[i]), down = Math.abs(values[(y + 1) % ROWS * COLUMNS + x] - values[i]);
            if (x == COLUMNS - 1) seam = Math.max(seam, across); else inside = Math.max(inside, across);
            if (y == ROWS - 1) seam = Math.max(seam, down); else inside = Math.max(inside, down);
        }
        assertEquals(0, low);
        assertEquals(1, high);
        assertTrue(seam <= inside, "the step over the edge, " + seam + ", is no larger than one inside, " + inside);
        assertArrayEquals(values, FogNoise.values(), "the same fog in every run");
    }

    /** The gates draw this fog from a copy of the noise (tools/ground_fog.py); tools/test_ground_fog.py pins the same values. */
    @Test void itIsTheNoiseTheGatesMeasure() {
        float[] values = FogNoise.values();
        int[] places = {0, 1000, 5000, 9999, 16383};
        float[] pinned = {0.45934f, 0.63573f, 0.48486f, 0.48731f, 0.47471f};
        for (int i = 0; i < places.length; i++) assertEquals(pinned[i], values[places[i]], 1e-4f);
    }
}
