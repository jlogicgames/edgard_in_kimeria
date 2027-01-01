package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.BitmapFontCache;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.ArtifactInventory;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Msg;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.MetricsFont;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import com.jlogicsoftware.kimeria.world.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What the dialogue screen draws (D142, #616; a spread of the book, #903): two still portraits filling their openings, no pointer
 * at the speaker, each name under its portrait and every page of words on the right leaf, measured on the glyph quads the font laid out.
 */
class HealerDialogueViewTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final int RECORDED = 256, CANVAS = 256;
    /** x, y, colour, u, v; the corners of a glyph quad come bottom-left first. */
    private static final int VERTEX_FLOATS = 5, VERTEX_Y = 1;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final NoopBatch batch = new NoopBatch();
    private final TextureRegion edgard = canvas(), healer = canvas();
    private final List<String> paths = new ArrayList<>();
    private Level level;
    private Overlay overlay;
    private HealerDialogueView view;

    @BeforeEach void setUp() {
        harness.setUp();
        harness.font = new MetricsFont(FontSizes.DIALOGUE);
        level = harness.roomOf("forest-1", 3);
        BitmapFont words = new MetricsFont(FontSizes.DIALOGUE), labels = new MetricsFont(FontSizes.LABEL);
        Assets assets = new Assets() {
            @Override public TextureRegion region(String path, float x, float y, float w, float h) { paths.add(path); return new TextureRegion(); }
            @Override public TextureRegion region(String path, Texture.TextureFilter filter) {
                paths.add(path);
                return path.endsWith("portraits/edgard.png") ? edgard : path.endsWith("portraits/healer.png") ? healer : new TextureRegion();
            }
            @Override public BitmapFont font(int size) { return size == FontSizes.DIALOGUE ? words : labels; }
        };
        overlay = new Overlay(harness.assets(), 640, 360, null);
        view = new HealerDialogueView(assets);
    }
    @AfterEach void tearDown() { SoftDot.dispose(); Shaders.dispose(); harness.restoreGlobals(); }

    /** A portrait's shipped canvas size, without a texture. */
    private static TextureRegion canvas() {
        return new TextureRegion() {
            @Override public int getRegionWidth() { return CANVAS; }
            @Override public int getRegionHeight() { return CANVAS; }
        };
    }

    private void frame(HealerDialogue dialogue, Language language) {
        batch.record(RECORDED);
        overlay.beginFrame();
        view.render(batch, overlay, dialogue, language, level, new ArtifactInventory());
        overlay.flushText(batch);
    }

    private float[] drawnAt(TextureRegion region) {
        for (int i = 0; i < batch.drawnCount(); i++)
            if (batch.drawnRegion(i) == region) return new float[]{batch.drawnX(i), batch.drawnY(i)};
        return fail("not drawn");
    }

    /** Neither portrait moves, whoever speaks, over several of the old 1.2 s periods; both fill their openings. */
    @Test void thePortraitsStandStill() {
        float opening = HealerDialogueView.WINDOW - HealerDialogueView.BAND * 2f;
        assertEquals(opening, HealerDialogueView.PORTRAIT, "the portrait fills the opening: no air for a bob");
        HealerDialogue tale = HealerDialogue.tutorialEnd(true); // healer, Edgard, healer, healer
        tale.update(HealerDialogue.OPEN_SECONDS);
        float top = HealerDialogueView.WINDOW_Y + HealerDialogueView.BAND;
        boolean edgardSpoke = false, healerSpoke = false;
        for (int i = 0; i < 360; i++) {
            if (i == 180) { tale.advance(Language.ENGLISH); tale.advance(Language.ENGLISH); }
            tale.update(STEP);
            frame(tale, Language.ENGLISH);
            assertArrayEquals(new float[]{HealerDialogueView.EDGARD_WINDOW_X + HealerDialogueView.BAND, top}, drawnAt(edgard), "Edgard, frame " + i);
            assertArrayEquals(new float[]{HealerDialogueView.HEALER_WINDOW_X + HealerDialogueView.BAND, top}, drawnAt(healer), "healer, frame " + i);
            if (tale.edgardSpeaking()) edgardSpoke = true; else healerSpoke = true;
        }
        assertTrue(edgardSpoke && healerSpoke, "both sides were the speaker");
    }

    private static String written(BitmapFontCache block) {
        StringBuilder text = new StringBuilder();
        for (com.badlogic.gdx.graphics.g2d.GlyphLayout layout : block.getLayouts())
            for (com.badlogic.gdx.graphics.g2d.GlyphLayout.GlyphRun run : layout.runs)
                for (BitmapFont.Glyph glyph : run.glyphs) text.append((char) glyph.id);
        return text.toString();
    }

    /** The numbers on the pages of a scene, in order; "-" for a page without one. */
    private List<String> numbers(HealerDialogue scene, Language language) {
        List<String> numbers = new ArrayList<>();
        scene.setInstantText(true);
        scene.update(HealerDialogue.OPEN_SECONDS);
        do {
            frame(scene, language);
            numbers.add(view.numberBlock() == null ? "-" : written(view.numberBlock()));
        } while (scene.advance(language) == null && !scene.choosing());
        return numbers;
    }

    /** #1227, D328, #1251: the healer's words are pages of the book, the fairy right after the opening's four, with the number each has in "Tale so far"; what is no page carries none. */
    @Test void theHealersWordsCarryTheirPageNumberInEveryLanguage() {
        for (Language language : Language.values()) {
            assertEquals(List.of("5/36", "6/36"), numbers(HealerDialogue.taleFairy(false), language));
            assertEquals(List.of("7/36", "8/36"), numbers(HealerDialogue.firstDeath(), language));
            assertEquals(List.of("9/36", "10/36", "11/36", "12/36", "13/36"), numbers(HealerDialogue.tutorialEnd(true), language));
            assertEquals(List.of("14/36"), numbers(HealerDialogue.taleWitch(true), language));
            assertEquals(List.of("23/36", "24/36"), numbers(HealerDialogue.taleFire(true), language));
            assertEquals(List.of("29/36", "30/36"), numbers(HealerDialogue.taleDen(true), language));
            assertEquals(List.of("33/36", "34/36"), numbers(HealerDialogue.taleTablet(true), language));
            assertFalse(String.join("", numbers(HealerDialogue.bossRetry(true), language)).contains("/"), "the retry offer is no page");
            assertFalse(String.join("", numbers(HealerDialogue.afterVictory(true), language)).contains("/"), "the victory's words are no page yet");
            HealerDialogue meeting = new HealerDialogue(false, false, false, false, false, false, false);
            List<String> met = numbers(meeting, language);
            assertTrue(met.contains("7/36") && met.contains("8/36"), language + ": the thread tied before the boss lies on the thread's pages: " + met);
            assertTrue(met.contains("-"), "and the trade has no number");
        }
    }

    /** #763: the boss-retry offer draws its two lines and then its two choices in every language, with no checklist; a tap lands on either button. */
    @Test void theBossRetryOfferDrawsItsLinesAndTwoChoices() {
        for (Language language : Language.values()) {
            HealerDialogue offer = HealerDialogue.bossRetry(true);
            offer.setInstantText(true);
            offer.update(HealerDialogue.OPEN_SECONDS);
            frame(offer, language);
            assertTrue(view.lineBlock().getVertexCount(0) > 0, language + ": the first line is drawn");
            for (int press = 0; press < 6 && !offer.choosing(); press++) {
                offer.advance(language);
                frame(offer, language);
            }
            assertTrue(offer.choosing());
            assertEquals(0, view.choiceAt(new com.badlogic.gdx.math.Vector2(HealerDialogueView.LINE_X + 4, HealerDialogueView.CHOICE_Y + 4), 2));
            assertEquals(1, view.choiceAt(new com.badlogic.gdx.math.Vector2(HealerDialogueView.LINE_X + 4,
                HealerDialogueView.CHOICE_Y + HealerDialogueView.CHOICE_STEP + 4), 2), language + ": the second row");
        }
    }

    /** D304: the way back, the fireballs and the fight are three rows of the right leaf, and the fireballs' row says its price in coins. */
    @Test void theFireballsStandBesideTheOtherChoicesWithTheirPrice() {
        for (Language language : Language.values()) {
            HealerDialogue meeting = new HealerDialogue(true, false, true, false, false, true, true, true);
            meeting.setInstantText(true);
            meeting.update(HealerDialogue.OPEN_SECONDS);
            for (int press = 0; press < 12 && !meeting.choosing(); press++) { meeting.advance(language); frame(meeting, language); }
            assertTrue(meeting.choosing());
            frame(meeting, language);
            assertEquals(3, meeting.choices().size());
            assertEquals(Msg.HEALER_BUY_FIREBALLS.t(language) + ": 5", HealerDialogueView.choiceText(HealerDialogue.Choice.FIREBALLS, language, 5), "the price follows the words");
            assertEquals(Msg.HEALER_FIGHT.t(language), HealerDialogueView.choiceText(HealerDialogue.Choice.FIGHT, language, 5), "no other row carries a number");
            for (int row = 0; row < 3; row++) {
                float top = HealerDialogueView.choiceTop(row, 3);
                assertTrue(top >= BookPage.TOP && top + HealerDialogueView.rowStep(3) <= BookPage.BOTTOM, language + " row " + row + " on the page");
                assertEquals(row, view.choiceAt(new com.badlogic.gdx.math.Vector2(HealerDialogueView.LINE_X + 4, top + 4), 3));
            }
        }
    }

    /** D304: a purchase in a paid scene takes a choice away; the next frame lays out the choices that are left, not the ones it had. */
    @Test void aPurchaseInAPaidSceneRebuildsTheChoices() {
        HealerDialogue paid = new HealerDialogue(false, false, true, false, true, false, true, true);
        paid.setInstantText(true);
        paid.update(HealerDialogue.OPEN_SECONDS);
        for (int press = 0; press < 6 && !paid.choosing(); press++) { paid.advance(Language.ENGLISH); frame(paid, Language.ENGLISH); }
        frame(paid, Language.ENGLISH);
        assertEquals(2, paid.choices().size());
        assertEquals(paid.choices(), view.builtChoices(), "the rows on screen are the dialogue's choices");
        float before = view.builtChoiceTextTop(0);
        paid.boughtFireballs();
        frame(paid, Language.ENGLISH);
        assertEquals(1, paid.choices().size());
        assertEquals(List.of(HealerDialogue.Choice.FIGHT), view.builtChoices(), "the fireballs' row is gone from what is laid out, not only from the list");
        assertNotEquals(before, view.builtChoiceTextTop(0), "and the one row that is left is laid out alone");
        assertEquals(0, view.choiceAt(new com.badlogic.gdx.math.Vector2(HealerDialogueView.LINE_X + 4, HealerDialogueView.choiceTop(0, 1) + 4), 1), "one choice again, between the two rows");
    }

    /** The highlight alone names the speaker: the view asks for no pointer art. */
    @Test void nothingPointsAtTheSpeaker() {
        HealerDialogue tale = HealerDialogue.taleFairy(true);
        tale.update(HealerDialogue.OPEN_SECONDS);
        frame(tale, Language.ENGLISH);
        assertTrue(paths.stream().anyMatch(p -> p.endsWith("dialogue-window.png")), "the frame art was loaded: " + paths);
        assertTrue(paths.stream().noneMatch(p -> p.contains("notch")), "no notch: " + paths);
    }

    /** Every conversation, each built anew: the view walks its lines. */
    private static HealerDialogue[] everyConversation() {
        return new HealerDialogue[]{HealerDialogue.taleFairy(true), HealerDialogue.taleWitch(true), HealerDialogue.taleFire(true), HealerDialogue.taleDen(true), HealerDialogue.taleTablet(true), HealerDialogue.tutorialEnd(true),
            HealerDialogue.firstDeath(), HealerDialogue.bossRetry(true), HealerDialogue.afterVictory(true), new HealerDialogue(false, false, false, false, false, false, false),
            new HealerDialogue(false, false, false, false, false, false, true), new HealerDialogue(false, false, false, false, false, true, true),
            new HealerDialogue(true, true, true, true, false, false, true), new HealerDialogue(false, false, false, false, true, false, true),
            new HealerDialogue(true, true, true, true, false, true, true, true), new HealerDialogue(true, false, true, false, false, true, true, true),
            new HealerDialogue(false, false, true, false, true, false, true, true)};
    }

    /** x from, x to, top, bottom (Y down) of a block's glyph quads. */
    private static float[] bounds(BitmapFontCache block) {
        float[] vertices = block.getVertices(0);
        int count = block.getVertexCount(0);
        float left = Float.MAX_VALUE, right = -Float.MAX_VALUE, top = Float.MAX_VALUE, bottom = -Float.MAX_VALUE;
        for (int i = 0; i < count; i += VERTEX_FLOATS) {
            left = Math.min(left, vertices[i]);
            right = Math.max(right, vertices[i]);
            float fromTop = HealerDialogueView.SCREEN_H - vertices[i + VERTEX_Y];
            top = Math.min(top, fromTop);
            bottom = Math.max(bottom, fromTop);
        }
        return new float[]{left, right, top, bottom};
    }

    /** D217: whoever speaks, every page of every line is written on the right leaf, inside its column, in every script and language. */
    @Test void everyPageStandsOnTheRightLeaf() {
        boolean edgardSpoke = false, twoPages = false;
        for (Language language : Language.values()) {
            for (HealerDialogue dialogue : everyConversation()) {
                dialogue.setInstantText(true);
                dialogue.update(HealerDialogue.OPEN_SECONDS);
                for (int press = 0; press < 20; press++) {
                    frame(dialogue, language);
                    edgardSpoke |= dialogue.edgardSpeaking();
                    twoPages |= dialogue.page() > 0;
                    float[] at = bounds(view.lineBlock());
                    String what = language + " " + dialogue.currentLine() + " page " + dialogue.page() + ": " + java.util.Arrays.toString(at);
                    assertTrue(at[0] >= HealerDialogueView.LINE_X - 1f && at[0] <= HealerDialogueView.LINE_X + 4f, what + ": starts at the column's left");
                    assertTrue(at[1] <= HealerDialogueView.LINE_X + HealerDialogueView.LINE_W + 1f, what + ": inside the column");
                    assertTrue(at[2] >= HealerDialogueView.LINE_TOP - 8f, what + ": from the top of the page");
                    assertTrue(at[3] <= BookPage.BOTTOM, what + ": above the foot of the page");
                    if (dialogue.advance(language) != null || dialogue.choosing()) break;
                }
            }
        }
        assertTrue(edgardSpoke && twoPages, "Edgard's words and a second page were seen");
    }

    /** #903: each name stands centred under its portrait window, above the thread. */
    @Test void everyNameStandsCentredUnderItsWindow() {
        for (HealerDialogue dialogue : new HealerDialogue[]{HealerDialogue.taleFairy(true), new HealerDialogue(false, false, false, false, false, false, true)}) {
            dialogue.update(HealerDialogue.OPEN_SECONDS);
            for (Language language : Language.values()) {
                frame(dialogue, language);
                for (boolean edgardName : new boolean[]{true, false}) {
                    String what = language + (edgardName ? " Edgard " : " healer ") + dialogue.kind();
                    float window = edgardName ? HealerDialogueView.EDGARD_WINDOW_X : HealerDialogueView.HEALER_WINDOW_X;
                    float[] at = bounds(view.nameBlock(edgardName));
                    assertEquals(window + HealerDialogueView.WINDOW / 2f, (at[0] + at[1]) / 2f, 1.5f, what + ": centred");
                    assertTrue(at[2] >= HealerDialogueView.WINDOW_Y + HealerDialogueView.WINDOW, what + ": under the window " + at[2]);
                    assertTrue(at[3] <= HealerDialogueView.THREAD_Y + 4f, what + ": above the thread " + at[3]); // its art's first 4 rows are empty
                }
            }
        }
    }

    /** #903, D217: the meeting before the boss shows the three ingredients in a row under the thread, each count under its icon. */
    @Test void theIngredientsStandInARowOnTheLeftLeaf() {
        assertEquals("1/1", HealerDialogueView.countText(0, true, false, 12, 14));
        assertEquals("0/1", HealerDialogueView.countText(1, true, false, 12, 14));
        assertEquals("12/14", HealerDialogueView.countText(2, true, false, 12, 14));
        assertTrue(HealerDialogueView.CHECKLIST_Y >= HealerDialogueView.THREAD_Y + HealerDialogueView.THREAD_H, "under the thread");
        assertTrue(HealerDialogueView.COUNT_TOP >= HealerDialogueView.CHECKLIST_Y + HealerDialogueView.ROW_ICON, "counts under the icons");
        assertTrue(HealerDialogueView.COUNT_W <= HealerDialogueView.ROW_STEP, "counts apart");
        float first = HealerDialogueView.itemX(0) + (HealerDialogueView.ROW_ICON - HealerDialogueView.COUNT_W) / 2f;
        float last = HealerDialogueView.itemX(2) + (HealerDialogueView.ROW_ICON + HealerDialogueView.COUNT_W) / 2f;
        assertTrue(first >= BookPage.LEFT - 4f && last <= BookPage.LEFT + BookPage.WIDTH + 4f, "on the left leaf: " + first + " to " + last);
    }
}
