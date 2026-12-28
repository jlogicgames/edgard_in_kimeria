package com.jlogicsoftware.kimeria.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Where the paused frame is on its way to the left leaf and back (D326). */
class PauseBookTest {
    private static final float EPS = 0.01f, STEP = 1f / 60f;

    @Test void theWayInStartsWithTheWholeScreenAndEndsOnTheLeftLeaf() {
        PauseBook book = new PauseBook();
        book.open(false);
        book.place(320, 180, false);
        assertRect(book, 0, 0, 640, 360);
        assertEquals(0, book.fromX(), EPS);
        assertEquals(640, book.right(false), EPS);
        assertFalse(book.still());
        float right = 640;
        for (float t = 0; t < PauseBook.SECONDS + STEP; t += STEP) {
            assertFalse(book.update(STEP), "the way in gives nothing back");
            assertTrue(book.right(false) <= right, "the page is only uncovered further");
            right = book.right(false);
        }
        assertTrue(book.still());
        book.place(320, 180, false);
        assertRect(book, PauseBook.X, PauseBook.Y, PauseBook.WIDTH, PauseBook.HEIGHT);
        assertTrue(book.right(false) < IntroBook.SPINE_X, "the right leaf is free");
    }

    @Test void theDrawingHoldsTheHeroAndNeverShowsPastTheScreen() {
        PauseBook book = new PauseBook();
        book.open(true);
        float partW = PauseBook.WIDTH * PauseBook.REDUCTION, partH = PauseBook.HEIGHT * PauseBook.REDUCTION;
        for (float x = 0; x <= 640; x += 40) for (float y = 0; y <= 360; y += 40) {
            book.place(x, y, false);
            assertTrue(book.fromX() >= 0 && book.fromX() + partW <= 640, "x " + x);
            assertTrue(book.fromY() >= 0 && book.fromY() + partH <= 360, "y " + y);
            assertTrue(x >= book.fromX() && x <= book.fromX() + partW && y >= book.fromY() && y <= book.fromY() + partH, "the hero at " + x + ", " + y);
        }
    }

    @Test void aConversationTurnsToInkWhereItStands() {
        PauseBook book = new PauseBook();
        book.open(true);
        book.place(0, 0, true);
        assertRect(book, PauseBook.TALK_X, PauseBook.TALK_Y, PauseBook.TALK_WIDTH, PauseBook.TALK_HEIGHT);
        assertEquals(book.x(), book.fromX(), EPS);
        assertEquals(book.y(), book.fromY(), EPS);
        assertTrue(book.right(true) < IntroBook.SPINE_X);
    }

    @Test void theWayBackEndsOnceOnTheWholeScreen() {
        PauseBook book = new PauseBook();
        book.open(true);
        assertFalse(book.update(STEP), "a page that lies still gives nothing back");
        book.close();
        assertTrue(book.closing());
        int ends = 0;
        for (float t = 0; t < 2 * PauseBook.SECONDS; t += STEP) if (book.update(STEP)) ends++;
        assertEquals(1, ends);
        assertFalse(book.closing());
        assertEquals(0, book.progress(), EPS);
    }

    @Test void theDrawingAndTheRoomCodeKeepToTheLeaf() {
        assertTrue(PauseBook.X >= BookPage.LEFT - 8 && PauseBook.X + PauseBook.WIDTH <= BookPage.LEFT + BookPage.WIDTH + 8);
        assertTrue(PauseBook.Y >= BookPage.TOP && PauseBook.Y + PauseBook.HEIGHT < PauseBook.CODE_TOP);
        assertTrue(PauseBook.CODE_TOP + 2 * FontSizes.LARGE_LINE <= BookPage.BOTTOM, "a code of two lines still ends on the page");
    }

    private static void assertRect(PauseBook book, float x, float y, float width, float height) {
        assertEquals(x, book.x(), EPS);
        assertEquals(y, book.y(), EPS);
        assertEquals(width, book.width(), EPS);
        assertEquals(height, book.height(), EPS);
    }
}
