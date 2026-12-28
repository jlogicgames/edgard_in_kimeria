package com.jlogicsoftware.kimeria.entity;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.entity.objects.GroundShadow;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/** The one shadow of everything that lands on the hero (D323). World Y grows downward. */
class GroundShadowTest {
    private static final float CENTRE = 100, FLOOR = 304, TINT = .5f;

    @Test void itGrowsByItsFramesAtOneWidthWithItsTopEdgeOnTheFloorLine() {
        TextureRegion[] frames = {new TextureRegion(), new TextureRegion(), new TextureRegion()};
        float[] progress = {0, .33f, .34f, .66f, .67f, 1};
        int[] expected = {0, 0, 1, 1, 2, 2};
        for (int i = 0; i < progress.length; i++) {
            NoopBatch batch = new NoopBatch();
            batch.record(1);
            batch.setColor(TINT, TINT, TINT, 1);
            GroundShadow.draw(batch, frames, progress[i], CENTRE, FLOOR, 0, 2 * CENTRE);
            assertEquals(1, batch.drawnCount());
            assertSame(frames[expected[i]], batch.drawnRegion(0), "frame at progress " + progress[i]);
            assertEquals(FLOOR, batch.drawnY(0), 0, "it lies on the floor, not in the air over it");
            assertEquals(CENTRE, batch.drawnX(0) + batch.drawnWidth(0) / 2, 0);
            assertEquals(GroundShadow.WIDTH, batch.drawnWidth(0), 0, "never scaled");
            assertEquals(GroundShadow.HEIGHT, batch.drawnHeight(0), 0);
            assertEquals(GroundShadow.ALPHA, batch.drawnAlpha(0), .01f);
            assertEquals(1, batch.getColor().a, .01f, "the batch gets its own colour back");
            assertEquals(TINT, batch.getColor().r, .01f);
        }
    }
}
