package com.jlogicsoftware.kimeria.web;

import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.github.xpenatan.gdx.teavm.backends.web.WebApplicationConfiguration;
import com.github.xpenatan.gdx.teavm.backends.web.WebPreferences;
import com.jlogicsoftware.kimeria.ChapterSeam;
import com.jlogicsoftware.kimeria.RoomSave;
import com.jlogicsoftware.kimeria.SavedProgress;
import com.jlogicsoftware.kimeria.Settings;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** The web build's preferences (#977), the real classes on the JVM over a storage that behaves like the browser's. */
class BrowserPreferencesTest {
    /** As players' browsers hold them: written out, so that a change of the prefix fails here and not in their saves. */
    private static final String PREFIX = "pref:app:edgard-in-kimeria:";
    private static final String NAME = "app:edgard-in-kimeria";

    private final MemoryStorage browser = new MemoryStorage();

    /** What a page load opens. */
    private Preferences page() { return new BrowserStores(browser, new WebApplicationConfiguration()).open(Settings.PREFS_NAME); }

    /** The same storage read by the backend alone. */
    private Map<String, ?> stored() { return new WebPreferences(browser, NAME, false).get(); }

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

    @Test void aPlayersSaveIsReadAndWrittenUnderTheSameNames() {
        browser.setItem(PREFIX + Settings.KEY_NEXT_LEVEL + "i", "2");
        Preferences preferences = page();
        assertEquals(2, preferences.getInteger(Settings.KEY_NEXT_LEVEL));
        preferences.putInteger(Settings.KEY_NEXT_LEVEL, 3);
        preferences.flush();
        assertEquals(Map.of(PREFIX + Settings.KEY_NEXT_LEVEL + "i", "3"), browser.items);
    }

    @Test void oneInstanceServesAName() {
        BrowserStores stores = new BrowserStores(browser, new WebApplicationConfiguration());
        assertSame(stores.open(Settings.PREFS_NAME), stores.open(Settings.PREFS_NAME));
        assertNotSame(stores.open(Settings.PREFS_NAME), stores.open("another"));
    }

    @Test void severalRemovedKeysAllLeaveTheBrowserAndTheRestStays() {
        seed();
        Preferences preferences = page();
        removeRun(preferences);
        preferences.putInteger(Settings.KEY_NEXT_LEVEL, 3);
        preferences.flush();
        assertEquals(Map.of("elsewhere", "kept", "pref:app:another-game:next-leveli", "4",
            PREFIX + Settings.KEY_LEFT_HANDED + "b", "true", PREFIX + Settings.KEY_NEXT_LEVEL + "i", "3"), browser.items);
    }

    @Test void clearingLeavesNothingOfTheGames() {
        seed();
        Preferences preferences = page();
        preferences.clear();
        preferences.flush();
        assertEquals(Map.of("elsewhere", "kept", "pref:app:another-game:next-leveli", "4"), browser.items);
    }

    @Test void newGameAfterARunLeavesOnlyTheOptions() {
        Preferences preferences = page();
        preferences.putBoolean(Settings.KEY_LEFT_HANDED, true);
        SavedProgress progress = new SavedProgress(preferences, 5);
        progress.save(3, 7, 1, RoomSave.levelStart("forest-3", 2, 3, List.of()));
        progress.setSideTrip(3, "forest-fork-den");
        progress.setFirstDeathTold(true);
        progress.setWitchTaleTold(true);
        progress.setFireTaleTold(true);
        for (ChapterSeam seam : ChapterSeam.ALL) progress.setChapterTold(seam, true);
        new SavedProgress(page(), 5).clear();
        assertEquals(Map.of(Settings.KEY_LEFT_HANDED, true), stored());
    }

    @Test void leavingACaveTakesItsMarkOutOfTheBrowser() {
        SavedProgress progress = new SavedProgress(page(), 5);
        progress.save(2, 0, 0, RoomSave.levelStart("forest-2", 0, 3, List.of()));
        progress.setSideTrip(2, "forest-burrow-cave");
        new SavedProgress(page(), 5).clearSideTrip();
        assertEquals("", new SavedProgress(page(), 5).sideTrip());
    }

    /**
     * A write cut off at any point (storage full or refused, the page closed) leaves exactly what the backend alone would leave,
     * with a removal pending or without one.
     */
    @Test void aFailedWriteCostsNoMoreThanTheBackendsOwn() {
        for (boolean removing : new boolean[] {false, true}) {
            for (int writes = 0; writes < 9; writes++) {
                assertEquals(afterCutOff(false, removing, writes), afterCutOff(true, removing, writes), "after " + writes + " writes, removing " + removing);
            }
        }
    }

    private Map<String, String> afterCutOff(boolean repaired, boolean removing, int writes) {
        browser.items.clear();
        browser.writesLeft = -1;
        seed();
        Preferences preferences = repaired ? page() : new WebPreferences(browser, NAME, false);
        if (removing) preferences.remove("run0");
        browser.writesLeft = writes;
        try {
            preferences.flush();
        } catch (GdxRuntimeException expected) {
            // the backend's report of the refused write
        }
        return new LinkedHashMap<>(browser.items);
    }

    /** A removal whose write failed is carried out by the next one that succeeds. */
    @Test void aRemovalOutlivesAFailedWrite() {
        seed();
        Preferences preferences = page();
        removeRun(preferences);
        browser.writesLeft = 0;
        assertThrows(GdxRuntimeException.class, preferences::flush);
        browser.writesLeft = -1;
        preferences.flush();
        assertEquals(Map.of(Settings.KEY_LEFT_HANDED, true), stored());
    }

    /** A tab opened before the other one saved changes an option: the repair deletes nothing that this tab did not remove. */
    @Test void anOlderTabRemovesOnlyWhatItRemovedItself() {
        Preferences older = page();
        older.putBoolean(Settings.KEY_LEFT_HANDED, true);
        older.flush();
        seed();
        Map<String, String> before = new LinkedHashMap<>(browser.items);
        older.putBoolean(Settings.KEY_LEFT_HANDED, false);
        older.flush();
        Map<String, String> repaired = new LinkedHashMap<>(browser.items);
        browser.items.clear();
        browser.items.putAll(before);
        Preferences backend = new WebPreferences(browser, NAME, false);
        for (String key : List.copyOf(backend.get().keySet())) if (!Settings.KEY_LEFT_HANDED.equals(key)) backend.remove(key);
        backend.putBoolean(Settings.KEY_LEFT_HANDED, false);
        backend.flush();
        assertEquals(browser.items, repaired);
    }

    /** Why the repair is there. When this fails, the backend removes all it should and {@link BrowserPreferences} can go. */
    @Test void theBackendsOwnFlushSkipsKeys() {
        seed();
        Preferences preferences = new WebPreferences(browser, NAME, false);
        removeRun(preferences);
        preferences.flush();
        assertTrue(stored().size() > 1, "the backend's flush no longer skips keys");
    }
}
