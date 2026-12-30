package com.jlogicsoftware.kimeria.web;

/**
 * Tells a full screen the browser ended on the player's Esc from every other end, so that one press acts once (#1250, D335).
 * Not an Esc: an end the game asked for, one whose Esc the page has already been given (the same press, or the long hold
 * that ends a full screen with the key locked), and one in a page the player has left. {@link PageFullscreen} brings the
 * browser's events; times are the page's, in ms.
 */
final class EscapeWatch {
    /** An end this soon after an Esc the page was given belongs to that press: leaving full screen is animated. */
    static final double SAME_PRESS_MS = 1500;
    /** A keydown this soon after a counted end is that press arriving late; a second press of a player comes later. */
    static final double LATE_KEY_MS = 120;
    private static final double NEVER = Double.NEGATIVE_INFINITY;
    private boolean asked, ended, heldEnd, down;
    private double keyAt = NEVER, endedAt = NEVER;

    /**
     * @return false when this keydown of Esc is no new press and the game must not see it: the late key of a counted end, or the
     *     repeat of a key whose first press the page never saw or has let go (the focus went for a moment)
     */
    boolean keyDown(double now, boolean repeat) {
        if (repeat && !down || now - endedAt < LATE_KEY_MS) return false;
        down = true;
        keyAt = now;
        return true;
    }

    void keyUp() {
        down = false;
        endedAt = NEVER; // whatever comes now is a new press
    }

    /** The page lost the focus: a key let go outside it is never reported. */
    void blur() { down = false; }

    /** The game itself leaves full screen; {@code false} when the browser refused. */
    void ask(boolean leaving) { asked = leaving; }

    /** What was pressed before belongs to the window. */
    void entered() {
        asked = down = false;
        keyAt = NEVER;
    }

    /**
     * @param present the page is visible and has the focus
     * @param locked the page was given Esc, so a hold of the key is what ended full screen
     */
    void left(double now, boolean present, boolean locked) {
        heldEnd = locked && down && !asked;
        if (!asked && !down && now - keyAt > SAME_PRESS_MS && present) {
            ended = true;
            endedAt = now;
        }
        asked = false;
    }

    /** True once after the long hold that ends a full screen with the key locked. */
    boolean takeHeldEnd() {
        boolean taken = heldEnd;
        heldEnd = false;
        return taken;
    }

    /** True once after an end that counts as an Esc. */
    boolean take() {
        boolean taken = ended;
        ended = false;
        return taken;
    }
}
