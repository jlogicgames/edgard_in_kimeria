package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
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

    private static boolean everyOrder(float to, float... xyw) {
        List<Rectangle> all = blocks(xyw);
        boolean first = FloorCover.covers(all, 100f, 0f, to);
        for (int seed = 0; seed < 50; seed++) {
            List<Rectangle> shuffled = new ArrayList<>(all);
            java.util.Collections.shuffle(shuffled, new java.util.Random(seed));
            assertEquals(first, FloorCover.covers(shuffled, 100f, 0f, to), "order " + shuffled);
        }
        return first;
    }

    @Test void aFloorWithoutAGapIsAcceptedInEveryOrder() {
        assertTrue(everyOrder(32f, 0, 100, 31.7f, 0, 100, 32));
        assertTrue(everyOrder(10f, 0, 100, 5, 5.5f, 100, 5, 0, 100, 5.2f));
        assertFalse(everyOrder(100f, 0, 100, 50, 49.9f, 100, 0.5f, 50.8f, 100, 50));
        assertFalse(everyOrder(10f, 0, 100, 9.5f, 0, 100, 4));
    }

    private static TiledObject at(String type, float x, float y, float w, float h) {
        TiledObject c = new TiledObject();
        c.type = type; c.x = x; c.y = y; c.width = w; c.height = h;
        return c;
    }

    private static final Rectangle ROOM = new Rectangle(0, 0, 1000, 600);

    /** A one-way platform is floor for the snare, and the root's 5 px beside it must be covered too. */
    @Test void theSnareTakesPlatformsAndCoversItsRoot() {
        TiledObject snare = at("Snare", 100, 300, 24, 6);
        assertNull(Snare.problem(snare, false, List.of(at("Platform", 60, 306, 140, 16)), ROOM));
        assertNull(Snare.problem(snare, true, List.of(at("", 60, 306, 140, 16)), ROOM));
        assertTrue(Snare.problem(snare, false, List.of(at("", 90, 306, 35, 16)), ROOM).contains("root"), "the root's stretch is checked");
        assertTrue(Snare.problem(snare, true, List.of(at("", 100, 306, 100, 16)), ROOM).contains("root"), "and on the other side");
    }

    @Test void theThornTrapTakesPlatformsAndCoversItsWholeEnvelope() {
        TiledObject thorn = at("ThornRoot", 400, 300, 16, 12);
        assertNull(ThornTrap.problem(thorn, List.of(at("Platform", 300, 312, 260, 16)), new ArrayList<>(), ROOM, null));
        assertNotNull(ThornTrap.problem(thorn, List.of(at("", 330, 312, 230, 16)), new ArrayList<>(), ROOM, null), "the left 64 px short");
        assertNotNull(ThornTrap.problem(thorn, List.of(at("", 300, 312, 190, 16)), new ArrayList<>(), ROOM, null), "the right 64 px short");
    }

    /** The log's run is x 244 to 504 for this bough (swing left, pivot 448). */
    @Test void theDeadfallTakesPlatformsAndCoversItsWholeRun() {
        TiledObject bough = at("Deadfall", 400, 200, 112, 24);
        assertNull(DeadfallTrap.problem(bough, List.of(at("Platform", 244, 283, 260, 16)), new ArrayList<>(), ROOM, new HashMap<>()));
        assertNotNull(DeadfallTrap.problem(bough, List.of(at("", 248, 283, 256, 16)), new ArrayList<>(), ROOM, new HashMap<>()), "late");
        assertNotNull(DeadfallTrap.problem(bough, List.of(at("", 244, 283, 256, 16)), new ArrayList<>(), ROOM, new HashMap<>()), "short");
    }

    /** The torn earth lies 48 px from the front. */
    @Test void theChaseTakesPlatformsAndCoversItsWholeTornEarth() {
        Rectangle entrance = new Rectangle(0, 250, 16, 30);
        assertEquals(304f, BrambleChase.tornFloor(56, entrance, List.of(at("Platform", 0, 304, 300, 16))));
        assertTrue(Float.isNaN(BrambleChase.tornFloor(56, entrance, List.of(at("", 60, 304, 300, 16)))), "late");
        assertTrue(Float.isNaN(BrambleChase.tornFloor(56, entrance, List.of(at("", 0, 304, 100, 16)))), "short");
    }
}
