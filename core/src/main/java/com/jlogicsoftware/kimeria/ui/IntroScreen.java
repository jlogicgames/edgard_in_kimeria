package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFontCache;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.Assets;
import com.badlogic.gdx.math.MathUtils;

/**
 * Real-time opening/ending story in logical pixels; independent of gameplay time scaling. Static pages (#336): after a
 * black fade-in the paragraphs of a page appear one after another, top to bottom, and stay; the player turns the page
 * and the last turn fades to black. With instant text (#342) a page appears whole and turns at once.
 * <p>The opening is read on an open book (#535, #536, D133): a page is a leaf, two leaves make a spread. The left leaf reads, a
 * press moves on to the right leaf (the left one stays), and the next press turns the spread: both leaves' text fades, the
 * right leaf flies over the spine and the next spread's left leaf starts. Instant text skips the fade and the flight.
 * <p>The ending is on the same book (#903, D217), two spreads: two leaves of text, then the Kimeria arms on a left leaf with the
 * last paragraphs beside them. The arms' leaf has no words: the shield is dark for a short hold, the sun lights up on it, and the
 * reading goes on to the right leaf by itself, where the text appears (D95, #573). It is lit whenever it is shown whole (instant
 * text, a press).
 */
public final class IntroScreen {
    public enum State { FADE_IN, READING, FADE_OUT, DONE }
    /** What the current page is doing while the state is {@link State#READING}. */
    public enum Phase { REVEAL, WAIT, TURN }

    public static final float FADE_IN_SECONDS = 2f, FADE_OUT_SECONDS = 1f;
    /** A paragraph fades in over {@code PARAGRAPH_FADE_SECONDS}; the next starts {@code PARAGRAPH_STAGGER_SECONDS} after it. */
    public static final float PARAGRAPH_FADE_SECONDS = 0.9f, PARAGRAPH_STAGGER_SECONDS = 1.6f;
    /** The page fades out this long before the next one starts. */
    public static final float PAGE_TURN_SECONDS = 0.4f;
    /** On the book the turned leaf then flies over the spine for this long (D133). */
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

    /** Half the opening's gap: the Belarusian last paragraph and the closing word under it need 262 of the leaf's 264 px. */
    public static final float ENDING_PARAGRAPH_GAP = IntroBook.PARAGRAPH_GAP / 2f;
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
    /** When the sun is lit and when the reading moves on to the text beside it, from the start of the arms' leaf. */
    public static final float ARMS_LIT_AT = ARMS_DARK_HOLD_SECONDS + LIGHT_FRAME_ENDS[LIGHT_FRAME_ENDS.length - 1];
    public static final float TEXT_START_AT = ARMS_LIT_AT + TEXT_BEAT_SECONDS;

    public static final String CUE_ART = "images/HUD/touch/cue.png";
    private final String text;
    private final IntroPages pages;
    private final BitmapFontCache[] blocks;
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
     * The leaves of the ending (#903, D217), from its paragraphs and without changing a word: the first paragraph, the rest up to
     * the one that brings the light back, the arms' blank leaf, and the light with the closing line.
     */
    public static String[] endingLeaves(String text) {
        String[] parts = text.split("\n\n");
        int light = parts.length - 1;
        while (light > 0 && isClosingLine(parts[light])) light--;
        if (light < LEAVES_PER_SPREAD) throw new IllegalStateException("The ending needs two paragraphs before the light: " + text);
        return new String[]{parts[0], String.join("\n\n", java.util.Arrays.copyOfRange(parts, 1, light)), "",
            String.join("\n\n", java.util.Arrays.copyOfRange(parts, light, parts.length))};
    }

    /** The ending on its book, with the arms. */
    public static IntroScreen openEnding(String text, Overlay overlay, Assets assets, float screenWidth, boolean instant, KimeriaArms arms) {
        return onBook(text, endingLeaves(text), overlay, assets, screenWidth, instant, arms);
    }

    /**
     * The opening on its book (#535, #536, D133): one page per leaf, each leaf measured in the story font at the leaf's column, the text
     * blocks built once at load, left-aligned in dark ink at the column of their leaf.
     */
    public static IntroScreen openBook(String[] leaves, Overlay overlay, Assets assets, float screenWidth, boolean instant) {
        return onBook(String.join("\n\n", leaves), leaves, overlay, assets, screenWidth, instant, null);
    }

    private static IntroScreen onBook(String text, String[] leaves, Overlay overlay, Assets assets, float screenWidth, boolean instant,
                                      KimeriaArms arms) {
        IntroPages pages = IntroPages.ofLeaves(leaves, p -> overlay.storyHeight(p, IntroBook.COLUMN_WIDTH), IntroPages.TEXT_TOP,
            arms != null ? ENDING_PARAGRAPH_GAP : IntroBook.PARAGRAPH_GAP);
        BitmapFontCache[] blocks = new BitmapFontCache[pages.paragraphCount()];
        for (int i = 0; i < blocks.length; i++)
            blocks[i] = overlay.storyBlock(pages.paragraph(i), IntroBook.columnLeft(pages.pageOf(i)), pages.top(i), IntroBook.COLUMN_WIDTH);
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
        switch (phase) {
            case REVEAL -> {
                // D95 (#573): a press while the sun lights completes the sun (the text then reveals as usual); it never skips it unseen.
                if (page == sunPage) { phaseTime = TEXT_START_AT; lock = INPUT_LOCK_SECONDS; }
                else showWholePage();
            }
            case WAIT -> {
                if (page == pages.pageCount() - 1) skip();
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

    /** A turn fades the text, then on a book the leaf flies over the spine. */
    private float turnSeconds() { return PAGE_TURN_SECONDS + (leaves ? FLIP_SECONDS : 0f); }

    /** The fade of the text while the page turns: 1 at its start, 0 once it has gone. */
    private float turnFade() { return 1f - Math.min(1f, phaseTime / PAGE_TURN_SECONDS); }

    /** How far the leaf in flight has gone (0 to 1) while the spread turns; -1 when no leaf is in the air. */
    public float flight() {
        if (!leaves || state != State.READING || phase != Phase.TURN || phaseTime < PAGE_TURN_SECONDS) return -1f;
        return Math.min(1f, (phaseTime - PAGE_TURN_SECONDS) / FLIP_SECONDS);
    }

    private void startPage(int index) {
        if (instant && index == sunPage) index++; // lit at once: nothing to wait for on the arms' leaf
        page = index;
        reached = Math.max(reached, index + 1);
        phaseTime = 0f;
        lock = INPUT_LOCK_SECONDS;
        phase = Phase.REVEAL;
        if (instant) showWholePage();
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
    public boolean armsShown() { return sunPage >= 0 && page >= sunPage; }

    /** Queues the visible paragraphs (text, Y-up pass) and draws the arms and the page-turn cue (Y-down screen projection). */
    public void render(Batch batch, Overlay overlay) {
        if (book != null) book.draw(batch, flight());
        if (arms != null && armsShown()) arms.draw(batch, armsFrame(), ARMS_CENTER_X, ARMS_TOP, ARMS_SCALE);
        if (blocks == null) return;
        for (int i = pages.first(leaves && IntroBook.isRight(page) ? page - 1 : page); i < pages.end(page); i++) overlay.queueBlock(blocks[i], paragraphAlpha(i));
        if (state == State.READING && phase == Phase.WAIT && lock <= 0f) drawCue(batch);
        BitmapFontCache hint = skipHint == SkipHint.KEYBOARD ? keyboardHint : skipHint == SkipHint.GAMEPAD ? gamepadHint : null;
        if (hint != null && state != State.DONE) overlay.queueBlock(hint, SKIP_HINT_ALPHA * visibility);
    }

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
