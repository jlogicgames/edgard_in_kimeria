package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Matrix4;
import com.jlogicsoftware.kimeria.Assets;

/**
 * The open book the menus are written in (#903, D217): where things stand on its two leaves, the inks, and the leaf that turns
 * when a page opens another. The book itself is {@link IntroBook}'s authored art; rows and text are drawn by {@link Overlay}
 * ({@link Overlay#pageRows}). Card: {@code docs/ART_DIRECTION.md}, "The book tells the tale".
 */
public final class BookPage {
    /** The text columns of the two leaves and their width: nothing on a page touches its edge. */
    public static final float LEFT = 62f, RIGHT = 354f, WIDTH = 224f;
    /** The band of a page text and rows keep to. */
    public static final float TOP = 36f, BOTTOM = 304f;
    /** Middle of a key list too long to stand centred clear of the bookmark, whose tassel hangs under the cover up to this x (D335). */
    public static final float LONG_KEYS_X = 346f, TASSEL_RIGHT = 67f;
    /** The top of a page's heading, and of the title on the main menu's page. */
    public static final float HEADING_TOP = 42f, TITLE_TOP = 60f;
    /** The New Game question's top; the About page's two texts, the gap between its paragraphs and the top of its Back row. */
    public static final float CONFIRM_TEXT_TOP = 120f, ABOUT_TEXT_TOP = 84f, ABOUT_RIGHT_TOP = 44f, ABOUT_GAP = 10f, ABOUT_BACK_TOP = 262f;
    /**
     * A row's words start this far inside the column, after the arms of the chosen row, and are this wide: 16 px past the column,
     * still 16 px inside the leaf, so that "Bildschirmwackeln" and "Dla leworęcznych" stay whole in the large face.
     */
    public static final float ROW_INDENT = 32f, ROW_TEXT_W = 208f;
    /**
     * Row heights: a short list, a long one (Options) and the rows at the foot of a page of text; a row of more lines than one is
     * as tall as its words need ({@link #rowHeight}). Rows are in the 24 px face (the author, 2026-12-10: at 12 px they were hard
     * to read on a phone), a setting's value on its own line under its name.
     */
    public static final float ROW_H = 44f, ROW_TIGHT_H = 36f, ROW_FOOT_H = 40f;
    /** The capital height of a row's face, and the blank a row of several lines keeps round its words. */
    private static final float ROW_CAP = FontSizes.CAP_HEIGHT * FontSizes.LARGE / (float) FontSizes.TEXT, ROW_PADDING = 6f;
    /**
     * The pages whose settings do not fit one leaf (Video, Accessibility) are written across the spread: the first rows on the left
     * leaf under the heading, the others on the right one, both from this top.
     */
    public static final float SPREAD_ROWS_TOP = 92f;
    /**
     * The blank under a setting that has a row below it in its column (the author, 2026-12-10: a value must clearly belong to the
     * name over it). With it the next row stands 34 px or more under the value, and the value 10 px under its name.
     */
    public static final float SETTING_GAP = 18f;
    public static final int SPREAD_LEFT_ROWS = 2;
    /** A list of rows is centred in this band. */
    private static final float ROWS_TOP = 40f, ROWS_HEIGHT = 260f;
    /** The underline of the chosen row: an authored one-pixel ink line (art/ui/book/ink-line.grid) stretched along the row. */
    static final String INK_LINE = "images/ui/book-ink-line.png";
    static final float INK_LINE_WIDTH = 8f;
    /** The line's art is one pixel high; under a row it is drawn two, this far below the capitals of the row's last line. */
    public static final float UNDERLINE = 1f, ROW_UNDERLINE = 2f;
    private static final float UNDERLINE_GAP = 6f;
    /** The text's ink and the quieter ink of the other hand; each at least 4.5:1 on every pixel of a leaf ({@code BookContrastTest}). */
    public static final Color INK = new Color(0x2a1a10ff), QUIET = new Color(0x402e1cff);
    /** The little reader's words (#904): the red of a pencil pressed hard, at least 4.5:1 on the leaf ({@code BookContrastTest}). */
    public static final Color CHILD_INK = new Color(0x660c08ff);
    /** One leaf turns in this long when a page opens another; none with Instant text. */
    public static final float TURN_SECONDS = 0.4f;

    private final IntroBook book;
    private final PageTurn turn = new PageTurn(TURN_SECONDS);

    public BookPage(Assets assets) {
        book = new IntroBook(assets);
    }

    /** The left edge of the leaf that holds the column at {@code columnX}. */
    public static float leafLeft(float columnX) {
        return columnX < IntroBook.SPINE_X ? IntroBook.SPINE_X - IntroBook.LEAF_WIDTH : IntroBook.SPINE_X;
    }

    /** The top of the first of {@code count} rows {@code rowH} high, centred on the page. */
    public static float rowsTop(int count, float rowH) {
        return centredTop(count * rowH);
    }

    /** The top of rows that are {@code height} tall together, centred on the page. */
    public static float centredTop(float height) {
        return ROWS_TOP + (float) Math.floor((ROWS_HEIGHT - height) / 2f);
    }

    /** The height of a row of {@code lines} lines on a page whose rows are {@code rowH} apart. */
    public static float rowHeight(float rowH, int lines) {
        return Math.max(rowH, lines * FontSizes.LARGE_LINE + ROW_PADDING);
    }

    /** The top of a row's first capitals: its {@code lines} lines are centred in the row. */
    public static float rowTextTop(float rowY, float height, int lines) {
        return rowY + (float) Math.floor((height - (lines - 1) * FontSizes.LARGE_LINE - ROW_CAP) / 2f);
    }

    /** The pixel row of the chosen row's underline. */
    public static float underlineY(float rowY, float height, int lines) {
        return rowTextTop(rowY, height, lines) + (lines - 1) * FontSizes.LARGE_LINE + ROW_CAP + UNDERLINE_GAP;
    }

    /** The open book with both leaves blank, on black, over the whole screen. */
    public void draw(Batch batch) {
        book.draw(batch, 0f);
    }

    /** A page opened another: a leaf carries the old page away and brings the new one (D217). Input is not held back. */
    public void startTurn() {
        turn.start(false);
    }

    /** A page was returned to (Back, Cancel, Esc): the same leaf, flown the other way. */
    public void startTurnBack() {
        turn.start(true);
    }

    public void stopTurn() {
        turn.stop();
    }

    public void update(float dt) {
        turn.update(dt);
    }

    /** The book's art, for {@link Overlay#turnPages}. */
    public IntroBook book() { return book; }

    public boolean turning() {
        return turn.running();
    }

    public boolean turningBack() {
        return turn.back();
    }

    /** Where the turning leaf is: 0 flat on the right page, 1 flat on the left one. A turn back runs from 1 to 0. */
    public float flight() {
        return turn.flight();
    }

    /** The turning leaf, blank, drawn over the text of the pages under it; nothing while the book lies still. */
    public void drawTurn(Batch batch) {
        if (turn.running()) book.drawLeafInFlight(batch, flight());
    }

    /** Squeezes {@code projection} across towards the spine by {@code across}: what is drawn lies on the leaf in flight. */
    public static void squeeze(Matrix4 projection, float across) {
        projection.translate(IntroBook.SPINE_X, 0f, 0f).scale(across, 1f, 1f).translate(-IntroBook.SPINE_X, 0f, 0f);
    }
}
