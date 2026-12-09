package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.input.GamepadInput;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Msg;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.MetricsFont;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import com.jlogicsoftware.kimeria.ui.BookCover;
import com.jlogicsoftware.kimeria.ui.BookPage;
import com.jlogicsoftware.kimeria.ui.ControlsView;
import com.jlogicsoftware.kimeria.ui.FontSizes;
import com.jlogicsoftware.kimeria.ui.HealerDialogueView;
import com.jlogicsoftware.kimeria.ui.Hud;
import com.jlogicsoftware.kimeria.ui.Menu;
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

    private static final int RECORDED_DRAWS = 256;

    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private KimeriaGame game;
    private int hints;
    private float hintRequestedTop, buttonsEnd, labelTop;
    /** The level and room label the frame drew, or null. */
    private String label;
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
            @Override public void hint(String text, float centerX, float yFromTop, Color color) { hints++; hintRequestedTop = yFromTop; super.hint(text, centerX, yFromTop, color); }
            @Override public void topCenter(String text, float centerX, float yFromTop) { label = text; labelTop = yFromTop; super.topCenter(text, centerX, yFromTop); }
            @Override public void buttons(Batch b, Menu menu, float centerX, float startY, Vector2 mouse, boolean clicked, boolean confirm, boolean back,
                                          Runnable onHover, Runnable onActivate) {
                buttonsEnd = startY + Overlay.buttonsHeight(menu);
                super.buttons(b, menu, centerX, startY, mouse, clicked, confirm, back, onHover, onActivate);
            }
        };
        set("assets", harness.assets());
        set("overlay", overlay);
        set("healerView", new HealerDialogueView(harness.assets()));
        set("controlsView", new ControlsView(harness.assets(), overlay));
        set("arms", new KimeriaArms(harness.assets()));
        set("bookPage", new BookPage(harness.assets()));
        set("bookCover", new BookCover(harness.assets()));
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
        label = null;
        overlay.beginFrame();
        game.renderOverlay(batch, true);
        return hints;
    }

    /** Draws of the whole open book (or the closed one) in one UI-pass frame of {@code screen}. */
    private int booksDrawn(String screen, int width, int height) throws Exception {
        setState(screen);
        NoopBatch recording = new NoopBatch();
        recording.record(RECORDED_DRAWS);
        overlay.beginFrame();
        game.renderOverlay(recording, true);
        int books = 0;
        for (int i = 0; i < recording.drawnCount(); i++)
            if (recording.drawnWidth(i) == width && recording.drawnHeight(i) == height) books++;
        return books;
    }

    /**
     * #903 with #905: while a video mode filters the scene, the book is the picture behind the menu and is drawn there, so the UI
     * pass writes its rows on it without drawing it a second time (which would cover the filtered one).
     */
    @Test void aBookTheVideoModeTookIntoTheSceneIsNotDrawnAgain() throws Exception {
        configure(false, false);
        for (boolean inScene : new boolean[]{false, true}) {
            set("bookInScene", inScene);
            int once = inScene ? 0 : 1;
            assertEquals(once, booksDrawn("MAIN_MENU", 640, 360), "open book, in the scene " + inScene);
            assertEquals(once, booksDrawn("VIDEO", 640, 360), "video page, in the scene " + inScene);
            assertEquals(once, booksDrawn("WEB_START", BookCover.WIDTH, BookCover.HEIGHT), "cover, in the scene " + inScene);
        }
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

    /**
     * #902: the pause menu is drawn over the level, so the level and room label (D208, bottom centre, {@link Hud#ROOM_LABEL_TOP}) and the menus' key
     * list share the band at the bottom of the 640 x 360 picture. The picture is laid out in logical units at every scale and in every touch layout
     * (portrait and landscape only change the strip and the controls drawn outside play), so one measurement covers them: the key list is shown with
     * a keyboard, a pad, or a pad on touch. Measured for the key list of every language: each is one line today, so a text twice as long stands in for one
     * that wraps. The level is a real one and the label is the one the frame draws, so the test fails if the key list stops following it.
     */
    @Test void theKeyListAndTheRoomLabelNeverShareABandInThePauseMenu() throws Exception {
        float lineHeight = new MetricsFont(FontSizes.LABEL).getLineHeight();
        set("level", harness.roomOf("forest-0", 0));
        for (boolean[] devices : new boolean[][]{{false, false}, {true, true}, {false, true}}) {
            configure(devices[0], devices[1]);
            for (Language language : Language.values()) {
                set("language", language);
                assertEquals(1, drawn("PAUSED"), language + ": the key list is drawn");
                assertNotNull(label, language + ": the room label is drawn");
                float height = overlay.hintHeight(Msg.MENU_HINT.t(language), 320f);
                float top = Overlay.hintTop(hintRequestedTop, height, 360f), bottom = top + height;
                String where = language + " touch=" + devices[0] + " pad=" + devices[1] + ": key list [" + top + ", " + bottom + "] label [" + labelTop + ", " + (labelTop + lineHeight) + "]";
                assertTrue(bottom <= labelTop - 1, where + " must end above the label");
                assertTrue(top > buttonsEnd, where + " must start under the pause buttons that end at " + buttonsEnd);
                String keys = Msg.MENU_HINT.t(language);
                float wrapped = overlay.hintHeight(keys + " " + keys, 320f);
                assertTrue(wrapped > height, language + ": the doubled key list wraps");
                assertTrue(KimeriaGame.menuHintBottom(true) - wrapped > buttonsEnd, language + ": two lines would still start under the buttons");
            }
        }
    }

    @Test void withoutTheLabelTheKeyListStaysWhereItWas() throws Exception {
        configure(false, false);
        for (Language language : Language.values()) {
            set("language", language);
            assertEquals(1, drawn("PAUSED"));
            assertNull(label, language + ": no level, no label");
            float height = overlay.hintHeight(Msg.MENU_HINT.t(language), 320f);
            assertEquals(360f - Overlay.HINT_BOTTOM_MARGIN, Overlay.hintTop(hintRequestedTop, height, 360f) + height, 1e-3f, language + ": it still ends 12 px above the bottom edge");
        }
    }
}
