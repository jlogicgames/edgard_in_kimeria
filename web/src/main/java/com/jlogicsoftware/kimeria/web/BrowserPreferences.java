package com.jlogicsoftware.kimeria.web;

import com.github.xpenatan.gdx.teavm.backends.web.WebPreferences;
import com.jlogicsoftware.kimeria.BrowserFlush;
import org.teavm.jso.browser.Storage;

/** The backend's preferences, unchanged in what they read and write, with a removal that reaches the browser ({@link BrowserFlush}). */
final class BrowserPreferences extends WebPreferences {
    private final BrowserFlush.Keys keys;
    private final String prefix;

    /** Keys and values as they are, not hex encoded: the backend's default, and so what players' browsers hold. */
    BrowserPreferences(Storage storage, String name) {
        super(storage, name, false);
        this.prefix = BrowserFlush.prefix(name);
        this.keys = new BrowserFlush.Keys() {
            @Override public int length() { return storage.getLength(); }
            @Override public String key(int index) { return storage.key(index); }
            @Override public void remove(String key) { storage.removeItem(key); }
        };
    }

    @Override public void flush() {
        BrowserFlush.flush(keys, prefix, super::flush);
    }
}
