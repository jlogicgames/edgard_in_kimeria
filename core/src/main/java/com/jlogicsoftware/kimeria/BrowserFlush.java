package com.jlogicsoftware.kimeria;

import java.util.ArrayList;
import java.util.List;

/**
 * The web build's write of the preferences to the browser's storage (#977). The web backend's own {@code flush()} empties the game's
 * entries while it counts up over them, so each removal shifts the next entry past the counter: every second one survives, and a
 * removed value (the cave's mark, a cleared run) is back after a reload. Emptying them first, all of them, leaves the backend
 * nothing to skip. No browser type here, so that a test can drive it with the real backend class.
 */
public final class BrowserFlush {
    /** The browser's storage, as much of it as this needs. Removing a key moves the ones after it. */
    public interface Keys {
        int length();
        String key(int index);
        void remove(String key);
    }

    private BrowserFlush() { }

    /** What every entry of the preferences {@code name} starts with: the backend's own prefix, which it keeps to itself. */
    public static String prefix(String name) {
        return "pref:" + name + ":";
    }

    /** Removes every entry under {@code prefix}, then runs the backend's {@code write}, which puts the values held in memory back. */
    public static void flush(Keys storage, String prefix, Runnable write) {
        List<String> ours = new ArrayList<>();
        for (int i = 0; i < storage.length(); i++) if (storage.key(i).startsWith(prefix)) ours.add(storage.key(i));
        for (int i = 0; i < ours.size(); i++) storage.remove(ours.get(i));
        write.run();
    }
}
