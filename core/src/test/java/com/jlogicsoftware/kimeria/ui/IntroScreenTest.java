package com.jlogicsoftware.kimeria.ui;

import java.util.List;
import java.util.ArrayList;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import com.jlogicsoftware.kimeria.testsupport.MetricsFont;
import com.jlogicsoftware.kimeria.Assets;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.badlogic.gdx.graphics.g2d.BitmapFontCache;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.Gdx;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class IntroScreenTest {
    private static final String STORY = "a\n\nb\n\nc"; // 100 px each: a and b share page one, c is page two

    /** Two pages, without a book: "a" and "b" share the first. */
    private static IntroPages twoPages() { return IntroPages.ofLeaves(new String[]{"a\n\nb", "c"}, p -> 100f, IntroPages.TEXT_TOP, 12f); }

    private static IntroScreen story(boolean instant) {
        return new IntroScreen(STORY, twoPages(), null, instant, null);
    }

    private static IntroScreen reading(boolean instant) {
        IntroScreen intro = story(instant);
        intro.update(IntroScreen.FADE_IN_SECONDS);
        return intro;
    }

    /** #775: the opening unlocks a spread of the tale the moment its first leaf has started, never earlier. */
    @Test void reachedPagesCountsTheLeavesStartedSoFar() {
        IntroScreen intro = book(false);
        assertEquals(2, intro.reachedPages(), "both leaves of the first spread started at the end of the fade-in");
        revealWhole(intro);
        waitOutTheLock(intro);
        assertTrue(intro.turn());
        assertEquals(2, intro.reachedPages(), "the turn is under way: the next spread's leaf has not started");
        intro.update(IntroScreen.FLIP_SECONDS);
        assertEquals(4, intro.reachedPages());
        IntroScreen fading = new IntroScreen(STORY, twoPages(), null, false, null);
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

    // ---- back (#1212) ----

    /** Waits out the page's reveal and the input lock: the page is complete and takes a press. */
    private static void settle(IntroScreen intro) {
        intro.update(20f);
        intro.update(IntroScreen.INPUT_LOCK_SECONDS);
    }

    @Test void backShowsThePageBeforeWholeAndNotFromTheFirst() {
        IntroScreen intro = reading(false);
        settle(intro);
        assertFalse(intro.turnBack(), "the first page has nothing before it");
        assertEquals(0, intro.pageIndex());
        assertTrue(intro.turn());
        settle(intro);
        assertEquals(1, intro.pageIndex());
        assertTrue(intro.turnBack());
        assertEquals(0, intro.pageIndex());
        assertEquals(IntroScreen.Phase.WAIT, intro.phase(), "whole at once");
        assertEquals(1f, intro.paragraphAlpha(0));
        assertEquals(2, intro.reachedPages(), "a page seen stays told");
    }

    @Test void backIsSpentWhileTheInputLockRuns() {
        IntroScreen intro = reading(false);
        settle(intro);
        intro.turn();
        intro.update(IntroScreen.PAGE_TURN_SECONDS);
        assertFalse(intro.turnBack(), "the page has only just started");
        assertEquals(1, intro.pageIndex());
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

    // #416 (D95), #903, #904: the sun on the ending's arms, on the book. Leaves: "a" | "b" | the arms | "sun" | the closing line.
    private static final String ENDING = "a\n\nb\n\nsun\n\nTHE END";
    /** The paragraph beside the arms that brings the light, and the closing line of the last page (the arms' blank leaf is paragraph 2). */
    private static final int SUN = 3, THE_END = 4;

    private static IntroScreen ending(boolean instant) {
        IntroPages pages = IntroPages.ofLeaves(IntroScreen.endingLeaves(ENDING), p -> 20f, IntroPages.TEXT_TOP, IntroBook.PARAGRAPH_GAP);
        return new IntroScreen(ENDING, pages, null, instant, null, null, null, true);
    }

    /** Reads the first spread and turns it: the arms' leaf has just started. */
    private static IntroScreen atTheArms() {
        IntroScreen intro = ending(false);
        intro.update(IntroScreen.FADE_IN_SECONDS);
        revealWhole(intro);
        waitOutTheLock(intro);
        assertTrue(intro.turn());
        intro.update(IntroScreen.FLIP_SECONDS);
        assertEquals(2, intro.pageIndex());
        return intro;
    }

    @Test void theEndingIsThreeSpreadsAndTheArmsAreOnTheSecond() {
        IntroScreen intro = ending(false);
        assertEquals(5, intro.pages().pageCount(), "two spreads of the tale and the closing word's leaf of the last");
        assertEquals(SUN, intro.lightParagraph(), "the paragraph before THE END");
        intro.update(IntroScreen.FADE_IN_SECONDS);
        assertFalse(intro.armsShown(), "no arms on the first spread");
        revealWhole(intro);
        waitOutTheLock(intro);
        assertTrue(intro.turn());
        assertFalse(intro.armsShown());
        assertEquals(1f, intro.paragraphAlpha(0), "the words stay on the leaf that turns");
        assertTrue(atTheArms().armsShown());
    }

    /** Review of #903 (2026-12-10): the shield popped in the moment its leaf landed; it comes up within its dark hold. */
    @Test void theArmsComeUpOnTheirLeafWithinTheDarkHold() {
        assertTrue(IntroScreen.ARMS_APPEAR_SECONDS <= IntroScreen.ARMS_DARK_HOLD_SECONDS);
        IntroScreen intro = atTheArms();
        float first = intro.armsAlpha();
        assertTrue(first < 1f, "not whole on the first frame: " + first);
        intro.update(IntroScreen.ARMS_APPEAR_SECONDS);
        assertEquals(1f, intro.armsAlpha());
        assertEquals(KimeriaArms.DARK, intro.armsFrame(), "whole before it lights");
    }

    @Test void theSunLightsFirstAndTheTextBesideItWaitsForIt() {
        IntroScreen intro = atTheArms();
        assertEquals(KimeriaArms.DARK, intro.armsFrame());
        intro.update(IntroScreen.ARMS_DARK_HOLD_SECONDS - 0.01f);
        assertEquals(KimeriaArms.DARK, intro.armsFrame(), "still dark just before the lighting");
        int[] expected = {KimeriaArms.EMBER, KimeriaArms.GLOW, KimeriaArms.KINDLE, KimeriaArms.FLARE, KimeriaArms.FLARE};
        float[] steps = {0.02f, 0.2f, 0.2f, 0.2f, 0.19f};
        for (int i = 0; i < expected.length; i++) {
            intro.update(steps[i]);
            assertEquals(expected[i], intro.armsFrame(), "the lighting steps, 1.0 s in all");
            assertEquals(0f, intro.paragraphAlpha(SUN), "no text while the sun is lighting");
        }
        intro.update(0.2f);
        assertEquals(KimeriaArms.LIT, intro.armsFrame());
        intro.update(IntroScreen.TEXT_BEAT_SECONDS - 0.05f);
        assertEquals(2, intro.pageIndex(), "a short beat after the sun is lit, still no text");
        intro.update(0.05f);
        assertEquals(3, intro.pageIndex(), "the reading goes on by itself to the leaf beside the arms");
        assertEquals(0f, intro.paragraphAlpha(SUN), 1e-3f, "the text starts exactly after the beat");
        intro.update(IntroScreen.PARAGRAPH_FADE_SECONDS / 2f);
        assertEquals(0.5f, intro.paragraphAlpha(SUN), 0.05f, "then it rises");
        assertEquals(0f, intro.paragraphAlpha(THE_END), "the closing word is on the next spread");
        assertEquals(IntroScreen.Phase.REVEAL, intro.phase());
        intro.update(10f);
        assertEquals(IntroScreen.Phase.WAIT, intro.phase());
        assertEquals(KimeriaArms.LIT, intro.armsFrame());
    }

    @Test void aPressDuringTheSunCompletesTheSunAndTheTextStillFollows() {
        IntroScreen intro = atTheArms();
        waitOutTheLock(intro);
        assertEquals(KimeriaArms.EMBER, intro.armsFrame(), "the sun is lighting");
        assertTrue(intro.turn(), "the press completes the sun");
        assertEquals(KimeriaArms.LIT, intro.armsFrame(), "the sun is in its end state");
        assertEquals(0f, intro.paragraphAlpha(SUN), "no text yet: the animation is not skipped unseen");
        assertFalse(intro.turn(), "locked after the press");
        intro.update(1f / 60f);
        assertEquals(3, intro.pageIndex());
        waitOutTheLock(intro);
        assertTrue(intro.paragraphAlpha(SUN) > 0f, "the text has begun to appear");
        assertTrue(intro.turn(), "the next press shows the whole leaf (D77)");
        assertEquals(IntroScreen.Phase.WAIT, intro.phase());
    }

    @Test void withInstantTextTheArmsAreLitAndTheirSpreadIsWholeAtOnce() {
        IntroScreen intro = ending(true);
        intro.update(IntroScreen.FADE_IN_SECONDS);
        waitOutTheLock(intro);
        assertTrue(intro.turn());
        assertEquals(3, intro.pageIndex(), "no wait on the arms' leaf");
        assertEquals(IntroScreen.Phase.WAIT, intro.phase());
        assertTrue(intro.armsShown());
        assertEquals(KimeriaArms.LIT, intro.armsFrame());
        assertEquals(1f, intro.paragraphAlpha(SUN));
    }

    /** Reads past the arms' spread and turns it: the last page has just opened. */
    private static IntroScreen atTheLastPage() {
        IntroScreen intro = atTheArms();
        intro.update(IntroScreen.TEXT_START_AT);
        waitOutTheLock(intro);
        assertTrue(intro.turn(), "the press shows the whole leaf");
        assertEquals(1f, intro.paragraphAlpha(SUN));
        assertFalse(intro.turn(), "locked after the leaf is shown whole, as on every leaf");
        waitOutTheLock(intro);
        assertTrue(intro.turn(), "a fresh press turns to the last page");
        assertEquals(IntroScreen.Phase.TURN, intro.phase());
        assertTrue(intro.armsShown(), "the arms stay until the leaf covers them");
        intro.update(IntroScreen.FLIP_SECONDS);
        assertEquals(4, intro.pageIndex());
        return intro;
    }

    @Test void theLastPageIsWholeAtOnceAndOneMorePressClosesTheBook() {
        IntroScreen intro = atTheLastPage();
        assertEquals(IntroScreen.Phase.WAIT, intro.phase(), "nothing on it appears in turn");
        assertEquals(1f, intro.paragraphAlpha(THE_END));
        assertEquals(0f, intro.paragraphAlpha(SUN));
        assertTrue(intro.endpaperShown());
        assertFalse(intro.armsShown(), "the arms are a page behind");
        assertFalse(intro.turn(), "a held button does not close the book unseen");
        waitOutTheLock(intro);
        assertTrue(intro.turn());
        assertTrue(intro.bookClosed());
        assertFalse(intro.endpaperShown(), "the closed cover is what is left");
        assertEquals(IntroScreen.State.READING, intro.state(), "it lies whole before it fades");
        intro.update(IntroScreen.CLOSED_HOLD_SECONDS - 0.01f);
        assertEquals(IntroScreen.State.READING, intro.state());
        assertEquals(0f, intro.alpha(), "not dimmed yet");
        intro.update(0.02f);
        assertEquals(IntroScreen.State.FADE_OUT, intro.state());
        intro.update(IntroScreen.FADE_OUT_SECONDS);
        assertTrue(intro.done());
    }

    /** Review of #904 (2026-12-10): the closed book was seen only while it faded. Its hold ends early for a fresh press or a skip. */
    @Test void aFreshPressOrASkipCutsTheClosedBooksHoldShort() {
        IntroScreen intro = atTheLastPage();
        waitOutTheLock(intro);
        assertTrue(intro.turn());
        assertFalse(intro.turn(), "the second press of a double tap does nothing");
        assertEquals(IntroScreen.State.READING, intro.state());
        waitOutTheLock(intro);
        assertTrue(intro.turn());
        assertEquals(IntroScreen.State.FADE_OUT, intro.state());
        assertTrue(intro.bookClosed(), "it is the closed book that fades");

        intro = atTheLastPage();
        waitOutTheLock(intro);
        assertTrue(intro.turn());
        intro.skip();
        assertEquals(IntroScreen.State.FADE_OUT, intro.state());
        assertTrue(intro.bookClosed());
    }

    @Test void escapeOnTheLastPageFadesItOutOpen() {
        IntroScreen intro = atTheLastPage();
        intro.skip();
        assertFalse(intro.bookClosed(), "only the page's own press closes the book");
        assertTrue(intro.endpaperShown());
    }

    @Test void withInstantTextAPressASpreadOpensTheLastPageAndTheNextClosesTheBook() {
        IntroScreen intro = ending(true);
        intro.update(IntroScreen.FADE_IN_SECONDS);
        for (int press = 0; press < 2; press++) { waitOutTheLock(intro); assertTrue(intro.turn()); }
        assertEquals(4, intro.pageIndex());
        assertTrue(intro.endpaperShown());
        waitOutTheLock(intro);
        assertTrue(intro.turn());
        assertTrue(intro.bookClosed());
    }

    @Test void escapeWhileTheSunIsDarkFadesTheArmsOutDark() {
        IntroScreen intro = atTheArms();
        intro.update(0.4f);
        intro.skip();
        intro.update(IntroScreen.FADE_OUT_SECONDS / 2f);
        assertEquals(KimeriaArms.DARK, intro.armsFrame());
    }

    // ---- the opening on its book (#535, #536, D133): a page is a leaf, two leaves a spread ----

    /** Four leaves of two paragraphs each (paragraphs 0-1, 2-3, 4-5, 6-7), no art. */
    private static IntroScreen book(boolean instant) {
        String[] leaves = {"a\n\nb", "c\n\nd", "e\n\nf", "g\n\nh"};
        IntroScreen intro = new IntroScreen(String.join("\n\n", leaves), IntroPages.ofLeaves(leaves, p -> 20f, IntroPages.TEXT_TOP, IntroBook.PARAGRAPH_GAP),
            null, instant, null, null, null, true);
        intro.update(IntroScreen.FADE_IN_SECONDS);
        return intro;
    }

    private static void revealWhole(IntroScreen intro) { intro.update(30f); }

    /** #1226 (D327): the left leaf at once, the right one when the left is 15 % in, with no press between them. */
    @Test void bothLeavesOfASpreadAppearAsOneWaveOfInk() {
        IntroScreen intro = book(false);
        assertEquals(1, intro.pageIndex(), "both leaves have started");
        assertEquals(0f, intro.paragraphAlpha(0));
        intro.update(IntroScreen.WAVE_SECONDS);
        assertEquals(0.15f, intro.paragraphAlpha(0), 0.001f);
        assertEquals(0.15f, intro.paragraphAlpha(1), 0.001f, "a leaf of several paragraphs appears as one");
        assertEquals(0f, intro.paragraphAlpha(2), 0.001f, "the right leaf begins now");
        intro.update(IntroScreen.PARAGRAPH_FADE_SECONDS / 2f);
        assertEquals(0.65f, intro.paragraphAlpha(0), 0.001f);
        assertEquals(0.5f, intro.paragraphAlpha(2), 0.001f);
        assertEquals(0.5f, intro.paragraphAlpha(3), 0.001f);
        assertEquals(0f, intro.paragraphAlpha(4), "nothing of the next spread");
        assertEquals(IntroScreen.Phase.REVEAL, intro.phase());
        intro.update(IntroScreen.PARAGRAPH_FADE_SECONDS / 2f + 0.001f);
        assertEquals(IntroScreen.Phase.WAIT, intro.phase(), "whole when the right leaf is");
        for (int i = 0; i < 4; i++) assertEquals(1f, intro.paragraphAlpha(i));
    }

    @Test void aPressWhileTheInkAppearsShowsTheWholeSpreadAndTheNextTurnsIt() {
        IntroScreen intro = book(false);
        assertFalse(intro.turn(), "locked right after the spread starts");
        waitOutTheLock(intro);
        assertTrue(intro.paragraphAlpha(2) < 1f);
        assertTrue(intro.turn());
        for (int i = 0; i < 4; i++) assertEquals(1f, intro.paragraphAlpha(i));
        assertEquals(1, intro.pageIndex());
        assertFalse(intro.turn(), "locked again");
        waitOutTheLock(intro);
        assertTrue(intro.turn());
        assertEquals(IntroScreen.Phase.TURN, intro.phase());
    }

    @Test void backShowsTheSpreadBeforeWhole() {
        IntroScreen intro = book(false);
        settle(intro);
        assertFalse(intro.canTurnBack(), "nothing before the first spread");
        assertTrue(intro.turn());
        settle(intro);
        assertEquals(3, intro.pageIndex());
        assertTrue(intro.turnBack());
        assertEquals(1, intro.pageIndex());
        for (int i = 0; i < 4; i++) assertEquals(1f, intro.paragraphAlpha(i));
        assertEquals(0f, intro.paragraphAlpha(4));
    }

    @Test void aPressTurnsTheSpreadWithItsWordsAndTheNextOneStarts() {
        IntroScreen intro = book(false);
        revealWhole(intro); waitOutTheLock(intro);
        assertEquals(IntroScreen.Phase.WAIT, intro.phase());
        assertTrue(intro.turn());
        assertEquals(IntroScreen.Phase.TURN, intro.phase());
        assertEquals(1, intro.pageIndex());
        assertEquals(0f, intro.flight(), "it flies at once: what has been told is not faded (the author, 2026-12-10)");
        intro.update(IntroScreen.FLIP_SECONDS / 2f);
        assertEquals(1f, intro.paragraphAlpha(2), "the words stay on the leaf that flies");
        assertEquals(1f, intro.paragraphAlpha(0), "and on the one it has not covered yet");
        assertEquals(0.5f, intro.flight(), 0.001f);
        assertFalse(intro.turn(), "no press during the turn");
        intro.update(IntroScreen.FLIP_SECONDS / 2f);
        assertEquals(3, intro.pageIndex(), "the next spread");
        assertEquals(IntroScreen.Phase.REVEAL, intro.phase());
        assertEquals(-1f, intro.flight());
        assertEquals(0f, intro.paragraphAlpha(0), "the old spread is gone");
    }

    @Test void aSkipLeavesTheLeafInTheAirUnderTheFade() {
        IntroScreen intro = book(false);
        revealWhole(intro); waitOutTheLock(intro); intro.turn();
        intro.update(IntroScreen.FLIP_SECONDS / 2f);
        intro.skip();
        intro.update(IntroScreen.FADE_OUT_SECONDS / 2f);
        assertEquals(0.5f, intro.flight(), 0.001f);
        intro.update(IntroScreen.FADE_OUT_SECONDS);
        assertEquals(-1f, intro.flight());
    }

    @Test void instantTextTurnsEverySpreadAtOnceWithNoFadeAndNoFlight() {
        IntroScreen intro = book(true);
        assertEquals(IntroScreen.Phase.WAIT, intro.phase());
        for (int i = 0; i < 4; i++) assertEquals(1f, intro.paragraphAlpha(i), "both leaves at once");
        waitOutTheLock(intro);
        assertTrue(intro.turn());
        assertEquals(3, intro.pageIndex());
        assertEquals(IntroScreen.Phase.WAIT, intro.phase());
        assertEquals(-1f, intro.flight());
    }

    @Test void theLastLeafEndsTheStoryWithAFadeNotAFlightAndEscapeLeavesAtAnyTime() {
        IntroScreen intro = book(true);
        waitOutTheLock(intro); intro.turn();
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

    /** #1212: the key is named for the pad before the keyboard and not at all on touch. */
    @Test void theKeyNameFollowsTheInputMode() {
        assertEquals(IntroScreen.SkipHint.NONE, IntroScreen.skipHintFor(true, true));
        assertEquals(IntroScreen.SkipHint.NONE, IntroScreen.skipHintFor(true, false));
        assertEquals(IntroScreen.SkipHint.GAMEPAD, IntroScreen.skipHintFor(false, true));
        assertEquals(IntroScreen.SkipHint.KEYBOARD, IntroScreen.skipHintFor(false, false));
    }

    /** #1212: only the chosen mode's key name is queued, in the pale ink on the dark inside of the back cover. */
    @Test void onlyTheChosenKeyNameIsQueuedAndInThePaleInkOnTheLastSpread() {
        var previous = Gdx.files;
        Gdx.files = new HeadlessFiles();
        GdxNativesLoader.load();
        try {
            List<BitmapFontCache> queued = new ArrayList<>();
            Overlay overlay = new Overlay(new Assets() {
                @Override public BitmapFont font(int size) { return new MetricsFont(size); }
            }, 640, 360, null) {
                @Override public void queueBlock(BitmapFontCache block, float alpha) { if (alpha > 0f) queued.add(block); }
            };
            BitmapFontCache[] names = new BitmapFontCache[4];
            for (int i = 0; i < names.length; i++) names[i] = overlay.storyBlock("x", 0f, 0f, 60f);
            for (boolean last : new boolean[]{false, true}) {
                IntroPages pages = IntroPages.ofLeaves(IntroScreen.endingLeaves(ENDING), p -> 20f, IntroPages.TEXT_TOP, IntroBook.PARAGRAPH_GAP);
                BitmapFontCache[] blocks = new BitmapFontCache[pages.paragraphCount()];
                for (int i = 0; i < blocks.length; i++) blocks[i] = overlay.storyBlock("x", IntroBook.COLUMN_LEFT, IntroPages.TEXT_TOP, IntroBook.COLUMN_WIDTH);
                IntroScreen intro = new IntroScreen(ENDING, pages, blocks, true, null, null, null, true);
                intro.setSkipHints(names[0], names[1], names[2], names[3]);
                intro.update(IntroScreen.FADE_IN_SECONDS);
                while (last && !intro.endpaperShown()) { intro.update(30f); waitOutTheLock(intro); assertTrue(intro.turn()); }
                IntroScreen.SkipHint[] modes = {IntroScreen.SkipHint.NONE, IntroScreen.SkipHint.KEYBOARD, IntroScreen.SkipHint.GAMEPAD};
                for (IntroScreen.SkipHint mode : modes) {
                    queued.clear();
                    intro.skipHint(mode);
                    intro.render(new NoopBatch(), overlay);
                    int expected = mode == IntroScreen.SkipHint.NONE ? -1 : (last ? 2 : 0) + (mode == IntroScreen.SkipHint.GAMEPAD ? 1 : 0);
                    for (int i = 0; i < names.length; i++) assertEquals(i == expected, queued.contains(names[i]), mode + " last " + last + " name " + i);
                }
            }
        } finally {
            Gdx.files = previous;
        }
    }

    /** #1212: going back in the ending steps over the arms' leaf, which has no words. */
    @Test void backInTheEndingStepsOverTheArmsLeaf() {
        IntroScreen intro = atTheArms();
        int arms = intro.pageIndex();
        intro.update(30f);
        waitOutTheLock(intro);
        assertTrue(intro.turn());
        intro.update(30f);
        waitOutTheLock(intro);
        while (intro.pageIndex() <= arms) { assertTrue(intro.turn()); intro.update(30f); waitOutTheLock(intro); }
        assertEquals(arms + 1, intro.pageIndex());
        assertTrue(intro.turnBack());
        assertEquals(arms - 1, intro.pageIndex());
    }
}
