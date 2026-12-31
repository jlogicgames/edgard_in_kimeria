package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.jlogicsoftware.kimeria.RangedStock;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.MetricsFont;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import com.jlogicsoftware.kimeria.world.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The fireball icons at the top right (D27), and the fourth one the healer's fireballs add from the purchase until the boss falls (D304): drawn
 * only while the capacity is four, right-aligned like the three, and clear of the boss label, the pause button and the FPS counter. The HUD is laid out
 * in logical units (640 x 360) at every picture scale, so what holds here holds from 0.6 to 1.0.
 */
class HudStockTest {
    private static final float W = 640, H = 360, ICON = 32, MARGIN = 10;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final NoopBatch batch = new NoopBatch();

    @BeforeEach void setUp() { harness.setUp(); harness.font = new MetricsFont(FontSizes.LABEL); }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    /** The x of every 32 px icon on the top row, in drawing order: the coin first, then any ingredient, then the fireballs. */
    private float[] iconsOfTheTopRow(Hud hud, Level level, String fps) {
        batch.record(64);
        hud.render(batch, null, false, level.player, fps);
        float[] xs = new float[batch.drawnCount()];
        int icons = 0;
        for (int i = 0; i < batch.drawnCount(); i++)
            if (batch.drawnY(i) == MARGIN && batch.drawnWidth(i) == ICON && batch.drawnHeight(i) == ICON) xs[icons++] = batch.drawnX(i);
        return java.util.Arrays.copyOf(xs, icons);
    }

    @Test void threeIconsInNormalPlayAndFourOnlyWhileTheCapacityIsFour() {
        Hud hud = new Hud(harness.assets(), harness.game(), W, H);
        Level level = harness.roomOf("forest-1", 0);
        float[] three = iconsOfTheTopRow(hud, level, "");
        assertEquals(1 + RangedStock.CAPACITY, three.length, "the coin and three fireballs");
        level.rangedStock.buyBonus();
        float[] four = iconsOfTheTopRow(hud, level, "");
        assertEquals(1 + RangedStock.BONUS_CAPACITY, four.length, "the coin and four fireballs");
        assertEquals(W - MARGIN - ICON, four[four.length - 1], 0f, "the last icon keeps the right margin");
        assertEquals(W - MARGIN - ICON, three[three.length - 1], 0f, "as the three did: right-aligned");
        for (int slot = 1; slot < four.length; slot++) assertEquals(Hud.stockLeft(W - MARGIN, 4) + (slot - 1) * (ICON + 4), four[slot], 0f, "slot " + slot);
        level.rangedStock.endBonus();
        assertEquals(1 + RangedStock.CAPACITY, iconsOfTheTopRow(hud, level, "").length, "three again once the boss has fallen");
    }

    @Test void theIconsOfTheStockTrackWhatTheStockHolds() {
        Hud hud = new Hud(harness.assets(), harness.game(), W, H);
        Level level = harness.roomOf("forest-1", 0);
        level.rangedStock.buyBonus();
        assertEquals(4, level.player.ammunition());
        assertEquals(4, level.player.ammunitionCapacity());
        assertEquals(4, bright(hud, level)[0], "four lit");
        level.rangedStock.spend();
        int[] counts = bright(hud, level);
        assertEquals(3, counts[0], "three of four lit after one shot");
        assertEquals(1, counts[1], "and the spent one dimmed, not removed");
        level.rangedStock.spend();
        level.rangedStock.spend();
        level.rangedStock.spend();
        counts = bright(hud, level);
        assertEquals(0, counts[0]);
        assertEquals(4, counts[1], "an empty stock still shows its four places");
    }

    /** A new game (D339): one lit and two dark, in three places. */
    @Test void aNewGameShowsOneLitFireballAndTwoDarkOnes() {
        Hud hud = new Hud(harness.assets(), harness.game(), W, H);
        Level level = harness.roomOf("forest-1", 0);
        level.rangedStock.reset();
        assertArrayEquals(new int[]{1, 2}, bright(hud, level));
        assertTrue(level.rangedStock.refill());
        assertArrayEquals(new int[]{2, 1}, bright(hud, level), "a refill lights the next");
    }

    /** Draws the HUD and counts the fireball icons drawn at full brightness and those dimmed (the HUD dims by the RGB of the tint, not by alpha). */
    private int[] bright(Hud hud, Level level) {
        batch.record(64);
        hud.render(batch, null, false, level.player, "");
        int[] counts = new int[2];
        for (int i = 0; i < batch.drawnCount(); i++) if (batch.drawnY(i) == MARGIN && batch.drawnWidth(i) == ICON && batch.drawnX(i) >= Hud.stockLeft(W - MARGIN, 4)) counts[batch.drawnRed(i) >= 1f ? 0 : 1]++;
        return counts;
    }

    /** The widest counter the HUD reserves: three digits and the word. */
    private float fpsWidth() {
        BitmapFont font = new MetricsFont(FontSizes.LABEL);
        return new GlyphLayout(font, "999 FPS").width;
    }

    @Test void theFourIconsStayClearOfTheBossLabelThePauseButtonAndTheLeftHud() {
        for (boolean counter : new boolean[]{false, true}) {
            float right = Hud.stockRight(W, counter ? fpsWidth() : 0);
            float left = Hud.stockLeft(right, RangedStock.BONUS_CAPACITY);
            String what = counter ? "with the FPS counter" : "without it";
            float bossFrameRight = (W - BossHud.FRAME_WIDTH) / 2f + BossHud.FRAME_WIDTH;
            assertTrue(left >= bossFrameRight, what + ": the four icons start at " + left + ", right of the boss label's frame, which ends at " + bossFrameRight);
            assertTrue(left > TouchControls.PAUSE_X + TouchControls.PAUSE_HIT_RADIUS, what + ": right of the pause button's whole hit circle");
            assertTrue(left > 200, what + ": right of the coins and the ingredients (they end near 200)");
            assertTrue(right <= W - Hud.FPS_RIGHT_MARGIN, what + ": inside the picture");
        }
    }
}
