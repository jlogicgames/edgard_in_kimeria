package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.RandomXS128;

/**
 * Everything the web loading screen (#822, #824) draws, in one allocation-free {@link #draw}: the sky, a few slowly twinkling
 * stars, then the arms ({@link LoadingArms}) centred over them. It lives in {@code core} so the allocation budget can measure
 * the whole picture ({@code AllocationBudgetTest.loadingScene}); {@code web.KimeriaPreloader} only feeds it the progress and the
 * time and owns the batch, the textures and the asset queue.
 *
 * <p>The sky is one gradient quad, lighter toward the upper right where the moon is. The caller sets the game's own Y-down
 * projection ((0, 0) top left); {@code pixel} is a white texture of at least one texel whose colour the vertices tint.
 */
public final class LoadingScene {
    /** The picture takes at most this share of the screen height and of its width. */
    public static final float MAX_HEIGHT_SHARE = 0.72f, MAX_WIDTH_SHARE = 0.8f;
    /** How many stars the sky has. */
    public static final int STAR_COUNT = 34;

    /** The sky's four corners (RGB bytes): dark overhead on the left, the moon's cool light on the upper right, darkest low on the left. */
    private static final int[] SKY_TOP_LEFT = {10, 14, 34}, SKY_TOP_RIGHT = {26, 38, 82}, SKY_BOTTOM_RIGHT = {10, 13, 30}, SKY_BOTTOM_LEFT = {6, 7, 15};
    private static final int OPAQUE = 255;
    /** A SpriteBatch quad is four vertices of x, y, packed colour, u, v. */
    private static final int QUAD_FLOATS = 20, VERTEX_FLOATS = 5, COLOUR_AT = 2, VERTEX_COUNT = 4;
    /** The quad's corners, clockwise from the top left, and the channels of an RGB triple. */
    private static final int TOP_LEFT = 0, TOP_RIGHT = 1, BOTTOM_RIGHT = 2, BOTTOM_LEFT = 3, RED = 0, GREEN = 1, BLUE = 2;

    /** The seed that places the stars. */
    private static final long STAR_SEED = 824L;
    /** A star's size in 360-px-high screens, its strength and twinkle, its speed range and its tint. */
    private static final float STAR_REFERENCE_HEIGHT = 360f, STAR_ALPHA = 0.55f, STAR_TWINKLE = 0.45f;
    private static final float STAR_SPEED_MIN = 0.5f, STAR_SPEED_SPAN = 1.1f, STAR_TINT_RED = 0.8f, STAR_TINT_GREEN = 0.88f;
    private static final float TWINKLE_BASE = 1f - STAR_TWINKLE, HALF = 0.5f;

    private final Texture pixel;
    private final LoadingArms arms;
    private final float[] sky = new float[QUAD_FLOATS];
    private final float[] starX = new float[STAR_COUNT], starY = new float[STAR_COUNT];
    private final float[] starPhase = new float[STAR_COUNT], starSpeed = new float[STAR_COUNT];

    /** The scene over a white {@code pixel} texture and the arms; {@code pixel} is only handed to the batch, never read here. */
    public LoadingScene(Texture pixel, LoadingArms arms) {
        this.pixel = pixel;
        this.arms = arms;
        RandomXS128 random = new RandomXS128(STAR_SEED);
        for (int i = 0; i < STAR_COUNT; i++) {
            starX[i] = random.nextFloat();
            starY[i] = random.nextFloat();
            starPhase[i] = random.nextFloat() * MathUtils.PI2;
            starSpeed[i] = STAR_SPEED_MIN + random.nextFloat() * STAR_SPEED_SPAN;
        }
        int[][] corners = new int[VERTEX_COUNT][];
        corners[TOP_LEFT] = SKY_TOP_LEFT;
        corners[TOP_RIGHT] = SKY_TOP_RIGHT;
        corners[BOTTOM_RIGHT] = SKY_BOTTOM_RIGHT;
        corners[BOTTOM_LEFT] = SKY_BOTTOM_LEFT;
        for (int corner = 0; corner < corners.length; corner++) {
            sky[corner * VERTEX_FLOATS + COLOUR_AT] = Color.toFloatBits(corners[corner][RED], corners[corner][GREEN], corners[corner][BLUE], OPAQUE);
        }
    }

    /** The sky covers a {@code width} by {@code height} screen from now on. */
    public void resize(int width, int height) {
        setSkyCorner(TOP_LEFT, 0, 0);
        setSkyCorner(TOP_RIGHT, width, 0);
        setSkyCorner(BOTTOM_RIGHT, width, height);
        setSkyCorner(BOTTOM_LEFT, 0, height);
    }

    private void setSkyCorner(int corner, float x, float y) {
        sky[corner * VERTEX_FLOATS] = x;
        sky[corner * VERTEX_FLOATS + 1] = y;
    }

    /** The scale of an art pixel of the arms on a {@code width} by {@code height} screen: the largest within the shares above. */
    public static float armsScale(int width, int height) {
        return Math.min(height * MAX_HEIGHT_SHARE / LoadingArms.HEIGHT, width * MAX_WIDTH_SHARE / LoadingArms.WIDTH);
    }

    /**
     * One frame: the sky, the stars, then the arms centred at {@link #armsScale} at whole screen pixels, lit to
     * {@code progress} (0 to 1); {@code time} (seconds) moves the stars and the ember. The caller's projection is Y down and the
     * batch is begun by this method and ended again.
     */
    public void draw(Batch batch, int width, int height, float progress, float time) {
        float scale = armsScale(width, height);
        batch.begin();
        batch.setColor(Color.WHITE);
        batch.draw(pixel, sky, 0, QUAD_FLOATS);
        drawStars(batch, width, height, time);
        arms.draw(batch, Math.round((width - LoadingArms.WIDTH * scale) * HALF), Math.round((height - LoadingArms.HEIGHT * scale) * HALF),
            scale, progress, time);
        batch.end();
    }

    private void drawStars(Batch batch, int width, int height, float time) {
        float size = Math.max(1, Math.round(height / STAR_REFERENCE_HEIGHT));
        for (int i = 0; i < STAR_COUNT; i++) {
            float twinkle = TWINKLE_BASE + STAR_TWINKLE * MathUtils.sin(time * starSpeed[i] + starPhase[i]);
            batch.setColor(STAR_TINT_RED, STAR_TINT_GREEN, 1f, STAR_ALPHA * twinkle);
            batch.draw(pixel, Math.round(starX[i] * width), Math.round(starY[i] * height), size, size);
        }
    }
}
