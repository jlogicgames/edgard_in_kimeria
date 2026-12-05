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
 * hue). The head-stomp blast (D204) is an explosion, not the blow's even dome at twice the size: a fireball of soft blobs that
 * bursts from the body centre (hot white, then pale, then deep green), smoke and dust, a thin shockwave ring, sparks, embers and
 * bark of every speed, angle and life, three pops after the first. Its zone is the ellipse
 * {@value BossAttacks#STOMP_BLAST_WIDTH} px wide and {@value BossAttacks#STOMP_BLAST_HEIGHT} px each way from the body centre, cut
 * off at the floor line, and every one of its particles is born and ends inside it (a soft blob's drawn box lies in the zone's box
 * while it is seen). Cosmetic: nothing reads it back. World Y grows downward: a rising particle ends at a smaller Y.
 */
public final class BossFx {
    /**
     * Measured peaks (BossFxTest, 40 seeds at 30/60/144 fps, both warning lengths): 27 soft and 288 hard, both from the head-stomp
     * blast (D204): its blobs, smoke and dust, and its sparks, chunks and ring (about 200 at the start, 36 more from the pops)
     * on top of the specks its tell still has alive; the blow's burst (about 120) and five roots hopping and shedding their
     * chips stay far under it. 33 % headroom. A full pool only drops the oldest.
     */
    public static final int SOFT_CAPACITY = 36, HARD_CAPACITY = 384;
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
    /** The blast's colours: white, the pale tint {@code e6ea7a} of the blow's hue and the blow's {@code b8bc00} (the boss's core and eyes, D157). */
    private static final float[][] FIRE = {{WHITE, WHITE, WHITE}, {.902f, .918f, .478f}, {BLOW_R, BLOW_G, BLOW_B}};
    private static final int FIRE_WHITE = 0, FIRE_PALE = 1, FIRE_GREEN = 2;
    /** The deep tint {@code 8a8e00} of the same hue: the last, dim glow of the fireball. */
    private static final float[] DEEP = {.541f, .557f, 0f};
    /** Smoke and dust: neutral warm greys, no hue of their own. */
    private static final float[][] SMOKE = {{.34f, .31f, .27f}, {.55f, .51f, .45f}};
    /** A colour roll: white up to this, then pale, then green. */
    private static final float ROLL_WHITE = .45f, ROLL_PALE = .75f;

    // The fireball: soft blobs of different size and life piled on the body centre, hot white first, then pale, then the deep green.
    private static final float STOMP_FLASH_SIZE = 140, STOMP_FLASH_LIFE = .16f, HALO_SIZE = 100, HALO_LIFE = .22f;
    private static final float HOT_SIZE = 54, HOT_LIFE = .11f, BALL_SIZE = 84, BALL_LIFE = .20f, SWELL_SIZE = 92, SWELL_LIFE = .22f,
        EMBER_GLOW_SIZE = 80, EMBER_GLOW_LIFE = .30f, BALL_JITTER = 5, SWELL_LIFT = 24;
    /** The smoke puffs and dust: size, life, the way they drift and the biggest a puff grows to over its visible life. */
    private static final int SMOKE_PUFFS = 8, DUST_PUFFS = 10;
    private static final float SMOKE_SIZE_MIN = 30, SMOKE_SIZE_MAX = 46, SMOKE_LIFE_MIN = .6f, SMOKE_LIFE_MAX = .95f, SMOKE_SPREAD = 14,
        SMOKE_RISE_MIN = 22, SMOKE_RISE_MAX = 58, SMOKE_DRIFT = 40, SMOKE_GROWN = 1.7f;
    private static final float DUST_SIZE_MIN = 14, DUST_SIZE_MAX = 22, DUST_LIFE_MIN = .35f, DUST_LIFE_MAX = .55f, DUST_REACH_MIN = 34,
        DUST_REACH_MAX = 74, DUST_RISE_MIN = 2, DUST_RISE_MAX = 12, DUST_START_JITTER = 10;

    // The shockwave: a thin ring of white streaks from near the body to the whole rim, braking as it goes.
    private static final int STOMP_RING_DOTS = 44;
    private static final float STOMP_RING_FROM = .3f, STOMP_RING_LIFE = .21f, STOMP_RING_LIFE_JITTER = .04f, STOMP_RING_SIZE = 2;

    // The sparks: random angles biased up and out, random reach, life and size; the low ones skim the floor.
    private static final int SPARKS = 110, LOW_SPARKS = 24, POP_SPARKS = 9;
    private static final float LEAN = .15f, SPARK_ELEV_MIN = .14f, SPARK_ELEV_SPAN = 1.43f;
    private static final float SPARK_REACH_MIN = 20, SPARK_REACH_MAX = 96, SPARK_LIFE_MIN = .2f, SPARK_LIFE_MAX = .5f,
        SPARK_SIZE_MIN = 1.5f, SPARK_SIZE_MAX = 3, SPARK_START_X = 8, SPARK_START_UP = 10, SPARK_START_DOWN = 6;
    private static final float LOW_ELEV_MAX = .14f, LOW_REACH_MIN = 40, LOW_REACH_MAX = 84, LOW_LIFE_MIN = .14f, LOW_LIFE_MAX = .3f,
        LOW_START_X = 12, LOW_START_MIN = 3, LOW_START_MAX = 9, LOW_SIZE_MIN = 1.5f, LOW_SIZE_MAX = 2.5f;

    // Chunks: bright embers and bark thrown up that fall back (a gravity arc), 3 to 5 px so they read on the dark forest.
    private static final int EMBERS = 14, BARK_CHUNKS = 16, POP_CHUNKS = 3;
    private static final float CHUNK_REACH_MIN = 8, CHUNK_REACH_MAX = 70, CHUNK_LIFE_MIN = .5f, CHUNK_LIFE_MAX = .8f,
        CHUNK_LIFT_MIN = 22, CHUNK_LIFT_MAX = 58, CHUNK_START_X = 6, CHUNK_START_UP = 14, EMBER_SIZE_MIN = 3, EMBER_SIZE_MAX = 5,
        BARK_SIZE_MIN = 3, BARK_SIZE_MAX = 4.5f, LANDING_SPREAD = 5;
    private static final int LIFT_TRIES = 6, ARC_SAMPLES = 24;
    private static final float LIFT_SHRINK = .7f;
    /** The same parabola as {@code KimeriaParticleSystem.spawnArc}: {@code PARABOLA * t * (1 - t)} is 1 at the middle. */
    private static final float PARABOLA = 4f;

    // The pops: secondary bursts 40 to 120 ms after the first, each a glow, a spray and a few chunks.
    private static final int POPS = 3;
    private static final float[] POP_AT = {.045f, .08f, .115f};
    private static final float POP_AT_JITTER = .012f, POP_ACROSS = 46, POP_UP = 36, POP_DOWN = 8, POP_GLOW_MIN = 44, POP_GLOW_MAX = 58,
        POP_GLOW_LIFE_MIN = .15f, POP_GLOW_LIFE_MAX = .2f, POP_REACH_MIN = 16, POP_REACH_MAX = 52, POP_LIFE_MIN = .2f, POP_LIFE_MAX = .4f;
    /** Directions are any way round, a little under the horizontal included (the floor cuts them short). */
    private static final float POP_ANGLE_MIN = -.26f, POP_ANGLE_SPAN = 3.67f;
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
    /** The zone of the head-stomp blast that went off last, kept for its pops and the helpers; {@code zoneFrom} and {@code zoneTo} are the clear ground inset. */
    private float zoneX, zoneY, zoneFloor, zoneFrom, zoneTo, outX, outY;
    private final float[] popDelay = new float[POPS], popX = new float[POPS], popY = new float[POPS];
    private int pending;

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
     * The head-stomp blast going off round the body centre (D204): a fireball of soft blobs (hot white, then pale, then deep green)
     * with a flash on the floor, smoke and dust, a thin shockwave ring to the whole rim, sparks of every speed and direction (a few
     * skimming the floor), bright embers and bark thrown up that fall back, and three pops after it. The first frame is the
     * biggest; nothing is a ring or a dome of even dots. Everything is born and ends inside the zone, over the floor line and
     * inside the clear stretch from {@code from} to {@code to} (a boss near a protected span, D59, blasts a narrower zone: the
     * blobs shrink with it); the soft blobs' drawn boxes lie inside the zone's box while they are seen.
     */
    public void stompBlast(float centreX, float centreY, float floorY, float from, float to) {
        zoneX = centreX; zoneY = centreY; zoneFloor = floorY; zoneFrom = from + SHAPE_INSET; zoneTo = to - SHAPE_INSET;
        RandomXS128 random = hard.random();
        float lean = range(random, -LEAN, LEAN);
        fireball(random);
        smoke(random);
        shockwave(random);
        for (int i = 0; i < SPARKS; i++) {
            float angle = random.nextFloat() < HALF + lean ? SPARK_ELEV_MIN + SPARK_ELEV_SPAN * random.nextFloat()
                : MathUtils.PI - SPARK_ELEV_MIN - SPARK_ELEV_SPAN * random.nextFloat();
            float luck = random.nextFloat();
            spark(zoneX + range(random, -SPARK_START_X, SPARK_START_X), zoneY + range(random, -SPARK_START_UP, SPARK_START_DOWN), angle,
                SPARK_REACH_MIN + (SPARK_REACH_MAX - SPARK_REACH_MIN) * luck * luck, range(random, SPARK_LIFE_MIN, SPARK_LIFE_MAX),
                range(random, SPARK_SIZE_MIN, SPARK_SIZE_MAX), roll(random));
        }
        for (int i = 0; i < LOW_SPARKS; i++) {
            float elev = random.nextFloat() * LOW_ELEV_MAX;
            spark(zoneX + range(random, -LOW_START_X, LOW_START_X), zoneFloor - range(random, LOW_START_MIN, LOW_START_MAX),
                random.nextFloat() < HALF + lean ? elev : MathUtils.PI - elev, range(random, LOW_REACH_MIN, LOW_REACH_MAX),
                range(random, LOW_LIFE_MIN, LOW_LIFE_MAX), range(random, LOW_SIZE_MIN, LOW_SIZE_MAX), roll(random));
        }
        for (int i = 0; i < EMBERS; i++) chunk(random, zoneX, zoneY, FIRE[roll(random)], range(random, EMBER_SIZE_MIN, EMBER_SIZE_MAX));
        for (int i = 0; i < BARK_CHUNKS; i++) {
            float[] c = BARK[emitted];
            emitted = (emitted + 1) % BARK.length;
            chunk(random, zoneX, zoneY, c, range(random, BARK_SIZE_MIN, BARK_SIZE_MAX));
        }
        pending = POPS;
        for (int i = 0; i < POPS; i++) {
            popDelay[i] = POP_AT[i] + range(random, -POP_AT_JITTER, POP_AT_JITTER);
            approach(zoneX, zoneY, zoneX + range(random, -POP_ACROSS, POP_ACROSS), zoneY + range(random, -POP_UP, POP_DOWN));
            popX[i] = outX; popY[i] = outY;
        }
    }

    /** The fireball: blobs on the body centre that swell and fade at their own pace, and the flash lying on the floor. */
    private void fireball(RandomXS128 random) {
        blob(KimeriaParticleSystem.KIND_GLOW, zoneX, zoneY, HOT_LIFE, HOT_SIZE, FIRE[FIRE_WHITE]);
        blob(KimeriaParticleSystem.KIND_GLOW, zoneX + range(random, -BALL_JITTER, BALL_JITTER), zoneY + range(random, -BALL_JITTER, BALL_JITTER),
            BALL_LIFE, BALL_SIZE, FIRE[FIRE_WHITE]);
        blob(KimeriaParticleSystem.KIND_GLOW, zoneX + range(random, -BALL_JITTER, BALL_JITTER), zoneY - SWELL_LIFT, SWELL_LIFE, SWELL_SIZE,
            FIRE[FIRE_PALE]);
        blob(KimeriaParticleSystem.KIND_GLOW, zoneX + range(random, -BALL_JITTER, BALL_JITTER), zoneY - range(random, 0, BALL_JITTER),
            EMBER_GLOW_LIFE, EMBER_GLOW_SIZE, DEEP);
        blob(KimeriaParticleSystem.KIND_DOME, zoneX, zoneFloor, STOMP_FLASH_LIFE, STOMP_FLASH_SIZE, FIRE[FIRE_WHITE]);
        blob(KimeriaParticleSystem.KIND_DOME, zoneX, zoneFloor, HALO_LIFE, HALO_SIZE, FIRE[FIRE_PALE]);
    }

    /** The smoke that rises over the flanks and the dust that rolls out along the floor. */
    private void smoke(RandomXS128 random) {
        for (int i = 0; i < SMOKE_PUFFS; i++) {
            float size = range(random, SMOKE_SIZE_MIN, SMOKE_SIZE_MAX), startX = zoneX + range(random, -SMOKE_SPREAD, SMOKE_SPREAD);
            float startY = zoneY + range(random, -SMOKE_SPREAD, SMOKE_SPREAD * HALF);
            puff(startX, startY, startX + range(random, -SMOKE_DRIFT, SMOKE_DRIFT), startY - range(random, SMOKE_RISE_MIN, SMOKE_RISE_MAX),
                range(random, SMOKE_LIFE_MIN, SMOKE_LIFE_MAX), size, SMOKE[i & 1]);
        }
        for (int i = 0; i < DUST_PUFFS; i++) {
            float side = random.nextFloat() < HALF ? 1 : -1, startX = zoneX + range(random, -DUST_START_JITTER, DUST_START_JITTER);
            puff(startX, zoneFloor, zoneX + side * range(random, DUST_REACH_MIN, DUST_REACH_MAX),
                zoneFloor - range(random, DUST_RISE_MIN, DUST_RISE_MAX), range(random, DUST_LIFE_MIN, DUST_LIFE_MAX),
                range(random, DUST_SIZE_MIN, DUST_SIZE_MAX), SMOKE[(i + 1) & 1]);
        }
    }

    /** One puff of smoke: its whole path and its size while it is seen (to {@value #SMOKE_GROWN} times) lie inside the zone's box. */
    private void puff(float startX, float startY, float endX, float endY, float life, float size, float[] colour) {
        float box = Math.min(size, (zoneTo - zoneFrom) / SMOKE_GROWN), half = box * SMOKE_GROWN * HALF;
        soft.spawn(KimeriaParticleSystem.KIND_SMOKE, fitX(startX, half), fitY(startY, half), fitX(endX, half), fitY(endY, half), life, box,
            colour[RED], colour[GREEN], colour[BLUE]);
    }

    /** One soft blob centred on ({@code x}, {@code y}) as far as its box fits: glows lie in the zone's box, domes stand on {@code y}. */
    private void blob(byte kind, float x, float y, float life, float size, float[] colour) {
        float box = Math.min(size, zoneTo - zoneFrom), half = box * HALF, atY = kind == KimeriaParticleSystem.KIND_DOME ? y : fitY(y, half);
        soft.spawn(kind, fitX(x, half), atY, fitX(x, half), atY, life, box, colour[RED], colour[GREEN], colour[BLUE]);
    }

    private float fitX(float x, float half) { return MathUtils.clamp(x, zoneFrom + half, zoneTo - half); }

    /** Keeps a box of half height {@code half} between the top of the zone and the floor line. */
    private float fitY(float y, float half) { return MathUtils.clamp(y, zoneY - STOMP_RY + SHAPE_INSET + half, zoneFloor - STOMP_FLOOR_GAP - half); }

    /** The shockwave: a thin ring of white streaks that start near the body and brake out to the whole rim, a little ragged. */
    private void shockwave(RandomXS128 random) {
        float low = lowestAngle(zoneY, zoneFloor), rx = STOMP_RX - SHAPE_INSET, ry = STOMP_RY - SHAPE_INSET;
        for (int i = 0; i < STOMP_RING_DOTS; i++) {
            float angle = -low + (MathUtils.PI + TWO * low) * (i + random.nextFloat()) / STOMP_RING_DOTS;
            float cos = MathUtils.cos(angle), sin = MathUtils.sin(angle);
            hard.spawn(KimeriaParticleSystem.KIND_SPARK, MathUtils.clamp(zoneX + cos * STOMP_RX * STOMP_RING_FROM, zoneFrom, zoneTo),
                zoneY - sin * STOMP_RY * STOMP_RING_FROM, MathUtils.clamp(zoneX + cos * rx, zoneFrom, zoneTo),
                Math.min(zoneFloor - STOMP_FLOOR_GAP, zoneY - sin * ry), STOMP_RING_LIFE + range(random, -STOMP_RING_LIFE_JITTER, STOMP_RING_LIFE_JITTER),
                STOMP_RING_SIZE, WHITE, WHITE, WHITE);
        }
    }

    /** A colour roll: 0 white, 1 pale or 2 green of {@link #FIRE}. */
    private static int roll(RandomXS128 random) {
        float luck = random.nextFloat();
        return luck < ROLL_WHITE ? FIRE_WHITE : luck < ROLL_PALE ? FIRE_PALE : FIRE_GREEN;
    }

    /** One spark: leaves ({@code x}, {@code y}) at {@code angle} (0 right, up is positive) and brakes at {@code reach} px, or at the zone's edge. */
    private void spark(float x, float y, float angle, float reach, float life, float size, int colour) {
        float[] c = FIRE[colour];
        float dx = MathUtils.cos(angle), dy = -MathUtils.sin(angle), run = Math.min(reach, reachAlong(x, y, dx, dy));
        hard.spawn(KimeriaParticleSystem.KIND_SPARK, x, y, x + dx * run, y + dy * run, life, size, c[RED], c[GREEN], c[BLUE]);
    }

    /**
     * One chunk thrown up from ({@code x}, {@code y}) that falls back to the ground (or the zone's edge) beside it: a gravity arc,
     * lifted as high as the zone lets it go.
     */
    private void chunk(RandomXS128 random, float x, float y, float[] colour, float size) {
        float side = random.nextFloat() < HALF ? 1 : -1;
        approach(x, y, x + range(random, -CHUNK_START_X, CHUNK_START_X), y - random.nextFloat() * CHUNK_START_UP);
        float startX = outX, startY = outY;
        float rim = STOMP_RX - SHAPE_INSET;
        float endX = MathUtils.clamp(startX + side * range(random, CHUNK_REACH_MIN, CHUNK_REACH_MAX), Math.max(zoneFrom, zoneX - rim), Math.min(zoneTo, zoneX + rim));
        float share = Math.abs(endX - zoneX) / rim;
        float ground = Math.min(zoneFloor - STOMP_FLOOR_GAP, zoneY + (STOMP_RY - SHAPE_INSET) * (float) Math.sqrt(1 - share * share));
        float endY = ground - random.nextFloat() * LANDING_SPREAD;
        float arc = range(random, CHUNK_LIFT_MIN, CHUNK_LIFT_MAX);
        for (int i = 0; i < LIFT_TRIES && !arcInside(startX, startY, endX, endY, arc); i++) arc *= LIFT_SHRINK;
        if (!arcInside(startX, startY, endX, endY, arc)) arc = 0;
        hard.spawnArc(KimeriaParticleSystem.KIND_FLAME, startX, startY, endX, endY, range(random, CHUNK_LIFE_MIN, CHUNK_LIFE_MAX), size,
            colour[RED], colour[GREEN], colour[BLUE], arc);
    }

    /** Whether the arc of a chunk from ({@code sx}, {@code sy}) to ({@code ex}, {@code ey}) lifted by {@code arc} stays inside the zone. */
    private boolean arcInside(float sx, float sy, float ex, float ey, float arc) {
        for (int i = 1; i < ARC_SAMPLES; i++) {
            float t = (float) i / ARC_SAMPLES, rest = 1 - t, x = sx * rest + ex * t, y = sy * rest + ey * t - arc * PARABOLA * t * rest;
            float across = (x - zoneX) / (STOMP_RX - SHAPE_INSET), up = (y - zoneY) / (STOMP_RY - SHAPE_INSET);
            if (across * across + up * up > 1 || y > zoneFloor - STOMP_FLOOR_GAP || x < zoneFrom || x > zoneTo) return false;
        }
        return true;
    }

    /**
     * How far (in lengths of ({@code dx}, {@code dy})) a particle can fly from ({@code x}, {@code y}) before it leaves the zone's
     * ellipse, the floor line or the clear ground; 0 when it starts outside.
     */
    private float reachAlong(float x, float y, float dx, float dy) {
        float rx = STOMP_RX - SHAPE_INSET, ry = STOMP_RY - SHAPE_INSET;
        float ax = (x - zoneX) / rx, ay = (y - zoneY) / ry, bx = dx / rx, by = dy / ry;
        float a = bx * bx + by * by, b = ax * bx + ay * by, c = ax * ax + ay * ay - 1;
        if (c > 0 || a == 0) return 0;
        float run = (-b + (float) Math.sqrt(Math.max(0, b * b - a * c))) / a;
        if (dy > 0) run = Math.min(run, (zoneFloor - STOMP_FLOOR_GAP - y) / dy);
        if (dx > 0) run = Math.min(run, (zoneTo - x) / dx);
        if (dx < 0) run = Math.min(run, (zoneFrom - x) / dx);
        return Math.max(0, run);
    }

    /** Sets {@code outX} and {@code outY} to the point on the way from ({@code x}, {@code y}) to ({@code toX}, {@code toY}) that is still in the zone. */
    private void approach(float x, float y, float toX, float toY) {
        float dx = toX - x, dy = toY - y, run = Math.min(1f, reachAlong(x, y, dx, dy));
        outX = x + dx * run;
        outY = y + dy * run;
    }

    /** The pops that are due go off: a glow, a spray and a few chunks from where the blast chose, each at its own moment. */
    private void firePops(float dt) {
        int left = 0;
        for (int i = 0; i < pending; i++) {
            popDelay[i] -= dt;
            if (popDelay[i] > 0) {
                popDelay[left] = popDelay[i]; popX[left] = popX[i]; popY[left] = popY[i];
                left++;
                continue;
            }
            RandomXS128 random = hard.random();
            blob(KimeriaParticleSystem.KIND_GLOW, popX[i], popY[i], range(random, POP_GLOW_LIFE_MIN, POP_GLOW_LIFE_MAX),
                range(random, POP_GLOW_MIN, POP_GLOW_MAX), FIRE[roll(random) & 1]);
            for (int k = 0; k < POP_SPARKS; k++)
                spark(popX[i], popY[i], POP_ANGLE_MIN + POP_ANGLE_SPAN * random.nextFloat(), range(random, POP_REACH_MIN, POP_REACH_MAX),
                    range(random, POP_LIFE_MIN, POP_LIFE_MAX), range(random, SPARK_SIZE_MIN, SPARK_SIZE_MAX), roll(random));
            for (int k = 0; k < POP_CHUNKS; k++) chunk(random, popX[i], popY[i], FIRE[roll(random)], range(random, EMBER_SIZE_MIN, EMBER_SIZE_MAX));
        }
        pending = left;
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
        if (pending > 0) firePops(dt);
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
        pending = 0;
        soft.clear();
        hard.clear();
    }
}
