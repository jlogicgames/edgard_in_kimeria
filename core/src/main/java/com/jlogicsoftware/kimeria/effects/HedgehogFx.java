package com.jlogicsoftware.kimeria.effects;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.RandomXS128;

/**
 * The forest hedgehog's effects (#950, D221): the specks its roll-up throws out as the spines rise, the pale sparks of the sword
 * clinking on the spines, and its death. The hedgehog itself, soft or rolled up, is an authored sprite drawn by the hedgehog; the end
 * of the body it leaves (D101) is {@link RemainsFx}. One per {@code Level}, like {@link SnailFx}; two {@link KimeriaParticleSystem}s
 * with their own seeded streams. {@link #soft()} holds the death poof ({@code KIND_SMOKE}), drawn with {@link SoftDot};
 * {@link #hard()} holds the specks and sparks ({@code KIND_FLAME}, opaque squares that shrink out) and the death's chips
 * ({@code KIND_GRIT}), drawn with {@link Shaders#whiteQuad()}.
 *
 * <p>The specks are born inside the ball's rim and fly out past it, pale, over the whole roll-up, so the rising of the spines is seen
 * as well as the sprite shows it (D7, D93). The sparks of a clink fly away from the blade, from the spines it met. Colours: the spine
 * tip's pale and rose ({@code f4d4de}, {@code c87896}, {@code b85a80}), the smoke's pale and grey, the live spines and skin for the
 * death's chips (the danger family, #236) and the body's palette for its crumble (D117) ({@link #HEDGEHOG_CHIPS}). No reserved hue.
 * Cosmetic: nothing reads it back. World Y grows downward: a falling particle ends at a larger Y. Particles advance only in
 * {@link #update}, so pause freezes them.
 */
public final class HedgehogFx {
    /**
     * Measured peaks 30 soft and 57 hard (HedgehogFxTest: three hedgehogs rolling up 0.1 s apart at the assist's 0.8 s warning, clinked twice each, and
     * three others dying, 40 seeds, 30/60/144 fps): see the test's output; with at least 25 % headroom. A full pool only drops the oldest.
     */
    public static final int SOFT_CAPACITY = 40, HARD_CAPACITY = 80;
    private static final long HARD_SEED_MIX = 0x9E3779B97F4A7C15L;

    private static final int RED = 0, GREEN = 1, BLUE = 2;
    private static final float[] TIP = {.957f, .831f, .871f}, ROSE = {.784f, .471f, .588f}, EDGE = {.722f, .353f, .502f};
    private static final float[] PALE = {.847f, .839f, .910f}, GREY = {.604f, .592f, .678f};
    private static final float[] SPINE = {.525f, .063f, .122f}, SPINE_DARK = {.290f, .047f, .133f};
    private static final float[] SKIN = {.690f, .486f, .549f}, SKIN_SHADE = {.604f, .376f, .439f};
    /** The death's chips: hedgehog.grid's crimson and plum spines and its pale skin. */
    private static final float[][] DEATH_CHIPS = {SPINE, SKIN, SPINE_DARK, SKIN_SHADE};
    /** The hedgehog body's crumble chips (D101, {@link RemainsFx#crumble}): hedgehog-body.grid's plum and crimson spines and its skin. */
    public static final float[][] HEDGEHOG_CHIPS = {SPINE_DARK, SPINE, SKIN, SKIN_SHADE};

    // Roll-up specks: 1 px, born inside the ball's rim on its upper half and thrown out past it.
    private static final float SPECK_SIZE = 1, SPECK_LIFE_MIN = .2f, SPECK_LIFE_MAX = .3f, SPECK_INNER = .6f, SPECK_OUT = 5;
    private static final float SPECK_TIP_CHANCE = .5f, HALF_TURN = 180, CIRCLE = 360;

    // A clink: pale sparks thrown away from the blade, with a little lift.
    private static final int SPARKS = 5;
    private static final float SPARK_DIST_MIN = 5, SPARK_DIST_MAX = 11, SPARK_LIFT_MIN = 1, SPARK_LIFT_MAX = 6, SPARK_LIFE_MIN = .12f,
        SPARK_LIFE_MAX = .2f, SPARK_SIZE = 1, SPARK_SPREAD = 4;

    // Death (any weapon): a pale poof in a ring and a few chips to the floor.
    private static final int POOF = 10, CHIPS = 4;
    /** One puff in this many is grey, the rest pale: the poof reads lighter than the fireball's ring behind it. */
    private static final int POOF_GREY_EVERY = 3;
    private static final float POOF_DIST_MIN = 9, POOF_DIST_MAX = 15, POOF_LIFE_MIN = .4f, POOF_LIFE_MAX = .55f;
    private static final float POOF_SIZE_MIN = 5, POOF_SIZE_MAX = 8, POOF_ANGLE_JITTER = 15;
    private static final float CHIP_SPREAD = 7, CHIP_DRIFT = 10, CHIP_LIFE = .45f, CHIP_SIZE = 1, CHIP_FLOOR_INSET = 1;

    private final KimeriaParticleSystem soft, hard;

    public HedgehogFx(long seed) {
        soft = new KimeriaParticleSystem(SOFT_CAPACITY, seed);
        hard = new KimeriaParticleSystem(HARD_CAPACITY, seed ^ HARD_SEED_MIX);
    }

    /** The death poof ({@link SoftDot}). */
    public KimeriaParticleSystem soft() { return soft; }
    /** Specks, sparks and chips ({@link Shaders#whiteQuad()}). */
    public KimeriaParticleSystem hard() { return hard; }

    private static float range(RandomXS128 random, float min, float max) { return min + random.nextFloat() * (max - min); }

    /**
     * One roll-up speck for a ball centred on ({@code cx}, {@code cy}) with spines out to {@code radius}: born inside the rim, on the
     * upper half (the lower half is the ground), and thrown out {@link #SPECK_OUT} px past it.
     */
    public void speck(float cx, float cy, float radius) {
        RandomXS128 random = hard.random();
        float angle = HALF_TURN + random.nextFloat() * HALF_TURN, cos = MathUtils.cosDeg(angle), sin = MathUtils.sinDeg(angle);
        float[] c = random.nextFloat() < SPECK_TIP_CHANCE ? TIP : ROSE;
        hard.spawn(KimeriaParticleSystem.KIND_FLAME, cx + cos * radius * SPECK_INNER, cy + sin * radius * SPECK_INNER,
            cx + cos * (radius + SPECK_OUT), cy + sin * (radius + SPECK_OUT), range(random, SPECK_LIFE_MIN, SPECK_LIFE_MAX), SPECK_SIZE,
            c[RED], c[GREEN], c[BLUE]);
    }

    /** The sword meets the spines at ({@code x}, {@code y}): pale sparks thrown away the way {@code away} points (+1 right, -1 left). */
    public void clink(float x, float y, float away) {
        RandomXS128 random = hard.random();
        for (int i = 0; i < SPARKS; i++) {
            float dist = range(random, SPARK_DIST_MIN, SPARK_DIST_MAX), lift = range(random, SPARK_LIFT_MIN, SPARK_LIFT_MAX);
            float[] c = (i & 1) == 0 ? TIP : EDGE;
            float sy = y + range(random, -SPARK_SPREAD, SPARK_SPREAD);
            // World Y grows downward: a spark thrown up ends at a smaller Y.
            hard.spawn(KimeriaParticleSystem.KIND_FLAME, x, sy, x + away * dist, sy - lift, range(random, SPARK_LIFE_MIN, SPARK_LIFE_MAX),
                SPARK_SIZE, c[RED], c[GREEN], c[BLUE]);
        }
    }

    /** The death of a hedgehog centred on ({@code centreX}, {@code centreY}) standing on {@code floorY}: a pale poof and chips. */
    public void poof(float centreX, float centreY, float floorY) {
        RandomXS128 random = soft.random();
        for (int i = 0; i < POOF; i++) {
            float angle = i * (CIRCLE / (float) POOF) + range(random, -POOF_ANGLE_JITTER, POOF_ANGLE_JITTER);
            float dist = range(random, POOF_DIST_MIN, POOF_DIST_MAX);
            float[] c = i % POOF_GREY_EVERY == 0 ? GREY : PALE;
            soft.spawn(KimeriaParticleSystem.KIND_SMOKE, centreX, centreY, centreX + MathUtils.cosDeg(angle) * dist,
                centreY + MathUtils.sinDeg(angle) * dist, range(random, POOF_LIFE_MIN, POOF_LIFE_MAX),
                range(random, POOF_SIZE_MIN, POOF_SIZE_MAX), c[RED], c[GREEN], c[BLUE]);
        }
        RandomXS128 chipRandom = hard.random();
        for (int i = 0; i < CHIPS; i++) {
            float x = centreX + range(chipRandom, -CHIP_SPREAD, CHIP_SPREAD);
            float[] c = DEATH_CHIPS[i % DEATH_CHIPS.length];
            hard.spawn(KimeriaParticleSystem.KIND_GRIT, x, centreY, x + range(chipRandom, -CHIP_DRIFT, CHIP_DRIFT), floorY - CHIP_FLOOR_INSET,
                CHIP_LIFE, CHIP_SIZE, c[RED], c[GREEN], c[BLUE]);
        }
    }

    public void update(float dt) {
        soft.update(dt);
        hard.update(dt);
    }

    /** The poof, then the specks, sparks and chips on top; the shared regions are fetched only when something is alive. */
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
