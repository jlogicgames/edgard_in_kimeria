package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The web loading screen's art (#824): the runtime atlas {@code images/ui/loading-arms.png} that {@code tools/loading_arms.py}
 * writes, its piece table in {@link LoadingArms}, and how progress lights the sun. The picture itself is judged by eye
 * (see docs/ART_DIRECTION.md, "Kingdom arms"); this pins what a wrong re-export or a stale table would break.
 */
class LoadingArmsTest {
    /** The loader's art is requested first, so it stays small: the 2x file (D201) is 46,878 bytes, 50 KB is the line (it was 20 KB and 32 KB at 1x). */
    private static final int MAX_BYTES = 50 * 1024;
    private static final int PALETTE_MAX = 256;
    private static final int OPAQUE = 255, RED_OVER_BLUE_MIN = 40, DARK_DISC_MAX = 70, LIT_DISC_MIN = 120;
    /** The sun's centre in the arms picture, in texels (tools/loading_arms.py, SUN_CX and SUN_CY, logical 128 and 203, times {@link LoadingArms#TEXELS}). */
    private static final int SUN_X = 128 * LoadingArms.TEXELS, SUN_Y = 203 * LoadingArms.TEXELS;
    /** A field texel over the top ray, in the arms picture (logical 128, 150). */
    private static final int FIELD_X = 128 * LoadingArms.TEXELS, FIELD_Y = 150 * LoadingArms.TEXELS;
    /** The arms picture in texels. */
    private static final int PICTURE_W = LoadingArms.WIDTH * LoadingArms.TEXELS, PICTURE_H = LoadingArms.HEIGHT * LoadingArms.TEXELS;
    /** The clear margin a piece needs round it, in texels, so linear filtering reads nothing but transparent texels past its box (at least the 2 of the 1x atlas). */
    private static final int GUTTER_MIN = 2, MARGIN_LIMIT = 8;
    private static final float ALMOST = 1e-4f;

    private static byte[] file() throws IOException {
        try (InputStream in = LoadingArmsTest.class.getResourceAsStream("/" + LoadingArms.ART)) {
            assertNotNull(in, "the loading art is shipped");
            return in.readAllBytes();
        }
    }

    private static BufferedImage atlas() throws IOException {
        return ImageIO.read(new ByteArrayInputStream(file()));
    }

    private static int alpha(BufferedImage image, int x, int y) { return image.getRGB(x, y) >>> 24; }

    /**
     * The widest margin (at most {@link #MARGIN_LIMIT}) round the box so that every texel within it, outside the box, is transparent and lies inside
     * the atlas: what the linear filter can read past a piece, measured from the atlas itself (no arms, no neighbour).
     */
    private static int clearMargin(BufferedImage image, int x, int y, int w, int h) {
        int margin = 0;
        while (margin < MARGIN_LIMIT) {
            int m = margin + 1;
            if (x - m < 0 || y - m < 0 || x + w + m > image.getWidth() || y + h + m > image.getHeight()) break;
            boolean clear = true;
            for (int j = y - m; j < y + h + m && clear; j++) for (int i = x - m; i < x + w + m; i++) {
                boolean inside = i >= x && i < x + w && j >= y && j < y + h;
                if (!inside && alpha(image, i, j) != 0) { clear = false; break; }
            }
            if (!clear) break;
            margin = m;
        }
        return margin;
    }

    private static int luminance(BufferedImage image, int x, int y) {
        int rgb = image.getRGB(x, y);
        return (((rgb >> 16) & OPAQUE) * 3 + ((rgb >> 8) & OPAQUE) * 6 + (rgb & OPAQUE)) / 10;
    }

    @Test void theAtlasIsASmallIndexedPictureOfTheDeclaredSize() throws IOException {
        assertTrue(file().length <= MAX_BYTES, "the loader's art stays small: " + file().length + " bytes");
        BufferedImage image = atlas();
        assertEquals(LoadingArms.ATLAS_WIDTH, image.getWidth());
        assertEquals(LoadingArms.ATLAS_HEIGHT, image.getHeight());
        assertEquals(2, LoadingArms.TEXELS, "the atlas is 2x (author, 2026-12-05)");
        assertTrue(LoadingArms.ATLAS_HEIGHT >= PICTURE_H && LoadingArms.ATLAS_WIDTH > PICTURE_W, "the dim arms fit on the left of the atlas");
        IndexColorModel palette = assertInstanceOf(IndexColorModel.class, image.getColorModel(), "an indexed PNG");
        assertTrue(palette.getMapSize() <= PALETTE_MAX);
        assertTrue(palette.hasAlpha());
        boolean soft = false;
        for (int i = 0; i < palette.getMapSize(); i++) soft |= palette.getAlpha(i) > 0 && palette.getAlpha(i) < OPAQUE;
        assertTrue(soft, "soft edges and the glow keep their own alpha: the picture is drawn, not a pixel sprite");
    }

    @Test void theDimArmsSitOnTheLeftAndAreTransparentAroundTheShield() throws IOException {
        BufferedImage image = atlas();
        assertEquals(0, alpha(image, 0, 0), "corner");
        assertEquals(0, alpha(image, PICTURE_W - 1, PICTURE_H - 1), "corner");
        assertEquals(0, alpha(image, 0, PICTURE_H / 2), "left of the shield");
        assertEquals(OPAQUE, alpha(image, FIELD_X, FIELD_Y), "the field");
        assertEquals(OPAQUE, alpha(image, SUN_X, SUN_Y), "the put-out disc");
        assertTrue(luminance(image, SUN_X, SUN_Y) < DARK_DISC_MAX, "the sun is out in the dim arms");
        int blue = image.getRGB(FIELD_X, FIELD_Y) & OPAQUE, red = (image.getRGB(FIELD_X, FIELD_Y) >> 16) & OPAQUE;
        assertTrue(blue > red, "the field is night blue where the top ray will light");
    }

    @Test void everyPieceIsTightAndKeepsATransparentGutterClearOfTheArmsAndOfItsNeighbours() throws IOException {
        BufferedImage image = atlas();
        assertEquals(LoadingArms.PIECE_COUNT, LoadingArms.PIECES.length);
        for (int p = 0; p < LoadingArms.PIECE_COUNT; p++) {
            int[] r = LoadingArms.PIECES[p];
            int x = r[LoadingArms.SRC_X], y = r[LoadingArms.SRC_Y], w = r[LoadingArms.SRC_W], h = r[LoadingArms.SRC_H];
            assertTrue(x > PICTURE_W && x + w <= LoadingArms.ATLAS_WIDTH && y > 0 && y + h <= LoadingArms.ATLAS_HEIGHT, "piece " + p + " is on the right");
            int dx = r[LoadingArms.DST_X], dy = r[LoadingArms.DST_Y];
            assertTrue(dx >= 0 && dy >= 0 && dx + w <= PICTURE_W && dy + h <= PICTURE_H, "piece " + p + " lands inside the picture");
            boolean top = false, bottom = false, left = false, right = false;
            for (int i = 0; i < w; i++) { top |= alpha(image, x + i, y) > 0; bottom |= alpha(image, x + i, y + h - 1) > 0; }
            for (int j = 0; j < h; j++) { left |= alpha(image, x, y + j) > 0; right |= alpha(image, x + w - 1, y + j) > 0; }
            assertTrue(top && bottom && left && right, "piece " + p + " is cut tight: every side of its box holds a visible pixel");
            // The piece is drawn over exactly its box, so the linear filter reads the texels just outside it: they must all be clear.
            int margin = clearMargin(image, x, y, w, h);
            assertTrue(margin >= GUTTER_MIN, "piece " + p + ": measured from the atlas, the clear gutter is " + margin + " texels, at least " + GUTTER_MIN);
            assertTrue(margin >= LoadingArms.GUTTER, "piece " + p + ": the clear gutter (" + margin + ") reaches the declared GUTTER (" + LoadingArms.GUTTER + ")");
        }
    }

    @Test void theDiscPieceIsTheLitSunOverTheDarkOne() throws IOException {
        BufferedImage image = atlas();
        int[] disc = LoadingArms.PIECES[LoadingArms.DISC];
        int x = disc[LoadingArms.SRC_X] + SUN_X - disc[LoadingArms.DST_X], y = disc[LoadingArms.SRC_Y] + SUN_Y - disc[LoadingArms.DST_Y];
        assertEquals(OPAQUE, alpha(image, x, y));
        assertTrue(luminance(image, x, y) > LIT_DISC_MIN, "the lit disc is gold");
        assertTrue(luminance(image, SUN_X, SUN_Y) < luminance(image, x, y));
    }

    @Test void eachRayPieceCarriesItsRayOverNightBlueAndSitsInTheRightQuarter() throws IOException {
        BufferedImage image = atlas();
        for (int ray = 0; ray < LoadingArms.RAY_COUNT; ray++) {
            int[] r = LoadingArms.PIECES[LoadingArms.FIRST_RAY + ray];
            double centreX = r[LoadingArms.DST_X] + r[LoadingArms.SRC_W] / 2.0 - SUN_X, centreY = r[LoadingArms.DST_Y] + r[LoadingArms.SRC_H] / 2.0 - SUN_Y;
            double clockwise = Math.toDegrees(Math.atan2(centreX, -centreY));
            if (clockwise < 0) clockwise += 360;
            assertEquals(ray * 45.0, clockwise, 1.0, "ray " + ray + " lies at " + ray * 45 + " degrees clockwise from the top");
            int gold = 0;
            for (int j = 0; j < r[LoadingArms.SRC_H]; j++) for (int i = 0; i < r[LoadingArms.SRC_W]; i++) {
                int rgb = image.getRGB(r[LoadingArms.SRC_X] + i, r[LoadingArms.SRC_Y] + j);
                if ((rgb >>> 24) == OPAQUE && ((rgb >> 16) & OPAQUE) > (rgb & OPAQUE) + RED_OVER_BLUE_MIN) gold++;
            }
            assertTrue(gold > 0, "ray " + ray + " has lit gold in it");
        }
    }

    @Test void progressLightsTheDiscThenTheRaysClockwiseThenTheGlow() {
        assertEquals(0f, LoadingArms.discLight(0f));
        for (int ray = 0; ray < LoadingArms.RAY_COUNT; ray++) assertEquals(0f, LoadingArms.rayLight(ray, 0f));
        assertEquals(0f, LoadingArms.glowLight(0f));
        assertEquals(1f, LoadingArms.discLight(1f));
        for (int ray = 0; ray < LoadingArms.RAY_COUNT; ray++) assertEquals(1f, LoadingArms.rayLight(ray, 1f), ALMOST);
        assertEquals(1f, LoadingArms.glowLight(1f));
        assertEquals(1f, LoadingArms.discLight(LoadingArms.DISC_SHARE), ALMOST, "the disc is lit before any ray starts");
        assertEquals(0f, LoadingArms.rayLight(0, LoadingArms.DISC_SHARE), ALMOST);
        float share = (LoadingArms.GLOW_FROM - LoadingArms.DISC_SHARE) / LoadingArms.RAY_COUNT;
        for (int ray = 0; ray < LoadingArms.RAY_COUNT; ray++) {
            float done = LoadingArms.DISC_SHARE + share * (ray + 1);
            assertEquals(1f, LoadingArms.rayLight(ray, done), ALMOST, "ray " + ray + " is lit when its share is over");
            if (ray + 1 < LoadingArms.RAY_COUNT) assertEquals(0f, LoadingArms.rayLight(ray + 1, done), ALMOST, "and the next has not begun");
        }
        assertEquals(0f, LoadingArms.glowLight(LoadingArms.GLOW_FROM), ALMOST);
        assertEquals(1f, LoadingArms.rayLight(LoadingArms.RAY_COUNT - 1, LoadingArms.GLOW_FROM), ALMOST, "the glow comes after the last ray");
        float last = -1f;
        for (int i = 0; i <= 200; i++) {
            float p = i / 200f, total = LoadingArms.discLight(p) + LoadingArms.glowLight(p);
            for (int ray = 0; ray < LoadingArms.RAY_COUNT; ray++) total += LoadingArms.rayLight(ray, p);
            assertTrue(total >= last, "light never goes back as progress rises");
            last = total;
        }
    }

    @Test void theEmberStaysFaintAndRunsRoundTheSun() {
        float peak = 0f;
        for (int part = 0; part <= LoadingArms.RAY_COUNT; part++) for (int i = 0; i < 280; i++) {
            float e = LoadingArms.ember(part, i * 0.01f);
            assertTrue(e >= -ALMOST && e <= LoadingArms.EMBER_ALPHA + ALMOST);
            peak = Math.max(peak, e);
        }
        assertEquals(LoadingArms.EMBER_ALPHA, peak, 1e-3f, "each part reaches the ember's strength");
        assertNotEquals(LoadingArms.ember(0, 0f), LoadingArms.ember(1, 0f), "the parts do not pulse together");
    }

    private static LoadingArms stubArms(TextureRegion[] regions) {
        for (int i = 0; i < regions.length; i++) regions[i] = new TextureRegion();
        return new LoadingArms(regions);
    }

    @Test void aFullyLitFrameDrawsTheArmsThenTheGlowTheRaysAndTheDiscInsideThePicture() {
        TextureRegion[] regions = new TextureRegion[LoadingArms.PIECE_COUNT + 1];
        LoadingArms arms = stubArms(regions);
        NoopBatch batch = new NoopBatch();
        Color tint = new Color(0.2f, 0.4f, 0.6f, 0.8f);
        batch.setColor(tint);
        float before = batch.getPackedColor();
        batch.record(LoadingArms.PIECE_COUNT + 1);
        arms.draw(batch, 100f, 50f, 2f, 1f, 0f);
        assertEquals(before, batch.getPackedColor(), "the tint survives");
        assertEquals(LoadingArms.PIECE_COUNT + 1, batch.drawnCount(), "the arms, the glow, eight rays and the disc");
        assertSame(regions[0], batch.drawnRegion(0));
        assertSame(regions[1 + LoadingArms.GLOW], batch.drawnRegion(1));
        assertSame(regions[1 + LoadingArms.DISC], batch.drawnRegion(batch.drawnCount() - 1), "the disc is drawn last");
        assertEquals(100f, batch.drawnX(0));
        assertEquals(LoadingArms.WIDTH * 2f, batch.drawnWidth(0));
        for (int i = 1; i < batch.drawnCount(); i++) {
            assertTrue(batch.drawnX(i) >= 100f && batch.drawnX(i) + batch.drawnWidth(i) <= 100f + LoadingArms.WIDTH * 2f, "piece " + i + " within the picture");
            assertTrue(batch.drawnY(i) >= 50f && batch.drawnY(i) + batch.drawnHeight(i) <= 50f + LoadingArms.HEIGHT * 2f, "piece " + i + " below the top and above the bottom");
        }
    }

    @Test void thePiecesLandWhereTheTexelTableSaysAtTheSameOnScreenSizeAsBeforeTheAtlasWasDoubled() {
        TextureRegion[] regions = new TextureRegion[LoadingArms.PIECE_COUNT + 1];
        LoadingArms arms = stubArms(regions);
        NoopBatch batch = new NoopBatch();
        batch.record(LoadingArms.PIECE_COUNT + 1);
        float scale = 3f, left = 10f, top = 20f;
        arms.draw(batch, left, top, scale, 1f, 0f);
        // The whole picture is WIDTH x HEIGHT art pixels at `scale`, whatever the atlas resolution.
        assertEquals(LoadingArms.WIDTH * scale, batch.drawnWidth(0));
        assertEquals(LoadingArms.HEIGHT * scale, batch.drawnHeight(0));
        for (int p = 0; p < LoadingArms.PIECE_COUNT; p++) {
            int[] r = LoadingArms.PIECES[p];
            // Drawn after the arms: the glow, the eight rays, the disc last.
            int i = p == LoadingArms.GLOW ? 1 : p == LoadingArms.DISC ? LoadingArms.PIECE_COUNT : p;
            assertSame(regions[1 + p], batch.drawnRegion(i));
            assertEquals(left + r[LoadingArms.DST_X] * scale / LoadingArms.TEXELS, batch.drawnX(i), 1e-3f, "piece " + p + " x");
            assertEquals(top + r[LoadingArms.DST_Y] * scale / LoadingArms.TEXELS, batch.drawnY(i), 1e-3f, "piece " + p + " y");
            assertEquals(r[LoadingArms.SRC_W] * scale / LoadingArms.TEXELS, batch.drawnWidth(i), 1e-3f, "piece " + p + " width");
            assertEquals(r[LoadingArms.SRC_H] * scale / LoadingArms.TEXELS, batch.drawnHeight(i), 1e-3f, "piece " + p + " height");
        }
    }

    @Test void anUnlitFrameDrawsOnlyTheDimArmsAndTheFaintEmber() {
        TextureRegion[] regions = new TextureRegion[LoadingArms.PIECE_COUNT + 1];
        LoadingArms arms = stubArms(regions);
        NoopBatch batch = new NoopBatch();
        batch.record(LoadingArms.PIECE_COUNT + 1);
        arms.draw(batch, 0f, 0f, 1f, 0f, 0f);
        assertSame(regions[0], batch.drawnRegion(0));
        for (int i = 1; i < batch.drawnCount(); i++) assertNotSame(regions[1 + LoadingArms.GLOW], batch.drawnRegion(i), "no glow before the end");
        assertTrue(batch.drawnCount() < LoadingArms.PIECE_COUNT + 1, "at least one part is dark at this instant of the ember");
    }

    @Test void theHoldDoesNotStartBeforeTheSunIsFullyLit() {
        float held = LoadingArms.HOLD_NOT_STARTED;
        for (float progress : new float[] {0f, 0.5f, 0.999f}) {
            held = LoadingArms.advanceHold(held, progress, 1f);
            assertEquals(LoadingArms.HOLD_NOT_STARTED, held);
            assertFalse(LoadingArms.holdOver(held));
        }
        assertEquals(0f, LoadingArms.advanceHold(held, 1f, 1f), "the frame that reaches 1 starts the clock at 0");
    }

    @Test void theHoldLastsExactlyHoldSecondsOfFrameTime() {
        float dt = 1f / 64f, held = LoadingArms.HOLD_NOT_STARTED, elapsed = 0f;
        held = LoadingArms.advanceHold(held, 1f, dt);
        while (!LoadingArms.holdOver(held)) {
            held = LoadingArms.advanceHold(held, 1f, dt);
            elapsed += dt;
        }
        assertEquals(LoadingArms.HOLD_SECONDS, elapsed, 1e-4f);
        assertEquals(0.5f, LoadingArms.HOLD_SECONDS);
    }

    @Test void aLongFrameDoesNotSkipTheHoldAndACachedReloadShowsLightPlusHold() {
        float held = LoadingArms.advanceHold(LoadingArms.HOLD_NOT_STARTED, 1f, 5f);
        assertFalse(LoadingArms.holdOver(held), "a 5 s frame at the moment of full light starts the hold, it does not pass it");
        assertTrue(LoadingArms.holdOver(LoadingArms.advanceHold(held, 1f, 5f)));
        // Cached reload: the queue is done at once, the light climbs at FILL_SPEED (1.6 per second) then the hold: about 0.625 s + 0.5 s.
        float dt = 1f / 60f, shown = 0f, time = 0f;
        held = LoadingArms.HOLD_NOT_STARTED;
        while (!LoadingArms.holdOver(held)) {
            time += dt;
            shown = Math.min(1f, shown + 1.6f * dt);
            held = LoadingArms.advanceHold(held, shown, dt);
        }
        assertTrue(time >= 0.625f + LoadingArms.HOLD_SECONDS, "total " + time);
        assertTrue(time < 0.625f + LoadingArms.HOLD_SECONDS + 3 * dt, "total " + time);
    }

    @Test void theHoldRestartsIfTheLightFalls() {
        assertEquals(LoadingArms.HOLD_NOT_STARTED, LoadingArms.advanceHold(0.3f, 0.9f, 0.1f));
    }
}
