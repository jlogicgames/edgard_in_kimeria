package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFontCache;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.Assets;
import com.badlogic.gdx.math.MathUtils;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Msg;

/**
 * Real-time opening/ending story in logical pixels; independent of gameplay time scaling. Static pages (#336): after a
 * black fade-in the paragraphs of a page appear one after another, top to bottom, and stay; the player turns the page
 * and the last turn fades to black. With instant text (#342) a page appears whole and turns at once.
 * <p>The opening is read on an open book (#535, #536, D133): a page is a leaf, two leaves make a spread. The left leaf reads, a
 * press moves on to the right leaf (the left one stays), and the next press turns the spread: the right leaf flies over the spine
 * with its words on it ({@link Overlay#turnPages}) and the next spread's left leaf starts, its words appearing as they are told.
 * Instant text skips the flight. The leaves
 * of the opening and of a chapter are leaves of {@link TaleSpreads} and carry their page numbers (#920, D215); the ending's do not.
 * <p>The ending is on the same book (#903, D217), three spreads: two leaves of text; the Kimeria arms on a left leaf with the
 * paragraph that brings the light back beside them; and the last page, the closing word with the inside of the back cover
 * ({@link Endpaper}, #904), which shows whole at once and closes the book at the next press. The arms' leaf has no words: the
 * shield is dark for a short hold, the sun lights up on it, and the reading goes on to the right leaf by itself, where the text
 * appears (D95, #573). It is lit whenever it is shown whole (instant text, a press).
 */
public final class IntroScreen {
    public enum State { FADE_IN, READING, FADE_OUT, DONE }
    /** What the current page is doing while the state is {@link State#READING}. */
    public enum Phase { REVEAL, WAIT, TURN }

    public static final float FADE_IN_SECONDS = 2f, FADE_OUT_SECONDS = 1f;
    /** The closed book lies whole this long before it fades; a fresh press or a skip cuts it short (#904, D217). */
    public static final float CLOSED_HOLD_SECONDS = 1f;
    /** A paragraph fades in over {@code PARAGRAPH_FADE_SECONDS}; the next starts {@code PARAGRAPH_STAGGER_SECONDS} after it. */
    public static final float PARAGRAPH_FADE_SECONDS = 0.9f, PARAGRAPH_STAGGER_SECONDS = 1.6f;
    /** A story on black fades a page out this long before the next one starts; the reader fades a new lore page in over it. */
    public static final float PAGE_TURN_SECONDS = 0.4f;
    /** On the book the turned leaf flies over the spine for this long (D133). */
    public static final float FLIP_SECONDS = 0.4f;
    /** Input is ignored this long after a page starts and after it is fully shown, so a held button cannot skip pages. */
    public static final float INPUT_LOCK_SECONDS = 0.6f;
    public static final float CUE_TOP = 330f;
    /** The skip hint sits in the bottom right corner, under the page area ({@link IntroPages#PAGE_BOTTOM}) and clear of the cue. */
    public static final float SKIP_HINT_MARGIN = 12f, SKIP_HINT_TOP = 338f;
    /** The skip hint stays quiet: this fraction of full brightness (times the story's fade). */
    public static final float SKIP_HINT_ALPHA = 0.55f;
    /** Which skip hint is shown: the key of the input mode in use; touch shows none (its button is the hint, D77). */
    public enum SkipHint { NONE, KEYBOARD, GAMEPAD }
    /** The page-turn cue sprite (art/hud/touch/cue.grid): a white triangle pointing down, this many px square. */
    public static final int CUE_SIZE = 8;
    private static final float CUE_PULSE_SPEED = 4f, CUE_ALPHA_BASE = 0.55f, CUE_ALPHA_SWING = 0.45f;

    /** The arms of the ending (#416, D95): 3x (72x108), in the middle of the left leaf of the second spread. */
    public static final int ARMS_SCALE = 3;
    public static final float ARMS_CENTER_X = BookPage.LEFT + BookPage.WIDTH / 2f, ARMS_TOP = 110f;
    /**
     * The sun lights in these steps, each ending this many seconds after the dark hold (1.0 s in all), then holds
     * {@link KimeriaArms#LIT}. The flare is the light bursting out once before it settles. The text waits for it (D95, #573).
     */
    private static final int[] LIGHT_FRAMES = {KimeriaArms.EMBER, KimeriaArms.GLOW, KimeriaArms.KINDLE, KimeriaArms.FLARE};
    private static final float[] LIGHT_FRAME_ENDS = {0.2f, 0.4f, 0.6f, 1.0f};
    /** On the arms' leaf the shield stays dark this long, then lights; the text starts {@code TEXT_BEAT_SECONDS} after it is lit. */
    public static final float ARMS_DARK_HOLD_SECONDS = 0.5f, TEXT_BEAT_SECONDS = 0.25f;
    /** The dark shield comes up over this long once its leaf has landed, within the dark hold. */
    public static final float ARMS_APPEAR_SECONDS = 0.25f;
    /** When the sun is lit and when the reading moves on to the text beside it, from the start of the arms' leaf. */
    public static final float ARMS_LIT_AT = ARMS_DARK_HOLD_SECONDS + LIGHT_FRAME_ENDS[LIGHT_FRAME_ENDS.length - 1];
    public static final float TEXT_START_AT = ARMS_LIT_AT + TEXT_BEAT_SECONDS;

    public static final String CUE_ART = "images/HUD/touch/cue.png";
    private final String text;
    private final IntroPages pages;
    private final BitmapFontCache[] blocks;
    /** Per leaf, its page number in the book; null for the ending, which is not numbered, and when nothing is drawn (tests). */
    private BitmapFontCache[] numbers;
    /** The open book behind the pages; null in headless tests. */
    private final IntroBook book;
    /** True when the pages are the leaves of a book, even when no art is drawn (tests, headless). */
    private final boolean leaves;
    private final boolean instant;
    private final float cueCenterX;
    private final TextureRegion cue;
    /** Null for a story without the arms (the opening). */
    private final KimeriaArms arms;
    /** The paragraph that brings the light back. */
    private final int lightParagraph;
    /** The leaf that carries only the arms, or -1 for a story without them. */
    private final int sunPage;
    /** The leaf of the closing word, the left one of the last spread (#904), or -1 for a story without it. */
    private final int endPage;
    /** The last spread's art and words; null in headless tests and for the opening. */
    private Endpaper endpaper;
    /** The child's drawings of a chapter told on the book, and the book leaf its first page is; null for the ending and headless tests. */
    private ChildMarks marks;
    private int firstLeaf;
    /** The press on the last page closed the book: the closed cover is held, then fades out. */
    private boolean closed;
    private float holding;
    private final Overlay.SpreadArt spreadArt = this::drawSpread;
    private State state = State.FADE_IN;
    private Phase phase = Phase.REVEAL;
    private int page, reached;
    private float phaseTime, lock, cueTime;
    private float visibility;
    private float fadeOutStart;
    private float fadeElapsed;
    private BitmapFontCache keyboardHint, gamepadHint;
    private SkipHint skipHint = SkipHint.NONE;

    /** For tests and headless flows; {@code blocks} may be null when nothing is drawn. The cue sits at {@code screenWidth / 2}, like the text. */
    public IntroScreen(String text, IntroPages pages, BitmapFontCache[] blocks, boolean instant, float screenWidth, TextureRegion cue) {
        this(text, pages, blocks, instant, screenWidth, cue, null);
    }

    /** As above, with the Kimeria arms drawn on their leaf when {@code arms} is not null (the ending). */
    public IntroScreen(String text, IntroPages pages, BitmapFontCache[] blocks, boolean instant, float screenWidth, TextureRegion cue,
                       KimeriaArms arms) {
        this(text, pages, blocks, instant, screenWidth, cue, arms, null, false);
    }

    /** As above for a book's leaves: {@code leaves} says the pages are leaves, {@code book} (may be null when nothing is drawn) the art. */
    public IntroScreen(String text, IntroPages pages, BitmapFontCache[] blocks, boolean instant, float screenWidth, TextureRegion cue,
                       KimeriaArms arms, IntroBook book, boolean leaves) {
        this.book = book;
        this.leaves = leaves;
        this.cue = cue;
        this.arms = arms;
        this.lightParagraph = lightParagraph(pages);
        this.sunPage = sunPage(pages);
        this.endPage = sunPage < 0 ? -1 : pages.pageCount() - 1;
        this.cueCenterX = screenWidth / 2f;
        this.text = text;
        this.pages = pages;
        this.blocks = blocks;
        this.instant = instant;
    }

    /** The first spread of the ending holds two leaves of text, so as many paragraphs must precede the light. */
    private static final int LEAVES_PER_SPREAD = TaleSpreads.LEAVES_PER_SPREAD;

    /** The leaf with nothing written on it, which is the arms'; -1 when every leaf has words. */
    private static int sunPage(IntroPages pages) {
        for (int page = 0; page < pages.pageCount(); page++)
            if (pages.end(page) == pages.first(page) + 1 && pages.paragraph(pages.first(page)).isEmpty()) return page;
        return -1;
    }

    /**
     * The leaves of the ending (#903, #904, D217), from its paragraphs and without changing a word: the first paragraph, the rest up
     * to the one that brings the light back, the arms' blank leaf, the light, and the closing line on the last page.
     */
    public static String[] endingLeaves(String text) {
        String[] parts = text.split("\n\n");
        int light = parts.length - 1;
        while (light > 0 && isClosingLine(parts[light])) light--;
        if (light < LEAVES_PER_SPREAD) throw new IllegalStateException("The ending needs two paragraphs before the light: " + text);
        if (light == parts.length - 1) throw new IllegalStateException("The ending needs its closing line in capitals: " + text);
        return new String[]{parts[0], String.join("\n\n", java.util.Arrays.copyOfRange(parts, 1, light)), "", parts[light],
            String.join("\n\n", java.util.Arrays.copyOfRange(parts, light + 1, parts.length))};
    }

    /** The ending on its book, with the arms and the last page. */
    public static IntroScreen openEnding(Language language, Overlay overlay, Assets assets, float screenWidth, boolean instant,
                                         KimeriaArms arms) {
        String text = Msg.ENDING_STORY.t(language);
        IntroScreen ending = onBook(text, endingLeaves(text), overlay, assets, screenWidth, instant, arms);
        ending.endpaper = new Endpaper(Msg.LIBRARY_CARD.t(language), Msg.TITLE.t(language), overlay, assets);
        return ending;
    }

    /**
     * The opening or a chapter on its book (#535, #536, D133): one page per leaf, each leaf measured in the story font at the leaf's column,
     * the text blocks built once at load, left-aligned in dark ink at the column of their leaf. {@code firstLeaf} is the leaf of the book
     * ({@link TaleSpreads}) that {@code leaves[0]} is, so each leaf carries the same page number as in the reader (#920, D215).
     */
    public static IntroScreen openBook(String[] leaves, int firstLeaf, Overlay overlay, Assets assets, float screenWidth, boolean instant) {
        IntroScreen story = onBook(String.join("\n\n", leaves), leaves, overlay, assets, screenWidth, instant, null);
        story.numbers = new BitmapFontCache[leaves.length];
        for (int leaf = 0; leaf < leaves.length; leaf++) story.numbers[leaf] = overlay.pageNumberBlock(firstLeaf + leaf, false);
        story.firstLeaf = firstLeaf;
        story.marks = new ChildMarks(assets);
        return story;
    }

    private static IntroScreen onBook(String text, String[] leaves, Overlay overlay, Assets assets, float screenWidth, boolean instant,
                                      KimeriaArms arms) {
        IntroPages pages = IntroPages.ofLeaves(leaves, p -> overlay.storyHeight(p, IntroBook.COLUMN_WIDTH), IntroPages.TEXT_TOP,
            IntroBook.PARAGRAPH_GAP);
        BitmapFontCache[] blocks = new BitmapFontCache[pages.paragraphCount()];
        for (int i = 0; i < blocks.length; i++)
            blocks[i] = arms != null && pages.pageOf(i) == pages.pageCount() - 1
                // the closing word stands over the drawings, centred on its leaf (#904)
                ? overlay.headingBlock(pages.paragraph(i), BookPage.LEFT, Endpaper.CLOSING_TOP, BookPage.WIDTH, BookPage.INK)
                : overlay.storyBlock(pages.paragraph(i), IntroBook.columnLeft(pages.pageOf(i)), pages.top(i), IntroBook.COLUMN_WIDTH);
        return new IntroScreen(text, pages, blocks, instant, screenWidth,
            assets.region(CUE_ART, 0, 0, CUE_SIZE, CUE_SIZE), arms, new IntroBook(assets), true);
    }

    /**
     * The paragraph that brings the light back: the last one before the closing line (THE END, КІНЕЦЬ, ENDE...), found
     * from the text, not by a fixed count. The closing line is every trailing paragraph written in capitals; a story
     * without one lights with its last paragraph. Both the ending on main ("Light has returned to the world.") and the
     * healer's of #372 ("Then the sun shone again...") put the light there; {@code IntroPagesTest} checks the structure and
     * the light words in all five shipped catalogs, so a translation that moves the light fails a test, not the game.
     * Runs once at load.
     */
    public static int lightParagraph(IntroPages pages) {
        int last = pages.paragraphCount() - 1;
        while (last > 0 && isClosingLine(pages.paragraph(last))) last--;
        return last;
    }

    /** A closing line such as THE END: it has a letter and no lower-case letter. */
    public static boolean isClosingLine(String paragraph) {
        boolean letter = false;
        for (int i = 0; i < paragraph.length(); i++) {
            char c = paragraph.charAt(i);
            if (Character.isLowerCase(c)) return false;
            letter |= Character.isLetter(c);
        }
        return letter;
    }

    /** The two cached skip hints, built once at load ({@link Overlay#hintBlock}); either may be null (tests). */
    public void setSkipHints(BitmapFontCache keyboard, BitmapFontCache gamepad) {
        keyboardHint = keyboard;
        gamepadHint = gamepad;
    }

    /** Chooses the hint for the input mode in use; call each frame, it only stores a value. */
    public void skipHint(SkipHint hint) { skipHint = hint; }
    public SkipHint skipHint() { return skipHint; }

    /** The mode order: touch (its button is the hint, no text) before a connected pad before the keyboard. */
    public static SkipHint skipHintFor(boolean touch, boolean padConnected) {
        return touch ? SkipHint.NONE : padConnected ? SkipHint.GAMEPAD : SkipHint.KEYBOARD;
    }

    /** Fades everything out now (Escape, Back): the one way to leave the story before its last page. */
    public void skip() {
        if (state == State.FADE_OUT || state == State.DONE) return;
        state = State.FADE_OUT;
        fadeOutStart = visibility;
        fadeElapsed = 0f;
    }

    /**
     * The page-turn button. While the page is appearing it shows the rest at once; once shown it turns the page (the last
     * page ends the story). Ignored while the input lock runs, during the fades and between pages.
     * @return true if the press did something
     */
    public boolean turn() {
        if (state != State.READING || lock > 0f) return false;
        if (closed) { skip(); return true; } // a fresh press on the closed book ends its hold
        switch (phase) {
            case REVEAL -> {
                // D95 (#573): a press while the sun lights completes the sun (the text then reveals as usual); it never skips it unseen.
                if (page == sunPage) { phaseTime = TEXT_START_AT; lock = INPUT_LOCK_SECONDS; }
                else showWholePage();
            }
            case WAIT -> {
                if (page == pages.pageCount() - 1) {
                    if (page == endPage) { // the press on the last page closes the book (#904)
                        closed = true;
                        holding = CLOSED_HOLD_SECONDS;
                        lock = INPUT_LOCK_SECONDS;
                    } else skip();
                }
                else if (instant || leaving()) startPage(page + 1);
                else { phase = Phase.TURN; phaseTime = 0f; }
            }
            case TURN -> { return false; }
        }
        return true;
    }

    public void update(float dt) {
        dt = Math.max(0f, dt);
        switch (state) {
            case FADE_IN -> {
                visibility = Math.min(1f, visibility + dt / FADE_IN_SECONDS);
                if (visibility == 1f) { state = State.READING; startPage(0); }
            }
            case READING -> {
                lock = Math.max(0f, lock - dt);
                cueTime += dt;
                phaseTime += dt;
                if (phase == Phase.REVEAL && phaseTime >= revealSeconds()) {
                    if (page == sunPage) startPage(page + 1); // the sun is lit: on to the words beside it
                    else showWholePage();
                }
                else if (phase == Phase.TURN && phaseTime >= turnSeconds()) startPage(page + 1);
                if (closed && (holding -= dt) <= 0f) skip();
            }
            case FADE_OUT -> {
                fadeElapsed = Math.min(FADE_OUT_SECONDS, fadeElapsed + dt);
                visibility = fadeOutStart * (1f - fadeElapsed / FADE_OUT_SECONDS);
                if (fadeElapsed == FADE_OUT_SECONDS) state = State.DONE;
            }
            case DONE -> { }
        }
    }

    /** On a book a press on a left leaf only moves the reading to the right leaf of its spread: no fade, no flight. */
    private boolean leaving() { return leaves && !IntroBook.isRight(page); }

    /** On a book a turn is the leaf's flight, with the words on it; on black it is a fade. */
    private float turnSeconds() { return leaves ? FLIP_SECONDS : PAGE_TURN_SECONDS; }

    /** The fade of the text while a page on black turns: 1 at its start, 0 once it has gone. A leaf of the book keeps its words. */
    private float turnFade() { return leaves ? 1f : 1f - Math.min(1f, phaseTime / PAGE_TURN_SECONDS); }

    /** How far the leaf in flight has gone (0 to 1) while the spread turns; -1 when no leaf is in the air. A skip leaves it in the air under the fade. */
    public float flight() {
        if (!leaves || phase != Phase.TURN || state == State.FADE_IN || state == State.DONE) return -1f;
        return Math.min(1f, phaseTime / FLIP_SECONDS);
    }

    private void startPage(int index) {
        if (instant && index == sunPage) index++; // lit at once: nothing to wait for on the arms' leaf
        page = index;
        reached = Math.max(reached, index + 1);
        phaseTime = 0f;
        lock = INPUT_LOCK_SECONDS;
        phase = Phase.REVEAL;
        if (instant || index == endPage) showWholePage(); // the last page is there whole: a word and drawings, nothing to read in turn
    }

    private void showWholePage() {
        phase = Phase.WAIT;
        phaseTime = 0f;
        lock = INPUT_LOCK_SECONDS;
        cueTime = 0f;
    }

    private float revealSeconds() {
        if (page == sunPage) return TEXT_START_AT;
        return (pages.end(page) - pages.first(page) - 1) * PARAGRAPH_STAGGER_SECONDS + PARAGRAPH_FADE_SECONDS;
    }

    /** Opacity (0 to 1) of paragraph {@code index}: zero outside the current page and before its turn to appear. */
    public float paragraphAlpha(int index) {
        if (state == State.FADE_IN || state == State.DONE) return 0f;
        if (leaves && IntroBook.isRight(page) && index >= pages.first(page - 1) && index < pages.end(page - 1))
            return phase == Phase.TURN ? turnFade() : 1f; // the left leaf stays while the right one is read, then goes with it
        if (index < pages.first(page) || index >= pages.end(page)) return 0f;
        return switch (phase) {
            case WAIT -> 1f;
            case TURN -> turnFade();
            case REVEAL -> MathUtils.clamp((phaseTime - (index - pages.first(page)) * PARAGRAPH_STAGGER_SECONDS) / PARAGRAPH_FADE_SECONDS, 0f, 1f);
        };
    }

    /**
     * How strongly the two page numbers of the open spread show (#920): they are printed on the page, so they are there with the book
     * (under the story's black fade) and turn with their leaves (D217).
     */
    public float pageNumberAlpha() { return state == State.DONE ? 0f : 1f; }

    /** The page number block of {@code leaf} of this story; null when its leaves are not numbered. */
    BitmapFontCache pageNumber(int leaf) { return numbers == null ? null : numbers[leaf]; }

    /**
     * The arms frame now: dark for a short hold when their leaf starts, then the lighting steps, then lit; the text beside them
     * appears only after that (D95, #573). Lit at once with instant text or a press. An Escape on their leaf freezes the frame it
     * had while the story fades out.
     */
    public int armsFrame() {
        if (instant || page > sunPage) return KimeriaArms.LIT;
        if (page < sunPage || state == State.FADE_IN) return KimeriaArms.DARK;
        float t = phaseTime - ARMS_DARK_HOLD_SECONDS;
        if (t < 0f) return KimeriaArms.DARK;
        for (int i = 0; i < LIGHT_FRAMES.length; i++) if (t < LIGHT_FRAME_ENDS[i]) return LIGHT_FRAMES[i];
        return KimeriaArms.LIT;
    }

    /** Whether the arms are on the open spread. */
    public boolean armsShown() { return sunPage >= 0 && page >= sunPage && page != endPage; }

    /** Whether the last spread, the closing word beside the inside of the back cover, is open. */
    public boolean endpaperShown() { return endPage >= 0 && page == endPage && !closed; }

    /** Whether the book has been closed after the last page. */
    public boolean bookClosed() { return closed; }

    /** How strongly the arms show: they come up on their own leaf, and are whole from then on and with instant text. */
    public float armsAlpha() {
        if (instant || page != sunPage || state != State.READING || phase != Phase.REVEAL) return 1f;
        return Math.min(1f, phaseTime / ARMS_APPEAR_SECONDS);
    }

    /** Queues the visible paragraphs (text, Y-up pass) and draws the arms, the last page and the page-turn cue (Y-down screen projection). */
    public void render(Batch batch, Overlay overlay) {
        if (closed && endpaper != null) {
            endpaper.drawClosed(batch, overlay);
            return;
        }
        float flight = flight();
        int spread = page / LEAVES_PER_SPREAD;
        if (book != null) book.draw(batch, 0f);
        if (book != null && flight >= 0f) overlay.turnPages(batch, book, flight, spread, spread + 1, spreadArt);
        else drawSpread(batch, overlay, spread, 1f);
        if (blocks == null) return;
        if (state == State.READING && phase == Phase.WAIT && lock <= 0f) drawCue(batch);
        BitmapFontCache hint = skipHint == SkipHint.KEYBOARD ? keyboardHint : skipHint == SkipHint.GAMEPAD ? gamepadHint : null;
        if (hint != null && state != State.DONE) overlay.queueBlock(hint, SKIP_HINT_ALPHA * visibility);
    }

    /**
     * What is on {@code spread} now. The one being read shows as far as it has been told; the one a turning leaf opens shows what is
     * printed on it, its numbers, and no words yet, but for the last page, which is there whole.
     */
    private void drawSpread(Batch batch, Overlay overlay, int spread, float shade) {
        boolean coming = leaves && spread > page / LEAVES_PER_SPREAD;
        boolean last = coming ? endPage >= 0 && spread == endPage / LEAVES_PER_SPREAD : endpaperShown();
        if (endpaper != null && last) endpaper.drawInside(batch);
        if (!coming && arms != null && armsShown()) arms.draw(batch, armsFrame(), ARMS_CENTER_X, ARMS_TOP, ARMS_SCALE, armsAlpha());
        if (!coming) drawMarks(batch);
        if (blocks == null) return;
        int first = leaves && IntroBook.isRight(page) ? page - 1 : page; // the left leaf of the open spread
        if (!coming) for (int i = pages.first(first); i < pages.end(page); i++) overlay.queueBlock(blocks[i], paragraphAlpha(i));
        else if (last) for (int i = pages.first(endPage); i < pages.end(endPage); i++) overlay.queueBlock(blocks[i], 1f);
        if (numbers != null) {
            int left = TaleSpreads.leafOf(spread, 0);
            for (int side = 0; side < LEAVES_PER_SPREAD; side++) overlay.queueBlock(numbers[left + side], pageNumberAlpha());
        }
        if (endpaper != null && last && state != State.DONE) endpaper.drawSpread(batch, overlay);
    }

    /** The drawings of the open spread (#1181), each with the words it stands under. */
    private void drawMarks(Batch batch) {
        if (marks == null) return;
        for (int shown = IntroBook.isRight(page) ? page - 1 : page; shown <= page; shown++) {
            ChildMarks.Mark mark = mark(shown);
            float alpha = paragraphAlpha(pages.first(shown));
            if (mark != null && alpha > 0f) marks.draw(batch, mark, alpha);
        }
    }

    /** The child's drawing on page {@code index} of this story, or null. */
    ChildMarks.Mark mark(int index) { return marks == null ? null : ChildMarks.leaf(firstLeaf + index); }

    /** The cue sprite, pulsing: the page is complete and waits for the button (no words, so no catalog string). */
    private void drawCue(Batch batch) {
        batch.setColor(1f, 1f, 1f, cueAlpha(cueTime));
        batch.draw(cue, cueCenterX - CUE_SIZE / 2f, CUE_TOP, CUE_SIZE, CUE_SIZE);
        batch.setColor(Color.WHITE);
    }

    /** The pulse of a page cue {@code time} seconds after it appeared; the tale reader's arrows pulse the same way (#775). */
    static float cueAlpha(float time) { return CUE_ALPHA_BASE + CUE_ALPHA_SWING * MathUtils.sin(time * CUE_PULSE_SPEED); }

    /** Horizontal centre of the page-turn cue: the same centre the text blocks use. */
    public float cueCenterX() { return cueCenterX; }
    public String text() { return text; }
    public IntroPages pages() { return pages; }
    /** Index of the paragraph that lights the sun (see {@link #lightParagraph(IntroPages)}). */
    public int lightParagraph() { return lightParagraph; }
    public int pageIndex() { return page; }
    /**
     * How many pages have started so far: the highest started page plus one (zero while the story fades in). The opening's spreads
     * unlock from it (#775): a page seen is told, one the player skipped past before it appeared is not.
     */
    public int reachedPages() { return reached; }
    public Phase phase() { return phase; }
    /** True while a press would do nothing because of the input lock. */
    public boolean locked() { return lock > 0f; }
    public float alpha() { return 1f - visibility; }
    /** The same envelope drives the black overlay and the intro music volume. */
    public float volume() { return visibility; }
    public State state() { return state; }
    public boolean done() { return state == State.DONE; }
}
