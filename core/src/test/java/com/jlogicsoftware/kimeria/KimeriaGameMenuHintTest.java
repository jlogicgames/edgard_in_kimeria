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
import com.jlogicsoftware.kimeria.ui.IntroBook;
import com.jlogicsoftware.kimeria.ui.Overlay;
import com.jlogicsoftware.kimeria.ui.PauseBook;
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
    /** How far the tails of the 12 px face hang under its line (px). */
    private static final int DESCENDER = 3;

    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private KimeriaGame game;
    private int hints;
    private float hintRequestedTop, hintX;
    /** The last key list the frame drew, or null. */
    private String hintText;
    private boolean padConnected, escapeHeld;
    /** The level and room label the frame drew, or null. */
    private String label;
    private float labelTop;
    /** Whether the label was drawn before the page was clipped; a label still queued then would be cut with the page. */
    private boolean labelFlushed, clippedLabel;
    private int clips;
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
        harness.font = new MetricsFont(FontSizes.BODY);
        game = new KimeriaGame(false, false, new DisplayControl() {
            @Override public boolean available() { return true; }
            @Override public boolean active() { return escapeHeld; }
            @Override public void toggle() { }
            @Override public boolean holdsEscape() { return escapeHeld; }
        });
        overlay = new Overlay(harness.assets(), 640, 360, new KimeriaArms(harness.assets())) {
            @Override public void title(String text, float centerX, float yFromTop) { large = text; largeTop = yFromTop; super.title(text, centerX, yFromTop); }
            @Override public void hint(String text, float centerX, float yFromTop, Color color) { hints++; hintX = centerX; hintText = text; hintRequestedTop = yFromTop; super.hint(text, centerX, yFromTop, color); }
            @Override public void flushText(Batch b) { if (label != null) labelFlushed = true; super.flushText(b); }
            @Override public void clip(Batch b, float left, float right) { if (label != null) clippedLabel |= !labelFlushed; super.clip(b, left, right); clips++; }
            @Override public void topCenter(String text, float centerX, float yFromTop) { label = text; labelTop = yFromTop; super.topCenter(text, centerX, yFromTop); }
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
        labelFlushed = false;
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
        assertNull(KimeriaGame.menuHint(true, false, false), "touch only: no key list");
        assertEquals(Msg.MENU_HINT_GAMEPAD, KimeriaGame.menuHint(true, true, false), "touch with a pad: the pad's controls only");
        assertEquals(Msg.MENU_HINT, KimeriaGame.menuHint(false, false, false), "keyboard: the key list");
        assertEquals(Msg.MENU_HINT_GAMEPAD, KimeriaGame.menuHint(false, true, false), "keyboard with a pad: the pad's controls, as on the Controls page");
    }

    /** So the full screen's line names no pad button either, and a player finds the keys where they stood. */
    @Test void theFullScreenLineIsThePlainOneWithTheWayOut() {
        for (Language language : Language.values()) {
            assertTrue(Msg.MENU_HINT_FULLSCREEN.t(language).startsWith(Msg.MENU_HINT.t(language) + " - "), language.toString());
            assertTrue(Msg.MENU_HINT_GAMEPAD_FULLSCREEN.t(language).startsWith(Msg.MENU_HINT_GAMEPAD.t(language) + " - "), language.toString());
        }
    }

    /** D335: a browser that gave the game its Esc leaves full screen on a long press only, so every menu says so, and only then. */
    @Test void aFullScreenThatHoldsEscNamesTheWayOutOnEveryMenu() throws Exception {
        for (boolean[] devices : new boolean[][]{{false, false}, {true, false}, {false, true}, {true, true}}) { // a laptop may have a touch screen
            configure(devices[0], devices[1]);
            Msg plain = KimeriaGame.menuHint(devices[0], devices[1], false);
            for (Language language : Language.values()) {
                set("language", language);
                for (String screen : MENU_SCREENS) {
                    escapeHeld = true;
                    assertEquals(1, drawn(screen), language + " " + screen);
                    assertEquals((devices[1] ? Msg.MENU_HINT_GAMEPAD_FULLSCREEN : Msg.MENU_HINT_FULLSCREEN).t(language), hintText, language + " " + screen);
                    assertEquals(BookPage.LONG_KEYS_X, hintX, "clear of the bookmark");
                    escapeHeld = false;
                    assertEquals(plain == null ? 0 : 1, drawn(screen), language + " " + screen + ": in a window");
                    assertEquals(plain == null ? null : plain.t(language), hintText, language + " " + screen + ": in a window");
                }
            }
        }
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
     * #1252 (amends D326, keeps #902): in a pause the room label stands at the foot of the screen, where it stands in play, and the key list
     * between it and the book: the two never touch. In every language, for a keyboard, a pad and touch, in a window and in a full screen
     * that holds Esc, whose key list is longer and stands right of the middle; over a room and over a conversation.
     */
    @Test void inAPauseTheRoomLabelKeepsItsPlaceUnderTheKeyList() throws Exception {
        set("level", harness.roomOf("forest-0", 0));
        set("healer", HealerDialogue.tutorialEnd(true));
        for (boolean talk : new boolean[]{false, true}) {
            set("pausedHealer", talk);
            for (boolean[] devices : new boolean[][]{{false, false}, {true, true}, {false, true}, {true, false}}) {
                configure(devices[0], devices[1]);
                for (boolean held : new boolean[]{false, true}) {
                    escapeHeld = held;
                    for (Language language : Language.values()) {
                        set("language", language);
                        boolean keys = held || devices[1] || !devices[0]; // touch alone in a window has no key list
                        assertEquals(keys ? 1 : 0, drawn("PAUSED"), language + ": the key list");
                        assertEquals(talk ? "f-0-1-farewell" : "f-0-1", label, language.toString());
                        assertEquals(Hud.ROOM_LABEL_TOP, labelTop, language + ": where it stands in play");
                        if (!keys) continue;
                        float height = overlay.hintHeight(hintText, hintX), top = Overlay.hintTop(hintRequestedTop, height, 360f);
                        assertTrue(top >= IntroBook.COVER_BOTTOM, language + ": under the book, at " + top);
                        assertTrue(top + height + DESCENDER < labelTop, language + ": clear of the label, ends at " + (top + height));
                    }
                }
            }
        }
        escapeHeld = false;
        set("pausedHealer", false);
    }

    /** The label does not wait for the drawing: it stands in the same place in every frame of the way in and of the way back. */
    @Test void theRoomLabelStandsStillWhileTheDrawingMoves() throws Exception {
        configure(false, false);
        set("level", harness.roomOf("forest-0", 0));
        PauseBook book = (PauseBook) get("pauseBook");
        book.open(false);
        for (boolean back : new boolean[]{false, true}) {
            if (back) book.close();
            for (float t = 0; t < PauseBook.SECONDS / 2; t += HeadlessLevelHarness.STEP) {
                drawn("PAUSED");
                assertEquals("f-0-1", label, "back " + back + " at " + t);
                assertEquals(Hud.ROOM_LABEL_TOP, labelTop);
                assertFalse(clippedLabel, "drawn whole, before the page is clipped");
                book.update(HeadlessLevelHarness.STEP);
            }
        }
        assertTrue(clips > 0, "the page was being uncovered");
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
        String room = "f-0-1-";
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
