package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFontCache;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.localization.Language;

/**
 * The tale so far (#775, D189): the pause menu's reader. It shows the spreads a run has been told ({@link TaleSpreads}), one open
 * spread at a time, in book order, on the same book and with the same leaf layout as the opening ({@link IntroBook},
 * {@link IntroPages#ofLeaves}, the story font), so a page looks as it did when it was told. Nothing unseen is ever on a page:
 * the page list is built once, on open, from the mask alone.
 * <p>The text of a spread fades in over {@link IntroScreen#PAGE_TURN_SECONDS} when it appears (the whole spread at once with instant
 * text). Two small arrows under the book, the page-turn cue turned to point left and right, show where a spread is waiting. The
 * reader has no words of its own. Every text block is cut at open; a frame allocates nothing.
 * <p>It is a plain model plus a draw: input and leaving are the game's ({@code KimeriaGame.updateTale}).
 */
public final class TaleReader {
    /** The arrows sit this far either side of the spine, at the cue's height under the book (the opening's cue is on the spine). */
    public static final float ARROW_GAP = 28f, ARROW_TOP = IntroScreen.CUE_TOP;
    /** The cue sprite points down on the screen; turned this many degrees on the Y-down screen it points left and right. */
    public static final float TURN_LEFT_DEGREES = 90f, TURN_RIGHT_DEGREES = -90f;

    private final int[] spreads;
    private final IntroPages[] pages;
    /** Per spread: one cached block per paragraph of its {@link IntroPages}; null when nothing is drawn (tests). */
    private final BitmapFontCache[][] blocks;
    private final boolean instant;
    private final IntroBook book;
    private final TextureRegion cue;
    private int position;
    private float shownTime, cueTime;

    /**
     * For tests and headless flows: {@code spreads} are the registry indices shown, in order, {@code pages} their layouts; {@code blocks},
     * {@code book} and {@code cue} may be null when nothing is drawn.
     */
    public TaleReader(int[] spreads, IntroPages[] pages, BitmapFontCache[][] blocks, boolean instant, IntroBook book, TextureRegion cue) {
        if (pages.length != spreads.length) throw new IllegalArgumentException("One layout per spread");
        this.spreads = spreads;
        this.pages = pages;
        this.blocks = blocks;
        this.instant = instant;
        this.book = book;
        this.cue = cue;
    }

    /**
     * The reader for the spreads in {@code mask}, laid out and cut in {@code language} (once, at open). A leaf that does not fit its page
     * throws, as the opening's does.
     */
    public static TaleReader open(int mask, Language language, Overlay overlay, Assets assets, boolean instant) {
        int[] told = TaleSpreads.toldSpreads(mask);
        IntroPages[] pages = new IntroPages[told.length];
        BitmapFontCache[][] blocks = new BitmapFontCache[told.length][];
        for (int i = 0; i < told.length; i++) {
            pages[i] = IntroPages.ofLeaves(TaleSpreads.leaves(told[i], language), p -> overlay.storyHeight(p, IntroBook.COLUMN_WIDTH),
                IntroPages.TEXT_TOP, IntroBook.PARAGRAPH_GAP);
            blocks[i] = new BitmapFontCache[pages[i].paragraphCount()];
            for (int j = 0; j < blocks[i].length; j++)
                blocks[i][j] = overlay.storyBlock(pages[i].paragraph(j), IntroBook.columnLeft(pages[i].pageOf(j)), pages[i].top(j), IntroBook.COLUMN_WIDTH);
        }
        return new TaleReader(told, pages, blocks, instant, new IntroBook(assets), assets.region(IntroScreen.CUE_ART, 0, 0, IntroScreen.CUE_SIZE, IntroScreen.CUE_SIZE));
    }

    /** Turns to the next spread; false (and nothing changes) at the last one. */
    public boolean next() {
        if (position >= spreads.length - 1) return false;
        appear(position + 1);
        return true;
    }

    /** Turns back to the spread before; false (and nothing changes) at the first one. */
    public boolean previous() {
        if (position <= 0 || spreads.length == 0) return false;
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

    /** Queues the spread's text (Y-up pass) and draws the book and the arrows (Y-down screen projection). */
    public void render(Batch batch, Overlay overlay) {
        if (book != null) book.draw(batch, 0f);
        if (blocks != null && position < blocks.length) {
            BitmapFontCache[] spread = blocks[position];
            float alpha = textAlpha();
            for (int i = 0; i < spread.length; i++) overlay.queueBlock(spread[i], alpha);
        }
        if (cue == null) return;
        float half = IntroScreen.CUE_SIZE / 2f;
        batch.setColor(1f, 1f, 1f, IntroScreen.cueAlpha(cueTime));
        if (hasPrevious()) batch.draw(cue, IntroBook.SPINE_X - ARROW_GAP - half, ARROW_TOP, half, half, IntroScreen.CUE_SIZE, IntroScreen.CUE_SIZE, 1f, 1f, TURN_LEFT_DEGREES);
        if (hasNext()) batch.draw(cue, IntroBook.SPINE_X + ARROW_GAP - half, ARROW_TOP, half, half, IntroScreen.CUE_SIZE, IntroScreen.CUE_SIZE, 1f, 1f, TURN_RIGHT_DEGREES);
        batch.setColor(Color.WHITE);
    }

    public boolean hasPrevious() { return position > 0; }
    public boolean hasNext() { return position < spreads.length - 1; }
    /** Position of the open spread in the reader (0 is the first told). */
    public int spread() { return position; }
    public int spreadCount() { return spreads.length; }
    /** Registry index ({@link TaleSpreads}) of the spread at {@code position}. */
    public int registryIndex(int position) { return spreads[position]; }
    /** The layout of the spread at {@code position}. */
    public IntroPages pages(int position) { return pages[position]; }
}
