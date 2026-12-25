package com.jlogicsoftware.kimeria.effects;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.RandomXS128;

/**
 * The sparks a paper cut-out leaves as it melts into the healer's brew (D318): the reader's fancy, on the open book. Each call
 * of {@link #melt} lets go {@link #SPARKS} sparks, gold and the elixir's green, from all over the figure; they drift towards the
 * spot the brew was laid on and shrink to nothing. A spark is an opaque disc of saturated colour, normally blended: added light
 * vanishes on the pale page. Screen space, Y down. A fixed pool, nothing allocates after construction;
 * {@link #update} only runs while the screen runs, so a pause freezes them.
 */
public final class MeltFx {
    public static final int SPARKS = 8;
    /** Three ingredients melt together, once a scene. */
    public static final int CAPACITY = SPARKS * 3;
    /** The longest a spark lives. */
    public static final float LONGEST_SECONDS = .5f;
    private static final float SHORTEST_SECONDS = .3f;
    private static final float SIZE_MIN = 6f, SIZE_MAX = 9f;
    /** How far from the figure's middle a spark starts, px, and how much of the way to the brew it goes. */
    private static final float SPREAD = 18f, DRIFT_MIN = .2f, DRIFT_MAX = .7f;
    /** How far up a spark rises besides, px. */
    private static final float RISE_MIN = 3f, RISE_MAX = 14f;
    private static final float GOLD_R = .92f, GOLD_G = .55f, GOLD_B = 0f, GREEN_R = .08f, GREEN_G = .65f, GREEN_B = .14f;
    private static final float GOLD_SHARE = .6f;
    private static final float HALF = .5f, TWO = 2f;

    private final KimeriaParticleSystem particles;

    public MeltFx(long seed) { particles = new KimeriaParticleSystem(CAPACITY, seed); }

    /** A figure centred on ({@code x}, {@code y}) melts towards ({@code toX}, {@code toY}). */
    public void melt(float x, float y, float toX, float toY) {
        RandomXS128 random = particles.random();
        for (int n = 0; n < SPARKS; n++) {
            float fromX = x + (random.nextFloat() - HALF) * TWO * SPREAD, fromY = y + (random.nextFloat() - HALF) * TWO * SPREAD;
            float drift = DRIFT_MIN + random.nextFloat() * (DRIFT_MAX - DRIFT_MIN);
            float rise = RISE_MIN + random.nextFloat() * (RISE_MAX - RISE_MIN); // Y down: a rise subtracts
            boolean gold = random.nextFloat() < GOLD_SHARE;
            particles.spawn(KimeriaParticleSystem.KIND_FLAME, fromX, fromY, MathUtils.lerp(fromX, toX, drift),
                MathUtils.lerp(fromY, toY, drift) - rise, SHORTEST_SECONDS + random.nextFloat() * (LONGEST_SECONDS - SHORTEST_SECONDS),
                SIZE_MIN + random.nextFloat() * (SIZE_MAX - SIZE_MIN), gold ? GOLD_R : GREEN_R, gold ? GOLD_G : GREEN_G, gold ? GOLD_B : GREEN_B);
        }
    }

    public void update(float dt) { particles.update(dt); }
    public void render(Batch batch) { particles.render(batch, SoftDot.discRegion()); }
    public void clear() { particles.clear(); }

    public KimeriaParticleSystem particles() { return particles; }
}
