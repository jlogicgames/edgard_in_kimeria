package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.files.FileHandle;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * D205 (#854): how the game keeps the side trip in the level save. The mark is written when the hero goes into a side room, dropped when he comes out, read by Continue,
 * and dropped by Restart Level. (A shipped map has no side room yet, so what a Continue does to the level itself is {@code DecoyTripTest}'s, on the fixture.)
 */
class KimeriaGameSideTripTest {
    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private KimeriaGame game;
    private SavedProgress progress;

    private void set(String name, Object value) throws Exception { Field f = KimeriaGame.class.getDeclaredField(name); f.setAccessible(true); f.set(game, value); }
    private Object get(String name) throws Exception { Field f = KimeriaGame.class.getDeclaredField(name); f.setAccessible(true); return f.get(game); }
    private void call(String name) throws Exception { Method m = KimeriaGame.class.getDeclaredMethod(name); m.setAccessible(true); m.invoke(game); }

    @BeforeEach void setUp() throws Exception {
        harness.setUp();
        game = new KimeriaGame(false);
        progress = new SavedProgress(new HeadlessPreferences(new FileHandle(directory.resolve("save.xml").toFile())), KimeriaGame.levelNames().size());
        set("assets", harness.assets());
        set("playSounds", false);
        set("savedProgress", progress);
        call("buildMenus"); // the pause menu Restart Level resets
    }

    @AfterEach void restore() { harness.restoreGlobals(); }

    @Test void enteringASideRoomWritesTheMarkAndComingOutDropsIt() throws Exception {
        progress.save(1);
        set("currentLevelIndex", 1);
        game.sideTripChanged("cellar");
        assertEquals("cellar", progress.sideTrip());
        game.sideTripChanged("");
        assertEquals("", progress.sideTrip());
        assertTrue(progress.exists(), "dropping the mark keeps the save");
        assertEquals(1, progress.nextLevelIndex());
    }

    @Test void continueTakesTheMarkOfTheSavedLevelAndNothingElse() throws Exception {
        progress.save(1);
        progress.setSideTrip(1, "cellar");
        call("continueGame");
        assertEquals("cellar", get("continueSide"));
        assertEquals(1, get("currentLevelIndex"));
        set("continueSide", "");
        progress.setSideTrip(0, "cellar"); // another level's mark is stale
        call("continueGame");
        assertEquals("", get("continueSide"));
        progress.clearSideTrip();
        call("continueGame");
        assertEquals("", get("continueSide"), "an old save, or none: the level starts at its first room");
    }

    @Test void restartLevelAndANewGameDropTheMarkAndTheLandingAlike() throws Exception {
        progress.save(1);
        progress.setSideTrip(1, "cellar");
        set("continueSide", "cellar");
        call("restartLevel");
        assertEquals("", get("continueSide"));
        assertEquals("", progress.sideTrip(), "Restart Level starts the level over outside every side room");
        progress.setSideTrip(1, "cellar");
        set("continueSide", "cellar");
        Method start = KimeriaGame.class.getDeclaredMethod("startGame", Class.forName("com.jlogicsoftware.kimeria.KimeriaGame$StartData"));
        start.setAccessible(true);
        var ctor = Class.forName("com.jlogicsoftware.kimeria.KimeriaGame$StartData").getDeclaredConstructors()[0];
        ctor.setAccessible(true);
        start.invoke(game, ctor.newInstance(0, 0, true));
        assertEquals("", get("continueSide"), "a new run never opens in a side trip");
    }
}
