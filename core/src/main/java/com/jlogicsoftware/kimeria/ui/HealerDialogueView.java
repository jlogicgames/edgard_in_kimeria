package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.BitmapFontCache;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.IntArray;
import com.jlogicsoftware.kimeria.ArtifactInventory;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.effects.MeltFx;
import com.jlogicsoftware.kimeria.effects.SoftGlowFx;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Msg;
import com.jlogicsoftware.kimeria.world.Level;

import java.util.Arrays;
import java.util.List;

/**
 * The dialogue screen (D78, #337) as a spread of the book (#903, D217): the pictures on the left leaf, the words on the right.
 * Left: Edgard's and the healer's portraits in their frames side by side, their names under them, the silver thread under the
 * names once the healer has tied it (#495) and, in the meeting before the boss, the three ingredients. Both portraits are still,
 * the speaker lit and the listener dimmed, which with the name's ink says who speaks (D142). Right: the speaker's words at the
 * story's size, a page at a time, then the choices. Logical 640x360, Y down (the batch's camera). Text goes through
 * {@link Overlay}'s Y-up pass as prebuilt blocks, rebuilt only when a page, the language, a label or the dialogue changes, so a
 * frame allocates nothing. Portrait textures are owned by the game's Assets cache; the book, the frame art and the fonts are
 * fetched on the first render.
 */
public final class HealerDialogueView {
    static final float SCREEN_W = 640f, SCREEN_H = 360f;
    /** Portrait windows: an 8 px band around an 88 px opening, which the still portrait fills (D142). */
    static final float WINDOW = 104f, BAND = 8f, PORTRAIT = WINDOW - BAND * 2f, PORTRAIT_INSET = BAND;
    /** The two windows at the two edges of the left leaf's column, from the top of the page's band. */
    static final float EDGARD_WINDOW_X = BookPage.LEFT, HEALER_WINDOW_X = BookPage.LEFT + BookPage.WIDTH - WINDOW, WINDOW_Y = BookPage.TOP;
    static final float WINDOW_INSET = 12f;
    /** The name under each window, centred on it. */
    public static final float NAME_TOP = 148f;
    /** The words: the story's column on the right leaf (D133), eight lines of the 24 px font at most to a page. */
    public static final float LINE_X = IntroBook.COLUMN_RIGHT, LINE_TOP = IntroPages.TEXT_TOP, LINE_W = IntroBook.COLUMN_WIDTH;
    static final int TEXT_LINES = 8;
    /** The capital height of the 24 px font. */
    private static final float LARGE_CAP = FontSizes.CAP_HEIGHT * FontSizes.LARGE / FontSizes.TEXT;
    /**
     * The words under the book, on the black: "Back" past the bookmark at the left, "Next" at the right. In the 24 px face
     * (the author, 2026-12-10: at 12 px they could not be seen on a phone), their tops as high as the cover allows.
     */
    static final float HINT_Y = 330f, HINT_BACK_X = 84f, HINT_NEXT_RIGHT = 607f, HINT_W = 200f;
    /** A tap on the left third of the screen's lower part answers with "back" (#797). */
    static final float BACK_ZONE_W = SCREEN_W / 3f, BACK_ZONE_TOP = 204f;
    /** The choices: two rows on the right leaf, where the words were; a single one (after the payment) stands between them. */
    public static final float CHOICE_Y = 48f, CHOICE_STEP = 120f, CHOICE_TEXT_W = LINE_W - BookPage.ROW_INDENT;
    /** Three rows (the healer's fireballs beside going back and the fight, D304) stand closer: three lines of the 24 px face still fit a row. */
    public static final float CHOICE_STEP_OF_THREE = 84f;
    private static final int TWO_CHOICES = 2;
    /** The ink line under the chosen choice, this thick and this far under its last line's capitals. */
    private static final float CHOICE_UNDERLINE = 2f, CHOICE_UNDERLINE_GAP = 6f;
    /** The three ingredients of the meeting (#540, D132) in a row: the item's paper cut-out (D318) and how many of it Edgard holds. */
    public static final float ROW_ICON = 48f, ROW_STEP = 75f, CHECKLIST_Y = 184f, ROW_X = BookPage.LEFT + (BookPage.WIDTH - ROW_STEP * 2f - ROW_ICON) / 2f,
        COUNT_TOP = CHECKLIST_Y + ROW_ICON + 6f, COUNT_W = ROW_STEP - 1f, MISSING_ALPHA = .35f;
    /** The words of the payment, under the icons that wait to be handed over. */
    public static final float PAID_TOP = 244f;
    public static final int ROWS = 3;
    /**
     * The thread under the names, from the middle of Edgard's window to the middle of the healer's, and its curve. Its art is the
     * two ends of the 148 px strand of art/ui/dialogue/thread.grid, which is level in the middle that is left out.
     */
    static final float THREAD_Y = 162f, THREAD_H = 16f, THREAD_FROM = EDGARD_WINDOW_X + WINDOW / 2f, THREAD_SPAN = HEALER_WINDOW_X - EDGARD_WINDOW_X,
        THREAD_HALF = THREAD_SPAN / 2f, THREAD_ART_END = 148f;
    static final float THREAD_Y0 = 169f, THREAD_Y1 = 168f, THREAD_SAG = 5.5f;
    /** The glint (#495, was 5 px): 13 units are 7.9 CSS px on a 390 px portrait phone. It shows only when something passes (#800, D195): the tying and the hand-overs. */
    static final float GLINT = 13f;
    /**
     * #541 (D132), as paper since D318: on the paid screen an invisible reader moves one cut-out at a time, from these dialogue
     * times: the bat, the mushroom and one coin from the row to the healer's picture, where they stay lying, and then the elixir,
     * laid on the healer's and carried to Edgard's. As the elixir is lifted the three melt away with soft sparks, into the brew.
     */
    static final float[] HANDOVER_START = {.55f, .95f, 1.35f};
    static final float HANDOVER_SECONDS = .35f, ELIXIR_START = 1.8f, ELIXIR_SECONDS = .5f, ARRIVAL_GLINT_SECONDS = .15f,
        ELIXIR_GLOW_SECONDS = .6f, ELIXIR_GLOW_RADIUS = 28f,
        MELT_SECONDS = .4f;
    /** A carried cut-out's hop, px, and tilt, degrees. */
    static final float CARRY_HOP = 4f, CARRY_TILT = 6f;
    /** The healer's and Edgard's windows' middles, and the height, on their lower part, where a cut-out is set down (its centre). */
    static final float HEALER_CENTRE_X = HEALER_WINDOW_X + WINDOW / 2f, EDGARD_CENTRE_X = EDGARD_WINDOW_X + WINDOW / 2f,
        HEALER_CENTRE_Y = WINDOW_Y + 50f, LAID_Y = WINDOW_Y + WINDOW - 24f, LAID_STEP = 28f;
    /**
     * #539 (D132), as paper since D318: the fairy lies beside the healer's portrait, is carried in hops to the far side of Edgard's,
     * beside his head, and lies still there but for two rocks while her words are written.
     */
    static final float FAIRY_APPEAR = .4f, FAIRY_FLIGHT = .9f, FAIRY_START_X = HEALER_WINDOW_X + 26f, FAIRY_START_Y = WINDOW_Y + 34f,
        FAIRY_HOVER_X = EDGARD_WINDOW_X + 8f, FAIRY_HOVER_Y = WINDOW_Y + 30f, FAIRY_SIZE = 48f, FAIRY_GLOW_RADIUS = 12f,
        FAIRY_ROCK_PERIOD = .7f, FAIRY_ROCK = 5f;
    static final int FAIRY_HOPS = 6, FAIRY_ROCKS = 2;
    /** Her line time from which she lies still. */
    static final float FAIRY_STILL = FAIRY_APPEAR + FAIRY_FLIGHT + FAIRY_ROCKS * FAIRY_ROCK_PERIOD;
    /** The thread's keep-out: its art's rectangle grown by this much (the fairy never crosses it). */
    static final float THREAD_KEEP_OUT = 8f;
    private static final float GREEN_R = .59f, GREEN_G = 1f, GREEN_B = .7f;
    private static final SoftGlowFx.Look ELIXIR_LIGHT = new SoftGlowFx.Look(GREEN_R, GREEN_G, GREEN_B, .6f, 0f, 2f, 0, 1.6f, 0, 0);
    private static final long FAIRY_SEED = 0x7E41E8L, ELIXIR_SEED = FAIRY_SEED + 1, MELT_SEED = FAIRY_SEED + 2;
    /** The book's paper cut-outs (D318, tools/book_cutouts.py): the items in a row of square cells, the elixir in the last, and the fairy. */
    static final String ITEMS_ART = "images/ui/cutouts/items.png", FAIRY_ART = "images/ui/cutouts/fairy.png";
    static final int CUTOUT_CELL = 96, CUTOUT_STEP = CUTOUT_CELL + 2;
    private static final int ELIXIR_MOVE = 3, ROW_BAT = 0, ROW_MUSHROOM = 1, ROW_COINS = 2;
    private static final float MAX_STEP = 1f / 20f;
    /** t(1-t) peaks at 1/4: this factor makes the sag the drop at the middle of the span. */
    private static final float PARABOLA_PEAK = 4f;
    /** The listener's portrait multiplier: dim and moonlit, its outline still reads on the dusk window (test_dialogue_frame_sprites.py). */
    static final Color LISTENER = new Color(.46f, .49f, .60f, 1f);
    /** Opening, in fractions of {@link HealerDialogue#OPEN_SECONDS}: the windows unfold, a tied thread draws in last. */
    static final float WINDOWS_OPEN = .5f, THREAD_START = .33f;

    static final Color HINT = new Color(.67f, .69f, .75f, 1f);
    static final String UI = "images/ui/dialogue-";
    /** Frame size of the authored window strip (tools/sprite_layouts.py DIALOGUE_SHEETS); the dim frame starts one width in. */
    static final float WINDOW_ART = 32f;
    private static final int MAX_CHOICES = 3;

    private final Assets assets;
    private final TextureRegion edgard, healer;
    // Fetched on the first render (tests build the view with stub assets for its layout).
    private Patch windowLit, windowDim;
    private IntroBook book;
    private KimeriaArms arms;
    private TextureRegion threadLeft, threadRight, glint, inkLine;
    private BitmapFont font, labelFont;
    // D318: the moves of the cut-outs and the lights of this screen (the lights are created with the art, on the first render).
    private final PaperMoves moves = new PaperMoves(CARRY_HOP, CARRY_TILT);
    private SoftGlowFx fairyLight, elixirLight;
    private MeltFx meltFx;
    private final TextureRegion[] itemIcon = new TextureRegion[ROWS];
    private TextureRegion fairyArt, elixirArt;
    private HealerDialogue movesFor;
    private float fairyStart = -1f, elixirGlow, arrivalGlint;
    private String pendingSound;
    private final GlyphLayout layout = new GlyphLayout();
    private BitmapFontCache lineBlock, edgardName, healerName, paidBlock, hintBlock, backHintBlock;
    private final BitmapFontCache[] countBlocks = new BitmapFontCache[ROWS];
    private final BitmapFontCache[] choiceBlocks = new BitmapFontCache[MAX_CHOICES];
    private final float[] choiceWidth = new float[MAX_CHOICES];
    /** Each choice's words: the top of their capitals and their height. */
    private final float[] choiceTextTop = new float[MAX_CHOICES], choiceHeight = new float[MAX_CHOICES];
    private Language blockLanguage;
    private Msg blockLine;
    private int blockPage;
    private HealerDialogue blockDialogue;
    /** The choices the blocks were built for: a purchase in a paid scene takes one away without a new dialogue (D304). */
    private List<HealerDialogue.Choice> blockChoices;
    /** Which side the name colours were set for: 1 Edgard lit, 0 the healer lit, -1 not yet. */
    private int namesLit = -1;
    // The checklist's inputs, read once per dialogue: the world is paused while it is open, so no pickup or coin changes
    // (the inventory and coin queries stream and would allocate every frame).
    private boolean hasBat, hasMushroom, priceMet;
    private int coinsHeld, coinPrice;
    /**
     * Starting room of the glyph map: above the longest page in the catalogs ({@code HealerDialogueTest} pins it), so it never
     * grows in practice; a longer page grows it when the page changes.
     */
    static final int LINE_GLYPHS = 320;
    private final IntArray lineGlyphSource = new IntArray(true, LINE_GLYPHS);

    public HealerDialogueView(Assets assets) {
        this.assets = assets;
        edgard = assets.region("images/portraits/edgard.png", Texture.TextureFilter.Linear);
        healer = assets.region("images/portraits/healer.png", Texture.TextureFilter.Linear);
    }

    /** The top of choice {@code index} of {@code count}: a single choice stands between the two rows, three stand closer. */
    static float choiceTop(int index, int count) {
        return CHOICE_Y + (count == 1 ? CHOICE_STEP / 2f : index * rowStep(count));
    }

    /** The height of one choice row when {@code count} choices share the leaf. */
    static float rowStep(int count) { return count > TWO_CHOICES ? CHOICE_STEP_OF_THREE : CHOICE_STEP; }

    /** The choice under {@code p} (logical, Y down), anywhere across the right leaf, or -1. */
    public int choiceAt(Vector2 p, int count) {
        float leaf = BookPage.leafLeft(LINE_X);
        if (p.x < leaf || p.x >= leaf + IntroBook.LEAF_WIDTH) return -1;
        for (int i = 0; i < count; i++) {
            float top = choiceTop(i, count);
            if (p.y >= top && p.y < top + rowStep(count)) return i;
        }
        return -1;
    }

    /** True for a point on the lower left of the screen (#797): a tap there steps back a page; the rest advances. */
    public boolean backAt(Vector2 p) { return inBackZone(p.x, p.y); }

    static boolean inBackZone(float x, float y) {
        return x >= 0f && x < BACK_ZONE_W && y >= BACK_ZONE_TOP && y < SCREEN_H;
    }

    /** Where ingredient {@code row} is set down, across. */
    static float laidX(int row) { return HEALER_CENTRE_X + (row - 1) * LAID_STEP; }

    /** The thread's centre line at screen x on its span (the glint rides it). */
    static float threadY(float x) {
        float t = (x - THREAD_FROM) / THREAD_SPAN;
        return THREAD_Y0 + (THREAD_Y1 - THREAD_Y0) * t + THREAD_SAG * PARABOLA_PEAK * t * (1f - t);
    }

    public void render(Batch batch, Overlay overlay, HealerDialogue dialogue, Language lang,
                       Level level, ArtifactInventory inventory) {
        load();
        if (dialogue != movesFor) beginDialogue(dialogue); // update runs only while a dialogue is live: a new one must not draw the last one's fairy or cut-outs for its first frame
        boolean edgardSpeaking = dialogue.edgardSpeaking();
        float open = Math.min(1f, dialogue.openProgress());
        batch.setColor(Color.WHITE);
        book.draw(batch, 0f);

        // Windows unfold from their middle line; the portraits and the thread wait for them.
        float unfold = Math.min(1f, open / WINDOWS_OPEN);
        float windowH = Math.max(WINDOW_INSET * 2f, WINDOW * unfold);
        float windowY = WINDOW_Y + (WINDOW - windowH) / 2f;
        (edgardSpeaking ? windowLit : windowDim).draw(batch, EDGARD_WINDOW_X, windowY, WINDOW, windowH);
        (edgardSpeaking ? windowDim : windowLit).draw(batch, HEALER_WINDOW_X, windowY, WINDOW, windowH);
        if (unfold >= 1f) {
            portrait(batch, edgard, EDGARD_WINDOW_X, edgardSpeaking);
            portrait(batch, healer, HEALER_WINDOW_X, !edgardSpeaking);
            thread(batch, open, dialogue);
        }

        if (open < 1f) return; // text, choices and the checklist come once the frames are whole
        rebuildBlocks(overlay, dialogue, lang, level, inventory);
        overlay.queueBlock(edgardName, 1f);
        overlay.queueBlock(healerName, 1f);
        if (!dialogue.choosing()) overlay.queueBlock(lineBlock, glyphsFor(dialogue.visibleCharacters(lang)));
        if (dialogue.showsChecklist()) checklist(batch, overlay, dialogue);
        if (dialogue.choosing()) choices(batch, overlay, dialogue);
        else if (dialogue.fullyRevealed(lang)) {
            overlay.queueBlock(hintBlock, 1f);
            if (dialogue.canGoBack()) overlay.queueBlock(backHintBlock, 1f); // #797: the way back, mirrored on the left of the same row
        }
        renderCutouts(batch, dialogue);
    }

    /** The left edge of ingredient {@code row}'s icon. */
    static float itemX(int row) { return ROW_X + row * ROW_STEP; }

    /** The three ingredients under the portraits, or, once paid, the icons that have not flown yet and the words of the payment. */
    private void checklist(Batch batch, Overlay overlay, HealerDialogue dialogue) {
        if (dialogue.paid()) {
            overlay.queueBlock(paidBlock, 1f);
            return; // the cut-outs are drawn by renderCutouts: in their row, carried, or lying where they were put
        }
        for (int i = 0; i < ROWS; i++) {
            batch.setColor(1f, 1f, 1f, held(i) ? 1f : MISSING_ALPHA);
            batch.draw(itemIcon[i], itemX(i), CHECKLIST_Y, ROW_ICON, ROW_ICON);
            overlay.queueBlock(countBlocks[i], 1f);
        }
        batch.setColor(Color.WHITE);
    }

    /**
     * The choices as rows on the right leaf: the arms at the chosen one and an ink line under its words, as on a menu page. Neither
     * mark shows until the choices take an answer ({@link HealerDialogue#choicesReady}).
     */
    private void choices(Batch batch, Overlay overlay, HealerDialogue dialogue) {
        for (int i = 0; i < dialogue.choices().size(); i++) {
            overlay.queueBlock(choiceBlocks[i], 1f);
            if (i != dialogue.selected() || !dialogue.choicesReady()) continue;
            arms.draw(batch, KimeriaArms.LIT, LINE_X + Overlay.SELECTION_ARMS_W / 2f,
                choiceTextTop[i] + (float) Math.floor((choiceHeight[i] - Overlay.SELECTION_ARMS_H) / 2f), 1);
            batch.draw(inkLine, LINE_X + BookPage.ROW_INDENT, choiceTextTop[i] + choiceHeight[i] + CHOICE_UNDERLINE_GAP,
                choiceWidth[i], CHOICE_UNDERLINE);
        }
    }

    /** Whether row {@code i} (bat, mushroom, coins) is held, for the icon's ink. */
    private boolean held(int row) { return row == ROW_BAT ? hasBat : row == ROW_MUSHROOM ? hasMushroom : priceMet; }

    /** The cut-outs on the move, the arrival glint, the elixir's light and the fairy (D132, D318): after the screen, before the text pass. */
    private void renderCutouts(Batch batch, HealerDialogue dialogue) {
        if (elixirGlow > 0f) elixirLight.render(batch, elixirGlow / ELIXIR_GLOW_SECONDS);
        float whole = 1f - MathUtils.clamp(moves.count() > ELIXIR_MOVE ? moves.since(ELIXIR_MOVE) / MELT_SECONDS : 0f, 0f, 1f);
        for (int i = 0; i < moves.count(); i++) {
            if (i == ELIXIR_MOVE && moves.waiting(i)) continue; // it is not brewed yet
            float alpha = i == ELIXIR_MOVE ? 1f : whole;
            if (alpha <= 0f) continue; // gone into the brew
            batch.setColor(1f, 1f, 1f, alpha);
            batch.draw(i == ELIXIR_MOVE ? elixirArt : itemIcon[i], moves.x(i) - ROW_ICON / 2f, moves.y(i) - ROW_ICON / 2f,
                ROW_ICON / 2f, ROW_ICON / 2f, ROW_ICON, ROW_ICON, 1f, 1f, moves.tilt(i));
        }
        batch.setColor(Color.WHITE);
        meltFx.render(batch);
        if (arrivalGlint > 0f)
            batch.draw(glint, Math.round(HEALER_CENTRE_X - GLINT / 2f), Math.round(HEALER_CENTRE_Y - GLINT / 2f), GLINT, GLINT);
        if (fairyStart >= 0f) {
            float lt = dialogue.instantText() ? FAIRY_STILL : dialogue.time() - fairyStart;
            fairyDrawn = lt;
            fairyPosition(lt, fairyPoint);
            fairyLight.carry(fairyPoint.x, fairyPoint.y, FAIRY_GLOW_RADIUS, FAIRY_GLOW_RADIUS);
            fairyLight.render(batch, 1f);
            batch.draw(fairyArt, fairyPoint.x - FAIRY_SIZE / 2f, fairyPoint.y - FAIRY_SIZE / 2f, FAIRY_SIZE / 2f, FAIRY_SIZE / 2f,
                FAIRY_SIZE, FAIRY_SIZE, fairyTurn(lt), 1f, fairyTilt(lt));
        }
    }

    private final Vector2 fairyPoint = new Vector2();
    private float fairyDrawn = -1f;

    /** Where the fairy's centre is {@code lt} seconds into her line: lying at the healer's, carried in hops, then lying at Edgard's. */
    static void fairyPosition(float lt, Vector2 out) {
        float carried = MathUtils.clamp((lt - FAIRY_APPEAR) / FAIRY_FLIGHT, 0f, 1f);
        float hops = carried * FAIRY_HOPS;
        float up = carried > 0f && carried < 1f ? PaperMoves.hop(hops - (int) hops, CARRY_HOP) : 0f; // Y down: a hop subtracts
        out.set(MathUtils.lerp(FAIRY_START_X, FAIRY_HOVER_X, carried), MathUtils.lerp(FAIRY_START_Y, FAIRY_HOVER_Y, carried) - up);
    }

    /** Her tilt: to either side while she is carried, two rocks once she is down, as if still held, then none. */
    static float fairyTilt(float lt) {
        if (lt <= FAIRY_APPEAR || lt >= FAIRY_STILL) return 0f;
        float carried = (lt - FAIRY_APPEAR) / FAIRY_FLIGHT;
        if (carried < 1f) return PaperMoves.lean((int) (carried * FAIRY_HOPS), CARRY_TILT);
        return FAIRY_ROCK * MathUtils.sin(MathUtils.PI2 * (lt - FAIRY_APPEAR - FAIRY_FLIGHT) / FAIRY_ROCK_PERIOD);
    }

    /**
     * Her width: the art faces right; she turns over to the left as she is carried from the healer to Edgard, and back as she is
     * set down beside him.
     */
    static float fairyTurn(float lt) {
        float down = FAIRY_APPEAR + FAIRY_FLIGHT;
        if (lt < down) return PaperMoves.turn(PaperMoves.RIGHT, PaperMoves.LEFT, lt - FAIRY_APPEAR);
        return PaperMoves.turn(PaperMoves.LEFT, PaperMoves.RIGHT, lt - down);
    }

    /** The line that gives the fairy (D132; the tester's quoted line is about the handles, this one introduces her). */
    static boolean fairyLine(HealerDialogue dialogue) {
        return dialogue.kind() == HealerDialogue.Kind.TALE_FAIRY && dialogue.currentLine() == Msg.HEALER_TALE_FAIRY;
    }

    /**
     * Advances this screen's moves and lights by {@code dt}; called by the host once a frame while the dialogue runs (never while
     * paused), after {@link HealerDialogue#update}. Cosmetic: nothing here reads or changes the inventory, the coins or the dialogue.
     * The paid screen's hand-over and the elixir start when it is first seen (after the settled payment, not before); the fairy
     * starts on her line, once the screen is open (so her whole twinkle is seen), and stays for the rest of the dialogue.
     */
    public void update(float dt, HealerDialogue dialogue) {
        if (font == null) return; // the art is fetched by the first render
        float step = Math.min(Math.max(dt, 0f), MAX_STEP);
        if (dialogue != movesFor) beginDialogue(dialogue);
        moves.advance(step);
        meltFx.update(step);
        if (moves.lifted(ELIXIR_MOVE))
            for (int i = 0; i < ROWS; i++) meltFx.melt(laidX(i), LAID_Y, HEALER_CENTRE_X, LAID_Y);
        for (int i = 0; i < ROWS; i++) if (moves.landed(i)) { pendingSound = HANDOVER_SOUND; arrivalGlint = ARRIVAL_GLINT_SECONDS; }
        if (moves.landed(ELIXIR_MOVE)) { pendingSound = ELIXIR_SOUND; elixirGlow = ELIXIR_GLOW_SECONDS; }
        arrivalGlint = Math.max(0f, arrivalGlint - step);
        if (elixirGlow > 0f) {
            elixirGlow = Math.max(0f, elixirGlow - step);
            elixirLight.place(EDGARD_CENTRE_X, LAID_Y, ELIXIR_GLOW_RADIUS, ELIXIR_GLOW_RADIUS);
            elixirLight.update(step);
        }
        if (fairyStart < 0f && fairyLine(dialogue) && dialogue.openProgress() >= 1f) fairyStart = dialogue.time(); // render draws nothing of her while the screen opens: her twinkle starts on the first frame it can be seen
        if (fairyStart >= 0f) fairyLight.update(step);
    }

    static final String HANDOVER_SOUND = "handover", ELIXIR_SOUND = "elixir";

    /** This screen's moves of the cut-outs, for tests: the three ingredients and then the elixir. */
    public PaperMoves moves() { return moves; }

    /** The sparks of the melting ingredients now on screen, for tests. */
    public int meltSparks() { return meltFx == null ? 0 : meltFx.particles().count(); }

    /** The fairy's own light, for tests; null until the first render. */
    SoftGlowFx fairyLight() { return fairyLight; }

    /** Whether the fairy is on screen, for tests. */
    public boolean fairyShown() { return fairyStart >= 0f; }

    /** Her line time at the last frame she was drawn, or -1 if she has not been drawn yet; for tests. */
    float fairyDrawnAt() { return fairyDrawn; }

    /** The sound a set-down cut-out just earned, once; null when none. The host plays it. */
    public String takeSound() {
        String sound = pendingSound;
        pendingSound = null;
        return sound;
    }

    private void beginDialogue(HealerDialogue dialogue) {
        movesFor = dialogue;
        moves.clear();
        elixirLight.clear(); fairyLight.clear(); meltFx.clear();
        fairyStart = -1f; fairyDrawn = -1f; elixirGlow = 0f; arrivalGlint = 0f;
        if (!dialogue.paid() || !dialogue.showsChecklist()) return;
        float late = Math.max(0f, HANDOVER_START[0] - dialogue.time()) - HANDOVER_START[0]; // the beats between the moves stay whole
        for (int i = 0; i < ROWS; i++)
            moves.add(itemX(i) + ROW_ICON / 2f, CHECKLIST_Y + ROW_ICON / 2f, laidX(i), LAID_Y,
                late + HANDOVER_START[i], HANDOVER_SECONDS);
        moves.add(HEALER_CENTRE_X, LAID_Y, EDGARD_CENTRE_X, LAID_Y, late + ELIXIR_START, ELIXIR_SECONDS);
        if (dialogue.instantText()) { moves.finish(); pendingSound = ELIXIR_SOUND; } // no motion with instant text; the state is the same
    }

    /**
     * The silver thread, as far as the opening and the tale have drawn it (#495). While the healer's line ties it, the glint
     * rides its leading end from Edgard's side; once it is whole it carries no light: a plain line has no glint (#800, D195,
     * the speaker is shown by the lit portrait), and the hand-overs are the moves of {@link #renderCutouts}.
     */
    private void thread(Batch batch, float open, HealerDialogue dialogue) {
        float opening = Math.max(0f, Math.min(1f, (open - THREAD_START) / (1f - THREAD_START)));
        float drawn = Math.min(opening, dialogue.threadTied());
        if (drawn <= 0f) return;
        float width = drawn < 1f ? Math.max(1f, Math.round(THREAD_SPAN * drawn)) : THREAD_SPAN; // it draws in from Edgard towards the healer
        strand(batch, threadLeft, THREAD_FROM, Math.min(width, THREAD_HALF));
        if (width > THREAD_HALF) strand(batch, threadRight, THREAD_FROM + THREAD_HALF, width - THREAD_HALF);
        if (drawn < 1f && opening >= 1f) glint(batch, THREAD_FROM + width); // tying, not opening
    }

    /** The first {@code width} px of one end of the strand: the left part of its region, the same UVs as draw(region). */
    private void strand(Batch batch, TextureRegion end, float x, float width) {
        if (width >= THREAD_HALF) {
            batch.draw(end, x, THREAD_Y, THREAD_HALF, THREAD_H);
            return;
        }
        float u2 = end.getU() + (end.getU2() - end.getU()) * width / THREAD_HALF;
        batch.draw(end.getTexture(), x, THREAD_Y, width, THREAD_H, end.getU(), end.getV2(), u2, end.getV());
    }

    /** The glint centred on the thread at screen x, on whole pixels. */
    private void glint(Batch batch, float x) {
        batch.draw(glint, Math.round(x - GLINT / 2f), Math.round(threadY(x) - GLINT / 2f), GLINT, GLINT);
    }

    private void portrait(Batch batch, TextureRegion image, float windowX, boolean lit) {
        batch.setColor(lit ? Color.WHITE : LISTENER);
        // Fit the whole canvas, including non-square replacements.
        float scale = Math.min(PORTRAIT / image.getRegionWidth(), PORTRAIT / image.getRegionHeight());
        float width = image.getRegionWidth() * scale, height = image.getRegionHeight() * scale;
        batch.draw(image, windowX + PORTRAIT_INSET + (PORTRAIT - width) / 2f,
            WINDOW_Y + PORTRAIT_INSET + (PORTRAIT - height) / 2f, width, height);
        batch.setColor(Color.WHITE);
    }

    /** Rebuilds the text blocks whose source changed: an event (a new line, a dialogue, a language), not a frame. */
    private void rebuildBlocks(Overlay overlay, HealerDialogue dialogue, Language lang, Level level, ArtifactInventory inventory) {
        boolean languageChanged = lang != blockLanguage;
        if (languageChanged || dialogue != blockDialogue || dialogue.choices() != blockChoices) {
            name(edgardName, overlay, Msg.EDGARD.t(lang), EDGARD_WINDOW_X);
            name(healerName, overlay, Msg.HEALER.t(lang), HEALER_WINDOW_X);
            layout.setText(font, Msg.HEALER_HINT.t(lang), HINT, HINT_W, Align.right, false);
            hintBlock.setText(layout, HINT_NEXT_RIGHT - HINT_W, overlay.textY(HINT_Y));
            layout.setText(font, Msg.HEALER_HINT_BACK.t(lang), HINT, HINT_W, Align.left, false);
            backHintBlock.setText(layout, HINT_BACK_X, overlay.textY(HINT_Y));
            blockChoices = dialogue.choices();
            buildChoices(overlay, blockChoices, lang, level.fireballPrice());
            namesLit = -1;
            blockLine = null; // a new dialogue rebuilds its line even when it opens on the same Msg
            if (dialogue.showsChecklist()) buildChecklist(overlay, dialogue, lang, level, inventory);
            blockDialogue = dialogue;
        }
        if (languageChanged || dialogue.currentLine() != blockLine || dialogue.page() != blockPage) {
            String text = dialogue.completeText(lang);
            int start = dialogue.pageStart(lang);
            layout.setText(font, text, start, dialogue.pageEnd(lang), BookPage.INK, LINE_W, Align.left, true, null);
            lineBlock.setText(layout, LINE_X, overlay.textY(LINE_TOP));
            mapGlyphs(layout, text, start, lineGlyphSource);
            blockLine = dialogue.currentLine();
            blockPage = dialogue.page();
        }
        boolean lit = dialogue.edgardSpeaking();
        if ((lit ? 1 : 0) != namesLit) {
            edgardName.setColors(lit ? BookPage.INK : BookPage.QUIET);
            healerName.setColors(lit ? BookPage.QUIET : BookPage.INK);
            namesLit = lit ? 1 : 0;
        }
        blockLanguage = lang;
    }

    /** The choices' words, each centred in its row. */
    /** The choices the last built block holds (what the rows on screen say), for the tests. */
    List<HealerDialogue.Choice> builtChoices() { return blockChoices; }

    /** Where the text of built row {@code index} starts, from the top of the screen, for the tests. */
    float builtChoiceTextTop(int index) { return choiceTextTop[index]; }

    private void buildChoices(Overlay overlay, List<HealerDialogue.Choice> choices, Language lang, int fireballPrice) {
        for (int i = 0; i < choices.size(); i++) {
            layout.setText(font, choiceText(choices.get(i), lang, fireballPrice), BookPage.INK, CHOICE_TEXT_W, Align.left, true);
            choiceWidth[i] = (float) Math.ceil(layout.width);
            choiceHeight[i] = (layout.runs.size - 1) * FontSizes.LARGE_LINE + LARGE_CAP;
            choiceTextTop[i] = choiceTop(i, choices.size()) + (float) Math.floor((rowStep(choices.size()) - choiceHeight[i]) / 2f);
            choiceBlocks[i].setText(layout, LINE_X + BookPage.ROW_INDENT, overlay.textY(choiceTextTop[i]));
        }
    }

    private void buildChecklist(Overlay overlay, HealerDialogue dialogue, Language lang, Level level, ArtifactInventory inventory) {
        hasBat = inventory.hasIngredient(ItemType.BAT);
        hasMushroom = inventory.hasIngredient(ItemType.MUSHROOM);
        coinPrice = level.coinPrice();
        coinsHeld = level.coinsHeld();
        priceMet = level.priceMet();
        if (dialogue.paid()) {
            layout.setText(font, Msg.PAID.t(lang), BookPage.INK, BookPage.WIDTH, Align.center, true);
            paidBlock.setText(layout, BookPage.LEFT, overlay.textY(PAID_TOP));
            return;
        }
        for (int i = 0; i < ROWS; i++) {
            layout.setText(font, countText(i, hasBat, hasMushroom, coinsHeld, coinPrice), BookPage.INK, COUNT_W, Align.center, false);
            countBlocks[i].setText(layout, itemX(i) + (ROW_ICON - COUNT_W) / 2f, overlay.textY(COUNT_TOP));
        }
    }

    /** How many of row {@code row}'s ingredient Edgard holds, of how many the healer asks. */
    public static String countText(int row, boolean bat, boolean mushroom, int held, int price) {
        return switch (row) {
            case ROW_BAT -> bat ? "1/1" : "0/1";
            case ROW_MUSHROOM -> mushroom ? "1/1" : "0/1";
            default -> held + "/" + price;
        };
    }

    /** A name centred under its window. */
    private void name(BitmapFontCache block, Overlay overlay, String text, float windowX) {
        layout.setText(labelFont, text, BookPage.INK, WINDOW, Align.center, false);
        block.setText(layout, windowX, overlay.textY(NAME_TOP));
    }

    /** A name's prebuilt block, for tests. */
    BitmapFontCache nameBlock(boolean edgardName) { return edgardName ? this.edgardName : healerName; }

    /** The spoken line's prebuilt block, for tests. */
    BitmapFontCache lineBlock() { return lineBlock; }

    /** A choice's words; the fireballs' carry their price in coins (D304), built when the choices are, never per frame. */
    public static String choiceText(HealerDialogue.Choice choice, Language lang, int fireballPrice) {
        String label = choiceLabel(choice).t(lang);
        return choice == HealerDialogue.Choice.FIREBALLS ? label + ": " + fireballPrice : label;
    }

    private static Msg choiceLabel(HealerDialogue.Choice choice) {
        return switch (choice) {
            case RETURN -> Msg.HEALER_RETURN;
            case BREW -> Msg.HEALER_BREW;
            case FIREBALLS -> Msg.HEALER_BUY_FIREBALLS;
            case FIGHT -> Msg.HEALER_FIGHT;
            case GATHER -> Msg.HEALER_RETRY_GO_BACK;
            case FIGHT_ON -> Msg.HEALER_RETRY_FIGHT_ON;
            case CONTINUE -> throw new IllegalStateException("Continuation has no choice button");
        };
    }

    /**
     * For each laid-out glyph of {@code layout}, the index of its source character counted from {@code start} of {@code text},
     * the page that was laid out: wrapping drops the spaces at line breaks, so the typewriter's letter count maps to a glyph
     * count through this table (built when the page changes, read per frame). Every glyph is mapped; {@code out} grows if a page
     * is longer than its room. A glyph that is not in the text (a layout of another string, a substituted glyph) fails loudly
     * instead of hiding the rest of the page.
     */
    static void mapGlyphs(GlyphLayout layout, String text, int start, IntArray out) {
        out.clear();
        int source = start;
        for (int r = 0; r < layout.runs.size; r++) {
            GlyphLayout.GlyphRun run = layout.runs.get(r);
            for (int g = 0; g < run.glyphs.size; g++) {
                char id = (char) run.glyphs.get(g).id;
                while (source < text.length() && text.charAt(source) != id) source++;
                if (source >= text.length()) throw new IllegalStateException("Glyph '" + id + "' is not in the line: " + text);
                out.add(source++ - start);
            }
        }
    }

    /** How many glyphs of a mapped line show when {@code characters} letters of its source are revealed. */
    static int glyphsFor(IntArray map, int characters) {
        int shown = 0;
        while (shown < map.size && map.get(shown) < characters) shown++;
        return shown;
    }

    private int glyphsFor(int characters) {
        return glyphsFor(lineGlyphSource, characters);
    }

    private void load() {
        if (font != null) return;
        book = new IntroBook(assets);
        arms = new KimeriaArms(assets);
        inkLine = assets.region(BookPage.INK_LINE, 0, 0, BookPage.INK_LINE_WIDTH, BookPage.UNDERLINE);
        windowLit = new Patch(assets, UI + "window.png", 0, WINDOW_ART, WINDOW_ART, WINDOW_INSET, WINDOW_INSET);
        windowDim = new Patch(assets, UI + "window.png", WINDOW_ART, WINDOW_ART, WINDOW_ART, WINDOW_INSET, WINDOW_INSET);
        threadLeft = assets.region(UI + "thread.png", 0, 0, THREAD_HALF, THREAD_H);
        threadRight = assets.region(UI + "thread.png", THREAD_ART_END - THREAD_HALF, 0, THREAD_HALF, THREAD_H);
        glint = assets.region(UI + "glint.png", 0, 0, GLINT, GLINT);
        fairyLight = new SoftGlowFx(SoftGlowFx.FAIRY_SELF, FAIRY_SEED);
        elixirLight = new SoftGlowFx(ELIXIR_LIGHT, ELIXIR_SEED);
        meltFx = new MeltFx(MELT_SEED);
        fairyArt = assets.region(FAIRY_ART, Texture.TextureFilter.Linear);
        assets.region(ITEMS_ART, Texture.TextureFilter.Linear); // the filter is the whole sheet's
        for (int i = 0; i < ROWS; i++) itemIcon[i] = cutout(i);
        elixirArt = cutout(ELIXIR_MOVE);
        syncText();
    }

    private TextureRegion cutout(int cell) { return assets.region(ITEMS_ART, cell * CUTOUT_STEP, 0, CUTOUT_CELL, CUTOUT_CELL); }

    /** Takes the dialogue's two fonts and builds the text blocks for them, once, with the art. */
    private void syncText() {
        font = assets.font(FontSizes.DIALOGUE);
        labelFont = assets.font(FontSizes.LABEL);
        blockLanguage = null; blockDialogue = null; blockLine = null;
        namesLit = -1;
        boolean integer = font.usesIntegerPositions();
        lineBlock = new BitmapFontCache(font, integer);
        edgardName = new BitmapFontCache(labelFont, integer);
        healerName = new BitmapFontCache(labelFont, integer);
        paidBlock = new BitmapFontCache(font, integer);
        for (int i = 0; i < ROWS; i++) countBlocks[i] = new BitmapFontCache(font, integer);
        hintBlock = new BitmapFontCache(font, integer);
        backHintBlock = new BitmapFontCache(font, integer);
        for (int i = 0; i < MAX_CHOICES; i++) choiceBlocks[i] = new BitmapFontCache(font, integer);
    }

    /**
     * A nine-patch from one frame of an authored strip, drawn through the Y-down camera: nine regions cut once, each
     * flipped by {@link Assets#region(String, float, float, float, float)}; the corners keep their size, the edges and
     * the middle stretch. A frame whose height equals its two insets is a three-patch.
     */
    static final class Patch {
        private static final int SIDE = 3; // left/middle/right, top/middle/bottom
        private final TextureRegion[] parts = new TextureRegion[SIDE * SIDE];
        private final float insetX, insetY, middleW, middleH;

        Patch(Assets assets, String path, float frameX, float w, float h, float insetX, float insetY) {
            this.insetX = insetX; this.insetY = insetY;
            middleW = w - insetX * 2f; middleH = h - insetY * 2f;
            float[] xs = {0, insetX, w - insetX}, ws = {insetX, middleW, insetX};
            float[] ys = {0, insetY, h - insetY}, hs = {insetY, middleH, insetY};
            for (int row = 0; row < SIDE; row++) for (int col = 0; col < SIDE; col++)
                parts[row * SIDE + col] = hs[row] > 0 && ws[col] > 0
                    ? assets.region(path, frameX + xs[col], ys[row], ws[col], hs[row]) : null;
        }

        void draw(Batch batch, float x, float y, float w, float h) {
            float midW = Math.max(0f, w - insetX * 2f), midH = Math.max(0f, h - insetY * 2f);
            float top = Math.min(insetY, h / 2f), side = Math.min(insetX, w / 2f);
            for (int row = 0; row < SIDE; row++) {
                float py = row == 0 ? y : row == 1 ? y + top : y + h - top;
                float ph = row == 1 ? midH : top;
                if (ph <= 0f) continue;
                for (int col = 0; col < SIDE; col++) {
                    TextureRegion part = parts[row * SIDE + col];
                    if (part == null) continue;
                    float px = col == 0 ? x : col == 1 ? x + side : x + w - side;
                    float pw = col == 1 ? midW : side;
                    if (pw > 0f) batch.draw(part, px, py, pw, ph);
                }
            }
        }
    }
}
