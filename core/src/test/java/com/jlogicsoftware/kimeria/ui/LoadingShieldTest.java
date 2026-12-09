package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The web loading screen's shield: the picture {@code images/ui/loading-shield.png} is a small file of the declared size, and
 * {@link LoadingShield#draw} covers it downward from the top-left corner at the scale it is given. The picture itself is judged by eye.
 */
class LoadingShieldTest {
    /** The loader's art is requested first, so it stays small: a 58x92 indexed picture is a few KB; 16 KB is the line. */
    private static final int OPAQUE = 255, INK = 0x0b0814, RGB = 0xffffff;
    /** A row through the shield's straight sides, where the gold border is the widest part of the picture. */
    private static final int SIDE_ROW = 45;
    private static final int MAX_BYTES = 16 * 1024;

    private static byte[] file() throws IOException {
        try (InputStream in = LoadingShieldTest.class.getResourceAsStream("/" + LoadingShield.ART)) {
            assertNotNull(in, "the loading art is shipped: " + LoadingShield.ART);
            return in.readAllBytes();
        }
    }

    @Test void theConstantsAreTheDeclaredPicture() {
        assertEquals("images/ui/loading-shield.png", LoadingShield.ART);
        assertEquals(58, LoadingShield.WIDTH);
        assertEquals(92, LoadingShield.HEIGHT);
        assertEquals(0, LoadingShield.OUTLINE_LEFT);
        assertEquals(57, LoadingShield.OUTLINE_RIGHT);
    }

    @Test void thePictureIsASmallFileOfTheDeclaredSize() throws IOException {
        byte[] bytes = file();
        assertTrue(bytes.length <= MAX_BYTES, "the loader's art stays small: " + bytes.length + " bytes");
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
        assertEquals(LoadingShield.WIDTH, image.getWidth());
        assertEquals(LoadingShield.HEIGHT, image.getHeight());
    }

    @Test void theAlphaIsBinary() throws IOException {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(file()));
        boolean any = false;
        for (int y = 0; y < image.getHeight(); y++) for (int x = 0; x < image.getWidth(); x++) {
            int alpha = image.getRGB(x, y) >>> 24;
            assertTrue(alpha == 0 || alpha == 255, "pixel " + x + "," + y + " has alpha " + alpha);
            any |= alpha == 255;
        }
        assertTrue(any, "the picture is not empty");
    }

    @Test void theOutlineColumnsAreTheBordersOuterInkWithGoldInside() throws IOException {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(file()));
        int left = LoadingShield.OUTLINE_LEFT, right = LoadingShield.OUTLINE_RIGHT;
        assertEquals(INK, image.getRGB(left, SIDE_ROW) & RGB, "the left outline is ink");
        assertEquals(INK, image.getRGB(right, SIDE_ROW) & RGB, "the right outline is ink");
        assertEquals(OPAQUE, image.getRGB(left + 1, SIDE_ROW) >>> 24);
        assertNotEquals(INK, image.getRGB(left + 1, SIDE_ROW) & RGB, "gold just inside the left outline");
        assertNotEquals(INK, image.getRGB(right - 1, SIDE_ROW) & RGB, "gold just inside the right outline");
        boolean top = false, bottom = false;
        for (int x = 0; x < image.getWidth(); x++) {
            top |= image.getRGB(x, 0) >>> 24 == OPAQUE;
            bottom |= image.getRGB(x, image.getHeight() - 1) >>> 24 == OPAQUE;
        }
        assertTrue(top && bottom, "cropped to the outline: the top and bottom rows are drawn on");
    }

    @Test void drawCoversThePictureDownwardFromTheTopLeftAtTheScale() {
        TextureRegion region = new TextureRegion();
        LoadingShield shield = new LoadingShield(region);
        NoopBatch batch = new NoopBatch();
        batch.record(1);
        shield.draw(batch, 100f, 50f, 4f);
        assertEquals(1, batch.drawnCount());
        assertSame(region, batch.drawnRegion(0));
        assertEquals(100f, batch.drawnX(0));
        assertEquals(50f, batch.drawnY(0), "the top edge: the picture hangs below it (Y down)");
        assertEquals(58 * 4f, batch.drawnWidth(0));
        assertEquals(92 * 4f, batch.drawnHeight(0));
    }

    @Test void drawLeavesTheBatchColourAlone() {
        NoopBatch batch = new NoopBatch();
        batch.setColor(0.25f, 0.5f, 0.75f, 1f);
        float before = batch.getPackedColor();
        new LoadingShield(new TextureRegion()).draw(batch, 0f, 0f, 2f);
        assertEquals(before, batch.getPackedColor());
    }
}
