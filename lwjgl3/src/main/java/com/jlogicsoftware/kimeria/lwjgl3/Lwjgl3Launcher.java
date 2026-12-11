package com.jlogicsoftware.kimeria.lwjgl3;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Preferences;
import com.jlogicsoftware.kimeria.KimeriaGame;
import com.jlogicsoftware.kimeria.Settings;

public class Lwjgl3Launcher {
    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Edgard in Kimeria");
        // The shield with the sun (D187): the sizes the window, the taskbar and the Alt-Tab list pick from. macOS has no window icon here:
        // its Dock shows the .app's .icns, and a bare process (run from source, the jar) gets it from MacDockIcon (#820).
        config.setWindowListener(MacDockIcon.whenWindowCreated());
        config.setWindowIcon(Files.FileType.Classpath, "icons/icon-16.png", "icons/icon-32.png", "icons/icon-64.png", "icons/icon-128.png", "icons/icon-256.png");
        config.useVsync(true);
        config.setForegroundFPS(60);
        // Fullscreen unless the player opted out in Options. The choice is read straight
        // from the preferences file the game writes, since Gdx.app doesn't exist yet.
        boolean fullscreen = Settings.load(() -> new Lwjgl3Preferences(Settings.PREFS_NAME, ".prefs/"))
            .get(Settings.FULLSCREEN);
        if (fullscreen) {
            config.setFullscreenMode(Lwjgl3ApplicationConfiguration.getDisplayMode());
        } else {
            config.setWindowedMode(Settings.WINDOWED_WIDTH, Settings.WINDOWED_HEIGHT);
        }
        config.setResizable(true);
        boolean developerRun = Boolean.getBoolean("kimeria.debug");
        // D164: losing focus pauses the game, as minimizing does. Not in a developer run, where code is edited beside the game.
        config.setPauseWhenLostFocus(!developerRun);
        KimeriaGame game = new KimeriaGame(false, developerRun || KimeriaGame.TESTER_TOOLS);
        // The Lwjgl3 audio config (sources, buffer size/count) is left at its defaults: buffer size and count only apply to
        // AudioDevice streaming, not to Sound, whose latency is the output device's wake-up time (#316).
        game.setAudioKeepAlive(!Boolean.getBoolean("kimeria.nokeepalive"));
        new Lwjgl3Application(game, config);
    }
}
