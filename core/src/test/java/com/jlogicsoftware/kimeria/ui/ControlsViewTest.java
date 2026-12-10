package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.input.KeyBindings;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Msg;
import com.jlogicsoftware.kimeria.testsupport.AllocationProbe;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.MetricsFont;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Input.Keys;

import static org.junit.jupiter.api.Assertions.*;

/** D135 (#532): the Controls screen lists the real bindings, fits in every language and mode, and draws without allocating. */
class ControlsViewTest {
    private static final double DRAW_CEILING_BYTES_PER_FRAME = 0.5;
    private static final int FRAME_PIECES = 9;
    /** The frame's lowest ruled row lies this far above its bottom edge. */
    private static final float FRAME_RULE_DEPTH = 2f;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private Assets assets;
    private Overlay overlay;
    private ControlsView view;

    @BeforeEach void setUp() {
        harness.setUp();
        assets = new Assets() {
            @Override public BitmapFont font(int size) { return new MetricsFont(size); }
            @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new TextureRegion(); }
        };
        overlay = new Overlay(assets, 640, 360, null);
        view = new ControlsView(assets, overlay);
    }

    @AfterEach void tearDown() { Shaders.dispose(); harness.restoreGlobals(); }

    @Test void theDeviceFollowsTouchThenPadThenKeyboard() {
        assertEquals(ControlsView.Mode.TOUCH, ControlsView.modeFor(true, true));
        assertEquals(ControlsView.Mode.TOUCH, ControlsView.modeFor(true, false));
        assertEquals(ControlsView.Mode.GAMEPAD, ControlsView.modeFor(false, true));
        assertEquals(ControlsView.Mode.KEYBOARD, ControlsView.modeFor(false, false));
    }

    @Test void theKeyboardColumnsNameTheRealBindings() {
        String[][] rows = ControlsView.rows(ControlsView.Mode.KEYBOARD, Language.ENGLISH);
        KeyBindings right = KeyBindings.RIGHT_HANDED, left = KeyBindings.LEFT_HANDED;
        assertEquals(8, rows.length);
        assertEquals("Move", rows[0][0]);
        assertEquals("A / D", rows[0][1]);
        assertEquals("W / S", rows[1][1]);
        assertEquals(right.upName(), rows[2][1]);       // "Pick up / use": the Up key of each hand (D126)
        assertEquals(right.downName(), rows[3][1]);     // "Put down"
        assertEquals(Keys.toString(Keys.J), rows[4][1]);
        assertEquals(right.actionName(), rows[5][1]);   // Sword
        assertEquals(right.rangedName(), rows[6][1]);   // Throw / Fireball
        assertEquals("Esc", rows[7][1]);
        assertEquals(left.upName(), rows[2][2]);
        assertEquals(left.downName(), rows[3][2]);
        assertEquals(Keys.toString(Keys.Z), rows[4][2]);
        assertEquals(left.actionName(), rows[5][2]);
        assertEquals(left.rangedName(), rows[6][2]);
        assertEquals("Esc", rows[7][2]);
    }

    @Test void theGamepadColumnsFollowTheMirroredLayout() {
        String[][] rows = ControlsView.rows(ControlsView.Mode.GAMEPAD, Language.ENGLISH);
        assertEquals("Left stick / D-pad", rows[0][1]);
        assertEquals("Right stick", rows[0][2]);
        assertEquals("Left stick / D-pad up", rows[2][1]);
        assertEquals("Right stick up", rows[2][2]);
        assertEquals("Left stick / D-pad down", rows[3][1]);
        assertEquals("A", rows[4][1]);
        assertEquals("D-pad down", rows[4][2]);
        assertEquals("X / B", rows[5][1]);
        assertEquals("D-pad left/right", rows[5][2]);
        assertEquals("Y", rows[6][1]);
        assertEquals("D-pad up", rows[6][2]);
        assertEquals("Start", rows[7][1]);
    }

    /**
     * D185, #903: in every mode and language the right hand's side stays inside its leaf and the left hand's ends above the two
     * rows of the menu under it.
     */
    @Test void everyModeFitsItsLeafAboveTheRowsInEveryLanguage() {
        for (Language language : Language.values())
            for (ControlsView.Mode mode : ControlsView.Mode.values()) {
                String where = language.code() + " " + mode;
                float right = view.bottom(mode, language, 0), left = view.bottom(mode, language, 1);
                // Back stands under the right hand (left leaf), the setting's row under the left hand (right leaf).
                assertTrue(right <= ControlsView.BACK_TOP, where + ": the right hand ends at " + right);
                assertTrue(left <= ControlsView.ROWS_TOP, where + ": the left hand ends at " + left);
            }
        assertTrue(ControlsView.ROWS_TOP + BookPage.rowHeight(BookPage.ROW_FOOT_H, 2) <= BookPage.BOTTOM, "the setting is on the page");
        assertTrue(ControlsView.BACK_TOP + BookPage.ROW_FOOT_H <= BookPage.BOTTOM, "Back is on the page");
    }

    /**
     * The ink frame is what says which hand is on: it boxes that hand's side of the page, on its leaf, and moves with the switch.
     * It stays inside the leaf, above the arms of the rows under the left hand, and above the stick's hint in touch mode.
     */
    @Test void theInkFrameBoxesTheActiveHandClearOfEverythingElse() {
        float armsTop = Overlay.selectionArmsTop(ControlsView.ROWS_TOP, BookPage.rowHeight(BookPage.ROW_FOOT_H, 2));
        float backArmsTop = Overlay.selectionArmsTop(ControlsView.BACK_TOP, BookPage.ROW_FOOT_H);
        for (Language language : Language.values())
            for (ControlsView.Mode mode : ControlsView.Mode.values()) {
                String where = language.code() + " " + mode;
                assertTrue(view.frameBottom(mode, language, 0) - FRAME_RULE_DEPTH <= backArmsTop, where + ": the right hand's frame reaches Back");
                float left = view.frameBottom(mode, language, 1);
                // The frame's lowest two rows are only its corners, which stand left and right of the arms' column.
                assertTrue(left - FRAME_RULE_DEPTH <= armsTop, where + ": the left hand's frame ends at " + left + ", the arms start at " + armsTop);
                if (mode == ControlsView.Mode.TOUCH)
                    assertTrue(view.frameBottom(mode, language, 0) < view.bottom(mode, language, 0)
                        - overlay.bodyLines(Msg.STICK_HINT.t(language), BookPage.WIDTH) * FontSizes.TEXT_LINE, where + ": the hint is under the frame");
            }
        for (float column : new float[]{BookPage.LEFT, BookPage.RIGHT}) {
            float x = column - ControlsView.FRAME_SIDE, width = BookPage.WIDTH + 2 * ControlsView.FRAME_SIDE;
            assertTrue(x >= BookPage.leafLeft(column) && x + width <= BookPage.leafLeft(column) + IntroBook.LEAF_WIDTH, "inside its leaf");
        }
        for (boolean leftHanded : new boolean[]{false, true}) {
            NoopBatch batch = new NoopBatch();
            batch.record(FRAME_PIECES);
            overlay.beginFrame();
            view.draw(batch, ControlsView.Mode.KEYBOARD, Language.ENGLISH, leftHanded);
            assertEquals(FRAME_PIECES, batch.drawnCount(), "the nine pieces of one frame");
            assertEquals((leftHanded ? BookPage.RIGHT : BookPage.LEFT) - ControlsView.FRAME_SIDE, batch.drawnX(0), "left handed " + leftHanded);
            assertEquals(ControlsView.FRAME_TOP, batch.drawnY(0));
        }
    }

    @Test void everyCellFitsItsColumnOnOneOrTwoLines() {
        for (Language language : Language.values())
            for (ControlsView.Mode mode : new ControlsView.Mode[]{ControlsView.Mode.KEYBOARD, ControlsView.Mode.GAMEPAD}) {
                boolean pad = mode == ControlsView.Mode.GAMEPAD;
                float label = pad ? ControlsView.PAD_LABEL_W : ControlsView.KEY_LABEL_W;
                float cell = BookPage.WIDTH - (pad ? ControlsView.PAD_VALUE_X : ControlsView.KEY_VALUE_X);
                for (String[] row : ControlsView.rows(mode, language)) {
                    assertTrue(overlay.bodyLines(row[0], label) <= ControlsView.MAX_CELL_LINES, language.code() + " " + row[0]);
                    assertTrue(overlay.bodyLines(row[1], cell) <= ControlsView.MAX_CELL_LINES, language.code() + " " + row[1]);
                    assertTrue(overlay.bodyLines(row[2], cell) <= ControlsView.MAX_CELL_LINES, language.code() + " " + row[2]);
                }
            }
    }

    @Test void drawingEveryModeAndHandAllocatesNothingPerFrame() {
        NoopBatch batch = new NoopBatch();
        for (ControlsView.Mode mode : ControlsView.Mode.values())
            for (boolean left : new boolean[]{false, true}) {
                double bytes = AllocationProbe.bytesPerFrame(i -> {
                    overlay.beginFrame();
                    view.draw(batch, mode, Language.ENGLISH, left);
                    overlay.flushText(batch);
                });
                assertTrue(bytes <= DRAW_CEILING_BYTES_PER_FRAME, mode + " left=" + left + ": " + bytes + " B/frame");
            }
    }
}
