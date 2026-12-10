package com.jlogicsoftware.kimeria.ui;

/** The time of one leaf of the open book in the air (D217): the menus' pages and the reader of the tale turn by it. Allocation free. */
public final class PageTurn {
    private final float seconds;
    /** Seconds of the running turn left; 0 while the book lies still. */
    private float left;
    /** The running turn goes back, the leaf passing from the left to the right. */
    private boolean backward;

    public PageTurn(float seconds) { this.seconds = seconds; }

    /** Starts a turn; one against the running turn takes the leaf from where it is in the air, so it never jumps. */
    public void start(boolean back) {
        left = left > 0f && back != backward ? seconds - left : seconds;
        backward = back;
    }

    public void stop() { left = 0f; }

    public void update(float dt) { if (left > 0f) left = Math.max(0f, left - dt); }

    public boolean running() { return left > 0f; }

    public boolean back() { return left > 0f && backward; }

    /** Where the leaf is: 0 flat on the right page, 1 flat on the left one. A turn back runs from 1 to 0. */
    public float flight() { return backward ? left / seconds : 1f - left / seconds; }
}
