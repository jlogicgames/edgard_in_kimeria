package com.jlogicsoftware.kimeria.input;

import com.badlogic.gdx.Input;

/**
 * The debug keys of a developer run (D316), the one table of them: {@code KimeriaGame} polls these keys, keeps them from the browser and lists
 * them on the screen (#1291), so a new key is a new line here and is in all three. F7 is not one: it belongs to the {@code runDev} host.
 * The words are developer text, not localized.
 */
public enum DevKey {
    LIST(Input.Keys.GRAVE, "~", "this list"),
    COLLIDERS(Input.Keys.F1, "F1", "colliders"),
    INVULNERABLE(Input.Keys.F2, "F2", "invulnerable"),
    EFFECTS(Input.Keys.F3, "F3", "effects"),
    NEXT_LEVEL(Input.Keys.F4, "F4", "next level"),
    CHECKPOINT(Input.Keys.F5, "F5", "checkpoint"),
    NEXT_ROOM(Input.Keys.F6, "F6", "next room"),
    VIDEO_PALETTE(Input.Keys.F8, "F8", "video palette"),
    VIDEO_CRT(Input.Keys.F9, "F9", "video CRT"),
    VIDEO_TEXT(Input.Keys.F10, "F10", "video text");

    /** Every key in the order of the list; kept, as {@link #values} makes a new array at each call. */
    public static final DevKey[] ALL = values();

    public final int code;
    public final String key, action;

    DevKey(int code, String key, String action) { this.code = code; this.key = key; this.action = action; }
}
