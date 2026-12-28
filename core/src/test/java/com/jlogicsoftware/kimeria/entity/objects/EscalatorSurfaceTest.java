package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import com.jlogicsoftware.kimeria.world.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

/** The lift's drawn plank lies on the line a rider stands on (the footprint's top); the world's Y grows downward. */
class EscalatorSurfaceTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final int FRAME_WIDTH = 32, ON_FRAMES = 8;
    /** The walk cue straw the plank's top face is drawn in (art/objects/escalator.grid), RGBA8888. */
    private static final int STRAW = 0xe1cfa5ff;
    /** Straw px of the top face in one frame at least: the bar's 30 inner columns less the two lashings. */
    private static final int PLANK_STRAW_MIN = 24;
    /** Frames that carry each lift through both of its turns: the longest authored travel is 128 px at 50 px/s. */
    private static final int RIDE_FRAMES = 420;
    /** The hero's frame x on a lift, px right of its left edge: the body stands in the middle of the 32 px plank. */
    private static final float ON_PLANK_X = -7.5f;
    private static final float HERO_FRAME = 48;

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final NoopBatch batch = new NoopBatch();

    @BeforeEach void setUp() { harness.setUp(); }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    /** #960: the map property {@code startNeg} turns the first leg toward the {@code offNeg} end; without it nothing changes. */
    @Test void startNegSendsAPlatformFirstTowardItsNegativeEndAndItTurnsAsAnyOther() {
        for (boolean vertical : new boolean[]{false, true}) {
            Escalator usual = new Escalator(harness.assets(), 320, 224, 32, 16, vertical, 1, 1, "", true);
            Escalator back = new Escalator(harness.assets(), 320, 224, 32, 16, vertical, 1, 1, "", true, true);
            usual.update(STEP);
            back.update(STEP);
            float from = vertical ? 224 : 320;
            assertTrue((vertical ? usual.getY() : usual.getX()) > from, "toward offPos by default, vertical " + vertical);
            assertTrue((vertical ? back.getY() : back.getX()) < from, "toward offNeg with startNeg, vertical " + vertical);
            assertEquals(vertical ? 0 : -back.moveSpeed(), back.riderVelocityX(), 0f);
            float low = from;
            for (int frame = 0; frame < RIDE_FRAMES; frame++) {
                back.update(STEP);
                low = Math.min(low, vertical ? back.getY() : back.getX());
            }
            assertEquals(from - 32, low, 1f, "it turns at the offNeg end, vertical " + vertical);
            assertTrue((vertical ? back.getY() : back.getX()) <= from + 33, "and keeps to its range");
        }
    }

    @Test void theSurfaceRowIsThePlanksTopFaceInEveryFrame() {
        assertPlankAt("images/objects/GreyOff.png", 1, FRAME_WIDTH);
        assertPlankAt("images/objects/GreyOn.png", ON_FRAMES, FRAME_WIDTH);
        assertPlankAt("images/objects/GreyOffWide.png", 1, FRAME_WIDTH * 2);
        assertPlankAt("images/objects/GreyOnWide.png", ON_FRAMES, FRAME_WIDTH * 2);
    }

    private static void assertPlankAt(String path, int frames, int width) {
        Pixmap sheet = new Pixmap(Gdx.files.internal(path));
        try {
            assertEquals(frames * width, sheet.getWidth(), path);
            for (int frame = 0; frame < frames; frame++) {
                for (int row = 0; row < Escalator.SURFACE_ROW; row++) {
                    assertEquals(0, opaque(sheet, width, frame, row), path + " frame " + frame + " row " + row + " is above the plank");
                }
                assertTrue(straw(sheet, width, frame, Escalator.SURFACE_ROW) >= PLANK_STRAW_MIN * width / FRAME_WIDTH, path + " frame " + frame + " has no plank top");
            }
        } finally {
            sheet.dispose();
        }
    }

    private static int opaque(Pixmap sheet, int width, int frame, int row) {
        int count = 0;
        for (int x = frame * width; x < (frame + 1) * width; x++) if ((sheet.getPixel(x, row) & 0xff) != 0) count++;
        return count;
    }

    private static int straw(Pixmap sheet, int width, int frame, int row) {
        int count = 0;
        for (int x = frame * width; x < (frame + 1) * width; x++) if (sheet.getPixel(x, row) == STRAW) count++;
        return count;
    }

    /** Stopped and running, along both axes and through the turns, where the horizontal bar is mirrored. */
    @Test void thePlankIsDrawnOnTheFootprintsTopInEveryState() {
        for (boolean vertical : new boolean[]{false, true}) {
            for (boolean running : new boolean[]{false, true}) {
                Escalator lift = new Escalator(harness.assets(), 320, 224, 32, 16, vertical, 1, 1, "", running);
                for (int i = 0; i < RIDE_FRAMES; i++) {
                    lift.update(STEP);
                    assertEquals(lift.getY(), drawnPlankY(lift), 0f, "vertical " + vertical + " running " + running + " frame " + i);
                }
            }
        }
    }

    /** A 64 px lift is one frame of its own sheet (D325), unstretched, not the 32 px frame twice. */
    @Test void aWidePlankIsOneFrameInBothDirections() {
        Escalator lift = new Escalator(harness.assets(), 320, 224, 64, 16, false, 0, 1, "", true);
        for (int i = 0; i < RIDE_FRAMES; i++) {
            lift.update(STEP);
            batch.record(2); lift.render(batch);
            assertEquals(1, batch.drawnCount());
            assertEquals(64, Math.abs(batch.drawnWidth(0)), 0f);
            assertEquals(lift.getX(), Math.min(batch.drawnX(0), batch.drawnX(0) + batch.drawnWidth(0)), 0.001f);
            assertEquals(lift.getY(), batch.drawnY(0) + Escalator.SURFACE_ROW, 0f);
        }
    }

    /** Each size cuts its frames from its own sheet, so neither is stretched to the other's width (D325). */
    @Test void eachWidthReadsItsOwnSheets() {
        for (int width : new int[]{FRAME_WIDTH, FRAME_WIDTH * 2}) {
            Set<String> cut = new TreeSet<>();
            Assets recording = new Assets() {
                @Override public TextureRegion region(String path, float x, float y, float w, float h) {
                    cut.add(path + " " + (int) w);
                    return new TextureRegion();
                }
            };
            new Escalator(recording, 320, 224, width, 16, false, 0, 1, "", true);
            String wide = width == FRAME_WIDTH ? "" : "Wide";
            assertEquals(Set.of("images/objects/GreyOff" + wide + ".png " + width, "images/objects/GreyOn" + wide + ".png " + width), cut);
        }
    }

    /** The rope runs to the right in the frames, so a lift moving left is mirrored, wherever in its range it starts (D325). */
    @Test void aHorizontalLiftIsMirroredExactlyWhileItMovesLeft() {
        for (float offNeg : new float[]{0, 1}) {
            for (boolean startNeg : new boolean[]{false, true}) {
                Escalator lift = new Escalator(harness.assets(), 320, 224, 32, 16, false, offNeg, 1, "", true, startNeg);
                for (int i = 0; i < RIDE_FRAMES; i++) {
                    lift.update(STEP);
                    batch.record(1); lift.render(batch);
                    assertEquals(Math.signum(lift.riderVelocityX()), Math.signum(batch.drawnWidth(0)), 0f,
                        "offNeg " + offNeg + " startNeg " + startNeg + " frame " + i);
                }
            }
        }
    }

    @Test void theRidersFeetStandOnTheDrawnPlankOfTheHorizontalLift() {
        ride(false);
    }

    @Test void theRidersFeetStandOnTheDrawnPlankOfTheVerticalLift() {
        ride(true);
    }

    private void ride(boolean vertical) {
        Level level = harness.room("forest-1", "forest-1-escalators");
        Escalator lift = level.ground.escalators.stream().filter(e -> e.isVertical == vertical && e.isRunning()).findFirst().orElseThrow();
        level.player.position.set(lift.getX() + ON_PLANK_X, lift.getY() - HERO_FRAME);
        level.player.setOnGround(true); // standing on it, as a rider is: the catch-up margin is for a hero who stood (#725)
        float startX = lift.getX(), startY = lift.getY(), travelled = 0;
        for (int i = 0; i < RIDE_FRAMES; i++) {
            level.update(STEP);
            assertSame(lift, level.player.currentEscalator(), "rides at frame " + i);
            Rectangle body = level.player.hitboxBounds();
            assertEquals(drawnPlankY(lift), body.y + body.height, 0.01f, "feet on the plank at frame " + i);
            travelled = Math.max(travelled, Math.abs(lift.getX() - startX) + Math.abs(lift.getY() - startY));
        }
        assertTrue(travelled >= 32, "the lift moved: " + travelled);
    }

    /** The world y of the plank's top face as {@code render} draws it. */
    private float drawnPlankY(Escalator lift) {
        batch.record(1);
        lift.render(batch);
        assertEquals(1, batch.drawnCount());
        return batch.drawnY(0) + Escalator.SURFACE_ROW;
    }
}
