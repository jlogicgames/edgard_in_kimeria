package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.mock.graphics.MockGraphics;
import com.badlogic.gdx.backends.headless.mock.input.MockInput;
import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.input.GamepadInput;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Msg;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.MetricsFont;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import com.jlogicsoftware.kimeria.ui.BookPage;
import com.jlogicsoftware.kimeria.ui.KimeriaArms;
import com.jlogicsoftware.kimeria.ui.Menu;
import com.jlogicsoftware.kimeria.ui.Overlay;
import com.jlogicsoftware.kimeria.ui.PlayfieldViewport;
import com.jlogicsoftware.kimeria.ui.TouchControls;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * D217 (the author, 2026-12-10): the words of a menu page appear as the leaf turns, as in a book. Until the leaf has passed, a leaf
 * of the book keeps the old page; the leaf in flight carries the old right half out and the new left half in.
 */
class BookTurnTest {
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final List<String> drawn = new ArrayList<>();
    private final KimeriaGame game = new KimeriaGame();
    private final NoopBatch batch = new NoopBatch();
    private Application appBefore;
    private String heading;
    private int scissorX, scissorWidth;
    private boolean scissorOn, confirm;
    private Overlay overlay;
    private BookPage book;

    @BeforeEach void setUp() throws Exception {
        appBefore = Gdx.app;
        harness.setUp();
        Gdx.app = (Application) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Application.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "getType" -> Application.ApplicationType.Desktop;
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == args[0];
                default -> null;
            });
        Gdx.graphics = new MockGraphics() {
            @Override public int getWidth() { return 640; }
            @Override public int getHeight() { return 360; }
            @Override public int getBackBufferWidth() { return 640; }
            @Override public int getBackBufferHeight() { return 360; }
        };
        Gdx.input = new MockInput() {
            @Override public boolean isKeyJustPressed(int key) { return confirm && key == com.badlogic.gdx.Input.Keys.ENTER; }
        };
        Gdx.gl = Gdx.gl20 = (GL20) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{GL20.class},
            (proxy, method, args) -> {
                switch (method.getName()) {
                    case "glEnable" -> scissorOn = true;
                    case "glDisable" -> scissorOn = false;
                    case "glScissor" -> {
                        scissorX = (int) args[0];
                        scissorWidth = (int) args[2];
                    }
                    default -> { }
                }
                return method.getReturnType() == int.class ? 0 : null;
            });
        Assets assets = new Assets() {
            @Override public BitmapFont font(int size) { return new MetricsFont(size); }
            @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new TextureRegion(); }
        };
        overlay = new Overlay(assets, 640, 360, new KimeriaArms(assets)) {
            @Override public void pageHeading(String text, float x, float y, float width, Color color) { heading = text; }
            @Override public void flushText(Batch to, float across) {
                if (scissorOn) drawn.add(heading + " " + scissorX + ".." + (scissorX + scissorWidth) + (across < 1f ? " x" + across : ""));
                super.flushText(to, across);
            }
        };
        OrthographicCamera camera = new OrthographicCamera();
        camera.setToOrtho(true, 640, 360);
        PlayfieldViewport viewport = new PlayfieldViewport(640, 360, camera);
        viewport.setScreenBounds(0, 0, 640, 360);
        overlay.setViewport(viewport);
        book = new BookPage(assets);
        set("assets", assets);
        set("uiViewport", viewport);
        set("touchControls", new TouchControls(assets, game, viewport, 640, 360, false));
        set("overlay", overlay);
        set("bookPage", book);
        set("arms", new KimeriaArms(assets));
        set("gamepad", new GamepadInput() {
            @Override protected Controller controller() { return null; }
        });
        set("settings", new Settings(null));
        set("savedProgress", new SavedProgress(null, 3));
        set("playSounds", false);
        set("language", Language.ENGLISH);
        Method build = KimeriaGame.class.getDeclaredMethod("buildMenus");
        build.setAccessible(true);
        build.invoke(game);
        press(menu("webStartMenu"));
        drawn.clear();
    }

    @AfterEach void tearDown() {
        Shaders.dispose();
        harness.restoreGlobals();
        Gdx.app = appBefore;
    }

    @Test void theWordsComeInWithTheLeaf() throws Exception {
        String main = Msg.TITLE.t(Language.ENGLISH), options = Msg.OPTIONS.t(Language.ENGLISH);
        openOptions();
        at(0.25f, main + " 0..320", options + " 465..640", main + " 320..465 x0.5");
        at(0.5f, main + " 0..175", options + " 320..640", options + " 175..320 x0.5");
        at(0.5f);
    }

    @Test void aPageTurnedBackTakesItsWordsAway() throws Exception {
        String main = Msg.TITLE.t(Language.ENGLISH), options = Msg.OPTIONS.t(Language.ENGLISH);
        openOptions();
        book.stopTurn();
        menu("optionsMenu").back();
        at(0.25f, main + " 0..175", options + " 320..640", options + " 175..320 x0.5");
        at(0.5f, main + " 0..320", options + " 465..640", main + " 320..465 x0.5");
        at(0.5f);
    }

    @Test void thePageUnderTheLeafAnswersAlready() throws Exception {
        openOptions();
        book.update(BookPage.TURN_SECONDS / 4f);
        Menu options = menu("optionsMenu");
        for (int i = 0; i < options.items.size(); i++)
            if (options.items.get(i).label.get().equals(Msg.AUDIO.t(Language.ENGLISH))) options.selected = i;
        confirm = true;
        frame();
        Field state = KimeriaGame.class.getDeclaredField("uiState");
        state.setAccessible(true);
        assertEquals("AUDIO", state.get(game).toString());
        assertFalse(scissorOn, "the clip never outlives its part of the page");
    }

    private void openOptions() throws Exception {
        menu("mainMenu").items.stream().filter(item -> item.label.get().equals(Msg.OPTIONS.t(Language.ENGLISH))).findFirst().orElseThrow().action.run();
    }

    private static void press(Menu menu) { menu.confirmSelected(); }

    private void at(float turnsOn, String... parts) {
        book.update(BookPage.TURN_SECONDS * turnsOn);
        frame();
        assertEquals(List.of(parts), drawn);
        assertFalse(scissorOn);
    }

    private void frame() {
        drawn.clear();
        overlay.beginFrame();
        game.renderOverlay(batch, true);
        overlay.flushText(batch);
    }

    private Menu menu(String name) throws Exception {
        Field field = KimeriaGame.class.getDeclaredField(name);
        field.setAccessible(true);
        return (Menu) field.get(game);
    }

    private void set(String name, Object value) throws Exception {
        Field field = KimeriaGame.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(game, value);
    }
}
