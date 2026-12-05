package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;

/**
 * The arms of Kimeria on the web loading screen (#824): a detailed illustration in the finish of the dialogue portraits,
 * drawn dim with a put-out sun, and lit ray by ray as the files arrive. The art is {@code assets/images/ui/loading-arms.png},
 * rendered by {@code tools/loading_arms.py}: the dim arms on the left, and on the right the lit pieces that go over it (the
 * sun's warm glow on the field, the lit disc and the eight rays, each cut to its own box). Progress 0 to 1 lights the disc
 * first, then the rays one after another from the top clockwise, then the glow once the last ray is lit; an unlit part smoulders in a faint ember that
 * runs round the sun, so a stalled load still moves and the number of rays still to come shows.
 *
 * <p>The atlas is drawn with linear filtering (a smooth illustration, as the portraits). A piece is cut from the atlas along
 * its own tight box, soft rim included, and drawn over exactly that box; every piece keeps a transparent gutter of
 * {@link #GUTTER} texels in the atlas (pinned by {@code LoadingArmsTest}), so the filter reads only transparent texels beyond
 * the box and never a neighbour. The regions are flipped once for the
 * Y-down screen projection the loading screen sets: {@link #draw} takes the picture's top edge and covers it downward.
 * Drawing allocates nothing and leaves the caller's batch colour as it was.
 */
public final class LoadingArms {
    public static final String ART = "images/ui/loading-arms.png";
    /** The arms picture and the whole atlas, in art pixels. */
    public static final int WIDTH = 256, HEIGHT = 384, ATLAS_WIDTH = 480, ATLAS_HEIGHT = 384;
    /** The lit pieces, in drawing order: the glow, the disc, then the eight rays clockwise from the top. */
    public static final int GLOW = 0, DISC = 1, FIRST_RAY = 2, RAY_COUNT = 8, PIECE_COUNT = FIRST_RAY + RAY_COUNT;
    /** Columns of a {@link #PIECES} row: the box in the atlas, then where it lies in the arms picture. */
    static final int SRC_X = 0, SRC_Y = 1, SRC_W = 2, SRC_H = 3, DST_X = 4, DST_Y = 5;
    /** Printed by {@code tools/loading_arms.py}; {@code LoadingArmsTest} reads the PNG against it. */
    static final int[][] PIECES = {
        {258, 2, 190, 186, 33, 114},  // glow
        {258, 190, 78, 78, 89, 164},  // disc
        {338, 190, 20, 48, 118, 116},  // ray0
        {360, 190, 29, 29, 153, 149},  // ray1
        {391, 190, 48, 20, 167, 193},  // ray2
        {441, 190, 29, 29, 153, 228},  // ray3
        {258, 270, 20, 48, 118, 242},  // ray4
        {280, 270, 29, 29, 74, 228},  // ray5
        {311, 270, 48, 20, 41, 193},  // ray6
        {361, 270, 29, 29, 74, 149},  // ray7
    };

    /** The disc lights over the first part of the progress, the rays share the middle, and the glow comes in over the last part. */
    public static final float DISC_SHARE = 0.15f, GLOW_FROM = 0.85f;
    /** An unlit part smoulders up to this strength; the ember takes this long to go round the sun. */
    public static final float EMBER_ALPHA = 0.16f, EMBER_PERIOD = 2.8f;
    /** The transparent margin round every lit piece in the atlas, in texels ({@code PIECE_PAD} in {@code tools/loading_arms.py}). */
    static final int GUTTER = 2;
    /** A piece fainter than this is not drawn. */
    private static final float MIN_ALPHA = 0.004f;
    private static final float HALF = 0.5f, SMOOTH_A = 3f;

    /** Region 0 is the dim arms, region 1 + p is piece p. */
    private final TextureRegion[] regions = new TextureRegion[PIECE_COUNT + 1];

    /** The arms over regions already cut: region 0 the dim arms, then the pieces in the order above ({@link #of} builds them from the atlas). */
    public LoadingArms(TextureRegion[] given) {
        if (given.length != regions.length) throw new IllegalArgumentException("expected " + regions.length + " regions");
        System.arraycopy(given, 0, regions, 0, regions.length);
    }

    /** The arms over the atlas texture, which gets linear filtering. */
    public static LoadingArms of(Texture atlas) {
        atlas.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        TextureRegion[] built = new TextureRegion[PIECE_COUNT + 1];
        built[0] = cut(atlas, 0, 0, WIDTH, HEIGHT);
        for (int p = 0; p < PIECE_COUNT; p++) {
            int[] row = PIECES[p];
            built[p + 1] = cut(atlas, row[SRC_X], row[SRC_Y], row[SRC_W], row[SRC_H]);
        }
        return new LoadingArms(built);
    }

    private static TextureRegion cut(Texture atlas, int x, int y, int w, int h) {
        TextureRegion region = new TextureRegion(atlas, (float) x / ATLAS_WIDTH, (float) y / ATLAS_HEIGHT,
            (float) (x + w) / ATLAS_WIDTH, (float) (y + h) / ATLAS_HEIGHT);
        region.flip(false, true);
        return region;
    }

    /** How lit the disc is at {@code progress} (0 to 1): the first of the lights. */
    public static float discLight(float progress) {
        return smooth(progress / DISC_SHARE);
    }

    /** How lit ray {@code ray} (0 is the top one, then clockwise) is: each takes an eighth of the middle. */
    public static float rayLight(int ray, float progress) {
        return smooth((progress - DISC_SHARE) / (GLOW_FROM - DISC_SHARE) * RAY_COUNT - ray);
    }

    /** How strongly the sun's warm glow lies on the field: it comes once every ray is lit. */
    public static float glowLight(float progress) {
        return smooth((progress - GLOW_FROM) / (1f - GLOW_FROM));
    }

    /** The ember of part {@code index} (0 the disc, then the rays) at {@code time} seconds: a wave that runs round the sun. */
    static float ember(int index, float time) {
        return EMBER_ALPHA * (HALF - HALF * MathUtils.cos(MathUtils.PI2 * (time / EMBER_PERIOD - (float) index / (RAY_COUNT + 1))));
    }

    private static float smooth(float t) {
        float c = MathUtils.clamp(t, 0f, 1f);
        return c * c * (SMOOTH_A - 2f * c);
    }

    /**
     * Draws the arms with the sun lit to {@code progress}, the picture's top-left at ({@code left}, {@code top}) and
     * {@code scale} screen pixels to an art pixel; {@code time} (seconds) moves the ember of what is still dark.
     */
    public void draw(Batch batch, float left, float top, float scale, float progress, float time) {
        float saved = batch.getPackedColor();
        batch.setColor(Color.WHITE);
        batch.draw(regions[0], left, top, WIDTH * scale, HEIGHT * scale);
        piece(batch, GLOW, left, top, scale, glowLight(progress));
        for (int ray = 0; ray < RAY_COUNT; ray++) {
            float lit = rayLight(ray, progress);
            piece(batch, FIRST_RAY + ray, left, top, scale, lit + (1f - lit) * ember(ray + 1, time));
        }
        float lit = discLight(progress);
        piece(batch, DISC, left, top, scale, lit + (1f - lit) * ember(0, time));
        batch.setPackedColor(saved);
    }

    private void piece(Batch batch, int piece, float left, float top, float scale, float alpha) {
        if (alpha < MIN_ALPHA) return;
        int[] row = PIECES[piece];
        batch.setColor(1f, 1f, 1f, alpha);
        batch.draw(regions[piece + 1], left + row[DST_X] * scale, top + row[DST_Y] * scale, row[SRC_W] * scale, row[SRC_H] * scale);
    }
}
