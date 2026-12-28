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
import com.jlogicsoftware.kimeria.ui.HealerDialogue;
import com.jlogicsoftware.kimeria.ui.HealerDialogueView;
import com.jlogicsoftware.kimeria.ui.Hud;
import com.jlogicsoftware.kimeria.ui.IntroScreen;
import com.jlogicsoftware.kimeria.ui.Menu;
import com.jlogicsoftware.kimeria.ui.KimeriaArms;
import com.jlogicsoftware.kimeria.ui.Overlay;
import com.jlogicsoftware.kimeria.ui.PlayfieldViewport;
import com.jlogicsoftware.kimeria.ui.RoomLabel;
import com.jlogicsoftware.kimeria.ui.TouchControls;
import com.jlogicsoftware.kimeria.world.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The menus' bottom key list: {@code Msg.MENU_HINT} on a keyboard, {@code Msg.MENU_HINT_GAMEPAD} while a pad is connected (#929, #1216),
 * nothing on a touch-only device (#767). Every menu screen goes through the one call in {@code renderOverlay}.
 */
class KimeriaGameMenuHintTest {
    private static final String[] MENU_SCREENS = {"MAIN_MENU", "CONFIRM_NEW_GAME", "ABOUT", "OPTIONS", "VIDEO", "AUDIO", "CONTROLS", "ASSIST", "PAUSED"};

    private static final int RECORDED_DRAWS = 256;

    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private KimeriaGame game;
    private int hints;
    private float hintRequestedTop, buttonsEnd, labelTop;
    /** The last key list the frame drew, or null. */
    private String hintText;
    private boolean padConnected;
    /** The level and room label the frame drew, or null. */
    private String label;
    private Overlay overlay;
    private Batch batch;
    /** The last large line the frame wrote and its top, or null. */
    private String large;
    private float largeTop;

    private void set(String name, Object value) throws Exception { Field f = KimeriaGame.class.getDeclaredField(name); f.setAccessible(true); f.set(game, value); }

    private void setState(String name) throws Exception {
        Field f = KimeriaGame.class.getDeclaredField("uiState");
        f.setAccessible(true);
        for (Object value : f.getType().getEnumConstants()) if (value.toString().equals(name)) f.set(game, value);
    }

    private void configure(boolean touch, boolean pad) throws Exception {
        padConnected = pad;
        PlayfieldViewport viewport = new PlayfieldViewport(640, 360, new OrthographicCamera()) {
            @Override public Vector2 unproject(Vector2 v) { return v; }
        };
        set("uiViewport", viewport);
        set("touchControls", new TouchControls(harness.assets(), game, viewport, 640, 360, touch));
        set("gamepad", new GamepadInput() {
            @Override protected Controller controller() {
                return padConnected ? (Controller) Proxy.newProxyInstance(Controller.class.getClassLoader(), new Class<?>[]{Controller.class}, (p, m, a) -> null) : null;
            }
        });
    }

    @BeforeEach void setUp() throws Exception {
        harness.setUp();
        harness.font = new MetricsFont(FontSizes.BUTTON);
        game = new KimeriaGame(false);
        overlay = new Overlay(harness.assets(), 640, 360, new KimeriaArms(harness.assets())) {
            @Override public void title(String text, float centerX, float yFromTop) { large = text; largeTop = yFromTop; super.title(text, centerX, yFromTop); }
            @Override public void hint(String text, float centerX, float yFromTop, Color color) { hints++; hintText = text; hintRequestedTop = yFromTop; super.hint(text, centerX, yFromTop, color); }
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
        batch = new NoopBatch();
    }

    @AfterEach void restore() { harness.restoreGlobals(); }

    /** Hints drawn by one frame of {@code screen}. */
    private int drawn(String screen) throws Exception {
        setState(screen);
        hints = 0;
        hintText = null;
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

    /** The author, 2026-12-10, on a phone: the 12 px "Play" under the closed book could not be seen. It is the large face, on the black. */
    @Test void playUnderTheCoverIsWrittenLargeInTheStripBelowTheBook() throws Exception {
        configure(true, false);
        large = null;
        drawn("WEB_START");
        assertEquals(Msg.PLAY.t(Language.ENGLISH), large);
        assertEquals(BookCover.PLAY_TOP, largeTop);
        int scale = FontSizes.TITLE / FontSizes.TEXT, descender = 3 * scale;
        assertEquals(2, scale, "twice the labels' size");
        assertTrue(largeTop >= BookCover.Y + BookCover.HEIGHT, "below the book");
        assertTrue(largeTop + FontSizes.CAP_HEIGHT * scale + descender <= 360f, "the descenders of Spielen stay on the screen");
    }

    /**
     * Review of #903 (2026-12-10): with a save, the second press of a double click on "New Game" landed on "Confirm", which stood
     * in the same place, and wiped the save. Wherever in its row the two presses fall, nothing is started and the save stays.
     */
    @Test void aDoubleClickOnNewGameKeepsTheSave() throws Exception {
        configure(false, false);
        SavedProgress progress = (SavedProgress) get("savedProgress");
        progress.save(1);
        Menu main = (Menu) get("mainMenu");
        float newGameTop = BookPage.rowsTop(main.visibleCount(), BookPage.ROW_H) + BookPage.ROW_H; // under Continue
        for (float y = newGameTop; y < newGameTop + BookPage.ROW_H; y++) {
            setState("MAIN_MENU");
            clickAt(BookPage.RIGHT + 100f, y);
            assertEquals("CONFIRM_NEW_GAME", get("uiState").toString(), "the first press at " + y);
            clickAt(BookPage.RIGHT + 100f, y);
            assertNotEquals("INTRO", get("uiState").toString(), "the second press at " + y + " starts nothing");
            assertTrue(progress.exists(), "the save is kept at " + y);
        }
    }

    /** The same on both builds: the web menu has no Exit row, so its "New Game" stands half a row lower than the desktop's. */
    @Test void confirmNeverStandsWhereNewGameStood() throws Exception {
        Menu confirm = (Menu) get("confirmNewGameMenu");
        assertEquals(Msg.CONFIRM.t(Language.ENGLISH), confirm.items.get(1).label.get());
        float confirmTop = BookPage.rowsTop(2, BookPage.ROW_H) + BookPage.ROW_H;
        for (int rows : new int[]{4, 5}) {
            float newGameEnd = BookPage.rowsTop(rows, BookPage.ROW_H) + 2 * BookPage.ROW_H;
            assertTrue(newGameEnd <= confirmTop, rows + " rows: New Game ends at " + newGameEnd + ", Confirm starts at " + confirmTop);
        }
    }

    private Object get(String name) throws Exception { Field f = KimeriaGame.class.getDeclaredField(name); f.setAccessible(true); return f.get(game); }

    /** One menu frame with a fresh press at ({@code x}, {@code y}) of the picture. */
    private void clickAt(float x, float y) throws Exception {
        var previous = com.badlogic.gdx.Gdx.input;
        com.badlogic.gdx.Gdx.input = (com.badlogic.gdx.Input) Proxy.newProxyInstance(com.badlogic.gdx.Input.class.getClassLoader(),
            new Class<?>[]{com.badlogic.gdx.Input.class}, (p, m, args) -> switch (m.getName()) {
                case "justTouched" -> true;
                case "getX" -> (int) x;
                case "getY" -> (int) y;
                default -> m.getReturnType() == boolean.class ? (Object) false : m.getReturnType() == int.class ? (Object) 0 : null;
            });
        try {
            overlay.beginFrame();
            game.renderOverlay(batch, true);
        } finally {
            com.badlogic.gdx.Gdx.input = previous;
        }
    }

    @Test void eachDeviceGetsItsOwnKeyList() {
        assertNull(KimeriaGame.menuHint(true, false), "touch only: no key list");
        assertEquals(Msg.MENU_HINT_GAMEPAD, KimeriaGame.menuHint(true, true), "touch with a pad: the pad's controls only");
        assertEquals(Msg.MENU_HINT, KimeriaGame.menuHint(false, false), "keyboard: the key list");
        assertEquals(Msg.MENU_HINT_GAMEPAD, KimeriaGame.menuHint(false, true), "keyboard with a pad: the pad's controls, as on the Controls page");
    }

    /** #1216: a keyboard player pressed the A and B the line named, and nothing happened. */
    @Test void theKeyboardLineNamesNoPadButton() {
        for (Language language : Language.values())
            for (String word : Msg.MENU_HINT.t(language).split("[^\\p{L}]+"))
                assertFalse(word.length() == 1, language + ": " + Msg.MENU_HINT.t(language));
    }

    @Test void aTouchOnlyDeviceDrawsNoKeyListOnAnyMenu() throws Exception {
        configure(true, false);
        for (String screen : MENU_SCREENS) assertEquals(0, drawn(screen), screen);
    }

    @Test void aDeviceWithoutTouchDrawsTheKeyListOnEveryMenu() throws Exception {
        for (boolean pad : new boolean[]{false, true}) {
            configure(false, pad);
            for (String screen : MENU_SCREENS) {
                assertEquals(1, drawn(screen), screen + " pad=" + pad);
                assertEquals((pad ? Msg.MENU_HINT_GAMEPAD : Msg.MENU_HINT).t(Language.ENGLISH), hintText, screen + " pad=" + pad);
            }
        }
    }

    @Test void aTouchDeviceWithAPadNamesThePadOnEveryMenu() throws Exception {
        configure(true, true);
        for (Language language : Language.values()) {
            set("language", language);
            for (String screen : MENU_SCREENS) {
                assertEquals(1, drawn(screen), language + " " + screen);
                assertEquals(Msg.MENU_HINT_GAMEPAD.t(language), hintText, language + " " + screen);
            }
        }
    }

    /** #929: the pad is asked every frame, so connecting or removing it while a menu is open changes the line on the next one. */
    @Test void connectingOrRemovingThePadSwitchesTheLineAtOnce() throws Exception {
        configure(true, false);
        for (String screen : MENU_SCREENS) {
            padConnected = false;
            assertEquals(0, drawn(screen), screen);
            padConnected = true;
            assertEquals(1, drawn(screen), screen + ": connected");
            assertEquals(Msg.MENU_HINT_GAMEPAD.t(Language.ENGLISH), hintText, screen + ": connected");
            padConnected = false;
            assertEquals(0, drawn(screen), screen + ": removed");
        }
        configure(false, false);
        for (String screen : MENU_SCREENS)
            for (boolean pad : new boolean[]{false, true, false}) {
                padConnected = pad;
                assertEquals(1, drawn(screen), screen);
                assertEquals((pad ? Msg.MENU_HINT_GAMEPAD : Msg.MENU_HINT).t(Language.ENGLISH), hintText, screen + " on a keyboard, pad=" + pad);
            }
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
                String keys = hintText;
                float height = overlay.hintHeight(keys, 320f);
                float top = Overlay.hintTop(hintRequestedTop, height, 360f), bottom = top + height;
                String where = language + " touch=" + devices[0] + " pad=" + devices[1] + ": key list [" + top + ", " + bottom + "] label [" + labelTop + ", " + (labelTop + lineHeight) + "]";
                assertTrue(bottom <= labelTop - 1, where + " must end above the label");
                assertTrue(top > buttonsEnd, where + " must start under the pause buttons that end at " + buttonsEnd);
                String longest = Msg.MENU_HINT.t(language); // the gamepad line is so short that twice over it still fits one line
                float wrapped = overlay.hintHeight(longest + " " + longest, 320f);
                assertTrue(wrapped > height, language + ": the doubled key list wraps");
                assertTrue(KimeriaGame.menuHintBottom(true) - wrapped > buttonsEnd, language + ": two lines would still start under the buttons");
            }
        }
    }

    /** #1222: the code of the scene on the book, asked of the frame the game draws. */
    @Test void everySceneOnTheBookShowsItsCodeAndNoMenuPageDoes() throws Exception {
        configure(false, false);
        for (String screen : MENU_SCREENS) {
            drawn(screen);
            assertNull(label, screen);
        }
        Level level = harness.roomOf("forest-0", 0);
        set("level", level);
        String room = "forest-0 | room 1/" + level.linearRoomCount() + " | " + level.currentRoomName() + " | ";
        for (Language language : Language.values()) {
            set("language", language);
            HealerDialogue tale = HealerDialogue.tutorialEnd(true);
            tale.setInstantText(true);
            set("healer", tale);
            for (int press = 0; press < 3; press++) { // its first pages
                drawn("HEALER");
                assertEquals(room + "farewell", label, language + " page " + press);
                assertEquals(Hud.ROOM_LABEL_TOP, labelTop);
                tale.update(1f);
                tale.interact(language, true, 0, false, -1);
            }
            set("intro", IntroScreen.openBook(new String[]{"a", "b"}, 0, overlay, harness.assets(), true));
            drawn("INTRO");
            assertEquals(RoomLabel.OPENING, label);
            set("chapterBook", true);
            drawn("INTRO");
            assertEquals(room + RoomLabel.CHAPTER, label);
            set("chapterBook", false);
            drawn("ENDING");
            assertEquals(RoomLabel.ENDING, label);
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
