package com.jlogicsoftware.kimeria.effects;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.utils.TimeUtils;

import java.util.function.BooleanSupplier;

/**
 * The environment effects of one {@code Level} (#239, #285 step 5): the screen shake, a dust puff under the hero on a
 * ground jump and a smaller one when it lands, the grit that falls from the ceiling when a lever moves a wall and the chips
 * and splinters of the traps. Dust and grit are two
 * {@link KimeriaParticleSystem}s with their own seeded random streams. Everything here is cosmetic: no collision,
 * timing or route reads it. Particles advance only in {@link #update}, so pause freezes them. World Y grows downward.
 */
public final class EnvironmentFx {
    public static final int DUST_CAPACITY = 32, GRIT_CAPACITY = 48;
    public static final int DUST_PER_PUFF = 6, GRIT_PER_BURST = 24;
    /** A landing kicks up fewer puffs than a jump: a smaller puff of the same dust. */
    public static final int DUST_PER_LANDING = 4;
    /** Seconds over which one grit burst is emitted. */
    public static final float GRIT_EMIT_SECONDS = .6f;
    private static final long GRIT_SEED_MIX = 0x9E3779B97F4A7C15L;

    /** Dust that rises off the floor and drifts away from the middle: its life, drift speed, rise, size and how far over the floor it is born. */
    private record Rise(float lifeMin, float lifeMax, float driftSpeed, float riseMin, float riseMax, float size, float lift) {}
    /** Chips thrown out and down to the floor from the given height, in colours picked at random. */
    private record Chips(float lifeMin, float lifeMax, float speed, float startRise, float sizeMin, float sizeMax, float[] colours) {}
    /** Specks that lie on the floor, this far wider than what fell. */
    private record Debris(float overhang, float sizeMin, float sizeMax, float lifeMin, float lifeMax, float[] colours) {}

    private static final float DUST_START_SPREAD_PX = 8, DUST_SIZE_PX = 3;
    private static final float[] DUST_COLORS = {.357f, .345f, .439f, .604f, .592f, .678f, .847f, .839f, .910f};
    private static final Rise PUFF = new Rise(.25f, .4f, 25, 10, 22, DUST_SIZE_PX, 0);

    /** A falling stone's landing: dust puffs along its width, flying chips and debris that lingers on the floor, then fades. */
    public static final int STONE_DUST = 10, STONE_CHIPS = 8, STONE_DEBRIS = 6;
    private static final float STONE_DUST_SIZE_PX = 4, STONE_DEBRIS_OVERHANG_PX = 6;
    private static final Rise STONE_RISE = new Rise(.35f, .6f, 40, 14, 30, STONE_DUST_SIZE_PX, STONE_DUST_SIZE_PX / 2f);
    /** Stone greys of the trap sprite: dark, mid, light. */
    private static final float[] CHIP_COLORS = {.357f, .345f, .439f, .478f, .467f, .553f, .604f, .592f, .678f};
    private static final Chips STONE_CHIP = new Chips(.25f, .45f, 90, 10, 1.5f, 2.5f, CHIP_COLORS);
    private static final Debris STONE_DEBRIS_LOOK = new Debris(STONE_DEBRIS_OVERHANG_PX, 1, 2, 2, 3, CHIP_COLORS);

    /**
     * A falling branch's landing (#443, D155), lighter than the stone's: dust puffs along its width, bark chips thrown out and
     * down, violet leaves that flutter to the floor and a few specks of debris that lie there, then fade.
     */
    public static final int BRANCH_DUST = 6, BRANCH_CHIPS = 6, BRANCH_LEAVES = 5, BRANCH_DEBRIS = 4;
    private static final Rise BRANCH_RISE = new Rise(.3f, .5f, 30, 10, 22, DUST_SIZE_PX, DUST_SIZE_PX / 2f);
    private static final float BRANCH_LEAF_LIFE_MIN = .5f, BRANCH_LEAF_LIFE_MAX = .9f, BRANCH_LEAF_RISE_MIN = 12, BRANCH_LEAF_RISE_MAX = 22;
    private static final float BRANCH_LEAF_SIZE_MIN = 3, BRANCH_LEAF_SIZE_MAX = 4, BRANCH_LEAF_DRIFT_PX = 8;
    private static final float BRANCH_LEAF_SWAY_MIN = 2, BRANCH_LEAF_SWAY_MAX = 4;
    /** A leaf ends with its centre this fraction of its long side above the floor, so no tilt of it reaches below. */
    private static final float BRANCH_LEAF_REST_FRACTION = .6f;
    /** The falling branch's lighter barks (branch.grid {@code w a8703a}, {@code 5 937049}): its dark bark vanishes on the forest's `2c3f66`. */
    private static final float[] BRANCH_BARK_COLORS = {.659f, .439f, .227f, .576f, .439f, .286f};
    private static final Chips BRANCH_CHIP = new Chips(.25f, .45f, 80, 9, 1, 2, BRANCH_BARK_COLORS);
    private static final Debris BRANCH_DEBRIS_LOOK = new Debris(4, 1, 2, 1.5f, 2.5f, BRANCH_BARK_COLORS);
    /** Its leaves (branch.grid {@code V a98ae0}, {@code v 3b2a5c}), taken in turn so most read on the dark backdrop. */
    private static final float[] BRANCH_LEAF_COLORS = {.663f, .541f, .878f, .231f, .165f, .361f};

    /** The deadfall's ropes hit the snag (#363, D75): bark chips knocked off it fall a short way and fade. */
    public static final int BARK_CHIPS = 6;
    private static final float BARK_SPREAD_PX = 5, BARK_FALL_MIN = 20, BARK_FALL_MAX = 40, BARK_DRIFT_PX = 10;
    private static final float BARK_LIFE_MIN = .35f, BARK_LIFE_MAX = .6f, BARK_SIZE_MIN = 1, BARK_SIZE_MAX = 2;
    /** Bark browns of the deadfall's bough: dark, mid, light (`4a2e1c`, `8a5a30`, `c08a4c`). */
    private static final float[] BARK_COLORS = {.290f, .180f, .110f, .541f, .353f, .188f, .753f, .541f, .298f};

    /** Down out of a shaken cattail (#781): two specks from each of its three heads, always the same ones; muted, one pixel each. */
    private static final float DOWN_SECONDS = 2.2f, DOWN_SECONDS_STEP = .15f, DOWN_DRIFT_PX = 16, DOWN_DRIFT_STEP_PX = 5, DOWN_FALL_PX = 14, DOWN_SIZE_PX = 1;
    private static final float DOWN_RED = .52f, DOWN_GREEN = .51f, DOWN_BLUE = .42f;
    /** Where each speck starts, pairs of x from the plant's middle and y under its top: the three heads of cattail.grid. */
    private static final float[] DOWN_FROM = {1, 5, 2, 10, 9, 13, 10, 17, -8, 16, -7, 20};
    private static final int DOWN_STRIDE = 2;

    /** Mire splashes off the hero's feet and bubbles over them (#782), in the three lighter greens of trap-bog-mire.png (`424520`, `676b31`, `9ea352`): its dark ones vanish on it. */
    private static final float[] MIRE_COLORS = {.259f, .271f, .125f, .404f, .420f, .192f, .620f, .639f, .322f};
    private static final Chips MIRE_DROP = new Chips(.22f, .4f, 50, 10, 1, 2, MIRE_COLORS);
    /** The colours of the black water's surface and foam (the sheets trap-bog-water and trap-bog-wake), the darkest first. */
    private static final float[] WATER_COLORS = {.165f, .361f, .325f, .408f, .620f, .573f, .847f, .945f, .918f};
    private static final Chips WATER_DROP = new Chips(.22f, .4f, 50, 10, 1, 2, WATER_COLORS);
    private static final float MIRE_DROP_SPREAD_PX = 6, MIRE_BUBBLE_SPREAD_PX = 9, MIRE_BUBBLE_RISE_PX = 4, MIRE_BUBBLE_SIZE_PX = 2;
    /** Black water's bubbles are domes that stand on it, big enough to warn from across the room (the author, 2027-01-01): a large and a small one,
     *  each the runs (dx, dy, width) of its rim and of its glint towards the moon, up and right. */
    private static final float[][] BUBBLE_RIM = {
        {3, 0, 5, 1, 1, 2, 8, 1, 2, 1, 2, 1, 9, 2, 1, 0, 3, 1, 10, 3, 1, 0, 4, 1, 10, 4, 1, 0, 5, 1, 10, 5, 1},
        {2, 0, 3, 1, 1, 1, 5, 1, 1, 0, 2, 1, 6, 2, 1, 0, 3, 1, 6, 3, 1}};
    private static final float[][] BUBBLE_GLINT = {{6, 2, 2, 7, 3, 1}, {4, 1, 1}};
    /** The middle and the palest of WATER_COLORS. */
    private static final float[] RIM_COLOR = {.408f, .620f, .573f}, GLINT_COLOR = {.847f, .945f, .918f};
    private static final int[] BUBBLE_WIDTH = {11, 7}, BUBBLE_HEIGHT = {6, 4};
    private static final float BUBBLE_LIFE_MIN = .4f, BUBBLE_LIFE_MAX = .7f;
    private static final float MIRE_BUBBLE_LIFE_MIN = .25f, MIRE_BUBBLE_LIFE_MAX = .5f;

    /** The thorn root breaks through its mound (#446): a few dark soil specks thrown up and out, then fading. */
    public static final int THORN_SPECKS = 3;
    private static final int THORN_SPECK_SIDES = 2;
    private static final float THORN_SPECK_SPREAD_PX = 4, THORN_SPECK_DRIFT_PX = 14, THORN_SPECK_START_RISE_PX = 8;
    private static final float THORN_SPECK_LIFE_MIN = .25f, THORN_SPECK_LIFE_MAX = .4f, THORN_SPECK_SIZE_MIN = 1.5f, THORN_SPECK_SIZE_MAX = 2, THORN_SPECK_DRIFT_MIN_FRACTION = .5f;
    /** The root's mound colours (`8a5a30` earth, `a89c78` pale tip): lighter than the first dark soil, which sat at zero lightness distance (OKLab L 0.003) from the forest's `2c3f66`; these are 0.14 and 0.32 above it. */
    private static final float[] SOIL_COLORS = {.541f, .353f, .188f, .659f, .612f, .471f};

    /** A falling platform, rotten log or rotten branch gives way (#444, D93): splinters fly from the break and fade. */
    public static final int SPLINTERS = 6;
    /** How far under the platform's resting bottom edge a splinter may drift (the closest shipped floor is 16 px under one). */
    public static final float SPLINTER_REACH_PX = 12;
    private static final int SPLINTER_SIDES = 2;
    private static final float SPLINTER_START_SPREAD_PX = 2, SPLINTER_LIFE_MIN = .35f, SPLINTER_LIFE_MAX = .6f;
    /** What flies from a break: how far from its middle it starts, how far it drifts out, its size and its colours. */
    private record Shards(float spread, float driftMin, float driftMax, float sizeMin, float sizeMax, float[] colours) {}
    /** The log's wood and its pale splinter (`8a5a30`, `c08a4c`, `efe6c4`). */
    private static final float[] LOG_SPLINTER_COLORS = {.541f, .353f, .188f, .753f, .541f, .298f, .937f, .902f, .769f};
    /** The rotten branch's dead grey wood, pale top and splinter (`7a6e6c`, `b8ad9c`, `efe6c4`). */
    private static final float[] BRANCH_SPLINTER_COLORS = {.478f, .431f, .424f, .722f, .678f, .612f, .937f, .902f, .769f};

    private static final Shards LOG_SPLINTER = new Shards(5, 8, 22, 1.5f, 2.5f, LOG_SPLINTER_COLORS), BRANCH_SPLINTER = new Shards(5, 8, 22, 1.5f, 2.5f, BRANCH_SPLINTER_COLORS);
    /** A piece of the Swamp's crust breaks (#1267): crumbs off its whole width, smaller than splinters, in the straw and the peat of bog-crust.grid (`c9b483`, `a08a5c`, `6e5a3a`): its darkest, `463824`, vanishes over the water. */
    public static final int CRUMBS = 6;
    private static final Shards CRUMB = new Shards(7, 2, 9, 1.5f, 2, new float[] {.788f, .706f, .514f, .627f, .541f, .361f, .431f, .353f, .227f});

    public static final float GRIT_EXTRA_SPREAD_PX = 24;
    private static final float GRIT_MAX_FALL_PX = 64;
    private static final float GRIT_SPEED_MIN = 70, GRIT_SPEED_MAX = 110;
    private static final float GRIT_LIFE_MIN = .5f, GRIT_LIFE_MAX = .9f;
    private static final float GRIT_SIZE_MIN = 1, GRIT_SIZE_MAX = 2;
    private static final float[] GRIT_COLORS = {.357f, .345f, .439f, .604f, .592f, .678f};
    private static final int COLOR_STRIDE = 3, GREEN = 1, BLUE = 2;

    private final ScreenShake shake;
    private final KimeriaParticleSystem dust, grit;
    private float gritX, gritHalfWidth, gritY, gritElapsed;
    private int gritEmitted = GRIT_PER_BURST, gritCount = GRIT_PER_BURST;

    /** @param shakeEnabled false while the player's Screen shake option is off */
    public EnvironmentFx(BooleanSupplier shakeEnabled) { this(shakeEnabled, TimeUtils.nanoTime()); }

    /** @param seed the dust stream's seed; the grit stream's is derived from it, so a seed reproduces a run */
    public EnvironmentFx(BooleanSupplier shakeEnabled, long seed) {
        shake = new ScreenShake(shakeEnabled);
        dust = new KimeriaParticleSystem(DUST_CAPACITY, seed);
        grit = new KimeriaParticleSystem(GRIT_CAPACITY, seed ^ GRIT_SEED_MIX);
    }

    public ScreenShake shake() { return shake; }
    public KimeriaParticleSystem dust() { return dust; }
    public KimeriaParticleSystem grit() { return grit; }

    private static float range(RandomXS128 random, float min, float max) { return min + random.nextFloat() * (max - min); }
    /** The index of a random colour's red. */
    private static int pick(RandomXS128 random, float[] colours) { return random.nextInt(colours.length / COLOR_STRIDE) * COLOR_STRIDE; }
    /** One speck of grit in the colour whose red is at {@code c}. */
    private void speck(float fromX, float fromY, float toX, float toY, float life, float size, float[] colours, int c) {
        grit.spawn(KimeriaParticleSystem.KIND_GRIT, fromX, fromY, toX, toY, life, size, colours[c], colours[c + GREEN], colours[c + BLUE]);
    }

    /** Six smoke puffs rising from the hero's feet ({@code feetY} is the floor line, larger Y is lower). */
    public void dustPuff(float feetX, float feetY) { rise(PUFF, DUST_PER_PUFF, feetX, DUST_START_SPREAD_PX, feetY); }

    /** {@value #DUST_PER_LANDING} puffs of the same dust where the hero lands (same floor-line rule as {@link #dustPuff}). */
    public void landingPuff(float feetX, float feetY) { rise(PUFF, DUST_PER_LANDING, feetX, DUST_START_SPREAD_PX, feetY); }

    /** {@code count} puffs of dust along {@code centreX} plus or minus {@code half}, rising off {@code floorY}. */
    private void rise(Rise r, int count, float centreX, float half, float floorY) {
        RandomXS128 random = dust.random();
        for (int n = 0; n < count; n++) {
            float startX = centreX + range(random, -half, half);
            float life = range(random, r.lifeMin, r.lifeMax);
            float away = startX < centreX ? -1 : 1;
            float endX = startX + away * r.driftSpeed * life;
            float endY = floorY - range(random, r.riseMin, r.riseMax) * life;
            int c = pick(random, DUST_COLORS);
            dust.spawn(KimeriaParticleSystem.KIND_SMOKE, startX, floorY - r.lift, endX, endY, life, r.size,
                DUST_COLORS[c], DUST_COLORS[c + GREEN], DUST_COLORS[c + BLUE]);
        }
    }

    /** {@code count} chips thrown out of the width {@code half} round {@code centreX} and down to land on {@code floorY}. */
    private void chips(Chips k, int count, float centreX, float half, float floorY) {
        RandomXS128 random = grit.random();
        for (int n = 0; n < count; n++) {
            float startX = centreX + range(random, -half, half);
            float away = startX < centreX ? -1 : 1;
            float life = range(random, k.lifeMin, k.lifeMax);
            float size = range(random, k.sizeMin, k.sizeMax);
            int c = pick(random, k.colours);
            speck(startX, floorY - k.startRise, startX + away * k.speed * life * random.nextFloat(), floorY - size / 2f,
                life, size, k.colours, c);
        }
    }

    /** {@code count} specks that lie on {@code floorY} under {@code centreX} plus or minus {@code half} and the look's overhang. */
    private void debris(Debris d, int count, float centreX, float half, float floorY) {
        RandomXS128 random = grit.random();
        for (int n = 0; n < count; n++) {
            float x = centreX + range(random, -half - d.overhang, half + d.overhang);
            float size = range(random, d.sizeMin, d.sizeMax);
            int c = pick(random, d.colours);
            speck(x, floorY - size / 2f, x, floorY - size / 2f, range(random, d.lifeMin, d.lifeMax), size, d.colours, c);
        }
    }

    /**
     * A falling stone lands: dust rises along its width, stone chips fly out and drop, and a few specks stay on the floor
     * and fade. {@code floorY} is the floor line (the stone's bottom edge; larger Y is lower), so nothing is drawn under it.
     */
    public void stoneImpact(float centerX, float floorY, float width) {
        float half = width / 2f;
        rise(STONE_RISE, STONE_DUST, centerX, half, floorY);
        chips(STONE_CHIP, STONE_CHIPS, centerX, half, floorY);
        debris(STONE_DEBRIS_LOOK, STONE_DEBRIS, centerX, half, floorY);
    }

    /**
     * A falling branch lands (D155). {@code floorY} is the floor line (the branch's bottom edge; larger Y is lower), so
     * nothing is drawn under it. It shakes nothing.
     */
    public void branchImpact(float centerX, float floorY, float width) {
        float half = width / 2f;
        rise(BRANCH_RISE, BRANCH_DUST, centerX, half, floorY);
        chips(BRANCH_CHIP, BRANCH_CHIPS, centerX, half, floorY);
        RandomXS128 random = grit.random();
        for (int n = 0; n < BRANCH_LEAVES; n++) {
            float startX = centerX + range(random, -half, half);
            float away = startX < centerX ? -1 : 1;
            float size = range(random, BRANCH_LEAF_SIZE_MIN, BRANCH_LEAF_SIZE_MAX);
            int c = n % (BRANCH_LEAF_COLORS.length / COLOR_STRIDE) * COLOR_STRIDE;
            grit.spawnLeaf(startX, floorY - range(random, BRANCH_LEAF_RISE_MIN, BRANCH_LEAF_RISE_MAX),
                startX + away * BRANCH_LEAF_DRIFT_PX * random.nextFloat(), floorY - size * BRANCH_LEAF_REST_FRACTION,
                range(random, BRANCH_LEAF_LIFE_MIN, BRANCH_LEAF_LIFE_MAX), size,
                range(random, BRANCH_LEAF_SWAY_MIN, BRANCH_LEAF_SWAY_MAX), random.nextFloat(),
                BRANCH_LEAF_COLORS[c], BRANCH_LEAF_COLORS[c + GREEN], BRANCH_LEAF_COLORS[c + BLUE]);
        }
        debris(BRANCH_DEBRIS_LOOK, BRANCH_DEBRIS, centerX, half, floorY);
    }

    /** {@value #BARK_CHIPS} bark chips from the snag at ({@code x}, {@code y}), falling (larger Y is lower) and drifting out. */
    public void barkChips(float x, float y) {
        RandomXS128 random = grit.random();
        for (int n = 0; n < BARK_CHIPS; n++) {
            float startX = x + range(random, -BARK_SPREAD_PX, BARK_SPREAD_PX);
            float away = startX < x ? -1 : 1;
            float life = range(random, BARK_LIFE_MIN, BARK_LIFE_MAX);
            int c = pick(random, BARK_COLORS);
            speck(startX, y, startX + away * BARK_DRIFT_PX * random.nextFloat(),
                y + range(random, BARK_FALL_MIN, BARK_FALL_MAX), life, range(random, BARK_SIZE_MIN, BARK_SIZE_MAX), BARK_COLORS, c);
        }
    }

    /** Down leaves the heads of a cattail whose middle is {@code x} and whose top is {@code topY}, the way it was brushed ({@code way}: +1 right, -1 left), and sinks. */
    public void cattailDown(float x, float topY, float way) {
        for (int i = 0; i < DOWN_FROM.length; i += DOWN_STRIDE) {
            float startX = x + DOWN_FROM[i], startY = topY + DOWN_FROM[i + 1], step = i / (float) DOWN_STRIDE;
            grit.spawn(KimeriaParticleSystem.KIND_GRIT, startX, startY, startX + way * (DOWN_DRIFT_PX + step * DOWN_DRIFT_STEP_PX), startY + DOWN_FALL_PX,
                DOWN_SECONDS - step * DOWN_SECONDS_STEP, DOWN_SIZE_PX, DOWN_RED, DOWN_GREEN, DOWN_BLUE);
        }
    }

    /** {@code count} drops of mire thrown off the hero's feet at {@code x}, back down on to its surface {@code surfaceY}. */
    public void mireDrops(float x, float surfaceY, int count) { chips(MIRE_DROP, count, x, MIRE_DROP_SPREAD_PX, surfaceY); }

    /** {@code count} drops of black water thrown up at {@code x} and back down on to its surface {@code surfaceY}. */
    public void waterDrops(float x, float surfaceY, int count) { chips(WATER_DROP, count, x, MIRE_DROP_SPREAD_PX, surfaceY); }

    /** One bubble of black water that stands on its surface {@code surfaceY} round {@code x}. */
    public void waterBubble(float x, float surfaceY) {
        RandomXS128 random = grit.random();
        int which = random.nextInt(BUBBLE_RIM.length);
        float life = range(random, BUBBLE_LIFE_MIN, BUBBLE_LIFE_MAX), left = MathUtils.round(x) - BUBBLE_WIDTH[which] / 2, top = MathUtils.floor(surfaceY) - BUBBLE_HEIGHT[which];
        patch(left, top, life, RIM_COLOR, BUBBLE_RIM[which]);
        patch(left, top, life, GLINT_COLOR, BUBBLE_GLINT[which]);
    }

    private void patch(float left, float top, float life, float[] colour, float[] runs) {
        grit.spawnGlint(left, top, life, 1, colour[0], colour[GREEN], colour[BLUE], runs);
    }

    /** {@code count} bubbles that come up through the mire round {@code x} and burst just over its surface {@code surfaceY} (a smaller Y is higher). */
    public void mireBubbles(float x, float surfaceY, int count) {
        RandomXS128 random = grit.random();
        for (int n = 0; n < count; n++) {
            float at = x + range(random, -MIRE_BUBBLE_SPREAD_PX, MIRE_BUBBLE_SPREAD_PX);
            int c = COLOR_STRIDE + random.nextInt(MIRE_COLORS.length / COLOR_STRIDE - 1) * COLOR_STRIDE; // never the darkest
            speck(at, surfaceY - MIRE_BUBBLE_SIZE_PX / 2f, at, surfaceY - MIRE_BUBBLE_RISE_PX,
                range(random, MIRE_BUBBLE_LIFE_MIN, MIRE_BUBBLE_LIFE_MAX), MIRE_BUBBLE_SIZE_PX, MIRE_COLORS, c);
        }
    }

    /** {@value #THORN_SPECKS} soil specks from the thorn root's mound at ({@code x}, {@code floorY}); the first goes left, the next right, and so on. */
    public void thornSpecks(float x, float floorY) {
        RandomXS128 random = grit.random();
        for (int n = 0; n < THORN_SPECKS; n++) {
            float startX = x + range(random, -THORN_SPECK_SPREAD_PX, THORN_SPECK_SPREAD_PX);
            float away = n % THORN_SPECK_SIDES == 0 ? -1 : 1;
            float life = range(random, THORN_SPECK_LIFE_MIN, THORN_SPECK_LIFE_MAX);
            float size = range(random, THORN_SPECK_SIZE_MIN, THORN_SPECK_SIZE_MAX);
            int c = pick(random, SOIL_COLORS);
            speck(startX, floorY - THORN_SPECK_START_RISE_PX,
                startX + away * THORN_SPECK_DRIFT_PX * (THORN_SPECK_DRIFT_MIN_FRACTION + random.nextFloat() * (1 - THORN_SPECK_DRIFT_MIN_FRACTION)), floorY - size / 2f, life, size, SOIL_COLORS, c);
        }
    }

    /**
     * {@value #SPLINTERS} splinters from the break at ({@code x}, {@code crackY}), flying out to alternate sides and falling
     * (larger Y is lower) to between the platform's resting bottom edge {@code bottomY} and {@value #SPLINTER_REACH_PX} px
     * under it; {@code deadWood} gives the rotten branch's greys instead of the log's browns.
     */
    public void splinters(float x, float crackY, float bottomY, boolean deadWood) {
        shards(deadWood ? BRANCH_SPLINTER : LOG_SPLINTER, SPLINTERS, x, crackY, bottomY);
    }

    /** {@value #CRUMBS} crumbs of a broken piece of crust, falling as {@link #splinters} do but close to it, into the water under it. */
    public void crumbs(float x, float crackY, float bottomY) { shards(CRUMB, CRUMBS, x, crackY, bottomY); }

    private void shards(Shards k, int count, float x, float crackY, float bottomY) {
        RandomXS128 random = grit.random();
        for (int n = 0; n < count; n++) {
            float startX = x + range(random, -k.spread, k.spread);
            float startY = crackY + range(random, -SPLINTER_START_SPREAD_PX, SPLINTER_START_SPREAD_PX);
            float away = n % SPLINTER_SIDES == 0 ? -1 : 1;
            float size = range(random, k.sizeMin, k.sizeMax);
            int c = pick(random, k.colours);
            speck(startX, startY,
                startX + away * range(random, k.driftMin, k.driftMax),
                bottomY + range(random, 0, SPLINTER_REACH_PX - size / 2f),
                range(random, SPLINTER_LIFE_MIN, SPLINTER_LIFE_MAX), size, k.colours, c);
        }
    }

    /**
     * Starts a grit burst: {@value #GRIT_PER_BURST} particles over {@value #GRIT_EMIT_SECONDS} s from the room's top edge
     * ({@code roomTop}), spread over the wall's width plus 24 px each side. A burst already running is replaced.
     */
    public void ceilingGrit(float wallCenterX, float wallWidth, float roomTop) {
        ceilingGrit(wallCenterX, wallWidth, roomTop, GRIT_PER_BURST);
    }

    /**
     * A grit burst of {@code count} particles (at most {@value #GRIT_CAPACITY}) over the same time: the boss's lift drops one
     * wide burst over its whole arena (#699, D174), since one burst runs at a time.
     */
    public void ceilingGrit(float wallCenterX, float wallWidth, float roomTop, int count) {
        gritCount = Math.min(count, GRIT_CAPACITY);
        gritX = wallCenterX;
        gritHalfWidth = wallWidth / 2f + GRIT_EXTRA_SPREAD_PX;
        gritY = roomTop;
        gritElapsed = 0;
        gritEmitted = 0;
        emitGrit();
    }

    /** Emits the grit that is due at {@code gritElapsed}: an even rate, the first particle at once. */
    private void emitGrit() {
        int due = Math.min(gritCount, (int) (gritElapsed / GRIT_EMIT_SECONDS * gritCount) + 1);
        RandomXS128 random = grit.random();
        while (gritEmitted < due) {
            gritEmitted++;
            float startX = gritX + range(random, -gritHalfWidth, gritHalfWidth);
            float life = range(random, GRIT_LIFE_MIN, GRIT_LIFE_MAX);
            float fall = Math.min(range(random, GRIT_SPEED_MIN, GRIT_SPEED_MAX) * life, GRIT_MAX_FALL_PX);
            int c = pick(random, GRIT_COLORS);
            speck(startX, gritY, startX, gritY + fall, life,
                range(random, GRIT_SIZE_MIN, GRIT_SIZE_MAX), GRIT_COLORS, c);
        }
    }

    public void update(float dt) {
        shake.update(dt);
        if (gritEmitted < gritCount) { gritElapsed += dt; emitGrit(); }
        dust.update(dt);
        grit.update(dt);
    }

    /** Draws the live particles; the shared regions are fetched only when something is alive. */
    public void render(Batch batch) {
        if (dust.count() > 0) dust.render(batch, SoftDot.region());
        if (grit.count() > 0) grit.render(batch, Shaders.whiteQuad());
    }

    /** Death, retry and room change. */
    public void clear() {
        shake.clear();
        dust.clear();
        grit.clear();
        gritEmitted = gritCount;
    }
}
