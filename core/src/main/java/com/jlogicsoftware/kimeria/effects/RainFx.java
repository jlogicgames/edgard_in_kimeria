package com.jlogicsoftware.kimeria.effects;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.TimeUtils;

/**
 * The Swamp's light drizzle (docs/SWAMP_1.md, "Rain"; #781): a few fast drops, each a streak one pixel wide, that land on the first thing under them. On anything firm a drop
 * splashes in three pixels, on water it opens a ring. Pure ambience: it reacts to what it falls on and changes nothing in play. Every drop is a slot that falls, lands and
 * starts again elsewhere, so nothing is spawned and nothing allocates. World Y grows downward.
 *
 * <p>It is no {@link KimeriaParticleSystem}: a drop does not know its end when it starts, for the hero may run under it.
 */
public final class RainFx {
    /** What a drop meets; asked once a step for each near drop. */
    public interface Ground {
        /** The y of the highest top in column {@code x} that lies between {@code from} and {@code to}; {@link Float#NaN} when there is none. */
        float landing(float x, float from, float to);
        /** Is the thing whose top lies there water or mire? */
        boolean wet(float x, float y);
    }

    /** A drop's depth: far ones fall behind the play, near ones land, front ones pass before the big leaves. */
    static final int FAR = 0, NEAR = 1, FRONT = 2;
    /** Of every {@value} drops one is in front and three are far. */
    private static final int MIX = 10, FAR_IN_MIX = 3;
    /** The room width its count is given for: one screen. */
    private static final float VIEW = 640;
    public static final int CAPACITY = 160;
    private static final float[] SLOWEST = {400, 570, 670}, FASTEST = {400, 670, 670}, STREAK = {8, 13, 14}, ALPHA = {.22f, .42f, .5f};
    private static final float RED = .62f, GREEN = .74f, BLUE = .68f;
    /** A far drop is gone at the far bank, this far above the bottom of the room; it lands on nothing. */
    private static final float FAR_END = 104;
    private static final float SPLASH_SECONDS = .24f, SPLASH_RISE = 4, SPLASH_REACH = 4, RING_SECONDS = .42f, RING_FROM = 2, RING_TO = 10, HALF = .5f;

    private final RandomXS128 random;
    private final float[] x = new float[CAPACITY], y = new float[CAPACITY], speed = new float[CAPACITY], landed = new float[CAPACITY];
    private final int[] depth = new int[CAPACITY];
    private final boolean[] ring = new boolean[CAPACITY];
    private final Rectangle room = new Rectangle();
    private int count;

    public RainFx() { this(TimeUtils.nanoTime()); }
    public RainFx(long seed) { random = new RandomXS128(seed); }

    /** Starts a room with {@code perView} drops for every screen of its width (0: it does not rain), spread over the whole height. */
    public void start(Rectangle bounds, float perView) {
        room.set(bounds);
        count = Math.min(CAPACITY, Math.round(perView * bounds.width / VIEW));
        for (int i = 0; i < count; i++) {
            int turn = i % MIX;
            depth[i] = turn == 0 ? FRONT : turn <= FAR_IN_MIX ? FAR : NEAR;
            again(i);
            y[i] = room.y + random.nextFloat() * (depth[i] == NEAR ? HALF : 1) * room.height;
        }
    }

    public int count() { return count; }
    int depth(int i) { return depth[i]; }
    float x(int i) { return x[i]; }
    float y(int i) { return y[i]; }
    /** Seconds since the drop landed, less than 0 while it falls. */
    float landed(int i) { return landed[i]; }
    boolean ring(int i) { return ring[i]; }

    private void again(int i) {
        x[i] = (float) Math.floor(room.x + random.nextFloat() * room.width);
        y[i] = room.y - random.nextFloat() * room.height * HALF;
        speed[i] = SLOWEST[depth[i]] + random.nextFloat() * (FASTEST[depth[i]] - SLOWEST[depth[i]]);
        landed[i] = -1;
    }

    public void update(float dt, Ground ground) {
        float bottom = room.y + room.height;
        for (int i = 0; i < count; i++) {
            if (landed[i] >= 0) {
                landed[i] += dt;
                if (landed[i] >= (ring[i] ? RING_SECONDS : SPLASH_SECONDS)) again(i);
                continue;
            }
            float next = y[i] + speed[i] * dt;
            if (depth[i] == NEAR) {
                float top = ground.landing(x[i], y[i], next);
                if (!Float.isNaN(top)) { y[i] = top; landed[i] = 0; ring[i] = ground.wet(x[i], top); continue; }
            }
            y[i] = next;
            if (next > (depth[i] == FAR ? bottom - FAR_END : bottom + STREAK[depth[i]])) again(i);
        }
    }

    /** The far and the near drops with their splashes, over the room and what stands in it. */
    public void render(Batch batch) { draw(batch, false); }

    /** The few drops before the big leaves. */
    public void renderFront(Batch batch) { draw(batch, true); }

    private void draw(Batch batch, boolean front) {
        if (count == 0) return;
        for (int i = 0; i < count; i++) {
            if ((depth[i] == FRONT) != front) continue;
            if (landed[i] < 0) { fill(batch, ALPHA[depth[i]], x[i], y[i] - STREAK[depth[i]], 1, STREAK[depth[i]]); continue; }
            if (ring[i]) {
                float t = landed[i] / RING_SECONDS, wide = RING_FROM + (RING_TO - RING_FROM) * t;
                fill(batch, ALPHA[NEAR] * (1 - t), Math.round(x[i] - wide * HALF), y[i], Math.round(wide), 1);
                continue;
            }
            float t = landed[i] / SPLASH_SECONDS, out = Math.round(1 + SPLASH_REACH * t), up = Math.round(SPLASH_RISE * (1 - (1 - t) * (1 - t)));
            float alpha = ALPHA[NEAR] * (1 - t);
            fill(batch, alpha, x[i] - out, y[i] - 1 - up, 1, 1);
            fill(batch, alpha, x[i] + out, y[i] - 1 - up, 1, 1);
            fill(batch, alpha, x[i], y[i] - 1, 1, 1);
        }
        batch.setColor(1, 1, 1, 1);
    }

    private static void fill(Batch batch, float alpha, float left, float top, float width, float height) {
        batch.setColor(RED, GREEN, BLUE, alpha);
        batch.draw(Shaders.whiteQuad(), left, top, width, height);
    }
}
