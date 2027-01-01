package com.jlogicsoftware.kimeria.effects;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;

import java.util.Random;

/**
 * The tiling noise {@code ground_fog.frag} reads: value noise in three octaves, the same in every run, built once. A texture and not a formula in the
 * shader, because two reads cost a phone far less than eight hashes an octave, and a hash needs a precision that {@code mediump} does not promise.
 */
public final class FogNoise {
    /** Powers of two: WebGL repeats no other texture. */
    public static final int COLUMNS = 256, ROWS = 64;
    /** Texels between two knots of the first octave; each next octave halves it and its share. */
    private static final int KNOTS = 16, OCTAVES = 3, HALVED = 2;
    private static final long SEED = 781;
    private static final int BYTE = 255, OPAQUE = 0xff, RED_SHIFT = 24, GREEN_SHIFT = 16, BLUE_SHIFT = 8;
    private static final float SMOOTH_A = 3, SMOOTH_B = 2;
    private static Texture texture;

    private FogNoise() { }

    public static Texture texture() {
        if (texture == null) texture = build();
        return texture;
    }

    private static Texture build() {
        float[] values = values();
        Pixmap pixmap = new Pixmap(COLUMNS, ROWS, Pixmap.Format.RGBA8888);
        for (int i = 0; i < values.length; i++) {
            int level = Math.round(values[i] * BYTE);
            pixmap.drawPixel(i % COLUMNS, i / COLUMNS, level << RED_SHIFT | level << GREEN_SHIFT | level << BLUE_SHIFT | OPAQUE);
        }
        Texture built = new KeptPixmapTexture(pixmap);
        built.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        built.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
        return built;
    }

    /** Row by row, stretched to run from exactly 0 to exactly 1. */
    static float[] values() {
        float[] sum = new float[COLUMNS * ROWS];
        Random random = new Random(SEED);
        float share = 1;
        for (int octave = 0, step = KNOTS; octave < OCTAVES; octave++, step /= HALVED, share /= HALVED) {
            int across = COLUMNS / step, down = ROWS / step;
            float[] knots = new float[across * down];
            for (int i = 0; i < knots.length; i++) knots[i] = random.nextFloat();
            for (int i = 0; i < sum.length; i++) {
                int x = i % COLUMNS, y = i / COLUMNS, column = x / step, row = y / step;
                float fx = smooth(x % step / (float) step), fy = smooth(y % step / (float) step);
                int right = (column + 1) % across, below = (row + 1) % down * across;
                float top = mix(knots[row * across + column], knots[row * across + right], fx), foot = mix(knots[below + column], knots[below + right], fx);
                sum[i] += share * mix(top, foot, fy);
            }
        }
        float low = Float.MAX_VALUE, high = -Float.MAX_VALUE;
        for (float value : sum) {
            low = Math.min(low, value);
            high = Math.max(high, value);
        }
        for (int i = 0; i < sum.length; i++) sum[i] = (sum[i] - low) / (high - low);
        return sum;
    }

    private static float mix(float a, float b, float t) { return a + (b - a) * t; }

    private static float smooth(float t) { return t * t * (SMOOTH_A - SMOOTH_B * t); }

    /** Drops the texture without touching the graphics context: for a context that no longer exists (D178). */
    public static void forget() { texture = null; }

    public static void dispose() {
        if (texture != null) texture.dispose();
        texture = null;
    }
}
