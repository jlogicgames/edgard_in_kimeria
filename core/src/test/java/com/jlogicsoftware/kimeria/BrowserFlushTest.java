package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Preferences;
import com.github.xpenatan.gdx.teavm.backends.web.WebPreferences;
import org.junit.jupiter.api.Test;
import org.teavm.jso.browser.Storage;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Removed values leave the browser (#977): {@link BrowserFlush} around the web backend's real {@code WebPreferences}, on a storage that
 * answers like {@code localStorage}, where removing a key moves the ones after it.
 */
class BrowserFlushTest {
    private static final String NAME = "app:" + Settings.PREFS_NAME;
    private static final String PREFIX = BrowserFlush.prefix(NAME);

    private static final class Browser extends Storage {
        final Map<String, String> items = new LinkedHashMap<>();
        @Override public int getLength() { return items.size(); }
        @Override public String key(int index) { return index < items.size() ? new ArrayList<>(items.keySet()).get(index) : null; }
        @Override public String getItem(String key) { return items.get(key); }
        @Override public void setItem(String key, String value) { items.put(key, value); }
        @Override public void removeItem(String key) { items.remove(key); }
        @Override public void clear() { items.clear(); }
    }

    private final Browser browser = new Browser();

    /** What a page load reads. */
    private Preferences reload() { return new WebPreferences(browser, NAME, false); }

    /** The same with the web build's flush: {@code BrowserPreferences} in the web module adds this one call. */
    private Preferences repaired() {
        Preferences backend = reload();
        BrowserFlush.Keys keys = new BrowserFlush.Keys() {
            @Override public int length() { return browser.getLength(); }
            @Override public String key(int index) { return browser.key(index); }
            @Override public void remove(String key) { browser.removeItem(key); }
        };
        return (Preferences) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {Preferences.class}, (proxy, method, arguments) -> {
            if ("flush".equals(method.getName())) {
                BrowserFlush.flush(keys, PREFIX, backend::flush);
                return null;
            }
            Object result = method.invoke(backend, arguments);
            return result == backend ? proxy : result;
        });
    }

    /** Six values of a run, the cave's mark, one option, and what is not the game's: other pages of the same origin. */
    private void seed() {
        browser.setItem("elsewhere", "kept");
        for (int i = 0; i < 6; i++) browser.setItem(PREFIX + "run" + i + "i", String.valueOf(i));
        browser.setItem(PREFIX + Settings.KEY_SIDE_TRIP + "s", "2:forest-burrow-cave");
        browser.setItem(PREFIX + Settings.KEY_LEFT_HANDED + "b", "true");
        browser.setItem("pref:app:another-game:next-leveli", "4");
    }

    private static void removeRun(Preferences preferences) {
        for (int i = 0; i < 6; i++) preferences.remove("run" + i);
        preferences.remove(Settings.KEY_SIDE_TRIP);
    }

    @Test void severalRemovedKeysAllLeaveTheBrowserAndTheRestStays() {
        seed();
        Preferences preferences = repaired();
        removeRun(preferences);
        preferences.putInteger(Settings.KEY_NEXT_LEVEL, 3);
        preferences.flush();
        assertEquals(Map.of("elsewhere", "kept", "pref:app:another-game:next-leveli", "4",
            PREFIX + Settings.KEY_LEFT_HANDED + "b", "true", PREFIX + Settings.KEY_NEXT_LEVEL + "i", "3"), browser.items);
        assertEquals(Map.of(Settings.KEY_LEFT_HANDED, true, Settings.KEY_NEXT_LEVEL, 3), reload().get());
    }

    @Test void newGameAfterARunLeavesOnlyTheOptions() {
        Preferences preferences = repaired();
        preferences.putBoolean(Settings.KEY_LEFT_HANDED, true);
        SavedProgress progress = new SavedProgress(preferences, 5);
        progress.save(3, 7, 1, RoomSave.levelStart("forest-3", 2, 3, List.of()));
        progress.setSideTrip(3, "forest-fork-den");
        progress.setFirstDeathTold(true);
        progress.setWitchTaleTold(true);
        progress.setFireTaleTold(true);
        progress.setForestChapterTold(true);
        new SavedProgress(repaired(), 5).clear();
        assertEquals(Map.of(Settings.KEY_LEFT_HANDED, true), reload().get());
    }

    @Test void leavingACaveTakesItsMarkOutOfTheBrowser() {
        SavedProgress progress = new SavedProgress(repaired(), 5);
        progress.save(2, 0, 0, RoomSave.levelStart("forest-2", 0, 3, List.of()));
        progress.setSideTrip(2, "forest-burrow-cave");
        new SavedProgress(repaired(), 5).clearSideTrip();
        assertEquals("", new SavedProgress(reload(), 5).sideTrip());
    }

    /** Why the repair is there. When this fails, the backend removes all it should and {@link BrowserFlush} can go. */
    @Test void theBackendsOwnFlushSkipsKeys() {
        seed();
        Preferences preferences = reload();
        removeRun(preferences);
        preferences.flush();
        assertTrue(reload().get().size() > 1, "the backend's flush no longer skips keys");
    }
}
