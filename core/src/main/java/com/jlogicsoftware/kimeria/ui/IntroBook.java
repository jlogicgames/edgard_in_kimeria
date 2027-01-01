package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.Assets;

/**
 * The open book the intro is read on (#536, D133): one authored image of the book on black (art/ui/intro-book, exported by
 * {@code tools/intro_book_sprites.py}) and the two leaves, the right one lifting over the spine and landing on the left as the
 * page turns. Everything is cut once at load, so a frame only draws cached regions (Y-down projection, nearest filter).
 */
public final class IntroBook {
    public static final String BOOK_ART = "images/ui/intro-book.png", LEAVES_ART = "images/ui/intro-leaves.png",
        TORN_ART = "images/ui/intro-torn-leaves.png", TORN_LAST_ART = "images/ui/intro-torn-last-leaf.png";
    public static final int SCREEN_WIDTH = 640, SCREEN_HEIGHT = 360;
    /** A leaf: its top-left corner (the left leaf's x, the spine at {@link #SPINE_X}) and its size. */
    /** The cover's bottom edge: the arrows sit below it, on the black. */
    public static final int COVER_BOTTOM = 326;
    public static final int LEAF_WIDTH = 290, LEAF_HEIGHT = 298, LEAF_TOP = 20, SPINE_X = 320;
    /** The text columns: left edge on each leaf and the wrap width (the 30 px story font, {@link FontSizes#STORY}). */
    public static final float COLUMN_LEFT = 56f, COLUMN_RIGHT = 348f, COLUMN_WIDTH = 236f;
    /**
     * The page number of every leaf (#920, D215), in the bottom outer corner: the top of its digits (screen Y down), its outer edge on a
     * left and on a right leaf, and the blank on each side of the slash.
     */
    public static final float NUMBER_TOP = 297f, NUMBER_LEFT = 40f, NUMBER_RIGHT = 600f, NUMBER_SLASH_GAP = 3f;
    /** On a torn leaf the number and the key's name stand on the darker next leaf (#1225, D327), in a darker ink than the story's. */
    public static final Color TORN_NUMBER_INK = new Color(0x1a0e07ff);
    /** Words on the dark board of the binding, the inside of the back cover and what shows under the torn last leaf (#1288): the leaf's own shade of parchment. */
    public static final Color BOARD_INK = new Color(0xa69168ff);
    /** Blank between paragraphs: one line of the story font. */
    public static final float PARAGRAPH_GAP = FontSizes.STORY;
    /**
     * The silver cord of the bookmark (art/ui/intro-book/ribbon.grid at (60, 312): its three cord columns) lies over the bottom of the
     * left leaf, inside the leaf rectangle; a torn left leaf covers it, so {@link #drawTorn} puts these pixels back from the book image.
     */
    public static final int BOOKMARK_X = 62, BOOKMARK_Y = 312, BOOKMARK_WIDTH = 3, BOOKMARK_HEIGHT = LEAF_TOP + LEAF_HEIGHT - BOOKMARK_Y;
    /** The turning leaf darkens to this much of full brightness at the middle of its flight. */
    private static final float FLIGHT_SHADE = 0.8f;
    /** The leaf is edge-on halfway through its flight: it narrows over the first half and widens over the second. */
    private static final float EDGE_ON = 0.5f;

    private final TextureRegion book, leftLeaf, rightLeaf, tornLeft, tornRight, tornLast, bookmark;

    public IntroBook(Assets assets) {
        book = assets.region(BOOK_ART, 0, 0, SCREEN_WIDTH, SCREEN_HEIGHT);
        leftLeaf = assets.region(LEAVES_ART, 0, 0, LEAF_WIDTH, LEAF_HEIGHT);
        rightLeaf = assets.region(LEAVES_ART, LEAF_WIDTH, 0, LEAF_WIDTH, LEAF_HEIGHT);
        tornLeft = assets.region(TORN_ART, 0, 0, LEAF_WIDTH, LEAF_HEIGHT);
        tornRight = assets.region(TORN_ART, LEAF_WIDTH, 0, LEAF_WIDTH, LEAF_HEIGHT); // its own half of the strip: each leaf has its own tear (D327)
        tornLast = assets.region(TORN_LAST_ART, 0, 0, LEAF_WIDTH, LEAF_HEIGHT);
        bookmark = assets.region(BOOK_ART, BOOKMARK_X, BOOKMARK_Y, BOOKMARK_WIDTH, BOOKMARK_HEIGHT);
    }

    /** The left edge of the text column of {@code leaf} (0 is the first leaf of the book, a left one). */
    public static float columnLeft(int leaf) { return (leaf & 1) == 0 ? COLUMN_LEFT : COLUMN_RIGHT; }

    /** True for the leaf on the right of its spread. */
    public static boolean isRight(int leaf) { return (leaf & 1) == 1; }

    /** True for the last leaf of the book, a right one: torn out, it leaves the board of the binding with the chalk on it (#1289) in sight, for no leaf lies under it (#1288). */
    public static boolean isLast(int leaf) { return leaf == TaleSpreads.bookLeafCount() - 1; }

    /** The ink of what stands on the torn-out leaf {@code leaf}, its number or a key's name: dark on the next leaf's parchment, pale on the board. */
    public static Color tornInk(int leaf) { return isLast(leaf) ? BOARD_INK : TORN_NUMBER_INK; }

    /**
     * Draws the torn-out leaf {@code leaf} of the book (D200, D327: the stub at the spine and the next leaf, or the binding's board under the last
     * one, #1288) over the open book, on its own side. A cached region and, on the left, the bookmark's cord put back over it. Allocation free.
     */
    public void drawTorn(Batch batch, int leaf) {
        drawTornLeaf(batch, leaf);
        if (!isRight(leaf)) drawBookmark(batch);
    }

    /** The bookmark's cord over the foot of the left leaf, put back on top of whatever covered it (a torn leaf, the map). */
    void drawBookmark(Batch batch) {
        batch.draw(bookmark, BOOKMARK_X, BOOKMARK_Y, BOOKMARK_WIDTH, BOOKMARK_HEIGHT);
    }

    /** A torn-out leaf in flight, in the batch's colour: the bookmark's cord lies on the page under it, not on it. */
    public void drawTornLeaf(Batch batch, int leaf) {
        if (isRight(leaf)) batch.draw(isLast(leaf) ? tornLast : tornRight, SPINE_X, LEAF_TOP, LEAF_WIDTH, LEAF_HEIGHT);
        else batch.draw(tornLeft, SPINE_X - LEAF_WIDTH, LEAF_TOP, LEAF_WIDTH, LEAF_HEIGHT);
    }

    /**
     * Draws the book, with the leaf in flight when {@code flight} is in (0, 1): the right leaf narrows to the spine over the
     * first half, the left one widens from it over the second. Allocation free.
     */
    public void draw(Batch batch, float flight) {
        batch.draw(book, 0f, 0f, SCREEN_WIDTH, SCREEN_HEIGHT);
        drawLeafInFlight(batch, flight);
    }

    /** Whether the leaf in flight is still over the right page; past the middle it comes down over the left one. */
    public static boolean lifting(float flight) { return flight < EDGE_ON; }

    /** How wide the leaf in flight is drawn, from the spine: {@link #LEAF_WIDTH} flat, 0 edge-on. */
    public static float leafWidth(float flight) { return Math.round(LEAF_WIDTH * across(flight)); }

    /** How bright the leaf in flight is: 1 flat, {@link #FLIGHT_SHADE} edge-on. */
    public static float shade(float flight) { return 1f - (1f - FLIGHT_SHADE) * (1f - across(flight)); }

    /** 1 flat, 0 edge-on. */
    private static float across(float flight) { return Math.abs(1f - 2f * flight); }

    /** The leaf in flight alone, over whatever the pages already carry (the turn of a menu page, #903); nothing outside (0, 1). */
    public void drawLeafInFlight(Batch batch, float flight) { drawLeafInFlight(batch, flight, 1f); }

    /** The same leaf at {@code alpha}, for a book that fades as a whole (#904). */
    public void drawLeafInFlight(Batch batch, float flight, float alpha) {
        if (flight <= 0f || flight >= 1f) return;
        boolean lifting = lifting(flight);
        float width = leafWidth(flight);
        if (width < 1f) return;
        float shade = shade(flight);
        batch.setColor(shade, shade, shade, alpha);
        batch.draw(lifting ? rightLeaf : leftLeaf, lifting ? SPINE_X : SPINE_X - width, LEAF_TOP, width, LEAF_HEIGHT);
        batch.setColor(Color.WHITE);
    }
}
