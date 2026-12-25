package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.ArtifactInventory;
import com.jlogicsoftware.kimeria.effects.KimeriaParticleSystem;
import com.jlogicsoftware.kimeria.effects.MeltFx;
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

/** The healer screen's paper cut-outs (D132, D318): the fairy, the hand-over and the elixir, one figure moved at a time. All cosmetic. */
class HealerFlightsTest {
    private static final int MOST_FRAMES = 240;
    private static final float STEP = HeadlessLevelHarness.STEP, MOST_SECONDS = 2.5f, MID_FIRST_HOP = .12f;
    private static final int MID_MELT_FRAMES = 12;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final NoopBatch batch = new NoopBatch();

    @BeforeEach void setUp() { harness.setUp(); harness.font = new MetricsFont(FontSizes.DIALOGUE); }
    @AfterEach void tearDown() { SoftDot.dispose(); Shaders.dispose(); harness.restoreGlobals(); }

    private static void frame(HealerDialogueView view, Overlay overlay, NoopBatch batch, HealerDialogue dialogue, Level level,
                              ArtifactInventory inventory, boolean running, List<String> sounds) {
        if (running) {
            dialogue.update(STEP);
            view.update(STEP, dialogue);
            String sound = view.takeSound();
            if (sound != null) sounds.add(sound);
        }
        overlay.beginFrame();
        view.render(batch, overlay, dialogue, Language.ENGLISH, level, inventory);
        overlay.flushText(batch);
    }

    @Test void thePaidScreenHandsTheItemsOverThenTheElixirAndTouchesNoState() {
        Level level = harness.roomOf("forest-1", 3);
        ArtifactInventory inventory = new ArtifactInventory();
        List<ArtifactInventory.Pickup> before = List.copyOf(inventory.items());
        Overlay overlay = new Overlay(harness.assets(), 640, 360, null);
        HealerDialogueView view = new HealerDialogueView(harness.assets());
        HealerDialogue paid = new HealerDialogue(false, false, false, false, true, false, true);
        List<String> sounds = new ArrayList<>();
        int peak = 0;
        for (int i = 0; i < 60 * 4; i++) {
            frame(view, overlay, batch, paid, level, inventory, true, sounds);
            peak = Math.max(peak, moving(view));
        }
        assertEquals(List.of("handover", "handover", "handover", "elixir"), sounds, "three arrivals at the healer, then the elixir at Edgard");
        assertEquals(1, peak, "one hand: never two figures on the move");
        assertEquals(4, view.moves().count(), "three items and the elixir");
        assertEquals(0, moving(view), "all set down by 4 s");
        assertEquals(before, inventory.items(), "a flight never reads or writes the inventory");
        assertFalse(paid.choosing() && paid.choices().isEmpty());
    }

    @Test void theRowIconsWaitAtTheirRowsUntilTheyTakeOff() {
        Level level = harness.roomOf("forest-1", 3);
        Overlay overlay = new Overlay(harness.assets(), 640, 360, null);
        HealerDialogueView view = new HealerDialogueView(harness.assets());
        HealerDialogue paid = new HealerDialogue(false, false, false, false, true, false, true);
        List<String> sounds = new ArrayList<>();
        for (int i = 0; i < 6; i++) frame(view, overlay, batch, paid, level, new ArtifactInventory(), true, sounds);
        for (int slot = 0; slot < HealerDialogueView.ROWS; slot++)
            assertTrue(view.moves().waiting(slot), "icon " + slot + " lies in its row at 0.1 s: the bat is lifted at 0.55 s");
        assertEquals(List.of(), sounds);
    }

    @Test void instantTextShowsEverythingInPlaceAndPlaysTheElixirSoundOnce() {
        Level level = harness.roomOf("forest-1", 3);
        Overlay overlay = new Overlay(harness.assets(), 640, 360, null);
        HealerDialogueView view = new HealerDialogueView(harness.assets());
        HealerDialogue paid = new HealerDialogue(false, false, false, false, true, false, true);
        paid.setInstantText(true);
        List<String> sounds = new ArrayList<>();
        for (int i = 0; i < 60 * 4; i++) {
            frame(view, overlay, batch, paid, level, new ArtifactInventory(), true, sounds);
            assertEquals(0, moving(view), "nothing is seen to move");
            assertEquals(0, view.meltSparks(), "nor to melt");
            for (int slot = 0; slot < view.moves().count(); slot++) assertEquals(1f, view.moves().progress(slot), 0f, "it lies where it was put");
        }
        assertEquals(List.of("elixir"), sounds);
        assertEquals(1, drawnCutOuts(view, overlay, paid, level, true), "the end of the scene: the elixir alone");
    }

    @Test void aPausedScreenFreezesItsMoves() {
        Level level = harness.roomOf("forest-1", 3);
        Overlay overlay = new Overlay(harness.assets(), 640, 360, null);
        HealerDialogueView view = new HealerDialogueView(harness.assets());
        HealerDialogue paid = new HealerDialogue(false, false, false, false, true, false, true);
        List<String> sounds = new ArrayList<>();
        for (int i = 0; i < 45; i++) frame(view, overlay, batch, paid, level, new ArtifactInventory(), true, sounds); // 0.75 s: the bat is being carried
        float progress = view.moves().progress(0);
        assertTrue(progress > 0f && progress < 1f);
        for (int i = 0; i < 120; i++) frame(view, overlay, batch, paid, level, new ArtifactInventory(), false, sounds); // drawn, not updated
        assertEquals(progress, view.moves().progress(0), 0f);
    }

    @Test void aNewDialogueNeverDrawsTheLastOnesCutOutsOrFairyNotEvenForItsFirstFrame() {
        Level level = harness.roomOf("forest-1", 3);
        ArtifactInventory inventory = new ArtifactInventory();
        Overlay overlay = new Overlay(harness.assets(), 640, 360, null);
        HealerDialogueView view = new HealerDialogueView(harness.assets());
        List<String> sounds = new ArrayList<>();
        // One view, three dialogues in a row: a tale at the fairy's line, a paid screen mid-flight, a plain pre-boss stop.
        HealerDialogue tale = HealerDialogue.taleFairy(true);
        tale.setInstantText(true);
        for (int i = 0; i < 30; i++) frame(view, overlay, batch, tale, level, inventory, true, sounds);
        assertTrue(view.fairyShown());
        HealerDialogue paid = new HealerDialogue(false, false, false, false, true, false, true);
        frame(view, overlay, batch, paid, level, inventory, false, sounds); // the first frame of the next dialogue: drawn, not yet updated
        assertFalse(view.fairyShown(), "the fairy of the tale is gone on the very first frame of the next dialogue");
        assertEquals(4, view.moves().count(), "and the paid screen books its own moves, not leftovers");
        for (int i = 0; i < 40; i++) frame(view, overlay, batch, paid, level, inventory, true, sounds); // the bat is in the air
        HealerDialogue stop = new HealerDialogue(false, true, false, false, false, false, true);
        frame(view, overlay, batch, stop, level, inventory, false, sounds);
        assertEquals(0, view.moves().count(), "no cut-out of the paid screen crosses into the next dialogue");
    }

    /** The paid screen's icons wait in their row under the thread; the words of the payment stand below them. */
    @Test void thePaidScreensWaitingIconsStandAboveItsMessage() {
        assertTrue(HealerDialogueView.THREAD_Y + HealerDialogueView.THREAD_H <= HealerDialogueView.CHECKLIST_Y, "icons under the thread");
        assertTrue(HealerDialogueView.CHECKLIST_Y + HealerDialogueView.ROW_ICON <= HealerDialogueView.PAID_TOP, "the message under the icons");
        assertTrue(HealerDialogueView.itemX(0) >= BookPage.LEFT
            && HealerDialogueView.itemX(HealerDialogueView.ROWS - 1) + HealerDialogueView.ROW_ICON <= BookPage.LEFT + BookPage.WIDTH, "on the left leaf");
    }

    @Test void theFairyIsFirstSeenLyingBeforeSheIsLifted() {
        Level level = harness.roomOf("forest-1", 3);
        Overlay overlay = new Overlay(harness.assets(), 640, 360, null);
        HealerDialogueView view = new HealerDialogueView(harness.assets());
        HealerDialogue tale = HealerDialogue.taleFairy(false); // her line is line 0: it runs while the screen is still opening
        List<String> sounds = new ArrayList<>();
        int first = -1;
        for (int i = 0; i < 60 * 3 && first < 0; i++) {
            frame(view, overlay, batch, tale, level, new ArtifactInventory(), true, sounds);
            if (view.fairyDrawnAt() >= 0f) first = i;
        }
        assertTrue(first >= 0, "she is drawn");
        assertTrue(view.fairyDrawnAt() <= 2 * STEP, "the first drawn frame is at her line time ~0, not " + view.fairyDrawnAt() + " s in");
        assertEquals(0f, HealerDialogueView.fairyTilt(view.fairyDrawnAt()), "and she lies still");
        assertTrue(tale.openProgress() >= 1f, "drawn only once the screen is open");
    }

    @Test void theFairyAppearsOnTheFairyPieceAndNowhereElse() {
        assertTrue(HealerDialogueView.fairyLine(HealerDialogue.taleFairy(false)));
        assertTrue(HealerDialogueView.fairyLine(HealerDialogue.taleFairy(true)));
        for (HealerDialogue other : new HealerDialogue[]{HealerDialogue.taleWitch(true), HealerDialogue.taleFire(true), HealerDialogue.taleDen(true), HealerDialogue.taleTablet(true), HealerDialogue.firstDeath(),
            HealerDialogue.tutorialEnd(true), new HealerDialogue(false, false, false, false, false, false, true)})
            assertFalse(HealerDialogueView.fairyLine(other), "only the fairy piece (#773): " + other.kind());
    }

    @Test void theFairyFliesOverThePortraitsAndNeverCrossesTheThread() {
        Rectangle keepOut = new Rectangle(HealerDialogueView.THREAD_FROM - HealerDialogueView.THREAD_KEEP_OUT, HealerDialogueView.THREAD_Y - HealerDialogueView.THREAD_KEEP_OUT,
            HealerDialogueView.THREAD_SPAN + 2 * HealerDialogueView.THREAD_KEEP_OUT, HealerDialogueView.THREAD_H + 2 * HealerDialogueView.THREAD_KEEP_OUT);
        Vector2 at = new Vector2();
        float half = HealerDialogueView.FAIRY_SIZE / 2f;
        float last = Float.MAX_VALUE;
        for (int n = 0; n <= 300; n++) { // line time 0 to 3 s: lying, carried, lying
            float lt = n / 100f;
            HealerDialogueView.fairyPosition(lt, at);
            Rectangle body = new Rectangle(at.x - half, at.y - half, 2 * half, 2 * half);
            assertFalse(body.overlaps(keepOut), "she clears the thread at " + lt + " s");
            assertTrue(at.y + half < HealerDialogueView.WINDOW_Y + HealerDialogueView.WINDOW, "and stays above the names");
            assertTrue(at.y - half >= IntroBook.LEAF_TOP && at.x + half <= IntroBook.SPINE_X, "on the left leaf, off the words, at " + lt);
            if (lt >= HealerDialogueView.FAIRY_APPEAR && lt <= HealerDialogueView.FAIRY_APPEAR + HealerDialogueView.FAIRY_FLIGHT) {
                assertTrue(at.x <= last + 1e-3f, "she is only carried towards Edgard");
                last = at.x;
            }
        }
        HealerDialogueView.fairyPosition(0f, at);
        assertEquals(HealerDialogueView.FAIRY_START_X, at.x, 0f);
        HealerDialogueView.fairyPosition(10f, at);
        assertEquals(HealerDialogueView.FAIRY_HOVER_X, at.x, 0f);
        assertEquals(HealerDialogueView.FAIRY_HOVER_Y, at.y, 0f, "set down, no bob");
        assertTrue(HealerDialogueView.FAIRY_HOVER_X + half <= HealerDialogueView.EDGARD_WINDOW_X + HealerDialogueView.WINDOW, "she lies over Edgard's window");
        assertTrue(HealerDialogueView.FAIRY_START_X - half >= HealerDialogueView.HEALER_WINDOW_X, "and starts inside the healer's");
    }

    @Test void herGlowIsCarriedWithHerAndNoneStaysBehind() {
        Level level = harness.roomOf("forest-1", 3);
        Overlay overlay = new Overlay(harness.assets(), 640, 360, null);
        HealerDialogueView view = new HealerDialogueView(harness.assets());
        HealerDialogue tale = HealerDialogue.taleFairy(true);
        Vector2 at = new Vector2();
        int seen = 0;
        for (int i = 0; i < MOST_FRAMES; i++) {
            frame(view, overlay, batch, tale, level, new ArtifactInventory(), true, new ArrayList<>());
            if (!view.fairyShown()) continue;
            HealerDialogueView.fairyPosition(view.fairyDrawnAt(), at);
            KimeriaParticleSystem light = view.fairyLight().light();
            for (int n = 0; n < light.count(); n++, seen++) {
                assertEquals(at.x, light.x(n), .01f, "light " + n + " is with her at " + view.fairyDrawnAt() + " s");
                assertEquals(at.y, light.y(n), .01f, "light " + n + " is with her at " + view.fairyDrawnAt() + " s");
            }
        }
        assertTrue(seen > 0, "she has her glow");
    }

    @Test void theFairyHopsAndTiltsWhileCarriedRocksTwiceAndThenLiesStill() {
        float carried = HealerDialogueView.FAIRY_APPEAR, down = carried + HealerDialogueView.FAIRY_FLIGHT;
        float hop = HealerDialogueView.FAIRY_FLIGHT / HealerDialogueView.FAIRY_HOPS;
        assertEquals(0f, HealerDialogueView.fairyTilt(0f), 0f);
        assertEquals(HealerDialogueView.CARRY_TILT, HealerDialogueView.fairyTilt(carried + hop / 2), 0f);
        assertEquals(-HealerDialogueView.CARRY_TILT, HealerDialogueView.fairyTilt(carried + hop * 1.5f), 0f);
        assertEquals(HealerDialogueView.FAIRY_ROCK, HealerDialogueView.fairyTilt(down + HealerDialogueView.FAIRY_ROCK_PERIOD / 4), 1e-3f);
        assertEquals(0f, HealerDialogueView.fairyTilt(HealerDialogueView.FAIRY_STILL), 0f);
        assertEquals(0f, HealerDialogueView.fairyTilt(HealerDialogueView.FAIRY_STILL + 30f), 0f);
        assertEquals(1f, HealerDialogueView.fairyTurn(0f), 0f);
        assertEquals(0f, HealerDialogueView.fairyTurn(carried + PaperMoves.TURN_SECONDS / 2), 1e-3f, "edge-on as she turns over");
        assertEquals(-1f, HealerDialogueView.fairyTurn(carried + PaperMoves.TURN_SECONDS), 1e-3f, "faces left on the way to Edgard");
        assertEquals(0f, HealerDialogueView.fairyTurn(down + PaperMoves.TURN_SECONDS / 2), 1e-3f, "and turns back");
        assertEquals(1f, HealerDialogueView.fairyTurn(HealerDialogueView.FAIRY_STILL), 0f);
    }

    @Test void theCutOutsAreMovedOneAfterAnotherWithABeatAndSoonOver() {
        for (int i = 1; i < HealerDialogueView.ROWS; i++)
            assertTrue(HealerDialogueView.HANDOVER_START[i] > HealerDialogueView.HANDOVER_START[i - 1] + HealerDialogueView.HANDOVER_SECONDS);
        assertTrue(HealerDialogueView.ELIXIR_START > HealerDialogueView.HANDOVER_START[HealerDialogueView.ROWS - 1] + HealerDialogueView.HANDOVER_SECONDS);
        assertTrue(HealerDialogueView.ELIXIR_START + HealerDialogueView.ELIXIR_SECONDS <= MOST_SECONDS, "the player is not held up");
        PaperMoves moves = new PaperMoves(HealerDialogueView.CARRY_HOP, HealerDialogueView.CARRY_TILT);
        moves.add(0, 0, 10, 0, 0f, 1f);
        assertThrows(IllegalStateException.class, () -> moves.add(0, 0, 10, 0, .5f, 1f), "one hand");
    }

    @Test void theBatIsSeenLyingInItsRowOnceTheScreenIsOpen() {
        Level level = harness.roomOf("forest-1", 3);
        Overlay overlay = new Overlay(harness.assets(), 640, 360, null);
        HealerDialogueView view = new HealerDialogueView(harness.assets());
        HealerDialogue paid = new HealerDialogue(false, false, false, false, true, false, true);
        for (int i = 0; i < MOST_FRAMES && paid.openProgress() < 1f; i++)
            frame(view, overlay, batch, paid, level, new ArtifactInventory(), true, new ArrayList<>());
        assertTrue(paid.openProgress() >= 1f);
        assertTrue(view.moves().waiting(0), "not yet lifted when it can first be seen");
    }

    /** Draws one frame and returns how many cut-outs it drew: the draws of their size. */
    private int drawnCutOuts(HealerDialogueView view, Overlay overlay, HealerDialogue dialogue, Level level, boolean running) {
        batch.resetCounts();
        frame(view, overlay, batch, dialogue, level, new ArtifactInventory(), running, new ArrayList<>());
        int count = 0;
        for (int i = 0; i < batch.rotatedCount(); i++) if (batch.rotatedWidth(i) == HealerDialogueView.ROW_ICON) count++;
        return count;
    }

    private void assertDrawnAt(float centreX, float centreY, String what) {
        float half = HealerDialogueView.ROW_ICON / 2;
        for (int i = 0; i < batch.rotatedCount(); i++)
            if (batch.rotatedWidth(i) == HealerDialogueView.ROW_ICON && Math.abs(batch.rotatedX(i) + half - centreX) < .01f
                && Math.abs(batch.rotatedY(i) + half - centreY) < .01f) return;
        fail(what + " is not drawn at " + centreX + ", " + centreY);
    }

    @Test void theCutOutsAreDrawnInTheirRowHopToWhereTheyArePutAndMeltIntoTheBrew() {
        Level level = harness.roomOf("forest-1", 3);
        Overlay overlay = new Overlay(harness.assets(), 640, 360, null);
        HealerDialogueView view = new HealerDialogueView(harness.assets());
        HealerDialogue paid = new HealerDialogue(false, false, false, false, true, false, true);
        float half = HealerDialogueView.ROW_ICON / 2, rowY = HealerDialogueView.CHECKLIST_Y + half;
        int drawn = 0;
        for (int i = 0; i < MOST_FRAMES && paid.openProgress() < 1f; i++) drawn = drawnCutOuts(view, overlay, paid, level, true);
        assertEquals(HealerDialogueView.ROWS, drawn, "the three in their row; the elixir is not brewed yet");
        for (int row = 0; row < HealerDialogueView.ROWS; row++) assertDrawnAt(HealerDialogueView.itemX(row) + half, rowY, "ingredient " + row);
        for (int i = 0; i < MOST_FRAMES && view.moves().progress(0) < MID_FIRST_HOP; i++) drawn = drawnCutOuts(view, overlay, paid, level, true);
        float straight = MathUtils.lerp(rowY, HealerDialogueView.LAID_Y, view.moves().progress(0)) - half;
        assertTrue(batch.rotatedY(0) < straight - 1f, "Y down: a hop takes the bat above its straight way, " + batch.rotatedY(0) + " against " + straight);
        for (int i = 0; i < MOST_FRAMES && view.moves().waiting(HealerDialogueView.ROWS); i++) {
            drawn = drawnCutOuts(view, overlay, paid, level, true);
            if (!view.moves().waiting(HealerDialogueView.ROWS)) break;
            assertEquals(HealerDialogueView.ROWS, drawn, "no elixir before its turn");
            assertEquals(0, view.meltSparks(), "nothing melts before the elixir is lifted");
            if (view.moves().progress(HealerDialogueView.ROWS - 1) == 1f)
                for (int row = 0; row < HealerDialogueView.ROWS; row++) {
                    assertDrawnAt(HealerDialogueView.laidX(row), HealerDialogueView.LAID_Y, "ingredient " + row);
                    assertEquals(1f, batch.rotatedAlpha(row), 0f, "whole until the elixir is lifted");
                }
        }
        assertEquals(HealerDialogueView.ROWS * MeltFx.SPARKS, view.meltSparks(), "the three melt in sparks as the elixir is lifted");
        for (int i = 0; i < MID_MELT_FRAMES; i++) drawn = drawnCutOuts(view, overlay, paid, level, true);
        assertEquals(HealerDialogueView.ROWS + 1, drawn, "still there, half gone");
        for (int row = 0; row < HealerDialogueView.ROWS; row++) assertTrue(batch.rotatedAlpha(row) > 0f && batch.rotatedAlpha(row) < 1f, "melting " + row);
        assertEquals(1f, batch.rotatedAlpha(HealerDialogueView.ROWS), 0f, "the elixir does not");
        int sparks = view.meltSparks();
        for (int i = 0; i < MOST_FRAMES; i++) drawn = drawnCutOuts(view, overlay, paid, level, false);
        assertEquals(sparks, view.meltSparks(), "a pause freezes the melting");
        assertEquals(HealerDialogueView.ROWS + 1, drawn);
        for (int i = 0; i < MOST_FRAMES; i++) drawn = drawnCutOuts(view, overlay, paid, level, true);
        assertEquals(1, drawn, "only the elixir remains");
        assertEquals(0, view.meltSparks(), "and no spark");
        assertDrawnAt(HealerDialogueView.EDGARD_CENTRE_X, HealerDialogueView.LAID_Y, "the elixir");
    }

    @Test void theMeltIsOverBeforeTheElixirIsSetDownAndItsPoolHoldsIt() {
        assertTrue(MeltFx.LONGEST_SECONDS <= HealerDialogueView.ELIXIR_SECONDS && HealerDialogueView.MELT_SECONDS <= HealerDialogueView.ELIXIR_SECONDS,
            "nothing is waited for after the last move");
        assertEquals(HealerDialogueView.ROWS * MeltFx.SPARKS, MeltFx.CAPACITY);
    }

    @Test void theFairyIsDrawnOnceWhereSheIsAndHopsOnTheWay() {
        Level level = harness.roomOf("forest-1", 3);
        Overlay overlay = new Overlay(harness.assets(), 640, 360, null);
        HealerDialogueView view = new HealerDialogueView(harness.assets());
        HealerDialogue tale = HealerDialogue.taleFairy(true);
        int drawn = 0;
        for (int i = 0; i < MOST_FRAMES; i++) drawn = drawnCutOuts(view, overlay, tale, level, true);
        assertEquals(1, drawn, "one fairy");
        assertDrawnAt(HealerDialogueView.FAIRY_HOVER_X, HealerDialogueView.FAIRY_HOVER_Y, "the fairy");
        Vector2 at = new Vector2();
        float midHop = HealerDialogueView.FAIRY_APPEAR + HealerDialogueView.FAIRY_FLIGHT / HealerDialogueView.FAIRY_HOPS / 2;
        HealerDialogueView.fairyPosition(midHop, at);
        float straight = MathUtils.lerp(HealerDialogueView.FAIRY_START_Y, HealerDialogueView.FAIRY_HOVER_Y, .5f / HealerDialogueView.FAIRY_HOPS);
        assertEquals(straight - HealerDialogueView.CARRY_HOP, at.y, .01f, "up, Y down");
    }

    private static int moving(HealerDialogueView view) {
        int moving = 0;
        for (int i = 0; i < view.moves().count(); i++) if (view.moves().moving(i)) moving++;
        return moving;
    }
}
