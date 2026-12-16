package com.jlogicsoftware.kimeria.web;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Preferences;
import com.github.xpenatan.gdx.teavm.backends.web.WebApplication;
import com.github.xpenatan.gdx.teavm.backends.web.WebApplicationConfiguration;
import org.teavm.jso.browser.Storage;

/** The backend's application with our preferences (#977): every value the game saves or removes goes through this one place. */
final class KimeriaWebApplication extends WebApplication {
    private final WebApplicationConfiguration settings;
    private BrowserStores stores;

    KimeriaWebApplication(ApplicationListener game, ApplicationListener preloader, WebApplicationConfiguration config) {
        super(game, preloader, config);
        this.settings = config;
    }

    @Override public Preferences getPreferences(String name) {
        if (stores == null) stores = new BrowserStores(Storage.getLocalStorage(), settings);
        return stores.open(name);
    }
}
