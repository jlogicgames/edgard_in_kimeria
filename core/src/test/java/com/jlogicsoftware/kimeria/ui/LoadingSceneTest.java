package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The web loading screen's whole frame (#824): the sky quad, the stars, then the arms centred over them. */
class LoadingSceneTest {
    private static final int WIDTH = 1280, HEIGHT = 720;
    private static final float START_X = 0f;

    private static NoopBatch frame(int width, int height, float progress) {
        TextureRegion[] regions = new TextureRegion[LoadingArms.PIECE_COUNT + 1];
        for (int i = 0; i < regions.length; i++) regions[i] = new TextureRegion();
        LoadingScene scene = new LoadingScene(null, new LoadingArms(regions));
        scene.resize(width, height);
        NoopBatch batch = new NoopBatch();
        batch.record(LoadingScene.STAR_COUNT + LoadingArms.PIECE_COUNT + 1);
        scene.draw(batch, width, height, progress, START_X);
        return batch;
    }

    @Test void theFrameIsOneSkyQuadTheStarsAndTheArms() {
        NoopBatch batch = frame(WIDTH, HEIGHT, 1f);
        assertEquals(1, batch.vertexDrawCount(), "the sky is one gradient quad");
        // Region draws only: the stars go through the texture overload, so what the log holds is the arms (the dim one, then the lit pieces).
        assertEquals(LoadingArms.PIECE_COUNT + 1, batch.drawnCount());
    }

    @Test void theArmsAreCentredAtTheLargestScaleWithinTheShares() {
        for (int[] screen : new int[][] {{WIDTH, HEIGHT}, {390, 844}}) {
            NoopBatch batch = frame(screen[0], screen[1], 0f);
            float scale = LoadingScene.armsScale(screen[0], screen[1]);
            assertEquals(Math.min(screen[1] * LoadingScene.MAX_HEIGHT_SHARE / LoadingArms.HEIGHT, screen[0] * LoadingScene.MAX_WIDTH_SHARE / LoadingArms.WIDTH), scale);
            assertEquals(Math.round((screen[0] - LoadingArms.WIDTH * scale) / 2f), batch.drawnX(0), "centred across");
            assertEquals(LoadingArms.WIDTH * scale, batch.drawnWidth(0), 1e-3f);
            assertTrue(batch.drawnX(0) >= 0f && batch.drawnX(0) + batch.drawnWidth(0) <= screen[0], "inside the screen across");
            assertTrue(batch.drawnY(0) >= 0f && batch.drawnY(0) + batch.drawnHeight(0) <= screen[1], "inside the screen down");
        }
    }
}
