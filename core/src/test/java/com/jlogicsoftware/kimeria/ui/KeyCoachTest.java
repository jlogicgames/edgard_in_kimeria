package com.jlogicsoftware.kimeria.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The keyboard tutorial (#979, D282): each key is named at its first use, for a readable time, until its action is done, and again after a restart. Pure: fed synthetic frames. */
class KeyCoachTest {
    private final KeyCoach coach = new KeyCoach();

    private static int zone(KeyCoach.Step step) { return KeyCoach.zoneBit(step); }

    @Test void aStepShowsOnlyInItsOwnZone() {
        assertNull(coach.update(0, 64, false));
        assertEquals(KeyCoach.Step.JUMP, coach.update(zone(KeyCoach.Step.JUMP), 700, false));
        coach.restart();
        assertNull(coach.update(zone(KeyCoach.Step.SWORD) & ~zone(KeyCoach.Step.SWORD), 700, false));
    }

    private void seconds(float s) { for (int i = 0; i < Math.round(s * 60); i++) coach.tick(1f / 60f); }

    @Test void moveEndsWhenTheHeroHasWalkedButStaysOnForAReadableTime() {
        int z = zone(KeyCoach.Step.MOVE);
        assertEquals(KeyCoach.Step.MOVE, coach.update(z, 64, false));
        assertEquals(KeyCoach.Step.MOVE, coach.update(z, 64 + KeyCoach.WALKED_UNITS - 1, false));
        assertEquals(KeyCoach.Step.MOVE, coach.update(z, 64 + KeyCoach.WALKED_UNITS, false), "walked at once: still readable");
        assertTrue(coach.over(KeyCoach.Step.MOVE));
        seconds(KeyCoach.MIN_SHOW_SECONDS - 0.5f);
        assertEquals(KeyCoach.Step.MOVE, coach.update(z, 200, false));
        seconds(1f);
        assertNull(coach.update(z, 200, false), "after the hold it is gone");
        assertNull(coach.update(z, 64, false), "and does not come back in the same visit");
    }

    @Test void aShownStepOutlivesTheZoneAndTheActionForTheMinimumTime() {
        assertEquals(KeyCoach.Step.JUMP, coach.update(zone(KeyCoach.Step.JUMP), 700, false));
        coach.done(KeyCoach.Step.JUMP);
        assertEquals(KeyCoach.Step.JUMP, coach.update(0, 900, false), "out of the zone, action done: held");
        seconds(KeyCoach.MIN_SHOW_SECONDS + .1f);
        assertNull(coach.update(0, 900, false));
    }

    @Test void aStepInItsZoneStaysUntilTheActionIsDone() {
        int z = zone(KeyCoach.Step.JUMP);
        assertEquals(KeyCoach.Step.JUMP, coach.update(z, 700, false));
        seconds(10f);
        assertEquals(KeyCoach.Step.JUMP, coach.update(z, 800, false), "no action yet: it stays past the minimum");
    }

    @Test void restartOpensEveryStepAgain() {
        for (KeyCoach.Step step : KeyCoach.Step.values()) coach.done(step);
        coach.restart();
        for (KeyCoach.Step step : KeyCoach.Step.values()) assertFalse(coach.over(step));
        assertEquals(KeyCoach.Step.SWORD, coach.update(zone(KeyCoach.Step.SWORD), 100, false), "a retried room names its key again");
        coach.done(KeyCoach.Step.SWORD);
        coach.restart();
        assertNull(coach.update(0, 100, false), "nothing is held over a restart");
        assertEquals(KeyCoach.Step.SWORD, coach.update(zone(KeyCoach.Step.SWORD), 100, false));
    }

    @Test void jumpAndSwordEndOnTheActionAfterTheirHold() {
        for (KeyCoach.Step step : new KeyCoach.Step[]{KeyCoach.Step.JUMP, KeyCoach.Step.SWORD}) {
            coach.restart();
            assertEquals(step, coach.update(zone(step), 100, false));
            coach.done(step);
            seconds(KeyCoach.MIN_SHOW_SECONDS + .1f);
            assertNull(coach.update(zone(step), 100, false));
        }
    }

    @Test void anActionDoneBeforeTheZoneSpoilsThePromptUntilTheRoomRestarts() {
        coach.done(KeyCoach.Step.JUMP);
        assertNull(coach.update(zone(KeyCoach.Step.JUMP), 700, false));
        coach.restart();
        assertEquals(KeyCoach.Step.JUMP, coach.update(zone(KeyCoach.Step.JUMP), 700, false));
    }

    @Test void throwWaitsForTheStoneAndEndsOnTheThrow() {
        int z = zone(KeyCoach.Step.THROW);
        assertNull(coach.update(z, 3700, false), "no stone in hand, no prompt");
        assertEquals(KeyCoach.Step.THROW, coach.update(z, 3700, true));
        coach.done(KeyCoach.Step.THROW);
        seconds(KeyCoach.MIN_SHOW_SECONDS + .1f);
        assertNull(coach.update(z, 3700, true));
    }

    @Test void theThrowIsNotHeldOnceTheHandIsEmpty() {
        int z = zone(KeyCoach.Step.THROW);
        assertEquals(KeyCoach.Step.THROW, coach.update(z, 3700, true));
        assertNull(coach.update(z, 3700, false), "put down inside the hold (D333)");
        assertEquals(KeyCoach.Step.THROW, coach.update(z, 3700, true), "picked up again, not thrown yet");
        coach.done(KeyCoach.Step.THROW);
        assertNull(coach.update(z, 3700, false), "thrown inside the hold");
    }

    @Test void everyMapValueIsRecognisedAndATouchValueIsNot() {
        for (KeyCoach.Step step : KeyCoach.Step.values()) assertEquals(step, KeyCoach.Step.find(step.property()));
        assertNull(KeyCoach.Step.find("stick-drag"));
        assertNull(KeyCoach.Step.find(""));
    }
}
