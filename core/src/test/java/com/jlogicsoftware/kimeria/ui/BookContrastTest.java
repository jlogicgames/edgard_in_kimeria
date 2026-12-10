package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * #903, D217: text on the book is read at 4.5:1 or better, measured against the shipped art: every pixel of the part of a leaf
 * that text may stand on, and every pixel of the leather behind the cover's title.
 */
class BookContrastTest {
    private static final double MINIMUM = 4.5;
    private static final String OPEN_BOOK = "images/ui/intro-book.png";
    private static final int BYTE = 8, MASK = 0xff;

    private static BufferedImage image(String path) throws IOException {
        try (InputStream in = BookContrastTest.class.getResourceAsStream("/" + path)) {
            assertNotNull(in, path);
            return ImageIO.read(in);
        }
    }

    private static double channel(double value) {
        return value <= 0.03928 ? value / 12.92 : Math.pow((value + 0.055) / 1.055, 2.4);
    }

    private static double luminance(double r, double g, double b) {
        return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b);
    }

    private static double luminance(Color color) {
        return luminance(color.r, color.g, color.b);
    }

    private static double luminance(int rgb) {
        return luminance((rgb >>> 2 * BYTE & MASK) / 255.0, (rgb >>> BYTE & MASK) / 255.0, (rgb & MASK) / 255.0);
    }

    private static double contrast(double a, double b) {
        return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
    }

    private static double worst(Color text, BufferedImage picture, int left, int top, int right, int bottom) {
        double worst = Double.MAX_VALUE;
        for (int y = top; y < bottom; y++)
            for (int x = left; x < right; x++) worst = Math.min(worst, contrast(luminance(text), luminance(picture.getRGB(x, y))));
        return worst;
    }

    @Test void bothInksAreReadableOnEveryPixelOfBothLeaves() throws IOException {
        BufferedImage book = image(OPEN_BOOK);
        for (float column : new float[]{BookPage.LEFT, BookPage.RIGHT})
            for (Color ink : new Color[]{BookPage.INK, BookPage.QUIET}) {
                double worst = worst(ink, book, (int) column, (int) BookPage.TOP, (int) (column + BookPage.WIDTH), (int) BookPage.BOTTOM);
                assertTrue(worst >= MINIMUM, "ink " + ink + " at column " + column + " is " + worst);
            }
    }

    @Test void theGiltTitleIsReadableOnTheLeather() throws IOException {
        BufferedImage cover = image(BookCover.ART);
        int left = (int) ((LoadingScene.SCREEN_WIDTH - BookCover.TITLE_WIDTH) / 2f) - BookCover.X;
        int top = (int) BookCover.TITLE_TOP - BookCover.Y;
        double worst = worst(BookCover.GILT, cover, left, top, left + (int) BookCover.TITLE_WIDTH, top + FontSizes.LARGE_LINE);
        assertTrue(worst >= MINIMUM, "gilt is " + worst);
    }

    @Test void theKeyListAndPlayAreReadableOnTheBlack() {
        for (Color text : new Color[]{Overlay.HINT_GREY, Color.WHITE, HealerDialogueView.HINT})
            assertTrue(contrast(luminance(text), luminance(Color.BLACK)) >= MINIMUM, text.toString());
    }

    @Test void theWordsOnTheTouchPreviewsAreReadableForBothHands() {
        for (Color text : new Color[]{ControlsView.ACTIVE, ControlsView.DIM})
            for (Color fill : new Color[]{ControlsView.LIT_FILL, ControlsView.DIM_FILL}) {
                double ratio = contrast(luminance(text), luminance(fill));
                assertTrue(ratio >= MINIMUM, text + " on " + fill + " is " + ratio);
            }
    }
}
