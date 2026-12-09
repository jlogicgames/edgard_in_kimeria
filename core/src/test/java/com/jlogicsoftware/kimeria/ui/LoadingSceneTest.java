package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The web loading screen's whole frame: the sky quad, the stars, then the shield and the pixel bar, centred as one block at a
 * whole-number unit. The bar is checked as it ends up on screen: its rectangles are painted back to front into a grid of bar cells.
 */
class LoadingSceneTest {
    private static final int WIDTH = 1280, HEIGHT = 720;
    /** The screens the unit is pinned on: desktop, a portrait phone, full HD, an old 4:3 window and a landscape phone. */
    private static final int[][] SCREENS = {{WIDTH, HEIGHT}, {390, 844}, {1920, 1080}, {800, 600}, {844, 390}};
    private static final int[] UNITS = {5, 5, 8, 4, 2};
    /** The bar's rectangles come after the stars': 14 for the outline, the frame and the track, 6 more once something is filled. */
    private static final int FIRST_BAR_RECT = LoadingScene.STAR_COUNT, EMPTY_BAR_RECTS = 14, FILL_RECTS = 6;
    private static final int OPAQUE = 255, BYTE = 8, MASK = 0xff;

    private static NoopBatch frame(int width, int height, float progress, boolean withShield) {
        LoadingScene scene = new LoadingScene(null, withShield ? new LoadingShield(new TextureRegion()) : null);
        scene.resize(width, height);
        NoopBatch batch = new NoopBatch();
        batch.record(2);
        batch.recordRects(LoadingScene.STAR_COUNT + EMPTY_BAR_RECTS + FILL_RECTS);
        scene.draw(batch, width, height, progress, 0f);
        return batch;
    }

    private static float bits(int rgb) {
        return Color.toFloatBits(rgb >>> 2 * BYTE & MASK, rgb >>> BYTE & MASK, rgb & MASK, OPAQUE);
    }

    /** The bar as drawn: each cell's packed colour, painting its rectangles in order; every rectangle lies on whole cells inside the bar. */
    private static float[][] barCells(NoopBatch batch, int unit) {
        float left = batch.rectX(FIRST_BAR_RECT), top = batch.rectY(FIRST_BAR_RECT);
        float[][] cells = new float[LoadingScene.BAR_HEIGHT][LoadingScene.BAR_WIDTH];
        for (int i = FIRST_BAR_RECT; i < batch.rectCount(); i++) {
            float x = (batch.rectX(i) - left) / unit, y = (batch.rectY(i) - top) / unit;
            float w = batch.rectWidth(i) / unit, h = batch.rectHeight(i) / unit;
            assertTrue(x == (int) x && y == (int) y && w == (int) w && h == (int) h, "rectangle " + i + " lies on whole cells");
            assertTrue(x >= 0 && y >= 0 && x + w <= LoadingScene.BAR_WIDTH && y + h <= LoadingScene.BAR_HEIGHT, "rectangle " + i + " inside the bar");
            for (int row = (int) y; row < y + h; row++) for (int column = (int) x; column < x + w; column++) cells[row][column] = batch.rectColour(i);
        }
        return cells;
    }

    @Test void theFrameIsOneSkyQuadTheStarsTheShieldAndTheBar() {
        NoopBatch batch = frame(WIDTH, HEIGHT, 0.5f, true);
        assertEquals(1, batch.vertexDrawCount(), "the sky is one gradient quad");
        assertEquals(1, batch.drawnCount(), "one region: the shield");
        assertEquals(LoadingScene.STAR_COUNT + EMPTY_BAR_RECTS + FILL_RECTS, batch.rectCount(), "the stars, then the bar and its fill");
    }

    @Test void withoutTheShieldTheSkyAndTheBarStillShow() {
        NoopBatch batch = frame(WIDTH, HEIGHT, 0.5f, false);
        assertEquals(1, batch.vertexDrawCount());
        assertEquals(0, batch.drawnCount());
        assertEquals(LoadingScene.STAR_COUNT + EMPTY_BAR_RECTS + FILL_RECTS, batch.rectCount());
    }

    @Test void theBlockIsTheCroppedShieldAFiveUnitGapAndAnElevenUnitBar() {
        assertEquals(58, LoadingScene.BLOCK_WIDTH);
        assertEquals(92 + 5 + 11, LoadingScene.BLOCK_HEIGHT, "the shield picture has no blank rows, so the gap is the visible gap");
        assertEquals(50, LoadingScene.TRACK_WIDTH);
        assertEquals(3, LoadingScene.TRACK_HEIGHT);
    }

    @Test void theUnitIsTheLargestWholeNumberWithinTheShares() {
        for (int k = 0; k < SCREENS.length; k++) {
            int[] screen = SCREENS[k];
            int unit = LoadingScene.unit(screen[0], screen[1]);
            assertEquals(UNITS[k], unit, screen[0] + "x" + screen[1]);
            assertTrue(unit * LoadingScene.BLOCK_HEIGHT <= screen[1] * LoadingScene.MAX_HEIGHT_SHARE + 1e-3f, "within the height share");
            assertTrue(unit * LoadingScene.BLOCK_WIDTH <= screen[0] * LoadingScene.MAX_WIDTH_SHARE + 1e-3f, "within the width share");
            int bigger = unit + 1;
            assertFalse(bigger * LoadingScene.BLOCK_HEIGHT <= screen[1] * LoadingScene.MAX_HEIGHT_SHARE
                && bigger * LoadingScene.BLOCK_WIDTH <= screen[0] * LoadingScene.MAX_WIDTH_SHARE, "the next unit up would not fit");
        }
        assertEquals(1, LoadingScene.unit(10, 10), "a tiny screen still draws one pixel to a unit");
    }

    @Test void theBlockIsCentredAtWholeScreenPixelsClearOfTheScreenEdges() {
        for (int[] screen : SCREENS) {
            NoopBatch batch = frame(screen[0], screen[1], 0f, true);
            int unit = LoadingScene.unit(screen[0], screen[1]);
            assertEquals((screen[0] - LoadingScene.BLOCK_WIDTH * unit) / 2, batch.drawnX(0), "centred across");
            assertEquals((screen[1] - LoadingScene.BLOCK_HEIGHT * unit) / 2, batch.drawnY(0), "centred down");
            assertEquals(LoadingShield.WIDTH * unit, batch.drawnWidth(0));
            assertEquals(LoadingShield.HEIGHT * unit, batch.drawnHeight(0));
            assertEquals(Math.floor(batch.drawnX(0)), batch.drawnX(0), "whole screen pixels");
            assertEquals(Math.floor(batch.drawnY(0)), batch.drawnY(0), "whole screen pixels");
            assertTrue(batch.drawnX(0) > 0f && batch.drawnX(0) + batch.drawnWidth(0) < screen[0], "clear of the side edges");
            assertTrue(batch.drawnY(0) > 0f, "clear of the top edge");
            int bar = FIRST_BAR_RECT;
            assertTrue(batch.rectY(bar) + batch.rectHeight(bar) < screen[1], "clear of the bottom edge");
        }
    }

    @Test void theBarsOutlineLinesUpWithTheShieldsBorderOutline() {
        for (int[] screen : SCREENS) {
            NoopBatch batch = frame(screen[0], screen[1], 0f, true);
            int unit = LoadingScene.unit(screen[0], screen[1]), bar = FIRST_BAR_RECT;
            assertEquals(bits(LoadingScene.INK), batch.rectColour(bar), "the bar starts with its ink outline");
            assertEquals(batch.drawnX(0) + LoadingShield.OUTLINE_LEFT * unit, batch.rectX(bar), "left outlines line up");
            assertEquals(batch.drawnX(0) + (LoadingShield.OUTLINE_RIGHT + 1) * unit, batch.rectX(bar) + batch.rectWidth(bar), "right outlines line up");
            assertEquals(batch.drawnY(0) + (LoadingShield.HEIGHT + LoadingScene.GAP) * unit, batch.rectY(bar), "below the shield's tip by the gap (larger y)");
            assertEquals(LoadingScene.BAR_HEIGHT * unit, batch.rectHeight(bar));
            float[][] cells = barCells(batch, unit);
            int right = LoadingScene.BAR_WIDTH - 1;
            for (int row = 0; row < LoadingScene.BAR_HEIGHT; row++) {
                assertEquals(bits(LoadingScene.INK), cells[row][0], "the left outline, row " + row);
                assertEquals(bits(LoadingScene.INK), cells[row][right], "the right outline, row " + row);
            }
            assertNotEquals(bits(LoadingScene.INK), cells[LoadingScene.BAR_HEIGHT / 2][1], "gold just inside the left outline, as on the shield");
            assertNotEquals(bits(LoadingScene.INK), cells[LoadingScene.BAR_HEIGHT / 2][right - 1], "gold just inside the right outline");
        }
    }

    @Test void theEmptyBarIsABevelledGoldFrameAroundADarkBlueTrack() {
        NoopBatch batch = frame(WIDTH, HEIGHT, 0f, true);
        assertEquals(LoadingScene.STAR_COUNT + EMPTY_BAR_RECTS, batch.rectCount(), "no fill at progress 0");
        float[][] cells = barCells(batch, LoadingScene.unit(WIDTH, HEIGHT));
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
        for (int[] screen : SCREENS) {
            int unit = LoadingScene.unit(screen[0], screen[1]);
            float[] progresses = {0f, 0.5f, 1f, -1f, 2f, 0.999f, 0.02f};
            int[] filled = {0, 25, 50, 0, 50, 49, 1};
            for (int k = 0; k < progresses.length; k++) {
                assertEquals(filled[k], LoadingScene.filledCells(progresses[k]));
                NoopBatch batch = frame(screen[0], screen[1], progresses[k], true);
                assertEquals(LoadingScene.STAR_COUNT + EMPTY_BAR_RECTS + (filled[k] == 0 ? 0 : FILL_RECTS), batch.rectCount());
                float[][] cells = barCells(batch, unit);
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

    @Test void theBarIsInsideTheShieldWidthAtFullProgress() {
        NoopBatch batch = frame(WIDTH, HEIGHT, 1f, true);
        for (int i = FIRST_BAR_RECT; i < batch.rectCount(); i++) {
            assertTrue(batch.rectX(i) >= batch.drawnX(0));
            assertTrue(batch.rectX(i) + batch.rectWidth(i) <= batch.drawnX(0) + batch.drawnWidth(0));
        }
    }

    @Test void theSkyAndTheStarsDoNotDependOnTheProgress() {
        NoopBatch empty = frame(WIDTH, HEIGHT, 0f, true), full = frame(WIDTH, HEIGHT, 1f, true);
        for (int i = 0; i < LoadingScene.STAR_COUNT; i++) {
            assertEquals(empty.rectX(i), full.rectX(i));
            assertEquals(empty.rectY(i), full.rectY(i));
            assertEquals(empty.rectWidth(i), full.rectWidth(i));
        }
        assertEquals(1, empty.vertexDrawCount());
        assertEquals(1, full.vertexDrawCount());
    }
}
