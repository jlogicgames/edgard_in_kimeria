package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFontCache;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Msg;

/**
 * The Controls page (D135, #532; on the book since #903, D217): one hand's layout on each leaf, each hand on its own side
 * (#1215), for the input mode in use. The hand in use is boxed in a ruled ink frame ({@link InkFrame}) and written in the darker ink, so
 * toggling Left-handed visibly moves the frame to the other leaf. The two rows belong to the menu: Left-handed at the foot of the left
 * leaf from {@link #ROWS_TOP}, Back at the foot of the right one from {@link #BACK_TOP}; this draws the headings and what is above them.
 *
 * <p>Text is laid out once into {@link BitmapFontCache} blocks and rebuilt only when the mode, language or handedness
 * changes (a state change, never a frame), so {@link #draw} allocates nothing.
 */
public final class ControlsView {
    /** What the table lists: the keyboard, a connected pad or the touch layout. */
    public enum Mode { KEYBOARD, GAMEPAD, TOUCH }

    /** The table's top, and where the setting's row begins on the left leaf: the left hand's table, the shorter one, ends above it. */
    public static final float TOP = 76f, ROWS_TOP = 238f;
    /** "Back" stands at the foot of the right leaf, where the About page has it (#1215). */
    public static final float BACK_TOP = BookPage.ABOUT_BACK_TOP;
    /** A table row's two columns: the action's label and the key or button, inside {@link BookPage#WIDTH}. */
    public static final float KEY_LABEL_W = 112f, KEY_VALUE_X = 116f, PAD_LABEL_W = 100f, PAD_VALUE_X = 104f;
    /** Row heights: a keyboard row is one line; a pad cell may wrap, line under line. */
    public static final float KEY_LINE_H = 18f, PAD_LINE_H = FontSizes.TEXT_LINE;
    private static final String ART = "images/HUD/touch/";
    /** The touch preview: a mini screen on each leaf, the stick and the three buttons inside it (mirrored for the left hand). */
    public static final float PHONE_H = 112f, PHONE_W = BookPage.WIDTH, STICK_LABEL_W = 80f, BUTTON_LABEL_W = 80f;
    private static final float STICK = 52f, BUTTON = 30f, STICK_INSET = 44f, KNOB_DRAW = 22f, STICK_LIFT = 8f, STICK_LABEL_LIFT = 22f;
    private static final float BUTTON_INSET = 34f, BUTTON_TOP = 20f, BUTTON_STEP = 36f, BUTTON_LABEL_GAP = 24f, BUTTON_LABEL_LIFT = 9f;
    private static final int BLOCK_CAPACITY = 40, HANDS = 2, LABEL_COLUMN = 0, RIGHT_COLUMN = 1, BUTTON_COUNT = 3,
        ACTION_BUTTON = 0, RANGED_BUTTON = 1, JUMP_BUTTON = 2;
    /** The stick's hint stands under the right hand's preview, this far below it. */
    private static final float HINT_GAP = 12f;
    /**
     * The frame of the active hand: this far outside its column on both sides, from this top, and ending this far below its table
     * (below its preview in touch mode), clear of the menu's rows and of the stick's hint.
     */
    static final float FRAME_SIDE = 12f, FRAME_TOP = 32f, FRAME_FOOT = 4f, FRAME_TOUCH_FOOT = 8f;
    /** Source size of the touch art cut for the preview (the same files {@code TouchControls} cuts). */
    private static final int BASE_ART = TouchControls.BUTTON_ART_SIZE, KNOB_ART = (int) TouchControls.KNOB_SIZE;
    private static final float BORDER = 1f, BORDER_BOTH = 2f;
    /** Longest text cell or label, in lines, the table accepts ({@code ControlsViewTest}). */
    public static final int MAX_CELL_LINES = 2;

    /** The text on the dark preview panels, of the hand in use and of the other; each at least 4.5:1 on its panel. */
    static final Color ACTIVE = Color.WHITE, DIM = new Color(0.64f, 0.64f, 0.68f, 1f);
    private static final Color GOLD = new Color(1f, 0.82f, 0.3f, 1f);
    static final Color LIT_FILL = new Color(0.16f, 0.13f, 0.06f, 1f), DIM_FILL = new Color(0.08f, 0.08f, 0.11f, 1f);
    private static final Color DIM_BORDER = new Color(0.24f, 0.24f, 0.28f, 1f);
    private static final Color DIMMED_ART = new Color(1f, 1f, 1f, 0.4f);

    private final Assets assets;
    private final Overlay overlay;
    /** The three preview buttons top to bottom, drawn with the same pictograms the phone shows (D138): Action, Ranged, Jump. */
    private final TextureRegion stickBase, stickKnob;
    private final TextureRegion[] buttons = new TextureRegion[BUTTON_COUNT];
    private final InkFrame frame;
    /** Where the active hand's frame ends, set with the blocks. */
    private float frameBottom;
    private final Array<BitmapFontCache> blocks = new Array<>(false, BLOCK_CAPACITY);
    private Mode builtMode;
    private Language builtLanguage;
    private boolean builtLeft, built;

    public ControlsView(Assets assets, Overlay overlay) {
        this.assets = assets;
        this.overlay = overlay;
        frame = new InkFrame(assets);
        stickBase = assets.region(ART + "base.png", 0, 0, BASE_ART, BASE_ART);
        stickKnob = assets.region(ART + "knob.png", 0, 0, KNOB_ART, KNOB_ART);
        buttons[ACTION_BUTTON] = assets.region(ART + TouchGlyph.SWORD.artName() + ".png", 0, 0, BASE_ART, BASE_ART);
        buttons[RANGED_BUTTON] = assets.region(ART + TouchGlyph.FIREBALL.artName() + ".png", 0, 0, BASE_ART, BASE_ART);
        buttons[JUMP_BUTTON] = assets.region(ART + "jump.png", 0, 0, BASE_ART, BASE_ART);
    }

    /** Touch first, then a connected pad, else the keyboard (the book's key name picks its device the same way, D118). */
    public static Mode modeFor(boolean touch, boolean padConnected) {
        return touch ? Mode.TOUCH : padConnected ? Mode.GAMEPAD : Mode.KEYBOARD;
    }

    /** One row per action for the keyboard or the pad: label, right-hand cell, left-hand cell. Letters and Esc/Start stay as written. */
    public static String[][] rows(Mode mode, Language l) {
        String upDown = Msg.KEY_UP.t(l) + " / " + Msg.KEY_DOWN.t(l), leftRight = Msg.KEY_LEFT.t(l) + " / " + Msg.KEY_RIGHT.t(l);
        if (mode == Mode.KEYBOARD) {
            return new String[][]{
                {Msg.MOVE.t(l), "A / D", leftRight},
                {Msg.CLIMB.t(l), "W / S", upDown},
                {Msg.PICK_UP_USE.t(l), "W", Msg.KEY_UP.t(l)},
                {Msg.PUT_DOWN.t(l), "S", Msg.KEY_DOWN.t(l)},
                {Msg.JUMP.t(l), "J", "Z"},
                {Msg.ATTACK.t(l), "K", "X"},
                {Msg.THROW_FIREBALL.t(l), "L", "C"},
                {Msg.PAUSE.t(l), "Esc", "Esc"}};
        }
        String dpad = Msg.PAD_DPAD.t(l), rightStick = Msg.RIGHT_STICK.t(l);
        return new String[][]{
            {Msg.MOVE.t(l), Msg.LEFT_STICK.t(l) + " / " + dpad, rightStick},
            {Msg.CLIMB.t(l), Msg.LEFT_STICK.t(l) + " / " + dpad, rightStick},
            {Msg.PICK_UP_USE.t(l), Msg.LEFT_STICK.t(l) + " / " + dpad + " " + Msg.UP.t(l), rightStick + " " + Msg.UP.t(l)},
            {Msg.PUT_DOWN.t(l), Msg.LEFT_STICK.t(l) + " / " + dpad + " " + Msg.DOWN.t(l), rightStick + " " + Msg.DOWN.t(l)},
            {Msg.JUMP.t(l), "A", dpad + " " + Msg.DOWN.t(l)},
            {Msg.ATTACK.t(l), "X / B", Msg.DPAD_ACTION.t(l)},
            {Msg.THROW_FIREBALL.t(l), "Y", Msg.DPAD_UP.t(l)},
            {Msg.PAUSE.t(l), "Start", "Start"}};
    }

    /** The left edge of a hand's column: hand 0 (the right hand) on the right leaf, hand 1 on the left leaf. */
    private static float column(int hand) {
        return hand == 0 ? BookPage.RIGHT : BookPage.LEFT;
    }

    private static float labelW(Mode mode) { return mode == Mode.GAMEPAD ? PAD_LABEL_W : KEY_LABEL_W; }

    private static float valueX(Mode mode) { return mode == Mode.GAMEPAD ? PAD_VALUE_X : KEY_VALUE_X; }

    /** The height of one row of a hand's table: the taller of its two cells. */
    private float rowHeight(String[] row, Mode mode, int hand) {
        int lines = Math.max(overlay.bodyLines(row[LABEL_COLUMN], labelW(mode)),
            overlay.bodyLines(row[RIGHT_COLUMN + hand], BookPage.WIDTH - valueX(mode)));
        return mode == Mode.KEYBOARD ? lines * KEY_LINE_H : lines * PAD_LINE_H;
    }

    /**
     * Where a hand's side of the page ends, in screen pixels; a test keeps the right hand's above "Back" and the left hand's
     * above the setting. In touch mode the right hand's side carries the stick's hint under its preview.
     */
    public float bottom(Mode mode, Language l, int hand) {
        if (mode == Mode.TOUCH) {
            float phone = TOP + PHONE_H;
            return hand == 0 ? phone + HINT_GAP + overlay.bodyLines(Msg.STICK_HINT.t(l), BookPage.WIDTH) * FontSizes.TEXT_LINE : phone;
        }
        float y = TOP;
        for (String[] row : rows(mode, l)) y += rowHeight(row, mode, hand);
        return y;
    }

    /** The bottom edge of the frame round a hand: tests keep it clear of the menu's rows. */
    float frameBottom(Mode mode, Language l, int hand) {
        return mode == Mode.TOUCH ? TOP + PHONE_H + FRAME_TOUCH_FOOT : bottom(mode, l, hand) + FRAME_FOOT;
    }

    private void rebuild(Mode mode, Language l, boolean left) {
        blocks.clear();
        frameBottom = frameBottom(mode, l, left ? 1 : 0);
        for (int hand = 0; hand < HANDS; hand++) {
            float x = column(hand);
            Color ink = (hand == 1) == left ? BookPage.INK : BookPage.QUIET;
            Msg heading = hand == 0 ? Msg.RIGHT_HAND : Msg.LEFT_HAND;
            blocks.add(overlay.headingBlock(heading.t(l), x, BookPage.HEADING_TOP, BookPage.WIDTH, ink));
            if (mode == Mode.TOUCH) {
                buildTouch(l, hand, (hand == 1) == left);
                continue;
            }
            float y = TOP;
            for (String[] row : rows(mode, l)) {
                blocks.add(overlay.textBlock(row[LABEL_COLUMN], x, y, labelW(mode), Align.left, ink));
                blocks.add(overlay.textBlock(row[RIGHT_COLUMN + hand], x + valueX(mode), y, BookPage.WIDTH - valueX(mode), Align.left, ink));
                y += rowHeight(row, mode, hand);
            }
        }
        if (mode == Mode.TOUCH) {
            blocks.add(overlay.textBlock(Msg.STICK_HINT.t(l), column(0), TOP + PHONE_H + HINT_GAP, BookPage.WIDTH, Align.center, BookPage.INK));
        }
    }

    /** One preview's words: the right hand keeps the stick at the left, the left hand mirrors it. */
    private void buildTouch(Language l, int hand, boolean active) {
        String[] labels = {Msg.ATTACK.t(l), Msg.FIREBALL.t(l), Msg.JUMP.t(l)}; // BUTTON_COUNT of them, top to bottom
        boolean stickLeft = hand == 0;
        float x = column(hand);
        float buttonX = stickLeft ? x + PHONE_W - BUTTON_INSET : x + BUTTON_INSET;
        Color color = active ? ACTIVE : DIM;
        for (int i = 0; i < BUTTON_COUNT; i++) {
            float cy = TOP + BUTTON_TOP + i * BUTTON_STEP;
            float labelX = stickLeft ? buttonX - BUTTON_LABEL_GAP - BUTTON_LABEL_W : buttonX + BUTTON_LABEL_GAP;
            blocks.add(overlay.textBlock(labels[i], labelX, cy - BUTTON_LABEL_LIFT, BUTTON_LABEL_W, stickLeft ? Align.right : Align.left, color));
        }
        float stickX = stickLeft ? x + STICK_INSET : x + PHONE_W - STICK_INSET;
        blocks.add(overlay.textBlock(Msg.STICK.t(l), stickX - STICK_LABEL_W / 2f, TOP + PHONE_H - STICK_LABEL_LIFT, STICK_LABEL_W, Align.center, color));
    }

    public void draw(Batch batch, Mode mode, Language language, boolean leftHanded) {
        if (!built || mode != builtMode || language != builtLanguage || leftHanded != builtLeft) {
            rebuild(mode, language, leftHanded);
            built = true;
            builtMode = mode;
            builtLanguage = language;
            builtLeft = leftHanded;
        }
        batch.setColor(Color.WHITE);
        frame.draw(batch, column(leftHanded ? 1 : 0) - FRAME_SIDE, FRAME_TOP, BookPage.WIDTH + 2 * FRAME_SIDE, frameBottom - FRAME_TOP);
        if (mode == Mode.TOUCH) drawPhones(batch, leftHanded);
        for (int i = 0; i < blocks.size; i++) overlay.queueBlock(blocks.get(i), 1f);
    }

    private static void quad(Batch batch, float x, float y, float w, float h, Color border, Color fill) {
        batch.setColor(border);
        batch.draw(Shaders.whiteQuad(), x - BORDER, y - BORDER, w + BORDER_BOTH, h + BORDER_BOTH);
        batch.setColor(fill);
        batch.draw(Shaders.whiteQuad(), x, y, w, h);
        batch.setColor(Color.WHITE);
    }

    private void drawPhones(Batch batch, boolean left) {
        for (int hand = 0; hand < HANDS; hand++) {
            boolean active = (hand == 1) == left, stickLeft = hand == 0;
            float x = column(hand), y = TOP;
            quad(batch, x, y, PHONE_W, PHONE_H, active ? GOLD : DIM_BORDER, active ? LIT_FILL : DIM_FILL);
            batch.setColor(active ? Color.WHITE : DIMMED_ART);
            float stickX = stickLeft ? x + STICK_INSET : x + PHONE_W - STICK_INSET, stickY = y + PHONE_H / 2f - STICK_LIFT;
            batch.draw(stickBase, stickX - STICK / 2f, stickY - STICK / 2f, STICK, STICK);
            batch.draw(stickKnob, stickX - KNOB_DRAW / 2f, stickY - KNOB_DRAW / 2f, KNOB_DRAW, KNOB_DRAW);
            float buttonX = stickLeft ? x + PHONE_W - BUTTON_INSET : x + BUTTON_INSET;
            for (int i = 0; i < BUTTON_COUNT; i++) batch.draw(buttons[i], buttonX - BUTTON / 2f, y + BUTTON_TOP + i * BUTTON_STEP - BUTTON / 2f, BUTTON, BUTTON);
            batch.setColor(Color.WHITE);
        }
    }
}
