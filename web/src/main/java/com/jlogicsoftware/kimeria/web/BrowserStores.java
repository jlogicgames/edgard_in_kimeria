package com.jlogicsoftware.kimeria.web;

import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.utils.ObjectMap;
import com.github.xpenatan.gdx.teavm.backends.web.WebApplicationConfiguration;
import org.teavm.jso.browser.Storage;

/** The preferences the web application hands out: one instance a name, stored under the names the backend itself would give them. */
final class BrowserStores {
    private final Storage storage;
    private final WebApplicationConfiguration config;
    private final ObjectMap<String, Preferences> opened = new ObjectMap<>();

    BrowserStores(Storage storage, WebApplicationConfiguration config) {
        this.storage = storage;
        this.config = config;
    }

    Preferences open(String name) {
        Preferences preferences = opened.get(name);
        if (preferences == null) {
            preferences = new BrowserPreferences(storage, config.storagePrefix + ":" + name);
            opened.put(name, preferences);
        }
        return preferences;
    }
}
