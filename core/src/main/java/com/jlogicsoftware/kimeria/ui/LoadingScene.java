package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.RandomXS128;

/**
 * Everything the web loading screen draws, in one allocation-free {@link #draw}: the sky, a few slowly twinkling stars, then one
 * centred block over them: the pixel-art shield ({@link LoadingShield}), a gap and a pixel bar that is the progress (an ink outline lined
 * up with the shield's, a bevelled gold frame, a dark blue track and a banded gold fill growing in whole cells, all in the shield's
 * colours). It lives in {@code core} so the allocation budget can measure the whole picture ({@code AllocationBudgetTest.loadingScene});
 * {@code web.KimeriaPreloader} only feeds it the progress and the time and owns the batch, the textures and the asset queue. The shield is optional: with none (its art failed to load) the sky and the bar still show.
 *
 * <p>The sky is one gradient quad, lighter toward the upper right where the moon is. The caller sets the game's own Y-down
 * projection ((0, 0) top left, so the bar below the shield has the larger y); {@code pixel} is a white texture of at least one texel
 * whose colour the vertices and the batch tint. Everything of the block lies at whole screen pixels on a whole-number {@link #unit}.
 */
public final class LoadingScene {
    /** The block takes at most this share of the screen height and of its width (unit 5 at 1280x720 and at 390x844). */
    public static final float MAX_HEIGHT_SHARE = 0.81f, MAX_WIDTH_SHARE = 0.88f;
    /** How many stars the sky has. */
    public static final int STAR_COUNT = 34;
    /**
     * The block in units (one unit is one art pixel scaled up): the shield, the gap and the bar, top to bottom. The shield picture is
     * cropped to its outline, so the gap is the visible gap between its tip and the bar.
     */
    public static final int GAP = 5, BAR_HEIGHT = 11, BLOCK_WIDTH = LoadingShield.WIDTH, BLOCK_HEIGHT = LoadingShield.HEIGHT + GAP + BAR_HEIGHT;
    /** The bar's left edge in the block and its width: from the shield border's outer ink to the other, so the two outlines line up. */
    public static final int BAR_LEFT = LoadingShield.OUTLINE_LEFT, BAR_WIDTH = LoadingShield.OUTLINE_RIGHT - LoadingShield.OUTLINE_LEFT + 1;
    /**
     * The bar from the outside in, as the shield's border: one unit of ink, a gold frame two units thick, an inner ink line (so the gold
     * fill never touches the gold frame), then the track the fill steps through in whole cells, three bands high (highlight, mid, shade).
     */
    public static final int OUTLINE = 1, FRAME = 2, SEAM = 1, INSET = OUTLINE + FRAME + SEAM, TRACK_WIDTH = BAR_WIDTH - 2 * INSET, TRACK_HEIGHT = BAR_HEIGHT - 2 * INSET;
    /** The bar's colours (RGB), all from the shield's own palette: ink, the gold from lightest to darkest, and the track's blues. */
    public static final int INK = 0x0b0814, GOLD_LIGHT = 0xfff6c0, GOLD_LIT = 0xffe27a, GOLD = 0xffd23a, GOLD_SHADE = 0xc08a1a, GOLD_DEEP = 0x7a4a08;
    public static final int TRACK_GROOVE = 0x12142c, TRACK = 0x1f2f6e, TRACK_RIM = 0x2e4a9e;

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
    /** The bar's colours packed once for the batch. */
    private static final float INK_BITS = packed(INK), LIGHT_BITS = packed(GOLD_LIGHT), LIT_BITS = packed(GOLD_LIT), GOLD_BITS = packed(GOLD);
    private static final float SHADE_BITS = packed(GOLD_SHADE), DEEP_BITS = packed(GOLD_DEEP);
    private static final float GROOVE_BITS = packed(TRACK_GROOVE), TRACK_BITS = packed(TRACK), RIM_BITS = packed(TRACK_RIM);
    private static final int BYTE = 8, BYTE_MASK = 0xff;
    /** The bar's rows and columns (cells): the frame's outer and inner rings, the track's last row and column, its bands between them. */
    private static final int FRAME_INNER = OUTLINE + 1, FRAME_BOTTOM = BAR_HEIGHT - 1 - OUTLINE, FRAME_RIGHT = BAR_WIDTH - 1 - OUTLINE;
    private static final int FRAME_SPAN = BAR_WIDTH - 2 * OUTLINE, FRAME_INNER_SPAN = BAR_WIDTH - 2 * FRAME_INNER, FRAME_SIDE = BAR_HEIGHT - 2 * FRAME_INNER;
    private static final int SEAM_TOP = FRAME_INNER + 1, INNER_SIDE = BAR_HEIGHT - 2 * SEAM_TOP;
    private static final int TRACK_BOTTOM = INSET + TRACK_HEIGHT - 1, TRACK_RIGHT = INSET + TRACK_WIDTH - 1, TRACK_MIDDLE = TRACK_HEIGHT - 2;
    private static final float TWINKLE_BASE = 1f - STAR_TWINKLE, HALF = 0.5f;

    private final Texture pixel;
    private final LoadingShield shield;
    private final float[] sky = new float[QUAD_FLOATS];
    private final float[] starX = new float[STAR_COUNT], starY = new float[STAR_COUNT];
    private final float[] starPhase = new float[STAR_COUNT], starSpeed = new float[STAR_COUNT];

    /** The scene over a white {@code pixel} texture and the {@code shield} (null for none); {@code pixel} is only handed to the batch, never read here. */
    public LoadingScene(Texture pixel, LoadingShield shield) {
        this.pixel = pixel;
        this.shield = shield;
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

    /** The unit (screen pixels to an art pixel, a whole number of at least 1) of the block on a {@code width} by {@code height} screen: the largest within the shares above. */
    public static int unit(int width, int height) {
        return Math.max(1, (int) Math.floor(Math.min(height * MAX_HEIGHT_SHARE / BLOCK_HEIGHT, width * MAX_WIDTH_SHARE / BLOCK_WIDTH)));
    }

    /** The left edge of the block, in screen pixels, on a {@code width} wide screen at {@code unit}. */
    public static int blockLeft(int width, int unit) {
        return (width - BLOCK_WIDTH * unit) / 2;
    }

    /** The top edge of the block, in screen pixels, on a {@code height} high screen at {@code unit}. */
    public static int blockTop(int height, int unit) {
        return (height - BLOCK_HEIGHT * unit) / 2;
    }

    /** How many whole track cells of the bar are filled at {@code progress} (0 to 1). */
    public static int filledCells(float progress) {
        return Math.min(TRACK_WIDTH, Math.max(0, (int) (TRACK_WIDTH * progress)));
    }

    private static float packed(int rgb) {
        return Color.toFloatBits(rgb >>> 2 * BYTE & BYTE_MASK, rgb >>> BYTE & BYTE_MASK, rgb & BYTE_MASK, OPAQUE);
    }

    /**
     * One frame: the sky, the stars, then the block centred at {@link #unit} at whole screen pixels: the shield, the gap and the
     * bar filled to {@code progress} (0 to 1); {@code time} (seconds) moves only the stars. The caller's projection is Y down and
     * the batch is begun by this method and ended again.
     */
    public void draw(Batch batch, int width, int height, float progress, float time) {
        int unit = unit(width, height), left = blockLeft(width, unit), top = blockTop(height, unit);
        batch.begin();
        batch.setColor(Color.WHITE);
        batch.draw(pixel, sky, 0, QUAD_FLOATS);
        drawStars(batch, width, height, time);
        batch.setColor(Color.WHITE);
        if (shield != null) shield.draw(batch, left, top, unit);
        drawBar(batch, left + BAR_LEFT * unit, top + (LoadingShield.HEIGHT + GAP) * unit, unit, progress);
        batch.end();
    }

    /**
     * The bar, painted back to front in whole units (Y down, so row 0 is its top). Lit from the moon at the upper right as the
     * shield's border is: the frame's top rows and right columns are light, its left columns and bottom rows shade; an ink line parts
     * it from the track; the track has a dark groove along its top and left and a lighter rim along its bottom and right, as the
     * shield's inner line; the fill is three gold bands (highlight, mid, shade) whose last cell is lit on its right side.
     */
    private void drawBar(Batch batch, int x, int y, int unit, float progress) {
        cells(batch, x, y, unit, 0, 0, BAR_WIDTH, BAR_HEIGHT, INK_BITS);
        cells(batch, x, y, unit, OUTLINE, OUTLINE, FRAME_SPAN, 1, LIGHT_BITS);
        cells(batch, x, y, unit, OUTLINE, FRAME_BOTTOM, FRAME_SPAN, 1, DEEP_BITS);
        cells(batch, x, y, unit, OUTLINE, FRAME_INNER, 1, FRAME_SIDE, SHADE_BITS);
        cells(batch, x, y, unit, FRAME_RIGHT, FRAME_INNER, 1, FRAME_SIDE, LIT_BITS);
        cells(batch, x, y, unit, FRAME_INNER, FRAME_INNER, FRAME_INNER_SPAN, 1, LIT_BITS);
        cells(batch, x, y, unit, FRAME_INNER, FRAME_BOTTOM - 1, FRAME_INNER_SPAN, 1, SHADE_BITS);
        cells(batch, x, y, unit, FRAME_INNER, SEAM_TOP, 1, INNER_SIDE, SHADE_BITS);
        cells(batch, x, y, unit, FRAME_RIGHT - 1, SEAM_TOP, 1, INNER_SIDE, GOLD_BITS);
        cells(batch, x, y, unit, INSET, INSET, TRACK_WIDTH, TRACK_HEIGHT, TRACK_BITS);
        cells(batch, x, y, unit, INSET, INSET, TRACK_WIDTH, 1, GROOVE_BITS);
        cells(batch, x, y, unit, INSET, INSET + 1, 1, TRACK_HEIGHT - 1, GROOVE_BITS);
        cells(batch, x, y, unit, INSET + 1, TRACK_BOTTOM, TRACK_WIDTH - 1, 1, RIM_BITS);
        cells(batch, x, y, unit, TRACK_RIGHT, INSET + 1, 1, TRACK_MIDDLE, RIM_BITS);
        int filled = filledCells(progress);
        if (filled == 0) return;
        cells(batch, x, y, unit, INSET, INSET, filled, 1, LIT_BITS);
        cells(batch, x, y, unit, INSET, INSET + 1, filled, TRACK_MIDDLE, GOLD_BITS);
        cells(batch, x, y, unit, INSET, TRACK_BOTTOM, filled, 1, SHADE_BITS);
        int edge = INSET + filled - 1;
        cells(batch, x, y, unit, edge, INSET, 1, 1, LIGHT_BITS);
        cells(batch, x, y, unit, edge, INSET + 1, 1, TRACK_MIDDLE, LIT_BITS);
        cells(batch, x, y, unit, edge, TRACK_BOTTOM, 1, 1, GOLD_BITS);
    }

    /** A rectangle of whole bar cells: {@code w} by {@code h} cells from cell ({@code column}, {@code row}) of the bar at ({@code x}, {@code y}). */
    private void cells(Batch batch, int x, int y, int unit, int column, int row, int w, int h, float colour) {
        batch.setPackedColor(colour);
        batch.draw(pixel, x + column * unit, y + row * unit, w * unit, h * unit);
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
