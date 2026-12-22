package com.jlogicsoftware.kimeria.effects;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.RandomXS128;

/**
 * What the effect classes of the monsters, their bodies and the fireball share (#977): two {@link KimeriaParticleSystem}s with their own seeded streams,
 * {@link #soft()} (drawn with {@link SoftDot}: glows, smoke, dust, poofs) and {@link #hard()} (drawn with {@link Shaders#whiteQuad()}:
 * flames, specks, chips), updated, drawn (soft first, hard on top; the shared regions are fetched only when something is alive) and cleared
 * together. One per {@code Level}. A subclass keeps its own look: its colours, counts and ranges are its own constants, handed to the
 * recipes below ({@link #poof}, {@link #fall}, {@link #dust}, {@link #steamUp}); what is the same in all of them lives here once. The random
 * calls of a recipe are in the order the classes had before it was pulled up ({@code EffectSpawnRecordingTest}).
 *
 * <p>Per-frame code: no allocation (the records are constants of the subclasses). World Y grows downward.
 */
public abstract class TwoPoolFx {
    static final int RED = 0, GREEN = 1, BLUE = 2;
    static final float WHITE = 1f;
    /** The palette the effects have in common: white, the pale and grey of a puff, the floor dust. */
    static final float[] WHITE_RGB = {WHITE, WHITE, WHITE}, PALE = {.847f, .839f, .910f}, GREY = {.604f, .592f, .678f}, DUST = {.420f, .353f, .227f};

    /** A death's ring of puffs: {@code puffs} of them spread evenly round the body, flying out {@code distMin} to {@code distMax} px. */
    record Poof(int puffs, float distMin, float distMax, float sizeMin, float sizeMax) {}
    /** A death's chips, flecks or feathers: {@code count} thrown from the body's middle, in turn from {@code colours}. */
    record Fall(int count, float spread, float drift, float life, float size, float[][] colours) {}
    /** A puff of dust on the floor: {@code count} of {@link #DUST} and {@link #GREY} in turn, born {@code low} to {@code high} px above it and rising. */
    record Dust(int count, float halfWidth, float low, float high, float riseMin, float riseMax, float lifeMin, float lifeMax, float sizeMin,
                float sizeMax) {}

    /** Pieces thrown from a point: {@code count} of them in turn from {@code colours}, {@code distMin} to {@code distMax} px away. */
    record Pieces(int count, float distMin, float distMax, float lifeMin, float lifeMax, float sizeMin, float sizeMax, float[][] colours) {}

    /** The life of a puff, one puff in {@code POOF_GREY_EVERY} grey and the rest pale (the poof reads lighter than the fireball's ring behind it). */
    private static final float POOF_LIFE_MIN = .4f, POOF_LIFE_MAX = .55f, POOF_ANGLE_JITTER = 15, CIRCLE = 360, QUARTER_TURN = 90;
    private static final int POOF_GREY_EVERY = 3;
    /** A puff of steam rising where fire took something: {@code PALE} and {@code GREY} in turn. */
    private static final float STEAM_RISE_MIN = 6, STEAM_RISE_MAX = 12, STEAM_DRIFT = 4, STEAM_LIFE_MIN = .3f, STEAM_LIFE_MAX = .45f;
    private static final float STEAM_SIZE_MIN = 3, STEAM_SIZE_MAX = 5;

    protected final KimeriaParticleSystem soft, hard;

    protected TwoPoolFx(int softCapacity, int hardCapacity, long seed, long hardSeedMix) {
        soft = new KimeriaParticleSystem(softCapacity, seed);
        hard = new KimeriaParticleSystem(hardCapacity, seed ^ hardSeedMix);
    }

    /** The pool drawn with {@link SoftDot}. */
    public KimeriaParticleSystem soft() { return soft; }
    /** The pool drawn with {@link Shaders#whiteQuad()}, on top of the soft one. */
    public KimeriaParticleSystem hard() { return hard; }

    static float range(RandomXS128 random, float min, float max) { return min + random.nextFloat() * (max - min); }

    /** The ring of puffs of a death round ({@code centreX}, {@code centreY}). */
    void poof(Poof p, float centreX, float centreY) {
        RandomXS128 random = soft.random();
        for (int i = 0; i < p.puffs; i++) {
            float angle = i * (CIRCLE / (float) p.puffs) + range(random, -POOF_ANGLE_JITTER, POOF_ANGLE_JITTER);
            float dist = range(random, p.distMin, p.distMax);
            float[] c = i % POOF_GREY_EVERY == 0 ? GREY : PALE;
            soft.spawn(KimeriaParticleSystem.KIND_SMOKE, centreX, centreY, centreX + MathUtils.cosDeg(angle) * dist,
                centreY + MathUtils.sinDeg(angle) * dist, range(random, POOF_LIFE_MIN, POOF_LIFE_MAX),
                range(random, p.sizeMin, p.sizeMax), c[RED], c[GREEN], c[BLUE]);
        }
    }

    /** The chips of a death, thrown from ({@code centreX}, {@code centreY}) to land at {@code endY}. */
    void fall(Fall f, float centreX, float centreY, float endY) {
        RandomXS128 random = hard.random();
        for (int i = 0; i < f.count; i++) {
            float x = centreX + range(random, -f.spread, f.spread);
            float[] c = f.colours[i % f.colours.length];
            hard.spawn(KimeriaParticleSystem.KIND_GRIT, x, centreY, x + range(random, -f.drift, f.drift), endY, f.life, f.size, c[RED], c[GREEN], c[BLUE]);
        }
    }

    /** Pieces thrown up and out off a floor, within {@code spreadDegrees} of straight up, from ({@code x}, {@code y}). */
    void fan(Pieces p, float spreadDegrees, float x, float y) {
        RandomXS128 random = hard.random();
        for (int i = 0; i < p.count; i++) {
            float angle = QUARTER_TURN + range(random, -spreadDegrees, spreadDegrees), dist = range(random, p.distMin, p.distMax);
            // World Y grows downward: a piece thrown up has a negative sine here, so the angle is mirrored about the floor line.
            piece(p, i, x, y, x + MathUtils.cosDeg(angle) * dist, y - MathUtils.sinDeg(angle) * dist, random);
        }
    }

    /** Pieces flying apart every way from ({@code x}, {@code y}). */
    void apart(Pieces p, float x, float y) {
        RandomXS128 random = hard.random();
        for (int i = 0; i < p.count; i++) {
            float angle = random.nextFloat() * CIRCLE, dist = range(random, p.distMin, p.distMax);
            piece(p, i, x, y, x + MathUtils.cosDeg(angle) * dist, y + MathUtils.sinDeg(angle) * dist, random);
        }
    }

    private void piece(Pieces p, int i, float x, float y, float endX, float endY, RandomXS128 random) {
        float[] c = p.colours[i % p.colours.length];
        hard.spawn(KimeriaParticleSystem.KIND_GRIT, x, y, endX, endY, range(random, p.lifeMin, p.lifeMax), range(random, p.sizeMin, p.sizeMax),
            c[RED], c[GREEN], c[BLUE]);
    }

    /** A puff of floor dust round {@code centreX} on {@code floorY}. */
    void dust(Dust d, float centreX, float floorY) {
        RandomXS128 random = soft.random();
        for (int i = 0; i < d.count; i++) {
            float x = centreX + range(random, -d.halfWidth, d.halfWidth), y = floorY - range(random, d.low, d.high);
            float[] c = (i & 1) == 0 ? DUST : GREY;
            soft.spawn(KimeriaParticleSystem.KIND_SMOKE, x, y, x, y - range(random, d.riseMin, d.riseMax),
                range(random, d.lifeMin, d.lifeMax), range(random, d.sizeMin, d.sizeMax), c[RED], c[GREEN], c[BLUE]);
        }
    }

    /** {@code count} puffs of steam rise from ({@code x}, {@code y}). */
    void steamUp(int count, float x, float y) {
        RandomXS128 random = soft.random();
        for (int i = 0; i < count; i++) {
            float[] c = (i & 1) == 0 ? PALE : GREY;
            soft.spawn(KimeriaParticleSystem.KIND_SMOKE, x, y, x + range(random, -STEAM_DRIFT, STEAM_DRIFT), y - range(random, STEAM_RISE_MIN, STEAM_RISE_MAX),
                range(random, STEAM_LIFE_MIN, STEAM_LIFE_MAX), range(random, STEAM_SIZE_MIN, STEAM_SIZE_MAX), c[RED], c[GREEN], c[BLUE]);
        }
    }

    public void update(float dt) {
        soft.update(dt);
        hard.update(dt);
    }

    /** The soft pool, then the hard one on top; the shared regions are fetched only when something is alive. */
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
