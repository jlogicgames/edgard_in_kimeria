package com.jlogicsoftware.kimeria.effects;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.RandomXS128;
import com.jlogicsoftware.kimeria.entity.enemy.BossAttacks;

/**
 * The particles of the forest boss's special attacks (#625, D157): the blow's wind-up specks and its burst, the soil and
 * bark of its roots, and the head-stomp blast's tell and burst (D204). One per {@code Level}, like {@link BeetleFx}. The blow kills in its dome (D174), the half ellipse
 * in a {@value BossAttacks#BLOW_WIDTH}x{@value BossAttacks#BLOW_HEIGHT} box on the boss's floor line: its specks are born on that
 * rim and drawn in, and every particle of its burst is born and ends inside it. The burst is a white flash and one hue, the
 * yellow-green {@code b8bc00} (at least 0.09 in OKLab from the spore and firefly limes, and farther from every other reserved
 * hue). The head-stomp blast (D204) is the same look at two to three times the size: its zone is the ellipse
 * {@value BossAttacks#STOMP_BLAST_WIDTH} px wide and {@value BossAttacks#STOMP_BLAST_HEIGHT} px each way from the body centre, cut
 * off at the floor line, and every one of its particles is born and ends inside it. Cosmetic: nothing reads it back. World Y grows downward: a rising particle ends at a smaller Y.
 */
public final class BossFx {
    /**
     * Measured peaks (BossFxTest, 40 seeds at 30/60/144 fps, both warning lengths): 2 soft and 325 hard, the hard from the
     * head-stomp blast's burst of 258 particles over the specks its tell still has alive (D204); the blow's burst (about 120) and
     * five roots hopping and shedding their chips stay far under it. At least 25 % headroom. A full pool only drops the oldest.
     */
    public static final int SOFT_CAPACITY = 8, HARD_CAPACITY = 416;
    private static final long HARD_SEED_MIX = 0x632BE59BD9B4E019L;
    private static final float HALF = .5f, WHITE = 1f, TWO = 2f;
    private static final int RED = 0, GREEN = 1, BLUE = 2;
    /** The blow's one hue, {@code b8bc00}. */
    public static final float BLOW_R = .722f, BLOW_G = .737f, BLOW_B = 0f;
    private static final float[] PALE = {.847f, .839f, .910f};
    private static final float RADIUS_X = BossAttacks.BLOW_WIDTH * HALF, RADIUS_Y = BossAttacks.BLOW_HEIGHT;
    /** Clamped particles end this far inside the dome's rim (D5). */
    private static final float SHAPE_INSET = 2;

    /** The head-stomp blast's zone radii; its tell's specks are born on the rim and its burst ends inside it (D204). */
    private static final float STOMP_RX = BossAttacks.STOMP_BLAST_WIDTH * HALF, STOMP_RY = BossAttacks.STOMP_BLAST_HEIGHT;
    private static final float STOMP_FLASH_SIZE = 140, STOMP_FLASH_LIFE = .14f, STOMP_CORE_SIZE = 76, STOMP_CORE_LIFE = .09f;
    private static final int STOMP_DOME_DOTS = 64, STOMP_RING_DOTS = 40, STOMP_SPRAY = 100, STOMP_CHIPS = 30, STOMP_DEBRIS = 24;
    private static final float STOMP_DOME_LIFE = .22f, STOMP_DOME_SIZE = 4;
    /** The ring starts at this share of the zone's radii and runs out to its rim. */
    private static final float STOMP_RING_FROM = .3f, STOMP_RING_LIFE = .30f, STOMP_RING_SIZE = 3;
    private static final float STOMP_SPRAY_REACH_MIN = 18, STOMP_SPRAY_REACH_MAX = STOMP_RX - 6, STOMP_SPRAY_LOW = 6;
    private static final float STOMP_SPRAY_LIFE_MIN = .24f, STOMP_SPRAY_LIFE_MAX = .42f, STOMP_SPRAY_SIZE_MIN = 1, STOMP_SPRAY_SIZE_MAX = 3;
    private static final float STOMP_CHIP_REACH_MIN = 24, STOMP_CHIP_REACH_MAX = STOMP_RX - 8, STOMP_CHIP_LIFE_MIN = .4f,
        STOMP_CHIP_LIFE_MAX = .6f, STOMP_CHIP_SIZE_MIN = 2, STOMP_CHIP_SIZE_MAX = 3;
    /** Bark and soil flung up from the body: it starts this far over the body centre at most, and rises at least this far. */
    private static final float STOMP_DEBRIS_START = 16, STOMP_DEBRIS_REACH_MIN = 8, STOMP_DEBRIS_REACH_MAX = 60,
        STOMP_DEBRIS_RISE_MIN = 24, STOMP_DEBRIS_LIFE_MIN = .5f, STOMP_DEBRIS_LIFE_MAX = .7f, STOMP_DEBRIS_PX = 2;
    /** Chips alternate white and green, and left and right every second one. */
    private static final int STOMP_CHIP_SIDE_BIT = 2;
    /** The lowest a burst particle may end, over the floor line. */
    private static final float STOMP_FLOOR_GAP = 1;

    private static final float SPECK_SIZE = 2, SPECK_LIFE_MIN = .3f, SPECK_LIFE_MAX = .4f, SPECK_WHITE_CHANCE = .35f;

    private static final float FLASH_SIZE = 56, FLASH_LIFE = .12f, CORE_SIZE = 28, CORE_LIFE = .07f;
    private static final int DOME_DOTS = 32, SPRAY = 30, CHIPS = 10;
    private static final float DOME_LIFE = .16f, DOME_SIZE = 4;
    /** Everything of the burst starts this far over the floor and flies up and out. */
    private static final float LIFT = 2;
    private static final float SPRAY_START_JITTER = 6, SPRAY_REACH_MIN = 12, SPRAY_REACH_MAX = 38, SPRAY_LOW = 3, SPRAY_HIGH = 30;
    private static final float SPRAY_LIFE_MIN = .18f, SPRAY_LIFE_MAX = .32f, SPRAY_SIZE_MIN = 1, SPRAY_SIZE_MAX = 3;
    private static final float CHIP_REACH_MIN = 14, CHIP_REACH_MAX = 36, CHIP_LIFE_MIN = .3f, CHIP_LIFE_MAX = .45f;
    private static final float CHIP_SIZE_MIN = 2, CHIP_SIZE_MAX = 3;

    // The roots' soil and bark: the lance root's colours (its grid's 8a5a30, 4a2e1c and efe6c4), in turn.
    private static final float[][] BARK = {{.541f, .353f, .188f}, {.290f, .180f, .110f}, {.937f, .902f, .769f}};
    private static final float SOIL_LIFE = .35f, SOIL_MIN = 4, SOIL_MAX = 10, SOIL_SPREAD = 5;
    private static final float BARK_LIFE = .5f, BARK_DROP = 20, BARK_SPREAD = 10, BARK_FROM = .5f, BARK_PX = 1;

    private final KimeriaParticleSystem soft, hard;
    private int emitted;

    public BossFx(long seed) {
        soft = new KimeriaParticleSystem(SOFT_CAPACITY, seed);
        hard = new KimeriaParticleSystem(HARD_CAPACITY, seed ^ HARD_SEED_MIX);
    }

    /** The flash ({@link SoftDot}). */
    public KimeriaParticleSystem soft() { return soft; }
    /** Specks, halo, spray, chips, soil and bark ({@link Shaders#whiteQuad()}). */
    public KimeriaParticleSystem hard() { return hard; }

    private static float range(RandomXS128 random, float min, float max) { return min + random.nextFloat() * (max - min); }

    /** One wind-up speck: born on the dome's rim over the floor line and drawn in to the boss's middle. */
    public void speck(float centreX, float centreY, float floorY) {
        RandomXS128 random = hard.random();
        float angle = random.nextFloat() * MathUtils.PI;
        boolean white = random.nextFloat() < SPECK_WHITE_CHANCE;
        hard.spawn(KimeriaParticleSystem.KIND_FLAME, centreX + MathUtils.cos(angle) * RADIUS_X, floorY - MathUtils.sin(angle) * RADIUS_Y,
            centreX, centreY, range(random, SPECK_LIFE_MIN, SPECK_LIFE_MAX), SPECK_SIZE,
            white ? WHITE : PALE[RED], white ? WHITE : PALE[GREEN], white ? WHITE : PALE[BLUE]);
    }

    /** The blow going off: the flash and its core lying on the floor, the halo to the rim, the spray and the flung chips. */
    public void burst(float centreX, float floorY) {
        float from = floorY - LIFT;
        soft.spawn(KimeriaParticleSystem.KIND_DOME, centreX, floorY, centreX, floorY, FLASH_LIFE, FLASH_SIZE, WHITE, WHITE, WHITE);
        soft.spawn(KimeriaParticleSystem.KIND_DOME, centreX, floorY, centreX, floorY, CORE_LIFE, CORE_SIZE, WHITE, WHITE, WHITE);
        for (int i = 0; i < DOME_DOTS; i++) {
            float angle = MathUtils.PI * (i + HALF) / DOME_DOTS;
            hard.spawn(KimeriaParticleSystem.KIND_FLAME, centreX, from, centreX + MathUtils.cos(angle) * RADIUS_X,
                Math.min(from, floorY - MathUtils.sin(angle) * RADIUS_Y), DOME_LIFE, DOME_SIZE, BLOW_R, BLOW_G, BLOW_B);
        }
        RandomXS128 random = hard.random();
        for (int i = 0; i < SPRAY; i++) {
            float side = (i & 1) == 0 ? 1 : -1;
            float startX = centreX + range(random, -SPRAY_START_JITTER, SPRAY_START_JITTER);
            float reach = range(random, SPRAY_REACH_MIN, SPRAY_REACH_MAX);
            float endY = Math.min(from, floorY - Math.min(range(random, SPRAY_LOW, SPRAY_HIGH), inside(reach)));
            hard.spawn(KimeriaParticleSystem.KIND_FLAME, startX, from, centreX + side * reach, endY,
                range(random, SPRAY_LIFE_MIN, SPRAY_LIFE_MAX), range(random, SPRAY_SIZE_MIN, SPRAY_SIZE_MAX), BLOW_R, BLOW_G, BLOW_B);
        }
        for (int i = 0; i < CHIPS; i++) {
            float side = (i & 1) == 0 ? 1 : -1;
            float reach = range(random, CHIP_REACH_MIN, CHIP_REACH_MAX);
            float endY = Math.min(from, floorY - Math.min(range(random, SPRAY_LOW, SPRAY_HIGH), inside(reach)));
            hard.spawn(KimeriaParticleSystem.KIND_GRIT, centreX, from, centreX + side * reach, endY,
                range(random, CHIP_LIFE_MIN, CHIP_LIFE_MAX), range(random, CHIP_SIZE_MIN, CHIP_SIZE_MAX), BLOW_R, BLOW_G, BLOW_B);
        }
    }

    /**
     * One head-stomp tell speck: born on the zone's rim (the ellipse round the body centre, cut off at the floor line and at the
     * clear stretch of ground from {@code from} to {@code to}) and drawn in to the body centre.
     */
    public void stompSpeck(float centreX, float centreY, float floorY, float from, float to) {
        RandomXS128 random = hard.random();
        float low = lowestAngle(centreY, floorY);
        float angle = -low + random.nextFloat() * (MathUtils.PI + TWO * low);
        boolean white = random.nextFloat() < SPECK_WHITE_CHANCE;
        hard.spawn(KimeriaParticleSystem.KIND_FLAME, MathUtils.clamp(centreX + MathUtils.cos(angle) * STOMP_RX, from, to),
            centreY - MathUtils.sin(angle) * STOMP_RY, centreX, centreY, range(random, SPECK_LIFE_MIN, SPECK_LIFE_MAX), SPECK_SIZE,
            white ? WHITE : PALE[RED], white ? WHITE : PALE[GREEN], white ? WHITE : PALE[BLUE]);
    }

    /** The angle under the horizontal at which the zone's rim meets the floor line, 0 when the centre is on it. */
    private static float lowestAngle(float centreY, float floorY) {
        return (float) Math.asin(Math.min(1f, Math.max(0f, floorY - centreY) / STOMP_RY));
    }

    /**
     * The head-stomp blast going off round the body centre (D204): a white flash and its core lying on the floor, a halo of dots
     * to the zone's upper rim, a ring of white dots expanding to the whole rim, the yellow-green spray and chips, and bark and
     * soil flung up from the body. Everything ends inside the zone, over the floor line and inside the clear stretch from {@code from}
     * to {@code to} (a boss near a protected span, D59, blasts a narrower zone: the flash shrinks with it).
     */
    public void stompBlast(float centreX, float centreY, float floorY, float from, float to) {
        float room = Math.min(centreX - from, to - centreX) * TWO, flash = Math.min(STOMP_FLASH_SIZE, room);
        float core = Math.min(STOMP_CORE_SIZE, room);
        soft.spawn(KimeriaParticleSystem.KIND_DOME, centreX, floorY, centreX, floorY, STOMP_FLASH_LIFE, flash, WHITE, WHITE, WHITE);
        soft.spawn(KimeriaParticleSystem.KIND_DOME, centreX, floorY, centreX, floorY, STOMP_CORE_LIFE, core, WHITE, WHITE, WHITE);
        float rx = STOMP_RX - SHAPE_INSET, ry = STOMP_RY - SHAPE_INSET, ceiling = floorY - STOMP_FLOOR_GAP;
        float lowest = from + SHAPE_INSET, highest = to - SHAPE_INSET;
        for (int i = 0; i < STOMP_DOME_DOTS; i++) {
            float angle = MathUtils.PI * (i + HALF) / STOMP_DOME_DOTS;
            hard.spawn(KimeriaParticleSystem.KIND_FLAME, centreX, centreY, MathUtils.clamp(centreX + MathUtils.cos(angle) * rx, lowest, highest),
                Math.min(ceiling, centreY - MathUtils.sin(angle) * ry), STOMP_DOME_LIFE, STOMP_DOME_SIZE, BLOW_R, BLOW_G, BLOW_B);
        }
        float low = lowestAngle(centreY, floorY);
        for (int i = 0; i < STOMP_RING_DOTS; i++) {
            float angle = -low + (MathUtils.PI + TWO * low) * (i + HALF) / STOMP_RING_DOTS;
            float cos = MathUtils.cos(angle), sin = MathUtils.sin(angle);
            hard.spawn(KimeriaParticleSystem.KIND_FLAME, MathUtils.clamp(centreX + cos * STOMP_RX * STOMP_RING_FROM, lowest, highest),
                centreY - sin * STOMP_RY * STOMP_RING_FROM, MathUtils.clamp(centreX + cos * rx, lowest, highest), Math.min(ceiling, centreY - sin * ry), STOMP_RING_LIFE, STOMP_RING_SIZE, WHITE, WHITE, WHITE);
        }
        RandomXS128 random = hard.random();
        for (int i = 0; i < STOMP_SPRAY; i++) {
            float side = (i & 1) == 0 ? 1 : -1;
            float reach = range(random, STOMP_SPRAY_REACH_MIN, STOMP_SPRAY_REACH_MAX);
            hard.spawn(KimeriaParticleSystem.KIND_FLAME, centreX + range(random, -SPRAY_START_JITTER, SPRAY_START_JITTER), centreY,
                MathUtils.clamp(centreX + side * reach, lowest, highest), risen(random, centreY, floorY, reach, STOMP_SPRAY_LOW),
                range(random, STOMP_SPRAY_LIFE_MIN, STOMP_SPRAY_LIFE_MAX), range(random, STOMP_SPRAY_SIZE_MIN, STOMP_SPRAY_SIZE_MAX),
                BLOW_R, BLOW_G, BLOW_B);
        }
        for (int i = 0; i < STOMP_CHIPS; i++) {
            float side = (i & STOMP_CHIP_SIDE_BIT) == 0 ? 1 : -1;
            boolean white = (i & 1) == 0;
            float reach = range(random, STOMP_CHIP_REACH_MIN, STOMP_CHIP_REACH_MAX);
            hard.spawn(KimeriaParticleSystem.KIND_GRIT, centreX, centreY, MathUtils.clamp(centreX + side * reach, lowest, highest),
                risen(random, centreY, floorY, reach, STOMP_SPRAY_LOW), range(random, STOMP_CHIP_LIFE_MIN, STOMP_CHIP_LIFE_MAX),
                range(random, STOMP_CHIP_SIZE_MIN, STOMP_CHIP_SIZE_MAX), white ? WHITE : BLOW_R, white ? WHITE : BLOW_G,
                white ? WHITE : BLOW_B);
        }
        for (int i = 0; i < STOMP_DEBRIS; i++) {
            float side = (i & 1) == 0 ? 1 : -1;
            float reach = range(random, STOMP_DEBRIS_REACH_MIN, STOMP_DEBRIS_REACH_MAX);
            float[] c = BARK[emitted];
            emitted = (emitted + 1) % BARK.length;
            hard.spawn(KimeriaParticleSystem.KIND_GRIT, centreX + side * range(random, 0, SPRAY_START_JITTER),
                centreY - random.nextFloat() * STOMP_DEBRIS_START, MathUtils.clamp(centreX + side * reach, lowest, highest),
                risen(random, centreY, floorY, reach, STOMP_DEBRIS_RISE_MIN), range(random, STOMP_DEBRIS_LIFE_MIN, STOMP_DEBRIS_LIFE_MAX),
                STOMP_DEBRIS_PX, c[RED], c[GREEN], c[BLUE]);
        }
    }

    /**
     * Where a particle {@code across} px beside the body centre ends when it flies up: {@code least} to the zone's height there
     * over the centre (never more than the zone allows), and never under the floor line.
     */
    private static float risen(RandomXS128 random, float centreY, float floorY, float across, float least) {
        float share = across / STOMP_RX;
        float room = Math.max(0, STOMP_RY * (float) Math.sqrt(Math.max(0, 1 - share * share)) - SHAPE_INSET);
        return Math.min(floorY - STOMP_FLOOR_GAP, centreY - Math.min(room, range(random, Math.min(least, room), room)));
    }

    /** How far above the floor a particle may end, {@code across} px beside the boss's middle. */
    private static float inside(float across) {
        float share = across / RADIUS_X;
        return Math.max(0, RADIUS_Y * (float) Math.sqrt(Math.max(0, 1 - share * share)) - SHAPE_INSET);
    }

    /** One soil speck hopping off a root's lips during the warning. */
    public void soil(float centreX, float lipY) {
        RandomXS128 random = hard.random();
        chip(centreX, lipY, centreX + (random.nextFloat() * TWO - 1f) * SOIL_SPREAD, lipY - range(random, SOIL_MIN, SOIL_MAX), SOIL_LIFE);
    }

    /** Bark chips falling off the upper half of a root's column as it sinks. */
    public void bark(float centreX, float floorY, float height, float width, int count) {
        RandomXS128 random = hard.random();
        for (int i = 0; i < count; i++) {
            float y = floorY - height * (BARK_FROM + random.nextFloat() * (1f - BARK_FROM)), side = random.nextFloat() * TWO - 1f;
            chip(centreX + side * width * HALF, y, centreX + side * BARK_SPREAD, y + BARK_DROP, BARK_LIFE);
        }
    }

    private void chip(float x0, float y0, float x1, float y1, float life) {
        float[] c = BARK[emitted];
        emitted = (emitted + 1) % BARK.length;
        hard.spawn(KimeriaParticleSystem.KIND_GRIT, x0, y0, x1, y1, life, BARK_PX, c[RED], c[GREEN], c[BLUE]);
    }

    public void update(float dt) {
        soft.update(dt);
        hard.update(dt);
    }

    /** The flash, then the specks and chips on top; the shared regions are fetched only when something is alive. */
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
