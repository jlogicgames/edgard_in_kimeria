package com.jlogicsoftware.kimeria.effects;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.RandomXS128;

/**
 * The forest owl's effects (#955, D250): the feathers it sheds as it dives and the burst of them where it leaves its bough, and its
 * death (a pale poof and feathers drifting down). The owl, its bough and its eyes are authored sprites drawn by the owl; the end of
 * the body it leaves (D101) is {@link RemainsFx}. One per {@code Level}, like {@link SnailFx}; two {@link KimeriaParticleSystem}s with
 * their own seeded streams. {@link #soft()} holds the poof ({@code KIND_SMOKE}), drawn with {@link SoftDot}; {@link #hard()} holds the
 * feathers and the body's chips ({@code KIND_GRIT}), drawn with {@link Shaders#whiteQuad()}.
 *
 * <p>Colours: the owl's own feather tones of {@code owl.grid} (dark {@code 3a2c4a}, mid {@code 5c4a6e}, breast {@code b4a488}, its shade
 * {@code 8c7c6c}) and the smoke's pale and grey. No reserved hue. Cosmetic: nothing reads it back. World Y grows downward: a falling
 * particle ends at a larger Y. Particles advance only in {@link #update}, so pause freezes them.
 */
public final class OwlFx {
    /**
     * Measured peaks (OwlFxTest: three owls diving 0.1 s apart, shedding feathers all the way, and three dying, 40 seeds, 30/60/144
     * fps), with at least 25 % headroom. A full pool only drops the oldest.
     */
    public static final int SOFT_CAPACITY = 72, HARD_CAPACITY = 160;
    private static final long HARD_SEED_MIX = 0x7F4A7C15B3E1D2A9L;

    private static final int RED = 0, GREEN = 1, BLUE = 2;
    private static final float[] DARK = {.227f, .173f, .290f}, MID = {.361f, .290f, .431f}, BREAST = {.706f, .643f, .533f}, SHADE = {.549f, .486f, .424f};
    private static final float[] PALE = {.847f, .839f, .910f}, GREY = {.604f, .592f, .678f};
    /** The owl body's crumble chips (D101, {@link RemainsFx#crumble}): owl-body.grid's dark feather, its mid tone, the breast and its shade. */
    public static final float[][] OWL_CHIPS = {DARK, BREAST, MID, SHADE};

    // A feather shed in the dive: 1 to 2 px, drifting up and back (the owl falls, so they stay behind it) and fading.
    private static final float SHED_SIZE_MIN = 1, SHED_SIZE_MAX = 2, SHED_LIFE_MIN = .25f, SHED_LIFE_MAX = .4f, SHED_DRIFT = 6, SHED_RISE_MIN = 3, SHED_RISE_MAX = 9;

    // The leap from the bough: feathers thrown out in a ring.
    private static final int LAUNCH_FEATHERS = 10;
    private static final float LAUNCH_DIST_MIN = 6, LAUNCH_DIST_MAX = 16, LAUNCH_LIFE_MIN = .3f, LAUNCH_LIFE_MAX = .45f, CIRCLE = 360;

    // The owl's death: a pale poof in a ring and a few feathers to the floor line.
    private static final int POOF = 8, FEATHERS = 8;
    private static final int POOF_GREY_EVERY = 3;
    private static final float POOF_DIST_MIN = 8, POOF_DIST_MAX = 15, POOF_LIFE_MIN = .4f, POOF_LIFE_MAX = .55f, POOF_SIZE_MIN = 5, POOF_SIZE_MAX = 9;
    private static final float POOF_ANGLE_JITTER = 15, FEATHER_SPREAD = 11, FEATHER_DRIFT = 12, FEATHER_FALL = 20, FEATHER_LIFE = .65f, FEATHER_SIZE = 1.5f;

    private final KimeriaParticleSystem soft, hard;

    public OwlFx(long seed) {
        soft = new KimeriaParticleSystem(SOFT_CAPACITY, seed);
        hard = new KimeriaParticleSystem(HARD_CAPACITY, seed ^ HARD_SEED_MIX);
    }

    /** The poof ({@link SoftDot}). */
    public KimeriaParticleSystem soft() { return soft; }
    /** Feathers and chips ({@link Shaders#whiteQuad()}). */
    public KimeriaParticleSystem hard() { return hard; }

    private static float range(RandomXS128 random, float min, float max) { return min + random.nextFloat() * (max - min); }

    /** One feather shed by the diving owl at ({@code x}, {@code y}): it drifts up and aside and fades. */
    public void shed(float x, float y, boolean pale) {
        RandomXS128 random = hard.random();
        float[] c = pale ? BREAST : MID;
        hard.spawn(KimeriaParticleSystem.KIND_GRIT, x, y, x + range(random, -SHED_DRIFT, SHED_DRIFT), y - range(random, SHED_RISE_MIN, SHED_RISE_MAX),
            range(random, SHED_LIFE_MIN, SHED_LIFE_MAX), range(random, SHED_SIZE_MIN, SHED_SIZE_MAX), c[RED], c[GREEN], c[BLUE]);
    }

    /** The owl leaves its bough at ({@code x}, {@code y}), its body's centre: feathers fly out in a ring. */
    public void launch(float x, float y) {
        RandomXS128 random = hard.random();
        for (int i = 0; i < LAUNCH_FEATHERS; i++) {
            float angle = i * (CIRCLE / LAUNCH_FEATHERS) + range(random, -POOF_ANGLE_JITTER, POOF_ANGLE_JITTER), dist = range(random, LAUNCH_DIST_MIN, LAUNCH_DIST_MAX);
            float[] c = OWL_CHIPS[i % OWL_CHIPS.length];
            hard.spawn(KimeriaParticleSystem.KIND_GRIT, x, y, x + MathUtils.cosDeg(angle) * dist, y + MathUtils.sinDeg(angle) * dist,
                range(random, LAUNCH_LIFE_MIN, LAUNCH_LIFE_MAX), range(random, SHED_SIZE_MIN, SHED_SIZE_MAX), c[RED], c[GREEN], c[BLUE]);
        }
    }

    /** The death of an owl centred on ({@code centreX}, {@code centreY}): a pale poof and feathers drifting down. */
    public void poof(float centreX, float centreY) {
        RandomXS128 random = soft.random();
        for (int i = 0; i < POOF; i++) {
            float angle = i * (CIRCLE / (float) POOF) + range(random, -POOF_ANGLE_JITTER, POOF_ANGLE_JITTER), dist = range(random, POOF_DIST_MIN, POOF_DIST_MAX);
            float[] c = i % POOF_GREY_EVERY == 0 ? GREY : PALE;
            soft.spawn(KimeriaParticleSystem.KIND_SMOKE, centreX, centreY, centreX + MathUtils.cosDeg(angle) * dist, centreY + MathUtils.sinDeg(angle) * dist,
                range(random, POOF_LIFE_MIN, POOF_LIFE_MAX), range(random, POOF_SIZE_MIN, POOF_SIZE_MAX), c[RED], c[GREEN], c[BLUE]);
        }
        RandomXS128 featherRandom = hard.random();
        for (int i = 0; i < FEATHERS; i++) {
            float x = centreX + range(featherRandom, -FEATHER_SPREAD, FEATHER_SPREAD);
            float[] c = OWL_CHIPS[i % OWL_CHIPS.length];
            hard.spawn(KimeriaParticleSystem.KIND_GRIT, x, centreY, x + range(featherRandom, -FEATHER_DRIFT, FEATHER_DRIFT), centreY + FEATHER_FALL, FEATHER_LIFE,
                FEATHER_SIZE, c[RED], c[GREEN], c[BLUE]);
        }
    }

    public void update(float dt) {
        soft.update(dt);
        hard.update(dt);
    }

    /** The poof, then the feathers and chips on top; the shared regions are fetched only when something is alive. */
    public void render(Batch batch) {
        if (soft.count() > 0) soft.render(batch, SoftDot.region());
        if (hard.count() > 0) hard.render(batch, Shaders.whiteQuad());
    }

    /** Room change, retry and level restart: nothing carries over. */
    public void clear() {
        soft.clear();
        hard.clear();
    }
}
