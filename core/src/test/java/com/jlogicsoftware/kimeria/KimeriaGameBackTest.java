package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.ui.TaleReader;
import com.jlogicsoftware.kimeria.ui.BookNav;
import com.badlogic.gdx.graphics.g2d.BitmapFontCache;
import com.jlogicsoftware.kimeria.input.GamepadInput;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.MetricsFont;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import com.jlogicsoftware.kimeria.ui.BookCover;
import com.jlogicsoftware.kimeria.ui.BookPage;
import com.jlogicsoftware.kimeria.ui.ControlsView;
import com.jlogicsoftware.kimeria.ui.FontSizes;
import com.jlogicsoftware.kimeria.ui.HealerDialogueView;
import com.jlogicsoftware.kimeria.ui.IntroScreen;
import com.jlogicsoftware.kimeria.ui.KimeriaArms;
import com.jlogicsoftware.kimeria.ui.Menu;
import com.jlogicsoftware.kimeria.ui.ValueLabel;
import com.jlogicsoftware.kimeria.ui.MenuItem;
import com.jlogicsoftware.kimeria.ui.Overlay;
import com.jlogicsoftware.kimeria.ui.PauseBook;
import com.jlogicsoftware.kimeria.ui.PlayfieldViewport;
import com.jlogicsoftware.kimeria.ui.TaleSpreads;
import com.jlogicsoftware.kimeria.ui.TouchControls;
import com.jlogicsoftware.kimeria.ui.HealerDialogue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.util.ArrayList;
import java.util.List;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Android's system Back (D178) on the real KimeriaGame: libGDX reports it as a press of {@code Keys.BACK}, it does what
 * Esc does on every screen, one press acts once (a held key, a pad whose B also arrives as Back), and it never closes
 * the app. A frame here runs the updates in the order {@code render()} runs them.
 */
class KimeriaGameBackTest {
    /** forest-1: no tutorial tale opens on a run there. */
    private static final int LEVEL = 1;
    private static final int SETTLE_FRAMES = 60;
    private static final float STEP = HeadlessLevelHarness.STEP;
    /** One update longer than any fade, reveal or input lock of the story screens. */
    private static final float LONG_ENOUGH = 30f;
    /** Frames after the pad's B is released until a Back is its own press again (a quarter of a second, and one more). */
    private static final int PAD_WINDOW_FRAMES = 16;

    /** Where one Back leads from each screen. Every UiState must be listed: a new one needs a decision. */
    private static final Map<String, String> AFTER_BACK = new LinkedHashMap<>();
    static {
        AFTER_BACK.put("WEB_START", "WEB_START"); // a browser screen: Back does nothing there, as Esc
        AFTER_BACK.put("MAIN_MENU", "MAIN_MENU"); // only moves the selection to Exit
        AFTER_BACK.put("CONFIRM_NEW_GAME", "MAIN_MENU");
        AFTER_BACK.put("INTRO", "INTRO"); // skipped: the story fades out
        AFTER_BACK.put("ENDING", "ENDING");
        AFTER_BACK.put("ABOUT", "MAIN_MENU");
        AFTER_BACK.put("OPTIONS", "MAIN_MENU");
        AFTER_BACK.put("VIDEO", "OPTIONS");
        AFTER_BACK.put("AUDIO", "OPTIONS");
        AFTER_BACK.put("CONTROLS", "OPTIONS");
        AFTER_BACK.put("ASSIST", "OPTIONS");
        AFTER_BACK.put("LOADING", "LOADING");
        AFTER_BACK.put("PLAYING", "PAUSED");
        AFTER_BACK.put("HEALER", "PAUSED");
        AFTER_BACK.put("PAUSED", "PLAYING");
        AFTER_BACK.put("TALE", "PAUSED"); // leaves the reader; the pause menu stays
        AFTER_BACK.put("MAP", "LOADING"); // any fresh press leaves the map that waits (D318, #1220)
    }

    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private boolean padEdge, padHeld, padLeft, padRight, hostEscape;
    private int exits;
    private KimeriaGame game;
    private Overlay overlay;
    private Batch batch;

    private Object get(String name) throws Exception { Field f = KimeriaGame.class.getDeclaredField(name); f.setAccessible(true); return f.get(game); }
    private void set(String name, Object value) throws Exception { Field f = KimeriaGame.class.getDeclaredField(name); f.setAccessible(true); f.set(game, value); }
    private Object call(String name, Class<?>[] types, Object... args) throws Exception {
        Method m = KimeriaGame.class.getDeclaredMethod(name, types); m.setAccessible(true); return m.invoke(game, args);
    }
    private void call(String name) throws Exception { call(name, new Class<?>[0]); }
    private String state() throws Exception { return String.valueOf(get("uiState")); }
    private Menu menu(String name) throws Exception { return (Menu) get(name); }

    private void setState(String name) throws Exception {
        Field f = KimeriaGame.class.getDeclaredField("uiState");
        f.setAccessible(true);
        for (Object value : f.getType().getEnumConstants()) if (value.toString().equals(name)) f.set(game, value);
        assertEquals(name, state());
    }

    @BeforeEach void setUp() throws Exception {
        harness.setUp();
        Application headless = Gdx.app;
        Gdx.app = (Application) Proxy.newProxyInstance(Application.class.getClassLoader(), new Class<?>[]{Application.class}, (p, m, args) -> switch (m.getName()) {
            case "exit" -> { exits++; yield null; }
            case "hashCode" -> System.identityHashCode(p);
            case "equals" -> p == args[0];
            default -> m.invoke(headless, args);
        });
        harness.font = new MetricsFont(FontSizes.BODY);
        game = new KimeriaGame(true, false, new DisplayControl() {
            @Override public boolean available() { return false; }
            @Override public boolean active() { return false; }
            @Override public void toggle() { }
            @Override public boolean takeEscape() { boolean taken = hostEscape; hostEscape = false; return taken; }
        });
        Assets assets = harness.assets();
        OrthographicCamera camera = new OrthographicCamera();
        camera.setToOrtho(true, 640, 360);
        PlayfieldViewport viewport = new PlayfieldViewport(640, 360, camera) {
            @Override public Vector2 unproject(Vector2 v) { return v; }
        };
        overlay = new Overlay(assets, 640, 360, new KimeriaArms(assets));
        set("assets", assets);
        set("uiViewport", viewport);
        set("touchControls", new TouchControls(assets, game, viewport, 640, 360, false));
        set("overlay", overlay);
        set("healerView", new HealerDialogueView(assets));
        set("controlsView", new ControlsView(assets, overlay));
        set("arms", new KimeriaArms(assets));
        set("bookPage", new BookPage(assets));
        set("bookCover", new BookCover(assets));
        set("introMusic", Proxy.newProxyInstance(Music.class.getClassLoader(), new Class<?>[]{Music.class}, (p, m, args) -> null));
        set("gamepad", new GamepadInput() {
            @Override protected Controller controller() { return null; }
            @Override public boolean back() { return padEdge; }
            @Override public boolean backHeld() { return padHeld; }
            @Override public boolean menuLeft() { return padLeft; }
            @Override public boolean menuRight() { return padRight; }
        });
        set("playSounds", false);
        HeadlessPreferences stored = new HeadlessPreferences(new FileHandle(directory.resolve("save.xml").toFile()));
        set("settings", new Settings(stored)); // as create() does before the menus: opening Video reads the saved choice
        set("savedProgress", new SavedProgress(stored, KimeriaGame.levelNames().size()));
        call("buildMenus");
        batch = new NoopBatch();
    }

    @AfterEach void restore() { harness.restoreGlobals(); }

    private void load(int levelIndex, boolean newRun) throws Exception {
        Class<?> data = Class.forName(KimeriaGame.class.getName() + "$StartData");
        Constructor<?> make = data.getDeclaredConstructor(int.class, int.class, boolean.class); make.setAccessible(true);
        call("startGame", new Class<?>[]{data}, make.newInstance(levelIndex, 0, newRun));
    }

    private void finishLoading() throws Exception { call("loadLevel"); call("beginLevelPlay"); }

    /** The updates of {@code render()}, in its order; the world and the story are not drawn. */
    private void frame() throws Exception {
        call("updateSystemBack", new Class<?>[]{float.class}, STEP);
        Object atStart = get("uiState");
        String start = atStart.toString();
        if (start.equals("INTRO") || start.equals("ENDING")) call("updateStory", new Class<?>[]{float.class}, STEP);
        if (start.equals("HEALER")) call("updateHealer", new Class<?>[]{float.class}, STEP);
        if (start.equals("TALE")) call("updateTale", new Class<?>[]{float.class}, STEP);
        if (start.equals("MAP")) call("updateMap", new Class<?>[]{float.class}, STEP);
        call("updatePlay", new Class<?>[]{float.class, atStart.getClass(), boolean.class}, STEP, atStart,
            start.equals("PLAYING") || start.equals("PAUSED"));
        String now = state();
        if (!now.equals("PLAYING") && !now.equals("HEALER") && !now.equals("INTRO") && !now.equals("ENDING") && !now.equals("TALE")) {
            overlay.beginFrame();
            game.renderOverlay(batch, atStart.equals(get("uiState")));
        }
        harness.pressed.clear();
        padEdge = padLeft = padRight = false;
    }

    private void frames(int count) throws Exception { for (int i = 0; i < count; i++) frame(); }

    /** The room comes back from the book before the game goes on (D326). */
    private void wayBack() throws Exception {
        assertEquals("PAUSED", state());
        frames((int) Math.ceil(PauseBook.SECONDS / STEP) + 1);
    }

    /** One press of Back as libGDX reports the key below API 33: just pressed for a frame, then held. */
    private void pressKey(int key) throws Exception {
        harness.held.add(key);
        harness.pressed.add(key);
        frame();
    }

    /** Brings the game to the named screen the way a player gets there. */
    private void reach(String screen) throws Exception {
        harness.held.clear();
        switch (screen) {
            case "INTRO" -> { call("newGame"); settleStory(); }
            case "ENDING" -> {
                set("currentLevelIndex", KimeriaGame.levelNames().size() - 1);
                game.loadNextLevel();
                call("closeMap"); // the map comes first (D318)
                settleStory();
            }
            case "LOADING" -> load(LEVEL, false);
            case "PLAYING" -> { load(LEVEL, false); finishLoading(); frames(SETTLE_FRAMES); }
            case "HEALER" -> { load(KimeriaGame.levelNames().indexOf("forest-0"), true); finishLoading(); frame(); }
            case "PAUSED" -> { reach("PLAYING"); game.togglePause(); frame(); }
            case "TALE" -> { reach("PAUSED"); harness.held.clear(); set("taleMask", TaleSpreads.ALL_MASK); call("openTale"); frame(); }
            case "MAP" -> { // waiting for its press; with Instant text it leaves at once, the closing picture is CampaignFlowTest's
                load(LEVEL, false);
                finishLoading();
                set("instantText", true);
                call("openMap", new Class<?>[]{int.class}, LEVEL);
                set("instantText", false);
                frames(SETTLE_FRAMES);
            }
            default -> { setState(screen); frame(); }
        }
        assertEquals(screen, state());
    }

    private void settleStory() throws Exception {
        for (int i = 0; i < 3; i++) call("updateStory", new Class<?>[]{float.class}, LONG_ENOUGH);
    }

    /** What a screen shows: its state, the chosen row of the main menu and whether a story is leaving. */
    private String outcome() throws Exception {
        IntroScreen story = (IntroScreen) get("intro");
        return state() + " row " + menu("mainMenu").selected + (story == null ? "" : " " + story.state() + " leaf " + story.pageIndex());
    }

    /** A fresh game on the main menu, then one press of {@code key} on the named screen. */
    private String press(String screen, int key) throws Exception {
        ((SavedProgress) get("savedProgress")).clear(); // a level played for the press before saved itself (D226): Continue would move the rows
        call("exitToMainMenu");
        set("intro", null);
        reach(screen);
        pressKey(key);
        return outcome();
    }

    @Test void backDoesWhatEscDoesOnEveryScreen() throws Exception {
        Field f = KimeriaGame.class.getDeclaredField("uiState");
        assertEquals(f.getType().getEnumConstants().length, AFTER_BACK.size(), "every UiState needs an expectation");
        for (Map.Entry<String, String> screen : AFTER_BACK.entrySet()) {
            String escape = press(screen.getKey(), Input.Keys.ESCAPE);
            String back = press(screen.getKey(), Input.Keys.BACK);
            assertEquals(escape, back, "Back and Esc from " + screen.getKey());
            if (screen.getKey().equals("PAUSED")) wayBack();
            assertEquals(screen.getValue(), state(), "Back from " + screen.getKey());
            if (screen.getKey().equals("INTRO") || screen.getKey().equals("ENDING"))
                assertEquals(IntroScreen.State.FADE_OUT, ((IntroScreen) get("intro")).state(), screen.getKey() + " is skipped");
        }
        assertEquals(0, exits, "Back never closes the app");
    }

    /** From API 33 libGDX hands over the system callback as a press with no key held and no release. */
    @Test void backFromTheSystemCallbackIsJustPressedAndNeverHeld() throws Exception {
        for (Map.Entry<String, String> screen : AFTER_BACK.entrySet()) {
            call("exitToMainMenu");
            set("intro", null);
            reach(screen.getKey());
            harness.pressed.add(Input.Keys.BACK);
            assertFalse(Gdx.input.isKeyPressed(Input.Keys.BACK));
            frame();
            if (screen.getKey().equals("PAUSED")) wayBack();
            assertEquals(screen.getValue(), state(), "Back from " + screen.getKey());
            if (screen.getKey().equals("INTRO") || screen.getKey().equals("ENDING")) {
                assertEquals(IntroScreen.State.FADE_OUT, ((IntroScreen) get("intro")).state(), screen.getKey() + " is skipped");
            } else if (!screen.getKey().equals("LOADING")) {
                frames(SETTLE_FRAMES);
                assertEquals(screen.getValue(), state(), "one press from " + screen.getKey());
            }
        }
        assertEquals(0, exits);
    }

    /** A browser that ends full screen on Esc keeps the key; the end is one fresh Esc on every screen (#1250). */
    @Test void aFullScreenTheBrowserEndedIsOneEsc() throws Exception {
        for (Map.Entry<String, String> screen : AFTER_BACK.entrySet()) {
            String escape = press(screen.getKey(), Input.Keys.ESCAPE);
            ((SavedProgress) get("savedProgress")).clear(); // as press() does
            call("exitToMainMenu");
            set("intro", null);
            reach(screen.getKey());
            hostEscape = true;
            frame();
            assertEquals(escape, outcome(), "full screen ended on " + screen.getKey());
            assertFalse(hostEscape, "read by the frame");
            if (screen.getKey().equals("PAUSED")) wayBack();
            assertEquals(screen.getValue(), state(), "full screen ended on " + screen.getKey());
            frame(); // the press lives for one frame
            if (screen.getKey().equals("INTRO") || screen.getKey().equals("ENDING") || screen.getKey().equals("LOADING")) continue;
            frames(SETTLE_FRAMES);
            assertEquals(screen.getValue(), state(), "once on " + screen.getKey());
        }
        assertEquals(0, exits);
    }

    @Test void aHeldBackActsOnce() throws Exception {
        for (Map.Entry<String, String> screen : AFTER_BACK.entrySet()) {
            if (screen.getKey().equals("INTRO") || screen.getKey().equals("ENDING") || screen.getKey().equals("LOADING")) continue;
            press(screen.getKey(), Input.Keys.BACK);
            frames(SETTLE_FRAMES);
            assertEquals(screen.getValue(), state(), "held from " + screen.getKey());
        }
        assertEquals(0, exits);
    }

    @Test void onTheMainMenuBackSelectsExitAndNeverChoosesIt() throws Exception {
        Menu main = menu("mainMenu");
        for (int press = 0; press < 3; press++) {
            reach("MAIN_MENU");
            pressKey(Input.Keys.BACK);
            assertEquals("MAIN_MENU", state());
            assertEquals(main.items.size() - 1, main.selected, "Exit is the last row");
        }
        assertEquals(0, exits);
        harness.held.clear();
        pressKey(Input.Keys.ENTER);
        assertEquals(1, exits, "Exit stays: confirming it closes the app");
    }

    /** A tap (or click) at a point of the logical picture; the test viewport leaves window and logical points the same. */
    private void tap(float x, float y) throws Exception {
        Input plain = Gdx.input;
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[]{Input.class}, (p, m, args) -> switch (m.getName()) {
            case "justTouched" -> true;
            case "getX" -> (int) x;
            case "getY" -> (int) y;
            default -> m.invoke(plain, args);
        });
        frame();
        Gdx.input = plain;
    }

    /** A tap on the middle of row {@code row} of the shown page, laid out as {@code drawBookMenu} lays it out. */
    private void tapRow(Menu menu, int row, float rowH) throws Exception {
        boolean controls = state().equals("CONTROLS");
        int firstRows = state().equals("VIDEO") || state().equals("ASSIST") ? BookPage.SPREAD_LEFT_ROWS : controls ? 1 : 0;
        float height = controls ? BookPage.ROW_FOOT_H : rowH;
        boolean first = row < firstRows;
        float x = first ? BookPage.LEFT : BookPage.RIGHT;
        float top = controls ? (first ? ControlsView.ROWS_TOP : ControlsView.BACK_TOP) : firstRows > 0 ? BookPage.SPREAD_ROWS_TOP
            : BookPage.centredTop(overlay.pageRowsHeight(menu, 0, height));
        float fromRow = overlay.pageRowsHeight(menu, row, height), own = fromRow - overlay.pageRowsHeight(menu, row + 1, height);
        float before = overlay.pageRowsHeight(menu, first ? 0 : firstRows, height) - fromRow;
        tap(x + BookPage.WIDTH / 2f, top + before + own / 2f);
    }

    /** One press of Left or Right on the named screen from {@code from}, by an arrow key and then by the pad: the row it lands on. */
    private void assertAcross(String menuName, int from, boolean right, int to) throws Exception {
        Menu menu = menu(menuName);
        String screen = state(), before = values(menu);
        for (boolean pad : new boolean[]{false, true}) {
            menu.selected = from;
            harness.held.clear();
            if (pad) {
                if (right) padRight = true; else padLeft = true;
                frame();
            } else pressKey(right ? Input.Keys.RIGHT : Input.Keys.LEFT);
            String how = screen + " row " + from + (right ? " right" : " left") + (pad ? " on the pad" : "");
            assertEquals(to, menu.selected, how);
            assertEquals(screen, state(), how + " stays on the page");
            assertEquals(before, values(menu), how + " changes no value");
        }
    }

    private static String values(Menu menu) {
        StringBuilder values = new StringBuilder();
        for (MenuItem item : menu.items) if (item.label instanceof ValueLabel setting) values.append(setting.valueText()).append('|');
        return values.toString();
    }

    /** The author, 2026-12-10: Left and Right cross to the other leaf, to the row nearest in height; no wrap, no value changed. */
    @Test void leftAndRightCrossBetweenTheLeaves() throws Exception {
        reach("ASSIST");
        assertAcross("assistMenu", 0, true, 2);
        assertAcross("assistMenu", 1, true, 3);
        assertAcross("assistMenu", 2, false, 0);
        assertAcross("assistMenu", 3, false, 1);
        assertAcross("assistMenu", 0, false, 0);
        assertAcross("assistMenu", 2, true, 2);
        reach("CONTROLS"); // the setting stands on the left leaf, Back on the right one, as on every page (#1215)
        assertAcross("controlsMenu", 0, true, 1);
        assertAcross("controlsMenu", 1, false, 0);
        assertAcross("controlsMenu", 0, false, 0);
        assertAcross("controlsMenu", 1, true, 1);
        reach("VIDEO");
        Menu video = menu("videoMenu");
        int back = video.items.size() - 1;
        assertAcross("videoMenu", 0, true, BookPage.SPREAD_LEFT_ROWS);
        assertAcross("videoMenu", back, false, BookPage.SPREAD_LEFT_ROWS - 1);
        assertAcross("videoMenu", back, true, back);
    }

    @Test void leftAndRightDoNothingOnAPageOfOneLeafAndInThePauseMenu() throws Exception {
        String[][] pages = {{"MAIN_MENU", "mainMenu"}, {"CONFIRM_NEW_GAME", "confirmNewGameMenu"}, {"OPTIONS", "optionsMenu"},
            {"AUDIO", "audioMenu"}, {"PAUSED", "pauseMenu"}};
        for (String[] page : pages) {
            reach(page[0]);
            assertAcross(page[1], 1, true, 1);
            assertAcross(page[1], 1, false, 1);
        }
    }

    /** Opens an Options sub-screen from its row, and returns that row. */
    private int openSubScreen(int row, String label, String screen, String menuName) throws Exception {
        Menu options = menu("optionsMenu");
        reach("OPTIONS");
        harness.held.clear();
        assertEquals(label, options.items.get(row).label.get());
        options.selected = row;
        pressKey(Input.Keys.ENTER);
        assertEquals(screen, state());
        assertEquals(0, menu(menuName).selected, "opens on its first row");
        frames(PAD_WINDOW_FRAMES);
        harness.held.clear();
        return row;
    }

    private void assertBackOnTheRow(int row, String how) throws Exception {
        assertEquals("OPTIONS", state(), how);
        harness.held.clear();
        frames(PAD_WINDOW_FRAMES);
        assertEquals(row, menu("optionsMenu").selected, how + ": the focus is on the row that opened the screen");
    }

    private void everyWayOutReturnsToOptionsOnTheRow(int at, String label, String screen, String menuName) throws Exception {
        int row = openSubScreen(at, label, screen, menuName);
        pressKey(Input.Keys.ESCAPE);
        assertBackOnTheRow(row, "Esc");

        openSubScreen(at, label, screen, menuName);
        pressKey(Input.Keys.BACK);
        assertBackOnTheRow(row, "system Back");

        openSubScreen(at, label, screen, menuName);
        padEdge = true;
        frame();
        assertBackOnTheRow(row, "gamepad B");

        openSubScreen(at, label, screen, menuName);
        menu(menuName).selected = menu(menuName).items.size() - 1;
        pressKey(Input.Keys.ENTER);
        assertBackOnTheRow(row, "the Back row");

        reach("OPTIONS");
        menu("optionsMenu").selected = 0;
        tapRow(menu("optionsMenu"), row, BookPage.ROW_TIGHT_H);
        assertEquals(screen, state(), "a tap opens it");
        Menu sub = menu(menuName);
        tapRow(sub, sub.items.size() - 1, BookPage.ROW_H);
        assertBackOnTheRow(row, "a tap on Back");
    }

    @Test void everyWayOutOfTheVideoScreenReturnsToOptionsOnItsRow() throws Exception {
        everyWayOutReturnsToOptionsOnTheRow(1, "Video", "VIDEO", "videoMenu");
    }

    @Test void everyWayOutOfTheAudioScreenReturnsToOptionsOnItsRow() throws Exception {
        everyWayOutReturnsToOptionsOnTheRow(2, "Audio", "AUDIO", "audioMenu");
    }

    @Test void backResumesAPausedHealerSceneWithoutPausingItAgain() throws Exception {
        press("HEALER", Input.Keys.BACK);
        assertEquals("PAUSED", state());
        harness.held.clear();
        frame();
        pressKey(Input.Keys.BACK);
        frames(SETTLE_FRAMES);
        assertEquals("HEALER", state());
    }

    @Test void aPadWhoseBAlsoArrivesAsBackActsOnce() throws Exception {
        reach("CONTROLS");
        padEdge = padHeld = true;
        pressKey(Input.Keys.BACK); // the same frame
        assertEquals("OPTIONS", state(), "one step, not two");
        harness.held.clear();
        pressKey(Input.Keys.BACK); // a later frame, B still down
        assertEquals("OPTIONS", state());
        padHeld = false;
        harness.held.clear();
        pressKey(Input.Keys.BACK); // right after the release
        assertEquals("OPTIONS", state());
        harness.held.clear();
        frames(PAD_WINDOW_FRAMES);
        pressKey(Input.Keys.BACK);
        assertEquals("MAIN_MENU", state(), "a later Back is a new press");
    }

    // ---- the book's arrows and controls (#1212) ----

    private IntroScreen story() throws Exception { return (IntroScreen) get("intro"); }

    /** {@code pageIndex} with a spread of the opening open: its right leaf. */
    private static final int FIRST_SPREAD = 1, SECOND_SPREAD = 3;

    /** The opening on its second spread, complete and past the input lock. */
    private void onTheSecondSpread() throws Exception {
        reach("INTRO");
        assertTrue(story().turn());
        settleStory();
        assertEquals(SECOND_SPREAD, story().pageIndex());
    }

    @Test void thePadsBTurnsTheStoryBackAlsoWhenItsBackComesLater() throws Exception {
        for (boolean later : new boolean[]{false, true}) {
            onTheSecondSpread();
            padEdge = padHeld = true;
            if (later) frame();
            pressKey(Input.Keys.BACK);
            frames(3);
            assertEquals(IntroScreen.State.READING, story().state(), "B never leaves the story, later=" + later);
            assertEquals(FIRST_SPREAD, story().pageIndex(), "one step back, later=" + later);
            padHeld = false;
            frames(PAD_WINDOW_FRAMES);
        }
    }

    @Test void thePadsBOnTheFirstSpreadNeverGoesOnWhenItsBackComesLater() throws Exception {
        reach("INTRO");
        assertEquals(FIRST_SPREAD, story().pageIndex());
        padEdge = padHeld = true;
        frame();
        pressKey(Input.Keys.BACK);
        frames(SETTLE_FRAMES);
        assertEquals(FIRST_SPREAD, story().pageIndex());
        assertEquals(IntroScreen.State.READING, story().state());
    }

    @Test void everyBackControlTurnsTheStoryBack() throws Exception {
        for (String how : new String[]{"Left", "Backspace", "pad B", "pad left", "tap"}) {
            onTheSecondSpread();
            switch (how) {
                case "Left" -> pressKey(Input.Keys.LEFT);
                case "Backspace" -> pressKey(Input.Keys.BACKSPACE);
                case "pad B" -> { padEdge = true; frame(); }
                case "pad left" -> { padLeft = true; frame(); }
                default -> tap(BookNav.BACK_X, BookNav.ARROW_TOP);
            }
            assertEquals(FIRST_SPREAD, story().pageIndex(), how);
            assertEquals(IntroScreen.State.READING, story().state(), how);
        }
    }

    @Test void thePadsRightGoesOnInTheStory() throws Exception {
        reach("INTRO");
        assertEquals(FIRST_SPREAD, story().pageIndex());
        padRight = true;
        for (int i = 0; i < SETTLE_FRAMES; i++) frame();
        assertEquals(SECOND_SPREAD, story().pageIndex());
    }

    @Test void aClickOnTheExitSignLeavesTheStoryAndTheReader() throws Exception {
        onTheSecondSpread();
        tap(TouchControls.SKIP_X, TouchControls.SKIP_Y);
        assertEquals(IntroScreen.State.FADE_OUT, story().state());
        assertEquals(SECOND_SPREAD, story().pageIndex(), "it never also turns a page");
        call("exitToMainMenu");
        set("intro", null);
        reach("TALE");
        harness.held.clear();
        tap(TouchControls.SKIP_X, TouchControls.SKIP_Y);
        assertEquals("PAUSED", state());
    }

    /** The widths of what one render draws on the arrows' line: back is mirrored, so negative. */
    private List<Float> arrows() throws Exception {
        NoopBatch recorded = new NoopBatch();
        recorded.record(512);
        overlay.beginFrame();
        game.renderOverlay(recorded, true);
        List<Float> widths = new ArrayList<>();
        for (int i = 0; i < recorded.drawnCount(); i++) if (recorded.drawnY(i) == BookNav.ARROW_TOP) widths.add(recorded.drawnWidth(i));
        return widths;
    }

    @Test void aStoryAndAHealerSceneDrawOnlyTheArrowsThatAct() throws Exception {
        float back = -BookNav.ARROW_WIDTH, next = BookNav.ARROW_WIDTH;
        reach("INTRO");
        assertEquals(List.of(next), arrows(), "the first spread");
        assertTrue(story().turn());
        settleStory();
        assertEquals(List.of(back, next), arrows(), "a later spread");
        call("exitToMainMenu");
        set("intro", null);
        load(LEVEL, false);
        finishLoading();
        frames(SETTLE_FRAMES);
        harness.held.clear();
        call("openScriptedHealer", new Class<?>[]{HealerDialogue.class}, HealerDialogue.tutorialEnd(true)); // several lines
        frames(SETTLE_FRAMES);
        pressKey(Input.Keys.SPACE); // the line is shown whole
        harness.held.clear();
        frames(SETTLE_FRAMES);
        assertEquals(List.of(next), arrows(), "the first line");
        harness.held.clear();
        frame();
        pressKey(Input.Keys.SPACE); // the second line
        harness.held.clear();
        frame();
        pressKey(Input.Keys.SPACE); // shown whole
        harness.held.clear();
        frames(SETTLE_FRAMES);
        assertEquals(List.of(back, next), arrows(), "a later line");
    }

    @Test void inTheReaderBackspaceTurnsBackAndTheKeyIsNamedOnPaperOnly() throws Exception {
        List<BitmapFontCache> queued = new ArrayList<>();
        overlay = new Overlay(harness.assets(), 640, 360, new KimeriaArms(harness.assets())) {
            @Override public void queueBlock(BitmapFontCache block, float alpha) { queued.add(block); }
        };
        set("overlay", overlay);
        reach("TALE");
        TaleReader reader = (TaleReader) get("tale");
        arrows();
        BitmapFontCache[] keys = (BitmapFontCache[]) get("taleKeys");
        assertTrue(queued.contains(keys[0]), "Esc beside the sign");
        set("taleMask", TaleSpreads.OPENING_MASK); // the later leaves are torn out
        call("openTale");
        frame();
        reader = (TaleReader) get("tale");
        while (reader.spread() < 0 || reader.leafHeld(reader.spread(), 1)) assertTrue(reader.next());
        reader.update(IntroScreen.FLIP_SECONDS); // the leaf has left the corner where the name stands
        queued.clear();
        arrows();
        keys = (BitmapFontCache[]) get("taleKeys");
        assertTrue(queued.contains(keys[2]), "the darker name on a torn leaf");
        while (reader.hasNext()) assertTrue(reader.next());
        reader.update(IntroScreen.FLIP_SECONDS);
        queued.clear();
        arrows();
        assertTrue(queued.contains(keys[4]), "the pale name on the binding under the torn last leaf (#1288)");
        assertFalse(queued.contains(keys[2]), "one name at a time");
        set("taleMask", TaleSpreads.ALL_MASK);
        call("openTale");
        frame();
        reader = (TaleReader) get("tale");
        for (int from = reader.spread(); from > TaleReader.MAP_SPREAD; from--) { // the reader opens on the first unread page
            harness.held.clear();
            frame();
            pressKey(Input.Keys.BACKSPACE);
            assertEquals(from - 1, reader.spread());
        }
        reader.update(IntroScreen.FLIP_SECONDS); // the map lies open
        queued.clear();
        arrows();
        for (BitmapFontCache key : keys) assertFalse(queued.contains(key), "no name over the painted sky");
    }

    @Test void inALevelThePadsBStaysTheSwordWhenItAlsoArrivesAsBack() throws Exception {
        reach("PLAYING");
        padEdge = padHeld = true;
        pressKey(Input.Keys.BACK);
        frames(5);
        assertEquals("PLAYING", state());
    }

    @Test void theBackThatBringsThePlayerBackDoesNothing() throws Exception {
        reach("PAUSED");
        game.pause();
        game.resume();
        pressKey(Input.Keys.BACK);
        assertEquals("PAUSED", state());
    }
}
