package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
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

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The silver thread of the dialogue screen (#495, #773, D188): the first-death line ties it, drawn in on that line (so does the extra line
 * of the first pre-boss meeting of a player who has not died, {@code HEALER_TALE_THREAD_BOSS}); no other conversation
 * (the short pieces, the farewell, the pre-boss meeting, the victory scene, the boss-retry offer) shows it until that line has been told,
 * and each shows the whole thread from its opening after (author's decision, 2026-12-04).
 */
class HealerThreadTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final int RECORDED = 256;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final NoopBatch batch = new NoopBatch();
    private final TextureRegion threadLeft = new TextureRegion(), threadRight = new TextureRegion(), glint = new TextureRegion();
    private Level level;
    private Overlay overlay;
    private HealerDialogueView view;

    @BeforeEach void setUp() {
        harness.setUp();
        harness.font = new MetricsFont(FontSizes.DIALOGUE);
        level = harness.roomOf("forest-1", 3);
        overlay = new Overlay(harness.assets(), 640, 360, null);
        view = new HealerDialogueView(new Assets() { // tells the thread's and the glint's draws apart from the rest
            @Override public TextureRegion region(String path, float x, float y, float w, float h) {
                if (path.endsWith("dialogue-thread.png")) return x == 0f ? threadLeft : threadRight;
                return path.endsWith("dialogue-glint.png") ? glint : new TextureRegion();
            }
            @Override public TextureRegion region(String path, com.badlogic.gdx.graphics.Texture.TextureFilter filter) { return new TextureRegion(); }
            @Override public BitmapFont font(int size) { return harness.font; }
        });
    }
    @AfterEach void tearDown() { SoftDot.dispose(); Shaders.dispose(); harness.restoreGlobals(); }

    /** Every conversation but the first-death line, built before that line has been told (a player who has not died yet): no thread. */
    private static List<HealerDialogue> beforeTheFirstDeath() {
        return List.of(HealerDialogue.taleFairy(false), HealerDialogue.taleWitch(false), HealerDialogue.taleFire(false), HealerDialogue.taleDen(false), HealerDialogue.taleTablet(false), HealerDialogue.tutorialEnd(false),
            HealerDialogue.afterVictory(false), HealerDialogue.bossRetry(false),
            new HealerDialogue(false, false, false, false, false, true, false), new HealerDialogue(false, false, false, false, true, false, false));
    }

    /** The first pre-boss meetings of a player who has not died: the healer ties the thread on the extra line after Edgard's reply (#773, D188). */
    private static List<HealerDialogue> firstMeetingsOfAPlayerWhoNeverDied() {
        return List.of(new HealerDialogue(false, false, false, false, false, false, false), new HealerDialogue(true, true, true, true, false, false, false));
    }

    /** The conversations that show the whole thread from the opening once the first death was told. */
    private static List<HealerDialogue> laterConversations() {
        return List.of(HealerDialogue.taleFairy(true), HealerDialogue.taleWitch(true), HealerDialogue.taleFire(true), HealerDialogue.taleDen(true), HealerDialogue.taleTablet(true), HealerDialogue.tutorialEnd(true),
            HealerDialogue.afterVictory(true), HealerDialogue.bossRetry(true),
            new HealerDialogue(false, false, false, false, false, false, true), new HealerDialogue(false, false, false, false, false, true, true),
            new HealerDialogue(true, true, true, true, false, false, true), new HealerDialogue(false, false, false, false, true, false, true));
    }

    @Test void noConversationHasAThreadBeforeTheFirstDeathWasTold() {
        for (boolean instant : new boolean[]{false, true}) for (HealerDialogue scene : beforeTheFirstDeath()) {
            scene.setInstantText(instant);
            scene.update(HealerDialogue.OPEN_SECONDS);
            for (int press = 0; press < 20; press++) {
                scene.update(10f); // however long a line stays up
                assertEquals(0f, scene.threadTied(), "instant text " + instant + ": " + scene.kind() + " " + scene.currentLine());
                scene.advance(Language.ENGLISH);
            }
        }
    }

    @Test void theFirstMeetingOfAPlayerWhoNeverDiedTiesTheThreadOnItsThirdLine() {
        for (boolean instant : new boolean[]{false, true}) for (HealerDialogue meeting : firstMeetingsOfAPlayerWhoNeverDied()) {
            assertTrue(meeting.tiesThread());
            meeting.setInstantText(instant);
            meeting.update(HealerDialogue.OPEN_SECONDS);
            for (int line = 0; line < 2; line++) {
                Msg shown = meeting.currentLine();
                meeting.update(10f);
                assertEquals(0f, meeting.threadTied(), "line " + line + " " + shown + ": no thread before the healer ties it");
                for (int press = 0; press < 2 && meeting.currentLine() == shown; press++) meeting.advance(Language.ENGLISH); // reveal, then next
            }
            assertEquals(Msg.HEALER_TALE_THREAD_BOSS, meeting.currentLine(), "after the greeting and Edgard's reply");
            assertFalse(meeting.edgardSpeaking());
            assertEquals(instant ? 1f : 0f, meeting.threadTied(), "the tying starts on the line's first frame");
            if (!instant) {
                meeting.update(HealerDialogue.THREAD_TIE_SECONDS / 2f);
                assertEquals(.5f, meeting.threadTied(), .001f, "drawn in over THREAD_TIE_SECONDS, as on the first-death line");
                meeting.update(HealerDialogue.THREAD_TIE_SECONDS);
            }
            assertEquals(1f, meeting.threadTied());
            for (int press = 0; press < 4 && meeting.currentLine() == Msg.HEALER_TALE_THREAD_BOSS; press++) meeting.advance(Language.ENGLISH); // two pages
            assertNotEquals(Msg.HEALER_TALE_THREAD_BOSS, meeting.currentLine());
            assertEquals(1f, meeting.threadTied(), "whole for the rest of the meeting");
        }
    }

    @Test void onlyTheFirstMeetingOfAPlayerWhoNeverDiedHasTheLine() {
        for (boolean told : new boolean[]{false, true}) for (boolean paid : new boolean[]{false, true}) for (boolean returning : new boolean[]{false, true}) {
            HealerDialogue meeting = new HealerDialogue(true, true, true, false, paid, returning, told);
            boolean expected = !told && !paid && !returning;
            assertEquals(expected, meeting.tiesThread(), "told " + told + " paid " + paid + " returning " + returning);
            meeting.setInstantText(true);
            boolean seen = false;
            for (int press = 0; press < 8; press++) { seen |= meeting.currentLine() == Msg.HEALER_TALE_THREAD_BOSS; meeting.advance(Language.ENGLISH); }
            assertEquals(expected, seen, "told " + told + " paid " + paid + " returning " + returning);
        }
    }

    @Test void theFirstDeathLineIsTheOneThatTiesTheThread() {
        for (boolean instant : new boolean[]{false, true}) {
            HealerDialogue line = HealerDialogue.firstDeath();
            line.setInstantText(instant);
            line.update(HealerDialogue.OPEN_SECONDS);
            assertEquals(Msg.HEALER_FIRST_DEATH, line.currentLine());
            assertEquals(instant ? 1f : 0f, line.threadTied(), "instant text " + instant + ": the tying starts on the line, line 0");
        }
    }

    @Test void theTyingLineDrawsTheThreadInOverItsTimeAndKeepsItWhole() {
        HealerDialogue tale = HealerDialogue.firstDeath();
        tale.update(HealerDialogue.OPEN_SECONDS);
        assertEquals(0f, tale.threadTied(), "the line's first frame: nothing yet");
        tale.update(HealerDialogue.THREAD_TIE_SECONDS / 4f);
        assertEquals(.25f, tale.threadTied(), .001f);
        tale.advance(Language.ENGLISH); // the first press only shows the whole line: the draw-in goes on
        assertEquals(Msg.HEALER_FIRST_DEATH, tale.currentLine());
        assertEquals(.25f, tale.threadTied(), .001f);
        tale.update(HealerDialogue.THREAD_TIE_SECONDS / 4f);
        assertEquals(.5f, tale.threadTied(), .001f);
        tale.update(HealerDialogue.THREAD_TIE_SECONDS);
        assertEquals(1f, tale.threadTied());
        tale.update(10f);
        assertEquals(1f, tale.threadTied(), "tied for good");
    }

    @Test void instantTextTiesTheThreadOnTheLinesFirstFrame() {
        HealerDialogue tale = HealerDialogue.firstDeath();
        tale.setInstantText(true);
        assertEquals(1f, tale.threadTied(), "no motion with instant text");
        tale.update(HealerDialogue.OPEN_SECONDS + STEP);
        Drawn drawn = frame(tale);
        assertTrue(drawn.whole() && Float.isNaN(drawn.glintX()), "the thread is whole and still: no glint on the tying line with instant text");
    }

    @Test void everyLaterConversationHasTheThreadFromItsOpening() {
        for (HealerDialogue dialogue : laterConversations()) {
            assertEquals(1f, dialogue.threadTied(), dialogue.kind() + " before any update");
            dialogue.setInstantText(true);
            for (int press = 0; press < 20; press++) {
                dialogue.advance(Language.ENGLISH);
                assertEquals(1f, dialogue.threadTied(), dialogue.kind().name());
            }
        }
    }

    /** The left edge of the paid screen's arrival flash, the one glint that is not on the thread (D132). */
    private static final float FLASH_X = Math.round(HealerDialogueView.HEALER_CENTRE_X - HealerDialogueView.GLINT / 2f);

    /**
     * What one frame drew of the thread: the whole art, a left part of it ({@code part} px wide), the left edge of a glint drawn
     * anywhere but the arrival flash's place (NaN if none; a glint on the thread) and whether the arrival flash was drawn.
     */
    private record Drawn(boolean whole, float part, float glintX, boolean flash) {
        boolean nothing() { return !whole && part == 0f && Float.isNaN(glintX) && !flash; }
    }

    private Drawn frame(HealerDialogue dialogue) {
        batch.record(RECORDED);
        batch.resetCounts();
        overlay.beginFrame();
        view.render(batch, overlay, dialogue, Language.ENGLISH, level, new ArtifactInventory());
        overlay.flushText(batch);
        boolean left = false, right = false;
        float glintX = Float.NaN;
        boolean flash = false;
        for (int i = 0; i < batch.drawnCount(); i++) {
            left |= batch.drawnRegion(i) == threadLeft;
            right |= batch.drawnRegion(i) == threadRight;
            if (batch.drawnRegion(i) == glint) { if (batch.drawnX(i) == FLASH_X) flash = true; else glintX = batch.drawnX(i); }
        }
        assertTrue(batch.drawnCount() < RECORDED, "the log holds the whole frame");
        boolean whole = left && right; // the strand is its two ends
        float part = whole ? 0f : (left ? HealerDialogueView.THREAD_HALF : 0f) + (batch.croppedCount() > 0 ? batch.lastCroppedWidth() : 0f);
        return new Drawn(whole, part, glintX, flash);
    }

    @Test void theScreenShowsNeitherThreadNorGlintBeforeTheFirstDeathWasTold() {
        for (HealerDialogue scene : beforeTheFirstDeath()) {
            for (int line = 0; line < 4; line++) {
                for (int i = 0; i < 90; i++) {
                    scene.update(STEP);
                    assertTrue(frame(scene).nothing(), scene.kind() + " " + scene.currentLine() + " frame " + i);
                }
                scene.advance(Language.ENGLISH); // reveals the line if it is still typing
                if (scene.fullyRevealed(Language.ENGLISH)) scene.advance(Language.ENGLISH);
            }
        }
    }

    @Test void theFirstMeetingScreenDrawsNoThreadUntilItsThirdLineThenDrawsItInAndKeepsIt() {
        HealerDialogue meeting = firstMeetingsOfAPlayerWhoNeverDied().get(0);
        for (int line = 0; line < 2; line++) {
            for (int i = 0; i < 90; i++) { meeting.update(STEP); assertTrue(frame(meeting).nothing(), "line " + line + " frame " + i); }
            meeting.advance(Language.ENGLISH);
            if (meeting.fullyRevealed(Language.ENGLISH)) meeting.advance(Language.ENGLISH);
        }
        assertEquals(Msg.HEALER_TALE_THREAD_BOSS, meeting.currentLine());
        meeting.update(STEP);
        Drawn drawing = frame(meeting);
        assertTrue(!drawing.whole() && drawing.part() > 0f, "drawing in on the line");
        meeting.update(HealerDialogue.THREAD_TIE_SECONDS);
        assertTrue(frame(meeting).whole(), "whole once tied");
    }

    @Test void theThreadDrawsInFromEdgardWithTheGlintOnItsEndThenTheFinishedThreadCarriesNone() {
        HealerDialogue tale = HealerDialogue.firstDeath();
        tale.update(HealerDialogue.OPEN_SECONDS);
        int tying = Math.round(HealerDialogue.THREAD_TIE_SECONDS / STEP);
        float span = HealerDialogueView.THREAD_SPAN;
        float width = 0f, glintX = -1f;
        for (int i = 0; i < tying - 2; i++) {
            tale.update(STEP);
            Drawn drawn = frame(tale);
            assertFalse(drawn.whole(), "frame " + i);
            assertTrue(drawn.part() >= width && drawn.part() > 0f && drawn.part() <= span, "it only grows: " + drawn.part());
            assertTrue(drawn.glintX() >= glintX, "the glint rides the end towards the healer");
            width = drawn.part();
            glintX = drawn.glintX();
        }
        assertTrue(width > span * .9f, "nearly across by the end: " + width);
        for (int i = 0; i < 4; i++) tale.update(STEP);
        Drawn tied = frame(tale);
        assertTrue(tied.whole(), "whole once tied");
        assertTrue(Float.isNaN(tied.glintX()), "no glint runs back along the finished thread (#800)");
        for (int i = 0; i < 90; i++) { tale.update(STEP); assertTrue(Float.isNaN(frame(tale).glintX()), "frame " + i); }
        tale.update(10f);
        Drawn after = frame(tale);
        assertTrue(after.whole() && Float.isNaN(after.glintX()), "the glint is gone once the thread is tied");
    }

    /** #800 (D195): a plain line, spoken or listened to, typed out or instant, never draws the glint; only the tying and a hand-over do. */
    @Test void aPlainLineHasNoGlintOnTheThread() {
        for (boolean instant : new boolean[]{false, true}) for (HealerDialogue dialogue : laterConversations()) {
            dialogue.setInstantText(instant);
            dialogue.update(HealerDialogue.OPEN_SECONDS);
            for (int line = 0; line < 6; line++) {
                for (int i = 0; i < 100; i++) {
                    dialogue.update(STEP);
                    view.update(STEP, dialogue);
                    Drawn drawn = frame(dialogue);
                    boolean handOver = dialogue.currentLine() == Msg.HEALER_PAID; // only its arrival flash at the healer may show, never a glint on the thread
                    String where = "instant text " + instant + " " + dialogue.kind() + " " + dialogue.currentLine() + " frame " + i;
                    assertTrue(drawn.whole() && Float.isNaN(drawn.glintX()), where);
                    assertTrue(handOver || !drawn.flash(), where + ": a flash only on the hand-over line");
                }
                dialogue.advance(Language.ENGLISH); // reveals the line if it is still typing
                if (dialogue.fullyRevealed(Language.ENGLISH) && !dialogue.choosing()) dialogue.advance(Language.ENGLISH);
            }
        }
    }

    /** #800 (D195): the hand-over on the paid screen still flashes where the items land (D132), and that is the only glint of a finished thread. */
    @Test void aHandOverFlashesTheGlintWhereTheItemsLand() {
        HealerDialogue paid = new HealerDialogue(false, false, false, false, true, false, true);
        paid.update(HealerDialogue.OPEN_SECONDS);
        boolean flashed = false, early = false;
        for (int i = 0; i < 60 * 4; i++) {
            paid.update(STEP);
            view.update(STEP, paid);
            Drawn drawn = frame(paid);
            if (i < 20) early |= drawn.flash(); // the icons are still waiting at their rows
            flashed |= drawn.flash();
            assertTrue(Float.isNaN(drawn.glintX()), "the hand-over's light is the flash and the flights, never a glint on the thread: frame " + i);
        }
        assertFalse(early, "no flash before the first icon lands");
        assertTrue(flashed, "the arrival flash is on the healer");
    }

    @Test void aLaterConversationShowsTheThreadAsSoonAsTheScreenIsOpen() {
        for (HealerDialogue dialogue : laterConversations()) {
            dialogue.update(HealerDialogue.OPEN_SECONDS);
            dialogue.update(STEP);
            Drawn drawn = frame(dialogue);
            assertTrue(drawn.whole() && Float.isNaN(drawn.glintX()), dialogue.kind().name() + ": the thread without a glint");
        }
        HealerDialogue opening = HealerDialogue.tutorialEnd(true);
        opening.update(HealerDialogue.OPEN_SECONDS * .66f);
        Drawn drawn = frame(opening);
        assertTrue(drawn.part() > 0f && !drawn.whole() && Float.isNaN(drawn.glintX()), "it still draws in with the opening, without a glint");
    }

    /** #495: on a 390 px portrait phone (the D137 reference window) the 5 px glint was 3 CSS px and a tester missed it. */
    @Test void theGlintIsNoticeableOnAPortraitPhone() {
        TouchLayout phone = new TouchLayout(640, 360);
        phone.setPixelRatio(3f);
        phone.update(390 * 3, 844 * 3, true);
        float css = phone.cssPerUnit();
        assertTrue(HealerDialogueView.GLINT * css >= 7f, "glint CSS px: " + HealerDialogueView.GLINT * css);
    }

    /** The glint rides the thread (#903, D217): under the names' capitals and descenders, above the ingredients. */
    @Test void theGlintClearsTheNamesAndTheIngredients() {
        float half = HealerDialogueView.GLINT / 2f;
        float namesBottom = HealerDialogueView.NAME_TOP + FontSizes.CAP_HEIGHT + 3f; // the descender of the 12 px face
        float end = HealerDialogueView.THREAD_FROM + HealerDialogueView.THREAD_SPAN;
        for (float x = HealerDialogueView.THREAD_FROM; x <= end; x++) {
            float top = Math.round(HealerDialogueView.threadY(x) - half);
            assertTrue(top >= namesBottom, "under the names at " + x + ": " + top);
            assertTrue(top + HealerDialogueView.GLINT <= HealerDialogueView.CHECKLIST_Y, "above the ingredients at " + x);
        }
        assertEquals(HealerDialogueView.THREAD_Y0, HealerDialogueView.threadY(HealerDialogueView.THREAD_FROM), .001f);
        assertEquals(HealerDialogueView.THREAD_Y1, HealerDialogueView.threadY(end), .001f);
    }
}
