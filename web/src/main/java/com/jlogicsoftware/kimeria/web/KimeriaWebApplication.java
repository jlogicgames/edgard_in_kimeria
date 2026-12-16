package com.jlogicsoftware.kimeria.web;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.utils.ObjectMap;
import com.github.xpenatan.gdx.teavm.backends.web.WebApplication;
import com.github.xpenatan.gdx.teavm.backends.web.WebApplicationConfiguration;
import org.teavm.jso.browser.Storage;

/** The backend's application with our preferences (#977): every value the game saves or removes goes through this one place. */
final class KimeriaWebApplication extends WebApplication {
    private final String storagePrefix;
    private ObjectMap<String, Preferences> opened;

    KimeriaWebApplication(ApplicationListener game, ApplicationListener preloader, WebApplicationConfiguration config) {
        super(game, preloader, config);
        this.storagePrefix = config.storagePrefix;
    }

    @Override public Preferences getPreferences(String name) {
        if (opened == null) opened = new ObjectMap<>();
        Preferences preferences = opened.get(name);
        if (preferences == null) {
            preferences = new BrowserPreferences(Storage.getLocalStorage(), storagePrefix + ":" + name);
            opened.put(name, preferences);
        }
        return preferences;
    }
}
