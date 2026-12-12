package com.jlogicsoftware.kimeria.ui;

/**
 * D70 (#335), D137 (#491), D185 (#771): every baked font size the views use, in one place. All text is one face, Liora Chip 10x12,
 * baked as {@code KimeriaChip} at its own 12 px pixel grid and at 24, the whole multiple (a size between would blur the grid). Each value
 * must be in {@code FontCharacters.SIZES} (checked by {@code FontSizesTest}); change both together and run {@code ./gradlew lwjgl3:bakeFonts}.
 *
 * <p>There is one size per role and no larger tier on a small picture (D185 removes D137's two tiers: the face cannot grow by a step
 * smaller than its own size). What a small picture gets is the glyph floor below, measured on the capital height and the stroke width.
 * The hierarchy the three QuestSquare sizes drew is made by colour, frames and the 24 px roles.
 */
public final class FontSizes {
    /** The face's own size: capital H 10 px, x-height 8 px, strokes 2 px wide (measured on the baked file by {@code TextMinimumSizeTest}). */
    public static final int TEXT = 12;
    /**
     * The line height the baker sets at {@link #TEXT} and at {@link #LARGE}: 15 and 30, a quarter more than the size. The face's own is 16 and 32
     * (room for the ogonek and the accents above a capital); 15 is the least that keeps the lowest descender (to 15 from the line's top) off the
     * next line's highest accent (from 1).
     */
    public static final int TEXT_LINE = 15, LARGE_LINE = 30;
    /** Twice {@link #TEXT}: the title, the story, the healer's words, the zone message and the rotate prompt. */
    public static final int LARGE = 24;
    /** The FPS counter, the menu hint, the boss label, the label above the hero, and the names and prompts of a dialogue. */
    public static final int LABEL = TEXT;
    /** Paragraph text: About, rules, menu body, story pages. */
    public static final int BODY = TEXT;
    /** A dialogue's words, choices and counts, at the story's size so they read on a phone (D217, the author 2026-12-10). */
    public static final int DIALOGUE = LARGE;
    /** The level-end count of pages and coins found (D274): digits at the 24 px tier, drawn beside 32 px icons. */
    public static final int FINDS = LARGE;
    /** The portrait strip's "rotate the phone" prompt (D140, #493), the one text left in the touch controls (D138, #492), drawn in the strip's own units. */
    public static final int ROTATE_PROMPT = LARGE;
    /** Menu buttons and the coin count. */
    public static final int BUTTON = TEXT, COUNT = TEXT;
    /**
     * The map-authored zone message (D50) is twice the other text (author, 2026-12-04: "the hints in the game twice as big"). The label above the
     * hero (D33) stays {@link #LABEL}: it stacks up to three lines beside the hero, and at 24 px two lines cross the hero's head (measured in
     * {@code LadderLessonTest}, 4 to 20 px), so it takes the text size.
     */
    public static final int ZONE = LARGE;
    public static final int TITLE = LARGE;
    /** The story on the book's leaves (D133, #615): strokes two pixels wide on the parchment, at twice the face's size. */
    public static final int STORY = LARGE;

    /** The capital height and the stroke width of the {@link #TEXT} size, in picture units (read off the baked file by {@code TextMinimumSizeTest}). */
    public static final int CAP_HEIGHT = 10, STROKE_WIDTH = 2;
    /**
     * D185: the minimum on-screen glyph, in CSS pixels, for all text but the rotate prompt (measured by its own strip scale): the capital height
     * of baked text at {@code cssPerUnit} CSS pixels per picture unit, and its stroke width, at every window whose picture is at least
     * {@link #MIN_RULE_FROM_CSS_PER_UNIT} wide per unit. 6 and 1.2 are what the face gives at that scale, 0.6 (a 384 px wide portrait window; the
     * 390 px phone is 0.609): 10 x 0.6 and 2 x 0.6. They replace D137's 11 CSS pixel em box, which counted the face's empty margin: QuestSquare 18
     * passed it at 10.97 on the portrait phone with a capital of 4.9 CSS px and strokes of 0.6. In landscape on a phone (0.92 to 1.0) the capital is
     * 9.2 to 10 and the stroke 1.8 to 2.0 (QuestSquare: 8 and 1). Nothing here is lowered: the old rule measured something else.
     */
    public static final float MIN_CAP_CSS_PX = 6f, MIN_STROKE_CSS_PX = 1.2f;
    /** D185: the rule is tested down to this picture scale, a 384 px wide portrait window (the 390 px phone is 0.609). */
    public static final float MIN_RULE_FROM_CSS_PER_UNIT = 0.6f;
    private static final float EPSILON = 1e-3f;

    private FontSizes() { }

    /** The capital height of {@code baked}-px text on the screen, in CSS pixels, when the picture is drawn at {@code cssPerUnit}. */
    public static float capOnScreen(int baked, float cssPerUnit) { return baked * CAP_HEIGHT / (float) TEXT * cssPerUnit; }

    /** The stroke width of {@code baked}-px text on the screen, in CSS pixels. */
    public static float strokeOnScreen(int baked, float cssPerUnit) { return baked * STROKE_WIDTH / (float) TEXT * cssPerUnit; }

    /** Whether {@code baked}-px text meets both glyph floors at {@code cssPerUnit}. */
    public static boolean meetsMinimum(int baked, float cssPerUnit) {
        return capOnScreen(baked, cssPerUnit) >= MIN_CAP_CSS_PX - EPSILON && strokeOnScreen(baked, cssPerUnit) >= MIN_STROKE_CSS_PX - EPSILON;
    }
}
