package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.files.FileHandle;
import com.jlogicsoftware.kimeria.effects.VideoPalette;
import com.jlogicsoftware.kimeria.effects.VideoText;
import com.jlogicsoftware.kimeria.localization.Language;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SettingsTest {
    @TempDir Path directory;

    private Preferences preferences() {
        return new HeadlessPreferences(new FileHandle(directory.resolve("settings.xml").toFile()));
    }

    @Test void fiveLanguagesCycleAndSurviveRelaunchWithLegacyNamesUnchanged() {
        assertEquals("ENGLISH", Language.ENGLISH.name());
        assertEquals("UKRAINIAN", Language.UKRAINIAN.name());
        Language next = Language.ENGLISH;
        for (Language expected : Language.values()) {
            assertEquals(expected, next);
            Settings settings = new Settings(preferences());
            settings.set(Settings.LANGUAGE, expected);
            assertEquals(expected, Settings.load(this::preferences).get(Settings.LANGUAGE));
            assertEquals(expected.name(), preferences().getString(Settings.KEY_LANGUAGE));
            next = next.next();
        }
        assertEquals(Language.ENGLISH, next);
    }

    @Test
    void firstLaunchUsesDocumentedDefaults() {
        Settings settings = new Settings(preferences());
        assertEquals(Language.ENGLISH, settings.get(Settings.LANGUAGE));
        assertTrue(settings.get(Settings.FULLSCREEN));
        assertFalse(settings.get(Settings.LEFT_HANDED));
        assertFalse(settings.get(Settings.LONGER_TRAP_WARNINGS));
        assertFalse(settings.get(Settings.INSTANT_TEXT));
        assertTrue(preferences().get().isEmpty());
    }

    @Test
    void instantTextIsOffByDefaultAndRoundTripsAsABoolean() {
        assertEquals("instant-text", Settings.KEY_INSTANT_TEXT);
        Settings settings = new Settings(preferences());
        assertFalse(settings.get(Settings.INSTANT_TEXT));
        settings.set(Settings.INSTANT_TEXT, true);
        assertTrue(preferences().getBoolean(Settings.KEY_INSTANT_TEXT, false));
        assertTrue(Settings.load(this::preferences).get(Settings.INSTANT_TEXT));
        settings.set(Settings.INSTANT_TEXT, false);
        assertFalse(Settings.load(this::preferences).get(Settings.INSTANT_TEXT));
        Preferences broken = preferences();
        broken.putString(Settings.KEY_INSTANT_TEXT, "maybe");
        assertFalse(new Settings(broken).get(Settings.INSTANT_TEXT));
    }

    @Test
    void soundAndMusicAreAtFullLevelByDefaultAndRoundTripIndependently() {
        assertEquals("sound-volume", Settings.KEY_SOUND_VOLUME);
        assertEquals("music-volume", Settings.KEY_MUSIC_VOLUME);
        Settings settings = new Settings(preferences());
        assertEquals(100, settings.get(Settings.SOUND_VOLUME));
        assertEquals(100, settings.get(Settings.MUSIC_VOLUME));
        settings.set(Settings.SOUND_VOLUME, 50);
        assertEquals(50, Settings.load(this::preferences).get(Settings.SOUND_VOLUME));
        assertEquals(100, Settings.load(this::preferences).get(Settings.MUSIC_VOLUME), "Sound does not change Music");
        settings.set(Settings.MUSIC_VOLUME, 20);
        settings.set(Settings.SOUND_VOLUME, 0);
        assertEquals(0, Settings.load(this::preferences).get(Settings.SOUND_VOLUME), "0 is off");
        assertEquals(20, Settings.load(this::preferences).get(Settings.MUSIC_VOLUME));
        assertNull(preferences().get().get(Settings.KEY_SOUND_ENABLED), "the old switches are never written again");
    }

    @Test
    void anUnreadableLevelFallsBackToFull() {
        for (Object bad : new Object[]{"loud", "55", "110", "-10", true}) {
            Preferences broken = preferences();
            if (bad instanceof Boolean flag) broken.putBoolean(Settings.KEY_MUSIC_VOLUME, flag);
            else broken.putString(Settings.KEY_MUSIC_VOLUME, (String) bad);
            assertEquals(100, new Settings(broken).get(Settings.MUSIC_VOLUME), String.valueOf(bad));
        }
        Preferences numeric = preferences();
        numeric.putString(Settings.KEY_MUSIC_VOLUME, "30");
        assertEquals(30, new Settings(numeric).get(Settings.MUSIC_VOLUME), "a backend that returns text reads too");
        numeric.putInteger(Settings.KEY_MUSIC_VOLUME, 40);
        assertEquals(40, new Settings(numeric).get(Settings.MUSIC_VOLUME));
    }

    /** A save from before the levels keeps its choice (#969): Off loads as 0 %, On as 100 %; a level, once chosen, wins over it. */
    @Test
    void aSaveFromBeforeTheLevelsKeepsItsSwitches() {
        assertEquals("sound", Settings.KEY_SOUND_ENABLED);
        assertEquals("music", Settings.KEY_MUSIC);
        Preferences old = preferences();
        old.putBoolean(Settings.KEY_SOUND_ENABLED, false);
        old.putBoolean(Settings.KEY_MUSIC, true);
        Settings settings = new Settings(old);
        assertEquals(0, settings.get(Settings.SOUND_VOLUME));
        assertEquals(100, settings.get(Settings.MUSIC_VOLUME));
        Preferences strings = preferences();
        strings.putString(Settings.KEY_SOUND_ENABLED, "false"); // the desktop backend may hand text back
        strings.putString(Settings.KEY_MUSIC, "maybe");
        assertEquals(0, new Settings(strings).get(Settings.SOUND_VOLUME));
        assertEquals(100, new Settings(strings).get(Settings.MUSIC_VOLUME), "an unreadable old value falls back to full");
        settings.set(Settings.SOUND_VOLUME, 30);
        assertEquals(30, new Settings(old).get(Settings.SOUND_VOLUME), "the new key wins over the old switch");
    }

    @Test
    void videoModesAreOffByDefaultAndRoundTripEveryValue() {
        assertEquals("video-palette", Settings.KEY_VIDEO_PALETTE);
        assertEquals("video-crt", Settings.KEY_VIDEO_CRT);
        assertEquals("video-text", Settings.KEY_VIDEO_TEXT);
        Settings settings = new Settings(preferences());
        assertEquals(VideoPalette.OFF, settings.get(Settings.VIDEO_PALETTE));
        assertFalse(settings.get(Settings.VIDEO_CRT));
        assertEquals(VideoText.OFF, settings.get(Settings.VIDEO_TEXT));
        assertTrue(preferences().get().isEmpty(), "reading the defaults must not save them");
        for (VideoPalette palette : VideoPalette.values()) {
            settings.set(Settings.VIDEO_PALETTE, palette);
            assertEquals(palette.name(), preferences().getString(Settings.KEY_VIDEO_PALETTE));
            assertEquals(palette, Settings.load(this::preferences).get(Settings.VIDEO_PALETTE));
        }
        for (boolean crt : new boolean[]{true, false}) {
            settings.set(Settings.VIDEO_CRT, crt);
            assertEquals(crt, Settings.load(this::preferences).get(Settings.VIDEO_CRT));
        }
        for (VideoText text : VideoText.values()) {
            settings.set(Settings.VIDEO_TEXT, text);
            assertEquals(text.name(), preferences().getString(Settings.KEY_VIDEO_TEXT));
            assertEquals(text, Settings.load(this::preferences).get(Settings.VIDEO_TEXT));
        }
        Preferences broken = preferences();
        broken.putString(Settings.KEY_VIDEO_PALETTE, "VGA");
        broken.putString(Settings.KEY_VIDEO_CRT, "maybe");
        broken.putInteger(Settings.KEY_VIDEO_TEXT, 3);
        Settings read = new Settings(broken);
        assertEquals(VideoPalette.OFF, read.get(Settings.VIDEO_PALETTE));
        assertFalse(read.get(Settings.VIDEO_CRT));
        assertEquals(VideoText.OFF, read.get(Settings.VIDEO_TEXT));
    }

    @Test
    void allOptionsSurviveRelaunchAndKeepProgress() {
        Preferences prefs = preferences();
        new SavedProgress(prefs, 2).save(1);
        Settings settings = new Settings(prefs);
        settings.set(Settings.LANGUAGE, Language.ENGLISH.next());
        settings.set(Settings.FULLSCREEN, false);
        settings.set(Settings.LEFT_HANDED, true);
        settings.set(Settings.LONGER_TRAP_WARNINGS, true);

        Settings relaunched = Settings.load(this::preferences);
        assertEquals(Language.ENGLISH.next(), relaunched.get(Settings.LANGUAGE));
        assertEquals(Language.ENGLISH.next().name(), preferences().getString(Settings.KEY_LANGUAGE));
        assertFalse(relaunched.get(Settings.FULLSCREEN));
        assertTrue(relaunched.get(Settings.LEFT_HANDED));
        assertTrue(relaunched.get(Settings.LONGER_TRAP_WARNINGS));
        SavedProgress progress = new SavedProgress(preferences(), 2);
        assertEquals(1, progress.nextLevelIndex());
        progress.clear();
        assertEquals(Language.ENGLISH.next(), new Settings(preferences()).get(Settings.LANGUAGE));
    }

    @Test
    void invalidValuesFallBackIndependentlyAndCanBeReplaced() {
        Preferences prefs = preferences();
        prefs.putString(Settings.KEY_LANGUAGE, "REMOVED_LANGUAGE");
        prefs.putString(Settings.KEY_FULLSCREEN, "not-a-boolean");
        prefs.putInteger(Settings.KEY_LEFT_HANDED, 3);
        prefs.putBoolean(Settings.KEY_LONGER_TRAP_WARNINGS, true);
        Settings settings = new Settings(prefs);
        assertEquals(Language.ENGLISH, settings.get(Settings.LANGUAGE));
        assertTrue(settings.get(Settings.FULLSCREEN));
        assertFalse(settings.get(Settings.LEFT_HANDED));
        assertTrue(settings.get(Settings.LONGER_TRAP_WARNINGS));
        settings.set(Settings.LANGUAGE, Language.ENGLISH.next());
        assertEquals(Language.ENGLISH.next(), new Settings(preferences()).get(Settings.LANGUAGE));
    }

    @Test
    void corruptFileDoesNotPreventStartupOrLaterChanges() throws Exception {
        Files.writeString(directory.resolve("settings.xml"), "not valid XML");
        Settings settings = Settings.load(this::preferences);
        assertEquals(Language.ENGLISH, settings.get(Settings.LANGUAGE));
        assertTrue(settings.get(Settings.FULLSCREEN));
        settings.set(Settings.LANGUAGE, Language.ENGLISH.next());
        assertEquals(Language.ENGLISH.next(), new Settings(preferences()).get(Settings.LANGUAGE));
    }

    @Test
    void storageAcquisitionReadAndWriteFailuresDoNotCrashSettings() {
        Settings unavailable = Settings.load(() -> { throw new IllegalStateException("unavailable"); });
        unavailable.set(Settings.LEFT_HANDED, true);
        assertTrue(unavailable.get(Settings.LEFT_HANDED));
        assertFalse(new SavedProgress(unavailable.preferences(), 2).exists());

        Preferences failing = (Preferences) Proxy.newProxyInstance(Preferences.class.getClassLoader(),
            new Class<?>[]{Preferences.class}, (proxy, method, args) -> {
                throw new IllegalStateException("storage blocked");
            });
        Settings unreadable = new Settings(failing);
        assertEquals(Language.ENGLISH, unreadable.get(Settings.LANGUAGE));
        assertDoesNotThrow(() -> unreadable.set(Settings.LANGUAGE, Language.ENGLISH.next()));
        assertEquals(Language.ENGLISH.next(), unreadable.get(Settings.LANGUAGE));
        assertFalse(new SavedProgress(unreadable.preferences(), 2).exists());

        for (String failedMethod : new String[]{"put", "flush"}) {
            Preferences unwritable = (Preferences) Proxy.newProxyInstance(Preferences.class.getClassLoader(),
                new Class<?>[]{Preferences.class}, (proxy, method, args) -> {
                    if (method.getName().equals("get")) return Map.of();
                    if (method.getName().equals(failedMethod)) throw new IllegalStateException("disk full");
                    return proxy;
                });
            Settings settings = new Settings(unwritable);
            assertDoesNotThrow(() -> settings.set(Settings.LEFT_HANDED, true));
            assertTrue(settings.get(Settings.LEFT_HANDED));
        }
    }

    @Test
    void typedWebValuesAndDesktopStringsHaveTheSameMeaning() {
        for (Object value : new Object[]{true, "true", false, "false"}) {
            Preferences backend = (Preferences) Proxy.newProxyInstance(Preferences.class.getClassLoader(),
                new Class<?>[]{Preferences.class}, (proxy, method, args) -> {
                    if (method.getName().equals("get")) return Map.of(Settings.KEY_FULLSCREEN, value);
                    throw new AssertionError("Settings should load just one snapshot");
                });
            Settings settings = new Settings(backend);
            assertEquals(Boolean.parseBoolean(value.toString()), settings.get(Settings.FULLSCREEN));
            assertEquals(Boolean.parseBoolean(value.toString()), settings.get(Settings.FULLSCREEN));
        }
    }

    @Test
    void screenShakeIsOnByDefaultOnDesktop() {
        Settings settings = new Settings(preferences());
        assertTrue(settings.get(Settings.SCREEN_SHAKE));
        assertTrue(settings.get(Settings.SCREEN_SHAKE, !false)); // the desktop passes prefersReducedMotion = false
        assertEquals("screen-shake", Settings.KEY_SCREEN_SHAKE);
    }

    @Test
    void aReducedMotionPlatformTurnsTheDefaultOffButASavedChoiceAlwaysWins() {
        boolean reducedMotion = true;
        Settings fresh = new Settings(preferences());
        assertFalse(fresh.get(Settings.SCREEN_SHAKE, !reducedMotion));
        assertTrue(preferences().get().isEmpty(), "reading the platform default must not save it");
        fresh.set(Settings.SCREEN_SHAKE, true); // the player turned it on despite the browser preference
        assertTrue(Settings.load(this::preferences).get(Settings.SCREEN_SHAKE, !reducedMotion));
        fresh.set(Settings.SCREEN_SHAKE, false); // and off on a platform that has no preference
        assertFalse(Settings.load(this::preferences).get(Settings.SCREEN_SHAKE, !false));
        // An unreadable saved value falls back to the platform default, not to a guess.
        Preferences broken = preferences();
        broken.putString(Settings.KEY_SCREEN_SHAKE, "maybe");
        assertFalse(new Settings(broken).get(Settings.SCREEN_SHAKE, !reducedMotion));
        assertTrue(new Settings(broken).get(Settings.SCREEN_SHAKE, !false));
    }

    @Test
    void screenShakeRoundTripsAsABoolean() {
        Settings settings = new Settings(preferences());
        settings.set(Settings.SCREEN_SHAKE, false);
        assertFalse(preferences().getBoolean(Settings.KEY_SCREEN_SHAKE, true));
        assertFalse(Settings.load(this::preferences).get(Settings.SCREEN_SHAKE));
        settings.set(Settings.SCREEN_SHAKE, true);
        assertTrue(Settings.load(this::preferences).get(Settings.SCREEN_SHAKE));
    }
}
