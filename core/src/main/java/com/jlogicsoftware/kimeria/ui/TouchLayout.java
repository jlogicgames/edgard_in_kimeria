package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.Viewport;

/**
 * Where the game view and the touch controls go on a given window (#226).
 *
 * <p>Landscape (or any window too short below the picture): the game fills the window as before and the
 * controls are drawn over it in 640x360 logical space. <b>Portrait</b>, with a touch screen and enough
 * room: the 640x360 picture is fitted to the window <em>width</em> and pinned to the top, and the whole
 * remaining strip below it becomes the <em>controls space</em>, {@link #SPACE_WIDTH} units wide (about
 * 1.1 px per unit on a 390 px phone, so the stick and buttons keep a thumb-sized target) and
 * {@link #spaceHeight()} units high. Nothing is drawn over the playfield. The top-centre pause button
 * (D52) stays in the game view; this class only owns the strip.
 *
 *
 * <p><b>Landscape side bars</b> (D54, reworked in D56): on a touch window that is not portrait the stick and the buttons
 * <em>always</em> sit in a bar left and right of the picture and never over it. Each bar is at least
 * {@link #REQUIRED_BAR} picture units wide (the stick needs 2 x (44 + 8) = 104, the button column 2 x (38.4 + 8) = 93), so
 * the picture is fitted to {@code min(height / 360, width / (640 + 2 x 104))} pixels per unit and centred; where the
 * window is wider than that the bars simply take the rest. The controls space is the whole window in the picture's own
 * scale ({@link #sideSpaceWidth()} x {@link #sideSpaceHeight()} units, the picture at offset {@link #sideBar()},
 * {@link #sideTop()}). Worst case (any window not wider than 640 + 208 : 360) the picture is 640 / 848 = 75.5% of the
 * full fit, which is why no smaller-picture fallback is needed; {@link #pictureScale()} is the scale the game view must
 * be capped to ({@link PlayfieldViewport#setMaxScale}).
 *
 * <p>A display cutout (D178, {@link #setSafeInsets}) takes its edge off the window first: every layout is made in the
 * remaining safe rectangle.
 *
 * <p>Pure arithmetic, no GL: {@link #update} takes pixel sizes, {@link ControlsViewport#unproject} is plain
 * math, so it can be tested without a window. Screen Y here is top-down (input) except where a method says GL.
 */
public final class TouchLayout {
    /** The colour of the portrait strip and the side bars around the picture. */
    public static final float STRIP_RED = 0.06f, STRIP_GREEN = 0.06f, STRIP_BLUE = 0.08f;
    /** Width of the controls space in its own units; the stick and buttons are laid out in it. */
    public static final float SPACE_WIDTH = 360f;
    /** The strip must be at least this tall (units) to fit the stick cluster and the rotate hint; else landscape layout. */
    public static final float MIN_SPACE_HEIGHT = 190f;

    /** Every side bar is at least this wide in picture units: the stick needs 2 x (radius 44 + margin 8); the button column needs less (93). */
    public static final float REQUIRED_BAR = 104f;

    private final float gameWidth, gameHeight;
    private final ControlsViewport controls = new ControlsViewport();
    private boolean portrait, sideBars;
    private float sideBar, sideTop, pictureScale;
    private int screenWidth, screenHeight, gameScreenHeight;
    private float pixelRatio = 1f;
    private int insetLeft, insetTop, insetRight, insetBottom;

    public TouchLayout(float gameWidth, float gameHeight) {
        this.gameWidth = gameWidth;
        this.gameHeight = gameHeight;
    }

    /** Window pixels at each edge that the next {@link #update} keeps out of (a display cutout, D178). Default 0. */
    public void setSafeInsets(int left, int top, int right, int bottom) {
        insetLeft = left;
        insetTop = top;
        insetRight = right;
        insetBottom = bottom;
    }

    /** @param touch whether the device has a touch screen; without one the layout is always the plain fit */
    public void update(int windowWidth, int windowHeight, boolean touch) {
        int width = Math.max(0, windowWidth - insetLeft - insetRight), height = Math.max(0, windowHeight - insetTop - insetBottom);
        screenWidth = width;
        screenHeight = height;
        gameScreenHeight = Math.round(width * gameHeight / gameWidth);
        int free = height - gameScreenHeight;
        portrait = touch && gameScreenHeight <= height && free * SPACE_WIDTH / Math.max(1, width) >= MIN_SPACE_HEIGHT;
        sideBars = false;
        sideBar = 0;
        sideTop = 0;
        pictureScale = 0;
        if (portrait) { controls.layout(insetLeft, insetBottom, width, free); controls.origin(insetLeft, insetTop + gameScreenHeight); return; }
        if (touch && width > 0 && height > 0) {
            float ppu = Math.min(height / gameHeight, width / (gameWidth + 2 * REQUIRED_BAR));
            sideBars = true;
            pictureScale = ppu;
            sideBar = (width / ppu - gameWidth) / 2f;
            sideTop = (height / ppu - gameHeight) / 2f;
            controls.layoutSide(insetLeft, insetBottom, width, height, ppu, height / ppu);
            controls.origin(insetLeft, insetTop);
        }
    }

    /** Backbuffer pixels per CSS pixel (D57): window sizes given to {@link #update} are in backbuffer pixels. Default 1. */
    public void setPixelRatio(float pixelRatio) { this.pixelRatio = Math.max(1f, pixelRatio); }

    /** Backbuffer pixels per CSS pixel; a "24 px" finger target is {@code 24 * pixelRatio()} backbuffer pixels. */
    public float pixelRatio() { return pixelRatio; }

    /**
     * CSS pixels the picture is drawn at per picture unit in this layout (D137): the window width over the picture's width in the
     * portrait strip layout, {@link #pictureScale()} in the side-bar layout, the plain fit (height or width, whichever is smaller)
     * otherwise, each divided by {@link #pixelRatio()}. This is what the text size rule multiplies a baked font size by.
     */
    public float cssPerUnit() {
        if (screenWidth <= 0 || screenHeight <= 0) return 1f;
        float perUnit = portrait ? screenWidth / gameWidth : sideBars ? pictureScale
            : Math.min(screenWidth / gameWidth, screenHeight / gameHeight);
        return perUnit / pixelRatio;
    }

    /** The whole window's width in pixels, the safe insets included. */
    int windowWidth() { return screenWidth + insetLeft + insetRight; }

    /** True when the stick and buttons go into the left and right bars beside the picture (landscape). */
    public boolean sideBars() { return sideBars; }

    /** Width of one side bar in picture units (side bars only). */
    public float sideBar() { return sideBar; }

    /** Pixels per picture unit the game view is drawn at in the side-bar layout (0 when not in it). */
    public float pictureScale() { return pictureScale; }

    /** Height of the whole window in picture units (side bars only). */
    public float sideSpaceHeight() { return controls.getWorldHeight(); }

    /** Space above the picture in picture units: the picture is centred vertically (side bars only). */
    public float sideTop() { return sideTop; }

    /** Width of the whole window in picture units, the controls space width (side bars only). */
    public float sideSpaceWidth() { return controls.getWorldWidth(); }

    public boolean portrait() { return portrait; }

    /** Height in pixels of the game view when fitted to the width (portrait only). */
    public int gameScreenHeight() { return gameScreenHeight; }

    /** Height in pixels of the strip below the game view (portrait only). */
    public int controlsScreenHeight() { return screenHeight - gameScreenHeight; }

    /** Height of the controls space in its units (portrait only). */
    public float spaceHeight() { return controls.getWorldHeight(); }

    public ControlsViewport controlsViewport() { return controls; }

    /** The strip below the picture, mapped to {@code SPACE_WIDTH} x {@link #spaceHeight()} Y-down units. */
    public static final class ControlsViewport extends Viewport {
        private float pixelsPerUnit = 1f;
        private int stripLeft, stripTop;

        ControlsViewport() {
            setCamera(new OrthographicCamera());
        }

        void layout(int left, int bottom, int width, int stripHeight) {
            pixelsPerUnit = width / SPACE_WIDTH;
            setWorldSize(SPACE_WIDTH, stripHeight / pixelsPerUnit);
            // GL screen Y is bottom-up: the strip is the bottom of the safe rectangle.
            setScreenBounds(left, bottom, width, stripHeight);
            ((OrthographicCamera) getCamera()).setToOrtho(true, SPACE_WIDTH, stripHeight / pixelsPerUnit);
        }

        /** The whole safe rectangle at the picture's scale, X from its left edge, Y from its top (side bars). */
        void layoutSide(int left, int bottom, int width, int height, float ppu, float unitsHigh) {
            pixelsPerUnit = ppu;
            setWorldSize(width / ppu, unitsHigh);
            setScreenBounds(left, bottom, width, height);
            ((OrthographicCamera) getCamera()).setToOrtho(true, width / ppu, unitsHigh);
        }

        /** Tells the space where it starts, in top-down screen pixels, for {@link #unproject}. */
        void origin(int left, int topDownY) {
            stripLeft = left;
            stripTop = topDownY;
        }

        /** The window pixel column of a controls-space X. */
        float windowX(float x) { return stripLeft + x * pixelsPerUnit; }

        /** The window pixel row, top-down, of a controls-space Y. */
        float windowY(float y) { return stripTop + y * pixelsPerUnit; }

        /** Top-down screen pixels in, controls-space units out. Does not need {@code Gdx.graphics}. */
        @Override
        public Vector2 unproject(Vector2 screenCoords) {
            screenCoords.set((screenCoords.x - stripLeft) / pixelsPerUnit, (screenCoords.y - stripTop) / pixelsPerUnit);
            return screenCoords;
        }
    }
}
