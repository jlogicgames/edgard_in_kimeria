package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.math.Vector2;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.*;

/** The book's one pair of arrows and its exit sign (#1212, D320): where they stand, what a tap there means, and the art. */
class BookNavTest {
    @Test void theArrowsStandOnTheBlackUnderTheBookOnItsTwoSides() {
        assertTrue(BookNav.ARROW_TOP >= IntroBook.COVER_BOTTOM, "under the cover");
        assertTrue(BookNav.ARROW_TOP + BookNav.ARROW_HEIGHT <= BookNav.SCREEN_BOTTOM);
        assertTrue(BookNav.BACK_X >= IntroBook.BOOKMARK_X + IntroBook.BOOKMARK_WIDTH, "clear of the bookmark");
        assertTrue(BookNav.BACK_X + BookNav.ARROW_WIDTH < IntroBook.SPINE_X);
        assertTrue(BookNav.NEXT_X > IntroBook.SPINE_X && BookNav.NEXT_X + BookNav.ARROW_WIDTH <= 640f);
    }

    @Test void theKeyNameStandsOnThePaperAboveTheWords() {
        assertTrue(BookNav.KEY_TOP >= IntroBook.LEAF_TOP + 1f, "below the cover's edge");
        assertTrue(BookNav.KEY_TOP + FontSizes.LABEL <= IntroPages.TEXT_TOP, "above the first line of a page");
    }

    @Test void aTapOnTheBackArrowGoesBackAndOnTheNextArrowGoesOn() {
        float middle = BookNav.ARROW_TOP + BookNav.ARROW_HEIGHT / 2f;
        assertTrue(BookNav.inBackZone(BookNav.BACK_X + BookNav.ARROW_WIDTH / 2f, middle));
        assertFalse(BookNav.inBackZone(BookNav.NEXT_X + BookNav.ARROW_WIDTH / 2f, middle));
        assertFalse(BookNav.inBackZone(BookPage.LEFT + 5f, BookNav.BACK_ZONE_TOP - 5f), "above the zone a tap goes on");
        assertFalse(BookNav.inBackZone(BookNav.BACK_ZONE_W + 1f, middle));
    }

    @Test void aClickOnTheExitSignLeaves() {
        assertTrue(BookNav.onExit(new Vector2(TouchControls.SKIP_X, TouchControls.SKIP_Y)));
        assertTrue(BookNav.onExit(new Vector2(TouchControls.SKIP_X + TouchControls.SKIP_RADIUS, TouchControls.SKIP_Y)));
        assertFalse(BookNav.onExit(new Vector2(TouchControls.SKIP_X - TouchControls.SKIP_RADIUS - 1f, TouchControls.SKIP_Y)));
    }

    /** A solid triangle pointing right: every row starts at the left edge, the tip is the widest rows, the same above and below. */
    @Test void theArrowArtIsATrianglePointingRight() throws Exception {
        BufferedImage png;
        try (var in = BookNavTest.class.getClassLoader().getResourceAsStream(BookNav.ARROW_ART)) { png = ImageIO.read(in); }
        assertEquals(BookNav.ARROW_WIDTH, png.getWidth());
        assertEquals(BookNav.ARROW_HEIGHT, png.getHeight());
        int[] widths = new int[png.getHeight()];
        for (int y = 0; y < png.getHeight(); y++) {
            for (int x = 0; x < png.getWidth(); x++) if ((png.getRGB(x, y) >>> 24) != 0) widths[y]++;
            for (int x = 0; x < widths[y]; x++) assertEquals(0xffffffff, png.getRGB(x, y), "solid and white from the left edge, row " + y);
        }
        for (int y = 0; y < widths.length / 2; y++) assertEquals(widths[y], widths[widths.length - 1 - y], "row " + y);
        for (int y = 1; y < widths.length / 2; y++) assertTrue(widths[y] >= widths[y - 1], "wider towards the middle, row " + y);
        assertEquals(png.getWidth(), widths[widths.length / 2]);
    }
}
