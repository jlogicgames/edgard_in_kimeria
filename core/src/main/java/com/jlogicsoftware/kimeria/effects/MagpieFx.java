package com.jlogicsoftware.kimeria.effects;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.RandomXS128;

/**
 * The forest magpie's effects (#949, D221): the sparks its pine cone sheds as it plummets, the burst where the cone lands (hit
 * or miss, D93), the pieces when a weapon cuts the cone in the air and the steam when fire takes it, and the magpie's death. The
 * cone, the bough and the shadow on the floor are authored sprites drawn by the magpie; the end of the body it leaves (D101) is
 * {@link RemainsFx}. One per {@code Level}, like {@link SnailFx}; two {@link KimeriaParticleSystem}s with their own seeded streams.
 * {@link #soft()} holds the landing's dust, the steam and the death poof ({@code KIND_SMOKE}), drawn with {@link SoftDot};
 * {@link #hard()} holds the cone's sparks and scales, the feathers and the body's chips ({@code KIND_GRIT}, {@code KIND_FLAME}),
 * drawn with {@link Shaders#whiteQuad()}.
 *
 * <p>Colours: the cone's own (the danger family, #236: dark scale {@code 5a1e14}, scale {@code 9a3a1c}, tip {@code ff6b57}, light
 * {@code ffb08a}), the smoke's pale and grey, and the bird's own blue-violet and white for the death's feathers and the body's crumble
 * ({@link #MAGPIE_CHIPS}). No reserved hue. Cosmetic: nothing reads it back. World Y grows downward: a falling particle ends at a
 * larger Y. Particles advance only in {@link #update}, so pause freezes them.
 */
public final class MagpieFx {
    /**
     * Measured peaks (MagpieFxTest: three magpies throwing 0.1 s apart at the assist's longest warning, their cones shedding sparks
     * and bursting, a fourth cone cut and a fifth steamed, and three magpies dying, 40 seeds, 30/60/144 fps), with at least 25 %
     * headroom. A full pool only drops the oldest.
     */
    public static final int SOFT_CAPACITY = 72, HARD_CAPACITY = 128;
    private static final long HARD_SEED_MIX = 0x2545F4914F6CDD1DL;

    private static final int RED = 0, GREEN = 1, BLUE = 2;
    private static final float[] CONE_DARK = {.353f, .118f, .078f}, CONE_MID = {.604f, .227f, .110f}, CONE_TIP = {1f, .420f, .341f},
        CONE_LIGHT = {1f, .690f, .541f};
    private static final float[] PALE = {.847f, .839f, .910f}, GREY = {.604f, .592f, .678f}, DUST = {.420f, .353f, .227f};
    private static final float[] VIOLET = {.165f, .133f, .314f}, VIOLET_LIGHT = {.251f, .216f, .486f}, WHITE = {.957f, .941f, 1f}, WHITE_SHADE = {.784f, .769f, .910f};
    /** The magpie body's crumble chips (D101, {@link RemainsFx#crumble}): magpie-body.grid's back, its lit back, the white patch and its shade. */
    public static final float[][] MAGPIE_CHIPS = {VIOLET, WHITE, VIOLET_LIGHT, WHITE_SHADE};
    private static final float[][] CONE_CHIPS = {CONE_DARK, CONE_MID, CONE_TIP, CONE_LIGHT};
    private static final float[][] DEATH_FEATHERS = {VIOLET, WHITE, VIOLET_LIGHT, WHITE_SHADE};

    // The cone's sparks: 1 px, shed behind it as it flies, falling a few px and fading.
    private static final float SPARK_SIZE = 1, SPARK_LIFE = .22f, SPARK_DRIFT = 2.5f, SPARK_FALL = 5;

    // The landing: scales thrown up and out along the floor, and a puff of dust.
    private static final int BURST_SCALES = 12, BURST_DUST = 4;
    private static final float BURST_SPREAD_DEGREES = 70, BURST_DIST_MIN = 6, BURST_DIST_MAX = 16, BURST_LIFE_MIN = .2f, BURST_LIFE_MAX = .32f;
    private static final float BURST_SIZE_MIN = 1, BURST_SIZE_MAX = 2.5f, BURST_DUST_RISE_MIN = 3, BURST_DUST_RISE_MAX = 8, BURST_DUST_SPREAD = 10;
    private static final float BURST_DUST_LIFE_MIN = .25f, BURST_DUST_LIFE_MAX = .4f, BURST_DUST_SIZE_MIN = 3, BURST_DUST_SIZE_MAX = 6;
    private static final float QUARTER_TURN = 90, FLOOR_INSET = 1;

    // A weapon cuts the cone in the air: a few scales fly apart where it was.
    private static final int CUT_PIECES = 6;
    private static final float CUT_DIST_MIN = 3, CUT_DIST_MAX = 9, CUT_LIFE_MIN = .2f, CUT_LIFE_MAX = .3f, CIRCLE = 360;

    // Fire takes the cone: a puff of steam rising, then the pieces of a cut.
    private static final int STEAM = 4;
    private static final float STEAM_RISE_MIN = 6, STEAM_RISE_MAX = 12, STEAM_DRIFT = 4, STEAM_LIFE_MIN = .3f, STEAM_LIFE_MAX = .45f;
    private static final float STEAM_SIZE_MIN = 3, STEAM_SIZE_MAX = 5;

    // The magpie's death: a pale poof in a ring and a few feathers to the floor line.
    private static final int POOF = 10, FEATHERS = 5;
    private static final int POOF_GREY_EVERY = 3;
    private static final float POOF_DIST_MIN = 8, POOF_DIST_MAX = 14, POOF_LIFE_MIN = .4f, POOF_LIFE_MAX = .55f, POOF_SIZE_MIN = 5, POOF_SIZE_MAX = 8;
    private static final float POOF_ANGLE_JITTER = 15, FEATHER_SPREAD = 9, FEATHER_DRIFT = 10, FEATHER_FALL = 18, FEATHER_LIFE = .6f, FEATHER_SIZE = 1.5f;

    private final KimeriaParticleSystem soft, hard;

    public MagpieFx(long seed) {
        soft = new KimeriaParticleSystem(SOFT_CAPACITY, seed);
        hard = new KimeriaParticleSystem(HARD_CAPACITY, seed ^ HARD_SEED_MIX);
    }

    /** The landing's dust, the steam and the poof ({@link SoftDot}). */
    public KimeriaParticleSystem soft() { return soft; }
    /** Sparks, scales, feathers and chips ({@link Shaders#whiteQuad()}). */
    public KimeriaParticleSystem hard() { return hard; }

    private static float range(RandomXS128 random, float min, float max) { return min + random.nextFloat() * (max - min); }

    /** One spark shed by the cone in flight at ({@code x}, {@code y}): it falls a few px and fades. */
    public void spark(float x, float y, boolean tip) {
        RandomXS128 random = hard.random();
        float[] c = tip ? CONE_TIP : CONE_MID;
        hard.spawn(KimeriaParticleSystem.KIND_FLAME, x, y, x + range(random, -SPARK_DRIFT, SPARK_DRIFT), y + SPARK_FALL, SPARK_LIFE, SPARK_SIZE, c[RED], c[GREEN], c[BLUE]);
    }

    /**
     * The cone lands at ({@code x}, {@code floorY}), hit or miss (D93): scales thrown up and out, mostly flat along the floor, and a
     * puff of dust.
     */
    public void burst(float x, float floorY) {
        RandomXS128 random = hard.random();
        for (int i = 0; i < BURST_SCALES; i++) {
            float angle = QUARTER_TURN + range(random, -BURST_SPREAD_DEGREES, BURST_SPREAD_DEGREES), dist = range(random, BURST_DIST_MIN, BURST_DIST_MAX);
            float[] c = CONE_CHIPS[i % CONE_CHIPS.length];
            // World Y grows downward: a scale thrown up has a negative sine here, so the angle is mirrored about the floor line.
            hard.spawn(KimeriaParticleSystem.KIND_GRIT, x, floorY - FLOOR_INSET, x + MathUtils.cosDeg(angle) * dist, floorY - FLOOR_INSET - MathUtils.sinDeg(angle) * dist,
                range(random, BURST_LIFE_MIN, BURST_LIFE_MAX), range(random, BURST_SIZE_MIN, BURST_SIZE_MAX), c[RED], c[GREEN], c[BLUE]);
        }
        RandomXS128 dustRandom = soft.random();
        for (int i = 0; i < BURST_DUST; i++) {
            float dx = range(dustRandom, -BURST_DUST_SPREAD, BURST_DUST_SPREAD);
            float[] c = (i & 1) == 0 ? DUST : GREY;
            soft.spawn(KimeriaParticleSystem.KIND_SMOKE, x + dx, floorY - FLOOR_INSET, x + dx, floorY - range(dustRandom, BURST_DUST_RISE_MIN, BURST_DUST_RISE_MAX),
                range(dustRandom, BURST_DUST_LIFE_MIN, BURST_DUST_LIFE_MAX), range(dustRandom, BURST_DUST_SIZE_MIN, BURST_DUST_SIZE_MAX), c[RED], c[GREEN], c[BLUE]);
        }
    }

    /** A weapon cuts the cone at ({@code x}, {@code y}): a few scales fly apart where it was. */
    public void cut(float x, float y) {
        RandomXS128 random = hard.random();
        for (int i = 0; i < CUT_PIECES; i++) {
            float angle = random.nextFloat() * CIRCLE, dist = range(random, CUT_DIST_MIN, CUT_DIST_MAX);
            float[] c = CONE_CHIPS[i % CONE_CHIPS.length];
            hard.spawn(KimeriaParticleSystem.KIND_GRIT, x, y, x + MathUtils.cosDeg(angle) * dist, y + MathUtils.sinDeg(angle) * dist,
                range(random, CUT_LIFE_MIN, CUT_LIFE_MAX), range(random, BURST_SIZE_MIN, BURST_SIZE_MAX), c[RED], c[GREEN], c[BLUE]);
        }
    }

    /** Fire takes the cone at ({@code x}, {@code y}): a puff of steam rises, and its pieces fly apart. */
    public void steam(float x, float y) {
        RandomXS128 random = soft.random();
        for (int i = 0; i < STEAM; i++) {
            float[] c = (i & 1) == 0 ? PALE : GREY;
            soft.spawn(KimeriaParticleSystem.KIND_SMOKE, x, y, x + range(random, -STEAM_DRIFT, STEAM_DRIFT), y - range(random, STEAM_RISE_MIN, STEAM_RISE_MAX),
                range(random, STEAM_LIFE_MIN, STEAM_LIFE_MAX), range(random, STEAM_SIZE_MIN, STEAM_SIZE_MAX), c[RED], c[GREEN], c[BLUE]);
        }
        cut(x, y);
    }

    /** The death of a magpie centred on ({@code centreX}, {@code centreY}): a pale poof and feathers drifting down. */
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
            float[] c = DEATH_FEATHERS[i % DEATH_FEATHERS.length];
            hard.spawn(KimeriaParticleSystem.KIND_GRIT, x, centreY, x + range(featherRandom, -FEATHER_DRIFT, FEATHER_DRIFT), centreY + FEATHER_FALL, FEATHER_LIFE,
                FEATHER_SIZE, c[RED], c[GREEN], c[BLUE]);
        }
    }

    public void update(float dt) {
        soft.update(dt);
        hard.update(dt);
    }

    /** Dust, steam and poof, then the sparks, scales and feathers on top; the shared regions are fetched only when something is alive. */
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
