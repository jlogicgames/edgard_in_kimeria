package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFontCache;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Msg;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.MetricsFont;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The web loading screen's whole frame (#921, D217): the closed book on black, its title when it has arrived, and the pixel bar
 * under the book. The bar is checked as it ends up on screen: its rectangles are painted back to front into a grid of bar cells.
 */
class LoadingSceneTest {
    /** The bar's rectangles: 14 for the outline, the frame and the track, 6 more once something is filled. */
    private static final int EMPTY_BAR_RECTS = 14, FILL_RECTS = 6;
    private static final int OPAQUE = 255, BYTE = 8, MASK = 0xff, RGB = 0xffffff;
    /** A row of the cover through the straight sides of the arms, where their gold border is the widest part of them. */
    private static final int ARMS_SIDE_ROW = 132;
    private static final int UNIT = LoadingScene.UNIT;
    private static final int MAX_BYTES = 32 * 1024;

    static { com.badlogic.gdx.utils.GdxNativesLoader.load(); } // the scene's camera needs the natives, run alone or not

    private static NoopBatch frame(float progress, boolean withCover) {
        LoadingScene scene = new LoadingScene(null, withCover ? new BookCover(new TextureRegion()) : null);
        NoopBatch batch = new NoopBatch();
        batch.record(2);
        batch.recordRects(EMPTY_BAR_RECTS + FILL_RECTS);
        scene.draw(batch, progress);
        return batch;
    }

    private static float bits(int rgb) {
        return Color.toFloatBits(rgb >>> 2 * BYTE & MASK, rgb >>> BYTE & MASK, rgb & MASK, OPAQUE);
    }

    /** The bar as drawn: each cell's packed colour, painting its rectangles in order; every rectangle lies on whole cells inside the bar. */
    private static float[][] barCells(NoopBatch batch, int unit) {
        float left = batch.rectX(0), top = batch.rectY(0);
        float[][] cells = new float[LoadingScene.BAR_HEIGHT][LoadingScene.BAR_WIDTH];
        for (int i = 0; i < batch.rectCount(); i++) {
            float x = (batch.rectX(i) - left) / unit, y = (batch.rectY(i) - top) / unit;
            float w = batch.rectWidth(i) / unit, h = batch.rectHeight(i) / unit;
            assertTrue(x == (int) x && y == (int) y && w == (int) w && h == (int) h, "rectangle " + i + " lies on whole cells");
            assertTrue(x >= 0 && y >= 0 && x + w <= LoadingScene.BAR_WIDTH && y + h <= LoadingScene.BAR_HEIGHT, "rectangle " + i + " inside the bar");
            for (int row = (int) y; row < y + h; row++) for (int column = (int) x; column < x + w; column++) cells[row][column] = batch.rectColour(i);
        }
        return cells;
    }

    private static BufferedImage cover() throws IOException {
        try (InputStream in = LoadingSceneTest.class.getResourceAsStream("/" + BookCover.ART)) {
            assertNotNull(in, "the cover is shipped: " + BookCover.ART);
            byte[] bytes = in.readAllBytes();
            assertTrue(bytes.length <= MAX_BYTES, "the loader's art stays small: " + bytes.length + " bytes");
            return ImageIO.read(new java.io.ByteArrayInputStream(bytes));
        }
    }

    @Test void theFrameIsTheCoverAndTheBar() {
        NoopBatch batch = frame(0.5f, true);
        assertEquals(0, batch.vertexDrawCount(), "the screen is black: no sky, no stars");
        assertEquals(1, batch.drawnCount(), "one region: the cover");
        assertEquals(EMPTY_BAR_RECTS + FILL_RECTS, batch.rectCount(), "the bar and its fill");
    }

    @Test void withoutTheCoverTheBarStillShows() {
        NoopBatch batch = frame(0.5f, false);
        assertEquals(0, batch.drawnCount());
        assertEquals(EMPTY_BAR_RECTS + FILL_RECTS, batch.rectCount());
    }

    @Test void theCoverIsDrawnWhereTheStartScreenDrawsIt() {
        NoopBatch loading = frame(0f, true), start = new NoopBatch();
        start.record(1);
        new BookCover(new TextureRegion()).draw(start);
        assertEquals(start.drawnX(0), loading.drawnX(0));
        assertEquals(start.drawnY(0), loading.drawnY(0));
        assertEquals(start.drawnWidth(0), loading.drawnWidth(0));
        assertEquals(start.drawnHeight(0), loading.drawnHeight(0));
    }

    @Test void thePictureIsOpaqueAndOfTheDeclaredSize() throws IOException {
        BufferedImage image = cover();
        assertEquals(BookCover.WIDTH, image.getWidth());
        assertEquals(BookCover.HEIGHT, image.getHeight());
        for (int y = 0; y < image.getHeight(); y++)
            for (int x = 0; x < image.getWidth(); x++) assertEquals(OPAQUE, image.getRGB(x, y) >>> 24, x + "," + y);
    }

    @Test void theBarStandsUnderTheBookOnTheLineOfPlay() {
        NoopBatch batch = frame(0f, true);
        assertEquals((LoadingScene.SCREEN_WIDTH - LoadingScene.BAR_WIDTH * UNIT) / 2f, batch.rectX(0), "centred across");
        assertTrue(batch.rectY(0) > BookCover.Y + BookCover.HEIGHT, "below the book (larger y)");
        assertTrue(batch.rectY(0) + batch.rectHeight(0) < LoadingScene.SCREEN_HEIGHT, "clear of the bottom edge");
        float middle = BookCover.PLAY_TOP + FontSizes.CAP_HEIGHT * FontSizes.TITLE / (float) FontSizes.TEXT / 2f;
        assertTrue(batch.rectY(0) < middle && batch.rectY(0) + batch.rectHeight(0) > middle, "where Play will stand");
    }

    @Test void theBarsOutlineLinesUpWithTheArmsOnTheCover() throws IOException {
        BufferedImage image = cover();
        NoopBatch batch = frame(0f, true);
        int left = Math.round(batch.rectX(0)) - BookCover.X;
        int right = left + Math.round(batch.rectWidth(0)) - 1;
        assertEquals(LoadingScene.INK, image.getRGB(left, ARMS_SIDE_ROW) & RGB, "the arms' left outline");
        assertEquals(LoadingScene.INK, image.getRGB(right, ARMS_SIDE_ROW) & RGB, "the arms' right outline");
        assertNotEquals(LoadingScene.INK, image.getRGB(left + UNIT, ARMS_SIDE_ROW) & RGB, "gold just inside it");
        assertNotEquals(LoadingScene.INK, image.getRGB(right - UNIT, ARMS_SIDE_ROW) & RGB, "gold just inside it");
        float[][] cells = barCells(batch, UNIT);
        int last = LoadingScene.BAR_WIDTH - 1;
        for (int row = 0; row < LoadingScene.BAR_HEIGHT; row++) {
            assertEquals(bits(LoadingScene.INK), cells[row][0], "the left outline, row " + row);
            assertEquals(bits(LoadingScene.INK), cells[row][last], "the right outline, row " + row);
        }
    }

    /** The title is laid out in the gilt of the cover, centred where {@code Overlay} draws it on the start screen, in five languages. */
    @Test void theTitleFitsOneLineOfTheCoverInEveryLanguage() {
        HeadlessLevelHarness harness = new HeadlessLevelHarness();
        harness.setUp();
        try {
            MetricsFont font = new MetricsFont(FontSizes.TITLE);
            for (Language language : Language.values()) {
                BitmapFontCache block = LoadingScene.titleBlock(font, Msg.TITLE.t(language));
                assertEquals(1, block.getLayouts().first().runs.size, language.code());
                assertTrue(block.getLayouts().first().width <= BookCover.TITLE_WIDTH, language.code());
            }
        } finally {
            harness.restoreGlobals();
        }
    }

    @Test void theEmptyBarIsABevelledGoldFrameAroundADarkBlueTrack() {
        NoopBatch batch = frame(0f, true);
        assertEquals(EMPTY_BAR_RECTS, batch.rectCount(), "no fill at progress 0");
        float[][] cells = barCells(batch, UNIT);
        int last = LoadingScene.BAR_WIDTH - 1, bottom = LoadingScene.BAR_HEIGHT - 1, middle = LoadingScene.BAR_WIDTH / 2;
        String[] rows = {"ink", "light", "lit", "seam", "groove", "track", "rim", "seam", "shade", "deep", "ink"};
        int[] colours = {LoadingScene.INK, LoadingScene.GOLD_LIGHT, LoadingScene.GOLD_LIT, LoadingScene.INK, LoadingScene.TRACK_GROOVE,
            LoadingScene.TRACK, LoadingScene.TRACK_RIM, LoadingScene.INK, LoadingScene.GOLD_SHADE, LoadingScene.GOLD_DEEP, LoadingScene.INK};
        for (int row = 0; row <= bottom; row++) assertEquals(bits(colours[row]), cells[row][middle], "the middle column, row " + row + ": " + rows[row]);
        for (int row = 2; row <= 8; row++) {
            assertEquals(bits(LoadingScene.GOLD_SHADE), cells[row][1], "the frame's left side is shade, row " + row);
            assertEquals(bits(LoadingScene.GOLD_LIT), cells[row][last - 1], "the frame's right side is lit (moon at the upper right), row " + row);
        }
        for (int row = 3; row <= 7; row++) {
            assertEquals(bits(LoadingScene.GOLD_SHADE), cells[row][2], "the frame's inner left, shade");
            assertEquals(bits(LoadingScene.GOLD), cells[row][last - 2], "the frame's inner right, mid gold");
            assertEquals(bits(LoadingScene.INK), cells[row][3], "the ink seam between the frame and the track, left");
            assertEquals(bits(LoadingScene.INK), cells[row][last - 3], "the ink seam, right");
        }
        for (int row = 4; row <= 6; row++) assertEquals(bits(LoadingScene.TRACK_GROOVE), cells[row][4], "the groove down the track's left");
        assertEquals(bits(LoadingScene.TRACK_RIM), cells[5][last - 4], "the rim down the track's right");
        assertEquals(bits(LoadingScene.TRACK_RIM), cells[6][last - 4], "the rim along the track's bottom");
    }

    @Test void theFillGrowsInWholeCellsOfThreeGoldBandsWithALitRightEdge() {
        float[] progresses = {0f, 0.5f, 1f, -1f, 2f, 0.999f, 0.02f};
        int[] filled = {0, 25, 50, 0, 50, 49, 1};
        for (int k = 0; k < progresses.length; k++) {
            assertEquals(filled[k], LoadingScene.filledCells(progresses[k]));
            NoopBatch batch = frame(progresses[k], true);
            assertEquals(EMPTY_BAR_RECTS + (filled[k] == 0 ? 0 : FILL_RECTS), batch.rectCount());
            float[][] cells = barCells(batch, UNIT);
            int inset = LoadingScene.INSET;
            for (int column = inset; column < inset + LoadingScene.TRACK_WIDTH; column++) {
                int cell = column - inset;
                boolean in = cell < filled[k], edge = cell == filled[k] - 1;
                int[] expected = edge ? new int[]{LoadingScene.GOLD_LIGHT, LoadingScene.GOLD_LIT, LoadingScene.GOLD}
                    : new int[]{LoadingScene.GOLD_LIT, LoadingScene.GOLD, LoadingScene.GOLD_SHADE};
                for (int band = 0; band < LoadingScene.TRACK_HEIGHT; band++) {
                    float colour = cells[inset + band][column];
                    if (in) assertEquals(bits(expected[band]), colour, "fill cell " + cell + ", band " + band);
                    else assertNotEquals(bits(LoadingScene.GOLD), colour, "no gold past the fill, cell " + cell);
                }
            }
        }
    }
}
