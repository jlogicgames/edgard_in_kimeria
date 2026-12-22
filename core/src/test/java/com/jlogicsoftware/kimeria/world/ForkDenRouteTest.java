package com.jlogicsoftware.kimeria.world;

import java.util.HashSet;
import java.util.Set;

import com.badlogic.gdx.Input;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The shifts of {@link ForkDenRoute} (#1103): a press moved early or late is played where it was moved, never dropped, and a shift that stays inside its segment is as it always was. */
class ForkDenRouteTest {
    private static final int R = ForkDenRoute.RIGHT, J = ForkDenRoute.JUMP, S = ForkDenRoute.SWORD;

    /** The frames (delay included) on which the sword is pressed. */
    private static int[] swordFrames(ForkDenRoute hero) {
        Set<Integer> held = new HashSet<>(), pressed = new HashSet<>();
        java.util.List<Integer> at = new java.util.ArrayList<>();
        for (int f = 0; f < hero.frames(); f++) {
            held.clear();
            pressed.clear();
            hero.drive(f, held, pressed);
            if (pressed.contains(Input.Keys.K)) at.add(f);
        }
        return at.stream().mapToInt(Integer::intValue).toArray();
    }

    private static int[] keysOf(ForkDenRoute hero) {
        Set<Integer> held = new HashSet<>(), pressed = new HashSet<>();
        int[] out = new int[hero.frames()];
        for (int f = 0; f < out.length; f++) {
            held.clear();
            pressed.clear();
            hero.drive(f, held, pressed);
            out[f] = (held.contains(Input.Keys.D) ? R : 0) | (held.contains(Input.Keys.J) ? J : 0) | (pressed.contains(Input.Keys.K) ? S : 0);
        }
        return out;
    }

    @Test void aOneFramePressMovedLateIsPlayedLate() {
        int[][] route = {{20, R}, {1, S}, {30, R}};
        assertArrayEquals(new int[]{20}, swordFrames(new ForkDenRoute(route, 0, new int[]{0})));
        for (int late = 1; late <= 12; late++) {
            ForkDenRoute hero = new ForkDenRoute(route, 3, new int[]{late});
            assertArrayEquals(new int[]{3 + 20 + late}, swordFrames(hero), "late by " + late);
            assertEquals(3 + 51, hero.frames(), "the segments after it give up the frames, the route keeps its length");
        }
    }

    @Test void aOneFramePressMovedEarlyIsPlayedEarly() {
        int[][] route = {{20, R}, {1, S}, {30, R}};
        assertArrayEquals(new int[]{14}, swordFrames(new ForkDenRoute(route, 0, new int[]{-6})));
    }

    @Test void aShortPressMovedPastTheEndOfItsSegmentPushesTheBoundariesAfterIt() {
        int[][] route = {{20, R}, {4, J | R}, {2, R}, {30, R}};
        int[] keys = keysOf(new ForkDenRoute(route, 0, new int[]{9}));
        assertEquals(0, keys[28] & J, "not before the press");
        assertNotEquals(0, keys[29] & J, "the jump is pressed 9 frames late");
        assertEquals(0, keys[30] & J, "and held for the one frame its segment keeps");
    }

    @Test void aShiftInsideItsSegmentIsAsItAlwaysWas() {
        int[][] route = {{20, R}, {10, J | R}, {15, R}};
        ForkDenRoute late = new ForkDenRoute(route, 0, new int[]{4});
        int[] keys = keysOf(late);
        assertEquals(45, late.frames());
        for (int f = 0; f < 45; f++) assertEquals(f >= 24 && f < 30 ? (J | R) : R, keys[f] & (J | R), "frame " + f);
        assertArrayEquals(keysOf(new ForkDenRoute(route, 5, null)), keysOf(new ForkDenRoute(route, 5, new int[]{0})));
    }

    @Test void aPressMovedEarlyPastTheSegmentBeforeItStopsOneFrameAfterItsStart() {
        int[][] route = {{20, R}, {3, 0}, {6, J}, {10, R}};
        int[] keys = keysOf(new ForkDenRoute(route, 0, new int[]{-5}));
        assertNotEquals(0, keys[21] & J, "the press is as early as the segment before it allows");
        assertEquals(0, keys[20] & J);
    }

    @Test void aShiftOfTheFirstWaitMovesTheWholeRouteAfterIt() {
        int[][] route = {{20, 0}, {4, J | R}, {10, R}, {1, S}, {30, R}};
        for (int by : new int[]{-12, -5, 5, 12}) {
            ForkDenRoute hero = new ForkDenRoute(route, 2, new int[]{by, 0, 0});
            assertArrayEquals(new int[]{2 + 34 + by}, swordFrames(hero), "the press after the wait moves with it, by " + by);
            assertEquals(2 + 65 + by, hero.frames());
            int[] keys = keysOf(hero);
            assertEquals(0, keys[2 + 19 + by] & J);
            assertNotEquals(0, keys[2 + 20 + by] & J, "the jump starts as the wait ends");
        }
        assertArrayEquals(new int[]{1 + 14}, swordFrames(new ForkDenRoute(route, 0, new int[]{-30, 0, 0})), "the wait keeps one frame");
    }
}
