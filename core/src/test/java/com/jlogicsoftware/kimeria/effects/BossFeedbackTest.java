package com.jlogicsoftware.kimeria.effects;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BossFeedbackTest {
    @Test void retryAnimatesFromTheLastHealthToFullInAQuarterSecond() {
        BossFeedback feedback = new BossFeedback();
        feedback.restored(2, 12);
        assertEquals(2f, feedback.displayedEnergy(12));
        feedback.update(.125f);
        assertEquals(7f, feedback.displayedEnergy(12));
        feedback.update(.125f);
        assertEquals(12f, feedback.displayedEnergy(12));
        assertEquals(0f, feedback.restoreAlpha());
    }

    @Test void elixirDamageHighlightsAllFiveLostSegmentsAndThenClears() {
        BossFeedback feedback = new BossFeedback();
        feedback.damaged(12, 7); // the elixir's sword hit takes 5 (#874); it took 10 before
        assertEquals(7f, feedback.displayedEnergy(7));
        assertEquals(0f, feedback.lostSegmentAlpha(6));
        assertEquals(1f, feedback.lostSegmentAlpha(7));
        assertEquals(1f, feedback.lostSegmentAlpha(11));
        feedback.update(.125f);
        assertEquals(.5f, feedback.lostSegmentAlpha(7));
        feedback.update(.125f);
        assertEquals(0f, feedback.lostSegmentAlpha(11));
    }

    @Test void aFreshRetryCannotCarryDamageFlashesFromTheFailedAttempt() {
        BossFeedback feedback = new BossFeedback();
        feedback.damaged(12, 11);
        feedback.restored(11, 12);
        assertEquals(0f, feedback.lostSegmentAlpha(11));
        feedback.update(0);
        assertEquals(11f, feedback.displayedEnergy(12));
        feedback.update(1);
        assertEquals(12f, feedback.displayedEnergy(12));
    }
}
