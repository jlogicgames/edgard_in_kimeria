package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.jlogicsoftware.kimeria.Assets;

/**
 * The open book the menus are written in (#903, D214): where things stand on its two leaves, the inks, and the leaf that turns
 * when a page opens another. The book itself is {@link IntroBook}'s authored art; rows and text are drawn by {@link Overlay}
 * ({@link Overlay#pageRows}). Card: {@code docs/ART_DIRECTION.md}, "The book tells the tale".
 */
public final class BookPage {
    /** The text columns of the two leaves and their width: nothing on a page touches its edge. */
    public static final float LEFT = 62f, RIGHT = 354f, WIDTH = 224f;
    /** The band of a page text and rows keep to. */
    public static final float TOP = 36f, BOTTOM = 304f;
    /** The top of a page's heading, and of the title on the main menu's page. */
    public static final float HEADING_TOP = 42f, TITLE_TOP = 60f;
    /** The New Game question's top; the About page's two texts, the gap between its paragraphs and the top of its Back row. */
    public static final float CONFIRM_TEXT_TOP = 120f, ABOUT_TEXT_TOP = 84f, ABOUT_RIGHT_TOP = 44f, ABOUT_GAP = 10f, ABOUT_BACK_TOP = 262f;
    /** A row's words start this far inside the column, after the arms of the chosen row, and are this wide. */
    public static final float ROW_INDENT = 32f, ROW_TEXT_W = WIDTH - ROW_INDENT;
    /** The least blank between a setting's name and its value. */
    public static final float VALUE_GAP = 14f;
    /** Row heights: a short list, a long one (Options) and the rows at the foot of a page of text. */
    public static final float ROW_H = 44f, ROW_TIGHT_H = 36f, ROW_FOOT_H = 40f;
    /** A list of rows is centred in this band. */
    private static final float ROWS_TOP = 40f, ROWS_HEIGHT = 260f;
    /** The underline of the chosen row: an authored one-pixel ink line (art/ui/book/ink-line.grid) stretched along the row. */
    static final String INK_LINE = "images/ui/book-ink-line.png";
    static final float INK_LINE_WIDTH = 8f;
    /** It is one pixel high, this far below the row's middle, lower when the row's name takes two lines. */
    public static final float UNDERLINE = 1f;
    private static final float UNDERLINE_DROP = 9f, UNDERLINE_DROP_WRAPPED = 16f;
    /** The text's ink and the quieter ink of the other hand; each at least 4.5:1 on every pixel of a leaf ({@code BookContrastTest}). */
    public static final Color INK = new Color(0x2a1a10ff), QUIET = new Color(0x402e1cff);
    /** One leaf turns in this long when a page opens another; none with Instant text. */
    public static final float TURN_SECONDS = 0.4f;

    private final IntroBook book;
    /** Seconds of the running turn left; 0 while the book lies still. */
    private float turning;

    public BookPage(Assets assets) {
        book = new IntroBook(assets);
    }

    /** The left edge of the leaf that holds the column at {@code columnX}. */
    public static float leafLeft(float columnX) {
        return columnX < IntroBook.SPINE_X ? IntroBook.SPINE_X - IntroBook.LEAF_WIDTH : IntroBook.SPINE_X;
    }

    /** The top of the first of {@code count} rows {@code rowH} high, centred on the page. */
    public static float rowsTop(int count, float rowH) {
        return ROWS_TOP + (float) Math.floor((ROWS_HEIGHT - count * rowH) / 2f);
    }

    /** The top of a row's capitals: its words are centred in the row. */
    public static float rowTextTop(float rowY, float rowH) {
        return rowY + (float) Math.floor((rowH - FontSizes.CAP_HEIGHT) / 2f);
    }

    /** The pixel row of the chosen row's underline. */
    public static float underlineY(float rowY, float rowH, int lines) {
        return rowY + (float) Math.floor(rowH / 2f) + (lines > 1 ? UNDERLINE_DROP_WRAPPED : UNDERLINE_DROP);
    }

    /** The open book with both leaves blank, on black, over the whole screen. */
    public void draw(Batch batch) {
        book.draw(batch, 0f);
    }

    /** A page opened another: a leaf starts over the new pages. Input is not held back. */
    public void startTurn() {
        turning = TURN_SECONDS;
    }

    public void stopTurn() {
        turning = 0f;
    }

    public void update(float dt) {
        if (turning > 0f) turning = Math.max(0f, turning - dt);
    }

    public boolean turning() {
        return turning > 0f;
    }

    /** The turning leaf, drawn after the page's text so that it passes over it; nothing while the book lies still. */
    public void drawTurn(Batch batch) {
        if (turning > 0f) book.drawLeafInFlight(batch, 1f - turning / TURN_SECONDS);
    }
}
