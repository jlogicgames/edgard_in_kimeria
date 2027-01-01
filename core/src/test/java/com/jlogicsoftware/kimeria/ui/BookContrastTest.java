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
            for (Color ink : new Color[]{BookPage.INK, BookPage.QUIET, BookPage.CHILD_INK}) {
                double worst = worst(ink, book, (int) column, (int) BookPage.TOP, (int) (column + BookPage.WIDTH), (int) BookPage.BOTTOM);
                assertTrue(worst >= MINIMUM, "ink " + ink + " at column " + column + " is " + worst);
            }
    }

    /** #920, D215: each ink of the page number on every pixel under the widest number of its corner, on a held and on a torn leaf. */
    @Test void thePageNumberIsReadableOnAHeldAndOnATornLeaf() throws IOException {
        BufferedImage book = image(OPEN_BOOK), torn = image(IntroBook.TORN_ART);
        int widest = 38, top = (int) IntroBook.NUMBER_TOP, bottom = top + FontSizes.CAP_HEIGHT;
        int tornLeft = IntroBook.SPINE_X - IntroBook.LEAF_WIDTH; // the torn strip holds the two leaves side by side from here
        for (int left : new int[]{(int) IntroBook.NUMBER_LEFT, (int) IntroBook.NUMBER_RIGHT - widest}) {
            double held = worst(BookPage.INK, book, left, top, left + widest, bottom);
            double missing = worst(IntroBook.TORN_NUMBER_INK, torn, left - tornLeft, top - IntroBook.LEAF_TOP,
                left - tornLeft + widest, bottom - IntroBook.LEAF_TOP);
            System.out.printf("PAGE NUMBER at x %d: %.2f:1 on a held leaf, %.2f:1 on a torn one%n", left, held, missing);
            assertTrue(held >= MINIMUM, "held, at " + left + ": " + held);
            assertTrue(missing >= MINIMUM, "torn, at " + left + ": " + missing);
        }
    }

    /** #1288: on the binding under the torn last leaf, its page number and the key's name beside the exit sign, on every pixel either can stand on. */
    @Test void theNumberAndTheKeysNameAreReadableOnTheBindingUnderTheLastLeaf() throws IOException {
        BufferedImage board = image(IntroBook.TORN_LAST_ART);
        int widestNumber = 38, widestKey = 20, x = IntroBook.SPINE_X, y = IntroBook.LEAF_TOP;
        Color ink = IntroBook.tornInk(TaleSpreads.bookLeafCount() - 1);
        double number = worst(ink, board, (int) IntroBook.NUMBER_RIGHT - widestNumber - x, (int) IntroBook.NUMBER_TOP - y,
            (int) IntroBook.NUMBER_RIGHT - x, (int) IntroBook.NUMBER_TOP + FontSizes.CAP_HEIGHT - y);
        double key = worst(ink, board, (int) BookNav.KEY_RIGHT - widestKey - x, (int) BookNav.KEY_TOP - y,
            (int) BookNav.KEY_RIGHT - x, (int) BookNav.KEY_TOP + FontSizes.CAP_HEIGHT - y);
        System.out.printf("BINDING UNDER THE LAST LEAF: %.2f:1 the number, %.2f:1 the key's name%n", number, key);
        assertTrue(number >= MINIMUM, "the number is " + number);
        assertTrue(key >= MINIMUM, "the key's name is " + key);
    }

    @Test void theGiltTitleIsReadableOnTheLeather() throws IOException {
        BufferedImage cover = image(BookCover.ART);
        int left = (int) ((LoadingScene.SCREEN_WIDTH - BookCover.TITLE_WIDTH) / 2f) - BookCover.X;
        int top = (int) BookCover.TITLE_TOP - BookCover.Y;
        double worst = worst(BookCover.GILT, cover, left, top, left + (int) BookCover.TITLE_WIDTH, top + FontSizes.LARGE_LINE);
        assertTrue(worst >= MINIMUM, "gilt is " + worst);
    }

    /** #904: the library card's name and years on its paper, and the title on the pocket (screen places on the right leaf). */
    @Test void theLibraryCardAndItsPocketAreReadable() throws IOException {
        BufferedImage inside = image(Endpaper.ART);
        int left = IntroBook.SPINE_X, top = IntroBook.LEAF_TOP;
        double name = worst(BookPage.INK, inside, (int) Endpaper.NAME_X - left, (int) Endpaper.NAME_TOP - top,
            (int) (Endpaper.NAME_X + Endpaper.NAME_WIDTH) - left, (int) Endpaper.FIRST_YEAR_TOP - top);
        assertTrue(name >= MINIMUM, "the library's name is " + name);
        for (float year : new float[]{Endpaper.FIRST_YEAR_TOP, Endpaper.SECOND_YEAR_TOP}) {
            double ratio = worst(BookPage.CHILD_INK, inside, (int) Endpaper.YEAR_X - left, (int) year - top,
                (int) (Endpaper.YEAR_X + Endpaper.NAME_WIDTH) - left, (int) year - top + FontSizes.CAP_HEIGHT);
            assertTrue(ratio >= MINIMUM, "a year is " + ratio);
        }
        double title = worst(BookPage.INK, inside, (int) Endpaper.POCKET_X - left, (int) Endpaper.POCKET_TITLE_TOP - top,
            (int) (Endpaper.POCKET_X + Endpaper.POCKET_WIDTH) - left, (int) Endpaper.POCKET_TITLE_TOP - top + FontSizes.TEXT_LINE);
        assertTrue(title >= MINIMUM, "the pocket's title is " + title);
    }

    @Test void theKeyListAndPlayAreReadableOnTheBlack() {
        for (Color text : new Color[]{Overlay.HINT_GREY, Color.WHITE})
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
