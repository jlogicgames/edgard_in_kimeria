package com.jlogicsoftware.kimeria;

/**
 * The screen as the host sees it. The web launcher supplies page fullscreen on browsers with the Fullscreen API
 * (Android Chrome, desktop browsers); iPhone Safari has none, so {@link #available()} is false there and the
 * Display entry (Options, Video) is not offered (#226). The Android launcher is always full screen, so it offers no entry either, and
 * supplies the screen density and the display cutout (D178).
 */
public interface DisplayControl {
    boolean available();

    boolean active();

    /** Enters or leaves fullscreen; must run from a user gesture (the menu click). */
    void toggle();

    /**
     * Backbuffer pixels per CSS pixel. The web build draws into a canvas of physical pixels (D57) and the Android app
     * (D178) into the physical screen, where this is the screen density: on a phone every game pixel count is 2 to 3
     * times the CSS size; sizes that must stay finger-sized (the pause button's hit circle) are given in CSS pixels and
     * scaled by this. 1 where the backbuffer is the window.
     */
    default float pixelRatio() { return 1f; }

    /**
     * Backbuffer pixels at each window edge that the picture and the touch controls stay out of: a display cutout (D178).
     * Read every frame, so an implementation allocates nothing; the game lays the screen out again when one changes.
     */
    default int safeInsetLeft() { return 0; }
    default int safeInsetTop() { return 0; }
    default int safeInsetRight() { return 0; }
    default int safeInsetBottom() { return 0; }

    /** Values per rectangle of {@link #setTouchAreas}: left, top, right, bottom. */
    public static final int RECT_VALUES = 4;

    /**
     * The window rectangles where a finger drives the game, so that the host can keep the system's edge gestures off them
     * (D178): {@code count} rectangles of {@link #RECT_VALUES} backbuffer pixels each, Y down; none outside a running level.
     * Called on the render thread and only when they change; the array is the game's, to be read during the call.
     */
    default void setTouchAreas(int[] rects, int count) { }
}
