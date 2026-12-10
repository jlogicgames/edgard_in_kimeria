package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.utils.viewport.FitViewport;

/**
 * A {@link FitViewport} that can sit at the top of the window instead of in the middle, so a portrait
 * phone gets the picture on top and the touch controls in the strip below it ({@link TouchLayout}). It stays inside the
 * safe insets of a display cutout (D178).
 */
public class PlayfieldViewport extends FitViewport {
    private boolean topAligned;
    private float maxScale;
    private int insetLeft, insetTop, insetRight, insetBottom;

    public PlayfieldViewport(float worldWidth, float worldHeight, Camera camera) {
        super(worldWidth, worldHeight, camera);
    }

    public void setTopAligned(boolean topAligned) { this.topAligned = topAligned; }

    /** Caps the picture to this many pixels per unit, centred in the window (side-bar touch layout); 0 = fill the window. */
    public void setMaxScale(float maxScale) { this.maxScale = maxScale; }

    /** Window pixels at each edge the picture keeps out of; all 0 (the default) uses the whole window. */
    public void setSafeInsets(int left, int top, int right, int bottom) {
        insetLeft = left;
        insetTop = top;
        insetRight = right;
        insetBottom = bottom;
    }

    /**
     * Lays the picture out in a window the way {@code layout} (already updated for it) asks: pinned to the top on a portrait phone,
     * capped beside side bars, inside the safe insets. The game and the web loading screen both go through here, so the closed book
     * does not move when loading ends (#921).
     */
    public void follow(TouchLayout layout, int width, int height, int left, int top, int right, int bottom) {
        setTopAligned(layout.portrait());
        setMaxScale(layout.pictureScale());
        setSafeInsets(left, top, right, bottom);
        update(width, height, false);
    }

    @Override
    public void update(int windowWidth, int windowHeight, boolean centerCamera) {
        int screenWidth = windowWidth - insetLeft - insetRight, screenHeight = windowHeight - insetTop - insetBottom;
        super.update(screenWidth, screenHeight, centerCamera);
        if (maxScale > 0 && getScreenWidth() > Math.round(getWorldWidth() * maxScale)) {
            int w = Math.round(getWorldWidth() * maxScale), h = Math.round(getWorldHeight() * maxScale);
            setScreenBounds((screenWidth - w) / 2, (screenHeight - h) / 2, w, h);
            apply(centerCamera);
        }
        if (topAligned) {
            // GL screen Y is bottom-up, so the top of the window is height minus the picture.
            setScreenY(screenHeight - getScreenHeight());
            apply(centerCamera);
        }
        if (insetLeft != 0 || insetBottom != 0) {
            setScreenPosition(getScreenX() + insetLeft, getScreenY() + insetBottom);
            apply(centerCamera);
        }
    }
}
