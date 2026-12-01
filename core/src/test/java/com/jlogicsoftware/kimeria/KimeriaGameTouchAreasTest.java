package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.ui.PlayfieldViewport;
import com.jlogicsoftware.kimeria.ui.TouchControls;
import com.jlogicsoftware.kimeria.ui.TouchLayout;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * D178: the host is told where the system's edge gestures stay off: over the stick and the buttons of a running level,
 * from the nearer window edge, in both hands and past a cutout; nowhere on any other screen; and only on a change.
 */
class KimeriaGameTouchAreasTest {
    /** A 20:9 phone in landscape, in physical pixels, with a cutout on the left edge. */
    private static final int WIDTH = 2424, HEIGHT = 1080, CUTOUT = 142;
    private static final int VALUES = DisplayControl.RECT_VALUES;

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    /** Every set of rectangles the host was given. */
    private final List<int[]> given = new ArrayList<>();
    private final TouchLayout layout = new TouchLayout(640, 360);
    private KimeriaGame game;
    private TouchControls controls;

    private final DisplayControl host = new DisplayControl() {
        @Override public boolean available() { return false; }
        @Override public boolean active() { return true; }
        @Override public void toggle() { }
        @Override public void setTouchAreas(int[] rects, int count) { given.add(Arrays.copyOf(rects, count * VALUES)); }
    };

    private void set(String name, Object value) throws Exception { Field f = KimeriaGame.class.getDeclaredField(name); f.setAccessible(true); f.set(game, value); }

    private void setState(String name) throws Exception {
        Field f = KimeriaGame.class.getDeclaredField("uiState");
        f.setAccessible(true);
        for (Object value : f.getType().getEnumConstants()) if (value.toString().equals(name)) f.set(game, value);
    }

    @BeforeEach void setUp() throws Exception {
        harness.setUp();
        game = new KimeriaGame(true, false, host);
        OrthographicCamera camera = new OrthographicCamera();
        PlayfieldViewport viewport = new PlayfieldViewport(640, 360, camera) {
            @Override public Vector2 unproject(Vector2 v) { return v; }
        };
        controls = new TouchControls(harness.assets(), game, viewport, 640, 360, true);
        layout.setSafeInsets(CUTOUT, 0, 0, 0);
        layout.update(WIDTH, HEIGHT, true);
        controls.setLayout(layout);
        set("touchControls", controls);
    }

    @AfterEach void restore() { harness.restoreGlobals(); }

    @Test void aRunningLevelCoversEachControlFromItsEdge() throws Exception {
        setState("PLAYING");
        game.updateTouchAreas();
        assertEquals(1, given.size());
        int[] rects = given.get(0);
        assertEquals(TouchControls.EDGE_AREAS * VALUES, rects.length);
        float perUnit = layout.pictureScale();
        for (int i = 0; i < TouchControls.EDGE_AREAS; i++) {
            int left = rects[i * VALUES], top = rects[i * VALUES + 1], right = rects[i * VALUES + 2], bottom = rects[i * VALUES + 3];
            boolean stick = i == 0;
            if (stick) {
                assertEquals(0, left, "the stick's side reaches the window edge, under the cutout too");
                assertTrue(right > CUTOUT && right < WIDTH / 2, "right " + right);
            } else {
                assertEquals(WIDTH, right, "the buttons reach the other edge");
                assertTrue(left > WIDTH / 2 && left < WIDTH, "left " + left);
            }
            assertTrue(top >= 0 && bottom <= HEIGHT && bottom - top > 2 * 30 * perUnit, "rect " + i + " " + top + ".." + bottom);
        }
        // The stick's rectangle holds its touch circle: centre 270 units down the picture, grab radius at most 60.
        float stickY = (layout.sideTop() + 270) * perUnit;
        assertTrue(rects[1] < stickY && rects[3] > stickY);
    }

    @Test void theHostHearsOnlyOfChanges() throws Exception {
        setState("PLAYING");
        for (int frame = 0; frame < 5; frame++) game.updateTouchAreas();
        assertEquals(1, given.size());
        layout.setSafeInsets(0, 0, CUTOUT, 0); // turned to the other landscape
        layout.update(WIDTH, HEIGHT, true);
        game.updateTouchAreas();
        game.updateTouchAreas();
        assertEquals(2, given.size());
        assertFalse(Arrays.equals(given.get(0), given.get(1)));
        set("leftHanded", true);
        game.updateTouchAreas();
        assertEquals(3, given.size());
        assertEquals(WIDTH, given.get(2)[2], "left-handed: the stick is at the right edge");
        assertEquals(0, given.get(2)[VALUES], "and the buttons at the left");
    }

    @Test void everyOtherScreenGivesTheEdgesBack() throws Exception {
        Field f = KimeriaGame.class.getDeclaredField("uiState");
        for (Object screen : f.getType().getEnumConstants()) {
            if (screen.toString().equals("PLAYING")) continue;
            setState("PLAYING");
            game.updateTouchAreas();
            setState(screen.toString());
            given.clear();
            game.updateTouchAreas();
            game.updateTouchAreas();
            assertEquals(1, given.size(), screen.toString());
            assertEquals(0, given.get(0).length, screen.toString());
        }
    }

    @Test void aScreenWithoutSideBarsHasNoAreas() throws Exception {
        layout.setSafeInsets(0, 0, 0, 0);
        layout.update(WIDTH, HEIGHT, false);
        setState("PLAYING");
        game.updateTouchAreas();
        assertTrue(given.isEmpty());
    }
}
