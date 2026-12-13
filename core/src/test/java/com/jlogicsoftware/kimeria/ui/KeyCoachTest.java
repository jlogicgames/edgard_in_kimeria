package com.jlogicsoftware.kimeria.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The keyboard tutorial (#979, D282): each key is named once, at its first use, and never again. Pure: fed synthetic frames. */
class KeyCoachTest {
    private final KeyCoach coach = new KeyCoach();

    private static int zone(KeyCoach.Step step) { return KeyCoach.zoneBit(step); }

    @Test void aStepShowsOnlyInItsOwnZone() {
        assertNull(coach.update(0, 64, false));
        assertEquals(KeyCoach.Step.JUMP, coach.update(zone(KeyCoach.Step.JUMP), 700, false));
        assertNull(coach.update(zone(KeyCoach.Step.SWORD) & ~zone(KeyCoach.Step.SWORD), 700, false));
    }

    @Test void moveEndsWhenTheHeroHasWalkedAndNeverReturns() {
        int z = zone(KeyCoach.Step.MOVE);
        assertEquals(KeyCoach.Step.MOVE, coach.update(z, 64, false));
        assertEquals(KeyCoach.Step.MOVE, coach.update(z, 64 + KeyCoach.WALKED_UNITS - 1, false));
        assertNull(coach.update(z, 64 + KeyCoach.WALKED_UNITS, false));
        assertNull(coach.update(z, 64, false), "once over, back at the start it stays over");
        assertTrue(coach.over(KeyCoach.Step.MOVE));
    }

    @Test void jumpAndSwordEndOnTheActionAndNeverReturn() {
        for (KeyCoach.Step step : new KeyCoach.Step[]{KeyCoach.Step.JUMP, KeyCoach.Step.SWORD}) {
            assertEquals(step, coach.update(zone(step), 100, false));
            coach.done(step);
            assertNull(coach.update(zone(step), 100, false));
        }
    }

    @Test void anActionDoneBeforeTheZoneSpoilsThePrompt() {
        coach.done(KeyCoach.Step.JUMP);
        assertNull(coach.update(zone(KeyCoach.Step.JUMP), 700, false));
    }

    @Test void throwWaitsForTheStoneAndEndsOnTheThrow() {
        int z = zone(KeyCoach.Step.THROW);
        assertNull(coach.update(z, 3700, false), "no stone in hand, no prompt");
        assertEquals(KeyCoach.Step.THROW, coach.update(z, 3700, true));
        coach.done(KeyCoach.Step.THROW);
        assertNull(coach.update(z, 3700, true));
    }

    @Test void everyMapValueIsRecognisedAndATouchValueIsNot() {
        for (KeyCoach.Step step : KeyCoach.Step.values()) assertEquals(step, KeyCoach.Step.find(step.property()));
        assertNull(KeyCoach.Step.find("stick-drag"));
        assertNull(KeyCoach.Step.find(""));
    }
}
