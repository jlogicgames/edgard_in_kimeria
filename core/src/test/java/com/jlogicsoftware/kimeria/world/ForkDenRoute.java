package com.jlogicsoftware.kimeria.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.badlogic.gdx.Input;

/**
 * The scripted heroes of {@code forest-fork-den} (#856, D205, D173): ordinary controls, no ammunition, replayed frame by frame. A route is a list of
 * {@code {frames, keys}}; a segment's keys are held for all its frames, and a jump or a sword press is a fresh press on its first frame. The
 * search that found them (a hill-climb over such lists against the real level) is not part of the game: the routes are pinned here and replayed.
 * <ul>
 * <li>{@link #ESCAPE}: the fastest way out the search found, without the coin, the route the sweep of {@code ForkDenEscapeTest} measures. Every route is the first screen's
 * (as it was before the den grew to two screens, #1000) followed by the second's.</li>
 * <li>{@link #PATIENT}: the way out of a hero who has practised the room (it was climbed against the sweep itself, so it forgives imprecision).</li>
 * <li>{@link #DETOUR}: a short way that takes the coin from its ledge and then leaves; {@link #DETOUR_PATIENT} the practised one.</li>
 * </ul>
 */
public final class ForkDenRoute {
    public static final int RIGHT = 1, LEFT = 2, JUMP = 4, SWORD = 8, PICK = 16, THROW = 32;

    /**
     * The fastest escape the search found, without the coin: the first screen's stomp chain over the platforms to the floor (the whole of the den before #1000),
     * then the second screen, searched on 2026-12-18 against the sweep of {@code ForkDenEscapeTest} (it never takes the coin on its ledge).
     */
    public static final int[][] ESCAPE = join(new int[][]{
        {9, RIGHT | JUMP}, {36, RIGHT}, {36, RIGHT | JUMP}, {12, RIGHT}, {9, RIGHT}, {36, RIGHT}, {36, JUMP}, {12, RIGHT}, {18, RIGHT}, {36, RIGHT},
        {36, RIGHT}
    }, new int[][]{
        {102, RIGHT}, {36, RIGHT | JUMP}, {9, RIGHT | JUMP}, {38, RIGHT},
        {16, RIGHT | JUMP}, {23, JUMP}, {29, RIGHT}, {27, 0},
        {21, RIGHT}, {7, 0}, {197, RIGHT}
    });

    /**
     * The practised escape, without the coin: the first screen's 44 segments as far as the old portal (x 556, on the third platform), the run to the second
     * screen's start, and the same 44 again there with a wait that puts the second screen's crowd in the step of the first's (searched, #1000).
     */
    public static final int[][] PATIENT = join(new int[][]{
        {18, RIGHT}, {9, RIGHT | JUMP}, {6, RIGHT | JUMP}, {34, RIGHT},
        {3, RIGHT | LEFT}, {39, RIGHT | JUMP}, {12, RIGHT | JUMP | SWORD}, {18, RIGHT | SWORD},
        {1, SWORD}, {10, RIGHT | SWORD}, {20, 0}, {3, 0},
        {6, JUMP}, {12, RIGHT}, {37, RIGHT | SWORD}, {38, RIGHT | JUMP | SWORD},
        {7, RIGHT}, {19, RIGHT}, {32, RIGHT | LEFT}, {9, JUMP | SWORD},
        {10, RIGHT}, {57, RIGHT}
    }, new int[][]{
        {67, 0}, {18, RIGHT}, {8, RIGHT | JUMP}, {6, RIGHT | JUMP},
        {34, RIGHT}, {39, RIGHT | JUMP}, {13, RIGHT | JUMP | SWORD}, {22, JUMP | SWORD},
        {1, SWORD}, {8, SWORD}, {20, 0}, {1, 0},
        {6, JUMP}, {9, RIGHT | JUMP}, {36, RIGHT | SWORD}, {3, RIGHT | JUMP},
        {8, RIGHT}, {26, RIGHT}, {7, RIGHT | JUMP | SWORD}, {32, RIGHT | JUMP},
        {13, RIGHT | JUMP}, {14, RIGHT}, {16, RIGHT | JUMP}, {13, RIGHT | LEFT | JUMP},
        {24, SWORD}, {39, RIGHT | LEFT}, {12, RIGHT | SWORD}, {33, JUMP},
        {40, RIGHT | LEFT | JUMP}, {34, LEFT | JUMP | SWORD}, {11, LEFT}, {15, RIGHT},
        {29, RIGHT}, {17, RIGHT | JUMP}, {7, JUMP}, {4, RIGHT | LEFT},
        {41, SWORD}, {3, 0}, {9, RIGHT | LEFT}, {33, LEFT},
        {15, RIGHT}, {15, RIGHT}, {305, 0}, {200, RIGHT}
    });

    /** A short trip that takes the coin on the second screen's ledge and leaves: the first screen's escape, the second's detour (searched on 2026-12-18, #1000). */
    public static final int[][] DETOUR = join(new int[][]{
        {9, RIGHT | JUMP}, {36, RIGHT}, {36, RIGHT | JUMP}, {12, RIGHT},
        {9, RIGHT}, {36, RIGHT}, {36, JUMP}, {12, RIGHT},
        {18, RIGHT}, {36, RIGHT}, {36, RIGHT}, {57, RIGHT}
    }, new int[][]{
        {3, RIGHT}, {5, JUMP | SWORD}, {38, RIGHT}, {38, RIGHT | JUMP},
        {1, RIGHT}, {38, RIGHT | JUMP}, {30, RIGHT | LEFT | JUMP}, {1, RIGHT | LEFT},
        {12, RIGHT}, {1, RIGHT | JUMP}, {296, RIGHT | JUMP}
    });

    /** The practised trip that takes the coin and leaves: the first screen's practised route as far as its old portal, then the second screen's (searched, #1000). */
    public static final int[][] DETOUR_PATIENT = join(new int[][]{
        {18, RIGHT}, {9, RIGHT | JUMP}, {6, RIGHT | JUMP}, {34, RIGHT},
        {3, RIGHT | LEFT}, {39, RIGHT | JUMP}, {12, RIGHT | JUMP | SWORD}, {18, RIGHT | SWORD},
        {1, SWORD}, {10, RIGHT | SWORD}, {20, 0}, {3, 0},
        {6, JUMP}, {12, RIGHT}, {37, RIGHT | SWORD}, {38, RIGHT | JUMP | SWORD},
        {7, RIGHT}, {19, RIGHT}, {32, RIGHT | LEFT}, {9, JUMP | SWORD},
        {10, RIGHT}, {57, RIGHT}
    }, new int[][]{
        {3, 0}, {8, RIGHT | JUMP}, {39, RIGHT}, {33, RIGHT | JUMP},
        {5, RIGHT}, {41, RIGHT | JUMP}, {40, 0}, {1, RIGHT | JUMP},
        {33, RIGHT}, {4, RIGHT}, {42, RIGHT}, {11, RIGHT},
        {36, RIGHT}, {10, RIGHT}, {1, RIGHT | LEFT | JUMP}, {3, RIGHT | JUMP},
        {1, RIGHT}, {5, RIGHT}, {14, 0}, {33, RIGHT | LEFT | JUMP},
        {39, LEFT}, {22, RIGHT | LEFT}, {11, RIGHT | SWORD}, {10, JUMP | SWORD},
        {2, JUMP}, {4, 0}, {3, JUMP}, {8, RIGHT},
        {14, RIGHT | JUMP | SWORD}, {7, RIGHT}, {302, JUMP}
    });

    private static int[][] join(int[][] first, int[][] second) {
        int[][] all = new int[first.length + second.length][];
        System.arraycopy(first, 0, all, 0, first.length);
        System.arraycopy(second, 0, all, first.length, second.length);
        return all;
    }

    private final int[] keys;
    private final boolean[] fresh;

    /**
     * A hero who stands {@code delay} frames at the entrance and then plays {@code route}, with the start of each action (see {@link #actions}) moved by
     * {@code shifts[k]} frames, early or late (#1103). The route is a list of boundaries in time (the start of each segment); an action's boundary moves by its shift and
     * every other boundary stays, then the boundaries are put in order with every segment at least one frame long: a press moved past the end of its own segment (a
     * one-frame press, or a short one moved late) is played where it was moved and pushes the boundaries after it on, a press moved early past the segment before it stops one frame
     * after that segment's start. Before, such a shift was dropped whole and the press stayed where it was, which flattered the sweeps of every route with a short press.
     * A route that begins with a wait has its end as its first action: a shift of it moves the whole route after the wait, as it always did.
     */
    public ForkDenRoute(int[][] route, int delay, int[] shifts) {
        int n = route.length;
        int[] start = new int[n + 1];
        for (int i = 0; i < n; i++) start[i + 1] = start[i] + route[i][0];
        List<Integer> acts = actions(route);
        int[] moved = start.clone();
        for (int k = 0; k < acts.size() && shifts != null; k++) {
            int i = acts.get(k);
            if (i > 0) { moved[i] += shifts[k]; continue; }
            // the first wait has no press to move: it grows or shrinks (never below one frame), and the whole route after it moves with its end
            int by = Math.max(shifts[k], 1 - route[0][0]);
            for (int j = 1; j <= n; j++) moved[j] += by;
        }
        for (int i = 1; i <= n; i++) moved[i] = Math.max(moved[i], moved[i - 1] + 1);
        int total = delay + moved[n];
        keys = new int[total];
        fresh = new boolean[total];
        for (int i = 0; i < n; i++) {
            for (int f = delay + moved[i]; f < delay + moved[i + 1]; f++) { keys[f] = route[i][1]; fresh[f] = f == delay + moved[i]; }
        }
    }

    /** The frames the hero acts for, delay included; after them he stands still. */
    public int frames() { return keys.length; }

    /** Adds this frame's keys to {@code held} and {@code pressed}; the caller clears both every frame. */
    public void drive(int frame, Set<Integer> held, Set<Integer> pressed) {
        if (frame < 0 || frame >= keys.length) return;
        int m = keys[frame];
        if ((m & RIGHT) != 0) held.add(Input.Keys.D);
        if ((m & LEFT) != 0) held.add(Input.Keys.A);
        if ((m & JUMP) != 0) { held.add(Input.Keys.J); if (fresh[frame]) pressed.add(Input.Keys.J); }
        if ((m & SWORD) != 0 && fresh[frame]) pressed.add(Input.Keys.K);
        if ((m & PICK) != 0 && fresh[frame]) { held.add(Input.Keys.W); pressed.add(Input.Keys.W); }   // pick up or put down (#960: the copse den's stones)
        if ((m & THROW) != 0 && fresh[frame]) { held.add(Input.Keys.L); pressed.add(Input.Keys.L); }
    }

    /** The segments a human cannot time to the frame: the end of a first wait, the start of every jump and of every sword press. */
    public static List<Integer> actions(int[][] route) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < route.length; i++) {
            int m = route[i][1], previous = i > 0 ? route[i - 1][1] : 0;
            if (i == 0 ? m == 0 : ((m & JUMP) != 0 && (previous & JUMP) == 0) || ((m & SWORD) != 0 && (previous & SWORD) == 0)) out.add(i);
        }
        return out;
    }

    /** The seconds of a route's own frames (no delay). */
    public static float seconds(int[][] route) {
        int f = 0;
        for (int[] s : route) f += s[0];
        return f / 60f;
    }
}
