package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.KimeriaParticleSystem;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.entity.objects.BogSurface;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;

import java.util.List;

/**
 * The light that runs through the grass from a pulled lever to what it moves (D332, card: {@code docs/ART_DIRECTION.md}, "The forest answers a lever"). The turf of
 * the room's own ground tiles is drawn again in aqua, a column at a time, so only what is there lights up; over a pit the light leaps as sparks. It is a picture
 * only: {@link LeverMagic} counts the time, and nothing in play reads this. Fixed pools, no allocation after the constructor.
 */
final class GrassWave {
    /** The width of a column and the rows of a ground tile that are turf: the same seven in every tile of the forest's sheet. */
    static final int COLUMN_PX = 4, TURF_PX = 7;
    /** The tips of the blades hang below the turf over the earth: the light falls off there row by row, so it leaves no edge on the bare earth. */
    private static final int BLADE_PX = 7;
    private static final float UNDER_TURF = .8f;
    /** More waves than two levers' double pulls leave alight; a new one takes the oldest one's place. */
    static final int WAVES = 6;
    /** Wider than any view, in columns: a wave is cut at the edge of the picture. */
    static final int MAX_COLUMNS = 320;
    /** How far past the picture's edge a wave runs, so its head is seen leaving. */
    private static final int COLUMNS_PAST_VIEW = 8;
    /** The light under water, row by row from the surface down. */
    private static final float WATER_ROW_PX = 2f;
    private static final float[] WATER_ALPHA = {.35f, .6f, .9f, .9f, .55f, .35f, .2f, .1f};
    /** The head swells over this many px; behind it the light goes out over {@code TAIL_SECONDS}. */
    static final float SWELL_PX = 24f, TAIL_SECONDS = .6f;
    /** The head is white hot: from full to none over this many px behind the swell. */
    private static final float CORE_PX = 72f;
    /** At the lever the light begins softly, not with an edge. */
    private static final float SOFT_START_PX = 20f;
    /** The light stands in the air over the turf, in rows of {@code GLOW_ROW_PX}, the strength of each from the grass up. */
    private static final float GLOW_ROW_PX = 2f, GLOW_CORE = .6f;
    private static final float[] GLOW_ALPHA = {.50f, .40f, .31f, .23f, .16f, .11f, .07f, .04f, .02f};
    /** A step between two columns, up or down, that the wave still follows; past it, and where there is no ground, it leaps. */
    static final float STEP_MAX_PX = 128f;
    private static final float LEAP_PX = 28f, ARC = 4f;
    /** The turf is first cut to aqua, then light is added: with one pass alone the yellow grass goes green or white. */
    private static final float CUT_RED = .35f, ADD_RED = .10f, ADD_GREEN = .38f, ADD_BLUE = .95f, CORE_RED = .95f, CORE_GREEN = .95f, CORE_BLUE = 1f;
    /** Light of the card's aqua {@code 7fe9dc}. */
    static final float RED = .498f, GREEN = .914f, BLUE = .863f;
    /** Sparks are light, added to the night: {@code 9ffff2}. */
    static final float SPARK_RED = .624f, SPARK_GREEN = 1f, SPARK_BLUE = .949f;

    /** Sparks: every column lets one rise, an edge has one every {@code EDGE_SPARK_PX}. */
    static final int SPARK_CAPACITY = 480;
    private static final float EDGE_SPARK_PX = 6f, SPARK_LIFE = .6f, SPARK_LIFE_SPREAD = .7f, SPARK_RISE = 14f, SPARK_RISE_SPREAD = 28f, SPARK_DRIFT = 5f,
        LEAP_SPREAD = 3f, SMALL = 3f, LARGE = 4f, RISE_FROM = 8f, HALF = .5f;
    private static final int BURST_SPARKS = 28;
    private static final float BURST_WIDTH = 28f, BURST_RISE = 36f;

    private static final class Wave {
        final float[] y = new float[MAX_COLUMNS];
        final boolean[] leap = new boolean[MAX_COLUMNS], wet = new boolean[MAX_COLUMNS];
        int first, step, columns, passed;
        float seconds, time;
        boolean live;

        float head() { return time / seconds * columns; }
        float pxPerSecond() { return columns * COLUMN_PX / seconds; }

        /** The light on column {@code i}: nothing before the head, full once it is {@link #SWELL_PX} past, out {@link #TAIL_SECONDS} later. */
        float light(int i) {
            float past = (head() - i) * COLUMN_PX;
            if (past <= 0) return 0;
            float after = Math.max(0, past - SWELL_PX) / pxPerSecond();
            return Math.min(1, past / SWELL_PX) * Math.min(1, (i + 1) * COLUMN_PX / SOFT_START_PX) * Math.max(0, 1 - after / TAIL_SECONDS);
        }

        /** How white column {@code i} is, 1 just behind the swell of the head. */
        float core(int i) {
            float past = (head() - i) * COLUMN_PX;
            return past <= 0 ? 0 : Math.min(1, past / SWELL_PX) * Math.max(0, 1 - Math.max(0, past - SWELL_PX) / CORE_PX);
        }

        boolean over() { return light(columns - 1) <= 0 && time >= seconds; }
    }

    private final RoomGround ground;
    /** The black water the light runs under. */
    private final List<BogSurface> waters;
    private final Wave[] waves = new Wave[WAVES];
    private final KimeriaParticleSystem sparks;
    private int next;

    GrassWave(RoomGround ground, List<BogSurface> waters, long seed) {
        this.ground = ground;
        this.waters = waters;
        sparks = new KimeriaParticleSystem(SPARK_CAPACITY, seed);
        for (int i = 0; i < WAVES; i++) waves[i] = new Wave();
    }

    void clear() {
        for (int i = 0; i < WAVES; i++) waves[i].live = false;
        sparks.clear();
    }

    KimeriaParticleSystem sparks() { return sparks; }

    boolean running() {
        for (int i = 0; i < WAVES; i++) if (waves[i].live) return true;
        return false;
    }

    /** The brightest column of any wave, 0 to 1; for tests, as {@link #strongestCore}. */
    float strongestLight() {
        float most = 0;
        for (int n = 0; n < WAVES; n++) if (waves[n].live) for (int i = 0; i < waves[n].columns; i++) most = Math.max(most, waves[n].light(i));
        return most;
    }

    /** The whitest column of any wave, 0 to 1. */
    float strongestCore() {
        float most = 0;
        for (int n = 0; n < WAVES; n++) if (waves[n].live) for (int i = 0; i < waves[n].columns; i++) most = Math.max(most, waves[n].core(i));
        return most;
    }

    /** A wave from the foot of a lever at ({@code fromX}, {@code footY}) that comes under {@code toX} after {@code seconds} and sets out {@code delay} seconds from now; what is past {@code view} is not drawn. */
    void start(float fromX, float footY, float toX, float toY, float seconds, float delay, Rectangle view) {
        Wave w = waves[next];
        next = (next + 1) % WAVES;
        w.first = MathUtils.floor(fromX / COLUMN_PX);
        w.step = toX < fromX ? -1 : 1;
        int last = MathUtils.floor(toX / COLUMN_PX);
        if (view != null && view.width > 0) {
            if (w.step > 0) last = Math.min(last, MathUtils.floor((view.x + view.width) / COLUMN_PX) + COLUMNS_PAST_VIEW);
            else last = Math.max(last, MathUtils.floor(view.x / COLUMN_PX) - COLUMNS_PAST_VIEW);
        }
        w.columns = MathUtils.clamp((last - w.first) * w.step + 1, 1, MAX_COLUMNS);
        w.seconds = seconds - delay;
        w.time = -delay;
        w.passed = 0;
        w.live = true;
        layPath(w, footY, toY);
    }

    /** The turf under each column, followed from the lever's foot; over a pit an arc from edge to edge, or up to the thing itself when no ground comes after it. */
    private void layPath(Wave w, float footY, float toY) {
        float y = footY;
        int gap = -1;
        for (int i = 0; i < w.columns; i++) {
            float turf = ground.turfNear(columnX(w, i) + COLUMN_PX * HALF, y, STEP_MAX_PX);
            float water = Float.isNaN(turf) ? waterAt(columnX(w, i) + COLUMN_PX * HALF, y) : Float.NaN;
            w.wet[i] = !Float.isNaN(water);
            if (w.wet[i]) {
                if (gap >= 0) leap(w, gap, i, y, water);
                w.leap[i] = true;
                w.y[i] = water;
                gap = -1;
                continue;
            }
            w.leap[i] = Float.isNaN(turf);
            if (w.leap[i]) { if (gap < 0) gap = i; continue; }
            if (gap >= 0) leap(w, gap, i, y, turf);
            gap = -1;
            w.y[i] = y = turf;
        }
        if (gap >= 0) leap(w, gap, w.columns, y, toY);
    }

    /** The surface of the water under the column at {@code x}, no more than a step from {@code y}; NaN without any. */
    private float waterAt(float x, float y) {
        for (int i = 0; i < waters.size(); i++) {
            BogSurface water = waters.get(i);
            if (x >= water.getX() && x < water.getX() + water.getWidth() && Math.abs(water.getY() - y) <= STEP_MAX_PX) return water.getY();
        }
        return Float.NaN;
    }

    /** The light under the water, drawn over the water's picture. */
    public void renderWater(Batch batch, Rectangle view) { columns(batch, null, view, true); }

    /** One column of it: a bright thread below the surface at {@code y} that fades into the deep. */
    private static void thread(Batch batch, float x, float y, float light, float core) {
        if (light <= 0) return;
        for (int row = 0; row < WATER_ALPHA.length; row++) {
            batch.setColor(MathUtils.lerp(RED, 1, core), MathUtils.lerp(GREEN, 1, core), MathUtils.lerp(BLUE, 1, core), WATER_ALPHA[row] * light);
            batch.draw(Shaders.whiteQuad(), x, y + 1 + row * WATER_ROW_PX, COLUMN_PX, WATER_ROW_PX);
        }
    }

    private static void leap(Wave w, int from, int to, float fromY, float toY) {
        float span = to - from + 1;
        for (int i = from; i < to; i++) {
            float t = (i - from + 1) / span;
            w.y[i] = MathUtils.lerp(fromY, toY, t) - ARC * t * (1 - t) * LEAP_PX;
        }
    }

    private static float columnX(Wave w, int i) { return (w.first + i * w.step) * COLUMN_PX; }

    void update(float dt) {
        for (int i = 0; i < WAVES; i++) if (waves[i].live) advance(waves[i], dt);
        sparks.update(dt);
    }

    private void advance(Wave w, float dt) {
        w.time += dt;
        for (; w.passed < w.columns && w.passed < w.head(); w.passed++) sparkle(w, w.passed);
        if (w.over()) w.live = false;
    }

    private void sparkle(Wave w, int i) {
        float x = columnX(w, i) + COLUMN_PX * HALF, y = w.y[i];
        RandomXS128 random = sparks.random();
        if (w.wet[i]) { rise(x, y); return; }
        if (w.leap[i]) {
            float up = y + (random.nextFloat() - HALF) * 2 * LEAP_SPREAD;
            spark(x, up, x + w.step * SPARK_DRIFT, up + LEAP_SPREAD, LARGE);
            return;
        }
        if (i > 0 && !w.leap[i - 1]) {
            float edge = columnX(w, i) + (w.step > 0 ? 0 : COLUMN_PX);
            for (float down = Math.min(y, w.y[i - 1]) + EDGE_SPARK_PX; down < Math.max(y, w.y[i - 1]); down += EDGE_SPARK_PX)
                spark(edge, down, edge + (random.nextFloat() - HALF) * SPARK_DRIFT, down - SPARK_DRIFT, SMALL);
        }
        rise(x, y);
    }

    private void rise(float x, float y) {
        RandomXS128 random = sparks.random();
        spark(x, y - random.nextFloat() * RISE_FROM, x + (random.nextFloat() - HALF) * SPARK_DRIFT, y - SPARK_RISE - random.nextFloat() * SPARK_RISE_SPREAD, random.nextBoolean() ? SMALL : LARGE);
    }

    /** The wave has come under a portal: a handful of sparks goes up into it. */
    void burst(float x, float y) {
        RandomXS128 random = sparks.random();
        for (int i = 0; i < BURST_SPARKS; i++) {
            float aside = (random.nextFloat() - HALF) * BURST_WIDTH;
            spark(x + aside, y, x + aside * HALF, y - BURST_RISE * (1 - random.nextFloat() * HALF), LARGE);
        }
    }

    private void spark(float x, float y, float toX, float toY, float size) {
        sparks.spawn(KimeriaParticleSystem.KIND_GLOW, x, y, toX, toY, SPARK_LIFE + sparks.random().nextFloat() * SPARK_LIFE_SPREAD, size, SPARK_RED, SPARK_GREEN, SPARK_BLUE);
    }

    public void renderSparks(Batch batch) { sparks.render(batch, Shaders.whiteQuad()); }

    /** One of the two passes over the turf ({@link #beginPass}): the columns of every wave inside {@code view}. The adding one lights the air too. */
    void renderPass(Batch batch, TiledMapData map, Rectangle view, boolean adding) { columns(batch, map, view, adding); }

    /** Every column of every wave inside {@code view}: on the turf of {@code map}, or without a map those under the water. */
    private void columns(Batch batch, TiledMapData map, Rectangle view, boolean adding) {
        for (int n = 0; n < WAVES; n++) {
            Wave w = waves[n];
            if (!w.live) continue;
            for (int i = 0; i < w.columns; i++) {
                float x = columnX(w, i);
                if (x + COLUMN_PX <= view.x || x >= view.x + view.width) continue;
                if (map == null) { if (w.wet[i]) thread(batch, x, w.y[i], w.light(i), w.core(i)); }
                else if (!w.leap[i]) turf(batch, map, x, w.y[i], w.light(i), w.core(i), adding);
            }
        }
    }

    static void beginPass(Batch batch, boolean adding) {
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, adding ? GL20.GL_ONE : GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    static void endPasses(Batch batch) {
        batch.setColor(1, 1, 1, 1);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    /** The turf of the ground tile whose top is {@code y}, one column of it, lit by {@code light} and whitened by {@code core}, with the glow over it; nothing where no tile is. */
    static void turf(Batch batch, TiledMapData map, float x, float y, float light, float core, boolean adding) {
        int col = MathUtils.floor(x / map.tileWidth), row = MathUtils.floor(y / map.tileHeight);
        if (light <= 0 || col < 0 || row < 0 || col >= map.widthTiles || row >= map.heightTiles) return;
        TextureRegion tile = map.tile(map.backgroundGrid[row][col]);
        if (tile == null) return;
        if (adding) glow(batch, x, y, light * MathUtils.lerp(GLOW_CORE, 1, core));
        tint(batch, light, core, adding);
        float left = x / map.tileWidth - col, right = left + (float) COLUMN_PX / map.tileWidth, top = row * map.tileHeight, turf = (float) TURF_PX / map.tileHeight;
        strip(batch, tile, x, top, COLUMN_PX, TURF_PX, left, right, 0, turf);
        for (int down = 0; down < BLADE_PX; down++) {
            tint(batch, light * UNDER_TURF * (BLADE_PX - down) / (BLADE_PX + 1), core, adding);
            strip(batch, tile, x, top + TURF_PX + down, COLUMN_PX, 1, left, right, turf + (float) down / map.tileHeight, turf + (float) (down + 1) / map.tileHeight);
        }
    }

    /** The light in the air over one column of turf, fading upward. */
    private static void glow(Batch batch, float x, float y, float light) {
        TextureRegion quad = Shaders.whiteQuad();
        for (int row = 0; row < GLOW_ALPHA.length; row++) {
            batch.setColor(RED, GREEN, BLUE, GLOW_ALPHA[row] * light);
            batch.draw(quad, x, y - (row + 1) * GLOW_ROW_PX, COLUMN_PX, GLOW_ROW_PX);
        }
    }

    private static void tint(Batch batch, float light, float core, boolean adding) {
        if (adding) batch.setColor(MathUtils.lerp(ADD_RED, CORE_RED, core), MathUtils.lerp(ADD_GREEN, CORE_GREEN, core), MathUtils.lerp(ADD_BLUE, CORE_BLUE, core), light);
        else batch.setColor(CUT_RED, 1, 1, light);
    }

    /**
     * The part of {@code picture} between {@code left} and {@code right}, {@code from} and {@code to} (0 its left edge and its top, 1 its right edge and its bottom),
     * drawn with its top at {@code y}. World Y grows downward, so a region's {@code v2} is its top.
     */
    static void strip(Batch batch, TextureRegion picture, float x, float y, float width, float height, float left, float right, float from, float to) {
        float u = picture.getU(), across = picture.getU2() - u, v = picture.getV2(), down = picture.getV() - v;
        batch.draw(picture.getTexture(), x, y, width, height, u + across * left, v + down * from, u + across * right, v + down * to);
    }
}
