package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.BitmapFontCache;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.HdpiUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.FloatArray;
import com.badlogic.gdx.utils.IntArray;
import com.badlogic.gdx.utils.ObjectMap;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.effects.Shaders;

/**
 * Immediate-mode UI for the menu/pause/game-over screens (Dart drew these as
 * Flutter widgets via Flame's overlay system, Rust as a {@code bevy_ui} node
 * tree; here they're plain draws + hit-tests, to avoid a Scene2D skin for a
 * handful of simple screens).
 *
 * <p>A menu frame allocates nothing (#464): a string is laid out the first time it is shown and the layout is kept, and the
 * queued draws live in reused arrays. The kept layouts assume the menu's strings come from a fixed set (the catalogs and
 * the labels built from them, and the story paragraphs prebuilt blocks measure); the one changing string, the FPS
 * counter, has a single layout of its own.
 *
 * <p>Panels/buttons are solid-colour quads, drawn immediately through the
 * shared Y-down screen projection. Text is different: a {@link BitmapFont}'s
 * glyph quads are built from UVs baked into each {@code Glyph} at generation
 * time, not from its page {@code TextureRegion} -- flipping that region (the
 * trick used everywhere else for the Y-down camera) has no effect on it. So
 * every text draw is instead queued and flushed once, at the very end of a
 * frame's UI pass (see {@link #flushText}), through a plain Y-up projection
 * sized to the same logical resolution, where an unmodified font is correct
 * by construction. Queuing (rather than switching the projection back and
 * forth per element like the background quads do) avoids the repeated
 * {@code SpriteBatch} flushes that come with each projection swap.
 */
public class Overlay {
    public static final float BUTTON_W = 220f, BUTTON_H = 40f, BUTTON_GAP = 8f;
    /**
     * #415: the selected button is marked by the Kimeria arms (24x36, native), one on each side, outside the gold frame
     * (3 px) with a 6 px gap, centred on the button's row. {@link #MAX_BUTTONS_W} keeps both inside the 640 px screen with an
     * 8 px margin: 640 - 2 * (8 + 3 + 6 + 24) = 558.
     */
    public static final float SELECTED_FRAME = 3f, SELECTION_ARMS_GAP = 6f;
    /** The thin border of an unselected button. */
    private static final float IDLE_FRAME = 1f;
    public static final float SELECTION_ARMS_W = KimeriaArms.WIDTH, SELECTION_ARMS_H = KimeriaArms.HEIGHT;
    public static final float SCREEN_MARGIN = 8f;
    public static final float MAX_BUTTONS_W = 640f - 2f * (SCREEN_MARGIN + SELECTED_FRAME + SELECTION_ARMS_GAP + SELECTION_ARMS_W);

    private static final Color IDLE_BORDER = new Color(0.45f, 0.45f, 0.52f, 1f);
    private static final Color IDLE_FILL = new Color(0.10f, 0.10f, 0.14f, 0.92f);
    private static final Color HOVER_FILL = new Color(0.27f, 0.27f, 0.36f, 0.96f);
    private static final Color SELECTED_BORDER = new Color(1f, 0.82f, 0.3f, 1f);
    /** The key list under the book and the intro's skip hint. */
    public static final Color HINT_GREY = new Color(0.8f, 0.8f, 0.8f, 1f);
    /** Space the menu hint leaves at the two sides of the screen together. */
    private static final float HINT_SIDE_ROOM = 32f;
    /** Padding of the widest label inside its button, both sides together. */
    private static final float LABEL_PADDING = 48f;
    /** The "new" mark of a row (#777, D199): the lore page's authored 16 px frame, drawn natively, its right edge 4 px in from the button's, inside the 24 px of label padding. */
    static final int NEW_MARK_SIZE = 16;
    static final float NEW_MARK_INSET = 4f;
    private com.badlogic.gdx.graphics.g2d.TextureRegion newMark;

    /**
     * D137 (#491): the bottom of the menu hint's text stays this far above the screen's bottom edge (it was 6 units, hard against it: 3.7 CSS
     * pixels on a 390 px portrait phone). 12 units is 7 CSS pixels there and 12 at one pixel per unit; the About page's buttons end
     * 9 units above the hint's top, so it cannot go much higher.
     */
    public static final float HINT_BOTTOM_MARGIN = 12f;

    private final Assets assets;
    private final BitmapFont titleFont;
    /** The body text and the label text (the menu hint, the top-right counter), one size (D185). */
    private final BitmapFont bodyFont, hintFont;
    private final BitmapFont buttonFont;
    /** The story font of the intro book (D133) and its dark ink on the parchment leaves. */
    private final BitmapFont storyFont;
    private static final Color STORY_INK = new Color(0x2a / 255f, 0x1a / 255f, 0x10 / 255f, 1f);
    /** The arms beside the selected button (#415): frame {@link KimeriaArms#LIT} at scale 1; the game's one shared instance. */
    private final KimeriaArms arms;
    private TextureRegion inkLine;
    private final Matrix4 textProjection;
    private final float logicalHeight;
    /** Text draws queued in one frame without the arrays growing: a title, a body, eight buttons, the hint and the counter. */
    private static final int TEXT_QUEUE_CAPACITY = 24;
    /** The queued text draws, as parallel arrays: the font, its layout and the Y-up position (x, y pairs). */
    private final Array<BitmapFont> textFonts = new Array<>(TEXT_QUEUE_CAPACITY);
    private final Array<GlyphLayout> textLayouts = new Array<>(TEXT_QUEUE_CAPACITY);
    private final FloatArray textPositions = new FloatArray(2 * TEXT_QUEUE_CAPACITY);
    /** Kept one-line layouts by string, per font; white, as {@code BitmapFont.draw} takes the colour baked into a layout. */
    private final ObjectMap<String, GlyphLayout> titleLayouts = new ObjectMap<>(), buttonLayouts = new ObjectMap<>();
    /** Kept wrapped, centred layouts by string. */
    private final ObjectMap<String, Wrapped> bodyLayouts = new ObjectMap<>(), hintLayouts = new ObjectMap<>();
    private final ObjectMap<String, Wrapped> bookHintLayouts = new ObjectMap<>();
    /** The kept layouts of the book's pages: ink text from the left, from the right (a setting's value), centred, and headings. */
    private final ObjectMap<String, Wrapped> pageLeft = new ObjectMap<>(), pageRight = new ObjectMap<>(), pageCentre = new ObjectMap<>(),
        pageHeadings = new ObjectMap<>();
    /** The kept layouts of a menu row on a page: its name, and a setting's value at the right. */
    private final ObjectMap<String, Wrapped> rowNames = new ObjectMap<>(), rowValues = new ObjectMap<>();
    /** Where the rows of the page being drawn stand, by item index ({@link #layoutRows}); more than any menu has. */
    private static final int MAX_ROWS = 12;
    private final float[] rowLefts = new float[MAX_ROWS], rowTops = new float[MAX_ROWS], rowBoxes = new float[MAX_ROWS],
        rowSlots = new float[MAX_ROWS];
    private final int[] rowLineCounts = new int[MAX_ROWS];
    /** The one layout of {@link #topRight}, laid out again only when its string or the font changes. */
    private final GlyphLayout topRightLayout = new GlyphLayout();
    private String topRightText;
    /** The one layout of {@link #topCenter}, laid out again only when its string changes. */
    private final GlyphLayout topCenterLayout = new GlyphLayout();
    private String topCenterText;
    /**
     * Text blocks queued in one frame without the array growing. The dialogue screen queues 8 at most (two names, the line,
     * the checklist, two choices, two markers); 16 leaves room for #341's line and #338's fairy without an allocation (D78).
     */
    private static final int BLOCK_QUEUE_CAPACITY = 16;
    /** Prebuilt text blocks ({@link #textBlock}) drawn after the queued text; queuing one allocates nothing. */
    private final Array<BitmapFontCache> blockQueue = new Array<>(false, BLOCK_QUEUE_CAPACITY);
    /** Per queued block, how many glyphs to draw ({@link #ALL_GLYPHS} for all); a typewriter reveal draws a prefix. */
    private final IntArray blockGlyphs = new IntArray(false, BLOCK_QUEUE_CAPACITY);
    private static final int ALL_GLYPHS = -1;
    private final Matrix4 savedProjection = new Matrix4(), squeezedProjection = new Matrix4();
    /** The picture's projection, and the same squeezed to the leaf in flight ({@link #turnPages}). */
    private final Matrix4 pageProjection = new Matrix4(), leafProjection = new Matrix4();
    private Viewport viewport;
    private final Vector2 lastMouse = new Vector2();
    private boolean hasLastMouse;

    /**
     * @param arms the game's shared {@link KimeriaArms} (cut once at load), drawn beside the selected menu button. A test
     *             that never draws a button list may pass null.
     */
    public Overlay(Assets assets, float logicalWidth, float logicalHeight, KimeriaArms arms) {
        this.assets = assets;
        titleFont = assets.font(FontSizes.TITLE);
        buttonFont = assets.font(FontSizes.BUTTON);
        storyFont = assets.font(FontSizes.STORY);
        bodyFont = assets.font(FontSizes.BODY);
        hintFont = assets.font(FontSizes.LABEL);
        this.arms = arms;
        this.logicalHeight = logicalHeight;

        OrthographicCamera textCamera = new OrthographicCamera();
        textCamera.setToOrtho(false, logicalWidth, logicalHeight); // standard Y-up
        textCamera.update();
        textProjection = textCamera.combined.cpy();
    }

    /** A wrapped layout with what it was laid out for, so a caller asking for another width or colour gets a new one. */
    private static final class Wrapped {
        final GlyphLayout layout;
        final float width;
        final int color;

        Wrapped(BitmapFont font, String text, Color color, float width, int align) {
            layout = new GlyphLayout(font, text, color, width, align, true);
            this.width = width;
            this.color = color.toIntBits();
        }
    }

    private static GlyphLayout wrapped(ObjectMap<String, Wrapped> kept, BitmapFont font, String text, Color color, float width) {
        return wrapped(kept, font, text, color, width, Align.center);
    }

    /** A map holds one alignment: {@code align} is not part of what makes a kept layout stale. */
    private static GlyphLayout wrapped(ObjectMap<String, Wrapped> kept, BitmapFont font, String text, Color color, float width, int align) {
        Wrapped entry = kept.get(text);
        if (entry == null || entry.width != width || entry.color != color.toIntBits()) {
            entry = new Wrapped(font, text, color, width, align);
            kept.put(text, entry);
        }
        return entry.layout;
    }

    private static GlyphLayout line(ObjectMap<String, GlyphLayout> kept, BitmapFont font, String text) {
        GlyphLayout layout = kept.get(text);
        if (layout == null) {
            layout = new GlyphLayout(font, text, Color.WHITE, 0f, Align.left, false);
            kept.put(text, layout);
        }
        return layout;
    }

    /** Converts "distance from the top" (this class's convention) to the Y-up text camera's y. */
    private float toTextY(float fromTop) {
        return logicalHeight - fromTop;
    }

    /** {@link #toTextY} for views that build their own {@link BitmapFontCache} blocks (the dialogue screen). */
    public float textY(float fromTop) {
        return toTextY(fromTop);
    }

    /** How many prebuilt text blocks are queued for this frame (tests: a torn leaf of the tale's book queues its number only). */
    int queuedBlocks() { return blockQueue.size; }
    /** The {@code i}th block queued this frame (tests). */
    BitmapFontCache queuedBlock(int i) { return blockQueue.get(i); }

    /** Call once before any other method each frame the overlay is drawn. */
    public void beginFrame() {
        clearText();
        blockQueue.clear();
        blockGlyphs.clear();
    }

    /** Call once, after every other call this frame, to actually draw the queued text. */
    public void flushText(Batch batch) {
        flushText(batch, 1f);
    }

    /** The same with the text squeezed towards the book's spine by {@code across}: the words of the leaf in flight ({@link BookPage#squeeze}). */
    public void flushText(Batch batch, float across) {
        if (textLayouts.size == 0 && blockQueue.size == 0) return;
        savedProjection.set(batch.getProjectionMatrix());
        if (across == 1f) batch.setProjectionMatrix(textProjection);
        else {
            BookPage.squeeze(squeezedProjection.set(textProjection), across);
            batch.setProjectionMatrix(squeezedProjection);
        }
        for (int i = 0; i < textLayouts.size; i++) {
            textFonts.get(i).draw(batch, textLayouts.get(i), textPositions.get(2 * i), textPositions.get(2 * i + 1));
        }
        for (int i = 0; i < blockQueue.size; i++) {
            int glyphs = blockGlyphs.get(i);
            if (glyphs == ALL_GLYPHS) blockQueue.get(i).draw(batch);
            else blockQueue.get(i).draw(batch, 0, glyphs);
        }
        batch.setProjectionMatrix(savedProjection);
        clearText();
        blockQueue.clear();
        blockGlyphs.clear();
    }

    /** What is written and drawn on a spread of the book, for {@link #turnPages}. */
    public interface SpreadArt {
        /** Draws and queues everything on {@code spread}; {@code shade} is 1 on a page that lies, less on the leaf in flight. */
        void draw(Batch batch, Overlay overlay, int spread, float shade);
    }

    /** Where the picture lies in the window, which {@link #turnPages} clips by; without one (tests) it draws unclipped. */
    public void setViewport(Viewport viewport) { this.viewport = viewport; }

    /**
     * A leaf turns as in a book (the author, 2026-12-10, D217), drawn over the open book: its front carries the right half of the
     * {@code earlier} spread and its back the left half of the {@code later} one, squeezed with the leaf; a page it has not reached
     * keeps the old words, and new ones show only where it has passed. A turn back is the same with {@code flight} running from 1 to 0.
     * A null {@code book} writes the words only: the leaf itself is already in the picture under them.
     */
    public void turnPages(Batch batch, IntroBook book, float flight, int earlier, int later, SpreadArt art) {
        float width = IntroBook.leafWidth(flight);
        boolean lifting = IntroBook.lifting(flight);
        float leafLeft = lifting ? IntroBook.SPINE_X : IntroBook.SPINE_X - width, leafRight = leafLeft + width;
        drawPart(batch, art, earlier, 0f, leafLeft, 1f, 1f);
        drawPart(batch, art, later, leafRight, IntroBook.SCREEN_WIDTH, 1f, 1f);
        if (book != null) book.drawLeafInFlight(batch, flight);
        drawPart(batch, art, lifting ? earlier : later, leafLeft, leafRight, width / IntroBook.LEAF_WIDTH, IntroBook.shade(flight));
    }

    /** The part of {@code spread} between two columns of the screen, squeezed towards the spine by {@code across}. */
    private void drawPart(Batch batch, SpreadArt art, int spread, float left, float right, float across, float shade) {
        if (right - left < 1f) return;
        batch.flush();
        if (viewport != null) {
            float scale = viewport.getScreenWidth() / (float) IntroBook.SCREEN_WIDTH;
            int x = viewport.getScreenX() + Math.round(left * scale), end = viewport.getScreenX() + Math.round(right * scale);
            Gdx.gl.glEnable(GL20.GL_SCISSOR_TEST);
            HdpiUtils.glScissor(x, viewport.getScreenY(), end - x, viewport.getScreenHeight());
        }
        pageProjection.set(batch.getProjectionMatrix());
        if (across != 1f) {
            BookPage.squeeze(leafProjection.set(pageProjection), across);
            batch.setProjectionMatrix(leafProjection);
        }
        art.draw(batch, this, spread, shade);
        flushText(batch, across);
        batch.flush();
        if (viewport != null) Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST);
        if (across != 1f) batch.setProjectionMatrix(pageProjection);
    }

    private void clearText() {
        textFonts.clear();
        textLayouts.clear();
        textPositions.clear();
    }

    /** Queues one text draw with its left edge at {@code x} and its first line's top {@code fromTop} px below the screen's. */
    private void queueText(BitmapFont font, GlyphLayout layout, float x, float fromTop) {
        textFonts.add(font);
        textLayouts.add(layout);
        textPositions.add(x, toTextY(fromTop));
    }

    public void panel(Batch batch, float x, float y, float w, float h, float alpha) {
        batch.setColor(0f, 0f, 0f, alpha);
        batch.draw(Shaders.whiteQuad(), x, y, w, h);
        batch.setColor(Color.WHITE);
    }

    public void title(String text, float centerX, float yFromTop) {
        GlyphLayout layout = line(titleLayouts, titleFont, text);
        queueText(titleFont, layout, centerX - layout.width / 2f, yFromTop);
    }

    public void body(String text, float centerX, float yFromTop, float wrapWidth) {
        body(text, centerX, yFromTop, wrapWidth, Color.WHITE);
    }

    public void body(String text, float centerX, float yFromTop, float wrapWidth, Color color) {
        queueText(bodyFont, wrapped(bodyLayouts, bodyFont, text, color, wrapWidth), centerX - wrapWidth / 2f, yFromTop);
    }

    /**
     * Lays {@code text} out once in the body font, wrapped at {@code wrapWidth} and aligned {@code align} ({@link Align}) in
     * {@code color}, into a cache for {@link #queueBlock(BitmapFontCache, float)}. {@code leftX} is the left edge of the
     * wrap box and {@code yFromTop} the top of the first line (the Controls table, D135).
     */
    public BitmapFontCache textBlock(String text, float leftX, float yFromTop, float wrapWidth, int align, Color color) {
        GlyphLayout layout = new GlyphLayout(bodyFont, text, color, wrapWidth, align, true);
        BitmapFontCache block = new BitmapFontCache(bodyFont, bodyFont.usesIntegerPositions());
        block.setText(layout, leftX, toTextY(yFromTop));
        return block;
    }

    /** Number of lines {@code text} wraps to at {@code wrapWidth} in the body font, for layout math. */
    public int bodyLines(String text, float wrapWidth) {
        return new GlyphLayout(bodyFont, text, Color.WHITE, wrapWidth, Align.left, true).runs.size;
    }

    /** Queues a prebuilt block at {@code alpha}; allocation free, nothing is drawn for an alpha of zero. */
    public void queueBlock(BitmapFontCache block, float alpha) {
        if (alpha <= 0f) return;
        block.setAlphas(alpha);
        blockQueue.add(block);
        blockGlyphs.add(ALL_GLYPHS);
    }

    /**
     * Queues the first {@code glyphs} glyphs of a prebuilt block as they are (colours untouched); allocation free. The dialogue
     * screen builds its blocks when a line, a name or a label changes and reveals a line through the glyph count.
     */
    public void queueBlock(BitmapFontCache block, int glyphs) {
        if (glyphs <= 0) return;
        blockQueue.add(block);
        blockGlyphs.add(glyphs);
    }

    /**
     * Lays {@code text} out once in the small label font, grey and right-aligned at {@code rightX}, into a cache for
     * {@link #queueBlock(BitmapFontCache, float)} (the intro's skip hint, D118). {@code yFromTop} is the top of the line.
     */
    public BitmapFontCache hintBlock(String text, float rightX, float yFromTop) {
        GlyphLayout layout = new GlyphLayout(hintFont, text, HINT_GREY, 0f, Align.right, false);
        BitmapFontCache block = new BitmapFontCache(hintFont, hintFont.usesIntegerPositions());
        block.setText(layout, rightX, toTextY(yFromTop));
        return block;
    }

    /**
     * A prebuilt block of the intro book (D133): the story font, dark ink and left-aligned lines, the column's left edge
     * at {@code leftX}. Draw it with {@link #queueBlock(BitmapFontCache, float)}.
     */
    public BitmapFontCache storyBlock(String text, float leftX, float yFromTop, float wrapWidth) {
        GlyphLayout layout = new GlyphLayout(storyFont, text, STORY_INK, wrapWidth, Align.left, true);
        BitmapFontCache block = new BitmapFontCache(storyFont, storyFont.usesIntegerPositions());
        block.setText(layout, leftX, toTextY(yFromTop));
        return block;
    }

    /** Height (px) that {@code text} will wrap to at {@code wrapWidth} in the story font, for the book's layout math. */
    public float storyHeight(String text, float wrapWidth) {
        return new GlyphLayout(storyFont, text, Color.WHITE, wrapWidth, Align.left, true).height;
    }

    /**
     * The page number of leaf {@code leaf} of the book (0 is the first, #920, D215), cut once: "n / count" in the small size, in the
     * outer corner of its side, in the story ink on a held leaf and in the pale one on a {@code torn} leaf. The three pieces are placed
     * one by one, as the font's own space would split them too far apart. Draw it with {@link #queueBlock(BitmapFontCache, float)}.
     */
    public BitmapFontCache pageNumberBlock(int leaf, boolean torn) {
        Color ink = torn ? IntroBook.TORN_NUMBER_INK : STORY_INK;
        GlyphLayout number = new GlyphLayout(hintFont, Integer.toString(leaf + 1), ink, 0f, Align.left, false),
            slash = new GlyphLayout(hintFont, "/", ink, 0f, Align.left, false),
            count = new GlyphLayout(hintFont, Integer.toString(TaleSpreads.bookLeafCount()), ink, 0f, Align.left, false);
        float width = number.width + slash.width + count.width + 2f * IntroBook.NUMBER_SLASH_GAP;
        float x = IntroBook.isRight(leaf) ? IntroBook.NUMBER_RIGHT - width : IntroBook.NUMBER_LEFT;
        float y = toTextY(IntroBook.NUMBER_TOP);
        BitmapFontCache block = new BitmapFontCache(hintFont, hintFont.usesIntegerPositions());
        block.addText(number, x, y);
        x += number.width + IntroBook.NUMBER_SLASH_GAP;
        block.addText(slash, x, y);
        block.addText(count, x + slash.width + IntroBook.NUMBER_SLASH_GAP, y);
        return block;
    }

    public void hint(String text, float centerX, float yFromTop) {
        hint(text, centerX, yFromTop, Color.WHITE);
    }

    /** As above in {@code color}: grey under the book. Each colour keeps its own layouts, so measuring in white costs nothing. */
    public void hint(String text, float centerX, float yFromTop, Color color) {
        float width = centerX * 2f - HINT_SIDE_ROOM;
        GlyphLayout layout = wrapped(color == Color.WHITE ? hintLayouts : bookHintLayouts, hintFont, text, color, width);
        queueText(hintFont, layout, centerX - width / 2f, hintTop(yFromTop, layout.height, logicalHeight));
    }

    /** Height (px) the hint {@code text} wraps to when centred on {@code centerX}, for a caller that places it by its bottom edge (the menus' key list, #902). */
    public float hintHeight(String text, float centerX) {
        return wrapped(hintLayouts, hintFont, text, Color.WHITE, centerX * 2f - HINT_SIDE_ROOM).height;
    }

    /** Where the hint's first line starts: {@code requestedTop}, but never so low that the bottom of its text is nearer than {@link #HINT_BOTTOM_MARGIN} to the bottom edge. */
    public static float hintTop(float requestedTop, float textHeight, float screenHeight) {
        return Math.min(requestedTop, screenHeight - HINT_BOTTOM_MARGIN - textHeight);
    }

    /**
     * Right-aligned so a growing/shrinking string (a live FPS counter) doesn't drift across the screen. One string a frame:
     * all calls share one layout.
     */
    public void topRight(String text, float rightX, float yFromTop) {
        if (!text.equals(topRightText)) {
            topRightText = text;
            topRightLayout.setText(hintFont, text, Color.WHITE, 0f, Align.left, false);
        }
        queueText(hintFont, topRightLayout, rightX - topRightLayout.width, yFromTop);
    }

    /** Centred on {@code centerX}; one string a frame like {@link #topRight} (its own layout, so both may be drawn in one frame). */
    public void topCenter(String text, float centerX, float yFromTop) {
        if (!text.equals(topCenterText)) {
            topCenterText = text;
            topCenterLayout.setText(hintFont, text, Color.WHITE, 0f, Align.left, false);
        }
        queueText(hintFont, topCenterLayout, centerX - topCenterLayout.width / 2f, yFromTop);
    }

    // --- the pages of the book (#903, D217) -----------------------------------------------------------------------------------------

    /**
     * Ink text on a page, wrapped in the {@code width} px column whose left edge is {@code leftX}, aligned {@code align}
     * ({@link Align#left}, {@link Align#right} or {@link Align#center}), the first line's top {@code yFromTop}; returns its lines.
     */
    public int pageText(String text, float leftX, float yFromTop, float width, int align) {
        ObjectMap<String, Wrapped> kept = align == Align.left ? pageLeft : align == Align.right ? pageRight : pageCentre;
        GlyphLayout layout = wrapped(kept, bodyFont, text, BookPage.INK, width, align);
        queueText(bodyFont, layout, leftX, yFromTop);
        return layout.runs.size;
    }

    /** A heading in the large size, centred in the column; in ink on a page, in the cover's gilt on the closed book. */
    public void pageHeading(String text, float leftX, float yFromTop, float width, Color color) {
        queueText(titleFont, wrapped(pageHeadings, titleFont, text, color, width), leftX, yFromTop);
    }

    /** {@link #textBlock} in the large size, centred: a page's heading that a view keeps as a block (the Controls table). */
    public BitmapFontCache headingBlock(String text, float leftX, float yFromTop, float wrapWidth, Color color) {
        GlyphLayout layout = new GlyphLayout(titleFont, text, color, wrapWidth, Align.center, true);
        BitmapFontCache block = new BitmapFontCache(titleFont, titleFont.usesIntegerPositions());
        block.setText(layout, leftX, toTextY(yFromTop));
        return block;
    }

    /** The height the visible rows of {@code menu} from the {@code from}th on take, written on a page {@code rowH} apart. */
    public float pageRowsHeight(Menu menu, int from, float rowH) {
        float height = 0f;
        int row = 0;
        for (int i = 0; i < menu.items.size(); i++) {
            MenuItem item = menu.items.get(i);
            if (!item.visible.getAsBoolean() || row++ < from) continue;
            ValueLabel setting = item.label instanceof ValueLabel value ? value : null;
            height += BookPage.rowHeight(rowH, rowName(item, setting).runs.size + (setting != null ? 1 : 0));
            if (setting != null && followed(menu, i)) height += BookPage.SETTING_GAP;
        }
        return height;
    }

    private static boolean followed(Menu menu, int index) {
        for (int next = index + 1; next < menu.items.size(); next++) if (menu.items.get(next).visible.getAsBoolean()) return true;
        return false;
    }

    /**
     * Places every visible row: the first {@code firstRows} in the column at {@code firstX} from {@code firstTop}, the others at
     * {@code columnX} from {@code top}. A row's box holds its words; its slot adds the blank under a setting that has a row below it
     * in the same column, and is what the mouse and a finger take.
     */
    void layoutRows(Menu menu, int firstRows, float firstX, float firstTop, float columnX, float top, float rowH) {
        int row = 0;
        float firstY = firstTop, restY = top;
        for (int i = 0; i < menu.items.size(); i++) {
            MenuItem item = menu.items.get(i);
            if (!item.visible.getAsBoolean()) continue;
            ValueLabel setting = item.label instanceof ValueLabel value ? value : null;
            int lines = rowName(item, setting).runs.size + (setting != null ? 1 : 0);
            boolean first = row++ < firstRows;
            rowLineCounts[i] = lines;
            rowBoxes[i] = BookPage.rowHeight(rowH, lines);
            rowSlots[i] = rowBoxes[i] + (setting != null && row != firstRows && followed(menu, i) ? BookPage.SETTING_GAP : 0f);
            rowLefts[i] = first ? firstX : columnX;
            rowTops[i] = first ? firstY : restY;
            if (first) firstY += rowSlots[i];
            else restY += rowSlots[i];
        }
    }

    float rowTop(int item) { return rowTops[item]; }
    float rowBox(int item) { return rowBoxes[item]; }
    int rowLines(int item) { return rowLineCounts[item]; }

    /**
     * The item Left or Right leads to from the chosen row on a page written on both leaves: the row of the other leaf nearest in
     * height; the chosen one itself at the outer side and on a page of one leaf. No wrap.
     */
    public int acrossLeaf(Menu menu, int firstRows, float firstX, float firstTop, float columnX, float top, float rowH, boolean toRight) {
        menu.ensureVisibleSelection();
        layoutRows(menu, firstRows, firstX, firstTop, columnX, top, rowH);
        int from = menu.selected, best = from;
        float centre = rowTops[from] + rowBoxes[from] / 2f, nearest = Float.MAX_VALUE;
        for (int i = 0; i < menu.items.size(); i++) {
            if (!menu.items.get(i).visible.getAsBoolean() || (toRight ? rowLefts[i] <= rowLefts[from] : rowLefts[i] >= rowLefts[from])) continue;
            float away = Math.abs(rowTops[i] + rowBoxes[i] / 2f - centre);
            if (away < nearest) {
                nearest = away;
                best = i;
            }
        }
        return best;
    }

    GlyphLayout rowName(MenuItem item, ValueLabel setting) {
        return wrapped(rowNames, titleFont, setting != null ? setting.nameText() : item.label.get(), BookPage.INK, BookPage.ROW_TEXT_W, Align.left);
    }

    /**
     * A menu as rows written on a page (#903, D217), in the large face: one arms left of the chosen row, an ink line under its words
     * (under the whole row of a setting), names from the left and a setting's value on the line under its name, at the right; names
     * that do not fit are wrapped and their row is taller. The rows start at {@code top}, at least {@code rowH} apart, in the column
     * whose left edge is {@code columnX}; the mouse and a finger take a row anywhere across its leaf. Input, selection and sounds are
     * as {@link #buttons}; the action runs after every row has been drawn, so the frame of a press shows the whole page.
     */
    public void pageRows(Batch batch, Menu menu, float columnX, float top, float rowH,
                         Vector2 mouseLogical, boolean mouseClicked, boolean confirmPressed, boolean backPressed,
                         Runnable onHover, Runnable onActivate) {
        pageRows(batch, menu, 0, columnX, top, columnX, top, rowH, mouseLogical, mouseClicked, confirmPressed, backPressed, onHover, onActivate);
    }

    /**
     * The same menu on both leaves: its first {@code firstRows} visible rows in the column at {@code firstX} from {@code firstTop},
     * the others in the column at {@code columnX} from {@code top}.
     */
    public void pageRows(Batch batch, Menu menu, int firstRows, float firstX, float firstTop, float columnX, float top, float rowH,
                         Vector2 mouseLogical, boolean mouseClicked, boolean confirmPressed, boolean backPressed,
                         Runnable onHover, Runnable onActivate) {
        boolean pressed = pointRows(menu, firstRows, firstX, firstTop, columnX, top, rowH, mouseLogical, mouseClicked, onHover);
        drawRows(batch, menu, firstRows, firstX, firstTop, columnX, top, rowH);
        actOnRows(menu, pressed, confirmPressed, backPressed, onActivate);
    }

    /** {@link #pageRows} without the drawing: a page that a turning leaf is still bringing in takes input like one that lies still. */
    public void pageRowsInput(Menu menu, int firstRows, float firstX, float firstTop, float columnX, float top, float rowH,
                              Vector2 mouseLogical, boolean mouseClicked, boolean confirmPressed, boolean backPressed,
                              Runnable onHover, Runnable onActivate) {
        boolean pressed = pointRows(menu, firstRows, firstX, firstTop, columnX, top, rowH, mouseLogical, mouseClicked, onHover);
        actOnRows(menu, pressed, confirmPressed, backPressed, onActivate);
    }

    /** The pointer over the rows: a move or a press chooses the row under it. Returns whether a row was pressed. */
    private boolean pointRows(Menu menu, int firstRows, float firstX, float firstTop, float columnX, float top, float rowH,
                              Vector2 mouseLogical, boolean mouseClicked, Runnable onHover) {
        menu.ensureVisibleSelection();
        boolean mouseMoved = pointerMoved(mouseLogical);
        boolean pressed = false;
        layoutRows(menu, firstRows, firstX, firstTop, columnX, top, rowH);
        for (int i = 0; i < menu.items.size(); i++) {
            if (!menu.items.get(i).visible.getAsBoolean()) continue;
            float leafLeft = BookPage.leafLeft(rowLefts[i]), y = rowTops[i];
            boolean hovered = mouseLogical != null
                && mouseLogical.x >= leafLeft && mouseLogical.x < leafLeft + IntroBook.LEAF_WIDTH
                && mouseLogical.y >= y && mouseLogical.y < y + rowSlots[i];
            if (hovered && mouseMoved && menu.selected != i) {
                menu.selected = i;
                onHover.run();
            }
            if (hovered && mouseClicked) {
                menu.selected = i;
                pressed = true;
            }
        }
        return pressed;
    }

    /** The rows alone, as they stand: no input is read. */
    public void drawRows(Batch batch, Menu menu, int firstRows, float firstX, float firstTop, float columnX, float top, float rowH) {
        menu.ensureVisibleSelection();
        layoutRows(menu, firstRows, firstX, firstTop, columnX, top, rowH);
        for (int i = 0; i < menu.items.size(); i++) {
            MenuItem item = menu.items.get(i);
            if (!item.visible.getAsBoolean()) continue;
            ValueLabel setting = item.label instanceof ValueLabel value ? value : null;
            GlyphLayout words = rowName(item, setting);
            int lines = rowLineCounts[i];
            float height = rowBoxes[i], x = rowLefts[i], y = rowTops[i], textX = x + BookPage.ROW_INDENT;
            float textTop = BookPage.rowTextTop(y, height, lines);
            queueText(titleFont, words, textX, textTop);
            if (setting != null) {
                queueText(titleFont, wrapped(rowValues, titleFont, setting.valueText(), BookPage.INK, BookPage.ROW_TEXT_W, Align.right),
                    textX, textTop + words.runs.size * FontSizes.LARGE_LINE);
            }
            if (menu.selected == i) {
                arms.draw(batch, KimeriaArms.LIT, x + SELECTION_ARMS_W / 2f, selectionArmsTop(y, height), 1);
                batch.setColor(Color.WHITE);
                batch.draw(inkLine(), textX, BookPage.underlineY(y, height, lines),
                    setting != null ? BookPage.ROW_TEXT_W : (float) Math.ceil(words.width), BookPage.ROW_UNDERLINE);
            }
        }
    }

    private static void actOnRows(Menu menu, boolean pressed, boolean confirmPressed, boolean backPressed, Runnable onActivate) {
        if (pressed || confirmPressed) {
            onActivate.run();
            menu.confirmSelected();
            if (pressed) return; // as buttons(): a click and a back in one frame act once
        }
        if (backPressed) {
            onActivate.run();
            menu.back();
        }
    }

    /** The authored ink line, cut on the first page that needs it. */
    private TextureRegion inkLine() {
        if (inkLine == null) inkLine = assets.region(BookPage.INK_LINE, 0, 0, BookPage.INK_LINE_WIDTH, BookPage.UNDERLINE);
        return inkLine;
    }

    /**
     * The web start screen (#903): a click or tap on the closed book or on the line under it, or Enter or Space, opens it. The one
     * item of {@code menu} runs; there is no hover sound, the browser plays nothing before the first press.
     */
    public void startOnCover(Menu menu, Vector2 mouseLogical, boolean mouseClicked, boolean confirmPressed, Runnable onActivate) {
        boolean onCover = mouseClicked && mouseLogical != null
            && mouseLogical.x >= BookCover.X && mouseLogical.x < BookCover.X + BookCover.WIDTH
            && mouseLogical.y >= BookCover.Y && mouseLogical.y < logicalHeight;
        if (onCover || confirmPressed) {
            onActivate.run();
            menu.confirmSelected();
        }
    }

    /**
     * Whether the pointer moved since the last menu frame. Only a real move may pull the selection onto what is under the cursor: a
     * cursor that merely rests there must not undo keyboard or gamepad navigation every frame.
     */
    private boolean pointerMoved(Vector2 mouseLogical) {
        boolean moved = mouseLogical != null
            && (!hasLastMouse || lastMouse.x != mouseLogical.x || lastMouse.y != mouseLogical.y);
        hasLastMouse = mouseLogical != null;
        if (hasLastMouse) lastMouse.set(mouseLogical);
        return moved;
    }

    private void buttonLabel(String label, float x, float y, float width, float height) {
        GlyphLayout layout = line(buttonLayouts, buttonFont, label);
        queueText(buttonFont, layout, x + (width - layout.width) / 2f, y + (height - layout.height) / 2f);
    }

    /** Left edge of the arms left of a selected button whose left edge is {@code buttonX} (#415). */
    public static float selectionArmsLeftX(float buttonX) {
        return buttonX - SELECTED_FRAME - SELECTION_ARMS_GAP - SELECTION_ARMS_W;
    }

    /** Left edge of the arms right of a selected button {@code buttonW} wide (#415). */
    public static float selectionArmsRightX(float buttonX, float buttonW) {
        return buttonX + buttonW + SELECTED_FRAME + SELECTION_ARMS_GAP;
    }

    /** Top edge (Y-down) of both arms beside a selected button of the default height whose top edge is {@code buttonY}. */
    public static float selectionArmsTop(float buttonY) {
        return selectionArmsTop(buttonY, BUTTON_H);
    }

    /** As above for a row {@code buttonH} tall: the arms are centred on it. */
    public static float selectionArmsTop(float buttonY, float buttonH) {
        return buttonY + (buttonH - SELECTION_ARMS_H) / 2f;
    }

    /**
     * The arms on both sides of the selected button at ({@code buttonX}, {@code buttonY}), {@code buttonW} wide (#415).
     */
    public void drawSelectionArms(Batch batch, float buttonX, float buttonY, float buttonW) {
        drawSelectionArms(batch, buttonX, buttonY, buttonW, BUTTON_H);
    }

    /** As above beside a row {@code buttonH} tall. */
    public void drawSelectionArms(Batch batch, float buttonX, float buttonY, float buttonW, float buttonH) {
        float top = selectionArmsTop(buttonY, buttonH), half = SELECTION_ARMS_W / 2f;
        arms.draw(batch, KimeriaArms.LIT, selectionArmsLeftX(buttonX) + half, top, 1);
        arms.draw(batch, KimeriaArms.LIT, selectionArmsRightX(buttonX, buttonW) + half, top, 1);
    }

    /** Height a button list for {@code menu} will occupy, for callers laying out a screen around it. */
    public static float buttonsHeight(Menu menu) {
        int n = menu.visibleCount();
        return n * menu.buttonHeight + Math.max(0, n - 1) * menu.buttonGap;
    }

    /**
     * Leaves 24 px of padding each side of the widest label; drawing and mouse hit areas use the same width. Capped at
     * {@link #MAX_BUTTONS_W} so the selection arms beside the button stay on screen (#415).
     */
    public float buttonsWidth(Menu menu) {
        float width = menu.buttonWidth;
        for (int i = 0; i < menu.items.size(); i++) {
            MenuItem item = menu.items.get(i);
            if (item.visible.getAsBoolean()) width = Math.max(width, line(buttonLayouts, buttonFont, item.label.get()).width + LABEL_PADDING);
        }
        return Math.min(MAX_BUTTONS_W, width);
    }

    /** Takes {@code mouseLogical} as where the cursor already rests: the next {@link #buttons} does not count it as a move. */
    public void restPointer(Vector2 mouseLogical) {
        hasLastMouse = true;
        lastMouse.set(mouseLogical);
    }

    /**
     * Draws {@code menu}'s button list starting at {@code startY} (top edge
     * of the first button), handles mouse hover/click and keyboard/gamepad
     * confirm/back, and fires whichever action was activated this frame.
     * Labels are queued -- call {@link #flushText} once, after the whole
     * screen (title/body/buttons/hint) has been laid out.
     *
     * @param mouseLogical current mouse position in this overlay's logical
     *                     (640x360, Y-down) space, or null if unavailable
     * @param mouseClicked true the frame the mouse was pressed
     * @param onHover a quiet blip played when the mouse moves onto a
     *                different button -- keyboard/gamepad nav plays its own
     *                copy in {@code KimeriaGame} right after moving the
     *                selection, before this method is even called
     * @param onActivate the louder press sound, played the frame any button
     *                    (or Back) actually fires
     */
    public void buttons(Batch batch, Menu menu, float centerX, float startY,
                         Vector2 mouseLogical, boolean mouseClicked, boolean confirmPressed, boolean backPressed,
                         Runnable onHover, Runnable onActivate) {
        int n = menu.items.size();
        menu.ensureVisibleSelection();
        float buttonW = buttonsWidth(menu), buttonH = menu.buttonHeight;
        float bx = centerX - buttonW / 2f;

        boolean mouseMoved = pointerMoved(mouseLogical);

        int row = 0;
        for (int i = 0; i < n; i++) {
            if (!menu.items.get(i).visible.getAsBoolean()) continue;
            float by = startY + row++ * (buttonH + menu.buttonGap);
            boolean hovered = mouseLogical != null
                && mouseLogical.x >= bx && mouseLogical.x <= bx + buttonW
                && mouseLogical.y >= by && mouseLogical.y <= by + buttonH;
            if (hovered && mouseMoved && menu.selected != i) {
                menu.selected = i;
                onHover.run();
            }
            if (hovered && mouseClicked) menu.selected = i;
            boolean selected = menu.selected == i;

            // Three distinct looks: idle (dark, quiet), hovered (lighter fill), selected (gold
            // frame and the Kimeria arms outside it, #415). Hovered + selected stack. Every label is white.
            if (selected) {
                batch.setColor(SELECTED_BORDER);
                batch.draw(Shaders.whiteQuad(), bx - SELECTED_FRAME, by - SELECTED_FRAME, buttonW + 2 * SELECTED_FRAME, buttonH + 2 * SELECTED_FRAME);
            } else {
                batch.setColor(IDLE_BORDER);
                batch.draw(Shaders.whiteQuad(), bx - IDLE_FRAME, by - IDLE_FRAME, buttonW + 2 * IDLE_FRAME, buttonH + 2 * IDLE_FRAME);
            }
            batch.setColor(hovered ? HOVER_FILL : IDLE_FILL);
            batch.draw(Shaders.whiteQuad(), bx, by, buttonW, buttonH);
            batch.setColor(Color.WHITE);
            if (selected) drawSelectionArms(batch, bx, by, buttonW, buttonH);

            buttonLabel(menu.items.get(i).label.get(), bx, by, buttonW, buttonH);
            if (menu.items.get(i).mark.getAsBoolean()) { // the row's "new" mark (#777, D199): the authored lore page, drawn natively at 16 px inside the label's padding; a picture, never text
                if (newMark == null) newMark = assets.region(com.jlogicsoftware.kimeria.entity.items.ItemType.PAGE.sheet, 0, 0, NEW_MARK_SIZE, NEW_MARK_SIZE);
                batch.draw(newMark, Math.round(bx + buttonW - NEW_MARK_INSET - NEW_MARK_SIZE), Math.round(by + (buttonH - NEW_MARK_SIZE) / 2f), NEW_MARK_SIZE, NEW_MARK_SIZE);
            }

            if (hovered && mouseClicked) {
                onActivate.run();
                menu.confirmSelected();
                return; // An action may change the menu or its visibility; never activate twice.
            }
        }

        if (confirmPressed) {
            onActivate.run();
            menu.confirmSelected();
        }
        if (backPressed) {
            onActivate.run();
            menu.back();
        }
    }
}
