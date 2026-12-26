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
 * <p>What is in the book has been told, so its spreads are whole at once and turn with their words on the leaf, forward and back
 * ({@link Overlay#turnPages}; no leaf flies with instant text). Only a lore page not read yet is new: its words fade in over
 * {@link IntroScreen#PAGE_TURN_SECONDS} once its spread lies open (the author, 2026-12-10, D217). Two small arrows under the book, the page-turn cue turned to point left and right, show where a spread is waiting. The
 * reader has no words of its own. Every text block is cut at open; a frame allocates nothing.
 * <p>The spread before the first one is the map of Kimeria ({@link WorldMap}, D318), the book's front endpaper: held from the start,
 * never torn, with no page number and no words to fade. It is no entry of {@link TaleSpreads}.
 * <p>Three lore pages and the Forest chapter's two leaves carry a red-pencil drawing once they are held ({@link ChildMarks}, the little reader, #904).
 * <p>It is a plain model plus a draw: input and leaving are the game's ({@code KimeriaGame.updateTale}).
 */
public final class TaleReader {
    /** The arrows sit this far either side of the spine, at the cue's height under the book (the opening's cue is on the spine). */
    public static final float ARROW_GAP = 28f, ARROW_TOP = IntroScreen.CUE_TOP;
    /** The cue sprite points down on the screen; turned this many degrees on the Y-down screen it points left and right. */
    public static final float TURN_LEFT_DEGREES = 90f, TURN_RIGHT_DEGREES = -90f;
    /** {@link #spread} of the map, before the first spread of leaves. */
    public static final int MAP_SPREAD = -1;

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
    private final PageTurn turn = new PageTurn(IntroScreen.FLIP_SECONDS);
    private final Overlay.SpreadArt spreadArt = this::drawSpread;
    private int position;
    /** The spread the turning leaf carries away. */
    private int turnedFrom;
    /** The lore pages (bit {@code n - 1} is page {@code n}) held and not read yet: their words still fade in. */
    private int fresh;
    private float shownTime, cueTime;
    /** The map of the spread before the first, and the stop of the level in play; null when nothing is drawn (tests). */
    private WorldMap map;
    private int mapStop;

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
    public static TaleReader open(int mask, int pagesRead, int lastSpread, int mapStop, Language language, Overlay overlay, Assets assets,
                                  boolean instant) {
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
        reader.map = WorldMap.open(language, overlay, assets);
        reader.mapStop = mapStop;
        reader.fresh(TaleSpreads.pagesOf(mask) & ~pagesRead);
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

    /** Turns back to the spread before, the map before the first; false (and nothing changes) on the map. */
    public boolean previous() {
        if (position <= MAP_SPREAD) return false;
        appear(position - 1);
        return true;
    }

    private void appear(int to) {
        fresh &= ~pagesShown(); // seen: from now on it turns like any told page
        turnedFrom = position;
        if (!instant) turn.start(to < position);
        position = to;
        shownTime = 0f;
    }

    /** The boss of the level in play has been beaten: the map no longer shows its figure (D319). */
    public void bossFallen(boolean fallen) { map.bossFallen(fallen); }

    /** The lore pages that have not been read yet (bit {@code n - 1} is page {@code n}). */
    void fresh(int pages) { fresh = pages; }

    public void update(float dt) {
        dt = Math.max(0f, dt);
        if (turn.running()) turn.update(dt);
        else shownTime += dt;
        cueTime += dt;
    }

    /** How much of the words of leaf {@code side} of {@code spread} shows now (0 to 1): all, but for a page not read yet, which fades in once its spread lies open. */
    public float textAlpha(int spread, int side) {
        if (instant || !isFresh(spread, side)) return 1f;
        return turn.running() ? 0f : Math.min(1f, shownTime / IntroScreen.PAGE_TURN_SECONDS);
    }

    private boolean isFresh(int spread, int side) {
        int page = TaleSpreads.pageOf(TaleSpreads.entryOfLeaf(TaleSpreads.leafOf(spread, side)));
        return page > 0 && (fresh & 1 << (page - 1)) != 0;
    }

    /** How far the turning leaf is (0 on the right page, 1 on the left one); -1 while the book lies still. */
    public float flight() { return turn.running() ? turn.flight() : -1f; }

    /** Draws the book, the torn leaves and the arrows (Y-down screen projection) and queues the held leaves' text and both numbers (Y-up pass). */
    public void render(Batch batch, Overlay overlay) {
        if (book != null) book.draw(batch, 0f);
        if (book != null && turn.running())
            overlay.turnPages(batch, book, turn.flight(), Math.min(turnedFrom, position), Math.max(turnedFrom, position), spreadArt);
        else drawSpread(batch, overlay, position, 1f);
        if (cue == null) return;
        float half = IntroScreen.CUE_SIZE / 2f;
        batch.setColor(1f, 1f, 1f, IntroScreen.cueAlpha(cueTime));
        if (hasPrevious()) batch.draw(cue, IntroBook.SPINE_X - ARROW_GAP - half, ARROW_TOP, half, half, IntroScreen.CUE_SIZE, IntroScreen.CUE_SIZE, 1f, 1f, TURN_LEFT_DEGREES);
        if (hasNext()) batch.draw(cue, IntroBook.SPINE_X + ARROW_GAP - half, ARROW_TOP, half, half, IntroScreen.CUE_SIZE, IntroScreen.CUE_SIZE, 1f, 1f, TURN_RIGHT_DEGREES);
        batch.setColor(Color.WHITE);
    }

    /** Everything on {@code spread}: the torn leaves, the drawings, the words and both numbers; {@code shade} under 1 on the leaf in flight. */
    private void drawSpread(Batch batch, Overlay overlay, int spread, float shade) {
        if (spread == MAP_SPREAD) {
            if (map == null) return;
            map.drawStill(batch, mapStop, shade);
            map.queueNames(overlay);
            return;
        }
        for (int side = 0; side < TaleSpreads.LEAVES_PER_SPREAD; side++) {
            float alpha = textAlpha(spread, side);
            if (book != null && !leafHeld(spread, side)) {
                batch.setColor(shade, shade, shade, 1f);
                if (shade < 1f) book.drawTornBoard(batch, IntroBook.isRight(side));
                else book.drawTorn(batch, IntroBook.isRight(side));
                batch.setColor(Color.WHITE);
            }
            ChildMarks.Mark mark = margin(spread, side);
            if (marks != null && mark != null && alpha > 0f) marks.draw(batch, mark, alpha); // drawn with the words it stands under
            BitmapFontCache[] leaf = blocks == null ? null : blocks[TaleSpreads.leafOf(spread, side)];
            if (leaf != null) for (int i = 0; i < leaf.length; i++) overlay.queueBlock(leaf[i], alpha);
            if (numbers != null) overlay.queueBlock(numbers[TaleSpreads.leafOf(spread, side)], 1f); // printed on the page: whole at once
        }
    }

    public boolean hasPrevious() { return position > MAP_SPREAD; }
    public boolean hasNext() { return position < TaleSpreads.bookSpreads() - 1; }
    /** The open spread (0 is the first of the book, {@link #MAP_SPREAD} the map). */
    public int spread() { return position; }
    public int spreadCount() { return TaleSpreads.bookSpreads(); }
    /** True when leaf {@code side} (0 left, 1 right) of {@code spread} carries its text; false when it is a torn-out leaf. */
    public boolean leafHeld(int spread, int side) { return TaleSpreads.leafHeld(mask, TaleSpreads.leafOf(spread, side)); }
    /** The child's drawing on leaf {@code side} of {@code spread}: only on a leaf that is held (a page found, a chapter told), null otherwise. */
    public ChildMarks.Mark margin(int spread, int side) {
        if (!leafHeld(spread, side)) return null;
        return ChildMarks.leaf(TaleSpreads.leafOf(spread, side));
    }
    /** The layout of leaf {@code side} of {@code spread}, one page; null for a torn leaf. */
    public IntroPages pages(int spread, int side) { return pages == null ? null : pages[TaleSpreads.leafOf(spread, side)]; }
    /** The page number block of leaf {@code side} of {@code spread}, held or torn; null when nothing is drawn. */
    BitmapFontCache pageNumber(int spread, int side) { return numbers == null ? null : numbers[TaleSpreads.leafOf(spread, side)]; }
    /** The lore pages (bit {@code n - 1} is page {@code n}) held on the open spread: the ones that have just been shown. */
    public int pagesShown() { return position == MAP_SPREAD ? 0 : TaleSpreads.pagesOnSpread(mask, position); }
}
