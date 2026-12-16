package com.jlogicsoftware.kimeria.web;

import com.github.xpenatan.gdx.teavm.backends.web.WebPreferences;
import org.teavm.jso.browser.Storage;

import java.util.HashSet;
import java.util.Set;

/**
 * The backend's preferences, unchanged in what they read and write, with a removal that reaches the browser (#977). The backend's
 * {@code flush()} empties the game's entries while it counts up over them, so some survive it, and a removed value (a cave's mark, a
 * cleared run) is back after a reload. Its write runs first and as it is; only then are the values this page removed taken out. So a
 * write that fails (storage refused or full, the page closed in the middle) costs what it costs the backend alone, and nothing this
 * page did not remove is ever deleted by the repair.
 */
final class BrowserPreferences extends WebPreferences {
    /** The last letter the backend gives a stored key, by the value's type: boolean, integer, long, float, string. */
    private static final String TYPES = "bilfs";
    private final Storage storage;
    /** What the backend's keys start with; its own field is out of reach. */
    private final String prefix;
    /** Removed or cleared since the last write that reached the end. */
    private final Set<String> removed = new HashSet<>();

    /** Keys and values as they are, not hex encoded: the backend's default, and so what players' browsers hold. */
    BrowserPreferences(Storage storage, String name) {
        super(storage, name, false);
        this.storage = storage;
        this.prefix = "pref:" + name + ":";
    }

    @Override public void remove(String key) {
        super.remove(key);
        removed.add(key);
    }

    @Override public void clear() {
        removed.addAll(get().keySet());
        super.clear();
    }

    @Override public void flush() {
        super.flush(); // when it throws, nothing below runs, and the removals wait for the next write
        for (String key : removed) {
            if (contains(key)) continue; // put again since
            for (int i = 0; i < TYPES.length(); i++) storage.removeItem(prefix + key + TYPES.charAt(i));
        }
        removed.clear();
    }
}
