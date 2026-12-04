package com.jlogicsoftware.kimeria.ui;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class IntroScreenTest {
    private static final String STORY = "a\n\nb\n\nc"; // 100 px each: a and b share page one, c is page two

    private static IntroScreen story(boolean instant) {
        return new IntroScreen(STORY, IntroPages.split(STORY, p -> 100f), null, instant, 640f, null);
    }

    private static IntroScreen reading(boolean instant) {
        IntroScreen intro = story(instant);
        intro.update(IntroScreen.FADE_IN_SECONDS);
        return intro;
    }

    /** #775: the opening unlocks a spread of the tale the moment its first leaf has started, never earlier. */
    @Test void reachedPagesCountsTheLeavesStartedSoFar() {
        IntroScreen intro = book(false);
        assertEquals(1, intro.reachedPages(), "the first leaf started at the end of the fade-in");
        revealWhole(intro);
        waitOutTheLock(intro);
        assertTrue(intro.turn());
        assertEquals(2, intro.reachedPages(), "the right leaf of the spread");
        revealWhole(intro);
        waitOutTheLock(intro);
        assertTrue(intro.turn());
        assertEquals(2, intro.reachedPages(), "the turn is under way: the next spread's leaf has not started");
        intro.update(IntroScreen.PAGE_TURN_SECONDS + IntroScreen.FLIP_SECONDS);
        assertEquals(3, intro.reachedPages());
        IntroScreen fading = new IntroScreen(STORY, IntroPages.split(STORY, p -> 100f), null, false, 640f, null);
        assertEquals(0, fading.reachedPages(), "nothing has been told while the story fades in");
        fading.skip();
        fading.update(30f);
        assertEquals(0, fading.reachedPages(), "an early skip tells nothing");
    }

    private static void waitOutTheLock(IntroScreen intro) { intro.update(IntroScreen.INPUT_LOCK_SECONDS); }

    @Test void skipHintDefaultsToNoneAndHoldsTheChosenMode() {
        IntroScreen intro = reading(false);
        assertEquals(IntroScreen.SkipHint.NONE, intro.skipHint());
        intro.skipHint(IntroScreen.SkipHint.GAMEPAD);
        assertEquals(IntroScreen.SkipHint.GAMEPAD, intro.skipHint());
        assertTrue(IntroScreen.SKIP_HINT_TOP > IntroPages.PAGE_BOTTOM, "the hint sits under the page area");
    }

    @Test void fadesInFromBlackAndShowsNoTextUntilThePagesStart() {
        IntroScreen intro = story(false);
        assertEquals(1f, intro.alpha());
        assertEquals(0f, intro.paragraphAlpha(0));
        intro.update(IntroScreen.FADE_IN_SECONDS / 2f);
        assertEquals(0.5f, intro.volume());
        assertEquals(0f, intro.paragraphAlpha(0));
        assertFalse(intro.turn(), "a press during the fade-in does nothing");
        intro.update(IntroScreen.FADE_IN_SECONDS / 2f);
        assertEquals(IntroScreen.State.READING, intro.state());
        assertEquals(0, intro.alpha());
    }

    @Test void paragraphsAppearOneAfterAnotherAndStay() {
        IntroScreen intro = reading(false);
        assertEquals(IntroScreen.Phase.REVEAL, intro.phase());
        assertEquals(0f, intro.paragraphAlpha(0));
        intro.update(IntroScreen.PARAGRAPH_FADE_SECONDS / 2f);
        assertEquals(0.5f, intro.paragraphAlpha(0), 0.001f);
        assertEquals(0f, intro.paragraphAlpha(1));
        intro.update(IntroScreen.PARAGRAPH_FADE_SECONDS / 2f);
        assertEquals(1f, intro.paragraphAlpha(0), 0.001f);
        intro.update(IntroScreen.PARAGRAPH_STAGGER_SECONDS - IntroScreen.PARAGRAPH_FADE_SECONDS + IntroScreen.PARAGRAPH_FADE_SECONDS / 2f);
        assertEquals(1f, intro.paragraphAlpha(0), 0.001f, "an earlier paragraph stays");
        assertEquals(0.5f, intro.paragraphAlpha(1), 0.001f);
        assertEquals(0f, intro.paragraphAlpha(2), "paragraphs of the next page stay hidden");
        intro.update(IntroScreen.PARAGRAPH_FADE_SECONDS);
        assertEquals(IntroScreen.Phase.WAIT, intro.phase());
        intro.update(30f);
        assertEquals(1f, intro.paragraphAlpha(0));
        assertEquals(1f, intro.paragraphAlpha(1));
        assertEquals(0, intro.pageIndex(), "nothing turns the page by itself: there is no scrolling and no timer");
    }

    @Test void aPressWhileAppearingShowsTheWholePageThenAnotherTurnsIt() {
        IntroScreen intro = reading(false);
        assertFalse(intro.turn(), "locked right after the page starts");
        waitOutTheLock(intro);
        assertTrue(intro.turn());
        assertEquals(IntroScreen.Phase.WAIT, intro.phase());
        assertEquals(1f, intro.paragraphAlpha(0));
        assertEquals(1f, intro.paragraphAlpha(1));
        assertEquals(0, intro.pageIndex());
        assertFalse(intro.turn(), "locked again once the page is whole");
        waitOutTheLock(intro);
        assertTrue(intro.turn());
        assertEquals(IntroScreen.Phase.TURN, intro.phase());
        intro.update(IntroScreen.PAGE_TURN_SECONDS / 2f);
        assertEquals(0.5f, intro.paragraphAlpha(0), 0.001f);
        intro.update(IntroScreen.PAGE_TURN_SECONDS / 2f);
        assertEquals(1, intro.pageIndex());
        assertEquals(IntroScreen.Phase.REVEAL, intro.phase());
        assertEquals(0f, intro.paragraphAlpha(0));
        assertEquals(0f, intro.paragraphAlpha(2));
    }

    @Test void aHeldButtonTurnsExactlyOnePageBecauseInputIsLockedAfterEachPageAppears() {
        IntroScreen intro = reading(true);
        int turned = 0;
        for (int frame = 0; frame < (int) (IntroScreen.INPUT_LOCK_SECONDS * 60f) - 2; frame++) {
            if (intro.turn()) turned++; // the button is held down every frame
            intro.update(1f / 60f);
        }
        assertEquals(0, turned, "the lock swallows a button that was already down when the page appeared");
        intro.update(1f / 30f);
        assertTrue(intro.turn());
        assertEquals(1, intro.pageIndex());
        assertTrue(intro.locked());
        assertFalse(intro.turn(), "the held button cannot also turn the next page");
        assertEquals(1, intro.pageIndex());
    }

    @Test void instantTextShowsEachPageWholeAndTurnsItAtOnce() {
        IntroScreen intro = reading(true);
        assertEquals(IntroScreen.Phase.WAIT, intro.phase());
        assertEquals(1f, intro.paragraphAlpha(0));
        assertEquals(1f, intro.paragraphAlpha(1));
        assertEquals(0f, intro.paragraphAlpha(2));
        waitOutTheLock(intro);
        assertTrue(intro.turn());
        assertEquals(1, intro.pageIndex());
        assertEquals(1f, intro.paragraphAlpha(2));
        assertEquals(0f, intro.paragraphAlpha(0));
        assertEquals(IntroScreen.Phase.WAIT, intro.phase());
    }

    @Test void turningTheLastPageFadesToSilenceAndEndsTheStory() {
        IntroScreen intro = reading(true);
        waitOutTheLock(intro); intro.turn();
        waitOutTheLock(intro);
        assertTrue(intro.turn());
        assertEquals(IntroScreen.State.FADE_OUT, intro.state());
        assertFalse(intro.done());
        intro.update(IntroScreen.FADE_OUT_SECONDS / 2f);
        assertEquals(0.5f, intro.alpha());
        assertEquals(0.5f, intro.volume());
        intro.update(IntroScreen.FADE_OUT_SECONDS / 2f);
        assertTrue(intro.done());
        assertEquals(0f, intro.volume());
        assertEquals(1f, intro.alpha());
        assertFalse(intro.turn());
    }

    @Test void skipDuringFadeInStartsFromCurrentOpacityAndRepeatedSkipsDoNotRestartIt() {
        IntroScreen intro = story(false);
        intro.update(IntroScreen.FADE_IN_SECONDS / 2f);
        intro.skip();
        intro.update(IntroScreen.FADE_OUT_SECONDS / 2f);
        assertEquals(0.25f, intro.volume());
        assertEquals(0.75f, intro.alpha());
        intro.skip();
        intro.update(IntroScreen.FADE_OUT_SECONDS / 2f);
        assertTrue(intro.done());
        intro.skip();
        intro.update(10f);
        assertTrue(intro.done());
    }

    @Test void skipStaysAvailableOnEveryPageAndEvenWhileTheInputIsLocked() {
        IntroScreen intro = reading(false);
        assertTrue(intro.locked());
        intro.skip();
        assertEquals(IntroScreen.State.FADE_OUT, intro.state());
        intro.update(10f);
        assertTrue(intro.done());
    }

    @Test void theCueIsCentredOnTheSameWidthAsTheText() {
        assertEquals(320f, story(false).cueCenterX());
        String text = "a\n\nb";
        assertEquals(400f, new IntroScreen(text, IntroPages.split(text, p -> 100f), null, false, 800f, null).cueCenterX());
    }

    @Test void theCueSpriteIsAnEightPixelTriangleEveryRowNarrowerThanTheOneAbove() throws Exception {
        java.awt.image.BufferedImage png;
        try (var in = IntroScreenTest.class.getClassLoader().getResourceAsStream("images/HUD/touch/cue.png")) { png = javax.imageio.ImageIO.read(in); }
        assertEquals(IntroScreen.CUE_SIZE, png.getWidth());
        assertEquals(IntroScreen.CUE_SIZE, png.getHeight());
        int above = Integer.MAX_VALUE;
        for (int y = 0; y < png.getHeight(); y++) {
            int opaque = 0;
            for (int x = 0; x < png.getWidth(); x++) if ((png.getRGB(x, y) >>> 24) != 0) opaque++;
            assertTrue(opaque > 0, "row " + y + " has pixels: no negative or empty width");
            assertTrue(opaque <= above, "row " + y + " is not wider than the row above");
            above = opaque;
        }
        assertEquals(2, above, "the triangle ends in a point 2 px wide");
    }

    @Test void longFrameClampsFadeAndNewRunStartsFromBlackAgain() {
        IntroScreen intro = story(false);
        intro.update(10f);
        intro.skip();
        intro.update(10f);
        assertTrue(intro.done());
        assertEquals(1f, intro.alpha());
        assertEquals(IntroScreen.State.FADE_IN, story(false).state());
    }

    // #416 (D95): the sun on the ending's arms. A three-paragraph ending (the healer's of #372): the sun lights with "b".
    private static final String ENDING = "a\n\nb\n\nTHE END";

    private static IntroScreen ending(boolean instant) {
        IntroPages pages = IntroScreen.split(ENDING, p -> 20f, true);
        return new IntroScreen(ENDING, pages, null, instant, 640f, null, null);
    }

    @Test void theSunLightsFirstAndTheTextWaitsForIt() {
        IntroScreen intro = ending(false);
        assertEquals(1, intro.lightParagraph(), "the paragraph before THE END");
        assertEquals(KimeriaArms.DARK, intro.armsFrame(), "dark while the page fades in");
        intro.update(IntroScreen.FADE_IN_SECONDS);
        assertEquals(KimeriaArms.DARK, intro.armsFrame());
        intro.update(IntroScreen.ARMS_DARK_HOLD_SECONDS - 0.01f);
        assertEquals(KimeriaArms.DARK, intro.armsFrame(), "still dark just before the lighting");
        int[] expected = {KimeriaArms.EMBER, KimeriaArms.GLOW, KimeriaArms.KINDLE, KimeriaArms.FLARE, KimeriaArms.FLARE};
        float[] steps = {0.02f, 0.2f, 0.2f, 0.2f, 0.19f};
        for (int i = 0; i < expected.length; i++) {
            intro.update(steps[i]);
            assertEquals(expected[i], intro.armsFrame(), "the lighting steps, 1.0 s in all");
            assertEquals(0f, intro.paragraphAlpha(0), "no text while the sun is lighting");
            assertEquals(0f, intro.paragraphAlpha(1));
        }
        intro.update(0.2f);
        assertEquals(KimeriaArms.LIT, intro.armsFrame());
        assertEquals(0f, intro.paragraphAlpha(0), "a short beat after the sun is lit, still no text");
        intro.update(IntroScreen.TEXT_BEAT_SECONDS - 0.02f);
        assertEquals(0f, intro.paragraphAlpha(0), 1e-3f, "the text starts exactly after the beat");
        intro.update(IntroScreen.PARAGRAPH_FADE_SECONDS / 2f);
        assertEquals(0.5f, intro.paragraphAlpha(0), 0.05f, "then it rises");
        assertEquals(0f, intro.paragraphAlpha(1));
        assertEquals(IntroScreen.Phase.REVEAL, intro.phase());
        intro.update(10f);
        assertEquals(IntroScreen.Phase.WAIT, intro.phase());
        assertEquals(KimeriaArms.LIT, intro.armsFrame());
    }

    @Test void aPressDuringTheSunCompletesTheSunAndTheTextStillFollows() {
        IntroScreen intro = ending(false);
        intro.update(IntroScreen.FADE_IN_SECONDS);
        waitOutTheLock(intro);
        assertEquals(KimeriaArms.EMBER, intro.armsFrame(), "the sun is lighting");
        assertTrue(intro.turn(), "the press completes the sun");
        assertEquals(IntroScreen.Phase.REVEAL, intro.phase(), "the page is not shown whole: the animation is not skipped unseen");
        assertEquals(0f, intro.paragraphAlpha(0), "no text yet");
        assertEquals(KimeriaArms.LIT, intro.armsFrame(), "the sun is in its end state");
        assertFalse(intro.turn(), "locked after the press");
        waitOutTheLock(intro);
        assertTrue(intro.paragraphAlpha(0) > 0f, "the text has begun to appear");
        assertTrue(intro.turn(), "the next press shows the whole page (D77)");
        assertEquals(IntroScreen.Phase.WAIT, intro.phase());
    }

    @Test void withInstantTextTheArmsAreLitFromTheFirstFrame() {
        IntroScreen intro = ending(true);
        assertEquals(KimeriaArms.LIT, intro.armsFrame(), "the final state at once, even under the fade-in");
        intro.update(IntroScreen.FADE_IN_SECONDS);
        assertEquals(IntroScreen.Phase.WAIT, intro.phase());
        assertEquals(KimeriaArms.LIT, intro.armsFrame());
    }

    @Test void aPressWhileTheEndingTextAppearsShowsTheWholePageAndTheNextEndsTheStory() {
        IntroScreen intro = ending(false);
        intro.update(IntroScreen.FADE_IN_SECONDS);
        waitOutTheLock(intro);
        intro.update(IntroScreen.TEXT_START_AT);
        assertTrue(intro.turn(), "the press shows the whole page");
        assertEquals(KimeriaArms.LIT, intro.armsFrame(), "the whole page is the lit arms: no animation to wait for");
        assertEquals(1f, intro.paragraphAlpha(2));
        assertFalse(intro.turn(), "locked after the page is shown whole, as on every page");
        waitOutTheLock(intro);
        assertTrue(intro.turn(), "a fresh press ends the story");
        assertEquals(IntroScreen.State.FADE_OUT, intro.state());
        assertEquals(KimeriaArms.LIT, intro.armsFrame(), "the lit arms fade out with the page");
    }

    @Test void escapeWhileTheSunIsDarkFadesTheArmsOutDark() {
        IntroScreen intro = ending(false);
        intro.update(IntroScreen.FADE_IN_SECONDS + 0.5f);
        intro.skip();
        intro.update(IntroScreen.FADE_OUT_SECONDS / 2f);
        assertEquals(KimeriaArms.DARK, intro.armsFrame());
    }

    @Test void theOpeningHasNoArmsAndKeepsItsTextTop() {
        IntroPages pages = IntroScreen.split(STORY, p -> 100f, false);
        assertEquals(IntroPages.TEXT_TOP, pages.top(0));
        assertEquals(IntroScreen.ENDING_TEXT_TOP, IntroScreen.split(STORY, p -> 100f, true).top(0));
        assertEquals(168f, IntroScreen.ENDING_TEXT_TOP, "arms 40..148, then 20 px to the text (D95)");
    }

    // ---- the opening on its book (#535, #536, D133): a page is a leaf, two leaves a spread ----

    /** Four leaves of two paragraphs each (paragraphs 0-1, 2-3, 4-5, 6-7), no art. */
    private static IntroScreen book(boolean instant) {
        String[] leaves = {"a\n\nb", "c\n\nd", "e\n\nf", "g\n\nh"};
        IntroScreen intro = new IntroScreen(String.join("\n\n", leaves), IntroPages.ofLeaves(leaves, p -> 20f, IntroPages.TEXT_TOP, IntroBook.PARAGRAPH_GAP),
            null, instant, 640f, null, null, null, true);
        intro.update(IntroScreen.FADE_IN_SECONDS);
        return intro;
    }

    private static void revealWhole(IntroScreen intro) { intro.update(30f); }

    @Test void aPressOnTheLeftLeafMovesToTheRightLeafAndTheLeftTextStays() {
        IntroScreen intro = book(false);
        revealWhole(intro);
        assertEquals(IntroScreen.Phase.WAIT, intro.phase());
        waitOutTheLock(intro);
        assertTrue(intro.turn());
        assertEquals(1, intro.pageIndex(), "the right leaf of the same spread");
        assertEquals(IntroScreen.Phase.REVEAL, intro.phase(), "no fade and no flight between the leaves of a spread");
        assertEquals(1f, intro.paragraphAlpha(0), "the left leaf stays");
        assertEquals(1f, intro.paragraphAlpha(1));
        assertEquals(0f, intro.paragraphAlpha(2), "the right leaf starts from nothing");
        assertEquals(-1f, intro.flight());
        assertTrue(intro.locked(), "the input lock holds a held button from skipping the leaf");
        assertFalse(intro.turn());
    }

    @Test void aPressOnTheRightLeafFadesBothLeavesThenTheLeafFliesAndTheNextSpreadStarts() {
        IntroScreen intro = book(false);
        revealWhole(intro); waitOutTheLock(intro); intro.turn();
        revealWhole(intro); waitOutTheLock(intro);
        assertEquals(IntroScreen.Phase.WAIT, intro.phase());
        assertTrue(intro.turn());
        assertEquals(IntroScreen.Phase.TURN, intro.phase());
        assertEquals(1, intro.pageIndex());
        intro.update(IntroScreen.PAGE_TURN_SECONDS / 2f);
        assertEquals(0.5f, intro.paragraphAlpha(2), 0.001f, "the right leaf fades");
        assertEquals(0.5f, intro.paragraphAlpha(0), 0.001f, "and the left leaf with it");
        assertEquals(-1f, intro.flight(), "the leaf flies only after the text has gone");
        assertFalse(intro.turn(), "no press during the turn");
        intro.update(IntroScreen.PAGE_TURN_SECONDS / 2f + IntroScreen.FLIP_SECONDS / 2f);
        assertEquals(0.5f, intro.flight(), 0.001f);
        assertEquals(0f, intro.paragraphAlpha(0), 0.001f);
        intro.update(IntroScreen.FLIP_SECONDS / 2f);
        assertEquals(2, intro.pageIndex(), "the next spread's left leaf");
        assertEquals(IntroScreen.Phase.REVEAL, intro.phase());
        assertEquals(-1f, intro.flight());
        assertEquals(0f, intro.paragraphAlpha(0), "the old spread is gone");
    }

    @Test void instantTextTurnsEveryLeafAtOnceWithNoFadeAndNoFlight() {
        IntroScreen intro = book(true);
        assertEquals(IntroScreen.Phase.WAIT, intro.phase());
        for (int leaf = 1; leaf < 4; leaf++) {
            waitOutTheLock(intro);
            assertTrue(intro.turn());
            assertEquals(leaf, intro.pageIndex());
            assertEquals(IntroScreen.Phase.WAIT, intro.phase());
            assertEquals(-1f, intro.flight());
        }
    }

    @Test void theLastLeafEndsTheStoryWithAFadeNotAFlightAndEscapeLeavesAtAnyTime() {
        IntroScreen intro = book(true);
        for (int leaf = 1; leaf < 4; leaf++) { waitOutTheLock(intro); intro.turn(); }
        waitOutTheLock(intro);
        assertTrue(intro.turn());
        assertEquals(IntroScreen.State.FADE_OUT, intro.state());
        IntroScreen early = book(false);
        early.skip();
        assertEquals(IntroScreen.State.FADE_OUT, early.state());
    }

    @Test void aStoryOnBlackHasNoLeavesAndNoFlight() {
        IntroScreen intro = reading(false);
        assertEquals(-1f, intro.flight());
        revealWhole(intro); waitOutTheLock(intro); intro.turn();
        assertEquals(IntroScreen.Phase.TURN, intro.phase());
        intro.update(IntroScreen.PAGE_TURN_SECONDS);
        assertEquals(1, intro.pageIndex(), "on black the turn is the fade alone, as D77 has it");
    }
}
