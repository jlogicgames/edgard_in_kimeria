package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.math.Matrix4;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.MetricsFont;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import com.jlogicsoftware.kimeria.world.Level;
import com.jlogicsoftware.kimeria.world.LevelFinds;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The level-end count (D274, #980): its opacity over the salute, the rows a level shows, that it is drawn only in the salute, and its place on the
 * picture clear of the HUD, the hint band and the room label. The numbers on the real maps are in {@code LevelFindsTest}; the allocation in
 * {@code AllocationBudgetTest}. World Y grows downward; the block's coordinates are from the top of the picture, as the HUD's are.
 */
class LevelEndFindsTest {
    private static final float W = 640, H = 360, STEP = HeadlessLevelHarness.STEP, SALUTE = Player.SALUTE_SECONDS;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final NoopBatch batch = new NoopBatch();

    @BeforeEach void setUp() { harness.setUp(); harness.font = new MetricsFont(FontSizes.FINDS); batch.record(16); }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    private LevelEndFinds finds() { return new LevelEndFinds(harness.assets(), new Matrix4(), W, H); }

    private static final String WINDOW = "images/ui/dialogue-window.png";

    /** Draws and returns the number of icons drawn (the page and the coin); the frame's nine parts are counted by {@link #frameParts()}. */
    private int drawn(LevelEndFinds block, float elapsed, LevelFinds counts) {
        batch.record(16);
        block.render(batch, elapsed, counts);
        return batch.drawnCount() - frameParts();
    }

    private boolean isFrame(int i) { return batch.drawnRegion(i) instanceof HeadlessLevelHarness.CellRegion c && WINDOW.equals(c.path); }

    private int frameParts() { int n = 0; for (int i = 0; i < batch.drawnCount(); i++) if (isFrame(i)) n++; return n; }

    /** The index in the draw log of the n-th icon: the frame's parts are drawn first, behind everything. */
    private int icon(int n) { int seen = 0; for (int i = 0; i < batch.drawnCount(); i++) if (!isFrame(i) && seen++ == n) return i; throw new AssertionError("no icon " + n); }

    @Test void theOpacityIsZeroAtTheStartFullInTheMiddleAndZeroAtTheEnd() {
        assertEquals(0f, LevelEndFinds.alpha(0f, SALUTE), 0f, "the salute's first frame");
        assertEquals(0f, LevelEndFinds.alpha(LevelEndFinds.FADE_DELAY, SALUTE), 0f, "it begins to fade in after the delay");
        assertEquals(0.5f, LevelEndFinds.alpha(LevelEndFinds.FADE_DELAY + LevelEndFinds.FADE_IN / 2, SALUTE), 1e-5f);
        assertEquals(1f, LevelEndFinds.alpha(LevelEndFinds.FADE_DELAY + LevelEndFinds.FADE_IN, SALUTE), 0f);
        assertEquals(1f, LevelEndFinds.alpha(SALUTE / 2, SALUTE), 0f, "the middle");
        assertEquals(1f, LevelEndFinds.alpha(SALUTE - LevelEndFinds.FADE_OUT, SALUTE), 0f, "it holds until the last 0.4 s");
        assertEquals(0.5f, LevelEndFinds.alpha(SALUTE - LevelEndFinds.FADE_OUT / 2, SALUTE), 1e-5f);
        assertEquals(0f, LevelEndFinds.alpha(SALUTE, SALUTE), 0f, "gone with the salute");
        assertEquals(0f, LevelEndFinds.alpha(-1f, SALUTE), 0f, "not saluting");
        assertEquals(0f, LevelEndFinds.alpha(SALUTE + 1f, SALUTE), 0f, "past the salute");
    }

    @Test void theOpacityRisesThenFallsAndNeverLeavesZeroToOne() {
        float previous = 0;
        boolean falling = false;
        for (float t = 0; t <= SALUTE; t += STEP) {
            float a = LevelEndFinds.alpha(t, SALUTE);
            assertTrue(a >= 0f && a <= 1f, "opacity in range at " + t);
            if (a < previous - 1e-6f) falling = true;
            if (falling) assertTrue(a <= previous + 1e-6f, "once falling it never rises again, at " + t);
            else assertTrue(a >= previous - 1e-6f, "rising at " + t);
            previous = a;
        }
        assertTrue(falling, "it does fade out");
    }

    @Test void theBlockIsDrawnOnlyInsideTheSaluteAndOnlyOnceItIsVisible() {
        LevelEndFinds block = finds();
        LevelFinds counts = new LevelFinds(1, 3, 0, 1);
        assertEquals(0, drawn(block, -1f, counts), "not saluting: nothing");
        assertEquals(0, drawn(block, 0f, counts), "the first frame of the salute: still invisible");
        assertEquals(0, drawn(block, LevelEndFinds.FADE_DELAY, counts));
        assertEquals(2, drawn(block, 1.5f, counts), "the page and the coin");
        assertEquals(0, drawn(block, SALUTE, counts), "the salute is over");
        assertEquals(0, drawn(block, 1.5f, null), "no count taken: nothing");
    }

    @Test void theIconsAreTheWorldSpritesOfThePageAndTheCoinAtTwiceTheirSize() {
        LevelEndFinds block = finds();
        drawn(block, 1.5f, new LevelFinds(1, 3, 0, 1));
        int p = icon(0), c = icon(1);
        var page = (HeadlessLevelHarness.CellRegion) batch.drawnRegion(p);
        var coin = (HeadlessLevelHarness.CellRegion) batch.drawnRegion(c);
        assertEquals(ItemType.PAGE.sheet, page.path);
        assertEquals(ItemType.COIN.sheet, coin.path);
        assertEquals(0f, page.sheetX, 0f, "frame 0 of the strip");
        assertEquals(0f, coin.sheetX, 0f);
        for (int i : new int[]{p, c}) {
            assertEquals(2 * LevelEndFinds.FRAME, batch.drawnWidth(i), 0f, "16 px frames drawn at 2x: whole pixels");
            assertEquals(2 * LevelEndFinds.FRAME, batch.drawnHeight(i), 0f);
        }
        assertEquals(LevelEndFinds.TOP, batch.drawnY(p), 0f, "pages above coins");
        assertEquals(LevelEndFinds.TOP + LevelEndFinds.ICON_SIZE + LevelEndFinds.ROW_GAP, batch.drawnY(c), 0f);
        assertEquals(batch.drawnX(p), batch.drawnX(c), 0f, "one column of icons");
        assertEquals("1/3", block.rowText(LevelEndFinds.PAGES));
        assertEquals("0/1", block.rowText(LevelEndFinds.COINS));
    }

    @Test void aKindTheLevelDoesNotHoldIsNotShown() {
        LevelEndFinds block = finds();
        assertEquals(1, drawn(block, 1.5f, new LevelFinds(0, 0, 1, 1)), "coins alone");
        assertEquals(LevelEndFinds.TOP, batch.drawnY(icon(0)), 0f, "the one row takes the first place");
        assertEquals(1, block.rows());
        assertEquals("", block.rowText(LevelEndFinds.PAGES));
        assertEquals(1, drawn(block, 1.5f, new LevelFinds(2, 4, 0, 0)), "pages alone");
        assertEquals("", block.rowText(LevelEndFinds.COINS));
        assertEquals(0, drawn(block, 1.5f, new LevelFinds(0, 0, 0, 0)), "neither (the tutorial): nothing at all");
    }

    @Test void theBlockIsCentredAndClearOfTheHudTheHintBandAndTheRoomLabel() {
        LevelEndFinds block = finds();
        for (LevelFinds counts : new LevelFinds[]{new LevelFinds(3, 3, 1, 1), new LevelFinds(0, 4, 0, 2), new LevelFinds(10, 99, 10, 99), new LevelFinds(0, 0, 4, 5), new LevelFinds(2, 4, 0, 0)}) {
            drawn(block, 1.5f, counts);
            float width = block.blockWidth(), left = block.blockLeft();
            assertEquals(W / 2, left + width / 2, 1f, "centred on the picture: " + counts);
            assertTrue(left >= 0 && left + width <= W, "inside the picture");
            assertTrue(block.blockTop() >= Hud.TOP_ROW_BOTTOM, "below the top row of icons (coins, ingredients, fireballs)");
            assertTrue(block.blockTop() >= HintLayout.TOP_MARGIN, "below the 52 px the hints own");
            assertTrue(block.blockBottom() <= Hud.ROOM_LABEL_TOP, "above the room label");
            assertTrue(block.blockBottom() <= H - HintLayout.BOTTOM_MARGIN, "above the hints' bottom margin");
        }
        drawn(block, 1.5f, new LevelFinds(3, 3, 1, 1));
        assertEquals(LevelEndFinds.TOP + 2 * LevelEndFinds.ICON_SIZE + LevelEndFinds.ROW_GAP, block.blockBottom(), 0f);
        assertEquals(LevelEndFinds.BLOCK_BOTTOM, block.blockBottom(), 0f);
    }

    @Test void theFrameIsTheBlockPlusTheWindowsInsetOnEverySideAndClearOfTheHudTheHintBandAndTheRoomLabel() {
        LevelEndFinds block = finds();
        assertEquals(12f, LevelEndFinds.FRAME_PADDING, 0f, "the portrait window's nine-patch inset");
        for (LevelFinds counts : new LevelFinds[]{new LevelFinds(3, 3, 1, 1), new LevelFinds(0, 4, 0, 2), new LevelFinds(10, 99, 10, 99), new LevelFinds(0, 0, 4, 5), new LevelFinds(2, 4, 0, 0)}) {
            drawn(block, 1.5f, counts);
            float pad = LevelEndFinds.FRAME_PADDING;
            assertEquals(block.blockLeft() - pad, block.frameLeft(), 0f, "padding on the left: " + counts);
            assertEquals(block.blockWidth() + 2 * pad, block.frameWidth(), 0f, "and the right");
            assertEquals(block.blockTop() - pad, block.frameTop(), 0f, "the top");
            assertEquals(block.blockBottom() + pad, block.frameTop() + block.frameHeight(), 0f, "the bottom");
            assertEquals(W / 2, block.frameLeft() + block.frameWidth() / 2, 1f, "centred on the picture");
            assertTrue(block.frameLeft() >= 0 && block.frameLeft() + block.frameWidth() <= W, "inside the picture");
            assertTrue(block.frameTop() >= Hud.TOP_ROW_BOTTOM, "the frame is below the top row of icons");
            assertTrue(block.frameTop() >= HintLayout.TOP_MARGIN, "below the 52 px the hints own");
            assertTrue(block.frameTop() + block.frameHeight() <= Hud.ROOM_LABEL_TOP, "above the room label");
            assertTrue(block.frameTop() + block.frameHeight() <= H - HintLayout.BOTTOM_MARGIN, "above the hints' bottom margin");
        }
        drawn(block, 1.5f, new LevelFinds(3, 3, 1, 1));
        assertEquals(88f, block.frameTop(), 0f, "two rows: the frame spans 88 to 180");
        assertEquals(180f, block.frameTop() + block.frameHeight(), 0f);
    }

    @Test void theFrameIsTheLitPortraitWindowDrawnBehindTheIconsAndFadesWithTheBlock() {
        LevelEndFinds block = finds();
        LevelFinds counts = new LevelFinds(1, 3, 1, 1);
        for (float elapsed : new float[]{0.45f, 1.5f, 2.8f}) {
            drawn(block, elapsed, counts);
            float alpha = LevelEndFinds.alpha(elapsed, SALUTE);
            assertEquals(9, frameParts(), "the nine-patch's nine parts at " + elapsed);
            for (int i = 0; i < batch.drawnCount(); i++) {
                assertEquals(alpha, batch.drawnAlpha(i), 1e-5f, "the frame and the icons share the block's opacity, draw " + i);
                if (isFrame(i)) {
                    var part = (HeadlessLevelHarness.CellRegion) batch.drawnRegion(i);
                    assertTrue(part.sheetX < 32f, "the lit frame (x 0), not the dim one at x 32");
                    assertTrue(i < icon(0), "the frame is behind the icons");
                    assertTrue(batch.drawnX(i) >= block.frameLeft() - 1e-3f && batch.drawnX(i) + batch.drawnWidth(i) <= block.frameLeft() + block.frameWidth() + 1e-3f);
                    assertTrue(batch.drawnY(i) >= block.frameTop() - 1e-3f && batch.drawnY(i) + batch.drawnHeight(i) <= block.frameTop() + block.frameHeight() + 1e-3f);
                }
            }
        }
        assertEquals(0, drawn(block, 0.1f, counts) + frameParts(), "invisible: no frame either");
        assertEquals(0, drawn(block, 1.5f, new LevelFinds(0, 0, 0, 0)) + frameParts(), "nothing found to count: no frame");
        assertEquals(0, drawn(block, -1f, counts) + frameParts(), "outside the salute: no frame");
    }

    /** The alpha of the first vertex of the text the font's cache holds: the last text drawn, which is the coin row's digits. */
    private float drawnTextAlpha() {
        float[] vertices = harness.font.getCache().getVertices(0);
        return ((com.badlogic.gdx.utils.NumberUtils.floatToIntColor(vertices[2]) >>> 24) & 0xFF) / 255f;
    }

    @Test void theDigitsFadeWithTheBlock() {
        LevelEndFinds block = finds();
        LevelFinds counts = new LevelFinds(1, 3, 1, 1);
        for (float elapsed : new float[]{0.45f, 1.5f, 2.8f}) {
            drawn(block, elapsed, counts);
            assertEquals(LevelEndFinds.alpha(elapsed, SALUTE), drawnTextAlpha(), 2f / 255f, "the shadow and the digits take the block's opacity at " + elapsed);
        }
    }

    @Test void theBatchColourIsLeftAsItWasFound() {
        LevelEndFinds block = finds();
        float before = batch.getPackedColor();
        drawn(block, 0.45f, new LevelFinds(1, 3, 1, 1));
        assertEquals(before, batch.getPackedColor(), 0f);
        assertEquals(new Matrix4().val[Matrix4.M00], batch.getProjectionMatrix().val[Matrix4.M00], 0f, "and the projection is put back");
    }

    // -- the hero's salute --

    private Level levelWithHero(String map, int rooms) { return harness.roomOf(map, rooms); }

    @Test void theHeroReportsTheSaluteAndTheCountsTakenWhenItBegan() {
        Level level = levelWithHero("forest-1", 0);
        Player hero = level.player;
        assertEquals(-1f, hero.saluteElapsed(), 0f, "not saluting");
        int fanfares = harness.fanfares;
        hero.debugTriggerCheckpoint();
        assertEquals(fanfares + 1, harness.fanfares);
        assertEquals(0f, hero.saluteElapsed(), 1e-5f, "the first frame of the salute");
        assertEquals(new LevelFinds(0, 3, 0, 1), hero.saluteFinds());
        float last = 0;
        for (int f = 0; f < 60 * 3 - 2; f++) {
            level.update(STEP);
            assertTrue(hero.saluteElapsed() >= last, "the salute's clock only runs forward");
            last = hero.saluteElapsed();
        }
        assertEquals(SALUTE, last + 2 * STEP, 0.05f, "the clock reads the 3 s the salute lasts");
        for (int f = 0; f < 10; f++) level.update(STEP);
        assertEquals(-1f, hero.saluteElapsed(), 0f, "over: the level has changed, no salute");
    }

    @Test void aHeroInTheSaluteCannotBeKilledAndTheLevelEndStillComes() {
        Level level = levelWithHero("forest-1", 0);
        Player hero = level.player;
        hero.debugTriggerCheckpoint();
        int fanfares = harness.fanfares;
        for (int f = 0; f < 30; f++) {
            level.update(STEP);
            hero.collidedWithActor(true); // what every killer calls
        }
        assertTrue(hero.saluteElapsed() > 0f, "still saluting, not dying");
        assertEquals(fanfares, harness.fanfares, "no second fanfare");
        for (int f = 0; f < 60 * 3; f++) { level.update(STEP); hero.collidedWithActor(true); }
        assertEquals(-1f, hero.saluteElapsed(), 0f, "over: the level has changed");
    }

    @Test void aPickupOfTheWalkToTheCheckpointCountsInTheSalute() {
        Level level = levelWithHero("forest-1", 0);
        for (;;) {
            if (level.objects.stream().filter(Collectable.class::isInstance).map(Collectable.class::cast).filter(c -> c.type() == ItemType.COIN).peek(Collectable::collideWithPlayer).count() > 0) break;
            level.enterNextRoom(new Player(harness.assets(), harness.game(), 0, 0));
        }
        level.player.debugTriggerCheckpoint(); // keepPickups first: the coin in hand is secured by the checkpoint
        assertEquals(1, level.player.saluteFinds().coinsFound());
    }

    @Test void theBossLevelHasNoSaluteAndSoNoCount() {
        Level level = harness.room("forest-3", "forest-boss");
        assertTrue(level.hasBossEncounter());
        level.player.debugTriggerCheckpoint();
        assertEquals(-1f, level.player.saluteElapsed(), 0f);
        assertNull(level.player.saluteFinds());
    }

    @Test void theHudDrawsTheBlockOnlyWhileTheHeroSalutes() {
        Hud hud = new Hud(harness.assets(), harness.game(), W, H);
        Level level = levelWithHero("forest-1", 0);
        Player hero = level.player;
        batch.record(16);
        hud.renderLevelEnd(batch, hero);
        assertEquals(0, batch.drawnCount(), "in play: nothing");
        hero.debugTriggerCheckpoint();
        for (int f = 0; f < 60; f++) level.update(STEP); // a second in: full
        batch.record(16);
        hud.renderLevelEnd(batch, hero);
        assertEquals(2, batch.drawnCount() - frameParts(), "forest-1 holds both kinds: two icons");
        assertEquals(9, frameParts(), "on the portrait window's frame");
        for (int f = 0; f < 60 * 3; f++) level.update(STEP);
        batch.record(16);
        hud.renderLevelEnd(batch, hero);
        assertEquals(0, batch.drawnCount(), "after the salute: nothing");
    }

    @Test void theTutorialSaluteShowsNothing() {
        Hud hud = new Hud(harness.assets(), harness.game(), W, H);
        Level level = levelWithHero("forest-0", 0);
        level.player.debugTriggerCheckpoint();
        for (int f = 0; f < 60; f++) level.update(STEP);
        assertTrue(level.player.saluteElapsed() > 0.9f);
        batch.record(16);
        hud.renderLevelEnd(batch, level.player);
        assertEquals(0, batch.drawnCount(), "forest-0 holds no page and no coin: no icon and no frame");
    }
}
