package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.input.GamepadInput;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.MetricsFont;
import com.jlogicsoftware.kimeria.ui.ControlsView;
import com.jlogicsoftware.kimeria.ui.FontSizes;
import com.jlogicsoftware.kimeria.ui.HealerDialogueView;
import com.jlogicsoftware.kimeria.ui.KimeriaArms;
import com.jlogicsoftware.kimeria.ui.Overlay;
import com.jlogicsoftware.kimeria.ui.PlayfieldViewport;
import com.jlogicsoftware.kimeria.ui.TouchControls;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The menus' bottom key list ({@code Msg.MENU_HINT}) is drawn with a keyboard or a gamepad and not on a touch-only device
 * (#767): touch available and no pad connected. Every menu screen goes through the one call in {@code renderOverlay}.
 */
class KimeriaGameMenuHintTest {
    private static final String[] MENU_SCREENS = {"MAIN_MENU", "CONFIRM_NEW_GAME", "ABOUT", "OPTIONS", "VIDEO", "AUDIO", "CONTROLS", "ASSIST", "PAUSED"};

    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private KimeriaGame game;
    private int hints;
    private Overlay overlay;
    private Batch batch;

    private void set(String name, Object value) throws Exception { Field f = KimeriaGame.class.getDeclaredField(name); f.setAccessible(true); f.set(game, value); }

    private void setState(String name) throws Exception {
        Field f = KimeriaGame.class.getDeclaredField("uiState");
        f.setAccessible(true);
        for (Object value : f.getType().getEnumConstants()) if (value.toString().equals(name)) f.set(game, value);
    }

    private void configure(boolean touch, boolean pad) throws Exception {
        PlayfieldViewport viewport = new PlayfieldViewport(640, 360, new OrthographicCamera()) {
            @Override public Vector2 unproject(Vector2 v) { return v; }
        };
        set("uiViewport", viewport);
        set("touchControls", new TouchControls(harness.assets(), game, viewport, 640, 360, touch));
        set("gamepad", new GamepadInput() {
            @Override protected Controller controller() {
                return pad ? (Controller) Proxy.newProxyInstance(Controller.class.getClassLoader(), new Class<?>[]{Controller.class}, (p, m, a) -> null) : null;
            }
        });
    }

    @BeforeEach void setUp() throws Exception {
        harness.setUp();
        harness.font = new MetricsFont(FontSizes.BUTTON);
        game = new KimeriaGame(false);
        overlay = new Overlay(harness.assets(), 640, 360, new KimeriaArms(harness.assets())) {
            @Override public void hint(String text, float centerX, float yFromTop) { hints++; super.hint(text, centerX, yFromTop); }
        };
        set("assets", harness.assets());
        set("overlay", overlay);
        set("healerView", new HealerDialogueView(harness.assets()));
        set("controlsView", new ControlsView(harness.assets(), overlay));
        set("arms", new KimeriaArms(harness.assets()));
        set("introMusic", Proxy.newProxyInstance(Music.class.getClassLoader(), new Class<?>[]{Music.class}, (p, m, args) -> null));
        set("playSounds", false);
        set("savedProgress", new SavedProgress(new HeadlessPreferences(new FileHandle(directory.resolve("save.xml").toFile())), KimeriaGame.levelNames().size()));
        var build = KimeriaGame.class.getDeclaredMethod("buildMenus");
        build.setAccessible(true);
        build.invoke(game);
        batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[]{Batch.class}, (p, m, args) ->
            m.getReturnType() == boolean.class ? (Object) false : m.getReturnType() == int.class ? (Object) 0 : m.getReturnType() == float.class ? (Object) 0f : null);
    }

    @AfterEach void restore() { harness.restoreGlobals(); }

    /** Hints drawn by one frame of {@code screen}. */
    private int drawn(String screen) throws Exception {
        setState(screen);
        hints = 0;
        overlay.beginFrame();
        game.renderOverlay(batch, true);
        return hints;
    }

    @Test void theRuleNamesTheTouchOnlyDevice() {
        assertFalse(KimeriaGame.menuHintShown(true, false), "touch only: no key list");
        assertTrue(KimeriaGame.menuHintShown(false, false), "keyboard: the key list");
        assertTrue(KimeriaGame.menuHintShown(false, true), "keyboard and pad: the key list");
        assertTrue(KimeriaGame.menuHintShown(true, true), "touch with a pad connected: the pad's controls apply");
    }

    @Test void aTouchOnlyDeviceDrawsNoKeyListOnAnyMenu() throws Exception {
        configure(true, false);
        for (String screen : MENU_SCREENS) assertEquals(0, drawn(screen), screen);
    }

    @Test void aKeyboardDeviceDrawsTheKeyListOnEveryMenu() throws Exception {
        configure(false, false);
        for (String screen : MENU_SCREENS) assertEquals(1, drawn(screen), screen);
    }

    @Test void aConnectedPadDrawsTheKeyListEvenWithTouch() throws Exception {
        configure(true, true);
        for (String screen : MENU_SCREENS) assertEquals(1, drawn(screen), screen);
    }
}
