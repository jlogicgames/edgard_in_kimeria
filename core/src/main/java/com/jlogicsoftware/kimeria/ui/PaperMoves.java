package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.math.MathUtils;

/**
 * How an invisible reader moves the paper figures of the book (D318): lifted, carried in small hops, tilted one way and then
 * the other, set down, and then they lie still. The reader has one hand: each move is booked after the one before has ended.
 * A figure that changes direction turns over like a slip of paper: it narrows to its edge and opens mirrored. Edgard on the map
 * and the fairy hop, tilt and turn by the same rules. Fixed arrays; a frame allocates nothing.
 */
public final class PaperMoves {
    /** One hop of a carried figure. */
    static final float HOP_SECONDS = .12f;
    /** How long a figure takes to turn over. */
    static final float TURN_SECONDS = .16f;
    /** The width factor of a figure that faces the way it is drawn, and of a mirrored one. */
    static final float RIGHT = 1f, LEFT = -1f;
    /** A step with less than this much across for each px up or down has no side of its own. */
    private static final float ACROSS_PER_RISE = .5f;
    private static final int CAPACITY = 4;

    private final float[] fromX = new float[CAPACITY], fromY = new float[CAPACITY], toX = new float[CAPACITY], toY = new float[CAPACITY],
        start = new float[CAPACITY], seconds = new float[CAPACITY];
    private final float lift, lean;
    private int count;
    private float clock, before;

    /** {@code lift} px up at the top of a hop, {@code lean} degrees to either side. */
    PaperMoves(float lift, float lean) {
        this.lift = lift;
        this.lean = lean;
    }

    /** The height of a hop, {@code part} of the way through it. */
    static float hop(float part, float height) { return height * MathUtils.sin(MathUtils.PI * part); }

    /** The tilt during hop {@code step}: to one side, then to the other. */
    static float lean(int step, float degrees) { return (step & 1) == 0 ? degrees : -degrees; }

    /** The side a figure looks to on a step of ({@code dx}, {@code dy}): a near-vertical one keeps the side it had. */
    static float facing(float dx, float dy, float before) {
        if (Math.abs(dx) < Math.abs(dy) * ACROSS_PER_RISE || dx == 0f) return before;
        return dx < 0f ? LEFT : RIGHT;
    }

    /** The width factor {@code since} seconds after a figure began to turn from {@code from} to {@code to}. */
    static float turn(float from, float to, float since) {
        return MathUtils.lerp(from, to, MathUtils.clamp(since / TURN_SECONDS, 0f, 1f));
    }

    void clear() {
        count = 0;
        clock = before = 0f;
    }

    /** Books a move from {@code startAt} seconds on; it may not start before the move booked last has ended. */
    void add(float x0, float y0, float x1, float y1, float startAt, float duration) {
        if (count > 0 && startAt < end(count - 1)) throw new IllegalStateException("One figure at a time: " + startAt);
        fromX[count] = x0; fromY[count] = y0; toX[count] = x1; toY[count] = y1;
        start[count] = startAt; seconds[count] = duration;
        count++;
    }

    void advance(float dt) {
        before = clock;
        clock += Math.max(0f, dt);
    }

    /** The clock set to {@code seconds}, for a figure carried by another clock: the walk of the map. */
    void seek(float seconds) { before = clock = seconds; }

    /** Everything already lies where it was to be put: nothing is seen to move, and nothing lands. */
    void finish() {
        if (count > 0) clock = before = end(count - 1);
    }

    private float end(int i) { return start[i] + seconds[i]; }

    public int count() { return count; }
    public boolean waiting(int i) { return clock < start[i]; }
    public boolean moving(int i) { return clock >= start[i] && clock < end(i); }
    /** True on the one advance that set figure {@code i} down. */
    boolean landed(int i) { return i < count && before < end(i) && clock >= end(i); }
    /** True on the one advance that lifted figure {@code i}. */
    boolean lifted(int i) { return i < count && before < start[i] && clock >= start[i]; }
    /** Seconds since figure {@code i} was lifted; negative before. */
    float since(int i) { return clock - start[i]; }
    public float progress(int i) { return MathUtils.clamp((clock - start[i]) / seconds[i], 0f, 1f); }

    private int hops(int i) { return Math.max(1, Math.round(seconds[i] / HOP_SECONDS)); }
    private int step(int i) { return Math.min((int) (progress(i) * hops(i)), hops(i) - 1); }

    float x(int i) { return MathUtils.lerp(fromX[i], toX[i], progress(i)); }
    float y(int i) { return MathUtils.lerp(fromY[i], toY[i], progress(i)) - (moving(i) ? hop(progress(i) * hops(i) - step(i), lift) : 0f); }
    float tilt(int i) { return moving(i) ? lean(step(i), lean) : 0f; }
}
