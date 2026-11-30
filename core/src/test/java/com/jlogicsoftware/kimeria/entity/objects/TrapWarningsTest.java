package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.Settings;
import com.jlogicsoftware.kimeria.TrapWarnings;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TrapWarningsTest {
    @TempDir Path directory;

    private Preferences preferences() {
        return new HeadlessPreferences(new FileHandle(directory.resolve("settings.xml").toFile()));
    }

    /**
     * The one place the literal warning values are pinned. They are to be tuned in play, so changing them is a deliberate
     * decision recorded in docs/DECISIONS.md (D7, #300, D170): edit this test with the constant.
     * Every other test derives its expectation from {@link TrapWarnings} or testsupport.ExpectedWarnings.
     */
    @Test
    void theSharedWarningValuesArePinnedHere() {
        assertEquals(0.4f, TrapWarnings.DEFAULT_WARNING_SECONDS, 0f);
        assertEquals(0.5f, TrapWarnings.FALLING_PLATFORM_SECONDS, 0f);
        assertEquals(0.25f, TrapWarnings.BITE_WARNING_SECONDS, 0f);
        assertEquals(0.5f, TrapWarnings.BOSS_ROCKS_WARNING_SECONDS, 0f);
        assertEquals(0.35f, TrapWarnings.BOSS_ROOTS_WARNING_SECONDS, 0f);
        assertEquals(0.45f, TrapWarnings.BOSS_BLOW_WARNING_SECONDS, 0f);
        assertEquals(0.25f, TrapWarnings.WOLF_READ_SECONDS, 0f, "the wolf's tells were not halved (D170)");
        assertEquals(0.25f, TrapWarnings.WOLF_POUNCE_SECONDS, 0f);
        assertEquals(0.1f, TrapWarnings.WOLF_FLINCH_SECONDS, 0f);
        assertEquals(2f, TrapWarnings.longestDuration(1f), 0f, "assist multiplier");
        assertEquals(0.8f, TrapWarnings.longestDuration(TrapWarnings.DEFAULT_WARNING_SECONDS), 1e-6f);
    }

    @Test
    void absentSettingKeepsTheStandardWarning() {
        TrapWarnings warnings = new TrapWarnings();
        warnings.load(new Settings(preferences()));
        assertFalse(warnings.longer());
        assertEquals(0.5f, warnings.duration(TrapWarnings.FALLING_PLATFORM_SECONDS));
    }

    @Test
    void assistPersistsAcrossLaunchesAndCanBeTurnedOffWithoutChangingOtherSettings() {
        Preferences prefs = preferences();
        prefs.putBoolean(Settings.KEY_LEFT_HANDED, true);
        TrapWarnings warnings = new TrapWarnings();
        warnings.load(new Settings(prefs));
        warnings.toggle(new Settings(prefs));

        TrapWarnings relaunched = new TrapWarnings();
        relaunched.load(new Settings(preferences()));
        assertTrue(relaunched.longer());
        assertEquals(2f, relaunched.duration(1f));
        assertEquals(4f, relaunched.duration(2f));
        relaunched.toggle(new Settings(preferences()));

        TrapWarnings afterDisable = new TrapWarnings();
        afterDisable.load(new Settings(preferences()));
        assertFalse(afterDisable.longer());
        assertEquals(2f, afterDisable.duration(2f));
        assertTrue(preferences().getBoolean(Settings.KEY_LEFT_HANDED));
    }

    @Test
    void platformsUseTheSharedWarningAndRepeatedContactDoesNotRestartIt() {
        TrapWarnings warnings = new TrapWarnings();
        FallingPlatform normal = platform(warnings);
        warnings.toggle(new Settings(preferences()));
        FallingPlatform assisted = platform(warnings);
        assisted.collideWithActor();
        normal.update(0.5f);
        assisted.update(0.5f);
        assisted.collideWithActor();
        normal.update(0.25f);
        assisted.update(0.25f);
        assertTrue(normal.getY() > 100f);
        assertEquals(100f, assisted.getY());
        assisted.update(0.25f);
        assisted.update(0.1f);
        assertTrue(assisted.getY() > 100f);
    }

    private FallingPlatform platform(TrapWarnings warnings) {
        // Frame regions without textures let the real platform update run without OpenGL.
        Assets assets = new Assets() {
            @Override
            public TextureRegion region(String path, float x, float y, float w, float h) {
                return new TextureRegion();
            }
        };
        FallingPlatform platform = new FallingPlatform(assets, 0f, 100f, 32f, 10f,
            object -> {}, warnings);
        platform.collideWithActor();
        return platform;
    }
}
