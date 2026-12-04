package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.ArtifactInventory;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.MetricsFont;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import com.jlogicsoftware.kimeria.world.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

/**
 * D137 (#491), redone by D185 (#771): no text is drawn below the minimum on-screen glyph on a small picture. The picture's scale comes from the real
 * {@link TouchLayout} at the three reference touch windows (CSS pixels, device pixel ratio 3 as on a phone), the fonts the views
 * ask for come from the real views, and every size they ask for, times that scale, must reach the floors {@link FontSizes#MIN_CAP_CSS_PX} (capital
 * height) and {@link FontSizes#MIN_STROKE_CSS_PX} (stroke width). Both are measured on the glyph, not on the em box (the old 11 CSS px counted the
 * face's empty margin), and {@link #theFloorsAreTheBakedGlyphsOwnMeasure} reads them off the baked file.
 *
 * <p>Measured apart: the portrait strip's rotate prompt ({@link FontSizes#ROTATE_PROMPT}, D140, #493), the only text of {@code TouchControls} since the
 * buttons show pictograms (D138, #492). It is drawn in the strip's own units, not the picture's, so {@link #theRotatePromptIsLargeInTheStripAtEveryPortraitWindow}
 * measures it there. The screens built here may ask for the same baked size (the title's, 24), which is why the test below also measures it at the picture's
 * scale; it is the prompt's own scale that counts for the prompt.
 */
class TextMinimumSizeTest {
    /** A window in CSS pixels, with its device pixel ratio and whether it has a touch screen. */
    private record Window(String name, int width, int height, int ratio, boolean touch) { }

    /** The three windows of #491: a portrait phone and a phone in landscape, with and without the browser's toolbars. */
    private static final Window[] REFERENCE = {
        new Window("390x844 portrait", 390, 844, 3, true),
        new Window("844x390 landscape", 844, 390, 3, true),
        new Window("844x330 landscape with toolbars", 844, 330, 3, true)};
    /** Other windows the rule covers: the narrowest portrait the rule is stated for, a 16:9 touch window, small and large desktop windows. */
    private static final Window[] OTHERS = {
        new Window("384x832 narrowest portrait", 384, 832, 3, true),
        new Window("640x360 touch", 640, 360, 2, true),
        new Window("480x270 desktop", 480, 270, 1, false),
        new Window("640x360 desktop", 640, 360, 1, false),
        new Window("1280x720 desktop", 1280, 720, 1, false)};

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final NoopBatch batch = new NoopBatch();

    @BeforeEach void setUp() { harness.setUp(); harness.font = new MetricsFont(FontSizes.DIALOGUE); }
    @AfterEach void tearDown() { SoftDot.dispose(); Shaders.dispose(); harness.restoreGlobals(); }

    /** The picture's CSS pixels per unit, from the layout the game uses. */
    private static float cssPerUnit(Window window) {
        TouchLayout layout = new TouchLayout(640, 360);
        layout.setPixelRatio(window.ratio());
        layout.update(window.width() * window.ratio(), window.height() * window.ratio(), window.touch());
        return layout.cssPerUnit();
    }

    /** An assets stub that records every font size asked for and gives the real glyph metrics without a texture. */
    private static final class RecordingAssets extends Assets {
        final Set<Integer> sizes = new TreeSet<>();
        @Override public BitmapFont font(int size) { sizes.add(size); return new MetricsFont(size); }
        @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new TextureRegion(); }
        @Override public TextureRegion region(String path, Texture.TextureFilter filter) { return new TextureRegion(); }
    }

    /** The views of every text screen the minimum covers, built on {@code assets}; one frame of each draws (and so fetches) its fonts. */
    private final class Screens {
        final Overlay overlay;
        final Hud hud;
        final ControlsView controls;
        final HealerDialogueView dialogue;
        final HealerDialogue preBoss = new HealerDialogue(false, false, false, false, false, false, true), tale = HealerDialogue.taleFairy(true), retry = HealerDialogue.bossRetry(true);
        final Level level = harness.roomOf("forest-1", 3);
        final ArtifactInventory inventory = new ArtifactInventory();

        Screens(Assets assets) {
            overlay = new Overlay(assets, 640, 360, null);
            hud = new Hud(assets, harness.game(), 640, 360);
            controls = new ControlsView(assets, overlay);
            dialogue = new HealerDialogueView(assets);
            preBoss.setInstantText(true);
            tale.setInstantText(true);
            retry.setInstantText(true);
        }

        /** Both dialogues opened (their frame, thread and box whole), then one drawn frame. */
        void frame() {
            for (HealerDialogue talk : new HealerDialogue[]{preBoss, tale, retry}) for (int i = 0; i < 40; i++) talk.update(1f / 60f);
            draw();
        }

        /** One drawn frame of the HUD, the Controls table and both dialogue screens, with the text pass. */
        void draw() {
            overlay.beginFrame();
            hud.render(batch, null, false, null, "60 FPS");
            controls.draw(batch, ControlsView.Mode.KEYBOARD, Language.ENGLISH, false);
            for (HealerDialogue talk : new HealerDialogue[]{preBoss, tale, retry}) dialogue.render(batch, overlay, talk, Language.ENGLISH, level, inventory);
            overlay.flushText(batch);
        }
    }

    /** The sizes every screen asks for: the text size of the face and its double. */
    private static Set<Integer> expectedSizes() {
        Set<Integer> sizes = new TreeSet<>();
        for (int size : new int[]{FontSizes.LABEL, FontSizes.BODY, FontSizes.DIALOGUE, FontSizes.BUTTON, FontSizes.TITLE, FontSizes.STORY,
            FontSizes.ZONE, FontSizes.COUNT}) sizes.add(size);
        return sizes;
    }

    /** The measurement D137 records: the picture's scale at each reference window (844 / 848 and 330 / 360 are the side-bar layout, D56). */
    @Test void theReferenceWindowsDrawThePictureAtTheScalesTheDecisionRecords() {
        assertEquals(390f / 640f, cssPerUnit(REFERENCE[0]), 1e-4f, "portrait: the picture fills the width");
        assertEquals(844f / 848f, cssPerUnit(REFERENCE[1]), 1e-4f, "landscape: side bars of 104 units each take the rest of the width");
        assertEquals(330f / 360f, cssPerUnit(REFERENCE[2]), 1e-4f, "landscape with toolbars: the height rules");
    }

    @Test void everyFontTheScreensAskForReachesTheMinimumAtTheReferenceWindows() {
        for (Window window : REFERENCE) assertMinimum(window);
    }

    @Test void everyFontTheScreensAskForReachesTheMinimumAtTheOtherWindowsToo() {
        for (Window window : OTHERS) assertMinimum(window);
    }

    private void assertMinimum(Window window) {
        float css = cssPerUnit(window);
        assertTrue(css >= FontSizes.MIN_RULE_FROM_CSS_PER_UNIT - 1e-4f, window.name() + " is inside the rule's range: " + css);
        RecordingAssets assets = new RecordingAssets();
        new Screens(assets).frame();
        assertEquals(expectedSizes(), assets.sizes, window.name() + ": the screens ask for these fonts and no others");
        for (int size : assets.sizes)
            assertTrue(FontSizes.meetsMinimum(size, css), window.name() + ": " + size + " px text has a capital of " + FontSizes.capOnScreen(size, css)
                + " CSS px and strokes of " + FontSizes.strokeOnScreen(size, css) + " at " + css + " per unit, below "
                + FontSizes.MIN_CAP_CSS_PX + " and " + FontSizes.MIN_STROKE_CSS_PX);
    }

    /**
     * D140 (#493): the prompt is drawn in the strip's units, as wide as the window in 360 units, so its on-screen size is the baked size times the window
     * width over 360. The floors of D185 hold, and the prompt is large: its capital is at least twice the floor and at least the title's size on a 640 px
     * picture, so it cannot be missed. The width is that of the narrowest portrait window the strip exists in (the strip is as wide as the window, so
     * the prompt never gets smaller than the 24 px it is baked at).
     */
    @Test void theRotatePromptIsLargeInTheStripAtEveryPortraitWindow() {
        for (Window window : new Window[]{REFERENCE[0], OTHERS[0], new Window("360x800 phone", 360, 800, 3, true), new Window("412x915 phone", 412, 915, 3, true)}) {
            TouchLayout layout = new TouchLayout(640, 360);
            layout.setPixelRatio(window.ratio());
            layout.update(window.width() * window.ratio(), window.height() * window.ratio(), true);
            assertTrue(layout.portrait(), window.name());
            float css = window.width() / TouchLayout.SPACE_WIDTH;
            assertTrue(FontSizes.meetsMinimum(FontSizes.ROTATE_PROMPT, css), window.name() + ": the rotate prompt's glyph is under the floors");
            assertTrue(FontSizes.capOnScreen(FontSizes.ROTATE_PROMPT, css) >= 2 * FontSizes.MIN_CAP_CSS_PX, window.name() + ": the rotate prompt is large: capital "
                + FontSizes.capOnScreen(FontSizes.ROTATE_PROMPT, css) + " CSS px");
            assertTrue(FontSizes.ROTATE_PROMPT * css >= FontSizes.TITLE * 0.99f, window.name() + ": at least the title's size on a 640 px picture: " + FontSizes.ROTATE_PROMPT * css);
        }
    }

    /** The measurement D185 records, printed: the glyph the face gives at each reference window, and what QuestSquare gave there. */
    @Test void printTheOnScreenGlyphsBeforeAndAfter() {
        for (Window window : REFERENCE) {
            float css = cssPerUnit(window);
            System.out.printf("TEXT %s scale %.3f: capital %.1f CSS px (QuestSquare 18: %.1f), stroke %.2f (QuestSquare: %.2f)%n", window.name(), css,
                FontSizes.capOnScreen(FontSizes.TEXT, css), QUEST_SQUARE_18_CAP * css, FontSizes.strokeOnScreen(FontSizes.TEXT, css), QUEST_SQUARE_STROKE * css);
        }
    }

    /** QuestSquare 18, the body size of a small picture before D185: capital 8 px, strokes 1 px (measured in #771). */
    private static final int QUEST_SQUARE_18_CAP = 8, QUEST_SQUARE_STROKE = 1;

    /** The new rule would have caught the report: QuestSquare's 18 px body is under both floors on the portrait phone, and D137's em box passed it. */
    @Test void theOldFaceWouldFailOnThePortraitPhone() {
        float css = cssPerUnit(REFERENCE[0]);
        assertTrue(18 * css >= 10.9f, "the old em box rule: 18 px text is " + 18 * css + " CSS px, which passed 11 rounded");
        assertTrue(QUEST_SQUARE_18_CAP * css < FontSizes.MIN_CAP_CSS_PX, "capital " + QUEST_SQUARE_18_CAP * css);
        assertTrue(QUEST_SQUARE_STROKE * css < FontSizes.MIN_STROKE_CSS_PX, "stroke " + QUEST_SQUARE_STROKE * css);
        assertTrue(FontSizes.meetsMinimum(FontSizes.TEXT, css), "the new face passes at the same scale");
    }

    /** The rule is stated down to a 0.6 scale; at exactly that scale the text size reaches both floors, and below it it does not. */
    @Test void theRuleHoldsAtItsStatedLimit() {
        for (int size : expectedSizes()) assertTrue(FontSizes.meetsMinimum(size, FontSizes.MIN_RULE_FROM_CSS_PER_UNIT), size + " px");
        assertFalse(FontSizes.meetsMinimum(FontSizes.TEXT, 0.55f), "below the limit the text is under the floors: the rule says where it stops");
    }

    /**
     * The floors are the baked glyph's own measure: the capital H of KimeriaChip-12 is {@link FontSizes#CAP_HEIGHT} rows tall and its stem
     * {@link FontSizes#STROKE_WIDTH} columns wide, and the 24 px bake is exactly twice that (whole pixels on the grid).
     */
    @Test void theFloorsAreTheBakedGlyphsOwnMeasure() throws Exception {
        for (int size : new int[]{FontSizes.TEXT, FontSizes.LARGE}) {
            String path = "fonts/generated/KimeriaChip-" + size + ".fnt";
            BitmapFont.BitmapFontData data = new BitmapFont.BitmapFontData(new com.badlogic.gdx.backends.headless.HeadlessFiles().internal(path), false);
            BitmapFont.Glyph h = data.getGlyph('H');
            int scale = size / FontSizes.TEXT;
            assertEquals(FontSizes.CAP_HEIGHT * scale, h.height, "capital H height at " + size);
            java.awt.image.BufferedImage page = javax.imageio.ImageIO.read(new com.badlogic.gdx.backends.headless.HeadlessFiles().internal(data.imagePaths[0]).read());
            int y = h.srcY + scale, run = 0; // a row inside the top serif-free part of the letter: the first ink run is the left stem
            while (run < h.width && (page.getRGB(h.srcX + run, y) >>> 24) != 0) run++;
            assertEquals(FontSizes.STROKE_WIDTH * scale, run, "stem width of H at " + size);
        }
    }

    /** #491: the menu hint keeps a margin from the bottom edge (its baseline was 6 units above it, 3.7 CSS px on a 390 px phone). */
    @Test void theMenuHintKeepsAMarginFromTheBottomEdge() {
        float textHeight = new MetricsFont(FontSizes.LABEL).getCapHeight();
        float top = Overlay.hintTop(360f - Overlay.HINT_BOTTOM_MARGIN, textHeight, 360f);
        float baseline = top + textHeight;
        assertTrue(360f - baseline >= Overlay.HINT_BOTTOM_MARGIN - 1e-3f, "baseline " + baseline + " leaves " + (360f - baseline) + " units");
        assertEquals(Overlay.HINT_BOTTOM_MARGIN, 360f - baseline, 1e-3f, "a request at the old position is lifted to the margin");
        assertTrue(Overlay.HINT_BOTTOM_MARGIN >= 12f);
        float onPhone = Overlay.HINT_BOTTOM_MARGIN * cssPerUnit(REFERENCE[0]);
        assertTrue(onPhone >= 7f, "at least 7 CSS px on the 390 px phone: " + onPhone);
        assertEquals(100f, Overlay.hintTop(100f, 10f, 360f), 0f, "a hint that is already high enough stays where it was asked");
    }
}
