package com.jlogicsoftware.kimeria.web;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** One press of Esc in full screen acts once, whatever the browser shows the page of it (#1250, D335). */
class EscapeWatchTest {
    private static final double T = 10_000;
    private final EscapeWatch watch = new EscapeWatch();

    @Test void anEndNobodyAskedForIsOneEsc() {
        watch.entered();
        watch.left(T, true, false);
        assertTrue(watch.take());
        assertFalse(watch.take(), "once");
    }

    @Test void theDisplayRowIsNoEscButARefusedExitForgetsIt() {
        watch.ask(true);
        watch.left(T, true, false);
        assertFalse(watch.take());
        watch.ask(true);
        watch.ask(false); // the browser refused
        watch.left(T, true, false);
        assertTrue(watch.take());
    }

    @Test void anEndAfterAnEscThePageWasGivenIsThatPress() {
        assertTrue(watch.keyDown(T, false), "the game gets the press");
        watch.keyUp();
        watch.left(T + EscapeWatch.SAME_PRESS_MS, true, false);
        assertFalse(watch.take());
        watch.left(T + EscapeWatch.SAME_PRESS_MS + 1, true, false);
        assertTrue(watch.take(), "long after it, a press of its own");
    }

    @Test void theLongHoldThatEndsALockedFullScreenIsNoSecondPress() {
        watch.keyDown(T, false);
        watch.left(T + 2 * EscapeWatch.SAME_PRESS_MS, true, true);
        assertFalse(watch.take());
        assertTrue(watch.takeHeldEnd(), "the level pauses again");
        assertFalse(watch.takeHeldEnd(), "once");
    }

    @Test void onlyAHoldOfALockedKeyIsAHeldEnd() {
        watch.left(T, true, true); // the browser's own button
        assertFalse(watch.takeHeldEnd());
        watch.keyDown(T + 5000, false);
        watch.left(T + 5100, true, false); // a browser without the lock that shows the press as well
        assertFalse(watch.takeHeldEnd());
        watch.ask(true);
        watch.left(T + 5200, true, true); // the Display row
        assertFalse(watch.takeHeldEnd());
    }

    @Test void aLateOrRepeatedKeyOfACountedEndIsKeptFromTheGame() {
        watch.left(T, true, false);
        assertFalse(watch.keyDown(T + EscapeWatch.LATE_KEY_MS / 2, false), "late");
        assertFalse(watch.keyDown(T + 1000, true), "still held");
    }

    @Test void aQuickSecondPressReachesTheGame() {
        watch.left(T, true, false);
        assertTrue(watch.keyDown(T + 300, false), "the release of the first was never shown");
    }

    @Test void afterAReleaseEveryKeydownIsANewPress() {
        watch.left(T, true, false);
        watch.keyUp();
        assertTrue(watch.keyDown(T + EscapeWatch.LATE_KEY_MS / 2, false));
    }

    @Test void aHeldKeyThatLostTheFocusForAMomentIsNoNewPress() {
        assertTrue(watch.keyDown(T, false));
        assertTrue(watch.keyDown(T + 30, true), "the game knows its own repeats");
        watch.blur();
        assertFalse(watch.keyDown(T + 60, true));
        assertTrue(watch.keyDown(T + 500, false), "a fresh press");
    }

    @Test void aKeyLetGoOutsideThePageIsNotHeldForEver() {
        watch.keyDown(T, false);
        watch.blur();
        watch.left(T + EscapeWatch.SAME_PRESS_MS + 1, true, false);
        assertTrue(watch.take());
    }

    @Test void whatCameBeforeFullScreenBelongsToTheWindow() {
        watch.keyDown(T, false);
        watch.ask(true);
        watch.entered();
        watch.left(T + 100, true, false);
        assertTrue(watch.take());
    }

    @Test void aPageThePlayerHasLeftCountsNothing() {
        watch.left(T, false, false);
        assertFalse(watch.take());
    }
}
