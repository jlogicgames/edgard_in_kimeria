package com.jlogicsoftware.kimeria.input;

import com.badlogic.gdx.Input;

/**
 * Android's system Back, the button or the gesture, which acts as Esc (D178). libGDX reports both as a press of
 * {@link Input.Keys#BACK} once the launcher catches that key. A gamepad whose B also arrives as Back acts once, as B: a
 * Back that comes while the pad's B is down, or right after, is dropped.
 */
public final class SystemBack {
    /** A Back this soon after the pad's B was last down belongs to that press of B. */
    static final float SAME_PRESS_SECONDS = .25f;
    private float sincePadBack = SAME_PRESS_SECONDS;

    /** Once per frame, after the gamepad is polled and before {@link #pressed} is read. */
    public void update(float dt, boolean padBackHeld) {
        sincePadBack = padBackHeld ? 0f : Math.min(SAME_PRESS_SECONDS, sincePadBack + dt);
    }

    /** True on the one frame a Back that is not the pad's own B goes down. */
    public boolean pressed(Input input) {
        return input.isKeyJustPressed(Input.Keys.BACK) && sincePadBack >= SAME_PRESS_SECONDS;
    }
}
