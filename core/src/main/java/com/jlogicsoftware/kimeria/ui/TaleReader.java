package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFontCache;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.localization.Language;

/**
 * The tale so far (#775, D191, D200): the pause menu's reader. It shows the whole book, always {@link TaleSpreads#bookSpreads} spreads of two
 * leaves, one open spread at a time, in book order, on the same book and with the same leaf layout as the opening ({@link IntroBook},
 * {@link IntroPages#ofLeaves}, the story font), so a page looks as it did when it was told. A leaf the run holds (an opening spread told,
 * a page found) carries its text; every other leaf is a torn-out leaf ({@link IntroBook#drawTorn}) with no text at all. Every leaf,
 * held or torn, carries its page number (#920, D215). The text of a held leaf and the numbers are cut once, on open, from the mask alone.
 * <p>The text of a spread fades in over {@link IntroScreen#PAGE_TURN_SECONDS} when it appears (the whole spread at once with instant
 * text). Two small arrows under the book, the page-turn cue turned to point left and right, show where a spread is waiting. The
 * reader has no words of its own. Every text block is cut at open; a frame allocates nothing.
 * <p>Three lore pages carry a red-pencil drawing in the margin once they are found ({@link ChildMarks}, the little reader, #904).
 * <p>It is a plain model plus a draw: input and leaving are the game's ({@code KimeriaGame.updateTale}).
 */
public final class TaleReader {
    /** The arrows sit this far either side of the spine, at the cue's height under the book (the opening's cue is on the spine). */
    public static final float ARROW_GAP = 28f, ARROW_TOP = IntroScreen.CUE_TOP;
    /** The cue sprite points down on the screen; turned this many degrees on the Y-down screen it points left and right. */
    public static final float TURN_LEFT_DEGREES = 90f, TURN_RIGHT_DEGREES = -90f;

    private final int mask;
    /** Per leaf of the book: its layout (one page) and one cached block per paragraph; null for a torn leaf, and both null when nothing is drawn (tests). */
    private final IntroPages[] pages;
    private final BitmapFontCache[][] blocks;
    private final boolean instant;
    private final IntroBook book;
    private final TextureRegion cue;
    private final ChildMarks marks;
    /** Per leaf of the book, its page number; null when nothing is drawn (tests). */
    private BitmapFontCache[] numbers;
    private int position;
    private float shownTime, cueTime;

    /**
     * For tests and headless flows: {@code mask} is what the run holds ({@link TaleSpreads}), {@code start} the spread shown first; {@code pages}
     * and {@code blocks} are per leaf of the book ({@link TaleSpreads#bookLeafCount}), null for a leaf that is not drawn; {@code blocks},
     * {@code book} and {@code cue} may be null when nothing is drawn.
     */
    public TaleReader(int mask, int start, IntroPages[] pages, BitmapFontCache[][] blocks, boolean instant, IntroBook book, TextureRegion cue) {
        this(mask, start, pages, blocks, instant, book, cue, null);
    }

    /** The same with the child's margin drawings; {@code marks} may be null when they are not drawn. */
    public TaleReader(int mask, int start, IntroPages[] pages, BitmapFontCache[][] blocks, boolean instant, IntroBook book, TextureRegion cue,
                      ChildMarks marks) {
        if (pages != null && pages.length != TaleSpreads.bookLeafCount()) throw new IllegalArgumentException("One layout per leaf");
        this.mask = mask;
        this.pages = pages;
        this.blocks = blocks;
        this.instant = instant;
        this.book = book;
        this.cue = cue;
        this.marks = marks;
        this.position = Math.max(0, Math.min(TaleSpreads.bookSpreads() - 1, start));
    }

    /**
     * The reader for the leaves held in {@code mask}, laid out and cut in {@code language} (once, at open), on the spread {@link #startSpread}
     * names. A leaf that does not fit its page throws, as the opening's does.
     */
    public static TaleReader open(int mask, int pagesRead, int lastSpread, Language language, Overlay overlay, Assets assets, boolean instant) {
        int leaves = TaleSpreads.bookLeafCount();
        IntroPages[] pages = new IntroPages[leaves];
        BitmapFontCache[][] blocks = new BitmapFontCache[leaves][];
        BitmapFontCache[] numbers = new BitmapFontCache[leaves];
        for (int leaf = 0; leaf < leaves; leaf++) {
            numbers[leaf] = overlay.pageNumberBlock(leaf, !TaleSpreads.leafHeld(mask, leaf));
            if (!TaleSpreads.leafHeld(mask, leaf)) continue; // a torn leaf: no layout, no text
            pages[leaf] = IntroPages.ofLeaves(new String[]{TaleSpreads.bookLeaf(leaf).t(language)}, p -> overlay.storyHeight(p, IntroBook.COLUMN_WIDTH),
                IntroPages.TEXT_TOP, IntroBook.PARAGRAPH_GAP);
            blocks[leaf] = new BitmapFontCache[pages[leaf].paragraphCount()];
            for (int j = 0; j < blocks[leaf].length; j++)
                blocks[leaf][j] = overlay.storyBlock(pages[leaf].paragraph(j), IntroBook.columnLeft(leaf), pages[leaf].top(j), IntroBook.COLUMN_WIDTH);
        }
        TaleReader reader = new TaleReader(mask, startSpread(mask, pagesRead, lastSpread), pages, blocks, instant, new IntroBook(assets),
            assets.region(IntroScreen.CUE_ART, 0, 0, IntroScreen.CUE_SIZE, IntroScreen.CUE_SIZE), new ChildMarks(assets));
        reader.numbers = numbers;
        return reader;
    }

    /**
     * The spread the reader opens on (D200): the spread of the first page held and not yet read ({@code pagesRead} has bit {@code n - 1} for a
     * read page n), in the order of the tale, since a fresh find is what the player came for; otherwise {@code lastSpread}, where the
     * player last left the book this run (kept by the game), kept inside the book.
     */
    public static int startSpread(int mask, int pagesRead, int lastSpread) {
        int unread = TaleSpreads.pagesOf(mask) & ~pagesRead;
        if (unread != 0) return TaleSpreads.spreadOfPage(Integer.numberOfTrailingZeros(unread) + 1);
        return Math.max(0, Math.min(TaleSpreads.bookSpreads() - 1, lastSpread));
    }

    /** Turns to the next spread; false (and nothing changes) at the last one. */
    public boolean next() {
        if (position >= TaleSpreads.bookSpreads() - 1) return false;
        appear(position + 1);
        return true;
    }

    /** Turns back to the spread before; false (and nothing changes) at the first one. */
    public boolean previous() {
        if (position <= 0) return false;
        appear(position - 1);
        return true;
    }

    private void appear(int to) {
        position = to;
        shownTime = 0f;
    }

    public void update(float dt) {
        dt = Math.max(0f, dt);
        shownTime += dt;
        cueTime += dt;
    }

    /** How much of the current spread's text shows now (0 to 1): the fade of a spread that has just appeared, whole at once with instant text. */
    public float textAlpha() {
        return instant ? 1f : Math.min(1f, shownTime / IntroScreen.PAGE_TURN_SECONDS);
    }

    /** Draws the book, the torn leaves and the arrows (Y-down screen projection) and queues the held leaves' text and both numbers (Y-up pass). */
    public void render(Batch batch, Overlay overlay) {
        if (book != null) {
            book.draw(batch, 0f);
            for (int side = 0; side < TaleSpreads.LEAVES_PER_SPREAD; side++)
                if (!leafHeld(position, side)) book.drawTorn(batch, IntroBook.isRight(side));
        }
        if (marks != null) for (int side = 0; side < TaleSpreads.LEAVES_PER_SPREAD; side++) {
            ChildMarks.Mark mark = margin(position, side);
            if (mark != null) marks.draw(batch, mark, textAlpha()); // drawn with the words it stands under
        }
        if (blocks != null) {
            float alpha = textAlpha();
            for (int side = 0; side < TaleSpreads.LEAVES_PER_SPREAD; side++) {
                BitmapFontCache[] leaf = blocks[TaleSpreads.leafOf(position, side)];
                if (leaf != null) for (int i = 0; i < leaf.length; i++) overlay.queueBlock(leaf[i], alpha);
            }
        }
        if (numbers != null) // printed on the page: whole at once, the words alone fade in
            for (int side = 0; side < TaleSpreads.LEAVES_PER_SPREAD; side++) overlay.queueBlock(numbers[TaleSpreads.leafOf(position, side)], 1f);
        if (cue == null) return;
        float half = IntroScreen.CUE_SIZE / 2f;
        batch.setColor(1f, 1f, 1f, IntroScreen.cueAlpha(cueTime));
        if (hasPrevious()) batch.draw(cue, IntroBook.SPINE_X - ARROW_GAP - half, ARROW_TOP, half, half, IntroScreen.CUE_SIZE, IntroScreen.CUE_SIZE, 1f, 1f, TURN_LEFT_DEGREES);
        if (hasNext()) batch.draw(cue, IntroBook.SPINE_X + ARROW_GAP - half, ARROW_TOP, half, half, IntroScreen.CUE_SIZE, IntroScreen.CUE_SIZE, 1f, 1f, TURN_RIGHT_DEGREES);
        batch.setColor(Color.WHITE);
    }

    public boolean hasPrevious() { return position > 0; }
    public boolean hasNext() { return position < TaleSpreads.bookSpreads() - 1; }
    /** The open spread (0 is the first of the book). */
    public int spread() { return position; }
    public int spreadCount() { return TaleSpreads.bookSpreads(); }
    /** True when leaf {@code side} (0 left, 1 right) of {@code spread} carries its text; false when it is a torn-out leaf. */
    public boolean leafHeld(int spread, int side) { return TaleSpreads.leafHeld(mask, TaleSpreads.leafOf(spread, side)); }
    /** The child's drawing in the margin of leaf {@code side} of {@code spread}: only on a page that has been found, null otherwise. */
    public ChildMarks.Mark margin(int spread, int side) {
        if (!leafHeld(spread, side)) return null;
        return ChildMarks.margin(TaleSpreads.pageOf(TaleSpreads.entryOfLeaf(TaleSpreads.leafOf(spread, side))));
    }
    /** The layout of leaf {@code side} of {@code spread}, one page; null for a torn leaf. */
    public IntroPages pages(int spread, int side) { return pages == null ? null : pages[TaleSpreads.leafOf(spread, side)]; }
    /** The page number block of leaf {@code side} of {@code spread}, held or torn; null when nothing is drawn. */
    BitmapFontCache pageNumber(int spread, int side) { return numbers == null ? null : numbers[TaleSpreads.leafOf(spread, side)]; }
    /** The lore pages (bit {@code n - 1} is page {@code n}) held on the open spread: the ones that have just been shown. */
    public int pagesShown() { return TaleSpreads.pagesOnSpread(mask, position); }
}
