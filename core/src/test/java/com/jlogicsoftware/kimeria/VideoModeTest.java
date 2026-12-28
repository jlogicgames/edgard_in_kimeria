package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.files.FileHandle;
import com.jlogicsoftware.kimeria.effects.VideoFilter;
import com.jlogicsoftware.kimeria.effects.VideoPalette;
import com.jlogicsoftware.kimeria.effects.VideoText;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.ui.Menu;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The video modes (#905) on the real {@link KimeriaGame}: no mode is on until the player chooses one (the contrast and readability
 * gates measure that default picture), the saved choice comes back, the Video screen's rows step and save it, and the debug keys
 * change the screen without saving anything or reaching what a row saves.
 */
class VideoModeTest {
    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() { harness.setUp(); }

    @AfterEach void restore() {
        VideoFilter.set(VideoPalette.OFF, false, VideoText.OFF);
        harness.restoreGlobals();
    }

    private Preferences preferences() { return new HeadlessPreferences(new FileHandle(directory.resolve("settings.xml").toFile())); }

    private static void call(KimeriaGame game, String name) throws Exception {
        Method method = KimeriaGame.class.getDeclaredMethod(name);
        method.setAccessible(true);
        method.invoke(game);
    }

    /** A game as {@code create} leaves it for the video modes: settings loaded from disk and put on the screen. */
    private KimeriaGame start(boolean debug) throws Exception {
        KimeriaGame game = new KimeriaGame(false, debug);
        Field settings = KimeriaGame.class.getDeclaredField("settings");
        settings.setAccessible(true);
        settings.set(game, new Settings(preferences()));
        call(game, "loadVideoModes");
        return game;
    }

    private static void assertShown(VideoPalette palette, boolean crt, VideoText text) {
        assertEquals(palette, VideoFilter.palette());
        assertEquals(crt, VideoFilter.crt());
        assertEquals(text, VideoFilter.text());
    }

    @Test void noModeIsOnByDefault() throws Exception {
        assertEquals(VideoPalette.OFF, Settings.DEFAULT_VIDEO_PALETTE);
        assertFalse(Settings.DEFAULT_VIDEO_CRT);
        assertEquals(VideoText.OFF, Settings.DEFAULT_VIDEO_TEXT);
        VideoFilter.set(VideoPalette.CGA_1, true, VideoText.FULL); // left over from before: a start must replace it
        KimeriaGame game = start(false);
        assertShown(VideoPalette.OFF, false, VideoText.OFF);
        assertFalse(VideoFilter.active(), "no extra pass on a first start");
        assertFalse(VideoFilter.filtersText());
        assertFalse(game.videoScene());
        assertNull(game.beginVideoUi(0f, 0f), "the UI pass keeps its own shader");
    }

    @Test void aTextTreatmentAloneDrawsNothing() {
        VideoFilter.set(VideoPalette.OFF, false, VideoText.FULL);
        assertFalse(VideoFilter.active());
        assertFalse(VideoFilter.filtersText());
        VideoFilter.set(VideoPalette.OFF, true, VideoText.OFF);
        assertTrue(VideoFilter.active(), "CRT works without a palette");
        assertFalse(VideoFilter.filtersText());
        VideoFilter.set(VideoPalette.CGA_2, false, VideoText.LIGHT);
        assertTrue(VideoFilter.active(), "a palette works without CRT");
        assertTrue(VideoFilter.filtersText());
    }

    @Test void theSavedChoiceComesBackAndEachOptionSavesOnlyItself() throws Exception {
        KimeriaGame game = start(false);
        call(game, "toggleVideoCrt");
        assertShown(VideoPalette.OFF, true, VideoText.OFF);
        assertNull(preferences().get().get(Settings.KEY_VIDEO_PALETTE));
        call(game, "toggleVideoPalette");
        call(game, "toggleVideoText");
        call(game, "toggleVideoText");
        VideoFilter.set(VideoPalette.OFF, false, VideoText.OFF);
        start(false);
        assertShown(VideoPalette.CGA_1, true, VideoText.MEDIUM);
    }

    @Test void theDebugKeysCycleEveryValueAndSaveNothing() throws Exception {
        KimeriaGame game = start(true);
        VideoPalette[] palettes = {VideoPalette.CGA_1, VideoPalette.CGA_2, VideoPalette.CGA_3, VideoPalette.COLOURS_16,
            VideoPalette.ZX_SPECTRUM, VideoPalette.OFF};
        for (VideoPalette expected : palettes) {
            press(game, Input.Keys.F8);
            assertShown(expected, false, VideoText.OFF);
        }
        press(game, Input.Keys.F9);
        assertShown(VideoPalette.OFF, true, VideoText.OFF);
        for (VideoText expected : new VideoText[]{VideoText.LIGHT, VideoText.MEDIUM, VideoText.FULL, VideoText.OFF}) {
            press(game, Input.Keys.F10);
            assertShown(VideoPalette.OFF, true, expected);
        }
        assertTrue(preferences().get().isEmpty(), "a debug key must not overwrite the player's Options");
    }

    @Test void aReleaseBuildIgnoresTheDebugKeys() throws Exception {
        KimeriaGame game = start(false);
        press(game, Input.Keys.F8);
        press(game, Input.Keys.F9);
        press(game, Input.Keys.F10);
        assertShown(VideoPalette.OFF, false, VideoText.OFF);
    }

    private static void set(KimeriaGame game, String name, Object value) throws Exception {
        Field field = KimeriaGame.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(game, value);
    }

    private static Menu menu(KimeriaGame game, String name) throws Exception {
        Field field = KimeriaGame.class.getDeclaredField(name);
        field.setAccessible(true);
        return (Menu) field.get(game);
    }

    private static List<String> labels(Menu menu) { return menu.items.stream().map(item -> item.label.get()).toList(); }

    /** The menus of a browser that has page fullscreen: the one host in these tests with a Display row. */
    private KimeriaGame menus(boolean debug, int[] toggles) throws Exception {
        KimeriaGame game = new KimeriaGame(false, debug, new DisplayControl() {
            @Override public boolean available() { return true; }
            @Override public boolean active() { return toggles[0] % 2 == 1; }
            @Override public void toggle() { toggles[0]++; }
        });
        set(game, "settings", new Settings(preferences()));
        call(game, "loadVideoModes");
        set(game, "savedProgress", new SavedProgress(preferences(), KimeriaGame.levelNames().size()));
        call(game, "buildMenus");
        return game;
    }

    @Test void theVideoScreenHoldsTheMovedDisplayRowAndTheThreeModes() throws Exception {
        int[] toggles = {0};
        KimeriaGame game = menus(false, toggles);
        assertEquals(List.of("Language: English", "Video", "Audio", "Controls", "Accessibility", "Back"),
            labels(menu(game, "optionsMenu")), "Display is not on Options");
        Menu video = menu(game, "videoMenu");
        assertEquals(List.of("Display: Windowed", "Retro colors: Off", "CRT monitor: Off", "Text filter: Off", "Back"), labels(video));
        video.items.get(0).action.run();
        assertEquals(1, toggles[0], "Display does what it did on Options");
        for (int row = 1; row <= 3; row++) video.items.get(row).action.run();
        assertEquals(List.of("Display: Fullscreen", "Retro colors: CGA 1", "CRT monitor: On", "Text filter: Light", "Back"), labels(video));
        Settings saved = new Settings(preferences());
        assertEquals(VideoPalette.CGA_1, saved.get(Settings.VIDEO_PALETTE));
        assertTrue(saved.get(Settings.VIDEO_CRT));
        assertEquals(VideoText.LIGHT, saved.get(Settings.VIDEO_TEXT));
    }

    @Test void aRowStepsTheSavedChoiceAndNotWhatTheDebugKeysShow() throws Exception {
        KimeriaGame game = start(true);
        press(game, Input.Keys.F8);
        press(game, Input.Keys.F8);
        press(game, Input.Keys.F9);
        press(game, Input.Keys.F10);
        press(game, Input.Keys.F10);
        assertShown(VideoPalette.CGA_2, true, VideoText.MEDIUM);
        call(game, "toggleVideoPalette");
        assertShown(VideoPalette.CGA_1, false, VideoText.OFF);
        press(game, Input.Keys.F9);
        call(game, "toggleVideoCrt");
        press(game, Input.Keys.F10);
        press(game, Input.Keys.F10);
        call(game, "toggleVideoText");
        assertShown(VideoPalette.CGA_1, true, VideoText.LIGHT);
        Settings saved = new Settings(preferences());
        assertEquals(VideoPalette.CGA_1, saved.get(Settings.VIDEO_PALETTE));
        assertTrue(saved.get(Settings.VIDEO_CRT));
        assertEquals(VideoText.LIGHT, saved.get(Settings.VIDEO_TEXT));
    }

    @Test void theVideoScreenShowsTheSavedChoiceAndTakesNoDebugKey() throws Exception {
        KimeriaGame game = menus(true, new int[]{0});
        press(game, Input.Keys.F8);
        press(game, Input.Keys.F9);
        press(game, Input.Keys.F10);
        assertShown(VideoPalette.CGA_1, true, VideoText.LIGHT);
        Menu options = menu(game, "optionsMenu");
        options.items.get(labels(options).indexOf("Video")).action.run();
        assertShown(VideoPalette.OFF, false, VideoText.OFF);
        press(game, Input.Keys.F8);
        press(game, Input.Keys.F9);
        press(game, Input.Keys.F10);
        assertShown(VideoPalette.OFF, false, VideoText.OFF);
        assertTrue(preferences().get().isEmpty());
    }

    private void press(KimeriaGame game, int key) throws Exception {
        harness.pressed.clear();
        harness.pressed.add(key);
        call(game, "handleDevHotkeys");
        harness.pressed.clear();
    }
}
