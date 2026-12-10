package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.BitmapFontCache;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Align;

/**
 * Everything the web loading screen draws, in one allocation-free {@link #draw} (#921, D217): the closed book ({@link BookCover}) on
 * black, its title when the font and the language have arrived, and under the book, where "Play" will stand, a pixel bar that is
 * the progress (an ink outline lined up with the outline of the arms on the cover, a bevelled gold frame, a dark blue track and a
 * banded gold fill growing in whole cells, all in the arms' colours). It lives in {@code core} so the allocation budget can measure
 * the whole picture ({@code AllocationBudgetTest.loadingScene}); {@code web.KimeriaPreloader} only feeds it the progress and owns
 * the batch, the textures and the asset queue. The cover is optional: with none (its art failed to load) the bar still shows.
 *
 * <p>Everything is laid out on the game's own 640x360 screen: the caller sets the projection of the game's picture ((0, 0) top left,
 * Y down) over the same viewport as the game, so the cover is where the start screen draws it. {@code pixel} is a white texture of
 * at least one texel whose colour the batch tints.
 */
public final class LoadingScene {
    /** The screen the scene is laid out on. */
    public static final int SCREEN_WIDTH = 640, SCREEN_HEIGHT = 360;
    /** Screen units to one bar cell: the size of one pixel of the arms on the cover. */
    public static final int UNIT = 2;
    /** The bar in cells, and its place: centred under the cover, as wide as the arms, on the middle of the line of "Play". */
    public static final int BAR_WIDTH = 58, BAR_HEIGHT = 11, BAR_X = (SCREEN_WIDTH - BAR_WIDTH * UNIT) / 2, BAR_Y = 332;
    /**
     * The bar from the outside in, as the shield's border: one unit of ink, a gold frame two units thick, an inner ink line (so the gold
     * fill never touches the gold frame), then the track the fill steps through in whole cells, three bands high (highlight, mid, shade).
     */
    public static final int OUTLINE = 1, FRAME = 2, SEAM = 1, INSET = OUTLINE + FRAME + SEAM, TRACK_WIDTH = BAR_WIDTH - 2 * INSET, TRACK_HEIGHT = BAR_HEIGHT - 2 * INSET;
    /** The bar's colours (RGB), all from the shield's own palette: ink, the gold from lightest to darkest, and the track's blues. */
    public static final int INK = 0x0b0814, GOLD_LIGHT = 0xfff6c0, GOLD_LIT = 0xffe27a, GOLD = 0xffd23a, GOLD_SHADE = 0xc08a1a, GOLD_DEEP = 0x7a4a08;
    public static final int TRACK_GROOVE = 0x12142c, TRACK = 0x1f2f6e, TRACK_RIM = 0x2e4a9e;

    private static final int OPAQUE = 255;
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

    private final Texture pixel;
    private final BookCover cover;
    /** The Y-up twin of the picture's projection, for the title (a font is not flipped), and the caller's own while it is set. */
    private final Matrix4 textProjection, savedProjection = new Matrix4();
    private BitmapFontCache title;

    /** The scene over a white {@code pixel} texture and the {@code cover} (null for none); {@code pixel} is only handed to the batch, never read here. */
    public LoadingScene(Texture pixel, BookCover cover) {
        this.pixel = pixel;
        this.cover = cover;
        OrthographicCamera camera = new OrthographicCamera();
        camera.setToOrtho(false, SCREEN_WIDTH, SCREEN_HEIGHT);
        textProjection = camera.combined.cpy();
    }

    /** {@code text} laid out in gilt where the start screen draws the cover's title: centred, {@link BookCover#TITLE_TOP} from the top. */
    public static BitmapFontCache titleBlock(BitmapFont font, String text) {
        GlyphLayout layout = new GlyphLayout(font, text, BookCover.GILT, BookCover.TITLE_WIDTH, Align.center, true);
        BitmapFontCache block = new BitmapFontCache(font, font.usesIntegerPositions());
        block.setText(layout, (SCREEN_WIDTH - BookCover.TITLE_WIDTH) / 2f, SCREEN_HEIGHT - BookCover.TITLE_TOP);
        return block;
    }

    /** From now on the cover carries {@code block} ({@link #titleBlock}); without it, and without a cover, no title is drawn. */
    public void setTitle(BitmapFontCache block) {
        title = block;
    }

    /** How many whole track cells of the bar are filled at {@code progress} (0 to 1). */
    public static int filledCells(float progress) {
        return Math.min(TRACK_WIDTH, Math.max(0, (int) (TRACK_WIDTH * progress)));
    }

    private static float packed(int rgb) {
        return Color.toFloatBits(rgb >>> 2 * BYTE & BYTE_MASK, rgb >>> BYTE & BYTE_MASK, rgb & BYTE_MASK, OPAQUE);
    }

    /**
     * One frame: the cover, its title and the bar filled to {@code progress} (0 to 1). The caller has set the picture's Y-down
     * projection and cleared the screen; the batch is begun by this method and ended again.
     */
    public void draw(Batch batch, float progress) {
        batch.begin();
        batch.setColor(Color.WHITE);
        if (cover != null) {
            cover.draw(batch);
            if (title != null) {
                savedProjection.set(batch.getProjectionMatrix());
                batch.setProjectionMatrix(textProjection);
                title.draw(batch);
                batch.setProjectionMatrix(savedProjection);
            }
        }
        drawBar(batch, BAR_X, BAR_Y, UNIT, progress);
        batch.setColor(Color.WHITE);
        batch.end();
    }

    /**
     * The bar, painted back to front in whole units (Y down, so row 0 is its top). Lit from the moon at the upper right as the
     * arms' border is: the frame's top rows and right columns are light, its left columns and bottom rows shade; an ink line parts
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
}
