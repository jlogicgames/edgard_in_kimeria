package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Gdx;

/**
 * The time since the last frame, for everything that advances by it. The web build measures a frame with the system clock, so a
 * clock that is set back gives a negative time: no timer may run backwards by it, so such a frame takes no time at all.
 */
public final class FrameTime {
    private FrameTime() {}

    /** Seconds since the last frame, never below zero. The only reader of {@code getDeltaTime} in the game. */
    public static float seconds() { return Math.max(0f, Gdx.graphics.getDeltaTime()); }
}
