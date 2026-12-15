package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The shared floor check (#977), at its edges: the eight load checks that use it all take this one rule, and a trap's own tests
 * do not reach each edge with a number of their own.
 */
class FloorCoverTest {
    private static List<Rectangle> blocks(float... xyw) {
        List<Rectangle> out = new ArrayList<>();
        for (int i = 0; i < xyw.length; i += 3) out.add(new Rectangle(xyw[i], xyw[i + 1], xyw[i + 2], 16f));
        return out;
    }

    private static TiledObject block(String type) {
        TiledObject c = new TiledObject();
        c.type = type; c.x = 1; c.y = 2; c.width = 3; c.height = 4;
        return c;
    }

    private static boolean covers(float... xyw) { return FloorCover.covers(blocks(xyw), 100f, 0f, 10f); }

    @Test void aBlockOnTheLineCoversItsLengthAndNoMore() {
        assertTrue(covers(0, 100, 10));
        assertTrue(covers(-5, 100, 20));
        assertFalse(covers(0, 100, 4));
        assertFalse(covers());
        assertFalse(covers(11, 100, 10));
    }

    @Test void theEndMustBeCoveredToTheVeryEnd() {
        assertFalse(covers(0, 100, 9.75f));
        assertFalse(covers(0, 100, 9.5f));
    }

    @Test void theStartMayBeLateByTheToleranceNoMore() {
        assertTrue(covers(0.5f, 100, 20));
        assertFalse(covers(0.75f, 100, 20));
    }

    @Test void theTopMustBeNearerThanTheTolerance() {
        assertTrue(covers(0, 100.25f, 10));
        assertTrue(covers(0, 99.75f, 10));
        assertFalse(covers(0, 100.5f, 10));
        assertFalse(covers(0, 99.5f, 10));
        assertFalse(covers(0, 100.75f, 10));
        assertFalse(covers(0, 99.25f, 10));
    }

    @Test void splitBlocksMergeInAnyOrderAcrossTheToleranceButNotAcrossMore() {
        assertTrue(covers(0, 100, 5, 5, 100, 5));
        assertTrue(covers(5, 100, 5, 0, 100, 5));
        assertTrue(covers(0, 100, 5, 5.5f, 100, 5));
        assertFalse(covers(0, 100, 5, 5.75f, 100, 5));
        assertTrue(covers(6, 100, 10, 0, 100, 5.5f, 3, 100, 3));
    }

    @Test void aBlockPastTheEndStillCarriesTheCoverOver() {
        assertTrue(covers(0, 100, 9.7f, 10, 100, 10));
    }

    /** A sliver under the tolerance carries nothing on: the cover is broken there, in every trap. */
    @Test void aSliverCarriesTheCoverOnNoFurther() {
        assertFalse(FloorCover.covers(blocks(0, 100, 50, 49.9f, 100, 0.5f, 50.8f, 100, 50), 100f, 0f, 100f));
    }

    @Test void quicksandIsNeverFloorAndPlatformsOnlyWhenAsked() {
        List<TiledObject> all = new ArrayList<>(List.of(block(""), block("Platform"), block("QuickSand"), block("Wall")));
        List<Rectangle> withPlatforms = FloorCover.of(all, true), without = FloorCover.of(all, false);
        assertEquals(3, withPlatforms.size());
        assertEquals(2, without.size());
        assertEquals(new Rectangle(1, 2, 3, 4), without.get(0));
    }
}
