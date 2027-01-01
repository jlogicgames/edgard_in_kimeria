package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFontCache;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Align;
import com.jlogicsoftware.kimeria.Assets;

/**
 * The last spread of the book and its closing, after the ending (#904, D217): on the left leaf the closing word with the little
 * reader's sun and knight under it, on the right the inside of the back cover with the reader's chalk drawing (#1289) and a library
 * card in its pocket ({@code assets/images/ui/book-endpaper.png}, {@code tools/child_drawings.py}), then the closed book. The card names the library
 * of Kimeria and the two years it was lent. The text blocks are built once, when the ending opens; drawing allocates nothing.
 * <p>The closing word itself is the story screen's: it is the last paragraph of the ending.
 */
public final class Endpaper {
    public static final String ART = "images/ui/book-endpaper.png";
    /** The years the book was lent, written on the card's two first lines. */
    public static final String FIRST_LENT = "1994", LENT_AGAIN = "2026";
    /** The closing word's capitals, from the top of the screen. */
    public static final float CLOSING_TOP = 60f;
    /** The card's words (screen px, tops of the capitals): the library's name over the ruled lines, then a year on each of two. */
    public static final float NAME_X = 368f, NAME_TOP = 71f, NAME_WIDTH = 96f; // narrow: two lines, as on the sketch
    public static final float YEAR_X = 365f, FIRST_YEAR_TOP = 120f, SECOND_YEAR_TOP = 142f;
    /** The title written on the pocket. */
    public static final float POCKET_X = 344f, POCKET_TITLE_TOP = 236f, POCKET_WIDTH = 144f;

    private final TextureRegion inside;
    private final ChildMarks marks;
    private final BookCover cover;
    private final BitmapFontCache name, firstYear, secondYear, pocketTitle, coverTitle;

    public Endpaper(String libraryName, String title, Overlay overlay, Assets assets) {
        inside = assets.region(ART, 0, 0, IntroBook.LEAF_WIDTH, IntroBook.LEAF_HEIGHT);
        marks = new ChildMarks(assets);
        cover = BookCover.orNull(assets); // without its picture the book closes to the title on black
        name = overlay.textBlock(libraryName, NAME_X, NAME_TOP, NAME_WIDTH, Align.center, BookPage.INK);
        firstYear = overlay.textBlock(FIRST_LENT, YEAR_X, FIRST_YEAR_TOP, NAME_WIDTH, Align.left, BookPage.CHILD_INK);
        secondYear = overlay.textBlock(LENT_AGAIN, YEAR_X, SECOND_YEAR_TOP, NAME_WIDTH, Align.left, BookPage.CHILD_INK);
        pocketTitle = overlay.textBlock(title, POCKET_X, POCKET_TITLE_TOP, POCKET_WIDTH, Align.center, BookPage.INK);
        coverTitle = overlay.headingBlock(title, BookCover.X + (BookCover.WIDTH - BookCover.TITLE_WIDTH) / 2f, BookCover.TITLE_TOP,
            BookCover.TITLE_WIDTH, BookCover.GILT);
    }

    /** The inside of the back cover over the right leaf (also under a leaf that is still turning towards it). */
    public void drawInside(Batch batch) {
        batch.draw(inside, IntroBook.SPINE_X, IntroBook.LEAF_TOP, IntroBook.LEAF_WIDTH, IntroBook.LEAF_HEIGHT);
    }

    /** The open last spread's drawings, and the card's words in the text pass. */
    public void drawSpread(Batch batch, Overlay overlay) {
        marks.draw(batch, ChildMarks.ENDING_SUN, 1f);
        marks.draw(batch, ChildMarks.ENDING_KNIGHT, 1f);
        overlay.queueBlock(name, 1f);
        overlay.queueBlock(firstYear, 1f);
        overlay.queueBlock(secondYear, 1f);
        overlay.queueBlock(pocketTitle, 1f);
    }

    /** The book closed: the cover of the start screen with its title. */
    public void drawClosed(Batch batch, Overlay overlay) {
        if (cover != null) cover.draw(batch);
        overlay.queueBlock(coverTitle, 1f);
    }
}
