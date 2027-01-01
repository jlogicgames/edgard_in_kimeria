package com.jlogicsoftware.kimeria.entity.player;

import com.badlogic.gdx.math.Interpolation;
import com.jlogicsoftware.kimeria.entity.objects.BogSurface;

/**
 * How the Swamp's black water takes the hero (docs/SWAMP_1.md, "Drowning card"): it stops his fall, he comes up once and reaches, and it closes over him. From the
 * first frame nothing frees him. Everything is measured from the water's surface, which may move. World Y grows downward: a larger depth is lower.
 */
public final class Drowning {
    /** His feet are this deep (px) when the water has him: no more than a step off a hummock that has just gone under. */
    public static final float CAUGHT_DEPTH = 4;
    /** Seconds from there: the fall is spent, he has come up as far as he will, the last of him is gone. */
    public static final float STOPPED = .10f, UP = .26f, GONE = .50f;
    /** The death fade begins as he goes down for good, so control returns after as long as it does after a blow (D81). */
    public static final float FADE_AT = .45f;
    /** How deep his feet are then, px: in up to the eyes; out to the chest; the raised hand under too. */
    static final float STOPPED_DEPTH = 26, UP_DEPTH = 17, GONE_DEPTH = 46;
    /** The water brakes his way along it to nothing at this rate, 1/s. */
    private static final float DRAG = 12;
    private static final int FLUNG = 0, REACH = 1, SLAP = 2, HANDS = 2;
    /** He slaps the water with one hand and the other by turns, this long each. */
    private static final float STROKE = .08f;

    private BogSurface water;
    private float clock, caughtAt;

    void begin(BogSurface water, float depth) {
        this.water = water;
        caughtAt = Math.min(depth, STOPPED_DEPTH);
        clock = 0;
    }

    void advance(float dt) { clock += dt; }

    /** The water that has him, or null. */
    public BogSurface water() { return water; }

    /** Seconds since it took him. */
    public float clock() { return clock; }

    /** True from the moment nothing of him is seen over the surface. */
    public boolean under() { return water != null && clock >= GONE; }

    /** How deep his feet are, px under the surface. */
    float depth() {
        if (clock < STOPPED) return Interpolation.pow2Out.apply(caughtAt, STOPPED_DEPTH, clock / STOPPED);
        if (clock < UP) return Interpolation.sine.apply(STOPPED_DEPTH, UP_DEPTH, (clock - STOPPED) / (UP - STOPPED));
        return Interpolation.sine.apply(UP_DEPTH, GONE_DEPTH, Math.min(1, (clock - UP) / (GONE - UP)));
    }

    /** The speed along the water after {@code dt}, px/s. */
    static float braked(float speed, float dt) { return speed * Math.max(0, 1 - DRAG * dt); }

    /** The frame of the {@code drown} clip: both arms flung up, then the strokes; the hand that goes under last reaches. */
    int pose() {
        if (clock < STOPPED) return FLUNG;
        if (clock >= UP + STROKE) return REACH;
        return (int) ((clock - STOPPED) / STROKE) % HANDS == 0 ? SLAP : REACH;
    }
}
