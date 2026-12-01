package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.Vector2;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.*;

/**
 * D178: a display cutout takes its edge off the window, and the picture and the touch controls are laid out in what is
 * left. Window Y here is top-down (a finger) except the viewport's screen bounds, which GL counts from the bottom.
 */
class SafeInsetsLayoutTest {
    /** A 20:9 phone in landscape with a cutout on one short edge, in physical pixels. */
    private static final int WIDTH = 2424, HEIGHT = 1080, CUTOUT = 132;
    private Graphics previousGraphics;
    private GL20 previousGl, previousGl20;

    @BeforeEach void setUp() {
        previousGraphics = Gdx.graphics; previousGl = Gdx.gl; previousGl20 = Gdx.gl20;
        Gdx.graphics = (Graphics) Proxy.newProxyInstance(Graphics.class.getClassLoader(), new Class<?>[]{Graphics.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "getWidth", "getBackBufferWidth" -> WIDTH;
                case "getHeight", "getBackBufferHeight" -> HEIGHT;
                default -> method.getReturnType() == boolean.class ? false : null;
            });
        Gdx.gl = Gdx.gl20 = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[]{GL20.class},
            (proxy, method, args) -> null);
    }

    @AfterEach void restore() { Gdx.graphics = previousGraphics; Gdx.gl = previousGl; Gdx.gl20 = previousGl20; }

    private static TouchLayout layout(int left, int top, int right, int bottom) {
        TouchLayout layout = new TouchLayout(640, 360);
        layout.setSafeInsets(left, top, right, bottom);
        layout.update(WIDTH, HEIGHT, true);
        return layout;
    }

    private static PlayfieldViewport picture(TouchLayout layout, int left, int top, int right, int bottom) {
        PlayfieldViewport viewport = new PlayfieldViewport(640, 360, new OrthographicCamera());
        viewport.setMaxScale(layout.pictureScale());
        viewport.setSafeInsets(left, top, right, bottom);
        viewport.update(WIDTH, HEIGHT, false);
        return viewport;
    }

    private static void assertSafe(int left, int top, int right, int bottom) {
        String at = "insets " + left + ", " + top + ", " + right + ", " + bottom;
        TouchLayout layout = layout(left, top, right, bottom);
        PlayfieldViewport picture = picture(layout, left, top, right, bottom);
        assertTrue(layout.sideBars(), at);
        assertTrue(picture.getScreenX() >= left && picture.getScreenX() + picture.getScreenWidth() <= WIDTH - right, "picture, " + at);
        assertTrue(picture.getScreenY() >= bottom && picture.getScreenY() + picture.getScreenHeight() <= HEIGHT - top, "picture, " + at);
        // Centred in the safe rectangle.
        assertEquals(picture.getScreenX() - left, WIDTH - right - picture.getScreenX() - picture.getScreenWidth(), 1, at);
        // The controls space is exactly the safe rectangle: its corners are the safe corners.
        TouchLayout.ControlsViewport controls = layout.controlsViewport();
        assertEquals(left, controls.getScreenX(), at);
        assertEquals(bottom, controls.getScreenY(), at);
        assertEquals(WIDTH - left - right, controls.getScreenWidth(), at);
        assertEquals(HEIGHT - top - bottom, controls.getScreenHeight(), at);
        Vector2 finger = controls.unproject(new Vector2(left, top));
        assertEquals(0f, finger.x, 1e-3f, at);
        assertEquals(0f, finger.y, 1e-3f, at);
        finger = controls.unproject(new Vector2(WIDTH - right, HEIGHT - bottom));
        assertEquals(layout.sideSpaceWidth(), finger.x, .01f, at);
        assertEquals(layout.sideSpaceHeight(), finger.y, .01f, at);
        // A finger on the picture's top-left corner is at (bar, top) of the controls space.
        float pictureTop = HEIGHT - picture.getScreenY() - picture.getScreenHeight();
        finger = controls.unproject(new Vector2(picture.getScreenX(), pictureTop));
        assertEquals(layout.sideBar(), finger.x, 1f, at);
        assertEquals(layout.sideTop(), finger.y, 1f, at);
    }

    @Test void thePictureAndTheControlsStayOutOfACutoutOnAnyEdge() {
        assertSafe(CUTOUT, 0, 0, 0);
        assertSafe(0, 0, CUTOUT, 0);
        assertSafe(0, CUTOUT, 0, 0);
        assertSafe(0, 0, 0, CUTOUT);
        assertSafe(CUTOUT, 20, CUTOUT, 30);
    }

    @Test void theCutoutCountsInTheTextSizeRule() {
        float whole = layout(0, 0, 0, 0).cssPerUnit();
        assertTrue(layout(400, 0, 400, 0).cssPerUnit() < whole);
    }

    @Test void withoutACutoutTheLayoutIsTheWholeWindow() {
        assertSafe(0, 0, 0, 0);
        TouchLayout plain = new TouchLayout(640, 360);
        plain.update(WIDTH, HEIGHT, true);
        assertEquals(plain.pictureScale(), layout(0, 0, 0, 0).pictureScale());
        assertEquals(plain.sideSpaceWidth(), layout(0, 0, 0, 0).sideSpaceWidth());
    }
}
