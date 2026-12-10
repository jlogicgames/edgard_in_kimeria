package com.jlogicsoftware.kimeria.ui;

import com.jlogicsoftware.kimeria.localization.FontCharacters;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

/** D70 (#335), D185 (#771): every size the views use is baked, no baked size is unused, and the face's own grid is kept. */
class FontSizesTest {
    private static final int[] USED = {FontSizes.LABEL, FontSizes.BODY, FontSizes.DIALOGUE, FontSizes.ROTATE_PROMPT,
        FontSizes.ZONE, FontSizes.BUTTON, FontSizes.COUNT, FontSizes.TITLE, FontSizes.STORY};

    @Test void everyUsedSizeIsBakedAndEveryBakedSizeIsUsed() {
        for (int size : USED) assertTrue(Arrays.stream(FontCharacters.SIZES).anyMatch(s -> s == size), "not baked: " + size);
        for (int size : FontCharacters.SIZES) assertTrue(Arrays.stream(USED).anyMatch(s -> s == size), "baked but unused: " + size);
    }

    /** D185: only whole multiples of the face's 12 px grid are baked, so no size blurs the pixels; there is no tier above them. */
    @Test void everyBakedSizeIsAWholeMultipleOfTheFacesGrid() {
        assertEquals(FontSizes.TEXT, FontSizes.LABEL);
        assertEquals(FontSizes.TEXT, FontSizes.BODY);
        assertEquals(FontSizes.LARGE, FontSizes.DIALOGUE, "the healer's words are the story's size (D217)");
        for (int size : FontCharacters.SIZES) assertEquals(0, size % FontSizes.TEXT, "baked size " + size);
        assertEquals(2 * FontSizes.TEXT, FontSizes.LARGE);
    }

    /** The author's decisions of 2026-12-04: the zone message is twice the other text, and the prompt is as large as the title. */
    @Test void theZoneMessageAndTheTitleAreTwiceTheText() {
        assertEquals(2 * FontSizes.TEXT, FontSizes.ZONE);
                assertEquals(FontSizes.TITLE, FontSizes.STORY);
        assertTrue(FontSizes.ROTATE_PROMPT >= FontSizes.TITLE, "the prompt is as large as the title: it has to be impossible to miss");
    }
}
